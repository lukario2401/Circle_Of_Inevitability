"""The models of keys 4 (Disease) and 5 (Putrid Body) of the Second Law pathway. SecondLawFxHigher has a constant for each and moves them;
the forms themselves are in forms_higher.py. "On a body" means in a player's own measure: 16 to the block, feet at 0.

    python3 tools/model_gen/second_law/build_higher.py src/main/resources/assets/circle_of_inevitability
"""
import math

import numpy as np

from kit import Sculpt, ball, blister, facing, lathe, lid, model, place, unit
from rig import lump, swept, tube

TAU = math.tau


def polar(deg, r, y=0.0):
    """0 = front, 90 = right."""
    a = math.radians(deg)
    return np.array([r * math.sin(a), y, -r * math.cos(a)])


def germ(m, name, c, r, look='green', tip='green_dark', spikes=6):
    """A small one, few pieces: many of them are shown at once."""
    c = np.array(c, float)
    ball(m, name, c, r, look, 5, 3, tall=.95)
    for i in range(spikes):
        a = TAU * i / spikes
        d = unit((math.cos(a), .5 * (-1) ** i, math.sin(a)))
        m.slab(f'{name}k{i}', c + d * r * 1.7, c + d * r * .8, r * .34, r * .34, (0, 1, 0), tip, edge=False)


# ------------------------------------------------------------------ key 4: Disease

@model
def bank():
    """The breath of pathogens, one piece of its front."""
    frames, hints = [], {}
    rnd = np.random.RandomState(3).rand(9, 3)
    for f in range(4):
        m = Sculpt('a low bank of pathogens rolling over the ground to the front, 2 blocks wide; frames 0 to 3 roll it over once (.frames(4).smooth()). .seeThrough()', hints)
        for i in range(7):
            r = 3.0 + 2.2 * rnd[i, 0]
            with m.turned(place(((i - 3) * 4.4, r * .7, (rnd[i, 1] - .5) * 5 + abs(i - 3) * 1.1), x=-30 * f)):
                ball(m, f'l{i}', (0, 0, 0), r, '@bank', 6, 4, .15, i, tall=.85)
        for i, x in enumerate((-9, 0, 9)):                              # what trails after it
            m.panel(f'veil{i}', (x, .6 + .5 * (i % 2), 9 + f * .5), (0, .12, -1), (0, 1, .1), 13, 15, '@veil', '@veil')
        for i in range(3):
            germ(m, f'g{i}', ((i - 1) * 9 + 2, 7.5 + rnd[i, 2] * 3 + (f % 2), -2 + 3 * rnd[i, 1]), .85, 'green', 'bruise', 5)
        frames.append(m)
    return frames


@model
def sinking():
    """Let It Sleep: they go in and are quiet."""
    frames, hints = [], {}
    for f in range(3):
        m = Sculpt('eight motes round a body: 0 out in the air 1.4 blocks round it, 1 close to its skin, 2 inside it, small (.frames(3).smooth()). On a body.', hints)
        for i in range(8):
            a, y = i * 45 + f * 70, 8 + (i * 5 % 8) * 2.6
            r, k = (20 + 3 * (i % 3), 6.5, 1.0)[f], (1.25, 1.0, .35)[f]
            germ(m, f'g{i}', polar(a, r, y + (5, 0, -1)[f]), k, 'strand_new' if i % 2 else 'green', 'green_dark', 5)
        frames.append(m)
    return frames


