"""The small pictures of the Tail Devourer pathway (textures/gui/tail_devourer).

python3 tools/model_gen/tail_devourer_pictures/pictures.py src/main/resources/assets/circle_of_inevitability [folder for contact sheets]

  taste_ID.png        32x32   a creature on a plate, for its taste (Tastes)
  rule_ID.png         32x32   a rule of the world, bitten. concept_ID.png the same for a concept
  dish_ID.png         32x32   what is cooked, for the cookbook: the ten signature dishes, dish_field, dish_beyonder (the items of the
                              same dishes, smaller and simpler: items.py)
  spice_ID.png        32x32   what Season throws
  morsel_KIND.png     16x16   what lies in the Stomach, each in a bubble of it: beside the hotbar and in the Stomach's screen
                              (morsel_lightning: energy that is lightning, for the kitchen)
  hunger_STATE.png    16x16   the four states of the food bar; appetite.png   the price of greed
  head.png, head_own.png, head_fallen.png    16x16   the heads of the Hydra

To add one: a function under @picture_of('rule_ID') (drawn with an Ink in 16 x 16 units, new() gives one 32 pixels wide), a taste under
@taste('ID', ground), or a morsel as a grid in MORSELS.
"""
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
if HERE not in sys.path:
    sys.path.insert(0, HERE)

from brush import *  # noqa: E402,F403
from brush import (BONE, CLOTH, COPPER, COS, FLAME, GOLD, GUM, IRON, LEAF, NIGHT, ROAST, SIN, SKIN, STONE, VOID, WINE, WOOD, Ink, arrow, around, bitten, bolt, both, fire,  # noqa: E402
                   flame, flat, frame, grid, halo, heart, inside, lit, oil, over, picture, plate, ramp, scallops, shot, smooth, stack, star, steam, turned, under,
                   without)

PICTURE = {}


def picture_of(name, bite=None):
    """bite: (x, y, r) of the mouthful that is missing, for the rules and concepts."""
    def take(fn):
        def draw():
            layers = fn(lambda: Ink(32))
            art = layers if isinstance(layers, Image.Image) else stack(*layers)
            if bite:
                x, y, r = bite
                crumbs = Ink(32)
                for cx, cy, size in ((x + 1.3, y - .5, .8), (x - .5, y - 1.7, .62)):
                    crumbs.poly([around(cx, cy, size * 1.3, i * 90 + 20) for i in range(4)])
                hole = scallops(Ink(32), x, y, r, 135, 4, r * .42, 210).mask
                tint = np.asarray(art).reshape(-1, 4)
                tint = tint[(tint[:, 3] > 200) & (tint[:, :3].sum(1) > 260)][:, :3].mean(0)
                art = stack(over(without(art, np.clip(hole * 1.6, 0, 1))), over(flat((crumbs.mask > .35).astype(float), '%02X%02X%02X' % tuple(int(min(255, v * 1.2)) for v in tint))))
            return art
        PICTURE[name] = draw
        return fn
    return take


BITE = (13.4, 2.8, 3.1)


# ------------------------------------------------------------------ tastes: a creature on a bitten plate

def taste(id_, ground):
    def take(fn):
        PICTURE['taste_' + id_] = lambda: stack(frame(ground, BONE), *fn(lambda: Ink(32)))
        return fn
    return take


def block(new, x0, y0, x1, y1, round_=.7):
    """A square head with soft corners."""
    q = round_
    return new().poly([(x0 + q, y0), (x1 - q, y0), (x1, y0 + q), (x1, y1 - q), (x1 - q, y1), (x0 + q, y1), (x0, y1 - q), (x0, y0 + q)])


def rects(new, *boxes):
    ink = new()
    for x0, y0, x1, y1 in boxes:
        ink.poly([(x0, y0), (x1 - .13, y0), (x1 - .13, y1 - .13), (x0, y1 - .13)])
    return ink


@taste('spider', ('5A3038', '180A0E'))
def spider(new):
    legs = new()
    for s in (-1, 1):
        for y, up in ((7.0, -3.4), (8.2, -1.2), (9.4, 1.4), (10.4, 3.4)):
            legs.line([(8 + s * 2.6, y), (8 + s * 5.0, y + up * .8 - .6), (8 + s * 6.2, y + up + .6)], .9)
    m = new().blob([(4.2, 8.4), (5.2, 5.6), (8, 4.6), (10.8, 5.6), (11.8, 8.4), (10.6, 11.0), (8, 11.8), (5.4, 11.0)])
    eyes = rects(new, (5.5, 7.5, 7, 9), (9, 7.5, 10.5, 9), (6, 5.5, 7, 6.5), (9, 5.5, 10, 6.5), (4.5, 6.5, 5.5, 7.5), (10.5, 6.5, 11.5, 7.5))
    gleam = rects(new, (5.5, 7.5, 6, 8), (9, 7.5, 9.5, 8))
    fangs = new().poly([(6.2, 10.6), (7.6, 10.8), (7.2, 13.0)]).poly([(9.8, 10.6), (8.4, 10.8), (8.8, 13.0)])
    return over(lit(legs.mask, '2A1C1E', '4E3A38', '75605A')), over(lit(m.mask, '2A1C1E', '4E3A38', '7A645C', 'B09A8C', r=1.4), flat(eyes.mask, 'D8303E'), flat(gleam.mask, 'FFB0A8')), over(lit(fangs.mask, *BONE))


def _skull(new, colors, eyes, glow_=None):
    m = both(block(new, 3.5, 3.5, 12.5, 10.5, 1.2).mask, block(new, 5, 10, 11, 13, .5).mask)
    holes = rects(new, (4.5, 6.5, 7, 8.7), (9, 6.5, 11.5, 8.7), (7.5, 9, 8.5, 10))
    grin = rects(new, (5.5, 11.2, 10.5, 11.7), (6.5, 10.7, 7, 12.4), (8, 10.7, 8.4, 12.4), (9.4, 10.7, 9.9, 12.4))
    out = [over(lit(m, *colors, r=1.5), flat(holes.mask, eyes), flat(grin.mask, eyes, .9))]
    if glow_:
        out.append(flat(rects(new, (5.5, 7, 6.5, 8), (9.5, 7, 10.5, 8)).mask, glow_))
    return out


@taste('skeleton', ('4A3A44', '140A10'))
def skeleton(new):
    return _skull(new, BONE, '241418')


@taste('wither_skeleton', ('5A4A48', '180C0E'))
def wither_skeleton(new):
    return _skull(new, ('0C0A0E', '26232A', '4A4650', '8A8490'), '000000', 'C8C0C4')


@taste('zombie', ('4A2C34', '140A0E'))
def zombie(new):
    m = block(new, 3.5, 3.5, 12.5, 12.5, 1.0)
    hair = new().poly([(3.5, 3.5), (12.5, 3.5), (12.5, 5.5), (11, 5), (10, 6), (8.5, 5), (7, 5.8), (5.5, 5), (4.5, 6.2), (3.5, 5.4)])
    eyes = rects(new, (4.5, 7, 7, 8.5), (9, 7, 11.5, 8.5))
    mouth = rects(new, (5.5, 10.4, 10.5, 11.6))
    teeth = rects(new, (6, 10.4, 6.8, 11), (8.6, 10.4, 9.4, 11))
    nose = rects(new, (7.3, 8.6, 8.8, 9.6))
    return [over(lit(m.mask, '2C3E26', '4C6A3E', '7A9A5E', 'B4CC90', r=1.4), inside(flat(hair.mask, '2E4028'), m.mask), flat(eyes.mask, '100A0C'), flat(nose.mask, '3E5832'), flat(mouth.mask, '1E1014'), flat(teeth.mask, BONE[2]))]


@taste('creeper', ('4A2C34', '140A0E'))
def creeper(new):
    m = block(new, 3.5, 3.5, 12.5, 12.5, .5)
    face = rects(new, (4.5, 5.5, 7, 8), (9, 5.5, 11.5, 8), (7, 8, 9, 10), (6, 9, 10, 11), (6, 10.5, 7, 12), (9, 10.5, 10, 12))
    n = np.random.RandomState(4)
    spots = rects(new, *((x, y, x + 1, y + 1) for x, y in zip(n.randint(7, 24, 16) / 2., n.randint(7, 24, 16) / 2.)))
    return [over(lit(m.mask, '2A5A26', '4E8E40', '7ABA62', 'BCE89C', r=1.4), inside(flat(spots.mask, 'A8D890', .55), m.mask), flat(face.mask, '0E0A0C'))]


