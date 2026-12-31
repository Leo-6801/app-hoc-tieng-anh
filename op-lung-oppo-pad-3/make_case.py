"""Ốp lưng OPPO Pad 3: chỉ che mặt lưng + 4 góc, có giá đỡ gập liền.

Chạy:  python3 make_case.py
Sinh ra các file STL trong thư mục stl/. Mọi số đo đều tính bằng mm.
Sửa các THAM SỐ bên dưới rồi chạy lại để đổi kích thước.
"""
import math, os
import numpy as np
import trimesh
from manifold3d import Manifold, CrossSection, JoinType

# ───────────── THAM SỐ MÁY (đo lại trên máy thật nếu được) ─────────────
TAB_W = 257.75      # chiều dài máy (cạnh dài)            – số chính thức của OPPO
TAB_H = 189.11      # chiều rộng máy (cạnh ngắn)          – số chính thức của OPPO
TAB_T = 6.29        # độ dày máy                          – số chính thức của OPPO
TAB_R = 12.0        # bán kính bo góc máy                 – ƯỚC LƯỢNG, cần đo
CAM_D = 30.0        # đường kính lỗ camera (đã cộng dư)   – ƯỚC LƯỢNG, cần đo
CAM_FROM_TOP = 29.0 # tâm camera cách mép trên            – ƯỚC LƯỢNG, cần đo
CAM_X_OFFSET = 0.0  # tâm camera lệch khỏi giữa máy (+ là sang phải khi nhìn từ lưng)

# ───────────── THAM SỐ ỐP ─────────────
CLEAR = 0.35        # khe hở giữa máy và ốp (mỗi bên)
PLATE_T = 2.0       # độ dày tấm lưng
WALL_T = 1.2        # độ dày thành góc
CORNER_L = 15.0     # mỗi góc ôm dọc cạnh bao nhiêu mm
LIP_IN = 0.8        # gờ giữ máy nhô vào mặt trước
LIP_FLAT = 0.4      # phần gờ phẳng phía trên
BOT_CLIP_Y0 = 4.0   # 2 ngàm dưới bắt đầu cách mép dưới máy bao nhiêu (cạnh dưới để trống cho bàn phím)
BOT_CLIP_L = 24.0   # chiều dài 2 ngàm dưới, chạy dọc 2 cạnh bên
BOT_CUT = 2.0       # tấm lưng lùi vào so với mép dưới máy
BOT_BEVEL = 1.0     # vát mỏng mép dưới tấm lưng

# ───────────── THAM SỐ GIÁ ĐỠ ─────────────
STAND_W = 70.0      # bề ngang chân đỡ
STAND_L = 90.0      # chiều dài chân đỡ (từ trục bản lề tới đầu tự do)
STAND_T = 4.0       # độ dày chân đỡ
STAND_ANGLE = 45.0  # góc mở tối đa của chân đỡ (độ)
STAND_FROM_BOTTOM = 8.0  # mép dưới cụm giá đỡ cách mép dưới máy
PIN_D = 1.75        # chốt bản lề = một đoạn nhựa in 1.75 mm
GAP = 0.4           # khe hở các chi tiết chuyển động

# ───────────── THAM SỐ NẮP CHE CAMERA (xoay qua là che, xoay lại là mở) ─────────────
CAM_COVER = True
CV_T = 1.8          # độ dày nắp che
CV_GAP = 0.6        # khe hở nắp che với mặt lưng (chỗ nắp xoay)
CV_OVER = 3.0       # nắp che rộng hơn lỗ camera mỗi bên bao nhiêu
CV_ARM = 27.0       # khoảng cách từ trục xoay tới tâm camera
CV_OPEN_ANGLE = -150.0   # xoay bao nhiêu độ thì mở hẳn camera
CV_HOLE_R = 2.85    # lỗ trục trên nắp (xoay lỏng)
CV_HUB_R = 6.5      # bán kính bầu che quanh trục
CV_NUB_R = 3.0      # núm gạt bằng ngón tay
POST_R = 2.6        # trục xoay (mảnh rời, cắm từ phía trong ra)
POST_HEAD_R = 5.0   # mũ trục, nằm chìm trong mặt trong của tấm lưng
POST_HOLE_R = 1.1   # lỗ giữa trục để cắm chốt nắp
CAP_R = 4.2         # mũ chốt giữ nắp
CAP_T = 1.2         # độ dày mũ chốt
CAP_PEG_R = 1.0     # chân chốt cắm vào trục (ấn chặt)

SEG = 96
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "stl")


