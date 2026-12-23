package com.liquidfreenotes.app.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class NavSection {
    HOME,
    LIBRARY,
    SYNC,
    STATS
}

@Serializable
enum class NoteType(val badge: String) {
    NOTE("NOTE"),
    PDF("PDF"),
    DOCX("DOCX"),
    VOICE("VOICE")
}

@Serializable
enum class PaperTemplate(val label: String) {
    BLANK("Blank"),
    LINED("Lined"),
    GRID("Grid"),
    DOTTED("Dotted"),
    CORNELL("Cornell")
}

@Serializable
enum class ToolType(val label: String) {
    FOUNTAIN("Fountain"),
    BALLPOINT("Pen"),
    HIGHLIGHTER("Highlighter"),
    PENCIL("Pencil"),
    TAPE("Recall Tape"),
    SHAPE("Shape"),
    ERASER("Eraser"),
    PAN("Move / Zoom")
}

@Serializable
enum class ShapeKind(val label: String) {
    LINE("Line"),
    RECTANGLE("Rect"),
    CIRCLE("Circle"),
    ARROW("Arrow")
}

@Immutable
@Serializable
data class StrokePoint(
    val x: Float,
    val y: Float,
    val pressure: Float = 1f
)

@Immutable
@Serializable
data class InkStroke(
    val id: String = UUID.randomUUID().toString(),
    val tool: ToolType = ToolType.FOUNTAIN,
    val colorArgb: Long = 0xFF1A2421,
    val widthDp: Float = 3.2f,
    val alpha: Float = 1f,
    val points: List<StrokePoint> = emptyList()
)

@Immutable
@Serializable
data class ShapeItem(
    val id: String = UUID.randomUUID().toString(),
    val kind: ShapeKind = ShapeKind.RECTANGLE,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val colorArgb: Long = 0xFF2F5D46,
    val strokeWidth: Float = 3f
)

/**
 * Freenotes signature feature: Active Recall Tape covers key info.
 * Tap to toggle [isRevealed] while studying.
 */
@Immutable
@Serializable
data class RecallTape(
    val id: String = UUID.randomUUID().toString(),
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val isRevealed: Boolean = false,
    val colorArgb: Long = 0xFF3E6B56
)

@Immutable
@Serializable
data class StickyNote(
    val id: String = UUID.randomUUID().toString(),
    val x: Float = 80f,
    val y: Float = 80f,
    val text: String = "",
    val colorArgb: Long = 0xFFDCEBE3
)

@Immutable
@Serializable
data class ChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val checked: Boolean = false
)

@Immutable
@Serializable
data class VoiceMemo(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val filePath: String = "",
    val durationSec: Int = 0,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Immutable
@Serializable
data class NotePage(
    val id: String = UUID.randomUUID().toString(),
    val template: PaperTemplate = PaperTemplate.LINED,
    val typedText: String = "",
    val strokes: List<InkStroke> = emptyList(),
    val shapes: List<ShapeItem> = emptyList(),
    val recallTapes: List<RecallTape> = emptyList(),
    val stickyNotes: List<StickyNote> = emptyList(),
    val checklist: List<ChecklistItem> = emptyList(),
    val voiceMemos: List<VoiceMemo> = emptyList()
)

@Immutable
@Serializable
data class NoteDoc(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val folderId: String? = null,
    val type: NoteType = NoteType.NOTE,
    val tags: List<String> = emptyList(),
    val pinned: Boolean = false,
    val trashed: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val pages: List<NotePage> = listOf(NotePage()),
    val previewHint: String = "Cached cover",
    val doodleKind: Int = 0 // 0=lines, 1=bullets, 2=flow, 3=flower
)

@Immutable
@Serializable
data class Folder(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val parentId: String? = null,
    val accentArgb: Long = 0xFF3A7D5C,
    val peekTitle: String = "",
    val peekTag: String = ""
)

@Immutable
@Serializable
data class AppSettings(
    val isAmoledDark: Boolean = false,
    val ultraLowBatteryMode: Boolean = true,
    val soundEffectsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val isGridView: Boolean = true,
    val focusMinutesTotal: Int = 42,
    val lastSyncedLabel: String = "Local backup ready"
)

@Immutable
@Serializable
data class LibrarySnapshot(
    val folders: List<Folder> = emptyList(),
    val notes: List<NoteDoc> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val selectedFolderId: String? = "folder_gk"
)

object NoteMath {
    /**
     * Distance-based stroke point decimation to keep memory, serialization,
     * and GPU path tessellation tiny for ultra-low battery consumption.
     */
    fun shouldAcceptPoint(last: StrokePoint, next: StrokePoint, minDistancePx: Float = 2.5f): Boolean {
        val dx = next.x - last.x
        val dy = next.y - last.y
        return (dx * dx + dy * dy) >= (minDistancePx * minDistancePx)
    }

    fun totalStrokes(notes: List<NoteDoc>): Int =
        notes.filterNot { it.trashed }.sumOf { doc -> doc.pages.sumOf { it.strokes.size } }

    fun totalPages(notes: List<NoteDoc>): Int =
        notes.filterNot { it.trashed }.sumOf { it.pages.size }

    fun filterNotes(
        notes: List<NoteDoc>,
        folderId: String?,
        showTrash: Boolean,
        showUnfiled: Boolean,
        typeFilter: NoteType?,
        tagFilter: String?,
        query: String,
        folders: List<Folder>
    ): List<NoteDoc> {
        val q = query.trim().lowercase()
        val descendantIds = if (folderId != null) {
            collectDescendants(folderId, folders)
        } else emptySet()

        return notes.filter { doc ->
            if (showTrash) {
                if (!doc.trashed) return@filter false
            } else {
                if (doc.trashed) return@filter false
                if (showUnfiled && doc.folderId != null) return@filter false
                if (!showUnfiled && folderId != null && doc.folderId !in descendantIds) return@filter false
            }
            if (typeFilter != null && doc.type != typeFilter) return@filter false
            if (tagFilter != null && doc.tags.none { it.equals(tagFilter, ignoreCase = true) }) return@filter false
            if (q.isNotEmpty()) {
                val matchesTitle = doc.title.lowercase().contains(q)
                val matchesTag = doc.tags.any { it.lowercase().contains(q) }
                val matchesText = doc.pages.any { it.typedText.lowercase().contains(q) }
                if (!matchesTitle && !matchesTag && !matchesText) return@filter false
            }
            true
        }.sortedWith(compareByDescending<NoteDoc> { it.pinned }.thenByDescending { it.updatedAtMs })
    }

    private fun collectDescendants(rootId: String, folders: List<Folder>): Set<String> {
        val result = mutableSetOf(rootId)
        val queue = ArrayDeque<String>()
        queue.add(rootId)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            folders.filter { it.parentId == current }.forEach { child ->
                if (result.add(child.id)) queue.add(child.id)
            }
        }
        return result
    }
}
