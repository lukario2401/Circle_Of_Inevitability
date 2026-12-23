"""The particle pictures of the Second Law pathway: textures/particle/fx/second_law (white or grey: the effect tints them).
They need no registering: ParticleFx.of("fx/second_law/germ").
"""
import math
import os

import numpy as np

from textures import Ink, edge, flat, metal, ramp, picture, soft_noise, stack

FOLDER = 'textures/particle/fx/second_law'


def germ():
    i = Ink(16, units=(16, 16))
    i.oval(8, 8, 3.6)
    for k in range(8):
        a = math.tau * k / 8 + .2
        end = (8 + 6.3 * math.cos(a), 8 + 6.3 * math.sin(a))
        i.line([(8, 8), end], .9).dot(*end, 1.0)
    return metal(i.mask, '8A8A8A', 'C8C8C8', 'F0F0F0', 'FFFFFF', r=1)


def flake():
    """A curled bit of rust or skin."""
    i = Ink(16, units=(16, 16)).poly([(2.5, 8), (5.5, 3), (11, 2.4), (13.6, 6.6), (12, 12), (7, 13.6)])
    hole = Ink(16, units=(16, 16)).line([(4.6, 8.6), (8.4, 7), (11.6, 9)], .9)
    return stack(metal(i.mask, '6E6E6E', 'B4B4B4', 'E8E8E8', 'FFFFFF', r=1.2), flat(hole.mask * i.mask, '4A4A4A', .8))


def dust():
    y, x = np.mgrid[0:16, 0:16]
    r = np.hypot(x - 7.5, y - 7.5) / 8
    n = soft_noise(16, 16, 3, 4)
    return picture(ramp(n, 'B8B8B8', 'FFFFFF'), np.clip(1 - r - n * .35, 0, 1) * 1.4)


def scrap():
    i = Ink(16, units=(16, 16)).poly([(3, 3.4), (7, 2.4), (13, 4), (12, 8), (13.4, 12.6), (8, 13.4), (3.4, 12), (4.4, 7.6)])
    lines = Ink(16, units=(16, 16)).line([(5.6, 6), (10.6, 6.4)], .8).line([(5.8, 8.6), (9.6, 8.8)], .8).line([(5.4, 11), (10.6, 11.2)], .8)
    return stack(flat(i.mask, 'FFFFFF'), flat(lines.mask * i.mask, '6A6A6A', .9))


def drop():
    i = Ink(16, units=(16, 16)).drop(8, 2.2, 2.7)
    return metal(i.mask, '8C8C8C', 'D0D0D0', 'F4F4F4', 'FFFFFF', r=1.4)


def main(assets):
    folder, out = os.path.join(assets, FOLDER), []
    os.makedirs(folder, exist_ok=True)
    for fn in (germ, flake, dust, scrap, drop):
        out.append(os.path.join(folder, fn.__name__ + '.png'))
        fn().save(out[-1])
    return out
