"""Shelf 'history': key 7. The gray fog and its points of light, whoever comes out of it, old wounds, and the scenes of the past."""
import math

import numpy as np

import textures  # noqa: F401
from common import drape, drops, eye, fire, fog_skin, lamp, rays, scatter, shards, small_eye, smoke, splash, tentacle
from kit import LOOKS, TAU, Thing, V, add, ball, ease, frames, front_to, lathe, lerp, lid, looks, place, polar, pose, shelf, states, through, unit  # noqa: F401

history = shelf('history')


# ------------------------------------------------------------------ the gray fog

@history
@looks('s')
def fog():
    """A bank of the gray fog, round, 3 blocks wide and 2 high, points of light in it like far lamps. Put several beside and through each other. Frames roll."""
    def build(m, f):
        fog_skin(m, 'a', (0, 0, 0), 24, 30, segs=16, wave=.09, phase=f / 8)
        fog_skin(m, 'b', (0, 0, 0), 17, 38, look='@fog_side', segs=12, wave=.12, phase=-f / 8, seed=3)
    return frames('the gray fog', 8, build)


@history
@looks('gs')
def fog_ground():
    """The fog that creeps over the ground, seen from above: 4 blocks wide (widen it), it turns by itself."""
    m = Thing('fog on the ground')
    m.flat('f', '@fog_floor', 64, .3)
    m.flat('g', '@fog_floor', 58, 1.6)
    return m


@history
@looks('s')
def fog_wall():
    """The edge of the fog: one length of it, 4 blocks wide and 4 high, front outward, that rolls. Put them in a ring. Frames roll."""
    def build(m, f):
        t = f / 8
        rows = []
        n = 12
        for y, z in ((0, -5), (10, -7), (26, -5.5), (44, -1), (58, 5), (66, 12)):
            rows.append([V((lerp(-33, 33, i / n), y + (0 if y == 0 else 2.0 * math.sin((i / n * 3 + t) * TAU + y)), z + 2.4 * math.sin((i / n * 2 - t) * TAU + y * .13))) for i in range(n + 1)][::-1])
        m.skin('w', rows[::-1], '@fog_side', closed=False, back='@fog_side', lap=1.03, lap_h=1.03)
        for i in range(9):
            q = (t + i / 9) % 1
            ball(m, f'b{i}', (lerp(-30, 30, i / 8), 3 + 3 * math.sin(q * TAU), -10 - 3 * math.sin(q * TAU + 1)), 7 + 2 * math.sin(i * 2.1), 'fog_veil', 7, 4, .1, i, tall=.7)
    return frames('the edge of the fog', 8, build)


