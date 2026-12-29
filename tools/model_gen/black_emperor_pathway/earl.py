"""Shelf 'earl': key 6. He takes what is already there, a state, a deed, a law, and makes more of it than was meant."""
import math

import numpy as np

import emblems as em
from barbarian import great_fist
from common import clumps, ground_cracks, ground_ring, rings, shards, slabs_up, splash_star, stamp
from kit import TAU, V, Thing, add, ball, ease, frames, front_to, lathe, lerp, lid, place, polar, shelf, states, unit

earl = shelf('earl')


# ------------------------------------------------------------------ Exploit

@earl
def exploit():
    """Exploit: a small press that gets everything out of an orange, and then some. Frames 0 open, 1 2 pressed, 3 nothing left."""
    def build(m, f):
        k = (0, .45, .8, 1.0)[f]
        m.brick('base', (-6, 0, -5), (6, 1.8, 5), 'black_stone')
        m.brick('baser', (-6.4, 1.2, -5.4), (6.4, 1.9, 5.4), 'gold')
        for s in (-1, 1):
            m.limb(f'p{s}', [(s * 5.2, 1.6, 0), (s * 5.2, 20, 0)], .75, .75, 'gold_dark', 8, n=1)
            m.stud(f'pk{s}', (s * 5.2, 21, 0), 1.2, 'gold')
        m.brick('beam', (-6.2, 18, -1.6), (6.2, 20, 1.6), 'gold')
        m.badge('cr', '@gold_crown', (0, 19, -1.9), 3.6, .6)
        lathe(m, 'bowl', [(4.4, 5), (3.6, 3), (1.8, 2)], 'silver', 12, back='silver_dark')
        lid(m, 'juice', (0, 2.6 + 2.0 * k, 0), 3.0 + 1.2 * k, 'light_gold', segs=12)
        y = 12.6 - 4.2 * k                                               # the plate comes down
        lathe(m, 'plate', [(3.4, y + 1.2), (3.8, y)], 'black_iron', 12)
        lid(m, 'platet', (0, y + 1.2, 0), 3.4, 'black_iron', segs=12)
        lid(m, 'plateb', (0, y, 0), 3.8, 'black_iron', (0, -1, 0), 12)
        m.limb('screw', [(0, y + 1.2, 0), (0, 23 - 2.6 * k, 0)], .8, .8, 'silver_dark', 8, n=1)
        for i in range(5):
            m.ring_of(f'th{i}', (0, y + 2.2 + i * 1.5, 0), 1.0, .4, .35, 'silver', 10, (.18, 1, 0))
        with m.turned(place((0, 23.2 - 2.6 * k, 0), y=70 * f)):
            m.limb('bar', [(-4.6, 0, 0), (4.6, 0, 0)], .5, .5, 'wood', 6, n=1)
            for s in (-1, 1):
                m.stud(f'bk{s}', (s * 4.9, 0, 0), .9, 'gold')
        top = y
        r = 2.9 + 1.0 * k
        lathe(m, 'orange', [(r * .5, top), (r, lerp(5, top, .68)), (r * .96, lerp(5, top, .3)), (r * .45, 5)], 'orange', 10)
        for i in range(8):                                               # what comes out of it
            a = i / 8 + .06
            m.ray(f'j{i}', polar(a, r * .8, lerp(5, top, .4)), polar(a, r + .3 + 5.5 * k, lerp(5, top, .4) + 1.6 - 4 * k * (i % 2)), 1.4 * k + .1, 'light_gold', .5, polar(a, .3, 1), parts=3, end=.08)
            ball(m, f'd{i}', tuple(polar(a + .04, 3 + 3.6 * k, 6.4 - 1.4 * (i % 3) * k)), .1 + .5 * k, 'light_gold', 5, 3)
    return frames('getting more out of it than was meant', 4, build)


def sandglass(m, name, low, top, look='gold', full=.6, waist=.5, c=(0, 0)):
    """A sandglass from y low to y top."""
    x, z = c
    h = top - low
    mid = (top + low) / 2
    for y, d in ((low, 1), (top, -1)):
        lathe(m, f'{name}l{d}', [(3.9, y + .6), (4.1, y), (3.9, y - .6)], look, 10, cx=x, cz=z)
        lid(m, f'{name}u{d}', (x, y + .6, z), 3.9, look, segs=10)
        lid(m, f'{name}d{d}', (x, y - .6, z), 3.9, 'gold_dark', (0, -1, 0), 10)
    g = [(2.8, .94), (2.9, .8), (1.9, .62), (waist, .5), (1.9, .38), (2.9, .2), (2.8, .06)]
    lathe(m, name + 'g', [(r, low + h * t) for r, t in g], 'glass', 8, cx=x, cz=z)
    lathe(m, name + 's', [(2.3, low + h * lerp(.62, .84, full)), (1.5, low + h * .6), (.3, mid)], 'gold_bright', 8, cx=x, cz=z)
    lathe(m, name + 'h', [(.3, low + h * lerp(.3, .1, full)), (2.4, low + .7)], 'gold_bright', 8, cx=x, cz=z)
    return mid


