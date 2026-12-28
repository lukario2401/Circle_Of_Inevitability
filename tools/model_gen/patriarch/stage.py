"""Shelf 'stage': key 3, the Actor. ROLES: what each role wears. A role has a piece for the head (role_NAME_head: round the top of the head,
worn with ParticleShapes.modelOnHead at 0) and, if it has one, a piece for the body (role_NAME_body: feet at y 0, worn with modelOnTurning).
A new role is one function or two under @role. The acts of the roles and the other entries of the wheel follow.
"""
import math

import numpy as np

import textures  # noqa: F401
from kit import TAU, V, Thing, add, ball, facing, frames, lathe, lerp, lid, oval, place, shelf, through, unit
from street import bloom, coin_shape, laurel_ring

stage = shelf('stage')
# Coordinates of a head piece: y 0 is the top of the head, the head is x, z -4..4 and y -8..0, the face looks to -Z.
# Of a body piece: y 0 the feet, the body x -4..4, y 12..24, z -2..2, the arms to x -8 and 8, the head y 24..32.


def role(name, part, says):
    def made(build):
        def model():
            m = Thing(says)
            build(m)
            return m
        add(stage, f'role_{name}_{part}', model)
        return build
    return made


def shell(m, name, look, y0=-4.0, y1=.6, r=4.7, front=True, segs=10, dome=1.6):
    """A cap over the head: a low dome. front False: open over the face."""
    rows = [(r * .34, y1 + dome), (r * .82, y1 + dome * .7), (r * 1.12, y1 - .5), (r * 1.14, y0)]
    grid = []
    for rad, y in rows:
        grid.append([V((-rad * math.sin(TAU * s / segs), y, -rad * math.cos(TAU * s / segs))) for s in range(segs)])
    skip = [] if front else [(2, s) for s in (0, segs - 1)]
    m.skin(name, grid, look, lap=1.08, skip=skip)
    lid(m, name + '_t', (0, y1 + dome, 0), r * .36, look, segs=8)


def eyes(m, name, c, apart, size, look='@eye_bright', tilt=0.0):
    for s in (-1, 1):
        m.panel(f'{name}{s}', V(c, float) + (s * apart, 0, 0), (s * tilt, 1, 0), (s * .25, 0, -1), size, size * .7, look)


# ------------------------------------------------------------------ serpent

@role('serpent', 'head', 'a scaled hood')
def _(m):
    shell(m, 'cap', 'snake', y0=-2.4, front=False)
    for s in (-1, 1):                                                  # the hood flares behind
        grid = [[V((s * 2.5, 2.2, 2.5)), V((s * 7.6, -.6, 2.8))], [V((s * 3.6, -3, 4.9)), V((s * 10.4, -5.4, 3.4))], [V((s * 3.0, -8, 5.0)), V((s * 8.0, -10, 4.0))], [V((s * 1.0, -12, 4.6)), V((s * 3.4, -13, 4.2))]]
        m.skin(f'hood{s}', [r if s > 0 else r[::-1] for r in grid], 'snake', closed=False, back='belly', lap=1.22, lap_h=1.12, fit=.6)
    eyes(m, 'e', (0, 1.0, -4.9), 2.0, 2.4, '@eye_envy')
    for s in (-1, 1):
        m.fang(f'tooth{s}', (s * 2.4, -.8, -5.0), (0, -1, -.2), 2.4, 1.0, 'face_pale', parts=2)
    m.thread('tongue', [(0, -.6, -5.0), (0, -1.0, -7.6)], .7, 'ribbon')
    for s in (-1, 1):
        m.thread(f'fork{s}', [(0, -1.0, -7.6), (s * 1.2, -.7, -9.4)], .45, 'ribbon')


@role('serpent', 'body', 'a serpent wound round the body')
def _(m):
    pts = []
    for i in range(41):
        t = i / 40
        a = t * TAU * 2.6 + 1.2
        r = 5.0 + .8 * math.sin(t * 7)
        pts.append(V((math.sin(a) * r * 1.15, 3 + 21 * t, -math.cos(a) * r * .8)))
    pts += [V((-6.4, 25.4, -1.6)), V((-7.6, 27.6, -3.4)), V((-7.0, 28.2, -5.8))]
    m.tube('s', pts, lambda t: .35 + 1.25 * min(1, t * 2.4), 'snake', 6, up=(.2, 1, .1))
    ball(m, 'head', (-6.8, 28.2, -6.8), 1.7, 'snake', 8, 4, 0, 0, .8)
    eyes(m, 'e', (-6.8, 28.6, -8.6), .8, .9, '@eye_envy')
    m.thread('tongue', [(-6.8, 27.6, -8.4), (-6.8, 27.2, -10.6)], .35, 'ribbon')


# ------------------------------------------------------------------ wolf

