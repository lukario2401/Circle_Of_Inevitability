"""The backpacks (backpack_1 .. backpack_N): shape, paint and files. One function in TIERS is one tier.

    python3 tools/model_gen/gear/backpack.py                 writes every tier (textures, item models, worn models)
    python3 tools/model_gen/gear/backpack.py --look DIR      pictures only

Measured on the wearer: x = 0 is the middle, y = 0 the hips and y = 12 the shoulders, z = 0 the wearer's back; the bag goes back from there (+z) and the
body is at z -4 .. 0. Parts (client/backpack): pack, flap (opens, hinged at the top), straps (only when worn, they grow over a chestplate), slings (only
in the inventory model), lantern and charm (swing), mote_0 .. (float round the bag).

Another accessory: make its shape in a file like this one, save_mesh(id=<item id>, folder='accessory', name='worn'), and it is drawn on the wearer.
"""
import argparse
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from gear_kit import Gear, Mat, round_view, sheet

HIDE = Mat(['2f190c', '432411', '583118', '6f4021', '86512c', 'a0673b', 'bb8250'], 'leather', .15, .15, .50, .52)
OILED = Mat(['1b100b', '291811', '382218', '493021', '5c3f2c', '735239', '8e6a4b'], 'leather', .15, .16, .50, .50)
MIDNIGHT = Mat(['090b1c', '0f1330', '161c45', '1f285a', '2b3772', '3b4a8c', '5164a8'], 'leather', .13, .17, .50, .46)
STRAP = Mat(['24130a', '361e10', '4a2b18', '5f3a21', '774b2d', '92623d'], 'leather', .18, .22, .4, .48)
NIGHT_STRAP = Mat(['0a0a18', '121329', '1c1e3d', '282b52', '373b69', '4b5083'], 'leather', .18, .2, .4, .5)
BRASS = Mat(['3f290c', '5f4013', '83591d', 'a87829', 'c9983b', 'e2b957', 'f5da8c'], 'cast', .14, .26, .4, .62)
GOLD = Mat(['5a3a0a', '855a14', 'b07f22', 'd4a437', 'edc65a', 'fbe48e', 'fff6c8'], 'cast', .12, .24, .4, .60)
RED = Mat(['3b0d10', '561519', '732025', '8f2d30', 'a83f3f', 'c25a54'], 'cloth', .24, .10, .45, .52, along='x')
CREAM = Mat(['7d6a4a', '9c8660', 'b9a27a', 'd0bc95', 'e3d3b0', 'f2e7cc'], 'cloth', .22, .10, .45, .58, along='x')
ROPE = Mat(['5a4526', '7a6036', '987a48', 'b5965e', 'cfb27c'], 'cloth', .5, .12, .4, .55)
PAPER = Mat(['8c7a55', 'b09c70', 'cdbb8e', 'e3d5ad', 'f3e9cb'], 'cast', .2, .15, .4, .62)
IRON = Mat(['15171b', '202329', '2d3138', '3d424b', '525862', '6d747f'], 'cast', .15, .25, .4, .5)
FLAME = Mat(['d9781c', 'f2a52f', 'ffcb58', 'ffe89a', 'fff9dc'], 'cast', .5, 0, 0, .6, glow=14)
STAR = Mat(['e8a93a', 'ffcf5e', 'ffe795', 'fff6cc', 'ffffff'], 'cast', .4, .1, 0, .6, glow=15)
AZURE = Mat(['2f6fd0', '55a0f0', '8fcbff', 'c8e9ff', 'ffffff'], 'cast', .4, .1, 0, .55, glow=15)
SKY = Mat(['05040f', '0a0820', '120e35', '1c164e', '2a2068'], 'cast', .5, 0, 0, .35, glow=12)
VIOLET = Mat(['1c0f2e', '2a1745', '3a205e', '4d2d79', '664095', '8258b3'], 'cloth', .22, .12, .45, .5)

DENSITY = 3
SEAM = {1: 'b98650', 2: '8f6f49', 3: 'd9b24e'}