@model
def corona():
    """Outbreak: for a moment one sees what is in them."""
    frames, hints = [], {}
    dirs = []
    for ring_, (y, n) in enumerate(((.88, 4), (.45, 7), (0, 8), (-.45, 7), (-.85, 4))):
        for i in range(n):
            a = TAU * (i + .5 * (ring_ % 2)) / n
            dirs.append(np.array([math.sqrt(1 - y * y) * math.cos(a), y, math.sqrt(1 - y * y) * math.sin(a)]))
    for f, (inner, long, knob) in enumerate(((3.0, 2.0, .5), (7.0, 6.2, 1.55), (12.5, 1.2, .4))):
        m = Sculpt('thirty stalks with knobs that break out of a body on every side, as on a germ: 0 inside it, 1 out, 2 flung away (.frames(3).smooth()). '
                   '1.7 blocks across at frame 1. Pivot 8,8,8.', hints)
        for i, d in enumerate(dirs):
            p, q = (0, 8, 0) + d * inner, (0, 8, 0) + d * (inner + long * (1 + .18 * ((i * 7) % 3 - 1)))
            side = (0, 1, 0) if abs(d[1]) < .7 else (1, 0, 0)
            m.slab(f's{i}', q, p, .8 if f < 2 else .4, .8 if f < 2 else .4, side, 'green_dark', edge='green_dark')
            m.panel(f'k{i}', q, side, d, knob * 2, knob * 2, 'strand_new' if i % 3 else 'green', 'green', knob * 1.7, 'green')
        frames.append(m)
    return frames


@model
def helix():
    """Mutate: it is taken apart and put together otherwise."""
    frames, hints = [], {}
    n = 10
    for f in range(4):
        m = Sculpt('two twisted strands round a body, 2 blocks tall: 0 wound, 1 pulled straight and apart, 2 wound the other way with new rungs, 3 closed into the body '
                   '(.frames(4).smooth()). Pivot 8,0,8.', hints)
        r, twist = (8.5, 12.5, 8.5, 2.5)[f], (300, 0, -300, -420)[f]
        at = [[polar(twist * (i / (n - 1) - .5) + 180 * s, r, 1 + i * 3.35) for i in range(n)] for s in (0, 1)]
        for s in (0, 1):
            for i in range(n):
                big = 1.25 if (i + s) % 3 else 1.75
                m.panel(f'b{s}{i}', at[s][i], (0, 1, 0), unit((at[s][i][0], .001, at[s][i][2])), big * 1.5, big * 1.5, ('green', 'rot_blue')[s], ('green', 'rot_blue')[s], big * 1.5,
                        ('green', 'rot_blue')[s])
                if i:
                    m.slab(f't{s}{i}', at[s][i], at[s][i - 1], .7, .7, (0, 0, -1), ('green_dark', 'bruise')[s], edge='green_dark' if not s else 'bruise')
        for i in range(n):                                              # the old rungs go, the new ones come
            a, b = at[0][i], at[1][i]
            old, new = (.9, .45, .02, .02)[f], (.02, .05, .9, .3)[f]
            mid = (a + b) / 2
            m.slab(f'old{i}', mid + (a - mid) * old, mid + (b - mid) * old, .5, .5, (0, 1, 0), 'bruise', edge='bruise')
            m.slab(f'new{i}', mid + (a - mid) * new + (0, .01, 0), mid + (b - mid) * new, .62, .62, (0, 1, 0), 'strand_new', edge='strand_new')
        frames.append(m)
    return frames


@model
def zero():
    """Patient Zero wears its number."""
    frames, hints = [], {}
    n = 16
    for f in range(2):
        m = Sculpt('a nought swollen out of sick flesh, standing, 1.1 blocks wide and 1.5 high, sores on it, stalks round it; frame 1 has throbbed (.frames(2).smooth()). Pivot 8,8,8.', hints)
        k = 1 + .06 * f
        pts = [np.array([-6.6 * k * math.sin(TAU * i / n), 8 + 9.4 * k * math.cos(TAU * i / n), 0]) for i in range(n)]
        grid = []
        segs = 7
        for i in range(n + 1):
            p = pts[i % n]
            out = unit(p - (0, 8, 0))
            fat = (2.3 + .55 * math.sin(i % n * 2.4)) * (1 + .1 * f * (-1) ** i)
            grid.append([p + (out * math.cos(TAU * s / segs) + np.array([0, 0, 1]) * math.sin(TAU * s / segs)) * fat for s in range(segs)])
        m.skin('nought', grid, '@swollen_skin', lap=1.08, flip=True)
        for i in range(0, n, 2):
            out = unit(pts[i] - (0, 8, 0))
            side = -1 if i % 4 else 1
            blister(m, f'b{i}', pts[i] + np.array([0, 0, side * 2.0]) + out * .4, (out[0] * .4, out[1] * .4, side), 1.5 + .3 * (i % 3), 1.0 + .3 * f, 'sore_hot', 7, i)
        for i in range(12):
            a = TAU * (i + .5) / 12
            d = np.array([math.sin(a), math.cos(a), 0])
            c = np.array([0, 8, 0]) + d * (10 + 2.2 * abs(d[1]))
            m.slab(f's{i}', c + d * 2.4 * k, c - d * 1.2, .6, .6, (0, 0, -1), 'green_dark', edge='green_dark')
            m.panel(f'k{i}', c + d * 2.8 * k, (0, 0, -1), d, 1.5, 1.5, 'green', 'green', 1.3, 'green')
        frames.append(m)
    return frames


