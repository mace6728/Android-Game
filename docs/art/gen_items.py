"""像素風物品圖產生器(純 Python,不需要任何套件)。

用程式「畫」16x16 的精靈圖,最後自動補一圈 1px 深色外框,所以每張圖的外框粗細一定一致。
執行:  python docs/art/gen_items.py
輸出:  docs/art/items/item_*.png(16x16 原尺寸,檔名對應 ItemType)
       docs/art/preview_items.png(放大總覽,模擬遊戲裡的白色卡片)
"""
import math
import os
import struct
import zlib

HERE = os.path.dirname(os.path.abspath(__file__))
SIZE = 16

# ── 色盤(每個字母一種顏色;'.' = 透明)────────────────────────────────
PALETTE = {
    "k": (0x2B, 0x2B, 0x3A),  # 外框 / 墨色(同 Theme.kt 的 Ink)
    "w": (0xFF, 0xFF, 0xFF),  # 白
    "l": (0xC9, 0xCF, 0xD8),  # 淺灰(白色的陰影)
    "d": (0x3A, 0x3D, 0x4A),  # 深灰
    "s": (0x8D, 0x95, 0xA5),  # 中灰(金屬,齒輪用)
    "t": (0xF1, 0xE2, 0xB8),  # 紙張 / 米色
    "T": (0xD1, 0xBC, 0x86),  # 紙張陰影
    "r": (0xD6, 0x45, 0x50),  # 紅
    "R": (0x9E, 0x2A, 0x35),  # 深紅
    "h": (0xF2, 0x8B, 0x93),  # 紅的亮部
    "e": (0x2E, 0x86, 0xAB),  # 青藍
    "E": (0x1F, 0x5F, 0x7D),  # 深青藍
    "f": (0x6C, 0xB8, 0xD6),  # 淺青藍
    "b": (0x3F, 0x7C, 0xE0),  # 藍
    "B": (0x2A, 0x56, 0xA8),  # 深藍
    "y": (0xF5, 0xB3, 0x01),  # 黃
    "Y": (0xC4, 0x86, 0x00),  # 深黃
    "z": (0xFF, 0xD7, 0x5E),  # 淺黃
    "o": (0xE0, 0x8E, 0x0B),  # 橘
    "O": (0xA8, 0x65, 0x0A),  # 深橘
    "u": (0xF5, 0xB8, 0x5A),  # 淺橘
    "n": (0x8B, 0x5A, 0x3C),  # 褐
    "N": (0x5C, 0x3A, 0x24),  # 深褐
    "a": (0xD9, 0xA0, 0x66),  # 木色
    "A": (0xA8, 0x74, 0x3C),  # 深木色
    "g": (0x3A, 0x9D, 0x6B),  # 綠
    "G": (0x25, 0x80, 0x4B),  # 深綠
    "p": (0x7B, 0x5E, 0xA7),  # 紫
    "P": (0x54, 0x3F, 0x7A),  # 深紫
    "q": (0xA5, 0x8B, 0xD0),  # 淺紫
    "m": (0xF2, 0x9B, 0xB5),  # 粉
    "M": (0xC8, 0x6A, 0x8C),  # 深粉
}
BG_CREAM = (0xFF, 0xF8, 0xE7)
WHITE = (0xFF, 0xFF, 0xFF)
SHADOW = (0xE4, 0xD9, 0xBE)


# ── 小工具 ───────────────────────────────────────────────────────────
def new_grid():
    return [[None] * SIZE for _ in range(SIZE)]


def px(g, x, y, c):
    if 0 <= x < SIZE and 0 <= y < SIZE:
        g[y][x] = c


def rect(g, x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            px(g, x, y, c)


def ellipse(g, cx, cy, rx, ry, c):
    """以像素中心判斷是否在橢圓內。"""
    for y in range(SIZE):
        for x in range(SIZE):
            if ((x + 0.5 - cx) / rx) ** 2 + ((y + 0.5 - cy) / ry) ** 2 <= 1:
                g[y][x] = c


def line(g, x0, y0, x1, y1, c):
    steps = max(abs(x1 - x0), abs(y1 - y0))
    for i in range(steps + 1):
        t = i / steps if steps else 0
        px(g, round(x0 + (x1 - x0) * t), round(y0 + (y1 - y0) * t), c)


def shade(g, base, dark, thresh, cx, cy):
    """把顏色為 base 的像素中、偏右下的部分換成 dark(光源在左上)。"""
    for y in range(SIZE):
        for x in range(SIZE):
            if g[y][x] == base and (x + 0.5 - cx) + (y + 0.5 - cy) > thresh:
                g[y][x] = dark


def inside(g, x, y):
    return 0 <= x < SIZE and 0 <= y < SIZE and g[y][x] is not None


def outline(g):
    """在所有有色像素的上下左右補一圈 1px 外框。"""
    marks = []
    for y in range(SIZE):
        for x in range(SIZE):
            if g[y][x] is None and any(
                inside(g, x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))
            ):
                marks.append((x, y))
    for x, y in marks:
        g[y][x] = "k"


