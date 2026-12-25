"""Paramita of the Chaos Primogenitor: the wilderness that is carried folded, its five kinds, what stands at its edge and hangs in its air, and
what it does by itself. Shelf 'higher'. Pictures: higher_skins.py. The Death Knight and what lies in the old field: summons.py.
"""
import math

import numpy as np

import higher_skins  # noqa: F401
from banshee import EGG, higher
from kit import TAU, Thing, V, ball, ease, frames, grown, lathe, lid, place, through, unit

KINDS = ('wilderness', 'orchard', 'underworld', 'black_lake', 'eyrie')


def tree(m, name, foot, high, seed, look='@root_pale', thick=2.0, lean=(0, 0), forks=3, leaves=None, depth=2):
    """A bare tree: a trunk, branches that branch. leaves(m, name, at, size): what is at their ends."""
    rnd = np.random.RandomState(seed)

    def grow(tag, at, way, long, r, d):
        side = unit(np.cross(way, (rnd.rand() - .5, .2, rnd.rand() - .5)))
        mid, end = at + way * long * .5 + side * long * .12, at + way * long + side * long * .05
        m.root(tag, [at, mid, end], r, r * .55, look, 5)
        if d == 0:
            if leaves:
                leaves(m, tag + 'l', end, long)
            return
        for i in range(forks):
            a = i * TAU / forks + rnd.rand()
            out = V((math.cos(a), 0, math.sin(a)))
            grow(f'{tag}{i}', end if i else mid + (end - mid) * .5, unit(way * (.75 + .3 * rnd.rand()) + out * (.7 + .3 * rnd.rand()) + (0, .12, 0)), long * (.58 + .16 * rnd.rand()), r * .55, d - 1)
    grow(name, V(foot, float), unit((lean[0], 1, lean[1])), high * .5, thick, depth)


# ------------------------------------------------------------------ the sheets it unfolds in

def _pop(m, kind, k):
    """What stands up on a sheet, like in a book that folds open. k: which of the two layouts."""
    rnd = np.random.RandomState(20 + k)
    at = [(-4.6 + 1.2 * rnd.rand(), -4.0 - 1.4 * rnd.rand()), (4.4 - rnd.rand(), -10.6 - 1.6 * rnd.rand()), (-1.4 + 2 * rnd.rand(), -13.4)]
    if kind == 'wilderness':
        tree(m, 'tree', (at[k][0], 0, at[k][1]), 5.6, 3 + k, '@root_ash', .42, (0, 0), 2)
        for i in range(4):
            x, z = -6 + 12 * rnd.rand(), -2 - 12 * rnd.rand()
            m.slab(f'spear{i}', (x + rnd.rand() - .5, 3.0 + rnd.rand(), z + rnd.rand() - .5), (x, 0, z), .2, .2, (0, 0, 1), 'twig')
    elif kind == 'orchard':
        for i, (x, z) in enumerate(at[:2]):
            m.root(f'trunk{i}', [(x, -.1, z), (x + .3, 1.6, z), (x, 2.8, z + .2)], .5, .3, '@root_skin', 5)
            for j in range(3):
                m.panel(f'crown{i}{j}', (x, 3.7, z), (0, 1, 0), (math.cos(j * TAU / 6 + .3), 0, math.sin(j * TAU / 6 + .3)), 4.2, 3.6, '@leaf_mass', '@leaf_mass')
    elif kind == 'underworld':
        for i in range(6):
            x, z, h = -6 + 12 * rnd.rand(), -2 - 12 * rnd.rand(), 1.8 + 3 * rnd.rand()
            m.fang(f'stone{i}', (x, -.2, z), (rnd.rand() * .3 - .15, 1, rnd.rand() * .3 - .15), h, 1.1, '@thorn_char', parts=2)
    elif kind == 'black_lake':
        for i, (x, z) in enumerate(at):
            m.panel(f'reed{i}', (x, 1.7, z), (0, 1, 0), (math.sin(i * 2), 0, 1), 4.4, 3.6, '@reeds', '@reeds')
            m.panel(f'pad{i}', (x + 2.4, .16, z + 1), (0, 0, 1), (0, 1, 0), 1.7, 1.7, '@lily')
    else:
        for i in range(5):
            x, z, h = -6 + 12 * rnd.rand(), -2 - 12 * rnd.rand(), 2 + 3.6 * rnd.rand()
            m.fang(f'peak{i}', (x, -.2, z), (0, 1, 0), h, 2.6, '@thorn_stone', parts=2)
        for i, (x, z) in enumerate(at):
            m.panel(f'cloud{i}', (x, 2.0, z), (0, 1, 0), (.2 * i, 0, 1), 6.0, 2.0, '@fog_eyrie', '@fog_eyrie')


