"""Shelf 'briber': key 3. Gold, flowers and threads: small gifts that nobody ever said yes to."""
import math

import numpy as np

import emblems as em
import textures as t
from common import clumps, ground_ring, shards, splash_star
from kit import TAU, V, Thing, ball, frames, lathe, lerp, lid, place, polar, shelf, states, unit
from lawyer import oval_plate, sleeve
from signs import coin

briber = shelf('briber')

em.words_plate('words_compliment', ('HOW WELL', 'YOU LOOK', 'TODAY'), 84, 46, color='2A2520')
em.words_plate('words_treasure', ('MINE IS WORTH MORE',), 156, 24, color='CDA94E', sheet=lambda w, h: t.black_sheet(w, h, 5))


# ------------------------------------------------------------------ the gifts

@briber
def gift_flower():
    """The gift worth nothing: a black rose with gilt edges and a ribbon. Remade from the Duke's flower. It flies point first."""
    m = Thing('a black rose, a gift')
    m.limb('stem', [(.6, .6, .4), (.2, 4, 0), (-.5, 8, .3), (0, 11.2, 0)], .5, .42, 'stem', 6, n=5)
    for y, s in ((3, 1), (6.4, -1)):
        m.limb(f'st{y}', [(.1, y, 0), (s * 1.8, y + 1.2, -.3)], .22, .15, 'stem', 4, n=1)
        for q in (0, 1):
            a = V((s * (1.6 + q * .4), y + 1.1 - q * .3, -.3))
            m.ray(f'l{y}{q}', a, a + (s * (2.8 - q), (1.6, -.8)[q], -.4), 2.0, 'stem', .25, (0, .4, -1), parts=3)
    for i, y in enumerate((2, 4.8, 8.6)):
        m.fang(f'th{i}', (.2, y, 0), ((-1) ** i, .3, -.3), 1.1, .5, 'gold_dark', parts=1)
    m.rose('r', (0, 12.4, 0), (0, 1, -.25), 3.9, .85, 'rose_black', 'rose_black', 4, sepals=False)
    for i in range(5):
        a = i / 5 + .14
        m.ray(f'sp{i}', polar(a, .5, 11.6), polar(a, 3.0, 10.4), 1.3, 'stem', .25, (0, -1, 0), parts=3)
    for i in range(5):                                                   # gilt edges
        a = i / 5 + .1
        c = polar(a, 3.4, 13.6)
        m.slab(f'g{i}', c + V((-math.cos(a * TAU), 0, -math.sin(a * TAU))) * 1.3, c + V((math.cos(a * TAU), 0, math.sin(a * TAU))) * 1.3, .3, .3, (0, 1, 0), 'gold_bright')
    m.ring_of('bow', (.2, 5.2, 0), .75, .9, .4, 'wax', 8)
    for s in (-1, 1):
        m.limb(f'b{s}', [(.2, 5.2, -.6), (s * 1.8 + .2, 6.2, -.9), (s * 1.5 + .2, 4.8, -.8), (.2, 5.2, -.6)], .32, .32, 'wax', 4, n=6)
        m.limb(f'e{s}', [(.2, 5.1, -.7), (s * .9 + .2, 3.4, -1.0), (s * 1.3 + .2, 2.2, -.7)], .3, .3, 'wax', 4, n=3)
    return m


