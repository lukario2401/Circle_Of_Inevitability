"""Shelf 'forms': what a Fool turns into from Sequence 4 on, and how the last step looks."""
import math

import numpy as np

import textures  # noqa: F401
from common import drops, emblem, eye, fire, fog_skin, rays, rising, scatter, shards, sheet, small_eye, smoke, smooth_face, tentacle, velvet, worm, wriggle
from kit import LOOKS, TAU, Thing, V, add, ball, ease, frames, front_to, lathe, lerp, lid, looks, place, polar, pose, shelf, states, through, unit  # noqa: F401

forms = shelf('forms')


# ------------------------------------------------------------------ Sequence 4: fifty worms in the shape of a person

def _body_line(q, side):
    """Where on a body the worms lie: q runs up from the feet to the head."""
    return q


BONES = [((-2.1, 1, 0), (-2, 12, 0), 2.0, 5), ((2.1, 1, 0), (2, 12, 0), 2.0, 5), ((0, 11, 0), (0, 24, 0), 3.8, 11), ((-5, 23, 0), (-6.4, 11.6, -1), 1.7, 5), ((5, 23, 0), (6.4, 11.6, -1), 1.7, 5), ((0, 24.6, 0), (0, 32.4, 0), 3.0, 6)]


def _person_of_worms(m, t, spread=0.0, r=.95, walk=0.0, seed=0):
    k = 0
    for b, (a, e, rad, n) in enumerate(BONES):
        a, e = V(a, float), V(e, float)
        if walk and b < 2:
            a = a + V((0, 0, 4 * walk * (1 if b else -1)))
        if walk and b in (3, 4):
            e = e + V((0, 0, 3.4 * walk * (1 if b == 3 else -1)))
        axis = unit(e - a)
        side = unit(np.cross(axis, (0, .2, 1)))
        up = np.cross(side, axis)
        for i in range(n):
            q = (i + .5) / n
            a0 = i * 2.4 + b + .5 * math.sin(t * TAU + i * 1.3 + b)
            pts = []
            for s in range(5):
                an = a0 + s * .62 * (1 if (i + b) % 2 else -1)
                along = q + (s - 2) * .045 * (1 if i % 2 else -1)
                p = lerp(a, e, along) + (side * math.cos(an) + up * math.sin(an)) * rad * (1 + .1 * math.sin(t * TAU + s + i))
                if spread:
                    p = p + unit(p - V((0, p[1], 0)) + V((.01, 0, 0))) * spread * (3 + 3 * math.sin(k * 1.7)) + V((0, -spread * p[1] * .1 * abs(math.sin(k)), 0))
                pts.append(p)
            worm(m, f'w{k}', pts, r * (.95 if b != 2 else 1.1), segs=4, rings=2, feelers=0)
            k += 1
    return k


