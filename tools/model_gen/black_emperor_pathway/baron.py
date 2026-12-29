"""Shelf 'baron': key 4. Distortion lets everything happen, only not the way it was meant: bent arrows, doors that are not there, contracts."""
import math

import numpy as np

import emblems as em
import textures as t
from common import arrow_line, ground_ring, shards
from kit import TAU, V, Thing, add, ball, frames, lathe, lerp, lid, place, polar, shelf, states, unit, word_width
from signs import coin, gold_crack

baron = shelf('baron')

em.sheet_with('contract_l', 40, 64, lambda img: (t.lettering(img, 'CONTRACT', 40, 6, t.rgb('1B1A22')), t.ruled(img, 5, 38, 20, 48, 4, t.rgb('4A4650'), 3), None)[-1])
em.sheet_with('contract_r', 40, 64, lambda img: (t.lettering(img, 'CONTRACT', 0, 6, t.rgb('1B1A22')), t.ruled(img, 2, 35, 20, 48, 4, t.rgb('4A4650'), 5), None)[-1])
em.sheet_with('envelope', 64, 40, lambda img: t.ruled(img, 22, 46, 22, 34, 5, t.rgb('4A4650'), 3))


# ------------------------------------------------------------------ turned aside

@baron
def turned_aside():
    """Turn It Aside: guide rails of ruled gold round him, one pair for each attack he will still turn away. Frame n = n + 1 left."""
    def build(m, f):
        for i in range(f + 1):
            y = 7 + i * 9
            for s in (-1, 1):
                pts = [polar(s * (.03 + .4 * j / 9), 11.5 + 5.5 * (j / 9) ** 2.2, y + 1.6 * math.sin(j / 9 * math.pi)) for j in range(10)]
                for q, (dy, look, w) in enumerate(((1.5, 'light_gold', .7), (0, 'gold', 1.5), (-1.5, 'light_gold', .7))):
                    for j in range(9):
                        a, b = pts[j] + (0, dy, 0), pts[j + 1] + (0, dy, 0)
                        m.slab(f'r{i}{s}{q}{j}', a, b, w, .5, unit(V((a[0], 0, a[2]))), look, ext=.12)
                m.ray(f'h{i}{s}', pts[-1], pts[-1] + unit(pts[-1] - pts[-2]) * 4.4, 4.4, 'gold', .6, unit(V((pts[-1][0], 0, pts[-1][2]))), parts=4)
            m.tile(f't{i}', (0, y, -12.2), 4.6, (0, 0, 45), face='@tile_wrong', thick=.7)
    return states('rails that turn attacks aside', 3, build)


@baron
def deflect():
    """An attack slides off him and becomes something else. Frames 0 comes, 1 bends, 2 is gone to the side. It comes from the front."""
    def build(m, f):
        bend = (.12, .7, 1.0)[f]
        c = V((0, 14, -10))
        for i in range(4):                                               # the air gives like cloth
            r = 3.5 + i * 3.2 + f * .8
            for j in range(16):
                a0, a1 = (j + .06) / 16 * TAU, (j + .94) / 16 * TAU
                dz = 5.5 * math.exp(-(r / 7) ** 2) * bend
                p, q = (c + V((math.sin(a) * r, math.cos(a) * r, dz)) for a in (a0, a1))
                m.slab(f'w{i}{j}', p, q, .9 - .12 * i, .3, (0, 0, -1), 'light_gold' if i % 2 else 'gold')
        end = V((lerp(0, 24, bend), lerp(14, 21, bend), lerp(-16, -17, bend)))
        mid = V((lerp(0, 5, bend), 14.5, lerp(-22, -9, bend)))
        arrow_line(m, 'a', [(0, 14, -34), (0, 14, -24), tuple(mid), tuple(end)], 1.8, 'ember', 2.8, n=10, normal=(0, 1, .3), tail='light_red')
    return frames('an attack that slides off', 3, build)


# ------------------------------------------------------------------ Distort

def _target(m, k=1.0):
    """The little ring round what is being distorted."""
    for i in range(12):
        a0, a1 = (i + .12) / 12 * TAU, (i + .88) / 12 * TAU
        p, q = (V((math.sin(a) * 9.5, 10 + math.cos(a) * 9.5, .6)) for a in (a0, a1))
        m.slab(f'o{i}', p, q, .9, .5, (0, 0, -1), 'gold_dark' if i % 2 else 'gold')


