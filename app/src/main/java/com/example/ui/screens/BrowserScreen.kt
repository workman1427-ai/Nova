package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.MemoryCategory
import com.example.data.providers.ProviderKeys
import com.example.ui.components.NovaGlassCard
import com.example.ui.components.NovaStatusChip
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CoralAlert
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
import com.example.ui.viewmodel.StreamState

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(
    viewModel: NovaViewModel,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val tabs by viewModel.browserTabs.collectAsStateWithLifecycle()
    val activeTabId by viewModel.activeTabId.collectAsStateWithLifecycle()
    val summaryState by viewModel.browserSummaryState.collectAsStateWithLifecycle()
    val webSearchResults by viewModel.webSearchResults.collectAsStateWithLifecycle()
    val webSearchBusy by viewModel.webSearchBusy.collectAsStateWithLifecycle()
    val webSearchError by viewModel.webSearchError.collectAsStateWithLifecycle()
    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()

    var addressInput by remember(activeTab.id) { mutableStateOf(activeTab.url) }
    var pageTitle by remember(activeTab.id) { mutableStateOf(activeTab.title) }
    var progress by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var showSummarySheet by remember { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val (isSafe, safetyNote) = remember(activeTab.url) {
        viewModel.controlManager.assessUrlSafety(activeTab.url)
    }

    LaunchedEffect(activeTab.url) {
        addressInput = activeTab.url
    }

    fun navigateInput(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        val url = when {
            trimmed.startsWith("https://") || trimmed.startsWith("http://") -> trimmed
            trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
            else -> "https://www.google.com/search?q=${android.net.Uri.encode(trimmed)}"
        }
        viewModel.updateActiveTab(url, pageTitle)
        webViewRef?.loadUrl(url)
    }

    fun triggerSummarize() {
        val wv = webViewRef
        showSummarySheet = true
        if (wv != null) {
            wv.evaluateJavascript("(function(){return document.body ? document.body.innerText : '';})()") { result ->
                val cleaned = result
                    ?.trim()
                    ?.removeSurrounding("\"")
                    ?.replace("\\n", "\n")
                    ?.replace("\\\"", "\"")
                    .orEmpty()
                viewModel.summarizePage(
                    url = wv.url ?: activeTab.url,
                    title = wv.title ?: pageTitle,
                    pageText = cleaned
                )
            }
        } else {
            viewModel.summarizePage(activeTab.url, pageTitle, "")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .padding(contentPadding)
    ) {
        // Multi-tab workspace bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEach { tab ->
                val isSelected = tab.id == activeTabId
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (isSelected) EmeraldDeep else ObsidianCard)
                        .border(
                            1.dp,
                            if (isSelected) EmeraldNeon.copy(alpha = 0.55f) else ObsidianStroke,
                            RoundedCornerShape(50)
                        )
                        .clickable {
                            viewModel.selectBrowserTab(tab.id)
                            webViewRef?.loadUrl(tab.url)
                        }
                        .padding(start = 12.dp, end = if (tabs.size > 1) 4.dp else 12.dp, top = 6.dp, bottom = 6.dp)
                ) {
                    Text(
                        text = tab.title.take(18),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) EmeraldNeon else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (tabs.size > 1) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close tab",
                            tint = TextMuted,
                            modifier = Modifier
                                .padding(start = 6.dp)
                                .size(18.dp)
                                .clickable { viewModel.closeBrowserTab(tab.id) }
                        )
                    }
                }
            }
            IconButton(
                onClick = { viewModel.addBrowserTab("https://www.google.com", "Research") },
                modifier = Modifier.testTag("browser_new_tab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "New tab", tint = EmeraldNeon)
            }
        }

        // Address bar + security indicator + nav controls
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(ObsidianCardElevated)
                .border(1.dp, ObsidianStroke, RoundedCornerShape(18.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = if (isSafe) Icons.Rounded.Lock else Icons.Rounded.Warning,
                contentDescription = safetyNote,
                tint = if (isSafe) EmeraldNeon else AmberWarn,
                modifier = Modifier.size(16.dp).padding(start = 2.dp)
            )
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = addressInput,
                onValueChange = { addressInput = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                cursorBrush = SolidColor(EmeraldNeon),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { navigateInput(addressInput) }),
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp)
                    .testTag("browser_url_input")
            )
            IconButton(onClick = { webViewRef?.goBack() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextSecondary, modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = { webViewRef?.goForward() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Forward", tint = TextSecondary, modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = { webViewRef?.reload() }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reload", tint = TextSecondary, modifier = Modifier.size(19.dp))
            }
        }

        // Quick AI action strip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(EmeraldNeon)
                    .clickable { triggerSummarize() }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("browser_summarize_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = TextOnEmerald, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text("Summarize Page", style = MaterialTheme.typography.labelLarge, color = TextOnEmerald)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ObsidianCard)
                    .border(1.dp, CyanPulse.copy(alpha = 0.55f), RoundedCornerShape(50))
                    .clickable { showSearchSheet = true }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("browser_web_search_button")
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = CyanPulse, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text("Web Search", style = MaterialTheme.typography.labelLarge, color = CyanPulse)
            }
            NovaStatusChip(
                label = if (isSafe) "HTTPS Safe" else "Check URL",
                color = if (isSafe) CyanPulse else AmberWarn
            )
            listOf(
                "AI News" to "https://news.ycombinator.com",
                "Wikipedia" to "https://en.m.wikipedia.org",
                "GitHub" to "https://github.com/explore",
            ).forEach { (label, url) ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ObsidianCard)
                        .border(1.dp, ObsidianStroke, RoundedCornerShape(50))
                        .clickable { navigateInput(url) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
            IconButton(
                onClick = {
                    viewModel.requestDeviceAction(
                        title = "Open in External Browser",
                        description = "Launch ${activeTab.url} in your default Android browser.",
                        category = "BROWSER"
                    ) {
                        viewModel.controlManager.openExternalUrl(activeTab.url)
                    }
                }
            ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open externally", tint = VioletIris, modifier = Modifier.size(19.dp))
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = EmeraldNeon,
                trackColor = ObsidianStroke
            )
        }

        // Sandboxed real Android WebView
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (!url.isNullOrBlank()) {
                                val t = view?.title.orEmpty()
                                pageTitle = t
                                viewModel.updateActiveTab(url, t)
                            }
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                        }
                    }
                    loadUrl(activeTab.url)
                    webViewRef = this
                }
            },
            update = { webViewRef = it },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )
    }

    if (showSummarySheet) {
        ModalBottomSheet(
            onDismissRequest = { showSummarySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = ObsidianCard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("AI Page Summary", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    NovaStatusChip(label = if (isSafe) "Safe" else "Review", color = if (isSafe) EmeraldNeon else AmberWarn)
                }
                Text(activeTab.url, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(14.dp))

                when (val st = summaryState) {
                    StreamState.Thinking -> {
                        Text("Reading page & generating summary...", style = MaterialTheme.typography.bodyMedium, color = EmeraldNeon)
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = EmeraldNeon, trackColor = ObsidianStroke)
                    }
                    is StreamState.Streaming -> {
                        Text(st.text, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    viewModel.saveMemory(
                                        category = MemoryCategory.KNOWLEDGE,
                                        title = "Web: ${pageTitle.take(40)}",
                                        content = "${activeTab.url}\n\n${st.text.take(3000)}",
                                        source = "BROWSER"
                                    )
                                    showSummarySheet = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon, contentColor = TextOnEmerald)
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save Memory")
                            }
                            Button(
                                onClick = { viewModel.speakText(st.text) },
                                colors = ButtonDefaults.buttonColors(containerColor = ObsidianCardElevated, contentColor = VioletIris)
                            ) {
                                Text("Read Aloud")
                            }
                        }
                    }
                    is StreamState.Error -> {
                        Text(st.message, style = MaterialTheme.typography.bodyMedium, color = CoralAlert)
                    }
                    StreamState.Idle -> {
                        Text("Tap Summarize Page to analyze this website.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showSearchSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSearchSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = ObsidianCard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Live Web Search", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    NovaStatusChip(
                        label = if (ProviderKeys.isSearchApiConfigured) "SearchAPI Ready" else "Add in Secrets",
                        color = if (ProviderKeys.isSearchApiConfigured) EmeraldNeon else AmberWarn
                    )
                }

                if (!ProviderKeys.isSearchApiConfigured) {
                    NovaGlassCard(borderColor = AmberWarn.copy(alpha = 0.45f)) {
                        Text(
                            "Add SEARCH_API_KEY in the Secrets panel in AI Studio to fetch live Google search results directly here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberWarn
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search the web...") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { viewModel.runWebSearch(searchQuery) }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanPulse,
                            unfocusedBorderColor = ObsidianStroke,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("browser_searchapi_input")
                    )
                    Button(
                        onClick = { viewModel.runWebSearch(searchQuery) },
                        enabled = !webSearchBusy && searchQuery.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPulse, contentColor = ObsidianVoid),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("browser_searchapi_submit")
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Run search", modifier = Modifier.size(18.dp))
                    }
                }

                if (webSearchBusy) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = CyanPulse,
                        trackColor = ObsidianStroke
                    )
                }

                webSearchError?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = CoralAlert)
                }

                webSearchResults.forEach { result ->
                    NovaGlassCard(
                        containerColor = ObsidianCardElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showSearchSheet = false
                                navigateInput(result.link)
                            }
                    ) {
                        Text(
                            result.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = EmeraldNeon,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            result.source,
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanPulse,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (result.snippet.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                result.snippet,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
