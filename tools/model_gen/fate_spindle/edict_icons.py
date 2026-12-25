"""Pictures of the Edicts of The Fate Spindle (part 5), drawn with the Eternal Edict pathway's own set (blade_of_fate/art.py), so the
page they are written on looks like the Loom's sister.

python3 tools/model_gen/fate_spindle/edict_icons.py src/main/resources/assets/circle_of_inevitability [preview.png]

  textures/gui/fate_spindle/who_*.png, when_*.png, then_*.png   16x16: the three parts of a law (Edict.Who, EdictWhens, EdictThens)
  textures/gui/fate_spindle/write_an_edict.png                  32x32: the ability on R
  textures/gui/fate_spindle/edict_*.png                         the page itself: edict_drop and edict_drop_lit (9x14, what hangs beside
                                                                a choice), edict_corners (32x32, its four corners), edict_quill (16x16)

What means the same as on the Loom is the Loom's own picture. To add one: a function under @small named when_<id> or then_<id>.
"""
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'blade_of_fate'))

import icons  # noqa: E402
import icons3  # noqa: E402
from art import BRIGHT, NIGHT, RIVER, SILVER, STEEL, Ink, edge, flat, glow, metal, stack  # noqa: E402
from icons import person  # noqa: E402
from icons2 import arrow  # noqa: E402
from icons3 import heart, star  # noqa: E402
from pictures import BLUE, CLOTH, IRON, RED  # noqa: E402
from pictures3 import GOLDEN  # noqa: E402

LOOM = icons3.SMALL                                                 # the halves of a weave, by name
icons.WHEEL.clear()
icons.SMALL.clear()
wheel, small = icons.wheel, icons.small

FRIEND = ('24503E', '4C8E70', '80C8A0', 'DCF6E8')                   # as the Loom marks a friend
VIOLET = ('3E2E6A', '7A5AAC', 'B79AE8', 'F0E6FF')
EDICT = ('2A3A66', '0C1226')
SIN, COS, TAU = math.sin, math.cos, math.tau


def same(name, loom):
    """The Loom's own picture."""
    icons.SMALL[name] = LOOM[loom]


def tilted(ink, x, y, k, angle):
    """Someone who leans back by so many degrees; their middle at (x, y)."""
    c, s = COS(math.radians(angle)), SIN(math.radians(angle))
    at = lambda a, b: (x + (a * c - b * s) * k, y + (a * s + b * c) * k)
    ink.dot(*at(0, -2.7), 1.3 * k)
    return ink.poly([at(-1.9, -.6), at(1.9, -.6), at(1.6, 4), at(-1.6, 4)])


# ------------------------------------------------------------------ Who

@small
def who_enemies(new):
    """Two in red, blades up."""
    a, b = person(new(), 4.6, 4.2, 1.2), person(new(), 11.4, 4.2, 1.2)
    blades = new().line([(1.2, 7.4), (3.0, .8)], lambda q: 1.5 - .7 * q).line([(14.8, 7.4), (13.0, .8)], lambda q: 1.5 - .7 * q)
    grips = new().line([(.4, 7.2), (2.2, 7.8)], .9).line([(15.6, 7.2), (13.8, 7.8)], .9)
    return metal(blades.mask), metal(grips.mask, *IRON), metal(a.mask, *RED, r=1.2), metal(b.mask, *RED, r=1.2)


@small
def who_everyone(new):
    """Foe, friend and you between them, inside one ring."""
    ring = new().oval(8, 12.4, 7.2, 2.7, .95)
    foe, friend, you = person(new(), 3.5, 3.6, 1.05), person(new(), 12.5, 3.6, 1.05), person(new(), 8, 1.6, 1.32)
    return metal(ring.mask, *GOLDEN), metal(foe.mask, *RED, r=1.2), metal(friend.mask, *FRIEND, r=1.2), edge(you.mask), metal(you.mask, r=1.2)


