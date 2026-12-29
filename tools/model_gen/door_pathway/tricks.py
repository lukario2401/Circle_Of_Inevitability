"""Shelf 'tricks': key 2, the Magician's twelve tricks, the Acts two of them make, and the bills that announce the Acts.
A bill is one line in pages.ACTS; everything of a magician's own is brass, velvet and white gloves, everything else is what it is."""
import math

import numpy as np

import pages
from common import door, ground, keyhole, planet, rays, scatter, sign, spark_star
from kit import TAU, V, Thing, add, ball, borrowed, ease, frames, front_to, lathe, lerp, lid, looks, place, polar, pose, puff, shelf, states, through, unit

parts = borrowed('black_emperor_pathway', 'common')                    # shards, clumps, cracks in the ground, slabs set on edge
tricks = shelf('tricks')


def tongues(m, name, spots, look=('flame', 'flame_deep', 'flame_white'), seed=0, f=0, lean=(0, 0, 0)):
    """Flames: [(where, how high)], each a bent blade in two crossed sheets that sways with f."""
    rnd = np.random.RandomState(seed)
    for i, (at, h) in enumerate(spots):
        a, b = rnd.rand() * TAU, rnd.rand() * TAU
        sway = V((math.sin(b + f * 2.1), 0, math.cos(b * 2 + f * 1.7))) * h * .16
        flick = h * (.86 + .22 * math.sin(b * 3 + f * 2.6))
        root, tip = V(at, float), V(at, float) + (0, flick, 0) + sway + V(lean, float) * h
        for q in (0, 1):
            n = (math.sin(a + q * TAU / 4), 0, math.cos(a + q * TAU / 4))
            m.ray(f'{name}{i}{q}', root, tip, h * .5, look[i % 2], .3, n, parts=3, power=.8)
        m.ray(f'{name}{i}c', root, lerp(root, tip, .55), h * .26, look[2], .5, (math.sin(a), 0, math.cos(a)), parts=2)


def crystal(m, name, root, tip, w, look='ice', core='frost'):
    """An ice crystal: a four-sided spike with a pale edge."""
    root, tip = V(root, float), V(tip, float)
    m.fang(name, tuple(root), unit(tip - root), float(np.linalg.norm(tip - root)), w, look, parts=2)
    if core:
        m.ray(name + 'e', lerp(root, tip, .05) , lerp(root, tip, .92), w * .3, core, w * .75, (0, 0, -1), parts=2)


# ------------------------------------------------------------------ Black Screen

@tricks
def curtain():
    """Black Screen: a dark curtain, five blocks wide and four high, falls from a brass rod. Frames 0 drawn up, 1 2 it falls, 3 it hangs."""
    def build(m, f):
        k = (.1, .42, .82, 1)[f]
        w, h = 80.0, 62.0
        m.limb('r', [(w / 2 + 3, 64, 0), (-w / 2 - 3, 64, 0)], 1.2, 1.2, 'brass', 8, n=1)
        for s in (-1, 1):
            m.star(f'e{s}', (s * (w / 2 + 6), 64, 0), 4.0, 'brass_bright', thick=1.4, core='starlight')
        cols, rows = 26, 5
        grid = []
        for i in range(rows + 1):
            t = i / rows
            line = []
            for j in range(cols + 1):
                u = j / cols
                deep = (1.2 + 2.2 * t) * (1.7 - .7 * k)
                x = w / 2 - u * w
                z = math.sin(u * TAU * 6.5 + .6 * math.sin(t * 3)) * deep
                y = 63 - t * (h * k) - math.sin(u * TAU * 1.5) * 1.4 * t * (1 - k)
                line.append(V((x, y, z)))
            grid.append(line)
        m.skin('c', grid, 'curtain', closed=False, back='curtain', lap=1.05, lap_h=1.04)
        for j in range(cols):                                          # a fringe of brass at its foot
            a, b = grid[-1][j], grid[-1][j + 1]
            m.panel(f'f{j}', (a + b) / 2 - (0, 1.2, 0), (0, 1, 0), np.cross(b - a, (0, 1, 0)), float(np.linalg.norm(b - a)) * 1.04, 2.6, 'fringe', 'fringe')
        for j in range(0, cols + 1, 2):
            m.ring_of(f'o{j}', (w / 2 - j / cols * w, 63.6, 0), 1.7, .5, .5, 'brass', 6, (1, 0, 0))
        rnd = np.random.RandomState(4)
        for i in range(12):                                            # a few stars woven into it
            j, t = rnd.randint(1, cols - 1), .15 + .75 * rnd.rand()
            p = grid[1][j] * (1 - t) + grid[-1][j] * t
            m.star(f's{i}', p + (0, 0, -3.2), 1.2, 'starlight_dim', parts=1)
    return frames('a dark curtain falls', 4, build)


@tricks
def curtain_ripple():
    """Something flies into the curtain and is swallowed: a ring runs through the cloth. Lies on it, front to -Z. Frames 0 1 2."""
    def build(m, f):
        for i in range(3):
            r = 2 + i * 3.2 + f * 4.5
            m.loop(f'r{i}', (0, 0, -.4 - i * .3), r, (1.4, 1.0, .5)[f] * (1 - i * .2), ('starlight_deep', 'shadow_edge', 'night')[i], segs=14)
        m.disc('d', (0, 0, -.2), (4.5, 2.6, .4)[f], 'void', segs=12)
    return frames('a ring in the curtain', 3, build)


@tricks
def night_falls():
    """The Black Screen at Sequence 0, over 32 blocks: a wall of night in folds round everything, 16 blocks across here (scale 4). Frames 0 1 2 fall."""
    def build(m, f):
        k = (.12, .6, 1)[f]
        n, r = 64, 128.0
        for i in range(n):
            a, b = i / n, (i + 1) / n
            ra, rb = r * (1 - .045 * (i % 2)), r * (1 - .045 * ((i + 1) % 2))
            p, q = polar(a, ra), polar(b, rb)
            y1 = 84 + 6 * math.sin(i * .7)
            c = (p + q) / 2 + (0, y1 - y1 * k / 2, 0)
            m.panel(f'c{i}', c, (0, 1, 0), polar((a + b) / 2, 1), float(np.linalg.norm(q - p)) * 1.03, y1 * k, ('@sky_wide', (i % 8) / 8, 0, (i % 8 + 1) / 8, 1), ('@sky_wide', (i % 8) / 8, 0, (i % 8 + 1) / 8, 1))
            m.panel(f'f{i}', (p + q) / 2 + (0, y1 * (1 - k) + 2, 0), (0, 1, 0), polar((a + b) / 2, 1), float(np.linalg.norm(q - p)) * 1.03, 4, 'fringe', 'fringe')
    return frames('a wall of night round everything', 3, build)


# ------------------------------------------------------------------ Flash, Loud Noise