def _folds(kind, k):
    def made():
        m = Thing(f'a sheet of folded land ({kind}), 16 wide, 16 long, lying to the front (north) from its hinge at z 0: turn it with .pitch() from -178 (still folded back) to 0. Pivot 8,0,8')
        for i in range(2):                                                                         # it is bent a little, as a sheet is that was folded
            for j in range(2):
                y = .1 + (.34 if (i + j) % 2 else 0)
                m.panel(f's{i}{j}', (-4 + 8 * i, y, -4 - 8 * j), (0, .03 * (-1) ** (i + j), -1), (.03 * (-1) ** i, 1, 0), 8.05, 8.05, (f'@fold_{kind}', .5 - i * .5, .5 - j * .5, 1 - i * .5, 1 - j * .5),
                        ('@fold_back', 1 - i * .5, .5 - j * .5, .5 - i * .5, 1 - j * .5))
        _pop(m, kind, k)
        return m
    made.__name__ = f'fold_{kind}_{"ab"[k]}'
    return higher(made)


for _kind in KINDS:
    for _k in (0, 1):
        _folds(_kind, _k)


@higher
def folded_land():
    m = Thing('a whole land folded up small: a packet of sheets in a band of roots, 9 wide, 4 high. Pivot 8,8,8')
    for i, kind in enumerate(KINDS):
        with m.turned(place((.3 * math.sin(i * 2), 6.4 + .8 * i, .3 * math.cos(i * 3)), y=4 * math.sin(i * 1.7))):
            m.panel(f't{i}', (0, .35, 0), (0, 0, -1), (0, 1, 0), 9, 9, (f'@fold_{kind}', .34, .34, .66, .66), '@fold_back', .6, 'eggshell')
    for a in (0, 1):
        pts = [V((5.0 * math.sin(t), 8.2 + 2.6 * math.cos(t), 0)) for t in np.linspace(0, TAU, 9)]
        m.root(f'band{a}', [p if a else V((p[2], p[1], p[0])) for p in pts], .5, .5, '@root_skin', 4, ends=False)
    m.leaf('l', (0, 10.8, 0), (1.8, 13.0, .6), 1.8, (0, .4, -1), '@leaf_young', parts=1)
    return m


# ------------------------------------------------------------------ its edge: pieces 48 wide, side by side round it, seen from inside (from the north)

def _edge(kind):
    def deco(fn):
        def made():
            m = Thing(f'a piece of the edge of Paramita ({kind}), 48 wide, about 40 high, seen from the north. .seeThrough(). Pivot 8,0,8')
            for i, (y, z, w, h, u) in enumerate(((9, 5, 60, 22, 0), (6.5, 1.5, 54, 15, .37), (15, 8, 60, 34, .7))):
                a, b = u, u + 1
                m.panel(f'fog{i}', (0, y + 1, z), (0, 1, 0), (0, 0, -1), w, h, (f'@fog_{kind}', 0, 0, 1, 1) if i % 2 == 0 else (f'@fog_{kind}', 1, 0, 0, 1), f'@fog_{kind}')
            fn(m, np.random.RandomState(len(kind)))
            return m
        made.__name__ = f'edge_{kind}'
        return higher(made)
    return deco


