package com.feliapp.data.repositories

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.storage.storage
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProductImageRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val storageRef = Firebase.storage.reference

    suspend fun processAndUploadProductImage(
        productId: String,
        originalBitmap: Bitmap,
    ): Result<String> {
        return try {
            val transparentBitmap = removeBackground(originalBitmap)
            val webpBytes = compressToWebP(transparentBitmap)
            val cleanId = productId.trim().replace("/", "_")
            val imageRef = storageRef.child("products/$cleanId.webp")

            imageRef.putBytes(webpBytes).await()
            val downloadUrl = imageRef.downloadUrl.await().toString()
            Result.success(downloadUrl)
        } catch (e: Exception) {
            Log.e("ProductImageRepo", "Error al procesar/subir imagen de producto", e)
            Result.failure(e)
        }
    }

    private suspend fun removeBackground(inputBitmap: Bitmap): Bitmap {
        return try {
            val options = SubjectSegmenterOptions.Builder()
                .enableForegroundBitmap()
                .build()

            val segmenter = SubjectSegmentation.getClient(options)
            val image = InputImage.fromBitmap(inputBitmap, 0)
            val result = segmenter.process(image).await()

            val foregroundBitmap = result.foregroundBitmap
            if (foregroundBitmap != null) {
                foregroundBitmap
            } else {
                Log.w("ProductImageRepo", "ML Kit no detectó sujeto en la imagen, usando original")
                inputBitmap
            }
        } catch (e: Exception) {
            Log.w("ProductImageRepo", "Fallback: no se pudo remover fondo con ML Kit", e)
            inputBitmap
        }
    }

    private fun compressToWebP(bitmap: Bitmap, quality: Int = 85): ByteArray {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, quality, stream)
        return stream.toByteArray()
    }

    suspend fun deleteProductImage(productId: String): Boolean {
        return try {
            val cleanId = productId.trim().replace("/", "_")
            val imageRef = storageRef.child("products/$cleanId.webp")
            imageRef.delete().await()
            true
        } catch (e: Exception) {
            Log.e("ProductImageRepo", "Error al eliminar imagen de producto", e)
            false
        }
    }
}
