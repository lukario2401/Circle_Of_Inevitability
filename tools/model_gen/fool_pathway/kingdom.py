"""Shelf 'kingdom': key 6 from Sequence 1 on. The Curtain, and the palace of rooms and doors behind it."""
import math

import numpy as np

import textures  # noqa: F401
from common import drape, drops, emblem, eye, fire, fog_skin, lamp, outline_of_lie, rays, scatter, shards, small_eye, smoke, smooth_face, splash, velvet
from kit import LOOKS, TAU, Thing, V, add, ball, ease, frames, front_to, lathe, lerp, lid, looks, place, polar, pose, shelf, states, through, unit  # noqa: F401

kingdom = shelf('kingdom')


# ------------------------------------------------------------------ the Curtain

@kingdom
def curtain_falls():
    """The Curtain comes down all round you like a shadow: black velvet, 4 blocks wide and 6 high (widen it to 24). Frame 0 up .. 9 on the ground; then curtain. Backwards it rises."""
    def build(m, f):
        velvet(m, 'v', 32, 96, 30, fall=.06 + .94 * ease(0, 1, f / 9), wave=.07, phase=f / 24, folds=10, rows=5)
    return frames('the Curtain falls', 10, build)


@kingdom
def curtain():
    """The Curtain while it hangs: heavy black velvet with folds that breathe, a violet hem. The same size. Frames breathe."""
    def build(m, f):
        velvet(m, 'v', 32, 96, 30, wave=.07, phase=f / 8, folds=10, rows=5)
    return frames('the Curtain', 8, build)


@kingdom
def curtain_wall():
    """One length of the Curtain, 3 blocks wide and 5 high, for a wall of any size or shape: put them side by side. The front looks inward. Frames breathe."""
    def build(m, f):
        drape(m, 'd', -24.6, 24.6, 0, 80, folds=4, deep=2.2, phase=f / 8, cols=16, rows=5)
    return frames('a length of velvet', 8, build)


@kingdom
def curtain_top():
    """What closes it above: velvet drawn together to a rose in the middle, 4 blocks wide (widen it). 6 blocks over the ground. Frames breathe."""
    def build(m, f):
        t = f / 8
        rows = []
        for r, y in ((32.5, 96), (22, 101 + .8 * math.sin(t * TAU)), (11, 105), (2.4, 104)):
            rows.append([V((-math.sin(a) * r * (1 + .04 * math.sin(a * 10 + t * TAU)), y + 1.0 * math.cos(a * 10), -math.cos(a) * r * (1 + .04 * math.sin(a * 10 + t * TAU)))) for a in (i / 30 * TAU for i in range(30))])
        m.skin('t', rows, '@curtain', back='@curtain', lap=1.03, lap_h=1.03)
        for i in range(8):
            m.leaf(f'p{i}', tuple(polar(i / 8, .8, 103.6)), tuple(polar(i / 8 + .05, 5.4, 100.5)), 4.2, (0, -1, 0), 'mysteries', bend=.8)
        m.stud('k', (0, 102.6, 0), 1.8, 'gold_dark')
    return frames('the Curtain above', 8, build)


@kingdom
def curtain_stops():
    """Whoever wants out or in: the velvet swallows them for a moment and gives them back, a bulge with a hand's print in it. On the Curtain, front to whoever pushes, 1.5 blocks. Frames 0 to 8."""
    def build(m, f):
        t = f / 8
        k = math.sin(math.pi * min(1, .06 + t * .9))
        n = 8
        grid = []
        for q in range(n + 1):
            v = q / n * 2 - 1
            grid.append([V((-u * 12, -v * 12, 1 + 6 * k * math.exp(-((u * 1.3) ** 2 + (v * 1.3) ** 2) * 1.6) + .5 * math.sin(u * 9))) for u in np.linspace(-1, 1, n + 1)])
        m.skin('b', grid, '@curtain', closed=False, back='@curtain', lap=1.04, lap_h=1.04)
        for i in range(3):
            m.loop(f'r{i}', (0, 0, 0), 3 + (9 + 3 * i) * t, .8 * (1.06 - t), 'mysteries_light', deep=.4, segs=20)
    return frames('nobody gets out', 9, build)


