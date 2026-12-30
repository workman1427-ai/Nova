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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.MemoryCategory
import com.example.data.model.MessageRole
import com.example.data.model.NovaMessage
import com.example.ui.components.MiniNovaAvatarBadge
import com.example.ui.components.NovaEmptyState
import com.example.ui.theme.CoralAlert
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
import com.example.ui.viewmodel.StreamState
import com.example.voice.VoiceStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: NovaViewModel,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val context = LocalContext.current
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val activeConvId by viewModel.selectedConversationId.collectAsStateWithLifecycle()
    val streamState by viewModel.chatStreamState.collectAsStateWithLifecycle()
    val emotion by viewModel.avatarEmotion.collectAsStateWithLifecycle()
    val voiceStatus by viewModel.voiceStatus.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var inputText by remember { mutableStateOf("") }
    var showHistorySheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val src = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(src) { decoder, _, _ -> decoder.isMutableRequired = true }
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                viewModel.analyzePhoto(bitmap, inputText)
                inputText = ""
            } catch (_: Exception) {
                viewModel.showMessage("Could not decode image.")
            }
        }
    }

    LaunchedEffect(messages.size, streamState) {
        val total = messages.size + if (streamState !is StreamState.Idle) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(EmeraldDeep.copy(alpha = 0.4f), ObsidianVoid))
            )
            .padding(contentPadding)
    ) {
        // Header with animated mini avatar, status, auto-speak toggle, history & new chat
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            MiniNovaAvatarBadge(emotion = emotion, voiceStatus = voiceStatus, size = 42.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "NOVA Brain",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = when (voiceStatus) {
                        VoiceStatus.SPEAKING -> "Speaking aloud..."
                        VoiceStatus.LISTENING -> "Listening..."
                        else -> when (streamState) {
                            StreamState.Thinking -> "Reasoning..."
                            is StreamState.Streaming -> "Responding live..."
                            else -> "Multilingual • ${emotion.label}"
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = EmeraldNeon
                )
            }
            IconButton(
                onClick = {
                    if (voiceStatus == VoiceStatus.SPEAKING) viewModel.stopSpeaking()
                    else viewModel.updateAutoSpeak(!settings.autoSpeakReplies)
                },
                modifier = Modifier.testTag("chat_autospeak_toggle")
            ) {
                Icon(
                    imageVector = if (settings.autoSpeakReplies) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                    contentDescription = "Toggle auto speak",
                    tint = if (settings.autoSpeakReplies) EmeraldNeon else TextMuted
                )
            }
            IconButton(
                onClick = { showHistorySheet = true },
                modifier = Modifier.testTag("chat_history_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = "Conversation history",
                    tint = TextPrimary
                )
            }
            IconButton(
                onClick = { viewModel.startNewConversation() },
                modifier = Modifier.testTag("chat_new_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "New conversation",
                    tint = EmeraldNeon
                )
            }
        }

        // Message list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (messages.isEmpty() && streamState is StreamState.Idle) {
                item {
                    NovaEmptyState(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Start a conversation",
                        message = "Speak or type in English, Urdu, or Hindi. Attach a photo for instant analysis, or ask NOVA to plan multi-step tasks."
                    )
                }
            }
            items(messages, key = { it.id }) { message ->
                ChatMessageBubble(
                    message = message,
                    onSpeak = { viewModel.speakText(message.text, message.languageCode) },
                    onCopy = {
                        viewModel.controlManager.copyToClipboard("NOVA Message", message.text)
                        viewModel.showMessage("Copied to clipboard.")
                    },
                    onSaveMemory = {
                        viewModel.saveMemory(
                            category = MemoryCategory.KNOWLEDGE,
                            title = message.text.take(40),
                            content = message.text,
                            source = "CHAT"
                        )
                    },
                    onCreateTask = {
                        viewModel.planTask(message.text.take(400))
                    }
                )
            }
            when (val st = streamState) {
                StreamState.Thinking -> item("thinking") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(ObsidianCard)
                            .border(1.dp, EmeraldNeon.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                            .padding(14.dp)
                    ) {
                        Text("NOVA is reasoning...", style = MaterialTheme.typography.labelLarge, color = EmeraldNeon)
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
                            color = EmeraldNeon,
                            trackColor = ObsidianStroke
                        )
                    }
                }
                is StreamState.Streaming -> item("streaming") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(ObsidianCard)
                            .border(1.dp, VioletIris.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = st.text,
                            style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                            color = TextPrimary
                        )
                    }
                }
                is StreamState.Error -> item("error") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(CoralAlert.copy(alpha = 0.14f))
                            .border(1.dp, CoralAlert.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Text(st.message, style = MaterialTheme.typography.bodySmall, color = CoralAlert)
                    }
                }
                StreamState.Idle -> Unit
            }
        }

        // Composer bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(ObsidianCardElevated)
                .border(1.dp, ObsidianStroke, RoundedCornerShape(26.dp))
                .padding(start = 6.dp, end = 6.dp, top = 5.dp, bottom = 5.dp)
        ) {
            IconButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.testTag("chat_attach_photo_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Image,
                    contentDescription = "Attach image",
                    tint = TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Box(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                if (inputText.isEmpty()) {
                    Text(
                        text = "Ask anything (EN / اردو / हिंदी)...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = TextPrimary,
                        textDirection = TextDirection.Content
                    ),
                    maxLines = 4,
                    cursorBrush = SolidColor(EmeraldNeon),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (inputText.isNotBlank()) {
                            viewModel.sendChatMessage(inputText)
                            inputText = ""
                        }
                    }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_message_input")
                )
            }
            IconButton(
                onClick = { viewModel.openVoiceOverlay() },
                modifier = Modifier.testTag("chat_voice_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = "Open voice conversation",
                    tint = EmeraldNeon,
                    modifier = Modifier.size(22.dp)
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (inputText.isNotBlank()) EmeraldNeon else ObsidianStroke)
                    .clickable(enabled = inputText.isNotBlank()) {
                        viewModel.sendChatMessage(inputText)
                        inputText = ""
                    }
                    .testTag("chat_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send message",
                    tint = if (inputText.isNotBlank()) TextOnEmerald else TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = ObsidianCard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text("Conversations", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Spacer(Modifier.height(12.dp))
                if (conversations.isEmpty()) {
                    Text("No saved threads yet.", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                } else {
                    conversations.forEach { conv ->
                        val isActive = conv.id == activeConvId
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isActive) EmeraldDeep else ObsidianCardElevated)
                                .border(
                                    1.dp,
                                    if (isActive) EmeraldNeon.copy(alpha = 0.55f) else ObsidianStroke,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    viewModel.selectConversation(conv.id)
                                    showHistorySheet = false
                                }
                                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = conv.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (conv.lastPreview.isNotBlank()) {
                                    Text(
                                        text = conv.lastPreview,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(onClick = { viewModel.deleteConversation(conv.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete conversation",
                                    tint = CoralAlert,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: NovaMessage,
    onSpeak: () -> Unit,
    onCopy: () -> Unit,
    onSaveMemory: () -> Unit,
    onCreateTask: () -> Unit,
) {
    val isUser = MessageRole.fromRaw(message.role) == MessageRole.USER
    Column(
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = if (isUser) 20.dp else 6.dp,
                        bottomEnd = if (isUser) 6.dp else 20.dp
                    )
                )
                .background(if (isUser) ObsidianCardElevated else ObsidianCard)
                .border(
                    1.dp,
                    if (isUser) EmeraldNeon.copy(alpha = 0.25f) else ObsidianStroke,
                    RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = if (isUser) 20.dp else 6.dp,
                        bottomEnd = if (isUser) 6.dp else 20.dp
                    )
                )
                .padding(horizontal = 14.dp, vertical = 11.dp)
        ) {
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                color = TextPrimary
            )
        }
        if (!isUser) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onSpeak) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Speak reply",
                        tint = EmeraldNeon,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy reply",
                        tint = TextMuted,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(onClick = onSaveMemory) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = "Save to memory",
                        tint = VioletIris,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onCreateTask) {
                    Icon(
                        imageVector = Icons.Rounded.TaskAlt,
                        contentDescription = "Create task plan",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
