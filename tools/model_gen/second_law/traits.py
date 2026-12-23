"""What a Strain can be made of, and the other small pictures of the Second Law pathway's menus.

python3 tools/model_gen/second_law/traits.py src/main/resources/assets/circle_of_inevitability [preview.png]

  textures/gui/second_law/trait_[id].png    32x32, one per Trait (Trait.icon()). A symptom and a way to travel stand free;
                                            a sample taken from a mob lies in a petri dish, one from a Pathway stands in a
                                            corked vial, on a ground of its source's colour
  textures/gui/second_law/*.png             32x32: sample_empty (not found yet), rot, sudden_onset, spares_harmless, name

To add one: a function under @trait, @dish(GROUND) or @vial(GROUND) named as the trait's id, or @plain named as the file. In
a dish there is room for 11 x 11 units round (8, 8), in a vial for 9 x 8 round (8, 10).
"""
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from art import *  # noqa: E402,F403
from art import alpha, arrow, around, bent_arrow, bolt, chevron, clock, crescent, figure, germ, hand, heart, limbs, over, sheet, skull, star, turned, under, zed  # noqa: E402

PICTURES = {}


def _add(prefix, dress):
    def add(fn):
        def draw():
            return dress(stack(*fn(lambda: Ink(32))))
        PICTURES[prefix + fn.__name__] = draw
        return fn
    return add


def _free(art):
    return stack(under(alpha(art)), art)


trait, plain = _add('trait_', _free), _add('', _free)


def new():
    return Ink(32)


# ------------------------------------------------------------------ the glass

def _shade(mask, ground, middle):
    """ground: (its middle, its edge); a soft light in the middle."""
    y, x = (np.mgrid[0:32, 0:32] + .5) / 2
    d = np.hypot(x - middle[0], y - middle[1]) / 7
    return picture(ramp(d, *ground), mask)


def in_dish(ground, art):
    rim, gel = new().oval(8, 8, 7.35), new().oval(8, 8, 6.4)
    edge_ = new().oval(8, 8, 6.85, width=1.05)
    shine = new().arc(8, 8, 5.7, 5.7, 196, 246, .6).arc(8, 8, 5.7, 5.7, 254, 262, .6)
    return stack(under(rim.mask), _shade(gel.mask, ground, (8, 8)), under(np.minimum(alpha(art), gel.mask), .9), art, flat(shine.mask, WHITE, .7), lit(edge_.mask, *GLASS))


def in_vial(ground, art, full=True):
    body = new().blob([(4.6, 4.9), (11.4, 4.9), (13.6, 6.4), (13.9, 9.8), (13.6, 13.6), (11.6, 15.2), (4.4, 15.2), (2.4, 13.6), (2.1, 9.8), (2.4, 6.4)])
    inside = new().blob([(5.0, 5.9), (11.0, 5.9), (12.6, 7.0), (12.9, 9.8), (12.6, 13.0), (11.1, 14.2), (4.9, 14.2), (3.4, 13.0), (3.1, 9.8), (3.4, 7.0)])
    neck = new().poly([(5.1, 3.1), (10.9, 3.1), (10.9, 5.6), (5.1, 5.6)])
    lip = new().line([(4.9, 3.5), (11.1, 3.5)], 1.05)
    cork = new().poly([(5.7, .7), (10.3, .7), (9.9, 3.4), (6.1, 3.4)])
    shine = new().line([(4.1, 7.2), (4.1, 11.2)], .7).dot(4.2, 12.7, .35).dot(5.6, 5.0, .4)
    whole = np.maximum(np.maximum(body.mask, neck.mask), np.maximum(lip.mask, cork.mask))
    return stack(under(whole), lit(cork.mask, *WOOD), lit(body.mask, *GLASS), flat(neck.mask, 'A6C2C4'), _shade(inside.mask, ground, (8, 10)),
                 under(np.minimum(alpha(art), body.mask), .9), art, flat(shine.mask, WHITE, .75), lit(lip.mask, *GLASS))


def dish(*ground):
    return _add('trait_', lambda art: in_dish(ground, art))


def vial(*ground):
    return _add('trait_', lambda art: in_vial(ground, art))


# ------------------------------------------------------------------ symptoms

def _face(new, colors=SICKLY):
    return lit(new().blob([(8, 1.6), (12.2, 2.9), (13.9, 6.8), (13.0, 11.2), (10.4, 14.2), (5.6, 14.2), (3.0, 11.2), (2.1, 6.8), (3.8, 2.9)]).mask, *colors, r=2.0)


@trait
def fever(new):
    """A thermometer that has run to the top."""
    tube = new().line([(11.6, 2.6), (5.0, 10.8)], 3.3)
    bulb = new().dot(4.4, 11.6, 2.9)
    inner = new().line([(11.4, 2.9), (5.0, 10.8)], 1.4).dot(4.4, 11.6, 1.9)
    marks = new()
    for t in (.12, .3, .48, .66):
        marks.line([(11.6 - 6.6 * t + 1.0, 2.6 + 8.2 * t + .8), (11.6 - 6.6 * t + .3, 2.6 + 8.2 * t + .25)], .45)
    heat = new().curve([(12.0, 8.0), (13.2, 9.3), (12.0, 10.6), (13.2, 12.0)], .95).curve([(9.2, 10.8), (10.4, 12.0), (9.2, 13.2), (10.2, 14.4)], .95)
    return over(lit(np.maximum(tube.mask, bulb.mask), *GLASS)), lit(inner.mask, *RED), flat(marks.mask, '4A5A60'), flat(new().dot(3.8, 11.0, .55).mask, 'FFD8C8'), lit(heat.mask, *FLAME)


@trait
def sores(new):
    """A face covered in them."""
    eyes = new().dot(5.8, 7.0, .8).dot(10.4, 7.0, .8)
    mouth = new().curve([(6.0, 11.7), (8.0, 10.9), (10.2, 11.7)], .7)
    rims, tips = new(), new()
    for x, y, r in ((4.6, 10.0, 1.4), (10.8, 3.9, 1.5), (6.4, 3.8, 1.05), (12.0, 9.6, 1.2), (8.1, 8.9, .95), (3.6, 5.6, .8)):
        rims.dot(x, y, r)
        tips.dot(x - .1, y - .1, r * .55)
    return _face(new), flat(eyes.mask, NIGHT), flat(mouth.mask, '5A3A2A'), lit(rims.mask, *RED), flat(tips.mask, 'F4F08A')


