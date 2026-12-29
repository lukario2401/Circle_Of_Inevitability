"""Shelf 'concealment': key 6, Concealment and Conceptualization. The seam round a hidden place, the closed eye over a secret, the struck-out name,
the other shapes, the charm, the toy, the snow globe and the symbols a being can be turned into."""
import math

import numpy as np

from common import chain_ring, door, flat_person, key, keyhole_ring, sign, spark_star, worm
from kit import NAMES, TAU, V, Thing, ball, frames, lathe, lerp, lid, place, polar, pose, shelf, through, together, unit

concealment = shelf('concealment')


# ------------------------------------------------------------------ Conceal a Place, the Concealed Room

@concealment
def seam():
    """The edge of a hidden place, for those who may see it: a seam in the air, sewn with silver thread, one piece of two blocks, front to -Z. Frames 0 1 2 stir."""
    def build(m, f):
        w = 32.0
        n = 8
        for i in range(n):
            x0, x1 = w / 2 - w * i / n, w / 2 - w * (i + 1) / n
            y0, y1 = [1.2 * math.sin(k * TAU / n + f * .8) + 1 for k in (i, i + 1)]
            m.slab(f'a{i}', (x1, y1, 0), (x0, y0, 0), 1.6, .4, (0, 0, -1), 'concealment', ext=.05)
            m.slab(f'b{i}', ((x0 + x1) / 2 + .8, y0 + 2.2, -.3), ((x0 + x1) / 2 - .8, y0 - 1.6, -.3), .5, .3, (0, 0, -1), 'silver')
            m.panel(f'v{i}', ((x0 + x1) / 2, (y0 + y1) / 2 + 4.5, .1), (0, 1, 0), (0, 0, -1), w / n * 1.02, 8 + math.sin(i + f), 'concealment_thin', 'concealment_thin')
    return frames('a seam in the air', 3, build)


@concealment
def veil_falls():
    """A place is concealed: a dome of indigo gauze comes down over it, four blocks wide (scale it), a closed eye at its top. Frames 0 to 3, then it is gone for others."""
    def build(m, f):
        k = (.15, .5, .85, 1)[f]
        n, rows, r = 16, 6, 32.0
        for i in range(rows):
            t0, t1 = i / rows * k, (i + 1) / rows * k
            for j in range(n):
                a = j / n
                th = (t0 + t1) / 2 * math.pi / 2
                d = V((math.sin(a * TAU) * math.sin(th), math.cos(th), -math.cos(a * TAU) * math.sin(th)))
                up = unit(V((0, 1, 0)) - d * d[1])
                m.panel(f'p{i}{j}', d * r * (1 + .03 * (j % 2)), up, d, TAU * r * math.sin(th) / n * 1.04 + .05, r * (t1 - t0) * math.pi / 2 * 1.04, ('concealment_thin', 'shadow_veil')[(i + j) % 2], ('concealment_thin', 'shadow_veil')[(i + j) % 2])
        sign(m, 'e', 'concealment', (0, r + 2, 0), 6, 'lit', .8, normal=(0, 1, .02))
        th = k * math.pi / 2
        m.loop('b', (0, math.cos(th) * r, 0), math.sin(th) * r * 1.02, 1.2, 'concealment_light', (0, 1, 0), segs=24)
    return frames('a veil over a place', 4, build)


@concealment
def shut_eye():
    """Whatever is hidden: a great closed eye of indigo light that shuts over it. Frames 0 open, 1 half, 2 shut. Front to -Z."""
    def build(m, f):
        k = (1, .5, .02)[f]
        for s in (-1, 1):
            m.arch(f'l{s}', [(math.cos(a) * 11, (s * math.sin(a) * 6.5 if s < 0 else math.sin(a) * (6.5 * k * 2 - 6.5)), 0) for a in np.linspace(.02, math.pi - .02, 12)], 1.5, 1.4, 'concealment_light')
        m.disc('i', (0, -1.6 * (1 - k), .3), 4.4 * k + .05, 'concealment', segs=10)
        m.star('p', (0, -1.6 * (1 - k), -.3), 4.0 * k + .05, 'white_light', thick=.4)
        for i in range(7):
            a = math.pi * (1.1 + .8 * i / 6)
            p = V((math.cos(a) * 11, math.sin(a) * 6.5, 0))
            d = unit(V((math.cos(a) * .7, math.sin(a) * 1.4, 0)))
            m.ray(f'h{i}', p, p + d * (4.6 - 1.5 * k), 1.5, 'concealment_light', .7, parts=2)
    return frames('an eye that shuts', 3, build)


