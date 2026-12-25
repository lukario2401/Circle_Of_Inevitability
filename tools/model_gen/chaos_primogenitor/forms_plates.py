"""What the Mythical Forms (forms.py) are painted with, beside the materials and brushes of textures.py: bark that hangs like cloth, chestnut
feathers and leaves, eggs with a crack of light, pale stone, the bark of a very old oak, a night full of stars.
"""
import math

import numpy as np

import textures
from kit import CELL, material, moving, plate
from textures import (CHESTNUT, EGGSHELL, GREEN, SPRING, TAU, U, V, WOOD, Ink, _cracks, _leaf, blur, bumps, grid, mix, noise, one, picture, ramp, smooth,
                      soft_noise, solid)

PALE = ('7E552C', 'BE8F56', 'EBC78E', 'FFE8BC', 'FFF9E2')               # peeled wood, old eggshell
NIGHT = ('04070A', '0A1418', '12262A', '1E4038', '3E6A48')              # the sky inside: ink with a green edge
MARBLE = ('55534C', '86837A', 'B3AFA3', 'D8D4C6', 'F5F1E4')
OAK = ('17100A', '33241A', '574232', '826A50', 'B59C7A')
MOSS = ('1C3016', '35551F', '5C7E30', '8FAE48', 'C6D880')


def full(shape):
    return np.ones(shape)


def mossy(c, w, h, seed, much, colors=MOSS, big=11, wrap=True, where=None):
    """Moss over a picture: 'much' 0..1 of it, more where 'where' is."""
    n = soft_noise(w, h, big, seed, wrap) * .65 + soft_noise(w, h, big / 3, seed + 1, wrap) * .35
    m = np.clip((n - 1 + much + (0 if where is None else where)) * 7, 0, 1)
    fine = soft_noise(w, h, 2.2, seed + 2, wrap) * .6 + soft_noise(w, h, 5, seed + 3, wrap) * .4 + bumps(n, 3) * .5
    return mix(c, ramp(np.clip(fine, 0, 1), *colors), m * .94)


# ------------------------------------------------------------------ materials

@material
def night_dark(seed):
    return solid(noise(9, seed) * .8, *NIGHT[:3])


@material
def marble(seed):
    return solid(noise(7, seed) * .45 + soft_noise(CELL, CELL, 1.4, seed + 2) * .2 + .28, *MARBLE)


@material
def marble_dark(seed):
    return solid(noise(4, seed) * .7 + soft_noise(CELL, CELL, 1.4, seed + 1) * .25, '2E2D29', '55534C', '7E7B71')


@material
def oak_bark_dark(seed):
    return solid(noise(4, seed) * .7 + soft_noise(CELL, CELL, 1.6, seed + 1) * .3, *OAK[:4])


@material
def moss_deep(seed):
    return solid(noise(3, seed) * .6 + soft_noise(CELL, CELL, 1.3, seed + 1) * .4, *MOSS)


@material
def leaf_dark(seed):
    return solid(noise(3, seed) * .7 + soft_noise(CELL, CELL, 1.4, seed + 1) * .3, '0E2010', '1C3A18', '2F5A22', '4E7E30')


@material
def pale_wood(seed):
    z = soft_noise(CELL, CELL * 3, 4, seed)[::3]
    return solid(z * .6 + noise(8, seed + 1) * .3 + .1, *PALE)


# ------------------------------------------------------------------ the Mothers: bark that hangs like cloth

def _robe(w, h, seed, folds, colors, wild=1.0, strands=26):
    """Folds running down, that come apart into roots below. returns colour, alpha, the folds."""
    u, v = grid(w, h)
    bend = (soft_noise(w, h, 64, seed, True) - .5) * 1.1 * wild
    a = (u + bend / folds) * folds
    fold = .5 + .5 * np.cos(a * TAU)
    small = .5 + .5 * np.cos((a * 2.7 + (soft_noise(w, h, 40, seed + 7, True) - .5) * 1.5) * TAU)
    fine = soft_noise(w * 2, h * 14, 5, seed + 2, True).reshape(h, 14, w, 2).mean((1, 3))                # long fibres
    fine = np.clip((fine - .5) * 3.2 + .5, 0, 1)
    z = fold * .62 + small * .2 + fine * .18
    light = .1 + z * .5 + bumps(blur(z, 1.5), 3.4) + .06 * (1 - v)
    root = np.abs(np.sin((u * strands / 2 + (soft_noise(w, h, 30, seed + 3, True) - .5) * 1.4) * TAU))   # below it is woven of roots
    low = smooth(.5, .9, v)
    light = light * (1 - low * .6) + low * (.1 + root ** .8 * .46 + (fine - .5) * .16)
    c = ramp(np.clip(light, 0, 1), *colors)
    gap = root - (.16 + .6 * smooth(.72, 1.0, v)) + (soft_noise(w, h, 9, seed + 4, True) - .5) * .35
    alpha = np.where(v > .7, (gap > 0).astype(float), 1.0)
    return c, alpha, fold


@plate
def bark_robe():
    """Once round her gown, waist above, hem below: chestnut bark in long folds, that comes apart into roots; moss in its folds."""
    w, h = 224, 224
    u, v = grid(w, h)
    c, a, fold = _robe(w, h, 301, 11, ('1E100A', '472816', '74432A', CHESTNUT, 'CF9264', 'EFC79C'))
    c = mossy(c, w, h, 305, .23, where=smooth(.35, .95, v) * .16 - fold * .1)
    return picture(c, a)


@plate
def bark_robe_in():
    """The inside of it: nearly black, roots before it."""
    w, h = 96, 96
    u, v = grid(w, h)
    c, a, _ = _robe(w, h, 301, 11, ('080503', '140C07', '28180E', '4A2E1A'))
    return picture(c, a)