@trait
def cough(new):
    """A bark of a cough, and what comes with it."""
    face = new().blob([(1.0, 2.4), (4.4, 1.9), (6.4, 3.4), (6.6, 5.2), (8.2, 7.2), (6.9, 7.9), (6.9, 8.8), (4.6, 9.8), (6.6, 11.4), (6.2, 12.8), (4.4, 13.8), (1.0, 14.4)])
    gape = new().poly([(7.4, 8.3), (3.6, 9.8), (6.8, 11.5)])
    eye = new().line([(4.0, 5.4), (5.7, 6.1)], .7).line([(5.7, 6.1), (4.2, 6.6)], .5)
    lines = new().line([(9.0, 7.6), (11.4, 5.0)], 1.0).line([(9.2, 9.9), (12.0, 9.9)], 1.0).line([(9.0, 12.2), (11.4, 14.6)], 1.0)
    motes = new().dot(13.2, 3.2, 1.25).dot(14.3, 9.9, 1.35).dot(13.4, 13.6, .7).dot(13.0, 6.9, .8).dot(11.9, 12.2, .55)
    return lit(face.mask, *SICKLY, r=1.5), flat(np.minimum(gape.mask, face.mask), '3A1410'), flat(eye.mask, NIGHT), lit(lines.mask, *RED), over(lit(motes.mask, *PUS))


@trait
def fatigue(new):
    """Sat down against nothing, head on its knees."""
    body = limbs(new(), [[(4.4, 6.6), (3.6, 9.8), (4.2, 12.8)]], 3.4)
    leg = limbs(new(), [[(4.4, 13.0), (9.2, 8.6), (10.6, 13.6), (12.8, 13.7)]], 2.2)
    arm = limbs(new(), [[(4.8, 7.2), (8.0, 9.6), (11.4, 9.2)]], 1.7)
    head = new().dot(7.6, 5.9, 2.35)
    lids = new().line([(8.0, 6.4), (9.4, 6.9)], .6)
    sweat = new().drop(11.8, 2.6, .85).drop(13.6, 5.8, .6)
    return lit(body.mask, *SWOLLEN), over(lit(leg.mask, *SWOLLEN)), over(lit(head.mask, *SICKLY)), flat(lids.mask, NIGHT), over(lit(arm.mask, *SICKLY)), lit(sweat.mask, *WATER)


@trait
def delirium(new):
    """Eyes that go round."""
    curls = new()
    for x, way in ((5.1, 1), (10.9, -1)):
        curls.line([(x + way * (2.2 - 2.0 * t) * COS(TAU * 1.6 * t), 6.8 + (2.2 - 2.0 * t) * SIN(TAU * 1.6 * t)) for t in np.linspace(0, 1, 44)], .72)
    whites = new().dot(5.1, 6.8, 2.6).dot(10.9, 6.8, 2.6)
    mouth = new().curve([(4.8, 11.8), (6.0, 10.9), (7.2, 11.9), (8.6, 10.9), (9.8, 11.9), (11.2, 11.0)], .85)
    return _face(new, PUS), over(lit(whites.mask, *PAPER)), flat(curls.mask, '7A1E5A'), flat(mouth.mask, '30380C')


@trait
def laziness(new):
    """A sloth, hanging."""
    fur = ('5E5038', '8E7C58', 'BCA87C', 'E0D0A4')
    branch = new().curve([(.8, 3.0), (5, 2.4), (10, 3.2), (15.2, 2.4)], 1.7)
    body = new().blob([(3.0, 7.8), (6.4, 6.8), (11.4, 7.4), (13.8, 9.6), (12.4, 12.8), (8.0, 14.2), (4.0, 12.6), (2.2, 10.0)])
    arms = limbs(new(), [[(4.4, 9.4), (3.8, 5.6), (4.8, 2.2)], [(12.0, 9.4), (12.4, 5.8), (11.6, 2.4)]], 2.0)
    face = new().oval(6.0, 10.6, 2.75, 2.5)
    patch = new().line([(4.2, 10.1), (5.1, 10.4)], 1.25).line([(7.8, 10.1), (6.9, 10.4)], 1.25)
    smile = new().curve([(5.0, 11.8), (6.0, 12.3), (7.0, 11.8)], .5)
    claws = new().line([(4.2, 1.5), (4.1, 3.6)], .5).line([(5.4, 1.5), (5.3, 3.6)], .5).line([(11.1, 1.7), (11.0, 3.8)], .5).line([(12.3, 1.7), (12.2, 3.8)], .5)
    return lit(branch.mask, *WOOD), over(lit(body.mask, *fur, r=1.6)), over(lit(arms.mask, *fur)), flat(claws.mask, '2A2214'), over(lit(face.mask, *PAPER)), flat(patch.mask, '4A3820'), flat(
        new().dot(6.0, 11.0, .5).mask, NIGHT), flat(smile.mask, '4A3820')


@trait
def obesity(new):
    """Mostly belly."""
    feet = new().oval(5.4, 14.2, 1.7, .95).oval(10.6, 14.2, 1.7, .95)
    arms = new().line([(3.0, 7.2), (1.4, 9.6)], 2.0).line([(13.0, 7.2), (14.6, 9.6)], 2.0)
    head = new().oval(8, 3.4, 2.2, 2.1)
    belly = new().oval(8, 9.4, 5.9, 5.0)
    shirt = new().oval(8, 9.4, 5.9, 5.0).cut(new().poly([(0, 10.6), (16, 10.6), (16, 16), (0, 16)]).oval(8, 10.8, 4.6, 1.4))
    navel = new().dot(8, 12.2, .6)
    buttons = new().dot(8, 7.0, .45).dot(8, 8.8, .45)
    eyes = new().dot(7.1, 3.3, .4).dot(8.9, 3.3, .4)
    return lit(feet.mask, *WOOD), lit(arms.mask, *SICKLY), over(lit(belly.mask, *SICKLY, r=2.4)), lit(np.minimum(shirt.mask, belly.mask), *SWOLLEN, r=1.8), flat(navel.mask, '8A7A54'), flat(buttons.mask, 'F4ECC8'), over(
        lit(head.mask, *SICKLY)), flat(eyes.mask, NIGHT)


