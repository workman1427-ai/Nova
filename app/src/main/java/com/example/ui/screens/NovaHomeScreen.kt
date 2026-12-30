package com.example.ui.screens

import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.NovaTaskStatus
import com.example.ui.components.NovaAvatarStage
import com.example.ui.components.NovaGlassCard
import com.example.ui.components.NovaQuickActionPill
import com.example.ui.components.NovaSectionHeader
import com.example.ui.components.NovaStatusChip
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianStroke
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextOnEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletIris
import com.example.ui.viewmodel.NovaViewModel

@Composable
fun NovaHomeScreen(
    viewModel: NovaViewModel,
    onNavigateChat: () -> Unit,
    onNavigateBrowser: () -> Unit,
    onNavigateStudio: () -> Unit,
    onNavigateHubTab: (Int) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val context = LocalContext.current
    val emotion by viewModel.avatarEmotion.collectAsStateWithLifecycle()
    val voiceStatus by viewModel.voiceStatus.collectAsStateWithLifecycle()
    val amplitude by viewModel.voiceAmplitude.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val studioProjects by viewModel.studioProjects.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var quickPrompt by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val src = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                        decoder.isMutableRequired = true
                    }
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                viewModel.analyzePhoto(bitmap, "Analyze this image and highlight useful details.")
                onNavigateChat()
            } catch (e: Exception) {
                viewModel.showMessage("Could not load selected image.")
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(EmeraldDeep.copy(alpha = 0.55f), ObsidianVoid, ObsidianVoid)
                )
            )
            .padding(contentPadding)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top bar echoing emerald reference pill + greeting
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(EmeraldNeon)
                            .clickable { viewModel.openVoiceOverlay() }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                            .testTag("home_live_voice_pill")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Start live voice",
                            tint = TextOnEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Live Voice",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextOnEmerald
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NovaStatusChip(
                            label = when (settings.languageCode) {
                                "ur" -> "URDU"
                                "hi" -> "HINDI"
                                "en" -> "EN"
                                else -> "AUTO-LANG"
                            },
                            color = VioletIris
                        )
                    }
                }
            }

            // Greeting + Hero Animated Avatar
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Hey, ${viewModel.userFirstName}",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Ready to get things done today?",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(14.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { viewModel.openVoiceOverlay() }
                            .testTag("home_avatar_stage")
                    ) {
                        NovaAvatarStage(
                            emotion = emotion,
                            voiceStatus = voiceStatus,
                            amplitude = amplitude,
                            size = 216.dp,
                            showStatusPill = true
                        )
                    }
                }
            }

            // Quick Action Pills (horizontal rows inspired by reference UI)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        NovaQuickActionPill(
                            label = "Voice Talk",
                            icon = Icons.Rounded.Mic,
                            accent = EmeraldNeon,
                            testTag = "qa_voice",
                            onClick = { viewModel.openVoiceOverlay() }
                        )
                        NovaQuickActionPill(
                            label = "Video Studio",
                            icon = Icons.Rounded.VideoLibrary,
                            accent = VioletIris,
                            testTag = "qa_video",
                            onClick = onNavigateStudio
                        )
                        NovaQuickActionPill(
                            label = "Analyze Photo",
                            icon = Icons.Rounded.ImageSearch,
                            accent = CyanPulse,
                            testTag = "qa_photo",
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        NovaQuickActionPill(
                            label = "Make a Plan",
                            icon = Icons.Rounded.TaskAlt,
                            accent = AmberWarn,
                            testTag = "qa_plan",
                            onClick = { onNavigateHubTab(0) }
                        )
                        NovaQuickActionPill(
                            label = "AI Browser",
                            icon = Icons.Rounded.Public,
                            accent = CyanPulse,
                            testTag = "qa_browser",
                            onClick = onNavigateBrowser
                        )
                        NovaQuickActionPill(
                            label = "Write & Code",
                            icon = Icons.Rounded.EditNote,
                            accent = EmeraldNeon,
                            testTag = "qa_write",
                            onClick = onNavigateStudio
                        )
                        NovaQuickActionPill(
                            label = "Device Control",
                            icon = Icons.Rounded.PhoneAndroid,
                            accent = VioletIris,
                            testTag = "qa_device",
                            onClick = { onNavigateHubTab(2) }
                        )
                    }
                }
            }

            // Live Ecosystem Metrics Card
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MetricPillCard(
                        title = "Memories",
                        value = "${memories.size}",
                        color = EmeraldNeon,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateHubTab(1) }
                    )
                    MetricPillCard(
                        title = "Tasks",
                        value = "${tasks.size}",
                        color = CyanPulse,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateHubTab(0) }
                    )
                    MetricPillCard(
                        title = "Blueprints",
                        value = "${studioProjects.size}",
                        color = VioletIris,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateStudio
                    )
                }
            }

            // Recently Used Tools Card (directly echoing reference design)
            item {
                NovaGlassCard(containerColor = ObsidianCard) {
                    NovaSectionHeader(
                        title = "Command Shortcuts",
                        actionLabel = "See All",
                        onActionClick = { onNavigateHubTab(2) }
                    )
                    Spacer(Modifier.height(10.dp))
                    ToolShortcutRow(
                        icon = Icons.Rounded.AutoAwesome,
                        label = "Draft an autonomous YouTube Short plan",
                        accent = EmeraldNeon,
                        onClick = {
                            viewModel.sendChatMessage("Create a step-by-step autonomous plan for a 60-second YouTube Short about AI agents in 2027.")
                            onNavigateChat()
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    ToolShortcutRow(
                        icon = Icons.Rounded.Memory,
                        label = "Ask NOVA in Urdu or English",
                        accent = VioletIris,
                        onClick = {
                            viewModel.sendChatMessage("Assalam o Alaikum NOVA! Introduce yourself briefly in Urdu and English.")
                            onNavigateChat()
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    ToolShortcutRow(
                        icon = Icons.Rounded.Public,
                        label = "Open Browser Agent & summarize news",
                        accent = CyanPulse,
                        onClick = onNavigateBrowser
                    )
                }
            }

            // Active Tasks Preview
            if (tasks.isNotEmpty()) {
                item {
                    NovaSectionHeader(
                        title = "Active Tasks",
                        actionLabel = "Manage",
                        onActionClick = { onNavigateHubTab(0) }
                    )
                }
                items(tasks.take(3), key = { it.id }) { task ->
                    val status = NovaTaskStatus.fromRaw(task.status)
                    val chipColor = when (status) {
                        NovaTaskStatus.COMPLETED -> EmeraldNeon
                        NovaTaskStatus.AWAITING_APPROVAL -> AmberWarn
                        NovaTaskStatus.RUNNING -> CyanPulse
                        else -> TextSecondary
                    }
                    NovaGlassCard(onClick = { onNavigateHubTab(0) }) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${task.agentRole} • ${task.completedSteps}/${task.steps.size} steps",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            NovaStatusChip(label = status.label, color = chipColor)
                        }
                    }
                }
            }
        }

        // Floating quick "Ask Anything" composer bar at bottom of Home
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(ObsidianCardElevated.copy(alpha = 0.96f))
                .border(1.dp, ObsidianStroke, RoundedCornerShape(26.dp))
                .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (quickPrompt.isEmpty()) {
                    Text(
                        text = "Ask NOVA anything...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextMuted
                    )
                }
                BasicTextField(
                    value = quickPrompt,
                    onValueChange = { quickPrompt = it },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                    singleLine = true,
                    cursorBrush = SolidColor(EmeraldNeon),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (quickPrompt.isNotBlank()) {
                            viewModel.sendChatMessage(quickPrompt)
                            quickPrompt = ""
                            onNavigateChat()
                        }
                    }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_prompt_input")
                )
            }
            IconButton(
                onClick = { viewModel.openVoiceOverlay() },
                modifier = Modifier.testTag("home_mic_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = "Voice input",
                    tint = EmeraldNeon,
                    modifier = Modifier.size(22.dp)
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (quickPrompt.isNotBlank()) EmeraldNeon else Color.White)
                    .clickable {
                        if (quickPrompt.isNotBlank()) {
                            viewModel.sendChatMessage(quickPrompt)
                            quickPrompt = ""
                        }
                        onNavigateChat()
                    }
                    .testTag("home_send_button")
            ) {
                Icon(
                    imageVector = if (quickPrompt.isNotBlank()) Icons.AutoMirrored.Rounded.Send else Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Send prompt",
                    tint = ObsidianVoid,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun MetricPillCard(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    NovaGlassCard(
        modifier = modifier,
        borderColor = color.copy(alpha = 0.28f),
        onClick = onClick
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = color
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun ToolShortcutRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianCardElevated)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f))
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Rounded.CallMade,
            contentDescription = "Open",
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
    }
}
