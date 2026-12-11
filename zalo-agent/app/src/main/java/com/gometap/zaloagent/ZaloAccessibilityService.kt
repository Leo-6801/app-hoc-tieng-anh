package com.gometap.zaloagent

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.graphics.Rect
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Đọc nội dung hội thoại Zalo đang mở trên màn hình.
 *
 * Phỏng đoán theo vị trí: bong bóng nằm lệch trái = khách gửi (in),
 * lệch phải = nhân viên gửi (out). Tiêu đề trên cùng = tên khách/hội thoại.
 *
 * Đây là phần phụ thuộc giao diện Zalo nên có thể cần chỉnh khi Zalo cập nhật.
 */
class ZaloAccessibilityService : AccessibilityService() {

    private var lastProcess = 0L
    private val skip = setOf(
        "Nhập tin nhắn", "Tin nhắn", "Gọi", "Gọi video", "Hình ảnh", "Đính kèm",
        "Zalo", "Hôm nay", "Hôm qua", "Đang hoạt động", "Vừa truy cập"
    )
    private val timeRe = Regex("""^\d{1,2}:\d{2}( (SA|CH))?$""")

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        if (event.packageName != ZaloNotificationService.ZALO_PKG) return
        val prefs = Prefs(this)
        if (!prefs.isConfigured()) return

        val now = System.currentTimeMillis()
        if (now - lastProcess < 1200) return
        lastProcess = now

        val root = rootInActiveWindow ?: return
        val width = resources.displayMetrics.widthPixels
        val height = resources.displayMetrics.heightPixels

        val texts = ArrayList<Triple<String, Rect, Int>>() // text, bounds, depth
        collect(root, 0, texts)
        if (texts.isEmpty()) return

        // Tên hội thoại: text ngắn nằm cao nhất (vùng header ~ 12% trên)
        val headerLimit = (height * 0.12).toInt()
        val peer = texts
            .filter { it.second.top in 0..headerLimit && it.first.length in 1..40 }
            .minByOrNull { it.second.top }?.first ?: return

        val inputTop = (height * 0.86).toInt() // bỏ vùng ô nhập dưới cùng
        for ((text, bounds, _) in texts) {
            if (bounds.top <= headerLimit || bounds.top >= inputTop) continue
            val t = text.trim()
            if (t.length < 2) continue
            if (t in skip || timeRe.matches(t)) continue
            if (t == peer) continue

            val recalled = t.contains("đã thu hồi", true) || t.contains("đã được thu hồi", true)
            val centerX = (bounds.left + bounds.right) / 2
            val direction = if (centerX > width / 2) "out" else "in"
            // dedup không theo thời gian: đọc lại cùng tin chỉ gửi một lần
            val dedup = "${prefs.deviceId}|a|$peer|${direction}|${t.hashCode()}"
            CaptureQueue.add(this, CapturedMsg(peer, direction, "text", t, now, recalled, dedup))
        }
        UploadService.start(this)
    }

    private fun collect(node: AccessibilityNodeInfo?, depth: Int, out: ArrayList<Triple<String, Rect, Int>>) {
        node ?: return
        val txt = node.text?.toString()
        if (!txt.isNullOrBlank()) {
            val r = Rect()
            node.getBoundsInScreen(r)
            out.add(Triple(txt, r, depth))
        }
        for (i in 0 until node.childCount) collect(node.getChild(i), depth + 1, out)
    }

    override fun onInterrupt() {}

    companion object {
        fun isEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val cn = ComponentName(context, ZaloAccessibilityService::class.java)
            val names = setOf(cn.flattenToString(), cn.flattenToShortString())
            return enabled.split(':').any { e -> names.any { it.equals(e, true) } }
        }
    }
}
