package com.liquidfreenotes.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liquidfreenotes.app.model.Folder
import com.liquidfreenotes.app.model.NoteDoc
import com.liquidfreenotes.app.model.NoteType
import com.liquidfreenotes.app.ui.theme.LocalLiquidColors

/**
 * Low-battery Liquid Morphism surface: achieves a rich frosted-glass look
 * using cached layered gradients and crisp specular rim highlights instead
 * of expensive continuous real-time GPU blur passes.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val c = LocalLiquidColors.current
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = if (c.isDark) {
                        listOf(Color(0xE0141D25), Color(0xCC0D1318))
                    } else {
                        listOf(Color(0xF8FFFFFF), Color(0xE8F3F7F5))
                    }
                )
            )
            .border(
                BorderStroke(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(c.glassRimTop, c.glassBorder)
                    )
                ),
                shape = shape
            ),
        content = content
    )
}

/**
 * Tactile pill button with spring press scale (event-driven — 0 idle redraws).
 */
@Composable
fun LiquidPillChip(
    label: String,
    icon: ImageVector? = null,
    selected: Boolean = false,
    accentFilled: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalLiquidColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.65f),
        label = "pillScale"
    )

    val bg = when {
        accentFilled -> c.accent
        selected -> c.accentContainer
        else -> c.chipBackground
    }
    val fg = when {
        accentFilled -> c.onAccent
        selected -> c.accent
        else -> c.textPrimary
    }

    Surface(
        modifier = modifier
            .scale(scale)
            .clip(CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        shape = CircleShape,
        color = bg,
        border = if (!accentFilled) BorderStroke(1.dp, if (selected) c.accent.copy(alpha = 0.25f) else c.glassBorder) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(15.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected || accentFilled) FontWeight.SemiBold else FontWeight.Medium,
                color = fg,
                maxLines = 1
            )
        }
    }
}

/**
 * Signature 3D Frosted-Glass Folder Card inspired directly by the user's
 * attached Liquid Morphism folder screenshots (light frost & AMOLED dark).
 */
@Composable
fun LiquidGlassFolderCard(
    folder: Folder,
    fileCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalLiquidColors.current
    val accent = Color(folder.accentArgb)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "folderScale"
    )
    val peekLift by animateFloatAsState(
        targetValue = if (pressed) 6f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "peekLift"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .aspectRatio(1.18f)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .drawBehind {
                val w = size.width
                val h = size.height
                // Back folder plate with top-left tab
                val tabPath = Path().apply {
                    val r = 18.dp.toPx()
                    moveTo(0f, r)
                    quadraticTo(0f, 0f, r, 0f)
                    lineTo(w * 0.34f, 0f)
                    quadraticTo(w * 0.42f, 0f, w * 0.46f, h * 0.10f)
                    lineTo(w - r, h * 0.10f)
                    quadraticTo(w, h * 0.10f, w, h * 0.10f + r)
                    lineTo(w, h - r)
                    quadraticTo(w, h, w - r, h)
                    lineTo(r, h)
                    quadraticTo(0f, h, 0f, h - r)
                    close()
                }
                drawPath(
                    path = tabPath,
                    color = if (c.isDark) accent.copy(alpha = 0.28f) else accent.copy(alpha = 0.14f)
                )
            }
    ) {
        // Peeking colored inner note sheet (matches reference images 1, 2 & 4)
        if (fileCount > 0 || folder.peekTitle.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .fillMaxHeight(0.56f)
                    .align(Alignment.TopCenter)
                    .offset(y = (16f - peekLift).dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                accent.copy(alpha = if (c.isDark) 0.92f else 0.78f),
                                accent.copy(alpha = if (c.isDark) 0.58f else 0.55f)
                            )
                        )
                    )
                    .border(0.8.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = folder.peekTitle.ifBlank { folder.name },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (folder.peekTag.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.35f))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = folder.peekTag,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Translucent frosted glass pocket front
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.72f)
                .align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(
                        colors = if (c.isDark) {
                            listOf(
                                accent.copy(alpha = 0.30f),
                                Color(0xD8121920),
                                Color(0xEE0B1015)
                            )
                        } else {
                            listOf(
                                accent.copy(alpha = 0.20f),
                                Color(0xB8F3F6F5),
                                Color(0xEBFFFFFF)
                            )
                        }
                    )
                )
                .border(
                    BorderStroke(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(
                                if (c.isDark) accent.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.85f),
                                c.glassBorder
                            )
                        )
                    ),
                    RoundedCornerShape(20.dp)
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier.align(Alignment.BottomStart),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (fileCount == 1) "1 File" else "$fileCount Files",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.textSecondary
                )
            }
        }
    }
}

