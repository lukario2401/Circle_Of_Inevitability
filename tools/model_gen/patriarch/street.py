"""Shelf 'street': what stands over a head (desires and authorities), and what keys 1, 2 and 4 put into the world: coins, crusts, scents,
hearts that beat in a pulse, laurels, clapping hands. Where the Pathway begins: shop windows, coins, perfume, flowers.
"""
import math

import numpy as np

import pictures
import textures  # noqa: F401
from kit import TAU, V, Thing, add, ball, ease, facing, frames, lathe, lerp, lid, place, puff, shelf, through, unit

street = shelf('street')


# ------------------------------------------------------------------ the desires, over a head

def _desire(name):
    def build():
        def one(m, level):
            m.badge('p', f'@desire_{name}_{level}', (0, 7, 0), 14, 2.0)
        made = frames(f'the desire of {name}, filling from below', pictures.LEVELS, one)
        made[0].flip = True                                             # each level is its own picture
        return made
    return build


for _name in pictures.DESIRES:
    add(street, f'desire_{_name}', _desire(_name))


def _badge(name):
    def build():
        m = Thing(f'what one can fall in love with: {name}')
        m.badge('p', f'@match_{name}', (0, 7, 0), 14, 2.0)
        return m
    return build


for _name in pictures.MATCHES:
    add(street, f'match_{_name}', _badge(_name))


# ------------------------------------------------------------------ key 1: coins and scraps

def tree_sign(m, name, c, k, look, z=-1.0):
    """The sign of the Pathway in relief: a tree with two faces in its crown and something small hanging from a branch."""
    c = V(c, float)

    def p(x, y):
        return c + V((-x * k, y * k, z))
    m.thread(name + 'trunk', [p(0, -4), p(0, -.5)], 1.1 * k, look)
    m.thread(name + 'root', [p(-2, -4.3), p(0, -3.6), p(2, -4.3)], .6 * k, look)
    for s in (-1, 1):
        m.thread(f'{name}b{s}', [p(0, -1), p(s * 2, .4), p(s * 3.6, .6)], .7 * k, look)
        m.ring_of(f'{name}f{s}', p(s * 1.8, 2.6), 1.5 * k, .6 * k, .6 * k, look, 10, (0, 0, 1))
        for i, e in enumerate((-1, 1)):
            m.slab(f'{name}e{s}{i}', p(s * 1.8 + e * .55, 3.0), p(s * 1.8 + e * .15, 3.0), .35 * k, .35 * k, (0, 0, -1), look)
    m.thread(name + 's', [p(3.6, .6), p(3.6, -1.4)], .25 * k, look)
    m.slab(name + 'd', p(3.6, -1.2), p(3.6, -2.4), 1.0 * k, .5 * k, (0, 0, -1), look)


def coin_shape(m, name, c, r, thick=1.6, look='gold'):
    """A coin standing up, its faces to the front and back."""
    c = V(c, float)
    with m.turned(place(tuple(c))):
        rows = 12
        for i in range(rows):                                          # the body: strips that make a disc
            y0, y1 = -r + 2 * r * i / rows, -r + 2 * r * (i + 1) / rows
            half = math.sqrt(max(0, r * r - ((y0 + y1) / 2) ** 2))
            m.brick(f'{name}_{i}', (-half, y0, -thick / 2), (half, y1, thick / 2), look)
        for s in (-1, 1):
            m.ring_of(f'{name}rim{s}', (0, 0, s * thick * .55), r * .93, r * .14, thick * .35, 'gold_dark' if look == 'gold' else look, 20, (0, 0, 1))


@street
def coin():
    """A coin of one block's third, thrown: spin it with keys."""
    m = Thing('a gold coin with the sign on it')
    coin_shape(m, 'coin', (0, 6, 0), 6.0, 1.6)
    tree_sign(m, 'sign', (0, 6.3, 0), .92, 'gold_bright', -1.15)
    with m.turned(place((0, 0, 0), y=180)):
        tree_sign(m, 'back', (0, 6.3, 0), .92, 'gold_bright', -1.15)
    return m


