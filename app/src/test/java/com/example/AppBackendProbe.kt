package com.example.data

import com.example.model.AppConfig
import com.example.model.DriverProfile

/** Demo backend with a switch for "no internet". */
class AppBackendProbe(private val real: DemoBackend) : TerbBackend by real {
    var offline = false
    override suspend fun placeOrder(uid: String, order: NewOrder, config: AppConfig): String {
        if (offline) throw BackendException("err_network")
        return real.placeOrder(uid, order, config)
    }
    override suspend fun saveDriver(uid: String, driver: DriverProfile) {
        if (offline) throw BackendException("err_network")
        real.saveDriver(uid, driver)
    }
}
