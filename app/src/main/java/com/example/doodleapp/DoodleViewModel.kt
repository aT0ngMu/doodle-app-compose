package com.example.doodleapp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.lifecycle.ViewModel

/** The two drawing tools. The eraser removes ink instead of painting white. */
enum class Tool { Brush, Eraser }

/**
 * One finished (or in-progress) stroke. Immutable: extending a stroke produces a new instance,
 * which is what lets Compose observe changes through plain state.
 *
 * @param widthPx stroke width in pixels (converted from dp when the stroke starts, so the
 *                brush looks the same size on every screen density).
 */
data class BrushStroke(
    val points: List<Offset>,
    val color: Color,
    val widthPx: Float,
    val isEraser: Boolean,
) {
    /** Smoothed path, built lazily and cached so finished strokes are cheap to redraw. */
    val path: Path by lazy(LazyThreadSafetyMode.NONE) { smoothPath(points) }

    operator fun plus(point: Offset) = copy(points = points + point)
}

/** Joins [points] with quadratic curves through their midpoints, which removes the polyline look. */
private fun smoothPath(points: List<Offset>): Path = Path().apply {
    if (points.isEmpty()) return@apply
    moveTo(points.first().x, points.first().y)
    for (i in 1 until points.size) {
        val prev = points[i - 1]
        val cur = points[i]
        quadraticTo(prev.x, prev.y, (prev.x + cur.x) / 2f, (prev.y + cur.y) / 2f)
    }
    lineTo(points.last().x, points.last().y)
}

/**
 * Holds everything the UI needs: brush settings and the recorded strokes. Living in a
 * [ViewModel] means the drawing survives screen rotation.
 */
class DoodleViewModel : ViewModel() {

    // ---- Brush settings (edited by the tool panel, read by the canvas) ----
    var brushColor by mutableStateOf(Palette.first())
        private set
    var brushSizeDp by mutableFloatStateOf(DEFAULT_BRUSH_SIZE_DP)
        private set
    var tool by mutableStateOf(Tool.Brush)
        private set

    // ---- Drawing state ----
    /** Committed strokes, oldest first. Observable: the canvas redraws whenever this changes. */
    val strokes = mutableStateListOf<BrushStroke>()
    private val undone = mutableStateListOf<BrushStroke>()

    /** The stroke currently under the finger, or null when nothing is being drawn. */
    var activeStroke by mutableStateOf<BrushStroke?>(null)
        private set

    val canUndo: Boolean get() = strokes.isNotEmpty()
    val canRedo: Boolean get() = undone.isNotEmpty()
    val isEmpty: Boolean get() = strokes.isEmpty() && activeStroke == null

    // ---- Tool panel actions ----
    fun selectColor(color: Color) {
        brushColor = color
        tool = Tool.Brush // picking a colour implies you want to paint with it
    }

    fun selectTool(newTool: Tool) {
        tool = newTool
    }

    fun setBrushSize(sizeDp: Float) {
        brushSizeDp = sizeDp.coerceIn(MIN_BRUSH_SIZE_DP, MAX_BRUSH_SIZE_DP)
    }

    fun undo() {
        if (strokes.isNotEmpty()) undone.add(strokes.removeAt(strokes.lastIndex))
    }

    fun redo() {
        if (undone.isNotEmpty()) strokes.add(undone.removeAt(undone.lastIndex))
    }

    fun clear() {
        strokes.clear()
        undone.clear()
        activeStroke = null
    }

    // ---- Canvas gestures ----
    /** Starts a stroke using the current brush settings. [pxPerDp] is the screen density. */
    fun beginStroke(start: Offset, pxPerDp: Float) {
        activeStroke = BrushStroke(
            points = listOf(start),
            color = brushColor,
            widthPx = brushSizeDp * pxPerDp,
            isEraser = tool == Tool.Eraser,
        )
    }

    fun extendStroke(point: Offset) {
        activeStroke = activeStroke?.plus(point)
    }

    fun endStroke() {
        activeStroke?.let {
            strokes.add(it)
            undone.clear() // a new stroke invalidates the redo history
        }
        activeStroke = null
    }

    companion object {
        const val MIN_BRUSH_SIZE_DP = 2f
        const val MAX_BRUSH_SIZE_DP = 48f
        const val DEFAULT_BRUSH_SIZE_DP = 12f

        val Palette = listOf(
            Color(0xFF212121), // black
            Color(0xFF9E9E9E), // grey
            Color(0xFF795548), // brown
            Color(0xFFE53935), // red
            Color(0xFFFB8C00), // orange
            Color(0xFFFDD835), // yellow
            Color(0xFF43A047), // green
            Color(0xFF00ACC1), // teal
            Color(0xFF1E88E5), // blue
            Color(0xFF5E35B1), // purple
            Color(0xFFD81B60), // pink
        )
    }
}
