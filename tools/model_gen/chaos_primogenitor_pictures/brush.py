"""Drawing for the Chaos Primogenitor's pictures (icons.py, pictures.py, items.py): the brush of the Tail Devourer
(../tail_devourer_pictures/brush.py: Ink, lit, flat, glow, over, halo, grid ...), this Pathway's colours, the frame of its wheel icons
and what turns up in many of them.

    from brush import *             everything below and all of the brush; you draw in 16 x 16 units
    lit(ink.mask, *CHESTNUT)        a shape lit from the upper left; a ramp goes from its shadow to its highlight
    over(a, b)                      layers as one thing with a dark line round it
    frame(GARDEN)                   the ground of a wheel icon: an egg held by a ring of wood. The ring tells the Sequence: rough bark (9), a
                                    shoot on it (8), red thread wound round it (7), a bud that glows (6), feathers (5), bleached wood (4, 3),
                                    stone (2), a living oak (1), a shell of stars (0)
    egg, seed, sprig, oak_leaf, candle, spring_flame, black_fire, feather, quills (a wing), root, person, somebody, sparkle     what this Pathway is made of
    dots(layer, {'RRGGBB': '3,4 5-7,6'})   sets single pixels, for the last touch

The rule for all of them: chestnut, eggshell, spring light, ink and old red carry the picture; green, stone and night are guests. What is
being born shines in spring light, and nothing else does. Blood is thread and glass. No bodies, no organs, no wounds.
"""
import importlib.util
import math
import os

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))


def _script(folder, name):
    """A script of another Pathway's folder, under a name of its own."""
    spec = importlib.util.spec_from_file_location(f'{folder}_{name}', os.path.join(HERE, '..', folder, name + '.py'))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


_tail = _script('tail_devourer_pictures', 'brush')
Ink, blur, edge, flat, glow, picture, ramp, rgb, smooth, soft_noise, stack, lit = (
    _tail.Ink, _tail.blur, _tail.edge, _tail.flat, _tail.glow, _tail.picture, _tail.ramp, _tail.rgb, _tail.smooth, _tail.soft_noise, _tail.stack, _tail.lit)
alpha, faded, around, star, turned, figure, hand, arrow, bent_arrow, bolt = (
    _tail.alpha, _tail.faded, _tail.around, _tail.star, _tail.turned, _tail.figure, _tail.hand, _tail.arrow, _tail.bent_arrow, _tail.bolt)
both, inside, without, grid, graded = _tail.both, _tail.inside, _tail.without, _tail.grid, _tail.graded
SIN, COS, TAU = math.sin, math.cos, math.tau

# the five colours of the Pathway, each from its shadow to its highlight
CHESTNUT = ('3E2010', '74431F', 'A5673F', 'E6AE7C')       # wood, wings, nests
SHELL = ('8C7654', 'C8B48E', 'F1E6CF', 'FFFFFF')          # eggshell
SPRING = ('6E8A1E', 'A8C840', 'D9EE7A', 'FDFFE0')         # whatever is being born
INK = ('050805', '12180F', '27331F', '5E7A48')            # black flame and curses: black with a green edge
OLD_RED = ('3E0812', '6A1220', '8E1B2B', 'E06A6A')        # blood: thread and glass
NIGHT, WHITE = '0B0D08', 'FFFFFF'

# the guests
RED_GLASS = ('4A0814', '8E1B2B', 'C63C48', 'FFB8AA')      # the same red where the light goes through it
LEAF = ('22361A', '46682A', '78A03E', 'C6DE80')
MOSS = ('1C2814', '38502A', '5C7A40', '9CB870')
SOIL = ('1C120C', '3A2618', '5E4028', '8E6A46')
BARK = ('24160E', '46301F', '6E5038', 'A8835E')
OAK = ('2E1E10', '5A3E20', '8A6234', 'C89C5C')
BLEACHED = ('6E6A60', 'A8A294', 'DAD4C4', 'FFFFFF')       # the dead white wilderness
STONE = ('43464A', '74777A', 'A8AAA8', 'E6E6DE')
IRON = ('2C3036', '5A626A', '98A2A8', 'F2F8F8')
GOLD = ('6A4410', 'B4842A', 'E8C25A', 'FFF6C4')
CLOTH = ('2A2620', '4A443A', '766C5C', 'B0A48C')          # a villain's coat
SKIN = ('7C4C3A', 'B9826A', 'E4BC9E', 'FFF0DE')
SKY = ('141230', '2E2C60', '5C5CA0', 'B4B8EC')            # the night the last Sequences are made of
FLAME = ('9A2A10', 'DC621E', 'F7AC40', 'FFF4B8')
VIOLET = ('2A1638', '54306A', '8A5AA4', 'D0A8E0')
SEA = ('0E2830', '245058', '4E8C90', 'BCE4DC')
FROST = ('4A7690', '86B4CC', 'C4E4F0', 'FFFFFF')
BONE = ('857A5E', 'BEB494', 'ECE6D0', 'FFFFFF')
EMERALD = ('0E5A34', '1E9A54', '4ED488', 'D8FFE4')


