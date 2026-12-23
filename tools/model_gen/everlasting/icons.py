"""The wheel pictures of the Everlasting pathway, its HUD icon and its two counters.

python3 tools/model_gen/everlasting/icons.py src/main/resources/assets/circle_of_inevitability [preview.png]

  textures/gui/ability_menus/everlasting/*.png    32x32, one per wheel entry, seen out of an open mouth (gui_art.frame). What
                                                  belongs to a gate has a rim of its metal: word_ID a mouth that says it, song_ID
                                                  the gate's emblem on a stave, secret_ID its creature curled up in a heart;
                                                  persuade_ID and creed_ID are the choices inside those two entries
  textures/gui/everlasting/resonance.png, ravings.png    16x16, the counters next to the hotbar
  textures/gui/pathway_icons/everlasting.png      16x16, the Pathway's icon

To add one: a function under @wheel(GROUND) (or @wheel(GROUND, 'tin') for a rim of that metal) named as the entry's key;
new() gives an empty Ink in 16 x 16 units and the function returns the layers, the lowest first (over(...) gives a thing its own
dark line). Bigger pictures: pictures.py.
"""
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gui_art import *  # noqa: E402,F403
from gui_art import (ASH, BLOOD, GATE, GATES, HEART, LILAC, MARBLE, NIGHT, PAPER, ROBE, STEEL, VIOLET, VOICE, VOID, WHITE, WOOD, COS, SIN, TAU, Ink, Placed, alpha, around, arrow,  # noqa: E402
                     blur, bolt, both, bubble, cloud, emblem, eye, faded, figure, five, flat, frame, halo, glyph, hand, heart, inside, lips, lit, over, penrose, picture, profile, quest, ramp, rgb, sheet, smooth,
                     stack, star, stars, turned, under, wing)

from pictures import CHOICES  # noqa: E402

# each wheel's ground: (its middle, its edge)
LADDER, HEARING, SPEECH = ('3A3178', '0D0A20'), ('28406E', '0A1022'), ('5A2E6E', '170A20')
MUSIC, HEARTS, STONE, HIM = ('2A3A7A', '0A0E24'), ('43245E', '12081C'), ('4C5074', '10111E'), ('2C1C58', '050410')

WHEEL = {}


def add(name, ground, metal, fn):
    def draw():
        layers = fn(lambda: Ink(32))
        art = layers if isinstance(layers, Image.Image) else stack(*layers)
        return stack(frame(ground, GATE[metal] if metal else LILAC), under((alpha(art) > .93).astype(float)), art)
    WHEEL[name] = draw


def wheel(ground, metal=None):
    def take(fn):
        add(fn.__name__, ground, metal, fn)
        return fn
    return take


# ------------------------------------------------------------------ key 1, Initiation

@wheel(LADDER)
def midoros_worship(new):
    """One kneels at the foot of a ladder of light that goes up between the stars."""
    rail, rungs = new(), new()
    side = lambda y, s: 9.6 + s * (.75 + (y - 1.6) * .25)
    for s in (-1, 1):
        rail.line([(side(13.2, s), 13.2), (side(3.2, s), 3.2)], lambda t: 1.15 - .5 * t)
    for y in (12.0, 9.9, 8.1, 6.6, 5.3, 4.2):
        rungs.line([(side(y, -1), y), (side(y, 1), y)], .5 + (y - 3) * .05)
    top = star(new(), 9.6, 2.8, 2.1, .3)
    m = both(rail.mask, rungs.mask)
    who = new().dot(4.9, 6.2, 1.45).line([(4.4, 7.2), (4.2, 8.2)], 1.0).blob([(3.4, 8.2), (5.0, 8.2), (5.4, 9.6), (4.9, 11.2), (6.9, 11.6), (7.0, 13.3), (2.4, 13.3), (2.0, 12.0), (2.6, 9.8)]).line([(4.6, 8.9), (6.4, 9.0), (7.5, 7.6)], .95)
    sky = new().dot(5.4, 3.6, .4).dot(3.5, 4.9, .3).dot(6.6, 5.2, .3).dot(12.6, 4.6, .35).dot(13.2, 7.0, .3)
    return flat(sky.mask, 'E8DEFF'), halo(both(m, top.mask), 1.8, 'FFE9B0', .6), over(lit(m, *VOICE), lit(top.mask, *VOICE)), over(lit(who.mask, *LILAC, r=1.1))


@wheel(LADDER, 'lead')
def word_lead(new):
    """A mouth its own word drags down: a weight hangs from it."""
    chain = new().line([(8, 5.4), (8, 9.4)], .8)
    links = new().dot(8, 6.4, .75).dot(8, 8.0, .75)
    weight = new().poly([(6.0, 9.8), (10.0, 9.8), (11.9, 13.7), (4.1, 13.7)])
    ring = new().oval(8, 9.4, 1.15, 1.1, width=.7)
    band = new().line([(5.5, 11.8), (10.5, 11.8)], .5)
    return lips(new, 8, 4.7, 5.6, .85, 1.75, ('343C48', '66717F', '98A4B4', 'DCE4EE'), droop=1.1), over(lit(both(chain.mask, links.mask), *STEEL)), over(lit(ring.mask, *STEEL)), over(
        lit(weight.mask, '2E3640', '5C6775', '8E9AAB', 'DCE4EE', r=1.4), flat(band.mask, '262C36', .7))


@wheel(LADDER, 'tin')
def word_tin(new):
    """A kiss, and the heart it blows away."""
    h, small = heart(new(), 10.6, 5.0, .52), heart(new(), 5.3, 4.2, .27)
    gleam = new().dot(9.2, 3.9, .5)
    return lips(new, 7.6, 10.2, 5.0, .3, 2.35, GATE['tin']), halo(h.mask, 1.8, 'FFB0D0', .55), over(lit(h.mask, *BLOOD), flat(gleam.mask, 'FFE6EE')), over(lit(small.mask, *GATE['tin']))


@wheel(LADDER, 'bronze')
def word_bronze(new):
    """It shouts, and what comes out is thunder."""
    b = bolt(new(), 7.7, 5.9, 1.05)
    waves = new().arc(8, 5.6, 6.4, 7.6, 24, 50, .7).arc(8, 5.6, 6.4, 7.6, 130, 156, .7)
    return flat(waves.mask, 'FBE0A4', .9), lips(new, 8, 6.0, 5.5, 1.75, 1.75, GATE['bronze'], hole='1E0A04'), halo(b.mask, 1.6, 'FFE48A', .8), over(lit(b.mask, 'F0A820', 'FFD850', 'FFF6B8', 'FFFFFF'))


@wheel(LADDER, 'iron')
def word_iron(new):
    """A word with wings, quick as quicksilver."""
    drops = new().dot(7.0, 13.3, .8).dot(9.4, 13.5, .5).dot(5.3, 12.8, .45)
    return wing(new, 5.0, 8.4, -1, .86, GATE['iron'], -12), wing(new, 11.0, 8.4, 1, .86, GATE['iron'], -12), lips(new, 8, 9.6, 4.3, .35, 1.8, GATE['iron']), over(lit(drops.mask, *GATE['iron']))


@wheel(LADDER, 'mixed')
def word_mixed(new):
    """A blade between bared teeth."""
    blade = new().poly(turned([(-7.2, 0), (-5.4, -.95), (2.6, -.95), (2.6, .95), (-5.4, .95)], 7.9, 7.9, -24))
    gleam = new().line(turned([(-5.8, -.1), (2.2, -.1)], 7.9, 7.9, -24), .45)
    guard = new().line(turned([(2.9, -2.0), (2.9, 2.0)], 7.9, 7.9, -24), 1.05)
    grip = new().line(turned([(3.4, 0), (5.6, 0)], 7.9, 7.9, -24), 1.15)
    return lips(new, 8, 8.2, 5.4, 1.75, 1.75, GATE['mixed'], teeth='FFF2E0'), over(lit(blade.mask, *STEEL), flat(gleam.mask, 'FFFFFF', .9)), over(lit(grip.mask, *WOOD)), over(lit(guard.mask, *GATE['gold']))