@earl
def exploit_longer():
    """A state that lasts three times as long: a sandglass pulled out like dough. Frames 0 1 2."""
    def build(m, f):
        top = (12, 21, 31)[f]
        sandglass(m, 'g', .6, top, full=.8 - .15 * f, waist=(.6, .45, .3)[f])
        for i in range(3):
            y = lambda q: .6 + (top - .6) * q
            for s in (-1, 1):
                x = s * (3.7 + 0 * i)
                m.slab(f'p{i}{s}', (x, y((i + 1) / 3), 0), (x, y(i / 3), 0), .7, .7, (0, 0, -1), 'gold_dark', ext=.05)
                m.stud(f'k{i}{s}', (x, y((i + .5) / 3), 0), .75, 'gold')
        for s, yy in ((1, top + 1.6), (-1, -1.0)):
            for q in (-1, 1):
                m.ray(f'a{s}{q}', (q * 5.4, yy - s * 1.6, 0), (q * 5.4, yy + s * (2 + 1.5 * f), 0), 2.4, 'light_gold', .5, parts=4)
    return frames('three times as long', 3, build)


@earl
def exploit_over():
    """A state that is over now: the sandglass is cut in two and the sand runs out. Frames 0 1 2."""
    def build(m, f):
        k = (0, .5, 1.0)[f]
        with m.turned(place((0, 0, 0), z=-26 * k, about=(-4, 0, 0))):    # the lower half
            lathe(m, 'l', [(3.9, 1.2), (4.1, .6), (3.9, 0)], 'gold', 10)
            lid(m, 'lt', (0, 1.2, 0), 3.9, 'gold', segs=10)
            lathe(m, 'lg', [(.6, 6.4), (2.0, 5.0), (3.0, 3.0), (2.8, 1.2)], 'glass', 8)
            lathe(m, 'lh', [(.3, 3.8), (2.4, 1.3)], 'gold_bright', 8)
            for s in (-1, 1):
                m.brick(f'lp{s}', (s * 3.7 - .35, 1, -.35), (s * 3.7 + .35, 6 + s * .8, .35), 'gold_dark')
        with m.turned(place((5 * k, 6.4 + 1.6 * k, -2 * k), z=38 * k, x=-14 * k)):
            lathe(m, 'u', [(3.9, 6.6), (4.1, 6), (3.9, 5.4)], 'gold', 10)
            lid(m, 'ut', (0, 6.6, 0), 3.9, 'gold', segs=10)
            lathe(m, 'ug', [(2.8, 5.4), (3.0, 3.6), (2.0, 1.6), (.6, .1)], 'glass', 8)
            lathe(m, 'us', [(2.3, 3.4), (1.5, 1.4), (.3, .2)], 'gold_bright', 8)
            for s in (-1, 1):
                m.brick(f'up{s}', (s * 3.7 - .35, .2 + s * .8, -.35), (s * 3.7 + .35, 5.6, .35), 'gold_dark')
        a, b = V((-10, 9.6, -4.8)), V((10, 3.8, -4.8))                   # the stroke of the pen
        end = lerp(a, b, (.2, 1, 1)[f])
        m.slab('cut', end, a, (.9, 1.3, .5)[f], .4, (0, 0, -1), 'ink_red')
        for i in range(10):
            p = V((3 + (i % 5 - 2) * .9 * (1 + k), 6 - i * .55 * k * 1.1, -.4 * (i % 3)))
            m.brick(f'g{i}', tuple(p - .28), tuple(p + .28), 'gold_bright')
    return frames('it is over', 3, build)


@earl
def endless_cup():
    """The cup that does not get empty. Frames 0 1: it runs over and over."""
    def build(m, f):
        lathe(m, 'cup', [(4.6, 13), (4.4, 9.4), (3.0, 7), (1.0, 6)], 'gold', 12, back='gold_dark')
        lathe(m, 'stem', [(1.0, 6), (.7, 4), (1.1, 2.4), (3.4, .9), (3.6, 0)], 'gold', 12)
        lid(m, 'foot', (0, 0, 0), 3.6, 'gold_dark', (0, -1, 0), 12)
        m.ring_of('r', (0, 12.6, 0), 4.7, .8, .5, 'gold_dark', 16)
        lid(m, 'wine', (0, 12.7, 0), 4.3, 'ink_red', segs=12)
        for i in range(6):
            a = i / 6 + f / 12
            m.limb(f'd{i}', [polar(a, 4.4, 12.9), polar(a, 5.4, 12.0), polar(a, 5.5, 7.4 - (i * 3) % 5)], .75, .55, 'ink_red', 5, n=5)
            ball(m, f'e{i}', tuple(polar(a, 5.6, 4.4 - (i * 3) % 4 - f * .8)), .6, 'ink_red', 5, 3)
        for i in range(3):                                               # where it keeps coming from
            pts = [polar(i / 3 + t * .11 + f * .06, 1.2 + 1.4 * math.sin(math.pi * t / 5), 13 + t * 1.6) for t in range(6)]
            m.limb(f's{i}', pts, .8, .3, 'ink_red', 5, n=6)
    return frames('it does not get empty', 2, build)


# ------------------------------------------------------------------ Magnify