def under(mask, strength=1.0, color=NIGHT):
    return edge(mask, color, strength)


def over(*layers, line=NIGHT):
    """Those layers as one thing with a dark line round it."""
    whole = stack(*layers)
    return stack(under(alpha(whole), color=line), whole)


# ------------------------------------------------------------------ the frame of the wheel icons

def _egg(degrees, k=1.0, x=8.0, y=8.05):
    """A point on the egg every wheel icon lies in: its blunt end is down."""
    a = math.radians(degrees)
    return x + 6.75 * k * COS(a) * (1 + .15 * SIN(a) - .04 * COS(2 * a)), y + 7.2 * k * SIN(a)


def ground_mask(n=32, k=1.0):
    return Ink(n).poly([_egg(a, k) for a in range(0, 360, 5)]).mask


def halo(mask, r, color, strength=.6):
    """A glow that stays inside the rim of a wheel icon."""
    return inside(glow(mask, r, color, strength), ground_mask(mask.shape[0], .93))


def within(layer, k=.93):
    """Only what of the layer lies inside the rim."""
    return inside(layer, ground_mask(layer.size[0], k))


# the grounds: (colour of the middle, of the edge, what the ring is made of)
VILLAIN = ('4A4230', '0D0F0A', 'bark')
GARDEN = ('4E5A2C', '10160A', 'shoot')
CANDLES = ('52202A', '12070A', 'thread')
SEEDS = ('3C5230', '0B120A', 'bud')
DUSK = ('6A4A48', '160D10', 'feather')
WILDS = ('8C8A80', '26261F', 'bleached')
ARMS = ('5A5238', '14120C', 'light')
PILLARS = ('48588C', '0C1026', 'stone')
VALLEY = ('3E5C3C', '0A140C', 'oak')
STARS = ('34306E', '07060F', 'stars')


def _rim(n, wide, seed=0):
    """The ring: thicker below, where the roots hold it."""
    ink = Ink(n)
    pts = [_egg(a) for a in range(90, 452, 4)]
    return ink.line(pts, lambda t: wide * (1 + .32 * abs(2 * t - 1) ** 2.2 + .06 * SIN(t * 43 + seed)))