@trait
def degeneracy(new):
    """A hand comes down on whatever shines."""
    sleeve = new().poly([(4.8, .4), (11.2, .4), (10.8, 2.8), (5.2, 2.8)])
    palm = new().line([(8, 2.4), (8, 4.6)], 3.6).blob([(4.8, 4.4), (8, 3.4), (11.2, 4.4), (11.4, 6.6), (8, 7.4), (4.6, 6.6)])
    fingers = [limbs(new(), [pts], 1.75) for pts in ([(5.0, 5.4), (2.5, 7.6), (2.9, 11.4)], [(11.0, 5.4), (13.5, 7.6), (13.1, 11.4)], [(6.8, 6.4), (5.8, 8.2), (5.9, 10.4)], [(9.2, 6.4), (10.2, 8.2), (10.1, 10.4)])]
    gem = new().poly([(8, 7.6), (11.6, 9.6), (11.6, 12.8), (8, 15.2), (4.4, 12.8), (4.4, 9.6)])
    facet = new().poly([(8, 9.6), (9.8, 10.6), (9.8, 12.2), (8, 13.2), (6.2, 12.2), (6.2, 10.6)])
    sparks = star(star(new(), 14.0, 3.6, 1.8, .25), 1.9, 4.2, 1.3, .25)
    return (over(lit(gem.mask, '0E5A2E', '1E9A4E', '4EDC84', 'C8FFDC'), flat(facet.mask, '8CF4B0', .8)), over(lit(palm.mask, *SICKLY)), *[over(lit(f.mask, *SICKLY)) for f in fingers],
            lit(np.minimum(palm.mask, blur(palm.mask, .8)), *SICKLY), over(lit(sleeve.mask, *BRUISE)), flat(sparks.mask, 'FFFFFF'))


@trait
def necrosis(new):
    """The fingers have gone black."""
    h = hand(new(), 8.6, 9.8, 1.12, 0, -1, 1.0, 1.1)
    y = np.linspace(0, 16, 32)[:, None] + soft_noise(32, 32, 4, 3) * 3.4
    dead = np.minimum(h.mask, np.clip((8.6 - y) * 1.2, 0, 1))
    edge_ = np.minimum(h.mask, np.clip((10.2 - y) * 1.2, 0, 1))
    cracks = new().line([(8.4, 9.4), (8.8, 11.0), (8.0, 12.4)], .5).line([(6.4, 9.4), (7.0, 10.8)], .5)
    return lit(h.mask, *SICKLY, r=1.3), flat(edge_, '7A5A3A', .75), lit(dead, '120E16', '221C2A', '3E3650', '6E6488', r=1.3), flat(cracks.mask, '3A2A20')


@trait
def tumours(new):
    """Growth upon growth."""
    lumps = ((8.2, 9.6, 4.6), (4.2, 6.6, 2.7), (11.8, 5.8, 3.0), (4.0, 12.0, 2.3), (12.6, 11.8, 2.4), (7.6, 3.6, 2.0))
    layers = []
    for x, y, r in reversed(lumps):
        layers.append(over(lit(new().dot(x, y, r).mask, '5A2C44', '8E4C64', 'C07E8C', 'F0BCB4', r=r * .55)))
    veins = new().curve([(5.6, 11.8), (7.4, 10.4), (8.0, 7.6), (9.8, 6.6)], .45).curve([(7.6, 10.2), (9.6, 10.8), (11.0, 12.6)], .45)
    glowing = new().dot(9.0, 9.2, 1.05).dot(11.9, 5.4, .75).dot(4.1, 6.3, .7)
    return (*layers, flat(veins.mask, '5A1E38', .85), flat(glowing.mask, 'EEF59A'))


@trait
def brittle_blood(new):
    """Blood that breaks like glass."""
    d = new().blob([(8, .8), (10.6, 5.0), (13.2, 9.6), (11.6, 13.8), (8, 15.2), (4.4, 13.8), (2.8, 9.6), (5.4, 5.0)])
    gap = new().poly([(8.8, 8.6), (11.6, 5.2), (16, 6.0), (16, 10.6), (11.4, 9.8)])
    d.cut(gap)
    cracks = new().line([(9.0, 8.8), (6.8, 7.2), (6.2, 4.6)], .6).line([(9.0, 8.8), (7.2, 11.2), (7.8, 14.6)], .6).line([(7.2, 11.2), (4.0, 11.4)], .55).line([(6.8, 7.2), (4.4, 8.0)], .5)
    shards = new().poly([(12.6, 5.6), (14.8, 6.2), (13.2, 8.6)]).poly([(12.8, 3.0), (14.2, 3.6), (12.8, 4.6)]).poly([(14.0, 9.6), (15.4, 10.6), (13.8, 11.0)])
    return lit(d.mask, *RED, r=1.8), flat(np.minimum(cracks.mask, d.mask), 'FFD0C4'), lit(shards.mask, *RED), flat(new().oval(5.6, 9.8, .7, 1.0).mask, 'FFE4DC', .9)


@trait
def failing_mind(new):
    """A brain with a piece gone."""
    b = new().blob([(3.0, 4.6), (5.6, 2.6), (8.4, 2.4), (11.6, 3.0), (13.8, 5.6), (14.4, 8.6), (12.6, 11.0), (9.6, 11.6), (5.6, 11.8), (2.8, 10.6), (1.6, 7.6)])
    b.poly([(9.0, 10.8), (11.8, 10.6), (11.2, 14.0), (9.4, 14.0)])
    folds = new().curve([(3.4, 8.4), (5.0, 6.8), (4.4, 5.0)], .65).curve([(5.4, 11.2), (6.4, 9.2), (5.4, 8.6)], .65).curve([(6.4, 3.4), (7.4, 5.4), (6.6, 7.2), (8.2, 8.2)], .65).curve([(8.6, 11.0), (9.4, 9.8), (12.4, 9.6)], .65)
    b.cut(new().poly([(9.6, 0), (9.2, 3.8), (11.0, 5.0), (10.0, 7.6), (12.4, 7.2), (13.4, 8.6), (16, 8), (16, 0)]))
    piece = new().blob([(12.2, .9), (14.6, 1.8), (15.2, 4.4), (13.8, 5.6), (13.0, 3.8), (11.8, 3.0)])
    return lit(b.mask, '8A5260', 'BC7E88', 'E4B0AC', 'FFDCD0', r=1.6), flat(np.minimum(folds.mask, b.mask), '74404E'), lit(piece.mask, *ASH)


