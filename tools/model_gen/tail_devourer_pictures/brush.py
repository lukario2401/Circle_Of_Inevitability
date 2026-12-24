"""Drawing for the Tail Devourer's pictures (icons.py, pictures.py, items.py): the brush of the Second Law (../second_law/art.py: Ink,
lit, flat, glow, edge, stack, figure, hand, heart ...), this Pathway's colours, the frame of its wheel icons and what turns up in many.

    from brush import *             everything below and all of the brush; you draw in 16 x 16 units
    lit(ink.mask, *WINE)            a shape lit from the upper left; a ramp goes from its shadow to its highlight
    over(a, b)                      layers as one thing with a dark line round it
    frame(GROUND)                   the ground of a wheel icon: a plate of wine red enamel somebody has bitten a piece out of
    bitten(layer, x, y, r)          that thing with a bite out of it, tooth marks and all
    jaws, maw, tooth, fork, knife, spoon, bone, plate, fire, oil   what this Pathway is made of
    grid(ROWS, COLORS)              a picture put down pixel by pixel, a letter for each

The rule for all of them: wine red, bone, copper and near-black carry the picture; other colours are guests and stay muted. Things vanish
into the dark behind the teeth: no blood, no wounds.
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


_law = _script('second_law', 'art')
Ink, blur, edge, flat, glow, picture, ramp, rgb, smooth, soft_noise, stack, lit = (
    _law.Ink, _law.blur, _law.edge, _law.flat, _law.glow, _law.picture, _law.ramp, _law.rgb, _law.smooth, _law.soft_noise, _law.stack, _law.lit)
alpha, faded, around, star, turned, figure, hand, heart, arrow, bent_arrow, bolt, sheet = (
    _law.alpha, _law.faded, _law.around, _law.star, _law.turned, _law.figure, _law.hand, _law.heart, _law.arrow, _law.bent_arrow, _law.bolt, _law.sheet)
SIN, COS, TAU = math.sin, math.cos, math.tau

# the four colours of the Pathway, each from its shadow to its highlight
WINE = ('3C0A18', '74192E', 'A8324A', 'E2787E')
BONE = ('857258', 'C2B090', 'F2EAD8', 'FFFFFF')
COPPER = ('4C2210', '8C4C24', 'C77B43', 'FAD09A')
DARK = ('0A0509', '1E1018', '3A2430', '7A5864')           # skin of what lives in the dark
VOID, NIGHT, WHITE = '140B12', '0A0509', 'FFFFFF'

# the guests
GUM = ('4C0E20', '8A2A40', 'C2566A', 'F4A8A8')
SKIN = ('7C4C3A', 'B9826A', 'E4BC9E', 'FFF0DE')
RAG = ('40342E', '6E5C4E', '9E8A74', 'D6C6AC')
IRON = ('2E2A34', '5C5662', '9A949E', 'F0ECEE')
FLAME = ('9A2A10', 'DC621E', 'F7AC40', 'FFF4B8')
SICK = ('34361A', '66682C', '9C9E4A', 'DCDE96')           # what is foul
VIOLET = ('26122E', '4E2A5A', '80508C', 'C49CC8')         # corruption
SEA = ('0E2C34', '2A5C66', '62A0A4', 'D2F0EA')
LEAF = ('26321A', '4A5E2C', '7C9048', 'C4D088')
MEAT = ('4E1016', '8E2A2C', 'C45248', 'F4A88C')
ROAST = ('3A1A0E', '6E3418', 'A85E30', 'E8AC6C')
WOOD = ('301A0E', '5C3820', '8E5E36', 'C8986A')
GOLD = ('6A3E0A', 'B67C22', 'EABC50', 'FFF2BC')
CLOTH = ('8E8A90', 'C6C0C0', 'F0EAE4', 'FFFFFF')
STONE = ('2E2830', '564E56', '867C80', 'C2B8B4')
OILS = ('A8324A', 'D8844A', 'E8C870', '6EB08A', '3E7E9E', '5C4C94', '9A3E84', 'A8324A')   # the Stomach: oil on water


def under(mask, strength=1.0, color=NIGHT):
    return edge(mask, color, strength)


def over(*layers):
    """Those layers as one thing with a dark line round it."""
    whole = stack(*layers)
    return stack(under(alpha(whole)), whole)


def both(*masks):
    out = masks[0]
    for m in masks[1:]:
        out = np.maximum(out, m)
    return out


def inside(layer, mask):
    """Only what of the layer lies in the mask."""
    a = np.asarray(layer).copy()
    a[..., 3] = (a[..., 3] * np.clip(mask, 0, 1)).round().astype('uint8')
    return Image.fromarray(a, 'RGBA')


def without(layer, mask):
    return inside(layer, 1 - np.clip(mask, 0, 1))


def halo(mask, r, color, strength=.6):
    """A glow that stays inside the rim of a wheel icon."""
    return inside(glow(mask, r, color, strength), Ink(mask.shape[0]).dot(8, 8, 6.7).mask)


def grid(rows, colors):
    """A picture put down pixel by pixel: rows of letters, colors {letter: 'RRGGBB'}; '.' and ' ' are clear."""
    out = Image.new('RGBA', (max(len(r) for r in rows), len(rows)))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c not in '. ':
                out.putpixel((x, y), tuple(int(v) for v in rgb(colors[c])) + (255,))
    return out


# ------------------------------------------------------------------ bites

def scallops(ink, x, y, r, turn=135, count=4, tooth=None, span=200):
    """The hole a bite leaves: round, its far edge made of tooth marks. turn: which way the bite went (degrees, 0 = right, 90 = down)."""
    tooth = tooth or r * .46
    ink.dot(x, y, r * .96)
    for i in range(count):
        a = turn - span / 2 + span * (i + .5) / count
        ink.dot(*around(x, y, r * .8, a), tooth)
    return ink


def bitten(layer, x, y, r, turn=135, count=4, line=True, tooth=None):
    n = layer.size[0]
    out = without(layer, scallops(Ink(n), x, y, r, turn, count, tooth).mask)
    return over(out) if line else out



# ------------------------------------------------------------------ the frame of the wheel icons

def frame(ground, colors=WINE, n=32, teeth=False):
    """ground: (the colour of its middle, of its edge). teeth: the rim has grown some, all the way round (key 7)."""
    v, u = (np.mgrid[0:n, 0:n] + .5) / n * 2 - 1
    r = np.hypot(u, v)
    disc = np.clip((.9 - r) * n / 2 + .5, 0, 1)
    disk = picture(ramp(r * 1.04 + v * .1, *ground), disc)
    rim = Ink(n).oval(8, 8, 7.2, width=1.35)
    shine = Ink(n).arc(8, 8, 6.55, 6.55, 0, 360, .32)
    layers = [disk, flat(shine.mask, colors[0], .9), lit(rim.mask, *colors, r=.8)]
    if teeth:
        t = Ink(n)
        for a in range(0, 360, 20):
            t.poly([around(8, 8, 6.75, a - 8), around(8, 8, 6.75, a + 8), around(8, 8, 5.0, a)])
        layers.insert(2, lit(t.mask, 'A8987C', 'DDD0B6', 'F2EAD8', 'FFFFFF'))
    whole = stack(*layers)
    bite = Ink(n).dot(14.9, 1.1, 2.5)
    for a in (98, 135, 172):
        bite.dot(*around(14.9, 1.1, 2.95, a), 1.2)
    whole = without(whole, bite.mask)
    return stack(under(alpha(whole), .95), whole)


# ------------------------------------------------------------------ shapes

def oil(mask, seed=3, scale=5, turns=1.6, dark=0.0):
    """The Stomach's own colour: every colour at once, like oil on water."""
    h, w = mask.shape
    v, u = np.mgrid[0:h, 0:w] / float(max(w, h))
    t = (soft_noise(w, h, w / scale, seed) * turns + u * .55 + v * .75) % 1
    c = ramp(t, *OILS)
    b = blur(mask, 1.2)
    gy, gx = np.gradient(b)
    c = c * (1 - dark) + np.clip((gx + gy * 1.3) * 190, -70, 90)[..., None]
    return picture(c, mask)


