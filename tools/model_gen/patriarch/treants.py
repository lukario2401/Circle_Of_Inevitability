"""Shelf 'grove': keys 5 and 6, the trees. TREES: every tree that answers a prayer. A tree has a treant (treant_NAME: 3 blocks tall, frames
0 stands, 1 and 2 its two steps, 3 arm raised, 4 the blow, 5 half out of its tree) and a sign that shows its answer (answer_NAME: a wreath to
turn round whoever prayed). A new tree is one line in TREES and its leaf picture in textures.LEAVES. Also the Wooden Castle's parts.

The pale oak has no treant: the design gives it a vanilla Creaking. The Mother Tree has none: none walks for her.
"""
import math

import numpy as np

import textures  # noqa: F401
from kit import TAU, V, Thing, add, ball, facing, frames, lathe, lerp, lid, place, shelf, through, unit
from street import bloom, tree_sign

grove = shelf('grove')

TREES = {  # name: (bark, leaves, leaf core, crown shape, what else)
    'oak': ('bark', '@leaf_oak', 'leaf_dark', 'round', None),
    'birch': ('bark_birch', '@leaf_birch', 'leaf_green', 'tall', 'slim'),
    'spruce': ('bark_dark', '@leaf_spruce', 'leaf_dark', 'cone', 'frost'),
    'jungle': ('bark', '@leaf_jungle', 'leaf_green', 'round', 'long_arms'),
    'acacia': ('bark_red', '@leaf_acacia', 'leaf_green', 'flat', 'thorns'),
    'dark_oak': ('bark_dark', '@leaf_dark_oak', 'leaf_dark', 'wide', 'thick'),
    'mangrove': ('bark_red', '@leaf_mangrove', 'leaf_dark', 'round', 'stilts'),
    'cherry': ('bark_dark', '@leaf_cherry', 'blossom', 'wide', 'petals'),
    'pale_oak': ('bark_pale', '@leaf_pale_oak', 'ash', 'wide', 'moss'),
    'azalea': ('wood_face', '@leaf_azalea', 'leaf_dark', 'round', 'flowers'),
    'crimson': ('bark_crimson', '@leaf_crimson', 'velvet_red', 'cap', 'fungus'),
    'warped': ('bark_warped', '@leaf_warped', 'bark_warped', 'cap', 'fungus'),
    'chorus': ('bark_chorus', '@leaf_chorus', 'bark_chorus', 'knobs', 'chorus'),
    'mother': ('bark', '@leaf_mother', 'leaf_dark', 'round', 'signed'),
}
NO_TREANT = ('pale_oak', 'mother')


