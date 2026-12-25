"""The Life group of key 4: what is given, sewn, opened and boils up.

    needle, scissors, spool    the tools of a surgery, each 10 long, they hang in the air
    seam                       stitches of light, standing before a body; tie: a thread that holds a body up, 48 high, from above
    door                       a round-headed door in a trunk, its bark rolled aside like curtains, 0 shut .. 2 open; light behind it
    knot_eye                   a knot in the wood that looks out, 0 open, 1 shut
    ripple                     rings of a trunk that spread, standing
    shell_skin                 plates of eggshell and bark round a body, 0 apart .. 2 on it
    ribbon                     a ribbon of light round a body, white; mist: a soft round light, white
    bloom_ID                   what springs up in bloom: dog_rose, anemone, bluebell, dandelion; 0 a bud in the ground .. 2 open
    vine_ring                  a wave of roots and shoots, 32 wide, that runs outward
    ring_LINE                  a line of particles.py bent into a flat ring: smoke, wind, leaves, word, blood, thread
    mould, caps, rat, flea     a patch of mould; mushrooms, 0 .. 2; a rat that runs, 0 .. 4 over and over; a flea
"""
import math

import numpy as np

import textures  # noqa: F401
from kit import TAU, Thing, V, ball, ease, facing, frames, grown, lathe, lid, model, named, place, plate, through, unit


# ------------------------------------------------------------------ surgery

@model
def needle():
    m = Thing('a bone needle with a thread of light, 12 long, its point down. Pivot 8,8,8')
    pts = [V((0, y, .5 * math.sin((14 - y) / 12 * math.pi))) for y in np.linspace(14, 2, 7)]
    m.tube('needle', pts, lambda t: .55 - .45 * t ** 1.4, 'eggshell', 5)
    m.panel('eye', (0, 13.2, -.56), (0, 1, 0), (0, 0, -1), .35, 1.2, 'pitch', 'pitch')
    m.thread('thread', through([(0, 13.2, 0), (1.6, 14.2, .5), (2.4, 11.0, 1.2), (4.2, 9.0, .6), (3.6, 5.6, 1.4), (5.4, 3.4, .8)], 9), lambda t: .3 - .14 * t, 'thread_light')
    return m


@model
def scissors():
    def build(m, f):
        g = (6, 24)[f]
        for s in (-1, 1):
            with m.turned(place((0, 0, 0), z=s * g, about=(0, 8, 0))):
                m.fang(f'blade{s}', (s * .4, 8.4, s * .16), (-s * .05, -1, 0), 6.8, 1.6, '@shear_blade', parts=2, thick=.35)
                m.slab(f'arm{s}', (-s * .4, 7.6, s * .16), (-s * 1.0, 11.0, s * .16), .8, .4, (0, 0, -1), 'brass', ext=.1)
                m.root(f'ring{s}', [(-s * 1.1 + 1.25 * math.cos(a), 12.4 + 1.5 * math.sin(a), 0) for a in np.linspace(-math.pi / 2, math.pi * 1.5, 8)], .38, .38, 'brass', 4)
        ball(m, 'bolt', (0, 8, 0), .6, 'gold', 6, 3)
    return frames('small scissors with rings of brass, 13 long, their points down. 0 shut, 1 open. .frames(2).smooth(). Pivot 8,8,8', 2, build)


@model
def spool():
    m = Thing('a spool of spring thread, 6 high, a loose end. Pivot 8,8,8')
    for y, s in ((10.6, 1), (5.4, -1)):
        lathe(m, f'rim{s}', [(2.2, y + .45), (2.2, y - .45)], 'wood_worn', 9)
        for e in (-1, 1):
            lid(m, f'rim{s}{e}', (0, y + .45 * e, 0), 2.0, 'wood', (0, e, 0), segs=9)
    m.helix('thread', 1.7, 6.0, 10.0, 7, .55, 'thread_light', 8)
    m.thread('end', through([(1.7, 6.2, 0), (3.6, 4.8, .3), (3.2, 2.4, .8), (5.2, 1.0, .2)], 6), .26, 'thread_light')
    return m


