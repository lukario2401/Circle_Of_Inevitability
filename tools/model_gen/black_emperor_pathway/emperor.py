"""Shelf 'emperor': key 7 at Sequence 0. In the end black pyramids, a throne and a crown."""
import math

import numpy as np

import emblems as em
from common import arrow_line, clumps, ground_cracks, ground_ring, shards
from kit import TAU, V, Thing, add, ball, ease, frames, front_to, lathe, lerp, lid, place, polar, shelf, states, unit
from signs import crack_line, gold_crack

emperor = shelf('emperor')


# ------------------------------------------------------------------ Distort the World: six things about it

@emperor
def world_ways():
    """Distort the World, every way: a signpost whose arms all point to him. Frames 0 they still point everywhere, 1 to him (its front)."""
    def build(m, f):
        m.limb('p', [(0, 0, 0), (0, 40, 0)], 1.3, 1.1, 'wood', 8, n=2)
        for i, y in enumerate((0, 1.6)):
            lathe(m, f'f{i}', [(3.6 - i, y + 1.6), (4 - i, y)], 'black_stone', 10)
        for i in range(6):
            y = 13 + i * 4.4
            a = (i * 137 % 360 - 180, (i - 2.5) * 9)[f]
            with m.turned(place((0, y, 0), y=a, z=(-1) ** i * 3)):       # an arm that points to -Z
                m.brick(f'a{i}', (-.5, -1.6, -14), (.5, 1.6, 3), 'wood_light')
                m.brick(f'r{i}', (-.7, -.25, -13), (.7, .25, 1.6), 'gold_dark')
                for q in range(4):
                    m.brick(f'h{i}{q}', (-.5, -2.6 + q * .65, -14.7 - q * .8), (.5, 2.6 - q * .65, -13.9 - q * .8), 'wood_light')
                m.brick(f'e{i}', (-.62, 1.2, -14), (.62, 1.75, 3), 'gold')
        m.crown('c', (0, 40, 0), 3.4, 6.4, spikes=7, sides=8)
    return frames('all ways lead to him', 2, build)


@emperor
def world_artifacts():
    """Distort the World, sealed artifacts: a ring under a crown and lock and key; it answers nobody but him. Frames 0 open, 1 locked."""
    def build(m, f):
        c = V((0, 15, 0))
        m.ring_of('ring', tuple(c), 6.4, 1.6, 2.6, 'silver', 20, (0, 0, 1))
        ball(m, 'gem', (0, 22.6, 0), 2.7, 'ember', 7, 4)
        for s in (-1, 1):
            m.ray(f'cl{s}', (s * 3.0, 20.6, 0), (s * 1.8, 25.2, 0), 1.4, 'gold', 1.6, parts=3)
        k = (.15, 1)[f]
        for i in range(2):                                               # chains that close round it
            s = 1 - 2 * i
            pts = [c + V((s * (13 - 3.6 * k), 9 - 2 * k, -2.4)), c + V((s * 4.6 * (2 - k), 1.4, -3.2)), c + V((-s * (13 - 9 * (1 - k)) * k + s * 8 * (1 - k), -9 + 2 * k, -2.4))]
            m.chain(f'c{i}', pts, 1.5, .55, 'iron', 9)
        with m.turned(place((0, 12 + 3 * (1 - k), -4.4))):
            m.brick('lk', (-3.2, -3, -1.1), (3.2, 2.4, 1.1), 'gold')
            m.limb('sh', [(2, 2, 0), (2, 4.6 + 1.6 * (1 - k), 0), (0, 6 + 1.6 * (1 - k), 0), (-2, 4.6 + 1.6 * (1 - k), 0), (-2, 2 + 2.4 * (1 - k), 0)], .6, .6, 'silver_dark', 6, n=7)
            m.badge('lc', '@ink_crown', (0, -.2, -1.2), 4.2, .5)
        lathe(m, 'f', [(5.4, 5.2), (7, 3.6), (7.4, 0)], 'black_stone', 12)
        lid(m, 'ft', (0, 5.2, 0), 5.4, 'velvet', segs=12)
        m.ring_of('fr', (0, 1.2, 0), 7.4, .9, .6, 'gold', 18)
    return frames('they answer nobody but him', 2, build)


@emperor
def world_sight():
    """Distort the World, sight: an eye that looks at where he was two seconds ago. Frames 0 1: its pupil lags behind."""
    def build(m, f):
        s = (1, -1)[f]
        c = V((0, 12, 0))
        for i in range(12):                                              # the white, almond shaped
            x0, x1 = 12 - 2 * i, 10 - 2 * i
            h = 6.4 * (1 - (max(abs(x0), abs(x1)) / 13.4) ** 2)
            m.brick(f'w{i}', (x1, 12 - h, -.6 - h * .16), (x0, 12 + h, .6), 'paper')
        for up in (-1, 1):
            pts = [c + V((x, up * 6.9 * (1 - (x / 13.6) ** 2), -.9)) for x in np.linspace(13.4, -13.4, 13)]
            for i in range(12):
                m.slab(f'l{up}{i}', pts[i], pts[i + 1], 1.5, 2.4, (0, 0, -1), 'gold', ext=.15)
        for q, (x, look, dark) in enumerate(((3.6 * s, 'gold_dark', 'ink'), (-3.6 * s, 'light_silver', 'silver_dark'))):
            z = -2.0 - q * -.3
            for i in range(8):
                y0, y1 = -4 + i, -3 + i
                half = math.sqrt(16 - min(abs(y0), abs(y1)) ** 2)
                m.brick(f'i{q}{i}', (x - half, 12 + y0, z), (x + half, 12 + y1, z + .5), look)
            m.brick(f'p{q}', (x - 1.4, 12 - 2.4, z - .3), (x + 1.4, 12 + 2.4, z + .1), dark)
        for i in range(7):
            x = (i - 3) * 3.6
            m.ray(f'r{i}', c + V((x, 7.2 * (1 - (x / 13.6) ** 2) + .8, 0)), c + V((x * 1.35, 12 - abs(i - 3) * .9, 0)), 1.4, 'gold_bright', .5)
    return frames('they see where he was', 2, build)


