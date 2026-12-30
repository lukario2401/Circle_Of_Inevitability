"""Shelf 'forms': the five Mythical Forms, Sequence 4 to 0: the wolf with eight legs, the same one larger, the giant wolf on two legs with six hands, the giant
in black armour, and the figure in the black gown. Each is built in its true height and is worn instead of the player (GiantForm hides the body).
The ones on legs are there twice: form_N stands and breathes (4 frames), form_N_runs or form_N_walks goes (8 frames, one stride)."""
import math

import numpy as np

import textures  # noqa: F401  (first: the pictures need it)
from common import WOLF, WOLF_RED, bone_sword, crescent, eye, pool, rays, robe_rows, scatter, scythe, shards, splash
from creature_kit import along_places, beast_leg, body, paw, round_places, tail, tufts, wolf_head, wolf_run
from kit import TAU, Thing, V, add, ball, ease, frames, front_to, lathe, lerp, lid, looks, place, polar, pose, shelf, states, through, together, unit  # noqa: F401

forms = shelf('forms')


# ------------------------------------------------------------------ Sequence 4 and 3: a wolf with eight legs

def _wolf8(m, t, stride, k, look, wild=0.0, jaw=8.0):
    """The Eight-Legged Demonic Wolf, 32 k high to the tips of its ears. t: 0 .. 1 round the frames; stride: 0 it stands .. 1 it runs. wild: longer hair, red at the tips, and
    a dark that hangs from its belly."""
    a = t * TAU
    up = (.35 * math.sin(a) if stride == 0 else 1.3 * math.sin(a * 2))
    with m.turned(place((0, 0, 0), size=k)):
        with m.turned(place((0, up, 0), x=2.4 * stride * math.cos(a))):
            spine = [(0, 20.6, -17, 4.2, 5.4), (0, 20.6, -12, 5.4, 7.0), (0, 19.6, -5, 5.6, 7.2), (0, 18.6, 4, 5.0, 6.2), (0, 18.4, 12, 4.7, 5.8), (0, 18.4, 19, 4.4, 5.4), (0, 18.0, 24, 3.2, 3.9)]
            body(m, 'b', spine, look['fur'], 11)
            m.limb('n', [(0, 21, -14), (0, 23, -19), (0, 24.4, -23)], 5.6, 4.4, look['fur'], 9, n=2)
            wolf_head(m, 'h', (0, 25, -26), 1.02, look, jaw + 2 * math.sin(a), 1.05, 'none', 1 - .8 * stride, (9 - 4 * stride, 0, 0), seed=3, teeth=8, eye_look='@eye_no')
            tail(m, 'q', [(0, 19.4, 24), (.6 * math.sin(a), 18 + 3 * stride, 31), (1.6 * math.sin(a), 12 + 8 * stride, 39 + 2 * stride)], 2.7, look, locks=18)
            tufts(m, 'u', along_places(spine, 9, 5, 1.0), 4.4 + 1.8 * wild, 3, look['tufts'], .28 + .2 * wild, (0, -.2, 1), wild=.2)
            tufts(m, 'v', [((0, 27 - .35 * i, -20 + 5 * i), (0, 1, .1)) for i in range(9)], 5 + 2.6 * wild, 6, look['tufts'][::-1], .5 + .3 * wild, (0, .35, 1), tall=1.5)
            if wild:
                for i in range(10):
                    z = -14 + 3.7 * i
                    s = 1 if i % 2 else -1
                    m.ray(f'w{i}', (s * 2.4, 14.4, z), (s * 3.4 + math.sin(a + i), 5 + 2.5 * math.sin(i * 2.1 + a), z + 3 + 4 * stride), 3.4, 'shadow_thin' if i % 3 else 'crimson_smoke', .5, parts=3)
                for i in range(9):                                     # blood that never dries runs along its ribs
                    s = 1 if i % 2 else -1
                    z = -9 + 2.3 * i
                    m.tube(f'x{i}', [(s * 5.4, 22.6, z), (s * 6.2, 19, z + .6), (s * 5.2, 15.4, z + .3)], .26, 'crimson_glow', 4)
        feet = wolf_run(t, 8)
        for i in range(8):
            pair, s = i // 2, -1 if i % 2 else 1
            z = (-13.6, -4.4, 8.6, 20)[pair]
            fwd, high = feet[i]
            still = (.9 * math.sin(i * 2.6), 0)
            dz = lerp(still[0], -fwd * 8.6, stride)
            dy = high * 6.4 * stride
            wide = (4.6, 5.8, 5.4, 4.2)[pair]
            beast_leg(m, f'l{i}', (s * wide * .8, 18.4 + up, z), (s * wide * (1.12 if pair in (1, 2) else 1.0), dy, z + dz - (1.5 if pair < 2 else -1.0)), .98, look, pair < 2, 1.12, 26 * high * stride,
                      out=(.6, 1.9, 1.7, .5)[pair])


