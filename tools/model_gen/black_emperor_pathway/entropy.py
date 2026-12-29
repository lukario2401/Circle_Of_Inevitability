"""Shelf 'entropy': key 7 at Sequence 2 and 1. Everything ends in disorder and one only has to wait; and a thing is what he says it is."""
import math

import numpy as np

import emblems as em
from common import clumps, ground_cracks, ground_ring, shards, slabs_up
from kit import TAU, V, Thing, add, ball, ease, frames, lathe, lerp, lid, place, polar, shelf, states, unit, word_width

entropy = shelf('entropy')


# ------------------------------------------------------------------ Let It Fall Apart

@entropy
def fall_apart():
    """Let It Fall Apart: what peels off somebody who is falling apart. Frames 0 the first tiles, 1 2 more and more, 3 only ash. Put it on them."""
    def build(m, f):
        k = (.12, .42, .75, 1.0)[f]
        rnd = np.random.RandomState(19)
        for i in range(54):
            a, q, d = i * .381966, (i + .5) / 54, rnd.rand(4) - .5
            y = 2 + 29 * q
            loose = min(1.0, max(0.0, k * 1.5 - .55 * q + .25 * d[0]))    # the top goes last
            r = 6.8 + loose * (4 + 8 * rnd.rand())
            fall = loose ** 2 * (y - 1) * (.6 + .4 * rnd.rand())
            size = lerp(3.8, 1.3, loose)
            look = 'tile_black' if loose < .34 else 'ash' if loose < .7 else 'ash_pale'
            with m.turned(place(tuple(polar(a + loose * .12, r, max(.4, y - fall))), y=-a * 360)):
                with m.turned(place((0, 0, 0), x=loose * 170 * d[1], y=loose * 160 * d[2], z=45 * (i % 2) + loose * 200 * d[3])):
                    m.brick(f't{i}', (-size / 2, -size / 2, -.35), (size / 2, size / 2, .35), look)
        for i in range(12):                                              # lines of him that come undone
            a = i / 12
            y = 3 + i * 2.5
            pts = [polar(a + j * .05, 7.4 + k * j * .9, max(.3, y - k * j * j * .35)) for j in range(6)]
            for j in range(5):
                m.slab(f'l{i}{j}', pts[j], pts[j + 1], .5 * (1 - .6 * k), .3, (0, 1, 0), 'gold_dark' if i % 2 else 'silver_dark')
        clumps(m, 'c', [(polar(i / 7, 5 + 6 * k, 1), 1 + 2.6 * k) for i in range(7)], 'ash', 3, tall=.5)
    return states('falling apart', 4, build)


@entropy
def rotten_ground():
    """The ground falls apart, 24 blocks around: ash, cracks and stumps of what stood there. Frames 0 begins, 1 spreads, 2 is gone."""
    def build(m, f):
        k = (.4, .8, 1.0)[f]
        rnd = np.random.RandomState(29)
        ground_cracks(m, 'g', 15, 380 * k, 20, 'black_stone', 7, y=1.2, depth=1.6, kinks=7)
        ground_cracks(m, 'h', 15, 300 * k, 7, 'gold_dark', 7, y=2.4, depth=1.2, kinks=7)
        for i in range(46):                                              # flat, frayed patches
            a, r = rnd.rand(), 360 * math.sqrt(rnd.rand()) * k
            s = (24 + 40 * rnd.rand()) * (.5 + .5 * k)
            with m.turned(place(tuple(polar(a, r, .5 + .04 * i)), y=rnd.rand() * 360)):
                m.brick(f'p{i}a', (-s / 2, -.4, -s * .3), (s / 2, .4, s * .3), ('rot', 'ash', 'ash_pale')[i % 3])
                m.brick(f'p{i}b', (-s * .3, -.4, -s / 2), (s * .3, .38, s / 2), ('rot', 'ash', 'ash_pale')[i % 3])
        for i in range(18):                                              # what stood there
            a, r, d = (i + rnd.rand() * .5) / 18, (90 + 260 * rnd.rand()) * k, rnd.rand(3) - .5
            h = (62, 34, 14)[f] * (.6 + .8 * rnd.rand())
            with m.turned(place(tuple(polar(a, r, 0)), y=rnd.rand() * 90, z=d[0] * 26 * k)):
                m.brick(f's{i}a', (-9, 0, -7), (9, h * .62, 7), 'black_rough')
                m.brick(f's{i}b', (-8, h * .55, -6), (3 + 5 * d[1], h, 6), 'ash')
            for j in range(3):
                q = polar(a + (rnd.rand() - .5) * .05, r + 24 * (rnd.rand() - .5) + 14, 4 + (1 - k) * 20)
                with m.turned(place(tuple(q), x=rnd.rand() * 90, y=rnd.rand() * 90)):
                    m.brick(f's{i}c{j}', (-5, -4, -4), (5, 4, 4), 'rubble' if j % 2 else 'black_rough')
        for q, r in enumerate((378 * k, 392 * k)):
            ground_ring(m, f'o{q}', r, (7, 3)[q], ('gold', 'light_gold')[q], 72, 1.2, 1, (.3, .55)[q], 3 + q)
    return frames('ground that has given up', 3, build)


