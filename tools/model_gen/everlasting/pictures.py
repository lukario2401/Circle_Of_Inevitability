"""The painted pictures of the Everlasting pathway (textures/gui/everlasting).

python3 tools/model_gen/everlasting/pictures.py src/main/resources/assets/circle_of_inevitability [folder for contact sheets]

  gate_ID.png, gate_ID_open.png    64x64    a gate of the ladder, shut and standing open; clear round it. ID: emblems.GATES
  vision_ID.png                    128x80   what is behind it (the two lines of text are Heaven.vision)
  ladder.png                       256x256  the ground of the ladder screen
  sigil_ID.png                     64x64    the ten Great Old Ones who send letters and lend thoughts
  sigil_GATE.png                   32x32    the emblem of a gate alone (the counter of a song)
  creed_ID.png, persuade_ID.png    32x32    the choices of Creed and Persuade, like the traits of the Second Law: no ground, a dark line round
                                            (icons.py puts the same into a frame, for the wheel)

A gate is one entry in FRAMES (its stone and metal, the hole in it) and a light in BEHIND; a vision a function under @vision, a sigil one
under @sigil, a choice one under @choice.
"""
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gui_art import *  # noqa: E402,F403
from gui_art import (ASH, BLOOD, COS, GATE, GATES, HEART, LILAC, MARBLE, NIGHT, PAPER, ROBE, SIN, STEEL, TAU, VIOLET, VOICE, VOID, WHITE, WOOD, Ink, alpha, around,  # noqa: E402
                     blur, bolt, both, bubble, arrow, edge, emblem, emblems, eye, faded, figure, flat, glow, glyph, heart, inside, lips, lit, over, picture, ramp, rgb, sheet, smooth, soft_noise, stack, star,
                     turned, under)


def hard(mask, cut=.5):
    return (mask > cut).astype(float)


def grid(w, h=None):
    """Two maps 0..1: across, down."""
    h = h or w
    v, u = np.mgrid[0:h, 0:w]
    return (u + .5) / w, (v + .5) / h


def rough(layer, seed, amount=.16, scale=5):
    """Uneven metal: the colours go a little up and down."""
    a = np.asarray(layer).astype(float)
    h, w = a.shape[:2]
    n = soft_noise(w, h, scale, seed) * .7 + np.random.RandomState(seed).rand(h, w) * .3
    a[..., :3] = np.clip(a[..., :3] * (1 + (n - .5) * 2 * amount)[..., None], 0, 255)
    return Image.fromarray(a.astype('uint8'), 'RGBA')


def few(layer, count=28, dither=0):
    """Only so many colours, as if it had been put down pixel by pixel."""
    a = np.asarray(layer)
    im = Image.fromarray(a[..., :3], 'RGB').quantize(count, Image.Quantize.MEDIANCUT, dither=dither).convert('RGB')
    return Image.fromarray(np.dstack([np.asarray(im), a[..., 3]]), 'RGBA')


# ------------------------------------------------------------------ gates, 64 x 64

N = 64


def ink():
    return Ink(N, units=(N, N))


def _arch(x0, x1, top, spring, foot, kind='round'):
    """The outline of a hole: from its left foot over the arch to its right foot."""
    c, r = (x0 + x1) / 2, (x1 - x0) / 2
    if kind == 'flat':
        pts = [(x0, spring), (x0 + 3, top + 1), (x0 + 6, top), (x1 - 6, top), (x1 - 3, top + 1), (x1, spring)]
    elif kind == 'point':
        half = [(c - r * (1 - t) ** .62, spring + (top - spring) * t ** .85) for t in np.linspace(0, 1, 16)]
        pts = half + [(2 * c - x, y) for x, y in reversed(half)]
    else:
        pts = [(c - r * COS(a), spring - (spring - top) * SIN(a)) for a in np.linspace(0, math.pi, 24)]
    return [(x0, foot)] + pts + [(x1, foot)]


def _steps(new, x0, x1, y, count=2, colors=None):
    out = []
    for i in reversed(range(count)):
        a = new().poly([(x0 - i * 2.5, y + i * 2.5), (x1 + i * 2.5, y + i * 2.5), (x1 + i * 2.5, y + i * 2.5 + 2.5), (x0 - i * 2.5, y + i * 2.5 + 2.5)])
        top = new().line([(x0 - i * 2.5, y + i * 2.5 + .5), (x1 + i * 2.5, y + i * 2.5 + .5)], 1)
        out += [flat(hard(a.mask), colors[1]), flat(hard(top.mask), colors[2])]
    return stack(*out)


# each: (what stands behind the frame, the frame, what is on it), the hole
def frame_lead(new):
    """A battered pylon, bolted together, too heavy to have been carried here. Two bells hang on it."""
    c = GATE['lead']
    body = new().poly([(7, 59), (11, 17), (53, 17), (57, 59)])
    lintel = new().poly([(6, 9), (58, 9), (55, 19), (9, 19)])
    cap = new().poly([(9, 5), (55, 5), (58, 9), (6, 9)])
    hole = _arch(18, 46, 24, 29, 59, 'flat')
    rivets = new()
    for x in range(12, 56, 8):
        rivets.dot(x, 14, 1.1)
    for y in (26, 36, 46, 55):
        rivets.dot(13.6 - (y - 26) * .06, y, 1.0).dot(50.4 + (y - 26) * .06, y, 1.0)
    seams = new().line([(9, 19.5), (55, 19.5)], 1).line([(10, 31), (17, 31)], .8).line([(47, 31), (54, 31)], .8).line([(9, 51), (17, 51)], .8).line([(47, 51), (55, 51)], .8)
    return [over(rough(lit(body.mask, *c, r=2.4), 3)), over(rough(lit(lintel.mask, *c, r=2.0), 5)), over(lit(cap.mask, c[1], c[2], c[3], r=1.2)), flat(seams.mask, c[0], .8), lit(rivets.mask, c[1], c[2], c[3], 'F0F5FA'),
            _steps(new, 7, 57, 59, 2, c)], hole


def frame_tin(new):
    """Slim columns, an arch like a bud, and it has flowered."""
    c = GATE['tin']
    outer = new().poly(_arch(11, 53, 5, 30, 59, 'point'))
    hole = _arch(17, 47, 13, 32, 59, 'point')
    pillars = new().line([(14, 59), (14, 31)], 5).line([(50, 59), (50, 31)], 5)
    rings = new().line([(10.5, 31), (17.5, 31)], 2.4).line([(46.5, 31), (53.5, 31)], 2.4).line([(10.5, 57), (17.5, 57)], 2.6).line([(46.5, 57), (53.5, 57)], 2.6)
    vine, leaves, blooms, hearts = new(), new(), new(), new()
    vine.curve([(13, 55), (16, 47), (12, 40), (16, 33), (14, 25), (20, 17), (27, 11), (32, 8)], 1.0).curve([(51, 55), (48, 47), (52, 40), (48, 33), (50, 25), (44, 17), (37, 11), (32, 8)], 1.0)
    for x, y, a in ((13, 46, 40), (15, 37, -50), (12.5, 29, 30), (18, 18.6, -30), (25, 12.6, 40)):
        for s, X in ((1, x), (-1, 64 - x)):
            leaves.poly(turned([(0, -2.4), (1.3, 0), (0, 2.2), (-1.3, 0)], X, y, a * s))
    for x, y, r in ((32, 5.6, 4.6), (21, 15, 2.7), (43, 15, 2.7), (12.4, 25.4, 2.7), (51.6, 25.4, 2.7)):
        for i in range(5):
            blooms.dot(*around(x, y, r * .62, i * 72 - 90), r * .5)
        hearts.dot(x, y, r * .34)
    return [over(rough(lit(outer.mask, *c, r=2), 8, .08)), over(lit(pillars.mask, *c, r=1.6)), over(lit(rings.mask, *c)), flat(vine.mask, '4E7A4E'), lit(leaves.mask, '2E5A3E', '5E9A68', 'A8D8A0'),
            over(lit(blooms.mask, 'C04A78', 'F07AA4', 'FFC8DA', 'FFFFFF')), flat(hearts.mask, 'FFE48A'), _steps(new, 9, 55, 59, 2, c)], hole


def frame_bronze(new):
    """The front of a seat of judgement: columns, a gable, thunder on its ridge."""
    c = GATE['bronze']
    gable = new().poly([(5, 19), (32, 4), (59, 19)])
    beam = new().poly([(5, 19), (59, 19), (59, 25), (5, 25)])
    field = new().poly([(14, 18), (32, 8), (50, 18)])
    wall = new().poly([(9, 25), (55, 25), (55, 59), (9, 59)])
    hole = [(20, 59), (20, 29), (44, 29), (44, 59)]
    cols, flutes, caps = new(), new(), new()
    for x in (11.5, 17, 47, 52.5):
        cols.line([(x, 28), (x, 57)], 4.2)
        flutes.line([(x + .9, 29), (x + .9, 56)], .8)
        caps.poly([(x - 2.9, 25), (x + 2.9, 25), (x + 2.2, 28), (x - 2.2, 28)]).poly([(x - 2.8, 56.6), (x + 2.8, 56.6), (x + 2.8, 59), (x - 2.8, 59)])
    b = new().poly([(33.4, 8.4), (28.6, 13.6), (31.4, 13.6), (29.8, 18), (35.6, 12.4), (32.8, 12.4), (35, 8.4)])
    teeth = new()
    for x in range(8, 58, 4):
        teeth.poly([(x, 22.6), (x + 2, 22.6), (x + 2, 24.4), (x, 24.4)])
    tips = new().dot(5.5, 17, 1.8).dot(58.5, 17, 1.8).dot(32, 3.6, 2.0)
    return [over(rough(lit(wall.mask, '2E1808', '5A3614', '80501E', 'A87034', r=2), 11)), over(rough(lit(gable.mask, *c, r=1.8), 12)), flat(hard(field.mask), '4A2A10'), over(rough(lit(beam.mask, *c, r=1.6), 13)), flat(hard(teeth.mask), c[0]),
            over(lit(cols.mask, *c, r=1.3), flat(flutes.mask, c[0], .7)), over(lit(caps.mask, *c)), over(lit(b.mask, *GATE['gold'])), over(lit(tips.mask, *GATE['gold'])), _steps(new, 7, 57, 59, 2, c)], hole


def frame_iron(new):
    """High and narrow, wings at its shoulders, and it never stands quite still."""
    c = GATE['iron']
    outer = new().poly(_arch(17, 47, 7, 20, 59))
    hole = _arch(22, 42, 13, 22, 59)
    wings = []
    for s in (-1, 1):
        for a, long, w in ((74, 25, 3.0), (56, 25, 3.2), (39, 22, 3.2), (22, 17.5, 3.0), (4, 12, 2.6)):
            x, y = 32 + s * 13, 31
            rad = math.radians(a)
            pts = [(x, y), (x + s * COS(rad - .34) * long * .5, y - SIN(rad - .34) * long * .5), (x + s * COS(rad) * long * .78, y - SIN(rad) * long)]
            wings.append(over(lit(new().curve(pts, lambda t, w=w: w * (.5 + SIN(math.pi * min(1, .12 + .84 * t)))).mask, *c, r=1.2)))
    ribs = new()
    for y in (26, 34, 42, 50):
        ribs.line([(17.5, y + 1.4), (21.5, y - 1)], .9).line([(46.5, y + 1.4), (42.5, y - 1)], .9)
    ball = new().dot(32, 7, 3.4)
    drops = new().drop(20, 53, 1.0).drop(45, 50, .8)
    foot = new().poly([(13, 57), (51, 57), (51, 60), (13, 60)])
    return [*wings, over(rough(lit(outer.mask, *c, r=2), 21, .1)), flat(ribs.mask, c[0], .8), over(lit(ball.mask, *c, r=1.6)), over(lit(foot.mask, *c)), _steps(new, 11, 53, 59.5, 2, c)], hole


def frame_mixed(new):
    """Put together from what lay on a battlefield."""
    c = GATE['mixed']
    outer = new().poly([(8, 60), (10, 40), (8, 26), (13, 13), (20, 15), (24, 7), (32, 11), (41, 6), (45, 14), (52, 12), (55, 27), (53, 41), (56, 60)])
    hole = [(18, 59), (17, 36), (21, 23), (32, 17), (43, 23), (47, 36), (46, 59)]
    plates = []
    for pts, ramp_ in (([(8, 60), (9, 45), (18, 43), (18, 60)], STEEL), ([(47, 44), (55, 47), (56, 60), (46, 60)], GATE['bronze']), ([(8, 27), (13, 14), (20, 16), (21, 24), (16, 32), (9, 34)], GATE['bronze']),
                       ([(44, 15), (52, 13), (54, 27), (46, 31), (42, 23)], STEEL), ([(24, 8), (32, 11), (33, 17), (22, 21)], STEEL)):
        plates.append(over(rough(lit(new().poly(pts).mask, *ramp_, r=1.6), len(plates) + 30, .2)))
    swords = new()
    grips = new()
    for x, y, a, k in ((14, 21, -28, 1.0), (50, 20, 26, 1.0), (32, 11, 4, .92), (24, 13, -14, .7), (41, 12, 15, .7)):
        swords.poly(turned([(-1.7, 0), (-1.5, -13), (0, -16), (1.5, -13), (1.7, 0)], x, y + 2, a, k))
        grips.line(turned([(-3.4, 1), (3.4, 1)], x, y + 1, a, k), 1.8 * k)
    rivets = new()
    for x, y in ((11, 48), (15.6, 47), (11, 56), (49, 49), (53, 51), (52, 57), (13, 20), (17, 27), (48, 18), (50, 25), (27, 12), (25, 18), (12, 38), (52, 38)):
        rivets.dot(x, y, .9)
    drip = new().line([(20, 24), (19.6, 29)], .9).line([(38, 16), (38, 20)], .9)
    return [over(lit(swords.mask, *STEEL)), over(rough(lit(outer.mask, *c, r=2), 40, .16)), *plates, over(lit(grips.mask, *GATE['gold'])), lit(rivets.mask, 'E0A080', 'FFE0C0', 'FFFFFF'), _steps(new, 7, 57, 59, 2, c)], hole


