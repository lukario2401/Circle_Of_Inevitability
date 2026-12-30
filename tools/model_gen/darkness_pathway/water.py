"""Shelf 'water': the Tide. Black water with a crimson edge that climbs up on bodies, lies on the ground and comes in waves.

What is worn on a body is built round a person of 1.8 blocks and grows with whoever wears it.
"""
import math

import numpy as np

from common import crescent, drops, pool, rays, scatter, shore, splash, water_arm
from kit import TAU, Thing, V, add, ball, ease, frames, lathe, lerp, lid, place, polar, shelf, through, unit

water = shelf('water')

# how wide the water stands round a person, from the ground up: (height, half width, half depth)
ROUND = ((0, 15.0, 13.0), (1.2, 12.0, 9.6), (4, 10.4, 7.6), (9, 10.2, 7.0), (14, 10.8, 7.2), (20, 10.6, 6.9), (23.6, 9.4, 6.4), (25.4, 7.0, 6.2), (29, 6.4, 6.2), (33.5, 5.0, 4.8))
LEVELS = (('feet', 2.6, 'the feet: no sprinting, no jumping'), ('knees', 8.4, 'the knees: slower'), ('hands', 14.6, 'the hands: no shield, weaker blows'),
          ('mouth', 26.2, 'the mouth: no voice'), ('eyes', 30.4, 'the eyes: one breath more and they are under'))


def around_body(h, f, rows=6, grow=0.0):
    """The rows of the water when it stands h high."""
    ys = np.linspace(h, 0, rows) if h < 6 else V([h, *np.linspace(h * .82, 3.2, rows - 3), 1.2, 0])
    y0 = [r[0] for r in ROUND]
    return [(float(y), float(np.interp(y, y0, [r[1] for r in ROUND])) + grow, float(np.interp(y, y0, [r[2] for r in ROUND])) + grow) for y in ys]


def climbing(m, name, h, f, long=6.0, grow=0.0, seed=0):
    """Threads that run ahead of the water, up on the body."""
    y0 = [r[0] for r in ROUND]
    at = lambda y: (float(np.interp(y, y0, [r[1] for r in ROUND])) - .5 + grow, float(np.interp(y, y0, [r[2] for r in ROUND])) - .5 + grow)
    grid = [[V((math.sin(a) * at(y)[0], y, -math.cos(a) * at(y)[1])) for a in (i / 12 * TAU for i in range(12))] for y in (min(33, h + long), h + long * .3, h - 1)]
    m.skin(name, grid, '@trickle', lap=1.04, lap_h=1.02, back=True)
    rnd = np.random.RandomState(seed)
    for i in range(7):
        a = (i + rnd.rand() * .6) / 7 * TAU
        k = long * (.5 + .7 * rnd.rand()) * (1 + .22 * math.sin(f * TAU + i * 1.8))
        p = lambda y, more: V((math.sin(a) * (at(y)[0] + more), y, -math.cos(a) * (at(y)[1] + more)))
        q = [p(h - .8, .5), p(min(33, h + k * .3), .4), p(min(33.6, h + k * .66), .25), p(min(34, h + k), .1)]
        out = (math.sin(a), 0, -math.cos(a))
        for j, (w, l) in enumerate(((1.9, 'water'), (1.15, 'water_wet'), (.5, 'water_edge'))):
            m.slab(f'{name}a{i}{j}', q[j + 1], q[j], w, .7 - .16 * j, out, l, ext=.08)


for _i, (_name, _h, _says) in enumerate(LEVELS):
    def _level(h=_h, i=_i, says=_says):
        def build(m, f):
            t = f / 4
            rows = around_body(h, f, 4 if i == 0 else 6 if i < 3 else 8)
            pool(m, 'w', rows, t, 14, wave=.045, high=.35 if i else .5, rim=.6, seed=i)
            climbing(m, 'c', h, t, 5.5 if i < 3 else 3.6, seed=i)
            shore(m, 's', [V((math.sin(a) * 15.2 * (1 + .05 * math.sin(3 * a + t * TAU)), .25, -math.cos(a) * 13.2 * (1 + .05 * math.sin(3 * a + t * TAU)))) for a in (q / 18 * TAU for q in range(18))], .7, 'water_rim', .4)
        return frames('black water that stands at ' + says, 4, build)
    add(water, 'tide_' + _name, _level, f'Black water that stands at {_says}. Worn; its frames glide in a ring.')