def _wolf_4(says, stride):
    def build(m, f):
        n = 8 if stride else 4
        _wolf8(m, f / n, stride, 1.02, WOLF, 0.0)
    return frames(says, 8 if stride else 4, build)


@forms
def form_4():
    """The Mythical Form of Sequence 4: a black wolf with eight legs, two blocks high, short fur, and no eyes that anybody could describe. Frames 0 to 3 breathe."""
    return _wolf_4('the wolf with eight legs', 0.0)


@forms
def form_4_runs():
    """The same wolf running: one stride in 8 frames, without end."""
    return _wolf_4('the wolf with eight legs runs', 1.0)


def _wolf_3(says, stride):
    def build(m, f):
        n = 8 if stride else 4
        _wolf8(m, f / n, stride, 1.5, WOLF_RED, 1.0, 14)
    return frames(says, 8 if stride else 4, build)


@forms
def form_3():
    """The Mythical Form of Sequence 3: the wolf, three blocks high, its hair long and red at the tips, a dark hanging from its belly. Frames 0 to 3 breathe."""
    return _wolf_3('the wolf of dread', 0.0)


@forms
def form_3_runs():
    """The same wolf running: one stride in 8 frames, without end."""
    return _wolf_3('the wolf of dread runs', 1.0)


@forms
def grey_ground():
    """Where the wolf walks the grass turns grey: lies on the ground, 3 blocks across. Frames 0 1 2 it spreads."""
    def build(m, f):
        m.flat('g', '@grass_dead', (18, 34, 48)[f], .12)
        for i in range(12):
            r = (5, 11, 16)[f] * (.5 + .5 * abs(math.sin(i * 2.3)))
            p = polar(i / 12 + .04 * math.sin(i), r, 0)
            m.ray(f'b{i}', p, p + V((1.2 * math.sin(i), 3.4 + 1.5 * math.sin(i * 3), 1.2 * math.cos(i * 2))), 1.3, 'grass_grey', .3, parts=2, power=.6)
    return frames('the grass turns grey', 3, build)


# ------------------------------------------------------------------ Sequence 2 and 1: a giant on two legs with six hands

RIB_HANDS = ((1, 29.5, .55), (-1, 29.5, .55), (1, 24.0, -.05), (-1, 24.0, -.05))     # the four hands out of its ribs: side, height, how far up they reach


def _arm(m, name, s, root, elbow, hand, r, look, size, curl, plate=None, palm=(0, -.3, -1)):
    """One arm with a clawed hand."""
    root, elbow, hand = V(root, float), V(elbow, float), V(hand, float)
    ball(m, name + 'o', tuple(root), r * 1.35, look, 7, 4)
    m.limb(name + 'u', [root, lerp(root, elbow, .5) + V((s * .5, .3, 0)), elbow], r * 1.15, r * .8, look, 7, n=3)
    ball(m, name + 'e', tuple(elbow), r * .84, look, 6, 3)
    m.limb(name + 'd', [elbow, lerp(elbow, hand, .4), hand], r * .92, r * .55, look, 7, n=3)
    m.fist(name + 'h', tuple(hand), unit(hand - elbow), palm, size, look, curl, 1.25, s, 'nail')
    if plate:
        m.slab(name + 'p1', lerp(root, elbow, .82), lerp(root, elbow, .2), r * 2.7, r * 2.5, (s, 0, 0), plate)
        m.slab(name + 'p2', lerp(elbow, hand, .84), lerp(elbow, hand, .1), r * 2.3, r * 2.2, (s, 0, 0), plate)
        m.fang(name + 'p3', elbow + V((s * r * .7, 0, .4)), (s, .5, .9), r * 2.6, r * 1.2, plate)
        m.slab(name + 'p4', lerp(elbow, hand, .9), lerp(elbow, hand, .82), r * 2.5, r * 2.4, (s, 0, 0), 'crimson_deep')