@model
def seam():
    m = Thing('a seam of light, 12 high, standing before a body: a scar that is sewn, two leaves at its end. Pivot 8,8,8')
    m.stand('seam', '@seam', (0, 8, 0), 6, 13)
    for s in (-1, 1):
        m.leaf(f'leaf{s}', (0, 14.2, -.1), (s * 2.6, 16.2, -.6), 1.7, (0, .3, -1), '@leaf_young', bend=.3, parts=1)
    return m


@model
def tie():
    m = Thing('a thread of light from above that ends in a loop, 48 high. Pivot 8,0,8 = its loop')
    m.thread('thread', through([(0, 48, 0), (.5, 36, .3), (-.4, 22, -.2), (.2, 10, .2), (0, 2, 0)], 9), lambda t: .1 + .3 * t, 'thread_light')
    m.thread('loop', [(1.7 * math.sin(a), .4 + 1.7 * math.cos(a), 0) for a in np.linspace(0, TAU, 8)], .32, 'thread_light')
    return m


# ------------------------------------------------------------------ into the wood

@model
def door():
    def half(y):
        return 7.4 if y < 22 else 7.4 * math.sqrt(max(.02, 1 - ((y - 22) / 9.6) ** 2))

    def build(m, f):
        t = (.04, .55, 1.0)[f]
        for s in (-1, 1):                                                                       # two flaps of bark, rolled back like cloth
            grid = []
            for y in np.linspace(31.4, 0, 9):
                row = []
                for k in np.linspace(0, 1, 4):
                    b = k * 2.0 * t
                    row.append(V((s * (half(y) * t * (1 - .25 * k) + .3 + (1 - t) * half(y) * k + 1.3 * t * math.sin(b)), y, -.6 - 2.9 * t * (1 - math.cos(b)) - .2 * k)))
                grid.append(row)
            m.flap(f'flap{s}', grid, '@bark_skin', back='wood', flip=s < 0)
        hole = [[V((x * half(y) * t, y, -.35)) for x in np.linspace(-1, 1, 4)] for y in np.linspace(31.4, 0, 9)]
        m.flap('hole', hole, 'pitch', back='pitch')
        m.root('lintel', [(x, 22 + 9.8 * math.sqrt(max(0, 1 - (x / 8.2) ** 2)), -.5) for x in np.linspace(-8.1, 8.1, 9)], .9, .9, '@bark_skin', 5)
        for s in (-1, 1):
            m.root(f'post{s}', through([(s * 8.1, 22, -.5), (s * 8.4, 11, -.5), (s * 8.8, 3, -.7), (s * 10.6, 0, -1.6)], 5), .9, .8, '@bark_skin', 5)
    return frames('a door with a round head in a trunk, 32 high, 15 wide, its bark rolled aside like curtains, its back at z 8. 0 a crack .. 2 open. .frames(3).smooth(). Pivot 8,16,8', 3, build)


@model
def door_light():
    m = Thing('the light in the open wood, 14 wide, 30 high, white. .unshaded().seeThrough(). Pivot 8,16,8')
    m.stand('light', '@gloom_light', (0, 16, -.9), 15, 31)
    return m


