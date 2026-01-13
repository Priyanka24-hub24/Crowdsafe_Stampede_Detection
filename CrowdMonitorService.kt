package com.example.crowdsafepro

import android.Manifest
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import com.example.crowdsafepro.network.RetrofitClient
import com.example.crowdsafepro.network.AirQualityResponse
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.*
import java.util.concurrent.Executors

class CrowdMonitorService : Service() {

    private val executor = Executors.newSingleThreadScheduledExecutor()

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundNotification()

        // Schedule task every 10 mins
        executor.submit {
            Timer().scheduleAtFixedRate(object : TimerTask() {
                override fun run() {
                    checkAirQuality()
                }
            }, 0, 10 * 60 * 1000)
        }

        return START_STICKY
    }

    private fun startForegroundNotification() {
        if (!hasNotificationPermission()) return

        val channelId = "CrowdSafeChannel"
        val channel = NotificationChannel(
            channelId,
            "Crowd Monitor Service",
            NotificationManager.IMPORTANCE_LOW
        )
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("CrowdSafe Pro Active")
            .setContentText("Monitoring air quality & crowd safety...")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .build()

        startForeground(1, notification)
    }

    private fun checkAirQuality() {
        val apiKey = "b03bdf90-5525-4054-90f0-55ade1adae7f"

        RetrofitClient.api.getNearestCityAirQuality(13.0827, 80.2707, apiKey)
            .enqueue(object : Callback<AirQualityResponse> {
                override fun onResponse(
                    call: Call<AirQualityResponse>,
                    response: Response<AirQualityResponse>
                ) {
                    if (response.isSuccessful) {
                        val aqiUS = response.body()?.data?.current?.pollution?.aqius ?: return
                        val level = when {
                            aqiUS > 300 -> "High Risk"
                            aqiUS > 150 -> "Caution"
                            else -> "Safe"
                        }

                        if (level == "High Risk") {
                            sendAlertNotification(aqiUS)
                        }
                    }
                }

                override fun onFailure(call: Call<AirQualityResponse>, t: Throwable) {}
            })
    }

    private fun sendAlertNotification(aqi: Int) {
        if (!hasNotificationPermission()) return

        val channelId = "AlertChannel"
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            channelId,
            "CrowdSafe Alerts",
            NotificationManager.IMPORTANCE_HIGH
        )
        manager.createNotificationChannel(channel)

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("⚠️ High Risk Alert")
            .setContentText("Air quality is poor (AQI: $aqi). Avoid crowded areas.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        manager.notify(Random().nextInt(), notification)
    }

    private fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
