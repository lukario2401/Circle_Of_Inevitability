"""The wheel pictures of the Second Law pathway, its HUD icon and its Colonies counter.

python3 tools/model_gen/second_law/icons.py src/main/resources/assets/circle_of_inevitability [preview.png]

  textures/gui/ability_menus/second_law/*.png     32x32, one per wheel entry and per later choice: a petri dish whose rim
                                                  swells on one side and falls to flakes on the other; each wheel its own ground
  textures/gui/second_law/colonies.png            16x16, the counter next to the hotbar
  textures/gui/pathway_icons/second_law.png       16x16, the Pathway's icon

To add one: a function under @wheel(GROUND) named as the entry's key; new() gives an empty Ink in 16 x 16 units and the
function returns the layers, the lowest first (over(...) gives a thing its own dark line). Small pictures: traits.py.
"""
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from art import *  # noqa: E402,F403
from art import alpha, arrow, around, bent_arrow, bolt, chevron, clock, crescent, figure, frame, germ, hand, heart, limbs, over, sheet, skull, star, turned, under, zed  # noqa: E402

# each wheel's ground: (its middle, its edge)
PATIENT, OFFICE, CORRUPTION = ('5C6A34', '181E0C'), ('7C4638', '241110'), ('56477A', '15112A')
DISEASE, BODY, DOOM = ('2E6656', '081A15'), ('3C5488', '0E1428'), ('35503C', '070F0A')
TIME, SENESCENCE, LAW = ('2E6A7A', '081C24'), ('6E5638', '1E160C'), ('6E3470', '180A20')

WHEEL = {}


def wheel(ground):
    def add(fn):
        def draw():
            art = stack(*fn(lambda: Ink(32)))
            return stack(frame(ground), under(alpha(art)), art)
        WHEEL[fn.__name__] = draw
        return fn
    return add


# ------------------------------------------------------------------ key 1, Patient

@wheel(PATIENT)
def open_an_ulcer(new):
    """A swollen sore bursts."""
    skin = new().blob([(1.6, 12.4), (3.6, 10.6), (5.2, 8.4), (10.8, 8.4), (12.4, 10.6), (14.4, 12.4), (8, 14.4)])
    rim = new().oval(8, 9.0, 3.7, 1.75)
    pool = new().oval(8, 9.1, 2.75, 1.1)
    flap = new().poly([(4.5, 9.0), (3.5, 6.6), (6.2, 7.7)]).poly([(11.5, 9.0), (12.5, 6.6), (9.8, 7.7)])
    drops = new()
    for a, near, far, w in ((-90, 3.4, 6.6, 2.0), (-128, 4.6, 7.2, 1.6), (-52, 4.6, 7.2, 1.6), (-157, 5.6, 7.0, 1.0), (-23, 5.6, 7.0, 1.0)):
        drops.line([around(8, 9.2, near, a), around(8, 9.2, far, a)], lambda t, w=w: .25 + w * t)
    return lit(skin.mask, *SWOLLEN, r=1.8), over(lit(np.maximum(rim.mask, flap.mask), '9A4A58', 'C07A80', 'E8B0A8')), lit(pool.mask, *PUS), flat(new().oval(7.2, 8.9, .8, .35).mask, 'FFFFE8'), over(lit(drops.mask, *PUS))


@wheel(PATIENT)
def spit(new):
    """A glob on its way, and the mouth it left."""
    face = new().blob([(1.2, 2.4), (4.4, 2.3), (5.3, 4.2), (5.0, 5.4), (6.9, 7.3), (5.6, 7.9), (5.8, 8.6), (3.6, 9.6), (5.6, 11.0), (5.4, 12.2), (3.6, 13.3), (1.2, 13.6)])
    gape = new().poly([(6.2, 8.2), (2.8, 9.5), (5.8, 11.0)])
    eye = new().dot(3.7, 5.7, .6)
    brow = new().line([(2.8, 4.4), (4.7, 4.9)], .55)
    tail = new().line([(6.2, 9.7), (11.4, 9.0)], lambda t: .3 + 2.4 * t * t)
    glob = new().oval(11.4, 8.9, 2.35, 2.1)
    bits = new().dot(8.4, 7.2, .6).dot(8.8, 11.7, .65).dot(11.9, 5.4, .5)
    return lit(face.mask, *SICKLY, r=1.4), flat(np.minimum(gape.mask, blur(face.mask, 1.2) * 2), '3A1A14'), flat(eye.mask, NIGHT), flat(brow.mask, '5E5034'), over(
        lit(np.maximum(tail.mask, glob.mask), *PUS, r=1.2)), lit(bits.mask, *PUS), flat(new().dot(10.7, 8.0, .55).mask, 'FFFFE0')


@wheel(PATIENT)
def taint(new):
    """A blade that drips."""
    blade = new().poly([(13.3, 1.9), (13.4, 4.4), (6.6, 11.2), (4.6, 9.2), (10.8, 2.5)])
    gleam = new().line([(12.4, 2.8), (5.6, 9.6)], .8)
    slime = new().poly([(13.4, 3.1), (13.5, 4.7), (6.7, 11.4), (5.9, 10.4)])
    for x, y0, y1, w in ((12.5, 5.0, 8.4, 1.15), (10.3, 7.0, 11.6, 1.3), (8.2, 9.0, 11.2, 1.1)):
        slime.line([(x, y0), (x, y1)], w).dot(x, y1, w * .72)
    drop = new().drop(12.5, 9.8, .6).drop(10.3, 12.6, .42)
    guard = new().line([(3.4, 7.8), (8.0, 12.4)], 1.35)
    grip = new().line([(5.2, 10.6), (2.8, 13.0)], 1.45)
    return lit(blade.mask, *IRON), flat(gleam.mask, 'F0F4F8', .9), over(lit(slime.mask, *PUS)), over(lit(drop.mask, *PUS)), over(lit(grip.mask, *WOOD)), over(lit(guard.mask, *IRON))


@wheel(PATIENT)
def sickbed(new):
    """Someone lies in a bed, the covers drawn up."""
    frame_ = new().line([(2.6, 4.6), (2.6, 12.9)], 1.2).line([(13.4, 7.6), (13.4, 12.9)], 1.2).line([(2.6, 11.4), (13.4, 11.4)], 1.4)
    pillow = new().blob([(3.4, 7.4), (6.4, 7.2), (6.8, 9.6), (3.4, 9.9)])
    head = new().oval(5.6, 7.0, 1.75, 1.6)
    cover = new().blob([(6.0, 8.4), (8.0, 6.7), (11.6, 7.0), (13.2, 8.8), (13.2, 10.9), (5.6, 10.9), (5.4, 9.8)])
    fold = new().line([(6.9, 7.6), (6.5, 10.6)], 1.1)
    steam = new().curve([(5.0, 4.4), (5.8, 3.5), (5.0, 2.6)], .6).curve([(8.0, 4.8), (8.8, 3.9), (8.0, 3.0)], .6)
    return lit(frame_.mask, *WOOD), lit(pillow.mask, *PAPER), over(lit(head.mask, *PUS)), over(lit(cover.mask, *SWOLLEN, r=1.4), flat(fold.mask, 'E9E0C8')), flat(steam.mask, 'B7C23A', .85)