@entropy
def ash_heap():
    """What is left of whoever fell apart: a heap of ash, a few tiles, and a small bent crown of smoke."""
    m = Thing('what is left')
    for i, (r, y, h) in enumerate(((9, 0, 2.6), (6.6, 2.2, 2.6), (3.6, 4.4, 2.2))):
        lathe(m, f'h{i}', [(r * .66, y + h), (r, y)], 'ash', 11, dent=lambda a, s, q=i: 1 - .13 * ((s * 5 + q) % 3))
        lid(m, f'l{i}', (0, y + h, 0), r * .66, 'ash_pale', segs=10)
    rnd = np.random.RandomState(3)
    for i in range(9):
        p = polar(rnd.rand(), 3 + 6.6 * rnd.rand(), 0)
        with m.turned(place((p[0], 5.6 - np.hypot(p[0], p[2]) * .5, p[2]), x=rnd.rand() * 70, y=rnd.rand() * 180, z=rnd.rand() * 60)):
            m.tile(f't{i}', (0, 0, 0), 1.6 + 1.6 * rnd.rand(), face='@tile_wrong', thick=.35)
    for i in range(4):
        a = i / 4 + .1
        m.limb(f's{i}', [polar(a, 1.6, 6), polar(a + .1, 2.6, 9.6), polar(a + .02, 1.4, 13), polar(a + .15, 2.8, 16)], .9, .1, 'smoke', 6, n=6)
    return m


@entropy
def falling_dome():
    """A field, a dome, a cage comes apart within five seconds and falls on whoever made it. 8 blocks wide. Frames 0 cracks, 1 breaks, 2 comes down."""
    def build(m, f):
        k = (.04, .42, 1.0)[f]
        rnd = np.random.RandomState(31)
        n = 0
        for q in range(5):
            b0, b1 = q / 5 * math.pi / 2, (q + 1) / 5 * math.pi / 2
            many = (16, 15, 12, 8, 4)[q]
            for i in range(many):
                a, d = (i + .5 * (q % 2)) / many, rnd.rand(4) - .5
                b = (b0 + b1) / 2
                c = polar(a, 60 * math.cos(b), 60 * math.sin(b))
                w, h = TAU * 60 * math.cos(b) / many, 60 * math.pi / 2 / 5
                late = .55 + .45 * rnd.rand()
                g = min(1.0, k / late) if k > .1 else k
                land = polar(a + d[0] * .1, 60 * math.cos(b) * (.75 - .3 * abs(d[1])), 2.5 + 5 * abs(d[2]))
                p = lerp(c, land, g ** 1.7) * (1 + .05 * k)
                with m.turned(place(tuple(p), y=-a * 360)):
                    with m.turned(place((0, 0, 0), x=-math.degrees(b) * (1 - g) + g * (90 + 60 * d[1]), y=g * 60 * d[2], z=g * 80 * d[3])):
                        m.brick(f'p{n}', (-w * .47, -h * .47, -1.1), (w * .47, h * .47, 1.1), 'glass' if n % 3 else 'black_stone')
                        m.brick(f'e{n}', (-w * .47, -h * .5, -1.5), (w * .47, -h * .42, 1.5), 'gold' if n % 2 else 'silver_dark')
                n += 1
        ground_cracks(m, 'g', 10, (10, 34, 64)[f], (1, 3, 5)[f], 'black_stone', 3, y=.5, depth=.8)
        clumps(m, 'd', [(polar(i / 10, 40 + 10 * k, 4), .6 + 11 * k * (.7 + .3 * (i % 2))) for i in range(10)], 'dust_air', 5)
    return frames('a dome falls on its maker', 3, build)