def _giant(m, t, stride, look, armour=False, sword=None, swing=None):
    """The complete wolf: 48 units high (put it into turned(size=...)). t: 0 .. 1 round the frames; stride: 0 stands .. 1 walks. sword: which way the sword points, or None."""
    a = t * TAU
    up = .4 * math.sin(a) if stride == 0 else .9 * math.cos(2 * a)
    lean = .0 if swing is None else swing
    twist = 5 * stride * math.sin(a) + 26 * lean
    # legs first: they stand on the ground
    for s in (-1, 1):
        ph = a + (0 if s > 0 else math.pi)
        dz = -8 * math.cos(ph) * stride + (1.6 * s if not stride else 0)
        dy = max(0, math.sin(ph)) * 4.6 * stride
        hip = (s * 3.6, 19.2 + up, 1.4)
        at = (s * (5.0 + .8 * (1 - stride)), dy, dz + .6)
        beast_leg(m, f'l{s}', hip, at, 1.28, look, False, 1.3, 22 * max(0, math.sin(ph)) * stride, out=.8)
        if armour:
            h, f0 = V(hip), V(at)
            kn = lerp(h, f0, .5) + V((s * .6, .3, -3.4))
            m.slab(f'lp{s}', kn + V((0, -.6, .2)), h + V((s * 1.2, .4, -1.6)), 5.0, 4.2, (0, 0, -1), 'armour')
            m.fang(f'lk{s}', tuple(kn + V((0, -.2, -1.4))), (0, .9, -.6), 4.4, 3.2, 'armour')
            sh0, sh1 = f0 + V((0, 7.6, 3.0)), f0 + V((0, 2.4, 1.0))
            m.slab(f'ls{s}', sh1, sh0, 3.8, 3.8, (0, 0, -1), 'armour')
            m.slab(f'lr{s}', sh1 + V((0, .4, 0)), sh1 + V((0, 1.2, .2)), 4.1, 4.1, (0, 0, -1), 'crimson_deep')
    with m.turned(place((0, up, 0), y=twist, about=(0, 20, 0))):
        rows = [(41.4, 3.6, 3.4, -2.2), (38.4, 7.8, 4.6, -.8), (34.4, 8.4, 5.4, -.2), (29.4, 6.8, 4.7, .3), (24.6, 5.0, 3.8, .8), (20.6, 5.2, 4.0, 1.0), (16.8, 3.6, 3.2, 1.2)]
        m.skin('b', [[V((-math.sin(q) * rx, y, z - math.cos(q) * rz)) for q in (i / 12 * TAU for i in range(12))] for y, rx, rz, z in rows], look['fur'], lap=1.06, lap_h=1.06)
        tufts(m, 'u', round_places([(y, rx, rz, 0, z) for y, rx, rz, z in rows[1:6]], 9), 4.6, 4, look['tufts'], .3, (0, -1, .1))
        m.limb('n', [(0, 39.4, -1.4), (0, 42.0, -3.4), (0, 43.2, -5.2)], 4.7, 3.9, look['fur'], 9, n=2)
        wolf_head(m, 'h', (0, 43.6, -6.6), .94, look, 10 + 5 * math.sin(a) + 18 * abs(lean), 1.05, 'slit', 1.0, (12, -twist * .8, 0), seed=9, teeth=8)
        tufts(m, 'm', [((3.4 * math.sin(q * 1.9), 42 - 2.6 * q, 1.8 + .35 * q), (.3 * math.sin(q * 3), .3, 1)) for q in range(8)], 6.4, 11, look['tufts'][::-1], .5, (0, -.35, 1), tall=1.5)
        tail(m, 'q', [(0, 19, 4.6), (.8 * math.sin(a), 15, 9), (2.4 * math.sin(a), 8.4, 12.4)], 2.4, look, locks=12)
        for i in range(4):                                              # its ribs shine through
            for s in (-1, 1):
                y = 35.4 - 2.6 * i
                m.tube(f'r{i}{s}', [(s * .5, y - 1.2, -5.4 - .15 * i), (s * 3.6, y - .3, -5.0), (s * 6.6, y + .5, -2.6)], .32, 'crimson_glow' if not armour else 'crimson_deep', 4)
        # the two arms it always had
        for s in (-1, 1):
            root = V((s * 8.6, 37.4, -.6))
            if sword is not None and s < 0:
                el, ha = V((-13.4, 31, -2.6)), V((-13.2, 26.4, -10.4))
                if swing is not None:
                    q = lean
                    el = V((-12.6 + 5 * max(0, q), 35 + 3 * max(0, -q), -3.5 - 3 * q))
                    ha = V((-14 + 19 * max(0, q), 40 - 13 * max(0, q) if q > 0 else 43 + 4 * -q, -8 - 5 * max(0, q)))
                _arm(m, 'a-', -1, root, el, ha, 2.5, look['fur'], 5.4, .95, 'armour' if armour else None, palm=(1, 0, -.3))
                bone_sword(m, 'sw', tuple(ha + V((0, -.6, -1.4))), way=sword, flat=unit(np.cross(sword, (0, 1, .12)) if abs(sword[1]) < .95 else V((-1, 0, .1))), k=.74)
            else:
                d = math.sin(a) * stride * 3.4 * s
                _arm(m, f'a{s}', s, root, (s * 13.6, 28.8, .6 + d * .5), (s * 12.6, 19.6, -5.4 + d), 2.5, look['fur'], 5.8, .35 + .06 * math.sin(a), 'armour' if armour else None)
        for i, (s, y, lift) in enumerate(RIB_HANDS):                     # and the four that grew out of its ribs
            w = math.sin(a + i * 1.6)
            root = V((s * 6.6, y, -1.4))
            el = root + V((s * 7.2, 1.2 + 6 * lift + .5 * w, -1.2))
            ha = el + V((s * 2.6, 3 + 9 * lift + .8 * w, -7.4))
            _arm(m, f'g{i}', s, root, el, ha, 1.6, look['fur'], 4.6, .22 + .1 * w, None, palm=(0, .1, -1))
        if armour:
            for i, (y, w, h) in enumerate(((36.2, 13.6, 5.4), (31.2, 11.6, 4.8), (26.8, 9.2, 4.2))):   # plates that overlap like the shell of an insect
                m.brick(f'c{i}', (-w / 2, y - h / 2, -6.8 + .5 * i), (w / 2, y + h / 2, -4.2 + .4 * i), 'armour')
                m.slab(f'cr{i}', (-w / 2, y - h / 2 + .3, -6.9 + .5 * i), (w / 2, y - h / 2 + .3, -6.9 + .5 * i), .5, .5, (0, 0, -1), 'crimson_deep')
            m.brick('cb', (-7, 25, 3.6), (7, 39.4, 6.4), 'armour')
            m.star('cs', (0, 36.4, -7.2), 2.2, 'crimson_light', parts=2)
            for s in (-1, 1):
                for i in range(3):                                      # shoulders with thorns
                    m.slab(f'k{s}{i}', (s * (6.4 + 1.8 * i), 40.6 - 1.4 * i, -.6), (s * (12.4 + .8 * i), 39.0 - 2.1 * i, -.6), 8.6 - i, 1.5, (s * .4, 1, 0), 'armour')
                    m.fang(f'kt{s}{i}', (s * (9.6 + 1.5 * i), 40.6 - 1.7 * i, -2 + 2 * i), (s * .8, 1, .1), 5.4 - i, 1.9, 'armour', parts=2)
            for i in range(9):                                          # a skirt of strips, and what is left of a cloak
                q = i / 9
                p = polar(q, 5.0, 20.6)
                m.slab(f's{i}', polar(q, 6.4 + .4 * math.sin(a + i), 13.4), p, 3.7, .8, polar(q, 1), 'armour' if i % 2 else 'leather')
            for i in range(7):
                x = (i - 3) * 2.6
                m.ray(f'cl{i}', (x, 39.4, 5.4), (x * 1.5 + math.sin(a + i), 7 + 2 * math.sin(i * 2), 13 + 1.6 * math.sin(a + i * .8) + 3 * stride), 4.6, 'robe', .5, (0, 0, 1), parts=4, power=.35)
            m.ring_of('hb', (0, 45.4, -5.4), 5.0, 1.5, .8, 'armour', 10, (-14, 0, 0))
            for i in range(5):
                m.fang(f'hc{i}', V((0, 45.8, -5.4)) + V((5 * math.sin((i - 2) * .5), .4, -5 * math.cos((i - 2) * .5))), (.35 * (i - 2) * .5, 1, -.3), 4.4 - abs(i - 2) * .8, 1.3, 'armour', parts=2)