@model
def knot_eye():
    def build(m, f):
        for i, (r, z) in enumerate(((4.2, .1), (3.2, -.35))):
            m.root(f'ring{i}', [(r * 1.25 * math.cos(a), 8 + r * .8 * math.sin(a) * (1 - .12 * i), z) for a in np.linspace(0, TAU, 11)], .8 - .15 * i, .8 - .15 * i, 'bark', 5)
        m.panel('dark', (0, 8, -.1), (0, 1, 0), (0, 0, -1), 6.4, 4.0, 'pitch')
        ball(m, 'eye', (0, 8, .1), 1.5, 'eggshell', 7, 4)
        m.panel('iris', (0, 8, -1.5), (0, 1, 0), (0, 0, -1), 1.5, 1.7, 'light')
        m.panel('slit', (0, 8, -1.56), (0, 1, 0), (0, 0, -1), .4, 1.6, 'pitch')
        shut = f
        for s in (-1, 1):                                                                       # lids of bark: folds above and below, or over it
            grid = []
            for k in (0, .5, 1):
                grid.append([V((x * 3.3, 8 + s * (2.1 * (1 - x * x * .55) - k * (.6 + 1.5 * shut) * (1 - x * x * .5)), -.4 - 1.6 * (1 - x * x * .7) * math.sin(k * 1.4 + .15))) for x in np.linspace(-1, 1, 6)])
            m.flap(f'lid{s}', grid, 'wood_worn', back='bark', flip=s > 0)
    return frames('a knot in the bark with an eye in it, 10 wide, its back at z 8. 0 open, 1 shut. .frames(2).smooth(). Pivot 8,8,8', 2, build)


@model
def ripple():
    m = Thing('rings of a trunk, 24 wide, standing, white. .seeThrough(). Pivot 8,8,8')
    m.stand('ripple', '@ripple', (0, 8, 0), 24, 24)
    return m


@model
def year_rings():
    m = Thing('what they see who are in the wood: growth rings round the view, open in the middle, 40 wide, standing. .seeThrough(). Pivot 8,8,8')
    m.stand('rings', '@rings', (0, 8, 0), 40, 40)
    return m


@model
def shell_skin():
    rnd = np.random.RandomState(9).rand(60, 3)

    def build(m, f):
        t = (1.0, .4, 0)[f]
        n = 0
        for r in range(6):
            y = 3.5 + r * 5.0
            wide, deep = (4.6, 3.0) if r < 2 else (7.6, 3.4) if r < 5 else (4.8, 4.6)
            for i in range(6):
                a = i * TAU / 6 + r * .52
                d = unit(V((math.cos(a), 0, math.sin(a))))
                q = rnd[n]
                n += 1
                p = V((d[0] * wide, y + (q[0] - .5) * 1.6, d[2] * deep)) + d * (.7 + 9 * t * (.5 + q[1])) + V((0, 3 * t * (q[2] - .3), 0))
                norm = unit(V((d[0] / wide, .05, d[2] / deep)))
                side = unit(np.cross((0, 1, 0), norm))                                         # no two lie the same way round
                turn = n * 2.4
                up = side * math.sin(turn) + np.cross(norm, side) * math.cos(turn)
                m.panel(f'plate{r}{i}', p, up, norm, 7.4 + 1.6 * q[1], 7.4 + 1.6 * q[2], '@shell_plate' if n % 3 else '@bark_plate', '@shell_plate')
    return frames('plates of eggshell and bark round a body, 32 high, for a body 16 wide and 8 deep. 0 apart .. 2 on it. .frames(3).smooth(). Pivot 8,0,8', 3, build)


# ------------------------------------------------------------------ light

@model
def ribbon():
    m = Thing('a ribbon of light round a body, 32 high, 22 wide, one turn and a half, white: tint it. .unshaded().seeThrough(). Pivot 8,0,8')
    n = 22
    for i in range(n):
        t0, t1 = i / n, (i + 1) / n
        a0, a1 = (t * 1.5 * TAU for t in (t0, t1))
        r = lambda t: 10.5 - 3.5 * t
        p, q = V((math.cos(a0) * r(t0), 1 + 30 * t0, math.sin(a0) * r(t0))), V((math.cos(a1) * r(t1), 1 + 30 * t1, math.sin(a1) * r(t1)))
        w = 3.2 * math.sin(math.pi * (t0 + t1) / 2) ** .7 + .2
        out = V((math.cos((a0 + a1) / 2), 0, math.sin((a0 + a1) / 2)))
        m.panel(f'r{i}', (p + q) / 2, q - p, out, w, float(np.linalg.norm(q - p)) * 1.04, ('@ribbon', 0, 0, 1, 1), ('@ribbon', 0, 0, 1, 1))
    return m