@entropy
def twisted_tablet():
    """Twist the Rule: somebody else's law, turned inside itself until it reads in his favour. Frames 0 their law (silver), 1 2 wrings, 3 his (gold)."""
    def build(m, f):
        k = f / 3
        n = 9
        for i in range(n):
            y0, y1 = 3 + i * 2.6, 5.6 + i * 2.6
            turn = 180 * ease(0, 1, min(1, max(0, k * 1.9 - (1 - i / (n - 1)) * .9)))
            pinch = 1 - .32 * math.sin(math.radians(turn))
            with m.turned(place((0, 0, 0), y=turn)):
                m.brick(f's{i}', (-9 * pinch, y0, -1.6), (9 * pinch, y1, 1.6), 'black_stone')
                for s in (-1, 1):
                    m.brick(f'e{i}{s}', (s * 9.2 * pinch - .5, y0, -2), (s * 9.2 * pinch + .5, y1, 2), 'iron')
                w = (.8, .55, .9, .7, .86, .6, .92, .75, .5)[i] * 8 * pinch
                m.brick(f'a{i}', (-w, y0 + .8, -1.95), (w * .8, y0 + 1.7, -1.5), 'silver')
                m.brick(f'b{i}', (-w * .8, y0 + .8, 1.5), (w, y0 + 1.7, 1.95), 'gold_bright')
        m.brick('foot', (-11, 0, -3.4), (11, 3, 3.4), 'black_edge')
        m.brick('footg', (-11.3, 2.3, -3.7), (11.3, 3.1, 3.7), 'gold' )
        m.brick('top', (-7, 26.4, -1.6), (7, 28.4, 1.6), 'black_stone')
        m.badge('cr', '@gold_crown', (0, 29 + 2.4 * k, 0), .4 + 7.4 * k, .1 + 1.2 * k)
        for i in range(10):                                              # what holds it bends
            a = i / 10 + k * .5
            pts = [polar(a + j * .045 * (1 + k), 12.5 - 2 * math.sin(math.pi * j / 6) * k, 3 + j * 4.2) for j in range(7)]
            for j in range(6):
                m.slab(f'l{i}{j}', pts[j], pts[j + 1], .1 + .5 * math.sin(math.pi * k), .1 + .3 * math.sin(math.pi * k), polar(a, 1), 'light_gold')
    return frames('somebody else\'s rule, read his way', 4, build)


# ------------------------------------------------------------------ To the Moon

@entropy
def moon():
    """To the Moon: the moon, 5 blocks wide, with a small black flag of his on it."""
    m = Thing('the moon')
    R, c = 40, V((0, 40, 0))
    ball(m, 'm', tuple(c), R, 'moon', 16, 9)
    for i, (a, b, r) in enumerate(((.02, .18, 11), (.12, -.12, 8), (.93, -.05, 6.5), (.86, .3, 9), (.05, -.4, 7), (.3, .1, 10), (.5, .25, 12), (.62, -.2, 9), (.74, .02, 7), (.18, .5, 6), (.4, -.42, 8))):
        d = unit(V((math.sin(a * TAU) * math.cos(b), math.sin(b), -math.cos(a * TAU) * math.cos(b))))
        up = unit(np.cross(d, (.1, 1, .2)))
        at = c + d * R * .985
        for j in range(3):
            q = up * math.cos(j * math.pi / 3) + np.cross(d, up) * math.sin(j * math.pi / 3)
            m.panel(f'c{i}{j}', at + d * .12 * j, q, d, r * 1.05, r * 1.9, 'moon_dark', None, .5, 'moon_dark')
        for j in range(12):
            q0, q1 = ((up * math.cos(t) + np.cross(d, up) * math.sin(t)) * r for t in (j / 12 * TAU, (j + 1) / 12 * TAU))
            m.slab(f'r{i}{j}', at + q0, at + q1, 1.8, 2.2, d, 'moon', ext=.2)
    m.limb('pole', [(3, 78.6, -4), (3, 96, -4)], .7, .6, 'silver', 6, n=1)
    for i in range(4):
        m.slab(f'f{i}', (3 - i * 3.6 - 3.6, 91 + math.sin(i + 1) * .9, -4 - math.sin(i + 1)), (3 - i * 3.6, 91 + math.sin(i) * .9, -4 - math.sin(i)), 8.4, .5, (0, 0, -1), 'black_stone', ext=.1)
    m.badge('fc', '@gold_crown', (-5.2, 91.4, -5.4), 6, .6)
    return m


