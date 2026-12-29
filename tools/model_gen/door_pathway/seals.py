"""Shelf 'seals': key 7. The spatial cage, starlight that becomes small doors on a body, the labyrinth, the starry sky, what is sealed away, the dark sphere.
What can be sealed away is one line in AWAY, with a function that draws its sign."""
import math

import numpy as np

from common import chain_ring, door, ground, keyhole, sign
from doors import _padlock
from kit import NAMES, TAU, V, Thing, add, ball, frames, lathe, lerp, lid, place, polar, shelf, through, together, unit

seals = shelf('seals')


# ------------------------------------------------------------------ the Spatial Cage

@seals
def cage_wall():
    """The Spatial Cage: one wall of it, three blocks wide and four high, of shadow in a frame of silver bars, front to -Z (inside).
    Put them on every side but one. Frames 0 to 3 it rises out of the ground."""
    def build(m, f):
        k = (.04, .45, .85, 1)[f]
        w, h = 48.0, 64.0
        m.panel('v', (0, h * k / 2, .6), (0, 1, 0), (0, 0, -1), w, h * k, 'shadow_thin', 'shadow_thin')
        for i in range(7):
            x = -w / 2 + w * i / 6
            m.brick(f'b{i}', (x - .9, 0, -.9), (x + .9, max(.2, h * k), .9), 'silver_dark' if i % 2 else 'silver')
            m.fang(f't{i}', (x, h * k, 0), (0, 1, 0), 5, 2.6, 'silver')
        for i, y in enumerate((.06, .5, .94)):
            m.brick(f'c{i}', (-w / 2, h * k * y - .8, -1.3), (w / 2, h * k * y + .8, 1.3), 'silver_dark')
            for j in range(6):
                m.stud(f's{i}{j}', (-w / 2 + w * (j + .5) / 6, h * k * y, -1.5), .7, 'starlight')
        for i in range(6):
            m.ray(f'r{i}', (-w / 2 + w * (i + .5) / 6, h * k * .1, .2), (-w / 2 + w * (i + .5) / 6 + 2 * math.sin(i), h * k * .82, .2), 3.4, 'shadow', .3, parts=2)
        sign(m, 'z', 'seals', (0, h * k * .72, -1.6), 5, 'on', .8)
    return frames('a wall of shadow and bars', 4, build)


@seals
def cage_open():
    """Its open side, which turns with you: only a threshold of light on the ground and two posts, three blocks wide. Frames 0 1 breathe."""
    def build(m, f):
        w = 48.0
        m.slab('a', (w / 2, .5, 0), (-w / 2, .5, 0), 1.4 + f * .5, .5, (0, 1, 0), 'seals_light')
        for s in (-1, 1):
            m.post(f'p{s}', (s * w / 2, 0, 0), 1.4, 64, 'silver', trim='silver_dark')
            m.star(f's{s}', (s * w / 2, 67, 0), 4.4, 'starlight', core='white_light')
        for i in range(9):
            m.ray(f'r{i}', (-w / 2 + w * (i + .5) / 9, .4, 0), (-w / 2 + w * (i + .5) / 9, 9 + 4 * ((i + f) % 2), 0), 4, 'seals_thin', .3, parts=2)
    return frames('the open side of the cage', 2, build)


@seals
def cage_exit():
    """At Sequence 0 the way out jumps from wall to wall: a narrow bright gap in a wall, three blocks high. Frames 0 opens, 1 2 open, 3 shuts."""
    def build(m, f):
        k = (.15, 1, 1, .1)[f]
        m.panel('v', (0, 24, 0), (0, 1, 0), (0, 0, -1), 14 * k, 46, '@way_light', '@way_light')
        for s in (-1, 1):
            m.slab(f'a{s}', (s * 7.4 * k, 48, 0), (s * 7.4 * k, 0, 0), 1.3, 1.6, (0, 0, -1), 'white_light')
        for i in range(7):
            m.ray(f'r{i}', ((i - 3) * 2 * k, .4, -1), ((i - 3) * 4.6 * k, .4, -14 - i % 3 * 4), 3 * k, 'light_thin', .3, (0, 1, 0), parts=2)
        m.star('s', (0, 52, 0), 4 * k + .6, 'seals_light')
    return frames('the way out of the cage', 4, build)


# ------------------------------------------------------------------ Starlight Seal