def stitched(colour, inset=1, every=(2, 2), sides='tblr'):
    """A seam: a dashed line just inside the edges of a face."""
    def draw(c):
        on, off = every
        for i in range(inset + 1, c.w - inset - 1):
            if (i - inset) % (on + off) < on:
                if 't' in sides:
                    c.dot(i, inset, colour)
                if 'b' in sides:
                    c.dot(i, c.h - 1 - inset, colour)
        for i in range(inset + 1, c.h - inset - 1):
            if (i - inset) % (on + off) < on:
                if 'l' in sides:
                    c.dot(inset, i, colour)
                if 'r' in sides:
                    c.dot(c.w - 1 - inset, i, colour)
    return draw


def harness(g, M, metal, seam):
    """The shoulder straps, as worn: over the shoulders, down the chest, under the arms, with a band across the chest."""
    s = g.part('straps', pivot=(0, 6, -2), item=False)
    for a, b in (((1.55, 3.6, -4.62), (3.05, 12.3, -4.3)), ((1.55, 12.28, -4.62), (3.05, 12.62, .5)), ((1.55, 9.6, .3), (3.05, 12.3, .62)),
                 ((3.0, 3.3, -4.6), (4.45, 4.7, -4.32)), ((4.3, 3.3, -4.6), (4.6, 4.7, .6))):
        for box in s.pair(a, b, M):
            box.draw(('north', 'up'), stitched(seam, 0, (1, 2), 'lr') if b[1] - a[1] > 2 or b[1] > 12.4 else stitched(seam, 0, (1, 2), 'tb'))
    s.box((-1.7, 8.0, -4.58), (1.7, 8.95, -4.34), M)
    s.box((-.6, 7.85, -4.78), (.6, 9.1, -4.5), metal)
    s.box((-.28, 8.15, -4.84), (.28, 8.8, -4.6), M.but(tone=.2))
    s.pair((1.7, 5.2, -4.76), (2.9, 5.95, -4.55), metal)
    r = g.part('slings', pivot=(0, 6, 0))
    r.pair((1.5, 1.4, -.85), (2.9, 9.4, -.5), M)
    r.pair((1.5, 9.2, -.85), (2.9, 9.6, .3), M)
    r.pair((1.5, 1.2, -.85), (2.9, 1.6, .3), M)


def buckle(p, x, y, z, metal, strap, wide=1.5):
    p.box((x - wide / 2 - .3, y - .75, z), (x + wide / 2 + .3, y + .75, z + .35), metal)
    p.box((x - wide / 2 + .15, y - .35, z + .2), (x + wide / 2 - .15, y + .35, z + .42), strap.but(tone=.25))
    p.box((x - .15, y - .4, z + .3), (x + .15, y + .7, z + .52), metal)


def handle(p, y, z, M):
    p.box((-1.5, y + .55, z - .3), (1.5, y + 1.0, z + .3), M)
    p.pair((1.1, y - .2, z - .28), (1.55, y + .75, z + .28), M)


def lantern(g, at, metal):
    """A little storm lantern on a hook; it swings."""
    x, y, z = at
    p = g.part('lantern', pivot=(x, y, z))
    p.box((x - .12, y - 1.0, z - .5), (x + .12, y + .15, z - .3), metal)
    p.box((x - .12, y - 1.0, z + .3), (x + .12, y + .15, z + .5), metal)
    p.box((x - .13, y - .05, z - .5), (x + .13, y + .2, z + .5), metal)
    p.box((x - .55, y - 1.35, z - .55), (x + .55, y - .85, z + .55), metal)
    p.box((x - .9, y - 1.75, z - .9), (x + .9, y - 1.3, z + .9), metal)
    for a in (-1, 1):
        for b in (-1, 1):
            p.box((x + a * .68 - .14, y - 3.6, z + b * .68 - .14), (x + a * .68 + .14, y - 1.7, z + b * .68 + .14), metal)
    p.box((x - .5, y - 3.6, z - .5), (x + .5, y - 1.7, z + .5), FLAME)
    p.box((x - .92, y - 4.15, z - .92), (x + .92, y - 3.55, z + .92), metal)


