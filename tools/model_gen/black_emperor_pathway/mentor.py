"""Shelf 'mentor': key 5. Tiles that have turned the wrong way, doves, flowers, fireworks and a bucket of cold water."""
import math

import numpy as np

import emblems as em
import textures as t
from common import arrow_line, clumps, ground_cracks, ground_ring, shards, stamp
from kit import TAU, V, Thing, ball, frames, front_to, lathe, lerp, lid, place, polar, shelf, states, unit
from signs import crack_line

mentor = shelf('mentor')

em.words_plate('words_out_of_order', ('OUT OF ORDER',), 112, 26, color='CDA94E', sheet=lambda w, h: t.black_sheet(w, h, 3))
em.words_plate('words_return', ('TO WHOM IT', 'DOES CONCERN'), 116, 40)


def _board(w, h):
    img = t.black_sheet(w, h, 9)
    return img


def _lesson(img):
    chalk = t.rgb('D8D8D2')
    t.lettering(img, 'EVERY FOURTH', 58, 7, chalk)
    t.lettering(img, 'BLOW', 58, 19, chalk)
    for i in range(4):
        x = 17 + i * 21
        last = i == 3
        pic = t.tile_wrong() if last else t.tile_right()
        img.alpha_composite(pic.convert('RGBA').resize((17, 17)), (x, 34))
    return img


em.sheet_with('words_lesson', 116, 58, _lesson, _board)


# ------------------------------------------------------------------ Disorder

@mentor
def out_of_order():
    """Out of Order: the sign that is hung on somebody. One of its chains gives way. Frames 0 hangs, 1 slips, 2 swings."""
    def build(m, f):
        a = (0, -13, -24)[f]
        m.brick('bar', (-12, 21, -.7), (12, 22.2, .7), 'gold_dark')
        for s in (-1, 1):
            m.stud(f'n{s}', (s * 12.4, 21.6, 0), 1.2, 'gold')
        pivot = V((9.4, 21, 0))
        with m.turned(place(tuple(pivot), z=a)):
            m.chain('c1', [(0, 0, 0), (0, -8.4, 0)], 1.1, .42, 'iron', 6)
            with m.turned(place((0, -8.6, 0), z=(0, 3, 6)[f])):
                m.brick('b', (-21.4, -5.2, -.6), (2.6, 0, .6), 'black_stone', {'north': '@words_out_of_order', 'south': '@words_out_of_order'})
                for e in (0, 1):
                    m.brick(f'h{e}', (-21.9, -.45 - 5.2 * e, -.9), (3.1, .45 - 5.2 * e, .9), 'gold')
                    m.brick(f'v{e}', (-21.9 + 24.2 * e, -5.2, -.9), (-21.1 + 24.2 * e, 0, .9), 'gold')
        end = V(((-9.4), (12.6), 0)) if f == 0 else V((-9.4 + (0, 2.0, 2.6)[f], (0, 13, 12.4)[f], -1))
        m.chain('c2', [(-9.4, 21, 0), lerp(V((-9.4, 21, 0)), end, .5) + (.4 * f, 0, -.4 * f), end], 1.1, .42, 'iron', 6)
    return frames('OUT OF ORDER', 3, build)


@mentor
def general_disorder():
    """General Disorder: a floor of tiles 20 blocks wide that lie wrong, lift and turn. Frames 0 1 2 drift. It lies on the ground."""
    def build(m, f):
        rnd = np.random.RandomState(17)
        for q, (r, n) in enumerate(((22, 7), (50, 15), (80, 23), (112, 31), (143, 40))):
            for i in range(n):
                a = (i + .5 * (q % 2) + (rnd.rand() - .5) * .3) / n
                d = rnd.rand(4) - .5
                up = rnd.rand()
                size = 13.5 * (.8 + .45 * rnd.rand())
                drift = math.sin(f * TAU / 3 + i * 2.1 + q)
                lift = (1.2 + (16 + 16 * rnd.rand()) * (up > .74)) + 1.6 * drift * (up > .74)
                tilt = (60 if up > .74 else 16 if up > .4 else 3)
                p = polar(a, r + d[0] * 9, lift)
                with m.turned(place(tuple(p), y=-a * 360 + d[1] * 50)):
                    m.tile(f't{q}{i}', (0, 0, 0), size, (d[2] * tilt * 2 + 6 * drift * (up > .74), 0, d[3] * tilt * 2), up='top', face='@tile_wrong' if (i + q) % 3 else '@tile_right', rear='tile_back', thick=1.4)
        ground_ring(m, 'o', 158, 2.6, 'gold', 56, .5, .5, .25)
        ground_ring(m, 'p', 153, 1.1, 'light_gold', 56, .4, .4, .5)
    return frames('a floor on which nothing lies right', 3, build)


