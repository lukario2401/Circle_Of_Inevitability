"""The pictures of what R casts from The Fate Spindle, one for every id listed at the top of SpindlePowers.

python3 tools/model_gen/fate_spindle/icons.py [preview.png]

  textures/gui/fate_spindle/<id>.png      32 x 32: a round of cloth in a ring of wound thread, the spindle's eye at the top of it. Sealed
                                          abilities: the eye is shut, the cloth is the brown of violin wood. Unsealed ones: it is
                                          open, the cloth the blue of a river at night. So the list says at a glance which is which.

preview.png shows them large, and as the list of R draws them (18 units) on screens of scale 2 and 3.

Drawn with the pathway's own kit (tools/model_gen/blade_of_fate/art.py), as its wheels are. To add one: a function under @sealed or @unsealed
named as the id; new() gives an empty Ink in 16 x 16 units, and it returns the layers, the lowest first. Keep clear of the eye: nothing
above y 3.6 near the middle.
"""
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[3]
sys.path.insert(0, str(ROOT / 'tools/model_gen/blade_of_fate'))
from art import BRIGHT, CUT, NIGHT, RIVER, SILVER, STEEL, Ink, edge, flat, glow, letter, metal, picture, ramp, smooth, soft_noise, stack    # noqa: E402

ASSETS = ROOT / 'src/main/resources/assets/circle_of_inevitability'
N = 32
WOOD, WATER = ('5A3420', '2C170E', '150A07'), ('274B6E', '14273D', '0A111D')
BLUE, RED = ('3F6E9E', RIVER, 'C4DFF6'), ('6E1E2C', CUT, 'E48A94')
IRON, GOLD_ = ('0E1018', '2C3245', '6B7A98'), ('8A6A2A', 'E0C070', 'FBEFC4')
LINEN_, VARNISH = ('A3ABBC', 'E4E4E2', 'FFFFFF'), ('4A2412', '8A5230', 'BC7C44', 'E8B878')
ICONS = {}


def base(open_):
    v, u = (np.mgrid[0:N, 0:N] + .5) / N * 2 - 1
    r, angle = np.hypot(u, v), np.arctan2(v, u)
    disc = np.clip((.9 - r) * 16 + .5, 0, 1)
    if open_:                                                   # water: long low waves
        grain = .10 * np.sin(v * 17 + 2.2 * np.sin(u * 4)) + .05 * (soft_noise(N, N, 5, 5) - .5)
    else:                                                       # wood: its flames
        grain = .13 * np.sin(u * 13 + 3.5 * soft_noise(N, N, 9, 4)) + .07 * (soft_noise(N, N, 2, 6) - .5)
    ground = picture(ramp(r * .95 + grain + v * .12, *(WATER if open_ else WOOD)), disc)
    ring = Ink(N).oval(8, 8, 7.3, width=.95).mask
    turns = .5 + .5 * np.sin(angle * 26 + r * 9)                # thread wound round it
    light = .58 - .20 * (u + v) + .34 * (turns - .5)
    cord = picture(ramp(light, '3B4A66', '8197B8', 'C6D3E4', BRIGHT), ring)
    lids = lambda h, w: Ink(N).poly([(8 + w * t, 1.75 - h * (1 - abs(t) ** 2.1)) for t in np.linspace(-1, 1, 25)]
                                    + [(8 + w * t, 1.75 + h * (1 - abs(t) ** 2.1)) for t in np.linspace(1, -1, 25)]).mask
    rim, inner = lids(1.75, 3.3), lids(1.12, 2.4)
    eye = [edge(rim, NIGHT, .95), metal(rim, '8197B8', SILVER, BRIGHT)]
    if open_:
        eye += [flat(inner, 'F6F9FC'), flat(Ink(N).dot(8, 1.75, 1.05).mask * (inner > .2), '3F74A8'), flat(Ink(N).dot(8, 1.75, .5).mask, '05070C')]
    else:
        eye += [metal(inner, *VARNISH[:3]), flat(Ink(N).curve([(5.9, 1.75), (8, 2.5), (10.1, 1.75)], .5).mask, '05070C')]
    return stack(edge(np.maximum(ring, disc), NIGHT, .9), ground, cord, *eye)


def ability(open_):
    def add(fn):
        def draw():
            art = stack(*fn(lambda: Ink(N)))
            return stack(base(open_), edge(np.asarray(art)[..., 3] / 255., NIGHT, .85), art)
        ICONS[fn.__name__] = draw
        return fn
    return add