@tricks
def flash():
    """Flash: white light with four long points bursts out of the hand. Frames 0 to 3."""
    def build(m, f):
        k, w = (.35, 1, 1.25, 1.35)[f], (1, 1, .5, .06)[f]
        for q, n in enumerate(((0, 0, -1), (1, 0, -.02), (0, 1, 0))):
            m.star(f's{q}', (0, 0, 0), 17 * k, 'white_light', w=7 * w, thick=1.2 * w, normal=n)
            m.star(f't{q}', (0, 0, 0), 9.5 * k, 'position_light', w=4 * w, thick=.9 * w, normal=n, spin=TAU / 8)
        ball(m, 'b', (0, 0, 0), 4.2 * k * w + .2, 'white_light', 8, 4)
        for i in range(12):
            d = V((math.sin(i * 2.4), math.cos(i * 1.7), math.cos(i * 2.4)))
            m.ray(f'r{i}', unit(d) * 6 * k, unit(d) * (9 + 13 * k), 1.8 * w, 'starlight', .4 * w + .05, (0, 0, -1), parts=2)
    return frames('a flash of white light', 4, build)


@tricks
def blinded():
    """Blinded by it: a band of white light over the eyes, small stars turn before them. Worn on the head."""
    m = Thing('white light over the eyes')
    for i in range(12):
        a, b = i / 12, (i + 1) / 12
        m.slab(f'b{i}', polar(b, 5.6, 4.2), polar(a, 5.6, 4.2), 2.2, .5, polar((a + b) / 2, 1), 'light_thin', ext=.1)
    for i in range(5):
        a = i / 5
        m.star(f's{i}', polar(a, 7.4, 5 + math.sin(i * 2.2) * 1.4), 1.8, ('white_light', 'position_light')[i % 2], normal=polar(a, 1), parts=2)
    return m


@tricks
def noise():
    """Loud Noise: a cracked brass bell that nobody hung there, and rings of sound that shove the air. Frames 0 to 3."""
    def build(m, f):
        swing = (18, -24, 14, 0)[f]
        with m.turned(place((0, 13, 0), z=swing)):
            rows = [(1.4, 0), (3.0, -1.2), (3.7, -4), (4.4, -7), (6.2, -9.4)]
            lathe(m, 'b', rows, 'brass', 10, back='brass_dark')
            lid(m, 'bt', (0, 0, 0), 1.4, 'brass_bright', segs=10)
            m.ring_of('br', (0, -9.3, 0), 6.1, 1.0, .9, 'brass_bright', 12)
            m.crack('bc', [(0, -2.4, -3.3), (.8, -4.4, -4.0), (-.4, -6.4, -4.6), (.6, -9.2, -6.4)], 1.2, 'night_deep', .6)
            m.limb('bl', [(0, -5, 0), (-swing * .05, -11, 0)], .5, .5, 'iron', 6, n=1)
            ball(m, 'bk', (-swing * .05, -11.2, 0), 1.2, 'iron', 6, 3)
            m.arch('ba', [(-1.2, 0, 0), (-1.2, 2, 0), (1.2, 2, 0), (1.2, 0, 0)], .7, .7, 'brass_dark')
        for i in range(4):
            r = 6 + i * 5 + f * 3
            w = max(.1, (2.0 - i * .35) * (.4, 1, .9, .35)[f])
            for q, n in enumerate(((0, 0, -1), (0, 1, 0))):
                m.loop(f'w{i}{q}', (0, 8, 0), r, w, ('position_light', 'starlight')[i % 2], n, deep=w * .6, segs=20, wave=lambda t, i=i: 1 + .05 * (1 if int(t * 20 + .5) % 2 else -1) * (1 + (i + f) % 2))
    return frames('a bang out of nowhere', 4, build)


@tricks
def deafened():
    """Deaf for a moment: rings of sound break off at the ears. Worn on the head."""
    m = Thing('sound breaks off at the ears')
    for s in (-1, 1):
        for i in range(3):
            m.loop(f'r{s}{i}', (s * (5 + i * 1.5), 4, 0), 1.6 + i * 1.1, .55, ('position', 'position_light', 'starlight')[i], (s, 0, 0), segs=8, a0=.08, a1=.42)
            m.loop(f'q{s}{i}', (s * (5 + i * 1.5), 4, 0), 1.6 + i * 1.1, .55, ('position', 'position_light', 'starlight')[i], (s, 0, 0), segs=8, a0=.58, a1=.92)
        m.slab(f'x{s}', (s * 6.4, 8, -2.6), (s * 6.4, 0, 2.6), .9, .6, (s, 0, 0), 'white_light')
    return m


# ------------------------------------------------------------------ Fog, Gas Transfer

def _jar(m, name, look='glass', cork=0.0):
    rows = [(2.6, 11.2), (2.6, 9.8), (4.6, 8.4), (4.9, 6), (4.9, 2), (4.2, .4)]
    lathe(m, name, rows, look, 10, back=look)
    lid(m, name + 'f', (0, .4, 0), 4.2, look, (0, -1, 0), 10)
    m.ring_of(name + 'r', (0, 11, 0), 2.7, .8, .5, 'brass', 10)
    with m.turned(place((cork * 7, 11.4 + cork * 9, -cork * 2), z=-cork * 130)):
        lathe(m, name + 'c', [(2.3, 2.2), (2.1, -.8)], 'wood_edge', 8)
        lid(m, name + 'd', (0, 2.2, 0), 2.3, 'wood_edge', segs=8)
        lid(m, name + 'e', (0, -.8, 0), 2.1, 'wood_edge', (0, -1, 0), 8)


@tricks
def fog_jar():
    """Fog in a jar: the cork jumps and it pours out. Frames 0 shut, 1 opens, 2 3 it spreads."""
    def build(m, f):
        _jar(m, 'j', cork=(0, .7, 1.4, 1.9)[f])
        rnd = np.random.RandomState(2)
        for i in range(12):
            a = i / 12 * TAU + .3
            inside = V((math.sin(a) * 1.8, 2.4 + (i % 5) * 1.3, math.cos(a) * 1.8))
            out = V((math.sin(a) * (7 + i), 2 + (i % 4) * 3 + 7 * rnd.rand(), math.cos(a) * (7 + i)))
            t = (0, .22, .65, 1)[f] * (.7 + .3 * rnd.rand())
            p = lerp(inside, out, t) + (0, math.sin(t * math.pi) * 9, 0)
            ball(m, f'f{i}', tuple(p), lerp(2.2, 7.4, t), 'fog_thick' if i % 2 else 'fog', 7, 4, .15, i)
    return frames('fog out of a jar', 4, build)


