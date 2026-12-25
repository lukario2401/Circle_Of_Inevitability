"""The five Mythical Forms (T/PrimogenitorFxForms), the shelf 'forms': models/model_fx/chaos_primogenitor/forms. Painted with forms_plates.py.
All stand with their feet at y 0 round 0, front at -Z, +X is the creature's own left. What belongs to one body has one pivot (8, 0, 8).

What comes apart (@apart) has that as its frame 0: what a frame is, is counted from 1 there.

  4, 3  the Mothers, 8 blocks tall. body frames: 0 leaves in the wind, 1 2 3 sways from side to side, 4 5 blown back in flight. bust: 0 apart, 1 whole.
    mother_body, mother_glow   the whole one: a gown of bark that ends in roots, nests, a cape and a hood of leaves, a veil of leaves, a halo that is
                               a nest; the light behind the veil and in the hollow of her arms
    mother_wing                her left wing (.mirrored(): the right): 0 its feathers fall, 1 folded, 2 half open, 3 up, 4 level, 5 down, 6 drawn up again, 7 = 3
    unfinished_body            her left half; the other is a frame of willow twigs with nothing in it
    unfinished_wing            that side's wing (already the right one): bare twigs, a few feathers. unfinished_drift, unfinished_glow: leaves and
                               lights that hang where the rest of her will be (5 frames, a round)
  2  the Supreme, 16 blocks of pale stone. body frames: 0 a heap of stone, 1 stands, 2 bears the weight, 3 .. 7 = 3 a step with each foot. bust, vault: 0 a heap, 1 whole.
    supreme_body               her skirt and her feet
    supreme_bust               breast, head, what has grown on her; where her middle should be is a hole
    supreme_hollow             the stars in it (.glow().unshaded()), supreme_disc: what turns there
    supreme_arms               0 a heap, 1 hang down, 2 half way, 3 hold the sky, 4 it is heavy
    supreme_vault              what they hold: a piece of the old vault; supreme_heaven: its inside (.glow().unshaded())
  1  the Valley God, an oak of 40 blocks. It stands still: its leaves move, not its wood.
    oak_trunk, oak_roots       the trunk with the face that sleeps in its bark; the roots (3 frames of growing: 0 near, 2 whole)
    oak_boughs                 two raise like arms, five more; what hangs from them
    oak_mass_a, _b, _c         the crown is made of about 26 of these, 4 blocks wide each, scaled and swayed one by one (c: the light top)
    oak_fruit                  the fruit that hangs (4 frames, a swing), oak_lamps: the light in it and the small lights (.unshaded().seeThrough())
    oak_cloud                  a small cloud, 7 blocks
  0  the Chaos Primogenitor, 12 blocks across, its middle and its pivot at 8, 96, 8.
    shell                      pieces of a shell: stars outside, pale and warm inside (.glow()). 0 shut, 1 open, 2 as it breathes, 3 it moves (north), 4 far apart
    shell_cast                 the pieces it lacks: 0 in their places, 1 burst off. Only while it comes
    shell_lines                lines of light and stars between the pieces (the same frames, .unshaded().seeThrough())
    sleeper                    what lies curled up in it: 0 breathes out, 1 in, 2 its wings lift, 3 they are wide and it uncurls
    sleeper_light              the light in the middle of it and the stars on its antlers (the same frames, .unshaded().seeThrough())
  edge_wing, edge_twigs, edge_oak, edge_hand, edge_shell    the little the wearer sees of it, at the edges of their own view: rooted at 8,0,8
"""
import functools
import math

import numpy as np

import forms_plates  # noqa: F401
from kit import TAU, Thing, V, around, ball, facing, frames, lathe, lid, named, place, shelf, through, unit

form = shelf('forms')


def lerp(a, b, t):
    return a + (b - a) * t


def table(t, xs, ys):
    return float(np.interp(t, xs, ys))


def keep(m, fits):
    """Only the pieces that fit (a function of the name and the middle of a piece): how something stays a half."""
    m.elements = [e for e in m.elements if fits(e[0], (V(e[1]) + V(e[2])) / 2 - (8, 0, 8))]


# ------------------------------------------------------------------ how they come apart

def _angles(m):
    return [math.degrees(v) for v in (math.atan2(m[2, 1], m[2, 2]), math.asin(max(-1, min(1, -m[2, 0]))), math.atan2(m[1, 0], m[0, 0]))]


def _turned(angles):
    x, y, z = (math.radians(a) for a in angles)
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    return np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]) @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])


def apart(goes, chunk=3.0, size=.6, tumble=60):
    """Puts one frame more before the others: the same pieces, fallen apart. goes(where, three random numbers) -> where to. What lies within
    'chunk' pixels stays together. Frames count from 1 then; 0 to 1 and it comes together, 1 to 0 and it is undone."""
    def wrap(fn):
        @functools.wraps(fn)
        def made():
            got = fn()
            got = got if isinstance(got, list) else [got]
            first = Thing(got[0].credit)
            for name, a, b, faces, (order, angles, c) in got[0].elements:
                c = V(c, float) - (8, 0, 8)
                cell = np.floor(c / chunk)
                rnd = np.random.RandomState(int(abs(cell @ V((73856093, 19349663, 83492791)))) % 2 ** 31).rand(6)
                mid = (cell + .5) * chunk
                r = _turned((rnd[3:] - .5) * 2 * tumble)
                at = V((8, 0, 8)) + V(goes(mid, rnd[:3]), float) + r @ (c - mid) * size
                half = (V(b, float) - V(a, float)) / 2 * size
                first.elements.append((name, [round(float(v), 3) for v in at - half], [round(float(v), 3) for v in at + half], faces, (order, [round(v, 2) for v in _angles(r @ _turned(angles))], at)))
            return [first] + got
        return made
    return wrap


def leaves_in_wind(p, r):
    """Up and round and out: a whirl of what she was made of."""
    a = math.atan2(p[0], p[2]) + 1.1 + .9 * r[0]
    far = 14 + math.hypot(p[0], p[2]) * 1.5 + 26 * r[1]
    return math.sin(a) * far, p[1] * 1.05 + 6 + 30 * (r[2] - .35), math.cos(a) * far


def moulting(p, r):
    """Feathers that let go, one by one, and sink."""
    return p[0] * 1.12 + 14 * (r[0] - .5), max(4, p[1] - 18 - 46 * r[2]), p[2] + 10 + 24 * r[1]


def heap(p, r):
    """Stone that has come down: a mound of it."""
    a, far = math.atan2(p[0], p[2]) + (r[2] - .5) * 1.6, 8 + 58 * r[0] ** .8
    return math.sin(a) * far, 2 + (22 - .3 * far) * r[1], math.cos(a) * far


# ------------------------------------------------------------------ what they all carry: eggs, nests, hands

def egg(m, name, c, r, normal=(0, 1, 0), spin=0.0, segs=6):
    with m.turned(facing(c, normal, spin)):
        rows = [(.3, 1.26), (.84, .76), (1, -.05), (.74, -.72)] if segs < 8 else [(.2, 1.3), (.6, 1.08), (.88, .66), (1, .1), (.94, -.4), (.66, -.8), (.24, -.98)]
        lathe(m, name, [(r * a, r * b) for a, b in rows], '@egg', segs, lap=1.06)
        m.panel(name + '_t', (0, r * 1.25, 0), (0, 0, -1), (0, 1, 0), r * .56, r * .56, ('@egg', .4, 0, .5, .08))


def nest(m, name, c, normal, r, eggs=2, seed=0, twigs=17, leaves=3, roots=0):
    """A nest of radius r, its rim at c, open along 'normal'."""
    rnd = np.random.RandomState(700 + seed)
    with m.turned(facing(c, normal, seed * 40)):
        lid(m, name + '_bed', (0, -r * .42, 0), r * .82, 'wood_dark', segs=8)
        lathe(m, name + '_bowl', [(r * .98, 0), (r * .92, -r * .34), (r * .55, -r * .68)], '@wicker', 8)
        lid(m, name + '_low', (0, -r * .68, 0), r * .56, 'bark_dark', (0, -1, 0), 8)
        for i in range(twigs):
            k = i / twigs
            a = i * 2.4 + rnd.rand() * .5
            y = -r * .5 + r * .62 * k
            q = r * (.72 + .34 * math.sin(min(1, k * 1.3) * math.pi / 2)) * (.95 + rnd.rand() * .12)
            d, along = V((math.cos(a), 0, math.sin(a))), unit(V((-math.sin(a), (rnd.rand() - .5) * .5, math.cos(a))))
            l = r * (.42 + rnd.rand() * .3)
            m.slab(f'{name}_t{i}', d * q + (0, y, 0) + along * l + d * -.06 * l, d * q + (0, y, 0) - along * l + d * rnd.rand() * .4 * l, r * (.09 + .05 * rnd.rand()), r * .09, (0, 1, 0),
                   ('twig', 'bark', 'straw', 'twig', 'wood_dark')[i % 5])
        for i in range(5):
            a = i * 2.4 + 1
            c_, d = V((math.cos(a) * r * .42, -r * .36, math.sin(a) * r * .42)), V((math.cos(a * 1.7), .1, math.sin(a * 1.7)))
            m.slab(f'{name}_s{i}', c_ + d * r * .5, c_ - d * r * .5, r * .13, r * .05, (0, 1, 0), 'straw')
        for i in range(eggs):
            a, q = i * TAU / max(1, eggs) + seed, r * (.0 if eggs == 1 else .36)
            egg(m, f'{name}_e{i}', (math.cos(a) * q, -r * .1, math.sin(a) * q), r * (.42 if eggs == 1 else .33), (math.cos(a) * .3, 1, math.sin(a) * .3), seed * 50 + i * 130)
        for i in range(leaves):
            a = i * 2.2 + seed
            d = V((math.cos(a), 0, math.sin(a)))
            m.leaf(f'{name}_l{i}', d * r * .95 + (0, -r * .1, 0), d * r * 1.7 + (0, r * (.5 - .5 * (i % 2)), 0), r * .55, (0, 1, 0), '@leaf_chestnut' if i % 3 else '@leaf_autumn', bend=r * .12, parts=2)
        for i in range(roots):                                          # what holds it from below
            a = i * TAU / roots + seed
            d = V((math.cos(a), 0, math.sin(a)))
            m.root(f'{name}_r{i}', through([d * r * .9 + (0, -r * .05, 0), d * r * .86 + (0, -r * .5, 0), d * r * .4 + (0, -r * .95, 0), (0, -r * 1.7, 0)], 3), r * .11, r * .06, '@root_skin', 3, ends=False)


def fingers(m, name, at, way, palm, size, side, look='pale_wood', curl=.5, spread=.3, long=1.0):
    """A long hand: 'way' from the wrist to the fingers, 'palm' where its palm looks, side -1 or 1: where the thumb is."""
    way, palm = unit(way), unit(V(palm, float) - unit(way) * (unit(way) @ V(palm, float)))
    x = np.cross(way, palm) * side
    m.slab(name + '_palm', at + way * size * 2.3, at - way * size * .5, size * 2.1, size * .85, palm, look)
    for i in range(4):
        k = (i - 1.5)
        root = at + way * size * 2.1 + x * k * size * .52
        l = size * (2.3 - .28 * abs(i - 1.35)) * long
        out = unit(way + x * k * spread * .5)
        a = root + unit(out * math.cos(curl * .5) + palm * math.sin(curl * .5)) * l
        b = a + unit(out * math.cos(curl * 1.5) + palm * math.sin(curl * 1.5)) * l * .85
        m.slab(f'{name}_f{i}a', a, root, size * .46, size * .5, palm, look, ext=.05 * size)
        m.slab(f'{name}_f{i}b', b, a, size * .36, size * .4, palm, look, ext=.05 * size)
    t0 = at + way * size * .5 + x * size * 1.0
    t1 = t0 + unit(way * .7 + x * .9 + palm * .35) * size * 1.35
    m.slab(name + '_ta', t1, t0, size * .55, size * .55, palm, look, ext=.06 * size)
    m.slab(name + '_tb', t1 + unit(way + x * .25 + palm * .5) * size * 1.15, t1, size * .42, size * .42, palm, look, ext=.06 * size)


# ------------------------------------------------------------------ the Mothers

class Air:
    """How a gown hangs in a frame."""

    def __init__(self, sway=0.0, wind=0.0, flap=0.0):
        self.sway, self.wind, self.flap = sway, wind, flap


AIRS = [Air(-1), Air(0), Air(1), Air(.35, 1, 0), Air(-.35, 1, 1)]
WAIST, FOLDS = 76.0, 11
GOWN_T, GOWN_R = (0, .1, .3, .55, .8, 1), (8.8, 10.6, 14.6, 20.0, 25.5, 30.5)


def blown(p, t, w):
    """Where the wind takes what hangs from her waist, t from there down."""
    k = max(0.0, t) ** 1.55
    back = w.wind * 40 * k
    return p + V((w.sway * 5.0 * k + w.wind * (2.5 if w.flap else -2.5) * k * math.sin(p[1] * .09), w.wind * 13 * max(0, t) ** 2 + w.wind * 2.4 * k * math.sin(p[0] * .12 + 3.1 * w.flap), back))


def gown(a, t, w, out=0.0):
    """A place on her gown: a in turns (0 front, .25 her right), t 0 waist .. 1 hem."""
    r = table(t, GOWN_T, GOWN_R) * (1 - .22 * w.wind * max(0, t) ** 2)
    k = 1 + (.012 + .055 * t) * math.cos(a * FOLDS * TAU)
    p = around(a, (r + out) * k, (r * .86 + out) * k, WAIST * (1 - t))
    return blown(p, t, w)


def outward(a):
    return V((-math.sin(a * TAU), 0, -math.cos(a * TAU)))


def _gown(m, w):
    rows, segs = 9, FOLDS * 2
    grid = [[gown(s / segs, r / rows, w) for s in range(segs)] for r in range(rows + 1)]
    m.skin('gown', grid, '@bark_robe', lap=1.06, back=lambda r, c: ('@bark_robe_in', (c + 1) / segs, r / rows, c / segs, (r + 1) / rows))
    rnd = np.random.RandomState(501)
    for i in range(15):                                                 # roots come out of its folds and run over the ground
        a = (i + rnd.rand() * .5) / 15
        t0, wind_ = .08 + .5 * rnd.rand(), (rnd.rand() - .5) * .16
        pts = [gown(a + wind_ * (t - t0), t, w, .4 + 1.3 * (t - t0)) for t in np.linspace(t0, .93, 5)]
        d, side = outward(a + wind_), outward(a + wind_ + .25)
        l, bend = 7 + 13 * rnd.rand(), (rnd.rand() - .5) * 12
        base = V(pts[-1])
        if w.wind:
            pts += [base + d * l * .2 + V((0, -5, 7)) + side * bend * .2, base + d * l * .25 + V((0, -7 - l * .3, 13 + l * .5)) + side * bend * .5 * (1 if w.flap else .6)]
        else:
            pts += [V((*(base + d * l * .55 + side * bend * .3),)) * (1, 0, 1) + (0, 1.6, 0), V((*(base + d * l + side * bend),)) * (1, 0, 1) + (0, .5, 0)]
        m.root(f'root{i}', pts, 1.25 + .5 * rnd.rand(), .3, '@root_skin' if i % 3 else '@root_dark', 4, n=7)
    for i in range(16):                                                 # ivy climbs in the folds
        a, t = rnd.rand(), .2 + .65 * rnd.rand()
        p, d = gown(a, t, w, .5), outward(a)
        m.leaf(f'ivy{i}', p, p + d * 1.8 + (2.4 * (rnd.rand() - .5), -4.6, 0), 3.2, d + (0, .4, 0), '@leaf_ivy', bend=.6, parts=1)


def _trunk(m):
    """From her girdle to her neck: branches woven round nothing."""
    rows = [(3.6, 104.5), (4.2, 101.5), (9.5, 99), (13.4, 95), (12.6, 89), (10.2, 82), (9.0, 76), (9.6, 73.5)]
    lathe(m, 'trunk', rows, '@wicker', 14, squash=.72, back=lambda r, c: 'bark_dark', lap=1.05)
    for i in range(4):                                                  # the girdle: roots wound round it
        m.root(f'girdle{i}', [around(k / 10, 9.9 + .5 * math.sin(i * 2), 8.2 + .4 * math.sin(i), 77.4 - i * 1.2 + .9 * math.sin(k * 1.3 + i * 2)) for k in range(11)], .95, .9, '@root_skin', 4, ends=False)


