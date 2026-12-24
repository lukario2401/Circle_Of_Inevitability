"""The Formless Door as nobody should see it: vast, in the sky (EverlastingFxSky), and small behind whoever has a letter from Him
(EverlastingFxLetters). Its opening is 34 units wide and 52 high; all of it 74 wide and 92 high with what floats round it.

    door_frame      the arch, its sill and the seven keystones; opaque
    door_leaves     both leaves, 5 frames: shut to wide open, to the front; the mouth on them parts
    door_beyond     what is behind them
    door_lips       the mouth that speaks in it, 4 frames: shut to wide
    door_bolt       a bar across it
    door_shards     stones that never found their place, on two rings: .spin(...)
"""
import math

import numpy as np

import textures_highest  # noqa: F401
from creatures import frames
from emblems import GATES
from highest import model
from kit import Over, Thing, art, ball, facing, lathe, lid, oval, place, unit
from models import _lips, tube

V = np.array
TAU = math.tau
W, H, SPRING = 17.0, 52.0, 34.0                                        # half the opening, its height, where its arch begins


def top(x):
    """How high the opening is at x: a pointed arch."""
    t = min(1, abs(x) / W)
    return SPRING + (H - SPRING) * (1 - t ** 1.75)


def line(out, n=9):
    """The arch's outline from its right foot to its left, 'out' units outside the opening. +X first."""
    side = [(W + out, 0.0), (W + out, SPRING * .33), (W + out, SPRING * .66), (W + out, SPRING)]
    bend = []
    for k in range(1, n + 1):
        t = 1 - k / n
        x = (W + out) * t ** .8 if k < n else 0
        bend.append((x, SPRING + (H - SPRING + out * 1.15) * (1 - (x / (W + out)) ** 1.75)))
    half = side + bend
    return half + [(-x, y) for x, y in half[::-1][1:]]