@concealment
def half_door():
    """The concealed room: half a door that stands in the air and belongs to no wall; only those who know see it. Frames 0 shut to 3 open."""
    def build(m, f):
        door(m, 'd', 'star', 'arch', 18, 34, (0, 26, 68, 104)[f], behind='@way_dream', step=True)
        for i in range(12):                                            # its lower half runs out into dust
            a = i * 2.4
            m.star(f's{i}', (-11 + 22 * ((i * .37) % 1), 1 + (i * 5) % 12, -2.6 - (i % 3)), 1.5, ('concealment_light', 'concealment')[i % 2], parts=2, spin=a)
    return frames('half a door', 4, build)


@concealment
def room_breaks():
    """Seen through from outside, the hidden room shatters like a ball of dark glass. Three blocks wide. Frames 0 whole, 1 cracked, 2 to 4 it flies apart."""
    def build(m, f):
        t = (0, .05, .35, .75, 1.15)[f]
        rnd = np.random.RandomState(4)
        rows, n = 6, 12
        for i in range(rows):
            for j in range(n):
                th, a = math.pi * (i + .5) / rows, (j + .5 * (i % 2)) / n
                d = V((math.sin(a * TAU) * math.sin(th), math.cos(th), -math.cos(a * TAU) * math.sin(th)))
                up = unit(V((0, 1, 0)) - d * d[1])
                q = rnd.rand(3) - .5
                nn = unit(d + q * 2.2 * t)
                up = unit(up - nn * (up @ nn))
                k = 1 - .5 * min(1, t)
                m.panel(f'p{i}{j}', V((0, 22, 0)) + d * (24 + 30 * t * (.5 + rnd.rand())) - V((0, 16 * t * t, 0)), up, nn, TAU * 24 * math.sin(th) / n * .97 * k, math.pi * 24 / rows * .97 * k, 'dark_glass', 'dark_glass')
        for i in range(7):
            a = i / 7
            d0 = V((0, 22, 0))
            pts = [d0 + polar(a + q * .02 * (-1) ** q, 24.4 * math.sin(.3 + q * .5), 24.4 * math.cos(.3 + q * .5)) for q in range(5)]
            m.thread(f'c{i}', pts, (.02, .7, .5, .1, .02)[f], 'white_light')
    return frames('dark glass bursts', 5, build)


@concealment
def window():
    """In the hidden room: a round window that shows what is really outside, in a brass frame with a star for a cross. Two blocks wide."""
    m = Thing('a window that looks outside')
    c = (0, 18, 0)
    m.loop('f', c, 15, 2.4, 'brass', deep=2.6, segs=24)
    m.loop('g', (0, 18, -1), 13.6, .6, 'brass_bright', deep=1, segs=24)
    m.panel('v', (0, 18, .4), (0, 1, 0), (0, 0, -1), 28.4, 28.4, '@sky_ground', '@sky_ground')
    for q in (0, 1):
        m.star(f's{q}', (0, 18, -.4), 14, 'brass', w=2.2, thick=.8, spin=q * TAU / 8, parts=3)
    m.stud('n', (0, 18, -1), 1.8, 'starlight')
    m.brick('sill', (-10, 0.6, -3.4), (10, 2.4, 1.6), 'wood_night')
    return m


# ------------------------------------------------------------------ Keep a Secret, Strike Out a Name

@concealment
def secret():
    """The mark over a secret, only you see it: a small closed eye with a key for a lash. Frames 0 1 breathe."""
    def build(m, f):
        k = (1, 1.1)[f]
        sign(m, 'e', 'concealment', (0, 0, 0), 5 * k, 'lit', .9)
        with m.turned(place((0, -5.4, 0), x=-90)):
            key(m, 'k', 9, 'silver', 'silver', 'concealment_light')
        m.loop('r', (0, -.6, .6), 7.6 * k, .5, 'concealment', segs=20)
    return frames('a secret kept', 2, build)


