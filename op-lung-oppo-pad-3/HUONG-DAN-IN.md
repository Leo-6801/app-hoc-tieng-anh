# Ốp lưng OPPO Pad 3 – che lưng + 4 góc, giá đỡ gập, nắp che camera

Kích thước máy dùng để dựng: 257,75 × 189,11 × 6,29 mm (số chính thức của OPPO).

## Các file trong thư mục `stl/`
| File | Là gì | Đặt khi in |
|---|---|---|
| `1_op_lung_nguyen_khoi.stl` | Tấm lưng + 4 góc (có trục nắp camera), in một lần (262,5 × 193,8 mm) | Mặt ngoài úp xuống bàn |
| `1a_…nua_trai.stl` + `1b_…nua_phai.stl` | Tấm lưng cắt đôi có mộng đuôi én cho máy bàn 220 mm, dán keo 502 (trục nắp nằm ở nửa phải) | Như trên |
| `2_khung_gia_do.stl` | Khung giá đỡ | Đã xoay sẵn |
| `3_chan_do.stl` | Chân đỡ | Đã xoay sẵn |
| `4_nap_che_cam.stl` | Nắp xoay che camera | Mặt phẳng úp xuống, núm gạt hướng lên |
| `5_chot_nap_cam.stl` | Chốt giữ nắp (ấn vào trục) | Mặt đĩa úp xuống |
| `xem_truoc_…stl` | Chỉ để xem bản lắp ráp, không in | – |

Không file nào cần support.

## Gợi ý in
- Nhựa **PETG** (dẻo, bẻ nhẹ lắp máy không gãy góc). Lớp 0,2 mm, 3–4 lớp thành, đặc 30–40 %.
- Chốt bản lề giá đỡ: cắt một đoạn nhựa in 1,75 mm dài khoảng 81 mm.

## Lắp ráp
**Giá đỡ:** đặt chân đỡ vào khung, luồn đoạn nhựa 1,75 mm xuyên qua lỗ. Thả cụm khung vào ô trống của tấm lưng từ phía trong; lắp máy vào là máy giữ cụm khung không rơi.

**Nắp che camera:**
1. Tra lỗ trục của nắp (`4`) vào trục tròn trên mặt lưng, cạnh lỗ camera.
2. Ấn chốt (`5`) vào lỗ giữa trục cho tới khi đĩa chốt ép nhẹ lên nắp. Chốt ấn càng sâu thì nắp xoay càng cứng; chỉnh sao cho gạt vừa tay mà không tự tụt.
3. Gạt nắp qua tâm camera là **che**, gạt xuống (xoay ~150°) là **mở**. Dùng núm nhỏ ở mép nắp để gạt.

Nắp che và chốt nhô khỏi mặt lưng khoảng 4,4 mm.

## Ba số cần đo lại trên máy thật trước khi in
Sửa ở đầu file `make_case.py` rồi chạy `python3 make_case.py`:
- `TAB_R` – bán kính bo góc máy (đang ước lượng 12 mm).
- `CAM_D` – đường kính lỗ camera (đang 40 mm, đã cộng dư). Nắp che tự rộng theo số này.
- `CAM_FROM_TOP` – tâm camera cách mép trên (đang ước lượng 25 mm).

Nếu cụm camera của máy nhô cao hơn 2 mm, tăng `CV_GAP` để nắp không cấn vào camera.
Nên in thử riêng **một góc** và **vùng camera + nắp** trước khi in cả tấm.

## Tắt nắp che camera
Không muốn nắp che thì sửa `CAM_COVER = False` ở đầu file rồi chạy lại.