@baron
def distort_fail():
    """Distort, meter 0 to 4: it fails. An arrow that goes limp and crumbles. Frames 0 1 2. Over its head."""
    def build(m, f):
        k = (.1, .6, 1.0)[f]
        _target(m)
        pts = [(-6, 12, 0), (-2, 12 + .8 * k, 0), (2, 12 - 1.6 * k, 0), (4.4 - k, 12 - 6.4 * k, 0)]
        arrow_line(m, 'a', pts, 1.7, 'gold_bright', 2.9, n=7)
        shards(m, 's', [((3 - i * 1.4, 9 - i * .3, -.4), ((i % 3 - 1) * 2.2, -2.5 - i * .6, -1)) for i in range(7)], k, 'gold', seed=2, size=(.7, 1.5), thick=.4)
        for s in (-1, 1):
            m.slab(f'x{s}', (s * 2.2 * k - 3, 6.4 + 2.2 * k, -.9), (-s * 2.2 * k - 3, 6.4 - 2.2 * k, -.9), 1.1 * k + .1, .5, (0, 0, -1), 'ink_red')
    return frames('it fails', 3, build)


@baron
def distort_redirect():
    """Distort, meter 5 to 9: it goes elsewhere. An arrow that turns off to the side. Frames 0 1 2."""
    def build(m, f):
        k = (0, .55, 1.0)[f]
        _target(m)
        ends = [(-7, 6, 0), (-1.5 - k, 6 + .6 * k, 0), (lerp(2.5, 1.2, k), lerp(6, 9.6, k), 0), (lerp(6, 1.4, k), lerp(6, 15.4, k), 0)]
        arrow_line(m, 'a', ends, 1.8, 'gold_bright', 2.9, n=9)
        arrow_line(m, 'b', [(1, 5.6, .5), (3.4, 5.6, .5), (5.4, 5.6, .5)], .9, 'silver_dark', 2.6, n=4)
        m.tile('t', (1.2, 6.4 + k, -.6), 3.4, (0, 0, 90 * k), face='@tile_wrong', thick=.6)
    return frames('it goes somewhere else', 3, build)


@baron
def distort_replace():
    """Distort, meter 10 to 14: something else comes out instead. Two arrows change places. Frames 0 1 2."""
    def build(m, f):
        a = f / 2 * math.pi
        _target(m)
        for s, look, tail in ((1, 'gold_bright', 'gold'), (-1, 'ink_red', 'wax')):
            pts = []
            for j in range(6):
                q = a + (0 if s > 0 else math.pi) + (j / 5 - .5) * 2.1
                pts.append(V((math.sin(q) * 5.4, 10 + math.cos(q) * 5.4, -.3)))
            arrow_line(m, f'a{s}', pts, 1.7, look, 2.8, n=8, tail=tail)
        m.badge('i', '@gold_star', (0, 10, -.6), 4.6, .6)
    return frames('something else comes out', 3, build)


@baron
def distort_itself():
    """Distort, meter 15 to 19: it turns on itself. An arrow that bends all the way round and strikes its own tail. Frames 0 1 2."""
    def build(m, f):
        turn = (1.5, 3.6, 5.2)[f]
        _target(m)
        pts = []
        for j in range(9):
            q = -.9 + turn * j / 8
            pts.append(V((-math.sin(q) * (5.6 + .3 * j / 8), 10 - math.cos(q) * (5.6 + .3 * j / 8), -.4)))
        arrow_line(m, 'a', pts, 1.9, 'ember', 2.8, n=14, tail='gold_dark')
        m.badge('eye', '@red_eye', (0, 10, -.5), 6, .6)
        for i in range(8):
            b = i / 8 * TAU
            d = V((math.sin(b), math.cos(b), 0))
            m.ray(f'z{i}', V((0, 10, .2)) + d * 10.4, V((0, 10, .2)) + d * (11 + 4 * f / 2), 1.6, 'light_red', .4)
    return frames('it turns on itself', 3, build)