@mentor
def wrong_clock():
    """A clock that has given up: its numbers drift, its hands run against each other, it comes apart. Remade from the Duke's glyph of disorder. Frames 0 to 3."""
    def build(m, f):
        k = (0, .25, .6, 1.0)[f]
        c = V((0, 12, 0))
        for s in (-1, 1):                                                # two halves that slide apart
            off = V((s * 2.6 * k, -s * 1.8 * k, 0))
            with m.turned(place(tuple(c + off), z=s * 9 * k)):
                for i in range(8):
                    y0, y1 = -8 + 2 * i, -6 + 2 * i
                    half = math.sqrt(8.6 ** 2 - (max(abs(y0), abs(y1)) - 1) ** 2)
                    jag = ((-1) ** i) * .9
                    x0, x1 = sorted((jag, s * half))
                    u0, u1 = .5 - x1 / 17.2, .5 - x0 / 17.2
                    m.brick(f'f{s}{i}', (x0, y0, -.5), (x1, y1, .5), 'paper', {'north': ('@clock_face', u0, .5 - y1 / 17.2, u1, .5 - y0 / 17.2)})
                m.ring_of(f'r{s}', (0, 0, 0), 9, 1.5, 2.2, 'gold', 24, (0, 0, 1), .5 if s < 0 else 0, 1 if s < 0 else .5)
                m.ring_of(f'q{s}', (0, 0, -.5), 7.9, .4, 1.6, 'gold_dark', 24, (0, 0, 1), .5 if s < 0 else 0, 1 if s < 0 else .5)
        for i, (long, w, a, look) in enumerate(((5.0, 1.0, -40 - 130 * k, 'ink'), (7.0, .7, 60 + 250 * k, 'ink'), (7.4, .35, 200 - 420 * k, 'ink_red'))):
            with m.turned(place(tuple(c + (0, 0, -1.0 - i * .35 - 2 * k)), z=a)):
                m.ray(f'h{i}', (0, -1.4, 0), (0, long, 0), w * 1.5, look, .3, parts=3, end=.3)
        m.stud('hub', tuple(c + (0, 0, -1.6 - 2 * k)), .8, 'gold_bright')
        for i, n in enumerate(('12', '3', '6', '9', '1', '7')):
            a = (0, .25, .5, .75, .1, .6)[i] * TAU
            with m.turned(place(tuple(c + V((-math.sin(a) * (6 + 6 * k), math.cos(a) * (6 + 6 * k), -.8 - 3 * k * (i % 3)))), z=k * (70 - 40 * i), y=k * 30 * (i % 3 - 1))):
                m.words(f'n{i}', n, (0, 0, 0), 1.8 + .8 * k, 'ink', .35)
        for i in range(8):
            a = i / 8 + .06
            p = c + V((math.sin(a * TAU) * (9 + 6 * k), math.cos(a * TAU) * (9 + 6 * k), -2 * k))
            m.tile(f't{i}', p, 1.8 + k, (60 * k * (i % 3 - 1), 80 * k, 40 * i * k + 45), face='@tile_wrong', thick=.4)
    return frames('a clock that does not agree with itself', 4, build)


@mentor
def step_stone():
    """A Few Steps: the flagstone that comes up to meet his foot, and the distance folded under it. Frames 0 rises, 1 trodden."""
    def build(m, f):
        y = (2.4, 1.2)[f]
        m.brick('s', (-7, y, -7), (7, y + 1.8, 7), 'black_stone')
        m.brick('t', (-6.2, y + 1.7, -6.2), (6.2, y + 2.05, 6.2), 'ruled_stone')
        for s in (-1, 1):
            m.brick(f'a{s}', (s * 6.6 - .5, y + .6, -7.2), (s * 6.6 + .5, y + 1.95, 7.2), 'gold')
            m.brick(f'b{s}', (-7.2, y + .6, s * 6.6 - .5), (7.2, y + 1.95, s * 6.6 + .5), 'gold')
        with m.turned(place((-.8, y + 2.1, 0), y=8)):                    # a shoe print
            for i, (x, z, w, d) in enumerate(((0, -2.4, 3.0, 4.2), (.1, .6, 2.2, 2.2), (0, 3.2, 2.5, 2.6))):
                m.brick(f'p{i}', (x - w / 2, 0, z - d / 2), (x + w / 2, .15, z + d / 2), 'gold_bright')
        for i in range(7):                                               # the ground beneath, folded like paper
            z0, z1 = -9 + i * 2.6, -9 + (i + 1) * 2.6
            h = (1.9, .9)[f]
            a, b = (0, h) if i % 2 else (h, 0)
            m.slab(f'f{i}', (0, .2 + b, z1), (0, .2 + a, z0), 11, .25, (0, 1, 0), 'ruled_paper')
    return frames('a step', 2, build)


@mentor
def folding_rule():
    """Distance is what he says it is: a folding rule, 4 blocks long, that folds itself up. Frames 0 straight, 1 2 folding, 3 folded. It lies along X."""
    def build(m, f):
        a = math.radians((3, 34, 66, 86)[f])
        n, long = 8, 8.0
        x, y = n * long * math.cos(a) / 2, 9 - long * math.sin(a) / 2
        for i in range(n):
            s = 1 if i % 2 == 0 else -1
            p, q = V((x, y, i * .12)), V((x - long * math.cos(a), y + s * long * math.sin(a), i * .12))
            d = unit(q - p)
            m.slab(f'b{i}', q, p, 2.0, .7, (0, 0, -1), 'wood_light', ext=.5)
            for j in range(8):
                c = lerp(p, q, (j + .5) / 8)
                up = V((-d[1], d[0], 0))
                m.slab(f't{i}{j}', c + up * (1.0 if j % 4 else .2) * 1.0 + (0, 0, -.42), c + up * .0 + (0, 0, -.42) - up * (0 if j % 4 else 0), .22, .12, (0, 0, -1), 'ink')
            m.stud(f'j{i}', (p[0], p[1], p[2] - .2), .9, 'gold')
            x, y = q[0], q[1]
        m.stud('je', (x, y, n * .12), .9, 'gold')
    return frames('a rule that folds distance up', 4, build)


@mentor
def wrong_address():
    """Wrong Address: whatever was laid on him goes back into the post. Frames 0 1: the letter turns and flies on."""
    def build(m, f):
        with m.turned(place((0, 9, 0), z=(-6, 5)[f], y=(0, 12)[f])):
            m.brick('e', (-8.6, -5.6, -.5), (8.6, 5.6, .5), 'paper', {'north': 'paper', 'south': '@envelope'})
            m.brick('st', (-7.8, 1.6, -.75), (-4.6, 4.9, -.4), 'ink_red')
            m.badge('sti', '@gold_crown', (-6.2, 3.2, -.85), 2.6, .25)
            for i, (x0, x1) in enumerate(((7.6, 2.2), (7.6, 3.4), (7.6, 1.2))):
                m.brick(f'a{i}', (x1, 3.6 - i * 1.2, -.62), (x0, 4.0 - i * 1.2, -.48), 'ink')
            with m.turned(place((.4, -2.2, -.7), z=8)):
                w = m.words('w', 'WRONG ADDRESS', (0, 0, 0), 1.35, 'ink_red', .3)
                for s in (-1, 1):
                    m.brick(f'h{s}', (-w / 2 - .7, s * 1.25 - .15, -.15), (w / 2 + .7, s * 1.25 + .15, .15), 'ink_red')
                    m.brick(f'v{s}', (s * (w / 2 + .6) - .15, -1.25, -.15), (s * (w / 2 + .6) + .15, 1.25, .15), 'ink_red')
            arrow_line(m, 'r', [(-9.8, 5, .6), (-13, 1, .6), (-12, -5, .6), (-5, -7.6, .6), (3, -7.4, .6)], 1.3, 'gold_bright', 2.7, n=9)
    return frames('delivered to the wrong address', 2, build)