@tricks
def fog_bank():
    """A bank of fog, five blocks wide: scale it and lay several about. Frames 0 1 2 roll."""
    def build(m, f):
        rnd = np.random.RandomState(9)
        for i in range(22):
            a, r = i * 2.39996, 36 * math.sqrt((i + .5) / 22)
            y = 6 + 12 * rnd.rand() * (1 - r / 44)
            wob = f * .9 + i
            ball(m, f'f{i}', (math.sin(a) * r + math.sin(wob) * 2.4, y + math.cos(wob) * 1.4, math.cos(a) * r + math.cos(wob * 1.3) * 2.4), 9 + 6 * rnd.rand(), 'fog' if i % 3 else 'fog_thick', 8, 4, .16, i, .62)
    return frames('a bank of fog', 3, build)


@tricks
def gas_cloud():
    """Bad air: a green cloud with bubbles of poison in it, three blocks wide. Frames 0 to 3 grow and roll."""
    def build(m, f):
        k = (.35, .8, 1, 1.05)[f]
        rnd = np.random.RandomState(5)
        for i in range(12):
            a, r = i * 2.4, 17 * math.sqrt((i + .5) / 12)
            ball(m, f'g{i}', (math.sin(a + f * .15) * r * k, (9 + (rnd.rand() - .3) * 13) * k, math.cos(a + f * .15) * r * k), (6.5 + 4 * rnd.rand()) * k, 'gas', 7, 4, .18, i)
        for i in range(9):
            d = unit(rnd.rand(3) - .5) * 15 * rnd.rand()
            ball(m, f'b{i}', tuple(V((0, 11, 0)) * k + d * k + (0, f * 1.2, 0)), .9 + rnd.rand(), 'moss' if i % 2 else 'grass', 6, 3)
    return frames('a cloud of bad air', 4, build)


@tricks
def gas_carried():
    """The air you took away, held in a bubble between two fingers of light: it drifts to where you put it. Frames 0 1 wobble."""
    def build(m, f):
        k = (1, 1.08)[f]
        ball(m, 'o', (0, 0, 0), 7, 'glass', 10, 5, tall=1 / k)
        for i in range(6):
            a = i / 6 * TAU + f * .5
            ball(m, f'g{i}', (math.sin(a) * 2.6, math.cos(a * 2) * 1.8, math.cos(a) * 2.6), 2.5, 'gas', 6, 3, .15, i)
        for s in (-1, 1):
            m.loop(f'r{s}', (0, 0, 0), 7.6 * k, .5, 'space_light', (s, .4, -1), segs=16, a0=.1, a1=.62)
        m.star('s', (4.4, 4.8, -4), 1.5, 'white_light', parts=1)
    return frames('air in a bubble', 2, build)


@tricks
def breathless():
    """The air goes out of somebody's lungs: pale rings and bubbles run from the mouth. Worn on the head, front to -Z. Frames 0 1 2."""
    def build(m, f):
        for i in range(5):
            z = -5 - ((i * 3.4 + f * 1.15) % 17)
            t = (-z - 5) / 17
            m.loop(f'r{i}', (0, 2 + t * 2, z), 1.2 + t * 3.0, .7 * (1 - t) + .1, 'air' if i % 2 else 'starlight', (0, 0, -1), segs=10)
        for i in range(8):
            z = -5 - ((i * 2.2 + f * .75) % 18)
            ball(m, f'b{i}', (math.sin(i * 2) * (.6 + -z * .12), 2 + math.cos(i * 3) * 1.4 - (z + 5) * .16, z), .5 + (i % 3) * .3, 'air', 6, 3)
    return frames('the air leaves somebody', 3, build)


# ------------------------------------------------------------------ Object Manipulation, Escape Trick

@tricks
def strings():
    """Object Manipulation: a puppeteer's cross of brass in the air, threads of light run down to the thing it moves (at the pivot). Frames 0 1 2 tilt."""
    def build(m, f):
        lean = (0, 14, -14)[f]
        top = V((0, 30, 0))
        ends = []
        with m.turned(place(tuple(top), z=lean, x=lean * .5)):
            m.slab('a', (9, 0, 0), (-9, 0, 0), 1.8, 1.2, (0, 1, 0), 'wood_dark')
            m.slab('b', (0, 0, 7), (0, 0, -7), 1.8, 1.2, (0, 1, 0), 'wood_dark')
            for i, p in enumerate(((9, 0, 0), (-9, 0, 0), (0, 0, 7), (0, 0, -7))):
                m.stud(f'k{i}', p, 1.2, 'brass')
            m.star('s', (0, 2.4, 0), 2.6, 'brass_bright', core='space_light')
        a, b = math.radians(lean), math.radians(lean * .5)
        for i, p in enumerate(((9, 0, 0), (-9, 0, 0), (0, 0, 7), (0, 0, -7))):
            q = V((p[0] * math.cos(a), p[0] * math.sin(a) - p[2] * math.sin(b), p[2] * math.cos(b)))
            foot = V(p) * .42 + (0, 5, 0)
            m.thread(f't{i}', [top + q, lerp(top + q, foot, .5) + V(p) * .05, foot], .28, 'space_light')
            m.star(f'g{i}', foot, 1.3, 'white_light', parts=1)
        m.thread('t4', [top, (0, 11, 0)], .28, 'space_light')
        for i in range(3):
            m.loop(f'r{i}', (0, 2 + i * 3, 0), 8 - i * 1.2, .5 - i * .1, 'space_light', (0, 1, 0), segs=14, a0=i * .3 + f * .12, a1=i * .3 + f * .12 + .7)
    return frames('threads that move a thing', 3, build)


def _hat(m, name, c, turn_=0.0, tilt=0.0, k=1.0):
    with m.turned(place(tuple(c), z=turn_, x=tilt, size=k)):
        lathe(m, name + 'b', [(8.4, .9), (8.6, 0)], 'felt', 14)
        lid(m, name + 'bt', (0, .9, 0), 8.4, 'felt', segs=14)
        lid(m, name + 'bl', (0, 0, 0), 8.6, 'felt', (0, -1, 0), 14)
        lathe(m, name + 'h', [(5.9, 11.4), (5.2, 6), (5.4, .6)], 'felt', 14)
        lid(m, name + 'ht', (0, 11.4, 0), 5.9, 'felt', segs=14)
        lathe(m, name + 'r', [(5.6, 3.4), (5.7, .8)], 'ribbon', 14)
        lid(m, name + 'in', (0, -.05, 0), 5.0, 'void', (0, -1, 0), 14)
        m.star(name + 's', (0, 2.2, -5.9), 1.8, 'brass_bright', thick=.5)


@tricks
def hat():
    """A magician's top hat, a brass star on its ribbon."""
    m = Thing('a top hat')
    _hat(m, 'h', (0, 0, 0))
    return m


