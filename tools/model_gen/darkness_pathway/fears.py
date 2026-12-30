"""Shelf 'fears': key 7, Your Deepest Fear: what steps out of the dark in front of somebody. Every one is there twice: fear_<id> stands and breathes (4 frames, glide),
and all of them come out of fear_door. A new fear: one more function here, and a line in the table of the ability."""
import math

import numpy as np

import textures  # noqa: F401  (first: the pictures need it)
from common import WOLF, WOLF_RED, crescent, dark_cloth, eye, rays, scatter, scythe
from creature_kit import beast_leg, body, ribs, skull, tail, tufts, wolf_head
from kit import TAU, Thing, V, add, ball, ease, frames, front_to, lathe, lerp, lid, place, polar, pose, shelf, states, through, unit  # noqa: F401

fears = shelf('fears')


def _smoke(m, t, wide, high, n=9, look='shadow_thin'):
    """The dark it stands in: every fear has it round its feet, so nobody takes it for a real one twice."""
    for i in range(n):
        a = i / n + .02 * math.sin(t + i)
        m.ray(f'smoke{i}', polar(a, wide, 0), polar(a + .04, wide * (1.35 + .1 * math.sin(t + i * 2)), high * (.6 + .4 * math.sin(i * 2.3) ** 2)), wide * .5, look, .6, polar(a, 1), parts=3)


@fears
def fear_door():
    """The dark out of which it steps: a black upright mouth in the air that is pushed open from inside. Frames 0 to 6, 3 blocks high; at 3 it is there. Backward it takes it back."""
    def build(m, f):
        o = (.03, .4, .85, 1, .8, .4, .04)[f]
        for i in range(11):
            v = (i + .5) / 11 * 2 - 1
            w = 17 * o * math.sqrt(1 - v * v) + .1
            m.slab(f'v{i}', (-w, 25 + v * 25, 0), (w, 25 + v * 25, 0), 4.7, .5, (0, 0, -1), 'void')
            for s in (-1, 1):
                m.ray(f'r{i}{s}', (s * w * .95, 25 + v * 25, -.2), (s * (w + 5 + 6 * o * abs(math.sin(i * 1.9 + s))), 25 + v * 25 + 3 * math.sin(i * 2), -3 * o), 4.6 * o + .1, 'shadow_edge' if i % 3 else 'horror_dark', .5, parts=2)
    return frames('something steps out of the dark', 7, build)


@fears
def fear_warden():
    """A player whom nothing ever killed: a Warden, as one remembers it: too tall, a heart that beats in its open breast. 3.5 blocks. Frames breathe."""
    def build(m, f):
        t = f / 4 * TAU
        y = .6 * math.sin(t)
        for s in (-1, 1):
            m.brick(f'l{s}', (s * 5.5 - 3.4, 0, -3.4), (s * 5.5 + 3.4, 14, 3.4), 'warden')
            m.brick(f'f{s}', (s * 5.5 - 3.8, 0, -5), (s * 5.5 + 3.8, 2.4, 3.8), 'warden')
        m.brick('b', (-10, 13.6, -5.8), (10, 36 + y, 6), 'warden')
        m.brick('c', (-11, 28, -6.4), (11, 37 + y, 6.4), 'warden')
        m.brick('h', (-3.4, 17, -6.7), (3.4, 27, -5.5), 'void')
        for i in range(4):
            for s in (-1, 1):
                m.slab(f'r{i}{s}', (s * .4, 18.4 + i * 2.6, -7.1), (s * 4.6, 19.4 + i * 2.6, -6.6), .9, .8, (0, 0, -1), 'bone_dark')
        ball(m, 'k', (.6, 22, -6.3), 1.9 + .55 * math.sin(t), 'soul_core', 7, 4)
        with m.turned(place((0, 37 + y, -1.6), x=-5, z=3 * math.sin(t))):
            m.brick('hd', (-8, 0, -5.5), (8, 15, 5.5), 'warden')
            m.brick('mo', (-5.6, 2, -5.8), (5.6, 6.8 + math.sin(t), -5.2), 'void')
            for i in range(5):
                m.fang(f't{i}', (-4.4 + 2.2 * i, 6.8 + math.sin(t), -5.7), (0, -1, 0), 2.4, 1.2, 'bone_dark', parts=1)
            for s in (-1, 1):
                for i in range(3):
                    m.slab(f'a{s}{i}', (s * (8 + i * 3.2), 11 + i * 2.6, 0), (s * (11.4 + i * 3.2), 13.8 + i * 2.6 + .6 * math.sin(t * 2 + s), 0), 5.4 - i, 1.0, (0, 0, -1), 'warden' if i < 2 else 'soul_core')
        for s in (-1, 1):
            sw = 2 * math.sin(t + s)
            m.brick(f'q{s}', (s * 15.4 - 3.8, 30 + y, -4), (s * 15.4 + 3.8, 37 + y, 4), 'warden')
            m.limb(f'u{s}', [(s * 15.4, 34 + y, 0), (s * 17, 20, 1 + sw), (s * 16, 6, -4 + sw)], 4.0, 4.4, 'warden', 7, n=3)
            for i in range(3):
                m.fang(f'n{s}{i}', (s * 16 + (i - 1) * 2.4, 5, -5 + sw), (0, -.7, -.7), 5, 1.8, 'bone_dark')
        _smoke(m, t, 15, 11)
    return frames('a Warden', 4, build)


