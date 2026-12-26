"""What key 7 is painted with (reality.py, endless.py, sins.py, universe.py), beside textures.py, higher_skins.py and forms_plates.py: the stone of
a pillar that held up the sky, granite, sod, iron, ice and living wood for five giants, eyes that open in things, seven apples, the thin
skin of what divides, year rings, small beasts of six elements, and the next universe: galaxies in violet and cream, a sky for the daytime.
"""
import math

import numpy as np

import forms_plates
from forms_plates import MARBLE, MOSS, PALE, _marble, _night, full, mossy
from kit import CELL, MOVES, PLATES, material, moving, plate
from textures import (CHESTNUT, EGGSHELL, GREEN, SPRING, TAU, U, V, WOOD, Ink, _cracks, _veins, blur, bumps, grid, mix, noise, one, picture, ramp, smooth,
                      soft_noise, solid)

GRANITE = ('24252A', '4B4E54', '797C80', 'A9ABA9', 'D9D9CF')
IRON = ('0B0C10', '1E222A', '3A414C', '66707C', 'A4AFB8')
RIME = ('3E78A4', '7DB9DC', 'B9E2F4', 'E9F9FF', 'FFFFFF')
SOD = ('1E130B', '3E2816', '654427', '8E6539', 'BA9258')
VIOLET = ('0A0620', '241552', '55349C', '9A6CDC', 'E3C2FF')
CREAM = ('7A4A9C', 'C88AD0', 'F6C6C4', 'FFEBC8', 'FFFFFF')


def groove(m, c, dark='16140F', lip='FFFDF2', k=1.0):
    """What a chisel leaves: a dark line with a bright lower lip."""
    shape = m.shape
    c = mix(c, one(lip, shape), np.clip(np.roll(m, (1, 1), (0, 1)) - m, 0, 1) * .6 * k)
    return mix(c, one(dark, shape), np.clip(m * 1.2, 0, 1) * k)


def spiral(ink, x, y, r, turns, wide, start=0.0, way=1):
    ink.line([(x + math.cos(start + way * t * turns * TAU) * r * (.06 + .94 * t), y + math.sin(start + way * t * turns * TAU) * r * (.06 + .94 * t)) for t in np.linspace(0, 1, int(18 * turns) + 4)], wide)


def flecks(c, seed, count, color, small, big, strength=1.0):
    """Small round spots, so many on a plate that wraps sideways."""
    h, w = c.shape[:2]
    rnd, k = np.random.RandomState(seed), np.zeros((h, w))
    y, x = np.mgrid[0:h, 0:w] + .5
    for _ in range(count):
        a, b, q = int(rnd.rand() * w) + .5, int(rnd.rand() * h) + .5, rnd.rand()
        dx = np.minimum(np.abs(x - a), w - np.abs(x - a))
        k = np.maximum(k, np.exp(-(dx ** 2 + (y - b) ** 2) / (small + (big - small) * q ** 3) ** 2) * (.4 + .6 * q))
    return mix(c, one(color, (h, w)), k * strength)


# ------------------------------------------------------------------ materials

@material
def real_light(seed):
    """Hard light, without any warmth: what is real."""
    return solid(noise(9, seed) * .2 + .7, 'B8D4E8', 'EAF6FF', 'FFFFFF')


@material
def granite(seed):
    return solid(noise(3, seed) * .5 + soft_noise(CELL, CELL, 1.1, seed + 1) * .5, *GRANITE)


@material
def granite_dark(seed):
    return solid(noise(3, seed) * .5 + soft_noise(CELL, CELL, 1.1, seed + 1) * .3, *GRANITE[:3])


@material
def molten(seed):
    return solid(noise(5, seed) * .7 + .2, 'C83A0A', 'FF8A1E', 'FFD24A', 'FFFBD0')


@material
def iron_worn(seed):
    return solid(brush(seed) * .55 + (1 - V) * .25 + .08, *IRON)


def brush(seed):
    return soft_noise(CELL * 4, CELL, 5, seed)[:, ::4] * .7 + soft_noise(CELL, CELL, 1.4, seed + 1) * .3


@material
def iron_black(seed):
    return solid(brush(seed) * .5, *IRON[:4])


@material
def rime(seed):
    return solid(noise(7, seed) * .5 + (1 - V) * .4 + .1, *RIME)


@material
def rime_deep(seed):
    return solid(noise(6, seed) * .7 + .05, '174468', '2F6E98', '5FA6CC')


@material
def turf(seed):
    return solid(noise(2.4, seed) * .6 + soft_noise(CELL, CELL, 1.1, seed + 1) * .45, '1C3A14', '3C6A20', '6C9A32', 'A6C852', 'D6EC86')


@material
def flame_core(seed):
    return solid(noise(5, seed) * .5 + .45, 'FF9A2E', 'FFD86A', 'FFFFE8')


@material
def flame_mid(seed):
    return solid(noise(5, seed) * .8 + (1 - V) * .2, 'B83A0A', 'F07A1E', 'FFB84A', 'FFE89A')


@material
def flame_deep(seed):
    return solid(noise(5, seed) * .8, '6A1406', 'C23A0C', 'FF7A1E')


@material
def spark_core(seed):
    return solid(noise(5, seed) * .4 + .5, '9ACBFF', 'E2F3FF', 'FFFFFF')


@material
def spark_deep(seed):
    return solid(noise(5, seed) * .8, '141C48', '2C479A', '5E94E8')


@material
def gloam(seed):
    return solid(noise(5, seed) * .8, '07050E', '150F26', '2E2250')


@material
def gloam_edge(seed):
    return solid(noise(4, seed) * .8, '3A2A66', '6E54A8', 'B49AEA')


@material
def lumen(seed):
    return solid(noise(6, seed) * .5 + .45, 'F2C95A', 'FFF0A8', 'FFFFF4')


@material
def gust(seed):
    return solid(noise(7, seed) * .5 + .3, 'B8AA90', 'E6DCC4', 'FFFBF0')


@material
def apple_red(seed):
    return solid(noise(6, seed) * .6 + (1 - V) * .3, '4A0812', '8E1B2B', 'C83A40', 'F08A78')


@material
def apple_black(seed):
    return solid(noise(6, seed) * .7 + (1 - V) * .2, '0A0F0A', '16241A', '2C4428', '557A3C')


@material
def apple_white(seed):
    return solid(noise(5, seed) * .5 + .4, 'D8B888', 'F6E6C0', 'FFFBEC')


@material
def lilac(seed):
    return solid(noise(6, seed) * .5 + .4, 'A070E0', 'DCB4FF', 'FFFFFF')


# ------------------------------------------------------------------ the pillar

@plate
def pillar_flutes():
    """Once round the shaft: 24 flutes with sharp arrises, streaks of a rain older than the world, cracks. Wraps both ways."""
    w, h = 384, 192
    u, v = grid(w, h)
    p = np.mod(u * 24, 1)
    light = .2 + .62 * smooth(.02, .8, p) + .22 * np.exp(-((p - .93) / .05) ** 2) - .3 * np.exp(-((p - .04) / .05) ** 2)
    c = _marble(w, h, light, 7101, 15, (96, 48), .1, wide=.34)
    return picture(c, full((h, w)))


@plate
def pillar_frieze():
    """The band round its foot and its head: eggs and darts, as on every old temple; only that here each egg has a crack, and roots hold it."""
    w, h = 384, 56
    u, v = grid(w, h)
    n = 12
    x, y = (np.mod(u * n, 1) - .5) * 2, (v - .54) * 2
    ry = np.where(y < 0, .74, .62)
    r = np.sqrt((x / .5) ** 2 + (y / ry) ** 2)
    dome = np.sqrt(np.clip(1 - r ** 2, 0, 1))
    light = .34 + .5 * dome - .22 * x * (r < 1) - .2 * y * (r < 1)
    cup = np.exp(-((r - 1.22) / .1) ** 2)
    light = light + .3 * cup - .3 * np.exp(-((r - 1.06) / .06) ** 2)
    edge = np.minimum(v, 1 - v)
    light = np.where(edge < .1, .82 - .3 * (edge / .1), light)
    light = light - .36 * np.exp(-((edge - .115) / .02) ** 2)
    c = _marble(w, h, light, 7111, 6, (96, 14), .12, wide=.3)
    ink = Ink(w, h, units=(96, 14), big=4)
    for i in range(n):
        x0 = 8 * i + 4
        ink.line([(x0 - .5, 4.6), (x0 + .5, 6.2), (x0 - .4, 7.6), (x0 + .5, 9.4)], lambda t: .5 * (1.1 - t))
        for s in (-1, 1):                                              # roots in the place of the darts
            ink.curve([(x0 + 4 * s, 1.6), (x0 + 3.2 * s, 6), (x0 + 2.4 * s, 10), (x0 + .6 * s, 12.2)], .3)
    return picture(groove(ink.mask, c), full((h, w)))