def rrect(w, h, r, x=0.0, y=0.0):
    r = min(r, w / 2 - 0.01, h / 2 - 0.01)
    return (CrossSection.square([w - 2 * r, h - 2 * r]).translate([x + r, y + r])
            .offset(r, JoinType.Round, 2.0, SEG))


def rect(x0, y0, x1, y1):
    return CrossSection.square([x1 - x0, y1 - y0]).translate([x0, y0])


def ext(cs, z0, z1):
    return Manifold.extrude(cs, z1 - z0).translate([0, 0, z0])


def box(x0, y0, z0, x1, y1, z1):
    return Manifold.cube([x1 - x0, y1 - y0, z1 - z0]).translate([x0, y0, z0])


def cyl_x(x0, x1, y, z, r):
    return (Manifold.cylinder(x1 - x0, r, r, 48).rotate([0, 90, 0]).translate([x0, y, z]))


def cyl_z(x, y, z0, z1, r, seg=SEG):
    return Manifold.cylinder(z1 - z0, r, r, seg).translate([x, y, z0])


def save(m, name):
    mesh = m.to_mesh()
    tm = trimesh.Trimesh(vertices=np.asarray(mesh.vert_properties)[:, :3],
                         faces=np.asarray(mesh.tri_verts), process=True)
    os.makedirs(OUT, exist_ok=True)
    tm.export(os.path.join(OUT, name))
    ex = tm.extents
    print(f"{name:34s} {ex[0]:7.1f} x {ex[1]:6.1f} x {ex[2]:5.1f} mm  "
          f"{tm.volume/1000:6.1f} cm3  kín nước={tm.is_watertight}")
    return tm


# ───────────── Toạ độ chung: z=0 là mặt ngoài tấm lưng, máy nằm ở z>PLATE_T ─────────────
PW, PH, PR = TAB_W + 2 * CLEAR, TAB_H + 2 * CLEAR, TAB_R + CLEAR
pocket = rrect(PW, PH, PR)
outer = pocket.offset(WALL_T, JoinType.Round, 2.0, SEG)
t, L = WALL_T + 1, CORNER_L
_y0, _y1 = CLEAR + BOT_CLIP_Y0, CLEAR + BOT_CLIP_Y0 + BOT_CLIP_L
corners = (rect(-t, _y0, 6.0, _y1) + rect(PW - 6.0, _y0, PW + t, _y1)
           + rect(-t, PH - L, L, PH + t) + rect(PW - L, PH - L, PW + t, PH + t))

# cụm giá đỡ
SIDE_W, END_W, BACK_W, TAIL = 5.0, 4.0, 3.0, 5.0
FLOOR_T, FLANGE, FL_T = 1.0, 4.0, 1.0
AX_F = 3.2                                  # trục bản lề cách sàn khung
MW = STAND_W + 2 * GAP + 2 * SIDE_W
ML = END_W + 0.5 + STAND_L + TAIL + 0.6 + BACK_W
MX0, MY0 = (PW - MW) / 2, STAND_FROM_BOTTOM + CLEAR
Z_FLOOR = PLATE_T - FLOOR_T
Z_AX = Z_FLOOR - AX_F
BAR_R = STAND_T / 2
HB = -(Z_AX - BAR_R)                        # cụm giá đỡ nhô ra khỏi mặt lưng
Y_AX = MY0 + END_W + 0.5 + STAND_L
body2d = rrect(MW, ML, 3.0, MX0, MY0)

# nắp che camera: toạ độ & tầng z (mặt ngoài z=0, nhô ra là z âm)
CAM_X = PW / 2 + CAM_X_OFFSET
CAM_Y = PH - CLEAR - CAM_FROM_TOP
PIV_X, PIV_Y = CAM_X - CV_ARM, CAM_Y
ZC1 = -CV_GAP                 # mặt nắp phía trong (gần lưng)
ZC0 = -(CV_GAP + CV_T)        # mặt nắp phía ngoài
POST_BOT = ZC0 - 0.8         # đáy trục xoay
CAP_TOP, CAP_BOT = POST_BOT, POST_BOT - CAP_T
CV_DISC_R = CAM_D / 2 + CV_OVER


def build_cam_pin():
    """Trục xoay rời: mũ nằm chìm ở mặt trong tấm lưng (máy đè lên giữ lại), thân xuyên ra ngoài."""
    pin = cyl_z(PIV_X, PIV_Y, PLATE_T - 1.0, PLATE_T, POST_HEAD_R)
    pin += cyl_z(PIV_X, PIV_Y, POST_BOT, PLATE_T - 1.0, POST_R)
    return pin - cyl_z(PIV_X, PIV_Y, POST_BOT - 0.1, -0.3, POST_HOLE_R, 48)