@taste('slime', ('54343C', '160A0E'))
def slime(new):
    m, core = block(new, 3.2, 3.8, 12.8, 13, 1.0), block(new, 5, 5.6, 11, 11.4, .6)
    eyes, mouth = rects(new, (5.5, 7, 7, 8.5), (9, 7, 10.5, 8.5)), rects(new, (8, 9.6, 9.4, 10.6))
    shine = rects(new, (4.2, 4.8, 6.2, 5.5), (4.2, 5.5, 4.9, 7))
    return [over(lit(m.mask, '3E6A34', '6AA054', '9CCC7C', 'E0F8C0', r=1.4), flat(core.mask, '4E8A42', .75), flat(eyes.mask, '142010'), flat(mouth.mask, '142010'), flat(shine.mask, 'F4FFE0', .9))]


@taste('enderman', ('6A4456', '1C0C16'))
def enderman(new):
    m = block(new, 3.5, 3.2, 12.5, 12.8, .7)
    eyes, pupils = rects(new, (3.8, 7, 7.2, 8.6), (8.8, 7, 12.2, 8.6)), rects(new, (5, 7, 6, 8.6), (10, 7, 11, 8.6))
    jaw = rects(new, (4.5, 10.4, 11.5, 10.8))
    motes = new().dot(3.2, 4.0, .4).dot(12.9, 11.6, .45).dot(3.0, 12.0, .35).dot(8.0, 2.4, .3)
    return halo(eyes.mask, 1.6, 'D070E0', .55), over(lit(m.mask, '0A070C', '1C1620', '302838', '5A4C62', r=1.4), flat(jaw.mask, '000000')), flat(eyes.mask, 'E090F0'), flat(pupils.mask, 'FFF0FF'), flat(motes.mask, 'D070E0')


@taste('blaze', ('6A2A20', '1C0A0A'))
def blaze(new):
    rods = new().line([(2.9, 5.0), (2.9, 10.0)], 1.3).line([(13.1, 6.4), (13.1, 11.2)], 1.3).line([(6.2, 13.0), (9.8, 13.0)], 1.3)
    m = block(new, 4.2, 3.4, 11.8, 11.2, .6)
    eyes, pupils = rects(new, (5, 6.8, 7, 8), (9, 6.8, 11, 8)), rects(new, (6, 6.8, 7, 8), (9, 6.8, 10, 8))
    brow, mouth = new().poly([(4.6, 5.4), (7.2, 6.4), (7.2, 7.0), (4.6, 6.2)]).poly([(11.4, 5.4), (8.8, 6.4), (8.8, 7.0), (11.4, 6.2)]), rects(new, (6.5, 9.4, 9.5, 10))
    return halo(both(m.mask, rods.mask), 1.8, 'F09030', .5), over(lit(rods.mask, 'B8641A', 'F0A838', 'FFE890')), over(lit(m.mask, '9A5210', 'DC921E', 'F8C848', 'FFF4B0', r=1.3), flat(both(brow.mask, mouth.mask), '7A3408'), flat(eyes.mask, '3A1408'), flat(pupils.mask, 'FFFFFF'))


@taste('witch', ('4A3A50', '140A14'))
def witch(new):
    face = block(new, 4.6, 6.2, 11.4, 13, .8)
    eyes = rects(new, (5.5, 7.8, 7, 8.8), (9, 7.8, 10.5, 8.8))
    iris = rects(new, (6.2, 7.8, 7, 8.8), (9, 7.8, 9.8, 8.8))
    nose = new().poly([(7.3, 8.6), (8.8, 8.6), (9.2, 11.8), (7.4, 11.8)])
    wart, mouth = rects(new, (8.5, 10.5, 9.2, 11.2)), rects(new, (5.8, 12, 7.2, 12.5), (9.4, 12, 10.4, 12.5))
    hat = new().poly([(2.4, 6.9), (13.6, 6.9), (12.8, 5.6), (10.8, 5.4), (9.8, 3.6), (10.8, 2.0), (8.4, 1.9), (6.2, 3.8), (5.2, 5.4), (3.2, 5.6)])
    band, gem = rects(new, (5.2, 4.8, 10.8, 5.7)), rects(new, (7.3, 4.6, 8.8, 5.9))
    return over(lit(face.mask, *SKIN, r=1.4), flat(eyes.mask, 'FFFFFF'), flat(iris.mask, '7A3A8A'), flat(mouth.mask, '6A3428')), over(lit(nose.mask, SKIN[1], SKIN[1], SKIN[2], SKIN[3]), flat(wart.mask, '5A3440')), over(
        lit(hat.mask, '1C1022', '3A2246', '604070', '9A7AAA', r=1.2), flat(band.mask, '3E6A3A'), flat(gem.mask, 'E8B848'))


@taste('guardian', ('20404A', '080F14'))
def guardian(new):
    spikes = new()
    for a in range(0, 360, 45):
        spikes.poly([around(8, 8.2, 4.0, a - 12), around(8, 8.2, 4.0, a + 12), around(8, 8.2, 6.5, a)])
    m = block(new, 3.6, 3.8, 12.4, 12.6, 2.0)
    scales = rects(new, (4.5, 10.6, 5.5, 11.6), (10.5, 10.6, 11.5, 11.6), (7, 11.2, 9, 12), (4.4, 5.2, 5.4, 6.2), (10.6, 5.2, 11.6, 6.2))
    ball, iris, pupil = new().oval(8, 8, 3.0, 2.6), new().dot(8, 8, 1.6), new().dot(8, 8, .75)
    return over(lit(spikes.mask, 'B8501E', 'E88A40', 'FFD09A')), over(lit(m.mask, '24565A', '4A8A86', '7CB8A8', 'C8ECDC', r=1.4), flat(scales.mask, '3A6E6E')), over(lit(ball.mask, *CLOTH), lit(iris.mask, '8E2A3A', 'D04A54', 'F08A88'), flat(pupil.mask, NIGHT))


@taste('shulker', ('5A3450', '180A14'))
def shulker(new):
    top = new().poly([(3.0, 7.0), (3.4, 4.6), (5.2, 3.2), (10.8, 3.2), (12.6, 4.6), (13.0, 7.0), (11.4, 7.0), (10.6, 6.0), (9.2, 7.0), (6.8, 7.0), (5.4, 6.0), (4.6, 7.0)])
    low = new().poly([(3.0, 10.6), (4.6, 10.6), (5.4, 11.4), (6.8, 10.6), (9.2, 10.6), (10.6, 11.4), (11.4, 10.6), (13.0, 10.6), (12.6, 13.2), (3.4, 13.2)])
    face = block(new, 5.6, 6.4, 10.4, 11.4, .5)
    eyes = rects(new, (6, 8, 7.2, 9.2), (8.8, 8, 10, 9.2))
    gap = new().poly([(4, 6), (12, 6), (12, 12), (4, 12)])
    ridges = new().line([(6.2, 3.6), (5.8, 5.6)], .5).line([(9.8, 3.6), (10.2, 5.6)], .5).line([(5.4, 12.0), (5.4, 13.0)], .5).line([(10.6, 12.0), (10.6, 13.0)], .5)
    return under(gap.mask), flat(gap.mask, '180A1A'), over(lit(face.mask, 'A89A60', 'D8CC90', 'F4EEC0', 'FFFFF0'), flat(eyes.mask, '20101C')), over(lit(both(top.mask, low.mask), '4A2C50', '7A5080', 'A87CAC', 'DCB8DC', r=1.2), flat(ridges.mask, '4A2C50', .8))


@taste('phantom', ('2E3A5A', '0A0C16'))
def phantom(new):
    wings = new()
    for s in (-1, 1):
        wings.poly([(8 + s * a, b) for a, b in ((1, 6.6), (3.2, 4.6), (6.4, 5.0), (6.7, 8.6), (5.4, 7.8), (4.6, 10.0), (3.0, 8.8), (1, 11))])
    bones = new().line([(4.8, 5.2), (7, 8)], .5).line([(11.2, 5.2), (9, 8)], .5)
    m = block(new, 5.4, 5.6, 10.6, 10.4, 1.0)
    tail = new().poly([(6.9, 10), (9.1, 10), (8.4, 14), (7.6, 14)])
    eyes, mouth = rects(new, (6, 7.2, 7.4, 8.4), (8.6, 7.2, 10, 8.4)), rects(new, (6.6, 9.3, 9.4, 9.8))
    return over(lit(both(wings.mask, tail.mask), '26305A', '46568A', '7080B4', 'B0C0E4', r=1.1), flat(bones.mask, 'C8D0E4', .7)), halo(eyes.mask, 1.3, 'A0F060', .6), over(lit(m.mask, '2C386A', '5264A0', '8494CC', 'C4D0F4', r=1.2), flat(eyes.mask, 'C0FF80'), flat(mouth.mask, '141A34'))