@tricks
def escape():
    """Escape Trick: a puff of smoke, playing cards, a white glove left in the air: he was there a moment ago. Frames 0 to 3."""
    def build(m, f):
        t = (.1, .45, .8, 1.1)[f]
        rnd = np.random.RandomState(6)
        for i in range(9):
            d = unit(V((math.sin(i * 2.4), rnd.rand() - .2, math.cos(i * 2.4))))
            ball(m, f'p{i}', tuple(V((0, 15, 0)) + d * (4 + 13 * t)), (4 + 5 * rnd.rand()) * (1.15 - .75 * t), 'smoke' if i % 2 else 'fog', 7, 4, .2, i)
        for i in range(8):
            a = i / 8 * TAU
            p = V((math.sin(a) * (5 + 14 * t), 12 + i % 3 * 6 + 8 * t - 12 * t * t, math.cos(a) * (5 + 14 * t)))
            with m.turned(place(tuple(p), x=200 * t + i * 40, y=300 * t + i * 60)):
                m.brick(f'c{i}', (-1.9, -2.8, -.12), (1.9, 2.8, .12), 'page_white', {'north': 'night', 'south': 'page_white'})
                m.star(f'd{i}', (0, 0, .2), 1.3, ('ribbon', 'curtain_red')[i % 2], thick=.16, parts=2)
        m.fist('g', (0, 15 + 4 * t, -2), (0, 1, .2), (0, .1, -1), 6.5 * (1.05 - .3 * t), 'glove', .15, 1, 1, None)
        spark_star(m, 's', (0, 16, 0), 9 + 10 * t, 'space_light', 7, 3, (1, 2.2))
    return frames('gone in a puff of smoke', 4, build)


# ------------------------------------------------------------------ Freezing

@tricks
def ice_ray():
    """Freezing, as a ray: one block of it, pointing to the front. Stretch its depth over the way."""
    m = Thing('a ray of frost, one block of it')
    m.brick('c', (-.5, -.5, -16), (.5, .5, 0), 'frost', skip=('north', 'south'))
    for i in range(6):
        a = i / 6 * TAU
        z = -1.4 - i * 2.6
        d = V((math.sin(a), math.cos(a), -.8))
        crystal(m, f's{i}', d * .3 + (0, 0, z), d * 2.7 + (0, 0, z - .6), 1.1, 'ice', None)
    m.limb('h', [(0, 0, 0), (0, 0, -16)], 1.3, 1.3, 'air', 6, n=2, ends=False)
    return m


@tricks
def ice_touch():
    """Where the frost strikes: crystals spring up round the spot. Frames 0 to 2."""
    def build(m, f):
        k = (.3, .8, 1)[f]
        rnd = np.random.RandomState(7)
        for i in range(12):
            a = i * 2.4
            d = unit(V((math.sin(a) * (.4 + .8 * rnd.rand()), math.cos(a) * (.4 + .8 * rnd.rand()), -.9)))
            crystal(m, f'c{i}', d * 1.0, d * (4 + 5.5 * rnd.rand()) * k, (1.6 + rnd.rand()) * k, 'ice' if i % 2 else 'ice_deep')
        m.star('s', (0, 0, -1), 7 * k, 'frost', points=6, thick=.4)
    return frames('frost strikes', 3, build)


@tricks
def ice_feet():
    """Half frozen: ice has grown over the feet and up the shins, icicles hang from the hands' height."""
    m = Thing('ice round the feet')
    rnd = np.random.RandomState(3)
    for i in range(16):
        a = i / 16 + rnd.rand() * .03
        r = 5.4 + 1.8 * rnd.rand()
        p = polar(a, r)
        crystal(m, f'c{i}', p * .7, p * (1.0 + .3 * rnd.rand()) + (0, 5 + 8 * rnd.rand(), 0), 2.4 + 1.2 * rnd.rand(), 'ice' if i % 3 else 'ice_deep')
    parts.clumps(m, 'b', [(polar(i / 7, 4.6, 1.2), 2.7) for i in range(7)], 'ice', 4)
    m.disc('g', (0, .15, 0), 10, 'frost', (0, 1, 0), segs=14)
    for i in range(9):
        m.ray(f'r{i}', polar(i / 9 + .03, 8, .2), polar(i / 9 + .03, 12.5 + 3 * rnd.rand(), .2), 2.4, 'frost', .2, (0, 1, 0), parts=2)
    return m


@tricks
def ice_block():
    """Frozen solid: a block of ice round a body (0.8 by 2 blocks), its breath still in it. Frames 0 1 2 close over the head."""
    def build(m, f):
        k = (.3, .72, 1)[f]
        rows, n = 7, 8
        rnd = np.random.RandomState(12).rand(rows + 1, n)
        grid = []
        for i in range(rows + 1):
            t = 1 - i / rows
            r = (9.6 - 2.6 * t ** 2.2) if i else 4.0
            grid.append([polar(-q / n, r * (.88 + .24 * rnd[i, q]), t * 36 * k + (1.6 * rnd[i, q] if 0 < i < rows else 0)) for q in range(n)])
        m.skin('b', grid, 'ice', lap=1.05, back='ice', flip=True)
        lid(m, 't', (0, 36 * k, 0), 4.0, 'ice', segs=8)
        for i in range(8):
            a, y = i / 8 + .06, (4 + 26 * ((i * 5) % 8) / 8) * k
            p = polar(a, 8.4, y)
            crystal(m, f's{i}', p, p * V((1.6, 1, 1.6)) + (0, 5.5, 0), 3.2, 'ice', None)
        m.crack('c', [(3, 28 * k, -8.6), (1, 23 * k, -9.4), (3.4, 18 * k, -9.8), (.6, 12 * k, -10.2), (2, 6 * k, -10.4)], .8, 'frost', .5)
        m.disc('g', (0, .15, 0), 12, 'frost', (0, 1, 0), segs=14)
    return frames('a block of ice round a body', 3, build)


@tricks
def act_shatter():
    """Act: Shatter (Freezing, then Loud Noise). The ice bursts in long splinters. Frames 0 to 3."""
    def build(m, f):
        t = (.05, .4, .8, 1.2)[f]
        rnd = np.random.RandomState(13)
        for i in range(26):
            y = 3 + 30 * rnd.rand()
            d = unit(V((math.sin(i * 2.4), .15 + (y - 14) * .03, math.cos(i * 2.4))))
            p = V((d[0] * 5, y, d[2] * 5)) + d * 27 * t * (.6 + .6 * rnd.rand()) - V((0, 11 * t * t, 0))
            way = unit(d + (rnd.rand(3) - .5) * 1.4 * t)
            long, w = 4 + 6 * rnd.rand(), (1.8 + 1.8 * rnd.rand()) * (1.15 - .5 * t)
            crystal(m, f'c{i}', p - way * long / 2, p + way * long / 2, w, ('ice', 'ice_deep', 'frost')[i % 3], None)
        for i in range(2):
            m.loop(f'r{i}', (0, 6 + i * 16, 0), 8 + 26 * t, max(.08, 1.8 - 1.4 * t), 'frost', (0, 1, 0), segs=20)
        m.star('s', (0, 17, 0), 6 + 13 * min(t, .8), 'white_light', w=max(.1, 5 - 4 * t), points=6, thick=max(.1, 1 - .8 * t))
    return frames('ice that bursts', 4, build)