@plate
def wicker():
    """Living branches woven over and under."""
    w, h = 128, 96
    u, v = grid(w, h)
    rows, cols = 12, 16
    y = v * rows + (soft_noise(w, h, 18, 321, True) - .5) * .7
    x = u * cols + (soft_noise(w, h, 18, 322, True) - .5) * .5
    r, q = np.floor(y), np.floor(x)
    over = np.cos((x + r) * math.pi)                                    # which one lies above here
    band = np.sin(np.mod(y, 1) * math.pi)
    stake = np.exp(-(((np.mod(x, 1) - .5) / .16) ** 2))
    tone = np.random.RandomState(323).rand(40)[(r.astype(int) % 40)]
    light = .12 + band * .42 + over * .13 * band + (tone - .5) * .22 + (soft_noise(w * 3, h, 4, 324, True)[:, ::3] - .5) * .25
    light = np.where((stake > .5) & (over < -.1), .3 + stake * .4, light)
    c = ramp(np.clip(light, 0, 1), '120904', '3A2012', '74452A', 'A97248', 'D6A878')
    return picture(c, full((h, w)))


@plate
def leaf_chestnut():
    """The Pathway's leaf: long, its edge like a saw."""
    return _leaf(40, 80, 331, ('1A3214', '35581E', '64882E', '9DB848', 'D4E07A'), wide=lambda t: np.sin(np.clip(t, 0, 1) ** .72 * math.pi) ** .8, teeth=15, deep=.24, veins=11, slope=.55, rib='E2EBA0', rim='8A6A30')


@plate
def leaf_autumn():
    """The same when it has turned: chestnut and gold."""
    return _leaf(40, 80, 332, ('3A1C0E', '7A4422', 'B07838', 'DDB054', 'F6E39A'), wide=lambda t: np.sin(np.clip(t, 0, 1) ** .72 * math.pi) ** .8, teeth=15, deep=.24, veins=11, slope=.55, rib='F8E6B0', rim='6A2A16', spots='4A2412')


@plate
def leaf_veil():
    """Of the veil before her face: young, thin, light comes through."""
    return _leaf(36, 72, 333, ('6A8E2A', '9CBC42', 'C6DC66', SPRING, 'FBFFD8'), wide=lambda t: np.sin(np.clip(t, 0, 1) ** .66 * math.pi) ** .85, teeth=11, deep=.14, veins=9, slope=.55, rib='FBFFDC', rim='7E9A34')


def _feather(w, h, seed, colors, tip=.8, bars=4.5, split=3, pale=None):
    """One feather, its tip above: a shaft, vanes, darker bars, a slit or two at its edge."""
    u, v = grid(w, h)
    x, t = (u - .5) * 2, 1 - v
    half = np.minimum(smooth(-.02, .16, t) * .92, np.sqrt(np.clip(1 - ((t - .72) / .28) ** 2, 0, 1)) * .95 * (t > .72) + 1.0 * (t <= .72))
    half = np.where(t < .1, .1, half)
    vane = np.mod((t * 1.0 - np.abs(x) * .22) * 26, 1)
    bar = .5 + .5 * np.sin((t - np.abs(x) * .16) * bars * TAU + seed)
    n = soft_noise(w, h, 7, seed)
    light = .42 + (n - .5) * .25 + np.where(x < 0, .1, -.05) + (vane - .5) * .14 - smooth(.7, 1, np.abs(x) / np.maximum(half, .05)) * .2 + t * .1
    c = ramp(np.clip(light, 0, 1), *colors)
    c = mix(c, ramp(np.clip(light * .8, 0, 1), '1C0E08', '3E2012', '6A3C22'), smooth(.45, .9, bar) * .62 * smooth(.1, .3, t))
    if pale:
        c = mix(c, one(pale, x.shape), smooth(tip, 1.0, t + (n - .5) * .2) * .75)
    c = mix(c, one('F4DDB4', x.shape), np.exp(-(x / (.045 + .05 * (1 - t))) ** 2) * .95)
    a = (np.abs(x) < half)
    rnd = np.random.RandomState(seed)
    for _ in range(split):                                             # where the vane has come apart
        s, at = (-1 if rnd.rand() < .5 else 1), .25 + rnd.rand() * .6
        a &= ~((s * x > .42) & (np.abs(t - at - (np.abs(x) - .4) * .22) < .012 + .02 * (np.abs(x) - .4)))
    return picture(c, a.astype(float))


CHEST = ('3A1D10', '6E3E22', CHESTNUT, 'CB8C5C', 'EDC398')


@plate
def feather_long():
    """A quill of her wings: chestnut, barred, its tip nearly black."""
    return _feather(28, 128, 341, CHEST, bars=5.5, split=5, pale='2A150C')


@plate
def feather_mid():
    return _feather(28, 80, 342, CHEST, bars=3.2, split=3, pale='E8CFA0')


@plate
def feather_small():
    """The scales of the wing's shoulder: warm, with an eggshell rim."""
    return _feather(28, 48, 343, ('5A3018', '8E5630', 'BE8250', 'E2B07C', 'F8DDB4'), bars=1.4, split=1, pale=EGGSHELL)


@plate
def egg():
    """Once round an egg, its blunt end below: eggshell, speckled, a crack with light behind it."""
    w, h = 64, 48
    u, v = grid(w, h)
    c = ramp(np.clip(.62 + (soft_noise(w, h, 8, 351, True) - .5) * .35 + .16 * np.cos((u - .3) * TAU) - v * .12, 0, 1), 'A8804A', 'DDBE84', 'F6E6C0', 'FFFBEE')
    speck = np.clip((soft_noise(w, h, 2.0, 352, True) - .74) * 7, 0, .75)
    c = mix(c, one('8A5A34', (h, w)), speck)
    ink = Ink(w, h, units=(32, 24), big=6)
    ink.line([(3, 9), (6, 12), (8.4, 9.4), (11.4, 13.6), (14, 10.6), (16.6, 13), (19, 10.4)], lambda t: 1.1 * (1 - abs(t - .5) * 1.2)).line([(11.4, 13.6), (12.2, 17.4), (10.6, 19)], .5).line([(8.4, 9.4), (8, 5)], .45)
    m = ink.mask
    c = mix(c, one('5A4022', (h, w)), np.clip(blur(m, 1.0) * 1.2, 0, 1) * .55)
    return picture(mix(c, one('FBFFD0', (h, w)), np.clip(m * 1.3, 0, 1)), full((h, w)))


