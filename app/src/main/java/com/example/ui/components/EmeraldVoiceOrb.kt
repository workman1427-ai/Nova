package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.VioletIris
import com.example.voice.VoiceStatus
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun EmeraldVoiceOrb(
    voiceStatus: VoiceStatus,
    amplitude: Float,
    modifier: Modifier = Modifier,
    size: Dp = 230.dp,
) {
    val transition = rememberInfiniteTransition(label = "voice_orb")
    val swirl by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(5500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "swirl"
    )
    val smoothAmp by animateFloatAsState(
        targetValue = if (voiceStatus == VoiceStatus.LISTENING || voiceStatus == VoiceStatus.SPEAKING) {
            amplitude.coerceIn(0.15f, 1f)
        } else 0.08f,
        animationSpec = spring(stiffness = 220f),
        label = "orb_amp"
    )

    Box(modifier = modifier.size(size)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            val center = Offset(radius, radius)
            val orbRadius = radius * (0.72f + smoothAmp * 0.09f)

            // Outer emerald aura bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        EmeraldNeon.copy(alpha = 0.42f + smoothAmp * 0.25f),
                        VioletIris.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            // Clip swirling fluid bands inside glass sphere
            val spherePath = Path().apply {
                addOval(
                    androidx.compose.ui.geometry.Rect(
                        center.x - orbRadius,
                        center.y - orbRadius,
                        center.x + orbRadius,
                        center.y + orbRadius
                    )
                )
            }
            clipPath(spherePath) {
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(EmeraldDeep, Color(0xFF041C14), Color(0xFF140B29)),
                        start = Offset(0f, 0f),
                        end = Offset(this.size.width, this.size.height)
                    ),
                    radius = orbRadius,
                    center = center
                )

                // Swirling liquid ribbons
                for (band in 0 until 4) {
                    val angle = swirl + band * 1.55f
                    val ox = center.x + cos(angle) * orbRadius * 0.35f
                    val oy = center.y + sin(angle * 1.3f) * orbRadius * 0.35f
                    val ribbonColor = when (band) {
                        0 -> EmeraldNeon.copy(alpha = 0.85f)
                        1 -> EmeraldBright.copy(alpha = 0.55f)
                        2 -> if (voiceStatus == VoiceStatus.SPEAKING) VioletIris.copy(alpha = 0.72f) else CyanPulse.copy(alpha = 0.55f)
                        else -> Color(0xFF005B3A).copy(alpha = 0.9f)
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(ribbonColor, Color.Transparent),
                            center = Offset(ox, oy),
                            radius = orbRadius * (0.75f + smoothAmp * 0.18f)
                        ),
                        radius = orbRadius * 0.95f,
                        center = Offset(ox, oy)
                    )
                }

                // Specular glass highlight
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.42f), Color.Transparent),
                        center = Offset(center.x - orbRadius * 0.34f, center.y - orbRadius * 0.38f),
                        radius = orbRadius * 0.45f
                    ),
                    radius = orbRadius * 0.45f,
                    center = Offset(center.x - orbRadius * 0.34f, center.y - orbRadius * 0.38f)
                )
            }

            // Crisp luminous rim
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(EmeraldBright, EmeraldNeon, VioletIris, CyanPulse, EmeraldBright),
                    center = center
                ),
                radius = orbRadius,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}