@wheel(PATIENT)
def my_strain(new):
    """The Strain under a lens."""
    lens = new().oval(7.2, 7.0, 4.9)
    rim = new().oval(7.2, 7.0, 4.9, width=1.1)
    grip = new().line([(10.9, 10.7), (13.2, 13.0)], 1.9)
    shine = new().arc(7.2, 7.0, 3.9, 3.9, 200, 245, .55)
    return flat(lens.mask, '243026'), germ(7.2, 7.0, 1.95, 8, reach=1.65, knob=.5), flat(shine.mask, WHITE, .8), over(lit(grip.mask, *WOOD)), over(lit(rim.mask, *GLASS))


# ------------------------------------------------------------------ key 2, Office

@wheel(OFFICE)
def take_office(new):
    """One steps in front of the others, a red sash on."""
    others = figure(figure(new(), 4.0, 4.4, .82), 12.0, 4.4, .82)
    one = figure(new(), 8, 2.8, 1.22)
    sash = new().line([(5.9, 7.4), (10.2, 12.6)], 1.5)
    seal = new().dot(9.6, 11.0, 1.15)
    return lit(others.mask, *ASH), over(lit(one.mask, *PAPER, r=1.3), flat(np.minimum(sash.mask, one.mask), 'A8322C')), over(lit(seal.mask, *SURE))


@wheel(OFFICE)
def pending_approval(new):
    """A filed sheet that waits for its hour."""
    page = new().poly([(3.4, 2.6), (9.4, 2.6), (11.4, 4.6), (11.4, 13.0), (3.4, 13.0)])
    corner = new().poly([(9.4, 2.6), (11.4, 4.6), (9.4, 4.6)])
    text = new().line([(4.8, 5.4), (8.4, 5.4)], .65).line([(4.8, 7.2), (9.6, 7.2)], .65).line([(4.8, 9.0), (7.0, 9.0)], .65).line([(4.8, 10.8), (6.4, 10.8)], .65)
    return lit(page.mask, *PAPER, r=1.4), flat(corner.mask, 'A8946A'), flat(text.mask, '6A5A48'), clock(new, 10.4, 10.2, 3.1, RED, 'F8EFDC', ticks=False, hands=()), flat(
        new().line([(10.4, 10.2), (10.4, 8.4)], .75).line([(10.4, 10.2), (11.7, 10.8)], .75).mask, '30201C')


@wheel(OFFICE)
def pass_it_down(new):
    """The blow goes over the head of one, onto the smaller one beside."""
    boss = figure(new(), 5.0, 5.4, .98)
    clerk = figure(new(), 11.5, 8.4, .64)
    a = bent_arrow(new(), [(2.0, 5.4), (4.4, 2.8), (8.4, 2.6), (11.2, 4.6), (11.5, 7.9)], 1.35, 2.7)
    return lit(boss.mask, *PAPER, r=1.2), lit(clerk.mask, *SURE), over(lit(a.mask, *RED))


@wheel(OFFICE)
def loophole(new):
    """Somebody has walked straight through the rule."""
    page = new().poly([(2.9, 2.6), (10.8, 2.2), (11.4, 13.2), (3.4, 13.6)])
    text = new()
    for y in (4.3, 6.3, 8.3, 10.3, 12.0):
        text.line([(4.0, y), (10.2, y - .3)], .6)
    gap = figure(new(), 7.0, 3.9, 1.02)
    who = figure(new(), 10.4, 5.0, 1.02)
    return lit(page.mask, *PAPER, r=1.4), flat(text.mask, '8A7860'), flat(np.clip(gap.mask * 1.3, 0, 1), '140A08'), over(lit(who.mask, *PUS, r=1.2))


@wheel(OFFICE)
def read_the_superior(new):
    """An eye on the one who wears the crown."""
    crown = new().poly([(4.2, 7.0), (3.6, 2.9), (6.1, 4.8), (8, 2.0), (9.9, 4.8), (12.4, 2.9), (11.8, 7.0)])
    gems = new().dot(8, 5.6, .7)
    eye = new().blob([(2.6, 10.8), (5.0, 8.6), (8, 7.9), (11.0, 8.6), (13.4, 10.8), (11.0, 12.9), (8, 13.6), (5.0, 12.9)])
    iris, pupil = new().dot(8, 10.7, 2.1), new().dot(8, 10.7, 1.0)
    return lit(crown.mask, *SURE), flat(gems.mask, 'A8322C'), over(lit(eye.mask, *PAPER, r=1.3), lit(iris.mask, *PUS), flat(pupil.mask, NIGHT), flat(new().dot(7.2, 9.9, .5).mask, WHITE))


# ------------------------------------------------------------------ key 3, Corruption

@wheel(CORRUPTION)
def corrupt(new):
    """A sound apple, and what lives in it."""
    apple = new().blob([(8, 5.2), (10.4, 4.2), (13.0, 6.0), (12.8, 9.6), (10.6, 13.0), (8, 12.8), (5.4, 13.0), (3.2, 9.6), (3.0, 6.0), (5.6, 4.2)])
    stem = new().curve([(8, 5.4), (8.2, 3.8), (9.2, 2.6)], .85)
    rot = new().blob([(9.0, 6.6), (12.2, 6.4), (13.4, 9.4), (10.8, 13.2), (8.4, 11.4), (7.6, 8.8)])
    hole = new().oval(10.2, 9.6, 1.5, 1.4)
    worm = new().curve([(10.2, 9.8), (11.8, 8.6), (12.6, 6.6), (13.8, 5.8)], 1.5)
    eye = new().dot(13.9, 5.6, .32)
    rings = new().line([(11.4, 8.2), (12.4, 9.0)], .3).line([(12.0, 7.0), (13.2, 7.6)], .3)
    return lit(stem.mask, *WOOD), lit(apple.mask, *RED, r=1.8), flat(np.minimum(rot.mask, apple.mask), '4A3420', .82), flat(hole.mask, NIGHT), over(
        lit(worm.mask, *PUS), flat(rings.mask, '5E6A14'), flat(eye.mask, NIGHT))


