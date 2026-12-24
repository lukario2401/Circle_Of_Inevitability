"""Under the ground and under the sea: keys 5 and 6 of the Tail Devourer.

    fin             the fin that runs through the ground before the Devouring Breach, 1.7 blocks tall (5 frames of sway)
    wake            the furrow beside the fin, both sides thrown up; its tip at 8,0,8
    whirl_0 .. _4   the maelstrom: five funnels of turning ground or water, one in the other, 16 blocks wide together. Turn each at its own speed with .spin()
    whirl_foam      the white lines of foam on it
    whirl_teeth     a ring of teeth that leans inward, 6 blocks wide: put several of different size into the funnel
    crown           ground thrown up in a crown where something breaks through (3 frames: 0 low .. 2 high and leaning out)
    neck_piece      half a block of plain neck, for a neck that shoots out of the shoulders; pivot = its front end
    gullet          a tunnel of teeth, seen from inside: the way down
"""
import math

import numpy as np

import skins  # noqa: F401
from beasts import higher, snake, along
from kit import Thing, frames, lid, named, rib, unit

V = np.array
TAU = math.tau

ROUND = 4


@higher
def fin():
    def build(m, f):
        a = TAU * f / ROUND
        for e in (-1, 1):                                              # its two sides; the plate cuts out its shape
            def at(r, c, e=e):
                t = 1 - r
                return V((2.8 * math.sin(a - t * 1.6 - (c if e > 0 else 1 - c) * .8) * t ** 1.2 + e * (.9 - .7 * t), -4 + 31 * t, (-13 + 32 * (c if e > 0 else 1 - c)) + 6 * t))
            m.flap(f'sail{e}', rib(5, 5, at), lambda r, c, e=e: ('@sea_fin', c / 4, r / 4, (c + 1) / 4, (r + 1) / 4) if e > 0 else ('@sea_fin', 1 - c / 4, r / 4, 1 - (c + 1) / 4, (r + 1) / 4), flip=False)
        for i, z in enumerate((14, 21, 27)):                           # the ridge of its back breaks the ground behind it
            m.fang(f'ridge{i}', (1.2 * math.sin(a - 1 - i * .7), -2, z), (0, 1, .7), 10 - 2.4 * i, 5 - i, '@spine', (0, 0, 2), 2, thick=.32)
    return frames('the fin of what swims under the ground, 1.6 blocks tall. 0 .. 3 one round of its sway, 4 = 0', ROUND + 1, build)


def _wave(m, name, e, look):
    n = 9
    grid = []
    for r, (out, y) in enumerate(((3, 0), (6.5, 8), (12.5, 10.5), (18, 6))):
        grid.append([V((e * out * (.12 + .88 * (c / (n - 1)) ** .8), y * math.sin(math.pi * min(1, .1 + c / (n - 1) * .95)) ** .8 * (1 - .35 * c / (n - 1)), -6 + 52 * c / (n - 1))) for c in range(n)])
    m.flap(name, grid, look, back=True, flip=e > 0)


@higher
def wake():
    m = Thing('the wave the fin throws up on both sides: white, tint it like the ground. Its tip at 8,0,8, it runs back 3 blocks. .seeThrough()')
    for e in (-1, 1):
        _wave(m, f'side{e}', e, '@swell')
    return m


FUNNEL = [(8.0, .02), (6.6, -.12), (5.2, -.45), (3.9, -1.0), (2.8, -1.9), (2.0, -3.1)]        # radius, height, in blocks


def _whirl(i):
    """A ring of the funnel. The rows are lifted out of the ground: nothing is dug, the picture only seems to go down."""
    def make():
        (r0, _), (r1, _) = FUNNEL[i], FUNNEL[i + 1]
        lift = 2.4 - i * .36                                           # pixels: the outer ring lies highest
        m = Thing(f'ring {i} of the maelstrom, {2 * r0:g} blocks wide. White: tint it like what it turns in. .seeThrough().spin(...)')
        n = 24
        grid = [[V((-math.sin(TAU * s / n) * r * 16, lift - 2.2 * k * k, -math.cos(TAU * s / n) * r * 16)) for s in range(n)] for r, k in ((r0, 0), ((r0 + r1) / 2, .5), (r1 * .88, 1))]
        m.skin('ring', grid, lambda r, c: ('@whirl', c * 2 % n / n, i / 5 + r / 10, (c * 2 % n + 2) / n, i / 5 + (r + 1) / 10), lap=1.05, lap_h=1.03, flip=True)
        return m
    return make


for i_ in range(5):
    named(f'whirl_{i_}', _whirl(i_), higher)


@higher
def whirl_foam():
    m = Thing('foam in spirals on the maelstrom, 16 blocks wide. White. .unshaded().seeThrough().spin(...)')
    m.panel('foam', (0, 2.9, 0), (0, 0, -1), (0, 1, 0), 256, 256, '@foam')
    return m


