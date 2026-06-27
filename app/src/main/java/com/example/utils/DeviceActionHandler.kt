package com.example.utils

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.provider.Settings
import android.widget.Toast

class DeviceActionHandler(private val context: Context) {

    fun handleAction(action: String) {
        try {
            when (action) {
                "FLASHLIGHT_ON" -> setFlashlight(true)
                "FLASHLIGHT_OFF" -> setFlashlight(false)
                "WIFI_SETTINGS" -> openSettings(Settings.ACTION_WIFI_SETTINGS)
                "BLUETOOTH_SETTINGS" -> openSettings(Settings.ACTION_BLUETOOTH_SETTINGS)
                "VOLUME_UP" -> adjustVolume(AudioManager.ADJUST_RAISE)
                "VOLUME_DOWN" -> adjustVolume(AudioManager.ADJUST_LOWER)
                "OPEN_CAMERA" -> openCamera()
                "NONE" -> { /* Do nothing */ }
                else -> { /* Unknown action */ }
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Aksiyon gerçekleştirilemedi: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setFlashlight(status: Boolean) {
        try {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = cameraManager.cameraIdList[0]
            cameraManager.setTorchMode(cameraId, status)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "El feneri desteklenmiyor veya bir hata oluştu", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openSettings(action: String) {
        val intent = Intent(action)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    private fun adjustVolume(direction: Int) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
    }

    private fun openCamera() {
        val intent = Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
        } else {
            Toast.makeText(context, "Kamera uygulaması bulunamadı", Toast.LENGTH_SHORT).show()
        }
    }
}