@fears
def fear_lost_control():
    """A Beyonder: what they would become if they lost control: a body that has gone on growing: too many arms, eyes in the breast, a second mouth. 2.7 blocks. Frames heave."""
    def build(m, f):
        t = f / 4 * TAU
        g = 1 + .035 * math.sin(t)
        rows = []
        for q, (y, rx, rz, x, z) in enumerate(((36, 3, 3, -3, -5), (33, 7, 5.6, -2, -4), (27, 10, 7.6, 0, -1.6), (20, 9.2, 7.8, 1.4, 0), (13, 7, 6.4, .6, 1), (6, 8.6, 7.6, 0, 1), (0, 12, 10, 0, 1))):
            rows.append([V((x - math.sin(a) * rx * (1 + .16 * math.sin(3 * a + q * 2)) * g, y, z - math.cos(a) * rz * (1 + .13 * math.cos(2 * a + q)) * g)) for a in (i / 14 * TAU for i in range(14))])
        m.skin('b', rows, 'flesh', lap=1.07, lap_h=1.07)
        ball(m, 'h', (-4, 39, -7), 4.2, 'skin_dead', 9, 5, tall=1.15)
        m.panel('f', (-4, 38.8, -11.3), (.1, 1, 0), (0, 0, -1), 7, 9, '@mask_hollow')
        ball(m, 'h2', (6, 36, -3), 2.9, 'skin_dead', 8, 5)
        m.panel('f2', (6.4, 36, -6.0), (-.4, 1, 0), (.1, 0, -1), 4.8, 6, '@mask_hollow')
        for i, (x, y, w) in enumerate(((-4, 27, 5), (4.6, 29, 4), (1, 22, 6.4), (-5.4, 20, 3.6), (5.8, 21, 3.2))):
            eye(m, f'e{i}', (x, y, -9.0 + abs(x) * .28), w, .55 + .45 * math.sin(t + i * 1.6), (.4 * math.sin(t + i), 0), h=w * .62, iris='@iris_red', cols=6, lashes=0, brow=.6, rim='flesh_black')
        m.slab('m', (-4, 14.6, -7.4), (5, 13.6, -7.4), 3.4 + .8 * math.sin(t), .8, (0, 0, -1), 'maw')
        for i in range(8):
            m.fang(f't{i}', (-3.6 + 1.15 * i, 15.8 + .4 * math.sin(t), -7.9), (0, -1, -.1), 2.4, 1.1, 'tooth', parts=1)
            m.fang(f'u{i}', (-3.1 + 1.15 * i, 12.4 - .4 * math.sin(t), -7.9), (0, 1, -.1), 1.9, 1.0, 'tooth', parts=1)
        for i in range(7):
            s = -1 if i % 2 else 1
            y = (30, 29, 25, 23, 19, 17, 12)[i]
            el = V((s * (17 + 2 * math.sin(i * 2)), y + 3 * math.sin(i * 1.4 + t * .5), -3))
            ha = el + V((s * 3 * math.cos(i), -10 + 4 * math.sin(i * 2), -9 + 1.6 * math.sin(t + i)))
            m.limb(f'a{i}', [(s * 7.5, y, -1), tuple(el), tuple(ha)], 2.5, 1.2, 'flesh', 7, n=5)
            m.fist(f'k{i}', tuple(ha), unit(ha - el), (0, -.4, -1), 4.0, 'skin_dead', .45 + .2 * math.sin(t + i), 1.2, s, 'nail')
        _smoke(m, t, 13, 9)
    return frames('what they would become', 4, build)