@earl
def magnifier():
    """Magnify: a great ring of tarnished gold through which the next deed comes out larger. Remade from the Duke's mark. The deed passes along Z."""
    m = Thing('a ring that magnifies the next deed')
    c = V((0, 16, 0))
    for i in range(28):
        a0, a1 = i / 28 * TAU, (i + 1) / 28 * TAU
        for q, (r, w, d, look, z) in enumerate(((13.4, 2.6, 2.6, 'gold' if i % 7 else 'gold_bright', 0), (11.6, .8, 3.4, 'gold_dark', 0), (15.4, .7, 1.2, 'silver_dark', .4))):
            p, e = (c + V((math.sin(a) * r, math.cos(a) * r, z)) for a in (a0, a1))
            m.slab(f'o{q}{i}', p, e, w, d, (0, 0, -1), look, ext=.12)
        if i % 2 == 0:
            d = V((math.sin(a0), math.cos(a0), 0))
            m.slab(f't{i}', c + d * 13.0 + (0, 0, -1.35), c + d * 14.4 + (0, 0, -1.35), .4, .2, (0, 0, -1), 'ink')
    for i in range(9):                                                   # the lens, thick in the middle
        y = -10 + 20 * (i + .5) / 9
        half = math.sqrt(11.2 ** 2 - y * y)
        m.brick(f'g{i}', (-half, 16 + y - 1.12, -.2 - .5 * (1 - abs(y) / 11)), (half, 16 + y + 1.12, .2 + .5 * (1 - abs(y) / 11)), 'glass')
    for i in range(7):                                                   # small print that swells as it passes
        y = (i - 3) * 2.8
        half = math.sqrt(9.6 ** 2 - y * y)
        w = 1.5 * (1 - abs(i - 3) / 4.4)
        m.brick(f'l{i}', (-half * .9, 16 + y - w / 2, -1.0), (half * (.9 if i % 2 else .6), 16 + y + w / 2, -.8), 'gold_bright' if i == 3 else 'light_gold')
    m.badge('cr', '@gold_crown', (0, 32.4, 0), 7, 1.4)
    for i in range(4):
        a = (i + .5) / 4 * TAU
        d = V((math.sin(a), math.cos(a), 0))
        m.ray(f's{i}', c + d * 15, c + d * 19.6, 3.0, 'gold', 1.0, parts=3)
    return m


@earl
def execution():
    """A magnified blow through a loophole: an execution. A black blade with a gold edge comes down between two posts of ruled lines. Frames 0 1 2."""
    def build(m, f):
        y = (31, 13, 2.4)[f]
        for s in (-1, 1):
            m.brick(f'p{s}', (s * 11 - 1, 0, -1.4), (s * 11 + 1, 42, 1.4), 'ruled_stone')
            m.brick(f'pf{s}', (s * 11 - 1.8, 0, -2.4), (s * 11 + 1.8, 2, 2.4), 'gold')
            m.brick(f'ph{s}', (s * 11 - 1.6, 41, -2), (s * 11 + 1.6, 43, 2), 'gold')
        m.brick('beam', (-12, 43, -1.6), (12, 45.4, 1.6), 'black_stone')
        m.badge('cr', '@gold_crown', (0, 47.4, 0), 7, 1.2)
        n = 8                                                            # a slanting blade
        for i in range(n):
            x0, x1 = 9.8 - 19.6 * i / n, 9.8 - 19.6 * (i + 1) / n
            low = y + 6.4 * i / n
            m.brick(f'b{i}', (x1, low + 1.0, -.5), (x0, y + 13, .5), 'black_iron')
            m.slab(f'e{i}', (x0, low, 0), (x1, low + .8, 0), 1.5, .5, (0, 0, -1), 'gold_bright', ext=.1)
        m.brick('back', (-9.9, y + 11.8, -.9), (9.9, y + 13.6, .9), 'gold')
        for i in range(7):                                               # the lines it leaves in the air
            x = (i - 3) * 2.8
            m.slab(f'l{i}', (x, min(42, y + 15 + (0, 14, 17)[f] * (.7 + .3 * (i % 2))), 0), (x, y + 14, 0), .8, .3, (0, 0, -1), 'light_gold')
        ground_cracks(m, 'g', 8, (2, 6, 24)[f], (.2, .8, 2.4)[f], 'black_stone', 3)
        ground_cracks(m, 'h', 8, (2, 5, 17)[f], (.1, .4, 1.1)[f], 'light_gold', 3, y=.42, depth=.3)
    return frames('an execution', 3, build)


@earl
def far_grab():
    """A magnified grab: a hand of ruled stone, 2 blocks wide, takes somebody 48 blocks away. Frames 0 open, 1 2 closing, 3 closed. Its wrist is at the back; far_grab_arm goes on from there."""
    def build(m, f):
        great_fist(m, 'h', (0, 8, 15), (0, 0, -1), (0, -1, 0), 27, (.02, .28, .62, .96)[f], (1.5, 1.2, .8, .4)[f])
    return frames('a hand that reaches', 4, build)


@earl
def far_grab_arm():
    """One block of the arm behind far_grab, along Z. Repeat or stretch it between him and the hand."""
    m = Thing('one block of an arm of ruled lines')
    for i in range(10):
        a = i / 10
        p = V((math.sin(a * TAU) * 5.2, 8 + math.cos(a * TAU) * 5.2, 0))
        d = p - (0, 8, 0)
        m.slab(f'l{i}', p + (0, 0, 8), p - (0, 0, 8), (1.7, .7)[i % 2], .6, d, ('ruled_stone', 'light_gold')[i % 2], ext=0)
    for z in (-5, 3):
        m.ring_of(f'r{z}', (0, 8, z), 5.6, .7, .9, 'gold', 14, (0, 0, 1))
    return m


