"""The plates of key 7 (models3.py): the blade, the web, the sky, the panes of another past, the cards, the river of fate.

SIGNS3 holds the signs of what Sever cuts ('cut_future'...) and of the ends the Eternal Edict names ('end_death'...), drawn as
pictures.SIGNS are; icons3.py makes the small icons out of them, models3.py the solid ones.
"""
import math

import numpy as np
from PIL import Image

from art import BRIGHT, CUT, DARK, LINEN, NIGHT, RIVER, SILVER, STEEL, Ink, blur, edge, flat, glow, letter, metal, picture, ramp, smooth, soft_noise, stack
from kit import PLATES, plate
from pictures import BLUE, CLOTH, IRON, RED, grid

SIN, COS, TAU = math.sin, math.cos, math.tau


# ------------------------------------------------------------------ the blade. v: tip to guard; u: its edge (0) to its ridge (1)

def blade_side(w, h, night, letters=0):
    u, v = grid(w, h)
    grain = np.asarray(Image.fromarray((soft_noise(w * 6, h, 10, 11 + night) * 255).astype('uint8')).resize((w, h)), float) / 255
    if night:
        sheen = np.exp(-(((u * .35 + v * 3.2) % 1 - .5) / .09) ** 2) * .3
        t = .12 + grain * .22 + sheen + .55 * np.exp(-(u / .07) ** 2) + .12 * np.exp(-((u - 1) / .1) ** 2)
        img = picture(ramp(t, '07080D', '12141E', '262C40', '6B7EA4', 'C6D6EA'), np.ones(t.shape))
        rnd = np.random.RandomState(8)
        stars = np.zeros(t.shape)
        for _ in range(int(w * h / 90)):                            # a night sky, seen small
            stars[rnd.randint(2, h - 2), rnd.randint(int(w * .2), w - 1)] = rnd.uniform(.35, 1)
        img = stack(img, flat(stars, 'DCE8F8', .9))
    else:
        t = .5 + grain * .22 - .2 * u + .5 * np.exp(-(u / .16) ** 2) + .08 * np.sin(v * 9 + u * 2)
        img = picture(ramp(t, '65789A', 'A3B5CF', SILVER, 'F3F8FF', 'FFFFFF'), np.ones(t.shape))
    ink = Ink(w, h, (16, 16 * h / w), 4)                            # one thread runs up along it, waving, a drop at every turn
    long = 16 * h / w
    pts = [(10.5 + 2.4 * SIN(i / 60 * TAU * (3 if letters else 2.5)), long * (.1 + .88 * i / 60)) for i in range(61)]
    if letters:
        for i in range(letters):
            letter(ink, i * 5 + (3 if night else 0), 9.4, long * (.2 + .76 * (i + .5) / letters), .92, 1.2)
    else:
        ink.line(pts, .9)
    return stack(img, flat(ink.mask, '8FB4D8' if night else '4B5E80', .85 if night else .6))


PLATES['blade_moon'] = lambda: blade_side(16, 128, 0)
PLATES['blade_night'] = lambda: blade_side(16, 128, 1)
PLATES['judge_moon'] = lambda: blade_side(40, 256, 0, 7)
PLATES['judge_night'] = lambda: blade_side(40, 256, 1, 7)


@plate
def cleft():
    """Where the blade stood: a slit in the ground with light in it, cracks running from it (128, seen from above)."""
    n = 128
    rnd = np.random.RandomState(5)
    dark, lit, red = Ink(n, big=6), Ink(n, big=6), Ink(n, big=6)
    slit = lambda ink, k, half: ink.poly([(8 - half, 8), (8, 8 - 1.0 * k), (8 + half, 8), (8, 8 + 1.0 * k)])
    for i in range(13):
        a = TAU * i / 13 + rnd.uniform(-.2, .2)
        r, x, y, pts = 0, 8 + 2.4 * COS(a), 8 + .5 * SIN(a), []
        for j in range(6):
            pts.append((x, y))
            step = rnd.uniform(.5, 1.25) * (1.25 if i % 2 else .8)
            b = a + rnd.uniform(-.75, .75)
            x, y = x + step * COS(b), y + step * SIN(b)
        dark.line(pts, lambda q: .42 * (1 - q) + .06)
        lit.line(pts, lambda q: .16 * (1 - q) + .04)
    slit(dark, 1.15, 4.4), slit(lit, .62, 3.7), slit(red, .3, 3.1)
    u, v = grid(n)
    far = np.clip((1 - np.hypot(u - .5, v - .5) * 2) * 3, 0, 1)
    return stack(glow(dark.mask * far, 4, '0A0C14', .8), flat(dark.mask * far, '06070C', .95), glow(lit.mask * far, 1.6, RIVER, .5), flat(lit.mask * far, 'EAF3FF', .95), flat(red.mask, CUT, .95))


