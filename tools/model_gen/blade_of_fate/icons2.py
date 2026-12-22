"""Pictures of keys 5 and 6 of the Blade Of Fate pathway, drawn as icons.py draws the others (its @wheel and @small; the sets
are kept apart, so each script writes its own).

python3 tools/model_gen/blade_of_fate/icons2.py src/main/resources/assets/circle_of_inevitability [preview.png]

  textures/gui/ability_menus/blade_of_fate/*.png  32x32: false_death, prepared_death, rise_again, declared_dead (an ash-green cloth),
                                                  bend_fate, tie_fates, fated_meeting, mythical_form, destiny_thread (a night-blue one)
  textures/gui/blade_of_fate/*.png                16x16: tie_theirs, tie_mine, meet_comes, meet_go, meet_other
  textures/item/destiny_thread.png                16x16, with items/destiny_thread.json and models/item/destiny_thread.json
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import icons  # noqa: E402
from art import BRIGHT, NIGHT, RIVER, SILVER, STEEL, Ink, edge, flat, glow, metal, stack  # noqa: E402
from icons import person  # noqa: E402
from pictures import BLUE, CLOTH, IRON, RED  # noqa: E402

_kept = dict(icons.WHEEL), dict(icons.SMALL)
icons.WHEEL.clear()
icons.SMALL.clear()
wheel, small = icons.wheel, icons.small

DEATH, BENDING = ('3C4C48', '101816'), ('2C3C66', '0C1020')
SKIN = ('8D8398', 'D8CCD0', 'F6EEEA')
HAIR, WATER = ('10131E', '262C3E', '56648A'), ('3A5E88', RIVER, 'E0F0FC')


# ------------------------------------------------------------------ key 5, False Death

@wheel(DEATH)
def false_death(new):
    """The body lies there; a pale one steps away over it."""
    lies = new().dot(3.6, 12.0, 1.35).poly([(5.2, 11.0), (9.2, 10.8), (13.6, 11.6), (13.6, 12.7), (5.2, 13.1)])
    away = new().oval(8.6, 2.9, 1.4, 1.5).poly([(6.9, 4.9), (10.3, 4.9), (10.0, 8.2), (7.2, 8.2)])
    away.line([(7.9, 8.0), (6.6, 10.6)], 1.35).line([(9.3, 8.0), (11.2, 10.2)], 1.35).line([(7.2, 5.4), (5.4, 7.6)], .95).line([(10.0, 5.4), (11.9, 7.4)], .95)
    return edge(lies.mask, '05080A', .8), metal(lies.mask, *IRON), glow(away.mask, 1.4, RIVER, .5), metal(away.mask, '8FB4D8', 'D6E8F8', 'FFFFFF', r=1.2)


@wheel(DEATH)
def prepared_death(new):
    """A paper death, folded and tied up."""
    doll = new().oval(8, 4.1, 1.6, 1.75).poly([(7, 5.6), (9, 5.6), (13.2, 6.0), (13.0, 7.8), (10.2, 8.4), (11.6, 13.4), (9.4, 13.6), (8, 10.6), (6.6, 13.6), (4.4, 13.4), (5.8, 8.4), (3, 7.8), (2.8, 6.0)])
    crease = new().poly([(8, 2.4), (9.8, 2.6), (13.2, 6.0), (13.0, 7.8), (10.2, 8.4), (11.6, 13.4), (9.4, 13.6), (8, 10.6)])
    t = new().curve([(4.6, 8.9), (8, 9.7), (11.4, 8.7)], .7).curve([(4.8, 10.2), (8, 10.9), (11.2, 9.9)], .7)
    ends = new().curve([(11.2, 9.2), (13.0, 10.4), (12.4, 12.6)], .55).dot(12.2, 12.8, .7)
    dark = np.minimum(crease.mask, doll.mask)
    return metal(doll.mask, *CLOTH), flat(dark, '8791A8', .55), edge(t.mask, '24304A', .9), metal(t.mask, *BLUE), metal(ends.mask, *BLUE)


@wheel(DEATH)
def rise_again(new):
    """Upright again in a ring of cold light."""
    ring = new().oval(8, 12, 5.2, 1.7, .75)
    who = person(new(), 8, 3.6, 1.05)
    rays = new()
    for x, up in ((3.4, 5.4), (5.2, 3.6), (10.8, 3.6), (12.6, 5.4)):
        rays.line([(x, 11.2), (x, up)], lambda q: .85 - .55 * q)
    return glow(ring.mask, 2, RIVER, .8), metal(rays.mask, *BLUE), metal(ring.mask, *BLUE), metal(who.mask, r=1.2)


@wheel(DEATH)
def declared_dead(new):
    """Someone under a burial cloth, and the thread above them cut."""
    cloth = new().blob([(8, 5.2), (10.0, 6.2), (10.6, 8.4), (12.4, 11.4), (13.0, 13.4), (10.6, 12.9), (8, 13.6), (5.4, 12.9), (3.0, 13.4), (3.6, 11.4), (5.4, 8.4), (6.0, 6.2)])
    folds = new().line([(6.6, 8.8), (5.4, 12.6)], .5).line([(8.1, 9.2), (8.0, 13.0)], .5).line([(9.5, 8.8), (10.7, 12.6)], .5)
    eyes = new().dot(7.2, 7.5, .42).dot(8.8, 7.5, .42)
    t = new().line([(8, 1.6), (8, 2.7)], .7).curve([(8, 5.0), (8.1, 4.3), (8.9, 3.9)], .6)
    cut = new().line([(5.6, 4.3), (10.6, 2.6)], lambda q: .35 + .75 * math.sin(math.pi * q))
    return metal(cloth.mask, *CLOTH, r=1.3), flat(folds.mask, '7F8CAA', .8), flat(eyes.mask, '5C6884', .9), metal(t.mask), metal(cut.mask, *RED)


# ------------------------------------------------------------------ key 6, Fatebending

@wheel(BENDING)
def bend_fate(new):
    """One thread runs true, the other goes wrong."""
    good = new().curve([(3.4, 12.6), (5.6, 10.4), (6.0, 7.2), (5.2, 5.4), (5.8, 3.4)], .95)
    bad = new().line([(12.0, 12.8), (9.4, 10.6), (12.2, 8.8), (9.2, 6.6), (11.6, 4.8)], .95)
    tip = new().poly([(9.6, 5.0), (12.8, 2.6), (12.9, 6.2)])
    drop_ = new().drop(5.9, 1.6, .75)
    return metal(good.mask, *BLUE), metal(drop_.mask), metal(bad.mask, SILVER, BRIGHT), metal(tip.mask, *RED)


@wheel(BENDING)
def tie_fates(new):
    """Two threads, one knot."""
    a = new().curve([(2.4, 5.0), (5.4, 5.4), (9.4, 9.6), (11.2, 8.2), (9.8, 6.2), (6.4, 10.2), (2.6, 11.0)], 1.35)
    b = new().curve([(13.6, 5.0), (10.6, 5.4), (6.6, 9.6), (4.8, 8.0), (6.2, 6.2), (9.6, 10.2), (13.4, 11.0)], 1.35)
    ends = new().dot(2.6, 5.0, 1.0).dot(2.6, 11.0, 1.0)
    ends_b = new().dot(13.4, 5.0, 1.0).dot(13.4, 11.0, 1.0)
    over = new().poly([(6.9, 4), (12, 4), (12, 7.9), (6.9, 7.9)])
    top = np.minimum(a.mask, over.mask)
    return metal(np.maximum(a.mask, ends.mask)), edge(b.mask, NIGHT, .85), metal(np.maximum(b.mask, ends_b.mask), *BLUE), edge(top, NIGHT, .5), metal(top)


@wheel(BENDING)
def fated_meeting(new):
    """Two of them, and the thread that winds them together."""
    a, b = person(new(), 4.3, 4.4, .95), person(new(), 11.7, 4.4, .95)
    t = new().curve([(4.3, 8.8), (6.2, 7.0), (8, 8.8), (9.8, 10.6), (11.7, 8.8)], .7)
    u = new().curve([(4.3, 8.8), (6.2, 10.6), (8, 8.8), (9.8, 7.0), (11.7, 8.8)], .7)
    return metal(a.mask, r=1.2), metal(b.mask, *BLUE, r=1.2), edge(u.mask, NIGHT, .8), flat(u.mask, 'B8D4F0'), edge(t.mask, NIGHT, .8), flat(t.mask, 'FFFFFF')


def woman(new, x, top, k=1.0, head=True):
    """A long white dress; returns (dress, head)."""
    y = lambda v: top + v * k
    d = new().poly([(x - .55 * k, y(2.5)), (x + .55 * k, y(2.5)), (x + 1.25 * k, y(3.2)), (x + .8 * k, y(5.6)), (x + 2.0 * k, y(10.6)), (x - 2.0 * k, y(10.6)), (x - .8 * k, y(5.6)), (x - 1.25 * k, y(3.2))])
    h = new()
    if head:
        h.oval(x, y(1.35), 1.0 * k, 1.3 * k)
    return d, h


@wheel(BENDING)
def mythical_form(new):
    """The three: without eyes, without arms, without a head."""
    d1, h1 = woman(new, 4.3, 3.0, .97)
    d3, _ = woman(new, 11.7, 3.0, .97, False)
    d2, h2 = woman(new, 8, 2.0, 1.08)
    hair1 = new().blob([(4.3, 2.4), (5.7, 3.4), (5.9, 6.2), (5.4, 9.4), (4.3, 9.8), (3.2, 9.4), (2.7, 6.2), (2.9, 3.4)])
    face1 = new().oval(4.3, 4.5, .78, 1.1)
    hair2 = new().blob([(8, 1.2), (9.5, 2.4), (9.7, 5.8), (10.4, 10.2), (11.0, 13.2), (8, 13.6), (5.0, 13.2), (5.6, 10.2), (6.3, 5.8), (6.5, 2.4)])
    face2 = new().oval(8, 3.6, .85, 1.2)
    knife = new().line([(11.7, 8.6), (11.7, 2.4)], lambda q: 1.1 - .5 * q)
    guard = new().line([(10.6, 8.2), (12.8, 8.2)], .7)
    front = new().poly([(8 - .5, 4.8), (8 + .5, 4.8), (9.0, 8.0), (9.6, 13.4), (6.4, 13.4), (7.0, 8.0)])
    return (metal(d1.mask, *CLOTH), metal(d3.mask, *CLOTH), metal(hair1.mask, *HAIR), flat(face1.mask, 'F3EAE8'), metal(np.minimum(d1.mask, new().poly([(3.6, 5.8), (5.0, 5.8), (5.6, 14), (3.0, 14)]).mask), *CLOTH),
            edge(knife.mask, NIGHT, .8), metal(knife.mask, 'A8B8D0', 'FFFFFF'), metal(guard.mask, *IRON),
            edge(hair2.mask, NIGHT, .7), metal(hair2.mask, *WATER), metal(front.mask, *CLOTH), flat(face2.mask, 'F3EAE8'))


@wheel(BENDING)
def destiny_thread(new):
    return tuple(spindle(new, .92, (.7, .6)))


def spindle(new, k=1.0, at=(0, 0)):
    """A dark spindle lying from lower left to upper right, wound with silver, its end hanging down with a drop."""
    p = lambda x, y: (at[0] + x * k, at[1] + y * k)
    along, side = np.array([1, -1]) / math.sqrt(2), np.array([1, 1]) / math.sqrt(2)
    c = np.array([7.0, 7.4])
    at_ = lambda a, s: p(*(c + along * a + side * s))
    shaft = new().line([at_(-6.6, 0), at_(6.6, 0)], 1.25 * k)
    ends = new().dot(*at_(-6.4, 0), 1.0 * k).dot(*at_(6.4, 0), 1.0 * k)
    discs = new().line([at_(-3.7, -2.9), at_(-3.7, 2.9)], 1.25 * k).line([at_(3.7, -2.9), at_(3.7, 2.9)], 1.25 * k)
    body = new().poly([at_(-3.2, -1.9), at_(0, -2.7), at_(3.2, -1.9), at_(3.2, 1.9), at_(0, 2.7), at_(-3.2, 1.9)])
    turns = new()
    for a in (-1.7, .1, 1.9):
        turns.line([at_(a - .35, -2.6), at_(a + .35, 2.6)], .5 * k)
    loose = new().curve([at_(2.2, 2.0), p(12.4, 8.0), p(12.9, 9.8), p(12.6, 11.4)], .8 * k)
    d = new().drop(*p(12.6, 10.6), 1.15 * k)
    return (metal(shaft.mask, '141824', '3A435E', '8090B4'), metal(ends.mask), metal(body.mask, '6F84A8', 'BCCBE0', 'F4F9FF', r=1.2), flat(np.minimum(turns.mask, body.mask), '55698E', .75),
            metal(discs.mask, '141824', '333C56', '7484A8'), metal(loose.mask, SILVER, BRIGHT), metal(d.mask, *BLUE))


# ------------------------------------------------------------------ small ones: what to tie, who goes to whom

@small
def tie_theirs(new):
    """Three of them on one thread."""
    a, b, c = person(new(), 3, 2.2, .72), person(new(), 13, 2.2, .72), person(new(), 8, 7.6, .86)
    t = new().line([(3, 5.6), (13, 5.6), (8, 11.6), (3, 5.6)], .9)
    return metal(a.mask, *BLUE), metal(b.mask, *BLUE), metal(c.mask, *BLUE), edge(t.mask, NIGHT, .7), flat(t.mask, 'F4F9FF')


@small
def tie_mine(new):
    """You and one of them."""
    a, b = person(new(), 3.7, 3.2, 1.2), person(new(), 12.3, 3.2, 1.2)
    t = new().curve([(3.7, 9), (6, 7.6), (8, 9), (10, 10.4), (12.3, 9)], 1.0)
    return metal(a.mask, r=1.2), metal(b.mask, *BLUE, r=1.2), edge(t.mask, NIGHT, .8), flat(t.mask, 'F4F9FF')


def arrow(ink, a, b, width=1.5, head=2.6):
    a, b = np.array(a, float), np.array(b, float)
    d = (b - a) / np.linalg.norm(b - a)
    n = np.array([-d[1], d[0]])
    ink.line([tuple(a), tuple(b - d * head * .8)], width)
    return ink.poly([tuple(b), tuple(b - d * head + n * head * .85), tuple(b - d * head - n * head * .85)])


@small
def meet_comes(new):
    """It comes to you."""
    who = person(new(), 3.6, 3, 1.25)
    return metal(who.mask, r=1.2), metal(arrow(new(), (15, 8.4), (7.4, 8.4)).mask, *BLUE)


@small
def meet_go(new):
    """You go to it."""
    who = person(new(), 12.4, 3, 1.25)
    return metal(who.mask, *BLUE, r=1.2), metal(arrow(new(), (1, 8.4), (8.6, 8.4)).mask)


@small
def meet_other(new):
    """Two of them meet."""
    a, b = person(new(), 2.9, 1.2, .95), person(new(), 13.1, 1.2, .95)
    t = arrow(new(), (2, 12.4), (7.6, 12.4), 1.3, 2.4)
    u = arrow(new(), (14, 12.4), (8.4, 12.4), 1.3, 2.4)
    return metal(a.mask, *BLUE), metal(b.mask, *BLUE), metal(t.mask), metal(u.mask)


WHEEL, SMALL = dict(icons.WHEEL), dict(icons.SMALL)
for _own, _old in zip((icons.WHEEL, icons.SMALL), _kept):            # icons.py keeps its own set
    _own.clear()
    _own.update(_old)


def item():
    art = stack(*spindle(lambda: Ink(16), 1.0, (.5, .4)))
    return stack(edge(np.asarray(art)[..., 3] / 255., '0C0E16', .9), art)


def main(assets, preview=None):
    out = []
    todo = [('gui/ability_menus/blade_of_fate/' + n, fn) for n, fn in WHEEL.items()] + [('gui/blade_of_fate/' + n, fn) for n, fn in SMALL.items()] + [('item/destiny_thread', item)]
    for name, fn in todo:
        path = os.path.join(assets, 'textures', name + '.png')
        os.makedirs(os.path.dirname(path), exist_ok=True)
        fn().save(path)
        out.append(path)
    for path, data in (('items/destiny_thread.json', {'model': {'type': 'minecraft:model', 'model': 'circle_of_inevitability:item/destiny_thread'}}),
                       ('models/item/destiny_thread.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'circle_of_inevitability:item/destiny_thread'}})):
        with open(os.path.join(assets, path), 'w') as f:
            f.write(json.dumps(data, indent=2) + '\n')
        out.append(os.path.join(assets, path))
    if preview:
        sheet = Image.new('RGBA', (5 * 232, 2 * 232 + 132), (60, 60, 68, 255))
        for i, path in enumerate(p for p in out if p.endswith('.png')):
            img = Image.open(path).convert('RGBA')
            if i < len(WHEEL):
                sheet.alpha_composite(img.resize((224, 224), Image.NEAREST), (i % 5 * 232 + 4, i // 5 * 232 + 4))
                sheet.alpha_composite(img, (i % 5 * 232 + 196, i // 5 * 232 + 200)) if i < 9 else None
            else:
                sheet.alpha_composite(img.resize((112, 112), Image.NEAREST), ((i - len(WHEEL)) * 124 + 4, 2 * 232 + 10))
        sheet.save(preview)
    return out


if __name__ == '__main__':
    print('\n'.join(main(sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else None)))