@_edge('wilderness')
def _(m, rnd):
    tree(m, 'tree', (-13, -1, 2), 40, 5, '@root_ash', 2.3, (.12, 0), 3)
    tree(m, 'small', (17, -1, 4), 22, 8, '@root_ash', 1.4, (-.25, 0), 2)
    for i in range(7):                                                                             # spears nobody has pulled out
        x, a = -20 + 6.4 * i + 2 * rnd.rand(), (rnd.rand() - .5) * .9
        top = V((x + 15 * a, 15 + 5 * rnd.rand(), -2 + 3 * rnd.rand()))
        m.slab(f'spear{i}', top, (x, -1, 0), .55, .55, (0, 0, -1), 'twig')
        m.fang(f'point{i}', top - (0, .3, 0), unit(top - (x, -1, 0)), 3.0, 1.2, '@thorn_iron', parts=1)
    g = [[V((8.5 - 3.4 * u - 2.0 * v, 19 - 14 * v, -1.8 + 1.4 * math.sin(v * 5 + u))) for u in range(4)] for v in np.linspace(0, 1, 4)]
    m.slab('pole', (9.2, 24, -1.2), (6.4, -1, -1.2), .8, .8, (0, 0, -1), 'twig')
    m.flap('banner', g, '@old_banner', back=lambda r, c: ('@old_banner', (c + 1) / 3, r / 3, c / 3, (r + 1) / 3))
    for i in range(4):                                                                             # shields half in the ash
        with m.turned(place((-18 + 12 * i, .4, -4 + 2 * (i % 2)), x=-50 - 20 * rnd.rand(), z=30 * rnd.rand() - 15)):
            lathe(m, f'shield{i}', [(.4, 1.6), (2.4, 1.3), (4.2, 0)], '@old_plate', 8)
    for i in range(6):
        ball(m, f'mound{i}', (-22 + 9 * i, -1.2, 2 * math.sin(i * 2)), 4.6 + 2 * rnd.rand(), 'ash', 8, 4, .15, i, .5)


@_edge('orchard')
def _(m, rnd):
    def crown(m, name, at, size):
        for j in range(2):
            m.panel(f'{name}{j}', at + (0, 1.0, 0), (.1 * j, 1, 0), (math.cos(j * 1.4 + size), .1, -1), 13, 11, '@leaf_mass', '@leaf_mass')
    for i, (x, z, h) in enumerate(((-15, 2, 36), (13, 1, 40))):
        tree(m, f'tree{i}', (x, -1, z), h, 12 + i, '@bark_skin', 3.0, (.1 - .2 * i, 0), 3, crown, 2)
        for k in range(5):
            a = k * TAU / 5
            m.root(f'foot{i}{k}', [(x, 5, z), (x + math.cos(a) * 3.6, 2, z + math.sin(a) * 3), (x + math.cos(a) * 8.5, -.8, z + math.sin(a) * 6)], 1.6, .4, '@bark_skin', 5)
    for i, (x, y, z) in enumerate(((-7, 19, -4), (3, 15, -5), (20, 18, -4), (-21, 14, -3))):         # eggs hang in them
        m.slab(f'string{i}', (x + .6, 34, z + 3), (x, y + 4, z), .4, .4, (0, 0, -1), 'stem_old')
        lathe(m, f'egg{i}', [(r * .4, y + (yy - 14) * .4) for r, yy in EGG[::2]], 'eggshell', 8, cx=x, cz=z)
        for k in range(3):
            a = k * TAU / 3
            m.root(f'net{i}{k}', [(x, y + 5, z), (x + math.cos(a) * 3.2, y + .6, z + math.sin(a) * 3.2), (x, y - 5, z)], .3, .2, '@root_skin', 4)
    for i in range(6):
        m.panel(f'grass{i}', (-20 + 8 * i, 3.0, -3 - 2 * (i % 2)), (0, 1, 0), (.2 * (-1) ** i, 0, -1), 9, 7.5, '@grass_tuft', '@grass_tuft')