@history
@looks('s')
def fog_pours():
    """Fog and Frost begins: gray fog pours out of your hands and coat over the ground to all sides, from 1 block to 5 (widen it to 24). Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        r = lerp(6, 76, ease(0, 1, t))
        for i in range(22):
            a = i / 22
            k = 1 + .25 * math.sin(i * 2.1)
            ball(m, f'a{i}', tuple(polar(a, r * (.93 + .07 * math.sin(i * 1.3)), 4 + 2.4 * math.sin(i + t * 6))), (5 + 6 * t) * k, 'fog_pale' if i % 3 else 'fog', 7, 4, .12, i, tall=.7)
            ball(m, f'b{i}', tuple(polar(a + .02, r * .66, 3)), (4 + 5 * t) * k, 'fog_veil', 7, 4, .1, i + 9, tall=.6)
        for i in range(8):
            q = max(.05, 1 - t * 1.2)
            p0, p1 = polar(i / 8, 3, 20), polar(i / 8 + .04, 12, 1)
            m.slab(f'c{i}', p0, lerp(p0, p1, .55) - V((0, 4, 0)), 3.5 * q, 1.4 * q, polar(i / 8, 1), 'fog_thin')
            m.slab(f'd{i}', lerp(p0, p1, .55) - V((0, 4, 0)), p1, 4.4 * q, 1.4 * q, polar(i / 8, 1), 'fog_thin')
    return frames('fog pours out', 10, build)


@history
def fog_frost():
    """The cold in it: rime grows over the ground, needles and flowers of ice, 2 blocks wide. Frames 0 to 8; hold frame 8."""
    def build(m, f):
        t = ease(0, 1, f / 8)
        for i in range(9):
            a = i / 9 + .02
            long = (9 + 5 * (i % 3)) * (.06 + .94 * t)
            d = polar(a, 1)
            m.ray(f'n{i}', (0, .3, 0), d * long + V((0, .3, 0)), 1.5, 'ice', .4, (0, 1, 0), parts=3)
            for q in (.45, .7):
                for s in (-1, 1):
                    e = polar(a + s * .13, long * .32)
                    m.ray(f'm{i}{q}{s}', d * long * q + V((0, .3, 0)), d * long * q + e + V((0, .3, 0)), 1.0, 'frost', .35, (0, 1, 0), parts=2)
            if i % 2:
                m.fang(f'z{i}', tuple(d * long * .55), (d[0] * .4, 1, d[2] * .4), .3 + (4 + i % 4) * t, .2 + 1.4 * t, 'ice')
    return frames('rime', 9, build)


@history
@looks('s')
def cold():
    """On whoever stands in the fog: rime on shoulders, brow and hands, their breath a white cloud. Worn. Frames breathe."""
    def build(m, f):
        t = f / 8
        for i, (x, y, z, k) in enumerate(((5.6, 24.4, 0, 1.3), (-5.8, 24.6, .5, 1.2), (4.4, 24.6, -1.4, .9), (-4, 24.6, -1.6, 1.0), (1.4, 32.4, -2.4, 1.1), (-1.8, 32.4, -1, 1.2), (6.4, 12.6, -1.4, .9), (-6.4, 12.4, -1.2, 1.0))):
            m.star(f's{i}', (x, y, z), 2.2 * k, 'frost', 6, w=.7, normal=(0, 1, -.3), thick=.5)
            m.fang(f'i{i}', (x, y - .3, z - .5), (0, -1, -.1), 2.4 * k, .7, 'ice')
        for i in range(4):
            q = (t + i / 4) % 1
            ball(m, f'b{i}', (.6 * math.sin(i * 2), 26 + 1.6 * q, -5 - 8 * q), (1 + 2.2 * q) * math.sin(math.pi * min(1, q + .06)) ** .5 + .12, 'fog_thin', 6, 4)
    return frames('so cold', 8, build)


@history
@looks('s')
def gray_people():
    """From Sequence 2 on people walk through the fog whom you have fought: a gray person without a face, walking, see-through from the knees down. In true size, front ahead. Frames walk."""
    def build(m, f):
        t = f / 8
        s = math.sin(t * TAU)
        j = pose('stands', knee_l=(2, 6.6, -2.6 * s), foot_l=(2, 1.2, -3.4 * s), knee_r=(-2, 6.6, 2.6 * s), foot_r=(-2, 1.2, 3.4 * s), hand_l=(5.7, 12.8, 2.2 * s), hand_r=(-5.7, 12.8, -2.2 * s), head=(0, 27.6, -1))
        m.doll('d', j, 'fog', 'fog_thin', 'fog_dark', coat='fog_thin', hat='fog_dark')
        for i in range(8):
            q = (t + i / 8) % 1
            ball(m, f'f{i}', tuple(polar(i * .381, 4 + 5 * q, 2 + 5 * q)), 2.8 * math.sin(math.pi * q) + .15, 'fog_veil', 6, 4)
    return frames('somebody you have fought', 8, build)


# ------------------------------------------------------------------ points of light, and who comes out

@history
@looks('gs')
def point_of_light():
    """Everything that ever happened is still there, as a point of light in the fog: a small gray-gold light with rings round it, half a block wide. Frames glide."""
    def build(m, f):
        t = f / 8
        s = math.sin(t * TAU)
        ball(m, 'c', (0, 0, 0), 1.0 + .12 * s, 'white_light', 7, 5)
        ball(m, 'h', (0, 0, 0), 2.6 + .3 * s, 'history_thin', 9, 6)
        for i in range(2):
            m.ring_of(f'r{i}', (0, 0, 0), 3.8 + .8 * i, .22, .22, 'yellow_thin' if i else 'history_light', 18, (.4 * (1 if i else -1), 1, .3))
    return frames('a point of light in the fog', 8, build)


@history
@looks('gs')
def points_all_round():
    """What you see when you look for something to call up: forty points of light in the fog all round you, far and near, 5 blocks wide. For your eyes. Frames glide."""
    def build(m, f):
        t = f / 8
        for i in range(40):
            y = 1 - 2 * (i + .5) / 40
            a = i * .381966 + t / 40
            r = 40 * (.6 + .4 * ((i * .618) % 1))
            p = polar(a, r * math.sqrt(1 - y * y), 26 + 24 * y + .8 * math.sin((t + i * .3) * TAU))
            k = .5 + .45 * ((i * .37) % 1) + .15 * math.sin((t + i * .2) * TAU)
            m.stud(f's{i}', tuple(p), k, 'history_light' if i % 4 else 'yellow_light')
            if i % 3 == 0:
                m.disc(f'h{i}', tuple(p), 2.6 * k, 'history_thin', tuple(unit(p - V((0, 26, 0)))), 8)
    return frames('everything is still there', 8, build)


@history
@looks('gs')
def steps_out():
    """Call It Up: a point of light in the fog opens like a door, and somebody gray steps out. Worn by whoever comes. Frames 0 to 11, they are there at frame 7."""
    def build(m, f):
        t = f / 11
        o = math.sin(math.pi * min(1, .04 + t * .92)) ** .7
        ball(m, 'c', (0, 17, 6), .6 + 3 * math.exp(-(t / .2) ** 2), 'white_light', 9, 6)
        m.panel('d', (0, 17, 6), (0, 1, 0), (0, 0, -1), 1 + 19 * o, 2 + 34 * o, 'history_thin')
        m.panel('e', (0, 17, 5.6), (0, 1, 0), (0, 0, -1), .6 + 12 * o, 1.4 + 29 * o, 'white_thin')
        for i in range(20):
            a = i / 20
            r = 5 + 12 * ease(0, .7, t)
            ball(m, f'f{i}', tuple(polar(a + .1 * t, r, 2 + (i * 7) % 30) + V((0, 0, 3))), 1.0 + 5.2 * o * (.7 + .3 * math.sin(i * 2)), 'fog_veil' if i % 3 else 'fog_thin', 7, 4, .1, i)
        for i in range(2):
            m.ring_of(f'r{i}', (0, .6, 0), 5 + (14 + 6 * i) * t, .4, 2 * (1.04 - t), 'history_light', 22)
    return frames('somebody steps out of the fog', 12, build)


@history
@looks('s')
def gray_mark():
    """What one knows them by: a thin veil of gray that runs up whoever or whatever was called up, a point of light at the breast. Worn. Frames run."""
    def build(m, f):
        t = f / 8
        for i in range(12):
            q = (t + i / 12) % 1
            k = math.sin(math.pi * q) + .04
            p = polar(i * .381, 6.6 + .8 * math.sin(i), 1 + 32 * q)
            m.slab(f'v{i}', p + V((0, 4.4 * k, 0)), p, 1.8 * k, .3 * k, polar(i * .381, 1), 'fog_thin')
        m.stud('l', (0, 21, -3.2), .7 + .12 * math.sin(t * TAU), 'history_light')
        m.disc('h', (0, 21, -3.1), 2.0, 'history_thin', segs=10)
    return frames('gray', 8, build)


@history
@looks('s')
def goes_back():
    """Their time is over: they come apart into fog from the feet up and are a point of light again, that goes out. Worn. Frames 0 to 10."""
    def build(m, f):
        t = f / 10
        z = 1.05 - ease(.75, 1, t)
        for i in range(24):
            y = (i * 13) % 32
            q = max(0, min(1, t * 1.7 - y / 32 * .7))
            p = lerp(polar(i * .381, 5, y), polar(i * .381 + .2, 9 + 4 * math.sin(i), y + 7), q)
            ball(m, f'f{i}', tuple(p), (1.6 + 3.4 * math.sin(math.pi * min(1, .1 + q * .85))) * z + .1, 'fog_pale' if i % 3 else 'fog_thin', 6, 4, .1, i)
        w = ease(.3, .6, t) * z + .02
        m.star('s', (0, 21, 0), 7 * w, 'history_light', 4, w=1.2 * w, thick=.8 * w + .02)
    return frames('fog again', 11, build)


@history
@looks('gs')
def light_goes_out():
    """And the light it was goes out: a small star that shrinks, a ring that opens. 1 block. Frames 0 to 6."""
    def build(m, f):
        t = f / 6
        m.star('s', (0, 0, 0), 6 * (1.04 - t), 'white_light', 4, w=1.3 * (1.05 - t), thick=.8 * (1.05 - t))
        m.loop('r', (0, 0, 0), 1 + 7 * t, .7 * (1.05 - t), 'history_light', deep=.4, segs=18)
    return frames('a point of light goes out', 7, build)


# ------------------------------------------------------------------ Borrow from Yesterday

@history
@looks('s')
def yesterday():
    """Borrow from Yesterday: the you of yesterday stands behind you, gray, a hand on your shoulder. In true size, a step behind. Frames breathe."""
    def build(m, f):
        t = f / 8
        s = math.sin(t * TAU)
        with m.turned(place((1.5, .5 + .25 * s, 8.5))):
            j = pose('stands', hand_r=(-3.4, 23.2, -6.6), elbow_r=(-6.4, 19, -2.6), head=(.3, 28, -.6))
            m.doll('d', j, 'fog', 'fog_thin', 'fog_pale', coat='fog_thin')
        for i in range(7):
            q = (t + i / 7) % 1
            ball(m, f'f{i}', tuple(polar(.5 + (i - 3) * .07, 8.5, 2 + 26 * q)), 2.6 * math.sin(math.pi * q) + .12, 'fog_veil', 6, 4)
        for i in range(3):
            m.slab(f'l{i}', (-1.9 + 1.5 * 0 + i * .5, 23.6, 2.2), (-1.9 + i * .5, 23.3, 1.2), .4, .3, (0, 1, 0), 'history_light')
    return frames('you, a day ago', 8, build)


@history
@looks('gs')
def yesterday_comes():
    """It steps up behind you: fog, a light, and its strength goes over into you as rings that run into your back. Worn. Frames 0 to 9; then yesterday."""
    def build(m, f):
        t = f / 9
        z = 1.05 - ease(.75, 1, t)
        for i in range(12):
            ball(m, f'f{i}', tuple(V((8 * math.sin(i * 1.7), 3 + (i * 7) % 29, 16 - 7 * t))), (2 + 4.4 * math.sin(math.pi * min(1, .05 + t * .92))), 'fog_veil' if i % 2 else 'fog_thin', 7, 4, .1, i)
        for i in range(4):
            q = max(0, min(1, t * 1.6 - i * .16))
            k = math.sin(math.pi * min(1, .04 + q * .93)) + .03
            m.ring_of(f'r{i}', (0, 20, 11 - 9 * q), 7.5 - 4 * q, .8 * k, .8 * k, 'history_light', 18, (0, 0, 1))
        rays(m, 'k', (0, 20, 1), 10, 5, 6 + 9 * t, 1.0 * math.exp(-((t - .72) / .14) ** 2) * z + .03, 'white_light', seed=2)
    return frames('yesterday lends you its strength', 10, build)


@history
@looks('gs')
def tomorrow():
    """At Sequence 0 from tomorrow as well: a you of pale light one step ahead, looking back over its shoulder. In true size. Frames glide."""
    def build(m, f):
        s = math.sin(f / 8 * TAU)
        with m.turned(place((-1.5, .5 + .25 * s, -11))):
            j = pose('walks', head=(.6, 28, .8))
            m.doll('d', j, 'white_thin', 'history_thin', 'white_thin', coat='history_thin')
            m.star('e', (.6, 28.2, 5.2), 1.3, 'white_light', 4, w=.4, normal=(0, 0, 1), thick=.3)
    return frames('you, a day later', 8, build)


# ------------------------------------------------------------------ Hide in the Fog

@history
@looks('s')
def fog_opens():
    """Hide in the Fog: a gap in history opens before you, a slit of gray light in the air, 1.5 blocks wide, 2.5 high; fog hangs out of it. Frames 0 to 8; hold 8, or play it backwards when it closes."""
    def build(m, f):
        t = ease(0, 1, f / 8)
        n = 11
        for i in range(n):
            q0, q1 = i / n, (i + 1) / n
            half = 11 * t * math.sin(math.pi * (i + .5) / n) ** .7 + .5
            y0, y1 = 1 + 40 * q0, 1 + 40 * q1
            x = 1.0 * math.sin(q0 * 6)
            m.panel(f'g{i}', (x, (y0 + y1) / 2, 0), (0, 1, 0), (0, 0, -1), half * 2, y1 - y0 + .4, ('@fog_lights', .5 - half / 26, q0, .5 + half / 26, q1))
            for s in (-1, 1):
                m.slab(f'e{i}{s}', (x + s * half, y0, -.3), (x + s * half, y1, -.3), .9, .7, (0, 0, -1), 'fog_light', ext=.1)
        for i in range(8):
            ball(m, f'f{i}', (10 * math.sin(i * 2.2) * t, 2 + (i * 5) % 34, -2 - 3 * t), .4 + 3.4 * t, 'fog_veil', 6, 4, .1, i)
    return frames('a gap in history', 9, build)


@history
@looks('gs')
def hidden_here():
    """Exactly where you went in: a hair of gray light in the air, for whoever knows. 2 blocks high. Frames glimmer."""
    def build(m, f):
        t = f / 8
        for i in range(8):
            y = 3 + 4 * i
            k = .3 + .3 * math.sin((t + i * .13) * TAU)
            m.slab(f'l{i}', (.4 * math.sin(y * .3), y, 0), (.4 * math.sin(y * .3 + 1.2), y + 4, 0), .3 + k, .3, (0, 0, -1), 'fog_light', ext=.05)
        m.stud('p', (0, 3 + 32 * t, 0), .6, 'history_light')
    return frames('here somebody went out of history', 8, build)


@history
@looks('gs')
def way_in_fog():
    """How deep you are: flat stones of light that lead down into the fog, 3 blocks to the front. States: 0 last week, 1 when the oldest house was new, 2 before there were people (further, darker, fewer)."""
    def build(m, f):
        for i in range(8):
            on = (i < 8, i % 2 == 0, i % 3 == 0)[f]
            k = 1.0 if on else .05
            m.disc(f's{i}', (3 * math.sin(i * 1.3), -1.4 * i * (f + 1) * .6, -6 * i), (4.4 - .3 * i) * k, ('history_light', 'history_thin', 'fog_thin')[f], (0, 1, 0), 10)
            m.stud(f'l{i}', (3 * math.sin(i * 1.3), 1.6 - 1.4 * i * (f + 1) * .6, -6 * i), .7 * k + .02, 'yellow_light' if f == 0 else 'white_light')
    return states('how deep', 3, build)


@history
@looks('s')
def left_in_fog():
    """At Sequence 0 you leave an enemy in there: the fog closes over them from all sides, a hand reaches out of it and is gone. Worn by the victim. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        q = ease(0, .7, t)
        for i in range(26):
            y = (i * 11) % 34
            ball(m, f'f{i}', tuple(polar(i * .381 + .1 * t, lerp(20, 5.5, q), y)), lerp(2, 6.6, q) * (1.05 - .5 * ease(.85, 1, t)), 'fog' if i % 3 else 'fog_pale', 7, 4, .12, i)
        k = math.sin(math.pi * min(1, max(.04, t * 1.5 - .55))) + .1
        m.limb('a', [(-3, 24, -4), (-4, 28, -4 - 9 * k)], 1.4 * k + .1, 1.1 * k + .1, 'skin_dead', 7, n=1)
        m.fist('h', (-4, 28.2, -4 - 9.4 * k), (0, .3, -1), (0, -1, 0), 4.4 * k, 'skin_dead', .25, 1, 1, 'nail')
    return frames('the fog closes', 10, build)


