"""Pixel-art 32x32 mod icon generator for HiSplash (Ambar-IconKit v3, NEAREST upscale)."""
import os
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_256 = os.path.join(ROOT, "src", "main", "resources", "assets", "hisplash", "icon.png")
OUT_512 = os.path.join(ROOT, "docs", "icon_512.png")

SIZE = 32
FRAME_OUT = (16, 11, 8, 255)
FRAME_TOP = (240, 178, 60, 255)
FRAME_BOT = (176, 108, 30, 255)
FRAME_RIV = (255, 232, 134, 255)
BG_A = (26, 18, 12, 255)   # amber_classic
BG_B = (31, 22, 15, 255)

PALETTE = {
    ".": None,
    "6": (14, 10, 8, 255),
    "7": (255, 246, 200, 255),
    "8": (255, 224, 114, 255),
    "9": (232, 162, 54, 255),
    "g": (158, 92, 24, 255),
    "h": (104, 58, 16, 255),
    "a": (44, 36, 48, 255),
    "b": (24, 20, 28, 255),
    "e": (18, 14, 22, 255),
    "1": (255, 252, 184, 255),
    "2": (255, 236, 56, 255),
    "3": (244, 192, 28, 255),
    "4": (196, 128, 18, 255),
}

# 22x20 beveled keycap with dark recessed display and glowing splash-yellow "HI!"
KEYCAP = [
    ".66666666666666666666.",
    "6788888888888888888886",
    "6999999999999999999996",
    "699aaaaaaaaaaaaaaaa996",
    "699b1bbb1bb111bb11b996",
    "699b2bbb2bbb2bbb22b996",
    "699b2bbb2bbb2bbb22b996",
    "699b33333bbb3bbb33b996",
    "699b3bbb3bbb3bbb33b996",
    "699b3bbb3bbb3bbbbbb996",
    "699b4bbb4bb444bb44b996",
    "699bbbbbbbbbbbbbbbb996",
    "699eeeeeeeeeeeeeeee996",
    "6999999999999999999996",
    "6gggggggggggggggggggg6",
    "6gggggggggggggggggggg6",
    "6gggggggggggggggggggg6",
    "6gggggggggggggggggggg6",
    "66hhhhhhhhhhhhhhhhhh66",
    ".66666666666666666666.",
]


def build_canvas():
    c = [[BG_A for _ in range(SIZE)] for _ in range(SIZE)]
    for y in range(3, SIZE - 3):
        for x in range(3, SIZE - 3):
            if (((x - 3) // 4) + ((y - 3) // 4)) % 2 == 1:
                c[y][x] = BG_B
    for i in range(SIZE):
        c[0][i] = FRAME_OUT
        c[SIZE - 1][i] = FRAME_OUT
        c[i][0] = FRAME_OUT
        c[i][SIZE - 1] = FRAME_OUT
    for i in range(1, SIZE - 1):
        c[1][i] = FRAME_TOP
        c[i][1] = FRAME_TOP
        c[SIZE - 2][i] = FRAME_BOT
        c[i][SIZE - 2] = FRAME_BOT
    for i in range(2, SIZE - 2):
        c[2][i] = FRAME_OUT
        c[SIZE - 3][i] = FRAME_OUT
        c[i][2] = FRAME_OUT
        c[i][SIZE - 3] = FRAME_OUT
    for rx, ry in ((1, 1), (SIZE - 2, 1), (1, SIZE - 2), (SIZE - 2, SIZE - 2)):
        c[ry][rx] = FRAME_RIV

    for y, row in enumerate(KEYCAP):
        for x, ch in enumerate(row):
            col = PALETTE.get(ch)
            if col is not None:
                c[6 + y][5 + x] = col
    return c


def export(canvas, path, px_size):
    scale = px_size // SIZE
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    px = img.load()
    for y in range(SIZE):
        for x in range(SIZE):
            px[x, y] = canvas[y][x]
    if scale > 1:
        img = img.resize((SIZE * scale, SIZE * scale), Image.Resampling.NEAREST)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path, "PNG")


if __name__ == "__main__":
    canvas = build_canvas()
    export(canvas, OUT_256, 256)
    export(canvas, OUT_512, 512)
    print("Saved", OUT_256, "and", OUT_512)
