"""Shelf 'faces': key 4, Shapeshifting. Faces that are taken, given, wiped away; wax that runs and sets; the bookmark with an eye on it; body and spirit; and what a whole place can become."""
import math

import numpy as np

import textures  # noqa: F401
from common import _dark, confetti, drape, drops, eye, fire, lamp, outline_of_lie, rays, scatter, shards, small_eye, smooth_face, splash, tentacle
from kit import LOOKS, TAU, Thing, V, add, ball, ease, frames, front_to, lathe, lerp, lid, looks, place, polar, pose, shelf, states, through, unit  # noqa: F401

faces = shelf('faces')


# ------------------------------------------------------------------ Take a Face

@faces
@looks('gs')
def face_learnt():
    """You look at somebody for three seconds and remember them for good: a pale copy of their face lifts off it toward you, and gets clear. Worn over the face of somebody 32 high. Frame n: n of 9."""
    def build(m, f):
        t = f / 9
        z = -4.6 - 6.5 * ease(0, 1, t)
        m.face('f', (0, 28, z), 7.2, 8.6, 'white_thin' if t < .7 else 'fog_light', eyes='closed', mouth='rest')
        for i in range(5):
            q = i / 5
            m.loop(f'r{i}', (0, 28, lerp(-4.4, z, q)), 4.6, .3, 'white_thin', deep=.3, segs=16)
        for i in range(12):
            a = i / 12 * TAU
            on = i < t * 12
            m.stud(f'd{i}', (math.sin(a) * 6, 28 + math.cos(a) * 6.4, z), .55 if on else .2, 'yellow_light' if on else 'fog')
    return states('a face that is remembered', 10, build)


@faces
def wax_runs():
    """A face runs like wax: it melts from the brow down, drops hang from the chin, and nothing is left of who it was. Worn over the head. Frames 0 to 9; then wax_sets."""
    def build(m, f):
        t = f / 9
        smooth_face(m, 'f', (0, 28, -2.4), 8.2, 9.4, 'wax_wet', 'wax', melt=t * 1.1, deep=.42)
        for i in range(9):
            x = (i - 4) * .95
            q = max(0, min(1, t * 1.5 - (i * 5 % 9) / 18))
            y0, y1 = 32.5 - 5 * q, 31 - 14 * q
            zz = -4.7 + .06 * x * x
            m.slab(f'r{i}', (x, y0, zz), (x + .3 * math.sin(i), y1, zz - .3), .9 + .3 * (i % 2), .7, (0, 0, -1), 'wax_wet' if i % 2 else 'wax', ext=.1)
            m.stud(f'd{i}', (x + .3 * math.sin(i), y1 - .3, zz - .3), .7 + .2 * (i % 2), 'wax_wet')
        ball(m, 'h', (0, 28, .2), 4.4, 'wax', 9, 6)
    return frames('a face runs like wax', 10, build)


@faces
def wax_sets():
    """And sets again into another one: brow, nose and mouth come out of the smooth wax, light runs over it once. Worn over the head. Frames 0 to 9; the new face is there at frame 6."""
    def build(m, f):
        t = f / 9
        k = ease(.1, .75, t)
        z = 1.04 - ease(.85, 1, t) * .3
        ball(m, 'h', (0, 28, .2), 4.4 * z, 'wax', 9, 6)
        smooth_face(m, 'f', (0, 28, -2.4 + 1.2 * k), 8.2 * z, 9.4 * z, 'wax_wet' if t < .5 else 'wax', 'wax', deep=.42, melt=.25 * (1 - k))
        m.ray('n', (0, 29.4, -5.2), (0, 26.6, -5.2 - 1.5 * k), 1.7 * k + .1, 'wax', 1.2 * k + .1, parts=2)
        for s in (-1, 1):
            m.arch(f'b{s}', [V((s * (1 + 2.4 * u), 30 + .5 * math.sin(math.pi * u), -5.4 + .8 * u)) for u in np.linspace(0, 1, 5)], .8 * k + .06, .7 * k + .06, 'wax')
            m.stud(f'e{s}', (s * 2.0, 28.9, -5.2), .75 * k + .05, 'smooth_shade')
        m.arch('m', [V((u * 1.8, 25.2 + .3 * u * u, -5.3)) for u in np.linspace(-1, 1, 5)], .5 * k + .05, .4, 'lips')
        y = 34 - 13 * t
        m.ring_of('l', (0, y, -.6), 5.8, .5, .5, 'white_light', 14)
    return frames('and sets into another one', 10, build)


@faces
def wax_body():
    """The whole body goes along: a ring of wax runs down it from the shoulders to the ground and leaves another person behind. Worn. Frames 0 to 8."""
    def build(m, f):
        t = f / 8
        y = lerp(25, 1.5, t)
        r = 7.5 + 1.8 * math.sin(math.pi * t)
        m.ring_of('a', (0, y, 0), r, 2.0, 1.8, 'wax_wet', 16)
        m.ring_of('b', (0, y + 2.4, 0), r - .9, 2.4, 1.1, 'wax', 16)
        for i in range(13):
            a = i / 13
            h = 2.5 + 3 * abs(math.sin(i * 2.3)) * (1 + .3 * math.sin(t * 9 + i))
            low = max(.4, y - h)
            m.slab(f'd{i}', polar(a, r, y), polar(a, r + .3, low), 1.4, 1.1, polar(a, 1), 'wax_wet', ext=.1)
            m.stud(f'e{i}', tuple(polar(a, r + .3, low)), 1.0, 'wax_wet')
        for i in range(9):
            m.disc(f'p{i}', tuple(polar(i / 9, 4 + 5 * ease(.6, 1, t), .12 + .02 * i)), .1 + 3 * ease(.65, 1, t), 'wax', (0, 1, 0), 8)
    return frames('a body like wax', 9, build)