def _face(w, h, light, ink, c_of):
    """Shades a calm face with its eyes shut on a sheet of 8 x 10 units."""
    u, v = grid(w, h)
    x, y = (u - .5) * 8, v * 10
    light = light - (x / 4.2) ** 2 * .3 - x * .035
    light = light - np.exp(-(((np.abs(x) - 1.5) / 1.05) ** 2 + ((y - 4.1) / .7) ** 2)) * .28               # sockets
    light = light + np.exp(-(((np.abs(x) - 1.5) / .95) ** 2 + ((y - 4.5) / .5) ** 2)) * .26                # round lids
    light = light + np.exp(-((x + .1) / .22) ** 2) * smooth(3.0, 3.8, y) * smooth(6.4, 6.0, y) * .14 - np.exp(-((x - .55) / .3) ** 2) * smooth(3.4, 4.2, y) * smooth(6.4, 5.8, y) * .22
    light = light - np.exp(-((x / .85) ** 2 + ((y - 6.3) / .2) ** 2)) * .24 - np.exp(-((x / .3) ** 2 + ((y - 6.8) / .25) ** 2)) * .08
    light = light + np.exp(-((x / .6) ** 2 + ((y - 7.62) / .26) ** 2)) * .16 - np.exp(-((x / .9) ** 2 + ((y - 8.15) / .22) ** 2)) * .14
    light = light + np.exp(-((x / .9) ** 2 + ((y - 9.0) / .5) ** 2)) * .1 + np.exp(-(((np.abs(x) - 2.4) / .7) ** 2 + ((y - 6.2) / .8) ** 2)) * .07
    for s in (-1, 1):
        ink.curve([(4 + s * .72, 4.78), (4 + s * 1.5, 5.12), (4 + s * 2.5, 4.62)], lambda t: .3 - .1 * t)
        ink.curve([(4 + s * .8, 5.42), (4 + s * 1.5, 5.62), (4 + s * 2.3, 5.3)], .1)
        ink.curve([(4 + s * .6, 3.2), (4 + s * 1.5, 2.72), (4 + s * 2.65, 3.2)], lambda t: .16 - .08 * t)
    ink.curve([(3.12, 7.3), (3.6, 7.16), (4, 7.28), (4.4, 7.16), (4.88, 7.3)], .17)
    return c_of(np.clip(light, 0, 1)), ink.mask


@plate
def mask_wood():
    """Her face: peeled wood, its eyes shut, year rings round one cheek, a crack down from the brow."""
    w, h = 96, 120
    u, v = grid(w, h)
    rings = .5 + .5 * np.sin(np.hypot((u - .22) * 1.0, (v - .66) * 1.3) * 62 + (soft_noise(w, h, 20, 361) - .5) * 5)
    ink = Ink(w, h, units=(8, 10), big=6)
    c, m = _face(w, h, .82 + (rings - .5) * .1 + (soft_noise(w, h * 3, 5, 362)[::3] - .5) * .14, ink, lambda t: ramp(t, *PALE))
    c = mix(c, one('3A2413', (h, w)), np.clip(m * 1.1, 0, 1) * .85)
    crack = Ink(w, h, units=(8, 10), big=6).line([(5.3, 0), (5.0, 1.0), (5.7, 2.0), (5.2, 3.1), (5.9, 4.4)], lambda t: .3 * (1.1 - t)).line([(5.7, 2.0), (6.6, 2.5)], .13).mask
    return picture(mix(c, one('1C0F07', (h, w)), np.clip(crack * 1.2, 0, 1)), full((h, w)))


@plate
def glow_leaf():
    """A leaf that is only light yet: the outline and the ribs of what will be. White: the code tints it."""
    w, h = 40, 80
    u, v = grid(w, h)
    x, t = (u - .5) * 2, 1 - v
    half = np.sin(np.clip((t - .08) / .92, 0, 1) ** .72 * math.pi) ** .8 * .95
    rim = np.exp(-((np.abs(x) - half) / .09) ** 2) * (half > .04)
    rib = np.exp(-(x / .06) ** 2) * (t < .97) + np.exp(-((np.mod((t - np.abs(x) * .55) * 8, 1) - .5) / .13) ** 2) * (np.abs(x) < half) * .55
    return picture(np.full((h, w, 3), 255.), np.clip(rim + rib + (np.abs(x) < half) * .16, 0, 1))


# ------------------------------------------------------------------ a night full of stars

