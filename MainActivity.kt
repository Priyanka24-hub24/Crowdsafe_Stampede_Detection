package com.example.crowdsafepro

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.crowdsafepro.network.RetrofitClient
import com.example.crowdsafepro.network.AirQualityResponse
import com.example.crowdsafepro.ui.theme.CrowdSafeProTheme
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.*

class MainActivity : ComponentActivity() {

    private val db = Firebase.firestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val serviceIntent = Intent(this, CrowdMonitorService::class.java)
        startForegroundService(serviceIntent)

        val firebaseAnalytics = Firebase.analytics
        firebaseAnalytics.logEvent(FirebaseAnalytics.Event.APP_OPEN, null)

        setContent {
            CrowdSafeProTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFFD9E9CF)
                ) {
                    MainScreen(db = db)
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun MainScreen(db: com.google.firebase.firestore.FirebaseFirestore) {
    var crowdCount by remember { mutableStateOf(0) }
    var airQuality by remember { mutableStateOf("Unknown") }
    var riskLevel by remember { mutableStateOf("Unknown") }
    val deviceSet = remember { mutableStateListOf<String>() }
    val context = LocalContext.current
    var isScanning by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }
    LaunchedEffect(Unit) {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            "CrowdSafe Pro",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )

        Button(
            onClick = {
                isScanning = true
                deviceSet.clear()
                crowdCount = 0

                val hasScan = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.BLUETOOTH_SCAN
                ) == PackageManager.PERMISSION_GRANTED

                val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
                val scanner: BluetoothLeScanner? = bluetoothManager.adapter?.bluetoothLeScanner

                if (!hasScan || scanner == null) {
                    Toast.makeText(context, "Bluetooth-scan permission missing", Toast.LENGTH_SHORT).show()
                    isScanning = false
                    return@Button
                }

                val callback = object : ScanCallback() {
                    override fun onScanResult(type: Int, result: ScanResult) {
                        val name = result.device?.name ?: "Unknown"
                        if (!deviceSet.contains(name)) {
                            deviceSet += name
                            crowdCount = deviceSet.size
                        }
                    }
                }

                val scanSettings = ScanSettings.Builder()
                    .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                    .build()
                val scanFilters = listOf<ScanFilter>()

                try {
                    scanner.startScan(scanFilters, scanSettings, callback)
                } catch (e: SecurityException) {
                    Toast.makeText(context, "Scan failed – permission denied", Toast.LENGTH_SHORT).show()
                    isScanning = false
                    return@Button
                }

                Handler(Looper.getMainLooper()).postDelayed({
                    scanner.stopScan(callback)

                    val apiKey = "b03bdf90-5525-4054-90f0-55ade1adae7f"

                    val call = RetrofitClient.api.getNearestCityAirQuality(13.0827, 80.2707, apiKey)
                    call.enqueue(object : Callback<AirQualityResponse> {
                        override fun onResponse(call: Call<AirQualityResponse>, response: Response<AirQualityResponse>) {
                            if (response.isSuccessful) {
                                val aqiUS = response.body()?.data?.current?.pollution?.aqius
                                airQuality = when (aqiUS) {
                                    in 0..150 -> "Safe ($aqiUS)"
                                    in 151..300 -> "Caution ($aqiUS)"
                                    in 301..500 -> "Risk ($aqiUS)"
                                    else -> "Unknown"
                                }
                            } else {
                                airQuality = "Error"
                            }

                            riskLevel = when {
                                crowdCount > 35 || airQuality.contains("Risk") -> "High Risk"
                                crowdCount > 15 || airQuality.contains("Caution") -> "Caution"
                                else -> "Safe"
                            }


                            val data = hashMapOf(
                                "timestamp" to Date(),
                                "crowdCount" to crowdCount,
                                "airQuality" to airQuality,
                                "riskLevel" to riskLevel
                            )
                            db.collection("readings")
                                .add(data)
                                .addOnSuccessListener {
                                    Toast.makeText(context, "Data saved to Firebase!", Toast.LENGTH_SHORT).show()
                                }
                                .addOnFailureListener {
                                    Toast.makeText(context, "Failed to save data", Toast.LENGTH_SHORT).show()
                                }

                            isScanning = false
                        }

                        override fun onFailure(call: Call<AirQualityResponse>, t: Throwable) {
                            airQuality = "Failed"
                            riskLevel = "Unknown"
                            isScanning = false
                        }
                    })
                }, 30_000)
            },
            enabled = !isScanning,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF96A78D))
        ) {
            Text(
                if (isScanning) "Scanning..." else "Scan Environment",
                color = Color.White
            )
        }

        InfoCard("Nearby Crowd", "$crowdCount devices")
        InfoCard("Air Quality", airQuality)
        InfoCard(
            "Risk Level", riskLevel,
            highlight = when (riskLevel) {
                "High Risk" -> Color.Red
                "Caution" -> Color(0xFFFFA000)
                "Safe" -> Color(0xFF4CAF50)
                else -> Color(0xFFF0F0F0)
            }
        )
    }
}

@Composable
fun InfoCard(title: String, value: String, highlight: Color = Color(0xFFB6CEB4)) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp),
        elevation = CardDefaults.cardElevation(6.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFB6CEB4))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .background(highlight),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                "$title: $value",
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Black
            )
        }
    }
}