@water
def tide_rises():
    """The water climbs a step: a ring of it runs up the body and falls back into itself. Worn, frames 0 to 7."""
    def build(m, f):
        t = f / 7
        y = 2 + 24 * ease(0, .8, t)
        k = math.sin(math.pi * min(1, .1 + t * .9))
        for q in range(2):
            h = max(.5, y - q * 5)
            rx, rz = [float(np.interp(h, [r[0] for r in ROUND], [r[j] for r in ROUND])) + 1.4 for j in (1, 2)]
            pts = [V((math.sin(a) * rx, h + math.sin(a * 3 + t * 4 + q) * 1.1, -math.cos(a) * rz)) for a in (i / 16 * TAU for i in range(16))]
            for i in range(16):
                m.slab(f'w{q}{i}', pts[i], pts[(i + 1) % 16], (2.6 - q) * k + .1, 1.0 * k + .05, unit(pts[i] * (1, 0, 1)), 'water', ext=.2)
            shore(m, f'r{q}', [p + V((0, 1.3 * k, 0)) for p in pts], .55 * k + .05)
        for i in range(8):
            a = i / 8
            rx, rz = 11, 8.4
            p = polar(a, 1) * (rx, 0, rz)
            m.slab(f'u{i}', p + V((0, y + 3 * k, 0)), p + V((0, max(0, y - 6), 0)), 1.1 * k + .05, .7, p, 'water')
    return frames('the water climbs', 8, build)


@water
def tide_falls():
    """The water runs off a body: in light, after milk. Worn, frames 0 to 6."""
    def build(m, f):
        t = f / 6
        rnd = np.random.RandomState(5)
        for i in range(22):
            a, y0, late = rnd.rand(), 8 + 22 * rnd.rand(), rnd.rand() * .3
            q = ease(late, late + .7, t)
            rx, rz = [float(np.interp(y0 * (1 - q), [r[0] for r in ROUND], [r[j] for r in ROUND])) for j in (1, 2)]
            p = polar(a, 1) * (rx, 0, rz) + V((0, y0 * (1 - q), 0))
            long = 4.4 * (1 - q) + .3
            m.slab(f'd{i}', p + V((0, long, 0)), p, 1.0, .6, polar(a, 1), 'water')
            m.stud(f'e{i}', tuple(p), .6, 'water_edge' if i % 3 == 0 else 'water')
        k = math.sin(math.pi * min(1, .25 + t * .75))
        pts = [polar(i / 16, 10 + 5 * t, .2) for i in range(16)]
        for i in range(16):
            m.slab(f'p{i}', pts[i], pts[(i + 1) % 16], 5 * k + .1, .3, (0, 1, 0), 'water_thin', ext=.6)
        shore(m, 'pr', [p * (1.16, 1, 1.16) for p in pts], .5 * k + .05)
    return frames('the water runs off', 7, build)


# ------------------------------------------------------------------ under