@mentor
def lesson():
    """Lesson: a small blackboard on an easel. Every fourth blow lies the wrong way."""
    m = Thing('a blackboard')
    with m.turned(place((0, 0, 0), x=-9)):
        m.brick('b', (-11, 9.5, -.5), (11, 20.5, .5), 'black_edge', {'north': '@words_lesson'})
        for s in (-1, 1):
            m.brick(f'h{s}', (-11.8, 15 + s * 5.8 - .6, -.9), (11.8, 15 + s * 5.8 + .6, .9), 'wood')
            m.brick(f'v{s}', (s * 11.3 - .6, 9, -.8), (s * 11.3 + .6, 21, .8), 'wood')
            m.slab(f'l{s}', (s * 6.4, 26, .4), (s * 11, 0, -.6), 1.2, 1.2, (0, 0, -1), 'wood')
        m.brick('tray', (-10, 7.8, -2.2), (10, 8.6, .4), 'wood')
        m.brick('chalk', (3, 8.6, -1.7), (5.4, 9.1, -1.2), 'paper')
        m.brick('spong', (-6.4, 8.6, -1.9), (-3.4, 9.9, -.7), 'velvet')
        m.brick('cross', (-7, 24.4, -.2), (7, 25.4, .9), 'wood')
        m.stud('kn', (0, 24.9, -.6), 1.1, 'gold')
    m.slab('back', (0, 25, 4.4), (0, 0, 12), 1.2, 1.2, (0, 0, 1), 'wood')
    return m


@mentor
def pupil_cap():
    """The pupil's cap, with a gold tassel. Worn on the head of whoever is taught."""
    m = Thing('a scholar\'s cap')
    with m.turned(place((0, 0, 0), x=-5, z=5)):
        m.brick('band', (-4.5, -2.2, -4.5), (4.5, .8, 4.5), 'robe')
        m.brick('rim', (-4.7, -2.3, -4.7), (4.7, -1.6, 4.7), 'gold')
        with m.turned(place((0, 1.2, 0), y=45)):
            m.brick('board', (-6.4, -.4, -6.4), (6.4, .4, 6.4), 'black_edge')
            for s in (-1, 1):
                m.brick(f'ea{s}', (s * 6.2 - .3, -.55, -6.6), (s * 6.2 + .3, .55, 6.6), 'gold')
                m.brick(f'eb{s}', (-6.6, -.54, s * 6.2 - .3), (6.6, .54, s * 6.2 + .3), 'gold')
        m.stud('b', (0, 1.9, 0), .8, 'gold_bright')
        m.thread('s', [(0, 2, 0), (4.6, 1.9, -1.2), (8.2, 1.4, -2.0), (8.8, -1.6, -2.1)], .4, 'gold_bright')
        m.limb('t', [(8.8, -1.4, -2.1), (8.9, -5.0, -2.1)], .5, 1.1, 'gold_bright', 6, n=2)
    return m


# ------------------------------------------------------------------ Majesty

@mentor
def majesty():
    """Majesty: what stands behind him while everybody kneels: rays of ruled gold and a crown over them, 4 blocks wide. Frames 0 1 2 turn."""
    def build(m, f):
        c = V((0, 22, 6))
        for i in range(24):
            a = (i + f / 3) / 24 * TAU
            d = V((math.sin(a), math.cos(a), 0))
            long = (30, 19, 24, 16)[i % 4] + 1.4 * math.sin(f * 2.1 + i)
            m.ray(f'r{i}', c + d * 11, c + d * long, (4.0, 2.0)[i % 2], ('gold', 'light_gold')[i % 2], .7, parts=4)
        for i in range(24):
            a0, a1 = i / 24 * TAU, (i + 1) / 24 * TAU
            for q, (r, w, look) in enumerate(((11.6, 1.8, 'gold'), (9.6, .6, 'light_gold'), (14, .5, 'silver'))):
                p, e = (c + V((math.sin(a) * r, math.cos(a) * r, -.3 * q)) for a in (a0, a1))
                m.slab(f'o{q}{i}', p, e, w, .9, (0, 0, -1), look, ext=.1)
        for i in range(9):                                               # the page of law behind his head
            y = (i - 4) * 2.1
            half = math.sqrt(9.2 ** 2 - y * y)
            m.brick(f'l{i}', (-half, 22 + y - .25, 6.2), (half * (1 if i % 3 else .7), 22 + y + .25, 6.7), 'gold_dark')
        m.badge('crown', '@gold_crown', (0, 38, 4.8), 13, 1.6)
    return frames('majesty', 3, build)