def _cape(m):
    """Leaves laid over her shoulders, row over row."""
    rnd = np.random.RandomState(511)
    rows = ((13, 8.6, 6.4, 101.8, 7.5, 8), (17, 13.6, 9.6, 97.5, 9.5, 9), (19, 16.6, 11.4, 92.0, 11.5, 10), (20, 16.4, 11.8, 86.0, 13.5, 11))
    for r, (n, rx, rz, y, long, wide) in enumerate(reversed(rows)):
        for i in range(n):
            a = (i + .5 * (r % 2) + (rnd.rand() - .5) * .3) / n
            if r < 2 and min(a % 1, 1 - a % 1) < .09:                   # open in front, over the hollow of her arms
                continue
            p, d = around(a, rx, rz, y), outward(a)
            slope = (.18, .22, .4, .8)[r]
            l = long * (.92 + .22 * rnd.rand())
            m.leaf(f'cape{r}_{i}', p + d * .4, p + d * (slope * l + .8) + V((0, -l * (1 - .25 * slope), 0)), wide * .62, d + (0, .35, 0),
                   '@leaf_autumn' if (i * 7 + r * 3) % 4 == 0 else '@leaf_chestnut', bend=1.0, fold=16, parts=2 if r < 2 else 1)


def _hood(m):
    """The cloth over her head, bark like her gown: it lies close at her neck and falls over her shoulders."""
    rows = ((1.2, 123.6, 1.2, .02), (4.6, 122.8, .9, .05), (7.2, 120.4, .6, .10), (8.6, 116.6, .5, .135), (8.9, 112.0, .7, .15), (8.7, 107.6, 1.0, .15), (9.4, 103.4, 1.5, .135), (12.6, 99.6, 1.8, .115), (16.6, 95.6, 1.6, .11), (18.6, 90.4, 2.0, .115), (19.2, 85.0, 2.8, .125))
    n, grid = 20, []
    for r, (rad, y, dz, e) in enumerate(rows):
        k = max(0, r - 5) / 5
        grid.append([V((-math.sin(TAU * q) * rad * (1 + (.012 + .05 * k) * (-1) ** c), y - 1.6 * k * abs(math.cos(c * 1.7)) - (5.5 * abs(math.sin(c * 1.27 + .4)) if r == len(rows) - 1 else 0), -math.cos(TAU * q) * rad * (1.0 - .26 * k) * (1 + (.012 + .05 * k) * (-1) ** c) + dz))
                     for c in range(n) for q in (e + (1 - 2 * e) * c / (n - 1),)])
    look = lambda r, c: ('@bark_robe', c / (n - 1), .6 * r / 10, (c + 1) / (n - 1), .6 * (r + 1) / 10)
    m.flap('hood', grid, look, back='bark_dark', lap=1.05)
    lid(m, 'hood_top', (0, 123.5, 1.2), 1.4, 'bark')
    rnd = np.random.RandomState(521)
    for s in (0, -1):                                                   # its rim round her face: leaves
        for r in range(1, 7):
            p, q = grid[r][s], grid[r + 1][s]
            side = -1 if s == 0 else 1
            for k in range(2):
                c = p + (q - p) * (k / 2 + .1)
                m.leaf(f'rim{s}_{r}{k}', c + (side * -.6, .8, .6), c + V((side * (2.0 + rnd.rand() * 1.4), -2.8 - rnd.rand(), -1.6 - rnd.rand())), 2.8, (side * .5, .5, -.8), '@leaf_chestnut' if (r + k) % 3 else '@leaf_autumn', bend=.5, parts=1)
    for i in range(9):                                                  # a wreath over her brow
        a = (i - 4) / 4 * .115
        p = around(a, 7.6, 7.6, 120.6 - 26 * a * a * 6, 0, .6)
        m.leaf(f'brow{i}', p + (0, .4, .6), p + V((-math.sin(a * TAU) * 1.6 + (i - 4) * .35, 3.0 - .3 * abs(i - 4), -2.0)), 2.5, (0, .5, -1), '@leaf_autumn' if i % 3 == 1 else '@leaf_chestnut', bend=.5, parts=1)
    m.root('brow_twig', [around(k / 40, 8.1, 8.1, 120.2 - 26 * (k / 40) ** 2 * 6, 0, .5) for k in range(-5, 6)], .55, .5, '@root_skin', 4, ends=False)
    for i in range(5):                                                  # roots lie over it like hair
        a = (.24, .36, .5, .64, .76)[i]
        m.root(f'lock{i}', [around(a + .02 * math.sin(k * 1.7 + i), rad * 1.03 + .3, rad * 1.03 * (1 - .26 * max(0, k - 5) / 5) + .3, y, 0, dz) for k, (rad, y, dz, e) in enumerate(rows[1:])], .5, .35, '@root_skin', 4)


def _halo(m, half=False):
    """Behind her head a nest stands like the gold round a saint: twigs laid round, and twigs that go out like rays."""
    rnd, c, r = np.random.RandomState(531), V((0, 113.0, 7.4)), 18.5
    for i in range(40):
        a = i * TAU / 40 + rnd.rand() * .1
        out, along = V((math.cos(a), math.sin(a), 0)), V((-math.sin(a), math.cos(a), 0))
        q = r + (i % 4 - 1.5) * 1.15
        p = c + out * q + (0, 0, (i % 3 - 1) * 1.1)
        l = 4.6 + rnd.rand() * 1.6
        m.slab(f'halo{i}', p + along * l - out * rnd.rand() * 1.0, p - along * l + out * (rnd.rand() - .3) * 1.6, 1.15, 1.0, (0, 0, -1), ('twig', 'bark', 'straw', 'twig', 'wood_dark')[i % 5])
    for i in range(20):
        a = (i + .5) * TAU / 20
        out, along = V((math.cos(a), math.sin(a), 0)), V((-math.sin(a), math.cos(a), 0))
        long = (13, 7, 10, 6)[i % 4] * (.9 + .2 * rnd.rand())
        low = 1 - .55 * max(0, -out[1])                                 # shorter toward the shoulders
        tip = c + out * (r + 2 + long * low) + along * (rnd.rand() - .5) * 2.4
        m.thread(f'ray{i}', [tip, c + out * (r + long * .5 * low) + along * (rnd.rand() - .5) * 1.6, c + out * (r - 1.5)], lambda t: .5 + .7 * t, 'bark' if i % 2 else 'twig')
        if i % 2 == 0:
            for s in (-1, 1):
                b = tip - out * 2.5
                m.leaf(f'rayleaf{i}{s}', b, b + out * 4.6 * low + along * s * 2.6, 2.6, (0, 0, -1), '@leaf_autumn' if i % 4 else '@leaf_chestnut', bend=.4, parts=1)
    for i in range(5):                                                  # five eggs are set in it like stones in a crown
        a = math.radians(90 + (i - 2) * 36)
        out = V((math.cos(a), math.sin(a), 0))
        p = c + out * (r + .2) + (0, 0, -1.6)
        egg(m, f'crown{i}', p, 2.5 if i % 2 else 3.0, out + (0, 0, -.35), i * 60, 9)
        for k in range(3):
            b = i * 2.0 + k * TAU / 3
            m.root(f'hold{i}{k}', [p + V((math.cos(b), math.sin(b), 0)) * 3.6 + (0, 0, 1.6), p + V((math.cos(b), math.sin(b), 0)) * 2.9 + (0, 0, -.6), p + V((math.cos(b + .5), math.sin(b + .5), 0)) * 1.4 + (0, 0, -2.6)], .45, .2, '@root_skin', 4)


def _arm(m, name, sh, el, ha, s):
    """A long arm: a dark branch with living ones wound round it."""
    sh, el, ha = V(sh, float), V(el, float), V(ha, float)
    line = through([sh, lerp(sh, el, .5) + (s * 1.2, .8, .4), el, lerp(el, ha, .5) + (0, -.7, 0), ha], 7)
    m.tube(name + '_arm', line, lambda t: 3.5 - 1.9 * t, '@bark_robe_in', 8, up=(0, .4, 1))
    for i in range(3):
        m.root(f'{name}_v{i}', [p + V((math.cos(i * 2.1 + k * .7) * .9, math.sin(i * 2.1 + k * .7), math.sin(i * 2.1 + k * .7) * .6)) * (3.6 - 1.7 * k / 7) for k, p in enumerate(line)], .7, .3, '@root_skin', 4)


def _sleeve(m, name, sh, el, ha, s, w, drop=25.0):
    """The wide sleeve that hangs from it."""
    sh, el, ha = V(sh, float), V(el, float), V(ha, float)
    n, grid = 9, []
    top = through([sh + (s * 1.0, 2.6, 0), el + (s * 1.6, 2.4, 0), lerp(el, ha, .78) + (0, 2.4, 0)], n - 1)
    for r in range(6):
        q, line_ = r / 5, []
        for c in range(n):
            k = c / (n - 1)
            hang = drop * (.35 + .65 * math.sin(math.pi * min(1, k * .72 + .1))) * q
            p = top[c] + V((s * 1.6 * q * math.sin(c * 1.9), -hang, 1.5 * q * math.cos(c * 1.9)))
            line_.append(blown(p, q * .42, w) if w.wind or w.sway else p)
        grid.append(line_)
    look = lambda r, c: ('@bark_robe', .3 + .3 * c / (n - 1), .28 + .72 * r / 5, .3 + .3 * (c + 1) / (n - 1), .28 + .72 * (r + 1) / 5)
    inner = lambda r, c: ('@bark_robe_in', .3 + .3 * c / (n - 1), .28 + .72 * r / 5, .3 + .3 * (c + 1) / (n - 1), .28 + .72 * (r + 1) / 5)
    m.flap(name + '_out', grid, look, back=inner, flip=s < 0)
    behind = [[p + V((-s * 2.2, 0, 3.6)) * (1 - .3 * r / 5) for p in row] for r, row in enumerate(grid)]
    m.flap(name + '_in', behind, inner, back=look, flip=s < 0)


def _light(m, name, c, size, rays=1.0, normal=(0, 0, -1)):
    """A light that is being born: white, the code tints it."""
    m.stand(name + '_h', '@halo', V(c) + (0, 0, .4), size * 2.4, size * 2.4)
    if rays:
        m.stand(name + '_r', '@rays', V(c) + (0, 0, .2), size * 1.9 * rays, size * 1.9 * rays)
    m.stand(name + '_s', '@star', c, size, size)
    m.panel(name + '_x', c, (0, 1, 0), (1, 0, 0), size * 1.6, size * 1.6, '@halo', '@halo')     # seen from her side


def _nests(m, w, which):
    """Where they sit: (a, t) on her gown, how large, how many eggs."""
    for i in which:
        a, t, r, eggs = ((.90, .30, 7.6, 3), (.66, .58, 8.6, 3), (.13, .56, 7.2, 2), (.38, .33, 6.6, 2), (.94, .74, 6.2, 1))[i]
        d = outward(a)
        p = gown(a, t, w, 2.8)
        nest(m, f'nest{i}', p + (0, 1.5, 0), d * .42 + (0, 1, 0), r, eggs, i, roots=4)


SHOULDER_NEST = V((12.5, 101.5, 1.5))


LEFT, RIGHT = ((12.6, 96.0, -1), (21.5, 82.5, -9), (7.4, 78.6, -22.0)), ((-12.6, 96.0, -1), (-21.5, 83.5, -8), (-6.4, 82.0, -23.0))
CRADLE = V((0, 85.0, -18.4))                                            # the hollow of her arms


@form
@apart(leaves_in_wind)
def mother_bust():
    m = Thing('the Divine Mother from her girdle up, 0 at the ground like her body: woven branches, a cape of leaves, a hood, a nest behind her head like a halo, arms that hold another. 0 apart, 1 whole. .frames(2).smooth(). Pivot 8,0,8')
    _trunk(m)
    _cape(m)
    _hood(m)
    _halo(m)
    nest(m, 'nest_s', SHOULDER_NEST, (.25, 1, 0), 5.4, 2, 7, twigs=14, leaves=2)
    for name, arm, s in (('left', LEFT, 1), ('right', RIGHT, -1)):
        _arm(m, name, *arm, s)
    fingers(m, 'hand_l', V((6.6, 78.2, -22.4)), (-1, .06, -.1), (.05, .9, .45), 2.2, -1, curl=.45)
    fingers(m, 'hand_r', V((-5.6, 81.6, -23.4)), (1, .03, .05), (.1, .4, .9), 2.2, 1, curl=.5)
    nest(m, 'cradle', CRADLE, (0, 1, -.28), 8.6, 0, 3, twigs=24, leaves=5)
    return m


@form
@apart(leaves_in_wind)
def mother_body():
    def build(m, f):
        w = AIRS[f]
        _gown(m, w)
        for i, (x, l) in enumerate(((-1.4, 21), (1.2, 29), (.2, 16))):  # the ends of her girdle
            m.root(f'cord{i}', [gown(-x * .012 * (1 + 3 * k), l / WAIST * k, w, 1.9 + .6 * k) for k in np.linspace(0, 1, 5)], .85, .3, '@root_skin', 4)
        _nests(m, w, range(5))
        _sleeve(m, 'left', *LEFT, 1, w)
        _sleeve(m, 'right', *RIGHT, -1, w)
        for c in range(6):                                              # before her face the veil: strings of thin leaves
            x = (c - 2.5) * 2.25
            for r in range(5):
                y = 120.2 - r * 4.1 - .7 * (c % 2) - .35 * abs(c - 2.5) ** 1.6
                z = -7.4 + .30 * abs(c - 2.5) ** 1.7 - .55 * r * (1 - .14 * abs(c - 2.5)) + w.wind * .5 * r
                p = V((x * (1 + .02 * r) + w.sway * .22 * r, y, z))
                m.leaf(f'veil{c}_{r}', p, p + V((.7 * math.sin(c * 2 + r * 1.3) + w.sway * .3, -6.2, -.6 + w.wind * .8)), 3.0, (.14 * (c - 2.5), .12, -1), '@leaf_veil' if (c * 2 + r) % 3 else '@leaf_young', bend=.5, fold=18, parts=1, back='@leaf_young')
    return frames('the Divine Mother: her gown of bark, its nests, her sleeves and the veil of leaves before her face, 8.3 blocks tall. 0 apart, 1 2 3 sways, 4 5 blown back. .frames(6).smooth(). Pivot 8,0,8', 5, build)


# ------------------------------------------------------------------ her wings

def _sky(elev, sweep):
    """A direction: 0, 0 straight out to her left; elev up, sweep back (degrees)."""
    e, s = math.radians(elev), math.radians(sweep)
    return V((math.cos(e) * math.cos(s), math.sin(e), math.cos(e) * math.sin(s)))


# upper arm, forearm, hand: (elev, sweep); first and last quill, last feather of the arm: (elev, sweep); how the feathers bend
WINGS = [
    ((40, 44), (70, 22), (-66, 24), (-79, 16), (-87, 36), (-96, 52), 1.0),     # 0 folded: its bend stands high over her shoulder
    ((34, 46), (46, 30), (2, 34), (-22, 28), (-76, 34), (-94, 44), .6),        # 1 half open
    ((52, 30), (60, 16), (58, 12), (66, 12), (4, 16), (-62, 34), -1.6),        # 2 up
    ((20, 20), (16, 10), (6, 4), (6, 0), (-58, 6), (-92, 26), .9),             # 3 level, on its way down
    ((-12, 10), (-26, -10), (-34, -22), (-34, -26), (-80, -16), (-100, 14), 1.8),   # 4 down, drawn forward
    ((26, 38), (48, 34), (-20, 40), (-34, 40), (-82, 40), (-98, 40), .4),      # 5 drawn up again, half shut
]
SHOULDER, UPPER, FORE, HAND = V((5.5, 95.0, 7.5)), 19.0, 28.0, 17.0