@model
def ailment():
    """What Call It Back pulls out of someone."""
    m = Sculpt('one illness, pulled out: a knot of dark threads with something green in it and a tail behind (+Y is its front), .9 blocks long. Pivot 8,8,8.')
    rnd = np.random.RandomState(5)
    ball(m, 'heart', (0, 10, 0), 1.7, '@sore_hot', 7, 4)
    for i in range(7):
        a = rnd.rand() * TAU
        pts = []
        for k in range(6):
            b = a + k * 1.35
            tilt = i * .9
            p = np.array([math.cos(b) * 2.6, math.sin(b) * math.sin(tilt) * 2.6, math.sin(b) * math.cos(tilt) * 2.6])
            pts.append(p + (0, 10, 0))
        m.thread(f't{i}', pts, .55, 'rot_blue' if i % 2 else 'black')
    for i in range(4):
        d = polar(i * 90 + 20, 1.4)
        m.thread(f'tail{i}', [d + (0, 8.5, 0), d * 1.6 + (0, 6, 0), d * .9 + (0, 3.4, 0), d * 1.3 + (0, .6 + i % 2 * 1.2, 0)], lambda t: .6 - .42 * t, 'rot_blue' if i % 2 else 'green_dark')
    return m


# ------------------------------------------------------------------ key 5: Putrid Body

PARTS = [((-4, 24, -4), (4, 32, 4)), ((-4, 12, -2), (4, 24, 2)), ((-8, 12, -2), (-4, 24, 2)), ((4, 12, -2), (8, 24, 2)), ((-4, 0, -2), (0, 12, 2)), ((0, 0, -2), (4, 12, 2))]


def film(m, name, a, b, look, out):
    """A box round a box, 'out' larger, the picture running round its four sides."""
    a, b = np.array(a, float) - out, np.array(b, float) + out
    k = sum(map(ord, name)) % 7 / 7
    (x0, y0, z0), (x1, y1, z1) = a, b
    mid = (a + b) / 2
    u, high = k, (y1 - y0) / 24
    v0 = (1 - y1 / 34) * .6
    for side, c, n, wide in (('n', (mid[0], mid[1], z0), (0, 0, -1), x1 - x0), ('w', (x0, mid[1], mid[2]), (-1, 0, 0), z1 - z0), ('s', (mid[0], mid[1], z1), (0, 0, 1), x1 - x0), ('e', (x1, mid[1], mid[2]), (1, 0, 0), z1 - z0)):
        w = wide / 34
        u = u % (1 - w)
        m.panel(f'{name}{side}', c, (0, 1, 0), n, wide, y1 - y0, (look, u, v0, u + w, min(1, v0 + high * .7)))
        u += w
    for side, y, n in (('u', y1, 1), ('d', y0, -1)):
        m.panel(f'{name}{side}', (mid[0], y, mid[2]), (0, 0, -1), (0, n, 0), x1 - x0, z1 - z0, (look, k * .6, .3, k * .6 + (x1 - x0) / 34, .3 + (z1 - z0) / 34))


