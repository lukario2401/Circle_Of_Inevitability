"""Paints the Fool's cloak texture (64 x 64): textures/entity/fool/cloak.png.

Regions match client/fool/FoolCloakShape (keep them in step):
  cape outside (0,0,16,32)  cape inside (16,0,16,32)  cape edge (32,0,1,32)
  hood outside (34,0,16,16) hood inside (50,0,14,14)  hood rim (34,16,16,2)
  mantle outside (0,32,32,8) mantle top (0,40,32,8)   mantle inside (32,32,16,8)  trim (32,40,32,2)
Charcoal cloth with long folds, a silver-gray trim, near-black insides, and a hem that frays into the fog's gray.
Run: python3 tools/item_art/fool_cloak.py
"""
import math
import os
import random

from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets",
                   "circle_of_inevitability", "textures", "entity", "fool", "cloak.png")

CLOTH = (44, 44, 52)
INSIDE = (18, 17, 22)
TRIM = (150, 152, 162)
FOG = (176, 180, 188)

rng = random.Random(17)
img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
px = img.load()


def shade(rgb, f):
    return tuple(max(0, min(255, int(c * f))) for c in rgb)


def mix(a, b, t):
    return tuple(int(x + (y - x) * t) for x, y in zip(a, b))


def cloth(x0, y0, w, h, base, folds=True, hem=False, ragged=False):
    """Cloth with vertical folds; 'hem' fades the bottom rows into fog gray, 'ragged' frays them."""
    fray = [rng.randint(0, 3) for _ in range(w)]
    for y in range(h):
        down = y / max(1, h - 1)
        for x in range(w):
            f = 1.0
            if folds:
                f += .16 * math.sin(x * 1.3 + 0.6) + .07 * math.sin(x * 3.1 + y * .15)
            f += rng.uniform(-.04, .04)
            c = shade(base, f)
            a = 255
            if hem:
                t = max(0.0, (down - .72) / .28)
                c = mix(c, FOG, t * .8)
                a = int(255 - t * 120)
            if ragged and y >= h - fray[x]:
                a = 0
            px[x0 + x, y0 + y] = c + (a,)


# cape: outside, inside, edge
cloth(0, 0, 16, 32, CLOTH, hem=True, ragged=True)
cloth(16, 0, 16, 32, INSIDE, folds=True, hem=True, ragged=True)
for y in range(32):
    t = max(0.0, (y / 31 - .72) / .28)
    px[32, y] = mix(shade(CLOTH, .8), FOG, t * .8) + (int(255 - t * 120),)
# a seam of trim down each side of the outside
for y in range(28):
    for x in (0, 15):
        px[x, y] = shade(TRIM, .75) + (255,)

# hood: outside darker at the top, inside near black, rim silver
for y in range(16):
    for x in range(16):
        f = .9 + .1 * (y / 15) + .1 * math.sin(x * .9) + rng.uniform(-.04, .04)
        px[34 + x, y] = shade(CLOTH, f) + (255,)
for y in range(14):
    for x in range(14):
        px[50 + x, y] = shade(INSIDE, .85 + rng.uniform(-.05, .05)) + (255,)
for y in range(2):
    for x in range(16):
        px[34 + x, 16 + y] = shade(TRIM, (1.05 if y == 0 else .85) + rng.uniform(-.04, .04)) + (255,)

# mantle
cloth(0, 32, 32, 8, shade(CLOTH, 1.05))
for y in range(8):
    for x in range(32):
        f = 1.08 + .05 * math.sin(x * .7) + rng.uniform(-.03, .03)
        px[x, 40 + y] = shade(CLOTH, f) + (255,)
for y in range(8):
    for x in range(16):
        px[32 + x, 32 + y] = shade(INSIDE, .9 + rng.uniform(-.05, .05)) + (255,)
for y in range(2):
    for x in range(32):
        px[32 + x, 40 + y] = shade(TRIM, (1.0 if y == 0 else .8) + .06 * math.sin(x * 1.7)) + (255,)

os.makedirs(os.path.dirname(OUT), exist_ok=True)
img.save(OUT)
print("wrote", os.path.normpath(OUT))