@taste('breeze', ('3E3A60', '0E0C18'))
def breeze(new):
    winds = []
    for i, (y, rx, ry) in enumerate(((12.6, 2.0, .8), (11.2, 3.4, 1.1), (9.6, 4.8, 1.4))):
        winds.append(over(lit(new().arc(8, y, rx, ry, -10 + i * 24, 230 + i * 24, .95).mask, '5A66A0', '94A4DC', 'D0DCFC', 'FFFFFF')))
    m = block(new, 4.4, 3.0, 11.6, 9.2, .8)
    tufts = new().poly([(4.4, 4.0), (2.6, 2.8), (3.4, 5.4), (4.6, 6.0)]).poly([(11.4, 4.6), (13.4, 5.6), (12.8, 7.4), (11.4, 7.0)])
    eyes, brow = rects(new, (5.4, 5.6, 7.2, 6.9), (8.8, 5.6, 10.6, 6.9)), new().line([(5.0, 4.8), (7.2, 5.3)], .6).line([(11, 4.8), (8.8, 5.3)], .6)
    mouth = rects(new, (6.6, 7.8, 9.4, 8.3))
    return *winds, over(lit(both(m.mask, tufts.mask), '4A4C8C', '7C80C4', 'AEB4EC', 'ECEFFF', r=1.3), flat(brow.mask, '34356A'), flat(eyes.mask, 'FFFFFF'), flat(rects(new, (6.3, 5.8, 7.2, 6.9), (8.8, 5.8, 9.7, 6.9)).mask, '24245A'), flat(mouth.mask, '34356A'))


@taste('warden', ('1A3A40', '060C10'))
def warden(new):
    m = block(new, 4.0, 5.0, 12.0, 12.8, .8)
    ants = new()
    for s in (-1, 1):
        ants.poly([(8 + s * a, b) for a, b in ((3.6, 7.6), (4.6, 6.6), (4.8, 3.6), (6.4, 2.6), (6.6, 6.6), (5.6, 8.6), (3.8, 9.0))])
    glow_ = new()
    for s in (-1, 1):
        glow_.line([(8 + s * 5.7, 4.2), (8 + s * 5.6, 6.8)], .8)
    mouth, lights = rects(new, (5.2, 9.6, 10.8, 11.6)), rects(new, (6, 10, 7, 11), (8, 10, 9, 11), (9.6, 10, 10.4, 11))
    moss = rects(new, (4.8, 5.8, 6, 6.6), (9, 6.4, 10.6, 7.2), (6.4, 7.6, 7.6, 8.4))
    return over(lit(ants.mask, '0E2A34', '1C5260', '3A8A90', '9CE0D8')), halo(glow_.mask, 1.0, '40F0E0', .5), flat(glow_.mask, '7CF4E4'), over(lit(m.mask, '0A1E28', '163A48', '2A5C6A', '5A98A0', r=1.3), flat(moss.mask, '3FA0A0', .8), flat(mouth.mask, '04080C'), flat(lights.mask, 'E8D8A8'))


@taste('livestock', ('6A4430', '1C0E0A'))
def livestock(new):
    m, ears = block(new, 4.4, 3.6, 11.6, 11.6, .8), new().poly([(4.6, 5.0), (2.2, 5.4), (2.6, 7.4), (4.6, 7.4)]).poly([(11.4, 5.0), (13.8, 5.4), (13.4, 7.4), (11.4, 7.4)])
    horns = new().poly([(4.6, 5.0), (3.0, 3.8), (3.2, 1.9), (4.4, 3.2), (6.0, 3.8)]).poly([(11.4, 5.0), (12.6, 4.2), (12.8, 2.6), (11.6, 3.2), (10.0, 3.8)])
    blaze_ = new().poly([(7.0, 3.6), (9.0, 3.6), (9.6, 9.0), (6.4, 9.0)])
    snout, holes = block(new, 4.8, 9.2, 11.2, 13.4, 1.0), rects(new, (6, 10.6, 7, 11.7), (9, 10.6, 10, 11.7))
    eyes = rects(new, (5, 6.4, 6.4, 7.8), (9.6, 6.4, 11, 7.8))
    white = rects(new, (5, 6.4, 5.6, 7), (10.4, 6.4, 11, 7))
    return over(lit(horns.mask, *BONE)), over(lit(ears.mask, *ROAST)), over(lit(m.mask, *ROAST, r=1.3), lit(blaze_.mask, *BONE), flat(eyes.mask, '1A0C0A'), flat(white.mask, 'FFFFFF')), over(lit(snout.mask, *GUM, r=1.2), flat(holes.mask, GUM[0]))


# ------------------------------------------------------------------ the rules of the world, each with a mouthful gone

@picture_of('rule_light', (12.4, 4.0, 3.2))
def light(new):
    """The sun."""
    sun, rays = new().dot(8, 8.4, 4.0), new()
    for i in range(12):
        a = i * 30 + 15
        rays.poly([around(8, 8.4, 4.2, a - 11), around(8, 8.4, 4.2, a + 11), around(8, 8.4, 7.4, a)])
    return over(lit(rays.mask, 'C0701C', 'EFAC3C', 'FFE48A')), over(lit(sun.mask, 'DC8C28', 'FFCC58', 'FFF4C8', r=1.8))


@picture_of('rule_fire', (12.2, 5.2, 2.9))
def fire_(new):
    """A flame."""
    return fire(new, 8.2, 15.2, 1.82)


@picture_of('rule_gravity', (13.2, 3.0, 2.9))
def gravity(new):
    """An apple, on its way down."""
    apple = new().blob([(8, 5.0), (10.2, 4.0), (12.6, 5.4), (12.6, 8.6), (10.6, 11.4), (8, 10.8), (5.4, 11.4), (3.4, 8.6), (3.4, 5.4), (5.8, 4.0)])
    stalk, leaf = new().curve([(8, 5.4), (8.1, 3.6), (8.9, 2.2)], .9), new().blob([(8.0, 3.6), (5.8, 1.6), (3.8, 2.0), (5.4, 3.8)])
    a = new().poly([(6.6, 11.8), (9.4, 11.8), (9.4, 12.9), (11.2, 12.9), (8, 15.7), (4.8, 12.9), (6.6, 12.9)])
    speed = new().line([(1.6, 3.4), (1.6, 8.4)], .8).line([(14.4, 7.0), (14.4, 10.0)], .8)
    return over(lit(speed.mask, *STONE)), over(lit(a.mask, *COPPER)), over(lit(stalk.mask, *WOOD), lit(leaf.mask, *LEAF)), over(lit(apple.mask, *WINE, r=2.0), flat(new().line([(5.2, 6.2), (4.8, 7.6)], 1.0).mask, 'F8C0B8', .9))


@picture_of('rule_healing', (13.0, 3.6, 2.9))
def healing(new):
    """A heart with a stitched wound."""
    h = heart(new(), 8, 8.4, 1.12)
    cut = new().line([(4.8, 6.0), (10.6, 11.2)], .8)
    stitch = new()
    for t in (.12, .38, .64, .9):
        x, y = 4.8 + 5.8 * t, 6.0 + 5.2 * t
        stitch.line([(x + .95, y - 1.1), (x - .95, y + 1.1)], .75)
    return over(lit(h.mask, *GUM, r=1.9), flat(cut.mask, '4C0E20'), flat(stitch.mask, 'F2EAD8'))


@picture_of('rule_edges', (13.0, 3.2, 3.6))
def edges(new):
    """A blade."""
    at = lambda pts: turned(pts, 8.6, 7.4, 45)
    blade = new().poly(at([(-1.9, 4.2), (-1.9, -6.4), (0, -9.0), (1.9, -6.4), (1.9, 4.2)]))
    ridge = new().line(at([(0, 4), (0, -7.8)]), .55)
    guard, grip, knob = new().line(at([(-3.6, 4.6), (3.6, 4.6)]), 1.6), new().line(at([(0, 5.2), (0, 7.8)]), 1.6), new().dot(*at([(0, 8.4)])[0], 1.15)
    return over(lit(blade.mask, *IRON, r=1.2), flat(ridge.mask, IRON[0], .6)), over(lit(grip.mask, *WOOD), lit(both(guard.mask, knob.mask), *COPPER))


@picture_of('rule_armour', BITE)
def armour(new):
    """A breastplate."""
    m = new().poly([(1.4, 3.0), (4.6, 1.6), (6.0, 4.0), (8, 4.7), (10.0, 4.0), (11.4, 1.6), (14.6, 3.0), (14.4, 7.4), (12.6, 8.2), (12.6, 13.6), (8, 14.8), (3.4, 13.6), (3.4, 8.2), (1.6, 7.4)])
    lines = new().line([(8, 5.2), (8, 14.4)], .55).curve([(4.0, 7.6), (6.0, 8.8), (8, 8.2), (10.0, 8.8), (12.0, 7.6)], .55).line([(3.8, 11.4), (12.2, 11.4)], .45)
    studs = new().dot(3.6, 3.7, .6).dot(12.4, 3.7, .6)
    return over(lit(m.mask, *IRON, r=1.8), flat(lines.mask, IRON[0], .85), flat(studs.mask, COPPER[2]))


