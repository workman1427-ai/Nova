package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.MemoryCategory
import com.example.data.model.NovaStudioProject
import com.example.data.model.VideoFormat
import com.example.ui.components.NovaEmptyState
import com.example.ui.components.NovaGlassCard
import com.example.ui.components.NovaStatusChip
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanPulse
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

@Composable
fun StudioScreen(
    viewModel: NovaViewModel,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val projects by viewModel.studioProjects.collectAsStateWithLifecycle()
    val videoBusy by viewModel.videoGenBusy.collectAsStateWithLifecycle()
    val writingState by viewModel.writingStreamState.collectAsStateWithLifecycle()

    // SAF zero-permission document export launcher
    var pendingExportText by remember { mutableStateOf("") }
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null && pendingExportText.isNotBlank()) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(pendingExportText.toByteArray(Charsets.UTF_8))
                }
                viewModel.showMessage("Exported file successfully.")
            } catch (_: Exception) {
                viewModel.showMessage("Export failed.")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .padding(contentPadding)
    ) {
        // Hero visual banner using attached holographic video studio artwork
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(22.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.nova_studio_banner),
                contentDescription = "NOVA AI Creative Studio banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(ObsidianVoid.copy(alpha = 0.88f), Color.Transparent)
                        )
                    )
                    .padding(18.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Column {
                    NovaStatusChip(label = "CREATIVE ENGINE", color = CyanPulse)
                    Spacer(Modifier.height(6.dp))
                    Text("NOVA Studio", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text("Video Blueprints & Writing Lab", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = ObsidianVoid,
            contentColor = EmeraldNeon,
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Video Studio") },
                icon = { Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Writing & Code") },
                icon = { Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
        }

        if (selectedTab == 0) {
            VideoStudioTab(
                projects = projects,
                busy = videoBusy,
                onGenerate = { prompt, fmt, res, voice ->
                    viewModel.generateVideoBlueprint(prompt, fmt, res, voice)
                },
                onSpeakScript = { script -> viewModel.speakText(script) },
                onExportProject = { proj ->
                    pendingExportText = buildString {
                        appendLine("TITLE: ${proj.title}")
                        appendLine("FORMAT: ${proj.format} (${proj.resolution})")
                        appendLine("VOICE: ${proj.voiceStyle}")
                        appendLine("\n--- DESCRIPTION ---\n${proj.description}")
                        appendLine("\n--- SCRIPT ---\n${proj.script}")
                        appendLine("\n--- SCENES ---")
                        proj.scenes.forEach { appendLine("- $it") }
                        appendLine("\n--- MUSIC & SFX ---\n${proj.musicCue}")
                        appendLine("\n--- THUMBNAIL PROMPT ---\n${proj.thumbnailPrompt}")
                        appendLine("\n--- SRT SUBTITLES ---\n${proj.subtitles}")
                    }
                    exportLauncher.launch("${proj.title.take(24).replace(" ", "_")}_blueprint.txt")
                },
                onShareProject = { proj ->
                    viewModel.controlManager.shareText(proj.title, "${proj.title}\n\n${proj.script}\n\n${proj.description}")
                },
                onDeleteProject = { viewModel.deleteStudioProject(it) }
            )
        } else {
            WritingStudioTab(
                streamState = writingState,
                onRun = { mode, text, lang -> viewModel.runWritingAssistant(mode, text, lang) },
                onCopy = {
                    viewModel.controlManager.copyToClipboard("NOVA Draft", it)
                    viewModel.showMessage("Copied to clipboard.")
                },
                onShare = { viewModel.controlManager.shareText("NOVA Draft", it) },
                onSaveMemory = {
                    viewModel.saveMemory(MemoryCategory.KNOWLEDGE, "Studio Draft", it, source = "STUDIO")
                },
                onExport = { text ->
                    pendingExportText = text
                    exportLauncher.launch("nova_document.txt")
                }
            )
        }
    }
}

@Composable
private fun VideoStudioTab(
    projects: List<NovaStudioProject>,
    busy: Boolean,
    onGenerate: (String, VideoFormat, String, String) -> Unit,
    onSpeakScript: (String) -> Unit,
    onExportProject: (NovaStudioProject) -> Unit,
    onShareProject: (NovaStudioProject) -> Unit,
    onDeleteProject: (String) -> Unit,
) {
    var prompt by remember { mutableStateOf("") }
    var format by remember { mutableStateOf(VideoFormat.SHORTS) }
    var resolution by remember { mutableStateOf("1080p") }
    var voiceStyle by remember { mutableStateOf("Natural Female (Warm)") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            NovaGlassCard(borderColor = VioletIris.copy(alpha = 0.35f)) {
                Text("Generate Video Blueprint", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Creates complete script, scenes, SRT subtitles, music cues & thumbnail prompt. Connect an external MP4 render provider in Hub → Integrations for final video rendering.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    placeholder = { Text("e.g., 60-second YouTube Short on how autonomous AI agents work") },
                    minLines = 3,
                    maxLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldNeon,
                        unfocusedBorderColor = ObsidianStroke,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = EmeraldNeon
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("studio_video_prompt_input")
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    VideoFormat.entries.forEach { fmt ->
                        FilterChip(
                            selected = format == fmt,
                            onClick = { format = fmt },
                            label = { Text("${fmt.label} ${fmt.ratioLabel}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldNeon.copy(alpha = 0.2f),
                                selectedLabelColor = EmeraldNeon
                            )
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    listOf("720p", "1080p", "4K").forEach { res ->
                        FilterChip(
                            selected = resolution == res,
                            onClick = { resolution = res },
                            label = { Text(res) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VioletIris.copy(alpha = 0.22f),
                                selectedLabelColor = VioletIris
                            )
                        )
                    }
                    listOf("Natural Female (Warm)", "Executive Male", "Bilingual EN/UR").forEach { vs ->
                        FilterChip(
                            selected = voiceStyle == vs,
                            onClick = { voiceStyle = vs },
                            label = { Text(vs) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanPulse.copy(alpha = 0.2f),
                                selectedLabelColor = CyanPulse
                            )
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        onGenerate(prompt, format, resolution, voiceStyle)
                        prompt = ""
                    },
                    enabled = !busy && prompt.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = TextOnEmerald),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("studio_generate_video_button")
                ) {
                    if (busy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = TextOnEmerald, strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Generating Blueprint...")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Create Script, Scenes & Subtitles")
                    }
                }
            }
        }

        if (projects.isEmpty()) {
            item {
                NovaEmptyState(
                    icon = Icons.Rounded.VideoLibrary,
                    title = "No studio blueprints yet",
                    message = "Enter any topic above to generate a complete script, scene plan, SRT subtitles, and thumbnail prompt saved to your cloud library."
                )
            }
        }

        items(projects, key = { it.id }) { proj ->
            NovaGlassCard(containerColor = ObsidianCard) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(proj.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NovaStatusChip(label = proj.format, color = EmeraldNeon)
                            NovaStatusChip(label = proj.resolution, color = VioletIris)
                        }
                    }
                    IconButton(onClick = { onDeleteProject(proj.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete project", tint = CoralAlert)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("SCRIPT", style = MaterialTheme.typography.labelSmall, color = EmeraldNeon)
                Text(proj.script, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                if (proj.scenes.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("SCENES (${proj.scenes.size})", style = MaterialTheme.typography.labelSmall, color = CyanPulse)
                    proj.scenes.forEach { scene ->
                        Text("• $scene", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("MUSIC & SFX: ${proj.musicCue}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                Spacer(Modifier.height(4.dp))
                Text("THUMBNAIL: ${proj.thumbnailPrompt}", style = MaterialTheme.typography.bodySmall, color = VioletIris)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = { onSpeakScript(proj.script) }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Read voiceover", tint = EmeraldNeon)
                    }
                    IconButton(onClick = { onExportProject(proj) }) {
                        Icon(Icons.Rounded.Download, contentDescription = "Export blueprint", tint = CyanPulse)
                    }
                    IconButton(onClick = { onShareProject(proj) }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share blueprint", tint = TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun WritingStudioTab(
    streamState: StreamState,
    onRun: (String, String, String) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onSaveMemory: (String) -> Unit,
    onExport: (String) -> Unit,
) {
    var mode by remember { mutableStateOf("Email") }
    var targetLang by remember { mutableStateOf("Urdu") }
    var input by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            NovaGlassCard {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    listOf("Email", "Translate", "Grammar", "Code", "Document").forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { mode = m },
                            label = { Text(m) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldNeon.copy(alpha = 0.2f),
                                selectedLabelColor = EmeraldNeon
                            )
                        )
                    }
                }
                if (mode == "Translate") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Urdu", "English", "Hindi", "Arabic").forEach { lang ->
                            FilterChip(
                                selected = targetLang == lang,
                                onClick = { targetLang = lang },
                                label = { Text(lang) }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Enter text, email request, or coding prompt...") },
                    minLines = 4,
                    maxLines = 8,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldNeon,
                        unfocusedBorderColor = ObsidianStroke,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("studio_writing_input")
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onRun(mode, input, targetLang) },
                    enabled = input.isNotBlank() && streamState !is StreamState.Thinking,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = TextOnEmerald),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("studio_writing_run_button")
                ) {
                    Text("Run $mode Assistant")
                }
            }
        }

        when (streamState) {
            StreamState.Thinking -> item {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = EmeraldNeon, trackColor = ObsidianStroke)
            }
            is StreamState.Streaming -> item {
                NovaGlassCard(borderColor = EmeraldNeon.copy(alpha = 0.4f), containerColor = ObsidianCardElevated) {
                    Text(
                        text = streamState.text,
                        style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(10.dp))
                    Row {
                        IconButton(onClick = { onCopy(streamState.text) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = EmeraldNeon)
                        }
                        IconButton(onClick = { onShare(streamState.text) }) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share", tint = TextPrimary)
                        }
                        IconButton(onClick = { onSaveMemory(streamState.text) }) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save to memory", tint = VioletIris)
                        }
                        IconButton(onClick = { onExport(streamState.text) }) {
                            Icon(Icons.Rounded.Download, contentDescription = "Export file", tint = CyanPulse)
                        }
                    }
                }
            }
            is StreamState.Error -> item {
                Text(streamState.message, style = MaterialTheme.typography.bodyMedium, color = CoralAlert)
            }
            StreamState.Idle -> Unit
        }
    }
}