# ------------------------------------------------------------------ Tumble

@tricks
def grease():
    """Tumble, aimed at the ground: a slick of grease with a shine on it, five blocks wide here. Frames 0 1 2 spread."""
    def build(m, f):
        k = (.35, .8, 1)[f]
        rnd = np.random.RandomState(8)
        for i in range(17):
            a, r = i * 2.39996, 34 * math.sqrt(i / 17)
            m.disc(f'd{i}', (math.sin(a) * r * k, .2 + i * .018, math.cos(a) * r * k), (9 + 6 * rnd.rand()) * k, 'grease', (0, 1, 0), segs=10)
        for i in range(9):
            a, r = i * 2.4 + .9, 28 * math.sqrt((i + .5) / 9)
            m.loop(f's{i}', (math.sin(a) * r * k, .62, math.cos(a) * r * k), (2 + 3.4 * rnd.rand()) * k, .5, 'light_brass_thin', (0, 1, 0), segs=8, a0=.1, a1=.45)
    return frames('a slick of grease', 3, build)


@tricks
def slips():
    """Somebody slips: skid marks of light under the feet, a ring of small stars. Frames 0 1 2 turn."""
    def build(m, f):
        for i in range(3):
            a0 = i / 3 + f * .11
            m.loop(f'r{i}', (0, .4 + i * .1, 0), 7 + i * 2.6, 1.2 - i * .25, ('seals_light', 'starlight', 'seals')[i], (0, 1, 0), segs=8, a0=a0, a1=a0 + .42)
            m.star(f'e{i}', polar(-a0 - .42, 7 + i * 2.6, 1), 2.0, 'white_light', normal=(0, 1, 0))
        for i in range(5):
            m.star(f's{i}', polar(i / 5 - f * .07, 6.5, 6 + (i % 2) * 3), 1.4, 'starlight', normal=polar(i / 5, 1), parts=2)
    return frames('somebody slips', 3, build)


@tricks
def ground_gives():
    """Tumble at Sequence 1: the ground itself gives way in plates, six blocks wide here (scale it). Frames 0 to 3."""
    def build(m, f):
        t = (.05, .4, .8, 1)[f]
        rnd = np.random.RandomState(15)
        m.disc('v', (0, .25, 0), 44 * min(1, .3 + t), 'void', (0, 1, 0), segs=18)
        for i in range(24):
            a, r = i * 2.39996, 42 * math.sqrt((i + .5) / 24)
            s = 7.5 + 4 * rnd.rand()
            tilt = (rnd.rand(2) - .5) * 70 * t
            with m.turned(place((math.sin(a) * r, .8 - 6.5 * t * (1.1 - r / 60), math.cos(a) * r), x=tilt[0], y=rnd.rand() * 360, z=tilt[1])):
                m.brick(f'p{i}', (-s * .6, -2, -s * .5), (s * .6, .4, s * .5), 'earth', {'up': ('stone', 'gravel', 'stone_dark')[i % 3]})
        parts.ground_cracks(m, 'c', 11, 58 * min(1, .4 + t), 2.4, 'void', 5, y=.35)
        for i in range(12):
            ball(m, f'd{i}', tuple(polar(i / 12, 40, 2 + 6 * t)), 3 + 3.5 * t, 'dust_air', 6, 3, .2, i)
    return frames('the ground gives way', 4, build)


# ------------------------------------------------------------------ Wind

def _curl(m, name, z0, z1, r0, r1, turns, w, look, start, n=20):
    """A ribbon of wind that winds forward."""
    pts = []
    for i in range(n + 1):
        t = i / n
        a = start + t * turns * TAU
        r = r0 + (r1 - r0) * t
        pts.append(V((math.sin(a) * r, math.cos(a) * r, z0 + (z1 - z0) * t)))
    for i in range(n):
        c = (pts[i] + pts[i + 1]) / 2
        t = (i + .5) / n
        m.slab(f'{name}{i}', pts[i + 1], pts[i], w * math.sin(math.pi * min(1, .1 + t * .9)), .2, V((c[0], c[1], 0)), look, ext=.1)


@tricks
def gust():
    """Wind: a gale five blocks long (scale 2 for ten), ribbons of air winding forward. Frames 0 1 2 turn."""
    def build(m, f):
        for i in range(5):
            _curl(m, f'w{i}', -2 - (i % 2) * 6, -80, 3, 17 + (i % 3) * 3, 1.5, 4.4 - (i % 3), 'wind', i / 5 * TAU + f * .7)
        for i in range(10):
            z = -8 - ((i * 7.9 + f * 9) % 70)
            a = i * 2.4
            r = 4 + -z * .16
            m.slab(f'l{i}', (math.sin(a) * r, math.cos(a) * r, z - 10), (math.sin(a) * r, math.cos(a) * r, z), .5, .4, (math.sin(a), math.cos(a), 0), 'starlight')
    return frames('a gale', 3, build)


@tricks
def gale_eye():
    """Wind at Sequence 0: it comes from every side, and you are its eye. Eight blocks wide here (scale it). Frames 0 1 2 turn."""
    def build(m, f):
        for i in range(9):
            r, y = 26 + (i % 3) * 15, 5 + i * 5
            a0 = i * .29 + f * .06
            for q in range(2):
                m.loop(f'r{i}{q}', (0, y, 0), r + y * .22, 3.4 - (i % 3) * .8, 'wind', (0, 1, 0), deep=.3, segs=14, a0=a0 + q * .5, a1=a0 + q * .5 + .34)
        for i in range(12):
            a = i / 12 + f * .05
            m.slab(f'l{i}', polar(a + .05, 44, 8 + (i * 7) % 30), polar(a, 44, 8 + (i * 7) % 30), .7, .5, (0, 1, 0), 'starlight')
        m.star('s', (0, 1, 0), 9, 'starlight', normal=(0, 1, 0))
    return frames('the eye of the gale', 3, build)


# ------------------------------------------------------------------ Electric Shock