def _form_2(says, n, stride):
    def build(m, f):
        with m.turned(place((0, 0, 0), size=1.92)):
            _giant(m, f / n, stride, WOLF_RED)
    return frames(says, n, build)


@forms
def form_2():
    """The Mythical Form of Sequence 2, complete: a giant wolf that stands on two legs, six blocks high, with six hands, four of them out of its ribs. Frames 0 to 3 breathe."""
    return _form_2('the wolf with six hands', 4, 0.0)


@forms
def form_2_walks():
    """The same giant walking: one stride (two steps) in 8 frames, without end."""
    return _form_2('the wolf with six hands walks', 8, 1.0)


def _form_1(says, n, stride, swing=None):
    def build(m, f):
        with m.turned(place((0, 0, 0), size=1.92)):
            if swing is None:
                _giant(m, f / n, stride, WOLF_RED, True, unit(V((-.12, .8, -.62))))
            else:
                q, way = swing[f]
                _giant(m, 0, 0.0, WOLF_RED, True, unit(V(way, float)), q)
    return frames(says, n, build)


@forms
def form_1():
    """The Mythical Form of Sequence 1: the same giant, six blocks high, in black armour, the Sword of Darkness in its right hand. Frames 0 to 3 breathe."""
    return _form_1('the Knight, whole', 4, 0.0)


