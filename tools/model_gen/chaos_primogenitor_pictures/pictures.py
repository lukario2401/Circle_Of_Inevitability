"""The small pictures of the Chaos Primogenitor pathway (textures/gui/chaos_primogenitor).

python3 tools/model_gen/chaos_primogenitor_pictures/pictures.py src/main/resources/assets/circle_of_inevitability [folder for a contact sheet]

  32x32, for menus and lists:
  child, child_small, child_cradle, seed, sprout, ripe, circle, lands, nest, egg, universe     what is yours, for the Cradle
  order_fight, order_guard, order_stay     what a child can be told
  herb_ID, bottle_ID                       what grows and what is made of it (the items of the same: items.py)
  word_ID                                  the five of Evil Word, each on a blot of ink with thorns
  summon_ID, paramita_ID, nature_ID, world_ID, sin_ID     who comes, which wilderness, which god, what the world does, what is corrupted

  16x16, for beside the hotbar and over a head, pixel by pixel (HAND, open_wound, weakening):
  life, life_full, life_low, second_heart, cowed, open_wound, stands_on, weakening_1, weakening_2, weakening_3

To add one: a function under @picture_of('herb_ID') (drawn with an Ink in 16 x 16 units, new() gives one 32 pixels wide), or a grid in HAND.
"""
import math
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
if HERE not in sys.path:
    sys.path.insert(0, HERE)

from brush import *  # noqa: E402,F403
from brush import (BARK, BLEACHED, BONE, CHESTNUT, CLOTH, COS, FLAME, FROST, GOLD, INK, IRON, LEAF, MOSS, NIGHT, OAK, OLD_RED, RED_GLASS, SEA, SHELL, SIN, SKIN, SKY,  # noqa: E402
                   SOIL, SPRING, STONE, TAU, VIOLET, WHITE, Ink, alpha, around, arrow, bent_arrow, black_fire, blur, bolt, both, candle, dots, edge, egg, eyes, feather, figure, flame, flat,
                   glow, grid, hand, inside, leaf, leaf_lit, lit, moved, oak_leaf, over, person, picture, ramp, rgb, root, seed, shell_half, smooth, somebody, spring_flame, sprig, stack,
                   star, under, under_, without)

PICTURE = {}


def picture_of(name):
    def take(fn):
        def draw():
            layers = fn(lambda: Ink(32))
            return layers if isinstance(layers, Image.Image) else stack(*layers)
        PICTURE[name] = draw
        return fn
    return take


def shine(mask, r=1.5, color=SPRING[2], strength=.7):
    """A glow round a thing that lies on nothing."""
    return glow(mask, r, color, strength)


def twinkle(new, x, y, r=1.5, color=WHITE, light=SPRING[2], thin=.28, points=4):
    s = star(new(), x, y, r, thin, points)
    return stack(shine(s.mask, 1.2, light, .6), flat(np.clip(s.mask * 1.2, 0, 1), color))


# ------------------------------------------------------------------ what is yours

def _child(new, x, y, k, look='FBFFD0', wood=('3A2412', '6E4826', 'A8763F', 'E2B47C')):
    """A small somebody of bark and leaves, about 13 high at k 1; (x, y): the middle of its head."""
    at = lambda pts: [(x + a * k, y + b * k) for a, b in pts]
    coat = new().poly(at([(-2.6, 2.6), (2.6, 2.6), (3.6, 7.6), (2.0, 6.9), (1.0, 8.0), (0, 7.0), (-1.0, 8.0), (-2.0, 6.9), (-3.6, 7.6)]))
    legs = new().line(at([(-1.2, 6.8), (-1.3, 9.2)]), 1.2 * k).line(at([(1.2, 6.8), (1.3, 9.2)]), 1.2 * k)
    arms = new().line(at([(-2.4, 3.6), (-4.0, 5.8)]), 1.1 * k).line(at([(2.4, 3.6), (4.0, 5.8)]), 1.1 * k)
    head = new().blob(at([(0, -3.2), (2.9, -2.4), (3.7, .2), (2.8, 2.6), (0, 3.4), (-2.8, 2.6), (-3.7, .2), (-2.9, -2.4)]))
    e = new().oval(x - 1.5 * k, y + .3 * k, .72 * k, .95 * k).oval(x + 1.5 * k, y + .3 * k, .72 * k, .95 * k)
    grain = new().curve(at([(-2.2, -2.0), (-1.0, -1.6), (.4, -2.2)]), .4 * k).curve(at([(1.6, 2.4), (2.4, 1.6), (2.8, .6)]), .4 * k)
    return stack(sprig(new, x, y - 2.8 * k, 1.05 * k, 0, SPRING, 56), over(lit(both(legs.mask, arms.mask), *wood)), over(lit(coat.mask, *LEAF, r=1.0)), over(lit(head.mask, *wood, r=1.4), flat(grain.mask, wood[0], .8)), shine(e.mask, .9, SPRING[2], .6), flat(
        np.clip(e.mask * 1.4, 0, 1), look))


@picture_of('child')
def child(new):
    """Grown, and it has your eyes."""
    return _child(new, 8, 6.6, .98)


@picture_of('child_small')
def child_small(new):
    """Just out of the fruit."""
    back = new().oval(8, 10.6, 6.2, 2.6)
    cup = new().poly([(1.6, 10.6), (3.0, 12.0), (4.4, 10.8), (6.2, 12.4), (8, 11.0), (9.8, 12.4), (11.6, 10.8), (13.0, 12.0), (14.4, 10.6)] + smooth([(14.4, 10.6), (12.8, 14.2), (8, 15.6), (3.2, 14.2), (1.6, 10.6)], 6))
    head = new().blob([(8, 3.6), (11.2, 4.4), (12.2, 7.4), (11.0, 10.4), (8, 11.2), (5.0, 10.4), (3.8, 7.4), (4.8, 4.4)])
    e = new().oval(6.3, 7.8, .85, 1.1).oval(9.7, 7.8, .85, 1.1)
    hands = new().dot(4.4, 10.6, .95).dot(11.6, 10.6, .95)
    wood = ('3A2412', '6E4826', 'A8763F', 'E2B47C')
    return shine(back.mask, 1.5, SPRING[2], .4), over(lit(back.mask, '7A4A12', 'C88A30', 'F0C860', 'FFF8D0')), sprig(new, 8, 4.2, 1.15, 0, SPRING, 56), over(lit(head.mask, *wood, r=1.5)), shine(e.mask, .9, SPRING[2], .6), flat(np.clip(e.mask * 1.4, 0, 1), 'FBFFD0'), over(
        lit(cup.mask, '7A4A12', 'C88A30', 'F0C860', 'FFF8D0', r=1.7)), over(lit(hands.mask, *wood))


@picture_of('child_cradle')
def child_cradle(new):
    """Kept for good."""
    rockers = new().curve([(.9, 12.2), (4.2, 14.5), (8, 15.2), (11.8, 14.5), (15.1, 12.2)], 1.3)
    tub, rim = new().poly([(2.2, 10.0), (13.8, 10.0), (12.6, 13.8), (3.4, 13.8)]), new().line([(1.8, 10.0), (14.2, 10.0)], 1.25)
    slats = new()
    for x in (4.6, 6.9, 9.1, 11.4):
        slats.line([(x, 10.8), (x + (8 - x) * .12, 13.6)], .5)
    head = new().blob([(8, 3.4), (11.2, 4.2), (12.2, 7.0), (11.6, 10.2), (4.4, 10.2), (3.8, 7.0), (4.8, 4.2)])
    lids = new().curve([(5.0, 6.7), (6.1, 7.7), (7.2, 6.7)], .7).curve([(8.8, 6.7), (9.9, 7.7), (11.0, 6.7)], .7)
    return sprig(new, 8, 4.0, 1.1, 0, SPRING, 56), over(lit(head.mask, '3A2412', '6E4826', 'A8763F', 'E2B47C', r=1.4), flat(np.clip(lids.mask * 1.3, 0, 1), NIGHT)), over(lit(rockers.mask, *CHESTNUT)), over(lit(tub.mask, *CHESTNUT, r=1.2), flat(slats.mask, CHESTNUT[0]), lit(rim.mask, *CHESTNUT))


@picture_of('seed')
def seed_(new):
    """It is awake already."""
    m = seed(new(), 8, 9.2, 2.35, 8)
    c = new().line(moved([(.1, -1.7), (.6, -.6), (-.3, .3), (.2, 1.4)], 8, 9.2, 2.35, 8), 1.0)
    return shine(m.mask, 1.6, SPRING[2], .5), over(leaf_lit(new, 8.8, 3.4, 4.0, 1.25, 62)), over(lit(m.mask, *CHESTNUT, r=1.7), flat(under_(c), CHESTNUT[0], .9), flat(np.clip(c.mask * 1.3, 0, 1), 'F4FFB0'))


@picture_of('sprout')
def sprout(new):
    """Roots, two leaves, and a bud that is still shut."""
    roots = new()
    for pts in (((7.4, 12.0), (5.6, 13.4), (4.6, 15.4)), ((8.2, 12.4), (8.2, 14.0), (7.4, 15.6)), ((9.0, 12.0), (10.8, 13.2), (11.8, 15.2))):
        root(roots, pts, 1.0, .4)
    m = seed(new(), 8.1, 11.0, 1.05, 0)
    stalk = new().curve([(8.1, 9.6), (7.8, 7.6), (8.2, 5.4)], .95)
    bud = new().blob([(8.2, 1.0), (9.9, 3.0), (9.7, 5.0), (8.2, 6.0), (6.7, 5.0), (6.5, 3.0)])
    seam = new().line([(8.2, 1.6), (8.0, 3.4), (8.4, 5.4)], .5)
    return over(lit(roots.mask, *SHELL)), over(lit(stalk.mask, *LEAF)), over(leaf_lit(new, 8.0, 8.6, 5.4, 1.5, -66)), over(leaf_lit(new, 8.0, 7.8, 5.4, 1.5, 64)), over(lit(m.mask, *CHESTNUT)), shine(bud.mask, 1.4, SPRING[2], .6), over(lit(bud.mask, *SPRING, r=1.1), flat(seam.mask, '4A5E12'))


@picture_of('ripe')
def ripe(new):
    """A closed fruit. It moves."""
    stalk = new().curve([(8, 4.4), (8.2, 2.6), (9.6, 1.0)], 1.1)
    m = new().blob([(8, 3.4), (11.2, 4.4), (13.2, 8.2), (12.4, 12.4), (8, 15.0), (3.6, 12.4), (2.8, 8.2), (4.8, 4.4)])
    slit = new().poly(smooth([(6.7, 9.2), (7.6, 6.2), (8.8, 5.4), (9.3, 9.0), (8.6, 12.4), (7.4, 11.6)], 5, closed=True))
    e = new().dot(8.1, 8.9, .8)
    calyx = new()
    for a in (-78, -34, 34, 78):
        leaf(calyx, 8, 3.6, 3.6, 1.0, 180 + a)
    wob = new().arc(8, 9.2, 7.2, 6.6, 160, 200, .6).arc(8, 9.2, 7.2, 6.6, -20, 20, .6)
    return flat(wob.mask, SPRING[2], .9), shine(m.mask, 1.3, SPRING[2], .5), over(lit(stalk.mask, *BARK)), over(lit(m.mask, '7A4A12', 'C88A30', 'F0C860', 'FFF8D0', r=1.8), flat(under_(slit), '6A4A10', .9), flat(np.clip(slit.mask * 1.4, 0, 1), '1C1606')), shine(e.mask, 1.0, SPRING[2], .9), flat(
        np.clip(e.mask * 1.4, 0, 1), 'F8FFC4'), over(lit(calyx.mask, *LEAF))