@emperor
def world_standins():
    """Distort the World, stand-ins: paper figures that keep changing places. Frames 0 1 2 go round."""
    def build(m, f):
        for i in range(4):
            a = i / 4 + f / 12
            p = polar(a, 10, 0)
            hop = 2.2 * math.sin(math.pi * ((f + i) % 3) / 2)
            look = ('paper', 'black_edge', 'paper', 'gold_bright')[i]
            with m.turned(place((p[0], 2 + hop, p[2]), y=20 * (i - 1.5))):
                for n, x0, x1, y0, y1 in (('b', -2.4, 2.4, 5, 11), ('l', .3, 2.3, 0, 5.2), ('r', -2.3, -.3, 0, 5.2), ('h', -2, 2, 11.8, 16), ('n', -.7, .7, 11, 12), ('a', -5.4, 5.4, 8.6, 10.6)):
                    m.brick(f'{n}{i}', (x0, y0, -.2), (x1, y1, .2), look)
                m.brick(f'e{i}', (-1.2, 13.6, -.32), (1.2, 14.2, -.1), 'ink' if i != 1 else 'ember')
        for i in range(4):
            pts = [polar(i / 4 + .05 + f / 12 + j * .032, 10, .5) for j in range(5)]
            arrow_line(m, f'a{i}', pts, 1.0, 'gold', 2.6, normal=(0, 1, 0), n=5)
        ground_ring(m, 'o', 14, .9, 'light_gold', 32, .3, .3, .35)
    return frames('they keep changing places', 3, build)


@emperor
def world_hidden():
    """Distort the World, whatever is hidden: a buried chest comes up out of the ground. Frames 0 1 2."""
    def build(m, f):
        k = (.12, .6, 1.0)[f]
        y = -8 + 12 * k
        m.brick('h', (-10, -.2, -9), (10, .3, 9), 'black_rough')
        for i in range(14):
            a = i / 14
            r = 11.5 + (i % 3)
            with m.turned(place(tuple(polar(a, r * (.86 + .14 * k), .6 + 1.4 * k)), y=-a * 360, x=-24 * k - 6, z=(i % 3 - 1) * 10)):
                m.brick(f'c{i}', (-3, -1, -2.4), (3, 1, 2.4), 'earth')
        with m.turned(place((0, y, 0), z=5 * (1 - k))):
            m.brick('box', (-7, 0, -4.6), (7, 6.4, 4.6), 'wood')
            for x in (-6.2, 0, 6.2):
                m.brick(f'b{x}', (x - .8, -.1, -4.9), (x + .8, 6.5, 4.9), 'iron')
            m.brick('in', (-6.2, 6.2, -3.9), (6.2, 6.6, 3.9), 'light_gold')
            with m.turned(place((0, 6.4, 4.4), x=70 * max(0, k - .55) / .45)):
                for i in range(3):
                    m.brick(f'l{i}', (-7, i * 1.0, -9 + i * .9), (7, 1.0 + i * 1.0, .2 - i * .9), 'wood')
                    for x in (-6.2, 0, 6.2):
                        m.brick(f'lb{i}{x}', (x - .8, i * 1.0, -9.3 + i * .9), (x + .8, 1.1 + i * 1.0, .4 - i * .9), 'iron')
                m.badge('lc', '@gold_eye', (0, 1.0, -9.5), 3.6, .5)
        for i in range(7):
            x = (i - 3) * 1.9
            m.ray(f'r{i}', (x, y + 6.4, 0), (x * 1.8, y + 6.6 + 15 * max(0, k - .5) * (1 + .2 * (i % 2)), -1), 1.8, 'light_gold', .4)
    return frames('whatever is hidden comes up', 3, build)


@emperor
def world_faith():
    """Distort the World, faith: two hands that pray, and the light that should go up bends over to him. Frames 0 1."""
    def build(m, f):
        for s in (-1, 1):
            m.fist(f'h{s}', (s * 2.4, 5, 0), (-s * .1, 1, 0), (-s, .1, 0), 11, 'silver', .04, spread=.2, right=s, nail=None, deep=.2)
            m.limb(f'a{s}', [(s * 2.5, 5.4, 0), (s * 4.6, 1.8, .6), (s * 7, 0, 1)], 1.9, 2.7, 'dove_shade', 7, n=3)
        for i in range(7):
            w = (i - 3) * .9
            bend = 1 + .15 * (f if i % 2 else 1 - f)
            pts = [V((w, 16.5, 0)), V((w * 1.2, 22 + abs(w), 0)), V((w - 5 * bend, 25.6 - w * .9, -1)), V((-14 * bend, 23 - w * 1.4, -2))]
            m.limb(f'l{i}', pts, .55, .3, 'light_gold' if i % 2 else 'light', 5, n=8)
        m.badge('c', '@gold_crown', (-19, 22.6, -2), 8, 1.2)
    return frames('prayers that arrive at him', 2, build)


# ------------------------------------------------------------------ One Rule for Everyone, Out of All Order

@emperor
def one_rule():
    """One Rule for Everyone: the crown from which a line runs to every enemy (one_rule_line). Frames 0 1 2 turn. Over the first one."""
    def build(m, f):
        a = f * 14
        with m.turned(place((0, 0, 0), y=a)):
            m.crown('c', (0, 7, 0), 5.4, 9.6, spikes=9, sides=12)
        for i in range(12):
            q = i / 12
            m.ray(f'r{i}', polar(q, 7.4, 8), polar(q, 13 + 2.4 * math.sin(f * TAU / 3 + i), 7), 1.4, 'light_gold' if i % 2 else 'gold', .5, (0, 1, 0), parts=3)
        m.ring_of('o', (0, 8, 0), 8.2, .8, .8, 'gold', 26)
        m.ring_of('p', (0, 5.6, 0), 10.4, .5, .4, 'light_gold', 26)
    return frames('one rule for everyone', 3, build)


