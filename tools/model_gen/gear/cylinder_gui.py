"""The picture behind a revolver's open cylinder (client/revolver/CylinderScreen). Run from the repository's root."""
from math import hypot, atan2, pi, cos
from random import Random
from PIL import Image

CX, CY, W, H, INV = 88, 68, 176, 212, 130          # as in item/revolver/CylinderMenu
rnd = Random(6)
im = Image.new("RGBA", (256, 256))
px = im.load()

def box(x0, y0, x1, y1, c):
    for y in range(y0, y1):
        for x in range(x0, x1):
            px[x, y] = c

G, WH, DK, BK = (198, 198, 198, 255), (255, 255, 255, 255), (85, 85, 85, 255), (0, 0, 0, 255)
box(2, 0, W - 2, H, BK); box(0, 2, W, H - 2, BK); box(1, 1, W - 1, H - 1, BK)
box(1, 2, W - 1, H - 2, G); box(2, 1, W - 2, H - 1, G)
box(2, 1, W - 3, 3, WH); box(1, 2, 3, H - 3, WH)
box(3, H - 3, W - 2, H - 1, DK); box(W - 3, 3, W - 1, H - 2, DK)

def slot(x, y):
    box(x - 1, y - 1, x + 17, y + 17, (139, 139, 139, 255))
    box(x - 1, y - 1, x + 16, y, (55, 55, 55, 255)); box(x - 1, y - 1, x, y + 16, (55, 55, 55, 255))
    box(x, y + 16, x + 17, y + 17, WH); box(x + 16, y, x + 17, y + 17, WH)

for i in range(27): slot(8 + i % 9 * 18, INV + i // 9 * 18)
for i in range(9): slot(8 + i * 18, INV + 58)

# the cylinder: blued steel, lit from the top left
def steel(x, y, r, light=0):
    a = atan2(y, x)
    v = 74 + 16 * cos(a + 3 * pi / 4) + 5 * cos(4 * a) + light + rnd.randint(-2, 2)
    return (int(v * .86), int(v * .95), int(v * 1.12), 255)

for y in range(-44, 44):
    for x in range(-44, 44):
        dx, dy = x + .5, y + .5
        r = hypot(dx, dy)
        if r >= 43: continue
        c = steel(dx, dy, r)
        if r > 42: c = (22, 24, 30, 255)
        elif r > 40.6: c = steel(dx, dy, r, 34 if dx + dy < 0 else -26)
        elif 9 < r <= 10: c = (28, 30, 38, 255)
        elif 7 < r <= 9: c = steel(dx, dy, r, 30 if dx + dy < 0 else -10)
        elif r <= 2.6: c = (24, 24, 30, 255)
        elif r <= 7: c = steel(dx, dy, r, 12)
        px[CX + x, CY + y] = c

# one chamber (at 176, 0), and the one that fires next, with a gold rim (at 176, 22)
for row, rim in enumerate([((150, 160, 178), (40, 44, 54)), ((246, 206, 92), (150, 98, 22))]):
    for y in range(22):
        for x in range(22):
            dx, dy = x - 10.5, y - 10.5
            r = hypot(dx, dy)
            if r > 11: continue
            if r > 9.6: c = rim[0] if dx + dy > 0 else rim[1]
            else:
                v = int(20 + 14 * max(0, (dx + dy) / 14))
                c = (v, v, v + 5)
            px[176 + x, row * 22 + y] = c + (255,)

im.save("src/main/resources/assets/circle_of_inevitability/textures/gui/revolver_cylinder.png")