@mentor
def kneel():
    """What presses somebody down on one knee: a yoke of ruled stone on the shoulders. Frames 0 comes down, 1 lies on them. The ground gives under it."""
    def build(m, f):
        y = (31, 21.6)[f]
        m.brick('y', (-13, y, -3.4), (13, y + 4.4, 3.4), 'ruled_stone')
        for s in (-1, 1):
            m.brick(f'e{s}', (s * 13 - 1, y - .6, -4), (s * 13 + 1, y + 5, 4), 'gold')
            m.chain(f'c{s}', [(s * 13, y, 0), (s * 13.4, y - 8, 0)], 1.3, .5, 'iron', 5)
            lathe(m, f'w{s}', [(1.4, y - 8), (2.8, y - 9), (3.2, y - 13), (2.6, y - 13.6)], 'gold_dark', 8, cx=s * 13.4)
            lid(m, f'wl{s}', (s * 13.4, y - 13.6, 0), 2.6, 'gold_dark', (0, -1, 0), 8)
        m.badge('cr', '@gold_crown', (0, y + 2.2, -3.7), 5, .8)
        for i in range(6):
            x = (i - 2.5) * 4.2
            m.slab(f'l{i}', (x, y + 5 + (9, 3)[f] + (i * 5) % 4, 0), (x, y + 5, 0), .7, .5, (0, 0, -1), 'light_gold')
        ground_cracks(m, 'g', 8, (3, 17)[f], (.4, 1.8)[f], 'black_stone', 4)
        ground_ring(m, 'o', (4, 15)[f], .9, 'light_gold', 24, .3, .3, .3)
    return frames('on one knee', 2, build)


# ------------------------------------------------------------------ Bring the House Down

@mentor
def house_falls():
    """Bring the House Down: what held it up was an agreement. 8 blocks wide: the ruled line snaps and beams, stones and roof come down. Frames 0 to 3."""
    def build(m, f):
        k = (0, .3, .72, 1.0)[f]
        rnd = np.random.RandomState(23)
        ground_cracks(m, 'g', 11, 62 * (.35, .8, 1, 1)[f], 5, 'black_stone', 8, y=.4, depth=.8, kinks=6)
        ground_cracks(m, 'gg', 11, 44 * (.35, .8, 1, 1)[f], 2, 'gold', 8, y=.9, depth=.4, kinks=6)
        n = 0
        for w in range(4):                                               # four corners of masonry that lean in and break up
            a = (w + .5) / 4
            for i in range(4):
                for j in range(6):
                    d = rnd.rand(4) - .5
                    side = (i - 1.5) * 9.5 + (4.7 if j % 2 else 0)
                    with m.turned(place((0, 0, 0), y=-a * 360)):
                        home = V((side, 4 + j * 7, -50 + 0 * j))
                        land = V((side * 1.3 + d[0] * 26, 3 + abs(d[1]) * 5 + (3 - abs(i - 1.5)) * 2, -50 + (6 + j * 6.4) + d[2] * 14))
                        p = lerp(home, land, k ** 1.5) + (0, 0, 0)
                        with m.turned(place(tuple(p), x=k * (70 + 150 * d[0]), y=k * 120 * d[1], z=k * 160 * d[2])):
                            m.brick(f's{n}', (-4.6, -3.4, -3.4), (4.6, 3.4, 3.4), ('rubble', 'black_stone', 'rubble', 'black_edge')[rnd.randint(4)])
                    n += 1
        for i in range(8):                                               # beams of the roof
            a = i / 8 + .05
            d = rnd.rand(3) - .5
            p0, p1 = polar(a, 52, 47), polar(a + .5, 6, 62)
            q0, q1 = polar(a, 40 + 16 * d[0], 4), polar(a + d[1] * .3, 8, 12 + 14 * abs(d[2]))
            m.slab(f'b{i}', lerp(p1, q1, k ** 1.4), lerp(p0, q0, k ** 1.4), 3.6, 3.6, (0, 1, 0), 'wood')
        for i in range(14):                                              # the line that was the agreement
            a0, a1 = i / 14, (i + .96) / 14
            drop = 47 * (1 - (k * 1.15) ** 2) if k < .9 else 1
            d = rnd.rand(2) - .5
            m.slab(f'l{i}', polar(a0, 56 + d[0] * 20 * k, max(1, drop + d[1] * 14 * k)), polar(a1, 56 - d[1] * 20 * k, max(1, drop - d[0] * 14 * k)), 1.4, 1.0, (0, 1, 0), 'light_gold')
        clumps(m, 'd', [(polar(i / 12, 46 + (i % 3) * 7, 5), 1 + (3, 8, 13, 9)[f] * (.7 + .3 * (i % 2))) for i in range(12)], 'dust_air', 6)
    return frames('what held it up was an agreement', 4, build)


@mentor
def buried():
    """Whoever stood there is buried up to the chest: a heap of rubble and beams, hollow in the middle."""
    m = Thing('buried under a house')
    rnd = np.random.RandomState(41)
    for q, (r, y, n, s) in enumerate(((13.5, 2.4, 11, 7), (10.4, 7, 9, 6.4), (8.4, 11.8, 7, 5.4))):
        for i in range(n):
            d = rnd.rand(4) - .5
            with m.turned(place(tuple(polar((i + .5 * (q % 2)) / n + d[3] * .04, r + d[0] * 2, y + d[1] * 1.4)), x=d[1] * 90, y=d[2] * 180, z=d[0] * 90)):
                m.brick(f's{q}{i}', (-s * .55, -s * .42, -s * .5), (s * .55, s * .42, s * .5), ('rubble', 'black_stone', 'rubble', 'black_edge')[rnd.randint(4)])
    for i, (a, b, y0, y1) in enumerate(((.05, .36, 1, 19), (.55, .8, 1, 16), (.3, .02, 12, 15))):
        m.slab(f'b{i}', polar(b, 9, y1), polar(a, 18, y0), 2.4, 2.4, (0, 0, -1), 'wood', ext=1)
    clumps(m, 'd', [(polar(i / 6 + .08, 14 + i % 2 * 2, 2), 3.4) for i in range(6)], 'dust', 2, dent=.3, tall=.6)
    return m


@mentor
def rubble():
    """Loose pieces that fly: a stone, a splinter of a beam, a wrong tile. Frame n = which."""
    def build(m, f):
        with m.turned(place((0, 4, 0), x=18, y=24, z=12)):
            if f == 0:
                ball(m, 's', (0, 0, 0), 3.8, 'rubble', 6, 3, .3, 4, .8)
            elif f == 1:
                m.brick('b', (-1.3, -4.6, -1.1), (1.3, 3, 1.1), 'wood')
                for i in range(3):
                    m.ray(f'r{i}', ((i - 1) * .8, 2.6, 0), ((i - 1) * 1.0, 4.4 + (i * 2) % 3, 0), 1.0, 'wood_light', 1.6)
            else:
                m.tile('t', (0, 0, 0), 6, face='@tile_wrong', rear='@tile_right', thick=1.1)
    return states('loose pieces', 3, build)


