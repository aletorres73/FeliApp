package com.feliapp.ui.screens.flyers

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.provider.MediaStore
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.Density
import androidx.core.content.FileProvider
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.feliapp.domain.model.product.Product
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object FlyerExporter {

    suspend fun preloadProductImages(
        context: Context,
        products: List<Product>
    ): Map<String, ImageBitmap> = withContext(Dispatchers.IO) {
        val imageLoader = context.imageLoader
        val result = mutableMapOf<String, ImageBitmap>()
        products.forEach { product ->
            val url = product.imageUrl
            if (!url.isNullOrBlank() && !result.containsKey(url)) {
                try {
                    val request = ImageRequest.Builder(context)
                        .data(url)
                        .allowHardware(false)
                        .build()
                    val response = imageLoader.execute(request)
                    if (response is SuccessResult) {
                        val drawable = response.drawable
                        val bitmap = if (drawable is BitmapDrawable) {
                            drawable.bitmap
                        } else {
                            val w = drawable.intrinsicWidth.coerceAtLeast(1)
                            val h = drawable.intrinsicHeight.coerceAtLeast(1)
                            val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            val c = Canvas(b)
                            drawable.setBounds(0, 0, c.width, c.height)
                            drawable.draw(c)
                            b
                        }
                        result[url] = bitmap.asImageBitmap()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
        result
    }

    fun generateFlyerBitmap(
        context: Context,
        widthPx: Int = 1080,
        heightPx: Int = 1920,
        targetWidthDp: Float = 340f,
        content: @Composable () -> Unit
    ): Bitmap {
        val activity = context.findActivity()
        val rootViewGroup = activity?.window?.decorView as? ViewGroup
        val targetDensity = widthPx / targetWidthDp

        val composeView = ComposeView(context).apply {
            if (activity is LifecycleOwner) {
                setViewTreeLifecycleOwner(activity)
            }
            if (activity is SavedStateRegistryOwner) {
                setViewTreeSavedStateRegistryOwner(activity)
            }
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                CompositionLocalProvider(
                    LocalDensity provides Density(density = targetDensity, fontScale = 1f)
                ) {
                    content()
                }
            }
        }

        rootViewGroup?.addView(composeView, ViewGroup.LayoutParams(widthPx, heightPx))

        return try {
            composeView.measure(
                View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY)
            )
            composeView.layout(0, 0, widthPx, heightPx)

            val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            composeView.draw(canvas)
            bitmap
        } finally {
            rootViewGroup?.removeView(composeView)
        }
    }

    fun shareFlyer(
        context: Context,
        bitmap: Bitmap,
        shareTitle: String = "Compartir Flyer de Oferta"
    ) {
        shareFlyers(context, listOf(bitmap), shareTitle)
    }

    fun shareFlyers(
        context: Context,
        bitmaps: List<Bitmap>,
        shareTitle: String = "Compartir Flyer de Oferta"
    ) {
        if (bitmaps.isEmpty()) return

        val files = bitmaps.mapNotNull { saveBitmapToCache(context, it) }
        if (files.isEmpty()) return

        val authority = "${context.packageName}.fileprovider"
        val uris = files.map { FileProvider.getUriForFile(context, authority, it) }

        val shareIntent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "image/jpeg"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

        val chooser = Intent.createChooser(shareIntent, shareTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun saveBitmapToCache(context: Context, bitmap: Bitmap): File? {
        return try {
            val cacheDir = File(context.cacheDir, "flyers").apply { if (!exists()) mkdirs() }
            val file = File(cacheDir, "flyer_${System.currentTimeMillis()}.jpg")
            val outputStream = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, outputStream)
            outputStream.flush()
            outputStream.close()
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun saveToGallery(
        context: Context,
        bitmap: Bitmap,
        pageIndex: Int = 1,
        totalPages: Int = 1
    ): Boolean {
        return try {
            val suffix = if (totalPages > 1) "_pag_$pageIndex" else ""
            val filename = "Flyer_FeliApp_${System.currentTimeMillis()}$suffix.jpg"
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/FeliApp/Flyers")
                }
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
                }
                true
            } else false
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun Context.findActivity(): Activity? {
        var ctx = this
        while (ctx is ContextWrapper) {
            if (ctx is Activity) return ctx
            ctx = ctx.baseContext
        }
        return null
    }
}
