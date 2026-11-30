package com.hotmail.arehmananis.raabta.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.hotmail.arehmananis.raabta.ui.Contacts
import com.hotmail.arehmananis.raabta.ui.NamazTimes
import com.hotmail.arehmananis.raabta.ui.NavGroup
import com.hotmail.arehmananis.raabta.ui.NavItem
import com.hotmail.arehmananis.raabta.ui.RaabtaScaffold
import com.hotmail.arehmananis.raabta.ui.SettingsScreenKey
import com.hotmail.arehmananis.raabta.ui.Sleep
import com.hotmail.arehmananis.raabta.ui.groupPosition
import com.hotmail.arehmananis.raabta.ui.shape

private val NamazButtonHeight = 104.dp
private val NamazButtonHeightWithWarnings = 88.dp

@Composable
fun HomeScreen(openSetup: () -> Unit, open: (NavKey) -> Unit, viewModel: HomeViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    LaunchedEffect(state.setupCompleted) { if (!state.setupCompleted) openSetup() }
    RaabtaScaffold(title = "Raabta", back = null) {
        StatusCard(state.soundStatus, state.namazLine, viewModel::endNamaz)
        val hasWarnings = state.warnings.isNotEmpty()
        if (state.namazLine !is NamazLine.Running) {
            NamazNowButton(if (hasWarnings) NamazButtonHeightWithWarnings else NamazButtonHeight, viewModel::startNamaz)
        }
        if (hasWarnings) AttentionCard(state.warnings, openSetup)
        NavGroup(navItems(state.chosenCount, open))
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NamazNowButton(height: Dp, startNamaz: () -> Unit) {
    Button(
        onClick = startNamaz,
        modifier = Modifier.fillMaxWidth().height(height),
        shapes = ButtonDefaults.shapes(),
    ) {
        Icon(Icons.Filled.Mosque, contentDescription = null, modifier = Modifier.size(30.dp))
        Text(
            "Namaz now",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 14.dp),
        )
    }
}

@Composable
private fun AttentionCard(warnings: List<String>, openSetup: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Column(Modifier.padding(start = 8.dp, top = 18.dp, end = 8.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            AttentionHeader()
            warnings.forEachIndexed { index, warning ->
                WarningRow(warning, groupPosition(index, warnings.size).shape(), openSetup)
            }
        }
    }
}

@Composable
private fun AttentionHeader() {
    Row(
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(20.dp))
        Text("Needs attention", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun WarningRow(warning: String, shape: Shape, openSetup: () -> Unit) {
    Surface(
        onClick = openSetup,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(warning, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

private fun navItems(chosenCount: Int, open: (NavKey) -> Unit): List<NavItem> = listOf(
    NavItem("Chosen contacts", Icons.Filled.People, badgeFor(chosenCount)) { open(Contacts) },
    NavItem("Namaz & unmute times", Icons.Filled.Schedule, "") { open(NamazTimes) },
    NavItem("Sleep schedule", Icons.Filled.Bedtime, "") { open(Sleep) },
    NavItem("Settings", Icons.Filled.Tune, "") { open(SettingsScreenKey) },
)

private fun badgeFor(count: Int): String = if (count > 0) count.toString() else ""