def bolt(m, name, a, b, w, seed, look='spark', kinks=5, wild=.22, glow='position_thin', normal=(0, 0, -1), branch=True):
    """A bolt from a to b with a glow round it."""
    rnd = np.random.RandomState(seed)
    a, b = V(a, float), V(b, float)
    far = float(np.linalg.norm(b - a))
    side = unit(np.cross(b - a, (.3, 1, .2)))
    up = np.cross(unit(b - a), side)
    pts = [a + (b - a) * i / kinks + (side * (rnd.rand() - .5) + up * (rnd.rand() - .5)) * far * wild * (0 < i < kinks) for i in range(kinks + 1)]
    for i in range(kinks):
        m.slab(f'{name}{i}', pts[i + 1], pts[i], w, w, normal, look, ext=w * .3)
        if glow:
            m.slab(f'{name}g{i}', pts[i + 1], pts[i], w * 2.6, w * 2.6, normal, glow, ext=w * .3)
    if branch:
        p = pts[kinks // 2]
        m.slab(f'{name}b', p + unit(b - a + side * far * .8) * far * .24, p, w * .6, w * .6, normal, look)


@tricks
def shock_arc():
    """Electric Shock: a bolt of one block, pointing to the front. Stretch its depth, and let its three pictures change. Frame n: another bolt."""
    def build(m, f):
        for i in range(2):
            bolt(m, f'b{i}', (0, 0, 0), (0, 0, -16), (.55, .35)[i], 20 + f * 2 + i, wild=(.24, .4)[i], branch=i == 0)
    return states('a bolt', 3, build)


@tricks
def shocked():
    """Stunned by it: bolts run round a body. Frame n: another picture."""
    def build(m, f):
        rnd = np.random.RandomState(40 + f)
        for i in range(8):
            a, b = rnd.rand(), rnd.rand()
            bolt(m, f'b{i}', polar(a, 6.4, 2 + 28 * rnd.rand()), polar(a + .15 + .2 * b, 6.6, 2 + 28 * rnd.rand()), .5, 50 + i + f * 9, kinks=4, wild=.4, branch=False)
        spark_star(m, 's', (0, 17, 0), 10, 'white_light', 6, f, (1, 2.4))
    return states('bolts round a body', 3, build)


# ------------------------------------------------------------------ Ignition

@tricks
def snap():
    """He snaps his fingers: a white glove, a spark. Frames 0 the fingers meet, 1 they snap, 2 fire."""
    def build(m, f):
        m.limb('c', [(0, -6, .4), (0, -1.6, 0)], 2.6, 2.1, 'robe', 8, n=2)
        m.limb('b', [(0, -2.3, 0), (0, -1.2, 0)], 2.4, 2.4, 'brass', 8, n=1)
        m.fist('h', (0, -1.4, 0), (0, 1, 0), (0, 0, -1), 8.5, 'glove', (.42, .7, .55)[f], .9, 1, None, thumb=.55)
        k = (.12, 1, .6)[f]
        at = V((-1.4, 5.4, -4.4))
        m.star('s', at, 5.4 * k, 'white_light', thick=.6)
        m.star('t', at, 3.6 * k, 'door_light', thick=.5, spin=TAU / 8)
        tongues(m, 'f', [(at + (math.sin(i * 2.1) * 1.4, -1, math.cos(i * 2.1) * 1.2), (.15, .8, 6.5)[f] * (.7 + .15 * i)) for i in range(4)], seed=3, f=f)
    return frames('snapping fingers', 3, build)


@tricks
def ignites():
    """What he looks at burns: flames leap up round it, two blocks high. Frames 0 to 3 flicker."""
    def build(m, f):
        tongues(m, 'a', [(polar(i / 9, 5.5, .2), 13 + (i * 5) % 9) for i in range(9)], seed=11, f=f)
        tongues(m, 'b', [(polar(i / 5 + .08, 2.6, 3), 20 + (i * 7) % 8) for i in range(5)], seed=12, f=f + 1)
        for i in range(10):
            y = (i * 3.7 + f * 6) % 34
            m.star(f'e{i}', polar(i * .37, 6 + 2 * math.sin(i), 4 + y), .8, 'ember', parts=1)
    return frames('something burns', 4, build)


# ------------------------------------------------------------------ the Acts

for _name in pages.ACTS:
    def _bill(name=_name):
        def build(m, f):
            k = (.16, .6, 1)[f]                                        # it unrolls downward
            w, h = 15.0, 20.0
            m.limb('t', [(w / 2 + 1.6, h, 0), (-w / 2 - 1.6, h, 0)], .9, .9, 'wood_dark', 8, n=1)
            n = 5
            for i in range(n):
                y0, y1 = h - h * k * i / n, h - h * k * (i + 1) / n
                z = math.sin((i + .5) / n * math.pi) * 1.1 * (1.3 - k)
                m.panel(f'p{i}', (0, (y0 + y1) / 2, -z), (0, 1, 0), (0, 0, -1), w, y0 - y1 + .03, ('@bill_' + name, 0, i / n, 1, (i + 1) / n), 'paper')
            y = h - h * k
            m.limb('b', [(w / 2 + .8, y, 0), (-w / 2 - .8, y, 0)], 1.0 + 1.2 * (1 - k), 1.0 + 1.2 * (1 - k), 'paper_edge', 8, n=1)
            for s in (-1, 1):
                m.stud(f'k{s}', (s * (w / 2 + 2.4), h, 0), 1.1, 'brass_bright')
                m.thread(f'r{s}', [(s * w * .36, h + .4, 0), (s * w * .1, h + 5, 0)], .3, 'rope')
            m.star('s', (0, h + 5.8, 0), 2.2, 'brass_bright', core='starlight')
        return frames('the bill of an Act', 3, build)
    add(tricks, 'bill_' + _name, _bill, f'The bill of the Act "{_name.replace("_", " ")}" unrolls over the stage. Frames 0 1 2.')


@tricks
def act_burning_mist():
    """Act: Burning mist (Fog, then Ignition). The fog goes up in flames, five blocks wide. Frames 0 to 3."""
    def build(m, f):
        k, thin = (.6, .95, 1.1, 1.2)[f], (1, 1, .75, .35)[f]
        rnd = np.random.RandomState(9)
        for i in range(20):
            a, r = i * 2.39996, 35 * math.sqrt((i + .5) / 20)
            y = 6 + 13 * rnd.rand() + f * 3
            ball(m, f'f{i}', (math.sin(a) * r * k, y, math.cos(a) * r * k), (7 + 5 * rnd.rand()) * thin * (.8 if i % 3 else 1), ('flame', 'flame_deep', 'fog')[(i + (f > 1) * (i % 2)) % 3], 7, 4, .22, i, .8)
        tongues(m, 't', [(polar(i / 12, 30 * k, 4), (12 + (i * 5) % 10) * thin) for i in range(12)], seed=14, f=f)
    return frames('burning fog', 4, build)


@tricks
def act_storm_in_a_jar():
    """Act: Storm in a jar (Fog, then Electric Shock). Bolts jump through all of the fog, over a cracked jar. Frame n: another picture."""
    def build(m, f):
        _jar(m, 'j', cork=1.9)
        rnd = np.random.RandomState(9)
        for i in range(12):
            a, r = i * 2.39996, 30 * math.sqrt((i + .5) / 12)
            ball(m, f'f{i}', (math.sin(a) * r, 14 + 12 * rnd.rand(), math.cos(a) * r), 7 + 5 * rnd.rand(), 'smoke' if i % 2 else 'fog', 7, 4, .16, i, .7)
        rnd = np.random.RandomState(60 + f)
        for i in range(7):
            a = rnd.rand()
            bolt(m, f'b{i}', polar(a, 8 + 20 * rnd.rand(), 12 + 14 * rnd.rand()), polar(a + .3 + .3 * rnd.rand(), 10 + 24 * rnd.rand(), 4 + 20 * rnd.rand()), 1.0, 70 + i + f * 11, wild=.26)
    return states('bolts in the fog', 3, build)


@tricks
def act_firedamp():
    """Act: Firedamp (Gas Transfer, then Ignition). The gas goes off: a ball of fire, three blocks round. Frames 0 to 4."""
    def build(m, f):
        k, burn = (.25, .75, 1, 1.12, 1.2)[f], (0, .2, .5, .8, 1)[f]
        rnd = np.random.RandomState(3)
        c = V((0, 14, 0))
        for i in range(24):
            y = 1 - 2 * (i + .5) / 24
            a = i * 2.39996
            d = V((math.cos(a) * math.sqrt(1 - y * y), y, math.sin(a) * math.sqrt(1 - y * y)))
            q = burn + (rnd.rand() - .5) * .3
            look = 'flame_white' if q < .15 else 'flame' if q < .45 else 'flame_deep' if q < .75 else 'smoke'
            ball(m, f'b{i}', tuple(c + d * 22 * k * (.8 + .25 * rnd.rand())), (9 + 4 * rnd.rand()) * k * (1.1 - .55 * burn), look, 7, 4, .25, i)
        for i in range(10):
            d = unit(rnd.rand(3) - (.5, .3, .5))
            m.ray(f'r{i}', c + d * 14 * k, c + d * (20 + 30 * k), 4.5 * (1.05 - burn), 'door_light', .8, (0, 0, -1), parts=2)
        m.loop('o', (0, 1, 0), 12 + 40 * k, max(.1, 3.4 * (1.05 - burn)), 'flame', (0, 1, 0), deep=1, segs=24)
    return frames('firedamp goes off', 5, build)


@tricks
def act_fire_breath():
    """Act: Fire breath (Wind, then Ignition). A flame eight blocks long, pointing to the front. Frames 0 to 3."""
    def build(m, f):
        far = (22, 74, 124, 128)[f]
        rnd = np.random.RandomState(4)
        for i in range(24):
            t = (i + .5) / 24
            t2 = (t + f * .11) % 1
            z = -3 - far * t2
            r = 1.5 + 17 * t2 ** 1.2 * min(1, far / 80)
            a = i * 2.4 + f * .5
            spread = r * .62
            look = ('flame_white', 'flame', 'flame_deep')[min(2, int(t2 * 2.6 + .3 * rnd.rand()))]
            ball(m, f'b{i}', (math.sin(a) * spread, math.cos(a) * spread + t2 * 5, z), max(.7, r * .66 * (1.25 - .45 * t2)), look, 7, 4, .22, i)
        for i in range(8):
            a = i / 8 * TAU
            d = V((math.sin(a) * .19, math.cos(a) * .19 + .05, -1))
            m.ray(f'r{i}', d * 4, d * far * (.75 + .25 * (i % 2)), 5.5, ('flame', 'flame_deep')[i % 2], .8, (math.sin(a), math.cos(a), 0), parts=3, power=.35)
    return frames('a breath of fire', 4, build)


@tricks
def act_grease_fire():
    """Act: Grease fire (Tumble, then Ignition). The slick burns, five blocks wide. Frames 0 to 3 flicker."""
    def build(m, f):
        spots = []
        rnd = np.random.RandomState(21)
        for i in range(26):
            a, r = i * 2.39996, 38 * math.sqrt((i + .3) / 26)
            spots.append(((math.sin(a) * r, .3, math.cos(a) * r), 8 + 10 * rnd.rand()))
        tongues(m, 't', spots, seed=22, f=f)
        for i in range(9):
            a, r = i * 2.4, 33 * math.sqrt((i + .4) / 9)
            m.disc(f'g{i}', (math.sin(a) * r, .3 + i * .02, math.cos(a) * r), 10, 'ember' if (i + f) % 3 == 0 else 'flame_deep', (0, 1, 0), segs=8)
    return frames('a slick that burns', 4, build)


@tricks
def act_grapeshot():
    """Act: Grapeshot (Object Manipulation, then Wind). Gravel, sand and whatever lay about, six blocks of it (scale 2 for twelve). Frames 0 1 2 fly."""
    def build(m, f):
        rnd = np.random.RandomState(31)
        for i in range(34):
            z = -4 - ((i * 2.8 + f * 31) % 92)
            a, r = i * 2.4, 2 + 9 * rnd.rand() * (.4 + -z / 96)
            s = .8 + 1.8 * rnd.rand()
            p = V((math.sin(a) * r, math.cos(a) * r, z))
            with m.turned(place(tuple(p), x=rnd.rand() * 360 + f * 80, y=rnd.rand() * 360, z=f * 60)):
                m.brick(f'g{i}', (-s, -s * .8, -s * .9), (s, s * .8, s * .9), ('gravel', 'stone', 'sand', 'earth')[i % 4])
            if i % 2 == 0:
                m.slab(f'l{i}', p + (0, 0, 2), p + (0, 0, 13), s * .5, s * .5, (0, 1, 0), 'air')
        for i in range(3):
            _curl(m, f'w{i}', -2, -96, 3, 12, 1.2, 3, 'wind', i / 3 * TAU + f * .8, 14)
    return frames('gravel flies', 3, build)


@tricks
def act_curtain_call():
    """Act: Curtain call (Flash, then Black Screen). A small stage: red curtains swing open, footlights, an empty round of light. Frames 0 shut to 3 open."""
    def build(m, f):
        k = (0, .4, .8, 1)[f]
        w, h = 56.0, 46.0
        m.brick('fl', (-32, 0, -9), (32, 3, 12), 'wood_dark', {'up': 'wood'})
        for s in (-1, 1):
            m.post(f'p{s}', (s * 31, 3, 0), 2.2, h - 2, 'wood_night', trim='brass')
            cols = 7
            grid = []
            for i in range(5):
                t = i / 4
                tie = 1 - abs(t - .62) * 1.2
                line = []
                for j in range(cols + 1):
                    u = j / cols
                    inner = lerp(0, w / 2 - 7 - 5 * max(0, tie), k)
                    x = s * (w / 2 - (w / 2 - inner) * u)
                    line.append(V((x, h - 1 - t * (h - 5), math.sin(u * TAU * 2.5) * (1 + 1.6 * k))))
                grid.append(line)
            m.skin(f'c{s}', grid, 'curtain_red', closed=False, back='curtain_red', lap=1.06, lap_h=1.04, flip=s < 0)
            y = h - 1 - .62 * (h - 5)
            m.stud(f't{s}', (s * (w / 2 - 2.5), y, -3), 1.8, 'brass_bright')
        n = 12
        for i in range(n):                                             # the valance in swags
            x0, x1 = -33 + 66 * i / n, -33 + 66 * (i + 1) / n
            m.brick(f'v{i}', (x0, h - 6 - 3 * math.sin((i % 3 + .5) / 3 * math.pi), -3.4), (x1, h + 1, -2.6), 'curtain_red')
            m.brick(f'q{i}', (x0, h - 7.4 - 3 * math.sin((i % 3 + .5) / 3 * math.pi), -3.5), (x1, h - 5.9 - 3 * math.sin((i % 3 + .5) / 3 * math.pi), -2.5), 'fringe')
        m.slab('ro', (34, h + 2, -3), (-34, h + 2, -3), 2.4, 2.4, (0, 0, -1), 'brass')
        m.star('st', (0, h + 7, -3), 5, 'brass_bright', core='white_light')
        for i in range(7):
            x = -24 + i * 8
            lathe(m, f'l{i}', [(1.4, 5.4), (1.8, 3)], 'brass', 6, cx=x, cz=-7.4)
            ball(m, f'm{i}', (x, 5.8, -7.4), 1.2, 'light_brass', 6, 3)
        m.disc('sp', (0, 3.2, 2), 10 * (.2 + .8 * k), 'light_brass', (0, 1, 0), segs=12)
        m.panel('bk', (0, h / 2 + 1, 9), (0, 1, 0), (0, 0, -1), 62, h - 3, 'night_deep', 'night_deep')
    return frames('the curtain opens on nothing', 4, build)


@tricks
def act_vanishing():
    """Act: Vanishing act (Black Screen, then Escape Trick). The cloth drops over somebody, and the hat falls onto nothing. Frames 0 to 3."""
    def build(m, f):
        tall = (34, 32, 15, 1.4)[f]
        n, rows, grid = 12, 5, []
        for i in range(rows + 1):
            t = i / rows
            r = (1.0 + 4.5 * t ** .5 + 5 * t ** 3) * (1, 1, 1.25, 1.7)[f] if i else .5
            grid.append([polar(-q / n, r * (1 + .16 * t * (1 if q % 2 else -1)), tall * (1 - t)) for q in range(n)])
        m.skin('c', grid, 'curtain', lap=1.07, back='curtain', flip=True)
        for q in range(n):
            m.star(f's{q}', polar(-q / n, (7 + (q % 3) * 1.2) * (1, 1, 1.2, 1.5)[f], tall * (.2 + .2 * (q % 3))), 1.1, 'starlight_dim', normal=polar(-q / n, 1), parts=1)
        _hat(m, 'h', (0, (38, 35, 18, 2.4)[f], 0), (6, -8, 14, 0)[f], 0, .8)
        spark_star(m, 'x', (0, tall + 2, 0), 9 + f * 3, 'light_brass', 7, 5, (1, 2.4))
    return frames('nobody under the cloth', 4, build)


@tricks
def act_encore():
    """Encore: roses and brass stars fall onto the stage, the Act comes again. Frames 0 to 2."""
    def build(m, f):
        rnd = np.random.RandomState(17)
        for i in range(9):
            a, r = i * 2.4, 4 + 11 * rnd.rand()
            y = max(1.2, 32 - i * 1.8 - f * 14)
            with m.turned(place((math.sin(a) * r, y, math.cos(a) * r), z=60 + 40 * rnd.rand(), y=rnd.rand() * 360 + f * 30)):
                m.limb(f't{i}', [(0, -7, 0), (.4, -3, 0), (0, 0, 0)], .3, .3, 'pine', 5, n=2)
                m.rose(f'r{i}', (0, 0, 0), (0, 1, 0), 2.1, .8, 'curtain_red', 'curtain_red', i, sepals=False, parts=1)
        for i in range(9):
            a, r = i * 2.4 + 1, 5 + 12 * rnd.rand()
            m.star(f's{i}', (math.sin(a) * r, max(1, 38 - i * 3 - f * 11), math.cos(a) * r), 2.2, 'brass_bright', spin=f * .5 + i, thick=.5)
        for i in range(2):
            m.loop(f'o{i}', (0, .6, 0), 9 + i * 5 + f * 3, 1.2 - i * .5, 'light_brass', (0, 1, 0), segs=18)
    return frames('once more', 3, build)


@tricks
def audience():
    """Audience: somebody is watching. A small gilt opera glass over the head of whoever looks at you."""
    m = Thing('a small opera glass over a head')
    for s in (-1, 1):
        lathe(m, f'a{s}', [(1.2, 5), (1.5, 3), (1.5, 1), (2.2, -1)], 'curtain_red', 8, cx=s * 2.1, cz=0)
        for y, r in ((5, 1.4), (1.6, 1.7), (-1, 2.3)):
            m.ring_of(f'r{s}{int(y * 10)}', (s * 2.1, y, 0), r, .7, .5, 'brass_bright', 8)
        lid(m, f'l{s}', (s * 2.1, -1, 0), 2.2, 'light_brass', (0, -1, 0), 8)
        lid(m, f'u{s}', (s * 2.1, 5, 0), 1.2, 'night_deep', (0, 1, 0), 8)
    m.slab('b', (1.2, 3.2, 0), (-1.2, 3.2, 0), 1.0, 1.0, (0, 0, -1), 'brass')
    m.limb('h', [(4.2, 2.2, 0), (8.6, 4.4, 0)], .5, .4, 'brass', 6, n=2)
    return m


for _n, _look, _core in (('frost', 'ice', 'frost'), ('fire', 'flame', 'flame_white'), ('shock', 'spark', 'white_light')):
    def _ray(n=_n, look=_look, core=_core):
        m = Thing(f'a ray of the Keyhole with {n} riding along, one block of it')
        m.brick('c', (-.4, -.4, -16), (.4, .4, 0), core, skip=('north', 'south'))
        for q in range(2):                                             # it winds round the ray
            pts = [(math.sin(t * TAU + q * math.pi) * 1.5, math.cos(t * TAU + q * math.pi) * 1.5, -16 * t) for t in np.linspace(0, 1, 9)]
            for i in range(8):
                m.slab(f'w{q}{i}', pts[i + 1], pts[i], .8, .5, (pts[i][0], pts[i][1], 0), look)
        for i in range(4):
            a = i * 2.4
            d = V((math.sin(a), math.cos(a), -.6))
            m.ray(f's{i}', d * 1.4 + (0, 0, -2 - i * 4), d * 3.6 + (0, 0, -2 - i * 4), 1.1, look, .5, (0, 0, -1) if n != 'shock' else (1, 0, 0), parts=2)
        return m
    add(tricks, 'ray_' + _n, _ray, f'The ray of the Keyhole with your last trick riding along ({_n}): one block of it, stretch its depth.')