@briber
def gift_coin():
    """The coin: his own profile with the crown on one side, a hand held open on the other. Remade from the Duke's coin."""
    m = Thing('a coin with a crown on it')
    coin(m, 'c', (0, 8, 0), 6.6, 1.5, 'gold', 'gold_dark')
    head = [(1.6, 3.4), (2.2, 2.4), (2.3, .6), (2.0, -.6), (2.2, -1.8), (1.0, -2.6), (1.0, -3.6)]
    # the profile looks to the reader's right (-X)
    for i, (x0, x1, y0, y1) in enumerate(((-1.6, 2.2, .4, 2.6), (-2.0, 1.8, -.8, .4), (-2.8, 1.5, -.5, .1), (-1.7, 1.6, -1.9, -.8), (-1.2, 1.4, -2.7, -1.9), (-.4, 1.9, -3.7, -2.6), (-1.6, 3.0, -4.3, -3.6), (-1.9, 2.5, 2.5, 3.1))):
        m.brick(f'h{i}', (x0, 8 + y0, -1.35), (x1, 8 + y1, -.7), 'gold_bright')
    for i, (x, h) in enumerate(((-1.6, 1.4), (-.6, 1.0), (.4, 1.6), (1.3, 1.0), (2.2, 1.4))):
        m.ray(f's{i}', (x, 11, -1.05), (x * 1.08, 11.2 + h, -1.05), .9, 'gold_bright', .6, parts=3)
    m.brick('eye', (-1.0, 9.1, -1.5), (-.4, 9.5, -1.3), 'ember')
    for i in range(20):
        a = i / 20 * TAU
        m.stud(f'd{i}', (math.sin(a) * 5.2, 8 + math.cos(a) * 5.2, -.8), .28, 'gold_dark')
    with m.turned(place((0, 0, 0), y=180)):
        m.badge('hand', '@gold_hand', (0, 8, -.85), 8, .5)
    return m


@briber
def gift_grass():
    """A blade of grass, or three, tied up as if they were worth something."""
    m = Thing('a few blades of grass with a ribbon')
    rnd = np.random.RandomState(6)
    for i in range(7):
        a = i / 7 * TAU
        root = V((math.sin(a) * .5, .6 + rnd.rand() * .8, math.cos(a) * .5))
        tip = V((math.sin(a) * (2.4 + 2 * rnd.rand()), 9 + 4 * rnd.rand(), math.cos(a) * 2.4))
        mid = lerp(root, tip, .55) * (.55, 1, .55) + (0, 1, 0)
        for j, (p, q, w) in enumerate(((root, mid, .8), (mid, lerp(mid, tip, .6) + (0, .4, 0), .62), (lerp(mid, tip, .6) + (0, .4, 0), tip, .35))):
            m.slab(f'b{i}{j}', q, p, w, .16, (math.sin(a), .1, math.cos(a) - .4), 'stem', ext=.05)
    m.ring_of('tie', (0, 3.6, 0), 1.0, .8, .5, 'gold', 8)
    for s in (-1, 1):
        m.limb(f'e{s}', [(0, 3.6, -1.1), (s * 1.6, 2.6, -1.4), (s * 2.0, 1.4, -1.0)], .28, .2, 'gold', 4, n=2)
    return m


@briber
def gift_compliment():
    """A compliment, on a card, folded once. It costs nothing and holds for eight seconds."""
    m = Thing('a compliment on a card')
    with m.turned(place((0, 0, 1.5), x=-14)):
        m.brick('front', (-6.4, 0, -.2), (6.4, 8, .2), 'paper', {'north': '@words_compliment'})
        for s in (-1, 1):
            m.brick(f'gh{s}', (-6.6, 4 + s * 3.8 - .2, -.36), (6.6, 4 + s * 3.8 + .2, .3), 'gold')
            m.brick(f'gv{s}', (s * 6.4 - .2, 0, -.36), (s * 6.4 + .2, 8, .3), 'gold')
    with m.turned(place((0, 0, 5.4), x=14)):
        m.brick('rear', (-6.4, 0, -.2), (6.4, 8, .2), 'paper')
    with m.turned(place((5.4, .8, -.5), x=-14, z=12)):
        m.badge('heart', '@red_heart', (0, .4, -.2), 3.2, .5)
    return m