def frame(ground, n=32):
    middle, rim_, kind = ground
    v, u = (np.mgrid[0:n, 0:n] + .5) / n * 2 - 1
    r = np.hypot(u * 1.02, v * .98)
    grain = (soft_noise(n, n, n / 6, 7) - .5) * .16
    disk = picture(ramp(r * 1.06 + v * .1 + grain * (1 - r * .6), middle, rim_), ground_mask(n))
    wood = {'bark': BARK, 'shoot': CHESTNUT, 'thread': ('341A10', '5E3420', '8A5434', 'C89066'), 'bud': CHESTNUT, 'feather': CHESTNUT,
            'bleached': BLEACHED, 'light': ('6A5A40', 'AA9670', 'E0D2AC', 'FFFFF0'), 'stone': ('30343C', '545A64', '80868E', 'C0C6CA'), 'oak': OAK, 'stars': SKY}[kind]
    ring = _rim(n, 1.3)
    extra, deco = [], []
    marks = Ink(n)
    if kind != 'stone':                                             # grown, not turned: the grain winds round it
        for a in range(4, 364, 24):
            marks.line([_egg(a - 5, 1.055), _egg(a + 5, .955)], .34)
    else:                                                           # blocks
        for a in range(10, 370, 36):
            marks.line([_egg(a, 1.08), _egg(a, .92)], .4)
    roots = Ink(n)
    if kind not in ('stone', 'stars'):                              # they come up from below and hold it
        for path, w in ((((96, 1.05), (118, 1.03), (138, .97), (152, .84)), 1.25), (((82, 1.05), (60, 1.03), (42, .97), (28, .84)), 1.25),
                        (((104, 1.02), (112, .94), (124, .82)), .95), (((74, 1.02), (66, .94), (56, .84)), .85)):
            root(roots, [_egg(*p) for p in path], w, .35)
    body = both(ring.mask, roots.mask)
    whole = [lit(ring.mask, *wood, r=.8), inside(flat(marks.mask, wood[0], .8), ring.mask)]
    if kind not in ('stone', 'stars'):
        whole.append(over(lit(roots.mask, *wood, r=.7), line=wood[0]))
    if kind == 'bark':
        thorns = Ink(n)
        for a, t in ((198, 10), (222, -12), (-28, 10), (-52, -14), (-4, 12)):
            thorns.poly([_egg(a - 6, 1.0), _egg(a + 6, 1.0), _egg(a + t, 1.2)])
        whole.insert(0, over(lit(thorns.mask, *wood, r=.7)))

    def twig(a, ramp_, long=1.9, wide=.95, turn=0, k=1.03):
        x, y = _egg(a, k)
        at = turned([(0, .3), (wide, -long * .45), (0, -long), (-wide, -long * .45)], x, y, a + 90 + turn)
        return lit(Ink(n).blob(at).mask, *ramp_)

    if kind == 'shoot':
        deco = [over(twig(-52, LEAF, 2.5, .95, -58, .97), twig(-46, LEAF, 2.5, .95, 52, .97))]
    if kind == 'thread':
        wound = Ink(n)
        for a in list(range(196, 262, 11)) + list(range(-34, 34, 11)):
            wound.line([_egg(a - 3, 1.12), _egg(a + 5, .89)], .62)
        deco = [inside(lit(wound.mask, *OLD_RED), np.clip(blur(ring.mask, .6) * 2, 0, 1))]
    if kind == 'bud':
        x, y = _egg(-50, 1.0)
        b = Ink(n).dot(x, y, 1.2)
        deco = [glow(b.mask, 1.6, SPRING[2], .55), over(twig(-62, LEAF, 2.3, .8, -50, 1.0), twig(-38, LEAF, 2.3, .8, 50, 1.0), lit(b.mask, *SPRING))]
    if kind == 'feather':
        fs = []
        for a, turn in ((204, -58), (218, -58), (232, -58), (-52, 58), (-38, 58), (-24, 58)):
            fs.append(over(twig(a, CHESTNUT, 3.0, .78, turn, 1.0)))
        deco = fs
    if kind in ('bleached', 'light'):
        crack = Ink(n).line([_egg(-58, 1.09), _egg(-53, 1.0), _egg(-57, .95), _egg(-50, .87)], .62)
        glowing = SPRING[2] if kind == 'light' else 'F4F2E8'
        deco = [halo(crack.mask, 1.5, glowing, .8), under(crack.mask, .9), flat(crack.mask, 'FDFFE0' if kind == 'light' else '2A2A24')]
    if kind == 'stone':
        chip = Ink(n).poly([_egg(-62, 1.13), _egg(-54, .97), _egg(-47, 1.0), _egg(-42, 1.13)])
        bits = Ink(n).dot(13.6, 2.0, .42).dot(14.6, 3.0, .32)
        whole = [without(w, chip.mask) for w in whole]
        disk = without(disk, chip.mask)
        deco = [over(lit(bits.mask, *STONE))]
        body = body * (1 - np.clip(chip.mask, 0, 1))
    if kind == 'oak':
        fs = []
        for a, turn in ((-58, -62), (-36, 60), (212, 58), (236, -56)):
            fs.append(over(twig(a, LEAF, 2.7, 1.05, turn, .99)))
        x, y = _egg(-47, 1.0)
        fs.append(over(lit(Ink(n).dot(x, y, .85).mask, *OAK)))
        deco = fs
    if kind == 'stars':
        s = Ink(n)
        for a, z in ((-50, 1.9), (-118, 1.0), (200, 1.2), (150, .8), (20, 1.1), (62, .8)):
            star(s, *_egg(a), z, .3)
        dust = Ink(n)
        for a in range(0, 360, 17):
            dust.dot(*_egg(a + 7, 1.0 + .03 * SIN(a)), .24)
        deco = [flat(dust.mask, 'E8ECFF', .9), glow(s.mask, 1.3, SPRING[2], .5), flat(s.mask, 'FDFFE8')]
    base = stack(disk, *whole, *deco)
    return stack(under(both(alpha(disk), body), .95), base)