@street
def coin_flat():
    """The same coin lying on the ground, waiting for somebody to bend down."""
    m = Thing('a coin on the ground')
    with m.turned(place((0, .9, -5), x=90, about=(0, 0, 0))):
        coin_shape(m, 'coin', (0, 5, 0), 5.0, 1.4)
        tree_sign(m, 'sign', (0, 5.2, 0), .75, 'gold_bright', -1.0)
    return m


@street
def glint():
    """That Is Mine: the four-pointed light on what was once yours. Frames 0 small 1 wide."""
    def build(m, f):
        k = (1.0, 1.7)[f]
        for i, (w, long) in enumerate(((1.4, 7), (.9, 3.6))):
            for q in range(4):
                a = TAU * q / 4 + i * TAU / 8
                d = V((math.sin(a), math.cos(a), 0))
                m.fang(f'r{i}{q}', V((0, 8, 0)) + d * .6, d, long * k, w * k, 'light', parts=2, thick=.5)
        ball(m, 'c', (0, 8, 0), 1.2 * k, 'light', 8, 4)
        m.ring_of('o', (0, 8, 0), 4.5 * k, .35, .35, 'gold_bright', 16, (0, 0, 1))
    return frames('something that is mine', 2, build)


@street
def crust():
    """An old crust, thrown when the other hand is empty."""
    m = Thing('an old crust of bread')
    line = [(-5.5, 3.2, 0), (-2.5, 4.6, .4), (1.5, 4.8, -.3), (5.2, 3.4, 0)]
    m.limb('crust', line, 2.2, 1.8, 'crust', 8, n=6, squash=.75)
    m.limb('crumb', [(x, y - 1.3, z) for x, y, z in line], 1.7, 1.4, 'crumb', 7, n=6, squash=.7)
    for i, (x, y) in enumerate(((-3, 5.9), (.2, 6.3), (3.2, 5.7))):
        m.slab(f'cut{i}', (x + .9, y + .2, -1.6), (x - .9, y - .1, 1.6), .7, .5, (0, 1, 0), 'crumb')
    return m


@street
def purse():
    """Pay Up: a purse that bursts and gives. Frames 0 tied shut, 1 burst open with coins flying."""
    def build(m, f):
        belly = [(1.6, 8.6), (3.4, 6.8), (4.8, 4), (4.4, 1.4), (2.8, .2)]
        if f:
            belly = [(5.6, 6.4), (5.8, 5.2), (5.6, 3.4), (4.6, 1.2), (2.8, .2)]
        lathe(m, 'bag', belly, 'leather', 9)
        lathe(m, 'neck', [(3.2, 11.0), (1.7, 8.6)] if not f else [(7.4, 8.4), (5.6, 6.4)], 'leather_dark', 9)
        lid(m, 'under', (0, .2, 0), 2.9, 'leather_dark', (0, -1, 0), 9)
        m.ring_of('tie', (0, 8.7 if not f else 6.4, 0), 2.0 if not f else 5.8, .7, .7, 'string', 14)
        for i in range(9):
            a = i * 2.4
            if f:
                at = V((math.sin(a) * (5 + i % 3 * 2.4), 9 + (i * 5) % 8, math.cos(a) * (5 + i % 3 * 2.4)))
            else:
                at = V((math.sin(a) * .8, 3 + (i % 3) * .6, math.cos(a) * .8))
            with m.turned(place(tuple(at), x=i * 37 % 90 - 45, y=i * 71 % 180, about=(0, 0, 0))):
                coin_shape(m, f'c{i}', (0, 0, 0), 1.7 if f else .8, .6)
    return frames('a purse', 2, build)


