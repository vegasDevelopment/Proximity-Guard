package com.example.proximityguard

import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions

/**
 * Yuzun ekrandaki (goruntudeki) piksel genisligine bakarak yaklasik mesafeyi
 * santimetre cinsinden tahmin eder.
 *
 * Formul (pinhole kamera modeli):
 *   distance_cm = (REAL_FACE_WIDTH_CM * FOCAL_LENGTH_PX) / face_width_in_pixels
 *
 * FOCAL_LENGTH_PX kalibrasyon gerektirir: telefonunuzu bilinen bir mesafede
 * (orn. 30cm) tutup logcat'teki "measuredFaceWidthPx" degerini okuyup
 * FOCAL_LENGTH_PX = (REAL_FACE_WIDTH_CM * bilinenMesafeCm) / measuredFaceWidthPx
 * ile hesaplayip asagidaki sabiti guncelleyin. Varsayilan deger ortalama bir
 * telefon on kamerasi icin kabaca ayarlanmis bir baslangic degeridir.
 */
class FaceDistanceAnalyzer(
    private val onResult: (distanceCm: Float?) -> Unit
) : ImageAnalysis.Analyzer {

    companion object {
        private const val REAL_FACE_WIDTH_CM = 14f
        private const val FOCAL_LENGTH_PX = 550f
    }

    private val detector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .build()
    )

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }

        val inputImage = InputImage.fromMediaImage(
            mediaImage,
            imageProxy.imageInfo.rotationDegrees
        )

        detector.process(inputImage)
            .addOnSuccessListener { faces ->
                if (faces.isNotEmpty()) {
                    val face = faces.maxByOrNull { it.boundingBox.width() }
                    val widthPx = face?.boundingBox?.width()?.toFloat()
                    if (widthPx != null && widthPx > 0f) {
                        val distanceCm = (REAL_FACE_WIDTH_CM * FOCAL_LENGTH_PX) / widthPx
                        onResult(distanceCm)
                    } else {
                        onResult(null)
                    }
                } else {
                    onResult(null)
                }
            }
            .addOnFailureListener {
                onResult(null)
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    }
}