def build_cam_cover():
    disc = CrossSection.circle(CV_DISC_R, SEG).translate([CAM_X, CAM_Y])
    hub = CrossSection.circle(CV_HUB_R, SEG).translate([PIV_X, PIV_Y])
    arm = rect(PIV_X, CAM_Y - 5, CAM_X, CAM_Y + 5)
    cov2d = (disc + hub + arm) - CrossSection.circle(CV_HOLE_R, 48).translate([PIV_X, PIV_Y])
    cover = ext(cov2d, ZC0, ZC1)
    cover += cyl_z(CAM_X + CV_DISC_R - 5, CAM_Y, ZC0 - 1.6, ZC1, CV_NUB_R)   # núm gạt
    return cover


def build_cam_cap():
    return cyl_z(PIV_X, PIV_Y, CAP_BOT, CAP_TOP, CAP_R) + cyl_z(PIV_X, PIV_Y, CAP_TOP, -1.3, CAP_PEG_R, 48)


def build_shell():
    plate = ext(pocket + (outer ^ corners), 0, PLATE_T)
    z_lip0 = PLATE_T + TAB_T + 0.3
    ring = (outer - pocket) ^ corners
    shell = plate + ext(ring, 0, z_lip0)
    steps = int(round(LIP_IN / 0.2))
    for i in range(1, steps + 1):                       # gờ vát 45°, in không cần support
        inset = pocket.offset(-0.2 * i, JoinType.Round, 2.0, SEG)
        z0 = z_lip0 + 0.2 * (i - 1)
        z1 = z_lip0 + (0.2 * i if i < steps else LIP_IN + LIP_FLAT)
        shell += ext((outer - inset) ^ corners, z0, z1)
    cam = cyl_z(PW / 2 + CAM_X_OFFSET, PH - CLEAR - CAM_FROM_TOP, -1, PLATE_T + 1, CAM_D / 2)
    window = ext(body2d.offset(0.2, JoinType.Round, 2.0, SEG), -1, PLATE_T + 1)
    recess = ext(body2d.offset(FLANGE + 0.2, JoinType.Round, 2.0, SEG),
                 PLATE_T - FL_T - 0.05, PLATE_T + 1)
    shell = shell - cam - window - recess
    yc = CLEAR + BOT_CUT                                # cạnh dưới: lùi tấm lưng + vát mỏng 45°
    shell -= box(-10, -10, -1, PW + 10, yc, 30)
    n = int(round(BOT_BEVEL / 0.2))
    for i in range(n):
        shell -= box(-10, -10, 0.2 * i - (1 if i == 0 else 0), PW + 10, yc + BOT_BEVEL - 0.2 * i, 0.2 * (i + 1))
    if CAM_COVER:
        shell -= cyl_z(PIV_X, PIV_Y, -1, PLATE_T + 1, POST_R + 0.15, 48)                  # lỗ cho trục
        shell -= cyl_z(PIV_X, PIV_Y, PLATE_T - 1.05, PLATE_T + 1, POST_HEAD_R + 0.2)      # hốc chìm cho mũ trục
    return shell


def build_frame():
    m = ext(body2d, -HB, PLATE_T)
    m += ext(body2d.offset(FLANGE, JoinType.Round, 2.0, SEG), PLATE_T - FL_T, PLATE_T)
    x0, x1 = MX0 + SIDE_W, MX0 + MW - SIDE_W
    m -= box(x0, MY0 + END_W, -HB - 1, x1, MY0 + ML - BACK_W, Z_FLOOR)
    m -= cyl_x(MX0 - 1, MX0 + MW + 1, Y_AX, Z_AX, (PIN_D + 0.15) / 2)        # lỗ chốt (ôm chặt)
    m -= cyl_z(PW / 2, MY0 - 3, -HB - 1, 0.0, 11.0)                          # khuyết móc ngón tay
    yb = MY0 + END_W + 0.5 + 8
    for xs, sgn in ((x0, 1), (x1, -1)):                                      # nút giữ chân đỡ khi gập
        m += Manifold.sphere(1.5, 32).translate([xs - sgn * 0.9, yb, Z_AX])
    return m


def build_flap():
    x0 = MX0 + SIDE_W + GAP
    x1 = x0 + STAND_W
    yf0 = MY0 + END_W + 0.5
    zo = -HB
    f = box(x0, yf0, zo, x1, Y_AX, zo + STAND_T)
    f += cyl_x(x0, x1, Y_AX, Z_AX, BAR_R)
    th = math.radians(STAND_ANGLE)
    zt = (AX_F - TAIL * math.sin(th)) / math.cos(th)                         # đuôi chặn góc mở
    f += box(x0, Y_AX, zo, x1, Y_AX + TAIL, Z_AX + zt)
    f -= cyl_x(x0 - 1, x1 + 1, Y_AX, Z_AX, (PIN_D + 0.45) / 2)               # lỗ chốt (xoay lỏng)
    yb = yf0 + 8
    for xs, sgn in ((x0, 1), (x1, -1)):
        f -= Manifold.sphere(1.6, 32).translate([xs - sgn * (GAP + 0.9), yb, Z_AX])
    return f, (Z_AX + zt) - zo