@emperor
def one_rule_line():
    """One block of the line between them, along Z: three ruled threads. Stretch or repeat it."""
    m = Thing('one block of a ruled line')
    for i, (y, w, look) in enumerate(((6.6, .35, 'light_gold'), (8, .8, 'gold'), (9.4, .35, 'light_gold'))):
        m.brick(f'l{i}', (-w / 2, y - w / 2, -8), (w / 2, y + w / 2, 8), look)
    for z in (-4, 4):
        m.brick(f't{z}', (-.25, 6.6, z - .2), (.25, 9.4, z + .2), 'gold_dark')
    return m


@emperor
def all_order_out():
    """Out of All Order: a wave of tiles, lines and broken tablets that runs out from him. 12 blocks wide at its last frame; scale it for more. Frames 0 to 3."""
    def build(m, f):
        k = (.12, .42, .75, 1.0)[f]
        rnd = np.random.RandomState(37)
        for i in range(66):
            a, d = i * .381966, rnd.rand(4) - .5
            r = 12 + 80 * k * (.72 + .36 * rnd.rand())
            y = 3 + 30 * math.sin(math.pi * min(1, k * .8 + .12)) * rnd.rand()
            with m.turned(place(tuple(polar(a, r, y)), x=d[0] * 420 * k, y=d[1] * 420 * k - a * 360, z=d[2] * 420 * k)):
                if i % 11 == 0:
                    m.brick(f't{i}', (-4.6, -6.4, -1.2), (4.6, 6.4, 1.2), 'ruled_stone')
                else:
                    m.tile(f't{i}', (0, 0, 0), 5 + 3.4 * rnd.rand(), face='@tile_red' if i % 5 == 0 else '@tile_wrong', rear='@tile_right', thick=1)
        for q in range(5):                                               # the ruled lines, no longer straight
            r = (14 + 84 * k) * (1 - .15 * q)
            n = 30
            pt = lambda i: polar(i / n, r + 7 * k * math.sin(i / n * TAU * (5 + q) + q), 1.6 + 5 * k * abs(math.sin(i / n * TAU * (3 + q) + q)))
            for i in range(n):
                m.slab(f'l{q}{i}', pt(i), pt(i + .9), 2.4 - .35 * q, .9, (0, 1, 0), 'light_gold' if q % 2 else 'gold', ext=0)
        ground_cracks(m, 'g', 12, 26 + 70 * k, 5, 'black_stone', 9, y=.6, depth=.9)
        for i in range(9):
            a = i / 9
            m.ray(f'p{i}', polar(a, 6, 0), polar(a, 6 + 10 * k, (22, 58, 40, 14)[f]), 9, 'black_iron', .4, polar(a, 1), parts=4)
    return frames('out of all order', 4, build)


# ------------------------------------------------------------------ Order Hell and False Law Heaven

def _pair(name):
    def build():
        m = Thing('two laws that contradict each other, and a loophole between them')
        for s, side, look in ((1, 'l', 'gold'), (-1, 'r', 'silver')):
            with m.turned(place((s * 13.4, 0, 0), y=s * 12, z=-s * 2)):
                m.brick(f'b{s}', (-10, 2, -1.8), (10, 34, 1.8), 'black_stone', {'north': (f'@{name}_{side}', 0, 0, 1, 1), 'south': (f'@{name}_{side}', 0, 0, 1, 1)})
                m.brick(f'f{s}', (-11.4, 0, -3.2), (11.4, 2.4, 3.2), 'black_edge')
                m.brick(f'g{s}', (-11.7, 1.8, -3.5), (11.7, 2.7, 3.5), look)
                for e in (-1, 1):
                    m.brick(f'e{s}{e}', (e * 10.2 - .6, 2, -2.2), (e * 10.2 + .6, 34.4, 2.2), look)
                m.brick(f't{s}', (-10.8, 34, -2.2), (10.8, 35.2, 2.2), look)
                for i in range(3):
                    m.brick(f'c{s}{i}', (-8.6 + i * 2.6, 35.2 + i * 1.4, -1.8), (8.6 - i * 2.6, 36.6 + i * 1.4, 1.8), 'black_stone')
                m.stud(f'k{s}', (0, 40.4, 0), 1.8, look)
        gold_crack(m, 'c', (0, 19, -1.4), 33, 2.2, 7)
        return m
    return build


for _name, _left, _right in em.PAIRS:
    add(emperor, _name, _pair(_name), f'Two laws of Order Hell and the loophole between them: "{" ".join(_left).capitalize()}" and "{" ".join(_right).capitalize()}".')


def _gate(m, stone, trim, light, roof):
    """The gate of the place that is hell for his enemies and heaven for his friends: 6 blocks high."""
    for s in (-1, 1):
        for q, (x, r, h) in enumerate(((27, 4.4, 74), (37, 3.2, 58))):
            lathe(m, f'p{s}{q}', [(r * .86, h), (r, h * .5), (r * .94, 6)], stone, 10, cx=s * x)
            for y, k in ((0, 1.5), (3, 1.3), (h, 1.3), (h + 2.4, 1.6)):
                lathe(m, f'pr{s}{q}{y}', [(r * k, y + 3), (r * k, y)], trim if k == 1.3 else stone, 10, cx=s * x)
                lid(m, f'pl{s}{q}{y}', (s * x, y + 3, 0), r * k, trim if k == 1.3 else stone, segs=10)
            for i in range(5):
                m.ring_of(f'pg{s}{q}{i}', (s * x, 14 + i * h * .16, 0), r * 1.03, .7, .5, trim, 14)
    m.brick('b0', (-43, 79, -5), (43, 84, 5), stone)
    m.brick('b1', (-45, 84, -6), (45, 86.4, 6), trim)
    for i in range(5):                                                   # a gable
        m.brick(f'g{i}', (-38 + i * 7.6, 86.4 + i * 3.6, -4), (38 - i * 7.6, 90 + i * 3.6, 4), roof)
        for s in (-1, 1):
            m.brick(f'gg{i}{s}', (s * (38 - i * 7.6) - 1.4, 86.4 + i * 3.6, -4.6), (s * (38 - i * 7.6) + 1.4, 90.8 + i * 3.6, 4.6), trim)
    for i in range(3):
        m.brick(f's{i}', (-46 + i * 3, i * 0 - 0 + (0 if i == 0 else i * 1.6 - .0), -14 + i * 4), (46 - i * 3, 1.6 + i * 1.6, 14 - i * 4), stone if i != 1 else trim)
    for i in range(11):                                                  # ruled lines hang in it
        x = (i - 5) * 4.2
        m.slab(f'l{i}', (x, 79, 0), (x, 8 + (i * 7) % 5 * 5, 0), .7 if i % 2 else 1.2, .5, (0, 0, -1), light)