@fears
def fear_cat():
    """Creeper and Phantom: a cat, sitting, as large as a house to them, its eyes two lamps. 3 blocks. Frames: its tail moves."""
    def build(m, f):
        t = f / 4 * TAU
        look = dict(WOLF, fur='cat', skin='nose', tufts=('@tuft',))
        body(m, 'b', [(0, 35, -9.4, 4.6, 5.4), (0, 29, -7.6, 5.4, 6.6), (0, 23, -5, 7, 8), (0, 15, 0, 8.4, 9.6), (0, 8, 4, 10, 8), (0, 5, 8, 8, 5)], 'cat', 12)
        for s in (-1, 1):
            m.limb(f'l{s}', [(s * 4.4, 22, -9), (s * 4.6, 11, -11.6), (s * 4.4, 2.6, -12)], 3.2, 2.2, 'cat', 8, n=3)
            m.brick(f'p{s}', (s * 4.4 - 2.8, 0, -16), (s * 4.4 + 2.8, 3.4, -10), 'cat')
            ball(m, f'q{s}', (s * 9, 6, 3), 6.2, 'cat', 9, 5)
            m.brick(f'r{s}', (s * 9.6 - 2.8, 0, -7), (s * 9.6 + 2.8, 3.2, 1), 'cat')
        ball(m, 'h', (0, 38, -10), 8.2, 'cat', 12, 7, tall=.9)
        m.brick('mz', (-3.6, 32.6, -19.6), (3.6, 37, -14), 'cat')
        m.brick('n', (-1.2, 35.8, -20.1), (1.2, 37.3, -18.6), 'nose')
        m.slab('mo', (-2.6, 33.4, -19.8), (2.6, 33.4, -19.8), .6, .3, (0, 0, -1), 'maw')
        for s in (-1, 1):
            m.panel(f'e{s}', (s * 4.0, 39.6, -17.2), (0, 1, 0), (s * .3, 0, -1), 4.4, 4.0, 'lamp')
            m.panel(f'i{s}', (s * 4.05, 39.6, -17.5), (0, 1, 0), (s * .3, 0, -1), 1.0 + .5 * math.sin(t), 3.6, 'void')
            m.fang(f'a{s}', (s * 5.2, 43.4, -9), (s * .35, 1, -.1), 8.4, 7, 'cat', thick=.5)
            for i in range(3):
                m.slab(f'w{s}{i}', (s * 2.8, 35 - i * .8, -18.6), (s * 13, 36.6 - i * 2.4 + .4 * math.sin(t), -17.4), .3, .3, (0, 0, -1), 'letter')
        m.tube('t', through([(6, 4, 11), (15, 3, 13), (20, 5, 5), (18, 9 + 4 * math.sin(t), -4), (14, 14 + 5 * math.sin(t), -8)], 10), lambda q: 2.4 - .6 * q, 'cat', 7)
        _smoke(m, t, 17, 10)
    return frames('a cat', 4, build)