def art(g, rows, ox=0, oy=0, key=None):
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                px(g, ox + x, oy + y, key.get(ch, ch) if key else ch)


# ── 圖書館 ───────────────────────────────────────────────────────────
def sprite_book():
    g = new_grid()
    rect(g, 2, 2, 13, 12, "e")      # 封面
    rect(g, 2, 2, 4, 12, "E")       # 書背
    rect(g, 4, 13, 13, 13, "t")     # 書頁
    rect(g, 7, 5, 12, 8, "t")       # 標籤
    rect(g, 8, 6, 11, 6, "T")
    rect(g, 8, 8, 10, 8, "T")
    rect(g, 6, 3, 13, 3, "e")
    outline(g)
    return g


def sprite_notes():
    g = new_grid()
    rect(g, 3, 3, 12, 14, "w")      # 紙
    rect(g, 3, 3, 12, 5, "r")       # 上方紅色封條
    rect(g, 3, 5, 12, 5, "R")
    rect(g, 12, 6, 12, 14, "l")     # 右側陰影
    rect(g, 3, 14, 12, 14, "l")
    for y in (8, 10, 12):           # 橫線
        rect(g, 5, y, 10, y, "f")
    for x in (4, 7, 10):            # 線圈
        rect(g, x, 1, x, 3, "d")
    outline(g)
    return g


def sprite_pencil():
    g = new_grid()
    for i in range(11):             # 沿斜線從右上畫到左下,每段 2x2
        x, y = 13 - i, 2 + i
        block = [(x, y), (x + 1, y), (x, y + 1), (x + 1, y + 1)]
        if i <= 1:                  # 橡皮擦
            cols = ["h", "h", "h", "r"]
        elif i == 2:                # 金屬環
            cols = ["w", "l", "l", "l"]
        elif i <= 7:                # 筆身
            cols = ["z", "y", "y", "Y"]
        elif i <= 9:                # 木頭筆尖
            cols = ["u", "a", "a", "A"]
        else:
            cols = []
        for (bx, by), c in zip(block, cols):
            px(g, bx, by, c)
    px(g, 3, 12, "a")               # 筆尖與筆芯
    px(g, 3, 13, "d")
    px(g, 4, 13, "d")
    outline(g)
    return g


def sprite_textbook():
    g = new_grid()
    rect(g, 3, 1, 13, 13, "p")      # 厚封面
    rect(g, 3, 1, 5, 13, "P")       # 書背
    rect(g, 5, 14, 13, 14, "t")     # 書頁
    rect(g, 7, 3, 12, 4, "t")       # 標題
    rect(g, 8, 7, 11, 10, "y")      # 徽章
    rect(g, 11, 7, 11, 10, "Y")
    rect(g, 8, 10, 11, 10, "Y")
    rect(g, 7, 12, 12, 12, "q")     # 下方飾條
    outline(g)
    return g


def sprite_ruler():  # 直尺:斜放的木尺,一側有長短刻度
    g = new_grid()
    s2 = math.sqrt(2)
    for y in range(SIZE):
        for x in range(SIZE):
            cx, cy = x + 0.5, y + 0.5
            u = (cx - cy) / s2          # 沿著尺(左下→右上)
            v = (cx + cy - 16) / s2     # 垂直於尺
            if -9.2 <= u <= 9.2 and -2.3 <= v <= 2.3:
                g[y][x] = "u"
                if v > 1.0:
                    g[y][x] = "a"       # 下緣陰影
                if v < -1.1 and round(u * s2) % 2 == 0:
                    g[y][x] = "N"       # 刻度
                if v < -0.1 and v >= -1.1 and round(u * s2) % 6 == 0:
                    g[y][x] = "N"       # 長刻度
    outline(g)
    return g


def sprite_eraser():  # 橡皮擦:白色擦頭 + 藍色紙套,立體塊
    g = new_grid()
    # 頂面(往右上斜)
    for i, y in enumerate((4, 5)):
        x0 = 3 - i
        for x in range(x0, x0 + 12):
            px(g, x, y, "w" if x < x0 + 4 else "f")
    # 正面
    rect(g, 1, 6, 4, 11, "l")
    rect(g, 5, 6, 12, 11, "b")
    # 側面
    for y in range(5, 11):
        px(g, 13, y, "B")
    for y in range(4, 10):
        px(g, 14, y, "B")
    px(g, 1, 6, None)                   # 用過的圓角
    px(g, 1, 11, "l")
    rect(g, 6, 8, 11, 8, "w")           # 紙套上的白條紋
    rect(g, 6, 10, 9, 10, "f")
    outline(g)
    return g