@baron
def distort_lens():
    """The moment of the distortion: the ruled lines in front of somebody bulge and close over them. Frames 0 flat, 1 bulges, 2 swallows."""
    def build(m, f):
        k = (.1, .6, 1.0)[f]
        n = 9
        at = lambda u, v: V((u * 14 * (1 - .18 * k * (1 - u * u) * 0) + 6 * k * u * (1 - u * u) * (1 - v * v), 15 + v * 14 + 6 * k * v * (1 - u * u) * (1 - v * v), -13 - 9 * k * (1 - u * u) * (1 - v * v) + 5 * u * u * k))
        for i in range(n):
            v = -1 + 2 * i / (n - 1)
            edge = math.sqrt(max(.05, 1 - (v * .94) ** 2))
            for j in range(10):
                p, q = at((-1 + .2 * j) * edge, v), at((-.8 + .2 * j) * edge, v)
                m.slab(f'h{i}{j}', p, q, (1.0, .6)[i % 2], .35, (0, 0, -1), 'gold' if i % 2 == 0 else 'light_gold', ext=.08)
        for i in range(5):
            u = -.8 + .4 * i
            edge = math.sqrt(1 - u * u)
            for j in range(8):
                p, q = at(u, (-1 + .25 * j) * edge), at(u, (-.75 + .25 * j) * edge)
                m.slab(f'v{i}{j}', p, q, .35, .3, (0, 0, -1), 'silver_dark', ext=.08)
        for i in range(5):
            p = at((i - 2) * .36, ((i * 2) % 5 - 2) * .3)
            m.tile(f't{i}', p + (0, 0, -.6), 3, (20 * k * (i - 2), 26 * k, 90 * k + 12 * i), face='@tile_wrong', rear='@tile_right', thick=.5)
    return frames('the lines close over somebody', 3, build)


# ------------------------------------------------------------------ words

def bubble(m, w, h, y, z=.4):
    """A paper speech bubble w x h, its foot at y - h/2, with a black and gold rim and a tail."""
    for i, (gw, look, zz, thick) in enumerate(((1.0, 'ink', z + .3, .8), (0, 'paper', z, 1.2))):
        hw, hh = w / 2 + gw, h / 2 + gw
        m.brick(f'm{i}', (-hw + 2, y - hh, zz - thick / 2), (hw - 2, y + hh, zz + thick / 2), look)
        for s in (-1, 1):
            m.brick(f'a{i}{s}', (s * (hw - 1.5) - .5, y - hh + .6, zz - thick / 2), (s * (hw - 1.5) + .5, y + hh - .6, zz + thick / 2), look)
            m.brick(f'b{i}{s}', (s * (hw - .5) - .5, y - hh + 1.8, zz - thick / 2), (s * (hw - .5) + .5, y + hh - 1.8, zz + thick / 2), look)
        m.ray(f't{i}', (4, y - hh + .4, zz), (8.4, y - hh - 5.0 + gw * .2, zz), 4.6 + gw * 1.4, look, thick, parts=5)


@baron
def twisted_words():
    """Twist Its Words: what was said, and what is heard. Frames 0 KILL HIM, 1 2 the letters turn, 3 PROTECT HIM. Shown one after the other."""
    def build(m, f):
        y = 17
        bubble(m, 46, 13, y)
        rnd = np.random.RandomState(5)
        if f in (0, 3):
            m.words('w', ('KILL HIM', '', '', 'PROTECT HIM')[f], (0, y, -.5), 5.2 if f == 0 else 41 / word_width('PROTECT HIM', 1), 'ink_red' if f == 0 else 'ink', .7)
            for s in (-1, 1):
                m.brick(f'u{s}', (-19, y + s * 4.8 - .15, -.4), (19, y + s * 4.8 + .15, 0), 'gold')
        else:
            text = ('KILL HIM', 'PROTECT HIM')[f - 1]
            n = len(text)
            for i, a in enumerate(text):
                if a == ' ':
                    continue
                d = rnd.rand(3) - .5
                x = (n / 2 - .5 - i) * (40 / n)
                with m.turned(place((x + d[0] * 2, y + d[1] * 3, -1.4 - i % 3 * .5), x=d[0] * 50, y=(28, -34)[f - 1] * (1 if i % 2 else -1), z=d[2] * (70, 40)[f - 1])):
                    m.words(f'l{i}', a, (0, 0, 0), (5, 4)[f - 1], ('ink_red', 'ink')[f - 1], .8)
            arrow_line(m, 'q', [(15 * (-1) ** f, y - 3, -2.6), (0, y + 4, -3), (-15 * (-1) ** f, y - 1, -2.6)], .8, 'light_gold', 2.6, n=8)
    return states('what was said and what is heard', 4, build)