# ------------------------------------------------------------------ the last touch

def dots(image, spots):
    """spots {'RRGGBB': '3,4 5,6 2-5,9'}, in pixels of the picture."""
    out = image.copy()
    for color, where in spots.items():
        c = tuple(int(v) for v in rgb(color)) + (255,)
        for spot in where.split():
            x, y = spot.split(',')
            a, b = (x.split('-') + x.split('-'))[:2]
            for i in range(int(a), int(b) + 1):
                out.putpixel((i, int(y)), c)
    return out


# ------------------------------------------------------------------ shapes

def moved(pts, x, y, k=1.0, turn=0.0):
    """Points round (0, 0), as the shapes below are written down."""
    return turned(pts, x, y, turn, k)


def egg(ink, x, y, k=1.0, turn=0.0):
    """An egg, 5 high at k 1, its middle at (x, y), its blunt end down."""
    pts = []
    for d in range(0, 360, 10):
        a = math.radians(d)
        pts.append((2.0 * COS(a) * (1 + .16 * SIN(a)), 2.5 * SIN(a)))
    return ink.poly(moved(pts, x, y, k, turn))


def seed(ink, x, y, k=1.0, turn=0.0):
    """A seed, 5 high at k 1: a drop with its point up."""
    return ink.blob(moved([(0, -2.8), (1.2, -.9), (1.75, .8), (.95, 2.1), (0, 2.4), (-.95, 2.1), (-1.75, .8), (-1.2, -.9)], x, y, k, turn))


def leaf(ink, x, y, long=3.0, wide=1.1, turn=0.0):
    """A leaf that grows out of (x, y), upwards at turn 0."""
    return ink.blob(moved([(0, 0), (wide, -long * .38), (wide * .55, -long * .78), (0, -long), (-wide * .55, -long * .78), (-wide, -long * .38)], x, y, 1, turn))


def leaf_lit(new, x, y, long, wide, turn, colors=LEAF):
    return lit(leaf(new(), x, y, long, wide, turn).mask, *colors)


def under_(ink):
    """The dark rim of a hole."""
    return np.clip(blur(ink.mask, .7) * 1.7, 0, 1)


def sprig(new, x, y, k=1.0, turn=0.0, colors=LEAF, spread=52):
    """Two leaves on a short stalk: what every child wears on its head. (x, y): where the stalk stands."""
    s = new().line(moved([(0, 0), (0, -1.6)], x, y, k, turn), .75 * k)
    a, b = moved([(0, -1.4), (0, -1.4)], x, y, k, turn)
    l, r = leaf(new(), *a, 3.0 * k, 1.05 * k, turn - spread), leaf(new(), *b, 3.0 * k, 1.05 * k, turn + spread)
    return over(lit(both(s.mask, l.mask), *colors), lit(r.mask, *colors))


def oak_leaf(ink, x, y, k=1.0, turn=0.0):
    """An oak leaf with its lobes, 8 long at k 1, its stalk at (x, y), upwards at turn 0."""
    half = [(.0, 0), (.45, -.9), (1.5, -1.3), (1.55, -2.3), (.95, -2.9), (2.1, -3.4), (2.2, -4.6), (1.2, -5.0), (1.9, -5.7), (1.5, -6.9), (.6, -7.3), (0, -8.0)]
    pts = half + [(-a, b) for a, b in reversed(half[1:-1])]
    return ink.blob(moved(pts, x, y, k, turn))


def candle(new, x, y, long=4.0, wide=1.5, wax=SHELL, flame_=True, k=1.0):
    """A candle that stands on (x, y)."""
    body = new().poly([(x - wide / 2, y), (x - wide / 2, y - long), (x + wide / 2, y - long), (x + wide / 2, y)])
    drip = new().dot(x - wide * .5, y - long + .9, .42).dot(x + wide * .5, y - long + 1.5, .36)
    wick = new().line([(x, y - long), (x, y - long - .7)], .4)
    out = [over(lit(both(body.mask, drip.mask), *wax, r=.8), flat(wick.mask, NIGHT))]
    if flame_:
        out.append(spring_flame(new, x, y - long - .3, .34 * k, FLAME))
    return stack(*out)


