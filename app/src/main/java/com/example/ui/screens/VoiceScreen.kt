package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AudioWaveformBars
import com.example.ui.components.EmeraldVoiceOrb
import com.example.ui.components.NovaAvatarStage
import com.example.ui.components.NovaGlassCard
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianStroke
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextOnEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.VioletIris
import com.example.ui.viewmodel.NovaViewModel
import com.example.voice.VoiceStatus

@Composable
fun VoiceScreen(
    viewModel: NovaViewModel,
    onClose: () -> Unit,
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val emotion by viewModel.avatarEmotion.collectAsStateWithLifecycle()
    val voiceStatus by viewModel.voiceStatus.collectAsStateWithLifecycle()
    val amplitude by viewModel.voiceAmplitude.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val lastReply by viewModel.voiceLastReply.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceError.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var showControls by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceInput()
        } else {
            viewModel.showMessage("Microphone permission is required for hands-free voice chat.")
        }
    }

    fun triggerMic() {
        when (voiceStatus) {
            VoiceStatus.LISTENING -> viewModel.stopVoiceInput()
            VoiceStatus.SPEAKING -> {
                viewModel.stopSpeaking()
                val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                if (hasPerm) viewModel.startVoiceInput()
                else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
            else -> {
                val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                if (hasPerm) viewModel.startVoiceInput()
                else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(EmeraldDeep.copy(alpha = 0.85f), ObsidianVoid, VioletDeep.copy(alpha = 0.5f))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Top bar: toggle Avatar/Orb + Tune + Close
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ObsidianCard)
                        .border(1.dp, ObsidianStroke, RoundedCornerShape(50))
                        .clickable {
                            viewModel.updateVoiceVisualMode(
                                if (settings.voiceOrbStyle == "avatar") "orb" else "avatar"
                            )
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("voice_visual_toggle")
                ) {
                    Icon(
                        imageVector = if (settings.voiceOrbStyle == "avatar") Icons.Rounded.GraphicEq else Icons.Rounded.Face,
                        contentDescription = "Switch visual mode",
                        tint = EmeraldNeon,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (settings.voiceOrbStyle == "avatar") "Orb Mode" else "Avatar Mode",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }

                IconButton(
                    onClick = { showControls = !showControls },
                    modifier = Modifier.testTag("voice_tune_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Voice settings",
                        tint = if (showControls) EmeraldNeon else TextPrimary
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = when (voiceStatus) {
                    VoiceStatus.LISTENING -> "Listening..."
                    VoiceStatus.PROCESSING -> "Thinking..."
                    VoiceStatus.SPEAKING -> "NOVA Speaking..."
                    VoiceStatus.UNAVAILABLE -> "Speech Unavailable"
                    VoiceStatus.IDLE -> "Tap the mic to speak"
                },
                style = MaterialTheme.typography.headlineMedium,
                color = when (voiceStatus) {
                    VoiceStatus.LISTENING -> EmeraldNeon
                    VoiceStatus.SPEAKING -> VioletIris
                    VoiceStatus.PROCESSING -> CyanPulse
                    else -> TextSecondary
                }
            )

            Spacer(Modifier.height(22.dp))

            if (settings.voiceOrbStyle == "avatar") {
                NovaAvatarStage(
                    emotion = emotion,
                    voiceStatus = voiceStatus,
                    amplitude = amplitude,
                    size = 264.dp,
                    showStatusPill = true
                )
            } else {
                EmeraldVoiceOrb(
                    voiceStatus = voiceStatus,
                    amplitude = amplitude,
                    size = 250.dp
                )
            }

            Spacer(Modifier.height(18.dp))

            AudioWaveformBars(
                amplitude = amplitude,
                active = voiceStatus == VoiceStatus.LISTENING || voiceStatus == VoiceStatus.SPEAKING,
                color = if (voiceStatus == VoiceStatus.SPEAKING) VioletIris else EmeraldNeon
            )

            Spacer(Modifier.height(20.dp))

            // Language quick chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("auto" to "Auto", "en" to "English", "ur" to "اردو", "hi" to "हिंदी").forEach { (code, label) ->
                    val selected = settings.languageCode == code
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.updateLanguage(code) },
                        label = { Text(label, style = MaterialTheme.typography.labelLarge) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldNeon.copy(alpha = 0.2f),
                            selectedLabelColor = EmeraldNeon,
                            containerColor = ObsidianCard,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("voice_lang_$code")
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Live transcript / last AI response
            if (partialTranscript.isNotBlank() || lastReply.isNotBlank()) {
                NovaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    if (partialTranscript.isNotBlank()) {
                        Text(
                            text = "You",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldNeon
                        )
                        Text(
                            text = partialTranscript,
                            style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                            color = TextPrimary
                        )
                    }
                    if (lastReply.isNotBlank()) {
                        if (partialTranscript.isNotBlank()) Spacer(Modifier.height(10.dp))
                        Text(
                            text = "NOVA",
                            style = MaterialTheme.typography.labelSmall,
                            color = VioletIris
                        )
                        Text(
                            text = lastReply.take(420),
                            style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                            color = TextSecondary,
                            textAlign = TextAlign.Start
                        )
                    }
                }
            }

            if (!voiceError.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = voiceError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = CoralAlert,
                    textAlign = TextAlign.Center
                )
            }

            if (showControls) {
                Spacer(Modifier.height(14.dp))
                NovaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Voice Controls", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Speed: ${"%.2f".format(settings.voiceSpeed)}x",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Slider(
                        value = settings.voiceSpeed,
                        onValueChange = { viewModel.updateVoiceSpeed(it) },
                        valueRange = 0.7f..1.5f,
                        colors = SliderDefaults.colors(thumbColor = EmeraldNeon, activeTrackColor = EmeraldNeon)
                    )
                    Text(
                        text = "Pitch: ${"%.2f".format(settings.voicePitch)}x",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Slider(
                        value = settings.voicePitch,
                        onValueChange = { viewModel.updateVoicePitch(it) },
                        valueRange = 0.75f..1.35f,
                        colors = SliderDefaults.colors(thumbColor = VioletIris, activeTrackColor = VioletIris)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Continuous Dialogue", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Text("Auto-listen after NOVA finishes speaking", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                        Switch(
                            checked = settings.continuousVoiceMode,
                            onCheckedChange = { viewModel.updateContinuousVoice(it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = TextOnEmerald, checkedTrackColor = EmeraldNeon)
                        )
                    }
                }
            }

            Spacer(Modifier.height(28.dp))

            // Primary bottom action controls matching reference Voice screen
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            ) {
                // Stop speaking / interrupt button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(ObsidianCard)
                        .border(1.dp, ObsidianStroke, CircleShape)
                        .clickable { viewModel.stopSpeaking(); viewModel.stopVoiceInput() }
                        .testTag("voice_interrupt_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = "Interrupt speech",
                        tint = if (voiceStatus == VoiceStatus.SPEAKING) CoralAlert else TextSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Glowing emerald primary mic button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(EmeraldNeon.copy(alpha = 0.18f))
                        .padding(10.dp)
                        .clip(CircleShape)
                        .background(
                            if (voiceStatus == VoiceStatus.LISTENING) CoralAlert else EmeraldNeon
                        )
                        .clickable { triggerMic() }
                        .testTag("voice_primary_mic_button")
                ) {
                    Icon(
                        imageVector = if (voiceStatus == VoiceStatus.LISTENING) Icons.Rounded.AutoAwesome else Icons.Rounded.Mic,
                        contentDescription = "Start or stop listening",
                        tint = TextOnEmerald,
                        modifier = Modifier.size(34.dp)
                    )
                }

                // Close overlay button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(ObsidianCard)
                        .border(1.dp, ObsidianStroke, CircleShape)
                        .clickable { onClose() }
                        .testTag("voice_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close voice screen",
                        tint = TextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}