@fears
def fear_wolf():
    """Skeleton: a wolf that wants its bones, three blocks long, one bone between its teeth already. Frames growl."""
    def build(m, f):
        t = f / 4 * TAU
        y = .5 * math.sin(t)
        spine = [(0, 25 + y, -14, 5, 7), (0, 23 + y, -8, 6.4, 8.4), (0, 22, 0, 5.8, 7.6), (0, 21.6, 9, 5.2, 6.6), (0, 21, 16, 4.4, 5.4)]
        body(m, 'b', spine, 'fur', 11)
        m.limb('n', [(0, 25 + y, -11), (0, 27 + y, -21)], 6.2, 4.8, 'fur', 9, n=2)
        wolf_head(m, 'h', (0, 27 + y, -25), 1.35, WOLF_RED, 26 + 5 * math.sin(t), 1.0, 'slit', .1, (6, 0, 0), seed=5)
        m.limb('bo', [(-9, 20.6 + y, -36), (9, 20.2 + y, -36)], 1.1, 1.1, 'bone', 6, n=2)
        for s in (-1, 1):
            for q in (-1, 1):
                m.stud(f'bk{s}{q}', (s * 9.6, 20.4 + y + q * 1.0, -36), 1.3, 'bone')
        for i, (x, z) in enumerate(((-4.6, -12), (4.6, -12), (-4.4, 14), (4.4, 14))):
            beast_leg(m, f'l{i}', (x, 21, z), (x * 1.2, 0, z + (-3 if i < 2 else 3)), 1.2, WOLF_RED, i < 2)
        tail(m, 'q', [(0, 23, 17), (0, 21, 24), (0, 14 + 2 * math.sin(t), 31)], 3.0, WOLF_RED)
        from creature_kit import along_places
        tufts(m, 'u', along_places(spine, 7, 3, .8), 7, 3, WOLF_RED['tufts'], .5, (0, .25, 1))
        _smoke(m, t, 15, 9)
    return frames('a wolf', 4, build)


@fears
def fear_armadillo():
    """Spider: an armadillo, larger than any, plates like shields, very calm. 2 blocks high. Frames breathe."""
    def build(m, f):
        t = f / 4 * TAU
        for i in range(9):
            a = i / 8
            z = -13 + 26 * a
            r = 7 + 11 * math.sin(math.pi * (.12 + .78 * a))
            y = 8 + .3 * math.sin(t)
            pts = [V((-math.cos(b) * r, y + math.sin(b) * r * 1.12, z)) for b in np.linspace(-.12, math.pi + .12, 9)]
            for q in range(8):
                n = unit((pts[q] + pts[q + 1]) / 2 - V((0, y - 2, z - (a - .5) * 14)))
                m.slab(f'p{i}{q}', pts[q], pts[q + 1], 4.4, 1.9, n, 'armadillo', ext=.4)
        body(m, 'b', [(0, 11, -14, 5, 6), (0, 12, 0, 12, 10), (0, 11, 13, 6, 7)], 'skin_shade', 10)
        m.limb('h', [(0, 12, -14), (0, 9, -20), (0, 6.6, -27)], 4.4, 1.6, 'armadillo', 9, n=4)
        m.stud('n', (0, 6.8, -28), 1.1, 'nose')
        for s in (-1, 1):
            m.fang(f'a{s}', (s * 2.6, 14.6, -17), (s * .5, 1, .1), 6.4, 3.2, 'armadillo', thick=.5)
            m.stud(f'e{s}', (s * 3.4, 10.4, -20.4), .9, 'crimson_light')
            for z in (-9, 9):
                m.limb(f'l{s}{z}', [(s * 8, 9, z), (s * 9, 2, z - 1)], 2.8, 2.2, 'skin_shade', 7, n=1)
                for i in range(3):
                    m.fang(f'c{s}{z}{i}', (s * 9 + (i - 1) * 1.6, 1.4, z - 2.4), (0, -.3, -1), 4, 1.4, 'nail', parts=1)
        m.limb('t', [(0, 9, 15), (0, 5, 22), (3, 2, 30)], 3.2, .6, 'armadillo', 7, n=4)
        _smoke(m, t, 17, 8)
    return frames('an armadillo', 4, build)