@model
def mist():
    m = Thing('a soft round light, 16 wide, standing, white: turn it to who looks. .unshaded().seeThrough(). Pivot 8,8,8')
    m.stand('mist', '@halo', (0, 8, 0), 16, 16)
    return m


# ------------------------------------------------------------------ what springs up in bloom

def _bloom(kind):
    def build(m, f):
        g = (.08, .6, 1.0)[f]
        rnd = np.random.RandomState(len(kind))
        for i in range(4 if kind != 'dog_rose' else 5):                                         # leaves at the foot
            a = i * TAU / 4 + .5
            m.leaf(f'leaf{i}', (math.cos(a) * .4, .1, math.sin(a) * .4), V((math.cos(a) * 4.2, 1.6 + (i % 2) * 1.4, math.sin(a) * 4.2)) * (.12 + .88 * g), 2.2 * (.2 + .8 * g), (0, 1, 0), '@leaf_young' if i % 2 else '@leaf_rose', bend=.6 * g, parts=2)
        for i, (x, z, h) in enumerate(((.4, -.3, 11), (-2.8, .8, 7.6), (2.4, 2.0, 6.4))):
            line = through([(x * .15, 0, z * .15), (x * .7, h * .5, z * .5), (x, h, z)], 4)
            pts = grown(line, .06 + .94 * g)
            m.root(f'stem{i}', pts, .38 * (.4 + .6 * g), .24 * (.4 + .6 * g), 'stem', 4)
            top, open_ = V(pts[-1]), ease(.5, 1, g)
            size = (.15 + .85 * g) * (1.0 if i == 0 else .78)
            lean = unit(V((x * .12 + .15, 1, z * .1 - .45)))
            if kind == 'dog_rose':
                m.petals(f'flower{i}', top, lean, 3.3 * size, 5, '@petal_pink', .2 + .62 * open_, w=2.9 * size, cup=.35, seed=i, parts=2)
                ball(m, f'heart{i}', top + lean * .5 * size, .75 * size, 'gold', 6, 3)
            elif kind == 'anemone':
                m.petals(f'flower{i}', top, lean, 3.0 * size, 7, '@petal_pale', .18 + .7 * open_, w=1.8 * size, cup=.2, seed=i, parts=1)
                ball(m, f'heart{i}', top + lean * .4 * size, .7 * size, 'light', 6, 3)
            elif kind == 'bluebell':
                for j in range(3):                                                              # bells along a bowed stem
                    p = V(pts[-1 - j]) + V((.9 - .9 * (j % 2) * 2, -.2 - .6 * j, -.6)) * size
                    m.petals(f'bell{i}{j}', p, (0, -1, -.25), 2.5 * size, 5, '@petal_mauve', .26 + .2 * open_, w=1.5 * size, cup=.55, seed=j, parts=2, base=.25)
            else:                                                                               # a clock of seeds
                ball(m, f'clock{i}', top + V((0, 1.3, 0)) * size, .7 * size, 'straw', 6, 3)
                for j in range(9):
                    b, c = j * 2.4, math.asin(2 * (j + .5) / 9 - 1)
                    d = V((math.cos(b) * math.cos(c), math.sin(c), math.sin(b) * math.cos(c)))
                    m.panel(f'seed{i}{j}', top + V((0, 1.3, 0)) * size + d * 1.5 * size * (.4 + .6 * open_), d, np.cross(d, (.3, 1, .2)), 1.7 * size, 2.6 * size * (.3 + .7 * open_), '@down', '@down')
        _ = rnd
    return lambda: frames(f'{kind.replace("_", " ")}, 12 high. 0 in the ground .. 2 in bloom. .frames(3).smooth(). Pivot 8,0,8', 3, build)


for _kind in ('dog_rose', 'anemone', 'bluebell', 'dandelion'):
    named('bloom_' + _kind, _bloom(_kind))