@faces
def mask_falls():
    """The Permission of Shapeshifting, or an Eye that saw through it: a disguise falls off, a face of wax breaks and drops from the real one. Worn over the head. Frames 0 to 8."""
    def build(m, f):
        t = f / 8
        q = ease(.15, 1, t)
        rnd = np.random.RandomState(4)
        for i in range(5):
            for c in range(4):
                u, v = (c - 1.5) / 2, (i - 2) / 2.4
                p = V((-u * 5 * (1 - .22 * abs(v)), 28 - v * 5.2, -4.8 + 1.6 * u * u))
                d = V((-u * 3 + (rnd.rand() - .5) * 2, 0, -2 - 2 * rnd.rand()))
                p = p + d * q * 1.6 - V((0, 26 * q * q * (.8 + .3 * rnd.rand()), 0))
                p[1] = max(.4, p[1])
                a = q * 1.6 * (1 if (i + c) % 2 else -1)
                s = 1.05 - ease(.85, 1, t) * .5
                m.slab(f'p{i}{c}', p + V((0, math.cos(a), math.sin(a))) * 1.25 * s, p - V((0, math.cos(a), math.sin(a))) * 1.25 * s, 2.5 * s, .6 * s, V((-u * .5, math.sin(a), -math.cos(a))), ('wax', 'smooth', 'wax')[c % 3], edge='smooth_shade')
        w = math.exp(-(t / .25) ** 2)
        rays(m, 'r', (0, 28, -5), 10, 5, 5 + 8 * t + 2, 1.0 * w + .03, 'white_light', seed=2)
    return frames('a disguise falls off', 9, build)


# ------------------------------------------------------------------ No Face

@faces
@looks('d')
def no_face():
    """No Face: smooth skin where a face was, no eyes, no nose, no mouth. Worn over the head, a little wider than it. Frames breathe."""
    def build(m, f):
        k = 1 + .012 * math.sin(f / 6 * TAU)
        smooth_face(m, 'f', (0, 28, -1.4), 9.0 * k, 9.6 * k, 'smooth', 'smooth_shade', deep=.42)
        rows = []
        for y, r in ((33, 1.6), (32.4, 3.8), (30, 4.9), (27, 4.8), (24.2, 3.4)):
            rows.append([V((math.sin(a) * r, y, math.cos(a) * r * .9 + .2)) for a in np.linspace(-1.75, 1.75, 9)])
        m.skin('b', rows, 'smooth', closed=False, back='smooth_shade', lap=1.05, lap_h=1.05)
    return frames('a face with nothing on it', 6, build)


@faces
def no_face_comes():
    """Eyes, nose and mouth slide together and are gone under the skin, like buttons in wax. In front of the face. Frames 0 to 8; then no_face."""
    def build(m, f):
        t = f / 8
        q = ease(0, .85, t)
        k = max(.04, 1.04 - q)
        for s in (-1, 1):
            small_eye(m, f'e{s}', (s * 2.1 * (1 - .8 * q), 29 - 1.6 * q, -5.0), 2.6 * k, 1 - q)
        m.ray('n', (0, 29, -4.8), (0, 26.6, -6.2), 1.6 * k, 'smooth', 1.2 * k, parts=2)
        m.slab('m', (-1.7 * k, 25.2 + 2 * q, -5), (1.7 * k, 25.2 + 2 * q, -5), .7 * k, .5 * k, (0, 0, -1), 'lips')
        for i in range(3):
            m.loop(f'r{i}', (0, 27.6, -5.2), .4 + (2 + 1.6 * i) * ease(.35, 1, t), .4 * math.sin(math.pi * ease(.3, 1, t)) + .03, 'smooth_shade', deep=.3, segs=14)
    return frames('a face goes under', 9, build)


@faces
def false_eyes():
    """From Sequence 5 on you grow false eyes where there were none: at the back of the head, on both shoulders, in the palm. They look about, each on its own. Worn. Frames look."""
    def build(m, f):
        t = f / 6
        for i, (c, n, w) in enumerate((((0, 29, 4.7), (0, .1, 1), 4.4), ((2.8, 26.4, 4.2), (.4, -.1, 1), 2.4), ((-2.6, 25.8, 4.2), (-.4, -.1, 1), 2.8), ((7.4, 23.6, .6), (.9, .5, .2), 3.0), ((-7.4, 23.6, .4), (-.9, .5, .2), 3.4), ((1.0, 19, 3.2), (0, 0, 1), 3.2), ((-2, 15, 3.1), (0, 0, 1), 2.2))):
            small_eye(m, f'e{i}', c, w, 1 - .95 * max(0, math.cos((t + i * .29) * TAU)) ** 10, .8 * math.sin((t + i * .37) * TAU), n)
    return frames('eyes where there were none', 6, build)


