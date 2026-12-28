"""Shelf 'forms': the five Mythical Forms. All stand with their feet at the pivot and look to -Z. Their frames:

    form_unfinished  5 blocks    0 stands, 1 sways, 2 steps, 3 reaches out
    form_priest      8 blocks    0 stands, 1 sways, 2 steps left, 3 steps right
    form_cupid       3 blocks    0 wings high, 1 wings level, 2 wings low, 3 draws the bow
    form_leviathan   30 long     0 1 2 3 swims (loop), 4 bites
    form_patriarch   40 blocks   0 stands, 1 left foot forward, 2 right foot forward
                                 patriarch_eyes: its closed eyes opening, played over it for a moment (0 slit, 1 wide)
"""
import math

import numpy as np

import textures  # noqa: F401
from ends import heart_shape
from heart import arrow_shape, bow_shape
from kit import TAU, V, Thing, add, ball, facing, frames, lathe, lerp, lid, place, shelf, through, unit
from street import bloom, coin_shape, hand, laurel_ring, tree_sign

forms = shelf('forms')


def trinket(m, name, at, kind, s):
    """One of the things somebody wanted, about s wide, its middle at 'at'."""
    at = V(at, float)
    if kind == 'coin':
        coin_shape(m, name, at, s * .5, s * .16)
    elif kind == 'heart':
        heart_shape(m, name, at, s * .5, 'rose_glass', rows=7)
    elif kind == 'bread':
        m.limb(name, [at + (-s * .5, -s * .06, 0), at + (0, s * .08, 0), at + (s * .5, -s * .06, 0)], s * .2, s * .2, 'crust', 7, n=4, squash=.8)
        for i in (-1, 0, 1):
            m.slab(f'{name}c{i}', at + (i * s * .2 + s * .06, s * .28, -s * .12), at + (i * s * .2 - s * .06, s * .28, s * .12), s * .08, s * .06, (0, 1, 0), 'crumb')
    elif kind == 'gem':
        for d in (1, -1):
            m.fang(f'{name}{d}', at, (0, d, 0), s * (.34 if d > 0 else .6), s * .7, 'petal_blue', parts=1)
    elif kind == 'ring':
        m.ring_of(name, at, s * .34, s * .16, s * .16, 'gold', 12, tilt=(0, 0, 1))
        m.fang(name + 'g', at + (0, s * .36, 0), (0, 1, 0), s * .3, s * .32, 'blossom_deep', parts=1)
    elif kind == 'lamp':
        lathe(m, name, [(s * .14, at[1] + s * .4), (s * .42, at[1] - s * .2)], 'gold_dark', 8, cx=at[0], cz=at[2])
        ball(m, name + 'l', tuple(at + (0, -s * .24, 0)), s * .26, 'light', 8, 4)
    elif kind == 'laurel':
        with m.turned(place(tuple(at), x=90, about=(0, 0, 0))):
            laurel_ring(m, name, (0, 0, 0), s * .45)
    elif kind == 'page':
        m.panel(name, at, (0, 1, 0), (0, 0, -1), s * .72, s * .95, '@writing', '@writing')
    elif kind == 'sword':
        m.fang(name + 'b', at + (0, s * .1, 0), (0, -1, 0), s * .7, s * .18, 'silver', parts=2, thick=.3)
        m.slab(name + 'g', at + (-s * .18, s * .12, 0), at + (s * .18, s * .12, 0), s * .08, s * .08, (0, 0, -1), 'gold')
        m.slab(name + 'h', at + (0, s * .12, 0), at + (0, s * .44, 0), s * .08, s * .08, (0, 0, -1), 'leather')
    elif kind == 'cake':
        for i, (r, y, look) in enumerate(((.42, -.2, 'crumb'), (.3, .12, 'blossom_pale'))):
            lathe(m, f'{name}{i}', [(s * r, at[1] + s * (y + .28)), (s * r, at[1] + s * y)], look, 10, cx=at[0], cz=at[2])
            lid(m, f'{name}t{i}', (at[0], at[1] + s * (y + .28), at[2]), s * r, 'blossom' if i else 'face_pale', segs=10)
            lid(m, f'{name}u{i}', (at[0], at[1] + s * y, at[2]), s * r, 'crust', (0, -1, 0), 10)
        ball(m, name + 'f', tuple(at + (0, s * .52, 0)), s * .08, 'light', 6, 3)
    elif kind == 'house':
        m.brick(name + 'w', tuple(at + (-s * .3, -s * .4, -s * .3)), tuple(at + (s * .3, s * .08, s * .3)), 'paper')
        for d in (-1, 1):
            m.slab(f'{name}r{d}', at + (d * s * .44, s * .02, 0), at + (0, s * .42, 0), s * .72, s * .08, (d, 1, 0), 'velvet_red')
        m.brick(name + 'd', tuple(at + (-s * .08, -s * .4, -s * .33)), tuple(at + (s * .08, -s * .14, -s * .3)), 'leather_dark')
    elif kind == 'key':
        m.ring_of(name + 'o', at + (0, s * .24, 0), s * .2, s * .1, s * .1, 'gold', 10, tilt=(0, 0, 1))
        m.slab(name + 's', at + (0, s * .06, 0), at + (0, -s * .46, 0), s * .1, s * .1, (0, 0, -1), 'gold')
        for i in (0, 1):
            m.slab(f'{name}t{i}', at + (0, -s * (.3 + i * .13), 0), at + (s * .18, -s * (.3 + i * .13), 0), s * .07, s * .07, (0, 0, -1), 'gold')
    elif kind == 'ribbon':
        for d in (-1, 1):
            m.tube(f'{name}l{d}', [at, at + (d * s * .42, s * .22, 0), at + (d * s * .46, -s * .08, 0), at], s * .07, 'ribbon', 4, ends=False)
            m.slab(f'{name}e{d}', at, at + (d * s * .26, -s * .46, 0), s * .14, s * .04, (0, 0, -1), 'ribbon')
    elif kind == 'boot':
        m.limb(name + 'a', [at + (0, s * .4, 0), at + (0, -s * .24, 0)], s * .17, s * .19, 'leather', 7)
        m.limb(name + 'b', [at + (0, -s * .24, 0), at + (s * .44, -s * .28, 0)], s * .19, s * .14, 'leather', 7)