def tooth(ink, x, y, w, h, bend=0.0):
    """A tooth rooted at (x, y), 2 w wide; h: how far it goes down (minus: up)."""
    return ink.poly(smooth([(x - w, y), (x - w * .55 + bend * .4, y + h * .6), (x + bend, y + h)], 5) + smooth([(x + bend, y + h), (x + w * .75 + bend * .4, y + h * .55), (x + w, y)], 5))


def jaws(new, x, y, w=5.4, gap=1.8, h=2.6, n=5, gums=GUM, hole=NIGHT, thick=1.5, bow=1.0):
    """A mouth from the front: gums above and below, teeth that would meet in the middle, nothing behind them. 2 w wide, parted by 2 gap."""
    top = lambda t: -gap - h * .55 - bow * (1 - t * t)
    pts = [(t / 8.) for t in range(-8, 9)]
    void, up, low, teeth = new(), new(), new(), new()
    void.poly([(x + t * w, y + top(t)) for t in pts] + [(x + t * w, y - top(t)) for t in reversed(pts)])
    fat = lambda t: thick * (.45 + .55 * math.sqrt(max(0, 1 - (t * 2 - 1) ** 2)))
    up.line([(x + t * w, y + top(t)) for t in pts], fat)
    low.line([(x + t * w, y - top(t)) for t in pts], fat)
    side = w / n
    for i in range(n):
        t = (2 * i + 1 - n) / n
        k = 1.12 if n > 3 and i in (1, n - 2) else .86
        tooth(teeth, x + t * w * .94, y + top(t) + .15, side * .86, h * k)
        t2 = t
        tooth(teeth, x + t2 * w * .94, y - top(t2) - .15, side * .86, -h * (2 - k) * .82)
    return stack(under(both(void.mask, up.mask, low.mask)), flat(void.mask, hole), under(teeth.mask), lit(teeth.mask, *BONE, r=.8), lit(both(up.mask, low.mask), *gums))