@fears
def fear_water():
    """Enderman, Blaze and Strider: a wall of water, three blocks high, that leans toward them and doesn't fall yet. Frames run."""
    def build(m, f):
        t = f / 4 * TAU
        for i in range(8):
            x0, x1 = -28 + i * 7, -21 + i * 7
            rows = [(30, 14), (44, 6), (50, -6), (45, -13), (32, -9), (16, -6), (0, -8)]
            g = [[V((x, y + 1.6 * math.sin(t + x * .22), z + 1.6 * math.sin(t + x * .16 + y * .12))) for x in (x0, x1)] for y, z in rows]
            for q in range(6):
                a, b = (g[q][0] + g[q][1]) / 2, (g[q + 1][0] + g[q + 1][1]) / 2
                up = unit(a - b)
                n = unit(np.cross(up, (1, 0, 0)))
                n = -n if (q >= 2 and n[2] > 0) or (q < 2 and n[1] < 0) else n
                m.panel(f'w{i}{q}', tuple((a + b) / 2), up, n, 7.3, float(np.linalg.norm(a - b)) * 1.08, 'sea' if q % 3 else 'sea_thin', 'sea')
            m.ray(f'd{i}', g[3][0], g[3][0] + V((0, -8 - 4 * math.sin(t + i * 1.9), -4)), 3.2, 'sea_thin', .8, (0, 0, 1), parts=2)
            m.stud(f'f{i}', tuple(g[2][0] + V((0, 1, 0))), 1.9, 'mist_pale')
        for i in range(8):
            q = (f / 4 + i * .37) % 1
            m.stud(f'p{i}', (-24 + 7 * i, 46 - 42 * q * q, -15 - 7 * q), 1.2 * math.sin(math.pi * q) + .05, 'sea')
        _smoke(m, t, 24, 7)
    return frames('a wall of water', 4, build)


@fears
def fear_piglin():
    """Piglin: a zombified piglin that carries its own old face in its hands and holds it out. As big as a person. Frames shake."""
    def build(m, f):
        t = f / 4 * TAU
        j = pose('stands', elbow_l=(6.4, 17.6, -2), hand_l=(3.4, 17.6, -8.4), elbow_r=(-6.4, 17.6, -2), hand_r=(-3.4, 17.6, -8.4))
        m.doll('d', j, 'zombie', 'leather', None, 1.0, segs=7)
        m.brick('h', (-5, 24.4, -4.4), (5, 32.4, 3.6), 'zombie')
        m.brick('n', (-2, 26, -5.6), (2, 29, -4.2), 'zombie')
        for s in (-1, 1):
            m.brick(f't{s}', (s * 2.6 - .5, 25.6, -5.4), (s * 2.6 + .5, 27.6, -4.2), 'tooth')
            m.stud(f'e{s}', (s * 2.8, 30, -4.5), .7, 'void')
        m.brick('ea', (4.8, 26, -1.6), (6.2, 31, 1.8), 'zombie')
        m.brick('sk', (-5.1, 28.6, -4.5), (-1.4, 32.5, 1), 'bone')
        with m.turned(place((0, 19.6 + .4 * math.sin(t), -9.6), x=-14 + 3 * math.sin(t))):
            m.brick('f', (-4.6, -3.8, -.5), (4.6, 3.8, .3), 'piglin')
            m.brick('fn', (-2, -2.4, -1.6), (2, .6, -.4), 'piglin')
            for s in (-1, 1):
                m.brick(f'ft{s}', (s * 2.7 - .5, -2.6, -1.3), (s * 2.7 + .5, -.6, -.4), 'tooth')
                m.stud(f'fe{s}', (s * 2.7, 1.6, -.6), .75, 'crimson_light')
                m.ray(f'fr{s}', (s * 3, -3.6, 0), (s * 3.4, -8 - math.sin(t), .6), 1.6, 'maw', .4, parts=2)
            m.brick('fg', (-3.4, 4.0, -.4), (3.4, 5.4, .2), 'dusk')
        _smoke(m, t, 9, 9)
    return frames('a piglin with its own face', 4, build)