sealed, unsealed = ability(False), ability(True)


def star(ink, x, y, r, points=4, inner=.30, turn=0.0):
    return ink.poly([(x + (r if i % 2 == 0 else r * inner) * math.sin(math.tau * i / (2 * points) + turn),
                      y - (r if i % 2 == 0 else r * inner) * math.cos(math.tau * i / (2 * points) + turn)) for i in range(2 * points)])


def heart(ink, x, y, k=1.0):
    """A heart 7 units wide at k 1, its middle at (x, y)."""
    return ink.blob([(x + a * k, y + b * k) for a, b in ((0, -1.7), (1.5, -3.0), (3.2, -2.5), (3.5, -.6), (2.2, 1.5), (0, 3.6), (-2.2, 1.5), (-3.5, -.6), (-3.2, -2.5), (-1.5, -3.0))])


def person(ink, x, y, k=1.0):
    """Someone standing, 8 units high at k 1, the top of the head at (x, y)."""
    ink.oval(x, y + 1.35 * k, 1.35 * k, 1.35 * k)
    return ink.poly([(x - 2.2 * k, y + 4.5 * k), (x - 1.2 * k, y + 3.5 * k), (x + 1.2 * k, y + 3.5 * k), (x + 2.2 * k, y + 4.5 * k), (x + 1.7 * k, y + 8 * k), (x - 1.7 * k, y + 8 * k)])


# ------------------------------------------------------------------ sealed

@sealed
def fate_symphony(new):
    """The spindle strung: four strings, and the bow across them."""
    strings = new()
    for top, foot in ((6.75, 3.75), (7.75, 6.75), (8.25, 9.25), (9.25, 12.25)):
        strings.line([(top, 4.4), (foot, 12.4)], .55)
    foot = new().line([(3.0, 12.9), (13.0, 12.9)], 1.2)
    bow = new().line([(2.7, 10.2), (13.4, 6.2)], .95).line([(3.2, 10.0), (4.9, 9.4)], 1.9)
    return metal(foot.mask, *VARNISH), metal(np.clip(strings.mask * 1.4, 0, 1), SILVER, BRIGHT, 'FFFFFF'), edge(bow.mask), metal(bow.mask, *VARNISH[1:])


@sealed
def fate_prying(new):
    """Where each of them is going: that one after another, and this one after you."""
    others = new().curve([(8.6, 5.3), (10.4, 6.6), (12.9, 6.0)], .6)
    dots = new().dot(8.6, 5.2, 1.1).dot(12.9, 6.0, 1.1)
    who = person(new(), 4.9, 5.6, .9)
    eye = new().blob([(8.6, 11.2), (10.0, 9.6), (11.5, 9.1), (13.0, 9.6), (13.9, 11.2), (12.6, 12.5), (11.3, 12.9), (9.9, 12.5)])
    slit = new().line([(11.3, 9.8), (11.3, 12.3)], 1.0)
    way = new().line([(8.8, 11.1), (6.2, 10.0)], .75)
    return metal(others.mask, *BLUE), metal(dots.mask, *BLUE), metal(who.mask, r=1.2), metal(way.mask, *RED), edge(eye.mask), metal(eye.mask, *RED), flat(slit.mask, NIGHT)


@sealed
def words_of_fate(new):
    """A mouth, and the letters that leave it."""
    lips = new().blob([(3.0, 11.3), (5.4, 9.9), (7.1, 9.5), (8, 10.0), (8.9, 9.5), (10.6, 9.9), (13.0, 11.3), (10.4, 13.0), (8, 13.5), (5.6, 13.0)])
    mouth = new().blob([(4.6, 11.4), (6.6, 10.8), (8, 11.0), (9.4, 10.8), (11.4, 11.4), (8, 12.1)])
    sign = letter(letter(letter(new(), 1, 8, 6.9, .40, 1.9), 4, 4.6, 6.7, .34, 1.7), 7, 11.4, 6.7, .34, 1.9)
    return metal(lips.mask, '6E3A4A', 'B07684', 'E6C4CA'), flat(mouth.mask, NIGHT), glow(sign.mask, 1.3, RIVER, .6), flat(sign.mask, 'FFFFFF')