@model
def rot_film():
    out = []
    for f in range(5):
        m = Sculpt('the skin of one who rots away, over a person\'s body: 0 the first patches, 4 all of it (.frames(5), not smooth). On a body. .seeThrough()')
        m.flip = True
        for i, (a, b) in enumerate(PARTS):
            film(m, f'p{i}', a, b, f'@rot_skin_{f}', .3 + .03 * (i % 3))
        out.append(m)
    return out


@model
def rot_film_beast():
    out = []
    for f in range(5):
        m = Sculpt('the same on a beast: a body 1 block wide and 1 high, stretch it to the creature (.frames(5)). .seeThrough()')
        m.flip = True
        film(m, 'body', (-6.8, 7.6, -8.2), (6.8, 16.25, 8.2), f'@rot_skin_{f}', .15)
        film(m, 'head', (-4.45, 11.8, -12.7), (4.45, 17.8, -7.9), f'@rot_skin_{f}', .15)
        out.append(m)
    return out


# where something grows on whoever rots away: place, way out, size, 0 = toadstool, 1 = swelling, 2 = fur, and when (0..3)
ON_A_PERSON = [((3, 15.5, -2.1), (.2, .1, -1), 1.8, 1, 0), ((-2.4, 20.4, -2.1), (-.1, .2, -1), 1.5, 2, 0), ((-7.2, 24, .3), (-.3, 1, 0), 1.6, 0, 1), ((-5.8, 24, -1), (0, 1, -.2), 1.1, 0, 2),
               ((2.4, 20.8, 2.1), (.1, .3, 1), 2.4, 1, 1), ((-1.6, 16.4, 2.1), (0, .2, 1), 1.9, 2, 1), ((-2.8, 21.4, 2.1), (-.2, .5, 1), 1.3, 0, 2), ((8.1, 17.4, 0), (1, .2, 0), 1.6, 1, 2), ((2.0, 32, 1.2), (.2, 1, .2), 1.5, 0, 2),
               ((-4.1, 28.4, .8), (-1, .1, 0), 1.7, 2, 2), ((-2, 7.4, -2.1), (0, .1, -1), 1.5, 1, 2), ((2.4, 4.4, -2.1), (.1, 0, -1), 1.2, 2, 3), ((3.2, 31.8, -1.6), (.2, 1, -.1), 1.0, 0, 3), ((-1.4, 13.4, -2.1), (0, -.1, -1), 2.2, 1, 3)]
ON_A_BEAST = [((2, 16.25, -4), (.1, 1, 0), 1.9, 0, 0), ((-3, 16.25, 1), (-.2, 1, 0), 2.4, 1, 0), ((1, 16.25, 5), (0, 1, .1), 1.9, 2, 1), ((4, 16.25, 1.4), (.2, 1, 0), 1.3, 0, 1), ((-2.4, 16.25, -5), (0, 1, 0), 1.2, 0, 2),
              ((6.7, 11.4, -1), (1, .2, 0), 2.0, 1, 2), ((-6.7, 12.6, 3.4), (-1, .2, 0), 1.9, 2, 1), ((-6.7, 10, -3.6), (-1, 0, 0), 1.7, 1, 2), ((6.7, 12.4, 5), (1, .3, 0), 1.6, 2, 3), ((0, 16.25, -1), (0, 1, 0), 2.6, 1, 3)]


