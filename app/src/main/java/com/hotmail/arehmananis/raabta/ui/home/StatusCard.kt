package com.hotmail.arehmananis.raabta.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.hotmail.arehmananis.raabta.time.ClockStyle
import com.hotmail.arehmananis.raabta.time.currentClockStyle
import com.hotmail.arehmananis.raabta.ui.GoldTextOnBrandGreen

private enum class CardKind { SOUND_ON, QUIET, NAMAZ }

private data class CardState(val status: SoundStatus, val namaz: NamazLine) {
    val kind: CardKind
        get() = when {
            namaz is NamazLine.Running -> CardKind.NAMAZ
            status == SoundStatus.SOUND_ON -> CardKind.SOUND_ON
            else -> CardKind.QUIET
        }
}

private data class CardPalette(val container: Color, val content: Color, val accent: Color, val cornerRadius: Dp)

@Composable
private fun cardPalette(kind: CardKind): CardPalette {
    val colors = MaterialTheme.colorScheme
    return when (kind) {
        CardKind.SOUND_ON -> CardPalette(colors.primaryContainer, colors.onPrimaryContainer, colors.onPrimaryContainer, 32.dp)
        CardKind.QUIET -> CardPalette(colors.secondaryContainer, colors.onSecondaryContainer, colors.onSecondaryContainer, 32.dp)
        CardKind.NAMAZ -> namazPalette()
    }
}

// Light is a solid brand-green card; dark would be glaring in that, so it uses the deeper container role.
@Composable
private fun namazPalette(): CardPalette {
    val colors = MaterialTheme.colorScheme
    if (isSystemInDarkTheme()) return CardPalette(colors.primaryContainer, colors.onPrimaryContainer, colors.secondary, 40.dp)
    return CardPalette(colors.primary, colors.onPrimary, GoldTextOnBrandGreen, 40.dp)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StatusCard(status: SoundStatus, namaz: NamazLine, endNamaz: () -> Unit, footer: (@Composable () -> Unit)? = null) {
    val state = CardState(status, namaz)
    val palette = cardPalette(state.kind)
    val container by animateColorAsState(palette.container, MaterialTheme.motionScheme.defaultEffectsSpec())
    val cornerRadius by animateDpAsState(palette.cornerRadius, MaterialTheme.motionScheme.defaultEffectsSpec())
    val fadeSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    Surface(
        modifier = Modifier.fillMaxWidth().animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()),
        shape = RoundedCornerShape(cornerRadius),
        color = container,
    ) {
        AnimatedContent(
            targetState = state,
            contentKey = { it.kind },
            // animateContentSize on the Surface already animates the height, so the size change here snaps.
            transitionSpec = { (fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec)).using(SizeTransform(clip = false) { _, _ -> snap() }) },
            label = "statusCardKind",
        ) { shown ->
            CardBody(shown, endNamaz, footer)
        }
    }
}

@Composable
private fun CardBody(state: CardState, endNamaz: () -> Unit, footer: (@Composable () -> Unit)?) {
    val palette = cardPalette(state.kind)
    CompositionLocalProvider(LocalContentColor provides palette.content) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val namaz = state.namaz
            if (namaz is NamazLine.Running) NamazBody(namaz, palette, endNamaz) else QuietOrSoundBody(state, palette)
            footer?.invoke()
        }
    }
}

@Composable
private fun QuietOrSoundBody(state: CardState, palette: CardPalette) {
    val isSoundOn = state.kind == CardKind.SOUND_ON
    CardHeader(if (isSoundOn) Icons.Filled.Notifications else Icons.Filled.NotificationsOff, "Right now", palette.accent)
    Text(headline(state.status), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
    if (!isSoundOn) RingThroughChip()
    val namaz = state.namaz
    if (namaz is NamazLine.Holding) HoldRow(namaz)
}

private fun headline(status: SoundStatus): String = when (status) {
    SoundStatus.SOUND_ON -> "Sound on"
    SoundStatus.VIBRATE -> "Vibrate"
    SoundStatus.SILENT -> "Silent"
}

@Composable
private fun CardHeader(icon: ImageVector, text: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = tint)
    }
}

@Composable
private fun RingThroughChip() {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Row(
            modifier = Modifier.height(32.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Text(
                "Ring-through on",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun HoldRow(hold: NamazLine.Holding) {
    Surface(
        modifier = Modifier.padding(top = 6.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(holdText(hold, currentClockStyle()), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private fun holdText(hold: NamazLine.Holding, style: ClockStyle) = buildAnnotatedString {
    append("Calls held for ")
    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(hold.label) }
    append(" until ")
    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(style.format(hold.until)) }
}

@Composable
private fun NamazBody(running: NamazLine.Running, palette: CardPalette, endNamaz: () -> Unit) {
    CardHeader(Icons.Filled.Mosque, "${running.prayer} · calls held", palette.accent)
    Text(
        if (running.restoresSound) "Sound back at" else "Calls held until",
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(top = 10.dp),
    )
    Text(currentClockStyle().format(running.endsAt), style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold)
    RollingCountdown(running.minutesLeft)
    EndNamazButton(palette, endNamaz)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RollingCountdown(minutesLeft: Long) {
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    AnimatedContent(
        targetState = minutesLeft,
        transitionSpec = {
            (slideInVertically(spatial) { it } + fadeIn(effects)) togetherWith
                (slideOutVertically(spatial) { -it } + fadeOut(effects))
        },
        label = "countdownMinutes",
    ) { minutes ->
        Text(countdownLabel(minutes), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun EndNamazButton(palette: CardPalette, endNamaz: () -> Unit) {
    Button(
        onClick = endNamaz,
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(64.dp),
        colors = ButtonDefaults.buttonColors(containerColor = palette.content, contentColor = palette.container),
    ) {
        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(22.dp))
        Text("End namaz now", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 10.dp))
    }
}

/** Plain text in the card's own content colour, so it reads on every card palette. */
@Composable
internal fun PhoneCallsFooter(openSetup: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(
            "Phone calls won't ring through · WhatsApp still does",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = openSetup, colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current)) { Text("Set up") }
    }
}
