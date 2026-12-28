"""Shelf 'ends': the Desire Priest. END: what Pronounce the End does, one model for each desire (end_NAME), the sentence itself and Strip Reason.
All stand round a body 1 block wide and 2 tall, feet at y 0, unless a model says otherwise. A new desire's end is one more function here.
"""
import math

import numpy as np

import textures  # noqa: F401
from kit import TAU, V, Thing, add, ball, facing, frames, lathe, lerp, lid, place, shelf, through, unit

from street import bloom, coin_shape, hand, laurel_ring, tree_sign

ends = shelf('ends')


def flipped(made):
    """Frames that are not the same pieces: the game shows them one after another, never .smooth()."""
    made[0].flip = True
    return made


@ends
def sentence():
    """Pronounce the End: over the one who is sentenced, a seal closes and a hand comes down (pivot at its middle, y 16; 2 blocks wide).
    Frames 0 the hand raised, 1 half, 2 down on the seal."""
    def build(m, f):
        m.ring_of('a', (0, 8, 0), 15, 1.2, .8, 'gold', 36)
        m.ring_of('b', (0, 8, 0), 11, .7, .6, 'gold_dark', 28)
        for i in range(8):
            a = TAU * i / 8
            coin_shape(m, f'c{i}', (math.sin(a) * 13, 8, -math.cos(a) * 13), 1.5, .6)
        with m.turned(place((0, 8, 0), x=90, about=(0, 0, 0))):
            tree_sign(m, 'sign', (0, 0, 0), 2.0, 'gold_bright', 0)
        high = (30, 19, 10)[f]
        hand(m, 'h', (0, high + 12, 3), (0, -1, -.25), (0, -.2, -1), 17, 'wood_face', (.0, .1, .2)[f])
        m.limb('arm', [(0, high + 26, 7), (0, high + 17, 4.4), (0, high + 12, 3)], 3.6, 2.6, 'cloth_black', 8)
        m.ring_of('cuff', (0, high + 13, 3.2), 3.4, 1.4, 1.0, 'gold', 14, tilt=(0, 1, .3))
    return frames('the sentence', 3, build)


@ends
def end_greed():
    """Greed: it turns to gold from the hands up. Frames 0 the hands and feet, 1 to the chest, 2 whole, with gold heaped round it."""
    def build(m, f):
        top = (10, 22, 34)[f]
        rnd = np.random.RandomState(12)
        for i in range(120):
            a = i * 2.39996
            y = 34 * ((i + .5) / 120)
            arm = 12 < y < 24 and abs(math.sin(a)) > .7
            r = 8.6 if arm else (5.6 if y > 24 else 4.6)
            grown = y <= top or (arm and y < 17 and f == 0)
            at = V((math.sin(a) * r, y, -math.cos(a) * r * (.62 if y < 24 else 1.0)))
            out = unit((math.sin(a), .25, -math.cos(a)))
            size = (3.2 + rnd.rand() * 2.0) if grown else .02
            with m.turned(facing(at, out, i * 67)):
                m.fang(f'g{i}', (0, -.6, 0), (rnd.rand() - .5, 1, rnd.rand() - .5), size * .75, size, ('gold', 'gold', 'gold_bright', 'gold_dark')[i % 4], parts=1, thick=.7)
        for i in range(26):
            a, far = i * 2.39996, 6 + (i % 5) * 2.2
            with m.turned(place((math.sin(a) * far, .5 + (i % 3) * .5 * f, -math.cos(a) * far), x=90 + i * 11 % 30 - 15, y=i * 53, about=(0, 0, 0))):
                coin_shape(m, f'c{i}', (0, 0, 0), (.02, .9, 1.9)[f], .7)
    return frames('gold from the hands up', 3, build)