@wheel(LADDER, 'silver')
def word_silver(new):
    """Hush."""
    finger = new().line([(8, 13.8), (8, 4.6)], 1.95)
    fist = new().blob([(6.3, 11.0), (10.2, 10.6), (11.4, 12.0), (10.8, 14.2), (6.0, 14.2), (5.6, 12.4)])
    nail = new().oval(8, 4.6, .55, .75)
    knuckles = new().line([(9.6, 11.4), (9.7, 13.6)], .4).line([(10.6, 11.8), (10.6, 13.4)], .35)
    moon = new().dot(12.0, 4.4, 1.5).cut(new().dot(12.75, 3.95, 1.25))
    return lips(new, 8, 7.8, 5.2, .3, 1.95, GATE['silver']), over(lit(both(finger.mask, fist.mask), 'A06A5A', 'D8A890', 'F6DCC8', 'FFFFFF', r=1.0), flat(knuckles.mask, 'A06A5A', .8), flat(nail.mask, 'FFF6F0')), over(lit(moon.mask, *GATE['silver']))


@wheel(LADDER, 'gold')
def word_gold(new):
    """The sun comes up in a mouth."""
    rays = new()
    for a, far in ((-90, 6.9), (-64, 6.1), (-116, 6.1), (-38, 7.0), (-142, 7.0)):
        rays.line([around(8, 9.6, 3.0, a), around(8, 9.6, far, a)], lambda t: 1.5 - 1.15 * t)
    sun = new().dot(8, 11.0, 2.7)
    mouth = lips(new, 8, 10.0, 5.7, 1.7, 1.55, ('6A2E08', 'B8641A', 'E89A38', 'FFD890'), hole='3A0E04')
    hole = new().poly(smooth([(3.6, 10), (5.6, 8.6), (8, 8.7), (10.4, 8.6), (12.4, 10)]) + smooth([(12.4, 10), (10.4, 11.5), (8, 11.8), (5.6, 11.5), (3.6, 10)]))
    return halo(rays.mask, 1.4, 'FFD860', .6), over(lit(rays.mask, 'E09A20', 'FFD450', 'FFF6C0')), mouth, inside(stack(halo(sun.mask, 1.4, 'FFC040', 1.0), lit(sun.mask, 'FFE070', 'FFF6C0', 'FFFFFF')), hole.mask)


@wheel(LADDER, 'formless')
def word_formless(new):
    """A mouth that is only its own edge. Behind it is a sky."""
    hole = new().poly(smooth([(2.4, 7.4), (4.6, 5.2), (6.7, 4.0), (8, 4.9), (9.3, 4.0), (11.4, 5.2), (13.6, 7.4)]) + smooth([(13.6, 7.4), (11.2, 11.0), (8, 12.3), (4.8, 11.0), (2.4, 7.4)]))
    v, u = np.mgrid[0:32, 0:32] / 31.
    deep = picture(ramp(np.hypot(u - .5, v - .5) * 2.7, '8A62E8', '34207A', '08060F'), hole.mask)
    sky = new().dot(5.4, 7.0, .4).dot(6.9, 9.6, .35).dot(10.8, 8.6, .4).dot(8.6, 6.4, .3).dot(5.0, 8.8, .25).dot(8.2, 11.2, .3)
    big = star(new(), 9.0, 8.0, 1.9, .25)
    rim = both(alpha(edge(hole.mask, WHITE)), hole.mask)
    return over(lit(rim, *GATE['formless']), deep), flat(sky.mask, 'FFFFFF'), halo(big.mask, 1.2, 'FFF1C9', .6), flat(big.mask, 'FFFDF0')


# ------------------------------------------------------------------ key 2, Commentary

@wheel(HEARING)
def read_the_heart(new):
    """A heart that lies open like a book."""
    h = heart(new(), 8, 8.2, 1.02)
    pages = new().poly([(8, 5.6), (5.6, 4.6), (3.3, 5.2), (3.3, 9.6), (5.6, 9.2), (8, 10.4), (10.4, 9.2), (12.7, 9.6), (12.7, 5.2), (10.4, 4.6)])
    return over(lit(h.mask, *BLOOD, r=1.6)), eye(new, 8, 7.7, 4.1, 2.3, GATE['iron'])


@wheel(HEARING)
def remark(new):
    """One short sentence with a point to it."""
    b = bubble(new(), 7.7, 6.6, 5.4, 4.0, ((-.2, .8), (.05, 1.95), (.42, .7)))
    mark = new().line([(7.7, 4.2), (7.7, 7.0)], lambda t: 1.9 - .7 * t).dot(7.7, 9.0, .9)
    return over(lit(b.mask, *VOICE, r=1.6), lit(mark.mask, *BLOOD))


@wheel(HEARING)
def praise(new):
    """Laurels round a star."""
    leaves, stem = new(), new()
    for s in (-1, 1):
        stem.arc(8, 7.6, 5.0, 5.2, 90, 90 + s * 142, .5)
        for i, a in enumerate((112, 138, 164, 190, 214)):
            a = a if s > 0 else 180 - a
            x, y = around(8, 7.6, 5.05, a)
            leaves.blob(turned([(0, -1.75), (.85, 0), (0, 1.6), (-.85, 0)], x, y, a + (34 if s > 0 else -34)))
    s5 = five(new(), 8, 7.7, 3.4)
    return flat(stem.mask, '5E8A5A'), over(lit(leaves.mask, '1E4A38', '3E8460', '7CC890', 'D8FFD0')), halo(s5.mask, 1.8, 'FFF1C9', .6), over(lit(s5.mask, *GATE['gold']))


@wheel(HEARING)
def critique(new):
    """The blow, taken apart and marked in red."""
    cut = lambda pts, at: new().poly(turned(pts, *at, 45))
    tip = cut([(0, -2.7), (1.05, -1.2), (1.05, 1.0), (-1.05, 1.0), (-1.05, -1.2)], (11.6, 4.4))
    mid = cut([(1.05, -1.5), (1.05, 1.5), (-1.05, 1.5), (-1.05, -1.5)], (8.4, 7.6))
    hilt = both(cut([(2.6, -.5), (2.6, .6), (-2.6, .6), (-2.6, -.5)], (5.3, 10.7)).mask, cut([(.6, .4), (.6, 3.3), (-.6, 3.3), (-.6, .4)], (5.3, 10.7)).mask)
    marks = new().line([(5.4, 5.0), (7.0, 6.6)], .55).line([(9.0, 2.6), (10.6, 4.2)], .55)
    ring = new().oval(8.4, 7.6, 2.75, width=.75)
    ticks = new().line([(3.4, 5.0), (5.4, 5.0)], .6).line([(3.4, 6.6), (4.8, 6.6)], .6).line([(10.8, 10.4), (13.2, 10.4)], .6).line([(10.8, 12.0), (12.4, 12.0)], .6)
    return flat(ticks.mask, 'CDBBFF', .8), over(lit(both(tip.mask, mid.mask), *STEEL)), over(lit(hilt, *GATE['bronze'])), over(lit(ring.mask, *BLOOD))


@wheel(HEARING)
def running_commentary(new):
    """Somebody who will not stop talking."""
    head = profile(new(), 5.4, 8.0, .84)
    gape = new().poly([(9.6, 9.8), (6.8, 10.7), (9.2, 12.0)])
    shut = new().arc(7.0, 7.1, .9, .55, 10, 170, .55)
    rows = both(*(new().curve([(x0, y0), (x0 + 1.2, y0 - .6), (x0 + 2.4, y0 + .3), (x1, y0 - .4)], .95).mask for x0, x1, y0 in ((10.6, 13.6, 5.6), (10.9, 14.4, 8.0), (10.9, 14.2, 10.4), (10.2, 13.2, 12.6))))
    dish = new().dot(8, 8, 6.9).mask
    return inside(over(lit(head.mask, *LILAC, r=1.4), flat(gape.mask, NIGHT), flat(shut.mask, '2E2566')), dish), over(lit(rows, *VOICE))


