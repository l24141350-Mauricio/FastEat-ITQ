package com.itq.fasteat

import android.Manifest
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme()
            ) {
                FastEatScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FastEatScreen(viewModel: FastEatViewModel = viewModel()) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val filteredMenu by viewModel.filteredAvailableMenu.collectAsStateWithLifecycle()
    val allMenuItems by viewModel.menuItems.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshLocation(context)
    }

    LaunchedEffect(Unit) {
        val perms = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(perms.toTypedArray())
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text("FastEat · Cafetería ITQ", fontWeight = FontWeight.Bold)
                            Text(
                                text = "Pedidos anticipados sin filas",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                )
                TabRow(selectedTabIndex = uiState.selectedTab) {
                    Tab(
                        selected = uiState.selectedTab == 0,
                        onClick = { viewModel.selectTab(0) },
                        icon = { Icon(Icons.Default.RestaurantMenu, contentDescription = null) },
                        text = { Text("Cliente") }
                    )
                    Tab(
                        selected = uiState.selectedTab == 1,
                        onClick = { viewModel.selectTab(1) },
                        icon = { Icon(Icons.Default.Storefront, contentDescription = null) },
                        text = { Text("Cafetería") }
                    )
                }
                uiState.bannerMessage?.let { msg ->
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { viewModel.clearBanner() }) {
                                Text("Cerrar")
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (uiState.selectedTab == 0) {
            ClienteTabContent(
                modifier = Modifier.padding(innerPadding),
                uiState = uiState,
                menuItems = filteredMenu,
                orders = orders,
                onSelectCategory = { viewModel.selectCategory(it) },
                onRefreshLocation = { viewModel.refreshLocation(context) },
                onAddItem = { viewModel.addToCart(it) },
                onChangeQty = { id, delta -> viewModel.updateCartQuantity(id, delta) },
                onConfirmOrder = { viewModel.confirmOrder() }
            )
        } else {
            CafeteriaTabContent(
                modifier = Modifier.padding(innerPadding),
                uiState = uiState,
                menuItems = allMenuItems,
                orders = orders,
                onAdvanceOrder = { viewModel.advanceOrderStatus(it) },
                onToggleAvailability = { viewModel.toggleDishAvailability(it) },
                onSaveDish = { existing, nombre, desc, precio, cat, disp, uri, url ->
                    viewModel.saveDish(existing, nombre, desc, precio, cat, disp, uri, url)
                }
            )
        }
    }
}

