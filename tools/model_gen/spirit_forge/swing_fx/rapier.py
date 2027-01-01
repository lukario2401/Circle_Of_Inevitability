"""The rapier's pictures: a fencer among instruments for the stars. Hairlines with graduations, a compass rose that is open in the middle, a chart of the night sky.

    python3 tools/model_gen/spirit_forge/swing_fx/rapier.py [look.png]
"""
import numpy as np

from kit import done, save_fx, save_slash

NIGHT, RIM, FAINT = (.13, .34), (.3, .55), (.3, .3)                                                                # gray, alpha: the sky between the lines, and the dark edge that keeps a bright hairline readable


# ---------- drawing: 'a' holds how bright each pixel is

def dot(a, x, y, light=1.):
    x, y = int(round(x)), int(round(y))
    if 0 <= y < a.shape[0] and 0 <= x < a.shape[1]:
        a[y, x] = max(a[y, x], light)


def line(a, x0, y0, x1, y1, light=1., gap=0):
    """gap: a dotted line, two pixels and then so many without."""
    n = int(max(abs(round(x1) - round(x0)), abs(round(y1) - round(y0)), 1))
    for i in range(n + 1):
        if not gap or i % (2 + gap) < 2:
            dot(a, x0 + (x1 - x0) * i / n, y0 + (y1 - y0) * i / n, light)


def round_(a, cx, cy, r, light=1., inside=lambda degrees: True, gap=0):
    """A circle, thin as one pixel. Degrees from +x toward +y."""
    seen = []
    for d in np.arange(0, 360, 20 / r):
        p = int(round(cx + r * np.cos(np.radians(d)))), int(round(cy + r * np.sin(np.radians(d))))
        if p not in seen[-3:] and inside(d):
            seen.append(p)
    for i, (x, y) in enumerate(seen):
        if not gap or i % (2 + gap) < 2:
            dot(a, x, y, light)


def diamond(a, x, y, r, light=1., full=False):
    for d in range(-r, r + 1):
        for k in (range(-(r - abs(d)), r - abs(d) + 1) if full else (abs(d) - r, r - abs(d))):
            dot(a, x + d, y + k, light)


def inked(a, fill=None, rim=RIM):
    """Gray and alpha: the light, a dark edge of one pixel round it, and the night where 'fill' says so."""
    lit, near = a > .05, np.zeros((a.shape[0] + 2, a.shape[1] + 2), bool)
    for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0)):
        near[1 + dy:1 + dy + a.shape[0], 1 + dx:1 + dx + a.shape[1]] |= lit
    near = near[1:-1, 1:-1] & ~lit
    gray, alpha = np.where(near, rim[0], 1.), np.where(near, rim[1], a)
    if fill is not None:
        dark = fill & ~lit & ~near
        gray, alpha = np.where(dark, NIGHT[0], gray), np.where(dark, NIGHT[1], alpha)
    return np.stack([gray, alpha], -1)


# ---------- the needle: x = from the hand to the point. A ribbon narrows in the first and last twelfth of a line: nothing fine there.

W, H, MID = 96, 17, 8
BEADS = ((44, 1), (60, 2), (75, 3))


def sheath():
    """The coloured body: as slender as the blade, widest before its point, darker below, and a place for three beads."""
    a = np.zeros((H, W, 2))
    for x in range(10, W - 8):
        half = 0 if x < 30 else 1 if x < 54 else 2 if x < 81 else 1 if x < 85 else 0
        for y in range(H):
            d = y - MID
            if abs(d) <= half:
                a[y, x] = (1 if d <= 0 else .6, .95)
            elif abs(d) == half + 1 and x > 14:
                a[y, x] = (.25, .6)
    for x, r in BEADS:
        edge, body = np.zeros((H, W)), np.zeros((H, W))
        diamond(edge, x, MID, r + 1), diamond(body, x, MID, r + 1, full=True)
        a[body > 0], a[edge > 0] = (.16, .8), (1, 1)
    return a


