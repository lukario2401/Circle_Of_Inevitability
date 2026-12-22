"""The materials every Blade Of Fate model shares: 32 x 32 pixels each, 2 texture pixels per model pixel.

To add one: a function under @material that takes a seed and returns a 32 x 32 RGBA image; then name it on a box.
"""
import math

import numpy as np

from art import (BRIGHT, CUT, DARK, LINEN, RIVER, SILVER, STEEL, picture, ramp, soft_noise)
from kit import CELL, material

V, U = (np.mgrid[0:CELL, 0:CELL] + .5) / CELL


def noise(scale, seed):
    return soft_noise(CELL, CELL, scale, seed)


def solid(t, *colors, alpha=1.0):
    return picture(ramp(t, *colors), np.broadcast_to(alpha, t.shape).astype(float))


@material
def silver(seed):
    """Moonlit silver, brushed."""
    return solid(.55 + (noise(9, seed) - .5) * .5 + (noise(2, seed + 1) - .5) * .18, STEEL, 'BCCBDF', SILVER, BRIGHT)


@material
def silver_dark(seed):
    return solid(noise(7, seed) * .8, '3A435A', '66769A', '9DB0CC')


@material
def light(seed):
    """A thread of fate: nearly white."""
    return solid(.6 + noise(6, seed) * .4, 'C4D4E8', BRIGHT)


@material
def light_soft(seed):
    """The same, half gone."""
    return solid(noise(6, seed), 'B4C8E2', SILVER, alpha=.55)


@material
def light_faint(seed):
    return solid(noise(6, seed), RIVER, SILVER, alpha=.24)


@material
def river(seed):
    return solid(noise(5, seed), '4F7196', RIVER, 'CFE2F4', alpha=.9)


@material
def cut(seed):
    """Muted red: only ever a cut."""
    return solid(noise(5, seed), '7E2432', CUT, 'D86A76')


@material
def night(seed):
    return solid(noise(6, seed), '0E1018', DARK, '2C3142')


@material
def ebony(seed):
    """The fingerboard: black with a cold shine along it."""
    t = noise(6, seed) * .35 + np.exp(-((U - .3) / .16) ** 2) * .4
    return solid(t, '101118', '262A38', '5A657E')


@material
def maple(seed):
    """The violin's ribs and scroll: flamed wood under old varnish."""
    flame = .5 + .5 * np.sin((U * 5.5 + noise(9, seed) * 1.1) * math.tau)
    return solid(flame * .42 + noise(3, seed) * .25 + (1 - V) * .2, '45230F', '7A4A2A', 'A5693A', 'C98F55')


@material
def maple_dark(seed):
    return solid(noise(5, seed) * .7 + (1 - V) * .2, '2E170C', '55301A', '7A4A2A')


@material
def hair(seed):
    """Horsehair: white, very fine, along the box' height."""
    rnd = np.random.RandomState(seed).rand(1, CELL)
    return solid(np.repeat(rnd, CELL, 0) * .7 + .3, 'B9C2D0', LINEN, 'FFFFFF')


@material
def linen(seed):
    """White cloth: a weave with soft folds."""
    y, x = np.mgrid[0:CELL, 0:CELL]
    weave = ((x + y) % 2) * .1 + (y % 4 == 0) * -.08
    fold = .5 + .5 * np.sin(V * 11 + noise(12, seed) * 4)
    return solid(.35 + fold * .35 + weave + noise(5, seed) * .2, '9FA6B4', 'D9DAD9', LINEN, 'FFFFFF')


@material
def linen_end(seed):
    """The cloth's end: it frays toward the bottom."""
    img = np.asarray(linen(seed), float).copy()
    rnd = np.random.RandomState(seed).rand(1, CELL)
    img[..., 3] *= (V < .72 + rnd * .28)
    return picture(img[..., :3], img[..., 3] / 255)


@material
def paper(seed):
    return solid(.5 + noise(7, seed) * .4 + (noise(2, seed) - .5) * .12, 'C9C6BC', LINEN, 'FFFFFF')


@material
def ghost(seed):
    """A figure made of its own edge: clear inside, bright at the rim."""
    rim = np.maximum(np.abs(U - .5), np.abs(V - .5)) * 2
    return picture(ramp(rim, RIVER, SILVER, BRIGHT), .13 + .2 * noise(6, seed) + np.clip(rim - .72, 0, 1) * 1.6)


@material
def glass(seed):
    streak = np.exp(-((U + V * .6 - .6) / .08) ** 2) + .6 * np.exp(-((U + V * .6 - .9) / .04) ** 2)
    return picture(ramp(streak, '30405C', SILVER), .5 + streak * .4)