@emperor
def order_hell():
    """Order Hell: the gate of the place, for those the law is made for. Black stone, chains, scales that both hang low, dark red light. 6 blocks high."""
    m = Thing('Order Hell')
    _gate(m, 'black_stone', 'gold_dark', 'light_red', 'black_iron')
    m.badge('e', '@red_eye', (0, 93, -4.8), 17, 2)
    for s in (-1, 1):
        m.chain(f'c{s}', [(s * 26, 78, -6), (s * 16, 60, -8), (s * 7, 66, -7), (0, 78, -6)], 2.4, .9, 'iron', 16)
        lathe(m, f'sc{s}', [(6, 40), (5, 37.6), (2, 36)], 'gold_dark', 12, cx=s * 14, cz=-6)
        lid(m, f'sl{s}', (s * 14, 39, -6), 5.4, 'black_iron', segs=12)
        for i in range(3):
            p = polar(i / 3 + .1, 5.6, 40)
            m.thread(f'st{s}{i}', [p + (s * 14, 0, -6), (s * 14, 62, -7)], .5, 'iron')
        for i in range(4):
            m.fang(f'f{s}{i}', (s * (20 + i * 6), 86, -5), (s * .1, 1, 0), 9 - i, 3, 'black_iron', parts=2)
    m.slab('beam', (15, 63, -7), (-15, 63, -7), 1.6, 1.6, (0, 0, -1), 'gold_dark')
    m.crown('cr', (0, 104, 0), 7, 13, spikes=9)
    ground_cracks(m, 'g', 9, 62, 5, 'ember', 4, y=.5, depth=.7)
    clumps(m, 's', [((x * 9.0, 8, 4 + abs(x)), 7) for x in (-4, -2, 0, 2, 4)], 'smoke', 4, tall=.6)
    return m


@emperor
def false_heaven():
    """False Law Heaven: the same gate for his friends. White stone and bright gold, roses, doves on the gable, light. 6 blocks high."""
    m = Thing('False Law Heaven')
    _gate(m, 'paper', 'gold_bright', 'light_gold', 'dove')
    m.badge('e', '@gold_crown', (0, 93, -4.8), 17, 2)
    for i in range(16):
        a = (i + .5) / 16 * math.pi
        d = V((math.cos(a), math.sin(a), 0))
        m.ray(f'h{i}', V((0, 88, 7)) + d * 26, V((0, 88, 7)) + d * (40 + 7 * (i % 2)), 4, 'light', .7, parts=3)
    for s in (-1, 1):
        for q, (x, h) in enumerate(((27, 72), (37, 56))):                # roses that climb the pillars
            pts = [V((s * x + math.sin(j * 1.25 + q) * 5.4, 4 + j * h / 9, -math.cos(j * 1.25 + q) * 5.4)) for j in range(9)]
            m.limb(f'v{s}{q}', pts, .9, .5, 'stem', 5, n=16)
            for j in range(1, 9, 2):
                d = unit(pts[j] - (s * x, pts[j][1], 0))
                look = ('petal_white', 'petal_red', 'petal_pink')[(j + q) % 3]
                for t in range(5):
                    b = t / 5 * TAU
                    side = np.cross(d, (0, 1, 0))
                    e = side * math.cos(b) + V((0, 1, 0)) * math.sin(b)
                    m.slab(f'r{s}{q}{j}{t}', pts[j] + d * 1.6 + e * 3, pts[j] + d * 1.2 + e * .3, 2.4, .5, d, look)
                m.stud(f'rh{s}{q}{j}', tuple(pts[j] + d * 1.7), .9, 'gold_bright')
        c = V((s * 24, 98 - 4, 0))                                       # a dove on each side
        ball(m, f'd{s}', tuple(c + (0, 1, 0)), 3.2, 'dove', 7, 4, tall=.9)
        ball(m, f'dh{s}', tuple(c + (-s * 2.2, 4.6, 0)), 1.9, 'dove', 7, 4)
        m.fang(f'db{s}', tuple(c + (-s * 3.8, 4.6, 0)), (-s, -.1, 0), 1.8, 1, 'orange', parts=1)
        m.ray(f'dt{s}', c + V((s * 2, 1, 0)), c + V((s * 9, 0, 0)), 3, 'dove_shade', 1.2)
    ground_ring(m, 'o', 56, 2, 'light_gold', 40, .5, .5, .3)
    return m


# ------------------------------------------------------------------ the nine mausoleums