@water
def under():
    """Somebody is under: the water has closed over them, a black drop that breathes, their face pressed against it from inside, crimson light on its top. Worn, frames glide."""
    def build(m, f):
        t = f / 4
        b = .35 * math.sin(t * TAU)
        rows = [(41.5 + b, .7, .7), (38.6 + b, 2.8, 2.7), (34.4, 6.2 + b, 5.9 + b), (27, 10.0 + b, 8.6 + b), (17, 12.4 + b, 10.0 + b), (8, 12.0, 9.8), (3, 10.6, 8.8), (1, 12.6, 10.6), (0, 16.4, 14.4)]
        pool(m, 'w', rows, t, 14, wave=.03, high=0, rim=0, top=None)
        m.slab('l', (0, 44.5 + b, 0), (0, 41 + b, 0), .8, .8, (0, 0, -1), 'water_edge')
        shore(m, 's', [V((math.sin(a) * 16.6 * (1 + .04 * math.sin(3 * a + t * TAU)), .3, -math.cos(a) * 14.6 * (1 + .04 * math.sin(3 * a + t * TAU)))) for a in (q / 18 * TAU for q in range(18))], .8)
        for i in range(3):                                             # rings that go down over it
            q = (i / 3 + t / 3) % 1
            y = 38 - 34 * q
            rx, rz = np.interp(y, [r[0] for r in rows[::-1]], [r[1] for r in rows[::-1]]) + .35, np.interp(y, [r[0] for r in rows[::-1]], [r[2] for r in rows[::-1]]) + .35
            shore(m, f'g{i}', [V((math.sin(a) * rx, y, -math.cos(a) * rz)) for a in (q_ / 16 * TAU for q_ in range(16))], .1 + .34 * math.sin(math.pi * q), 'crimson')
        # a face and two hands from within
        ball(m, 'f', (0, 27, -6.4), 3.6, 'water_face', 8, 5, tall=1.2)
        for s in (-1, 1):
            m.brick(f'e{s}', (s * 1.5 - .8, 27.0, -10.3), (s * 1.5 + .8, 28.0, -9.2), 'void')
            m.fist(f'h{s}', (s * 5.2, 14.6, -9.4), (s * .12, 1, .05), (0, 0, -1), 6.6 + .3 * math.sin(t * TAU + s), 'water_face', .08, 1.2, s, None)
        m.brick('m', (-1.0, 24.0, -10.0), (1.0, 25.5 + b * .6, -9.0), 'void')
    return frames('somebody is under', 4, build)


@water
def under_closes():
    """The water shuts over somebody's head: waves rise all round and fall together. Worn, frames 0 to 7; from 5 on nothing of them can be seen."""
    def build(m, f):
        t = f / 7
        up, shut = ease(0, .6, t), ease(.4, 1, t)
        rows = [(37.5, 1.4, 1.4), (32, 7.4, 7.0), (24, 10.8, 8.6), (14, 11.6, 9.0), (5, 12.2, 9.8), (0, 16.4, 14.4)]
        grid = []
        for q, (y, rx, rz) in enumerate(rows):
            row = []
            for i in range(14):
                a = i / 14 * TAU
                wild = 1 + .2 * math.sin(3 * a + 1) * (1 - shut)
                yy = y * max(.06, min(1, up * wild))
                k = lerp(1.3, 1.0, shut) if q < 3 else 1
                rrx = lerp(float(np.interp(yy, [r[0] for r in ROUND], [r[1] for r in ROUND])) + 3, rx, shut if q < 2 else 1)
                rrz = lerp(float(np.interp(yy, [r[0] for r in ROUND], [r[2] for r in ROUND])) + 3, rz, shut if q < 2 else 1)
                row.append(V((math.sin(a) * rrx * k, yy, -math.cos(a) * rrz * k)))
            grid.append(row)
        m.skin('w', grid, '@water_side', lap=1.06, lap_h=1.05, back='water', flip=True)
        shore(m, 'r', grid[0], .9 * (1 - shut) + .25)
        lid(m, 'l', (0, 37.6 * up, 0), 1.6 * shut + .05, 'water', segs=8)
        shore(m, 's', [polar(i / 16, 16.6, .3) * (1, 1, .88) for i in range(16)], .8)
        drops(m, 'd', 12, (13, 5, 11), (0, 34 * up, 0), seed=3, fall=16 * shut)
    return frames('the water closes over somebody', 8, build)