def sprite_calculator():  # 計算機
    g = new_grid()
    rect(g, 3, 1, 12, 14, "s")
    rect(g, 12, 2, 12, 14, "d")
    rect(g, 4, 14, 12, 14, "d")
    rect(g, 4, 2, 11, 5, "G")       # 螢幕
    rect(g, 5, 3, 10, 4, "g")
    rect(g, 7, 3, 10, 3, "G")
    for y in (7, 9, 11):
        for x in (5, 7, 9):
            px(g, x, y, "w")
        px(g, 11, y, "o")
    px(g, 11, 12, "o")
    rect(g, 5, 12, 7, 12, "w")
    outline(g)
    return g


def sprite_globe():  # 地球儀
    g = new_grid()
    ellipse(g, 7.5, 6.5, 5.2, 5.2, "b")
    for y in range(SIZE):           # 陸地
        for x in range(SIZE):
            if g[y][x] == "b" and (((x - 5) ** 2 + (y - 4.5) ** 2) < 5 or ((x - 9.5) ** 2 / 2 + (y - 8) ** 2) < 3.5):
                g[y][x] = "g"
    shade(g, "b", "B", 3.0, 7.5, 6.5)
    shade(g, "g", "G", 3.0, 7.5, 6.5)
    px(g, 4, 3, "f")
    px(g, 3, 4, "f")
    for a in range(-40, 140, 6):    # 弧形支架
        r = math.radians(a)
        px(g, round(7.5 + 6.6 * math.cos(r) - 0.5), round(6.5 + 6.6 * math.sin(r) - 0.5), "n")
    rect(g, 7, 13, 8, 13, "N")
    rect(g, 4, 14, 11, 14, "N")
    outline(g)
    return g


# ── 餐廳 ─────────────────────────────────────────────────────────────
def sprite_noodles():  # 拉麵:藍碗、黃麵、半顆蛋、蔥花,筷子夾起一撮麵
    g = new_grid()
    ellipse(g, 8, 8.5, 6.5, 5.6, "b")       # 碗(只留下半部)
    for y in range(0, 9):
        for x in range(SIZE):
            g[y][x] = None
    rect(g, 6, 13, 9, 13, "b")              # 碗腳
    shade(g, "b", "B", 3.0, 8, 10)
    rect(g, 2, 9, 13, 9, "f")               # 碗口亮邊
    ellipse(g, 8, 8.6, 5.6, 2.4, "z")       # 麵堆
    for y in range(9, SIZE):
        for x in range(SIZE):
            if g[y][x] == "z":
                g[y][x] = None
    for x, y in ((3, 8), (5, 7), (7, 8), (9, 7), (11, 8), (6, 8), (10, 8)):
        px(g, x, y, "y")                    # 麵條的波浪
    rect(g, 3, 6, 5, 7, "w")                # 半顆蛋
    px(g, 4, 7, "o")
    px(g, 8, 6, "g")                        # 蔥花
    px(g, 12, 7, "g")
    for y in range(3, 7):                   # 被夾起來的麵
        px(g, 10, y, "z")
    px(g, 11, 5, "y")
    line(g, 14, 0, 9, 5, "n")               # 筷子
    line(g, 15, 1, 11, 5, "N")
    outline(g)
    return g

def sprite_rice_bowl():  # 飯糰
    g = new_grid()
    for y in range(2, 14):
        half = 1.6 + (y - 2) * 0.48
        for x in range(SIZE):
            if abs(x + 0.5 - 8) <= half:
                g[y][x] = "w"
    px(g, 1, 13, None)
    px(g, 14, 13, None)
    for y in range(2, 14):          # 右側陰影
        xs = [x for x in range(SIZE) if g[y][x] == "w"]
        if xs:
            g[y][xs[-1]] = "l"
            if y > 6:
                g[y][xs[-1] - 1] = "l"
    for y in range(9, 14):          # 海苔
        for x in range(5, 11):
            if g[y][x] is not None:
                g[y][x] = "d"
    px(g, 7, 5, "l")                # 米粒
    px(g, 9, 7, "l")
    px(g, 6, 8, "l")
    outline(g)
    return g


def sprite_burger():
    g = new_grid()
    ellipse(g, 8, 6.5, 6.4, 4.6, "o")
    for y in range(7, SIZE):
        for x in range(SIZE):
            if y > 6:
                g[y][x] = None
    shade(g, "o", "O", 6.5, 8, 6)
    for x, y in ((4, 4), (7, 3), (10, 5), (6, 5), (11, 4)):
        px(g, x, y, "z")            # 芝麻
    px(g, 5, 3, "u")
    rect(g, 2, 7, 13, 7, "g")       # 生菜
    for x in range(2, 14, 2):
        px(g, x, 8, "G")
    rect(g, 2, 8, 13, 9, "N")       # 肉排
    for x in range(2, 14, 2):
        px(g, x, 8, "G")
    rect(g, 3, 10, 12, 10, "y")     # 起司
    px(g, 4, 11, "y")
    px(g, 11, 11, "y")
    rect(g, 3, 11, 12, 13, "o")     # 下層麵包
    rect(g, 5, 11, 10, 11, "o")
    rect(g, 3, 13, 12, 13, "O")
    px(g, 4, 11, "y")
    px(g, 11, 11, "y")
    outline(g)
    return g