# ------------------------------------------------------------------ doors

def leaf_of_door(m, name, w, h, flip=1, seal=0.0, thick=1.8):
    """A black door leaf that hangs from x = 0 to x = -w * flip; seal: how far its bolts are out."""
    x0, x1 = sorted((0, -w * flip))
    m.brick(name, (x0, 0, -thick / 2), (x1, h, thick / 2), 'black_edge', {'north': '@door_leaf', 'south': '@door_leaf'})
    for i, y in enumerate((h * .16, h * .52, h * .87)):
        m.brick(f'{name}b{i}', (x0 + .3, y - .7, -thick / 2 - .35), (x1 - .3, y + .7, thick / 2 + .35), 'gold_dark')
        for j in range(3):
            m.stud(f'{name}s{i}{j}', (x0 + (x1 - x0) * (.18 + .32 * j), y, -thick / 2 - .3), .55, 'gold')
    x = -w * flip * .84
    m.brick(name + 'pl', (x - 1.1, h * .38, -thick / 2 - .5), (x + 1.1, h * .5, thick / 2 + .5), 'gold')
    m.stud(name + 'kn', (x, h * .45, -thick / 2 - 1.2), 1.0, 'gold_bright')
    for i, y in enumerate((h * .3, h * .7)):                             # the bolts
        a = -w * flip * .62 + (-flip * 6 * seal)
        m.slab(f'{name}bolt{i}', (a - 2.6, y, -thick / 2 - .9), (a + 2.6, y, -thick / 2 - .9), 1.1, .9, (0, 0, -1), 'silver')


def door_frame(m, w, h, look='black_stone', trim='gold'):
    for s in (-1, 1):
        m.brick(f'j{s}', (s * (w / 2 + 1.5) - 1.5, 0, -2), (s * (w / 2 + 1.5) + 1.5, h + .6, 2), look)
        m.brick(f'jf{s}', (s * (w / 2 + 1.5) - 2, 0, -2.5), (s * (w / 2 + 1.5) + 2, 3, 2.5), trim)
        m.brick(f'jc{s}', (s * (w / 2 + 1.5) - 2, h - 1, -2.5), (s * (w / 2 + 1.5) + 2, h + .8, 2.5), trim)
    m.brick('lintel', (-w / 2 - 4, h + .6, -2.6), (w / 2 + 4, h + 4.4, 2.6), look)
    m.brick('ledge', (-w / 2 - 4.8, h + 4.4, -3.2), (w / 2 + 4.8, h + 5.6, 3.2), trim)
    m.badge('crown', '@gold_crown', (0, h + 2.5, -2.7), 5.0, .7)
    m.brick('sill', (-w / 2 - 3, 0, -2.4), (w / 2 + 3, .7, 2.4), trim)


@baron
def closed_door():
    """Open and Shut: a door of black wood where there was none. Remade from the Duke's illusory door. Frames 0 wide open, 1 2 closing, 3 shut, 4 sealed."""
    def build(m, f):
        door_frame(m, 18, 34)
        a = (112, 74, 30, 0, 0)[f]
        with m.turned(place((9, .7, 0), y=a)):
            leaf_of_door(m, 'd', 18, 33.6, seal=1 if f == 4 else 0)
        k = 1 if f == 4 else .02
        for i in range(5):                                               # the seal of ruled light over it
            y = 5 + i * 6.4
            m.slab(f'l{i}', (9.4 * k, y + 1.4, -2.2), (-9.4 * k, y - 1.4, -2.2), 1.0 * k + .02, .3, (0, 0, -1), 'light_gold')
        m.badge('s', '@red_crown', (0, 18, (-1.4, -1.4, -1.4, -1.4, -3.0)[f] if f == 4 else .2), 5.4 if f == 4 else .3, .8 if f == 4 else .05)
    return frames('a door closes where there was none', 5, build)