@trait
def short_course(new):
    """A watch that races."""
    knob = new().line([(9.6, 1.0), (9.6, 3.0)], 1.5).line([(8.2, .9), (11.0, .9)], 1.1).line([(13.0, 3.0), (14.0, 4.0)], 1.2)
    speed = new().line([(.8, 6.0), (3.6, 6.0)], 1.1).line([(.4, 9.0), (2.8, 9.0)], 1.1).line([(.8, 12.0), (3.6, 12.0)], 1.1)
    wedge = new().poly([(9.6, 9.0)] + [around(9.6, 9.0, 4.4, a) for a in range(-90, 91, 10)])
    return lit(knob.mask, *IRON), lit(speed.mask, *RED), clock(new, 9.6, 9.0, 5.4, PUS, 'F2EED2', ticks=False, hands=()), flat(wedge.mask, 'D4574A'), flat(
        new().line([(9.6, 9.0), (9.6, 5.0)], .85).line([(9.6, 9.0), (9.6, 12.4)], .85).mask, NIGHT)


@trait
def senescence(new):
    """A very old face."""
    beard = new().blob([(3.2, 9.0), (8, 9.8), (12.8, 9.0), (12.4, 12.6), (8.6, 15.6), (7.4, 15.6), (3.6, 12.6)])
    face = new().blob([(8, 1.0), (11.6, 2.2), (13.0, 5.6), (12.2, 9.6), (8, 11.2), (3.8, 9.6), (3.0, 5.6), (4.4, 2.2)])
    hair = new().line([(2.8, 4.2), (2.6, 8.4)], 1.7).line([(13.2, 4.2), (13.4, 8.4)], 1.7)
    brows = new().line([(4.6, 5.9), (6.9, 5.6)], 1.2).line([(11.4, 5.9), (9.1, 5.6)], 1.2)
    eyes = new().line([(5.2, 7.2), (6.6, 7.2)], .7).line([(9.4, 7.2), (10.8, 7.2)], .7)
    wrinkles = new().line([(5.6, 2.9), (10.4, 2.9)], .4).line([(5.2, 4.2), (10.8, 4.2)], .4)
    nose = new().oval(8, 8.3, .95, 1.1)
    tache = new().curve([(4.6, 11.0), (6.4, 9.8), (8, 10.4), (9.6, 9.8), (11.4, 11.0)], 1.1)
    white = ('9A978C', 'D0CCC0', 'F4F2EA', 'FFFFFF')
    return lit(hair.mask, *white), lit(face.mask, *SICKLY, r=1.7), flat(wrinkles.mask, '8A7A54'), flat(eyes.mask, NIGHT), over(lit(beard.mask, *white, r=1.4)), lit(nose.mask, 'A88C6A', 'CFA884', 'F0D0AC'), over(
        lit(tache.mask, *white)), lit(brows.mask, *white)


# ------------------------------------------------------------------ ways to travel

@trait
def contact(new):
    """One finger touches another."""
    def pointing(ink, x, y, way):
        at = lambda pts: [(x + a * way, y + b * way) for a, b in pts]
        ink.line(at([(0, 0), (-4.4, -.2)]), 1.7)
        ink.blob(at([(-3.4, -1.3), (-7.4, -1.8), (-7.6, 2.8), (-4.6, 3.0), (-3.4, 1.6)]))
        return ink.line(at([(-3.6, -1.2), (-2.2, -2.5)]), 1.3)
    a, b = pointing(new(), 7.0, 9.6, 1), pointing(new(), 9.0, 8.2, -1)
    folds = new().line([(3.6, 10.6), (2.0, 10.6)], .5).line([(3.8, 11.9), (2.2, 11.9)], .5).line([(12.4, 7.2), (14.0, 7.2)], .5).line([(12.2, 5.9), (13.8, 5.9)], .5)
    spark = new()
    for d in (-90, -40, -140, 90, 40, 140):
        spark.line([around(8, 8.9, 3.0, d), around(8, 8.9, 5.0, d)], .85)
    return lit(spark.mask, *PUS), lit(a.mask, *PUS, r=1.2), lit(b.mask, *PAPER, r=1.2), flat(folds.mask, '5A5A30', .6)


@trait
def air(new):
    """The wind carries it."""
    w = new().curve([(1.2, 6.2), (6.0, 6.0), (10.6, 6.2), (12.6, 4.2), (10.8, 2.2), (9.0, 3.6)], 1.35)
    w.curve([(1.0, 9.2), (7.0, 9.0), (12.4, 9.2), (15.0, 7.8), (13.8, 5.6)], 1.35).curve([(2.8, 12.2), (7.2, 11.8), (10.4, 12.2), (11.2, 14.0), (9.0, 14.8)], 1.3)
    motes = new().dot(4.0, 3.2, 1.25).dot(13.4, 12.2, 1.25).dot(5.0, 14.4, .85).dot(1.8, 11.0, .7).dot(6.6, 1.8, .65).dot(14.6, 2.2, .75)
    return lit(w.mask, 'A8BCC0', 'D4E2E4', 'F6FCFC', 'FFFFFF'), over(lit(motes.mask, *PUS))


@trait
def water(new):
    """It drifts in the river."""
    def wave(y, colors):
        return over(lit(new().curve([(.6, y + .4), (3.0, y - .9), (5.6, y + .4), (8.2, y + 1.0), (10.8, y - .3), (13.2, y - .9), (15.4, y + .3)], 1.75).mask, *colors))
    blue = ('2E6474', '5C98A8', '93C4D0', 'E8FAFF')
    return germ(8.2, 5.4, 2.6, 8, reach=1.6, knob=.7), wave(8.9, WATER), wave(11.6, blue), wave(14.2, blue)