@faces
def new_limb():
    """From Sequence 2 on you give yourself new limbs: an arm grows out of the shoulder, first a bud of wax, then a hand that opens. At the right shoulder of somebody 32 high. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        q = ease(.05, .85, t)
        sh = V((-5.4, 22.6, 0))
        el = sh + V((-1.4, -5.4, .6)) * q
        ha = sh + V((-1.2, -10.4, -1.6)) * q
        m.limb('u', [sh, el + V((-.01, -.6, 0))], 2.0 * (.6 + .4 * q), 1.6 * (.6 + .4 * q), 'wax' if t < .7 else 'smooth', 8, n=2)
        m.limb('a', [el, ha + V((0, -.6, -.1))], 1.6 * (.6 + .4 * q), 1.1 * (.6 + .4 * q), 'wax_wet' if t < .5 else 'smooth', 8, n=2)
        m.fist('h', ha + V((0, -.2, 0)), (0, -1, -.25), (1, 0, 0), 4.6 * (.25 + .75 * ease(.4, 1, t)), 'wax_wet' if t < .7 else 'smooth', .7 * (1 - ease(.6, 1, t)), 1, 1, 'nail')
        for i in range(4):
            y = (t * 2 + i / 4) % 1
            m.stud(f'd{i}', tuple(lerp(sh, ha, .3 + i * .2) + V((-1, -6 * y, 0))), .55 * (1 - y) * (1.05 - t) + .04, 'wax_wet')
        m.ring_of('r', tuple(sh), 2.4 + 1.5 * t, .6, .8 * (1.05 - t), 'wax_wet', 10, (1, .4, 0))
    return frames('an arm grows', 10, build)


# ------------------------------------------------------------------ Wipe the Face

@faces
def wipe_hand():
    """Wipe the Face: a flat hand passes before somebody's face as over a blackboard, from their left to their right, chalk dust behind it. Worn, front to you. Frames 0 to 7, the face is gone at frame 4."""
    def build(m, f):
        t = f / 7
        x = lerp(12, -13, ease(.02, .85, t))
        z = 1.06 - ease(.85, 1, t)
        m.fist('h', (x - 2, 22.5, -8.6), (-.16, 1, 0), (0, 0, 1), 11.5 * z, 'white_thin' if False else 'shirt', .03, .5, 1, None)
        m.ring_of('c', (x - 1.6, 21, -8.6), 3.2 * z, 2.4 * z, .9 * z, 'suit', 10, (-.16, 1, 0))
        for i in range(13):
            q = max(0, min(1, (12 - i * 2 - x) / 12))
            k = math.sin(math.pi * min(1, .02 + q * .98))
            ball(m, f'd{i}', (12 - i * 2 + 1.5 * q, 28 + 5 * math.sin(i * 2.2) - 5 * q, -6.6 - 3 * q), 1.9 * k + .08, 'smoke_pale' if i % 3 else 'paper_thin', 6, 4)
    return frames('a flat hand wipes a face away', 8, build)


@faces
def wiped():
    """What is gone. Worn over the face for as long as it lasts. Frame 0 its eyes, 1 its mouth as well, 2 its name (an empty plate over the head), 3 its shape (an outline that has run), 4 its hands, 5 what sets it apart (a second blank face beside it), 6 itself."""
    def build(m, f):
        w = 8.8
        if f == 0:                                                     # skin has grown over the eyes, the rest of the face is left bare
            for s in (-1, 1):
                ball(m, f'e{s}', (s * 2.1, 28.8, -3.4), 2.0, 'smooth', 8, 5)
                m.arch(f'l{s}', [V((s * 2.1 + math.cos(a) * 1.5, 28.6 - math.sin(a) * .7, -5.35)) for a in np.linspace(.2, math.pi - .2, 5)], .25, .2, 'smooth_shade')
            m.slab('b', (-3.6, 28.8, -4.4), (3.6, 28.8, -4.4), 3.0, .8, (0, 0, -1), 'smooth')
        else:
            smooth_face(m, 'f', (0, 28, -1.6), w, 9.4, 'smooth' if f < 6 else 'fog', 'smooth_shade', deep=.42)
        if f >= 2:
            m.brick('n', (-7, 38, -.5), (7, 41, .5), 'fog_dark')
            m.slab('ns', (-6, 39.5, -.7), (6, 39.5, -.7), 1.9, .3, (0, 0, -1), 'smooth' if f < 6 else 'fog')
            for i in range(4):
                m.slab(f'nw{i}', (-5 + i * 2.6, 38.8 + .4 * (i % 2), -1.0), (-3 + i * 2.6, 40.2 - .3 * (i % 2), -1.0), .8, .2, (0, 0, -1), 'smooth_shade')
        if f >= 3:
            for i in range(10):
                a = i / 10
                y = 4 + (i * 7) % 20
                m.slab(f'o{i}', polar(a, 7.4, y + 3), polar(a + .02, 7.8, y - 3.4), 1.2, .5, polar(a, 1), 'smooth' if f < 6 else 'fog_thin')
                m.stud(f'od{i}', tuple(polar(a + .02, 7.8, y - 3.6)), .8, 'smooth' if f < 6 else 'fog_thin')
        if f >= 4:
            for s in (-1, 1):
                ball(m, f'h{s}', (s * 6, 12.4, -.6), 2.3, 'smooth' if f < 6 else 'fog', 8, 5, tall=1.2)
        if f == 5:
            with m.turned(place((-15, 0, 0))):
                smooth_face(m, 'g', (0, 28, -1.6), w, 9.4, 'smooth', 'smooth_shade', deep=.42)
            m.arch('a', [V((-5 - i * 1.0, 34 + 2.4 * math.sin(math.pi * i / 5), -3)) for i in range(6)], .5, .4, 'smooth')
        if f == 6:
            for i in range(3):
                m.ring_of(f'z{i}', (0, 6 + 9 * i, 0), 8.4 - i * .3, 1.4, .5, 'fog_thin', 16)
    return states('what is gone', 7, build)


