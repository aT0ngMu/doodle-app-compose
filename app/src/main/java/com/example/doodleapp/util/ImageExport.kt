package com.example.doodleapp.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toSize
import com.example.doodleapp.BrushStroke
import com.example.doodleapp.ui.drawStroke
import java.io.IOException

/**
 * Renders [strokes] into a bitmap with a white background. Strokes go on a transparent layer
 * first so the eraser (BlendMode.Clear) cannot punch holes through the white page.
 */
fun renderDoodle(strokes: List<BrushStroke>, size: IntSize, density: Density): ImageBitmap {
    val layer = ImageBitmap(size.width, size.height)
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(layer), size.toSize()) {
        strokes.forEach { drawStroke(it) }
    }
    val page = ImageBitmap(size.width, size.height)
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(page), size.toSize()) {
        drawRect(Color.White)
        drawImage(layer)
    }
    return page
}

/** Saves [image] as a PNG in Pictures/Doodles (visible in the gallery). Returns true on success. */
fun saveToGallery(context: Context, image: ImageBitmap, displayName: String): Boolean {
    val resolver = context.contentResolver
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "$displayName.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Doodles")
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
    return try {
        resolver.openOutputStream(uri)?.use { out ->
            image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, out)
        } ?: throw IOException("Could not open output stream")
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        true
    } catch (e: IOException) {
        resolver.delete(uri, null, null) // don't leave a half-written file behind
        false
    }
}
