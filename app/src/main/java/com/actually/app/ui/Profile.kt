package com.actually.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.actually.app.MainViewModel
import com.actually.app.TestState
import com.actually.app.data.Provider
import com.actually.app.data.ThemeMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(vm: MainViewModel, onEditTopics: () -> Unit, bottomInset: Dp) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    var key by remember(vm.provider) { mutableStateOf(vm.apiKey(vm.provider)) }
    var showKey by remember { mutableStateOf(false) }

    // Charge automatiquement la liste des modèles quand une clé est déjà enregistrée.
    LaunchedEffect(vm.provider, vm.hasKey) {
        if (vm.hasKey && vm.models.isEmpty() && !vm.modelsLoading) vm.loadModels()
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // ---- En-tête
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(60.dp).clip(CircleShape).background(AccentBrush), contentAlignment = Alignment.Center) {
                Text("A", color = Color.White, style = MaterialTheme.typography.headlineSmall)
            }
            Column {
                Text("Mon espace", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "${vm.provider.label} · ${vm.model}",
                    style = MaterialTheme.typography.bodySmall,
                    color = muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // ---- IA : fournisseur + clé
        AppCard(Modifier.fillMaxWidth()) {
            Text("Intelligence artificielle", style = MaterialTheme.typography.titleLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Provider.values().forEach { p ->
                    Pill(p.label, vm.provider == p, onClick = { vm.selectProvider(p) })
                }
            }
            OutlinedTextField(
                value = key,
                onValueChange = { key = it },
                label = { Text("Clé API ${vm.provider.label} (${vm.provider.keyHint})") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { showKey = !showKey }) { Text(if (showKey) "Masquer" else "Afficher") }
                Text("Clé à créer sur ${vm.provider.keyUrl}", style = MaterialTheme.typography.bodySmall, color = muted)
            }
            GradientButton(
                "Enregistrer et charger les modèles",
                onClick = { vm.saveKey(key) },
                modifier = Modifier.fillMaxWidth(),
                enabled = key.isNotBlank(),
            )
            Text(
                "La clé est chiffrée et reste sur ce téléphone. Elle n'est envoyée qu'à ${vm.provider.label}.",
                style = MaterialTheme.typography.bodySmall,
                color = muted,
            )
        }

        // ---- Modèles disponibles
        AppCard(Modifier.fillMaxWidth()) {
            Text("Modèle", style = MaterialTheme.typography.titleLarge)
            when {
                !vm.hasKey -> Text("Enregistre ta clé pour voir les modèles disponibles.", color = muted)
                vm.modelsLoading -> {
                    LinearProgressIndicator(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary)
                    Text("Chargement des modèles…", color = muted)
                }
                vm.modelsError != null -> {
                    Text(vm.modelsError ?: "", color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { vm.loadModels() }) { Text("Réessayer") }
                }
                vm.models.isEmpty() -> {
                    Text("Aucun modèle compatible trouvé pour cette clé.", color = muted)
                    TextButton(onClick = { vm.loadModels() }) { Text("Recharger") }
                }
                else -> {
                    Text(
                        "Voici les modèles que ta clé peut utiliser. Touche-en un, puis « Tester » " +
                            "pour vérifier qu'il répond (les API n'indiquent pas lesquels sont gratuits).",
                        style = MaterialTheme.typography.bodySmall,
                        color = muted,
                    )
                    vm.models.forEach { m -> ModelRow(vm, m.id, m.label, m.hint) }
                }
            }
        }

        // ---- Apparence
        AppCard(Modifier.fillMaxWidth()) {
            Text("Apparence", style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("Système", vm.themeMode == ThemeMode.SYSTEM, onClick = { vm.changeTheme(ThemeMode.SYSTEM) })
                Pill("Clair", vm.themeMode == ThemeMode.LIGHT, onClick = { vm.changeTheme(ThemeMode.LIGHT) })
                Pill("Sombre", vm.themeMode == ThemeMode.DARK, onClick = { vm.changeTheme(ThemeMode.DARK) })
            }
            Text(
                "Tu peux aussi basculer d'un tap avec le soleil / la lune sur l'accueil.",
                style = MaterialTheme.typography.bodySmall,
                color = muted,
            )
        }

        // ---- Sujets
        AppCard(Modifier.fillMaxWidth()) {
            Text("Sujets personnels", style = MaterialTheme.typography.titleLarge)
            if (vm.interests.isEmpty()) {
                Text("Aucun sujet pour l'instant.", color = muted)
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    vm.interests.forEach { Pill(it, true, onClick = onEditTopics) }
                }
            }
            GradientButton("Modifier mes sujets", onClick = onEditTopics, modifier = Modifier.fillMaxWidth())
        }

        Spacer(Modifier.height(4.dp))
        Text(
            "Actually 1.1",
            style = MaterialTheme.typography.labelSmall,
            color = muted,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ModelRow(vm: MainViewModel, id: String, label: String, hint: String?) {
    val selected = vm.model == id
    val primary = MaterialTheme.colorScheme.primary
    val t = vm.test
    val result: Pair<String, Color>? = when (t) {
        is TestState.Running -> if (t.id == id) "Test en cours…" to MaterialTheme.colorScheme.onSurfaceVariant else null
        is TestState.Ok -> if (t.id == id) "✓ Fonctionne avec ta clé" to OkGreen else null
        is TestState.Fail -> if (t.id == id) "✕ ${t.message}" to MaterialTheme.colorScheme.error else null
        TestState.Idle -> null
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) primary.copy(alpha = 0.10f) else Color.Transparent)
            .clickable { vm.selectModel(id) }
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = { vm.selectModel(id) })
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    label,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (hint != null) TopicTag(hint)
            }
            if (label != id) {
                Text(
                    id,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            result?.let {
                Text(it.first, style = MaterialTheme.typography.labelMedium, color = it.second)
            }
        }
        if (selected) {
            TextButton(onClick = { vm.testModel(id) }, enabled = t !is TestState.Running) { Text("Tester") }
        }
    }
}
