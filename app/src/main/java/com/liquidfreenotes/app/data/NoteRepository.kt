package com.liquidfreenotes.app.data

import android.content.Context
import com.liquidfreenotes.app.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class NoteRepository(private val context: Context) {

    private val json = Json {
        prettyPrint = false
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val storageFile: File
        get() = File(context.filesDir, "liquid_notes_v1.json")

    suspend fun load(): LibrarySnapshot = withContext(Dispatchers.IO) {
        runCatching {
            if (storageFile.exists()) {
                val raw = storageFile.readText(Charsets.UTF_8)
                json.decodeFromString<LibrarySnapshot>(raw)
            } else {
                seedLibrary()
            }
        }.getOrElse { seedLibrary() }
    }

    suspend fun save(snapshot: LibrarySnapshot) = withContext(Dispatchers.IO) {
        runCatching {
            val tmp = File(context.filesDir, "liquid_notes_v1.tmp")
            tmp.writeText(json.encodeToString(snapshot), Charsets.UTF_8)
            if (storageFile.exists()) storageFile.delete()
            tmp.renameTo(storageFile)
        }
    }

    suspend fun exportBackupJson(snapshot: LibrarySnapshot): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "backups").apply { mkdirs() }
        val file = File(dir, "liquidnotes_backup_${System.currentTimeMillis()}.json")
        file.writeText(Json { prettyPrint = true; encodeDefaults = true }.encodeToString(snapshot))
        file
    }

    companion object {
        fun seedLibrary(): LibrarySnapshot {
            val folders = listOf(
                Folder("folder_gk", "General Knowledge", null, 0xFF2F5D46, "Overview", "HUB"),
                Folder("folder_onboarding", "Onboarding", "folder_gk", 0xFF3E7A5D, "Sketch notes", "NOTE"),
                Folder("folder_integrations", "Integrations", "folder_gk", 0xFF254B73, "API Sync", "FLOW"),
                Folder("folder_documents", "Documents", "folder_gk", 0xFFB07A3B, "Q3 Brief", "DOCS"),
                Folder("folder_xyz", "Quick Ideas", "folder_gk", 0xFF6B7C8C, "", ""),
                Folder("folder_research", "Research Papers", null, 0xFF475569, "Citations", "PDF"),
                Folder("folder_meetings", "Meeting Notes", null, 0xFF1D6B63, "Standups", "SYNC"),
                Folder("folder_sketch", "Sketchbooks", null, 0xFF7C4D8C, "Doodles", "ART")
            )

            val flowStrokes = listOf(
                InkStroke(
                    tool = ToolType.FOUNTAIN,
                    colorArgb = 0xFF2F5D46,
                    widthDp = 4f,
                    points = listOf(
                        StrokePoint(180f, 340f),
                        StrokePoint(240f, 220f),
                        StrokePoint(390f, 200f),
                        StrokePoint(500f, 290f),
                        StrokePoint(460f, 430f),
                        StrokePoint(620f, 460f)
                    )
                )
            )

            val notes = listOf(
                NoteDoc(
                    id = "note_onboarding",
                    title = "Workspace Onboarding",
                    folderId = "folder_onboarding",
                    type = NoteType.PDF,
                    tags = listOf("study", "guide"),
                    pinned = true,
                    doodleKind = 0,
                    previewHint = "Cached cover",
                    pages = listOf(
                        NotePage(
                            template = PaperTemplate.LINED,
                            typedText = "Welcome to LiquidNotes!\n\n• Draw with Fountain, Ballpoint, Pencil, or Highlighter\n• Use Recall Tape to cover exam answers and tap to reveal\n• Switch between AMOLED Dark & Light Frost anytime\n• Optimized for ultra-low battery with cached ink layers",
                            recallTapes = listOf(
                                RecallTape(x = 120f, y = 420f, width = 280f, height = 56f)
                            ),
                            checklist = listOf(
                                ChecklistItem(text = "Try the Active Recall Tape tool", checked = false),
                                ChecklistItem(text = "Switch to AMOLED mode for OLED savings", checked = true),
                                ChecklistItem(text = "Export this page as PDF", checked = false)
                            )
                        ),
                        NotePage(
                            template = PaperTemplate.CORNELL,
                            typedText = "Key Questions:\nHow does cached ink save battery?\n\nNotes:\nCommitted strokes are drawn once into an offscreen cached bitmap so the GPU only redraws your active finger/stylus path."
                        )
                    )
                ),
                NoteDoc(
                    id = "note_roadmap",
                    title = "Q3-Q4 Roadmap",
                    folderId = "folder_documents",
                    type = NoteType.DOCX,
                    tags = listOf("work", "planning"),
                    doodleKind = 1,
                    previewHint = "Cached cover",
                    pages = listOf(
                        NotePage(
                            template = PaperTemplate.DOTTED,
                            typedText = "Product Milestones\n\n1. Liquid Morphism adaptive tablet shell\n2. Low-latency native Compose ink engine\n3. Voice notes + PDF export\n4. Local-first JSON backup & cloud-ready sync",
                            checklist = listOf(
                                ChecklistItem(text = "Finalize tablet 16:9 split layout", checked = true),
                                ChecklistItem(text = "Test 9:16 phone compact dock", checked = true),
                                ChecklistItem(text = "Run GitHub Actions CI build", checked = false)
                            )
                        )
                    )
                ),
                NoteDoc(
                    id = "note_pipeline",
                    title = "Sync Pipeline & Flow",
                    folderId = "folder_integrations",
                    type = NoteType.NOTE,
                    tags = listOf("architecture", "flow"),
                    doodleKind = 2,
                    previewHint = "Cached cover",
                    pages = listOf(
                        NotePage(
                            template = PaperTemplate.GRID,
                            typedText = "Local Atomic Storage -> Optional Cloud Sync\n\nEvery edit writes to a temporary file and atomically replaces the snapshot.",
                            strokes = flowStrokes,
                            shapes = listOf(
                                ShapeItem(
                                    kind = ShapeKind.ARROW,
                                    startX = 140f,
                                    startY = 520f,
                                    endX = 520f,
                                    endY = 520f,
                                    colorArgb = 0xFF254B73
                                )
                            )
                        )
                    )
                ),
                NoteDoc(
                    id = "note_scratchpad",
                    title = "Spatial Scratchpad",
                    folderId = "folder_onboarding",
                    type = NoteType.NOTE,
                    tags = listOf("sketch", "ideas"),
                    doodleKind = 3,
                    previewHint = "Single sheet",
                    pages = listOf(
                        NotePage(
                            template = PaperTemplate.BLANK,
                            typedText = "Quick sketch canvas — pinch to zoom, use two fingers to pan.",
                            stickyNotes = listOf(
                                StickyNote(
                                    x = 90f,
                                    y = 140f,
                                    text = "Idea: Soft glass shadows + spring press physics",
                                    colorArgb = 0xFFDCEBE3
                                )
                            )
                        )
                    )
                ),
                NoteDoc(
                    id = "note_voice_1",
                    title = "Lecture Audio Memo",
                    folderId = "folder_meetings",
                    type = NoteType.VOICE,
                    tags = listOf("audio", "lecture"),
                    doodleKind = 1,
                    previewHint = "Voice memo",
                    pages = listOf(
                        NotePage(
                            template = PaperTemplate.LINED,
                            typedText = "Tap the mic button in the toolbar to record live voice notes right inside any page.",
                            voiceMemos = listOf(
                                VoiceMemo(label = "Intro summary (demo)", durationSec = 48)
                            )
                        )
                    )
                ),
                NoteDoc(
                    id = "note_unfiled",
                    title = "Quick Capture Note",
                    folderId = null,
                    type = NoteType.NOTE,
                    tags = listOf("quick"),
                    doodleKind = 0,
                    previewHint = "Unfiled",
                    pages = listOf(
                        NotePage(
                            template = PaperTemplate.DOTTED,
                            typedText = "Jot down anything fast and organize into folders later."
                        )
                    )
                )
            )

            return LibrarySnapshot(
                folders = folders,
                notes = notes,
                settings = AppSettings(),
                selectedFolderId = "folder_gk"
            )
        }
    }
}
