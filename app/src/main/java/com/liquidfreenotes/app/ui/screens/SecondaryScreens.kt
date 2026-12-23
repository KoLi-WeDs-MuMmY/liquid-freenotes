package com.liquidfreenotes.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.liquidfreenotes.app.model.*
import com.liquidfreenotes.app.ui.components.LiquidGlassSurface
import com.liquidfreenotes.app.ui.components.LiquidNoteFileCard
import com.liquidfreenotes.app.ui.components.LiquidPillChip
import com.liquidfreenotes.app.ui.theme.LocalLiquidColors

@Composable
fun HomeDashboardScreen(
    notes: List<NoteDoc>,
    folders: List<Folder>,
    settings: AppSettings,
    isWide: Boolean,
    onOpenNote: (NoteDoc) -> Unit,
    onCreateQuickNote: () -> Unit,
    onGoToLibrary: () -> Unit
) {
    val c = LocalLiquidColors.current
    val activeNotes = notes.filterNot { it.trashed }
    val pinned = activeNotes.filter { it.pinned }
    val recent = activeNotes.sortedByDescending { it.updatedAtMs }.take(4)

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(c.background),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = if (isWide) 32.dp else 104.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Welcome back", style = MaterialTheme.typography.labelMedium, color = c.textMuted)
                    Text("LiquidNotes", style = MaterialTheme.typography.headlineMedium, color = c.textPrimary)
                }
                LiquidPillChip("Quick Note", Icons.Rounded.Add, accentFilled = true, onClick = onCreateQuickNote)
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Notes", activeNotes.size.toString(), Icons.Outlined.Description, Modifier.weight(1f))
                StatTile("Folders", folders.size.toString(), Icons.Outlined.Folder, Modifier.weight(1f))
                StatTile("Focus", "${settings.focusMinutesTotal}m", Icons.Outlined.Timer, Modifier.weight(1f))
            }
        }

        if (pinned.isNotEmpty()) {
            item { Text("Pinned", style = MaterialTheme.typography.titleMedium, color = c.textPrimary) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                    pinned.take(if (isWide) 4 else 2).forEach { note ->
                        LiquidNoteFileCard(note = note, onClick = { onOpenNote(note) }, modifier = Modifier.weight(1f))
                    }
                    if (pinned.size < 2 && !isWide) Spacer(Modifier.weight(1f))
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Recent Notes", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                TextButton(onClick = onGoToLibrary) { Text("Open Library", color = c.accent) }
            }
        }

        items(recent, key = { it.id }) { note ->
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth().clickable { onOpenNote(note) },
                cornerRadius = 18.dp
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(note.title, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Text("${note.pages.size} pages • ${note.type.badge}", style = MaterialTheme.typography.labelMedium, color = c.textMuted)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = c.textMuted)
                }
            }
        }
    }
}

@Composable
fun SyncScreen(
    settings: AppSettings,
    onExportBackup: () -> Unit,
    onToggleUltraLowBattery: (Boolean) -> Unit,
    onToggleSounds: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleAmoled: (Boolean) -> Unit
) {
    val c = LocalLiquidColors.current
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(c.background),
        contentPadding = PaddingValues(20.dp, 20.dp, 20.dp, 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Sync & Battery", style = MaterialTheme.typography.headlineMedium, color = c.textPrimary)
            Text("Local-first atomic JSON storage • zero background wakelocks.", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
        }
        item {
            LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Backup Status", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    Text(settings.lastSyncedLabel, style = MaterialTheme.typography.bodyMedium, color = c.accent)
                    LiquidPillChip("Export JSON Backup", Icons.Rounded.CloudDownload, accentFilled = true, onClick = onExportBackup)
                }
            }
        }
        item {
            SettingToggleRow("AMOLED True Dark", "Turns off OLED pixels to save battery", settings.isAmoledDark, onToggleAmoled)
        }
        item {
            SettingToggleRow("Ultra-Low Battery Mode", "Static frosted gradients, zero idle loops", settings.ultraLowBatteryMode, onToggleUltraLowBattery)
        }
        item {
            SettingToggleRow("UI Sound Effects", "Subtle native system click feedback", settings.soundEffectsEnabled, onToggleSounds)
        }
        item {
            SettingToggleRow("Haptic Feedback", "Crisp tactile ticks on buttons & tape", settings.hapticsEnabled, onToggleHaptics)
        }
    }
}

@Composable
fun StatsScreen(notes: List<NoteDoc>, settings: AppSettings) {
    val c = LocalLiquidColors.current
    val totalPages = NoteMath.totalPages(notes)
    val totalStrokes = NoteMath.totalStrokes(notes)
    val totalTapes = notes.filterNot { it.trashed }.sumOf { d -> d.pages.sumOf { it.recallTapes.size } }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(c.background),
        contentPadding = PaddingValues(20.dp, 20.dp, 20.dp, 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Study & Battery Stats", style = MaterialTheme.typography.headlineMedium, color = c.textPrimary)
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Pages", totalPages.toString(), Icons.Outlined.AutoStories, Modifier.weight(1f))
                StatTile("Strokes", totalStrokes.toString(), Icons.Outlined.Gesture, Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Recall Tapes", totalTapes.toString(), Icons.Outlined.VisibilityOff, Modifier.weight(1f))
                StatTile("Focus Mins", settings.focusMinutesTotal.toString(), Icons.Outlined.Timer, Modifier.weight(1f))
            }
        }
        item {
            LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = c.accent)
                        Text("Ultra-Low Battery Optimizations Active", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    }
                    Text("• No WebView overhead on canvas or pages\n• Zero continuous idle animations (event-driven only)\n• Stroke point decimation keeps memory & GPU tiny\n• Optional AMOLED dark mode disables OLED pixels\n• R8 shrinking & resource stripping on release builds", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    val c = LocalLiquidColors.current
    LiquidGlassSurface(modifier = modifier, cornerRadius = 20.dp) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = c.textPrimary)
            Text(label, style = MaterialTheme.typography.labelMedium, color = c.textMuted)
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val c = LocalLiquidColors.current
    LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = c.textMuted)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
