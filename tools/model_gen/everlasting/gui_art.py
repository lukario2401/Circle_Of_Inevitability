"""Drawing for the Everlasting's pictures (icons.py, pictures.py): the brush of the last two Pathways (../blade_of_fate/art.py and the
shapes of ../second_law/art.py), this Pathway's colours, the frame of its wheel icons and what turns up in many of them.

    from gui_art import *           Ink, lit, flat, glow, edge, stack, blur, picture, ramp ... and the ramps below
    lit(ink.mask, *GATE['tin'])     a shape lit from the upper left; a ramp goes from its shadow to its highlight
    over(a, b)                      layers as one thing with a dark line round it
    frame(GROUND, ramp)             the round ground of a wheel icon, seen out of an open mouth: its rim is a pair of lips
    lips, eye, bubble, door, robe, runes, profile   shapes of this Pathway, in 16 x 16 units
"""
import importlib.util
import math
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
if HERE not in sys.path:
    sys.path.insert(0, HERE)

import emblems  # noqa: E402


def script(folder, name):
    """A script of another Pathway's folder, under a name of its own."""
    spec = importlib.util.spec_from_file_location(f'{folder}_{name}', os.path.join(HERE, '..', folder, name + '.py'))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


law = script('second_law', 'art')
Ink, blur, edge, flat, glow, picture, ramp, rgb, smooth, soft_noise, stack, lit = (
    law.Ink, law.blur, law.edge, law.flat, law.glow, law.picture, law.ramp, law.rgb, law.smooth, law.soft_noise, law.stack, law.lit)
alpha, faded, around, star, turned, figure, hand, heart, arrow, bent_arrow, bolt, limbs, sheet = (
    law.alpha, law.faded, law.around, law.star, law.turned, law.figure, law.hand, law.heart, law.arrow, law.bent_arrow, law.bolt, law.limbs, law.sheet)
SIN, COS, TAU = math.sin, math.cos, math.tau

# the Pathway's colours, each from its shadow to its highlight
LILAC = ('2E2566', '6E5AB8', 'CDBBFF', 'F8F2FF')          # what it says
VIOLET = ('1A1440', '382A78', '6450B0', 'A896E8')         # what it is written in
VOICE = ('9A7638', 'DDBE7C', 'FFF1C9', 'FFFFFF')          # the voice itself
ROBE = ('08070F', '16122C', '2C2456', '6A5CA8')
MARBLE = ('565873', '9698B4', 'D6D6E4', 'FFFFFF')
PAPER = ('9C8866', 'CDBB94', 'EFE4C8', 'FFFDF2')
HEART = ('260F34', '56286A', '8E4E9C', 'D8A2D8')          # the heart a Secret lives in
ASH = ('3E3D48', '6A6976', '9C9BA6', 'D2D1D8')
STEEL = ('2C3246', '5C6884', '9AA8C4', 'E8F0FC')
WOOD = ('38220F', '66421F', '96683A', 'CCA06A')
BLOOD = ('4A0E14', '92202A', 'CC4A48', 'F8A090')
GATE = {
    'lead': ('262C36', '4E5866', '7E8A9C', 'C6D0DE'),
    'tin': ('6A2A46', 'B4607F', 'E9A6BE', 'FFE6EE'),
    'bronze': ('4A2A10', '8C5A26', 'CC9048', 'FBE0A4'),
    'iron': ('1E4656', '4E8EA6', '9FD0E0', 'F2FDFF'),
    'mixed': ('3E0C10', '84261E', 'C44C3A', 'FBAA88'),
    'silver': ('4E5878', '94A2C6', 'DCE6F5', 'FFFFFF'),
    'gold': ('6A4006', 'BC821A', 'F2C14A', 'FFF6C0'),
    'formless': ('4A4474', '9A92C8', 'E8E4FF', 'FFFFFF'),
}
GATES = tuple(GATE)
NIGHT, VOID, WHITE = '07060E', '0B0914', 'FFFFFF'


def under(mask, strength=1.0, color=NIGHT):
    return edge(mask, color, strength)


def over(*layers):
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
    a[..., 3] = (a[..., 3] * np.clip(mask, 0, 1)).astype('uint8')
    return Image.fromarray(a, 'RGBA')


# ------------------------------------------------------------------ the frame of the wheel icons

def frame(ground, colors=LILAC, n=32):
    """ground: (the colour of its middle, of its edge). The rim is an open mouth: full above and below, thin at its corners."""
    v, u = (np.mgrid[0:n, 0:n] + .5) / n * 2 - 1
    r = np.hypot(u, v)
    disc = np.clip((.9 - r) * n / 2 + .5, 0, 1)
    rings = np.clip(np.cos(r * TAU * 3.1 - .6), 0, 1) ** 3 * .10                          # sound, very faint, in the ground
    disk = picture(ramp(r * 1.02 + v * .08 - rings, *ground), disc)
    rim, step = Ink(n), 3
    full = lambda a: .5 + 1.15 * abs(SIN(math.radians(a))) ** 3                       # thickness of the lips at that angle
    pts = []
    for a in range(0, 361, step):
        bow = .75 * math.exp(-(((a - 270) / 9) ** 2))                                 # the dip in the middle of the upper lip
        pts.append((8 + 7.32 * COS(math.radians(a)), 8 + (7.32 - bow) * SIN(math.radians(a))))
    rim.line(pts, lambda t: full(t * 360))
    return stack(under(rim.mask, .95), disk, lit(rim.mask, *colors, r=.8))


