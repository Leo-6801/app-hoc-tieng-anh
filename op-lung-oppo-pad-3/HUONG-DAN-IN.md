# Ốp lưng OPPO Pad 3 – chỉ che lưng + 4 góc, có giá đỡ gập

Kích thước máy dùng để dựng: 257,75 × 189,11 × 6,29 mm (số chính thức của OPPO).

## Các file trong thư mục `stl/`
| File | Là gì | Đặt khi in |
|---|---|---|
| `1_op_lung_nguyen_khoi.stl` | Tấm lưng + 4 góc, in một lần (262,5 × 193,8 mm) | Mặt ngoài úp xuống bàn in |
| `1a_…nua_trai.stl` + `1b_…nua_phai.stl` | Cùng tấm lưng, cắt đôi có mộng đuôi én để in trên máy bàn 220 mm, dán lại bằng keo 502 | Như trên |
| `2_khung_gia_do.stl` | Khung giá đỡ, lắp vào ô trống ở lưng | Đã xoay sẵn |
| `3_chan_do.stl` | Chân đỡ | Đã xoay sẵn |
| `xem_truoc_…stl` | Chỉ để xem bản lắp ráp, không in | – |

Không file nào cần support.

## Gợi ý in
- Nhựa **PETG** (dẻo hơn PLA, bẻ nhẹ để lắp máy không gãy góc). Lớp 0,2 mm, 3–4 lớp thành, đặc 30–40 %.
- Chốt bản lề: cắt một đoạn nhựa in 1,75 mm dài khoảng 81 mm.

## Lắp ráp
1. Đặt chân đỡ vào khung, luồn chốt nhựa xuyên qua lỗ ở thành khung và chân đỡ.
2. Thả cụm khung vào ô trống của tấm lưng **từ phía trong** (phía máy). Vành khung nằm trong rãnh.
3. Lắp máy vào ốp: cho 3 góc vào trước, bẻ nhẹ ốp để góc cuối ôm vào. Máy sẽ giữ cụm khung không rơi ra.

## Ba số cần đo lại trên máy thật trước khi in
Sửa ở đầu file `make_case.py` rồi chạy `python3 make_case.py`:
- `TAB_R` – bán kính bo góc máy (đang ước lượng 12 mm).
- `CAM_D` – đường kính lỗ camera (đang để 40 mm, đã cộng dư).
- `CAM_FROM_TOP` – tâm camera cách mép trên (đang ước lượng 25 mm).

Nên in thử riêng **một góc** và **vùng camera** trước khi in cả tấm.
