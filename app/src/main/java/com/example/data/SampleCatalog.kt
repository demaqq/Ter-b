package com.example.data

import android.content.Context
import com.example.model.Store
import org.json.JSONArray
import org.json.JSONObject

/** Invented sample shops. The same file is loaded into Firestore by firebase/seed.mjs. */
object SampleCatalog {
    fun load(context: Context): List<Store> =
        parse(context.assets.open("sample_catalog.json").bufferedReader().use { it.readText() })

    fun parse(json: String): List<Store> {
        val stores = JSONObject(json).getJSONObject("stores").toMap()
        return stores.keys.sorted().mapNotNull { OrderMapper.storeFromMap(it, stores.map(it)) }
    }

    private fun JSONObject.toMap(): Map<String, Any?> = keys().asSequence().associateWith { unwrap(get(it)) }
    private fun unwrap(v: Any?): Any? = when (v) {
        is JSONObject -> v.toMap()
        is JSONArray -> (0 until v.length()).map { unwrap(v.get(it)) }
        JSONObject.NULL -> null
        else -> v
    }
}