@role('wolf', 'head', 'a wolf over the brow')
def _(m):
    shell(m, 'cap', 'fur_grey', y0=-2.6, front=False, r=4.8)
    ball(m, 'brow', (0, .2, -3.6), 3.2, 'fur_grey', 8, 4, .06, 1, .7)
    m.limb('muzzle', [(0, .2, -5.2), (0, -.5, -7.4), (0, -.9, -9.4)], 2.1, 1.1, 'fur_grey', 7)
    m.limb('under', [(0, -1.1, -5.0), (0, -1.6, -8.6)], 1.3, .6, 'fur_cream', 6)
    ball(m, 'nose', (0, -.7, -9.8), 1.0, 'night', 6, 3)
    eyes(m, 'e', (0, 1.3, -6.3), 1.8, 1.9, '@hollow', -.35)
    for s in (-1, 1):
        m.fang(f'ear{s}', (s * 2.8, 1.6, -1.0), (s * .35, 1, .05), 5.4, 3.6, 'fur_grey', thick=.45)
        m.fang(f'earin{s}', (s * 2.85, 2.2, -1.7), (s * .35, 1, -.05), 3.6, 2.0, 'face_shade', thick=.2)
        m.fang(f'tooth{s}', (s * 1.0, -1.4, -8.6), (0, -1, 0), 1.6, .8, 'face_pale')
        for i in range(5):                                             # a ruff down the cheeks
            m.fang(f'ruff{s}{i}', (s * 4.6, -.6 - i * 1.5, -1.6 + i * .5), (s * .5, -.8, .1 * i), 3.4, 2.0, 'fur_grey', (0, -.6, 0), thick=.4)


@role('wolf', 'body', 'a wolf tail and shoulders')
def _(m):
    m.limb('tail', [(0, 13, 2.6), (0, 12, 6), (0, 9.4, 9), (.6, 6.4, 11.4)], 1.2, 2.4, 'fur_grey', 8, n=5, ends=False)
    m.limb('tip', [(.6, 6.4, 11.4), (1.2, 4, 12.6), (1.8, 2.4, 13)], 2.4, .25, 'fur_cream', 8, n=3)
    for i in range(14):
        a = (i / 13 - .5) * 3.8
        at = V((math.sin(a) * 6.6, 23.6 - abs(math.sin(a)) * .6, math.cos(a) * 3.2 - .2))
        m.fang(f'f{i}', at, (math.sin(a) * .4, -1, math.cos(a) * .5), 4.2 + (i % 3), 2.8, 'fur_grey', thick=.35)


# ------------------------------------------------------------------ cat

@role('cat', 'head', 'cat ears and whiskers')
def _(m):
    for s in (-1, 1):
        m.fang(f'ear{s}', (s * 2.9, .1, -1.4), (s * .3, 1, -.02), 4.8, 4.0, 'fur_black', thick=.35)
        m.fang(f'in{s}', (s * 2.95, .6, -2.1), (s * .3, 1, -.02), 3.1, 2.2, 'blossom', thick=.15)
        for i in range(3):
            m.thread(f'w{s}{i}', [(s * 1.2, -5.6 - i * .5, -4.3), (s * 4.4, -5.2 - i * .9, -5.0), (s * 7.2, -5.6 - i * 1.4, -4.4)], .22, 'face_pale')
    m.ring_of('band', (0, -.9, 0), 4.5, .8, .5, 'fur_black', 16, a0=0, a1=1)
    m.fang('nose', (0, -4.6, -4.2), (0, -.6, -.4), 1.0, 1.4, 'blossom', thick=.5)


@role('cat', 'body', 'a long black tail')
def _(m):
    m.limb('tail', [(0, 12.6, 2.4), (1.4, 10, 6.4), (2.4, 11, 10), (1.6, 16, 11.4), (-.6, 19, 9.6), (-1.6, 17.6, 8)], 1.3, .7, 'fur_black', 8, n=14)
    m.ring_of('collar', (0, 24.2, 0), 3.4, .9, .7, 'ribbon', 16)
    ball(m, 'bell', (0, 23.2, -3.6), 1.2, 'gold', 8, 4)


# ------------------------------------------------------------------ goat

@role('goat', 'head', 'curled horns and a beard')
def _(m):
    for s in (-1, 1):
        pts = [V((s * 2.2, .2, -1.6))]
        for i in range(1, 13):
            t = i / 12
            a = t * 4.6
            r = 4.6 * (1 - t * .55)
            pts.append(V((s * (2.6 + 3.4 * t + 1.2 * math.sin(a * .5)), .4 + math.sin(a) * r, -1.6 + (1 - math.cos(a)) * r * .9)))
        m.tube(f'horn{s}', pts, lambda t: 1.7 * (1 - t) + .25, 'horn', 7)
    for i in range(5):
        x = (i - 2) * .8
        m.fang(f'beard{i}', (x, -7.6, -4.0), (x * .08, -1, -.12), 4.4 - abs(i - 2), 1.3, 'fur_cream', (0, 0, -.6), 3, thick=.6)