def growths(spots, credit):
    frames, hints = [], {}
    for f in range(4):
        m = Sculpt(credit, hints)
        for i, (at, n, r, kind, when) in enumerate(spots):
            k = .08 if f < when else (.62 + .38 * min(1.0, (f - when) / 1.0 + (.0 if f == when else .2)))
            at, up = np.array(at, float), unit(np.array(n) + (0, .7 if kind == 0 else 0, 0))
            if kind == 0:
                top = at + up * r * 1.7 * k
                tube(m, f'g{i}', top, at - up * .3, [.24 * r * k, .3 * r * k], 'shroom', 5, ends=False)
                with m.turned(facing(top, up, i * 50)):
                    lathe(m, f'g{i}c', [(.4 * r * k, .55 * r * k), (.9 * r * k, .2 * r * k), (1.05 * r * k, -.25 * r * k)], 'shroom_cap', 6, back='shroom')
                    lid(m, f'g{i}t', (0, .54 * r * k, 0), .44 * r * k, 'shroom_cap', segs=6)
            elif kind == 1:
                blister(m, f'g{i}', at, n, r * k, .95, 'swollen_lump' if i % 2 else 'blister', 7, i)
            else:
                side = unit(np.cross(unit(n), (.3, 1, .2)))
                other = np.cross(unit(n), side)
                for j in range(7):                                      # fur of mould: hairs standing out
                    a = j * 2.4
                    foot = at + (side * math.cos(a) + other * math.sin(a)) * r * .28 * math.sqrt(j) * k
                    m.slab(f'g{i}h{j}', foot + unit(n) * r * (1.1 - .1 * (j % 3)) * k + side * .3 * (-1) ** j, foot, .42 * k + .05, .42 * k + .05, side, 'fur', edge='fur')
        frames.append(m)
    return frames


@model
def rot_growth():
    return growths(ON_A_PERSON, 'what grows on one who rots away: toadstools, swellings, fur of mould; more of it from frame 0 to 3 (.frames(4).smooth()). On a body. .seeThrough()')


@model
def rot_growth_beast():
    return growths(ON_A_BEAST, 'the same on a beast 1 block wide and 1 high, stretch it (.frames(4).smooth()). .seeThrough()')


@model
def bloat():
    """The end of a body: it swells, tears and is empty."""
    frames, hints = [], {}
    n = 8
    for f, (wide, high, open_) in enumerate(((.55, 1.0, 0), (1.25, 1.06, 0), (1.5, 1.1, .55), (1.75, .3, 1.35))):
        m = Sculpt('a skin blown up like a bladder: 0 a body, 1 as full as it goes, 2 it splits into eight strips, 3 they lie on the ground (.frames(4).smooth()); 1.8 blocks tall. Pivot 8,0,8.', hints)
        for s in range(n):
            a = 360 * s / n
            with m.turned(place(y=-a)):
                pts = []
                for k, (r, y) in enumerate(((.8, 28.4), (4.6, 26), (7.4, 20), (8.2, 13), (6.6, 5.4), (4.0, .4))):
                    lean = open_ * (y / 28) ** 1.3
                    pts.append(np.array([0, y * high * math.cos(lean) + .2, -(r * wide + y * high * math.sin(lean))]))
                for k in range(len(pts) - 1):
                    p, q = pts[k], pts[k + 1]
                    w = max(1.2, (abs(p[2]) + abs(q[2])) if f < 2 else (9, 13, 12.5, 11, 8)[k] * .95) * math.tan(math.pi / n) * 1.1
                    up = p - q
                    m.panel(f's{s}{k}', (p + q) / 2, up, np.cross((-1, 0, 0), up), w, float(np.linalg.norm(up)) * 1.06, ('@membrane', s / n, k / 5, (s + 1) / n, (k + 1) / 5), 'rot_blue')
        for i in range(6):
            d = polar(i * 60 + 20, (2, 5, 11, 17)[f], (14, 16, 19, 2)[f] + (i % 3) * (3, 4, 5, .5)[f])
            ball(m, f'd{i}', d, (.5, 1.2, 1.5, .8)[f], '@sore_hot', 6, 3)
        frames.append(m)
    return frames


# a person made of lumps: middle, radius
LUMPS = [((0, 28.6, 0), 4.3), ((1.3, 25.6, -.6), 3.0), ((-2.6, 21.4, 0), 3.5), ((2.6, 21.6, .2), 3.4), ((0, 18.6, -.6), 3.5), ((0, 18.0, 1.0), 3.3), ((-2.2, 14.6, 0), 3.2), ((2.3, 14.4, 0), 3.2), ((-6.2, 22.6, 0), 2.7),
         ((-6.4, 18.4, 0), 2.4), ((-6.3, 14.4, -.3), 2.2), ((6.2, 22.6, 0), 2.7), ((6.4, 18.4, 0), 2.4), ((6.3, 14.4, -.3), 2.2), ((-2.2, 9.8, 0), 2.8), ((-2.1, 5.8, 0), 2.6), ((-2.0, 2.0, -.4), 2.5), ((2.2, 9.8, 0), 2.8),
         ((2.1, 5.8, 0), 2.6), ((2.0, 2.0, -.4), 2.5)]