@small
def who_friends(new):
    """Two side by side, an arm round each other."""
    a, b = person(new(), 4.6, 3.6, 1.3), person(new(), 11.4, 3.6, 1.3)
    arm = new().curve([(4.6, 8.6), (8, 9.9), (11.4, 8.6)], 1.7)
    return metal(a.mask, *FRIEND, r=1.2), metal(b.mask, *FRIEND, r=1.2), metal(arm.mask, *FRIEND)


@small
def who_me(new):
    """You, under the one thread that is yours."""
    thread = new().line([(8, 0), (8, 3.0)], .8)
    halo = new().oval(8, 3.6, 4.6, 1.5, .75)
    who = person(new(), 8, 3.6, 1.42)
    return flat(thread.mask, SILVER), metal(halo.mask, *GOLDEN), edge(who.mask), metal(who.mask, r=1.3)


# ------------------------------------------------------------------ When

same('when_heals', 'when_healed')
same('when_ability', 'when_power')
same('when_jumps', 'when_jumps')
same('when_strikes', 'when_strikes')
same('when_still', 'when_still')
same('when_runs', 'when_runs')


@small
def when_draws(new):
    """A bow drawn to the ear."""
    bow = new().curve([(5.2, .9), (10.6, 3.2), (13.0, 8), (10.6, 12.8), (5.2, 15.1)], lambda q: 1.0 + 1.1 * SIN(math.pi * q))
    string = new().line([(5.2, 1.2), (2.4, 8), (5.2, 14.8)], .7)
    shaft = arrow(new(), (2.2, 8), (15.4, 8), 1.05, 2.9)
    tail = new().line([(.8, 6.6), (2.8, 8), (.8, 9.4)], .8)
    return metal(bow.mask, '4A2412', '8A5230', 'BC7C44', 'E8B878'), flat(string.mask, SILVER), edge(shaft.mask), metal(shaft.mask), flat(tail.mask, RIVER)


@small
def when_consumes(new):
    """An apple somebody has bitten into, and a drop."""
    apple = new().blob([(6.6, 4.6), (9.6, 3.6), (12.0, 5.8), (11.8, 10), (9.4, 13.6), (6.6, 13.0), (4.0, 13.6), (1.4, 10), (1.2, 5.8), (3.8, 3.6)])
    bite = new().dot(12.0, 6.2, 2.5).dot(12.4, 9.6, 1.7)
    flesh = np.clip(np.minimum(apple.mask, new().dot(11.6, 6.2, 3.3).dot(12.2, 9.6, 2.5).mask) - bite.mask, 0, 1)
    apple.cut(bite)
    stem = new().curve([(6.6, 4.8), (6.9, 2.8), (8.2, 1.2)], 1.05)
    leaf = new().blob([(8, 2.6), (10, .9), (12, 1.4), (10.2, 3.0)])
    d = new().drop(13.4, 9.2, 1.32)
    return metal(apple.mask, *RED, r=1.5), flat(flesh, 'F2F0EA'), flat(stem.mask, '8A5230'), metal(leaf.mask, *FRIEND), edge(d.mask), metal(d.mask, *BLUE, r=1.1)


@small
def when_blocks(new):
    """A shield, and the blow that rings on it."""
    s = new().poly([(1.4, 4.8), (6.2, 3.2), (11.0, 4.8), (10.7, 10), (6.2, 15.2), (1.7, 10)])
    half = new().poly([(6.2, 3.2), (11.0, 4.8), (10.7, 10), (6.2, 15.2)])
    rim = new().line([(6.2, 5.2), (6.2, 13.2)], .95).line([(3.2, 8), (9.2, 8)], .95)
    spark = star(new(), 11.4, 4.6, 4.4, .26, 4, .35)
    return metal(s.mask, *BLUE, r=1.3), flat(np.minimum(half.mask, s.mask), '1C2A44', .4), flat(rim.mask, 'FFFFFF'), edge(spark.mask), metal(spark.mask, *GOLDEN)


# ------------------------------------------------------------------ Then

same('then_hurt', 'then_wound')
same('then_healed', 'then_heal')