@water
def under_opens():
    """They come up again: the drop bursts and falls. Worn, frames 0 to 6."""
    def build(m, f):
        t = f / 6
        for i in range(14):
            a = i / 14
            d = polar(a, 1) * (1, 1, .84)
            q = ease(0, 1, t)
            r0, r1 = 10 + 7 * q, 12 + 13 * q
            y1 = 34 * (1 - q) ** 1.2 * (.75 + .4 * math.sin(i * 2.7)) + .5
            m.slab(f'a{i}', d * lerp(r0, r1, .4) + V((0, y1 * .6 + 2 * q, 0)), d * r0, 5.0 * (1 - .4 * q), .9, d, 'water')
            m.slab(f'b{i}', d * r1 * (.75 + .25 * q) + V((0, y1, 0)), d * lerp(r0, r1, .4) + V((0, y1 * .6 + 2 * q, 0)), 3.2 * (1 - .4 * q), .7, d, 'water_wet')
            m.stud(f'c{i}', tuple(d * r1 * (.75 + .25 * q) + V((0, y1 + .5, 0))), .8 * (1 - .5 * q), 'water_edge')
        drops(m, 'd', 20, (12, 6, 10), (0, 26, 0), seed=9, fall=26 * t * t, size=(.4, 1.1))
        shore(m, 's', [polar(i / 18, 15 + 6 * t, .25) for i in range(18)], 1.2 * (1 - t) + .15)
    return frames('they come up again', 7, build)


@water
def melt():
    """Whoever is not woken melts: the shape sinks together and only a pool is left. As big as a person, frames 0 to 9."""
    def build(m, f):
        t = f / 9
        q = ease(.05, .95, t)
        k = 1 - q
        lean = math.sin(t * 5) * 1.6 * k
        rows = [((lean, 32 * k + .8, -1.5 * q), 3.6 + 2 * q, 3.6 + 2 * q), ((lean * .9, 26 * k + .7, -1 * q), 3.0 + 5 * q, 2.8 + 5 * q), ((lean * .7, 23 * k + .65, 0), 7.6 + 3 * q, 3.8 + 6 * q),
                ((lean * .5, 14 * k + .5, 0), 6.4 + 6 * q, 3.8 + 8 * q), ((lean * .2, 6 * k + .4, 0), 6.0 + 9 * q, 4.2 + 11 * q), ((0, .15, 0), 7 + 13 * q, 5 + 13 * q)]
        grid = [[V((c[0] + math.sin(a) * rx * (1 + .07 * math.sin(3 * a + t * 6)), c[1], c[2] - math.cos(a) * rz * (1 + .07 * math.sin(4 * a - t * 5)))) for a in (i / 14 * TAU for i in range(14))] for c, rx, rz in rows]
        m.skin('b', grid, '@water_side', lap=1.06, lap_h=1.06, flip=True)
        lid(m, 'l', (lean, 32 * k + .8, -1.5 * q), 3.8 + 2 * q, 'water_wet', segs=8)
        shore(m, 'r', grid[-1], .5 + .5 * q)
        for s in (-1, 1):                                              # what were its arms
            a0, a1, a2 = V((lean * .7 + s * 7, 22 * k + .8, 0)), V((s * (9 + 4 * q), 15 * k + .6, -1)), V((s * (9.6 + 7 * q), 9 * k + .4, -2.4))
            m.limb(f'a{s}', [a0, a1, a2], 2.0, 1.3 + q, 'water_wet', 6, n=4)
        for i in range(10):
            a = i / 10 * TAU
            y = (26 - i * 2.2) * k
            p = V((math.sin(a) * (8 + 4 * q), y * (1 - ease(0, 1, t * 1.3 - .2)) + .4, -math.cos(a) * (5 + 6 * q)))
            m.slab(f'd{i}', p + V((0, 2.6 * k + .2, 0)), p, .9, .8, (0, 0, -1), 'water')
    return frames('somebody melts into the water', 10, build)


@water
def puddle():
    """What is left of them, and what the water leaves anywhere: a black pool with a crimson shore, 3 blocks wide."""
    m = Thing('a black pool with a crimson shore')
    m.flat('p', '@puddle', 48, .12)
    return m


# ------------------------------------------------------------------ Undertow