@wheel(HEARING)
def review(new):
    """Two stars out of three."""
    page = new().poly(turned([(-4.6, -5.4), (4.6, -5.4), (4.6, 5.6), (-4.6, 5.6)], 8, 8, -6))
    text = new()
    for y, w in ((2.0, 3.4), (3.7, 2.0)):
        text.line(turned([(-3.4, y), (w, y)], 8, 8, -6), .6)
    s = new()
    s1, s2, s3 = (five(new(), *turned([(a, b)], 8, 8, -6)[0], r, turn=-6) for a, b, r in ((-2.4, -.6, 2.15), (2.4, -.6, 2.15), (0, -3.0, 2.3)))
    dead = five(new(), *turned([(2.4, -.6)], 8, 8, -6)[0], 1.1, turn=-6)
    return over(lit(page.mask, *PAPER, r=1.4), flat(text.mask, '6E5A8A')), over(lit(s3.mask, *GATE['gold'])), over(lit(s1.mask, *GATE['gold'])), over(lit(s2.mask, *ASH), flat(dead.mask, 'EFE4C8'))


# ------------------------------------------------------------------ key 3, Oratory

@wheel(SPEECH)
def address(new):
    """One above the others, arms out, behind a desk."""
    crowd = new()
    for x, y, r in ((3.6, 12.4, 1.35), (6.5, 13.1, 1.4), (9.5, 13.1, 1.4), (12.4, 12.4, 1.35)):
        crowd.dot(x, y, r).oval(x, y + 2.2, r * 1.35, 1.5)
    who = new().dot(8, 4.1, 1.5).blob([(6.4, 5.9), (9.6, 5.9), (10.2, 7.6), (9.8, 10), (6.2, 10), (5.8, 7.6)])
    limbs_ = new().line([(6.6, 6.7), (4.4, 6.0), (3.4, 3.6)], 1.2).line([(9.4, 6.7), (11.6, 6.0), (12.6, 3.6)], 1.2)
    desk = new().poly([(5.1, 8.0), (10.9, 8.0), (10.3, 11.6), (5.7, 11.6)])
    dish = new().dot(8, 8, 6.75)
    return over(lit(both(who.mask, limbs_.mask), *VOICE, r=1.1)), over(lit(desk.mask, *WOOD), flat(new().line([(5.6, 8.6), (10.4, 8.6)], .5).mask, 'F0D0A0', .7)), inside(over(lit(crowd.mask, *VIOLET)), dish.mask)


@wheel(SPEECH)
def let_me_finish(new):
    """A palm, and whatever was being said against it stops there."""
    h = hand(new(), 8, 9.6, .82, 0, 1, .62, 1.12)
    cut = new()
    for y in (4.4, 6.6, 8.8):
        cut.line([(1.9 + abs(y - 6.6) * .3, y), (3.7, y)], .85).line([(12.3, y), (14.1 - abs(y - 6.6) * .3, y)], .85)
    lines = new().curve([(6.0, 9.2), (7.6, 10.0), (9.9, 9.0)], .4).curve([(6.6, 12.0), (7.0, 10.6), (9.6, 10.6)], .4)
    return over(lit(cut.mask, *BLOOD)), over(lit(h.mask, *VOICE, r=1.2), flat(lines.mask, 'C09A5A', .8))


@wheel(SPEECH)
def eyes_on_me(new):
    """All of them look at one."""
    me = star(new(), 8, 8.2, 2.5, .34)
    out = [halo(me.mask, 2.2, 'FFF1C9', .8), over(lit(me.mask, *VOICE))]
    for a in (-90, -30, 30, 90, 150, 210):
        x, y = around(8, 8.1, 4.75, a)
        out.append(eye(new, x, y, 2.05, 1.35, GATE['tin'], look=(-.75 * COS(math.radians(a)), -.45 * SIN(math.radians(a))), k=.95))
    return out


@wheel(SPEECH)
def persuade(new):
    """Golden words wind their way in at an ear."""
    ear = new().blob([(10.0, 2.6), (12.6, 3.5), (13.5, 6.3), (12.5, 8.9), (11.3, 10.6), (11.0, 12.6), (9.4, 13.5), (8.0, 12.2), (8.1, 9.8), (7.5, 7.2), (7.6, 4.4)])
    fold = new().curve([(8.9, 6.4), (9.1, 4.7), (10.9, 4.2), (12.0, 5.8), (11.5, 8.0), (10.2, 9.6)], .7)
    hole = new().oval(9.8, 7.8, 1.0, 1.35)
    words = new().curve([(3.9, 12.4), (2.4, 10.8), (3.0, 8.6), (5.0, 8.6), (5.6, 10.4), (4.2, 11.0)], .95).curve([(3.0, 8.6), (3.6, 6.2), (5.6, 5.6), (7.4, 7.0), (9.4, 7.8)], lambda t: 1.35 - .5 * t)
    sparks = new().dot(3.6, 4.4, .55).dot(5.9, 3.6, .45).dot(6.9, 11.9, .45)
    return over(lit(ear.mask, 'A06A5A', 'D8A890', 'F6DCC8', 'FFFFFF', r=1.4), flat(fold.mask, 'A06A5A', .85), flat(hole.mask, '3A1420')), halo(words.mask, 1.4, 'FFD860', .5), over(lit(words.mask, *GATE['gold'])), flat(sparks.mask, 'FFF1C9')


@wheel(SPEECH)
def mouthpiece(new):
    """A face, and on its brow a mouth that is not its own."""
    face = new().blob([(8, 1.7), (11.8, 2.7), (13.2, 6.2), (12.6, 10.0), (10.4, 13.4), (8, 14.2), (5.6, 13.4), (3.4, 10.0), (2.8, 6.2), (4.2, 2.7)])
    lids = new().arc(5.6, 8.9, 1.25, .95, 10, 170, .65).arc(10.4, 8.9, 1.25, .95, 10, 170, .65)
    shut = new().line([(6.7, 12.0), (9.3, 12.0)], .65)
    nose = new().line([(8.1, 9.2), (8.4, 10.3), (7.7, 10.4)], .4)
    mouth = lips(new, 8, 5.2, 3.9, .75, 1.2, GATE['gold'], hole='5A1A08')
    return over(lit(face.mask, *LILAC, r=1.8), flat(lids.mask, '241A52'), flat(shut.mask, '241A52'), flat(nose.mask, '6E5AB8')), halo(alpha(mouth), 1.6, 'FFE9A0', .8), mouth


@wheel(SPEECH)
def sow_doubt(new):
    """What has been sown comes up as a question."""
    soil = new().blob([(2.6, 13.0), (5.0, 11.7), (8, 11.2), (11.0, 11.7), (13.4, 13.0), (8, 14.4)])
    q = new().curve([(5.6, 5.0), (6.2, 3.0), (8.2, 2.2), (10.3, 3.3), (10.5, 5.4), (8.9, 7.0), (8.0, 8.4), (8.0, 11.6)], 1.45)
    leaf = new().blob([(8.0, 10.4), (9.8, 8.4), (12.4, 8.2), (11.2, 10.2)]).blob([(8.0, 11.0), (6.4, 9.2), (3.8, 9.2), (5.2, 11.0)])
    bud = new().dot(5.6, 5.1, 1.05)
    return over(lit(soil.mask, '20120E', '4A3024', '785440', 'A88468')), over(lit(both(q.mask, leaf.mask), '1E4A38', '3E8460', '7CC890', 'D8FFD0')), over(lit(bud.mask, *GATE['tin']))


# ------------------------------------------------------------------ key 4, Song: each gate's emblem on a stave of its own bend

BENDS = {                                                           # how far the lines are moved down at x; i: which of the five
    'lead': lambda x, i: 2.0 * math.exp(-(((x - 8) / 3.8) ** 2)) - .75,                   # they sag
    'tin': lambda x, i: .75 * SIN((x - 8) * .62),                                        # they rock
    'bronze': lambda x, i: (i - 2) * (x - 8) * .12,                                      # they spread like a fanfare
    'iron': lambda x, i: (8 - x) * .5,                                                   # they run up
    'mixed': lambda x, i: .5 if int((x + .25) / 2) % 2 else -.5,                         # they are hacked
    'silver': lambda x, i: .055 * (x - 8) ** 2 * -1 + 1.0,                                # they are a hill to sleep behind
    'gold': lambda x, i: .055 * (x - 8) ** 2 - 1.0,                                       # they hang from the sky like the sun's way
    'formless': lambda x, i: 0,
}