def present(m, k):
    """The gift box: dark red with a gold ribbon; k: how far its lid is off."""
    m.brick('box', (-5, 0, -5), (5, 7, 5), 'velvet')
    m.brick('in', (-4.4, 6.6, -4.4), (4.4, 7.06, 4.4), 'black_stone')
    for i, (w, d) in enumerate(((1.1, 5.12), (5.12, 1.1))):
        m.brick(f'r{i}', (-w, .02, -d), (w, 7, d), 'gold')
    with m.turned(place((0, 7 + 6 * k, 4 * k), x=38 * k, z=-16 * k)):
        m.brick('lid', (-5.5, 0, -5.5), (5.5, 2.2, 5.5), 'velvet')
        for i, (w, d) in enumerate(((1.1, 5.62), (5.62, 1.1))):
            m.brick(f'l{i}', (-w, -.05, -d), (w, 2.32, d), 'gold')
        for s in (-1, 1):
            m.limb(f'b{s}', [(0, 2.4, 0), (s * 2.6, 5.4, -.4), (s * 4.2, 3.8, .2), (0, 2.4, 0)], .55, .55, 'gold_bright', 5, n=7)
            m.limb(f'e{s}', [(0, 2.6, 0), (s * 1.8, 2.8, -2.2), (s * 2.6, 2.4, -4.6)], .5, .4, 'gold_bright', 4, n=3)
        m.stud('kn', (0, 2.9, 0), 1.1, 'gold')


@briber
def gift_box():
    """Something precious, wrapped: dark red velvet with a gold ribbon. Frames 0 shut, 1 open, light comes out."""
    def build(m, f):
        present(m, f)
        for i in range(8):
            a = i / 8
            r = polar(a, 2.6, 7)
            m.ray(f'x{i}', r, r + polar(a, 1.5, 0) + (0, .2 + (6 + 3 * (i % 2)) * f, 0), 1.6, 'light_gold', .5, polar(a, 1), parts=3)
    return frames('a wrapped gift', 2, build)


@briber
def gift_lands():
    """A gift lands within reach, and that is near enough: a ring of small coins springs up. Frames 0 1 2."""
    def build(m, f):
        k = (.15, .6, 1.0)[f]
        ground_ring(m, 'o', 6 + 18 * k, 1.4 * (1.2 - k * .7), 'light_gold', 28, .3, .3, .3)
        ground_ring(m, 'i', 3 + 11 * k, .8, 'gold', 24, .3, .3, .2)
        for i in range(10):
            a = i / 10
            p = polar(a, 4 + 15 * k, 1.2 + 13 * math.sin(math.pi * min(.93, k * .85 + .08)) * (.7 + .3 * (i % 3) / 2))
            with m.turned(place(tuple(p), x=140 * k + 30 * i, y=-a * 360, z=80 * k)):
                for j in range(4):
                    y0, y1 = -1.7 + .85 * j, -.85 + .85 * j
                    half = math.sqrt(1.7 ** 2 - min(abs(y0), abs(y1)) ** 2) * .95
                    m.brick(f'c{i}{j}', (-half, y0, -.3), (half, y1, .3), 'gold' if i % 3 else 'gold_bright')
        for i in range(5):
            d = polar(i / 5 + .1, 1)
            m.ray(f'l{i}', d * 2 + (0, .5, 0), d * (3 + 3 * k) + (0, 4 + 9 * k, 0), 1.5, 'light_gold', .4, d, parts=3)
    return frames('a gift comes down, nobody can refuse it', 3, build)


# ------------------------------------------------------------------ the bribes

@briber
def weaken():
    """Weaken: a sword that has gone soft, hung with a lead weight. Over whoever took the gift."""
    m = Thing('a sword gone soft under a weight')
    m.limb('grip', [(-7.4, 15.2, 0), (-5.2, 13.4, 0)], .8, .8, 'leather', 8, n=1)
    m.stud('pom', (-8, 15.7, 0), 1.2, 'gold')
    m.slab('guard', (-3.2, 15.6, 0), (-6.0, 10.8, 0), 1.3, 1.4, (0, 0, -1), 'gold')
    pts = [V(p) for p in ((-4.7, 13, 0), (-1.8, 14.2, 0), (1.6, 13.8, 0), (4.2, 11.4, 0), (5.2, 8, 0), (5.0, 5.2, 0))]
    for i in range(5):
        m.slab(f'b{i}', pts[i + 1], pts[i], 2.7 - .15 * i, .5, (0, 0, -1), 'silver', ext=.25)
        m.slab(f'f{i}', pts[i + 1], pts[i], .7, .8, (0, 0, -1), 'silver_dark', ext=.1)
    m.ray('tip', (5.0, 5.4, 0), (4.4, 2.6, 0), 2.2, 'silver', .5, parts=3)
    m.thread('cord', [(2.0, 13.4, 0), (1.4, 10.4, -.6), (.8, 8.2, -.6)], .3, 'rope')
    m.thread('cord2', [(1.9, 14.8, 0), (1.9, 13.0, -.7)], .3, 'rope')
    lathe(m, 'w', [(1.4, 8.2), (2.2, 7.4), (3.2, 2.2), (2.9, 1.6)], 'iron', 8, cx=.8, cz=-.6)
    lid(m, 'wt', (.8, 8.2, -.6), 1.4, 'silver_dark', segs=8)
    lid(m, 'wb', (.8, 1.6, -.6), 2.9, 'iron', (0, -1, 0), 8)
    m.ring_of('wr', (.8, 8.8, -.6), .8, .35, .35, 'silver_dark', 8, (0, 0, 1))
    m.badge('coin', '@gold_coin', (.8, 4.4, -3.5), 3.0, .4)
    return m


