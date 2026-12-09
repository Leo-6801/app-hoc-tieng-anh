-- Zalo Monitor — lược đồ cơ sở dữ liệu (Cloudflare D1 / SQLite)
-- Chạy: wrangler d1 execute zalo-monitor --file=schema.sql

-- Thiết bị công ty được giám sát (mỗi máy một dòng)
CREATE TABLE IF NOT EXISTS devices (
  device_id    TEXT PRIMARY KEY,         -- mã máy (app tự sinh, cố định theo máy)
  employee     TEXT NOT NULL,            -- tên nhân viên dùng máy này
  note         TEXT,                     -- ghi chú (vị trí, số máy...)
  created_ts   INTEGER NOT NULL,         -- thời điểm đăng ký (epoch ms)
  last_seen_ts INTEGER,                  -- lần gửi dữ liệu gần nhất
  active       INTEGER NOT NULL DEFAULT 1 -- 0 = ngưng theo dõi (nhân viên nghỉ)
);

-- Tin nhắn thu được
CREATE TABLE IF NOT EXISTS messages (
  id          INTEGER PRIMARY KEY AUTOINCREMENT,
  device_id   TEXT NOT NULL,
  employee    TEXT NOT NULL,            -- chép lại để lọc nhanh
  peer        TEXT NOT NULL,            -- tên hội thoại/khách hiển thị trên Zalo
  direction   TEXT NOT NULL,           -- 'in' (khách gửi) | 'out' (nhân viên gửi)
  msg_type    TEXT NOT NULL DEFAULT 'text', -- 'text' | 'image'
  content     TEXT,                    -- nội dung chữ (hoặc chú thích ảnh)
  image_key   TEXT,                    -- khoá ảnh trong R2 (nếu là ảnh)
  event_ts    INTEGER,                 -- thời điểm tin xuất hiện trên máy (epoch ms)
  captured_ts INTEGER NOT NULL,        -- thời điểm app bắt được (epoch ms)
  recalled    INTEGER NOT NULL DEFAULT 0, -- 1 nếu sau đó bị thu hồi/xoá
  dedup_key   TEXT                     -- khoá chống trùng (device + peer + ts + hash)
);

CREATE UNIQUE INDEX IF NOT EXISTS idx_messages_dedup ON messages(dedup_key);
CREATE INDEX IF NOT EXISTS idx_messages_emp_peer ON messages(employee, peer, event_ts);
CREATE INDEX IF NOT EXISTS idx_messages_device ON messages(device_id, captured_ts);