def _song(id_):
    def draw(new):
        a = np.zeros((32, 32))
        for i in range(5):                                                               # one hard pixel wide, or it is only noise
            for x in range(32):
                y = int(round(15.5 + (i - 2) * 3 + BENDS[id_](x / 2, i) * 2))
                if 0 <= y < 32:
                    a[y, x] = 1
        dish = new().dot(8, 8, 6.4).mask
        big = emblem(32, id_, 8, 8, 10.8)
        clear = blur(new().poly([(4.2, 14), (4.2, 5), (6, 2.5), (10, 2.5), (11.8, 5), (11.8, 14)]).mask if id_ == 'formless' else big, 1.0) * 3
        deep = new().poly([(4.6, 13.6), (4.6, 6), (6, 3.4), (8, 2.6), (10, 3.4), (11.4, 6), (11.4, 13.6)])
        sky = new().dot(7.0, 6.4, .35).dot(9.1, 8.2, .3).dot(7.6, 10.4, .3).dot(8.8, 5.2, .25)
        nothing = (flat(deep.mask, '030208'), flat(sky.mask, 'E8E4FF')) if id_ == 'formless' else ()
        return flat(a * dish * np.clip(1 - clear, 0, 1), '8E7CD8'), *nothing, halo(big, 1.6, GATE[id_][1], .55), over(lit(big, *GATE[id_], r=.9))
    return draw


for _id in GATES:
    add('song_' + _id, MUSIC, _id, _song(_id))


# ------------------------------------------------------------------ key 5, Secrets: something lives in a heart

def _heart(new, id_, *creature):
    whole = heart(new(), 8, 8.2, 1.12)
    room = np.clip(blur(heart(new(), 8, 8.1, .86).mask, .5) * 1.3 - .15, 0, 1)
    warm = halo(new().dot(8, 7.6, 2.6).mask, 3.2, GATE[id_][1], .55)
    vessel = new().line([(9.6, 4.0), (10.2, 2.2)], 1.5).line([(6.4, 4.2), (5.6, 2.5)], 1.3)
    return over(lit(vessel.mask, *HEART), lit(whole.mask, *HEART, r=1.3)), flat(room, '0E0618'), inside(warm, room), *creature


@wheel(HEARTS, 'lead')
def secret_lead(new):
    """A lead toad that has sat down for good."""
    c = ('3A4350', '6C7888', 'A4B0C0', 'E8EEF6')
    legs = new().blob([(3.9, 10.0), (5.4, 8.4), (6.4, 10.2), (5.4, 11.3)]).blob([(12.1, 10.0), (10.6, 8.4), (9.6, 10.2), (10.6, 11.3)])
    toes = new().line([(6.6, 10.6), (6.2, 11.8)], .9).line([(9.4, 10.6), (9.8, 11.8)], .9)
    body = new().blob([(8, 5.6), (10.8, 6.6), (11.6, 8.6), (10.2, 11.0), (8, 11.4), (5.8, 11.0), (4.4, 8.6), (5.2, 6.6)])
    bumps = new().dot(5.8, 5.6, 1.35).dot(10.2, 5.6, 1.35)
    eyes = new().dot(5.8, 5.6, .8).dot(10.2, 5.6, .8)
    slits = new().line([(5.2, 5.6), (6.4, 5.6)], .5).line([(9.6, 5.6), (10.8, 5.6)], .5)
    grin = new().curve([(5.2, 7.9), (8, 8.9), (10.8, 7.9)], .55)
    warts = new().dot(7.2, 6.6, .35).dot(9.2, 7.0, .3).dot(8, 10.4, .3)
    return _heart(new, 'lead', over(lit(legs.mask, *c)), over(lit(body.mask, *c, r=1.4), lit(bumps.mask, *c), flat(warts.mask, '6C7888')), flat(eyes.mask, 'F2D070'), flat(slits.mask, NIGHT), flat(grin.mask, '1A2028'), over(lit(toes.mask, *c)))


@wheel(HEARTS, 'tin')
def secret_tin(new):
    """A pale moth; its wings are a face."""
    c = ('A05A7A', 'E09AB4', 'FFE0EA', 'FFFFFF')
    up, low = new(), new()
    for s in (-1, 1):
        up.blob([(8 + s * a, b) for a, b in ((.4, 7.8), (1.6, 5.0), (4.0, 3.9), (5.4, 4.3), (5.0, 7.0), (3.4, 8.6))])
        low.blob([(8 + s * a, b) for a, b in ((.4, 7.8), (3.0, 8.4), (3.7, 10.0), (2.6, 12.0), (1.2, 11.0))])
    eyes, shine = new().oval(4.9, 6.1, 1.0, 1.05).oval(11.1, 6.1, 1.0, 1.05), new().dot(4.6, 5.8, .35).dot(10.8, 5.8, .35)
    mouth = new().curve([(5.4, 9.6), (6.4, 10.5), (7.6, 10.5)], .55).curve([(10.6, 9.6), (9.6, 10.5), (8.4, 10.5)], .55)
    body = new().line([(8, 5.8), (8, 11.0)], lambda t: 1.45 - .8 * t)
    feel = new().curve([(7.7, 5.6), (7.2, 4.0), (6.2, 3.2)], .45).curve([(8.3, 5.6), (8.8, 4.0), (9.8, 3.2)], .45)
    return _heart(new, 'tin', flat(feel.mask, 'FFE0EA'), over(lit(low.mask, *c)), over(lit(up.mask, *c, r=1.1)), flat(eyes.mask, '5A1238'), flat(shine.mask, WHITE), flat(mouth.mask, 'A02A58'), over(lit(body.mask, '4A1A34', '8A4666', 'C880A0')))


@wheel(HEARTS, 'bronze')
def secret_bronze(new):
    """A bronze owl that holds the scales."""
    c = GATE['bronze']
    body = new().blob([(8, 3.4), (10.6, 3.7), (11.0, 6.0), (10.2, 9.2), (8, 10.2), (5.8, 9.2), (5.0, 6.0), (5.4, 3.7)]).poly([(5.2, 4.6), (4.9, 2.4), (7.0, 3.7)]).poly([(10.8, 4.6), (11.1, 2.4), (9.0, 3.7)])
    disc = new().dot(6.7, 5.3, 1.3).dot(9.3, 5.3, 1.3)
    pupils = new().dot(6.8, 5.3, .6).dot(9.2, 5.3, .6)
    beak = new().poly([(7.4, 6.4), (8.6, 6.4), (8, 7.7)])
    beam = new().line([(3.9, 10.0), (12.1, 10.0)], .7).line([(8, 9.4), (8, 11.0)], .7)
    pans = new().poly([(2.9, 11.2), (5.3, 11.2), (4.1, 12.6)]).poly([(10.7, 11.2), (13.1, 11.2), (11.9, 12.6)])
    return _heart(new, 'bronze', over(lit(body.mask, *c, r=1.3), flat(disc.mask, 'FFF3C8'), flat(pupils.mask, NIGHT), flat(beak.mask, '6A3A10')), over(lit(both(beam.mask, pans.mask), *GATE['gold'])))


@wheel(HEARTS, 'iron')
def secret_iron(new):
    """A quicksilver magpie with a word in its beak."""
    c = GATE['iron']
    tail = new().poly([(6.4, 8.4), (3.2, 12.0), (4.6, 12.6), (8.0, 9.8)])
    body = new().blob([(9.4, 4.9), (10.6, 6.6), (10.2, 9.0), (8.2, 10.4), (6.2, 9.6), (6.2, 7.6), (7.4, 5.8)])
    head = new().dot(9.7, 5.2, 1.65)
    beak = new().poly([(10.8, 4.6), (13.0, 5.7), (10.8, 6.2)])
    wing = new().blob([(8.6, 6.6), (9.0, 8.4), (6.6, 9.8), (4.6, 10.8), (6.0, 8.2)])
    dot = new().dot(10.0, 4.9, .45)
    word = new().dot(13.0, 6.9, .8)
    legs = new().line([(8.2, 10.2), (8.2, 11.8)], .45).line([(9.2, 9.8), (9.6, 11.6)], .45)
    return _heart(new, 'iron', flat(legs.mask, '9FD0E0'), over(lit(tail.mask, '0C1C2A', '1E4656', '4E8EA6', '9FD0E0')), over(lit(both(body.mask, head.mask), *c, r=1.2), flat(dot.mask, NIGHT)), over(lit(wing.mask, '0C1C2A', '1E4656', '4E8EA6', '9FD0E0')), over(
        lit(beak.mask, *GATE['gold'])), over(lit(word.mask, *VOICE)))


