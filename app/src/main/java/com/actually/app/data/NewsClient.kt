package com.actually.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Erreur renvoyée par l'API de l'IA (le code HTTP permet d'afficher un message clair). */
class ApiException(val code: Int, message: String) : IOException(message)

/**
 * Interroge l'IA choisie AVEC son outil de recherche web intégré, puis associe
 * chaque actualité aux pages web que l'IA a réellement consultées (citations).
 */
object NewsClient {

    private val http = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .callTimeout(240, TimeUnit.SECONDS)
        .build()

    private val JSON_TYPE = "application/json; charset=utf-8".toMediaType()

    // ------------------------------------------------------------ API publique

    suspend fun fetch(
        provider: Provider,
        apiKey: String,
        model: String,
        interests: List<String>,
    ): List<NewsItem> = withContext(Dispatchers.IO) {
        parse(ask(provider, apiKey, model, buildPrompt(interests)))
    }

    /** Liste les modèles que la clé peut utiliser (et qui gèrent la recherche web). */
    suspend fun listModels(provider: Provider, apiKey: String): List<ModelInfo> =
        withContext(Dispatchers.IO) {
            val list = when (provider) {
                Provider.GEMINI -> listGemini(apiKey)
                Provider.CLAUDE -> listClaude(apiKey)
                Provider.OPENAI -> listOpenAi(apiKey)
            }
            list.sortedWith(compareBy<ModelInfo> { rank(it.hint) }.thenByDescending { it.id })
        }

    /** Fait une vraie petite recherche web pour vérifier que le modèle répond avec cette clé. */
    suspend fun test(provider: Provider, apiKey: String, model: String) =
        withContext(Dispatchers.IO) {
            val raw = ask(
                provider, apiKey, model,
                "Cherche sur le web la date d'aujourd'hui et réponds en une seule phrase très courte.",
            )
            if (raw.text.isBlank()) throw IOException("Réponse vide.")
        }

    private fun ask(provider: Provider, key: String, model: String, prompt: String): RawAnswer =
        when (provider) {
            Provider.GEMINI -> gemini(key, model, prompt)
            Provider.CLAUDE -> claude(key, model, prompt)
            Provider.OPENAI -> openai(key, model, prompt)
        }

    // ------------------------------------------------------------ Prompt

    private fun buildPrompt(interests: List<String>): String {
        val today = LocalDate.now().format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH))
        return """
Nous sommes le $today. Tu es un journaliste de veille.
Centres d'intérêt de l'utilisateur : ${interests.joinToString(", ")}.

Mission : grâce à la recherche web, trouve entre 6 et 10 actualités importantes et récentes (idéalement des derniers jours), réparties entre ces centres d'intérêt.

Règles :
- Chaque information doit être vérifiée sur une source fiable que tu as réellement consultée pendant ta recherche. N'invente rien. Si tu ne trouves aucune source pour une actualité, ne l'écris pas.
- Recoupe avec plusieurs sources quand c'est possible.
- Écris en français, de façon factuelle et neutre.

Format STRICT, sans introduction ni conclusion :
## Titre court de l'actualité
Sujet : <un seul des centres d'intérêt ci-dessus, recopié tel quel>
Résumé en 2 à 3 phrases, chaque affirmation appuyée par ta recherche.
        """.trimIndent()
    }

    // ------------------------------------------------------------ Gemini

    private fun gemini(key: String, model: String, prompt: String): RawAnswer {
        val body = JSONObject()
            .put(
                "contents",
                JSONArray().put(
                    JSONObject().put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", prompt))),
                ),
            )
            .put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))

        val res = post(
            "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent",
            mapOf("x-goog-api-key" to key),
            body,
        )
        val cand = res.optJSONArray("candidates")?.optJSONObject(0)
            ?: throw IOException("Réponse vide de Gemini (contenu bloqué ?).")

        val parts = cand.optJSONObject("content")?.optJSONArray("parts")
        val text = buildString {
            if (parts != null) for (i in 0 until parts.length()) append(parts.getJSONObject(i).optString("text"))
        }

        val gm = cand.optJSONObject("groundingMetadata")
        val chunks = gm?.optJSONArray("groundingChunks")
        val sources = List(chunks?.length() ?: 0) { i ->
            val web = chunks!!.getJSONObject(i).optJSONObject("web")
            Source(
                web?.optString("title").orEmpty().ifBlank { "Source" },
                web?.optString("uri").orEmpty(),
            )
        }

        // Les index de Gemini sont en octets UTF-8 : on les convertit en index de caractères.
        val bytes = text.toByteArray(Charsets.UTF_8)
        fun charIndex(b: Int) = String(bytes, 0, b.coerceIn(0, bytes.size), Charsets.UTF_8).length

        val cites = mutableListOf<Cite>()
        val supports = gm?.optJSONArray("groundingSupports")
        for (i in 0 until (supports?.length() ?: 0)) {
            val s = supports!!.getJSONObject(i)
            val seg = s.optJSONObject("segment") ?: continue
            val a = charIndex(seg.optInt("startIndex", 0))
            val b = charIndex(seg.optInt("endIndex", 0))
            val idx = s.optJSONArray("groundingChunkIndices") ?: continue
            for (j in 0 until idx.length()) {
                val src = sources.getOrNull(idx.getInt(j)) ?: continue
                if (src.url.isNotBlank()) cites += Cite(a, b, src)
            }
        }
        return RawAnswer(text, cites)
    }

    // ------------------------------------------------------------ Claude

    private fun claude(key: String, model: String, prompt: String): RawAnswer {
        val messages = JSONArray().put(JSONObject().put("role", "user").put("content", prompt))
        val sb = StringBuilder()
        val cites = mutableListOf<Cite>()

        repeat(4) {
            val body = JSONObject()
                .put("model", model)
                .put("max_tokens", 4096)
                .put(
                    "tools",
                    JSONArray().put(
                        JSONObject()
                            .put("type", "web_search_20250305")
                            .put("name", "web_search")
                            .put("max_uses", 6),
                    ),
                )
                .put("messages", messages)

            val res = post(
                "https://api.anthropic.com/v1/messages",
                mapOf("x-api-key" to key, "anthropic-version" to "2023-06-01"),
                body,
            )
            val content = res.optJSONArray("content") ?: JSONArray()
            for (i in 0 until content.length()) {
                val block = content.getJSONObject(i)
                if (block.optString("type") != "text") continue
                val start = sb.length
                sb.append(block.optString("text"))
                val end = sb.length
                val cs = block.optJSONArray("citations")
                for (j in 0 until (cs?.length() ?: 0)) {
                    val c = cs!!.getJSONObject(j)
                    val url = c.optString("url")
                    if (url.isNotBlank()) {
                        cites += Cite(start, end, Source(c.optString("title").ifBlank { url }, url))
                    }
                }
            }
            // Si la recherche a été mise en pause côté serveur, on relance pour obtenir la suite.
            if (res.optString("stop_reason") != "pause_turn") return RawAnswer(sb.toString(), cites)
            messages.put(JSONObject().put("role", "assistant").put("content", content))
        }
        return RawAnswer(sb.toString(), cites)
    }

    // ------------------------------------------------------------ OpenAI

    private fun openai(key: String, model: String, prompt: String): RawAnswer {
        val body = JSONObject()
            .put("model", model)
            .put("input", prompt)
            .put("tools", JSONArray().put(JSONObject().put("type", "web_search")))

        val res = post(
            "https://api.openai.com/v1/responses",
            mapOf("Authorization" to "Bearer $key"),
            body,
        )
        val out = res.optJSONArray("output") ?: JSONArray()
        val sb = StringBuilder()
        val cites = mutableListOf<Cite>()

        for (i in 0 until out.length()) {
            val item = out.getJSONObject(i)
            if (item.optString("type") != "message") continue
            val content = item.optJSONArray("content") ?: continue
            for (j in 0 until content.length()) {
                val c = content.getJSONObject(j)
                if (c.optString("type") != "output_text") continue
                val base = sb.length
                sb.append(c.optString("text"))
                val anns = c.optJSONArray("annotations") ?: continue
                for (k in 0 until anns.length()) {
                    val a = anns.getJSONObject(k)
                    if (a.optString("type") != "url_citation") continue
                    val url = a.optString("url")
                        .removeSuffix("?utm_source=openai")
                        .removeSuffix("&utm_source=openai")
                    if (url.isBlank()) continue
                    cites += Cite(
                        base + a.optInt("start_index"),
                        base + a.optInt("end_index"),
                        Source(a.optString("title").ifBlank { url }, url),
                    )
                }
            }
        }
        return RawAnswer(sb.toString(), cites)
    }

    // ------------------------------------------------------------ Liste des modèles

    private val geminiExcluded = listOf(
        "embedding", "tts", "image", "live", "audio", "robotics", "computer-use",
        "vision", "-exp", "gemini-1.",
    )

    private fun listGemini(key: String): List<ModelInfo> {
        val res = get(
            "https://generativelanguage.googleapis.com/v1beta/models?pageSize=200",
            mapOf("x-goog-api-key" to key),
        )
        val arr = res.optJSONArray("models") ?: JSONArray()
        val out = mutableListOf<ModelInfo>()
        for (i in 0 until arr.length()) {
            val m = arr.getJSONObject(i)
            val id = m.optString("name").removePrefix("models/")
            val methods = m.optJSONArray("supportedGenerationMethods") ?: continue
            val canGenerate = (0 until methods.length()).any { methods.getString(it) == "generateContent" }
            if (!canGenerate || !id.startsWith("gemini") || geminiExcluded.any { id.contains(it) }) continue
            out += ModelInfo(id, m.optString("displayName").ifBlank { id }, hintFor(id))
        }
        return out
    }

    private fun listClaude(key: String): List<ModelInfo> {
        val res = get(
            "https://api.anthropic.com/v1/models?limit=100",
            mapOf("x-api-key" to key, "anthropic-version" to "2023-06-01"),
        )
        val arr = res.optJSONArray("data") ?: JSONArray()
        val out = mutableListOf<ModelInfo>()
        for (i in 0 until arr.length()) {
            val m = arr.getJSONObject(i)
            val id = m.optString("id")
            // Anciens modèles sans recherche web.
            if (id.isBlank() || listOf("claude-3-haiku", "claude-3-opus", "claude-3-sonnet-", "claude-2", "claude-instant").any { id.contains(it) }) continue
            out += ModelInfo(id, m.optString("display_name").ifBlank { id }, hintFor(id))
        }
        return out
    }

    private val openAiExcluded = listOf(
        "audio", "realtime", "transcribe", "tts", "image", "search", "instruct",
        "codex", "moderation", "diarize", "embedding", "whisper", "dall",
    )
    private val openAiPrefixes = listOf("gpt-4o", "gpt-4.1", "gpt-5", "o3", "o4")
    private val dated = Regex(".*-\\d{4}-\\d{2}-\\d{2}$")

    private fun listOpenAi(key: String): List<ModelInfo> {
        val res = get("https://api.openai.com/v1/models", mapOf("Authorization" to "Bearer $key"))
        val arr = res.optJSONArray("data") ?: JSONArray()
        val out = mutableListOf<ModelInfo>()
        for (i in 0 until arr.length()) {
            val id = arr.getJSONObject(i).optString("id")
            if (openAiPrefixes.none { id.startsWith(it) }) continue
            if (openAiExcluded.any { id.contains(it) } || dated.matches(id)) continue
            out += ModelInfo(id, id, hintFor(id))
        }
        return out
    }

    private fun hintFor(id: String): String? {
        val s = id.lowercase()
        return when {
            "lite" in s || "mini" in s || "nano" in s || "haiku" in s -> "Économique"
            "flash" in s -> "Rapide"
            "pro" in s || "opus" in s || "sonnet" in s -> "Puissant"
            else -> null
        }
    }

    private fun rank(hint: String?): Int = when (hint) {
        "Économique" -> 0
        "Rapide" -> 1
        "Puissant" -> 2
        else -> 3
    }

    // ------------------------------------------------------------ HTTP

    private fun post(url: String, headers: Map<String, String>, body: JSONObject): JSONObject =
        execute(
            Request.Builder().url(url)
                .apply { headers.forEach { (k, v) -> addHeader(k, v) } }
                .post(body.toString().toRequestBody(JSON_TYPE))
                .build(),
        )

    private fun get(url: String, headers: Map<String, String>): JSONObject =
        execute(
            Request.Builder().url(url)
                .apply { headers.forEach { (k, v) -> addHeader(k, v) } }
                .get()
                .build(),
        )

    private fun execute(req: Request): JSONObject {
        http.newCall(req).execute().use { r ->
            val s = r.body?.string().orEmpty()
            if (!r.isSuccessful) throw ApiException(r.code, errorMessage(s))
            return JSONObject(s)
        }
    }

    private fun errorMessage(body: String): String = runCatching {
        when (val err = JSONObject(body).opt("error")) {
            is JSONObject -> err.optString("message")
            is String -> err
            else -> body
        }
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: body.take(300)

    // ------------------------------------------------------------ Parsing

    private val linkRegex = Regex("""\[([^\]]+)]\((?:[^)]+)\)""")
    private val topicRegex = Regex("""(?mi)^\s*sujet\s*:\s*(.+)$""")

    private fun clean(s: String): String =
        s.replace(linkRegex, "$1")
            .replace("**", "")
            .replace(Regex("""\s*\[\d+]"""), "")
            .trim()

    private fun parse(raw: RawAnswer): List<NewsItem> {
        val text = raw.text
        val heads = Regex("(?m)^#{1,3}\\s+(.+)$").findAll(text).toList()
        if (heads.isEmpty()) throw IOException("Réponse inattendue de l'IA, réessaie dans un instant.")

        return heads.mapIndexed { i, m ->
            val start = m.range.first
            val end = if (i + 1 < heads.size) heads[i + 1].range.first else text.length
            var body = clean(text.substring(m.range.last + 1, end))
            val topicMatch = topicRegex.find(body)
            val topic = topicMatch?.groupValues?.get(1)?.trim().orEmpty()
            if (topicMatch != null) body = body.replaceFirst(topicRegex, "").trim()
            val sources = raw.cites
                .filter { it.start < end && it.end > start }
                .map { it.source }
                .distinctBy { it.url }
            NewsItem(clean(m.groupValues[1]), body, sources, topic)
        }.filter { it.title.isNotBlank() && it.summary.isNotBlank() }
    }
}