def _pyramid(m, k, spent=False):
    """The black step pyramid, 15 blocks wide. k: how much of it stands (0..1), laid from below, stone by stone."""
    steps, W, H = 6, 120, 19
    rnd = np.random.RandomState(2)
    stone = 'black_stone'
    done = k * steps
    for i in range(steps):
        half, y = W - i * 18, i * H
        g = min(1.0, max(0.0, done - i))
        if g <= 0:
            break
        if g >= 1:
            for s in (-1, 1):                                            # the front is open in the middle of the two lowest steps
                if i < 2:
                    m.brick(f'a{i}{s}', tuple(sorted_lo((s * 15, y, -half), (s * half, y + H, half))), tuple(sorted_hi((s * 15, y, -half), (s * half, y + H, half))), stone)
                else:
                    m.brick(f'a{i}{s}', tuple(sorted_lo((0, y, -half), (s * half, y + H, half))), tuple(sorted_hi((0, y, -half), (s * half, y + H, half))), stone)
            if i < 2:
                m.brick(f'ab{i}', (-15, y, -half + 40), (15, y + H, half), 'black_rough')
            for s in (-1, 1):                                            # a course of gold and a ruled band on every step
                m.brick(f'g{i}x{s}', (s * half - 1.2, y + H - 2.4, -half - 1.2), (s * half + 1.2, y + H + .4, half + 1.2), 'gold')
                m.brick(f'r{i}x{s}', (s * half - .7, y + 5, -half + 5), (s * half + .7, y + 12, half - 5), 'ruled_stone')
                for q in ((-1, 1) if i < 2 else (0,)):
                    x0, x1 = (q * 15, q * half) if q else (-half, half)
                    x0, x1 = min(x0, x1), max(x0, x1)
                    if s < 0:
                        m.brick(f'g{i}z{s}{q}', (x0, y + H - 2.4, s * half - 1.2), (x1, y + H + .4, s * half + 1.2), 'gold')
                        m.brick(f'r{i}z{s}{q}', (x0 + 3, y + 5, s * half - .7), (x1 - 5, y + 12, s * half + .7), 'ruled_stone')
                if s > 0:
                    m.brick(f'g{i}zb', (-half, y + H - 2.4, half - 1.2), (half, y + H + .4, half + 1.2), 'gold')
                    m.brick(f'r{i}zb', (-half + 5, y + 5, half - .7), (half - 5, y + 12, half + .7), 'ruled_stone')
        else:                                                            # the course that is being laid
            n = max(4, int(half * 2 / 22))
            for a in range(4):
                for j in range(n):
                    if (a * n + j) / (4 * n) > g:
                        continue
                    x = -half + (j + .5) * half * 2 / n
                    w = half / n * .94
                    with m.turned(place((0, 0, 0), y=a * 90)):
                        if a == 0 and i < 2 and abs(x) < 16:
                            continue
                        lift = 14 * rnd.rand() if (a * n + j + 1) / (4 * n) > g else 0
                        m.brick(f'l{i}{a}{j}', (x - w, y + lift, -half), (x + w, y + H * .96 + lift, -half + 18), stone if (j + a) % 3 else 'black_edge')
            for q in range(4):                                           # a scaffold
                a = q / 4 + .125
                p = polar(a, half * 1.28, 0)
                m.slab(f's{i}{q}', p + (0, y + H + 26, 0), p + (0, 0, 0), 2.6, 2.6, (0, 0, -1), 'wood')
                r = polar(a + .25, half * 1.28, 0)
                m.slab(f'sc{i}{q}', p + (0, y + H + 10, 0), r + (0, y + H + 10, 0), 2.2, 2.2, (0, 1, 0), 'wood')
    if k >= .34:                                                         # the door
        for s in (-1, 1):
            m.brick(f'd{s}', (s * 17 - 3, 0, -W - 4), (s * 17 + 3, 40, -W + 8), 'black_edge')
            m.brick(f'dg{s}', (s * 17 - 3.8, 34, -W - 5), (s * 17 + 3.8, 37, -W + 9), 'gold')
        m.brick('dl', (-24, 40, -W - 6), (24, 47, -W + 18), 'black_edge')
        m.brick('dlg', (-25, 47, -W - 7), (25, 49.6, -W + 19), 'gold')
        m.badge('dc', '@gold_crown', (0, 57, -W - 1), 20, 2.6)
        m.brick('in', (-15, 0, -W + 34), (15, 38, -W + 38), 'shadow')
        for i in range(4):
            m.brick(f'st{i}', (-19 + i, 0, -W - 20 + i * 5), (19 - i, 1.6 + i * 1.4, -W - 10 + i * 5), 'black_edge')
    if k >= 1:
        top = steps * H
        m.brick('t0', (-15, top, -15), (15, top + 6, 15), 'black_edge')
        m.brick('t1', (-16, top + 6, -16), (16, top + 8, 16), 'gold')
        m.crown('cr', (0, top + 8, 0), 13, 30, spikes=9)
        for a in range(4):                                               # a brazier at each corner of the lowest step
            p = polar(a / 4 + .125, 98 * math.sqrt(2), H)
            lathe(m, f'bz{a}', [(6, H + 12), (4, H + 7), (3, H)], 'gold_dark', 8, cx=p[0], cz=p[2])
            lid(m, f'bl{a}', (p[0], H + 11, p[2]), 5.4, 'ember', segs=8)
            for i in range(3):
                q = polar(i / 3 + a * .1, 2.2)
                m.limb(f'bf{a}{i}', [p * (1, 0, 1) + q + (0, H + 11, 0), p * (1, 0, 1) + q * .5 + (0, H + 24 + i * 3, 0)], 2.8, .3, 'flame_soul', 5, n=2)


def sorted_lo(a, b):
    return [min(x, y) for x, y in zip(a, b)]


def sorted_hi(a, b):
    return [max(x, y) for x, y in zip(a, b)]


@emperor
def mausoleum():
    """One of the nine: a black step pyramid, 15 blocks wide. It grows stone by stone: frames 0 (one course) to 5 (it stands). Remade from the Duke's."""
    return states('a mausoleum, a black step pyramid', 6, lambda m, f: _pyramid(m, (.13, .3, .5, .7, .88, 1.0)[f]))


@emperor
def small_pyramid():
    """One of the nine small pyramids on his screen. Frame 0 it stands, 1 it is spent, 2 it is being built."""
    def build(m, f):
        for i in range(4 if f < 2 else 2):
            h = 6 - i * 1.6
            m.brick(f's{i}', (-h, i * 2.2, -h), (h, i * 2.2 + 2.2, h), ('black_stone', 'ash', 'black_stone')[f])
            m.brick(f'g{i}', (-h - .15, i * 2.2 + 1.7, -h - .15), (h + .15, i * 2.2 + 2.3, h + .15), ('gold', 'ash_pale', 'gold_dark')[f])
        if f == 0:
            m.crown('c', (0, 8.9, 0), 1.7, 3.6, spikes=5, sides=6)
        if f == 2:
            for s in (-1, 1):
                m.brick(f'w{s}', (s * 5.6 - .3, 0, -.3), (s * 5.6 + .3, 9, .3), 'wood')
            m.brick('wb', (-5.9, 7, -.3), (5.9, 7.6, .3), 'wood')
    return states('a small pyramid', 3, build)