@earl
def hurricane():
    """A magnified swing at nothing: a hurricane lying on its side. 8 blocks long, it opens to the front. Repeat it for its 24 blocks. Frames 0 1 2 turn."""
    def build(m, f):
        n = 9
        for q in range(4):                                               # four bands that wind forward
            pts = []
            for j in range(28):
                u = j / 27
                a = q / 4 + u * 2.3 + f / 12
                r = 7 + 24 * u ** 1.3 + 1.5 * math.sin(j * 1.3 + q)
                pts.append(V((math.sin(a * TAU) * r, 32 + math.cos(a * TAU) * r, 62 - 124 * u)))
            for j in range(27):
                a, b = pts[j], pts[j + 1]
                out = V((a[0], a[1] - 32, 0))
                w = 3 + 6 * j / 27
                m.slab(f'b{q}{j}', a, b, w * 1.6, .7, out, 'wind' if q % 2 else 'dust_air', ext=.6)
                m.slab(f'l{q}{j}', a + unit(out) * .8, b + unit(out) * .8, w * .22, .5, out, 'light_gold' if q % 2 else 'gold', ext=.2)
        rnd = np.random.RandomState(7)
        for i in range(18):                                              # leaves, tiles, stones it carries
            u, a = rnd.rand(), rnd.rand() + f / 9
            r = 9 + 23 * u ** 1.3
            with m.turned(place((math.sin(a * TAU) * r, 32 + math.cos(a * TAU) * r, 58 - 116 * u), x=rnd.rand() * 180 + f * 60, y=rnd.rand() * 180, z=f * 40)):
                if i % 3 == 0:
                    m.tile(f'c{i}', (0, 0, 0), 5, face='@tile_wrong', thick=.8)
                else:
                    m.brick(f'c{i}', (-2, -1.4, -1.2), (2, 1.4, 1.2), ('rubble', 'earth')[i % 2])
    return frames('a hurricane on its side', 3, build)


@earl
def quake_rose():
    """A magnified gift: the ground quakes where it falls, and it goes on standing in the middle. 10 blocks wide. Frames 0 lands, 1 quakes, 2 settles."""
    def build(m, f):
        k = (.12, 1.0, .7)[f]
        for q, (r, n, s, h) in enumerate(((22, 9, 19, 5), (44, 15, 19, 9), (67, 21, 19, 6))):
            slabs_up(m, f'a{q}', n, r + 3 * k, s, (6, 34 - q * 6, 20 - q * 3)[f], 'earth', 'rubble', 3 + q, 4, y=.6 + h * k * (1.2 if q == f - 0 else .7))
        ground_cracks(m, 'g', 12, 82 * (.4, 1, 1)[f], 5, 'light_gold', 5, y=.6, depth=.6, kinks=6)
        places = [(polar(i / 20 + .02, 14 + (i * 13) % 50, 3), polar(i / 20 + .02, 8 + i % 5 * 3, 22 + (i * 7) % 26)) for i in range(20)]
        shards(m, 's', places, (.05, 1, 1.3)[f], ('rubble', 'earth', 'dust'), seed=2, size=(3, 7), thick=3.4, fall=(0, 6, 36)[f])
        y = 5 + (6, 3, 0)[f]                                             # the rose, untouched
        with m.turned(place((0, y, 0), size=2.1)):
            m.limb('st', [(0, -3, 0), (.6, 6, 0), (0, 15, 0)], .9, .8, 'stem', 6, n=4)
            for s in (-1, 1):
                m.ray(f'le{s}', (0, 4 + s, 0), (s * 7, 8 + s, -1), 4.4, 'stem', .5, (0, .4, -1), parts=4)
            m.rose('r', (0, 16, 0), (0, 1, -.2), 7.4, .85, 'rose_black', 'rose_black', 4, sepals=False)
        ground_ring(m, 'o', 8 + 72 * k, 2.2, 'gold', 40, .8, .6, .35)
    return frames('the ground quakes under a gift', 3, build)


@earl
def cannonball():
    """A magnified throw: whatever it was, it is a cannonball now. It flies to the front."""
    m = Thing('a cannonball')
    ball(m, 'b', (0, 8, 0), 6, 'black_iron', 10, 6)
    for i in range(2):
        m.ring_of(f'r{i}', (0, 8, 0), 6.0, 1.3, .8, 'gold', 20, ((1, 0, 0), (0, 1, 0))[i])
    m.badge('cr', '@gold_crown', (0, 8, -6.7), 5.6, .7)
    for i in range(9):
        a = i / 9 * TAU
        d = V((math.sin(a), math.cos(a), 0))
        root = V((0, 8, 2)) + d * 5.4
        m.ray(f'f{i}', root, V((0, 8, 0)) + d * 3.6 + (0, 0, 17 + (i * 5) % 8), 3.0, 'flame' if i % 3 else 'light_gold', .7, d, parts=4)
    clumps(m, 'd', [((math.sin(i * 2.4) * 3, 8 + math.cos(i * 2.4) * 3, 14 + i * 3.4), 3.8 - .3 * i) for i in range(5)], 'smoke', 3)
    return m


