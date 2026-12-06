package com.actually.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.actually.app.MainViewModel

@Composable
fun ActuallyApp(vm: MainViewModel) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (!vm.onboarded) {
            OnboardingScreen(onDone = { vm.finishOnboarding(it) })
        } else {
            MainShell(vm)
        }
    }
}

// ------------------------------------------------------------------ Premier lancement

@Composable
fun OnboardingScreen(onDone: (List<String>) -> Unit) {
    var selected by remember { mutableStateOf(listOf<String>()) }
    val glow = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(glow, Color.Transparent), center = Offset(300f, 0f), radius = 1100f)),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Spacer(Modifier.height(24.dp))
            Text("Actually", style = MaterialTheme.typography.headlineMedium.copy(brush = AccentBrush))
            Text("Ce qui compte, vérifié.", style = MaterialTheme.typography.titleLarge)
            Text(
                "Choisis tes centres d'intérêt. Actually cherche l'actualité sur le web et te montre " +
                    "les sources derrière chaque information.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            InterestsEditor(selected) { selected = it }
            GradientButton(
                "Continuer",
                onClick = { onDone(selected) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                enabled = selected.isNotEmpty(),
            )
        }
    }
}

// ------------------------------------------------------------------ Coque principale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainShell(vm: MainViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showTopics by rememberSaveable { mutableStateOf(false) }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomInset = navBottom + 110.dp

    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        if (tab == 0) {
            HomeScreen(
                vm,
                onOpenProfile = { tab = 1 },
                onAddTopics = { showTopics = true },
                bottomInset = bottomInset,
            )
        } else {
            ProfileScreen(vm, onEditTopics = { showTopics = true }, bottomInset = bottomInset)
        }

        BottomPill(
            tab = tab,
            onTab = { tab = it },
            onPlus = { showTopics = true },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 12.dp),
        )
    }

    if (showTopics) {
        var selected by remember { mutableStateOf(vm.interests) }
        ModalBottomSheet(
            onDismissRequest = { showTopics = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("Tes sujets", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Actually cherchera l'actualité pour ces thèmes.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                InterestsEditor(selected) { selected = it }
                GradientButton(
                    "Terminer",
                    onClick = {
                        vm.changeInterests(selected)
                        showTopics = false
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                )
            }
        }
    }
}

// ------------------------------------------------------------------ Barre flottante

@Composable
fun BottomPill(tab: Int, onTab: (Int) -> Unit, onPlus: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier,
        shape = RoundedCornerShape(40.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 16.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            NavItem("Accueil", tab == 0, { onTab(0) }) { c -> HomeIcon(c) }
            Box(
                Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(AccentBrush)
                    .clickable(onClick = onPlus),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Add, contentDescription = "Ajouter des sujets", tint = Color.White)
            }
            NavItem("Moi", tab == 1, { onTab(1) }) { c -> PersonIcon(c) }
        }
    }
}

@Composable
private fun NavItem(label: String, selected: Boolean, onClick: () -> Unit, icon: @Composable (Color) -> Unit) {
    val c = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        Modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        icon(c)
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = c,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}