@concealment
def name_struck():
    """Strike Out a Name: a plate of pale light with a name nobody can read, a line of ink goes through it. Frames 0 the name, 1 2 the stroke, 3 it falls to dust."""
    def build(m, f):
        w = 24.0
        gone = f == 3
        rnd = np.random.RandomState(7)
        m.outline('p', V([(w / 2, 3.4, 0), (-w / 2, 3.4, 0), (-w / 2 - 2, 0, 0), (-w / 2, -3.4, 0), (w / 2, -3.4, 0), (w / 2 + 2, 0, 0)]), .7, .7, 'concealment_dark' if gone else 'concealment_light', closed=True)
        x = w / 2 - 2
        for i in range(9):                                             # letters of no alphabet
            ww = 1.2 + 1.2 * rnd.rand()
            drop = (0, 0, 0, 5 + 9 * rnd.rand())[f]
            for q in range(3):
                y = -1.4 + q * 1.4
                m.slab(f'l{i}{q}', (x - ww * rnd.rand(), y + .8 - drop * rnd.rand(), 0), (x - ww * rnd.rand() - .01, y - .8 - drop * rnd.rand(), 0), .55, .5, (0, 0, -1), 'concealment_dark' if gone else 'starlight')
            x -= 2.4
        t = (.01, .55, 1, 1)[f]
        m.slab('s', (w / 2 + 3 - (w + 6) * t, 1.3 - 2.6 * t, -.8), (w / 2 + 3, 1.3, -.8), 1.7, .7, (0, 0, -1), 'ink')
        m.slab('t', (w / 2 + 3 - (w + 6) * t, 1.3 - 2.6 * t, -1), (w / 2 + 3, 1.3, -1), .5, .7, (0, 0, -1), 'concealment_light')
        spark_star(m, 'g', (w / 2 + 3 - (w + 6) * t, 1.3 - 2.6 * t, -1.4), 2.5, 'white_light', 4, 2, (.7, 1.6))
    return frames('a name struck out', 4, build)


@concealment
def forgotten():
    """Who has no name any more: a head without a face, a blank plate of night over it, small letters fall off it. Worn on the head. Frames 0 1 2."""
    def build(m, f):
        m.brick('p', (-4.4, .2, -4.9), (4.4, 8.2, -4.5), 'night')
        m.loop('r', (0, 4.2, -5.0), 5.0, .5, 'concealment_light', segs=16)
        for i in range(9):
            t = ((i / 9 + f / 3) % 1)
            m.brick(f'l{i}', V((math.sin(i * 2.4) * 4, 7 - 13 * t, -5.4 - t * 2)) - .32 * (1.2 - t), V((math.sin(i * 2.4) * 4, 7 - 13 * t, -5.4 - t * 2)) + .32 * (1.2 - t), 'starlight')
    return frames('a face without a name', 3, build)


# ------------------------------------------------------------------ Transfiguration

@concealment
def transfigures():
    """Transfiguration: two doors shut round the body from both sides, light runs up the gap; when they open somebody else stands there. Frames 0 open wide, 1, 2 shut, 3 open again."""
    def build(m, f):
        a = (100, 45, 0, 100)[f]
        w, h = 22.0, 38.0
        for s in (-1, 1):
            for q in (-1, 1):                                          # two leaves in front, two behind
                with m.turned(place((0, 0, 0), y=0 if q < 0 else 180)):
                    with m.hung((s * w / 2, 0, -8), -s * a):
                        m.brick(f'l{s}{q}', (min(0, -s * w / 2), 1, -.8), (max(0, -s * w / 2), h, .8), 'night_edge', {'north': ('@leaf_star', 0 if s > 0 else .5, 0, .5 if s > 0 else 1, 1), 'south': 'night_stone'})
                        m.stud(f'k{s}{q}', (-s * (w / 2 - 1.6), h * .46, -1.4), .9, 'brass_bright')
                    m.post(f'p{s}{q}', (s * w / 2, 0, -8), 1.2, h + 2, 'night_stone', trim='brass')
        gap = (1.6, 1.0, .5, 1.6)[f]
        for q in (-1, 1):
            m.slab(f'g{q}', (0, h, q * 9), (0, 1, q * 9), gap, .5, (0, 0, -1), 'light_thin' if f in (0, 3) else 'white_light')
        m.loop('r', (0, .4, 0), 15, 1.0, 'conceptualization_light', (0, 1, 0), segs=20)
        m.loop('t', (0, h + 2, 0), 12, .7, 'conceptualization_light', (0, 1, 0), segs=20)
    return frames('doors that shut round a body', 4, build)


