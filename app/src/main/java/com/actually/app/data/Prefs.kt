package com.actually.app.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONArray
import org.json.JSONObject

/**
 * Stockage local. Les clés API sont chiffrées (Android Keystore + AES-256),
 * le reste (centres d'intérêt, cache, signets, thème) est en préférences classiques.
 */
class Prefs(context: Context) {

    private val plain = context.getSharedPreferences("actually", Context.MODE_PRIVATE)

    private val secure = EncryptedSharedPreferences.create(
        context,
        "actually_secure",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    fun apiKey(p: Provider): String = secure.getString("key_${p.name}", "") ?: ""
    fun setApiKey(p: Provider, value: String) {
        secure.edit().putString("key_${p.name}", value.trim()).apply()
    }

    fun model(p: Provider): String =
        plain.getString("model_${p.name}", null)?.takeIf { it.isNotBlank() } ?: p.defaultModel

    fun setModel(p: Provider, value: String) {
        plain.edit().putString("model_${p.name}", value.trim()).apply()
    }

    var provider: Provider
        get() = plain.getString("provider", null)
            ?.let { n -> Provider.values().firstOrNull { it.name == n } }
            ?: Provider.GEMINI
        set(value) {
            plain.edit().putString("provider", value.name).apply()
        }

    var themeMode: ThemeMode
        get() = plain.getString("theme", null)
            ?.let { n -> ThemeMode.values().firstOrNull { it.name == n } }
            ?: ThemeMode.DARK
        set(value) {
            plain.edit().putString("theme", value.name).apply()
        }

    var onboarded: Boolean
        get() = plain.getBoolean("onboarded", false)
        set(value) {
            plain.edit().putBoolean("onboarded", value).apply()
        }

    var interests: List<String>
        get() = runCatching {
            val a = JSONArray(plain.getString("interests", "[]"))
            List(a.length()) { a.getString(it) }
        }.getOrDefault(emptyList())
        set(value) {
            plain.edit().putString("interests", JSONArray(value).toString()).apply()
        }

    var cacheTime: Long
        get() = plain.getLong("cache_time", 0L)
        set(value) {
            plain.edit().putLong("cache_time", value).apply()
        }

    var cache: List<NewsItem>
        get() = fromJson(plain.getString("cache", null))
        set(value) {
            plain.edit().putString("cache", toJson(value)).apply()
        }

    var bookmarks: List<NewsItem>
        get() = fromJson(plain.getString("bookmarks", null))
        set(value) {
            plain.edit().putString("bookmarks", toJson(value)).apply()
        }

    private fun toJson(list: List<NewsItem>): String {
        val a = JSONArray()
        for (n in list) {
            val srcs = JSONArray()
            for (s in n.sources) {
                srcs.put(JSONObject().put("title", s.title).put("url", s.url))
            }
            a.put(
                JSONObject()
                    .put("title", n.title)
                    .put("summary", n.summary)
                    .put("topic", n.topic)
                    .put("sources", srcs),
            )
        }
        return a.toString()
    }

    private fun fromJson(s: String?): List<NewsItem> = runCatching {
        val a = JSONArray(s ?: "[]")
        List(a.length()) { i ->
            val o = a.getJSONObject(i)
            val srcs = o.getJSONArray("sources")
            NewsItem(
                title = o.getString("title"),
                summary = o.getString("summary"),
                sources = List(srcs.length()) { j ->
                    val so = srcs.getJSONObject(j)
                    Source(so.getString("title"), so.getString("url"))
                },
                topic = o.optString("topic"),
            )
        }
    }.getOrDefault(emptyList())
}
