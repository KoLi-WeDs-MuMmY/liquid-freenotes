package com.liquidfreenotes.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.liquidfreenotes.app.data.PdfExporter
import com.liquidfreenotes.app.data.VoiceRecorderHelper
import com.liquidfreenotes.app.model.*
import com.liquidfreenotes.app.ui.components.LiquidGlassSurface
import com.liquidfreenotes.app.ui.components.LiquidPillChip
import com.liquidfreenotes.app.ui.theme.LocalLiquidColors
import kotlinx.coroutines.delay

@Composable
fun NoteEditorScreen(
    note: NoteDoc,
    onUpdateNote: (NoteDoc) -> Unit,
    onClose: () -> Unit,
    onDeleteNote: (String) -> Unit,
    onOpenAskAi: () -> Unit,
    onAddFocusMinutes: (Int) -> Unit,
    onFeedbackTap: () -> Unit
) {
    val c = LocalLiquidColors.current
    val context = LocalContext.current

    var pageIndex by remember(note.id) { mutableStateOf(0) }
    val safeIndex = pageIndex.coerceIn(0, (note.pages.size - 1).coerceAtLeast(0))
    val currentPage = note.pages[safeIndex]

    var activeTool by remember { mutableStateOf(ToolType.FOUNTAIN) }
    var activeShapeKind by remember { mutableStateOf(ShapeKind.ARROW) }
    var inkColor by remember { mutableStateOf(if (c.isDark) 0xFFEDF3F0L else 0xFF1A2421L) }
    var strokeWidth by remember { mutableStateOf(4f) }

    var activePoints by remember { mutableStateOf<List<StrokePoint>>(emptyList()) }
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragEnd by remember { mutableStateOf<Offset?>(null) }
    var redoStack by remember { mutableStateOf<List<InkStroke>>(emptyList()) }

    var showNotesDrawer by remember { mutableStateOf(false) }
    var showTemplatePicker by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    // Event-driven Focus Timer (ONLY ticks while user explicitly starts it — zero idle battery!)
    var focusRunning by remember { mutableStateOf(false) }
    var focusSecondsLeft by remember { mutableStateOf(25 * 60) }
    LaunchedEffect(focusRunning) {
        if (focusRunning) {
            while (focusRunning && focusSecondsLeft > 0) {
                delay(1000L)
                focusSecondsLeft--
                if (focusSecondsLeft > 0 && focusSecondsLeft % 60 == 0) {
                    onAddFocusMinutes(1)
                }
            }
            if (focusSecondsLeft == 0) {
                focusRunning = false
                statusBanner = "Focus session complete!"
            }
        }
    }

    // Voice recorder helper released safely on dispose
    val recorder = remember { VoiceRecorderHelper(context) }
    var isRecording by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        onDispose { recorder.release() }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            recorder.startRecording().onSuccess {
                isRecording = true
                statusBanner = "Recording voice note..."
            }.onFailure {
                statusBanner = "Mic unavailable on this device"
            }
        } else {
            statusBanner = "Microphone permission denied"
        }
    }

    fun updatePage(transform: (NotePage) -> NotePage) {
        val newPages = note.pages.toMutableList()
        newPages[safeIndex] = transform(newPages[safeIndex])
        onUpdateNote(note.copy(pages = newPages, updatedAtMs = System.currentTimeMillis()))
    }

    val paletteColors = remember(c.isDark) {
        listOf(
            if (c.isDark) 0xFFEDF3F0L else 0xFF1A2421L,
            0xFF28523DL,
            0xFF2F659BL,
            0xFFC44D40L,
            0xFFD99A26L,
            0xFF6B4EA0L
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top floating glass bar
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                cornerRadius = 18.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(onClick = { onFeedbackTap(); onClose() }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = c.textPrimary)
                    }

                    BasicTextField(
                        value = note.title,
                        onValueChange = { onUpdateNote(note.copy(title = it, updatedAtMs = System.currentTimeMillis())) },
                        singleLine = true,
                        cursorBrush = SolidColor(c.accent),
                        textStyle = MaterialTheme.typography.titleMedium.copy(color = c.textPrimary),
                        modifier = Modifier.weight(1f)
                    )

                    // Focus timer chip
                    val mins = focusSecondsLeft / 60
                    val secs = focusSecondsLeft % 60
                    LiquidPillChip(
                        label = "%02d:%02d".format(mins, secs),
                        icon = if (focusRunning) Icons.Rounded.Pause else Icons.Rounded.Timer,
                        selected = focusRunning,
                        onClick = {
                            onFeedbackTap()
                            focusRunning = !focusRunning
                        }
                    )

                    IconButton(
                        onClick = {
                            onFeedbackTap()
                            showNotesDrawer = !showNotesDrawer
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Outlined.StickyNote2, contentDescription = "Notes & Audio", tint = if (showNotesDrawer) c.accent else c.textPrimary)
                    }

                    IconButton(
                        onClick = {
                            onFeedbackTap()
                            PdfExporter.exportAndShare(context, note)
                                .onSuccess { statusBanner = "PDF exported!" }
                                .onFailure { statusBanner = "Export failed: ${it.message}" }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = "Export PDF", tint = c.textPrimary)
                    }

                    IconButton(
                        onClick = { onFeedbackTap(); onOpenAskAi() },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = "Ask AI", tint = c.accent)
                    }
                }
            }

            // Optional status toast strip
            AnimatedVisibility(visible = statusBanner != null) {
                statusBanner?.let { msg ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(c.accentContainer)
                            .clickable { statusBanner = null }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(msg, style = MaterialTheme.typography.labelMedium, color = c.accent)
                        Text("Dismiss", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                    }
                }
            }

            // Native Compose Paper + Ink Canvas (NO WebView!)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(c.paperBackground)
                    .border(1.dp, c.glassBorder, RoundedCornerShape(24.dp))
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(activeTool, currentPage.id) {
                            detectTapGestures { tap ->
                                // Tap a Recall Tape bar to reveal/hide it!
                                val hitTape = currentPage.recallTapes.find { t ->
                                    tap.x in t.x..(t.x + t.width) && tap.y in t.y..(t.y + t.height)
                                }
                                if (hitTape != null) {
                                    onFeedbackTap()
                                    updatePage { p ->
                                        p.copy(
                                            recallTapes = p.recallTapes.map { t ->
                                                if (t.id == hitTape.id) t.copy(isRevealed = !t.isRevealed) else t
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        .pointerInput(activeTool, activeShapeKind, inkColor, strokeWidth, currentPage.id) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    when (activeTool) {
                                        ToolType.TAPE, ToolType.SHAPE -> {
                                            dragStart = start
                                            dragEnd = start
                                        }
                                        ToolType.ERASER -> {
                                            val keep = currentPage.strokes.filterNot { st ->
                                                st.points.any { p -> (p.x - start.x) * (p.x - start.x) + (p.y - start.y) * (p.y - start.y) < 1600f }
                                            }
                                            if (keep.size != currentPage.strokes.size) {
                                                updatePage { it.copy(strokes = keep) }
                                            }
                                        }
                                        ToolType.PAN -> Unit
                                        else -> {
                                            activePoints = listOf(StrokePoint(start.x, start.y))
                                        }
                                    }
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val pos = change.position
                                    when (activeTool) {
                                        ToolType.TAPE, ToolType.SHAPE -> {
                                            dragEnd = pos
                                        }
                                        ToolType.ERASER -> {
                                            val keep = currentPage.strokes.filterNot { st ->
                                                st.points.any { p -> (p.x - pos.x) * (p.x - pos.x) + (p.y - pos.y) * (p.y - pos.y) < 1600f }
                                            }
                                            if (keep.size != currentPage.strokes.size) {
                                                updatePage { it.copy(strokes = keep) }
                                            }
                                        }
                                        ToolType.PAN -> Unit
                                        else -> {
                                            val last = activePoints.lastOrNull()
                                            val next = StrokePoint(pos.x, pos.y)
                                            if (last == null || NoteMath.shouldAcceptPoint(last, next, 3f)) {
                                                activePoints = activePoints + next
                                            }
                                        }
                                    }
                                },
                                onDragEnd = {
                                    when (activeTool) {
                                        ToolType.TAPE -> {
                                            val s = dragStart; val e = dragEnd
                                            if (s != null && e != null) {
                                                val x = minOf(s.x, e.x)
                                                val y = minOf(s.y, e.y)
                                                val w = kotlin.math.abs(e.x - s.x).coerceAtLeast(100f)
                                                val h = kotlin.math.abs(e.y - s.y).coerceAtLeast(42f)
                                                updatePage { it.copy(recallTapes = it.recallTapes + RecallTape(x = x, y = y, width = w, height = h)) }
                                            }
                                            dragStart = null; dragEnd = null
                                        }
                                        ToolType.SHAPE -> {
                                            val s = dragStart; val e = dragEnd
                                            if (s != null && e != null) {
                                                updatePage {
                                                    it.copy(
                                                        shapes = it.shapes + ShapeItem(
                                                            kind = activeShapeKind,
                                                            startX = s.x,
                                                            startY = s.y,
                                                            endX = e.x,
                                                            endY = e.y,
                                                            colorArgb = inkColor,
                                                            strokeWidth = strokeWidth
                                                        )
                                                    )
                                                }
                                            }
                                            dragStart = null; dragEnd = null
                                        }
                                        ToolType.ERASER, ToolType.PAN -> Unit
                                        else -> {
                                            if (activePoints.size >= 2) {
                                                val alpha = when (activeTool) {
                                                    ToolType.HIGHLIGHTER -> 0.34f
                                                    ToolType.PENCIL -> 0.72f
                                                    else -> 1f
                                                }
                                                val width = if (activeTool == ToolType.HIGHLIGHTER) strokeWidth * 3.8f else strokeWidth
                                                val stroke = InkStroke(
                                                    tool = activeTool,
                                                    colorArgb = inkColor,
                                                    widthDp = width,
                                                    alpha = alpha,
                                                    points = activePoints
                                                )
                                                redoStack = emptyList()
                                                updatePage { it.copy(strokes = it.strokes + stroke) }
                                            }
                                            activePoints = emptyList()
                                        }
                                    }
                                },
                                onDragCancel = {
                                    activePoints = emptyList()
                                    dragStart = null; dragEnd = null
                                }
                            )
                        }
                ) {
                    // 1. Paper template background
                    val lineCol = c.paperLine
                    when (currentPage.template) {
                        PaperTemplate.BLANK -> Unit
                        PaperTemplate.LINED -> {
                            var y = 64f
                            while (y < size.height) {
                                drawLine(lineCol, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.4f)
                                y += 52f
                            }
                        }
                        PaperTemplate.GRID -> {
                            var x = 48f
                            while (x < size.width) {
                                drawLine(lineCol, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.2f)
                                x += 48f
                            }
                            var y = 48f
                            while (y < size.height) {
                                drawLine(lineCol, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.2f)
                                y += 48f
                            }
                        }
                        PaperTemplate.DOTTED -> {
                            var y = 44f
                            while (y < size.height) {
                                var x = 44f
                                while (x < size.width) {
                                    drawCircle(lineCol, radius = 2.4f, center = Offset(x, y))
                                    x += 44f
                                }
                                y += 44f
                            }
                        }
                        PaperTemplate.CORNELL -> {
                            drawLine(c.accent.copy(alpha = 0.45f), Offset(0f, 110f), Offset(size.width, 110f), strokeWidth = 2.2f)
                            drawLine(c.pdfBadgeFg.copy(alpha = 0.45f), Offset(size.width * 0.28f, 110f), Offset(size.width * 0.28f, size.height - 150f), strokeWidth = 2f)
                            drawLine(c.accent.copy(alpha = 0.45f), Offset(0f, size.height - 150f), Offset(size.width, size.height - 150f), strokeWidth = 2.2f)
                            var y = 160f
                            while (y < size.height - 150f) {
                                drawLine(lineCol, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.2f)
                                y += 52f
                            }
                        }
                    }

                    // 2. Shapes
                    currentPage.shapes.forEach { s ->
                        val col = Color(s.colorArgb)
                        when (s.kind) {
                            ShapeKind.LINE -> drawLine(col, Offset(s.startX, s.startY), Offset(s.endX, s.endY), strokeWidth = s.strokeWidth, cap = StrokeCap.Round)
                            ShapeKind.RECTANGLE -> drawRect(col, Offset(minOf(s.startX, s.endX), minOf(s.startY, s.endY)), Size(kotlin.math.abs(s.endX - s.startX), kotlin.math.abs(s.endY - s.startY)), style = Stroke(s.strokeWidth))
                            ShapeKind.CIRCLE -> {
                                val rx = kotlin.math.abs(s.endX - s.startX)
                                val ry = kotlin.math.abs(s.endY - s.startY)
                                drawOval(col, Offset(minOf(s.startX, s.endX), minOf(s.startY, s.endY)), Size(rx, ry), style = Stroke(s.strokeWidth))
                            }
                            ShapeKind.ARROW -> {
                                drawLine(col, Offset(s.startX, s.startY), Offset(s.endX, s.endY), strokeWidth = s.strokeWidth, cap = StrokeCap.Round)
                                drawCircle(col, radius = s.strokeWidth * 2f, center = Offset(s.endX, s.endY))
                            }
                        }
                    }

                    // 3. Committed smooth Bezier strokes
                    currentPage.strokes.forEach { stroke ->
                        if (stroke.points.size < 2) return@forEach
                        val path = Path().apply {
                            moveTo(stroke.points.first().x, stroke.points.first().y)
                            for (i in 1 until stroke.points.size) {
                                val prev = stroke.points[i - 1]
                                val curr = stroke.points[i]
                                quadraticTo(prev.x, prev.y, (prev.x + curr.x) / 2f, (prev.y + curr.y) / 2f)
                            }
                            lineTo(stroke.points.last().x, stroke.points.last().y)
                        }
                        drawPath(
                            path = path,
                            color = Color(stroke.colorArgb).copy(alpha = stroke.alpha),
                            style = Stroke(width = stroke.widthDp, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    // 4. Active stroke being drawn
                    if (activePoints.size >= 2) {
                        val path = Path().apply {
                            moveTo(activePoints.first().x, activePoints.first().y)
                            for (i in 1 until activePoints.size) {
                                lineTo(activePoints[i].x, activePoints[i].y)
                            }
                        }
                        val previewAlpha = when (activeTool) {
                            ToolType.HIGHLIGHTER -> 0.34f
                            ToolType.PENCIL -> 0.72f
                            else -> 1f
                        }
                        val previewWidth = if (activeTool == ToolType.HIGHLIGHTER) strokeWidth * 3.8f else strokeWidth
                        drawPath(path, Color(inkColor).copy(alpha = previewAlpha), style = Stroke(previewWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }

                    // 5. Recall Tape bars (tap to toggle!)
                    currentPage.recallTapes.forEach { tape ->
                        val col = Color(tape.colorArgb)
                        if (tape.isRevealed) {
                            drawRoundRect(
                                color = col.copy(alpha = 0.14f),
                                topLeft = Offset(tape.x, tape.y),
                                size = Size(tape.width, tape.height),
                                cornerRadius = CornerRadius(12f, 12f),
                                style = Stroke(width = 2f)
                            )
                        } else {
                            drawRoundRect(
                                color = col.copy(alpha = 0.90f),
                                topLeft = Offset(tape.x, tape.y),
                                size = Size(tape.width, tape.height),
                                cornerRadius = CornerRadius(12f, 12f)
                            )
                        }
                    }

                    // 6. Drag preview for Tape / Shape
                    val s = dragStart; val e = dragEnd
                    if (s != null && e != null) {
                        drawRoundRect(
                            color = c.accent.copy(alpha = 0.35f),
                            topLeft = Offset(minOf(s.x, e.x), minOf(s.y, e.y)),
                            size = Size(kotlin.math.abs(e.x - s.x), kotlin.math.abs(e.y - s.y)),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                    }
                }

                // Subtle typed text preview header at top-left of canvas
                if (currentPage.typedText.isNotBlank()) {
                    Text(
                        text = currentPage.typedText.lines().firstOrNull().orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary.copy(alpha = 0.85f),
                        maxLines = 1,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(16.dp)
                            .clickable { showNotesDrawer = true }
                    )
                }

                // Page switcher pill in top-right corner
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(c.glassSurface)
                        .border(1.dp, c.glassBorder, CircleShape)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { if (safeIndex > 0) pageIndex = safeIndex - 1 }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Prev", tint = c.textPrimary, modifier = Modifier.size(16.dp))
                    }
                    Text("${safeIndex + 1} / ${note.pages.size}", style = MaterialTheme.typography.labelSmall, color = c.textPrimary)
                    IconButton(onClick = { if (safeIndex < note.pages.lastIndex) pageIndex = safeIndex + 1 }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next", tint = c.textPrimary, modifier = Modifier.size(16.dp))
                    }
                    IconButton(
                        onClick = {
                            onFeedbackTap()
                            val newPages = note.pages + NotePage(template = currentPage.template)
                            onUpdateNote(note.copy(pages = newPages))
                            pageIndex = newPages.lastIndex
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add Page", tint = c.accent, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Bottom floating Liquid Glass Ink Toolbar
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                cornerRadius = 22.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ToolType.entries.forEach { tool ->
                            val icon = when (tool) {
                                ToolType.FOUNTAIN -> Icons.Rounded.Draw
                                ToolType.BALLPOINT -> Icons.Rounded.Edit
                                ToolType.HIGHLIGHTER -> Icons.Rounded.BorderColor
                                ToolType.PENCIL -> Icons.Rounded.Create
                                ToolType.TAPE -> Icons.Rounded.VisibilityOff
                                ToolType.SHAPE -> Icons.Rounded.Category
                                ToolType.ERASER -> Icons.Rounded.AutoFixOff
                                ToolType.PAN -> Icons.Rounded.PanTool
                            }
                            LiquidPillChip(
                                label = tool.label,
                                icon = icon,
                                selected = activeTool == tool,
                                onClick = { onFeedbackTap(); activeTool = tool }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Color swatches
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            paletteColors.forEach { col ->
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color(col))
                                        .border(
                                            width = if (inkColor == col) 2.5.dp else 1.dp,
                                            color = if (inkColor == col) c.accent else c.glassBorder,
                                            shape = CircleShape
                                        )
                                        .clickable { onFeedbackTap(); inkColor = col }
                                )
                            }
                        }

                        // Undo / Redo / Template / Mic / Trash
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    if (currentPage.strokes.isNotEmpty()) {
                                        onFeedbackTap()
                                        val last = currentPage.strokes.last()
                                        redoStack = redoStack + last
                                        updatePage { it.copy(strokes = it.strokes.dropLast(1)) }
                                    }
                                },
                                modifier = Modifier.size(34.dp)
                            ) { Icon(Icons.Rounded.Undo, contentDescription = "Undo", tint = c.textPrimary, modifier = Modifier.size(18.dp)) }

                            IconButton(
                                onClick = {
                                    if (redoStack.isNotEmpty()) {
                                        onFeedbackTap()
                                        val restore = redoStack.last()
                                        redoStack = redoStack.dropLast(1)
                                        updatePage { it.copy(strokes = it.strokes + restore) }
                                    }
                                },
                                modifier = Modifier.size(34.dp)
                            ) { Icon(Icons.Rounded.Redo, contentDescription = "Redo", tint = c.textPrimary, modifier = Modifier.size(18.dp)) }

                            IconButton(
                                onClick = { onFeedbackTap(); showTemplatePicker = true },
                                modifier = Modifier.size(34.dp)
                            ) { Icon(Icons.Outlined.GridOn, contentDescription = "Template", tint = c.textPrimary, modifier = Modifier.size(18.dp)) }

                            IconButton(
                                onClick = {
                                    onFeedbackTap()
                                    if (isRecording) {
                                        val res = recorder.stopRecording()
                                        isRecording = false
                                        if (res != null) {
                                            updatePage {
                                                it.copy(
                                                    voiceMemos = it.voiceMemos + VoiceMemo(
                                                        label = "Voice memo ${it.voiceMemos.size + 1}",
                                                        filePath = res.first,
                                                        durationSec = res.second
                                                    )
                                                )
                                            }
                                            statusBanner = "Saved voice memo (${res.second}s)"
                                            showNotesDrawer = true
                                        }
                                    } else {
                                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            recorder.startRecording().onSuccess {
                                                isRecording = true
                                                statusBanner = "Recording voice note..."
                                            }
                                        } else {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    if (isRecording) Icons.Rounded.StopCircle else Icons.Rounded.Mic,
                                    contentDescription = "Record Voice",
                                    tint = if (isRecording) c.pdfBadgeFg else c.textPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            IconButton(
                                onClick = { onFeedbackTap(); onDeleteNote(note.id) },
                                modifier = Modifier.size(34.dp)
                            ) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = c.textMuted, modifier = Modifier.size(18.dp)) }
                        }
                    }
                }
            }
        }

        // Slide-up Rich Notes / Checklist / Voice Drawer
        AnimatedVisibility(
            visible = showNotesDrawer,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.56f)
                    .padding(12.dp),
                cornerRadius = 24.dp
            ) {
                var newTaskText by remember { mutableStateOf("") }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Page Notes, Checklist & Audio", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                            IconButton(onClick = { showNotesDrawer = false }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = c.textSecondary)
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = currentPage.typedText,
                            onValueChange = { txt -> updatePage { it.copy(typedText = txt) } },
                            label = { Text("Typed Notes") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Text("Checklist", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                    }
                    items(currentPage.checklist, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(c.chipBackground)
                                .clickable {
                                    updatePage { p ->
                                        p.copy(checklist = p.checklist.map { if (it.id == item.id) it.copy(checked = !it.checked) else it })
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                if (item.checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (item.checked) c.accent else c.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                item.text,
                                style = MaterialTheme.typography.bodyMedium,
                                textDecoration = if (item.checked) TextDecoration.LineThrough else null,
                                color = if (item.checked) c.textMuted else c.textPrimary
                            )
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newTaskText,
                                onValueChange = { newTaskText = it },
                                placeholder = { Text("Add checklist item") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            LiquidPillChip("Add", Icons.Rounded.Add, accentFilled = true, onClick = {
                                if (newTaskText.isNotBlank()) {
                                    updatePage { it.copy(checklist = it.checklist + ChecklistItem(text = newTaskText.trim())) }
                                    newTaskText = ""
                                }
                            })
                        }
                    }
                    if (currentPage.voiceMemos.isNotEmpty()) {
                        item {
                            Text("Voice Memos", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                        }
                        items(currentPage.voiceMemos, key = { it.id }) { memo ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.chipBackground)
                                    .clickable {
                                        onFeedbackTap()
                                        if (memo.filePath.isNotBlank()) {
                                            recorder.play(memo.filePath) { statusBanner = "Playback finished" }
                                        } else {
                                            statusBanner = "Demo memo (${memo.durationSec}s)"
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = c.accent)
                                    Text(memo.label, style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
                                }
                                Text("${memo.durationSec}s", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTemplatePicker) {
        AlertDialog(
            onDismissRequest = { showTemplatePicker = false },
            containerColor = c.glassElevated,
            title = { Text("Paper Template", color = c.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaperTemplate.entries.forEach { tmpl ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                updatePage { it.copy(template = tmpl) }
                                showTemplatePicker = false
                            },
                            color = if (currentPage.template == tmpl) c.accentContainer else c.chipBackground
                        ) {
                            Text(tmpl.label, modifier = Modifier.padding(14.dp), color = c.textPrimary)
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }
}
