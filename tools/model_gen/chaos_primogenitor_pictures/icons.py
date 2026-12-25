"""The wheel pictures of the Chaos Primogenitor pathway and its HUD icon.

python3 tools/model_gen/chaos_primogenitor_pictures/icons.py src/main/resources/assets/circle_of_inevitability [folder for a contact sheet]

  textures/gui/ability_menus/chaos_primogenitor/KEY.png    32x32, one per wheel entry (KEY as in ChaosPrimogenitor.java), in an egg held by
                                                           a ring of wood (brush.frame): what the ring is made of tells the Sequence
  textures/gui/pathway_icons/chaos_primogenitor.png        16x16, the egg held by roots, a crack in it and a small star inside

To add one: a function under @wheel(GROUND) named as the entry's key; new() gives an empty Ink in 16 x 16 units and the function returns
the layers, the lowest first (over(...) gives a thing its own dark line). The wheels of keys 3, 4, 6 and 7 are lists that show an icon only
18 pixels large: one big thing, no small print.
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
from brush import (ARMS, BARK, BLEACHED, BONE, CANDLES, CHESTNUT, CLOTH, COS, DUSK, EMERALD, FLAME, FROST, GARDEN, GOLD, INK, IRON, LEAF, MOSS, NIGHT, OAK, OLD_RED,  # noqa: E402
                   PILLARS, RED_GLASS, SEEDS, SHELL, SIN, SKIN, SKY, SOIL, SPRING, STARS, STONE, TAU, VALLEY, VILLAIN, VIOLET, WHITE, WILDS, Ink, alpha, around,
                   arrow, bent_arrow, black_fire, blur, both, bolt, candle, dots, egg, eyes, feather, figure, flame, flat, frame, glow, grid, ground_mask, halo, hand,
                   inside, leaf, leaf_lit, lit, moved, oak_leaf, over, person, picture, quills, ramp, rgb, root, seed, shell_half, smooth, soft_noise, somebody, sparkle, spring_flame, sprig, stack, star,
                   thread, turned, under, under_, within, without)

WHEEL = {}


def wheel(ground, window=False):
    """window: the picture is seen through the ring instead of lying on it (for what would fill the whole square)."""
    def take(fn):
        def draw():
            layers = fn(lambda: Ink(32))
            art = layers if isinstance(layers, Image.Image) else stack(*layers)
            if window:
                a = np.asarray(stack(under((alpha(art) > .93).astype(float)), art)).copy()
                a[ground_mask(32, .925) < .5] = 0
                return stack(frame(ground), Image.fromarray(a, 'RGBA'))
            return stack(frame(ground), under((alpha(art) > .93).astype(float)), art)
        WHEEL[fn.__name__] = draw
        return fn
    return take


# ------------------------------------------------------------------ key 1, Villain

@wheel(VILLAIN)
def intimidate(new):
    """A hood, and nothing in it but the look."""
    cowl = new().blob([(8, 1.7), (10.9, 2.7), (12.5, 6.2), (12.3, 9.8), (13.9, 13.0), (11.4, 14.7), (4.6, 14.7), (2.1, 13.0), (3.7, 9.8), (3.5, 6.2), (5.1, 2.7)])
    hole = new().blob([(8, 3.7), (10.3, 5.2), (11.0, 8.2), (9.7, 11.0), (8, 12.2), (6.3, 11.0), (5.0, 8.2), (5.7, 5.2)])
    folds = new().curve([(4.3, 10.4), (4.7, 12.4), (4.2, 14.4)], .5).curve([(11.7, 10.4), (11.3, 12.4), (11.8, 14.4)], .5)
    clasp = new().dot(8, 12.8, .95)
    return over(lit(cowl.mask, *CLOTH, r=1.7), flat(folds.mask, CLOTH[0]), flat(under_(hole), NIGHT), flat(hole.mask, '060705')), eyes(new, 8, 7.7, 1.55, 1.25, 'FFE9D8', .55, 'E04048'), over(lit(clasp.mask, *CHESTNUT))


@wheel(VILLAIN)
def merciless(new):
    """The boot, and the flower."""
    boot = new().poly([(6.6, 1.8), (13.0, 1.8)] + smooth([(13.0, 1.8), (12.6, 5.4), (13.2, 8.2), (13.0, 10.4)], 6) + [(1.9, 10.4)] + smooth([(1.9, 10.4), (2.1, 8.4), (4.3, 7.4), (6.7, 6.2), (6.6, 1.8)], 8))
    sole = new().poly([(1.6, 10.2), (13.5, 10.2), (13.5, 13.0), (10.0, 13.0), (9.5, 11.6), (1.8, 11.6)])
    cuff = new().line([(6.7, 2.6), (12.9, 2.6)], 1.7)
    seam, toe = new().curve([(12.8, 7.6), (9.6, 7.4), (7.4, 6.4)], .5), new().curve([(3.6, 7.9), (4.9, 8.5), (5.3, 10.0)], .5)
    strap, buckle = new().curve([(6.8, 5.0), (9.6, 5.6), (12.7, 4.9)], .9), new().dot(9.3, 5.5, .75)
    stalk = new().curve([(8.4, 14.5), (7.0, 14.0), (5.4, 13.6)], .7)
    petals = new()
    for a in range(5):
        petals.dot(*around(4.0, 13.3, 1.25, a * 72 - 60), .9)
    return over(lit(stalk.mask, *LEAF), leaf_lit(new, 7.3, 14.2, 2.1, .7, 62)), over(lit(petals.mask, *RED_GLASS), flat(new().dot(4.0, 13.3, .62).mask, GOLD[3])), over(lit(boot.mask, *CLOTH, r=1.6), flat(both(seam.mask, toe.mask), CLOTH[0]), lit(cuff.mask, *CHESTNUT),
        lit(strap.mask, *CHESTNUT), flat(buckle.mask, GOLD[2]), lit(sole.mask, *BARK, r=.8))


@wheel(VILLAIN)
def human_shield(new):
    """A shield with a face, and the face would rather be elsewhere."""
    shape = [(2.9, 3.1), (8, 2.4), (13.1, 3.1), (13.0, 7.8), (11.4, 11.8), (8, 14.8), (4.6, 11.8), (3.0, 7.8)]
    outer = new().poly(shape)
    skin = new().poly([(8 + (x - 8) * .76, 8.1 + (y - 8.1) * .78) for x, y in shape])
    hair = new().blob([(4.0, 3.6), (12.0, 3.6), (12.0, 6.0), (10.4, 5.1), (8.6, 5.9), (6.6, 5.0), (5.2, 6.1), (4.1, 6.6)])
    whites, pupils = new().oval(6.3, 7.8, 1.25, 1.4).oval(9.7, 7.8, 1.25, 1.4), new().dot(6.5, 8.1, .48).dot(9.5, 8.1, .48)
    brows = new().line([(4.9, 6.1), (6.8, 5.5)], .5).line([(11.1, 6.1), (9.2, 5.5)], .5)
    gasp, sweat = new().oval(8, 11.3, 1.15, 1.0), new().drop(11.0, 8.4, .5)
    grip = []
    for x, y, a in ((13.7, 5.0, 82), (13.8, 6.7, 90), (13.5, 8.4, 98)):
        grip.append(over(lit(new().line(moved([(0, -1.2), (0, 1.3)], x, y, 1, a), 1.45).mask, *CLOTH, r=.8)))
    return over(lit(outer.mask, *CHESTNUT, r=1.0), inside(stack(lit(skin.mask, *SKIN, r=1.3), flat(hair.mask, '4A2C18')), skin.mask)), flat(brows.mask, '4A2C18'), under(whites.mask, .8, '7C4C3A'), flat(whites.mask, WHITE), flat(pupils.mask, NIGHT), flat(gasp.mask, '4A1418'), flat(
        sweat.mask, 'BFE6EE'), *grip


@wheel(VILLAIN)
def shakedown(new):
    """Turned upside down and shaken until it has nothing left."""
    at = lambda pts: moved(pts, 8.2, 5.4, 1.0, 9)
    bag = new().blob(at([(0, -3.9), (2.8, -3.0), (3.9, -.2), (2.6, 2.4), (1.4, 3.6), (-1.4, 3.6), (-2.6, 2.4), (-3.9, -.2), (-2.8, -3.0)]))
    mouth = new().poly(at([(-1.3, 3.6), (1.3, 3.6), (2.3, 5.2), (.8, 4.8), (0, 5.4), (-.9, 4.8), (-2.2, 5.2)]))
    cord = new().line(at([(-1.7, 3.6), (1.7, 3.6)]), .85)
    creases = new().curve(at([(-1.2, 2.6), (-1.6, 1.0), (-1.3, -.4)]), .42).curve(at([(1.0, 2.6), (1.5, 1.2), (1.2, .2)]), .42)
    patch = new().poly(at([(.4, -2.0), (2.3, -1.7), (2.1, .1), (.3, -.2)]))
    shake = new().arc(8.2, 5.4, 6.0, 5.2, 160, 205, .6).arc(8.2, 5.4, 6.0, 5.2, -20, 25, .6)
    gem = new().poly([(7.1, 11.0), (8.9, 11.0), (9.7, 12.2), (8.0, 14.6), (6.3, 12.2)])
    facet = new().poly([(7.4, 11.4), (8.3, 11.4), (7.9, 12.3), (6.9, 12.3)])
    coins, face = new(), new()
    for x, y in ((4.5, 11.6), (11.4, 11.2), (11.0, 13.6)):
        coins.dot(x, y, 1.1)
        face.dot(x + .1, y + .1, .42)
    return flat(shake.mask, 'E6CFA8', .8), over(lit(bag.mask, *CHESTNUT, r=1.6), flat(creases.mask, CHESTNUT[0]), lit(patch.mask, *OAK), lit(mouth.mask, *CHESTNUT)), over(lit(cord.mask, *OLD_RED)), over(lit(coins.mask, *GOLD), flat(face.mask, GOLD[1])), over(
        lit(gem.mask, *EMERALD), flat(facet.mask, EMERALD[3], .9))


@wheel(VILLAIN)
def exit(new):
    """The door is still moving. There is only smoke."""
    post = new().poly([(3.0, 13.9), (3.0, 4.4), (4.4, 2.5), (8.8, 2.5), (9.9, 4.2), (9.9, 13.9)])
    way = new().poly([(4.2, 13.9), (4.2, 4.8), (5.0, 3.6), (8.4, 3.6), (8.9, 4.6), (8.9, 13.9)])
    v = np.mgrid[0:32, 0:32][0] / 31.
    light = picture(ramp((v - .2) * 1.7, 'FFF8E0', 'F8DCA0', 'D89A50'), way.mask)
    who = new().dot(6.6, 6.4, .95).line([(5.1, 5.9), (8.1, 5.9)], .6).poly([(5.9, 5.8), (6.1, 4.7), (7.2, 4.7), (7.4, 5.8)]).blob([(6.6, 6.9), (7.9, 8.2), (8.5, 12.4), (6.8, 12.0), (5.0, 12.8), (5.4, 8.2)])
    door = new().poly([(9.6, 3.0), (13.4, 4.2), (13.4, 15.0), (9.6, 13.9)])
    planks = new().line([(11.4, 3.8), (11.4, 14.3)], .4)
    bands = new().line([(9.8, 5.6), (13.2, 6.6)], .7).line([(9.8, 11.4), (13.2, 12.4)], .7)
    knob = new().dot(12.6, 9.6, .6)
    smoke = new()
    for x, y, r in ((2.6, 13.0, 1.5), (4.6, 12.7, 1.4), (6.4, 13.4, 1.4), (8.4, 13.5, 1.1), (3.6, 11.3, .9)):
        smoke.dot(x, y, r)
    return over(lit(post.mask, *BARK), light), inside(flat(who.mask, '1C1410'), way.mask), over(lit(door.mask, *CHESTNUT, r=1.2), flat(planks.mask, CHESTNUT[0]), lit(bands.mask, *IRON), lit(knob.mask, *GOLD)), over(lit(smoke.mask, '46463E', '77776C', 'AEAEA2', 'E2E2D8', r=1.3))


# ------------------------------------------------------------------ key 2, Gardener

@wheel(GARDEN)
def prune(new):
    """Great shears, and the sprig that was in the way."""
    grips, blades, edges = new(), new(), new()
    for s in (-1, 1):
        blades.poly([(8 + s * .1, 9.2), (8 - s * 1.5, 8.6)] + smooth([(8 - s * 1.5, 8.6), (8 + s * .9, 5.4), (8 + s * 3.6, 1.7)], 6) + smooth([(8 + s * 3.6, 1.7), (8 + s * 4.3, 4.2), (8 + s * 2.6, 7.4), (8 + s * .9, 9.6)], 6))
        edges.line(smooth([(8 - s * .4, 7.3), (8 + s * 1.3, 5.0), (8 + s * 3.4, 2.2)], 6), .5)
        grips.line([(8 - s * .6, 9.0), (8 - s * 4.2, 14.2)], 1.6)
    ends = new()
    for s in (-1, 1):
        ends.line([(8 - s * 2.6, 11.8), (8 - s * 4.2, 14.2)], 2.0)
    pin = new().dot(8, 8.8, .85)
    return over(lit(grips.mask, *IRON), over(lit(ends.mask, *CHESTNUT))), over(lit(blades.mask, *IRON, r=1.0), flat(edges.mask, WHITE, .9)), over(lit(pin.mask, *GOLD)), sprig(new, 8.0, 5.0, .95, 0)


@wheel(GARDEN)
def mow(new):
    """One swing, and the row lies down."""
    snath = new().curve([(3.0, 14.3), (5.0, 11.4), (7.8, 8.0), (11.2, 2.9)], 1.35)
    nib = new().line([(6.5, 9.4), (8.7, 10.6)], 1.2)
    blade = new().poly(smooth([(12.0, 2.2), (8.4, 1.2), (4.4, 2.5), (1.3, 7.4)], 8) + smooth([(1.3, 7.4), (4.6, 5.2), (7.8, 4.6), (11.2, 5.0)], 8))
    keen = new().curve([(1.8, 6.8), (4.6, 4.8), (7.8, 4.2), (10.8, 4.5)], .55)
    stalks, ears = new(), []
    for x, y, a, n in ((9.4, 14.6, 4, 3), (11.6, 14.1, 14, 4), (13.2, 12.6, 30, 3)):
        tip = moved([(0, -3.2)], x, y, 1, a)[0]
        stalks.line([(x, y), tip], .6)
        e = new()
        for i in range(n):
            e.oval(*moved([((-.45, .45)[i % 2], -3.0 - i * .8)], x, y, 1, a)[0], .75, .75)
        ears.append(over(lit(e.mask, *GOLD, r=.8)))
    return over(lit(stalks.mask, *GOLD)), *ears, over(lit(snath.mask, *CHESTNUT), lit(nib.mask, *CHESTNUT)), over(lit(blade.mask, *IRON, r=1.0), flat(keen.mask, WHITE, .9))


@wheel(GARDEN)
def garden_bed(new):
    """Four of one kind, in a frame of boards."""
    dirt = new().poly([(3.4, 9.0), (12.6, 9.0), (13.8, 11.4), (2.2, 11.4)])
    board = new().poly([(1.9, 11.0), (14.1, 11.0), (13.7, 14.0), (2.3, 14.0)])
    seams = new().line([(2.2, 12.5), (13.8, 12.5)], .4)
    nails = new().dot(3.2, 11.8, .36).dot(12.8, 11.8, .36)
    plants = []
    for x, y, k in ((6.3, 9.6, .8), (10.0, 9.4, .8), (4.0, 10.8, 1.0), (8.1, 10.9, 1.0), (12.0, 10.8, 1.0))[0:0] + ((3.9, 10.7, .95), (6.7, 10.0, .95), (9.4, 10.0, .95), (12.1, 10.7, .95)):
        s = new().line([(x, y), (x, y - 5.2 * k)], .6)
        l = new()
        for h, a in ((.9, 58), (.9, -58), (2.6, 48), (2.6, -48)):
            leaf(l, x, y - h * k, 1.9 * k, .62 * k, a)
        b = new().dot(x, y - 5.6 * k, 1.05 * k)
        c = new().dot(x - .2, y - 5.8 * k, .4 * k)
        plants.append(over(lit(both(s.mask, l.mask), *LEAF), lit(b.mask, *RED_GLASS), flat(c.mask, GOLD[3])))
    return over(lit(dirt.mask, *SOIL)), *plants, over(lit(board.mask, *CHESTNUT, r=1.2), flat(seams.mask, CHESTNUT[0]), flat(nails.mask, IRON[2]))


@wheel(GARDEN)
def concoct(new):
    """Mortar and pestle: two herbs that do not know yet what they will be."""
    herbs = over(leaf_lit(new, 5.8, 8.6, 5.0, 1.3, -30), leaf_lit(new, 7.2, 8.6, 6.2, 1.2, -6))
    poppy = new()
    for a in range(5):
        poppy.dot(*around(3.7, 5.8, .95, a * 72), .75)
    pestle = new().line([(9.0, 9.0), (12.4, 3.0)], lambda t: 1.35 + .5 * abs(t - .3))
    knob = new().dot(12.5, 2.9, 1.2)
    bowl = new().poly([(2.4, 7.9), (13.6, 7.9)] + smooth([(13.6, 7.9), (12.6, 11.2), (10.0, 13.2)], 6) + [(11.4, 14.6), (4.6, 14.6)] + smooth([(6.0, 13.2), (3.4, 11.2), (2.4, 7.9)], 6))
    lip = new().line([(2.5, 8.2), (13.5, 8.2)], 1.3)
    band = new().curve([(3.5, 10.7), (8, 11.5), (12.5, 10.7)], .6)
    return herbs, over(lit(poppy.mask, *RED_GLASS), flat(new().dot(3.7, 5.8, .5).mask, NIGHT)), over(lit(both(pestle.mask, knob.mask), *CHESTNUT)), over(lit(bowl.mask, *SHELL, r=1.7), flat(band.mask, CHESTNUT[2], .9)), over(lit(lip.mask, *SHELL))


@wheel(GARDEN, window=True)
def hedge(new):
    """For you a gate. For everybody else thorns."""
    thorny = ('8A6A48', 'D8BC90', 'FFF6E2')
    def spikes(*those):
        m = new()
        for x, y, a, k in those:
            m.poly(moved([(-1.15, .8), (-.35, -k * .5), (.15, -k), (.45, -k * .5), (1.15, .8)], x, y, 1, a))
        return over(lit(m.mask, *thorny, r=.8))
    rows = []
    for j, (y, n) in enumerate(((8.0, 4), (11.2, 5), (14.4, 4))):
        for i in range(n):
            x = 8 + (i - (n - 1) / 2) * 3.5
            rows.append(over(leaf_lit(new, x, y + 2.2, 4.6, 1.75, (i * 67 + j * 41) % 70 - 35), line='14240E'))
        if j < 2:
            rows.append(spikes(*(((4.6, 10.6, -52, 3.4), (11.2, 10.4, 48, 3.6)) if j == 0 else ((8.0, 13.2, 6, 3.8),))))
    berries = new().dot(5.0, 13.2, 1.0).dot(12.3, 12.6, 1.0)
    return spikes((4.2, 7.6, -24, 4.6), (8.0, 6.8, 4, 5.4), (11.4, 7.6, 15, 4.6)), *rows, over(lit(berries.mask, *RED_GLASS))


# ------------------------------------------------------------------ key 3, Heretic Spellmaster

@wheel(CANDLES)
def magic_circle(new):
    """Red thread on the ground, and a candle wherever it turns."""
    x, y, a, b = 8, 9.6, 5.9, 3.5
    ring = new().oval(x, y, a, b, width=.6)
    pts = [(x + a * .82 * COS(TAU * (i * 2 / 5) - TAU / 4), y + b * .82 * SIN(TAU * (i * 2 / 5) - TAU / 4)) for i in range(6)]
    ring.line(pts, .5)
    floor = new().oval(x, y, a, b)
    lights = [candle(new, cx, cy, long_, 1.35 * k, k=k) for cx, cy, long_, k in ((5.0, 7.3, 2.3, .85), (11.0, 7.3, 2.3, .85), (2.6, 11.0, 3.4, 1.05), (13.4, 11.0, 3.4, 1.05), (8, 14.6, 3.4, 1.15))]
    return over(flat(floor.mask, '1A0709')), halo(ring.mask, 1.2, 'D04A56', .5), flat(np.clip(ring.mask * 1.5, 0, 1), 'F0606A'), *lights


@wheel(CANDLES, window=True)
def undying_lands(new):
    """The ground is awake, and red threads hang out of it like roots."""
    threads = new()
    for pts in (((3.6, 6.8), (2.9, 9.2), (3.9, 11.0), (2.9, 12.8)), ((6.0, 9.4), (5.4, 11.8), (6.4, 13.2), (5.8, 15.2)), ((10.0, 9.4), (10.7, 11.6), (9.7, 13.2), (10.4, 15.0)), ((12.4, 6.8), (13.2, 9.0), (12.2, 10.8), (13.2, 12.6))):
        root(threads, pts, 1.4, .5)
    clod = new().poly(smooth([(1.7, 4.8), (3.0, 7.6), (4.8, 9.4), (6.0, 11.4), (8.0, 12.9), (10.0, 11.4), (11.2, 9.4), (13.0, 7.6), (14.3, 4.8)], 5))
    stones = new().dot(4.9, 7.4, .5).dot(11.3, 7.6, .55).dot(8.8, 11.6, .5).dot(6.7, 11.0, .4)
    turf = new().blob([(1.4, 4.7), (3.2, 3.5), (8, 3.1), (12.8, 3.5), (14.6, 4.7), (13.2, 5.7), (11.8, 5.3), (10.6, 6.2), (9.2, 5.4), (7.6, 6.1), (6.2, 5.4), (4.8, 6.4), (3.4, 5.5), (2.4, 6.0)])
    for x, y, a in ((3.4, 4.2, -16), (5.4, 3.9, 10), (10.4, 3.9, -8), (12.6, 4.2, 18), (7.9, 3.6, 0)):
        turf.poly(moved([(-.6, .4), (0, -2.3), (.6, .4)], x, y, 1, a))
    lid = smooth([(-3.0, 0), (-1.5, -1.4), (0, -1.75), (1.5, -1.4), (3.0, 0)])
    white = new().poly([(8 + p, 8.7 + q) for p, q in lid] + [(8 + p, 8.7 - q * .9) for p, q in reversed(lid)])
    iris, slit = new().dot(8, 8.6, 1.35), new().oval(8, 8.6, .48, 1.1)
    return halo(threads.mask, 1.4, 'D04A56', .4), over(lit(threads.mask, '8E1B2B', 'E05060', 'FFB8AA')), over(lit(clod.mask, '2E1C12', '573822', '86603C', 'BC9264', r=1.5), flat(stones.mask, 'C8B48E')), over(lit(turf.mask, *LEAF)), under(white.mask), lit(white.mask, *SHELL), inside(
        stack(under(iris.mask, .7), lit(iris.mask, *RED_GLASS), flat(slit.mask, NIGHT)), white.mask), flat(new().dot(7.5, 8.0, .35).mask, WHITE)


@wheel(CANDLES)
def soul_traversal(new):
    """You stand where it stood. It stands where you stood."""
    ghost, solid = person(new(), 4.9, 4.2, .98), person(new(), 11.1, 4.2, .98)
    up = bent_arrow(new(), [(4.6, 3.4), (6.6, 1.9), (9.4, 1.9), (11.6, 3.9)], .95, 2.4)
    down = bent_arrow(new(), [(11.4, 12.7), (9.4, 14.2), (6.6, 14.2), (4.4, 12.3)], .95, 2.4)
    e = new().dot(4.4, 5.5, .34).dot(5.4, 5.5, .34)
    return halo(ghost.mask, 1.6, 'BFD8E8', .6), over(lit(ghost.mask, '7C96A8', 'B4CCD8', 'E8F4F8', WHITE), flat(e.mask, '2A3A46')), over(lit(solid.mask, *CHESTNUT)), over(lit(both(up.mask, down.mask), '8E1B2B', 'D04A56', 'FFB8AA'))


@wheel(CANDLES)
def blood_spirit(new):
    """Blood gets up. It is wound out of thread, and it has hands."""
    pool, ring = new().oval(8, 13.4, 5.4, 1.4), new().oval(8, 13.4, 3.9, .8, width=.4)
    rags = new()
    for x, y, x2, w in ((5.6, 13.4, 5.0, 1.5), (7.2, 13.9, 6.6, 1.6), (8.8, 13.9, 9.4, 1.6), (10.4, 13.4, 11.0, 1.5)):
        rags.line(smooth([(8 + (x - 8) * .9, 7.6), (x + (8 - x) * .12, 10.6), (x2, y)]), lambda t, w=w: w * 1.25 * (1 - .72 * t))
    trunk = new().blob([(8, 5.2), (10.8, 5.7), (11.4, 7.4), (10.2, 9.6), (8, 10.6), (5.8, 9.6), (4.6, 7.4), (5.2, 5.7)])
    arms, claws = new(), new()
    for s in (-1, 1):
        arms.curve([(8 + s * 2.6, 6.4), (8 + s * 4.9, 7.4), (8 + s * 5.2, 4.6)], lambda t: 1.6 - .5 * t)
        for a in (-34, 0, 34):
            claws.poly(moved([(-.42, .4), (0, -2.3), (.42, .4)], 8 + s * 5.2, 4.2, 1, a + s * 6))
    head = new().blob([(8, 1.3), (9.7, 2.2), (9.9, 4.2), (9.0, 5.6), (7.0, 5.6), (6.1, 4.2), (6.3, 2.2)])
    wound = new()
    for y in (6.6, 7.9, 9.2):
        wound.curve([(4.6, y + .5), (8, y + .9), (11.4, y - .6)], .42)
    e = new().poly([(6.6, 3.3), (7.7, 3.9), (6.9, 4.4)]).poly([(9.4, 3.3), (8.3, 3.9), (9.1, 4.4)])
    glint = new().line([(6.9, 2.3), (7.6, 1.9)], .5).line([(5.6, 6.5), (6.4, 6.1)], .5)
    m = both(rags.mask, trunk.mask)
    return over(lit(pool.mask, *OLD_RED), flat(ring.mask, 'C63C48')), halo(both(m, arms.mask, head.mask), 1.5, 'D04A56', .45), over(lit(both(arms.mask, claws.mask), *RED_GLASS, r=.8)), over(lit(m, *RED_GLASS, r=1.0), inside(flat(wound.mask, '3E0812', .9), trunk.mask)), over(
        lit(head.mask, *RED_GLASS, r=1.0)), flat(glint.mask, 'FFE4DC'), halo(e.mask, .8, 'FFD0C0', .7), flat(np.clip(e.mask * 1.4, 0, 1), WHITE)


@wheel(CANDLES)
def blood_armour(new):
    """A helmet of red glass, and red thread that runs down from it."""
    helm = new().poly(smooth([(3.6, 12.4), (3.2, 8.6), (3.8, 4.8), (5.8, 2.4), (8, 1.7), (10.2, 2.4), (12.2, 4.8), (12.8, 8.6), (12.4, 12.4)], 6) + [(10.6, 14.0), (8, 14.8), (5.4, 14.0)])
    brim = new().poly([(3.0, 6.6), (8, 7.4), (13.0, 6.6), (12.9, 8.0), (8, 8.9), (3.1, 8.0)])
    slit = new().poly([(4.0, 8.3), (7.3, 9.0), (7.3, 10.2), (4.3, 9.7)]).poly([(12.0, 8.3), (8.7, 9.0), (8.7, 10.2), (11.7, 9.7)])
    ridge = new().line([(8, 1.9), (8, 14.4)], .8)
    dark = new().poly([(8.4, 1.4), (13.2, 1.4), (13.2, 15), (8.4, 15)])
    holes = new()
    for x, y in ((5.6, 11.9), (6.6, 12.7), (5.7, 13.3), (10.4, 11.9), (9.4, 12.7), (10.3, 13.3)):
        holes.dot(x, y, .36)
    gleam = new().poly(smooth([(4.5, 6.2), (5.0, 4.2), (6.6, 2.7), (6.9, 3.6), (5.6, 4.8), (5.3, 6.3)], 4))
    e = new().dot(6.0, 9.5, .5).dot(10.0, 9.5, .5)
    threads = new()
    for x, y in ((4.2, 15.2), (6.2, 15.7), (9.8, 15.7), (11.8, 15.2)):
        threads.line([(x, 13.0), (x, y)], .6)
    return halo(helm.mask, 1.8, 'D04A56', .55), flat(threads.mask, 'D04A56'), over(lit(helm.mask, '3E0812', '98202F', 'C63C48', 'F89088', r=1.5), inside(flat(dark.mask, '4A0814', .42), helm.mask), flat(holes.mask, '2A040C'), lit(ridge.mask, '8E1B2B', 'E06A6A', 'FFC8BC'), flat(np.clip(slit.mask * 1.4, 0, 1), '1E0308'),
        lit(brim.mask, '6A1220', 'C63C48', 'FF9A8C'), flat(gleam.mask, 'FFE4DC')), halo(e.mask, .8, 'FFD0C0', .6), flat(e.mask, 'FFF0E8')


@wheel(CANDLES)
def life_burning(new):
    """A candle that burns at both ends, in the colour of spring."""
    wax = new().poly([(3.3, 10.2), (12.3, 7.8), (13.2, 11.0), (4.2, 13.4)])
    drip = new().line([(8.2, 11.4), (8.2, 14.1)], lambda q: 1.0 + .5 * q)
    wound = new().curve([(9.2, 8.2), (10.2, 9.9), (10.0, 12.0)], .7).curve([(10.6, 7.8), (11.6, 9.5), (11.4, 11.6)], .7)
    wicks = new().line([(3.8, 11.0), (3.0, 10.2)], .5).line([(12.6, 8.8), (13.2, 7.8)], .5)
    shine = new().line([(4.6, 10.7), (8.8, 9.6)], .7)
    return halo(new().dot(3.2, 7.4, 1.8).dot(12.9, 5.0, 1.8).mask, 2.2, SPRING[2], .6), over(lit(both(wax.mask, drip.mask), *SHELL, r=1.5), flat(shine.mask, WHITE, .9), inside(flat(wound.mask, OLD_RED[2]), wax.mask)), flat(wicks.mask, NIGHT), spring_flame(new, 3.1, 10.2, .86, lean=.3), spring_flame(new, 12.9, 7.8, .8, lean=-.3)


@wheel(CANDLES)
def evil_word(new):
    """One word, spoken clearly. It has thorns."""
    bubble, spikes = new().oval(8, 7.0, 4.9, 4.2).poly([(4.2, 9.2), (3.0, 14.6), (8.4, 10.8)]), new()
    for a in range(-168, 180, 24):
        if 96 < a < 160:
            continue
        x, y = lambda q, r=1.0: 8 + 4.8 * r * COS(math.radians(q)), lambda q, r=1.0: 7.0 + 4.1 * r * SIN(math.radians(q))
        spikes.poly([(x(a - 9), y(a - 9)), (x(a + 9), y(a + 9)), (x(a + 5, 1.4), y(a + 5, 1.4))])
    word = new().curve([(6.4, 9.3), (5.6, 7.0), (6.4, 4.7), (8, 4.0), (9.6, 4.7), (10.4, 7.0), (9.6, 9.3)], .75).curve([(8.3, 4.2), (7.5, 5.8), (8.6, 7.0), (8.0, 9.9)], .7).line([(5.0, 9.6), (6.6, 9.2)], .6).line([(11.0, 9.6), (9.4, 9.2)], .6)
    m = both(bubble.mask, spikes.mask)
    return halo(m, 1.6, '7E9A50', .5), edge(m, '9CC064'), lit(m, '060904', '10170D', '1C2816', '3A5030', r=1.4), halo(word.mask, 1.1, 'E04048', .8), flat(np.clip(word.mask * 1.4, 0, 1), 'FF8478')


@wheel(CANDLES)
def black_flame(new):
    """It hardly hurts. It eats what you are strong with."""
    embers = new().dot(3.9, 5.4, .5).dot(12.2, 4.4, .45).dot(12.8, 7.2, .4).dot(4.6, 3.4, .35)
    return halo(new().dot(8, 9.6, 4.4).mask, 2.6, 'A8C878', .75), black_fire(new, 8, 14.4, 1.36, .1, 'C0E088'), flat(embers.mask, 'C0E088', .9)


@wheel(CANDLES)
def new_life_ritual(new):
    """A woman of stone has opened her cloak, and in it is a way out."""
    cloak = new().poly(smooth([(8, 3.2), (10.6, 4.6), (12.9, 6.4), (13.8, 10.0), (14.3, 14.6)], 6) + smooth([(1.7, 14.6), (2.2, 10.0), (3.1, 6.4), (5.4, 4.6), (8, 3.2)], 6))
    way = new().poly(smooth([(4.9, 14.7), (5.4, 10.6), (6.5, 7.6), (8, 6.6), (9.5, 7.6), (10.6, 10.6), (11.1, 14.7)], 6))
    v, u = (np.mgrid[0:32, 0:32] + .5) / 2
    light = picture(ramp(np.hypot((u - 8) * 1.35, (v - 11.6) * .78) / 4.0, WHITE, 'F0FFA8', 'B4CE4C', '5C7A1C'), way.mask)
    folds = new()
    for s in (-1, 1):
        folds.curve([(8 + s * 2.6, 6.2), (8 + s * 4.3, 9.4), (8 + s * 4.6, 14.4)], .5).curve([(8 + s * 4.6, 6.6), (8 + s * 5.4, 10.0), (8 + s * 5.7, 14.4)], .45)
    hands = new().dot(5.4, 9.4, .95).dot(10.6, 9.4, .95)
    hood = new().blob([(8, .8), (9.9, 1.8), (10.5, 4.0), (10.2, 6.0), (8, 7.0), (5.8, 6.0), (5.5, 4.0), (6.1, 1.8)])
    head = dots(over(lit(hood.mask, *STONE, r=1.3)), {'26282E': '14-17,5 13,6-6 18,6 13,7 18,7 13,8 18,8 13,9 18,9 14,10 17,10'.replace('6-6', '6'), 'F4F4EE': '14-17,6 14-15,7', 'D0D0C8': '16-17,7 14-17,8 14-15,9', 'A0A29E': '16-17,9 15-16,10 17,8', '43464A': '14,8 17,8', 'E6E6DE': '15,8'})
    return over(lit(cloak.mask, *STONE, r=1.7), flat(folds.mask, STONE[0], .9)), over(light), halo(way.mask, 1.2, SPRING[2], .3), over(lit(hands.mask, *STONE)), head


@wheel(CANDLES)
def command_evil(new):
    """It has horns, it has a collar, and it is listening."""
    bone = new().oval(7.4, 6.6, 4.1, 3.7).poly([(4.8, 9.0), (10.0, 9.0), (9.6, 11.6), (5.2, 11.6)])
    horns = new()
    for s in (-1, 1):
        horns.curve([(7.4 + s * 3.0, 4.6), (7.4 + s * 4.8, 3.6), (7.4 + s * 4.6, 1.4)], lambda t: 1.9 - 1.5 * t)
    holes = new().oval(5.8, 7.0, 1.2, 1.25).oval(9.0, 7.0, 1.2, 1.25).poly([(7.4, 8.3), (8.0, 9.3), (6.8, 9.3)])
    e = new().dot(6.0, 7.1, .5).dot(8.9, 7.1, .5)
    teeth = new().line([(6.5, 10.4), (6.5, 11.6)], .4).line([(7.4, 10.4), (7.4, 11.6)], .4).line([(8.3, 10.4), (8.3, 11.6)], .4)
    collar, studs = new().curve([(4.3, 12.3), (7.4, 13.2), (10.5, 12.3)], 1.7), new().dot(5.6, 12.8, .4).dot(7.4, 13.2, .4)
    leash = new().curve([(9.4, 13.0), (12.0, 13.6), (13.2, 10.8), (12.0, 7.6), (13.6, 4.4)], .85)
    ring = new().oval(9.3, 12.9, .85, width=.5)
    return over(lit(leash.mask, *RED_GLASS)), over(lit(horns.mask, *BARK)), over(lit(bone.mask, *BONE, r=1.5), flat(holes.mask, '120A08'), flat(teeth.mask, '3A3020')), halo(e.mask, 1.0, 'E04048', .8), flat(e.mask, 'FF8070'), over(lit(collar.mask, *OLD_RED), flat(studs.mask, GOLD[3])), over(
        lit(ring.mask, *GOLD))


# ------------------------------------------------------------------ key 4, Sower

@wheel(SEEDS)
def sow(new):
    """An open hand, and what falls out of it is awake."""
    sleeve, cuff = new().poly([(.8, 1.6), (3.6, .2), (6.6, 2.4), (4.2, 5.8)]), new().line([(6.7, 2.3), (4.2, 5.9)], 1.35)
    palm = new().blob([(5.0, 4.6), (7.0, 2.5), (10.4, 2.7), (12.2, 4.4), (11.2, 6.6), (7.6, 7.2), (5.6, 6.6)])
    gaps = new()
    for pts, w in ((((11.4, 4.2), (12.9, 5.8), (12.8, 8.2)), 1.7), (((10.0, 5.4), (11.0, 7.0), (10.8, 9.2)), 1.7), (((8.4, 5.8), (9.0, 7.4), (8.6, 9.3)), 1.65), (((6.4, 5.6), (6.6, 7.4), (6.0, 8.4)), 1.55)):
        palm.curve(pts, lambda t, w=w: w - .3 * t)
    gaps.curve([(9.9, 9.4), (9.9, 7.4), (9.2, 5.6)], .5).curve([(11.9, 8.6), (11.9, 6.8), (10.8, 5.0)], .5).curve([(7.4, 9.0), (7.8, 7.6), (7.4, 6.0)], .5)
    drops = []
    for x, y, k, a in ((8.0, 12.4, .95, 10), (4.4, 11.0, .74, -16), (11.7, 11.8, .76, 22)):
        m = seed(new(), x, y, k, a)
        c = new().line(moved([(-.1, -1.3), (.45, -.2), (-.2, .9)], x, y, k, a), .55)
        drops += [halo(m.mask, 1.5, SPRING[2], .6), over(lit(m.mask, *CHESTNUT), flat(np.clip(c.mask * 1.6, 0, 1), 'F4FFB0'))]
    return *drops, over(lit(palm.mask, *SKIN, r=1.1), inside(flat(np.clip(gaps.mask * 1.3, 0, 1), '4A2618'), palm.mask)), over(lit(sleeve.mask, *MOSS, r=1.2), lit(cuff.mask, *CHESTNUT))


@wheel(SEEDS)
def harvest(new):
    """Everything that is ripe, and what is in the first one is awake."""
    handle = new().arc(8, 8.8, 5.4, 7.0, 180, 360, 1.05)
    basket = new().poly([(2.4, 8.9), (13.6, 8.9), (12.2, 14.4), (3.8, 14.4)])
    weave = new()
    for j, y in enumerate((10.4, 11.8, 13.2)):
        for i in range(6):
            x = 3.2 + i * 1.95 + (j % 2) * .95
            weave.line([(x, y - .6), (x, y + .6)], .5)
    lines = new().line([(2.8, 11.1), (13.2, 11.1)], .4).line([(3.2, 12.5), (12.8, 12.5)], .4)
    rim = new().line([(2.2, 9.0), (13.8, 9.0)], 1.4)
    amber = ('7A3A12', 'C0702A', 'E8A44C', 'FFE4A8')
    fruits = []
    for x, y, r in ((5.0, 5.4, 1.7), (11.0, 5.4, 1.7), (3.8, 7.6, 1.5), (12.2, 7.6, 1.5)):
        fruits.append(over(lit(new().oval(x, y, r, r * 1.06).mask, *amber, r=1.0), leaf_lit(new, x, y - r * .7, 1.7, .6, 50 if x < 8 else -50)))
    m = new().oval(8, 6.2, 2.75, 2.95)
    slit = new().poly(smooth([(7.1, 6.3), (8, 4.6), (8.9, 6.3), (8, 8.0)], 5))
    return over(lit(handle.mask, *CHESTNUT)), *fruits, halo(m.mask, 1.8, SPRING[2], .7), over(lit(m.mask, *SPRING[:3], 'F4FFC0', r=1.2), flat(under_(slit), '4A5E12'), flat(slit.mask, '1C2608')), sparkle(new, 8, 6.3, 1.3, WHITE), over(
        lit(basket.mask, *CHESTNUT, r=1.4), flat(weave.mask, CHESTNUT[0], .85), flat(lines.mask, CHESTNUT[0], .7), lit(rim.mask, *CHESTNUT))


@wheel(SEEDS)
def the_cradle(new):
    """Something in it has two leaves on its head, and it is not asleep."""
    rockers = new().curve([(1.2, 11.6), (4.2, 14.1), (8, 14.9), (11.8, 14.1), (14.8, 11.6)], 1.35).line([(4.6, 11.0), (4.2, 13.8)], 1.1).line([(11.4, 11.0), (11.8, 13.8)], 1.1)
    tub = new().poly([(2.0, 7.6), (14.0, 7.6), (12.6, 12.4), (3.4, 12.4)])
    back = new().poly(smooth([(2.2, 8.0), (1.9, 4.6), (3.2, 2.6), (4.8, 3.6), (4.6, 8.0)], 6))
    slats = new()
    for x in (4.4, 6.8, 9.2, 11.6):
        slats.line([(x, 8.4), (x + (8 - x) * .12, 12.2)], .5)
    rim = new().line([(1.8, 7.8), (14.2, 7.8)], 1.35)
    pillow = new().blob([(4.2, 7.6), (4.8, 5.4), (7.0, 5.6), (7.4, 7.6)])
    head = new().blob([(8.6, 3.8), (11.0, 4.6), (11.8, 6.6), (11.4, 8.2), (5.8, 8.2), (5.4, 6.6), (6.2, 4.6)])
    look = new().dot(7.3, 6.2, .72).dot(9.9, 6.2, .72)
    return over(lit(back.mask, *CHESTNUT, r=1.0)), over(lit(pillow.mask, *SHELL)), sprig(new, 8.6, 4.2, .98, 0, SPRING, 58), over(lit(head.mask, *BARK, r=1.3)), halo(look.mask, 1.0, SPRING[2], .8), flat(np.clip(look.mask * 1.4, 0, 1), 'FBFFD0'), over(lit(rockers.mask, *CHESTNUT)), over(
        lit(tub.mask, *CHESTNUT, r=1.2), flat(slats.mask, CHESTNUT[0]), lit(rim.mask, *CHESTNUT))


@wheel(SEEDS)
def bestow_life(new):
    """It is not water."""
    at = lambda pts: moved(pts, 10.4, 5.4, 1, -16)
    body = new().poly(at([(-2.7, -2.5), (2.6, -2.5), (3.2, 3.0), (-3.0, 3.0)]))
    lip, band = new().line(at([(-2.8, -2.5), (2.7, -2.5)]), 1.1), new().line(at([(-2.8, 1.6), (3.0, 1.6)]), .6)
    grip = new().curve(at([(-1.2, -2.8), (.6, -4.4), (3.6, -3.6), (4.2, -.6), (3.1, 1.4)]), 1.0)
    spout, rose = new().line(at([(-2.6, 1.9), (-6.6, -2.4)]), lambda t: 2.1 - .8 * t), new().line(at([(-7.6, -1.3), (-5.9, -3.3)]), 1.5)
    falls = new()
    for x, y, k in ((2.7, 7.4, .72), (4.9, 8.6, .72)):
        falls.drop(x, y, k)
    petals = new()
    for a in range(6):
        petals.oval(*around(5.8, 12.6, 1.55, a * 60 + 10), .95, .95)
    greens = over(leaf_lit(new, 6.6, 14.6, 4.6, 1.15, 78), leaf_lit(new, 6.2, 15.0, 3.4, 1.0, -84))
    return over(lit(grip.mask, *IRON)), over(lit(both(spout.mask, rose.mask), *CHESTNUT)), over(lit(body.mask, *CHESTNUT, r=1.4), flat(band.mask, CHESTNUT[0]), lit(lip.mask, *CHESTNUT)), greens, halo(both(falls.mask, petals.mask), 1.5, SPRING[2], .75), over(
        lit(falls.mask, SPRING[1], SPRING[2], WHITE)), over(lit(petals.mask, *SHELL, r=.8), lit(new().dot(5.8, 12.6, 1.05).mask, *SPRING))


@wheel(SEEDS)
def surgery(new):
    """Steady hands, a clean edge and red thread."""
    cloth = new().poly([(2.0, 10.0), (12.6, 8.4), (14.2, 12.2), (3.4, 14.2)])
    cut = new().line([(4.6, 12.4), (12.0, 10.9)], .45)
    st = new()
    for i in range(4):
        x, y = 5.4 + i * 1.95, 12.2 - i * .4
        st.line([(x - .25, y - 1.1), (x + .35, y + 1.1)], .6)
    at = lambda pts: moved(pts, 5.4, 6.4, 1, 42)
    grip, blade = new().line(at([(0, .4), (0, 6.6)]), 1.5), new().poly(at(smooth([(-1.0, .6), (-1.0, -2.6), (-.2, -5.0)], 5) + smooth([(-.2, -5.0), (1.25, -3.2), (1.1, .6)], 5)))
    keen = new().line(at([(-.1, -4.4), (.85, -2.9), (.75, 0)]), .5)
    needle = new().curve([(13.6, 7.4), (13.0, 4.2), (10.4, 2.4), (7.4, 2.4)], lambda t: 1.15 - .85 * t)
    eye_ = new().dot(13.5, 6.7, .32)
    line = new().curve([(13.5, 6.6), (14.6, 8.6), (13.2, 10.4), (11.8, 10.4)], .6)
    return over(lit(cloth.mask, *SHELL, r=1.0), flat(cut.mask, '6A4A30'), flat(st.mask, OLD_RED[2])), over(lit(blade.mask, *IRON), flat(keen.mask, WHITE)), over(lit(grip.mask, *CHESTNUT)), over(lit(needle.mask, *IRON), flat(eye_.mask, NIGHT)), over(lit(line.mask, '8E1B2B', 'D04A56', 'FFB8AA'))


@wheel(SEEDS, window=True)
def merge_with_wood(new):
    """An old trunk. Somebody in it looks back."""
    trunk = new().poly(smooth([(5.0, .8), (4.3, 4.6), (4.3, 9.0), (3.6, 12.4), (1.4, 14.8)], 6) + smooth([(14.6, 14.8), (12.4, 12.4), (11.7, 9.0), (11.7, 4.6), (11.0, .8)], 6))
    limb = new().curve([(11.2, 6.0), (13.0, 4.8), (13.8, 2.6)], lambda t: 1.7 - .9 * t).curve([(4.8, 5.0), (2.8, 4.4), (1.9, 2.4)], lambda t: 1.6 - .9 * t)
    lines = new().curve([(6.0, 1.0), (5.6, 4.4), (5.4, 7.0)], .45).curve([(10.2, 1.0), (10.4, 3.4), (10.7, 6.2)], .45).curve([(5.6, 11.0), (4.8, 13.2), (3.6, 14.8)], .45).curve([(8.2, 12.2), (8.0, 13.4), (8.4, 15.0)], .45).curve([(10.6, 11.4), (11.2, 13.2), (12.6, 14.8)], .45).line([(8.0, 1.0), (8.1, 3.4)], .45)
    lip, hole = new().oval(8, 7.8, 3.1, 3.7), new().oval(8, 7.8, 2.25, 2.85)
    leaves = [over(leaf_lit(new, x, y, 2.4, .85, a)) for x, y, a in ((13.7, 3.0, 40), (13.6, 3.0, -30), (2.0, 2.9, -50), (2.2, 2.9, 24))]
    return over(lit(limb.mask, *OAK)), *leaves, over(lit(trunk.mask, *OAK, r=1.8), flat(lines.mask, OAK[0], .9), lit(lip.mask, *CHESTNUT)), dots(flat(hole.mask, '0C0805'), {'FFF6DC': '12-14,14 12-14,15 12-14,16 17-19,14 17-19,15 17-19,16', '0C0805': '13,15 14,15 17,15 18,15'})


@wheel(SEEDS)
def teem(new):
    """Rats, fleas and mould, and there is more of it than a moment ago."""
    heap = new().blob([(1.4, 14.6), (2.6, 12.0), (5.0, 11.4), (8, 10.6), (11.2, 11.2), (13.6, 12.0), (14.6, 14.6)])
    spots = new().dot(4.4, 13.2, .55).dot(8.4, 13.8, .6).dot(11.8, 13.0, .5).dot(6.4, 12.4, .4)
    tail = new().curve([(10.8, 9.6), (13.4, 9.4), (13.6, 6.4), (12.0, 4.6), (13.2, 2.8)], lambda t: 1.0 - .5 * t)
    body = new().blob([(2.4, 9.0), (4.2, 7.2), (6.0, 6.0), (8.8, 5.4), (11.4, 7.2), (12.0, 10.0), (10.6, 11.6), (6.4, 11.4), (4.4, 10.2), (2.6, 10.0)])
    ear, inner = new().dot(6.3, 5.7, 1.6), new().dot(6.3, 5.9, .8)
    feet = new().line([(6.0, 11.2), (5.2, 12.2)], .8).line([(10.2, 11.4), (9.4, 12.4)], .8)
    nose, look = new().dot(2.5, 9.3, .65), new().dot(5.0, 8.1, .75)
    whisk = new().line([(3.4, 9.6), (1.8, 11.0)], .3).line([(3.6, 9.8), (2.6, 11.6)], .3)
    caps = []
    for x, y, k in ((12.6, 12.2, 1.0), (3.2, 13.4, .8)):
        caps.append(over(lit(new().line([(x, y), (x, y + 1.8 * k)], .85 * k).mask, *SHELL), lit(new().poly([(x - 1.7 * k, y + .2)] + [(x - 1.7 * k * COS(a), y - 1.6 * k * SIN(a)) for a in np.linspace(0, math.pi, 12)] + [(x + 1.7 * k, y + .2)]).mask, *SPRING[:3], 'F4FFC0')))
    fleas = new()
    for x, y in ((2.8, 4.8), (4.0, 3.0), (8.9, 2.8), (10.6, 4.4), (7.0, 3.4), (2.2, 7.0)):
        fleas.dot(x, y, .42)
    return flat(fleas.mask, 'C6DE80'), over(lit(heap.mask, *MOSS, r=1.3), flat(spots.mask, 'C6DE80', .8)), over(lit(tail.mask, '7A4A40', 'B88070', 'E8B8A4')), over(lit(feet.mask, '7A4A40', 'B88070', 'E8B8A4'), lit(body.mask, '2E241E', '5A4A3E', '8C7866', 'C8B49C', r=1.6)), over(
        lit(ear.mask, '4A3A30', '7A6656', 'A89280'), flat(inner.mask, 'C08A7C')), flat(nose.mask, 'E8A494'), halo(look.mask, .9, 'E04048', .7), flat(np.clip(look.mask * 1.4, 0, 1), 'FF6858'), *caps


# ------------------------------------------------------------------ key 5, Banshee

@wheel(DUSK)
def death_shriek(new):
    """A face that is nearly all scream."""
    waves = new()
    for s in (-1, 1):
        for r in (5.2, 6.6):
            waves.arc(8, 9.4, r, r, 90 - s * 90 - 26, 90 - s * 90 + 26, .55)
    hair = new()
    for s in (-1, 1):
        for pts, w in ((((8, 2.6), (8 + s * 3.8, 1.8), (8 + s * 6.4, 2.6)), 2.6), (((8 + s * 1.6, 4.0), (8 + s * 4.6, 4.2), (8 + s * 6.9, 5.8)), 2.4), (((8 + s * 2.2, 6.6), (8 + s * 4.6, 7.4), (8 + s * 5.8, 9.4)), 2.0), (((8 + s * 2.2, 9.6), (8 + s * 4.0, 11.4), (8 + s * 4.6, 13.8)), 1.8)):
            hair.line(smooth(pts), lambda t, w=w: w * (1 - .85 * t))
    hair.oval(8, 4.4, 3.4, 3.0)
    face = new().blob([(8, 2.6), (10.6, 3.6), (11.3, 6.6), (10.6, 10.4), (9.4, 13.8), (8, 14.7), (6.6, 13.8), (5.4, 10.4), (4.7, 6.6), (5.4, 3.6)])
    sockets = new().poly(smooth([(5.6, 5.4), (7.2, 6.4), (7.0, 7.6), (5.7, 7.2)], 5)).poly(smooth([(10.4, 5.4), (8.8, 6.4), (9.0, 7.6), (10.3, 7.2)], 5))
    mouth, deep = new().oval(8, 11.1, 1.75, 2.7), new().oval(8, 11.6, 1.0, 1.7)
    cracks = new().line([(8.6, 2.8), (8.2, 4.2), (9.0, 5.2)], .42)
    return flat(waves.mask, 'FFF0D8', .9), over(lit(hair.mask, *CHESTNUT, r=1.0)), over(lit(face.mask, *SHELL, r=1.5), flat(under_(sockets) * .5, '8C7654'), flat(np.clip(sockets.mask * 1.4, 0, 1), '1A0C0A'), flat(cracks.mask, '8C7654')), flat(np.clip(mouth.mask * 1.3, 0, 1), '1A0608'), flat(deep.mask, '5A101C')


@wheel(DUSK)
def weakening_curse(new):
    """A sword that has wilted."""
    way = smooth([(11.0, 11.4), (11.2, 8.0), (11.0, 5.4), (9.4, 3.2), (6.9, 3.2), (5.2, 5.0), (4.7, 8.0), (4.6, 12.4)], 10)
    n = len(way) - 1
    left, right = [], []
    for i, (x, y) in enumerate(way):
        (x1, y1), (x2, y2) = way[max(0, i - 1)], way[min(n, i + 1)]
        d = math.hypot(x2 - x1, y2 - y1)
        w = 1.12 * min(1, (1 - i / n) / .24) ** .8
        left.append((x - (y2 - y1) / d * w, y + (x2 - x1) / d * w))
        right.append((x + (y2 - y1) / d * w, y - (x2 - x1) / d * w))
    blade, keen = new().poly(left + right[::-1]), new().line([((a + c * 2) / 3, (b + d * 2) / 3) for (a, b), (c, d) in zip(left, right)][2:-8], .5)
    guard, grip, knob = new().line([(8.0, 11.6), (14.0, 11.6)], 1.4), new().line([(11.0, 12.0), (11.0, 14.0)], 1.5), new().dot(11.0, 14.7, 1.05)
    shades = [over(lit(new().drop(x, y, k).mask, '0A0E08', '2A3A20', '5E7A48', 'B4D88C'), line='050805') for x, y, k in ((4.6, 12.6, .56), (7.9, 7.6, .62), (2.6, 9.6, .4))]
    return halo(blade.mask, 1.6, '9CC064', .75), over(lit(blade.mask, '4A5058', '8A949C', 'C8D0D4', WHITE, r=.8), flat(keen.mask, WHITE, .7)), *shades, over(lit(grip.mask, *CHESTNUT), lit(both(guard.mask, knob.mask), *GOLD))


@wheel(DUSK, window=True)
def wings(new):
    """Two of them, chestnut, and not a sound."""
    both_ = [quills(32, s, (15 if s < 0 else 16, 22), 13, 18, (10, 14, 17, 16, 12, 7), .34) for s in (-1, 1)]
    return [over(w, line='140A05') for w in both_]


@wheel(DUSK)
def feathers(new):
    """Seven feathers with edges."""
    lines = new().line([(1.2, 10.4), (3.0, 8.6)], .55).line([(7.0, 15.0), (8.6, 13.4)], .55)
    small, big = ('3E2010', '7A4824', 'A5673F', 'E6AE7C'), ('5E361A', '96582E', 'C98C5C', 'FFE0BC')
    return flat(lines.mask, 'FFF0D8', .85), feather(new, 2.0, 8.6, 9.0, 1.9, 44, small, True), feather(new, 7.9, 14.2, 9.0, 1.9, 34, small, True), feather(new, 2.4, 14.0, 15.0, 2.7, 40, big, True)


@wheel(DUSK)
def evil_summoning(new):
    """It stands up out of the ring, and it is taller than it should be."""
    ring, hole = new().oval(8, 13.0, 5.9, 1.9, width=.75), new().oval(8, 13.0, 5.6, 1.7)
    smoke = new().poly(smooth([(4.6, 13.4), (4.0, 10.6), (2.3, 9.4), (3.1, 7.2), (5.2, 6.4), (5.6, 4.6), (8, 3.6), (10.4, 4.6), (10.8, 6.4), (12.9, 7.2), (13.7, 9.4), (12.0, 10.6), (11.4, 13.4)], 7))
    horns = new()
    for s in (-1, 1):
        horns.curve([(8 + s * 1.7, 5.0), (8 + s * 4.4, 5.0), (8 + s * 5.9, 3.2), (8 + s * 5.4, .9)], lambda t: 2.0 - 1.75 * t)
    rings = new()
    for t in (.3, .5):
        for s in (-1, 1):
            rings.line([(8 + s * (2.6 + t * 5.2), 3.9 - t * .6), (8 + s * (3.0 + t * 5.2), 5.6 - t * 1.0)], .42)
    curls = new().curve([(5.6, 12.6), (5.2, 10.4), (6.4, 9.6)], .5).curve([(10.4, 12.6), (10.9, 10.8), (9.7, 9.8)], .5).curve([(8.0, 13.0), (8.4, 11.6), (7.6, 10.6)], .5)
    return halo(hole.mask, 2.4, 'E04858', .9), flat(hole.mask, '2A0610'), flat(np.clip(ring.mask * 1.3, 0, 1), 'FF7A6A'), over(lit(horns.mask, *SHELL, r=.9), flat(rings.mask, '8C7654', .9)), edge(smoke.mask, '9A6A72'), lit(smoke.mask, '060405', '120C10', '241A20', '5A444C', r=1.4), flat(curls.mask, '4A3A42'), eyes(
        new, 8, 7.2, 1.55, 1.3, 'FFB84A', .5, 'E8602A')


@wheel(DUSK)
def rebirth(new):
    """The shell is open, and whoever was dead looks out of it."""
    twigs = []
    for pts in (((1.8, 12.4), (5.0, 14.4), (10.0, 14.6), (14.2, 12.2)), ((2.6, 14.0), (6.4, 13.0), (11.2, 14.9)), ((13.6, 14.0), (9.6, 13.0), (5.0, 15.0)), ((1.4, 11.2), (4.2, 13.2), (8.2, 13.9)), ((14.6, 11.0), (12.0, 13.2), (8.0, 13.8))):
        twigs.append(over(lit(new().curve(pts, 1.05).mask, *CHESTNUT), line='241208'))
    rays = new()
    for a in range(-170, -5, 32):
        rays.poly([around(8, 8.0, 1.4, a - 40), around(8, 8.0, 9.4, a), around(8, 8.0, 1.4, a + 40)])
    head = new().blob([(8, 3.4), (10.6, 4.6), (11.4, 7.2), (11.2, 10.6), (4.8, 10.6), (4.6, 7.2), (5.4, 4.6)])
    look = new().oval(6.7, 7.2, .62, .85).oval(9.3, 7.2, .62, .85)
    return inside(flat(rays.mask, SPRING[2], .45), ground_mask(32, .92)), halo(head.mask, 2.0, SPRING[2], .75), over(lit(head.mask, 'A8C840', 'E4F490', 'FBFFDC', WHITE, r=1.3), flat(np.clip(look.mask * 1.4, 0, 1), '2A3A0C'), line='5A7016'), shell_half(new, 8.6, 4.6, 1.3, 14, False), shell_half(
        new, 8, 10.2, 1.9, 0), *twigs


# ------------------------------------------------------------------ key 6, Madame and Divine Mother

@wheel(WILDS)
def paramita(new):
    """A fan. Folded it fits a sleeve, unfolded it is a wilderness."""
    x, y, r, r2, n = 8, 14.0, 10.6, 5.0, 9
    a, b = -145, -35
    top = [around(x, y, r - (.0 if i % 2 else .55), a + (b - a) * i / (2 * n)) for i in range(2 * n + 1)]
    paper = new().poly(top + [around(x, y, r2, b + (a - b) * i / 24) for i in range(25)])
    v, u = (np.mgrid[0:32, 0:32] + .5) / 2
    q, ang = np.hypot(u - x, v - y), np.degrees(np.arctan2(v - y, u - x))
    sky = ramp((q - r2) / (r - r2), 'F8E8C4', 'DCCCB0', 'A0A4AC', '5A667A')
    fold = np.sign(np.sin(np.radians((ang - a) / (b - a) * n * 360)))
    moon = new().dot(11.2, 6.6, 1.15)
    hills = new().blob([(0, 11.4), (2.4, 8.4), (4.6, 9.2), (8.0, 8.0), (11.0, 9.0), (13.6, 8.2), (16, 11.4), (12, 15), (4, 15)])
    tree = new()
    root(tree, [(6.7, 9.4), (6.4, 7.8), (6.9, 6.0), (6.5, 4.4)], 1.35, .4)
    root(tree, [(6.5, 7.4), (5.3, 6.4), (4.6, 5.0)], .85, .5)
    root(tree, [(6.8, 6.6), (8.0, 5.8), (8.4, 4.4)], .8, .5)
    painted = np.asarray(inside(stack(picture(sky, paper.mask), flat(moon.mask, 'FFFFF4'), flat(hills.mask, 'FBF8EE'), flat(np.clip(tree.mask * 1.4, 0, 1), '1C1A14')), paper.mask)).astype(float)
    painted[..., :3] = np.clip(painted[..., :3] * (1 + .1 * fold)[..., None], 0, 255)
    ribs = new()
    for i in range(5):
        ribs.line([(x, y), around(x, y, r2 + .3, a + (b - a) * (i + .5) / 5)], .72)
    guards = new().line([(x, y), around(x, y, r, a)], 1.15).line([(x, y), around(x, y, r, b)], 1.15)
    tassel = new().curve([(8, 14.4), (9.8, 15.0), (11.6, 14.0)], .62).line([(11.6, 13.4), (13.0, 14.6)], 1.15)
    return over(lit(ribs.mask, *CHESTNUT)), over(Image.fromarray(painted.round().astype('uint8'), 'RGBA')), over(lit(guards.mask, *CHESTNUT)), over(lit(tassel.mask, *RED_GLASS)), over(lit(new().dot(x, y, .95).mask, *GOLD))


def _wheel(new, x, y, r, spokes=8):
    rim, arms = new().oval(x, y, r - .4, width=.9), new()
    for i in range(spokes // 2):
        arms.line([around(x, y, r - .4, i * 360 / spokes + 11), around(x, y, r - .4, i * 360 / spokes + 191)], .42)
    return over(flat(new().dot(x, y, r - .3).mask, '4A4840', .0), lit(both(rim.mask, arms.mask), *CHESTNUT), lit(new().dot(x, y, .72).mask, *GOLD))


@wheel(WILDS)
def carriage(new):
    """Black, with horns on its roof, and somebody in it who does not wave."""
    lacquer = ('050706', '18201A', '34463A', 'A0B89C')
    body = new().poly(smooth([(3.4, 4.8), (8, 3.9), (12.6, 4.8)], 5) + smooth([(12.6, 4.8), (13.5, 7.6), (12.4, 11.0)], 5) + smooth([(12.4, 11.0), (8, 12.0), (3.6, 11.0)], 5) + smooth([(3.6, 11.0), (2.5, 7.6), (3.4, 4.8)], 5))
    roof = new().curve([(2.6, 5.0), (8, 3.2), (13.4, 5.0)], 1.3)
    horns = new()
    for s in (-1, 1):
        horns.curve([(8 + s * 3.4, 4.0), (8 + s * 5.4, 3.4), (8 + s * 5.6, 1.0)], lambda t: 1.4 - 1.1 * t)
    window = new().poly([(5.4, 5.8), (10.6, 5.8), (10.3, 9.2), (5.7, 9.2)])
    drape = new().poly([(5.4, 5.8), (7.4, 5.8), (6.4, 9.2), (5.7, 9.2)]).poly([(10.6, 5.8), (8.6, 5.8), (9.6, 9.2), (10.3, 9.2)])
    trim = new().curve([(3.3, 9.6), (8, 10.6), (12.7, 9.6)], .6)
    crest = new().dot(8, 2.6, .85)
    lamps = new().dot(3.0, 7.2, .8).dot(13.0, 7.2, .8)
    look = new().dot(7.4, 7.3, .4).dot(8.7, 7.3, .4)
    return over(lit(horns.mask, *SHELL)), over(lit(body.mask, *lacquer, r=1.7), flat(window.mask, '1A0A0C'), flat(drape.mask, 'B42C3C'), lit(trim.mask, *GOLD)), flat(np.clip(look.mask * 1.8, 0, 1), 'FFE0A0'), over(lit(roof.mask, *lacquer)), over(lit(crest.mask, *GOLD)), halo(
        lamps.mask, 1.4, 'F7AC40', .8), over(flat(lamps.mask, 'FFE8A0')), _wheel(new, 3.9, 12.4, 2.7), _wheel(new, 12.1, 12.4, 2.7)


@wheel(WILDS, window=True)
def pomelo_sago(new):
    """An oak branch, the mistletoe on it, and what falls when it is shaken."""
    bough = root(new(), [(.9, 3.4), (4.6, 2.6), (9.0, 3.2), (15.2, 2.4)], 1.9, .7)
    old, young = ('2E3A14', '64762A', '9AB04A', 'E0EC9C'), ('4A3A10', '96802A', 'D0B84E', 'FBF4BC')
    sides = [over(lit(oak_leaf(new(), 3.0, 3.0, .66, 200).mask, *young, r=.8)), over(lit(oak_leaf(new(), 13.0, 2.9, .66, 158).mask, *young, r=.8))]
    leaves = []
    for a, l in ((106, 5.0), (-106, 5.0), (146, 5.0), (-146, 5.0)):
        leaves.append(over(lit(new().line([(8, 4.0), moved([(0, -l)], 8, 4.0, 1, a)[0]], lambda t: .7 + 1.5 * t ** .7).mask, *old, r=.8), line='1A240C'))
    stem = new().line([(8, 3.2), (8, 5.6)], .8)
    berries = [over(lit(new().dot(x, y, 1.15).mask, 'A8B090', 'E0E6CC', WHITE, r=.8), line='1A240C') for x, y in ((6.9, 5.6), (9.1, 5.6), (8.0, 7.2))]
    dew = new()
    for x, y, k in ((4.0, 10.0, .8), (8.0, 10.6, .95), (12.0, 10.0, .8)):
        dew.drop(x, y, k)
    return *sides, over(lit(bough.mask, *OAK)), *leaves, over(lit(stem.mask, *old)), *berries, halo(dew.mask, 1.3, 'D8FFFF', .7), over(lit(dew.mask, '4C8C9C', '9CD4DC', WHITE), line='16343A')


@wheel(WILDS)
def resurrection(new):
    """The stone says one thing, the hand another."""
    slab = new().poly([(6.2, 13.4), (6.2, 4.6)] + [(10.2 - 4.0 * COS(a), 4.6 - 3.2 * SIN(a)) for a in np.linspace(0, math.pi, 14)] + [(14.2, 4.6), (14.2, 13.4)])
    mark = new().line([(10.6, 4.0), (10.6, 8.4)], .7).line([(8.8, 5.4), (12.4, 5.4)], .7)
    crack = new().line([(13.8, 7.0), (12.6, 8.2), (13.2, 9.4), (12.2, 11.2)], .45)
    palm = new().blob([(3.9, 8.6), (6.2, 7.9), (8.3, 8.6), (8.0, 11.0), (7.2, 14.4), (5.0, 14.4), (4.2, 11.0)])
    fingers = []
    for pts, w in ((((4.4, 9.2), (3.2, 6.9), (3.5, 4.5)), 1.25), (((5.6, 8.6), (5.2, 5.6), (6.0, 3.0)), 1.3), (((6.9, 8.6), (7.4, 6.0), (8.4, 4.0)), 1.25), (((8.0, 9.0), (9.3, 7.4), (10.6, 6.8)), 1.15), (((4.4, 11.4), (2.4, 10.2), (1.6, 8.2)), 1.25)):
        fingers.append(over(lit(new().curve(pts, lambda t, w=w: w * (1 - .35 * t) + .12 * SIN(t * 9)).mask, *BONE, r=.7), line='2A2418'))
    moss = new().dot(5.0, 12.0, .7).dot(6.9, 10.4, .6)
    soil_ = new().blob([(1.0, 15.0), (2.8, 13.2), (5.2, 13.6), (7.2, 12.9), (10.0, 13.4), (13.0, 12.9), (15.0, 15.0), (8, 15.8)])
    clods = new().dot(2.4, 12.2, .55).dot(9.7, 11.9, .6).dot(8.9, 10.6, .4)
    return over(lit(slab.mask, *STONE, r=1.6), flat(mark.mask, STONE[0]), flat(crack.mask, STONE[0])), over(lit(palm.mask, *BONE, r=1.2), inside(flat(moss.mask, LEAF[2]), palm.mask)), *fingers, sprig(new, 6.0, 9.4, .55, -10), over(lit(soil_.mask, *SOIL)), over(lit(clods.mask, *SOIL))


# her left half without the wing, pixel by pixel; the right one is the same, not there yet. C c crown of twigs, S s e face, G g l gown of leaves, * light
HER = ('C...C', 'C.C.C', '.CC.C', 'C.CCC', '.CCCc', '..kkk', '.kSSe', '.kSee', '.kSke', '.kSke', '.ksSe', '..ksS', '..kks', '..kGG', '.kGGl', '.kGl*', '.kG**', '.kGl*', '.kgGl', '.kgGG', '.kGgG', 'kGGgG', 'kGgGG', 'kGgGg', 'kGgGg', 'kgGGg', 'kgGGg')


@wheel(WILDS, window=True)
def mythical_form(new):
    """A winged figure of wood and nests. One half of her is not there yet."""
    here = {'C': 'C98C5C', 'c': '74431F', 'G': '8AB448', 'g': '3E5C24', 'l': 'D6EC90', 'e': 'FFFFFF', 'S': 'F1E6CF', 's': 'B09A78', 'k': NIGHT, '*': 'FBFFD0'}
    half = Image.new('RGBA', (32, 32))
    half.alpha_composite(grid(HER, here), (11, 3))
    half.alpha_composite(grid([r[::-1] for r in HER], here), (16, 3))
    feathers_ = [over(quills(32, s, (12 if s < 0 else 19, 20), 9, 12, (10, 14, 12, 8), .28), line='140A05') for s in (-1, 1)]
    whole = stack(*feathers_, over(half))
    there = np.clip(16.5 - np.mgrid[0:32, 0:32][1], 0, 1)
    a = np.asarray(whole).astype(float)
    ghost = picture(ramp(np.clip(a[..., :3].mean(-1) / 190 - .02, 0, 1), '34422E', '86A468', 'DCEEA4', WHITE), a[..., 3] / 255 * .92)
    dark = new().dot(8, 8, 8).mask
    return flat(dark, '26261F', .55), inside(ghost, 1 - there), inside(whole, there), sparkle(new, 8, 10.1, 2.0, WHITE)


def faded(layer, strength):
    a = np.asarray(layer).copy()
    a[..., 3] = (a[..., 3] * strength).astype('uint8')
    return Image.fromarray(a, 'RGBA')


@wheel(ARMS, window=True)
def divine_conception(new):
    """Two arms of branches, and a light in them that is still hungry."""
    v, u = (np.mgrid[0:32, 0:32] + .5) / 2
    ball = new().dot(8, 6.4, 3.0)
    light = picture(ramp(np.hypot(u - 7.5, v - 5.9) / 3.2, WHITE, 'FDFFE0', 'E8F69A', 'A8C840'), ball.mask)
    fed = []
    for pts, c in ((((1.8, 1.8), (3.4, 2.6), (5.2, 4.4)), FLAME), (((13.4, 1.4), (12.6, 3.0), (10.8, 4.6)), ('3A5AA0', '7AA8E8', 'C8E8FF', WHITE)), (((14.8, 7.4), (13.0, 6.2), (11.2, 6.6)), RED_GLASS), (((1.2, 7.4), (3.0, 6.2), (4.8, 6.6)), VIOLET)):
        fed.append(over(lit(new().curve(pts, lambda t: 1.35 - .95 * t).mask, *c, r=.7)))
    arms = []
    for s in (1, -1):
        m = root(new(), [(8 + s * 5.6, 15.8), (8 + s * 5.4, 13.2), (8 + s * 3.2, 11.2), (8 - s * .6, 10.9), (8 - s * 3.6, 9.4)], 2.3, .5)
        for pts in (((8 - s * 2.6, 10.0), (8 - s * 4.4, 8.6), (8 - s * 4.3, 6.4)), ((8 - s * 1.0, 10.6), (8 - s * 2.6, 9.6), (8 - s * 2.9, 8.4)), ((8 + s * 5.2, 12.8), (8 + s * 6.4, 11.6), (8 + s * 6.4, 10.0))):
            root(m, pts, 1.0, .45)
        arms.append(over(lit(m.mask, *CHESTNUT, r=1.0)))
    return *fed, halo(ball.mask, 1.8, SPRING[2], .65), over(light, line='5A6A1A'), sparkle(new, 8, 6.4, 2.6, WHITE, WHITE, .3), *arms, leaf_out(new, 14.4, 10.6, 16, 2.4, .85), leaf_out(new, 1.6, 10.6, -16, 2.4, .85)


def leaf_out(new, x, y, turn, long=2.6, wide=.9, colors=LEAF):
    return over(leaf_lit(new, x, y, long, wide, turn, colors))


@wheel(ARMS)
def first_cry(new):
    """A small star with its eyes shut and its mouth open. The world listens."""
    pts = []
    for i in range(10):
        r = 5.2 if i % 2 == 0 else 3.1
        pts.append((8 + r * SIN(TAU * i / 10), 8.2 - r * COS(TAU * i / 10)))
    m = new().poly(pts).line(pts + pts[:1], 1.5)
    waves = new()
    for s in (-1, 1):
        for r in (6.3, 7.8):
            waves.arc(8, 8.6, r, r * .96, 90 - s * 90 - 30, 90 - s * 90 + 30, .62)
    lids = new().curve([(5.1, 7.6), (6.0, 6.9), (6.9, 7.7)], .62).curve([(9.1, 7.7), (10.0, 6.9), (10.9, 7.6)], .62)
    mouth, inner = new().oval(8, 10.4, 1.6, 1.75), new().oval(8, 11.2, 1.0, .8)
    tears = new().drop(5.2, 8.5, .42).drop(10.8, 8.5, .42)
    return flat(waves.mask, 'FFF6D0', .9), halo(m.mask, 2.0, SPRING[2], .85), over(lit(m.mask, 'B8A030', 'ECD868', 'FFF8C4', WHITE, r=1.5), flat(lids.mask, '4A3410'), flat(np.clip(mouth.mask * 1.4, 0, 1), '3A1608'), flat(inner.mask, 'D8685C')), over(lit(tears.mask, '7EC4DC', 'D8F6FF', WHITE), line='3A6A84')


# ------------------------------------------------------------------ key 7, Reality, Life, Original Sin

def _night(new, spots, light='E8ECFF'):
    """Stars behind a thing: (x, y, size)."""
    s = new()
    for x, y, r in spots:
        if r < .5:
            s.dot(x, y, r)
        else:
            star(s, x, y, r, .3)
    return flat(np.clip(s.mask * 1.3, 0, 1), light)


@wheel(PILLARS)
def broken_pillar(new):
    """It held up the sky. Now it holds down everything else."""
    at = lambda pts: moved(pts, 7.6, 13.4, 1, 8)
    shaft = new().poly(at([(-3.1, .2), (-2.8, -7.6), (-1.9, -10.0), (-1.1, -8.8), (.0, -11.6), (1.0, -9.6), (1.8, -10.6), (2.8, -8.2), (3.1, .2)]))
    flutes, ridges, dark = new(), new(), new().poly(at([(1.4, .2), (1.3, -12), (3.6, -12), (3.6, .2)]))
    for a in (-1.55, .1, 1.7):
        flutes.line(at([(a, -1.4), (a * .92, -7.6)]), .75)
        ridges.line(at([(a - .75, -1.4), (a * .92 - .75, -7.8)]), .45)
    foot, ring = new().poly(at([(-4.3, -.1), (4.3, -.1), (4.3, 1.5), (-4.3, 1.5)])), new().line(at([(-3.5, -.7), (3.5, -.7)]), 1.0)
    chunks = []
    for pts in (((2.0, 3.6), (4.2, 2.4), (5.4, 4.2), (3.8, 6.0)), ((12.6, 6.6), (14.2, 6.2), (14.4, 8.2), (13.0, 8.6)), ((2.4, 8.2), (3.8, 7.8), (3.6, 9.4))):
        chunks.append(over(lit(new().poly(list(pts)).mask, '6A6252', 'A89C84', 'DED2B8', WHITE)))
    dust = new()
    for x, y, r in ((2.6, 14.6, 1.5), (5.0, 15.2, 1.5), (11.6, 15.1, 1.6), (13.6, 14.2, 1.4), (8.4, 15.6, 1.5)):
        dust.dot(x, y, r)
    pale = ('6A6252', 'B2A68C', 'EADFC6', WHITE)
    return _night(new, ((12.0, 3.4, 1.1), (13.4, 11.0, .4), (10.8, 5.0, .3), (6.4, 2.6, .35))), *chunks, over(lit(shaft.mask, *pale, r=1.6), inside(flat(dark.mask, '2E2C38', .45), shaft.mask), inside(flat(flutes.mask, '5E5646', .9), shaft.mask), inside(flat(ridges.mask, WHITE, .7), shaft.mask)), over(
        lit(foot.mask, *pale), lit(ring.mask, *pale)), within(over(lit(dust.mask, '7A7A78', 'B4B2AA', 'E2DED2', WHITE, r=1.2)), .97)


@wheel(PILLARS)
def all_things_have_spirit(new):
    """The hill gets up. The tree on it comes along."""
    body = new().blob([(8, 6.6), (11.2, 7.4), (12.6, 10.2), (12.0, 14.6), (4.0, 14.6), (3.4, 10.2), (4.8, 7.4)])
    head = new().poly(smooth([(5.4, 7.8), (5.2, 5.0), (6.6, 3.3), (9.4, 3.2), (10.8, 5.0), (10.6, 7.8), (9.0, 8.9), (7.0, 8.9)], 4))
    fists = [over(lit(new().poly(smooth([(8 + s * 4.0, 8.4), (8 + s * 6.0, 8.2), (8 + s * 7.0, 10.4), (8 + s * 6.8, 13.2), (8 + s * 5.0, 14.0), (8 + s * 3.7, 12.6), (8 + s * 3.8, 10.4)], 4)).mask, *STONE, r=1.2)) for s in (-1, 1)]
    seams = new().line([(6.2, 10.6), (7.4, 12.0), (6.8, 13.6)], .5).line([(10.2, 10.4), (9.4, 11.8), (10.4, 13.4)], .5).line([(9.6, 3.6), (9.0, 4.6)], .45)
    brow = new().line([(5.6, 5.2), (10.4, 5.2)], .8)
    turf = new().blob([(2.6, 8.6), (4.0, 7.2), (5.4, 7.8), (4.8, 9.0)]).blob([(10.8, 8.0), (12.0, 7.4), (13.4, 8.4), (12.4, 9.2)]).blob([(6.0, 3.8), (7.2, 2.7), (9.6, 2.9), (9.0, 3.9)])
    trunk = new().line([(12.4, 8.0), (12.5, 4.6)], .9)
    crown = new()
    for x, y, r in ((12.4, 3.4, 1.6), (11.4, 4.4, 1.1), (13.5, 4.5, 1.1)):
        crown.dot(x, y, r)
    look = new().poly([(6.0, 5.9), (7.4, 6.2), (7.3, 7.2), (6.1, 7.1)]).poly([(10.0, 5.9), (8.6, 6.2), (8.7, 7.2), (9.9, 7.1)])
    return _night(new, ((3.6, 4.0, .9), (5.0, 2.4, .35), (2.6, 6.4, .3))), over(lit(body.mask, *STONE, r=1.6), flat(seams.mask, STONE[0])), over(lit(trunk.mask, *OAK), lit(crown.mask, *LEAF)), *fists, over(lit(head.mask, '4E5256', '868A8C', 'BCBEBA', WHITE, r=1.4), flat(brow.mask, STONE[0], .9)), halo(
        look.mask, 1.4, SPRING[2], .9), flat(np.clip(look.mask * 1.5, 0, 1), 'F8FFC4'), over(lit(turf.mask, *LEAF))


@wheel(VALLEY)
def proliferate(new):
    """One, two, four."""
    wood = new()
    for pts, w in ((((8, 13.0), (5.6, 11.6), (4.4, 8.6)), 1.7), (((8, 13.0), (10.4, 11.6), (11.6, 8.6)), 1.7), (((4.4, 8.4), (3.0, 6.8), (2.6, 4.6)), 1.35), (((4.4, 8.4), (5.9, 6.8), (6.2, 4.2)), 1.35), (((11.6, 8.4), (10.1, 6.8), (9.8, 4.2)), 1.35), (((11.6, 8.4), (13.0, 6.8), (13.4, 4.6)), 1.35)):
        root(wood, pts, w, .8)
    out = [over(lit(wood.mask, '5A3E20', '9A7038', 'CCA060', 'FFE4AC', r=.8))]
    for x, y, r in ((2.6, 3.9, 1.2), (6.2, 3.2, 1.2), (9.8, 3.2, 1.2), (13.4, 3.9, 1.2), (4.4, 8.5, 1.55), (11.6, 8.5, 1.55), (8, 13.0, 2.1)):
        m = new().oval(x, y, r * .92, r * 1.08)
        out += [halo(m.mask, 1.0, SPRING[2], .5), over(lit(m.mask, *SPRING, r=.9)), flat(np.clip(star(new(), x, y, r * .85, .34).mask * 1.5, 0, 1), WHITE)]
    return out


@wheel(VALLEY)
def revoke_life(new):
    """What was given is taken back, and it leaves a face."""
    leaf_ = new().poly(smooth([(8, 14.0), (4.2, 12.6), (2.0, 8.8), (3.0, 5.0), (5.6, 3.6), (8, .9)], 6) + smooth([(8, .9), (10.4, 3.6), (13.0, 5.0), (14.0, 8.8), (11.8, 12.6), (8, 14.0)], 6))
    stalk = new().curve([(8, 13.2), (8.2, 14.6), (9.6, 15.6)], 1.0)
    v, u = (np.mgrid[0:32, 0:32] + .5) / 2
    t = np.clip((u - 8 + (soft_noise(32, 32, 3, 9) - .5) * 4.2) / 3.4 + .55, 0, 1)
    alive, dead = np.asarray(lit(leaf_.mask, *LEAF, r=1.7)).astype(float), np.asarray(lit(leaf_.mask, '1C1612', '3E342A', '6E6252', 'B4A892', r=1.7)).astype(float)
    turning = Image.fromarray((alive * (1 - t[..., None]) + dead * t[..., None]).round().astype('uint8'), 'RGBA')
    veins = new().line([(8, 2.2), (8, 13.4)], .5)
    for y in (4.6, 11.8):
        for s in (-1, 1):
            veins.line([(8, y + 1.0), (8 + s * 3.4, y - .8)], .42)
    holes = new().blob([(3.9, 7.4), (5.4, 6.1), (7.1, 7.0), (6.9, 9.0), (5.2, 9.6), (4.1, 8.9)]).blob([(12.1, 7.4), (10.6, 6.1), (8.9, 7.0), (9.1, 9.0), (10.8, 9.6), (11.9, 8.9)]).poly([(8, 9.4), (8.9, 11.0), (7.1, 11.0)])
    flakes = new()
    for x, y, a in ((13.6, 3.6, 20), (14.4, 5.6, 60), (12.4, 2.6, 0)):
        flakes.poly([around(x, y, .75, a + i * 90) for i in range(4)])
    m = np.clip(leaf_.mask - np.clip(holes.mask * 1.4, 0, 1), 0, 1)
    return over(lit(stalk.mask, *OAK)), over(turning, flat(veins.mask, 'DCEBA4', .5)), flat(np.clip(holes.mask * 1.4, 0, 1), '060805'), halo(new().dot(5.6, 8.0, .5).dot(10.4, 8.0, .5).mask, .9, 'E04048', .8), flat(new().dot(5.7, 8.1, .5).dot(10.3, 8.1, .5).mask, 'FF7060'), over(flat(flakes.mask, '6E6252'))


@wheel(VALLEY, window=True)
def true_resurrection(new):
    """The stone was wrong."""
    v, u = (np.mgrid[0:32, 0:32] + .5) / 2
    beam = new().poly([(6.0, 14.4), (2.4, -1), (13.6, -1), (10.0, 14.4)])
    light = picture(ramp(np.abs(u - 8) / (1.9 + (14.4 - v) * .24), 'FFFFE4', 'E4F29A', 'A8C050', '5C7230'), beam.mask)
    halves = []
    for s in (-1, 1):
        at = lambda pts: moved([(s * a, b) for a, b in pts], 8 + s * 2.2, 14.4, 1, s * 9)
        half = new().poly(at([(0, 0), (.9, -2.0), (-.2, -3.8), (.8, -5.4), (.1, -6.8), (.4, -8.0)] + smooth([(.4, -8.0), (1.9, -7.4), (3.1, -5.8), (3.4, 0)], 6)))
        mark = new().line(at([(1.4, -4.9), (2.4, -4.9)]), .75).line(at([(1.5, -3.0), (2.6, -3.0)]), .75)
        halves.append(over(lit(half.mask, *STONE, r=1.3), flat(mark.mask, STONE[0])))
    ground = new().blob([(.4, 16.4), (3.0, 13.9), (8, 13.3), (13.0, 13.9), (15.6, 16.4), (8, 17)])
    stalk = new().curve([(8, 14.0), (7.7, 10.4), (8, 6.4)], 1.0)
    petals = star(new(), 8, 5.0, 3.5, .62, 8)
    leaves = leaf(leaf(new(), 7.9, 12.6, 3.3, 1.0, -44), 7.9, 11.4, 3.1, .95, 46)
    return light, *halves, over(lit(both(stalk.mask, leaves.mask), *LEAF, r=.8), line='1E3A1C'), over(lit(ground.mask, *MOSS)), over(lit(petals.mask, *SHELL, r=1.0), line='3A2A12'), under(new().dot(8, 5.0, 1.15).mask, .6, '8C5A14'), lit(new().dot(8, 5.0, 1.2).mask, *GOLD)


@wheel(VALLEY)
def another_self(new):
    """The face breaks like a shell, and there is another one in it."""
    under_face = new().blob([(8, 1.6), (11.6, 2.8), (13.2, 6.4), (12.4, 10.6), (9.8, 14.0), (8, 14.8), (6.2, 14.0), (3.6, 10.6), (2.8, 6.4), (4.4, 2.8)])
    crack = [(9.2, 1.2), (7.9, 3.2), (9.0, 4.8), (7.4, 6.6), (8.7, 8.4), (7.5, 10.2), (8.9, 12.0), (8.1, 15.2)]
    shell_ = np.minimum(under_face.mask, new().poly(crack + [(0, 15.4), (0, 0), (9.2, 0)]).mask)
    lid = new().curve([(4.2, 7.6), (5.4, 8.3), (6.6, 7.6)], .7)
    brow = new().curve([(4.2, 5.6), (5.4, 5.0), (6.4, 5.4)], .45)
    shut = new().line([(6.0, 11.7), (7.6, 11.9)], .6)
    eye_, iris, dot_ = new().oval(10.7, 7.4, 1.65, 1.35), new().dot(10.7, 7.4, 1.05), new().dot(10.7, 7.4, .5)
    smile = new().curve([(9.0, 11.6), (10.2, 11.7), (11.4, 10.6)], .75)
    grain = new().curve([(10.2, 2.4), (11.4, 4.0), (12.6, 6.0)], .4).curve([(12.2, 8.8), (11.6, 10.0), (12.0, 11.0)], .4).curve([(9.6, 13.6), (10.6, 12.8), (11.4, 11.9)], .4)
    chips = new().poly([(13.4, 2.6), (14.6, 3.0), (13.8, 4.2)]).poly([(11.6, 1.2), (12.6, .8), (12.6, 2.0)]).poly([(14.4, 5.4), (15.2, 6.0), (14.4, 6.6)])
    return over(lit(under_face.mask, *CHESTNUT, r=1.8), inside(flat(grain.mask, CHESTNUT[0], .9), under_face.mask)), sprig(new, 10.4, 3.0, .7, 14, SPRING), halo(eye_.mask, 1.2, SPRING[2], .8), under(eye_.mask), lit(eye_.mask, *SPRING), flat(iris.mask, '5C7A1C'), flat(np.clip(dot_.mask * 1.4, 0, 1), NIGHT), flat(
        np.clip(smile.mask * 1.3, 0, 1), '24120A'), stack(under(shell_), lit(shell_, *SHELL, r=1.8), flat(lid.mask, '6A4A30'), flat(brow.mask, '8C7654'), flat(shut.mask, '6A4A30')), over(lit(chips.mask, *SHELL))


@wheel(STARS)
def the_attack_lives(new):
    """The arrow has stopped, turned round and thought about it."""
    way = smooth([(3.0, 13.0), (6.4, 13.4), (10.0, 12.8), (12.7, 10.4), (12.8, 7.2), (10.6, 5.3), (8.0, 5.2)], 10)
    shaft = new().line(way, 1.55)
    head = new().poly([(1.3, 5.4), (9.6, 1.3), (8.3, 5.2), (9.6, 9.3)])
    eye_, slit = new().oval(6.3, 5.2, 1.45, 1.25), new().oval(6.0, 5.2, .45, 1.05)
    grin = new().curve([(2.6, 6.2), (4.6, 7.1), (6.8, 7.4)], .5)
    fins = new()
    for i in range(3):
        x = 2.4 + i * 1.5
        for s in (-1, 1):
            fins.poly([(x + .9, 13.1 + s * .3), (x + 1.7, 13.2 + s * .3), (x + .2, 13.1 + s * 2.5), (x - .9, 13.1 + s * 2.2)])
    bands = new()
    for t in (.36, .52, .68):
        (x, y), (x2, y2) = way[int(t * len(way))], way[int(t * len(way)) + 2]
        d = math.hypot(x2 - x, y2 - y)
        bands.line([(x - (y2 - y) / d * .8, y + (x2 - x) / d * .8), (x + (y2 - y) / d * .8, y - (x2 - x) / d * .8)], .5)
    return _night(new, ((8.6, 10.2, .8), (12.4, 3.0, .35), (4.2, 10.0, .3))), over(lit(shaft.mask, *CHESTNUT), flat(bands.mask, CHESTNUT[0])), over(lit(fins.mask, *RED_GLASS)), over(lit(head.mask, *IRON, r=1.3), flat(grin.mask, NIGHT)), halo(eye_.mask, 1.3, SPRING[2], .7), over(
        lit(eye_.mask, *SPRING), flat(np.clip(slit.mask * 1.4, 0, 1), NIGHT))


@wheel(STARS)
def original_sin(new):
    """Cut it across, and there is a star in it. There always was."""
    x, y = 8.0, 8.6
    skin = new().blob([(8, 3.6), (10.6, 2.8), (13.2, 4.4), (14.0, 8.0), (12.8, 12.0), (10.0, 14.4), (8, 13.8), (6.0, 14.4), (3.2, 12.0), (2.0, 8.0), (2.8, 4.4), (5.4, 2.8)])
    flesh = new().blob([(8, 4.7), (10.4, 4.0), (12.3, 5.2), (12.9, 8.2), (11.9, 11.3), (9.8, 13.1), (8, 12.6), (6.2, 13.1), (4.1, 11.3), (3.1, 8.2), (3.7, 5.2), (5.6, 4.0)])
    core, seeds_ = star(new(), x, y, 4.3, .42, 5), new()
    for a in range(5):
        px, py = around(x, y, 2.05, a * 72 - 90)
        seeds_.poly(moved([(0, -1.05), (.52, .2), (0, .75), (-.52, .2)], px, py, 1, a * 72))
    stalk = new().curve([(8, 4.2), (8.1, 2.6), (9.2, 1.0)], 1.0)
    rot = new().dot(11.4, 10.6, .7).dot(12.2, 9.4, .4).dot(10.6, 11.9, .4)
    return halo(skin.mask, 1.8, 'E04048', .6), over(lit(stalk.mask, *BARK), leaf_lit(new, 8.5, 2.8, 3.2, 1.0, 68)), over(lit(skin.mask, *RED_GLASS, r=1.6), lit(flesh.mask, 'B8A478', 'E8DAB0', 'FFF6DC', WHITE, r=1.5), inside(flat(rot.mask, '8A6A40', .7), flesh.mask)), halo(core.mask, 1.2, '5A101C', .7), flat(
        np.clip(core.mask * 1.4, 0, 1), '1A0A2A'), flat(np.clip(seeds_.mask * 1.4, 0, 1), 'E8B0FF'), sparkle(new, x, y, 1.3, WHITE, WHITE)


@wheel(STARS)
def unborn(new):
    """Younger, and younger, and then not yet."""
    tall = person(new(), 4.0, 3.0, 1.3)
    child = new().oval(8.7, 9.2, 1.45, 1.5).blob([(8.7, 10.6), (9.9, 11.2), (10.0, 14.2), (7.4, 14.2), (7.5, 11.2)])
    shell_ = egg(new(), 12.7, 11.9, .98)
    way = new()
    for t in np.linspace(0, 1, 7):
        way.dot(6.2 + 6.4 * t, 2.4 + 5.6 * t ** 1.8, .3 + .16 * t)
    crack = new().line([(12.2, 10.3), (13.0, 11.2), (12.4, 12.2)], .4)
    return _night(new, ((12.4, 3.4, .9), (7.4, 6.0, .35))), flat(way.mask, SPRING[2], .95), over(lit(tall.mask, '1E1C38', '4A4878', '8482B8', 'D8D8F8')), over(lit(child.mask, '5E3E5E', '9A7498', 'DCBCD4', 'FFF4FC', r=.9)), halo(shell_.mask, 1.8, SPRING[2], .9), over(
        lit(shell_.mask, *SHELL, r=1.1), flat(np.clip(crack.mask * 1.4, 0, 1), '7E9A2A'))


@wheel(STARS)
def the_next_universe(new):
    """The universe after this one. It is still quite small."""
    v, u = (np.mgrid[0:32, 0:32] + .5) / 2
    dx, dy = u - 8, (v - 7.9) * 1.28
    q, a = np.hypot(dx, dy), np.arctan2(dy, dx)
    arm = .5 + .5 * np.cos(2 * a - 2.6 * np.log(q + .25) * 1.55)
    dense = np.clip(np.exp(-(q / 3.4) ** 2) * .75 + arm ** 2.2 * np.exp(-(q / 5.2) ** 2.4) * 1.05, 0, 1)
    egg_ = new().poly([(8 + (6.0 + .5 * SIN(t)) * COS(t), 7.9 + 6.5 * SIN(t)) for t in np.linspace(0, TAU, 60)])
    space = picture(ramp(dense, '0C0A20', '342E78', '8A5AC0', 'F0B0D0', 'FFF4C8', WHITE), egg_.mask)
    dust = new()
    for x, y, r in ((4.2, 4.0, .34), (12.0, 4.6, .3), (11.6, 11.8, .34), (5.0, 12.0, .3), (8.8, 2.6, .28), (3.2, 8.6, .26), (13.0, 8.2, .26)):
        dust.dot(x, y, r)
    core = star(new(), 8, 7.9, 4.2, .16)
    rim = new().poly([(8 + (6.0 + .5 * SIN(t)) * COS(t), 7.9 + 6.5 * SIN(t)) for t in np.linspace(0, TAU, 60)])
    shine = new().arc(8, 7.9, 5.5, 6.0, 195, 250, .5)
    shells = []
    for s, turn in ((-1, 0), (1, 0)):
        c = new().poly(smooth([(8 + s * 7.2, 7.6), (8 + s * 6.6, 11.6), (8 + s * 4.0, 14.6), (8 + s * .2, 15.7)], 6) + [(8 + s * .4, 13.8), (8 + s * 1.7, 14.4), (8 + s * 2.2, 12.6), (8 + s * 3.8, 13.0), (8 + s * 4.0, 11.0), (8 + s * 5.6, 11.0), (8 + s * 5.4, 9.0)])
        shells.append(over(lit(c.mask, *SHELL, r=1.1)))
    return halo(egg_.mask, 1.6, 'B4B8EC', .6), over(space, line='E8ECFF'), flat(shine.mask, WHITE, .7), flat(np.clip(dust.mask * 1.6, 0, 1), WHITE), halo(new().dot(8, 7.9, 1.4).mask, 1.6, 'FFF8D0', .9), flat(np.clip(core.mask * 1.2, 0, 1), WHITE), *shells


# ------------------------------------------------------------------ 16 x 16

# the sign of the Pathway: an egg held by roots, a crack in it, a small star inside.
# k line; W w e the shell from its light to its shadow; C c d the wood; S y the star and its glow
SIGN = (
    '.....kkkkkk.....',
    '....kWWWWwwk....',
    '...kWWWkwwwek...',
    '..kWWWkkkwwwek..',
    '..kWWkkykkwwek..',
    '.kWWwkySykwwwek.',
    '.kWWkySSSykwwek.',
    '.kWwwkySykkwwek.',
    'kCkwwwkykkwwekCk',
    'kCCkwwwkwkweekck',
    '.kCCkwwwkweekck.',
    '.kkCCkkwwekkcck.',
    'kCkkCCCkkkCcckck',
    '.kCCkkCCCcckkcck',
    '..kkCCkkckkcckk.',
    '....kk..k..kk...',
)


def pathway():
    return grid(SIGN, {'k': NIGHT, 'W': 'FFFBEE', 'w': 'EADCBE', 'e': 'B8A27A', 'C': 'CC8E5C', 'c': '9A6036', 'S': 'FDFFE0', 'y': 'B4DC3C'})


def main(assets, sheets=None):
    out, pictures_ = [], []

    def save(image, name):
        path = os.path.join(assets, 'textures/gui', name)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        image.save(path)
        out.append(path)
        pictures_.append((os.path.basename(name)[:-4], image))
    for name, draw in WHEEL.items():
        save(draw(), f'ability_menus/chaos_primogenitor/{name}.png')
    save(pathway(), 'pathway_icons/chaos_primogenitor.png')
    if sheets:
        from generate import wall
        wall(pictures_, 5, 6).save(os.path.join(sheets, 'icons.png'))
    return out


if __name__ == '__main__':
    print(len(main(*sys.argv[1:3])), 'files')