@faces
def wipe_dust():
    """What is left on the ground and in the air afterwards: a stroke of white dust in the form of an arc, 1 block wide, thinning out. Upright. Frames 0 to 6."""
    def build(m, f):
        t = f / 6
        z = 1.05 - t
        for i in range(12):
            a = lerp(-1.15, 1.15, i / 11)
            p = V((math.sin(a) * 9, math.cos(a) * 7 - 3 - 3 * t * (i % 3), -.4 * (i % 2)))
            d = V((math.cos(a), -math.sin(a) * .8, 0))
            for q in range(2):
                m.slab(f's{i}{q}', p + d * 1.6 + V((0, q * 1.7, 0)), p - d * 1.6 + V((0, q * 1.7, 0)), 1.5 * z, .2 * z + .02, (0, 0, -1), 'paper_thin' if (i + q) % 2 else 'white_thin')
    return frames('a stroke of white dust', 7, build)


# ------------------------------------------------------------------ Give a Face

@faces
def give_face():
    """Give a Face: a mask with somebody's features comes toward a friend's face and sinks into it. Worn over the head, it comes from the front. Frames 0 to 8, it is on at frame 6."""
    def build(m, f):
        t = f / 8
        z = lerp(-24, -3.6, ease(0, .75, t))
        k = 1.0 + .04 * math.sin(t * 9)
        with m.turned(place((0, 0, 0), y=180 * 0)):
            m.face('f', (0, 28, z), 8.2 * k, 9.6 * k, 'wax' if t < .8 else 'smooth', eyes='hollow', mouth='smile')
        for i in range(8):
            a = i / 8 * TAU
            q = (t * 1.5 + i / 8) % 1
            m.slab(f't{i}', (math.sin(a) * 4.4, 28 + math.cos(a) * 5, z + .6), (math.sin(a) * 4.6, 28 + math.cos(a) * 5.2, z - 3 - 7 * q * (1 - t)), .4 * (1.1 - t), .3, (math.sin(a), math.cos(a), 0), 'yellow_light')
        m.loop('r', (0, 28, -4.6), 3 + 7 * ease(.65, 1, t), 1.0 * math.sin(math.pi * ease(.6, 1, t)) + .03, 'yellow_light', deep=.4, segs=18)
    return frames('a face is given', 9, build)


@faces
def mask():
    """A mask from your list, for a hand, a table, or in the air over somebody whose face it was: closed eyes, a small smile, a thread at its side. 1 block high. Frames glide."""
    def build(m, f):
        s = math.sin(f / 6 * TAU)
        with m.turned(place((0, .3 * s, 0), y=6 * s)):
            m.face('f', (0, 0, 0), 11, 13.5, 'smooth', eyes='closed', mouth='smile', lips='lips')
            for q in (-1, 1):
                m.limb(f't{q}', [(q * 5.2, 1, 1.6), (q * 7.4, -1.5, 2.2), (q * 7 + .4 * s, -8, 2)], .35, .2, 'red', 5, n=4)
    return frames('a face from the list', 6, build)


# ------------------------------------------------------------------ Small as a Bookmark

@faces
def bookmark():
    """Small as a Bookmark: a flat piece of flesh, as long as half a block, with an eye on it that blinks. Upright. Frames blink."""
    def build(m, f):
        t = f / 8
        for i in range(5):
            y = 7 - i * 2.8
            z = .35 * math.sin((t + i * .2) * TAU)
            z1 = .35 * math.sin((t + (i + 1) * .2) * TAU)
            m.panel(f's{i}', (0, y, (z + z1) / 2), unit(V((0, 2.8, z - z1))), (0, 0, -1), 5.2, 2.86, ('@bookmark_eye', 0, i / 5, 1, (i + 1) / 5), 'wax', .5, 'flesh')
        o = 1 - .95 * max(0, math.cos(t * TAU)) ** 12
        small_eye(m, 'e', (0, 3.6, -.9 + .2 * math.sin(t * TAU)), 4.0, o, .7 * math.sin(t * TAU))
        for q in (-1, 1):
            m.ray(f't{q}', (q * 1.5, -6.6, 0), (q * 2.0, -9.4, .4 * math.sin(t * TAU + q)), 1.6, 'flesh', .4, parts=2)
    return frames('a piece of flesh with an eye on it', 8, build)


@faces
def bookmark_shrinks():
    """A body folds together: shoulders to knees, arms round it, flat as a page, small as a bookmark, and drops. Worn by whoever does it. Frames 0 to 9; backwards they stand there again."""
    def build(m, f):
        t = f / 9
        q = ease(0, 1, t)
        n = 9
        rows = []
        for i in range(n):
            v = i / (n - 1)
            r = (3.0, 4.6, 4.2, 7.6, 7.8, 6.6, 5.4, 5.0, 5.2)[i]
            y = lerp(33 * (1 - v), 9 * (1 - v) + .2, q)
            rx, rz = lerp(r, 2.6, q), lerp(r * .6, .3, q)
            tw = q * 2.2 * (v - .5) * math.sin(math.pi * min(1, q * 1.0)) * 1.4
            rows.append([V((-math.sin(a + tw) * rx * (1 + .14 * math.sin(4 * a + q * 7 + i) * math.sin(math.pi * q)), y, -math.cos(a + tw) * rz * (1 + .14 * math.sin(3 * a + q * 5) * math.sin(math.pi * q)))) for a in (k / 12 * TAU for k in range(12))])
        m.skin('b', rows, 'wax', lap=1.05, lap_h=1.05)
        lid(m, 'l', (0, lerp(33, 9.2, q), 0), lerp(3.0, 2.4, q) * .8 * (1 - .8 * q) + .15, 'wax', segs=10)
        small_eye(m, 'e', (0, lerp(28, 6.2, q), lerp(-5.4, -.9, q)), 3.6, ease(.4, 1, t))
        for i in range(6):
            a = i / 6
            m.slab(f'f{i}', polar(a, lerp(7, 1.6, q), lerp(24, 4, q)), polar(a + .12, lerp(5, 1.2, q), lerp(10, 1, q)), .7 * (1.05 - q), .4, polar(a, 1), 'flesh')
    return frames('a body folds together', 10, build)