# ------------------------------------------------------------------ spider

@role('spider', 'head', 'eight eyes on a dark band')
def _(m):
    shell(m, 'cap', 'fur_black', y0=-1.8, front=True, r=4.5, dome=1.2)
    for i, (x, y, k) in enumerate(((1.0, -.4, 1.5), (2.9, -.2, 1.1), (.7, 1.0, 1.0), (2.3, 1.2, .75))):
        for s in (-1, 1):
            ball(m, f'e{i}{s}', (s * x, y, -5.0 + x * .28), k * .62, 'blossom_deep', 6, 3)
            ball(m, f'g{i}{s}', (s * x - .15, y + .2, -5.55 + x * .28), k * .2, 'light', 5, 2)
    for s in (-1, 1):
        m.fang(f'jaw{s}', (s * 1.1, -6.6, -4.4), (-s * .2, -1, -.25), 2.6, 1.3, 'night', (-s * .6, 0, 0), 3)


@role('spider', 'body', 'eight legs out of the back')
def _(m):
    ball(m, 'hub', (0, 19, 3.4), 2.6, 'fur_black', 9, 4)
    for s in (-1, 1):
        for i in range(4):
            a = (i - 1.5) * .52
            root = V((s * 1.4, 19 + (1.5 - i) * .8, 3.6))
            knee = V((s * (10 + 2 * math.cos(a)), 27.5 - i * 4.2, 6 + i * .4))
            mid = V((s * (14.5 + math.cos(a)), 22 - i * 5.4, 3.0 - math.sin(a) * 2))
            foot = V((s * (12.6 + math.cos(a)), 13.4 - i * 4.4, -1.5 - math.sin(a) * 3))
            m.limb(f'a{s}{i}', [root, knee], 1.0, .75, 'fur_black', 5)
            m.limb(f'b{s}{i}', [knee, mid], .8, .55, 'night', 5)
            m.limb(f'c{s}{i}', [mid, foot], .55, .1, 'blossom_deep', 4)
            ball(m, f'k{s}{i}', tuple(knee), .9, 'blossom_deep', 5, 2)


# ------------------------------------------------------------------ dolphin

@role('dolphin', 'head', 'a smooth cap with a beak')
def _(m):
    shell(m, 'cap', 'dolphin', y0=-2.6, front=False, r=4.6, dome=2.2)
    ball(m, 'melon', (0, .9, -3.4), 2.9, 'dolphin', 9, 4, 0, 0, .8)
    m.limb('beak', [(0, .2, -5.2), (0, -.5, -7.6), (0, -.6, -9.6)], 1.4, .45, 'dolphin', 7)
    eyes(m, 'e', (0, .1, -5.0), 3.4, 1.4, '@hollow')
    m.fang('fin', (0, 2.8, .4), (0, 1, .5), 5.0, 4.4, 'dolphin', (0, -1.0, 2.6), 4, thick=.2)


@role('dolphin', 'body', 'a back fin and a tail')
def _(m):
    m.fang('fin', (0, 18.6, 2.0), (0, .55, 1), 9.5, 6.4, 'dolphin', (0, -2.4, 1.0), 4, thick=.18)
    m.limb('tail', [(0, 13, 2.2), (0, 9.4, 5.4), (0, 8, 9.4)], 1.7, .7, 'dolphin', 8, n=5)
    for s in (-1, 1):
        m.fang(f'fluke{s}', (0, 8, 9.0), (s * 1, -.05, .55), 7.2, 3.8, 'dolphin', (0, -.6, 2.2), 3, thick=.18)


# ------------------------------------------------------------------ soldier

@role('soldier', 'head', 'an iron helmet with a rose plume')
def _(m):
    shell(m, 'helm', 'iron_edge', y0=-2.8, front=False, r=4.7, dome=1.8)
    m.ring_of('rim', (0, -2.6, 0), 5.3, .9, 1.0, 'iron', 18)
    m.slab('nasal', (0, -.4, -5.1), (0, -5.4, -4.6), 1.1, .5, (0, 0, -1), 'iron')
    m.slab('crest', (0, 2.6, -3.6), (0, 2.6, 3.6), 1.0, 1.2, (1, 0, 0), 'gold_dark')
    for i in range(13):
        t = i / 12
        root = V((0, 3.0, -3.4 + 7.4 * t))
        for s in (-1, 0, 1):
            m.fang(f'p{i}{s}', root, (s * .45, 1 - .5 * t, .2 + .9 * t), 5.4 + 2.6 * t - abs(s), 1.6, 'cloth_rose', (0, -3.0 * t, 1.6 * t), 3, thick=.4)