PARTS = ('sight', 'hearing', 'voice', 'hands', 'feet', 'wounds', 'soul')


@seals
def drop():
    """The Starlight Seal in flight: a drop of starlight with a tail, its front to -Z. Frames 0 1 2 flicker."""
    def build(m, f):
        for q in range(3):
            m.star(f's{q}', (0, 0, 0), 4.4 - q * .4, 'white_light', normal=((0, 0, -1), (0, 1, 0), (1, 0, 0))[q], spin=f * .3, core='seals_light')
        for i in range(6):
            a = i / 6 * TAU + f * .5
            d = V((math.sin(a), math.cos(a), 0))
            m.ray(f't{i}', d * 1.6 + (0, 0, 1), d * .4 + (0, 0, 12 + 4 * ((i + f) % 3)), 1.8, ('starlight', 'seals_light')[i % 2], .4, d, parts=3)
        m.loop('r', (0, 0, 5), 2.4, .5, 'silver', segs=10)
        m.loop('p', (0, 0, 9), 1.7, .4, 'silver', segs=10)
    return frames('a drop of starlight', 3, build)


@seals
def small_door():
    """What the starlight becomes: a small door of silver, five sixteenths wide, that sinks into the body and shuts. Frames 0 open before it, 1 2 it sinks, 3 shut and dark."""
    def build(m, f):
        z = (-5, -2.4, -.8, 0)[f]
        a = (90, 50, 14, 0)[f]
        with m.turned(place((0, 0, z))):
            m.outline('o', V([(2.6, -3.6, 0), (2.6, 1.6, 0), (0, 4.4, 0), (-2.6, 1.6, 0), (-2.6, -3.6, 0)]), .9, 1.0, 'silver' if f < 3 else 'silver_dark', closed=True)
            m.panel('v', (0, -.6, .3), (0, 1, 0), (0, 0, -1), 4.8, 6.6, 'white_light' if f < 3 else 'night_deep', 'night_deep')
            with m.hung((2.4, -3.2, -.5), -a):
                m.brick('l', (-4.8, 0, -.35), (0, 5.6, .35), 'night_edge')
                m.stud('k', (-3.9, 2.8, -.6), .45, 'brass_bright')
                m.star('s', (-2.4, 3, -.5), 1.4, 'starlight', thick=.3)
        for i in range(6):
            t = i / 6 * TAU
            m.star(f'g{i}', V((math.sin(t), math.cos(t), 0)) * (6.4 - f) + (0, 0, z - .5), 1.4 * (1 - f * .28), 'starlight', parts=2)
    return frames('a small door in a body', 4, build)


@seals
def seal_sight():
    """Sealed: Sight. Two small shut doors before the eyes, a silver band round the head. Worn on the head."""
    m = Thing('sight is sealed')
    m.loop('b', (0, 4.6, 0), 5.8, 1.5, 'silver', (0, 1, 0), segs=14)
    for s in (-1, 1):
        m.outline(f'o{s}', V([(1.3, -1.5, 0), (1.3, .7, 0), (0, 1.9, 0), (-1.3, .7, 0), (-1.3, -1.5, 0)]) + (s * 2.1, 4.2, -5.9), .6, .7, 'silver_dark', closed=True)
        m.brick(f'd{s}', (s * 2.1 - 1.1, 2.9, -5.8), (s * 2.1 + 1.1, 5.4, -5.4), 'night_edge')
        m.stud(f'k{s}', (s * 1.4, 4.1, -6.1), .3, 'brass_bright')
    return m


@seals
def seal_hearing():
    """Sealed: Hearing. A small round door shut over each ear. Worn on the head."""
    m = Thing('hearing is sealed')
    for s in (-1, 1):
        m.disc(f'd{s}', (s * 5.2, 4, 0), 2.6, 'night_edge', (s, 0, 0), segs=12)
        m.loop(f'r{s}', (s * 5.3, 4, 0), 2.8, .8, 'silver', (s, 0, 0), deep=1, segs=12)
        m.slab(f'x{s}', (s * 5.7, 6, -1.4), (s * 5.7, 2, 1.4), .7, .5, (s, 0, 0), 'silver_dark')
        m.slab(f'y{s}', (s * 5.7, 6, 1.4), (s * 5.7, 2, -1.4), .7, .5, (s, 0, 0), 'silver_dark')
        m.stud(f'k{s}', (s * 5.9, 4, 0), .6, 'brass_bright')
    m.arch('b', [(5, 5.6, 0), (4.6, 8.6, 0), (0, 9.4, 0), (-4.6, 8.6, 0), (-5, 5.6, 0)], .8, 1.4, 'silver')
    return m