@wheel(CORRUPTION)
def parasitic_counterpart(new):
    """A face held up by something that has none."""
    thing = new().blob([(9.6, 2.4), (12.8, 4.2), (13.2, 8.0), (11.8, 11.6), (9.2, 13.4), (6.8, 11.6), (6.2, 7.0), (7.0, 3.6)])
    glint = new().line([(11.2, 6.2), (12.4, 5.8)], .95).line([(11.4, 9.6), (12.2, 9.8)], .5)
    mask = new().blob([(2.6, 3.6), (5.4, 2.8), (8.8, 3.6), (9.3, 6.6), (8.6, 10.2), (6.0, 12.8), (3.4, 10.4), (2.4, 7.0)])
    holes = new().oval(4.5, 6.5, .85, .65).oval(7.3, 6.5, .85, .65)
    smile = new().curve([(4.2, 9.3), (5.9, 10.5), (7.6, 9.3)], .6)
    string = new().curve([(9.0, 5.2), (10.8, 4.0), (12.6, 4.4)], .45)
    return lit(thing.mask, '1A2032', '2A3144', '46547A', '7488B4', r=1.4), flat(glint.mask, 'D8E83A'), flat(string.mask, 'A8322C'), over(
        lit(mask.mask, *PAPER, r=1.4), flat(holes.mask, NIGHT), flat(smile.mask, 'A8322C'))


@wheel(CORRUPTION)
def live_off_the_host(new):
    """A tick, nearly full."""
    legs = new()
    for s in (-1, 1):
        for y0, x1, y1, x2, y2 in ((5.2, 3.4, 3.8, 4.6, 2.2), (6.0, 4.9, 5.4, 6.4, 4.6), (7.0, 5.0, 7.4, 6.4, 8.4), (7.8, 4.4, 9.6, 5.4, 11.6)):
            legs.line([(8 + s * 1.2, y0), (8 + s * x1, y1), (8 + s * x2, y2)], .75)
    sac = new().oval(8, 9.7, 3.9, 4.1)
    head = new().oval(8, 4.7, 1.8, 1.7).line([(7.4, 3.6), (7.4, 2.2)], .55).line([(8.6, 3.6), (8.6, 2.2)], .55)
    stripe = new().line([(8, 7.2), (8, 12.6)], .5).line([(6.0, 8.6), (6.0, 11.4)], .45).line([(10.0, 8.6), (10.0, 11.4)], .45)
    return lit(legs.mask, *RUST), over(lit(sac.mask, *RED, r=2.2), flat(stripe.mask, '5A1410', .75), flat(new().oval(6.6, 7.8, .8, .6).mask, 'FFD8C8', .9)), over(lit(head.mask, *RUST))


@wheel(CORRUPTION)
def collapse(new):
    """An office whose pillars give way."""
    roof = new().poly(turned([(-5.6, 1.4), (0, -2.6), (5.6, 1.4)], 7.6, 5.2, 13)).poly(turned([(-5.6, 1.6), (5.6, 1.6), (5.6, 2.9), (-5.6, 2.9)], 7.6, 5.2, 13))
    p = new().line([(4.2, 7.0), (4.0, 12.0)], 1.55).line([(7.0, 7.8), (8.4, 9.8)], 1.5).line([(7.0, 10.8), (6.8, 12.0)], 1.5).line([(11.0, 9.4), (13.0, 11.8)], 1.5)
    base = new().line([(2.8, 13.0), (13.0, 13.0)], 1.2)
    crack = new().line([(7.4, 3.0), (8.2, 4.8), (7.2, 6.0), (8.0, 7.8)], .65)
    dust = new().dot(9.8, 11.8, .6).dot(10.6, 12.4, .4).dot(2.8, 9.4, .5).dot(13.2, 8.6, .4)
    return lit(base.mask, *ASH), lit(p.mask, *PAPER), over(lit(roof.mask, *PAPER, r=1.3), flat(crack.mask, NIGHT)), flat(dust.mask, 'D8CCA8')


# ------------------------------------------------------------------ key 4, Disease

@wheel(DISEASE)
def release(new):
    """A breath of pathogens goes out in every direction."""
    middle = new().dot(8, 8, 1.7)
    puffs, thin = new(), new()
    for i in range(8):
        a = 360 * i / 8 + 11
        thin.line([around(8, 8, 2.2, a), around(8, 8, 4.6, a)], lambda t: .35 + .5 * t)
        puffs.dot(*around(8, 8, 5.3, a), 1.05 if i % 2 else .85)
        puffs.dot(*around(8, 8, 3.4, a + 22), .42)
    return glow(middle.mask, 3.4, 'B7C23A', .8), flat(thin.mask, 'B7C23A', .8), over(lit(puffs.mask, *PUS)), over(lit(middle.mask, 'B7C23A', 'E4F07A', 'FFFFE0'))


@wheel(DISEASE)
def let_it_sleep(new):
    """The germ sleeps."""
    lids = new().arc(5.2, 9.0, 1.15, 1.0, 10, 170, .75).arc(8.6, 9.0, 1.15, 1.0, 10, 170, .75)
    return germ(6.9, 9.4, 3.5, 10, SWOLLEN, turn=-90, reach=1.36, knob=.7, spots=False), flat(lids.mask, NIGHT), flat(new().line([(6.3, 11.5), (7.5, 11.5)], .6).mask, NIGHT), over(
        flat(zed(new(), 10.0, 2.6, 2.7, .85).mask, 'F4F8E0')), over(flat(zed(new(), 12.4, 6.6, 1.5, .7).mask, 'F4F8E0'))


@wheel(DISEASE)
def outbreak(new):
    """The germ is awake."""
    rays = star(new(), 8, 8, 6.4, .55, 12)
    eyes = new().poly([(4.9, 6.6), (7.4, 7.9), (6.9, 9.1), (5.4, 8.8)]).poly([(11.1, 6.6), (8.6, 7.9), (9.1, 9.1), (10.6, 8.8)])
    mouth = new().poly([(6.0, 10.2), (7.0, 9.8), (8, 10.3), (9.0, 9.8), (10.0, 10.2), (9.2, 11.6), (6.8, 11.6)])
    body = new().dot(8, 8.6, 3.9)
    return lit(rays.mask, *RED), over(lit(body.mask, *PUS, r=1.8), flat(eyes.mask, '3A0806'), flat(new().dot(6.5, 8.0, .42).dot(9.5, 8.0, .42).mask, 'FF6A4A'), flat(mouth.mask, '3A0806'))