@plate
def pillar_heart():
    """Where it broke off one sees what is in it: rings of stone like the rings of a tree, and in the middle a piece of the sky it held."""
    n = 192
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r, a = np.hypot(x, y), np.arctan2(y, x)
    wild = soft_noise(n, n, 14, 7121) * .5 + soft_noise(n, n, 4, 7122) * .5
    ring = .5 + .5 * np.sin((r * 11 + wild * 1.6) * TAU)
    c = ramp(np.clip(.36 + ring * .2 + bumps(wild, 1.6) + (wild - .5) * .5, 0, 1), '5A564C', '8C877A', 'BDB7A8', 'EFEADC')
    night = _night(n, n, 7123, 90, wrap=False, clouds=1.4)
    k = smooth(.56, .5, r + .08 * np.sin(a * 5) + .05 * np.sin(a * 11 + 2) + (wild - .5) * .16)
    c = mix(c, night, k)
    c = mix(c, one('E8F4C0', (n, n)), np.exp(-((k - .5) / .22) ** 2) * .7)
    m = _cracks(n, n, 7124, 9, (64, 64), .7, 26)
    return picture(groove(m * (1 - k), c), smooth(1.0, .97, r))


@plate
def crack_ground():
    """Cracks that run out from where something came down, 64 x 64, light at the bottom of them."""
    n = 192
    ink, thin, rnd = Ink(n, n, units=(64, 64), big=4), Ink(n, n, units=(64, 64), big=4), np.random.RandomState(7131)
    for i in range(15):
        a, r, pts = TAU * (i + rnd.rand() * .7) / 15, 9.0, []
        far = 22 + 9 * rnd.rand()
        while r < far:
            pts.append((32 + math.cos(a) * r, 32 + math.sin(a) * r))
            a, r = a + (rnd.rand() - .5) * .34, r + 2 + 2 * rnd.rand()
        ink.line(pts, lambda t: 1.9 * (1.02 - t))
        thin.line(pts, lambda t: .7 * (1.02 - t))
        for k in (2, 4):
            if k < len(pts):
                x, y = pts[k]
                b = a + (1 if k == 2 else -1) * .9
                ink.line([(x, y), (x + math.cos(b) * 3, y + math.sin(b) * 3), (x + math.cos(b + .4) * 6, y + math.sin(b + .4) * 6)], lambda t: .9 * (1.05 - t))
    c = mix(one('17140F', (n, n)), one('F4F9FF', (n, n)), np.clip(thin.mask, 0, 1))
    return picture(c, np.clip(ink.mask * 1.3, 0, 1))


# ------------------------------------------------------------------ five giants

@plate
def menhir():
    """Granite that stood on a hill: grey, coarse, lichen. Wraps sideways."""
    w, h = 192, 160
    lit = .55 + (soft_noise(w, h, 24, 7201, True) - .5) * .5 + (soft_noise(w, h, 1.3, 7202, True) - .5) * .3 + bumps(soft_noise(w, h, 9, 7203, True), 2.4)
    c = ramp(np.clip(lit, 0, 1), *GRANITE)
    c = mix(c, one('C9A24E', (h, w)), np.clip((soft_noise(w, h, 8, 7204, True) - .68) * 5, 0, .55))
    c = mix(c, one('B7C6A6', (h, w)), np.clip((soft_noise(w, h, 7, 7205, True) - .7) * 5, 0, .5))
    ink = Ink(w, h, units=(48, 40), big=5)
    ink.line([(2, 20), (14, 21), (28, 20), (46, 21)], .5)
    c = groove(ink.mask, c, '1C1D22', 'F2F2EA', .8)
    c = groove(_cracks(w, h, 7206, 5, (48, 40), .5, 14), c, '0E0E10')
    return picture(mossy(c, w, h, 7207, .13), full((h, w)))


@plate
def spiral_cut():
    """What people nobody remembers cut into it: a triple spiral. 24 x 24, clear round it."""
    n = 96
    ink = Ink(n, n, units=(24, 24), big=6)
    for i in range(3):
        a = TAU * i / 3 - .5
        spiral(ink, 12 + 5.4 * math.cos(a), 12 + 5.4 * math.sin(a), 4.9, 2.6, .72, a + 2.2)
    m = ink.mask
    lip = np.clip(np.roll(m, (2, 2), (0, 1)) - m, 0, 1)
    return picture(mix(one('17181C', (n, n)), one('F2F2EA', (n, n)), lip), np.clip(m * 1.1 + lip * .6, 0, 1))


@plate
def menhir_face():
    """The stone that is its head: two deep holes with light in them, a spiral over the brow, a long line down for a nose. 20 x 26."""
    w, h = 100, 130
    u, v = grid(w, h)
    lit = .6 + (soft_noise(w, h, 20, 7211) - .5) * .4 + (soft_noise(w, h, 1.3, 7212) - .5) * .28 + bumps(soft_noise(w, h, 8, 7213), 2.0)
    x, y = (u - .5) * 20, v * 26
    lit = lit + .3 * np.exp(-((y - 8.6) / 1.0) ** 2) * (np.abs(x) < 8.6) - .42 * np.exp(-((y - 10.4) / 1.4) ** 2) * (np.abs(x) < 8.4)
    lit = lit + .2 * np.exp(-((x + .5) / .7) ** 2) * (y > 9) * (y < 19) - .3 * np.exp(-((x - 1.0) / .7) ** 2) * (y > 10) * (y < 19)
    c = ramp(np.clip(lit, 0, 1), *GRANITE)
    ink = Ink(w, h, units=(20, 26), big=6)
    spiral(ink, 10, 4.3, 3.0, 2.6, .55)
    ink.line([(6.4, 21.4), (8.6, 20.8), (11.4, 20.8), (13.6, 21.4)], .7)
    for s in (-1, 1):
        ink.line([(10 + s * 8, 14.4), (10 + s * 6.4, 16.4), (10 + s * 7, 19)], .4)
    c = groove(ink.mask, c, '101114', 'F2F2EA')
    for s in (-1, 1):
        r = np.hypot((x - s * 4.3) / 2.5, (y - 12.2) / 1.75)
        c = mix(c, one('08090B', (h, w)), np.clip((1.12 - r) * 5, 0, 1))
        c = mix(c, ramp(np.clip(1.15 - r * 1.1, 0, 1), '5E7A1E', SPRING, 'FFFFF0'), np.clip((.82 - r) * 5, 0, 1))
    return picture(mossy(c, w, h, 7217, .1, where=smooth(.8, 1, v) * .3), full((h, w)))