@role('soldier', 'body', 'a shoulder plate and a sash')
def _(m):
    for s in (-1, 1):
        for i in range(3):
            m.ring_of(f'pl{s}{i}', (s * 6.2, 23.8 - i * 1.5, 0), 2.9 + i * .45, 1.2, .7, ('iron_edge', 'iron', 'iron_edge')[i], 12, tilt=(s * .35, 1, 0))
        ball(m, f'st{s}', (s * 6.6, 24.6, 0), 2.6, 'iron_edge', 9, 4, 0, 0, .7)
    for s in (-1, 1):
        m.slab(f'sash{s}', (-4.2, 23.6, s * 2.3), (4.2, 12.8, s * 2.3), 2.2, .35, (0, 0, s), 'cloth_rose')
    m.ring_of('belt', (0, 12.9, 0), 4.5, 1.3, .8, 'leather', 16)
    ball(m, 'buckle', (4.0, 12.9, -2.6), 1.0, 'gold', 6, 3)


# ------------------------------------------------------------------ doctor

@role('doctor', 'head', 'a white cap and a round mirror')
def _(m):
    shell(m, 'cap', 'robe', y0=-1.8, front=True, r=4.4, dome=2.0)
    m.ring_of('band', (0, -1.4, 0), 4.9, 1.2, .5, 'robe_shade', 18)
    m.ring_of('mirror_rim', (0, -.4, -5.5), 2.0, .6, .7, 'silver', 16, tilt=(0, 0, 1))
    ball(m, 'mirror', (0, -.4, -5.4), 1.7, 'silver', 10, 4, 0, 0, 1.0)
    ball(m, 'hole', (0, -.4, -6.9), .5, 'night', 6, 2)
    for s in (-1, 1):
        m.ring_of(f'spec{s}', (s * 1.8, -3.9, -4.5), 1.35, .35, .35, 'gold', 12, tilt=(0, 0, 1))
    m.slab('bridge', (.6, -3.7, -4.6), (-.6, -3.7, -4.6), .35, .35, (0, 0, -1), 'gold')


@role('doctor', 'body', 'a bag of herbs on a strap')
def _(m):
    for s in (-1, 1):
        m.slab(f'strap{s}', (4.2, 24.2, s * 2.3), (-4.6, 12.6, s * 2.3), 1.1, .35, (0, 0, s), 'leather')
    ball(m, 'bag', (-6.4, 11, 0), 3.6, 'leather', 10, 5, .04, 2, .85)
    m.ring_of('lip', (-6.4, 13.4, 0), 2.6, .8, .7, 'leather_dark', 14)
    for i, (dx, dz) in enumerate(((-1.2, -.6), (.8, .9), (.2, -1.4), (-.4, 1.2))):
        top = V((-6.4 + dx * 2.2, 17.5 + i % 2 * 1.4, dz * 2))
        m.thread(f'st{i}', [(-6.4 + dx, 13, dz), top], .4, 'vine')
        bloom(m, f'h{i}', top, (dx, 1, dz), 1.6, leaves=False, seed=i)


# ------------------------------------------------------------------ merchant

@role('merchant', 'head', 'a wide hat with a coin in its band')
def _(m):
    lathe(m, 'crown', [(2.6, 4.6), (4.2, 4.0), (4.7, .2)], 'leather', 12)
    lid(m, 'top', (0, 4.6, 0), 2.8, 'leather', segs=12)
    lathe(m, 'brim', [(5.0, .5), (9.4, -.8)], 'leather', 16, back='leather_dark', lap=1.06)
    lathe(m, 'under', [(9.4, -.9), (4.6, .2)], 'leather_dark', 16, lap=1.06)
    m.ring_of('band', (0, 1.0, 0), 4.75, 1.2, .5, 'cloth_rose', 18)
    coin_shape(m, 'coin', (0, 1.2, -5.2), 1.5, .5)
    m.leaf('plume', (3.8, 1.2, -2.4), (8.4, 8.6, 2.6), 3.6, (.6, .3, -.6), '@feather', bend=1.4, parts=3)


@role('merchant', 'body', 'a pack with everything on it')
def _(m):
    for x, y, w, h, d, look, z in ((0, 18, 11, 11, 6, 'leather', 5.4), (0, 25.4, 9, 3.6, 4.4, 'cloth_green', 5.2), (0, 11.6, 8, 2.6, 4, 'cloth_blue', 5.0)):
        m.limb(f'b{int(y)}', [(x - w / 2, y, z), (x + w / 2, y, z)], h / 2, h / 2, look, 10, squash=d / h)
    for s in (-1, 1):
        m.ring_of(f'strap{s}', (s * 3.2, 18.6, 3.0), 6.0, 1.0, .4, 'leather_dark', 20, tilt=(1, 0, 0))
    for i in range(4):
        coin_shape(m, f'c{i}', (-4 + i * 2.7, 15.4 - (i % 2) * 1.6, 8.9), 1.3, .5)
    lathe(m, 'lantern', [(.5, 13.4), (1.9, 12), (1.9, 9), (.8, 8)], 'gold_dark', 8)
    ball(m, 'flame', (8.4, 10.5, 5), 1.4, 'light', 8, 4)
    with m.turned(place((8.4, 0, 5))):
        lathe(m, 'lant', [(.5, 13.6), (2.1, 12.2)], 'gold', 8)
        lathe(m, 'base', [(2.1, 9.0), (.9, 8.2)], 'gold', 8)
        for k in range(4):
            a = TAU * k / 4 + .4
            m.slab(f'bar{k}', (math.sin(a) * 1.9, 12.2, math.cos(a) * 1.9), (math.sin(a) * 1.9, 9, math.cos(a) * 1.9), .4, .4, (math.sin(a), 0, math.cos(a)), 'gold')


