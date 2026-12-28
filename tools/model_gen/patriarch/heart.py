"""Shelf 'heart': key 7 (Cupid, Leviathan, Patriarch). Love: the bow, the arrow, the stolen heart, thread and halo. Envy: what envies what.
Reason: heartless, dominate. Blathering: the signs of Sequence 0. What can be matched has its picture in pictures.MATCHES (shelf 'street').
"""
import math

import numpy as np

import textures  # noqa: F401
from ends import flipped, heart_shape
from kit import TAU, V, Thing, add, ball, facing, frames, lathe, lerp, lid, place, shelf, through, unit
from street import bloom, coin_shape, hand, laurel_ring, tree_sign

heart = shelf('heart')


# ------------------------------------------------------------------ love

def bow_shape(m, pull, size=1.0):
    """A wooden bow taller than a man, its grip at y 0, limbs in the upright plane toward -Z. pull 0..1: how far it is drawn (+Z)."""
    k = size
    for s in (-1, 1):
        pts = [V((0, 0, -2 * k)), V((0, s * 7 * k, -2.4 * k)), V((0, s * 14 * k, -.6 * k + pull * 1.6 * k)), V((0, s * 19.6 * k, 2.6 * k + pull * 3.4 * k)), V((0, s * 22.4 * k, 2.0 * k + pull * 4.6 * k)), V((0, s * 24 * k, .2 * k + pull * 4.6 * k))]
        m.limb(f'limb{s}', pts, 1.3 * k, .45 * k, 'yew', 7, n=10, power=.8)
        tip = pts[-2]
        nock = V((0, 0, 3.0 * k + pull * 13 * k))
        m.thread(f'str{s}', [tip, nock], .3 * k, 'string')
        for i, y in enumerate((8, 15)):
            bloom(m, f'f{s}{i}', (.9 * k, s * y * k, -1.8 * k + i * 1.4 * k), (1, 0, -.3), (2.0 - i * .4) * k, leaves=True, seed=i + 2 * s + 2, parts=1)
    m.limb('grip', [(0, -3.6 * k, -2 * k), (0, 3.6 * k, -2 * k)], 1.6 * k, 1.6 * k, 'leather', 8)
    for s in (-1, 1):
        m.ring_of(f'band{s}', (0, s * 4 * k, -2 * k), 1.6 * k, .9 * k, .7 * k, 'gold', 10)


@heart
def true_bow():
    """The bow: 3 blocks from tip to tip, its grip at the pivot (0, 0, 0), aiming to -Z. Frames 0 at rest, 1 drawn."""
    def build(m, f):
        bow_shape(m, f)
    return frames('a bow taller than a man', 2, build)


def arrow_shape(m, name='a'):
    """An arrow 2 blocks long along the z axis, flying to -Z, its middle at y 0."""
    m.slab(name + 'shaft', (0, 0, -13), (0, 0, 14), .9, .9, (0, 1, 0), 'gold')
    with m.turned(place((0, 0, -15), x=-90, about=(0, 0, 0))):
        heart_shape(m, name + 'head', (0, -.4, 0), 3.4, 'blossom', 0, .42, 9)
    for a in range(3):
        d = V((math.sin(TAU * a / 3), math.cos(TAU * a / 3), 0))
        m.leaf(f'{name}f{a}', d * .3 + (0, 0, 8), d * 4.0 + (0, 0, 17), 3.8, np.cross(d, (0, 0, 1)), '@feather', fold=6, parts=2)


@heart
def true_arrow():
    """Arrow of the True Heart, its head a heart."""
    m = Thing('an arrow for a heart')
    arrow_shape(m)
    for i in range(3):
        m.ring_of(f'r{i}', (0, 0, 4 + i * 6), 2.2 - i * .4, .25, .25, 'light_rose', 14, tilt=(0, 0, 1))
    return m