def split_shell(shell):
    xc = MX0 - FLANGE - 12.0
    left2d = rect(-10, -10, xc, PH + 10)
    for y in np.arange(32.0, PH - 25, 31.0):
        left2d += CrossSection([[(xc - 0.01, y - 4), (xc + 8, y - 6.5), (xc + 8, y + 6.5), (xc - 0.01, y + 4)]])
    a = shell ^ ext(left2d, -5, 30)
    b = shell - ext(left2d.offset(0.12, JoinType.Round, 2.0, 16), -5, 30)
    return a, b, xc


if __name__ == "__main__":
    shell, frame = build_shell(), build_frame()
    flap, tail_t = build_flap()
    a, b, xc = split_shell(shell)

    # góc nghiêng của máy khi dựng
    h = Y_AX - CLEAR
    th = math.radians(STAND_ANGLE)
    base = math.sqrt(h * h + STAND_L ** 2 - 2 * h * STAND_L * math.cos(th))
    tilt = math.degrees(math.asin(STAND_L * math.sin(th) / base))
    print(f"Chân đỡ mở {STAND_ANGLE:.0f}°  →  màn hình nghiêng khoảng {tilt:.0f}° so với mặt bàn")
    print(f"Cụm giá đỡ nhô khỏi mặt lưng {HB:.1f} mm, đuôi chặn dày {tail_t:.2f} mm, đường cắt đôi tại x={xc:.1f}\n")

    save(shell, "1_op_lung_nguyen_khoi.stl")
    save(a, "1a_op_lung_nua_trai.stl")
    save(b, "1b_op_lung_nua_phai.stl")
    # khung và chân đỡ lật/đặt về tư thế in (mặt phẳng nằm trên bàn in)
    save(frame.rotate([180, 0, 0]).translate([0, 0, PLATE_T]), "2_khung_gia_do.stl")
    save(flap.translate([0, 0, HB]), "3_chan_do.stl")

    cover = cap = None
    if CAM_COVER:
        cover, cap = build_cam_cover(), build_cam_cap()
        print(f"Nắp che camera: nhô khỏi mặt lưng {-(CAP_BOT):.1f} mm, xoay {abs(CV_OPEN_ANGLE):.0f}° để mở\n")
        save(cover.rotate([180, 0, 0]).translate([0, 0, ZC1]), "4_nap_che_cam.stl")
        pin = build_cam_pin()
        save(pin.rotate([180, 0, 0]).translate([0, 0, PLATE_T]), "5_truc_nap_cam.stl")
        save(cap.translate([0, 0, -CAP_BOT]), "6_chot_nap_cam.stl")
        print(f"  trục vs vỏ: {(shell ^ pin).volume():.2f} mm3, trục vs nắp: {(cover ^ pin).volume():.2f}, chốt vs trục: {(cap ^ pin).volume():.2f}")

    # bản lắp ráp để xem trước
    gap_asm = shell + frame + flap + (cover if cover else Manifold())
    save(gap_asm, "xem_truoc_lap_rap_gap.stl")
    opened = (flap.translate([0, -Y_AX, -Z_AX]).rotate([STAND_ANGLE, 0, 0]).translate([0, Y_AX, Z_AX]))
    save(shell + frame + opened + (cover if cover else Manifold()), "xem_truoc_lap_rap_mo.stl")
    if CAM_COVER:
        cover_open = cover.translate([-PIV_X, -PIV_Y, 0]).rotate([0, 0, CV_OPEN_ANGLE]).translate([PIV_X, PIV_Y, 0])
        # kiểm tra va chạm nắp che với vỏ ở các góc xoay
        for ag in (0, -40, -90, -120, CV_OPEN_ANGLE):
            c = cover.translate([-PIV_X, -PIV_Y, 0]).rotate([0, 0, ag]).translate([PIV_X, PIV_Y, 0])
            print(f"  nắp xoay {ag:6.0f}° – va chạm vỏ: {(shell ^ c).volume():.2f} mm3")
        save(shell + cover, "xem_truoc_cam_che.stl")
        save(shell + cover_open, "xem_truoc_cam_mo.stl")