def _wing(m, f, bare=False):
    up, fo, ha, q0, q1, s1, bend = WINGS[f % 6 if f < 6 else 2]
    a, b, c = SHOULDER, None, None
    b = a + _sky(*up) * UPPER
    c = b + _sky(*fo) * FORE
    d = c + _sky(*ha) * HAND
    bones = through([a, lerp(a, b, .5) + _sky(*up)[[1, 0, 2]] * V((-1, 1, 0)) * 1.2, b, lerp(b, c, .5), c, lerp(c, d, .5), d], 10)
    face = lambda way, along: unit(np.cross(way, along)) if np.cross(way, along)[2] < 0 else -unit(np.cross(way, along))
    rnd = np.random.RandomState(541)

    def feather(name, root, way, along, long, wide, pic, lift, bent, parts=2):
        n = face(way, along)
        m.blade(name, root + n * lift, root + n * lift + way * long, wide, n, pic, bend=bent, parts=parts)

    if bare:
        m.root('bone', bones, 1.3, .35, '@root_skin', 4)
        m.root('bone2', [p + V((.3 * math.sin(i * 2.1), 1.5 * math.cos(i * 1.7), .8 * math.sin(i * 1.3))) for i, p in enumerate(bones)], .8, .3, '@root_dark', 4)
    else:
        m.root('bone', bones, 3.0, 1.2, '@root_skin', 6)
        m.root('bone2', [p + V((.6 * math.sin(i * 2.1), 2.0 * math.cos(i * 1.7), 1.4 * math.sin(i * 1.3))) for i, p in enumerate(bones)], 1.1, .5, '@root_dark', 4)
    along_arm, along_hand = unit(c - b), unit(d - c)
    # quills of the hand
    n = 10
    for i in range(n):
        t = i / (n - 1)
        way = _sky(lerp(q0[0], q1[0], t ** .85), lerp(q0[1], q1[1], t))
        root = lerp(d, c, t)
        long = (50, 57, 60, 60, 57, 53, 49, 45, 42, 40)[i]
        if bare:
            if i in (1, 4, 6):
                feather(f'quill{i}', root + way * long * .28, way, along_hand, long * .62, 6.0, '@feather_long', .1, bend * long * .03)
            else:
                tip = root + way * long * (.6 + .3 * rnd.rand())
                n_ = face(way, along_hand)
                m.root(f'quill{i}', [root, lerp(root, tip, .5) + n_ * bend * 1.4, tip], .62, .2, '@root_skin', 3, n=3, ends=False)
        else:
            feather(f'quill{i}', root - way * 2, way, along_hand, long, 8.4, '@feather_long', -.16 * i, bend * long * .035, 3)
    # feathers of the arm
    n = 11
    for i in range(n):
        t = i / (n - 1)
        way = _sky(lerp(q1[0], s1[0], t), lerp(q1[1], s1[1], t))
        root = lerp(c, b, min(1, t * 1.25)) if t < .8 else lerp(b, a, (t - .8) / .2 * .8)
        long = 39 - 9 * t
        if bare:
            if i in (3, 7):
                feather(f'arm{i}', root + way * 4, way, along_arm, long * .7, 6.4, '@feather_mid', .1, bend * long * .03)
            elif i % 2 == 0:
                tip = root + way * long * (.5 + .4 * rnd.rand())
                m.root(f'arm{i}', [root, lerp(root, tip, .5) + face(way, along_arm) * bend * 1.2, tip], .55, .2, '@root_skin', 3, n=3, ends=False)
        else:
            feather(f'arm{i}', root - way * 2, way, along_arm, long, 9.2, '@feather_long' if i < 7 else '@feather_mid', -1.7 - .16 * i, bend * long * .035)
    # the two rows over them and the scales on her arm, before and behind
    for row, (count, long, wide, pic, lift, off) in enumerate(((13, 24, 8.0, '@feather_mid', .8, 0), (13, 15, 7.2, '@feather_small', 1.7, .5), (12, 9.5, 6.4, '@feather_small', 2.6, .2))):
        for i in range(count):
            t = (i + off) / (count - .5)
            if t < .32:
                root, way0 = lerp(d, c, t / .32), lerp(V(q0, float), V(q1, float), t / .32 * .9)
            elif t < .86:
                root, way0 = lerp(c, b, (t - .32) / .54), lerp(V(q1, float), V(s1, float), (t - .32) / .54 * .85)
            else:
                root, way0 = lerp(b, a, (t - .86) / .14 * .85), V(s1, float)
            way = _sky(*way0)
            along = along_hand if t < .32 else along_arm
            for side in (1, -1):
                if bare:
                    if side == 1 and row == 1 and i in (2, 5, 9):
                        feather(f'scale{row}_{i}{side}', root, way, along, long, wide * .8, pic, .3, .6)
                    continue
                feather(f'scale{row}_{i}{side}', root + unit(root - lerp(a, d, .5)) * .6, way, along, long * (1 if side > 0 else .9), wide, pic, lift * side - (2.4 if side < 0 else 0), .8 * side)
    if bare:
        for i in range(9):
            t = (i + .5) / 9
            p = bones[int(t * 10)]
            m.leaf(f'bud{i}', p, p + V((rnd.rand() - .3, 1.2 * rnd.rand() - .2, rnd.rand() - .5)) * 5 + (0, 1.2, 0), 2.8, (.2, .5, -1), '@leaf_young', bend=.5, parts=1)
    else:
        for i in range(4):                                              # leaves grow at its bend, where bark and feather meet
            m.leaf(f'bud{i}', c + V((0, 1.4, 0)), c + V(((i - 1.5) * 3.0, 6.0 - abs(i - 1.5), -2.0 + i)), 3.6, (0, .4, -1), '@leaf_chestnut' if i % 2 else '@leaf_autumn', bend=.6, parts=1)


@form
@apart(moulting, size=.8, tumble=40)
def mother_wing():
    return frames("the Mother's left wing, chestnut; .mirrored() is the right one. 0 apart, 1 folded, 2 half open, 3 up, 4 level, 5 down, 6 drawn up again, 7 = 3. .frames(8).smooth(). Pivot 8,0,8 like her body", 7, lambda m, f: _wing(m, f))


@form
def mother_glow():
    m = Thing('what shines in her: behind the veil, and in the hollow of her arms. White: tint it. .unshaded().seeThrough(). Pivot 8,0,8')
    _light(m, 'face', V((0, 112.5, -5.4)), 9, 0)
    _light(m, 'arms', CRADLE + (0, 7.0, -.6), 13)
    return m


# ------------------------------------------------------------------ the one who is not finished

def _edge(y, z=0.0):
    """Where she stops: x of the ragged line between what is there and what is not."""
    return 1.4 * math.sin(y * .31 + z * .1) + 2.2 * math.sin(y * .117 + 1) - .8


@form
@apart(leaves_in_wind)
def unfinished_body():
    keys = {}

    def build(m, f):
        w = AIRS[f]
        _gown(m, w)
        for i, (x, l) in enumerate(((-1.4, 21), (1.2, 29))):
            m.root(f'cord{i}', [gown(-x * .012 * (1 + 3 * k), l / WAIST * k, w, 1.9 + .6 * k) for k in np.linspace(0, 1, 5)], .85, .3, '@root_skin', 4)
        _nests(m, w, (0, 1, 4))
        _sleeve(m, 'left', *HOLDS, 1, w, 27)
        if not keys:                                                    # the same pieces in every frame, chosen from her as she stands still
            still = Thing('')
            _gown(still, AIRS[1])
            _nests(still, AIRS[1], (0, 1, 4))
            for e in still.elements:
                c = (V(e[1]) + V(e[2])) / 2 - (8, 0, 8)
                keys[e[0]] = c[0] > _edge(c[1], c[2]) or e[0].startswith('nest')
        keep(m, lambda name, c: keys.get(name, True))
        # the rest of her: ribs and hoops of willow, as a basket is begun
        for i in range(6):
            a = .035 + .083 * i
            m.root(f'rib{i}', [gown(a + .006 * math.sin(t * 9 + i), t, w, .3) for t in np.linspace(0, (1, .86, 1, .72, .97, .9)[i], 7)], 1.0, .4, '@root_skin' if i % 2 else '@root_pale', 4, n=7)
        for r in range(5):
            t = .16 + .19 * r
            a0, a1 = (-.02, .52) if r < 3 else ((.0, .33), (.17, .5))[r - 3]
            m.root(f'hoop{r}', [gown(a, t + .02 * math.sin(a * 23 + r), w, .5) for a in np.linspace(a0, a1, 9)], .7, .4, '@root_pale' if r % 2 else '@root_skin', 4, n=9)
        rnd = np.random.RandomState(551)
        for i in range(16):                                             # it buds already
            a, t = .035 + .083 * rnd.randint(6), .1 + .75 * rnd.rand()
            p, d = gown(a, t, w, .5), outward(a)
            m.leaf(f'bud{i}', p, p + d * 2.4 + V((rnd.rand() - .5, .7 + rnd.rand(), rnd.rand() - .5)) * 3, 2.2, (0, 1, .2), '@leaf_young', bend=.4, parts=1)
    return frames('the Unfinished Mother: her left half as the Divine Mother has it, the right one ribs and hoops of willow round nothing. Frames as mother_body. .frames(6).smooth(). Pivot 8,0,8', 5, build)


HOLDS = ((12.6, 96.0, -1), (24.0, 88.0, -10), (21.0, 85.0, -26.0))      # her left arm: held out, a nest in its hand
REACHES = [(-12.6, 96.0, -1), (-21, 90, -7), (-25, 93, -17), (-21, 101, -25)]   # the other: reaches for something


@form
@apart(leaves_in_wind)
def unfinished_bust():
    m = Thing('the Unfinished Mother from her girdle up: half a hood, half a face, half a halo; the other half is willow twigs. 0 apart, 1 whole. .frames(2).smooth(). Pivot 8,0,8')
    _trunk(m)
    _cape(m)
    _hood(m)
    _halo(m)
    rows = [(2.0, 121.6), (5.4, 119.8), (7.2, 116.6), (7.5, 112.4), (6.8, 108.2), (5.2, 104.6), (3.4, 102.4)]     # half a face, peeled wood
    top, low = rows[0][1], rows[-1][1]
    segs = 16

    def look(r, c):
        k = (c + 8) % 16
        if not 3 <= k <= 12:
            return 'pale_wood'
        return ('@mask_wood', (k - 3) / 10, (top - rows[r][1]) / (top - low), (k - 2) / 10, (top - rows[r + 1][1]) / (top - low))
    grid = [[around(q / segs, r * .93, r, y, 0, -.4) for q in range(segs)] for r, y in rows]
    m.skin('mask', grid, look, back=lambda r, c: 'wood_dark')
    m.slab('nose', (0, 113.6, -7.9), (0, 109.4, -9.0), 1.5, 1.4, (0, .2, -1), 'pale_wood')
    line = lambda y: _edge(y) if y < 100 else .5 + .9 * math.sin(y * .9) + .5 * math.sin(y * 2.3)
    keep(m, lambda name, c: c[0] > line(c[1]) or name.startswith('halo') and (c[0] > -9 and c[1] > 120 or hash_(name) < .12) or name.startswith('ray') and c[0] > -7 and c[1] > 120)
    nest(m, 'nest_s', SHOULDER_NEST, (.25, 1, 0), 5.4, 2, 7, twigs=14, leaves=2)
    _arm(m, 'left', *HOLDS, 1)
    at = V(HOLDS[2])
    fingers(m, 'hand_l', at, (-.2, .1, -1), (0, 1, .1), 2.4, 1, curl=.5, spread=.5)
    nest(m, 'held', at + (-.6, 5.6, -5.4), (0, 1, -.15), 7.0, 3, 5, twigs=18, leaves=3)
    # what will be the rest of her
    m.root('w_arm', REACHES, .8, .45, '@root_skin', 4, n=8)
    m.root('w_arm2', [V(p) + (1.6 * math.sin(i * 2), 2.4 - .4 * i, 1.0) for i, p in enumerate(REACHES)], .55, .3, '@root_pale', 4, n=8)
    for k in range(4):                                                  # hoops where a sleeve will be, and the beginning of a hand
        c, r = through(REACHES, 5)[k + 1], 3.0 + 1.4 * k * (k < 3)
        d = unit(through(REACHES, 5)[k + 1] - through(REACHES, 5)[k])
        x = unit(np.cross(d, (0, 1, 0)))
        y = np.cross(x, d)
        m.root(f'w_cuff{k}', [c + (x * math.cos(b) + y * (math.sin(b) - .5)) * r for b in np.linspace(.4, 5.6 - .5 * k, 8)], .4, .22, '@root_pale' if k % 2 else '@root_skin', 3, ends=False)
    h = V(REACHES[-1])
    for i in range(5):
        way = unit(V(((i - 2) * .32, 1, -.5 - .1 * abs(i - 2))))
        m.root(f'w_finger{i}', [h, h + way * 4.0 + (0, 0, -.4), h + way * (7.2 - .7 * abs(i - 2)) + (0, -.4, .9)], .5, .2, '@root_skin', 3)
    for i, a in enumerate((.10, .20, .32, .44)):                        # the line of her hood
        pts = [around(a, r, r, y, 0, z) for r, y, z in ((1.2, 123.6, 1), (6.4, 121.4, .6), (8.8, 114, .6), (8.8, 106, 1.1), (12, 100, 1.6), (17, 95, 1.6), (18.6, 88, 2.4))]
        m.root(f'w_hood{i}', pts[:7 - (i % 2)], .62, .3, '@root_pale' if i % 2 else '@root_skin', 4, n=8)
    for i, (y, r) in enumerate(((118.6, 7.8), (110.4, 9.0), (101.6, 10.8), (92.6, 17.8), (80.0, 10.6))):
        m.root(f'w_hoop{i}', [around(a, r, r * (.98 if i < 3 else .74), y + .6 * math.sin(a * 30 + i), 0, .8) for a in np.linspace(.04, .5, 7)], .45, .28, '@root_skin' if i % 2 else '@root_pale', 4)
    c = V((0, 113.0, 7.4))
    m.root('w_halo', [c + V((-math.sin(b), math.cos(b), 0)) * 18.5 for b in np.linspace(.4, 1.9, 8)], .6, .2, '@root_skin', 4)
    m.root('w_halo2', [c + V((-math.sin(b), math.cos(b), .06)) * 20.2 for b in np.linspace(.2, 1.25, 6)], .5, .2, '@root_pale', 4)
    rnd = np.random.RandomState(561)
    for i in range(18):
        a, k = .04 + .44 * rnd.rand(), rnd.rand()
        y = lerp(86, 122, k)
        p = around(a, *(table(y, (80, 92, 101, 110, 118, 123), (10.6, 17.8, 10.8, 9, 7.8, 2)),) * 2, y, 0, .8)
        m.leaf(f'w_bud{i}', p, p + outward(a) * 2.2 + V((rnd.rand() - .5, .8 + rnd.rand(), rnd.rand() - .5)) * 3, 2.2, (0, 1, .2), '@leaf_young', bend=.4, parts=1)
    return m


def hash_(name):
    return (sum((i + 3) * ord(c) for i, c in enumerate(name)) * 37 % 101) / 101


@form
@apart(moulting, size=.8, tumble=40)
def unfinished_wing():
    return frames('her wing that is not finished: bare twigs, a few feathers, buds. Made for the left: .mirrored() puts it on her right. Frames as mother_wing. .frames(8).smooth(). Pivot 8,0,8', 7, lambda m, f: _wing(m, f, True))


