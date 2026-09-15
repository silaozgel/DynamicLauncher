package com.example.dynamiclauncher

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class CustomSettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_custom_settings)

        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager

        findViewById<Button>(R.id.wifiPanelButton).setOnClickListener {
            // Launch Wi-Fi Settings Panel (Android 10+)
            val intent = Intent(Settings.Panel.ACTION_WIFI)
            startActivity(intent)
        }

        findViewById<Button>(R.id.volumeUpButton).setOnClickListener {
            audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                AudioManager.ADJUST_RAISE,
                AudioManager.FLAG_SHOW_UI
            )
        }

        findViewById<Button>(R.id.volumeDownButton).setOnClickListener {
            audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                AudioManager.ADJUST_LOWER,
                AudioManager.FLAG_SHOW_UI
            )
        }

        findViewById<Button>(R.id.backButton).setOnClickListener {
            finish()
        }
    }
}