@model
def swarm():
    """The caster, taken apart. Everything that leaves a body, moves as one and becomes a body again is this."""
    frames, hints = [], {}
    rnd = np.random.RandomState(17).rand(40, 4)
    for f in range(5):
        m = Sculpt('a body made of pathogens: 0 a person, 1 coming apart, 2 3 4 a drifting cloud 2.4 blocks wide that churns (go 2 3 4 3 2; .frames(5).smooth()). On a body. .seeThrough()', hints)
        for i, (c, r) in enumerate(LUMPS):
            c = np.array(c, float)
            out = polar(rnd[i, 0] * 360 + f * 38 * (1 if i % 2 else -.6), 5 + rnd[i, 1] * 12, 9 + rnd[i, 2] * 17 + 2 * math.sin(f * 1.7 + i))
            t = (0, .38, 1, 1, 1)[f]
            at = c * (1 - t) + out * t
            size = r * (1, .95, .92, .92, .92)[f] * (1 + (.18 * math.sin(f * 2.1 + i) if f > 1 else 0))
            ball(m, f'l{i}', at, size, ('@swollen_lump', '@smoke_dark', '@spore')[0 if i % 5 < 2 else 1 if i % 5 < 4 else 2], 7, 4, .14, i, tall=.95)
        for i in range(16):
            a, r = rnd[i + 20, 0] * 360 + f * 60, (3.6, 9, 11 + rnd[i + 20, 1] * 10)[min(f, 2)]
            y = 3 + rnd[i + 20, 2] * 26 + (2.5 * math.sin(f * 2 + i) if f else 0)
            k = (.25, .8, 1.0)[min(f, 2)] * (.7 + .5 * rnd[i + 20, 3])
            germ(m, f'g{i}', polar(a, r, y), k, 'green' if i % 3 else 'strand_new', 'green_dark', 4)
        frames.append(m)
    return frames


@model
def growing():
    """Divide: from an arm to somebody."""
    frames, hints = [], {}
    arm = [np.array([0, 1.7, -9.0]) + np.array([.4 * math.sin(i), 0, i * 2.0]) for i in range(8)]
    for f in range(5):
        m = Sculpt('a torn off arm that grows into a person: 0 and 1 it lies there and claws at the ground, 2 a heap, 3 it kneels, 4 it stands (.frames(5).smooth()). On a body.', hints)
        for i, (c, r) in enumerate(LUMPS):
            c = np.array(c, float)
            k = i % 8
            lying = arm[k] + (.5 * ((i * 3) % 3 - 1), .35 * (i % 2) + (.9 if f == 1 and k in (2, 3, 4) else 0), 0)
            heap = polar(i * 47, 3.0 + (i % 4) * 1.5, 2.6 + (i % 5) * 1.7)
            kneel = c * (1, .58, 1) + (0, 0, (-3.2 if c[1] > 20 else 2.2 if c[1] < 8 else -.6))
            at, size = ((lying, .62 + .1 * (k > 4)), (lying, .62 + .1 * (k > 4)), (heap, .85), (kneel, .95), (c, 1.04))[f]
            ball(m, f'l{i}', at, (min(r, 2.6) if f < 2 else r) * size, '@swollen_lump' if i % 7 != 5 else '@sore_hot', 7, 4, .12, i, tall=.95 if f > 1 else .8)
        for i in range(4):                                              # its fingers
            root = arm[0] + (-1.2 + i * .8, -.3, -.6)
            a = {0: 0, 1: 1}.get(f, 2)
            for k in range(2):
                p = root + (0, (.2, 1.5, 0)[a] * (1 if k == 0 else -.1), -1.4 * k * (1 if a < 2 else .1))
                q = root + (0, (-.4, .4, 0)[a] * k, -1.4 * (k + 1) * (1 if a < 2 else .1))
                m.slab(f'f{i}{k}', p, q, .75, .75, (0, 1, 0), 'bruise', edge='bruise', ext=.1)
        m.thread('bone', [arm[7] + (0, .1, -1.0), arm[7] + (0, .2, 2.0 if f < 2 else -.6)], .9 if f < 2 else .2, 'bone')   # no blood: a dry end
        frames.append(m)
    return frames