def _missing(rnd):
    """A place somewhere on what is not there yet, and which way is out."""
    k = rnd.rand()
    if k < .5:
        a, t = .04 + .44 * rnd.rand(), rnd.rand() ** .8
        return gown(a, t, AIRS[1], 1.5 + 3 * rnd.rand()), outward(a)
    if k < .72:
        a, y = .04 + .44 * rnd.rand(), 84 + 38 * rnd.rand()
        r = table(y, (80, 92, 101, 110, 118, 123), (12, 19, 12.5, 10.6, 9.4, 4)) + 1.5 * rnd.rand()
        return around(a, r, r * .85, y), outward(a)
    if k < .84:
        p = through(REACHES, 8)[rnd.randint(9)]
        return p + V((rnd.rand() - .5, rnd.rand() - .8, rnd.rand() - .5)) * 9, unit(V((-1, .3, -1)))
    b = .5 + 1.5 * rnd.rand()
    return V((0, 113.0, 7.4)) + V((-math.sin(b), math.cos(b), 0)) * (17 + 5 * rnd.rand()), V((-math.sin(b), math.cos(b), -.4))


def _hanging(m, f, count, seed, draw):
    """Things that hang in the air round their places; after 4 frames each is where it was."""
    rnd = np.random.RandomState(seed)
    for i in range(count):
        p, d = _missing(rnd)
        q, s, far = rnd.rand() * TAU, 1 if rnd.rand() < .5 else -1, 1.2 + 1.8 * rnd.rand()
        a = q + s * f * TAU / 4
        draw(i, p + V((math.cos(a), .8 * math.sin(a + q), math.sin(a))) * far, d, a, rnd)


@form
def unfinished_drift():
    def build(m, f):
        def one(i, p, d, a, rnd):
            l, up = 4.2 + 2.4 * rnd.rand(), V((rnd.rand() - .5, rnd.rand() - .2, rnd.rand() - .5))
            way = unit(V((math.cos(a) * .5, 0, math.sin(a) * .5)) + up + np.cross(d, (0, 1, 0)) * .8)
            m.leaf(f'leaf{i}', p - way * l / 2, p + way * l / 2, l * .5, unit(d + V((0, .5, 0)) + V((math.sin(a), .3, math.cos(a))) * .5), ('@leaf_chestnut', '@leaf_autumn', '@leaf_young')[i % 3], bend=.7, parts=1)
        _hanging(m, f, 54, 571, one)
    return frames('leaves that hang where the rest of her will be, and go slowly round their places. 0 .. 4 = 0. .frames(5).smooth(). Pivot 8,0,8', 5, build)


@form
def unfinished_glow():
    def build(m, f):
        def one(i, p, d, a, rnd):
            if i % 3 == 0:
                l = 5.5 + 3 * rnd.rand()
                way = unit(V((rnd.rand() - .5, 1.2, rnd.rand() - .5)))
                m.panel(f'leaf{i}', p, way, d, l * .5, l, '@glow_leaf', '@glow_leaf')
            else:
                k = 1.6 + 1.8 * rnd.rand()
                m.panel(f'star{i}', p, (0, 1, 0), (0, 0, -1), k, k, '@star', '@star')
                m.panel(f'side{i}', p, (0, 1, 0), (1, 0, 0), k, k, '@star', '@star')
        _hanging(m, f, 40, 581, one)
        _light(m, 'head', V((-3.4, 112.0, -.6)), 7, .8)                 # where the other half of her face will be
        _light(m, 'hand', V(REACHES[-1]) + (-.5, 5.0, -3.4), 6)
    return frames('lights and leaves of light in the outline of what will be. White: tint it. 0 .. 4 = 0. .frames(5).smooth().unshaded().seeThrough(). Pivot 8,0,8', 5, build)


# ------------------------------------------------------------------ the Supreme

class Step:
    """How far her left and her right foot are out in front (-1 .. 1), how high they are, how much she bears."""

    def __init__(self, left=0.0, right=.35, up_l=0.0, up_r=0.0, bears=0.0, turn=0.0):
        self.foot, self.up, self.bears, self.turn = {1: left, -1: right}, {1: up_l, -1: up_r}, bears, turn


STEPS = [Step(), Step(bears=1), Step(1, -1, turn=-1), Step(-.1, .1, up_r=1), Step(-1, 1, turn=1), Step(.1, -.1, up_l=1)]
BELT, PLEATS = 118.0, 13
SKIRT_T, SKIRT_X = (0, .08, .3, .6, .85, 1), (15.6, 18.4, 22.0, 26.0, 29.5, 33.5)


def _skirt(a, t, w, out=0.0):
    """A place on her skirt; the leg that goes ahead presses the cloth forward."""
    x = table(t, SKIRT_T, SKIRT_X)
    k = 1 + (.02 + .045 * t) * math.cos(a * PLEATS * TAU)
    p = around(a, (x + out) * k, (x * .74 + out) * k, BELT - (BELT - 3.0) * t)
    for s in (1, -1):
        ahead = w.foot[s]
        front = math.exp(-((p[0] - s * 10) / 9.5) ** 2) * (1 if (p[2] < 0) == (ahead > 0) else .25)
        p = p + V((0, 0, -11.5 * ahead * front * math.sin(min(1.0, t * 1.15) * math.pi / 2)))
        if t > .75:
            p = p + (0, w.up[s] * front * 4.0 * (t - .75), 0)
    return p + (0, w.bears * -.9 * (1 - t), 0)


def _lump(m, name, c, n, r, look='moss_deep', seed=0, flat=.5):
    with m.turned(facing(c, n, seed * 47)):
        ball(m, name, (0, 0, 0), r, look, 6, 3, .3, seed, flat)


@form
@apart(heap, chunk=9, size=.95, tumble=80)
def supreme_body():
    def build(m, f):
        w = STEPS[f if f < 6 else 2]
        rows, segs = 9, PLEATS * 2
        grid = [[_skirt(s / segs, r / rows, w) for s in range(segs)] for r in range(rows + 1)]
        for s in range(segs):                                           # a hem of deep scallops
            grid[rows][s] = grid[rows][s] + (0, 2.2 * (s % 2) + 1.2 * math.sin(s * 1.7), 0)
        m.skin('skirt', grid, '@peplos', lap=1.05)
        m.skin('inside', [[p * (.93, 1, .93) for p in row] for row in grid[5:]], 'marble_dark', back='marble_dark')
        lathe(m, 'under', [(20, 13), (24, 2)], 'marble_dark', 12, squash=.74)
        lid(m, 'soles', (0, 9, 0), 22, 'marble_dark', (0, -1, 0), 12)
        # the fold that is laid over the girdle: shorter, its hem in zigzag
        over = [[_skirt(s / segs, t, w, 1.4 + 2.4 * t) + (0, 0 if t < .3 else (3.4 if s % 2 else -1.5) + 3.0 * math.cos(s / segs * TAU * 2), 0) for s in range(segs)] for t in (-.02, .1, .22, .34)]
        m.skin('over', over, lambda r, c: ('@peplos', c / segs, .06 + .1 * r, (c + 1) / segs, .16 + .1 * r), lap=1.05, back='marble_dark')
        for s in (1, -1):
            z, y = -15.5 - 11.0 * w.foot[s], 2.2 + 3.6 * w.up[s]
            m.slab(f'foot{s}', (s * 10.4, y, z - 6), (s * 9.6, y + .8, z + 9), 9.0, 4.6, (0, 1, .1), 'marble')
            for i in range(5):
                x = s * (10.4 + (i - 2) * 2.0)
                l = (4.6, 5.2, 4.6, 4.0, 3.2)[i]
                m.slab(f'toe{s}{i}', (x, y - .9, z - 6 - l), (x, y - .2, z - 4.5), 1.75, 2.6 - .2 * i, (0, 1, 0), 'marble')
            for i in range(2):                                          # a root for a sandal strap
                m.root(f'strap{s}{i}', [(s * 15.2, y - 1.6, z + 1 - 4 * i), (s * 13.0, y + 2.4, z - 1 - 3 * i), (s * 9.8, y + 3.2, z - 1 - 4.5 * i), (s * 6.4, y + 1.8, z - 2 - 2 * i), (s * 5.4, y - 1.6, z - 3 * i)], .8, .6, '@root_skin', 4)
        rnd = np.random.RandomState(701)
        for i in range(20):                                             # moss sits in the folds, thicker below
            a, t = rnd.rand(), 1 - .62 * rnd.rand() ** 1.6
            p = _skirt(a, t, w, .3)
            _lump(m, f'moss{i}', p, outward(a) + (0, .5, 0), 2.2 + 2.8 * rnd.rand(), 'moss_deep' if i % 4 else 'moss', i, .42)
        for k, (a0, a1, top, seed) in enumerate(((.86, .70, .12, 1), (.10, .22, .42, 2), (.44, .60, .02, 3))):        # ivy climbs her
            line = [_skirt(lerp(a0, a1, t) + .02 * math.sin(t * 9 + seed), 1 - (1 - top) * t, w, 1.2) for t in np.linspace(0, 1, 9)]
            m.root(f'vine{k}', line, 1.3, .5, '@root_skin', 4)
            for i in range(13):
                t = (i + .5) / 13
                p = V(line[int(t * 8)]) + (V(line[int(t * 8) + 1]) - V(line[int(t * 8)])) * (t * 8 % 1)
                d = outward(lerp(a0, a1, t))
                side = np.cross(d, (0, 1, 0)) * (-1) ** i
                m.leaf(f'ivy{k}_{i}', p + d * .6, p + d * 2.4 + side * 4.0 + (0, 1.0 - 3.6 * (i % 3 == 0), 0), 5.0, d + (0, .4, 0), '@leaf_ivy', bend=.8, parts=1)
        for i in range(9):                                              # roots under her hem: she has stood somewhere for a long time
            a = (i + .5) / 9 + .03 * rnd.rand()
            d, side = outward(a), outward(a + .25)
            p = _skirt(a, .96, w, -1)
            m.root(f'root{i}', [p + (0, 6, 0), p + d * 3 + (0, -.5, 0), V((*(p + d * 9 + side * (rnd.rand() - .5) * 8),)) * (1, 0, 1) + (0, .8, 0), V((*(p + d * (13 + 8 * rnd.rand()) + side * (rnd.rand() - .5) * 16),)) * (1, 0, 1) + (0, .4, 0)], 1.6, .4, '@root_skin' if i % 2 else '@root_dark', 4, n=5)
    return frames('the Supreme: her skirt and her feet, stone. 0 a heap, 1 stands, 2 bears, 3 .. 7 walks. .frames(8).smooth(). Pivot 8,0,8', 7, build)


TORSO = [(26.0, 170, .50), (26.6, 166, .56), (24.4, 161, .62), (22.4, 155.5, .66), (20.6, 150, .68), (19.0, 144.5, .70), (17.6, 139, .72), (16.6, 133.5, .74), (16.0, 128, .76), (15.8, 122.5, .78), (16.2, 117, .78)]
HOLLOW, WIDE, TALL = V((0, 143.0, 0)), 12.6, 18.5                       # the hole: its middle, half its width and height


def _torso(a, y, out=0.0):
    ys = [r[1] for r in TORSO][::-1]
    x, q = table(y, ys, [r[0] for r in TORSO][::-1]), table(y, ys, [r[2] for r in TORSO][::-1])
    return around(a, x + out, x * q + out, y)


def _rim(b, side, k=1.0, out=0.0, ragged=True):
    """A place on the edge of the hole, b in turns round it; side -1 in front, 1 behind."""
    wild = 1 + ((.1 * math.sin(b * TAU * 5 + side) + .07 * math.sin(b * TAU * 11 + 2)) if ragged else 0)
    x, y = math.sin(b * TAU) * WIDE * k * wild, HOLLOW[1] + math.cos(b * TAU) * TALL * k * wild
    ys = [r[1] for r in TORSO][::-1]
    rx, q = table(y, ys, [r[0] for r in TORSO][::-1]), table(y, ys, [r[2] for r in TORSO][::-1])
    return V((x, y, side * ((rx + out) * q * math.sqrt(max(0, 1 - (x / (rx + out)) ** 2)))))


@form
@apart(heap, chunk=8, size=.95, tumble=80)
def supreme_bust():
    m = Thing('the Supreme from her girdle up without her arms: a hole goes through where her middle should be. 0 a heap, 1 whole. .frames(2).smooth(). Pivot 8,0,8')
    segs, rows = 28, len(TORSO) - 1
    grid = [[around(s / segs, x * (1 + .022 * (-1) ** s), x * q * (1 + .022 * (-1) ** s), y) for s in range(segs)] for x, y, q in TORSO]
    skip = []
    for r in range(rows):
        for c in range(segs):
            mid = (grid[r][c] + grid[r + 1][(c + 1) % segs]) / 2
            if (mid[0] / WIDE) ** 2 + ((mid[1] - HOLLOW[1]) / TALL) ** 2 < .94:
                skip.append((r, c))
    m.skin('torso', grid, '@peplos_top', skip=skip, lap=1.05, back='marble_dark')
    for side in (-1, 1):                                                # its edge: broken stone, thick, that leans inward
        n = 22
        ring = [[_rim(b / n * -side, side, *k) for b in range(n)] for k in ((1.13, 1.0), (.95, 1.3), (.84, -3.2))]
        m.skin(f'rim{side}', ring, '@marble_broken', lap=1.08, back='marble_dark')
        rnd = np.random.RandomState(711 + side)
        for i in range(9):                                              # splinters that still hang on it
            b = (i + rnd.rand() * .6) / 9
            p, q = _rim(b, side, 1.02, .6), _rim(b + .02, side, .62 + .2 * rnd.rand(), -1.0)
            m.slab(f'splinter{side}{i}', q, p, 1.6 + 1.6 * rnd.rand(), 1.8, (0, 0, side), 'marble')
        for i in range(3):                                              # and some that do not touch it any more
            b = rnd.rand()
            p = _rim(b, side, .55 + .2 * rnd.rand(), 1.5)
            _lump(m, f'chip{side}{i}', p, (rnd.rand() - .5, 1, rnd.rand() - .5), 1.0 + .9 * rnd.rand(), 'marble', i + 20, .8)
    lathe(m, 'shoulders', [(8.4, 175.5), (16.0, 173.8), (25.0, 171.0), (27.2, 167)], ('@peplos_top'), 20, squash=.56, lap=1.06)
    for s in (-1, 1):                                                   # the cloth is pinned on her shoulders
        with m.turned(place((s * 17.5, 173.6, -3.0), x=-30, z=-s * 14)):
            lathe(m, f'pin{s}', [(1.0, 2.4), (2.6, 2.0), (3.2, .8), (3.4, -1)], 'marble_dark', 8)
            ball(m, f'pin_egg{s}', (0, 2.4, 0), 1.5, '@egg', 6, 3, tall=1.2)
    lathe(m, 'neck', [(6.0, 181.5), (6.2, 177), (7.6, 173.0)], '@marble_arm', 10, squash=.92)
    # her head, bowed a little under what she holds
    with m.turned(place((0, 0, 0), x=-7, about=(0, 180, 0))):
        rows_ = [(3.4, 206.6), (7.4, 204.6), (9.6, 200.6), (10.0, 195.4), (9.4, 189.6), (7.4, 184.4), (5.0, 181.2), (3.0, 179.8)]
        top, low, n = rows_[0][1], rows_[-1][1], 18

        def look(r, c):
            k = (c + 9) % 18
            if not 4 <= k <= 13:
                return 'marble'
            return ('@marble_face', (k - 4) / 10, (top - rows_[r][1]) / (top - low), (k - 3) / 10, (top - rows_[r + 1][1]) / (top - low))
        m.skin('head', [[around(q / n, r * .9, r, y) for q in range(n)] for r, y in rows_], look)
        m.slab('nose', (0, 196.8, -9.7), (0, 191.4, -11.6), 2.1, 2.2, (0, .2, -1), 'marble')
        m.slab('brow', (3.6, 198.0, -9.3), (-3.6, 198.0, -9.3), 1.2, .8, (0, .2, -1), 'marble')
        # a cloth over her hair, held by a ring of roots; it falls down her back
        veil = []
        for r, (rad, y, dz, e, deep) in enumerate(((2.0, 209.4, 1.4, .03, 1), (8.0, 208.0, .8, .06, 1), (11.0, 203.6, .6, .13, 1), (11.8, 197.6, 1.4, .165, 1), (11.6, 191.0, 2.4, .185, 1), (12.0, 184.0, 3.4, .195, .95), (14.0, 177.6, 3.6, .20, .8), (18.4, 171.0, 3.0, .205, .72), (20.0, 162.0, 3.4, .215, .7), (19.6, 152.0, 4.0, .23, .72))):
            k = max(0, r - 4) / 5
            veil.append([V((-math.sin(TAU * q) * rad * (1 + (.015 + .04 * k) * (-1) ** c), y - 1.4 * k * (c % 2), -math.cos(TAU * q) * rad * deep * (1 + (.015 + .04 * k) * (-1) ** c) + dz)) for c in range(18) for q in (e + (1 - 2 * e) * c / 17,)])
        m.flap('veil', veil, '@marble_veil', back='marble_dark', lap=1.06)
        lid(m, 'veil_top', (0, 209.3, 1.4), 2.2, 'marble')
        for k in range(3):
            m.root(f'crown{k}', [around(b / 12, 11.4 + .5 * math.sin(b * 2.1 + k * 2), 11.4 + .5 * math.sin(b * 2.1 + k * 2), 203.6 + k * .9 + .9 * math.sin(b * 1.9 + k * 2), 0, .6) for b in range(13)], 1.0, .9, '@root_skin' if k % 2 else '@root_dark', 4, ends=False)
        for i in range(12):
            a = i / 12 + .02
            p, d = around(a, 12, 12, 204.8, 0, .6), outward(a)
            m.leaf(f'crownleaf{i}', p, p + d * 3.4 + (0, 4.2, 0), 3.6, (0, 1, 0), '@leaf_chestnut' if i % 3 else '@leaf_autumn', bend=.8, parts=1)
    # what has made its home on her
    nest(m, 'nest', V((20.5, 176.5, 1.5)), (.2, 1, 0), 7.0, 3, 11, twigs=16, leaves=3)
    rnd = np.random.RandomState(721)
    for i, (x, y, z, r) in enumerate(((-21, 173.5, 1, 5.4), (-15, 175.0, -4, 3.6), (-25, 168.6, -3, 3.4), (14.5, 173.6, 6, 4.2), (24, 166, 6, 4.0), (-9, 172.8, 7, 3.6), (4, 209.2, 3, 4.6), (-4, 207.8, 6, 3.6))):
        _lump(m, f'moss{i}', (x, y, z), (x * .01, 1, 0), r, 'moss_deep' if i % 3 else 'moss', i, .42)
    t0 = V((-18.5, 175.0, 2.0))                                         # a young tree on her right shoulder
    trunk = through([t0, t0 + (-1.4, 6, .5), t0 + (.6, 12, 0), t0 + (-.8, 18, .8)], 5)
    m.root('tree', trunk, 1.4, .5, '@root_skin', 5)
    for i in range(9):
        a, k = i * 2.4, 2 + i % 4
        p = V(trunk[k])
        q = p + V((math.cos(a) * 5.5, 3.6, math.sin(a) * 5.5))
        m.root(f'branch{i}', [p, (p + q) / 2 + (0, .8, 0), q], .55, .25, '@root_skin', 3)
        for j in range(2):
            b = a + (j - .5) * 1.6
            m.leaf(f'treeleaf{i}{j}', q, q + V((math.cos(b) * 4.0, .6 + j, math.sin(b) * 4.0)), 3.4, (0, 1, 0), '@leaf_chestnut' if (i + j) % 3 else '@leaf_young', bend=.7, parts=1)
    for i in range(14):                                                 # ivy round the hole
        b, side = i / 14 + rnd.rand() * .05, -1 if i % 3 else 1
        p = _rim(b, side, 1.2, 1.0)
        m.leaf(f'ivy{i}', p, p + V((math.sin(b * TAU) * 2.5 + 2 * (rnd.rand() - .5), math.cos(b * TAU) * 2.0 - 2.2, side * 1.2)), 4.4, (0, .3, side), '@leaf_ivy', bend=.6, parts=1)
    return m