# ------------------------------------------------------------------ Frenzy

DIE = (  # what one of the eight faces of the die says, in the order of the table in the design
    ('flower', 'a bunch of flowers, or twice as much'), ('bird', 'white doves'), ('glass', 'three seconds late, or it costs nothing'), ('turned', 'it turns on its own side'),
    ('heart', 'it heals'), ('rocket', 'fireworks'), ('twice', 'twice'), ('bucket', 'cold water'),
)


@mentor
def frenzy_die():
    """The die of Frenzy: eight sides of black stone, and one of them comes up. Frame n: side n is up front (flower, bird, glass, turned, heart, rocket, twice, bucket)."""
    ways = [V((x, y, z), float) for y in (1, -1) for x, z in ((1, -1), (-1, -1), (-1, 1), (1, 1))]
    R = 9.0

    def build(m, f):
        n0 = unit(ways[f])
        up0 = V((0, math.copysign(1, ways[f][1]), 0))
        # the turn that brings side f to the front, its point up
        to = front_to((0, 0, 0), n0, up0)
        back = np.eye(4)
        back[:3, :3] = to[:3, :3].T
        back[:3, 3] = (0, 10, 0)
        with m.turned(back):
            for i, w in enumerate(ways):
                n, s = unit(w), math.copysign(1, w[1])
                far = R / math.sqrt(3)
                side = R * math.sqrt(2)
                with m.turned(front_to(tuple(n * far), n, (0, s, 0))):
                    high = side * math.sqrt(3) / 2
                    rows = 7
                    for r in range(rows):                                # a triangle, point up, its middle at 0
                        y0, y1 = -high / 3 + high * r / rows, -high / 3 + high * (r + 1) / rows
                        half = side / 2 * (1 - (r + .5) / rows)
                        m.brick(f'f{i}{r}', (-half - .1, y0, -.12), (half + .1, y1, .5), 'black_stone')
                    for q, (a, b) in enumerate((((-side / 2, -high / 3), (side / 2, -high / 3)), ((-side / 2, -high / 3), (0, high * 2 / 3)), ((side / 2, -high / 3), (0, high * 2 / 3)))):
                        m.slab(f'e{i}{q}', (a[0], a[1], .05), (b[0], b[1], .05), .75, .75, (0, 0, -1), 'gold')
                    m.badge(f'i{i}', '@gold_' + DIE[i][0], (0, -.3, -.3), 6.2, .5)
            for i, p in enumerate(((R, 0, 0), (-R, 0, 0), (0, R, 0), (0, -R, 0), (0, 0, R), (0, 0, -R))):
                m.stud(f'c{i}', p, .9, 'gold_bright')
    return states('the die of Frenzy', 8, build)


@mentor
def flowers():
    """A bunch of flowers instead of whatever was meant. It bursts out of their hands."""
    m = Thing('a bunch of flowers')
    rnd = np.random.RandomState(8)
    for i, look in enumerate(('petal_red', 'petal_sun', 'petal_blue', 'petal_white', 'petal_violet', 'petal_pink', 'petal_sun', 'petal_red', 'petal_white')):
        a = i / 8 if i < 8 else 0
        r = 4.4 + 1.2 * (i % 2) if i < 8 else 0
        head = polar(a, r, 13.6 + 1.6 * (i % 2) if i < 8 else 16.4)
        m.limb(f's{i}', [(head[0] * .1, 1 + rnd.rand(), head[2] * .1), head * (.4, .55, .4), head], .3, .26, 'stem', 4, n=3)
        n = unit(V((head[0], 9, head[2])))
        with m.turned(place((0, 0, 0))):
            side = unit(np.cross(n, (0, 0, 1)))
            other = np.cross(n, side)
            for j in range(6):
                b = j / 6 * TAU + i
                d = side * math.cos(b) + other * math.sin(b)
                m.slab(f'p{i}{j}', head + d * 2.5 + n * .5, head + d * .3, 1.7, .3, n, look)
            m.stud(f'h{i}', head + n * .35, .75, 'petal_sun' if look != 'petal_sun' else 'wood')
    for i in range(6):
        a = i / 6 + .08
        m.ray(f'l{i}', polar(a, 1.2, 5.6), polar(a, 6.4, 10 - i % 2), 2.6, 'stem', .25, polar(a, -.4, 1), parts=4)
    lathe(m, 'paper', [(3.6, 8.6), (2.3, 5), (.9, 1.0), (1.4, -.4)], 'ruled_paper', 8, back='paper')
    m.ring_of('tie', (0, 3.4, 0), 1.9, 1.0, .5, 'gold', 8)
    for s in (-1, 1):
        m.limb(f'b{s}', [(0, 3.4, -2.0), (s * 2.0, 4.6, -2.4), (s * 1.9, 2.8, -2.3), (0, 3.4, -2.0)], .3, .3, 'gold_bright', 4, n=5)
    return m


