"""Drawing for the Second Law pictures: the brush of the Eternal Edict (../blade_of_fate/art.py: Ink, metal, flat, glow, edge,
stack...), this Pathway's colours, the frame of its wheel icons, and the things that turn up in many of them.

    from art import *               Ink, lit (= metal), flat, glow, edge, stack, blur, picture, ramp ... and the ramps below
    lit(ink.mask, *PUS)             a shape lit from the upper left; a ramp goes from its shadow to its highlight
    under(mask) / over(a, b)        a dark line round a shape / a layer with that line under it
    frame(GROUND)                   the round ground of a wheel icon: a petri dish whose rim swells, and crumbles at one side
    germ, figure, hand, skull, clock, heart, chevron   shapes; they draw on an Ink in 16 x 16 units

Other scripts of this folder load it by its name, so `art` here is this file; fate(name) loads one from blade_of_fate.
"""
import importlib.util
import math
import os

import numpy as np


def fate(name):
    """A script of ../blade_of_fate that needs none of its neighbours (art, sounds), without taking over its name here."""
    path = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'blade_of_fate', name + '.py')
    spec = importlib.util.spec_from_file_location('fate_' + name, path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


_art = fate('art')
Ink, blur, edge, flat, glow, picture, ramp, rgb, smooth, soft_noise, stack = (
    _art.Ink, _art.blur, _art.edge, _art.flat, _art.glow, _art.picture, _art.ramp, _art.rgb, _art.smooth, _art.soft_noise, _art.stack)
lit = _art.metal

# the Pathway's colours (docs: Look), each from its shadow to its highlight
PUS = ('46520F', '86921F', 'B7C23A', 'EEF59A')            # the disease
SWOLLEN = ('2A3144', '4A5A80', '7E94BE', 'C6D6F0')        # the swollen body and the Left Hand
SURE = ('5E430A', 'B8901F', 'E6C452', 'FFF3BC')           # Sure Hit
DOOM = ('0B1C12', '1F4A2E', '4C8A56', 'B4E8A4')           # Certain Death
WATER = ('5C8A94', '93B8C0', 'BFD8DC', 'FAFFFF')          # time
PAPER = ('A8946A', 'D0C298', 'E9E0C8', 'FFFDF4')          # the Office
RED = ('6A1814', 'A8322C', 'D4574A', 'F6A594')            # red ink
SICKLY = ('8A7A54', 'B8AC7C', 'DAD3A8', 'F8F4D6')         # skin of the ill
BONE = ('8C8468', 'BDB595', 'E2DCC2', 'FFFFF2')
RUST = ('4A2412', '8A4A22', 'BC7238', 'ECB478')
ASH = ('4C4A46', '76736A', 'A29E90', 'D6D2C2')            # what has lost its colour
IRON = ('30343C', '565C68', '8A929E', 'C8CED6')
WOOD = ('3E2614', '6A4422', '946438', 'C89A64')
BRUISE = ('35204A', '5C3A78', '8A60A4', 'C8A4D4')         # the sky of Ragnaroek
EARTH = ('2E2012', '54402A', '7C6242', 'B09468')
FLAME = ('8A2A0E', 'D8641C', 'F4AC38', 'FFF0A8')
GLASS = ('6C8C92', 'A6C2C4', 'DCECEA', 'FFFFFF')
NIGHT = '0B0D0A'
WHITE = 'FFFFFF'
SIN, COS, TAU = math.sin, math.cos, math.tau


def under(mask, strength=1.0, color=NIGHT):
    return edge(mask, color, strength)


def alpha(layer):
    return np.asarray(layer)[..., 3] / 255.


def over(*layers):
    """Those layers as one thing with a dark line round it: it stands off from what is behind it."""
    whole = stack(*layers)
    return stack(under(alpha(whole)), whole)


def faded(layer, strength):
    a = np.asarray(layer).copy()
    a[..., 3] = (a[..., 3] * strength).astype('uint8')
    return _image(a)


def _image(a):
    from PIL import Image
    return Image.fromarray(a, 'RGBA')


# ------------------------------------------------------------------ the frame of the wheel icons

def frame(ground, n=32):
    """ground: (the colour of its middle, of its edge). The rim swells at the upper left and falls to flakes at the lower right."""
    v, u = (np.mgrid[0:n, 0:n] + .5) / n * 2 - 1
    r = np.hypot(u, v)
    disc = np.clip((.9 - r) * n / 2 + .5, 0, 1)
    mottle = (soft_noise(n, n, n / 7, 5) - .5) * .42
    disk = picture(ramp(r * 1.05 + mottle * (1 - r * .5) + v * .1, *ground), disc)
    at = lambda a, q=7.35: (8 + q * COS(math.radians(a)), 8 + q * SIN(math.radians(a)))
    whole = Ink(n).line([at(a) for a in range(84, 366, 4)], lambda t: .74 + .2 * SIN(t * 31) * SIN(t * 13))
    for a, size in ((-128, 1.3), (-152, .95), (168, .8), (-72, .9), (112, .85)):
        whole.dot(*at(a), size)
    dead = Ink(n).line([at(a) for a in range(8, 22, 3)], .75).line([at(a) for a in range(30, 41, 3)], .62).line([at(a) for a in range(66, 82, 3)], .72)
    dead.dot(*at(47), .42).dot(*at(55, 7.6), .36).dot(*at(60, 6.9), .3)
    both = np.maximum(whole.mask, dead.mask)
    return stack(edge(both, NIGHT, .92), disk, lit(whole.mask, '2E3610', '5E681C', '96A030', 'D4DE74', r=.8), lit(dead.mask, '4A3A24', '7E6A48', 'B09A70', 'D8C8A0', r=.8))


# ------------------------------------------------------------------ shapes

def around(x, y, r, degrees):
    return x + r * COS(math.radians(degrees)), y + r * SIN(math.radians(degrees))


def star(ink, x, y, r, thin=.3, points=4, turn=0.0):
    n = points * 2
    return ink.poly([(x + (r if i % 2 == 0 else r * thin) * SIN(TAU * i / n + turn), y - (r if i % 2 == 0 else r * thin) * COS(TAU * i / n + turn)) for i in range(n)])


def turned(pts, x, y, degrees, k=1.0):
    """Points round (0, 0), turned clockwise, made k times as big, and moved to (x, y)."""
    c, s = COS(math.radians(degrees)), SIN(math.radians(degrees))
    return [(x + (a * c - b * s) * k, y + (a * s + b * c) * k) for a, b in pts]


def germ(x, y, r, spikes=9, colors=PUS, turn=0.0, knob=.55, reach=1.5, n=32, spots=True):
    """The Strain: a round body with knobbed spikes."""
    legs, body = Ink(n), Ink(n).oval(x, y, r)
    for i in range(spikes):
        a = turn + 360 * i / spikes
        legs.line([around(x, y, r * .8, a), around(x, y, r * reach, a)], max(.5, r * .17)).dot(*around(x, y, r * reach, a), knob)
    layers = [lit(legs.mask, *colors), lit(body.mask, *colors, r=r * .55)]
    if spots:
        dark = Ink(n).dot(x + r * .32, y + r * .3, r * .26).dot(x - r * .36, y + r * .12, r * .2).dot(x + r * .1, y - r * .42, r * .16)
        layers.append(flat(dark.mask, colors[0], .85))
    return over(*layers)


def figure(ink, x, y, k=1.0, arms=False):
    """Someone from the front, 8 units high at k 1, the top of the head at (x, y)."""
    ink.oval(x, y + 1.35 * k, 1.25 * k, 1.4 * k)
    ink.blob([(x + a * k, y + b * k) for a, b in ((-.9, 3.1), (.9, 3.1), (2.0, 3.8), (2.1, 6), (1.8, 8), (-1.8, 8), (-2.1, 6), (-2.0, 3.8))])
    return ink


def limbs(ink, joints, width=1.6):
    for pts in joints:
        ink.line(pts, width)
    return ink


def hand(ink, x, y, k=1.0, turn=0.0, thumb=-1, spread=1.0, fat=1.0):
    """An open hand, palm to you, about 12 high at k 1, the middle of its palm at (x, y). thumb -1: a left hand."""
    at = lambda pts: turned([(a * -thumb, b) for a, b in pts], x, y, turn, k)
    ink.blob(at([(-2.5, -1.6), (0, -2.1), (2.4, -1.5), (2.6, 1.2), (1.7, 3.4), (-1.5, 3.4), (-2.7, 1.2)]))
    for a, b, c, d, w in ((-1.95, -1.4, -2.9, -5.6, 1.25), (-.65, -1.7, -.95, -7, 1.32), (.7, -1.6, 1.05, -6.6, 1.3), (1.95, -1.2, 2.95, -4.9, 1.15)):
        ink.line(at([(a, b), (a + (c - a) * spread, d)]), w * k * fat)
    ink.line(at([(-1.7, 2.0), (-3.7, .4), (-4.6, -2.0)]), 1.4 * k * fat)
    ink.line(at([(0, 2.6), (0, 5)]), 2.9 * k)
    return ink


def skull(new, x, y, k=1.0, colors=BONE, eyes=NIGHT):
    """12 wide at k 1, its middle at (x, y)."""
    bone = new().oval(x, y - 1 * k, 5 * k, 4.5 * k).poly([(x - 2.8 * k, y + 2 * k), (x + 2.8 * k, y + 2 * k), (x + 2.5 * k, y + 5.4 * k), (x - 2.5 * k, y + 5.4 * k)])
    holes = new().oval(x - 2.05 * k, y - .4 * k, 1.35 * k, 1.5 * k).oval(x + 2.05 * k, y - .4 * k, 1.35 * k, 1.5 * k)
    holes.poly([(x, y + 1.3 * k), (x + .7 * k, y + 2.5 * k), (x - .7 * k, y + 2.5 * k)])
    teeth = new().line([(x - .85 * k, y + 4 * k), (x - .85 * k, y + 5.4 * k)], .45 * k).line([(x + .85 * k, y + 4 * k), (x + .85 * k, y + 5.4 * k)], .45 * k)
    return over(lit(bone.mask, *colors, r=1.3), flat(holes.mask, eyes), flat(teeth.mask, NIGHT, .8))


def clock(new, x, y, r, colors=WATER, face='17282E', hands=((0, .72), (110, .5)), rim=.95, ticks=True):
    """hands: (degrees from the top, length as a share of r)."""
    h, t = new(), new()
    for a, long in hands:
        h.line([(x, y), around(x, y, r * long, a - 90)], .8)
    if ticks:
        for a in range(0, 360, 90):
            t.dot(*around(x, y, r * .78, a), .32)
    return over(flat(new().oval(x, y, r).mask, face), flat(t.mask, colors[1]), flat(h.mask, colors[3]), lit(new().oval(x, y, r, width=rim).mask, *colors))


def heart(ink, x, y, k=1.0):
    """Its middle at (x, y), 12 wide at k 1."""
    return ink.blob([(x + a * k, y + b * k) for a, b in ((0, -3.4), (2, -5.4), (5, -5.2), (6.4, -2.4), (5, 1.2), (0, 6), (-5, 1.2), (-6.4, -2.4), (-5, -5.2), (-2, -5.4))])


def chevron(ink, x, y, size, width=1.1, way=1):
    return ink.line([(x, y - size), (x + size * .8 * way, y), (x, y + size)], width)


def arrow(ink, a, b, width=1.3, head=2.6):
    """A straight arrow from a to b."""
    a, b = np.array(a, float), np.array(b, float)
    d = (b - a) / np.linalg.norm(b - a)
    n = np.array([-d[1], d[0]])
    neck = b - d * head
    ink.line([tuple(a), tuple(neck + d * .3)], width)
    return ink.poly([tuple(b), tuple(neck + n * head * .72), tuple(neck - n * head * .72)])


def bent_arrow(ink, pts, width=1.3, head=2.6):
    """An arrow along a curve through the points."""
    path = smooth(pts)
    ink.line(path[:-3], width)
    return arrow(ink, path[-6], path[-1], width, head)


def crescent(new, x, y, r, dx=.5, dy=-.28):
    return new().oval(x, y, r).cut(new().oval(x + r * dx, y + r * dy, r * .84))


def zed(ink, x, y, s, width=.7):
    return ink.line([(x, y), (x + s, y), (x, y + s * 1.1), (x + s, y + s * 1.1)], width)


def bolt(ink, x, y, k=1.0):
    """A lightning bolt, 8 high at k 1, its top at (x, y)."""
    return ink.poly([(x + a * k, y + b * k) for a, b in ((1.2, 0), (-1.6, 4.4), (-.1, 4.4), (-1.2, 8), (2.2, 3.1), (.6, 3.1), (2.4, 0))])


def sheet(images, path, cell=None, zoom=4, columns=10, gap=6, back=(58, 60, 66, 255), names=None):
    """A contact sheet: every picture enlarged, and its real size beside it."""
    from PIL import Image, ImageDraw
    cell = cell or max(im.size[0] for im in images)
    w, h = cell * zoom + cell + gap * 2, cell * zoom + gap + (12 if names else 0)
    out = Image.new('RGBA', (columns * w, -(-len(images) // columns) * h), back)
    d = ImageDraw.Draw(out)
    for i, im in enumerate(images):
        x, y = i % columns * w + gap // 2, i // columns * h + gap // 2
        out.alpha_composite(im.resize((im.size[0] * zoom, im.size[1] * zoom), Image.NEAREST), (x, y))
        out.alpha_composite(im, (x + cell * zoom + 3, y))
        if names:
            d.text((x, y + cell * zoom), names[i], fill=(230, 230, 220, 255))
    out.save(path)