@trait
def blood(new):
    """It rides in a drop."""
    d = new().blob([(8, .7), (10.8, 5.0), (13.4, 9.6), (11.8, 13.8), (8, 15.3), (4.2, 13.8), (2.6, 9.6), (5.2, 5.0)])
    return lit(d.mask, *RED, r=1.8), germ(8.1, 10.1, 1.95, 8, reach=1.65, knob=.55), flat(new().oval(5.7, 6.9, .6, 1.0).mask, 'FFE4DC', .9)


@trait
def tainted_goods(new):
    """A chest nobody should open."""
    base = new().poly([(1.8, 7.8), (14.2, 7.8), (14.2, 14.2), (1.8, 14.2)])
    lid = new().poly([(1.2, 5.6), (2.4, 2.2), (13.6, 2.2), (14.8, 5.6)])
    gap = new().poly([(1.8, 5.4), (14.2, 5.4), (14.2, 8.0), (1.8, 8.0)])
    planks = new().line([(2.2, 11.0), (13.8, 11.0)], .45).line([(2.4, 4.0), (13.6, 4.0)], .4)
    slime = new().line([(2.6, 7.2), (13.4, 7.2)], 1.7)
    for x, y in ((4.0, 11.4), (6.0, 9.0), (10.4, 9.4), (12.4, 12.4)):
        slime.line([(x, 7.2), (x, y)], 1.5).dot(x, y, .95)
    lock = new().poly([(7.1, 6.8), (9.1, 6.8), (9.1, 9.4), (7.1, 9.4)])
    fumes = new().dot(4.4, 1.0, .5).dot(8.2, .7, .55).dot(11.8, 1.0, .5)
    return lit(base.mask, *WOOD, r=1.3), flat(gap.mask, '1C1208'), lit(lid.mask, *WOOD, r=1.3), flat(planks.mask, '3E2614'), over(lit(slime.mask, *PUS)), over(lit(lock.mask, *IRON)), flat(fumes.mask, 'B7C23A')


@trait
def vermin(new):
    """A silverfish that has come to find you."""
    sp = [(13.0, 3.6), (10.6, 5.0), (8.6, 7.0), (6.6, 9.2), (4.4, 11.0), (2.2, 12.6)]
    body = new()
    for (x, y), r in zip(sp, (1.9, 2.55, 2.65, 2.3, 1.7, 1.0)):
        body.oval(x, y, r)
    seams = new()
    for (x, y), r in zip(((11.9, 4.3), (9.6, 6.0), (7.6, 8.1), (5.6, 10.1), (3.4, 11.8)), (1.9, 2.4, 2.4, 1.9, 1.2)):
        seams.line([(x - r * .72, y - r * .72), (x + r * .72, y + r * .72)], .6)
    legs = new()
    for x, y, r in ((10.6, 5.0, 2.2), (8.6, 7.0, 2.4), (6.6, 9.2, 2.1)):
        legs.line([(x - r * .6, y - r * .6), (x - r * 1.15, y - r * 1.4)], .75).line([(x + r * .6, y + r * .6), (x + r * 1.4, y + r * 1.15)], .75)
    tail = new().line([(2.6, 12.4), (.8, 15.0)], .6).line([(2.4, 12.4), (.6, 12.6)], .55).line([(2.8, 12.8), (3.0, 15.2)], .55)
    feelers = new().curve([(13.4, 2.4), (13.0, 1.0), (11.4, .6)], .55).curve([(14.4, 3.4), (15.4, 4.4), (15.2, 6.0)], .55)
    return flat(legs.mask, '6A7076'), flat(tail.mask, '8A929E'), flat(feelers.mask, '8A929E'), lit(body.mask, *IRON, r=1.5), flat(np.minimum(seams.mask, body.mask), '3A4048'), flat(new().dot(13.0, 2.9, .65).dot(14.0, 4.0, .65).mask, 'D8E83A')


# ------------------------------------------------------------------ samples from mobs

SCULK = ('0A3A44', '12707A', '2AC4CC', 'B8FFF6')


@dish('0C4A54', '041A20')
def deafness(new):
    """An ear, and sculk that has grown across it (Warden)."""
    ear = new().blob([(6.2, 3.2), (8.8, 2.6), (11.2, 3.8), (11.8, 6.6), (10.4, 9.0), (9.6, 11.2), (7.8, 13.2), (5.8, 12.6), (5.0, 10.4), (4.9, 6.0)])
    fold = new().curve([(6.4, 10.4), (6.4, 6.6), (7.4, 4.8), (9.4, 4.8), (10.0, 6.8), (8.6, 8.6), (8.2, 10.6), (7.2, 11.4)], .75)
    hole = new().oval(7.9, 7.4, .85, 1.1)
    slash = new().line([(2.9, 12.2), (13.1, 4.4)], 1.5)
    beads = new().dot(4.4, 11.0, .8).dot(8.2, 8.1, .9).dot(11.8, 5.4, .8)
    return lit(ear.mask, *SICKLY, r=1.4), flat(fold.mask, '8A6A44'), flat(hole.mask, '4A3420'), over(lit(slash.mask, *SCULK[:3])), flat(beads.mask, SCULK[3])


@dish('2A3A6E', '0A0E22')
def sleeplessness(new):
    """An eye that will not close, green as a Phantom's."""
    white = new().blob([(2.4, 8.4), (4.6, 5.6), (8, 4.4), (11.4, 5.6), (13.6, 8.4), (11.4, 11.0), (8, 12.0), (4.6, 11.0)])
    veins = new().line([(3.2, 8.4), (4.6, 7.6), (5.6, 8.0)], .4).line([(12.8, 8.4), (11.4, 9.2), (10.6, 8.6)], .4).line([(5.4, 10.6), (6.0, 9.6)], .4).line([(10.8, 6.2), (10.2, 7.0)], .4)
    lashes = new()
    for a in (-150, -120, -90, -60, -30):
        lashes.line([around(8, 8.6, 4.6 if abs(a + 90) < 40 else 5.0, a), around(8, 8.4, 6.0 if abs(a + 90) < 40 else 6.2, a)], .7)
    return flat(lashes.mask, 'A8B8E8'), lit(white.mask, *PAPER, r=1.4), flat(veins.mask, 'B83A30'), lit(new().dot(8, 8.2, 2.7).mask, '1E7A2E', '46C050', 'A8F478'), flat(new().dot(8, 8.2, 1.1).mask, NIGHT), flat(new().dot(7.1, 7.3, .55).mask, WHITE)