@picture_of('rule_shots', (12.8, 3.2, 2.9))
def shots(new):
    """An arrow in the middle of its mark."""
    out = []
    for r, c in ((7.0, WINE), (5.2, BONE), (3.4, WINE), (1.6, BONE)):
        d = lit(new().dot(8, 8.3, r).mask, *c, r=1.0)
        out.append(over(d) if r == 7.0 else d)
    return *out, shot(new, (1.6, 14.4), (8.6, 7.6), 1.25)


@picture_of('rule_passage', (12.6, 3.2, 2.8))
def passage(new):
    """A door that leads somewhere else."""
    arch = lambda w, top: [(8 - w, 14.8), (8 - w, top + w)] + [(8 - w * COS(a), top + w - w * SIN(a)) for a in np.linspace(0, math.pi, 16)] + [(8 + w, top + w), (8 + w, 14.8)]
    frame_, hole = new().poly(arch(5.8, 1.0)), new().poly(arch(3.9, 2.9))
    v, u = np.mgrid[0:32, 0:32] / 31.
    deep = picture(ramp(np.hypot(u - .5, (v - .56) * .8) * 3.4, 'F4E0FF', 'B47CD0', '5C2C74', '1C0C28'), hole.mask)
    twirl = new().curve([(8, 8.6), (9.4, 8.0), (9.6, 10.0), (7.6, 10.8), (5.8, 9.2), (6.6, 6.4), (9.6, 5.6)], lambda t: .5 + .5 * t)
    seams = new().line([(2.6, 9.6), (3.8, 9.6)], .5).line([(12.2, 9.6), (13.4, 9.6)], .5).line([(2.6, 12.4), (3.8, 12.4)], .5).line([(12.2, 12.4), (13.4, 12.4)], .5).line([(4.0, 4.0), (5.2, 5.0)], .5).line([(8, 1.2), (8, 2.6)], .5)
    step = new().line([(1.6, 14.9), (14.4, 14.9)], 1.4)
    return over(lit(both(frame_.mask, step.mask), *STONE, r=1.2), flat(seams.mask, STONE[0])), under(hole.mask), deep, inside(flat(twirl.mask, 'FBEAFF', .85), hole.mask)


# ------------------------------------------------------------------ the concepts

@picture_of('concept_emotions', (13.8, 2.4, 2.7))
def emotions(new):
    """The two masks of the stage."""
    def mask(x, y, turn, colors, glad):
        at = lambda pts: turned(pts, x, y, turn)
        m = new().blob(at([(-4.0, -4.0), (0, -4.6), (4.0, -4.0), (4.0, .4), (2.4, 3.8), (0, 5.0), (-2.4, 3.8), (-4.0, .4)]))
        s = -1 if glad else 1
        eyes = new().curve(at([(-2.9, -.7), (-1.9, -.7 + s * .9), (-.8, -.7)]), .95).curve(at([(.8, -.7), (1.9, -.7 + s * .9), (2.9, -.7)]), .95)
        mouth = new().poly(at([(-2.0, 1.2), (2.0, 1.2), (1.2, 3.0), (-1.2, 3.0)] if glad else [(-1.2, 1.4), (1.2, 1.4), (2.0, 3.2), (.8, 2.6), (-.8, 2.6), (-2.0, 3.2)]))
        return over(lit(m.mask, *colors, r=1.6), flat(both(eyes.mask, mouth.mask), NIGHT))
    return mask(10.4, 9.6, 12, WINE, False), mask(5.4, 6.0, -12, BONE, True)


@picture_of('concept_memories', (13.2, 2.8, 3.0))
def memories(new):
    """A portrait of somebody."""
    f, hole = block(new, 1.6, 1.2, 14.4, 14.8, .4), block(new, 3.6, 3.2, 12.4, 12.8, .2)
    v = np.mgrid[0:32, 0:32][0] / 31.
    back = picture(ramp((v - .2) * 1.7, 'F0DCB4', 'D8B084', 'A87858'), hole.mask)
    who = new().dot(8, 7.0, 2.1).blob([(8, 9.4), (10.6, 9.8), (12.4, 12.0), (12.4, 14), (3.6, 14), (3.6, 12.0), (5.4, 9.8)])
    studs = new().dot(2.6, 2.2, .5).dot(2.6, 13.8, .5).dot(13.4, 13.8, .5)
    return over(lit(f.mask, *COPPER, r=1.2), flat(studs.mask, COPPER[3]), under(hole.mask), back, inside(lit(who.mask, '2A1218', '4A2028', '74383A', r=1.2), hole.mask))


@picture_of('concept_spirit', (13.2, 3.2, 2.8))
def spirit(new):
    """A ghost that has not noticed yet."""
    m = new().blob([(8, 1.4), (11.6, 2.8), (13.2, 6.6), (13.2, 11.2), (14.2, 14.2), (11.6, 13.4), (10.0, 15.2), (8.0, 13.4), (6.0, 15.2), (4.4, 13.4), (1.8, 14.2), (2.8, 11.2), (2.8, 6.6), (4.4, 2.8)])
    eyes, mouth = new().oval(5.9, 6.8, .95, 1.4).oval(9.9, 6.8, .95, 1.4), new().oval(7.9, 10.2, .9, 1.1)
    return over(lit(m.mask, '6A8AA0', 'A4C4D0', 'DCEEF0', 'FFFFFF', r=1.9), flat(both(eyes.mask, mouth.mask), '1C2A38'))


@picture_of('concept_consciousness', (12.6, 3.0, 2.8))
def consciousness(new):
    """A head with somebody awake in it."""
    who = new().poly([(4.0, 15.2), (4.4, 12.2), (2.8, 10.2), (2.0, 7.0), (2.9, 3.8), (5.6, 1.8), (9.0, 1.6), (11.6, 3.2), (12.5, 5.4), (12.2, 7.0), (14.2, 9.8), (12.6, 10.4), (13.0, 11.4), (12.0, 12.0), (12.2, 13.4), (10.6, 14.0), (8.8, 13.6), (9.2, 15.2)])
    lid = smooth([(-3.6, 0), (-1.8, -2.0), (0, -2.5), (1.8, -2.0), (3.6, 0)]) + smooth([(3.6, 0), (1.8, 2.0), (0, 2.5), (-1.8, 2.0), (-3.6, 0)])
    e = new().poly([(6.8 + a, 6.8 + b) for a, b in lid])
    iris, pupil, gleam = new().dot(6.8, 6.8, 1.75), new().dot(6.8, 6.8, .85), new().dot(6.2, 6.1, .4)
    return over(lit(who.mask, '2A2A4A', '4C4E7C', '7E82B0', 'C4C8EC', r=1.8)), over(lit(e.mask, *BONE), lit(iris.mask, *FLAME), flat(pupil.mask, NIGHT), flat(gleam.mask, 'FFFFFF'))


@picture_of('concept_day_night', (13.0, 3.0, 2.9))
def day_night(new):
    """One disc for both."""
    left, right = new().poly([(0, 0), (9.6, 0), (6.4, 16), (0, 16)]).mask, new().poly([(9.6, 0), (16, 0), (16, 16), (6.4, 16)]).mask
    rays = new()
    for a in range(105, 256, 25):
        rays.poly([around(8, 8, 5.2, a - 10), around(8, 8, 5.2, a + 10), around(8, 8, 7.6, a)])
    disc = new().dot(8, 8, 5.4)
    craters = new().dot(10.6, 6.0, .9).dot(11.0, 9.6, 1.1).dot(8.9, 11.4, .7)
    stars_ = star(star(new(), 14.0, 8.4, 1.3, .3), 12.6, 13.4, 1.1, .3)
    return over(lit(rays.mask, 'C0701C', 'EFAC3C', 'FFE48A')), over(inside(lit(disc.mask, 'DC8C28', 'FFCC58', 'FFF4C8', r=1.8), left), inside(stack(lit(disc.mask, '3A3C62', '5E6492', '98A0CC', 'E0E4FF', r=1.8), flat(craters.mask, '4A4E78')), right)), over(flat(stars_.mask, 'E8ECFF'))


@picture_of('concept_good_evil', (13.4, 3.4, 2.7))
def good_evil(new):
    """One heart, a wing on one side of it and a horn on the other."""
    h = heart(new(), 8, 9.4, .92)
    left = new().poly([(0, 0), (8, 0), (8, 16), (0, 16)]).mask
    crack = new().line([(8, 5.6), (7.2, 7.6), (8.8, 9.6), (7.4, 11.6), (8, 14.4)], .7)
    ring = new().oval(4.6, 2.9, 2.6, 1.0, width=.85)
    horn = new().curve([(10.6, 6.0), (12.6, 5.2), (13.2, 3.0), (12.0, 1.0)], lambda t: 2.4 - 1.9 * t)
    return over(lit(ring.mask, *GOLD)), over(lit(horn.mask, *WINE)), over(inside(lit(h.mask, *BONE, r=1.7), left), inside(lit(h.mask, '14080E', '3A1624', '6A2438', 'B0506A', r=1.7), 1 - left), flat(crack.mask, NIGHT))