# ------------------------------------------------------------------ Old Wounds

@history
@looks('gs')
def wounds_seen():
    """Old Wounds: you see every wound somebody ever had as a gray line on them. Worn. Frames glimmer."""
    def build(m, f):
        t = f / 6
        for i, (a, b) in enumerate((((-3, 23, -3), (2.4, 17, -3.1)), ((3.6, 20.5, -3), (1.2, 14, -3.1)), ((-7.4, 21, -1.6), (-5.6, 16.6, -2.7)), ((6.2, 17, -2.8), (7.6, 13.4, -1.4)), ((-2.8, 30, -4.2), (-.8, 26.4, -4.3)), ((1.2, 10, -2.6), (3, 5, -2.7)), ((-3, 8.6, -2.6), (-1.2, 6, -2.7)))):
            k = 1 + .3 * math.sin((t + i * .3) * TAU)
            m.ray(f'a{i}', lerp(V(a), V(b), .5), V(a), .8 * k, 'history_light', .3, parts=2)
            m.ray(f'b{i}', lerp(V(a), V(b), .5), V(b), .8 * k, 'history_light', .3, parts=2)
            for q in (-.25, .25):
                c = lerp(V(a), V(b), .5 + q)
                m.slab(f's{i}{q}', c + V((.9, .5, -.2)), c - V((.9, .5, .2)), .3, .2, (0, 0, -1), 'fog_pale')
    return frames('every wound they ever had', 6, build)