@dish('6E4A72', '1E1226')
def weightlessness(new):
    """A Shulker's shell, off the ground."""
    purple = ('5A3C62', '8E6494', 'BC94C0', 'ECCCEC')
    lid = new().poly([(4.0, 4.4), (4.6, 2.0), (11.4, 2.0), (12.0, 4.4)])
    base = new().poly([(4.0, 7.6), (12.0, 7.6), (11.6, 9.8), (4.4, 9.8)])
    inside = new().poly([(4.4, 4.2), (11.6, 4.2), (11.6, 7.8), (4.4, 7.8)])
    head = new().poly([(6.0, 4.9), (10.0, 4.9), (10.0, 7.6), (6.0, 7.6)])
    eyes = new().line([(7.0, 6.0), (7.0, 6.6)], .6).line([(9.0, 6.0), (9.0, 6.6)], .6)
    up = new().line([(5.6, 12.9), (8, 11.2), (10.4, 12.9)], 1.05)
    return flat(inside.mask, '1E1226'), lit(head.mask, 'B8A860', 'E8E098', 'FCF8CC'), flat(eyes.mask, NIGHT), lit(lid.mask, *purple), lit(base.mask, *purple), flat(up.mask, 'F8F0FC')


@dish('3A1E52', '0C0614')
def displacement(new):
    """A pearl that is here and also there (Enderman)."""
    pearl = ('0C3A36', '1E7264', '4EB89C', 'D0FFE8')
    ghost = new().oval(5.0, 5.2, 2.3, width=.7)
    solid = new().dot(10.4, 10.2, 2.9)
    trail = new().dot(6.9, 7.0, .55).dot(7.8, 7.8, .65)
    sparks = star(star(star(new(), 11.4, 4.4, 1.7, .28), 4.6, 11.0, 1.7, .28), 8.6, 3.2, .9, .3)
    return flat(ghost.mask, '7ED8C0', .9), flat(trail.mask, 'E07AFF'), flat(sparks.mask, 'E07AFF'), over(lit(solid.mask, *pearl, r=1.6), flat(new().oval(10.4, 10.2, .7, 1.7).mask, '062420'), flat(new().dot(9.3, 9.0, .55).mask, WHITE))


@dish('8A9A6A', '2C3624')
def black_blood(new):
    """A black drop with the Cave Spider's eyes and legs."""
    legs = new()
    for s in (-1, 1):
        for (x1, y1), (x2, y2) in (((3.6, 5.4), (5.2, 7.6)), ((4.4, 8.0), (5.6, 10.4)), ((3.8, 10.6), (4.4, 12.8))):
            legs.line([(8 + s * 1.6, 8.9), (8 + s * x1, y1), (8 + s * x2, y2)], .95)
    d = new().blob([(8, 2.2), (9.9, 5.4), (11.6, 8.8), (10.6, 12.0), (8, 13.0), (5.4, 12.0), (4.4, 8.8), (6.1, 5.4)])
    eyes = new().oval(6.6, 9.0, .85, .95).oval(9.4, 9.0, .85, .95).dot(6.2, 11.0, .4).dot(9.8, 11.0, .4)
    return lit(legs.mask, '0E1A1C', '1E363C', '4A7078'), lit(d.mask, '06090C', '10181E', '2A3E48', '8EB0B8', r=1.4), flat(eyes.mask, 'FF4030'), flat(new().oval(6.7, 6.2, .45, .8).mask, 'B8D4D8')


@dish('2A6E78', '081E28')
def lead_limbs(new):
    """A weight with a Guardian's eye and spines."""
    spines = new()
    for a in (-155, -125, -55, -25, 160, 20):
        spines.line([around(8, 8.6, 3.0, a), around(8, 8.6, 6.0, a)], lambda t: 1.3 - .95 * t)
    ring = new().oval(8, 4.4, 1.6, 1.5, .95)
    lump = new().poly([(5.4, 5.6), (10.6, 5.6), (12.0, 12.4), (4.0, 12.4)])
    eye = new().oval(8, 9.0, 2.0, 1.8)
    return lit(spines.mask, 'A84A1E', 'E07A34', 'FFB870'), lit(ring.mask, *IRON), over(lit(lump.mask, *IRON, r=1.6), lit(eye.mask, 'E0D8D0', 'FFFFFF'), flat(new().oval(8, 9.0, .95, 1.1).mask, 'C0402A'), flat(new().dot(8, 9.0, .45).mask, NIGHT))


# ------------------------------------------------------------------ samples from Pathways

@vial('6A4A10', '241604')
def photophobia(new):
    """A sun that cannot bear itself (Sun)."""
    rays = new()
    for i in range(10):
        a = 36 * i - 90
        rays.poly([around(8, 10.0, 3.0, a - 13), around(8, 10.0, 4.9, a), around(8, 10.0, 3.0, a + 13)])
    disc = new().dot(8, 10.0, 3.35)
    eyes = new().line([(5.9, 8.7), (7.2, 9.5), (5.9, 10.3)], .62).line([(10.1, 8.7), (8.8, 9.5), (10.1, 10.3)], .62)
    mouth = new().line([(7.1, 11.7), (8.9, 11.7)], .6)
    return lit(rays.mask, *FLAME), over(lit(disc.mask, 'F0A828', 'FCD850', 'FFF4B0', 'FFFFFF', r=1.6), flat(np.maximum(eyes.mask, mouth.mask), '3A1804'))


@vial('2C2A62', '0A0A20')
def sleeping_sickness(new):
    """The moon in a bottle, asleep (Darkness)."""
    m = crescent(new, 7.4, 10.2, 3.7, .55, -.2)
    lid = new().arc(5.4, 10.4, .8, .7, 10, 170, .5)
    z = zed(zed(new(), 8.9, 7.4, 2.3, .75), 10.6, 11.2, 1.3, .6)
    return lit(m.mask, 'A8A8D8', 'DCDCF8', 'FFFFFF', r=1.2), flat(lid.mask, '2C2A62'), flat(z.mask, 'F4E8A0')