@picture_of('circle')
def circle(new):
    """Red thread, five candles, seen from above."""
    floor, ring = new().dot(8, 8.4, 7.0), new().oval(8, 8.4, 6.2, width=1.05).oval(8, 8.4, 2.3, width=.62)
    tips = [around(8, 8.4, 6.2, a * 72 - 90) for a in range(5)]
    ring.line([tips[i * 2 % 5] for i in range(6)], .78)
    out = []
    for x, y in tips:
        out += [over(lit(new().dot(x, y, 1.15).mask, *SHELL)), spring_flame(new, x, y - .5, .34, FLAME)]
    s = twinkle(new, 8, 8.4, 1.9)
    return over(lit(floor.mask, '100406', '1E090C', '2C1014')), flat(np.clip(ring.mask * 1.35, 0, 1), 'D8404E'), s, *out


@picture_of('lands')
def lands(new):
    """A piece of ground with an eye in it."""
    threads = new()
    for pts in (((4.0, 9.4), (3.2, 11.4), (4.2, 13.4)), ((6.6, 11.4), (6.0, 13.4), (6.8, 15.6)), ((9.4, 11.4), (10.0, 13.4), (9.2, 15.4)), ((12.0, 9.4), (12.9, 11.2), (12.0, 13.2))):
        root(threads, pts, 1.3, .5)
    clod = new().poly(smooth([(1.0, 5.6), (2.6, 9.2), (5.2, 11.6), (8, 13.0), (10.8, 11.6), (13.4, 9.2), (15.0, 5.6)], 5))
    turf = new().blob([(.8, 5.4), (3.2, 4.0), (8, 3.5), (12.8, 4.0), (15.2, 5.4), (13.4, 6.7), (11.8, 6.2), (10.4, 7.3), (8.8, 6.3), (7.2, 7.1), (5.6, 6.3), (4.2, 7.3), (2.6, 6.4)])
    for x, y, a in ((3.2, 4.8, -14), (5.6, 4.4, 8), (10.4, 4.4, -8), (12.8, 4.8, 16)):
        turf.poly(moved([(-.65, .4), (0, -2.6), (.65, .4)], x, y, 1, a))
    lid = smooth([(-3.2, 0), (-1.6, -1.45), (0, -1.8), (1.6, -1.45), (3.2, 0)])
    white = new().poly([(8 + p, 9.4 + q) for p, q in lid] + [(8 + p, 9.4 - q * .9) for p, q in reversed(lid)])
    iris, slit = new().dot(8, 9.3, 1.4), new().oval(8, 9.3, .5, 1.15)
    return over(lit(threads.mask, '8E1B2B', 'D04A56', 'FFB8AA')), over(lit(clod.mask, '2E1C12', '573822', '86603C', 'BC9264', r=1.6)), over(lit(turf.mask, *LEAF)), candle(new, 8, 4.8, 1.9, 1.5, k=1.05), under(white.mask), lit(white.mask, *SHELL), inside(
        stack(under(iris.mask, .7), lit(iris.mask, *RED_GLASS), flat(slit.mask, NIGHT)), white.mask)


def _twigs(new, y=11.0, k=1.0, seed_no=0):
    """A nest's rim from a little above, its middle at (8, y)."""
    out = []
    for i, (a, b, c, d) in enumerate(((-6.8, -.6, 6.4, 1.6), (-6.2, 1.4, 6.9, -.4), (-5.4, 2.6, 5.8, 2.0), (-6.6, .4, 5.0, 3.2), (-4.6, 3.6, 6.4, .8), (-3.6, 4.2, 4.0, 3.8))):
        m = new().curve([(8 + a * k, y + b * k), (8 + (a + c) / 2 * k, y + ((b + d) / 2 + 1.5) * k), (8 + c * k, y + d * k)], 1.25 * k)
        out.append(over(lit(m.mask, *(CHESTNUT if i % 2 else ('4A2814', '8A5228', 'BC7C4E', 'F4C898'))), line='1E0E06'))
    return stack(*out)


@picture_of('nest')
def nest(new):
    """Where somebody was born: twigs, and the shell they left."""
    back, hole = new().oval(8, 9.2, 6.6, 3.2), new().oval(8, 9.4, 5.4, 2.3)
    cup = new().poly([(4.0, 5.4), (5.2, 6.8), (6.6, 4.8), (7.8, 6.6), (9.4, 4.4), (10.6, 6.4), (12.0, 5.2)] + smooth([(12.0, 5.2), (11.9, 9.2), (8, 12.0), (4.1, 9.2), (4.0, 5.4)], 6))
    inner = new().poly([(4.6, 5.6), (5.2, 6.8), (6.6, 4.8), (7.8, 6.6), (9.4, 4.4), (10.6, 6.4), (11.6, 5.6), (11.0, 3.6), (8, 2.8), (5.0, 3.6)])
    bit = new().poly([(13.0, 5.2), (14.8, 4.4), (14.6, 6.6)])
    return over(lit(back.mask, *CHESTNUT), flat(hole.mask, '241208')), shine(inner.mask, 1.2, SPRING[2], .5), over(lit(inner.mask, '4A5E12', '7E961E', 'B8D444', r=1.0)), over(lit(cup.mask, *SHELL, r=1.7)), over(lit(bit.mask, *SHELL)), _twigs(new, 10.4)


@picture_of('egg')
def egg_(new):
    """Held by roots, and there is a star in the crack."""
    m = egg(new(), 8, 7.0, 2.45)
    crack = new().poly([(8.4, 3.2), (9.4, 5.0), (8.8, 5.8), (10.6, 7.2), (9.0, 8.2), (8.6, 10.6), (7.2, 8.6), (5.6, 7.6), (7.2, 6.4), (7.0, 5.0)])
    hold = []
    for pts, w in ((((8, 15.4), (4.6, 14.6), (2.2, 11.6), (2.6, 8.4)), 1.9), (((8, 15.4), (11.4, 14.6), (13.8, 11.6), (13.4, 8.4)), 1.9), (((7.4, 15.0), (5.6, 13.0), (5.2, 10.8)), 1.3), (((8.6, 15.0), (10.4, 13.0), (10.8, 10.8)), 1.3), (((8, 15.2), (8.2, 13.6), (7.8, 12.2)), 1.2)):
        hold.append(over(lit(root(new(), pts, w, .4).mask, *CHESTNUT)))
    return shine(m.mask, 1.4, SPRING[2], .4), over(lit(m.mask, *SHELL, r=1.8), flat(np.clip(crack.mask * 1.4, 0, 1), '141808')), twinkle(new, 8.1, 7.0, 2.4), *hold


@picture_of('universe')
def universe(new):
    """The one after this one."""
    v, u = (np.mgrid[0:32, 0:32] + .5) / 2
    dx, dy = u - 8, (v - 8) * 1.3
    q, a = np.hypot(dx, dy), np.arctan2(dy, dx)
    arm = .5 + .5 * np.cos(2 * a - 4.0 * np.log(q + .25))
    dense = np.clip(np.exp(-(q / 3.2) ** 2) * .75 + arm ** 2.2 * np.exp(-(q / 5.8) ** 2.4) * 1.05, 0, 1)
    ball = new().dot(8, 8, 6.7)
    dust = new().dot(4.0, 4.6, .36).dot(12.2, 4.8, .3).dot(11.8, 12.0, .36).dot(4.8, 12.0, .3).dot(8.8, 2.8, .28)
    crack = new().poly([(8.8, .9), (10.4, 2.4), (9.6, 3.0), (11.0, 4.6), (8.8, 3.6), (9.4, 2.6), (8.0, 1.6)])
    return shine(ball.mask, 1.4, SPRING[2], .45), over(picture(ramp(dense, '0C0A20', '342E78', '8A5AC0', 'F0B0D0', 'FFF4C8', WHITE), ball.mask), line='F1E6CF'), flat(np.clip(dust.mask * 1.6, 0, 1), WHITE), flat(np.clip(star(new(), 8, 8, 4.0, .16).mask * 1.2, 0, 1), WHITE)


# ------------------------------------------------------------------ what a child is told

@picture_of('order_fight')
def order_fight(new):
    """A stick is a sword."""
    out = []
    for s in (-1, 1):
        at = lambda pts: moved(pts, 8, 8.6, 1, s * 42)
        m = new().poly(at([(-1.0, 3.4), (-1.0, -6.0), (0, -8.2), (1.0, -6.0), (1.0, 3.4)]))
        keen, grip, guard = new().line(at([(s * .55, 2.8), (s * .55, -5.8)]), .5), new().line(at([(0, 4.2), (0, 6.6)]), 1.6), new().line(at([(-2.4, 3.6), (2.4, 3.6)]), 1.3)
        out.append(over(lit(m.mask, *IRON), flat(keen.mask, WHITE, .8), lit(grip.mask, *CHESTNUT), lit(guard.mask, *LEAF)))
    return *out, sprig(new, 8, 4.6, 1.1, 0, SPRING, 56)


@picture_of('order_guard')
def order_guard(new):
    """Nobody comes past."""
    m = new().poly(smooth([(8, 2.4), (13.4, 3.8), (13.0, 9.4), (8, 15.2)], 6) + smooth([(8, 15.2), (3.0, 9.4), (2.6, 3.8), (8, 2.4)], 6))
    inner = new().poly(smooth([(8, 4.2), (11.7, 5.2), (11.3, 9.0), (8, 13.0)], 6) + smooth([(8, 13.0), (4.7, 9.0), (4.3, 5.2), (8, 4.2)], 6))
    boards = new().line([(6.2, 4.0), (6.4, 11.4)], .5).line([(9.8, 4.0), (9.6, 11.4)], .5)
    return over(lit(m.mask, *IRON, r=1.2), lit(inner.mask, *CHESTNUT, r=1.2), inside(flat(boards.mask, CHESTNUT[0]), inner.mask)), sprig(new, 8, 11.0, 1.55, 0, SPRING, 50)


@picture_of('order_stay')
def order_stay(new):
    """Rooted, until told otherwise."""
    roots = new()
    for pts in (((7.0, 11.0), (4.6, 12.0), (2.0, 14.8)), ((7.6, 11.6), (6.4, 13.4), (6.0, 15.6)), ((8.6, 11.6), (9.8, 13.4), (10.2, 15.6)), ((9.0, 11.0), (11.4, 12.0), (14.0, 14.8))):
        root(roots, pts, 1.7, .4)
    stump = new().poly([(4.6, 5.4), (11.4, 5.4), (11.0, 9.0), (12.0, 12.4), (4.0, 12.4), (5.0, 9.0)])
    top, rings = new().oval(8, 5.6, 3.6, 1.5), new().oval(8, 5.6, 2.2, .85, width=.42)
    lines = new().line([(6.4, 7.8), (6.2, 11.8)], .5).line([(9.6, 7.8), (9.9, 11.8)], .5)
    ground = new().blob([(1.2, 14.0), (8, 12.6), (14.8, 14.0), (8, 15.6)])
    return over(lit(ground.mask, *MOSS)), over(lit(both(stump.mask, roots.mask), *OAK, r=1.5), flat(lines.mask, OAK[0])), over(lit(top.mask, '8A6A3E', 'CCA468', 'F0D49A', 'FFF2CC'), flat(rings.mask, '8A6A3E')), sprig(new, 8, 5.6, 1.1, 0, SPRING, 56)


# ------------------------------------------------------------------ herbs

