package com.actually.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.actually.app.data.ApiException
import com.actually.app.data.ModelInfo
import com.actually.app.data.NewsClient
import com.actually.app.data.NewsItem
import com.actually.app.data.Prefs
import com.actually.app.data.Provider
import com.actually.app.data.ThemeMode
import kotlinx.coroutines.launch
import java.net.UnknownHostException

sealed interface TestState {
    data object Idle : TestState
    data class Running(val id: String) : TestState
    data class Ok(val id: String) : TestState
    data class Fail(val id: String, val message: String) : TestState
}

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = Prefs(app)

    // --- état général
    var onboarded by mutableStateOf(prefs.onboarded); private set
    var themeMode by mutableStateOf(prefs.themeMode); private set
    var interests by mutableStateOf(prefs.interests); private set

    // --- IA
    var provider by mutableStateOf(prefs.provider); private set
    var model by mutableStateOf(prefs.model(prefs.provider)); private set
    var hasKey by mutableStateOf(prefs.apiKey(prefs.provider).isNotBlank()); private set

    // --- actualités
    var items by mutableStateOf<List<NewsItem>>(prefs.cache); private set
    var bookmarks by mutableStateOf<List<NewsItem>>(prefs.bookmarks); private set
    var updatedAt by mutableStateOf(prefs.cacheTime); private set
    var loading by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    var errorDetail by mutableStateOf<String?>(null); private set
    var errorCode by mutableIntStateOf(0); private set

    // --- modèles disponibles
    var models by mutableStateOf<List<ModelInfo>>(emptyList()); private set
    var modelsLoading by mutableStateOf(false); private set
    var modelsError by mutableStateOf<String?>(null); private set
    var test by mutableStateOf<TestState>(TestState.Idle); private set

    fun apiKey(p: Provider) = prefs.apiKey(p)

    // ------------------------------------------------------------ Réglages

    fun finishOnboarding(list: List<String>) {
        interests = list
        prefs.interests = list
        prefs.onboarded = true
        onboarded = true
        if (hasKey) refresh()
    }

    fun changeInterests(list: List<String>) {
        if (list == interests) return
        interests = list
        prefs.interests = list
        if (hasKey && list.isNotEmpty()) refresh()
    }

    fun changeTheme(mode: ThemeMode) {
        themeMode = mode
        prefs.themeMode = mode
    }

    fun selectProvider(p: Provider) {
        if (p == provider) return
        provider = p
        prefs.provider = p
        model = prefs.model(p)
        hasKey = prefs.apiKey(p).isNotBlank()
        models = emptyList()
        modelsError = null
        test = TestState.Idle
        if (hasKey) loadModels()
    }

    fun saveKey(key: String) {
        prefs.setApiKey(provider, key)
        hasKey = key.isNotBlank()
        error = null
        modelsError = null
        test = TestState.Idle
        if (hasKey) loadModels() else models = emptyList()
    }

    fun selectModel(id: String) {
        model = id
        prefs.setModel(provider, id)
        test = TestState.Idle
    }

    fun loadModels() {
        val key = prefs.apiKey(provider)
        if (key.isBlank() || modelsLoading) return
        val p = provider
        viewModelScope.launch {
            modelsLoading = true
            modelsError = null
            try {
                val list = NewsClient.listModels(p, key)
                if (p != provider) return@launch
                models = list
                // Le modèle par défaut n'existe pas pour cette clé : on prend le premier proposé.
                if (list.isNotEmpty() && list.none { it.id == model }) selectModel(list.first().id)
            } catch (e: Exception) {
                modelsError = friendly(e)
            } finally {
                modelsLoading = false
            }
        }
    }

    fun testModel(id: String) {
        val key = prefs.apiKey(provider)
        if (key.isBlank() || test is TestState.Running) return
        val p = provider
        viewModelScope.launch {
            test = TestState.Running(id)
            test = try {
                NewsClient.test(p, key, id)
                TestState.Ok(id)
            } catch (e: Exception) {
                TestState.Fail(id, friendly(e))
            }
        }
    }

    // ------------------------------------------------------------ Signets

    fun isBookmarked(item: NewsItem) = bookmarks.any { it.title == item.title }

    fun toggleBookmark(item: NewsItem) {
        bookmarks = if (isBookmarked(item)) bookmarks.filterNot { it.title == item.title } else listOf(item) + bookmarks
        prefs.bookmarks = bookmarks
    }

    // ------------------------------------------------------------ Actualités

    fun refresh() {
        if (loading) return
        val key = prefs.apiKey(provider)
        if (key.isBlank()) {
            setError("Renseigne d'abord ta clé API dans « Moi ».", null, 0)
            return
        }
        if (interests.isEmpty()) {
            setError("Ajoute au moins un sujet avec le bouton +.", null, 0)
            return
        }
        viewModelScope.launch {
            loading = true
            error = null
            try {
                val result = NewsClient.fetch(provider, key, model, interests)
                items = result
                updatedAt = System.currentTimeMillis()
                prefs.cache = result
                prefs.cacheTime = updatedAt
            } catch (e: Exception) {
                setError(friendly(e), e.message, (e as? ApiException)?.code ?: 0)
            } finally {
                loading = false
            }
        }
    }

    private fun setError(message: String, detail: String?, code: Int) {
        error = message
        errorDetail = detail
        errorCode = code
    }

    private fun friendly(e: Exception): String {
        val code = (e as? ApiException)?.code ?: 0
        return when {
            e is UnknownHostException -> "Pas de connexion internet."
            code == 429 -> "Quota atteint pour ce modèle (ou non disponible gratuitement avec ta clé). Choisis-en un autre dans « Moi », ou réessaie plus tard."
            code == 401 || code == 403 -> "Clé API refusée. Vérifie-la dans « Moi »."
            code == 404 -> "Modèle introuvable pour ta clé. Choisis-en un autre dans « Moi »."
            code == 400 -> "Requête refusée : ce modèle ne gère peut-être pas la recherche web."
            else -> e.message ?: "Erreur inconnue."
        }
    }
}
