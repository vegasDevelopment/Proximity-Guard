package com.example.proximityguard

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.example.proximityguard.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: SharedPreferences

    private val cameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                Toast.makeText(this, "Kamera izni verildi", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Kamera izni gerekli", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences("proximity_guard_prefs", MODE_PRIVATE)
        binding.etMinDistance.setText(
            prefs.getInt("min_distance_cm", 40).toString()
        )

        binding.btnGrantOverlay.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            } else {
                Toast.makeText(this, "İzin zaten verilmiş", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnGrantCamera.setOnClickListener {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }

        binding.btnStart.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Önce 1. adımdaki izni verin", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (checkSelfPermission(Manifest.permission.CAMERA) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Önce 2. adımdaki izni verin", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val minDistance = binding.etMinDistance.text.toString().toIntOrNull() ?: 40
            prefs.edit().putInt("min_distance_cm", minDistance).apply()

            val serviceIntent = Intent(this, ProximityService::class.java)
            serviceIntent.putExtra("min_distance_cm", minDistance)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
            binding.tvStatus.text = "Durum: Servis çalışıyor (min ${minDistance}cm)"
        }

        binding.btnStop.setOnClickListener {
            stopService(Intent(this, ProximityService::class.java))
            binding.tvStatus.text = "Durum: Servis kapalı"
        }
    }
}