@form
def supreme_hollow():
    m = Thing('the stars where her middle should be: two bowls back to back, seen through the hole in front and behind. .glow().unshaded(). Pivot 8,0,8')
    cols, rows = 9, 12
    for side in (-1, 1):
        grid = []
        for r in range(rows + 1):
            y = 1 - 2 * r / rows
            line = []
            for c in range(cols + 1):
                x = (1 - 2 * c / cols) * math.sqrt(max(.02, 1 - y * y))
                deep = max(0, 1 - x * x - y * y) ** .5
                line.append(V((x * WIDE * 1.1 * -side, HOLLOW[1] + y * TALL * 1.08, side * (10.0 - 9.8 * deep))))
            grid.append(line)
        m.skin(f'bowl{side}', grid, lambda r, c: ('@stars_in', c / cols, r / rows, (c + 1) / cols, (r + 1) / rows), closed=False, lap=1.08, flip=True)
    return m


@form
def supreme_disc():
    m = Thing('a small galaxy, white, 24 wide, and stars before and behind it: it turns in the hollow round its front axis. .unshaded().seeThrough(). Pivot 8,8,8')
    for side in (-1, 1):
        m.panel(f'disc{side}', (0, 8, side * 3.4), (0, 1, 0), (0, 0, side), 21, 21, '@star_disc')
        for i in range(5):
            a = i * 2.4 + side
            k = 1.6 + 1.2 * (i % 3)
            m.panel(f'star{side}{i}', (math.cos(a) * (3 + 1.5 * i), 8 + math.sin(a) * (3 + 1.5 * i), side * (5.0 + i * .8)), (0, 1, 0), (0, 0, side), k, k, '@star')
    return m


ARMS = {  # shoulder, elbow, wrist, way of the hand, way of the palm, by frame
    0: ((24.5, 167.0, 0), (32.0, 141.0, 1.5), (31.0, 117.0, -7.0), (0, -1, -.25), (-1, 0, -.2)),
    1: ((25.0, 168.0, -1), (42.0, 158.0, -9.0), (36.0, 178.0, -20.0), (-.2, 1, -.1), (0, .1, -1)),
    2: ((24.5, 169.5, 0), (42.0, 190.0, -3.0), (36.5, 221.0, -3.0), (.72, .36, -.5), (.46, .88, .05)),
    3: ((25.0, 168.6, 0), (43.6, 188.0, -3.6), (36.5, 218.8, -3.0), (.74, .32, -.5), (.46, .88, .05)),
}


@form
@apart(heap, chunk=9, size=.95, tumble=80)
def supreme_arms():
    def build(m, f):
        for s in (1, -1):
            sh, el, ha, way, palm = (V(p, float) * (s, 1, 1) for p in ARMS[f])
            up = unit(el - sh)
            line = through([sh - up * 1.5, lerp(sh, el, .5) + V((s * .6, .6, 0)), el, lerp(el, ha, .45) + V((s * .8, 0, .4)), ha], 9)
            broken = 6 if s > 0 else -9                                 # her left forearm is broken through; the piece above floats
            m.tube(f'arm{s}', line[:broken + 1] if s > 0 else line, lambda t: 6.4 - (2.0 if s > 0 else 2.9) * t, '@marble_arm', 10, up=(0, .3, 1))
            if s > 0:
                gap = unit(ha - line[6]) * 1.6
                m.tube(f'arm{s}b', [line[6] + gap, line[7] + gap * .6, line[8] + gap * .3, ha], lambda t: 4.4 - .9 * t, '@marble_arm', 10, up=(0, .3, 1))
                with m.turned(facing(line[6] + gap * .5, ha - line[6])):
                    lathe(m, f'gap{s}', [(2.6, 1.6), (2.6, -1.6)], 'light_core', 6)
            n, cap = 12, []                                             # the cloth falls back from her shoulders
            axis = unit(line[3] - line[0])
            x = unit(np.cross(axis, (0, 0, 1)))
            y = np.cross(x, axis)
            for r, (t, k) in enumerate(((-.12, 7.6), (.25, 8.6), (.62, 9.0), (1.0, 9.8))):
                c = lerp(line[0], line[3], t) + (0, -1.4 * t * (f >= 2), 0)
                cap.append([c + (x * math.cos(-TAU * q / n) + y * math.sin(-TAU * q / n)) * k * (1 + .06 * (-1) ** q * (t > 0)) + axis * (1.6 * (q % 2) if r == 3 else 0) for q in range(n)])
            m.skin(f'cap{s}', cap, lambda r, c: ('@peplos', .1 + c * .06, .1 + .12 * r, .16 + c * .06, .22 + .12 * r), lap=1.07, back='marble_dark', flip=bool(np.dot(np.cross(cap[1][1] - cap[1][0], cap[0][0] - cap[1][0]), cap[1][0] - lerp(line[0], line[3], .25)) < 0))
            fingers(m, f'hand{s}', ha, way, palm, 4.1, -s, 'marble', curl=(.35, .4, .22, .3)[f], spread=.34)
            _wound(m, f'vine{s}', line, 4.9 if s < 0 else 5.4, 2.4 if s < 0 else 1.5, s)
    return frames('her arms. 0 a heap, 1 hang down, 2 half way, 3 hold the sky, 4 it is heavy. .frames(5).smooth(). Pivot 8,0,8', 4, build)


def _wound(m, name, line, r, turns, seed):
    """Ivy wound round an arm, with its leaves."""
    pts, n = [], 12
    for i in range(n + 1):
        t = i / n
        k = t * (len(line) - 1)
        j = min(int(k), len(line) - 2)
        c, way = lerp(line[j], line[j + 1], k - j), unit(line[j + 1] - line[j])
        x = unit(np.cross(way, (0, .2, 1)))
        y = np.cross(x, way)
        a = t * turns * TAU + seed
        pts.append(c + (x * math.cos(a) + y * math.sin(a)) * r * (1.12 - .42 * t))
    m.root(name, pts, .8, .4, '@root_skin', 3, ends=False)
    for i in range(1, n):
        p = pts[i]
        d = unit(p - lerp(line[0], line[-1], i / n))
        m.leaf(f'{name}l{i}', p, p + d * 2.4 + V((math.sin(i * 2.3) * 2.6, -2.4, math.cos(i * 1.7) * 2.6)), 3.6, d + (0, .4, 0), '@leaf_ivy', bend=.6, parts=1)


ARCH = V((0, 200.0, 1.0))                                               # the middle of the vault, 52 wide to each side


def _vault(m, inside):
    """A quarter of a hollow ball, open to the front, its edges broken."""
    cols, rows, R = 20, 6, 53.0
    rnd = np.random.RandomState(731)
    rag, foot = rnd.rand(cols + 1), (-14, 190)
    grid = []
    for r in range(rows + 1):
        k = r / rows                                                    # 0 the back .. 1 the open edge
        line = []
        for c in range(cols + 1):
            q = c / cols
            open_ = 80 + 14 * rag[c] - 34 * max(0, abs(q - .5) * 2 - .72) / .28 * (.6 + .4 * rag[c])
            a = math.radians(lerp(4, open_, k ** .92))
            b = math.radians(lerp(*foot, q) + (0 if 0 < c < cols else 0))
            low = 1 + .02 * math.sin(c * 2.1 + r)
            line.append(ARCH + V((math.cos(b) * math.sin(a), math.sin(b) * math.sin(a), math.cos(a))) * (R - (3.6 if inside else 0)) * low)
        grid.append(line)
    return grid, cols, rows


@form
@apart(heap, chunk=12, size=.95, tumble=80)
def supreme_vault():
    m = Thing('a piece of the old vault of the sky, open to the front like the niche of a church: pale blocks outside, broken edges, moss. 0 a heap, 1 whole. .frames(2).smooth(). Pivot 8,0,8')
    out, cols, rows = _vault(m, False)
    into, _, _ = _vault(m, True)
    skip = [(r, c) for r, c in ((1, 4), (2, 4), (2, 15), (4, 0), (5, 0), (5, 1), (5, 19), (3, 11))]
    m.skin('out', out, '@vault_out', closed=False, lap=1.05, skip=skip, flip=False)
    broken = lambda u: ('@marble_broken', u, 0, min(1, u + .12), .3)
    m.skin('edge', [out[rows], into[rows]], lambda r, c: broken((c * .13) % .85), closed=False, lap=1.08, back='marble')
    for c in (0, cols):
        side = [[out[r][c] for r in range(rows + 1)], [into[r][c] for r in range(rows + 1)]]
        m.skin(f'foot{c}', side, lambda r, k: broken((k * .13) % .85), closed=False, lap=1.08, back='marble')
    rnd = np.random.RandomState(741)
    for i, (r, c) in enumerate(skip):                                   # the stones that are missing there hang a little off
        p = (out[r][c] + out[r + 1][c + 1]) / 2
        d = unit(p - ARCH)
        with m.turned(facing(p + d * (5 + 5 * rnd.rand()) + (0, -2, 0), d, rnd.rand() * 60)):
            m.panel(f'loose{i}', (0, 0, 0), (0, 0, -1), (0, 1, 0), 8, 9, ('@vault_out', .3, .2, .4, .4), 'marble_dark', 3.4, 'marble')
    for i in range(9):                                                  # splinters along the edge
        c = 1 + int(i * 2.2)
        p, q = out[rows][c], into[rows][c]
        d = unit(out[rows][c] - out[rows - 1][c])
        m.slab(f'tooth{i}', (p + q) / 2 + d * (2.5 + 4 * rnd.rand()), (p + q) / 2 - d * 2, 4 + 3 * rnd.rand(), 3.2, unit(p - ARCH), 'marble')
    for i in range(16):
        r, c = rnd.randint(1, 6), rnd.randint(4, 17)
        p = lerp(out[r][c], out[r][c + 1], rnd.rand())
        d = unit(p - ARCH)
        if d[1] > .35:
            _lump(m, f'moss{i}', p, d, 4 + 4 * rnd.rand(), 'moss_deep' if i % 3 else 'moss', i, .36)
    for i in range(12):                                                 # what grew there hangs down over the edge
        c = 3 + int(rnd.rand() * 14)
        p = out[rows][c] + unit(out[rows][c] - ARCH) * .6
        l = 7 + 11 * rnd.rand()
        pts = [p + (0, 1, 3), p + (0, .4, -1.4), p + (.8 * math.sin(i), -l * .5, -2.0), p + (1.2 * math.sin(i * 2), -l, -1.6)]
        m.root(f'hang{i}', pts, .55, .25, '@root_skin', 3, ends=False)
        for j in range(3):
            k = V(pts[2]) + (V(pts[3]) - V(pts[2])) * (j / 2.5) if j else V(pts[1]) * .5 + V(pts[2]) * .5
            m.leaf(f'hangleaf{i}{j}', k, k + V((2.6 * (-1) ** j, -2.6, -.8)), 3.4, (0, .3, -1), '@leaf_ivy', bend=.6, parts=1)
    return m


@form
def supreme_heaven():
    m = Thing('the inside of the vault: painted stars that are real. .glow().unshaded(). Pivot 8,0,8')
    into, cols, rows = _vault(m, True)
    m.skin('in', into, lambda r, c: ('@vault_in', (c + 1) / cols, r / rows, c / cols, (r + 1) / rows), closed=False, lap=1.06, flip=True)
    return m


# ------------------------------------------------------------------ the Valley God

TRUNK = [(300, 27), (280, 30), (262, 35), (244, 39.5), (226, 41), (206, 39.5), (186, 37.5), (166, 36), (146, 35), (126, 34.5), (106, 35), (86, 36.5), (68, 39), (52, 42.5), (38, 47), (26, 52), (16, 57), (8, 62), (0, 66), (-10, 68)]
SPURS = [(.03, 13, 1.0), (.125, 17, .8), (.235, 14, 1.1), (.335, 20, .9), (.46, 14, 1.0), (.56, 18, 1.15), (.665, 13, .85), (.775, 21, 1.0), (.885, 15, .95)]   # the way of a root, how broad, how far


def _oak(a, y):
    """A place on the trunk: round above, below it runs out into its roots."""
    r = table(y, [t[0] for t in TRUNK][::-1], [t[1] for t in TRUNK][::-1])
    low = max(0.0, 1 - max(0, y) / 105) ** 2.2
    out = 0
    for at, k, far in SPURS:
        d = (a - at + .5) % 1 - .5
        out = max(out, far * math.exp(-(d * k * 1.25) ** 2))
    r = r * (1 - .26 * low) + (58 * out) * low + 2.4 * math.sin(a * TAU * 5 + y * .013) + 1.5 * math.sin(a * TAU * 9 - y * .02)
    d = outward(a)
    return V((d[0] * r, y, d[2] * r * (.86 + .1 * low))) + (4 * math.sin(y * .011), 0, 3 * math.sin(y * .015))