# ------------------------------------------------------------------ the web (one picture of 2 x 192, in four plates)

WEB = 384


def web_picture():
    if 'img' in _web:
        return _web['img']
    rnd = np.random.RandomState(31)
    n, spokes, rings = WEB, 18, 10
    a = [TAU * (i + rnd.uniform(-.2, .2)) / spokes for i in range(spokes)]
    r = [.55 + 7.2 * ((j + 1) / rings) ** 1.25 for j in range(rings)]
    ink, drops, fine = Ink(n, big=4), Ink(n, big=4), Ink(n, big=4)
    at = lambda q, rr: (8 + rr * COS(q), 8 + rr * SIN(q))
    for i in range(spokes):
        ink.line([(8, 8), at(a[i], 7.95)], lambda q: .075 - .04 * q)
    for j in range(rings):
        for i in range(spokes):
            b, c = a[i], a[(i + 1) % spokes] + (TAU if i == spokes - 1 else 0)
            r0, r1 = r[j] * (1 + .02 * SIN(i * 3 + j)), r[j] * (1 + .02 * SIN((i + 1) % spokes * 3 + j))
            if (i * 7 + j * 3) % 23 == 0:                           # a strand is missing here and there
                continue
            pts = [at(b + (c - b) * q, (r0 + (r1 - r0) * q) * (1 - .10 * SIN(math.pi * q))) for q in np.linspace(0, 1, 9)]
            fine.line(pts, .042)
            if (i * 5 + j * 2) % 4 == 0:
                drops.dot(*at(b, r0), .085 + .03 * ((i + j) % 3))
            if (i + j * 3) % 7 == 0:
                drops.dot(*pts[4], .07)
    ink.oval(8, 8, .34, width=.06)
    u, v = grid(n)
    far = np.clip((1 - np.hypot(u - .5, v - .5) * 2) * 9, 0, 1)
    both = np.maximum(ink.mask, fine.mask * .85) * far
    shade = np.clip(1 - np.hypot(u - .5, v - .5) * 2, 0, 1) ** .5
    _web['img'] = stack(flat(shade, '0B0E18', .34), glow(both, 1.8, RIVER, .5), flat(both, 'F2F8FF', .95), glow(drops.mask, 1.6, 'BFD8F2', .7), flat(drops.mask * far, 'FFFFFF'))
    return _web['img']