@wheel(DISEASE)
def mutate(new):
    """A strand with one rung that was not there before."""
    ys = np.linspace(1.8, 14.2, 41)
    a = [(8 + 3.7 * SIN(TAU * (y - 8) / 11.5 + math.pi / 2), y) for y in ys]
    b = [(16 - x, y) for x, y in a]
    rungs, odd = new(), new().line([a[20], b[20]], 1.5)
    for i in (1, 4, 15, 25, 36, 39):
        rungs.line([a[i], b[i]], .7)
    front, back = new().line(a, 1.45), new().line(b, 1.45)
    return flat(rungs.mask, 'DCEAD0'), over(lit(back.mask, *SWOLLEN)), over(lit(front.mask, *PUS)), over(lit(odd.mask, *RED), lit(new().dot(*a[20], 1.35).dot(*b[20], 1.35).mask, *RED))


@wheel(DISEASE)
def patient_zero(new):
    """The one it began with, ringed in red."""
    who = figure(new(), 8, 3.6, 1.12)
    sores = new().dot(7.2, 8.6, .55).dot(9.2, 9.8, .6).dot(7.6, 11.0, .45)
    ring = new().oval(8, 8, 5.6, 6.2, 1.15)
    return over(lit(ring.mask, *RED)), over(lit(who.mask, *PUS, r=1.3), flat(sores.mask, '4A5A10'))


@wheel(DISEASE)
def call_it_back(new):
    """All of it comes home to one hand."""
    h = hand(new(), 8, 12.0, .72, 0, 1, 1.4)
    trails, motes = new(), new()
    for pts, r in (([(8, 1.2), (8, 2.6), (8, 4.2)], 1.45), ([(1.9, 3.6), (2.1, 5.8), (3.1, 7.4)], 1.35), ([(14.1, 3.6), (13.9, 5.8), (12.9, 7.4)], 1.35)):
        trails.curve(pts, lambda t, r=r: .3 + 1.7 * r * t)
        motes.dot(*pts[-1], r)
    return over(lit(np.maximum(trails.mask, motes.mask), *PUS)), over(lit(h.mask, *PAPER))


# ------------------------------------------------------------------ key 5, Putrid Body

@wheel(BODY)
def rot_away(new):
    """Half a face, and half of what is under it."""
    face = new().blob([(8, 2.6), (11.4, 3.6), (12.8, 7.0), (11.8, 10.4), (9.8, 13.4), (6.2, 13.4), (4.2, 10.4), (3.2, 7.0), (4.6, 3.6)])
    half = new().poly([(0, 0), (8.4, 0), (7.4, 4), (8.6, 6.6), (7.4, 9), (8.6, 11.4), (7.8, 16), (0, 16)])
    left = np.minimum(face.mask, half.mask)
    eye = new().line([(4.9, 7.2), (6.6, 7.4)], .85)
    hole = new().oval(10.4, 7.4, 1.35, 1.6).poly([(8.6, 9.0), (9.4, 10.4), (8.4, 10.4)])
    teeth = new().line([(8.8, 12.0), (11.0, 11.8)], .5).line([(9.3, 11.2), (9.3, 13)], .4).line([(10.4, 11.2), (10.4, 13)], .4)
    mouth = new().line([(5.6, 11.4), (7.6, 11.4)], .6)
    bits = new().dot(13.4, 10.4, .45).dot(13.0, 12.0, .5).dot(12.0, 13.4, .4)
    return lit(face.mask, *BONE, r=1.5), flat(hole.mask, NIGHT), flat(teeth.mask, '4A4430'), lit(left, *PUS, r=1.5), flat(eye.mask, '2A3008'), flat(mouth.mask, '2A3008'), flat(bits.mask, 'BDB595')


@wheel(BODY)
def dissolve(new):
    """Half of the body has already drifted off."""
    whole = figure(new(), 9.6, 2.0, 1.42)
    x, y = np.meshgrid(np.linspace(0, 16, 32), np.linspace(0, 16, 32))
    solid = np.clip((x - 6.6 - .36 * np.maximum(0, y - 5.4) + .5 * np.sin(y * 2.6)) * 1.8, 0, 1)
    swarm = new()
    for a, b, r in ((6.3, 5.9, .6), (6.9, 8.4, .8), (8.1, 10.6, .85), (8.6, 12.9, .8), (5.2, 7.4, .7), (6.0, 10.2, .85), (6.6, 12.5, .8), (4.0, 9.2, .75), (4.6, 11.9, .75), (3.6, 6.4, .5), (2.4, 8.0, .5), (2.7, 10.8, .55), (4.6, 4.6, .42)):
        swarm.dot(a, b, r)
    return lit(swarm.mask, *PUS), over(lit(np.minimum(whole.mask, solid), *PUS, r=1.4))


@wheel(BODY)
def divide(new):
    """One becomes two."""
    cell = new().blob(turned([(-6.5, 0), (-5.4, -3.0), (-2.9, -3.3), (0, -.75), (2.9, -3.3), (5.4, -3.0), (6.5, 0), (5.4, 3.0), (2.9, 3.3), (0, .75), (-2.9, 3.3), (-5.4, 3.0)], 8, 8, -35))
    inner = np.clip(blur(cell.mask, 1.4) * 2.3 - 1.2, 0, 1)
    a, b = turned([(-3.6, 0), (3.6, 0)], 8, 8, -35)
    seeds = new().oval(*a, 1.35, 1.35).oval(*b, 1.35, 1.35)
    bits = new().dot(a[0] + 1.6, a[1] + 1.5, .42).dot(a[0] - 1.7, a[1] - 1.0, .42).dot(b[0] + 1.6, b[1] + 1.1, .42).dot(b[0] - 1.4, b[1] - 1.5, .42)
    return lit(cell.mask, *PUS), flat(inner, '55651A', .75), flat(bits.mask, 'DDE88A'), over(lit(seeds.mask, *SWOLLEN))


@wheel(BODY)
def reservoir(new):
    """A small self, asleep in somebody else."""
    host = new().oval(8, 3.4, 1.9, 1.9).blob([(5.8, 5.2), (10.2, 5.2), (13.0, 6.8), (13.2, 10.8), (11.8, 14.0), (4.2, 14.0), (2.8, 10.8), (3.0, 6.8)])
    room_ = new().oval(8, 9.9, 3.5, 3.6)
    seed = figure(new(), 8, 6.9, .74)
    return lit(host.mask, *SWOLLEN, r=1.4), flat(room_.mask, '0E1322'), glow(seed.mask, 1.6, 'B7C23A', .55), over(lit(seed.mask, *PUS))


