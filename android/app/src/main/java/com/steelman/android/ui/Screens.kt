package com.steelman.android.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.steelman.android.data.ArgumentSide
import com.steelman.android.data.FeedPage
import com.steelman.android.data.Question
import com.steelman.android.speech.SpeechPlaybackState
import com.steelman.android.ui.theme.SteelmanDanger
import com.steelman.android.ui.theme.categoryColor
import com.steelman.android.ui.theme.sideColor
import java.util.Locale
import kotlin.math.min

@Composable
fun DiscoverScreen(
    state: SteelmanUiState,
    playback: SpeechPlaybackState,
    viewModel: SteelmanViewModel,
    contentPadding: PaddingValues,
) {
    if (state.pages.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(contentPadding).padding(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "Nothing to argue about yet. Add a question, then submit viewpoints from both sides.",
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
            )
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().padding(contentPadding)) {
        Text(
            text = state.currentQuestion?.prompt.orEmpty(),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        key(state.selectedQuestionId) {
            DiscoverPager(state, playback, viewModel)
        }
    }
}

@Composable
private fun DiscoverPager(
    state: SteelmanUiState,
    playback: SpeechPlaybackState,
    viewModel: SteelmanViewModel,
) {
    val visiblePageCount = min(state.pages.size, state.unlockedIndex + 2).coerceAtLeast(1)
    val pagerState = rememberPagerState(
        initialPage = state.currentPageIndex.coerceIn(0, visiblePageCount - 1),
        pageCount = { visiblePageCount },
    )

    LaunchedEffect(state.currentPageIndex) {
        val target = state.currentPageIndex.coerceIn(0, visiblePageCount - 1)
        if (pagerState.currentPage != target) pagerState.animateScrollToPage(target)
        viewModel.activatePage(target)
    }
    LaunchedEffect(pagerState.settledPage) {
        val landed = pagerState.settledPage
        if (landed > state.unlockedIndex) {
            viewModel.showLockedMessage()
            pagerState.animateScrollToPage(state.unlockedIndex)
        } else {
            viewModel.activatePage(landed)
        }
    }

    VerticalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        beyondViewportPageCount = 1,
    ) { index ->
        val page = state.pages[index]
        val locked = index > state.unlockedIndex
        val current = !locked && index == state.currentPageIndex
        Box(modifier = Modifier.fillMaxSize()) {
            when (page) {
                is FeedPage.QuestionPage -> QuestionIntroPage(
                    question = page.question,
                    answerCount = state.answers.count { it.questionId == page.question.id },
                    playback = playback,
                    isCurrent = current,
                    onToggle = viewModel::togglePlayback,
                )

                is FeedPage.ArgumentPage -> ArgumentPage(
                    page = page,
                    playback = playback,
                    isCurrent = current,
                    onToggle = viewModel::togglePlayback,
                    onSkipBack = viewModel::skipBack,
                )
            }
            if (locked) LockedOverlay()
        }
    }
}