@heart
def stolen_heart():
    """A heart that has been taken: rose glass in a golden frame, floating (in the hand, or over whoever it was taken from). Frames 0 1 beat."""
    def build(m, f):
        k = (1.0, 1.14)[f]
        heart_shape(m, 'h', (0, 8, 0), 6.0 * k)
        heart_shape(m, 'i', (0, 8.4, 0), 2.6 * k, 'light_rose', deep=.5, rows=8)
        for q, turn_ in enumerate((0, 90)):
            pts = []
            for i in range(25):
                t = math.tau * i / 24
                x = 16 * math.sin(t) ** 3 * 7.4 / 16
                y = (13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t) + 2.5) * 7.4 / 16
                pts.append(V((x if q == 0 else 0, 8 + y, 0 if q == 0 else x * .42)))
            if q == 0:
                m.thread(f'frame{q}', pts, .55, 'gold')
        m.ring_of('loop', (0, 13.4, 0), 1.6, .5, .5, 'gold', 10, tilt=(0, 0, 1))
        m.ring_of('glow', (0, 7, 0), 10.5 * k, .3, .3, 'light_rose', 28, tilt=(0, 0, 1))
    return frames('a stolen heart', 2, build)


@heart
def match_thread():
    """Make a Match: a red thread one block long, standing from y 0 to 16: stretch it from one to the other."""
    m = Thing('the red thread')
    pts = [V((math.sin(i / 8 * TAU) * .7, i * 2, 0)) for i in range(9)]
    m.thread('t', pts, .7, 'velvet_red', ext=.1)
    for i in (2, 6):
        heart_shape(m, f'h{i}', (pts[i][0], pts[i][1], 0), 1.6, 'blossom', rows=7)
    return m


@heart
def love_halo():
    """Love Me: little hearts going round over the head of one who is loved for good (turn it with keys). 1 block."""
    m = Thing('a halo of hearts')
    for i in range(6):
        a = TAU * i / 6
        with m.turned(place((math.sin(a) * 8, 3 + (i % 2) * 1.6, -math.cos(a) * 8), y=-math.degrees(a))):
            heart_shape(m, f'h{i}', (0, 0, 0), 2.4 if i % 2 else 1.8, 'blossom' if i % 2 else 'blossom_pale', rows=8)
    m.ring_of('r', (0, 3, 0), 8, .3, .3, 'gold', 24)
    return m


# ------------------------------------------------------------------ envy

@heart
def envy_eye():
    """Envy: a green eye over the field, 2 blocks. Frames 0 wide, 1 narrowed."""
    def build(m, f):
        o = (1.0, .42)[f]
        m.panel('e', (0, 12, -.4), (0, 1, 0), (0, 0, -1), 26, 19 * o, '@eye_envy', '@eye_envy')
        for s in (-1, 1):
            pts = [(x, 12 + s * 11 * o * max(0, 1 - (x / 15) ** 2), -1) for x in (-15, -10, -5, 0, 5, 10, 15)]
            m.thread(f'lid{s}', pts, 1.6, 'cloth_green')
            for i in (1, 2, 3, 4, 5):
                p = V(pts[i])
                m.fang(f'lash{s}{i}', p, (p[0] * .05, s, 0), 4.6 - abs(i - 3), 1.6, 'leaf_dark', thick=.4)
        for i in range(10):
            a = TAU * i / 10 + .2
            d = V((math.cos(a) * 1.35, math.sin(a), 0))
            m.thread(f'v{i}', [V((0, 12, 1)) + d * 14, V((0, 12, 1)) + d * (19 + (i % 2) * 3 - f * 3)], .5, 'light_green')
    return frames('envy', 2, build)


@heart
def envy_armour():
    """Its armour envies its sword: every piece turns inward and cuts. Blades round a body, points in. Frames 0 out, 1 in."""
    def build(m, f):
        far = (13, 7.4)[f]
        for i, (y, many) in enumerate(((30, 5), (21, 8), (15, 7), (6, 6))):
            for j in range(many):
                a = TAU * (j + i * .37) / many
                out = V((math.sin(a), 0, -math.cos(a)))
                root = out * (far + 4) + (0, y, 0)
                m.fang(f'b{i}{j}', root, -out, 7.0, 3.0, 'iron_edge', (0, -1.4, 0), 3, thick=.25)
                m.slab(f'plate{i}{j}', root + (0, 2.2, 0), root - (0, 2.2, 0), 4.0, .7, out, 'iron', ext=.1)
    return frames('the armour turns', 2, build)


@heart
def envy_shadow():
    """Its shadow envies its body: the shadow gets up (2 blocks). Frames 0 lying flat behind it, 1 half up, 2 standing."""
    def build(m, f):
        with m.turned(place((0, .5 if f == 0 else 0, 0), x=(88, 46, 0)[f], about=(0, 0, 0))):
            m.panel('s', (0, 16, 0), (0, 1, 0), (0, 0, -1), 18, 33, '@silhouette', '@silhouette')
            for s in (-1, 1):
                m.panel(f'e{s}', (s * 1.7, 29, -.4), (0, 1, 0), (0, 0, -1), 2.6, 1.7, '@eye_envy', '@eye_envy')
        for i in range(8):
            a = TAU * i / 8
            ball(m, f'p{i}', (math.sin(a) * 7, .4, -math.cos(a) * 5), 2.6, 'shadow', 7, 3, .2, i, .25)
    return frames('the shadow wants its place', 3, build)