@baron
def door_wall():
    """From Sequence 4 a whole wall closes in thin air: 7 wide, 4 high, door beside door. Frames 0 folded away, 1 unfolds, 2 a wall."""
    def build(m, f):
        k = (.12, .6, 1.0)[f]
        fold = math.acos(k)
        n, w, h = 7, 16, 64
        x, z = n * w * k / 2, 0.0
        for i in range(n):
            s = 1 if i % 2 else -1
            nx, nz = x - w * math.cos(fold), z + s * w * math.sin(fold)
            c, d = V(((x + nx) / 2, 0, (z + nz) / 2)), unit(V((nx - x, 0, nz - z)))
            with m.turned(place(tuple(c), y=math.degrees(math.atan2(d[2], -d[0])))):
                m.brick(f'd{i}', (-w / 2 + .1, 0, -1), (w / 2 - .1, h, 1), 'black_edge', {'north': '@door_leaf', 'south': '@door_leaf'})
                for j, y in enumerate((6, 32, 58)):
                    m.brick(f'b{i}{j}', (-w / 2, y - 1, -1.5), (w / 2, y + 1, 1.5), 'gold_dark')
                m.brick(f't{i}', (-w / 2, h, -1.8), (w / 2, h + 1.8, 1.8), 'gold')
                m.brick(f'f{i}', (-w / 2, 0, -1.8), (w / 2, 1.6, 1.8), 'gold')
                m.stud(f'k{i}', (-w * .32, 28, -1.6), 1.3, 'gold_bright')
            m.brick(f'h{i}', (x - 1.2, 0, z - 1.2), (x + 1.2, h + 2.4, z + 1.2), 'black_stone')
            x, z = nx, nz
        m.brick('he', (x - 1.2, 0, z - 1.2), (x + 1.2, h + 2.4, z + 1.2), 'black_stone')
    return frames('a wall of doors closes in thin air', 3, build)


@baron
def sealed_tile():
    """One block of the seal over the walls of a closed room: ruled lines, a crossbar and a keyhole nobody has the key to. After the Duke's lattice."""
    m = Thing('a block of the seal over a closed room')
    for i in range(5):
        x = -6.4 + 3.2 * i
        m.brick(f'v{i}', (x - .25, 0, -.25), (x + .25, 16, .25), 'gold_dark' if i % 2 else 'gold')
    for i, y in enumerate((1.6, 5.2, 10.8, 14.4)):
        m.brick(f'h{i}', (-8, y - .25, -.4), (8, y + .25, .4), 'light_gold' if i in (1, 2) else 'gold')
    with m.turned(place((0, 8, 0), z=45)):
        m.brick('q', (-3.0, -3.0, -.8), (3.0, 3.0, .8), 'black_stone')
        m.brick('qe', (-3.4, -3.4, -.5), (3.4, 3.4, .5), 'gold')
    for s in (-1, 1):
        lathe_key(m, f'k{s}', (0, 8, s * .9), 1.5)
    return m


def lathe_key(m, name, c, k, look='light'):
    """A keyhole k wide, facing front and back."""
    x, y, z = c
    for i, (hw, y0, y1) in enumerate(((.55, .15, 1.45), (.9, .3, 1.3), (.42, -.5, .3), (.6, -1.1, -.5), (.8, -1.6, -1.1))):
        m.brick(f'{name}{i}', (x - hw * k * .7, y + y0 * k, z - .12 - i * .01), (x + hw * k * .7, y + y1 * k, z + .12 + i * .01), look)


