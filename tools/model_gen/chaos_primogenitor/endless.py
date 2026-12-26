"""Key 7, the Valley of Endless Proliferation and what the Mother of All Beings does with life: what is there twice, what is overgrown, what has
its life taken back, a true return, another self. Shelf 'highest'. Pictures: highest_plates.py.
Bodies are 1 block wide and 2 high here: scale them to whoever wears them.
"""
import math

import numpy as np

import forms_plates  # noqa: F401
import highest_plates  # noqa: F401
from forms import _turned, apart, lerp
from kit import TAU, V, ball, ease, facing, lid, place, unit
from reality import Thing, frames, highest, tuft


# ------------------------------------------------------------------ everything twice

@highest
def cell():
    """The skin round something that divides, for .seeThrough(): frames 0 round one, 1 it stretches to both sides, 2 a waist, 3 two that hang
    together by a thread, 4 two, apart. Each is 1 x 1 x 1 block when it is done, its middle at (8, 8, 8); 4: their middles 1.5 blocks apart."""
    def build(m, f):
        far, waist = (0, 3.4, 7.6, 11.0, 12.0)[f], (1, .96, .62, .16, .02)[f]
        rows, segs = 14, 10
        r0 = (9.6, 9.3, 8.8, 8.4, 8.2)[f]
        grid = []
        for i in range(rows + 1):
            t = -1 + 2 * i / rows                                      # along x, from one end to the other
            half = rows // 2
            if i == half:
                x, r = 0.0, r0 * waist
            else:
                s = 1 if i > half else -1
                k = abs(i - half) / half                               # 0 its middle .. 1 its end
                q = math.pi * (.12 + .86 * k) if f >= 2 else math.pi * (.5 + .48 * k)
                x = s * (far - math.cos(q) * r0)
                r = max(.15, math.sin(q) * r0)
                if f < 2:
                    x = s * (far * min(1, k * 1.6) + r0 * math.sin(math.pi / 2 * k))
                    r = max(.15, r0 * math.cos(math.pi / 2 * k * .985)) * lerp(1, waist, 1 - k)
                elif k < .3:
                    r = max(r, r0 * waist)
            grid.append([V((x, 8 + math.cos(a) * r, math.sin(a) * r)) for a in np.arange(segs) * TAU / segs])
        pic = lambda r, c: ('@membrane', c / segs, r / rows, (c + 1) / segs, (r + 1) / rows)
        m.skin('skin', grid, pic, back=pic, lap=1.01, lap_h=1.01)
    return frames('it divides', 5, build)


@highest
def cell_heart():
    """What is in it, the same frames (.unshaded().seeThrough()): a light that becomes two, threads between them that pull."""
    def build(m, f):
        far = (0.01, 3.4, 7.6, 11.0, 12.0)[f]
        for s in (-1, 1):
            for i, n in enumerate(((0, 0, 1), (1, 0, 0), (0, 1, .01))):
                m.panel(f'light{s}{i}', (s * far, 8, 0), (0, 1, 0) if i < 2 else (0, 0, 1), n, 7, 7, '@lit_hole', '@lit_hole')
        for i in range(8):
            a = i * TAU / 8
            k = (1.0, 4.2, 4.6, 2.2, .1)[f]
            round_ = V((0, -math.sin(a), math.cos(a)))
            for s in (-1, 1):
                p, q = V((s * far, 8 + math.cos(a) * .6, math.sin(a) * .6)), V((0, 8 + math.cos(a) * k, math.sin(a) * k))
                m.slab(f'thread{i}{s}', p, q, .22, .22, unit(np.cross(q - p, round_)), 'thread_light')
    return frames('the light in it', 5, build)