@wheel(HEARTS, 'mixed')
def secret_mixed(new):
    """A red beetle, all jaws."""
    c = GATE['mixed']
    legs = new()
    for s in (-1, 1):
        for y0, x1, y1, x2, y2 in ((7.4, 3.2, 6.6, 4.4, 5.6), (8.6, 3.4, 8.8, 4.5, 9.4), (9.8, 3.0, 10.8, 3.4, 12.0)):
            legs.line([(8, y0), (8 + s * x1, y1), (8 + s * x2, y2)], .7)
    jaws = new().curve([(7.0, 5.4), (5.4, 4.2), (5.9, 2.5), (7.4, 2.6)], lambda t: 1.25 - .7 * t).curve([(9.0, 5.4), (10.6, 4.2), (10.1, 2.5), (8.6, 2.6)], lambda t: 1.25 - .7 * t)
    head = new().oval(8, 5.8, 1.9, 1.3)
    shell = new().oval(8, 9.3, 2.75, 3.2)
    seam = new().line([(8, 6.6), (8, 12.4)], .4)
    eyes = new().dot(6.9, 5.6, .42).dot(9.1, 5.6, .42)
    return _heart(new, 'mixed', over(lit(legs.mask, *STEEL)), over(lit(jaws.mask, *STEEL)), over(lit(shell.mask, *c, r=1.3), flat(seam.mask, '2A0608')), over(lit(head.mask, *c), flat(eyes.mask, 'FFE070')))


@wheel(HEARTS, 'silver')
def secret_silver(new):
    """A silver fish, asleep as it swims."""
    c = GATE['silver']
    body = new().blob(turned([(-4.4, .2), (-2.6, -1.9), (.4, -2.2), (3.0, -.7), (3.0, .7), (.4, 2.1), (-2.6, 1.9)], 7.3, 7.9, 14))
    tail = new().poly(turned([(2.6, 0), (5.7, -2.9), (5.0, 0), (5.7, 2.9)], 7.3, 7.9, 14))
    fins = new().poly(turned([(-1.4, -1.8), (.8, -3.7), (2.0, -1.2)], 7.3, 7.9, 14)).poly(turned([(-.8, 1.6), (.8, 3.4), (1.5, 1.4)], 7.3, 7.9, 14))
    lid = new().arc(4.9, 6.9, .75, .65, 10, 170, .55)
    marks = new().arc(5.0, 7.5, 1.9, 1.9, -42, 52, .45).arc(6.9, 8.2, 1.6, 1.6, -42, 46, .4).arc(8.4, 8.6, 1.3, 1.3, -40, 40, .35)
    bubbles = new().dot(4.0, 4.6, .55).dot(5.5, 3.9, .4)
    return _heart(new, 'silver', over(lit(both(tail.mask, fins.mask), '39436A', '6E7FB0', 'A6B6DC')), over(lit(body.mask, *c, r=1.1), flat(marks.mask, '7484B0'), flat(lid.mask, '141A36')), flat(bubbles.mask, 'FFFFFF'))


@wheel(HEARTS, 'gold')
def secret_gold(new):
    """A larva of light."""
    c = ('C07A10', 'F2B030', 'FFE684', 'FFFFFF')
    path = smooth([(10.6, 10.4), (8.4, 11.2), (6.0, 10.2), (5.0, 7.8), (6.0, 5.6), (8.2, 4.7)])
    body = new()
    for i, t in enumerate(np.linspace(0, 1, 7)):
        x, y = path[int(t * (len(path) - 1))]
        body.dot(x, y, 1.15 + .85 * SIN(math.pi * (.2 + .7 * t)))
    rings = new()
    for i in range(1, 6):
        t = (i + .0) / 6.
        k = int(t * (len(path) - 1))
        (x, y), (p, q) = path[k], path[min(k + 2, len(path) - 1)]
        n = np.hypot(p - x, q - y) + 1e-6
        dx, dy = -(q - y) / n, (p - x) / n
        rings.line([(x + dx * 1.5, y + dy * 1.5), (x - dx * 1.5, y - dy * 1.5)], .4)
    face = new().dot(8.0, 4.4, .42).dot(9.5, 4.9, .42)
    head = new().dot(8.8, 5.0, 1.75)
    return _heart(new, 'gold', halo(body.mask, 2.6, 'FFD050', .9), over(lit(body.mask, *c, r=1.1), flat(rings.mask, 'C07A10', .8)), over(lit(head.mask, *c), flat(face.mask, '5A2A04')))


@wheel(HEARTS, 'formless')
def secret_formless(new):
    """A tiny door, ajar."""
    jamb = new().poly([(5.0, 11.8), (5.0, 5.6), (6.0, 4.3), (8, 3.8), (10.0, 4.3), (11.0, 5.6), (11.0, 11.8)])
    gap = new().poly([(6.0, 11.8), (6.0, 6.0), (6.8, 5.1), (8, 4.8), (9.2, 5.1), (10.0, 6.0), (10.0, 11.8)])
    leaf = new().poly([(6.0, 11.8), (6.0, 5.8), (8.3, 6.6), (8.3, 13.0)])
    light = new().poly([(8.3, 6.4), (10.0, 6.0), (10.0, 11.8), (8.3, 12.4)])
    knob = new().dot(7.7, 9.7, .38)
    beam = new().poly([(8.4, 12.0), (10.0, 11.6), (11.6, 12.4), (9.2, 13.4)])
    return _heart(new, 'formless', halo(light.mask, 2.4, 'FFFFFF', .7), over(lit(jamb.mask, *GATE['formless'])), flat(gap.mask, NIGHT), flat(light.mask, 'FFFDF0'), over(lit(leaf.mask, *VIOLET), flat(knob.mask, 'FFF1C9')))


@wheel(HEARTS)
def share_knowledge(new):
    """Two brows, joined by a line of script."""
    a, b = figure(new(), 4.4, 6.0, 1.06), figure(new(), 11.6, 6.0, 1.06)
    line = new().curve([(4.4, 6.4), (5.2, 3.9), (8, 2.9), (10.8, 3.9), (11.6, 6.4)], .75)
    signs = new().line([(8, 3.0), (8, 5.4)], .75).line([(6.4, 3.4), (6.4, 4.9)], .7).line([(9.6, 3.4), (9.6, 4.9)], .7).dot(8, 6.7, .45)
    brows = new().dot(4.4, 6.9, .85).dot(11.6, 6.9, .85)
    dish = new().dot(8, 8, 6.9).mask
    return inside(stack(over(lit(a.mask, *LILAC, r=1.2)), over(lit(b.mask, '2A3A7A', '4E6CC0', '8EB0F0', 'E0F0FF', r=1.2))), dish), halo(both(line.mask, brows.mask), 1.4, 'FFE9B0', .7), over(
        lit(both(line.mask, signs.mask), 'DDBE7C', 'FFF1C9', 'FFFFFF')), flat(brows.mask, 'FFFFFF')


@wheel(HEARTS)
def dangerous_knowledge(new):
    """The black book reads you."""
    cover = new().poly([(8, 5.8), (5.2, 4.5), (2.4, 5.2), (2.4, 12.4), (5.2, 11.8), (8, 13.4), (10.8, 11.8), (13.6, 12.4), (13.6, 5.2), (10.8, 4.5)])
    left = new().poly([(8, 5.4), (5.4, 4.0), (3.1, 4.7), (3.1, 11.2), (5.4, 10.6), (8, 12.1)])
    right = new().poly([(8, 5.4), (10.6, 4.0), (12.9, 4.7), (12.9, 11.2), (10.6, 10.6), (8, 12.1)])
    spine = new().line([(8, 5.6), (8, 11.9)], .5)
    smoke = new().curve([(5.4, 3.4), (4.7, 2.6), (5.5, 1.7)], .75).curve([(8, 4.6), (8.9, 3.1), (7.9, 1.7)], .9).curve([(10.6, 3.4), (11.4, 2.5), (10.6, 1.7)], .75)
    return flat(smoke.mask, 'C08AFF'), over(lit(cover.mask, *BLOOD)), over(lit(left.mask, '0C0818', '261C46', '3E2E6E', '6E58AE', r=1.2)), over(lit(right.mask, '0C0818', '261C46', '3E2E6E', '6E58AE', r=1.2)), flat(spine.mask, NIGHT), eye(
        new, 8, 8.2, 3.9, 2.3, BLOOD, white=('9A7AB8', 'D0B8E8', 'FAF0FF', 'FFFFFF'))