@forms
def form_1_walks():
    """The same giant walking, the sword in its hand: one stride in 8 frames, without end."""
    return _form_1('the Knight, whole, walks', 8, 1.0)


@forms
def form_1_swings():
    """It swings the sword: 0 1 draws it back over the shoulder, 2 to 4 through, 5 6 it runs out. The wave starts at frame 3. Put it in the place of form_1 for as long."""
    return _form_1('the Knight swings', 7, 0.0, ((-.25, (-.35, 1, -.2)), (-.7, (-.5, .8, .45)), (-.2, (-.55, .85, -.55)), (.35, (-.35, .15, -1)), (.8, (.55, -.35, -.95)), (.95, (.8, -.5, -.6)), (.6, (.55, -.2, -.85))))


# ------------------------------------------------------------------ Sequence 0

def _goddess(m, t):
    """A figure in a black gown of many layers, 48 units high without its crown."""
    a = t * TAU
    sway = lambda i, k=1.0: k * math.sin(a + i)
    y = .5 * math.sin(a)
    # the gown: five layers, each longer and wider than the one over it
    rows = [((0, 38.6 + y, .2), 2.2, 2.0, 0), ((0, 36.6 + y, 0), 5.8, 3.0, 0), ((0, 32.4 + y, -.4), 4.7, 3.4, .02), ((0, 27.6 + y, 0), 3.5, 2.7, .03), ((0, 25 + y, .2), 4.0, 3.1, .05)]
    robe_rows(m, 'g', rows, 'gown', 14)
    for q, (top, low, r0, r1) in enumerate(((26.4, 1.6, 3.8, 15.5), (26.0, 7.4, 4.2, 13.2), (25.6, 13.4, 4.4, 10.8), (25.2, 18.8, 4.6, 8.2))):
        n = 4 if q == 0 else 3
        lay = []
        for i in range(n + 1):
            u = i / n
            r = lerp(r0, r1, u ** 1.25)
            lay.append(((sway(q + u * 2, .5 * u), top + (low - top) * u + y * (1 - u), .6 * u + sway(q + 1, .4 * u)), r, r * .92, .04 + .07 * u))
        robe_rows(m, f'l{q}', lay, 'gown_stars' if q % 2 == 0 else 'gown', 18, 'gown_in')
        c, rx, rz, fold = lay[-1]
        for i in range(18):                                             # a hem of crimson thread
            s = 1 + fold * (1 if i % 2 else -1)
            s2 = 1 + fold * (1 if (i + 1) % 2 else -1)
            p = V(c) + V((-math.sin(i / 18 * TAU) * rx * s, .25, -math.cos(i / 18 * TAU) * rz * s))
            r = V(c) + V((-math.sin((i + 1) / 18 * TAU) * rx * s2, .25, -math.cos((i + 1) / 18 * TAU) * rz * s2))
            m.slab(f'h{q}{i}', p, r, .4, .45, unit((p + r) / 2 - V(c)), 'crimson_deep' if q else 'crimson')
    for i in range(14):                                                 # its train dissolves into black water
        p = polar(i / 14, 15.5, 2)
        m.ray(f't{i}', p, polar(i / 14 + .012 * math.sin(a + i), 21 + 3 * math.sin(i * 2.4) + sway(i, .8), .2), 6.4, 'shadow' if i % 2 else 'shadow_thin', .7, (0, 1, 0), parts=3)
    m.loop('belt', (0, 26.8 + y, 0), 3.8, 1.0, 'iron', (0, 1, 0), .7, 14)
    crescent(m, 'bm', (0, 26.6 + y, -3.9), 1.7, 1.0, 'crimson_light', 'crimson_glow', .5, up=(0, 1, 0), span=.62, n=8)
    # the head behind its veil
    ball(m, 'hd', (0, 42.6 + y, -.4), 3.0, 'shadow', 10, 6, tall=1.18)
    m.limb('nk', [(0, 37.4 + y, 0), (0, 40.6 + y, -.2)], 1.5, 1.3, 'shadow', 8, n=1)
    veil = []
    for h, r, z in ((46.4, 2.2, 0), (44.8, 3.9, -.1), (41, 4.6, -.2), (36.4, 6.0, .2), (30, 7.6, 1.0), (22, 9.2 + sway(0, .4), 2.2), (13, 11.6 + sway(1, .7), 4.4)):
        veil.append([V((0, h + y, z)) + V((math.sin(q) * r, 0, -math.cos(q) * r)) for q in np.linspace(.55, TAU - .55, 15)])
    m.skin('v', veil, 'veil', closed=False, back='veil', lap=1.05, lap_h=1.03)
    front = [[V((math.sin(q) * r, h + y, -math.cos(q) * r - .35)) for q in np.linspace(-.62, .62, 5)] for h, r in ((46.0, 2.6), (43.6, 4.1), (40.4, 4.7), (37.4, 5.3))]
    m.skin('vf', front, 'veil_thin', closed=False, back='veil_thin', lap=1.04)
    # the iron crown
    m.ring_of('cr', (0, 46.0 + y, -.1), 3.9, 1.1, .8, 'iron', 16)
    for i in range(12):
        big = i % 3 == 0
        p = polar(i / 12, 3.9, 46.4 + y)
        m.fang(f'c{i}', tuple(p), polar(i / 12, .22, 1), 7.0 if big else 3.8, 1.3, 'iron', parts=3 if big else 2)
        if big:
            m.stud(f'cj{i}', tuple(polar(i / 12, 4.5, 46.2 + y)), .75, 'crimson_light')
    # four arms with short black fur
    hands = {}
    for name, s, root, el, ha, palm, curl in (
            ('a', -1, (-5.2, 35.6, 0), (-10.6, 30.8, -1.0), (-13.4, 33.6, -7.4), (1, 0, -.3), .95),
            ('b', 1, (5.2, 35.6, 0), (10.8, 31.4, -1.4), (14.2, 36.4, -7.0), (0, 1, -.2), .12),
            ('c', -1, (-4.2, 31.0, -.6), (-8.6, 25.4, -2.2), (-6.4, 23.2, -9.0), (.4, .8, -.5), .2),
            ('d', 1, (4.2, 31.0, -.6), (8.6, 25.4, -2.2), (6.4, 23.2, -9.0), (-.4, .8, -.5), .2)):
        root, el, ha = V(root, float) + V((0, y, 0)), V(el, float) + V((0, y + sway(ord(name), .4), 0)), V(ha, float) + V((0, y + sway(ord(name) + .6, .5), 0))
        hands[name] = ha
        m.limb(name + 'u', [root, el], 1.75, 1.2, 'fur', 7, n=3)
        ball(m, name + 'e', tuple(el), 1.25, 'fur', 6, 3)
        m.limb(name + 'd', [el, ha], 1.25, .85, 'fur', 7, n=3)
        m.fist(name + 'h', tuple(ha), unit(ha - el), palm, 3.3, 'fur', curl, 1.0, s, 'nail')
        sl = [lerp(root, el, u) for u in (0, .5, 1)] + [lerp(root, el, 1.0) + V((s * .6, -4.6, .8))]
        m.tube(name + 's', sl, lambda q: 1.9 + 1.6 * q, 'gown_stars', 8, ends=False)
    scythe(m, 'sc', tuple(hands['a'] + V((0, .4, -.8))), way=unit(V((-.10, 1, -.06))), flat=(0, 0, -1), k=.80, sway=a)
    # the crimson moon over her other hand
    c = hands['b'] + V((.4, 6.6, -.6))
    ball(m, 'mo', tuple(c), 4.4, '@moon_skin', 14, 8)
    for i in range(3):
        m.loop(f'mr{i}', tuple(c), 5.6 + 1.1 * i + .25 * math.sin(a + i * 2), .4, 'crimson_glow', unit(V((math.sin(i * 2 + .4 * math.sin(a)), 1.2, math.cos(i * 2)))), .3, 18)
    m.panel('mg', tuple(c + V((0, 0, 4.8))), (0, 1, 0), (0, 0, -1), 22, 22, '@moon_glow', '@moon_glow')


