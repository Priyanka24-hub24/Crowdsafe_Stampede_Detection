
package com.example.crowdsafepro

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.VideoView
import androidx.activity.ComponentActivity
import com.example.crowdsafepro.R

class SplashActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val videoView: VideoView = findViewById(R.id.splashVideo)
        val videoPath = "android.resource://" + packageName + "/" + R.raw.front_page
        val uri = Uri.parse(videoPath)
        videoView.setVideoURI(uri)

        // Start playing
        videoView.start()

        // Move to MainActivity after 5 seconds
        Handler(Looper.getMainLooper()).postDelayed({
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            finish()
        }, 5000)
    }
}