@Composable
private fun ClienteTabContent(
    modifier: Modifier,
    uiState: FastEatUiState,
    menuItems: List<MenuItem>,
    orders: List<Orden>,
    onSelectCategory: (String) -> Unit,
    onRefreshLocation: () -> Unit,
    onAddItem: (MenuItem) -> Unit,
    onChangeQty: (String, Int) -> Unit,
    onConfirmOrder: () -> Unit
) {
    val categories = listOf("Todos", "Desayunos", "Comidas", "Bebidas", "Snacks")
    val myOrders = remember(orders, uiState.usuarioId) {
        orders.filter { it.usuario_id == uiState.usuarioId }.take(3)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Geofencing de Seguridad (< ${CampusGeofenceHelper.MAX_DISTANCE_KM} km)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    val distLabel = uiState.distanceKm?.let {
                        String.format(Locale.US, "%.2f km", it)
                    } ?: "Sin calcular"
                    Text("Distancia al campus: $distLabel")
                    Text(
                        text = if (uiState.withinCampusRadius) {
                            "Estado: Dentro del perímetro permitido para pedir."
                        } else {
                            "Estado: Fuera del perímetro o ubicación no verificada."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = onRefreshLocation,
                        enabled = !uiState.isCheckingLocation
                    ) {
                        Text(if (uiState.isCheckingLocation) "Verificando GPS..." : "Verificar ubicación GPS")
                    }
                }
            }
        }

        item {
            Text(
                text = "Categorías",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = uiState.selectedCategory.equals(cat, ignoreCase = true),
                        onClick = { onSelectCategory(cat) },
                        label = { Text(cat) }
                    )
                }
            }
        }

        item {
            Text(
                text = "Menú disponible (${menuItems.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        if (menuItems.isEmpty()) {
            item {
                Text("No hay platillos disponibles en esta categoría por el momento.")
            }
        } else {
            items(menuItems, key = { it.id }) { item ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.foto_url.isNotBlank()) {
                            AsyncImage(
                                model = item.foto_url,
                                contentDescription = item.nombre,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(72.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.nombre,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (item.descripcion.isNotBlank()) {
                                Text(
                                    text = item.descripcion,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$${String.format(Locale.US, "%.2f", item.precio)} · ${item.categoria}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = { onAddItem(item) }) {
                            Text("Agregar")
                        }
                    }
                }
            }
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Carrito (${uiState.cartItemCount} productos)",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (uiState.cart.isEmpty()) {
                        Text("Tu carrito está vacío.")
                    } else {
                        uiState.cart.forEach { line ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(line.item.nombre, fontWeight = FontWeight.Medium)
                                    Text(
                                        "$${String.format(Locale.US, "%.2f", line.item.precio * line.cantidad)} (${line.cantidad} x $${String.format(Locale.US, "%.2f", line.item.precio)})",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                IconButton(onClick = { onChangeQty(line.item.id, -1) }) {
                                    Icon(Icons.Default.Remove, contentDescription = "Restar")
                                }
                                Text("${line.cantidad}")
                                IconButton(onClick = { onChangeQty(line.item.id, 1) }) {
                                    Icon(Icons.Default.Add, contentDescription = "Sumar")
                                }
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Text(
                        text = "Total: $${String.format(Locale.US, "%.2f", uiState.cartTotal)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onConfirmOrder,
                        enabled = uiState.canConfirmOrder,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (uiState.isSubmittingOrder) "Enviando comanda..."
                            else "Confirmar pedido anticipado"
                        )
                    }
                }
            }
        }

        if (myOrders.isNotEmpty()) {
            item {
                Text(
                    text = "Mis pedidos recientes",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            items(myOrders, key = { it.id }) { order ->
                val statusEnum = OrderStatus.fromValue(order.estatus)
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Orden #${order.id.take(6)}",
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(statusEnum.label, fontWeight = FontWeight.SemiBold)
                        }
                        if (statusEnum == OrderStatus.LISTO) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("¡Tu pedido está listo para recoger en caja!")
                            }
                        }
                        Text(
                            text = "Total: $${String.format(Locale.US, "%.2f", order.total)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CafeteriaTabContent(
    modifier: Modifier,
    uiState: FastEatUiState,
    menuItems: List<MenuItem>,
    orders: List<Orden>,
    onAdvanceOrder: (Orden) -> Unit,
    onToggleAvailability: (MenuItem) -> Unit,
    onSaveDish: (
        existing: MenuItem?,
        nombre: String,
        descripcion: String,
        precioText: String,
        categoria: String,
        disponible: Boolean,
        photoUri: Uri?,
        manualPhotoUrl: String
    ) -> Unit
) {
    var editingItem by remember { mutableStateOf<MenuItem?>(null) }
    var nombre by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var precioText by remember { mutableStateOf("") }
    var categoria by remember { mutableStateOf("Comidas") }
    var disponible by remember { mutableStateOf(true) }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var manualPhotoUrl by remember { mutableStateOf("") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            photoUri = uri
        }
    }

    fun startEdit(item: MenuItem?) {
        editingItem = item
        nombre = item?.nombre.orEmpty()
        descripcion = item?.descripcion.orEmpty()
        precioText = item?.precio?.takeIf { it > 0.0 }?.toString().orEmpty()
        categoria = item?.categoria?.ifBlank { "Comidas" } ?: "Comidas"
        disponible = item?.disponible ?: true
        photoUri = null
        manualPhotoUrl = item?.foto_url.orEmpty()
    }

    val flow = listOf(
        OrderStatus.RECIBIDO,
        OrderStatus.PREPARANDO,
        OrderStatus.LISTO,
        OrderStatus.ENTREGADO
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Comandas en tiempo real (${orders.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        if (orders.isEmpty()) {
            item {
                Text("No hay órdenes registradas por el momento.")
            }
        } else {
            items(orders, key = { it.id }) { order ->
                val currentStatus = OrderStatus.fromValue(order.estatus)
                val idx = flow.indexOf(currentStatus)
                val nextStatus = if (idx in 0 until flow.lastIndex) flow[idx + 1] else null

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Orden #${order.id.take(6)} · Estatus: ${order.estatus}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Cliente: ${order.usuario_id}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        order.items.forEach { entry ->
                            Text("• ${entry.cantidad}x ${entry.nombre} ($${String.format(Locale.US, "%.2f", entry.precio_unitario)})")
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Total: $${String.format(Locale.US, "%.2f", order.total)}",
                            fontWeight = FontWeight.SemiBold
                        )
                        if (nextStatus != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(onClick = { onAdvanceOrder(order) }) {
                                Text("Cambiar a '${nextStatus.value}'")
                            }
                        }
                    }
                }
            }
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (editingItem == null) "Nuevo platillo en menú" else "Editar platillo: ${editingItem?.nombre}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = nombre,
                        onValueChange = { nombre = it },
                        label = { Text("Nombre del platillo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = descripcion,
                        onValueChange = { descripcion = it },
                        label = { Text("Descripción / ingredientes") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = precioText,
                        onValueChange = { precioText = it },
                        label = { Text("Precio (ej. 45.0)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = categoria,
                        onValueChange = { categoria = it },
                        label = { Text("Categoría (Desayunos, Comidas, Bebidas, Snacks)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = manualPhotoUrl,
                        onValueChange = { manualPhotoUrl = it },
                        label = { Text("URL de foto (opcional si subes desde galería)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = { photoPickerLauncher.launch("image/*") }) {
                            Text(if (photoUri == null) "Seleccionar foto" else "Cambiar foto")
                        }
                        if (photoUri != null) {
                            Text("Foto lista para subir", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Disponible para venta", modifier = Modifier.weight(1f))
                        Switch(checked = disponible, onCheckedChange = { disponible = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        var wasSavingDish by remember { mutableStateOf(false) }
                        LaunchedEffect(uiState.isSavingDish) {
                            if (wasSavingDish && !uiState.isSavingDish && uiState.bannerMessage?.startsWith("Error") != true) {
                                startEdit(null)
                            }
                            wasSavingDish = uiState.isSavingDish
                        }
                        Button(
                            onClick = {
                                onSaveDish(
                                    editingItem,
                                    nombre,
                                    descripcion,
                                    precioText,
                                    categoria,
                                    disponible,
                                    photoUri,
                                    manualPhotoUrl
                                )
                            },
                            enabled = !uiState.isSavingDish
                        ) {
                            Text(if (uiState.isSavingDish) "Guardando..." else "Guardar en menú")
                        }
                        if (editingItem != null) {
                            OutlinedButton(onClick = { startEdit(null) }) {
                                Text("Cancelar")
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Gestión de disponibilidad (${menuItems.size} platillos)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        items(menuItems, key = { "manage_${it.id}" }) { dish ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(dish.nombre, fontWeight = FontWeight.SemiBold)
                        Text(
                            "$${String.format(Locale.US, "%.2f", dish.precio)} · ${dish.categoria} · ${if (dish.disponible) "Disponible" else "Agotado"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    TextButton(onClick = { startEdit(dish) }) {
                        Text("Editar")
                    }
                    Switch(
                        checked = dish.disponible,
                        onCheckedChange = { onToggleAvailability(dish) }
                    )
                }
            }
        }
    }
}