@faces
@looks('ds')
def bookmark_shadow():
    """From Sequence 1 on: as flat as a shadow on the wall, an eye in it that is open. The front looks away from the wall, 1 block. Frames creep."""
    def build(m, f):
        t = f / 6
        pts = []
        for i in range(16):
            a = i / 16 * TAU
            r = 1 + .13 * math.sin(3 * a + t * TAU) + .08 * math.sin(5 * a - t * TAU)
            pts.append(V((math.sin(a) * 4.6 * r, math.cos(a) * 7.6 * r, 0)))
        for i in range(8):
            y0, y1 = 7.4 - i * 1.9, 7.4 - (i + 1) * 1.9
            half = 4.7 * math.sqrt(max(.02, 1 - ((y0 + y1) / 2 / 8) ** 2)) * (1 + .1 * math.sin(i * 1.3 + t * TAU))
            m.panel(f's{i}', (.3 * math.sin(i + t * TAU), (y0 + y1) / 2, -.1 - .01 * i), (0, 1, 0), (0, 0, -1), half * 2, 1.98, 'black_thin')
        small_eye(m, 'e', (0, 1.6, -.4), 3.8, 1, math.sin(t * TAU) * .8)
    return frames('a shadow with an eye', 6, build)


@faces
def book_shuts():
    """From Sequence 0 on you can do it to an enemy: a book as high as they are opens round them, its pages turn, and it shuts. In true size, 2 blocks. Frames 0 to 9, shut at frame 7; hold frame 9 while they are between the pages."""
    def build(m, f):
        t = f / 9
        o = math.radians(lerp(84, 3, ease(.25, .8, t))) * min(1, .2 + t * 5)
        for s in (-1, 1):
            d = V((s * math.sin(o), 0, -math.cos(o)))
            nn = unit(np.cross((0, 1, 0), d)) * s * -1
            m.panel(f'c{s}', V((0, 17, 6)) + d * 13.6 + nn * -.9, (0, 1, 0), nn, 27, 35, 'paper_old', 'leather', 1.6, 'leather')
            for i in range(3):
                k = o * (1 - .22 * (i + 1) * ease(.1, .5, t)) if s > 0 else o * (1 - .1 * i)
                e = V((s * math.sin(k), 0, -math.cos(k)))
                n2 = unit(np.cross((0, 1, 0), e)) * s * -1
                m.panel(f'p{s}{i}', V((0, 17, 6)) + e * 12.6 + n2 * .3 * i, (0, 1, 0), n2, 25, 32.5, '@paper_written', '@paper_written')
            for y in (3, 31):
                m.slab(f'b{s}{y}', V((0, y, 6)) + d * 21 - nn * 1.0, V((0, y, 6)) + d * 27.4 - nn * 1.0, 4, 2.2, nn, 'gold_dark')
        m.limb('s', [(0, .5, 7), (0, 33.5, 7)], 2.0, 2.0, 'leather', 8, n=2)
        for i in range(4):
            m.ring_of(f'r{i}', (0, 5 + i * 8, 7), 2.3, 1.2, .5, 'gold_dark', 10)
        k = ease(.75, 1, t)
        m.slab('m', (1.4, 34, 4), (1.4, 34 + 5 * k, 4), 2.4 * k + .05, .4 * k + .05, (0, 0, -1), 'red')
        for i in range(8):
            m.stud(f'd{i}', tuple(V((0, 0, -8)) + polar(i / 8, 6 + 12 * k, 1 + 4 * k)), 1.6 * math.sin(math.pi * min(1, k + .02)) + .04, 'smoke_pale')
    return frames('a book shuts over somebody', 10, build)


# ------------------------------------------------------------------ Body and Spirit

@faces
@looks('gs')
def body_to_spirit():
    """There is no border any more: the body becomes glass from its feet upward, its colours rise off it as light. Worn. Frames 0 to 8; backwards the body is there again."""
    def build(m, f):
        t = f / 8
        y = 34 * t
        for i in range(3):
            m.ring_of(f'r{i}', (0, max(.4, y - i * 2.6), 0), 7.6 + .8 * i, .5, 1.0 - .28 * i, 'white_light' if i == 0 else 'shapeshifting_thin', 18)
        for i in range(16):
            q = (t * 1.6 + i / 16) % 1
            k = math.sin(math.pi * q) * (1 if q * 34 < y + 8 else .3) + .04
            p = polar(i * .381, 7 + 2 * q, y * .6 + 16 * q)
            m.slab(f's{i}', p + V((0, 2.6 * k, 0)), p, .8 * k, .5 * k, polar(i * .381, 1), 'shapeshifting_light' if i % 3 else 'white_light')
        lathe(m, 'v', [(7.0, max(.6, y)), (6.4, max(.4, y * .5)), (7.2, .1)], 'white_halo', 14)
    return frames('body and spirit', 9, build)


