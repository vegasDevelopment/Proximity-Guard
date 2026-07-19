package com.example.proximityguard

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import java.util.concurrent.Executors

/**
 * Arka planda calisan, on kamerayi surekli analiz eden ve kullanici ekrana
 * cok yaklastiginda diger tum uygulamalarin ustunde uyari gosteren servis.
 * Kullanici yeterince uzaklasana kadar uyari ekranda kalir.
 */
class ProximityService : LifecycleService() {

    private lateinit var overlayManager: OverlayManager
    private var cameraProvider: ProcessCameraProvider? = null
    private val cameraExecutor = Executors.newSingleThreadExecutor()

    private var minDistanceCm: Int = 40
    private var isWarningShown = false

    override fun onCreate() {
        super.onCreate()
        overlayManager = OverlayManager(this)
        createNotificationChannel()
    }

    @SuppressLint("MissingPermission")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)

        minDistanceCm = intent?.getIntExtra("min_distance_cm", 40) ?: 40

        startForeground(NOTIFICATION_ID, buildNotification())
        startCamera()

        return START_STICKY
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            cameraProvider = cameraProviderFuture.get()

            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            analysis.setAnalyzer(cameraExecutor, FaceDistanceAnalyzer { distanceCm ->
                handleDistanceResult(distanceCm)
            })

            val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA

            try {
                cameraProvider?.unbindAll()
                cameraProvider?.bindToLifecycle(this, cameraSelector, analysis)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, androidx.core.content.ContextCompat.getMainExecutor(this))
    }

    private fun handleDistanceResult(distanceCm: Float?) {
        // Yuz bulunamadiysa mevcut durumu korur (uyariyi kapatmaz/acmaz).
        if (distanceCm == null) return

        if (distanceCm < minDistanceCm) {
            val neededMoveCm = minDistanceCm - distanceCm
            val neededMoveM = neededMoveCm / 100f
            val message = "⚠️ Ekrana çok yaklaştınız!\n" +
                "Lütfen yaklaşık %.2f metre uzaklaşın".format(neededMoveM)
            overlayManager.show(message)
            isWarningShown = true
        } else if (isWarningShown) {
            overlayManager.hide()
            isWarningShown = false
        }
    }

    private fun buildNotification(): android.app.Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Proximity Guard aktif")
            .setContentText("Ekrana yakınlık izleniyor")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Proximity Guard",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraProvider?.unbindAll()
        cameraExecutor.shutdown()
        overlayManager.hide()
    }

    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return null
    }

    companion object {
        private const val CHANNEL_ID = "proximity_guard_channel"
        private const val NOTIFICATION_ID = 1
    }
}