@mentor
def dove():
    """A white dove. Frames 0 to 3: its wings beat. It flies to the front."""
    def build(m, f):
        a = math.radians((52, 14, -28, 6)[f])
        m.limb('body', [(0, 5.0, 4.4), (0, 5.4, 1.4), (0, 6.2, -2.2), (0, 7.6, -4.2)], 1.0, 1.5, 'dove', 7, n=5)
        ball(m, 'breast', (0, 5.6, -1.4), 2.3, 'dove', 8, 4, tall=.95)
        ball(m, 'head', (0, 8.0, -4.4), 1.5, 'dove', 7, 4)
        m.fang('beak', (0, 7.8, -5.6), (0, -.15, -1), 1.3, .8, 'orange', parts=1)
        for s in (-1, 1):
            m.brick(f'eye{s}', (s * 1.35 - .15, 8.1, -5.2), (s * 1.35 + .15, 8.6, -4.7), 'ink')
            root = V((s * 1.5, 6.8, -1.6))
            up = lambda q, k=1.0: V((s * math.cos(a * k) * q, math.sin(a * k) * q, 0))
            for i in range(6):                                           # feathers from the shoulder outward
                q = 1.0 + i * 1.5
                at = root + up(q) + (0, 0, -.2 + .12 * i * i * .3)
                n = V((-s * math.sin(a), math.cos(a), 0))
                m.slab(f'w{s}{i}', at + (up(1.0, .8)) * .9 + (0, 0, 4.8 - .34 * i), at + (0, 0, -.6), 1.8, .32, n, 'dove' if i % 2 else 'dove_shade', ext=.05)
            m.limb(f'arm{s}', [root, root + up(4.6) + (0, 0, -.9), root + up(9.2) + (0, 0, .4)], .75, .3, 'dove', 5, n=4)
        for i in range(5):
            x = (i - 2) * .95
            m.slab(f't{i}', (x * 1.7, 4.8, 9.4 - abs(i - 2) * .4), (x * .4, 5.0, 4.0), 1.2, .25, (0, 1, 0), 'dove' if i % 2 else 'dove_shade')
        m.thread('twig', [(-1.6, 7.4, -6.4), (0, 7.5, -6.5), (1.8, 7.9, -6.3)], .25, 'stem')
    return frames('a white dove', 4, build)


@mentor
def firework():
    """Fireworks, very pretty. Frames 0 1 2: a burst that opens and fades, 5 blocks wide."""
    def build(m, f):
        k = (.25, .75, 1.0)[f]
        rnd = np.random.RandomState(3)
        looks = ('petal_red', 'light_gold', 'petal_blue', 'light', 'petal_violet', 'light_silver')
        for i in range(34):
            y = 1 - 2 * (i + .5) / 34
            a = i * 2.39996
            d = V((math.cos(a) * math.sqrt(1 - y * y), y, math.sin(a) * math.sqrt(1 - y * y)))
            far = 38 * k * (.75 + .3 * rnd.rand())
            drop = V((0, -5 * k * k * (f == 2), 0))
            w = (2.4, 1.8, .9)[f]
            m.slab(f'r{i}', V((0, 20, 0)) + d * far + drop, V((0, 20, 0)) + d * far * (.2, .5, .8)[f] + drop * .6, w, w * .7, np.cross(d, (.3, .9, .2)), looks[i % 6])
            m.stud(f's{i}', V((0, 20, 0)) + d * (far + 2) + drop, w * .8, looks[(i + 1) % 6])
        ball(m, 'c', (0, 20, 0), (6, 3, .3)[f], 'light', 6, 3)
    return frames('fireworks', 3, build)


@mentor
def cold_water():
    """Cold water, from above, on the caster. Frames 0 the bucket hangs, 1 tips, 2 pours, 3 splashes."""
    def build(m, f):
        a = (0, 62, 118, 128)[f]
        with m.turned(place((0, 34, 0), z=a)):
            lathe(m, 'b', [(5.6, 5), (5.0, 0), (4.2, -6)], 'silver', 10, back='silver_dark')
            lid(m, 'bb', (0, -6, 0), 4.2, 'silver_dark', (0, -1, 0), 10)
            lid(m, 'bw', (0, (3.6, 3.6, -3, -5.6)[f], 0), (5.2, 5.2, 4.4, 4.1)[f], 'water', segs=10)
            for y, r in ((4.8, 5.8), (-4.8, 4.6)):
                m.ring_of(f'r{y}', (0, y, 0), r, .8, .5, 'iron', 14)
            m.limb('h', [(5.6, 4.6, 0), (4.0, 10, 0), (-4.0, 10, 0), (-5.6, 4.6, 0)], .35, .35, 'iron', 5, n=8)
        x0 = (5, 6, 5, 4)[f]
        top, low = (33.9, 32, 30, 24)[f], (33.8, 26, 3, .6)[f]
        for i in range(5):
            u = (i - 2) / 2
            m.limb(f'w{i}', [(x0 + u * .6, top, u * 1.4), (x0 * .55 + u * 1.6, (top + low) / 2 + 1, u * 2.4), (u * 3.6, low, u * 2.2 * (-1) ** i)], (.1, .8, 1.5, .7)[f], (.1, .5, 1.7, 1.0)[f], 'water', 5, n=5)
        for i in range(12):
            q = i / 12
            r = (.1, .1, 6, 14)[f]
            m.ray(f's{i}', polar(q, r * .4, .3), polar(q, r, (.4, .4, 5, 7)[f] * (.7 + .3 * (i % 3))), (.1, .1, 1.8, 2.4)[f], 'water', .4, polar(q, 1, .5), parts=3, end=.1)
        for i in range(3):
            m.panel(f'p{i}', (0, .15 + i * .05, 0), polar(i / 6, 1), (0, 1, 0), (.1, .1, 9, 19)[f] * 1.0, (.1, .1, 9, 19)[f], 'water')
    return frames('cold water', 4, build)


