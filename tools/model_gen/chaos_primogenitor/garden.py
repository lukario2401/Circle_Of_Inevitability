"""Key 2, the Gardener.

    shears                     great garden shears, their points to the front, 0 shut .. 3 wide open
    twig_good, twig_foul       what they cut off: a blossoming twig (an enemy's blessing), a black one (a friend's curse)
    scythe                     held low, its blade sweeps to the front; the pivot is whoever holds it
    sheaf                      cut stalks, standing (one flying, or bound as what is reaped)
    bed                        the dug ground, a wattle of twigs round it
    scorpionwort, motherwort, ironbark, red_poppy    the four herbs, 0 just planted .. 3 ripe
    mortar                     Concoct's, its pestle in it, held in two hands
    bottle_ID, drink_ID        five bottles, each its own shape, and what is in it (white: tint it)
    sting                      a scorpion's tail out of smoke: it rises over a body, 0 .. 2 it has struck
    hedge_a, hedge_b           3 blocks of the hedge, 0 roots just out of the ground .. 3 in bloom; hedge_dead: withered, the same steps
"""
import math

import numpy as np

import textures  # noqa: F401
from kit import TAU, Thing, V, ball, ease, facing, frames, grown, lathe, lid, model, named, place, rib, through, unit


# ------------------------------------------------------------------ tools

@model
def shears():
    def build(m, f):
        gape = (-1, 14, 27, 38)[f]
        for e in (-1, 1):
            look = lambda a, b: ('@shear_blade', 0, 1 - b, 1, 1 - a)
            with m.turned(place((0, 0, 0), y=e * gape, about=(0, 0, 0))):
                y0 = e * .55
                # the blade: from the bolt (0) to the front, a beak; its edge toward the other one
                n = 7
                mid = lambda t: V((-e * (1.0 + 2.2 * math.sin(t * math.pi * .92) - 1.6 * t * t), y0, -1.5 - 25 * t))
                wide = lambda t: (5.0 - 1.2 * t) * (1 - t ** 3.2) + .5
                for i in range(n):
                    a, b = i / n, (i + 1) / n
                    p, q, w = mid(a), mid(b), (wide(a) + wide(b)) / 2
                    pic = look(a, b)
                    flip = (pic[0], pic[3], pic[2], pic[1], pic[4])
                    up, low = (pic, flip) if e < 0 else (flip, pic)                    # the ground edge inward
                    m.panel(f'blade{e}{i}', (p + q) / 2 + (0, .28, 0), q - p, (e * .1, 1, 0), w, float(np.linalg.norm(q - p)) * 1.06, up)
                    m.panel(f'under{e}{i}', (p + q) / 2 - (0, .28, 0), q - p, (-e * .1, -1, 0), w, float(np.linalg.norm(q - p)) * 1.06, low)
                    side = np.cross(unit(q - p), (0, 1, 0))
                    m.slab(f'spine{e}{i}', q + side * -e * w * .48, p + side * -e * w * .48, .7, .85, (0, 1, 0), 'steel_dark', ext=.15)
                shank = through([(-e * .5, y0, -2.5), (e * 1.8, y0 * .8, 3.0), (e * 4.0, y0 * .4, 7.5)], 3)
                for i in range(3):
                    m.slab(f'shank{e}{i}', shank[i], shank[i + 1], 2.5 - .35 * i, 1.15, (0, 1, 0), 'steel_dark', ext=.3)
                grip = through([(e * 3.8, y0 * .4, 7.0), (e * 6.0, 0, 13.0), (e * 6.4, 0, 20.0), (e * 5.0, 0, 27.0)], 6)
                m.tube(f'grip{e}', grip, lambda t: 1.35 + .35 * math.sin(t * math.pi) + .25 * (t > .9), 'wood', 8, up=(0, 1, 0))
                for i, (a, look_) in enumerate(((0, 'brass'), (3, 'leather'), (4, 'leather'), (6, 'brass'))):
                    d = unit(grip[min(6, a + 1)] - grip[max(0, a - 1)])
                    m.tube(f'band{e}{i}', [grip[a] - d * .7, grip[a] + d * .7], 1.85, look_, 8, up=(0, 1, 0))
        lathe(m, 'bolt', [(1.5, 1.9), (1.9, 1.35), (1.9, -1.35), (1.5, -1.9)], 'brass', 8)
        lid(m, 'bolt_top', (0, 1.9, 0), 1.5, 'gold')
        lid(m, 'bolt_low', (0, -1.9, 0), 1.5, 'gold', (0, -1, 0))
        m.slab('slot', (0, 2.0, -1.0), (0, 2.0, 1.0), .4, .15, (0, 1, 0), 'pitch')
    return frames('great garden shears lying flat, 54 long, their points to the front; the bolt is the pivot 8,0,8. 0 shut .. 3 wide open. .frames(4).smooth()', 4, build)