def sprite_apple():
    g = new_grid()
    ellipse(g, 8, 9, 5.7, 5.3, "r")
    shade(g, "r", "R", 4.2, 8, 9)
    rect(g, 4, 7, 5, 8, "h")
    px(g, 4, 9, "h")
    rect(g, 8, 2, 8, 4, "n")
    rect(g, 9, 2, 11, 3, "g")
    px(g, 11, 2, "G")
    px(g, 8, 4, "n")
    outline(g)
    return g


def sprite_bubble_tea():  # 珍珠奶茶
    g = new_grid()
    for y in range(5, 15):
        inset = (y - 5) // 4
        rect(g, 4 + inset, y, 11 - inset, y, "a")
    rect(g, 3, 4, 12, 5, "w")       # 封膜
    rect(g, 3, 5, 12, 5, "l")
    for x, y in ((6, 12), (8, 13), (9, 11), (7, 10), (10, 13), (6, 13)):
        px(g, x, y, "N")            # 珍珠
    shade(g, "a", "A", 5.5, 8, 9)
    line(g, 9, 0, 9, 4, "r")        # 吸管
    line(g, 10, 0, 10, 4, "R")
    outline(g)
    return g


def sprite_bento():  # 便當(從上面看)
    g = new_grid()
    rect(g, 1, 3, 14, 13, "R")
    rect(g, 2, 4, 13, 12, "r")
    rect(g, 2, 4, 7, 12, "w")       # 白飯
    px(g, 4, 7, "l")
    px(g, 6, 10, "l")
    px(g, 3, 11, "l")
    ellipse(g, 4.9, 8.4, 1.1, 1.1, "r")  # 梅子
    rect(g, 8, 4, 8, 12, "R")       # 隔板
    rect(g, 9, 7, 13, 7, "R")
    rect(g, 9, 4, 13, 6, "y")       # 玉子燒
    rect(g, 9, 6, 13, 6, "Y")
    rect(g, 9, 8, 13, 12, "g")      # 青菜 + 炸雞
    ellipse(g, 11.8, 10.6, 1.6, 1.4, "n")
    px(g, 11, 10, "a")
    outline(g)
    return g


def sprite_pizza():  # 披薩(一片)
    g = new_grid()
    for y in range(2, 15):
        half = 6.4 * (14.6 - y) / 12.6
        for x in range(SIZE):
            if abs(x + 0.5 - 8) <= half:
                g[y][x] = "z"
    for x in range(SIZE):           # 餅皮
        for y in (2, 3):
            if g[y][x]:
                g[y][x] = "o" if y == 2 else "O"
    shade(g, "z", "y", 4.0, 8, 6)
    for cx, cy in ((6, 6), (10, 6), (8, 9.5)):
        ellipse(g, cx, cy, 1.2, 1.2, "r")   # 臘腸
    px(g, 7, 12, "g")
    px(g, 9, 7, "g")
    outline(g)
    return g


def sprite_donut():  # 甜甜圈
    g = new_grid()
    ellipse(g, 8, 8.5, 6.5, 5.8, "a")
    shade(g, "a", "A", 5.0, 8, 8.5)
    for y in range(SIZE):           # 糖霜(下緣波浪)
        for x in range(SIZE):
            if g[y][x] and ((x + 0.5 - 8) / 5.6) ** 2 + ((y + 0.5 - 7.8) / 4.8) ** 2 <= 1 and y < 11 + (x % 3 == 0):
                g[y][x] = "m"
    shade(g, "m", "M", 6.0, 8, 7.5)
    ellipse(g, 8, 8.2, 1.7, 1.4, None)      # 中間的洞
    for x, y, c in ((5, 5, "y"), (10, 4, "w"), (12, 7, "b"), (4, 8, "w"), (7, 4, "b"), (11, 10, "y"), (5, 10, "b")):
        px(g, x, y, c)              # 彩色糖粒
    px(g, 4, 6, "h")
    outline(g)
    return g


# ── 社團 ─────────────────────────────────────────────────────────────
def sprite_soccer():  # 足球:中間一塊五角形,周圍的五角形被球的邊緣切掉一半,中間用縫線連起來
    g = new_grid()
    ellipse(g, 8, 8, 5.9, 5.9, "w")
    ball = [row[:] for row in g]
    shade(g, "w", "l", 6.0, 8, 8)

    def on_ball(x, y, c):
        if ball[y][x] is not None:
            g[y][x] = c

    for x0, y0, x1, y1 in ((7, 6, 8, 6), (6, 7, 9, 8), (7, 9, 8, 9)):   # 中央五角形
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                on_ball(x, y, "d")
    seams = (((7, 5), (7, 4)), ((5, 7), (4, 7)), ((10, 7), (11, 7)), ((6, 10), (5, 11)), ((9, 10), (10, 11)))
    for (ax, ay), (bx, by) in seams:                                    # 縫線
        on_ball(ax, ay, "l")
        on_ball(bx, by, "l")
    edge = ((6, 2, 9, 3), (2, 6, 3, 8), (12, 6, 13, 8), (3, 11, 5, 13), (10, 11, 12, 13))
    for x0, y0, x1, y1 in edge:                                         # 邊緣的半塊五角形
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                on_ball(x, y, "d")
    px(g, 5, 4, "w")                                                    # 亮點
    outline(g)
    return g