@street
def tight_fist():
    """Tight Fist: a band of coins chained round a body (make it turn with keys). 1 block wide, round the middle of a player."""
    m = Thing('a chain of coins that lets nothing go')
    for i in range(10):
        a = TAU * i / 10
        with m.turned(place((math.sin(a) * 11, 0, -math.cos(a) * 11), y=-math.degrees(a))):
            coin_shape(m, f'c{i}', (0, 14, 0), 2.8, .9)
            tree_sign(m, f's{i}', (0, 14.1, 0), .42, 'gold_bright', -.65)
        for k in range(2):
            b, c = a + TAU / 10 * (.28 + k * .22), a + TAU / 10 * (.28 + (k + 1) * .22)
            m.ring_of(f'l{i}{k}', (math.sin((b + c) / 2) * 11, 14, -math.cos((b + c) / 2) * 11), 1.15, .42, .42, 'gold_dark', 8, (0, 1, 0) if k else (math.sin(b), 0, -math.cos(b)))
    return m


# ------------------------------------------------------------------ key 2: looks, words, scents

def bloom(m, name, c, normal, r, look='blossom', heart='pollen', n=5, open_=.9, leaves=True, seed=0, parts=2):
    """A flower a little too large: two rings of petals round a golden heart."""
    c, nn = V(c, float), unit(normal)
    m.petals(name + 'a', c, nn, r, n, '@petal', open_, w=r * 1.1, cup=.35, seed=seed, parts=parts)
    m.petals(name + 'b', c + nn * r * .12, nn, r * .66, n, '@petal', open_ * .62, w=r * .76, cup=.45, seed=seed + 1, spin=TAU / n / 2, parts=parts)
    ball(m, name + 'h', tuple(c + nn * r * .14), r * .2, heart, 6 if parts > 1 else 4, 3 if parts > 1 else 2, .2, seed, .8)
    if leaves:
        m.petals(name + 'l', c - nn * r * .08, nn, r * 1.05, 3, '@leaf_cherry' if look == 'blossom' else '@leaf_oak', 1.05, w=r * .8, cup=.1, seed=seed + 2, parts=1)


@street
def gaze():
    """Captivating Look: a blossom that opens between two pairs of eyes. Frames 0 bud, 1 half, 2 open."""
    def build(m, f):
        bloom(m, 'b', (0, 8, 0), (0, 0, -1), 6.5, open_=(.2, .6, 1.0)[f])
        m.ring_of('o', (0, 8, .8), (3.0, 5.6, 8.4)[f], .4, .4, 'light_rose', 20, (0, 0, 1))
    return frames('a look that opens like a flower', 3, build)


@street
def ribbon_thread():
    """A ribbon one block long, standing: stretch it between two, or wind it round somebody."""
    m = Thing('a rose ribbon')
    pts = [V((math.sin(i / 16 * TAU * 2) * 1.3, i, math.cos(i / 16 * TAU * 2) * 1.3)) for i in range(17)]
    for i in range(16):
        a, b = pts[i], pts[i + 1]
        mid = (a + b) / 2
        m.panel(f'r{i}', mid, b - a, V((mid[0], 0, mid[2])), 1.7, float(np.linalg.norm(b - a)) * 1.08, 'ribbon', 'ribbon')
    return m


@street
def sweet_talk():
    """Kind words: rose petals and little notes of light, drifting forward in a fan. Frames 0 near, 1 far."""
    def build(m, f):
        for i in range(14):
            a = (i / 13 - .5) * 1.9
            far = 7 + (i * 7) % 9 + f * (9 + i % 4 * 2)
            at = V((math.sin(a) * far, 9 + math.sin(i * 2.2 + f * 2) * 4, -math.cos(a) * far))
            if i % 3:
                with m.turned(place(tuple(at), x=i * 53 % 80 - 40, y=i * 97 % 360, z=i * 31 % 80 - 40 + f * 60)):
                    m.panel(f'p{i}', (0, 0, 0), (0, 1, 0), (0, 0, -1), 3.0, 4.2, '@petal', '@petal')
            else:
                ball(m, f'n{i}', tuple(at), 1.0, 'light_rose', 6, 3)
                m.thread(f's{i}', [at + (.8, 0, 0), at + (.9, 3.2, 0), at + (2.3, 2.3, 0)], .42, 'light_rose')
    return frames('kind words', 2, build)