@concealment
def shell():
    """The other shape: a second skin of indigo light that lies round the true one and shows at its edges, for those who see through it. Frames 0 1 flicker."""
    def build(m, f):
        m.doll('d', pose('stands'), ('concealment_thin', 'conceptualization_thin')[f], k=1.08)
        for i in range(8):
            m.star(f's{i}', polar(i / 8 + f * .06, 7.5, 3 + (i * 11) % 28), 1.3, 'conceptualization_light', normal=polar(i / 8 + f * .06, 1), parts=2)
    return frames('a second skin', 2, build)


@concealment
def star_worm():
    """A Worm of Star: a finger-thick worm of light in brass rings, half a block long here, its head to the front. Frames 0 to 3 it crawls."""
    def build(m, f):
        pts = [(math.sin(t * 7 + f * TAU / 4) * 1.6 * (.4 + t), 1.2 + .5 * math.cos(t * 6 + f * TAU / 4), -7 + 15 * t) for t in np.linspace(0, 1, 9)]
        worm(m, 'w', pts, 1.5, 'body_star', n=8, eye='white_light')
        for i in range(4):
            m.star(f's{i}', V(pts[i * 2 + 1]) + (0, 2.6, 0), .9, 'starlight', parts=1)
    return frames('a Worm of Star', 4, build)


@concealment
def worm_swarm():
    """A body comes apart into Worms of Star (and back): twelve worms wind out of where it stood. Frames 0 a body's shape, 1 2 3 they crawl off."""
    def build(m, f):
        t = (.1, .45, .8, 1.1)[f]
        for i in range(12):
            a = i / 12 + t * .2
            h0 = 4 + (i * 7) % 28
            pts = []
            for q in range(6):
                u = q / 5
                r = 3 + (6 + 16 * t) * t + u * 5
                pts.append(polar(a + u * .09 + .03 * math.sin(f * 2 + q + i), r, max(1.2, h0 * (1 - t * .9) + 1.5 * math.sin(q * 1.5 + f * 2 + i))))
            worm(m, f'w{i}', pts, 1.1, ('body_star', 'starlight_dim')[i % 2], n=5, segs=5)
    return frames('worms instead of a body', 4, build)


@concealment
def charm():
    """The Star Charm: a small worm of light curled in a drop of glass on a silver chain, a brass star over it."""
    m = Thing('a worm of light in a drop of glass')
    ball(m, 'g', (0, 5, 0), 4.2, 'glass', 10, 5, tall=1.1)
    m.fang('t', (0, 8.8, 0), (0, 1, 0), 3.4, 1.8, 'glass')
    pts = [(math.sin(t * 9) * 2.2 * (1 - t * .3), 2.8 + t * 4.8, math.cos(t * 9) * 2.2 * (1 - t * .3)) for t in np.linspace(0, 1, 12)]
    worm(m, 'w', pts, .75, 'starlight', n=10)
    m.star('s', (0, 12.6, 0), 2.6, 'brass_bright', thick=1.0, core='starlight')
    chain_ring(m, 'c', (0, 21, 0), 7, 'silver', 14, 1.0)
    return m


@concealment
def charm_burns():
    """The charm is spent: the drop bursts and the light in it lifts whoever wears it. Frames 0 1 2."""
    def build(m, f):
        k = (.3, .8, 1.2)[f]
        for i in range(10):
            d = polar(i / 10, 1, .3)
            m.fang(f'g{i}', tuple(V((0, 5, 0)) + d * (3 + 9 * k)), unit(d), 3 * (1.3 - k), 1.4 * (1.3 - k), 'glass')
        worm(m, 'w', [(math.sin(t * 7 + f) * (3 + 6 * k), 3 + t * 26 * k + 2 * t, math.cos(t * 7 + f) * (3 + 6 * k)) for t in np.linspace(0, 1, 12)], 1.3, 'starlight', n=10)
        for q in (0, 1):
            m.star(f's{q}', (0, 6, 0), 13 * k, 'white_light', w=4 * (1.4 - k), normal=(q, 0, q - 1))
    return frames('a charm is spent', 3, build)


# ------------------------------------------------------------------ Turn into a Toy