@vial('4A140C', '180404')
def burning_blood(new):
    """A drop of blood on fire (Red Priest)."""
    flame = new().blob([(8, 5.6), (9.4, 7.4), (11.2, 6.8), (11.9, 10.6), (10.4, 13.4), (8, 14.0), (5.6, 13.4), (4.1, 10.6), (4.9, 7.4), (6.4, 8.2)])
    inner = new().blob([(8, 7.6), (10.2, 9.8), (10.0, 12.6), (8, 13.4), (6.0, 12.6), (5.8, 9.8)])
    d = new().drop(8, 8.0, 1.35)
    return lit(flame.mask, 'C83A10', 'F07A20', 'FFB040'), flat(inner.mask, 'FFE070'), over(lit(d.mask, *RED), flat(new().dot(7.4, 11.2, .4).mask, 'FFD8C8'))


@vial('5E2450', '1C0818')
def relapse(new):
    """Round again it comes, in black flame (Demoness)."""
    ring = new().arc(8, 10.2, 3.5, 3.4, -30, 235, 1.15).poly(turned([(-1.9, 0), (1.9, 0), (0, -2.6)], *around(8, 10.2, 3.5, 238), 62))
    flame = new().blob([(8.1, 7.4), (9.6, 9.8), (9.4, 11.6), (8, 12.4), (6.6, 11.6), (6.5, 9.8), (7.4, 9.6)])
    return over(lit(ring.mask, 'A83A88', 'E070B8', 'FFB8E4', 'FFFFFF')), over(lit(flame.mask, '0C060E', '241428', '5A3A62'))


@vial('4E5E58', '141C1C')
def grave_call(new):
    """A hand of bone out of the ground (Death)."""
    bones = new()
    for x0, x1, y1 in ((6.6, 5.0, 8.0), (7.5, 7.0, 6.4), (8.5, 9.0, 6.4), (9.3, 10.8, 7.6)):
        bones.line([(x0, 10.2), (x1, y1)], .85).dot(x1, y1, .55)
    bones.line([(6.4, 11.0), (4.4, 10.2)], .85).dot(4.4, 10.1, .5)
    bones.blob([(6.2, 9.8), (9.8, 9.8), (9.4, 11.4), (6.6, 11.4)]).line([(8, 11.0), (8, 13.4)], 1.5)
    ground = new().blob([(3.2, 13.6), (4.4, 12.4), (6.2, 12.6), (8, 12.0), (10.0, 12.6), (11.6, 12.3), (12.8, 13.6), (11.2, 14.4), (4.8, 14.4)])
    return lit(bones.mask, *BONE), over(lit(ground.mask, '3A2814', '64482A', '967044'))


@vial('2E3E66', '0C1020')
def stolen_vigour(new):
    """Somebody's heart behind a monocle (Error)."""
    pane = new().dot(7.6, 9.8, 3.2)
    rim = new().oval(7.6, 9.8, 3.3, width=1.05)
    chain = new().line([(10.6, 11.4), (11.8, 12.4), (11.4, 13.8)], .65)
    h = heart(new(), 7.6, 10.0, .33)
    return flat(pane.mask, 'C8DCEC'), over(lit(h.mask, *RED)), flat(new().line([(5.6, 9.0), (6.8, 7.7)], .5).mask, WHITE), flat(chain.mask, 'E6C452'), over(lit(rim.mask, *SURE))


@vial('5A2A62', '1A0A20')
def puppet_limbs(new):
    """A doll on strings (Fool)."""
    bar = new().line([(4.4, 6.4), (11.6, 6.4)], .95)
    strings = new().line([(4.9, 6.4), (4.9, 9.6)], .35).line([(11.1, 6.4), (11.1, 9.0)], .35).line([(8, 6.4), (8, 8.0)], .35)
    doll = new().dot(8, 8.9, 1.3)
    limbs(doll, [[(8, 10.0), (8, 11.8)]], 1.7)
    limbs(doll, [[(7.6, 10.6), (6.2, 11.0), (4.9, 9.6)], [(8.4, 10.6), (9.8, 10.8), (11.1, 9.2)], [(7.7, 11.8), (6.8, 14.0)], [(8.3, 11.8), (9.8, 13.0), (9.4, 14.2)]], .95)
    joints = new().dot(7.5, 8.8, .32).dot(8.6, 8.8, .32)
    return flat(strings.mask, 'E8D8F0'), lit(bar.mask, *SURE), over(lit(doll.mask, 'A87848', 'D8AC78', 'F8E0B8', 'FFFFFF')), flat(joints.mask, NIGHT)


@vial('3E5A62', '101A20')
def ill_luck(new):
    """A wheel that lost a piece (Wheel of Fortune)."""
    wheel = new().oval(8, 10, 3.3, width=1.15).dot(8, 10, 1.0)
    for a in range(0, 180, 45):
        wheel.line([around(8, 10, 4.3, a), around(8, 10, 4.3, a + 180)], .65)
    wheel.cut(new().poly([(8.4, 9.6), (9.0, 4), (14, 4), (14, 8.6)]))
    piece = new().line(turned([(-1.6, .4), (0, -.8), (1.8, .8)], 11.0, 7.2, 40), .95)
    return over(lit(wheel.mask, 'A0A8B0', 'D8E0E6', 'FFFFFF')), over(lit(piece.mask, *RED)), flat(new().dot(8, 10, 1.0).mask, 'E6C452')


@vial('244A72', '081426')
def storm_in_the_lungs(new):
    """Two lungs and a bolt between them (Tyrant)."""
    lungs = new()
    for s in (-1, 1):
        lungs.blob([(8 + s * a, b) for a, b in ((.9, 8.6), (2.0, 7.4), (3.6, 8.6), (4.5, 11.4), (4.2, 13.6), (2.4, 13.2), (1.0, 12.4))])
    pipe = new().line([(8, 5.8), (8, 8.2)], 1.0).line([(8, 8.0), (6.2, 9.4)], .7).line([(8, 8.0), (9.8, 9.4)], .7)
    b = bolt(new(), 7.8, 7.0, .94)
    return lit(lungs.mask, '8A4A58', 'C07E88', 'F0B8B0', r=1.2), lit(pipe.mask, 'C8B8A8', 'F4ECE0'), over(lit(b.mask, 'F0C020', 'FFF060', 'FFFFE0'))