@small
def then_thrown(new):
    """A push that throws it off its feet."""
    who = tilted(new(), 11.6, 7.6, 1.32, 24)
    push = new().arc(-1.2, 8, 3.4, 4.0, -58, 58, 1.35).arc(-1.2, 8, 6.1, 6.6, -52, 52, 1.35).arc(-1.2, 8, 8.8, 9.2, -46, 46, 1.35)
    return metal(push.mask, *RED), edge(who.mask), metal(who.mask, *BLUE, r=1.2)


@small
def then_silenced(new):
    """A word that is not spoken."""
    said = new().blob([(1, 6), (3, 2.2), (8, 1.2), (13, 2.2), (15, 6), (13, 10), (8, 11), (3, 10)]).poly([(3.6, 9), (8, 10.4), (2.8, 14.8)])
    cross = new().line([(5.2, 3.6), (10.8, 8.8)], 1.9).line([(10.8, 3.6), (5.2, 8.8)], 1.9)
    return metal(said.mask, r=1.5), edge(cross.mask, '3A0E18', .8), metal(cross.mask, '7E1E2C', 'B03A4A', 'C84858', 'E08A92')


@small
def then_slowed(new):
    """A ball and its chain."""
    ball = new().dot(10.2, 10.4, 4.9)
    shine = new().dot(8.6, 8.4, 1.0)
    chain = new().oval(5.2, 5.4, 1.7, 1.25, .95).oval(2.7, 2.9, 1.7, 1.25, .95)
    cuff = new().line([(6.4, 6.6), (7.6, 7.4)], 1.5)
    return metal(chain.mask), metal(cuff.mask), edge(ball.mask), metal(ball.mask, '1C2233', '4A5570', '7F93B2', 'C8D4E6', r=2.0), flat(shine.mask, 'FFFFFF', .85)


@small
def then_thread(new):
    """The spindle, and a thread that runs onto it, a drop of someone's fate at its end."""
    rod = new().line([(1.6, 13.0), (12.6, 1.6)], 1.2)
    wound = new().blob([(3.8, 10.8), (3.6, 7.0), (6.6, 3.6), (10.4, 3.8), (10.6, 7.4), (7.6, 10.8)])
    turns = new().line([(4.0, 6.4), (7.6, 10.4)], .75).line([(5.6, 4.6), (9.2, 8.8)], .75).line([(7.6, 3.4), (10.6, 6.8)], .75)
    t = new().curve([(7.4, 10.6), (9.0, 13.6), (11.8, 13.0), (13.2, 9.6)], .95)
    d = new().drop(13.2, 8.4, 1.5)
    return metal(rod.mask, '4A2412', '8A5230', 'BC7C44', 'E8B878'), edge(wound.mask), metal(wound.mask, r=1.4), flat(turns.mask * wound.mask, STEEL), flat(t.mask, 'FFFFFF'), edge(d.mask), metal(d.mask, *BLUE, r=1.1)


def clover(new, k=1.0, x=8.0, y=6.8):
    """Four leaves round a middle, their stem, and what lies between them."""
    leaves = new()
    for i in range(4):
        a = TAU * i / 4 + TAU / 8
        ux, uy = SIN(a), -COS(a)
        nx, ny = -uy, ux
        at = lambda along, side: (x + (ux * along + nx * side) * k, y + (uy * along + ny * side) * k)
        leaves.blob([at(.4, 0), at(3.2, -2.9), at(6.2, -2.5), at(5.9, 0), at(6.2, 2.5), at(3.2, 2.9)])
    stem = new().curve([(x, y), (x + .4, y + 5.0), (x + 2.2, y + 8.4)], 1.35)
    gaps = new().line([(x, y - 5.6 * k), (x, y + 5.6 * k)], .8).line([(x - 5.6 * k, y), (x + 5.6 * k, y)], .8)
    return leaves, stem, gaps


@small
def then_good_luck(new):
    """A clover with all its leaves, and light on it."""
    leaves, stem, gaps = clover(new)
    light = star(new(), 13.2, 13.0, 2.7, .28).dot(2.6, 13.6, .75)
    return metal(stem.mask, *FRIEND), metal(leaves.mask, '2C6A4E', '58A882', '92DCB4', 'F0FFF6', r=1.0), flat(gaps.mask * leaves.mask, '163A2A'), metal(light.mask, *GOLDEN)