# ------------------------------------------------------------------ a nobody, somebody else, the dead

@role('nobody', 'head', 'a flat cap such as anybody wears')
def _(m):
    shell(m, 'cap', 'fur_grey', y0=-1.6, front=True, r=4.4, dome=1.0)
    ball(m, 'flat', (0, 1.6, -.6), 5.4, 'fur_grey', 12, 4, 0, 0, .28)
    m.slab('peak', (0, .2, -4.2), (0, -.5, -7.2), 6.4, .5, (0, 1, -.2), 'leather_dark')


@role('nobody', 'body', 'a plain muffler')
def _(m):
    m.ring_of('scarf', (0, 23.8, 0), 4.3, 1.8, 1.4, 'cloth_blue', 18)
    m.slab('end', (2.2, 23.6, -4.4), (3.0, 15.4, -2.8), 2.2, .5, (0, 0, -1), 'cloth_blue')


@role('someone', 'head', 'the half mask of one who is somebody else')
def _(m):
    m.face('f', (0, -3.6, -2.6), 7.6, 6.4, 'face_pale', eyes='hollow', mouth='smile', deep=2.6)
    for s in (-1, 1):
        m.thread(f't{s}', [(s * 3.9, -2.4, -2.6), (s * 4.6, -2.4, 0), (s * 3.0, -2.0, 4.4), (0, -2.0, 4.6)], .5, 'ribbon')
    bloom(m, 'b', (4.4, -.8, -3.2), (.7, .4, -.6), 2.0, leaves=False)


@role('dead', 'head', 'a pale still mask and a white lily')
def _(m):
    m.face('f', (0, -4.1, -2.4), 8.2, 8.2, 'bark_pale', eyes='closed', mouth='rest', lips='ash', lid_look='ash', deep=2.7)
    c = V((-3.8, -1.0, -3.8))
    for i in range(6):
        a = TAU * i / 6
        d = V((math.cos(a), math.sin(a) * .9 + .2, -.45))
        m.leaf(f'l{i}', c, c + d * 2.3, 1.1, (0, 0, -1), 'petal_white', bend=1.0, fold=24)
    ball(m, 'h', tuple(c + (0, 0, -.6)), .7, 'pollen', 6, 3)


@role('dead', 'body', 'grave linen wound round')
def _(m):
    rnd = np.random.RandomState(3)
    for i, y in enumerate((23, 20.6, 17.4, 14.6, 11, 7, 3.4)):
        r = 5.2 if y > 12 else 4.4
        m.ring_of(f'w{i}', (0, y, 0), r, 1.1, .5, 'robe_shade' if i % 2 else 'robe', 16, tilt=((rnd.rand() - .5) * .3, 1, (rnd.rand() - .5) * .3))
    for i in range(5):
        a = i * 1.9
        at = V((math.sin(a) * 4.8, 22 - i * 3.6, -math.cos(a) * 3.4))
        m.slab(f'end{i}', at, at + (math.sin(a) * 1.2, -5, -math.cos(a) * .6), 1.1, .25, (math.sin(a), 0, -math.cos(a)), 'robe')


# ------------------------------------------------------------------ acts

@stage
def act_slick():
    """Serpent: a slick of slime, 5 blocks long and 2 wide, its near end at the pivot."""
    m = Thing('a slick of slime')
    rnd = np.random.RandomState(2)
    for i in range(46):
        z = -rnd.rand() * 76 - 2
        x = (rnd.rand() - .5) * 26
        r = 3 + rnd.rand() * 5
        ball(m, f's{i}', (x, .2, z), r, 'slime', 9, 3, .2, i, .16)
    for i in range(12):
        ball(m, f'b{i}', ((rnd.rand() - .5) * 26, 1.2, -rnd.rand() * 74 - 3), 1.0 + rnd.rand(), 'slime', 7, 4)
    return m