@model
def vine_ring():
    m = Thing('a wave of roots and shoots, 32 wide, 7 high: a ring that is scaled outward. Pivot 8,0,8')
    rnd = np.random.RandomState(6)
    n = 26
    for i in range(n):
        a = i * TAU / n
        d, side = V((math.cos(a), 0, math.sin(a))), V((-math.sin(a), 0, math.cos(a)))
        h = 3.4 + 3.0 * rnd.rand()
        pts = through([d * 12.6 + (0, -.8, 0), d * 14.0 + (0, h * .75, 0) + side * (rnd.rand() - .5), d * 15.6 + (0, h, 0) + side * 1.4, d * 17.0 + (0, h * .55, 0) + side * 2.2], 5)
        m.root(f'root{i}', pts, .75, .14, '@root_skin' if i % 3 else '@root_dark', 4)
        if i % 2:
            p = V(pts[3])
            m.leaf(f'leaf{i}', p, p + d * 1.8 + (0, 1.6, 0), 1.6, (0, 1, 0), '@leaf_young', bend=.3, parts=1)
    return m


# ------------------------------------------------------------------ vermin and mould

@model
def mould_():
    m = Thing('a patch of mould, 16 wide, flat. .seeThrough(). Pivot 8,0,8')
    m.panel('mould', (0, .1, 0), (0, 0, -1), (0, 1, 0), 16, 16, '@mould')
    return m


@model
def caps():
    def build(m, f):
        g = (.08, .7, 1.0)[f]
        for i, (x, z, h, r, lean) in enumerate(((0, 0, 7.6, 2.9, .5), (3.4, 1.2, 4.8, 2.0, 1.1), (-3.0, -1.2, 5.6, 2.2, -.8), (1.0, -3.4, 3.4, 1.5, .4), (-1.4, 3.4, 3.0, 1.4, -.4))):
            open_ = ease(.4, 1, g)
            pts = through([(x, -.2, z), (x + lean * .3, h * .55 * g, z), (x + lean * g, h * g, z - .2)], 3)
            m.tube(f'stalk{i}', pts, lambda t: (.62 - .2 * t) * r / 2.4 * (.4 + .6 * g), 'eggshell', 5)
            top, k = V(pts[-1]), (.3 + .7 * g)
            with m.turned(place(tuple(top), z=-lean * 9, x=-6)):
                rr = r * (.55 + .45 * open_) * k
                lathe(m, f'cap{i}', [(rr * .25, 1.5 * k * r / 2.4), (rr * .72, 1.05 * k * r / 2.4), (rr, .1), (rr * .96, -.35 * k)], 'cap', 7)
                lid(m, f'cap_top{i}', (0, 1.5 * k * r / 2.4, 0), rr * .24, 'cap', segs=7)
                lid(m, f'gill{i}', (0, -.2 * k, 0), rr * .86, 'gill', (0, -1, 0), segs=7)
    return frames('mushrooms that shoot up, 9 high, 10 wide. 0 .. 2. .frames(3).smooth(). Pivot 8,0,8', 3, build)


