package com.favourcast.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.LiveTv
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

private val Navy = Color(0xFF071426)
private val Panel = Color(0xFF10243D)
private val Blue = Color(0xFF3988FF)
private val Cyan = Color(0xFF45D6E8)
private val Muted = Color(0xFF9CB0C8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FavourCastApp() }
    }
}

@Composable
private fun FavourCastApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var devices by remember { mutableStateOf<List<TvDevice>>(emptyList()) }
    var scanning by remember { mutableStateOf(false) }
    var scanned by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<TvDevice?>(null) }
    var showMirrorInfo by remember { mutableStateOf(false) }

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
                    Box(Modifier.size(48.dp).background(Brush.linearGradient(listOf(Blue, Cyan)), RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Cast, null, tint = Color.White, modifier = Modifier.size(27.dp))
                    }
                    Column(Modifier.padding(start = 12.dp)) {
                        Text("FAVOUR CAST", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, letterSpacing = 1.4.sp)
                        Text("YOUR SCREEN. THE BIG SCREEN.", color = Muted, fontSize = 9.sp, letterSpacing = 1.2.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.size(10.dp).background(if (scanning) Cyan else Color(0xFF4BD39A), CircleShape))
                }
                Spacer(Modifier.height(30.dp))
                Text("Find your", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                Text("big screen.", color = Cyan, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(9.dp))
                Text("Discover compatible TVs on the same Wi-Fi network.", color = Muted, fontSize = 14.sp, lineHeight = 21.sp)
                Spacer(Modifier.height(22.dp))
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).background(Color(0xFF173B5C), CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Default.Wifi, null, tint = Cyan) }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(if (scanning) "Scanning your network" else "Network scan", color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text(if (scanning) "Looking for compatible displays…" else if (scanned) "Scan complete" else "Ready to scan", color = Muted, fontSize = 12.sp)
                        }
                        if (scanning) CircularProgressIndicator(color = Cyan, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                        else OutlinedButton(onClick = { startScan() }, shape = RoundedCornerShape(12.dp)) { Icon(Icons.Default.Refresh, "Scan again", tint = Cyan) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { showMirrorInfo = true },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Blue)
                ) {
                    Icon(Icons.Default.Cast, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Mirror Screen", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                Spacer(Modifier.height(25.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("AVAILABLE DEVICES", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.2.sp)
                    Spacer(Modifier.weight(1f))
                    Text("${devices.size} FOUND", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                when {
                    devices.isNotEmpty() -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        items(devices) { device ->
                            Card(onClick = { selected = device }, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(44.dp).background(Color(0xFF1A3A5B), RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Default.LiveTv, null, tint = Cyan) }
                                    Column(Modifier.weight(1f).padding(start = 13.dp)) {
                                        Text(device.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                                        Text("${device.manufacturer} • ${device.model}", color = Muted, fontSize = 11.sp)
                                        Text(device.address, color = Color(0xFF6F91B6), fontSize = 10.sp)
                                    }
                                    Text("VIEW", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    scanned && !scanning -> {
                        Column(Modifier.weight(1f).fillMaxWidth().padding(top = 25.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Devices, null, tint = Color(0xFF52799F), modifier = Modifier.size(48.dp))
                            Spacer(Modifier.height(12.dp))
                            Text("No compatible TVs found", color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text("Make sure your phone and TV are on the same Wi-Fi.", color = Muted, fontSize = 12.sp)
                            Text("Some TVs may not support DLNA discovery.", color = Muted, fontSize = 11.sp)
                            Spacer(Modifier.height(16.dp))
                            Button(onClick = { startScan() }, colors = ButtonDefaults.buttonColors(containerColor = Blue)) { Text("Scan again") }
                        }
                    }
                    else -> Spacer(Modifier.weight(1f))
                }
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF0D1D31)), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                    Column(Modifier.padding(15.dp)) {
                        Text("MADE WITH PURPOSE", color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                        Text("Built by Favour", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("Favour Cast • Version 1.0.0", color = Muted, fontSize = 11.sp)
                    }
                }
                if (showMirrorInfo) {
                    AlertDialog(
                        onDismissRequest = { showMirrorInfo = false },
                        containerColor = Panel,
                        title = { Text("Screen mirroring", color = Color.White) },
                        text = {
                            Text(
                                "The Mirror Screen control is now in the app. This version can discover DLNA TVs, but live phone-screen transmission is not connected yet. A compatible TV receiver protocol (such as Miracast or Chromecast) is required before mirroring can start.",
                                color = Muted
                            )
                        },
                        confirmButton = {
                            Button(onClick = { showMirrorInfo = false }, colors = ButtonDefaults.buttonColors(containerColor = Blue)) {
                                Text("OK")
                            }
                        }
                    )
                }
                selected?.let { device ->
                    AlertDialog(onDismissRequest = { selected = null }, containerColor = Panel,
                        title = { Text(device.name, color = Color.White) },
                        text = { Text("${device.manufacturer}\n${device.model}\n${device.address}\n\nThis display was discovered using DLNA/UPnP. Discovery does not guarantee that the TV supports screen mirroring.", color = Muted) },
                        confirmButton = { Button(onClick = { selected = null }, colors = ButtonDefaults.buttonColors(containerColor = Blue)) { Text("Got it") } }
                    )
                }
            }
        }
    }
}