@forms
def form_0():
    """The Mythical Form of Darkness, eight blocks high: a figure in a black gown of many layers with stars like dust on it, a veil, an iron crown, four arms with short black
    fur: two hold the scythe and the crimson moon, two lie open. Frames 0 to 3 stir."""
    def build(m, f):
        with m.turned(place((0, 0, 0), size=2.55)):
            _goddess(m, f / 4)
    return frames('the one in the black gown', 4, build)


@forms
def form_0_eyes():
    """Her eyes, behind the veil: lay it over form_0. Whoever sees them is at peace and afraid at once. Frames 0 to 4: they open, 5 they are gone again."""
    def build(m, f):
        o = (.06, .35, .75, 1, .9, .04)[f]
        with m.turned(place((0, 0, 0), size=2.55)):
            for s in (-1, 1):
                eye(m, f'e{s}', (s * 1.75, 43.0, -5.5), 2.7, o, (0, 0), h=1.7, iris='@iris_red', cols=8, lashes=0, rim='crimson_light')
            m.panel('g', (0, 43, -5.1), (0, 1, 0), (0, 0, -1), 13 * o + .4, 9 * o + .4, '@moon_glow', '@moon_glow')
    return frames('her eyes', 6, build)


@forms
def crescent_behind():
    """A crescent of the crimson moon that stands behind whoever is Darkness, seven blocks across, an arch whose points look down. Put it at the height of the shoulders, behind them. Frames 0 to 3 gleam."""
    def build(m, f):
        g = math.sin(f / 4 * TAU)
        crescent(m, 'c', (0, 0, 0), 56, 26, 'crimson_glow', 'crimson_light', 2.4, up=(0, 1, 0), span=.62, n=26, edge_w=.09)
        m.panel('g', (0, 26, 5), (0, 1, 0), (0, 0, -1), 176 + 5 * g, 150 + 5 * g, '@moon_glow', '@moon_glow')
    return frames('a crescent behind her', 4, build)