@picture_of('herb_scorpionwort')
def scorpionwort(new):
    """It curls over, and there is something at the end."""
    tail = smooth([(5.6, 14.8), (5.0, 11.4), (5.6, 7.2), (8.0, 3.6), (11.2, 3.4), (12.6, 6.2)], 8)
    m = new()
    for i in range(0, len(tail), 4):
        m.dot(*tail[i], 1.55 - .55 * i / len(tail))
    m.line(tail, lambda t: 2.2 - 1.1 * t)
    sting = new().poly(smooth([(11.5, 5.8), (13.7, 5.8), (13.6, 8.0), (10.6, 10.4)], 5) + smooth([(10.6, 10.4), (11.9, 8.4), (11.5, 5.8)], 5))
    drop = new().drop(10.2, 11.0, .62)
    joints = new()
    for i in (8, 15, 22, 29, 36):
        (x, y), (x2, y2) = tail[i], tail[i + 2]
        d = math.hypot(x2 - x, y2 - y)
        joints.line([(x - (y2 - y) / d * 1.2, y + (x2 - x) / d * 1.2), (x + (y2 - y) / d * 1.2, y - (x2 - x) / d * 1.2)], .45)
    return over(leaf_lit(new, 5.4, 13.0, 5.0, 1.3, -72, MOSS)), over(leaf_lit(new, 5.4, 13.4, 5.6, 1.4, 66, MOSS)), over(lit(m.mask, '3A3A10', '74741E', 'B4B43A', 'F0F08A', r=1.0), inside(flat(joints.mask, '3A3A10'), m.mask)), over(lit(sting.mask, *VIOLET)), over(lit(drop.mask, '8E1B2B', 'D8E85A', 'FFFFC0'))


@picture_of('herb_motherwort')
def motherwort(new):
    """A tall stalk that climbs through three wreaths of flowers."""
    stalk = new().curve([(7.4, 15.8), (8.2, 11.0), (7.8, 6.0), (8.0, 1.6)], 1.0)
    pink = ('7A3A5E', 'C47AA0', 'F0B4D0', 'FFF0F8')
    out = [over(lit(stalk.mask, *LEAF))]
    for y, l in ((15.0, 7.6), (10.6, 6.4), (6.2, 4.6)):
        for s in (-1, 1):
            out.append(over(leaf_lit(new, 8, y, l, 1.35, s * 58)))
    for y in (11.0, 6.6, 2.4):
        for x, d in ((-1.0, -.7), (1.0, -.7), (-2.0, .3), (2.0, .3), (0, .7)):
            out.append(over(lit(new().dot(8 + x, y + d, 1.12).mask, *pink, r=.8), line='4A1E38'))
    return out


@picture_of('herb_ironbark')
def ironbark(new):
    """Two strips of bark that ring when they fall."""
    a = new().poly([(3.0, 14.0), (2.4, 11.0), (3.4, 7.6), (3.0, 4.2), (4.6, 1.6), (7.4, 1.2), (8.6, 3.4), (8.0, 7.0), (8.8, 10.6), (7.6, 14.6), (5.2, 15.2)])
    b = new().poly([(8.8, 15.0), (9.6, 11.6), (9.0, 8.6), (10.4, 5.4), (12.6, 4.6), (13.8, 7.0), (13.2, 10.4), (13.8, 13.4), (11.6, 15.4)])
    grooves, plates = new(), new()
    for pts in (((4.4, 13.8), (4.0, 10.6), (4.8, 7.2), (4.6, 3.2)), ((6.4, 14.2), (6.6, 10.8), (6.0, 7.4), (6.8, 2.6)), ((10.6, 14.6), (11.0, 11.4), (10.6, 8.4), (11.6, 5.8)), ((12.2, 14.4), (12.4, 11.0), (12.4, 7.4))):
        grooves.curve(pts, .6)
    plates.poly([(5.0, 5.2), (6.2, 4.6), (6.0, 7.0), (5.0, 7.4)]).poly([(4.4, 10.6), (6.0, 10.0), (6.2, 12.4), (4.6, 12.8)]).poly([(11.0, 9.2), (12.2, 8.8), (12.1, 11.4), (11.2, 11.6)])
    band = new().curve([(2.2, 9.2), (8, 10.2), (14.2, 9.4)], 1.0)
    return over(lit(b.mask, *BARK, r=1.4), inside(flat(grooves.mask, '140C08'), b.mask)), over(lit(a.mask, '2E2620', '584A3E', '867462', 'CBB79C', r=1.5), inside(flat(grooves.mask, '1E1610'), a.mask)), lit(plates.mask, '5A626A', '98A2A8', 'F2F8F8'), over(lit(band.mask, *RED_GLASS), line='2A040C')


@picture_of('herb_red_poppy')
def red_poppy(new):
    """It is far too red."""
    stalk = new().curve([(8.8, 15.6), (8.2, 12.4), (8.6, 8.6)], .95)
    back, front = new(), new()
    for a in (-150, -90, -30):
        back.oval(*around(8.3, 5.8, 2.7, a), 2.7, 2.5)
    for a in (150, 30, 90):
        front.oval(*around(8.3, 6.0, 2.4, a), 2.7, 2.2)
    folds = new().curve([(5.6, 7.4), (6.8, 8.2), (7.4, 9.6)], .45).curve([(11.0, 7.4), (9.9, 8.2), (9.2, 9.6)], .45).curve([(5.6, 3.2), (6.8, 4.2), (7.4, 5.0)], .45).curve([(11.0, 3.2), (9.8, 4.2), (9.2, 5.0)], .45)
    heart_, ring = new().dot(8.3, 6.2, 1.6), new()
    for a in range(0, 360, 45):
        ring.dot(*around(8.3, 6.2, 1.35, a), .3)
    red = ('5A0C14', 'A81E26', 'DC3C38', 'FFA090')
    return over(lit(stalk.mask, *LEAF)), over(leaf_lit(new, 8.5, 13.6, 5.4, 1.2, -70)), over(leaf_lit(new, 8.5, 12.4, 4.4, 1.1, 62)), over(lit(back.mask, *red, r=1.4)), over(lit(front.mask, *red, r=1.4), flat(folds.mask, red[0], .7)), over(lit(heart_.mask, '0A0A0A', '1C2016', '36402C'), flat(np.clip(ring.mask * 1.4, 0, 1), GOLD[2]))


@picture_of('herb_nest')
def herb_nest(new):
    """Not a herb, but it cooks like one."""
    back, hole = new().oval(8, 8.4, 6.6, 3.2), new().oval(8, 8.6, 5.3, 2.2)
    eggs = [over(lit(egg(new(), x, y, k, a).mask, *SHELL, r=1.0)) for x, y, k, a in ((5.6, 7.4, 1.0, -18), (10.6, 7.6, 1.0, 20), (8.1, 7.0, 1.2, 0))]
    return over(lit(back.mask, *CHESTNUT), flat(hole.mask, '241208')), shine(new().oval(8, 7, 4, 2).mask, 1.4, SPRING[2], .5), *eggs, _twigs(new, 9.8), over(leaf_lit(new, 13.4, 9.8, 3.4, 1.0, 40))


# ------------------------------------------------------------------ bottles

def _glass(new, outline, liquid, level, glass=('6E8A90', 'A8C4C6', 'E0F0EE', WHITE), shrink=.9):
    """A bottle from its outline: glass, and a liquid in it up to y = level."""
    outer = new().poly(outline)
    core = np.clip((blur(outer.mask, .9) - .66) * 4.5, 0, 1)
    v = (np.mgrid[0:32, 0:32][0] + .5) / 2
    fill = core * np.clip((v - level) * 2, 0, 1)
    top = core * (np.abs(v - level - .25) < .5)
    return over(lit(outer.mask, *glass, r=1.0), flat(core, '1C2426', .45), lit(fill, *liquid, r=1.5), flat(top, liquid[3], .75))


@picture_of('bottle_scorpion_poison')
def scorpion_poison(new):
    """A thin vial, and a stopper with a sting."""
    b = [(6.3, 5.6), (9.7, 5.6), (9.9, 13.2), (9.2, 14.8), (8, 15.4), (6.8, 14.8), (6.1, 13.2)]
    collar = new().line([(5.6, 5.4), (10.4, 5.4)], 1.4)
    hook = new().curve([(8, 4.8), (7.6, 2.8), (9.0, 1.2), (11.2, 1.6), (11.8, 3.4)], lambda t: 1.9 - 1.6 * t)
    beads = new().dot(7.6, 11.0, .5).dot(8.6, 9.2, .42).dot(8.3, 13.0, .42)
    glint = new().line([(7.0, 7.2), (6.9, 12.0)], .55)
    return shine(new().poly(b).mask, 1.3, 'C8D83A', .4), _glass(new, b, ('4A5208', '8E9C16', 'CCDC3C', 'FBFFA0'), 7.0), flat(np.clip(beads.mask * 1.3, 0, 1), 'FBFFB0'), flat(glint.mask, WHITE, .9), over(lit(hook.mask, *VIOLET)), over(lit(collar.mask, *GOLD))


@picture_of('bottle_healing_agent')
def healing_agent(new):
    """Round, clear, and tied with red thread."""
    b = smooth([(6.6, 4.6), (9.4, 4.6), (9.6, 6.6), (12.6, 8.6), (13.4, 11.4), (11.8, 14.4), (8, 15.4), (4.2, 14.4), (2.6, 11.4), (3.4, 8.6), (6.4, 6.6)], 6, closed=True)
    cork = new().poly([(6.6, 1.8), (9.4, 1.8), (9.2, 4.6), (6.8, 4.6)])
    lip, tie = new().line([(6.0, 4.8), (10.0, 4.8)], 1.1), new().line([(6.3, 6.4), (9.7, 6.4)], .8).curve([(9.6, 6.4), (11.4, 5.6), (12.0, 7.0)], .6).curve([(9.6, 6.6), (11.0, 7.4), (10.8, 8.4)], .6)
    glint = new().curve([(4.4, 11.6), (4.4, 10.0), (5.4, 8.8)], .7)
    petal = new().oval(8, 11.8, .6, 1.5).oval(8, 11.8, 1.5, .6)
    return shine(new().poly(b).mask, 1.4, 'F0A8CC', .4), _glass(new, b, ('8A3A62', 'CC6E9A', 'F2A8C8', 'FFECF6'), 8.8), flat(petal.mask, WHITE, .95), flat(glint.mask, WHITE, .95), over(lit(cork.mask, *OAK)), over(lit(lip.mask, 'A8C4C6', 'E0F0EE', WHITE)), over(lit(tie.mask, '8E1B2B', 'C63C48', 'FF9A8C'), line='2A040C')


@picture_of('bottle_bark_agent')
def bark_agent(new):
    """A squat jar that has grown a skin."""
    b = new().poly([(3.6, 6.4), (12.4, 6.4), (13.4, 8.4), (13.0, 14.2), (11.6, 15.4), (4.4, 15.4), (3.0, 14.2), (2.6, 8.4)])
    grooves = new()
    for x, d in ((4.6, .3), (6.4, -.3), (8.2, .4), (10.0, -.3), (11.8, .2)):
        grooves.curve([(x, 6.8), (x + d, 9.8), (x - d, 12.4), (x + d * .5, 15.2)], .55)
    window = new().blob([(6.0, 9.4), (8, 8.6), (10.0, 9.4), (10.2, 12.2), (8, 13.4), (5.8, 12.2)])
    lid, knob = new().poly([(3.4, 3.8), (12.6, 3.8), (13.0, 6.4), (3.0, 6.4)]), new().dot(8, 3.0, 1.25)
    return over(lit(b.mask, *BARK, r=1.6), flat(grooves.mask, '140C08'), flat(under_(window), '140C08'), lit(window.mask, '7A3E10', 'C87A24', 'F4B850', 'FFEFB8', r=1.2)), over(lit(knob.mask, *IRON)), over(lit(lid.mask, *IRON, r=1.2)), over(leaf_lit(new, 12.4, 5.0, 3.4, 1.05, 42)), over(leaf_lit(new, 3.8, 14.4, 2.8, .9, -50))