@heart
def envy_wings():
    """Its arrows envy the birds: a pair of small wings to stick on an arrow in flight (middle at y 0). Frames 0 up, 1 down."""
    def build(m, f):
        for s in (-1, 1):
            a = math.radians((38, -34)[f])
            for i in range(5):
                root = V((s * (.8 + i * .5), 0, -3 + i * 1.5))
                long = 9.5 - i * 1.2
                m.leaf(f'w{s}{i}', root, root + (s * math.cos(a) * long, math.sin(a) * long, i * 1.1), 3.0, (0, 1, 0), '@feather', bend=.8, fold=8, parts=2)
    return frames('wings', 2, build)


@heart
def envy_scales():
    """The small envies the great: a balance that tips the wrong way, over the two. Frames 0 level, 1 tipped."""
    def build(m, f):
        m.limb('post', [(0, 0, 0), (0, 20, 0)], 1.0, .8, 'gold_dark', 8)
        ball(m, 'knob', (0, 21, 0), 1.8, 'gold', 8, 4)
        tilt = (0, 22)[f]
        with m.turned(place((0, 0, 0), z=tilt, about=(0, 19, 0))):
            m.limb('beam', [(-15, 19, 0), (15, 19, 0)], .9, .9, 'gold', 8)
        for s, big in ((-1, 2.0), (1, 5.4)):
            y = 19 + s * 15 * math.sin(math.radians(tilt))
            x = s * 15 * math.cos(math.radians(tilt))
            for k in (-1, 1):
                m.thread(f'c{s}{k}', [(x, y, 0), (x + k * 4.4, y - 9, 0)], .35, 'gold_dark')
            lathe(m, f'pan{s}', [(5.4, y - 9), (3.6, y - 10.6), (.6, y - 11)], 'gold', 10, cx=x)
            ball(m, f'w{s}', (x, y - 9 + big * .7, 0), big * (.75 if f == 0 else 1), 'leaf_green', 9, 5)
    return frames('the balance', 2, build)


@heart
def envy_ground():
    """Stone envies water: the ground turns to eddies, 3 blocks across. Frames 0 1 2 turning."""
    def build(m, f):
        for arm in range(4):
            pts = []
            for i in range(17):
                t = i / 16
                a = t * 4.4 + arm * TAU / 4 + f * TAU / 12
                r = 2 + 21 * t
                pts.append(V((math.sin(a) * r, .6 + math.sin(t * 6 + f * 2) * .5, -math.cos(a) * r)))
            m.tube(f'a{arm}', pts, lambda t: .4 + 2.4 * math.sin(math.pi * min(.95, t + .03)), 'water', 5, up=(0, 1, .01), squash=.35)
        m.ring_of('rim', (0, .5, 0), 23, 1.4, .7, 'ash', 30)
        for i in range(10):
            a = i * 2.4 + f * .5
            r = 5 + (i * 7) % 17
            m.fang(f's{i}', (math.sin(a) * r, 0, -math.cos(a) * r), (math.sin(a) * .4, 1, -math.cos(a) * .4), 2.4 + (i + f) % 3 * 1.4, 3.0, 'ash', thick=.7)
    return frames('stone flows', 3, build)


@heart
def envy_sky():
    """Night envies day: a great disc high up, 4 blocks. Frame 0 the sun at midnight, 1 the moon at noon (never .smooth())."""
    def build(m, f):
        look = ('pollen', 'ash')[f]
        ball(m, 'disc', (0, 30, 0), 21, ('gold_bright', 'night')[f], 16, 9, 0, 0, 1.0)
        for i in range(16):
            a = TAU * i / 16
            d = V((math.cos(a), math.sin(a), 0))
            m.fang(f'r{i}', V((0, 30, 0)) + d * 23, d, (12 if i % 2 else 8), 4.4, ('gold_bright', 'light_soul')[f], thick=.2)
        m.ring_of('halo', (0, 30, 0), 26, .9, .5, ('light', 'light_soul')[f], 40, tilt=(0, 0, 1))
        with m.turned(place((0, 0, 0), z=0)):
            m.panel('eye', (0, 30, -21.6), (0, 1, 0), (0, 0, -1), 20, 14, '@eye_envy')
    return flipped(frames('the wrong one in the sky', 2, build))