@concealment
def toy_key():
    """The wind-up key at the back of whatever was made a toy, its hole at the pivot, handle to the back (+Z). Frames 0 to 4 turn it half round; it looks the same again then, so it can turn without end."""
    def build(m, f):
        with m.turned(place((0, 0, 0), z=f * 45)):
            m.limb('s', [(0, 0, 0), (0, 0, 5)], .8, .8, 'brass', 8, n=1)
            m.ring_of('c', (0, 0, .6), 1.4, .8, .8, 'brass_dark', 8, (0, 0, 1))
            for s in (-1, 1):
                m.loop(f'r{s}', (s * 2.7, 0, 5.6), 2.3, 1.1, 'brass_bright', deep=1.0, segs=12)
            m.stud('k', (0, 0, 5.8), 1.1, 'brass')
    return frames('a wind-up key', 5, build)


@concealment
def toy_seams():
    """The seams of a toy round a body: tin edges, rivets, a line where its two halves meet. Fits a standing person."""
    m = Thing('seams of a tin toy')
    for y, r in ((24, 5.6), (11.5, 5.2)):
        m.loop(f'l{y}', (0, y, 0), r, 1.0, 'brass', (0, 1, 0), segs=14)
        for i in range(8):
            m.stud(f'n{y}{i}', polar(i / 8, r + .4, y), .45, 'brass_bright')
    for s in (-1, 1):
        for y in (22, 12):
            m.loop(f'a{s}{y}', (s * 6.6, y, 0), 2.3, .8, 'tin_red', (0, 1, 0), segs=10)
        m.loop(f'b{s}', (s * 2.2, 1.6, 0), 2.7, .9, 'tin_blue', (0, 1, 0), segs=10)
        m.disc(f'c{s}', (s * 2.7, 26.4, -4.6), 1.1, 'tin_red', segs=8)
    m.slab('m', (0, 24, -3.4), (0, 12, -3.4), .5, .5, (0, 0, -1), 'iron_dark')
    return m


@concealment
def turned_toy():
    """Turn into a Toy: rings of tin close round the body from above and below, a burst of coloured light, and it is small. Frames 0 to 3."""
    def build(m, f):
        k = (1.25, 1, .6, .3)[f]
        for i in range(6):
            y = (4 + i * 6) * (k if f > 1 else 1)
            m.loop(f'r{i}', (0, y, 0), (11 - abs(i - 2.5)) * k, 1.5 * k, ('tin_red', 'tin_yellow', 'tin_blue', 'tin_green', 'tin_white', 'tin_red')[i], (0, 1, 0), segs=16)
        b = (.05, .3, 1, .6)[f]
        for i in range(14):
            d = V((math.sin(i * 2.4), math.cos(i * 1.7) * .8 + .2, math.cos(i * 2.4)))
            m.star(f's{i}', V((0, 14 * k, 0)) + d * (6 + 18 * b), 2.8 * b, ('tin_red', 'tin_yellow', 'tin_blue', 'tin_green')[i % 4], thick=.6)
    return frames('made a toy', 4, build)


@concealment
def snow_globe():
    """Seventeen or more at once: a snow globe with all of them in it, a village no bigger than a hand. Frames 0 1 2: it snows."""
    def build(m, f):
        lathe(m, 'b', [(9.4, 4.6), (10.6, 3.2), (10.6, 1.2), (11.4, 0)], 'wood_night', 14)
        lid(m, 'bl', (0, 4.6, 0), 9.4, 'snow', segs=14)
        m.ring_of('br', (0, 3.9, 0), 10.2, .8, .6, 'brass', 16)
        for i in range(4):
            m.star(f'bs{i}', polar(i / 4, 11, 2.2), 1.6, 'brass_bright', normal=polar(i / 4, 1), thick=.5)
        ball(m, 'g', (0, 13, 0), 11, 'glass', 14, 7)
        for i, (x, z, c) in enumerate(((-4, -2, 'tin_red'), (3.6, -3.4, 'tin_blue'), (1, 3.4, 'tin_yellow'))):
            m.brick(f'h{i}', (x - 1.7, 4.6, z - 1.5), (x + 1.7, 7.4, z + 1.5), 'paper', {'north': 'page_yellow'})
            for s in (-1, 1):
                m.slab(f'r{i}{s}', (x, 9.2, z), (x + s * 2.3, 7.2, z), 3.6, .6, (s * .7, .7, 0), c)
        for i, (x, z) in enumerate(((-1, -5), (6, 1.4), (-5.4, 3))):
            for q in range(2):
                lathe(m, f't{i}{q}', [(.05, 9.4 + q * -1.8), (1.7 - q * -.5, 6.8 - q * 1.6)], 'pine', 6, cx=x, cz=z)
        for i, (x, z) in enumerate(((0, -2), (-2.4, 1.4), (4.6, -1), (-6.4, -1.4), (2, -5.6))):
            m.brick(f'p{i}', (x - .35, 4.6, z - .3), (x + .35, 6.2, z + .3), ('tin_red', 'tin_green', 'tin_blue', 'tin_white', 'tin_yellow')[i])
            m.stud(f'q{i}', (x, 6.5, z), .4, 'skin')
        rnd = np.random.RandomState(6)
        for i in range(26):
            a, r, y = rnd.rand(), 8 * math.sqrt(rnd.rand()), rnd.rand()
            y = 5 + 16 * ((y - f * .13) % 1)
            r = min(r, math.sqrt(max(0, 100 - (y - 13) ** 2)))
            m.stud(f's{i}', polar(a + f * .02, r, y), .3, 'snow')
    return frames('a snow globe', 3, build)