@plate
def sod_hide():
    """Earth, as a spade lays it open: grass above that hangs over, dark soil, stones in it, roots that end in the air. Wraps sideways."""
    w, h = 192, 128
    u, v = grid(w, h)
    n = soft_noise(w, h, 7, 7221, True) * .5 + soft_noise(w, h, 2.2, 7222, True) * .5
    c = ramp(np.clip(.44 + bumps(n, 2.6) + (n - .5) * .7 - .12 * v, 0, 1), *SOD)
    rnd = np.random.RandomState(7223)
    y_, x_ = np.mgrid[0:h, 0:w].astype(float)
    for _ in range(24):                                                # stones
        x, y, r = rnd.rand() * w, h * (.24 + .72 * rnd.rand()), 2.5 + 4.5 * rnd.rand() ** 2
        dx = np.minimum(np.abs(x_ - x), w - np.abs(x_ - x)) * np.sign(x_ - x)
        d = np.hypot(dx / (1.25 * r), (y_ - y) / r)
        k = np.clip((1 - d) * r, 0, 1)
        c = mix(c, one('0F0905', (h, w)), np.clip((1.3 - d) * 2, 0, 1) * (1 - k) * .7)
        c = mix(c, ramp(np.clip(.85 - d * .3 - (dx + (y_ - y)) / r * .22, 0, 1), '4A4640', '8A857A', 'C8C2B2', 'EDE8DA'), k)
    ink = Ink(w, h, units=(48, 32), big=5)
    for i in range(15):
        x, y, a, pts = rnd.rand() * 48, 3 + 20 * rnd.rand(), math.pi / 2 + (rnd.rand() - .5) * 1.6, []
        for _ in range(8):
            pts.append((x, y))
            a += (rnd.rand() - .5) * .9
            x, y = x + math.cos(a) * 1.5, y + math.sin(a) * 1.5
        ink.line(pts, lambda t: .75 * (1.1 - t))
    m = ink.mask
    c = mix(c, one('120A06', (h, w)), np.clip(np.roll(m, (2, 1), (0, 1)) - m, 0, 1) * .8)
    c = mix(c, one('C79A66', (h, w)), np.clip(m, 0, 1) * .9)
    lip = .10 + .055 * np.sin(u * TAU * 5) + .11 * soft_noise(w, 8, 3, 7224, True)[3][None, :] + .06 * soft_noise(w, 8, 1.2, 7225, True)[3][None, :]
    blade = soft_noise(w, h * 4, 2.4, 7226, True).reshape(h, 4, w).mean(1)
    g = ramp(np.clip(blade * 1.1 + .1 - v * 1.2, 0, 1), '1C3A14', '3C6A20', '6C9A32', 'A6C852', 'DDF08E')
    c = mix(c, one('0F0905', (h, w)), np.exp(-(np.clip(v - lip, 0, 1) / .03) ** 2) * .6)
    return picture(mix(c, g, smooth(lip + .01, lip - .01, v)), full((h, w)))


@plate
def sod_face():
    """The face of the hill: two dens with light in them under a heavy brow of turf, a crooked root for a mouth. 24 x 18."""
    w, h = 120, 90
    u, v = grid(w, h)
    x, y = (u - .5) * 24, v * 18
    n = soft_noise(w, h, 7, 7231) * .5 + soft_noise(w, h, 2.2, 7232) * .5
    c = ramp(np.clip(.5 + bumps(n, 2.4) + (n - .5) * .7 - .012 * y, 0, 1), *SOD)
    for s in (-1, 1):
        r = np.hypot((x - s * 5.2) / 2.7, (y - 7.6 - s * .3) / 2.3) * (1 + .09 * np.sin(np.arctan2(y - 7.6, x - s * 5.2) * 5 + s))
        c = mix(c, ramp(np.clip(1.6 - r, 0, 1), '2C1C10', '8A6238', 'C89A60'), np.clip((1.36 - r) * 5, 0, 1))
        c = mix(c, one('070403', (h, w)), np.clip((1.05 - r) * 7, 0, 1))
        q = np.hypot((x - s * 5.0) / 1.25, (y - 7.7 - s * .3) / 1.25)
        c = mix(c, ramp(np.clip(1.2 - q, 0, 1), '5E7A1E', SPRING, 'FFFFF0'), np.clip((1 - q) * 5, 0, 1))
    ink = Ink(w, h, units=(24, 18), big=6)
    ink.line([(5.0, 13.6), (7.6, 12.9), (9.8, 14.0), (12.4, 13.0), (15.4, 13.9), (18.4, 12.9), (19.8, 13.4)], lambda t: 1.0 - .5 * abs(t - .5))
    for i, x0 in enumerate((7.4, 10.4, 13.6, 16.6)):
        ink.line([(x0, 13.4), (x0 + .5 * (-1) ** i, 15.4), (x0 - .2, 16.8)], lambda t: .5 * (1.1 - t))
    c = mix(c, one('0B0604', (h, w)), np.clip(blur(ink.mask, 1.8) * 1.5, 0, 1) * .8)
    return picture(mix(c, one('C79A66', (h, w)), ink.mask * .95), full((h, w)))


@plate
def iron_hide():
    """Plates of black iron, beaten by hand and riveted one over the other; between them it is still hot. Wraps sideways."""
    w, h = 192, 160
    u, v = grid(w, h)
    rows, cols = 4, 4
    r = np.floor(v * rows)
    x, y = np.mod(u * cols + .5 * (r % 2), 1), np.mod(v * rows, 1)
    dent = soft_noise(w, h, 5.5, 7241, True)
    tone = np.random.RandomState(7242).rand(200)[((r * 13 + np.floor(u * cols + .5 * (r % 2)) % cols) % 200).astype(int)]
    lit = .4 + bumps(dent, 1.7) + (tone - .5) * .26 + (1 - y) * .2 + (soft_noise(w, h, 1.3, 7243, True) - .5) * .14
    c = ramp(np.clip(lit, 0, 1), *IRON)
    c = mix(c, ramp(soft_noise(w, h, 3, 7244, True), '4A2412', '8A4A22', 'B87038'), np.clip((soft_noise(w, h, 12, 7245, True) - .58) * 3, 0, .6))
    edge = np.minimum(np.minimum(x, 1 - x) * w / cols, np.minimum(y, 1 - y) * h / rows)
    c = mix(c, one('C2CCD2', (h, w)), np.exp(-((edge - 2.4) / .7) ** 2) * .55)
    for px in (.12, .88):
        for py in (.16, .84):
            d = np.hypot((x - px) * w / cols, (y - py) * h / rows)
            c = mix(c, ramp(np.clip(.9 - d * .16 - ((x - px) * w / cols + (y - py) * h / rows) * .14, 0, 1), *IRON[1:]), np.clip(2.6 - d, 0, 1))
    hot = np.clip(1.5 - edge, 0, 1) * np.clip((soft_noise(w, h, 13, 7246, True) - .52) * 3.4, 0, 1)
    c = mix(c, one('06070A', (h, w)), np.clip(2.0 - edge, 0, 1) * .8)
    return picture(mix(c, ramp(np.clip(hot, 0, 1), '3A0E04', 'D84A10', 'FFB43A', 'FFF2B0'), np.clip(hot * 1.5 - .3, 0, 1)), full((h, w)))


@plate
def iron_face():
    """A helm without a head: a slit for eyes with a forge behind it, a row of slots below. 18 x 22."""
    w, h = 90, 110
    u, v = grid(w, h)
    x, y = (u - .5) * 18, v * 22
    dent = soft_noise(w, h, 6, 7251)
    lit = .46 + bumps(dent, 1.7) + (soft_noise(w, h, 1.3, 7252) - .5) * .14 - .018 * y - .02 * x
    lit = lit + .34 * np.exp(-(x / .55) ** 2) - .24 * np.exp(-((x - 1.1) / .5) ** 2)
    c = ramp(np.clip(lit, 0, 1), *IRON)
    slit = np.maximum(np.abs(y - 8.2 + np.abs(x) * -.12) / 1.25, (np.abs(np.abs(x) - 4.2)) / 3.1)
    hole = np.clip((1.02 - slit) * 7, 0, 1)
    for x0 in (-5, -3.2, -1.5, 1.5, 3.2, 5):
        hole = np.maximum(hole, np.clip((1 - np.maximum(np.abs(x - x0) / .42, np.abs(y - 15.4 + abs(x0) * .3) / 2.6)) * 4, 0, 1))
    rim = np.clip(blur(hole, 1.6) * 2 - hole * 2, 0, 1)
    c = mix(c, one('0A0B0E', (h, w)), rim * .9)
    fire = .62 + .5 * soft_noise(w, h, 5, 7253) - .35 * (y > 11)
    c = mix(c, ramp(np.clip(fire, 0, 1), '5A1404', 'E0500E', 'FFC04A', 'FFFBD8'), hole)
    for x0, y0 in ((-7.6, 2.4), (7.6, 2.4), (-7.6, 12), (7.6, 12), (-6.6, 19.6), (6.6, 19.6), (0, 2)):
        d = np.hypot(x - x0, y - y0)
        c = mix(c, ramp(np.clip(1 - d * .7 - (x - x0 + y - y0) * .3, 0, 1), *IRON[1:]), np.clip((.8 - d) * 5, 0, 1))
    return picture(c, full((h, w)))


