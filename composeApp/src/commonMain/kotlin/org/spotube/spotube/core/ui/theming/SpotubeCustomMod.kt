package org.spotube.spotube.core.ui.theming

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.spotube.millennium.composables.MillenniumSwitch
import org.spotube.millennium.composables.MillenniumText
import org.spotube.millennium.composables.MillenniumTextField
import org.spotube.millennium.theme.MillenniumTheme

object SpotubeModPrefs {
    var useCustomGradient by mutableStateOf(true)
    var gradientTopColor by mutableStateOf(Color(0xFF4A148C))
    var gradientBottomColor by mutableStateOf(Color(0xFF000000))
    var gradientHeightPx by mutableStateOf(950f)

    var liquidGlassEnabled by mutableStateOf(true)
    var glassTintColor by mutableStateOf(Color(0xFF1A052E))
    var glassTintAlpha by mutableStateOf(0.55f)

    var hiddenGenres by mutableStateOf(setOf<String>())

    var keepPlayingOnCall by mutableStateOf(true)
    var miniPlayerOnExit by mutableStateOf(true)
}

fun buildCustomBackgroundBrush(): Brush = Brush.verticalGradient(
    colors = listOf(
        SpotubeModPrefs.gradientTopColor,
        SpotubeModPrefs.gradientBottomColor
    ),
    startY = 0f,
    endY = SpotubeModPrefs.gradientHeightPx
)

fun buildLiquidGlassPanelBrush(): Brush {
    val base = SpotubeModPrefs.glassTintColor.copy(alpha = SpotubeModPrefs.glassTintAlpha)
    val highlight = Color.White.copy(
        alpha = (0.14f * (1f - SpotubeModPrefs.glassTintAlpha * 0.5f)).coerceIn(0.03f, 0.18f)
    )
    return Brush.verticalGradient(colors = listOf(highlight, base))
}

fun buildLiquidGlassBevelBrush(): Brush {
    val base = SpotubeModPrefs.glassTintColor.copy(
        alpha = (SpotubeModPrefs.glassTintAlpha + 0.1f).coerceIn(0.1f, 0.98f)
    )
    val edge = Color(0xFF9D4EDD).copy(alpha = 0.22f)
    return Brush.verticalGradient(colors = listOf(edge, base))
}

private fun parseHexColor(hex: String): Color? {
    val clean = hex.trim().removePrefix("#")
    val argb = when (clean.length) {
        6 -> "FF$clean"
        8 -> clean
        else -> return null
    }
    return argb.toLongOrNull(16)?.let { Color(it) }
}

