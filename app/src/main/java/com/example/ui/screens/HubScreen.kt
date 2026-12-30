package com.example.ui.screens

import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.MemoryCategory
import com.example.data.model.NovaTaskStatus
import com.example.data.model.ProposalStatus
import com.example.data.providers.AiChatProvider
import com.example.data.providers.ProviderKeys
import com.example.ui.components.NovaEmptyState
import com.example.ui.components.NovaGlassCard
import com.example.ui.components.NovaStatusChip
import com.example.ui.theme.AmberWarn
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

@Composable
fun HubScreen(
    viewModel: NovaViewModel,
    initialSection: Int = 0,
    onSignOut: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    var section by remember(initialSection) { mutableStateOf(initialSection) }
    val sections = listOf("Tasks", "Memory", "Controls", "Self-Dev", "Privacy")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .padding(contentPadding)
    ) {
        // Agent Topology Hero Banner using attached AgentShield reference artwork
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(22.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.nova_agent_network),
                contentDescription = "NOVA autonomous agent network",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(ObsidianVoid.copy(alpha = 0.90f), Color.Transparent)
                        )
                    )
                    .padding(16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Column {
                    NovaStatusChip(label = "AGENT COMMAND", color = EmeraldNeon)
                    Spacer(Modifier.height(6.dp))
                    Text("Autonomy Hub", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text("Tasks, Memory, Device, Self-Dev & Privacy", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            sections.forEachIndexed { idx, label ->
                FilterChip(
                    selected = section == idx,
                    onClick = { section = idx },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldNeon,
                        selectedLabelColor = TextOnEmerald,
                        containerColor = ObsidianCard,
                        labelColor = TextSecondary
                    ),
                    modifier = Modifier.testTag("hub_section_${label.lowercase()}")
                )
            }
        }

        when (section) {
            0 -> TasksSection(viewModel)
            1 -> MemorySection(viewModel)
            2 -> ControlsAndToolsSection(viewModel)
            3 -> SelfDevSection(viewModel)
            else -> PrivacyAndSettingsSection(viewModel, onSignOut)
        }
    }
}

@Composable
private fun TasksSection(viewModel: NovaViewModel) {
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val busy by viewModel.taskGenBusy.collectAsStateWithLifecycle()
    var goalInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NovaGlassCard(borderColor = CyanPulse.copy(alpha = 0.35f)) {
                Text("Plan Autonomous Task", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = goalInput,
                    onValueChange = { goalInput = it },
                    placeholder = { Text("e.g., Create a YouTube video about AI agents") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldNeon,
                        unfocusedBorderColor = ObsidianStroke,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("task_goal_input")
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        viewModel.planTask(goalInput)
                        goalInput = ""
                    },
                    enabled = !busy && goalInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = TextOnEmerald),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("task_plan_button")
                ) {
                    if (busy) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = TextOnEmerald, strokeWidth = 2.dp)
                    else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Generate Multi-Step Plan")
                    }
                }
            }
        }
        if (tasks.isEmpty()) {
            item {
                NovaEmptyState(
                    icon = Icons.Rounded.TaskAlt,
                    title = "No autonomous tasks yet",
                    message = "Ask NOVA to plan any multi-step goal with specialized agent delegation and explicit approval gates."
                )
            }
        }
        items(tasks, key = { it.id }) { task ->
            val st = NovaTaskStatus.fromRaw(task.status)
            val total = task.steps.size.coerceAtLeast(1)
            val progress = (task.completedSteps.toFloat() / total.toFloat()).coerceIn(0f, 1f)
            val chipColor = when (st) {
                NovaTaskStatus.COMPLETED -> EmeraldNeon
                NovaTaskStatus.AWAITING_APPROVAL -> AmberWarn
                NovaTaskStatus.RUNNING -> CyanPulse
                NovaTaskStatus.FAILED -> CoralAlert
                NovaTaskStatus.PENDING -> TextSecondary
            }
            NovaGlassCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(task.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(task.agentRole, style = MaterialTheme.typography.labelSmall, color = VioletIris)
                    }
                    NovaStatusChip(label = st.label, color = chipColor)
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
                    color = EmeraldNeon,
                    trackColor = ObsidianStroke
                )
                Spacer(Modifier.height(8.dp))
                task.steps.forEachIndexed { idx, step ->
                    val done = idx < task.completedSteps
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val next = if (done) idx.toLong() else (idx + 1).toLong()
                                viewModel.advanceTask(task, next)
                            }
                            .padding(vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (done) EmeraldNeon else ObsidianStroke,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (done) TextMuted else TextPrimary
                        )
                    }
                }
                if (task.outputSummary.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(task.outputSummary, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (st == NovaTaskStatus.AWAITING_APPROVAL) {
                        Button(
                            onClick = { viewModel.approveTask(task) },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberWarn, contentColor = ObsidianVoid),
                            modifier = Modifier.testTag("approve_task_${task.id}")
                        ) {
                            Text("Approve Execution")
                        }
                    } else Spacer(Modifier.width(1.dp))
                    IconButton(onClick = { viewModel.deleteTask(task.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task", tint = CoralAlert)
                    }
                }
            }
        }
    }
}

