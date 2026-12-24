"""The particles and lines of keys 5 and 6 and the forms: textures/particle/fx/everlasting, beside those of particles.py (white: the effect
tints them). No registering needed.

    letter, chip, ash, tally                         by themselves
    line_ruler, line_pencil              along a line or an arc: x runs along it
"""
import math
import os

import numpy as np

from particles import FOLDER, white
from textures import Ink, grid, metal, mix, picture, ramp, soft_noise

PICS = {}


def pic(fn):
    PICS[fn.__name__] = fn
    return fn


@pic
def letter():
    i = Ink(16, units=(16, 16)).poly([(1.4, 5.0), (13.6, 2.6), (14.8, 11.0), (2.6, 13.4)])
    f = Ink(16, units=(16, 16)).line([(1.4, 5.0), (8.6, 8.8), (13.6, 2.6)], .9)
    seal = Ink(16, units=(16, 16)).dot(8.6, 8.6, 1.9)
    c = ramp(np.full((16, 16), .75), 'B8A78C', 'E6DAC2', 'FBF5E6')
    c = mix(mix(c, np.broadcast_to(np.array([138, 115, 82.]), c.shape), f.mask * .8), np.broadcast_to(np.array([184, 52, 70.]), c.shape), seal.mask)
    return picture(c, (i.mask > .4).astype(float))


@pic
def chip():
    i = Ink(16, units=(16, 16)).poly([(3, 11.6), (5, 3.4), (11.6, 2.2), (13.6, 8.4), (9.4, 13.8)])
    return metal(i.mask, '8A84AA', 'CFCADF', 'FFFFFF', 'FFFFFF', r=1.4)


@pic
def ash():
    i = Ink(16, units=(16, 16)).blob([(3, 6), (7, 3), (12, 4.4), (13.4, 9), (9.6, 13), (4.6, 12)])
    n = soft_noise(16, 16, 3, 4)
    return picture(white(16, 16) * (.55 + .45 * n[..., None]), np.clip(i.mask * (n > .36), 0, 1))


@pic
def tally():
    i = Ink(16, units=(16, 16)).line([(6.4, 14.4), (9.4, 1.6)], 2.2)
    return picture(white(16, 16), i.mask)


@pic
def line_ruler():
    """A measuring tape: long marks at the ends and in the middle, a gold hair on each side."""
    w, h = 256, 16
    u, v = grid(w, h)
    i = Ink(w, h, units=(256, 16))
    for k in range(33):
        long = 12 if k % 16 == 0 else 9.5 if k % 8 == 0 else 7 if k % 4 == 0 else 4.4
        i.line([(k * 8, 0), (k * 8, long)], 1.5 if k % 8 else 2.4)
    rim = (np.exp(-((v - .04) / .05) ** 2) + np.exp(-((v - .96) / .05) ** 2)) * .9
    return picture(white(h, w), np.clip(i.mask * 1.1 + rim + .16, 0, 1))


@pic
def line_pencil():
    """A pencil went along here three times, never quite on the same way; its lines are thin at both ends."""
    w, h = 128, 32
    u, v = grid(w, h)
    n = soft_noise(w, h, 9, 3)
    m = np.zeros((h, w))
    for at, k, wide, a, b in ((.36, .5, .05, .0, .9), (.55, .8, .06, .08, 1.0), (.7, .6, .035, .2, .8)):
        ends = np.clip((u - a) / .12, 0, 1) * np.clip((b - u) / .12, 0, 1)
        m = np.maximum(m, np.exp(-((v - at - .1 * np.sin(u * math.tau * k + at * 9)) / wide) ** 2) * ends)
    return picture(white(h, w), np.clip(m * (.7 + n * .5), 0, 1))


def main(assets):
    out = []
    os.makedirs(os.path.join(assets, FOLDER), exist_ok=True)
    for name, fn in PICS.items():
        path = os.path.join(assets, FOLDER, name + '.png')
        fn().save(path)
        out.append(path)
    return out