@seals
def seal_voice():
    """Sealed: Voice. A small door shut over the mouth, a chain round the head holds it. Worn on the head."""
    m = Thing('the voice is sealed')
    m.brick('d', (-2, .4, -5.4), (2, 2.8, -4.8), 'night_edge')
    m.outline('o', V([(2.2, -1.4, 0), (2.2, 1.4, 0), (-2.2, 1.4, 0), (-2.2, -1.4, 0)]) + (0, 1.6, -5.4), .6, .8, 'silver', closed=True)
    keyhole(m, 'k', (0, 1.6, -5.7), 1.6, 'brass_bright', .4)
    chain_ring(m, 'c', (0, 1.6, 0), 5.7, 'silver_dark', 16, 1.0, normal=(0, 1, 0), a0=.06, a1=.94)
    return m


def _shackle(m, name, c, r):
    with m.turned(place(tuple(c))):
        lathe(m, name, [(r, 1.5), (r, -1.5)], 'silver_dark', 10)
        m.ring_of(name + 't', (0, 1.4, 0), r, .7, .6, 'silver', 10)
        m.ring_of(name + 'b', (0, -1.4, 0), r, .7, .6, 'silver', 10)
        m.brick(name + 'd', (-1.1, -1.2, -r - .7), (1.1, 1.2, -r + .2), 'night_edge')
        m.star(name + 's', (0, 0, -r - .8), .9, 'starlight', thick=.3)


@seals
def seal_hands():
    """Sealed: Hands. Two silver cuffs with small doors at the wrists, a chain between them. Fits arms that hang."""
    m = Thing('the hands are sealed')
    for s in (-1, 1):
        _shackle(m, f'c{s}', (s * 6.2, 12.4, 0), 2.7)
    m.thread('h', through([(4.4, 11.4, -2.6), (2, 8.8, -4.4), (-2, 8.8, -4.4), (-4.4, 11.4, -2.6)], 9), .9, 'silver')
    return m


@seals
def seal_feet():
    """Sealed: Feet. Cuffs at both ankles, a chain that runs into a small door in the ground. Fits legs that stand."""
    m = Thing('the feet are sealed')
    for s in (-1, 1):
        _shackle(m, f'c{s}', (s * 2.4, 2.8, 0), 2.8)
        m.thread(f'h{s}', through([(s * 2.4, 2, -3), (s * 4, .8, -5), (0, .8, -8)], 6), .8, 'silver')
    m.brick('d', (-2.4, 0, -11.4), (2.4, .7, -6.2), 'night_edge', {'up': '@leaf_star'})
    m.ring_of('r', (0, .9, -8), 1.1, .5, .5, 'brass_bright', 8)
    return m


@seals
def seal_wounds():
    """Sealed: Wounds. The breast shut by a silver door with three bolts, so nothing closes behind it. Fits a standing body."""
    m = Thing('the wounds are sealed')
    m.outline('o', V([(3, -4, 0), (3, 2.4, 0), (0, 5, 0), (-3, 2.4, 0), (-3, -4, 0)]) + (0, 18, -3.4), 1.0, 1.2, 'silver', closed=True)
    m.brick('d', (-2.8, 14.2, -3.2), (2.8, 20.6, -2.6), 'night_edge')
    m.crack('c', [(1.6, 21, -3.7), (-.8, 19, -3.7), (.9, 17, -3.7), (-.6, 14.6, -3.7)], 1.0, 'curtain_red', .4)
    for i in range(3):
        m.slab(f'b{i}', (3.6, 15.4 + i * 2.3, -3.9), (-3.6, 15.4 + i * 2.3, -3.9), .8, .6, (0, 0, -1), 'silver_dark')
    m.loop('w', (0, 18, 0), 5.8, .8, 'silver', (0, 1, 0), segs=14)
    return m