@faces
@looks('gs')
def spirit_walks():
    """All spirit: a clear body that walks, thin lines of light where its bones were. Drawn in place of the body. Frames walk."""
    def build(m, f):
        t = f / 8
        s = math.sin(t * TAU)
        j = pose('stands', knee_l=(2, 6.6, -2.6 * s), foot_l=(2, 1.2, -3.6 * s), knee_r=(-2, 6.6, 2.6 * s), foot_r=(-2, 1.2, 3.6 * s), hand_l=(5.7, 13, 2.6 * s), hand_r=(-5.7, 13, -2.6 * s))
        m.doll('d', j, 'white_thin', 'white_halo', 'white_thin')
        for a, b in (('hip', 'chest'), ('chest', 'head'), ('leg_l', 'knee_l'), ('knee_l', 'foot_l'), ('leg_r', 'knee_r'), ('knee_r', 'foot_r'), ('shoulder_l', 'elbow_l'), ('elbow_l', 'hand_l'), ('shoulder_r', 'elbow_r'), ('elbow_r', 'hand_r'), ('shoulder_l', 'shoulder_r')):
            m.slab(f'b_{a}_{b}', j[a], j[b], .4, .4, (.2, 0, -1), 'white_light')
        m.stud('h', tuple(lerp(j['chest'], j['neck'], .3)), 1.0, 'shapeshifting_light')
    return frames('all spirit', 8, build)


@faces
def spirit_hand():
    """From Sequence 0 on: your hand is a body while the rest of you is a spirit. A solid fist with light running back into the arm, at the hand, front to where it strikes. Frames glide."""
    def build(m, f):
        t = f / 4
        m.fist('f', (0, 0, 0), (0, 0, -1), (0, -1, 0), 6.0, 'skin', .95, .7, 1, 'nail')
        for i in range(3):
            q = (t + i / 3) % 1
            m.ring_of(f'r{i}', (0, 0, 1 + 8 * q), 2.2 - .4 * q, .5, .7 * (1 - q) + .05, 'white_light', 12, (0, 0, 1))
        m.limb('a', [(0, 0, .4), (0, 0, 9)], 1.6, 1.8, 'white_thin', 8, n=2)
    return frames('a hand that is a body', 4, build)


# ------------------------------------------------------------------ Change the Place