@entropy
def moon_jump():
    """The jump: the ground lets him go, straight up. Frames 0 crouches, 1 is off, 2 gone. 3 blocks high."""
    def build(m, f):
        k = (.12, .6, 1.0)[f]
        for i in range(4):
            r, y = (5 + i * 4.5) * (.6 + .5 * k), (1 + i * 11) * k + .4
            m.ring_of(f'r{i}', (0, y, 0), r * (1.2 - .2 * i * k), 1.0, (2.2 - .4 * i), 'light_gold' if i % 2 else 'gold', 24)
        for i in range(14):
            a = i / 14
            m.ray(f'l{i}', polar(a, 6 + (i % 3) * 2, .4), polar(a, 4.5 + (i % 3) * 1.6, 1 + (52, 34, 44)[i % 3] * k), (1.8, 1.1)[i % 2], ('light_gold', 'silver')[i % 2], .5, polar(a, 1), parts=3)
        slabs_up(m, 'a', 9, 13 + 2 * k, 8, 10 + 34 * k, 'earth', 'rubble', 2, 2, y=.4 + 1.8 * k)
        ground_cracks(m, 'g', 9, 26 * (.4 + .6 * k), 2.2, 'black_stone', 6)
        clumps(m, 'd', [(polar(i / 9, 8 + 16 * k, 2 + i % 2), .8 + 3.6 * k * (1.25 - .4 * k)) for i in range(9)], 'dust_air', 7)
    return frames('one jump', 3, build)


@entropy
def moon_crater():
    """And he comes down wherever he looks: 16 blocks wide. Frames 0 strikes, 1 bursts, 2 a crater in the shape of a crown."""
    def build(m, f):
        k = (.25, 1.0, .85)[f]
        for q, (r, n, s, h) in enumerate(((38, 9, 30, 10), (72, 14, 32, 17), (106, 19, 32, 8))):
            slabs_up(m, f'a{q}', n, r * (.75 + .25 * k), s, (10, 52 - q * 11, 36 - q * 8)[f], 'black_rough' if q == 0 else 'earth', 'rubble', 4 + q, 6, y=.8 + h * k)
        lid(m, 'pit', (0, 1.4, 0), 34, 'black_rough', segs=16)
        ground_cracks(m, 'g', 13, 128 * (.4, 1, 1)[f], 8, 'light_gold', 5, y=.9, depth=.9, kinks=7)
        for i in range(9):                                               # the crown of the splash
            a = i / 9
            tall = (12, 78, 40)[f] * (1 if i % 2 == 0 else .7)
            m.spike(f'c{i}', polar(a, 40 + 14 * k, 6), polar(a, 52 + 22 * k, 6 + tall), 24, 'black_iron', .3, 4)
            m.stud(f't{i}', polar(a, 52 + 22 * k, 6 + tall), 2.6 * k + .4, 'gold')
        places = [(polar(i / 26 + .02, 30 + (i * 13) % 60, 6), polar(i / 26 + .02, 20 + i % 5 * 8, 50 + (i * 17) % 60)) for i in range(26)]
        shards(m, 's', places, (.05, 1, 1.4)[f], ('rubble', 'black_rough', 'earth'), seed=2, size=(6, 14), thick=7, fall=(0, 16, 62)[f])
        for q, r in enumerate((60 + 66 * k, 44 + 60 * k)):
            ground_ring(m, f'o{q}', r, 4 - 2 * q, ('gold', 'light_gold')[q], 48, 1.4, 1, .3, 5 + q)
        clumps(m, 'd', [(polar(i / 14, 40 + 74 * k, 8), 3 + 17 * k * (1.2 - .45 * (f == 2))) for i in range(14)], 'dust_air', 8, tall=.7)
    return frames('he comes down', 3, build)