@seals
def seal_soul():
    """Sealed: Soul. A cage of silver over the head with a small blue light in it, a shut door as its lid. Frames 0 1 flicker."""
    def build(m, f):
        for i in range(8):
            a = i / 8
            m.arch(f'b{i}', [polar(a, 1.4, 11.6), polar(a, 3.6, 9.4), polar(a, 3.6, 4.4), polar(a, 2.6, 2.4)], .5, .5, 'silver')
        for y, r in ((2.4, 2.8), (6.8, 3.9), (11.6, 1.6)):
            m.ring_of(f'r{int(y)}', (0, y, 0), r, .7, .6, 'silver_dark', 10)
        ball(m, 's', (0, 6.4 + f * .6, 0), 1.7, 'soul_fire', 8, 4)
        m.ray('t', (0, 7.4 + f * .6, 0), (.6 - f, 10.4, 0), 1.7, 'soul_fire', 1.0, parts=2)
        m.star('d', (0, 13.4, 0), 2.0, 'seals_light', core='white_light')
    return frames('the soul is sealed', 2, build)


together('body_seals', *('seal_' + p for p in PARTS))


# ------------------------------------------------------------------ the Space-Time Labyrinth

@seals
def maze_wall():
    """The Labyrinth: a wall of shadow with stars in it, two blocks wide and four high, from both sides alike, shut doors painted on it that lead nowhere. Frames 0 1 2 it rises."""
    def build(m, f):
        k = (.05, .55, 1)[f]
        m.brick('w', (-16, 0, -1.6), (16, 64 * k, 1.6), 'night_deep', {'north': ('@sky_wide', 0, 1 - k, .5, 1), 'south': ('@sky_wide', .5, 1 - k, 1, 1)})
        for s in (-1, 1):
            for z in (-1, 1):
                m.outline(f'o{s}{z}', V([(4.6, 1, 0), (4.6, 26 * k, 0), (0, 34 * k, 0), (-4.6, 26 * k, 0), (-4.6, 1, 0)]) + (s * 8, 0, z * 1.8), .8, .7, 'silver_dark')
                m.stud(f'k{s}{z}', (s * 8 - z * 3, 16 * k, z * 2.2), .6, 'brass')
        m.brick('t', (-16, 64 * k - 1, -2.2), (16, 64 * k + 1, 2.2), 'silver_dark')
        m.brick('b', (-16, 0, -2.2), (16, 1.6, 2.2), 'silver_dark')
    return frames('a wall of the labyrinth', 3, build)


@seals
def maze_post():
    """The Labyrinth: the post where walls meet, with a lamp of starlight. Frames 0 1 2 it rises."""
    def build(m, f):
        k = (.05, .55, 1)[f]
        m.brick('p', (-2.6, 0, -2.6), (2.6, 66 * k, 2.6), 'night_stone')
        m.brick('b', (-3.6, 0, -3.6), (3.6, 3, 3.6), 'silver_dark')
        m.brick('t', (-3.6, 66 * k, -3.6), (3.6, 66 * k + 2, 3.6), 'silver_dark')
        ball(m, 'l', (0, 66 * k + 5, 0), 2.8, 'starlight', 8, 4)
        for i in range(4):
            m.arch(f'a{i}', [polar(i / 4, 3, 66 * k + 1.6), polar(i / 4, 3.8, 66 * k + 5), polar(i / 4, .4, 66 * k + 9.4)], .6, .6, 'silver')
    return frames('a post of the labyrinth', 3, build)


@seals
def maze_door():
    """The Labyrinth: the true way out, a door like all the others, but its keyhole shines. Frames 0 shut to 3 open."""
    def build(m, f):
        door(m, 'd', 'star', 'pointed', 20, 38, (0, 24, 66, 104)[f], behind='@way_light')
        keyhole(m, 'k', (0, 44, -2.4), 5, 'white_light', 1)
    return frames('the way out of the labyrinth', 4, build)


@seals
def maze_ground():
    """The Labyrinth's mark on the ground, eight blocks wide (scale it): paths that turn back on themselves. Frames 0 1 2 spread."""
    def build(m, f):
        ground(m, 'g', '@ring_maze', 128 * (.2, .7, 1)[f], .14)
        for i in range(3):
            m.loop(f'r{i}', (0, .4, 0), (62 - i * 19) * (.2, .7, 1)[f], 1.0, 'seals_light', (0, 1, 0), segs=30, a0=i * .3 + f * .1, a1=i * .3 + f * .1 + .8)
    return frames('the ground of the labyrinth', 3, build)