@model
def door_frame():
    m = Thing('the frame of the Formless Door, 52 units wide, 72 high: pale stone, writing cut into it, seven keystones, a shut mouth over them. Its front to the front')
    for name, out, w, deep, z, look in (('reveal', .9, 1.8, 9.0, 1.2, 'door_stone_dark'), ('inner', 3.0, 3.0, 6.6, 0, 'door_stone'), ('outer', 6.6, 2.4, 4.4, .8, 'door_stone')):
        pts = [(x, y, z) for x, y in line(out)]
        m.arch(name, pts, w, deep, look)
    n = len(line(4.8)) - 1
    pts = [(x, y, -1.9) for x, y in line(4.8)]
    for i in range(n):                                                                      # the band of writing between them
        t0, t1 = i / n, (i + 1) / n
        k = (t0 * 3) % 1
        m.slab(f'text{i}', pts[i + 1], pts[i], 2.6, 1.2, (0, 0, -1), ('@jamb_script', 0, k, 1, min(1, k + 3 / n)), 'door_stone', ext=.5)
        q = [(x, y, 3.4) for x, y in (pts[i][:2], pts[i + 1][:2])]
        m.slab(f'textb{i}', q[1], q[0], 2.6, 1.2, (0, 0, 1), ('@jamb_script', 0, k, 1, min(1, k + 3 / n)), 'door_stone', ext=.5)
    arch = line(6.8, 14)
    for k, g in enumerate(list(GATES)[:7]):                                                 # the seven gates, each a keystone of its own metal
        t = (k - 3) / 3
        a = [p for p in arch if p[1] >= SPRING * .9]
        p = V(a[int(round((len(a) - 1) * (.5 - t * .43)))])
        up = unit(V((p[0], p[1] - SPRING * .55)))
        with m.turned(place((p[0], p[1], -.6), z=-math.degrees(math.atan2(up[0], up[1])))):
            m.brick(f'key{k}', (-2.5, -2.4, -2.9), (2.5, 3.8, 2.9), 'door_stone')
            m.brick(f'boss{k}', (-2.1, -1.9, -3.7), (2.1, 2.3, 3.7), {'lead': 'lead_dark', 'tin': 'tin_deep', 'bronze': 'bronze_dark', 'iron': 'iron_deep', 'mixed': 'red_dark', 'silver': 'silver_deep', 'gold': 'gold_deep'}[g])
            m.panel(f'sign{k}', (0, .2, -3.74), (0, 1, 0), (0, 0, -1), 3.6, 3.6, '@emblem_' + g)
            m.blade(f'spike{k}', (0, 3.6, 0), (0, 8.4 if k % 2 else 11.4, 0), 1.9, (0, 0, -1), 'door_stone', parts=2, thick=1.4, edge='door_stone_dark')
    for s in (-1, 1):                                                                       # its two shafts and what they stand on
        x = s * (W + 9.2)
        lathe(m, f'shaft{s}', [(1.5, SPRING + 1), (1.7, 20), (1.9, 5)], 'door_stone', 8, cx=x, cz=-.4)
        lathe(m, f'capital{s}', [(2.9, SPRING + 4.4), (2.6, SPRING + 3.2), (1.6, SPRING + .6)], 'door_stone', 8, cx=x, cz=-.4)
        lathe(m, f'base{s}', [(2.0, 5.6), (2.9, 4.2), (3.0, 1.8)], 'door_stone_dark', 8, cx=x, cz=-.4)
        lathe(m, f'needle{s}', [(.2, SPRING + 17), (1.2, SPRING + 9), (1.6, SPRING + 4.2)], 'door_stone', 6, cx=x, cz=-.4)
    m.brick('sill', (-29.5, -2.6, -6.4), (29.5, 1.0, 6.4), 'door_stone', {'down': 'door_stone_dark'})
    m.brick('step', (-25, -5.0, -9), (25, -2.5, 9), 'door_stone', {'down': 'door_stone_dark'})
    rnd = np.random.RandomState(4)
    for k in range(15):                                                                     # below it nothing was ever built: broken stone hangs there
        x, long = -26 + 52 * k / 14, 5 + 13 * rnd.rand() * (1 - abs(k - 7) / 11)
        w = 2.0 + 1.6 * rnd.rand()
        z = (rnd.rand() - .5) * 8
        m.slab(f'root{k}', (x, -4.8, z), (x + rnd.rand() - .5, -4.8 - long * .6, z), w * 2, w * 1.7, (0, 0, -1), 'door_stone_dark')
        m.slab(f'tip{k}', (x + .3, -4.6 - long * .6, z), (x, -4.8 - long, z), w, w * .9, (0, 0, -1), 'door_stone')
    with m.turned(place((0, H + 14.6, -1.6))):                                              # the mouth over it, shut
        _lips(m, 7.4, .02, 0, 1.25, 'door_stone', 12)
    return m


@model
def door_leaves():
    """Hinged on the jambs, they swing to the front. Cut to the arch in upright strips."""
    def build(m, f):
        a = 27 * f
        for s in (-1, 1):
            with m.turned(place((s * W, 0, -1.2), y=-s * a)):
                with m.turned(place((-s * W, 0, 0))):
                    x0, x1 = (0.12, W) if s > 0 else (-W, -.12)
                    n = 7
                    for i in range(n):
                        p, q = x0 + (x1 - x0) * i / n, x0 + (x1 - x0) * (i + 1) / n
                        h = top((p + q) / 2) - .1
                        front, back = Over('@leaves_sky', -W, W, 0, H), Over('@leaves_back', -W, W, 0, H)
                        m.brick(f'leaf{s}{i}', (p, .3, -1.2), (q, h, 1.2), front, {'south': back, 'up': 'gold_deep', 'down': 'indigo', 'east': 'gold_deep', 'west': 'gold_deep'})
                    ring = [(s * 3.0 + 1.5 * math.cos(b), 18.2 + 1.5 * math.sin(b), -2.0) for b in np.linspace(0, TAU, 11)]
                    m.arch(f'ring{s}', ring, .6, .6, 'gold')
                    ball(m, f'stud{s}', (s * 3.0, 19.8, -1.7), .9, 'gold', 7, 4)
    return frames('the two leaves of the Formless Door, 34 x 52 units, night and gold, a shut mouth across both. 0 shut, 4 wide open to the front. .frames(5).smooth()', 5, build)


