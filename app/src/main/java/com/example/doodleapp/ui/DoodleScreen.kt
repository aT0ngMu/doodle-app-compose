package com.example.doodleapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.doodleapp.DoodleViewModel
import com.example.doodleapp.R
import com.example.doodleapp.util.renderDoodle
import com.example.doodleapp.util.saveToGallery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The single screen: tool panel + canvas. In portrait the panel sits above the canvas; in
 * landscape (and on wide tablets) it moves to a column on the left.
 */
@Composable
fun DoodleScreen(viewModel: DoodleViewModel = viewModel()) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val snackbarHost = remember { SnackbarHostState() }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var confirmClear by remember { mutableStateOf(false) }

    val savedOk = stringResource(R.string.saved_ok)
    val saveFailed = stringResource(R.string.save_failed)
    val nothingToSave = stringResource(R.string.nothing_to_save)

    fun save() {
        if (viewModel.isEmpty || canvasSize == IntSize.Zero) {
            scope.launch { snackbarHost.showSnackbar(nothingToSave) }
            return
        }
        val snapshot = viewModel.strokes.toList() // copy now; rendering happens off the main thread
        val size = canvasSize
        scope.launch {
            val name = "doodle_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val ok = withContext(Dispatchers.IO) {
                saveToGallery(context, renderDoodle(snapshot, size, density), name)
            }
            snackbarHost.showSnackbar(if (ok) savedOk else saveFailed)
        }
    }

    val panel: @Composable (Modifier) -> Unit = { modifier ->
        ToolPanel(
            tool = viewModel.tool,
            brushColor = viewModel.brushColor,
            brushSizeDp = viewModel.brushSizeDp,
            canUndo = viewModel.canUndo,
            canRedo = viewModel.canRedo,
            canClear = !viewModel.isEmpty,
            onToolChange = viewModel::selectTool,
            onColorChange = viewModel::selectColor,
            onSizeChange = viewModel::setBrushSize,
            onUndo = viewModel::undo,
            onRedo = viewModel::redo,
            onSave = ::save,
            onClear = { confirmClear = true },
            modifier = modifier,
        )
    }
    val canvas: @Composable (Modifier) -> Unit = { modifier ->
        DrawingCanvas(viewModel, onSizeChanged = { canvasSize = it }, modifier = modifier)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHost) },
    ) { innerPadding ->
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .safeDrawingPadding()
                .padding(12.dp),
        ) {
            if (maxWidth > maxHeight) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    panel(Modifier.width(340.dp).fillMaxHeight().verticalScroll(rememberScrollState()))
                    canvas(Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    panel(Modifier.fillMaxWidth())
                    canvas(Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.clear_title)) },
            text = { Text(stringResource(R.string.clear_message)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clear()
                    confirmClear = false
                }) { Text(stringResource(R.string.clear_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(stringResource(R.string.clear_cancel))
                }
            },
        )
    }
}
