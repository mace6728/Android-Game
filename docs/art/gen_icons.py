"""像素風地點 / 技能 / UI 圖示產生器(沿用 gen_items.py 的色盤與畫法)。

執行:  python docs/art/gen_icons.py
輸出:  docs/art/icons/*.png(16x16)與 docs/art/preview_icons.png
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import gen_items as gi  # noqa: E402
from gen_items import line, new_grid, outline, px, rect, ellipse, shade, write_png, to_rgba, preview  # noqa: E402


def span(g, y, x0, x1, c):
    for x in range(x0, x1 + 1):
        px(g, x, y, c)


def spans(g, rows, c, oy=0):
    for y, (x0, x1) in rows.items():
        span(g, y + oy, x0, x1, c)


# ── 地點 ─────────────────────────────────────────────────────────────
def cat_library():
    g = new_grid()
    spans(g, {2: (7, 8), 3: (5, 10), 4: (3, 12)}, "l")          # 山牆
    rect(g, 2, 5, 13, 5, "w")                                   # 橫樑
    for x in (3, 6, 9, 12):                                     # 柱子
        rect(g, x, 6, x + 1, 11, "t")
        px(g, x + 1, 11, "T")
    rect(g, 1, 12, 14, 13, "l")                                 # 台階
    rect(g, 1, 13, 14, 13, "T")
    px(g, 7, 3, "e")
    outline(g)
    return g


def cat_cafeteria():
    g = new_grid()
    ellipse(g, 8, 8.6, 4.6, 4.6, "w")                           # 盤子
    shade(g, "w", "l", 4.2, 8, 8.6)
    ellipse(g, 8, 8.6, 2.8, 2.8, "t")
    rect(g, 1, 2, 1, 13, "l")                                   # 叉子
    rect(g, 2, 2, 2, 5, "l")
    px(g, 0, 2, None)
    rect(g, 14, 2, 14, 13, "l")                                 # 刀子
    rect(g, 13, 2, 13, 7, "w")
    outline(g)
    return g


def cat_club():
    g = new_grid()
    rect(g, 3, 1, 4, 14, "n")                                   # 旗桿
    for y, w in zip(range(2, 9), (9, 8, 7, 6, 5, 4, 3)):         # 旗面
        span(g, y, 5, 4 + w, "r")
    shade(g, "r", "R", 5.0, 8, 4)
    px(g, 6, 3, "h")
    px(g, 6, 4, "h")
    rect(g, 1, 14, 6, 14, "A")
    outline(g)
    return g


def cat_dorm():
    g = new_grid()
    spans(g, {2: (7, 8), 3: (6, 9), 4: (5, 10), 5: (4, 11), 6: (3, 12), 7: (2, 13)}, "r")
    rect(g, 3, 8, 12, 13, "t")                                  # 牆
    rect(g, 11, 8, 12, 13, "T")
    rect(g, 7, 10, 8, 13, "n")                                  # 門
    rect(g, 4, 9, 5, 10, "f")                                   # 窗
    rect(g, 10, 9, 10, 10, "f")
    rect(g, 11, 2, 12, 4, "A")                                  # 煙囪
    outline(g)
    return g


# ── 技能 ─────────────────────────────────────────────────────────────
def skill_freeze():
    g = new_grid()
    rect(g, 7, 1, 8, 14, "f")
    rect(g, 1, 7, 14, 8, "f")
    line(g, 3, 3, 12, 12, "f")
    line(g, 12, 3, 3, 12, "f")
    line(g, 4, 3, 13, 12, "f")
    line(g, 11, 3, 2, 12, "f")
    for x, y in ((5, 1), (10, 1), (5, 14), (10, 14), (1, 5), (14, 5), (1, 10), (14, 10)):
        px(g, x, y, "f")
    rect(g, 7, 7, 8, 8, "w")
    outline(g)
    return g


def skill_clear():
    g = new_grid()
    line(g, 13, 1, 7, 7, "n")                                   # 掃把柄
    line(g, 14, 2, 8, 8, "n")
    for i in range(6):                                          # 刷頭
        line(g, 5 + i, 7 + (0 if i < 3 else 1), 1 + i, 13, "y")
    line(g, 3, 8, 9, 8, "A")
    line(g, 2, 9, 9, 9, "A")
    for x, y in ((2, 12), (4, 13), (6, 12)):
        px(g, x, y, "Y")
    outline(g)
    return g


# ── UI ───────────────────────────────────────────────────────────────
def ui_heart():
    g = new_grid()
    rows = {3: (3, 6), 4: (2, 7), 5: (2, 13), 6: (2, 13), 7: (2, 13), 8: (3, 12), 9: (4, 11), 10: (5, 10), 11: (6, 9), 12: (7, 8)}
    spans(g, rows, "r")
    span(g, 3, 9, 12, "r")
    span(g, 4, 8, 13, "r")
    shade(g, "r", "R", 6.0, 8, 7)
    px(g, 4, 4, "h")
    px(g, 3, 5, "h")
    px(g, 4, 5, "h")
    outline(g)
    return g


def ui_heart_broken():  # 關卡失敗:裂成兩半的愛心(和 HUD 的生命愛心同一顆)
    g = new_grid()
    rows = {3: (3, 6), 4: (2, 7), 5: (2, 13), 6: (2, 13), 7: (2, 13), 8: (3, 12), 9: (4, 11), 10: (5, 10), 11: (6, 9), 12: (7, 8)}
    spans(g, rows, "r")
    span(g, 3, 9, 12, "r")
    span(g, 4, 8, 13, "r")
    shade(g, "r", "R", 6.0, 8, 7)
    px(g, 4, 4, "h")
    px(g, 3, 5, "h")
    px(g, 4, 5, "h")
    crack = {3: 8, 4: 8, 5: 7, 6: 7, 7: 8, 8: 9, 9: 8, 10: 7, 11: 7, 12: 8}  # 鋸齒狀的裂痕
    out = new_grid()
    for y, cx in crack.items():                    # 裂痕左邊往左挪 1 格、右邊往右挪 1 格
        for x in range(16):
            c = g[y][x]
            if c is None or x == cx:
                continue
            nx = x - 1 if x < cx else x + 1
            if 0 <= nx < 16:
                out[y][nx] = c
    outline(out)
    return out


def ui_star():
    g = new_grid()
    spans(g, {1: (7, 8), 2: (7, 8), 3: (6, 9), 4: (6, 9), 5: (1, 14), 6: (2, 13), 7: (3, 12), 8: (4, 11),
              9: (4, 11), 10: (3, 6), 11: (3, 5), 12: (2, 4)}, "y")
    spans(g, {10: (9, 12), 11: (10, 12), 12: (11, 13)}, "y")
    shade(g, "y", "Y", 4.5, 8, 7)
    px(g, 7, 3, "z")
    px(g, 3, 6, "z")
    px(g, 4, 6, "z")
    px(g, 7, 4, "z")
    outline(g)
    return g


def ui_trophy():
    g = new_grid()
    rect(g, 4, 2, 11, 7, "y")
    spans(g, {8: (5, 10), 9: (6, 9)}, "y")
    rect(g, 7, 10, 8, 11, "Y")
    rect(g, 5, 12, 10, 13, "Y")
    for y in (3, 4, 5):                                         # 把手
        px(g, 2, y, "y")
        px(g, 13, y, "y")
    px(g, 3, 3, "y")
    px(g, 12, 3, "y")
    px(g, 3, 6, "y")
    px(g, 12, 6, "y")
    rect(g, 5, 3, 5, 6, "z")
    rect(g, 10, 4, 11, 7, "Y")
    outline(g)
    return g


def ui_fire():
    g = new_grid()
    spans(g, {1: (8, 8), 2: (7, 8), 3: (7, 9), 4: (6, 9), 5: (6, 10), 6: (5, 10), 7: (4, 11), 8: (4, 11),
              9: (3, 12), 10: (3, 12), 11: (3, 12), 12: (4, 11), 13: (5, 10), 14: (6, 9)}, "o")
    spans(g, {8: (7, 9), 9: (6, 10), 10: (5, 10), 11: (5, 10), 12: (6, 9), 13: (7, 8)}, "y")
    spans(g, {11: (7, 8), 12: (7, 8), 13: (7, 8)}, "z")
    shade(g, "o", "O", 6.5, 8, 8)
    outline(g)
    return g


def ui_play():
    g = new_grid()
    for i, w in enumerate((2, 3, 4, 5, 6, 7, 7, 6, 5, 4, 3, 2)):
        span(g, 2 + i, 4, 3 + w, "w")
    shade(g, "w", "l", 3.5, 7, 8)
    outline(g)
    return g


def ui_pause():
    g = new_grid()
    rect(g, 3, 2, 6, 13, "b")
    rect(g, 9, 2, 12, 13, "b")
    rect(g, 5, 2, 6, 13, "B")
    rect(g, 11, 2, 12, 13, "B")
    rect(g, 3, 2, 3, 13, "f")
    rect(g, 9, 2, 9, 13, "f")
    outline(g)
    return g


def ui_back():
    g = new_grid()
    spans(g, {3: (6, 7), 4: (5, 7), 5: (4, 7), 6: (3, 7), 7: (2, 13), 8: (2, 13), 9: (3, 7), 10: (4, 7), 11: (5, 7), 12: (6, 7)}, "b")
    for y in (9, 10, 11, 12):
        px(g, 7, y, "B")
    span(g, 8, 8, 13, "B")
    span(g, 7, 6, 7, "f")
    outline(g)
    return g


def ui_replay():
    g = new_grid()
    cx, cy = 8, 8.5
    for y in range(16):
        for x in range(16):
            d = ((x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2) ** 0.5
            if 3.2 <= d <= 5.4 and not (x + 0.5 > cx and y + 0.5 < cy - 1.5):   # 右上留缺口
                g[y][x] = "w"
    spans(g, {1: (9, 9), 2: (9, 10), 3: (9, 12), 4: (9, 14), 5: (9, 12), 6: (9, 10), 7: (9, 9)}, "w")  # 箭頭,尖端朝右
    shade(g, "w", "l", 5.0, 8, 8.5)
    outline(g)
    return g


def ui_settings():  # 齒輪:八個齒直接長在外圈上,中間挖空
    g = new_grid()
    ellipse(g, 8, 8, 5.2, 5.2, "l")                                                         # 齒輪本體
    for x0, y0, x1, y1 in ((7, 1, 8, 3), (7, 12, 8, 14), (1, 7, 3, 8), (12, 7, 14, 8)):  # 上下左右的齒
        rect(g, x0, y0, x1, y1, "l")
    for x0, y0 in ((3, 3), (11, 3), (3, 11), (11, 11)):                                     # 斜角的齒
        rect(g, x0, y0, x0 + 1, y0 + 1, "l")
    shade(g, "l", "s", 1.5, 8, 8)                                                           # 右下半邊較暗
    px(g, 7, 1, "w")                                                                        # 左上亮邊
    px(g, 3, 3, "w")
    px(g, 1, 7, "w")
    px(g, 5, 4, "w")
    px(g, 4, 5, "w")
    ellipse(g, 8, 8, 2.6, 2.6, None)                                                        # 中間的孔
    outline(g)
    return g


def _speaker(g):
    rect(g, 2, 6, 4, 9, "l")
    for x, (y0, y1) in zip(range(5, 9), ((4, 11), (3, 12), (2, 13), (2, 13))):
        rect(g, x, y0, x, y1, "l")
    rect(g, 2, 6, 3, 6, "w")


def ui_volume_on():
    g = new_grid()
    _speaker(g)
    for x, y in ((10, 6), (11, 7), (11, 8), (10, 9)):
        px(g, x, y, "b")
    for x, y in ((12, 4), (13, 5), (13, 6), (13, 7), (13, 8), (13, 9), (13, 10), (12, 11)):
        px(g, x, y, "b")
    outline(g)
    return g


def ui_volume_off():
    g = new_grid()
    _speaker(g)
    line(g, 10, 5, 14, 11, "r")
    line(g, 14, 5, 10, 11, "r")
    line(g, 11, 5, 14, 10, "r")
    line(g, 13, 5, 10, 10, "r")
    outline(g)
    return g


def ui_vibration():
    g = new_grid()
    rect(g, 5, 1, 10, 14, "d")
    rect(g, 6, 3, 9, 11, "f")
    rect(g, 6, 12, 9, 12, "l")
    for x, y in ((3, 4), (2, 5), (2, 6), (2, 9), (2, 10), (3, 11)):
        px(g, x, y, "b")
    for x, y in ((12, 4), (13, 5), (13, 6), (13, 9), (13, 10), (12, 11)):
        px(g, x, y, "b")
    outline(g)
    return g


def ui_shake():
    g = new_grid()
    rect(g, 4, 7, 11, 8, "b")
    spans(g, {}, "b")
    for x, (y0, y1) in zip((1, 2, 3), ((7, 8), (6, 9), (5, 10))):
        rect(g, x, y0, x, y1, "b")
    for x, (y0, y1) in zip((14, 13, 12), ((7, 8), (6, 9), (5, 10))):
        rect(g, x, y0, x, y1, "b")
    rect(g, 4, 8, 11, 8, "B")
    rect(g, 3, 5, 3, 5, "f")
    rect(g, 12, 5, 12, 5, "f")
    outline(g)
    return g


def ui_hint():
    g = new_grid()
    ellipse(g, 8, 6.5, 4.6, 4.6, "y")
    shade(g, "y", "Y", 3.8, 8, 6.5)
    rect(g, 6, 10, 9, 11, "y")
    rect(g, 6, 11, 9, 11, "Y")
    rect(g, 6, 12, 9, 12, "l")
    rect(g, 7, 13, 8, 13, "d")
    rect(g, 5, 3, 5, 4, "z")
    px(g, 6, 2, "z")
    outline(g)
    return g


def ui_speed():
    g = new_grid()
    spans(g, {1: (9, 12), 2: (8, 11), 3: (7, 10), 4: (6, 9), 5: (5, 11), 6: (7, 10), 7: (7, 9), 8: (6, 8),
              9: (5, 7), 10: (5, 6), 11: (4, 5)}, "y")
    spans(g, {5: (9, 11), 6: (9, 10)}, "Y")
    px(g, 9, 1, "z")
    px(g, 8, 2, "z")
    outline(g)
    return g


def ui_delete():
    g = new_grid()
    rect(g, 6, 1, 9, 2, "R")
    rect(g, 2, 3, 13, 4, "r")
    rect(g, 4, 5, 11, 13, "r")
    rect(g, 10, 5, 11, 13, "R")
    for x in (6, 8):
        rect(g, x, 7, x, 12, "h")
    rect(g, 4, 13, 11, 13, "R")
    outline(g)
    return g


def ui_package():
    g = new_grid()
    rect(g, 2, 3, 13, 13, "a")
    rect(g, 2, 3, 13, 5, "u")
    rect(g, 7, 3, 8, 13, "t")
    rect(g, 12, 6, 13, 13, "A")
    rect(g, 2, 13, 13, 13, "A")
    rect(g, 9, 9, 11, 10, "w")
    outline(g)
    return g


def ui_school():
    g = new_grid()
    rect(g, 2, 7, 13, 13, "t")
    rect(g, 12, 7, 13, 13, "T")
    rect(g, 1, 6, 14, 6, "R")
    rect(g, 6, 3, 9, 6, "t")
    spans(g, {1: (7, 8), 2: (6, 9)}, "r")
    px(g, 8, 4, "e")
    rect(g, 7, 10, 8, 13, "n")
    for x, y in ((3, 9), (4, 9), (3, 10), (4, 10), (11, 9), (12, 9), (11, 10), (12, 10)):
        px(g, x, y, "f")
    outline(g)
    return g


def item_bomb():
    g = new_grid()
    ellipse(g, 7.5, 9.5, 5.2, 5.2, "d")                         # 炸彈本體
    shade(g, "d", "k", 3.2, 7.5, 9.5)
    rect(g, 4, 7, 5, 8, "l")                                    # 左上亮部
    px(g, 6, 6, "l")
    rect(g, 7, 3, 9, 4, "A")                                    # 引信座
    line(g, 10, 3, 12, 1, "n")                                  # 引信
    px(g, 13, 1, "y")                                           # 火花
    px(g, 14, 0, "z")
    px(g, 12, 0, "o")
    outline(g)
    return g


def ui_lock():
    g = new_grid()
    for y in range(2, 8):                                       # 鎖環
        rect(g, 5, y, 6, y, "l")
        rect(g, 9, y, 10, y, "l")
    rect(g, 6, 2, 9, 3, "l")
    rect(g, 3, 7, 12, 14, "y")                                  # 鎖身
    rect(g, 11, 7, 12, 14, "Y")
    rect(g, 3, 14, 12, 14, "Y")
    rect(g, 3, 7, 12, 7, "z")
    rect(g, 7, 9, 8, 11, "d")                                   # 鑰匙孔
    rect(g, 7, 12, 8, 12, "d")
    outline(g)
    return g


def ui_shipping():
    g = new_grid()
    rect(g, 1, 4, 9, 11, "w")                                   # 貨廂
    rect(g, 1, 11, 9, 11, "l")
    rect(g, 8, 4, 9, 11, "l")
    rect(g, 1, 4, 9, 4, "l")
    rect(g, 10, 6, 14, 11, "b")                                 # 車頭
    rect(g, 10, 11, 14, 11, "B")
    rect(g, 12, 7, 13, 8, "f")                                  # 車窗
    ellipse(g, 4.5, 12, 1.8, 1.8, "d")                          # 輪子
    ellipse(g, 11.5, 12, 1.8, 1.8, "d")
    px(g, 4, 12, "l")
    px(g, 11, 12, "l")
    outline(g)
    return g


SPRITES = [
    ("cat_library", cat_library), ("cat_cafeteria", cat_cafeteria), ("cat_club", cat_club), ("cat_dorm", cat_dorm),
    ("skill_freeze", skill_freeze), ("skill_clear", skill_clear),
    ("ui_heart", ui_heart), ("ui_heart_broken", ui_heart_broken), ("ui_star", ui_star), ("ui_trophy", ui_trophy), ("ui_fire", ui_fire),
    ("ui_play", ui_play), ("ui_pause", ui_pause), ("ui_back", ui_back), ("ui_replay", ui_replay),
    ("ui_settings", ui_settings), ("ui_volume_on", ui_volume_on), ("ui_volume_off", ui_volume_off),
    ("ui_vibration", ui_vibration), ("ui_shake", ui_shake), ("ui_hint", ui_hint), ("ui_speed", ui_speed),
    ("ui_delete", ui_delete), ("ui_package", ui_package), ("ui_school", ui_school),
    ("item_bomb", item_bomb), ("ui_lock", ui_lock), ("ui_shipping", ui_shipping),
]


def main():
    out_dir = os.path.join(HERE, "icons")
    os.makedirs(out_dir, exist_ok=True)
    grids = []
    for name, fn in SPRITES:
        g = fn()
        grids.append(g)
        write_png(os.path.join(out_dir, f"{name}.png"), to_rgba(g))
    write_png(os.path.join(HERE, "preview_icons.png"), preview(grids, cols=6, s=5))
    print("ok:", len(SPRITES), "icons")


if __name__ == "__main__":
    main()