@stage
def act_jaws():
    """Wolf: a great pair of jaws that snaps shut. Frames 0 open, 1 shut. Its middle at y 16."""
    def build(m, f):
        gap = (1.0, .06)[f]
        for s in (1, -1):
            with m.turned(place((0, 16, 6), x=s * 40 * gap, about=(0, 0, 0))):
                y = s * 1.6
                m.limb(f'jaw{s}', [(0, y * 1.8, 2), (0, y * 2.2, -6), (0, y * 1.4, -15)], 6.4, 2.6, 'fur_grey', 9, n=5, squash=.62)
                for i in range(7):
                    for e in (-1, 1):
                        z = -2.5 - i * 2.0
                        x = e * (5.0 - i * .45)
                        m.fang(f't{s}{i}{e}', (x, y * .9, z), (-e * .1, -s, -.05), 4.4 if i in (1, 5) else 2.8, 1.8, 'face_pale')
                if s > 0:
                    eyes(m, 'e', (0, y * 2.6 + 4.4, -3), 3.2, 3.4, '@hollow', -.4)
                    for e in (-1, 1):
                        m.fang(f'ear{e}', (e * 4, y * 2.4 + 4, 3), (e * .4, 1, .5), 8, 5, 'fur_grey', thick=.35)
                    ball(m, 'nose', (0, y * 1.6 + 1.4, -16.6), 2.2, 'night', 8, 4)
    return frames('jaws', 2, build)


@stage
def act_ram():
    """Goat: a ram's head of rose light that runs ahead of the charge (pivot at its middle, y 12)."""
    m = Thing('a charging head')
    ball(m, 'skull', (0, 13, 0), 6, 'light_rose', 10, 5, 0, 0, .9)
    m.limb('nose', [(0, 13, -3), (0, 10, -8), (0, 7.4, -10.6)], 4.4, 2.6, 'light_rose', 9)
    for s in (-1, 1):
        pts = []
        for i in range(15):
            t = i / 14
            a = 1.3 + t * 5.0
            r = 9.0 * (1 - t * .5)
            pts.append(V((s * (4.4 + 4.6 * t), 13 + math.sin(a) * r, 1 - math.cos(a) * r * -.9 - 2)))
        m.tube(f'h{s}', pts, lambda t: 3.0 * (1 - t) + .3, 'gold_bright', 8)
    eyes(m, 'e', (0, 14.6, -5.8), 3.0, 2.8, '@eye_bright', -.3)
    for i in range(7):
        a = (i / 6 - .5) * 2.6
        root = V((math.sin(a) * 6, 13 + math.cos(a) * 4, 3))
        m.fang(f'trail{i}', root, (math.sin(a) * .2, math.cos(a) * .15, 1), 14, 2.6, 'light_rose', parts=3)
    return m


@stage
def act_web():
    """Spider: thread wound round whoever it holds (1.5 blocks of body, feet at y 0). Frames 0 loose, 1 drawn tight."""
    def build(m, f):
        k = (1.45, 1.0)[f]
        for i, (turns, start, y0, y1) in enumerate(((5.5, 0, 1, 25), (4.5, 2.4, 3, 27), (3.5, 4.4, 8, 22))):
            pts = []
            n = int(turns * 9)
            for j in range(n + 1):
                t = j / n
                a = start + t * turns * TAU * (1 if i != 1 else -1)
                r = (7.0 + math.sin(j * 1.7 + i) * .6) * k
                pts.append(V((math.sin(a) * r, y0 + (y1 - y0) * t + math.sin(j * 2.3) * .7, -math.cos(a) * r)))
            m.thread(f't{i}', pts, .38, 'face_pale')
        for i in range(7):
            a = TAU * i / 7
            m.thread(f'g{i}', [(math.sin(a) * 6.8 * k, 8 + i % 3 * 6, -math.cos(a) * 6.8 * k), (math.sin(a) * 17, 0, -math.cos(a) * 17)], .28, 'face_pale')
    return frames('a web', 2, build)


@stage
def act_wave():
    """Dolphin: a curling wave 5 blocks wide, its crest to the front. Frames 0 rising, 1 curling, 2 breaking."""
    def build(m, f):
        high = (9, 19, 13)[f]
        curl = (.2, 1.0, 1.7)[f]
        cols = 14
        grid = []
        for i in range(7):
            t = i / 6
            row = []
            for j in range(cols + 1):
                u = j / cols * 2 - 1
                h = high * (1 - .55 * u * u) * (1 + .12 * math.sin(j * 1.9 + f))
                a = (1 - t) * (1.6 + curl * 1.5)
                y = h * math.sin(min(a, 2.6)) if a > 0 else 0
                y = max(0, y if a > 1.57 else h * math.sin(a))
                z = 10 * t * 0 + 8 * math.cos(a) - 8 + u * u * 10
                row.append(V((u * -40, y, z - (curl * 3 if a > 2 else 0))))
            grid.append(row)
        m.skin('w', grid, 'water', closed=False, back='water', lap=1.05)
        for j in range(22):
            u = j / 21 * 2 - 1
            h = high * (1 - .55 * u * u)
            ball(m, f'f{j}', (u * -40, h * (.98, .9, .25)[f] + math.sin(j * 2.6) * 1.2, -8 + u * u * 10 - (0, 5, 9)[f] - math.cos(j * 1.3) * 1.5), 2.2 + math.sin(j * 1.1) * .8, 'light_soul', 7, 3, .25, j)
    return frames('a wave', 3, build)