@ends
def end_gluttony():
    """Gluttony: its hunger finds nothing else: empty plates and thorned root go round it and close. Frames 0 wide, 1 nearer, 2 closed."""
    def build(m, f):
        r = (20, 14, 8.4)[f]
        for i in range(7):
            a = TAU * i / 7 + f * .5
            y = 14 + math.sin(i * 2.1) * 8
            with m.turned(place((math.sin(a) * r, y, -math.cos(a) * r), y=-math.degrees(a), x=-24)):
                lathe(m, f'd{i}', [(3.6, 1.4), (2.6, -.4), (.9, -.8)], 'face_pale', 10)
                lid(m, f'b{i}', (0, -.8, 0), 1.0, 'face_pale', (0, -1, 0), 8)
                m.ring_of(f'r{i}', (0, 1.4, 0), 3.6, .5, .5, 'gold', 14)
                m.thread(f'k{i}', [(-3.2, 1.6, -.6), (-.4, .2, .5), (.8, -.3, -.8), (2.8, 1.4, .8)], .3, 'night')
        for k in range(2):
            pts = [V((math.sin(TAU * j / 20 + k) * r * .86, 8 + k * 13 + math.sin(j * 1.9) * 1.6, -math.cos(TAU * j / 20 + k) * r * .86)) for j in range(21)]
            m.tube(f't{k}', pts, .8, 'bark_crimson', 5)
            for j in range(0, 20, 2):
                p = pts[j]
                m.fang(f'h{k}{j}', p, (-p[0], (j % 4) - 1, -p[2]), 3.4, 1.2, 'face_pale', thick=.6)
    return frames('its hunger eats itself', 3, build)


def heart_shape(m, name, c, k, look='rose_glass', part=0, deep=.55, rows=12, segs=12):
    """A heart as one draws it, about 2k wide and high round c. part -1 its left half, 1 its right half, 0 whole."""
    c = V(c, float)

    def edge(t):                                                        # the well-known curve, t 0 at the top cleft to pi at the tip
        x = 16 * math.sin(t) ** 3
        y = 13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t)
        return x * k / 16, (y + 2.5) * k / 16

    for side in ((-1, 1) if part == 0 else (part,)):
        layers = []
        for s in (1.0, .82, .52, .06):                                  # rim to middle, swelling out
            z = math.sqrt(max(0, 1 - s * s)) * deep * k
            layers.append((s, z))
        for face in (-1, 1):
            grid = []
            for s, z in layers:
                row = []
                for i in range(rows + 1):
                    t = math.pi * i / rows
                    x, y = edge(t)
                    row.append(c + V((side * x * s, y * s - (1 - s) * k * .08, face * z)))
                grid.append(row)
            m.skin(f'{name}{side}{face}', grid, look, closed=False, lap=1.08, lap_h=1.1, flip=(side > 0) != (face < 0))


@ends
def end_infatuation():
    """Infatuation: its heart breaks. Pivot at its middle (y 16). Frames 0 whole, 1 cracked, 2 in two."""
    def build(m, f):
        gap = (0, .7, 4.6)[f]
        for s in (-1, 1):
            with m.turned(place((s * gap, -(0, 0, 3)[f], 0), z=-s * (0, 4, 24)[f], about=(0, 12, 0))):
                heart_shape(m, f'h{s}', (0, 16, 0), 9, part=s)
                m.thread(f'edge{s}', [(s * .2, 20.5, -1), (s * 1.8, 17.5, -4.6), (s * .5, 14, -5.2), (s * 1.6, 11, -4.4), (s * .2, 8, -1.6)], (.05, .7, .9)[f], 'velvet_red')
        for i in range(12):
            d = unit((math.sin(i * 2.4), math.cos(i * 1.7), math.sin(i * .9) * .6))
            at = V((0, 14, 0)) + d * (1, 5, 13)[f]
            m.fang(f's{i}', at, d, (.05, 2.0, 3.0)[f], 1.6, 'rose_glass', parts=1, thick=.25)
    return frames('a heart breaking', 3, build)