@picture_of('bottle_berserk_agent')
def berserk_agent(new):
    """All corners, a crystal for a stopper, and it is warm."""
    b = [(6.4, 5.6), (9.6, 5.6), (9.6, 7.0), (13.6, 10.2), (11.8, 15.4), (4.2, 15.4), (2.4, 10.2), (6.4, 7.0)]
    facets = new().line([(6.4, 7.0), (6.0, 10.8), (4.2, 15.2)], .45).line([(9.6, 7.0), (10.0, 10.8), (11.8, 15.2)], .45).line([(2.6, 10.2), (6.0, 10.8), (10.0, 10.8), (13.4, 10.2)], .45)
    lip, stop, cut = new().line([(5.6, 5.4), (10.4, 5.4)], 1.4), new().poly([(8, .5), (10.2, 2.3), (9.0, 4.9), (7.0, 4.9), (5.8, 2.3)]), new().poly([(8, .5), (10.2, 2.3), (9.0, 4.9), (8.2, 4.9), (8.6, 2.4)])
    f = new().poly(smooth([(8, 14.6), (6.4, 13.6), (6.6, 11.8), (8.2, 9.2), (9.6, 12.0), (9.4, 13.8)], 5, closed=True))
    glint = new().poly([(4.0, 11.2), (5.2, 11.3), (4.6, 13.4)])
    return shine(new().poly(b).mask, 1.5, 'F05030', .5), _glass(new, b, ('6A0C10', 'B41E1E', 'EC4430', 'FFB070'), 8.6, ('5A2A2A', '9A6058', 'E0B4A4', WHITE)), flat(facets.mask, 'FFD0B0', .55), flat(np.clip(f.mask * 1.2, 0, 1), 'FFC850'), flat(glint.mask, WHITE, .9), over(
        lit(stop.mask, '7A1016', 'CC2A28', 'FF7A54', 'FFE0C0'), flat(cut.mask, '5A0A10', .55)), over(lit(lip.mask, *IRON))


@picture_of('bottle_nest_tonic')
def nest_tonic(new):
    """An egg of glass in a nest of its own."""
    b = [(8 + 4.5 * COS(t) * (1 + .13 * SIN(t)), 8.6 + 5.6 * SIN(t)) for t in np.linspace(0, TAU, 40)]
    cap = new().blob([(6.2, 3.6), (6.6, 1.6), (8, 1.0), (9.4, 1.6), (9.8, 3.6), (8, 4.2)])
    glint = new().curve([(4.9, 9.0), (5.0, 7.2), (6.0, 5.6)], .7)
    return shine(new().poly(b).mask, 1.7, SPRING[2], .6), _glass(new, b, ('7E961E', 'B8D444', 'E4F488', 'FFFFE8'), 6.6, ('8C7654', 'C8B48E', 'F1E6CF', WHITE)), twinkle(new, 8.4, 9.2, 1.9), flat(glint.mask, WHITE, .95), over(lit(cap.mask, *SHELL)), _twigs(new, 11.6, .82)


# ------------------------------------------------------------------ the five of Evil Word