# ------------------------------------------------------------------ Define

def _definition(name, lines):
    def build():
        m = Thing(' '.join(lines).lower())
        h, gap = 7.0, 10.0
        wide = max(word_width(l, h) for l in lines)
        top = 5 + gap * (len(lines) - 1) + 3
        for i, line in enumerate(lines):
            y = top - i * gap
            m.words(f'w{i}', line, (0, y, 0), h, 'gold_bright', 1.2)
            m.words(f'b{i}', line, (-.5, y - .5, 1.0), h, 'black_stone', 1.0)
        for s, y in ((1, top + 6), (-1, top - gap * (len(lines) - 1) - 6)):
            m.brick(f'l{s}', (-wide / 2 - 2, y - .35, -.3), (wide / 2 + 2, y + .35, .4), 'gold')
            m.brick(f'k{s}', (-wide / 2, y - s * 1.2 - .15, -.2), (wide / 2, y - s * 1.2 + .15, .2), 'light_gold')
            for e in (-1, 1):
                m.stud(f's{s}{e}', (e * (wide / 2 + 2.6), y, 0), 1.0, 'gold')
        return m
    return build


for _name, _lines in em.DEFINITIONS:
    add(entropy, _name, _definition(_name, _lines), f'A definition, written into the air: "{" ".join(_lines).capitalize()}".')


@entropy
def tiny_crown():
    """\"That one is me\": the tiny crown everybody can see, on any creature. A pig will do."""
    m = Thing('a tiny crown')
    m.crown('c', (0, .3, 0), 2.7, 4.6, spikes=7, sides=8, tilt=5)
    m.ring_of('cushion', (0, .3, 0), 2.9, .9, .6, 'fur_tip', 14)
    for i in range(6):
        a = i / 6
        m.ray(f'l{i}', polar(a, 4.4, 3), polar(a, 5.6 + i % 2, 3.4), .5, 'light_gold', .25, (0, 1, 0), parts=2)
    return m


@entropy
def stand_in():
    """\"They are only my stand-ins\": a paper figure of him, with a paper crown, on a stick. It takes the next blow. Frames 0 1 sway."""
    def build(m, f):
        with m.turned(place((0, 0, 0), z=(-5, 5)[f])):
            m.limb('st', [(0, 0, .6), (0, 12, .6)], .45, .45, 'wood_light', 5, n=1)
            parts = (('b', -3.4, 3.4, 11, 20), ('l1', .5, 3.3, 5, 11.4), ('l2', -3.3, -.5, 5, 11.4), ('n', -1, 1, 20, 21), ('h', -3, 3, 21, 27), ('a1', 3.4, 8.6, 16.6, 19.2), ('a2', -8.6, -3.4, 16.6, 19.2))
            for n, x0, x1, y0, y1 in parts:
                m.brick(n, (x0, y0, -.16), (x1, y1, .16), 'paper')
                m.brick(n + 'e', (x0 - .25, y0 - .25, 0), (x1 + .25, y1 + .25, .3), 'ink')
            for i in range(5):
                x = 2.6 - i * 1.3
                m.ray(f'c{i}', (x, 26.8, -.1), (x * 1.1, 29.4 + (i % 2) * -1 + .6, -.1), 1.7, 'gold_bright', .5, parts=4)
            m.brick('cb', (-3.2, 26.4, -.4), (3.2, 27.5, .4), 'gold')
            for s in (-1, 1):
                m.brick(f'e{s}', (s * 1.3 - .4, 24, -.32), (s * 1.3 + .4, 24.8, -.1), 'ink')
            m.brick('m', (-1.1, 22.6, -.32), (1.1, 23, -.1), 'ink')
            for i in range(4):
                m.brick(f't{i}', (-2.4, 18.2 - i * 1.7, -.3), (2.4 - (i % 2) * 1.3, 18.6 - i * 1.7, -.1), 'ink')
    return frames('a paper stand-in', 2, build)


