package com.itq.fasteat

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class FastEatUiState(
    val selectedTab: Int = 0, // 0: Cliente, 1: Cafetería
    val selectedCategory: String = "Todos",
    val cart: List<CartLine> = emptyList(),
    val distanceKm: Double? = null,
    val isCheckingLocation: Boolean = false,
    val isSubmittingOrder: Boolean = false,
    val isSavingDish: Boolean = false,
    val usuarioId: String = "l24141350@queretaro.tecnm.mx",
    val activeOrderId: String? = null,
    val bannerMessage: String? = null
) {
    val cartTotal: Double
        get() = cart.sumOf { it.item.precio * it.cantidad }

    val cartItemCount: Int
        get() = cart.sumOf { it.cantidad }

    val withinCampusRadius: Boolean
        get() = CampusGeofenceHelper.isWithinCampusRadius(distanceKm)

    val canConfirmOrder: Boolean
        get() = cart.isNotEmpty() && withinCampusRadius && !isSubmittingOrder
}

class FastEatViewModel(
    private val repository: FastEatRepository = FastEatRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(FastEatUiState())
    val uiState: StateFlow<FastEatUiState> = _uiState.asStateFlow()

    val menuItems: StateFlow<List<MenuItem>> = repository.observeMenuItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orders: StateFlow<List<Orden>> = repository.observeOrders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredAvailableMenu: StateFlow<List<MenuItem>> = combine(
        menuItems,
        _uiState
    ) { items, state ->
        items.filter { item ->
            item.disponible && (
                state.selectedCategory.equals("Todos", ignoreCase = true) ||
                    item.categoria.equals(state.selectedCategory, ignoreCase = true)
                )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectTab(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
    }

    fun selectCategory(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    fun refreshLocation(context: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingLocation = true) }
            val dist = CampusGeofenceHelper.getDistanceToCampusKm(context)
            _uiState.update { state ->
                val msg = if (dist == null) {
                    "No se pudo obtener la ubicación GPS. Activa la ubicación e inténtalo de nuevo."
                } else if (dist < CampusGeofenceHelper.MAX_DISTANCE_KM) {
                    "Ubicación verificada (${String.format(Locale.US, "%.2f", dist)} km del campus). Pedidos habilitados."
                } else {
                    "Estás a ${String.format(Locale.US, "%.2f", dist)} km del campus (límite < ${CampusGeofenceHelper.MAX_DISTANCE_KM} km)."
                }
                state.copy(
                    distanceKm = dist,
                    isCheckingLocation = false,
                    bannerMessage = msg
                )
            }
        }
    }

    fun addToCart(item: MenuItem) {
        if (!item.disponible) {
            _uiState.update { it.copy(bannerMessage = "${item.nombre} no está disponible por el momento.") }
            return
        }
        _uiState.update { state ->
            val existing = state.cart.find { it.item.id == item.id }
            val updatedCart = if (existing == null) {
                state.cart + CartLine(item = item, cantidad = 1)
            } else {
                state.cart.map { line ->
                    if (line.item.id == item.id) line.copy(cantidad = line.cantidad + 1) else line
                }
            }
            state.copy(cart = updatedCart, bannerMessage = "Agregado: ${item.nombre}")
        }
    }

    fun updateCartQuantity(itemId: String, delta: Int) {
        _uiState.update { state ->
            val updated = state.cart.mapNotNull { line ->
                if (line.item.id == itemId) {
                    val nextQty = line.cantidad + delta
                    if (nextQty <= 0) null else line.copy(cantidad = nextQty)
                } else {
                    line
                }
            }
            state.copy(cart = updated)
        }
    }

    fun confirmOrder() {
        val current = _uiState.value
        if (!current.canConfirmOrder) {
            _uiState.update {
                it.copy(
                    bannerMessage = if (!current.withinCampusRadius) {
                        "Debes estar a menos de ${CampusGeofenceHelper.MAX_DISTANCE_KM} km del campus para confirmar."
                    } else {
                        "Agrega al menos un platillo al carrito."
                    }
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingOrder = true) }
            try {
                val newOrderId = repository.createOrder(
                    usuarioId = current.usuarioId,
                    cart = current.cart
                )
                _uiState.update {
                    it.copy(
                        cart = emptyList(),
                        activeOrderId = newOrderId,
                        isSubmittingOrder = false,
                        bannerMessage = "Pedido #${newOrderId.take(6)} enviado a cocina (estatus: recibido)."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmittingOrder = false,
                        bannerMessage = "Error al crear pedido: ${e.message ?: "error desconocido"}"
                    )
                }
            }
        }
    }

    fun toggleDishAvailability(item: MenuItem) {
        viewModelScope.launch {
            try {
                repository.toggleMenuItemAvailability(item.id, !item.disponible)
                val nextStateText = if (!item.disponible) "disponible" else "no disponible"
                _uiState.update {
                    it.copy(bannerMessage = "${item.nombre} marcado como $nextStateText.")
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(bannerMessage = "No se pudo actualizar disponibilidad: ${e.message}")
                }
            }
        }
    }

    fun saveDish(
        existingItem: MenuItem?,
        nombre: String,
        descripcion: String,
        precioText: String,
        categoria: String,
        disponible: Boolean,
        selectedPhotoUri: Uri?,
        manualPhotoUrl: String
    ) {
        val precio = precioText.toDoubleOrNull()
        if (nombre.isBlank() || precio == null || precio <= 0.0 || categoria.isBlank()) {
            _uiState.update {
                it.copy(bannerMessage = "Completa nombre, categoría y un precio válido mayor a 0.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingDish = true) }
            try {
                val finalPhotoUrl = if (selectedPhotoUri != null) {
                    repository.uploadDishPhoto(selectedPhotoUri)
                } else {
                    manualPhotoUrl.trim()
                }

                repository.saveMenuItem(
                    existingId = existingItem?.id,
                    nombre = nombre,
                    descripcion = descripcion,
                    precio = precio,
                    categoria = categoria,
                    disponible = disponible,
                    fotoUrl = finalPhotoUrl
                )

                _uiState.update {
                    it.copy(
                        isSavingDish = false,
                        bannerMessage = if (existingItem == null) {
                            "Platillo '${nombre.trim()}' agregado al menú."
                        } else {
                            "Platillo '${nombre.trim()}' actualizado."
                        }
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSavingDish = false,
                        bannerMessage = "Error al guardar platillo: ${e.message}"
                    )
                }
            }
        }
    }

    fun advanceOrderStatus(order: Orden) {
        val flow = listOf(
            OrderStatus.RECIBIDO,
            OrderStatus.PREPARANDO,
            OrderStatus.LISTO,
            OrderStatus.ENTREGADO
        )
        val currentEnum = OrderStatus.fromValue(order.estatus)
        val idx = flow.indexOf(currentEnum)
        if (idx < 0 || idx >= flow.lastIndex) return
        val nextStatus = flow[idx + 1]

        viewModelScope.launch {
            try {
                repository.updateOrderStatus(order.id, nextStatus)
                val alertText = if (nextStatus == OrderStatus.LISTO) {
                    "Orden #${order.id.take(6)} marcada como 'Listo para recoger' (alerta FCM disparada)."
                } else {
                    "Orden #${order.id.take(6)} actualizada a '${nextStatus.value}'."
                }
                _uiState.update { it.copy(bannerMessage = alertText) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(bannerMessage = "Error al actualizar estatus: ${e.message}")
                }
            }
        }
    }
}
