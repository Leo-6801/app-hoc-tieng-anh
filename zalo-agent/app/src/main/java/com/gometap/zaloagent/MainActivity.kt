package com.gometap.zaloagent

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var status: TextView
    private lateinit var eServer: EditText
    private lateinit var eToken: EditText
    private lateinit var eEmp: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)

        val pad = dp(16)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        root.addView(TextView(this).apply {
            text = "Zalo Agent"
            textSize = 22f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })

        // Banner minh bạch
        root.addView(TextView(this).apply {
            text = "Thiết bị công ty được giám sát hội thoại Zalo phục vụ quản lý chất lượng tư vấn. " +
                    "Chỉ dùng trên máy công ty, nhân viên đã được thông báo và đồng ý. " +
                    "Dùng việc riêng, vui lòng dùng máy cá nhân."
            setBackgroundColor(Color.parseColor("#3A2A12"))
            setTextColor(Color.parseColor("#F0D9A8"))
            setPadding(dp(12), dp(10), dp(12), dp(10))
            textSize = 12.5f
        }, lp(top = dp(10)))

        eServer = field(root, "Địa chỉ server (vd https://zalo.agentalyai.com)", prefs.serverUrl, InputType.TYPE_TEXT_VARIATION_URI)
        eToken = field(root, "Mã kết nối (INGEST_TOKEN)", prefs.ingestToken, InputType.TYPE_TEXT_VARIATION_PASSWORD or InputType.TYPE_CLASS_TEXT)
        eEmp = field(root, "Tên nhân viên dùng máy này", prefs.employee, InputType.TYPE_CLASS_TEXT)

        root.addView(Button(this).apply {
            text = "Lưu cấu hình"
            setOnClickListener { save() }
        }, lp(top = dp(8)))

        root.addView(divider())

        root.addView(Button(this).apply {
            text = "1. Bật quyền NGHE THÔNG BÁO"
            setOnClickListener { startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")) }
        }, lp(top = dp(10)))

        root.addView(Button(this).apply {
            text = "2. Bật TRỢ NĂNG (đọc hội thoại)"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }, lp(top = dp(8)))

        root.addView(Button(this).apply {
            text = "3. Bắt đầu / tiếp tục đồng bộ"
            setOnClickListener {
                if (!prefs.isConfigured()) { toast("Chưa đủ cấu hình"); return@setOnClickListener }
                UploadService.start(this@MainActivity); refresh()
            }
        }, lp(top = dp(8)))

        root.addView(divider())

        status = TextView(this).apply { textSize = 13f; setPadding(0, dp(8), 0, 0) }
        root.addView(status)

        setContentView(ScrollView(this).apply { addView(root) })

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    override fun onResume() { super.onResume(); refresh() }

    private fun save() {
        prefs.serverUrl = eServer.text.toString()
        prefs.ingestToken = eToken.text.toString()
        prefs.employee = eEmp.text.toString()
        toast("Đã lưu")
        refresh()
    }

    private fun refresh() {
        val notif = if (ZaloNotificationService.isEnabled(this)) "✓ Bật" else "✗ Chưa bật"
        val a11y = if (ZaloAccessibilityService.isEnabled(this)) "✓ Bật" else "✗ Chưa bật"
        val last = if (prefs.lastUploadTs > 0)
            java.text.SimpleDateFormat("HH:mm:ss dd/MM", java.util.Locale.US).format(java.util.Date(prefs.lastUploadTs))
        else "chưa có"
        status.text = """
            Mã máy: ${prefs.deviceId}
            Nghe thông báo: $notif
            Trợ năng: $a11y
            Tin đang chờ gửi: ${CaptureQueue.size(this)}
            Lần gửi gần nhất: $last  ${prefs.lastUploadInfo}
        """.trimIndent()
    }

    // ---- helpers ----
    private fun field(parent: LinearLayout, hint: String, value: String, inputType: Int): EditText {
        parent.addView(TextView(this).apply { text = hint; textSize = 12f; setPadding(0, dp(10), 0, dp(2)) })
        val e = EditText(this).apply {
            setText(value); this.inputType = inputType; setSingleLine(true)
        }
        parent.addView(e, lp())
        return e
    }

    private fun divider() = View(this).apply {
        setBackgroundColor(Color.parseColor("#33FFFFFF"))
        layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, dp(1)).apply { topMargin = dp(14) }
    }

    private fun lp(top: Int = 0) = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = top }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}
