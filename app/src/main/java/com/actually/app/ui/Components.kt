package com.actually.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.actually.app.data.NewsItem
import com.actually.app.data.Source
import com.actually.app.data.SuggestedInterests

// ------------------------------------------------------------------ Boutons & pastilles

@Composable
fun Pill(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    val bg = if (selected) Modifier.background(AccentBrush) else Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
    Box(
        modifier
            .clip(shape)
            .then(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
    ) {
        Text(
            text,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
fun GradientButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .alpha(if (enabled) 1f else 0.4f)
            .background(AccentBrush)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = Color.White,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun TopicTag(text: String) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
            .padding(horizontal = 12.dp, vertical = 5.dp),
    ) {
        Text(
            text,
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

// ------------------------------------------------------------------ Cartes

@Composable
fun AppCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
fun SkeletonCard() {
    val t = rememberInfiniteTransition(label = "skeleton")
    val a by t.animateFloat(
        initialValue = 0.06f,
        targetValue = 0.16f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "alpha",
    )
    val c = MaterialTheme.colorScheme.onSurface.copy(alpha = a)
    AppCard(Modifier.fillMaxWidth()) {
        Box(Modifier.width(84.dp).height(20.dp).clip(RoundedCornerShape(50)).background(c))
        Box(Modifier.fillMaxWidth(0.92f).height(22.dp).clip(RoundedCornerShape(8.dp)).background(c))
        Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(8.dp)).background(c))
        Box(Modifier.fillMaxWidth(0.8f).height(14.dp).clip(RoundedCornerShape(8.dp)).background(c))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.width(96.dp).height(30.dp).clip(RoundedCornerShape(50)).background(c))
            Box(Modifier.width(96.dp).height(30.dp).clip(RoundedCornerShape(50)).background(c))
        }
    }
}

/** Petite lune lumineuse pour les écrans vides (clin d'œil à Syft). */
@Composable
fun MoonGlow(modifier: Modifier = Modifier) {
    val glow = MaterialTheme.colorScheme.primary
    val body = MaterialTheme.colorScheme.onSurface
    Canvas(modifier.size(170.dp)) {
        val r = size.minDimension / 2
        drawCircle(
            Brush.radialGradient(listOf(glow.copy(alpha = 0.30f), Color.Transparent), center = center, radius = r),
            radius = r,
        )
        drawCircle(body.copy(alpha = 0.14f), radius = r * 0.5f)
        drawCircle(body.copy(alpha = 0.10f), radius = r * 0.1f, center = Offset(center.x - r * 0.16f, center.y - r * 0.12f))
        drawCircle(body.copy(alpha = 0.10f), radius = r * 0.07f, center = Offset(center.x + r * 0.18f, center.y + r * 0.1f))
        drawCircle(body.copy(alpha = 0.10f), radius = r * 0.05f, center = Offset(center.x + r * 0.06f, center.y - r * 0.26f))
    }
}

// ------------------------------------------------------------------ Sources

fun sourceLabel(s: Source): String {
    val host = runCatching { Uri.parse(s.url).host }.getOrNull()?.removePrefix("www.")
    return if (host.isNullOrBlank() || host.contains("vertexaisearch")) s.title else host
}

fun openUrl(ctx: Context, url: String) {
    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

fun shareItem(ctx: Context, item: NewsItem) {
    val text = buildString {
        append(item.title).append("\n\n").append(item.summary)
        item.sources.firstOrNull()?.let { append("\n\n").append(it.url) }
    }
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        ctx.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/** Source numérotée, cliquable, façon Perplexity. */
@Composable
fun SourceChip(n: Int, source: Source) {
    val ctx = LocalContext.current
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { openUrl(ctx, source.url) }
            .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(22.dp).clip(CircleShape).background(AccentBrush), contentAlignment = Alignment.Center) {
            Text("$n", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
        Text(
            sourceLabel(source),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 190.dp),
        )
    }
}

// ------------------------------------------------------------------ Choix des sujets

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InterestsEditor(selected: List<String>, onChange: (List<String>) -> Unit) {
    var custom by remember { mutableStateOf("") }
    val all = (SuggestedInterests + selected).distinct()

    fun addCustom() {
        val t = custom.trim()
        if (t.isNotEmpty() && t !in selected) onChange(selected + t)
        custom = ""
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            all.forEach { tag ->
                val on = tag in selected
                Pill(tag, on, onClick = { onChange(if (on) selected - tag else selected + tag) })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = custom,
                onValueChange = { custom = it },
                placeholder = { Text("Ajouter un autre sujet…") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { addCustom() }) {
                Icon(Icons.Default.Add, contentDescription = "Ajouter", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