def word(id_):
    def take(fn):
        def draw():
            new = lambda: Ink(32)
            m = new().oval(8, 8, 5.5, 5.4)
            for a in range(0, 360, 24):
                far = (1.36, 1.24, 1.42)[a // 24 % 3]
                m.poly([around(8, 8, 5.2, a - 10), around(8, 8, 5.2, a + 10), around(8, 8, 5.4 * far, a + 5)])
            layers = fn(new)
            art = layers if isinstance(layers, Image.Image) else stack(*layers)
            return stack(edge(m.mask, '9CC064'), lit(m.mask, '060904', '10170D', '1C2816', '3A5030', r=1.5), glow(alpha(art), 1.0, 'E04048', .35), art)
        PICTURE['word_' + id_] = draw
        return fn
    return take


PALE_RED = ('8E1B2B', 'D04A56', 'F07A7A', 'FFE0D8')


@word('racing_heart')
def racing_heart(new):
    """It runs, and it does not know where to."""
    m = new().blob([(8 + a, 7.6 + b) for a, b in ((0, -1.9), (1.4, -3.5), (3.5, -3.3), (4.4, -1.4), (3.5, 1.2), (0, 4.4), (-3.5, 1.2), (-4.4, -1.4), (-3.5, -3.3), (-1.4, -3.5))])
    beat = new().line([(2.2, 8.0), (5.6, 8.0), (6.8, 5.4), (8.4, 10.4), (9.6, 7.4), (10.4, 8.0), (13.8, 8.0)], .8)
    return over(lit(m.mask, *PALE_RED, r=1.3), line='1A0408'), over(flat(np.clip(beat.mask * 1.3, 0, 1), WHITE), line='1A0408')


@word('headache')
def headache(new):
    """A head with a wedge in it."""
    head = new().blob([(7.4, 5.0), (10.4, 5.6), (11.6, 8.4), (10.8, 10.4), (10.4, 12.6), (5.6, 12.6), (5.4, 10.8), (3.8, 10.2), (4.2, 8.0), (4.8, 6.0)])
    wedge = bolt(new(), 8.4, 1.8, .92)
    cracks = new().line([(8.0, 8.0), (7.0, 9.2), (7.8, 10.6)], .5).line([(8.6, 7.8), (10.0, 8.8)], .5)
    lid = new().line([(5.0, 8.7), (6.4, 9.0)], .55)
    return over(lit(head.mask, *SHELL, r=1.3), flat(cracks.mask, '5A101C'), flat(lid.mask, '5A101C')), over(lit(wedge.mask, *PALE_RED), line='1A0408')


@word('blurred_eyes')
def blurred_eyes(new):
    """There are three of everything."""
    out = []
    for dx, dy, f in ((-1.9, -1.3, .35), (1.9, 1.3, .35), (0, 0, 1)):
        lid = smooth([(-4.0, 0), (-2.0, -2.0), (0, -2.5), (2.0, -2.0), (4.0, 0)])
        w = new().poly([(8 + dx + p, 8 + dy + q) for p, q in lid] + [(8 + dx + p, 8 + dy - q) for p, q in reversed(lid)])
        i, p_ = new().dot(8 + dx, 8 + dy, 1.7), new().dot(8 + dx, 8 + dy, .75)
        one = stack(lit(w.mask, *SHELL), inside(stack(lit(i.mask, *PALE_RED), flat(p_.mask, '1A0408')), w.mask))
        a = np.asarray(over(one, line='1A0408') if f == 1 else one).copy()
        a[..., 3] = (a[..., 3] * f).astype('uint8')
        out.append(Image.fromarray(a, 'RGBA'))
    return out


@word('nosebleed')
def nosebleed(new):
    """Red thread runs out of it."""
    nose = new().poly(smooth([(7.4, 2.8), (6.6, 6.0), (4.8, 8.6), (5.2, 10.4), (7.2, 10.2), (8, 10.8), (8.8, 10.2), (10.8, 10.4), (11.2, 8.6), (9.4, 6.0), (8.6, 2.8)], 5))
    holes = new().oval(6.5, 9.5, .7, .5).oval(9.5, 9.5, .7, .5)
    threads = new().curve([(6.5, 9.8), (6.1, 11.4), (6.7, 13.4)], .85).curve([(9.5, 9.8), (9.9, 11.0), (9.4, 12.2)], .85)
    bead = new().dot(6.7, 13.6, .85).dot(9.4, 12.4, .8)
    return over(lit(nose.mask, *SHELL, r=1.4), flat(holes.mask, '3A1014')), over(lit(both(threads.mask, bead.mask), *PALE_RED), line='1A0408')


@word('spinning_head')
def spinning_head(new):
    """The floor is on the other side now."""
    at = lambda pts: moved(pts, 8.1, 8.2, .86, 24)
    head = new().poly(smooth(at([(.2, -4.2), (3.2, -3.4), (4.4, -.6), (3.4, 1.6), (3.0, 4.2)]), 5) + smooth(at([(-2.0, 4.2), (-2.0, 2.6), (-3.2, 2.4), (-4.6, 1.0), (-3.2, -.8), (-2.8, -3.0), (.2, -4.2)]), 5))
    coil = new().line([around(*at([(.7, -.9)])[0], .1 + 1.75 * t, t * 560) for t in np.linspace(0, 1, 30)], .55)
    turn = []
    for a in (190, 10):
        pts = [around(8, 8, 5.4, a + t * 112) for t in np.linspace(0, 1, 14)]
        m = new().line(pts[:-2], .95)
        (x, y), (x2, y2) = pts[-4], pts[-1]
        d = math.hypot(x2 - x, y2 - y)
        p, q = (x2 - x) / d, (y2 - y) / d
        m.poly([(x2 + p * .9, y2 + q * .9), (x2 - p * 1.7 - q * 1.75, y2 - q * 1.7 + p * 1.75), (x2 - p * 1.7 + q * 1.75, y2 - q * 1.7 - p * 1.75)])
        turn.append(over(lit(m.mask, *PALE_RED, r=.8), line='1A0408'))
    return over(lit(head.mask, *SHELL, r=1.2), flat(np.clip(coil.mask * 1.35, 0, 1), '5A101C'), line='1A0408'), *turn


# ------------------------------------------------------------------ who comes when it is called

@picture_of('summon_devil')
def summon_devil(new):
    """Red, horned, and in a good mood."""
    horns = new()
    for s in (-1, 1):
        horns.curve([(8 + s * 2.4, 5.8), (8 + s * 5.0, 4.8), (8 + s * 6.0, 1.2)], lambda t: 2.4 - 2.1 * t)
    head = new().poly(smooth([(8, 3.4), (11.4, 4.4), (13.0, 7.0), (14.6, 6.6), (13.0, 9.6), (11.4, 12.2), (8, 15.4)], 5) + smooth([(8, 15.4), (4.6, 12.2), (3.0, 9.6), (1.4, 6.6), (3.0, 7.0), (4.6, 4.4), (8, 3.4)], 5))
    grin = new().poly(smooth([(5.0, 10.6), (8, 11.6), (11.0, 10.6)], 6) + smooth([(11.0, 10.6), (8, 13.6), (5.0, 10.6)], 6))
    teeth = new()
    for x in (6.2, 7.4, 8.6, 9.8):
        teeth.poly([(x - .6, 10.7 + .5 * (1 - abs(x - 8) / 3)), (x + .6, 10.7 + .5 * (1 - abs(x - 8) / 3)), (x, 12.4)])
    brow = new().line([(4.6, 6.6), (7.2, 8.0)], .7).line([(11.4, 6.6), (8.8, 8.0)], .7)
    return shine(head.mask, 1.4, 'F06030', .4), over(lit(horns.mask, '3A2C24', '78685A', 'C0AE98', 'FFF6E4')), over(lit(head.mask, '4A0A10', '8E1E1E', 'CC4030', 'FF9A70', r=1.8), flat(brow.mask, '3A0608'), flat(np.clip(grin.mask * 1.2, 0, 1), '1E0406'), inside(flat(np.clip(teeth.mask * 1.3, 0, 1), 'FFF6E4'), grin.mask)), eyes(
        new, 8, 8.8, 1.95, 1.0, 'FFD850', .5, 'F7AC40')


@picture_of('summon_evil_spirit')
def summon_evil_spirit(new):
    """It has no body. It would like yours."""
    m = new().poly(smooth([(8, 1.2), (11.6, 2.6), (13.0, 6.2), (12.6, 9.4), (13.6, 12.4), (12.0, 15.2)], 6) + smooth([(12.0, 15.2), (10.6, 13.2), (9.2, 15.4), (7.8, 13.4), (6.0, 15.0), (5.2, 12.8), (3.0, 14.2)], 5) + smooth([(3.0, 14.2), (3.4, 10.8), (2.8, 6.2), (4.6, 2.6), (8, 1.2)], 6))
    maw = new().blob([(8, 9.0), (9.7, 10.0), (9.6, 12.0), (8, 12.8), (6.4, 12.0), (6.3, 10.0)])
    wisps = new().curve([(12.8, 7.6), (14.8, 8.2), (14.6, 10.2)], lambda t: 1.4 * (1 - t) + .2).curve([(3.0, 7.6), (1.2, 8.4), (1.6, 10.6)], lambda t: 1.4 * (1 - t) + .2)
    return shine(m.mask, 1.6, '9A70C8', .55), over(lit(both(m.mask, wisps.mask), '2E1E4A', '5A4080', '9478B8', 'E0CCF8', r=1.7), flat(np.clip(maw.mask * 1.3, 0, 1), '120A20')), eyes(new, 8, 6.4, 1.9, 1.35, 'F4E8FF', .4, 'D0A8F0')


@picture_of('summon_wraith')
def summon_wraith(new):
    """Half of it is still in the wall."""
    robe = new().poly(smooth([(8.4, 1.6), (11.8, 3.0), (13.0, 6.6), (13.4, 10.6), (15.0, 15.2)], 6) + [(12.8, 14.0), (11.4, 15.6), (9.6, 14.2), (8.0, 15.6), (6.4, 14.4), (4.0, 15.0), (4.4, 6.0), (6.0, 2.6), (8.4, 1.6)])
    hole = new().blob([(9.2, 3.6), (11.4, 4.8), (11.6, 7.4), (9.4, 9.2), (7.2, 7.4), (7.2, 4.8)])
    folds = new().curve([(8.4, 10.6), (8.6, 12.6), (8.0, 14.4)], .5).curve([(11.4, 10.4), (11.8, 12.4), (12.6, 13.8)], .5)
    wall_ = new().poly([(.8, .8), (6.4, .8), (5.6, 3.4), (6.8, 5.8), (5.2, 8.4), (6.4, 10.8), (5.0, 13.2), (5.8, 15.4), (.8, 15.4)])
    joints = new()
    for y in (3.6, 6.4, 9.2, 12.0):
        joints.line([(.6, y), (7, y)], .5)
    for i, x in enumerate((3.2, 1.9, 4.2, 2.4, 3.8)):
        joints.line([(x, .8 + 2.8 * i), (x, 3.6 + 2.8 * i)], .5)
    hand_ = [over(lit(new().curve([(6.8, y), (4.6, y - .3), (3.2, y + .5)], lambda t: 1.15 - .5 * t).mask, *BONE), line='0C1210') for y in (7.6, 9.3, 11.0)]
    return shine(robe.mask, 1.5, 'BFE0D8', .5), over(lit(robe.mask, '22302E', '4A605C', '86A29A', 'DCF0E8', r=1.7), flat(folds.mask, '1A2422'), flat(np.clip(hole.mask * 1.2, 0, 1), '060A0A')), eyes(new, 9.4, 6.4, 1.15, .95, 'D8FFF0', .2, '8AF0D0'), over(
        lit(wall_.mask, *STONE, r=1.0), inside(flat(joints.mask, '3E4044'), wall_.mask)), *hand_


@picture_of('summon_star_spawn')
def summon_star_spawn(new):
    """It learned what a face is from very far away."""
    c = ('100C2C', '342C74', '6E5AB8', 'D8C8FF')
    arms = new()
    for pts in (((5.4, 9.2), (2.8, 9.4), (1.0, 12.2), (2.6, 14.6)), ((6.8, 10.6), (5.6, 13.0), (6.4, 15.0), (4.8, 15.8)), ((9.2, 10.6), (10.4, 13.0), (9.6, 15.0), (11.2, 15.8)), ((10.6, 9.2), (13.2, 9.4), (15.0, 12.2), (13.4, 14.6)), ((8, 10.8), (8.4, 13.0), (7.8, 15.4))):
        root(arms, pts, 2.0, .25)
    crown = new()
    for a, l in ((-62, 3.6), (-32, 4.6), (0, 5.2), (32, 4.6), (62, 3.6)):
        crown.poly(moved([(-1.0, -3.6), (0, -3.6 - l * .72), (1.0, -3.6)], 8, 7.6, 1, a))
    dome = new().blob([(8, 3.0), (11.8, 4.2), (13.0, 7.2), (11.6, 10.4), (8, 11.8), (4.4, 10.4), (3.0, 7.2), (4.2, 4.2)])
    dust = new().dot(5.0, 5.4, .4).dot(10.9, 5.2, .36).dot(11.8, 7.6, .4).dot(4.6, 9.2, .34).dot(10.6, 10.0, .3)
    out = [shine(both(dome.mask, crown.mask), 1.5, '8A80F0', .5), over(lit(arms.mask, *c)), over(lit(crown.mask, '6E5AB8', 'B4A4F0', WHITE)), over(lit(dome.mask, *c, r=1.9), flat(np.clip(dust.mask * 1.5, 0, 1), WHITE))]
    lids, slits = new(), new()
    for x, y, h, w in ((8, 7.4, 2.9, 1.35), (4.9, 7.6, 1.0, .75), (11.1, 7.6, 1.0, .75)):
        lids.poly(smooth([(x, y - h), (x + w, y), (x, y + h)], 5) + smooth([(x, y + h), (x - w, y), (x, y - h)], 5))
        if h > 2: slits.oval(x, y, w * .36, h * .62)
    return out + [under(lids.mask, 1, '0A0820'), flat(np.clip(lids.mask * 1.3, 0, 1), 'FFE890'), flat(np.clip(slits.mask * 1.4, 0, 1), '1A1030')]


@picture_of('summon_demons')
def summon_demons(new):
    """Two of them. They have always been two."""
    out = []
    for s, x, y, c, k in ((-1, 5.0, 8.2, ('0C0A0C', '241E22', '4A3E42', '9C868A'), .92), (1, 10.9, 9.4, ('24060A', '541418', '8E2C2A', 'E88468'), .92)):
        horns = new()
        for t in (-1, 1):
            horns.curve([(x + t * 1.8 * k, y - 2.8 * k), (x + t * 3.8 * k, y - 3.6 * k), (x + t * 3.6 * k, y - 6.6 * k)], lambda q: (1.8 - 1.5 * q) * k)
        head = new().blob([(x + a * k, y + b * k) for a, b in ((0, -3.6), (3.0, -2.4), (3.6, .6), (2.0, 3.6), (1.6, 5.8), (-1.6, 5.8), (-2.0, 3.6), (-3.6, .6), (-3.0, -2.4))])
        snout = new().dot(x - .8 * k, y + 4.6 * k, .42).dot(x + .8 * k, y + 4.6 * k, .42)
        out += [over(lit(horns.mask, *SHELL)), over(lit(head.mask, *c, r=1.4), flat(snout.mask, NIGHT)), eyes(new, x, y + .4 * k, 1.55 * k, .95 * k, 'FFC84A' if s > 0 else 'FF6858', .4, 'E04048')]
    yoke = new().line([(2.2, 15.0), (13.8, 15.0)], 1.0)
    return *out, over(lit(yoke.mask, *RED_GLASS))


# ------------------------------------------------------------------ five kinds of wilderness, each seen through a ring of roots

def place(id_, wood):
    def take(fn):
        def draw():
            new = lambda: Ink(32)
            pts = [(8 + 7.1 * COS(a) * (1 + .08 * SIN(a)), 8 + 7.3 * SIN(a)) for a in np.linspace(0, TAU, 60)]
            view = new().poly(pts).mask
            ring = new().line(pts, 1.25)
            marks = new()
            for i in range(0, 60, 5):
                (x, y), (x2, y2) = pts[i], pts[(i + 2) % 59]
                marks.line([(8 + (x - 8) * 1.06, 8 + (y - 8) * 1.06), (8 + (x2 - 8) * .94, 8 + (y2 - 8) * .94)], .4)
            layers = fn(new)
            return stack(under(both(view, ring.mask)), inside(stack(*layers), np.clip(view * 2 - .5, 0, 1)), lit(ring.mask, *wood, r=.8), inside(flat(marks.mask, wood[0], .8), ring.mask))
        PICTURE['paramita_' + id_] = draw
        return fn
    return take


def _sky(*colors, bend=1.0):
    v = ((np.mgrid[0:32, 0:32][0] + .5) / 32) ** bend
    return picture(ramp(v, *colors), np.ones((32, 32)))


def _bare(new, x, y, k=1.0, lean=0.0):
    """A dead tree, 8 high at k 1, its foot at (x, y)."""
    at = lambda pts: [(x + (a + lean * -b * .1) * k, y + b * k) for a, b in pts]
    m = root(new(), at([(0, .4), (.2, -2.6), (-.3, -5.0), (.3, -8.0)]), 1.7 * k, .35)
    for pts in (((.1, -3.0), (1.8, -4.4), (2.6, -6.6)), ((-.1, -4.4), (-1.8, -5.2), (-2.6, -7.0)), ((1.6, -4.3), (3.2, -4.6))):
        root(m, at(pts), .95 * k, .45)
    return m


@place('wilderness', BLEACHED)
def wilderness(new):
    """White, dead and very wide."""
    far, near = new().blob([(-1, 10.6), (3, 8.6), (7, 9.8), (11, 8.4), (17, 10.4), (17, 17), (-1, 17)]), new().blob([(-1, 13.0), (4, 11.2), (9, 12.4), (17, 11.0), (17, 17), (-1, 17)])
    sun = new().dot(11.4, 4.8, 1.6)
    sticks = new()
    for x, y, a in ((9.8, 12.6, 14), (11.6, 12.0, -10), (12.8, 12.4, 22)):
        sticks.line(moved([(0, 0), (0, -2.6)], x, y, 1, a), .5).line(moved([(-.7, -1.8), (.7, -1.8)], x, y, 1, a), .45)
    return _sky('5E6670', '9AA0A0', 'D8D4C4', 'E8E4D4'), glow(sun.mask, 1.6, WHITE, .7), flat(sun.mask, 'FFFFF4'), flat(far.mask, 'BEBAAA'), flat(near.mask, 'F4F0E2'), flat(np.clip(_bare(new, 5.0, 12.8, 1.0, .5).mask * 1.4, 0, 1), '1E1C16'), flat(np.clip(sticks.mask * 1.4, 0, 1), '4A463A')


@place('orchard', OAK)
def orchard(new):
    """There are eggs in the trees."""
    crown = new()
    for x, y, r in ((8, 4.2, 4.2), (3.8, 5.6, 3.0), (12.2, 5.6, 3.0), (8, 7.0, 3.0)):
        crown.dot(x, y, r)
    trunk = new().poly(smooth([(6.8, 7.0), (6.9, 10.6), (5.4, 13.6)], 5) + smooth([(10.6, 13.6), (9.1, 10.6), (9.2, 7.0)], 5))
    turf = new().blob([(-1, 13.4), (8, 12.2), (17, 13.4), (17, 17), (-1, 17)])
    strings, out = new(), []
    for x, y in ((3.9, 9.6), (12.2, 9.8), (8.2, 9.0)):
        strings.line([(x, y - 3.4), (x, y - 1.2)], .4)
        out.append(over(lit(egg(new(), x, y, .78).mask, *SHELL, r=.9)))
    leaves = new()
    for x, y, a in ((4.6, 4.2, 40), (7.0, 2.8, -30), (10.0, 3.6, 60), (12.4, 5.6, -40), (6.6, 6.0, 20), (9.4, 6.4, -60)):
        leaf(leaves, x, y, 1.9, .6, a)
    return _sky('1E3A2A', '3E6A44', 'A8C46A', 'D9EE7A'), over(lit(trunk.mask, *OAK)), lit(turf.mask, *MOSS), over(lit(crown.mask, *LEAF, r=1.6), flat(leaves.mask, LEAF[3], .7)), flat(strings.mask, 'D8C48A'), *out


@place('underworld', BARK)
def underworld(new):
    """Down, and a gate, and further down."""
    roof = new().poly([(-1, -1), (17, -1), (17, 4.4), (14.2, 6.6), (12.8, 3.8), (11.0, 5.8), (9.6, 3.0), (7.8, 4.6), (6.0, 2.8), (4.6, 6.2), (3.0, 3.6), (1.4, 6.4), (-1, 4.4)])
    river = new().poly(smooth([(7.0, 10.0), (6.0, 11.6), (8.6, 13.2), (6.6, 16.4)], 5) + smooth([(11.6, 16.4), (11.4, 13.4), (8.8, 11.6), (9.0, 10.0)], 5))
    floor = new().blob([(-1, 11.4), (4, 10.0), (8, 9.8), (12, 10.0), (17, 11.4), (17, 17), (-1, 17)])
    gate, hole = new().poly([(5.2, 10.6), (5.2, 6.4), (8, 4.6), (10.8, 6.4), (10.8, 10.6)]), new().poly([(6.5, 10.6), (6.5, 7.2), (8, 6.1), (9.5, 7.2), (9.5, 10.6)])
    flames = [spring_flame(new, x, y, .3, ('2E7A6A', '5AC8A8', 'B0F4D4', WHITE)) for x, y in ((3.2, 11.8), (12.8, 11.8))]
    return _sky('0C0A10', '1E1620', '4A2028', '7A2E2A'), glow(gate.mask, 1.6, 'E05030', .5), over(lit(gate.mask, *STONE), flat(np.clip(hole.mask * 1.2, 0, 1), '1A0408'), eyes(new, 8, 8.4, .8, .6, 'FF9060', .2)), lit(floor.mask, '0A080A', '221A1E', '3E3034', '6E5A5C'), over(lit(river.mask, '8E1B2B', 'E05040', 'FFB070')), lit(
        roof.mask, '0A080A', '1C161A', '34282C', '5A484C'), *flames


@place('black_lake', ('22302E', '46605A', '7C9A90', 'C8E0D4'))
def black_lake(new):
    """Do not stand still."""
    water = new().poly([(-1, 8.4), (17, 8.4), (17, 17), (-1, 17)])
    moon, path = new().dot(8, 4.6, 1.9), new()
    for y, w in ((9.4, 1.8), (10.6, 1.3), (13.6, 1.6), (14.8, 1.0)):
        path.line([(8 - w, y), (8 + w, y)], .5)
    ripples = new().oval(8.0, 12.4, 4.6, 1.3, width=.42).oval(8.0, 12.4, 2.8, .75, width=.42)
    fingers = new().line([(8.0, 13.0), (8.0, 10.4)], 1.9)
    for a, l in ((-42, 2.2), (-16, 3.0), (8, 3.2), (32, 2.8)):
        fingers.line([moved([(0, -.6)], 8, 10.8, 1, a)[0], moved([(0, -l)], 8, 10.8, 1, a)[0]], .78)
    reeds = new()
    for x, h, a in ((2.6, 4.6, 8), (3.8, 3.4, -8), (13.0, 4.8, -8), (12.0, 3.4, 10)):
        reeds.line(moved([(0, 0), (0, -h)], x, 10.0, 1, a), .5)
    return _sky('16242A', '2E4A50', '6A8E8A', '6A8E8A'), glow(moon.mask, 1.6, 'E8F8E8', .7), flat(moon.mask, 'F4FFF0'), flat(water.mask, '070B0C'), flat(path.mask, 'A8C8BC', .7), flat(ripples.mask, '6A928A'), flat(np.clip(reeds.mask * 1.4, 0, 1), '04080A'), over(lit(fingers.mask, '3A5650', '7C9A90', 'C8E0D4', WHITE), line='020405'), flat(
        new().arc(8, 13.0, 1.7, .6, 0, 180, .6).mask, 'A8C8BC')


@place('eyrie', CHESTNUT)
def eyrie(new):
    """Nests in the wind."""
    rock = new().poly([(-1, 17), (2.0, 13.6), (4.6, 12.4), (6.0, 10.2), (10.0, 10.2), (11.2, 12.8), (13.6, 13.8), (17, 17)])
    clouds = new()
    for x, y, r in ((2.6, 9.6, 1.3), (4.2, 9.2, 1.5), (5.4, 9.9, 1.0), (12.0, 6.4, 1.2), (13.4, 6.0, 1.4)):
        clouds.dot(x, y, r)
    wood = [over(lit(new().curve(pts, .95).mask, *CHESTNUT), line='1E0E06') for pts in (((4.4, 8.2), (8, 10.6), (11.8, 8.2)), ((4.8, 9.4), (8, 11.0), (11.2, 9.6)), ((4.2, 9.0), (8, 9.8), (11.6, 9.0)))]
    eggs = [over(lit(egg(new(), x, 7.6, .72).mask, *SHELL, r=.9)) for x in (6.6, 9.4)]
    birds = new()
    for x, y, k in ((4.2, 4.0, 1.0), (11.0, 3.2, .8)):
        birds.curve([(x - 1.9 * k, y - .4), (x - .9 * k, y - 1.1 * k), (x, y), (x + .9 * k, y - 1.1 * k), (x + 1.9 * k, y - .4)], .6)
    return _sky('3E6A9A', '7EACC8', 'CCE4E4', 'F4F0DC'), flat(np.clip(clouds.mask * 1.2, 0, 1), WHITE, .95), lit(rock.mask, *STONE, r=1.3), flat(np.clip(birds.mask * 1.3, 0, 1), '3E2010'), *eggs, *wood


# ------------------------------------------------------------------ which god

@picture_of('nature_sun')
def nature_sun(new):
    rays, inner = star(new(), 8, 8, 7.8, .62, 12), new().dot(8, 8, 4.3)
    face = new().curve([(5.2, 7.2), (6.3, 8.0), (7.2, 7.4)], .55).curve([(8.8, 7.4), (9.7, 8.0), (10.8, 7.2)], .55).line([(7.0, 10.2), (9.0, 10.2)], .55).line([(8, 7.6), (7.7, 9.0)], .4)
    return shine(rays.mask, 1.4, 'FFD860', .5), over(lit(rays.mask, '9A5A10', 'E8961E', 'FFC848', 'FFF0A8', r=1.2)), over(lit(inner.mask, 'D88A1A', 'FFC848', 'FFECA0', WHITE, r=1.6), flat(np.clip(face.mask * 1.2, 0, 1), '7A4208'))


def _cloud(new, y=6.0, colors=('2E3448', '56607A', '8E9AB4', 'E0E8F4')):
    m = new()
    for x, dy, r in ((4.6, .8, 2.7), (8.2, -1.0, 3.5), (11.6, .8, 2.7), (8, 1.6, 2.6)):
        m.dot(x, y + dy, r)
    return over(lit(m.mask, *colors, r=1.7))


@picture_of('nature_storm')
def nature_storm(new):
    b = new().poly([(9.0, 5.6), (4.6, 11.4), (7.4, 11.4), (5.8, 15.8), (11.8, 9.6), (8.9, 9.6), (11.4, 5.6)])
    rain = new().line([(3.2, 10.6), (2.4, 13.0)], .75).line([(13.4, 10.6), (12.6, 13.0)], .75)
    return over(lit(rain.mask, '3A6AA0', '8AC0E8', 'E0F4FF')), _cloud(new, 5.0), shine(b.mask, 1.4, 'A8D0FF', .8), over(lit(b.mask, '5AA0E8', 'C8ECFF', WHITE))


@picture_of('nature_winter')
def nature_winter(new):
    arms, tips = new(), new()
    for a in range(0, 360, 60):
        arms.line([(8, 8), around(8, 8, 6.9, a - 90)], 1.05)
        for t, l in ((3.6, 2.3), (5.4, 1.6)):
            x, y = around(8, 8, t, a - 90)
            for s in (-48, 48):
                arms.line([(x, y), around(x, y, l, a - 90 + s)], .82)
    return shine(arms.mask, 1.4, 'A8E0FF', .6), over(lit(arms.mask, '5A9AC8', 'A8DCF4', 'E8FAFF', WHITE, r=.8), line='1A3A58'), twinkle(new, 8, 8, 1.6, WHITE, 'C8F0FF')


@picture_of('nature_night')
def nature_night(new):
    m = new().dot(7.4, 8.0, 6.4).cut(new().dot(10.4, 6.4, 5.4))
    lid = new().curve([(2.9, 8.4), (3.7, 9.1), (4.5, 8.8)], .5)
    stars_ = [twinkle(new, x, y, r, 'FFFCE0', 'B4A8F0') for x, y, r in ((10.8, 6.0, 2.3), (13.6, 10.6, 1.4), (13.2, 2.6, 1.2))]
    return shine(m.mask, 1.5, '9A8AE0', .6), over(lit(m.mask, '4A3E8A', '8A7CC8', 'D0C8F4', WHITE, r=1.5), flat(lid.mask, '2E2460'), line='14102E'), *stars_


@picture_of('nature_grave')
def nature_grave(new):
    m = new().oval(8, 6.6, 5.4, 5.0).poly([(5.0, 9.6), (11.0, 9.6), (10.6, 14.4), (5.4, 14.4)])
    holes = new().oval(5.8, 7.2, 1.55, 1.7).oval(10.2, 7.2, 1.55, 1.7).poly([(8, 8.8), (8.8, 10.4), (7.2, 10.4)])
    teeth = new().line([(6.7, 12.2), (6.7, 14.4)], .5).line([(8, 12.2), (8, 14.4)], .5).line([(9.3, 12.2), (9.3, 14.4)], .5)
    e = new().dot(5.9, 7.4, .6).dot(10.1, 7.4, .6)
    wreath = [over(leaf_lit(new, x, y, 3.2, 1.0, a, ('1C2616', '3E5030', '6A7C4C', 'A8B880'))) for x, y, a in ((4.6, 4.0, -52), (11.4, 4.0, 52), (6.2, 3.0, -22), (9.8, 3.0, 22))]
    return shine(m.mask, 1.3, '9CC064', .4), over(lit(m.mask, *BONE, r=1.8), flat(np.clip(holes.mask * 1.2, 0, 1), '14160E'), flat(teeth.mask, '4A4630')), shine(e.mask, .8, '9CE070', .8), flat(np.clip(e.mask * 1.3, 0, 1), 'E0FFB0'), *wreath


@picture_of('nature_war')
def nature_war(new):
    out = []
    for s in (-1, 1):
        at = lambda pts: moved(pts, 8, 8.4, 1, s * 45)
        blade = new().poly(at([(-1.3, 3.0), (-1.1, -6.6), (0, -8.8), (1.1, -6.6), (1.3, 3.0)]))
        keen, guard, grip = new().line(at([(.5 * s, 2.6), (.5 * s, -6.4)]), .55), new().line(at([(-2.7, 3.2), (2.7, 3.2)]), 1.35), new().line(at([(0, 3.9), (0, 6.2)]), 1.5)
        out.append(over(lit(blade.mask, *IRON), flat(keen.mask, WHITE, .85), lit(grip.mask, *CHESTNUT), lit(guard.mask, *GOLD)))
    f = spring_flame(new, 8, 7.0, .74, FLAME)
    return shine(new().dot(8, 5.0, 3).mask, 2.0, 'F06030', .5), *out, f


@picture_of('nature_stars')
def nature_stars(new):
    door, inner = new().poly([(4.2, 14.8), (4.2, 6.0)] + [(8 - 3.8 * COS(a), 6.0 - 4.6 * SIN(a)) for a in np.linspace(0, math.pi, 14)] + [(11.8, 6.0), (11.8, 14.8)]), new().poly([(5.6, 14.8), (5.6, 6.2)] + [(8 - 2.4 * COS(a), 6.2 - 3.3 * SIN(a)) for a in np.linspace(0, math.pi, 14)] + [(10.4, 6.2), (10.4, 14.8)])
    v = (np.mgrid[0:32, 0:32][0] + .5) / 32
    dust = new().dot(6.8, 9.4, .4).dot(9.2, 11.8, .4).dot(7.2, 13.2, .36).dot(9.4, 7.6, .36)
    return shine(door.mask, 1.4, '8A90F0', .5), over(lit(door.mask, *STONE), picture(ramp(v, '0E0C28', '2E2C70', '6A5AB8', 'E0B0E0'), np.clip(inner.mask * 1.2, 0, 1))), flat(np.clip(dust.mask * 1.4, 0, 1), WHITE), twinkle(new, 8, 6.6, 2.4, 'FFFCE0', 'B4B8FF'), twinkle(new, 13.6, 4.2, 1.7, 'FFFCE0', 'B4B8FF'), twinkle(new, 2.4, 8.6, 1.5, 'FFFCE0', 'B4B8FF')


@picture_of('nature_fate')
def nature_fate(new):
    rim, spokes = new().oval(8, 8, 5.4, width=1.6), new()
    for a in range(0, 180, 45):
        spokes.line([around(8, 8, 7.3, a), around(8, 8, 7.3, a + 180)], .95)
    knobs = new()
    for a in range(0, 360, 45):
        knobs.dot(*around(8, 8, 7.0, a), .85)
    thread_ = new().curve([(8.6, 7.4), (10.2, 5.0), (12.6, 4.6), (14.6, 2.0)], .7)
    return shine(rim.mask, 1.4, 'E8C25A', .4), over(lit(both(spokes.mask, knobs.mask), *OAK)), over(lit(rim.mask, *GOLD)), over(lit(new().dot(8, 8, 1.6).mask, *GOLD), flat(new().dot(8, 8, .6).mask, '6A4410')), over(lit(thread_.mask, *RED_GLASS), line='2A040C')


@picture_of('nature_mind')
def nature_mind(new):
    lid = smooth([(-7.0, 0), (-3.8, -3.8), (0, -4.9), (3.8, -3.8), (7.0, 0)])
    white = new().poly([(8 + p, 8.0 + q) for p, q in lid] + [(8 + p, 8.0 - q * .8) for p, q in reversed(lid)])
    coil = new().line([around(8, 7.9, .2 + 3.1 * t, t * 780) for t in np.linspace(0, 1, 60)], .95)
    lashes = new()
    for x, y, a in ((3.0, 5.2, -36), (5.4, 3.6, -18), (8.0, 3.0, 0), (10.6, 3.6, 18), (13.0, 5.2, 36)):
        lashes.poly(moved([(-.85, .8), (0, -3.0), (.85, .8)], x, y, 1, a))
    tear = new().drop(8.0, 13.0, .62)
    c = ('4A3A8A', '8A78D0', 'C8BCF4', WHITE)
    return shine(white.mask, 1.4, 'B8A8F4', .5), over(lit(lashes.mask, *c)), over(lit(white.mask, 'A8A0C8', 'E4E0F4', WHITE, r=1.3), inside(flat(np.clip(coil.mask * 1.3, 0, 1), '5E3E9E'), white.mask)), over(lit(tear.mask, '5AA0D0', 'C0ECFF', WHITE))


# ------------------------------------------------------------------ what the world does to whoever strikes you

@picture_of('world_weight')
def world_weight(new):
    m = new().poly([(1.4, 5.0), (12.8, 5.0), (15.0, 6.2), (12.4, 7.8), (10.4, 8.6), (9.8, 10.6), (12.0, 12.8), (12.0, 14.4), (3.6, 14.4), (3.6, 12.8), (5.8, 10.6), (5.4, 8.4), (2.6, 7.6)])
    top = new().line([(2.0, 5.6), (12.6, 5.6)], .8)
    drops = new()
    for x, y, l in ((4.0, 1.0, 2.2), (8.0, .6, 2.6), (12.0, 1.0, 2.2)):
        drops.line([(x, y), (x, y + l)], .8)
    dust = new().line([(1.0, 14.8), (2.6, 13.6)], .7).line([(15.0, 14.8), (13.4, 13.6)], .7)
    return flat(both(drops.mask, dust.mask), 'E6D8B8', .95), over(lit(m.mask, '26282E', '50545E', '888E98', 'E4EAF0', r=1.5), flat(top.mask, WHITE, .5))


@picture_of('world_ground')
def world_ground(new):
    """It holds on to the boot."""
    boot = new().poly([(3.6, .8), (9.0, .8)] + smooth([(9.0, .8), (8.8, 4.4), (10.2, 6.4), (13.6, 7.2), (14.8, 10.0)], 5) + [(14.8, 11.4), (3.4, 11.4)] + smooth([(3.4, 11.4), (3.9, 6.6), (3.6, .8)], 5))
    cuff, sole = new().line([(3.4, 1.6), (9.3, 1.6)], 1.7), new().line([(3.2, 11.5), (15.0, 11.5)], 1.3)
    laces = new().line([(7.0, 4.8), (9.0, 4.2)], .6).line([(7.6, 6.6), (9.8, 5.9)], .6)
    grip = []
    for pts, w in ((((2.4, 15.2), (.9, 12.0), (1.6, 8.8), (5.2, 8.8)), 2.2), (((8.6, 15.0), (7.4, 12.6), (8.4, 9.8), (11.0, 9.2)), 2.1)):
        grip.append(over(lit(root(new(), pts, w, .55).mask, '3A2412', '74502E', 'B08450', 'ECC890', r=.9)))
    ground = new().blob([(.6, 13.6), (4, 12.4), (8, 12.8), (12, 12.4), (15.4, 13.6), (14, 15.8), (2, 15.8)])
    turf = new().curve([(1.0, 13.5), (4.4, 12.6), (8, 13.0), (11.6, 12.6), (15.0, 13.5)], .8)
    return over(lit(boot.mask, '26262E', '464A58', '727888', 'B8C0CC', r=1.4), lit(cuff.mask, *CLOTH), lit(sole.mask, '141418', '26262E', '464A58'), flat(laces.mask, 'F0E0C8')), over(lit(ground.mask, '2E1C12', '573822', '86603C', 'BC9264', r=1.3), lit(turf.mask, *LEAF)), *grip


@picture_of('world_distance')
def world_distance(new):
    """There is always more of it between you."""
    you, it = person(new(), 3.4, 3.9, .86), person(new(), 12.6, 3.9, .86)
    a = new().line([(4.2, 13.4), (11.8, 13.4)], 1.35).poly([(4.6, 10.9), (.8, 13.4), (4.6, 15.9)]).poly([(11.4, 10.9), (15.2, 13.4), (11.4, 15.9)])
    gap = new()
    for y in (1.6, 4.4, 7.2, 10.0):
        gap.line([(8, y), (8, y + 1.3)], .95)
    return over(flat(np.clip(gap.mask * 1.3, 0, 1), 'D9EE7A')), over(lit(you.mask, *SHELL)), over(lit(it.mask, *RED_GLASS)), over(lit(a.mask, *SKY))


@picture_of('world_air')
def world_air(new):
    lines = new()
    for pts in (((1.4, 5.8), (6.4, 5.6), (10.6, 5.8), (11.6, 3.6), (9.6, 2.4), (8.4, 3.8)), ((1.4, 8.8), (7.4, 8.6), (13.2, 8.4), (14.6, 6.4), (13.0, 4.9)), ((2.8, 11.6), (8.0, 11.6), (11.2, 12.0), (11.4, 14.0), (9.4, 14.4), (8.8, 13.2))):
        lines.curve(pts, lambda t: 1.35 - .35 * t)
    bar = new().line([(3.0, 14.0), (13.4, 2.0)], 1.6)
    return shine(lines.mask, 1.0, 'C8ECF4', .5), over(lit(lines.mask, '6A94A8', 'B4D4E0', 'ECFAFF', WHITE, r=.8)), over(lit(bar.mask, *RED_GLASS))


@picture_of('world_edges')
def world_edges(new):
    at = lambda pts: moved(pts, 7.4, 8.6, 1, 45)
    blade = new().poly(at([(-1.5, 3.0), (-1.5, -5.4), (-1.1, -7.0), (0, -7.6), (1.1, -7.0), (1.5, -5.4), (1.5, 3.0)]))
    nicks = new()
    for y, r in ((-4.6, .75), (-2.2, .85), (.4, .7)):
        nicks.dot(*at([(1.5, y)])[0], r)
    for y, r in ((-3.4, .65), (-.8, .8)):
        nicks.dot(*at([(-1.5, y)])[0], r)
    m = np.clip(blade.mask - nicks.mask, 0, 1)
    guard, grip, knob = new().line(at([(-2.8, 3.2), (2.8, 3.2)]), 1.4), new().line(at([(0, 3.9), (0, 6.4)]), 1.5), new().dot(*at([(0, 7.0)])[0], 1.05)
    moss = new().dot(*at([(0, -7.4)])[0], 1.7)
    for a in (60, 150, 240, 330):
        moss.dot(*around(*at([(0, -7.4)])[0], 1.3, a), .85)
    bits = new().dot(5.0, 3.6, .5).dot(3.6, 5.4, .4).dot(12.6, 9.4, .5).dot(11.6, 11.2, .4)
    return over(lit(m, '3E4248', '6E747A', 'A2A8AA', 'DCE2E2', r=1.0), lit(grip.mask, *CHESTNUT), lit(both(guard.mask, knob.mask), *GOLD)), over(lit(moss.mask, *MOSS, r=.9)), over(flat(np.clip(bits.mask * 1.4, 0, 1), 'A2A8AA'))


@picture_of('world_stone')
def world_stone(new):
    spikes = [over(lit(new().poly(p).mask, *STONE, r=1.3), flat(new().poly(q).mask, '26282E', .35)) for p, q in (
        ([(2.0, 13.4), (3.2, 7.4), (4.4, 6.0), (6.4, 13.4)], [(4.4, 6.0), (4.6, 13.4), (6.4, 13.4)]), ([(10.0, 13.4), (12.2, 5.2), (13.0, 7.0), (14.2, 13.4)], [(12.2, 5.2), (12.6, 13.4), (14.2, 13.4)]), ([(4.6, 14.0), (6.6, 4.4), (8.4, .6), (9.8, 5.0), (11.6, 14.0)], [(8.4, .6), (8.8, 14.0), (11.6, 14.0)]))]
    ground = new().blob([(.8, 13.8), (4.4, 12.6), (8, 13.2), (11.6, 12.6), (15.2, 13.8), (13, 15.6), (3, 15.6)])
    chips = new().poly([(1.8, 6.4), (3.0, 5.6), (2.8, 7.2)]).poly([(11.4, 2.4), (12.6, 2.0), (12.2, 3.4)]).poly([(14.4, 9.0), (15.4, 9.6), (14.4, 10.2)])
    return *spikes, over(lit(ground.mask, *SOIL, r=1.2)), over(flat(np.clip(chips.mask * 1.3, 0, 1), 'A8AAA8'))


# ------------------------------------------------------------------ what is corrupted: always the same apple, and it gets worse

def _apple(new, rot, y=8.8):
    """rot: 0 fresh to 1 black."""
    skin = new().blob([(8, 4.0), (10.6, 3.0), (13.6, 4.6), (14.4, 8.4), (13.0, 12.4), (10.2, 14.9), (8, 14.2), (5.8, 14.9), (3.0, 12.4), (1.6, 8.4), (2.4, 4.6), (5.4, 3.0)])
    stalk = new().curve([(8, 4.4), (8.1, 2.8), (9.3, 1.0)], 1.05)
    fresh, black = np.asarray(lit(skin.mask, *RED_GLASS, r=1.9)).astype(float), np.asarray(lit(skin.mask, '060805', '141A10', '26321F', '6A8850', r=1.9)).astype(float)
    v, u = (np.mgrid[0:32, 0:32] + .5) / 32
    t = np.clip((rot * 2.1 - 1 + (v * 1.1 - .2) + (soft_noise(32, 32, 4, 5) - .5) * .8) * 2.2, 0, 1)[..., None] if rot else np.zeros((32, 32, 1))
    return stack(over(lit(stalk.mask, *BARK), leaf_lit(new, 8.6, 3.0, 3.6, 1.1, 66, LEAF if rot < .8 else ('1C1612', '3E342A', '6E6252', 'B4A892'))), over(Image.fromarray((fresh * (1 - t) + black * t).round().astype('uint8'), 'RGBA')))


@picture_of('sin_body')
def sin_body(new):
    """Somebody has had a bite, and it did not agree with them."""
    bite, flesh = new(), new()
    for x, y in ((14.2, 6.0), (12.6, 8.4), (14.0, 11.0)):
        bite.dot(x, y, 2.3)
    for x, y in ((13.4, 5.8), (11.6, 8.4), (13.2, 11.2)):
        flesh.dot(x, y, 2.6)
    whole = _apple(new, .2)
    gone = np.clip(bite.mask * 2 - .5, 0, 1)
    skin = np.clip((alpha(whole) - gone) * 2 - .5, 0, 1)
    inner = lit(np.minimum(flesh.mask, skin), 'A88A54', 'E8D49C', 'FFF6D8', r=1.0)
    rot = new().dot(10.0, 9.8, .6).dot(11.4, 5.4, .5).dot(9.4, 8.0, .42)
    return without(whole, gone), over(inside(stack(inner, flat(rot.mask, '26321F')), skin), line='3A0A10')


@picture_of('sin_mind')
def sin_mind(new):
    head = new().blob([(8.0, 5.2), (10.6, 6.0), (11.4, 8.2), (10.6, 10.0), (10.4, 12.4), (6.2, 12.4), (6.0, 10.6), (4.6, 10.2), (5.0, 8.2), (5.6, 6.2)])
    coil = new().line([around(8.4, 8.2, .2 + 1.9 * t, t * 640) for t in np.linspace(0, 1, 40)], .55)
    return _apple(new, .45), over(lit(head.mask, *SHELL, r=1.0), flat(np.clip(coil.mask * 1.4, 0, 1), '3A1014'), line='2A040C')


@picture_of('sin_spirit')
def sin_spirit(new):
    wisp = new().poly(smooth([(9.4, 4.6), (10.8, 7.4), (11.0, 10.4), (8.2, 13.2), (5.4, 10.8), (5.6, 8.4), (7.4, 7.2), (8.4, 4.6)], 6, closed=True))
    e = new().oval(7.4, 9.8, .55, .8).oval(9.3, 9.8, .55, .8)
    return _apple(new, .7), shine(wisp.mask, 1.0, 'BFE8F0', .5), over(lit(wisp.mask, '7CA8B8', 'C0E4EC', 'F0FCFF', WHITE, r=1.0), flat(np.clip(e.mask * 1.3, 0, 1), '14242A'), line='0A1206')


@picture_of('sin_all')
def sin_all(new):
    s = star(new(), 8, 9.0, 4.6, .42, 5)
    return shine(new().oval(8, 9, 6.6, 6.2).mask, 1.5, 'B868F0', .5), _apple(new, 1.0), shine(s.mask, 1.0, 'C880FF', .7), flat(np.clip(s.mask * 1.3, 0, 1), 'E8B0FF'), flat(np.clip(star(new(), 8, 9.0, 2.6, .42, 5).mask * 1.3, 0, 1), WHITE)


# ------------------------------------------------------------------ 16 x 16, by hand

C = {'k': NIGHT, 'W': 'FFFFFF', 'g': '6E8A1E', 'G': 'A8C840', 'L': 'D9EE7A', 'Y': 'F6FFC0', 'R': 'C63C48', 'r': '8E1B2B', 'd': '4A0814', 'P': 'FFB8AA', 'B': 'F1E6CF', 'b': 'C8B48E', 'v': '8C7654', 'O': 'A5673F', 'o': '74431F', 'H': 'E6AE7C',
     'x': '4A4030', 'X': '7A6E56', 'z': 'A89C80', 'S': '98A2A8', 's': '5A626A', 'I': '12180F', 'i': '27331F', 'E': '9CC064', 'e': '5E7A48', 'C': 'BFE6EE', 'n': 'B9826A', 'N': 'E4BC9E'}

HAND = {
    # a heart of two leaves with the light of what is not born yet in it
    'life': ('................', '..kkkk....kkkk..', '.kLLLgk..kLLGgk.', 'kLWYLLgkkLYLLGgk', 'kLYLLLLggLLLLGgk', 'kLLLLLLGgLLLLGgk', 'kGLLGLLYYLLGLGgk', 'kGLLLGYWWYGLLGgk', '.kGLLYWWWWYLGgk.', '..kGLLYWWYLGgk..', '...kGLLYYLGgk...',
             '....kGLGgGgk....', '.....kGGgk......', '......kGgk......', '.......kk.......', '................'),
    'life_full': ('.W............W.', '..kkkk....kkkk..', '.kYYLGk..kYLGgk.', 'kYWWYLGkkYWYLGgk', 'kYWYLLLGGLYLLGgk', 'kYYLLYYYYYYLLGgk', 'kLLLYYWWWWYYLGgk', 'kLLYYWWWWWWYLGgk', '.kLLYWWWWWYLGgk.', 'W.kLYYWWWYLGgk.W',
                  '...kLLYWYLGgk...', '....kLLYLGgk....', '.....kLLGgk.....', '..W...kGgk...W..', '.......kk.......', '................'),
    'life_low': ('................', '..kkkk....kkkk..', '.kzXXxk..kzXxxk.', 'kzXXXxxkkXXXxxxk', 'kXXXkXxxkXXxxxxk', 'kXXkXXkxXkXXxxxk', 'kXXXkXXkXXkXxxxk', 'kxXXXkgkXkXXxxxk', '.kxXXkLgkXXxxxk.', '..kxXkgLgkXxxk..', '...kxXkgkXxxk...',
                 '....kxXkXxxk....', '.....kxXxxk.....', '......kxxk......', '.......kk.......', '................'),
    # your own, and the one a seed has become behind it
    'second_heart': ('................', '.kkk.kkk........', 'kPRRkRRrk.......', 'kPRRRRRrk.kk....', 'kRRRRRkkkkGLk...', 'kRRRRkLLGkkkk...', '.kRRkLYWLkLLgk..', '..kkLYWYLLLLGgk.', '...kLYYLLLLLGgk.', '...kLLLLYYLLGgk.', '...kGLLYWWYLGgk.',
                     '....kGLLYYLGgk..', '.....kGLLLGgk...', '......kGLGgk....', '.......kGgk.....', '........kk......'),
    # somebody who would rather be elsewhere, with a drop of cold sweat
    'cowed': ('................', '....kkkkkkk.....', '..kkBBBBBBBkk...', '.kBWWBBBBBBBbk..', '.kBWBBBBBBBBbkk.', 'kBBBkBBBkBBBbkCk', 'kBkkBBBBBkkBbkCk', 'kBWWWBBBWWWBbkkk', 'kBWkWBBBWkWBbvk.', 'kBWWWBBBWWWBbvk.',
              'kBBBBBBBBBBBbvk.', '.kBBBkkkBBBbk...', '.kbBBkdkBBbvk...', '..kbbkkkbbvk....', '...kkvvvvkk.....', '.....kkkk.......'),
    # half a heart, and it has put down roots
    'stands_on': ('................', '....kkkk........', '...kPPRRkk......', '..kPWPRRRk......', '..kPPRRRk.......', '..kRRRRRRk......', '..kRRRRRk.......', '..kRRRRRRk......', '...kRRRRk..k....', '....krRRRkkHk...', '....kkrRrkOok...',
                  '...kHOkrkOok....', '..kHOokkkOokk...', '.kHOkkOkkkHOOkk.', 'kOok.kOk..kkOoOk', '.kk...k.....kkk.'),
}


# ------------------------------------------------------------------ everything

def open_wound():
    """A cut held by stitches. The middle one has given way, and its red thread hangs out."""
    rows = [['.'] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            along, off = (x - y) / 2, x + y - 15
            wide = 3.4 * (1 - (along / 7.2) ** 2)
            if abs(off) <= wide and abs(along) < 6.8:
                rows[y][x] = 'P' if off < -wide + 1.2 else 'r' if off > wide - 1.2 else 'd'
    for x, y, n in ((8, 1, 6), (2, 7, 6)):
        for i in range(n):
            rows[y + i][x + i] = 'W' if i == 0 else 'B' if i < n - 2 else 'b'
    for x, y, c in ((5, 4, 'W'), (6, 5, 'b'), (10, 9, 'B'), (11, 10, 'b'), (9, 9, 'R'), (9, 10, 'R'), (10, 11, 'R'), (10, 12, 'R'), (9, 13, 'P'), (9, 14, 'R')):
        rows[y][x] = c
    full = {(x, y) for y in range(16) for x in range(16) if rows[y][x] != '.'}
    for x, y in full:
        for p, q in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if 0 <= p < 16 and 0 <= q < 16 and rows[q][p] == '.':
                rows[q][p] = 'k'
    return grid([''.join(r) for r in rows], C)


def weakening(n):
    """n thorns that point down, one under the other: how far down somebody is."""
    rows = [['.'] * 16 for _ in range(16)]
    top = {1: 5, 2: 3, 3: 1}[n]
    for i in range(n):
        for x in range(2, 14):
            y = top + i * 5 + (x - 2 if x < 8 else 13 - x) * 2 // 3
            for d, c in ((-1, 'k'), (0, 'L' if x < 8 else 'E'), (1, 'E' if x < 8 else 'e'), (2, 'k')):
                if 0 <= y + d < 16 and not (c == 'k' and rows[y + d][x] != '.'):
                    rows[y + d][x] = c
            if x in (2, 13):
                for d in (0, 1):
                    rows[y + d][x + (-1 if x == 2 else 1)] = 'k'
    return grid([''.join(r) for r in rows], C)


def pictures():
    """Every picture by its file name, without .png."""
    out = {name: draw() for name, draw in PICTURE.items()}
    for name, rows in HAND.items():
        out[name] = grid(rows, C)
    out['open_wound'] = open_wound()
    for n in (1, 2, 3):
        out['weakening_%d' % n] = weakening(n)
    return out


def main(assets, sheets=None):
    all_ = pictures()
    folder = os.path.join(assets, 'textures/gui/chaos_primogenitor')
    os.makedirs(folder, exist_ok=True)
    for name, image in all_.items():
        image.save(os.path.join(folder, name + '.png'))
    if sheets:
        from generate import wall
        large, small = [(n, i) for n, i in all_.items() if i.size[0] == 32], [(n, i) for n, i in all_.items() if i.size[0] == 16]
        a, b = wall(large, 5, 7), wall(small, 10, 7, (32, 48))
        both_ = Image.new('RGBA', (max(a.size[0], b.size[0]), a.size[1] + b.size[1]), (52, 54, 60, 255))
        both_.paste(a, (0, 0))
        both_.paste(b, (0, a.size[1]))
        both_.save(os.path.join(sheets, 'small_pictures.png'))
    return all_


if __name__ == '__main__':
    print(len(main(*sys.argv[1:3])), 'files')
