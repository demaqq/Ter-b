package com.example

import com.example.data.CatalogRepository
import com.example.model.DeliveryVehicleType
import com.example.model.Language
import com.example.model.TerbStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun allStores_haveValidAddisAbabaCoordinates() {
        assertTrue(CatalogRepository.stores.isNotEmpty())
        CatalogRepository.stores.forEach { store ->
            assertTrue("Store ${store.id} lat out of Addis range", store.coordinate.lat in 8.8..9.2)
            assertTrue("Store ${store.id} lng out of Addis range", store.coordinate.lng in 38.6..39.0)
            assertTrue("Store ${store.id} should have menu items", store.menuItems.isNotEmpty())
            assertNotNull(CatalogRepository.getStoreById(store.id))
        }
    }

    @Test
    fun allLandmarks_haveValidAddisAbabaCoordinates() {
        assertTrue(CatalogRepository.addisLandmarks.isNotEmpty())
        CatalogRepository.addisLandmarks.forEach { lm ->
            assertTrue("Landmark ${lm.id} lat out of Addis range", lm.coordinate.lat in 8.8..9.2)
            assertTrue("Landmark ${lm.id} lng out of Addis range", lm.coordinate.lng in 38.6..39.0)
        }
    }

    @Test
    fun deliveryVehicles_havePositiveFeesAndSpeedFactors() {
        DeliveryVehicleType.values().forEach { vehicle ->
            assertTrue("Fee must be positive for ${vehicle.name}", vehicle.baseFeeEtb > 0.0)
            assertTrue("Speed factor must be positive for ${vehicle.name}", vehicle.speedFactor > 0f)
            assertTrue("Capacity must be positive for ${vehicle.name}", vehicle.capacityKg > 0)
        }
        assertTrue(DeliveryVehicleType.BICYCLE.baseFeeEtb < DeliveryVehicleType.CAR_VAN.baseFeeEtb)
    }

    @Test
    fun coreStrings_existAcrossAllLanguages() {
        val keys = listOf("home", "map_tab", "track_tab", "express_pkg", "wallet", "profile", "checkout")
        Language.values().forEach { lang ->
            keys.forEach { key ->
                val value = TerbStrings.get(key, lang)
                assertFalse("Missing string for $key in $lang", value.isBlank() || value == key)
            }
        }
    }

    @Test
    fun cartPricingMath_usesSelectedVehicleFee() {
        val subtotal = 480.0
        val tip = 20.0
        val bikeTotal = subtotal + DeliveryVehicleType.BICYCLE.baseFeeEtb + tip
        val vanTotal = subtotal + DeliveryVehicleType.CAR_VAN.baseFeeEtb + tip
        assertEquals(530.0, bikeTotal, 0.001)
        assertEquals(620.0, vanTotal, 0.001)
    }
}