def traveller(tier=1):
    """Plain hide, two buckled straps, a pocket: what a clerk takes on the steam train."""
    g = Gear('backpack_1', DENSITY)
    M, S, T, seam = HIDE, STRAP, BRASS, SEAM[1]
    p = g.part('pack')
    p.box((-3.5, .8, .3), (3.5, 9.4, 3.9), M).draw(('east', 'west', 'south'), stitched(seam))
    p.box((-3.1, .45, .6), (3.1, 9.0, 3.6), M.but(tone=.42))
    p.box((-3.2, 1.2, .5), (3.2, 8.6, 4.25), M)
    p.box((-2.4, 1.5, 4.1), (2.4, 4.9, 5.4), M).draw(('south', 'east', 'west'), stitched(seam, sides='blr'))
    p.box((-2.6, 3.9, 4.0), (2.6, 5.35, 5.65), M.but(tone=.60)).draw('south', stitched(seam, sides='b'))
    p.box((-.4, 3.5, 5.55), (.4, 4.5, 5.85), T)
    handle(p, 9.9, .9, S)
    f = g.part('flap', pivot=(0, 9.6, .4))
    f.box((-3.75, 9.2, .2), (3.75, 10.0, 4.4), M.but(tone=.60)).draw('up', stitched(seam))
    f.box((-3.75, 6.0, 4.05), (3.75, 9.95, 4.6), M.but(tone=.60)).draw('south', stitched(seam))
    f.box((-3.4, 5.6, 4.1), (3.4, 6.2, 4.55), M.but(tone=.56))
    for x in (-2.0, 2.0):
        f.box((x - .6, 5.0, 4.5), (x + .6, 10.2, 4.85), S)
        f.box((x - .6, 9.9, .5), (x + .6, 10.25, 4.8), S)
        buckle(f, x, 6.1, 4.75, T, S, 1.1)
    harness(g, S, T, seam)
    return g