@picture_of('concept_order', (13.4, 3.0, 2.8))
def order(new):
    """The scales, level."""
    post = new().line([(8, 2.0), (8, 13.6)], 1.3).line([(5.2, 14.2), (10.8, 14.2)], 1.6)
    beam = new().line([(2.6, 3.9), (13.4, 3.9)], 1.2).dot(8, 2.2, 1.3)
    chains = new()
    pans = new()
    for x in (3.4, 12.6):
        chains.line([(x, 4.2), (x - 2.0, 9.6)], .55).line([(x, 4.2), (x + 2.0, 9.6)], .55)
        pans.poly([(x - 2.9, 9.5), (x + 2.9, 9.5), (x + 1.9, 11.4), (x - 1.9, 11.4)])
    return over(lit(chains.mask, *GOLD)), over(lit(both(post.mask, beam.mask), *GOLD)), over(lit(pans.mask, *GOLD))


@picture_of('concept_disaster', (13.4, 2.8, 2.8))
def disaster(new):
    """A mountain with a temper, under a sky with one."""
    hill = new().poly([(.8, 14.8), (4.6, 8.0), (6.2, 7.4), (9.4, 7.4), (11.0, 8.0), (15.2, 14.8)])
    lava = new().poly([(5.6, 7.4), (10.0, 7.4), (10.2, 9.0), (11.2, 11.2), (10.0, 12.6), (9.2, 10.4), (8.4, 9.6), (7.6, 12.0), (6.4, 13.6), (6.4, 10.4), (5.4, 9.4)])
    smoke = new().dot(5.6, 3.6, 2.2).dot(8.6, 2.8, 2.4).dot(11.0, 4.0, 1.9).dot(7.8, 4.8, 1.9)
    b = bolt(new(), 12.6, 4.8, .78)
    spit_ = new().dot(4.0, 6.6, .6).dot(6.0, 6.2, .5).dot(9.8, 6.0, .55)
    return over(lit(smoke.mask, '2A2228', '4C4048', '7A6A70', 'A89AA0', r=1.4)), over(lit(hill.mask, '241A1C', '463438', '6E5654', 'A08478', r=1.6), lit(lava.mask, 'C8401A', 'F08A2C', 'FFE080')), over(flat(spit_.mask, FLAME[2])), over(lit(b.mask, 'F0C040', 'FFE888', 'FFFFFF'))


# ------------------------------------------------------------------ dishes, for the cookbook

def _bowl(new, colors, soup, y=8.0, w=6.6, deep=5.4):
    """A bowl of something, from a little above."""
    body = new().blob([(8 - w, y), (8 - w * .82, y + deep * .62), (8 - w * .42, y + deep), (8 + w * .42, y + deep), (8 + w * .82, y + deep * .62), (8 + w, y), (8, y - 1.2)])
    foot = new().line([(5.8, y + deep + .3), (10.2, y + deep + .3)], 1.3)
    rim, inner = new().oval(8, y, w, w * .4), new().oval(8, y + .15, w * .82, w * .28)
    return over(lit(foot.mask, *colors), lit(body.mask, *colors, r=1.7), lit(rim.mask, colors[1], colors[2], colors[3], r=.8), lit(inner.mask, *soup, r=1.2))


def _steam(new, *pts):
    ink = new()
    for x, y, k in pts:
        steam(ink, x, y, k, 1.0)
    return flat(ink.mask, 'F2EAD8', .75)


@picture_of('dish_ice_lemon_fish')
def ice_lemon_fish(new):
    dish = plate(new, 8, 9.2, 7.6, squash=.72)
    fish = new().blob([(1.9, 9.6), (3.8, 7.4), (7.0, 6.6), (10.0, 7.4), (11.8, 8.8), (10.0, 10.6), (7.0, 11.6), (3.8, 11.2)]).poly([(11.2, 8.8), (14.4, 6.6), (13.6, 9.0), (14.4, 11.4)])
    belly = new().curve([(3.0, 10.2), (6.8, 10.9), (10.4, 9.7)], .95)
    gill, e = new().arc(5.0, 9.2, 1.2, 1.9, -70, 70, .5), new().dot(3.7, 8.9, .62)
    lemon, flesh, pips = new().dot(8.6, 6.4, 1.9), new().dot(8.6, 6.4, 1.35), new().line([(7.4, 6.4), (9.8, 6.4)], .3).line([(8.6, 5.2), (8.6, 7.6)], .3)
    ice = block(new, 1.9, 4.6, 5.1, 7.6, .3), block(new, 10.6, 10.8, 13.2, 13.2, .3)
    shine = new().line([(2.6, 5.4), (3.6, 5.4)], .5).line([(11.2, 11.5), (11.9, 11.5)], .5)
    return dish, over(lit(ice[0].mask, '6AA4B8', 'A8D4DE', 'E8FAFA')), over(lit(fish.mask, '7A2A20', 'C05A3C', 'E8906A', 'FFD8B8', r=1.4), flat(belly.mask, 'F8DCC4', .9), flat(gill.mask, '7A2A20'), flat(e.mask, NIGHT)), over(
        lit(lemon.mask, 'C89A20', 'F0CC40', 'FFF08A'), flat(flesh.mask, 'FFF6B0'), flat(pips.mask, 'E0B838')), over(lit(ice[1].mask, '6AA4B8', 'A8D4DE', 'E8FAFA')), flat(shine.mask, 'FFFFFF')


@picture_of('dish_vampires_consomme')
def vampires_consomme(new):
    b = _bowl(new, ('16101A', '34283A', '5E4E66', 'A898B0'), ('5A0A16', '8E1A2A', 'C03644', 'F08080'), 8.4)
    tear = new().drop(8, 6.4, .78)
    wings = new()
    for s in (-1, 1):
        wings.poly([(8 + s * a, b_) for a, b_ in ((.4, 11.0), (1.6, 10.4), (3.6, 10.2), (4.0, 12.0), (2.8, 11.6), (1.8, 12.6), (.4, 12.2))])
    return _steam(new, (5.4, 6.4, .9), (10.6, 6.2, 1.0)), b, over(lit(tear.mask, 'B8C8D8', 'E4ECF4', 'FFFFFF')), flat(wings.mask, 'E0B858')


@picture_of('dish_moonlit_steak')
def moonlit_steak(new):
    dish = plate(new, 8, 9.0, 7.6, ('2A3050', '4C5680', '8490BC', 'D0D8F4'), squash=.78, band=None)
    steak = new().blob([(2.9, 8.6), (4.6, 5.8), (8, 5.0), (11.6, 5.8), (13.2, 8.4), (11.6, 11.2), (8.2, 12.0), (4.6, 11.4)])
    grill = new().line([(4.6, 8.6), (7.0, 11.2)], .7).line([(6.4, 6.6), (9.8, 11.2)], .7).line([(9.0, 5.9), (12.0, 9.8)], .7)
    moon = new().dot(8.0, 8.4, 2.5).cut(new().dot(9.2, 7.7, 2.1))
    motes = new().dot(3.0, 4.0, .4).dot(12.9, 4.4, .5).dot(8.2, 2.4, .4)
    return dish, over(lit(steak.mask, '2A1216', '54262A', '844440', 'C08070', r=1.6), flat(grill.mask, '1E0C10')), halo(moon.mask, 1.4, 'D8E4FF', .6), over(lit(moon.mask, 'B8C4E8', 'E8EEFF', 'FFFFFF')), flat(motes.mask, 'D8E4FF')


@picture_of('dish_black_insect_cordial')
def black_insect_cordial(new):
    neck, cork = block(new, 6.4, 2.6, 9.6, 6.0, .2), block(new, 6.5, .8, 9.5, 3.0, .3)
    body = new().blob([(6.2, 5.2), (9.8, 5.2), (12.8, 8.4), (13.0, 12.4), (11.0, 15.0), (5.0, 15.0), (3.0, 12.4), (3.2, 8.4)])
    wine = new().blob([(5.0, 7.6), (11.0, 7.6), (12.0, 9.4), (12.0, 12.2), (10.6, 14.0), (5.4, 14.0), (4.0, 12.2), (4.0, 9.4)])
    bug, legs = new().oval(8, 11.4, 1.9, 2.3).dot(8, 8.7, 1.2), new()
    for s in (-1, 1):
        for y, d in ((10.0, -1.0), (11.4, 0), (12.6, 1.0)):
            legs.line([(8 + s * 1.4, y), (8 + s * 3.3, y + d)], .55)
        legs.line([(8 + s * .4, 8.0), (8 + s * 1.5, 6.9)], .45)
    seam, shine = new().line([(8, 9.8), (8, 13.4)], .45), new().line([(4.6, 9.0), (4.6, 11.6)], .75)
    return over(lit(both(neck.mask, body.mask), '4A5A5E', '8AA0A2', 'D0E0DE', 'FFFFFF', r=1.2), lit(wine.mask, '5C2A12', '9A5A20', 'D08C38', 'F4C468', r=1.4)), flat(legs.mask, NIGHT), lit(bug.mask, '08060A', '1C1820', '4C4656', '9A94A8'), flat(seam.mask, '000000'), flat(shine.mask, 'FFFFFF', .85), over(lit(cork.mask, *WOOD))


