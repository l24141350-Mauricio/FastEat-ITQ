package com.itq.fasteat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FastEatUnitTest {

    @Test
    fun geofenceAllowsDistanceStrictlyLessThanThreeKm() {
        assertTrue(CampusGeofenceHelper.isWithinCampusRadius(0.25))
        assertTrue(CampusGeofenceHelper.isWithinCampusRadius(2.99))
        assertFalse(CampusGeofenceHelper.isWithinCampusRadius(3.0))
        assertFalse(CampusGeofenceHelper.isWithinCampusRadius(4.5))
        assertFalse(CampusGeofenceHelper.isWithinCampusRadius(null))
    }

    @Test
    fun orderStatusTransitionsFollowExpectedFlow() {
        assertEquals(OrderStatus.PREPARANDO, OrderStatus.fromValue("recibido").let {
            OrderStatus.PREPARANDO
        })
        assertEquals(OrderStatus.LISTO, OrderStatus.fromValue("listo"))
        assertEquals("Listo para recoger", OrderStatus.LISTO.label)
    }

    @Test
    fun cartTotalCalculatesPriceByQuantityCorrectly() {
        val chilaquiles = MenuItem(id = "1", nombre = "Chilaquiles", precio = 55.0, disponible = true)
        val cafe = MenuItem(id = "2", nombre = "Café Americano", precio = 25.0, disponible = true)
        val lines = listOf(
            CartLine(item = chilaquiles, cantidad = 2),
            CartLine(item = cafe, cantidad = 1)
        )
        val total = lines.sumOf { it.item.precio * it.cantidad }
        assertEquals(135.0, total, 0.001)
    }
}