@model
def cocoon():
    """Someone comes out of someone."""
    frames, hints = [], {}
    n = 8
    for f, (wide, high, open_) in enumerate(((.3, .3, 0), (.8, .9, 0), (1.05, 1.08, 0), (1.12, .98, .75), (1.35, .3, 1.45))):
        m = Sculpt('a pod of stretched skin that swells out of a body, 2.2 blocks tall: 0 a lump, 1, 2 as large as a person, 3 its eight lips open, 4 they lie flat (.frames(5).smooth()). '
                   'Pivot 8,0,8. .seeThrough()', hints)
        for s in range(n):
            with m.turned(place(y=-360 * s / n)):
                pts = []
                for r, y in ((.6, 35), (4.2, 32), (7.6, 24.5), (8.8, 15), (7.4, 6), (5.4, 0)):
                    lean = open_ * (y / 35) ** 1.6
                    pts.append(np.array([0, y * high * math.cos(lean) + .15, -(r * wide * (1 + .07 * (s % 2)) + y * high * math.sin(lean))]))
                for k in range(len(pts) - 1):
                    p, q = pts[k], pts[k + 1]
                    w = max(1.4, (abs(p[2]) + abs(q[2])) if f < 3 else (7, 12, 15, 15, 12)[k] * 1.1) * math.tan(math.pi / n) * 1.12
                    m.panel(f's{s}{k}', (p + q) / 2, p - q, np.cross((-1, 0, 0), p - q), w, float(np.linalg.norm(p - q)) * 1.06, ('@membrane', s / n, k / 5, (s + 1) / n, (k + 1) / 5), 'rot_blue')
        for i in range(7):
            p = polar(i * 51, 6.6 * (wide if f < 3 else .9), 1.0)
            blister(m, f'b{i}', p, (p[0], 7, p[2]), (2.2 + .7 * (i % 3)) * (.3, .8, 1, 1, .9)[f], (.6, 1, 1.3, .8, .3)[f], 'blister', 7, i)
        frames.append(m)
    return frames


@model
def hole():
    """Embodiment: the blow goes through where nobody is."""
    frames, hints = [], {}
    for f, r in enumerate((.35, 3.4)):
        m = Sculpt('a hole right through a chest, seen from both sides: 0 closed, 1 open, a hand wide, its rim swollen, more of them inside (.frames(2).smooth()). On a body.', hints)
        for s, z in ((-1, -2.35), (1, 2.35)):
            c = np.array([.4, 18.2, z])
            for k, t in enumerate((0, 30, 60)):
                a = math.radians(t)
                m.panel(f'in{s}{k}', c + (0, 0, s * .06 * k), (math.sin(a), math.cos(a), 0), (0, 0, s), r * 1.75, r * 1.75, '@inside_hole')
            for i in range(9):
                a = TAU * i / 9
                p = c + np.array([math.cos(a), math.sin(a), 0]) * r * 1.04
                lump(m, f'r{s}{i}', p, (math.cos(a) * -.25, math.sin(a) * -.25, s), .5 + (r - .35) * .34 * (1 + .3 * (i % 2)), '@swollen_lump' if i % 3 else '@sore_hot', 6)
            for i in range(3):
                germ(m, f'g{s}{i}', c + np.array([(i - 1) * r * .5, (.3, -.4, .2)[i] * r, s * (.3 + (i + 1) * .5 * (r > 1))]), .16 + .12 * r, 'green', 'green_dark', 4)
        frames.append(m)
    return frames


