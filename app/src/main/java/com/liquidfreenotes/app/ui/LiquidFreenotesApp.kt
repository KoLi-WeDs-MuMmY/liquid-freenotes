package com.liquidfreenotes.app.ui

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.liquidfreenotes.app.data.NoteRepository
import com.liquidfreenotes.app.model.*
import com.liquidfreenotes.app.ui.components.LiquidGlassSurface
import com.liquidfreenotes.app.ui.components.rememberFeedbackController
import com.liquidfreenotes.app.ui.screens.HomeDashboardScreen
import com.liquidfreenotes.app.ui.screens.LibraryScreen
import com.liquidfreenotes.app.ui.screens.NoteEditorScreen
import com.liquidfreenotes.app.ui.screens.StatsScreen
import com.liquidfreenotes.app.ui.screens.SyncScreen
import com.liquidfreenotes.app.ui.theme.LiquidFreenotesTheme
import com.liquidfreenotes.app.ui.theme.LocalLiquidColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LiquidFreenotesApp(
    onThemeChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember(context) { NoteRepository(context) }

    var snapshot by remember { mutableStateOf(NoteRepository.seedLibrary()) }
    var loaded by remember { mutableStateOf(false) }
    var activeSection by remember { mutableStateOf(NavSection.LIBRARY) }
    var openNoteId by remember { mutableStateOf<String?>(null) }
    var showAskAiDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        snapshot = repo.load()
        loaded = true
    }

    // Debounced auto-save: minimizes disk I/O wakes for ultra-low battery consumption
    LaunchedEffect(snapshot, loaded) {
        if (!loaded) return@LaunchedEffect
        delay(650L)
        repo.save(snapshot)
    }

    LaunchedEffect(snapshot.settings.isAmoledDark) {
        onThemeChanged(snapshot.settings.isAmoledDark)
    }

    LiquidFreenotesTheme(isAmoledDark = snapshot.settings.isAmoledDark) {
        val c = LocalLiquidColors.current
        val feedback = rememberFeedbackController(
            soundEnabled = snapshot.settings.soundEffectsEnabled,
            hapticsEnabled = snapshot.settings.hapticsEnabled
        )

        val openNote = remember(snapshot.notes, openNoteId) {
            snapshot.notes.find { it.id == openNoteId }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(c.background)
                .windowInsetsPadding(WindowInsets.systemBars)
        ) {
            val isWide = maxWidth >= 840.dp
            val isMedium = maxWidth in 600.dp..839.dp

            // Smooth spring open/close liquid transition between Workspace and Note Editor
            AnimatedContent(
                targetState = openNote,
                transitionSpec = {
                    if (targetState != null) {
                        (scaleIn(initialScale = 0.93f, animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)) +
                            fadeIn(animationSpec = tween(220))) togetherWith
                            (scaleOut(targetScale = 1.03f, animationSpec = tween(180)) + fadeOut(tween(150)))
                    } else {
                        (scaleIn(initialScale = 1.03f, animationSpec = tween(200)) + fadeIn(tween(180))) togetherWith
                            (scaleOut(targetScale = 0.93f, animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) +
                                fadeOut(tween(160)))
                    }
                },
                label = "editorTransition"
            ) { currentNote ->
                if (currentNote != null) {
                    NoteEditorScreen(
                        note = currentNote,
                        onUpdateNote = { updated ->
                            snapshot = snapshot.copy(
                                notes = snapshot.notes.map { if (it.id == updated.id) updated else it }
                            )
                        },
                        onClose = { openNoteId = null },
                        onDeleteNote = { id ->
                            snapshot = snapshot.copy(
                                notes = snapshot.notes.map { if (it.id == id) it.copy(trashed = true) else it }
                            )
                            openNoteId = null
                        },
                        onOpenAskAi = { showAskAiDialog = true },
                        onAddFocusMinutes = { add ->
                            snapshot = snapshot.copy(
                                settings = snapshot.settings.copy(focusMinutesTotal = snapshot.settings.focusMinutesTotal + add)
                            )
                        },
                        onFeedbackTap = { feedback.tap() }
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            // Slim vertical navigation rail on tablets / 16:9 landscape
                            if (isWide || isMedium) {
                                SlimNavRail(
                                    active = activeSection,
                                    onSelect = {
                                        feedback.tap()
                                        activeSection = it
                                    }
                                )
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                AnimatedContent(
                                    targetState = activeSection,
                                    transitionSpec = {
                                        fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                                    },
                                    label = "sectionTransition"
                                ) { sec ->
                                    when (sec) {
                                        NavSection.HOME -> HomeDashboardScreen(
                                            notes = snapshot.notes,
                                            folders = snapshot.folders,
                                            settings = snapshot.settings,
                                            isWide = isWide,
                                            onOpenNote = { openNoteId = it.id },
                                            onCreateQuickNote = {
                                                val newDoc = NoteDoc(
                                                    title = "Quick Note",
                                                    folderId = snapshot.selectedFolderId,
                                                    type = NoteType.NOTE,
                                                    pages = listOf(NotePage(template = PaperTemplate.LINED)),
                                                    previewHint = "Single sheet"
                                                )
                                                snapshot = snapshot.copy(notes = listOf(newDoc) + snapshot.notes)
                                                openNoteId = newDoc.id
                                            },
                                            onGoToLibrary = { activeSection = NavSection.LIBRARY }
                                        )

                                        NavSection.LIBRARY -> LibraryScreen(
                                            folders = snapshot.folders,
                                            notes = snapshot.notes,
                                            selectedFolderId = snapshot.selectedFolderId,
                                            settings = snapshot.settings,
                                            isWide = isWide,
                                            isMedium = isMedium,
                                            onSelectFolder = { id ->
                                                snapshot = snapshot.copy(selectedFolderId = id)
                                            },
                                            onToggleAmoled = { dark ->
                                                snapshot = snapshot.copy(settings = snapshot.settings.copy(isAmoledDark = dark))
                                            },
                                            onToggleGridView = {
                                                snapshot = snapshot.copy(settings = snapshot.settings.copy(isGridView = !snapshot.settings.isGridView))
                                            },
                                            onCreateNote = { type, tmpl ->
                                                val newDoc = NoteDoc(
                                                    title = when (type) {
                                                        NoteType.VOICE -> "New Voice Note"
                                                        NoteType.PDF -> "PDF Annotation"
                                                        else -> "Untitled ${tmpl.label}"
                                                    },
                                                    folderId = snapshot.selectedFolderId,
                                                    type = type,
                                                    doodleKind = snapshot.notes.size % 4,
                                                    pages = listOf(NotePage(template = tmpl)),
                                                    previewHint = tmpl.label
                                                )
                                                snapshot = snapshot.copy(notes = listOf(newDoc) + snapshot.notes)
                                                openNoteId = newDoc.id
                                            },
                                            onCreateFolder = { name ->
                                                val accents = listOf(0xFF3E7A5DL, 0xFF254B73L, 0xFFB07A3BL, 0xFF7C4D8CL)
                                                val folder = Folder(
                                                    name = name,
                                                    parentId = snapshot.selectedFolderId,
                                                    accentArgb = accents[snapshot.folders.size % accents.size],
                                                    peekTitle = name,
                                                    peekTag = "NEW"
                                                )
                                                snapshot = snapshot.copy(folders = snapshot.folders + folder)
                                            },
                                            onOpenNote = { openNoteId = it.id },
                                            onRestoreNote = { id ->
                                                snapshot = snapshot.copy(
                                                    notes = snapshot.notes.map { if (it.id == id) it.copy(trashed = false) else it }
                                                )
                                            },
                                            onOpenAskAi = { showAskAiDialog = true },
                                            onFeedbackTap = { feedback.tap() }
                                        )

                                        NavSection.SYNC -> SyncScreen(
                                            settings = snapshot.settings,
                                            onExportBackup = {
                                                feedback.confirm()
                                                scope.launch {
                                                    runCatching {
                                                        val file = repo.exportBackupJson(snapshot)
                                                        val uri = FileProvider.getUriForFile(
                                                            context,
                                                            "${context.packageName}.fileprovider",
                                                            file
                                                        )
                                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                                            type = "application/json"
                                                            putExtra(Intent.EXTRA_STREAM, uri)
                                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                        }
                                                        context.startActivity(Intent.createChooser(intent, "Export LiquidNotes Backup"))
                                                        snapshot = snapshot.copy(
                                                            settings = snapshot.settings.copy(lastSyncedLabel = "Exported ${file.name}")
                                                        )
                                                    }
                                                }
                                            },
                                            onToggleUltraLowBattery = {
                                                feedback.toggle()
                                                snapshot = snapshot.copy(settings = snapshot.settings.copy(ultraLowBatteryMode = it))
                                            },
                                            onToggleSounds = {
                                                feedback.toggle()
                                                snapshot = snapshot.copy(settings = snapshot.settings.copy(soundEffectsEnabled = it))
                                            },
                                            onToggleHaptics = {
                                                feedback.toggle()
                                                snapshot = snapshot.copy(settings = snapshot.settings.copy(hapticsEnabled = it))
                                            },
                                            onToggleAmoled = {
                                                feedback.toggle()
                                                snapshot = snapshot.copy(settings = snapshot.settings.copy(isAmoledDark = it))
                                            }
                                        )

                                        NavSection.STATS -> StatsScreen(
                                            notes = snapshot.notes,
                                            settings = snapshot.settings
                                        )
                                    }
                                }
                            }
                        }

                        // Floating Liquid Glass bottom pill dock on 9:16 portrait phones
                        if (!isWide && !isMedium) {
                            LiquidGlassSurface(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 20.dp, vertical = 14.dp)
                                    .fillMaxWidth(),
                                cornerRadius = 28.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    NavItem(NavSection.HOME, "Home", Icons.Outlined.Home, Icons.Rounded.Home, activeSection == NavSection.HOME) {
                                        feedback.tap(); activeSection = NavSection.HOME
                                    }
                                    NavItem(NavSection.LIBRARY, "Library", Icons.Outlined.MenuBook, Icons.Rounded.MenuBook, activeSection == NavSection.LIBRARY) {
                                        feedback.tap(); activeSection = NavSection.LIBRARY
                                    }
                                    NavItem(NavSection.SYNC, "Sync", Icons.Outlined.Sync, Icons.Rounded.Sync, activeSection == NavSection.SYNC) {
                                        feedback.tap(); activeSection = NavSection.SYNC
                                    }
                                    NavItem(NavSection.STATS, "Stats", Icons.Outlined.BarChart, Icons.Rounded.BarChart, activeSection == NavSection.STATS) {
                                        feedback.tap(); activeSection = NavSection.STATS
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showAskAiDialog) {
            var aiPrompt by remember { mutableStateOf("") }
            var aiReply by remember { mutableStateOf("Choose a quick study action or ask a question about your notes. (Runs offline with local study templates — connect OpenRouter/Gemini API key anytime to enable live LLM answers.)") }
            AlertDialog(
                onDismissRequest = { showAskAiDialog = false },
                containerColor = c.glassElevated,
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = c.accent)
                        Text("Ask AI Study Companion", color = c.textPrimary)
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AssistChip(onClick = {
                                aiReply = "Summary checklist: Focus on headings, definitions, and cover key terms with the Recall Tape tool to test yourself before exams."
                            }, label = { Text("Summarize") })
                            AssistChip(onClick = {
                                aiReply = "Active Recall Tip: Draw Recall Tape over formulas & dates, hide them, recite aloud, then tap each bar to verify."
                            }, label = { Text("Quiz Me") })
                        }
                        OutlinedTextField(
                            value = aiPrompt,
                            onValueChange = { aiPrompt = it },
                            placeholder = { Text("Ask about your note...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Surface(
                            color = c.chipBackground,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, c.glassBorder)
                        ) {
                            Text(aiReply, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (aiPrompt.isNotBlank()) {
                            aiReply = "Study outline for \"$aiPrompt\":\n1. Define core concept\n2. Draw quick diagram on Grid page\n3. Add 2 Recall Tape blanks for review."
                        }
                    }) { Text("Generate", color = c.accent) }
                },
                dismissButton = {
                    TextButton(onClick = { showAskAiDialog = false }) { Text("Close", color = c.textMuted) }
                }
            )
        }
    }
}