@street
def smitten():
    """Head Over Heels: blossoms and ribbons going round a head (turn it with keys). Frames 0 and 1 bob."""
    def build(m, f):
        for i in range(5):
            a = TAU * i / 5
            at = V((math.sin(a) * 9, 4 + math.sin(a * 2 + f * math.pi) * 1.6, -math.cos(a) * 9))
            bloom(m, f'b{i}', at, (math.sin(a) * .6, .5, -math.cos(a) * .6), 2.6 if i % 2 else 3.2, leaves=False, seed=i)
        for i in range(30):
            a, b = TAU * i / 30, TAU * (i + 1) / 30
            y = lambda q: 3.2 + math.sin(q * 3 + f * math.pi) * 1.4
            m.slab(f'r{i}', (math.sin(a) * 8.6, y(a), -math.cos(a) * 8.6), (math.sin(b) * 8.6, y(b), -math.cos(b) * 8.6), .7, .25, (math.sin(a), 0, -math.cos(a)), 'ribbon', ext=.1)
    return frames('smitten', 2, build)


SCENTS = {  # name: (mist, flower petals, flower heart, petals, how open)
    'sleeping_gas': ('mist_sleep', 'petal_blue', 'pollen', 7, .95),        # azure bluet
    'smelling_salts': ('mist_salts', 'petal_violet', 'blossom_deep', 12, 1.2),   # allium
    'truth_serum': ('mist_truth', 'petal_white', 'pollen', 5, .5),         # lily of the valley
    'perfume': ('mist_perfume', 'blossom', 'pollen', 9, .8),               # peony
    'nectar': ('mist_nectar', 'petal_sun', 'bark', 13, 1.05),              # sunflower
}


def _simple_flower(m, name, c, normal, r, petals, heart, n, open_, seed=0):
    c, nn = V(c, float), unit(normal)
    x = unit(np.cross(nn, (.12, .1, 1) if abs(nn[2]) < .9 else (0, 1, 0)))
    z = np.cross(x, nn)
    for i in range(n):
        a = TAU * i / n + seed
        out = x * math.cos(a) + z * math.sin(a)
        q = math.radians(90 * open_)
        way = nn * math.cos(q) + out * math.sin(q)
        m.leaf(f'{name}{i}', c + out * r * .15, c + out * r * .15 + way * r, r * min(.8, 3.2 / n + .2), nn * 1.0 - out * .5, petals, bend=r * .18, fold=20)
    ball(m, name + 'h', tuple(c + nn * r * .15), r * .3, heart, 6, 3, .25, int(seed * 10), .75)


def _scent(name, mist, petals, heart, n, open_):
    def build():
        def one(m, f):
            rnd = np.random.RandomState(len(name))
            for i in range(9):                                         # a cloud 4 blocks wide: scale 1
                a = i * 2.39996
                far = 8 + 18 * ((i + .5) / 9) ** .5
                at = (math.sin(a + f * .22) * far, 8 + rnd.rand() * 12 + math.sin(i + f * 2.0) * 2, -math.cos(a + f * .22) * far)
                ball(m, f'c{i}', at, 8 + rnd.rand() * 4 + (f * 1.4 if i % 2 else -f * 1.4), mist, 8, 4, .2, i, .7)
            ball(m, 'mid', (0, 11, 0), 13 + f, mist, 9, 4, .22, 40, .62)
            for i in range(7):
                a = i * 2.39996 + 1.1
                far = 6 + 20 * ((i + .5) / 7) ** .5
                at = V((math.sin(a + f * .4) * far, 7 + (i * 5) % 14 + f * 2.5, -math.cos(a + f * .4) * far))
                _simple_flower(m, f'f{i}', at, (math.sin(a) * .5, 1, math.cos(a) * .5), 3.4, petals, heart, n, open_, i + f * .3)
        return frames(f'the scent: {name}', 2, one)
    return build


