# Zalo Monitor — server + dashboard

Server nhận hội thoại Zalo do app Android (trên **máy công ty**) gửi về, lưu vào
cơ sở dữ liệu riêng, và cho chủ doanh nghiệp xem trên một trang quản trị.

Chạy trên **Cloudflare Workers + D1 + R2** — gói miễn phí là đủ cho quy mô nhỏ.

> ⚠️ **Điều kiện sử dụng hợp pháp (bắt buộc):**
> - Chỉ cài trên thiết bị do công ty sở hữu.
> - Nhân viên đã được **thông báo bằng văn bản** và đồng ý (Nghị định 13/2023).
> - App trên máy chạy công khai, không ẩn mình.
>
> Đây là công cụ giám sát nội bộ minh bạch, không phải phần mềm theo dõi lén.

---

## Phần này tách biệt hoàn toàn với trang giới thiệu agentalyai.com

- Nó là một Worker riêng, database riêng, không đụng gì tới trang chính.
- Chỉ ở **bước cuối** mới thêm một bản ghi DNS mới `zalo.agentalyai.com` trong
  Cloudflare, trỏ về Worker này. Các bản ghi cũ giữ nguyên.

---

## Các bước cài (chạy một lần)

Cần cài Node.js trên máy, rồi:

```bash
cd zalo-monitor
npm install
npx wrangler login          # đăng nhập tài khoản Cloudflare của bạn
```

### 1. Tạo cơ sở dữ liệu
```bash
npx wrangler d1 create zalo-monitor
```
Lệnh này in ra một `database_id`. Mở `wrangler.toml`, thay
`DIEN_DATABASE_ID_VAO_DAY` bằng id đó.

Tạo bảng:
```bash
npx wrangler d1 execute zalo-monitor --remote --file=schema.sql
```

### 2. Tạo kho ảnh
```bash
npx wrangler r2 bucket create zalo-monitor-images
```

### 3. Đặt 3 biến bí mật
```bash
npx wrangler secret put OWNER_PASSWORD   # mật khẩu bạn dùng để đăng nhập dashboard
npx wrangler secret put INGEST_TOKEN     # mã bí mật để app Android gửi dữ liệu (chuỗi dài, ngẫu nhiên)
npx wrangler secret put SESSION_SECRET   # chuỗi ngẫu nhiên bất kỳ để ký cookie đăng nhập
```
Gợi ý tạo chuỗi ngẫu nhiên: `openssl rand -hex 32`

### 4. Đưa lên chạy
```bash
npx wrangler deploy
```
Xong sẽ có địa chỉ dạng `https://zalo-monitor.<tên>.workers.dev`.
Mở lên, đăng nhập bằng `OWNER_PASSWORD` để kiểm tra.

### 5. (Bước cuối) Gắn tên miền riêng
Trong Cloudflare dashboard → Workers & Pages → `zalo-monitor` → **Settings → Domains & Routes**
→ Add → nhập `zalo.agentalyai.com`. Cloudflare tự thêm bản ghi DNS.
Trang `agentalyai.com` không bị ảnh hưởng.

---

## API cho app Android

`POST /api/ingest`
Header: `X-Ingest-Token: <INGEST_TOKEN>`
Body JSON:
```json
{
  "device_id": "may-01",
  "employee": "Nguyễn Văn A",
  "messages": [
    {
      "peer": "Khách Hoa",
      "direction": "in",
      "msg_type": "text",
      "content": "Shop còn hàng không ạ?",
      "event_ts": 1733730000000,
      "recalled": false
    }
  ]
}
```

- `direction`: `in` = khách gửi, `out` = nhân viên gửi.
- `recalled`: `true` nếu tin này sau đó bị thu hồi.
- Chống trùng tự động theo `device_id + peer + thời điểm + nội dung`.

---

## Trạng thái

- [x] Server nhận dữ liệu + lưu D1
- [x] Dashboard đăng nhập, xem hội thoại theo nhân viên, đánh dấu tin thu hồi
- [x] Xem ảnh từ R2
- [ ] App Android gom tin (bước kế tiếp — dựa trên nền Leo Connect)
- [ ] Upload ảnh từ app lên R2
- [ ] Phân quyền nhiều tài khoản xem (hiện 1 mật khẩu chủ)
