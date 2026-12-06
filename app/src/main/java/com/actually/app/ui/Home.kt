package com.actually.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.actually.app.MainViewModel
import com.actually.app.data.NewsItem
import com.actually.app.data.ThemeMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    vm: MainViewModel,
    onOpenProfile: () -> Unit,
    onAddTopics: () -> Unit,
    bottomInset: Dp,
) {
    val dark = vm.themeMode.isDark(isSystemInDarkTheme())
    val onSurface = MaterialTheme.colorScheme.onSurface
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var topic by rememberSaveable { mutableStateOf<String?>(null) }

    // Le sujet filtré n'existe plus (retiré des centres d'intérêt) : on revient à « Tous ».
    if (topic != null && vm.interests.none { it.equals(topic, ignoreCase = true) }) topic = null

    Column(Modifier.fillMaxSize()) {
        // ---- En-tête
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Actually", style = MaterialTheme.typography.headlineMedium.copy(brush = AccentBrush))
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { vm.changeTheme(if (dark) ThemeMode.LIGHT else ThemeMode.DARK) }) {
                if (dark) SunIcon(onSurface) else MoonIcon(onSurface)
            }
            IconButton(onClick = { vm.refresh() }, enabled = !vm.loading) {
                Icon(Icons.Default.Refresh, contentDescription = "Actualiser", tint = onSurface)
            }
        }

        // ---- Onglets
        Row(
            Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(26.dp),
        ) {
            listOf("Pour toi", "Signets · ${vm.bookmarks.size}").forEachIndexed { i, label ->
                val sel = tab == i
                Column(
                    Modifier.clip(RoundedCornerShape(8.dp)).clickable { tab = i },
                    horizontalAlignment = Alignment.Start,
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (sel) onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(5.dp))
                    Box(
                        Modifier
                            .width(30.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (sel) AccentBrush else SolidColor(Color.Transparent)),
                    )
                }
            }
        }

        if (vm.loading && vm.items.isNotEmpty()) {
            LinearProgressIndicator(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
        }

        // ---- Filtre par sujet
        if (tab == 0 && vm.interests.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { Pill("Tous", topic == null, onClick = { topic = null }) }
                items(vm.interests) { t -> Pill(t, topic == t, onClick = { topic = t }) }
            }
        }

        // ---- Contenu
        val shown: List<NewsItem> =
            if (tab == 0) vm.items.filter { topic == null || it.topic.equals(topic, ignoreCase = true) } else vm.bookmarks

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomInset),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (tab == 0) {
                if (!vm.hasKey) {
                    item {
                        AppCard(Modifier.fillMaxWidth()) {
                            Text("Connecte ton IA", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Ajoute ta clé API (Gemini, Claude ou OpenAI) : Actually te proposera " +
                                    "les modèles disponibles et tu n'auras qu'à choisir.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            GradientButton("Configurer l'IA", onClick = onOpenProfile)
                        }
                    }
                } else if (vm.interests.isEmpty()) {
                    item {
                        EmptyState(
                            title = "Pas encore de sujets",
                            text = "Choisis ce qui t'intéresse, Actually s'occupe du reste.",
                            button = "Ajouter des sujets",
                            onClick = onAddTopics,
                        )
                    }
                }

                vm.error?.let { message ->
                    item { ErrorCard(vm, message, onOpenProfile) }
                }

                if (vm.loading && vm.items.isEmpty()) {
                    item {
                        Text(
                            "Recherche et vérification des sources… (30 à 60 secondes)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(3) { SkeletonCard() }
                } else if (vm.items.isNotEmpty()) {
                    item {
                        val day = SimpleDateFormat("EEEE d MMMM", Locale.FRENCH).format(Date())
                            .replaceFirstChar { it.uppercase() }
                        val hour = SimpleDateFormat("HH:mm", Locale.FRENCH).format(Date(vm.updatedAt))
                        Column {
                            Text(day, style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Mis à jour à $hour · ${vm.items.size} actualités vérifiées",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else if (vm.hasKey && vm.interests.isNotEmpty() && vm.error == null && !vm.loading) {
                    item {
                        EmptyState(
                            title = "Pas encore de contenu",
                            text = "Lance une première recherche pour tes sujets.",
                            button = "Actualiser",
                            onClick = { vm.refresh() },
                        )
                    }
                }
            } else if (shown.isEmpty()) {
                item {
                    EmptyState(
                        title = "Aucun signet",
                        text = "Touche le marque-page d'une actualité pour la retrouver ici.",
                        button = null,
                        onClick = {},
                    )
                }
            }

            items(shown) { item ->
                NewsCard(item, vm.isBookmarked(item), onBookmark = { vm.toggleBookmark(item) })
            }
        }
    }
}

@Composable
private fun EmptyState(title: String, text: String, button: String?, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MoonGlow()
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            text,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (button != null) {
            Spacer(Modifier.height(6.dp))
            GradientButton(button, onClick = onClick)
        }
    }
}

@Composable
private fun ErrorCard(vm: MainViewModel, message: String, onOpenProfile: () -> Unit) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(message, color = MaterialTheme.colorScheme.onErrorContainer, fontWeight = FontWeight.Medium)
            vm.errorDetail?.takeIf { vm.errorCode != 0 }?.let {
                Text(
                    it.take(200),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.7f),
                )
            }
            if (vm.errorCode in listOf(400, 401, 403, 404, 429)) {
                TextButton(onClick = onOpenProfile) {
                    Text(
                        if (vm.errorCode == 401 || vm.errorCode == 403) "Vérifier la clé" else "Choisir un autre modèle",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewsCard(item: NewsItem, bookmarked: Boolean, onBookmark: () -> Unit) {
    val ctx = LocalContext.current
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    AppCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (item.topic.isNotBlank()) TopicTag(item.topic)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { shareItem(ctx, item) }) { ShareIcon(muted) }
            IconButton(onClick = onBookmark) {
                BookmarkIcon(if (bookmarked) MaterialTheme.colorScheme.primary else muted, filled = bookmarked)
            }
        }
        Text(item.title, style = MaterialTheme.typography.titleMedium)
        Text(item.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f))
        if (item.sources.isEmpty()) {
            Text(
                "Aucune source associée : information non vérifiée.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
            )
        } else {
            Text(
                "SOURCES VÉRIFIÉES · ${item.sources.size}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item.sources.forEachIndexed { i, s -> SourceChip(i + 1, s) }
            }
        }
    }
}
