package com.example.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.example.domain.ocr.OcrDocumentSnapshot
import com.example.domain.ocr.OcrRect
import com.example.domain.ocr.OcrTextBlock
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.math.max

sealed interface ImageDecodeResult {
    data class Success(
        val bitmap: Bitmap,
        val appliedRotationDegrees: Int,
    ) : ImageDecodeResult

    data class Error(val message: String) : ImageDecodeResult
}

sealed interface OcrReadResult {
    data class Success(val snapshot: OcrDocumentSnapshot) : OcrReadResult
    data object NoText : OcrReadResult
    data class Error(val message: String) : OcrReadResult
}

/**
 * Fully on-device image loader & ML Kit Text Recognition wrapper.
 * - Reads images solely from temporary ContentResolver streams (no storage permissions).
 * - Never uploads images to any server and never writes images to app storage.
 * - Respects EXIF orientation and supports manual 90-degree rotation adjustments.
 */
object OnDeviceOcrEngine {

    private const val MAX_BITMAP_DIMENSION = 1920

    suspend fun loadBitmapInMemory(
        context: Context,
        uri: Uri,
        extraRotationDegrees: Int = 0,
    ): ImageDecodeResult = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver

            // 1. Read EXIF orientation
            val exifOrientation = resolver.openInputStream(uri)?.use { stream ->
                runCatching {
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL,
                    )
                }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
            } ?: return@withContext ImageDecodeResult.Error("Không mở được ảnh đã chọn.")

            // 2. Read bounds first to downsample safely
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
                return@withContext ImageDecodeResult.Error("Định dạng ảnh không hợp lệ hoặc ảnh bị hỏng.")
            }

            var sampleSize = 1
            val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
            // BitmapFactory samples by integer factors. Keep the largest decoded size that
            // stays near the OCR target instead of stepping down one power of two too far
            // (for example, 2464px screenshots used to become only 1232px wide).
            while (maxDim / (sampleSize * 2) >= MAX_BITMAP_DIMENSION) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val rawBitmap = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext ImageDecodeResult.Error("Không thể giải mã nội dung ảnh.")

            val exifDegrees = when (exifOrientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
            val totalRotation = ((exifDegrees + extraRotationDegrees) % 360 + 360) % 360
            val flipHorizontal = exifOrientation == ExifInterface.ORIENTATION_FLIP_HORIZONTAL ||
                exifOrientation == ExifInterface.ORIENTATION_FLIP_VERTICAL

            val matrix = Matrix().apply {
                if (flipHorizontal) {
                    if (exifOrientation == ExifInterface.ORIENTATION_FLIP_HORIZONTAL) postScale(-1f, 1f)
                    else postScale(1f, -1f)
                }
                if (totalRotation != 0) postRotate(totalRotation.toFloat())
            }

            val transformed = if (totalRotation != 0 || flipHorizontal) {
                Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true).also {
                    if (it != rawBitmap) rawBitmap.recycle()
                }
            } else {
                rawBitmap
            }

            ImageDecodeResult.Success(bitmap = transformed, appliedRotationDegrees = totalRotation)
        } catch (_: OutOfMemoryError) {
            ImageDecodeResult.Error("Ảnh quá lớn để xử lý trong bộ nhớ thiết bị.")
        } catch (_: SecurityException) {
            ImageDecodeResult.Error("Không có quyền đọc ảnh đã chọn. Hãy chọn lại qua trình chọn ảnh.")
        } catch (e: Exception) {
            ImageDecodeResult.Error("Lỗi đọc ảnh: ${e.localizedMessage ?: "không xác định"}")
        }
    }

    suspend fun recognizeTextOnDevice(
        bitmap: Bitmap,
        sourceRotationDegrees: Int,
    ): OcrReadResult {
        val image = InputImage.fromBitmap(bitmap, 0)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return try {
            val result = suspendCancellableCoroutine<OcrReadResult> { cont ->
                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        val width = bitmap.width
                        val wideBlockThreshold = (width * 0.28f).toInt()
                        val blocks = mutableListOf<OcrTextBlock>()

                        visionText.textBlocks.forEach { block ->
                            val rect = block.boundingBox
                            if (rect != null && rect.width() > wideBlockThreshold && block.lines.size > 1) {
                                // Split overly wide blocks so adjacent columns stay separated.
                                block.lines.forEach { line ->
                                    val lr = line.boundingBox ?: return@forEach
                                    val txt = line.text.trim()
                                    if (txt.isNotEmpty()) {
                                        blocks.add(
                                            OcrTextBlock(
                                                text = txt,
                                                bounds = OcrRect(lr.left, lr.top, lr.right, lr.bottom),
                                            ),
                                        )
                                    }
                                }
                            } else if (rect != null) {
                                val txt = block.text.trim()
                                if (txt.isNotEmpty()) {
                                    blocks.add(
                                        OcrTextBlock(
                                            text = txt,
                                            bounds = OcrRect(rect.left, rect.top, rect.right, rect.bottom),
                                        ),
                                    )
                                }
                            }
                        }

                        if (blocks.isEmpty()) {
                            cont.resume(OcrReadResult.NoText)
                        } else {
                            cont.resume(
                                OcrReadResult.Success(
                                    OcrDocumentSnapshot(
                                        imageWidth = bitmap.width,
                                        imageHeight = bitmap.height,
                                        blocks = blocks,
                                        sourceRotationDegrees = sourceRotationDegrees,
                                        isIllustrativeDemo = false,
                                    ),
                                ),
                            )
                        }
                    }
                    .addOnFailureListener { e ->
                        cont.resume(
                            OcrReadResult.Error(
                                "ML Kit không đọc được chữ trên ảnh: ${e.localizedMessage ?: "lỗi không xác định"}",
                            ),
                        )
                    }
            }
            if (result is OcrReadResult.Success) {
                val (horizontalGridLines, verticalGridLines) = withContext(Dispatchers.Default) {
                    detectGridLines(bitmap)
                }
                result.copy(
                    snapshot = result.snapshot.copy(
                        horizontalGridLines = horizontalGridLines,
                        verticalGridLines = verticalGridLines,
                    ),
                )
            } else {
                result
            }
        } finally {
            recognizer.close()
        }
    }

    /** Finds long, high-contrast separators without retaining or uploading image pixels. */
    private fun detectGridLines(bitmap: Bitmap): Pair<List<Int>, List<Int>> {
        fun scan(positionCount: Int, sampleCount: Int, horizontal: Boolean): List<Int> {
            val crossCount = if (horizontal) bitmap.width else bitmap.height
            val sampleTotal = minOf(sampleCount, crossCount)
            if (positionCount < 2 || sampleTotal < 2) return emptyList()
            val candidates = mutableListOf<Pair<Int, Int>>()
            for (position in 0 until positionCount - 1) {
                var changed = 0
                for (sample in 0 until sampleTotal) {
                    val cross = (sample.toLong() * (crossCount - 1) / (sampleTotal - 1)).toInt()
                    val first = if (horizontal) bitmap.getPixel(cross, position) else bitmap.getPixel(position, cross)
                    val second = if (horizontal) bitmap.getPixel(cross, position + 1) else bitmap.getPixel(position + 1, cross)
                    val delta = maxOf(
                        kotlin.math.abs(android.graphics.Color.red(first) - android.graphics.Color.red(second)),
                        kotlin.math.abs(android.graphics.Color.green(first) - android.graphics.Color.green(second)),
                        kotlin.math.abs(android.graphics.Color.blue(first) - android.graphics.Color.blue(second)),
                    )
                    if (delta >= 38) changed++
                }
                val score = changed * 100 / sampleTotal
                if (score >= 34) candidates.add(position to score)
            }

            val lines = mutableListOf<Pair<Int, Int>>()
            candidates.forEach { candidate ->
                val previous = lines.lastOrNull()
                if (previous != null && candidate.first - previous.first <= 3) {
                    if (candidate.second > previous.second) lines[lines.lastIndex] = candidate
                } else {
                    lines.add(candidate)
                }
            }
            return lines.map { it.first }
        }

        return scan(bitmap.height, 192, horizontal = true) to
            scan(bitmap.width, 192, horizontal = false)
    }
}