@ends
def end_applause():
    """Applause: the curtain falls in front of it. 2 blocks wide, hung at y 40. Frames 0 rolled up, 1 half down, 2 down."""
    def build(m, f):
        low = (34, 18, .4)[f]
        cols = 16
        grid = []
        for i, t in enumerate((0, .33, .66, 1.0)):
            y = 40 - (40 - low) * t
            sag = 1.6 * math.sin(t * math.pi) if f == 1 else 0
            grid.append([V((-(j / cols - .5) * 32 * (1 + .04 * t), y - (j % 2) * .6 * t, -8 + (1.7 if j % 2 else -1.2) * (.4 + t) - sag)) for j in range(cols + 1)])
        m.skin('c', grid, 'velvet_red', closed=False, back='velvet_red', lap=1.06)
        m.limb('rail', [(-18, 41.4, -8), (18, 41.4, -8)], 1.5, 1.5, 'gold', 8)
        for s in (-1, 1):
            ball(m, f'k{s}', (s * 19, 41.4, -8), 2.2, 'gold', 8, 4)
        for j in range(cols):
            x = -(j / cols - .5) * 32 * 1.04 - 1
            m.thread(f'fr{j}', [(x, low + .4, -8), (x, low - 2.2, -8.2)], .8, 'gold')
    return frames('the curtain', 3, build)


@ends
def end_fulfilment():
    """Fulfilment: it has done all it wanted, and lays its arms down. Frames 0 they slip from its hands, 1 falling, 2 lying, under a wreath."""
    def build(m, f):
        for i, (kind, s) in enumerate((('sword', 1), ('axe', -1), ('bow', 1))):
            x = s * (9 + i * 1.6)
            at = V((x, (17, 9, .9)[f], -2 - i * 3))
            with m.turned(place(tuple(at), x=(0, 35, 90)[f], z=s * (8, 40, 62 + i * 14)[f], about=(0, 0, 0))):
                if kind == 'sword':
                    m.fang(f'blade{i}', (0, 1.5, 0), (0, 1, 0), 12, 2.6, 'silver', parts=3, thick=.2)
                    m.slab(f'guard{i}', (-2.6, 1.4, 0), (2.6, 1.4, 0), 1.0, 1.0, (0, 0, -1), 'gold')
                    m.slab(f'grip{i}', (0, 1.2, 0), (0, -3.2, 0), 1.0, 1.0, (0, 0, -1), 'leather')
                elif kind == 'axe':
                    m.slab(f'haft{i}', (0, -6, 0), (0, 8, 0), 1.2, 1.2, (0, 0, -1), 'bow_wood')
                    for k in (-1, 0, 1):
                        m.fang(f'head{i}{k}', (0, 6 + k * 1.3, 0), (1, k * .45, 0), 5.4 - abs(k), 2.4, 'iron_edge', parts=2, thick=.3)
                else:
                    pts = [(math.sin(t * math.pi) * 3.4, t * 16 - 8, 0) for t in np.linspace(0, 1, 9)]
                    m.tube(f'bow{i}', pts, .7, 'yew', 5)
                    m.thread(f'str{i}', [pts[0], pts[-1]], .25, 'string')
        with m.turned(place((0, (40, 36, 30)[f], 0), x=(0, 4, 10)[f], about=(0, 0, 0))):
            laurel_ring(m, 'w', (0, 0, 0), 7)
    return frames('laid down', 3, build)


@ends
def end_bond():
    """Possession: it belongs to what it guarded. A length of chain 1 block long standing from y 0 to 16: stretch it between the two."""
    m = Thing('a chain of belonging')
    for i in range(4):
        y = 2 + i * 4
        m.ring_of(f'l{i}', (0, y, 0), 2.6, 1.1, 1.0, 'gold' if i % 2 else 'gold_dark', 12, tilt=(0, 0, 1) if i % 2 else (1, 0, 0))
    ball(m, 'gem', (0, 8, -1.2), 1.2, 'blossom_deep', 6, 3)
    return m