def maw(new, x, y, k=1.0, way=1, gape=34, skin=WINE, eye='F6C060', teeth=3, turn=0.0):
    """A head from the side that is nearly all mouth, 10 long at k 1, its jaw hinge at (x, y); way 1: it opens to the right."""
    def at(pts, a):
        return [(x + way * p, y + q) for p, q in turned(turned(pts, 0, 0, a), 0, 0, turn, k)]
    up = [(-3.4, -1.0), (-2.6, -3.4), (.4, -4.2), (3.6, -3.7), (6.4, -2.0), (7.0, -.5), (5.6, -.35), (2.4, -.2), (0, .5), (-1.6, 1.3)]
    lo = [(-3.2, -.6), (-1.0, .1), (2.4, .1), (5.2, .1), (6.5, .3), (6.0, 1.5), (3.2, 2.4), (0, 2.6), (-2.6, 1.8)]
    upper, lower, t, throat = new(), new(), new(), new()
    upper.blob(at(up, -gape / 2))
    lower.blob(at(lo, gape / 2))
    throat.poly(at([(-1.4, 0), (5.6, -.4)], -gape / 2) + at([(5.6, .4), (-1.4, 0)], gape / 2))
    for i in range(teeth):
        p = 6.0 - i * (5.0 / teeth)
        s = 1.0 if i else 1.25
        t.poly(at([(p - .75, -.6), (p + .7, -.6), (p + .1, 1.9 * s)], -gape / 2))
        t.poly(at([(p - 1.3, .5), (p + .0, .5), (p - .6, -1.6 * s)], gape / 2))
    e = new().poly(at([(1.0, -2.9), (2.9, -2.2), (1.6, -1.7)], -gape / 2))
    return stack(under(both(upper.mask, lower.mask, throat.mask)), flat(throat.mask, NIGHT), under(t.mask), lit(t.mask, *BONE, r=.8), lit(both(upper.mask, lower.mask), *skin), flat(e.mask, eye))


def serpent(new, pts, width=2.0, skin=WINE, belly=None, tail=.35):
    """A long body along a curve, thin at its first point."""
    path = smooth(pts)
    body = new().line(path, lambda t: width * (tail + (1 - tail) * min(1, t * 1.8)))
    out = [lit(body.mask, *skin, r=.9)]
    if belly:
        out.append(inside(flat(new().line([(a + .35 * width, b + .35 * width) for a, b in path], lambda t: width * .3 * min(1, t * 1.8)).mask, belly, .75), body.mask))
    return stack(*out)



def fork(ink, x, y, k=1.0, turn=0.0, prongs=3, long=5.5):
    """Its prongs up; the middle of the head at (x, y), about 10 high at k 1."""
    at = lambda pts: turned(pts, x, y, turn, k)
    for i in range(prongs):
        a = (i - (prongs - 1) / 2) * 1.25
        ink.line(at([(a, -3.0), (a, .4)]), .72 * k)
    w = (prongs - 1) / 2 * 1.25
    ink.curve(at([(-w, 0), (-w * .8, 1.2), (0, 1.8), (w * .8, 1.2), (w, 0)]), .85 * k)
    ink.poly(at([(-w, .2), (w, .2), (w * .7, 1.5), (0, 2.0), (-w * .7, 1.5)]))
    return ink.line(at([(0, 1.6), (0, 1.8 + long)]), lambda t: (.85 + .45 * t) * k)


