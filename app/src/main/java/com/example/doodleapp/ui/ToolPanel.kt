package com.example.doodleapp.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.doodleapp.DoodleViewModel
import com.example.doodleapp.R
import com.example.doodleapp.Tool

/**
 * The tool panel: tool choice, undo/redo/save/clear, brush size and colour palette.
 * Stateless — everything comes in as parameters and goes out as callbacks.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolPanel(
    tool: Tool,
    brushColor: Color,
    brushSizeDp: Float,
    canUndo: Boolean,
    canRedo: Boolean,
    canClear: Boolean,
    onToolChange: (Tool) -> Unit,
    onColorChange: (Color) -> Unit,
    onSizeChange: (Float) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSave: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Tools and actions
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = tool == Tool.Brush,
                    onClick = { onToolChange(Tool.Brush) },
                    label = { Text(stringResource(R.string.tool_brush)) },
                )
                FilterChip(
                    selected = tool == Tool.Eraser,
                    onClick = { onToolChange(Tool.Eraser) },
                    label = { Text(stringResource(R.string.tool_eraser)) },
                )
                OutlinedButton(onClick = onUndo, enabled = canUndo) {
                    Text(stringResource(R.string.action_undo))
                }
                OutlinedButton(onClick = onRedo, enabled = canRedo) {
                    Text(stringResource(R.string.action_redo))
                }
                Button(onClick = onSave) { Text(stringResource(R.string.action_save)) }
                OutlinedButton(
                    onClick = onClear,
                    enabled = canClear,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = if (canClear) 1f else 0.3f)),
                ) {
                    Text(stringResource(R.string.action_clear))
                }
            }

            // Brush size, with a live preview of the brush
            Column {
                Text(
                    text = stringResource(R.string.brush_size_label, brushSizeDp.toInt()),
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Slider(
                        value = brushSizeDp,
                        onValueChange = onSizeChange,
                        valueRange = DoodleViewModel.MIN_BRUSH_SIZE_DP..DoodleViewModel.MAX_BRUSH_SIZE_DP,
                        modifier = Modifier.weight(1f),
                    )
                    BrushPreview(tool, brushColor, brushSizeDp, Modifier.padding(start = 12.dp))
                }
            }

            // Colour palette
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DoodleViewModel.Palette.forEachIndexed { index, color ->
                    ColorSwatch(
                        color = color,
                        // While erasing, no colour is "active".
                        selected = tool == Tool.Brush && color == brushColor,
                        description = stringResource(R.string.color_swatch, index + 1),
                        onClick = { onColorChange(color) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorSwatch(
    color: Color,
    selected: Boolean,
    description: String,
    onClick: () -> Unit,
) {
    val ringColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(color)
            .border(if (selected) 4.dp else 1.dp, ringColor, CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description },
    )
}

/** A fixed 56dp slot showing a dot as big as the current brush (outlined when erasing). */
@Composable
private fun BrushPreview(tool: Tool, color: Color, sizeDp: Float, modifier: Modifier = Modifier) {
    Box(modifier = modifier.size(56.dp), contentAlignment = Alignment.Center) {
        val dot = Modifier.size(sizeDp.dp).clip(CircleShape)
        if (tool == Tool.Eraser) {
            Box(dot.border(2.dp, MaterialTheme.colorScheme.outline, CircleShape))
        } else {
            Box(dot.background(color))
        }
    }
}