@mentor
def riot():
    """Riot: a torn banner under which nobody is on anybody's side. Frames 0 1 wave."""
    def build(m, f):
        s = (-1, 1)[f]
        m.limb('pole', [(0, 0, 0), (0, 46, 0)], .9, .8, 'wood', 8, n=2)
        m.ray('tip', (0, 45.4, 0), (0, 52, 0), 3.4, 'gold', 1.0, parts=4)
        m.stud('kn', (0, 45.4, 0), 1.6, 'gold_dark')
        m.slab('arm', (-13, 42.4, -.6), (13, 42.4, -.6), 1.2, 1.2, (0, 0, -1), 'gold')
        rnd = np.random.RandomState(12)
        for side, look in ((1, 'velvet'), (-1, 'silver')):               # torn down the middle: two colours
            for i in range(6):
                x0, x1 = side * (1.0 + 1.95 * i), side * (1.0 + 1.95 * (i + 1))
                long = 25 - (i * 7) % 5 - 3 * rnd.rand() - (7 if i == 0 else 0)
                pts = [V(((x0 + x1) / 2 + side * .5 * q * (i == 0), 42 - long * q / 4, -.9 + s * 1.5 * math.sin(q * 1.3 + i * .7 + side) * q / 4)) for q in range(5)]
                for q in range(4):
                    m.slab(f'b{side}{i}{q}', pts[q + 1], pts[q], 2.02, .35, (0, 0, -1), look, ext=.05)
                m.ray(f'e{side}{i}', pts[4], pts[4] + (0, -2.2, 0), 1.9, look, .35)
        arrow_line(m, 'a1', [(10, 36, -2.6), (4, 33.4, -2.8), (-6, 33.4, -2.6)], 1.3, 'gold_bright', 2.6, n=6)
        arrow_line(m, 'a2', [(-10, 26, -2.6), (-4, 28.6, -2.8), (6, 28.6, -2.6)], 1.3, 'ink', 2.6, n=6)
    return frames('nobody is on anybody\'s side', 2, build)


@mentor
def frenzied_blood():
    """Frenzied Blood: dark red fire that beats round a body like a second heart. Frames 0 1 2. Put it on whoever has it."""
    def build(m, f):
        beat = (0, 1.0, .45)[f]
        for i in range(11):
            a = i / 11
            y = 4 + (i * 9) % 23
            r = 8.6 + 1.6 * beat
            root = polar(a, r - 1.5, y)
            mid = polar(a + .03, r + 1.4, y + 3.4 + beat)
            tip = polar(a + .05 * (1 if i % 2 else -1), r + .6, y + 8 + 3 * beat + i % 3)
            m.limb(f'f{i}', [root, mid, tip], 1.9 + .5 * beat, .15, 'ember', 5, n=4)
            m.limb(f'g{i}', [root + polar(a, 1, 0) * .6, mid + polar(a, 1, 0) * .5, lerp(mid, tip, .6)], .9, .1, 'flame_soul', 4, n=3)
        for i in range(3):                                               # veins that run round him
            pts = [polar(i / 3 + j * .07, 7.8 + .9 * beat, 3 + j * 2.8) for j in range(10)]
            m.limb(f'v{i}', pts, .5 + .3 * beat, .3, 'ink_red', 5, n=11)
        m.badge('h', '@red_heart', (0, 18, -10.4 - beat), 6 + 2 * beat, 1.4)
    return frames('blood that has lost its patience', 3, build)


@mentor
def frenzied_things():
    """Frenzied Things: an arrow, a potion and a block of wall that have seen their owner. Frames 0 1. They hang over whoever owns them."""
    def build(m, f):
        s = (-1, 1)[f]
        def eyes(name, c, gap, r=1.0):
            for q in (-1, 1):
                m.brick(f'{name}w{q}', (c[0] + q * gap - r, c[1] - r * .8, c[2] - .3), (c[0] + q * gap + r, c[1] + r * .8, c[2] + .1), 'paper')
                m.brick(f'{name}p{q}', (c[0] + q * gap - r * .4, c[1] - r * .6, c[2] - .5), (c[0] + q * gap + r * .4, c[1] + r * .4, c[2] - .2), 'ink_red')
                with m.turned(place((c[0] + q * gap, c[1] + r * 1.0, c[2] - .35), z=q * -24)):
                    m.brick(f'{name}b{q}', (-r * 1.1, -.25, -.25), (r * 1.1, .25, .2), 'ink')
        with m.turned(place((11, 13 + s, 0), z=-18 + 6 * s)):            # a flask
            lathe(m, 'fl', [(1.1, 5.4), (1.1, 3), (3.2, .8), (3.6, -1.6), (2.4, -3.8)], 'glass_rose', 9)
            lathe(m, 'fw', [(2.6, .4), (3.1, -1.6), (2.1, -3.4)], 'ember', 9)
            lathe(m, 'fc', [(1.3, 6.8), (1.4, 5.2)], 'wood', 8)
            lid(m, 'fct', (0, 6.8, 0), 1.3, 'wood', segs=8)
            eyes('fe', (0, -.9, -3.5), 1.4)
        with m.turned(place((0, 18 - s, 0), z=9 * s)):                   # a block of wall
            m.brick('w', (-4.4, -4, -4), (4.4, 4, 4), 'rubble')
            for i, (y, xs) in enumerate(((-1.4, (-1.5,)), (1.4, (1.7,)))):
                m.brick(f'wl{i}', (-4.45, y - .25, -4.12), (4.45, y + .25, 4.1), 'black_stone')
            eyes('we', (0, .6, -4.1), 2.0, 1.3)
            for q in range(4):
                m.fang(f'wt{q}', ((q - 1.5) * 1.5, -1.6, -4.1), (0, -1, 0), 1.6, 1.2, 'fang', parts=1)
        with m.turned(place((-11, 13 + s, 0), z=20 - 6 * s)):            # an arrow
            m.limb('as', [(0, 7, 0), (0, -4, 0)], .55, .55, 'wood_light', 6, n=1)
            m.ray('ah', (0, -3.6, 0), (0, -8.4, 0), 3.6, 'silver', 1.0, parts=4)
            for q in (-1, 1):
                m.slab(f'af{q}', (q * 1.3, 7.8, 0), (q * .8, 4, 0), 1.6, .3, (0, 0, -1), 'dove')
            eyes('ae', (0, -5.0, -.7), .85, .7)
    return frames('things that turn on their owner', 2, build)