def sprite_music():  # 音符(♫)
    g = new_grid()
    ellipse(g, 4.6, 12.3, 2.6, 1.9, "p")    # 兩個符頭
    ellipse(g, 11.4, 11.0, 2.6, 1.9, "p")
    rect(g, 6, 3, 6, 12, "p")               # 符桿
    rect(g, 13, 2, 13, 11, "p")
    for x in range(6, 14):                  # 符槓(微微往右上斜)
        y0 = 3 - (x - 6) // 4
        rect(g, x, y0, x, y0 + 1, "p")
    for x in range(6, 14):                  # 第二條符槓 → 十六分音符感,比較好認
        y0 = 6 - (x - 6) // 4
        px(g, x, y0, "p")
    shade(g, "p", "P", 3.0, 8, 8)
    px(g, 3, 11, "q")                       # 符頭亮點
    px(g, 10, 10, "q")
    outline(g)
    return g

def sprite_basketball():
    g = new_grid()
    ellipse(g, 8, 8, 5.9, 5.9, "o")
    ball = [row[:] for row in g]
    shade(g, "o", "O", 6.0, 8, 8)
    for x, y in ((5, 3), (4, 4)):
        pass
    for y in range(2, 14):          # 十字線
        if ball[y][7] is not None:
            g[y][7] = "N"
    for x in range(2, 14):
        if ball[7][x] is not None:
            g[7][x] = "N"
    left = [5, 4, 4, 4, 4, 4, 4, 4, 4, 5]
    for i, y in enumerate(range(3, 13)):    # 左右弧線
        for x in (left[i], 15 - left[i]):
            if ball[y][x] is not None:
                g[y][x] = "N"
    px(g, 5, 4, "u")
    px(g, 6, 4, "u")
    outline(g)
    return g


def sprite_palette():  # 調色盤 + 畫筆
    g = new_grid()
    ellipse(g, 7.2, 9.4, 6.4, 4.9, "u")     # 盤面(淺木色,和餅乾的褐色分開)
    ellipse(g, 13.4, 11.2, 2.0, 1.8, None)  # 右下的缺口
    shade(g, "u", "a", 5.0, 7, 9.5)
    rect(g, 10, 10, 10, 10, None)           # 拇指孔
    paints = (("r", "h", 3, 7), ("b", "f", 6, 5), ("y", "z", 9, 6), ("g", "g", 3, 10), ("p", "q", 6, 11))
    for c, hi, x, y in paints:              # 顏料(2x2,左上一點亮色)
        rect(g, x, y, x + 1, y + 1, c)
        px(g, x, y, hi)
    line(g, 15, 0, 11, 4, "R")              # 畫筆:筆桿
    line(g, 14, 0, 10, 4, "r")
    px(g, 10, 5, "l")                       # 金屬環
    px(g, 9, 5, "l")
    px(g, 9, 6, "b")                        # 沾了藍色的筆尖
    px(g, 8, 7, "b")
    outline(g)
    return g

def sprite_badminton():  # 羽毛球:白色羽毛裙 + 軟木頭
    g = new_grid()
    for y in range(2, 10):              # 羽毛裙(上寬下窄)
        half = 5.6 - (y - 2) * 0.48
        for x in range(SIZE):
            if abs(x + 0.5 - 8) <= half:
                g[y][x] = "w"
    for x in (4, 6, 8, 10, 12):         # 羽毛骨
        line(g, x, 2, 8 + (x - 8) * 0.35, 9, "l")
    rect(g, 3, 2, 12, 2, "l")
    rect(g, 6, 9, 9, 9, "r")            # 紅色束帶
    ellipse(g, 8, 12, 2.8, 2.6, "t")    # 軟木頭
    shade(g, "t", "T", 1.2, 8, 12)
    for y in range(9, 11):
        for x in range(SIZE):
            if g[y][x] == "t":
                g[y][x] = "r"
    outline(g)
    return g


def sprite_volleyball():  # 排球:三組彎曲的色帶(黃、白、藍)
    g = new_grid()
    ellipse(g, 8, 8, 6.5, 6.5, "w")
    for y in range(SIZE):
        for x in range(SIZE):
            if g[y][x] is None:
                continue
            dx, dy = x + 0.5 - 8, y + 0.5 - 8
            r = math.hypot(dx, dy)
            a = (math.atan2(dy, dx) + 0.30 * r) % (2 * math.pi)
            k = int(a / (2 * math.pi) * 3)
            g[y][x] = ("y", "w", "b")[k]
            # 色塊之間的縫線
            frac = (a / (2 * math.pi) * 3) % 1
            if (frac < 0.07 or frac > 0.93) and r > 1.2:
                g[y][x] = "d"
    shade(g, "w", "l", 6.0, 8, 8)
    shade(g, "y", "Y", 6.0, 8, 8)
    shade(g, "b", "B", 6.0, 8, 8)
    outline(g)
    return g


