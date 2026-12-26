"""Pixel-art Minecraft-style title banner for HiSplash. Hand-built 5x7 glyphs, NEAREST upscale."""
import os
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "title.png")

G = {
    "H": ["#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"],
    "I": ["#####", "..#..", "..#..", "..#..", "..#..", "..#..", "#####"],
    "S": [".####", "#....", "#....", ".###.", "....#", "....#", "####."],
    "P": ["####.", "#...#", "#...#", "####.", "#....", "#....", "#...."],
    "L": ["#....", "#....", "#....", "#....", "#....", "#....", "#####"],
    "A": [".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"],
}

TEXT = "HISPLASH"

FACE = [
    (255, 252, 180),
    (255, 236, 96),
    (248, 200, 56),
    (234, 166, 48),
    (206, 132, 34),
    (176, 106, 26),
    (148, 84, 20),
]
SIDE = (118, 64, 16)
SIDE2 = (86, 44, 12)
INK = (22, 14, 10)
BG_A = (26, 20, 16)
BG_B = (31, 24, 19)

cell = 2
GAP = 3
DEPTH = 2
PAD_X = 7
PAD_Y = 6

gw = 5 * cell
gh = 7 * cell
w = PAD_X * 2 + len(TEXT) * gw + (len(TEXT) - 1) * GAP + DEPTH + 1
h = PAD_Y * 2 + gh + DEPTH + 1

img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
px = img.load()

for y in range(h):
    for x in range(w):
        px[x, y] = (BG_A if ((x // 4) + (y // 4)) % 2 == 0 else BG_B) + (255,)

mask = set()
x0 = PAD_X
for ch in TEXT:
    for gy, row in enumerate(G[ch]):
        for gx, c in enumerate(row):
            if c == "#":
                for dy in range(cell):
                    for dx in range(cell):
                        mask.add((x0 + gx * cell + dx, PAD_Y + gy * cell + dy))
    x0 += gw + GAP

for d in range(DEPTH, 0, -1):
    col = SIDE if d == 1 else SIDE2
    for (x, y) in mask:
        if 0 <= x + d < w and 0 <= y + d < h:
            px[x + d, y + d] = col + (255,)

solid = set(mask)
for d in range(1, DEPTH + 1):
    solid |= {(x + d, y + d) for (x, y) in mask}
for (x, y) in list(solid):
    for nx, ny in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)):
        if (nx, ny) not in solid and 0 <= nx < w and 0 <= ny < h:
            px[nx, ny] = INK + (255,)

ys = sorted({y for _, y in mask})
y_min, y_max = ys[0], ys[-1]
for (x, y) in mask:
    t = (y - y_min) / max(1, (y_max - y_min))
    px[x, y] = FACE[min(len(FACE) - 1, int(t * len(FACE)))] + (255,)

for sx, sy in ((3, 3), (w - 5, 4), (w - 6, h - 5)):
    px[sx, sy] = (255, 246, 190, 255)

big = img.resize((w * 8, h * 8), Image.Resampling.NEAREST)
big.save(OUT)
print("Saved", OUT, big.size)
