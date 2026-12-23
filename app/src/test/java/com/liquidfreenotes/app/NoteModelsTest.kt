package com.liquidfreenotes.app

import com.liquidfreenotes.app.data.NoteRepository
import com.liquidfreenotes.app.model.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class NoteModelsTest {

    @Test
    fun seedLibrarySerializationRoundTrip() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val original = NoteRepository.seedLibrary()
        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<LibrarySnapshot>(encoded)

        assertEquals(original.folders.size, decoded.folders.size)
        assertEquals(original.notes.size, decoded.notes.size)
        assertEquals(original.notes.first().title, decoded.notes.first().title)
    }

    @Test
    fun filterNotesRespectsDescendantsAndTrash() {
        val snapshot = NoteRepository.seedLibrary()
        val gkNotes = NoteMath.filterNotes(
            notes = snapshot.notes,
            folderId = "folder_gk",
            showTrash = false,
            showUnfiled = false,
            typeFilter = null,
            tagFilter = null,
            query = "",
            folders = snapshot.folders
        )
        // General Knowledge includes Onboarding, Integrations, Documents children
        assertTrue(gkNotes.size >= 4)
        assertTrue(gkNotes.none { it.trashed })
    }

    @Test
    fun filterNotesByTypeAndQuery() {
        val snapshot = NoteRepository.seedLibrary()
        val pdfOnly = NoteMath.filterNotes(
            notes = snapshot.notes,
            folderId = null,
            showTrash = false,
            showUnfiled = false,
            typeFilter = NoteType.PDF,
            tagFilter = null,
            query = "onboarding",
            folders = snapshot.folders
        )
        assertEquals(1, pdfOnly.size)
        assertEquals("Workspace Onboarding", pdfOnly.first().title)
    }
}