def flame(ink, x, y, k=1.0, lean=0.0):
    """A flame, its foot at (x, y), 8 high at k 1."""
    return ink.blob([(x + (a + lean * -b * .12) * k, y + b * k) for a, b in ((-1.6, -.2), (-2.6, -2.2), (-1.9, -4.2), (-.9, -5.2), (.0, -8.0), (1.0, -5.6), (2.2, -4.0), (2.5, -2.0), (1.5, -.2))])


def spring_flame(new, x, y, k=1.0, colors=SPRING, lean=0.0):
    """A flame like the spring sun (or in another ramp: a candle's)."""
    a, b, c = flame(new(), x, y, k, lean), flame(new(), x + .1 * k, y - .1 * k, k * .66, lean), flame(new(), x + .1 * k, y - .1 * k, k * .36, lean)
    return stack(under(a.mask), lit(a.mask, colors[0], colors[1], colors[1], colors[2]), flat(b.mask, colors[2]), flat(c.mask, colors[3]))


def tongues(ink, x, y, k=1.0, lean=0.0):
    """A fire that licks, its foot at (x, y), 9 high at k 1."""
    at = lambda pts: smooth([(x + (a + lean * -b * .12) * k, y + b * k) for a, b in pts])
    ink.oval(x, y - 1.7 * k, 2.9 * k, 1.7 * k)
    for pts, w in ((((0, -1.6), (-.7, -3.8), (.6, -6.0), (-.4, -9.2)), 4.6), (((-1.4, -1.4), (-2.8, -2.9), (-2.1, -4.3), (-3.3, -6.6)), 2.7), (((1.4, -1.4), (2.8, -2.7), (2.2, -3.9), (3.4, -5.7)), 2.6)):
        ink.line(at(pts), lambda t, w=w: w * k * (1 - t) ** .75 + .15)
    return ink


def black_fire(new, x, y, k=1.0, lean=0.0, rim='8FB45E'):
    """Black flame: nothing in it, and a green edge."""
    outer, mid, core = tongues(new(), x, y, k, lean), tongues(new(), x, y - .3 * k, k * .66, lean), tongues(new(), x, y - .3 * k, k * .36, lean)
    return stack(glow(outer.mask, 1.5, '7E9E4C', .5), edge(outer.mask, rim), flat(np.clip(outer.mask * 1.5, 0, 1), '070A05'), flat(mid.mask, '2A3A1C'), flat(core.mask, '0B0F07'))


def person(ink, x, y, k=1.0, apart=1.0):
    """Someone in a long coat, 8 high at k 1, the top of the head at (x, y): head, shoulders, arms that hang a little apart, and a hem."""
    at = lambda pts: [(x + a * k, y + b * k) for a, b in pts]
    ink.oval(x, y + 1.3 * k, 1.2 * k, 1.35 * k)
    ink.blob(at([(0, 2.7), (1.2, 2.9), (1.7, 3.6), (1.25, 5.0), (1.7, 7.9), (0, 8.1), (-1.7, 7.9), (-1.25, 5.0), (-1.7, 3.6), (-1.2, 2.9)]))
    for s in (-1, 1):
        ink.line(at([(s * 1.4, 3.5), (s * (1.4 + .75 * apart), 5.9)]), .85 * k)
    return ink


def feather(new, x, y, long=8.0, wide=1.5, turn=0.0, colors=CHESTNUT, blade=False, line=NIGHT, bend=.9):
    """A feather, its quill at (x, y), upwards at turn 0, bent a little to its right. blade: with an edge like a knife."""
    at = lambda pts: moved([(a + bend * (b / long) ** 2, b) for a, b in pts], x, y, 1, turn)
    right = smooth([(0, -long * .2), (wide * .8, -long * .32), (wide, -long * .62), (wide * .7, -long * .86), (0, -long)], 6)
    left = smooth([(0, -long), (-wide * .75, -long * .84), (-wide * .85, -long * .5), (-wide * .5, -long * .3), (0, -long * .2)], 6)
    v, near = new().poly(at(right + left)), new().poly(at(right))
    shaft, notch = new().line(at([(0, -long * t) for t in np.linspace(0, .94, 9)]), .48), new()
    for t, s in ((.42, 1), (.3, -1), (.66, -1)):
        notch.poly(at([(s * wide * 1.3, -long * (t + .01)), (s * wide * .3, -long * (t - .08)), (s * wide * 1.3, -long * (t - .09))]))
    m = np.clip(v.mask - notch.mask, 0, 1)
    layers = [lit(m, *colors), inside(flat(near.mask, colors[0], .4), m)]
    if blade:
        e = new().line(at(smooth([(wide * .95, -long * .46), (wide * .95, -long * .68), (wide * .6, -long * .88), (0, -long)], 6)), .72)
        layers.append(inside(flat(np.clip(e.mask * 1.4, 0, 1), 'FFFAEE'), m))
    return over(*layers, flat(np.clip(shaft.mask * 1.2, 0, 1), colors[3]), line=line)


