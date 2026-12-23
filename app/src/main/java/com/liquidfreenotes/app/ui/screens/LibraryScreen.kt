package com.liquidfreenotes.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidfreenotes.app.model.*
import com.liquidfreenotes.app.ui.components.LiquidGlassFolderCard
import com.liquidfreenotes.app.ui.components.LiquidGlassSurface
import com.liquidfreenotes.app.ui.components.LiquidNoteFileCard
import com.liquidfreenotes.app.ui.components.LiquidPillChip
import com.liquidfreenotes.app.ui.theme.LocalLiquidColors

@Composable
fun LibraryScreen(
    folders: List<Folder>,
    notes: List<NoteDoc>,
    selectedFolderId: String?,
    settings: AppSettings,
    isWide: Boolean,
    isMedium: Boolean,
    onSelectFolder: (String?) -> Unit,
    onToggleAmoled: (Boolean) -> Unit,
    onToggleGridView: () -> Unit,
    onCreateNote: (NoteType, PaperTemplate) -> Unit,
    onCreateFolder: (String) -> Unit,
    onOpenNote: (NoteDoc) -> Unit,
    onRestoreNote: (String) -> Unit,
    onOpenAskAi: () -> Unit,
    onFeedbackTap: () -> Unit
) {
    val c = LocalLiquidColors.current
    var sidebarOpen by remember { mutableStateOf(true) }
    var sidebarMode by remember { mutableStateOf(0) } // 0=Folders, 1=Tags
    var showUnfiled by remember { mutableStateOf(false) }
    var showTrash by remember { mutableStateOf(false) }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var typeFilter by remember { mutableStateOf<NoteType?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showTemplateDialog by remember { mutableStateOf(false) }

    val allTags = remember(notes) {
        notes.filterNot { it.trashed }.flatMap { it.tags }.distinct().sorted()
    }
    val currentFolder = remember(folders, selectedFolderId) {
        folders.find { it.id == selectedFolderId }
    }
    val childFolders = remember(folders, selectedFolderId, showTrash, showUnfiled) {
        if (showTrash || showUnfiled) emptyList()
        else folders.filter { it.parentId == selectedFolderId }
    }
    val filteredNotes = remember(notes, selectedFolderId, showTrash, showUnfiled, typeFilter, selectedTag, searchQuery, folders) {
        NoteMath.filterNotes(notes, selectedFolderId, showTrash, showUnfiled, typeFilter, selectedTag, searchQuery, folders)
    }

    Row(modifier = Modifier.fillMaxSize()) {
        // Collapsible Library Sidebar on tablets / 16:9 wide screens
        if (isWide) {
            AnimatedVisibility(
                visible = sidebarOpen,
                enter = expandHorizontally() + fadeIn(),
                exit = shrinkHorizontally() + fadeOut()
            ) {
                LibrarySidebar(
                    folders = folders,
                    notes = notes,
                    allTags = allTags,
                    selectedFolderId = selectedFolderId,
                    selectedTag = selectedTag,
                    showUnfiled = showUnfiled,
                    showTrash = showTrash,
                    sidebarMode = sidebarMode,
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    onModeChange = { sidebarMode = it },
                    onNewFolder = { showNewFolderDialog = true },
                    onSelectUnfiled = {
                        onFeedbackTap()
                        showUnfiled = true; showTrash = false; selectedTag = null; onSelectFolder(null)
                    },
                    onSelectTrash = {
                        onFeedbackTap()
                        showTrash = true; showUnfiled = false; selectedTag = null; onSelectFolder(null)
                    },
                    onSelectFolder = { id ->
                        onFeedbackTap()
                        showUnfiled = false; showTrash = false; selectedTag = null; onSelectFolder(id)
                    },
                    onSelectTag = { tag ->
                        onFeedbackTap()
                        showUnfiled = false; showTrash = false; selectedTag = if (selectedTag == tag) null else tag
                    },
                    modifier = Modifier.width(248.dp)
                )
            }
        }

        // Main Workspace Canvas
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(c.background)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isWide) 24.dp else 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isWide) {
                    IconButton(onClick = { onFeedbackTap(); sidebarOpen = !sidebarOpen }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Outlined.MenuOpen, contentDescription = "Toggle Sidebar", tint = c.textSecondary)
                    }
                }
                Text(
                    text = when {
                        showTrash -> "Trash"
                        showUnfiled -> "Unfiled"
                        selectedTag != null -> "#$selectedTag"
                        else -> currentFolder?.name ?: "All Notes"
                    },
                    style = if (isWide) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                // AMOLED / Light pill toggle (exact match to reference images!)
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(c.chipBackground)
                        .border(1.dp, c.glassBorder, CircleShape)
                        .padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ThemeSegment(
                        label = "AMOLED",
                        selected = settings.isAmoledDark,
                        onClick = { onFeedbackTap(); onToggleAmoled(true) }
                    )
                    ThemeSegment(
                        label = "Light",
                        selected = !settings.isAmoledDark,
                        onClick = { onFeedbackTap(); onToggleAmoled(false) }
                    )
                }

                // + New Note primary pill
                LiquidPillChip(
                    label = if (isWide) "New Note" else "New",
                    icon = Icons.Rounded.Add,
                    accentFilled = true,
                    onClick = { onFeedbackTap(); showTemplateDialog = true }
                )
            }

            // Compact search bar on phones / medium screens
            if (!isWide) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 10.dp)
                        .clip(CircleShape)
                        .background(c.chipBackground)
                        .border(1.dp, c.glassBorder, CircleShape)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = c.textMuted, modifier = Modifier.size(18.dp))
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            cursorBrush = SolidColor(c.accent),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.textPrimary),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                if (searchQuery.isEmpty()) {
                                    Text("Search notes, tags & PDFs...", style = MaterialTheme.typography.bodyMedium, color = c.textMuted)
                                }
                                inner()
                            }
                        )
                    }
                }
            }

            // Scrollable Workspace body
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = if (isWide) 24.dp else 16.dp,
                    end = if (isWide) 24.dp else 16.dp,
                    bottom = if (isWide || isMedium) 32.dp else 104.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Quick Actions row (matches reference images 1 & 2)
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiquidPillChip("Quick Note", Icons.Outlined.EditNote, onClick = { onFeedbackTap(); onCreateNote(NoteType.NOTE, PaperTemplate.LINED) })
                        LiquidPillChip("Voice Note", Icons.Outlined.Mic, onClick = { onFeedbackTap(); onCreateNote(NoteType.VOICE, PaperTemplate.BLANK) })
                        LiquidPillChip("Cornell", Icons.Outlined.ViewColumn, onClick = { onFeedbackTap(); onCreateNote(NoteType.NOTE, PaperTemplate.CORNELL) })
                        LiquidPillChip("Ask AI", Icons.Outlined.AutoAwesome, onClick = { onFeedbackTap(); onOpenAskAi() })
                    }
                }

                // Type filter chips row
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiquidPillChip("All", selected = typeFilter == null, onClick = { onFeedbackTap(); typeFilter = null })
                        LiquidPillChip("Notes", selected = typeFilter == NoteType.NOTE, onClick = { onFeedbackTap(); typeFilter = NoteType.NOTE })
                        LiquidPillChip("PDFs", selected = typeFilter == NoteType.PDF, onClick = { onFeedbackTap(); typeFilter = NoteType.PDF })
                        LiquidPillChip("Voice", selected = typeFilter == NoteType.VOICE, onClick = { onFeedbackTap(); typeFilter = NoteType.VOICE })
                    }
                }

                // 3D Liquid Glass Folders Section
                if (childFolders.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Folders", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                            TextButton(onClick = { onFeedbackTap(); showNewFolderDialog = true }) {
                                Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp), tint = c.accent)
                                Spacer(Modifier.width(4.dp))
                                Text("Add", color = c.accent, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    val folderCols = if (isWide) 4 else if (isMedium) 3 else 2
                    items(childFolders.chunked(folderCols)) { rowFolders ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            rowFolders.forEach { folder ->
                                val count = notes.count { !it.trashed && it.folderId == folder.id }
                                LiquidGlassFolderCard(
                                    folder = folder,
                                    fileCount = count,
                                    onClick = {
                                        onFeedbackTap()
                                        showUnfiled = false; showTrash = false; onSelectFolder(folder.id)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(folderCols - rowFolders.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                } else if (!isWide && !showTrash && !showUnfiled && selectedFolderId != null) {
                    item {
                        TextButton(onClick = { onFeedbackTap(); onSelectFolder(null) }) {
                            Icon(Icons.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp), tint = c.accent)
                            Spacer(Modifier.width(6.dp))
                            Text("All Folders", color = c.accent)
                        }
                    }
                }

                // Files Section Header + Grid/List toggle
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (showTrash) "Deleted Files" else "Files",
                            style = MaterialTheme.typography.titleMedium,
                            color = c.textPrimary
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(c.chipBackground)
                                .padding(2.dp)
                        ) {
                            IconButton(
                                onClick = { if (!settings.isGridView) { onFeedbackTap(); onToggleGridView() } },
                                modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp))
                                    .background(if (settings.isGridView) c.glassElevated else Color.Transparent)
                            ) {
                                Icon(Icons.Rounded.GridView, contentDescription = "Grid", tint = if (settings.isGridView) c.accent else c.textMuted, modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { if (settings.isGridView) { onFeedbackTap(); onToggleGridView() } },
                                modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp))
                                    .background(if (!settings.isGridView) c.glassElevated else Color.Transparent)
                            ) {
                                Icon(Icons.Rounded.ViewAgenda, contentDescription = "List", tint = if (!settings.isGridView) c.accent else c.textMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                if (filteredNotes.isEmpty()) {
                    item {
                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            cornerRadius = 22.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.Description, contentDescription = null, tint = c.textMuted, modifier = Modifier.size(34.dp))
                                Text("No notes here yet", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                Text("Tap + New Note to start writing with low-latency native ink.", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                            }
                        }
                    }
                } else if (settings.isGridView) {
                    val cols = if (isWide) 4 else if (isMedium) 3 else 2
                    items(filteredNotes.chunked(cols), key = { it.first().id }) { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            rowItems.forEach { note ->
                                LiquidNoteFileCard(
                                    note = note,
                                    onClick = {
                                        onFeedbackTap()
                                        if (note.trashed) onRestoreNote(note.id) else onOpenNote(note)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(cols - rowItems.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(filteredNotes, key = { it.id }) { note ->
                        LiquidGlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onFeedbackTap()
                                    if (note.trashed) onRestoreNote(note.id) else onOpenNote(note)
                                },
                            cornerRadius = 18.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(c.accentContainer)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(note.type.badge, style = MaterialTheme.typography.labelSmall, color = c.accent)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(note.title, style = MaterialTheme.typography.titleMedium, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${note.pages.size} page(s) • ${note.previewHint}", style = MaterialTheme.typography.labelMedium, color = c.textMuted)
                                }
                                if (note.trashed) {
                                    Text("Restore", style = MaterialTheme.typography.labelMedium, color = c.accent)
                                } else {
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = c.textMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            containerColor = c.glassElevated,
            title = { Text("New Folder", color = c.textPrimary) },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    placeholder = { Text("e.g. Physics, Design, Ideas") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (folderName.isNotBlank()) onCreateFolder(folderName.trim())
                        showNewFolderDialog = false
                    }
                ) { Text("Create", color = c.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel", color = c.textSecondary) }
            }
        )
    }

    if (showTemplateDialog) {
        AlertDialog(
            onDismissRequest = { showTemplateDialog = false },
            containerColor = c.glassElevated,
            title = { Text("Choose Paper Template", color = c.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaperTemplate.entries.forEach { tmpl ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    showTemplateDialog = false
                                    onCreateNote(NoteType.NOTE, tmpl)
                                },
                            color = c.chipBackground,
                            border = BorderStroke(1.dp, c.glassBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(tmpl.label, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showTemplateDialog = false }) { Text("Close", color = c.textSecondary) }
            }
        )
    }
}

@Composable
private fun ThemeSegment(label: String, selected: Boolean, onClick: () -> Unit) {
    val c = LocalLiquidColors.current
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) c.accent else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) c.onAccent else c.textSecondary
        )
    }
}

@Composable
private fun LibrarySidebar(
    folders: List<Folder>,
    notes: List<NoteDoc>,
    allTags: List<String>,
    selectedFolderId: String?,
    selectedTag: String?,
    showUnfiled: Boolean,
    showTrash: Boolean,
    sidebarMode: Int,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onModeChange: (Int) -> Unit,
    onNewFolder: () -> Unit,
    onSelectUnfiled: () -> Unit,
    onSelectTrash: () -> Unit,
    onSelectFolder: (String?) -> Unit,
    onSelectTag: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalLiquidColors.current
    val unfiledCount = notes.count { !it.trashed && it.folderId == null }
    val trashCount = notes.count { it.trashed }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(c.sidebarBackground)
            .border(BorderStroke(0.8.dp, c.glassBorder))
            .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Library", style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
            IconButton(
                onClick = onNewFolder,
                modifier = Modifier.size(28.dp).clip(CircleShape).background(c.chipBackground)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Folder", tint = c.textPrimary, modifier = Modifier.size(16.dp))
            }
        }

        // Search pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(c.chipBackground)
                .border(1.dp, c.glassBorder, CircleShape)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = c.textMuted, modifier = Modifier.size(15.dp))
            BasicTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                singleLine = true,
                cursorBrush = SolidColor(c.accent),
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp, color = c.textPrimary),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (searchQuery.isEmpty()) Text("Search notes & PDFs...", fontSize = 12.sp, color = c.textMuted)
                    inner()
                }
            )
        }

        // Folders | Tags toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(c.chipBackground)
                .padding(3.dp)
        ) {
            listOf("Folders", "Tags").forEachIndexed { idx, label ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (sidebarMode == idx) c.glassElevated else Color.Transparent)
                        .clickable { onModeChange(idx) }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (sidebarMode == idx) c.textPrimary else c.textMuted
                    )
                }
            }
        }

        if (sidebarMode == 0) {
            SidebarRow("Unfiled", unfiledCount, showUnfiled, null, onClick = onSelectUnfiled)
            SidebarRow("Trash", trashCount, showTrash, null, onClick = onSelectTrash)
            HorizontalDivider(color = c.glassBorder)

            LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val roots = folders.filter { it.parentId == null }
                roots.forEach { root ->
                    val rootCount = notes.count { !it.trashed && (it.folderId == root.id || folders.any { ch -> ch.parentId == root.id && ch.id == it.folderId }) }
                    item(key = root.id) {
                        SidebarRow(
                            label = root.name,
                            count = rootCount,
                            selected = !showUnfiled && !showTrash && selectedFolderId == root.id,
                            dotColor = Color(root.accentArgb),
                            onClick = { onSelectFolder(root.id) }
                        )
                    }
                    val kids = folders.filter { it.parentId == root.id }
                    items(kids, key = { it.id }) { kid ->
                        val kidCount = notes.count { !it.trashed && it.folderId == kid.id }
                        SidebarRow(
                            label = kid.name,
                            count = kidCount,
                            selected = !showUnfiled && !showTrash && selectedFolderId == kid.id,
                            dotColor = Color(kid.accentArgb),
                            indented = true,
                            onClick = { onSelectFolder(kid.id) }
                        )
                    }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(allTags) { tag ->
                    val cnt = notes.count { !it.trashed && tag in it.tags }
                    SidebarRow("#$tag", cnt, selectedTag == tag, c.accent) { onSelectTag(tag) }
                }
            }
        }
    }
}

@Composable
private fun SidebarRow(
    label: String,
    count: Int,
    selected: Boolean,
    dotColor: Color?,
    indented: Boolean = false,
    onClick: () -> Unit
) {
    val c = LocalLiquidColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) c.accentContainer else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(start = if (indented) 22.dp else 10.dp, end = 10.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (dotColor != null) {
            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal),
            color = if (selected) c.accent else c.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) c.accent else c.textMuted
        )
    }
}