def _bark(r, k=1.0):
    """How the bark goes round something of radius r: always as coarse as it is."""
    share = min(1.0, max(.12, r * TAU / 230))
    return share * k


def _limb(m, name, pts, r0, r1, segs=9, look='@oak_hide', power=.8, off=0.0, ends=True):
    """A bough or a root whose bark is as coarse as that of the trunk, thin or thick."""
    pts = [V(p, float) for p in pts]
    n, grid, long, sizes = len(pts), [], [0.0], []
    for i, p in enumerate(pts):
        way = unit(pts[max(0, i - 1)] - pts[min(n - 1, i + 1)])
        x = unit(np.cross((.13, 1, .31) if abs(way[1]) < .9 else (0, 0, 1), way))
        y = np.cross(way, x)
        r = r0 + (r1 - r0) * (i / (n - 1)) ** power
        sizes.append(r)
        if i:
            long.append(long[-1] + float(np.linalg.norm(p - pts[i - 1])))
        grid.append([p + (x * math.cos(-q / segs * TAU) + y * math.sin(-q / segs * TAU)) * r * (1 + .07 * math.sin(q * 2.6 + i)) for q in range(segs)])
    share = _bark((r0 + r1) / 2)

    def pic(r, c):
        v = (long[r] / 230 + off) % 1
        d = min(.24, (long[r + 1] - long[r]) / 230)
        v = min(v, 1 - d)
        return (look, c / segs * share, v, (c + 1) / segs * share, v + d)
    m.skin(name, grid, pic, lap=1.08, lap_h=1.05)
    if ends and r1 > .8:
        lid(m, name + '_end', pts[-1], r1 * .9, 'oak_bark_dark', unit(pts[-1] - pts[-2]), 6)
    return pts, sizes


@form
def oak_trunk():
    m = Thing('the trunk of the oak, 18 blocks to where it parts, with a face in it that sleeps. Pivot 8,0,8')
    segs = 40
    grid = [[_oak(s / segs, y) for s in range(segs)] for y, _ in TRUNK]
    hide = lambda r, c: ('@oak_hide', c / segs, 1 - (TRUNK[r][0] + 12) / 320, (c + 1) / segs, 1 - (TRUNK[r + 1][0] + 12) / 320)
    m.skin('trunk', grid, hide, lap=1.06)
    cols, rows = 18, 24                                                 # the face
    at = V((4 * math.sin(158 * .011), 158.0, 0))
    skin = []
    for r in range(rows + 1):
        y = 50 - 100 * r / rows
        line = []
        for c in range(cols + 1):
            x = 32 - 64 * c / cols
            rr = table(at[1] + y, [t[0] for t in TRUNK][::-1], [t[1] for t in TRUNK][::-1]) + 1.6
            edge = max(0, max(abs(x) / 32, abs(y) / 50) - .72) / .28
            z = -math.sqrt(max(1, rr * rr - (x * .98) ** 2)) * .9 - float(forms_plates.sleeper(x, y)) * (1 - edge) + edge * 2.6 + 3 * math.sin((at[1] + y) * .015)
            line.append(V((at[0] + x, at[1] + y, z)))
        skin.append(line)
    m.flap('face', skin, '@oak_face', lap=1.06)
    rnd = np.random.RandomState(901)
    for i in range(34):                                                 # moss: thick on the feet of the roots, a few cushions above
        a, y = rnd.rand(), 4 + 46 * rnd.rand() ** 1.6 if i < 24 else 60 + 170 * rnd.rand()
        if i >= 24 and abs((a + .5) % 1 - .5) < .12:
            continue
        p = _oak(a, y)
        with m.turned(facing(p, outward(a) + (0, 1.1, 0), rnd.rand() * 90)):
            ball(m, f'moss{i}', (0, 0, 0), 6 + 7 * rnd.rand(), '@oak_moss', 7, 3, .25, i, .36)
    for i in range(9):                                                  # shelves of mushrooms
        a, y = (.30 if i < 5 else .70) + .05 * rnd.rand(), (70 if i < 5 else 104) + i % 5 * 13
        p, d = _oak(a, y), outward(a)
        r = 7.5 - .9 * (i % 5)
        with m.turned(place(p + d * 1.0, y=0)):
            m.panel(f'shelf{i}', (d[0] * r * .4, 0, d[2] * r * .4), d, (0, 1, 0), r * 1.7, r * 1.3, 'cap', 'gill', 1.6, 'cap')
            m.panel(f'shelfb{i}', (d[0] * r * .5, .2, d[2] * r * .5), d, (0, 1, 0), r * 1.15, r * 1.6, 'cap', 'gill', 1.5, 'cap')
    for s in (-1, 1):                                                   # ivy that has climbed as far as its brow
        for k in range(2):
            line = [_oak(s * (.17 + .05 * k + .035 * math.sin(t * 8 + k)), 6 + (190 + 40 * k) * t) + outward(s * (.17 + .05 * k)) * 1.4 for t in np.linspace(0, 1, 13)]
            m.root(f'ivy{s}{k}', line, 2.0, .6, '@root_skin', 4)
            for i in range(22):
                t = (i + .4) / 22 * 12
                j = min(11, int(t))
                p = lerp(line[j], line[j + 1], t - j)
                d = outward(s * (.17 + .05 * k))
                side = np.cross(d, (0, 1, 0)) * (-1) ** i
                m.leaf(f'ivyleaf{s}{k}{i}', p + d, p + d * 3.4 + side * 7 + (0, 1.5 - 5 * (i % 3 == 0), 0), 9, d + (0, .4, 0), '@leaf_ivy', bend=.8, parts=1)
    nest(m, 'nest', V((-28, 262, -31)), (0, 1, -.1), 12, 3, 12, twigs=16, leaves=3)
    return m


def _roots():
    rnd = np.random.RandomState(911)
    out = []
    for i, (a, _, far) in enumerate(SPURS):
        d, side = outward(a), np.cross(outward(a), (0, 1, 0))
        p0 = _oak(a, 14) * (.86, 1, .86)
        w = (rnd.rand() - .5) * 60
        pts = [p0 + (0, 8, 0), _oak(a, 4) * (.98, 1, .98) + (0, 3, 0), d * (112 * far) + side * w * .3 + (0, 3 + 8 * (i % 3 == 1), 0), d * (152 * far) + side * w * .8 + (0, 5, 0), d * (196 * far) + side * w * 1.2 + (0, 2, 0), d * (226 * far) + side * w * 1.1 + (0, -7, 0)]
        out.append((i, through(pts, 10), 17.0, 2.4))
        for k in range(2):
            j = 4 + k * 2
            q = out[-1 - k][1][j]
            turn_ = (1 if k else -1) * (1 if i % 2 else -1)
            pts = [q, q + d * 20 + side * turn_ * 16 + (0, 1, 0), q + d * 42 + side * turn_ * 44 + (0, 3 * (k == 0), 0), q + d * 54 + side * turn_ * 70 + (0, -6, 0)]
            out.append((f'{i}b{k}', through(pts, 6), 8.0 - k * 2, 1.4))
    return out


@form
def oak_roots():
    def build(m, f):
        k = (.34, .7, 1)[f]
        for name, pts, r0, r1 in _roots():
            heart = V((0, 0, 0))
            pts = [V((p[0] * (k + (1 - k) * max(0, 1 - j / 4)), p[1] - (1 - k) * 4 * (j > 1), p[2] * (k + (1 - k) * max(0, 1 - j / 4)))) if isinstance(name, int) else V(p) * (k, 1, k) - (0, (1 - k) * 12, 0) for j, p in enumerate(pts)]
            _limb(m, f'root{name}', pts, r0, r1, 8 if isinstance(name, int) else 6, off=.13 * hash(str(name).__len__()) % 1, ends=False, power=.75)
        rnd = np.random.RandomState(921)
        for i in range(26):
            name, pts, r0, r1 = _roots()[int(rnd.rand() * 27)]
            j = 2 + int(rnd.rand() * (len(pts) - 4))
            p = V(pts[j]) * (k, 1, k) + (0, r0 * (1 - j / len(pts)) * .75, 0)
            with m.turned(facing(p, (rnd.rand() * .4, 1, 0), i * 40)):
                ball(m, f'moss{i}', (0, 0, 0), 5 + 5 * rnd.rand(), '@oak_moss', 6, 3, .25, i, .34)
    return frames('the roots, 28 blocks across. 0 near the trunk, 1, 2 whole. .frames(3).smooth(). Pivot 8,0,8', 3, build)


BOUGHS = [  # its points, how thick it begins and ends. The first two are raised like arms.
    ([(22, 226, -4), (52, 262, -8), (88, 306, -10), (112, 360, -8), (118, 420, -2), (100, 486, 4)], 25, 6),
    ([(-20, 230, -4), (-54, 268, -10), (-94, 308, -14), (-122, 356, -10), (-126, 418, 0), (-104, 480, 8)], 25, 6),
    ([(4, 276, 4), (-4, 326, 10), (10, 384, 8), (0, 450, 2), (6, 530, 0)], 28, 5),
    ([(8, 262, 18), (24, 300, 58), (30, 340, 104), (26, 396, 134), (12, 450, 140)], 19, 5),
    ([(-12, 270, 14), (-44, 318, 46), (-78, 366, 78), (-92, 430, 92)], 15, 4),
    ([(0, 280, -16), (-10, 324, -58), (-18, 372, -96), (-10, 436, -116)], 17, 4.5),
    ([(14, 290, -8), (50, 338, -52), (72, 392, -84), (74, 446, -92)], 14, 4),
]


@form
def oak_boughs():
    m = Thing('the boughs of the oak: two are raised like arms, the others carry the crown; what hangs from them. Pivot 8,0,8')
    rnd = np.random.RandomState(931)
    for i, (pts, r0, r1) in enumerate(BOUGHS):
        n = 10 if i < 3 else 8
        line, sizes = _limb(m, f'bough{i}', through([V(p, float) for p in pts], n), r0, r1, 11 if i < 3 else 9, off=.17 * i, ends=False)
        for k in range(6 if i < 3 else 4):                              # and what parts from each
            j = 3 + k if i < 3 else 2 + k
            if j >= len(line):
                break
            p = line[j]
            away = unit(V((p[0], 0, p[2])) + V((rnd.rand() - .5, 0, rnd.rand() - .5)) * 90)
            q = p + away * (34 + 26 * rnd.rand()) + (0, 16 + 26 * rnd.rand(), 0)
            e = q + unit(away + V((rnd.rand() - .5, 0, rnd.rand() - .5)) * 1.4) * (26 + 18 * rnd.rand()) + (0, 8 + 26 * rnd.rand(), 0)
            twig, _ = _limb(m, f'branch{i}{k}', through([p, lerp(p, q, .5) + (0, -3, 0), q, e], 5), sizes[j] * .55, 1.6, 6, off=.1 * k, ends=False)
            for b in range(2):
                w = twig[3 + b]
                t = unit(V((rnd.rand() - .5, .4 + rnd.rand() * .5, rnd.rand() - .5)))
                m.root(f'twig{i}{k}{b}', [w, w + t * 14 + (0, 2, 0), w + t * 27], 1.7, .5, '@root_dark', 4)
        if i != 2:                                                      # beards of lichen, with a leaf here and there
            for k in range(5):
                p = lerp(line[2 + k % 5], line[3 + k % 5], rnd.rand()) - (0, sizes[2 + k % 5] * .8, 0)
                l = 26 + 40 * rnd.rand()
                sway = V((rnd.rand() - .5, 0, rnd.rand() - .5)) * 8
                hang = [p + (0, 3, 0), p - (0, l * .35, 0) + sway * .4, p - (0, l * .7, 0) + sway, p - (0, l, 0) + sway * .7]
                m.root(f'beard{i}{k}', hang, 1.1, .4, '@root_skin', 3, ends=False)
                for b in range(5):
                    t = .15 + b * .19
                    w = lerp(hang[int(t * 3)], hang[int(t * 3) + 1], t * 3 % 1)
                    d = V((math.cos(b * 2.4 + k), 0, math.sin(b * 2.4 + k)))
                    m.leaf(f'beardleaf{i}{k}{b}', w, w + d * 6 - (0, 5, 0), 7.5, d + (0, .7, 0), '@leaf_ivy' if b % 2 else '@leaf_young', bend=.7, parts=1)
        for k in range(3):                                              # moss lies along the top
            w = line[1 + k * 2]
            with m.turned(facing(w + (0, sizes[1 + k * 2] * .78, 0), (rnd.rand() * .4 - .2, 1, rnd.rand() * .4 - .2), k * 50)):
                ball(m, f'moss{i}{k}', (0, 0, 0), sizes[1 + k * 2] * .9, '@oak_moss', 7, 3, .25, i * 5 + k, .34)
    return m


def _mass(seed, looks, n=120, r=30.0):
    m = Thing('leaves, a mass of 4 blocks, its middle at 8,8,8. .scale, .spin')
    rnd = np.random.RandomState(seed)
    lumps = [V((0, 0, 0))] + [unit(V((math.cos(i * 2.4), .35 * math.sin(i * 3.1) + .1, math.sin(i * 2.4)))) * r * .5 for i in range(5)]
    for i, c in enumerate(lumps):
        ball(m, f'dark{i}', c + (0, 8, 0), r * (.6 if i else .66), '@crown_dark', 7, 4, .16, seed + i, .82)
    for i in range(n):                                                  # sprays all round, like tiles, each a little loose
        y = 1 - 2 * (i + .5) / n
        a = i * 2.39996 + rnd.rand() * .3
        d = V((math.cos(a) * math.sqrt(1 - y * y), y, math.sin(a) * math.sqrt(1 - y * y)))
        far = max(float(np.dot(c, d)) + math.sqrt(max(0, (r * .62) ** 2 - float(np.dot(c, c)) + float(np.dot(c, d)) ** 2)) for c in lumps)
        p = d * V((1, .84, 1)) * far * (.94 + .16 * rnd.rand())
        nrm = unit(d + V((rnd.rand() - .5, rnd.rand() - .1, rnd.rand() - .5)) * .95)
        w = r * (.52 + .2 * rnd.rand())
        up = unit(V((rnd.rand() - .5, .8, rnd.rand() - .5)))
        look = looks[int(rnd.rand() * len(looks))]
        m.panel(f'spray{i}', p + (0, 8, 0), up, nrm, w, w, look, look)
    return m


@form
def oak_mass_a():
    return _mass(941, ('@spray_a', '@spray_a', '@spray_b'))


@form
def oak_mass_b():
    return _mass(951, ('@spray_b', '@spray_a', '@spray_c'))


@form
def oak_mass_c():
    return _mass(961, ('@spray_c', '@spray_c', '@spray_a'))


HANGS = [(i * 2.39996, 46 + 27 * (i * .618 % 1) * 4.4, 396 - 30 * (i * .377 % 1), 40 + 44 * (i * .73 % 1)) for i in range(15)]    # way, how far out, how high it is tied, how long its stalk is


def _hang(i, f, n=4):
    a, far, high, long = HANGS[i]
    top = V((math.cos(a) * far, high, math.sin(a) * far))
    w = math.sin((f / n + i * .37) * TAU) * .07
    return top, top + V((math.cos(i * 1.7) * w, -1, math.sin(i * 1.7) * w)) * long