def top(m, name, c, k, leaves, core, shape, seed=0, sway=0.0):
    """The head of a tree of this kind, about 2k wide round c."""
    c = V(c, float)
    if shape == 'round':
        m.crown(name, c, k, leaves, core, 18, seed, .82, sway=sway)
    elif shape == 'tall':
        m.crown(name + 'a', c, k * .72, leaves, core, 11, seed, 1.05, sway=sway)
        m.crown(name + 'b', c + (0, k * .8, 0), k * .5, leaves, core, 7, seed + 1, 1.1, sway=sway)
    elif shape == 'cone':
        for i, (y, r) in enumerate(((-k * .3, k * .95), (k * .35, k * .72), (k * .95, k * .5), (k * 1.5, k * .28))):
            lathe(m, f'{name}c{i}', [(r * .1, c[1] + y + r * .75), (r * .75, c[1] + y - r * .1)], core, 8, cx=c[0], cz=c[2])
            for j in range(8):
                a = TAU * j / 8 + i * .4 + sway * .5
                out = V((math.sin(a), 0, -math.cos(a)))
                root = c + (0, y + r * .5, 0) + out * r * .2
                m.leaf(f'{name}n{i}{j}', root, root + out * r * .95 - (0, r * .55, 0), r * .85, (0, 1, 0), leaves, bend=r * .12, parts=1)
    elif shape in ('flat', 'wide'):
        flat = shape == 'flat'
        for i in range(5):
            a = TAU * i / 5 + .5
            at = c + (math.sin(a) * k * (1.0 if flat else .72), math.sin(i * 2.4) * k * .12, -math.cos(a) * k * (1.0 if flat else .72))
            m.crown(f'{name}{i}', at, k * (.55 if flat else .66), leaves, core, 7, seed + i, .42 if flat else .66, sway=sway)
        m.crown(name + 'm', c + (0, k * .2, 0), k * (.66 if flat else .8), leaves, core, 8, seed + 9, .5 if flat else .7, sway=sway)
    elif shape == 'cap':
        lathe(m, name + 'cap', [(k * .16, c[1] + k * .72), (k * .72, c[1] + k * .46), (k * 1.14, c[1]), (k * 1.2, c[1] - k * .34)], core, 12, cx=c[0], cz=c[2])
        lid(m, name + 'top', (c[0], c[1] + k * .72, c[2]), k * .18, core, segs=12)
        lathe(m, name + 'gill', [(k * 1.16, c[1] - k * .32), (k * .3, c[1] - k * .05)], 'bark_pale', 12, cx=c[0], cz=c[2])
        rnd = np.random.RandomState(seed)
        for i in range(14):
            a, t = i * 2.39996, (i + .5) / 14
            r = k * (.4 + .74 * t)
            at = V((c[0] + math.sin(a) * r, c[1] + k * (.66 - .8 * t * t), c[2] - math.cos(a) * r))
            ball(m, f'{name}w{i}', tuple(at), k * (.11 + .08 * rnd.rand()), 'pollen' if i % 3 == 0 else core, 6, 3, .2, i, .7)
        for i in range(7):
            a = TAU * i / 7 + sway
            at = c + (math.sin(a) * k * 1.12, -k * .34, -math.cos(a) * k * 1.12)
            m.thread(f'{name}h{i}', [at, at - (0, k * (.4 + .3 * (i % 3)), 0)], k * .07, core)
    elif shape == 'knobs':
        rnd = np.random.RandomState(seed + 3)
        for i in range(6):
            a = TAU * i / 6
            out = V((math.sin(a), 0, -math.cos(a)))
            p0 = c - (0, k * .4, 0)
            p1 = c + out * k * .7 - (0, k * .1, 0)
            p2 = p1 + (0, k * (.35 + .5 * rnd.rand()), 0)
            m.limb(f'{name}s{i}', [p0, p1, p2], k * .16, k * .14, core, 5)
            ball(m, f'{name}k{i}', tuple(p2 + (0, k * .2, 0)), k * .28, leaves and 'blossom_pale', 7, 4, .1, i)
            for j in range(3):
                m.panel(f'{name}p{i}{j}', p2 + (0, k * .2, 0), (0, 1, 0), (math.sin(a + j * 1.05), .2, -math.cos(a + j * 1.05)), k * .95, k * .95, leaves, leaves)