def expedition(tier=2):
    """Oiled leather and brass, a bedroll, pouches, a lantern: made for ruins."""
    g = Gear('backpack_2', DENSITY)
    M, S, T, seam = OILED, STRAP.but(tone=.6), BRASS, SEAM[2]
    p = g.part('pack')
    p.box((-3.9, .3, .3), (3.9, 9.9, 4.5), M).draw(('east', 'west', 'south'), stitched(seam))
    p.box((-3.5, -.05, .6), (3.5, 9.4, 4.2), M.but(tone=.4))
    p.box((-3.55, .7, .6), (3.55, 9.2, 4.85), M)
    # brass at the corners
    for y in (.1, 9.0):
        p.pair((3.2, y, 3.75), (4.1, y + 1.1, 4.95), T)
        p.pair((3.35, y, .15), (4.1, y + 1.1, 1.0), T)
    # two front pockets
    for x in (-1.75, 1.75):
        p.box((x - 1.45, 1.1, 4.7), (x + 1.45, 4.2, 6.0), M).draw(('south', 'east', 'west'), stitched(seam, sides='blr'))
        p.box((x - 1.6, 3.3, 4.6), (x + 1.6, 4.6, 6.25), M.but(tone=.6)).draw('south', stitched(seam, sides='b'))
        p.box((x - .35, 2.85, 6.15), (x + .35, 3.75, 6.45), T)
    # side pouches
    for box in p.pair((3.85, 1.0, 1.0), (5.5, 5.2, 3.9), M):
        box.draw(('east', 'west', 'south'), stitched(seam, sides='blr'))
    p.pair((3.8, 4.3, .85), (5.7, 5.6, 4.05), M.but(tone=.6))
    p.pair((5.6, 3.8, 2.1), (5.9, 4.8, 2.8), T)
    # the bedroll
    p.prism('x', (11.35, 2.9), 1.62, -4.7, 4.7, RED, sides=8, cap=CREAM, art=spiral)
    for x in (-3.4, 3.4):
        p.prism('x', (11.35, 2.9), 1.68, x - .35, x + .35, CREAM, sides=8)
    for x in (-2.0, 2.0):
        p.prism('x', (11.35, 2.9), 1.86, x - .45, x + .45, S, sides=8)
        buckle(p, x, 11.4, 4.7, T, S, .6)
    # a rolled map in the left pouch, a coil of rope on it, an iron hook for the lantern on the right
    p.prism('y', (-4.75, 1.75), .55, 5.0, 9.4, PAPER, sides=6, caps=(False, True))
    p.prism('y', (-4.75, 1.75), .66, 7.0, 7.7, RED, sides=6, caps=(True, True))
    p.prism('y', (-4.75, 3.2), .45, 5.0, 8.2, PAPER.but(tone=.5), sides=6, caps=(False, True))
    p.box((3.8, 8.7, 2.2), (5.1, 9.1, 2.7), IRON)
    p.box((4.85, 8.3, 2.2), (5.15, 8.9, 2.7), IRON)
    lantern(g, (5.0, 8.45, 2.45), T)
    f = g.part('flap', pivot=(0, 9.9, .4))
    f.box((-4.1, 9.6, .2), (4.1, 10.3, 4.9), M.but(tone=.6)).draw('up', stitched(seam))
    f.box((-4.1, 6.1, 4.65), (4.1, 10.25, 5.2), M.but(tone=.6)).draw('south', stitched(seam))
    for x in (-2.0, 2.0):
        f.box((x - .65, 4.9, 5.1), (x + .65, 9.9, 5.45), S)
        buckle(f, x, 6.6, 5.35, T, S, 1.2)
    f.box((-.85, 7.0, 5.1), (.85, 9.1, 5.5), T).draw('south', lambda c: c.rows(['kkk', 'kkk', '.k.', '.k.'], {'k': '24130a'}, (c.w - 3) // 2, (c.h - 4) // 2))      # a lock
    harness(g, S, T, seam)
    return g


def spiral(c):
    """The end of a rolled blanket."""
    mid = (c.w - 1) / 2
    for y in range(c.h):
        for x in range(c.w):
            dx, dy = abs(x - mid), abs(y - mid)
            r = max(dx, dy, (dx + dy) * .72)
            if c.px[y, x, 3] and int(r + .6) % 2 == 1:
                c.dot(x, y, '8f2d30')


def constellation(c):
    """Stars sewn in gold thread, joined by thin lines."""
    stars = [(.10, .22), (.27, .52), (.40, .20), (.62, .60), (.76, .26), (.92, .50)]
    pts = [(int(u * (c.w - 1)), int(v * (c.h - 1))) for u, v in stars]
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        n = max(abs(x1 - x0), abs(y1 - y0))
        for i in range(1, n):
            if i % 2:
                c.dot(round(x0 + (x1 - x0) * i / n), round(y0 + (y1 - y0) * i / n), '6d79b8')
    for i, (x, y) in enumerate(pts):
        c.dot(x, y, 'fff6cc')
        if i % 2 == 0:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                c.dot(x + dx, y + dy, 'd4a437')


def heavens(c):
    """A strip of sky: stars at random, a little dust between them."""
    rng = np.random.default_rng(5)
    for _ in range(max(2, c.w * c.h // 9)):
        c.dot(rng.integers(c.w), rng.integers(c.h), ['ffffff', '8fcbff', 'ffe795', '6a4fc0'][rng.integers(4)])


def trimmed(colour='edc65a', dark='b07f22'):
    """A line of gold braid along the edge."""
    def draw(c):
        for i in range(c.w):
            c.dot(i, 0, colour if i % 3 else dark)
            c.dot(i, c.h - 1, colour if i % 3 else dark)
        for i in range(c.h):
            c.dot(0, i, colour if i % 3 else dark)
            c.dot(c.w - 1, i, colour if i % 3 else dark)
    return draw


def astral(tier=3):
    """Midnight leather and gold; the flap never quite closes over the sky inside."""
    g = Gear('backpack_3', DENSITY)
    M, S, T, seam = MIDNIGHT, NIGHT_STRAP, GOLD, SEAM[3]
    p = g.part('pack')
    p.box((-3.9, .3, .3), (3.9, 9.4, 4.6), M).draw(('east', 'west', 'south'), stitched(seam))
    p.box((-3.5, -.1, .6), (3.5, 9.0, 4.3), M.but(tone=.38))
    p.box((-3.6, .7, .6), (3.6, 9.0, 5.0), M).draw('south', stitched(seam, sides='blr'))
    p.box((-3.7, 9.2, .5), (3.7, 9.95, 4.85), SKY).draw(('south', 'east', 'west', 'up'), heavens)       # the sky shows under the flap
    # gold feet and corners
    for a in ((3.2, -.1, 3.8), (3.3, -.1, .15)):
        p.pair(a, (4.15, 1.2, a[2] + 1.3), T)
    p.pair((3.75, 1.1, 4.15), (4.08, 9.0, 4.78), T)
    # the pocket, a crescent moon on it
    p.box((-2.6, 1.1, 4.9), (2.6, 5.0, 6.1), M.but(tone=.54)).draw('south', trimmed()).draw('south', lambda c: c.rows(
        ['..SSs.', '.SS...', 'SS....', 'SS....', '.SS..s', '..SSs.'], {'S': 'fbe48e', 's': 'd4a437'}, (c.w - 6) // 2, (c.h - 6) // 2))
    # sides: scroll cases with gold caps, held by a band
    for side in (1, -1):
        for z, top, r in ((1.75, 9.0, .78), (3.45, 7.6, .66)):
            x = side * 4.75
            p.prism('y', (x, z), r, 1.4, top - .9, VIOLET if z < 2 else M.but(tone=.6), sides=8, caps=(False, False))
            p.prism('y', (x, z), r + .14, top - 1.0, top, T, sides=8, caps=(True, True))
            p.prism('y', (x, z), r + .14, .9, 1.6, T, sides=8, caps=(True, True))
            p.box((x - .2, top, z - .2), (x + .2, top + .45, z + .2), AZURE if z < 2 else T)
        p.box((side * 3.8, 3.9, .85), (side * 5.75, 4.8, 4.3), S).draw(('east', 'west', 'south'), stitched(seam, 0, (1, 1), 'tb'))
    # the flap: lifted a little, the constellation on top, gold round it
    f = g.part('flap', pivot=(0, 9.9, .4))
    lift = dict(turn=(-6, 0, 0), about=(0, 9.9, .4))
    f.box((-4.15, 9.9, .2), (4.15, 10.6, 5.0), M.but(tone=.56), **lift).draw('up', constellation).draw('up', trimmed())
    f.box((-4.15, 6.6, 4.9), (4.15, 10.55, 5.45), M.but(tone=.56), **lift).draw('south', constellation).draw('south', trimmed())
    f.box((-2.4, 5.7, 4.95), (2.4, 6.75, 5.4), M.but(tone=.56), **lift).draw('south', trimmed())
    f.box((-1.2, 4.95, 5.0), (1.2, 5.8, 5.35), T, **lift)
    # the clasp: a star with eight points, a sapphire in it
    y, z = 7.0, 5.4
    for turn, long, mat in ((0, 2.1, T), (45, 1.35, T.but(tone=.48))):
        for quarter in (0, 90):
            f.box((-long, y - .36, z - .1), (long, y + .36, z + (.55 if turn == 0 else .42)), mat, turn=(-6, 0, turn + quarter), about=(0, y, z))
    f.box((-.75, y - .75, z + .2), (.75, y + .75, z + .75), T.but(tone=.75), turn=(-6, 0, 45), about=(0, y, z))
    f.box((-.48, y - .48, z + .4), (.48, y + .48, z + 1.0), AZURE, turn=(-6, 0, 45), about=(0, y, z))
    # a gold crescent for a handle
    for a, b in (((10.5, -1.9), (11.7, -1.55)), ((11.6, -1.65), (12.2, -.7)), ((12.2, -.8), (12.2, .8)), ((12.2, .7), (11.6, 1.65)), ((11.7, 1.55), (10.5, 1.9))):
        (y0, x0), (y1, x1) = a, b
        long, turn = math.hypot(x1 - x0, y1 - y0) + .3, math.degrees(math.atan2(y1 - y0, x1 - x0))
        f.box(((x0 + x1) / 2 - long / 2, (y0 + y1) / 2 - .3, 3.1), ((x0 + x1) / 2 + long / 2, (y0 + y1) / 2 + .3, 3.75), T, turn=(0, 0, turn), about=((x0 + x1) / 2, (y0 + y1) / 2, 3.4))
    for i, (x, y, z, mat) in enumerate(((-3.6, 12.2, 5.4, AZURE), (3.9, 11.5, 6.2, STAR), (5.9, 6.6, 6.6, AZURE), (-5.8, 5.0, 6.9, STAR))):
        m = g.part(f'mote_{i}', pivot=(x, y, z))
        m.box((x - .15, y - .62, z - .15), (x + .15, y + .62, z + .15), mat)
        m.box((x - .45, y - .15, z - .14), (x + .45, y + .15, z + .14), mat)
        m.box((x - .14, y - .14, z - .45), (x + .14, y + .14, z + .45), mat)
    # a small charm on a chain
    p.box((-.2, 4.95, 5.35), (.2, 5.4, 6.4), T)
    harness(g, S, T, seam)
    return g


TIERS = {1: traveller, 2: expedition, 3: astral}

DISPLAY = {
    'gui': {'rotation': [22, 212, 0], 'translation': [0, -.25, 0], 'scale': [.80, .80, .80]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [.55, .55, .55]},
    'fixed': {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [.85, .85, .85]},
    'head': {'rotation': [0, 180, 0], 'translation': [0, 12, 0], 'scale': [.8, .8, .8]},
    'thirdperson_righthand': {'rotation': [70, 180, 0], 'translation': [0, 1.5, 2.5], 'scale': [.5, .5, .5]},
    'thirdperson_lefthand': {'rotation': [70, 180, 0], 'translation': [0, 1.5, 2.5], 'scale': [.5, .5, .5]},
    'firstperson_righthand': {'rotation': [6, 212, 0], 'translation': [1.5, 1.5, 0], 'scale': [.55, .55, .55]},
    'firstperson_lefthand': {'rotation': [6, 212, 0], 'translation': [1.5, 1.5, 0], 'scale': [.55, .55, .55]},
}


def views(g, size=(420, 420)):
    held = g.quads(parts=[n for n in g.parts if n != 'straps'])
    worn = g.quads(parts=[n for n in g.parts if n != 'slings'])
    out = [round_view(held, g.image, yaw, pitch, size) for yaw, pitch in ((180, 6), (145, 22), (220, 22), (90, 4), (-90, 4), (180, 60))]
    return out + [round_view(worn, g.image, yaw, pitch, size) for yaw, pitch in ((25, 15), (0, 5))]


def main():
    p = argparse.ArgumentParser()
    p.add_argument('--look')
    p.add_argument('--tiers', default=','.join(map(str, TIERS)))
    a = p.parse_args()
    for tier in map(int, a.tiers.split(',')):
        g = TIERS[tier]()
        g.paint()
        print(f'backpack_{tier}: {len(g.boxes())} boxes, {sum(len(b.mats) for b in g.boxes())} faces, texture {g.image.size}')
        if a.look:
            os.makedirs(a.look, exist_ok=True)
            sheet(views(g), 4).save(os.path.join(a.look, f'backpack_{tier}.png'))
        else:
            g.save_texture()
            g.save_item(DISPLAY, offset=(8, 2.5, 5.5))
            g.save_mesh(folder='accessory', name='worn', leave=('slings',))


if __name__ == '__main__':
    main()