@briber
def charm():
    """Charm: spectacles of rose-coloured glass. Worn on the head of whoever is suddenly fond of him."""
    m = Thing('rose-coloured spectacles')
    y, z = -4.0, -5.1
    for s in (-1, 1):
        c = (s * 2.2, y, z)
        for i in range(5):
            q0, q1 = -1.6 + .64 * i, -.96 + .64 * i
            half = math.sqrt(1.65 ** 2 - ((q0 + q1) / 2) ** 2)
            m.brick(f'g{s}{i}', (c[0] - half, y + q0, z - .1), (c[0] + half, y + q1, z + .1), 'glass_rose')
        m.ring_of(f'r{s}', c, 1.75, .42, .6, 'gold', 14, (0, 0, 1))
        m.slab(f't{s}', (s * 4.5, y + .4, 2.6), (s * 4.5, y + .5, z), .5, .35, (0, 1, 0), 'gold')
        m.slab(f'h{s}', (s * 4.4, y + .5, z), (s * 3.8, y + .4, z), .5, .5, (0, 0, -1), 'gold')
        m.badge(f'heart{s}', '@red_heart', (s * 4.7, y + 2.4, z + .1), 1.6, .4)
    m.slab('bridge', (.7, y + .3, z - .1), (-.7, y + .3, z - .1), .5, .5, (0, 0, -1), 'gold')
    return m