def _treant(kind):
    bark, leaves, core, shape, extra = TREES[kind]

    def build():
        def one(m, f):
            thick = 1.35 if extra == 'thick' else .72 if extra == 'slim' else 1.0
            reach = 1.34 if extra == 'long_arms' else 1.0
            # pose: how each foot goes forward, the body's lean, the arms (right hand, left hand), how much is out of the ground
            step_r, step_l, lean, out = ((0, 0, 0, 1), (7, -5, 5, 1), (-5, 7, 5, 1), (2, -2, -9, 1), (5, -3, 20, 1), (0, 0, 8, .45))[f]
            drop = -(1 - out) * 26
            hands = {1: ((0, 0), (-2, -5)), 2: ((-2, -5), (0, 0)), 3: ((27, 6), (0, 0)), 4: ((-4, -18), (0, -2)), 5: ((8, 2), (8, 2)), 0: ((0, 0), (0, 0))}[f]
            for s, step in ((1, step_r), (-1, step_l)):
                hip = V((s * 4.4 * thick, 18 + drop, 0))
                knee = V((s * 7.0, 10 + drop * .7 + (2.4 if step > 0 else 0), -step * .55 - 1.2))
                foot = V((s * 7.6, 1.6, -step))
                m.limb(f'leg{s}', [hip, knee, foot], 3.6 * thick, 2.2 * thick, bark, 7, n=5)
                for i, a in enumerate((-1.0, .25, 1.5, 3.0)):
                    d = V((math.sin(a * s), 0, -math.cos(a)))
                    m.limb(f'toe{s}{i}', [foot + (0, .8, 0), foot + d * 3.6 + (0, -.4, 0), foot + d * (6.6 if extra == 'stilts' else 5.4) - (0, 1.2, 0)], 1.5 * thick, .2, bark, 5, n=3)
                if extra == 'stilts':
                    for i, a in enumerate((.9, 2.2)):
                        d = V((s * math.sin(a), 0, -math.cos(a)))
                        m.limb(f'stilt{s}{i}', [hip + (0, 4, 0), hip + d * 8 + (0, -1, 0), V((hip[0], .4, -step)) + d * 11], 1.3, .5, bark, 5, n=4)
            with m.turned(place((0, drop, 0), x=lean, about=(0, 17, 0))):
                m.limb('trunk', [(0, 14, 0), (0, 20, .6), (-.5, 27, .9), (.4, 33, 0)], 5.4 * thick, 4.6 * thick, bark, 9, n=6)
                for i in range(5):
                    a = TAU * i / 5 + .6
                    m.limb(f'rib{i}', [(math.sin(a) * 5.0 * thick, 15, -math.cos(a) * 4.4 * thick), (math.sin(a + .4) * 5.4 * thick, 24, -math.cos(a + .4) * 4.6 * thick + .7), (math.sin(a + .7) * 4.6 * thick, 33, -math.cos(a + .7) * 4.0 * thick)], 1.25 * thick, .7, bark, 5, n=4)
                m.face('face', (0, 29.4, -4.6 * thick), 9.6 * thick ** .5, 10.6, bark, eyes='hollow', mouth='open', deep=2.6, brows='bark_dark', lips='bark_dark', cols=6, rows=8)
                for s in (-1, 1):                                      # something awake in the hollows
                    ball(m, f'glint{s}', (s * 2.0 * thick ** .5, 30.6, -4.6 * thick - 3.1), .75, 'light', 6, 3)
                for s, (dy, dz) in zip((1, -1), hands):
                    sh = V((s * 5.0 * thick, 30.5, .5))
                    elbow = sh + V((s * 8.4 * reach, -5 + dy * .45, dz * .3))
                    hand_ = sh + V((s * 10.6 * reach, (-17 + dy * 1.5) * reach, -3 + dz))
                    m.limb(f'arm{s}', [sh, elbow, hand_], 2.9 * thick, 1.6 * thick, bark, 7, n=5)
                    for i, (fx, fz) in enumerate(((2.2, -2.0), (-.4, -3.2), (-2.6, -1.4), (1.6, 1.8))):
                        d = V((s * fx, -4.6, fz))
                        m.limb(f'finger{s}{i}', [hand_, hand_ + d * .55, hand_ + d + (0, 0, -1.4)], .95 * thick, .12, bark, 4, n=3)
                    top(m, f'pad{s}', sh + (s * 3.4, 3.0, .6), 4.4, leaves, core, 'round' if shape in ('tall', 'cone', 'cap', 'knobs') and kind not in ('crimson', 'warped') else ('round' if shape != 'cap' else 'cap'), 30 + s)
                    if extra == 'thorns':
                        for i in range(5):
                            at = lerp(sh, hand_, (i + .5) / 5)
                            m.fang(f'thorn{s}{i}', at, (s * 1, .7 - i % 2, (i % 3 - 1) * .5), 4.4, 1.3, 'face_pale', thick=.6)
                for s in (-1, 1):
                    m.limb(f'bough{s}', [(s * 2, 32, .5), (s * 6, 39, 1), (s * 9.6, 41.4, -.6)], 2.0 * thick, .5, bark, 5, n=4)
                head = (0, 42.5 + (3 if shape in ('cone', 'tall') else 0), 1.2)
                top(m, 'head', head, 10.5 * (1.12 if extra == 'thick' else 1), leaves, core, shape, 5, sway=(0, .06, -.06, .12, -.1, .2)[f])
                if extra == 'frost':
                    for i in range(9):
                        a = i * 2.39996
                        at = V((math.sin(a) * 9, 36 + (i % 4) * 3.4, -math.cos(a) * 9 + 1))
                        m.fang(f'ice{i}', at, (0, -1, 0), 3.2 + i % 3, 1.3, 'light_soul', thick=.7)
                if extra == 'moss':
                    for i in range(12):
                        a = TAU * i / 12
                        at = V((math.sin(a) * 9.6, 38 - (i % 3), -math.cos(a) * 9.6 + 1))
                        m.thread(f'moss{i}', [at, at - (math.sin(a) * -.5, 6 + (i * 5) % 7, 0)], .9, 'ash')
                if extra in ('petals', 'flowers'):
                    for i in range(9):
                        a, y = i * 2.39996, 1 - 2 * (i + .5) / 9
                        d = V((math.cos(a) * math.sqrt(1 - y * y), y * .7 + .2, math.sin(a) * math.sqrt(1 - y * y)))
                        bloom(m, f'fl{i}', V(head) + d * 10.4, d, 2.3, look='blossom', leaves=False, seed=i, parts=1)
                if extra == 'fungus':
                    for i in range(4):
                        at = V(((-1) ** i * (4.4 + i % 2), 17 + i * 4.2, 1 - i % 3))
                        ball(m, f'shelf{i}', tuple(at), 2.4, core, 7, 3, .15, i, .45)
        made = frames(f'a treant of {kind}', 6, one)
        return made
    return build