@highest
def twin_seeds():
    """The sign of all this: a wreath of seven lights, each two that touch, held by a wreath of leaves; flat, 2 blocks, facing up."""
    m = Thing('seven, and seven more')
    for i in range(7):
        a = TAU * i / 7
        d, side = V((math.sin(a), 0, math.cos(a))), V((math.cos(a), 0, -math.sin(a)))
        for s in (-1, 1):
            ball(m, f'seed{i}{s}', d * 13 + side * s * 1.5 + (0, 1.6, 0), 1.9, 'light_core', 6, 3)
        for s in (-1, 1):
            m.leaf(f'leaf{i}{s}', d * 13 + side * s * 2.6, d * (12.2 + s) + side * s * 7.4 + (0, 1.6, 0), 3.4, (0, 1, 0), '@leaf_young', bend=.5, parts=1)
    return m


# ------------------------------------------------------------------ overgrown

def _girth(y):
    """How wide a body is, so high up it."""
    return float(np.interp(y, (0, 11, 13, 22, 24, 26, 32), (6.4, 6.6, 8.4, 9.0, 5.4, 6.2, 5.6)))


@highest
def overgrown():
    """Bark, roots and buds take a body, 1 x 2 blocks. Frames 0 nothing .. 5 there is no body to be seen."""
    def build(m, f):
        g = f / 5
        rnd = np.random.RandomState(8201)
        for i in range(46):                                            # plates of bark: they come up it like a tide
            y = 1.5 + 30 * i / 46
            a = i * 2.39996
            o = ease(y / 32 * .62, y / 32 * .62 + .36, g)
            d = V((math.sin(a), 0, math.cos(a)))
            size = .05 + o * (5.6 + 2.4 * rnd.rand())
            n = unit(d + V((0, .25 * (1 - o) + .1, 0)))
            c = d * (_girth(y) + .8 + 2.6 * (1 - o)) + (0, y, 0)
            u, v = rnd.rand() * .7, rnd.rand() * .7
            up = unit(V((math.cos(a), 0, -math.sin(a))) * (rnd.rand() - .5) * .5 + V((0, 1, 0)))
            m.slab(f'bark{i}', c + up * size * .74, c - up * size * .74, size * .95, .05 + 1.3 * o, n, ('@oak_hide', u, v, u + .12, v + .1), edge='bark_dark')
        for i in range(7):                                             # roots go up it
            a0, way = TAU * i / 7, (-1) ** i
            top = (30, 22, 33, 18, 27, 24, 31)[i]
            pts = [V((0, -1, 0)) + V((math.sin(a0), 0, math.cos(a0))) * 13]
            for t in np.linspace(0, 1, 7):
                y = 1 + t * top
                a = a0 + way * t * 2.6
                pts.append(V((math.sin(a) * (_girth(y) + 1.9), y, math.cos(a) * (_girth(y) + 1.9))))
            o = ease(0, .74, g)
            pts = V(pts)
            k = np.linspace(0, 1, len(pts))
            at = np.linspace(0, max(.02, o), len(pts))
            pts = [V([np.interp(b, k, pts[:, j]) for j in range(3)]) for b in at]
            m.root(f'root{i}', pts, .3 + 1.2 * o, .35, '@root_skin', 5)
        for i in range(12):                                            # buds; the first of them open
            a, y = i * 2.39996 + 1, 5 + 26 * ((i * .618) % 1)
            o = ease(.35 + .3 * (i / 12), .7 + .3 * (i / 12), g)
            d = V((math.sin(a), .35, math.cos(a)))
            c = d * (_girth(y) + 1.6, 0, _girth(y) + 1.6) + (0, y, 0)
            m.petals(f'bud{i}', c, d, .05 + 3.8 * o, 5, ('@petal_white', '@petal_spring', '@petal_pale')[i % 3], .05 + .95 * ease(.7, 1, g) * (i % 3 > 0), seed=i, parts=1)
            m.petals(f'calyx{i}', c - unit(d) * .3, d, .05 + 2.6 * o, 4, '@leaf_young', .3 + .6 * o, seed=i + 40, parts=1)
        for i in range(8):                                             # and twigs out of its shoulders and its head
            a = i * 2.39996
            y = 24 if i % 2 else 31
            o = ease(.5, 1, g)
            d = unit(V((math.sin(a), 1.1, math.cos(a))))
            p = V((math.sin(a) * 4, y, math.cos(a) * 4))
            m.root(f'twig{i}', [p, p + d * (.1 + 5 * o), p + d * (.2 + 9 * o) + (0, 1.6 * o, 0)], .1 + .8 * o, .1, '@oak_hide', 4)
            m.panel(f'spray{i}', p + d * (.2 + 10 * o), d, unit(V((math.cos(a), .2, -math.sin(a)))), .05 + 8 * o, .05 + 8 * o, ('@spray_c', '@spray_a')[i % 2], ('@spray_c', '@spray_a')[i % 2])
    return frames('overgrown', 6, build)


