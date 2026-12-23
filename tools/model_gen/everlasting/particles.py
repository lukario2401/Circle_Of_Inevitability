"""The particles and lines of the Everlasting pathway: textures/particle/fx/everlasting (white: the effect tints them; the
quick pictures of a gate's own metal are in its colours). They need no registering: ParticleFx.of("fx/everlasting/petal"),
SlashFx.arc("fx/everlasting/line_script").

    ring, glyph_0 .. glyph_7, mote, petal, note, wing, ink_dot      by themselves
    gate_ID                                                          a spark of each gate: what falls off its metal
    line_script, line_sound, line_ink, line_thunder, line_quick      along a line or an arc: x runs along it
"""
import math
import os

import numpy as np

from emblems import GATES, glyph, script
from textures import Ink, _polar, _rim, blur, edge, flat, grid, metal, mix, picture, ramp, soft_noise, stack

FOLDER = 'textures/particle/fx/everlasting'
PICS = {}


def pic(fn):
    PICS[fn.__name__] = fn
    return fn


def white(h, w):
    return np.full((h, w, 3), 255.)


@pic
def ring():
    r, _ = _polar(32)
    return picture(white(32, 32), np.clip(_rim(r, .86, .11) + _rim(r, .6, .08) * .45, 0, 1))


for _n, _w in enumerate((1, 3, 5, 8, 10, 13, 14, 15)):
    def _glyph(w=_w):
        i = glyph(Ink(16, units=(16, 16)), w, 8, 8, 1.36, 1.7)
        return picture(white(16, 16), np.clip(i.mask * 1.15 + blur(i.mask, 1.3) * .35, 0, 1))
    _glyph.__name__ = f'glyph_{_n}'
    pic(_glyph)


@pic
def mote():
    r, _ = _polar(16)
    return picture(white(16, 16), np.clip(np.exp(-(r / .3) ** 2) + np.exp(-(r / .55) ** 2) * .4, 0, 1))


@pic
def petal():
    i = Ink(16, units=(16, 16)).blob([(9.4, 1.2), (12.6, 4), (13, 8.4), (9.4, 13), (5.4, 15), (4.4, 12.4), (3.6, 7.6), (5.6, 3)])
    vein = Ink(16, units=(16, 16)).curve([(5.6, 13.4), (8, 9.4), (9.2, 4.4)], .8)
    return stack(metal(i.mask, 'C8A8B4', 'EED6DE', 'FFFFFF', 'FFFFFF', r=1.4), flat(vein.mask * i.mask, 'C89AAA', .7))


@pic
def note():
    i = Ink(16, units=(16, 16)).note(5.4, 12.4, 1.7, True, 6.2)
    return metal(i.mask, '9FB4BC', 'DCEBF0', 'FFFFFF', 'FFFFFF', r=1)


@pic
def wing():
    i = Ink(16, units=(16, 16))
    for k, (a, l) in enumerate(((20, 14), (44, 12.4), (68, 9.6))):
        q = math.radians(a)
        tip = (2.6 + l * math.cos(q), 13.2 - l * math.sin(q))
        i.line([(2.6, 13.2), tip], lambda t: 1 + 2.5 * math.sin(math.pi * min(1, t * .9 + .1)))
    return metal(i.mask, '8FA8B2', 'D3E6EC', 'FFFFFF', 'FFFFFF', r=1)


@pic
def ink_dot():
    i = Ink(16, units=(16, 16)).blob([(8, 2.4), (12.4, 4), (13.4, 8.6), (10, 13.2), (5.4, 12.6), (2.8, 8), (4.4, 4)]).dot(14, 13.4, 1).dot(1.8, 3.4, .8)
    return picture(white(16, 16), i.mask)


def _spark(gate, draw):
    g = GATES[gate]

    def made():
        i = Ink(16, units=(16, 16))
        draw(i)
        return metal(i.mask, g.deep, g.mid, g.light, g.shine, r=1)
    made.__name__ = 'gate_' + gate
    pic(made)


_spark('lead', lambda i: i.drop(8, 1.6, 2.9))
_spark('tin', lambda i: i.blob([(9.4, 1.2), (12.6, 4), (13, 8.4), (9.4, 13), (5.4, 15), (4.4, 12.4), (3.6, 7.6), (5.6, 3)]))
_spark('bronze', lambda i: i.poly([(9.6, .8), (3.8, 8.6), (7.4, 8.6), (5.2, 15.4), (12.4, 6.4), (8.8, 6.4), (12, .8)]))
_spark('iron', lambda i: i.oval(6, 9.6, 4.2).oval(12, 4.8, 2.2).dot(13.4, 11.6, 1.2))
_spark('mixed', lambda i: i.poly([(2, 13.6), (5.4, 4.6), (14.6, 1.6), (9.6, 7), (10.8, 11.8)]))
_spark('silver', lambda i: i.poly([(8, .6), (9.6, 6.4), (15.4, 8), (9.6, 9.6), (8, 15.4), (6.4, 9.6), (.6, 8), (6.4, 6.4)]))


