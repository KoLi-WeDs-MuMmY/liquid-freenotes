package com.liquidfreenotes.app

import com.liquidfreenotes.app.model.*
import org.junit.Assert.*
import org.junit.Test

class BatteryCanvasTest {

    @Test
    fun strokeDecimationDropsTinyDuplicateMoves() {
        val p1 = StrokePoint(10f, 10f)
        val tinyMove = StrokePoint(10.5f, 11f)
        val realMove = StrokePoint(16f, 10f)

        assertFalse("Sub-threshold jitter should be discarded to save CPU/battery", NoteMath.shouldAcceptPoint(p1, tinyMove, 3f))
        assertTrue("Meaningful stroke move should be kept", NoteMath.shouldAcceptPoint(p1, realMove, 3f))
    }

    @Test
    fun recallTapeToggleFlipsVisibility() {
        val tape = RecallTape(x = 0f, y = 0f, width = 100f, height = 40f, isRevealed = false)
        val revealed = tape.copy(isRevealed = !tape.isRevealed)
        assertFalse(tape.isRevealed)
        assertTrue(revealed.isRevealed)
    }

    @Test
    fun totalPagesAndStrokesExcludeTrashedNotes() {
        val active = NoteDoc(
            title = "Active",
            pages = listOf(NotePage(strokes = listOf(InkStroke(), InkStroke())))
        )
        val trashed = NoteDoc(
            title = "Deleted",
            trashed = true,
            pages = listOf(NotePage(strokes = listOf(InkStroke())))
        )
        assertEquals(1, NoteMath.totalPages(listOf(active, trashed)))
        assertEquals(2, NoteMath.totalStrokes(listOf(active, trashed)))
    }
}