def lance(pic):
    m = Sculpt('a lance of light, its tip up, 3 blocks long. For modelAlong. Pivot 8,8,8 = its middle. .unshaded().seeThrough()')
    for a in (0, 60, 120):
        with m.turned(place((0, 8, 0), y=a)):
            m.panel(f'p{a}', (0, 0, 0), (0, 1, 0), (0, 0, -1), 6.4, 48, '@' + pic, '@' + pic)
    return m


@model
def lance_black():
    return lance('lance_black')


@model
def lance_yellow():
    return lance('lance_yellow')


@model
def pod():
    """The part that is hidden in someone."""
    frames, hints = [], {}
    for f in range(2):
        m = Sculpt('a seed of flesh half a block tall, curled up like something unborn, light through its skin; it beats (.frames(2).smooth()). Pivot 8,8,8. .seeThrough()', hints)
        k = 1 + .1 * f
        for i, (x, y, r) in enumerate(((.8, 11.2, 1.7), (-.9, 9.4, 1.5), (-1.3, 7.2, 1.45), (-.3, 5.4, 1.2), (1.2, 5.6, .9), (1.4, 7.8, .8))):
            ball(m, f'c{i}', (x, y, 0), r * (1.06 if (i + f) % 2 else .96), '@sore_hot' if i == 0 else '@swollen_lump', 7, 4)
        lathe(m, 'skin', [(.8 * k, 13.8), (2.7 * k, 12.4), (3.7 * k, 9.6), (3.5 * k, 6.6), (2.2 * k, 4.0), (.7 * k, 2.9)], '@membrane', 9, squash=.85)
        for i in range(5):
            p = polar(i * 72, 1.0, 3.2)
            m.thread(f'root{i}', [p, p * 2.4 + (0, -1.6, 0), p * 2.2 + (0, -3.2 - .5 * f, 0)], lambda t: .55 - .3 * t, 'rot_blue')
        frames.append(m)
    return frames


def little_person(m, name, k, look, at=(0, 0, 0)):
    with m.turned(place(at, size=k)):
        ball(m, name + 'h', (0, 13.0, 0), 2.1, look, 8, 4)
        tube(m, name + 'b', (0, 10.8, 0), (0, 5.4, 0), [1.6, 2.4, 1.7], look, 8, squash=.7)
        for s in (-1, 1):
            tube(m, f'{name}a{s}', (s * 2.3, 10.2, 0), (s * 3.4, 5.6, 0), [.8, .6], look, 6)
            tube(m, f'{name}l{s}', (s * .95, 5.8, 0), (s * 1.2, 0.4, 0), [1.0, .8], look, 6)


@model
def sign_body():
    """Over an Avatar, for its owner alone."""
    m = Sculpt('two little figures, one behind the other, joined by a thread: one of my bodies. .9 blocks tall. Pivot 8,8,8.')
    little_person(m, 'near', .9, 'strand_new', (1.6, 1.4, -1.4))
    little_person(m, 'far', .78, 'rot_blue', (-2.6, 2.6, 1.8))
    m.thread('tie', [(1.6, 9.8, -1.0), (0, 11.6, .4), (-2.6, 9.6, 1.6)], .6, 'green_dark')
    return m


@model
def sign_pod():
    """Over whoever carries a part of the caster, for the caster alone."""
    m = Sculpt('a pod with a little figure asleep in it: I can come back out of this one. .9 blocks tall. Pivot 8,8,8. .seeThrough()')
    little_person(m, 'in', .62, 'strand_new', (0, 3.4, 0))
    m.thread('ring', [np.array([5.6 * math.sin(TAU * i / 12), 8 + 6.9 * math.cos(TAU * i / 12), 0]) for i in range(13)], 1.15, 'rot_blue', ext=.2)
    for i in range(4):
        a = TAU * (i + .5) / 4
        blister(m, f'b{i}', (5.6 * math.sin(a), 8 + 6.9 * math.cos(a), -.5), (math.sin(a) * .3, math.cos(a) * .3, -1), 1.2, 1.1, 'blister', 6, i)
    return m