def sprite_baseball_glove():  # 棒球手套 + 球
    g = new_grid()
    ellipse(g, 8.5, 9.5, 5.4, 5.0, "a")
    for x0 in (5, 7, 9, 11):        # 手指
        rect(g, x0, 3, x0 + 1, 8, "a")
        px(g, x0, 2, "a")
        px(g, x0 + 1, 2, "a")
    ellipse(g, 3.0, 9.0, 1.6, 3.2, "a")     # 大拇指
    shade(g, "a", "A", 6.0, 8, 9)
    for x in (6, 8, 10):            # 手指間的縫線
        line(g, x + 0.5, 3, x + 0.5, 7, "N")
    ellipse(g, 9.0, 10.5, 2.7, 2.7, "w")    # 球
    px(g, 7, 9, "r")
    px(g, 7, 11, "r")
    px(g, 11, 9, "r")
    px(g, 11, 11, "r")
    px(g, 10, 12, "l")
    outline(g)
    return g


def sprite_chess():  # 西洋棋(騎士)
    g = new_grid()
    art(g, [
        "....ss.d.....",
        "....sdddd....",
        "...sddddddd..",
        "..sddwddddd..",
        ".sddddddddd..",
        ".ddddddddddd.",
        "..dd..ddddddd",
        "......ddddddd",
        ".....dddddddd",
        "....ddddddddd",
        "....ssssssss.",
        "...dddddddddd",
        "..ddddddddddd",
    ], ox=1, oy=2)
    outline(g)
    return g


# ── 宿舍 ─────────────────────────────────────────────────────────────
def sprite_bed():
    g = new_grid()
    rect(g, 1, 4, 2, 14, "n")       # 床頭板
    rect(g, 13, 7, 14, 14, "n")     # 床尾板
    rect(g, 3, 12, 12, 13, "a")     # 床底
    rect(g, 3, 9, 12, 11, "b")      # 棉被
    rect(g, 7, 9, 12, 9, "f")       # 被子翻折
    rect(g, 3, 11, 12, 11, "B")
    rect(g, 3, 7, 6, 8, "w")        # 枕頭
    rect(g, 3, 8, 6, 8, "l")
    rect(g, 1, 4, 1, 14, "a")
    outline(g)
    return g


def sprite_shirt():  # T 恤(紅色,避免和最前面那件的黃色卡片撞色)
    g = new_grid()
    rect(g, 4, 3, 11, 13, "r")              # 身體
    rect(g, 1, 4, 3, 7, "r")                # 左袖
    rect(g, 12, 4, 14, 7, "r")              # 右袖
    rect(g, 3, 3, 12, 3, "r")               # 肩線
    rect(g, 6, 3, 9, 3, None)               # 領口
    px(g, 7, 4, None)
    px(g, 8, 4, None)
    rect(g, 6, 4, 6, 4, "R")                # 領口內側
    rect(g, 9, 4, 9, 4, "R")
    rect(g, 7, 5, 8, 5, "R")
    rect(g, 1, 7, 3, 7, "R")                # 袖口
    rect(g, 12, 7, 14, 7, "R")
    rect(g, 10, 5, 11, 13, "R")             # 右側陰影
    rect(g, 4, 13, 11, 13, "R")             # 下擺
    rect(g, 4, 4, 5, 6, "h")                # 左肩亮部
    px(g, 2, 5, "h")
    outline(g)
    return g

def sprite_laundry():  # 洗衣機
    g = new_grid()
    rect(g, 2, 1, 13, 14, "w")              # 機身
    for x, y in ((2, 1), (13, 1), (2, 14), (13, 14)):
        px(g, x, y, None)                   # 修圓角
    rect(g, 13, 2, 13, 13, "l")             # 右側與底部陰影
    rect(g, 3, 14, 12, 14, "l")
    rect(g, 2, 4, 13, 4, "l")               # 操作面板分隔線
    rect(g, 4, 2, 6, 2, "f")                # 顯示窗
    px(g, 11, 2, "d")                       # 旋鈕
    px(g, 9, 2, "r")                        # 電源燈
    ellipse(g, 7.6, 9.4, 4.4, 4.4, "d")     # 門框
    ellipse(g, 7.6, 9.4, 3.3, 3.3, "f")     # 玻璃
    for y in range(10, SIZE):               # 下半部是水
        for x in range(SIZE):
            if g[y][x] == "f":
                g[y][x] = "b"
    px(g, 6, 11, "w")                       # 泡泡
    px(g, 9, 12, "w")
    px(g, 6, 8, "w")                        # 玻璃反光
    px(g, 7, 7, "w")
    outline(g)
    return g