@small
def then_bad_luck(new):
    """The same clover, black, split by a crack."""
    leaves, stem, gaps = clover(new)
    crack = new().line([(9.8, .2), (7.2, 4.2), (9.6, 6.8), (6.4, 10.2), (8.2, 13.6)], lambda q: 1.5 - .5 * q)
    return metal(stem.mask, *IRON), metal(leaves.mask, '2A2E42', '5A5470', '8A7EA4', 'D0C4E0', r=1.0), flat(gaps.mask * leaves.mask, '10121C'), edge(crack.mask, '14060A', .7), metal(crack.mask, *RED)


@small
def then_lightning(new):
    """Out of a cloud."""
    cloud = new().dot(4.4, 4.4, 2.5).dot(8, 3.4, 3.0).dot(11.8, 4.4, 2.5).poly([(3.4, 4.6), (12.8, 4.6), (12.4, 6.8), (3.8, 6.8)])
    bolt = new().poly([(8.6, 5.0), (4.4, 10.8), (7.4, 10.8), (5.8, 15.8), (12.0, 9.2), (8.9, 9.2), (11.0, 5.0)])
    return metal(cloud.mask, *IRON, r=1.4), edge(bolt.mask), metal(bolt.mask, 'C8A860', 'F0D890', 'FFF4C8', 'FFFFFF')


@small
def then_not_again(new):
    """Someone behind a bar: forbidden."""
    who = person(new(), 8, 3.0, 1.22)
    ring = new().oval(8, 8, 6.7, width=1.75)
    bar = new().line([(3.6, 3.6), (12.4, 12.4)], 1.75)
    red = np.maximum(ring.mask, bar.mask)
    return metal(who.mask, r=1.2), edge(bar.mask, NIGHT, .75), metal(red, '8E2434', 'B8404E', 'D25A66', 'F0A0A6')


# ------------------------------------------------------------------ the ability on R

@wheel(EDICT)
def write_an_edict(new):
    """A quill of thread writes a word that is law: the scroll, the seal, the line still wet."""
    page = new().poly([(3.6, 4.2), (10.6, 3.4), (12.0, 11.8), (5.0, 12.8)])
    rolls = new().line([(3.2, 4.3), (11.0, 3.4)], 1.5).line([(4.6, 12.9), (12.4, 11.9)], 1.5)
    words = new().line([(4.9, 6.2), (9.4, 5.7)], .5).line([(5.2, 7.7), (8.6, 7.3)], .5).line([(5.5, 9.2), (7.2, 9.0)], .5)
    seal = new().dot(9.9, 10.4, 1.25)
    feather = new().blob([(13.6, 1.6), (13.4, 4.6), (11.4, 7.0), (8.9, 8.6), (9.6, 6.0), (11.2, 3.2)])
    rib = new().line([(13.2, 2.0), (8.2, 9.2)], .45)
    return (metal(page.mask, *CLOTH), flat(words.mask, '34406A'), edge(rolls.mask, NIGHT, .6), metal(rolls.mask, *CLOTH), metal(seal.mask, *RED), edge(feather.mask, NIGHT, .95),
            metal(feather.mask, *BLUE, r=1.2), flat(rib.mask, 'FFFFFF'))


# ------------------------------------------------------------------ the page itself

@small
def edict_quill(new):
    """The button's: a quill, and the thread it writes with."""
    feather = new().blob([(14.8, .8), (14.4, 5.2), (11.6, 8.6), (6.6, 11.0), (7.4, 7.2), (10.4, 3.0)])
    rib = new().line([(14.0, 1.6), (4.2, 13.0)], .8)
    ink = new().curve([(1.0, 13.4), (3.0, 14.8), (5.4, 13.8), (8.0, 14.9), (11.4, 13.6)], .95)
    return metal(feather.mask, *BLUE, r=1.4), flat(rib.mask, 'FFFFFF'), flat(ink.mask, SILVER)