@faces
def place_changes():
    """Change the Place: the land takes another shape. A wave of stones runs outward over the ground, wax-pale light under them, 1 block from the middle to its crest at frame 9 (widen it). Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        r = 1.5 + 14.5 * t
        z = 1.05 - ease(.85, 1, t) * .6
        n = 30
        for i in range(n):
            a = i / n
            h = (2.6 + 1.2 * math.sin(i * 2.6)) * z
            tip = .5 + .2 * math.sin(i * 1.7)
            d = polar(a, 1)
            u = V((d[0] * math.cos(tip), math.sin(tip), d[2] * math.cos(tip)))
            p = polar(a, r, .5)
            m.slab(f's{i}', p - u * 1.2, p + u * h * .7, TAU * r / n * 1.05 + .1, 1.0 * z, np.cross(u, (d[2], 0, -d[0])), ('stone', 'earth', 'grass', 'stone_dark')[i % 4])
        m.ring_of('l', (0, .3, 0), max(.6, r - 1.6), .5, 1.6 * z, 'shapeshifting_light', 30)
    return frames('the land takes another shape', 10, build)


@faces
def place_sea():
    """The sea: a piece of its surface 3 blocks wide, waves with foam on them. Put it down side by side, the land under it is deep water. Frames roll."""
    def build(m, f):
        t = f / 8
        n = 8
        h = lambda x, z: 1.6 * math.sin((x / 48 + t) * TAU) + 1.0 * math.sin((z / 48 * 2 - t) * TAU + 1) + .6 * math.sin(((x + z) / 48 + t) * TAU)
        for i in range(n):
            for q in range(n):
                x0, z0 = -24 + 6 * i, -24 + 6 * q
                c = V((x0 + 3, h(x0 + 3, z0 + 3), z0 + 3))
                dx = (h(x0 + 6, z0 + 3) - h(x0, z0 + 3)) / 6
                dz = (h(x0 + 3, z0 + 6) - h(x0 + 3, z0)) / 6
                m.panel(f'w{i}{q}', c, unit(V((0, -dz, -1))), unit(V((-dx, 1, -dz))), 6.2, 6.2, ('@sea_top', i / n, q / n, (i + 1) / n, (q + 1) / n))
        for i in range(9):
            x, z = (i * 17) % 44 - 22, (i * 29) % 44 - 22
            k = max(.05, math.sin((t + i / 9) * TAU))
            m.slab(f'f{i}', (x - 3 * k, h(x - 3, z) + .5, z), (x + 3 * k, h(x + 3, z) + .5, z + .8), 1.0 * k, .4 * k, (0, 1, 0), 'foam')
    return frames('the ground is deep water', 8, build)


@faces
@looks('s')
def place_sky():
    """The sky: there is no ground any more. A field of clouds 3 blocks wide far below, the last clods of earth fall into it. Lay it 2 blocks under the feet. Frames fall."""
    def build(m, f):
        t = f / 8
        for i in range(17):
            a, r = i * .618, 22 * math.sqrt((i + .5) / 17)
            p = polar(a, r)
            ball(m, f'c{i}', (p[0] + 1.0 * math.sin((t + i / 17) * TAU), 1.2 * math.sin(i * 1.9), p[2]), 6 + 2 * math.sin(i * 2.7), 'fog_pale' if i % 3 else 'smoke_pale', 7, 4, .1, i, tall=.5)
        for i in range(9):
            q = (t + i / 9) % 1
            p = polar(i * .381, 6 + 13 * ((i * .37) % 1), 40 * (1 - q) + 3)
            ball(m, f'e{i}', tuple(p), 1.8 * (1 - .7 * q) * min(1, q * 9 + .1), 'earth' if i % 2 else 'grass', 6, 3, .2, i)
    return frames('there is no ground', 8, build)


@faces
@looks('gu')
def place_sun():
    """A desert at noon: the sun that hangs too near, 5 blocks wide, short rays that turn. High over the place, facing down along its front. Frames burn."""
    def build(m, f):
        t = f / 6
        ball(m, 'b', (0, 0, 0), 24, '@star_skin', 14, 8, tall=.5) if False else m.disc('b', (0, 0, 0), 26, 'sun_core', segs=22)
        m.disc('c', (0, 0, .8), 32 + .8 * math.sin(t * TAU), 'sun_thin', segs=22)
        m.disc('d', (0, 0, 1.6), 42 - .8 * math.sin(t * TAU), 'sun_halo', segs=22)
        for i in range(20):
            a = (i / 20 + t / 20) * TAU
            d = V((math.sin(a), math.cos(a), 0))
            m.ray(f'r{i}', d * 27, d * (46 if i % 2 else 38), 5, 'sun', 1.2, parts=3)
    return frames('a sun that is too near', 6, build)


@faces
@looks('gs')
def place_heat():
    """The air over the sand: thin lines that rise and waver, a dune under them, 3 blocks wide. Frames waver."""
    def build(m, f):
        t = f / 6
        for i in range(6):
            x = (i - 2.5) * 8.2
            ball(m, f'd{i}', (x, -1.6, 6 * math.sin(i * 2)), 7 + 2 * (i % 2), 'sand', 9, 4, .05, i, tall=.45)
        for i in range(12):
            q = (t + i * .29) % 1
            p = polar(i * .381, 20 * math.sqrt((i + .5) / 12), 3 + 15 * q)
            k = math.sin(math.pi * q) + .04
            for s in range(3):
                a, b = p + V((1.4 * math.sin(s * 1.9 + t * TAU), s * 2.4, 0)), p + V((1.4 * math.sin((s + 1) * 1.9 + t * TAU), (s + 1) * 2.4, 0))
                m.slab(f'h{i}{s}', a, b, .7 * k, .2 * k, (.2, 0, -1), 'sun_thin', ext=.05)
    return frames('no shade and no water', 6, build)


@faces
def stage_curtain():
    """A stage: two wings of a red curtain with a golden hem and a valance, 6 blocks wide and 5 high, that are drawn apart. Frame 0 shut .. 9 open; hold frame 9. The front looks at the audience."""
    def build(m, f):
        t = ease(0, 1, f / 9)
        for s in (-1, 1):
            inner = lerp(.6, 33, t)
            drape(m, f'w{s}', s * 47, s * inner, 1, 74, z=1.0, folds=lerp(4, 6, t), deep=lerp(1.6, 3.0, t), look='@curtain_red', cols=16, rows=5, gather=0, phase=.1 * t, hem='gold')
            for i in range(5):
                m.slab(f't{s}{i}', (s * lerp(46, inner + 1, i / 4), .9, 1), (s * lerp(46, inner + 1, i / 4), 3.4, 1), 1.4, 1.2, (0, 0, -1), 'gold_dark')
        m.limb('r', [(-49, 76, 1), (49, 76, 1)], 1.4, 1.4, 'gold', 7, n=2)
        for i in range(9):                                             # the valance
            x0, x1 = -48 + i * 10.7, -48 + (i + 1) * 10.7
            grid = [[V((lerp(x1, x0, u), 78 - v * (6 + 9 * math.sin(math.pi * u)), -2.4 - .8 * math.sin(math.pi * u))) for u in np.linspace(0, 1, 5)] for v in (0, .5, 1)]
            m.skin(f'v{i}', grid, 'velvet_red', closed=False, back='velvet_red', lap=1.04)
            m.stud(f'k{i}', (x0, 76, -3), 1.5, 'gold')
        m.stud('k9', (48.3, 76, -3), 1.5, 'gold')
    return frames('a red curtain goes up', 10, build)


@faces
def stage_boards():
    """The boards of the stage, 3 blocks wide, with a row of footlights along their front edge. Frames: the lights flicker."""
    def build(m, f):
        rnd = np.random.RandomState(3)
        for i in range(8):
            x0 = -24 + 6 * i
            m.brick(f'b{i}', (x0 + .15, 0, -24), (x0 + 5.85, 1.0 + .1 * rnd.rand(), 24), 'wood' if i % 2 else 'wood_dark')
        for i in range(6):
            x = -20 + 8 * i
            k = 1 + .12 * math.sin(f / 4 * TAU + i * 2)
            lathe(m, f's{i}', [(2.4, 4.4), (2.0, 1)], 'brass', 8, cx=x, cz=-22.6, back='lamp')
            ball(m, f'l{i}', (x, 3.8, -22.2), 1.3 * k, 'lamp', 6, 4)
            m.ray(f'r{i}', (x, 5, -22), (x, 16 * k, -17), 7, 'lamp_thin', .3, (0, .3, -1), parts=2)
    return frames('the boards of a stage', 4, build)


def _shelf(m, k=1.0):
    m.panel('f', (0, 32 * k, -4.6), (0, 1, 0), (0, 0, -1), 44 * k, 62 * k, '@books')
    for s in (-1, 1):
        m.brick(f's{s}', (s * 23 * k - 1.2, 0, -5.4), (s * 23 * k + 1.2, 65 * k, 5.4), 'wood_dark')
    m.brick('t', (-25 * k, 63 * k, -6), (25 * k, 67 * k, 6), 'wood_dark')
    m.brick('b', (-24 * k, 0, -5.8), (24 * k, 2.4, 5.8), 'wood_dark')
    m.panel('r', (0, 32 * k, 5), (0, 1, 0), (0, 0, 1), 44 * k, 62 * k, 'wood')
    for i in range(3):
        m.brick(f'h{i}', (-22.4 * k, (14.6 + i * 15.6) * k, -5.6), (22.4 * k, (15.8 + i * 15.6) * k, -4.4), 'wood')


@faces
def place_library():
    """A library: a bookshelf 3 blocks wide and 4 high, full, its back closed. It has to be quiet."""
    m = Thing('a bookshelf')
    _shelf(m)
    return m


@faces
def shelf_falls():
    """Whoever strikes, casts or speaks: a bookshelf tips over to the front and lands on them, books fly. It stands 2.5 blocks behind them, front to them. Frames 0 to 9, it lands at frame 6."""
    def build(m, f):
        t = f / 9
        a = 86 * ease(.04, .68, t) ** 2.2
        with m.turned(place((0, 0, 0), x=-a, about=(0, 0, -5.4))):
            _shelf(m)
        q = ease(.6, 1, t)
        rnd = np.random.RandomState(6)
        for i in range(18):
            p = V(((rnd.rand() - .5) * 46, 2 + 16 * math.sin(math.pi * min(1, .04 + q * .96)) * rnd.rand(), -8 - 60 * rnd.rand())) + V(((rnd.rand() - .5) * 26, 0, -14 * rnd.rand())) * q
            u = unit(rnd.rand(3) - .5)
            u = unit(u * math.cos(q * 1.5) + np.cross(u, (0, 1, .1)) * math.sin(q * 1.5))
            k = max(.04, min(1, q * 6))
            m.slab(f'b{i}', p + u * 2.6 * k, p - u * 2.6 * k, 3.8 * k, 1.3 * k, np.cross(u, (.2, 1, .3)), ('red_dark', 'coat_blue', 'leather', 'yellow_dark')[i % 4], edge='paper')
    return frames('a bookshelf falls', 10, build)


@faces
def place_city():
    """A city: the front of a house, 3 blocks wide and 5 high, and at every window somebody stands and looks at your enemies. Frame n: one of three (another roof, another height)."""
    def build(m, f):
        h = (72, 80, 66)[f]
        m.panel('f', (0, h / 2, -7.6), (0, 1, 0), (0, 0, -1), 48, h, '@house_front')
        for s in (-1, 1):
            m.panel(f's{s}', (s * 24, h / 2, 0), (0, 1, 0), (s, 0, 0), 15.6, h, 'rust' if f == 1 else 'stone_dark')
        m.brick('c', (-26, h, -9.4), (26, h + 2.4, 8), 'stone')
        if f == 0:
            for s in (-1, 1):
                m.slab(f'r{s}', (0, h + 17, s * .4), (0, h + 1.6, s * 9.4), 50, 1.2, (0, .5, s), ('@roof', 0, 0, 1, 1))
            for s in (-1, 1):
                m.ray(f'g{s}', (s * 24, h + 1, 0), (s * 24, h + 16, 0), 17, 'stone_dark', 1.0, (1, 0, 0), parts=4)
        elif f == 1:
            m.brick('p', (-24, h + 2, -7), (24, h + 5, 7), 'stone_dark')
            for i in range(5):
                m.fang(f'z{i}', ((i - 2) * 11, h + 5, -6), (0, 1, 0), 6, 4, 'stone')
        else:
            m.slab('r', (0, h + 10, 6), (0, h + 1.8, -9), 50, 1.4, (0, 1, -.5), ('@roof', 0, 0, 1, 1))
        for i in range(2):
            m.brick(f'k{i}', (-17 + i * 27, h + 2, 1), (-11 + i * 27, h + (22, 12, 16)[f], 6), 'rust')
        m.brick('d', (-5, 0, -9), (5, 15, -7.4), 'wood_dark')
        m.brick('st', (-7, 0, -11), (7, 1.6, -7.4), 'stone')
    return states('people at every window', 3, build)


@faces
@looks('g')
def city_looks():
    """All of them look at you: pairs of small pale eyes in the dark round somebody, a hundred of them, all turned to the middle. 3 blocks wide, 4 high. Frames blink."""
    def build(m, f):
        for i in range(44):
            a = i * .618
            y = 5 + (i * 13) % 58
            shut = (i * 7 + f * 5) % 23 == 0
            c = polar(a, 24 + 3 * (i % 3), y)
            n = polar(a, 1)
            s = np.cross((0, 1, 0), n)
            for q in (-1, 1):
                p = c + s * q * .9
                m.slab(f'e{i}{q}', p + s * .5, p - s * .5, .16 if shut else .6, .3, n, 'white_light' if i % 5 else 'yellow_light')
    return frames('five thousand people look', 6, build)