@Composable
private fun SlimNavRail(
    active: NavSection,
    onSelect: (NavSection) -> Unit
) {
    val c = LocalLiquidColors.current
    Column(
        modifier = Modifier
            .width(68.dp)
            .fillMaxHeight()
            .background(c.railBackground)
            .border(BorderStroke(0.8.dp, c.glassBorder))
            .padding(vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        NavItem(NavSection.HOME, "Home", Icons.Outlined.Home, Icons.Rounded.Home, active == NavSection.HOME) { onSelect(NavSection.HOME) }
        NavItem(NavSection.LIBRARY, "Library", Icons.Outlined.MenuBook, Icons.Rounded.MenuBook, active == NavSection.LIBRARY) { onSelect(NavSection.LIBRARY) }
        NavItem(NavSection.SYNC, "Sync", Icons.Outlined.Sync, Icons.Rounded.Sync, active == NavSection.SYNC) { onSelect(NavSection.SYNC) }
        NavItem(NavSection.STATS, "Stats", Icons.Outlined.BarChart, Icons.Rounded.BarChart, active == NavSection.STATS) { onSelect(NavSection.STATS) }
    }
}

@Composable
private fun NavItem(
    section: NavSection,
    label: String,
    icon: ImageVector,
    selectedIcon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val c = LocalLiquidColors.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) c.accentContainer else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else icon,
            contentDescription = label,
            tint = if (selected) c.accent else c.textMuted,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) c.accent else c.textMuted
        )
    }
}