def frame_silver(new):
    """A round moon gate; the old moon lies on it."""
    c = GATE['silver']
    ring = new().oval(32, 34, 26.5)
    wall = new().poly([(12, 60), (12, 48), (52, 48), (52, 60)])
    hole = [(32 + 20.5 * COS(a), 34.5 + 20.5 * SIN(a)) for a in np.linspace(math.radians(118), math.radians(422), 60)] + [(41.6, 59), (22.4, 59)]
    moon = new().dot(32, 8, 7.4).cut(new().dot(32, 4.4, 6.3))
    phases, dark = new(), new()
    for i, a in enumerate((-155, -130, -108, -72, -50, -25)):
        x, y = around(32, 34, 23.5, a)
        phases.dot(x, y, 1.9)
        if i != 2:
            dark.dot(x + (i - 2.5) * .9, y - .2, 1.6)
    stars_ = new().dot(9, 14, .8).dot(55, 13, .8).dot(13, 8, .55).dot(51, 7, .55)
    sills = new().oval(32, 34, 21.6, width=1.0)
    return [over(rough(lit(both(ring.mask, wall.mask), *c, r=2.4), 50, .08)), flat(sills.mask, c[0], .7), flat(phases.mask, 'FFFFFF'), flat(np.minimum(dark.mask, phases.mask), '3A4468'), over(lit(moon.mask, *c, r=1.4)), flat(stars_.mask, 'FFFFFF'),
            _steps(new, 10, 54, 59.5, 2, c)], hole


def frame_gold(new):
    """The arch is half a sun; its rays are the wall."""
    c = GATE['gold']
    rays = new()
    for i, a in enumerate(range(-180, 1, 15)):
        far = 30.5 if i % 2 == 0 else 25.5
        rays.poly([around(32, 31, 18, a - 6.5), around(32, 31, far, a), around(32, 31, 18, a + 6.5)])
    outer = new().poly(_arch(11, 53, 10, 31, 59))
    hole = _arch(18, 46, 17, 31, 59)
    rim = new().line(_arch(14.4, 49.6, 13.4, 31, 59), 1.0)
    studs = new()
    for a in range(-180, 1, 30):
        studs.dot(*around(32, 31, 17.6, a), 1.3)
    for y in (40, 49):
        studs.dot(14.4, y, 1.2).dot(49.6, y, 1.2)
    bases = new().poly([(9, 55), (19, 55), (19, 59), (9, 59)]).poly([(45, 55), (55, 55), (55, 59), (45, 59)])
    return [over(lit(rays.mask, 'B8801C', 'F2C14A', 'FFF0A8', r=1.0)), over(rough(lit(outer.mask, *c, r=2.2), 60, .08)), flat(rim.mask, c[0], .7), over(lit(studs.mask, 'FFE070', 'FFF6C0', 'FFFFFF')), over(lit(bases.mask, *c)), _steps(new, 9, 55, 59, 2, c)], hole


def frame_formless(new):
    """The place where a door would be, marked off."""
    c = GATE['formless']
    hole = _arch(18, 46, 7, 21, 59)
    lines = new().line(_arch(15.5, 48.5, 4.5, 21, 59.6), 1.9)
    inner = new().line(_arch(18.6, 45.4, 7.6, 21, 59.6), .8)
    feet = new().line([(9.5, 60), (22, 60)], 1.8).line([(42, 60), (54.5, 60)], 1.8)
    gaps = new()
    for x, y in ((15.5, 38), (48.5, 47), (41.4, 6.4)):
        gaps.dot(x, y, 2.1)
    marks = new()
    for i, (x, y) in enumerate(((10, 24), (54, 31), (9.4, 46), (55, 17))):
        glyph(marks, i * 3 + 1, x, y, .62, 1.3)
    keep = 1 - gaps.mask
    return [glow(lines.mask * keep, 2.6, 'A78BFA', .7), flat(marks.mask, 'A78BFA', .9), over(lit(both(lines.mask, feet.mask) * keep, *c, r=1.0)), flat(inner.mask * keep, '6E5AB8', .8)], hole


FRAMES = {'lead': frame_lead, 'tin': frame_tin, 'bronze': frame_bronze, 'iron': frame_iron, 'mixed': frame_mixed, 'silver': frame_silver, 'gold': frame_gold, 'formless': frame_formless}
LEAVES = {'lead': ('1E242C', '3C4652', '606C7C', '94A2B4'), 'tin': ('54203A', '8E4664', 'C67C98', 'F2BCD0'), 'bronze': ('34190A', '6A3E18', '9C6A30', 'D8A45A'), 'iron': ('163642', '386E82', '6CA8BC', 'B8E4F0'),
          'mixed': ('2C0A0E', '5E1C1A', '92362C', 'D0705A'), 'silver': ('38415E', '6A789C', 'A4B4D4', 'E0EAFA'), 'gold': ('5A3604', '9A6812', 'D09C2E', 'F8DC86')}
# where the emblem sits on the leaves: (x, y, size)
SEATS = {'lead': (32, 41, 21), 'tin': (32, 39, 21), 'bronze': (32, 43, 19), 'iron': (32, 33, 17), 'mixed': (32, 39, 21), 'silver': (32, 35, 24), 'gold': (32, 36, 21)}


def _closed_leaves(id_, hole):
    c, new = LEAVES[id_], ink
    x, y, size = SEATS[id_]
    m = hard(new().poly(hole).mask)
    leaf = rough(lit(m, *c, r=3.0, tilt=.5), 70 + GATES.index(id_), .12)
    top, foot = min(p[1] for p in hole), 59
    left, right = min(p[0] for p in hole), max(p[0] for p in hole)
    planks = new()
    for X in (left + (32 - left) * .5, right - (right - 32) * .5):
        planks.line([(X, top), (X, foot)], .9)
    bands = new()
    for Y in (y - size * .74, y + size * .72):
        if top + 3 < Y < foot - 3:
            bands.line([(left, Y), (right, Y)], 2.2)
    seam = new().line([(32, top), (32, foot)], 1.0)
    rings = new()
    for s in (-1, 1):
        rings.oval(32 + s * 3.6, min(foot - 5, y + size * .5 + 4.6), 1.6, 1.8, width=.9)
    sign = emblem(N, id_, x / 4, y / 4, size / 4)
    return inside(stack(leaf, flat(planks.mask, c[0], .6), over(lit(bands.mask, *c)), flat(seam.mask, NIGHT, .95), over(lit(hard(sign, .45), *GATE[id_], r=1.0)), flat(seam.mask * hard(sign, .45), c[0], .75), over(lit(rings.mask, *GATE[id_]))), m)


# what stands behind each gate, seen from here: (top, middle, bottom of the light), and something in it
def _behind(id_, hole):
    new, (u, v) = ink, grid(N)
    m = hard(new().poly(hole).mask)
    top = min(p[1] for p in hole) / N
    t = np.clip((v - top) / (.92 - top), 0, 1)
    deep = lambda *colors, k=1.0: picture(ramp(t ** k, *colors), m)
    if id_ == 'lead':
        sea = np.clip((t - .66) * 40, 0, 1)
        waves = np.sin(v * 190 + np.sin(u * 40) * 1.6) > .55
        bells = new()
        for x, y, k in ((25, 33, .9), (38, 30, .7), (33, 40, 1.15)):
            bells.line([(x, 20), (x, y)], .7).blob([(x, y - 1), (x + 2.6 * k, y + 1.4 * k), (x + 3.2 * k, y + 5 * k), (x + 4.4 * k, y + 7.4 * k), (x - 4.4 * k, y + 7.4 * k), (x - 3.2 * k, y + 5 * k), (x - 2.6 * k, y + 1.4 * k)])
        return stack(deep('4A5464', '98A6B8', 'E4ECF4', k=.8), flat(m * sea, '56657A'), flat(m * sea * waves, 'A8B8C8'), over(lit(bells.mask, '1C222A', '3E4854', '6C7888', r=1.2)))
    if id_ == 'tin':
        sun = new().dot(32, 32, 7)
        stems, heads, eyes = new(), new(), new()
        for x, y, r in ((23, 47, 3.0), (30, 43, 3.6), (38, 46, 3.2), (43, 50, 2.6), (34.6, 52, 3.0), (26, 53, 2.6), (20, 53, 2.2)):
            stems.line([(x, y), (x + 1, 60)], 1.0)
            for i in range(6):
                heads.dot(*around(x, y, r * .72, i * 60), r * .46)
            eyes.dot(x, y, r * .42)
        return stack(deep('E07A9C', 'FFC4D4', 'FFF0E4'), glow(sun.mask, 4, 'FFFFFF', .8), flat(m * (t > .86), '6EA070'), flat(stems.mask, '4E8258'), over(lit(heads.mask, 'E0608C', 'FF9CBC', 'FFE0EA')), flat(eyes.mask, '5A1E3A'))
    if id_ == 'bronze':
        n = soft_noise(N, N, 7, 9)
        cloud = np.clip((n * .55 + t * .75 - .62) * 7, 0, 1)
        b = new().poly([(34, 27), (26.6, 41), (31.4, 41), (28, 55), (38.6, 37), (33.4, 37), (38, 27)])
        return stack(deep('2A1A2E', '6E4636', 'F0A850'), inside(picture(ramp(n * 1.1, '3A2430', '8A5A40', 'E0A468'), cloud), m), glow(b.mask, 3, 'FFD070', .9), over(lit(b.mask, 'FFD850', 'FFF6C0', 'FFFFFF')))
    if id_ == 'iron':
        streaks, letters, seals = new(), new(), new()
        for x, y, long in ((24, 24, 8), (30, 47, 9), (27, 36, 6), (33, 54, 7), (32, 18, 5)):
            streaks.line([(x, y), (x + long, y - long * .5)], .7)
        for x, y, a, k in ((29, 30, -18, 1.0), (37, 40, 14, .85), (27, 46, -30, .75), (36, 24, 22, .6), (34, 52, -10, .7)):
            letters.poly(turned([(-4.4, -2.9), (4.4, -2.9), (4.4, 2.9), (-4.4, 2.9)], x, y, a, k))
            seals.line(turned([(-4.2, -2.7), (0, .6), (4.2, -2.7)], x, y, a, k), .7)
        return stack(deep('3E8CA8', 'A8E0EE', 'F4FFFF'), flat(streaks.mask, 'FFFFFF', .9), over(flat(letters.mask, 'FFFDF2'), flat(np.minimum(seals.mask, letters.mask), '7AA0B0')))
    if id_ == 'mixed':
        rain, men = new(), new()
        rnd = np.random.RandomState(4)
        for _ in range(34):
            x, y = rnd.uniform(16, 50), rnd.uniform(15, 56)
            rain.line([(x, y), (x - 1.2, y + 4.6)], .6)
        for x, y, s in ((23, 46, 1), (28.4, 48, 1), (35.8, 48, -1), (41, 46, -1)):
            men.dot(x, y, 1.9).line([(x, y + 3), (x, 60)], 4.0).line([(x + s * 2.2, 59), (x + s * 2.2, y - 13)], .8).poly([(x + s * 2.2 - 1.2, y - 12), (x + s * 2.2 + 1.2, y - 12), (x + s * 2.2, y - 16)])
        return stack(deep('4A0A10', 'C03A2C', 'FFA05A'), flat(rain.mask * m, 'FF6A4A', .8), flat(men.mask, '1C0408'))
    if id_ == 'silver':
        moon = new().dot(34, 28, 6.2)
        sea = np.clip((t - .72) * 40, 0, 1)
        path = (np.abs(u * 64 - 34 + np.sin(v * 150) * 2.2) < 1.2 + (t - .7) * 14) & (np.sin(v * 200) > -.2)
        lids = new().arc(34, 28, 3.4, 2.0, 12, 168, .9)
        stars_ = new().dot(22, 24, .7).dot(26, 36, .55).dot(43, 38, .7).dot(20, 38, .5).dot(28, 20, .6).dot(45, 28, .5)
        return stack(deep('0C1230', '26356E', '8EA4DC'), flat(m * sea, '1A2A5C'), flat(m * sea * path, 'E8F2FF'), flat(stars_.mask, 'FFFFFF'), glow(moon.mask, 3, 'DCE6F5', .8), lit(moon.mask, 'B8C8E8', 'F0F6FF', 'FFFFFF'), flat(lids.mask, '5A6A98'))
    if id_ == 'gold':
        sun = new().dot(32, 43, 7.6)
        far = np.hypot(u * 64 - 32, v * 64 - 43)
        beams = np.clip(np.cos(np.arctan2(v * 64 - 43, u * 64 - 32) * 14) * 3, 0, 1) * np.clip(1 - far / 34, 0, 1)
        return stack(deep('E88A2A', 'FFC850', 'FFF6C8'), flat(m * beams, 'FFFFE8', .75), glow(sun.mask, 5, 'FFFFFF', .9), flat(sun.mask, 'FFFFFF'), flat(m * (v * 64 > 50), 'D88A24'), flat(m * (np.abs(v * 64 - 50.5) < .6), 'FFF6C0'),
                     flat(m * (v * 64 > 51) * (np.abs(u * 64 - 32) < 6 - (v * 64 - 51) * .3) * (np.sin(v * 200) > 0), 'FFF0A0'))
    # formless: a starry void, and a mouth a long way in
    r = np.hypot((u - .5) * 1.7, v - .56)
    void = picture(ramp(np.clip(r * 1.9 + (soft_noise(N, N, 8, 3) - .5) * .35, 0, 1), '4A2E9A', '241656', '0D0920', '050409'), m)
    rnd, sky, bright = np.random.RandomState(12), np.zeros((N, N)), new()
    for _ in range(70):
        sky[rnd.randint(8, 58), rnd.randint(18, 46)] = rnd.uniform(.35, 1)
    for x, y in ((24, 18), (40, 26), (23, 47), (38, 52)):
        bright.line([(x - 1.5, y), (x + 1.5, y)], .7).line([(x, y - 1.5), (x, y + 1.5)], .7)
    mouth = lips(lambda: Ink(N, units=(N, N)), 32, 37, 8.6, 2.4, 2.6, ('2E1E6E', '6E54C4', 'B49CF0', 'F0E6FF'), hole='020106', line=False)
    halo_ = new().oval(32, 37, 11.5, 7, width=.7).oval(32, 37, 14.5, 11, width=.5)
    return stack(void, flat(sky * m, 'DCD6FF'), flat(bright.mask, 'FFF1C9'), inside(flat(halo_.mask, '7C68C4', .55), m), glow(alpha(mouth), 3, '8A6CF0', .7), mouth)


