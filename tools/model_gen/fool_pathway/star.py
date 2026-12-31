"""Shelf 'star': key 3 at Sequence 0. For three seconds you are a star, because the place around you has fallen for it."""
import math

import numpy as np

import textures  # noqa: F401
from common import outline_of_lie, rays, rising, scatter, seam, shards
from kit import LOOKS, TAU, Thing, V, add, ball, ease, frames, front_to, lathe, lerp, lid, looks, place, polar, pose, shelf, states, through, unit  # noqa: F401

star = shelf('star')


@star
@looks('gs')
def star_idea():
    """You take the idea of a star out of a real one: far above you a point of light, a golden thread runs down from it into your hands, and something bright runs along the thread. 5 blocks high. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        m.star('s', (0, 78, 0), 4.4 * (1.05 - .6 * t), 'white_light', 8, w=1.1, thick=.8, short=.4)
        n = 12
        p = lambda q: V((2.4 * math.sin(q * 7), 78 - 60 * q, 2.4 * math.cos(q * 7) - 4))
        for i in range(n):
            m.slab(f't{i}', p(i / n), p((i + 1) / n), .4, .4, (.3, 0, -1), 'yellow_light', ext=.05)
        for i in range(4):
            q = max(0, min(1, t * 1.25 - i * .07))
            ball(m, f'l{i}', tuple(p(q)), (2.6 - .5 * i) * (.3 + .7 * math.sin(math.pi * min(1, .15 + q * .85))) + .1, 'sun_core' if i == 0 else 'sun', 7, 5)
        ball(m, 'g', tuple(p(1)), .4 + 5 * ease(.7, 1, t), 'sun_thin', 9, 6)
        ball(m, 'c', tuple(p(1)), .3 + 2.6 * ease(.7, 1, t), 'sun_core', 9, 6)
    return frames('the idea of a star', 10, build)


@star
@looks('gu')
def star_():
    """You are a star: a ball of boiling light 3 blocks wide, tongues of fire that rise off it and bend back. In true size, its middle at (0, 24, 0). Frames burn; the surface boils by itself."""
    def build(m, f):
        t = f / 6
        c = V((0, 24, 0))
        ball(m, 'b', tuple(c), 21 + .5 * math.sin(t * TAU), '@star_skin', 16, 10)
        rnd = np.random.RandomState(4)
        for i in range(13):                                            # prominences: arches of fire
            d = unit(rnd.rand(3) * 2 - 1)
            side = unit(np.cross(d, rnd.rand(3) - .5))
            h = (5 + 6 * rnd.rand()) * (1 + .25 * math.sin((t + rnd.rand()) * TAU))
            w = 5 + 4 * rnd.rand()
            pts = [c + unit(d * 20.4 + side * w * math.cos(a)) * (20.2 + h * math.sin(a)) for a in np.linspace(0, math.pi, 7)]
            for q in range(6):
                k = 1.8 - .5 * abs(q - 2.5) * .3
                m.slab(f'p{i}{q}', pts[q], pts[q + 1], k, k * .8, d, 'sun' if q % 2 else 'flame', ext=.3)
        for i in range(26):
            d = unit(rnd.rand(3) * 2 - 1)
            n = unit(np.cross(d, rnd.rand(3) - .5))
            m.ray(f'f{i}', c + d * 20, c + d * (25 + 5 * math.sin((t + i / 26 * 3) * TAU)) + n * 2, 5, 'flame' if i % 3 else 'sun_core', 1.2, np.cross(d, n), parts=2)
    return frames('you are a star', 6, build)


@star
@looks('gus')
def star_corona():
    """The light round it: two skins of it and long rays that turn, 7 blocks wide. Over star, the same middle. Frames glide."""
    def build(m, f):
        t = f / 6
        c = (0, 24, 0)
        ball(m, 'a', c, 26 + .8 * math.sin(t * TAU), 'sun_thin', 14, 8)
        ball(m, 'b', c, 34 - 1.0 * math.sin(t * TAU), 'sun_halo', 14, 8)
        for q, n in enumerate(((0, 0, -1), (1, 0, 0), (0, 1, 0))):
            rays(m, f'r{q}', c, 14, 26, 50 + 5 * math.sin((t + q / 3) * TAU), 5.0, 'sun_halo', n, thick=.4, seed=q + 1, spin=t * TAU / 14)
    return frames('the light of a star', 6, build)


@star
@looks('gs')
def star_pull():
    """Everybody within 32 blocks is drawn to it: threads of light, dust and stones that run inward over the ground, 1 block from the middle to the edge, a pitched ring (scale it). Frames run in."""
    def build(m, f):
        t = f / 6
        for i in range(18):
            q = (t + i * .618) % 1
            r = 16 * (1 - q) + 1.4
            a = i / 18 + q * .16
            k = math.sin(math.pi * q) ** .6 + .04
            m.ray(f'l{i}', polar(a - .03, r + 4.4 * k, .8 + 2 * q), polar(a, r, .8 + 2.4 * q), 1.0 * k, 'sun_thin' if i % 3 == 0 else 'yellow_light', .3 * k, (0, 1, 0), parts=2)
            if i % 2:
                m.stud(f's{i}', tuple(polar(a + .02, r, 1 + 2 * q)), .7 * k, 'stone' if i % 4 == 1 else 'ember')
        for i in range(2):
            q = (t + i / 2) % 1
            m.ring_of(f'r{i}', (0, .5, 0), 16 * (1 - q) + 1, .3, .6 * math.sin(math.pi * q) + .04, 'sun_thin', 28)
    return frames('everything is drawn to it', 6, build)


@star
def star_burns():
    """Somebody who is too near: light eats at the side of them that looks at the star. Worn, front to the star. Frames burn."""
    def build(m, f):
        from common import fire
        t = f / 6
        for i, (x, y) in enumerate(((-4, 4), (4, 7), (-6.4, 14), (0, 13), (6.4, 17), (-3, 21), (3, 25), (0, 30))):
            fire(m, f'f{i}', (x, y, -3.4), 2.2, 7, t + i * .23, 4, i, core=True)
        for i in range(8):
            q = (t + i / 8) % 1
            m.stud(f'e{i}', (6 * math.sin(i * 2.1), 6 + (i * 9) % 26, -4 + 14 * q), .6 * (1 - q) + .04, 'ember')
    return frames('too near a star', 6, build)


@star
@looks('gus')
def star_goes_out():
    """Then it goes out: the star draws itself together to a point, for a moment there is nothing, and all of its light leaves at once. 12 blocks wide (widen it). Frames 0 to 13, the blow at frame 5."""
    def build(m, f):
        t = f / 13
        c = V((0, 24, 0))
        small = 1 - ease(0, .3, t)
        q = ease(.36, 1, t) ** .7
        ball(m, 's', tuple(c), max(.15, 21 * small), '@star_skin', 12, 8)
        w = math.exp(-((f - 5.4) / 1.4) ** 2) + .01
        m.star('x', tuple(c), 60 * w + .2, 'white_light', 8, w=7 * w + .06, thick=3 * w + .05, short=.5)
        ball(m, 'b', tuple(c), .3 + 92 * q, 'sun_halo', 16, 10)
        ball(m, 'd', tuple(c), .2 + 74 * q, 'white_halo', 16, 10)
        z = 1.03 - ease(.6, 1, t)
        for i in range(3):
            m.ring_of(f'r{i}', (0, 2 + i * 14, 0), 2 + (92 - 14 * i) * q, 1.4 * z, (7 - 2 * i) * z, 'sun_core' if i == 0 else 'sun_thin', 36)
        shards(m, 'k', 34, tuple(c), 3, 88, ('sun', 'ember', 'sun_core', 'coal'), max(.0, q), (1.6 * z, 4.6 * z), 6, .5)
    return frames('the star goes out', 14, build)


@star
@looks('gs')
def star_ground():
    """The ground fell for it too and glows for another 10 seconds: cracks full of light, 4 blocks wide (widen it to the reach). It glows by itself."""
    m = Thing('ground that glows')
    m.flat('f', '@star_floor', 64, .14)
    return m


@star
@looks('gs')
def star_ground_burns():
    """Small tongues of light that stand on the glowing ground, 3 blocks wide, for a few places on it. Frames flicker."""
    def build(m, f):
        t = f / 6
        for i in range(15):
            a, r = i * .618, 23 * math.sqrt((i + .5) / 15)
            h = 3 + 4 * abs(math.sin((t + i * .29) * math.pi))
            p = polar(a, r, .2)
            m.ray(f'f{i}', p, p + V((.6 * math.sin(i + t * TAU), h, .5 * math.cos(i * 2))), 2.6, 'sun' if i % 3 else 'flame', .6, polar(i * .37, 1), parts=2)
            q = (t + i / 15) % 1
            m.stud(f's{i}', tuple(p + V((.8 * math.sin(q * 6 + i), 14 * q, 0))), .5 * math.sin(math.pi * q) + .03, 'sun_core')
    return frames('the ground still glows', 6, build)


@star
def star_breaks():
    """A blow puts the star out in your own hands: it cracks like an egg, black lines run over it, pieces fall and go dark, smoke. In true size, middle at (0, 24, 0). Frames 0 to 11."""
    def build(m, f):
        t = f / 11
        c = V((0, 24, 0))
        rnd = np.random.RandomState(8)
        q = ease(.3, 1, t)
        z = 1.05 - ease(.8, 1, t)
        n = 34
        for i in range(n):                                             # its shell: pieces over a ball
            y = 1 - 2 * (i + .5) / n
            a = i * 2.39996
            d = V((math.cos(a) * math.sqrt(1 - y * y), y, math.sin(a) * math.sqrt(1 - y * y)))
            r = lerp(19 - 6 * ease(0, .3, t), 26 + 14 * rnd.rand(), q)
            p = c + d * r - V((0, 32 * q * q * (.6 + .5 * rnd.rand()), 0))
            p[1] = max(1, p[1])
            u = unit(np.cross(d, (.3, 1, .2)))
            u = unit(u * math.cos(q * 1.5) + d * math.sin(q * 1.5))
            nn = unit(d * math.cos(q * 1.5) - unit(np.cross(d, (.3, 1, .2))) * math.sin(q * 1.5))
            s = (4.2 - 1.8 * q) * z
            l = 'sun' if t < .3 + .4 * rnd.rand() else ('ember' if t < .55 + .4 * rnd.rand() else 'coal')
            m.slab(f'p{i}', p + u * s, p - u * s, s * 2, 1.2 * z, nn, l, edge='coal')
        ball(m, 'c', tuple(c), max(.12, 14 * (1 - ease(.1, .55, t))), 'sun_core', 9, 6)
        for i in range(7):
            ball(m, f's{i}', tuple(c + polar(i / 7, 4 + 12 * q, -8 + 26 * q + 3 * (i % 3))), 6 * math.sin(math.pi * min(1, .04 + q * .96)) + .1, 'smoke', 7, 4, .1, i)
    return states('the star breaks in your hands', 12, build)


@star
@looks('gs')
def star_lie():
    """How the place is told that you are one: a yellow line runs round you in the shape of a star with eight points, 5 blocks wide over the ground, and turns red. Frames 0 to 7."""
    def build(m, f):
        t = f / 7
        k = ease(0, .7, t)
        pts = []
        for i in range(16):
            r = (40 if i % 4 == 0 else (30 if i % 2 == 0 else 15)) * k + .5
            pts.append(polar(i / 16, r, .5))
        m.outline('o', pts, .8 * (1.1 - ease(.8, 1, t)), .5, 'lie' if t < .7 else 'believed', closed=True, normal=(0, 1, 0))
        for i in range(8):
            m.ray(f'r{i}', polar(i / 8, 3, .4), polar(i / 8, (34 if i % 2 == 0 else 24) * k + 1, .4), 2.0 * (1.1 - ease(.7, 1, t)), 'yellow_halo', .2, (0, 1, 0), parts=2)
    return states('the place falls for it', 8, build)