@wheel(HEARTS)
def open_secret(new):
    """A lock in the shape of a heart springs open."""
    shackle = new().line([(5.2, 7.4), (5.2, 4.6)], 1.35).arc(7.2, 4.6, 2.0, 2.2, 180, 340, 1.35)
    lock = heart(new(), 8, 9.6, .86)
    hole = new().dot(8, 8.6, 1.15).poly([(7.5, 8.8), (8.5, 8.8), (9.0, 11.6), (7.0, 11.6)])
    rays = new()
    for a in (-52, -28, -4):
        rays.line([around(9.4, 7.2, 3.6, a), around(9.4, 7.2, 5.8, a)], lambda t: .95 - .5 * t)
    return over(lit(shackle.mask, '5A6480', '9AA8C4', 'DCE6F8', 'FFFFFF')), over(lit(lock.mask, *GATE['tin'], r=1.3)), halo(hole.mask, 1.6, 'FFF1C9', .9), flat(hole.mask, 'FFFFF0'), over(lit(rays.mask, *VOICE))


# ------------------------------------------------------------------ key 6, Philosophy

@wheel(STONE)
def the_question(new):
    """A triangle that cannot be, and something that waits in its middle."""
    spark = new().dot(8, 9.6, .85)
    return over(*penrose(new, 8, 9.6, 7.3, 1.62, ('FBFAFF', 'A9ABC8', '6F7296'))), halo(spark.mask, 1.4, 'FFF1C9', .9), flat(spark.mask, 'FFF1C9')


@wheel(STONE)
def i_think(new):
    """Somebody thinks, and what it thinks is itself, over there."""
    who = figure(new(), 4.6, 7.0, .86)
    c = cloud(new(), 9.6, 5.6, .72)
    small = figure(new(), 9.7, 3.0, .64)
    trail = new().dot(6.5, 7.6, .75)
    dish = new().dot(8, 8, 6.9).mask
    return inside(over(lit(who.mask, *LILAC, r=1.2)), dish), over(lit(c.mask, '9698B4', 'D6D6E4', 'FFFFFF', r=1.4)), over(lit(trail.mask, *MARBLE)), lit(small.mask, '3A2C7E', '6E5AC0', '8E78D8')


@wheel(STONE)
def only_a_thought(new):
    """Half of it has been rubbed out."""
    whole = figure(new(), 6.8, 2.6, 1.32)
    y, x = np.mgrid[0:32, 0:32] / 2.
    kept = np.clip((9.4 - y - (x - 7) * .55) * 1.5, 0, 1)
    ring = np.clip(whole.mask - blur(whole.mask, .9) * 1.02 + .32, 0, 1) * (whole.mask > .3) * (1 - kept)
    dashes = ((x + y) * 1.0 % 2.6 < 1.5)
    rub = new().poly(turned([(-1.5, -1.8), (1.5, -1.8), (1.5, 1.6), (-1.5, 1.6)], 10.4, 10.6, -45))
    rod = new().poly(turned([(-1.5, -6.4), (1.5, -6.4), (1.5, -2.4), (-1.5, -2.4)], 10.4, 10.6, 45))
    band = new().poly(turned([(-1.6, -2.6), (1.6, -2.6), (1.6, -1.4), (-1.6, -1.4)], 10.4, 10.6, 45))
    gum = new().blob(turned([(-1.5, -1.6), (1.5, -1.6), (1.5, .9), (0, 1.5), (-1.5, .9)], 10.4, 10.6, 45))
    dust = new().dot(6.2, 12.9, .5).dot(4.4, 13.2, .4).dot(7.6, 13.6, .4).dot(3.4, 11.8, .35)
    return lit(whole.mask * kept, *LILAC, r=1.3), flat(ring * dashes, 'CDBBFF'), flat(dust.mask, 'E9A6BE'), over(lit(rod.mask, *GATE['gold']), lit(band.mask, *STEEL), lit(gum.mask, *GATE['tin']))


@wheel(STONE)
def materialism(new):
    """A block. It is a block."""
    x, y, s = 8, 8.6, 4.7
    top = new().poly([(x, y - s * 1.12), (x + s, y - s * .58), (x, y - .04 * s), (x - s, y - s * .58)])
    left = new().poly([(x - s, y - s * .58), (x, y - .04 * s), (x, y + s * 1.08), (x - s, y + s * .54)])
    right = new().poly([(x + s, y - s * .58), (x, y - .04 * s), (x, y + s * 1.08), (x + s, y + s * .54)])
    line = new().line([(x - s, y - s * .58), (x, y - .04 * s), (x + s, y - s * .58)], .4).line([(x, y), (x, y + s)], .4)
    bolts = new()
    for a, b in ((-3.9, -.9), (-.8, .8), (-3.9, 1.7), (-.8, 3.6)):
        bolts.dot(x + a, y + b, .42)
        bolts.dot(x - a, y + b, .42)
    return over(flat(top.mask, 'D4D8E0'), flat(left.mask, '8C93A2'), flat(right.mask, '555C6C'), flat(line.mask, 'F4F8FF', .8), flat(bolts.mask, '2A3040'))


@wheel(STONE)
def zenos_paradox(new):
    """Half the way, then half of the rest, and so on: the arrow does not arrive."""
    goal, marks = new().dot(12.6, 8, 1.15), new()
    for r, a in ((3.0, 66), (5.0, 48), (8.6, 30)):
        marks.arc(12.6, 8, r, r, 180 - a, 180 + a, .7)
    shaft = new().line([(1.9, 8), (6.4, 8)], 1.15)
    head = new().poly([(8.9, 8), (5.6, 5.8), (6.4, 8), (5.6, 10.2)])
    tail = new().poly([(1.4, 5.9), (2.9, 5.9), (4.4, 8), (2.9, 10.1), (1.4, 10.1), (2.6, 8)])
    dish = new().dot(8, 8, 6.9).mask
    return flat(marks.mask * dish, 'CDBBFF'), halo(goal.mask, 1.8, 'FFF1C9', .9), over(lit(goal.mask, *VOICE)), inside(over(lit(both(shaft.mask, head.mask), *GATE['gold']), lit(tail.mask, *BLOOD)), dish)


@wheel(STONE)
def stoicism(new):
    """A calm face of stone. It is cracked, and says nothing."""
    face = new().blob([(8, 1.8), (11.8, 2.6), (13.1, 6.0), (12.3, 10.2), (10.0, 13.6), (8, 14.2), (6.0, 13.6), (3.7, 10.2), (2.9, 6.0), (4.2, 2.6)])
    lids = new().curve([(4.4, 7.2), (5.7, 7.9), (7.0, 7.3)], .65).curve([(9.0, 7.3), (10.3, 7.9), (11.6, 7.2)], .65)
    brows = new().curve([(4.4, 5.5), (5.7, 5.0), (7.0, 5.4)], .5).curve([(9.0, 5.4), (10.3, 5.0), (11.6, 5.5)], .5)
    nose = new().line([(8.2, 6.4), (8.6, 9.3), (7.5, 9.5)], .5)
    mouth = new().line([(6.5, 11.5), (9.5, 11.5)], .7)
    crack = new().line([(9.6, 2.0), (8.8, 3.6), (10.0, 4.6), (9.4, 5.8)], .45).line([(12.6, 8.8), (11.2, 9.4), (11.0, 10.8)], .45)
    return over(lit(face.mask, *MARBLE, r=2.0), flat(lids.mask, '3A3C58'), flat(brows.mask, '7A7C9A'), flat(nose.mask, '8A8CAC', .9), flat(mouth.mask, '3A3C58'), flat(crack.mask, '2E3048', .9))


