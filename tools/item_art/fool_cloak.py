"""Paints the Fool's cloak texture: textures/entity/fool/cloak.png, 64 x 64 in model units, painted at SCALE (4) texels a
unit (256 x 256; FoolCloakShape.TEXTURE_SIZE stays 64, the renderer reads the bigger picture at the same coordinates).

Regions match client/fool/FoolCloakShape (keep them in step), in units:
  cape outside (0,0,16,32)  cape inside (16,0,16,32)  cape edge (32,0,1,32)
  hood outside (34,0,16,16) hood inside (50,0,14,14)  hood rim (34,16,16,2)
  mantle outside (0,32,32,8) mantle top (0,40,32,8)   mantle inside (32,32,16,8)  trim (32,40,32,2)

v2 (luka 2026-12-17, "improve the visuals"): charcoal wool with deep soft folds and a woven grain, a silver trim
embroidered with small four-pointed stars, the same stars stitched down the cape's edges, a lining of dark lilac
silk, and a hem that thins out into the gray fog in wisps.
Run: python3 tools/item_art/fool_cloak.py
"""
import math
import os
import random

from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets",
                   "circle_of_inevitability", "textures", "entity", "fool", "cloak.png")

SCALE = 4
CLOTH = (48, 47, 56)
INSIDE = (26, 22, 34)
LINING = (58, 46, 78)
TRIM = (178, 180, 192)
STITCH = (214, 216, 228)
FOG = (184, 186, 196)

rng = random.Random(17)
img = Image.new("RGBA", (64 * SCALE, 64 * SCALE), (0, 0, 0, 0))
px = img.load()


def shade(rgb, f):
    return tuple(max(0, min(255, int(c * f))) for c in rgb)


def mix(a, b, t):
    return tuple(int(x + (y - x) * t) for x, y in zip(a, b))


def grain(x, y):
    """A woven look: fine crossing threads."""
    return .035 * ((x + y) % 3 == 0) - .03 * ((x - y) % 4 == 0) + rng.uniform(-.025, .025)


def cloth(u0, v0, w, h, base, folds=True, hem=False, ragged=False, fold_scale=1.0):
    """Cloth over the region (units): soft folds, a woven grain; 'hem' thins the bottom into fog, 'ragged' frays it."""
    W, H = w * SCALE, h * SCALE
    x0, y0 = u0 * SCALE, v0 * SCALE
    fray = []
    for x in range(W):                                             # a wavy, wispy edge
        fray.append(int(5 + 4 * math.sin(x * .45) + 3 * math.sin(x * 1.7 + 1) + rng.randint(0, 3)))
    for y in range(H):
        down = y / max(1, H - 1)
        for x in range(W):
            tx = x / max(1, W - 1)
            f = 1.0
            if folds:
                fold = math.sin(tx * math.pi * 5 * fold_scale + .6 + down * .8)
                f += .22 * fold + .08 * math.sin(tx * math.pi * 13 + down * 2)
                f += .12 * max(0, fold) ** 6                       # a sheen along each fold's crest
            f += grain(x, y)
            c = shade(base, f)
            a = 255
            if hem:
                t = max(0.0, (down - .66) / .34)
                c = mix(c, FOG, t ** 1.3 * .85)
                a = int(255 - t ** 1.5 * 150)
            if ragged and y >= H - fray[x]:
                a = 0
            px[x0 + x, y0 + y] = c + (a,)


def star(cx, cy, rgb, r=1):
    """A small four-pointed stitched star."""
    for dx, dy in ((0, 0), (r, 0), (-r, 0), (0, r), (0, -r)):
        if 0 <= cx + dx < img.width and 0 <= cy + dy < img.height and px[cx + dx, cy + dy][3] > 0:
            px[cx + dx, cy + dy] = rgb + (255,)


def trim(u0, v0, w, h, stars=True):
    W, H = w * SCALE, h * SCALE
    for y in range(H):
        for x in range(W):
            edge = 1.08 if y < 2 else .78 if y >= H - 2 else .96
            px[u0 * SCALE + x, v0 * SCALE + y] = shade(TRIM, edge + .05 * math.sin(x * .9) + rng.uniform(-.03, .03)) + (255,)
    if stars:
        for x in range(5, W - 3, 12):
            star(u0 * SCALE + x, v0 * SCALE + H // 2, shade(LINING, 1.3))


# ---- cape: outside, inside (lining), edge
cloth(0, 0, 16, 32, CLOTH, hem=True, ragged=True)
cloth(16, 0, 16, 32, LINING, hem=True, ragged=True, fold_scale=.8)
for y in range(32 * SCALE):
    t = max(0.0, (y / (32 * SCALE - 1) - .66) / .34)
    for x in range(SCALE):
        px[32 * SCALE + x, y] = mix(shade(TRIM, .7), FOG, t * .85) + (int(255 - t ** 1.5 * 150),)
# a silver seam down each side of the outside, stars stitched along it
for y in range(int(32 * SCALE * .72)):
    for x in (0, 1, 16 * SCALE - 2, 16 * SCALE - 1):
        px[x, y] = shade(TRIM, .82 + .08 * ((y // 2) % 2)) + (255,)
for y in range(8, int(32 * SCALE * .66), 14):
    star(5, y, STITCH)
    star(16 * SCALE - 6, y + 7, STITCH)
# a faint Fool's sign (an eye with no pupil) woven high on the back
cx, cy = 8 * SCALE, 6 * SCALE
for a in range(0, 360, 6):
    r = math.radians(a)
    x = cx + int(round(math.cos(r) * 7))
    y = cy + int(round(math.sin(r) * 3.2 * (1 if math.sin(r) > 0 else 1)))
    if px[x, y][3]:
        px[x, y] = mix(px[x, y][:3], STITCH, .55) + (255,)

# ---- hood: outside darker at the crown, inside shadow fading to the lining at the rim, rim silver with stars
cloth(34, 0, 16, 16, shade(CLOTH, .95), fold_scale=.5)
for y in range(16 * SCALE):
    for x in range(16 * SCALE):
        r, g, b, a = px[34 * SCALE + x, y]
        k = .85 + .15 * (y / (16 * SCALE))
        px[34 * SCALE + x, y] = (int(r * k), int(g * k), int(b * k), a)
for y in range(14 * SCALE):
    for x in range(14 * SCALE):
        t = min(1.0, min(x, 14 * SCALE - 1 - x, y) / 10)           # near the opening: lining; deep inside: black
        c = mix(shade(LINING, .9), INSIDE, t)
        px[50 * SCALE + x, y] = shade(c, .9 + rng.uniform(-.05, .05)) + (255,)
trim(34, 16, 16, 2)

# ---- mantle: outside folds, top, lining inside, trim
cloth(0, 32, 32, 8, shade(CLOTH, 1.06), fold_scale=2)
cloth(0, 40, 32, 8, shade(CLOTH, 1.1), folds=False)
for y in range(8 * SCALE):                                          # shoulder seams on the top
    for x in (8 * SCALE, 24 * SCALE):
        px[x, 40 * SCALE + y] = shade(CLOTH, .8) + (255,)
cloth(32, 32, 16, 8, LINING, folds=False)
trim(32, 40, 32, 2)

os.makedirs(os.path.dirname(OUT), exist_ok=True)
img.save(OUT, optimize=True)
print("wrote", os.path.normpath(OUT))