# ------------------------------------------------------------------ the change, and the ascension

@forms
def change():
    """Somebody takes their Mythical Form: black water shoots up round them, fur and claws reach out of it, it stands like a pillar and falls. 3 blocks high, scale it to the form.
    Frames 0 to 8: from frame 4 to 6 nobody sees what is inside: change the body then."""
    def build(m, f):
        t = f / 8
        h = (5, 18, 34, 46, 50, 50, 44, 26, 8)[f]
        r = (15, 13, 11, 11, 12, 12.6, 14, 17, 21)[f]
        rows = []
        for i in range(6):
            u = 1 - i / 5
            rows.append([polar(q / 16 + t * .5 + u * .08, r * (.55 + .45 * (1 - u) ** .8) * (1 + .08 * math.sin(q * 2.4 + i * 1.7 + f)), h * u * (.94 + .06 * math.sin(q * 3 + f))) for q in range(16)])
        m.skin('p', rows, '@water_side', back='@water_side', lap=1.07, lap_h=1.05)
        splash(m, 's', (0, 0, 0), r * 1.5, 13 * math.sin(math.pi * min(1, .15 + t)) + 1, t, 18, seed=4)
        for i in range(14):                                             # locks and claws that reach out
            a = i / 14 + .3 * t
            y = h * (.2 + .7 * ((i * .38) % 1))
            k = max(.05, math.sin(math.pi * min(1, t * 1.15)))
            p = polar(a, r * .7, y)
            m.fang(f'c{i}', tuple(p), polar(a, 1, .4 + .5 * math.sin(i)), 12 * k + .5, 4 * k + .3, 'fur' if i % 3 else 'nail', .5 * math.sin(i * 2), 3)
        for i in range(12):
            a = i / 12 - .4 * t
            m.stud(f'e{i}', tuple(polar(a, r + 5 + 6 * t, h * ((i * .29) % 1))), 1.0 - .7 * t, 'crimson_light')
    return frames('black water closes over them', 9, build)