def _lances(new, count, colors, core, turn=0.0):
    rays = new()
    for i in range(count):
        a = turn + 360 * i / count
        rays.line([around(8, 8, 1.2, a), around(8, 8, 6.5 if i % 2 == 0 else 4.7, a)], lambda t: 1.5 * (1 - t) + .22)
    return over(lit(rays.mask, *colors)), glow(new().dot(8, 8, 2.0).mask, 2.4, core, .9), flat(new().dot(8, 8, 1.7).mask, WHITE)


@wheel(BODY)
def burst(new):
    """It comes apart as lances of light."""
    return _lances(new, 14, ('B7C23A', 'E6F08A', 'FFFFD8', 'FFFFFF'), 'FFFFD8')


@wheel(BODY)
def mythical_form(new):
    """Something swollen, far too large, that looks back."""
    body = new().blob([(8, 1.9), (10.4, 2.8), (11.0, 5.0), (13.6, 6.4), (14.0, 10.0), (12.6, 13.4), (8, 14.0), (3.4, 13.4), (2.0, 10.0), (2.4, 6.4), (5.0, 5.0), (5.6, 2.8)])
    sores = new().oval(5.0, 8.2, 1.15, 1.0).oval(11.4, 8.8, 1.05, .95).oval(8.2, 11.4, 1.35, 1.1).oval(4.6, 11.4, .7, .6).oval(11.4, 11.8, .65, .6)
    pus = new().oval(4.9, 8.1, .6, .5).oval(11.3, 8.7, .55, .5).oval(8.1, 11.3, .75, .6)
    eyes = new().oval(6.8, 4.5, .75, .6).oval(9.2, 4.5, .75, .6)
    return lit(body.mask, '161C2E', '2A3144', '51648E', 'A0B6DE', r=2.0), flat(sores.mask, '86921F'), flat(pus.mask, 'EEF59A'), flat(eyes.mask, 'F4FF6A')


# ------------------------------------------------------------------ key 6, Decay and Doom

@wheel(DOOM)
def decline(new):
    """A flower that has had its day."""
    stem = new().curve([(4.4, 13.6), (4.4, 9.0), (5.4, 4.8), (8.0, 2.8), (10.4, 4.2)], 1.1)
    leaf_ = new().poly([(4.5, 9.4), (7.0, 10.0), (7.6, 12.4), (5.6, 11.6)])
    bloom = new().blob([(10.4, 3.4), (12.6, 4.8), (13.4, 8.0), (12.6, 10.4), (11.6, 8.8), (10.4, 10.8), (9.2, 8.8), (8.0, 10.0), (7.6, 7.4), (8.6, 4.8)])
    folds = new().line([(10.4, 5.0), (10.4, 8.8)], .5).line([(9.4, 5.2), (8.8, 8.0)], .45).line([(11.6, 5.4), (12.2, 8.4)], .45)
    fallen = new().oval(10.2, 13.0, 1.4, .75).oval(12.8, 12.6, .85, .55)
    return lit(stem.mask, *PUS), over(lit(leaf_.mask, *RUST)), over(lit(bloom.mask, '5A2A30', '8A4A4A', 'B87A66', 'E8B898', r=1.4), flat(folds.mask, '4A2026', .8)), over(lit(fallen.mask, 'A8705C', 'C89A80', 'E8C8A8'))


@wheel(DOOM)
def certain_death(new):
    """A skull in the greenish black beam."""
    beam = new().poly([(4.4, 0.6), (11.6, 0.6), (13.4, 15.4), (2.6, 15.4)])
    inner = new().poly([(6.2, 0.6), (9.8, 0.6), (10.8, 15.4), (5.2, 15.4)])
    dish = new().oval(8, 8, 6.75).mask
    return flat(np.minimum(beam.mask, dish), '3E8A4C', .85), flat(np.minimum(inner.mask, dish), '07130B'), skull(new, 8, 8, .84, ('5C8A54', 'A8CC92', 'DCEEC4', 'FFFFFF'))


@wheel(DOOM)
def sure_hit(new):
    """A dark yellow line that turns corners until it is there."""
    goal = new().oval(11.0, 11.0, 2.7, width=.85).dot(11.0, 11.0, .9)
    path = [(2.6, 11.8), (5.6, 11.8), (5.6, 4.2), (11.0, 4.2)]
    beam = new().line(path, 1.35)
    head = arrow(new(), (11.0, 3.55), (11.0, 9.9), 1.35, 2.7)
    m = np.maximum(beam.mask, head.mask)
    return over(lit(goal.mask, *RED)), glow(m, 1.6, 'E6C452', .5), over(lit(m, *SURE))


@wheel(DOOM)
def the_left_hand(new):
    """The hand nobody may look at."""
    h = hand(new(), 8.4, 9.2, .98, 0, -1, 1.0, 1.12)
    veins = new().line([(8.4, 12.6), (8.0, 9.2), (6.4, 6.6)], .42).line([(8.0, 9.4), (9.6, 7.0)], .42).line([(8.3, 11.0), (10.2, 9.2)], .42)
    eye = new().blob([(6.6, 9.7), (8.4, 8.4), (10.3, 9.7), (8.4, 11.0)])
    return glow(h.mask, 2.4, '7E94BE', .75), over(lit(h.mask, *SWOLLEN, r=1.3), flat(veins.mask, '2A3144', .8), flat(eye.mask, '0E1424'), flat(new().dot(8.4, 9.7, .72).mask, 'EEF59A'))


@wheel(DOOM)
def withering_palm(new):
    """An arrow comes to nothing in front of a palm."""
    h = hand(new(), 5.9, 10.4, .76, -8, -1, .75, 1.15)
    shaft = new().line([(10.3, 5.7), (13.4, 2.6)], 1.0)
    feather = new().line([(12.0, 4.0), (12.2, 2.0)], .75).line([(12.0, 4.0), (14.0, 3.8)], .75).line([(11.2, 4.8), (11.4, 3.0)], .7).line([(11.2, 4.8), (13.0, 4.6)], .7)
    dust = new()
    for x, y, r in ((9.8, 6.9, .62), (11.0, 7.0, .5), (9.9, 8.6, .55), (11.4, 8.6, .6), (10.6, 10.2, .5), (12.2, 10.4, .55), (11.0, 11.9, .6), (12.6, 12.2, .42), (10.2, 13.2, .45), (12.8, 8.0, .4)):
        dust.dot(x, y, r)
    return over(lit(shaft.mask, *WOOD), lit(feather.mask, *PAPER)), lit(dust.mask, *BONE), over(lit(h.mask, *SWOLLEN, r=1.2))