@kingdom
def curtain_opens():
    """It parts for you: two wings of velvet drawn aside, 3 blocks wide and 4 high, darkness behind them. Frames 0 to 8; hold frame 8."""
    def build(m, f):
        t = ease(0, 1, f / 8)
        for s in (-1, 1):
            drape(m, f'd{s}', s * 25, s * lerp(.4, 17, t), 0, 64, z=0, folds=lerp(2.5, 3.5, t), deep=lerp(1.4, 2.4, t), cols=10, rows=5, phase=.2 * t)
        m.panel('v', (0, 32, 3), (0, 1, 0), (0, 0, -1), 34, 64, 'void')
        m.limb('r', [(-26, 65, 0), (26, 65, 0)], .9, .9, 'gold_dark', 6, n=2)
    return frames('the Curtain parts', 9, build)


@kingdom
@looks('g')
def eye_behind():
    """Inside it every enemy closes an eye every 6 seconds: high up in the velvet an enormous gray eye looks in and shuts. 3 blocks wide, front inward. Frames 0 to 9: it opens, looks, shuts."""
    def build(m, f):
        t = f / 9
        o = math.sin(math.pi * min(1, .04 + t * .92)) ** .6
        eye(m, 'e', (0, 0, 0), 44, max(.05, o), (.5 * math.sin(t * 5), -.4), iris='@iris_gray')
    return frames('something looks in', 10, build)


# ------------------------------------------------------------------ the palace

@kingdom
def palace_wall():
    """A wall of the palace, 4 blocks wide and 5 high: dark panels, a window that looks at gray fog, a frieze with the nine signs worn away. The front looks into the room. Put them side by side."""
    m = Thing('a wall of the palace')
    m.panel('w', (0, 40, 0), (0, 1, 0), (0, 0, -1), 64, 80, 'velvet', 'fog_deep', 1.0, 'black_edge')
    m.brick('b', (-32, 0, -1.8), (32, 7, 0), 'black_edge')
    m.brick('d', (-32, 29, -1.4), (32, 31.4, 0), 'gold_dark')
    m.brick('t', (-32, 72, -2.6), (32, 80, 0), 'black_edge')
    m.brick('u', (-32, 70.4, -3), (32, 72, 0), 'gold_dark')
    for i in range(4):
        x = (i - 1.5) * 16
        m.brick(f'p{i}', (x - 6, 10, -1.3), (x + 6, 26, 0), 'black')
        m.loop(f'l{i}', (x, 18, -1.5), 5.4, .7, 'gold_dark', deep=.4, segs=4)
    m.panel('g', (0, 51, -.8), (0, 1, 0), (0, 0, -1), 17, 32, '@hall_window')
    for s in (-1, 1):
        m.brick(f'f{s}', (s * 9.4 - 1.1, 34, -2.4), (s * 9.4 + 1.1, 67, 0), 'gold_dark')
        drape(m, f'c{s}', s * 17, s * lerp(9, 10, .5), 33, 69, z=-3, folds=2, deep=.9, look='@curtain', cols=5, rows=3, gather=.1)
    m.brick('fs', (-12, 32.4, -3.2), (12, 34.4, 0), 'gold_dark')
    m.brick('ft', (-13, 67, -3.4), (13, 69.4, 0), 'gold_dark')
    return m


@kingdom
def palace_column():
    """A column of the palace, 5 blocks high: black stone, gold where its foot and head are, fog running down it. Frames: the fog runs."""
    def build(m, f):
        t = f / 6
        lathe(m, 'c', [(5.0, 72), (5.6, 40), (6.2, 8)], 'black_edge', 12)
        for i, (y, r, h) in enumerate(((2, 9, 4), (5.4, 7.8, 2.6), (8, 6.8, 2), (72, 6.4, 2.4), (75, 8, 3.2), (78.4, 9.6, 3.2))):
            m.ring_of(f'r{i}', (0, y, 0), r - 1, h, 2.0, 'gold_dark' if i in (2, 3) else 'black', 12)
        for i in range(8):
            q = (t + i / 8) % 1
            k = math.sin(math.pi * q) + .04
            m.slab(f'f{i}', polar(i * .381, 6.6, 70 - 62 * q), polar(i * .381 + .02, 7, 60 - 58 * q), 2.6 * k, .6 * k, polar(i * .381, 1), 'fog_thin')
    return frames('a column of the palace', 6, build)