@plate
def ice_hide():
    """Old ice: blue inside, white where it cracked, bright edges of planes that meet. Wraps sideways."""
    w, h = 160, 160
    u, v = grid(w, h)
    pts = np.random.RandomState(7261).rand(26, 3)
    y, x = np.mgrid[0:h, 0:w] / float(h)
    d = np.stack([np.hypot(np.minimum(np.abs(x - a), 1 - np.abs(x - a)), np.minimum(np.abs(y - b), 1 - np.abs(y - b)) * .6) for a, b, _ in pts])
    order = np.sort(d, 0)
    near = d.argmin(0)
    facet = pts[near, 2]
    seam = np.exp(-((order[1] - order[0]) / .012) ** 2)
    lit = .2 + facet * .5 + (soft_noise(w, h, 18, 7262, True) - .5) * .4 + .16 * (1 - v)
    c = ramp(np.clip(lit, 0, 1), '1E567E', '4A93BE', '92CCE8', 'D6F2FC', 'FFFFFF')
    c = mix(c, one('F6FDFF', (h, w)), seam * .85)
    m = _cracks(w, h, 7263, 9, (40, 40), .5, 13)
    c = mix(c, one('FFFFFF', (h, w)), np.clip(blur(m, .8) * 1.6, 0, 1) * .8)
    return picture(c, np.clip(.78 + facet * .16 + seam * .3, 0, 1))


@plate
def walker_face():
    """The bark of the tree that walks parts over two knots, and there are eyes in them. 26 x 22."""
    w, h = 130, 110
    u, v = grid(w, h)
    x, y = (u - .5) * 26, v * 22
    bend = np.zeros((h, w))
    for s in (-1, 1):
        q = np.hypot((x - s * 6) / 4.6, (y - 8.4) / 3.4)
        bend = bend + (x - s * 6) * np.exp(-q ** 2) * .55
    a = (x + bend + .7 * np.sin(y * .5 + soft_noise(w, h, 22, 7271) * 5)) / 2.3
    ridge = np.clip(np.abs(np.sin(a * math.pi)) * 1.5, 0, 1) ** .7
    lit = .1 + .5 * ridge + bumps(ridge, 1.2) + (soft_noise(w, h, 2, 7272) - .5) * .16
    c = ramp(np.clip(lit, 0, 1), '120D08', '2C2116', '4E3D2A', '78624A', 'A28B6C', 'C6B294')
    for s in (-1, 1):
        r = np.hypot((x - s * 6) / 3.6, (y - 8.4 + .16 * s * (x - s * 6)) / 2.3)
        ring = .5 + .5 * np.sin(r * 14)
        c = mix(c, ramp(np.clip(.3 + ring * .5, 0, 1), '24170C', '6E4C2C', 'B08856'), np.clip((1.7 - r) * 3, 0, 1) * np.clip((r - .9) * 6, 0, 1))
        c = mix(c, one('0A0603', (h, w)), np.clip((1.06 - r) * 6, 0, 1))
        q = np.hypot((x - s * 5.8) / 1.7, (y - 8.5) / 1.7)
        c = mix(c, ramp(np.clip(1.15 - q, 0, 1), '4E6A16', 'A8C83E', SPRING, 'FFFFE4'), np.clip((1 - q) * 5, 0, 1))
        c = mix(c, one('0A1206', (h, w)), np.clip((1 - np.hypot((x - s * 5.8) / .4, (y - 8.5) / 1.15)) * 5, 0, 1))
    ink = Ink(w, h, units=(26, 22), big=6)
    ink.line([(6, 16.6), (8.4, 15.4), (11, 16.6), (13.4, 15.6), (16, 16.8), (18.4, 15.4), (20.4, 16.4)], lambda t: 1.3 * (1 - abs(t - .5) * 1.4) + .2)
    c = mix(c, one('0A0603', (h, w)), np.clip(ink.mask * 1.2, 0, 1))
    edge = smooth(1.02, .86, np.maximum(np.abs(u - .5) * 2, np.abs(v - .5) * 2) + (soft_noise(w, h, 7, 7273) - .5) * .3)
    return picture(mossy(c, w, h, 7274, .14, where=(v < .25) * .2), (edge > .5) * 1.0)


def _point(w, h, colors, seed, ridge=.3):
    """The last face of a crystal: a triangle, its point above, lighter to one edge."""
    u, v = grid(w, h)
    x = (u - .5) * 2 / np.maximum(v, .02)
    lit = .45 + .3 * x + ridge * np.exp(-((np.abs(x) - .93) / .1) ** 2) + (soft_noise(w, h, 5, seed) - .5) * .4 + .2 * (1 - v)
    return picture(ramp(np.clip(lit, 0, 1), *colors), (np.abs(x) <= 1).astype(float))


@plate
def ice_tip():
    return _point(24, 48, ('1E567E', '4A93BE', '92CCE8', 'D6F2FC', 'FFFFFF'), 7291)


@plate
def rime_tip():
    return _point(16, 48, RIME, 7292)


@plate
def stone_tip():
    return _point(24, 48, GRANITE, 7293, .12)


@plate
def lit_hole():
    """Light that looks out of a hole."""
    n = 32
    u, v = grid(n)
    r = np.hypot((u - .5) * 2, (v - .5) * 2)
    return picture(ramp(np.clip(1.15 - r, 0, 1), '7EA02A', SPRING, 'FFFFE0', 'FFFFFF'), np.clip((1 - r) * 4, 0, 1))


@plate
def lit_cold():
    """The same in ice: long, pointed, blue."""
    w, h = 24, 48
    u, v = grid(w, h)
    x, y = (u - .5) * 2, (v - .5) * 2
    k = np.abs(x) / np.maximum(1 - np.abs(y) ** 1.6, .01)
    return picture(ramp(np.clip(1.2 - k, 0, 1), '1E86C8', '7FE0FF', 'F0FFFF', 'FFFFFF'), np.clip((1 - k) * 5, 0, 1))


# ------------------------------------------------------------------ what opens its eyes

def _open_eye(w, h, seed, iris, ball, rim, slit=True, wide=.88):
    """Sixteen by ten: an eye, wide open. The lids are models of their own."""
    u, v = grid(w, h)
    x, y = (u - .5) * 16, (v - .5) * 10
    k = np.abs(y) / np.maximum(4.6 * (1 - (np.abs(x) / 7.8) ** 2.2), 1e-3)
    r = np.hypot(x, y)
    c = ramp(np.clip(1.05 - np.abs(x) / 11 - smooth(1.5, -4.5, y) * .45, 0, 1), *ball)
    fibre = .5 + .5 * np.sin(np.arctan2(y, x) * 23 + soft_noise(w, h, 4, seed) * 4)
    c = mix(c, ramp(np.clip(1.12 - r / 4.0 + fibre * .22, 0, 1), *iris), np.clip((3.9 - r) * 3, 0, 1))
    c = mix(c, one(iris[0], (h, w)), np.exp(-((r - 3.8) / .3) ** 2) * .8)
    c = mix(c, one('050704', (h, w)), np.clip((1 - np.hypot(x / (.62 if slit else 1.5), y / (3.0 if slit else 1.5))) * 5, 0, 1))
    c = mix(c, one('FFFFFF', (h, w)), np.clip((1 - np.hypot((x + 1.5) / .8, (y + 1.6) / .9)) * 4, 0, 1))
    return picture(mix(c, one(rim, (h, w)), smooth(wide, 1.0, k)), np.clip((1.04 - k) * 9, 0, 1))


@plate
def eye_wakes():
    """What looks out of a stone, a tree, a sword: spring green, a slit."""
    return _open_eye(96, 60, 7301, ('24340A', '6A8A1E', 'B8D048', SPRING, 'FFFFE0'), ('6E6A40', 'C6C48A', 'F6F4CE', 'FFFFF4'), '140E08')


@plate
def eye_born():
    """The eye of an attack. White: it takes the attack's colour."""
    w, h = 80, 50
    u, v = grid(w, h)
    x, y = (u - .5) * 16, (v - .5) * 10
    k = np.abs(y) / np.maximum(4.6 * (1 - (np.abs(x) / 7.8) ** 2.2), 1e-3)
    r = np.hypot(x, y)
    fibre = .5 + .5 * np.sin(np.arctan2(y, x) * 19)
    lit = .52 + .4 * np.clip((r - 3.6) * 2, 0, 1) + np.clip((3.6 - r) * 3, 0, 1) * (-.12 + .3 * fibre * (r > 1)) + .4 * np.exp(-((r - 3.6) / .35) ** 2)
    c = ramp(np.clip(lit, 0, 1), '000000', '9A9A9A', 'FFFFFF')
    c = mix(c, one('0A0806', (h, w)), np.clip((1 - np.hypot(x / .7, y / 3.1)) * 5, 0, 1))
    c = mix(c, one('FFFFFF', (h, w)), np.clip((1 - np.hypot((x + 1.6) / .8, (y + 1.7) / .9)) * 4, 0, 1))
    return picture(c, np.clip((1.04 - k) * 7, 0, 1))


