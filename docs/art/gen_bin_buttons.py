"""地點箱子的按鈕圖(九宮格)產生器。

拿 Kenney Pixel UI Pack 的藍色按鈕(ui_btn_blue / _pressed)當版型,把它的四種藍
(亮邊、底色、陰影、最暗的下緣)換成每個地點自己的顏色,輸出 ui_bin_<地點>(_pressed).png。
配色是 Okabe-Ito 色盲友善色盤,色弱玩家也分得出四個地點。
執行:  python docs/art/gen_bin_buttons.py
"""
import os
import struct
import zlib

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "..", "app", "src", "main", "res", "drawable-nodpi")

# 地點 → 底色(Okabe-Ito)。要改顏色就改這裡,也要同步 ui/Theme.kt 的 Category.color()。
BINS = {
    "library": (0x00, 0x72, 0xB2),    # 藍
    "cafeteria": (0xE6, 0x9F, 0x00),  # 橘
    "club": (0x00, 0x9E, 0x73),       # 藍綠
    "dorm": (0xCC, 0x79, 0xA7),       # 紅紫
}

# 版型裡的四種藍,依角色對應到新顏色的亮度。
TEMPLATE = {
    (53, 186, 243): "light",
    (30, 167, 225): "base",
    (25, 137, 184): "shade",
    (22, 110, 147): "edge",
}


def ramp(base):
    def mix(c, target, t):
        return tuple(round(a + (b - a) * t) for a, b in zip(c, target))
    return {
        "light": mix(base, (255, 255, 255), 0.18),
        "base": base,
        "shade": mix(base, (0, 0, 0), 0.18),
        "edge": mix(base, (0, 0, 0), 0.34),
    }


def read_png(path):
    """只支援 8-bit RGBA / RGB / 調色盤、非交錯的 PNG(Kenney 素材都符合)。"""
    data = open(path, "rb").read()
    i, idat, plte, trns = 8, b"", None, None
    while i < len(data):
        n = struct.unpack(">I", data[i:i + 4])[0]
        tag, body = data[i + 4:i + 8], data[i + 8:i + 8 + n]
        i += 12 + n
        if tag == b"IHDR":
            w, h, depth, ctype, _, _, interlace = struct.unpack(">IIBBBBB", body)
        elif tag == b"PLTE":
            plte = [tuple(body[j:j + 3]) for j in range(0, len(body), 3)]
        elif tag == b"tRNS":
            trns = list(body)
        elif tag == b"IDAT":
            idat += body
    assert depth == 8 and interlace == 0
    ch = {6: 4, 2: 3, 3: 1}[ctype]
    raw, stride, pos = zlib.decompress(idat), w * ch, 0
    prev, rows = bytearray(stride), []
    for _ in range(h):
        f, line = raw[pos], bytearray(raw[pos + 1:pos + 1 + stride])
        pos += 1 + stride
        for x in range(stride):
            a = line[x - ch] if x >= ch else 0
            b = prev[x]
            c = prev[x - ch] if x >= ch else 0
            if f == 1:
                line[x] = (line[x] + a) & 255
            elif f == 2:
                line[x] = (line[x] + b) & 255
            elif f == 3:
                line[x] = (line[x] + (a + b) // 2) & 255
            elif f == 4:
                pa, pb, pc = abs(b - c), abs(a - c), abs(a + b - 2 * c)
                line[x] = (line[x] + (a if pa <= pb and pa <= pc else b if pb <= pc else c)) & 255
        prev = line
        row = []
        for x in range(w):
            p = line[x * ch:(x + 1) * ch]
            if ctype == 6:
                row.append(tuple(p))
            elif ctype == 2:
                row.append((*p, 255))
            else:
                row.append((*plte[p[0]], trns[p[0]] if trns and p[0] < len(trns) else 255))
        rows.append(row)
    return rows


def write_png(path, rows):
    h, w = len(rows), len(rows[0])
    raw = b"".join(b"\x00" + b"".join(bytes(p) for p in row) for row in rows)

    def chunk(tag, body):
        return struct.pack(">I", len(body)) + tag + body + struct.pack(">I", zlib.crc32(tag + body) & 0xFFFFFFFF)

    with open(path, "wb") as f:
        f.write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def recolor(rows, colors):
    out = []
    for row in rows:
        new_row = []
        for r, g, b, a in row:
            if a == 0:
                new_row.append((0, 0, 0, 0))
                continue
            role = TEMPLATE.get((r, g, b))
            assert role, f"版型裡有沒對應到的顏色 {(r, g, b)}"
            new_row.append((*colors[role], a))
        out.append(new_row)
    return out


def main():
    for suffix in ("", "_pressed"):
        template = read_png(os.path.join(RES, f"ui_btn_blue{suffix}.png"))
        for name, base in BINS.items():
            write_png(os.path.join(RES, f"ui_bin_{name}{suffix}.png"), recolor(template, ramp(base)))
    print("ok:", len(BINS) * 2, "images")


if __name__ == "__main__":
    main()
