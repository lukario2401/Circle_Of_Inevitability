"""Key 7, the Next Universe: a universe in a cracked shell, the sky it makes in the daytime, its birth, its death. Shelf 'highest'. Pictures:
highest_plates.py. The universe is 6 blocks wide here and its middle is at (8, 48, 8): play it with .pivot(8, 48, 8) and scale it as it grows.

  cosmos_shell           pieces of an egg's shell. Frames 0 whole, 1 cracked, 2 open, 3 wide open, 4 flung out
  cosmos_night           the night in it: one sees through its near half to the far one (.glow().unshaded())
  cosmos_great           the great galaxy, a disc that leans on nothing (.unshaded().seeThrough(); lean it with .pitch, turn it with .spin)
  cosmos_small           two younger galaxies, four planets, on their ways round the middle (the same options)
  cosmos_cloud           clouds suns are made of; cosmos_sun: the first sun
  cosmos_roots           what holds it from below. Frames 0 near, 1 round it
  sky_dusk, sky_stars_a, sky_stars_b    the sky over everyone who sees it: a dome of 1 block, seen from inside. Scale it to 56 blocks
"""
import math

import numpy as np

import forms_plates  # noqa: F401
import highest_plates  # noqa: F401
from forms import lerp
from kit import TAU, V, ball, facing, lathe, lid, place, through, unit
from reality import Thing, frames, highest

R = 48.0
HEART = V((0, 48, 0))


def _way(p, a):
    return V((math.sin(p) * math.sin(a), math.cos(p), -math.sin(p) * math.cos(a)))


