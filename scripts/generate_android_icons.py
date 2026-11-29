import math
import os
import struct
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "app", "src", "main", "res")

# Movin' v2 palette (#0D0A0B, #454955, #F3EFF5, #72B01D, #3F7D20)
C_VOID = (13, 10, 11)       # #0D0A0B
C_DEEP = (69, 73, 85)       # #454955
C_INNER = (25, 26, 32)
C_MID = (63, 125, 32)       # #3F7D20
C_BRIGHT = (114, 176, 29)   # #72B01D
C_CREAM = (243, 239, 245)   # #F3EFF5


def chunk(chunk_type, data):
    return (
        struct.pack(">I", len(data))
        + chunk_type
        + data
        + struct.pack(">I", zlib.crc32(chunk_type + data) & 0xFFFFFFFF)
    )


def encode_png(w, h, rgba_bytes):
    sig = b"\x89PNG\r\n\x1a\n"
    ihdr = struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)
    stride = w * 4
    rows = bytearray()
    for y in range(h):
        rows.append(0)
        rows.extend(rgba_bytes[y * stride : (y + 1) * stride])
    idat = zlib.compress(bytes(rows), 9)
    return sig + chunk(b"IHDR", ihdr) + chunk(b"IDAT", idat) + chunk(b"IEND", b"")


def dist_seg(px, py, ax, ay, bx, by):
    dx, dy = bx - ax, by - ay
    denom = dx * dx + dy * dy
    if denom <= 1e-9:
        return math.hypot(px - ax, py - ay)
    t = ((px - ax) * dx + (py - ay) * dy) / denom
    t = max(0.0, min(1.0, t))
    return math.hypot(px - (ax + t * dx), py - (ay + t * dy))


def in_triangle(px, py, ax, ay, bx, by, cx, cy):
    d1 = (px - bx) * (ay - by) - (ax - bx) * (py - by)
    d2 = (px - cx) * (by - cy) - (bx - cx) * (py - cy)
    d3 = (px - ax) * (cy - ay) - (cx - ax) * (py - ay)
    has_neg = (d1 < 0) or (d2 < 0) or (d3 < 0)
    has_pos = (d1 > 0) or (d2 > 0) or (d3 > 0)
    return not (has_neg and has_pos)


def in_box(px, py, x0, y0, x1, y1):
    return x0 <= px <= x1 and y0 <= py <= y1


def shade(u, v):
    # Work in 108x108 virtual space matching ic_launcher_fg.xml
    x = u * 108.0
    y = v * 108.0
    col = C_VOID

    # Emblem disc
    d_disc = math.hypot(x - 54.0, y - 55.0)
    if d_disc <= 35.5:
        col = C_DEEP
    if abs(d_disc - 35.0) <= 1.4:
        col = C_BRIGHT
    if d_disc <= 31.5:
        col = C_INNER

    # Dumbbell bar (y = 28.5, x = 22..86)
    d_bar = dist_seg(x, y, 22.0, 28.5, 86.0, 28.5)
    if d_bar <= 3.0:
        col = C_VOID
    if d_bar <= 1.7:
        col = C_CREAM

    # Dumbbell plates
    for (x0, y0, x1, y1, fill) in (
        (21.5, 22.0, 26.2, 35.0, C_MID),
        (27.0, 18.5, 33.0, 38.5, C_BRIGHT),
        (75.0, 18.5, 81.0, 38.5, C_BRIGHT),
        (81.8, 22.0, 86.5, 35.0, C_MID),
    ):
        if in_box(x, y, x0 - 1.2, y0 - 1.2, x1 + 1.2, y1 + 1.2):
            col = C_VOID
        if in_box(x, y, x0, y0, x1, y1):
            col = fill

    # Raised arms
    d_arm_l = min(dist_seg(x, y, 42.0, 68.0, 36.5, 49.0), dist_seg(x, y, 36.5, 49.0, 38.5, 28.5))
    d_arm_r = min(dist_seg(x, y, 66.0, 68.0, 71.5, 49.0), dist_seg(x, y, 71.5, 49.0, 69.5, 28.5))
    d_arm = min(d_arm_l, d_arm_r)
    if d_arm <= 4.3:
        col = C_VOID
    if d_arm <= 2.7:
        col = C_CREAM

    # Paws on bar
    for px_c in (38.5, 69.5):
        dpaw = math.hypot(x - px_c, y - 28.5)
        if dpaw <= 3.9:
            col = C_VOID
        if dpaw <= 2.6:
            col = C_CREAM

    # Torso singlet
    if y >= 64.0 and y <= 83.0 and abs(x - 54.0) <= 13.5 and d_disc <= 31.5:
        if abs(x - 54.0) >= 12.0 or y <= 65.5:
            col = C_VOID
        else:
            col = C_MID

    # Cat ears
    if in_triangle(x, y, 38.5, 52.0, 37.0, 36.0, 49.5, 44.5) or in_triangle(x, y, 69.5, 52.0, 71.0, 36.0, 58.5, 44.5):
        col = C_CREAM
    if in_triangle(x, y, 40.5, 49.5, 39.5, 40.0, 47.0, 45.2) or in_triangle(x, y, 67.5, 49.5, 68.5, 40.0, 61.0, 45.2):
        col = C_BRIGHT

    # Cat head oval
    eh = ((x - 54.0) / 15.2) ** 2 + ((y - 57.5) / 12.8) ** 2
    if eh <= 1.18:
        col = C_VOID
    if eh <= 1.0:
        col = C_CREAM
        # Sweatband
        if 49.2 <= y <= 52.4 and abs(x - 54.0) <= 13.2:
            col = C_BRIGHT
        # Eyes
        if math.hypot(x - 48.2, y - 56.8) <= 2.2 or math.hypot(x - 59.8, y - 56.8) <= 2.2:
            col = C_VOID
        # Nose
        if in_triangle(x, y, 52.0, 59.2, 56.0, 59.2, 54.0, 61.4):
            col = C_MID
        # Cute mouth
        if min(dist_seg(x, y, 50.0, 62.5, 52.2, 64.2),
               dist_seg(x, y, 52.2, 64.2, 54.0, 62.0),
               dist_seg(x, y, 54.0, 62.0, 55.8, 64.2),
               dist_seg(x, y, 55.8, 64.2, 58.0, 62.5)) <= 0.9:
            col = C_VOID

    return col


def render_icon(size):
    buf = bytearray(size * size * 4)
    ss = 3
    idx = 0
    for y in range(size):
        for x in range(size):
            tr = tg = tb = 0
            for sy in range(ss):
                for sx in range(ss):
                    cr, cg, cb = shade((x + (sx + 0.5) / ss) / size, (y + (sy + 0.5) / ss) / size)
                    tr += cr
                    tg += cg
                    tb += cb
            n = ss * ss
            buf[idx] = tr // n
            buf[idx + 1] = tg // n
            buf[idx + 2] = tb // n
            buf[idx + 3] = 255
            idx += 4
    return bytes(buf)


def main():
    targets = {
        "mipmap-xhdpi": 96,
        "mipmap-xxhdpi": 144,
        "mipmap-xxxhdpi": 192,
    }
    for folder, sz in targets.items():
        out_dir = os.path.join(RES, folder)
        os.makedirs(out_dir, exist_ok=True)
        out_path = os.path.join(out_dir, "ic_launcher.png")
        with open(out_path, "wb") as f:
            f.write(encode_png(sz, sz, render_icon(sz)))
        print(f"Wrote {out_path} ({sz}x{sz})")


if __name__ == "__main__":
    main()