@picture_of('dish_clear_broth')
def clear_broth(new):
    b = _bowl(new, CLOTH, ('A87830', 'D8B050', 'F4DC90', 'FFFBE0'), 8.4)
    gem = new().poly([(7.0, 8.8), (6.2, 5.6), (7.6, 2.6), (9.2, 5.4), (8.8, 8.8)]).poly([(9.4, 8.8), (9.6, 6.6), (10.8, 5.0), (11.4, 7.0), (10.8, 8.8)])
    cap, stem = new().poly([(3.0, 7.6), (3.4, 6.0), (4.8, 5.2), (6.0, 6.2), (6.2, 7.6)]), new().line([(4.6, 7.6), (4.6, 9.0)], 1.1)
    band = new().curve([(2.2, 10.2), (5.0, 11.8), (8, 12.2), (11.0, 11.8), (13.8, 10.2)], .6)
    return b, flat(band.mask, WINE[2], .9), over(lit(stem.mask, *BONE), lit(cap.mask, *COPPER)), over(lit(gem.mask, '4C2A6E', '8A58B0', 'C49AE4', 'F8E8FF', r=.9))


@picture_of('dish_the_judges_roast')
def the_judges_roast(new):
    board = new().poly([(1.0, 10.8), (15.0, 10.8), (14.2, 14.6), (1.8, 14.6)])
    roast = new().blob([(1.9, 9.4), (3.2, 6.2), (7.0, 4.8), (11.2, 5.4), (13.8, 8.2), (13.6, 11.4), (11.0, 13.0), (5.0, 13.0), (2.4, 11.8)])
    ties = new()
    for x in (5.0, 8.2, 11.4):
        ties.curve([(x - .5, 5.0), (x + .5, 8.8), (x - .3, 13.0)], .6)
    petals, heart_ = new(), new().dot(8.0, 3.9, .75)
    for a in range(-90, 270, 72):
        petals.dot(*around(8.0, 3.9, 1.45, a), 1.3)
    leaves = new().poly([(6.4, 5.0), (3.6, 4.2), (4.8, 6.4)]).poly([(9.6, 5.0), (12.4, 4.2), (11.2, 6.4)])
    return over(lit(board.mask, *WOOD)), over(lit(roast.mask, *ROAST, r=1.9), inside(flat(ties.mask, 'F0E0C0'), roast.mask)), over(lit(leaves.mask, *LEAF)), over(lit(petals.mask, '0C080C', '282028', '50444E', '908088'), flat(heart_.mask, 'E0C860'))


@picture_of('dish_twins_stew')
def twins_stew(new):
    b = _bowl(new, WOOD, ('6A2A10', 'A8501E', 'D8843C', 'F8C880'), 8.4)
    whites, yolks = new().oval(5.2, 8.1, 2.5, 1.75).oval(10.8, 8.1, 2.5, 1.75), new().oval(5.4, 8.1, 1.1, .95).oval(10.6, 8.1, 1.1, .95)
    gleam = new().dot(5.0, 7.7, .35).dot(10.2, 7.7, .35)
    greens = new().poly([(7.4, 7.0), (8.6, 7.0), (8, 5.4)]).dot(8, 10.0, .55)
    return _steam(new, (6.0, 5.4, .8), (10.4, 5.2, .9)), b, over(lit(whites.mask, *CLOTH), lit(yolks.mask, 'D07A18', 'F4AC34', 'FFE488'), flat(gleam.mask, 'FFFFFF')), flat(greens.mask, LEAF[3])


@picture_of('dish_heart_of_the_deep')
def heart_of_the_deep(new):
    dish = plate(new, 8, 11.6, 7.4, squash=.44, band=GOLD)
    h = heart(new(), 8, 7.2, .98)
    veins = new().curve([(8, 4.2), (7.2, 7.0), (8, 12.4)], .6).line([(7.3, 6.6), (4.4, 5.4)], .5).line([(7.4, 7.8), (4.8, 8.6)], .5).line([(7.6, 6.4), (11.2, 4.6)], .5).line([(7.6, 8.8), (11.0, 8.2)], .5)
    pipes = new().line([(6.8, 3.6), (6.4, 1.6)], 1.7).line([(9.4, 3.4), (10.0, 1.4)], 1.4)
    return dish, over(lit(pipes.mask, '0A2A34', '1E5664', '4A98A0', 'A4E4DC')), halo(h.mask, 1.4, '30D0C8', .35), over(lit(h.mask, '08202A', '123E4C', '246470', '68B0B0', r=1.9), inside(flat(veins.mask, '5CF0DC'), h.mask))


@picture_of('dish_dragon_ragout')
def dragon_ragout(new):
    b = _bowl(new, ('14101A', '2C2434', '504460', '94849E'), ('4A0E4A', '8A2A80', 'C458B0', 'F8B0E8'), 9.0, 6.6, 4.8)
    lumps = new().dot(5.0, 8.4, 1.5).dot(8.4, 8.0, 1.7).dot(11.2, 8.7, 1.35)
    spots = new().dot(4.7, 8.1, .45).dot(8.7, 7.4, .5).dot(8.0, 8.8, .4).dot(11.4, 8.4, .4)
    breath = steam(steam(steam(new(), 5.2, 6.4, .9, 1.7), 8.6, 5.8, 1.05, 1.9), 11.4, 6.8, .8, 1.5)
    e = new().poly([(5.4, 12.0), (7.4, 11.4), (7.2, 12.8)]).poly([(10.6, 12.0), (8.6, 11.4), (8.8, 12.8)])
    return over(lit(breath.mask, '8A2A80', 'D070C0', 'FFC8F0', r=.8)), b, over(lit(lumps.mask, '5A3A6A', '8E6AA0', 'C8A4D4', 'F4E0FA')), flat(spots.mask, 'FFF0B0'), flat(e.mask, 'E070D0')


@picture_of('dish_teachers_pot_roast')
def teachers_pot_roast(new):
    pot = new().poly([(2.0, 8.4), (14.0, 8.4), (13.4, 13.6), (12.2, 14.8), (3.8, 14.8), (2.6, 13.6)])
    lip, ears = new().oval(8, 8.4, 6.3, 1.7), new().line([(.9, 10.4), (15.1, 10.4)], 1.5)
    inner = new().oval(8, 8.4, 5.2, 1.15)
    meat, taters = new().dot(6.4, 6.8, 2.7), new().dot(3.9, 7.8, 1.25).dot(10.2, 8.0, 1.35)
    book = new().poly(turned([(-2.3, -3.0), (2.3, -3.0), (2.3, 3.0), (-2.3, 3.0)], 11.0, 4.8, 18))
    pages, spine = new().line(turned([(2.0, -2.7), (2.0, 2.9)], 11.0, 4.8, 18), .7), new().line(turned([(-1.3, -2.8), (-1.3, 2.8)], 11.0, 4.8, 18), .5)
    rune = new().dot(*turned([(.4, -.4)], 11.0, 4.8, 18)[0], .85)
    front = new().poly([(0, 8.6), (16, 8.6), (16, 16), (0, 16)]).mask
    body = over(lit(ears.mask, *IRON), lit(pot.mask, '1E1820', '3C3440', '6A606E', 'B0A4B0', r=1.6), lit(lip.mask, '6A606E', '9A909E', 'D4CCD4'), flat(inner.mask, '3A1A10'))
    return body, over(lit(book.mask, *WINE), flat(pages.mask, BONE[2]), flat(spine.mask, WINE[0]), flat(rune.mask, GOLD[2])), over(lit(meat.mask, *ROAST, r=1.6)), over(lit(taters.mask, 'A87830', 'D8AC58', 'F8E0A0')), inside(body, front * (1 - inner.mask))


@picture_of('dish_field')
def field(new):
    pan = new().dot(7.2, 8.6, 6.4)
    dip = new().dot(7.2, 8.6, 5.1)
    handle = new().line([(11.6, 4.2), (15.0, .9)], 1.9)
    leaf = new().blob([(3.6, 10.2), (5.2, 11.4), (4.8, 13.0), (3.2, 12.2)]).blob([(10.0, 11.0), (11.4, 10.0), (11.8, 11.6), (10.4, 12.2)])
    meat = new().blob([(3.2, 7.8), (5.2, 5.4), (8.4, 5.2), (11.0, 7.0), (10.6, 9.8), (7.8, 11.2), (4.6, 10.4)])
    grill = new().line([(4.8, 7.4), (6.8, 10.2)], .65).line([(6.8, 6.2), (9.2, 10.0)], .65)
    salt = new().dot(9.6, 7.2, .3).dot(6.0, 8.0, .3).dot(8.0, 9.4, .3)
    return over(lit(handle.mask, *WOOD)), over(lit(pan.mask, *IRON, r=1.2), lit(dip.mask, '1C161C', '2E262E', '463C46')), over(lit(leaf.mask, *LEAF)), over(lit(meat.mask, *ROAST, r=1.6), flat(grill.mask, ROAST[0]), flat(salt.mask, 'FFFFFF'))


