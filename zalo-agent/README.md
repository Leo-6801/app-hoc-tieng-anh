# Zalo Agent — app giám sát hội thoại Zalo (máy công ty)

App Android cài trên **máy công ty**, đọc hội thoại Zalo và gửi về server
`zalo-monitor` để chủ doanh nghiệp xem trên dashboard.

> ⚠️ **Điều kiện sử dụng hợp pháp (bắt buộc):**
> - Chỉ cài trên thiết bị do công ty sở hữu.
> - Nhân viên đã được **thông báo bằng văn bản** và đồng ý (Nghị định 13/2023).
> - App chạy **công khai** (hiện icon, hiện thông báo thường trực), không ẩn mình.
>
> App cố tình **không có chế độ ẩn**. Nếu cần giấu nhân viên thì không được dùng.

---

## Cách hoạt động

Thu tin bằng hai cơ chế, bổ sung cho nhau:

1. **Nghe thông báo (Notification Listener):** bắt tin ngay khi có thông báo Zalo.
   Giữ được cả tin sau đó bị thu hồi (vì thông báo đã hiện trước đó).
2. **Trợ năng (Accessibility):** đọc nội dung hội thoại Zalo đang mở trên màn hình,
   đầy đủ hơn thông báo. Phân biệt khách gửi / nhân viên gửi theo vị trí bong bóng.

Tin thu được xếp hàng cục bộ rồi **đẩy lên server theo lô** (mỗi ~12 giây) qua
`POST /api/ingest`, kèm mã bí mật `INGEST_TOKEN`.

---

## Cài trên mỗi máy công ty

1. Tải file `ZaloAgent-v0.1.x.apk` (từ mục Releases, do GitHub Actions build) và cài.
2. Mở app, nhập:
   - **Địa chỉ server**: ví dụ `https://zalo.agentalyai.com` (hoặc link `*.workers.dev` khi chưa gắn tên miền).
   - **Mã kết nối**: đúng `INGEST_TOKEN` đã đặt trên server.
   - **Tên nhân viên** dùng máy này.
   - Bấm **Lưu cấu hình**.
3. Bấm **1. Bật quyền NGHE THÔNG BÁO** → tìm "Zalo Agent" → bật.
4. Bấm **2. Bật TRỢ NĂNG** → tìm "Zalo Agent" → bật.
5. Bấm **3. Bắt đầu đồng bộ**.
6. Màn hình chính hiển thị trạng thái: hai quyền đã bật chưa, số tin đang chờ, lần gửi gần nhất.

Nên tắt tối ưu pin cho app (để hệ thống không giết dịch vụ nền) trong
Cài đặt → Pin → Zalo Agent → Không giới hạn.

---

## Giới hạn đã biết (bản 0.1)

- **Trợ năng đọc theo giao diện Zalo** nên khi Zalo cập nhật lớn có thể phải chỉnh lại
  cách tách tên khách / hướng tin.
- **Ảnh** chưa được tải lên (bản sau). Hiện chỉ thu chữ.
- Tin cũ *trước khi* cài app không lấy lại được.
- Phân biệt khách/nhân viên theo vị trí bong bóng — có thể sai ở một số bố cục; sẽ tinh chỉnh.

---

## Liên quan

- Server + dashboard: thư mục `../zalo-monitor`.
- Nền kỹ thuật tham khảo từ `../leo-connect`.