@earl
def great_shield():
    """A magnified shield: it covers everyone 6 blocks behind it. 4 blocks wide, 4 high. Frames 0 rises, 1 stands."""
    def build(m, f):
        k = (.35, 1)[f]
        w, h = 30, 56 * k
        cols, rows = 8, 8
        at = lambda u, v: V((-u * w, 3 * k + v * h, -16 + 11 * u * u - 2.5 * math.sin(math.pi * v)))
        shape = lambda v: 1 - .5 * ease(.34, 0, v) ** 1.6 - .08 * ease(.86, 1, v)
        for j in range(rows):
            for i in range(cols):
                u0, u1, v0, v1 = -1 + 2 * i / cols, -1 + 2 * (i + 1) / cols, j / rows, (j + 1) / rows
                vm = (v0 + v1) / 2
                p = at((u0 + u1) / 2 * shape(vm), vm)
                n = V((-.36 * (u0 + u1) / 2 * 2, 0, -1))
                m.panel(f'p{i}{j}', p, (0, 1, 0), n, 2 * w / cols * shape(vm) * 1.06, h / rows * 1.02, 'black_iron', 'wood', 1.6, 'gold_dark')
        for i in range(12):                                              # its rim
            for s in (-1, 1):
                v0, v1 = i / 12, (i + 1) / 12
                m.slab(f'r{s}{i}', at(s * shape(v0) * 1.02, v0), at(s * shape(v1) * 1.02, v1), 2.6, 3, (0, 0, -1), 'gold', ext=.4)
        for q, v in enumerate((.0, 1.0)):
            for i in range(8):
                u0, u1 = -1 + .25 * i, -.75 + .25 * i
                m.slab(f't{q}{i}', at(u0 * shape(v), v), at(u1 * shape(v), v), 2.6, 3, (0, 0, -1), 'gold', ext=.4)
        for i in range(5):                                               # ruled lines that bend round its boss
            v = .24 + i * .15
            for j in range(8):
                u0, u1 = (-.86 + 1.72 * (j + q) / 8 for q in (0, 1))
                bow = lambda u: .07 * math.exp(-(u / .4) ** 2) * (1 if i > 2 else -1 if i < 2 else 0)
                m.slab(f'l{i}{j}', at(u0 * shape(v), v + bow(u0)) + (0, 0, -1.4), at(u1 * shape(v), v + bow(u1)) + (0, 0, -1.4), 1.2, .8, (0, 0, -1), 'light_gold' if i % 2 else 'gold')
        m.badge('cr', '@gold_crown', (0, 3 * k + h * .54, -21.5), 19 * (.5 + .5 * k), 2.2)
    return frames('a shield for everyone behind it', 2, build)


# ------------------------------------------------------------------ Bestow: four masks

def mask(m, look, trim, lift=0.0, brow=(0, 0), eye=(.12, .3), mouth=((-.3, -.5), (0, -.56), (.3, -.5)), lip=.5, w=11.0, h=14.0, tears=0):
    """A mask on a black ribbon. brow: how far its inner and outer ends are raised; eye: height and width of the hole; mouth: a line of (u, v)."""
    c, deep = V((0, 8.5, 1.5)), 5.4

    def z(u, v):
        au = abs(u)
        out = math.sqrt(max(0, 1 - (au * .92) ** 2)) * math.sqrt(max(0, 1 - (v * .8) ** 2))
        out += .3 * math.exp(-(u / .15) ** 2) * ease(.4, -.2, v) * ease(-.34, -.22, v)
        out -= .16 * math.exp(-((au - .42) / .2) ** 2 - ((v - .2) / .15) ** 2)
        out += .12 * math.exp(-((au - .4) / .34) ** 2 - ((v - .44) / .1) ** 2)
        return out

    wide = lambda v: (1 - .3 * ease(.1, -1, v)) * max(.3, (1 - min(1, abs(v)) ** 2.8) ** .45)
    at = lambda u, v, f=0.0: c + V((-u * w / 2 * wide(v), v * h / 2, -z(u, v) * deep - f))
    cols, rows = 8, 11
    m.skin('f', [[at(-1 + 2 * j / cols, 1 - 2 * i / rows) for j in range(cols + 1)] for i in range(rows + 1)], look, closed=False, lap=1.08, lap_h=1.08)
    for s in (-1, 1):
        for i in range(4):                                               # the holes of the eyes
            u = s * (.42 + (i - 1.5) * eye[1] / 4)
            tall = eye[0] * math.sqrt(1 - ((i - 1.5) / 2.2) ** 2)
            m.panel(f'e{s}{i}', at(u, .2, .95), (0, 1, 0), (0, 0, -1), w * eye[1] / 7.4, h * tall, 'mouth')
        m.thread(f'b{s}', [at(s * .16, .4 + brow[0], .5), at(s * .44, .47 + (brow[0] + brow[1]) / 2, .8), at(s * .74, .4 + brow[1], .4)], .75, trim)
        m.slab(f'r{s}', (s * 5.8, 11.4, 2.4), (s * 10.4, 8 + lift, 4.4), 1.4, .2, (0, 0, -1), 'velvet')
        m.slab(f'q{s}', (s * 10.2, 8.2 + lift, 4.4), (s * 12.4, 3.4 + lift, 3.6), 1.4, .2, (0, 0, -1), 'velvet')
        for i in range(tears):
            p = at(s * .42, -.02 - i * .16, .5)
            m.stud(f't{s}{i}', p, .5 - .08 * i, 'silver')
    pts = [at(u, v, .5) for u, v in mouth]
    m.thread('m', pts, lip, 'mouth')
    side = [at(1, v, -.2) for v in np.linspace(1, -1, 12)]
    edge = side + [p * (-1, 1, 1) for p in side[::-1]]
    edge.append(edge[0])
    for i in range(24):
        m.slab(f'g{i}', edge[i], edge[i + 1], .7, 1.0, (0, 0, -1), trim, ext=.1)
    return at