@water
def undertow():
    """The spot everybody is dragged to: water that turns and goes down, 6 blocks wide. Frames 0 opens to 5 wide open, then it turns by itself."""
    def build(m, f):
        t = ease(0, 1, f / 5)
        s = .25 + .75 * t
        m.flat('f', '@whirl', 104 * s, .16)
        for q in range(3):                                             # its walls stand up a little and lean into it
            r = (44 - q * 12) * s
            n = 18
            for i in range(n):
                a, b = i / n + q * .04 + t * .1, (i + 1) / n + q * .04 + t * .1
                h = (3.4 - q * .7) * t * (1 + .5 * math.sin(a * TAU * 3 + q * 2)) + .1
                p0, p1 = polar(a, r * (1 - .012 * i), .2), polar(b, r * (1 - .012 * (i + 1)), .2)
                m.slab(f'w{q}{i}', (p0 + p1) / 2 * (.94, 1, .94) + V((0, h, 0)), (p0 + p1) / 2, TAU * r / n * 1.1, .8, unit(p0 * (1, 0, 1)), 'water_wet')
                m.slab(f'e{q}{i}', p0 * (.94, 1, .94) + V((0, h, 0)), p1 * (.94, 1, .94) + V((0, h, 0)), .7, .9, (0, 1, 0), 'water_edge')
    return frames('the undertow opens', 6, build)


@water
def undertow_closes():
    """And the water shuts over the spot: walls of water strike together, then it boils. Frames 0 to 8; at 3 they meet, that is the blow."""
    def build(m, f):
        t = f / 8
        meet = ease(0, .4, t)
        after = ease(.4, 1, t)
        for i in range(16):
            a = i / 16
            d = polar(a, 1)
            r = 46 * (1 - meet) + 3 + 16 * after
            h = (22 + 12 * math.sin(i * 2.4)) * (.35 + .65 * meet) * (1 - .92 * after) + .4
            lean = 1 - .45 * meet
            m.slab(f'a{i}', d * r * lerp(1, lean, .5) + V((0, h * .55, 0)), d * r, 9 * (1 - .3 * meet) + 4 * after, 2.4, d, 'water_wet')
            m.slab(f'b{i}', d * r * lean + V((0, h, 0)), d * r * lerp(1, lean, .5) + V((0, h * .55, 0)), 6 * (1 - .3 * meet) + 2 * after, 1.6, d, 'water')
            m.slab(f'c{i}', d * r * lean * .97 + V((0, h + .8, 0)), d * r * lean + V((0, h - .6, 0)), 6 * (1 - .3 * meet) + 2 * after, 1.9, d, 'water_edge')
        up = math.sin(math.pi * ease(.3, 1, t))
        m.limb('j', [(0, 0, 0), (0, 14 * up + .3, 0), (1.5, 30 * up + .6, 0)], 7 * up + .2, 1.6 * up + .1, 'water_wet', 8, n=4)
        for i in range(9):
            a = i / 9 + .03
            p = polar(a, 4 + 18 * after, 6 + 26 * up * (.6 + .5 * math.sin(i * 1.7)))
            m.stud(f's{i}', tuple(p), 1.5 * up + .1, 'water_edge' if i % 3 == 0 else 'water')
        shore(m, 'g', [polar(i / 24, 50 * (1 - meet) + 6 + 24 * after, .3) for i in range(24)], 1.6 * (1 - after) + .2)
    return frames('the water shuts', 9, build)


@water
def undertow_rope():
    """The water in somebody pulls: a rope of it with a hand at its end, one block long to the front. Stretch it from the spot to whoever is dragged. Frames glide."""
    def build(m, f):
        t = f / 4
        wave = lambda z, p: V((math.sin(z * .5 + t * TAU + p) * 1.0, .4 + math.cos(z * .4 - t * TAU + p) * .7, -z))
        for i, r in enumerate((1.5, .9, .6)):
            pts = [wave(z, i * 2.1) * (1 + i * .5, 1, 1) for z in np.linspace(0, 16, 9)]
            m.limb(f'r{i}', pts, r, r * .8, 'water' if i else 'water_wet', 6, n=8, ends=False)
            if i:
                m.thread(f't{i}', [p + V((0, r * 1.05, 0)) for p in pts], .28, 'water_edge')
    return frames('a rope of water', 4, build)