@picture_of('dish_beyonder')
def beyonder(new):
    dish = plate(new, 8, 12.4, 7.4, squash=.36)
    jelly = new().poly([(3.0, 12.2), (3.8, 6.0), (5.6, 3.0), (8, 2.2), (10.4, 3.0), (12.2, 6.0), (13.0, 12.2), (8, 13.4)])
    s = star(new(), 8, 8.0, 3.7, .3, 4)
    core, shine = new().dot(8, 8.0, 1.0), new().curve([(4.8, 7.8), (5.4, 5.4), (6.6, 4.0)], .85)
    return dish, over(oil(jelly.mask, 12, 6, 1.1, .12)), halo(s.mask, 1.6, 'FFFFFF', .5), over(lit(s.mask, *GOLD), flat(core.mask, 'FFFFFF')), flat(shine.mask, 'FFFFFF', .85)


# ------------------------------------------------------------------ spices

@picture_of('spice_salt')
def salt(new):
    dish = new().blob([(1.6, 9.4), (3.2, 13.2), (6.0, 14.8), (10.0, 14.8), (12.8, 13.2), (14.4, 9.4)])
    rim = new().oval(8, 9.4, 6.5, 1.7)
    heap = new().blob([(2.8, 9.6), (4.8, 6.4), (7.0, 3.6), (8.4, 3.4), (10.4, 5.8), (13.2, 9.6), (8, 10.8)])
    grains = rects(new, (3, 5, 4, 6), (11.5, 3.5, 12.5, 4.5), (13, 6, 14, 7), (5, 2.5, 6, 3.5))
    facets = rects(new, (7, 5, 8, 6), (9, 7, 10, 8), (5.5, 8, 6.5, 9), (8, 8.5, 9, 9.5), (6.5, 6.5, 7.5, 7.5))
    band = new().curve([(2.6, 11.2), (5.4, 12.8), (8, 13.2), (10.6, 12.8), (13.4, 11.2)], .7)
    return over(lit(dish.mask, *COPPER, r=1.6), flat(band.mask, COPPER[0], .8), lit(rim.mask, COPPER[1], COPPER[2], COPPER[3])), over(lit(heap.mask, 'A8A4B0', 'DCDAE0', 'FFFFFF', r=1.6), flat(facets.mask, 'B0ACBC')), over(flat(grains.mask, 'FFFFFF'))


@picture_of('spice_pepper')
def pepper(new):
    body = new().blob([(5.4, 6.8), (10.6, 6.8), (9.8, 9.4), (11.6, 13.2), (11.4, 14.8), (4.6, 14.8), (4.4, 13.2), (6.2, 9.4)])
    neck, top, knob = new().line([(5.6, 6.2), (10.4, 6.2)], 1.3), new().blob([(5.4, 5.6), (5.6, 3.6), (8, 2.6), (10.4, 3.6), (10.6, 5.6)]), new().dot(8, 1.8, 1.0)
    corns = new().dot(2.4, 11.0, .95).dot(3.0, 14.0, 1.05).dot(13.6, 12.2, 1.0).dot(13.2, 9.4, .75).dot(1.8, 8.4, .7)
    ring = new().line([(5.4, 11.0), (10.6, 11.0)], .55)
    return over(lit(corns.mask, '120C10', '2E2428', '5E5054', 'A49898')), over(lit(both(body.mask, top.mask), *WOOD, r=1.6), flat(ring.mask, WOOD[0], .9)), over(lit(both(neck.mask, knob.mask), *COPPER))


@picture_of('spice_ice')
def ice(new):
    top, left, right = new().poly([(8, 1.8), (14.2, 4.8), (8, 7.8), (1.8, 4.8)]), new().poly([(1.8, 4.8), (8, 7.8), (8, 14.8), (1.8, 11.6)]), new().poly([(8, 7.8), (14.2, 4.8), (14.2, 11.6), (8, 14.8)])
    cracks = new().line([(3.4, 7.4), (5.4, 9.8), (4.6, 11.4)], .55).line([(10.0, 9.2), (11.8, 10.4), (11.2, 12.2)], .55).line([(7.2, 4.0), (9.4, 5.4)], .5)
    shine = new().line([(4.6, 4.8), (6.6, 3.8)], .7).line([(2.8, 6.4), (2.8, 8.4)], .7)
    drip = new().drop(4.4, 12.6, .55)
    return over(flat(top.mask, 'E4F6FA'), flat(left.mask, 'A4D0E0'), flat(right.mask, '6E9EBC'), flat(cracks.mask, 'F4FCFF', .85), flat(shine.mask, 'FFFFFF')), over(lit(drip.mask, 'A4D0E0', 'E4F6FA', 'FFFFFF'))


@picture_of('spice_chili')
def chili(new):
    pod = new().curve([(11.0, 4.6), (10.8, 8.0), (8.4, 11.4), (5.2, 13.4), (1.8, 13.8)], lambda t: 4.6 * (1 - t) ** .55 + .5)
    cap = new().blob([(8.6, 4.4), (9.4, 2.8), (12.0, 2.6), (13.6, 4.4), (12.4, 5.4), (11.0, 4.6), (9.8, 5.6)])
    stalk = new().curve([(11.2, 3.2), (11.6, 1.8), (13.2, 1.0)], 1.1)
    shine = new().curve([(9.7, 6.6), (9.0, 8.8), (7.2, 10.8)], .95)
    return over(lit(pod.mask, '5A0C14', 'A81E26', 'DC4438', 'FF9A80', r=1.5), flat(shine.mask, 'FFC4A8', .9)), over(lit(both(stalk.mask, cap.mask), *LEAF))


@picture_of('spice_vinegar')
def vinegar(new):
    body = new().blob([(5.8, 5.4), (10.2, 5.4), (12.0, 7.8), (12.2, 14.0), (10.8, 15.0), (5.2, 15.0), (3.8, 14.0), (4.0, 7.8)])
    neck, cork = block(new, 6.4, 2.6, 9.6, 6.2, .2), block(new, 6.6, .8, 9.4, 3.0, .3)
    drink = new().blob([(5.0, 7.6), (11.0, 7.6), (11.2, 13.6), (10.4, 14.2), (5.6, 14.2), (4.8, 13.6)])
    label, drop_ = block(new, 5.2, 9.2, 10.8, 13.0, .2), new().drop(8, 9.4, .8)
    shine = new().line([(5.4, 7.4), (5.4, 8.6)], .8)
    return over(lit(both(body.mask, neck.mask), '4A5A40', '8A9A70', 'D0DCB4', 'FFFFF0', r=1.2), lit(drink.mask, '6A4A10', 'A47A1E', 'D8B044', 'F8E090', r=1.4)), over(lit(label.mask, *BONE), lit(drop_.mask, *WINE)), flat(shine.mask, 'FFFFFF', .85), over(lit(cork.mask, *WOOD))


# ------------------------------------------------------------------ 16 x 16, by hand

C = {'k': NIGHT, 'W': 'FFFFFF', 'B': 'F2EAD8', 'b': 'C2B090', 'v': '857258', 'R': 'A8324A', 'r': '74192E', 'E': 'E2787E', 'O': 'C77B43', 'o': '8C4C24', 'H': 'FAD09A', 'F': 'F7AC40', 'f': 'DC621E', 'Y': 'FFF4B8', 'P': '80508C', 'p': '4E2A5A', 'L': 'C49CC8',
     'G': 'EABC50', 'g': 'B67C22', 'S': '9A949E', 's': '5C5662', 'M': 'A85E30', 'm': '6E3418', 'N': 'E8AC6C', 'T': '7C9048', 't': '4A5E2C', 'D': '3A2430', 'd': '1E1018', 'x': '2E2A34'}