# ------------------------------------------------------------------ life taken back

def _leaves_fall(p, r):
    """Down, a little to one side, and flat on the ground."""
    a = math.atan2(p[0], p[2]) + (r[0] - .5) * 2
    far = 3 + math.hypot(p[0], p[2]) * .7 + 11 * r[1]
    return math.sin(a) * far, .5 + 1.8 * r[2] ** 2, math.cos(a) * far


def _leafy(m, name, pts, r, segs=8, u=.6, v=.3, v0=0.0):
    n = len(pts) - 1
    grid = []
    pts = [V(p, float) for p in pts]
    for i, p in enumerate(pts):
        way = unit(pts[max(0, i - 1)] - pts[min(n, i + 1)])
        x = unit(np.cross((.0, .1, 1) if abs(way[1]) > .7 else (0, 1, 0), way))
        y = np.cross(way, x)
        k = r(i / n) if callable(r) else r
        rx, ry = k if isinstance(k, tuple) else (k, k)
        grid.append([p + x * math.cos(q * TAU / segs) * rx + y * math.sin(q * TAU / segs) * ry for q in range(segs)])
    m.skin(name, grid, lambda a, c: ('@husk_coat', u * c / segs, v0 + v * a / n, u * (c + 1) / segs, v0 + v * (a + 1) / n), lap=1.08, lap_h=1.1)
    lid(m, name + '_t', pts[0], float(np.linalg.norm(grid[0][0] - pts[0])), ('@husk_coat', .1, .1, .3, .3), pts[0] - pts[1], 6)


@highest
@apart(_leaves_fall, chunk=1.2, size=.95, tumble=80)
def husk_tall():
    """What is left of somebody whose life was taken back: a body of dry leaves with nothing in it, 1 x 2 blocks. Frames 0 the leaves lie on the
    ground, 1 it stands, 2 it sinks in."""
    def build(m, f):
        k = f
        for s in (-1, 1):
            _leafy(m, f'leg{s}', [(s * 2.4, 13 - k, 0), (s * 2.6, 7 - k, -.6 - 2 * k), (s * 2.7, 0, 0)], 2.5, 7, .4, .3, .1)
            _leafy(m, f'arm{s}', [(s * 6.4, 23.4 - 4 * k, -k), (s * 7.4, 17.6 - 3.4 * k, -.4 - 2 * k), (s * 6.9, 11.6 - 2 * k, -1.6 - 3 * k)], lambda t: 2.1 - .3 * t, 7, .36, .3, .4)
        _leafy(m, 'body', [(0, 24.6 - 4 * k, -1.6 * k), (0, 23 - 3.6 * k, -1.4 * k), (0, 17.6 - 2.4 * k, -.4 * k), (0, 12.4 - k, 0)], lambda t: (3.4, 2.0) if t == 0 else (5.0 - .7 * t, 2.9 - .3 * t), 10, .9, .4, .05)
        with m.turned(place((0, -4.6 * k, -2.4 * k), x=-26 * k, about=(0, 24.6, 0))):
            _leafy(m, 'head', [(0, 32.6, 0), (0, 31.6, 0), (0, 28, -.2), (0, 24.6, 0)], lambda t: (2.4, 2.4) if t == 0 else (4.2 - .6 * t, 4.2 - .5 * t), 9, .8, .3, .5)
            for s in (-1, 1):
                m.panel(f'eye{s}', (s * 1.7, 28.8, -4.35), (0, 1, 0), (s * .2, 0, -1), 1.7, 2.0, 'shadow', None)
            m.panel('mouth', (0, 26.2, -4.2), (0, 1, 0), (0, .1, -1), 2.2, .8, 'shadow', None)
            for i in range(5):
                a = (i - 2) * .6
                m.leaf(f'hair{i}', (math.sin(a) * 2, 32.4, 1), (math.sin(a) * 5, 36, 2.4), 3, (0, .3, -1), '@leaf_dead', bend=.5, parts=1)
    return frames('a husk of leaves', 2, build)


