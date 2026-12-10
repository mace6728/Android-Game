"""混搭預覽:Kenney Pixel UI Pack(CC0)的九宮格按鈕/面板 + 我們自己畫的 16x16 物品圖。

這只是看風格協調與否的示意圖,文字用 3x5 像素字型(只有英數),真正的遊戲會用中文字型。
需要 Pillow(pip install pillow)與下載好的 kenney_pixel-ui-pack.zip。
執行:  python docs/art/mock_ui.py [kenney zip 路徑]
輸出:  docs/art/preview_mock_ui.png
"""
import io
import os
import sys
import zipfile

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import gen_items as gi  # noqa: E402  物品精靈圖與色盤

ZIP = sys.argv[1] if len(sys.argv) > 1 else os.path.expanduser("~/Downloads/kenney_pixel-ui-pack.zip")
OUT = os.path.join(HERE, "preview_mock_ui.png")

CREAM = (0xFF, 0xF8, 0xE7, 255)
INK = (0x2B, 0x2B, 0x3A, 255)
WHITE = (255, 255, 255, 255)
GREY_TXT = (0x80, 0x82, 0x90, 255)
DANGER = (0xE5, 0x48, 0x4D, 255)
ORANGE = (0xE8, 0x6A, 0x17, 255)
GOLD = (0xF5, 0xB3, 0x01, 255)
BELT = (0x4A, 0x4E, 0x5A, 255)
BELT_STRIPE = (0x5E, 0x63, 0x70, 255)
FRAME = (0xDD, 0xE3, 0xEC, 255)

# ── 3x5 像素字型(只含預覽用到的字元)──────────────────────────────────
FONT = {
    "A": "010101111101101", "B": "110101110101110", "C": "011100100100011", "D": "110101101101110",
    "E": "111100110100111", "F": "111100110100100", "G": "011100101101011", "H": "101101111101101",
    "I": "111010010010111", "K": "101101110101101", "L": "100100100100111", "M": "101111111101101",
    "N": "110101101101101", "O": "010101101101010", "P": "110101110100100", "R": "110101110101101",
    "S": "011100010001110", "T": "111010010010010", "U": "101101101101111", "V": "101101101101010",
    "W": "101101111111101", "X": "101101010101101", "Y": "101101010010010", "Z": "111001010100111",
    "0": "111101101101111", "1": "010110010010111", "2": "110001010100111", "3": "110001010001110",
    "4": "101101111001001", "5": "111100110001110", "6": "011100111101111", "7": "111001010010010",
    "8": "111101111101111", "9": "111101111001110", "+": "000010111010000", "-": "000000111000000",
    " ": "000000000000000",
}


def text_width(s, scale=1):
    return (len(s) * 4 - 1) * scale