@earl
def mask_money():
    """Bestow: Money. A golden mask with coins for eyes and a greedy smile. After the Duke's mask of feelings."""
    m = Thing('a mask: nothing matters but money')
    at = mask(m, 'gold', 'gold_dark', 0, (.02, .1), (.1, .24), ((-.42, -.4), (-.2, -.56), (0, -.6), (.2, -.56), (.42, -.4)), .8)
    for s in (-1, 1):
        p = at(s * .42, .2, 1.5)
        with m.turned(place(tuple(p))):
            for i in range(6):
                y0, y1 = -1.6 + 3.2 * i / 6, -1.6 + 3.2 * (i + 1) / 6
                half = math.sqrt(1.6 ** 2 - (min(abs(y0), abs(y1))) ** 2) * .96
                m.brick(f'c{s}{i}', (-half, y0, -.35), (half, y1, .35), 'gold_bright')
            m.badge(f'k{s}', '@gold_crown', (0, 0, -.5), 1.9, .25)
    for i in range(4):
        m.brick(f'th{i}', tuple(at((i - 1.5) * .13, -.62, 1.0) - (.3, .3, .1)), tuple(at((i - 1.5) * .13, -.55, 1.0) + (.3, .3, .2)), 'gold_bright')
    return m


@earl
def mask_impatience():
    """Bestow: Impatience. A mask of old paper with teeth on edge and the hands of a clock on its brow."""
    m = Thing('a mask: it cannot wait')
    at = mask(m, 'paper_old', 'ink_red', .8, (-.12, .12), (.15, .3), ((-.34, -.56), (-.17, -.48), (0, -.56), (.17, -.48), (.34, -.56)), 1.1)
    for i in range(6):
        p = at((i - 2.5) * .11, -.52, .9)
        m.brick(f't{i}', tuple(p - (.26, .4, .1)), tuple(p + (.26, .4, .15)), 'paper')
    p = at(0, .76, .8)
    with m.turned(front_to(tuple(p), (0, .5, -1))):
        m.ring_of('cr', (0, 0, 0), 1.9, .4, .4, 'gold', 14, (0, 0, 1))
        m.brick('cf', (-1.5, -1.5, -.05), (1.5, 1.5, .1), 'paper')
        m.slab('h1', (0, 1.5, -.25), (0, 0, -.25), .35, .2, (0, 0, -1), 'ink')
        m.slab('h2', (1.0, .5, -.3), (0, 0, -.3), .35, .2, (0, 0, -1), 'ink_red')
    for s in (-1, 1):
        for i in range(2):
            m.thread(f'v{s}{i}', [at(s * .7, .62 - i * .12, .3), at(s * .6, .72 - i * .12, .5), at(s * .5, .66 - i * .1, .5)], .28, 'ink_red')
    return m


@earl
def mask_despair():
    """Bestow: Despair. A silver mask that weeps."""
    m = Thing('a mask: what for')
    mask(m, 'silver', 'silver_dark', -1, (.12, -.08), (.1, .3), ((-.3, -.66), (-.15, -.54), (0, -.5), (.15, -.54), (.3, -.66)), .7, tears=4)
    return m


@earl
def mask_sloth():
    """Bestow: Sloth. A mask of pale wood with its eyes nearly shut, a yawn, and a cobweb in one corner."""
    m = Thing('a mask: later, perhaps')
    at = mask(m, 'wood_light', 'wood', -.6, (.02, -.06), (.035, .34), ((-.08, -.5), (.08, -.5)), .6)
    for i in range(5):
        m.panel(f'y{i}', at(0, -.4 - i * .07, .6), (0, 1, 0), (0, 0, -1), 11 * (.12, .19, .21, .19, .12)[i], .56, 'mouth')
    for s in (-1, 1):
        m.thread(f'l{s}', [at(s * .2, .25, .7), at(s * .42, .16, .9), at(s * .66, .24, .6)], .9, 'wood')
    c = at(-.9, .86, .4)                                                 # a cobweb
    for i in range(5):
        a = math.radians(-6 - i * 20)
        d = V((-math.cos(a), math.sin(a), -.25))
        m.slab(f'w{i}', c + d * 5.2, c, .16, .16, (0, 0, -1), 'silver')
        if i < 4:
            b = math.radians(-26 - i * 20)
            e = V((-math.cos(b), math.sin(b), -.25))
            for q, r in enumerate((1.8, 3.2, 4.6)):
                m.slab(f'x{i}{q}', c + d * r, c + e * r, .13, .13, (0, 0, -1), 'silver')
    m.words('z', 'Z', (7.4, 16.4, -2), 2.6, 'silver', .5)
    m.words('zz', 'Z', (9.8, 19.2, -2), 3.4, 'silver', .5)
    return m