# ------------------------------------------------------------------ shapes

def lips(new, x, y, w=5.5, gap=1.6, thick=1.9, colors=LILAC, turn=0.0, droop=0.0, hole=VOID, teeth=None, line=True):
    """A mouth, its middle at (x, y), 2 w wide, parted by gap up and down; droop: its corners hang down. hole None: only the lips."""
    dr = lambda a: droop * (abs(a) / w) ** 2
    pt = lambda pts: turned([(a, b + dr(a)) for a, b in pts], x, y, turn)
    top = smooth([(-w, 0), (-.56 * w, -gap - thick * .72), (-.2 * w, -gap - thick), (0, -gap - thick * .68), (.2 * w, -gap - thick), (.56 * w, -gap - thick * .72), (w, 0)])
    low = smooth([(w, 0), (.56 * w, gap + thick * .8), (0, gap + thick * 1.15), (-.56 * w, gap + thick * .8), (-w, 0)])
    q = .8 * w
    up_in = smooth([(-q, 0), (-.42 * w, -gap * .95), (0, -gap * .82), (.42 * w, -gap * .95), (q, 0)])
    low_in = smooth([(q, 0), (.42 * w, gap * .92), (0, gap * 1.05), (-.42 * w, gap * .92), (-q, 0)])
    full, inner = new().poly(pt(top + low)), new()
    if gap < .45:
        inner.line(pt([(-w * .92, 0), (-w * .4, .18), (0, -.12), (w * .4, .18), (w * .92, 0)]), .62)
    else:
        inner.poly(pt(up_in + low_in))
    layers = [lit(np.clip(full.mask - (inner.mask if hole is None else 0), 0, 1), *colors, r=.9)]
    if hole is not None:
        layers.append(flat(inner.mask, hole))
        if teeth:
            row = new().poly(pt([(-w * .6, -gap * 1.1), (w * .6, -gap * 1.1), (w * .5, -gap * .3), (-w * .5, -gap * .3)]))
            layers.append(flat(np.minimum(row.mask, inner.mask), teeth))
    whole = stack(*layers)
    return stack(under(full.mask if hole is not None else alpha(whole)), whole) if line else whole


def eye(new, x, y, w=3.0, h=1.9, iris=LILAC, white=PAPER, look=(0, 0), k=1.0, turn=0.0):
    """An eye 2 w wide; look: where its iris stands."""
    ball = new().poly(turned(smooth([(-w, 0), (-w * .5, -h * .8), (0, -h), (w * .5, -h * .8), (w, 0)]) + smooth([(w, 0), (w * .5, h * .8), (0, h), (-w * .5, h * .8), (-w, 0)]), x, y, turn))
    a, b = x + look[0], y + look[1]
    ring, pupil = new().dot(a, b, h * .82 * k), new().dot(a, b, h * .4 * k)
    return over(lit(ball.mask, *white, r=1.1), inside(lit(ring.mask, *iris), ball.mask), inside(flat(pupil.mask, NIGHT), ball.mask))


def bubble(ink, x, y, w, h, tail=((-.3, 1.0), (-.75, 1.75), (.15, 1.0))):
    """A speech bubble; tail in shares of w and h from its middle."""
    ink.blob([(x + w * a, y + h * b) for a, b in ((0, -1), (.75, -.92), (1, 0), (.75, .92), (0, 1), (-.75, .92), (-1, 0), (-.75, -.92))])
    return ink.poly([(x + w * a, y + h * b) for a, b in tail]) if tail else ink


def cloud(ink, x, y, k=1.0):
    """A thought, about 11 x 7."""
    for a, b, r in ((-3.4, .4, 2.0), (-1.7, -1.6, 2.2), (1.3, -1.9, 2.4), (3.6, 0, 2.1), (1.8, 1.6, 2.1), (-1.4, 1.6, 2.1), (0, 0, 2.6)):
        ink.dot(x + a * k, y + b * k, r * k)
    return ink


def quest(ink, x, y, k=1.0, width=1.5):
    """A question mark, 10 high at k 1, its middle at (x, y)."""
    ink.curve([(x + a * k, y + b * k) for a, b in ((-2.5, -2.6), (-1.6, -4.4), (.4, -4.8), (2.4, -3.4), (2.0, -1.2), (.4, .2), (.1, 2.2))], width * k)
    return ink.dot(x + .1 * k, y + 4.4 * k, width * .62 * k)