@seals
def labyrinth_falls():
    """A small labyrinth closes over somebody: twelve walls in two rings, two blocks wide, fold up out of the ground. Frames 0 to 3."""
    def build(m, f):
        k = (0, .4, .8, 1)[f]
        for q, (r, n, h) in enumerate(((15, 7, 34), (9.5, 5, 26))):
            for i in range(n):
                a = i / n + q * .1 + k * .08
                with m.turned(place(tuple(polar(a, r)), y=-a * 360)):
                    with m.turned(place((0, 0, 0), x=(1 - k) * 86)):
                        w = TAU * r / n * .8
                        m.brick(f'w{q}{i}', (-w / 2, 0, -.6), (w / 2, h, .6), 'night_deep', {'north': ('@sky_wide', i / 8, 0, (i + 1) / 8, 1), 'south': ('@sky_wide', i / 8, 0, (i + 1) / 8, 1)})
                        m.brick(f't{q}{i}', (-w / 2, h - .6, -.9), (w / 2, h + .6, .9), 'silver')
        ground(m, 'g', '@ring_maze', 40, .14)
    return frames('a labyrinth closes', 4, build)


# ------------------------------------------------------------------ the Starry Sky

@seals
def starry_sky():
    """The Starry Sky: a dome of it over eight blocks (scale it), from inside and out: stars, a galaxy, the lines between them. Frames 0 to 2 it spreads from the top."""
    def build(m, f):
        k = (.2, .65, 1)[f]
        n, rows, r = 16, 6, 64.0
        for i in range(rows):
            t0, t1 = i / rows * k, (i + 1) / rows * k
            for j in range(n):
                th = (t0 + t1) / 2 * math.pi / 2
                d = V((math.sin(j / n * TAU) * math.sin(th), math.cos(th), -math.cos(j / n * TAU) * math.sin(th)))
                up = unit(V((0, 1, 0)) - d * d[1])
                uv = ('@sky_wide', (j % 8) / 8, i / rows, (j % 8 + 1) / 8, (i + 1) / rows)
                m.panel(f'p{i}{j}', d * r, up, d, 2 * r * math.tan(math.pi / n) * math.sin(t1 * math.pi / 2) + .4, r * (t1 - t0) * math.pi / 2 * 1.05, uv, uv)     # as wide as its lower edge asks for: no gaps
        rnd = np.random.RandomState(4)
        pts = []
        for i in range(20):
            th, a = (.15 + .75 * rnd.rand()) * k * math.pi / 2, rnd.rand() * TAU
            d = V((math.sin(a) * math.sin(th), math.cos(th), -math.cos(a) * math.sin(th)))
            pts.append(d * (r - 2.4))
            m.star(f's{i}', pts[-1], 3.4 + 2 * (i % 3 == 0), 'starlight', normal=d, thick=.8, core='white_light')
        for i in range(0, 18, 3):
            m.slab(f'l{i}', lerp(pts[i], pts[i + 1], .1), lerp(pts[i], pts[i + 1], .9), .5, .5, pts[i], 'seals_light')
        th = k * math.pi / 2
        m.loop('b', (0, math.cos(th) * r, 0), math.sin(th) * r, 1.6, 'seals_light', (0, 1, 0), segs=28)
    return frames('a sky of its own', 3, build)


@seals
def sky_crack():
    """A blow lands on that sky: a crack of light in it, front to -Z; more of them the less of its 400 is left. Frames 0 1 2 grow."""
    def build(m, f):
        k = (.35, .7, 1)[f]
        rnd = np.random.RandomState(13)
        for i in range(7):
            a = i / 7 * TAU + rnd.rand() * .5
            p = [V((0, 0, 0))]
            for q in range(3):
                a += (rnd.rand() - .5) * 1.3
                p.append(p[-1] + V((math.sin(a), math.cos(a), 0)) * (5 + 4 * rnd.rand()) * k)
            m.crack(f'c{i}', p, 1.8 * k, ('white_light', 'seals_light')[i % 2], .6)
        m.star('s', (0, 0, -.4), 7 * k, 'white_light', points=6, thick=.6)
    return frames('a crack in the sky', 3, build)