@fears
def fear_ravager():
    """Villager, Pillager and their like: a Ravager with its head down, its breath in clouds. 2.3 blocks high. Frames stamp."""
    def build(m, f):
        t = f / 4 * TAU
        m.brick('b', (-9, 15, -8), (9, 34, 12), 'fur')
        m.brick('b2', (-8, 14, 10), (8, 30, 26), 'fur')
        m.brick('s', (-9.6, 26, -4), (9.6, 34.8, 10), 'leather')
        for i in range(4):
            x, z = (-1 if i % 2 else 1) * 7, (-3, -3, 21, 21)[i]
            up = 3.2 * max(0, math.sin(t)) if i == 0 else 0
            m.brick(f'l{i}', (x - 3.6, up, z - 3.6), (x + 3.6, 17 + up * .3, z + 3.6), 'fur')
            m.brick(f'k{i}', (x - 3.9, up, z - 5), (x + 3.9, 3.2 + up, z + 3.8), 'stone_dark')
        with m.turned(place((0, 27, -9), x=-18 + 4 * math.sin(t))):
            m.brick('n', (-5, -6, -6), (5, 5, 3), 'fur')
            m.brick('h', (-8, -9, -21), (8, 8, -5), 'skin_shade')
            m.brick('r', (-3, -3.6, -25), (3, 4, -20), 'skin_shade')
            m.brick('m', (-7.4, -12.6 - math.sin(t), -20.6), (7.4, -9.2 - math.sin(t), -6), 'skin_shade')
            for s in (-1, 1):
                m.tube(f'o{s}', through([(s * 7, 4, -13), (s * 14, 5, -15), (s * 17, 11, -20), (s * 15, 15, -25)], 6), lambda q: 2.6 * (1 - q) + .3, 'bone', 7)
                m.panel(f'e{s}', (s * 5.4, 3.4, -21.2), (0, 1, 0), (0, 0, -1), 3, 1.8, 'crimson_light')
                m.fang(f'g{s}', (s * 5, -9.6, -20.4), (0, 1, -.1), 4.6, 2.2, 'tooth')
                for i in range(3):
                    q = (f / 4 + i / 3) % 1
                    ball(m, f'q{s}{i}', (s * (2 + 5 * q), -5 - 3 * q, -26 - 14 * q), 1 + 4 * q * (1 - q) * 3, 'mist', 6, 4)
        _smoke(m, t, 17, 8)
    return frames('a Ravager', 4, build)


@fears
def fear_witch():
    """Ravager: a witch who stands over it with an outstretched finger and gives it orders. Frames point."""
    def build(m, f):
        t = f / 4 * TAU
        a = 2 * math.sin(t)
        j = pose('casts', hand_r=(-3.6, 25.6 + a * .5, -10.4), elbow_r=(-6.4, 22.4, -4), hand_l=(5.4, 14, -5), elbow_l=(6.6, 17.6, -.4))
        m.doll('d', j, 'gown', 'skin_shade', 'skin_shade', 1.0, coat='robe', hat='gown', segs=7)
        m.fang('p', (-3.6, 25.6 + a * .5, -10.4), (.05, .05, -1), 5, 1.2, 'nail')
        m.fang('n', (0, 27.4, -3.2), (0, -.3, -1), 4.4, 2.0, 'skin_shade')
        m.stud('w', (.7, 27.3, -5.6), .5, 'rot')
        for s in (-1, 1):
            m.stud(f'e{s}', (s * 1.4, 29.2, -3.5), .6, 'lamp')
        lathe(m, 'v', [(.7, 18), (.7, 16.4), (2.0, 15), (2.2, 13.2), (1.6, 12)], 'glass', 8, cx=5.4, cz=-6.4)
        m.stud('l', (5.4, 13.6, -6.4), 1.5, 'rot')
        for i in range(4):
            q = (f / 4 + i / 4) % 1
            m.stud(f'b{i}', (5.4 + math.sin(i * 2), 18 + 9 * q, -6.4), .7 * math.sin(math.pi * q) + .04, 'rot')
        _smoke(m, t, 10, 9)
    return frames('a witch gives orders', 4, build)