/**
 * Paper-glass note preview card with badge, mini doodle/wireframe canvas,
 * title, subtitle, and page count (matches reference images 1 & 2).
 */
@Composable
fun LiquidNoteFileCard(
    note: NoteDoc,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalLiquidColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "noteScale"
    )

    val (badgeBg, badgeFg) = when (note.type) {
        NoteType.PDF -> c.pdfBadgeBg to c.pdfBadgeFg
        NoteType.DOCX -> c.docxBadgeBg to c.docxBadgeFg
        NoteType.NOTE -> c.noteBadgeBg to c.noteBadgeFg
        NoteType.VOICE -> c.voiceBadgeBg to c.voiceBadgeFg
    }

    LiquidGlassSurface(
        modifier = modifier
            .scale(scale)
            .aspectRatio(0.92f)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        cornerRadius = 22.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top badge + page index
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(badgeBg)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = note.type.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeFg
                    )
                }
                Text(
                    text = "p. ${note.pages.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textMuted
                )
            }

            // Mini cached wireframe preview
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp)
            ) {
                val lineColor = c.paperLine
                val accentColor = badgeFg.copy(alpha = 0.85f)
                when (note.doodleKind % 4) {
                    0 -> {
                        drawRoundRect(accentColor, Offset(4f, size.height * 0.14f), Size(size.width * 0.42f, 5f), CornerRadius(3f, 3f))
                        for (i in 1..4) {
                            val y = size.height * (0.14f + i * 0.18f)
                            drawRoundRect(lineColor, Offset(4f, y), Size(size.width * (0.92f - (i % 2) * 0.16f), 4f), CornerRadius(2f, 2f))
                        }
                    }
                    1 -> {
                        for (i in 0..3) {
                            val y = size.height * (0.16f + i * 0.21f)
                            drawCircle(if (i == 0) accentColor else lineColor, radius = 4f, center = Offset(8f, y + 2f))
                            drawRoundRect(lineColor, Offset(22f, y), Size(size.width * 0.72f, 4f), CornerRadius(2f, 2f))
                        }
                    }
                    2 -> {
                        val p = Path().apply {
                            moveTo(size.width * 0.22f, size.height * 0.72f)
                            cubicTo(
                                size.width * 0.15f, size.height * 0.10f,
                                size.width * 0.65f, size.height * 0.15f,
                                size.width * 0.68f, size.height * 0.56f
                            )
                        }
                        drawPath(p, color = c.textSecondary.copy(alpha = 0.65f), style = Stroke(width = 3.2f, cap = StrokeCap.Round))
                        drawCircle(accentColor, radius = 6f, center = Offset(size.width * 0.22f, size.height * 0.72f))
                        drawCircle(accentColor, radius = 6f, center = Offset(size.width * 0.50f, size.height * 0.25f))
                        drawCircle(accentColor, radius = 6f, center = Offset(size.width * 0.68f, size.height * 0.56f))
                    }
                    else -> {
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.42f
                        drawLine(c.textSecondary.copy(alpha = 0.5f), Offset(cx, cy), Offset(cx, size.height * 0.88f), strokeWidth = 2.6f)
                        for (angle in 0 until 5) {
                            val rad = Math.toRadians(angle * 72.0)
                            val px = cx + (Math.cos(rad) * 14f).toFloat()
                            val py = cy + (Math.sin(rad) * 14f).toFloat()
                            drawCircle(c.textSecondary.copy(alpha = 0.4f), radius = 9f, center = Offset(px, py), style = Stroke(2f))
                        }
                        drawCircle(accentColor, radius = 5f, center = Offset(cx, cy))
                    }
                }
            }

            // Bottom title + metadata
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = note.previewHint,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                        color = c.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${note.pages.size} pg${if (note.pages.size > 1) "s" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary
                    )
                }
            }
        }
    }
}