@sealed
def false_death(new):
    """A gravestone, and under it a heart that goes on."""
    stone = new().poly([(4.6, 13.2), (4.6, 7.2), (5.2, 5.6), (6.4, 4.6), (8, 4.3), (9.6, 4.6), (10.8, 5.6), (11.4, 7.2), (11.4, 13.2)])
    face = new().poly([(5.5, 13.2), (5.5, 7.4), (6.0, 6.2), (6.9, 5.4), (8, 5.2), (9.1, 5.4), (10.0, 6.2), (10.5, 7.4), (10.5, 13.2)])
    ground = new().line([(3.0, 13.2), (13.0, 13.2)], 1.0)
    h = heart(new(), 8, 9.0, .62)
    beat = new().line([(2.6, 9.2), (4.6, 9.2)], .6).line([(11.4, 9.2), (13.4, 9.2)], .6)
    return metal(stone.mask, '5D6B88', 'A7B9D2', SILVER), flat(face.mask, '6C7D9C'), metal(ground.mask, *VARNISH), glow(h.mask, 1.3, 'E48A94', .8), metal(h.mask, *RED), flat(beat.mask, 'E48A94')


@sealed
def fatebender(new):
    """Two hearts change places."""
    a, b = heart(new(), 5.2, 8.6, .66), heart(new(), 10.8, 8.6, .66)
    over = new().arc(8, 7.0, 3.6, 2.4, 200, 325, .8).poly([(9.9, 5.9), (12.4, 4.3), (12.1, 7.1)])
    under = new().arc(8, 10.4, 3.6, 2.4, 20, 145, .8).poly([(6.1, 11.5), (3.6, 13.1), (3.9, 10.3)])
    return metal(over.mask), metal(under.mask), edge(a.mask), metal(a.mask, *BLUE, r=1.2), edge(b.mask), metal(b.mask, *RED, r=1.2)


@sealed
def fate_weaving(new):
    """A needle, and what it sews is lightning."""
    bolt = new().line([(7.8, 8.8), (12.4, 9.8)], .8).line([(12.4, 9.8), (9.4, 7.0)], .9).line([(9.4, 7.0), (12.9, 6.9)], .9).line([(12.9, 6.9), (10.4, 4.2)], .9)
    needle = new().line([(3.4, 13.0), (6.6, 9.8)], lambda t: .3 + 1.1 * t).oval(7.4, 9.0, 1.25, 1.25, .7)
    return glow(bolt.mask, 1.4, 'E0C070', .7), metal(bolt.mask, *GOLD_), metal(needle.mask)


@sealed
def web_of_fate(new):
    """Six, each tied to every other; the blow on one runs to them all."""
    spots = [(8 + 4.5 * math.sin(math.tau * i / 6), 8.7 - 4.3 * math.cos(math.tau * i / 6)) for i in range(6)]
    lines, struck = new(), new()
    for i in range(6):
        for j in range(i):
            lines.line([spots[i], spots[j]], .32)
    for i in (0, 2, 3, 4, 5):
        struck.line([spots[1], spots[i]], .5)
    dots, hit = new(), new().dot(*spots[1], 1.6)
    for i in (0, 2, 3, 4, 5):
        dots.dot(*spots[i], 1.2)
    return flat(lines.mask, RIVER, .75), flat(struck.mask, 'D8606E'), metal(dots.mask, r=.9), glow(hit.mask, 1.2, CUT, .8), metal(hit.mask, *RED)


@sealed
def blade_of_fate(new):
    """The iron of the spindle, come down through a thread."""
    left, right = new().curve([(2.6, 8.0), (4.6, 9.2), (6.0, 8.6)], .75), new().curve([(10.0, 9.4), (11.6, 8.4), (13.4, 9.8)], .75)
    blade = new().poly([(6.1, 4.4), (9.9, 4.4), (10.3, 9.6), (8, 14.0), (5.7, 9.6)])
    dark = new().poly([(8, 4.4), (9.5, 4.4), (9.7, 9.4), (8, 12.8)])
    cuts = new().line([(10.0, 4.6), (10.3, 9.6), (8, 14.0)], .5).line([(6.0, 4.6), (5.7, 9.6), (8, 14.0)], .5)
    guard = new().line([(5.2, 4.3), (10.8, 4.3)], 1.0)
    return metal(left.mask, *BLUE), metal(right.mask, *BLUE), edge(blade.mask), metal(blade.mask, '4C5870', 'A7B9D2', SILVER), flat(dark.mask, '1A2032'), metal(cuts.mask, *RED), metal(guard.mask)