def knife(new, x, y, k=1.0, turn=0.0, blade=IRON, grip=WOOD, long=7.0, wide=1.5, hilt=3.6):
    """A kitchen knife, its edge to the right, its point up; the bolster at (x, y)."""
    at = lambda pts: turned(pts, x, y, turn, k)
    b = new().poly(at(smooth([(-wide * .55, 0), (-wide * .55, -long * .6), (-.1, -long)], 6) + smooth([(-.1, -long), (wide * .75, -long * .72), (wide * .9, -long * .3), (wide * .8, 0)], 6)))
    g = new().line(at([(0, .6), (0, hilt)]), 1.45 * k)
    c = new().line(at([(-wide * .5, .1), (wide * .7, .1)]), .7 * k)
    shine = new().line(at([(wide * .5, -.8), (wide * .45, -long * .68)]), .4 * k)
    return over(lit(g.mask, *grip), lit(b.mask, *blade), flat(shine.mask, 'FFFFFF', .8), lit(c.mask, *COPPER))


def spoon(new, x, y, r=2.2, long=7.0, turn=0.0, metal=COPPER, bowl=None):
    at = lambda pts: turned(pts, x, y, turn)
    h = new().line(at([(0, r * 1.05), (0, r + long)]), lambda t: .8 + .45 * t)
    o = new().poly(at([(r * .84 * COS(a), r * 1.15 * SIN(a)) for a in np.linspace(0, TAU, 30)]))
    i = new().poly(at([(r * .58 * COS(a), r * .86 * SIN(a)) for a in np.linspace(0, TAU, 30)]))
    return over(lit(both(h.mask, o.mask), *metal), flat(i.mask, bowl or metal[0]))


def bone(ink, x, y, long=8.0, k=1.0, turn=0.0):
    at = lambda pts: turned(pts, x, y, turn)
    ink.line(at([(-long / 2, 0), (long / 2, 0)]), 1.35 * k)
    for s in (-1, 1):
        for t in (-1, 1):
            ink.dot(*at([(s * long / 2 + s * .25 * k, t * .85 * k)])[0], 1.05 * k)
    return ink


def plate(new, x, y, r, colors=BONE, well=None, squash=1.0, band=WINE):
    """A plate; squash < 1: seen from the side. band: the line painted round it."""
    rim, dip = new().oval(x, y, r, r * squash), new().oval(x, y + .1 * squash, r * .66, r * .66 * squash)
    line = new().oval(x, y, r * .85, r * .85 * squash, width=max(.38, r * .07))
    layers = [lit(rim.mask, *colors, r=1.0)]
    if band:
        layers.append(flat(line.mask, band[2], .9))
    layers.append(lit(dip.mask, *(well or (colors[1], colors[1], colors[2]))))
    return over(*layers)


def flame(ink, x, y, k=1.0, lean=0.0):
    """A flame, its foot at (x, y), 8 high at k 1."""
    return ink.blob([(x + (a + lean * -b * .12) * k, y + b * k) for a, b in ((-1.6, -.2), (-2.6, -2.2), (-1.9, -4.2), (-.9, -5.2), (.0, -8.0), (1.0, -5.6), (2.2, -4.0), (2.5, -2.0), (1.5, -.2))])


def fire(new, x, y, k=1.0, lean=0.0):
    a, b, c = flame(new(), x, y, k, lean), flame(new(), x + .1 * k, y - .1 * k, k * .66, lean), flame(new(), x + .1 * k, y - .1 * k, k * .34, lean)
    return stack(under(a.mask), lit(a.mask, '8E2410', 'C8481A', 'E8702A', 'F8A850'), flat(b.mask, FLAME[2]), flat(c.mask, FLAME[3]))


def drumstick(new, x, y, k=1.0, turn=-45.0, meat=ROAST, clean=False):
    """A leg of something, its bone at the lower end; the middle of its meat at (x, y)."""
    at = lambda pts: turned(pts, x, y, turn, k)
    b = new().line(at([(0, 1.5), (0, 6.2)]), 1.35 * k).dot(*at([(-.75, 6.6)])[0], 1.0 * k).dot(*at([(.75, 6.6)])[0], 1.0 * k)
    m = new().blob(at([(0, -4.0), (2.4, -3.4), (3.4, -1.0), (2.6, 1.4), (.9, 3.2), (-.9, 3.2), (-2.6, 1.4), (-3.4, -1.0), (-2.4, -3.4)]))
    shine = new().line(at([(-1.6, -2.0), (-1.9, -.6)]), .8 * k)
    return over(lit(b.mask, *BONE), stack(under(m.mask), lit(m.mask, *meat, r=1.5), flat(shine.mask, meat[3], .8)))


def steam(ink, x, y, k=1.0, width=.8):
    return ink.curve([(x + a * k, y + b * k) for a, b in ((0, 0), (.9, -1.1), (-.1, -2.3), (-.8, -3.4), (.3, -4.6))], lambda t: width * (1 - .5 * t) * k)