@emperor
def carried_stone():
    """A stone for the mausoleum, on a carrying frame. Villagers bring them."""
    m = Thing('a stone that is carried')
    m.brick('s', (-6, 4, -5), (6, 13, 5), 'black_stone')
    m.brick('r', (-6.2, 8, -5.2), (6.2, 9.4, 5.2), 'ruled_stone')
    for s in (-1, 1):
        m.slab(f'p{s}', (s * 4, 3, -14), (s * 4, 3, 14), 1.4, 1.4, (0, 1, 0), 'wood')
        m.slab(f'c{s}', (-7, 3.4, s * 4), (7, 3.4, s * 4), 1.3, 1.3, (0, 1, 0), 'wood')
        for i, (lo, hi) in enumerate((((-6.6, 12.8, -.5), (6.6, 13.6, .5)), ((-6.6, 3, -.5), (-6, 13.4, .5)), ((6, 3, -.5), (6.6, 13.4, .5)))):
            m.brick(f't{s}{i}', (lo[0], lo[1], lo[2] + s * 2.8), (hi[0], hi[1], hi[2] + s * 2.8), 'rope')
    m.badge('c', '@gold_crown', (0, 11, -5.4), 4, .5)
    return m


# ------------------------------------------------------------------ the resurrection

@emperor
def sarcophagus():
    """The sarcophagus of a mausoleum: his own figure lies on its lid, the arms crossed over a sceptre. Frames 0 shut, 1 moves, 2 open, 3 light comes out. 3 blocks long."""
    def build(m, f):
        k = (0, .35, 1.0, 1.0)[f]
        m.brick('f', (-14, 0, -26), (14, 3, 26), 'black_edge')
        m.brick('fg', (-14.4, 2.2, -26.4), (14.4, 3.3, 26.4), 'gold')
        for s in (-1, 1):
            m.brick(f'w{s}', (s * 10.4 - 1.6, 3, -23), (s * 10.4 + 1.6, 15, 23), 'black_stone')
            m.brick(f'e{s}', (-12, 3, s * 21.4 - 1.6), (12, 15, s * 21.4 + 1.6), 'black_stone')
            m.brick(f'wr{s}', (s * 12 - .4, 6, -20), (s * 12 + .4, 12, 20), 'ruled_stone')
            for z in (-23, 0, 23):
                m.brick(f'wp{s}{z}', (s * 11.4 - 1.2, 3, z - 1.4), (s * 11.4 + 1.2, 15.2, z + 1.4), 'gold_dark')
            m.badge(f'wc{s}', '@gold_crown', (0, 9, -23.4), 8, .8) if s < 0 else m.brick('back', (-6, 6, 22.8), (6, 12, 23.4), 'ruled_stone')
        m.brick('in', (-9, 3, -20), (9, 5, 20), 'velvet')
        m.brick('sh', (-8.8, 5, -19.8), (8.8, (5.1, 5.1, 7, 13)[f], 19.8), ('shadow', 'shadow', 'shadow', 'light_gold')[0])
        with m.turned(place((13 * k, 15 - 7 * max(0, k - .35) / .65, 0), z=-52 * max(0, k - .35) / .65, y=(0, 7, 4, 4)[f])):
            m.brick('l', (-12.6, 0, -24), (12.6, 3, 24), 'black_stone')
            m.brick('lg', (-13, .4, -24.4), (13, 1.4, 24.4), 'gold')
            m.brick('lb', (-6, 3, -14), (6, 6.4, 6), 'black_edge')       # the figure on the lid, its head at the front
            m.brick('lr', (-6.3, 3.2, -8), (6.3, 6.7, -6.6), 'gold')
            for s in (-1, 1):
                m.brick(f'll{s}', (s * 2.9 - 2.5, 3, 6), (s * 2.9 + 2.5, 6, 20), 'black_edge')
                m.slab(f'la{s}', (s * 6.4, 5.6, -11), (-s * 3, 7.4, -4), 3, 2.4, (0, 1, 0), 'black_edge')
                m.stud(f'lh{s}', (-s * 3.2, 7.8, -3.8), 1.4, 'gold')
            ball(m, 'lhd', (0, 6, -18), 4, 'black_edge', 8, 4)
            with m.turned(place((0, 6, -20.4), x=-90)):
                m.crown('lc', (0, 0, 0), 3.6, 5.6, spikes=7, sides=8)
            m.slab('sc', (0, 8.6, -12), (0, 8.6, 9), 1, 1, (0, 1, 0), 'gold')
            m.stud('sct', (0, 8.6, -13), 1.8, 'gold_bright')
        for i in range(12):
            z = -16 + i * 2.9
            x = (i % 3 - 1) * 4.4
            up = (.1, .1, 4, 30)[f]
            m.ray(f'r{i}', (x, 5, z), (x * 1.5 - (2 if f == 3 else 0), 5.2 + up * (.7 + .3 * (i % 2)), z * 1.1), 2.6, 'light_gold' if i % 3 else 'light', .6)
    return frames('the sarcophagus', 4, build)


@emperor
def sarcophagus_broken():
    """A sarcophagus that somebody broke, ten seconds long. This one will not give him back."""
    m = Thing('a broken sarcophagus')
    m.brick('f', (-14, 0, -26), (14, 3, 26), 'black_edge')
    m.brick('fg', (-14.4, 2.2, -26.4), (14.4, 3.3, 26.4), 'gold_dark')
    rnd = np.random.RandomState(6)
    for i in range(24):
        a, d = i / 24, rnd.rand(4) - .5
        s = 6 + 3 * rnd.rand()
        z = (i / 24 - .5) * 48
        side = 1 if i % 2 else -1
        with m.turned(place((side * (9 + 7 * rnd.rand()), 4.4 + 3 * rnd.rand(), z), x=d[0] * 100, y=d[1] * 160, z=d[2] * 100)):
            m.brick(f's{i}', (-s * .6, -s * .4, -s * .5), (s * .6, s * .4, s * .5), ('black_stone', 'black_edge', 'black_rough')[i % 3])
    for i, (z, x, lean) in enumerate(((-13, 3, 24), (10, -4, -31))):     # the lid, in two
        with m.turned(place((x, 9, z), z=lean, y=8 - 20 * i, x=8 * (1 - 2 * i))):
            m.brick(f'l{i}', (-12, -1.5, -11), (12, 1.5, 11), 'black_stone')
            m.brick(f'lg{i}', (-12.4, -1.1, -11.3), (12.4, -.1, 11.3), 'gold_dark')
    m.crack('c', [p @ V(((1, 0, 0), (0, 0, 1), (0, 1, 0)), float).T * (1, 1, 1) + (0, 4, 0) for p in crack_line(9, 48, 8, 8)], 2.4, 'ember', 1.0, (0, 1, 0), .4)
    clumps(m, 'd', [(polar(i / 7, 16 + i % 2 * 5, 3), 4.4) for i in range(7)], 'dust', 3, dent=.3, tall=.5)
    with m.turned(place((8, 5.2, -21), x=62, z=24)):
        m.crown('cr', (0, 0, 0), 3.8, 6.4, spikes=7, sides=8, broken=(1, 3), fall=.7)
    return m