for _name, _of in SCENTS.items():
    add(street, f'scent_{_name}', _scent(_name, *_of))


@street
def asleep():
    """Over one who sleeps: three drifting petals of light that rise. Frames 0 1."""
    def build(m, f):
        for i in range(3):
            x, y, s = -4 + i * 4 + f * 1.5, 2 + i * 5 + f * 3, 1.6 + i * .7
            m.thread(f'z{i}', [(x + s, y + s, 0), (x - s, y + s, 0), (x + s, y - s, 0), (x - s, y - s, 0)], .5 + i * .2, 'light')
    return frames('asleep', 2, build)


@street
def pulse():
    """Read the Pulse: a line of light that beats, 2 blocks wide. Frames 0 flat, 1 the beat."""
    def build(m, f):
        k = (.12, 1.0)[f]
        pts = [(16, 0), (10, 0), (7.6, 2.2), (5.6, 0), (2.6, 0), (1, -4), (-1.4, 11), (-4, -6), (-5.4, 0), (-8, 0), (-10.4, 3.4), (-13, 0), (-16, 0)]
        line = [(x, 8 + y * k, 0) for x, y in pts]
        m.thread('l', line, .8, 'light_rose')
        ball(m, 'e', line[0], .9, 'light', 6, 3)
        bloom(m, 'b', (-16, 8, 0), (0, 0, -1), 2.4 + f * 1.2, leaves=False)
    return frames('a pulse', 2, build)


@street
def let_down():
    """Let Down: what was held out breaks like glass. Frames 0 whole, 1 cracked apart, 2 far flung."""
    def build(m, f):
        rnd = np.random.RandomState(5)
        for i in range(22):
            a, r = i * 2.39996, 7 * math.sqrt((i + .5) / 22)
            home = V((math.cos(a) * r, 8 + math.sin(a) * r, 0))
            out = unit(home - (0, 8, 0) + (rnd.rand(3) - .5) * 4)
            at = home + out * (0, 3.5, 12)[f] + (0, -(0, .5, 6)[f] * rnd.rand(), 0)
            spin = (rnd.rand(3) - .5) * (0, 50, 200)[f]
            with m.turned(place(tuple(at), x=spin[0], y=spin[1], z=spin[2] + i * 47)):
                m.fang(f's{i}', (0, -2.0, 0), (.25, 1, 0), 4.6, 3.6, 'rose_glass', parts=1, thick=.14)
        for i in range(8):
            a = TAU * i / 8 + .2
            d = V((math.cos(a), math.sin(a), 0))
            m.thread(f'k{i}', [V((0, 8, -1)) + d * (0, 1.2, 9)[f], V((0, 8, -1)) + d * (.3, 5, 13)[f] + (0, 0, 0), V((0, 8, -1)) + d * (.6, 8, 15)[f]], (.05, .4, .12)[f], 'light')
    return frames('it was never there', 3, build)


# ------------------------------------------------------------------ key 4: the Recipient

@street
def rush():
    """Adrenaline Rush: rose fire running up a body (2 blocks high, worn). Frames 0 1 2 flicker."""
    def build(m, f):
        for i in range(12):
            a = i * 2.39996
            t = ((i * 5 + f * 4) % 12) / 12
            r, y = 8.5 - 2.5 * t, 2 + t * 24
            at = V((math.sin(a) * r, y, -math.cos(a) * r))
            size = 4 + 5 * math.sin(math.pi * min(1, t * .9 + .08))
            for n in ((math.sin(a), 0, -math.cos(a)), (math.cos(a), 0, math.sin(a))):
                m.panel(f'f{i}{int(n[0] * 9)}{int(n[2] * 9)}', at, (math.sin(a + f) * .18, 1, 0), n, size * .62, size * 1.3, '@flame_rose', '@flame_rose')
        for i in range(2):
            m.ring_of(f'r{i}', (0, 4 + ((f * 5 + i * 14) % 26), 0), 10.5, .45, .45, 'light_rose', 20)
    return frames('the rush', 3, build)