def _twig(m, look, leaf, thorns=False, flowers=0):
    pts = through([(0, -7, 0), (.8, -2, .3), (-.6, 3, -.2), (.8, 8.5, .4)], 5)
    m.root('stem', pts, .62, .2, look, 5)
    m.panel('cut', V(pts[0]) + (0, -.05, 0), (0, 0, 1), (.3, -1, 0), 1.1, 1.1, 'eggshell_in')
    for i in range(6):
        k = 1 + i * .62
        at = V([np.interp(k, range(6), [p[j] for p in pts]) for j in range(3)])
        a = i * 2.4
        d = unit((math.cos(a), .75, math.sin(a)))
        m.leaf(f'leaf{i}', at, at + d * (4.4 - .3 * i), 2.5, (-d[0] * .6, 1, -d[2] * .6), leaf, bend=.5, parts=2)
    if thorns:
        m.thorns('thorn', pts, 1.8, .9, 9, '@thorn_ink', seed=4, r=.3)
    return pts


@model
def twig_good():
    m = Thing('a blossoming twig, cut off, 18 long. Pivot 8,0,8 = its middle')
    pts = _twig(m, 'bark', '@leaf_young')
    for i, (k, a, r) in enumerate(((5, 0, 2.9), (3.4, 1.9, 2.3), (2.2, 4.4, 2.0))):
        at = V([np.interp(k, range(6), [p[j] for p in pts]) for j in range(3)])
        n = unit((math.cos(a) * (k < 5), .9, math.sin(a) * (k < 5) - .3))
        c = at + n * .4
        m.petals(f'flower{i}', c, n, r, 5, '@petal_spring', .72, cup=.3, seed=i, parts=1)
        ball(m, f'heart{i}', c + n * .3, .6, 'light_core', 5, 3)
    return m


@model
def twig_foul():
    m = Thing('a black twig full of thorns, cut off a friend, 18 long. Pivot 8,0,8 = its middle')
    _twig(m, 'ink', '@leaf_dead', thorns=True)
    for i, (x, y, z) in enumerate(((1.6, 6.4, 1.2), (-1.8, 2.8, -.8), (1.4, -1.6, -1.2))):
        ball(m, f'gall{i}', (x, y, z), 1.05 - .15 * i, 'ink', 6, 4, .2, i)
        m.panel(f'spot{i}', V((x, y, z)) + (0, .2, -1.05 + .15 * i), (0, 1, 0), (0, .1, -1), .8, .8, 'ink_edge')
    return m


