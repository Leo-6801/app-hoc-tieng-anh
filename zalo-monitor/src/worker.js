/**
 * Zalo Monitor — server + dashboard (Cloudflare Worker)
 *
 * Công cụ GIÁM SÁT NỘI BỘ MINH BẠCH cho máy công ty.
 * Điều kiện sử dụng hợp pháp (bắt buộc):
 *   - Chỉ cài trên thiết bị do công ty sở hữu.
 *   - Nhân viên đã được thông báo bằng văn bản và đồng ý (Nghị định 13).
 *   - App trên máy chạy công khai, không ẩn mình.
 *
 * Gồm:
 *   - POST /api/ingest : app Android gửi tin nhắn thu được (xác thực bằng INGEST_TOKEN)
 *   - GET  /           : đăng nhập chủ doanh nghiệp
 *   - GET  /dashboard  : xem hội thoại từng nhân viên
 *   - GET  /thread     : xem chi tiết một cuộc trò chuyện
 *   - GET  /img/:key   : xem ảnh (từ R2)
 */

const enc = new TextEncoder();

// ---------- tiện ích ----------
const esc = (s) =>
  String(s ?? "").replace(/[&<>"']/g, (c) =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c])
  );

const html = (body, title = "Zalo Monitor") =>
  new Response(
    `<!doctype html><html lang="vi"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>${esc(title)}</title>
<style>
:root{--bg:#0f141b;--card:#18212e;--line:#273449;--ink:#e6edf4;--mut:#8aa0b6;--acc:#2d7ef7;--in:#1f6f54;--out:#2a4a7a}
*{box-sizing:border-box}body{margin:0;background:var(--bg);color:var(--ink);font-family:"Segoe UI",system-ui,Arial,sans-serif;font-size:15px}
a{color:var(--acc);text-decoration:none}a:hover{text-decoration:underline}
.wrap{max-width:900px;margin:0 auto;padding:18px}
.top{display:flex;align-items:center;justify-content:space-between;padding:12px 18px;background:var(--card);border-bottom:1px solid var(--line)}
.top b{font-size:17px}
.card{background:var(--card);border:1px solid var(--line);border-radius:12px;padding:16px;margin:12px 0}
input,select,button{font:inherit;color:var(--ink);background:#0f1722;border:1px solid var(--line);border-radius:8px;padding:9px 12px}
button{background:var(--acc);border-color:var(--acc);color:#fff;cursor:pointer;font-weight:600}
button:hover{opacity:.92}
table{width:100%;border-collapse:collapse}td,th{text-align:left;padding:9px 10px;border-bottom:1px solid var(--line)}
th{color:var(--mut);font-weight:600;font-size:13px}
.mut{color:var(--mut)}.pill{display:inline-block;padding:1px 8px;border-radius:20px;font-size:12px;background:#223}
.msg{max-width:72%;padding:8px 12px;border-radius:12px;margin:6px 0;line-height:1.35;word-wrap:break-word}
.msg.in{background:var(--in);margin-right:auto;border-bottom-left-radius:3px}
.msg.out{background:var(--out);margin-left:auto;border-bottom-right-radius:3px}
.msg .t{display:block;font-size:11px;color:#cdd8e6;opacity:.8;margin-top:4px}
.recall{opacity:.6;font-style:italic}
.row{display:flex;gap:10px;flex-wrap:wrap;align-items:center}
.warn{background:#3a2a12;border:1px solid #6b4a1a;color:#f0d9a8;border-radius:10px;padding:10px 14px;font-size:13px}
</style></head><body>${body}</body></html>`,
    { headers: { "content-type": "text/html; charset=utf-8" }, status: 200 }
  );

// ---------- chữ ký cookie (HMAC) ----------
async function hmac(secret, data) {
  const key = await crypto.subtle.importKey(
    "raw", enc.encode(secret), { name: "HMAC", hash: "SHA-256" }, false, ["sign"]
  );
  const sig = await crypto.subtle.sign("HMAC", key, enc.encode(data));
  return btoa(String.fromCharCode(...new Uint8Array(sig)));
}
async function makeSession(secret) {
  const exp = Date.now() + 1000 * 60 * 60 * 12; // 12 giờ
  const payload = `owner.${exp}`;
  return `${payload}.${await hmac(secret, payload)}`;
}
async function checkSession(secret, cookie) {
  if (!cookie) return false;
  const m = cookie.match(/(?:^|;\s*)sess=([^;]+)/);
  if (!m) return false;
  const val = decodeURIComponent(m[1]);
  const parts = val.split(".");
  if (parts.length !== 3) return false;
  const [who, exp, sig] = parts;
  if (who !== "owner" || Number(exp) < Date.now()) return false;
  const expect = await hmac(secret, `${who}.${exp}`);
  return sig === expect;
}
// so sánh chuỗi tránh rò rỉ thời gian
function safeEqual(a, b) {
  a = enc.encode(a); b = enc.encode(b);
  if (a.length !== b.length) return false;
  let r = 0;
  for (let i = 0; i < a.length; i++) r |= a[i] ^ b[i];
  return r === 0;
}

// ---------- handlers ----------
async function handleIngest(req, env) {
  const token = req.headers.get("x-ingest-token") || "";
  if (!env.INGEST_TOKEN || !safeEqual(token, env.INGEST_TOKEN)) {
    return new Response(JSON.stringify({ ok: false, error: "unauthorized" }), {
      status: 401, headers: { "content-type": "application/json" },
    });
  }
  let body;
  try { body = await req.json(); } catch { return json({ ok: false, error: "bad json" }, 400); }
  const { device_id, employee, messages } = body || {};
  if (!device_id || !Array.isArray(messages)) return json({ ok: false, error: "missing fields" }, 400);

  const now = Date.now();
  // cập nhật/ghi nhận thiết bị
  await env.DB.prepare(
    `INSERT INTO devices (device_id, employee, created_ts, last_seen_ts, active)
     VALUES (?1, ?2, ?3, ?3, 1)
     ON CONFLICT(device_id) DO UPDATE SET last_seen_ts=?3, employee=COALESCE(?2, employee)`
  ).bind(device_id, employee || "?", now).run();

  let saved = 0;
  const stmt = env.DB.prepare(
    `INSERT OR IGNORE INTO messages
     (device_id, employee, peer, direction, msg_type, content, image_key, event_ts, captured_ts, recalled, dedup_key)
     VALUES (?1,?2,?3,?4,?5,?6,?7,?8,?9,?10,?11)`
  );
  const batch = [];
  for (const m of messages) {
    const peer = (m.peer || "?").slice(0, 200);
    const dir = m.direction === "out" ? "out" : "in";
    const type = m.msg_type === "image" ? "image" : "text";
    const content = (m.content || "").slice(0, 8000);
    const ev = Number(m.event_ts) || now;
    const dedup = m.dedup_key || `${device_id}|${peer}|${ev}|${content.slice(0, 40)}`;
    batch.push(stmt.bind(device_id, employee || "?", peer, dir, type, content,
      m.image_key || null, ev, now, m.recalled ? 1 : 0, dedup));
    saved++;
  }
  if (batch.length) await env.DB.batch(batch);
  return json({ ok: true, received: messages.length, saved });
}

function json(obj, status = 200) {
  return new Response(JSON.stringify(obj), {
    status, headers: { "content-type": "application/json" },
  });
}

function loginPage(msg) {
  return html(`<div class="wrap">
    <div class="card" style="max-width:380px;margin:60px auto">
      <h2 style="margin:0 0 4px">Zalo Monitor</h2>
      <p class="mut" style="margin:0 0 16px">Đăng nhập quản trị</p>
      ${msg ? `<p class="warn">${esc(msg)}</p>` : ""}
      <form method="POST" action="/login">
        <input name="password" type="password" placeholder="Mật khẩu" style="width:100%;margin-bottom:10px" autofocus>
        <button style="width:100%">Đăng nhập</button>
      </form>
    </div></div>`, "Đăng nhập — Zalo Monitor");
}

async function dashboard(env, url) {
  const empFilter = url.searchParams.get("emp") || "";
  const where = empFilter ? "WHERE employee = ?1" : "";
  const bind = empFilter ? [empFilter] : [];

  const emps = await env.DB.prepare(
    `SELECT employee, COUNT(*) n, MAX(captured_ts) last FROM messages GROUP BY employee ORDER BY last DESC`
  ).all();

  const convos = await env.DB.prepare(
    `SELECT employee, peer, COUNT(*) n,
            MAX(event_ts) last,
            SUM(CASE WHEN recalled=1 THEN 1 ELSE 0 END) recalls
     FROM messages ${where}
     GROUP BY employee, peer ORDER BY last DESC LIMIT 300`
  ).bind(...bind).all();

  const fmt = (ts) => ts ? new Date(ts).toLocaleString("vi-VN") : "";
  const empChips = (emps.results || []).map(e =>
    `<a class="pill" href="/dashboard?emp=${encodeURIComponent(e.employee)}">${esc(e.employee)} (${e.n})</a>`
  ).join(" ");

  const rows = (convos.results || []).map(c => `
    <tr>
      <td>${esc(c.employee)}</td>
      <td><a href="/thread?emp=${encodeURIComponent(c.employee)}&peer=${encodeURIComponent(c.peer)}">${esc(c.peer)}</a></td>
      <td>${c.n}</td>
      <td>${c.recalls ? `<span class="pill" style="background:#512">${c.recalls} thu hồi</span>` : ""}</td>
      <td class="mut">${fmt(c.last)}</td>
    </tr>`).join("");

  return html(`
    <div class="top"><b>Zalo Monitor</b><a href="/logout">Đăng xuất</a></div>
    <div class="wrap">
      <div class="warn">Công cụ giám sát nội bộ trên máy công ty. Chỉ dùng khi nhân viên đã được thông báo và đồng ý bằng văn bản.</div>
      <div class="card">
        <div class="row" style="justify-content:space-between">
          <div><b>Nhân viên:</b> <a class="pill" href="/dashboard">Tất cả</a> ${empChips}</div>
        </div>
      </div>
      <div class="card">
        <h3 style="margin:0 0 8px">Hội thoại ${empFilter ? "— " + esc(empFilter) : ""}</h3>
        <table>
          <tr><th>Nhân viên</th><th>Khách / hội thoại</th><th>Số tin</th><th></th><th>Gần nhất</th></tr>
          ${rows || `<tr><td colspan="5" class="mut">Chưa có dữ liệu. App trên máy chưa gửi gì về.</td></tr>`}
        </table>
      </div>
    </div>`, "Dashboard — Zalo Monitor");
}

async function thread(env, url) {
  const emp = url.searchParams.get("emp") || "";
  const peer = url.searchParams.get("peer") || "";
  const res = await env.DB.prepare(
    `SELECT direction, msg_type, content, image_key, event_ts, recalled
     FROM messages WHERE employee=?1 AND peer=?2 ORDER BY event_ts ASC, id ASC LIMIT 2000`
  ).bind(emp, peer).all();

  const fmt = (ts) => ts ? new Date(ts).toLocaleString("vi-VN") : "";
  const bubbles = (res.results || []).map(m => {
    const body = m.msg_type === "image" && m.image_key
      ? `<img src="/img/${encodeURIComponent(m.image_key)}" style="max-width:100%;border-radius:8px">`
      : esc(m.content);
    return `<div class="msg ${m.direction === "out" ? "out" : "in"} ${m.recalled ? "recall" : ""}">
      ${m.recalled ? "🗑 (đã thu hồi) " : ""}${body}
      <span class="t">${fmt(m.event_ts)}</span></div>`;
  }).join("");

  return html(`
    <div class="top"><b><a href="/dashboard">← Dashboard</a></b><a href="/logout">Đăng xuất</a></div>
    <div class="wrap">
      <div class="card">
        <div class="row" style="justify-content:space-between">
          <div><b>${esc(peer)}</b><div class="mut">Nhân viên: ${esc(emp)}</div></div>
        </div>
      </div>
      <div class="card">${bubbles || `<p class="mut">Chưa có tin.</p>`}</div>
    </div>`, `${esc(peer)} — Zalo Monitor`);
}

// ---------- router ----------
export default {
  async fetch(req, env) {
    const url = new URL(req.url);
    const path = url.pathname;
    const cookie = req.headers.get("cookie") || "";

    // API cho app Android
    if (path === "/api/ingest" && req.method === "POST") return handleIngest(req, env);

    // Đăng nhập
    if (path === "/login" && req.method === "POST") {
      const form = await req.formData();
      const pw = form.get("password") || "";
      if (env.OWNER_PASSWORD && safeEqual(pw, env.OWNER_PASSWORD)) {
        const sess = await makeSession(env.SESSION_SECRET || "dev-secret");
        return new Response(null, {
          status: 302,
          headers: {
            "location": "/dashboard",
            "set-cookie": `sess=${encodeURIComponent(sess)}; HttpOnly; Secure; SameSite=Lax; Path=/; Max-Age=43200`,
          },
        });
      }
      return loginPage("Sai mật khẩu.");
    }
    if (path === "/logout") {
      return new Response(null, {
        status: 302,
        headers: { "location": "/", "set-cookie": "sess=; Path=/; Max-Age=0" },
      });
    }

    const authed = await checkSession(env.SESSION_SECRET || "dev-secret", cookie);

    if (path === "/" ) return authed ? Response.redirect(url.origin + "/dashboard", 302) : loginPage();
    if (!authed) return loginPage();

    if (path === "/dashboard") return dashboard(env, url);
    if (path === "/thread") return thread(env, url);
    if (path.startsWith("/img/")) {
      const key = decodeURIComponent(path.slice(5));
      const obj = await env.IMAGES.get(key);
      if (!obj) return new Response("not found", { status: 404 });
      return new Response(obj.body, { headers: { "content-type": obj.httpMetadata?.contentType || "image/jpeg" } });
    }

    return new Response("Not found", { status: 404 });
  },
};