@Composable
private fun QuestionIntroPage(
    question: Question,
    answerCount: Int,
    playback: SpeechPlaybackState,
    isCurrent: Boolean,
    onToggle: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        question.category?.let {
            Surface(
                color = categoryColor(it).copy(alpha = .14f),
                contentColor = categoryColor(it),
                shape = RoundedCornerShape(100),
            ) {
                Text(it, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(22.dp))
        }
        Text(
            question.prompt,
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            fontFamily = FontFamily.Serif,
        )
        if (question.detail.isNotBlank()) {
            Spacer(Modifier.height(18.dp))
            Text(
                question.detail,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SidePill(question.sideALabel, ArgumentSide.A, Modifier.weight(1f))
            SidePill(question.sideBLabel, ArgumentSide.B, Modifier.weight(1f))
        }
        Spacer(Modifier.height(28.dp))
        PlayButton(
            isPlaying = isCurrent && playback.isPlaying,
            isLoading = isCurrent && playback.isPreparing,
            onClick = onToggle,
        )
        Spacer(Modifier.height(18.dp))
        val footer = when {
            isCurrent && playback.isPlaying -> "Reading the question"
            answerCount == 0 -> "Tap play to hear it again"
            else -> "$answerCount viewpoints · swipe up after listening"
        }
        Text(footer, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
        if (answerCount > 0) {
            Icon(Icons.Default.KeyboardArrowUp, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ArgumentPage(
    page: FeedPage.ArgumentPage,
    playback: SpeechPlaybackState,
    isCurrent: Boolean,
    onToggle: () -> Unit,
    onSkipBack: () -> Unit,
) {
    val clip = page.clip
    val activePlayback = isCurrent && playback.activePageId == page.id
    val duration = if (activePlayback) playback.durationSeconds else clip.estimatedDurationSeconds
    val progress = if (activePlayback) playback.progressSeconds else 0.0
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 26.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                color = sideColor(clip.side),
                contentColor = Color.White,
                shape = RoundedCornerShape(100),
            ) {
                Text(
                    clip.sideLabel,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (clip.containsProfanity) {
                Surface(color = SteelmanDanger, contentColor = Color.White, shape = RoundedCornerShape(100)) {
                    Text("Profanity", modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), fontWeight = FontWeight.Bold)
                }
            }
        }
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 22.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                clip.answerText,
                modifier = Modifier.verticalScroll(rememberScrollState()),
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif, lineHeight = 31.sp),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onSkipBack, enabled = isCurrent) {
                Icon(Icons.Default.Replay10, contentDescription = "Skip back 15 seconds", modifier = Modifier.size(34.dp))
            }
            PlayButton(
                isPlaying = activePlayback && playback.isPlaying,
                isLoading = activePlayback && playback.isPreparing,
                onClick = onToggle,
                enabled = isCurrent,
            )
            Spacer(Modifier.size(48.dp))
        }
        Spacer(Modifier.height(18.dp))
        LinearProgressIndicator(
            progress = { (progress / duration.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
            color = sideColor(clip.side),
        )
        Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
            Text(formatTime(progress), style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.weight(1f))
            Text(formatTime(duration), style = MaterialTheme.typography.labelSmall)
        }
        playback.errorMessage?.takeIf { activePlayback }?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun PlayButton(
    isPlaying: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    Surface(
        modifier = Modifier.size(72.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        IconButton(onClick = onClick, enabled = enabled) {
            when {
                isLoading -> CircularProgressIndicator(modifier = Modifier.size(28.dp), color = MaterialTheme.colorScheme.onPrimary)
                isPlaying -> Icon(Icons.Default.Pause, contentDescription = "Pause", modifier = Modifier.size(38.dp))
                else -> Icon(Icons.Default.PlayArrow, contentDescription = "Play", modifier = Modifier.size(42.dp))
            }
        }
    }
}

@Composable
private fun LockedOverlay() {
    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface.copy(alpha = .92f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(12.dp))
            Text("Finish listening to this one first", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun SidePill(label: String, side: ArgumentSide, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = sideColor(side).copy(alpha = .14f),
        contentColor = sideColor(side),
        shape = RoundedCornerShape(14.dp),
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun BrowseScreen(
    state: SteelmanUiState,
    contentPadding: PaddingValues,
    onSelect: (String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf<String?>(null) }
    val categories = state.questions.mapNotNull { it.category?.trim()?.ifBlank { null } }
        .distinctBy { it.lowercase() }
        .sortedBy { it.lowercase() }
    val results = state.questions.filter { question ->
        (query.isBlank() || query.lowercase() in question.searchText) &&
            (selectedCategory == null || question.category.equals(selectedCategory, ignoreCase = true))
    }

    Column(modifier = Modifier.fillMaxSize().padding(contentPadding)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            label = { Text("Search questions") },
            singleLine = true,
        )
        if (categories.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(selected = selectedCategory == null, onClick = { selectedCategory = null }, label = { Text("All") })
                }
                items(categories) { category ->
                    FilterChip(
                        selected = selectedCategory.equals(category, ignoreCase = true),
                        onClick = { selectedCategory = category },
                        label = { Text(category) },
                    )
                }
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(results, key = { it.id }) { question ->
                val answerCount = state.answers.count { it.questionId == question.id }
                Card(
                    onClick = { onSelect(question.id) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (question.id == state.selectedQuestionId) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else MaterialTheme.colorScheme.surfaceVariant,
                    ),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            question.category?.let {
                                Text(it, color = categoryColor(it), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                            }
                            Spacer(Modifier.weight(1f))
                            if (question.id == state.selectedQuestionId) {
                                Text("NOW PLAYING", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(question.prompt, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        if (question.detail.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(question.detail, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SidePill(question.sideALabel, ArgumentSide.A, Modifier.weight(1f))
                            SidePill(question.sideBLabel, ArgumentSide.B, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("$answerCount ${if (answerCount == 1) "viewpoint" else "viewpoints"}", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            if (results.isEmpty()) {
                item {
                    Text(
                        "No questions match that search.",
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
fun NewQuestionScreen(
    state: SteelmanUiState,
    contentPadding: PaddingValues,
    onSave: (String, String, String, String, String) -> Unit,
) {
    var prompt by rememberSaveable { mutableStateOf("") }
    var sideA by rememberSaveable { mutableStateOf("") }
    var sideB by rememberSaveable { mutableStateOf("") }
    var detail by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("") }
    val categories = state.questions.mapNotNull { it.category }.distinctBy { it.lowercase() }

    Column(
        modifier = Modifier.fillMaxSize().padding(contentPadding).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        OutlinedTextField(prompt, { prompt = it }, Modifier.fillMaxWidth(), label = { Text("What are we steelmanning?") }, minLines = 3)
        OutlinedTextField(detail, { detail = it }, Modifier.fillMaxWidth(), label = { Text("Optional context") }, minLines = 2)
        OutlinedTextField(sideA, { sideA = it }, Modifier.fillMaxWidth(), label = { Text("Side A label") })
        OutlinedTextField(sideB, { sideB = it }, Modifier.fillMaxWidth(), label = { Text("Side B label") })
        OutlinedTextField(category, { category = it }, Modifier.fillMaxWidth(), label = { Text("Category (optional)") })
        if (categories.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { existing ->
                    FilterChip(
                        selected = category.equals(existing, ignoreCase = true),
                        onClick = { category = existing },
                        label = { Text(existing) },
                    )
                }
            }
        }
        Button(
            onClick = { onSave(prompt, sideA, sideB, detail, category) },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            enabled = prompt.isNotBlank() && sideA.isNotBlank() && sideB.isNotBlank(),
        ) {
            Text("Add question")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnswerScreen(
    state: SteelmanUiState,
    viewModel: SteelmanViewModel,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    var selectedQuestionId by rememberSaveable { mutableStateOf(state.selectedQuestionId ?: state.questions.firstOrNull()?.id) }
    var selectedSide by rememberSaveable { mutableStateOf(ArgumentSide.A) }
    var answerText by rememberSaveable { mutableStateOf("") }
    var questionMenuOpen by remember { mutableStateOf(false) }
    var showTokenDialog by remember { mutableStateOf(false) }
    var tokenInput by rememberSaveable { mutableStateOf("") }
    var dictationStatus by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedQuestion = state.questions.firstOrNull { it.id == selectedQuestionId }

    LaunchedEffect(state.questions) {
        if (selectedQuestion == null) selectedQuestionId = state.questions.firstOrNull()?.id
    }

    val speechIntent = remember {
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your strongest honest case")
        }
    }
    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                answerText = listOf(answerText.trim(), spoken.trim()).filter { it.isNotBlank() }.joinToString(" ")
                dictationStatus = "Dictation added."
            }
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && speechIntent.resolveActivity(context.packageManager) != null) {
            speechLauncher.launch(speechIntent)
        } else {
            dictationStatus = if (granted) "No speech recognizer is installed." else "Microphone permission is required for dictation."
        }
    }
    val startDictation = {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            if (speechIntent.resolveActivity(context.packageManager) != null) speechLauncher.launch(speechIntent)
            else dictationStatus = "No speech recognizer is installed."
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(contentPadding).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (selectedQuestion == null) {
            Text("Add a question before submitting an answer.")
            return@Column
        }
        ExposedDropdownMenuBox(expanded = questionMenuOpen, onExpandedChange = { questionMenuOpen = it }) {
            OutlinedTextField(
                value = selectedQuestion.prompt,
                onValueChange = {},
                readOnly = true,
                label = { Text("Question") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(questionMenuOpen) },
                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true).fillMaxWidth(),
                maxLines = 2,
            )
            ExposedDropdownMenu(expanded = questionMenuOpen, onDismissRequest = { questionMenuOpen = false }) {
                state.questions.forEach { question ->
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(question.prompt, maxLines = 2) },
                        onClick = {
                            selectedQuestionId = question.id
                            questionMenuOpen = false
                        },
                    )
                }
            }
        }
        Text("Your claimed side", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(
                selected = selectedSide == ArgumentSide.A,
                onClick = { selectedSide = ArgumentSide.A },
                label = { Text(selectedQuestion.sideALabel, maxLines = 2) },
                modifier = Modifier.weight(1f),
            )
            FilterChip(
                selected = selectedSide == ArgumentSide.B,
                onClick = { selectedSide = ArgumentSide.B },
                label = { Text(selectedQuestion.sideBLabel, maxLines = 2) },
                modifier = Modifier.weight(1f),
            )
        }
        OutlinedTextField(
            value = answerText,
            onValueChange = { answerText = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Your strongest honest case") },
            minLines = 8,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        OutlinedButton(onClick = startDictation, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Mic, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text(if (answerText.isBlank()) "Dictate answer (on device)" else "Dictate more")
        }
        dictationStatus?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
        Text(
            "The app classifies lean and profanity, then adds the answer to the alternating feed.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
        Button(
            onClick = {
                viewModel.submitAnswer(selectedQuestion.id, selectedSide, answerText)
                answerText = ""
            },
            enabled = answerText.isNotBlank() && !state.isSubmitting,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            if (state.isSubmitting) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                Spacer(Modifier.size(10.dp))
                Text("Analyzing…")
            } else {
                Text("Submit & analyze")
            }
        }
        HorizontalDivider()
        OutlinedButton(onClick = { showTokenDialog = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Security, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text(if (state.hasOpenRouterToken) "OpenRouter token set" else "Add OpenRouter token")
        }
        Text(
            "Without a token, lean and profanity use a simple on-device heuristic. The token is encrypted with Android Keystore.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (showTokenDialog) {
        AlertDialog(
            onDismissRequest = { showTokenDialog = false },
            title = { Text("OpenRouter token") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
                        label = { Text("sk-or-…") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                    if (state.hasOpenRouterToken) {
                        TextButton(onClick = {
                            viewModel.saveOpenRouterToken(null)
                            tokenInput = ""
                            showTokenDialog = false
                        }) { Text("Clear saved token", color = MaterialTheme.colorScheme.error) }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.saveOpenRouterToken(tokenInput)
                        tokenInput = ""
                        showTokenDialog = false
                    },
                    enabled = tokenInput.isNotBlank(),
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showTokenDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun RulesScreen(contentPadding: PaddingValues) {
    val rules = listOf(
        "Both sides have a defensible core" to "If smart, honest people land on different sides, there is something real to reconstruct.",
        "You can't guess how it ends" to "The strongest version should be capable of surprising you or changing your confidence.",
        "Eye-rolling is a green light" to "The views you dismiss fastest are often the ones whose best version you have never heard.",
        "Defend the obvious" to "Knowing a consensus is right is different from knowing why. Build the case instead of borrowing it.",
        "False beliefs can teach reasoning" to "Steelman how a reasonable person reached the error, not the false factual claim itself.",
        "Stop when the best version is the harm" to "If the reconstructed argument is a weapon rather than an idea, do not build it.",
        "Earn your opinion" to "State your position only after the other side would recognize your account as fair and strong.",
        "Meet the strongest rebuttal" to "A steelman that avoids the objection most likely to break it does not count.",
    )
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                "Build the strongest honest version of an argument before you judge it.",
                style = MaterialTheme.typography.titleLarge,
                fontFamily = FontFamily.Serif,
            )
        }
        items(rules.withIndex().toList()) { indexed ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                        Text("${indexed.index + 1}", modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp), fontWeight = FontWeight.Bold)
                    }
                    Column {
                        Text(indexed.value.first, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(indexed.value.second, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private fun formatTime(seconds: Double): String {
    if (!seconds.isFinite() || seconds < 0) return "0:00"
    val total = seconds.toInt()
    return "%d:%02d".format(total / 60, total % 60)
}