# ------------------------------------------------------------------ Symbolization

@concealment
def symbol_wandering():
    """Symbolization, Wandering: your outline is only a trail of seven doors, each open on another place. Frames 0 1 2 walk."""
    def build(m, f):
        pics = ('overworld', 'nether', 'dream', 'end', 'astral', 'mirror', 'cosmos')
        for i, w in enumerate(pics):
            t = i / 7
            with m.turned(place((math.sin(i * 1.3 + f * .5) * 4, 4 + 24 * (1 - t) + math.sin(i + f) * 1.2 - 4 * (i > 4), t * 9 - 3), y=20 * math.sin(i * 2 + f), size=1.25 - t * .45)):
                m.outline(f'o{i}', V([(3.2, -5, 0), (3.2, 2.2, 0), (0, 5.4, 0), (-3.2, 2.2, 0), (-3.2, -5, 0)]), .9, .9, ('brass_bright', 'conceptualization_light')[i % 2], closed=True)
                m.panel(f'v{i}', (0, -.4, .2), (0, 1, 0), (0, 0, -1), 5.6, 8.6, '@way_' + w, '@way_' + w)
    return frames('a trail of doors', 3, build)


@concealment
def symbol_passage():
    """Symbolization, Astral Passage: a man-high band of starlight that streams through itself. Frames 0 1 2 stream."""
    def build(m, f):
        for q in range(3):
            pts = through([polar(q / 3 + t * .9 + f * .06, 3 + 4 * math.sin(t * math.pi), 1 + 33 * t) for t in np.linspace(0, 1, 7)], 14)
            for i in range(14):
                a, b = pts[i], pts[i + 1]
                m.slab(f'b{q}{i}', b, a, 3.4 * math.sin(math.pi * (i + .5) / 14) + .5, .4, V((a[0], 0, a[2])) + (0, 0, .01), ('starlight', 'space_light', 'conceptualization_light')[q], ext=.06)
        for i in range(12):
            t = ((i / 12 + f / 9) % 1)
            m.star(f's{i}', polar(i * .38 + t, 4 + 6 * math.sin(t * math.pi), 1 + 34 * t), 1.6, 'white_light', normal=polar(i * .38 + t, 1), parts=2)
    return frames('a band of starlight', 3, build)


@concealment
def symbol_key():
    """Symbolization, the Key: a great key of light, man-high, its bit down, in a ring of keyholes. Frames 0 1 2 turn."""
    def build(m, f):
        with m.turned(place((0, 19, 0), y=f * 30) @ place((0, 0, 0), x=-90)):
            key(m, 'k', 30, 'light_brass', 'white_light', 'conceptualization_light', thick=1.5)
        for i in range(5):
            t = i / 5 + f * .03
            keyhole_ring(m, f'h{i}', polar(t, 11, 14 + 3 * (i % 2)), 5, .6, 'door_light', .5, normal=polar(t, 1))
    return frames('a key of light', 3, build)