@higher
def whirl_teeth():
    m = Thing('teeth out of the ground in a ring that leans inward, 6 blocks wide, about 1.3 tall')
    rnd = np.random.RandomState(17)
    for i in range(26):
        a = TAU * (i + rnd.rand() * .3) / 26
        out = V((math.sin(a), 0, math.cos(a)))
        long = (17 if i % 2 else 23) * (.85 + .3 * rnd.rand())
        m.fang(f'tooth{i}', out * (47 + 3 * rnd.rand()) + V((0, -3, 0)), V((0, 1, 0)) - out * .62, long, 7.4 * (.85 + .3 * rnd.rand()), ('@fang', '@fang_old')[i % 5 == 0], -out * long * .3, 3, spin=math.degrees(a))
    return m


@higher
def crown():
    def build(m, f):
        k = (.35, .8, 1.0)[f]
        rnd = np.random.RandomState(23)
        for ring, (r, many, long, lean) in enumerate(((30, 18, 46, .30), (19, 13, 62, .12), (39, 20, 26, .75))):
            for i in range(many):
                a = TAU * (i + rnd.rand() * .6) / many
                out = V((math.sin(a), 0, math.cos(a)))
                q = .7 + .6 * rnd.rand()
                m.fang(f'jet{ring}_{i}', out * r * (.75 + .35 * k) + V((0, -3, 0)), V((0, 1, 0)) + out * lean * (.4 + k), long * q * k, 15 * q, '@jet', out * long * .3 * k * (.6 + lean), 3, spin=math.degrees(a), thick=.18)
    return frames('ground or water thrown up in a crown, 5 blocks wide and 4 tall. White: tint it. .frames(3).smooth().seeThrough()', 3, build)


@higher
def neck_piece():
    m = Thing('half a block of neck, 1 block thick, its back up, lines on it. Pivot 8,0,8 = the middle of its front end')
    pts = [V((0, 0, z)) for z in (10.5, 7, 3.5, 0, -1.5)]
    fat = lambda t: (7.2, 7.6, 7.8, 7.4, 6.8)[int(round(t * 4))]
    p, rings, backs = snake(pts, fat, (0, 1, 0), 9)
    m.skin('neck', rings, lambda r, c: ('@neck_scales', c / 9, .06 + r * .06, (c + 1) / 9, .12 + r * .06), lap=1.06, lap_h=1.12)
    m.fang('spine', (0, 6.4, 3), (0, 1, .8), 8, 4.2, '@spine', (0, 0, 2), 2, thick=.32)
    lid(m, 'end', p[-1], 7.0, ('@neck_scales', .4, .1, .6, .2), (0, 0, 1), 9)
    lid(m, 'front', p[0], 6.6, 'void', (0, 0, -1), 9)
    return m


@higher
def gullet():
    """Round (0, 0, 0): it looks to the front, one goes in there."""
    m = Thing('a throat of darkness with rings of teeth in it, seen from the inside, 4 blocks wide at its mouth. Turn it by roll. Pivot 8,0,8 = the middle of its mouth')
    n = 16
    rows = [(33, 0), (29, 12), (23, 28), (16, 46), (8, 62)]
    on = lambda a, r, z: V((math.sin(TAU * a) * r, math.cos(TAU * a) * r, z))
    m.skin('walls', [[on(-s / n, r, z) for s in range(n)] for r, z in rows], '@vortex_in', lap=1.08, lap_h=1.08)
    m.panel('end', (0, 0, 60), (0, 1, 0), (0, 0, -1), 22, 22, '@maw_dark')
    for ring, (r, z, many, long) in enumerate(((33, 1, 18, 13), (28, 14, 14, 11), (22, 30, 11, 9), (15, 47, 8, 6))):
        for i in range(many):
            a = (i + .5 * ring) / many
            inward = -unit(on(a, 1, 0))
            m.fang(f't{ring}_{i}', on(a, r, z), inward + V((0, 0, .5)), long * (1 if i % 2 else .74), 5.4 - ring * .7, '@fang', inward * 2 + V((0, 0, 2)), 2, spin=math.degrees(-TAU * a))
    return m


def _scrap(seed):
    def make():
        m = Thing('a scrap torn out of somebody: an ability, for as long as it still can be bitten. White: tint it. .unshaded().seeThrough(). Pivot 8,8,8')
        rnd = np.random.RandomState(seed)
        bend = [V((3.2 * math.sin(i * 1.1 + seed), 0, 3.0 * math.cos(i * .9 + seed * 2))) for i in range(5)]
        grid = [[bend[r] + V((e * (4.4 - .5 * abs(r - 1.6)), 16 - r * 4.0 + rnd.rand(), e * 1.2 * math.sin(r + seed))) for e in (1, 0, -1)] for r in range(5)]
        m.flap('rag', grid, lambda r, c: ('@scrap', c / 2, r / 4, (c + 1) / 2, (r + 1) / 4), back=True)
        for i in range(3):
            p = V((8 * rnd.rand() - 4, 4 + 10 * rnd.rand(), 6 * rnd.rand() - 3))
            m.fang(f'mote{i}', p, rnd.rand(3) - .5, 2.4, 1.8, '@scrap', parts=1)
        return m
    return make


for i_ in range(3):
    named(f'scrap_{i_}', _scrap(i_ + 1), higher)