@history
def wounds_open():
    """And they open again, all at once: gray lines tear, turn red, blood flies. Worn. Frames 0 to 8, the blow at frame 2."""
    def build(m, f):
        t = f / 8
        o = math.sin(math.pi * min(1, .12 + t * .84)) ** .7
        z = 1.05 - ease(.7, 1, t)
        for i, (a, b) in enumerate((((-3, 23, -3), (2.4, 17, -3.1)), ((3.6, 20.5, -3), (1.2, 14, -3.1)), ((-7.4, 21, -1.6), (-5.6, 16.6, -2.7)), ((6.2, 17, -2.8), (7.6, 13.4, -1.4)), ((-2.8, 30, -4.2), (-.8, 26.4, -4.3)), ((1.2, 10, -2.6), (3, 5, -2.7)), ((-3, 8.6, -2.6), (-1.2, 6, -2.7)))):
            c = lerp(V(a), V(b), .5)
            for s, e in ((0, a), (1, b)):
                m.ray(f'a{i}{s}', c, V(e), 1.9 * o, 'red_dark', .4 * o, parts=2)
                m.ray(f'b{i}{s}', c - V((0, 0, .25)), lerp(c, V(e), .8) - V((0, 0, .25)), 1.0 * o, 'red_light', .4 * o, parts=2)
            for q in range(3):
                d = unit(V((math.sin(i * 2 + q * 2.1), .5 + .5 * math.cos(i + q), -1.2)))
                m.stud(f'd{i}{q}', tuple(c + d * 12 * t - V((0, 15 * t * t, 0))), .75 * z, 'red')
        w = math.exp(-((f - 2) / 1.1) ** 2) + .02
        rays(m, 'r', (0, 19, -3.4), 12, 5, 7 + 12 * t, 1.0 * w, 'history_light', seed=4)
    return frames('old wounds open', 9, build)


# ------------------------------------------------------------------ A Scene from the Past

@history
@looks('gs')
def scene_opens():
    """A whole piece of the past comes back: a ring of gray light runs outward over the ground, in it the ground turns to another time, 1 block from the middle to the ring at frame 11 (widen it to 32). Frames 0 to 11; backwards it goes."""
    def build(m, f):
        t = f / 11
        r = 1 + 15 * t
        z = 1.04 - .4 * ease(.85, 1, t)
        for i in range(30):
            a = i / 30
            h = (4 + 2.4 * math.sin(i * 1.9 + t * 7)) * z
            m.ray(f'w{i}', polar(a, r, 0), polar(a + .01, r + .6, h), 3.6 * z, 'fog_thin' if i % 3 else 'history_light', .4, polar(a, 1), parts=2)
        m.ring_of('r', (0, .3, 0), r, .5, .9 * z, 'white_light', 30)
        for i in range(9):
            m.disc(f'c{i}', tuple(polar(i / 9, r * .55, .2)), r * .34, 'fog_faint', (0, 1, 0), 10)
    return frames('the past comes back', 12, build)


@history
def hall_column():
    """The Hall of Consuls of the Tudor-Trunsoest Empire: a column that is bent as if one saw it through water, 5 blocks high, black and violet with a golden crown. Frames bend."""
    def build(m, f):
        t = f / 8
        rows = []
        for q in range(9):
            y = 80 * q / 8
            x = 5 * math.sin(q * .9 + t * TAU) * math.sin(math.pi * q / 8)
            r = 6.4 - 1.0 * math.sin(math.pi * q / 8) + 2.6 * (q in (0, 8))
            rows.append([V((x - math.sin(a) * r, y, 2 * math.cos(q * .8 + t * TAU) * math.sin(math.pi * q / 8) - math.cos(a) * r)) for a in (i / 12 * TAU + q * .16 for i in range(12))])
        m.skin('c', rows[::-1], 'velvet', lap=1.04, lap_h=1.03)
        for i, y in enumerate((3, 77)):
            m.ring_of(f'r{i}', (0, y, 0), 8.8, 4, 2, 'gold_dark', 12)
        for i in range(6):
            m.ray(f'k{i}', polar(i / 6, 8, 79), polar(i / 6, 13, 90), 4.6, 'gold_dark', 1.2, polar(i / 6, 1), parts=2)
    return frames('a column as if under water', 8, build)


