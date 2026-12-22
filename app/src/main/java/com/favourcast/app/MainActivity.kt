package com.favourcast.app

import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wifi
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
import java.util.Locale

private val Navy = Color(0xFF071426)
private val Panel = Color(0xFF10243D)
private val Blue = Color(0xFF3988FF)
private val Cyan = Color(0xFF45D6E8)
private val Muted = Color(0xFF9CB0C8)

class MainActivity : ComponentActivity() {
    private var mirrorUrl by mutableStateOf<String?>(null)
    private val captureLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            val service = Intent(this, ScreenMirrorService::class.java).apply {
                action = ScreenMirrorService.ACTION_START
                putExtra(ScreenMirrorService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(ScreenMirrorService.EXTRA_RESULT_DATA, result.data)
            }
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(service) else startService(service)
            val wifi = applicationContext.getSystemService(WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION")
            val ip = wifi.connectionInfo.ipAddress
            val address = String.format(Locale.US, "%d.%d.%d.%d", ip and 0xff, ip shr 8 and 0xff, ip shr 16 and 0xff, ip shr 24 and 0xff)
            mirrorUrl = "http://$address:${ScreenMirrorService.PORT}"
        } else Toast.makeText(this, "Screen capture permission was not granted.", Toast.LENGTH_SHORT).show()
    }

    private fun requestMirror() {
        val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        captureLauncher.launch(manager.createScreenCaptureIntent())
    }

    private fun stopMirror() {
        startService(Intent(this, ScreenMirrorService::class.java).setAction(ScreenMirrorService.ACTION_STOP))
        mirrorUrl = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FavourCastApp(mirrorUrl, ::requestMirror, ::stopMirror) }
    }
}

@Composable
private fun FavourCastApp(url: String?, onMirror: () -> Unit, onStop: () -> Unit) {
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
            Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0B2341), Navy, Color(0xFF050D18)))).padding(horizontal = 22.dp)) {
                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Cast, null, tint = Cyan, modifier = Modifier.size(34.dp))
                    Column(Modifier.padding(start = 12.dp)) {
                        Text("FAVOUR CAST", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, letterSpacing = 1.4.sp)
                        Text("YOUR SCREEN. THE BIG SCREEN.", color = Muted, fontSize = 9.sp, letterSpacing = 1.2.sp)
                    }
                }
                Spacer(Modifier.height(30.dp))
                Text("Mirror your", color = Color.White, fontSize = 31.sp, fontWeight = FontWeight.Bold)
                Text("phone screen.", color = Cyan, fontSize = 31.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(9.dp))
                Text("Stream your live screen to a TV browser on the same Wi-Fi network.", color = Muted, fontSize = 14.sp, lineHeight = 21.sp)
                Spacer(Modifier.height(22.dp))
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(17.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Wifi, null, tint = Cyan)
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(if (scanning) "Scanning your network" else "TV discovery", color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text(if (scanning) "Looking for compatible displays…" else "${devices.size} network devices found", color = Muted, fontSize = 12.sp)
                            }
                            if (scanning) CircularProgressIndicator(color = Cyan, strokeWidth = 2.dp, modifier = Modifier.size(23.dp))
                            else IconButton(onClick = { startScan() }) { Icon(Icons.Default.Refresh, "Scan again", tint = Cyan) }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Button(onClick = onMirror, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Blue), enabled = url == null) {
                    Icon(Icons.Default.Cast, null)
                    Spacer(Modifier.width(10.dp))
                    Text(if (url == null) "Mirror Screen" else "Screen is being shared", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                if (url != null) {
                    Spacer(Modifier.height(14.dp))
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("OPEN THIS ADDRESS ON YOUR TV", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Text(url, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text("Keep your phone and TV on the same Wi-Fi. Approve Android's screen-capture prompt to begin.", color = Muted, fontSize = 12.sp)
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(onClick = onStop) { Text("Stop mirroring", color = Color.White) }
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
                Text("AVAILABLE DEVICES", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.2.sp)
                Spacer(Modifier.height(10.dp))
                devices.take(5).forEach { device ->
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Text(device.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text("${device.manufacturer} • ${device.model} • ${device.address}", color = Muted, fontSize = 10.sp)
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Text("Built by Favour · Favour Cast", color = Muted, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 16.dp))
            }
        }
    }
}