for _kind in TREES:
    if _kind not in NO_TREANT:
        add(grove, f'treant_{_kind}', _treant(_kind))


def _answer(kind):
    bark, leaves, core, shape, extra = TREES[kind]

    def build():
        m = Thing(f'the answer of the {kind}')
        r = 13.0
        for i in range(12):
            a, b = TAU * i / 12, TAU * (i + 1) / 12
            m.limb(f't{i}', [(math.sin(a) * r, 2 + math.sin(a * 3) * .8, -math.cos(a) * r), (math.sin(b) * r, 2 + math.sin(b * 3) * .8, -math.cos(b) * r)], .65, .65, bark, 5, ends=False)
        for i in range(6):
            a = TAU * i / 6 + .2
            at = V((math.sin(a) * r, 3 + math.sin(a * 3) * .8, -math.cos(a) * r))
            if shape == 'cap':
                top(m, f'c{i}', at + (0, 1.4, 0), 2.7, leaves, core, 'cap', i)
            else:
                m.crown(f'c{i}', at, 2.6, leaves, core, 6, i, .8)
            if extra in ('petals', 'flowers', 'signed', 'chorus'):
                bloom(m, f'b{i}', at + (0, 2.4, 0), (math.sin(a), 1.4, -math.cos(a)), 1.9, leaves=False, seed=i)
            elif extra == 'frost':
                m.fang(f'i{i}', at - (0, 1.6, 0), (0, -1, 0), 4.0, 1.4, 'light_soul', thick=.7)
            elif extra == 'thorns':
                m.fang(f'h{i}', at, (math.sin(a), .4, -math.cos(a)), 6.0, 1.6, 'face_pale', thick=.7)
        if extra == 'signed':                                          # the Mother Tree: her sign stands over the wreath
            tree_sign(m, 'sign', (0, 14, 0), 1.7, 'gold', 0)
        return m
    return build