@form
def oak_fruit():
    def build(m, f):
        for i in range(len(HANGS)):
            top, low = _hang(i, f % 4)
            m.root(f'stalk{i}', [top, (top + low) / 2 + (0, 0, 1), low], 1.3, .9, '@root_skin', 4, ends=False)
            r = 8.5 + 3 * (i * .43 % 1)
            with m.turned(facing(low, top - low, i * 50)):
                lathe(m, f'fruit{i}', [(r * .4, 0), (r * .86, -r * .4), (r, -r * 1.0), (r * .8, -r * 1.65), (r * .3, -r * 2.05)], '@acorn_glass', 9, lap=1.06)
                m.panel(f'fruit{i}_low', (0, -r * 2.05, 0), (0, 0, 1), (0, -1, 0), r * .6, r * .6, 'light_core')
                lathe(m, f'cup{i}', [(r * .2, r * .3), (r * .8, .1), (r * 1.04, -r * .42), (r * .98, -r * .62)], '@husk', 9, lap=1.08)
                for k in range(3):
                    d = V((math.cos(k * 2.1 + i), 0, math.sin(k * 2.1 + i)))
                    m.leaf(f'leaf{i}{k}', d * 1.0 + (0, r * .3, 0), d * r * 1.7 + (0, r * .55, 0), r * 1.0, (0, 1, 0), '@leaf_chestnut' if k else '@leaf_young', bend=1.0)
    return frames('the fruit under the crown, on long stalks that swing. .frames(5).smooth(), a round of 4. Pivot 8,0,8', 5, build)


@form
def oak_lamps():
    def build(m, f):
        for i in range(len(HANGS)):
            top, low = _hang(i, f % 4)
            r = 8.5 + 3 * (i * .43 % 1)
            for k in range(3):
                m.panel(f'glow{i}{k}', low - (0, r, 0), (0, 1, 0), (math.cos(k * TAU / 6), 0, math.sin(k * TAU / 6)), r * 5.0, r * 5.0, '@halo_soft', '@halo_soft')
        for i in range(70):                                             # small lights: under the crown and among the leaves
            a, far, y = i * 2.39996, 40 + 150 * math.sqrt(i / 70), 250 + 300 * (i * .618 % 1)
            t = (f % 4) / 4 * TAU + i
            p = V((math.cos(a) * far + 6 * math.sin(t), y + 5 * math.cos(t * 1), math.sin(a) * far + 6 * math.cos(t)))
            w = 5 + 4 * (i * .37 % 1)
            for k in range(2):
                m.panel(f'star{i}{k}', p, (0, 1, 0), (math.cos(a + k * TAU / 4), 0, math.sin(a + k * TAU / 4)), w, w, '@star', '@star')
    return frames('the light round the fruit and small lights among the leaves. .unshaded().seeThrough().frames(5).smooth(), a round of 4. Pivot 8,0,8', 5, build)


@form
def oak_cloud():
    m = Thing('a small cloud, 7 blocks long, its middle at 8,8,8')
    rnd = np.random.RandomState(971)
    for i, (x, y, z, r) in enumerate(((0, 8, 0, 25), (-25, 4, 5, 19), (27, 5, -4, 20), (-46, 0, -2, 13), (48, 1, 3, 13), (-10, 13, -13, 17), (13, 15, 11, 16), (6, 0, -20, 16), (-15, 0, 20, 14), (-60, -3, 2, 7), (62, -2, -1, 8))):
        ball(m, f'puff{i}', (x, y + 8, z), r, '@cloud_puff', 9, 5, .12, i, .66)
    return m


# ------------------------------------------------------------------ the Chaos Primogenitor

HEART, SHELL = V((0, 96.0, 0)), 93.0
OPEN = [(-.08, .02, -1), (.95, .35, -.45), (-.75, .75, .35), (.35, -.8, .55), (-.7, -.75, -.5), (.3, .5, .9)]      # where a piece is missing