_web = {}
for _i in range(4):
    PLATES[f'web_{_i}'] = (lambda i: lambda: web_picture().crop((i % 2 * WEB // 2, i // 2 * WEB // 2, (i % 2 + 1) * WEB // 2, (i // 2 + 1) * WEB // 2)))(_i)


@plate
def cocoon():
    """Threads wound round someone (64 x 64): it tiles sideways."""
    w, h = 64, 64
    ink = Ink(w, h, (16, 16), 6)
    rnd = np.random.RandomState(3)
    for i in range(15):
        y, lean, bow = rnd.uniform(-1, 16), rnd.choice([-1, 1]) * rnd.uniform(.6, 3.2), rnd.uniform(-.6, .6)
        for shift in (-16, 0, 16):
            ink.line([(x + shift, y + lean * SIN(TAU * x / 16) + bow * SIN(TAU * x / 8)) for x in np.linspace(0, 16, 26)], .2 + .12 * (i % 3))
    u, v = grid(w, h)
    m = ink.mask * np.clip(np.minimum(v, 1 - v) * 9, 0, 1)
    return stack(glow(m, 1.4, RIVER, .45), flat(m, 'F2F8FF', .95))


# ------------------------------------------------------------------ the sky

@plate
def sky_face():
    """A piece of the sky (96): night, stars, and the bright lines along which it broke."""
    n = 96
    u, v = grid(n)
    t = soft_noise(n, n, 34, 2) * .5 + soft_noise(n, n, 13, 9) * .28
    img = picture(ramp(t, '0A0D18', '141B30', '27385A', '4F719C'), np.ones(t.shape))
    rnd = np.random.RandomState(12)
    stars, big, cracks = np.zeros(t.shape), Ink(n, big=6), Ink(n, big=6)
    for _ in range(90):
        stars[rnd.randint(0, n), rnd.randint(0, n)] = rnd.uniform(.3, 1)
    for _ in range(9):
        x, y, k = rnd.uniform(1, 15), rnd.uniform(1, 15), rnd.uniform(.35, .8)
        big.line([(x - k, y), (x + k, y)], lambda q: .22 * SIN(math.pi * q)).line([(x, y - k), (x, y + k)], lambda q: .22 * SIN(math.pi * q)).dot(x, y, .14)
    for pts in (((0, 3), (4, 5), (6.5, 4), (9, 7.5), (13, 6.6), (16, 9)), ((9, 7.5), (8, 11), (10.4, 13), (9.6, 16)), ((4, 5), (3, 9), (0, 11)), ((6.5, 4), (8.4, 0))):
        cracks.line(pts, .2)
    return stack(img, flat(stars, 'E6F0FF'), glow(big.mask, 1.4, RIVER, .7), flat(big.mask, 'FFFFFF'), glow(cracks.mask, 1.5, RIVER, .45), flat(cracks.mask, 'E6F0FC'))


@plate
def sky_hole():
    """The place it fell out of (96, seen from below): nothing behind, a rim of broken light, threads that hung there."""
    n = 96
    ink = Ink(n, big=6)
    rnd = np.random.RandomState(7)
    pts = []
    for i in range(17):
        a = TAU * i / 17
        k = rnd.uniform(4.6, 6.4)
        pts.append((8 + k * COS(a), 8 + k * SIN(a)))
    ink.poly(pts)
    rim = Ink(n, big=6).line(pts + pts[:2], .32)
    out = Ink(n, big=6)
    for i in range(0, 17, 2):
        a = TAU * i / 17
        x, y = pts[i]
        out.line([(x, y), (x + 1.2 * COS(a + .4), y + 1.2 * SIN(a + .4)), (x + 1.9 * COS(a - .1), y + 1.9 * SIN(a - .1))], lambda q: .2 - .14 * q)
    m = np.maximum(rim.mask, out.mask)
    return stack(glow(ink.mask, 5, '1A2438', .8), flat(ink.mask, '04050A', .97), glow(m, 2.2, RIVER, .7), flat(m, 'F2F8FF'))


@plate
def night_dome():
    """The inside of a dome (256 x 96): the sky as the judge sees it. It tiles sideways; v from the top to the ground."""
    w, h = 256, 96
    u, v = grid(w, h)
    t = soft_noise(w, h, 40, 4, True) * .45 + soft_noise(w, h, 15, 6, True) * .2 + v * .12
    alpha = np.clip(.93 - np.clip(v - .8, 0, 1) * 4.4, 0, 1)
    img = picture(ramp(t, '05060C', '0C1020', '1B2540', '33486C'), alpha)
    rnd = np.random.RandomState(21)
    stars, threads = np.zeros((h, w)), np.zeros((h, w))
    for _ in range(210):
        stars[int(rnd.uniform(0, .86) * h), rnd.randint(0, w)] = rnd.uniform(.25, 1)
    for i in range(40):                                             # threads hang out of the dark, each with its drop
        x, end = rnd.randint(0, w), rnd.uniform(.3, .82)
        rows = np.arange(h) / h
        threads[:, x] = np.maximum(threads[:, x], np.where(rows < end, .1 + .34 * rows / end, 0))
        y = int(end * h)
        for dy, k in ((0, .6), (1, .9), (2, .9)):
            threads[min(h - 1, y + dy), x] = k
    return stack(img, flat(stars, 'E6F0FF', .9), flat(threads, 'D8E2EE', .95))


# ------------------------------------------------------------------ the loom's work

def pattern(red):
    """A round of plaited threads with a drop at its heart (128)."""
    n = 128
    img = [flat(Ink(n, big=6).oval(8, 8, 6.9).mask, '0B0E18', .42)]
    turns, lobes = 3, 8
    steps = 420
    line = []
    for i in range(steps + 1):                                      # one endless thread that goes over and under itself
        q = TAU * turns * i / steps
        r = 4.9 + 1.55 * COS(q * lobes / turns)
        line.append((8 + r * COS(q), 8 + r * SIN(q), COS(q * lobes / turns * .5 + .4)))
    piece = 7
    parts_at = {p[:2]: i for i, p in reversed(list(enumerate(line)))}
    parts = [(line[i:i + piece + 1], sum(p[2] for p in line[i:i + piece + 1])) for i in range(0, steps, piece)]
    for part, _ in sorted(parts, key=lambda p: p[1]):
        pts = [p[:2] for p in part]
        first = parts_at[pts[0]]
        m = Ink(n, big=6).line([p[:2] for p in line[max(0, first - 2):first + piece + 3]], .52).mask
        img += [flat(Ink(n, big=6).line(pts[1:-1], .84).mask, NIGHT, .75), metal(m, '8FA6C6', SILVER, 'FFFFFF', r=.8)]
    inner = Ink(n, big=6).oval(8, 8, 2.7, width=.16).oval(8, 8, 7.1, width=.14)
    for i in range(8):
        a = TAU * (i + .5) / 8
        inner.line([(8 + 2.7 * COS(a), 8 + 2.7 * SIN(a)), (8 + 3.5 * COS(a), 8 + 3.5 * SIN(a))], .16).dot(8 + 7.1 * COS(a), 8 + 7.1 * SIN(a), .34)
    drop_ = Ink(n, big=6).drop(8, 6.2, .88)
    img += [glow(inner.mask, 2, RIVER, .6), flat(inner.mask, 'F2F8FF'), glow(drop_.mask, 2.4, RIVER, .8), metal(drop_.mask, r=1.6)]
    if red:                                                         # and one that does not belong
        bad = Ink(n, big=6).line([(1.1, 5.2), (4.2, 7.6), (6.4, 5.9), (9.4, 9.9), (11.4, 8.3), (14.9, 11.6)], .5)
        img += [flat(blur(bad.mask, .8), NIGHT, .9), metal(bad.mask, *RED, r=.8), glow(bad.mask, 2, CUT, .35)]
    return stack(*img)


PLATES['pattern_good'] = lambda: pattern(False)
PLATES['pattern_bad'] = lambda: pattern(True)

PANE = (44, 52)
FADED = ('1C2436', '4E6488', '9FB4D0', 'E8EEF4')


def pane(which):
    """What never happened, faded like an old photograph: 0 a house at evening, 1 two of them hand in hand, 2 someone small under a tree, 3 a road and who went away."""
    w, h = PANE
    new = lambda: Ink(w, h, (22, 26), 8)
    u, v = grid(w, h)
    sky = picture(ramp(.72 - v * .3 + (soft_noise(w, h, 12, which + 3) - .5) * .22, *FADED), np.ones((h, w)))
    art = [sky]
    dark = lambda ink, c='26324C', a=.95: art.append(flat(ink.mask, c, a))
    if which == 0:
        dark(new().poly([(0, 19), (8, 16.6), (22, 18.6), (22, 26), (0, 26)]), '46597A')
        dark(new().poly([(6, 12), (11, 7.4), (16, 12)]), '1F2A42')
        dark(new().poly([(7, 12), (15, 12), (15, 18.6), (7, 18.6)]), '31405E')
        dark(new().poly([(12.6, 7), (14, 7), (14, 10.4), (12.6, 9.4)]), '1F2A42')
        dark(new().poly([(8.4, 13.4), (10.4, 13.4), (10.4, 15.4), (8.4, 15.4)]), 'FFFFFF')
        dark(new().poly([(12, 14.2), (13.8, 14.2), (13.8, 18.6), (12, 18.6)]), '1A2338')
        dark(new().curve([(13, 18.6), (12.4, 21), (15, 23), (13.6, 26)], 1.4), 'B9C8DC')
        dark(new().oval(17.6, 5, 1.7), 'FFFFFF')
    elif which == 1:
        dark(new().poly([(0, 21), (22, 20), (22, 26), (0, 26)]), '5A6E90')
        for x, y, k, c in ((7.6, 8, 1.2, '1F2A42'), (14.6, 11, .9, '33425F')):
            dark(new().oval(x, y, 1.55 * k).poly([(x - 1.5 * k, y + 2 * k), (x + 1.5 * k, y + 2 * k), (x + 2.3 * k, y + 11 * k), (x - 2.3 * k, y + 11 * k)]), c)
        dark(new().line([(8.8, 11.4), (11.4, 15), (13.8, 14)], 1.0), '1F2A42')
    elif which == 2:
        dark(new().poly([(0, 20.4), (12, 19), (22, 21), (22, 26), (0, 26)]), '4E6284')
        dark(new().line([(14.6, 21), (14.2, 12)], lambda q: 1.9 - .7 * q).line([(14.2, 14), (11.4, 10)], .8).line([(14.3, 13), (17.4, 9.6)], .8), '1A2338')
        crown = new()
        for x, y, r in ((11, 8, 3.4), (15, 6, 3.8), (18, 8.6, 3), (13.4, 10, 2.8)):
            crown.oval(x, y, r)
        dark(crown, '2C3B58', .92)
        dark(new().dot(7.4, 15.6, 1.2).poly([(6.4, 17), (8.4, 17), (8.9, 20.8), (5.9, 20.8)]), 'FFFFFF')
    else:
        dark(new().poly([(0, 15.4), (22, 14.6), (22, 26), (0, 26)]), '5A6E90')
        dark(new().poly([(10.4, 15), (11.8, 15), (17.4, 26), (3.6, 26)]), 'C6D3E4')
        dark(new().dot(11.1, 10.6, 1.0).poly([(10.2, 11.8), (12, 11.8), (12.4, 16), (9.8, 16)]), '1A2338')
        dark(new().line([(2.6, 15.6), (2.6, 9)], .8).line([(1, 11), (4.2, 11)], .8), '26324C')
        dark(new().line([(18.6, 15), (18.6, 6.4)], .6).line([(18.6, 9), (20.6, 7)], .5).line([(18.6, 10.6), (16.8, 8.8)], .5), '26324C')
    far = np.clip(np.hypot((u - .5) * 1.7, (v - .5) * 1.7), 0, 1.3)
    art.append(flat(np.clip(far - .55, 0, 1), '141A2A', .75))
    img = np.asarray(stack(*art), float).copy()
    x, y = u * w, v * h
    rim = (np.minimum(x, w - x) < 3) | (np.minimum(y, h - y) < 3)
    paper = ramp(.55 + (soft_noise(w, h, 6, 1) - .5) * .5, 'AEB6C6', LINEN, 'FFFFFF')
    img[rim, :3] = paper[rim]
    holes = np.minimum(x, w - x) + np.minimum(y, h - y) < 3.0      # the corners are worn round
    img[holes, 3] = 0
    return picture(img[..., :3], img[..., 3] / 255)


for _i in range(4):
    PLATES[f'pane_{_i}'] = (lambda i: lambda: pane(i))(_i)


@plate
def card_back():
    """What a possible future looks like before it is chosen (30 x 48): a drop in a web."""
    w, h = 30, 48
    new = lambda: Ink(w, h, (15, 24), 8)
    card = new().blob([(1, .8), (7.5, .4), (14, .8), (14.6, 12), (14, 23.2), (7.5, 23.6), (1, 23.2), (.4, 12)])
    line = new().poly([(1.6, 1.6), (13.4, 1.6), (13.4, 22.4), (1.6, 22.4)])
    inner = new().poly([(2.1, 2.1), (12.9, 2.1), (12.9, 21.9), (2.1, 21.9)])
    rim = np.clip(line.mask - inner.mask, 0, 1)
    web = new()
    for i in range(8):
        a = TAU * i / 8
        web.line([(7.5, 12), (7.5 + 6 * COS(a), 12 + 9 * SIN(a))], .28)
    for r in (.42, .74):
        web.line([(7.5 + 5.6 * r * COS(TAU * i / 8), 12 + 8.6 * r * SIN(TAU * i / 8)) for i in range(9)], .28)
    d = new().drop(7.5, 8.2, 1.75)
    u, v = grid(w, h)
    face = picture(ramp(.3 + (1 - v) * .4 + (soft_noise(w, h, 8, 2) - .5) * .3, '0C0F1A', '1B2338', '30405F'), card.mask)
    return stack(face, metal(np.clip(card.mask - line.mask * .999, 0, 1), r=.8), flat(web.mask * inner.mask, RIVER, .8), flat(rim, SILVER, .8), glow(d.mask, 1.6, RIVER, .7), metal(d.mask, r=1.2))


# ------------------------------------------------------------------ the river of fate

@plate
def fate_water():
    """A quarter of it (256; its middle the lower right corner): dark water with long slow light on it, a broken shore."""
    n = 256
    u, v = grid(n)
    x, y = 1 - u, 1 - v
    r = np.hypot(x, y)
    a = np.arctan2(y, x) / (math.pi / 2)
    shore = .93 + .05 * np.sin(a * 9.4) * np.sin(a * math.pi) + (soft_noise(n, n, 40, 3) - .5) * .09
    deep = soft_noise(n, n, 60, 5) * .5 + soft_noise(n, n, 22, 6) * .3
    long = np.asarray(Image.fromarray((soft_noise(n * 2, n, 30, 15) * 255).astype('uint8')).resize((n, n)), float) / 255
    band = np.maximum(0, np.sin((x * .8 + y * 1.6 + long * .5) * 26)) ** 10 * np.clip(soft_noise(n, n, 16, 9) * 2.4 - 1.0, 0, 1)
    foam = np.exp(-((r - shore + .012) / .006) ** 2) * np.clip(soft_noise(n, n, 10, 2) * 2.6 - .7, 0, 1) + .4 * np.exp(-((r - shore + .05) / .005) ** 2) * np.clip(soft_noise(n, n, 12, 4) * 2.6 - 1.1, 0, 1)
    rings = np.maximum(0, np.sin((r + long * .12) * 62)) ** 14 * np.clip(soft_noise(n, n, 20, 13) * 2.6 - 1.2, 0, 1)
    glints = (soft_noise(n, n, 2.2, 31) > .86) * np.clip(soft_noise(n, n, 30, 33) * 2 - .7, 0, 1)
    light = np.clip(band * .95 + rings * .5 + foam + glints * .8, 0, 1)
    body = np.clip((shore - r) * 60, 0, 1)
    return picture(ramp(deep * .42 + light, '04060D', '0A1020', '182640', '4C6E98', SILVER), body * np.clip(.84 + .16 * light, 0, 1))


def current(seed, count):
    """Streams of light running along v, waving, thinning away at both ends (64 x 256)."""
    w, h = 64, 256
    rnd = np.random.RandomState(seed)
    ink, fine = Ink(w, h, (16, 64), 5), Ink(w, h, (16, 64), 5)
    for i in range(count):
        x, k, p, m = rnd.uniform(2.4, 13.6), rnd.uniform(.5, 1.7), rnd.uniform(0, 6), rnd.uniform(.7, 1.5)
        y0, y1 = rnd.uniform(0, 22), rnd.uniform(40, 64)
        pts = [(x + k * SIN(p + m * TAU * q), y0 + (y1 - y0) * q) for q in np.linspace(0, 1, 40)]
        broad = rnd.uniform(.25, .75)
        (ink if i % 3 == 0 else fine).line(pts, (lambda b: lambda q: b * SIN(math.pi * q) ** .7 + .04)(broad if i % 3 == 0 else broad * .4))
    beads = Ink(w, h, (16, 64), 5)
    for _ in range(5):
        beads.dot(rnd.uniform(3, 13), rnd.uniform(10, 54), rnd.uniform(.3, .55))
    u, v = grid(w, h)
    ends = np.clip(np.minimum(v, 1 - v) * 4.5, 0, 1) * np.clip(np.minimum(u, 1 - u) * 14, 0, 1)
    both = np.maximum(ink.mask, fine.mask * .8) * ends
    return stack(glow(both, 3, RIVER, .55), flat(both, 'E4F0FC', .9), glow(beads.mask, 2.4, 'DCEBFA', .8), flat(beads.mask, 'FFFFFF'))


PLATES['current_0'] = lambda: current(4, 9)
PLATES['current_1'] = lambda: current(19, 12)


# ------------------------------------------------------------------ signs: what Sever cuts, which end is named

SIGNS3 = {}


def sign3(fn):
    SIGNS3[fn.__name__] = fn
    return fn


GOLDEN = ('6A4E22', 'A8833E', 'E0C070', 'FFF0C0')


def cut_line(new):
    c = new().line([(14.4, 2.2), (1.6, 13.6)], lambda q: .35 + 1.25 * SIN(math.pi * q))
    return stack(edge(c.mask), metal(c.mask, *RED))


@sign3
def cut_future(new):
    """An hourglass."""
    a = new().poly([(3.6, 2.2), (12.4, 2.2), (8.9, 8), (12.4, 13.8), (3.6, 13.8), (7.1, 8)])
    caps = new().line([(2.8, 1.7), (13.2, 1.7)], 1.7).line([(2.8, 14.3), (13.2, 14.3)], 1.7)
    sand = new().poly([(5.7, 4.6), (10.3, 4.6), (8, 8.2)]).poly([(5, 13), (11, 13), (8, 10)])
    return stack(edge(np.maximum(a.mask, caps.mask)), metal(a.mask, '3C5474', '6E94BC', 'A8CAE8', r=1.4), flat(sand.mask, 'F6FAFF'), metal(caps.mask, r=.9))


@sign3
def cut_power(new):
    """A crown."""
    a = new().poly([(1.6, 4), (5, 7.6), (8, 2.2), (11, 7.6), (14.4, 4), (13, 13), (3, 13)])
    tips = new().dot(1.8, 3.6, 1.15).dot(8, 2, 1.25).dot(14.2, 3.6, 1.15)
    gem = new().dot(8, 10.4, 1.3).dot(4.9, 10.6, .8).dot(11.1, 10.6, .8)
    return stack(edge(np.maximum(a.mask, tips.mask)), metal(a.mask, r=1.2), metal(tips.mask, SILVER, BRIGHT), flat(gem.mask, '3E5E88'))


@sign3
def cut_fortune(new):
    """A leaf of four hearts."""
    a = new()
    for x, y in ((5.2, 5.2), (10.8, 5.2), (5.2, 10.6), (10.8, 10.6)):
        a.oval(x, y, 2.9)
    stem = new().curve([(8, 8), (9.2, 12), (12.6, 15)], 1.2)
    veins = new().line([(5, 5), (11, 11)], .55).line([(11, 5), (5, 11)], .55)
    return stack(edge(np.maximum(a.mask, stem.mask)), metal(stem.mask, *BLUE), metal(a.mask, *BLUE, r=1.6), flat(veins.mask, '2C4464', .9))


@sign3
def cut_bonds(new):
    """Two links of a chain."""
    a = new().oval(5.4, 5.6, 3.9, 3.3, 1.8)
    b = new().oval(10.6, 10.4, 3.9, 3.3, 1.8)
    over = new().poly([(7, 5.4), (12, 5.4), (12, 8.4), (7, 8.4)])
    return stack(edge(a.mask), metal(a.mask, r=.9), edge(b.mask), metal(b.mask, *BLUE, r=.9), edge(np.minimum(a.mask, over.mask) * .9, NIGHT, .6), metal(np.minimum(a.mask, over.mask), r=.9))


@sign3
def cut_life(new):
    """A heart."""
    a = new().blob([(8, 4.6), (10, 2.4), (13, 2.6), (14.8, 5.4), (13.4, 9), (8, 14.4), (2.6, 9), (1.2, 5.4), (3, 2.6), (6, 2.4)])
    shine = new().arc(5, 5.6, 1.9, 1.9, 180, 270, .8)
    return stack(edge(a.mask), metal(a.mask, r=1.8), flat(shine.mask, 'FFFFFF'))


@sign3
def end_death(new):
    """A skull."""
    a = new().oval(8, 6.6, 6, 5.4).poly([(4.6, 10), (11.4, 10), (11, 14.4), (5, 14.4)])
    holes = new().oval(5.5, 7.4, 1.55, 1.7).oval(10.5, 7.4, 1.55, 1.7).poly([(8, 9), (9, 10.8), (7, 10.8)])
    teeth = new().line([(6.7, 12.6), (6.7, 14.6)], .5).line([(8, 12.6), (8, 14.6)], .5).line([(9.3, 12.6), (9.3, 14.6)], .5)
    return stack(edge(a.mask), metal(a.mask, *CLOTH, r=1.4), flat(holes.mask, NIGHT), flat(teeth.mask, NIGHT, .85))


@sign3
def end_sleep(new):
    """A closed eye under the moon."""
    moon = Ink(new().w, big=8).oval(8, 6.4, 5.4).cut(Ink(new().w, big=8).oval(10.6, 5, 4.7))
    lid = new().curve([(4.4, 11.2), (8, 13.6), (13.4, 10.6)], 1.3).line([(6, 13), (5, 15)], .9).line([(9, 13.6), (9.2, 15.6)], .9).line([(12, 12.4), (13.4, 14.4)], .9)
    return stack(edge(np.maximum(moon.mask, lid.mask)), metal(moon.mask, r=1.2), metal(lid.mask, *BLUE))


@sign3
def end_exile(new):
    """A door, and nobody behind it."""
    frame = new().poly([(2.6, 1.4), (13.4, 1.4), (13.4, 14.8), (2.6, 14.8)])
    inside = new().poly([(4.4, 3.2), (11.6, 3.2), (11.6, 14.8), (4.4, 14.8)])
    leaf = new().poly([(4.4, 3.2), (8.2, 4.8), (8.2, 15.6), (4.4, 14.8)])
    star = new().dot(10.2, 6.4, .65).dot(9.8, 10, .5)
    return stack(edge(np.maximum(frame.mask, leaf.mask)), metal(frame.mask, r=1), flat(inside.mask, '0A0E1A'), flat(star.mask, 'E6F0FF'), metal(leaf.mask, *BLUE, r=1), flat(new().dot(7.3, 10.2, .6).mask, 'FFFFFF'))


@sign3
def end_service(new):
    """Someone on one knee, a thread from above in their hand."""
    a = new().dot(8.8, 3.6, 2.0).poly([(6.6, 5.8), (10.6, 5.8), (10.4, 10.6), (6.4, 10.8)]).line([(9.4, 10.2), (12.8, 10.4), (12.8, 14.4)], 1.9).line([(7.4, 10.4), (6.4, 13.8), (2.8, 14.2)], 1.9)
    t = new().line([(3, .8), (3.4, 6.6)], .9)
    arm = new().line([(7, 6.6), (3.6, 7.2)], 1.4)
    return stack(edge(np.maximum(np.maximum(a.mask, arm.mask), t.mask)), flat(t.mask, 'FFFFFF'), metal(a.mask, *BLUE, r=1.2), metal(arm.mask, *BLUE))


@sign3
def end_forgiven(new):
    """An open hand with light over it."""
    hand = new().poly([(2, 10.4), (5.4, 9.6), (10.4, 10.2), (14.2, 8.6), (14.6, 10.4), (11, 13.4), (6.4, 14.6), (2, 14)])
    star = new().poly([(8 + (4.6 if i % 2 == 0 else 1.35) * SIN(TAU * i / 8), 5 - (4.6 if i % 2 == 0 else 1.35) * COS(TAU * i / 8)) for i in range(8)])
    return stack(edge(np.maximum(hand.mask, star.mask)), metal(hand.mask, *CLOTH, r=1.2), metal(star.mask, *GOLDEN, r=1.2), flat(new().dot(8, 5, .9).mask, 'FFFFFF'))


def halves(name, which):
    """One half of a sign, on this or that side of the cut."""
    n = 24
    img = SIGNS3[name](lambda: Ink(n))
    u, v = grid(n)
    side = (u - .5) * .88 + (v - .5) * 1.0
    a = np.asarray(img, float).copy()
    a[..., 3] *= (side < 0) if which == 0 else (side >= 0)
    near = np.abs(side) < .035                                      # the cut faces shine red
    a[near & (a[..., 3] > 0), :3] = (176, 58, 74)
    return picture(a[..., :3], a[..., 3] / 255)


for _name in SIGNS3:
    PLATES['sign_' + _name] = (lambda n: lambda: SIGNS3[n](lambda: Ink(24)))(_name)
    if _name.startswith('cut_'):
        for _i in (0, 1):
            PLATES[f'half_{_name}_{_i}'] = (lambda n, i: lambda: halves(n, i))(_name, _i)