@water
def undertow_hand():
    """A hand of black water that holds on to somebody's legs and pulls. Worn, frames 0 reaches, 1 and 2 hold, 3 pulls down."""
    def build(m, f):
        g = (.15, .55, .62, .78)[f]
        y = (15, 11, 10.6, 6)[f]
        for s in (-1, 1):
            pts = [(s * 14, -1, 9), (s * 13, y * .45, 3), (s * (10.5 - g * 3), y, -3.6)]
            water_arm(m, f'a{s}', pts, 3.0, 1.7, 'water_wet', 8.4, g, (-s * .75, -.15, -.6), (-s * .3, 0, 1), s, edge='water_edge')
        water_arm(m, 'b', [(0, -1, 14), (0, y * .8 + 3, 12), (0, y + 6, 6)], 3.2, 1.8, 'water_wet', 9, g, (0, .1, -1), (0, -.3, -1), 1, edge='water_edge')
        pts = [polar(i / 16, 14 + math.sin(i * 2 + f) * .8, .2) for i in range(16)]
        for i in range(16):
            m.slab(f'p{i}', pts[i], pts[(i + 1) % 16], 9, .3, (0, 1, 0), 'water', ext=.8)
        shore(m, 'q', [p * (1.32, 1, 1.32) for p in pts], .7)
    return frames('hands of water', 4, build)


@water
def undertow_spits():
    """Sequence 2: the water spits them out wherever you look: a black jet that bursts open at its top. Frames 0 to 6, 5 blocks high."""
    def build(m, f):
        t = f / 6
        up, gone = ease(0, .45, t), ease(.55, 1, t)
        h = 72 * up * (1 - gone * .85) + 1
        m.limb('j', [(0, 0, 0), (1.4, h * .35, .8), (-1.0, h * .7, -.6), (0, h, 0)], 7 - 3 * gone, 4.6 - 3 * gone, 'water_wet', 9, n=7)
        for i in range(12):
            a = i / 12
            d = polar(a, 1)
            open_ = ease(.3, .9, t)
            p0 = V((0, h, 0)) + d * 3
            p1 = p0 + d * 9 * open_ + V((0, 7 * up * (1 - gone), 0))
            p2 = p1 + d * 7 * open_ + V((0, -9 * open_ - 14 * gone, 0))
            m.slab(f'a{i}', p1, p0, 3.4, 1.2, d, 'water')
            m.slab(f'b{i}', p2, p1, 2.2, .9, d, 'water_wet')
            m.stud(f'c{i}', tuple(p2), .9, 'water_edge')
        splash(m, 's', (0, 0, 0), 10, 14, min(1, .15 + t * .85), 12, seed=4)
        shore(m, 'g', [polar(i / 20, 12 + 14 * t, .3) for i in range(20)], 1.3 * (1 - t) + .15)
    return frames('the water spits somebody out', 7, build)


# ------------------------------------------------------------------ the Night Domain

@water
def domain_calm():
    """The floor of the Night Domain while its water is calm: silver rings on black. 1 block from the middle to its shore (scale it by the radius)."""
    m = Thing('the calm water of a Night Domain')
    m.flat('f', '@floor_calm', 33, .1)
    return m


@water
def domain_black():
    """The same while the water is black: crimson lines that turn inward. 1 block from the middle to its shore."""
    m = Thing('the black water of a Night Domain')
    m.flat('f', '@floor_black', 33, .1)
    return m


@water
def domain_wall():
    """A piece of the Domain's edge, 4 blocks wide and 5 high, bent outward a little: night that stands like rain. Put as many in a ring as fit, front outward."""
    m = Thing('the edge of a Night Domain')
    for i in range(4):
        x0, x1 = 32 - 16 * i, 16 - 16 * i
        z = lambda x: (x / 32) ** 2 * 3
        mid, slope = (x0 + x1) / 2, (z(x1) - z(x0)) / (x1 - x0)
        for q, (look, off, k) in enumerate((('@night_wall', 0, 1.0), ('@night_wall', 3.4, .72))):
            u0 = (i / 4 + q * .13) % .75
            m.panel(f'w{q}{i}', (mid, 40 * k, z(mid) + off), (0, 1, 0), (slope, 0, -1), 16.3, 80 * k, (look, u0, 0, u0 + .25, 1), (look, u0 + .25, 0, u0, 1))
        m.panel(f'r{i}', (mid, 4.6, z(mid) - .5), (0, 1, 0), (slope, 0, -1), 16.3, 9.2, ('@night_rim', i / 4, 0, (i + 1) / 4, 1), ('@night_rim', (i + 1) / 4, 0, i / 4, 1))
    return m


