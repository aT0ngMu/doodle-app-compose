package com.example.doodleapp.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.onSizeChanged
import com.example.doodleapp.BrushStroke
import com.example.doodleapp.DoodleViewModel
import com.example.doodleapp.R

/**
 * The drawing surface. Touch input is turned into strokes in the [viewModel]; the canvas simply
 * redraws whatever is in its state, so no manual invalidation is ever needed.
 */
@Composable
fun DrawingCanvas(
    viewModel: DoodleViewModel,
    onSizeChanged: (IntSize) -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.drawing_canvas)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White) // the "paper"; the eraser reveals this
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .semantics { contentDescription = description }
                .onSizeChanged(onSizeChanged)
                // Offscreen layer so the eraser's BlendMode.Clear only removes ink, not the paper.
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .pointerInput(viewModel) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        viewModel.beginStroke(down.position, density)
                        down.consume()
                        // Follows the same finger until it lifts (or the gesture is cancelled).
                        drag(down.id) { change ->
                            viewModel.extendStroke(change.position)
                            change.consume()
                        }
                        viewModel.endStroke()
                    }
                },
        ) {
            viewModel.strokes.forEach { drawStroke(it) }
            viewModel.activeStroke?.let { drawStroke(it) }
        }
    }
}

/** Draws one stroke. Also used by the PNG exporter so the saved image matches the screen. */
fun DrawScope.drawStroke(stroke: BrushStroke) {
    val blendMode = if (stroke.isEraser) BlendMode.Clear else BlendMode.SrcOver
    val single = stroke.points.singleOrNull()
    if (single != null) {
        // A tap with no movement: draw a dot instead of an (invisible) zero-length path.
        drawCircle(stroke.color, radius = stroke.widthPx / 2f, center = single, blendMode = blendMode)
    } else {
        drawPath(
            path = stroke.path,
            color = stroke.color,
            style = Stroke(width = stroke.widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round),
            blendMode = blendMode,
        )
    }
}