@_edge('underworld')
def _(m, rnd):
    for i in range(9):
        x, h = -22 + 5.4 * i + 2 * rnd.rand(), 12 + 26 * rnd.rand() ** 1.5
        z = 3 * rnd.rand()
        rows = [(.5, h), (1.7, h * .72), (2.4, h * .4), (4.4, 2), (5.4, -1)]
        lathe(m, f'pillar{i}', rows, 'char' if i % 3 else 'stone_dark', 7, dent=lambda r, s, i=i: 1 - .25 * math.sin(s * 2.4 + r + i) ** 2, cx=x, cz=z)
    for i in range(5):                                                                             # pale roots hang from where one sees no roof
        x = -19 + 9.4 * i + 3 * rnd.rand()
        m.root(f'hang{i}', [(x + 1, 96, 3), (x - 1, 70, 1), (x + 2, 42, 0), (x - 1, 24 + 4 * rnd.rand(), -1), (x + 1.2, 16 + 6 * rnd.rand(), 0)], 1.1, .16, '@root_pale', 5, n=8)
    for i, x in enumerate((-10, 14)):                                                              # lamps of the dead
        m.slab(f'chain{i}', (x, 96, -2.6), (x, 24.5, -2.6), .5, .4, (0, 0, -1), 'old_iron_dark')
        _lamp(m, f'lamp{i}', V((x, 20, -2.6)))
    m.panel('river', (0, .3, -5), (0, 0, -1), (0, 1, 0), 50, 7, ('@fold_underworld', .02, .3, .98, .5))


def _lamp(m, name, c, k=1.0):
    for i in range(5):
        a = i * TAU / 5
        o = V((math.cos(a), 0, math.sin(a)))
        m.slab(f'{name}bar{i}', c + o * 1.7 * k + (0, 3.4 * k, 0), c + o * 1.9 * k + (0, -2.6 * k, 0), .45 * k, .4 * k, o, 'old_iron_dark')
    lathe(m, name + 'top', [(.4 * k, c[1] + 5.6 * k), (1.2 * k, c[1] + 4.4 * k), (2.6 * k, c[1] + 3.2 * k)], 'old_iron_dark', 6, cx=c[0], cz=c[2])
    lathe(m, name + 'low', [(2.5 * k, c[1] - 2.4 * k), (1.4 * k, c[1] - 3.4 * k), (.3 * k, c[1] - 4.2 * k)], 'old_iron_dark', 6, cx=c[0], cz=c[2])
    ball(m, name + 'soul', c, 1.35 * k, 'cold', 6, 4, tall=1.5)


@_edge('black_lake')
def _(m, rnd):
    for i in range(7):
        m.panel(f'reed{i}', (-21 + 7 * i, 8 + 2 * (i % 2), -2 + 3 * (i % 3)), (.06 * (-1) ** i, 1, 0), (.25 * (-1) ** i, 0, -1), 15, 19, '@reeds', '@reeds')
    tree(m, 'drowned', (12, -3, 0), 30, 15, '@root_pale', 1.7, (-.3, -.1), 2)
    tree(m, 'drowned2', (-16, -3, 2), 20, 17, '@root_pale', 1.2, (.35, -.1), 2)
    for i in range(6):
        m.panel(f'pad{i}', (-20 + 8 * i, .3, -8 + 3 * (i % 2)), (math.sin(i), 0, math.cos(i)), (0, 1, 0), 5.0, 5.0, '@lily')
        if i % 2:
            m.petals(f'bloom{i}', (-20 + 8 * i, .8, -8 + 3 * (i % 2)), (0, 1, 0), 2.4, 6, '@petal_pale', .5, parts=1, seed=i)


@_edge('eyrie')
def _(m, rnd):
    for i in range(6):
        x, h = -21 + 8.2 * i + 2 * rnd.rand(), 14 + 24 * rnd.rand()
        rows = [(1.3, h), (2.6, h * .82), (3.0, h * .5), (5.4, h * .2), (6.8, -2)]
        lathe(m, f'rock{i}', rows, '@stone_folds' if False else 'stone' if i % 2 else 'stone_light', 7, dent=lambda r, s, i=i: 1 - .3 * math.sin(s * 1.9 + r * .7 + i) ** 2, cx=x, cz=2 + 2 * rnd.rand())
        if i in (1, 4):
            _nest(m, f'nest{i}', V((x, h + .6, 3)), 5.0, i)
    for i in range(5):
        m.panel(f'cloud{i}', (-20 + 10 * i, 7 + 6 * (i % 2), -4 - 2 * (i % 2)), (0, 1, 0), (.15 * (-1) ** i, 0, -1), 24, 9, '@fog_eyrie', '@fog_eyrie')


