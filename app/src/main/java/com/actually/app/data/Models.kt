package com.actually.app.data

enum class Provider(
    val label: String,
    val defaultModel: String,
    val keyHint: String,
    val keyUrl: String,
) {
    GEMINI("Gemini", "gemini-2.5-flash", "AIza…", "aistudio.google.com/apikey"),
    CLAUDE("Claude", "claude-haiku-4-5-20251001", "sk-ant-…", "console.anthropic.com"),
    OPENAI("OpenAI", "gpt-4.1-mini", "sk-…", "platform.openai.com/api-keys"),
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Une ressource consultée par l'IA pour vérifier une information. */
data class Source(val title: String, val url: String)

data class NewsItem(
    val title: String,
    val summary: String,
    val sources: List<Source>,
    val topic: String = "",
)

/** Un modèle d'IA disponible pour la clé de l'utilisateur. */
data class ModelInfo(val id: String, val label: String, val hint: String?)

/** Une citation : la portion [start, end) du texte est appuyée par [source]. */
data class Cite(val start: Int, val end: Int, val source: Source)

data class RawAnswer(val text: String, val cites: List<Cite>)

val SuggestedInterests = listOf(
    "Technologie", "Intelligence artificielle", "Sciences", "Santé", "Économie",
    "Politique", "Sport", "Football", "Culture", "Cinéma", "Musique",
    "Jeux vidéo", "Environnement", "Espace", "Afrique", "RDC", "International",
    "Cryptomonnaies", "Automobile", "Éducation",
)