@sealed
def set_the_anchor(new):
    """An anchor, its cable a thread."""
    a = new().oval(8, 5.2, 1.25, 1.2, .75).line([(8, 6.4), (8, 13.2)], 1.15).line([(5.4, 7.8), (10.6, 7.8)], 1.0)
    a.curve([(3.6, 9.8), (4.6, 12.2), (8, 13.4), (11.4, 12.2), (12.4, 9.8)], 1.1).poly([(2.5, 10.7), (3.4, 8.3), (5.3, 10.2)]).poly([(13.5, 10.7), (12.6, 8.3), (10.7, 10.2)])
    rope = new().curve([(8.8, 4.8), (11.6, 4.6), (12.6, 6.4), (9.4, 8.8), (6.6, 10.2), (5.6, 8.6)], .6)
    return metal(a.mask, r=1.1), edge(rope.mask), metal(rope.mask, *BLUE)


# ------------------------------------------------------------------ unsealed

@unsealed
def write_an_edict(new):
    """A law on its open scroll, and its seal."""
    page = new().poly([(4.3, 4.8), (11.7, 4.8), (11.7, 12.6), (4.3, 12.6)])
    rods = new().line([(3.3, 4.8), (12.7, 4.8)], 1.3).line([(3.3, 12.9), (12.7, 12.9)], 1.3)
    signs = letter(letter(new(), 1, 6.3, 7.9, .34, 1.9), 4, 9.6, 7.9, .34, 1.7).line([(5.4, 11.1), (7.6, 11.1)], .6)
    seal = new().dot(10.1, 11.1, 1.5)
    return metal(page.mask, *LINEN_), flat(signs.mask, '1B2740'), metal(rods.mask, *VARNISH), edge(seal.mask, '4A1420'), metal(seal.mask, *RED)


@unsealed
def the_last_edict(new):
    """The last word: a scroll rolled up for good and sealed red, five threads hanging from it."""
    threads = new()
    for i, x in enumerate((3.75, 5.25, 8.25, 10.75, 12.25)):
        threads.line([(x, 8.4), (x, 13.0 - .5 * abs(i - 2))], .5)
    roll = new().poly([(3.0, 4.9), (13.0, 4.9), (13.0, 9.1), (3.0, 9.1)]).oval(3.0, 7, .9, 2.1).oval(13.0, 7, .9, 2.1)
    ends = new().oval(3.0, 7, .75, 1.6).oval(13.0, 7, .75, 1.6)
    line = new().line([(4.2, 6.2), (5.8, 6.2)], .45).line([(10.2, 6.2), (11.8, 6.2)], .45)
    seal = new().blob([(8 + (2.3 + .3 * (i % 2)) * math.cos(math.tau * i / 12), 8.7 + (2.3 + .3 * (i % 2)) * math.sin(math.tau * i / 12)) for i in range(12)])
    sign = letter(new(), 8, 8, 8.7, .32, 2.1)
    return flat(np.clip(threads.mask * 1.4, 0, 1), 'B9CDE4'), metal(roll.mask, *LINEN_, r=1.8), metal(ends.mask, *VARNISH), flat(line.mask, '8794AC'), \
        edge(seal.mask), metal(seal.mask, *RED, r=1.5), flat(sign.mask, 'FFE9EC')


@unsealed
def the_fork(new):
    """One thread, two ways on: the one that was, and the one it takes instead."""
    stem = new().curve([(8, 13.8), (7.6, 12.0), (8, 9.8)], 1.5)
    lost = new()
    way = smooth([(8, 9.8), (6.2, 8.2), (4.4, 7.2), (3.4, 5.0)])
    for i in range(2, len(way) - 4, 8):
        lost.line(way[i:i + 5], 1.0)
    taken = new().curve([(8, 9.8), (9.8, 8.4), (11.3, 7.6), (12.0, 6.0)], 1.4).poly([(10.0, 6.4), (12.5, 3.9), (13.9, 7.2)])
    knot = star(new(), 8, 9.9, 2.6)
    return flat(lost.mask, '9DB8D8'), metal(stem.mask, *BLUE), metal(taken.mask), glow(knot.mask, 1.3, 'E0C070', .6), metal(knot.mask, *GOLD_)