@ends
def end_bound():
    """The other half of it: a great ring with a stone, closing round the two pulled together. Frames 0 open, 1 shut."""
    def build(m, f):
        r = (19, 11)[f]
        m.ring_of('ring', (0, 14, 0), r, 3.0, 2.0, 'gold', 30)
        m.ring_of('in', (0, 14, 0), r - 1.6, .8, .8, 'gold_bright', 30)
        for k in range(5):
            m.fang(f'g{k}', (0, 14.6, -r - .4), (math.sin(k * 1.26) * .8, 1, math.cos(k * 1.26) * .3 - .5), 7.0, 4.4, 'blossom_deep', parts=2, thick=.8)
        ball(m, 'seat', (0, 14.4, -r - .4), 2.8, 'gold_dark', 8, 4)
    return frames('bound', 2, build)


@ends
def end_survival():
    """Survival: what it feared happens, all of it once more. Red-rose wounds of light strike across it. Frames 0 1 2."""
    def build(m, f):
        for i in range(9):
            a = i * 2.39996
            y = 7 + (i * 7) % 24
            out = V((math.sin(a), 0, -math.cos(a)))
            side = V((math.cos(a), 0, math.sin(a)))
            shown = 1.0 if (i + f) % 3 else .25
            slope = V((0, 1, 0)) * (1 if i % 2 else -1)
            for k in (-1, 0, 1):
                c = out * 9 + V((0, y + k * 2.6, 0))
                m.tube(f's{i}{k}', [c - (side * 8 + slope * 4) * shown, c + out * 2, c + (side * 8 + slope * 4) * shown], lambda t: max(.06, math.sin(math.pi * min(.98, max(.02, t))) * (1.1 - abs(k) * .3) * shown), 'light_rose', 4)
    return frames('once more', 3, build)


@ends
def end_knowledge():
    """Knowledge: it understands all of it at once. Pages and light burst from round its head (y 28). Frames 0 1 2 outward."""
    def build(m, f):
        head = V((0, 28, 0))
        for i in range(20):
            y = 1 - 2 * (i + .5) / 20
            a = i * 2.39996 + f * .25
            d = V((math.cos(a) * math.sqrt(1 - y * y), y * .8 + .15, math.sin(a) * math.sqrt(1 - y * y)))
            at = head + d * (7, 15, 24)[f]
            with m.turned(facing(at, d, i * 41 + f * 50)):
                m.panel(f'p{i}', (0, 0, 0), (0, 0, 1), (0, 1, 0), 4.6, 5.8, '@writing', '@writing')
            m.thread(f'r{i}', [head + d * (3, 5, 14)[f], head + d * (6, 11, 20)[f]], (.9, .6, .2)[f], 'light')
        ball(m, 'core', tuple(head), (4.0, 5.6, 2.0)[f], 'light', 10, 5)
    return frames('all of it at once', 3, build)


@ends
def strip_reason():
    """Strip Reason: it stands as if its soul had left: a pale likeness of it hangs above, tied by a thread. Frames 0 half out, 1 risen."""
    def build(m, f):
        y = (30, 41)[f]
        ball(m, 'head', (0, y + 7, 0), 3.8, 'light_soul', 10, 5, 0, 0, 1.05)
        lathe(m, 'body', [(2.0, y + 3.6), (5.0, y + 1), (3.4, y - 5), (2.6, y - 9), (.4, y - 14)], 'light_soul', 10)
        for s in (-1, 1):
            m.tube(f'arm{s}', [(s * 4.2, y + 1, 0), (s * 7.4, y - 4 + f * 3, -.4), (s * 8.2, y - 9 + f * 9, -1)], lambda t: 1.4 - t, 'light_soul', 5)
        eyes_y = y + 7.4
        for s in (-1, 1):
            m.ring_of(f'eye{s}', (s * 1.4, eyes_y, -3.9), .8, .35, .35, 'light', 8, tilt=(0, 0, 1))
        m.thread('tie', [(0, 27, 0), (.8, y - 16 + f, .6), (0, y - 12, 0)], .3, 'light_rose')
        m.ring_of('empty', (0, 33.4, 0), 4.4, .5, .5, 'ash', 18)
    return frames('the soul gone out', 2, build)
