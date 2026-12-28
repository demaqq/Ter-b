package com.example

import android.content.SharedPreferences
import com.example.data.local.dao.AddressDao
import com.example.data.local.entity.SavedAddressEntity
import com.example.model.GeoCoordinate
import com.example.ui.viewmodel.Device
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakePreferences : SharedPreferences {
    private val map = mutableMapOf<String, Any?>()
    override fun getAll(): MutableMap<String, *> = map
    override fun getString(k: String, d: String?) = map[k] as String? ?: d
    @Suppress("UNCHECKED_CAST") override fun getStringSet(k: String, d: MutableSet<String>?) = map[k] as MutableSet<String>? ?: d
    override fun getInt(k: String, d: Int) = map[k] as Int? ?: d
    override fun getLong(k: String, d: Long) = map[k] as Long? ?: d
    override fun getFloat(k: String, d: Float) = map[k] as Float? ?: d
    override fun getBoolean(k: String, d: Boolean) = map[k] as Boolean? ?: d
    override fun contains(k: String) = k in map
    override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    override fun edit() = object : SharedPreferences.Editor {
        private fun put(k: String, v: Any?) = apply { map[k] = v }
        override fun putString(k: String, v: String?) = put(k, v)
        override fun putStringSet(k: String, v: MutableSet<String>?) = put(k, v)
        override fun putInt(k: String, v: Int) = put(k, v)
        override fun putLong(k: String, v: Long) = put(k, v)
        override fun putFloat(k: String, v: Float) = put(k, v)
        override fun putBoolean(k: String, v: Boolean) = put(k, v)
        override fun remove(k: String) = apply { map.remove(k) }
        override fun clear() = apply { map.clear() }
        override fun commit() = true
        override fun apply() = Unit
    }
}

class FakeAddresses : AddressDao {
    private val all = MutableStateFlow<List<SavedAddressEntity>>(emptyList())
    override fun getAllAddresses() = all
    override suspend fun insertAddress(address: SavedAddressEntity) = all.update { it + address }
    override suspend fun deleteAddress(id: String) = all.update { l -> l.filterNot { it.id == id } }
    override suspend fun deleteAll() { all.value = emptyList() }
}

class FakeDevice : Device {
    val notifications = mutableListOf<String>()
    var sharing: List<String> = emptyList()
    override fun notify(id: String, title: String, text: String) { notifications += title }
    override fun shareLocation(orderIds: List<String>) { sharing = orderIds }
    override suspend fun location(): GeoCoordinate? = null
}