def _shards(cast=False):
    """The cells of the shell: (the piece it belongs to, where, how wide, how high, is it an edge). A piece is what lies nearest to one of 22 points.
    cast: those that are missing."""
    rnd = np.random.RandomState(971)
    seeds = []
    for i in range(22):
        y, a = 1 - 2 * (i + .5) / 22, i * 2.39996
        seeds.append(unit(V((math.cos(a) * math.sqrt(1 - y * y), y, math.sin(a) * math.sqrt(1 - y * y))) + (rnd.rand(3) - .5) * .4))
    gone = set()
    for o in OPEN:
        near = sorted(range(22), key=lambda i: -float(seeds[i] @ unit(o)))
        gone.update(near[:4 if o is OPEN[0] else 1])

    def owner(d):
        d = d + V((math.sin(d[1] * 9 + 1) + math.sin(d[2] * 17), math.sin(d[2] * 8 + 2) + math.sin(d[0] * 19), math.sin(d[0] * 10) + math.sin(d[1] * 16))) * .035
        i = max(range(22), key=lambda i: float(seeds[i] @ d))
        return None if (i in gone) != cast else i
    rows, cells = 19, []
    for r in range(rows):
        p = (r + .5) / rows * math.pi
        n = max(5, round(42 * math.sin(p)))
        for c in range(n):
            a = (c + .5 * (r % 2)) / n * TAU
            at = lambda p_, a_: V((math.sin(p_) * math.sin(a_), math.cos(p_), -math.sin(p_) * math.cos(a_)))
            d = at(p, a)
            me = owner(d)
            if me is None:
                continue
            step, up = TAU / n, math.pi / rows
            edge = any(owner(unit(at(p + i * up, a + j * step))) != me for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            cells.append((me, d, TAU * SHELL * max(math.sin(p - up / 2), math.sin(p), math.sin(p + up / 2)) / n, math.pi * SHELL / rows, edge, 1 - a / TAU % 1, (r + .5) / rows, 1 / n, 1 / rows))
    middles = {i: unit(sum((c[1] for c in cells if c[0] == i), V((0, 0, 0)))) for i in {c[0] for c in cells}}
    return cells, middles


def _drift(i, d, f):
    """Where a piece is in this frame: out by so much, and turned a little."""
    k = (0, 1, 1.0, 1.1, 1.0)[f]
    out = d * ((0, 6.5, 9.5, 8, 24)[f] + k * 5 * math.sin(i * 2.7))
    if f == 2:
        out = out + V((math.sin(i * 1.9), math.cos(i * 2.3), math.sin(i * 3.1))) * 2.2
    if f == 3:                                                          # it moves: they stay a little behind
        out = out + V((0, 0, 15 + 7 * math.sin(i * 1.3))) + (0, -2, 0)
    tilt = V((math.sin(i * 1.3), math.sin(i * 2.1), math.sin(i * 3.7))) * ((0, 7, 11, 13, 26)[f])
    return out, tilt


def _tilted(p, c, tilt):
    r = place(x=tilt[0], y=tilt[1], z=tilt[2])[:3, :3]
    return c + r @ (p - c), r


@form
def shell():
    cells, middles = _shards()

    def build(m, f):
        rnd = np.random.RandomState(981)
        for n, (i, d, w, h, edge, u, v, du, dv) in enumerate(cells):
            out, tilt = _drift(i, middles[i], f)
            thick = 5.0 + 1.6 * rnd.rand()
            p, r = _tilted(d * (SHELL - thick / 2), middles[i] * SHELL, tilt)
            u0 = min(max(0, u - du / 2), 1 - du)
            q = min(max(0, v - dv / 2), 1 - dv)
            m.panel(f'cell{n}', HEART + p + out, r @ (V((0, 1, 0)) if abs(d[1]) < .985 else V((0, 0, -1))), r @ d, w * 1.012, h * 1.012, ('@shell_night', u0, q, u0 + du, q + dv),
                    ('@shell_inner', u0, q, u0 + du, q + dv), thick, 'eggshell' if edge else ('@shell_night', u0, q, u0 + du, q + dv))
        for n, (i, d, w, h, edge, u, v, du, dv) in enumerate(cells):    # splinters on the broken edges
            if not edge or n % 3:
                continue
            out, tilt = _drift(i, middles[i], f)
            away = unit(d - middles[i] * float(d @ middles[i]))
            p, r = _tilted(d * (SHELL - 2.5) + away * (w * .5 + 1 + 3 * rnd.rand()), middles[i] * SHELL, tilt)
            m.panel(f'splinter{n}', HEART + p + out, r @ away, r @ d, 5 + 5 * rnd.rand(), 7 + 7 * rnd.rand(), ('@shell_night', u * .8, v * .8, u * .8 + .05, v * .8 + .08), 'eggshell_in', 3.4, 'eggshell')
    return frames('the shell of stars in pieces, 12 blocks across. 0 shut, 1 open, 2 as it breathes, 3 as it moves north, 4 far apart. .glow().frames(5).smooth(). Pivot 8,96,8', 5, build)


@form
def shell_cast():
    cells, middles = _shards(True)

    def build(m, f):
        for n, (i, d, w, h, edge, u, v, du, dv) in enumerate(cells):
            out, tilt = middles[i] * (62 + 20 * math.sin(i * 2.7)) * f, V((math.sin(i * 1.3), math.sin(i * 2.1), math.sin(i * 3.7))) * 75 * f
            p, r = _tilted(d * (SHELL - 3), middles[i] * SHELL, tilt)
            u0, q = min(max(0, u - du / 2), 1 - du), min(max(0, v - dv / 2), 1 - dv)
            m.panel(f'cell{n}', HEART + p + out, r @ (V((0, 1, 0)) if abs(d[1]) < .985 else V((0, 0, -1))), r @ d, w * 1.012, h * 1.012, ('@shell_night', u0, q, u0 + du, q + dv), ('@shell_inner', u0, q, u0 + du, q + dv), 5.4, 'eggshell' if edge else ('@shell_night', u0, q, u0 + du, q + dv))
    return frames('the pieces that the shell lacks: 0 in their places, 1 burst off. .frames(2).smooth(). Pivot 8,96,8', 2, build)


@form
def shell_lines():
    cells, middles = _shards()
    links = []
    for i in sorted(middles):
        for j in sorted(middles, key=lambda j: -float(middles[i] @ middles[j]))[1:3]:
            if (j, i) not in links:
                links.append((i, j))

    def build(m, f):
        at = lambda i: HEART + middles[i] * (SHELL + 2.5) + _drift(i, middles[i], f)[0]
        for i in middles:
            for k in range(2):
                side = unit(np.cross(middles[i], (0, 1, .2)))
                m.panel(f'star{i}{k}', at(i), (0, 1, 0), unit(middles[i]) if not k else side, 13, 13, '@star', '@star')
        for n, (i, j) in enumerate(links):
            a, b = at(i), at(j)
            mid = unit((a + b) / 2 - HEART) * (SHELL + 7)
            pts = [a, HEART + mid * 1.03, b]
            for k in range(2):
                m.slab(f'line{n}{k}', pts[k + 1], pts[k], .9, .1, unit(pts[1] - HEART), 'light', edge=False)
        for i in range(60):                                             # small ones that go round outside
            y, a = 1 - 2 * (i + .5) / 60, i * 2.39996
            d = V((math.cos(a) * math.sqrt(1 - y * y), y, math.sin(a) * math.sqrt(1 - y * y)))
            far = (96, 106 + 8 * math.sin(i), 109 + 8 * math.sin(i), 107 + 8 * math.sin(i), 122 + 10 * math.sin(i))[f]
            p = HEART + d * far + (V((0, 0, 24 + 10 * math.sin(i * 1.7))) if f == 3 else 0)
            w = 4 + 4 * (i * .37 % 1)
            m.panel(f'dust{i}0', p, (0, 1, 0), (d[0], 0, d[2] + .01), w, w, '@star', '@star')
            m.panel(f'dust{i}1', p, (0, 1, 0), (-d[2], 0, d[0] + .01), w, w, '@star', '@star')
    return frames('stars on the pieces of the shell, lines of light from one to the next, dust. .unshaded().seeThrough().frames(5).smooth(). Pivot 8,96,8', 5, build)


FLAT = place(x=-52)[:3, :3]                                             # how the coil lies: its top looks up and to the front
LOOSE = (0, .05, .3, 1.0)                                               # by frame: how far it has uncurled
WIDE_OPEN = (0, .05, .5, 1.0)                                           # and its wings


def _coil(t, f):
    """A place on the middle of its body, t from the neck to the end of its tail: a snail's line that lies flat, looser as it uncurls."""
    l = LOOSE[f]
    a = lerp(.40, .40 + 1.52 - .34 * l, t) * TAU
    r = lerp(9, 58, min(1, t * 1.5) ** .8) - 2 * t + l * 7 * math.sin(t * 3)
    y = 17 - 26 * t + 9 * math.sin(t * 5) * .3 + (l * 14 * math.sin(t * 6 + 1))
    p = V((math.sin(a) * r * 1.06, y, math.cos(a) * r))
    return HEART + FLAT @ p


def _girth(t, f):
    swell = (0, 1.3, .7, .4)[f] * math.exp(-((t - .34) / .2) ** 2)
    return table(t, (0, .08, .2, .36, .55, .75, .9, 1), (9, 11.5, 18.5, 22.5, 18, 11.5, 6.5, 2.2)) + swell


@form
def sleeper():
    def build(m, f):
        n, segs = 34, 14
        line = [_coil(i / n, f) for i in range(n + 1)]
        up0 = FLAT @ V((0, 1, 0))
        grid, sides = [], []
        for i, p in enumerate(line):
            way = unit(line[max(0, i - 1)] - line[min(n, i + 1)])
            back = unit(unit(p - HEART - up0 * float((p - HEART) @ up0)) * .75 + up0 * .65)      # its back is the outer and upper side
            back = unit(back - way * float(back @ way))
            x = np.cross(way, back)
            sides.append((way, back, x))
            r = _girth(i / n, f)
            grid.append([p - (back * math.cos(q / segs * TAU) + x * math.sin(q / segs * TAU)) * r * (1 + .05 * (-1) ** i) for q in range(segs)])
        tiles = 3
        m.skin('body', grid, lambda r, c: ('@sleeper_hide', c / segs, (r / n * tiles) % 1, (c + 1) / segs, min(1, (r / n * tiles) % 1 + tiles / n)), lap=1.12, lap_h=1.12, flip=bool(
            np.dot(np.cross(grid[5][1] - grid[5][0], grid[4][0] - grid[5][0]), grid[5][0] - line[5]) < 0))
        rnd = np.random.RandomState(991)
        for i in range(2, n - 1):                                       # a crest of plates and twigs, longest over its shoulders
            way, back, x = sides[i]
            r, t = _girth(i / n, f), i / n
            l = (4 + 9 * math.exp(-((t - .3) / .25) ** 2)) * (.8 + .4 * (i % 3) / 2)
            root = line[i] + back * r * .92
            m.root(f'crest{i}', [root - back * 3, root + back * l * .7 - way * l * .2, root + back * l * 1.1 - way * l * .9], 2.0 + l * .1, .4, '@root_pale' if i % 3 else '@bark_skin', 4)
        for i in range(30):                                             # what grows on it: moss, sprouts, small trees
            t = .1 + .72 * rnd.rand()
            k = t * n
            j = int(k)
            way, back, x = sides[j]
            a = (rnd.rand() - .5) * 1.9
            d = back * math.cos(a) + x * math.sin(a)
            p = lerp(line[j], line[j + 1], k - j) + d * _girth(t, f) * .97
            if i % 5 == 0:
                tip = p + d * 13 + V((rnd.rand() - .5, 1, rnd.rand() - .5)) * 5
                m.root(f'tree{i}', [p - d * 2, lerp(p, tip, .5) + x * 1.5, tip], 1.5, .5, '@root_skin', 4)
                for q in range(5):
                    b = q * 2.4 + i
                    e = lerp(p, tip, .55 + .1 * q)
                    m.leaf(f'treeleaf{i}{q}', e, e + V((math.cos(b) * 7, 2.5, math.sin(b) * 7)), 5.4, (0, 1, 0), '@leaf_chestnut' if q % 2 else '@leaf_young', bend=.8, parts=1)
            else:
                with m.turned(facing(p, d, i * 40)):
                    ball(m, f'moss{i}', (0, 0, 0), 4.5 + 5 * rnd.rand(), '@oak_moss', 6, 3, .25, i, .4)
        end = unit(line[-1] - line[-3])                                 # its tail ends in roots
        for i in range(6):
            a = i / 6 * TAU
            x = unit(np.cross(end, (0, 1, .3)))
            d = x * math.cos(a) + np.cross(end, x) * math.sin(a)
            m.root(f'tailroot{i}', [line[-1] - end * 3, line[-1] + end * 8 + d * 3, line[-1] + end * 15 + d * (8 + 3 * rnd.rand()), line[-1] + end * 20 + d * (15 + 5 * rnd.rand())], 1.5, .3, '@root_skin' if i % 2 else '@root_pale', 4)
        _sleeper_wings(m, f, line, sides)
        _sleeper_head(m, f)
    return frames('what sleeps in the shell, curled up. 0 breathes out, 1 in, 2 its wings lift, 3 wide, it uncurls. .frames(4).smooth(). Pivot 8,96,8', 4, build)


def _sleeper_wings(m, f, line, sides):
    """Two wings laid over it like blankets, chestnut and grey: the near one leaves the face free."""
    o = WIDE_OPEN[f]
    up0 = FLAT @ V((0, 1, 0))
    for s in (1, -1):
        j = 11 if s > 0 else 13
        root = line[j] + sides[j][1] * _girth(j / 34, f) * .6
        a0 = math.atan2(*((FLAT.T @ (root - HEART))[[0, 2]])) / TAU
        ring = lambda a, r, y: HEART + FLAT @ V((math.sin(a * TAU) * r, y, math.cos(a * TAU) * r))
        out = FLAT @ V((math.sin(a0 * TAU), 0, math.cos(a0 * TAU)))
        side = np.cross(up0, out) * s
        # shut: it follows the ring round and its feathers hang down outside. Open: it stands away from it, high.
        elbow = lerp(ring(a0 + s * .10, 74, 27), root + unit(up0 * 1.0 + out * .5 + side * .7) * 42, o)
        wrist = lerp(ring(a0 + s * .25, 78, 20), elbow + unit(up0 * .35 + out * .7 + side * .9) * 40, o)
        tip = lerp(ring(a0 + s * .37, 73, 10), wrist + unit(out * .6 + side * .7 - up0 * .1) * 26, o)
        bones = through([root, elbow, wrist, tip], 9)
        m.root(f'arm{s}', bones, 4.6, 1.4, '@root_skin', 6)
        m.root(f'armb{s}', [p + V((math.sin(i * 2.1), math.cos(i * 1.7) * 2.6, math.sin(i * 1.3) * 2)) for i, p in enumerate(bones)], 1.6, .7, '@root_dark', 4)
        rows = ((17, 56, 12.5, '@feather_long', 0.0), (15, 40, 11.5, '@feather_mid', 2.0), (14, 26, 10.5, '@feather_small', 3.8), (13, 15, 9.0, '@feather_small', 5.4))
        for r, (count, long, wide, pic, lift) in enumerate(rows):
            for i in range(count):
                t = (i + .5 * (r % 2)) / (count - .5)
                k = t * (len(bones) - 1)
                q = min(int(k), len(bones) - 2)
                p, along = lerp(bones[q], bones[q + 1], k - q), unit(bones[q + 1] - bones[q])
                away = unit(p - HEART)
                shut = unit(-up0 * (1.0 - .2 * t) + along * (.3 + .9 * t ** 2) + away * .12)               # they hang over the edge of the coil
                wide_ = unit(-up0 * (.75 - .5 * t) + along * (.1 + 1.3 * t ** 1.5) + away * .3)
                way = unit(lerp(shut, wide_, o))
                nrm = unit(away - way * float(away @ way))
                l = long * (.8 + .3 * math.sin((.25 + .75 * t) * math.pi) + (.18 * t if r == 0 else 0))
                m.blade(f'feather{s}{r}_{i}', p + nrm * (lift + .13 * (i % 3)) - way * 2, p + nrm * (lift + .13 * (i % 3)) + way * l - nrm * l * .1 * (1 - o), wide, nrm, pic, bend=lerp(-.05, .05, o) * l, parts=2)


FACE = HEART + V((-4, -7, -40))                                         # where its face rests


def _sleeper_head(m, f):
    l, b = LOOSE[f], (0, 1, .5, 0)[f]
    neck = _coil(0, f)
    at = FACE + V((6 * l, 1.6 * b + 20 * l, -7 * l))
    with m.turned(place(at, x=-16 + 10 * l + 1.5 * b, y=-10, z=16 - 16 * l)):
        # the head behind the mask, the mask itself with a ridge down its middle
        lathe(m, 'skull', [(6, 21), (13, 17), (15.5, 8), (14, -4), (10, -15), (5, -21)], 'bark_dark', 12, squash=.72)
        rows, cols = 12, 8
        wide = lambda v: table(v, (0, .1, .3, .5, .7, .88, 1), (7.5, 11.5, 14.5, 14.0, 10.8, 7.0, 4.4))
        grid = []
        for r in range(rows + 1):
            v = r / rows
            row = []
            for c in range(cols + 1):
                k = 1 - 2 * c / cols
                x = k * wide(v)
                z = -11.5 - 4.5 * (1 - k * k) - 3.4 * math.exp(-(k / .22) ** 2) * float(np.interp(v, (.25, .45, .72, .85), (0, 1, 1, .3))) - 2.0 * math.sqrt(max(0, 1 - ((abs(k) - .5) / .36) ** 2 - ((v - .53) / .09) ** 2))
                row.append(V((x, 24 - 50 * v, z + 5 * abs(v - .5) ** 1.5)))
            grid.append(row)
        m.flap('mask', grid, '@sleeper_mask', back='wood_dark', lap=1.05)
        # a mane of leaves and small feathers
        for r in range(3):
            n = 20 - r * 3
            for i in range(n):
                a = (i + .5 * (r % 2)) / n * TAU
                d = V((math.sin(a), math.cos(a), 0))
                p = V((d[0] * (13.5 - r), d[1] * (21 - 2 * r), -9 + r * 4.5))
                q = p + d * (10 + 4 * r + 2 * math.sin(i * 2.3)) + (0, -2, 5 + 3 * r)
                m.leaf(f'mane{r}_{i}', p, q, 8.5, (d[0] * .5, d[1] * .5, -1), ('@leaf_chestnut', '@leaf_autumn', '@leaf_veil')[(i + r) % 3], bend=1.6, parts=1)
        # antlers that are branches
        for s in (1, -1):
            for k, pts in enumerate(ANTLERS):
                pts = [V((p[0] * s, p[1], p[2])) for p in pts]
                m.root(f'antler{s}{k}', through(pts, 7 if k == 0 else 4), 2.6 if k == 0 else 1.7, .55, '@root_pale' if k % 2 else '@bark_skin', 5)
                m.leaf(f'antlerleaf{s}{k}', pts[-2], V(pts[-2]) + (s * 3, 5, -2), 4.4, (0, .5, -1), '@leaf_young', bend=.6, parts=1)
    m.root('neck', [neck, lerp(neck, at, .5) + (0, 3, 3), at + (0, 2, 4)], 10.5, 9.5, '@sleeper_hide', 10, n=5, ends=False)
    if True:                                                            # two wooden hands under its cheek
        for s in (1, -1):
            wrist = at + V((s * 19 - 1, -23 - 3 * s, 1 + 3 * s))
            m.root(f'lower{s}', [_coil(.17, f) + V((s * 16, -12, -6)), wrist + V((s * 13, -4, 9)), wrist], 4.2, 2.9, '@root_skin', 7, n=5)
            fingers(m, f'hand{s}', wrist, (-s * .95, .34, -.38), (0, .8, .55), 4.6, s, curl=.42 + .1 * l, spread=.24)


ANTLERS = [[(6, 19, -3), (14, 30, 0), (22, 40, 6), (24, 54, 9), (18, 66, 8)], [(14, 30, 0), (24, 33, -6), (32, 40, -8)], [(22, 40, 6), (33, 46, 6), (40, 56, 3)], [(24, 54, 9), (33, 62, 12), (35, 72, 10)], [(23, 47, 7), (15, 54, 0), (11, 63, -3)]]


@form
def sleeper_light():
    def build(m, f):
        l, b = LOOSE[f], (0, 1, .5, 0)[f]
        c = HEART + FLAT @ V((0, 2, 0))
        for k in range(4):
            m.panel(f'light{k}', c, (0, 1, 0), (math.cos(k * TAU / 8), 0, math.sin(k * TAU / 8)), 88 + 10 * b, 88 + 10 * b, '@halo_soft', '@halo_soft')
        m.panel('light_flat', c, (0, 0, -1), (0, 1, 0), 88 + 10 * b, 88 + 10 * b, '@halo_soft', '@halo_soft')
        at = FACE + V((6 * l, 1.6 * b + 20 * l, -7 * l))
        with m.turned(place(at, x=-16 + 10 * l + 1.5 * b, y=-10, z=16 - 16 * l)):
            for s in (1, -1):
                for k, pts in enumerate(ANTLERS):
                    p = V((pts[-1][0] * s, pts[-1][1] + 2, pts[-1][2]))
                    w = (12, 8, 9, 10, 7)[k] * (1 + .15 * b)
                    m.panel(f'tip{s}{k}', p, (0, 1, 0), (0, 0, -1), w, w, '@star', '@star')
                    m.panel(f'tipb{s}{k}', p, (0, 1, 0), (1, 0, 0), w, w, '@star', '@star')
    return frames('the light in the middle of the sleeper, stars on its antlers. .unshaded().seeThrough().frames(4).smooth(). Pivot 8,96,8', 4, build)


# ------------------------------------------------------------------ what the wearer sees of itself: at the edges of its view, rooted there, growing up

@form
def edge_wing():
    def build(m, f):
        for i in range(6):
            a = math.radians((-34 + 12 * i) + (0, 7, -6)[f] * (1 + .1 * i))
            way = V((math.sin(a), math.cos(a), .06 * i))
            m.blade(f'quill{i}', V(((i - 2.5) * 1.3, 0, .3 * i)), way * (17 - abs(i - 2) * 1.6) + V(((i - 2.5) * 1.3, 0, .3 * i)), 3.6, (0, 0, -1), '@feather_long', bend=(.6, 1.6, -.6)[f], parts=3)
        for i in range(6):
            a = math.radians(-30 + 11 * i + (0, 7, -6)[f])
            m.blade(f'cover{i}', V(((i - 2.5) * 1.3, -.5, -.5)), V((math.sin(a), math.cos(a), 0)) * 8.5 + V(((i - 2.5) * 1.3, -.5, -.5)), 3.2, (0, 0, -1), '@feather_mid' if i % 2 else '@feather_small', bend=.4, parts=2)
    return frames("the tip of one's own wing at the edge of one's view. 0 rests, 1 up, 2 down. .frames(3).smooth(). Pivot 8,0,8, seen from the south", 3, build)


def _edge_branch(m, f, looks, fruit=False, long=1.0):
    s = (0, 1)[f] * .7
    line = through([(0, 0, 0), (1.5, 5 * long, 0), (.4 + s, 9.5 * long, .4), (2.4 + s * 1.6, 14 * long, 0)], 6)
    m.root('stem', line, .8, .28, '@root_skin', 5)
    for i in range(7):
        p, side = line[1 + i % 5] if i < 5 else line[-1], (-1) ** i
        q = p + V((side * (2.6 + .4 * i + s * .4), 2.6 + .3 * i, (i % 3 - 1) * .8))
        m.root(f'twig{i}', [p, lerp(p, q, .5) + (0, .3, 0), q], .3, .15, '@root_skin', 3)
        for k in range(2):
            d = unit(V((side * (.5 + .6 * k), 1 - .7 * k + .2 * s, .2)))
            m.leaf(f'leaf{i}{k}', q, q + d * 3.7, 2.3, (0, .2, 1), looks[(i + k) % len(looks)], bend=.5)
    if fruit:
        c = line[3] + V((-1.2, -1.0, .6))
        with m.turned(facing(c, (.2 * s, -1, 0))):
            lathe(m, 'fruit', [(.5, 0), (1.15, .6), (1.3, 1.6), (.9, 2.6), (.3, 3.1)][::-1], '@acorn_glass', 7)
            lathe(m, 'cup', [(1.4, .9), (1.2, .2), (.4, -.3)], '@husk', 7)


@form
def edge_twigs():
    return frames('a twig of the hood at the edge of the view. 0, 1: it sways. .frames(2).smooth(). Pivot 8,0,8', 2, lambda m, f: _edge_branch(m, f, ('@leaf_chestnut', '@leaf_autumn', '@leaf_young')))


@form
def edge_oak():
    return frames('a twig of the oak with a fruit at the edge of the view. 0, 1: it sways. .frames(2).smooth(). Pivot 8,0,8', 2, lambda m, f: _edge_branch(m, f, ('@spray_a', '@spray_c', '@spray_b'), True, 1.15))


@form
def edge_hand():
    m = Thing('a stone hand from above, as one sees it who raises it: the wrist at 8,0,8, its fingers up, the arm below. Pivot 8,0,8')
    m.tube('arm', [(2.0, -38, 0), (.8, -26, 0), (0, -13, 0), (0, -3, 0), (0, 2.6, 0)], lambda t: 3.4 - 1.8 * t ** .7, '@marble_arm', 10, up=(0, 0, 1))
    m.root('climbs', [(2.0 + 3.4 * math.sin(k * .9), -36 + 3.6 * k, 3.2 * math.cos(k * .9)) for k in range(10)], .5, .3, '@root_skin', 4)
    for i in range(8):
        p = V((1.6 + 3.2 * math.sin(i * 1.15 + .4), -34 + 4.4 * i, 3.1 * math.cos(i * 1.15 + .4)))
        m.leaf(f'climbleaf{i}', p, p + V((1.6 * (-1) ** i, 1.4, 1.0)), 2.2, (0, .3, 1), '@leaf_ivy', bend=.4, parts=1)
    fingers(m, 'hand', V((0, 2.4, 0)), (0, 1, 0), (0, 0, 1), 2.7, 1, 'marble', curl=.3, spread=.34)
    m.root('vine', [(1.9, -2, .6), (.4, 0, 1.9), (-1.8, 2.2, .8), (-1.2, 4.6, 1.5), (.8, 6.4, 1.6)], .32, .2, '@root_skin', 4)
    for i, p in enumerate(((.4, 0, 1.9), (-1.8, 2.2, .8), (-1.2, 4.6, 1.5), (.8, 6.4, 1.6))):
        m.leaf(f'leaf{i}', p, V(p) + (1.6 * (-1) ** i, .8, .8), 1.7, (0, .3, 1), '@leaf_ivy', bend=.4, parts=1)
    for i, p in enumerate(((1.2, 1.4, .8), (-1.4, 5.0, .4), (.5, -1.4, 1.2))):
        with m.turned(facing(p, (0, .3, 1), i * 50)):
            ball(m, f'moss{i}', (0, 0, 0), .9, 'moss', 6, 3, .3, i, .5)
    return m


@form
def edge_shell():
    def build(m, f):
        rnd = np.random.RandomState(1001)
        for i, (x, y, w, h, a) in enumerate(((0, 2.0, 6.5, 6.0, 12), (4.6, 5.6, 4.2, 4.6, -24), (-4.0, 6.4, 3.6, 4.0, 30), (.8, 9.2, 2.6, 2.8, -8), (-1.8, 12.4, 1.5, 1.7, 40))):
            k = (0, 1)[f]
            c = V((x + .4 * k * math.sin(i * 2), y + .7 * k * math.cos(i * 1.7), .4 * i))
            with m.turned(place(c, z=a + 7 * k * math.sin(i * 3.1), x=8 * math.sin(i + k), y=10 * math.cos(i * 2 + k))):
                u, v = .1 + .16 * i, .2 + .1 * (i % 3)
                m.panel(f'shard{i}', (0, 0, 0), (0, 1, 0), (0, 0, 1), w, h, ('@shell_inner', u, v, u + .1, v + .2), ('@shell_night', u, v, u + .12, v + .22), .9, 'eggshell')
                m.panel(f'chip{i}', (w * .46, h * .3, 0), (.3, 1, 0), (0, 0, 1), w * .45, h * .5, ('@shell_inner', u, v, u + .05, v + .1), ('@shell_night', u, v, u + .06, v + .1), .85, 'eggshell')
    return frames('pieces of the shell at the edge of the view, pale inside. 0, 1: they drift. .frames(2).smooth(). Pivot 8,0,8', 2, build)