@wheel(STONE)
def nihilism(new):
    """Nothing, drawn as a ring, and even that comes apart."""
    y, x = np.mgrid[0:32, 0:32] / 2.
    ring = new().oval(7.6, 8.2, 4.5, width=1.65)
    bar = new().line([(3.6, 13.0), (11.8, 3.4)], 1.3)
    m = both(ring.mask, bar.mask)
    keep = np.clip((21.5 - x * 1.25 - (16 - y) * .75) * .6, 0, 1)
    ash = new()
    for a, b, r in ((11.6, 4.6, .55), (12.6, 6.0, .5), (12.6, 3.4, .45), (13.2, 7.6, .4), (11.0, 2.6, .4), (12.0, 7.8, .5), (13.6, 5.0, .35), (11.8, 9.4, .4), (9.8, 2.2, .35), (10.8, 5.8, .5), (12.9, 9.6, .3)):
        ash.dot(a, b, r)
    return flat(new().oval(7.6, 8.2, 4.4).mask, '05040A', .8), over(lit(m * keep, *ASH, r=1.0)), lit(ash.mask, *ASH)


@wheel(STONE)
def mythical_form(new):
    """An empty robe with a door for a face, and what is under it."""
    c, arms = ('4A389C', '8E76DC', 'C4B2F8', 'F6F0FF'), []
    for s in (-1, 1):
        for pts in ([(8 + s * 2.6, 9.8), (8 + s * 5.2, 10.4), (8 + s * 6.2, 8.6), (8 + s * 5.2, 7.5)], [(8 + s * 2.2, 10.6), (8 + s * 4.0, 12.4), (8 + s * 5.6, 12.2), (8 + s * 5.4, 11.0)], [(8 + s * 1.0, 11.0), (8 + s * 1.5, 13.2), (8 + s * 3.0, 14.2)]):
            arms.append(over(lit(new().curve(pts, lambda t: 1.6 - .85 * t).mask, *c)))
    robe = new().blob([(8, 1.1), (10.2, 2.0), (10.9, 4.4), (10.7, 6.2), (12.0, 7.4), (11.4, 9.4), (11.8, 11.6), (9.8, 11.2), (8, 12.2), (6.2, 11.2), (4.2, 11.6), (4.6, 9.4), (4.0, 7.4), (5.3, 6.2), (5.1, 4.4), (5.8, 2.0)])
    door = new().poly([(6.5, 6.9), (6.5, 4.0), (7.1, 3.0), (8, 2.6), (8.9, 3.0), (9.5, 4.0), (9.5, 6.9)])
    slit = new().line([(8, 2.9), (8, 6.8)], .35)
    fold = new().line([(6.2, 7.8), (5.6, 10.6)], .45).line([(9.8, 7.8), (10.4, 10.6)], .45)
    sky = new().dot(7.2, 8.6, .4).dot(8.9, 9.6, .35).dot(7.6, 10.6, .3)
    return *arms, over(lit(robe.mask, '100C24', '2A2152', '46387E', '9E8CE0', r=1.5), flat(fold.mask, '100C24', .8), flat(sky.mask, 'F0E8FF')), halo(door.mask, 1.8, 'FFF1C9', .8), over(lit(door.mask, *VOICE), flat(slit.mask, 'C09A5A'))


# ------------------------------------------------------------------ key 7, The Voice

@wheel(HIM)
def sealed_letter(new):
    """A letter that has wings, and a seal nobody else may break."""
    env = new().poly([(3.6, 6.6), (12.4, 6.6), (12.4, 13.0), (3.6, 13.0)])
    flap = new().poly([(3.6, 6.6), (12.4, 6.6), (8, 10.4)])
    folds = new().line([(3.8, 12.8), (6.8, 9.8)], .4).line([(12.2, 12.8), (9.2, 9.8)], .4)
    seal = new().dot(8, 9.9, 1.7)
    sign = new().dot(8, 9.9, .6)
    return wing(new, 4.8, 7.8, -1, .84, LILAC, -10), wing(new, 11.2, 7.8, 1, .84, LILAC, -10), over(lit(env.mask, *PAPER, r=1.3), flat(folds.mask, 'A8946A')), over(lit(flap.mask, *PAPER)), over(lit(seal.mask, *VIOLET), flat(sign.mask, 'FFF1C9'))


@wheel(HIM)
def the_true_name(new):
    """A single word that burns whoever reads it."""
    sign = glyph(new(), 15, 8, 7.9, 1.04, 1.6).dot(3.2, 9.0, .7).dot(12.8, 9.0, .7)
    cracks = new().line([(2.2, 7.4), (3.0, 8.6), (2.4, 10.0)], .5).line([(13.6, 4.6), (12.8, 5.6), (13.4, 6.8)], .5).line([(4.4, 13.0), (3.4, 12.0)], .5).line([(10.8, 12.4), (12.2, 12.2)], .5).line([(5.0, 2.8), (3.8, 3.8)], .5)
    return halo(sign.mask, 2.8, 'E0405A', 1.0), flat(cracks.mask, 'FF8A80'), over(lit(sign.mask, 'D0503C', 'FFB880', 'FFF1C9', 'FFFFFF'))


@wheel(HIM)
def listen_to_him(new):
    """One head, and mouths on every side of it."""
    who = new().oval(8, 9.4, 2.35, 2.6).blob([(3.4, 15.6), (4.4, 13.0), (6.8, 12.0), (9.2, 12.0), (11.6, 13.0), (12.6, 15.6)])
    lids = new().arc(7.0, 9.1, .7, .5, 10, 170, .5).arc(9.0, 9.1, .7, .5, 10, 170, .5)
    dish = new().dot(8, 8, 6.9).mask
    c = ('5A1238', 'A82E60', 'E8688E', 'FFD0D8')
    return inside(over(lit(who.mask, *LILAC, r=1.3), flat(lids.mask, '1A1440')), dish), lips(new, 8, 4.2, 3.1, .6, 1.0, c, hole='1A0614'), lips(new, 3.6, 8.0, 2.1, .5, .85, c, turn=-62, hole='1A0614'), lips(
        new, 12.4, 8.0, 2.1, .5, .85, c, turn=62, hole='1A0614')


@wheel(HIM)
def take_a_body(new):
    """Something without a body slips into one."""
    who = figure(new(), 10.0, 3.4, 1.26)
    y, x = np.mgrid[0:32, 0:32] / 2.
    mine = np.clip((10.2 - x + .6 * np.sin(y * 1.9)) * 1.6, 0, 1)
    wisp = new().curve([(2.4, 5.4), (3.2, 3.0), (5.4, 2.8), (6.2, 5.0), (4.8, 7.2), (4.6, 9.6), (6.4, 10.6), (8.6, 9.2)], lambda t: 3.6 - 2.7 * t)
    head = new().dot(4.3, 4.4, 2.3)
    eyes = new().oval(3.6, 4.3, .5, .65).oval(5.4, 4.3, .5, .65)
    mouth = new().oval(4.5, 5.8, .45, .5)
    lights = new().dot(9.2, 5.0, .45).dot(10.9, 5.0, .45)
    c = ('4A28A0', '8A5CE8', 'C4A0FF', 'FFFFFF')
    return over(lit(who.mask, *ASH, r=1.4), lit(who.mask * mine, *c, r=1.4), flat(lights.mask, 'FFF1C9')), halo(wisp.mask, 1.4, '9A6CF0', .5), over(lit(both(new().curve([(4.2, 6.0), (4.2, 8.6), (5.4, 10.4), (8.2, 9.8)], lambda t: 3.2 - 2.2 * t).mask, head.mask), *c), flat(both(eyes.mask, mouth.mask), '160A34'))


@wheel(HIM)
def borrowed_thought(new):
    """One facet of somebody else's mind."""
    c = cloud(new(), 8.1, 6.3, 1.0)
    tail = new().dot(5.2, 11.5, 1.05).dot(3.9, 13.1, .65)
    at = lambda *pts: new().poly([(8.1 + a * 2.5, 6.2 + b * 2.9) for a, b in pts]).mask
    return over(lit(c.mask, *LILAC, r=1.6)), over(lit(tail.mask, *LILAC)), over(flat(at((0, -1), (1, -.2), (0, 1.1), (-1, -.2)), '2E7088'), flat(at((-1, -.2), (-.35, -.2), (0, 1.1)), '4E9CB8'), flat(
        at((-.35, -.2), (.35, -.2), (0, 1.1)), 'FFF6D0'), flat(at((0, -1), (.35, -.2), (-.35, -.2), (-1, -.2)), 'BFE6F0'))