@baron
def opened():
    """Open: a keyhole of light in whatever is closed, a golden key turns in it, and it gives. Frames 0 the key, 1 turns, 2 the light bursts out."""
    def build(m, f):
        k = (.8, 1.0, 1.7)[f]
        c = V((0, 14, 0))
        lathe_key(m, 'h', tuple(c), 5.2 * k)
        for i in range(2):
            r = (8.6, 10.4)[i] * (.9 + .1 * k)
            for j in range(16):
                a0, a1 = (j + .05) / 16 * TAU, (j + .8) / 16 * TAU
                p, q = (c + V((math.sin(a) * r, math.cos(a) * r, .4)) for a in (a0 + i * .1 + f * .2, a1 + i * .1 + f * .2))
                m.slab(f'o{i}{j}', p, q, (1.4, .7)[i], .5, (0, 0, -1), ('gold', 'light_gold')[i])
        for i in range(12):
            a = (i + .5) / 12 * TAU
            d = V((math.sin(a), math.cos(a), 0))
            m.ray(f'r{i}', c + d * 6 + (0, 0, .6), c + d * (7 + (1, 4, 15 + 4 * (i % 2))[f]) + (0, 0, .6), 2.4, 'light_gold', .4)
        z = (-9, -6, -5)[f]
        with m.turned(place((0, 14.6, z), z=(0, 80, 90)[f])):            # the key
            m.limb('s', [(0, 0, -5), (0, 0, 6)], .75, .75, 'gold', 8, n=1)
            m.ring_of('b', (0, 0, -7.4), 2.6, .9, .9, 'gold_bright', 14, (1, 0, 0))
            for i, zz in enumerate((3.2, 5.2)):
                m.brick(f't{i}', (-.4, -3.0 + i * .6, zz - .6), (.4, 0, zz + .6), 'gold')
            m.ring_of('c', (0, 0, -4.4), 1.0, .5, .9, 'gold_dark', 8, (0, 0, 1))
    return frames('whatever is closed opens', 3, build)


# ------------------------------------------------------------------ papers

@baron
def chain_letter():
    """Pass It On: a letter on a small chain, sealed with a tile. It goes from one to the next. Frames 0 1 flap."""
    def build(m, f):
        s = (-1, 1)[f]
        with m.turned(place((0, 8, 0), z=s * 5)):
            m.brick('e', (-6.4, -4, -.5), (6.4, 4, .5), 'paper', {'north': 'paper_old', 'south': '@envelope'})
            for i in range(5):                                           # its flap
                y1 = 4 - i * 1.0
                m.brick(f'f{i}', (-6.2 + i * 1.35, y1 - 1, -.8), (6.2 - i * 1.35, y1, -.5), 'paper')
            for q in (-1, 1):
                m.slab(f'l{q}', (q * 6.2, 3.9, -.75), (0, -1.2, -.95), .3, .3, (0, 0, -1), 'ink')
            m.tile('seal', (0, -.4, -1.2), 3.2, (0, 0, 45), face='@tile_wrong', thick=.6)
            for q in (-1, 1):                                            # wings of ruled paper
                for i in range(3):
                    root = V((q * 6.2, 2.2 - i * 1.4, .2))
                    m.slab(f'w{q}{i}', root + (q * (5.6 - i), 3.4 - i * 1.6 + s * 2.4, .6), root, 2.0, .25, (0, 0, -1), 'ruled_paper')
        m.chain('c', [(6, 3.4, .6), (9, 1, 2 + s), (11, 2, 5), (12, -1 - s, 8)], .9, .35, 'iron', 6)
    return frames('a chain letter', 2, build)


def _half(m, name, side, at, lean, w=8.6, h=14.0):
    """One half of a contract, with a jagged edge where it was torn. side: 1 the left one as one reads it."""
    with m.turned(place(tuple(at), z=lean)):
        pic = '@contract_l' if side > 0 else '@contract_r'
        n = 9
        rnd = np.random.RandomState(3)
        for i in range(n):
            y0, y1 = -h / 2 + h * i / n, -h / 2 + h * (i + 1) / n
            jag = (rnd.rand() - .5) * 1.4
            x0, x1 = (jag, w) if side > 0 else (-w, jag)
            u0, u1 = ((w - x1) / w * .98, (w - x0) / w * .9) if side > 0 else (max(0, -x1 / w * .9), -x0 / w * .98)
            m.brick(f'{name}{i}', (x0, y0, -.2), (x1, y1, .2), 'paper', {'north': (pic, min(u0, u1), 1 - (i + 1) / n, max(u0, u1), 1 - i / n)})
        for e in (-1, 1):
            x0, x1 = sorted((side * .8, side * (w + .6)))
            m.slab(f'{name}r{e}', (x0, e * (h / 2 + .3), 0), (x1, e * (h / 2 + .3), 0), 1.3, 1.3, (0, 0, -1), 'gold')
            m.stud(f'{name}k{e}', (side * (w + .8), e * (h / 2 + .3), 0), .9, 'gold_dark')
        with m.turned(place((side * 4.6, -h * .34, -.5), x=90)):
            lathe(m, name + 'x', [(1.5, .3), (1.7, -.3)], 'wax', 8)
            lid(m, name + 'y', (0, -.3, 0), 1.7, 'wax', (0, -1, 0), 8)
        m.words(name + 'p', '50', (side * 4.6, -h * .06, -.4), 3.4, 'ink_red', .5)