@unsealed
def scar_the_past(new):
    """A heart with an old wound sewn into it."""
    h = heart(new(), 8, 8.7, 1.36)
    wound = new().curve([(10.8, 5.6), (8.6, 7.6), (8.0, 9.6), (5.8, 11.4)], lambda t: .5 + .9 * math.sin(math.pi * t))
    stitches = new()
    for x, y in ((9.8, 6.5), (8.4, 8.4), (7.2, 10.3)):
        stitches.line([(x - 1.3, y - 1.0), (x + 1.3, y + 1.0)], .6)
    return metal(h.mask, '4F6C90', '9DB8D8', 'E4EEF8', r=2), flat(wound.mask, '8E2636'), flat(stitches.mask, 'FFFFFF')


@unsealed
def new_fate(new):
    """Three futures hang there; one of them is taken."""
    threads = new().line([(3.9, 4.6), (3.9, 7)], .45).line([(8, 3.9), (8, 7)], .45).line([(12.1, 4.6), (12.1, 7)], .45)
    others = new().drop(3.9, 6.6, 1.25).drop(12.1, 6.6, 1.25)
    chosen = new().drop(8, 6.0, 1.85)
    light = star(new(), 8, 11, 1.5)
    return flat(threads.mask, BRIGHT), metal(others.mask, *BLUE), glow(chosen.mask, 1.5, 'E0C070', .75), metal(chosen.mask, *GOLD_, r=1.2), flat(light.mask, 'FFFFFF')


@unsealed
def grand_symphony(new):
    """Four movements that grow, over everyone near."""
    waves = new()
    for r, w in ((4.0, .55), (5.7, .7)):
        waves.arc(8, 9, r, r, -38, 38, w).arc(8, 9, r, r, 142, 218, w)
    notes = new().note(6.1, 11.6, .92, flag=False, up=6.4).note(9.9, 10.7, .92, flag=False, up=6.4)
    beam = new().poly([(6.9, 5.2), (11.3, 4.2), (11.3, 6.0), (6.9, 7.0)])
    return metal(waves.mask, *BLUE), metal(np.maximum(notes.mask, beam.mask), SILVER, BRIGHT, 'FFFFFF', r=.9)


@unsealed
def tangle(new):
    """A thread knotted past undoing, with someone at either end."""
    knot = new().curve([(3.4, 11.6), (5.4, 10.8), (9.8, 6.4), (10.6, 9.4), (6.2, 7.0), (6.0, 10.6), (10.0, 10.8), (8.8, 5.8), (6.6, 8.6), (9.0, 9.6), (11.0, 7.6), (12.6, 5.6)], .62)
    shade = new().oval(8.2, 8.6, 2.9, 2.9)
    a, b = new().dot(3.6, 11.8, 1.55), new().dot(12.5, 5.6, 1.55)
    return flat(shade.mask, '0A111D', .8), metal(knot.mask, SILVER, BRIGHT, 'FFFFFF', r=.7), metal(a.mask, *BLUE), metal(b.mask, *RED)


def main(preview=None):
    folder = ASSETS / 'textures/gui/fate_spindle'
    folder.mkdir(parents=True, exist_ok=True)
    for name, draw in ICONS.items():
        draw().save(folder / (name + '.png'))
    print('wrote', len(ICONS), 'icons to', folder.relative_to(ROOT))
    if preview:
        contact(folder).save(preview)


def contact(folder, columns=8, zoom=6):
    """All of them large, with their names, and beside each as the list draws it on screens of scale 2 and 3."""
    w, h = N * zoom + 8, N * zoom + 80
    rows = -(-len(ICONS) // columns)
    sheet = Image.new('RGB', (columns * w + 8, rows * h + 8), (37, 33, 43))
    d = ImageDraw.Draw(sheet)
    for i, name in enumerate(ICONS):
        im = Image.open(folder / (name + '.png')).convert('RGBA')
        x, y = i % columns * w + 8, i // columns * h + 8
        for size, dx, dy in ((N * zoom, 0, 0), (36, 0, N * zoom + 4), (54, 44, N * zoom + 4), (18, 106, N * zoom + 4)):
            small = im.resize((size, size), Image.NEAREST)
            sheet.paste(small, (x + dx, y + dy), small)
        d.text((x, y + N * zoom + 60), name, fill=(200, 200, 205))
    return sheet


if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else None)