@highest
@apart(_leaves_fall, chunk=1.2, size=.95, tumble=80)
def husk_low():
    """The same of something on four legs: 1 x 1 block, front at -Z."""
    def build(m, f):
        k = f
        for s in (-1, 1):
            for e in (-1, 1):
                _leafy(m, f'leg{s}{e}', [(s * 3.2, 7 - 2 * k, e * 5), (s * 3.2, 3.6 - k, e * 5 - .4), (s * 3.3, 0, e * 5)], 1.9, 6, .4, .3, .1)
        _leafy(m, 'body', [(0, 9.4 - 2.4 * k, 8.4), (0, 9.8 - 2.4 * k, 7), (0, 10 - 3 * k, 0), (0, 9.8 - 2.4 * k, -7)], lambda t: (3.0, 2.6) if t == 0 else (5.0, 4.4), 10, .9, .5, .05)
        with m.turned(place((0, -3 * k, 0), x=-24 * k, about=(0, 10, -7))):
            _leafy(m, 'head', [(0, 11.4, -5.6), (0, 11.4, -7), (0, 11.2, -11), (0, 11, -14.4)], lambda t: (3.4, 3.2) if t == 0 else (4.2 - 1.4 * t, 4.0 - 1.4 * t), 8, .7, .3, .5)
            lid(m, 'snout', (0, 11, -14.4), 2.7, 'bark_dark', (0, 0, -1), 6)
            for s in (-1, 1):
                m.panel(f'eye{s}', (s * 2.4, 12.8, -12.9), (0, 1, 0), (s * .7, .2, -1), 1.3, 1.5, 'shadow', None)
                m.leaf(f'ear{s}', (s * 2.2, 14.4, -8), (s * 5.4, 17, -8.6), 3.2, (0, .2, -1), '@leaf_dead', parts=1)
    return frames('a husk of leaves', 2, build)


@highest
def life_light():
    """The light of a life: a seed of light with four leaves of light and a tail (its front is -Z, for modelAlong). .unshaded().seeThrough()"""
    m = Thing('a life')
    ball(m, 'seed', (0, 8, 0), 2.6, 'light_core', 8, 4, tall=1.0)
    for i in range(3):
        a = i * TAU / 6
        m.panel(f'glow{i}', (0, 8, 0), (math.cos(a), math.sin(a), 0) if i else (0, 1, 0), (math.sin(a), -math.cos(a), .1) if i else (0, 0, 1), 13, 13, '@lit_hole', '@lit_hole')
    for i in range(4):
        a = i * TAU / 4 + .4
        d = V((math.cos(a), math.sin(a), 0))
        m.leaf(f'leaf{i}', V((0, 8, 2)) + d * 1.6, V((0, 8, 12)) + d * 5, 3.6, d, '@glow_leaf', bend=1, parts=1)
        m.slab(f'tail{i}', V((0, 8, 4)) + d * .8, V((0, 8, 22 + 4 * (i % 2))) + d * .3, .5, .3, d, 'thread_light')
    return m


# ------------------------------------------------------------------ a true return

