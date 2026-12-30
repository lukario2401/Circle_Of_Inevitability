"""Shelf 'horror': key 7. What is seen of Horror itself: the aura, the look, the thing that is only noticed by what it touches, the heart that stops, the eye in the sky."""
import math

import numpy as np

import textures  # noqa: F401  (first: the pictures need it)
from common import crescent, dark_cloth, eye, rays, scatter, shards
from kit import TAU, Thing, V, add, ball, ease, frames, front_to, lathe, lerp, lid, looks, place, polar, pose, shelf, states, through, unit  # noqa: F401

horror = shelf('horror')


# ------------------------------------------------------------------ the aura

@horror
@looks('gs')
def aura():
    """Horror Aura: long shadows that lie on the ground round you and point away from you although no light throws them, eyes that open in them now and then. 6 blocks wide, frames waver."""
    def build(m, f):
        t = f / 6 * TAU
        for i in range(16):
            a = i / 16 + .008 * math.sin(t + i * 2)
            long = 34 + 10 * math.sin(i * 2.6) + 3 * math.sin(t + i * 1.7)
            p = polar(a, 8, .15 + .01 * (i % 3))
            m.ray(f's{i}', p, polar(a, long, .15 + .01 * (i % 3)), 8 + 3 * math.sin(i * 1.9), 'shadow_thin' if i % 2 else 'shadow_veil', .1, (0, 1, 0), parts=4)
            m.fang(f'f{i}', tuple(polar(a, long * .92, .3)), polar(a + .02 * math.sin(i), 1), 7, 1.2, 'horror_dark', parts=1)
        for i in range(5):
            a = i / 5 + .07
            o = max(0.0, math.sin(t + i * TAU / 5))
            eye(m, f'e{i}', tuple(polar(a, 24 + 5 * math.sin(i * 2), .5)), 7, o, (0, 0), h=3.4, iris='@iris_slit', cols=6, lashes=0, brow=.7, normal=(0, 1, 0), rim='horror')
    return frames('Horror is there', 6, build)


@horror
@looks('g')
def aura_opens():
    """The aura is switched on, or somebody begins a fight before you: a wave of dark fingers over the ground. Frames 0 to 6, 4 blocks at the end; the game plays it larger."""
    def build(m, f):
        t = f / 6
        k = math.sin(math.pi * min(1, .1 + .9 * t))
        r = 6 + 58 * t
        for i in range(22):
            a = i / 22
            for q in range(3):
                b = a + (q - 1) * .009
                m.ray(f'f{i}{q}', polar(b, max(2, r - 20 * k), .4), polar(b + (q - 1) * .01, r + 4 * math.sin(i * 2 + q), .3 + 2.4 * k), 2.6 * k + .05, 'shadow' if i % 2 else 'horror_dark', .5 * k + .03, (0, 1, 0), parts=3)
    return frames('dark fingers run out', 7, build)


@horror
def trembling():
    """Somebody trembles with Horror: a second outline of them that shakes, cold drops. Worn. States: 4 that jump."""
    def build(m, f):
        dx, dz = ((.9, .3), (-.8, -.5), (.5, -.7), (-.6, .8))[f]
        for i in range(3):
            j = pose('hangs')
            for s in (-1, 1):
                x = s * (8.6 + i * .9) + dx
                pts = [(x, 4 + i, dz), (x + .7 * s * math.sin(i + f), 13, dz), (x, 22, dz), (x * .62, 31, dz), (x * .3, 34.4 + i * .6, dz)]
                m.outline(f'l{i}{s}', pts, .55 - .1 * i, .4, ('horror', 'horror_dark', 'shadow_edge')[i])
        for i in range(6):
            y = 30 - ((i * 7 + f * 3) % 12)
            m.stud(f'd{i}', ((-1 if i % 2 else 1) * (4.7 + .3 * i), y, -4.4), .5, 'letter')
    return states('trembling', 4, build)


# ------------------------------------------------------------------ The Look

@horror
@looks('gs')
def look_eyes():
    """The Look: your eyes, larger than your face, that open in the dark before it: calm as a lake and terrible. Worn in front of your head: frames 0 to 6; at 3 they are wide open."""
    def build(m, f):
        o = (0, .3, .85, 1, 1, .9, .3)[f]
        for s in (-1, 1):
            with m.turned(place((s * 7.2, 0, 0), y=-s * 12, z=-s * 6)):
                eye(m, f'e{s}', (0, 0, 0), 12, o, (0, 0), h=6.6, iris='@iris_red', white='void', lid_look='shadow', cols=10, lashes=7, brow=1.2, rim='crimson_light')
        m.panel('g', (0, 0, 2.4), (0, 1, 0), (0, 0, -1), 46, 30, '@dark_glow', '@dark_glow')
    return frames('the look', 7, build)


