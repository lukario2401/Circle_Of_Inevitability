"""The particles of keys 5 and 6 of the Chaos Primogenitor pathway, into the same folder as those of particles.py (which writes them too).

    feather_0, 1        chestnut feathers                     feather_ink       a black one with a green edge
    feather_gray        a gray one out of the wind            ember_0, 1        embers of the devil's fire
    fire_0 .. 3         the fire of noon, burning down        flake             a crystal of snow (white)
    star                a small star (white)                  ash_0, 1          flakes of white ash
    rag_0, 1            rags of dark smoke (white: tint)      line_torn         air torn like paper (white), a line and a ring
"""
import math

import numpy as np

from kit import art
from particles import _burn, lit, pic, several
from textures import Ink, blur, grid, picture, ramp, smooth, soft_noise


def _feather(colors, seed, bend):
    n = 24
    ink = Ink(n, units=(24, 24), big=6).blob([(12 + bend, 1), (15.6 + bend * .6, 5), (16.2, 11), (14.4, 16), (12.4, 18.4), (9.2, 16.4), (7.6, 11), (8.6 + bend * .6, 5)])
    im = np.asarray(lit(ink.mask, *colors, seed=seed), float)
    rib = Ink(n, units=(24, 24), big=6).curve([(12 + bend, 2), (12 + bend * .3, 10), (12, 18), (11.6 - bend * .4, 23)], .8).mask
    barbs = Ink(n, units=(24, 24), big=6)
    for k in range(6):
        for s in (-1, 1):
            barbs.line([(12 + bend * .4, 6 + 2 * k), (12 + s * 4.6, 3.2 + 2 * k)], .28)
    c = im[..., :3] * (1 - .3 * np.clip(barbs.mask, 0, 1)[..., None])
    c = c * (1 - rib[..., None]) + np.array(art.rgb(colors[-1])) * rib[..., None]
    return art.Image.fromarray(np.dstack([c, np.maximum(im[..., 3], rib * 255)]).clip(0, 255).astype(np.uint8), 'RGBA')


@several(2)
def feather(i):
    return _feather((('3A1D10', '7A4526', 'A5673F', 'E8C49A'), ('2E170C', '68381F', '8E5634', 'D8AE84'))[i], 900 + i, (1.6, -1.8)[i])


@pic
def feather_ink():
    return _feather(('030503', '0A0F0A', '16201A', '8FD04A'), 903, 1.4)


@pic
def feather_gray():
    return _feather(('4E545E', '848C98', 'BCC4CE', 'FFFFFF'), 904, -1.4)


@several(2)
def ember(i):
    n = 14
    ink = Ink(n, units=(14, 14), big=8).blob([[(7, 1), (11, 4), (12, 9), (8, 13), (3, 11), (2, 5)], [(6, 2), (12, 3), (11, 8), (9, 12), (5, 12), (3, 7)]][i])
    k = np.clip(blur(ink.mask, 1.2), 0, 1)
    return picture(ramp(np.clip(k * 1.1 - .1 + (soft_noise(n, n, 3, 905 + i) - .5) * .5, 0, 1), '7A1E08', 'E8601A', 'FFC45A', 'FFFFE0'), np.clip(ink.mask + blur(ink.mask, 1.6) * .5, 0, 1))


@several(4)
def fire(i):
    return _burn(i, ('FFFFF4', 'FFF0A8', 'FFD25A', 'FFA02E', 'E8641A', '9A340E'), 910)


@pic
def flake():
    ink = Ink(20, units=(20, 20), big=6)
    for k in range(6):
        a = k * math.tau / 6
        p = lambda r, o=0.0: (10 + math.cos(a) * r - math.sin(a) * o, 10 + math.sin(a) * r + math.cos(a) * o)
        ink.line([p(0), p(9)], 1.0).line([p(5), p(7.4, 2.4)], .8).line([p(5), p(7.4, -2.4)], .8)
    return picture(ramp(ink.mask, 'C8E4F8', 'FFFFFF'), np.clip(ink.mask * 1.4 + blur(ink.mask, 1.5) * .3, 0, 1))


@pic
def star():
    n = 24
    u, v = grid(n)
    x, y = np.abs(u - .5) * 2, np.abs(v - .5) * 2
    k = np.exp(-(x / .07) ** 1.2 - (y / .5) ** 1.6) + np.exp(-(y / .07) ** 1.2 - (x / .5) ** 1.6) + np.exp(-(np.hypot(x, y) / .16) ** 2)
    return picture(np.full((n, n, 3), 255.), np.clip(k, 0, 1))


@several(2)
def ash(i):
    n = 12
    ink = Ink(n, units=(12, 12), big=8).blob([[(6, 1), (10, 3), (9, 7), (11, 10), (5, 11), (2, 7), (3, 4)], [(4, 2), (8, 1), (11, 6), (8, 9), (6, 11), (2, 9), (3, 6)]][i])
    return lit(ink.mask, '8A8880', 'C6C4BC', 'ECEBE4', 'FFFFFF', seed=920 + i)


@several(2)
def rag(i):
    w = h = 32
    u, v = grid(w, h)
    x = (u - .5) * 2 + .5 * np.sin(v * 5 + i * 2) * (v - .3)
    k = np.clip(1.15 - np.abs(x) / (.62 * (1 - v) ** .5 + .08) * .8, 0, 1) * (.45 + .9 * soft_noise(w, h, 4, 930 + i))
    return picture(ramp(k, 'A8A8B0', 'FFFFFF'), np.clip((k - .25) * 2.4, 0, .95) * smooth(0, .15, v))


@pic
def line_torn():
    """Air torn like paper: two lips of white fibres, between them nothing."""
    w, h = 160, 40
    u, v = grid(w, h)
    line = lambda s, k: soft_noise(w, 8, k, s, True)[3][None, :]
    a, b = .30 + (line(941, 7) - .5) * .34 + (line(942, 2.5) - .5) * .16, .64 + (line(943, 8) - .5) * .30 + (line(944, 2.5) - .5) * .16
    inner = smooth(a - .02, a - .05, v) * smooth(-.02 + .16 * line(945, 4), .22, v)
    outer = smooth(b + .02, b + .05, v) * smooth(1.0 - .2 * line(946, 5), .76, v)
    rim = np.exp(-((v - a + .05) / .035) ** 2) + np.exp(-((v - b - .05) / .035) ** 2)
    return picture(np.full((h, w, 3), 255.), np.clip(inner * .7 + outer * .7 + rim * .95, 0, 1) * smooth(0, .03, u) * smooth(1, .97, u))