@forms
@looks('s')
def form_4():
    """Sequence 4: you fall apart into worms, see-through with dark patterns, and black threads hold them together in the shape of a person. In true size, drawn in place of the body. Frames crawl."""
    def build(m, f):
        t = f / 8
        _person_of_worms(m, t)
        pts = [(0, 33, 0), (4.8, 24.4, 0), (6.8, 11, -1), (4.8, 24.4, 0), (-4.8, 24.4, 0), (-6.8, 11, -1), (-4.8, 24.4, 0), (0, 12, -3.6), (-2.4, 1, -1.6), (0, 12, -3.6), (2.4, 1, -1.6)]
        for i in range(10):
            m.slab(f't{i}', pts[i], V(pts[i + 1]) + V((.01, .01, .01)), .4, .4, (.3, 0, -1), 'thread_seen', ext=.03)
        for i in range(7):
            y = 4 + 4.4 * i
            r = (3.2, 3.6, 5.2, 5.4, 6.4, 5.4, 4.0)[i]
            m.ring_of(f'r{i}', (0, y, 0), r + .8, .35, .35, 'thread_seen', 10, (.25 * (-1) ** i, 1, .2 * (-1) ** (i // 2)))
        small_eye(m, 'e', (0, 28.6, -4.2), 2.6, 1 - .9 * max(0, math.cos(t * TAU)) ** 8, .6 * math.sin(t * TAU))
    return frames('worms in the shape of a person', 8, build)


@forms
@looks('s')
def form_4_walks():
    """The same, walking. Frames walk."""
    def build(m, f):
        t = f / 8
        s = math.sin(t * TAU)
        _person_of_worms(m, t, walk=s)
        for i in range(7):
            y = 4 + 4.4 * i
            r = (4.6, 4.4, 5.2, 5.4, 6.4, 5.4, 4.0)[i]
            m.ring_of(f'r{i}', (0, y, 0), r + .8, .35, .35, 'thread_seen', 10, (.25 * (-1) ** i, 1, .2 * (-1) ** (i // 2)))
        small_eye(m, 'e', (0, 28.6, -4.2), 2.6, 1, .6 * s)
    return frames('they walk', 8, build)


@forms
@looks('s')
def falls_apart():
    """The change: a person comes apart into worms that spread and are drawn together again by black threads. Worn. Frames 0 to 11, only worms from frame 4 on. Backwards the worms gather into a body again."""
    def build(m, f):
        t = f / 11
        out = math.sin(math.pi * min(1, t * 1.02))
        _person_of_worms(m, t, spread=1.5 * out, r=.9)
        for i in range(8):
            a = i / 8
            q = ease(.55, 1, t)
            m.slab(f't{i}', polar(a, 16 - 9 * q, 34 - 3 * q), polar(a + .3, 16 - 9 * q, 3), .1 + .3 * q, .1 + .3 * q, polar(a, 1), 'thread_seen')
    return frames('a person comes apart', 12, build)


# ------------------------------------------------------------------ Sequence 3: three heaps

@forms
@looks('s')
def form_3():
    """Sequence 3: one of the three heaps you are at once, a mound of worms, 1.5 blocks wide and high, whose patterns move; a single eye wanders over it. In true size; put three of them. Frames crawl."""
    def build(m, f):
        t = f / 8
        ball(m, 'c', (0, 5, 0), 10, 'worm_dark', 10, 6, .12, 2, tall=.9)
        k = 0
        for lay, (y, r, n) in enumerate(((2.4, 13, 11), (7, 11.4, 9), (12, 9, 7), (16.4, 5.6, 5), (19.4, 2.0, 2))):
            for i in range(n):
                a = i / n + lay * .07 + (.5 / n) * math.sin(t * TAU + lay)
                pts = [polar(a + (s - 2) * .036 * 13 / (r + 3), r + .8 * math.sin(s * 1.7 + t * TAU + i), y + .9 * math.sin(s * 1.3 + i * 2 + t * TAU)) for s in range(6)]
                worm(m, f'w{k}', pts, 1.35, segs=5, rings=2, feelers=3 if i % 3 == 0 else 0)
                k += 1
        a = .02 + .05 * math.sin(t * TAU)
        small_eye(m, 'e', tuple(polar(a, 11.4, 12)), 5.0, 1 - .9 * max(0, math.cos(t * TAU)) ** 8, .4 * math.sin(t * TAU), tuple(polar(a, 1, .3)))
    return frames('a heap of worms', 8, build)


@forms
@looks('s')
def heaps_split():
    """One body becomes three heaps, or you go from one to the other: a stream of worms runs over the ground, 1 block to the front (stretch it). Frames run."""
    def build(m, f):
        t = f / 8
        for i in range(8):
            q = (t + i / 8) % 1
            x = 3.4 * math.sin(i * 2.4)
            worm(m, f'w{i}', wriggle((x, 1.1 + .6 * (i % 2), -16 * q), (0, 0, -1), 6.5, 1.0, t + i * .3, 5), 1.0 * (.75 + .25 * math.sin(math.pi * q)), rings=2)
    return frames('worms run over the ground', 8, build)


# ------------------------------------------------------------------ Sequence 2 and 1: the vortex

def _vortex(m, t, dark=False):
    n = 3
    rows = []
    for q in range(9):
        u = q / 8
        r = 5 + 15 * abs(u - .28) ** 1.2 * 1.5 + 4 * math.exp(-((u - .75) / .2) ** 2)
        y = 48 * u
        rows.append([V((-math.sin(a) * r * (1 + .07 * math.sin(3 * a + u * 6 - t * TAU)), y, -math.cos(a) * r * (1 + .07 * math.sin(3 * a + u * 6 - t * TAU)))) for a in (k / 14 * TAU + u * 1.4 + t * TAU / 14 for k in range(14))])
    m.skin('v', rows[::-1], '@vortex', back='@vortex', lap=1.05, lap_h=1.04)
    lathe(m, 'c', [(4.4, 46), (2.6, 20), (4.6, 1)], 'worm_dark', 9)
    k = 0
    for i in range(22):
        u = (i * .618) % 1
        r = 6.6 + 15 * abs(u - .28) ** 1.2 * 1.5 + 4 * math.exp(-((u - .75) / .2) ** 2)
        a = i * .381 + t * (.1 if True else 0) * 0 + t / 11 * 1.0 * 0
        pts = [polar(a + s * .05 + .02 * math.sin(t * TAU + i), r + .7 * math.sin(s * 1.6 + t * TAU + i), 2 + 45 * u + s * .9 + .6 * math.sin(t * TAU + s)) for s in range(6)]
        worm(m, f'w{k}', pts, 1.25, segs=4, rings=2, feelers=0)
        k += 1


@forms
@looks('s')
def form_2():
    """Sequence 2, complete: a vortex of thousands of worms, three blocks tall, gray and see-through, with a dark core and one enormous eye that opens in it. In true size, drawn in place of the body. Frames turn."""
    def build(m, f):
        t = f / 8
        _vortex(m, t)
        eye(m, 'e', (0, 35, -15.5), 15, 1 - .75 * max(0, math.cos(t * TAU)) ** 10, (.4 * math.sin(t * TAU), 0), iris='@iris_gray')
    return frames('a vortex of worms', 8, build)


@forms
@looks('s')
def form_2_arms():
    """Its tentacles, that nobody sees: six of them, dark and wet, reaching 4 blocks out. Over form_2, only for whoever may see them. Frames feel about."""
    def build(m, f):
        t = f / 8
        for i in range(6):
            a = i / 6 + .03
            d, s = polar(a, 1), polar(a + .25, 1)
            pts = [d * 7 + V((0, 9 + 5 * (i % 3), 0))]
            for q in range(1, 6):
                u = q / 5
                pts.append(d * (7 + 52 * u) + s * 8 * math.sin(u * 4 + t * TAU + i) * u + V((0, 9 + 5 * (i % 3) + 13 * math.sin(math.pi * u) * (1 if i % 2 else .5) - 8 * u + 5 * math.sin(u * 3 - t * TAU + i) * u, 0)))
            tentacle(m, f't{i}', pts, 3.6, .4, 12)
    return frames('tentacles nobody sees', 8, build)


@forms
@looks('s')
def form_1():
    """Sequence 1: the same vortex behind a curtain of black velvet that swallows the light; it is open a hand's breadth, something gray turns behind it. 4 blocks tall. In true size. Frames breathe."""
    def build(m, f):
        t = f / 8
        velvet(m, 'v', 23, 62, 26, wave=.08, phase=t, folds=8, open_=.10 + .025 * math.sin(t * TAU), rows=5, wide=1.12)
        rows = [[V((-math.sin(a) * r, y + .8 * math.cos(a * 8), -math.cos(a) * r)) for a in (i / 26 * TAU for i in range(26))] for r, y in ((23.4, 62), (15, 67), (6, 70))]
        m.skin('t', rows[::-1], '@curtain', back='@curtain', lap=1.03, lap_h=1.03)
        lid(m, 'tl', (0, 70, 0), 6, 'velvet', segs=12)
        m.ring_of('g', (0, 62, 0), 23.6, 1.2, .8, 'gold_dark', 26)
        lathe(m, 'c', [(12, 56), (8, 30), (12, 2)], '@vortex', 12)
        eye(m, 'e', (0, 37, -13.5), 11, 1, (.5 * math.sin(t * TAU), 0), iris='@iris_gray')
    return frames('behind black velvet', 8, build)


# ------------------------------------------------------------------ Sequence 0: the cloak with nobody in it

def _cloak(m, t, walk=0.0, k=1.0, arms=True):
    s = math.sin(t * TAU)
    n = 22
    rows = []
    for q, (y, r, z) in enumerate(((52, 6.6, 1.0), (45, 11.0, .6), (36, 11.4, .4), (24, 12.4, .4), (12, 14.4, .8), (4, 17.0, 1.6))):
        row = []
        for i in range(n + 1):
            a = lerp(.045, .955, i / n) * TAU if q > 1 else lerp(.02, .98, i / n) * TAU
            w = 1 + (.03 + .05 * q / 5) * math.sin(a * 7 + t * TAU + q * .6)
            row.append(V((-math.sin(a) * r * w, y, -math.cos(a) * r * .8 * w + z + walk * q * .8)))
        rows.append(row)
    m.skin('c', rows, 'cloak', closed=False, back='cloak_dark', lap=1.04, lap_h=1.04)
    # the hood
    hood = []
    for y, r, z, op in ((48, 9.6, 1, .30), (54, 9.4, .4, .33), (60, 8.8, .6, .32), (65.4, 6.4, 1.6, .25), (68.4, 2.8, 3.4, .1)):
        hood.append([V((-math.sin(a) * r, y + .3 * s, -math.cos(a) * r * 1.02 + z)) for a in (lerp(op / 2, 1 - op / 2, i / 14) * TAU for i in range(15))])
    m.skin('h', hood[::-1], 'cloak', closed=False, back='cloak_dark', lap=1.05, lap_h=1.05)
    m.ray('ht', (0, 67.6, 3), (0, 65, 11), 4, 'cloak', 2.4, (1, 0, 0), parts=3)
    m.disc('hv', (0, 56, .6), 7.6, 'void', segs=14)
    m.disc('cv', (0, 30, 1.0), 10, 'void', segs=10)
    m.slab('cw', (0, 46, 0), (0, 6, 1.4), 13, .4, (0, 0, -1), 'void')
    smooth_face(m, 'f', (0, 56.4 + .3 * s, -4.4), 9.6, 12.4, 'mask', 'mask_shade', deep=.4)


def _hems(m, t, n=11, long=15, seed=0, up=0.0):
    for i in range(n):
        a = i / n + .02
        d, s = polar(a, 1), polar(a + .25, 1)
        l = long * (1 + .35 * math.sin(i * 2.3))
        pts = [d * (15 if i % 2 else 13.4) * V((1, 1, .82)) + V((0, 7, 1.4))]
        for q in range(1, 5):
            u = q / 4
            y = max(.8, 7 * (1 - u) ** 1.5 + 2.2 * up * math.sin(math.pi * u) + (3.0 * math.sin(u * 5 + t * TAU + i) * u if i % 3 == 0 else 0) + (.8 if q > 2 else 0))
            pts.append(d * (14 + l * u) + s * 4.4 * math.sin(u * 4.4 - t * TAU + i * 1.3) * u + V((0, y, 1.4)))
        tentacle(m, f't{i}', pts, 2.5, .35, 8)


@forms
@looks('ds')
def form_0():
    """Sequence 0: a hooded cloak of gray fog with nobody in it, only a cold smooth mask without eyes, and hems that are dark, wet tentacles. 4 blocks tall, in true size, drawn in place of the body. Frames breathe."""
    def build(m, f):
        t = f / 8
        _cloak(m, t)
        _hems(m, t)
        for i in range(8):
            q = (t + i / 8) % 1
            ball(m, f'f{i}', tuple(polar(i * .381, 15 + 5 * q, 3 + 9 * q)), 4.6 * math.sin(math.pi * q) + .15, 'fog_veil', 7, 4, .1, i, tall=.7)
    return frames('nobody in a cloak of fog', 8, build)


@forms
@looks('ds')
def form_0_goes():
    """The same, gliding ahead: the cloak streams back, the hems pull it over the ground. Frames glide."""
    def build(m, f):
        t = f / 8
        _cloak(m, t, walk=1.5)
        for i in range(11):
            a = i / 11 + .02
            d, s = polar(a, 1), polar(a + .25, 1)
            pts = [d * 14 * V((1, 1, .82)) + V((0, 7, 8))]
            reach = math.sin((t + i / 11 * 3) * TAU)
            for q in range(1, 5):
                u = q / 4
                pts.append(d * (14 + 10 * u) * V((1, 1, .8)) + V((0, max(.9, 7 * (1 - u) ** 1.5 + 4 * max(0, reach) * u), 9 + u * (-9 * reach + 7))) + s * 2 * math.sin(u * 4 + i) * u)
            tentacle(m, f't{i}', pts, 2.5, .35, 8)
    return frames('it glides', 8, build)


@forms
@looks('ds')
def hem_strikes():
    """Every 3 seconds one of the hems does a trick by itself: a wet tentacle whips up out of the ground and points, 3 blocks to the front. Frames 0 to 8, the trick at frame 4. At the foot of the cloak."""
    def build(m, f):
        t = f / 8
        q = math.sin(math.pi * min(1, .04 + t * .92)) ** .7
        pts = [V((0, 3, -6))]
        for i in range(1, 7):
            u = i / 6
            low = V((5 * math.sin(u * 5), 1.4, -6 - 16 * u))
            high = V((1.6 * math.sin(u * 7 + t * 5) * (1 - u), 3 + 34 * math.sin(math.pi * .5 * u) * (1 - .25 * u), -6 - 40 * u ** 1.4))
            pts.append(lerp(low, high, q))
        line = tentacle(m, 't', pts, 3.4, .4, 14)
        w = math.exp(-((f - 4.2) / 1.1) ** 2) + .02
        m.star('s', tuple(line[-1] + V((0, 0, -1.4))), 6 * w, 'yellow_light', 4, w=1.2 * w, thick=.8 * w + .02)
    return frames('a hem does a trick', 9, build)


@forms
@looks('ds')
def form_0_comes():
    """The change at Sequence 0: gray fog gathers from all sides, a cloak falls out of it onto nobody, the mask closes the hood. Worn. Frames 0 to 12, it stands at frame 9; then form_0."""
    def build(m, f):
        t = f / 12
        q = ease(.15, .75, t)
        n = 20
        rows = []
        for i, (y, r) in enumerate(((66, 5), (56, 9.4), (45, 11), (24, 12.4), (4, 17))):
            yy = lerp(70 - (i * 1.0), y, ease(.15 + i * .02, .55 + i * .05, t))
            rows.append([V((-math.sin(a) * r * (1 + .1 * (1 - q) * math.sin(a * 5 + t * 9)), yy, -math.cos(a) * r * .85)) for a in (k / n * TAU for k in range(n))])
        m.skin('c', rows, 'cloak', back='cloak_dark', lap=1.04, lap_h=1.04)
        for i in range(24):
            u = ease(0, .7, max(0, min(1, t * 1.15 - (i % 5) * .03)))
            p = lerp(polar(i * .381, 54, 4 + (i * 11) % 60), polar(i * .381 + .4, 13, 6 + (i * 9) % 54), u)
            ball(m, f'f{i}', tuple(p), (2.4 + 5.6 * math.sin(math.pi * min(1, .1 + u * .82))) * (1.05 - .6 * ease(.8, 1, t)), 'fog_veil' if i % 3 else 'fog_thin', 7, 4, .1, i)
        k = ease(.6, .8, t)
        smooth_face(m, 'm', (0, 56.4, lerp(-26, -9.6, k)), .6 + 9 * k, .8 + 11.6 * k, 'mask', 'mask_shade', deep=.4)
    return frames('fog, a cloak, a mask', 13, build)


@forms
@looks('ds')
def mask_smooth():
    """The mask alone, cold and smooth, without eyes: for the moment one looks into the hood, for the last ritual, or for a wall. 1 block. Frames: light goes over it once."""
    def build(m, f):
        t = f / 8
        smooth_face(m, 'm', (0, 0, 0), 11, 14, 'mask', 'mask_shade', deep=.4)
        y = 7 - 14 * t
        k = math.sin(math.pi * min(1, .05 + t * .9))
        half = 5.4 * math.sqrt(max(.05, 1 - (y / 7.4) ** 2))
        for i in range(6):
            u0, u1 = i / 3 - 1, (i + 1) / 3 - 1
            z = lambda u: -4.9 + 3.6 * u * u + .05 * y * y * .8
            m.slab(f'l{i}', (-u0 * half, y, z(u0)), (-u1 * half, y - .6, z(u1)), .7 * k, .3, (0, 0, -1), 'white_thin')
    return frames('a mask without eyes', 8, build)


# ------------------------------------------------------------------ dying, coming back, and the last step

@forms
@looks('s')
def returns():
    """Getting up from the dead: out of fog, worms run together from all sides, pile up into the shape of a person and are one. In true size, where you stand up. Frames 0 to 14, you are there at frame 11."""
    def build(m, f):
        t = f / 14
        k = 0
        for b, (a, e, rad, n) in enumerate(BONES):
            a, e = V(a, float), V(e, float)
            for i in range(max(3, n - 1)):
                q = (i + .5) / n
                home = lerp(a, e, q)
                u = ease(0, 1, max(0, min(1, t * 1.5 - home[1] / 32 * .42)))
                far = polar(k * .381, 34 + 9 * math.sin(k), 1.2)
                c = lerp(far, home, u)
                c[1] = lerp(1.2, home[1], ease(.55, 1, u))
                an = k * 2.4
                pts = []
                for s in range(5):
                    w = V((math.cos(an + s * .6), .16 * (s - 2), math.sin(an + s * .6))) * rad
                    d = unit(far * V((-1, 0, -1)) + V((.01, 0, 0)))
                    line = d * (2 - s) * 1.7 + V((d[2], 0, -d[0])) * .9 * math.sin(s * 1.6 + t * 20 + k)
                    pts.append(c + lerp(line, w, ease(.6, 1, u)))
                worm(m, f'w{k}', pts, 1.05, segs=4, rings=2)
                k += 1
        w = ease(.72, .85, t) * (1.05 - ease(.88, 1, t)) + .01
        for i in range(7):
            m.ring_of(f'r{i}', (0, 2 + 5 * i, 0), 8, .4 * w + .02, 2.6 * w + .02, 'fog_light', 14)
    return frames('worms become somebody', 15, build)


@forms
@looks('gs')
def dies():
    """When you die your body falls apart into worms, and a point of light goes away upward into the fog: that is where they wait. Worn. Frames 0 to 11."""
    def build(m, f):
        t = f / 11
        for i in range(22):
            a = i * .381
            y0 = (i * 7) % 30 + 2
            q = max(0, min(1, t * 1.6 - (30 - y0) * .012))
            r = 3.5 + 9 * q
            y = max(.9, y0 * (1 - q * q))
            z = 1.0 * (1.02 - .25 * ease(.7, 1, t))
            worm(m, f'w{i}', [polar(a + .06 * s * (1 if i % 2 else -1), r + .4 * math.sin(s * 2 + t * 9), y + .3 * s * (1 - q)) for s in range(5)], z, look='worm', segs=4, rings=2)
        y = 20 + 44 * ease(.2, 1, t)
        k = math.sin(math.pi * min(1, .05 + t * .92))
        m.star('s', (0, y, 0), 5 * k, 'white_light', 4, w=1.0 * k + .03, thick=.7 * k + .02)
        m.slab('l', (0, y, 0), (0, y - 14 * k - .2, 0), .6 * k + .02, .6 * k + .02, (.2, 0, -1), 'fog_light')
    return frames('they wait in the fog', 12, build)


@forms
@looks('gs')
def four_lives():
    """How often you can still get up: a ring of small worms that sleep, each round a point of light, over your hand. 1 block wide. Frame n: n of 6 are awake."""
    def build(m, f):
        for i in range(6):
            on = i < f
            c = polar(i / 6, 7, 0)
            pts = [c + V((math.cos(s * 1.1 + i) * (2.0 - .16 * s), .16 * s, math.sin(s * 1.1 + i) * (2.0 - .16 * s))) for s in range(7)]
            worm(m, f'w{i}', pts, .6, look='worm' if on else 'smoke', marks='worm_dark', rings=3)
            m.stud(f'l{i}', tuple(c + V((0, .8, 0))), .8 if on else .15, 'white_light' if on else 'fog_dark')
    return states('how often you can get up', 7, build)


@forms
@looks('gs')
def advance():
    """You take a step up: the emblem of the Fool opens behind you, its nine lines run out from the eye one after the other, and fog falls from it. 5 blocks wide, upright, front to whoever looks. Frames 0 to 14; hold frame 14 a moment."""
    def build(m, f):
        t = f / 14
        emblem(m, 'e', (0, 0, 0), 38 * (.12 + .88 * ease(0, .8, t)), 'lit', t * .5, open_=ease(.1, .7, t))
        for i in range(2):
            m.loop(f'r{i}', (0, 0, 2), 6 + 44 * ease(.1 * i, 1, t), 1.6 * (1.05 - t), 'white_thin' if i else 'yellow_light', deep=.6, segs=30)
        for i in range(10):
            q = (t * 1.5 + i / 10) % 1
            ball(m, f'f{i}', (34 * math.sin(i * 2.1), 10 - 34 * q, 3), 5.5 * math.sin(math.pi * q) + .15, 'fog_veil', 7, 4, .1, i, tall=.7)
    return states('a step up', 15, build)


@forms
@looks('gs')
def world_forgets():
    """When somebody becomes the Fool, the whole world forgets for one second what it was doing: over every creature three small dots that stop, and an empty ring where its thought was. Over a head. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        o = math.sin(math.pi * min(1, .04 + t * .92)) ** .5
        for i in range(3):
            on = t * 9 > i * 1.5
            m.stud(f'd{i}', (2.6 * (1 - i), 3, 0), (.95 if on else .15) * o + .03, 'paper')
        m.loop('r', (0, 3, .4), 6.6 * o + .2, .5 * o + .02, 'fog_light', deep=.4, segs=20)
        m.disc('v', (0, 3, .8), 6.4 * o + .1, 'fog_faint', segs=16)
    return frames('what was I doing', 10, build)


@forms
def telegram():
    """And in the chat stands something nobody wanted to write; in the book it was a love telegram: a strip of paper with a red seal that flutters down. 1 block wide. Frames sway."""
    def build(m, f):
        t = f / 8
        s = math.sin(t * TAU)
        with m.turned(place((1.2 * s, .5 * math.cos(2 * t * TAU), 0), z=9 * s, x=-14)):
            sheet(m, 's', (0, 0, 0), w=15, h=9.4, look='@telegram', back='paper_old', bend=1.4, strips=5)
            m.stud('w', (5.2, -2.8, -1.5), 1.3, 'red')
    return frames('a telegram', 8, build)


@forms
@looks('gs')
def prayer():
    """Somebody prays to you: three lines of an honorific name, as threads of pale light that rise out of folded hands. Worn by whoever prays. Frames rise."""
    def build(m, f):
        t = f / 8
        for i in range(3):
            for k in range(9):
                q = (k + t) / 9
                p = lambda u: V(((i - 1) * 2.4 * (1 + u) + 1.4 * math.sin(u * 7 + i), 19 + 36 * u, -5 + 2 * math.cos(u * 6 + i)))
                w = .75 * math.sin(math.pi * q) ** .6 + .03
                m.slab(f'l{i}{k}', p(q), p(min(1, q + .07)), w, .3, (0, 0, -1), 'history_light' if k % 2 else 'yellow_light', ext=.03)
    return frames('three lines', 8, build)
