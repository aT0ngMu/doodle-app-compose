package com.example.doodleapp

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DoodleViewModelTest {

    private fun DoodleViewModel.drawStroke(first: Offset, vararg rest: Pair<Float, Float>) {
        beginStroke(first, pxPerDp = 2f)
        rest.forEach { (x, y) -> extendStroke(Offset(x, y)) }
        endStroke()
    }

    @Test
    fun stroke_usesCurrentBrushSettings() {
        val vm = DoodleViewModel()
        vm.selectColor(Color.Red)
        vm.setBrushSize(10f)
        vm.drawStroke(Offset(0f, 0f), 5f to 5f)

        val stroke = vm.strokes.single()
        assertEquals(Color.Red, stroke.color)
        assertEquals(20f, stroke.widthPx, 0.001f) // 10dp * 2 px/dp
        assertEquals(2, stroke.points.size)
        assertFalse(stroke.isEraser)
    }

    @Test
    fun changingSettingsDoesNotAffectExistingStrokes() {
        val vm = DoodleViewModel()
        vm.selectColor(Color.Red)
        vm.drawStroke(Offset(0f, 0f), 1f to 1f)
        vm.selectColor(Color.Blue)

        assertEquals(Color.Red, vm.strokes.single().color)
    }

    @Test
    fun eraserStrokesAreMarked_andPickingAColorSwitchesBackToBrush() {
        val vm = DoodleViewModel()
        vm.selectTool(Tool.Eraser)
        vm.drawStroke(Offset(0f, 0f))
        assertTrue(vm.strokes.single().isEraser)

        vm.selectColor(Color.Green)
        assertEquals(Tool.Brush, vm.tool)
    }

    @Test
    fun brushSizeIsClamped() {
        val vm = DoodleViewModel()
        vm.setBrushSize(1000f)
        assertEquals(DoodleViewModel.MAX_BRUSH_SIZE_DP, vm.brushSizeDp, 0.001f)
        vm.setBrushSize(-5f)
        assertEquals(DoodleViewModel.MIN_BRUSH_SIZE_DP, vm.brushSizeDp, 0.001f)
    }

    @Test
    fun undoAndRedoMoveStrokesBetweenStacks() {
        val vm = DoodleViewModel()
        vm.drawStroke(Offset(0f, 0f), 1f to 1f)
        vm.drawStroke(Offset(2f, 2f), 3f to 3f)

        vm.undo()
        assertEquals(1, vm.strokes.size)
        assertTrue(vm.canRedo)

        vm.redo()
        assertEquals(2, vm.strokes.size)
        assertFalse(vm.canRedo)
    }

    @Test
    fun drawingAfterUndoDiscardsRedoHistory() {
        val vm = DoodleViewModel()
        vm.drawStroke(Offset(0f, 0f), 1f to 1f)
        vm.undo()
        vm.drawStroke(Offset(4f, 4f), 5f to 5f)

        assertFalse(vm.canRedo)
    }

    @Test
    fun clearRemovesEverything() {
        val vm = DoodleViewModel()
        vm.drawStroke(Offset(0f, 0f), 1f to 1f)
        vm.undo()
        vm.drawStroke(Offset(2f, 2f), 3f to 3f)
        vm.beginStroke(Offset(9f, 9f), pxPerDp = 1f) // clear mid-stroke

        vm.clear()

        assertTrue(vm.strokes.isEmpty())
        assertNull(vm.activeStroke)
        assertFalse(vm.canUndo)
        assertFalse(vm.canRedo)
        assertTrue(vm.isEmpty)
    }
}