@seals
def sky_tears():
    """The sky tears: shards of night with stars on them rain down, eight blocks wide. Frames 0 to 3."""
    def build(m, f):
        t = (.05, .35, .7, 1.05)[f]
        rnd = np.random.RandomState(14)
        for i in range(40):
            th, a = math.acos(1 - rnd.rand()) * .98, rnd.rand()
            d = V((math.sin(a * TAU) * math.sin(th), math.cos(th), -math.cos(a * TAU) * math.sin(th)))
            p = d * 63 * (1 + .12 * t) - V((0, 70 * t * t * (.5 + rnd.rand()), 0))
            p[1] = max(1.0, p[1])
            up = unit(V((0, 1, 0)) - d * d[1] + rnd.rand(3) * 1.6 * t)
            nn = unit(d + (rnd.rand(3) - .5) * 2.4 * t)
            nn = unit(nn - up * (up @ nn))
            s = (9 + 9 * rnd.rand()) * (1 - .4 * t)
            u, v = rnd.randint(0, 6) / 8, rnd.randint(0, 3) / 4
            uv = ('@sky_wide', u, v, u + .125, v + .25)
            m.panel(f'p{i}', p, up, nn, s, s * (.7 + .8 * rnd.rand()), uv, uv)
            if i % 2:
                m.star(f's{i}', p + nn * -1, 2.4, 'starlight', normal=nn, parts=2)
    return frames('a sky in shards', 4, build)


# ------------------------------------------------------------------ Seal Away

def _crossed(m, r, look='silver'):
    """Two chains crossed over a thing, a padlock where they meet."""
    for s in (-1, 1):
        for i in range(7):
            t = (i + .5) / 7 * 2 - 1
            c = V((s * t * r * .74, t * r * .74, -.9 - .5 * (i % 2)))
            d = unit(V((s, 1, 0)))
            m.slab(f'x{s}{i}', c + d * r * .15, c - d * r * .15, r * (.2 if i % 2 else .08), .5, (0, 0, -1), look if i % 2 else 'silver_dark')


def _law_fire(m):
    for i, (x, h) in enumerate(((-2.2, 5), (0, 8), (2.2, 5.6))):
        m.ray(f'f{i}', (x, -3.6, 0), (x * .6 + .3, -3.6 + h, 0), 4, ('flame', 'flame_deep', 'flame')[i], .8, parts=4)


def _law_falling(m):
    m.brick('b', (-1.6, 1, -1), (1.6, 4.2, 1), 'stone')
    for i in range(3):
        m.slab(f'l{i}', ((i - 1) * 2, 7 - abs(i - 1), 0), ((i - 1) * 2, 5 - abs(i - 1), 0), .6, .5, (0, 0, -1), 'starlight')
    m.ray('a', (0, .4, 0), (0, -4.6, 0), 3.4, 'starlight', .8, parts=3)


def _law_healing(m):
    m.brick('a', (-1.3, -4, -.5), (1.3, 4, .5), 'curtain_red')
    m.brick('b', (-4, -1.3, -.45), (4, 1.3, .45), 'curtain_red')


def _law_explosions(m):
    m.star('a', (0, 0, 0), 6, 'flame', points=8, w=3, short=.6, thick=.8, core='flame_white')


def _law_flight(m):
    for s in (-1, 1):
        for i in range(4):
            m.ray(f'w{s}{i}', (s * .6, -1 + i * .5, 0), (s * (5.8 - i * 1.0), 3.8 - i * 2.1, 0), 2.2, 'feather', .5, parts=3)


def _law_daylight(m):
    m.disc('s', (0, 0, 0), 2.6, 'light_brass', segs=12)
    for i in range(8):
        a = i / 8 * TAU
        d = V((math.sin(a), math.cos(a), 0))
        m.ray(f'r{i}', d * 3.2, d * 5.6, 1.5, 'light_brass', .6, parts=2)


def _ability(m):
    m.loop('a', (0, 0, 0), 4.4, 1.0, 'starlight', segs=16)
    m.star('b', (0, 0, 0), 4.0, 'door_light', thick=.7)


def _possibility(m):
    m.slab('a', (0, -.6, 0), (0, -5, 0), .9, .8, (0, 0, -1), 'starlight')
    for i, s in enumerate((-1, 0, 1)):
        m.slab(f'b{i}', (s * 4, 4.4 - abs(s), 0), (0, -.6, 0), .8, .7, (0, 0, -1), 'starlight' if s else 'silver_dark')
        m.star(f'c{i}', (s * 4, 5 - abs(s), 0), 2.0, 'starlight' if s else 'silver_dark', thick=.5)


