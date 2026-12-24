package com.minevera.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/** Utilidades para guardar las fotos de los alimentos en el almacenamiento privado de la app. */
object Imagenes {

    private const val MAX_LADO = 1080
    private const val CALIDAD_JPEG = 86

    /** Fotos definitivas: filesDir/fotos */
    fun carpetaFotos(context: Context): File = File(context.filesDir, "fotos").apply { mkdirs() }

    /** Fotos temporales mientras se rellena el formulario: cacheDir/fotos_tmp */
    fun carpetaTemporal(context: Context): File = File(context.cacheDir, "fotos_tmp").apply { mkdirs() }

    fun nuevoArchivoTemporal(context: Context): File =
        File(carpetaTemporal(context), "borrador_${UUID.randomUUID()}.jpg")

    fun nuevoNombreFoto(): String = "foto_${UUID.randomUUID()}.jpg"

    /**
     * Lee la imagen de [uri], corrige la orientación EXIF, la reduce (máximo 1080 px de lado)
     * y la guarda como JPEG en [destino].
     */
    suspend fun procesar(context: Context, uri: Uri, destino: File): Boolean = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver

            val soloLimites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, soloLimites) }
            if (soloLimites.outWidth <= 0 || soloLimites.outHeight <= 0) return@withContext false

            val opciones = BitmapFactory.Options().apply {
                inSampleSize = calcularInSampleSize(soloLimites.outWidth, soloLimites.outHeight, MAX_LADO)
            }
            val original = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opciones) }
                ?: return@withContext false

            val orientacion = try {
                resolver.openInputStream(uri)?.use {
                    ExifInterface(it).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            } catch (_: Exception) {
                ExifInterface.ORIENTATION_NORMAL
            }

            val matriz = Matrix()
            when (orientacion) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matriz.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matriz.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matriz.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matriz.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matriz.postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matriz.postRotate(90f)
                    matriz.postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matriz.postRotate(270f)
                    matriz.postScale(-1f, 1f)
                }
            }
            val rotado = if (!matriz.isIdentity) {
                Bitmap.createBitmap(original, 0, 0, original.width, original.height, matriz, true)
            } else {
                original
            }

            val escala = minOf(1f, MAX_LADO.toFloat() / maxOf(rotado.width, rotado.height))
            val final = if (escala < 1f) {
                Bitmap.createScaledBitmap(
                    rotado,
                    (rotado.width * escala).toInt().coerceAtLeast(1),
                    (rotado.height * escala).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                rotado
            }

            destino.parentFile?.mkdirs()
            val ok = FileOutputStream(destino).use { salida ->
                final.compress(Bitmap.CompressFormat.JPEG, CALIDAD_JPEG, salida)
            }

            if (final !== rotado) final.recycle()
            if (rotado !== original) rotado.recycle()
            original.recycle()
            ok
        } catch (_: Exception) {
            false
        } catch (_: OutOfMemoryError) {
            false
        }
    }

    private fun calcularInSampleSize(ancho: Int, alto: Int, maxLado: Int): Int {
        var muestra = 1
        var w = ancho
        var h = alto
        while (w / 2 >= maxLado && h / 2 >= maxLado) {
            w /= 2
            h /= 2
            muestra *= 2
        }
        return muestra
    }

    /** Mueve una foto temporal ya procesada a la carpeta definitiva con el nombre indicado. */
    fun guardarDefinitiva(context: Context, origen: File, nombreDestino: String): String? = try {
        val destino = File(carpetaFotos(context), nombreDestino)
        origen.copyTo(destino, overwrite = true)
        origen.delete()
        destino.name
    } catch (_: Exception) {
        null
    }
}