private fun Color.toHexString(): String {
    val r = (red * 255).toInt().coerceIn(0, 255)
    val g = (green * 255).toInt().coerceIn(0, 255)
    val b = (blue * 255).toInt().coerceIn(0, 255)
    return "#" + r.toString(16).padStart(2, '0').uppercase() +
        g.toString(16).padStart(2, '0').uppercase() +
        b.toString(16).padStart(2, '0').uppercase()
}
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpotubeModSettingsCard() {
    var topHex by remember { mutableStateOf(SpotubeModPrefs.gradientTopColor.toHexString()) }
    var bottomHex by remember { mutableStateOf(SpotubeModPrefs.gradientBottomColor.toHexString()) }
    var glassHex by remember { mutableStateOf(SpotubeModPrefs.glassTintColor.toHexString()) }
    val genres = listOf(
        "Поп / Pop",
        "Шансон",
        "Детское / Kids",
        "Рэп / Hip-Hop",
        "Рок / Rock",
        "Фонк / Phonk",
        "Электроника"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(buildLiquidGlassPanelBrush())
            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MillenniumText(
            text = "Кастомизация: Градиент, Стекло и Жанры",
            style = AppTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MillenniumTheme.colors.accent
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            MillenniumText("Фиолетово-чёрный градиент фона", style = AppTheme.typography.bodyMedium)
            MillenniumSwitch(
                checked = SpotubeModPrefs.useCustomGradient,
                onCheckedChange = { SpotubeModPrefs.useCustomGradient = it }
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val presets = listOf(
                Pair(Color(0xFF4A148C), Color(0xFF000000)),
                Pair(Color(0xFF7B2CBF), Color(0xFF0A0014)),
                Pair(Color(0xFF0D47A1), Color(0xFF000000)),
                Pair(Color(0xFF880E4F), Color(0xFF000000)),
                Pair(Color(0xFF1B5E20), Color(0xFF000000))
            )
            presets.forEach { (top, bottom) ->
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(top)
                        .border(
                            width = if (SpotubeModPrefs.gradientTopColor == top) 2.dp else 1.dp,
                            color = Color.White,
                            shape = CircleShape
                        )
                        .clickable {
                            SpotubeModPrefs.gradientTopColor = top
                            SpotubeModPrefs.gradientBottomColor = bottom
                            topHex = top.toHexString()
                            bottomHex = bottom.toHexString()
                        }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MillenniumTextField(
                value = topHex,
                onValueChange = {
                    topHex = it
                    parseHexColor(it)?.let { c -> SpotubeModPrefs.gradientTopColor = c }
                },
                placeholder = { MillenniumText("Верх HEX") },
                modifier = Modifier.weight(1f)
            )
            MillenniumTextField(
                value = bottomHex,
                onValueChange = {
                    bottomHex = it
                    parseHexColor(it)?.let { c -> SpotubeModPrefs.gradientBottomColor = c }
                },
                placeholder = { MillenniumText("Низ HEX") },
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            MillenniumText(
                "Размер градиента: ${SpotubeModPrefs.gradientHeightPx.toInt()} px",
                style = AppTheme.typography.bodySmall
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(0.12f))
                        .clickable {
                            SpotubeModPrefs.gradientHeightPx =
                                (SpotubeModPrefs.gradientHeightPx - 150f).coerceAtLeast(300f)
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) { MillenniumText("- Меньше") }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(0.12f))
                        .clickable {
                            SpotubeModPrefs.gradientHeightPx =
                                (SpotubeModPrefs.gradientHeightPx + 150f).coerceAtMost(2400f)
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) { MillenniumText("+ Больше") }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            MillenniumText("Эффект жидкого стекла", style = AppTheme.typography.bodyMedium)
            MillenniumSwitch(
                checked = SpotubeModPrefs.liquidGlassEnabled,
                onCheckedChange = { SpotubeModPrefs.liquidGlassEnabled = it }
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            MillenniumText(
                "Тонировка стекла: ${(SpotubeModPrefs.glassTintAlpha * 100).toInt()}%",
                style = AppTheme.typography.bodySmall
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(0.12f))
                        .clickable {
                            SpotubeModPrefs.glassTintAlpha =
                                (SpotubeModPrefs.glassTintAlpha - 0.1f).coerceAtLeast(0.05f)
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) { MillenniumText("Светлее") }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(0.12f))
                        .clickable {
                            SpotubeModPrefs.glassTintAlpha =
                                (SpotubeModPrefs.glassTintAlpha + 0.1f).coerceAtMost(0.95f)
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) { MillenniumText("Темнее") }
            }
        }

        MillenniumTextField(
            value = glassHex,
            onValueChange = {
                glassHex = it
                parseHexColor(it)?.let { c -> SpotubeModPrefs.glassTintColor = c }
            },
            placeholder = { MillenniumText("Цвет тонировки стекла (HEX)") },
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            MillenniumText("Играть музыку во время звонка", style = AppTheme.typography.bodyMedium)
            MillenniumSwitch(
                checked = SpotubeModPrefs.keepPlayingOnCall,
                onCheckedChange = { SpotubeModPrefs.keepPlayingOnCall = it }
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            MillenniumText("Мини-окно при выходе из приложения", style = AppTheme.typography.bodyMedium)
            MillenniumSwitch(
                checked = SpotubeModPrefs.miniPlayerOnExit,
                onCheckedChange = { SpotubeModPrefs.miniPlayerOnExit = it }
            )
        }

        MillenniumText(
            "Скрыть жанры в рекомендациях:",
            style = AppTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            genres.forEach { genre ->
                val hidden = genre in SpotubeModPrefs.hiddenGenres
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (hidden) MillenniumTheme.colors.accent else Color.White.copy(alpha = 0.1f)
                        )
                        .clickable {
                            SpotubeModPrefs.hiddenGenres =
                                if (hidden) SpotubeModPrefs.hiddenGenres - genre
                                else SpotubeModPrefs.hiddenGenres + genre
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    MillenniumText(
                        text = if (hidden) "✕ $genre" else genre,
                        style = AppTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