@horror
@looks('gs')
def look_line():
    """From your eyes into theirs: a dark gaze with a red thread in it, 1 block long to the front. Frames glide."""
    def build(m, f):
        t = f / 4
        m.tube('g', [(0, 0, 0), (0, 0, -8), (0, 0, -16)], 1.5, 'shadow_veil', 6, ends=False)
        m.slab('l', (0, 0, 0), (0, 0, -16), .3, .3, (0, 1, 0), 'crimson_light')
        for i in range(4):
            q = (i + t) / 4
            m.loop(f'r{i}', (0, 0, -16 * q), 1.5 + .7 * math.sin(math.pi * q), .4 * math.sin(math.pi * q) + .03, 'horror', (0, 0, 1), .25, 12)
    return frames('a gaze', 4, build)


@horror
@looks('g')
def looked_at():
    """Whoever is looked at: iris upon iris closes round them, slit pupils toward them. Worn, frames 0 to 6."""
    def build(m, f):
        t = f / 6
        k = math.sin(math.pi * min(1, .15 + .8 * t))
        for i in range(6):
            a = i / 6 + .06 * t
            p = polar(a, 30 - 13 * ease(0, .5, t), 18 + 8 * math.sin(i * 2.4))
            eye(m, f'e{i}', tuple(p), 11, k, (0, 0), h=6.4, iris='@iris_slit', white='void', cols=8, lashes=0, brow=1.0, normal=-polar(a, 1), rim='horror_light')
        m.ring_of('r', (0, 18, 0), 30 - 13 * ease(0, .5, t), .4 * k + .03, .4 * k + .03, 'horror', 28)
    return frames('looked at', 7, build)


# ------------------------------------------------------------------ Something in the Dark

@horror
def unseen_step():
    """Something in the Dark: all that is ever seen of it: a print on the ground that nobody made, too long, with claws. Flat, 1 block long to the front. Frames 0 to 3 it presses itself in, then it stays."""
    def build(m, f):
        k = ease(0, 1, f / 3)
        m.panel('p', (0, .12, 0), (0, 0, -1), (0, 1, 0), 11 * k + .1, 18 * k + .1, '@paw_print', None)
        for i in range(6):
            p = polar(i / 6 + .1, 6 + 2 * k, .5)
            m.stud(f'd{i}', tuple(p + V((0, 1.6 * math.sin(math.pi * k), 0))), .5, 'earth_dark')
    return frames('a print that nobody made', 4, build)


@horror
def unseen_touch():
    """It touches somebody: a hand print of cold black on their back or shoulder, five fingers that are too long, and breath. Frames 0 to 6 at the breast, from behind."""
    def build(m, f):
        t = f / 6
        k = math.sin(math.pi * min(1, .25 + .75 * t))
        m.panel('h', (0, 0, 3.2), (0, 1, 0), (0, 0, 1), 15 * (.8 + .2 * k), 17 * (.8 + .2 * k), '@hand_print', '@hand_print')
        for i in range(5):
            x = (i - 2) * 3.0
            pts = through([(x * .5, -7, 7), (x, 1, 5.5 - k), (x * 1.3, 8, 3.6 - 1.2 * k), (x * 1.2, 10.5, .4 - 2 * k)], 5)
            m.tube(f'f{i}', pts, lambda q: (.95 * (1 - .75 * q)) * k + .04, 'shadow_edge', 5, ends=False)
        for i in range(5):
            q = max(0.0, min(1.0, 1.4 * t - .12 * i))
            g = math.sin(math.pi * q)
            m.loop(f'b{i}', (0, 8 + 3 * q, 6 + 9 * q), 1 + 5 * q, .8 * g + .03, 'mist_pale', (0, .2, 1), .3 * g + .02, 12)
    return frames('something touches them', 7, build)


