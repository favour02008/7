package com.favourcast.app

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val Navy = Color(0xFF071426)
private val Panel = Color(0xFF10243D)
private val Blue = Color(0xFF3988FF)
private val Cyan = Color(0xFF45D6E8)
private val Muted = Color(0xFF9CB0C8)

class MainActivity : ComponentActivity() {
    private fun openWirelessDisplay() {
        // Android controls Miracast/Wi-Fi Display availability and pairing.
        // There is no supported public Android API for an app to initiate a
        // Miracast session directly to an arbitrary LG TV.
        val intents = listOf(
            Intent(Settings.ACTION_CAST_SETTINGS),
            Intent(Settings.ACTION_WIRELESS_SETTINGS)
        )
        for (intent in intents) {
            try {
                startActivity(intent)
                return
            } catch (_: Exception) { }
        }
        Toast.makeText(this, "Wireless display settings are not available on this device.", Toast.LENGTH_LONG).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FavourCastApp(::openWirelessDisplay) }
    }
}

@Composable
private fun FavourCastApp(onConnect: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var devices by remember { mutableStateOf<List<TvDevice>>(emptyList()) }
    var scanning by remember { mutableStateOf(false) }
    var scanned by remember { mutableStateOf(false) }

    fun startScan() {
        if (scanning) return
        scanning = true
        scanned = false
        scope.launch {
            devices = TvDiscovery.scan(context)
            scanning = false
            scanned = true
        }
    }
    LaunchedEffect(Unit) { startScan() }

    MaterialTheme {
        Surface(Modifier.fillMaxSize(), color = Navy) {
            Column(
                Modifier.fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF0B2341), Navy, Color(0xFF050D18))))
                    .padding(horizontal = 22.dp)
            ) {
                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Cast, null, tint = Cyan, modifier = Modifier.size(34.dp))
                    Column(Modifier.padding(start = 12.dp)) {
                        Text("FAVOUR CAST", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, letterSpacing = 1.4.sp)
                        Text("YOUR SCREEN. THE BIG SCREEN.", color = Muted, fontSize = 9.sp, letterSpacing = 1.2.sp)
                    }
                }
                Spacer(Modifier.height(30.dp))
                Text("Connect to your", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Bold)
                Text("LG Smart TV.", color = Cyan, fontSize = 31.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(9.dp))
                Text("Find TVs on your Wi-Fi, then use your phone's built-in wireless display feature for native screen mirroring.", color = Muted, fontSize = 14.sp, lineHeight = 21.sp)
                Spacer(Modifier.height(22.dp))
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Tv, null, tint = Cyan)
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(if (scanning) "Scanning your network" else "TV discovery", color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text(if (scanning) "Looking for LG and other smart TVs…" else if (scanned) "${devices.size} network TV(s) found" else "Ready to scan", color = Muted, fontSize = 12.sp)
                        }
                        if (scanning) CircularProgressIndicator(color = Cyan, strokeWidth = 2.dp, modifier = Modifier.size(23.dp))
                        else IconButton(onClick = { startScan() }) { Icon(Icons.Default.Refresh, "Scan again", tint = Cyan) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Button(onClick = onConnect, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Blue)) {
                    Icon(Icons.Default.Cast, null)
                    Spacer(Modifier.width(10.dp))
                    Text("Open Wireless Display", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                Spacer(Modifier.height(10.dp))
                Text("On the phone's wireless display screen, choose your LG TV. On the TV, keep Screen Share open and accept the connection if prompted.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                Spacer(Modifier.height(22.dp))
                Text("TVS FOUND ON WI-FI", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.2.sp)
                Spacer(Modifier.height(10.dp))
                if (devices.isEmpty() && scanned) {
                    Text("No DLNA network TVs were detected. Your LG TV may still appear in the phone's wireless display list because Miracast discovery is handled separately by Android.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                }
                devices.take(6).forEach { device ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Panel),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Tv, null, tint = Cyan)
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(device.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text("${device.manufacturer} • ${device.model} • ${device.address}", color = Muted, fontSize = 10.sp)
                            }
                            TextButton(onClick = onConnect) { Text("Connect", color = Cyan) }
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Text("Built by Favour · Favour Cast", color = Muted, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 16.dp))
            }
        }
    }
}