def _night(w, h, seed, count, wrap=True, lines=True, clouds=1.0, twinkle=None, line=.42, crisp=False):
    """Ink with a green edge, clouds of light, stars of three sizes, the thin lines of signs nobody has named. crisp: every star fills one pixel at least."""
    u, v = grid(w, h)
    n = soft_noise(w, h, w / 5, seed, wrap) * .55 + soft_noise(w, h, w / 11, seed + 1, wrap) * .3 + soft_noise(w, h, w / 26, seed + 2, wrap) * .15
    band = np.exp(-((v - .5 - .16 * np.sin(u * TAU + 1) + (n - .5) * .5) / .2) ** 2)
    c = ramp(np.clip((n - .3) * .8 * clouds + band * .42 * clouds, 0, 1), *NIGHT)
    c = mix(c, one('8A6A3E', (h, w)), np.clip((n - .62) * 3, 0, 1) * band * .5 * clouds)          # chestnut dust in the brightest of it
    c = mix(c, one('A8C890', (h, w)), np.clip((n * band - .36) * 1.6, 0, .34) * clouds)
    rnd = np.random.RandomState(seed + 5)
    light, pts = np.zeros((h, w)), rnd.rand(count, 3)
    y, x = np.mgrid[0:h, 0:w] + .5
    for i, (a, b, s) in enumerate(pts):
        big = s ** 6
        if crisp:
            a, b, s = (int(a * w) + .5) / w, ((int((.04 + .92 * b) * h) + .5) / h - .04) / .92, .5 + .5 * s
        k = 1.0 if twinkle is None else .55 + .45 * math.sin(TAU * (twinkle + rnd.rand()))
        dx = np.abs(x - a * w)
        dx = np.minimum(dx, w - dx) if wrap else dx
        dy = np.abs(y - (.04 + .92 * b) * h)
        r = .55 + 1.0 * big
        light = np.maximum(light, np.exp(-(np.hypot(dx, dy) / r) ** 2) * (.45 + .55 * s) * k)
        if big > .35:                                                  # the great ones have rays
            light = np.maximum(light, (np.exp(-dx / (1.2 + 2.6 * big)) * np.exp(-(dy / .6) ** 2) + np.exp(-dy / (1.6 + 4 * big)) * np.exp(-(dx / .6) ** 2)) * .9 * k)
    if lines:
        ink, big_ = Ink(w, h, units=(w, h), big=2), pts[np.argsort(-pts[:, 2])][:max(6, count // 12)]
        for i, p in enumerate(big_):
            near = sorted(big_[i + 1:], key=lambda q: math.hypot((p[0] - q[0]) * w, (p[1] - q[1]) * h))[:1]
            for q in near:
                if math.hypot((p[0] - q[0]) * w, (p[1] - q[1]) * h) < w * .28:
                    ink.line([(p[0] * w, (.04 + .92 * p[1]) * h), (q[0] * w, (.04 + .92 * q[1]) * h)], .7)
        c = mix(c, one('BFD890', (h, w)), ink.mask * line)
    return mix(c, one('FFFFF0', (h, w)), np.clip(light * 1.15, 0, 1))


def _strip(parts):
    return np.concatenate(parts, axis=0)


@moving(9, 4)
def stars_in():
    """The sky inside her: it twinkles."""
    parts = [_night(160, 128, 401, 110, twinkle=k / 4) for k in range(4)]
    c = _strip(parts)
    return picture(c, full(c.shape[:2]))


@plate
def star_disc():
    """A small far galaxy, white and pale green, its edge nothing: it turns in the hollow."""
    n = 128
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r, a = np.hypot(x, y), np.arctan2(y, x)
    arm = .5 + .5 * np.cos(2 * a - 5.4 * np.log(r + .06) * 1.15)
    k = arm ** 2 * np.exp(-(r / .52) ** 2) * .9 + np.exp(-(r / .13) ** 2)
    k = k * (.65 + .7 * soft_noise(n, n, 7, 411)) * smooth(1, .78, r)
    rnd, s = np.random.RandomState(412), np.zeros((n, n))
    for _ in range(90):
        q, b = rnd.rand() ** .7 * .9, rnd.rand() * TAU
        s = np.maximum(s, np.exp(-(np.hypot(x - q * math.cos(b), y - q * math.sin(b)) / .013) ** 2) * (.4 + .6 * rnd.rand()))
    return picture(ramp(np.clip(k + s, 0, 1), '4A7A50', 'A8CC78', SPRING, 'FFFFF4', 'FFFFFF'), np.clip(k * 1.1 + s, 0, 1))


# ------------------------------------------------------------------ the Supreme: pale stone, very old

def _marble(w, h, light, seed, cracks=6, units=(64, 64), green=.2, rain=.5, wrap=True, colors=MARBLE, wide=.24):
    """Stone that has stood in the rain for longer than there were people: grey streaks, cracks with a bright lip, moss where it stays wet."""
    streak = soft_noise(w, h // 6 + 1, 4, seed + 5, wrap).repeat(6, 0)[:h] * .5 + np.repeat(soft_noise(w, 8, 5, seed + 6, wrap)[:1], h, 0) * .5      # what the rain ran down
    lit = light + (soft_noise(w, h, 11, seed, wrap) - .5) * .2 + (soft_noise(w, h, 1.8, seed + 1, wrap) - .5) * .12 - np.clip(streak - .55, 0, 1) * rain
    c = ramp(np.clip(lit, 0, 1), *colors)
    c = mix(c, one('C99A5E', (h, w)), np.clip((soft_noise(w, h, 15, seed + 7, wrap) - .6) * 1.2, 0, .24))           # lichen the colour of rust
    m = _cracks(w, h, seed + 8, cracks, units, wide, units[1] * .3) if cracks else np.zeros((h, w))
    c = mix(c, one('FFFDF2', (h, w)), np.clip(np.roll(m, (1, 1), (0, 1)) - m, 0, 1) * .6)
    c = mix(c, one('1B1A16', (h, w)), np.clip(m * 1.25, 0, 1))
    return mossy(c, w, h, seed + 9, green, where=(.5 - light) * .5, wrap=wrap) if green else c


@plate
def peplos():
    """Once round her skirt: deep straight folds as in a fluted column, softer toward the hem; cracks, moss that climbs from below."""
    w, h = 256, 224
    u, v = grid(w, h)
    p = (u * 13 + .1 * np.sin(v * 4 + u * 12)) * TAU
    fold = .5 + .5 * np.cos(p)
    small = .5 + .5 * np.cos(p * 2 + v * 3 + soft_noise(w, h, 40, 601, True) * 5)
    light = .22 + fold ** .7 * .6 + small * .08 + .12 * np.sin(p) - .08 * v
    c = _marble(w, h, light, 602, 11, (96, 84), .16)
    return picture(mossy(c, w, h, 612, .02, where=smooth(.4, 1.0, v) * .56 - fold * .1), full((h, w)))


@plate
def peplos_top():
    """The cloth over her breast and back: folds that hang from both shoulders and meet; cracks run to the hollow in front and behind."""
    w, h = 256, 112
    u, v = grid(w, h)
    x = np.abs(np.mod(u * 2 + .5, 1) - .5) * 2                          # 0 in the middle of her front and her back, 1 at her sides
    p = (x * 5.5 + (1 - v) * (1 - x) * 3.4) * TAU * .8
    fold = .5 + .5 * np.cos(p)
    light = .34 + fold ** .8 * .42 + .1 * np.sin(p)
    c = _marble(w, h, light, 621, 5, (96, 42), .14)
    ink, rnd = Ink(w, h, units=(96, 42), big=3), np.random.RandomState(622)
    for side in (0, 48, 96):
        for i in range(13):
            a = i * TAU / 13 + rnd.rand() * .3
            q, r, pts = a, 9.0, []
            for k in range(6):
                pts.append((side + math.sin(q) * r * .92, 23 - math.cos(q) * r * 1.25))
                q, r = q + (rnd.rand() - .5) * .34, r + 1.6 + 1.6 * rnd.rand()
            ink.line(pts, lambda t: .75 * (1.05 - t))
    m = ink.mask
    c = mix(c, one('FFFDF2', (h, w)), np.clip(np.roll(m, (1, 1), (0, 1)) - m, 0, 1) * .7)
    return picture(mix(c, one('17201C', (h, w)), np.clip(m * 1.3, 0, 1)), full((h, w)))


@plate
def marble_arm():
    """Once round an arm, its shoulder above."""
    w, h = 64, 128
    u, v = grid(w, h)
    light = .62 + .14 * np.cos((u - .3) * TAU) + .05 * np.cos((u * 2 + v) * TAU)
    return picture(_marble(w, h, light, 631, 5, (24, 48), .2, wide=.3), full((h, w)))


@plate
def marble_face():
    w, h = 112, 140
    ink = Ink(w, h, units=(8, 10), big=6)
    c, m = _face(w, h, .8, ink, lambda t: _marble(w, h, t, 641, 0, (8, 10), .0, .35, False))
    u, v = grid(w, h)
    c = mix(c, one('34322C', (h, w)), np.clip(m * 1.1, 0, 1) * .8)
    tear = Ink(w, h, units=(8, 10), big=6).line([(5.5, 5.2), (5.62, 6.4), (5.5, 7.6), (5.7, 9.2)], lambda t: .5 * (1.1 - t * .6)).mask     # what ran from one eye is green
    c = mix(c, ramp(soft_noise(w, h, 3, 645), *MOSS[:4]), np.clip(blur(tear, 1.2) * 1.4, 0, .85))
    crack = Ink(w, h, units=(8, 10), big=6).line([(1.6, 0), (2.2, 1.4), (1.7, 2.6), (2.5, 3.7), (2.3, 5.0), (3.0, 6.4), (2.6, 8.0), (3.2, 10)], lambda t: .15 * (1.2 - t * .7)).line([(2.5, 3.7), (3.6, 3.1), (4.3, 2.2)], .08).line([(3.0, 6.4), (1.6, 7.0), (.6, 6.6)], .08).mask
    c = mix(c, one('FFFDF2', (h, w)), np.clip(np.roll(crack, 1, 1) - crack, 0, 1) * .7)
    return picture(mix(c, one('10160F', (h, w)), np.clip(crack * 1.3, 0, 1)), full((h, w)))


@plate
def marble_veil():
    """The cloth over her hair, from its hem over the crown: narrow waves."""
    w, h = 128, 112
    u, v = grid(w, h)
    p = (u * 9 + .3 * np.sin(v * 7) + .4 * v) * TAU
    light = .46 + .24 * np.cos(p) * smooth(.02, .3, v) + .08 * np.sin(p * 2)
    b = np.minimum(np.minimum(u, 1 - u) * 6, (1 - v) * 3)
    light = light + .24 * np.exp(-((b - .16) / .06) ** 2) - .2 * np.exp(-((b - .3) / .05) ** 2)
    return picture(_marble(w, h, light, 651, 5, (48, 42), .24, wrap=False), full((h, w)))


@plate
def marble_broken():
    """Where it broke: coarse, a little lighter inside."""
    w, h = 96, 48
    n = soft_noise(w, h, 7, 661, True) * .5 + soft_noise(w, h, 2.6, 662, True) * .5
    c = ramp(np.clip(.5 + bumps(n, 1.7) + (n - .5) * .4, 0, 1), '6A665B', '99947F', 'C4BEAE', 'F0EADA')
    return picture(c, full((h, w)))


@plate
def vault_out():
    """The vault from outside: blocks of pale stone, laid in rings, moss in the joints and thick on top."""
    w, h = 192, 96
    u, v = grid(w, h)
    row = np.floor(v * 6)
    x = u * 14 + (row % 2) * .5
    joint = np.maximum(np.exp(-((np.mod(v * 6, 1) - .5) / .5) ** 16 * 0) * (np.minimum(np.mod(v * 6, 1), 1 - np.mod(v * 6, 1)) < .06), np.minimum(np.mod(x, 1), 1 - np.mod(x, 1)) < .035).astype(float)
    tone = np.random.RandomState(671).rand(400)[((row * 17 + np.floor(x) * 3) % 400).astype(int)]
    c = _marble(w, h, .56 + (tone - .5) * .24, 672, 9, (72, 36), .3, wrap=False)
    c = mix(c, one('2C2D24', (h, w)), blur(joint, .7) * .9)
    return picture(c, full((h, w)))


@moving(9, 4)
def vault_in():
    """The vault from inside: an old painted heaven whose stars are real. u along the arch, v from the back to its rim."""
    parts = [_night(224, 112, 681, 150, wrap=False, clouds=1.15, twinkle=k / 4) for k in range(4)]
    c = _strip(parts)
    return picture(c, full(c.shape[:2]))


# ------------------------------------------------------------------ the oak

@plate
def oak_hide():
    """The bark of an oak that is older than the valley: long ridges that part and meet, black between them, moss on what looks up. Wraps."""
    w, h = 256, 256
    u, v = grid(w, h)
    bend = .55 * np.sin(v * TAU * 2 + soft_noise(w, h, 60, 801, True) * 7) + .8 * (soft_noise(w, h, 26, 802, True) - .5) * 2
    a = u * 15 + bend * .55
    ridge = np.abs(np.sin(a * math.pi))                                 # 0 in the cleft
    other = np.abs(np.sin((u * 15 - bend * .6 + v * 3) * math.pi))
    ridge = np.minimum(ridge, .25 + other * 1.1)
    cross = np.abs(np.sin((v * 21 + soft_noise(w, h, 18, 803, True) * 5 + np.floor(a) * .37) * math.pi))
    z = np.clip(ridge * 1.5, 0, 1) ** .7 * (.72 + .28 * np.clip(cross * 2.2, 0, 1))
    fine = soft_noise(w, h, 2.2, 804, True) - .5
    light = np.clip(.06 + .56 * z + bumps(z, 1.5) + fine * .16 + (soft_noise(w, h, 40, 805, True) - .5) * .22, 0, 1)
    c = ramp(light, '120D08', '2C2116', '4E3D2A', '78624A', 'A28B6C', 'C6B294')
    c = mix(c, one('8D9A78', (h, w)), np.clip((soft_noise(w, h, 13, 806, True) - .6) * 4, 0, .4) * z)            # pale lichen
    return picture(mossy(c, w, h, 807, .2, where=(z - .6) * .3), full((h, w)))


@plate
def oak_moss():
    """A cushion of moss over bark."""
    w, h = 64, 64
    n = soft_noise(w, h, 3, 811, True) * .5 + soft_noise(w, h, 1.4, 812, True) * .3 + soft_noise(w, h, 12, 813, True) * .4
    return picture(ramp(np.clip(n * 1.5 - .4 + bumps(n, 1.4), 0, 1), *MOSS), full((h, w)))


def _spray(seed, w=72, h=72, count=84, colors=OAK, warm=.0):
    """A spray of oak leaves on small twigs, seen from outside the crown; the edge is only leaves."""
    rnd = np.random.RandomState(seed)
    ink = Ink(w, h, units=(12, 12), big=5)
    twigs = Ink(w, h, units=(12, 12), big=5)
    c, m = np.zeros((h, w, 3)), np.zeros((h, w))
    for i in range(7):
        a = i / 7 * TAU + rnd.rand()
        twigs.line([(6, 6), (6 + math.cos(a) * 2.6, 6 + math.sin(a) * 2.6), (6 + math.cos(a + .3) * 5.0, 6 + math.sin(a + .3) * 5.0)], .2)
    c, m = mix(c, one('2A1E12', (h, w)), twigs.mask), np.maximum(m, twigs.mask)
    order = sorted(range(count), key=lambda i: -((i * .618) % 1))
    for n, i in enumerate(order):
        a, d = i * 2.39996 + rnd.rand() * .6, 4.9 * math.sqrt((i + .5) / count)
        x, y = 6 + math.cos(a) * d, 6 + math.sin(a) * d
        way = a + (rnd.rand() - .5) * 1.7
        long, wide = 1.35 + rnd.rand() * .5, .52 + rnd.rand() * .16
        pts = []
        for s in (1, -1):                                               # an oak leaf has round lobes
            line = []
            for k in range(9):
                t = k / 8
                r = wide * math.sin(min(1, t * 1.05 + .04) * math.pi) ** .6 * (1 + .3 * math.sin(t * math.pi * 6.5)) * (.55 + .7 * t)
                line.append((x + math.cos(way) * long * (t - .5) - math.sin(way) * r * s, y + math.sin(way) * long * (t - .5) + math.cos(way) * r * s))
            pts += line if s > 0 else line[::-1]
        one_ = Ink(w, h, units=(12, 12), big=5).poly(pts).mask
        rib = Ink(w, h, units=(12, 12), big=5).line([(x - math.cos(way) * long * .5, y - math.sin(way) * long * .5), (x + math.cos(way) * long * .45, y + math.sin(way) * long * .45)], .09).mask
        k = n / count
        base = np.array([rnd.rand() * .24 + .16 + .42 * k + .16 * (1 - y / 12)])
        shade = np.clip(base + .12 * (rib > .3) + (soft_noise(w, h, 5, seed + i) - .5) * .2, 0, 1)
        leaf_ = ramp(shade, *(colors if rnd.rand() > warm else ('4A2A10', '8A5A2C', 'B98A3E', 'DDB968')))
        dark = np.clip(np.roll(one_, 1, 0) - one_, 0, 1)
        c = mix(c, c * .35, dark * (m > .2) * .7)                       # its shadow on the one below
        c, m = mix(c, leaf_, one_), np.maximum(m, one_)
    return picture(c, (m > .42) * 1.0)


OAKLEAF = ('0D1F10', '1D3B17', '38611F', '64892E', 'A3BB4A', 'DDE68C')


@plate
def spray_a():
    return _spray(821, colors=OAKLEAF, warm=.02)


@plate
def spray_b():
    return _spray(822, colors=OAKLEAF, warm=.09, count=92)


@plate
def spray_c():
    """The leaves at the top, where the light is."""
    return _spray(823, colors=('1D3B17', '3F6A22', '71982F', 'AFC64E', 'E2EC8E', 'F7FACB'), warm=.03)


@plate
def crown_dark():
    """The inside of the crown: leaves behind leaves, almost black."""
    w, h = 96, 96
    n = soft_noise(w, h, 4.5, 831, True)
    c = ramp(np.clip(n * .9 - .1 + bumps(n, 2.2), 0, 1), '070F08', '0F2110', '1C3716', '33541E', '56772B')
    return picture(c, full((h, w)))


@plate
def acorn_glass():
    """The skin of the big fruit: amber, light from inside, a small curled shadow in it that is only a leaf. Wraps."""
    w, h = 80, 64
    u, v = grid(w, h)
    lit = .5 + .34 * np.sin(v * math.pi) + .16 * np.cos(u * TAU * 2 + 1) + (soft_noise(w, h, 6, 841, True) - .5) * .3
    c = ramp(np.clip(lit, 0, 1), '7A3A14', 'C4782E', 'F0B454', 'FBE7A0', 'FFFBE0')
    stripes = np.clip(np.cos(u * TAU * 9 + 1.2 * np.sin(v * 5)) - .7, 0, 1) * 1.8
    c = mix(c, one('8E4A1C', (h, w)), stripes * .5)
    return picture(c, full((h, w)))


@plate
def cloud_puff():
    """Cloud, close by: white, a breath of green in its shade. Wraps."""
    w, h = 64, 48
    u, v = grid(w, h)
    n = soft_noise(w, h, 9, 851, True) * .6 + soft_noise(w, h, 3, 852, True) * .4
    return picture(ramp(np.clip(1.02 - v * .7 + (n - .5) * .6, 0, 1), 'A9B8B4', 'D3DED6', 'F3F7EE', 'FFFFFF'), full((h, w)))


def sleeper(x, y):
    """How far the sleeping face stands out of the trunk at (x, y), in pixels of the model, its middle at (0, 0), about 26 wide to each side, 48 up and down."""
    x, y = np.asarray(x, float), np.asarray(y, float)
    ax = np.abs(x)
    hill = lambda cx, cy, rx, ry, p=2.0: np.exp(-(np.abs((ax - cx) / rx) ** p + np.abs((y - cy) / ry) ** p))
    z = 5.0 * np.exp(-((x / 24) ** 4 + (y / 44) ** 4))                                             # the whole of it
    z = z + 6.5 * hill(12.5, 22 - ((ax - 12) / 9) ** 2 * 3, 12, 4.2)                               # brows
    z = z - 5.5 * hill(11.5, 11, 9, 7.5, 3)                                                        # the hollows of the eyes
    z = z + 5.0 * np.sqrt(np.clip(1 - ((ax - 11.5) / 7.6) ** 2 - ((y - 10) / 5.4) ** 2, 0, 1))     # the lids
    nose = np.clip((22 - y) / 32, 0, 1)
    z = z + (2.5 + 8.5 * nose) * np.exp(-(ax / (2.4 + 2.8 * nose)) ** 2.4) * smooth(-14.5, -9.5, y) * smooth(26, 18, y)
    z = z + 3.6 * hill(16, -8, 7.5, 9)                                                             # cheeks
    z = z - 2.4 * hill(9.5, -13, 2.6, 8)
    z = z + 3.4 * np.exp(-(x / 9.5) ** 4 - ((y + 22.0 + ax * .06) / 2.5) ** 2) + 3.8 * np.exp(-(x / 8) ** 4 - ((y + 28.4) / 2.9) ** 2)      # lips
    z = z + 4.5 * np.exp(-(x / 9) ** 2 - ((y + 39) / 5.5) ** 2)                                    # chin
    return z


@plate
def oak_face():
    """The face that sleeps in the trunk: the ridges of the bark run round its eyes and its mouth. 64 wide and 100 high in the model."""
    w, h = 160, 250
    u, v = grid(w, h)
    x, y = (u - .5) * 64, (.5 - v) * 100
    z = sleeper(x, y)
    a = (x + .9 * z * np.sign(x) + 2.2 * np.sin(y * .09 + soft_noise(w, h, 40, 861) * 5)) / 3.6
    ridge = np.clip(np.abs(np.sin(a * math.pi)) * 1.6, 0, 1) ** .7
    cross = np.clip(np.abs(np.sin((y * .26 + soft_noise(w, h, 14, 863) * 5 + np.floor(a) * .37) * math.pi)) * 2.4, 0, 1)
    bark = ridge * (.74 + .26 * cross)
    calm = np.exp(-((np.abs(x) - 11.5) / 7.5) ** 4 - ((y - 10) / 5.2) ** 4) * .75 + np.exp(-(x / 8.5) ** 4 - ((y + 25) / 6) ** 4) * .5
    bark = bark + (1 - bark) * calm * .7
    gy, gx = np.gradient(z)
    light = .13 + .46 * bark + bumps(bark, 1.1) * .8 + np.clip(gy * -1.0 * .55, -.32, .3) * 1.0 + (soft_noise(w, h, 2.2, 864) - .5) * .13 + z * .014
    c = ramp(np.clip(light, 0, 1), '120D08', '2C2116', '4E3D2A', '78624A', 'A28B6C', 'C6B294')
    ax = np.abs(x)
    slit = np.exp(-((y - (6.2 + .055 * (ax - 11.5) ** 2 * .7)) / .75) ** 2) * (np.abs(ax - 11.5) < 7.8)                # shut
    lip = np.exp(-((y + 25.2 - .02 * x ** 2 * .6) / .7) ** 2) * (ax < 10)
    c = mix(c, one('0C0805', (h, w)), np.clip(slit + lip, 0, 1) * .92)
    wet = np.exp(-((ax - 12 - .4 * np.sin(y * .4)) / 1.2) ** 2) * smooth(6, 3, y) * smooth(-22, 2, y)                   # moss where it has wept
    c = mix(c, ramp(soft_noise(w, h, 3, 865), *MOSS), wet * .8)
    m = smooth(1.02, .9, (np.abs(u - .5) * 2) ** 1.0 * (1 + .16 * ((v - .5) * 2) ** 4) + (soft_noise(w, h, 7, 866) - .5) * .5 * np.abs(u - .5) * 2) * smooth(1.0, .9, np.abs(v - .5) * 2 + (soft_noise(w, h, 7, 867) - .5) * .36)
    return picture(mossy(c, w, h, 868, .1, where=(z - 6) * .02), (m > .5) * 1.0)


@plate
def halo_soft():
    """Light round a small thing in the dark: warm in the middle, nothing at the edge."""
    w = 48
    u, v = grid(w, w)
    d = np.sqrt((u - .5) ** 2 + (v - .5) ** 2) * 2
    a = np.clip(1 - d, 0, 1) ** 2.2
    return picture(ramp(np.clip(1 - d * .9, 0, 1), 'E8A83C', 'F6D77C', 'FFF6CC'), a * .8)


# ------------------------------------------------------------------ the one that sleeps

@moving(9, 4)
def shell_night():
    """The shell of stars from outside, once round it: the whole sky, and it twinkles."""
    parts = [_night(384, 192, 901, 760, twinkle=k / 4, clouds=1.5, line=.5, crisp=True) for k in range(4)]
    c = _strip(parts)
    return picture(c, full(c.shape[:2]))


@plate
def shell_inner():
    """The shell from inside: pale, warm, with the thin lines of how it grew. Wraps."""
    w, h = 192, 96
    u, v = grid(w, h)
    line = .5 + .5 * np.sin((v * 13 + u * 2 + soft_noise(w, h, 30, 911, True) * 2.2) * TAU)
    n = soft_noise(w, h, 16, 912, True) * .6 + soft_noise(w, h, 3, 913, True) * .4
    c = ramp(np.clip(.42 + line * .16 + n * .42, 0, 1), '8A5A34', 'D09A5E', 'F2D49A', 'FFF0C8', 'FFFDEE')
    rnd = np.random.RandomState(914)
    spots = np.zeros((h, w))
    y, x = np.mgrid[0:h, 0:w]
    for _ in range(70):
        dx = np.abs(x - rnd.rand() * w)
        spots = np.maximum(spots, np.exp(-(np.hypot(np.minimum(dx, w - dx), y - rnd.rand() * h) / (.7 + 1.3 * rnd.rand())) ** 2))
    return picture(mix(c, one('8C5530', (h, w)), spots * .55), full((h, w)))


@plate
def sleeper_hide():
    """What sleeps, once round it (u .5 is its back) and along it: bark in overlapping plates, moss and small leaves on its back, pale rings under it."""
    w, h = 128, 256
    u, v = grid(w, h)
    c, rnd = np.zeros((h, w, 3)), np.random.RandomState(921)
    rows, cols = 26, 11
    y, x = np.mgrid[0:h, 0:w] + .5
    z = np.zeros((h, w))
    tone = np.zeros((h, w))
    for r in range(rows + 2):                                           # each row lies over the one after it, like shingles
        for q in range(cols):
            cx, cy = ((q + .5 * (r % 2)) / cols) * w, h - (r - .5) / rows * h
            dx = np.abs(x - cx)
            dx = np.minimum(dx, w - dx) / (w / cols * .62)
            dy = (y - cy) / (h / rows)
            inside = (dy > -1.1) & (dy < .95 - dx ** 2 * .75) & (dx < 1)
            k = rnd.rand()
            body = (1 - dx ** 2 * .6) * (.45 + .38 * (dy + 1) / 2)
            tone = np.where(inside, body + (k - .5) * .22, tone)
            z = np.where(inside, .4 + .6 * body - .35 * (dy > .8 - dx ** 2 * .75), z)
    grain = np.abs(np.sin((u * 46 + 1.2 * np.sin(v * 40)) * math.pi)) ** .6
    light = np.clip(tone * .85 + bumps(z, 1.0) * .8 - .12 + .12 * grain, 0, 1)
    c = ramp(light, '0F0A07', '2A1B12', '4F3522', '7E5636', 'AE7F50', 'D9B27C')
    belly = smooth(.17, .10, np.minimum(u, 1 - u))
    ring = .5 + .5 * np.sin(v * TAU * 34)
    pale = ramp(np.clip(.3 + ring * .5 + bumps(ring, .8) + (soft_noise(w, h, 6, 922, True) - .5) * .3, 0, 1), '5A4028', 'A88054', 'DDB983', 'F6E2B4')
    c = mix(c, pale, belly)
    back = np.exp(-((u - .5) / .2) ** 2)
    c = mossy(c, w, h, 923, .1, where=back * .62 - .12)
    return picture(c, full((h, w)))


@plate
def sleeper_mask():
    """Its face: pale peeled wood, long; two great lids shut, no mouth, one spiral on the brow."""
    w, h = 112, 168
    u, v = grid(w, h)
    x, y = (u - .5) * 2, (v - .5) * 2
    ax = np.abs(x)
    grain = soft_noise(w * 3, h, 5, 931)[:, ::3]
    light = .74 - .26 * ax ** 2.4 + (grain - .5) * .12
    lid = np.sqrt(np.clip(1 - ((ax - .46) / .34) ** 2 - ((y - .06) / .15) ** 2, 0, 1))
    light = light + .16 * lid - .22 * np.exp(-((ax - .46) / .36) ** 4 - ((y + .13) / .09) ** 2)
    light = light + .14 * np.exp(-(ax / .11) ** 2) * smooth(-.35, -.1, y) - .16 * np.exp(-((ax - .19) / .07) ** 2) * smooth(-.2, .1, y) * smooth(.75, .5, y)
    for k in range(3):                                                  # lines that run down from the eyes
        light = light - .13 * np.exp(-((ax - .34 - .13 * k - .05 * np.sin(y * 5 + k)) / .02) ** 2) * smooth(.24, .34, y) * smooth(.92 - .14 * k, .6 - .14 * k, y)
    c = ramp(np.clip(light, 0, 1), *PALE)
    ink = Ink(w, h, units=(20, 30), big=6)
    for s in (-1, 1):
        ink.curve([(10 + s * 1.5, 15.2), (10 + s * 3.0, 17.6), (10 + s * 5.0, 18.2), (10 + s * 7.0, 17.2), (10 + s * 8.4, 14.8)], lambda t: .62 * math.sin(max(.1, t) * math.pi) ** .5)
        ink.curve([(10 + s * 1.0, 11.6), (10 + s * 3.4, 10.0), (10 + s * 6.4, 10.0), (10 + s * 9.0, 12.4)], lambda t: .34 * (1.1 - t))
    a = np.linspace(0, 2.4 * TAU, 60)
    ink.line([(10 + math.cos(t) * (.25 + t * .17), 5.0 + math.sin(t) * (.25 + t * .17)) for t in a], .3)
    c = mix(c, one('2C1A0E', (h, w)), np.clip(ink.mask, 0, 1) * .88)
    crack = Ink(w, h, units=(20, 30), big=6).line([(14.6, 0), (14.0, 3), (15.4, 6), (14.6, 9.4)], lambda t: .34 * (1.1 - t)).line([(6.0, 30), (6.6, 27), (5.6, 24)], lambda t: .3 * (1.1 - t)).mask
    return picture(mix(c, one('140C06', (h, w)), np.clip(crack * 1.2, 0, 1)), full((h, w)))