def _nest(m, name, c, r, seed, eggs=3):
    rnd = np.random.RandomState(seed)
    for i in range(22):
        a = i * TAU / 22 * 2.2
        d, t_ = V((math.cos(a), 0, math.sin(a))), V((-math.sin(a), 0, math.cos(a)))
        p = c + d * r * (.72 + .3 * rnd.rand()) + (0, r * (.05 + .34 * (i % 3) / 2), 0)
        way = t_ * .9 + d * (rnd.rand() - .4) * .6 + V((0, (rnd.rand() - .5) * .5, 0))
        m.slab(f'{name}t{i}', p + way * r * .62, p - way * r * .62, .11 * r, .1 * r, (0, 1, 0), ('twig', 'wood', 'bark_dark', 'straw')[i % 4])
    lathe(m, name + 'bowl', [(r * .98, c[1] + r * .34), (r * .8, c[1] - r * .1), (r * .3, c[1] - r * .34)], 'twig', 8, back='straw', cx=c[0], cz=c[2])
    for i in range(eggs):
        a = i * TAU / max(1, eggs) + .4
        ball(m, f'{name}e{i}', c + (math.cos(a) * r * .34, r * .32, math.sin(a) * r * .34), r * .27, 'eggshell', 7, 4, tall=1.3)


# ------------------------------------------------------------------ what hangs in its air

@higher
def raven():
    def build(m, f):
        q = f * TAU / 4
        lift = math.sin(q)
        body = [(0, 8, -4.0), (0, 8.4, -1.6), (0, 8.2, 1.6), (0, 7.8, 5.0)]
        m.tube('body', through(body, 5), lambda t: (1.0, 1.7, 2.0, 1.7, 1.1, .5)[round(t * 5)], 'velvet_black', 6)
        ball(m, 'head', (0, 8.8, -4.6), 1.35, 'velvet_black', 6, 3)
        m.fang('beak', (0, 8.7, -5.6), (0, -.15, -1), 2.4, 1.0, '@thorn_hoof', (0, -.4, 0), 2)
        for s in (-1, 1):
            m.panel(f'eye{s}', (s * 1.2, 9.2, -5.2), (0, 1, 0), (s, .2, -.4), .5, .5, 'lamp_green')
            a, b = 34 * lift, 34 * lift + 26 * math.cos(q)
            r = V((s * .8, 8.8, -1.0))
            d0 = V((s * math.cos(math.radians(a)), math.sin(math.radians(a)), 0))
            d1 = V((s * math.cos(math.radians(b)), math.sin(math.radians(b)), 0))
            for k, (p, d, l, u) in enumerate(((r, d0, 6.0, (0, .42)), (r + d0 * 5.8, d1, 8.4, (.42, 1)))):
                n = unit(V((-d[1] * s, d[0] * s, 0)) * (1 if s > 0 else 1))
                look = ('@raven_wing', u[0], 0, u[1], 1)
                back = ('@raven_wing', u[1], 0, u[0], 1)
                m.panel(f'wing{s}{k}', p + d * l / 2 + (0, 0, 2.6), (0, 0, -1), n if n[1] > 0 else -n, l * 1.04, 7.4, look if s < 0 else back, back if s < 0 else look)
        for i in range(3):
            m.leaf(f'tail{i}', (0, 7.9, 4.4), ((i - 1) * 1.6, 7.4 + .4 * lift, 9.4), 1.5, (0, 1, 0), '@feather_ink', parts=1, fold=6)
    return frames('a raven, 28 across, 14 long, its beak to the north. 0 .. 4 it beats its wings (4 is 0 again). .frames(5).smooth(). Pivot 8,8,8', 5, build)