def edict_drop(lit=False):
    """9 x 14: a drop on its thread; lit, it shines."""
    ink = lambda: Ink(9, 14, (9, 14))
    d, t = ink().drop(4.5, 4.4, 1.95 if lit else 1.75), ink().line([(4.5, 0), (4.5, 5.4)], .9)
    whole = np.maximum(d.mask, t.mask)
    if lit:
        return stack(glow(d.mask, 1.4, RIVER, .75), flat(t.mask, 'FFFFFF'), metal(d.mask, RIVER, 'E0EEFA', 'FFFFFF', 'FFFFFF'))
    return stack(edge(whole, NIGHT, .8), flat(t.mask, STEEL), metal(d.mask, '3E4E6C', '6A7C9C', 'A4B4CC', 'E0E8F4'))


def edict_corners():
    """32 x 32: the four corners of the page, 16 x 16 each: a bead of silver and two threads that curl away from it."""
    ink = lambda: Ink(16)
    lines = ink().line([(1.5, 2.5), (1.5, 16)], .9).line([(2.5, 1.5), (16, 1.5)], .9)
    curl = ink().curve([(4.4, 15), (4.2, 9), (6.2, 5.6), (9.4, 4.4), (15, 4.4)], .75).curve([(6.2, 5.6), (8.4, 7.4), (7.6, 9.2), (6.2, 8.6), (6.4, 7.4)], .6)
    beads = ink().dot(4.4, 15, .8).dot(15, 4.4, .8)
    knob = ink().dot(2, 2, 2)
    one = stack(flat(curl.mask, RIVER, .8), flat(beads.mask, SILVER), flat(lines.mask, STEEL), edge(knob.mask), metal(knob.mask))
    sheet = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    for x, y, turned in ((0, 0, one), (16, 0, one.transpose(Image.FLIP_LEFT_RIGHT)), (0, 16, one.transpose(Image.FLIP_TOP_BOTTOM)), (16, 16, one.transpose(Image.ROTATE_180))):
        sheet.paste(turned, (x, y))
    return sheet


ART = {'edict_drop': edict_drop, 'edict_drop_lit': lambda: edict_drop(True), 'edict_corners': edict_corners}
ORDER = ['who_enemies', 'who_everyone', 'who_friends', 'who_me',
         'when_heals', 'when_ability', 'when_jumps', 'when_strikes', 'when_draws', 'when_still', 'when_runs', 'when_consumes', 'when_blocks',
         'then_hurt', 'then_thrown', 'then_silenced', 'then_slowed', 'then_healed', 'then_thread', 'then_bad_luck', 'then_good_luck', 'then_lightning', 'then_not_again']


def sheet(folder, preview):
    """Everything large and as it will be seen: on the page's own ground, at 2, 3 and 7 screen pixels each."""
    names = ORDER + ['edict_quill', 'edict_drop', 'edict_drop_lit', 'edict_corners', 'write_an_edict']
    per, w, h = 7, 178, 150
    out = Image.new('RGBA', (per * w, -(-len(names) // per) * h), (26, 28, 38, 255))
    pen = ImageDraw.Draw(out)
    for i, name in enumerate(names):
        img = Image.open(os.path.join(folder, name + '.png')).convert('RGBA')
        x, y = i % per * w + 6, i // per * h + 6
        for k, dx, dy in ((7 if img.width <= 16 else 3.5, 0, 0), (3, 118, 0), (2, 118, 70), (1, 155, 70)):
            out.alpha_composite(img.resize((round(img.width * k * (.5 if img.width > 16 and k < 3.5 else 1)), round(img.height * k * (.5 if img.width > 16 and k < 3.5 else 1))), Image.NEAREST), (x + dx, y + dy))
        pen.text((x, y + 120), name, fill=(216, 226, 238))
    out.convert('RGB').save(preview)


def main(assets, preview=None):
    folder = os.path.join(assets, 'textures/gui/fate_spindle')
    os.makedirs(folder, exist_ok=True)
    out = []
    for name, fn in {**icons.SMALL, **icons.WHEEL, **ART}.items():
        out.append(os.path.join(folder, name + '.png'))
        fn().save(out[-1])
    if preview:
        sheet(folder, preview)
    return out


if __name__ == '__main__':
    print('\n'.join(main(sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else None)))