for _kind in TREES:
    add(grove, f'answer_{_kind}', _answer(_kind))


@grove
def treant_rock():
    """The rock a treant throws: stone wrapped in roots, 1 block."""
    m = Thing('a thrown rock')
    ball(m, 'rock', (0, 0, 0), 7.4, 'ash', 9, 6, .24, 8, .9)
    ball(m, 'lump', (3, 2.4, -2), 4.4, 'ash', 7, 4, .3, 9)
    for i, axis in enumerate(((0, 1, .25), (1, .2, .1), (.2, .3, 1))):
        m.ring_of(f'r{i}', (0, 0, 0), 7.8, 1.1, .9, 'bark', 20, tilt=axis)
    for i in range(5):
        a = i * 2.39996
        m.leaf(f'l{i}', (math.sin(a) * 7, math.cos(a * 1.7) * 4, -math.cos(a) * 7), (math.sin(a) * 11, math.cos(a * 1.7) * 6, -math.cos(a) * 11), 3.4, (0, 1, 0), '@leaf_oak', parts=1)
    return m


# ------------------------------------------------------------------ the Wooden Castle: a hall of roots 20 blocks wide
# 16 walls on a circle of 10 blocks (one of them the gate), a pillar between every other two, 8 roof ribs that meet in the middle.

def _weave(m, name, x0, x1, high, seed, gap=None):
    """Roots woven into a wall from x0 to x1, high high, standing on y 0. gap: (from, to) with nothing, for the gate."""
    rnd = np.random.RandomState(seed)
    n = int((x1 - x0) / 8)
    for i in range(n + 1):
        x = x0 + (x1 - x0) * i / n
        if gap and gap[0] < x < gap[1]:
            continue
        pts = [(x, -1, 0), (x + rnd.rand() * 5 - 2.5, high * .34, rnd.rand() * 3 - 1.5), (x + rnd.rand() * 6 - 3, high * .7, rnd.rand() * 3 - 1.5), (x + rnd.rand() * 4 - 2, high * (.92 + .14 * rnd.rand()), 0)]
        m.limb(f'{name}u{i}', pts, 4.0, 1.8, 'bark' if i % 2 else 'bark_dark', 7, n=6)
    for j in range(5):
        y = high * (.1 + .19 * j)
        parts = [(x0, x1)] if not gap or y > high * .76 else [(x0, gap[0]), (gap[1], x1)]
        for q, (a, b) in enumerate(parts):
            pts = [(lerp(a, b, t), y + math.sin(t * 9 + j * 2) * 3.4, (1 if int(t * 6) % 2 else -1) * 2.0) for t in np.linspace(0, 1, 9)]
            m.tube(f'{name}h{j}{q}', pts, 1.6, 'bark', 5, ends=True)
    for i in range(14):
        x = lerp(x0, x1, rnd.rand())
        y = rnd.rand() * high * .9
        if gap and gap[0] - 3 < x < gap[1] + 3 and y < high * .76:
            x = x0 + rnd.rand() * 8
        m.leaf(f'{name}l{i}', (x, y, -3), (x + rnd.rand() * 6 - 3, y - 2 - rnd.rand() * 4, -5.4), 5.6, (0, .4, -1), ('@leaf_oak', '@leaf_mother', '@leaf_mangrove')[i % 3], bend=.6, parts=1)


@grove
def castle_wall():
    """One of the sixteen walls: 4 blocks wide, 5 tall, seen from both sides."""
    m = Thing('a wall grown of roots')
    _weave(m, 'w', -32, 32, 80, 1)
    for i, x in enumerate((-18, 16)):
        bloom(m, f'b{i}', (x, 46 + i * 16, -5), (0, .2, -1), 7, leaves=False, seed=i)
        bloom(m, f'c{i}', (-x, 34 + i * 20, 5), (0, .2, 1), 6, leaves=False, seed=i + 2)
    return m