@entropy
def corrupted():
    """\"That one is corrupted\": a halo that has rotted through and drips. Over whoever he says it of."""
    m = Thing('a rotten halo')
    for i in range(20):
        if i in (3, 4, 12):
            continue
        a0, a1 = i / 20, (i + 1) / 20
        dip = lambda a: .8 * math.sin(a * TAU * 2)
        m.slab(f'r{i}', polar(a0, 6.2, 4 + dip(a0)), polar(a1, 6.2, 4 + dip(a1)), 1.4, 1.1, (0, 1, 0), 'gold_dark' if i % 3 else 'rot', ext=.15)
        if i % 2 == 0:
            m.limb(f'd{i}', [polar(a0, 6.2, 3.8 + dip(a0)), polar(a0, 6.4, 2.6 + dip(a0) - (i * 3) % 5 * .7)], .55, .3, 'rot', 5, n=2)
            ball(m, f'b{i}', tuple(polar(a0, 6.4, 1.2 - (i * 7) % 5 * .8)), .45, 'rot', 5, 3)
    for i in range(5):
        a = i / 5 + .07
        m.limb(f's{i}', [polar(a, 6, 4.4), polar(a + .04, 6.6, 7), polar(a - .02, 5.6, 9.4)], .7, .1, 'smoke', 5, n=4)
    return m


@entropy
def wall_door():
    """\"A wall is a door\": the outline of a door in any wall, 1 block wide and 2 high. For everyone else a door is a wall."""
    m = Thing('the outline of a door in a wall')
    for s in (-1, 1):
        m.brick(f'v{s}', (s * 7.4 - .5, 0, -.4), (s * 7.4 + .5, 31, .4), 'light_gold')
        m.brick(f'iv{s}', (s * 6 - .2, 1.6, -.3), (s * 6 + .2, 29.6, .3), 'gold')
    m.brick('top', (-7.9, 30.6, -.4), (7.9, 31.6, .4), 'light_gold')
    m.brick('itop', (-6.2, 29.4, -.3), (6.2, 29.8, .3), 'gold')
    m.brick('low', (-7.9, 0, -.4), (7.9, .8, .4), 'light_gold')
    for y0, y1 in ((3.4, 13.4), (16.4, 27.6)):
        for s in (-1, 1):
            m.brick(f'p{y0}{s}', (s * 4.2 - .15, y0, -.25), (s * 4.2 + .15, y1, .25), 'gold')
        for y in (y0, y1):
            m.brick(f'q{y}', (-4.3, y - .15, -.25), (4.3, y + .15, .25), 'gold')
    m.stud('kn', (-4.9, 15, -.8), 1.1, 'gold_bright')
    m.brick('kp', (-5.7, 13.6, -.5), (-4.1, 16.4, -.1), 'gold')
    m.badge('cr', '@gold_crown', (0, 34, 0), 5, .8)
    return m


@entropy
def mine():
    """\"This is mine\": the label he puts on a servant, a summoned creature, a field or a wall."""
    m = Thing('a label that says whose it is')
    with m.turned(place((0, 11, 0), z=-6)):
        m.brick('t', (-7, -8.4, -.35), (7, -1.8, .35), 'paper')
        for i in range(3):
            m.brick(f'u{i}', (-6 + i * 1.6, -1.8 + i * .8, -.35), (6 - i * 1.6, -1.0 + i * .8, .35), 'paper')
        for s in (-1, 1):
            m.brick(f'e{s}', (s * 6.8 - .3, -8.5, -.5), (s * 6.8 + .3, -1.8, .5), 'gold')
            m.brick(f'f{s}', (-7.1, -5.1 + s * 3.4 - .3, -.5), (7.1, -5.1 + s * 3.4 + .3, .5), 'gold')
        m.words('w', 'MINE', (0, -5.1, -.5), 11.6 / word_width('MINE', 1), 'ink_red', .5)
        m.ring_of('h', (0, -.2, -.2), .8, .35, .9, 'gold', 8, (0, 0, 1))
        m.thread('s', [(0, .2, 0), (.8, 2.6, 0), (0, 5, 0)], .35, 'rope')
        m.badge('cr', '@gold_crown', (0, 6.4, 0), 4.6, .8)
    return m


# ------------------------------------------------------------------ Strike It Out