def core():
    """The light in it: a hairline, graduated on one side, and a star in each bead."""
    a = np.zeros((H, W))
    line(a, 12, MID, 26, MID, .9, 1), line(a, 26, MID, W - 9, MID)
    for x in (36, 52, 68):
        line(a, x, MID, x, MID - 4, .8)
    for x, r in BEADS:
        a[MID - r - 1:MID + r + 2, x - r - 1:x + r + 2] = 0
        line(a, x - r + 1, MID, x + r - 1, MID), line(a, x, MID - r + 1, x, MID + r - 1)
    return a


def alidade():
    """The pointer of the astrolabe: from the middle outward, a diamond on the rim and a star at its end."""
    a = np.zeros((H, W))
    line(a, 12, MID, 60, MID, .9, 2), line(a, 60, MID, W - 10, MID)
    for x in range(32, 60, 8):
        line(a, x, MID - 2, x, MID + 2, .9)
    diamond(a, 72, MID, 3, full=True)
    line(a, W - 13, MID - 3, W - 13, MID + 3)
    return inked(a)


def dots(w=64, h=9, mid=4):
    """The line between two stars of a chart."""
    a = np.zeros((h, w))
    line(a, 7, mid, w - 8, mid, 1, 2)
    return inked(a, rim=(.3, .45))


# ---------- where the point stops: pictures of 64 x 64, all within 27 of the middle (the ends of a ribbon again)

N, C = 64, 32


def rose(turned):
    """A compass rose: four long thin points and four short ones round a thin circle; those up and down are the longest."""
    a = np.zeros((N, N))
    at = lambda d, r: np.array((C + r * np.sin(np.radians(d)), C - r * np.cos(np.radians(d))))
    round_(a, C, C, 15, .7)
    for i in range(8):
        d, far = turned + i * 45, 20 if i % 2 else 26 if i % 4 == 0 or turned % 90 else 23
        for side in (-1, 0, 1) if i % 2 == 0 else (0,):
            line(a, *(at(d, 14 if side else 10 if i % 2 == 0 else 16) + side * (at(d + 90, 1) - C)), *at(d, 18 if side else far))
    return inked(a, rim=FAINT)


def light(turned):
    """The light on it when it hits: the points alone."""
    a = np.zeros((N, N))
    for i in range(8):
        k = np.radians(turned + i * 45)
        near, far = (9, 14) if i % 2 else (7, 26 if i % 4 == 0 else 20)
        line(a, C + near * np.sin(k), C - near * np.cos(k), C + far * np.sin(k), C - far * np.cos(k))
    return a


def square():
    """The other dial of the lunge: a square of thin lines, a small diamond at each corner."""
    a = np.zeros((N, N))
    corners = [(C + 24 * np.sin(np.radians(45 + 90 * i)), C - 24 * np.cos(np.radians(45 + 90 * i))) for i in range(4)]
    for p, q in zip(corners, corners[1:] + corners[:1]):
        line(a, *p, *q)
    for x, y in corners:
        diamond(a, round(x), round(y), 2, full=True)
    return a


def hoop(w=128, h=12):
    """A ring of the armillary: a line, its degrees on the outside, a stud every quarter."""
    a = np.zeros((h, w))
    a[4, :] = 1
    for x in range(4, w, 8):
        a[5:7, x] = .9
    for x in range(16, w, 32):
        diamond(a, x, 4, 2, full=True)
    return inked(a, rim=FAINT)


# ---------- round the fencer

def astrolabe(w=128, h=24):
    """The rim of an astrolabe: dark between two lines, degrees from the outer one, a row of small stars."""
    a, fill = np.zeros((h, w)), np.zeros((h, w), bool)
    a[3, :] = a[19, :] = 1
    a[16, 1::3] = .8
    fill[4:19, :] = True
    for x in range(2, w, 4):
        a[14 if x % 16 == 2 else 17:19, x] = 1
    for x in range(10, w, 16):
        r = 3 if x % 32 == 10 else 1
        line(a, x - r, 9, x + r, 9), line(a, x, 9 - r, x, 9 + r)
    for x in range(26, w, 32):
        diamond(a, x, 21, 2, full=True)
    return inked(a, fill)


# the stars of the chart: degrees from straight ahead, distance; each figure's stars are joined
FIGURES = [[(-40, 36), (-22, 24), (-3, 36), (17, 25), (36, 37)],                                     # ahead: a zigzag
           [(-103, 17), (-92, 34), (-72, 38), (-66, 22), (-103, 17)], [(60, 30), (80, 38), (94, 24), (112, 33)],
           [(-128, 34), (-142, 22), (-165, 30), (178, 20), (160, 37), (136, 36), (148, 22), (178, 20)]]                         # behind: a dipper
