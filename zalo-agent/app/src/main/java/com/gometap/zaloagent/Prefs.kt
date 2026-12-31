package com.gometap.zaloagent

import android.content.Context
import java.util.UUID

/** Cấu hình và trạng thái lưu cục bộ trên máy. */
class Prefs(context: Context) {
    private val p = context.getSharedPreferences("zalo_agent", Context.MODE_PRIVATE)

    /** Địa chỉ server nhận dữ liệu, ví dụ https://zalo.agentalyai.com */
    var serverUrl: String
        get() = p.getString("server_url", "") ?: ""
        set(v) = p.edit().putString("server_url", v.trim().trimEnd('/')).apply()

    /** Mã bí mật khớp với INGEST_TOKEN trên server. */
    var ingestToken: String
        get() = p.getString("ingest_token", "") ?: ""
        set(v) = p.edit().putString("ingest_token", v.trim()).apply()

    /** Tên nhân viên dùng máy này. */
    var employee: String
        get() = p.getString("employee", "") ?: ""
        set(v) = p.edit().putString("employee", v.trim()).apply()

    /** Mã máy cố định, tự sinh lần đầu. */
    val deviceId: String
        get() = p.getString("device_id", null) ?: ("may-" + UUID.randomUUID().toString().take(8)).also {
            p.edit().putString("device_id", it).apply()
        }

    var lastUploadTs: Long
        get() = p.getLong("last_upload_ts", 0)
        set(v) = p.edit().putLong("last_upload_ts", v).apply()

    var lastUploadInfo: String
        get() = p.getString("last_upload_info", "") ?: ""
        set(v) = p.edit().putString("last_upload_info", v).apply()

    fun isConfigured(): Boolean =
        serverUrl.isNotEmpty() && ingestToken.isNotEmpty() && employee.isNotEmpty()
}