@forms
@looks('gs')
def ascension():
    """Somebody becomes Darkness: a crimson moon ten blocks across that is eaten by black until only a ring of it is left. Hang it high over them. Frames 0 full to 8 the ring."""
    def build(m, f):
        t = f / 8
        with m.turned(place((0, 0, 0), x=-28)):
            m.panel('m', (0, 0, 0), (0, 1, 0), (0, 0, -1), 160, 160, '@moon_large', '@moon_large')
            off, R, n = 158 * (1 - ease(0, .9, t)), 74, 22               # the black that slides over it: rows, cut off where the moon ends
            for i in range(n):
                y = -78 + 156 * (i + .5) / n
                w, k = math.sqrt(79 ** 2 - y * y), math.sqrt(max(0, R * R - y * y))
                x0, x1 = max(-w, off - k), min(w, off + k)
                if k == 0 or x1 - x0 < .2:
                    x0, x1 = min(w, off) - .1, min(w, off)
                m.brick(f'd{i}', (x0, y - 156 / n * .52, -3), (x1, y + 156 / n * .52, -1), 'void')
            g = ease(.7, 1, t)
            for i in range(30):
                a = i / 30 * TAU
                d = V((math.cos(a), math.sin(a), 0))
                m.ray(f'r{i}', d * 72 + V((0, 0, 3)), d * (78 + (34 + 16 * math.sin(i * 2.7)) * g) + V((0, 0, 3)), 15, 'crimson_glow' if i % 2 else 'crimson_smoke', 1.4, parts=3)
            m.panel('g', (0, 0, 9), (0, 1, 0), (0, 0, -1), 300 + 60 * g, 300 + 60 * g, '@moon_glow', '@moon_glow')
    return frames('the moon goes under', 9, build)


@forms
def knight_returns():
    """Killed in the dark, they come back out of the dark: a black pool, a hand on its edge, then a shoulder, then they stand. Frames 0 to 8, 2 blocks high; at 7 let the body appear."""
    def build(m, f):
        t = f / 8
        o = (.35, .7, 1, 1, 1, 1, .95, .7, .3)[f]
        pool(m, 'p', [(1.2, 6 * o, 6 * o), (1.0, 13 * o + 1, 13 * o + 1), (.2, 17 * o + 1, 17 * o + 1)], f * .1, 18, seed=3)
        up = ease(.2, .85, t)
        y = -34 * (1 - up)
        gone = f == 8
        for s in (-1, 1):
            e = ease(.05, .35, t) * (1 - ease(.6, .9, t))
            hand = V((s * lerp(4.5, 12, e), lerp(.6, 1.6, min(1, t * 5)) + 11 * ease(.6, .9, t), -lerp(3, 9, e)))
            sh = V((s * 5.2, max(.8, y + 23), 0))
            el = (hand + sh) / 2 + V((s * 4, 1 + 3 * min(1, t * 3), 2))
            k = .02 if gone else 1
            m.limb(f'a{s}', [tuple(sh), tuple(el), tuple(hand)], 2.0 * k, 1.6 * k, 'water', 7, n=4, ends=False)
            m.fist(f'h{s}', tuple(hand), unit(hand - el), (0, -1, -.2), 3.6 * k, 'water', .3, 1.1, s)
        k = .02 if gone else 1
        rows = [(y + 34, 2.6, 2.6), (y + 30, 4, 4), (y + 26, 2.6, 2.6), (y + 24, 6, 3), (y + 13, 4.6, 2.8), (y + 1, 5.4, 4.2)]
        m.skin('b', [[V((-math.sin(q) * rx * k, max(.2, h), -math.cos(q) * rz * k)) for q in (i / 12 * TAU for i in range(12))] for h, rx, rz in rows], 'water', lap=1.05, lap_h=1.03)
        for s in (-1, 1):
            m.stud(f'e{s}', (s * 1.5, max(.4, y + 30.4), -4.2 * k), .7 * (k if y > -30 else .02), 'crimson_light')
        splash(m, 's', (0, 0, 0), 15, 7 * math.sin(math.pi * min(1, .1 + t)) + .5, .2 + .7 * t, 12, seed=9)
    return frames('out of the dark again', 9, build)


