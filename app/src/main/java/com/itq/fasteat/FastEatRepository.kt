package com.itq.fasteat

import android.net.Uri
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FastEatRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    fun observeMenuItems(): Flow<List<MenuItem>> = callbackFlow {
        val reg = db.collection("menu_items")
            .orderBy("nombre", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(MenuItem::class.java)?.copy(id = doc.id)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeOrders(): Flow<List<Orden>> = callbackFlow {
        val reg = db.collection("ordenes")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(Orden::class.java)?.copy(id = doc.id)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun uploadDishPhoto(imageUri: Uri): String {
        val fileName = "menu_photos/${UUID.randomUUID()}.jpg"
        val ref = storage.reference.child(fileName)
        ref.putFile(imageUri).await()
        return ref.downloadUrl.await().toString()
    }

    suspend fun saveMenuItem(
        existingId: String?,
        nombre: String,
        descripcion: String,
        precio: Double,
        categoria: String,
        disponible: Boolean,
        fotoUrl: String
    ) {
        val payload = hashMapOf(
            "nombre" to nombre.trim(),
            "descripcion" to descripcion.trim(),
            "precio" to precio,
            "categoria" to categoria.trim(),
            "disponible" to disponible,
            "foto_url" to fotoUrl.trim()
        )
        if (existingId.isNullOrBlank()) {
            db.collection("menu_items").add(payload).await()
        } else {
            db.collection("menu_items").document(existingId).set(payload).await()
        }
    }

    suspend fun toggleMenuItemAvailability(itemId: String, disponible: Boolean) {
        db.collection("menu_items")
            .document(itemId)
            .update("disponible", disponible)
            .await()
    }

    suspend fun createOrder(
        usuarioId: String,
        cart: List<CartLine>
    ): String {
        val total = cart.sumOf { it.item.precio * it.cantidad }
        val orderData = hashMapOf(
            "usuario_id" to usuarioId,
            "items" to cart.map { line ->
                hashMapOf(
                    "menu_item_id" to line.item.id,
                    "nombre" to line.item.nombre,
                    "precio_unitario" to line.item.precio,
                    "cantidad" to line.cantidad
                )
            },
            "total" to total,
            "estatus" to OrderStatus.RECIBIDO.value,
            "timestamp" to Timestamp.now()
        )
        val docRef = db.collection("ordenes").add(orderData).await()
        return docRef.id
    }

    suspend fun updateOrderStatus(orderId: String, nextStatus: OrderStatus) {
        val updates = mutableMapOf<String, Any>("estatus" to nextStatus.value)
        if (nextStatus == OrderStatus.LISTO) {
            updates["notificacion_listo_pendiente"] = true
            updates["notificacion_timestamp"] = Timestamp.now()
        }
        db.collection("ordenes").document(orderId).update(updates).await()
    }
}