@horror
def unseen_carries():
    """Sequence 1: it carries somebody off: long black arms out of nothing close round them and pull them back into a slit of dark. Worn, frames 0 to 7; at 6 they are gone."""
    def build(m, f):
        t = f / 7
        c = ease(0, .45, t)
        back = 13 * ease(.55, 1, t)
        n = 8
        for i in range(n):
            v = (i + .5) / n * 2 - 1
            w = 12 * ease(0, .35, t) * (1 - ease(.8, 1, t) * .96) * math.sqrt(1 - v * v) + .1
            m.slab(f'v{i}', (-w, 18 + v * 22, 15), (w, 18 + v * 22, 15), 5.7, .4, (0, 0, -1), 'void')
        for i in range(6):
            s = -1 if i % 2 else 1
            y = (29, 27, 20, 18, 11, 9)[i]
            a = V((s * 5, y + 2, 14))
            b = V((s * (15 - 4 * c), y + 3, 5 + back * .5))
            e = V((s * (9 - 14 * c), y - 1, lerp(3, -5.4, c) + back))
            m.limb(f'a{i}', through([a, b, e], 5), 1.5, .8, 'shadow', 6, n=5)
            for q in range(4):
                m.fang(f'n{i}{q}', tuple(e), (-s * .8, (q - 1.5) * .4, -.3 + .8 * c), 5.6, .9, 'shadow_edge', curl=(0, 0, 1.6 * c))
    return frames('it carries them off', 8, build)


@horror
@looks('g')
def unseen_eyes():
    """Two eyes that open somewhere in the dark, look, and shut again: for the edge of a lit place. Frames 0 to 7."""
    def build(m, f):
        o = (0, .5, 1, 1, .1, 1, .5, 0)[f]
        for s in (-1, 1):
            eye(m, f'e{s}', (s * 3.6, 0, 0), 4.6, o, (.5 * math.sin(f), 0), h=2.8, iris='@iris_slit', white='void', cols=6, lashes=0, brow=.6, rim='horror')
    return frames('something looks', 8, build)


# ------------------------------------------------------------------ Dead of Fright

@horror
@looks('g')
def heart():
    """Dead of Fright: the heart of whoever is afraid, seen through their breast: it beats, faster, and stops, cracked and grey. Frames 0 to 9; at 6 it stops."""
    def build(m, f):
        k = (1, 1.18, 1, 1.24, .98, 1.32, .9, .88, .86, .84)[f]
        dead = f >= 6
        with m.turned(place((0, 0, 0), size=k, z=14)):
            look = 'crimson_glow'
            ball(m, 'a', (1.9, 1.6, 0), 2.9, look, 9, 5)
            ball(m, 'b', (-1.9, 1.4, 0), 2.7, look, 9, 5)
            m.fang('c', (0, 1.0, 0), (.04, -1, 0), 7.2, 7.4, look, parts=3)
            m.limb('v', through([(.9, 3.6, 0), (1.2, 6.4, .2), (-1.4, 7.6, .4), (-3.0, 5.8, .6)], 5), 1.1, .8, 'crimson_deep', 7, n=5)
            m.limb('w', [(-1.6, 3.8, .3), (-2.0, 6.8, .6)], .8, .7, 'horror_dark', 6, n=1)
            q = 1.0 if dead else .04
            m.crack('x', [(.8, 4.2, -2.9), (-.7, 2.0, -3.1), (.9, -.4, -3.0), (-.3, -3.2, -2.0), (.2, -5.2, -1.0)], 1.0 * q, 'void', .8)
            for i in range(3):
                m.crack(f'y{i}', [(.2 * i, 1.6 - 2 * i, -3.2), (2.2 - i, 1.0 - 1.6 * i, -2.8), (3.6 - i, 1.8 - 1.8 * i, -1.8)], .7 * q, 'void', .8)
        g = 0 if dead else 1
        for i in range(2):
            m.loop(f'r{i}', (0, 0, 1), 6 + 4 * k + 3 * i, .5 * g + .03, 'horror', deep=.3, segs=18)
    return frames('a heart stops', 10, build)


@horror
def dies_of_fright():
    """Somebody dies of fright: what they were falls out of them as a grey shade with its mouth open. As big as a person, frames 0 to 7."""
    def build(m, f):
        t = f / 7
        k = 1 - .9 * ease(.6, 1, t)
        with m.turned(place((0, 3 * t, 5 * t), x=20 * t)):
            m.doll('d', pose('both_up', hand_l=(7, 30 + 3 * t, -3), hand_r=(-7, 30 + 3 * t, -3)), 'mist_pale', 'mist', None, 1.0, segs=6)
            m.panel('f', (0, 28, -4.6), (0, 1, 0), (0, 0, -1), 6.4 * k, 8 * k, '@mask_hollow')
        for i in range(10):
            p = polar(i / 10, 5, 6 + 2.6 * i)
            m.ray(f'r{i}', p, p + polar(i / 10, 5 * t + .5, 8 * t + .5), 2.6 * k, 'mist_thick', .4, polar(i / 10, 1), parts=2)
    return frames('dead of fright', 8, build)


# ------------------------------------------------------------------ The Night Looks Back