@wheel(DOOM)
def grave_dirt(new):
    """Clods of a grave, thrown like shot."""
    stone = new().poly([(2.0, 13.4), (2.0, 7.2), (2.8, 5.4), (4.4, 4.7), (6.0, 5.4), (6.8, 7.2), (6.8, 13.4)])
    cross = new().line([(4.4, 6.6), (4.4, 10.4)], .8).line([(3.1, 7.9), (5.7, 7.9)], .8)
    clods, trails = new(), new()
    for x, y, r, (fx, fy) in ((11.6, 3.9, 1.75, (6.8, 8.4)), (12.9, 8.0, 1.5, (7.2, 9.8)), (11.4, 11.6, 1.55, (7.2, 11.4)), (8.9, 6.0, .7, (6.9, 8.0)), (9.7, 9.1, .75, (7.4, 9.6))):
        trails.line([(fx, fy), (x, y)], lambda t, r=r: .15 + r * 1.2 * t)
        clods.poly([around(x, y, r * (1.06 if i % 2 else .82), i * 51 + x * 20) for i in range(7)])
    return flat(trails.mask, 'C8AC7C', .6), over(lit(stone.mask, *ASH, r=1.3), flat(cross.mask, '2A2824')), over(lit(clods.mask, '4A3018', '7A5630', 'A87E4C', 'E0BC88'))


# ------------------------------------------------------------------ key 7, Time

def _waves(new, y, colors=WATER, width=1.2):
    return lit(new().curve([(2.2, y + .5), (4.4, y - .7), (6.6, y + .4), (8.8, y + 1.2), (11.0, y + .1), (13.8, y - .7)], lambda t: .5 + width * SIN(math.pi * (.08 + .84 * t))).mask, *colors)


@wheel(TIME)
def the_rivers_pace(new):
    """A clock sinks in a river."""
    return clock(new, 8, 6.4, 4.4), over(_waves(new, 9.6)), over(_waves(new, 12.2, ('2E6474', '5C98A8', '93C4D0', 'E8FAFF')))


@wheel(TIME)
def cut_the_moment(new):
    """A clock cut in two; the halves slide apart."""
    a = np.asarray(clock(new, 8, 8, 5.2, hands=((0, .62), (90, .6)))).copy()
    y, x = np.mgrid[0:32, 0:32]
    side = (x - 15.5) * .78 + (y - 15.5)
    out = Image.new('RGBA', (32, 32))
    for keep, dx, dy in ((side < 0, 1, -3), (side >= 0, -1, 3)):
        half = a.copy()
        half[~keep, 3] = 0
        moved = Image.new('RGBA', (32, 32))
        moved.paste(Image.fromarray(half, 'RGBA'), (dx, dy))
        out.alpha_composite(moved)
    slash = new().line([(14.6, 2.9), (1.4, 13.1)], lambda t: .1 + 1.0 * SIN(math.pi * t))
    return out, over(flat(slash.mask, WHITE))


# ------------------------------------------------------------------ key 7, Senescence

@wheel(SENESCENCE)
def old_age(new):
    """Bent over a stick."""
    robe = new().blob([(6.6, 4.6), (9.6, 4.8), (10.0, 6.6), (8.8, 9.0), (9.2, 13.6), (3.4, 13.6), (3.4, 9.0), (4.2, 6.2)])
    head = new().oval(10.4, 5.0, 1.75, 1.7)
    beard = new().poly([(9.8, 5.6), (12.2, 5.8), (11.8, 10.2), (10.4, 8.2)])
    arm = new().line([(7.4, 7.4), (9.4, 9.2), (12.2, 8.8)], 1.1)
    stick = new().line([(12.6, 7.2), (12.6, 13.6)], .8)
    return lit(robe.mask, *ASH, r=1.4), over(lit(head.mask, *SICKLY)), over(lit(beard.mask, 'B0ACA0', 'E0DCD0', 'FFFFFF')), over(lit(stick.mask, *WOOD)), over(lit(arm.mask, *ASH))


def leaf(new, x, y, k, turn, colors):
    body = new().blob(turned([(0, -4), (2.0, -2.0), (2.1, .6), (0, 3.4), (-2.1, .6), (-2.0, -2.0)], x, y, turn, k))
    rib = new().line(turned([(0, -3.2), (0, 5.2)], x, y, turn, k), .5 * max(k, .8))
    veins = new()
    for b in (-1.2, .8):
        veins.line(turned([(0, b + .9), (1.4, b - .5)], x, y, turn, k), .35).line(turned([(0, b + .9), (-1.4, b - .5)], x, y, turn, k), .35)
    return over(lit(body.mask, *colors, r=1.1), flat(veins.mask, colors[0], .7), flat(rib.mask, colors[0]))


@wheel(SENESCENCE)
def the_years_fall(new):
    """Leaves come down, each year's a little deader."""
    return (leaf(new, 5.2, 5.0, .92, -38, PUS), leaf(new, 11.2, 7.2, .92, 34, RUST), leaf(new, 6.8, 11.3, .8, 58, ('5E5648', '8E8470', 'BCB298', 'E8E0C4')))


@wheel(SENESCENCE)
def it_is_obsolete(new):
    """A gear rusted through."""
    g = new().oval(8, 8, 4.4)
    for i in range(8):
        if i in (1, 4):
            continue
        a = i * 45 - 90
        g.line([around(8, 8, 3.6, a), around(8, 8, 5.7, a)], 2.0)
    g.cut(new().dot(8, 8, 1.75))
    g.cut(new().poly([(8.2, 7.6), (14, 2.0), (13.6, 6.0), (9.2, 8.6)]).poly([(6, 14), (7.4, 11.2), (8.2, 12.0), (8.4, 14)]))
    crack = new().line([(6.7, 9.2), (5.4, 10.0), (5.2, 11.4)], .55)
    flakes = new().poly([(11.0, 4.4), (12.8, 3.4), (13.0, 5.2)]).dot(12.8, 7.0, .55).dot(8.0, 13.2, .55)
    spots = new().dot(5.2, 6.2, .75).dot(9.6, 11.0, .8).dot(4.6, 8.6, .5)
    return lit(g.mask, *RUST), flat(np.minimum(spots.mask, g.mask), 'E08A3A', .8), flat(crack.mask, NIGHT), lit(flakes.mask, *RUST)


# ------------------------------------------------------------------ key 7, Second Law

@wheel(LAW)
def the_arrow(new):
    """It points one way."""
    a = new().poly([(2.6, 6.7), (8.6, 6.7), (8.6, 3.6), (13.8, 8), (8.6, 12.4), (8.6, 9.3), (2.6, 9.3)])
    gone = new().line([(3.8, 4.4), (6.6, 4.4)], .7).line([(3.8, 11.6), (6.6, 11.6)], .7)
    return flat(gone.mask, 'C8A4D4', .8), lit(a.mask, *PAPER, r=1.3)