@history
def hall_seat():
    """One of the consuls' high seats: crooked, its back leans the wrong way, a gray figure sits in it whose head is on upside down. 2 blocks wide, 4 high. Frames: it turns its hand."""
    def build(m, f):
        t = f / 8
        s = math.sin(t * TAU)
        m.brick('b', (-11, 0, -9), (11, 4, 10), 'velvet')
        m.brick('s', (-9, 4, -6), (9, 13, 8), 'black_edge')
        m.slab('r', (0, 12, 8), (9, 58, 11), 17, 2.4, (0, .1, -1), 'velvet')
        for q in (-1, 1):
            m.slab(f'a{q}', (q * 9.6, 21, -7), (q * 10.6, 19 + q, 8), 2.6, 2.2, (0, 1, 0), 'gold_dark')
            m.ray(f'h{q}', (9 + q * 7, 54, 11), (13 + q * 9, 71, 13), 4.6, 'gold_dark', 1.8, parts=3)
        ball(m, 'bo', (0, 20, 1), 5.0, 'fog_dark', 9, 6, tall=1.5)
        m.slab('l1', (-2.6, 14, -1), (-2.6, 13.4, -9), 3.4, 3, (0, 1, 0), 'fog_dark')
        m.slab('l2', (2.6, 14, -1), (2.6, 13.4, -9), 3.4, 3, (0, 1, 0), 'fog_dark')
        m.slab('m1', (-2.6, 13, -9), (-2.6, 4, -9.6), 3, 2.8, (0, 0, -1), 'fog_dark')
        m.slab('m2', (2.6, 13, -9), (2.6, 4, -9.6), 3, 2.8, (0, 0, -1), 'fog_dark')
        m.limb('ar', [(-5, 25, 0), (-9.4, 21, -2), (-10, 22 + .6 * s, -8)], 1.6, 1.1, 'fog_dark', 7, n=4)
        with m.turned(place((0, 0, 0), z=180 + 6 * s, about=(0, 33, -.5))):
            m.face('f', (0, 33, -2.2), 7, 8.4, 'fog', eyes='hollow', mouth='smile')
            ball(m, 'hh', (0, 33, .6), 4.0, 'fog_dark', 9, 6)
    return frames('a consul', 8, build)


@history
def hall_table():
    """The table of the consuls, 4 blocks long to the front, that runs downhill and does not end where it should: goblets stand on its side, a map hangs up instead of down."""
    m = Thing('the table of the consuls')
    pts = [V((0, 15, 24)), V((3, 13, 8)), V((-2, 16, -8)), V((2, 11, -24)), V((7, 19, -36))]
    for i in range(4):
        m.slab(f't{i}', pts[i], pts[i + 1], 21, 2.2, (.12 * (i - 1), 1, .1), 'wood_dark', ext=.4)
        m.slab(f'e{i}', pts[i] - V((0, 1.6, 0)), pts[i + 1] - V((0, 1.6, 0)), 18, 1, (.12 * (i - 1), 1, .1), 'gold_dark', ext=.2)
    for i, (x, z, y) in enumerate(((-7, 20, 13), (8, 17, 13), (-7, -17, 12), (9, -21, 10))):
        m.limb(f'l{i}', [(x, y, z), (x * 1.5, y * .5, z + 3), (x * 1.1, 0, z)], 1.8, 1.4, 'wood_dark', 7, n=4)
    for i, (x, y, z, a) in enumerate(((-6, 16, 12, 0), (5, 14, 2, 80), (-5, 17, -7, -20), (6, 15, -14, 100), (-3, 14.4, -19, 0))):
        with m.turned(place((x, y, z), z=a)):
            lathe(m, f'g{i}', [(2.2, 5.4), (1.8, 3.4), (.5, 2.8), (.5, .8), (1.9, .1)], 'gold', 8, back='red_dark')
    m.panel('m', (1, 26, 3), (0, 1, -.1), (0, .2, -1), 17, 12, '@paper_printed', 'paper_old')
    return m


@history
@looks('gs')
def distorted():
    """An ability that goes wrong in the hall: a path of violet light that bends back like a hook, 1 block to the front. Frames run."""
    def build(m, f):
        t = f / 6
        p = lambda q: V((5 * (1 - math.cos(math.pi * q * 1.15)) * q, 0, -16 * math.sin(math.pi * q * .62)))
        for i in range(12):
            q0, q1 = i / 12, (i + 1) / 12
            on = .35 + .65 * math.exp(-(((q0 - t + 1.5) % 1 - .5) / .16) ** 2)
            m.slab(f'l{i}', p(q0), p(q1), 1.3 * on, .7 * on, (0, 1, 0), 'mysteries_light', ext=.08)
        d = unit(p(1) - p(.94))
        m.ray('h', p(1), p(1) + d * 4.4, 4, 'mysteries_light', .8, (0, 1, 0), parts=3)
    return frames('it goes wrong', 6, build)


@history
def war_banner():
    """A battlefield of the Fourth Epoch: a torn banner on a broken lance in the mud, a shield beside it. 1.5 blocks wide, 4 high. Frames: the banner hangs and stirs."""
    def build(m, f):
        t = f / 8
        m.slab('p', (5, 0, 0), (0, 58, 1.5), 1.5, 1.5, (0, 0, -1), 'wood_dark')
        m.ray('q', (0, 57, 1.5), (-.8, 67, 1.8), 4, 'rust', 1.0, parts=3)
        n = 7
        rows = []
        for q in range(6):
            y = 54 - 6.2 * q
            rows.append([V((.6 + (54 - y) * .06 - lerp(0, 22 - 3 * q * (.6 + .4 * math.sin(q * 3)), i / n), y - 3 * (i / n) ** 2 + .8 * math.sin(i + q), 1.6 + 1.8 * math.sin((i / n * 1.2 - t) * TAU + q * .5) * i / n)) for i in range(n + 1)])
        m.skin('b', rows, 'red_dark', closed=False, back='red_dark', lap=1.05, lap_h=1.05, skip={(1, 5), (3, 2), (3, 6), (4, 4), (4, 6)})
        m.star('s', (-8, 41, .6), 4.4, 'gold_dark', 5, w=1.7, thick=.6)
        with m.turned(place((9, 5, -5), x=-62, y=30)):
            m.disc('sh', (0, 0, 0), 7.4, 'rust', segs=12)
            m.loop('sr', (0, 0, -.4), 7.2, 1.2, 'iron', deep=1.2, segs=14)
            m.stud('sb', (0, 0, -1), 1.8, 'iron')
        ball(m, 'mu', (4, 0, 1), 7, 'earth', 9, 4, .15, 2, tall=.4)
        m.slab('sw', (-9, 0, -6), (-12, 17, -3), 1.8, .6, (0, 0, -1), 'rust')
        m.slab('sg', (-13.8, 14.2, -3.4), (-9.4, 15.2, -3.4), 1.2, 1.0, (0, 0, -1), 'iron')
    return frames('a banner in the mud', 8, build)