@heart
def envy_hourglass():
    """The end envies the beginning: a glass that turns itself over (turn with keys). Frames 0 sand above, 1 sand below."""
    def build(m, f):
        for s in (-1, 1):
            lathe(m, f'glass{s}', [(1.0, 16), (5.0, 16 + s * 4), (6.0, 16 + s * 8), (5.0, 16 + s * 11)][::s], 'light_soul', 10)
            lathe(m, f'cap{s}', [(7.4, 16 + s * 11.4), (7.4, 16 + s * 13)][::s], 'gold', 12)
            lid(m, f'end{s}', (0, 16 + s * 13, 0), 7.4, 'gold', (0, s, 0), 12)
        for k in range(3):
            a = TAU * k / 3 + .5
            m.limb(f'post{k}', [(math.sin(a) * 7, 4, math.cos(a) * 7), (math.sin(a) * 7, 28, math.cos(a) * 7)], .7, .7, 'gold_dark', 6)
        up = f == 0
        ball(m, 'sand', (0, 20 if up else 8.4, 0), 3.8, 'pollen', 10, 4, .08, 1, .7)
        m.thread('fall', [(0, 16.6, 0), (0, 8 if up else 16, 0)], .55, 'pollen')
    return frames('over again', 2, build)


@heart
def swap():
    """What You Have: two hands that change over what each holds, a light and a dark (turn with keys). 2 blocks."""
    m = Thing('what you have')
    for s in (-1, 1):
        pts = []
        for i in range(13):
            a = math.pi * i / 12 + (0 if s > 0 else math.pi)
            pts.append(V((math.cos(a) * 14, 16 + math.sin(a) * 14, 0)))
        m.tube(f'arc{s}', pts, lambda t: .2 + 1.7 * t, 'light_green' if s > 0 else 'shadow', 5)
        end = pts[-1]
        m.fang(f'tip{s}', end, unit(end - pts[-2]), 6, 5.4, 'light_green' if s > 0 else 'shadow', thick=.3)
        hand(m, f'h{s}', (s * 13, 11, 0), (-s, .35, 0), (0, 1, 0), 9, 'face_pale' if s > 0 else 'cloth_black', .25, right=s)
        ball(m, f'o{s}', (s * 6, 15.4, 0), 2.4, 'light' if s > 0 else 'night', 9, 5)
    return m


# ------------------------------------------------------------------ reason

@heart
def heartless():
    """Heartless: iron closes over the chest and is locked. Round a body, feet at y 0. Frames 0 open, 1 shut."""
    def build(m, f):
        k = (1.34, 1.0)[f]
        for i, y in enumerate((14.4, 18.4, 22.4)):
            m.ring_of(f'b{i}', (0, y, 0), 5.6 * k, 1.5, .6, 'iron', 22)
            for j in range(8):
                a = TAU * j / 8 + i * .3
                ball(m, f'riv{i}{j}', (math.sin(a) * 6.0 * k, y, -math.cos(a) * 6.0 * k), .5, 'iron_edge', 5, 2)
        for s in (-1, 1):
            m.slab(f'strap{s}', (s * 3.6 * k, 23.4, -4.6 * k), (s * 3.6 * k, 13.6, -4.6 * k), 1.0, .5, (0, 0, -1), 'iron_edge')
        z = -6.6 * k - (0, 0)[f]
        m.brick('lock', (-2.6, 15.4, z - 1), (2.6, 19.8, z + .6), 'iron_edge')
        m.ring_of('shackle', (0, 20.6 + (1.4, 0)[f], z - .2), 1.9, .7, .7, 'silver', 14, tilt=(0, 0, 1))
        m.brick('hole', (-.4, 16.2, z - 1.25), (.4, 18.2, z - .9), 'night')
    return frames('no more feeling', 2, build)


