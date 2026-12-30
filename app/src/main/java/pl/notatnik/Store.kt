package pl.notatnik

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Dane trzymane lokalnie w SharedPreferences jako JSON. */
object Store {
    fun load(c: Context, key: String): MutableList<JSONObject> {
        val a = JSONArray(c.getSharedPreferences("data", 0).getString(key, "[]"))
        return MutableList(a.length()) { a.getJSONObject(it) }
    }

    fun save(c: Context, key: String, list: List<JSONObject>) {
        c.getSharedPreferences("data", 0).edit().putString(key, JSONArray(list).toString()).apply()
        InfoWidget.refresh(c)
    }
}
