package org.spotube.spotube.core.ui.theming

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composeunstyled.Text

data class GradientPreset(
    val name: String,
    val topColor: Color,
    val midColor: Color
)

val MOD_GRADIENT_PRESETS = listOf(
    GradientPreset("Фиолетовая ночь", Color(0xFF2B1055), Color(0xFF14072B)),
    GradientPreset("Кибер-синий", Color(0xFF0F2027), Color(0xFF203A43)),
    GradientPreset("Изумрудный неон", Color(0xFF093028), Color(0xFF134E4A)),
    GradientPreset("Рубиновый закат", Color(0xFF3A0CA3), Color(0xFF560BAD)),
    GradientPreset("Глубокий графит", Color(0xFF1A1A2E), Color(0xFF16213E))
)

object SpotubeModPrefs {
    var blurredCoverBg by mutableStateOf(true)
    var selectedPresetIndex by mutableStateOf(0)
    var currentCoverPainter by mutableStateOf<Painter?>(null)

    var liquidGlassEnabled by mutableStateOf(true)
    var glassTintAlpha by mutableFloatStateOf(0.55f)
    var keepPlayingOnCall by mutableStateOf(true)
    var miniPlayerOnMinimize by mutableStateOf(true)
    var hideLowQualityTags by mutableStateOf(true)
}
@Composable
fun SpotubeGradientBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val preset = MOD_GRADIENT_PRESETS.getOrElse(SpotubeModPrefs.selectedPresetIndex) {
        MOD_GRADIENT_PRESETS[0]
    }
    val animatedTop by animateColorAsState(targetValue = preset.topColor, animationSpec = tween(600))
    val animatedMid by animateColorAsState(targetValue = preset.midColor, animationSpec = tween(600))
    val coverPainter = SpotubeModPrefs.currentCoverPainter

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(animatedTop, animatedMid, Color(0xFF06020D))
                )
            )
    ) {
        if (SpotubeModPrefs.blurredCoverBg && coverPainter != null) {
            Image(
                painter = coverPainter,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(85.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF0B0418).copy(alpha = 0.42f),
                                Color(0xFF06020D).copy(alpha = 0.68f)
                            )
                        )
                    )
            )
        }
        content()
    }
}

fun Modifier.liquidGlassSurface(
    cornerRadius: Dp = 18.dp,
    tintColor: Color = Color(0xFF140826)
): Modifier = composed {
    if (!SpotubeModPrefs.liquidGlassEnabled) {
        this
            .clip(RoundedCornerShape(cornerRadius))
            .background(tintColor.copy(alpha = 0.92f))
    } else {
        val alpha = SpotubeModPrefs.glassTintAlpha.coerceIn(0.15f, 0.90f)
        this
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.14f),
                        tintColor.copy(alpha = alpha),
                        Color(0xFF090312).copy(alpha = (alpha + 0.15f).coerceAtMost(0.95f))
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.35f),
                        Color(0xFF9D4EDD).copy(alpha = 0.25f),
                        Color.White.copy(alpha = 0.06f)
                    )
                ),
                shape = RoundedCornerShape(cornerRadius)
            )
    }
}

@Composable
fun SpotubeModSettingsCard(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .liquidGlassSurface(cornerRadius = 20.dp)
            .padding(16.dp)
    ) {
        Text(
            text = "MadMurk Mod • Оформление и плеер",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))

        ModToggleRow(
            title = "Размытая обложка трека на фоне",
            subtitle = "Брать обложку песни и сильно размывать на весь фон",
            checked = SpotubeModPrefs.blurredCoverBg,
            onToggle = { SpotubeModPrefs.blurredCoverBg = !SpotubeModPrefs.blurredCoverBg }
        )

        if (!SpotubeModPrefs.blurredCoverBg) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Свой градиент фона:",
                color = Color(0xFFD8B4FE),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MOD_GRADIENT_PRESETS.forEachIndexed { idx, preset ->
                    val isSelected = SpotubeModPrefs.selectedPresetIndex == idx
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(preset.topColor, preset.midColor)))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.3f),
                                shape = CircleShape
                            )
                            .clickable { SpotubeModPrefs.selectedPresetIndex = idx }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        ModToggleRow(
            title = "Жидкое стекло (Liquid Glass)",
            subtitle = "Полупрозрачные карточки со стеклянным бликом",
            checked = SpotubeModPrefs.liquidGlassEnabled,
            onToggle = { SpotubeModPrefs.liquidGlassEnabled = !SpotubeModPrefs.liquidGlassEnabled }
        )

        if (SpotubeModPrefs.liquidGlassEnabled) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Тонировка стекла: ${(SpotubeModPrefs.glassTintAlpha * 100).toInt()}%",
                    color = Color(0xFFD8B4FE),
                    fontSize = 13.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassStepButton("-10%") {
                        SpotubeModPrefs.glassTintAlpha = (SpotubeModPrefs.glassTintAlpha - 0.10f).coerceAtLeast(0.15f)
                    }
                    GlassStepButton("+10%") {
                        SpotubeModPrefs.glassTintAlpha = (SpotubeModPrefs.glassTintAlpha + 0.10f).coerceAtMost(0.90f)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        ModToggleRow(
            title = "Музыка во время звонка",
            subtitle = "Не ставить трек на паузу при звонках",
            checked = SpotubeModPrefs.keepPlayingOnCall,
            onToggle = { SpotubeModPrefs.keepPlayingOnCall = !SpotubeModPrefs.keepPlayingOnCall }
        )

        Spacer(modifier = Modifier.height(12.dp))
        ModToggleRow(
            title = "Мини-плеер при сворачивании",
            subtitle = "Компактное окно поверх всех окон",
            checked = SpotubeModPrefs.miniPlayerOnMinimize,
            onToggle = { SpotubeModPrefs.miniPlayerOnMinimize = !SpotubeModPrefs.miniPlayerOnMinimize }
        )

        Spacer(modifier = Modifier.height(12.dp))
        ModToggleRow(
            title = "Фильтр скрытых / кривых версий",
            subtitle = "Убирать дубли и битые ремиксы из выдачи",
            checked = SpotubeModPrefs.hideLowQualityTags,
            onToggle = { SpotubeModPrefs.hideLowQualityTags = !SpotubeModPrefs.hideLowQualityTags }
        )
    }
}

@Composable
private fun ModToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = Color(0xFFB8A5D8), fontSize = 12.sp)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (checked) Color(0xFF9D4EDD) else Color.White.copy(alpha = 0.15f))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = if (checked) "ВКЛ" else "ВЫКЛ",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun GlassStepButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF7B2CBF).copy(alpha = 0.6f))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text = label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
fun buildCustomBackgroundBrush(): Brush {
    val preset = MOD_GRADIENT_PRESETS.getOrElse(SpotubeModPrefs.selectedPresetIndex) {
        MOD_GRADIENT_PRESETS[0]
    }
    return Brush.verticalGradient(
        colors = listOf(preset.topColor, preset.midColor, Color(0xFF06020D))
    )
}