@heart
def dominate():
    """Dominate: a crown, and under it a great hand that presses down. Over a head (pivot y 0 = its top). Frames 0 high, 1 pressing."""
    def build(m, f):
        y = (14, 5)[f]
        hand(m, 'h', (0, y + 3.4, 11), (0, -.12, -1), (0, -1, .1), 24, 'gold', (.1, .3)[f], spread=1.8)
        m.limb('arm', [(0, y + 20, 30), (0, y + 8, 19), (0, y + 3.4, 11)], 4.6, 3.2, 'gold_dark', 8)
        with m.turned(place((0, y + 16, -2), x=(0, 6)[f], about=(0, 0, 0))):
            m.ring_of('band', (0, 0, 0), 9, 3.0, 1.2, 'gold', 24)
            for i in range(8):
                a = TAU * i / 8
                root = V((math.sin(a) * 9, 1.2, -math.cos(a) * 9))
                m.fang(f'p{i}', root, (math.sin(a) * .25, 1, -math.cos(a) * .25), 8.0 if i % 2 == 0 else 5.0, 3.6, 'gold', thick=.35)
                ball(m, f'g{i}', tuple(root + (math.sin(a) * .8, -.8, -math.cos(a) * .8)), 1.0, 'blossom_deep' if i % 2 else 'leaf_green', 6, 3)
        m.ring_of('press', (0, -8, 0), (15, 10)[f], .9, .5, 'light', 32)
    return frames('kneel', 2, build)


@heart
def kneel_ring():
    """The ground under one who kneels: a ring of gold with points turned in, 3 blocks."""
    m = Thing('a ring to kneel in')
    m.ring_of('a', (0, .4, 0), 22, 1.8, .7, 'gold', 40)
    m.ring_of('b', (0, .4, 0), 17, .8, .5, 'gold_dark', 32)
    for i in range(12):
        a = TAU * i / 12
        d = V((math.sin(a), 0, -math.cos(a)))
        m.fang(f'p{i}', d * 21 + (0, .5, 0), -d, 8.0 if i % 2 == 0 else 5, 3.6, 'gold', thick=.18)
    return m


# ------------------------------------------------------------------ blathering

@heart
def father_sign():
    """Father of All: the sign of the Pathway, large, over the Patriarch. 3 blocks."""
    m = Thing('the sign: two faces in a crown')
    for s in (-1, 1):
        m.limb(f'trunk{s}', [(s * 3.4, 0, 0), (s * .6, 8, s * .8), (s * -1.0, 17, 0), (s * 1.6, 24, 0)], 2.6, 1.6, 'bark', 7, n=7)
        m.limb(f'root{s}', [(s * 2, 4, 0), (s * 9, .6, 1), (s * 14, -.6, 0)], 1.6, .3, 'bark', 6, n=4)
        m.limb(f'bough{s}', [(s * 1, 22, 0), (s * 10, 28, .6), (s * 19, 27, 0)], 1.8, .5, 'bark', 6, n=5)
        m.crown(f'cr{s}', (s * 12, 42, 2), 10, '@leaf_mother', 'leaf_dark', 14, 3 + s, .75)
        m.face(f'face{s}', (s * 8.4, 33.6, -4), 10.4, 13, 'face_wood' if s > 0 else 'face_pale', eyes='closed' if s > 0 else 'open', mouth='rest', deep=3.6, brows='bark_dark' if s > 0 else 'hair_green', lips=None if s > 0 else 'lip_rose', turn_=s * 14)
    m.hang('coin', (17, 27, -1), 8, lambda mm, n, at: coin_shape(mm, n, at, 2.6, .9), 4.0)
    for i, (x, y) in enumerate(((-15, 27), (-8, 25.6), (8, 25.4))):
        m.hang(f'h{i}', (x, y, -1), 5 + i * 1.6, ('@desire_love_4', '@desire_greed_4', '@desire_possession_4')[i], 4.4)
    return m


@heart
def child_mark():
    """Father of All: what has no Pathway is his child: a small sprout with two leaves over its head."""
    m = Thing('a child of the tree')
    m.thread('stem', [(0, 0, 0), (.4, 3, 0), (0, 6, 0)], .8, 'vine')
    for s in (-1, 1):
        m.leaf(f'l{s}', (0, 5.6, 0), (s * 6.4, 9.4, 0), 4.2, (0, 0, -1), '@leaf_mother', bend=.8, parts=2)
    for s in (-1, 1):
        ball(m, f'e{s}', (s * 3.2, 8, -.8), .7, 'light_rose', 6, 3)
    ball(m, 'bud', (0, 7.4, 0), 1.6, 'blossom', 8, 4)
    return m