@wheel(LAW)
def equilibrium(new):
    """Two vessels, one level."""
    glass = new().poly([(3.0, 3.0), (6.6, 3.0), (6.6, 10.2), (9.4, 10.2), (9.4, 3.0), (13.0, 3.0), (13.0, 13.4), (3.0, 13.4)])
    space = new().poly([(3.8, 2.6), (5.8, 2.6), (5.8, 11.0), (10.2, 11.0), (10.2, 2.6), (12.2, 2.6), (12.2, 12.6), (3.8, 12.6)])
    level = np.clip((np.linspace(0, 16, 32) - 6.6) * 2, 0, 1)[:, None]
    line = new().line([(2.2, 7.1), (13.8, 7.1)], .5)
    return lit(glass.mask, *GLASS), flat(space.mask, '1C1024'), lit(space.mask * level, *RED), flat(np.minimum(line.mask, space.mask), 'FFD8C8')


@wheel(LAW)
def one_virus(new):
    """A single virus, on its six legs."""
    head = new().poly([(8, 1.8), (11.0, 3.4), (11.0, 6.6), (8, 8.2), (5.0, 6.6), (5.0, 3.4)])
    facets = new().line([(8, 1.8), (8, 5.0), (5.0, 6.6)], .4).line([(8, 5.0), (11.0, 6.6)], .4).line([(5.0, 3.4), (8, 5.0), (11.0, 3.4)], .4)
    neck = new().line([(8, 8.0), (8, 11.2)], 1.6)
    legs = new().line([(8, 11.0), (4.8, 9.0), (2.8, 13.4)], .75).line([(8, 11.0), (11.2, 9.0), (13.2, 13.4)], .75).line([(8, 11.2), (6.4, 10.6), (5.6, 13.8)], .7).line([(8, 11.2), (9.6, 10.6), (10.4, 13.8)], .7)
    return lit(legs.mask, *PUS), over(lit(neck.mask, *PUS)), over(lit(head.mask, *PUS, r=1.4), flat(facets.mask, '46520F', .8))


@wheel(LAW)
def ragnarok(new):
    """The horn that is blown once, under the last sun."""
    sun = new().dot(6.0, 6.2, 3.7)
    path = smooth([(2.4, 11.0), (5.4, 12.2), (8.8, 11.2), (11.2, 8.0), (12.0, 4.4)])
    horn = new().line(path, lambda t: .95 + 3.2 * t ** 1.5)
    mouth = turned([(2.15 * COS(a), 1.0 * SIN(a)) for a in np.linspace(0, TAU, 25)], 12.2, 3.6, 8)
    bands = new().line([(5.2, 11.2), (5.0, 13.2)], .75).line([(8.0, 10.2), (9.6, 12.6)], .8)
    tip = new().dot(2.4, 10.9, .9)
    return glow(sun.mask, 2.0, 'E0603A', .6), lit(sun.mask, '7A1E22', 'B43A2A', 'E0702E', 'F8C060', r=2.0), over(
        lit(horn.mask, *BONE), flat(np.minimum(bands.mask, horn.mask), 'B8901F'), flat(new().poly(mouth).mask, '2A1A0C'), lit(new().line(mouth, .6).mask, *SURE), lit(tip.mask, *SURE))


# ------------------------------------------------------------------ choices inside an entry

@wheel(TIME)
def pace_faster(new):
    a = new()
    for x in (3.2, 6.8, 10.4):
        chevron(a, x, 8, 3.7, 1.9)
    return lit(a.mask, *WATER),


@wheel(TIME)
def pace_slower(new):
    """A snail."""
    body = new().curve([(2.4, 12.4), (6.0, 12.0), (10.2, 12.0), (12.0, 10.6), (12.4, 7.8)], lambda t: .9 + 1.4 * min(1, t * 2))
    horns = new().line([(12.0, 7.4), (11.2, 4.8)], .55).line([(12.8, 7.2), (13.6, 5.2)], .55).dot(11.1, 4.5, .55).dot(13.7, 4.8, .5)
    shell = new().dot(6.9, 7.6, 4.0)
    curl = new().curve([(9.6, 9.6), (7.4, 10.4), (4.7, 8.6), (5.0, 5.8), (7.4, 5.0), (9.0, 6.6), (8.2, 8.4), (6.8, 8.0)], .65)
    return lit(body.mask, *SICKLY), lit(horns.mask, *SICKLY), over(lit(shell.mask, *WATER, r=1.8), flat(curl.mask, '2E5A66'))


@wheel(TIME)
def pace_broken(new):
    """A line that beats out of all measure."""
    jag = new().line([(2.2, 8.4), (4.0, 8.4), (5.0, 3.4), (6.6, 12.8), (7.8, 6.4), (8.8, 9.6), (10.0, 2.8), (11.4, 12.4), (12.4, 8.0), (13.8, 8.0)], 1.15)
    return lit(jag.mask, *RED),


def _event(new, missing):
    """Beginning, process, outcome: a seed, a stem, a fruit in a row; the one that is taken is crossed out."""
    x = (3.8, 8, 12.2)[missing]
    line = new().line([(3.4, 8), (12.6, 8)], .8)
    beads = new()
    for i, cx in enumerate((3.8, 8, 12.2)):
        if i != missing:
            beads.dot(cx, 8, 1.75)
    cross = new().line([(x - 2.0, 5.4), (x + 2.0, 10.6)], 1.25).line([(x + 2.0, 5.4), (x - 2.0, 10.6)], 1.25)
    hole = new().dot(x, 8, 1.75)
    return flat(line.mask, '93B8C0'), over(lit(beads.mask, *WATER)), over(flat(hole.mask, '0C2028')), over(lit(cross.mask, *RED))


@wheel(TIME)
def no_beginning(new):
    return _event(new, 0)


@wheel(TIME)
def no_process(new):
    return _event(new, 1)


@wheel(TIME)
def no_outcome(new):
    return _event(new, 2)


@wheel(BODY)
def burst_certain(new):
    """The lances kill: whoever is close."""
    return (*_lances(new, 12, ('1F4A2E', '3E7A48', '7CC07C', 'D0FFC0'), '4C8A56'), skull(new, 8, 8.2, .56, ('5C8A54', 'A8CC92', 'DCEEC4', 'FFFFFF')))


@wheel(BODY)
def burst_sure(new):
    """One light, and it finds each of them round every corner."""
    a, goals = new(), new()
    a.line([(3.8, 8), (12.0, 8)], 1.15).line([(6.6, 8), (6.6, 3.8), (11.2, 3.8)], 1.15).line([(6.6, 8), (6.6, 12.2), (11.2, 12.2)], 1.15)
    for x, y in ((11.6, 3.8), (13.0, 8), (11.6, 12.2)):
        goals.dot(x, y, 1.45)
    core = new().dot(3.8, 8, 2.1)
    return glow(core.mask, 2.0, 'FFF3BC', .8), over(lit(a.mask, *SURE)), over(lit(goals.mask, *RED)), over(lit(core.mask, 'E6C452', 'FFF3BC', 'FFFFFF'))