@stage
def act_bolt():
    """Soldier: one aimed bolt, flying to -Z, its middle at the pivot (y 0)."""
    m = Thing('a bolt')
    m.slab('shaft', (0, 0, -9), (0, 0, 8), .9, .9, (0, 1, 0), 'bow_wood')
    m.fang('head', (0, 0, -8.6), (0, 0, -1), 5.0, 3.0, 'iron_edge', thick=.35)
    for a in range(3):
        d = V((math.sin(TAU * a / 3), math.cos(TAU * a / 3), 0))
        m.leaf(f'f{a}', d * .3 + (0, 0, 4), d * 2.6 + (0, 0, 10), 2.4, np.cross(d, (0, 0, 1)), '@feather', fold=4, parts=1)
    for i in range(3):
        m.ring_of(f'l{i}', (0, 0, 11 + i * 4), 1.6 - i * .35, .25, .25, 'light_rose', 10, tilt=(0, 0, 1))
    return m


@stage
def act_bandage():
    """Doctor: linen winding itself round a body from the feet up. Frames 0 1 2: a third, two thirds, all."""
    def build(m, f):
        top = (.34, .67, 1.0)[f]
        n = 72
        def at(i):
            t = min(i / n, top)
            a = t * TAU * 6
            return V((math.sin(a) * 6.4, 2 + 26 * t, -math.cos(a) * 6.4))
        for i in range(n):
            a, b = at(i), at(i + 1)
            if np.linalg.norm(b - a) < .05:
                b = a + (.06, 0, 0)
            mid = (a + b) / 2
            m.slab(f'w{i}', a, b, 1.9, .3, (mid[0], 0, mid[2]), 'robe', ext=.25)
        ball(m, 'glow', tuple(at(int(n * top))), 1.6, 'light_green', 8, 4)
    return frames('a bandage', 3, build)


@stage
def fallen_lily():
    """The dead: a lily on the ground where somebody dropped down dead."""
    m = Thing('a lily on the ground')
    m.thread('stem', [(0, .8, 6), (-.6, 1.1, 1), (.2, 1.4, -3)], .8, 'vine')
    c = V((.3, 1.8, -4.4))
    for i in range(6):
        a = TAU * i / 6 + .3
        d = V((math.sin(a), .25, -math.cos(a)))
        m.leaf(f'p{i}', c, c + d * 5.4, 2.6, (0, 1, 0), 'petal_white', bend=1.2, fold=20, parts=3)
    for i in range(3):
        m.thread(f's{i}', [c, c + ((i - 1) * 1.6, 2.4, -1.6)], .25, 'vine')
        ball(m, f'a{i}', tuple(c + ((i - 1) * 1.6, 2.6, -1.7)), .5, 'pollen', 5, 2)
    for s in (-1, 1):
        m.leaf(f'l{s}', (-.3, 1.0, 2), (s * 6, .8, 4.4), 2.8, (0, 1, 0), '@leaf_oak', fold=8)
    return m


# ------------------------------------------------------------------ the other entries of the wheel

@stage
def curtain():
    """Take a Role: red curtains that close round somebody and open on another. Frames 0 open wide, 1 half, 2 shut."""
    def build(m, f):
        r, gap = 14.0, (.44, .24, .004)[f]
        for s in (-1, 1):
            cols = 12
            grid = []
            for i, y in enumerate((38, 30, 20, 10, .5)):
                row = []
                for j in range(cols + 1):
                    a = s * (gap * (1 + (.35 if f < 2 and i in (2,) else 0)) + (.5 - gap) * j / cols) * TAU
                    rr = r + (1.5 if j % 2 else -.6) * (1 + i * .12)
                    row.append(V((math.sin(a) * rr, y, -math.cos(a) * rr)))
                grid.append(row if s > 0 else row[::-1])
            m.skin(f'c{s}', grid, 'velvet_red', closed=False, back='velvet_red', lap=1.06)
        m.ring_of('rail', (0, 38.6, 0), r + .6, 1.6, 1.6, 'gold', 36)
        for i in range(14):
            a = TAU * (i + .5) / 14
            ball(m, f'fr{i}', (math.sin(a) * (r + 1.2), 36.6, -math.cos(a) * (r + 1.2)), 1.5, 'gold_dark', 6, 3, 0, 0, 1.3)
    return frames('curtains', 3, build)