@higher
def hanging_egg():
    m = Thing('an egg in a net of roots on a long stalk that comes down out of a bough full of leaves, 68 high: hang it by the bough (pivot 8,60,8) and swing it with .roll()')
    c = V((0, 8, 0))
    lathe(m, 'egg', [(r * .62, c[1] + (y - 14) * .62) for r, y in EGG], '@egg_shell', 10)
    lid(m, 'top', (0, c[1] + 7.1, 0), .8, 'eggshell')
    for i in range(5):
        a = i * TAU / 5
        pts = [V((math.cos(a + .5 * t) * 5.0 * math.sin(math.pi * (.06 + .9 * t)) ** .7, 17.4 - 18 * t, math.sin(a + .5 * t) * 5.0 * math.sin(math.pi * (.06 + .9 * t)) ** .7)) for t in np.linspace(0, 1, 7)]
        m.root(f'net{i}', pts, .55, .3, '@root_skin', 4)
        m.leaf(f'leaf{i}', (math.cos(a) * .8, 17.6, math.sin(a) * .8), (math.cos(a) * 5.6, 16.0 + i % 2, math.sin(a) * 5.6), 2.8, (0, 1, 0), '@leaf_young' if i % 2 else '@leaf_rose', bend=1.0, parts=2)
    m.root('stalk', [(0, 17, 0), (1.0, 28, .4), (-.6, 42, -.4), (.2, 60, 0)], .75, 1.1, '@stem_skin', 5, n=8)
    for i in range(3):
        m.leaf(f'up{i}', (0, 26 + 9 * i, 0), ((-1) ** i * 4.6, 24.6 + 9 * i, 1.4), 2.4, (0, 1, 0), '@leaf_rose', bend=.8, parts=2)
    rnd = np.random.RandomState(14)
    for i in range(5):                                                                             # the bough it hangs from: a cloud of leaves
        a = i * TAU / 5
        ball(m, f'mass{i}', (math.cos(a) * 7.5, 63 + 2 * (i % 2), math.sin(a) * 7.5), 6.4, '@leaf_mass', 7, 4, .15, i, .7)
    m.root('bough', [(-15, 62, -6), (-4, 60.6, -1), (6, 61.4, 2), (16, 64, 7)], 1.5, .7, '@bark_skin', 5, n=6)
    for i in range(16):
        a = i * 2.4
        r = 6 + 6 * rnd.rand()
        p = V((math.cos(a) * r, 59.4 + 3 * rnd.rand(), math.sin(a) * r))
        m.leaf(f'ml{i}', p, p + (math.cos(a) * 5, -2.6 - 2 * rnd.rand(), math.sin(a) * 5), 3.6, (0, 1, 0), '@leaf_rose' if i % 3 else '@leaf_young', bend=.8, parts=2)
    return m


@higher
def soul_lamp():
    m = Thing('a lamp of the dead with a cold light in it, 18 high, on a bit of torn chain. Pivot 8,8,8')
    _lamp(m, 'l', V((0, 7, 0)), 1.4)
    for i in range(4):
        m.slab(f'c{i}', (0, 15.0 + 2.0 * i, 0), (.3 * (-1) ** i, 17.4 + 2.0 * i, 0), 1.3, .4, (1, 0, 0) if i % 2 else (0, 0, 1), 'old_iron_dark')
    return m


@higher
def mist_sheet():
    m = Thing('mist over the water, 48 wide, 12 high, from both sides. .seeThrough().unshaded(). Pivot 8,0,8')
    for i, (z, x) in enumerate(((0, 0), (4, 6), (-4, -5))):
        m.panel(f'm{i}', (x, 5.4, z), (0, 1, 0), (.1 * i, 0, -1), 48, 13, '@fog_black_lake', '@fog_black_lake')
    return m