def five(ink, x, y, r, inner=.45, turn=0.0):
    """A five-pointed star of a review."""
    return ink.poly([around(x, y, r if i % 2 == 0 else r * inner, i * 36 - 90 + turn) for i in range(10)])


def glyph(ink, which, x, y, k=.6, width=1.5, turn=0.0):
    """A letter of the script nobody can read (emblems.py), 8 x 10 at k 1, its middle at (x, y)."""
    return emblems.glyph(ink, which, x, y, k, width, turn)


class Placed(Ink):
    """An Ink whose units are somebody else's: 'units' of them are 'size' of ours, their middle at (x, y)."""

    def __init__(self, n, x, y, size, units=32):
        super().__init__(n)
        self.k, self.dx, self.dy = size / units, x - size / 2, y - size / 2
        self.ours = self.kx
        self.kx = self.ky = self.kx * self.k

    def at(self, pts):
        return [((x * self.k + self.dx) * self.ours, (y * self.k + self.dy) * self.ours) for x, y in pts]

    def new(self):
        return Placed(self.w, self.dx + self.k * 16, self.dy + self.k * 16, self.k * 32)


def emblem(n, gate, x, y, size):
    """The mask of a gate's emblem (emblems.py) on a picture n pixels wide, 'size' units high, its middle at (x, y)."""
    ink = Placed(n, x, y, size)
    emblems.SHAPES[gate](ink)
    return ink.mask


def penrose(new, x, y, r, w, colors):
    """The triangle that cannot be: three faces, w wide, each in its own colour."""
    c = [np.array(around(x, y, r, a)) for a in (-90, 30, 150)]
    unit = lambda v: v / np.linalg.norm(v)
    side = lambda i, off: (c[i] + unit((c[0] + c[1] + c[2]) / 3 - (c[i] + c[(i + 1) % 3]) / 2) * off, unit(c[(i + 1) % 3] - c[i]))

    def meet(l, m):
        (p, u), (q, v) = l, m
        t = np.linalg.solve(np.array([u, -v]).T, q - p)
        return tuple(p + u * t[0])
    out = []
    for i in range(3):
        a, b, d = i, (i + 1) % 3, (i + 2) % 3
        pts = [meet(side(a, w), side(d, 0)), meet(side(a, 0), side(d, w)), meet(side(a, 0), side(b, w)), meet(side(b, w), side(d, 2 * w)),
               meet(side(b, 2 * w), side(d, 2 * w)), meet(side(b, 2 * w), side(a, w))]
        out.append(flat(new().poly(pts).mask, colors[i]))
    return out


def stars(new, seed, count, x0=2.5, y0=2.5, x1=13.5, y1=13.5, size=(.18, .42)):
    ink, rnd = new(), np.random.RandomState(seed)
    for _ in range(count):
        ink.dot(x0 + (x1 - x0) * rnd.rand(), y0 + (y1 - y0) * rnd.rand(), size[0] + (size[1] - size[0]) * rnd.rand() ** 2)
    return ink


def profile(ink, x, y, k=1.0, way=1):
    """A head from the side that looks to the right (way -1: left), 12 high at k 1, its middle at (x, y)."""
    pts = [(-3.6, 6.2), (-3.1, 3.9), (-4.5, 1.6), (-4.8, -1.6), (-3.6, -4.5), (-1.0, -6), (1.6, -5.7), (3.2, -4.2), (3.5, -2.4), (3.0, -1.1), (5.6, 1.7), (3.6, 2.0), (4.5, 3.2), (3.3, 3.6), (4.1, 4.7), (2.9, 5.7), (.6, 5.2), (.9, 6.2)]
    return ink.poly([(x + a * way * k, y + b * k) for a, b in pts])


def wing(new, x, y, way, k=1.0, colors=LILAC, turn=0.0):
    """A spread wing rooted at (x, y), about 6 long at k 1: one shape, its feathers told apart by dark lines."""
    at = lambda pts: [(x + way * a, y + b) for a, b in turned(pts, 0, 0, turn, k)]
    whole = new().poly(at([(-.6, .9), (-.3, -1.6), (1.2, -3.8), (3.4, -5.4), (6.2, -6.0), (5.5, -4.4), (6.1, -3.6), (4.8, -2.8), (5.1, -1.8), (3.7, -1.2), (3.6, -.2), (2.0, .3), (1.0, 1.2)]))
    lines = new().line(at([(1.3, -2.6), (5.3, -4.4)]), .42).line(at([(1.2, -1.4), (4.6, -2.8)]), .42).line(at([(.9, -.3), (3.5, -1.2)]), .42)
    return over(lit(whole.mask, *colors, r=1.0), inside(flat(lines.mask, colors[0], .9), whole.mask))


def halo(mask, r, color, strength=.6):
    """A glow that stays inside the rim of a wheel icon."""
    n = mask.shape[0]
    return inside(glow(mask, r, color, strength), Ink(n).dot(8, 8, 6.9).mask)