def swirl(new, x, y, r, arms=3, turns=.75, width=1.6, squash=1.0, hole=.22, spin=0.0):
    """Arms that wind into (x, y)."""
    ink = new()
    for i in range(arms):
        pts = []
        for s in np.linspace(0, 1, 26):
            q = r * (1 - s) + r * hole * s
            a = spin + 360 * i / arms + 360 * turns * s
            pts.append((x + q * COS(math.radians(a)), y + q * squash * SIN(math.radians(a))))
        ink.line(pts, lambda t: width * (.35 + .75 * math.sin(math.pi * min(1, t * .8 + .12))))
    return ink



def graded(mask, *ramps, r=1.0):
    """Lit like lit(), but it goes from one ramp to the next from left to right."""
    pics = [np.asarray(lit(mask, *c, r=r)).astype(float) for c in ramps]
    on = np.nonzero(mask.max(0) > .3)[0]
    t = np.clip((np.arange(mask.shape[1]) - on[0]) / max(1, on[-1] - on[0]), 0, 1) * (len(ramps) - 1)
    i = np.minimum(t.astype(int), len(ramps) - 2)
    f = (t - i)[None, :, None]
    p = np.stack(pics)
    x = np.arange(mask.shape[1])
    return Image.fromarray((p[i, :, x].transpose(1, 0, 2) * (1 - f) + p[i + 1, :, x].transpose(1, 0, 2) * f).round().astype('uint8'), 'RGBA')


def fist(new, x, y, k=1.0, turn=0.0, colors=SKIN):
    """A fist from the front, its wrist down, about 6 wide at k 1."""
    at = lambda pts: turned(pts, x, y, turn, k)
    m = new().blob(at([(-3.0, -1.8), (-1.6, -2.7), (1.6, -2.7), (3.0, -1.8), (3.1, .6), (2.4, 2.4), (-2.2, 2.4), (-3.2, .8)]))
    lines = new()
    for a in (-1.45, 0, 1.45):
        lines.line(at([(a, -2.4), (a, .3)]), .42 * k)
    lines.curve(at([(-2.6, .6), (-.4, .5), (1.6, .9), (1.9, 1.7)]), .5 * k)
    return over(lit(m.mask, *colors, r=1.2), flat(lines.mask, colors[0], .95))


def glass(new, x, y, k=1.0, turn=0.0, liquid=WINE):
    """A wine glass, 11 high at k 1, the bottom of its bowl at (x, y)."""
    at = lambda pts: turned(pts, x, y, turn, k)
    bowl = new().poly(at(smooth([(-2.5, -6.0), (-2.9, -3.2), (-1.7, -.7), (0, 0), (1.7, -.7), (2.9, -3.2), (2.5, -6.0)], 5)))
    wine = new().poly(at(smooth([(-2.35, -3.7), (-1.5, -1.1), (0, -.5), (1.5, -1.1), (2.35, -3.7)], 5)))
    stem = new().line(at([(0, 0), (0, 3.6)]), .85 * k).line(at([(-1.8, 4.0), (1.8, 4.0)]), 1.0 * k)
    shine = new().line(at([(-1.9, -5.0), (-2.1, -3.2)]), .5 * k)
    return over(lit(stem.mask, *CLOTH), flat(bowl.mask, '6A5E68'), lit(bowl.mask - np.minimum(bowl.mask, new().poly(at(smooth([(-1.9, -6.4), (-2.3, -3.2), (-1.3, -1.1), (0, -.55), (1.3, -1.1), (2.3, -3.2), (1.9, -6.4)], 5))).mask), 'A89CA8', 'D8CED4', 'FFFFFF'),
                lit(wine.mask, *liquid), flat(shine.mask, 'FFFFFF', .9))



def shot(new, a, b, k=1.0):
    """An arrow with feathers, from a to its point at b."""
    a, b = np.array(a, float), np.array(b, float)
    d = (b - a) / np.linalg.norm(b - a)
    n = np.array([-d[1], d[0]])
    shaft = new().line([tuple(a), tuple(b - d * k)], .75 * k)
    tip = new().poly([tuple(b), tuple(b - d * 2.0 * k + n * 1.15 * k), tuple(b - d * 2.0 * k - n * 1.15 * k)])
    f = new()
    for s in (-1, 1):
        f.poly([tuple(a + d * 2.2 * k), tuple(a + d * .4 * k + n * s * 1.4 * k), tuple(a - d * .9 * k + n * s * 1.4 * k), tuple(a + d * .5 * k)])
    return over(lit(shaft.mask, *WOOD), lit(f.mask, *WINE), lit(tip.mask, *IRON))