@highest
def dawn():
    """The bud somebody comes back in, 2.6 blocks. Frames 0 a sprout, 1 shut, whole, 2 it loosens, 3 half open, 4 wide open, 5 its petals hang."""
    def build(m, f):
        open_, high, w = (.02, .05, .16, .55, .98, 1.3)[f], (4, 40, 42, 41, 40, 38)[f], (3, 19, 20, 20, 20, 17)[f]
        k = high / 40
        for i in range(7):                                             # the outer ones
            _petal(m, f'outer{i}', TAU * i / 7, open_, high, w, .5 + 6.4 * k, 0, 5)
        for i in range(6):
            _petal(m, f'inner{i}', TAU * (i + .5) / 6, open_ * .78, high * .9, w * .92, .4 + 4.6 * k, 1.2 * k, 5)
        for i in range(8):                                             # what holds it
            a = TAU * i / 8
            d = V((math.sin(a), 0, math.cos(a)))
            m.leaf(f'calyx{i}', d * 5 * k + (0, 1, 0), d * (9 + 7 * open_) * k + (0, (14 - 9 * open_) * k + .5, 0), .5 + 7.5 * k, d + (0, .5, 0), '@leaf_young', bend=1.2 * k, parts=2)
        for i in range(9):
            a = TAU * i / 9 + .3
            d = V((math.sin(a), 0, math.cos(a)))
            m.root(f'root{i}', [d * 4 * k + (0, 2.4 * k, 0), d * 11 * k + (0, 2.2 * k, 0), d * (18 + 4 * (i % 3)) * k + (0, -.8, 0)], .3 + 1.8 * k, .3, '@root_skin', 5)
        o = ease(.1, .9, open_)
        for i in range(12):                                            # its threads, with a light on each
            a = i * 2.39996
            d = V((math.sin(a), 0, math.cos(a)))
            tip = d * (2 + 9 * o) * k + (0, (17 + 5 * math.sin(i * 1.7)) * k, 0)
            m.root(f'thread{i}', [d * 1.6 * k + (0, 3 * k, 0), d * (2 + 3 * o) * k + (0, 11 * k, 0), tip], .1 + .3 * k, .1, 'pale_wood', 4)
            ball(m, f'pollen{i}', tip, .1 + 1.1 * k, 'light_core', 5, 3)
    return frames('a bud somebody comes back in', 6, build)


def _petal(m, name, a, open_, high, w, base, y0, parts):
    """One great petal: a strip of panels along a bent line; open 0 shut, round its middle, 1 out, 1.3 hanging."""
    d, side = V((math.sin(a), 0, math.cos(a))), V((math.cos(a), 0, -math.sin(a)))
    pts, tilt, p = [], [], d * base + (0, y0 + 1.5, 0)
    for i in range(parts + 1):
        t = i / parts
        q = lerp(.42 - 1.25 * t, 1.2 + .75 * t, min(1.0, open_)) + max(0, open_ - 1) * (1.6 + 2.4 * t)   # from up to outward
        pts.append(p)
        tilt.append(q)
        p = p + (d * math.sin(q) + V((0, math.cos(q), 0))) * high / parts
    for i in range(parts):
        p, q = pts[i], pts[i + 1]
        way = unit(q - p)
        n = unit(np.cross(side, way))
        n = n if n @ d > 0 or way @ d > .7 else -n
        for e in (-1, 1):                                              # two halves, folded along the middle like a boat
            u0, u1 = (0, .5) if e < 0 else (.5, 1)
            fold = math.radians(26)
            across = side * e * math.cos(fold) - n * math.sin(fold)
            face = unit(np.cross(across, way)) * e
            face = face if face @ n > 0 else -face
            flip = np.cross(way, face) @ (side * e) > 0
            v0, v1 = 1 - (i + 1) / parts, 1 - i / parts
            a_, b_ = (u0, u1) if flip == (e > 0) else (u1, u0)
            m.panel(f'{name}_{i}{e}', (p + q) / 2 + across * w / 4, way, face, w / 2 * 1.03, float(np.linalg.norm(q - p)) * 1.05, ('@petal_dawn', a_, v0, b_, v1), ('@petal_dawn', b_, v0, a_, v1))


# ------------------------------------------------------------------ another self