def _connection(m):
    for s in (-1, 1):
        m.loop(f'a{s}', (s * 3.6, 0, 0), 2.4, 1.0, 'silver', segs=12)
    for i in range(3):
        m.slab(f'b{i}', (.9 - i * .9, .5 - (i % 2), 0), (.5 - i * .9, -.5 + (i % 2), 0), .5, .5, (0, 0, -1), 'conceptualization_light')


def _convergence(m):
    for i in range(6):
        a = i / 6 * TAU
        d = V((math.sin(a), math.cos(a), 0))
        m.ray(f'a{i}', d * 5.6, d * 2.4, 2.2, NAMES[i] + '_light', .7, parts=3)
    ball(m, 'b', (0, 0, 0), 1.6, 'white_light', 8, 4)


AWAY = {'ability': (_ability, 'an ability'), 'possibility': (_possibility, 'a possibility'), 'connection': (_connection, 'a connection'),
        'convergence': (_convergence, 'your own convergence'), 'law_fire': (_law_fire, 'a law of the world, Fire'), 'law_falling': (_law_falling, 'a law of the world, Falling'),
        'law_healing': (_law_healing, 'a law of the world, Healing'), 'law_explosions': (_law_explosions, 'a law of the world, Explosions'),
        'law_flight': (_law_flight, 'a law of the world, Flight'), 'law_daylight': (_law_daylight, 'a law of the world, Daylight')}

for _n, (_draw, _says) in AWAY.items():
    def _away(draw=_draw, says=_says):
        def build(m, f):
            k = (1.5, 1.15, 1)[f]
            draw(m)
            chain_ring(m, 'r', (0, 0, .2), 8.4 * k, 'silver', 14, 1.6)
            with m.turned(place((0, 0, -1.4), size=(.02, .5, 1)[f])):
                _crossed(m, 8)
                _padlock(m, 'p', (0, -7.4, -1.6), .58, 0)
        return frames('sealed away: ' + says, 3, build)
    add(seals, 'away_' + _n, _away, f'Seal Away: {_says}, in a ring of chain. Frames 0 free, 1 the ring draws tight, 2 chains and a padlock over it.')

together('laws', *('away_' + n for n in AWAY if n.startswith('law_')))
together('sealed_away', *('away_' + n for n in AWAY))


@seals
def law_gone():
    """A law of the world is gone here: a ring of chain on the ground, eight blocks wide (scale it), its links dim, pillars of still air. Frames 0 1 2 draw shut."""
    def build(m, f):
        k = (1.35, 1.12, 1)[f]
        chain_ring(m, 'c', (0, 1, 0), 62 * k, 'silver', 40, 5, normal=(0, 1, 0))
        ground(m, 'g', '@ring_seal', 118, .14)
        for i in range(8):
            m.panel(f'p{i}', polar(i / 8, 62 * k, 15), (0, 1, 0), polar(i / 8, 1), 10, 30, 'seals_thin', 'seals_thin')
            m.star(f's{i}', polar(i / 8, 62 * k, 6), 5, 'seals_light', normal=polar(i / 8, 1))
    return frames('a law is gone here', 3, build)


@seals
def lock_shuts():
    """A lock falls shut (the last picture of every seal): a silver padlock drops, its bow snaps in. Frames 0 1 2 3."""
    def build(m, f):
        _padlock(m, 'p', (0, (12, 4, 0, 0)[f], 0), (1.9, 1.9, 2.0, 1.9)[f], (1, .8, 0, 0)[f])
        for i in range(10):
            d = V((math.sin(i / 10 * TAU), math.cos(i / 10 * TAU), 0))
            k = (.02, .02, 1, .3)[f]
            m.ray(f'r{i}', d * 11, d * (11.2 + 8 * k), 2 * k + .05, 'seals_light', .5, parts=2)
        m.loop('o', (0, 0, .4), (9, 9, 12, 17)[f], (.05, .05, 1.6, .3)[f], 'seals_light', segs=20)
    return frames('a lock falls shut', 4, build)


# ------------------------------------------------------------------ the Dark Sphere