def sprite_toy():  # 泰迪熊
    g = new_grid()
    ellipse(g, 4.6, 3.2, 1.9, 1.9, "a")      # 耳朵
    ellipse(g, 11.4, 3.2, 1.9, 1.9, "a")
    ellipse(g, 8, 11.4, 3.6, 3.1, "a")       # 身體
    ellipse(g, 4.6, 13.6, 1.7, 1.5, "a")     # 腳
    ellipse(g, 11.4, 13.6, 1.7, 1.5, "a")
    ellipse(g, 3.8, 10.4, 1.4, 1.8, "a")     # 手
    ellipse(g, 12.2, 10.4, 1.4, 1.8, "a")
    shade(g, "a", "A", 6.0, 8, 8)
    ellipse(g, 8, 6.2, 4.4, 3.5, "a")        # 頭
    for x in range(5, 11):                   # 下巴陰影,把頭和身體分開
        if g[9][x] == "a":
            g[9][x] = "A"
    ellipse(g, 8, 11.6, 1.9, 1.9, "t")       # 肚子
    ellipse(g, 8, 7.8, 2.0, 1.5, "t")        # 口鼻
    px(g, 6, 5, "d")                         # 眼睛
    px(g, 10, 5, "d")
    px(g, 8, 7, "d")                         # 鼻子
    px(g, 4, 3, "m")                         # 耳內
    px(g, 11, 3, "m")
    rect(g, 7, 9, 9, 9, "r")                 # 領結
    px(g, 8, 9, "R")
    outline(g)
    return g


def sprite_pillow():  # 枕頭:四邊鼓起、四個角尖尖的
    g = new_grid()
    for y in range(SIZE):
        for x in range(SIZE):
            nx, ny = (x + 0.5 - 8) / 7.0, (y + 0.5 - 8) / 5.0
            if abs(nx) > 1 or abs(ny) > 1:
                continue
            top = 0.72 + 0.28 * math.cos(math.pi * nx / 2)
            side = 0.80 + 0.20 * math.cos(math.pi * ny / 2)
            if abs(ny) <= top and abs(nx) <= side:
                g[y][x] = "w"
    for sx, sy in ((1, 1), (-1, 1), (1, -1), (-1, -1)):   # 尖尖的四個角,2px 寬,連回枕頭本體
        for i in range(4):
            cx = 8 - 0.5 + sx * (-6.5 + i)
            cy = 8 - 0.5 + sy * (-4.5 + i * 0.75)
            px(g, round(cx), round(cy), "w")
            px(g, round(cx) + sx, round(cy), "w")
    shade(g, "w", "l", 5.5, 8, 8)
    line(g, 4, 8, 11, 8, "l")           # 中間的凹痕
    for x, y in ((4, 6), (8, 5), (12, 6), (6, 10), (10, 10)):   # 枕套上的小花紋
        px(g, x, y, "m")
    outline(g)
    return g


def sprite_alarm_clock():  # 鬧鐘
    g = new_grid()
    ellipse(g, 3.8, 3.6, 2.4, 2.0, "y")     # 鈴鐺
    ellipse(g, 12.2, 3.6, 2.4, 2.0, "y")
    shade(g, "y", "Y", 1.0, 8, 3)
    ellipse(g, 8, 9, 5.6, 5.4, "r")
    shade(g, "r", "R", 4.5, 8, 9)
    ellipse(g, 8, 9, 4.0, 3.8, "w")
    rect(g, 7, 2, 8, 3, "d")        # 鈴錘
    line(g, 8, 9, 8, 6, "d")        # 指針
    line(g, 8, 9, 10, 10, "d")
    px(g, 8, 9, "r")
    px(g, 3, 14, "d")
    px(g, 12, 14, "d")
    outline(g)
    return g


def sprite_toothbrush():  # 牙刷 + 一條牙膏
    g = new_grid()
    rect(g, 1, 10, 9, 11, "b")      # 握把
    rect(g, 1, 11, 9, 11, "B")
    rect(g, 9, 10, 14, 11, "b")     # 刷頭
    rect(g, 9, 11, 14, 11, "B")
    rect(g, 10, 7, 14, 9, "w")      # 刷毛
    for x in (11, 13):
        px(g, x, 9, "l")
    rect(g, 10, 5, 14, 6, "f")      # 牙膏
    px(g, 11, 4, "f")
    px(g, 13, 4, "f")
    px(g, 12, 6, "e")
    px(g, 14, 6, "e")
    rect(g, 2, 10, 5, 10, "f")      # 握把上的亮條
    outline(g)
    return g