REACH = (52, 112, 181)                                                                               # how far to each side the chart is drawn, by step


def chart(step, n=128, c=64):
    """A piece of a round chart, straight ahead is +x. What the steps before have drawn is fainter."""
    a, fill, far = np.zeros((n, n)), np.zeros((n, n), bool), 50
    wide, old = REACH[step], REACH[step - 1] if step else -1
    off = lambda d: abs((d + 180) % 360 - 180)
    inside = lambda d: off(d) <= wide
    at = lambda d, r: (c + r * np.cos(np.radians(d)), c + r * np.sin(np.radians(d)))
    ys, xs = np.mgrid[0:n, 0:n]
    r, d = np.hypot(xs - c, ys - c), np.degrees(np.arctan2(ys - c, xs - c))
    fill[(r < far) & (r > 9) & (np.abs(d) <= wide)] = True
    round_(a, c, c, far, 1, inside), round_(a, c, c, 43, .9, inside), round_(a, c, c, 9, 1, inside)
    round_(a, c, c, 27, .55, inside, 3)
    for i in range(-30, 30):
        if off(i * 6) <= wide:
            line(a, *at(i * 6, far - (5 if i % 5 == 0 else 2)), *at(i * 6, far))
    for i in range(12):                                                                              # meridians
        if off(i * 30) <= wide:
            line(a, *at(i * 30, 11), *at(i * 30, 42), .5, 5)
    if wide < 180:
        for side in (-wide, wide):
            line(a, *at(side, 9), *at(side, far))
    for figure in FIGURES[:1 if step == 0 else 3 if step == 1 else 4]:
        for p, q in zip(figure, figure[1:]):
            line(a, *at(*p), *at(*q), .85)
        for i, p in enumerate(figure):
            x, y = map(round, at(*p))
            a[y - 2:y + 3, x - 2:x + 3] = 0
            big = 3 if i == 2 else 2
            line(a, x - big, y, x + big, y), line(a, x, y - big, x, y + big)
            a[y - 1:y + 2, x - 1:x + 2] = 1
    picture = inked(a, fill, (.13, .5))
    if old > 0 and step < 2:
        picture[..., 1] *= np.where(np.abs(d) < old - 1, .75, 1)
    return picture


# ---------- particles

def star(n, points):
    """points: (angle from up, from, to, strength), pixels from the middle, which stays open when 'from' says so."""
    a, c = np.zeros((n, n)), n // 2
    for angle, near, far, strong in points:
        s, k = np.sin(np.radians(angle)), np.cos(np.radians(angle))
        line(a, c + s * near, c - k * near, c + s * far, c - k * far, strong)
    return a


save_slash('rapier_sheath', sheath())
save_slash('rapier_core', core())
save_slash('rapier_alidade', alidade())
save_slash('rapier_dots', dots())
save_slash('rapier_rose', rose(0))
save_slash('rapier_rose_low', rose(45))
save_slash('rapier_light', light(0))
save_slash('rapier_light_low', light(45))
save_slash('rapier_square', square())
save_slash('rapier_hoop', hoop())
save_slash('rapier_astrolabe', astrolabe())
for i in range(3):
    save_slash(f'rapier_chart_{i}', chart(i))
save_fx('rapier_star_0', inked(star(16, [(i * 90, 0, 6, 1) for i in range(4)] + [(45 + i * 90, 0, 2, .9) for i in range(4)])))
save_fx('rapier_star_1', inked(star(16, [(45 + i * 90, 0, 6, 1) for i in range(4)] + [(i * 90, 0, 3, .9) for i in range(4)])))
save_fx('rapier_flash', star(32, [(i * 90, 4, 15 if i % 2 == 0 else 11, 1) for i in range(4)] + [(45 + i * 90, 4, 7, .9) for i in range(4)]))
save_fx('rapier_prick_0', star(8, [(i * 90, 0, 1, 1) for i in range(4)]))
save_fx('rapier_prick_1', star(8, [(i * 90, 0, 3, 1) for i in range(4)]))
done()