@history
def war_wheel():
    """What is left of a war machine: a wheel taller than a person, half sunk in the mud, beams, arrows. 3 blocks wide, 2.5 high."""
    m = Thing('what is left of a war machine')
    c = V((0, 13, 0))
    with m.turned(place((0, 0, 0), x=18, z=8, about=tuple(c))):
        m.loop('w', tuple(c), 21, 3.4, 'wood_dark', deep=4, segs=18)
        m.loop('i', tuple(c - V((0, 0, .4))), 23, 1.2, 'rust', deep=4.4, segs=18)
        for i in range(8):
            a = i / 8 * TAU
            if i != 2:
                m.slab(f's{i}', c, c + V((math.sin(a) * 20, math.cos(a) * 20, 0)), 2.4, 2.2, (0, 0, -1), 'wood')
        ball(m, 'n', tuple(c), 4.2, 'iron', 9, 6)
    m.slab('b1', (-24, 1, 9), (18, 13, 13), 5, 4, (0, 1, -.2), 'wood_dark')
    m.slab('b2', (20, 0, -9), (6, 21, 9), 4, 4, (0, .3, -1), 'wood')
    for i in range(6):
        a, y = i * .381, 6 + 4 * (i % 3)
        p = V((-14 + 6 * i, y * .7, -6 + 2 * (i % 2)))
        d = unit(V((.3 * math.sin(i * 2), 1, .5)))
        m.slab(f'a{i}', p, p + d * 13, .6, .6, (0, 0, -1), 'wood_pale')
        m.ray(f'f{i}', p + d * 11, p + d * 15, 2.2, 'fog_pale', .3, parts=2)
    for i in range(5):
        ball(m, f'm{i}', (-20 + 10 * i, -1, 4 * math.sin(i * 2)), 8, 'earth', 8, 4, .15, i, tall=.45)
    return m


@history
@looks('d')
def war_dead():
    """The dead of both armies are still at it: two gray soldiers in old armour, sword against lance, 2 blocks wide. In true size. Frames strike."""
    def build(m, f):
        t = f / 8
        s = math.sin(t * TAU)
        for q, x in enumerate((-10, 10)):
            y = 90 if x < 0 else -90
            with m.turned(place((x, 0, 0), y=-y)):
                k = s if q else -s
                j = pose('strikes', hand_r=(-3.4, 23 + 5 * k, -8 - 2 * k), elbow_r=(-6.8, 20 + 2 * k, -2.6), knee_l=(2.4, 6.2, -3.6), foot_l=(2.4, .9, -4.4))
                m.doll(f'd{q}', j, 'fog_dark' if q else 'fog', 'iron' if q else 'rust', 'bone_dark')
                m.ring_of(f'h{q}', (0, 30.6, 0), 4.6, 2.6, .9, 'iron' if q else 'rust', 10)
                m.ray(f'c{q}', (0, 31.6, 0), (0, 37, 1), 3, 'red_dark' if q else 'coat_blue', 2, (1, 0, 0), parts=2)
                p = V(j['hand_r'])
                if q:
                    m.ray(f'w{q}', p, p + V((2, 7 + 3 * k, -15)), 1.8, 'rust', .6, (1, 0, 0), parts=3)
                    m.slab(f'g{q}', p + V((-2.4, .6, 0)), p + V((2.4, .4, 0)), 1, 1, (0, 1, 0), 'iron')
                else:
                    m.slab(f'w{q}', p + V((-1, -4, 12)), p + V((1, 5 + 2 * k, -14)), 1.0, 1.0, (0, 1, 0), 'wood_dark')
                    m.ray(f'g{q}', p + V((1, 5 + 2 * k, -14)), p + V((1.4, 7 + 2.4 * k, -20)), 2.4, 'rust', .8, (1, 0, 0), parts=2)
        w = max(.02, s) ** 3 + .02
        rays(m, 'k', (0, 27, 0), 8, 1, 2 + 5 * w, .7 * w, 'white_light', (0, 0, -1), seed=3)
    return frames('they are still at it', 8, build)


@history
@looks('s')
def old_sea():
    """Before the land rose: something with many fins goes by overhead, as long as five blocks, a shadow with a row of pale lights down its side. Front ahead. Frames swim."""
    def build(m, f):
        t = f / 8
        n = 10
        sp = [V((4 * math.sin((i / n * 1.3 - t) * TAU) * (.3 + i / n), 0, -36 + 80 * i / n)) for i in range(n + 1)]
        rad = [2.5, 7, 9.5, 10, 9, 7.6, 6, 4.6, 3.4, 2.2, .9]
        rows = [[p + V((-math.sin(a) * r * .75, math.cos(a) * r, 0)) for a in (k / 10 * TAU for k in range(10))] for p, r in zip(sp, rad)]
        m.skin('b', rows, 'whale', lap=1.04, lap_h=1.04)
        for i in range(1, 9):
            for s in (-1, 1):
                m.ray(f'f{i}{s}', sp[i] + V((s * rad[i] * .6, -rad[i] * .3, 0)), sp[i] + V((s * (rad[i] + 9), -rad[i] * .5 - 3 + 4 * math.sin((t + i * .12) * TAU), 6)), 4.4, 'whale_pale', .7, (0, 1, 0), parts=2)
                m.stud(f'l{i}{s}', tuple(sp[i] + V((s * rad[i] * .74, rad[i] * .2, 0))), .9, 'water_thin' if False else 'white_light')
            m.ray(f'd{i}', sp[i] + V((0, rad[i] * .9, 0)), sp[i] + V((0, rad[i] + 6, 5)), 4, 'whale', .7, (1, 0, 0), parts=2)
        for s in (-1, 1):
            m.stud(f'e{s}', tuple(sp[1] + V((s * 5.0, 2.4, -2))), 1.3, 'yellow_light')
        for i in range(5):
            m.fang(f't{i}', tuple(sp[0] + V(((i - 2) * 1.3, -1.6, -.4))), (0, -1, -.4), 3, .9, 'tooth')
    return frames('something in the old sea', 8, build)


@history
@looks('s')
def sea_weed():
    """Weed as high as a tree, for the bottom of that sea: 1 block wide, 5 high, small bubbles. Frames sway."""
    def build(m, f):
        t = f / 8
        for q in range(4):
            x, z = 4 * math.sin(q * 1.7), 4 * math.cos(q * 2.3)
            p = lambda u: V((x + 5 * u * math.sin(u * 3 + t * TAU + q), (58 + 10 * (q % 3)) * u, z + 3 * u * math.cos(u * 3 + t * TAU + q)))
            for i in range(9):
                m.slab(f's{q}{i}', p(i / 9), p((i + 1) / 9), 1.1 * (1.1 - i / 9), .8, (.2, 0, -1), 'leaf', ext=.1)
                if i:
                    s = 1 if i % 2 else -1
                    m.leaf(f'l{q}{i}', tuple(p(i / 9)), tuple(p(i / 9) + V((s * 7, 5, 1.5 * math.sin(t * TAU + i)))), 2.8, (0, .3, -1), 'leaf', bend=.8)
        for i in range(6):
            u = (t + i / 6) % 1
            m.stud(f'b{i}', (5 * math.sin(i * 2), 66 * u, 5 * math.cos(i * 3)), .9 * math.sin(math.pi * u) + .04, 'water_thin')
    return frames('weed as high as a tree', 8, build)