@briber
def arrogance():
    """Arrogance: a paper crown, a little too big. Worn on the head of whoever is far above such things."""
    m = Thing('a paper crown')
    with m.turned(place((0, .2, 0), z=-7, x=4)):
        n, r = 12, 5.6
        for i in range(n):
            a = (i + .5) / n
            w = TAU * r / n * 1.02
            with m.turned(place(tuple(polar(a, r, 0)), y=-a * 360)):
                m.brick(f'b{i}', (-w / 2, -1.6, -.16), (w / 2, 1.4, .16), 'paper')
                m.brick(f'g{i}', (-w / 2, -1.5, -.26), (w / 2, -1.0, .1), 'gold_bright')
                tall = 5.4 if i % 3 == 1 else 3.6
                m.ray(f't{i}', (0, 1.2, 0), (0, 1.2 + tall * .8, -.5), w * 1.05, 'paper', .3, parts=4)
                if i % 3 == 1:
                    m.brick(f'j{i}', (-.6, -.3, -.42), (.6, .7, -.1), ('ink_red', 'orange', 'emerald', 'ink')[i // 3])
                    m.stud(f's{i}', (0, 1.4 + tall * .8, -.5), .55, 'gold_bright')
        m.brick('glue', (4.9, -1.5, .9), (6.1, 1.3, 2.7), 'paper_edge')
    return m


@briber
def arrogance_mirror():
    """The mirror in which somebody is whole and well: it hangs before a bought player's eyes."""
    m = Thing('a mirror that only says what one likes to hear')
    c = V((0, 12, 0))
    oval_plate(m, 'glass', (0, 12, 0), 5.2, 7.4, .5, 'silver', 12)
    for i in range(22):
        a0, a1 = i / 22 * TAU, (i + 1) / 22 * TAU
        p, q = (c + V((math.sin(a) * 5.7, math.cos(a) * 7.9, 0)) for a in (a0, a1))
        m.slab(f'f{i}', q, p, 1.3, 1.5, (0, 0, -1), 'gold' if i % 2 else 'gold_dark', ext=.12)
    for i in range(3):
        m.slab(f's{i}', c + V((2.8 - i * 1.5, 3.4 - i, -.3)), c + V((.8 - i * 1.5, -.4 - i, -.3)), .5, .1, (0, 0, -1), 'light')
    m.badge('crown', '@gold_crown', (0, 21.4, -.3), 5, .9)
    m.limb('h', [(0, 3.8, 0), (0, -1.6, 0)], .9, 1.2, 'gold_dark', 8, n=2)
    m.stud('hk', (0, -2.2, 0), 1.4, 'gold')
    for i in range(3):                                                   # the full row of hearts one sees in it
        m.badge(f'q{i}', '@red_heart', ((1 - i) * 2.7, 9.6, -.5), 2.2, .4)
    return m


@briber
def connection():
    """Connection: one block of a golden thread with small knots, along Z. Stretch or repeat it between the two."""
    m = Thing('a golden thread')
    for q in range(2):
        pts = [V((math.cos(j / 8 * TAU + q * math.pi) * .7, 8 + math.sin(j / 8 * TAU + q * math.pi) * .7, -8 + 2 * j)) for j in range(9)]
        for j in range(8):
            m.slab(f't{q}{j}', pts[j], pts[j + 1], .5, .5, (0, 1, 0), 'light_gold' if q else 'gold_bright', ext=.1)
    for z in (-4, 4):
        m.stud(f'k{z}', (0, 8, z), 1.0, 'gold')
    return m


@briber
def connection_knot():
    """The end of the thread, tied round whoever took the gift."""
    m = Thing('a knot of golden thread')
    for i in range(2):
        m.ring_of(f'r{i}', (0, 14 + i * 1.2, 0), 7.2, .7, .7, 'gold_bright', 20, (.1 * (1 - 2 * i), 1, .06))
    m.limb('k', [(0, 14.6, -7.2), (1.6, 16.4, -8.2), (2.6, 14.6, -8.4), (0, 13.4, -8.6), (-2.6, 15.2, -8.4), (-1.6, 16.8, -8.2), (0, 14.6, -7.6)], .45, .45, 'gold_bright', 5, n=14)
    for s in (-1, 1):
        m.limb(f'e{s}', [(0, 14, -8.4), (s * 1.4, 11.6, -8.8), (s * 1.8, 9.4, -8.0)], .4, .25, 'gold_bright', 5, n=3)
    m.stud('m', (0, 14.6, -8.6), 1.0, 'light_gold')
    return m


@briber
def hand_washes_hand():
    """One Hand Washes the Other: two gloved hands and a coin between them. Frames 0 1: the coin goes over."""
    def build(m, f):
        up = (0, .8)[f]
        m.fist('a', (9, 6 + up, 0), (-1, .12, 0), (0, 1, 0), 8.6, 'glove', .16, spread=.3, nail=None, deep=.24)
        sleeve(m, 'sa', (9, 6 + up, 0), (17, 4 + up, 0), 3.4)
        m.fist('b', (-9, 13 - up, 0), (1, -.1, 0), (0, -1, 0), 8.6, 'glove', .16, spread=.3, right=-1, nail=None, deep=.24)
        sleeve(m, 'sb', (-9, 13 - up, 0), (-17, 15 - up, 0), 3.4, look='leather')
        x = (2.4, -2.6)[f]
        with m.turned(place((x, 9.8, 0), x=(70, 110)[f], z=(12, -14)[f])):
            coin(m, 'c', (0, 0, 0), 2.6, .7, 'gold', 'gold_dark')
        for i in range(6):
            a = i / 6 * TAU
            d = V((math.sin(a), math.cos(a), 0))
            m.slab(f'l{i}', V((x, 9.8, -1)) + d * 5.4, V((x, 9.8, -1)) + d * 4.0, .4, .3, (0, 0, -1), 'light_gold')
    return frames('one hand washes the other', 2, build)


@briber
def price_tag():
    """Everyone Has a Price: a tag that is tied to everyone the gift passes. Frames 0 1 swing."""
    def build(m, f):
        with m.turned(place((0, 15, 0), z=(-9, 9)[f])):
            m.brick('t', (-4, -13, -.35), (4, -4, .35), 'paper')
            for i in range(4):
                m.brick(f'u{i}', (-3.3 + i * .8, -4 + i * .7, -.35), (3.3 - i * .8, -3.2 + i * .7, .35), 'paper')
            for s in (-1, 1):
                m.brick(f'e{s}', (s * 3.8 - .3, -13, -.45), (s * 3.8 + .3, -4, .45), 'gold')
            m.brick('eb', (-4.1, -13.3, -.45), (4.1, -12.7, .45), 'gold')
            m.ring_of('h', (0, -2.4, -.3), .8, .35, .9, 'gold', 8, (0, 0, 1))
            m.thread('s', [(0, -2, 0), (.6, .4, 0), (0, 3, 0)], .3, 'rope')
            m.badge('c', '@gold_coin', (0, -7.4, -.4), 5.2, .5)
            m.words('x', '50%', (0, -11.4, -.45), 2.1, 'ink_red', .3)
            with m.turned(place((0, 0, 0), y=180)):
                m.badge('c2', '@gold_coin', (0, -8.4, -.4), 6, .5)
    return frames('a price tag', 2, build)


@briber
def open_palm():
    """The open hand: it takes the gift and passes it on. Set the gift on (8, 9, 8)."""
    m = Thing('an open hand')
    m.fist('h', (0, 4.6, 7.4), (0, .06, -1), (0, 1, 0), 13, 'glove', .14, spread=1.0, nail=None, deep=.24)
    sleeve(m, 's', (0, 4.6, 7.4), (0, 3.2, 17), 4.6)
    return m


@briber
def outbid():
    """Outbid him: a heap of treasure thrown at his feet, worth more than his gift. Frames 0 lands, 1 lies there."""
    def build(m, f):
        rnd = np.random.RandomState(11)
        for i, (r, y) in enumerate(((11, 0), (8.6, 2.2), (5.8, 4.4), (3.0, 6.4))):
            lathe(m, f'h{i}', [(r * .74, y + 2.4), (r, y)], 'gold', 12, dent=lambda a, s, q=i: 1 - .1 * ((s * 7 + q) % 3))
        lid(m, 'top', (0, 8.6, 0), 2.4, 'gold_bright', segs=12)
        for i in range(26):
            a, q = rnd.rand(), rnd.rand()
            r = 11.5 * (1 - q) + 1
            y = 1.2 + q * 7.4
            hop = (2.5 + 4 * rnd.rand()) * (1 - f)
            with m.turned(place(tuple(polar(a, r, y + hop)), x=rnd.rand() * 140, y=rnd.rand() * 180, z=rnd.rand() * 60)):
                m.brick(f'c{i}a', (-1.5, -.8, -.25), (1.5, .8, .25), 'gold_bright' if i % 3 else 'gold')
                m.brick(f'c{i}b', (-.8, -1.5, -.24), (.8, 1.5, .24), 'gold_bright' if i % 3 else 'gold')
        for i, look in enumerate(('emerald', 'diamond', 'ember', 'emerald', 'diamond')):
            p = polar(i / 5 + .06, 6.6 - (i % 2) * 2, 5 + (i % 2) * 2 + (1 - f) * 4)
            ball(m, f'j{i}', tuple(p), 1.5, look, 6, 3)
        lathe(m, 'cup', [(2.2, 14.2), (2.0, 11.6), (.8, 10.4), (.6, 9)], 'gold_bright', 8, cx=2.6, cz=1)
        lid(m, 'cupt', (2.6, 14.0, 1), 2.1, 'wax', segs=8)
        with m.turned(place((0, 4.6, -12.2), x=-16)):
            m.brick('sign', (-10.6, -1.6, -.4), (10.6, 1.6, .4), 'black_stone', {'north': '@words_treasure'})
            for s in (-1, 1):
                m.brick(f'sh{s}', (-10.9, s * 1.7 - .25, -.6), (10.9, s * 1.7 + .25, .5), 'gold')
    return frames('something worth more than his gift', 2, build)