@model
def scythe():
    m = Thing('a scythe held low, its blade 40 out to the front and its point to the left, 52 long in all. The pivot 8,0,8 is whoever swings it')
    snath = through([(8.5, 15.5, 5), (6.6, 12.6, -2), (4.6, 7.4, -11), (3.6, 4.6, -21), (1.6, 2.6, -30.5)], 10)
    m.tube('snath', snath, lambda t: 1.15 - .2 * t + .1 * math.sin(t * 20), 'wood_worn', 7)
    for i, (a, s) in enumerate(((1, -1), (4, -1))):                                              # two grips
        p = V(snath[a])
        m.tube(f'peg{i}', [p, p + (s * 2.2, 1.0, .4), p + (s * 3.2, 3.6, .2)], lambda t: .72 + .12 * t, 'wood', 6)
        d = unit(V(snath[a + 1]) - p)
        m.tube(f'peg_ring{i}', [p - d * .8, p + d * .8], 1.45, 'brass', 7)
    for i in range(3):
        p, d = V(snath[6 + i // 2]), unit(V(snath[7]) - V(snath[6]))
        m.tube(f'wrap{i}', [p + d * (i * 1.6 - 1.4), p + d * (i * 1.6 - .3)], 1.32, 'cloth_red', 7)
    tang = V(snath[-1])
    m.tube('ring_a', [tang + (.3, .2, 1.8), tang + (.1, .1, .4)], 1.5, 'steel_dark', 8)
    m.tube('ring_b', [tang + (.1, .1, -.4), tang + (-.2, 0, -1.6)], 1.45, 'steel_dark', 8)
    m.slab('wedge', tang + (.9, .9, 1.0), tang + (.6, .8, -1.9), .8, .6, (0, 1, 0), 'wood_dark')
    # the blade: a long bow to the left (+x is the bearer's left), its edge inward toward whoever mows
    outer = through([(1.2, 2.5, -31.5), (7, 1.7, -36.6), (15, 1.4, -39), (24, 1.8, -36.5), (31, 2.6, -30)], 14)
    inner = []
    for i, p in enumerate(outer):
        along = unit(outer[min(14, i + 1)] - outer[max(0, i - 1)])
        inner.append(p + unit(np.cross(along, (0, 1, 0))) * (5.4 * (1 - i / 14) ** .7 + .12))
    rise = V((0, .22, 0))
    for i in range(14):
        a, b, c, d = outer[i], outer[i + 1], inner[i], inner[i + 1]
        mid, wide = (a + b + c + d) / 4, max(np.linalg.norm(b - a), np.linalg.norm(d - c)) * 1.03
        up = (a + b - c - d) / 2
        u0, u1 = 1 - (i + 1) / 14, 1 - i / 14
        m.panel(f'blade{i}', mid + rise, up, (0, 1, 0), wide, float(np.linalg.norm(up)) + .1, ('@scythe_blade', u1, 0, u0, 1))
        m.panel(f'under{i}', mid - rise, up, (0, -1, 0), wide, float(np.linalg.norm(up)) + .1, ('@scythe_blade', u0, 0, u1, 1))
        m.slab(f'spine{i}', a, b, .8 - .35 * i / 14, 1.2 - .7 * i / 14, (0, 1, 0), 'steel_dark', ext=.12)
    return m


@model
def sheaf():
    m = Thing('cut stalks bound with red thread, 15 high. Pivot 8,8,8')
    for i in range(3):
        a = i * math.pi / 3
        m.stand(f's{i}', '@grass_tuft', (0, 8.4, 0), 12, 15, normal=(math.sin(a), 0, -math.cos(a)))
    lathe(m, 'tie', [(2.1, 4.6), (2.3, 3.7), (2.1, 2.8)], 'thread', 7)
    m.thread('end', [(1.6, 3.6, -1.6), (2.8, 2.6, -2.2), (3.0, .8, -2.0)], .35, 'thread')
    return m


# ------------------------------------------------------------------ the bed and what grows in it

@model
def bed():
    m = Thing('a dug bed, 32 wide, 26 deep, 3 high, a wattle of twigs round it. Pivot 8,0,8')
    top = lambda x, z: 2.3 + .5 * math.cos(x * .8) * (1 - (abs(z) / 13) ** 4) - .8 * (abs(x) / 16) ** 6
    xs, zs = np.linspace(14.4, -14.4, 9), np.linspace(-11.4, 11.4, 5)
    grid = [[V((x, top(x, z), z)) for x in xs] for z in zs[::-1]]
    m.flap('ground', grid, '@bed_top', lap=1.04)
    for s in (-1, 1):
        m.panel(f'side_a{s}', (0, 1.1, s * 11.4), (0, 1, 0), (0, 0, s), 29, 2.4, 'soil')
        m.panel(f'side_b{s}', (s * 14.4, 1.1, 0), (0, 1, 0), (s, 0, 0), 23, 2.4, 'soil')
    rnd = np.random.RandomState(5)
    posts, k = [], 0
    for side in range(4):
        a, b = ((-15, -12), (15, -12), (15, 12), (-15, 12))[side], ((15, -12), (15, 12), (-15, 12), (-15, -12))[side]
        n = 7 if side % 2 == 0 else 5
        for i in range(n):
            t = i / n
            posts.append((a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t))
    posts.append(posts[0])
    for i, (x, z) in enumerate(posts[:-1]):
        h = 3.6 + rnd.rand() * 1.4
        m.slab(f'post{i}', (x + rnd.rand() * .4, h, z), (x, -.4, z), .85, .85, (0, 0, -1), 'bark')
        m.panel(f'post_top{i}', (x + .2, h + .02, z), (0, 0, 1), (0, 1, 0), .8, .8, 'eggshell_in')
        for r in range(4):                                                                       # the wattle goes in and out
            (x1, z1), e = posts[i + 1], .5 * (1 if (i + r) % 2 else -1)
            out = V((np.sign(x) * (abs(x) > 14.9), 0, np.sign(z) * (abs(z) > 11.9))) * e
            y = .5 + r * .85
            p, q = V((x, y, z)) + out, V((x1, y + .1 * math.sin(i * 3 + r), z1)) - out * .4
            m.slab(f'withe{i}{r}', p, q, .8, .55, (0, .1, -1), 'twig' if (i + r) % 3 else 'bark', ext=.25)
    for i in range(7):
        a = rnd.rand() * TAU
        ball(m, f'clod{i}', (rnd.rand() * 24 - 12, 2.7, rnd.rand() * 18 - 9), .5 + rnd.rand() * .5, 'soil' if i % 3 else 'stone', 5, 3, .3, i)
    return m


def _plant(says, build):
    return frames(says + ' Pivot 8,0,8 = its foot. 0 just planted .. 3 ripe. .frames(4).smooth()', 4, build)


STEP = (.18, .48, .8, 1.0)


@model
def scorpionwort():
    def build(m, f):
        g = STEP[f]
        for k, (a, h, w) in enumerate(((0, 1.0, 1.0), (2.3, .72, .8), (4.1, .56, .7))):               # tails that curl over with a sting
            line = [(0, 0, 0), (-1.6, 7, 0), (-1.2, 14, 0), (2.4, 19, 0), (6.6, 18.6, 0), (8.2, 14.6, 0), (7.0, 12.0, 0)]
            pts = [V((x * w, y * h, 0)) * (g if j else 1) for j, (x, y, _) in enumerate(line)]
            curl = 1 - .55 * (1 - g)
            pts = [V((p[0] * curl, p[1], 0)) for p in pts]
            with m.turned(place((math.cos(a) * .9, 0, -math.sin(a) * .9), y=math.degrees(a) + 20)):
                fine = through(pts, 9)
                m.tube(f'tail{k}', fine, lambda t: (1.15 - .4 * t) * w * (.2 + .8 * g), '@tail_skin', 6, up=(0, 0, 1))
                tip, way = fine[-1], unit(fine[-1] - fine[-2])
                ball(m, f'bulb{k}', tip + way * .5, (.3 + 1.0 * g) * w, 'poppy', 7, 4, tall=1.15)
                m.fang(f'sting{k}', tip + way * 1.1 * g, way + (-.5, 0, 0), 2.8 * g * w, .75 * w, '@thorn', (-1.0 * g, 0, 0), 2)
                for j in range(3):                                                                # pairs of leaves like pincers
                    at = fine[1 + j * 2]
                    for s in (-1, 1):
                        d = unit((-.25, .5, s))
                        l = (4.2 - .8 * j) * ease(j * .2, .6 + j * .2, g) * w + .3
                        m.leaf(f'leaf{k}{j}{s}', at, at + d * l, l * .55, (-.3, 1, -s * .2), '@leaf_scorpion', bend=l * .12, parts=2)
        for i in range(5):
            a = i * TAU / 5 + .4
            d = V((math.cos(a), .32, math.sin(a)))
            m.leaf(f'low{i}', d * .6, d * (2 + 4.6 * g), 1 + 2.4 * g, (0, 1, 0), '@leaf_scorpion', bend=.8 * g, parts=2)
    return _plant('scorpionwort, 20 high: three ringed tails that curl over, each with a red bulb and a sting.', build)


@model
def motherwort():
    def build(m, f):
        g = STEP[f]
        for k, (x, z, h, lean) in enumerate(((0, 0, 25, .5), (3.2, 1.2, 19, 2.2), (-2.8, 1.8, 17, -2.0))):
            top = V((x + lean * g, 1 + (h - 1) * g, z - .5 * g))
            pts = through([(x * .4, 0, z * .4), (x * .8, h * .45 * g, z * .8), top], 5)
            m.tube(f'stalk{k}', pts, lambda t: (.75 - .4 * t) * (.3 + .7 * g), '@stem_skin', 4)
            storeys = 5 if k == 0 else 4
            for i in range(storeys):
                t = .22 + .74 * i / (storeys - 1)
                at = V([np.interp(t * 5, range(6), [p[j] for p in pts]) for j in range(3)])
                out = ease(.25 + .1 * i, .75 + .06 * i, g)
                for s in range(2):                                                                # leaves in crossed pairs, smaller above
                    for e in (-1, 1):
                        a = i * math.pi / 2 + .3 * k
                        d = unit((e * math.cos(a), .28 + .1 * i, e * math.sin(a)))
                        l = (7.0 - 1.15 * i) * (.25 + .75 * out) * (.9 if k else 1)
                        if s == 0:
                            m.leaf(f'leaf{k}{i}{e}', at, at + d * l, l * .72, (-d[0] * .2, 1, -d[2] * .2), '@leaf_mother', bend=l * .14, parts=2)
                if i:                                                                             # a wreath of small flowers in every storey
                    r = (1.75 - .16 * i) * ease(.5, 1, g) + .12
                    lathe(m, f'cup{k}{i}', [(r * .75, at[1] + r * .55), (r * 1.02, at[1]), (r * .6, at[1] - r * .5)], 'mauve', 6, cx=at[0], cz=at[2], dent=lambda q, c: 1 + .14 * (-1) ** c)
                    for q in range(5):
                        a = q * TAU / 5 + i
                        d = unit((math.cos(a), .35, math.sin(a)))
                        c = at + d * r * .8
                        m.panel(f'flower{k}{i}{q}', c + d * r * .55, d, (-d[0] * .5, 1, -d[2] * .5), r * 1.05, r * 1.4, '@petal_mauve', '@petal_mauve')
            tip = V(pts[-1])
            m.leaf(f'top{k}', tip, tip + (0, 1.6 * g + .3, 0), 1.2, (0, 0, -1), '@leaf_young', parts=1)
    return _plant('motherwort, 26 high: tall stalks, lobed leaves in crossed pairs, a wreath of pale mauve flowers in every storey.', build)


@model
def ironbark():
    def build(m, f):
        g = STEP[f]
        trunk = through([(0, -.4, 0), (.8, 6.5 * g, .4), (-.6, 13 * g, -.3), (.6, 19 * g, .3)], 6)
        m.tube('trunk', trunk, lambda t: (2.5 - 1.5 * t) * (.08 + .92 * g) + .08, '@bark_iron', 7, up=(0, 0, 1))
        for i in range(5):
            a = i * TAU / 5
            m.root(f'foot{i}', [(math.cos(a) * 1.2 * g, 2.2 * g, math.sin(a) * 1.2 * g), (math.cos(a) * 3.2 * g, .7 * g, math.sin(a) * 3.2 * g), (math.cos(a) * 5.6 * g, -.3, math.sin(a) * 5.6 * g)], .95 * g + .05, .2, '@bark_iron', 5)
        for i in range(3):                                                                        # plates that stand off, rust under them
            a = i * 2.2 + .5
            at = V(trunk[1 + i]) + V((math.cos(a), 0, math.sin(a))) * 2.0 * (.08 + .92 * g)
            m.slab(f'plate{i}', at + (math.cos(a) * .9 * g, 1.7 * g, math.sin(a) * .9 * g), at - (0, 1.5 * g, 0), 1.9 * g + .1, .4, (math.cos(a), .3, math.sin(a)), 'steel_dark', 'rust')
        for i in range(7):
            t = .42 + i * .085
            at = V([np.interp(t * 6, range(7), [p[j] for p in trunk]) for j in range(3)])
            a = i * 2.4
            l = (8.2 - .7 * i) * (.2 + .8 * ease(.1, .9, g))
            tip = at + unit((math.cos(a), .85, math.sin(a))) * l
            br = through([at, (at + tip) / 2 + (0, -.6 * g, 0), tip], 2)
            m.root(f'branch{i}', br, .55 * g + .1, .16, '@bark_iron', 4, ends=False)
            for j in range(5):                                                                    # sickle leaves that hang
                q = V(br[1]) if j < 2 else tip
                b = a + (j - 2) * .95
                d = unit((math.cos(b), -.35 + .28 * (j % 3), math.sin(b)))
                ll = (4.3 - .3 * (j % 2)) * ease(.2, 1, g) + .3
                m.leaf(f'leaf{i}{j}', q, q + d * ll, ll * .36, (0, .8, .3), '@leaf_iron', bend=ll * .16, parts=2)
    return _plant('ironbark, a stubby young tree 24 high: plates like iron with rust between them, hanging sickle leaves with a copper rim.', build)


@model
def red_poppy():
    def build(m, f):
        g = STEP[f]
        for k, (x, z, h, bend_, open_, r) in enumerate(((0, 0, 21, 1.4, 1.0, 5.0), (4.0, 1.8, 16, 2.6, .92, 4.2), (-3.8, .8, 17.5, -2.4, .8, 4.0), (-1.4, 3.6, 13, -1.0, .0, 2.0), (2.0, -3.4, 11.5, 2.2, .0, 1.8))):
            nod = 1 - ease(.55, .95, g) * (1 if open_ else .25)                                     # the buds hang, the flowers look up
            top = V((x + bend_ * g, h * g, z))
            pts = through([(x * .3, 0, z * .3), (x * .8, h * .5 * g, z * .8), top], 4)
            pts.append(top + V((1.1 * math.copysign(1, bend_), .8 - 2.0 * nod, -.3)) * (.3 + g * .7))
            m.tube(f'stalk{k}', pts, .2 + .18 * g, '@stem_skin', 4)
            way = unit(pts[-1] - pts[-2] + V((0, 1.1 * (1 - nod), -.5 * (1 - nod))))
            o = open_ * ease(.5, 1, g)
            rr = r * (.14 + .86 * ease(.2, 1, g))
            c = pts[-1]
            m.petals(f'out{k}', c, way, rr, 4, '@petal_poppy', .12 + .62 * o, w=rr * (1.0 + .5 * o), cup=.9 - .3 * o, seed=k, fold=16, parts=2)
            m.petals(f'in{k}', c + way * .2, way, rr * .86, 4, '@petal_poppy', .06 + .46 * o, w=rr * (.9 + .4 * o), cup=1.0 - .3 * o, seed=k + 9, fold=18, parts=2, spin=.78)
            with m.turned(facing(c, way)):
                lathe(m, f'pod{k}', [(rr * .1, rr * .42), (rr * .2, rr * .34), (rr * .16, rr * .05)], 'stem', 6)
                lathe(m, f'black{k}', [(rr * .3, rr * .26), (rr * .34, rr * .16), (rr * .14, rr * .04)], 'pitch', 8, dent=lambda q, s: 1 + .18 * (-1) ** s)
                for s in range(2):
                    b = math.pi * s + .4
                    m.leaf(f'sepal{k}{s}', (0, -.1, 0), V((math.cos(b) * rr * .5 * (.5 + o), rr * .75 * (1 - 1.5 * o), math.sin(b) * rr * .5 * (.5 + o))), rr * .7, (math.cos(b), .4, math.sin(b)), 'stem', parts=1)
        for i in range(8):
            a = i * TAU / 8 + .2
            d = V((math.cos(a), .5 + .4 * (i % 2), math.sin(a)))
            l = (4 + 1.4 * (i % 3)) * (.35 + .65 * g)
            m.leaf(f'low{i}', d * .4, d * l * .9, l * .55, (0, 1, 0), '@leaf_poppy', bend=l * .2, parts=2)
    return _plant('red poppies, 22 high: three wide open with black hearts, two buds that hang their heads.', build)


# ------------------------------------------------------------------ bottles

@model
def mortar():
    m = Thing('a stone mortar with its pestle, 11 wide, herbs crushed in it. Pivot 8,4,8')
    lathe(m, 'bowl', [(5.0, 9.0), (5.2, 8.0), (4.7, 5.2), (3.2, 2.8), (2.4, 2.0), (3.4, 1.0), (3.5, 0)], '@stone_plinth', 12)
    m.skin('wall', [[V((r * math.sin(TAU * s / 12), y, -r * math.cos(TAU * s / 12))) for s in range(12)] for r, y in ((4.6, 8.95), (4.2, 6.6), (2.6, 5.2))], 'stone_dark')
    lathe(m, 'rim', [(4.55, 9.15), (5.15, 9.0)], 'stone_light', 12)
    lid(m, 'mash', (0, 6.4, 0), 3.8, 'moss', segs=12)
    for i in range(6):
        a = i * 1.1
        m.leaf(f'bit{i}', (math.cos(a) * 1.6, 6.5, math.sin(a) * 1.6), (math.cos(a) * 3.8, 7.6 + .4 * (i % 2), math.sin(a) * 3.8), 1.7, (0, 1, 0), ('@leaf_mother', '@leaf_scorpion', '@leaf_poppy')[i % 3], parts=1)
    p, q = V((.4, 6.2, .2)), V((4.6, 14.4, 2.2))
    m.tube('pestle', [p, p + (q - p) * .25, p + (q - p) * .8, q], lambda t: 1.45 - 1.1 * t + 1.3 * max(0, t - .7), 'stone_light', 7)
    return m


def _bottle(name, says, body, liquid, segs=10, dent=None, squash=1.0, more=None, glass='@glass_wall', label=True, cork='wood', neck=None):
    """body: rows (radius, height) from the lip down; liquid: the lowest rows it fills, a little narrower."""
    def bottle():
        m = Thing(says + ' Pivot 8,8,8. .seeThrough()')
        lathe(m, 'glass', body, glass, segs, dent=dent, squash=squash)
        lid(m, 'foot', (0, body[-1][1] + .02, 0), body[-1][0] * .88, 'glass', (0, -1, 0), segs)
        lathe(m, 'lip', [(body[0][0] + .35, body[0][1] + .3), (body[0][0] + .4, body[0][1] - .5)], 'glass', segs, squash=squash)
        top = body[0][1]
        lathe(m, 'cork', [(body[0][0] * .8, top + 1.7), (body[0][0] * .85, top + .2)], cork, 7, squash=squash)
        lid(m, 'cork_top', (0, top + 1.7, 0), body[0][0] * .72, cork, segs=7)
        if label:
            m.panel('label', (0, label if label is not True else 6.6, -max(r for r, _ in body) * squash - .12), (0, 1, 0), (0, 0, -1), 3.6, 3.6, '@label')
        if more:
            more(m)
        return m

    def drink():
        m = Thing('what is in ' + name + ' (white: tint it), played with the bottle, same pivot. .unshaded()')
        lathe(m, 'drink', [(r * .88, y) for r, y in liquid], '@liquid', segs, dent=dent, squash=squash)
        lid(m, 'top', (0, liquid[0][1], 0), liquid[0][0] * .77, 'white', segs=segs)
        lid(m, 'low', (0, liquid[-1][1] + .1, 0), liquid[-1][0] * .77, 'white', (0, -1, 0), segs)
        return m
    named('bottle_' + name, bottle)
    named('drink_' + name, drink)


def _sting(m):
    tail = through([(0, 14.4, 0), (-1.6, 16.8, .2), (-.4, 19.4, .2), (2.4, 19.2, .1), (3.2, 16.6, 0)], 7)
    m.tube('tail', tail, lambda t: .95 - .3 * t, '@tail_skin', 6, up=(0, 0, 1))
    ball(m, 'bulb', V(tail[-1]) + (.05, -.5, 0), .95, 'poppy', 6, 4)
    m.fang('sting', V(tail[-1]) + (0, -1.0, 0), (-.35, -1, 0), 1.9, .55, '@thorn', (-.5, 0, 0), 2)
    for s in (-1, 1):
        m.slab(f'edge{s}', (s * 4.35, 9.4, 0), (s * 4.6, 3.4, 0), .5, 1.1, (0, 0, -1), 'brass')


def _wrapped(m):
    lathe(m, 'bark', [(4.05, 9.6), (4.35, 7.6), (4.3, 3.0), (3.9, 1.8)], '@bark_iron', 10, dent=lambda r, s: 1 + .05 * math.sin(s * 2.3 + r))
    for i, y in enumerate((8.8, 2.6)):
        m.tube(f'tie{i}', [(4.5 * math.sin(a), y + .2 * math.sin(a * 2), -4.5 * math.cos(a)) for a in np.linspace(0, TAU, 11)], .3, 'thread', 4, ends=False)
    m.leaf('leaf_a', (.4, 12.6, -1.6), (4.4, 15.0, -2.0), 1.9, (0, .3, -1), '@leaf_iron', bend=.5)
    m.leaf('leaf_b', (-.4, 12.6, -1.6), (-3.8, 14.0, -2.6), 1.7, (0, .3, -1), '@leaf_iron', bend=.5)


def _wired(m):
    for s in range(3):
        a = TAU * s / 3 + .52
        pts = [(math.sin(a) * r, y, -math.cos(a) * r) for r, y in ((1.7, 13.0), (1.9, 11.0), (3.6, 7.4), (5.6, 3.0), (5.4, 1.2))]
        m.tube(f'wire{s}', pts, .32, 'steel_dark', 4)
        m.fang(f'spike{s}', (math.sin(a) * 5.5, 2.4, -math.cos(a) * 5.5), (math.sin(a), -.1, -math.cos(a)), 1.6, .6, '@thorn', parts=1)
    m.petals('poppy', (0, 13.4, 0), (0, 1, 0), 2.6, 4, '@petal_poppy', .95, w=3.0, seed=2, parts=1)


def _nested(m):
    rnd = np.random.RandomState(9)
    for i in range(22):
        a = i * 2.4
        r, y = 3.6 + rnd.rand() * 1.0, .5 + (i % 5) * .8
        p = V((math.cos(a) * r, y + rnd.rand() * .5, math.sin(a) * r))
        d = V((-math.sin(a), .15 * (rnd.rand() - .5) * 2, math.cos(a)))
        m.slab(f'twig{i}', p + d * 3.0, p - d * 3.0, .55, .5, (0, 1, 0), 'twig' if i % 3 else 'bark', ext=.1)
    m.leaf('leaf', (3.6, 3.4, -2.0), (6.4, 5.6, -3.4), 2.2, (0, 1, 0), '@leaf_young', bend=.4)
    m.panel('star', (0, 8.8, -3.95), (0, 1, 0), (0, .05, -1), 2.4, 2.4, '@star')


def _green(m):
    m.leaf('sprig_a', (.2, 13.6, -.9), (2.6, 16.2, -1.6), 1.9, (0, .4, -1), '@leaf_mother', bend=.4)
    m.leaf('sprig_b', (-.2, 13.6, -.9), (-2.4, 15.6, -1.8), 1.8, (0, .4, -1), '@leaf_mother', bend=.4)
    m.petals('flower', (0, 13.4, -1.5), (0, .3, -1), 1.5, 5, '@petal_mauve', .9, seed=1, parts=1)
    m.tube('tie', [(1.75 * math.sin(a), 12.6, -1.75 * math.cos(a)) for a in np.linspace(0, TAU, 9)], .26, 'thread_light', 4, ends=False)


_bottle('scorpion_poison', 'Scorpion Poison: a flat flask in a brass frame, its stopper a scorpion tail, 20 high.', [(1.3, 13.4), (1.2, 11.4), (3.6, 9.8), (4.6, 7.2), (4.4, 3.2), (3.2, 1.8)], [(4.4, 6.6), (4.4, 3.2), (3.2, 1.9)], squash=.5, more=_sting, cork='brass')
_bottle('healing_agent', 'Healing Agent: a round-bellied flask, a flower tied to its neck, 16 high.', [(1.5, 13.6), (1.35, 10.6), (3.4, 9.6), (4.7, 7.2), (4.9, 5.0), (4.1, 2.8), (2.4, 1.6)], [(4.75, 7.0), (4.9, 5.0), (4.1, 2.8), (2.4, 1.7)], 12, more=_green, label=5.6)
_bottle('bark_agent', 'Bark Agent: a stout bottle wrapped in ironbark, 16 high.', [(1.8, 13.0), (1.7, 11.4), (3.7, 9.8), (4.0, 7.6), (4.0, 3.0), (3.6, 1.6)], [(3.95, 9.0), (4.0, 3.0), (3.6, 1.7)], more=_wrapped, label=False)
_bottle('berserk_agent', 'Berserk Agent: a sharp three-sided bottle held in thorned wire, a poppy for a stopper, 16 high.', [(1.4, 13.0), (1.5, 11.0), (3.4, 7.4), (5.4, 3.0), (5.0, 1.4)], [(3.9, 6.4), (5.4, 3.0), (5.0, 1.5)], 6, dent=lambda r, s: 1 if s % 2 else .78, more=_wired, label=False)
_bottle('nest_tonic', 'Nest Tonic: a bottle like an egg that lies in a small nest, 16 high.', [(1.3, 13.8), (1.2, 12.4), (2.8, 11.0), (3.9, 8.4), (4.2, 5.6), (3.4, 3.0), (1.9, 1.7)], [(3.95, 8.0), (4.2, 5.6), (3.4, 3.0), (1.9, 1.8)], 12, more=_nested, label=False)


# ------------------------------------------------------------------ the sting out of smoke

@model
def sting():
    def build(m, f):
        way = ([(0, 0, 9), (0, 7, 12), (0, 17, 12.5), (0, 27, 10), (0, 32, 4), (0, 31, -2), (0, 26, -3)],
               [(0, 0, 9), (0, 8, 12), (0, 19, 13), (0, 30, 11), (0, 38, 5), (0, 37, -3), (0, 31, -5)],
               [(0, 0, 9), (0, 7, 12), (0, 17, 12.5), (0, 27, 9.6), (0, 30, 3), (0, 25.4, -4.4), (0, 19, -3.4)])[f]
        pts = through(way, 14)
        for i in range(12):                                                                      # rings of ink, each a little smaller
            p, q = V(pts[i]), V(pts[i + 1])
            r = 3.1 - .15 * i
            m.tube(f'ring{i}', [p + (q - p) * .04, p + (q - p) * .5, p + (q - p) * .96], lambda t, r=r: r * (.8 + .3 * math.sin(math.pi * t)), 'ink', 7, up=(1, 0, 0))
            m.tube(f'gap{i}', [p + (q - p) * .9, p + (q - p) * 1.12], r * .62, 'ink_edge', 6, up=(1, 0, 0), ends=False)
        tip, d = V(pts[13]), unit(V(pts[14]) - V(pts[12]))
        ball(m, 'bulb', tip, 3.2, 'ink', 8, 5, .06, 2, 1.1)
        m.fang('sting', tip + d * 2.2, d, 9.0, 2.0, '@thorn_ink', (0, -.8, 1.2), 3)
        for s in (-1, 1):
            m.fang(f'side{s}', tip + d * 1.0 + (s * 2.0, 0, 0), d + (s * .7, 0, 0), 3.2, 1.0, '@thorn_ink', parts=1)
    return frames("a scorpion's tail of ink and smoke behind a body, 38 high, its sting to the front. 0 rising, 1 drawn back, 2 it has struck the throat (19 high). .frames(3).smooth(). Pivot 8,0,8", 3, build)


# ------------------------------------------------------------------ the hedge

def _hedge(m, f, seed, dead=False):
    """3 blocks wide, 3 high, 1 deep. Stems, thorns, leaves, roses: they come one after the other as it grows."""
    g = (.12, .46, .8, 1.0)[f]
    rnd = np.random.RandomState(seed)
    bark, leaf, red = ('root_dark', '@leaf_dead', 'leaf_dead') if dead else ('root_skin', '@leaf_rose', '')
    r = lambda a=0.0, b=1.0: a + (b - a) * rnd.rand()
    stems = []
    for i in range(7):                                                                          # they climb and cross each other
        x0 = -21 + i * 7 + r(-1.5, 1.5)
        x1, x2, x3 = x0 + r(-7, 7), x0 + r(-9, 9), x0 + r(-6, 6)
        zs = [r(-3, 3) for _ in range(4)]
        line = [(x0, -1, zs[0] * .5), (x0 + (x1 - x0) * .6, 11, zs[1] + 2.5 * (-1) ** i), (x1, 23, zs[2] - 2.5 * (-1) ** i), (x2, 36, zs[3]), (x3, 45 + r(-3, 5), zs[1])]
        stems.append((through([[max(-24, min(24, p[0])), p[1], p[2]] for p in line], 7), 1.55 - .2 * (i % 3)))
    for i in range(4):                                                                          # and creepers that go across
        y, s = 9 + i * 9.5 + r(-1, 1), 1 if i % 2 else -1
        stems.append((through([(-24 * s, y - 3, r(-3, 3)), (-9 * s, y + 2.5, r(-5, 5)), (8 * s, y - 1.5, r(-5, 5)), (24 * s, y + 3, r(-3, 3))], 6), .85))
    spots = []
    for i, (pts, w) in enumerate(stems):
        late = 0 if i < 7 else .3
        t = ease(late, .95, g) if i >= 7 else g
        if i >= 7:                                                                              # it goes up with the stems it hangs on
            pts = [p * (1, .06 + .94 * ease(0, 1, g), 1) for p in pts]
        now = grown(pts, max(.02, t))
        m.tube(f'stem{i}', now, lambda q, w=w, t=t: w * (1 - .62 * q) * (.45 + .55 * t), '@' + bark, 4, ends=False, up=(.1, .3, 1))
        m.thorns(f'thorn{i}', now, 2.9 * (.35 + .65 * t), 1.5 * (.4 + .6 * t), 6 if i < 7 else 5, seed=seed + i, r=.8 * w)
        for q in np.linspace(.14, .98, 8 if i < 7 else 6):
            spots.append((V([np.interp(q, np.linspace(0, 1, len(now)), [p[j] for p in now]) for j in range(3)]), q, i))
    for i in range(6):                                                                          # roots that hold on to the ground
        x = -20 + i * 8 + r(-2, 2)
        s = -1 if i % 2 else 1
        k = min(1, .4 + g)
        m.root(f'foot{i}', [(x, 2.2 * k, s * 1.5), (x + r(-1, 1), 1.4 * k, s * 4.5 * k), (x + r(-3, 3), -.5, s * 9.0 * k)], 1.5 * k, .25, '@' + bark, 4, n=2)
    for i, (at, q, stem) in enumerate(spots):                                                   # leaves, a bunch of three at every joint
        l = ease(.25 + .35 * q, .7 + .3 * q, g)
        for j in range(3 if i % 2 else 2):                                                                      # one to each side, one up
            s = (-1, 1, r(-1, 1))[j]
            a = r(0, TAU)
            d = unit((math.cos(a), math.sin(a) * .8 + (.5 if j == 2 else -.1), s * r(.3, .8)))
            size = r(6.8, 9.4) * (.06 + .94 * l) * (.75 if dead else 1)
            curl = r(.05, .16) * size * (2.4 if dead else 1)
            m.leaf(f'leaf{i}{j}', at + d * .6, at + d * size, size * .76, (r(-.35, .35), r(.25, .8), s * (1 if j < 2 else .3)), leaf, bend=curl if not dead else -curl, fold=20 if not dead else 48, parts=1)
    for i in range(5):                                                                          # roses on both sides, the last to come
        at, q, _ = spots[(i * 13 + 5) % len(spots)]
        s = -1 if i % 2 else 1
        b = ease(.55 + .05 * i, 1.0, g)
        c = V((max(-21, min(21, at[0])), max(7 * g, at[1]), s * (4.4 + r(0, 1.6))))
        n = unit((r(-.35, .35), r(.1, .5), s))
        size = r(3.5, 4.6)
        m.rose(f'rose{i}', c, n, size * (.12 + .88 * b), (.95 if i % 3 else .55) * b if not dead else .1, look='@leaf_dead' if dead else '@petal_rose', heart='bark_dark' if dead else 'rose_deep', seed=seed + i, parts=1, sepals=False)


for _name, _seed, _dead in (('hedge_a', 5, False), ('hedge_b', 23, False), ('hedge_dead', 5, True)):
    named(_name, lambda s=_seed, d=_dead: frames('a hedge of thorns and roses' + (', withered' if d else '') + ', 48 wide, 48 high, 16 deep. 0 only just out of the ground .. 3 in bloom. .frames(4).smooth(). Pivot 8,0,8',
                                                  4, lambda m, f: _hedge(m, f, s, d)))