@pic
def gate_gold():
    r, a = _polar(16)
    rays = (.5 + .5 * np.cos(a * 4)) ** 3
    return picture(ramp(1.2 - r, 'F2C14A', 'FFE08A', 'FFFFFF'), np.clip(np.exp(-(r / .28) ** 2) + rays * np.clip(1 - r, 0, 1) * 1.1, 0, 1))


@pic
def gate_formless():
    """A crack with nothing behind it."""
    i = Ink(16, units=(16, 16)).poly([(5, 14.4), (5, 6), (8, 2), (11, 6), (11, 14.4)])
    return stack(edge((i.mask > .4).astype(float), 'F4F0FF', 1, 1), flat(i.mask, '0B0914'))


# ------------------------------------------------------------------ along a line

@pic
def line_script():
    """A line of writing 16 times as long as it is broad, between two hairs."""
    i = script(Ink(256, 16, units=(256, 16)), 6, 8, 244, 1.2, 7, 1.6)
    _, v = grid(256, 16)
    return picture(white(16, 256), np.clip(i.mask * 1.1 + blur(i.mask, 1.2) * .35 + (np.exp(-((v - .035) / .05) ** 2) + np.exp(-((v - .965) / .05) ** 2)) * .8, 0, 1))


@pic
def line_words():
    """The same without hairs, bolder: for lines of light and for ink."""
    i = script(Ink(256, 16, units=(256, 16)), 6, 8, 244, 1.42, 19, 1.7)
    return picture(white(16, 256), np.clip(i.mask * 1.15 + blur(i.mask, 1.4) * .3, 0, 1))


@pic
def line_sound():
    """A front of sound: a strong edge outside (below), thinner ones follow it."""
    u, v = grid(128, 16)
    w = .035 * np.sin(u * math.tau * 5) + .02 * np.sin(u * math.tau * 9 + 1)
    m = np.exp(-((v + w - .84) / .075) ** 2) + np.exp(-((v + w * 1.5 - .55) / .05) ** 2) * .6 + np.exp(-((v - w - .3) / .045) ** 2) * .3
    body = np.clip((v - .1) / .75, 0, 1) ** 2 * (v < .9) * .3
    return picture(white(16, 128), np.clip(m + body, 0, 1))


@pic
def line_ink():
    """One stroke of a broad brush, dry at its end."""
    w, h = 128, 24
    u, v = grid(w, h)
    half = (.42 * np.sin(np.clip(u * 1.1 + .06, 0, 1) * math.pi) ** .55) * (.82 + .3 * soft_noise(w, h, 14, 3))
    hairs = soft_noise(w * 1, h, 1.6, 5)
    n = np.repeat(hairs[:, :1] * 0 + soft_noise(8, h, 1.3, 9)[:, :1], w, 1)
    dry = np.clip((u - .55) * 2.2, 0, 1) * n * 1.25
    m = np.clip((half - np.abs(v - .5)) * 14, 0, 1) * (1 - np.clip(dry - .28, 0, 1) * 1.7)
    return picture(white(h, w), np.clip(m, 0, 1))


@pic
def line_thunder():
    w, h = 128, 24
    i, rnd = Ink(w, h, units=(w, h)), np.random.RandomState(5)
    pts = [(x, 12 + (0 if x in (0, 128) else (rnd.rand() - .5) * 17)) for x in range(0, 129, 9)]
    i.line(pts, 2.4)
    for k in (2, 5, 8, 11):
        i.line([pts[k], (pts[k][0] + 8, pts[k][1] + (7 if k % 2 else -7))], 1.2)
    return picture(white(h, w), np.clip(i.mask + blur(i.mask, 2.4) * .8, 0, 1))


@pic
def line_quick():
    """Quicksilver at speed: long drops, drawn thin behind."""
    w, h = 128, 24
    i = Ink(w, h, units=(w, h))
    for x0, x1, y, r in ((2, 124, 12, 5), (18, 96, 5, 2.4), (30, 112, 19, 2.8), (4, 40, 16.6, 1.6)):
        i.line([(x0 + (x1 - x0) * t, y + math.sin(t * 5 + y) * 1.2) for t in np.linspace(0, 1, 14)], lambda t: .4 + r * t ** 1.6)
        i.oval(x1, y + math.sin(5 + y) * 1.2, r * .7)
    return picture(white(h, w), np.clip(i.mask + blur(i.mask, 1.6) * .25, 0, 1))


def main(assets):
    folder, out = os.path.join(assets, FOLDER), []
    os.makedirs(folder, exist_ok=True)
    for name, fn in PICS.items():
        out.append(os.path.join(folder, name + '.png'))
        fn().save(out[-1])
    return out


if __name__ == '__main__':
    import sys
    print(len(main(sys.argv[1])), 'files')