@history
def silver_tower():
    """The City of Silver: a broken tower of silver-gray stone, 3 blocks wide and 7 high, dark windows, no light anywhere. State n: one of two (a tower, a wall with an arch)."""
    def build(m, f):
        rnd = np.random.RandomState(4 + f)
        if f == 0:
            lathe(m, 't', [(17, 92), (18, 60), (20, 6), (22, 0)], 'silver_sky', 12, back='stone_dark')
            for i in range(12):
                h = 6 + 20 * abs(math.sin(i * 1.3))
                p, q = polar(i / 12, 17, 90), polar((i + 1) / 12, 17, 90)
                m.panel(f'k{i}', (p + q) / 2 + V((0, h / 2, 0)), (0, 1, 0), tuple(polar((i + .5) / 12, 1)), np.linalg.norm(q - p) * 1.04, h, 'silver_sky', 'stone_dark', 1.6, 'stone_dark')
            for i in range(7):
                a, y = i * .381, 14 + 11 * i
                c = polar(a, 20.4 - y * .032, y)
                m.panel(f'w{i}', tuple(c), (0, 1, 0), tuple(polar(a, 1)), 4.4, 9, 'void', None, .2)
                m.ray(f'v{i}', c + V((0, 4.4, 0)), c + V((0, 8, 0)), 4.4, 'void', .2, tuple(polar(a, 1)), parts=2)
            for y in (6, 38, 70):
                m.ring_of(f'r{y}', (0, y, 0), 20.6 - y * .035, 2.4, 1.6, 'silver', 14)
            for i in range(14):
                m.stud(f'x{i}', (0, -5 - .01 * i, 0), .05, 'void')
        else:
            for s in (-1, 1):
                m.brick(f'p{s}', (min(s * 12, s * 24), 0, -6), (max(s * 12, s * 24), 40 + 12 * (s > 0), 6), 'silver_sky')
                m.brick(f'q{s}', (min(s * 11, s * 25), 38, -7), (max(s * 11, s * 25), 42, 7), 'silver')
            m.arch('a', [V((math.cos(a) * 15, 40 + math.sin(a) * 15, 0)) for a in np.linspace(.0, math.pi * .72, 9)], 7, 11, 'silver_sky')
            for i in range(9):
                p = V((-20 + 40 * rnd.rand(), 2, -14 + 28 * rnd.rand()))
                with m.turned(place(tuple(p), x=40 * rnd.rand(), y=90 * rnd.rand(), z=30 * rnd.rand())):
                    m.brick(f's{i}', (-4, -2, -3), (4, 3, 3), 'silver_sky')
            for i in range(6):
                m.ray(f'n{i}', (12 + 2.2 * i, 52, 0), (12 + 2.2 * i, 52 + 9 * abs(math.sin(i * 2.2)) + 1, 0), 2.6, 'silver_sky', 9, parts=2)
    return states('the City of Silver', 2, build)