@kingdom
def palace_arch():
    """An arch between two rooms, 4 blocks wide and 5 high, a closed eye of stone as its keystone."""
    m = Thing('an arch of the palace')
    for s in (-1, 1):
        m.brick(f'p{s}', (min(s * 25, s * 32), 0, -4), (max(s * 25, s * 32), 48, 4), 'black_edge')
        m.brick(f'q{s}', (min(s * 24, s * 33), 45, -5), (max(s * 24, s * 33), 49, 5), 'gold_dark')
        m.brick(f'f{s}', (min(s * 24, s * 33), 0, -5), (max(s * 24, s * 33), 5, 5), 'black')
    m.arch('a', [V((math.cos(a) * 28.5, 48 + math.sin(a) * 27, 0)) for a in np.linspace(0, math.pi, 13)], 7, 8, 'black_edge')
    m.arch('b', [V((math.cos(a) * 24.4, 48 + math.sin(a) * 23, -.6)) for a in np.linspace(0, math.pi, 13)], 1.2, 8.6, 'gold_dark')
    m.ray('k', (0, 81, -1), (0, 69, -1), 12, 'black', 10, parts=2)
    m.arch('e', [V((math.cos(a) * 4.4, 76 - math.sin(a) * 2, -6.4)) for a in np.linspace(.1, math.pi - .1, 7)], .9, .8, 'gold')
    return m


@kingdom
def palace_floor():
    """The floor of a room, 4 blocks wide: black and gray tiles, fog in their joints. Lay them side by side."""
    m = Thing('the floor of the palace')
    for i in range(4):
        for q in range(4):
            x, z = -32 + 16 * i, -32 + 16 * q
            m.brick(f't{i}{q}', (x + .4, 0, z + .4), (x + 15.6, 1.2, z + 15.6), 'black_edge' if (i + q) % 2 else 'stone_dark')
    m.brick('u', (-32, -.4, -32), (32, .5, 32), 'fog_dark')
    return m


@kingdom
@looks('g')
def palace_light():
    """What lights a room there: a ring of nine small flames of gray light with nothing under it, 2 blocks wide, turning. 4 blocks over the floor. Frames turn."""
    def build(m, f):
        t = f / 8
        m.ring_of('r', (0, 0, 0), 14, .7, .7, 'gold_dark', 24)
        for i in range(9):
            p = polar(i / 9 + t / 9, 14, 0)
            m.ray(f'f{i}', p + V((0, .4, 0)), p + V((0, 5.4 + .8 * math.sin(i * 2 + t * TAU), 0)), 2.2, 'fog_light', 1.2, polar(i / 9 + t / 9, 1), parts=3)
            ball(m, f'h{i}', tuple(p + V((0, 2.4, 0))), 2.6, 'white_halo', 7, 4)
        for i in range(3):
            a = i / 3 + t / 9
            m.slab(f'c{i}', polar(a, 14, 0), (0, 24, 0), .4, .4, polar(a + .25, 1), 'gold_dark')
    return frames('nine lights', 8, build)


@kingdom
def throne():
    """The high seat in your room: black, tall, gray fog round its foot, an open eye without a pupil in its back. 2 blocks wide, 4 high. Frames: the fog moves."""
    def build(m, f):
        t = f / 8
        m.brick('b', (-14, 0, -11), (14, 3, 12), 'black')
        m.brick('c', (-12, 3, -9), (12, 5, 11), 'black_edge')
        m.brick('s', (-9, 5, -7), (9, 12, 9), 'black')
        m.brick('k', (-8, 12, -7), (8, 13.4, 6), 'velvet')
        m.slab('r', (0, 12, 7), (0, 50, 10), 17, 2.4, (0, .1, -1), 'black')
        m.slab('v', (0, 15, 5.6), (0, 38, 7.4), 12, 1.0, (0, .1, -1), 'velvet')
        for s in (-1, 1):
            m.brick(f'a{s}', (min(s * 8, s * 11), 12, -7), (max(s * 8, s * 11), 20, 8), 'black_edge')
            ball(m, f'n{s}', (s * 9.5, 20.6, -6.4), 2.0, 'gold_dark', 8, 5)
            m.ray(f'h{s}', (s * 8.4, 46, 9.6), (s * 11, 64, 11), 4.6, 'black_edge', 2.0, parts=3)
            m.slab(f'e{s}', (s * 8.9, 13, 6), (s * 8.9, 50, 8.9), 1.0, 1.6, (0, .1, -1), 'gold_dark')
        m.ray('p', (0, 48, 10), (0, 70, 11.6), 10, 'black_edge', 2.2, parts=4)
        with m.turned(place((0, 0, 0), x=5, about=(0, 43, 7.6))):
            emblem(m, 'o', (0, 44, 6.4), 6.2, 'lit', 0, signs=False)
        for i in range(12):
            q = i / 12
            ball(m, f'f{i}', tuple(polar(q + .02 * math.sin(t * TAU + i), 16 + 2 * math.sin(i * 2 + t * TAU), 1.4)), 4.2 + math.sin(i * 1.7), 'fog_veil', 7, 4, .1, i, tall=.6)
    return frames('the high seat', 8, build)