@mentor
def frenzied_sky():
    """Frenzied Sky: a black cloud, 6 blocks wide, that throws lightning, fire and anvils. Frames 0 1 2. It hangs at its foot's height."""
    def build(m, f):
        rnd = np.random.RandomState(9)
        for i in range(11):
            a, r = rnd.rand(), 30 * math.sqrt(rnd.rand())
            ball(m, f'c{i}', tuple(polar(a, r, 36 + rnd.rand() * 6) + (math.sin(f * 2 + i), 0, 0)), 10 + 4 * rnd.rand(), 'black_rough' if i % 3 else 'smoke', 8, 4, .16, i, .62)
        for b in range(3):                                               # lightning
            on = 1 if b == f else .18
            at = polar(b / 3 + .08, 20, 0)
            pts = [p * (1, 1, 1) + at + (0, 15, 0) for p in crack_line(40 + b, 34, 11, 7)]
            m.crack(f'l{b}', pts, 2.6 * on, 'light_gold', 1.0 * on, power=.3)
            m.crack(f'k{b}', [p + (0, 0, -.5 * on) for p in pts], 1.2 * on, 'light', 1.0 * on, power=.3)
        for i in range(4):                                               # fire that drips
            p = polar(i / 4 + .2, 14 + i * 3, 26 - ((f * 9 + i * 7) % 27))
            m.limb(f'f{i}', [p, p + (0, 3, 0), p + (.6, 8, .4)], 2.2, .2, 'flame', 6, n=3)
        p = V((2, 26 - 11 * f, -6))                                      # and an anvil
        with m.turned(place(tuple(p), z=9 * (f - 1), y=20)):
            m.brick('a0', (-4, 0, -3.4), (4, 1.6, 3.4), 'iron')
            m.brick('a1', (-2.2, 1.6, -2), (2.2, 4.6, 2), 'iron')
            m.brick('a2', (-5.4, 4.6, -3), (4.6, 8, 3), 'iron')
            m.ray('a3', (-5, 6.6, 0), (-9.4, 7.2, 0), 2.8, 'iron', 4, parts=3)
    return frames('a frenzied sky', 3, build)


@mentor
def burn_out():
    """Burn Out: a candle that burns at both ends. Over whoever has to cast everything at once. Frames 0 long to 3 a stump."""
    def build(m, f):
        long = (13, 9.4, 5.8, 2.4)[f]
        c = V((0, 11, 0))
        with m.turned(place(tuple(c), z=68)):
            m.limb('w', [(0, -long / 2, 0), (0, long / 2, 0)], 1.7, 1.7, 'candle', 8, n=2)
            for s in (-1, 1):
                lathe(m, f'm{s}', [(1.9, s * long / 2 + .5), (2.2, s * long / 2 - .3)], 'candle', 8)
                m.limb(f'k{s}', [(0, s * long / 2, 0), (0, s * (long / 2 + 1.4), 0)], .22, .2, 'ink', 4, n=1)
        d = V((-math.sin(math.radians(68)), math.cos(math.radians(68)), 0))
        for s in (-1, 1):
            tip = c + d * s * (long / 2 + 1.2)
            sway = (.4, -.5, .5, -.3)[f] * s
            m.limb(f'fa{s}', [tip + (0, -.7, 0), tip + (0, 1.6, 0), tip + (sway, 5.6 + f * .8, 0)], 1.7, .1, 'flame', 7, n=5, power=.8)
            m.limb(f'fb{s}', [tip + (0, -.4, 0), tip + (0, 1.2, 0), tip + (sway * .6, 3.4 + f * .5, 0)], .95, .1, 'light', 5, n=3)
        for i in range(5):                                               # wax that drips
            x = (i - 2) * long / 6
            p = c + d * x + (0, -1.5, 0)
            m.limb(f'd{i}', [p, p + (0, -1.4 - (i * 3) % 4 * .7, 0)], .5, .65, 'candle', 5, n=2)
            ball(m, f'e{i}', tuple(p + (0, -4 - (i * 5) % 7 - f * .6, 0)), .55, 'candle', 5, 3)
        m.ring_of('r', tuple(c), 2.3, 1.0, .7, 'gold', 10, tuple(d))
    return frames('a candle that burns at both ends', 4, build)


@mentor
def spill():
    """Spill: he tips over the box in which he kept his Disorder, and the tiles run out over everybody. Frames 0 tips, 1 pours, 2 has spread, 8 blocks wide."""
    def build(m, f):
        k = (.12, .55, 1.0)[f]
        rnd = np.random.RandomState(14)
        for i in range(44):
            a, q = rnd.rand(), rnd.rand()
            d = rnd.rand(3) - .5
            r = 6 + 56 * k * math.sqrt(q)
            y = 1 + (1 - k) * 10 * (1 - q) + 14 * math.sin(math.pi * min(1, (r / 62) + .15)) * (f == 1) * rnd.rand()
            with m.turned(place(tuple(polar(a, r, y)), x=d[0] * 200 * (1 - k * .8), y=d[1] * 360, z=d[2] * 200 * (1 - k * .8))):
                m.tile(f't{i}', (0, 0, 0), 5.6 + 2.6 * rnd.rand(), up='top', face='@tile_wrong' if i % 4 else '@tile_red', rear='@tile_right', thick=.9)
        ground_ring(m, 'o', 8 + 56 * k, 1.8, 'gold', 36, .4, .5, .35, 5)
        with m.turned(place((0, 9 + 2 * (1 - k), 6), x=-(35 + 70 * k))):  # the box
            for i, (lo, hi) in enumerate((((-7, 0, -7), (7, 1, 7)), ((-7, 0, -7), (-6, 9, 7)), ((6, 0, -7), (7, 9, 7)), ((-7, 0, -7), (7, 9, -6)), ((-7, 0, 6), (7, 9, 7)))):
                m.brick(f'b{i}', lo, hi, 'black_stone')
            for i, z in enumerate((-7, 7)):
                m.brick(f'bg{i}', (-7.4, 8.2, z - .5), (7.4, 9.2, z + .5), 'gold')
                m.brick(f'bh{i}', (z - .5, 8.2, -7.4), (z + .5, 9.2, 7.4), 'gold')
            m.badge('bc', '@gold_crown', (0, 4.6, -7.3), 7, .7)
    return frames('all of it, over everybody', 3, build)