# ------------------------------------------------------------------ Demarcate

@earl
def border_stone():
    """Demarcate: one of the stones on the border, 2 blocks high, a crown on top and the line of the border through it."""
    m = Thing('a border stone')
    m.brick('foot', (-6, 0, -6), (6, 2.6, 6), 'black_edge')
    m.brick('footr', (-6.3, 2.0, -6.3), (6.3, 2.8, 6.3), 'gold')
    for i in range(5):
        w = 4.8 - .28 * i
        m.brick(f's{i}', (-w, 2.6 + i * 4.4, -w), (w, 7.0 + i * 4.4, w), 'black_stone')
    for y in (8.4, 17.6):
        w = 4.9 - .06 * (y - 2.6)
        m.brick(f'b{y}', (-w, y, -w), (w, y + 1, w), 'gold')
    m.brick('cap', (-4.8, 24.6, -4.8), (4.8, 26.2, 4.8), 'gold')
    m.crown('cr', (0, 26.2, 0), 3.4, 6.4, spikes=7, sides=8)
    for s, n in enumerate(((0, 0, -1), (0, 0, 1))):
        with m.turned(place((0, 0, 0), y=180 * s)):
            m.badge(f'ic{s}', '@gold_eye', (0, 13.4, -4.5), 6, .7)
    for s in (-1, 1):                                                    # where the line runs on
        m.brick(f'l{s}', (min(s * 4.4, s * 8), 11.2, -.5), (max(s * 4.4, s * 8), 12.2, .5), 'light_gold')
    return m


@earl
def border_line():
    """One block of the border between two stones, along X: three ruled lines over the ground. Frames 0 1 shimmer."""
    def build(m, f):
        for i, (y, h, look) in enumerate(((.3, .7, 'gold'), (5.6, .45, 'light_gold'), (11.7, .8, 'light_gold'), (17.2, .45, 'light_gold'))):
            m.brick(f'l{i}', (-8, y - h / 2, -.3), (8, y + h / 2, .3), look)
        for i in range(8):
            x = 7 - i * 2
            m.brick(f't{i}', (x - .14, 11.7, -.2), (x + .14, 11.7 + (1.3, 2.4)[(i + f) % 2], .2), 'light_gold')
            m.brick(f'u{i}', (x - .1, 1, -.12), (x + .1, 1 + (2.2, 4)[(i + f) % 2], .12), 'gold_dark')
    return frames('one block of the border', 2, build)


def _law(name, icon):
    def build():
        m = Thing(f'one of the nine laws nobody can deny, cut into stone: {name}')
        w = 10.4
        m.brick('foot', (-w - 1.6, 0, -3), (w + 1.6, 2, 3), 'black_edge')
        m.brick('footg', (-w - 1.9, 1.5, -3.3), (w + 1.9, 2.2, 3.3), 'gold')
        m.brick('s', (-w, 2, -1.7), (w, 23, 1.7), 'black_stone')
        for i, (x, y0, y1) in enumerate(((w - 1.2, 23, 25), (w - 3.4, 25, 26.6), (w - 6.2, 26.6, 27.6))):
            m.brick(f't{i}', (-x, y0, -1.7), (x, y1, 1.7), 'black_stone')
        for s in (-1, 1):
            m.brick(f'e{s}', (s * (w + .1) - .5, 2, -2), (s * (w + .1) + .5, 23.2, 2), 'gold')
            for q in range(3):
                m.brick(f'eb{s}{q}', (s * (w - 1.1 - q * 2.5) - 1.4, 22.8 + q * 1.7, -2), (s * (w - 1.1 - q * 2.5) + 1.4, 23.6 + q * 1.7, 2), 'gold')
        for s in (0, 1):
            with m.turned(place((0, 0, 0), y=180 * s)):
                m.brick(f'w{s}', (-w + .7, 4.4, -1.9), (w - .7, 4.4 + (2 * w - 1.4) * 56 / 156, -1.7), 'black_stone', {'north': '@words_' + name}, skip=('south',))
                m.badge(f'i{s}', '@gold_' + icon, (0, 17.6, -2.2), 9.6, 1.0)
        return m
    return build


for _name, _icon, _words in em.LAWS:
    add(earl, _name, _law(_name, _icon), f'One of the nine laws nobody can deny, cut into stone: "{" ".join(_words).capitalize()}".')


# ------------------------------------------------------------------ Have a Seat, Stature, Above it all