@fears
def fear_sun():
    """Zombie, Drowned and Husk: the sun itself, low over them, far too near. 3 blocks. Frames burn."""
    def build(m, f):
        t = f / 4 * TAU
        c = V((0, 30, 0))
        m.brick('s', tuple(c - V((15, 15, 3))), tuple(c + V((15, 15, 3))), 'sun_light')
        m.brick('t', tuple(c - V((12, 12, 4))), tuple(c + V((12, 12, 4))), 'white_light')
        for i in range(16):
            a = i / 16 * TAU
            d = V((math.cos(a), math.sin(a), 0))
            k = 1 / max(abs(d[0]), abs(d[1]))
            m.ray(f'r{i}', c + d * 15 * k, c + d * (24 * k ** .4 + 6 * math.sin(t + i * 2.2)), 5.4, 'sun_light' if i % 2 else 'dusk', 1.4, parts=3)
        for q in range(2):
            m.loop(f'l{q}', tuple(c + V((0, 0, .5))), 27 + 6 * q + math.sin(t + q), 1.2, 'sun_thin', deep=.6, segs=28)
        m.panel('g', tuple(c + V((0, 0, 4))), (0, 1, 0), (0, 0, -1), 110, 110, '@lamp_glow', '@lamp_glow')
        _smoke(m, t, 14, 8)
    return frames('the sun', 4, build)


@fears
def fear_silence():
    """Warden: silence: a tall smooth bell of nothing that comes down over it, a finger on lips that aren't there. 3 blocks. Frames sink a little."""
    def build(m, f):
        t = f / 4 * TAU
        y = 1.2 * math.sin(t)
        rows = [(1.5, 50 + y), (9, 47 + y), (15, 40 + y), (18, 28 + y), (20, 14 + y), (23, 4 + y)]
        m.skin('b', [[polar(i / 18, r, h) for i in range(18)] for r, h in rows], 'mist_thick', back='shadow_thin', lap=1.04, lap_h=1.04)
        m.fist('h', (0, 20 + y, -21), (0, 1, 0), (0, 0, 1), 10, 'skin_pale', .85, .8, 1, 'nail')
        m.limb('i', [(1.6, 27 + y, -22), (1.8, 33 + y, -22.4), (1.7, 38.6 + y, -21.6)], 1.25, .95, 'skin_pale', 7, n=3)
        m.limb('a', [(0, 6 + y, -21), (0, 20 + y, -21)], 2.2, 2.4, 'shroud', 8, n=2)
        for s in (-1, 1):
            m.slab(f'l{s}', (s * .2, 35.6 + y, -20.0), (s * 6.4, 35.2 + y, -18.8), 1.2, .8, (0, 0, -1), 'lips')
        for i in range(3):
            q = (i + f / 4) / 3
            m.ring_of(f'r{i}', (0, 2 + 44 * (1 - q), 0), 24 - 7 * (1 - q), .5, .6 * math.sin(math.pi * q) + .05, 'mist_pale', 26)
    return frames('silence', 4, build)