def _open_leaves(id_, hole):
    """They have swung in: each leaf is a narrow strip at its side of the hole."""
    c, new = LEAVES[id_], ink
    m = hard(new().poly(hole).mask)
    left, right = min(p[0] for p in hole), max(p[0] for p in hole)
    top = min(p[1] for p in hole)
    out = []
    for x, s in ((left, 1), (right, -1)):
        deep = {'iron': 3.0, 'mixed': 3.8}.get(id_, 5.4)
        a = new().poly([(x - s, top - 4), (x + s * deep, top + 5), (x + s * deep, 56), (x - s, 61)])
        rim = new().line([(x + s * deep, top + 5), (x + s * deep, 56)], 1.1)
        ribs = new()
        for Y in (30, 40, 50):
            ribs.line([(x, Y), (x + s * deep, Y - (Y - 40) * .12)], 1.1)
        out += [over(lit(hard(a.mask), *(c if s > 0 else c[:3]), r=1.4), flat(ribs.mask, c[0], .8), flat(rim.mask, GATE[id_][3]))]
    return inside(stack(*out), m)


def gate(id_, is_open):
    layers, hole = FRAMES[id_](ink)
    stone = stack(*layers)
    m = hard(ink().poly(hole).mask)
    a = np.asarray(stone).copy()
    a[..., 3] = np.where((m > 0) & (id_ != 'formless'), 0, a[..., 3])
    stone = Image.fromarray(a, 'RGBA')
    lip = edge(1 - m, NIGHT, .9)                                                          # the shadow of the frame on what is in it
    lip = inside(lip, m)
    if id_ == 'formless':
        if not is_open:
            return stone
        return stack(glow(m, 3.0, '8A6CF0', .55), _behind(id_, hole), stone)
    if not is_open:
        return stack(_closed_leaves(id_, hole), lip, stone)
    light = emblems.GATES[id_].glow
    u, v = grid(N)
    spill = ink().poly([(min(p[0] for p in hole) + 1, 59), (max(p[0] for p in hole) - 1, 59), (max(p[0] for p in hole) + 5, 64), (min(p[0] for p in hole) - 5, 64)])
    whole = stack(_behind(id_, hole), _open_leaves(id_, hole), lip, stone)
    shine = np.clip(blur(m, 3.2) * 1.25 - m, 0, 1) * (alpha(stone) > .5)
    return stack(glow(m, 3.4, light, .5), whole, flat(shine, light, .55), flat(spill.mask * (alpha(whole) > .5), light, .65))


# ------------------------------------------------------------------ visions, 128 x 80

VW, VH = 128, 80
VISION = {}


def vision(fn):
    VISION[fn.__name__] = fn
    return fn


def big():
    return Ink(VW, VH, units=(VW, VH))


BAYER = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16. - .47