# ------------------------------------------------------------------ the doors

W, H = 22, 40


def _shadow(m):
    """What every door throws but the right one."""
    m.ray('sh', (0, .12, -1), (0, .12, -46), W + 9, 'black_veil', .1, (0, 1, 0), parts=2, tip=.86) if False else m.slab('sh', (0, .12, -2), (5, .12, -44), W + 8, .1, (0, 1, 0), 'black_veil')


def _frame(m, look='wood_dark', trim='gold_dark', h=H, w=W):
    for s in (-1, 1):
        m.brick(f'fr{s}', (min(s * w / 2, s * (w / 2 + 3.4)), 0, -2), (max(s * w / 2, s * (w / 2 + 3.4)), h + 3, 3), look)
        m.brick(f'fg{s}', (min(s * (w / 2 + .6), s * (w / 2 + 1.6)), 1, -2.5), (max(s * (w / 2 + .6), s * (w / 2 + 1.6)), h + 1, -1.8), trim)
    m.brick('fro', (-w / 2 - 4.6, h, -2.6), (w / 2 + 4.6, h + 4.4, 3.4), look)
    m.brick('frg', (-w / 2 - 1, h + 1.6, -3.1), (w / 2 + 1, h + 2.6, -2.4), trim)
    m.brick('frs', (-w / 2 - 3.4, 0, -3.4), (w / 2 + 3.4, .9, 3.4), look)


def _leaf(m, o, look, w=W, h=H, back=None, knob='brass', inside='void', boards=True):
    """The leaf, hinged at its left (+X) side; o: 0 shut .. 1 wide open, inward."""
    m.panel('in', (0, h / 2 + .4, 2.6), (0, 1, 0), (0, 0, -1), w, h, inside)
    with m.turned(place((0, 0, 0), y=-96 * o, about=(w / 2, 0, .6))):
        m.panel('l', (0, h / 2 + .5, .6), (0, 1, 0), (0, 0, -1), w - .4, h - .4, look, back or look, 1.8, 'wood_dark')
        if boards:
            for i, (y0, y1) in enumerate(((3, 15), (18, 36))):
                for s in (-1, 1):
                    m.loop(f'p{i}{s}', (s * w * .23, (y0 + y1) / 2 * h / 40, -.6), 1, 1, 'gold_dark', deep=.4, segs=4) if False else m.brick(f'p{i}{s}', (s * w * .23 - w * .17, y0 * h / 40, -.8), (s * w * .23 + w * .17, y1 * h / 40, -.2), look if isinstance(look, str) and not look.startswith('@') else 'wood_dark')
        if knob:
            ball(m, 'k', (-w * .38, h * .46, -1.6), 1.3, knob, 7, 5)
            ball(m, 'kb', (-w * .38, h * .46, 2.8), 1.3, knob, 7, 5)


def _door(says, build, n=9):
    return frames(says, n, build)


