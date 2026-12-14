package com.itq.fasteat

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName

data class MenuItem(
    @DocumentId val id: String = "",
    val nombre: String = "",
    val descripcion: String = "",
    val precio: Double = 0.0,
    val foto_url: String = "",
    @get:PropertyName("disponible") @set:PropertyName("disponible")
    val disponible: Boolean = true,
    val categoria: String = ""
)

data class OrderItemEntry(
    val menu_item_id: String = "",
    val nombre: String = "",
    val precio_unitario: Double = 0.0,
    val cantidad: Int = 1
)

data class Orden(
    @DocumentId val id: String = "",
    val usuario_id: String = "",
    val items: List<OrderItemEntry> = emptyList(),
    val total: Double = 0.0,
    val estatus: String = "recibido", // recibido | preparando | listo | entregado
    val timestamp: Timestamp? = null
)

data class CartLine(
    val item: MenuItem,
    val cantidad: Int
)

enum class OrderStatus(val value: String, val label: String) {
    RECIBIDO("recibido", "Recibido"),
    PREPARANDO("preparando", "Preparando"),
    LISTO("listo", "Listo para recoger"),
    ENTREGADO("entregado", "Entregado");

    companion object {
        fun fromValue(raw: String): OrderStatus =
            entries.find { it.value.equals(raw, ignoreCase = true) } ?: RECIBIDO
    }
}