def bands(t, colors, steps=None):
    """A sky put down in flat colours, one woven into the next."""
    h, w = t.shape
    weave = np.tile(BAYER, (h // 4 + 1, w // 4 + 1))[:h, :w]
    n = steps or len(colors)
    c = np.array([rgb(x) for x in colors])
    i = np.clip(np.round(np.clip(t, 0, 1) * (n - 1) + weave * .9), 0, n - 1) / (n - 1)
    return picture(ramp(i, *colors), np.ones((h, w)))


def wash(color, mask):
    return flat(np.clip(mask, 0, 1), color)


def _bell(new, x, y, k, swing=0.0, colors=GATE['lead'], chain=None):
    """A bell that hangs from (x, y), 18 high at k 1."""
    at = lambda pts: turned(pts, x, y, swing, k)
    body = new().poly(smooth(at([(-2, 2.2), (0, 1.6), (2, 2.2), (4.3, 5), (5.2, 9.4), (6.4, 13.4), (8.8, 16.6)])) + smooth(at([(8.8, 16.6), (0, 17.8), (-8.8, 16.6)])) + smooth(at([(-8.8, 16.6), (-6.4, 13.4), (-5.2, 9.4), (-4.3, 5), (-2, 2.2)])))
    crown = new().oval(*at([(0, .8)])[0], 1.5 * k, 1.5 * k, width=max(.8, 1.0 * k))
    out = [flat(new().line([(x, -2), (x, y)] if chain is None else [(x, chain), (x, y)], max(.8, 1.1 * k)).mask, colors[0])]
    layers = [lit(crown.mask, *colors), rough(lit(body.mask, *colors, r=max(1, 2.4 * k)), int(x) + 5, .1)]
    if k > .45:
        ring = new().line(smooth(at([(-5.1, 9.2), (0, 10.4), (5.1, 9.2)])), max(.7, .9 * k)).line(smooth(at([(-6.9, 14.0), (0, 15.4), (6.9, 14.0)])), max(.7, .9 * k))
        clap = new().line(at([(0, 16), (0, 18.6)]), 1.2 * k).dot(*at([(0, 19.4)])[0], 1.7 * k)
        layers += [flat(np.minimum(ring.mask, body.mask), colors[0], .75)]
        out.append(over(lit(clap.mask, *colors)))
    return stack(*out, over(*layers) if k > .3 else stack(*layers))


@vision
def lead():
    """A field of bells hangs mouth down over a grey sea. Each one is rung once for everything that was ever put down."""
    new, (u, v) = big, grid(VW, VH)
    line = 52
    sky = bands(v * VH / line + (soft_noise(VW, VH, 22, 4) - .5) * .35, ('2A313C', '3F4956', '5B6776', '7E8B9B', 'A3AFBD', 'C6CFD9'))
    out = [sky]
    far = [(x + (row % 2) * 4.5, 30 + row * 3.6 + 1.2 * SIN(x * .7)) for row in range(3) for x in range(-2, 132, 9)]
    fog = ('66727F', '8693A1', 'A0ACB8', 'BAC4CE')
    for x, y in far:
        out.append(_bell(new, x, y, .24, 0, fog, chain=0))
    mid = [(9, 24), (30, 20), (52, 25), (74, 20), (96, 25), (118, 21)]
    out += [_bell(new, x, y, .56, 0, ('3E4955', '5D6A78', '8290A0', 'B8C4D0'), chain=-1) for x, y in mid]
    y = np.mgrid[0:VH, 0:VW][0]
    upper = np.asarray(stack(*out))
    sea = np.zeros((VH, VW, 3))
    for row in range(line, VH):                                                          # what stands above it, drawn out and dimmed
        d = row - line
        src = max(0, int(line - 1 - d * 1.35))
        shift = int(round(1.6 * SIN(d * 1.9) * (d / 9. + .4)))
        sea[row] = np.roll(upper[src, :, :3], shift, 0) * .58 + rgb('3C4856') * .42
    m = (y >= line).astype(float)
    out.append(picture(sea * .86, m))
    rnd, crest = np.random.RandomState(6), np.zeros((VH, VW))
    for _ in range(90):
        q = rnd.randint(line + 1, VH)
        x, long = rnd.randint(0, VW), int(2 + (q - line) * .35 + rnd.randint(0, 3))
        crest[q, x:x + long] = .35 + .5 * rnd.rand()
    out += [wash('D3DBE6', crest * .7), wash('E2E8EE', (np.abs(y - line) < 1) * .75)]
    out += [_bell(new, 20, 14, 1.28, 0), _bell(new, 104, 8, 1.42, 0), _bell(new, 63, 16, 1.0, 13)]
    ring = new()
    for r in (17, 21, 25):
        ring.arc(59, 27, r, r * .92, -24, 14, .9).arc(59, 27, r, r * .92, 168, 206, .9)
    return stack(*out, flat(ring.mask, 'F2F6FA', .8))


def _flower(new, x, y, r, petals, colors, turn=0.0, center='4A1A34', look=(0, 0), mouth=False, tall=1.0):
    """A flower that looks at you."""
    out = []
    for i in range(petals):
        a = turn + 360 * i / petals
        px, py = around(x, y, r * .66, a)
        leaf = new().blob(turned([(0, -.62 * r * tall), (.34 * r, -.1 * r), (.26 * r, .4 * r), (0, .5 * r), (-.26 * r, .4 * r), (-.34 * r, -.1 * r)], px, py, a + 90))
        out.append(over(lit(leaf.mask, *colors, r=max(.8, r * .16))) if r > 4 else lit(leaf.mask, *colors))
    if mouth:
        return stack(*out, over(lit(new().dot(x, y, r * .47).mask, 'B4607F', 'FFC0D4', 'FFE8EE')), lips(new, x, y + r * .02, r * .34, r * .05, r * .15, BLOOD))
    ball = new().oval(x, y, r * .46, r * .4)
    a, b = x + look[0] * r * .12, y + look[1] * r * .12
    iris, pupil, shine = new().dot(a, b, r * .28), new().dot(a, b, r * .14), new().dot(a - r * .1, b - r * .1, max(.45, r * .07))
    whole = stack(lit(ball.mask, 'D8B8B0', 'FFF4EC', 'FFFFFF', r=1), inside(lit(iris.mask, center, colors[0], colors[1]), ball.mask), flat(pupil.mask, '16040E'), flat(shine.mask, WHITE))
    return stack(*out, over(whole) if r > 3 else flat(new().dot(x, y, r * .4).mask, '3A1026'))


@vision
def tin():
    """A garden where every flower turns to look at you. One of them knows your name and will not say from whom."""
    new, (u, v) = big, grid(VW, VH)
    y, x = np.mgrid[0:VH, 0:VW]
    sun = np.hypot((x - 64) / 1.25, y - 34)
    sky = bands(np.clip(sun / 66 + (soft_noise(VW, VH, 16, 3) - .5) * .12, 0, 1), ('FFF6E8', 'FFE0DC', 'FFC4CF', 'F3A2B8', 'D47C9E', 'A85A86'))
    disc = new().dot(64, 33, 9)
    hedge = lambda base, amp, seed: np.clip(y - (base - amp * (soft_noise(VW, VH, 9, seed)[3][None, :] + .5 * soft_noise(VW, VH, 4, seed + 1)[3][None, :])), 0, 1)
    back, mid = hedge(47, 9, 5), hedge(55, 10, 8)
    leafy = (np.random.RandomState(2).rand(VH, VW) > .72)
    out = [sky, glow(disc.mask, 5, 'FFFFFF', .8), flat(disc.mask, 'FFFFFF'), wash('7A6E86', back), wash('5C7A66', hedge(51, 7, 14)), wash('6E9072', hedge(51, 7, 14) * leafy * .7)]
    rnd = np.random.RandomState(8)
    kinds = (('A02A62', 'E0608C', 'FFA8C4', 'FFE6EE'), ('7A3A8A', 'B87AC8', 'E8B8F0', 'FFF0FF'), ('B0522A', 'F09068', 'FFC8A8', 'FFF2E4'), ('A8688A', 'EAC0D4', 'FFEAF2', 'FFFFFF'))
    small = sorted(((rnd.uniform(0, 128), rnd.uniform(48, 56)) for _ in range(34)), key=lambda p: p[1])
    for i, (a, b) in enumerate(small):
        out.append(_flower(new, a, b, 2.4 + (b - 48) * .12, 5, kinds[i % 4], i * 31))
    out += [wash('3E6A4C', mid), wash('5A8C60', mid * leafy * .75)]
    stems, mids = new(), [(9, 53, 6.0, 0), (27, 57, 6.6, 1), (46, 54, 5.6, 3), (83, 55, 6.0, 2), (100, 58, 6.4, 0), (119, 53, 6.2, 1)]
    for a, b, r, k in mids:
        stems.line([(a, b), (a + (64 - a) * .03, 82)], 1.5)
    out.append(over(lit(stems.mask, '1E4028', '3E7048', '6CA870')))
    for i, (a, b, r, k) in enumerate(mids):
        out.append(_flower(new, a, b, r, 6, kinds[k], i * 23, look=((64 - a) / 60, .4)))
    front = np.clip(y - (74 - 4 * soft_noise(VW, VH, 5, 20)[3][None, :]), 0, 1)
    tall = new().curve([(64, 48), (62, 64), (65, 84)], 2.4).curve([(18, 68), (17, 74), (18, 84)], 2.2).curve([(110, 69), (111, 75), (110, 84)], 2.2)
    leaves = new().blob([(63, 68), (54, 60), (48, 64), (55, 69)]).blob([(64, 72), (74, 63), (80, 68), (72, 74)])
    out += [over(lit(both(tall.mask, leaves.mask), '16331F', '2E5C3A', '5A9660', 'A4D49A')), _flower(new, 17, 66, 11, 7, kinds[2], 12, look=(.5, -.1)), _flower(new, 111, 67, 11, 7, kinds[1], 40, look=(-.5, -.1)),
            _flower(new, 64, 45, 14.5, 9, kinds[0], 10, mouth=True), wash('1E4028', front), wash('3E7048', front * leafy * .8)]
    dust = new()
    for _ in range(22):
        dust.dot(rnd.uniform(4, 124), rnd.uniform(4, 60), .5)
    return stack(*out, flat(hard(dust.mask, .3), 'FFF6E8', .9))


def _bolt_path(rnd, x, y, x1, y1, n=7, wild=4.0):
    pts = [(x, y)]
    for i in range(1, n):
        t = i / n
        pts.append((x + (x1 - x) * t + rnd.uniform(-wild, wild), y + (y1 - y) * t + rnd.uniform(-1, 1)))
    return pts + [(x1, y1)]


@vision
def bronze():
    """An empty throne above the storm. The thunder is only the sound of it being kept free."""
    new, (u, v) = big, grid(VW, VH)
    y, x = np.mgrid[0:VH, 0:VW]
    crown = np.hypot((x - 64) / 1.5, y - 26)
    beams = np.clip(np.cos(np.arctan2(y - 26, x - 64) * 18) * 2, 0, 1) * np.clip(1 - crown / 52, 0, 1) * .22
    sky = bands(np.clip(1.02 - crown / 58 + beams + (soft_noise(VW, VH, 14, 7) - .5) * .12, 0, 1), ('1C1222', '34202C', '5C3630', '8E5836', 'C48A46', 'F0C47A', 'FFECC0'))
    out = [sky]
    rnd = np.random.RandomState(16)

    def cloud_bank(base, size, seed, colors, count):
        """Heaps of cloud, each heap lit as one from the throne above."""
        r = np.random.RandomState(seed)
        layers = [wash(colors[0], np.clip(y - base - size * .5, 0, 1))]
        spots = sorted(((i + r.uniform(.1, .9)) * 140. / count - 6, r.uniform(-1, 1)) for i in range(count))
        r.shuffle(spots)
        for a, lift in sorted(spots, key=lambda q: q[1]):
            m = new()
            b, k = base + lift * size * .45 + abs(a - 64) * .04, size * r.uniform(.8, 1.15)
            for i in range(9):
                t = (i - 4) / 4.
                m.dot(a + t * k * 1.7, b + abs(t) ** 1.5 * k * .8 + r.uniform(-.2, .2) * k, k * (.62 - .28 * abs(t)) * r.uniform(.8, 1.2))
            m.poly([(a - k * 2, b + k * .9), (a + k * 2, b + k * .9), (a + k * 2.4, b + k * 3), (a - k * 2.4, b + k * 3)])
            shape = hard(m.mask)
            height = np.clip((y - (b - k * .9)) / (k * 1.9), 0, 1)
            soft = (soft_noise(VW, VH, 3, seed + int(a)) - .5) * .3
            gy, gx = np.gradient(blur(shape, k * .28))
            side = gy * 1.6 + gx * (.8 if a < 64 else -.8)
            layers.append(inside(bands(np.clip(.95 - height * .8 + side * k * .55 * (height < .75) + soft, 0, 1) * .98, colors), shape))
        return stack(*layers)
    out.append(cloud_bank(55, 8, 3, ('4A2C38', '6E4440', '9A6846', 'CC9656', 'F4CC88'), 9))
    b1 = new()
    b1.line(_bolt_path(rnd, 24, 50, 16, 74), 1.5).line(_bolt_path(rnd, 100, 48, 110, 76), 1.5).line(_bolt_path(rnd, 19, 62, 31, 74, 4, 2), 1.0).line(_bolt_path(rnd, 105, 62, 94, 74, 4, 2), 1.0)
    out += [glow(b1.mask, 3.4, 'FFD070', .95), flat(hard(b1.mask, .35), 'FFFBE0')]
    # the throne
    c = GATE['bronze']
    back = new().poly([(53, 47), (53, 17), (56, 12), (60, 10), (64, 4), (68, 10), (72, 12), (75, 17), (75, 47)])
    inner = new().poly([(56.5, 43), (56.5, 19), (59, 15.4), (64, 13), (69, 15.4), (71.5, 19), (71.5, 43)])
    knobs = new().dot(53.6, 14.4, 2.2).dot(74.4, 14.4, 2.2).dot(64, 3.6, 2.4)
    seat = new().poly([(49, 41), (79, 41), (81, 46), (47, 46)])
    arms = new().line([(50, 34), (50, 46)], 3.4).line([(78, 34), (78, 46)], 3.4).line([(48, 32.6), (52.6, 32.6)], 3.6).line([(75.4, 32.6), (80, 32.6)], 3.6)
    base = new().poly([(47, 46), (81, 46), (81, 54), (47, 54)])
    step1, step2 = new().poly([(42, 54), (86, 54), (86, 58), (42, 58)]), new().poly([(36, 58), (92, 58), (92, 63), (36, 63)])
    panel = new().poly([(51, 48), (77, 48), (77, 52), (51, 52)])
    sign = emblem(128, 'bronze', 16 * 64 / 128, 16 * 28 / 128, 16 * 15 / 128)[:80]
    out += [glow(back.mask, 5, 'FFE0A0', .8), over(rough(lit(back.mask, *c, r=2.2), 5, .1)), flat(inner.mask, '4E1A20'), flat(np.minimum(inner.mask, new().line([(57.4, 42), (57.4, 19.4), (59.6, 16.4), (64, 14.2)], 1).mask), '8A3230'),
            over(lit(hard(sign, .4), *GATE['gold'], r=1)), over(lit(step2.mask, *c, r=1.4)), over(lit(step1.mask, *c, r=1.4)), over(lit(base.mask, *c, r=1.6)), flat(panel.mask, c[0], .7), over(lit(seat.mask, '7E2A2C', 'B8463C', 'E88A6A', r=1.4)),
            over(lit(arms.mask, *c, r=1.3)), over(lit(knobs.mask, *GATE['gold']))]
    out.append(cloud_bank(71, 9, 9, ('2A1628', '442634', '6A3E3E', '98623F', 'CE9450'), 8))
    b2 = new().line(_bolt_path(rnd, 46, 66, 58, 82, 5, 3), 1.4).line(_bolt_path(rnd, 84, 66, 78, 82, 5, 3), 1.2)
    return stack(*out, glow(b2.mask, 2.6, 'FFD070', .9), flat(hard(b2.mask, .35), 'FFFBE0'))


def _letter(new, x, y, k, turn, seal='7CB8CC', paper=PAPER, address=False):
    at = lambda pts: turned(pts, x, y, turn, k)
    body = new().poly(at([(-6, -4), (6, -4), (6, 4), (-6, 4)]))
    lines = new()
    if address:
        for b, a0, a1 in ((-1.0, -4.0, 1.4), (.8, -3.2, 3.6), (2.5, -1.6, 2.2)):
            lines.line(at([(a0, b), (a1, b)]), .5 * k)
            for i, a in enumerate(np.arange(a0 + .4, a1, .95)):
                lines.line(at([(a, b), (a + .25, b - (1.0 if i % 3 else .55))]), .32 * k)
        stamp = new().poly(at([(3.2, -3.2), (5.2, -3.2), (5.2, -1.0), (3.2, -1.0)]))
        return over(lit(body.mask, *paper, r=1.4), flat(lines.mask, '3A2C6A'), flat(stamp.mask, 'C44C3A'))
    lines.line(at([(-6, -4), (0, 1), (6, -4)]), max(.6, .5 * k))
    if k < .5:
        return over(flat(hard(body.mask), 'FFFDF2'))
    return over(lit(body.mask, *paper, r=1.0), flat(lines.mask, paper[0], .8), flat(new().dot(*at([(0, .6)])[0], 1.3 * k).mask, seal))


@vision
def iron():
    """A post office without walls, and the letters sort themselves. One is addressed to you, in your own hand, from later."""
    new, (u, v) = big, grid(VW, VH)
    y, x = np.mgrid[0:VH, 0:VW]
    line = 42
    sky = bands(np.clip(v * VH / line + (soft_noise(VW, VH, 24, 9) - .5) * .5, 0, 1), ('3A86A4', '5EA8C2', '8CCADC', 'B8E2EC', 'DCF4F8', 'F4FDFF'))
    floor = bands(np.clip((y - line) / 38., 0, 1), ('E4F6FA', 'B4DCE8', '84BCD0', '5A98B2', '3E7894'))
    out = [sky, inside(floor, (y >= line).astype(float))]
    tiles = new()
    for i in range(-14, 15):
        tiles.line([(64 + i * 1.2, line), (64 + i * 15, 82)], .6)
    for d in (1.5, 3.6, 7, 12, 19, 28):
        tiles.line([(0, line + d), (128, line + d)], .6)
    out.append(wash('F4FDFF', tiles.mask * (y > line) * .5))
    # racks of pigeonholes, two rows of them that run to the horizon
    wood = ('274E5E', '4A8298', '86BED0', 'D4F2FA')
    for s in (-1, 1):
        for near, far in ((10.5, 14.5), (15.5, 20), (21.5, 27), (29, 36.5), (40, 53), (57, 82)):
            X = lambda d: 64 + s * d
            top, low = lambda d: line - d * .56, lambda d: line + d * .30
            q = new().poly([(X(near), top(near)), (X(far), top(far)), (X(far), low(far)), (X(near), low(near))])
            out.append(over(lit(hard(q.mask), *wood, r=1.6)) if far > 25 else flat(hard(q.mask), '7CB2C6'))
            cols, rows = 4, 5
            if far < 25:
                continue
            for i in range(cols):
                a, b = near + (far - near) * (i + .14) / cols, near + (far - near) * (i + .86) / cols
                for j in range(rows):
                    ya = lambda d, t: top(d) + (low(d) - top(d)) * t
                    t0, t1 = (j + .16) / rows, (j + .84) / rows
                    hole = new().poly([(X(a), ya(a, t0)), (X(b), ya(b, t0)), (X(b), ya(b, t1)), (X(a), ya(a, t1))])
                    out.append(flat(hard(hole.mask), '183642'))
                    if (i * 7 + j * 3 + int(near)) % 3:
                        t2 = (j + .5) / rows
                        out.append(flat(hard(new().poly([(X(a), ya(a, t2)), (X(b), ya(b, t2)), (X(b), ya(b, t1)), (X(a), ya(a, t1))]).mask), 'F4F0DC' if (i + j) % 2 else 'C8E4EC'))
    trail = new()
    ways = ([(38, 66), (34, 48), (44, 30), (64, 20), (86, 12), (104, 16)], [(94, 64), (92, 46), (82, 32), (62, 26), (42, 10), (22, 12)], [(66, 44), (60, 38), (66, 33), (76, 26), (70, 5)])
    out_letters = []
    for n, w in enumerate(ways):
        path = smooth(w, 14)
        trail.line(path, .7)
        for i in range(2 + n * 3, len(path) - 2, 12):
            a, b = path[i], path[i + 2]
            size = .5 + .5 * max(0, (a[1] - 26) / 40.) + .25 * max(0, (22 - a[1]) / 20.)
            out_letters.append(_letter(new, *a, size, math.degrees(math.atan2(b[1] - a[1], b[0] - a[0])) * .35 + (i % 5) * 7 - 14))
    out += [wash('FFFFFF', trail.mask * .55), *out_letters]
    mine = _letter(new, 64, 61, 2.3, -7, address=True, paper=('B09A70', 'E0CEA4', 'FFF6DC', 'FFFFFF'))
    return stack(*out, glow(alpha(mine), 4, 'FFF1C9', .9), mine)


def _soldier(new, x, base, k, way, colors, metal, spear=True, flag=False, turn=0.0):
    """One of them, from the front, 13 high at k 1, spear in the outer hand and shield in the inner."""
    legs = new().line([(x - 1.3 * k, base - 4 * k), (x - 1.6 * k, base)], 1.9 * k).line([(x + 1.3 * k, base - 4 * k), (x + 1.6 * k, base)], 1.9 * k)
    coat = new().poly([(x - 2.4 * k, base - 9 * k), (x + 2.4 * k, base - 9 * k), (x + 3.0 * k, base - 3 * k), (x - 3.0 * k, base - 3 * k)])
    arms = new().line([(x - way * 2.2 * k, base - 8.4 * k), (x - way * 4.2 * k, base - 6.6 * k)], 1.6 * k)
    helm = new().blob([(x - 1.9 * k, base - 9.4 * k), (x - 1.7 * k, base - 12 * k), (x, base - 13.4 * k), (x + 1.7 * k, base - 12 * k), (x + 1.9 * k, base - 9.4 * k)])
    slit = new().line([(x - 1.1 * k, base - 10.8 * k), (x + 1.1 * k, base - 10.8 * k)], .8 * k)
    pole_x = x - way * 4.4 * k
    pole = new().line([(pole_x, base + .5 * k), (pole_x, base - 19 * k)], .8 * k)
    tip = new().poly([(pole_x - 1.2 * k, base - 18.6 * k), (pole_x, base - 23 * k), (pole_x + 1.2 * k, base - 18.6 * k)])
    disc, boss = new().oval(x + way * 2.0 * k, base - 5.8 * k, 2.3 * k, 2.9 * k), new().dot(x + way * 2.0 * k, base - 5.8 * k, .8 * k)
    out = []
    if flag:
        f = [(pole_x, base - 23 * k), (pole_x + way * 4 * k, base - 24 * k), (pole_x + way * 9 * k, base - 22 * k), (pole_x + way * 7.4 * k, base - 19 * k), (pole_x + way * 8.8 * k, base - 16.4 * k), (pole_x + way * 4 * k, base - 17.6 * k), (pole_x, base - 16.4 * k)]
        out.append(over(lit(new().poly(f).mask, *BLOOD, r=1.2)))
    out += [over(lit(pole.mask, *WOOD)), over(lit(tip.mask, *metal))]
    out += [over(lit(both(legs.mask, coat.mask, arms.mask), *colors, r=1.1)), over(lit(helm.mask, *metal, r=1.0), flat(slit.mask, NIGHT)), over(lit(disc.mask, *metal, r=1.2), flat(boss.mask, 'C44C3A'))]
    return stack(*out)


@vision
def mixed():
    """Two armies stand in red rain and have forgotten which is which. They wait for somebody to say it."""
    new, (u, v) = big, grid(VW, VH)
    y, x = np.mgrid[0:VH, 0:VW]
    sky = bands(np.clip(v * 1.62 + (soft_noise(VW, VH, 20, 12) - .5) * .45 - np.abs(u - .5) * .55, 0, 1), ('1E060C', '3E0C12', '6A1618', '9C2C20', 'CC5430', 'F08A4C', 'FFC078'))
    out = [sky]

    def far_rank(base, gap, start, color, seed):
        """So far away that they are only shapes, mirrored left and right."""
        r, men = np.random.RandomState(seed), np.zeros((VH, VW))
        d, n = start, 0
        while d < 70:
            for s in (-1, 1):
                X, top = int(64 + s * d), base - 7 + (n * 7) % 3 // 2
                for X0, X1, y0, y1 in ((X - 1, X + 1, top, top + 2), (X - 2, X + 2, top + 2, 80), (X - s * 3, X - s * 3 + 1, top - 8, base), *(((min(X - s * 3, X + s * 3), max(X - s * 3, X + s * 3), top - 8, top - 4),) if n % 4 == 2 else ())):
                    men[max(0, y0):y1, max(0, X0):max(0, X1)] = 1
            d += gap + r.randint(0, 2)
            n += 1
        return wash(color, men)
    out += [far_rank(50, 5, 8, 'B4512E', 1), far_rank(56, 6, 11, '7E2C20', 2)]
    ground = np.clip(y - 58, 0, 1)
    out.append(inside(bands(np.clip((y - 58) / 22. * .8 + np.abs(u - .5) * .5, 0, 1), ('8A3424', '6A221C', '4A1418', '300C12')), ground))
    puddle = new().oval(64, 70, 17, 3.2).oval(32, 77, 15, 1.7).oval(98, 76.6, 13, 1.7)
    m = hard(puddle.mask)
    out += [wash('F08A4C', m), wash('FFC078', m * (y % 3 == 0)), wash('2A0A10', np.clip(alpha(edge(m, WHITE)) - m, 0, 1) * .6)]
    dark, iron_ = ('1A060C', '3A1016', '6E2420', 'B4523A'), ('3A2A34', '6E5058', 'B08A84', 'F4D4C0')
    for d, base, k, flag in ((57, 65, 1.05, False), (22, 65, 1.05, False), (40, 64, 1.3, True)):
        for s in (-1, 1):
            out.append(_soldier(new, 64 + s * d, base, k, -s, dark, iron_, flag=flag))
    for d, base, k in ((32, 76, 1.55), (52, 78, 1.6)):
        for s in (-1, 1):
            out.append(_soldier(new, 64 + s * d, base, k, -s, ('22080E', '4E161A', '8E3228', 'D8704C'), ('46343E', '826068', 'C8A49A', 'FFE6D2')))
    rnd, rain, splash = np.random.RandomState(5), new(), new()
    for _ in range(105):
        a, b = rnd.uniform(-4, 132), rnd.uniform(-6, 72)
        rain.line([(a, b), (a - 1.4, b + rnd.uniform(4, 7))], .5)
    for _ in range(22):
        a, b = rnd.uniform(2, 126), rnd.uniform(62, 79)
        splash.line([(a - 1.2, b), (a + 1.2, b)], .6)
    return stack(*out, wash('FF7050', hard(rain.mask, .3) * .5), wash('FFC8A0', splash.mask * .8))


@vision
def silver():
    """A house with every lamp out and someone awake in each room. They are all dreaming the same thing. It is you, asleep."""
    new, (u, v) = big, grid(VW, VH)
    y, x = np.mgrid[0:VH, 0:VW]
    near = np.hypot((x - 88) / 1.2, y - 22)
    sky = bands(np.clip(1 - near / 84 + (soft_noise(VW, VH, 18, 2) - .5) * .16, 0, 1), ('080C22', '0E1534', '18234E', '26366E', '3E5492', '6A84BC'))
    rnd, stars_ = np.random.RandomState(31), np.zeros((VH, VW))
    for _ in range(80):
        stars_[rnd.randint(0, 50), rnd.randint(0, VW)] = rnd.uniform(.3, 1)
    moon = new().dot(88, 22, 13)
    craters = new().dot(83, 18, 2.4).dot(92, 26, 3.0).dot(91, 15, 1.6).dot(84, 28, 1.5)
    hill = np.clip(y - (66 - 7 * np.exp(-((x - 56) / 44.) ** 2)), 0, 1)
    wall = ('0A0E20', '18203C', '2C3860', '5A6C9E')
    main = new().poly([(30, 68), (30, 34), (78, 34), (78, 68)])
    wing_ = new().poly([(78, 68), (78, 44), (100, 44), (100, 68)])
    tower = new().poly([(20, 68), (20, 26), (34, 26), (34, 68)])
    roofs = [new().poly([(26, 35), (40, 16), (70, 16), (82, 35)]), new().poly([(76, 45), (82, 35), (98, 35), (104, 45)]), new().poly([(17, 27), (27, 6), (37, 27)])]
    gable = new().poly([(46, 35), (54, 21), (62, 35)])
    stacks = new().poly([(66, 18), (66, 10), (71, 10), (71, 18)]).poly([(90, 36), (90, 29), (94, 29), (94, 36)])
    out = [sky, wash('DCE6F5', stars_), glow(moon.mask, 6, 'C8D8F8', .7), lit(moon.mask, 'A8B8DC', 'DCE6F5', 'FFFFFF', r=3), flat(craters.mask, 'B4C4E4', .8), wash('0C1226', hill), wash('1E2A4C', hill * (np.random.RandomState(3).rand(VH, VW) > .8)),
           over(lit(stacks.mask, *wall)), over(rough(lit(both(main.mask, wing_.mask, tower.mask), *wall, r=1.6), 6, .12))]
    for r in roofs:
        m = hard(r.mask)
        out.append(over(lit(m, '06081A', '121A36', '26325A', '6E82B4', r=1.6), wash('06081A', m * (y % 3 == 0) * .55)))
    out.append(over(lit(gable.mask, *wall, r=1.4)))
    windows = [(38, 41), (48, 41), (60, 41), (70, 41), (38, 54), (70, 54), (54, 29), (27, 33), (27, 44), (27, 56), (84, 50), (93, 50), (84, 60), (93, 60)]
    frames, glass, eyes, lids = new(), new(), new(), np.zeros((VH, VW))
    for i, (a, b) in enumerate(windows):
        small = b == 29
        w, h = (2.2, 2.6) if small else (3.0, 3.6)
        frames.poly([(a - w - .9, b - h - .9), (a + w + .9, b - h - .9), (a + w + .9, b + h + .9), (a - w - .9, b + h + .9)])
        glass.poly([(a - w, b - h), (a + w, b - h), (a + w, b + h), (a - w, b + h)])
        dy = (0, 1, 0, -1)[i % 4]
        for s in (-1, 1):
            px, py = int(a + s * (1.2 if small else 1.7) - .5), int(b + dy)
            lids[py, px] = 1
            if not small:
                lids[py, px + (1 if s < 0 else 0)] = max(lids[py, px], .8)
    door = new().poly([(50, 68), (50, 54), (52, 51), (54.5, 51), (56.5, 54), (56.5, 68)])
    out += [flat(hard(frames.mask), '4A5A8C'), flat(hard(glass.mask), '03040C'), over(flat(hard(door.mask), '0E1430')), flat(hard(new().dot(55, 61, .6).mask, .3), 'DCE6F5'), glow(lids, 1.6, 'BFD4FF', .75), wash('FFFFFF', lids)]
    path = new().poly([(50, 68), (57, 68), (72, 80), (44, 80)])
    lamp = new().line([(110, 74), (110, 50)], 1.2).line([(107.6, 50), (112.4, 50)], 1.0).poly([(107.6, 49), (112.4, 49), (111.4, 44), (108.6, 44)]).line([(107, 43.4), (113, 43.4)], 1.0)
    pane = new().poly([(108.8, 48.2), (111.2, 48.2), (110.8, 45), (109.2, 45)])
    tree = new().line([(10, 74), (9, 56), (11, 46)], 2.2).line([(9.4, 58), (3, 48), (1, 38)], 1.2).line([(10, 52), (16, 42), (15, 34)], 1.2).line([(11, 47), (8, 38), (10, 30)], 1.1).line([(4, 49.6), (0, 47)], .8).line([(14, 45), (19, 41)], .8).line([(9, 40), (5, 34)], .8)
    return stack(*out, wash('2A3862', path.mask * (y > 67)), over(lit(lamp.mask, '0A0E20', '26325A', '5A6C9E')), flat(pane.mask, '05070F'), over(flat(tree.mask, '2A3862')))


@vision
def gold():
    """A sun that rises every time someone thinks of it. It has not gone down for a very long time."""
    new, (u, v) = big, grid(VW, VH)
    y, x = np.mgrid[0:VH, 0:VW]
    line = 57
    far = np.hypot((x - 64) / 1.15, y - 26)
    rays = np.clip(np.cos(np.arctan2(y - 26, x - 64) * 22) * 1.6, 0, 1) * np.clip(1 - far / 80, 0, 1) * .16
    sky = bands(np.clip(1 - far / 74 + rays, 0, 1), ('A8481E', 'D0702A', 'EC9A38', 'F8BE50', 'FDDC82', 'FFF2BC', 'FFFFF0'))
    out = [sky]
    for i in range(6, 0, -1):                                                            # every time it has come up
        a = i / 6.
        for s in (-1, 1):
            X, Y = 64 + s * (9 + 50 * a), 26 + 34 * a ** 1.5
            m = new().dot(X, Y, 11.5 - 3.5 * a).mask * (y < line)
            ring = new().oval(X, Y, 11.5 - 3.5 * a, width=1.0).mask * (y < line)
            out += [flat(m, 'FFF6C8', .46 - .30 * a), flat(ring, 'FFFFF0', .95 - .45 * a)]
    sun = new().dot(64, 26, 13)
    out += [glow(sun.mask, 7, 'FFFFFF', .95), flat(sun.mask, 'FFFFFF')]
    hills = np.clip(y - (line - 5 * np.abs(np.sin(x * .045 + .6)) - 2 * np.sin(x * .13)), 0, 1) * (y < line + 1)
    out += [wash('D88A3A', hills), wash('F6B84E', hills * (np.random.RandomState(2).rand(VH, VW) > .75))]
    field = np.clip(y - line, 0, 1)
    t = np.clip((y - line) / 23., 0, 1)
    out.append(inside(bands(np.clip(t + np.abs(u - .5) * .6 + (soft_noise(VW, VH, 5, 6) - .5) * .3, 0, 1), ('FFE88E', 'F8C850', 'DC9A30', 'A86420', '6E3A14')), field))
    rnd = np.random.RandomState(9)
    ears, stalks = new(), new()
    for _ in range(150):
        b = line + 3 + 24 * rnd.rand() ** .8
        a, k = rnd.uniform(0, 128), .4 + (b - line) / 20.
        if abs(a - 64) < 5 + (b - line) * .5 and b < 80:
            continue
        lean = (a - 64) * .02
        stalks.line([(a, b + 4 * k), (a + lean, b)], .5 + .2 * k)
        ears.line([(a + lean, b), (a + lean * 1.6, b - 2.4 * k)], .7 + .45 * k)
    out += [flat(stalks.mask, '8A5018'), lit(ears.mask, 'B06A1C', 'F0B840', 'FFF0A8')]
    way = new().poly([(63, line), (65, line), (74, 80), (54, 80)])
    who = new().dot(64, 49.4, 2.6).line([(64, 51), (64, 53)], 1.8).poly([(60.2, 53.4), (67.8, 53.4), (68.8, 64.6), (59.2, 64.6)]).line([(62.4, 64), (62.2, 70.4)], 2.2).line([(65.6, 64), (65.8, 70.4)], 2.2)
    who.line([(61, 54.6), (58.8, 59), (59.4, 62.6)], 1.8).line([(67, 54.6), (69.2, 59), (68.6, 62.6)], 1.8)
    folds = new().line([(64, 56), (64, 64)], .8).line([(60.4, 56.4), (60, 62)], .7).line([(67.6, 56.4), (68, 62)], .7)
    shade = new().poly([(60.6, 70), (67.4, 70), (74, 80), (54, 80)])
    return stack(*out, wash('FFF2BC', way.mask), wash('7A3E14', shade.mask * .75), over(lit(who.mask, '2A1008', '5A2A10', '94501F', 'FFD88A', r=1.1), flat(folds.mask, '2A1008', .8)))


@vision
def formless():
    """There is no door. There is only the place where one would be, and it is open. Something on the other side stops talking."""
    new, (u, v) = big, grid(VW, VH)
    y, x = np.mgrid[0:VH, 0:VW]
    line = 55
    light = np.hypot((x - 64) / 1.7, y - 40)
    air = bands(np.clip(light / 62 + (soft_noise(VW, VH, 26, 5) - .5) * .18, 0, 1), ('F4F0FF', 'DCD4F4', 'B8AEDC', '8E84BC', '665C98', '463E74', '2E2856'))
    out = [air]
    t = np.clip((y - line) / 25., 0, 1)
    ground = bands(np.clip(.25 + t * .3 + np.abs(u - .5) * 1.1, 0, 1), ('E8E2FA', 'B4A9DA', '7E72B0', '544A86', '342C62', '221C46'))
    out.append(inside(ground, (y >= line).astype(float)))
    joints = new()
    for i in range(-16, 17):
        joints.line([(64 + i * 3.2, line), (64 + i * 14, 82)], .6)
    for d in (1.6, 4, 7.6, 12.6, 19):
        joints.line([(0, line + d), (128, line + d)], .6)
    out.append(wash('2E2856', joints.mask * (y > line) * .45))
    # the place: no frame, only where the world leaves off
    pts = _arch(47, 81, 9, 26, 62)
    m = hard(new().poly(pts).mask)
    r = np.hypot((x - 64) / 17., (y - 36) / 27.)
    void = picture(ramp(np.clip(r * .95 + (soft_noise(VW, VH, 7, 8) - .5) * .5, 0, 1), '3E2A8E', '22165C', '100A2E', '04030A'), m)
    rnd, sky = np.random.RandomState(44), np.zeros((VH, VW))
    for _ in range(90):
        sky[rnd.randint(9, 62), rnd.randint(47, 81)] = rnd.uniform(.3, 1)
    crosses = new()
    for a, b in ((53, 20), (75, 28), (56, 51), (73, 54)):
        crosses.line([(a - 1.6, b), (a + 1.6, b)], .8).line([(a, b - 1.6), (a, b + 1.6)], .8)
    away = np.clip(1 - np.hypot((x - 64) / 15., (y - 38) / 8.), 0, 1)
    mouth = lips(new, 64, 38, 10.4, .3, 3.1, ('140C38', '3A2A84', '6A54B8', 'B4A0F0'), hole='020106', line=False)
    shade = np.clip(1 - np.abs(x - 64) / (18 + np.maximum(0, y - 62) * .9), 0, 1) * (y >= 62)
    path = new()
    for i, (b, w) in enumerate(((78, 7.0), (72.6, 5.6), (68, 4.6), (64.6, 3.8))):
        path.oval(64 + (-1) ** i * 1.2, b, w, w * .24)
    motes = new()
    for i in range(16):
        a = rnd.uniform(0, 1)
        motes.dot(*around(64, 38, 24 + 20 * a, rnd.uniform(0, 360)), .6)
    return stack(*out, wash('1A1440', shade * .75), void, wash('DCD6FF', sky * m), flat(crosses.mask, 'FFF1C9'), wash('6A54D0', away * .45), mouth, flat(path.mask, 'EDE8FF', .9),
                 wash('241A56', hard(motes.mask, .3) * .8))


# ------------------------------------------------------------------ the ground of the ladder screen, 256 x 256

def ladder():
    """A night sky with clouds of stars, and far away in the middle a ladder of light. The screen (LadderScreen) stretches it to
    about 560 x 316 and writes on it, so nothing here is bright, and a star is one pixel wide and two high."""
    n = 256
    u, v = grid(n)
    y, x = np.mgrid[0:n, 0:n]
    way = np.exp(-(((u - .5 + .16 * np.sin(v * 3.4 + .5)) / .17) ** 2))                    # the clouds stand up like smoke
    puffs = soft_noise(n, n, 34, 5) * .5 + soft_noise(n, n, 15, 6) * .3 + soft_noise(n, n, 7, 7) * .2
    veil = np.clip((puffs - .36) * 2.0, 0, 1) * (.25 + .75 * way)
    left = np.exp(-(((u - .10) / .15) ** 2)) * (.35 + .65 * (1 - v))                        # the light of the screen's own ladder
    rise = np.clip(.15 + .85 * np.minimum(1, (1 - v) * 1.5), 0, 1)
    shaft = np.exp(-(((x - 128) / (11. + 22 * v)) ** 2)) * rise + np.exp(-((np.hypot(x - 128, (y + 6) * .8) / 40.) ** 2))      # what falls from the top of it
    t = np.clip(.12 + .08 * (1 - v) + .62 * veil + .16 * left + .24 * shaft, 0, 1)
    sky = bands(t, ('07060F', '0B0918', '100D24', '161232', '1E1842', '282054', '342A68', '43367E'), 16)
    rose = wash('6A3A7A', np.clip((soft_noise(n, n, 40, 12) - .55) * 2.4, 0, 1) * veil * .28)
    rnd = np.random.RandomState(17)
    dust, bright = np.zeros((n, n)), np.zeros((n, n))
    for _ in range(2600):
        a, b = rnd.randint(0, n), rnd.randint(0, n - 1)
        if rnd.rand() < .10 + veil[b, a] * 1.3:
            dust[b:b + 2, a] = rnd.uniform(.10, .42)
    for _ in range(70):
        a, b = rnd.randint(2, n - 2), rnd.randint(2, n - 3)
        bright[b:b + 2, a] = rnd.uniform(.4, .75)
    cross = Ink(n, units=(n, n), big=4)
    for a, b in ((30, 22), (214, 40), (176, 14), (238, 150), (198, 208), (152, 96), (60, 232), (104, 60)):
        cross.line([(a - 1, b), (a + 1, b)], .9).line([(a, b - 2), (a, b + 2)], .8)
    far = Ink(n, units=(n, n), big=4)
    half = lambda Y: 1.6 + 10.5 * ((Y + 12) / 268.) ** 1.15
    for s in (-1, 1):
        far.line([(128 + s * half(Y), Y) for Y in range(4, 262, 6)], lambda q: .55 + .75 * q)
    Y, step = 258., 17.5
    while Y > 8:
        far.line([(128 - half(Y), Y), (128 + half(Y), Y)], .7 + .7 * Y / 256.)
        Y -= step
        step = max(4.2, step * .925)
    edge_ = np.clip(np.hypot((u - .5) * 1.5, (v - .5) * 1.5) - .72, 0, 1)
    return stack(sky, rose, wash('CDBBFF', dust), wash('F4EEFF', bright), wash('E8DEFF', cross.mask * .55), wash('FFE6B4', far.mask * (.26 * rise + .05)), wash('05040B', edge_ * .8))


# ------------------------------------------------------------------ sigils of the Great Old Ones, 64 x 64

SIGIL = {}


def sigil(ground, *colors):
    """ground: the colour behind it; colors: its rim."""
    def add(fn):
        def draw():
            u, v = grid(N)
            r = np.hypot(u - .5, v - .5) * 2
            disc = ink().dot(32, 32, 29).mask
            rim, thin = ink().oval(32, 32, 29.4, width=2.0), ink().oval(32, 32, 26.4, width=.7)
            deep = bands(np.clip(r * 1.02 + (soft_noise(N, N, 9, 4) - .5) * .22, 0, 1), (*ground, '0A0814', '060510'))
            marks = ink()
            for i in range(16):
                a = i * 22.5 - 90 + 11.25
                marks.line([around(32, 32, 27.0, a), around(32, 32, 28.4, a)], .8)
            return stack(under(both(rim.mask, disc)), inside(deep, disc), flat(thin.mask, colors[1], .7), flat(marks.mask, colors[2], .7), lit(rim.mask, *colors, r=1.0), *fn(ink))
        SIGIL[fn.__name__] = draw
        return fn
    return add


@sigil(('4A5470', '262C44'), '5A6480', 'A0AEC8', 'E4ECF8', 'FFFFFF')
def circle(new):
    """Circle of Inevitability: a silver serpent that has always been biting its own tail."""
    c = ('3E4866', '8C9ABC', 'DCE4F2', 'FFFFFF')
    path = [around(32, 33, 15.4, a) for a in range(-62, 262, 4)]
    body = new().line(path, lambda t: 2.0 + 6.2 * min(1, t * 1.5) ** .8)
    scales = new()
    for i, a in enumerate(range(-20, 240, 12)):
        scales.arc(*around(32, 33, 15.4 + (1.3 if i % 2 else -1.3), a), 1.7, 1.7, a - 20, a + 160, .7)
    head = new().blob([(24.0, 14.6), (29, 12.6), (35, 13.4), (41.6, 17.2), (42.2, 19.6), (35, 22.4), (28, 22.6), (23.6, 20.0)])
    jaw = new().line([(33, 19.2), (41.6, 19.0)], .9)
    eye_ = new().dot(32.6, 16.4, 1.25)
    inner = new().curve([(26, 33), (28.6, 29.4), (32, 33), (35.4, 36.6), (38, 33), (35.4, 29.4), (32, 33), (28.6, 36.6), (26, 33)], 1.7)
    return [glow(body.mask, 3, 'A8B8E0', .5), over(lit(body.mask, *c, r=1.8), inside(flat(scales.mask, '6E7CA4', .8), body.mask)), over(lit(head.mask, *c, r=1.8), flat(jaw.mask, '1A1E34'), flat(eye_.mask, 'E04A5A')), over(lit(inner.mask, *GATE['gold']))]


@sigil(('6A1428', '34091A'), '5A1020', 'A82A40', 'E8687A', 'FFD0D0')
def depravity(new):
    """Mother Goddess of Depravity: a red moon in which everything is sprouting."""
    c = ('5A0A18', 'A01E30', 'DE4A50', 'FFA898')
    moon = new().dot(32, 32, 16.5)
    spiral = new().curve([(32, 47), (24.6, 43), (22.4, 33), (28, 24.6), (37, 25), (41, 32), (37, 38.4), (31, 37), (30, 32), (33.4, 30)], lambda t: 3.6 - 1.6 * t)
    buds, vines = new(), new()
    for a, long in ((-90, 8), (-48, 7), (-132, 7), (-8, 7), (188, 7), (32, 7), (148, 7)):
        x, y = around(32, 32, 15.5, a)
        X, Y = around(32, 32, 15.5 + long, a + 12)
        vines.curve([(x, y), around(32, 32, 15.5 + long * .5, a - 3), (X, Y)], 1.5)
        buds.blob(turned([(0, -3.0), (1.9, -.2), (0, 2.2), (-1.9, -.2)], X, Y, a + 102))
    return [glow(moon.mask, 5, 'E04A5A', .7), over(lit(vines.mask, '3A5A2A', '6A9A4A', 'B0D888')), over(lit(moon.mask, *c, r=3)), over(lit(buds.mask, 'B04A70', 'F088A8', 'FFE0E8')), over(lit(spiral.mask, 'E08A80', 'FFC8B8', 'FFF4E8'))]


@sigil(('6A2A5E', '341030'), '5E1E54', 'A84694', 'E88AD0', 'FFDCF4')
def desire(new):
    """Mother Tree of Desire: a black tree, and what hangs on it are hearts."""
    c = ('14060F', '3A1430', '743060', 'C878AC')
    trunk = new().poly([(28.6, 50), (29.8, 36), (28, 27), (36, 27), (34.2, 36), (35.4, 50)])
    limbs_ = new()
    for s in (-1, 1):
        limbs_.curve([(32, 32), (32 + s * 7, 25), (32 + s * 15, 24), (32 + s * 18.4, 29)], lambda t: 4.4 - 3.2 * t).curve([(32, 28), (32 + s * 5, 19), (32 + s * 11.6, 14.6), (32 + s * 15, 17.4)], lambda t: 3.8 - 2.8 * t)
        limbs_.curve([(32, 47), (32 + s * 6, 50.6), (32 + s * 13, 49), (32 + s * 17, 45)], lambda t: 3.8 - 2.9 * t).curve([(32, 48), (32 + s * 4, 54), (32 + s * 9, 55)], lambda t: 3.2 - 2.4 * t)
    limbs_.curve([(32, 28), (31.4, 18), (33, 10.6)], lambda t: 3.8 - 2.8 * t)
    strings, hearts = new(), []
    for x, y0, y, k in ((13.4, 28, 36, .5), (50.6, 28, 36, .5), (22.4, 24.6, 35, .56), (41.6, 24.6, 35, .56), (17.2, 16.6, 22, .34), (46.8, 16.6, 22, .34)):
        strings.line([(x, y0), (x, y - 3)], .8)
        hearts.append(over(lit(new().blob([(x + a * k, y + b * k) for a, b in ((0, -3.4), (2, -5.4), (5, -5.2), (6.4, -2.4), (5, 1.2), (0, 6), (-5, 1.2), (-6.4, -2.4), (-5, -5.2), (-2, -5.4))]).mask, 'B01E50', 'F05A88', 'FFC0D4', 'FFFFFF', r=1.0)))
    eye_ = new().oval(32, 38, 1.4, 2.4)
    m = both(trunk.mask, limbs_.mask)
    return [glow(m, 4, 'E060B8', .85), over(lit(m, *c, r=1.4), flat(eye_.mask, 'FFB0DC')), flat(strings.mask, 'FFC0D4', .8), *hearts]


@sigil(('565C68', '2C303A'), '4A4E58', '868C98', 'C4CAD2', 'F6F8FA')
def mist(new):
    """Uncertain Mist: there is an eye in it. Or there were three."""
    puffs = []
    for i, (r, a0, w) in enumerate(((20.5, 200, 6.5), (15.4, 20, 7.0), (10.2, 190, 6.0))):
        m = new().line([around(32, 32, r - q / 36., a0 + q) for q in range(0, 250, 6)], lambda t, w=w: .8 + w * SIN(math.pi * min(1, t * .9 + .06)) ** .8)
        puffs.append(over(lit(m.mask, '5A606C', '8E94A0', 'C8CDD6', 'FFFFFF', r=2)))
    wisps = new()
    for x, y, w in ((14.6, 21, 8), (41, 50.6, 9), (43, 13.4, 6)):
        wisps.curve([(x - w * .6, y + 1), (x - w * .1, y - 1), (x + w * .3, y + .6), (x + w * .7, y - .8)], lambda t: .5 + 1.7 * SIN(math.pi * t))
    return [flat(wisps.mask, '8E94A0', .8), *puffs, eye(new, 32, 32, 9.4, 5.8, ('3A3E48', '6A707C', 'A8B0BC', 'FFFFFF'), ('A8AEB8', 'DCE0E6', 'FFFFFF', 'FFFFFF'))]


@sigil(('5E1A12', '2C0A08'), '4A1A10', '8E3A22', 'D07A4A', 'FFD8A8')
def hunger(new):
    """Primordial Hunger: a throat, and rings of teeth all the way down."""
    out = [over(lit(new().dot(32, 32, 24).mask, '4A0E14', '8E2A2A', 'CC5A4A', 'F8A888', r=3))]
    for R, r, count, long, half, tone, turn in ((22.5, 17.4, 18, 7.6, 8.4, '6A1418', 0), (15.6, 11.4, 14, 5.8, 10.5, '3E0A10', 13), (9.8, 6.8, 10, 4.2, 14, '1E0408', 0)):
        out.append(flat(new().dot(32, 32, R - 2.4).mask, tone))
        for i in range(count):
            a = turn + 360 * i / count
            tooth = new().poly([around(32, 32, R, a - half), around(32, 32, R, a + half), around(32, 32, R - long, a)])
            out.append(over(lit(tooth.mask, 'A8906A', 'E4D4AC', 'FFF8E4', 'FFFFFF', r=1.0)))
    core = new().dot(32, 32, 3.4)
    return [*out, flat(core.mask, '050102'), glow(new().dot(32, 32, 1.2).mask, 2, 'FF6A3A', .9)]


@sigil(('5A3A9A', '1E1450'), '7A4A10', 'D08A24', 'FFD060', 'FFFBE0')
def supernova(new):
    """Supernova Dominator: a star at the moment it goes off."""
    shell = new().oval(32, 32, 19.6, width=1.5)
    gaps = new()
    for a in range(10, 370, 45):
        gaps.dot(*around(32, 32, 19.6, a), 2.6)
    shards = new()
    for i, a in enumerate(range(10, 370, 45)):
        shards.poly([around(32, 32, 21.4, a - 4), around(32, 32, 25, a), around(32, 32, 21.4, a + 5), around(32, 32, 18.6, a)])
    long_, short = new(), new()
    for i in range(8):
        a = i * 45 - 90
        far = 24.5 if i % 2 == 0 else 17
        long_.poly([around(32, 32, far, a), around(32, 32, 6.6, a + 22), around(32, 32, 6.6, a - 22)])
        short.poly([around(32, 32, 13.4, a + 22.5), around(32, 32, 6, a + 40), around(32, 32, 6, a + 5)])
    core = new().dot(32, 32, 6.4)
    return [glow(core.mask, 9, 'FF8A3A', .9), over(lit(shell.mask * (1 - hard(gaps.mask)), '7A3AC0', 'C07AF0', 'F4D0FF')), over(lit(shards.mask, 'B0501A', 'FFA040', 'FFE8A0')), over(lit(short.mask, 'C8501A', 'FF9A3A', 'FFD890')),
            over(lit(long_.mask, 'E08A20', 'FFD050', 'FFF8D0', 'FFFFFF', r=1.4)), glow(core.mask, 3, 'FFFFFF', .95), flat(core.mask, 'FFFFFF')]


@sigil(('4A4E1E', '20240E'), '3A3C14', '6E7228', 'AEB44E', 'EEF2A0')
def decay(new):
    """Monarch of Decay: a crown, and what the years have made of it."""
    c = ('3E2610', '7A5424', 'B88C3E', 'ECD088')
    crown = new().poly([(13, 45), (11, 20), (20.4, 30), (24, 15), (31, 28), (37, 12), (41.6, 29), (50, 22.6), (48.6, 34), (51, 45)])
    crown.cut(new().poly([(39.4, 10), (47, 8), (44, 24), (40.8, 22), (42, 17)]))
    band = new().poly([(12.6, 43), (51.4, 43), (50, 51), (14, 51)])
    holes = new().blob([(19, 36), (23, 34), (25, 38), (21.4, 41)]).blob([(43, 45), (47, 44), (48, 48), (44, 49)]).dot(34, 38, 1.7).dot(16.4, 32, 1.3)
    slime = new().blob([(24, 43), (30, 41.6), (38, 42), (44, 43.4), (40, 46), (24, 46)])
    for x, y, w in ((26, 54, 2.6), (32, 57.4, 3.0), (38.4, 53, 2.4)):
        slime.line([(x, 44), (x, y)], w).dot(x, y, w * .72)
    caps, stems = new(), new()
    for x, y, k, a in ((20.4, 28, 1.0, -14), (32, 27, 1.25, 4), (47, 24, .85, 18)):
        stems.line([(x, y), turned([(0, -4)], x, y, a, k)[0]], 1.8 * k)
        caps.blob(turned([(-4.4, -3.4), (-2.6, -6.6), (0, -7.6), (2.6, -6.6), (4.4, -3.4), (0, -3.0)], x, y, a, k))
    flakes = new().poly([(52, 16), (55, 14), (55.4, 18)]).dot(47, 13, 1.1).dot(51.6, 26.6, .9).dot(44.6, 9.6, .8)
    return [glow(crown.mask, 4, 'AEB44E', .45), over(rough(lit(crown.mask, *c, r=1.8), 4, .3, 3), flat(np.minimum(holes.mask, both(crown.mask, band.mask)), '0C0A04')), over(rough(lit(band.mask, *c, r=1.4), 6, .3, 3), flat(np.minimum(holes.mask, band.mask), '0C0A04')),
            over(lit(slime.mask, '46520F', '86921F', 'C4CE4A', 'F4FAA8', r=1.2)), over(lit(stems.mask, 'A09478', 'DCD2B4', 'FFFFF0')), over(lit(caps.mask, '5A2A3A', '9A5264', 'D89AA0', 'FFE4DC', r=1.2)), lit(flakes.mask, *c)]


@sigil(('1E4A6A', '0E2036'), '1E5A72', '4AA0BC', 'A0E4F4', 'FFFFFF')
def overseer(new):
    """High-Dimensional Overseer: a box inside a box that is the same box, and it looks out."""
    big_, small = [], []
    for x, y in ((-1, -1), (1, -1), (1, 1), (-1, 1)):
        big_.append(((32 + x * 15 - 3.6, 32 + y * 15 + 3.6), (32 + x * 15 + 3.6, 32 + y * 15 - 3.6)))
        small.append(((32 + x * 7.6 - 1.8, 32 + y * 7.6 + 1.8), (32 + x * 7.6 + 1.8, 32 + y * 7.6 - 1.8)))
    back, front, ties, inner = new(), new(), new(), new()
    for i in range(4):
        j = (i + 1) % 4
        back.line([big_[i][1], big_[j][1]], 1.3)
        front.line([big_[i][0], big_[j][0]], 2.2)
        back.line([big_[i][0], big_[i][1]], 1.3)
        inner.line([small[i][0], small[j][0]], 1.6)
        ties.line([big_[i][0], small[i][0]], 1.0).line([big_[i][1], small[i][1]], .8)
    c = ('1E5A72', '4AA0BC', 'A0E4F4', 'FFFFFF')
    nodes = new()
    for i in range(4):
        nodes.dot(*big_[i][0], 2.1).dot(*big_[i][1], 1.6)
    return [glow(front.mask, 4, '4AC0E8', .7), over(lit(back.mask, '123A50', '2E7490', '5AACC4')), over(lit(ties.mask, '1E5A72', '4AA0BC', '8ED4E8')), over(lit(front.mask, *c)), flat(new().poly([p[0] for p in small]).mask, '071420'), over(lit(inner.mask, *c)), over(lit(nodes.mask, *c)),
            eye(new, 30.4, 33.6, 8.4, 5.0, ('6A3A08', 'C88A20', 'FFD860', 'FFFFFF'), ('90B8C8', 'E0F4FA', 'FFFFFF', 'FFFFFF'))]


@sigil(('5A4A1A', '241C0C'), '7A5A18', 'C8A040', 'F4DC90', 'FFFFF0')
def fate(new):
    """Goddess of Fate: a wheel, and the thread that runs off it."""
    c = GATE['gold']
    rim, spokes, hub, pegs = new().oval(32, 31, 16.4, width=3.6), new(), new().dot(32, 31, 4.4), new()
    for i in range(8):
        a = i * 45 + 22.5
        spokes.line([around(32, 31, 4, a), around(32, 31, 15.4, a)], 2.0)
        pegs.line([around(32, 31, 17.6, a), around(32, 31, 22, a)], 2.2).dot(*around(32, 31, 22.4, a), 1.7)
    dark = np.clip((np.mgrid[0:N, 0:N][1] - 31.5) * 2, 0, 1)
    thread = new().curve([(10.4, 21), (18, 17.4), (30, 21), (40, 28), (45, 37), (40, 45), (31, 46), (26, 51), (33, 56.4)], 1.7)
    bead = new().dot(33.6, 55.4, 2.5)
    m = both(rim.mask, spokes.mask, pegs.mask)
    silver_ = ('3A4468', '7484AC', 'C0CCE4', 'FFFFFF')
    a, b = lit(m, *c, r=1.4), lit(m, *silver_, r=1.4)
    return [glow(m, 4, 'F4DC90', .5), over(inside(a, 1 - dark), inside(b, dark)), over(lit(hub.mask, *c, r=1.4)), over(lit(thread.mask, 'A82A40', 'E8586A', 'FFC0C0')), over(lit(bead.mask, 'A82A40', 'E8586A', 'FFC0C0', 'FFFFFF'))]


@sigil(('4B3B8F', '1A1436'), '4A3E8E', '8A76D8', 'CDBBFF', 'FFFFFF')
def ravings(new):
    """Inextinguishable Ravings: a mouth that is a door, and it has never been shut."""
    hole = new().poly(smooth([(12, 30), (19, 21.6), (27, 17.6), (32, 20.4), (37, 17.6), (45, 21.6), (52, 30)]) + smooth([(52, 30), (44, 43), (32, 48), (20, 43), (12, 30)]))
    rings = new()
    for r in (20.6, 24.0):
        rings.arc(32, 31, r, r, 28, 152, .9).arc(32, 31, r, r, 208, 332, .9)
    u, v = grid(N)
    deep = picture(ramp(np.clip(np.hypot((u - .5) * 1.5, v - .5) * 2.4, 0, 1), '4A34A8', '1E1458', '07050F', '040309'), hole.mask)
    rnd, sky = np.random.RandomState(6), np.zeros((N, N))
    for _ in range(46):
        sky[rnd.randint(18, 47), rnd.randint(13, 51)] = rnd.uniform(.3, 1)
    mouth = lips(new, 32, 31.4, 21.4, 10.6, 4.6, LILAC, hole=None)
    door = new().poly([(27.6, 42.4), (27.6, 31), (29, 28), (32, 26.4), (35, 28), (36.4, 31), (36.4, 42.4)])
    leaf = new().poly([(27.6, 42.4), (27.6, 29.6), (31.6, 32), (31.6, 45)])
    beam = new().poly([(31.6, 42.4), (36.4, 42.4), (40, 45), (30, 46.6)])
    teeth = new()
    for i in range(-3, 4):
        teeth.poly([(32 + i * 4.4 - 1.9, 16), (32 + i * 4.4 + 1.9, 16), (32 + i * 4.4 + 1.5, 24.6 - abs(i) * .25), (32 + i * 4.4 - 1.5, 24.6 - abs(i) * .25)])
    gap = both(new().poly(smooth([(15.4, 31.4), (23, 22.4), (32, 23.2), (41, 22.4), (48.6, 31.4)]) + smooth([(48.6, 31.4), (41, 41), (32, 43), (23, 41), (15.4, 31.4)])).mask)
    return [flat(rings.mask, 'A78BFA', .9), inside(stack(deep, wash('DCD6FF', sky)), hole.mask), inside(over(lit(teeth.mask, 'A898C8', 'F0E8F8', 'FFFFFF')), gap), glow(door.mask, 4, 'FFF1C9', .8), over(flat(door.mask, 'FFF8E0')), flat(beam.mask, 'FFF1C9', .7),
            over(lit(leaf.mask, *VIOLET)), mouth]


# ------------------------------------------------------------------ choices, 32 x 32

CHOICE, CHOICES = {}, {}                                            # the finished pictures; only their layers (icons.py puts them in a frame)


def choice(fn):
    def draw():
        art = stack(*fn(lambda: Ink(32)))
        return stack(under((alpha(art) > .93).astype(float)), art)
    CHOICE[fn.__name__], CHOICES[fn.__name__] = draw, fn
    return fn


@choice
def creed_peace(new):
    """A sword that turns round to the one who holds it, and a white flower on its hilt."""
    blade = new().curve([(5.4, 10.4), (5.6, 5.4), (8.4, 2.4), (11.8, 3.6), (12.4, 7.0), (10.4, 9.4)], lambda t: 2.3 - 1.5 * max(0, t - .55) / .45)
    gleam = new().curve([(5.0, 10.2), (5.2, 5.6), (8.2, 2.2), (11.4, 3.4)], .5)
    guard, grip = new().line([(2.4, 11.0), (8.4, 11.0)], 1.5), new().line([(5.4, 11.6), (5.4, 14.6)], 1.5)
    petals = new()
    for i in range(5):
        petals.dot(*around(11.6, 12.2, 1.55, i * 72 - 90), 1.25)
    return over(lit(blade.mask, *STEEL), flat(gleam.mask, WHITE, .9)), over(lit(grip.mask, *WOOD)), over(lit(guard.mask, *GATE['gold'])), over(lit(petals.mask, 'A8B8D8', 'E8F0FC', 'FFFFFF')), flat(new().dot(11.6, 12.2, .95).mask, 'F2C14A')


@choice
def creed_each(new):
    """Two who turned their backs, and the ground between them has gone."""
    a, b = figure(new(), 4.2, 3.4, 1.12), figure(new(), 11.8, 3.4, 1.12)
    left, right = new().poly([(.8, 12.8), (6.6, 12.8), (5.8, 15.4), (1.6, 15.2)]), new().poly([(9.4, 12.8), (15.2, 12.8), (14.4, 15.2), (10.2, 15.4)])
    rift = new().line([(8.8, .8), (7.2, 4.4), (8.9, 7.4), (7.1, 10.8), (8.6, 15.2)], 1.3)
    return over(lit(both(left.mask, right.mask), *ASH)), over(lit(a.mask, *LILAC, r=1.2)), over(lit(b.mask, *GATE['mixed'], r=1.2)), over(lit(rift.mask, 'E04A5A', 'FFB0A0', 'FFFFFF'))


@choice
def creed_devotion(new):
    """Two hands lift a heart up."""
    h = heart(new(), 8, 5.2, .62)
    arms = new()
    for s in (-1, 1):
        arms.curve([(8 + s * 3.2, 15.4), (8 + s * 4.6, 12.4), (8 + s * 5.6, 9.6)], 2.5).curve([(8 + s * 5.2, 11.2), (8 + s * 3.4, 10.6), (8 + s * 1.6, 9.8)], 1.7).line([(8 + s * 5.6, 9.6), (8 + s * 5.3, 7.6)], 1.4)
    rays = new()
    for a in (-155, -122, -90, -58, -25):
        rays.line([around(8, 5.6, 5.4, a), around(8, 5.6, 6.9, a)], .8)
    cuffs = new().line([(2.8, 14.9), (7.0, 14.9)], 1.7).line([(9.0, 14.9), (13.2, 14.9)], 1.7)
    return flat(rays.mask, 'F2C14A'), over(lit(h.mask, *BLOOD, r=1.2), flat(new().dot(6.0, 3.4, .55).mask, 'FFE6E0')), over(lit(arms.mask, 'A06A5A', 'D8A890', 'F6DCC8', 'FFFFFF')), over(lit(cuffs.mask, *VIOLET))


@choice
def creed_asceticism(new):
    """An empty bowl; the coin above it is only dust."""
    bowl = new().poly(smooth([(1.8, 8.8), (3.4, 12.6), (6.4, 14.6), (9.6, 14.6), (12.6, 12.6), (14.2, 8.8)]))
    mouth = new().oval(8, 8.8, 6.2, 1.7)
    rim = new().oval(8, 8.8, 6.2, 1.7, width=.8)
    coin = new().dot(7.0, 3.8, 2.7)
    x = np.mgrid[0:32, 0:32][1] / 2.
    kept = np.clip((8.0 - x + .8 * np.sin(np.mgrid[0:32, 0:32][0] * 1.1)) * 2, 0, 1)
    dust = new().dot(9.2, 2.6, .5).dot(10.2, 4.0, .55).dot(9.4, 5.6, .5).dot(11.6, 3.0, .4).dot(11.6, 5.2, .45).dot(12.8, 4.2, .35).dot(10.4, 6.8, .4).dot(13.4, 6.0, .3)
    return over(lit(bowl.mask, *WOOD, r=1.6)), flat(mouth.mask, '1A0E08'), lit(rim.mask, *WOOD), over(lit(coin.mask * kept, *GATE['gold'])), lit(dust.mask, *ASH)


@choice
def creed_despair(new):
    """Knees drawn up, under a cloud of its own."""
    c = new()
    for a, b, r in ((4.2, 3.8, 2.1), (6.8, 2.9, 2.4), (9.8, 3.2, 2.3), (12.0, 4.2, 1.9), (8.0, 4.6, 2.2)):
        c.dot(a, b, r)
    rain = new()
    for a, b in ((3.6, 7.0), (12.6, 7.2), (2.8, 10.4), (13.4, 10.6), (5.4, 7.0)):
        rain.line([(a, b), (a - .5, b + 1.6)], .7)
    head = new().oval(8.4, 9.2, 1.9, 1.8)
    body = new().curve([(9.6, 9.8), (11.4, 12.0), (11.0, 14.0)], 2.6).line([(10.6, 14.0), (6.4, 11.0)], 2.2).line([(6.4, 11.0), (5.6, 14.2)], 2.0)
    arms = new().line([(10.4, 11.0), (7.0, 11.2), (5.6, 12.0)], 1.4)
    return flat(rain.mask, '8AB4E0'), over(lit(c.mask, '1A1A2A', '34344A', '5E5E7A', '9A9AB8', r=1.4)), over(lit(body.mask, *VIOLET)), over(lit(head.mask, *LILAC)), over(lit(arms.mask, *LILAC))


@choice
def creed_martyrdom(new):
    """A candle that has burnt down, and two that burn because of it."""
    wax = lambda x, y0: new().poly([(x - 1.5, y0), (x + 1.5, y0), (x + 1.5, 14.4), (x - 1.5, 14.4)])
    stub = new().poly([(6.2, 12.4), (9.8, 12.2), (10.4, 14.4), (5.6, 14.4)]).dot(6.0, 14.0, .8).dot(10.0, 14.0, .8)
    flame = lambda x, y, k: new().drop(x, y, k)
    lights = both(flame(3.4, 2.9, .95).mask, flame(12.6, 2.9, .95).mask)
    cores = both(flame(3.4, 4.6, .45).mask, flame(12.6, 4.6, .45).mask)
    arc_ = new().curve([(7.6, 9.6), (6.6, 7.4), (4.8, 6.4)], lambda t: .5 + .5 * t).curve([(8.4, 9.6), (9.4, 7.4), (11.2, 6.4)], lambda t: .5 + .5 * t)
    smoke = new().curve([(8, 11.4), (7.3, 9.8), (8.6, 8.0), (7.6, 6.0), (8.2, 4.2)], lambda t: .9 - .5 * t)
    wicks = new().line([(3.4, 7.4), (3.4, 6.4)], .5).line([(12.6, 7.4), (12.6, 6.4)], .5).line([(8, 12.4), (8, 11.2)], .6)
    return glow(lights, 1.6, 'FFC040', .7), flat(smoke.mask, 'B8B4C8', .8), flat(arc_.mask, 'FFD870'), over(lit(both(wax(3.4, 7.4).mask, wax(12.6, 7.4).mask), *PAPER, r=1.1)), over(lit(stub.mask, *PAPER)), flat(wicks.mask, NIGHT), over(
        lit(lights, 'E06A1C', 'FFB030', 'FFE88A'), flat(cores, 'FFFFF0'))


@choice
def persuade_away(new):
    """It goes."""
    who = new().dot(5.4, 3.0, 1.7).line([(5.2, 5.4), (5.0, 9.2)], 2.8).line([(5.2, 9.2), (7.2, 11.4), (6.6, 14.2)], 1.6).line([(4.8, 9.2), (3.6, 11.8), (1.6, 13.2)], 1.6).line([(5.4, 6.0), (7.6, 7.4), (8.6, 6.4)], 1.2).line([(4.6, 6.0), (2.8, 8.2)], 1.2)
    a = arrow(new(), (9.2, 10.6), (15.4, 10.6), 1.7, 3.0)
    return over(lit(who.mask, *LILAC, r=1.1)), over(lit(a.mask, *GATE['gold']))


@choice
def persuade_drop(new):
    """A hand that has let go."""
    palm = new().blob([(3.4, .6), (9.6, .6), (10.2, 3.6), (8.6, 5.4), (4.6, 5.4), (3.0, 3.6)])
    for x, y in ((3.6, 6.8), (5.8, 7.8), (7.9, 7.6), (9.7, 6.4)):
        palm.line([(x * .8 + 1.3, 3.6), (x, y)], 1.6)
    palm.line([(9.4, 2.4), (11.8, 4.6)], 1.6)
    at = lambda pts: turned(pts, 9.6, 11.6, 62)
    blade, guard, grip = new().poly(at([(-.95, -1.0), (.95, -1.0), (.95, 4.6), (0, 6.0), (-.95, 4.6)])), new().line(at([(-2.2, -1.4), (2.2, -1.4)]), 1.2), new().line(at([(0, -1.8), (0, -4.2)]), 1.2)
    falls = new().line([(12.6, 7.4), (12.6, 9.2)], .7).line([(14.4, 6.6), (14.4, 9.0)], .7).line([(6.4, 9.6), (6.4, 10.8)], .6)
    return flat(falls.mask, 'CDBBFF'), over(lit(palm.mask, 'A06A5A', 'D8A890', 'F6DCC8', 'FFFFFF', r=1.2)), over(lit(blade.mask, *STEEL)), over(lit(grip.mask, *WOOD)), over(lit(guard.mask, *GATE['gold']))


@choice
def persuade_lie_down(new):
    """Flat on its back."""
    ground = new().line([(1.2, 14.0), (14.8, 14.0)], 1.5)
    who = new().dot(3.2, 10.6, 1.8).line([(5.8, 11.4), (9.4, 11.6)], 2.9).line([(9.4, 11.0), (12.0, 9.8), (13.8, 12.4)], 1.5).line([(6.6, 11.0), (8.4, 9.2)], 1.2)
    a = arrow(new(), (8, .9), (8, 7.4), 1.8, 3.2)
    lid = new().line([(3.0, 10.4), (3.7, 10.4)], .45)
    return over(lit(ground.mask, *ASH)), over(lit(who.mask, *LILAC, r=1.1), flat(lid.mask, NIGHT)), over(lit(a.mask, *GATE['gold']))


@choice
def persuade_with_me(new):
    """Side by side under one banner."""
    a, b = figure(new(), 4.6, 5.6, 1.12), figure(new(), 11.4, 5.6, 1.12)
    pole = new().line([(8, .8), (8, 15.0)], .9)
    flag = new().blob([(8, 1.0), (11, .6), (14.6, 1.6), (13.4, 3.4), (14.4, 5.2), (11, 4.6), (8, 5.2)])
    sign = new().dot(10.8, 2.9, .95)
    return over(lit(pole.mask, *WOOD)), over(lit(flag.mask, *GATE['gold']), flat(sign.mask, '3A2C7E')), over(lit(a.mask, *LILAC, r=1.2)), over(lit(b.mask, '2A3A7A', '4E6CC0', '8EB0F0', 'E0F0FF', r=1.2))


@choice
def persuade_tell_me(new):
    """A question, and everything it brings out."""
    ask = bubble(new(), 5.6, 5.0, 4.8, 4.0, ((-.6, .7), (-.75, 1.7), (.0, .9)))
    tell = bubble(new(), 10.8, 11.0, 4.5, 3.2, ((.6, .7), (.85, 1.55), (0, .9)))
    q = new().curve([(4.1, 3.7), (4.6, 2.6), (6.0, 2.5), (6.9, 3.6), (6.0, 4.9), (5.6, 5.8)], 1.0).dot(5.6, 7.3, .65)
    rows = new().line([(8.2, 10.0), (13.2, 10.0)], .7).line([(8.2, 11.9), (11.8, 11.9)], .7)
    return over(lit(tell.mask, *LILAC, r=1.3), flat(rows.mask, '382A78')), over(lit(ask.mask, *VOICE, r=1.3), flat(q.mask, '92202A'))


# ------------------------------------------------------------------ everything

def pictures():
    """Every picture by its file name, without .png."""
    out = {}
    for id_ in GATES:
        out['gate_' + id_], out[f'gate_{id_}_open'] = gate(id_, False), gate(id_, True)
    for id_, fn in VISION.items():
        out['vision_' + id_] = opaque(fn())
    out['ladder'] = opaque(ladder())
    for id_, fn in SIGIL.items():
        out['sigil_' + id_] = fn()
    for id_ in GATES:
        out['sigil_' + id_] = emblems.emblem(id_, 32)
    for id_, fn in CHOICE.items():
        out[id_] = fn()
    return out


def opaque(image):
    ground = Image.new('RGBA', image.size, (7, 6, 14, 255))
    ground.alpha_composite(image)
    return ground


def wall(images, zoom, columns, back=(26, 24, 44, 255), small=None, gap=8):
    """A contact sheet; small: beside each picture it stands again at this size."""
    from PIL import ImageDraw
    w = max(i.size[0] for _, i in images) * zoom + gap + (small + gap if small else 0)
    h = max(i.size[1] for _, i in images) * zoom + gap + 12
    out = Image.new('RGBA', (columns * w + gap, -(-len(images) // columns) * h + gap), back)
    d = ImageDraw.Draw(out)
    for n, (name, im) in enumerate(images):
        x, y = n % columns * w + gap, n // columns * h + gap
        out.alpha_composite(im.resize((im.size[0] * zoom, im.size[1] * zoom), Image.NEAREST), (x, y))
        if small:
            out.alpha_composite(im.resize((small, small), Image.NEAREST), (x + im.size[0] * zoom + 4, y))
        d.text((x, y + im.size[1] * zoom), name, fill=(220, 214, 240, 255))
    return out


def main(assets, sheets=None):
    all_ = pictures()
    folder = os.path.join(assets, 'textures/gui/everlasting')
    os.makedirs(folder, exist_ok=True)
    for name, image in all_.items():
        image.save(os.path.join(folder, name + '.png'))
    if sheets:
        os.makedirs(sheets, exist_ok=True)
        pick = lambda start: [(n, i) for n, i in all_.items() if n.startswith(start)]
        gates = pick('gate_')
        a, b = wall([g for g in gates if not g[0].endswith('_open')] + [g for g in gates if g[0].endswith('_open')], 3, 8), wall(pick('vision_'), 3, 4)
        whole = Image.new('RGBA', (max(a.size[0], b.size[0]), a.size[1] + b.size[1]), (26, 24, 44, 255))
        whole.paste(a, (0, 0))
        whole.paste(b, (0, a.size[1]))
        whole.save(os.path.join(sheets, 'gates_and_visions.png'))
        wall([i for i in pick('sigil_') if i[1].size[0] == 64], 4, 5, small=32).save(os.path.join(sheets, 'sigils.png'))
        wall(pick('creed_') + pick('persuade_') + [i for i in pick('sigil_') if i[1].size[0] == 32], 5, 7, small=32).save(os.path.join(sheets, 'creeds_and_persuade.png'))
        all_['ladder'].resize((560, 316), Image.NEAREST).save(os.path.join(sheets, 'ladder.png'))
    return all_


if __name__ == '__main__':
    print(len(main(*sys.argv[1:3])), 'files')
