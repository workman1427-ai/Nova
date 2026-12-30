package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AvatarEmotion
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.VioletIris
import com.example.voice.VoiceStatus
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun NovaAvatarStage(
    emotion: AvatarEmotion,
    voiceStatus: VoiceStatus,
    amplitude: Float,
    modifier: Modifier = Modifier,
    size: Dp = 250.dp,
    showStatusPill: Boolean = true,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "nova_avatar_life")
    val breath by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.028f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )
    val sway by infiniteTransition.animateFloat(
        initialValue = -1.2f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sway"
    )
    val ringRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_rot"
    )

    // Natural subtle blinking animation every ~4.2 seconds
    var blinkAmount by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(4100L)
            blinkAmount = 1f
            delay(130L)
            blinkAmount = 0f
            delay(240L)
            if (System.currentTimeMillis() % 3L == 0L) {
                blinkAmount = 1f
                delay(110L)
                blinkAmount = 0f
            }
        }
    }
    val smoothAmp by animateFloatAsState(
        targetValue = amplitude.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 280f),
        label = "smooth_amp"
    )

    val auraColor = when (voiceStatus) {
        VoiceStatus.LISTENING -> EmeraldNeon
        VoiceStatus.SPEAKING -> VioletIris
        VoiceStatus.PROCESSING -> CyanPulse
        else -> when (emotion) {
            AvatarEmotion.THINKING -> CyanPulse
            AvatarEmotion.SMILING -> EmeraldNeon
            AvatarEmotion.FOCUSED -> VioletIris
            else -> VioletIris
        }
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Outer reactive neural halo canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            val center = Offset(radius, radius)

            // Ambient radial glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        auraColor.copy(alpha = 0.28f + smoothAmp * 0.25f),
                        VioletIris.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            // Pulsing audio ring
            val pulseRadius = radius * (0.86f + smoothAmp * 0.08f)
            drawCircle(
                color = auraColor.copy(alpha = 0.45f + smoothAmp * 0.4f),
                radius = pulseRadius,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )

            // Rotating arc segment accents
            val arcRadius = radius * 0.93f
            val topLeft = Offset(center.x - arcRadius, center.y - arcRadius)
            val arcSize = Size(arcRadius * 2, arcRadius * 2)
            drawArc(
                color = EmeraldNeon.copy(alpha = 0.8f),
                startAngle = ringRotation,
                sweepAngle = 72f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = 2.5.dp.toPx())
            )
            drawArc(
                color = VioletIris.copy(alpha = 0.85f),
                startAngle = ringRotation + 180f,
                sweepAngle = 92f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = 2.5.dp.toPx())
            )
        }

        // Photorealistic animated avatar portrait inside glowing glass frame
        Box(
            modifier = Modifier
                .size(size * 0.80f)
                .clip(CircleShape)
                .background(ObsidianVoid)
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        listOf(EmeraldNeon.copy(alpha = 0.7f), VioletIris.copy(alpha = 0.8f))
                    ),
                    shape = CircleShape
                )
        ) {
            Image(
                painter = painterResource(id = R.drawable.nova_avatar_portrait),
                contentDescription = "NOVA photorealistic AI avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = breath + smoothAmp * 0.02f
                        scaleY = breath + smoothAmp * 0.02f
                        translationX = sway * 1.4f
                        rotationZ = sway * 0.35f
                    }
            )

            // Subtle eyelid blink + audio lip-sync holographic shimmer overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height

                // Bottom vignette to seamlessly blend portrait into obsidian chrome
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Transparent, ObsidianVoid.copy(alpha = 0.65f))
                    )
                )

                // Soft eyelid blink bands aligned to portrait eye plane
                if (blinkAmount > 0.05f) {
                    val eyeY = h * 0.335f
                    val eyeH = h * 0.046f * blinkAmount
                    drawOval(
                        color = Color(0xFF1D1A1F).copy(alpha = 0.82f * blinkAmount),
                        topLeft = Offset(w * 0.34f, eyeY - eyeH / 2f),
                        size = Size(w * 0.13f, eyeH)
                    )
                    drawOval(
                        color = Color(0xFF1D1A1F).copy(alpha = 0.82f * blinkAmount),
                        topLeft = Offset(w * 0.53f, eyeY - eyeH / 2f),
                        size = Size(w * 0.13f, eyeH)
                    )
                }

                // Live audio-reactive iris sparkle & subtle lip-sync energy bar
                if (voiceStatus == VoiceStatus.SPEAKING || voiceStatus == VoiceStatus.LISTENING || smoothAmp > 0.05f) {
                    val barCount = 11
                    val totalWidth = w * 0.44f
                    val startX = (w - totalWidth) / 2f
                    val step = totalWidth / barCount
                    val baseY = h * 0.84f
                    for (i in 0 until barCount) {
                        val centerWeight = 1f - kotlin.math.abs(i - (barCount - 1) / 2f) / ((barCount) / 2f)
                        val wave = (0.35f + 0.65f * kotlin.math.abs(sin((ringRotation * PI / 180.0) * 6 + i * 0.7)).toFloat())
                        val barH = (4.dp.toPx() + smoothAmp * 18.dp.toPx() * centerWeight * wave)
                        drawRoundRect(
                            color = if (i % 2 == 0) EmeraldNeon else VioletIris,
                            topLeft = Offset(startX + i * step + 1.5f, baseY - barH / 2f),
                            size = Size(step * 0.55f, barH),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                    }
                }
            }
        }

        if (showStatusPill) {
            val statusText = when (voiceStatus) {
                VoiceStatus.LISTENING -> "Listening"
                VoiceStatus.SPEAKING -> "Speaking"
                VoiceStatus.PROCESSING -> "Thinking"
                else -> emotion.label
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(ObsidianVoid.copy(alpha = 0.90f))
                    .border(1.dp, auraColor.copy(alpha = 0.65f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(auraColor)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = statusText.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun MiniNovaAvatarBadge(
    emotion: AvatarEmotion,
    voiceStatus: VoiceStatus,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val ringColor = when (voiceStatus) {
        VoiceStatus.LISTENING -> EmeraldNeon
        VoiceStatus.SPEAKING -> VioletIris
        VoiceStatus.PROCESSING -> CyanPulse
        else -> if (emotion == AvatarEmotion.THINKING) CyanPulse else EmeraldNeon
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(1.5.dp, ringColor, CircleShape)
            .background(ObsidianVoid)
    ) {
        Image(
            painter = painterResource(id = R.drawable.nova_avatar_portrait),
            contentDescription = "NOVA avatar",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun AudioWaveformBars(
    amplitude: Float,
    active: Boolean,
    color: Color = EmeraldNeon,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "phase"
    )
    Row(
        modifier = modifier.height(26.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        for (i in 0 until 12) {
            val weight = if (active) {
                (0.28f + 0.72f * kotlin.math.abs(cos(phase + i * 0.55f))) * (0.4f + amplitude * 0.9f)
            } else 0.18f
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((4 + 20 * weight.coerceIn(0f, 1f)).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (i % 3 == 0) VioletIris else color)
            )
        }
    }
}