@concealment
def symbol_door():
    """Symbolization, the Door: you are a great Door of night and stars, two and a half blocks high, that stands and does not move. Frames 0 shut, 1 ajar, 2 open."""
    def build(m, f):
        door(m, 'd', 'nested', 'pointed', 24, 38, (0, 16, 60)[f], double=True, behind='@way_astral')
        for i in range(7):
            m.star(f's{i}', (-15 + i * 5, 41 - abs(i - 3) * 4, -3.6), 2.2, ('white_light', 'conceptualization_light')[i % 2], thick=.6)
        m.loop('r', (0, .5, 0), 21, .9, 'conceptualization_light', (0, 1, 0), segs=26)
    return frames('you are a Door', 3, build)


together('symbols', *('symbol_' + n for n in ('wandering', 'passage', 'key', 'door')))


# ------------------------------------------------------------------ Conceptualize

@concealment
def concept():
    """Conceptualized: what is left of somebody is a cluster of its signs: seven small signs on thin lines round a point of light. Frames 0 1 2 turn."""
    def build(m, f):
        c = V((0, 16, 0))
        for i, a in enumerate(NAMES):
            y = 1 - 2 * (i + .5) / 7
            t = i * .382 + f * .05
            p = c + polar(t, 10 * math.sqrt(1 - y * y), y * 12)
            sign(m, f's{i}', a, p, 2.5, 'lit', .5, normal=polar(t, 1))
            m.slab(f'l{i}', lerp(c, p, .24), lerp(c, p, .72), .3, .3, (0, 0, -1), 'conceptualization_light')
        ball(m, 'b', tuple(c), 1.8, 'white_light', 8, 4)
        for i in range(3):
            m.loop(f'o{i}', c, 12 + i, .3, 'conceptualization', V((math.sin(i * 2 + f * .2), .5 * i - .5, math.cos(i * 2 + f * .2))), segs=20)
    return frames('a cluster of signs', 3, build)


@concealment
def concept_self():
    """Conceptualize yourself: a Door of seven stars with no wall and no leaf, a body of light stands in it like a word. Frames 0 1 2 shine."""
    def build(m, f):
        pts = V([(10, 2, 0), (11, 16, 0), (8, 30, 0), (0, 38, 0), (-8, 30, 0), (-11, 16, 0), (-10, 2, 0)])
        for i, p in enumerate(pts):
            m.star(f's{i}', p, 3.6 + .8 * ((i + f) % 3 == 0), 'white_light', thick=.7, core='conceptualization_light')
            if i:
                m.slab(f'l{i}', lerp(pts[i - 1], p, .16), lerp(pts[i - 1], p, .84), .6, .5, (0, 0, -1), 'conceptualization_light')
        flat_person(m, 'd', 'light_thin', 1, ((.1, .1), (.18, .12), (.12, .2))[f])
        m.panel('v', (0, 17, 1), (0, 1, 0), (0, 0, -1), 18, 30, 'conceptualization_thin', 'conceptualization_thin')
        for i in range(8):
            m.star(f'g{i}', ((i - 3.5) * 3.4, 6 + (i * 11 + f * 5) % 28, -2 - i % 2), 1.0, 'conceptualization_light', parts=1)
    return frames('a Door of stars', 3, build)


@concealment
def concept_strikes():
    """Conceptualize them: the lines between the stars of a body are cut, its constellation falls apart. Frames 0 whole, 1 cut, 2 3 it drifts apart."""
    def build(m, f):
        t = (0, .12, .5, 1)[f]
        rnd = np.random.RandomState(9)
        joints = V([(0, 29, 0), (0, 23, 0), (6, 22, 0), (8, 13, 0), (-6, 22, 0), (-8, 13, 0), (0, 12, 0), (3, 1, 0), (-3, 1, 0)])
        far = joints + (rnd.rand(9, 3) - .5) * (34, 26, 24) * t
        for i, p in enumerate(far):
            m.star(f's{i}', p, 2.8 * (1 - .4 * t), 'white_light', core='conceptualization_light')
        for i, (a, b) in enumerate(((0, 1), (1, 2), (2, 3), (1, 4), (4, 5), (1, 6), (6, 7), (6, 8))):
            p, q = far[a], far[b]
            cut = (.5, .3, .16, .04)[f]
            m.slab(f'l{i}a', lerp(p, q, .02), lerp(p, q, cut), .6, .5, (0, 0, -1), 'conceptualization_light')
            m.slab(f'l{i}b', lerp(q, p, .02), lerp(q, p, cut), .6, .5, (0, 0, -1), 'conceptualization_light')
    return frames('a constellation falls apart', 4, build)