@kingdom
def door_wet():
    """The door that is wet: it leads to the middle of the sea. Dark wood with weed on it, water running out under it; open, the sea stands in it. Frame 0 shut .. 8 open."""
    def build(m, f):
        o = f / 8
        _frame(m, 'wood', 'bronze')
        _leaf(m, o, '@door_boards', inside='@sea_top', knob='rust', boards=False)
        _shadow(m)
        for i in range(6):
            x = -9 + 3.6 * i
            m.slab(f'w{i}', (x, H - 2, -2.4), (x + .8 * math.sin(i), H - 9 - 4 * (i % 3), -2.6), 1.2, .3, (0, 0, -1), 'leaf')
        m.disc('p', (0, .16, -8 - 6 * o), 8 + 9 * o, 'water', (0, 1, 0), 14)
        for i in range(9):
            y = (i * 13 + f * 5) % 34
            m.stud(f'd{i}', (-10 + 2.5 * i, H - 4 - y, -2.6), .6, 'water_thin')
        for i in range(6):
            m.slab(f'j{i}', (-9 + 3.6 * i, 1 + 14 * o, 0), (-9 + 3.6 * i, .5, -6 - 10 * o), 3.0, .6, (0, .4, -1), 'water_thin')
    return _door('the wet door', build)


@kingdom
def door_low():
    """The low door: hardly a block high, one has to stoop. It leads back into the same room. Frame 0 shut .. 8 open."""
    def build(m, f):
        _frame(m, 'wood_dark', 'iron', h=22, w=20)
        _leaf(m, f / 8, 'wood', w=20, h=22, inside='velvet')
        _shadow(m)
        for i in range(3):                                             # itself again, smaller and smaller
            k = .72 ** (i + 1)
            for s in (-1, 1):
                m.slab(f'a{i}{s}', (s * 10 * k, 22 * k, 2.4 - .3 * i), (s * 10 * k, .6, 2.4 - .3 * i), 1.4 * k, .3, (0, 0, -1), 'wood_dark')
            m.slab(f't{i}', (-10.6 * k, 22 * k, 2.4 - .3 * i), (10.6 * k, 22 * k, 2.4 - .3 * i), 1.6 * k, .3, (0, 0, -1), 'wood_dark')
    return _door('the low door', build)


@kingdom
def door_warm():
    """The warm door: iron, red round its edges, the air before it trembles. A room full of fire. Frame 0 shut .. 8 open."""
    def build(m, f):
        o = f / 8
        t = f / 4
        _frame(m, 'iron_edge', 'ember')
        _leaf(m, o, 'iron', inside='flame', knob='rust')
        _shadow(m)
        for s in (-1, 1):
            m.slab(f'g{s}', (s * W / 2, 1, -2.2), (s * W / 2, H, -2.2), .9, .4, (0, 0, -1), 'flame_core')
        for i in range(9):
            x = -9 + 2.25 * i
            h = (3 + 3 * abs(math.sin(i * 2 + t * TAU))) * (1 + 3 * o)
            m.ray(f'f{i}', (x, .6, -1 - 3 * o), (x + math.sin(i + t * TAU), h, -3 - 8 * o), 3.0, 'flame' if i % 3 else 'flame_core', .8, parts=3)
        for i in range(5):
            m.stud(f's{i}', (-8 + 4 * i, 8 + (i * 11 + f * 6) % 30, -4 - 5 * o), .7, 'ember')
    return _door('the warm door', build)


@kingdom
def door_glass():
    """The door of glass: whoever opens it meets themselves. One sees a likeness standing behind it, with its hand raised. Frame 0 shut .. 8 open."""
    def build(m, f):
        o = f / 8
        _frame(m, 'silver', 'white_light')
        m.panel('in', (0, H / 2 + .4, 3), (0, 1, 0), (0, 0, -1), W, H, 'fog_deep')
        with m.turned(place((0, 0, 1.4 - 9 * ease(.4, 1, o)), size=1.0)):
            j = pose('casts')
            m.doll('d', j, 'fog', 'fog_dark', 'fog_pale', k=.86)
        with m.turned(place((0, 0, 0), y=-96 * o, about=(W / 2, 0, -1.2))):
            m.panel('l', (0, H / 2 + .5, -1.2), (0, 1, 0), (0, 0, -1), W - .4, H - .4, 'glass', 'glass', .7, 'white_light')
            ball(m, 'k', (-W * .38, H * .46, -2.4), 1.2, 'silver', 7, 5)
        _shadow(m)
    return _door('the door of glass', build)


