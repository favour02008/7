package com.favourcast.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.WindowManager
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

class ScreenMirrorService : Service() {
    companion object {
        const val ACTION_START = "com.favourcast.app.START_MIRROR"
        const val ACTION_STOP = "com.favourcast.app.STOP_MIRROR"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
        const val PORT = 8765
    }

    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var server: ServerSocket? = null
    private val running = AtomicBoolean(false)
    @Volatile private var latestFrame: ByteArray? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopMirror()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_START && !running.get()) {
            startForeground(41, makeNotification())
            val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
            val data = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                       else @Suppress("DEPRECATION") intent.getParcelableExtra(EXTRA_RESULT_DATA)
            if (data == null) { stopSelf(); return START_NOT_STICKY }
            val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = manager.getMediaProjection(resultCode, data)
            beginCapture()
            beginServer()
        }
        return START_NOT_STICKY
    }

    private fun makeNotification(): Notification {
        val channelId = "favour_cast_mirror"
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(channelId, "Screen mirroring", NotificationManager.IMPORTANCE_LOW))
        return if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, channelId)
            .setContentTitle("Favour Cast is mirroring")
            .setContentText("Open the receiver address on your TV browser.")
            .setSmallIcon(android.R.drawable.ic_menu_view).build()
        else @Suppress("DEPRECATION") Notification.Builder(this)
            .setContentTitle("Favour Cast is mirroring")
            .setSmallIcon(android.R.drawable.ic_menu_view).build()
    }

    private fun beginCapture() {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        (getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
        val width = (metrics.widthPixels.coerceAtMost(1280)).coerceAtLeast(480)
        val height = (metrics.heightPixels * width / metrics.widthPixels).coerceAtLeast(320)
        reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        reader?.setOnImageAvailableListener({ source ->
            val image = source.acquireLatestImage() ?: return@setOnImageAvailableListener
            try {
                val plane = image.planes[0]
                val buffer = plane.buffer
                val pixelStride = plane.pixelStride
                val rowStride = plane.rowStride
                val rowPadding = rowStride - pixelStride * image.width
                val paddedWidth = image.width + rowPadding / pixelStride
                val bitmap = Bitmap.createBitmap(paddedWidth, image.height, Bitmap.Config.ARGB_8888)
                bitmap.copyPixelsFromBuffer(buffer)
                val cropped = if (paddedWidth != image.width) Bitmap.createBitmap(bitmap, 0, 0, image.width, image.height) else bitmap
                val out = ByteArrayOutputStream()
                cropped.compress(Bitmap.CompressFormat.JPEG, 58, out)
                latestFrame = out.toByteArray()
                if (cropped !== bitmap) bitmap.recycle()
                cropped.recycle()
            } catch (_: Exception) {
            } finally { image.close() }
        }, null)
        display = projection?.createVirtualDisplay(
            "FavourCastScreen", width, height, metrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader?.surface, null, null
        )
        projection?.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() { stopMirror() }
        }, null)
    }

    private fun beginServer() {
        running.set(true)
        thread(name = "FavourCastHttp") {
            try {
                server = ServerSocket(PORT)
                while (running.get()) {
                    val client = server?.accept() ?: break
                    thread(name = "FavourCastClient") { serve(client) }
                }
            } catch (_: Exception) {
                if (running.get()) stopMirror()
            }
        }
    }

    private fun serve(socket: Socket) {
        socket.use { client ->
            try {
                client.soTimeout = 5000
                val input = BufferedReader(InputStreamReader(client.getInputStream()))
                val request = input.readLine().orEmpty()
                while (input.readLine()?.isNotEmpty() == true) { }
                val output = client.getOutputStream()
                if (request.startsWith("GET /stream")) {
                    output.write(("HTTP/1.1 200 OK\r\nContent-Type: multipart/x-mixed-replace; boundary=frame\r\nCache-Control: no-cache\r\nConnection: close\r\nAccess-Control-Allow-Origin: *\r\n\r\n").toByteArray())
                    var previous: ByteArray? = null
                    while (running.get() && !client.isClosed) {
                        val frame = latestFrame
                        if (frame != null && frame !== previous) {
                            output.write("--frame\r\nContent-Type: image/jpeg\r\nContent-Length: ${frame.size}\r\n\r\n".toByteArray())
                            output.write(frame)
                            output.write("\r\n".toByteArray())
                            output.flush()
                            previous = frame
                        }
                        Thread.sleep(90)
                    }
                } else {
                    val html = """<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1"><title>Favour Cast</title><style>body{margin:0;background:#071426;color:white;font:16px Arial;text-align:center}header{padding:18px;color:#45d6e8;font-weight:bold}img{width:100%;height:auto;max-height:88vh;object-fit:contain;background:#000}p{color:#9cb0c8}</style></head><body><header>FAVOUR CAST · BUILT BY FAVOUR</header><img src="/stream"><p>Live screen from your phone</p></body></html>"""
                    output.write(("HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: ${html.toByteArray().size}\r\nConnection: close\r\n\r\n$html").toByteArray())
                    output.flush()
                }
            } catch (_: Exception) { }
        }
    }

    private fun stopMirror() {
        if (!running.getAndSet(false) && projection == null) { stopSelf(); return }
        try { server?.close() } catch (_: Exception) { }
        display?.release()
        reader?.close()
        projection?.stop()
        display = null
        reader = null
        projection = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() { stopMirror(); super.onDestroy() }
}