def laurel_ring(m, name, c, r, look='@leaf_oak', gold=True, open_at=.08):
    """A wreath lying level, open at the front."""
    c = V(c, float)
    for side in (-1, 1):
        for i in range(10):
            t = (i + .5) / 10
            a = side * (open_at + (.5 - open_at) * t) * TAU
            at = c + V((math.sin(a) * r, math.sin(t * math.pi) * .6, -math.cos(a) * r))
            way = V((math.cos(a) * side, .35, math.sin(a) * side))
            for e in (-1, 1):
                out = V((math.sin(a), 0, -math.cos(a))) * e
                m.leaf(f'{name}{side}{i}{e}', at, at + unit(way + out * .7 + (0, .25 * e, 0)) * r * .46, r * .24, (0, 1, 0), 'gold' if gold else 'leaf_green', bend=.3, parts=1)
    m.ring_of(name + 'stem', c, r, r * .07, r * .07, 'gold_dark' if gold else 'vine', 24, a0=open_at, a1=1 - open_at) if False else None
    for i in range(22):
        a, b = (open_at + (1 - 2 * open_at) * i / 22) * TAU, (open_at + (1 - 2 * open_at) * (i + 1) / 22) * TAU
        m.slab(f'{name}s{i}', c + V((math.sin(a) * r, 0, -math.cos(a) * r)), c + V((math.sin(b) * r, 0, -math.cos(b) * r)), r * .08, r * .08, (0, 1, 0), 'gold_dark' if gold else 'vine', ext=.1)


@street
def laurel():
    """Well Done: a golden wreath that comes down on a friend's head (about 1 block wide)."""
    m = Thing('a wreath of gold leaves')
    laurel_ring(m, 'l', (0, 3, 0), 8)
    bloom(m, 'b', (0, 3.4, 8), (0, .5, 1), 2.6, leaves=False)
    return m


@street
def confetti():
    """Petals and gold paper thrown up. Frames 0 bunched, 1 in the air, 2 falling."""
    def build(m, f):
        rnd = np.random.RandomState(11)
        for i in range(46):
            d = unit(rnd.rand(3) * 2 - 1 + (0, .5, 0))
            far, drop = (2, 13, 17)[f], (0, 1, 9)[f]
            at = V((0, 8, 0)) + d * far * (.45 + .55 * rnd.rand()) - (0, drop * rnd.rand(), 0)
            a = rnd.rand(3) * 360 + f * 70
            look = ('gold', 'blossom', 'gold_bright', 'ribbon', 'leaf_green')[i % 5]
            with m.turned(place(tuple(at), x=a[0], y=a[1], z=a[2])):
                m.panel(f'c{i}', (0, 0, 0), (0, 1, 0), (0, 0, -1), .9 + rnd.rand() * .6, 1.8, look, look)
    return frames('a cheer', 3, build)


def hand(m, name, wrist, way, palm, size, look='face_wood', curl=0.0, spread=1.0, right=1):
    """A hand of five fingers: from the wrist toward 'way', the palm looking along 'palm'. curl 0 open .. 1 a fist."""
    wrist, way, palm = V(wrist, float), unit(way), unit(palm)
    palm = unit(palm - way * (way @ palm))
    side = np.cross(way, palm) * right
    top = wrist + way * size * .48
    m.slab(name + 'palm', top, wrist, size * .52, size * .18, palm, look)
    for i in range(4):
        at = top + side * size * (-.195 + .13 * i)
        d = unit(way + side * (i - 1.5) * .09 * spread)
        long = size * (.42, .5, .52, .44)[i]
        mid = at + unit(d + palm * curl * 1.4) * long * .55
        end = mid + unit(d * (1 - curl * 1.7) + palm * curl * 1.2) * long * .5
        m.thread(f'{name}f{i}', [at, mid, end], size * .115, look)
    at = wrist + way * size * .12 + side * size * .24
    mid = at + unit(way * .5 + side * (.8 - curl) + palm * curl) * size * .24
    end = mid + unit(way * .8 + side * (.2 - curl * .9) + palm * curl) * size * .2
    m.thread(name + 't', [at, mid, end], size * .13, look)