@stage
def spotlight():
    """Spotlight: a lamp high up and its light falling in a cone 3 blocks high. Feet of the light at y 0."""
    m = Thing('a spotlight')
    for i, (r0, r1) in enumerate(((2.6, 13), (1.9, 9))):
        rows = [(r0, 47), (lerp(r0, r1, .34), 31.6), (lerp(r0, r1, .67), 16), (r1, .6)]
        lathe(m, f'beam{i}', rows, 'mist_nectar', 14, lap=1.0)
    m.ring_of('pool', (0, .4, 0), 13, 1.0, .5, 'light', 36)
    lathe(m, 'lamp', [(1.4, 53), (3.6, 51), (4.0, 47.6)], 'iron', 12)
    lid(m, 'cap', (0, 53, 0), 1.6, 'iron', segs=12)
    m.ring_of('lip', (0, 47.6, 0), 4.0, 1.0, 1.0, 'gold', 20)
    ball(m, 'bulb', (0, 47.8, 0), 2.6, 'light', 10, 4, 0, 0, .6)
    for s in (-1, 1):
        m.thread(f'yoke{s}', [(s * 4.4, 49, 0), (s * 4.4, 54, 0), (0, 56.4, 0)], .8, 'iron_edge')
    return m


@stage
def theatre_mask():
    """Imitate: the laughing and the weeping mask, one half each, turned as frames: 0 it laughs, 1 it weeps."""
    def build(m, f):
        smile = (.1, -.1)[f]
        m.face('f', (0, 9, 0), 12, 14, 'face_pale', eyes='hollow', mouth='open', deep=4.4)
        m.thread('mouth', [(3.4, 5.6 + smile * 16, -5.0), (0, 5.4 - smile * 6, -5.6), (-3.4, 5.6 + smile * 16, -5.0)], .9, 'lip_rose')
        laurel_ring(m, 'wreath', (0, 14.6, 1.2), 6.4)
        for s in (-1, 1):
            m.thread(f'rib{s}', [(s * 6, 9, 1), (s * 8.4, 6 - f, 1.6), (s * 7.6, 2, 2), (s * 9.6, -1 + f, 2.4)], 1.0, 'ribbon')
    return frames('two faces of the theatre', 2, build)


@stage
def shadow_flat():
    """Another's Shadow: a shadow lying on the ground, its feet at the pivot, its head toward -Z, 2 blocks long."""
    m = Thing('a shadow that is somebody')
    m.panel('s', (0, .25, -16), (0, 0, -1), (0, 1, 0), 18, 34, '@silhouette', '@silhouette')
    for s in (-1, 1):
        ball(m, f'e{s}', (s * 1.6, .35, -29), .7, 'light_rose', 6, 2, 0, 0, .3)
    return m


@stage
def understudy():
    """Final Bow: the role that stays behind, a figure cut out of rose paper. Frames 0 stands, 1 bows, 2 arms thrown wide."""
    def build(m, f):
        lean = (0, 52, -8)[f]
        arms = ((-6.4, 14), (-3, 10), (-13, 26))[f]
        for s in (-1, 1):
            m.slab(f'leg{s}', (s * 2.2, 13, 0), (s * 2.6, .4, 0), 3.0, .6, (0, 0, -1), 'blossom_pale')
        with m.turned(place((0, 0, 0), x=lean, about=(0, 13, 0))):
            m.slab('body', (0, 24, 0), (0, 12, 0), 8, .6, (0, 0, -1), 'blossom_pale')
            ball(m, 'head', (0, 28.4, 0), 4.2, 'blossom_pale', 10, 5, 0, 0, 1.05)
            eyes(m, 'e', (0, 28.8, -4.3), 1.6, 2.0, '@hollow')
            m.thread('mouth', [(1.8, 27, -4.2), (0, 26.2, -4.5), (-1.8, 27, -4.2)], .45, 'lip_rose')
            for s in (-1, 1):
                m.thread(f'arm{s}', [(s * 4, 22.6, 0), (s * (abs(arms[0]) + .4), (18, 16, 23)[f], -(0, 3, 0)[f]), (s * abs(arms[0]) * 1.15, arms[1], -(0, 5, 0)[f])], 2.4, 'blossom_pale')
            m.slab('tie', (0, 23.4, -.6), (0, 15, -.6), 1.8, .3, (0, 0, -1), 'ribbon')
        m.ring_of('base', (0, .3, 0), 7, .8, .3, 'light_rose', 24)
    return frames('the role left behind', 3, build)


@stage
def flower_burst():
    """A figure bursting into flowers, round y 16. Frames 0 a knot, 1 burst, 2 drifting down."""
    def build(m, f):
        for i in range(22):
            y = 1 - 2 * (i + .5) / 22
            a = i * 2.39996
            d = V((math.cos(a) * math.sqrt(1 - y * y), y, math.sin(a) * math.sqrt(1 - y * y)))
            at = V((0, 16, 0)) + d * (3, 17, 21)[f] - (0, (0, 0, 7)[f] * (.6 + (i % 5) * .2), 0)
            bloom(m, f'b{i}', at, d, (1.8, 3.6, 2.8)[f] * (1.15 if i % 3 == 0 else .85), leaves=i % 4 == 0, open_=(.4, 1.0, 1.3)[f], seed=i)
    return frames('flowers', 3, build)