def draw_text(img, x, y, s, color, scale=1):
    for ci, ch in enumerate(s):
        bits = FONT.get(ch, FONT[" "])
        for i, b in enumerate(bits):
            if b == "1":
                px, py = x + (ci * 4 + i % 3) * scale, y + (i // 3) * scale
                for dy in range(scale):
                    for dx in range(scale):
                        if 0 <= px + dx < img.width and 0 <= py + dy < img.height:
                            img.putpixel((px + dx, py + dy), color)


def center_text(img, cx, y, s, color, scale=1):
    draw_text(img, cx - text_width(s, scale) // 2, y, s, color, scale)


# ── Kenney 素材 ────────────────────────────────────────────────────────
_zip = zipfile.ZipFile(ZIP)


def kenney(name):
    return Image.open(io.BytesIO(_zip.read(f"9-Slice/{name}.png"))).convert("RGBA")


def nine(src, w, h, l=4, t=4, r=4, b=7):
    """九宮格拉伸:四個角原樣,邊與中間用最近鄰拉開。"""
    sw, sh = src.size
    out = Image.new("RGBA", (w, h))
    xs_src = [(0, l), (l, sw - r), (sw - r, sw)]
    ys_src = [(0, t), (t, sh - b), (sh - b, sh)]
    xs_dst = [(0, l), (l, w - r), (w - r, w)]
    ys_dst = [(0, t), (t, h - b), (h - b, h)]
    for j in range(3):
        for i in range(3):
            sx0, sx1 = xs_src[i]
            sy0, sy1 = ys_src[j]
            dx0, dx1 = xs_dst[i]
            dy0, dy1 = ys_dst[j]
            piece = src.crop((sx0, sy0, sx1, sy1))
            if dx1 - dx0 > 0 and dy1 - dy0 > 0:
                out.paste(piece.resize((dx1 - dx0, dy1 - dy0), Image.NEAREST), (dx0, dy0))
    return out


def paste(base, im, x, y):
    base.alpha_composite(im, (x, y))


def sprite(name):
    fn = dict(gi.SPRITES)[name]
    g = fn()
    im = Image.new("RGBA", (gi.SIZE, gi.SIZE), (0, 0, 0, 0))
    for y in range(gi.SIZE):
        for x in range(gi.SIZE):
            if g[y][x]:
                im.putpixel((x, y), (*gi.PALETTE[g[y][x]], 255))
    return im


def outline_img(im, color=INK):
    out = Image.new("RGBA", (im.width + 2, im.height + 2), (0, 0, 0, 0))
    out.alpha_composite(im, (1, 1))
    src = out.copy()
    for y in range(out.height):
        for x in range(out.width):
            if src.getpixel((x, y))[3] == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < out.width and 0 <= ny < out.height and src.getpixel((nx, ny))[3]:
                        out.putpixel((x, y), color)
                        break
    return out


def heart(full=True):
    rows = [".XX.XX.", "XXXXXXX", "XXXXXXX", ".XXXXX.", "..XXX..", "...X..."]
    im = Image.new("RGBA", (7, 6), (0, 0, 0, 0))
    main = DANGER if full else (0xD7, 0xD9, 0xE0, 255)
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c == "X":
                im.putpixel((x, y), main)
    if full:
        im.putpixel((1, 1), (0xF2, 0x8B, 0x93, 255))
    return outline_img(im)


def button(canvas, x, y, w, h, kind, label, color=WHITE, scale=1, pressed=False):
    src = kenney(kind + ("_pressed" if pressed else ""))
    paste(canvas, nine(src, w, h), x, y)
    ty = y + (h - 7) // 2 - (0 if scale == 1 else scale) + (1 if scale == 1 else 0)
    center_text(canvas, x + w // 2, ty - (0 if scale == 1 else 0) + (1 if pressed else 0), label, color, scale)


# ── 兩個畫面 ───────────────────────────────────────────────────────────
W, H = 120, 214


def play_screen():
    c = Image.new("RGBA", (W, H), CREAM)
    # HUD
    draw_text(c, 6, 6, "1280", INK, 2)
    draw_text(c, 6, 18, "BEST 3200", GREY_TXT)
    center_text(c, 60, 6, "LV 3", INK)
    for i in range(3):
        paste(c, heart(i < 2), 50 + i * 9 - 4, 13)
    paste(c, nine(kenney("Colored/grey"), 18, 18), 98, 4)
    for dx in (5, 10):  # 暫停符號
        for dy in range(6):
            c.putpixel((98 + dx, 8 + dy), INK)
            c.putpixel((98 + dx + 1, 8 + dy), INK)
    draw_text(c, 6, 28, "COMBO 7 X2", ORANGE)

    # 輸送帶
    fx0, fy0, fx1, fy1 = 6, 38, 114, 140
    for y in range(fy0, fy1):
        for x in range(fx0, fx1):
            cut = (x - fx0 < 2 and y - fy0 < 2 - (x - fx0)) or (fx1 - 1 - x < 2 and y - fy0 < 2 - (fx1 - 1 - x))
            if not cut:
                c.putpixel((x, y), FRAME)
    bx0, bx1 = 22, 98
    for y in range(fy0, fy1):
        for x in range(bx0, bx1):
            c.putpixel((x, y), BELT)
    for y in range(fy0 + 3, fy1, 12):
        for x in range(bx0, bx1):
            c.putpixel((x, y), BELT_STRIPE)
            c.putpixel((x, y + 1), BELT_STRIPE)
    for x in range(bx0 - 3, bx1 + 3):  # 分類線(虛線)
        if (x // 3) % 2 == 0:
            c.putpixel((x, fy1 - 2), DANGER)
            c.putpixel((x, fy1 - 3), DANGER)

    def card(cx, y, name, front=False):
        kind = "Colored/yellow" if front else "Colored/grey"
        paste(c, nine(kenney(kind), 24, 24), cx - 12, y)
        paste(c, sprite(name), cx - 8, y + 3)

    card(54, 44, "book")
    card(66, 76, "burger")
    card(58, 108, "soccer", front=True)

    # 技能列
    button(c, 6, 146, 54, 16, "Ancient/grey", "FREEZE X2", WHITE)
    button(c, 62, 146, 52, 16, "Ancient/grey", "CLEAR X1", WHITE)

    # 地點按鈕
    bins = [("Colored/blue", "LIB", "book"), ("Colored/red", "FOOD", "apple"),
            ("Colored/green", "CLUB", "soccer"), ("Ancient/grey", "DORM", "bed")]
    for i, (kind, label, icon) in enumerate(bins):
        x = 6 + i * 28
        paste(c, nine(kenney(kind), 25, 44), x, 168)
        paste(c, sprite(icon), x + 4, 172)
        center_text(c, x + 12, 192, label, WHITE)
    return c


def start_screen():
    c = Image.new("RGBA", (W, H), CREAM)
    paste(c, nine(kenney("Ancient/tan"), 100, 46), 10, 12)
    center_text(c, 60, 19, "CAMPUS", INK, 2)
    center_text(c, 60, 32, "SUPPLY LINE", INK)
    center_text(c, 60, 42, "SORT THE PARCELS", (0x6E, 0x62, 0x45, 255))

    cols = ["Colored/blue", "Colored/red", "Colored/green", "Colored/yellow"]
    icons = ["book", "apple", "soccer", "shirt"]
    for i in range(4):
        x = 10 + i * 25
        paste(c, nine(kenney(cols[i]), 22, 22), x, 66)
        paste(c, sprite(icons[i]), x + 3, 68)

    button(c, 10, 98, 100, 24, "Colored/green", "PLAY", WHITE, scale=2)
    button(c, 30, 128, 60, 14, "Colored/grey", "SETTINGS", INK)

    paste(c, nine(kenney("Ancient/white"), 100, 60), 10, 150)
    draw_text(c, 16, 156, "TOP SCORES", INK)
    for i, s in enumerate(("3200", "2400", "1800")):
        draw_text(c, 16, 168 + i * 9, f"{i + 1}", GREY_TXT)
        draw_text(c, 28, 168 + i * 9, s, INK)
    return c


def main():
    a, b = play_screen(), start_screen()
    gap = 12
    sheet = Image.new("RGBA", (W * 2 + gap * 3, H + gap * 2), (0x3A, 0x3D, 0x4A, 255))
    sheet.paste(a, (gap, gap))
    sheet.paste(b, (W + gap * 2, gap))
    sheet = sheet.resize((sheet.width * 5, sheet.height * 5), Image.NEAREST)
    sheet.save(OUT)
    print("ok:", OUT, sheet.size)


if __name__ == "__main__":
    main()