@history
@looks('d')
def dark_finds():
    """Whoever stands in the dark for 3 seconds is found by what lives there: something with too many arms unfolds behind them and closes. Worn by the victim. Frames 0 to 9, the blow at frame 6."""
    def build(m, f):
        t = f / 9
        up = ease(0, .45, t)
        cl = ease(.5, .7, t)
        z = 1.04 - .8 * ease(.85, 1, t)
        for i in range(8):
            s = 1 if i % 2 else -1
            y = 12 + 6 * (i // 2)
            root = V((s * 1.5, y, 13))
            mid = V((s * (6 + 13 * up), y + 13 * up + 2 * (i // 2), lerp(12, 4, up)))
            tip = lerp(V((s * (9 + 14 * up), y + 4 + 6 * up, lerp(10, -11, up))), V((s * 2.5, y + 2, -6)), cl)
            line = through([root, mid, tip], 6)
            for q in range(6):
                w = (2.2 - .28 * q) * z
                m.slab(f'a{i}{q}', line[q], line[q + 1], w, w, (0, 1, .1), 'black_edge' if q % 2 else 'black', ext=.15)
            m.fang(f'c{i}', tuple(line[6]), tuple(unit(line[6] - line[5]) + V((0, -.4, 0))), 4.6 * z, 1.4 * z, 'bone_dark')
        ball(m, 'b', (0, 20 + 9 * up, 15), (3 + 6 * up) * z, 'black', 9, 6, .15, 2, tall=1.4)
        for i in range(7):
            m.stud(f'e{i}', (3.6 * math.sin(i * 2.4), 28 + 9 * up * math.cos(i * 1.6) * .6 + 3 * up, 15 - 8 * up * z), (.15 + .75 * up) * z, 'white_light')
    return frames('it finds them in the dark', 10, build)


@history
def harbour():
    """The harbour when the weather changed: a pier of old planks with bollards and rope, a lamp on a pole that is out, 3 blocks wide and long. States: 0 the pier, 1 the mast of a sunk ship with its yard and a torn sail, 7 blocks high."""
    def build(m, f):
        if f == 0:
            for i in range(8):
                z = -24 + 6 * i
                m.brick(f'p{i}', (-22, 5 + .3 * (i % 2), z + .3), (22, 6.6 + .3 * (i % 2), z + 5.8), 'wood' if i % 3 else 'wood_dark')
            for x in (-19, 19):
                for z in (-20, 18):
                    lathe(m, f'l{x}{z}', [(2.6, 12), (2.6, -14)], 'wood_dark', 8, cx=x, cz=z)
                    lid(m, f'll{x}{z}', (x, 12, z), 2.6, 'wood', segs=8)
                    m.ring_of(f'r{x}{z}', (x, 9, z), 2.9, 1.8, .8, 'twine', 10)
            m.chain('c', [(-19, 10, -20), (-20, 5, -8), (-20.5, 5.4, 5), (-19, 10, 18)], 1.6, .7, 'rust')
            m.slab('s', (14, 6, 0), (14, 47, 0), 1.6, 1.6, (0, 0, -1), 'iron')
            m.slab('t', (14, 45, 0), (6, 47, 0), 1.2, 1.2, (0, 0, -1), 'iron')
            lamp(m, 'la', (6, 34, 0), 1.0, 0)
            m.ring_of('co', (-8, 7.4, 6), 4.4, 1.4, 1.6, 'twine', 14)
            m.ring_of('cp', (-8, 8.6, 6), 3.6, 1.4, 1.6, 'twine', 14)
        else:
            m.limb('m', [(0, -4, 0), (5, 112, 4)], 3.2, 1.8, 'wood', 8, n=5)
            m.limb('y', [(-27, 84, 0), (4, 80, 2), (31, 70, 4)], 1.5, 1.5, 'wood_dark', 7, n=4)
            rows = []
            for q in range(5):
                y = 80 - 10 * q
                rows.append([V((lerp(24, -22, i / 7), y + 4 - 8 * (1 - i / 7) + 2 * math.sin(i * 2 + q) * (q == 4) * 3, -3 - 5 * math.sin(math.pi * q / 4) * math.sin(math.pi * i / 7))) for i in range(8)])
            m.skin('s', rows, 'fog_dark', closed=False, back='fog_dark', lap=1.04, lap_h=1.04, skip={(3, 1), (2, 4), (3, 4), (3, 6), (1, 6)})
            m.ring_of('n', (4, 94, 3), 5.6, 1.4, 1.2, 'wood_dark', 10)
            for i in range(4):
                s = 1 if i % 2 else -1
                m.slab(f'r{i}', (4.4, 104 - 12 * (i // 2), 3.4), (s * (20 + 4 * i), 0, 12 * (1 if i < 2 else -1)), .5, .5, (0, 0, -1), 'twine')
            for i in range(10):
                m.stud(f'x{i}', (0, -5 - .01 * i, 0), .05, 'void')
    return states('the harbour', 2, build)


@history
@looks('s')
def weather():
    """Whoever is under the open sky is struck by something nobody has ever seen: the air folds down in the form of a hand with seven fingers, only its edges show. 6 blocks high, the ground at y 0. Frames 0 to 8, the blow at frame 5."""
    def build(m, f):
        t = f / 8
        y = lerp(80, 6, ease(0, .62, t))
        z = 1.05 - ease(.75, 1, t)
        for i in range(7):
            a = i / 7
            c = ease(.35, .65, t)
            root = polar(a, 5, y + 10)
            mid = polar(a, lerp(19, 14, c), y + 6)
            tip = polar(a, lerp(25, 9, c), y - 6)
            tip[1] = max(.6, tip[1])
            for q, (u, v, w) in enumerate(((root, mid, 5), (mid, tip, 3.6))):
                m.slab(f'f{i}{q}', u, v, w * z, w * .5 * z, polar(a, 1), 'air', ext=.1)
                m.slab(f'e{i}{q}', u, v, .8 * z, .8 * z, polar(a, 1), 'fog_light', ext=.05)
        ball(m, 'p', (0, y + 13, 0), 9 * z, 'air', 9, 6, tall=.7)
        m.limb('w', [(0, y + 16, 0), (2, y + 44, 3)], 5.4 * z, 3.0 * z, 'air', 9, n=3)
        w = math.exp(-((f - 5.2) / 1.0) ** 2) + .02
        for i in range(2):
            m.ring_of(f'r{i}', (0, 1, 0), 6 + 24 * ease(.55, 1, t) * (1 + .3 * i), .6, 3.0 * w, 'fog_light', 24)
        shards(m, 's', 12, (0, 2, 0), 4, 28, ('stone', 'fog_pale', 'earth'), ease(.6, 1, t), (.5, 1.6), 6, .5)
    return frames('something nobody has ever seen', 9, build)


@history
@looks('gs')
def scene_kept():
    """Your own scene: a place you recorded yourself, kept as a small picture in a drop of gray light over your hand: a house, a tree, a lamp. 1 block wide. Frames turn."""
    def build(m, f):
        with m.turned(place((0, 0, 0), y=360 * f / 12 / 4)):
            ball(m, 'g', (0, 5, 0), 7.4, 'glass', 12, 8)
            m.disc('gr', (0, 2, 0), 6.0, 'fog', (0, 1, 0), 12)
            for s in range(4):                                         # everything in it four times, so that a quarter turn comes back to itself
                with m.turned(place((0, 0, 0), y=90 * s)):
                    m.brick(f'h{s}', (1.4, 2, 1.4), (4, 4.6, 4), 'fog_pale')
                    m.ray(f'hr{s}', (2.7, 4.5, 2.7), (2.7, 7, 2.7), 3.4, 'fog_dark', 3.4, parts=3)
                    m.stud(f'hl{s}', (2.7, 3.4, 4.1), .45, 'yellow_light')
            m.slab('t', (0, 2, 0), (0, 5, 0), .7, .7, (0, 0, -1), 'fog_dark')
            ball(m, 'tl', (0, 6.4, 0), 1.9, 'fog_light', 6, 5)
        m.ring_of('r', (0, 5, 0), 8.2, .35, .35, 'history_light', 22, (.2, 1, .1))
    return frames('a place you keep', 12, build)


@history
@looks('d')
def music_box():
    """The sound of History, as a thing: a small music box whose drum turns the wrong way round, its lid open, a gray dancer on it. Half a block. Frames turn backwards."""
    def build(m, f):
        t = f / 8
        m.brick('b', (-5, 0, -3.6), (5, 4, 3.6), 'wood')
        m.brick('g', (-4.4, 4, -3), (4.4, 4.3, 3), 'velvet_red')
        m.slab('l', (0, 4, 3.6), (0, 10.4, 6.2), 10, .8, (0, .3, -1), 'wood')
        m.slab('li', (0, 4.6, 3.2), (0, 9.8, 5.4), 8.4, .3, (0, .3, -1), 'silver')
        for i in range(5):
            m.slab(f'c{i}', (-2.4 + .9 * i, 4.8, -1.4), (-2.4 + .9 * i, 4.8, -2.8), .5, .25, (0, 1, 0), 'silver')
        a = -t * TAU / 4
        m.limb('d', [(-3, 5, .2), (1.6, 5, .2)], 1.0, 1.0, 'brass', 8, n=1)
        for i in range(8):
            q = a + i / 8 * TAU * 1
            m.stud(f'p{i}', (-2.6 + .55 * i, 5 + math.cos(q * 1) * 1.1, .2 + math.sin(q * 1) * 1.1), .22, 'gold')
        with m.turned(place((3, 4.4, .2), y=-90 * t)):
            for i in range(4):
                m.ray(f's{i}', (0, 2.2, 0), V((0, .6, 0)) + polar(i / 4, 1.5), 1.8, 'fog_pale', .3, tuple(polar(i / 4, 1)), parts=2)
                m.slab(f'a{i}', (0, 3.2, 0), V((0, 4.4, 0)) + polar(i / 4, 1.2), .3, .3, (0, 1, .1), 'fog_pale')
            ball(m, 'h', (0, 4.2, 0), .7, 'fog_light', 6, 4)
            m.slab('t', (0, 1.6, 0), (0, 3.8, 0), .8, .8, (0, 0, -1), 'fog_pale')
        m.slab('k', (5, 2, 0), (6.6, 2, 0), .5, .5, (0, 1, 0), 'brass')
        m.loop('kr', (7.2, 2, 0), .9, .4, 'brass', normal=(math.cos(a), 0, math.sin(a)) if False else (0, math.sin(a), math.cos(a)), deep=.4, segs=8)
    return states('a music box that plays backwards', 8, build)
