package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.model.Language
import org.json.JSONArray
import org.json.JSONObject

/** Small on-device settings: language, theme, favourites, chosen address and the open cart. */
class Prefs(private val p: SharedPreferences) {
    constructor(context: Context) : this(context.getSharedPreferences("terb", Context.MODE_PRIVATE))

    var language: Language
        get() = Language.entries.firstOrNull { it.code == p.getString("lang", null) } ?: Language.AMHARIC
        set(v) = p.edit { putString("lang", v.code) }

    var darkTheme: Boolean
        get() = p.getBoolean("dark", false)
        set(v) = p.edit { putBoolean("dark", v) }

    var favorites: Set<String>
        get() = p.getStringSet("favorites", emptySet()).orEmpty().toSet()
        set(v) = p.edit { putStringSet("favorites", v) }

    var addressId: String
        get() = p.getString("address", "").orEmpty()
        set(v) = p.edit { putString("address", v) }

    var instructions: String
        get() = p.getString("instructions", "").orEmpty()
        set(v) = p.edit { putString("instructions", v) }

    /** Only ids and quantities are kept; names and prices always come from the live menu. */
    var cart: SavedCart
        get() = runCatching {
            val o = JSONObject(p.getString("cart", null) ?: return SavedCart())
            val lines = o.getJSONArray("lines")
            SavedCart(o.getString("store"), (0 until lines.length()).map {
                val l = lines.getJSONObject(it)
                SavedLine(l.getString("id"), l.getInt("qty"), l.optString("note"))
            })
        }.getOrDefault(SavedCart())
        set(v) = p.edit {
            putString("cart", JSONObject().put("store", v.storeId).put("lines", JSONArray(v.lines.map {
                JSONObject().put("id", it.itemId).put("qty", it.quantity).put("note", it.note)
            })).toString())
        }
}

data class SavedLine(val itemId: String, val quantity: Int, val note: String = "")
data class SavedCart(val storeId: String = "", val lines: List<SavedLine> = emptyList())