@plate
def tongue_white():
    """A tongue of whatever it is made of. White: it takes its colour."""
    whole = PLATES['spring_lick']().convert('RGBA')
    a = np.asarray(whole.crop((0, 0, whole.width, whole.height // MOVES['spring_lick'][2] if 'spring_lick' in MOVES else whole.height))).astype(float)
    light = a[..., :3].mean(-1, keepdims=True)
    return picture(np.repeat(np.clip(120 + light * .62, 0, 255), 3, -1), a[..., 3] / 255)


@plate
def feather_light():
    """A feather of light: gold at its rib, white at its rim."""
    a = np.asarray(PLATES['feather_long']().convert('RGBA')).astype(float)
    light = a[..., :3].mean(-1)
    lo, hi = light[a[..., 3] > 9].min(), light[a[..., 3] > 9].max()
    return picture(ramp(np.clip((light - lo) / (hi - lo + 1) * .8 + .2, 0, 1), 'D89A2A', 'FFD86A', 'FFF6C8', 'FFFFFF'), a[..., 3] / 255)


@plate
def spray_bloom():
    """Leaves of an hour, and among them blossom."""
    a = np.asarray(PLATES['spray_c']().convert('RGBA')).astype(float)
    h, w = a.shape[:2]
    c, m = a[..., :3], a[..., 3] / 255
    rnd = np.random.RandomState(7695)
    y, x = np.mgrid[0:h, 0:w] / float(h)
    for i in range(17):
        q, r = rnd.rand() * TAU, .4 * rnd.rand() ** .6
        cx, cy, s = .5 + math.cos(q) * r, .5 + math.sin(q) * r, .062 + .03 * rnd.rand()
        a_, d = np.arctan2(y - cy, x - cx), np.hypot(x - cx, y - cy) / s
        edge = .62 + .42 * np.abs(np.cos(a_ * 2.5 + i)) ** .7
        k = np.clip((edge - d) * 9, 0, 1)
        c = mix(c, one('6A4A5A', (h, w)), np.clip((edge * 1.22 - d) * 6, 0, 1) * (1 - k) * m * .5)
        c = mix(c, ramp(np.clip(1.1 - d * .75, 0, 1), 'E890B8', 'FFD8E8', 'FFFFFF'), k)
        c = mix(c, one('F4C04A', (h, w)), np.clip((.26 - d) * 9, 0, 1))
        m = np.maximum(m, k)
    return picture(c, (m > .5) * 1.0)


@plate
def eye_glint():
    """A small eye of light, round, for beasts of light and of the dark. White, a slit."""
    n = 24
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r = np.hypot(x, y)
    c = mix(one('FFFFFF', (n, n)), one('0A0806', (n, n)), np.clip((1 - np.hypot(x / .2, y / .7)) * 5, 0, 1))
    return picture(c, np.clip((.95 - r) * 7, 0, 1))


@plate
def bell_glass():
    """A bell of clear glass, once round it, its knob above: two long lights, a green rim. For .seeThrough()."""
    w, h = 96, 96
    u, v = grid(w, h)
    shine = np.exp(-((u - .2) / .035) ** 2) + .55 * np.exp(-((u - .29) / .012) ** 2) + .5 * np.exp(-((u - .72) / .05) ** 2)
    rim = np.exp(-((v - .95) / .035) ** 2) + .5 * np.exp(-((v - .06) / .03) ** 2)
    c = mix(one('BFE0D2', (h, w)), one('FFFFFF', (h, w)), np.clip(shine + rim * .6, 0, 1))
    return picture(c, np.clip(.15 + shine * .62 * smooth(.02, .2, v) * smooth(1, .8, v) + rim * .7, 0, 1))


@plate
def rule():
    """A measuring rod of light, 64 x 6 units: long and short marks, a figure at each long one that is only a dot more. White."""
    w, h = 512, 40
    ink = Ink(w, h, units=(128, 10), big=4)
    ink.line([(0, 9.2), (128, 9.2)], .9)
    for i in range(33):
        x = i * 4
        l = 7.2 if i % 8 == 0 else 4.6 if i % 4 == 0 else 2.6
        ink.line([(x, 9.4), (x, 9.4 - l)], .7 if i % 8 == 0 else .5)
        if i % 8 == 0:
            for k in range(i // 8 + 1):
                ink.line([(x + 1.6 + 1.3 * k, 3.4), (x + 1.6 + 1.3 * k, 5.4)], .6)
    return picture(np.full((h, w, 3), 255.), np.clip(ink.mask + blur(ink.mask, 2.5) * .35, 0, 1))


# ------------------------------------------------------------------ life

@plate
def membrane():
    """The skin of something that divides: thin, pale, a net of fine threads in it, light where it is thick. Wraps. For .seeThrough()."""
    w, h = 128, 96
    u, v = grid(w, h)
    pts = np.random.RandomState(7401).rand(40, 2)
    y, x = np.mgrid[0:h, 0:w].astype(float)
    x, y = x / w, y / h
    d = np.sort(np.stack([np.hypot(np.minimum(np.abs(x - a), 1 - np.abs(x - a)) * 1.33, np.abs(y - b)) for a, b in pts]), 0)
    net = np.exp(-((d[1] - d[0]) / .016) ** 2)
    n = soft_noise(w, h, 14, 7402, True)
    c = ramp(np.clip(.4 + n * .5 + net * .4, 0, 1), 'B8D86A', 'E8F4B0', 'FFFFF0', 'FFFFFF')
    return picture(c, np.clip(.16 + n * .2 + net * .55, 0, 1))


@plate
def husk_coat():
    """A body made of dead leaves, once round it: they lie over each other like shingles, brown, some with the last green."""
    w, h = 128, 160
    rnd = np.random.RandomState(7411)
    y_, x_ = np.mgrid[0:h, 0:w].astype(float)
    c, z = one('1A0E07', (h, w)).copy(), np.zeros((h, w))
    rows, cols = 13, 9
    for r in range(rows + 2):
        for q in range(cols):
            cx, cy = ((q + .5 * (r % 2)) / cols + (rnd.rand() - .5) * .03) * w, h - (r - .7) / rows * h
            lean = (rnd.rand() - .5) * .5
            dx = np.mod(x_ - cx + w / 2, w) - w / 2 + (y_ - cy) * lean
            dy = (y_ - cy) / (h / rows * 1.15)
            half = w / cols * .66 * np.clip(1 - np.abs(dy) ** 2.2, 0, 1) ** .7
            inside = (np.abs(dx) < half) & (np.abs(dy) < 1)
            k = rnd.rand()
            tone = .3 + .3 * k + .24 * (dy + 1) / 2 - .22 * np.abs(dx) / np.maximum(half, 1)
            rib = np.exp(-(dx / .8) ** 2) + .5 * np.exp(-((np.mod((dy - np.abs(dx) * .06) * 4, 1) - .5) / .12) ** 2)
            hue = ('2E1A0C', '6A4220', 'A06A34', 'D09A52', 'F0C87C') if k < .82 else ('1E260E', '48531E', '7E8436', 'B8B45A', 'E6DA92')
            one_ = ramp(np.clip(tone + rib * .13, 0, 1), *hue)
            edge = np.clip((np.abs(dx) - half + 2.0) / 2, 0, 1) + np.clip((dy - .86) * 7, 0, 1)
            c = np.where(inside[..., None], mix(one_, one('241206', (h, w)), np.clip(edge, 0, 1) * .75), c)
    return picture(c, full((h, w)))


@plate
def petal_dawn():
    """Of the great bud somebody comes back in: eggshell, its base spring light, long veins of gold."""
    w, h = 48, 96
    u, v = grid(w, h)
    x, t = (u - .5) * 2, 1 - v
    half = np.sin(np.clip(t * .97 + .02, 0, 1) ** .62 * math.pi) ** .7
    across = np.abs(x) / np.maximum(half, 1e-3)
    vein = np.exp(-((np.mod((x / np.maximum(half, .05) * .5 + .5) * 9, 1) - .5) / .13) ** 2)
    lit = .78 - across * .28 + (soft_noise(w, h, 9, 7421) - .5) * .25 + t * .1
    c = ramp(np.clip(lit, 0, 1), 'C99A66', 'EFCFA0', 'FFF1D8', 'FFFFFF')
    c = mix(c, one('E8B860', (h, w)), vein * .34 * (1 - t * .5))
    c = mix(c, one(SPRING, (h, w)), smooth(.42, 0, t) * .7)
    c = mix(c, one('F0A8A0', (h, w)), smooth(.72, 1.0, t + (across - .5) * .2) * .5)
    return picture(c, (across <= 1).astype(float))


def _mask(w, h, seed, c_of, shut, eye=None):
    """A calm face on a sheet of 8 x 10 units; shut: its lids are down."""
    ink = Ink(w, h, units=(8, 10), big=6)
    c, m = forms_plates._face(w, h, .84, ink, c_of)
    u, v = grid(w, h)
    c = mix(c, one('4A3320', (h, w)), np.clip(m * 1.1, 0, 1) * .8 * (1 if shut else (np.abs(v * 10 - 4.9) > 1.0)))
    if eye:
        x, y = (u - .5) * 8, v * 10
        for s in (-1, 1):
            dx, dy = x - s * 1.55, y - 4.7
            k = np.abs(dy) / np.maximum(.92 * (1 - (np.abs(dx) / 1.25) ** 2.1), 1e-3)
            r = np.hypot(dx, dy)
            e = ramp(np.clip(1.1 - r * .9, 0, 1), *eye)
            e = mix(e, one('0A1006', (h, w)), np.clip((1 - np.hypot(dx / .17, dy / .62)) * 5, 0, 1))
            e = mix(e, one('FFFFFF', (h, w)), np.clip((1 - np.hypot((dx + .3) / .18, (dy + .34) / .2)) * 4, 0, 1))
            c = mix(c, one('1C120A', (h, w)), np.clip((1.34 - k) * 4, 0, 1))
            c = mix(c, e, np.clip((1.0 - k) * 6, 0, 1))
    return c


@plate
def self_asleep():
    """The face of whoever is still asleep in somebody: eggshell, its eyes shut."""
    w, h = 96, 120
    c = _mask(w, h, 7431, lambda t: ramp(t, '8A6E4C', 'CDB188', 'F2E2C4', 'FFF8E8', 'FFFFFF'), True)
    ink = Ink(w, h, units=(8, 10), big=6)
    spiral(ink, 4, 1.7, .8, 2.2, .13)
    return picture(mix(c, one('B4884E', (h, w)), ink.mask * .8), full((h, w)))


@plate
def self_awake():
    """The same face, awake: peeled wood, two eyes of spring light."""
    w, h = 96, 120
    u, v = grid(w, h)
    grain = soft_noise(w, h * 3, 4, 7441)[::3]
    c = _mask(w, h, 7442, lambda t: ramp(np.clip(t + (grain - .5) * .16, 0, 1), '4A2A16', '8A5230', 'B87C50', 'DDA878', 'F6D8B0'), False, ('4E6A16', 'A8C83E', SPRING, 'FFFFEC'))
    ink = Ink(w, h, units=(8, 10), big=6)
    spiral(ink, 4, 1.7, .8, 2.2, .14)
    return picture(mix(c, one('F6FFC0', (h, w)), np.clip(ink.mask, 0, 1) * .95), full((h, w)))


# ------------------------------------------------------------------ original sin

def _apple(w, h, seed, colors, spots):
    u, v = grid(w, h)
    streak = soft_noise(w * 2, h // 4 + 1, 3, seed, True)[:, ::2].repeat(4, 0)[:h]
    lit = .4 + .26 * np.cos((u - .32) * TAU) + (streak - .5) * .34 + .2 * (1 - v) - .24 * smooth(.7, 1, v)
    c = ramp(np.clip(lit, 0, 1), *colors)
    c = flecks(c, seed + 2, 46, spots, .4, .9, .8)
    gleam = np.exp(-(((u - .3) / .05) ** 2 + ((v - .3) / .13) ** 2))
    return mix(c, one('FFFFFF', (h, w)), gleam * .75)


@plate
def apple_skin():
    """Once round an apple, red."""
    w, h = 96, 64
    return picture(_apple(w, h, 7501, ('3A0610', '7E1424', 'B82A36', 'E45A4E', 'FFB08A'), 'FFD8A0'), full((h, w)))


@plate
def apple_half():
    """The same when it has begun to turn: ink climbs up it from below."""
    w, h = 96, 64
    u, v = grid(w, h)
    c = _apple(w, h, 7501, ('3A0610', '7E1424', 'B82A36', 'E45A4E', 'FFB08A'), 'FFD8A0')
    d = _apple(w, h, 7505, ('050805', '101A12', '22381E', '46662E', '9CC04A'), '9CD24A')
    k = smooth(.44, .56, v + (soft_noise(w, h, 9, 7506, True) - .5) * .7)
    c = mix(c, d, k)
    return picture(mix(c, one('050705', (h, w)), np.exp(-((k - .5) / .25) ** 2) * .7), full((h, w)))


@plate
def apple_foul():
    """And when nothing of it is red any more: black, a green edge to its light."""
    w, h = 96, 64
    return picture(_apple(w, h, 7505, ('050805', '101A12', '22381E', '46662E', '9CC04A'), '9CD24A'), full((h, w)))


def _cut(seed, flesh, rim, draw=None, n=80):
    """An apple cut across, 20 x 20 units, with what is in it."""
    u, v = grid(n)
    x, y = (u - .5) * 20, (v - .5) * 20
    a = np.arctan2(y, x)
    r = np.hypot(x, y) / (9.4 * (1 + .018 * np.cos(5 * a)))
    c = ramp(np.clip(1.02 - r * .45 + (soft_noise(n, n, 5, seed) - .5) * .2, 0, 1), *flesh)
    c = mix(c, one(rim, (n, n)), smooth(.9, .95, r))
    ink = Ink(n, n, units=(20, 20), big=6)
    if draw:
        c = draw(c, x, y, a, ink)
    return picture(c, np.clip((1.0 - r) * 14, 0, 1))


def _seeds(c, x, y, a, colors, glow=None, points=7):
    """The star in the middle of an apple. In this one it has seven points, and a seed in each."""
    n = x.shape
    r = np.hypot(x, y)
    b = np.mod(a / TAU * points + points / 4 + .5, 1) - .5
    star = r / (3.2 + 3.1 * (1 - np.abs(b) * 2) ** 1.6)
    if glow:
        c = mix(c, one(glow, n), np.clip(1.5 - star, 0, 1) * .8)
    c = mix(c, one(colors[0], n), np.clip((1.06 - star) * 7, 0, 1))
    c = mix(c, one(colors[1], n), np.clip((.92 - star) * 7, 0, 1))
    k = np.hypot(b * TAU / points * r / .5, (r - 3.7) / 1.35)
    return mix(c, ramp(np.clip(1.2 - k, 0, 1), *colors[2:]), np.clip((1.05 - k) * 5, 0, 1))


@plate
def cut_star():
    """The clean half: pale flesh, the star with seven seeds."""
    return _cut(7511, ('DDB98A', 'F6E6C2', 'FFFCEC'), '9E1E2C', lambda c, x, y, a, ink: _seeds(c, x, y, a, ('C49A62', 'EFD6A2', '3A1A0C', '8A4A26', 'C88A52')))


@plate
def cut_lit():
    """The last: black flesh, and the star is all light."""
    return _cut(7512, ('0A0F0B', '16241A', '243A22'), '9CD24A', lambda c, x, y, a, ink: _seeds(c, x, y, a, ('8A5AE0', 'E6C8FF', 'FFFFFF', 'FFFFFF', 'FFFFFF'), '5A34A8'))


@plate
def cut_mind():
    """A head seen from its side, a spiral for its thoughts."""
    def draw(c, x, y, a, ink):
        ink.blob([(8.6, 3.6), (13.4, 3.8), (15.4, 7.0), (14.8, 10.2), (15.2, 13.0), (13.4, 13.6), (12.8, 15.8), (7.8, 16.4), (7.4, 13.4), (5.4, 11.8), (5.0, 7.0)])
        m = ink.mask
        c = mix(c, one('1A2416', c.shape[:2]), np.clip(blur(m, 1.4) * 1.6, 0, 1))
        c = mix(c, one('FFF2D4', c.shape[:2]), m)
        w = Ink(c.shape[1], c.shape[0], units=(20, 20), big=6)
        spiral(w, 10.0, 8.4, 3.7, 2.6, .78)
        return mix(c, one('8E1B2B', c.shape[:2]), w.mask)
    return _cut(7513, ('A8916A', 'D8C396', 'EFE2BE'), '2C4428', draw)


@plate
def cut_spirit():
    """A small flame that is a soul, pale, two dark eyes: it does not want to go."""
    def draw(c, x, y, a, ink):
        ink.blob([(10.6, 2.6), (12.2, 6.6), (14.6, 10.4), (13.8, 14.6), (10, 16.6), (6.2, 14.6), (5.6, 10.6), (8.6, 7.4), (9.4, 4.6)])
        m = ink.mask
        c = mix(c, one('060A08', c.shape[:2]), np.clip(blur(m, 1.6) * 1.6, 0, 1))
        c = mix(c, ramp(np.clip(1.1 - np.hypot(x, y - 2) / 7, 0, 1), '5AA0C0', 'BDE8F4', 'FFFFFF'), m)
        for s in (-1, 1):
            c = mix(c, one('0E2430', c.shape[:2]), np.clip((1 - np.hypot((x - s * 1.7) / .85, (y - 1.6) / 1.3)) * 5, 0, 1))
        return c
    return _cut(7514, ('16241A', '2C4428', '46662E'), '9CD24A', draw)


@plate
def steel_scales():
    """A blade that remembers it could be a snake, u across it, v along it: steel, scales in its middle, two bright edges."""
    w, h = 48, 192
    u, v = grid(w, h)
    x = (u - .5) * 2
    row = np.mod(v * 30 + .5 * np.floor(np.mod(u * 6, 2)), 1)
    sc = np.clip(1 - np.hypot((np.mod(u * 6, 1) - .5) * 1.7, row - .45) * 1.35, 0, 1)
    lit = .34 + sc * .42 * smooth(.8, .6, np.abs(x)) + .5 * np.exp(-((np.abs(x) - .9) / .09) ** 2) - .12 * x + (soft_noise(w, h, 3, 7521) - .5) * .14
    c = ramp(np.clip(lit, 0, 1), '1C222A', '4C5866', '8C9AA8', 'CBD6DE', 'FFFFFF')
    return picture(mix(c, one('7A9A3A', (h, w)), np.exp(-(x / .16) ** 2) * .35 * (row > .5)), full((h, w)))


@plate
def year_ring():
    """One year of a tree: a ring that is thicker on one side. White: it is tinted."""
    n = 160
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r, a = np.hypot(x, y), np.arctan2(y, x)
    wild = r + .02 * np.sin(a * 3 + 1) + .012 * np.sin(a * 7) + (soft_noise(n, n, 9, 7531) - .5) * .03
    wide = .035 + .02 * np.sin(a)
    k = np.exp(-((wild - .88) / wide) ** 2) + .55 * np.exp(-((wild - .8) / .02) ** 2) + .35 * np.exp(-((wild - .73) / .015) ** 2) + .16 * smooth(.6, .88, wild) * (wild < .88)
    return picture(np.full((n, n, 3), 255.), np.clip(k, 0, 1) * smooth(1, .97, r))


# ------------------------------------------------------------------ the next universe

def _galaxy(n, seed, arms, wind, colors, dust, core=.12, count=160, thick=.55, bar=0.0):
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r, a = np.hypot(x, y), np.arctan2(y, x)
    swirl = arms * a - wind * np.log(r + .05) + (soft_noise(n, n, n / 12, seed) - .5) * 2.4
    arm = .5 + .5 * np.cos(swirl)
    clump = .45 + 1.1 * soft_noise(n, n, n / 26, seed + 1) * (.6 + .8 * soft_noise(n, n, n / 60, seed + 2))
    body = arm ** 1.8 * np.exp(-(r / thick) ** 2) * clump + np.exp(-(r / core) ** 2) * 1.3 + .22 * np.exp(-(r / (thick * .8)) ** 2)
    if bar:
        body = body + np.exp(-(x / bar) ** 2 - (y / .06) ** 2) * .8
    body = body * smooth(1.0, .72, r)
    hue = np.clip(1.12 - r * 1.25 + (soft_noise(n, n, n / 14, seed + 3) - .5) * .5, 0, 1)
    c = ramp(hue, *colors)
    c = mix(c, one('FFFFFF', (n, n)), np.clip(body * 1.15 - .62, 0, 1))
    lane = np.exp(-((np.cos(swirl + .9) - 1) / .16) ** 2) * np.exp(-((r - .34) / .2) ** 2)
    c = mix(c, one(dust, (n, n)), lane * .7)
    rnd, s = np.random.RandomState(seed + 4), np.zeros((n, n))
    for _ in range(count):
        q = rnd.rand() ** .62 * .94
        b = (wind * math.log(q + .05) + (rnd.rand() - .5) * 1.7 + TAU * rnd.randint(arms)) / arms
        z = rnd.rand()
        s = np.maximum(s, np.exp(-(np.hypot(x - q * math.cos(b), y - q * math.sin(b)) / (.007 + .009 * z ** 3) / (160 / n) ** .3) ** 2) * (.45 + .55 * z))
    pink = np.clip((soft_noise(n, n, n / 40, seed + 6) - .7) * 6, 0, 1) * arm * np.exp(-((r - .45) / .22) ** 2)
    c = mix(c, one('FF7AB0', (n, n)), pink * .7)
    return picture(mix(c, one('FFFFFF', (n, n)), s), np.clip(body * 1.25 + s, 0, 1))


@plate
def galaxy_great():
    """The one in the middle: two broad arms, cream and rose within, violet and blue at the rim, dark lanes, a thousand suns."""
    return _galaxy(256, 7601, 2, 5.6, ('2A3AB0', '6A4AD8', 'C07AE0', 'FFC6C8', 'FFF0CC', 'FFFFFF'), '1A0A2E', count=420, thick=.6)


@plate
def galaxy_green():
    """A younger one: three arms of spring light."""
    return _galaxy(112, 7611, 3, 4.6, ('1E5A6A', '3E9A7A', 'A8D870', SPRING, 'FFFFF0', 'FFFFFF'), '0A1E1A', count=110)


@plate
def galaxy_rose():
    """And one with a bar across its middle: rose and gold."""
    return _galaxy(112, 7621, 2, 6.4, ('5A2A9A', 'B04A9A', 'F08A8A', 'FFD098', 'FFF6D8', 'FFFFFF'), '2A0A1E', count=110, bar=.26, core=.1)


@plate
def nebula():
    """A cloud suns are made of: pillars of dust with a bright rim, a hole blown in it. White at its brightest, violet in its shade."""
    n = 160
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    a = soft_noise(n, n, 32, 7631) * .5 + soft_noise(n, n, 13, 7632) * .3 + soft_noise(n, n, 5, 7633) * .2
    b = soft_noise(n, n, 20, 7634) * .6 + soft_noise(n, n, 7, 7635) * .4
    k = np.clip((a - .34) * 2.6, 0, 1) * smooth(1.0, .35, np.hypot(x, y * 1.15))
    rim = np.exp(-((b - .5) / .035) ** 2) * k
    c = ramp(np.clip(b * 1.3 - .2, 0, 1), '241552', '6A3AB4', 'D8609C', 'FFB07A', 'FFF0C0')
    c = mix(c, one('FFFFFF', (n, n)), np.clip(rim * 1.2, 0, 1) * .85)
    return picture(c, np.clip(k * (.25 + .75 * b) + rim * .6, 0, 1) * .95)


@moving(8, 4)
def deep_sky():
    """What is inside the shell, once round it: violet night, clouds of rose and teal, so many stars; it twinkles."""
    w, h = 256, 128
    n = soft_noise(w, h, 44, 7641, True) * .55 + soft_noise(w, h, 18, 7642, True) * .3 + soft_noise(w, h, 7, 7643, True) * .15
    m = soft_noise(w, h, 36, 7644, True) * .6 + soft_noise(w, h, 12, 7645, True) * .4
    base = ramp(np.clip((n - .28) * 1.4, 0, 1), '04020C', '0B0824', '1E1450', '432A86', '8A62C0')
    base = mix(base, one('14505E', (h, w)), np.clip((m - .56) * 2.4, 0, .5))
    base = mix(base, one('A8487E', (h, w)), np.clip((n * m - .36) * 3.4, 0, .42))
    rnd = np.random.RandomState(7646)
    y, x = np.mgrid[0:h, 0:w] + .5
    stars = [(int(rnd.rand() * w) + .5, int(rnd.rand() * h) + .5, rnd.rand(), rnd.rand()) for _ in range(330)]
    parts = []
    for k in range(4):
        s = np.zeros((h, w))
        for a, b, z, p in stars:
            dx = np.minimum(np.abs(x - a), w - np.abs(x - a))
            dy = np.abs(y - b)
            big = z ** 7
            t = .55 + .45 * math.sin(TAU * (k / 4 + p))
            s = np.maximum(s, np.exp(-(np.hypot(dx, dy) / (.55 + .8 * big)) ** 2) * (.4 + .6 * z) * t)
            if big > .4:
                s = np.maximum(s, (np.exp(-dx / 3.4) * np.exp(-(dy / .6) ** 2) + np.exp(-dy / 3.4) * np.exp(-(dx / .6) ** 2)) * .9 * t)
        parts.append(mix(base, one('FFFFF4', (h, w)), np.clip(s * 1.15, 0, 1)))
    c = np.concatenate(parts, 0)
    return picture(c, full(c.shape[:2]))


@plate
def sun_heart():
    """The first sun: white, a corona of cream and rose with eight long rays. For .unshaded().seeThrough()."""
    n = 128
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r, a = np.hypot(x, y), np.arctan2(y, x)
    ray = (np.abs(np.cos(a * 4)) ** 26 * np.exp(-r / .34) + .6 * np.abs(np.cos(a * 4 + math.pi / 2)) ** 40 * np.exp(-r / .22) + .35 * np.abs(np.sin(a * 13 + 1)) ** 6 * np.exp(-r / .2))
    k = np.exp(-(r / .2) ** 2) + .5 * np.exp(-(r / .42) ** 2) + ray
    return picture(ramp(np.clip(k, 0, 1), 'B070FF', 'FF9AC0', 'FFE0B0', 'FFFFF4', 'FFFFFF'), np.clip(k * 1.1, 0, 1) * smooth(1, .7, r))


@plate
def dusk():
    """The sky over everyone who can see it, u round the horizon, v from its top down: it is night there, and at the horizon it is not. For .seeThrough()."""
    w, h = 384, 144
    u, v = grid(w, h)
    n = soft_noise(w, h, 45, 7651, True) * .6 + soft_noise(w, h, 16, 7652, True) * .4
    way = np.exp(-((v - .42 - .2 * np.sin(u * TAU + 1.2) + (n - .5) * .3) / .16) ** 2)
    c = ramp(np.clip(n * .7 - .1 + way * .5, 0, 1), '04030E', '0E0B30', '2C2070', '7A5AC8', 'E8C8F0')
    return picture(c, 1 - smooth(.78, .98, v))     # no stars here: they are models (sky_stars)


@plate
def root_sin():
    """A root of the first sin, u round it, v along it (wraps): black bark in long ropes, and in its cracks the lilac light of the seeds."""
    w, h = 64, 96
    u, v = grid(w, h)
    n = soft_noise(w, h, 7, 7671, True)
    rope = .5 + .5 * np.sin((u * 5 + .22 * np.sin(v * TAU * 2 + 1) + .3 * (n - .5)) * TAU)
    c = ramp(np.clip(rope * .75 + n * .3 - .08, 0, 1), '08060C', '1A1222', '3A2A46', '6A5470')
    crack = np.exp(-((rope - .06) / .07) ** 2) * smooth(.42, .7, soft_noise(w, h, 16, 7672, True))
    return picture(c * (1 - crack[..., None]) + np.array([214., 176, 255]) * crack[..., None], np.ones((h, w)))


@plate
def aurora():
    """A curtain of light, u along it, v from its top down: green and rose, folds. Wraps. For .unshaded().seeThrough()."""
    w, h = 192, 64
    u, v = grid(w, h)
    fold = .5 + .5 * np.sin((u * 9 + .5 * np.sin(u * TAU * 2)) * TAU)
    line = soft_noise(w, 8, 2, 7661, True)[3][None, :]
    foot = .82 + .1 * np.sin(u * TAU * 3)
    k = smooth(0, .75, v) ** 1.6 * smooth(foot + .06, foot - .04, v) * (.35 + .65 * fold) * (.5 + .8 * line)
    c = ramp(np.clip(1 - v * 1.2 + .1, 0, 1), 'F0FFC0', 'A8F0A0', '5AD0B0', '8A7AF0', 'E08AE0')
    return picture(c, np.clip(k * 1.1, 0, 1))


@plate
def shell_cosmic():
    """The shell of an egg that holds a universe, from outside: eggshell, speckled with small gold, veins of violet light where it is thin. Wraps."""
    w, h = 192, 96
    u, v = grid(w, h)
    n = soft_noise(w, h, 18, 7671, True) * .6 + soft_noise(w, h, 5, 7672, True) * .4
    c = ramp(np.clip(.52 + (n - .5) * .7 + .12 * np.cos((u - .3) * TAU), 0, 1), '9C8767', 'CDB992', EGGSHELL, 'FFFBEF', 'FFFFFF')
    c = flecks(c, 7673, 170, 'B8742E', .6, 1.7, .8)
    m = _cracks(w, h, 7674, 13, (48, 24), .32, 9)
    c = mix(c, one('8A5AE0', (h, w)), np.clip(blur(m, 1.6) * 1.8, 0, .6))
    return picture(mix(c, one('F6E4FF', (h, w)), np.clip(m * 1.2, 0, 1)), full((h, w)))


@plate
def shell_gray():
    """The same when what was in it is gone."""
    w, h = 96, 48
    n = soft_noise(w, h, 10, 7681, True) * .6 + soft_noise(w, h, 3, 7682, True) * .4
    c = ramp(np.clip(.5 + (n - .5) * .8, 0, 1), '3E3E42', '6E6E74', 'A0A0A4', 'CFCFD0')
    return picture(groove(_cracks(w, h, 7683, 9, (48, 24), .5, 9), c, '18181C', 'E8E8EA'), full((h, w)))


@plate
def meadow():
    """New grass, seen from its side: blades that are one hour old, small white flowers. 48 x 32."""
    w, h = 96, 64
    rnd = np.random.RandomState(7691)
    c, m = np.zeros((h, w, 3)), np.zeros((h, w))
    for i in range(64):
        x, l, lean = rnd.rand() * 48, 9 + 19 * rnd.rand() ** 1.4, (rnd.rand() - .5) * 11
        ink = Ink(w, h, units=(48, 32), big=5).curve([(x, 32), (x + lean * .3, 32 - l * .55), (x + lean, 32 - l)], lambda t: 1.5 * (1.04 - t))
        k = i / 64
        leaf = ramp(np.clip(np.linspace(1, .1, h)[:, None] * np.ones((1, w)) * .85 + k * .25 - .1, 0, 1), '1E5A1E', '4C9A2C', '9CD248', 'E4FA98')
        c, m = mix(mix(c, c * .55, np.clip(np.roll(ink.mask, 1, 1) - ink.mask, 0, 1) * m), leaf, ink.mask), np.maximum(m, ink.mask)
    for i in range(6):
        x, y = 4 + 8 * i + 2 * rnd.rand(), 7 + 11 * rnd.rand()
        stem = Ink(w, h, units=(48, 32), big=5).line([(x, 32), (x, y)], .5).mask
        c, m = mix(c, one('6AA83A', (h, w)), stem), np.maximum(m, stem)
        for q in range(5):
            b = q * TAU / 5 + i
            p = Ink(w, h, units=(48, 32), big=5).blob([(x + math.cos(b + d) * r, y + math.sin(b + d) * r) for d, r in ((-.5, 1.4), (0, 2.6), (.5, 1.4), (0, .2))]).mask
            c, m = mix(c, one(('FFFFFF', 'F4DCFF', 'FFF2C0')[i % 3], (h, w)), p), np.maximum(m, p)
        eye = Ink(w, h, units=(48, 32), big=5).blob([(x + math.cos(b) * .8, y + math.sin(b) * .8) for b in (0, 1.6, 3.1, 4.7)]).mask
        c = mix(c, one('F0B83A', (h, w)), eye)
    return picture(c, (m > .45) * 1.0)