@horror
@looks('gs')
def sky_eye():
    """The Night Looks Back: the sky opens one eye. 12 blocks wide, it looks straight down: hang it high and larger. Frames 0 to 6 it opens, 7 to 10 it looks about, 11 to 14 it closes."""
    def build(m, f):
        o = (0, .03, .1, .28, .6, .9, 1, 1, .95, 1, .97, .75, .4, .12, 0)[f]
        x, y = ((0, 0),) * 7 and (0, 0) if f < 7 else ((.45, .1), (-.4, .25), (.1, -.3), (.35, -.1), (.15, 0), (0, 0), (0, 0), (0, 0))[f - 7]
        eye(m, 'e', (0, 0, 0), 190, o, (x, y), h=92, iris='@iris_sky', size=.8, white='water_face', lid_look='shadow', rim='crimson_light', lashes=17, deep=.12, cols=22, normal=(0, -1, 0), brow=1.2)
        for i in range(24):                                            # the sky tears open round it
            a = i / 24
            d = polar(a, 1)
            k = .35 + .65 * o
            m.ray(f'r{i}', d * V((98, 0, 52)) + V((0, 5, 0)), d * V((98, 0, 52)) * (1 + .5 * k + .12 * math.sin(i * 2.7)) + V((0, 7, 0)), 13, 'shadow_thin' if i % 2 else 'crimson_smoke', 1.5, (0, -1, 0), parts=3)
        m.panel('g', (0, 9, 0), (0, 0, -1), (0, -1, 0), 330 * (.2 + .8 * o), 230 * (.2 + .8 * o), '@moon_glow', '@moon_glow')
    return frames('the sky opens an eye', 15, build)


@horror
@looks('gs')
def sky_gaze():
    """The gaze of the eye in the sky that strikes whoever does anything: a shaft of red dark straight down, 16 blocks high, a slit pupil on the ground. Frames 0 to 5; at 1 it strikes."""
    def build(m, f):
        t = f / 5
        k = (.4, 1, .8, .55, .3, .08)[f]
        m.tube('a', [(0, 256, 0), (0, 128, 0), (0, 0, 0)], 9 * k + .05, 'crimson_thin', 10, ends=False)
        m.tube('b', [(0, 256, 0), (0, 128, 0), (0, 0, 0)], 4 * k + .05, 'horror', 8, ends=False)
        m.tube('c', [(0, 256, 0), (0, 128, 0), (0, 0, 0)], 1.6 * k + .03, 'void', 6, ends=False)
        m.flat('i', '@iris_slit', 20 + 24 * t * k + 4, .2)
        for i in range(12):
            d = polar(i / 12, 1)
            m.ray(f'r{i}', d * 6 + V((0, .5, 0)), d * (10 + 26 * t) + V((0, 1 + 6 * math.sin(math.pi * t), 0)), 3.2 * k + .05, 'horror_light' if i % 2 else 'shadow', .6, (0, 1, 0), parts=2)
    return frames('the night has seen it', 6, build)


@horror
def keep_still():
    """Whoever keeps still under the eye: black water runs up them from the ground, a closed eye over their head. Worn, frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        eye(m, 'e', (0, 42, 0), 9, 0, h=5, cols=8, lashes=7, brow=.9, rim='silver')
        for i in range(10):
            a = i / 10
            h = 12 + 9 * abs(math.sin(i * 1.8)) + 1.5 * math.sin(t + i)
            m.ray(f'w{i}', polar(a, 8.4, 0), polar(a, 6.4, h), 2.6, 'water_wet', .7, polar(a, 1), parts=3)
        m.flat('p', '@puddle', 30, .1)
    return frames('do not move', 4, build)


@horror
def edge_figure():
    """At the edge of what can be seen a tall thin figure stands and is gone when one looks: no face, arms to its knees. 3 blocks high. One still; turn it to whoever sees it."""
    m = Thing('somebody at the edge')
    j = pose('stands', elbow_l=(5.4, 13, .4), hand_l=(5.0, 3.6, -.6), elbow_r=(-5.4, 13, .4), hand_r=(-5.0, 3.6, -.6), head=(.8, 28.2, -.6))
    j = {q: V(p) * V((1, 1.5, 1)) for q, p in j.items()}                  # the joints are stretched, not the finished doll: stretching that tears its rings apart
    m.doll('d', j, 'shadow', 'shadow', None, 1.0, segs=6, thin=.72)
    ball(m, 'h', tuple(j['head'] - V((0, .6, 0))), 3.4, 'shadow', 8, 6, tall=1.6)
    for i in range(8):
        a = i / 8
        m.ray(f'r{i}', polar(a, 3, 4), polar(a, 7, 0), 3, 'shadow_thin', .4, polar(a, 1), parts=2)
    return m