@emperor
def dark_crown():
    """The body has fallen to shadow and the dark crown hangs in the air for five seconds. Whoever strikes it makes him come back with half his health. Frames 0 1 2."""
    def build(m, f):
        bob = math.sin(f * TAU / 3) * 1.2
        with m.turned(place((0, 0, 0), y=f * 13.3)):
            m.crown('c', (0, 20 + bob, 0), 7.4, 14.6, spikes=9, sides=14)
        for i in range(9):                                               # what still drips from it
            a = i / 9 + .03
            y = 19 + bob
            low = y - 6 - (i * 5 + f * 3) % 8
            m.limb(f'd{i}', [polar(a, 7, y), polar(a + .02, 7.4, (y + low) / 2), polar(a, 6.6, low)], 1.1, .25, 'shadow', 5, n=3)
        for i in range(10):
            a = i / 10 + f / 30
            m.limb(f's{i}', [polar(a, 9.6, .5), polar(a + .05, 6.4, 2 + i % 3), polar(a + .1, 3.4, 8 + i % 4 * 2)], 1.7, .15, 'shadow_thin', 5, n=4)
        m.ring_of('h', (0, 22 + bob, 0), 11.6, .5, .5, 'light_gold', 30)
        for i in range(6):
            a = i / 6 - f / 18
            m.ray(f'r{i}', polar(a, 12.4, 22 + bob), polar(a, 17.6, 22 + bob), 1.6, 'gold', .5, (0, 1, 0))
        lid(m, 'p', (0, .3, 0), 10, 'shadow', segs=14)
    return frames('the dark crown hangs in the air', 3, build)


@emperor
def falls_to_shadow():
    """He is killed: his shape comes loose and runs down into a shadow. Frames 0 1 2. Player-sized."""
    def build(m, f):
        k = (0, .5, 1.0)[f]
        parts = ((0, 18, 0, 7.6, 12), (0, 28, 0, 7.8, 7.8), (5.8, 18, 0, 3.6, 12), (-5.8, 18, 0, 3.6, 12), (2, 6, 0, 3.8, 12), (-2, 6, 0, 3.8, 12))
        for q, (x, y, z, w, h) in enumerate(parts):
            for i in range(4):
                hh = h / 4
                yy = y - h / 2 + (i + .5) * hh
                sink = yy * (1 - k) ** 1.4 + .5 * k
                spread = 1 + 1.1 * k * (1 - yy / 34)
                m.brick(f'b{q}{i}', (x * spread - w / 2 * spread, sink - hh / 2 * (1 - .8 * k), z - 2 * spread), (x * spread + w / 2 * spread, sink + hh / 2 * (1 - .8 * k), z + 2 * spread), 'shadow' if (q + i) % 3 else 'shadow_thin')
        lid(m, 'p', (0, .3, 0), .5 + 15 * k, 'shadow', segs=14)
        for i in range(12):
            a = i / 12
            r = 5 + 10 * k
            m.limb(f't{i}', [polar(a, r, .4), polar(a + .03, r + 3 * k, (18, 9, 1)[f] + i % 3), polar(a + .06, r + 5 * k, (26, 15, .6)[f] + i % 4)], 1.2, .15, 'shadow_thin', 5, n=3)
        for i in range(9):                                               # the ruled lines let go of him
            y = 3 + i * 3.4
            for s in (-1, 1):
                m.slab(f'l{i}{s}', (s * (9 + 8 * k), y * (1 - .8 * k) + .5, -3), (s * (1 + 5 * k), y * (1 - .8 * k) + .5 + 2 * k, -3.4), .5 - .36 * k, .3, (0, 0, -1), 'light_gold')
        m.crown('c', (0, 31.6 - 9 * k, 0), 5.2, 9, spikes=9, sides=10, tilt=-10 * k)
    return frames('the body falls to shadow', 3, build)


@emperor
def emperor_rises():
    """He rises: ruled lines wind up out of the sarcophagus and close into his shape, the crown comes down on it. Frames 0 1 2. 3 blocks high."""
    def build(m, f):
        k = (.25, .7, 1.0)[f]
        for q in range(6):
            pts = [polar(q / 6 + j * .07, (9 - 4.6 * math.sin(math.pi * j / 11)) * (1.5 - .5 * k), 1 + j * 3.4 * k) for j in range(12)]
            for j in range(11):
                m.slab(f'l{q}{j}', pts[j], pts[j + 1], 1.5 if q % 2 else .8, .5, V((pts[j][0], 0, pts[j][2])), 'gold' if q % 2 else 'light_gold', ext=.12)
        for i, (x, y, w, h) in enumerate(((0, 18, 8, 12), (5.8, 18, 3.8, 12), (-5.8, 18, 3.8, 12), (2, 6, 3.9, 12), (-2, 6, 3.9, 12), (0, 28, 8, 8))):
            g = max(.03, min(1, (k * 1.5 - .2) - y / 60))
            m.brick(f'b{i}', (x - w / 2 * g, y * k - h / 2 * g, -2 * g), (x + w / 2 * g, y * k + h / 2 * g, 2 * g), 'shadow')
        for s in (-1, 1):
            m.brick(f'e{s}', (s * 2 - .9 * k, 27.6 * k, -2.6), (s * 2 + .9 * k, 27.6 * k + 1.0 * k, -2.1), 'ember')
        m.crown('c', (0, (52, 41, 32)[f], 0), 5.4, 10, spikes=9, sides=12)
        for i in range(14):
            a = i / 14
            m.ray(f'r{i}', polar(a, 9, .4), polar(a, 9 + 13 * k, 1.4 + 6 * k * (i % 2)), 2.2, 'light_gold' if i % 2 else 'gold', .5, polar(a, .3, 1))
        lid(m, 'p', (0, .3, 0), 11, 'shadow', segs=14)
    return frames('he rises', 3, build)