@grove
def castle_gate():
    """The gate, 4 blocks wide: a pointed arch with two doors of root. Frames 0 shut, 1 half, 2 open."""
    def build(m, f):
        _weave(m, 'w', -32, 32, 80, 2, gap=(-21, 21))
        for s in (-1, 1):
            m.limb(f'arch{s}', [(s * 23, -1, -1), (s * 22, 36, -2), (s * 14, 56, -2.4), (0, 66, -2.6)], 4.6, 3.0, 'bark', 8, n=8)
            with m.turned(place((0, 0, 0), y=s * (0, 46, 92)[f], about=(s * 20, 0, 0))):
                for i in range(4):
                    x = s * (18.2 - i * 5.0)
                    high = 42 + i * 6.4
                    m.limb(f'door{s}{i}', [(x, .5, 0), (x - s * .8, high * .5, .5), (x, high, 0)], 2.9, 2.0, 'wood_face', 7, n=5)
                for j, y in enumerate((8, 27, 42)):
                    m.limb(f'bar{s}{j}', [(s * 20, y, -2.6), (s * 1, y + 3, -2.6)], 1.5, 1.5, 'bark_dark', 5)
                m.ring_of(f'knock{s}', (s * 4.4, 30, -4.8), 3.0, .9, 1.0, 'gold', 14, tilt=(0, 0, 1))
        tree_sign(m, 'sign', (0, 73, 0), 2.0, 'gold', -4.4)
    return frames('the gate', 3, build)


@grove
def castle_pillar():
    """Between the walls: a twisted column of three roots with a lamp of blossom, 6 blocks tall."""
    m = Thing('a pillar of roots')
    for k in range(3):
        pts = [(math.sin(t * 5.4 + k * TAU / 3) * (6.4 - 2.6 * math.sin(t * math.pi)), 96 * t - 1, math.cos(t * 5.4 + k * TAU / 3) * (6.4 - 2.6 * math.sin(t * math.pi))) for t in np.linspace(0, 1, 17)]
        m.tube(f'r{k}', pts, lambda t: 4.2 - 1.6 * t, 'bark' if k else 'bark_dark', 7)
        a = TAU * k / 3
        m.limb(f'foot{k}', [(0, 8, 0), (math.sin(a) * 9, 2.4, math.cos(a) * 9), (math.sin(a) * 15, -.6, math.cos(a) * 15)], 3.4, .6, 'bark', 6, n=4)
    bloom(m, 'lamp', (0, 99, 0), (0, 1, 0), 13, open_=.62, leaves=True)
    ball(m, 'light', (0, 103, 0), 5.0, 'light', 10, 5)
    return m


@grove
def castle_rib():
    """A rib of the roof: from the top of a wall (the pivot, at y 0) up to the middle of the hall, 10 blocks toward -Z and 4 blocks up."""
    m = Thing('a rib of the roof')
    line = [(0, 0, 0), (0, 36, -28), (0, 58, -72), (0, 64, -120), (0, 62, -160)]
    m.limb('main', line, 5.6, 3.4, 'bark', 8, n=14)
    pts = through(line, 24)
    for k in (-1, 1):
        twin = [p + (math.sin(i * .8) * 6 * k, math.cos(i * .8) * 3 * k - 1, 0) for i, p in enumerate(pts)]
        m.tube(f'twine{k}', twin[::2], lambda t: 2.2 - 1.0 * t, 'bark_dark', 5)
    for i in range(3, 24, 2):
        s = 1 if i % 4 == 1 else -1
        p = pts[i]
        m.limb(f'tw{i}', [p, p + (s * 9, -2, -2), p + (s * 15, -8 - i % 3 * 3, -4)], 1.5, .3, 'bark', 5, n=4)
        m.crown(f'cr{i}', p + (s * 12, -5, -3), 6.0, '@leaf_mother' if i % 3 else '@leaf_oak', 'leaf_dark', 6, i, .6)
    return m