def _cells(rows=11, most=24, pieces=13, seed=8301):
    """The shell in cells: (its piece, which way, wide, high, at the rim of its piece, place in the picture)."""
    rnd = np.random.RandomState(seed)
    seeds = []
    for i in range(pieces):
        y, a = 1 - 2 * (i + .5) / pieces, i * 2.39996
        seeds.append(unit(V((math.cos(a) * math.sqrt(1 - y * y), y, math.sin(a) * math.sqrt(1 - y * y))) + (rnd.rand(3) - .5) * .5))

    def owner(d):
        d = d + V((math.sin(d[1] * 9 + 1) + math.sin(d[2] * 17), math.sin(d[2] * 8 + 2) + math.sin(d[0] * 19), math.sin(d[0] * 10) + math.sin(d[1] * 16))) * .06
        return max(range(pieces), key=lambda i: float(seeds[i] @ d))
    out = []
    for r in range(rows):
        p = (r + .5) / rows * math.pi
        n = max(5, round(most * math.sin(p)))
        for c in range(n):
            a = (c + .5 * (r % 2)) / n * TAU
            d, me = _way(p, a), None
            me = owner(d)
            edge = any(owner(unit(_way(p + i * math.pi / rows, a + j * TAU / n))) != me for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            half = math.pi / rows / 2
            out.append((me, d, TAU * max(math.sin(p - half), math.sin(p), math.sin(p + half)) / n, math.pi / rows, edge, c / n, r / rows, 1 / n, 1 / rows))
    middles = {i: unit(sum((c[1] for c in out if c[0] == i), V((0, 0, 0)))) for i in {c[0] for c in out}}
    return out, middles


CELLS, MIDDLES = _cells()


def _pieces(m, where, outside, inside, edge_look, thick=4.0, radius=R):
    """Every cell of the shell, its piece moved and turned by where(piece, middle) -> (out, angles, size)."""
    for n, (i, d, w, h, edge, u, v, du, dv) in enumerate(CELLS):
        mid = MIDDLES[i]
        out, angles, size = where(i, mid)
        r = place(x=angles[0], y=angles[1], z=angles[2])[:3, :3]
        p = mid * radius + r @ (d * (radius - thick / 2) - mid * radius) * size + out
        up = V((0, 1, 0)) if abs(d[1]) < .985 else V((0, 0, -1))
        m.panel(f'cell{n}', HEART + p, r @ up, r @ d, w * radius * 1.015 * size, h * radius * 1.015 * size, (outside, u, v, u + du, v + dv), (inside, u, v, u + du, v + dv), thick * size, edge_look if edge else (outside, u, v, u + du, v + dv))


@highest
def cosmos_shell():
    def build(m, f):
        def where(i, mid):
            far = (0, 2.2, 13, 27, 150)[f] * (1 + .25 * math.sin(i * 2.7))
            swing = V((math.sin(i * 1.3), math.sin(i * 2.1), math.sin(i * 3.7))) * (0, 3, 16, 30, 150)[f]
            side = np.cross(mid, (0, 1, .1)) * (0, 0, 3, 8, 30)[f]
            return mid * far + side, swing, (1, 1, .97, .9, .8)[f]
        _pieces(m, where, '@shell_cosmic', '@shell_night', 'eggshell_in')
    return frames('a cracked shell', 5, build)


@highest
def cosmos_husk():
    """The same shell when what was in it is gone: grey. Frames 0 whole, 1 it caves in, 2 it has come down (the ground is 3 blocks under its middle)."""
    def build(m, f):
        def where(i, mid):
            if f == 2:
                a = math.atan2(mid[0], mid[2])
                return V((math.sin(a) * (20 + 20 * math.sin(i * 1.7) ** 2), 0, math.cos(a) * (20 + 20 * math.sin(i * 2.9) ** 2))) - mid * R + V((0, -46 + 3 * math.sin(i * 2.2), 0)), V((90 * math.sin(i), 40 * i, 60 * math.cos(i * 2))), .72
            return mid * (0, -9)[f], V((math.sin(i * 1.3), math.sin(i * 2.1), math.sin(i * 3.7))) * (0, 16)[f], (1, .94)[f]
        _pieces(m, where, '@shell_gray', '@shell_gray', 'ash')
    return frames('an empty shell', 3, build)


@highest
def cosmos_night():
    m = Thing('the night in it, seen from inside')
    segs, rows, r = 18, 9, R * .93
    grid = [[HEART + _way(math.pi * (i + .02) / (rows + .04), a) * r for a in np.arange(segs) * TAU / segs] for i in range(rows + 1)]
    m.skin('sky', grid, lambda i, c: ('@deep_sky', c / segs, i / rows, (c + 1) / segs, (i + 1) / rows), lap=1.02, lap_h=1.02)
    return m


def _disc(m, name, c, r, look, normal=(0, 1, 0), layers=((0, 1.0),), spin=0.0):
    """A galaxy: its picture lies in several leaves, so that it is thicker in its middle."""
    with m.turned(facing(c, normal, spin)):
        for i, (y, k) in enumerate(layers):
            for s in ((1, -1) if y == 0 else (math.copysign(1, y),)):
                m.panel(f'{name}{i}{s}', (0, y + .05 * s, 0), (0, 0, -1), (0, s, 0), 2 * r * k, 2 * r * k, look if s > 0 else (look, 0, 1, 1, 0), None)


@highest
def cosmos_great():
    m = Thing('a galaxy')
    _disc(m, 'great', HEART, R * .84, '@galaxy_great', layers=((0, 1), (1.6, .8), (-1.6, .8), (3.6, .5), (-3.6, .5)))
    for i in range(26):                                                # suns above and under it
        a, q = i * 2.39996, ((i * .618) % 1) ** .7
        size = 1.8 + 2.6 * ((i * .377) % 1) ** 2
        p = HEART + V((math.sin(a) * q * R * .72, (4 + 9 * (1 - q)) * math.sin(i * 1.9), math.cos(a) * q * R * .72))
        for n in ((0, 0, 1), (1, 0, 0)):
            m.panel(f'sun{i}{n[0]}', p, (0, 1, 0), n, size, size, '@star', '@star')
    return m


@highest
def cosmos_small():
    m = Thing('younger galaxies and planets on their ways')
    _disc(m, 'green', HEART + (R * .52, 13, -R * .28), R * .27, '@galaxy_green', (.5, .8, -.3), ((0, 1), (.9, .6), (-.9, .6)))
    _disc(m, 'rose', HEART + (-R * .46, -15, R * .38), R * .25, '@galaxy_rose', (-.4, .7, .6), ((0, 1), (.9, .6), (-.9, .6)))
    for i, (a, q, y, r, look) in enumerate(((.8, .72, -4, 3.4, 'velvet'), (2.9, .66, 9, 2.6, 'turf'), (4.3, .78, 3, 4.2, 'brass'), (5.6, .5, -9, 2.0, 'cold'))):
        p = HEART + V((math.sin(a) * q * R, y, math.cos(a) * q * R))
        ball(m, f'planet{i}', p, r, look, 8, 4)
        if i == 2:
            with m.turned(facing(p, (.35, 1, .2), 0)):
                m.panel('ringed', (0, 0, 0), (0, 0, -1), (0, 1, 0), 17, 17, '@year_ring', '@year_ring')
        if i == 1:
            ball(m, 'moon', p + (4.6, 1.6, 0), .9, 'white', 6, 3)
    return m


@highest
def cosmos_cloud():
    m = Thing('clouds suns are made of')
    for i, (p, n, s) in enumerate((((-R * .3, 16, 10), (.3, .5, -1), 46), ((R * .36, -13, 12), (-.6, .3, -1), 40), ((0, 4, -R * .3), (.1, 1, .3), 52))):
        m.panel(f'cloud{i}', HEART + p, (0, 1, 0) if abs(n[1]) < .9 else (0, 0, -1), n, s, s, '@nebula', '@nebula')
    return m


@highest
def cosmos_sun():
    m = Thing('the first sun')
    for i, (up, n) in enumerate((((0, 1, 0), (0, 0, 1)), ((0, 1, 0), (1, 0, 0)), ((0, 0, 1), (0, 1, 0)))):
        m.panel(f'rays{i}', HEART, up, n, 30, 30, '@sun_heart', '@sun_heart')
    return m


@highest
def cosmos_roots():
    def build(m, f):
        o = (.25, 1)[f]
        for i in range(8):
            a = TAU * i / 8
            turn = (-1) ** i * .5
            far = (1.05, .55, .85, .45)[i % 4] * o
            pts = [V((0, -14, 0)) + V((math.sin(a), 0, math.cos(a))) * 1.5, V((math.sin(a) * 3, -9, math.cos(a) * 3))]
            for t in np.linspace(0, 1, 6):
                p = math.pi - .16 - t * far * 1.25
                pts.append(HEART + _way(p, a + turn * t * o + .1 * math.sin(t * 9)) * (R * 1.06 + 2.5 * math.sin(t * math.pi)))
            m.root(f'root{i}', through(pts, 9), 3.8, .5, '@oak_hide', 6)
            for k in range(2):
                q = pts[4 + 2 * k]
                out = unit(q - HEART)
                side = np.cross(out, (0, 1, 0))
                m.leaf(f'leaf{i}{k}', q, q + (side * (-1) ** k * 8 + out * 4 + (0, 5, 0)) * (.1 + .9 * o), 7 * o, out, ('@leaf_young', '@leaf_mother')[k], bend=.8, parts=2)
        for i in range(5):                                             # and fine ones hang down
            a = TAU * i / 5 + .3
            m.root(f'hair{i}', [(math.sin(a) * 1.4, -12, math.cos(a) * 1.4), (math.sin(a) * 3.4, -17, math.cos(a) * 3.4), (math.sin(a + .5) * 3, -23 - 3 * (i % 3), math.cos(a + .5) * 3)], 1.3, .2, '@root_skin', 4)
    return frames('what holds it', 2, build)


@highest
def comet():
    """What has died goes into it: a star with a tail (front -Z, for modelAlong), 2 blocks long. White: .color()."""
    m = Thing('a comet')
    for i, n in enumerate(((0, 0, 1), (1, 0, 0), (0, 1, 0))):
        m.panel(f'head{i}', (0, 8, -8), (0, 1, 0) if i < 2 else (0, 0, 1), n, 11, 11, '@star', '@star')
    for i in range(3):
        a = i * TAU / 6
        n = V((math.cos(a), math.sin(a), 0))
        m.panel(f'tail{i}', V((0, 8, 9)), (0, 0, -1), n, 7, 34, '@smoke_wisp_white', '@smoke_wisp_white')
    return m


# ------------------------------------------------------------------ the sky it makes

@highest
def sky_dusk():
    m = Thing('night in the daytime, a dome seen from inside, its middle at 8,0,8')
    # low down, where it can be seen through, the rows are thin: plates of a dome overlap in slivers, and two layers would show there as lines
    segs, down = 48, (3, 16, 30, 44, 57, 68, 76, 80, 83, 86, 89, 93, 97)
    grid = [[_way(math.radians(q), a) * 16 for a in np.arange(segs) * TAU / segs] for q in down]
    v = [(q - 3) / 94 for q in down]
    m.skin('dome', grid, lambda i, c: ('@dusk', c / segs, v[i], (c + 1) / segs, v[i + 1]), lap=.998, lap_h=.999)
    return m


def _stars(seed, count):
    m = Thing('stars in the daytime, on the same dome')
    rnd = np.random.RandomState(seed)
    for i in range(count):
        y = .16 + .82 * rnd.rand()
        a = rnd.rand() * TAU
        d = V((math.sin(a) * math.sqrt(1 - y * y), y, math.cos(a) * math.sqrt(1 - y * y)))
        size = .24 + .85 * rnd.rand() ** 5
        t = rnd.rand() * TAU
        side = unit(np.cross(d, (0, 1, .1)))
        m.panel(f'star{i}', d * 15.6, side * math.cos(t) * .3 + np.cross(side, d), -d, size, size, '@star', None)
    return m


@highest
def sky_stars_a():
    return _stars(8311, 90)


@highest
def sky_stars_b():
    return _stars(8321, 70)


# ------------------------------------------------------------------ its birth

@highest
def first_light():
    """A ball of white, 1 block, seen from outside and from inside: it goes over everything. .unshaded().seeThrough()"""
    m = Thing('the first light')
    segs, rows = 18, 9
    for name, way, r in (('out', -1, 8.0), ('in', 1, 7.9)):
        grid = [[V((0, 8, 0)) + _way(math.pi * (i + .03) / (rows + .06), a) * r for a in way * np.arange(segs) * TAU / segs] for i in range(rows + 1)]
        m.skin(name, grid, 'white', lap=1.02, lap_h=1.02)
    return m


@highest
def new_tree():
    """A tree that has never been there before, in blossom, 3.4 blocks. Frames 0 a seed, 1 a shoot, 2 a sapling, 3 a tree."""
    def build(m, f):
        g = (0.02, .28, .64, 1)[f]
        rnd = np.random.RandomState(8341)
        lean = V((3, 0, -2))
        top = V((0, 34 * g, 0)) + lean * g
        m.root('trunk', through([(0, -1, 0), V((-1.4, 12 * g, .8)) , V((1.6, 23 * g, -.6)), top], 6), .2 + 3.0 * g, .1 + 1.3 * g, 'bark', 6)
        for i in range(5):
            a = i * 2.39996
            d = V((math.sin(a), 0, math.cos(a)))
            m.root(f'foot{i}', [d * 1.4 * g + (0, 2.4 * g, 0), d * 5 * g + (0, .8 * g, 0), d * 8.6 * g + (0, -.8, 0)], .1 + 1.5 * g, .2, 'bark', 5)
            y = (18 + 3 * i) * g
            m.root(f'branch{i}', [V((0, y, 0)) + lean * g * .5, V((0, y + 6 * g, 0)) + d * 7 * g + lean * g * .5, V((0, y + 14 * g, 0)) + d * 13 * g + lean * g * .5], .1 + 1.3 * g, .1 + .3 * g, 'bark', 4)
        o = max(.03, (g - .2) / .8)
        for i in range(30):
            y = 1 - 1.75 * (i + .5) / 30
            a = i * 2.39996 + rnd.rand()
            d = V((math.cos(a) * math.sqrt(max(0, 1 - y * y)), y, math.sin(a) * math.sqrt(max(0, 1 - y * y))))
            p = V((0, 41 * g, 0)) + lean * g + d * (17, 13, 17) * o * (.85 + .3 * rnd.rand())
            look = ('@spray_bloom', '@spray_bloom', '@spray_c')[i % 3]
            m.panel(f'spray{i}', p, (rnd.rand() - .5, .9, rnd.rand() - .5), unit(d + V((rnd.rand() - .5, .2 + rnd.rand() * .4, rnd.rand() - .5)) * .8), 15 * o, 15 * o, look, look)
    return frames('a new tree', 4, build)


@highest
def newborn_crown():
    """Over the first of a new world: a small star in a cup of two pieces of shell, two leaves. 0.8 blocks, its middle at 8,8,8."""
    m = Thing('the first of a new world')
    for s in (-1, 1):
        n, rows = 6, 3
        grid = [[V((s * (1.2 + math.sin(math.pi * (.5 + .46 * i / rows)) * 5.4 * math.cos(b)), 6 - 5.6 * math.sin(math.pi * .46 * i / rows) + (.9 * (-1) ** j if i == 0 else 0), math.sin(math.pi * (.5 + .46 * i / rows)) * 5.4 * math.sin(b))) for j, b in enumerate(np.linspace(1.5, -1.5, n + 1) * s)] for i in range(rows + 1)]
        m.skin(f'cup{s}', grid, lambda i, c: ('@shell_cosmic', c / 12, i / 6, (c + 1) / 12, (i + 1) / 6), closed=False, back=lambda i, c: ('@shell_night', c / 12, i / 6, (c + 1) / 12, (i + 1) / 6), lap=1.05, lap_h=1.05)
        m.leaf(f'leaf{s}', (s * 1.0, .8, 0), (s * 8.6, 5.4, -.6), 4.2, (-s * .5, 1, 0), '@leaf_young', bend=1.0, parts=2)
    m.root('stem', [(0, 1.0, 0), (.3, -1.6, .2), (-.3, -4, 0)], .8, .2, '@root_skin', 5)
    return m


@highest
def newborn_star():
    m = Thing('its star')
    for i, n in enumerate(((0, 0, 1), (1, 0, 0))):
        m.panel(f'star{i}', (0, 9.6, 0), (0, 1, 0), n, 12, 12, '@star', '@star')
    return m
