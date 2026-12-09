package com.gometap.zaloagent

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/**
 * Dịch vụ nền (foreground) đẩy tin nhắn đã thu lên server theo lô.
 * Hiển thị thông báo thường trực — để minh bạch, không chạy ẩn.
 */
class UploadService : Service() {

    @Volatile private var running = false
    private val channelId = "zalo_agent_sync"

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(1, buildNotification("Đang giám sát & đồng bộ hội thoại Zalo (máy công ty)"))
        if (!running) {
            running = true
            thread(name = "zalo-upload") { loop() }
        }
        return START_STICKY
    }

    private fun loop() {
        val prefs = Prefs(this)
        while (running) {
            try {
                if (prefs.isConfigured() && CaptureQueue.size(this) > 0) {
                    flush(prefs)
                }
            } catch (_: Exception) {
            }
            try { Thread.sleep(12_000) } catch (_: InterruptedException) { break }
        }
    }

    private fun flush(prefs: Prefs) {
        val batch = CaptureQueue.takeAll(this)
        if (batch.isEmpty()) return
        val ok = postBatch(prefs, batch)
        if (ok) {
            prefs.lastUploadTs = System.currentTimeMillis()
            prefs.lastUploadInfo = "Đã gửi ${batch.size} tin"
        } else {
            CaptureQueue.requeue(this, batch) // giữ lại để thử lần sau
            prefs.lastUploadInfo = "Gửi lỗi, sẽ thử lại (${batch.size} tin chờ)"
        }
    }

    private fun postBatch(prefs: Prefs, batch: List<CapturedMsg>): Boolean {
        val url = URL(prefs.serverUrl + "/api/ingest")
        val body = JSONObject().apply {
            put("device_id", prefs.deviceId)
            put("employee", prefs.employee)
            put("messages", JSONArray().also { arr -> batch.forEach { arr.put(it.toJson()) } })
        }.toString()

        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 20000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("X-Ingest-Token", prefs.ingestToken)
        }
        return try {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            code in 200..299
        } catch (_: Exception) {
            false
        } finally {
            conn.disconnect()
        }
    }

    private fun buildNotification(text: String): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(channelId, "Đồng bộ Zalo", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
        val b = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            Notification.Builder(this, channelId) else @Suppress("DEPRECATION") Notification.Builder(this)
        return b.setContentTitle("Zalo Agent")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_upload)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        running = false
        super.onDestroy()
    }

    companion object {
        fun start(ctx: Context) {
            val i = Intent(ctx, UploadService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ctx.startForegroundService(i)
                else ctx.startService(i)
            } catch (_: Exception) {
                // Android 12+ có thể chặn khởi động dịch vụ nền từ nền; sẽ chạy lại khi mở app.
            }
        }
    }
}