@model
def rat():
    def build(m, f):
        q = f * TAU / 4
        arch = .7 * math.sin(q)
        line = [V((0, 2.6, 4.6)), V((0, 3.4 + arch, 2.0)), V((0, 3.1 + arch * .4, -1.4)), V((0, 2.9, -3.8))]
        lathe_r = (1.5, 2.15, 1.75, 1.35)
        m.tube('body', through(line, 6), lambda t: float(np.interp(t, (0, .33, .66, 1), lathe_r)), 'fur', 7, squash=.92)
        head = V((0, 3.0, -5.2 - .3 * math.cos(q)))
        m.tube('head', [head + (0, .15, 1.4), head + (0, .1, 0), head + (0, -.35, -1.9)], lambda t: (1.35, 1.2, .35)[round(t * 2)], 'fur', 6)
        ball(m, 'nose', head + (0, -.35, -2.1), .3, 'mauve', 5, 3)
        for s in (-1, 1):
            m.panel(f'ear{s}', head + (s * 1.1, 1.35, .5), (s * .45, 1, .1), (s * .3, .1, -1), 1.25, 1.35, 'mauve', 'fur')
            m.panel(f'eye{s}', head + (s * .82, .45, -.85), (0, 1, .2), (s, .1, -.75), .42, .42, 'light_core')
            for k in range(2):
                m.thread(f'whisker{s}{k}', [head + (s * .4, -.3, -1.5), head + (s * 1.9, -.2 + .5 * k, -1.9)], .1, 'fur_pale')
        for i, (s, z) in enumerate(((-1, -2.6), (1, -2.6), (-1, 2.4), (1, 2.4))):
            ph = q + (0 if z < 0 else math.pi) + (.6 if s > 0 else 0)
            hip = V((s * 1.2, 2.4, z))
            foot = V((s * 1.5, .15 + .9 * max(0, math.cos(ph)), z + 1.7 * math.sin(ph)))
            m.tube(f'leg{i}', [hip, foot], lambda t: .6 - .3 * t, 'fur', 4)
            m.slab(f'foot{i}', foot + (0, 0, .2), foot + (0, -.05, -1.0), .6, .25, (0, 1, 0), 'mauve', ext=0)
        m.thread('tail', through([(0, 2.4, 5.0), (.6 * math.sin(q), 1.4, 7.4), (-1.0 * math.sin(q), 1.6, 10.0), (.9 * math.sin(q + 1), 1.2, 12.6)], 6), lambda t: .42 - .28 * t, 'mauve')
    return frames('a rat that runs, 19 long with its tail, 5 high, its nose to the north. 0 .. 4 over and over (4 is 0 again). .frames(5).smooth(). Pivot 8,0,8', 5, build)


@model
def flea():
    m = Thing('a flea, 5 long, its front to the north. Pivot 8,0,8')
    ball(m, 'body', (0, 2.2, .6), 1.5, 'wood_dark', 6, 4, .06, 1, .9)
    ball(m, 'head', (0, 2.0, -1.2), .9, 'wood', 5, 3)
    for s in (-1, 1):
        m.panel(f'eye{s}', (s * .6, 2.3, -1.85), (0, 1, 0), (s * .5, 0, -1), .4, .4, 'light_core')
        for i, (z, up, back) in enumerate(((-.8, 2.2, -1.8), (.2, 2.4, 1.2), (1.2, 4.0, 3.8))):
            knee = V((s * 2.0, up, z + back * .4))
            m.slab(f'leg{s}{i}', (s * .8, 2.0, z), knee, .4, .4, (0, 0, -1), 'wood')
            m.slab(f'shin{s}{i}', knee, (s * 2.4, .1, z + back), .25, .25, (0, 0, -1), 'wood_dark')
    return m


# ------------------------------------------------------------------ rings that run outward: the lines of particles.py bent into a flat ring

def _ring(line, repeat, wide):
    def made():
        m = Thing(f'{line} bent into a flat ring, 32 wide, what is below in the picture outside: scale it outward. .unshaded().seeThrough(). Pivot 8,0,8')
        n = 32
        for i in range(n):
            a0, a1 = i * TAU / n, (i + 1) * TAU / n
            a = (a0 + a1) / 2
            out = V((math.cos(a), 0, math.sin(a)))
            r0, r1 = 16 * (1 - wide), 16
            u0, u1 = (i * repeat / n) % 1, ((i * repeat / n) % 1) + repeat / n
            long = 2 * r1 * math.tan(math.pi / n) * 1.01
            # the picture's top points to the middle
            m.panel(f'r{i}', out * (r0 + r1) / 2 + (0, .1, 0), -out, (0, 1, 0), long, r1 - r0, ('@' + line, u0, 0, u1, 1), ('@' + line, u1, 0, u0, 1))
        return m
    return made


import particles  # noqa: E402  its lines

for _name, _repeat, _wide in (('smoke', 2, .42), ('wind', 2, .3), ('leaves', 4, .2), ('word', 2, .2), ('blood', 4, .3), ('thread', 4, .1)):
    _fn = particles.PICS['line_' + _name]
    _fn.__name__ = 'line_' + _name
    plate(_fn)
    named('ring_' + _name, _ring('line_' + _name, _repeat, _wide))