@baron
def contract():
    """Fifty-Fifty: a contract that tears itself in two, one half for each. Frames 0 whole, 1 tears, 2 two halves."""
    def build(m, f):
        k = (0, .35, 1.0)[f]
        for s in (1, -1):
            _half(m, f'h{s}', s, (s * 7 * k, 10 + (0, .4, .8)[f], -s * k), -s * 11 * k)
        for i in range(7):
            m.ray(f'z{i}', (0, 4 + i * 2, -.6), ((1 if i % 2 else -1) * (.3 + 4 * k * (1 + (i % 3) * .3)), 4.4 + i * 2.1, -.8), 1.0 * (.1 + k), 'light_gold', .3)
    return frames('a contract tears in two', 3, build)


@baron
def contract_half():
    """The half that hangs over each of the two while the contract holds. Frame 0 the left, 1 the right."""
    def build(m, f):
        s = (1, -1)[f]
        _half(m, 'h', s, (-s * 4.4, 9, 0), -s * 4)
    return states('one half of the contract', 2, build)


# ------------------------------------------------------------------ Straight Ahead, Corrosion

@baron
def straight_ahead():
    """Straight Ahead: a lane 3 blocks long along Z on which there is only forward. Frames 0 1: the chevrons run to the front."""
    def build(m, f):
        for s in (-1, 1):
            m.brick(f'e{s}', (s * 11 - .7, .1, -24), (s * 11 + .7, .9, 24), 'gold')
            for i, x in enumerate((9.2, 7.6)):
                m.brick(f'l{s}{i}', (s * x - .2, .1, -24), (s * x + .2, .5, 24), 'light_gold')
            for i in range(4):
                m.brick(f'n{s}{i}', (s * 11 - 1.3, 0, -19 + i * 12.6 - 1.3), (s * 11 + 1.3, 1.6, -19 + i * 12.6 + 1.3), 'black_stone')
        for i in range(4):
            z = 20 - i * 12 - f * 6
            for s in (-1, 1):
                m.slab(f'c{i}{s}', (0, .35, z - 5), (s * 6.4, .35, z + 1.4), 2.6, .4, (0, 1, 0), 'gold_bright')
                m.slab(f'd{i}{s}', (0, .3, z - 1.6), (s * 6.4, .3, z + 4.8), .8, .3, (0, 1, 0), 'light_gold')
    return frames('there is only forward', 2, build)


@baron
def greed():
    """Corrosion: a hand of shadow that reaches for a coin and never quite gets it. Over whoever has been near him too long. Frames 0 1 2."""
    def build(m, f):
        reach = (0, 1.0, .5)[f]
        x = 5.6 + (0, 1.8, .9)[f]
        ball(m, 'c0', (-7, 5.4, 0), 3.4, 'smoke', 7, 4, .2, 3)
        ball(m, 'c1', (-9.4, 7.4, .6), 2.6, 'smoke', 7, 4, .2, 5)
        m.limb('arm', [(-8, 4.6, 0), (-6 + reach, 7.4, 0), (-3.4 + reach * 1.6, 9, 0)], 2.0, 1.2, 'shadow', 7, n=3)
        m.fist('h', (-3.8 + reach * 1.6, 8.8, 0), (1, .22, 0), (0, -.4, -1), 8.4, 'shadow', (.05, .5, .22)[f], 1.0, nail='gold')
        for j in range(6):
            d = polar(j / 6, 1)
            m.fang(f'd{j}', tuple(V((-8, 4, 0)) + d * 1.6), (d[0] * .3, -1, d[2] * .3), 2.6 + (j % 3), 1.4, 'smoke', parts=2)
        with m.turned(place((x + 3.6, 12.6 + (0, 1.6, .8)[f], 0), z=-12, y=(0, 50, 100)[f])):
            coin(m, 'g', (0, 0, 0), 2.7, .8, 'gold_bright', 'gold')
    return frames('greed', 3, build)