# ------------------------------------------------------------------ the rest

def sample_empty():
    """A vial with nothing in it yet."""
    q = new().curve([(6.1, 8.8), (6.6, 7.4), (8.2, 7.0), (9.8, 7.8), (9.7, 9.4), (8.2, 10.4), (8.0, 11.6)], 1.1).dot(8.0, 13.2, .72)
    whole = in_vial(('3E4648', '23292B'), flat(q.mask, '98A4A4'))
    a = np.asarray(whole).astype(float)
    grey = a[..., :3].mean(2, keepdims=True)
    return picture(grey * .82 + a[..., :3] * .1, a[..., 3] / 255)


PICTURES['sample_empty'] = sample_empty


@plain
def rot(new):
    """A heart that flakes away."""
    h = heart(new(), 8, 7.8, 1.16)
    x, y = np.meshgrid(np.linspace(0, 16, 32), np.linspace(0, 16, 32))
    n = soft_noise(32, 32, 3.2, 8)
    dead = np.clip((x * .8 + y * .6 - 9.4 + n * 3) * .9, 0, 1)
    gone = np.clip((x * .8 + y * .6 - 14.6 + n * 3.4) * 1.5, 0, 1)
    left = h.mask * (1 - gone)
    crack = new().line([(6.6, 3.6), (8.2, 6.2), (6.8, 8.4), (8.6, 10.8)], .65)
    flakes = new()
    for a, b, r in ((13.4, 10.2, .7), (14.6, 8.4, .5), (12.0, 12.4, .75), (14.0, 12.8, .55), (10.4, 14.4, .55), (12.6, 14.8, .45)):
        flakes.poly([around(a, b, r * 1.25, 90 * i + a * 40) for i in range(4)])
    return lit(left, *PUS, r=1.8), lit(np.minimum(left, dead), *RUST, r=1.8), flat(np.minimum(crack.mask, left), '1C1206'), lit(flakes.mask, *ASH)


@plain
def sudden_onset(new):
    """No waiting: the germ and the bolt."""
    b = bolt(new(), 11.0, 1.0, 1.62)
    return germ(6.0, 9.0, 3.4, 9, reach=1.5, knob=.8), over(lit(b.mask, *SURE))


@plain
def spares_harmless(new):
    """A hen behind a shield."""
    shield = new().blob([(8, .7), (11.4, 2.2), (14.6, 2.6), (14.4, 8.6), (11.8, 13.0), (8, 15.4), (4.2, 13.0), (1.6, 8.6), (1.4, 2.6), (4.6, 2.2)])
    inside = np.clip(blur(shield.mask, 1.2) * 3 - 1.9, 0, 1)
    body = new().blob([(6.0, 4.2), (7.6, 4.6), (8.2, 7.0), (10.0, 7.4), (12.4, 6.0), (12.4, 9.2), (10.4, 11.2), (7.4, 11.2), (5.4, 9.4), (4.9, 6.0)])
    wing = new().blob([(7.4, 8.4), (10.6, 8.2), (10.0, 10.0), (8.2, 10.2)])
    comb = new().dot(5.8, 3.9, .75).dot(6.9, 3.8, .75).dot(4.9, 7.2, .6)
    beak = new().poly([(5.0, 5.0), (3.2, 5.9), (5.0, 6.5)])
    legs = new().line([(7.8, 11.0), (7.8, 13.0), (6.9, 13.2)], .7).line([(9.6, 11.0), (9.6, 12.8), (8.9, 13.0)], .7)
    return lit(shield.mask, *PUS), flat(inside, '3E4C22'), lit(legs.mask, *FLAME), lit(comb.mask, *RED), lit(beak.mask, *FLAME), over(lit(body.mask, 'B8B4A8', 'E8E6DE', 'FFFFFF', r=1.4)), flat(wing.mask, 'C0BCB0'), flat(
        new().dot(6.2, 5.4, .5).mask, NIGHT)


@plain
def name(new):
    """A label, and the feather that writes on it."""
    at = lambda pts: turned(pts, 7.4, 10.6, -10)
    tag = new().poly(at([(-6.4, -2.9), (4.0, -2.9), (6.6, 0), (4.0, 2.9), (-6.4, 2.9)]))
    hole = new().dot(*at([(4.2, 0)])[0], .85)
    text = new().line(at([(-5.2, -1.2), (-1.4, -1.2)]), .7).curve(at([(-5.2, 1.4), (-4.2, .6), (-3.2, 1.6), (-2.2, .6), (-1.2, 1.4), (0, .9)]), .7)
    string = new().curve([(11.8, 9.8), (14.2, 10.8), (14.2, 13.2), (12.6, 14.8)], .8)
    vane = lambda pts: turned(pts, 7.3, 11.2, 34)
    feather = new().poly(vane([(-.3, -2.4), (-1.7, -3.6), (-1.0, -4.1), (-1.9, -5.4), (-1.2, -5.8), (-1.9, -7.4), (-.9, -9.6), (.6, -11.4), (1.6, -9.6), (1.8, -7.6), (1.1, -6.9), (1.7, -5.8), (1.0, -5.0), (1.4, -3.9), (.4, -2.4)]))
    shaft = new().line(vane([(0, 0), (.1, -10.4)]), .6)
    nib = new().line(vane([(0, .2), (0, -2.4)]), .8)
    return lit(tag.mask, *PAPER, r=1.4), flat(hole.mask, '3A2A1C'), flat(text.mask, '6A4A3A'), lit(string.mask, *RED), over(lit(feather.mask, *SWOLLEN)), flat(shaft.mask, 'F0F4FC'), over(flat(nib.mask, '3A2A1C'))


def main(assets, preview=None):
    folder = os.path.join(assets, 'textures/gui/second_law')
    os.makedirs(folder, exist_ok=True)
    out, drawn = [], []
    for file, draw in PICTURES.items():
        drawn.append(draw())
        out.append(os.path.join(folder, file + '.png'))
        drawn[-1].save(out[-1])
    if preview:
        sheet(drawn, preview, 32, names=[n.replace('trait_', '') for n in PICTURES])
    return out


if __name__ == '__main__':
    print(len(main(*sys.argv[1:3])), 'files')
