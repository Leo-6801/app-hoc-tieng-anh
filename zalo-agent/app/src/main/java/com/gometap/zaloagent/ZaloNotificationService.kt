package com.gometap.zaloagent

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Bắt tin Zalo tức thời qua thông báo. Giữ được cả tin sau đó bị thu hồi,
 * vì thông báo đã hiện ra trước khi thu hồi.
 */
class ZaloNotificationService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        if (sbn.packageName != ZALO_PKG) return
        val prefs = Prefs(this)
        if (!prefs.isConfigured()) return

        val ex = sbn.notification.extras ?: return
        val title = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim() ?: return
        // Bỏ qua thông báo tổng hợp kiểu "Bạn có N tin nhắn mới"
        if (title.equals("Zalo", true)) return

        val lines = ex.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
        val texts: List<String> = if (lines != null && lines.isNotEmpty()) {
            lines.map { it.toString() }
        } else {
            val t = ex.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            if (t.isNullOrBlank()) return else listOf(t)
        }

        for (raw in texts) {
            val text = raw.trim()
            if (text.isEmpty()) continue
            // dòng dạng "Tên khách: nội dung" trong thông báo gộp
            var peer = title
            var content = text
            val idx = text.indexOf(": ")
            if (lines != null && idx in 1..40) {
                peer = text.substring(0, idx).trim()
                content = text.substring(idx + 2).trim()
            }
            val ts = sbn.postTime
            val dedup = "${prefs.deviceId}|n|$peer|$ts|${content.take(40)}"
            CaptureQueue.add(this, CapturedMsg(peer, "in", "text", content, ts, false, dedup))
        }
        UploadService.start(this)
    }

    companion object {
        const val ZALO_PKG = "com.zing.zalo"

        fun isEnabled(context: Context): Boolean {
            val flat = Settings.Secure.getString(
                context.contentResolver, "enabled_notification_listeners"
            ) ?: return false
            val cn = ComponentName(context, ZaloNotificationService::class.java)
            return flat.split(':').any {
                val c = ComponentName.unflattenFromString(it)
                c == cn
            }
        }
    }
}