@emperor
def voice():
    """Everybody in that world hears his voice: rings of ruled light that open in the sky, 10 blocks wide. Frames 0 1 2."""
    def build(m, f):
        for q in range(4):
            r = 16 + 19 * q + 6 * f
            n = 40
            for i in range(n):
                a0, a1 = i / n, (i + .9) / n
                y = lambda a: 4 + 3 * math.sin(a * TAU * (4 + q) + f * 2) * (1 + q * .4)
                if (i * 7 + q * 3) % 9 == 0:
                    continue
                m.slab(f'r{q}{i}', polar(a0, r, y(a0)), polar(a1, r, y(a1)), (3.2, 1.6)[q % 2], .8, (0, 1, 0), 'gold' if q % 2 == 0 else 'light_gold', ext=0)
        for i in range(12):
            a = i / 12
            m.ray(f'l{i}', polar(a, 12, 4), polar(a, 72 + 8 * (i % 2) + 2 * f, 4), 1.6, 'light_gold', .6, (0, 1, 0), parts=3)
        m.crown('c', (0, 0, 0), 9, 17, spikes=9)
    return frames('a voice that the whole world hears', 3, build)


# ------------------------------------------------------------------ the throne

@emperor
def throne():
    """His throne, almost 7 blocks high: black stone, tarnished gold, nine spikes on its back like the crown. Its seat is 1.5 blocks up."""
    m = Thing('the throne of the Black Emperor')
    for i, (w, d, look) in enumerate(((34, 30, 'black_stone'), (28, 24, 'gold_dark'), (27, 23, 'black_stone'))):
        m.brick(f's{i}', (-w, (0, 6, 7.6)[i], -d + 4), (w, (6, 7.6, 13)[i], d), look)
    m.brick('seat', (-15, 13, -13), (15, 24, 14), 'ruled_stone')
    m.brick('seatc', (-13.4, 24, -12), (13.4, 26.2, 12), 'velvet')
    m.brick('seatg', (-15.6, 21.6, -13.7), (15.6, 23.4, 14), 'gold')
    for s in (-1, 1):
        m.brick(f'a{s}', (s * 18 - 3.4, 13, -14), (s * 18 + 3.4, 35, 13), 'black_stone')
        m.brick(f'at{s}', (s * 18 - 4, 35, -15.4), (s * 18 + 4, 38, 13), 'gold')
        m.fist(f'af{s}', (s * 18, 37.6, -9), (0, 0, -1), (0, -1, 0), 10, 'black_iron', .7, nail='gold', right=s)
        m.badge(f'ab{s}', '@gold_eye', (s * 18, 25, -14.6), 6.4, .9)
        m.brick(f'b{s}', (s * 15.6 - 2.6, 13, 10), (s * 15.6 + 2.6, 72, 16), 'black_stone')
        for y in (40, 54, 68):
            m.brick(f'bg{s}{y}', (s * 15.6 - 3.2, y, 9.4), (s * 15.6 + 3.2, y + 2, 16.6), 'gold')
    m.brick('back', (-13, 24, 11), (13, 70, 15), 'velvet')
    for i in range(6):                                                   # the ruled lines on it bend round where he sits
        y = 32 + i * 6.6
        for s in (-1, 1):
            m.slab(f'l{i}{s}', (s * 13, y, 10.7), (s * 4, y + (2.4 if i > 2 else -2.4), 10.7), .8, .6, (0, 0, -1), 'gold')
        m.slab(f'lm{i}', (4, y + (2.4 if i > 2 else -2.4), 10.7), (-4, y + (2.4 if i > 2 else -2.4), 10.7), .8, .6, (0, 0, -1), 'gold')
    m.brick('top', (-19, 70, 9), (19, 75, 17), 'gold')
    for i in range(9):
        x = (i - 4) * 4.4
        tall = 34 - abs(i - 4) * 4.6 - (4 if i % 2 else 0)
        m.spike(f'k{i}', (x, 74, 13), (x * 1.25, 74 + tall, 13), 5.6, 'black_iron', .5, 4)
        m.stud(f'kg{i}', (x * 1.25, 74 + tall, 13), 1.0, 'gold')
        if i % 2 == 0:
            ball(m, f'kr{i}', (x, 72.6, 8.4), 1.7, 'ember', 6, 3)
    m.badge('cr', '@gold_crown', (0, 60, 10.2), 15, 2)
    return m


# ------------------------------------------------------------------ what the Beyonder mobs of this pathway say

def _saying(name):
    lines = dict(em.SAYINGS)[name]

    def build():
        m = Thing('small print: ' + ' '.join(lines).lower())
        w = em.width_of(lines, 14) / 5.2
        h = (len(lines) * 11 + 9) / 5.2
        m.brick('p', (-w / 2, 2, -.3), (w / 2, 2 + h, .3), 'paper', {'north': '@words_' + name, 'south': '@words_' + name})
        for s in (-1, 1):
            m.brick(f'h{s}', (-w / 2 - .3, 2 + (h if s > 0 else 0) - .25, -.45), (w / 2 + .3, 2 + (h if s > 0 else 0) + .25, .45), 'gold')
            m.brick(f'v{s}', (s * w / 2 - .25, 2, -.45), (s * w / 2 + .25, 2 + h, .45), 'gold')
        m.ray('t', (0, 2, 0), (1.6, .1, 0), 2.6, 'paper', .5, parts=3)
        return m
    return build


for _name, _words in em.SAYINGS:
    add(emperor, _name, _saying(_name), f'What a Beyonder mob of this Pathway says before it does it, on a slip of paper: "{" ".join(_words).capitalize()}"')