@wheel(LAW)
def form_swollen(new):
    """The swollen body, the hand as big as itself."""
    body = new().oval(5.0, 5.0, 1.8, 1.7).blob([(3.6, 6.2), (6.6, 6.2), (8.0, 8.2), (7.8, 11.4), (6.6, 13.6), (3.4, 13.6), (2.2, 11.0), (2.2, 8.0)])
    h = hand(new(), 10.6, 7.4, .74, 8, -1, 1.0, 1.2)
    pus = new().dot(4.2, 9.2, .75).dot(6.0, 11.4, .7)
    eyes = new().dot(4.4, 4.9, .4).dot(5.8, 4.9, .4)
    return lit(body.mask, '161C2E', '2A3144', '51648E', 'A0B6DE', r=1.6), flat(pus.mask, 'D8E05A'), flat(eyes.mask, 'F4FF6A'), over(lit(h.mask, *SWOLLEN))


@wheel(LAW)
def form_time(new):
    """A giant of slow water."""
    who = figure(new(), 8, 1.9, 1.5)
    falls = new()
    for x, y0, y1 in ((6.2, 7.6, 12.6), (8.0, 8.2, 13.6), (9.8, 7.4, 12.2)):
        falls.line([(x, y0), (x, y1)], .5)
    rings = new().oval(8, 13.4, 5.2, 1.2, .7)
    return lit(rings.mask, *WATER), over(lit(who.mask, *WATER, r=1.8), flat(falls.mask, '4E8492', .8), flat(new().dot(7.2, 3.9, .4).dot(8.8, 3.9, .4).mask, '1E4650'))


@wheel(LAW)
def form_decay(new):
    """An ancient, hunched and harmless thing, taller than the trees."""
    cloak = new().blob([(6.4, 3.4), (9.4, 2.6), (12.0, 4.6), (12.8, 9.0), (13.2, 13.8), (3.4, 13.8), (4.0, 9.4), (4.4, 6.0)])
    face = new().oval(6.2, 6.4, 1.7, 1.9)
    hood = new().arc(6.6, 6.2, 2.5, 2.7, 150, 380, 1.0)
    beard = new().poly([(4.8, 7.4), (7.6, 7.4), (6.6, 12.2), (5.6, 12.6)])
    eyes = new().dot(5.6, 6.2, .38).dot(7.0, 6.2, .38)
    holes = new().poly([(10.0, 13.9), (10.6, 11.8), (11.4, 13.9)]).poly([(7.6, 13.9), (8.2, 12.6), (8.8, 13.9)]).dot(11.0, 8.6, .55).dot(9.6, 10.6, .45)
    trees = new().poly([(2.0, 13.8), (2.9, 11.2), (3.8, 13.8)]).poly([(12.6, 13.6), (13.4, 11.6), (14.2, 13.6)])
    return lit(cloak.mask, *RUST, r=1.8), flat(holes.mask, '20140C'), over(lit(hood.mask, *RUST), lit(face.mask, *SICKLY)), flat(eyes.mask, NIGHT), over(lit(beard.mask, 'B0ACA0', 'E0DCD0', 'FFFFFF')), over(lit(trees.mask, *DOOM_TREES))


DOOM_TREES = ('16301F', '2C5434', '4C8A56', '7CB87C')


# ------------------------------------------------------------------ 16 x 16

def colonies():
    """The counter: a pathogen that lives in you, and the next one."""
    new = lambda: Ink(16)
    legs, body = new(), new()
    for x, y, r, reach, count, turn in ((6.5, 6.5, 3.3, 5.6, 8, 0), (12.5, 12.5, 1.75, 3.0, 4, 45)):
        for i in range(count):
            a = turn + 360 * i / count
            legs.line([(x, y), around(x, y, reach, a)], 1.0)
        body.dot(x, y, r)
    whole = np.maximum(legs.mask, body.mask)
    return stack(under(whole), lit(legs.mask, *PUS[1:]), under(body.mask, .55, '46520F'), lit(body.mask, *PUS, r=1.2), flat(new().dot(7.6, 7.6, .8).mask, '5A6814'), flat(new().dot(5.3, 5.2, .75).mask, 'FFFFE0'))


def pathway():
    """The Pathway's icon: an arrow of time whose ring swells on one side and is dust on the other, a germ at its heart."""
    rows = PATHWAY
    out = Image.new('RGBA', (16, 16))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != '.':
                out.putpixel((x, y), tuple(int(v) for v in rgb(PATHWAY_COLORS[c])) + (255,))
    return out


# k outline, b blue-black, B swollen blue, h its highlight, y pus, Y bright pus, o dark pus, r rust, d dust
PATHWAY_COLORS = {'k': '12150C', 'b': '2A3144', 'B': '4A5A80', 'h': '8CA2CC', 'y': 'B7C23A', 'Y': 'EEF59A', 'o': '6C7820', 'r': '8A5A2C', 'd': 'B09A70'}
PATHWAY = (
    '.....kkkkk......',
    '...kkhhBBBkk....',
    '..khhBBBBBBbk...',
    '.khhBkkkkkBBbk..',
    '.khBkoykykokBbk.',
    'khBBkkyyyykkBbk.',
    'khBkoyYYyyyokbbk',
    'kBBkyyYyyoyykbbk',
    'kBBkkyyyooykkbk.',
    'kBBkoyyoyyyok.k.',
    'kbBbkkyyyykk.rrk',
    '.kbBkoykykokkrk.',
    '.kbbbkkkkk.krk..',
    '..kbbbbb.krrk.k.',
    '...kkbbk.rkk.d..',
    '.....kkk.k..d...',
)


def main(assets, preview=None):
    out, pictures = [], []

    def save(picture, name):
        path = os.path.join(assets, 'textures/gui', name)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        picture.save(path)
        out.append(path)
        pictures.append((picture, os.path.basename(name)[:-4]))
    for name, draw in WHEEL.items():
        save(draw(), f'ability_menus/second_law/{name}.png')
    save(colonies(), 'second_law/colonies.png')
    save(pathway(), 'pathway_icons/second_law.png')
    if preview:
        sheet([p for p, _ in pictures], preview, 32, names=[n for _, n in pictures])
    return out


if __name__ == '__main__':
    print(len(main(*sys.argv[1:3])), 'files')