def sprite_slippers():  # 室內拖鞋(一雙,從上面看)
    g = new_grid()
    ellipse(g, 4.4, 8.6, 3.4, 6.6, "M")
    ellipse(g, 11.6, 7.4, 3.4, 6.6, "M")
    ellipse(g, 4.4, 8.9, 2.5, 5.6, "m")
    ellipse(g, 11.6, 7.7, 2.5, 5.6, "m")
    for (x0, y0) in ((1, 4), (8, 3)):   # 鞋面(藍色帶子)
        for y in range(y0, y0 + 4):
            for x in range(x0, x0 + 7):
                if g[y][x] is not None:
                    g[y][x] = "b" if y < y0 + 3 else "B"
    px(g, 3, 5, "f")
    px(g, 10, 4, "f")
    outline(g)
    return g


# 順序與 ItemType 一致(每個地點 8 件)
SPRITES = [
    ("book", sprite_book), ("notes", sprite_notes), ("pencil", sprite_pencil), ("textbook", sprite_textbook),
    ("ruler", sprite_ruler), ("eraser", sprite_eraser), ("calculator", sprite_calculator), ("globe", sprite_globe),
    ("noodles", sprite_noodles), ("rice_bowl", sprite_rice_bowl), ("burger", sprite_burger), ("apple", sprite_apple),
    ("bubble_tea", sprite_bubble_tea), ("bento", sprite_bento), ("pizza", sprite_pizza), ("donut", sprite_donut),
    ("soccer", sprite_soccer), ("music", sprite_music), ("basketball", sprite_basketball), ("palette", sprite_palette),
    ("badminton", sprite_badminton), ("volleyball", sprite_volleyball), ("baseball_glove", sprite_baseball_glove), ("chess", sprite_chess),
    ("bed", sprite_bed), ("shirt", sprite_shirt), ("laundry", sprite_laundry), ("toy", sprite_toy),
    ("pillow", sprite_pillow), ("alarm_clock", sprite_alarm_clock), ("toothbrush", sprite_toothbrush), ("slippers", sprite_slippers),
]


# ── PNG 輸出(只用標準函式庫)───────────────────────────────────────
def write_png(path, rows):
    h, w = len(rows), len(rows[0])
    raw = b"".join(b"\x00" + b"".join(bytes(p) for p in row) for row in rows)

    def chunk(tag, data):
        body = tag + data
        return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body) & 0xFFFFFFFF)

    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(raw, 9))
    png += chunk(b"IEND", b"")
    with open(path, "wb") as f:
        f.write(png)


def to_rgba(g):
    return [[(*PALETTE[c], 255) if c else (0, 0, 0, 0) for c in row] for row in g]


def scale(rows, s):
    out = []
    for row in rows:
        wide = [p for p in row for _ in range(s)]
        out.extend([wide] * s)
    return out


def preview(grids, cols=4, s=6):
    """把每個精靈放在「白色圓角卡片 + 奶油底」上,模擬遊戲裡的樣子。"""
    card, gap = 24, 4
    nrows = (len(grids) + cols - 1) // cols
    w = cols * card + (cols + 1) * gap
    pal = list(PALETTE.items())
    sw = 5
    per_row = (w - 2 * gap) // sw
    pal_rows = (len(pal) + per_row - 1) // per_row
    h = gap + nrows * (card + gap) + pal_rows * sw + gap
    canvas = [[(*BG_CREAM, 255)] * w for _ in range(h)]

    def fill(x0, y0, x1, y1, c):
        for y in range(y0, y1):
            for x in range(x0, x1):
                canvas[y][x] = (*c, 255)

    for i, g in enumerate(grids):
        x0 = gap + (i % cols) * (card + gap)
        y0 = gap + (i // cols) * (card + gap)
        fill(x0 + 1, y0 + 1, x0 + card + 1, y0 + card + 1, SHADOW)
        fill(x0, y0, x0 + card, y0 + card, WHITE)
        for cx, cy in ((0, 0), (card - 1, 0), (0, card - 1), (card - 1, card - 1)):
            canvas[y0 + cy][x0 + cx] = (*BG_CREAM, 255)
        for y in range(SIZE):
            for x in range(SIZE):
                c = g[y][x]
                if c:
                    canvas[y0 + 4 + y][x0 + 4 + x] = (*PALETTE[c], 255)
    py = gap + nrows * (card + gap)
    for i, (_, c) in enumerate(pal):
        fill(gap + (i % per_row) * sw, py + (i // per_row) * sw,
             gap + (i % per_row) * sw + sw, py + (i // per_row) * sw + sw, c)
    return scale(canvas, s)


def main():
    out_dir = os.path.join(HERE, "items")
    os.makedirs(out_dir, exist_ok=True)
    grids = []
    for name, fn in SPRITES:
        g = fn()
        for row in g:
            assert len(row) == SIZE
        grids.append(g)
        write_png(os.path.join(out_dir, f"item_{name}.png"), to_rgba(g))
    write_png(os.path.join(HERE, "preview_items.png"), preview(grids, cols=8))
    print("ok:", len(SPRITES), "sprites")


if __name__ == "__main__":
    main()