def _face_grid(w, h, deep, rows=6, cols=6):
    out = []
    for r in range(rows + 1):
        y = .5 - r / rows
        out.append([V(((.5 - c / cols) * w * (1 - .3 * max(0, -y * 2) ** 2.4 - .12 * max(0, y * 2) ** 3), 8 + y * h, ((c / cols - .5) * 2) ** 2 * deep + (abs(y) * 2) ** 2.4 * deep * .45 - (1.0 if abs(c / cols - .5) < .2 and abs(y + .04) < .2 else 0))) for c in range(cols + 1)])
    return out


@highest
def self_mask():
    """The face of another self, 0.8 blocks: asleep, white; the half of it on its left breaks away and beneath it is wood, with an eye that is
    open. Frames 0 asleep, 1 it cracks, 2 half awake, 3 all of it."""
    def build(m, f):
        rnd = np.random.RandomState(71)
        rows = cols = 6
        for name, plate_, back, lift in (('awake', '@self_awake', 'wood_dark', .7), ('asleep', '@self_asleep', 'eggshell_in', 0)):
            grid = _face_grid(12.4 - lift, 15.6 - lift, 4.4)
            for r in range(rows):
                for c in range(cols):
                    p = (grid[r][c] + grid[r][c + 1] + grid[r + 1][c] + grid[r + 1][c + 1]) / 4 + (0, 0, lift)
                    up, across = grid[r][c] - grid[r + 1][c] + grid[r][c + 1] - grid[r + 1][c + 1], grid[r][c + 1] - grid[r][c]
                    n = unit(np.cross(across, up)) * 1.0
                    n = n if n[2] < 0 else -n
                    k = 1.0
                    if name == 'asleep':
                        gone = (0, 0, 1, 1)[f] if c >= 3 else (0, 0, 0, 1)[f]
                        loose = .5 * (f == 1) * (c >= 3)
                        d = V((-(c - 2.0) * 1.6, 3 + 5 * rnd.rand() - 2.4 * r, -4 - 4 * rnd.rand())) * (gone * 1.5 + loose * .3)
                        p, k = p + d, 1 - .72 * gone
                        up = _turned(tuple((rnd.rand(3) - .5) * 200 * (gone + loose * .12))) @ up
                        n = unit(n - unit(up) * (unit(up) @ n)) if gone or loose else n
                    m.panel(f'{name}{r}{c}', p, up, n, float(np.linalg.norm(across)) * 1.07 * k, float(np.linalg.norm(grid[r][c] - grid[r + 1][c])) * 1.05 * k,
                            (plate_, c / cols, r / rows, (c + 1) / cols, (r + 1) / rows), back)
        for i in range(8):                                             # twigs for hair on the side that is awake
            o = (.02, .2, .8, 1)[f]
            a = -.2 - i * .24
            d = V((math.sin(a), math.cos(a), .25))
            q = V((math.sin(a) * 5.6, 8 + math.cos(a) * 7.2, 2.4))
            m.root(f'twig{i}', [q, q + d * (.1 + 3 * o), q + d * (.2 + 6.4 * o) + (0, .8 * o, 0)], .1 + .6 * o, .08, '@oak_hide', 4)
            m.leaf(f'leaf{i}', q + d * (.1 + 4 * o), q + d * (.2 + 8.4 * o) + (-1.0 * o, 0, 0), .05 + 2.8 * o, (0, .2, -1), '@leaf_young', parts=1)
    return frames('another self', 4, build)


@highest
def new_grass():
    """What grows where life has been given or born: a round of grass and flowers, 2 blocks. Frames 0 nothing, 1 it is there."""
    def build(m, f):
        rnd = np.random.RandomState(6)
        for i in range(12):
            a, r = i * 2.39996, 13.5 * math.sqrt((i + .5) / 12)
            tuft(m, f'tuft{i}', (math.sin(a) * r, .2, math.cos(a) * r), 9, .1 + f * (6 + 5 * rnd.rand()), i * 50, .1)
    return frames('new grass', 2, build)