@kingdom
def door_ajar():
    """The door that is ajar: it was already open a hand's breadth when you came. Behind it is the moment you came in: gray light, a clock without hands. Frame 0 ajar .. 8 open."""
    def build(m, f):
        o = .14 + .86 * f / 8
        _frame(m, 'wood_dark', 'silver')
        _leaf(m, o, 'wood_dark', inside='fog_light', knob='silver')
        _shadow(m)
        m.panel('c', (0, 27, 2.2), (0, 1, 0), (0, 0, -1), 13, 13, '@clock_blank')
        m.ray('l', (0, .2, 0), (-9 + 6 * o, .2, -30), 2 + 16 * o, 'fog_thin', .1, (0, 1, 0), parts=2)
    return _door('the door that is ajar', build)


@kingdom
def door_silent():
    """The silent door: padded with leather and studs, no keyhole, no sound when it moves. A room in which nothing works. Frame 0 shut .. 8 open."""
    def build(m, f):
        _frame(m, 'leather', 'brass')
        m.panel('in', (0, H / 2 + .4, 2.6), (0, 1, 0), (0, 0, -1), W, H, 'void')
        with m.turned(place((0, 0, 0), y=-96 * f / 8, about=(W / 2, 0, .6))):
            m.panel('l', (0, H / 2 + .5, .6), (0, 1, 0), (0, 0, -1), W - .4, H - .4, 'leather', 'leather', 1.8, 'leather')
            for r in range(5):
                for c in range(3):
                    ball(m, f'q{r}{c}', (-7 + 7 * c, 5 + 7.6 * r, -.4), 3.6, 'leather', 4, 3, tall=1.0) if False else m.star(f'q{r}{c}', (-7 + 7 * c, 5 + 7.6 * r, -.5), 4.6, 'leather', 4, w=5.6, thick=.8, short=1.0)
            for r in range(4):
                for c in range(2):
                    m.stud(f's{r}{c}', (-3.5 + 7 * c, 8.8 + 7.6 * r, -1.2), .8, 'brass')
        _shadow(m)
    return _door('the silent door', build)


@kingdom
def door_painted():
    """The painted door: only a picture of a door on the wall, a bit too flat, its shadow painted too. Frame n: 0 whole .. 8 the paint has run down it. It closes an eye."""
    def build(m, f):
        o = f / 8
        m.panel('w', (0, H / 2 + 2, 1.2), (0, 1, 0), (0, 0, -1), W + 8, H + 5, '@door_painted', 'stone_dark', .6, 'stone_dark')
        _shadow(m)
        for i in range(11):
            x = -12 + 2.4 * i
            y0 = 40 - 9 * (i * 5 % 7) / 3
            long = (6 + 5 * (i * 3 % 5)) * o + .3
            m.slab(f'r{i}', (x, y0, .5), (x, max(1, y0 - long * 1.6), .4), 1.1 + .4 * (i % 2), .4, (0, 0, -1), ('wood', 'wood_dark', 'yellow_dark')[i % 3])
            m.stud(f'd{i}', (x, max(1, y0 - long * 1.6), .3), .9, ('wood', 'wood_dark', 'yellow_dark')[i % 3])
    return _door('the painted door', build)


@kingdom
def door_right():
    """The right one: old, plain, yellow light in its keyhole. It is the only one that throws no shadow. Behind it your room, and you. Frame 0 shut .. 8 open."""
    def build(m, f):
        o = f / 8
        _frame(m, 'black_edge', 'yellow')
        _leaf(m, o, 'black', inside='fog_dark', knob='yellow')
        with m.turned(place((0, 0, 0), y=-96 * o, about=(W / 2, 0, .6))):
            m.disc('kh', (-W * .38, H * .46 - 3.6, -.9), .6, 'yellow_light', segs=6)
            m.slab('ks', (-W * .38, H * .46 - 4, -.9), (-W * .38, H * .46 - 5.4, -.9), .7, .2, (0, 0, -1), 'yellow_light')
        m.slab('t', (0, 34, 2.0), (0, 8, 2.0), 7, .4, (0, 0, -1), 'black')
        m.star('e', (0, 29, 1.6), 1.6, 'yellow_light', 4, w=.6, thick=.3)
    return _door('the right door', build)