@street
def clapping_hands():
    """Acclaim: eight pairs of hands clapping round somebody, out of rose light (turn them with keys). Frames 0 apart, 1 together."""
    def build(m, f):
        for i in range(8):
            a = TAU * i / 8
            y = 16 + 5 * (i % 2)
            with m.turned(place((math.sin(a) * 22, y, -math.cos(a) * 22), y=-math.degrees(a))):
                for s in (-1, 1):
                    gap = (3.4, .7)[f]
                    hand(m, f'h{i}{s}', (s * (gap + .6), -3.5, 0), (-s * (.1 + .25 * f), 1, 0), (-s, 0, 0), 7.5, 'light_rose', .06, right=s)
                if f:
                    for k in range(5):
                        d = V((math.sin(k * 1.4 - 2.8), math.cos(k * 1.4 - 2.8), 0))
                        m.thread(f'k{i}{k}', [(d[0] * 3, 2 + d[1] * 3, 0), (d[0] * 5, 2 + d[1] * 5, 0)], .5, 'gold_bright')
                else:
                    for k in range(5):
                        m.thread(f'k{i}{k}', [(0, 2, 0), (0, 2.02, 0)], .02, 'gold_bright')
    return frames('they all clap', 2, build)


@street
def open_hands():
    """Receive: two open hands held out in front of a chest, a light lying in them."""
    m = Thing('open hands')
    for s in (-1, 1):
        hand(m, f'h{s}', (s * 6, 10, 2), (-s * .25, .1, -1), (0, 1, .1), 11, 'face_wood', .2, right=s)
        m.limb(f'a{s}', [(s * 9, 8.4, 9), (s * 6, 10, 2)], 2.0, 1.5, 'cloth_rose')
    ball(m, 'l', (0, 13, -3.5), 2.2, 'light', 8, 4)
    m.ring_of('o', (0, 13, -3.5), 3.6, .3, .3, 'light_rose', 18)
    return m


@street
def never_enough():
    """Never Enough: a golden cup over the head, cracked through, that pours out as fast as it fills. Frames 0 1."""
    def build(m, f):
        lathe(m, 'cup', [(6.4, 15), (5.6, 11.6), (3.2, 9.4), (1.0, 8.4)], 'gold', 10)
        lathe(m, 'in', [(2.4, 9.6), (5.4, 14.9)], 'gold_dark', 10, lap=1.05)
        lathe(m, 'stem', [(.9, 8.4), (.8, 5.6), (3.8, 4.2), (4.0, 3.6)], 'gold', 10)
        m.ring_of('lip', (0, 15, 0), 6.4, .8, .8, 'gold_bright', 20)
        m.thread('crack', [(1.2, 15, -6.5), (-.6, 12.6, -5.8), (.8, 11.4, -4.9), (-.2, 9.6, -3.6)], .45, 'night')
        for i in range(6):                                             # what runs out of it
            t = ((i + f * .5) % 6) / 6
            ball(m, f'd{i}', (-.2 - math.sin(i) * t * 2, 9.4 - t * 12, -3.8 - t * 3), .95 - t * .5, 'light_rose', 6, 3, 0, i, 1.5)
        ball(m, 'w', (0, 13.6 + f * .5, 0), 4.6, 'light_rose', 10, 3, .08, 2, .2)
    return frames('never enough', 2, build)