@higher
def water_lily():
    def build(m, f):
        t = (0, .6, 1.0)[f]
        for i in range(3):
            a = i * TAU / 3 + .6
            m.panel(f'pad{i}', (math.cos(a) * 5.4 * (.4 + .6 * t), .15 + .05 * i, math.sin(a) * 5.4 * (.4 + .6 * t)), (math.sin(a), 0, math.cos(a)), (0, 1, 0), 7.6 * (.2 + .8 * t), 7.6 * (.2 + .8 * t), '@lily', '@lily')
        m.petals('out', (0, .5, 0), (0, 1, 0), 5.0 * (.3 + .7 * t), 8, '@petal_pale', .15 + .6 * t, cup=.4, parts=2, seed=1)
        m.petals('in', (0, .7, 0), (0, 1, 0), 3.8 * (.3 + .7 * t), 6, '@petal_pale', .05 + .35 * t, cup=.5, parts=2, seed=2, spin=.4)
        ball(m, 'heart', (0, 1.6 * t + .3, 0), .9, 'cold', 6, 3)
    return frames('a white lily on black water, 18 wide. 0 a bud .. 2 open. .frames(3).smooth(). Pivot 8,0,8', 3, build)


@higher
def wind_nest():
    m = Thing('a nest the wind carries, three eggs in it, grass trailing off it, 20 wide. Pivot 8,8,8')
    _nest(m, 'n', V((0, 7.4, 0)), 8.0, 3)
    for i in range(7):
        a = i * TAU / 7
        root = V((math.cos(a) * 5.6, 6, math.sin(a) * 5.6))
        m.leaf(f'g{i}', root, root + (math.cos(a) * 3 + 3, -7 - 2 * (i % 3), math.sin(a) * 3), 1.0, (math.cos(a), 0, math.sin(a)), '@smoke_wisp_white' if False else '@grass_blade', bend=1.0, parts=2, fold=8)
    for i in range(3):
        a = i * 2.2
        m.leaf(f'f{i}', (math.cos(a) * 6, 9.6, math.sin(a) * 6), (math.cos(a) * 12, 13.6, math.sin(a) * 12), 2.6, (0, 1, 0), '@feather_gray', bend=1.0, parts=2)
    return m


# ------------------------------------------------------------------ what it does by itself

@higher
def egg_small():
    m = Thing('an egg that has come loose, a leaf still on its stalk, 16 high. Pivot 8,8,8')
    lathe(m, 'egg', [(r * .62, 8 + (y - 14) * .62) for r, y in EGG], '@egg_shell', 10)
    lid(m, 'top', (0, 15.1, 0), .8, 'eggshell')
    m.root('stalk', [(0, 14.8, 0), (.4, 17, 0), (1.6, 18.6, 0)], .5, .3, '@stem_skin', 4)
    for s in (-1, 1):
        m.leaf(f'l{s}', (.4, 16.6, 0), (s * 4.4, 17.8, .6), 2.4, (0, 1, 0), '@leaf_young', bend=.8)
    return m


@higher
def egg_burst():
    def build(m, f):
        t = (0, .5, 1.0)[f]
        n = 6
        for i in range(n):
            a = -(i + .5) * TAU / n
            out = V((math.sin(a), 0, -math.cos(a)))
            hinge, ang = out * 2.2 + (0, .3, 0), math.radians(96 * t)
            axis = np.cross((0, 1, 0), out)
            c, s = math.cos(ang), math.sin(ang)
            move = lambda p, hinge=hinge, axis=axis, c=c, s=s: hinge + (p - hinge) * c + np.cross(axis, p - hinge) * s + axis * (axis @ (p - hinge)) * (1 - c)
            grid = [[move(V((math.sin(a - d) * r * .62, 9 + (y - 14) * .62, -math.cos(a - d) * r * .62))) for d in np.array((-.5, 0, .5)) * TAU / n] for r, y in EGG[::2]]
            m.flap(f'p{i}', grid, lambda r, q, i=i: ('@egg_shell', (i * 2 + q) / 12, r / 4, (i * 2 + q + 1) / 12, (r + 1) / 4), back='eggshell_in', flip=True)
        for i in range(8):
            a = i * TAU / 8
            m.leaf(f'g{i}', (math.cos(a) * 1.4, 0, math.sin(a) * 1.4), (math.cos(a) * (2 + 5 * t), .5 + 5 * t, math.sin(a) * (2 + 5 * t)), 1.8, (0, 1, 0), '@leaf_young', bend=.8, parts=2)
    return frames('the small egg falls open where it landed, green under it. 0 shut .. 2 open, 20 wide. .frames(3).smooth(). Pivot 8,0,8', 3, build)