@earl
def seat():
    """Have a Seat: the chair that comes up out of the ground under somebody. Its seat is at half a block. Frames 0 comes, 1 stands."""
    def build(m, f):
        k = (.3, 1)[f]
        y = 8 * k
        for sx in (-1, 1):
            for sz in (-1, 1):
                m.brick(f'l{sx}{sz}', (sx * 5.4 - .9, 0, sz * 5.4 - .9), (sx * 5.4 + .9, y - .8 * k, sz * 5.4 + .9), 'black_stone')
                m.brick(f'lf{sx}{sz}', (sx * 5.4 - 1.2, 0, sz * 5.4 - 1.2), (sx * 5.4 + 1.2, 1.0 * k, sz * 5.4 + 1.2), 'gold')
        m.brick('s', (-6.8, y - 1.4 * k, -6.8), (6.8, y, 6.8), 'ruled_stone')
        m.brick('c', (-6, y - .1, -6), (6, y + .9, 5.4), 'velvet')
        for s in (-1, 1):
            m.brick(f'b{s}', (s * 6 - .9, y, 4.6), (s * 6 + .9, y + 17 * k, 6.6), 'black_stone')
            m.stud(f'bk{s}', (s * 6, y + 18 * k, 5.6), 1.4, 'gold')
            m.brick(f'a{s}', (s * 6.4 - 1, y + 5.4 * k, -5.6), (s * 6.4 + 1, y + 6.8 * k, 5), 'gold')
            m.brick(f'ap{s}', (s * 6.4 - .7, y, -5.2), (s * 6.4 + .7, y + 5.6 * k, -3.8), 'black_stone')
            m.stud(f'as{s}', (s * 6.4, y + 6.4 * k, -5.8), 1.3, 'gold_bright')
        m.brick('bb', (-5.4, y + 2 * k, 5.1), (5.4, y + 15.6 * k, 6.1), 'velvet')
        m.brick('bt', (-6.6, y + 15.2 * k, 4.7), (6.6, y + 17 * k, 6.5), 'gold')
        m.badge('cr', '@gold_crown', (0, y + 19.6 * k, 5.6), 7.4, 1.2)
        for i in range(8):
            a = i / 8 + .06
            m.ray(f'd{i}', polar(a, 10, .4), polar(a, 10 + 3 * (1 - k), .4 + 7 * (1 - k) + .3), 2.4, 'light_gold', .4, polar(a, 1), parts=3)
    return frames('have a seat first', 2, build)


@earl
def stature_shadow():
    """Stature: dignity takes up room. The shadow that stands behind him, 5 blocks high, with a crown that he does not wear yet."""
    m = Thing('a shadow larger than whoever throws it')
    rings(m, 'b', [((0, 60, 8), 5, 4, 0), ((0, 56, 8.4), 15, 6, 0), ((0, 50, 8.6), 18.4, 7, 0), ((0, 40, 8.8), 15.4, 6.6, 0),
                   ((0, 28, 9), 15.6, 7, 0), ((0, 14, 9.4), 19, 8.4, 0), ((0, 5, 10), 22.6, 9.6, 0)], 'shadow_thin', 14)
    for s in (-1, 1):
        m.limb(f'a{s}', [(s * 16.6, 52, 8), (s * 24, 38, 6), (s * 19, 26, -1)], 5, 3, 'shadow_thin', 8, n=7)
    for i in range(15):                                                  # its hem runs out over the ground
        p = polar((i + .5) / 15, 1) * (22, 0, 9.4) + (0, 6, 10)
        m.limb(f'h{i}', [p, p + polar((i + .5) / 15, 2.4, -3.4), p + polar((i + .5) / 15, 7 + i * 5 % 4 * 2, -5.6)], 3.6, .4, 'shadow_thin', 5, n=3)
    ball(m, 'h', (0, 64, 8), 7.4, 'shadow', 9, 5, tall=1.15)
    m.crown('c', (0, 69, 8), 6.8, 14, look='shadow', trim='gold', gem='ember', spikes=9, sides=10)
    for s in (-1, 1):
        m.brick(f'e{s}', (s * 2.8 - 1.2, 64.4, .2), (s * 2.8 + 1.2, 65.6, .9), 'ember')
    for i in range(9):                                                   # ruled lines that bend round it
        y = 6 + i * 6
        half = 24 - abs(i - 3) * 1.2
        pts = [V((x, y, 9 - 10.6 * math.exp(-(x / 14) ** 2))) for x in np.linspace(half, -half, 11)]
        for j in range(10):
            m.slab(f'l{i}{j}', pts[j], pts[j + 1], .7, .5, (0, 0, -1), 'light_gold' if i % 2 else 'gold')
    return m


@earl
def above():
    """Above It All: what he stands on when there is nothing to stand on: a round of ruled light. Frames 0 1."""
    def build(m, f):
        for i in range(9):
            z = (i - 4) * 2.3
            half = math.sqrt(10.4 ** 2 - z * z)
            m.brick(f'l{i}', (-half, .3, z - (.3, .7)[(i + f) % 2]), (half, .7, z + (.3, .7)[(i + f) % 2]), 'light_gold' if i % 2 else 'gold')
        m.ring_of('r', (0, .5, 0), 11, .7, 1.0, 'gold', 28)
        for i in range(12):
            a = (i + f * .5) / 12
            m.ray(f'd{i}', polar(a, 10.6, .3), polar(a, 11.4, -2.4 - 2.6 * ((i + f) % 2)), 2.0, 'light_gold', .3, polar(a, 1), parts=3)
    return frames('he stands above', 2, build)


@earl
def not_quite():
    """Not Quite Fatal: a stamp over the blow that would have killed him."""
    m = Thing('not quite fatal')
    stamp(m, 'NOT QUITE', 'gold', 5.0, 8)
    return m