@fears
def fear_goddess():
    """Wither and Ender Dragon: you, as you will look at Sequence 0: the gown, the veil, the crown of iron, the scythe, the moon behind the head. 3 blocks, only a silhouette. Frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        with m.turned(place((0, 0, 0), size=1.55)):
            rows = [((0, 24, 0), 1.8, 1.6), ((0, 22.4, 0), 4.6, 2.4), ((0, 17, -.4), 3.2, 2.4), ((0, 12, 0), 4.2, 3.4), ((0, 6, .8), 7, 6), ((0, 0, 2), 11.5, 10)]
            m.skin('g', [[V(c) + V((-math.sin(a) * rx * (1 + .12 * (i % 2)), 0, -math.cos(a) * rz * (1 + .12 * (i % 2)))) for i, a in enumerate(q / 16 * TAU for q in range(16))] for c, rx, rz in rows], 'gown', lap=1.05, lap_h=1.05)
            ball(m, 'h', (0, 28, -.2), 3.3, 'shadow', 9, 5, tall=1.1)
            m.skin('v', [[V((0, y, 0)) + V((math.sin(a) * r, 0, -math.cos(a) * r)) for a in np.linspace(-3.0, 3.0, 13)] for y, r in ((31.8, 2.4), (30, 4.0), (25, 5.0), (19, 6.4), (13, 7.6 + .4 * math.sin(t)))], 'veil', closed=False, back='veil', lap=1.05)
            for i in range(7):
                m.fang(f'c{i}', tuple(polar(i / 7, 3.4, 31)), polar(i / 7, .25, 1), 4.4 if i % 2 == 0 else 2.8, 1.2, 'iron', parts=2)
            m.ring_of('cr', (0, 31, 0), 3.5, .8, 1.0, 'iron', 14)
            for s in (-1, 1):
                m.limb(f'a{s}', [(s * 4.4, 21.6, 0), (s * 8.4, 17, -1.4), (s * 9.4, 20 + .4 * math.sin(t), -6)], 1.7, 1.0, 'fur', 7, n=4)
            scythe(m, 's', (-9.4, 20 + .4 * math.sin(t), -6.6), way=(-.06, 1, -.05), k=.62, sway=t)
            crescent(m, 'm', (0, 30, 5), 13, 8, 'crimson_glow', 'crimson_light', 1, up=(0, 1, 0), span=.66, n=18)
        _smoke(m, t, 19, 12)
    return frames('you, as you will be', 4, build)


@fears
def fear_own_corpse():
    """Everybody else: themselves, dead: a grey likeness on its feet with closed eyes and hanging arms, water running out of its sleeves. As big as a person, frames sway."""
    def build(m, f):
        t = f / 4 * TAU
        with m.turned(place((0, 0, 0), z=3 * math.sin(t))):
            m.doll('d', pose('hangs'), 'skin_dead', 'shroud', None, 1.0, segs=7)
            m.panel('f', (0, 27.6, -5.5), (0, 1, .12), (0, -.1, -1), 6.4, 8, '@fear_mirror')
            for s in (-1, 1):
                for i in range(3):
                    q = (f / 4 + i / 3 + .2 * s) % 1
                    m.stud(f'd{s}{i}', (s * 5.1, 11.6 - 11 * q * q, .4), .55 * math.sin(math.pi * q) + .06, 'water')
        m.flat('p', '@puddle', 26, .1)
        _smoke(m, t, 9, 8)
    return frames('themselves, dead', 4, build)


@fears
def fear_seen_through():
    """Somebody stands still, looks at it for two seconds, and sees through it: it cracks like a picture and falls to dust. Frames 0 to 6, 2 blocks high."""
    def build(m, f):
        t = f / 6
        rnd = np.random.RandomState(13)
        for i in range(7):
            for q in range(5):
                if (abs(q - 2) + (i > 4)) > 2:
                    continue
                c = V(((q - 2) * 4.4, 4 + i * 5, 0))
                d = V(((q - 2) * 4 * t, -c[1] * t * t * (.5 + .6 * rnd.rand()), -9 * t * rnd.rand()))
                k = 1 - .86 * t
                with m.turned(place(tuple(c + d), x=40 * t * (rnd.rand() * 2 - 1), z=40 * t * (rnd.rand() * 2 - 1))):
                    m.brick(f's{i}{q}', (-2.2 * k, -2.5 * k, -.5), (2.2 * k, 2.5 * k, .5), 'shadow' if (i + q) % 3 else 'horror_dark')
        g = math.sin(math.pi * min(1, .1 + t))
        rays(m, 'r', (0, 19, 1), 12, 2, 8 + 16 * t, 1.5 * g + .03, 'letter', seed=2)
    return frames('they see through it', 7, build)