@Composable
private fun MemorySection(viewModel: NovaViewModel) {
    val context = LocalContext.current
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var filterCat by remember { mutableStateOf<MemoryCategory?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            val payload = memories.joinToString("\n\n---\n\n") { m ->
                "[${m.category}] ${m.title}\n${m.content}"
            }
            try {
                context.contentResolver.openOutputStream(uri)?.use { it.write(payload.toByteArray()) }
                viewModel.showMessage("Memories exported.")
            } catch (_: Exception) {
                viewModel.showMessage("Export failed.")
            }
        }
    }

    val filtered = remember(memories, query, filterCat) {
        memories.filter { m ->
            val catOk = filterCat == null || m.category == filterCat?.name
            val qOk = query.isBlank() || m.title.contains(query, true) || m.content.contains(query, true)
            catOk && qOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search memory...") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldNeon,
                        unfocusedBorderColor = ObsidianStroke,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showAddDialog = true }, modifier = Modifier.testTag("memory_add_button")) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add memory", tint = EmeraldNeon)
                }
                IconButton(onClick = { exportLauncher.launch("nova_memories_export.txt") }) {
                    Icon(Icons.Rounded.Download, contentDescription = "Export memories", tint = CyanPulse)
                }
            }
        }
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                FilterChip(
                    selected = filterCat == null,
                    onClick = { filterCat = null },
                    label = { Text("All") }
                )
                MemoryCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = filterCat == cat,
                        onClick = { filterCat = if (filterCat == cat) null else cat },
                        label = { Text(cat.label) }
                    )
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                NovaEmptyState(
                    icon = Icons.Rounded.Memory,
                    title = "No memories found",
                    message = "NOVA remembers key facts from chats and pages you save — synced privately to your Google account."
                )
            }
        }
        items(filtered, key = { it.id }) { mem ->
            NovaGlassCard(borderColor = if (mem.pinned) EmeraldNeon.copy(alpha = 0.5f) else ObsidianStroke) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(mem.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        NovaStatusChip(label = mem.category, color = VioletIris)
                    }
                    Row {
                        IconButton(onClick = { viewModel.toggleMemoryPin(mem.id, !mem.pinned) }) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = "Pin memory",
                                tint = if (mem.pinned) EmeraldNeon else TextMuted
                            )
                        }
                        IconButton(onClick = { viewModel.deleteMemory(mem.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete memory", tint = CoralAlert)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(mem.content, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf(MemoryCategory.KNOWLEDGE) }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = ObsidianCardElevated,
            title = { Text("Add Persistent Memory", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") })
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Details") }, minLines = 3)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MemoryCategory.entries.forEach { c ->
                            FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c.label) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveMemory(cat, title, content)
                        showAddDialog = false
                    },
                    enabled = title.isNotBlank() && content.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = TextOnEmerald)
                ) { Text("Save") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ControlsAndToolsSection(viewModel: NovaViewModel) {
    val tools by viewModel.tools.collectAsStateWithLifecycle()
    val installedApps = remember { viewModel.controlManager.getInstalledApps(12) }
    val accEnabled = remember { viewModel.controlManager.isAccessibilityEnabled() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NovaGlassCard(borderColor = EmeraldNeon.copy(alpha = 0.35f)) {
                Text("Android Mobile Control", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text("Every sensitive action requests confirmation before launching.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ControlActionButton(Icons.Rounded.Wifi, "Wi-Fi") {
                        viewModel.requestDeviceAction("Open Wi-Fi Settings", "Navigate to Android wireless & Wi-Fi panel.") {
                            viewModel.controlManager.openSettingsScreen(Settings.ACTION_WIFI_SETTINGS, "Wi-Fi Settings")
                        }
                    }
                    ControlActionButton(Icons.Rounded.Notifications, "Alerts") {
                        viewModel.requestDeviceAction("Open Notification Settings", "Review app notification permissions.") {
                            viewModel.controlManager.openSettingsScreen(Settings.ACTION_APP_NOTIFICATION_SETTINGS, "Notifications")
                        }
                    }
                    ControlActionButton(Icons.Rounded.CalendarMonth, "Calendar") {
                        viewModel.requestDeviceAction("Create Calendar Event", "Open Android Calendar event composer.") {
                            viewModel.controlManager.createCalendarEvent("NOVA Planning Session", "Scheduled via NOVA AI")
                        }
                    }
                    ControlActionButton(Icons.Rounded.Alarm, "Alarm") {
                        viewModel.requestDeviceAction("Set Morning Alarm", "Draft a 07:30 alarm in Clock.") {
                            viewModel.controlManager.setAlarm(7, 30, "NOVA Morning Check-in")
                        }
                    }
                    ControlActionButton(Icons.Rounded.Email, "Email") {
                        viewModel.requestDeviceAction("Compose Email", "Open Android email client draft.") {
                            viewModel.controlManager.composeEmail("Draft from NOVA AI", "Hello,")
                        }
                    }
                    ControlActionButton(Icons.Rounded.AccessibilityNew, if (accEnabled) "Access ON" else "Access") {
                        viewModel.requestDeviceAction("Accessibility Settings", "Review Accessibility Service controls.") {
                            viewModel.controlManager.openSettingsScreen(Settings.ACTION_ACCESSIBILITY_SETTINGS, "Accessibility Settings")
                        }
                    }
                    ControlActionButton(Icons.Rounded.Settings, "Settings") {
                        viewModel.requestDeviceAction("Open System Settings", "Launch Android Settings.") {
                            viewModel.controlManager.openSettingsScreen(Settings.ACTION_SETTINGS, "Settings")
                        }
                    }
                }
            }
        }

        if (installedApps.isNotEmpty()) {
            item {
                NovaGlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Apps, contentDescription = null, tint = CyanPulse, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Launch Installed Apps", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        installedApps.forEach { app ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(ObsidianCardElevated)
                                    .border(1.dp, ObsidianStroke, RoundedCornerShape(50))
                                    .clickable {
                                        viewModel.requestDeviceAction(
                                            title = "Launch ${app.label}",
                                            description = "Open installed app (${app.packageName})."
                                        ) {
                                            viewModel.controlManager.launchApp(app.packageName)
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                Text(app.label, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }

        item {
            NovaGlassCard(borderColor = CyanPulse.copy(alpha = 0.35f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Key, contentDescription = null, tint = CyanPulse, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("AI & Voice API Providers", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Spacer(Modifier.height(6.dp))
                ProviderStatusRow("Gemini (Firebase AI Logic)", "Built-in · App Check", configured = true, badge = "Active")
                ProviderStatusRow("Firebase Auth & Firestore", "google-services.json", configured = true, badge = "Active")
                ProviderStatusRow("SearchAPI (Google Search)", "SEARCH_API_KEY", configured = ProviderKeys.isSearchApiConfigured)
                ProviderStatusRow("ElevenLabs (Multilingual TTS)", "ELEVENLABS_API_KEY", configured = ProviderKeys.isElevenLabsConfigured)
                ProviderStatusRow("Supabase (Anon Key)", "SUPABASE_API_KEY", configured = ProviderKeys.isSupabaseConfigured)
                ProviderStatusRow("Cloudinary (Public Key)", "CLOUDINARY_API_KEY", configured = ProviderKeys.isCloudinaryConfigured)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Manage optional LLM keys under Privacy → AI Engines. Never paste raw keys in chat or keep Stripe secret keys in an APK.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }

        item {
            Text("Connected Tools & Integrations", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Text("No raw passwords stored. OAuth services clearly display setup status.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
        items(tools, key = { it.id }) { tool ->
            NovaGlassCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tool.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(tool.endpointNote, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        Spacer(Modifier.height(4.dp))
                        NovaStatusChip(
                            label = tool.statusLabel,
                            color = if (tool.statusLabel.startsWith("Active") || tool.statusLabel.startsWith("Intent")) EmeraldNeon else AmberWarn
                        )
                    }
                    Switch(
                        checked = tool.enabled,
                        onCheckedChange = { viewModel.toggleTool(tool, it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = TextOnEmerald, checkedTrackColor = EmeraldNeon)
                    )
                }
            }
        }
    }
}

@Composable
private fun ControlActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(74.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianCardElevated)
            .border(1.dp, ObsidianStroke, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = EmeraldNeon, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1)
    }
}

@Composable
private fun SelfDevSection(viewModel: NovaViewModel) {
    val proposals by viewModel.proposals.collectAsStateWithLifecycle()
    val busy by viewModel.proposalGenBusy.collectAsStateWithLifecycle()
    var module by remember { mutableStateOf("VoiceEngine") }
    var observation by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NovaGlassCard(borderColor = VioletIris.copy(alpha = 0.4f)) {
                Text("Controlled Self-Development", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text("Analyze modules and draft safe improvement proposals. Production code is never auto-modified without explicit approval.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    listOf("VoiceEngine", "AvatarStage", "BrowserAgent", "MemoryStore", "VideoStudio", "Security").forEach { m ->
                        FilterChip(selected = module == m, onClick = { module = m }, label = { Text(m) })
                    }
                }
                OutlinedTextField(
                    value = observation,
                    onValueChange = { observation = it },
                    placeholder = { Text("Describe bug, bottleneck, or feature idea...") },
                    minLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VioletIris,
                        unfocusedBorderColor = ObsidianStroke,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("selfdev_observation_input")
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        viewModel.generateProposal(module, observation)
                        observation = ""
                    },
                    enabled = !busy && observation.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = VioletIris, contentColor = ObsidianVoid),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("selfdev_generate_button")
                ) {
                    if (busy) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ObsidianVoid, strokeWidth = 2.dp)
                    else Text("Generate Improvement Proposal")
                }
            }
        }
        if (proposals.isEmpty()) {
            item {
                NovaEmptyState(
                    icon = Icons.Rounded.Code,
                    title = "No proposals yet",
                    message = "Select a module above to generate a reviewed, versioned architectural improvement proposal."
                )
            }
        }
        items(proposals, key = { it.id }) { prop ->
            val status = ProposalStatus.fromRaw(prop.status)
            NovaGlassCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(prop.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("${prop.module} • Risk: ${prop.riskLevel}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                    NovaStatusChip(
                        label = status.label,
                        color = when (status) {
                            ProposalStatus.APPROVED -> EmeraldNeon
                            ProposalStatus.REJECTED -> CoralAlert
                            ProposalStatus.PENDING_REVIEW -> AmberWarn
                        }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text("Finding: ${prop.finding}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(4.dp))
                Text("Proposal: ${prop.recommendation}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                if (status == ProposalStatus.PENDING_REVIEW) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { viewModel.decideProposal(prop, approved = true) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = TextOnEmerald)
                        ) { Text("Approve") }
                        OutlinedButton(onClick = { viewModel.decideProposal(prop, approved = false) }) {
                            Text("Reject", color = CoralAlert)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacyAndSettingsSection(
    viewModel: NovaViewModel,
    onSignOut: () -> Unit,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    var confirmWipe by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NovaGlassCard(borderColor = EmeraldNeon.copy(alpha = 0.35f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = EmeraldNeon, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Security & Voice Controls", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }
                Spacer(Modifier.height(10.dp))
                ToggleRow("Require Action Approval", "Ask before opening apps, settings, or intents", settings.requireActionApproval) {
                    viewModel.updateRequireApproval(it)
                }
                ToggleRow("Strict Safe Browsing", "Warn on non-HTTPS or phishing-like URLs", settings.safeBrowsingStrict) {
                    viewModel.updateSafeBrowsing(it)
                }
                ToggleRow("Auto-Speak Replies", "Read NOVA chat responses aloud via TTS", settings.autoSpeakReplies) {
                    viewModel.updateAutoSpeak(it)
                }
                ToggleRow("Continuous Voice Loop", "Auto-listen again after NOVA finishes speaking", settings.continuousVoiceMode) {
                    viewModel.updateContinuousVoice(it)
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { confirmWipe = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Clear Memories", color = CoralAlert)
                    }
                    Button(
                        onClick = onSignOut,
                        colors = ButtonDefaults.buttonColors(containerColor = ObsidianCardElevated, contentColor = TextPrimary),
                        modifier = Modifier.weight(1f).testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                }
            }
        }

        item {
            NovaGlassCard(borderColor = VioletIris.copy(alpha = 0.4f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Key, contentDescription = null, tint = VioletIris, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("AI Engines & Third-Party Keys", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Keys are read securely from BuildConfig via the Secrets panel in AI Studio. No raw keys are stored in app settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Spacer(Modifier.height(10.dp))
                Text("Chat Brain Engine", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    AiChatProvider.entries.forEach { provider ->
                        val isSelected = settings.aiProvider == provider.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.updateAiProvider(provider.id) },
                            label = { Text(provider.shortLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (provider == AiChatProvider.GEMINI) EmeraldNeon else CyanPulse,
                                selectedLabelColor = if (provider == AiChatProvider.GEMINI) TextOnEmerald else ObsidianVoid,
                                containerColor = ObsidianCardElevated,
                                labelColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("provider_chip_${provider.id}")
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                ToggleRow(
                    title = "ElevenLabs Neural Voice",
                    subtitle = if (ProviderKeys.isElevenLabsConfigured) {
                        "Active for multilingual speech with device TTS fallback"
                    } else {
                        "Add ELEVENLABS_API_KEY in Secrets (using device TTS)"
                    },
                    checked = settings.useElevenLabsVoice
                ) { viewModel.updateUseElevenLabsVoice(it) }
                Spacer(Modifier.height(8.dp))
                AiChatProvider.entries.forEach { provider ->
                    if (provider == AiChatProvider.GEMINI) {
                        ProviderStatusRow(provider.displayName, "Keyless via App Check", configured = true, badge = "Active")
                    } else {
                        ProviderStatusRow(
                            name = provider.displayName,
                            keyHint = "${provider.envVarName} · ${provider.defaultModel}",
                            configured = ProviderKeys.isConfigured(provider)
                        )
                    }
                }
                ProviderStatusRow("Firebase Auth & Firestore", "google-services.json", configured = true, badge = "Active")
                ProviderStatusRow("SearchAPI", "SEARCH_API_KEY", configured = ProviderKeys.isSearchApiConfigured)
                ProviderStatusRow("ElevenLabs", "ELEVENLABS_API_KEY", configured = ProviderKeys.isElevenLabsConfigured)
                ProviderStatusRow("Supabase (Anon Key)", "SUPABASE_API_KEY", configured = ProviderKeys.isSupabaseConfigured)
                ProviderStatusRow("Cloudinary (Public Key)", "CLOUDINARY_API_KEY", configured = ProviderKeys.isCloudinaryConfigured)
                ProviderStatusRow("Stripe Payments", "Server-side only (excluded from APK)", configured = false, badge = "Backend Only")
            }
        }

        item {
            Text("Security Audit Log (${auditLogs.size})", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        }
        if (auditLogs.isEmpty()) {
            item {
                NovaEmptyState(
                    icon = Icons.Rounded.PhoneAndroid,
                    title = "No audit events yet",
                    message = "Device actions, AI page scans, memory edits, and approvals appear here automatically."
                )
            }
        }
        items(auditLogs, key = { it.id }) { log ->
            NovaGlassCard(containerColor = ObsidianCard) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(log.action, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                    NovaStatusChip(
                        label = log.outcome,
                        color = when (log.outcome) {
                            "EXECUTED", "APPROVED", "COMPLETED", "SAVED" -> EmeraldNeon
                            "DECLINED", "FAILED", "DELETED" -> CoralAlert
                            else -> CyanPulse
                        }
                    )
                }
                Text("${log.category} • ${log.detail}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }
        }
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            containerColor = ObsidianCardElevated,
            title = { Text("Delete all cloud memories?", color = TextPrimary) },
            text = { Text("This permanently deletes your saved memories from Firestore.", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllMemories()
                        confirmWipe = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralAlert, contentColor = ObsidianVoid)
                ) { Text("Delete All") }
            },
            dismissButton = {
                OutlinedButton(onClick = { confirmWipe = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = TextOnEmerald, checkedTrackColor = EmeraldNeon)
        )
    }
}

@Composable
private fun ProviderStatusRow(
    name: String,
    keyHint: String,
    configured: Boolean,
    badge: String = if (configured) "Configured" else "Add in Secrets",
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text(keyHint, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        }
        NovaStatusChip(
            label = badge,
            color = if (configured) EmeraldNeon else AmberWarn
        )
    }
}
