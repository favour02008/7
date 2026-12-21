package com.favourcast.app

import android.content.Context
import android.net.wifi.WifiManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.URL
import javax.xml.parsers.DocumentBuilderFactory

data class TvDevice(val name: String, val address: String, val manufacturer: String = "Network device", val model: String = "DLNA / UPnP")

object TvDiscovery {
    private const val SSDP_ADDRESS = "239.255.255.250"
    private const val SSDP_PORT = 1900

    suspend fun scan(context: Context): List<TvDevice> = withContext(Dispatchers.IO) {
        val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val lock = wifi.createMulticastLock("favour-cast-discovery")
        val found = linkedMapOf<String, TvDevice>()
        try {
            lock.setReferenceCounted(true)
            lock.acquire()
            DatagramSocket().use { socket ->
                socket.soTimeout = 650
                socket.broadcast = true
                val message = listOf("M-SEARCH * HTTP/1.1", "HOST: $SSDP_ADDRESS:$SSDP_PORT", "MAN: \"ssdp:discover\"", "MX: 2", "ST: urn:schemas-upnp-org:device:MediaRenderer:1", "", "").joinToString("\r\n")
                val bytes = message.toByteArray()
                socket.send(DatagramPacket(bytes, bytes.size, InetAddress.getByName(SSDP_ADDRESS), SSDP_PORT))
                val deadline = System.currentTimeMillis() + 4500
                while (System.currentTimeMillis() < deadline) {
                    try {
                        val buffer = ByteArray(8192)
                        val packet = DatagramPacket(buffer, buffer.size)
                        socket.receive(packet)
                        val response = String(packet.data, 0, packet.length)
                        val location = response.lineSequence().firstOrNull { it.startsWith("LOCATION:", true) }?.substringAfter(":")?.trim() ?: continue
                        if (!found.containsKey(location)) found[location] = readDevice(location, packet.address.hostAddress ?: "")
                    } catch (_: java.net.SocketTimeoutException) {
                        // Continue listening until the scan window closes.
                    } catch (_: Exception) {
                        // Ignore malformed responses.
                    }
                }
            }
        } finally {
            if (lock.isHeld) lock.release()
        }
        found.values.sortedBy { it.name.lowercase() }
    }

    private fun readDevice(location: String, address: String): TvDevice = try {
        val connection = URL(location).openConnection()
        connection.connectTimeout = 1800
        connection.readTimeout = 1800
        connection.getInputStream().use { stream ->
            val factory = DocumentBuilderFactory.newInstance()
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            val document = factory.newDocumentBuilder().parse(stream)
            fun tag(name: String) = document.getElementsByTagName(name).item(0)?.textContent?.trim().orEmpty()
            TvDevice(tag("friendlyName").ifBlank { "Smart TV" }, address, tag("manufacturer").ifBlank { "Unknown manufacturer" }, tag("modelName").ifBlank { "DLNA device" })
        }
    } catch (_: Exception) {
        TvDevice("Smart TV", address)
    }
}