@heart
def blather_wave():
    """The Blather: a sound that speaks with his voice: rings and two masks that mouth it (face it to the listener). Frames 0 1 2 spread."""
    def build(m, f):
        r = (5, 11, 17)[f]
        for i in range(3):
            m.ring_of(f'r{i}', (0, 14, i * 2.0), max(1.5, r - i * 3.4), (1.1, .8, .4)[f], .4, ('light_rose', 'light_green', 'light')[i], 30, tilt=(0, 0, 1))
        for s in (-1, 1):
            with m.turned(place((s * r * .55, 14 + s * 2.4, -1), z=-s * 12, about=(0, 0, 0))):
                m.face(f'f{s}', (0, 0, 0), 6.4 * (1, 1.12, .7)[f], 8 * (1, 1.12, .7)[f], 'face_wood' if s > 0 else 'face_pale', eyes='closed', mouth=('rest', 'open', 'open')[f], deep=2.2)
    return frames('a murmur in two voices', 3, build)


@heart
def pursuit_halo():
    """Illusory Pursuit: what each wants most, somewhere it is not: a shimmering halo to stand behind a desire picture. Frames 0 1 2."""
    def build(m, f):
        m.ring_of('a', (0, 7, 2), 11, .8, .4, 'light', 30, tilt=(0, 0, 1))
        m.ring_of('b', (0, 7, 2.6), 13 + f, .35, .3, 'light_rose', 34, tilt=(0, 0, 1))
        for i in range(12):
            a = TAU * i / 12 + f * TAU / 36
            d = V((math.cos(a), math.sin(a), 0))
            m.thread(f'r{i}', [V((0, 7, 3)) + d * 12, V((0, 7, 3)) + d * (16 + (i + f) % 3 * 2.4)], .7, 'light')
        for i in range(8):
            a = i * 2.4 + f * .8
            ball(m, f's{i}', (math.cos(a) * (9 + i), 7 + math.sin(a) * (9 + i % 4), 1), .8, 'light_rose', 6, 3)
    return frames('not where it is', 3, build)


@heart
def spread_seed():
    """Let It Spread: a desire that leaps from one to the next, as a winged seed flying to -Z. Frames 0 1 flutter."""
    def build(m, f):
        ball(m, 'seed', (0, 0, 0), 2.2, 'blossom', 9, 5, 0, 0, .9)
        ball(m, 'core', (0, 0, -1.6), 1.2, 'pollen', 7, 4)
        for s in (-1, 1):
            m.leaf(f'w{s}', (s * 1, .4, .6), (s * 9, (3.4, -1.4)[f], 5), 4.4, (0, 1, 0), '@petal', bend=1.0, parts=3)
        for i in range(3):
            x = (i - 1) * 1.4
            m.thread(f't{i}', [(x * .4, 0, 2), (x, math.sin(f * 3 + i) * 1.4, 7), (x * 1.6, -math.sin(f * 3 + i) * 1.6, 12 + i)], .35, 'light_rose')
    return frames('catching', 2, build)


@heart
def rebirth():
    """Another Patriarch: a pool of shadow and roots from which the new one stands up. Frames 0 a pool, 1 roots rising, 2 a figure of roots."""
    def build(m, f):
        r = (13, 14, 11)[f]
        ball(m, 'pool', (0, .2, 0), r, 'shadow', 14, 3, .08, 2, .07)
        for i in range(9):
            a = TAU * i / 9
            top = (1.2, 17, 31)[f] * (.7 + (i % 3) * .15)
            far = (11, 7, 2.6)[f]
            m.limb(f'r{i}', [(math.sin(a) * 12, .3, -math.cos(a) * 12), (math.sin(a + .7) * (far + 3), top * .45 + .3, -math.cos(a + .7) * (far + 3)), (math.sin(a + 1.6) * far, top, -math.cos(a + 1.6) * far)], 1.8, .3, 'bark_dark' if i % 2 else 'bark', 6, n=6)
        y = (-20, -10, 0)[f]
        m.face('face', (0, max(-3, 27 + y), -1.6 if f == 2 else 0), 7.4, 9, 'face_wood', eyes='closed', mouth='rest', deep=2.8)
        for i in range(8):
            a = i * 2.4
            ball(m, f'm{i}', (math.sin(a) * (8 + i % 3), 2 + (i % 4) * (1, 4, 8)[f], -math.cos(a) * (8 + i % 3)), .8, 'light_rose', 6, 3)
    return frames('born again', 3, build)