@higher
def weed_grasp():
    def build(m, f):
        t = (.04, .6, 1.0)[f]
        for i in range(7):                                                                         # black weed out of the water, wound round two legs
            a = i * TAU / 7
            pts = [V((math.cos(a + k * .7) * (10 - 1.5 * k if k < 4 else 4.4), -1 + 4.6 * k * (1 if i % 2 else .82), math.sin(a + k * .7) * (10 - 1.5 * k if k < 4 else 4.4))) for k in range(6)]
            line = grown(through(pts, 9), t)
            m.root(f'weed{i}', line, .9, .3, 'ink' if i % 2 else 'stem_old', 4)
            for k in (3, 5, 7):
                o = unit(line[k] * (1, 0, 1))
                m.leaf(f'l{i}{k}', line[k], line[k] + (o * 3.0 + (0, 2.4, 0)) * t, 1.7 * t + .05, (0, 1, 0), '@leaf_ivy' if k == 5 else '@leaf_dead', bend=.6, parts=1)
        for s in (-1, 1):                                                                          # and two pale hands of root
            wrist = V((s * 5.4, 13 * t - 5, -2.6))
            m.root(f'arm{s}', [V((s * 8.5, -5, -5)), (V((s * 8.5, -5, -5)) + wrist) / 2 + (s * 1.6, 0, 0), wrist], 1.4, 1.0, '@root_pale', 5)
            for k in range(4):
                d = V((-s * .8, .3 - .28 * k, .5 + .1 * k))
                m.root(f'fing{s}{k}', [wrist + (0, 1.2 - .8 * k, 0), wrist + d * 2.6 + (0, 1.4 - 1.0 * k, -1.0), wrist + d * 4.8 + (0, .6 - 1.0 * k, 1.0)], .55, .2, '@root_pale', 4)
    return frames('black weed and two pale hands of root rise round somebody and close, 24 wide, 26 high. 0 under water .. 2 they hold. .frames(3).smooth(). Pivot 8,0,8', 3, build)


@higher
def dark_pool():
    m = Thing('black water lying on the ground, 32 wide, light in its ripples. .seeThrough(). Pivot 8,0,8')
    m.panel('p', (0, .1, 0), (0, 0, -1), (0, 1, 0), 32, 32, '@pool')
    return m


@higher
def other_side():
    def build(m, f):
        t = (.05, .6, 1.0)[f]
        for i in range(6):                                                                         # pale roots like hands lift one out of the dark
            a = i * TAU / 6
            c, s = math.cos(a), math.sin(a)
            pts = [V((c * 13, -1, s * 13)), V((c * 11.4, 8, s * 11.4)), V((c * 8.4, 16, s * 8.4)), V((c * 6.6, 21, s * 6.6))]
            line = grown(through(pts, 8), t)
            m.root(f'arm{i}', line, 1.5, .8, '@root_pale', 5)
            tip = line[-1]
            for k in range(4):
                b = a + (k - 1.5) * .42
                d = V((-math.cos(b), 1.1, -math.sin(b)))
                m.root(f'f{i}{k}', [tip, tip + V((math.cos(b) * 1.2, 2.2, math.sin(b) * 1.2)) * t, tip + (V((math.cos(b) * 1.0, 4.4, math.sin(b) * 1.0)) + d * .8) * t], .5, .16, '@root_pale', 4)
    return frames('six arms of pale root come up round somebody and lift, 28 wide, 27 high. 0 .. 2 up. .frames(3).smooth(). Pivot 8,0,8', 3, build)