# what swims in the bubble: at most 12 x 12
MORSELS = {
    'shot': ('........kkk.', '.......kSWk.', '......kSWSk.', '......kkSkk.', '.....kNkk...', '....kNk.....', '.kkkNk......', 'kEkNk.......', 'kREk........', 'kRRRk.......', '.kkk........'),
    'energy': ('.....k......', '....kfk.....', '....kffk....', '...kffFk....', '..kffFFfk...', '..kfFFYFfk..', '.kfFFYYFfk..', '.kfFYWYFfk..', '.kfFYWYFfk..', '..kfFYFfk...', '...kkkkk....'),
    'lightning': ('......kkkkk.', '.....kYYYk..', '....kYYYk...', '....kFYk....', '...kYYYkkk..', '..kFYYYYYk..', '..kkkkYYk...', '....kYYk....', '...kFYk.....', '...kYk......', '..kFk.......', '..kk........'),
    'ability': ('.....kk.....', '.....kGk....', '....kGYk....', '....kYYk....', '.kkkYWWYkkk.', 'kGYYWWWWYYGk', '.kgGYWWYGgk.', '..kkGYYGkk..', '...kGYYGk...', '....kGGk....', '....kggk....', '.....kk.....'),
    'corruption': ('.....kk.....', '....kLPk....', '...kLPPk....', '...kPPPPk...', '..kLPPPPPk..', '.kLPPPPPPpk.', '.kPYkPPYkpk.', '.kPkkPPkkpk.', '.kPPPPPPppk.', '..kPpPpPpk..', '...kpkpkk...', '....k.k.....'),
    'creature': ('....kkkk....', '...kBBBBk...', 'k..kBkkBk..k', 'Bk.kBBBbk.kB', 'kBkkkbbkkkBk', '.kBBkkkkBBk.', '..kBBBBBBk..', '...kBBBbk...', '...kBBbbk...', '..kBbkkbbk..', '..kbk..kbk..', '..kk....kk..'),
    'seal': ('...kkkkkk...', '..kGYYGGGk..', '.kGkkkkkkGk.', 'kGkkkGGkkkGk', 'kYkkkGGkkkgk', 'kYkkGkkGkkgk', 'kGkkGkkGkkgk', 'kGkGGGGGGkgk', 'kGkkkkkkkkgk', '.kGkkkkkkgk.', '..kggggggk..', '...kkkkkk...'),
    'rule': ('.....kk.....', '.kkkkGGkkkk.', 'kGGGGYGGGggk', '.kGkkGgkkGk.', '.GkGkGgkGkG.', 'kGkGkGgkGkGk', 'GGGGGGgGGGGG', 'kgggkGgkgggk', '.kkk.Gg.kkk.', '...kkGgkk...', '..kGGGgggk..', '...kkkkkk...'),
    'place': ('.....kk.....', '....kERk....', '...kERRrk...', '..kERRRRrkk.', '.kERRRRRrTtk', '..kBBBBbkTtk', '..kBokBbkTtk', '..kBokBbkokk', '.kTTTTTTTTtk', '..kmMMMMmkk.', '...kmMMmk...', '....kkkk....'),
}

HAND = {
    'hunger_sated': ('................', '......kkkkk.....', '....kkNNNNNkk...', '...kNNHHNNNMMk..', '..kNHHNNNNNMMk..', '..kNHNNNNNMMMmk.', '..kNNNNNNNMMMmk.', '..kNNNNNNMMMMmk.', '..kMNNNNMMMMmmk.', '...kMMMMMMMmmk..', '...kkMMMMmmmk...', '..kBbkmmmmkk....', '.kBWBbkkkk......', 'kBWBBbk.........', 'kbBkbk..........', '.kk.k...........'),
    'hunger_hungry': ('................', '......kkkk......', '....kkNNNkk.....', '...kNNHHNNk.k...', '..kNHHNNNNNkk...', '..kNHNNNNkkk....', '..kNNNNNk.......', '..kNNNNNNk..kk..', '..kMNNNNMMkkMmk.', '...kMMMMMMMmmk..', '...kkMMMMmmmk...', '..kBbkmmmmkk....', '.kBWBbkkkk......', 'kBWBBbk.........', 'kbBkbk..........', '.kk.k...........'),
    'hunger_ravenous': ('..rrrrrrrrrrr...', '.rRkkkkkkkkkRrr.', 'rRkWkWkkWkWkkRrr', 'rkWWkWWkWWkWWkRr', 'rkBBkBBkBBkBBkRr', 'rkkbkkbkkbkkbkRr', 'rkkkkkkkkkkkkkRr', 'rkkFFkkkkkFFkkRr', 'rkkkFFkkkFFkkkRr', 'rkkkkkkkkkkkkkRr', 'rkkbkkbkkbkkbkRr', 'rkBBkBBkBBkBBkRr', 'rRkWkWWkWWkWkRRr', 'rRRkkWkkkWkkRRr.', '.rrRRkkkkkRRrr..', '...rrrrrrrrr....'),
    'hunger_starving': ('................', '...........kk...', '..........kSSkk.', '..........kSBBSk', '.........kkBBBSk', '........kBBBBSk.', '.......kBkBSkk..', '......kkBkSk....', '.....kBkkSk.....', '....kBBSkk......', '..kkBBSk........', '.kSBBBk.........', '.kSBBBSk........', '..kkSBSk........', '....kSk.........', '.....k..........'),
    'appetite': ('.kk.k.k....kkk..', 'kSkkSkSk..kWSSk.', 'kSkkSkSk..kWSSk.', 'kSkkSkSk..kWSSk.', 'kSkkSkSk..kWSSk.', 'kSSSSSSk..kWSSk.', '.kSSSSk...kWSSk.', '..kkSk....kWSSk.', '...kSk....kkkkk.', '...kOk.....kHk..', '...kOk.....kOk..', '...kOk.....kOk..', '..kHOok...kHOok.', '..kOOok...kOOok.', '..kOook...kOook.', '...kkk.....kkk..'),
    'head': ('................', '....kkkkkk......', '..kkEEEERRkk....', '.kEERRRRRRRRkk..', 'kERRRFFRRRRRRRk.', 'kERRkFkRRRRRrkRk', 'kRRRRkRRRRRRRRRk', 'kRRRRRRRkkkkWkWk', 'kRRRRRkkddddWkk.', 'kRRRRkdddkWkk...', 'kRRRRkdkWkWWk...', 'krRRRRkkkkkkkk..', '.krRRRRRRRRRRRk.', '.krrRRRRRRrrrk..', '..krrrrkkkkkk...', '...kkkk.........'),
    'head_own': ('................', '....kkkkkkkk....', '...kYHHHHHNNk...', '..kYHHHHHHNNNk..', '..kHHHHHHHNNNk..', '..kHHHHHHHNNNk..', '..kHHHHHHHNNNk..', '..kHkkkkkkkkNk..', '..kHkWBWBWBkNk..', '..kNkddddddkMk..', '..kNkddrrddkMk..', '..kNNkBbBbkMMk..', '...kNNkkkkMMk...', '....kNNNMMMk....', '.....kNNMMk.....', '......kkkk......'),
    'head_fallen': ('................', '....kkkkkk......', '..kkBBSSSSkk....', '.kBSSSSSSSSSkk..', 'kBSkSkSSSSSSSsk.', 'kSSSkSSSSSSsksk.', 'kSSkSkSSSSSSSssk', 'kSSSSSSSkkkkWkWk', 'kSSSSSkkddddWkk.', 'kSSSSkdddkWkk...', 'kSSSSkdkWkWWk...', 'ksSSSSkkkkkkkk..', '.ksSSSSSSSsssxk.', '.kxsSSSSssxxxk..', '..kxxxskkkkkk...', '...kkkk.........'),
}


def _bubble():
    """A bubble of the Stomach, 16 x 16: near-black, with a thin skin of every colour."""
    new = lambda: Ink(16)
    disc, ring = (new().dot(8, 8, 7.9).mask > .5).astype(float), None
    inner = (new().dot(8, 8, 6.8).mask > .5).astype(float)
    ring = disc - np.minimum(disc, inner)
    return stack(flat(disc, VOID), oil(ring, 8, 3.4, 1.0), flat(inner, '2A1420'))


def morsel(kind):
    art = grid(MORSELS[kind], C)
    out = _bubble()
    out.alpha_composite(art, ((16 - art.size[0] + 1) // 2, (16 - art.size[1] + 1) // 2))
    return out


# ------------------------------------------------------------------ everything

def pictures():
    """Every picture by its file name, without .png."""
    out = {name: draw() for name, draw in PICTURE.items()}
    for kind in MORSELS:
        out['morsel_' + kind] = morsel(kind)
    for name, rows in HAND.items():
        out[name] = grid(rows, C)
    return out


def main(assets, sheets=None):
    all_ = pictures()
    folder = os.path.join(assets, 'textures/gui/tail_devourer')
    os.makedirs(folder, exist_ok=True)
    for name, image in all_.items():
        image.save(os.path.join(folder, name + '.png'))
    if sheets:
        from generate import wall
        pick = lambda *starts: [(n, i) for n, i in all_.items() if n.startswith(starts)]
        wall(pick('taste_'), 5, 8).save(os.path.join(sheets, 'tastes.png'))
        wall(pick('rule_', 'concept_', 'spice_'), 5, 8).save(os.path.join(sheets, 'rules_concepts_spices.png'))
        wall(pick('dish_'), 6, 6).save(os.path.join(sheets, 'dishes.png'))
        wall([(n, i) for n, i in all_.items() if i.size[0] == 16], 9, 8).save(os.path.join(sheets, 'counters.png'))
    return all_


if __name__ == '__main__':
    print(len(main(*sys.argv[1:3])), 'files')