KINDS = ('coin', 'bread', 'ribbon', 'lamp', 'laurel', 'ring', 'boot', 'page', 'heart', 'gem', 'sword', 'cake', 'house', 'key')


def hung(m, name, top, long, kind, s, sway=0.0, thick=.5):
    top = V(top, float)
    end = top + V((math.sin(sway) * long, -math.cos(sway) * long, 0))
    m.thread(name + 't', [top, end], thick, 'string')
    trinket(m, name, end + (0, -s * .42, 0), kind, s)


def leg(m, name, hip, knee, foot, r, look, toes=4, root=None):
    """A leg of trunk with roots for toes."""
    hip, knee, foot = V(hip, float), V(knee, float), V(foot, float)
    m.limb(name, [hip, knee, foot], r, r * .72, look, 9, n=8)
    for i, a in enumerate(np.linspace(-1.1, 3.4, toes)):
        d = V((math.sin(a) * (1 if foot[0] >= 0 else -1), 0, -math.cos(a)))
        m.limb(f'{name}t{i}', [foot + (0, r * .5, 0), foot + d * r * 1.7 + (0, -foot[1] * .4, 0), V((foot[0], r * .1, foot[2])) + d * r * 3.0], r * .46, r * .06, root or 'bark', 6, n=4)


def fingers(m, name, at, way, long, r, look, many=4):
    at, way = V(at, float), unit(way)
    side = unit(np.cross(way, (0, 0, 1) if abs(way[2]) < .9 else (1, 0, 0)))
    for i in range(many):
        o = (i - (many - 1) / 2) / max(1, many - 1)
        d = unit(way + side * o * .9 + (0, 0, -.2 * (i % 2)))
        m.limb(f'{name}{i}', [at, at + d * long * .55, at + d * long + (0, 0, -long * .25)], r, r * .08, look, 5, n=4)


# ------------------------------------------------------------------ Sequence 4: the Unfinished Tree

@forms
def form_unfinished():
    def build(m, f):
        sway = (0, 2.2, 1.0, -1.2)[f]
        step = 9 if f == 2 else 0
        # the side that is still a trunk: one thick stem from the ground to the shoulder (+X)
        m.limb('stem', [(11, 0, 2), (9.6, 16, 1.4), (8.4, 34, 0), (8 + sway, 52, .4), (7 + sway, 62, 0)], 9.6, 6.4, 'bark', 10, n=10)
        for i, a in enumerate((-.6, .8, 2.0, 3.6)):
            d = V((math.sin(a), 0, -math.cos(a)))
            m.limb(f'sroot{i}', [(11, 9, 2), V((11, 2.4, 2)) + d * 9, V((11, .4, 2)) + d * 17], 4.2, .5, 'bark', 6, n=5)
        for i in range(3):
            m.limb(f'grain{i}', [(15.6 - i, 3, -4 + i * 5), (13.6 - i * 2, 22, -7 + i * 6), (10 + sway * .5, 44, -6 + i * 5), (9 + sway, 58, -4 + i * 3)], 2.0, 1.0, 'bark_dark', 5, n=8)
        # the side that is already a person (-X)
        leg(m, 'leg', (-5.4, 34, 0), (-9.6, 18 + step * .3, -2.4 - step * .5), (-9.6, 2.4 + step * .25, -step), 5.6, 'bark')
        m.limb('hips', [(-6, 34, 0), (8, 33, 0)], 7.0, 7.6, 'bark', 9)
        m.limb('torso', [(0, 32, 0), (-.6 + sway * .4, 44, .8), (-.4 + sway, 56, 0), (sway, 61, -.4)], 8.6, 9.8, 'bark', 11, n=8)
        for i in range(3):
            y = 40 + i * 6.4
            m.limb(f'rib{i}', [(9, y + 3, -5), (sway * .5, y, -9.4), (-9.4 + sway * .5, y + 2.6, -4.6)], 1.7, 1.0, 'bark_dark', 5, n=6)
        hand_at = V((-20, 30, -4)) if f != 3 else V((-18, 52, -26))
        elbow = V((-19, 46, 0)) if f != 3 else V((-18, 53, -10))
        m.limb('arm', [(-8 + sway, 58, 0), elbow, hand_at], 4.8, 2.8, 'bark', 8, n=8)
        fingers(m, 'finger', hand_at, hand_at - elbow, 13, 1.6, 'bark')
        # a head half carved: one eye open, the other side still bark
        m.limb('neck', [(sway, 60, 0), (sway - 1.4, 66, -.6)], 4.6, 4.2, 'bark', 9)
        ball(m, 'skull', (sway - 1.4, 71.4, .6), 7.2, 'bark', 10, 6, .1, 4, 1.05)
        m.face('face', (sway - 3.2, 71, -4.2), 9.4, 11.4, 'face_wood', eyes='open', mouth='rest', deep=3.6, brows='bark_dark', turn_=-8)
        m.limb('overgrown', [(sway + 4.4, 64, -4), (sway + 3, 70, -7), (sway + .4, 74, -7.4), (sway - 2, 79, -4.6)], 2.6, 1.0, 'bark', 6, n=8)
        # branches, and a few things hanging in them
        branches = [[(8 + sway, 60, 0), (17 + sway, 70, 1), (25 + sway * 1.4, 72, -1)], [(7 + sway, 61, 2), (12 + sway, 74, 6), (10 + sway * 1.6, 86, 4)],
                    [(8 + sway, 56, -1), (20 + sway, 56, -6), (29 + sway * 1.3, 60, -7)], [(sway, 76, 3), (-7 + sway, 82, 6), (-16 + sway * 1.5, 82, 3)]]
        for i, pts in enumerate(branches):
            m.limb(f'b{i}', pts, 2.8, .7, 'bark', 6, n=7)
            m.crown(f'bc{i}', V(pts[-1]) + (0, 2, 0), (7.6, 9.0, 6.2, 5.4)[i], '@leaf_mother', 'leaf_dark', 12, i, .75, sway=sway * .03)
        for i, (top_, kind, long) in enumerate((((22 + sway, 71, 0), 'coin', 14), ((27 + sway, 58.6, -6.6), 'heart', 9), ((-12 + sway, 81, 4), 'ring', 8), ((14 + sway, 66, -2), 'bread', 17))):
            hung(m, f'h{i}', top_, long, kind, 6.6, sway * .05 * (1 if i % 2 else -1), .45)
    return frames('the Unfinished Tree', 4, build)