@wheel(HIM)
def voice_of_the_heart(new):
    """The heart itself speaks, and nothing keeps it out."""
    waves = new()
    for r, w in ((5.35, .7), (6.75, .6)):
        for a in (0, 180):
            waves.arc(8, 8.2, r, r, a - 40, a + 40, w)
    h = heart(new(), 8, 8.5, .72)
    return flat(waves.mask, 'CDBBFF'), halo(h.mask, 2.6, 'FFE9B0', .8), over(lit(h.mask, 'B8803A', 'F0C878', 'FFF1C9', 'FFFFFF', r=1.4)), lips(new, 8, 8.0, 3.0, .85, .95, BLOOD, hole='2A0610')


@wheel(HIM)
def think_of_me(new):
    """In every head there is a small door with you in it."""
    head = profile(new(), 7.8, 8.2, .98)
    door = new().poly([(5.0, 9.6), (5.0, 5.2), (5.8, 4.1), (7.2, 3.6), (8.6, 4.1), (9.4, 5.2), (9.4, 9.6)])
    who = figure(new(), 7.2, 4.9, .56)
    dish = new().dot(8, 8, 6.9).mask
    return inside(over(lit(head.mask, *LILAC, r=1.6)), dish), over(lit(door.mask, 'F0C878', 'FFF1C9', 'FFFFFF')), lit(who.mask, '1A1440', '382A78', '6450B0')


@wheel(HIM)
def creed(new):
    """The world, and what it believes."""
    globe = new().dot(8, 9.3, 4.2)
    lands = new().blob([(5.4, 7.4), (7.4, 6.6), (8.2, 8.2), (6.8, 9.8), (5.0, 9.4)]).blob([(9.4, 9.6), (11.4, 9.0), (11.6, 11.0), (9.8, 12.4)]).blob([(6.6, 11.4), (7.8, 11.8), (7.4, 12.9), (6.4, 12.4)])
    crown = new().oval(8, 4.0, 4.9, 1.65, width=.95)
    beads = new()
    for a in range(0, 360, 60):
        beads.dot(8 + 4.9 * COS(math.radians(a + 30)), 4.0 + 1.65 * SIN(math.radians(a + 30)), .8)
    return over(lit(globe.mask, '141C4A', '2C4A94', '5A8AD0', 'C0E4FF', r=1.8), inside(lit(lands.mask, '1E4A38', '3E8460', '7CC890', 'D8FFD0'), globe.mask)), halo(crown.mask, 1.6, 'FFE9B0', .6), over(lit(both(crown.mask, beads.mask), *VOICE))


@wheel(HIM)
def the_inextinguishable_ravings(new):
    """The door stands open in the sky, and it speaks."""
    jamb = new().poly([(3.6, 13.0), (3.6, 5.0), (5.2, 2.6), (8, 1.5), (10.8, 2.6), (12.4, 5.0), (12.4, 13.0)])
    gap = new().poly([(4.8, 13.0), (4.8, 5.4), (6.0, 3.6), (8, 2.7), (10.0, 3.6), (11.2, 5.4), (11.2, 13.0)])
    sill = new().line([(2.9, 13.2), (13.1, 13.2)], 1.3)
    words = new()
    for x, ys in ((5.9, (10.4,)), (7.3, (10.6, 12.0)), (8.7, (10.6, 12.0)), (10.1, (10.4,))):
        for y in ys:
            words.line([(x, y), (x, y + .7)], .65)
    side = new()
    for s in (-1, 1):
        side.arc(8, 7.6, 6.1, 6.1, *((-34, 34) if s > 0 else (146, 214)), .8)
    sky = new().dot(6.4, 4.7, .32).dot(9.8, 4.6, .32).dot(8, 3.8, .3)
    mouth = lips(new, 8, 7.3, 3.05, .95, 1.1, BLOOD, hole='1A0206', teeth='FFF6E8')
    return flat(side.mask, 'E8586A'), over(lit(both(jamb.mask, sill.mask), *GATE['formless'])), flat(gap.mask, '05040A'), halo(alpha(mouth), 1.6, 'E04A5A', .7), flat(sky.mask, 'E8E4FF'), flat(words.mask, 'FFB08A'), mouth


# ------------------------------------------------------------------ choices inside an entry: persuade_ID, creed_ID (drawn in pictures.py)

for _name, _fn in CHOICES.items():
    add(_name, SPEECH if _name.startswith('persuade_') else HIM, None, lambda new, fn=_fn: fn(lambda: Placed(32, 8, 8, 12.4, 16)))


# ------------------------------------------------------------------ 16 x 16

def resonance():
    """The counter: a head in rings of sound."""
    new = lambda: Ink(16)
    rings = (new().arc(8, 8, 7.0, 7.0, -48, 48, 1.15).arc(8, 8, 7.0, 7.0, 132, 228, 1.15).mask > .42).astype(float)
    head = new().oval(8, 5.9, 2.3, 2.7).blob([(4.4, 13.6), (5.4, 10.6), (8, 9.6), (10.6, 10.6), (11.6, 13.6)])
    return stack(under(both(rings, head.mask)), lit(rings, 'DDBE7C', 'F6D98E', 'FFF1C9', 'FFFFFF'), lit(head.mask, *LILAC, r=1.1))


def ravings():
    """The counter: a mouth that is not yours."""
    new = lambda: Ink(16)
    return lips(new, 8, 8, 7.2, 2.5, 2.2, ('4A0E2A', 'A02A5A', 'E0587A', 'FFC0C8'), teeth='FFF6E8')


def pathway():
    """The Pathway's icon: a black mouth with a door in it that stands open, and a ring of sound."""
    out = Image.new('RGBA', (16, 16))
    for y, row in enumerate(PATHWAY):
        for x, c in enumerate(row):
            if c != '.':
                out.putpixel((x, y), tuple(int(v) for v in rgb(PATHWAY_COLORS[c])) + (255,))
    return out


# k outline, W highlight of the frame, L lilac, l its shade, v ink violet, d the dark behind the door, D less dark, y voice, Y its light, o its shade, s and t a ring of sound, T teeth, g between them
PATHWAY_COLORS = {'k': '07060E', 'W': 'FFFFFF', 'L': 'CDBBFF', 'l': 'A78BFA', 'v': '6450B0', 'd': '0D0A1C', 'D': '1E1840', 'y': 'F6D98E', 'Y': 'FFF6D8', 'o': 'B8883E', 's': 'CDBBFF', 't': '8E7CD8', 'T': 'FFF6E8', 'g': 'B8AECC'}
PATHWAY = (
    '..tt.kk..kk.tt..',
    '.t.kkWWkkLLkk.t.',
    't.kWWLLWLLLlvk.t',
    '.kWWkkkkkkkklvk.',
    '.kWkTTgTTgTTklk.',
    'kWLkTTgTTgTTkllk',
    'kWkdkkkkkkkkdklk',
    'kLkdddDyyDdddkvk',
    'kLkdDDyYYyDDdkvk',
    'kLlkDDyYYyDDkvvk',
    '.klkdDyYYyDdkvk.',
    '.kllkkyYYykkvvk.',
    't.kllkkkkkkvvk.t',
    '.t.kkllvvvvkk.t.',
    '..tt.kkkkkk.tt..',
    '................',
)


def main(assets, preview=None):
    out, pictures = [], []

    def save(image, name):
        path = os.path.join(assets, 'textures/gui', name)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        image.save(path)
        out.append(path)
        pictures.append((image, os.path.basename(name)[:-4]))
    for name, draw in WHEEL.items():
        save(draw(), f'ability_menus/everlasting/{name}.png')
    save(resonance(), 'everlasting/resonance.png')
    save(ravings(), 'everlasting/ravings.png')
    save(pathway(), 'pathway_icons/everlasting.png')
    if preview:
        sheet([p for p, _ in pictures], preview, 32, names=[n for _, n in pictures])
    return out


if __name__ == '__main__':
    print(len(main(*sys.argv[1:3])), 'files')