@kingdom
def door_breaks():
    """Whoever breaks one open with force gets everything behind it at once: water, fire, glass and splinters burst out of the frame to the front. 3 blocks. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        z = 1.05 - ease(.75, 1, t)
        rnd = np.random.RandomState(7)
        q = ease(0, 1, t) ** .7
        _frame(m, 'wood_dark')
        m.panel('in', (0, H / 2 + .4, 2.6), (0, 1, 0), (0, 0, -1), W, H, 'white_light' if t < .3 else ('flame' if t < .55 else 'void'))
        for i in range(34):
            p0 = V(((rnd.rand() - .5) * W, 3 + 36 * rnd.rand(), 0))
            d = V(((rnd.rand() - .5) * 34, (rnd.rand() - .3) * 20, -14 - 44 * rnd.rand()))
            p = p0 + d * q - V((0, 20 * q * q, 0))
            p[1] = max(.6, p[1])
            u = unit(rnd.rand(3) - .5)
            u = unit(u * math.cos(q * 1.4) + np.cross(u, (.1, 1, .2)) * math.sin(q * 1.4))
            l = ('wood_dark', 'glass', 'ember', 'water_thin', 'wood')[i % 5]
            s = (3.4 if i % 5 in (0, 4) else 2.4) * z
            m.slab(f's{i}', p + u * s, p - u * s, 2.2 * z, .8 * z, np.cross(u, (.2, 1, .3)), l)
        w = math.exp(-((t - .12) / .16) ** 2) + .02
        rays(m, 'k', (0, 20, -4), 14, 6, 14 + 30 * t, 4.0 * w, 'white_light', seed=2)
    return states('everything behind it at once', 10, build)


@kingdom
def doors_change():
    """They change their places every time: a door sinks into the floor in fog, and another is there. Over any door, 2 blocks wide. Frames 0 to 8, it is changed at frame 4."""
    def build(m, f):
        t = f / 8
        o = math.sin(math.pi * min(1, .05 + t * .92))
        for i in range(16):
            x = (i % 4 - 1.5) * 9
            y = (i // 4) * 12 + 5 + 6 * t
            ball(m, f'f{i}', (x + 3 * math.sin(i + t * 5), y, -5 + 2 * math.cos(i * 2)), 1.0 + 8.0 * o, 'fog_pale' if i % 3 else 'fog', 7, 4, .1, i)
    return frames('another door', 9, build)


@kingdom
@looks('d')
def likeness_steps():
    """A likeness steps out of the door of glass and strikes first: a gray copy of a person in splinters of glass, a step and a blow to the front. In true size. Frames 0 to 8, the blow at frame 5."""
    def build(m, f):
        t = f / 8
        s = ease(0, .5, t)
        b = ease(.4, .66, t)
        j = pose('walks', hand_r=(-3 - 2 * (1 - b), 14 + 9 * b, -2 - 10 * b), elbow_r=(-6.4, 18 + 2 * b, 2 - 5 * b), knee_l=(2, 6.4, -4 * s), foot_l=(2, .9, -5 * s))
        with m.turned(place((0, 0, 8 - 12 * s))):
            m.doll('d', j, 'fog', 'fog_dark', 'fog_pale')
            for i in range(14):
                a = i * .381
                r = 7 + 9 * t
                p = polar(a, r, 3 + (i * 7) % 29 - 6 * t * t)
                u = unit(V((math.sin(i), math.cos(i * 1.7), .4)))
                z = 1.05 - ease(.7, 1, t)
                m.ray(f'g{i}', p - u * 1.6 * z, p + u * 2.4 * z, 2.2 * z, 'glass', .4 * z, polar(a, 1), parts=2)
    return frames('your likeness strikes first', 9, build)


@kingdom
@looks('g')
def not_found():
    """Two minutes are over: gray steps of light lead out of the room up into nothing, to the front, 3 blocks. Frame n: n of 8 are there."""
    def build(m, f):
        for i in range(8):
            on = i < f
            k = 1 if on else .06
            m.brick(f's{i}', (-10 * k - .05, 2 + 4 * i, -8 - 6 * i), (10 * k + .05, 2 + 4 * i + 1.6 * k, -8 - 6 * i + 6 * k), 'fog_light')
    return states('outside again', 9, build)