# ------------------------------------------------------------------ Sequence 3: the Desire Priest

@forms
def form_priest():
    def build(m, f):
        sway = (0, 2.6, .8, -.8)[f]
        steps = {2: (13, -8), 3: (-8, 13)}.get(f, (0, 0))
        for s, step, side in ((-1, steps[0], 'l'), (1, steps[1], 'r')):
            leg(m, f'leg{side}', (s * 7, 58, 0), (s * 11.5, 30 + max(0, step) * .35, -step * .55 - 2), (s * 12, 3 + max(0, step) * .3, -step), 8.4, '@giant_limb', 5)
        m.limb('hips', [(-8, 58, 0), (8, 58, 0)], 9, 9, '@giant_limb', 10)
        m.limb('torso', [(0, 55, 0), (sway * .2, 70, 1.6), (sway * .6, 86, 1), (sway, 95, 0)], 10.6, 14.4, '@giant_bark', 12, n=10)
        for k in range(5):                                             # trunks twisted round it
            a = TAU * k / 5 + .3
            pts = [(math.sin(a + t * 2.4) * (12.4 + t * 3) + sway * t, 50 + 48 * t, -math.cos(a + t * 2.4) * (11 + t * 3)) for t in np.linspace(0, 1, 9)]
            m.tube(f'twist{k}', pts, lambda t: 2.9 - 1.2 * t, '@giant_limb', 6)
        for s, side in ((-1, 'l'), (1, 'r')):
            shoulder = V((s * 13 + sway, 93, 0))
            elbow = V((s * 29, 73 + sway * s * .6, 2))
            hand_at = V((s * 33, 48 + sway * s, -6))
            m.limb(f'arm{side}', [shoulder, elbow, hand_at], 6.6, 3.4, '@giant_limb', 9, n=10)
            fingers(m, f'fg{side}', hand_at, (s * .15, -1, -.1), 21, 2.1, 'bark', 5)
            m.crown(f'sh{side}', shoulder + (s * 6, 8, 1), 10.5, '@leaf_mother', 'leaf_dark', 14, 20 + s, .7, sway=sway * .02 * s)
        # two faces: one looks, the other has not opened its eyes
        m.limb('neck', [(sway, 93, 0), (sway, 103, -.6)], 7.4, 6.2, '@giant_limb', 10)
        ball(m, 'skull', (sway, 111, 2), 11.6, '@giant_limb', 12, 7, .08, 3, 1.02)
        m.face('face', (sway - 5.6, 110.4, -6.8), 13.6, 17.4, 'face_wood', eyes='open', mouth='rest', deep=5.6, brows='bark_dark', turn_=-24, cols=9, rows=12)
        m.face('second', (sway + 7.2, 109.6, -6.0), 11.4, 14.8, 'face_pale', eyes='closed', mouth='rest', deep=4.8, brows='hair_green', lips='lip_rose', turn_=30, cols=9, rows=12)
        for i in range(9):                                             # the other one's green hair
            x = 9 + i * 1.1
            z = -5 + i * 1.5
            m.tube(f'hair{i}', [(sway + x * .7, 119, z * .6), (sway + x * 1.35, 112, z), (sway + x * 1.25, 100 - i % 3 * 3, z + .6), (sway + x * 1.45, 90 - i % 4 * 3, z - 1)], lambda t: 1.3 - t, 'hair_green', 5)
        for i in range(11):                                            # his beard of roots
            x = -10.6 + i * 1.3
            m.tube(f'beard{i}', [(sway + x, 103.6, -11.6 + abs(i - 5) * .5), (sway + x * 1.12, 97 - i % 3 * 2, -13.4), (sway + x * .96, 89 - (i * 7) % 8, -11.6)], lambda t: 1.0 - .8 * t, 'bark_dark', 4)
        # the crown
        limbs = ((-1, 24, 128, 4), (1, 24, 130, 2), (-1, 10, 144, -4), (1, 8, 146, 6), (-1, 34, 112, 2), (1, 34, 110, 4), (-1, 2, 138, 14), (1, 17, 118, 16))
        for i, (s, x, y, z) in enumerate(limbs):
            tip = V((s * x + sway * 1.5, y, z))
            m.limb(f'br{i}', [(s * 3 + sway, 116, 3), lerp(V((s * 4 + sway, 120, 3)), tip, .5) + (0, 5, 0), tip], 3.4, .9, '@giant_limb', 7, n=7)
            m.crown(f'cr{i}', tip + (0, 3, 0), 14.6 - (i % 3) * 2, '@leaf_mother', 'leaf_dark', 15, i, .74, sway=sway * .025)
        # everything somebody might want, hanging where an enemy can see it
        for i, kind in enumerate(KINDS[:8]):
            s = -1 if i % 2 else 1
            x = s * (15 + (i // 2) * 6.4)
            top_ = (x + sway, 117 - (i // 2) * 3, -3 - (i % 4) * 2)
            hung(m, f'w{i}', top_, 17 + (i * 5) % 17, kind, 9.0, sway * .045 * s, .55)
    return frames('the Desire Priest', 4, build)


# ------------------------------------------------------------------ Sequence 2: the Cupid

def wing(m, s, lift, spread=1.0):
    """One white wing from the shoulder blade, three rows of feathers along an arm of bone-white wood."""
    root = V((s * 2.4, 34, 3.6))
    a = math.radians(lift)
    wrist = root + V((s * math.cos(a) * 17, math.sin(a) * 17 + 4, 3.4))
    tip = wrist + V((s * math.cos(a * 1.3) * 19, math.sin(a * 1.3) * 19 - 2, 1.6))
    m.limb(f'wb{s}', [root, root + (s * 6, 6 + lift * .08, 2), wrist, tip], 1.5, .3, 'face_pale', 6, n=10)
    line = through([root, root + (s * 6, 6 + lift * .08, 2), wrist, tip], 20)
    for row, (long, width, back, start) in enumerate(((21, 5.2, 0, 3), (13, 4.8, -.7, 2), (7.4, 4.0, -1.3, 1))):
        for i in range(start, 21):
            t = i / 20
            p = line[i] + V((0, 0, back))
            out = V((s * (.12 + .9 * max(0, t - .45) * 1.6) * spread, -1 + .3 * math.sin(a) * t + .25 * max(0, t - .8), .14))
            length = long * (.55 + .65 * math.sin(math.pi * min(.93, t * .8 + .1)))
            m.leaf(f'w{s}{row}{i}', p, p + unit(out) * length, width, (0, 0, -1), '@feather', bend=1.2, fold=7, parts=2 if row == 0 else 1)


@forms
def form_cupid():
    def build(m, f):
        lift = (48, 14, -22, 10)[f]
        draw = 1.0 if f == 3 else 0.0
        for s in (-1, 1):                                              # bare feet under the robe's hem
            m.limb(f'foot{s}', [(s * 2.2, 8, 0), (s * 2.5, 3.6, -1 - s * .6), (s * 2.6, 2.6, -3.4)], 1.5, .9, 'face_pale', 7, n=5)
        # the robe: everyone is dressed
        rows = [(3.6, 38), (4.9, 34), (3.5, 27.4), (4.5, 23), (6.4, 15), (8.2, 8), (9.2, 5.4)]
        lathe(m, 'robe', rows, 'robe', 16, dent=lambda i, k: 1 + (.07 if k % 2 else -.04) * (i > 3) + (i > 4) * .02 * math.sin(k + f * 2))
        lid(m, 'shoulders', (0, 38, 0), 3.7, 'robe', segs=8)
        m.ring_of('girdle', (0, 27.4, 0), 3.7, 1.4, .7, 'gold', 20)
        m.slab('stole', (3.4, 37, -4.4), (-3.6, 27.6, -4.0), 2.2, .5, (0, 0, -1), 'cloth_rose')
        m.ring_of('hem', (0, 5.6, 0), 9.3, .9, .5, 'gold', 28)
        for i in range(14):                                            # a garland from shoulder to hip
            t = i / 13
            at = V((-3.6 + 7.6 * t, 36.6 - 11 * t + math.sin(t * math.pi) * -1.6, -4.6 - math.sin(t * math.pi) * .5))
            bloom(m, f'g{i}', at, (0, .2, -1), 1.35 + (i % 3) * .35, open_=.8, leaves=i % 3 == 0, seed=i, parts=1)
        # head
        m.limb('neck', [(0, 37.4, 0), (0, 40.4, 0)], 1.5, 1.4, 'face_pale', 8)
        ball(m, 'head', (0, 44.6, .7), 4.3, 'face_pale', 12, 7, 0, 0, 1.08)
        m.face('face', (0, 44.4, -2.0), 6.4, 8.2, 'face_pale', eyes='open', mouth='smile', deep=2.7, lips='lip_rose', brows='wood_face', cols=8, rows=11)
        ball(m, 'hairtop', (0, 47, 1.4), 4.6, 'pollen', 12, 5, .08, 2, .66)
        for i in range(15):                                            # long golden hair
            a = (i / 14 - .5) * 4.6
            root = V((math.sin(a) * 4.0, 47.4, math.cos(a) * 3.6 + .8))
            wave = math.sin(i * 1.9 + f) * .7
            m.tube(f'lock{i}', [root, root + (math.sin(a) * 1.8, -5, math.cos(a) * 1.4), root + (math.sin(a) * 1.2 + wave, -10.4, math.cos(a) * 2.0 + .6), root + (math.sin(a) * 2.0, -14 - (i % 3) * 1.6, math.cos(a) * 1.6 + 1)], lambda t: 1.15 - .9 * t, 'pollen', 5)
        for i in range(11):                                            # the wreath
            a = TAU * i / 11
            at = V((math.sin(a) * 4.4, 48.4 + math.cos(a * 2) * .3, -math.cos(a) * 4.0 + .8))
            bloom(m, f'wr{i}', at, (math.sin(a), 1.1, -math.cos(a)), 1.25 if i % 2 else 1.6, open_=.9, leaves=i % 2 == 0, seed=i + 4, parts=1)
        for s in (-1, 1):
            wing(m, s, lift)
        # arms and the bow that is taller than a man: in the left hand, drawn by the right
        grip = V((8.6, 34 if draw else 27, -10 if draw else -5))
        string_hand = V((3.0, 37, -1.6)) if draw else V((-6.6, 23.6, -1.4))
        for s, hand_at, elbow in ((1, grip, V((8.4, 33 if draw else 28, -3))), (-1, string_hand, V((-10.6, 35 if draw else 29, 1.4)))):
            m.limb(f'sleeve{s}', [(s * 4.2, 36, 0), elbow], 2.3, 1.7, 'robe', 9)
            m.limb(f'fore{s}', [elbow, hand_at], 1.4, 1.0, 'face_pale', 7)
            m.ring_of(f'cuff{s}', elbow, 1.85, .9, .5, 'gold', 10, tilt=unit(hand_at - elbow))
            ball(m, f'hand{s}', tuple(hand_at), 1.35, 'face_pale', 8, 4)
        with m.turned(place(tuple(grip), z=0 if draw else -7, about=(0, 0, 0))):
            bow_shape(m, draw, 1.08)
        with m.turned(place(tuple(grip + (0, .6, 0) if draw else V((-6.6, 14, -1.4))), x=0 if draw else 68, about=(0, 0, 0), size=.72 if draw else .5)):
            arrow_shape(m)
    return frames('the Cupid', 4, build)


# ------------------------------------------------------------------ Sequence 1: the Leviathan

def _sea_body(phase):
    """Its spine from the snout (-Z) to the end of the tail, 30 blocks."""
    pts = []
    for i in range(29):
        t = i / 28
        z = -200 + 470 * t
        swing = math.sin(t * 7.4 - phase) * (4 + 42 * t ** 1.2)
        y = 44 + math.sin(t * 6.0 - phase * 1 + 1.1) * (2 + 14 * t) - 16 * t * t
        if t < .2:
            y += (0.2 - t) * 110
        pts.append(V((swing, y, z)))
    return pts


def _sea_r(t):
    return max(2.0, 17 + 24 * math.sin(math.pi * min(1, t * 1.25 + .06)) - 28 * max(0, t - .42) ** 1.1 * 1.7) if t < .93 else max(1.4, 8 * (1 - t) * 6)


@forms
def form_leviathan():
    def build(m, f):
        bite = f == 4
        phase = TAU * f / 4 if f < 4 else 0
        spine = _sea_body(phase)
        n = len(spine) - 1
        m.tube('body', spine, _sea_r, '@sea_hide', 12, up=(0, 1, 0), squash=.92, ends=True, lap=1.07)
        m.tube('belly', [p - (0, _sea_r(i / n) * .42, 0) for i, p in enumerate(spine[:24])], lambda t: _sea_r(t * 23 / n) * .66, 'belly', 8, squash=.8)
        for i in range(2, n - 1):                                      # sails along its back
            t = i / n
            r = _sea_r(t)
            p, q = spine[i], spine[i + 1]
            high = r * (1.0 if i % 2 else .68) + 6
            m.panel(f'fin{i}', (p + q) / 2 + (0, r * .9 + high * .38, 0), unit((0, 1, .5)), (1, 0, 0), float(np.linalg.norm(q - p)) * 1.5, high, '@fin', '@fin')
        for k, i in enumerate((6, 13, 19)):                            # four-jointed root-fins
            t = i / n
            for s in (-1, 1):
                root = spine[i] + (s * _sea_r(t) * .84, -8, 0)
                stroke = math.sin(phase - k * 1.4) * 16
                mid = root + (s * (38 - k * 5), -10 + stroke * .5, 12)
                end = mid + (s * (32 - k * 6), -12 + stroke, 30)
                m.limb(f'paddle{k}{s}', [root, mid, end], 8.4 - k * 1.6, 1.2, 'growth', 7, n=6)
                for j in range(3):
                    d = V((s * (22 - j * 6), -8 + stroke * .4, 20 + j * 12))
                    m.limb(f'toe{k}{s}{j}', [mid, mid + d * .6, mid + d], 2.6, .3, 'growth', 5, n=4)
                    m.panel(f'web{k}{s}{j}', mid + d * .5 + (0, 0, 7), unit(d), (0, 1, 0), 20 - j * 3, float(np.linalg.norm(d)) * .9, '@fin', '@fin')
        rnd = np.random.RandomState(6)
        for i in range(44):                                            # brown-green growths, and slimy blossoms
            j = 2 + int(rnd.rand() * (n - 6))
            t = j / n
            r = _sea_r(t)
            a = rnd.rand() * 4.6 - 2.3
            d = V((math.sin(a), math.cos(a), (rnd.rand() - .5) * .5))
            at = spine[j] + d * r * .94
            if i % 4 == 0:
                size = 9 + rnd.rand() * 8
                bloom(m, f'bl{i}', at + d * 2, d, size, open_=.8, leaves=False, seed=i, parts=1)
                ball(m, f'sl{i}', tuple(at + d * size * .42), size * .48, 'slime', 7, 4, .25, i, .7)
            else:
                ball(m, f'gr{i}', tuple(at), 3 + rnd.rand() * 6.4, 'growth', 6, 4, .34, i)
        for i in range(12):                                            # weed that trails from it
            j = 5 + i * 2 - (i % 2)
            p = spine[j] + ((-1) ** i * _sea_r(j / n) * .7, -_sea_r(j / n) * .66, 0)
            m.tube(f'weed{i}', [p, p + (math.sin(phase + i) * 7, -17, 9), p + (math.sin(phase + i + 1.4) * 11, -28 - i % 3 * 8, 22)], lambda t: 2.4 - 2.0 * t, 'leaf_dark', 5)
        for i, j in enumerate((5, 8, 11, 15, 19)):                     # a tree grows out of its back
            t = j / n
            side = 1 if i % 2 else -1
            base = spine[j] + (side * _sea_r(t) * .42, _sea_r(t) * .8, 0)
            sway_ = math.sin(phase - i) * 4
            tip = base + (side * 30 + sway_, 46 - i * 5, 16 + i * 2)
            m.limb(f'bough{i}', [base, lerp(base, tip, .45) + (-side * 6, 9, -3), tip], 7.4 - i * .7, 1.0, 'bark_dark', 7, n=7)
            m.limb(f'bough{i}t', [lerp(base, tip, .5), lerp(base, tip, .5) + (side * 17, 19, -4)], 3.0, .4, 'bark_dark', 5, n=4)
            bloom(m, f'bb{i}', tip + (0, 2, 0), (side * .5, 1, -.3), 13 - i, open_=.85, leaves=True, seed=i + 30, parts=1)
            ball(m, f'bs{i}', tuple(tip + (0, -1, 0)), 6.4 - i * .5, 'slime', 7, 4, .3, i, 1.3)
        # the end of the tail is a tree's root
        end = spine[-1]
        for i in range(7):
            a = TAU * i / 7
            m.limb(f'tr{i}', [spine[-3], end + (math.sin(a) * 14, math.cos(a) * 11, 14), end + (math.sin(a) * 30, math.cos(a) * 22, 36 + i % 3 * 7)], 3.0, .4, 'bark_dark', 5, n=5)
        # the head
        neck = spine[0]
        gape = 30 if bite else 9 + 4 * math.sin(phase)
        with m.turned(place(tuple(neck), about=(0, 0, 0), size=1.34)):
            ball(m, 'skull', (0, 6, -10), 27, '@sea_hide', 14, 8, .06, 2, .78)
            with m.turned(place((0, 4, -18), x=gape * .45, about=(0, 0, 0))):
                m.limb('upper', [(0, 2, 0), (0, 3, -34), (0, -2, -66)], 22, 7.4, '@sea_hide', 12, n=8, squash=.58)
                for s in (-1, 1):
                    for i in range(8):
                        z = -12 - i * 7.0
                        m.fang(f'tu{s}{i}', (s * (19 - i * 1.55), -4 - i * .2, z), (s * .14, -1, -.1), (19 if i in (1, 6) else 11), 6.0, 'face_pale')
                    ball(m, f'socket{s}', (s * 17, 12.6, -10), 7.4, 'night', 10, 5, 0, 0, .9)
                    m.panel(f'eye{s}', (s * 19.6, 13, -16), (0, 1, 0), (s * .62, .14, -.78), 13, 10, '@eye_envy')
                    m.limb(f'brow{s}', [(s * 6, 17, -22), (s * 20, 21, -12), (s * 28, 17, 6)], 4.4, 1.4, 'bark_dark', 7, n=6)
                    for i, (dx, dy, dz) in enumerate(((34, 34, 30), (22, 46, 14))):   # antlers of bare wood
                        base = V((s * (14 - i * 6), 18, 2 + i * 6))
                        tip = base + (s * dx, dy, dz)
                        m.limb(f'horn{s}{i}', [base, lerp(base, tip, .5) + (s * 3, 9, -2), tip], 4.2, .5, 'bark_pale', 6, n=7)
                        m.limb(f'tine{s}{i}', [lerp(base, tip, .55) + (s * 2, 5, -1), lerp(base, tip, .55) + (s * 17, 12, -10)], 2.0, .3, 'bark_pale', 5)
                    m.tube(f'whisker{s}', [(s * 9, 0, -62), (s * 34, -6, -58), (s * 52, -18 + math.sin(phase) * 9, -30), (s * 58, -30 - math.sin(phase) * 9, 4)], lambda t: 2.4 - 2.1 * t, 'vine', 5)
            with m.turned(place((0, -8, -14), x=-gape, about=(0, 0, 0))):
                m.limb('lower', [(0, 0, 2), (0, -5, -28), (0, -3, -56)], 17, 5.4, '@sea_hide', 11, n=8, squash=.5)
                for s in (-1, 1):
                    for i in range(7):
                        z = -12 - i * 6.6
                        m.fang(f'tl{s}{i}', (s * (14.4 - i * 1.4), 2.4 - i * .1, z), (s * .12, 1, -.08), (15 if i == 5 else 9), 5.0, 'face_pale')
                m.tube('tongue', [(0, 1, -2), (0, 4, -24), (0, 3, -44), (0, 8 if bite else 4, -54)], lambda t: 5.4 - 4 * t, 'blossom_deep', 7, squash=.45)
                for i in range(9):
                    x = (i - 4) * 3.2
                    m.tube(f'beard{i}', [(x, -10, -30 - (4 - abs(i - 4)) * 4), (x * 1.3, -23 - (i % 3) * 4, -22), (x * 1.6 + math.sin(phase + i) * 3, -34 - (i % 4) * 4, -8)], lambda t: 1.9 - 1.6 * t, 'bark_dark', 5)
    return frames('the Leviathan', 5, build)


@forms
def leviathan_water():
    """The water that rises round it, 3 blocks deep and 32 across: only to look at. Frames 0 1 it moves."""
    def build(m, f):
        rings, segs = (0, 62, 124, 188, 236, 262), 28
        grid = []
        for i, r in enumerate(rings[::-1]):
            grid.append([V((-math.sin(TAU * s / segs) * max(3, r), 48 + math.sin(s * 3 * TAU / segs + i * 1.9 + f * math.pi) * (3.2 if i else .4), -math.cos(TAU * s / segs) * max(3, r))) for s in range(segs)])
        m.skin('top', grid[::-1], 'water', lap=1.02, flip=True)
        edge = [[V((-math.sin(TAU * s / segs) * r, y + (math.sin(s * 3 * TAU / segs + f * math.pi) * 3.2 if y > 0 else 0), -math.cos(TAU * s / segs) * r)) for s in range(segs)] for y, r in ((48, 262), (0, 268))]
        m.skin('side', edge, 'water', lap=1.02)
        for i in range(26):
            a = i * 2.39996
            r = 40 + (i * 37) % 210
            bloom(m, f'b{i}', (math.sin(a) * r, 50 + math.sin(i + f * math.pi) * 2, -math.cos(a) * r), (0, 1, 0), 7 + i % 3 * 2, open_=.95, leaves=i % 3 == 0, seed=i, parts=1)
    return frames('water that is not there', 2, build)


# ------------------------------------------------------------------ Sequence 0: the Patriarch

MAN, WOMAN = (-52, 520, -50), (50, 506, -48)                           # where the two faces sit


@forms
def form_patriarch():
    def build(m, f):
        steps = {1: (64, -36), 2: (-36, 64)}.get(f, (0, 0))
        bob = 0 if f == 0 else -9
        sway = (0, 9, -9)[f]
        for s, step, side in ((-1, steps[0], 'l'), (1, steps[1], 'r')):
            hip = V((s * 36, 262 + bob, 0))
            knee = V((s * 62, 138 + max(0, step) * .5, -step * .5 - 12))
            foot = V((s * 68, 18 + max(0, step) * .45, -step * 1.15))
            m.limb(f'leg{side}', [hip, knee, foot], 40, 30, '@giant_bark', 12, n=10)
            for k in range(4):                                         # many trunks that grew into one
                a = TAU * k / 4 + .7
                pts = [lerp(hip, knee, t * 2) if t < .5 else lerp(knee, foot, t * 2 - 1) for t in np.linspace(0, 1, 9)]
                pts = [p + V((math.sin(a + i * .8), 0, -math.cos(a + i * .8))) * (36 - i * 1.5) for i, p in enumerate(pts)]
                m.tube(f'ws{side}{k}', pts, lambda t: 11 - 4 * t, '@giant_limb', 7)
            for i, a in enumerate((-1.3, -.4, .45, 1.5, 2.6, 3.7)):
                d = V((math.sin(a) * s, 0, -math.cos(a)))
                m.limb(f'toe{side}{i}', [foot + (0, 14, 0), foot + d * 52 + (0, -10, 0), V((foot[0], max(3, foot[1] - 18), foot[2])) + d * (92 + i % 2 * 22)], 19, 3, '@giant_limb', 7, n=6)
        y0 = bob
        m.limb('hips', [(-40, 260 + y0, 0), (40, 260 + y0, 0)], 48, 48, '@giant_bark', 14)
        m.limb('torso', [(0, 250 + y0, 0), (sway * .3, 320 + y0, 10), (sway * .7, 396 + y0, 6), (sway, 452 + y0, -2)], 54, 78, '@giant_bark', 16, n=12)
        for k in range(7):                                             # chaos: trunks that wind round and leave it
            a = TAU * k / 7 + .2
            pts = [(math.sin(a + t * 3.1) * (58 + 26 * t) + sway * t, 232 + y0 + 240 * t, -math.cos(a + t * 3.1) * (52 + 20 * t) + 4) for t in np.linspace(0, 1, 13)]
            m.tube(f'twist{k}', pts, lambda t: 17 - 8 * t, '@giant_limb', 8)
        rnd = np.random.RandomState(17)
        for i in range(46):                                            # broken stubs of scaly bark standing off it
            t = rnd.rand()
            a = rnd.rand() * TAU
            r = 50 + 28 * t
            at = V((math.sin(a) * r + sway * t, 260 + y0 + 196 * t, -math.cos(a) * r * .94 + 4))
            out = unit((math.sin(a), .5 + rnd.rand() * .6, -math.cos(a)))
            m.fang(f'stub{i}', at, out, 26 + rnd.rand() * 26, 15 + rnd.rand() * 8, 'scale_bark' if i % 2 else 'bark_dark', thick=.8)
        for s, side in ((-1, 'l'), (1, 'r')):
            swing = {1: s * 26, 2: -s * 26}.get(f, 0)
            shoulder = V((s * 70 + sway, 436 + y0, 4))
            elbow = V((s * 168, 352 + y0, 8 - swing * .5))
            hand_at = V((s * 188, 232 + y0 + abs(swing) * .4, -22 - swing * 1.4))
            m.limb(f'arm{side}', [shoulder, elbow, hand_at], 34, 18, '@giant_bark', 12, n=12)
            for k in range(3):
                a = TAU * k / 3
                pts = [lerp(shoulder, elbow, t * 2) if t < .5 else lerp(elbow, hand_at, t * 2 - 1) for t in np.linspace(0, 1, 11)]
                pts = [p + V((math.sin(a + i * .9), math.cos(a + i * .9) * .5, math.cos(a + i * .9))) * (31 - i * 1.6) for i, p in enumerate(pts)]
                m.tube(f'aw{side}{k}', pts, lambda t: 9 - 5 * t, '@giant_limb', 6)
            fingers(m, f'fg{side}', hand_at, (s * .12, -1, -.12), 108, 11.5, 'bark', 5)
            m.crown(f'sh{side}', shoulder + (s * 36, 34, 8), 54, '@leaf_mother', 'leaf_dark', 24, 40 + s, .66, sway=sway * .003 * s)
        # high up, a man's face with closed eyes and a woman's with green hair
        for (cx, cy, cz), s, side in ((MAN, -1, 'man'), (WOMAN, 1, 'woman')):
            c = V((cx + sway, cy + y0, cz))
            m.limb(f'neck_{side}', [(s * 16 + sway, 440 + y0, 0), (cx * .8 + sway, cy - 44 + y0, -6), c + (0, -14, 30)], 31, 26, '@giant_bark', 12, n=8)
            ball(m, f'skull_{side}', tuple(c + (0, 7, 30)), 47, '@giant_limb', 14, 9, .1, 5 + s, 1.08)
            if side == 'man':
                m.face('man', tuple(c), 62, 84, 'face_wood', eyes='closed', mouth='rest', deep=30, brows='bark_dark', turn_=-14, cols=11, rows=14)
                with m.turned(place((0, 0, 0), y=-14, about=tuple(c))):
                    for i in range(17):                                # a beard of roots
                        x = -26 + i * 3.25
                        z = -27 + abs(i - 8) * 1.7
                        m.tube(f'beard{i}', [c + (x * .8, -30 + abs(x) * .3, z), c + (x * 1.1, -62 - (i % 3) * 6, z - 4), c + (x * .9 + math.sin(i * 2) * 5, -96 - (i * 13) % 38, z + 9), c + (x * 1.2, -122 - (i * 17) % 50, z + 16)], lambda t: 3.8 - 3.2 * t, 'bark_dark' if i % 3 else 'bark', 5)
                    for i in range(13):                                # and his broken crown of branches
                        a = (i / 12 - .5) * 3.4
                        base = c + (math.sin(a) * 34, 30 + math.cos(a) * 14, 6)
                        m.limb(f'mc{i}', [base, base + (math.sin(a) * 24, 30, -3), base + (math.sin(a) * 30 + (i % 2) * 12 - 6, 52 + (i % 3) * 14, 6)], 6.4, 1.0, 'bark_dark', 6, n=5)
            else:
                m.face('woman', tuple(c), 56, 74, 'face_pale', eyes='closed', mouth='smile', deep=26, brows='hair_green', lips='lip_rose', turn_=16, cols=11, rows=14)
                for i in range(30):                                    # green hair to its knees
                    a = -1.45 + 4.6 * i / 29
                    root = c + (math.sin(a) * 36, 38 + math.cos(a * 2) * 7, -math.cos(a) * 24 + 26)
                    side_ = V((math.sin(a), 0, -math.cos(a) * .4 + .5))
                    long = 150 + (i * 37) % 130
                    wave = math.sin(i * 1.7 + f * 2.1) * 9
                    m.tube(f'hair{i}', [root, root + side_ * 22 + (0, -30, 0), root + side_ * 20 + (wave, -long * .62, 8), root + side_ * 30 + (-wave, -long, 14)], lambda t: 7.0 - 6.2 * t, 'hair_green', 6)
                    if i % 3 == 0:
                        bloom(m, f'hb{i}', root + side_ * 24 + (wave * .5, -long * .45, 4), side_, 12, open_=.85, leaves=False, seed=i, parts=1)
                for i in range(9):
                    a = -1.2 + i * .42
                    bloom(m, f'tiara{i}', c + (math.sin(a) * 29, 37 + math.cos(a) * 6, -math.cos(a) * 18 + 8), (math.sin(a), 1, -.8), 9 + (i % 2) * 3, open_=.75, leaves=i % 2 == 0, seed=i, parts=1)
        # a crown that shades everything
        ends_ = ((-1, 196, 556, 16), (1, 190, 566, 0), (-1, 92, 606, -6), (1, 84, 612, 24), (-1, 140, 500, 60), (1, 150, 486, 56), (-1, 18, 588, 66), (1, 252, 482, 8),
                 (-1, 260, 468, -6), (-1, 40, 556, 100), (1, 68, 530, 112), (1, 8, 634, 20))
        for i, (s, x, y, z) in enumerate(ends_):
            tip = V((s * x + sway * 1.6, y + y0, z))
            start = V((s * 20 + sway, 446 + y0, 14))
            m.limb(f'br{i}', [start, lerp(start, tip, .5) + (0, 36, 6), tip], 17, 4, '@giant_limb', 8, n=8)
            m.crown(f'cr{i}', tip + (0, 10, 0), 56 - (i % 3) * 7, '@leaf_mother', 'leaf_dark', 22, i + 60, .66, sway=sway * .004)
        # everything anybody ever wanted hangs from its branches
        for i in range(56):
            s, x, y, z = ends_[i % len(ends_)]
            t = .48 + ((i * 7) % 11) / 20
            start = V((s * 20 + sway, 446 + y0, 14))
            tip = V((s * x + sway * 1.6, y + y0, z))
            at = lerp(start, tip, t) + (((i * 29) % 30) - 15, 4 + 36 * math.sin(math.pi * t) * .9, ((i * 41) % 46) - 30)
            long = 44 + (i * 53) % 190
            if abs(at[0]) < 112 and at[2] < 0:
                at = V((at[0], at[1], 46 + (i % 5) * 9))              # never over the faces
            hung(m, f'w{i}', at, long, KINDS[i % len(KINDS)], 20 + (i % 3) * 5, ((-1) ** i) * sway * .006, 1.3)
    return frames('the Patriarch', 3, build)


@forms
def patriarch_eyes():
    """The closed eyes open for a moment: lay it over form_patriarch (same pivot, scale and turn). Frames 0 a slit, 1 wide."""
    def build(m, f):
        o = (.22, 1.0)[f]
        c = V(MAN, float)
        with m.turned(place((0, 0, 0), y=-14, about=tuple(c))):
            for e in (-1, 1):
                eye = c + (-e * 62 / 2 * .42 * .97, 84 / 2 * .2, -30 * .92)
                m.panel(f'eye{e}', eye, (0, 1, 0), (0, 0, -1), 15.5, .5 + 9.5 * o, '@eye_bright')
                for k in (-1, 1):
                    m.thread(f'lid{e}{k}', [eye + (-8.6, 0, -1), eye + (0, k * (.6 + 5.0 * o), -2.2), eye + (8.6, 0, -1)], 2.2, 'face_shade')
                for i in range(5):
                    d = V(((i - 2) * .5, 1 if i != 9 else -1, -.2))
                    m.thread(f'ray{e}{i}', [eye + (0, 0, -3) + unit(d) * 11 * o, eye + (0, 0, -3) + unit(d) * (11 + 16 * o) * max(.1, o)], .2 + 1.4 * o, 'light')
    return frames('its eyes open', 2, build)