@water
def domain_surge():
    """Darkness surges out of you like a tide: a ring of black water that runs outward, 1 block from the middle to its front. Frames 0 to 6: it stands up and falls."""
    def build(m, f):
        t = f / 6
        h = 5.4 * math.sin(math.pi * min(1, .12 + t * .8)) + .1
        n = 32
        for i in range(n):
            a = (i + .5) / n
            d = polar(a, 1)
            k = 1 + .2 * math.sin(a * TAU * 5 + f) + .1 * math.sin(a * TAU * 9 - f)
            w = TAU * 16 / n * 1.12
            m.slab(f'a{i}', d * 15.2 + V((0, h * .62 * k, 0)), d * 11.6, w, 1.0, d + V((0, 1, 0)), 'water_wet')
            m.slab(f'b{i}', d * 16.6 + V((0, h * k, 0)), d * 15.2 + V((0, h * .62 * k, 0)), w, .8, d, 'water')
            m.slab(f'c{i}', d * 17.0 + V((0, h * k * .72, 0)), d * 16.6 + V((0, h * k, 0)), w, .45, d, 'water_edge')
        for i in range(n):
            a, b = i / n, (i + 1) / n
            m.slab(f'g{i}', polar(a, 8, .15), polar(b, 8, .15), 8, .3, (0, 1, 0), 'water_thin', ext=.4)
    return frames('darkness surges out like a tide', 7, build)


@water
def domain_sink():
    """Sequence 3: you sink into your own Domain and rise elsewhere in it: rings of water that shut over your feet, body, head. Worn, frames 0 to 7 (backwards to rise)."""
    def build(m, f):
        t = f / 7
        for q in range(3):
            y = 36 * (1 - ease(q * .12, .66 + q * .12, t)) + .3
            r = 11 + 3 * math.sin(t * 3 + q)
            pts = [polar(i / 16 + q * .03, r * (1 + .06 * math.sin(i * 2 + f)), y) for i in range(16)]
            for i in range(16):
                m.slab(f'w{q}{i}', pts[i], pts[(i + 1) % 16], 4.5, .7, unit(pts[i] * (1, 0, 1)), 'water', ext=.4)
            shore(m, f'r{q}', [p + V((0, 2.2, 0)) for p in pts], .5)
        m.flat('f', '@puddle', 46 * (.4 + .6 * math.sin(math.pi * min(1, .2 + t * .7))), .14)
        splash(m, 's', (0, 0, 0), 12, 9, t, 12, seed=8)
    return frames('sinking into the dark', 8, build)


# ------------------------------------------------------------------ the waves of the Sword of Darkness

def wave_piece(m, name, x, w, h, f, seed=0, z=0.0, deep=13.0, curl=1.0):
    """One upright slice of a breaking wave that runs to the front: back, crest, the lip that hangs over, crimson along its edge."""
    k = 1 + .09 * math.sin(x * .09 + f * TAU + seed) + .04 * math.sin(x * .21 - f * TAU)
    h = h * k
    pts = [V((x, 0, z + deep)), V((x, h * .34, z + deep * .62)), V((x, h * .72, z + deep * .3)), V((x, h * .96, z)), V((x, h * 1.0, z - 4.4 * curl)), V((x, h * .84, z - 7.6 * curl)), V((x, h * .66, z - 8.8 * curl))]
    looks = ('water', 'water', 'water_wet', 'water_wet', 'water', 'water')
    for i in range(6):
        a, b = pts[i], pts[i + 1]
        n = unit(np.cross((1.0, 0, 0), b - a))
        m.slab(f'{name}{i}', b, a, w * 1.03, (2.4, 2.4, 2.2, 1.9, 1.4, .9)[i], n, looks[i], ext=.3)
    m.slab(name + 'e', pts[6] + V((0, -1.0, -.5)), pts[6], w * 1.03, 1.2, (0, 0, -1), 'water_edge', ext=.1)
    front = [V((x, 0, z + deep * .2)), V((x, h * .4, z + deep * .02)), V((x, h * .8, z - 1.4 * curl))]
    for i in range(2):                                                 # the hollow under the lip
        m.slab(f'{name}h{i}', front[i + 1], front[i], w * 1.03, .5, (0, 0, -1), ('@fall', 0, .5 - i * .5, 1, 1 - i * .5), ext=.2)
    return pts[6]