@seals
def dark_sphere():
    """The Dark Sphere: a black ball as big as a fist, stars are drawn into it. Hold it in the hand. Frames 0 1 2 turn."""
    def build(m, f):
        ball(m, 'b', (0, 0, 0), 3.6, 'void', 10, 5)
        for i in range(3):
            m.loop(f'r{i}', (0, 0, 0), 4.8 + i * .9, (.8, .5, .3)[i], ('space_dark', 'space', 'seals_light')[i], V((math.sin(i * 2 + f * .4), 1.2 - i * .7, math.cos(i * 2 + f * .4))), segs=18, a0=i * .3 + f * .12, a1=i * .3 + f * .12 + .8)
        for i in range(8):
            t = 1 - ((i / 8 + f / 6) % 1)
            a = i * 2.4 + t * 4
            m.star(f's{i}', V((math.sin(a), .5 * math.sin(i * 3), math.cos(a))) * (4 + 7 * t), 1.0 * t + .15, 'starlight', parts=2)
    return frames('a black ball', 3, build)


@seals
def sphere_grows():
    """It is thrown and swells: a hole in the sky with a ring of light bent round it. Four blocks wide at the end. Frames 0 to 3."""
    def build(m, f):
        k = (.12, .4, .8, 1)[f]
        r = 26 * k
        ball(m, 'b', (0, 0, 0), r, 'void', 16, 8)
        with m.turned(place((0, 0, 0), x=16, z=9, y=f * 24)):
            for i in range(4):
                m.loop(f'd{i}', (0, 0, 0), r * (1.25 + i * .16), 3.4 * k * (1 - i * .16), ('white_light', 'seals_light', 'space_light', 'space')[i], (0, 1, 0), deep=.5, segs=30)
        m.loop('h', (0, 0, 0), r * 1.07, 1.2 * k, 'white_light', deep=.6, segs=30)
        for i in range(14):
            a = i / 14 * TAU + f * .2
            d = V((math.sin(a), .4 * math.sin(i * 2.2), math.cos(a)))
            m.ray(f'r{i}', d * r * (2.1 + .3 * (i % 3)), d * r * 1.25, 1.6 * k + .1, 'starlight', .4, (0, 1, .2), parts=2)
    return frames('a hole in the sky', 4, build)


@seals
def sphere_bursts():
    """It bursts: the black skin breaks into plates, white light and small shut doors fly out. Eight blocks wide. Frames 0 to 4."""
    def build(m, f):
        t = (.05, .3, .6, .9, 1.2)[f]
        rnd = np.random.RandomState(41)
        for i in range(30):
            y = 1 - 2 * (i + .5) / 30
            a = i * 2.39996
            d = V((math.cos(a) * math.sqrt(1 - y * y), y, math.sin(a) * math.sqrt(1 - y * y)))
            nn = unit(d + (rnd.rand(3) - .5) * 1.8 * t)
            up = unit(np.cross(nn, (.3, .2, 1)))
            m.panel(f'p{i}', d * (24 + 40 * t * (.6 + .7 * rnd.rand())), up, nn, 13 * (1.05 - .6 * t), 13 * (1.05 - .6 * t), 'void', 'night')
            if i % 3 == 0:
                with m.turned(place(tuple(d * (18 + 46 * t)), y=a * 57 + 200 * t, z=120 * t * (i % 2))):
                    m.outline(f'o{i}', V([(2.6, -4, 0), (2.6, 1.8, 0), (0, 4.6, 0), (-2.6, 1.8, 0), (-2.6, -4, 0)]), 1, 1, 'silver', closed=True)
                    m.brick(f'l{i}', (-2.4, -3.8, -.3), (2.4, 2.2, .3), 'night_edge')
        b = (.9, 1, .7, .4, .06)[f]
        ball(m, 'c', (0, 0, 0), 20 * b, 'white_light', 10, 5)
        for i in range(16):
            y = 1 - 2 * (i + .5) / 16
            a = i * 2.39996 + 1
            d = V((math.cos(a) * math.sqrt(1 - y * y), y, math.sin(a) * math.sqrt(1 - y * y)))
            m.ray(f'r{i}', d * 14, d * (22 + 46 * t), 8 * (1.25 - t) + .1, ('white_light', 'seals_light')[i % 2], 1.2, np.cross(d, (.2, 1, .3)), parts=3)
        for i in range(2):
            m.loop(f'w{i}', (0, 0, 0), 20 + 46 * t, 4.4 * (1.25 - t) + .1, 'white_light', (i, 1 - i * .6, .1), segs=30)
    return frames('the dark sphere bursts', 5, build)