def _stroke(m, name, k, a, b, w=1.6, look='ink_red'):
    """A stroke of a broad pen from a to b, k of the way, with a frayed end."""
    a, b = V(a, float), V(b, float)
    n = 7
    side = unit(np.cross(b - a, (0, 0, 1)))
    for i in range(n):
        t0, t1 = i / n * k, (i + 1) / n * k
        bow = lambda t: a + (b - a) * t + side * .7 * math.sin(t * 6)
        m.slab(f'{name}{i}', bow(t0), bow(t1 + .002), w * (.55 + .7 * math.sin(math.pi * (i + 1) / (n + 1))), .7, (0, 0, -1), look, ext=.15)
    for i in range(3):
        p = a + (b - a) * k
        m.slab(f'{name}e{i}', p + side * (i - 1) * w * .4, p + side * (i - 1) * w * .4 + (b - a) * (.01 + .1 * k * (.5 + .3 * i)), w * .22, .5, (0, 0, -1), look)


@entropy
def strike_out():
    """Strike It Out: the pen draws its line through whatever he looks at. Frames 0 1 2."""
    def build(m, f):
        k = (.06, .55, 1.0)[f]
        a, b = V((-13, 5, 0)), V((13, 13, 0))
        _stroke(m, 's', k, b, a, 2.4)
        p = b + (a - b) * k
        with m.turned(place(tuple(p + (0, 0, -.6)), z=-34, x=-18)):      # a black quill
            m.limb('q', [(0, 0, 0), (0, 5, 0), (.6, 19, 0)], .28, .3, 'paper_edge', 5, n=4)
            m.ray('nib', (0, 2.2, 0), (0, -.6, 0), 1.0, 'gold_bright', .5, parts=3)
            for i in range(9):
                y = 6.4 + i * 1.5
                for s in (-1, 1):
                    long = 3.4 * math.sin(math.pi * (i + 1.4) / 10.6) + .4
                    m.slab(f'v{i}{s}', (.3 + s * long, y + 2.6, 0), (.2, y, 0), 1.5, .2, (0, 0, -1), 'black_iron' if s > 0 else 'black_edge')
        for i in range(6):
            q = b + (a - b) * k * (i + .5) / 6
            ball(m, f'd{i}', tuple(q + (0, -1.8 - (i * 5) % 4 * k, -.2)), .2 + .35 * k, 'ink_red', 5, 3)
    return frames('a line is drawn through it', 3, build)


def _bond(name, left, right):
    def build(m, f):
        gap, tilt, fall = (9, 9, 12.6)[f], (0, 0, 14)[f], (0, 0, 3)[f]
        for s, pic, rim in ((1, 'gold_' + left, 'gold'), (-1, 'silver_' + right, 'silver_dark')):
            with m.turned(place((s * gap, 9 - fall, 0), z=-s * tilt)):
                for i in range(8):
                    y0, y1 = -6 + 1.5 * i, -4.5 + 1.5 * i
                    half = math.sqrt(36 - min(abs(y0), abs(y1)) ** 2) * .97
                    m.brick(f'd{s}{i}', (-half, y0, -.5), (half, y1, .6), 'black_stone')
                m.ring_of(f'r{s}', (0, 0, 0), 6, .9, 1.7, rim, 22, (0, 0, 1))
                m.badge(f'i{s}', '@' + pic, (0, 0, -.9), 9, .8)
        n = 9                                                            # the line between them
        for i in range(n):
            x = (i - (n - 1) / 2) * .72
            drop = 0 if f < 2 else (abs(i - 4) - 4.6) * 1.1 - fall * .4
            for q in range(3):
                m.brick(f'l{i}{q}', (x * (1, 1, 1.6)[f] - .36, 9 + (q - 1) * 1.5 - .22 + drop, -.2), (x * (1, 1, 1.6)[f] + .36, 9 + (q - 1) * 1.5 + .22 + drop, .2), 'light_gold')
        _stroke(m, 'x', (.02, 1.0, 1.0)[f], (4.6, 18, -1.6), (-4.6, 0, -1.6), (.1, 2.0, 1.6)[f])
    return lambda: frames(f'the line between two things that belong together: {left}, {right}', 3, build)


for _name, _left, _right in em.BONDS:
    add(entropy, _name, _bond(_name, _left, _right), f'The line between two things that belong together ({_left} and {_right}), and how it is struck out. Frames 0 1 2.')
