package com.gometap.zaloagent

import android.content.Context
import org.json.JSONObject
import java.io.File

/** Một tin nhắn thu được, chờ đẩy lên server. */
data class CapturedMsg(
    val peer: String,
    val direction: String,   // "in" | "out"
    val msgType: String,     // "text" | "image"
    val content: String,
    val eventTs: Long,
    val recalled: Boolean,
    val dedupKey: String
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("peer", peer)
        put("direction", direction)
        put("msg_type", msgType)
        put("content", content)
        put("event_ts", eventTs)
        put("recalled", recalled)
        put("dedup_key", dedupKey)
    }

    companion object {
        fun fromJson(o: JSONObject) = CapturedMsg(
            o.optString("peer"), o.optString("direction"), o.optString("msg_type", "text"),
            o.optString("content"), o.optLong("event_ts"), o.optBoolean("recalled"),
            o.optString("dedup_key")
        )
    }
}

/**
 * Hàng đợi lưu trên file (JSON lines). Chống trùng gần đây bằng tập trong bộ nhớ;
 * server cũng có khoá chống trùng nên đây chỉ để giảm lưu lượng.
 */
object CaptureQueue {
    private const val MAX_BYTES = 3_000_000L // ~3MB: chặn file phình vô hạn nếu server lỗi lâu
    private val recent = LinkedHashSet<String>()
    private val lock = Any()

    private fun file(ctx: Context) = File(ctx.filesDir, "queue.jsonl")

    fun add(ctx: Context, msg: CapturedMsg): Boolean {
        synchronized(lock) {
            if (recent.contains(msg.dedupKey)) return false
            recent.add(msg.dedupKey)
            while (recent.size > 2000) recent.remove(recent.first())
            val f = file(ctx)
            if (f.exists() && f.length() >= MAX_BYTES) return false // kiểm tra rẻ, không đọc nội dung
            f.appendText(msg.toJson().toString() + "\n")
            return true
        }
    }

    fun takeAll(ctx: Context): List<CapturedMsg> {
        synchronized(lock) {
            val f = file(ctx)
            if (!f.exists()) return emptyList()
            val lines = f.readLines().filter { it.isNotBlank() }
            f.delete()
            return lines.mapNotNull {
                runCatching { CapturedMsg.fromJson(JSONObject(it)) }.getOrNull()
            }
        }
    }

    /** Trả lại hàng đợi khi gửi thất bại. */
    fun requeue(ctx: Context, msgs: List<CapturedMsg>) {
        synchronized(lock) {
            val f = file(ctx)
            val sb = StringBuilder()
            msgs.forEach { sb.append(it.toJson().toString()).append("\n") }
            if (f.exists()) sb.append(f.readText())
            f.writeText(sb.toString())
        }
    }

    fun size(ctx: Context): Int {
        synchronized(lock) {
            val f = file(ctx)
            return if (f.exists()) countLines(f) else 0
        }
    }

    private fun countLines(f: File): Int = f.readLines().count { it.isNotBlank() }
}