@model
def door_beyond():
    m = Thing('what is behind the Formless Door, cut to its arch. Unshaded')
    n = 17
    for i in range(n):
        p, q = -W + 2 * W * i / n, -W + 2 * W * (i + 1) / n
        h = top((p + q) / 2)
        look = Over('@door_night', -W, W, 0, H)
        m.brick(f'night{i}', (p, 0, 2.0), (q, h, 2.4), look, {'south': 'black'}, ('east', 'west', 'up', 'down'))
    return m


@model
def door_lips():
    def build(m, f):
        o = (.02, 2.0, 4.4, 7.0)[f]
        with m.turned(place((0, 25, .4))):
            _lips(m, 13.4 - o * .35, o, 0, 1.75, 'lips_light')
            m.stand('night', '@mouth_dark', (0, 0, 1.1), 23 - o * .8, max(.3, o * 2.5), both=False)
            n = 9
            for k in range(n):                                                              # and teeth, very even ones
                x = (k - (n - 1) / 2) * 2.2
                edge = o * math.sqrt(max(0, 1 - (x / (13.4 - o * .35)) ** 2))
                long = min(2.4, edge * .55) + .02
                m.panel(f'up{k}', (x, edge - long / 2, .5), (0, 1, 0), (0, 0, -1), 2.0, long, 'ivory', None, .5, 'ivory')
                m.panel(f'low{k}', (x, -edge + long / 2, .5), (0, 1, 0), (0, 0, -1), 2.0, long, 'ivory', None, .5, 'ivory')
    return frames('the mouth that speaks in it, 27 units wide, at the height of the shut one. 0 shut, 3 wide open. Unshaded. .frames(4).smooth()', 4, build)


@model
def door_bolt():
    m = Thing('a bolt across a door, 48 units long, writing on it, a lock in its middle. Pivot 8,8,8')
    with m.turned(place((0, 8, 0))):
        m.brick('bar', (-24, -1.7, -1.4), (24, 1.7, 1.4), 'steel', {'north': 'silver_deep'})
        for s in (-1, 1):
            m.brick(f'end{s}', (min(s * 22, s * 25.4), -2.6, -2.0), (max(s * 22, s * 25.4), 2.6, 2.0), 'gold_deep')
            for k in range(2):
                m.brick(f'band{s}{k}', (s * (9 + 7 * k) - .8, -2.1, -1.9), (s * (9 + 7 * k) + .8, 2.1, 1.9), 'gold')
        with m.turned(place(z=45)):
            m.brick('lock', (-3.4, -3.4, -2.6), (3.4, 3.4, 2.2), 'gold')
        m.panel('hole', (0, .2, -2.72), (0, 1, 0), (0, 0, -1), 1.3, 3.0, 'ink')
        ball(m, 'eye', (0, 1.2, -2.5), 1.1, 'ink', 7, 3)
    return m


@model
def door_shards():
    m = Thing('stones that never found their place round the Formless Door: on two rings, 88 and 104 units wide, standing. Pivot 8,8,8 = the middle')
    rnd = np.random.RandomState(8)
    with m.turned(place((0, 8, 0))):
        for ring, (r, n) in enumerate(((44, 14), (52, 18))):
            for k in range(n):
                a = TAU * (k + rnd.rand() * .4) / n
                w, h, d = .9 + rnd.rand() * 1.6, 2.4 + rnd.rand() * 4.6, .8 + rnd.rand() * 1.4
                with m.turned(place((r * math.sin(a), r * math.cos(a), (rnd.rand() - .5) * 7), z=-math.degrees(a) + (rnd.rand() - .5) * 50, y=rnd.rand() * 60)):
                    m.brick(f's{ring}{k}', (-w, -h / 2, -d), (w, h / 2, d), 'door_stone' if rnd.rand() < .75 else 'door_stone_dark')
    return m


facing, lid, oval, art, tube  # noqa: B018