@water
def sword_wave():
    """The wave of the Sword of Darkness, 12 blocks wide and 4 high, that runs to the front. Let it move 24 blocks. Frames glide in a ring."""
    def build(m, f):
        t = f / 4
        n = 24
        for i in range(n):
            u = (i + .5) / n * 2 - 1
            x = u * 96
            h = 62 * (1 - abs(u) ** 3 * .62)
            tip = wave_piece(m, f'w{i}', x, 8, h, t, 0, z=abs(u) ** 2 * 20)
            for q in range(1):
                p = tip + V(((i % 2 - .5) * 4, -3 - 4 * ((t + i * .37 + q * .5) % 1), -2 - 3 * ((t + i * .37 + q * .5) % 1)))
                m.stud(f's{i}{q}', tuple(p), 1.0 - .5 * ((t + i * .37 + q * .5) % 1), 'water_edge')
        for s in (-1, 1):
            crescent(m, f'c{s}', (s * 40, 30, -13), 15, 5, 'crimson_thin', None, .5, up=(s, .2, 0), span=.4, n=8)
    return frames('a wave of pure darkness', 4, build)


@water
def sword_ring():
    """Sequence 0: the wave runs in every direction. A sixteenth of the ring, 3 blocks from the middle; the game puts sixteen of them round you and lets them run (each is played larger the farther it is). Frames glide."""
    def build(m, f):
        t = f / 4
        for i in range(4):
            a = (i - 1.5) / 64 * TAU
            with m.turned(place((0, 0, 0), y=math.degrees(-a))):
                wave_piece(m, f'w{i}', 0, 48 * TAU / 64 * 1.06, 26, t, i, z=-48, deep=9, curl=.7)
    return frames('a piece of the ring of darkness', 4, build)


# ------------------------------------------------------------------ small things

@water
def drip():
    """A heavy black drop that falls and bursts. Frames 0 to 6, from 2 blocks up."""
    def build(m, f):
        t = f / 6
        y = 32 * (1 - min(1, t / .6) ** 2)
        m.slab('a', (0, y + 3.4 * (1 - t), 0), (0, y, 0), .9, .9, (0, 0, -1), 'water')
        m.stud('b', (0, y + .4, 0), 1.0 if t < .6 else .1, 'water_wet')
        splash(m, 's', (0, 0, 0), 2.5, 5, max(0, (t - .55) / .45), 8, seed=2)
        m.ring_of('r', (0, .2, 0), .6 + 6 * max(0, t - .55) / .45, .2, .5, 'water_edge', 16)
    return frames('a black drop', 7, build)


@water
def ripple():
    """A ring that runs over the ground where water was touched: under a step, a blow, a word. Frames 0 to 5, up to 2 blocks wide."""
    def build(m, f):
        t = f / 5
        for q in range(2):
            r = 2 + 13 * max(0, t - q * .16)
            k = max(.05, 1 - t)
            m.ring_of(f'a{q}', (0, .25, 0), r, .3, 1.5 * k + .05, 'water', 20)
            m.ring_of(f'b{q}', (0, .35, 0), r + .8 * k, .25, .4 * k + .04, 'water_edge', 20)
    return frames('a ring on the water', 6, build)


@water
def splash_():
    """Water that is thrown up: where a Black Crescent hits, where a light went out over water. Frames 0 to 6."""
    def build(m, f):
        t = f / 6
        splash(m, 's', (0, 0, 0), 6, 15, t, 13, seed=6)
        splash(m, 'q', (0, 0, 0), 3, 21, min(1, t * 1.15), 7, look='water_wet', seed=7)
        drops(m, 'd', 14, (8, 4, 8), (0, 12 * math.sin(math.pi * t) + 2, 0), seed=1, fall=6 * t)
    return frames('black water is thrown up', 7, build)