def quills(n=32, side=-1, shoulder=(13, 18), wide=13, tall=14, lengths=(10, 14, 16, 15, 12, 8), slant=.3, colors=('2A140A', '7A4824', 'A5673F', 'D89A68', 'FFE0BC')):
    """A spread wing put down pixel by pixel, for where every feather has to be told from the next. side -1: to the left of its shoulder.
    lengths: of the feathers, the outermost first. colors: the gap between two, their shade, their light, the short feathers, the arm."""
    out = np.zeros((n, n, 4), 'uint8')
    top = lambda q: shoulder[1] - tall + tall * (max(0.0, q) / wide) ** 1.9
    for y in range(n):
        for i in range(-6, wide + 1):
            q = i + slant * max(0.0, y - top(i + 1.5))
            if q > wide:
                continue
            down, k = y - top(q), int(q // 3)
            if q < 0 or down < -.5 or k >= len(lengths):
                continue
            phase, long_ = q - 3 * k, lengths[k]
            if down > long_ or (down > long_ - 1.6 and phase < 1):
                continue
            c = colors[0] if phase >= 2 else colors[2] if phase < 1 else colors[1]
            if down < long_ * .42:
                c = colors[2] if phase >= 2 else colors[3]
            elif down < long_ * .42 + 1:
                c = colors[0]
            if down < 1.5:
                c = colors[4]
            x = shoulder[0] - wide + i if side < 0 else shoulder[0] + wide - i
            if 0 <= x < n:
                out[y, x] = [int(v) for v in rgb(c)] + [255]
    return Image.fromarray(out, 'RGBA')


def root(ink, pts, wide=1.6, tip=.25):
    """A root or a bare branch along a curve, thinner to its end."""
    return ink.line(smooth(pts), lambda t: wide * (1 - (1 - tip) * t))


def somebody(new, x, y, k=1.0, colors=CLOTH, r=1.0):
    """Someone from the front, 8 high at k 1, the top of the head at (x, y)."""
    return over(lit(person(new(), x, y, k).mask, *colors, r=r))


def sparkle(new, x, y, r=1.5, color='FDFFE8', light=SPRING[2], thin=.28, points=4):
    s = star(new(), x, y, r, thin, points)
    return stack(halo(s.mask, 1.3, light, .55), flat(s.mask, color))


def thread(new, pts, width=.62, colors=OLD_RED):
    return over(lit(new().curve(pts, width).mask, colors[1], colors[2], colors[3]))


def eyes(new, x, y, apart=1.6, k=1.0, color=SPRING[2], slant=.35, light=None):
    """Two narrow eyes that look at you."""
    e = new()
    for s in (-1, 1):
        e.poly([(x + s * (apart - 1.05 * k), y + .45 * k), (x + s * (apart + .1 * k), y - .25 * k), (x + s * (apart + 1.15 * k), y - (.35 + slant) * k), (x + s * (apart + .8 * k), y + .45 * k), (x + s * apart, y + .75 * k)])
    return stack(halo(e.mask, 1.0, light or color, .6), flat(np.clip(e.mask * 1.5, 0, 1), color))


def shell_half(new, x, y, k=1.0, turn=0.0, lower=True, colors=SHELL):
    """Half an eggshell with a jagged edge, 5 wide at k 1; the middle of its opening at (x, y)."""
    s = 1 if lower else -1
    rim = [(-2.4, 0), (-1.7, -.8), (-1.0, .1), (-.2, -.7), (.6, .2), (1.4, -.8), (2.4, 0)]
    bow = [(2.4 * COS(a), s * 2.9 * SIN(a)) for a in np.linspace(0, math.pi, 16)]
    return over(lit(new().poly(moved(rim + bow, x, y, k, turn)).mask, *colors, r=1.2))
