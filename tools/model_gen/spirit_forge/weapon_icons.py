"""Draws the six spirit weapons as they lie in a slot: 32 x 32, grip at the lower left, tip at the upper right.

    python3 weapon_icons.py                     writes the layers, their models and empty.png
    python3 weapon_icons.py --look sheet.png    draws every weapon in every Sequence, as the game puts the layers together

The game paints the layers (forge_kit.write_item): layer0 in the colour of the vein, layer1 in that of its heart, layer2 in that of the metal; layer3
keeps its own colours. All layers lie in one plane, so no two may have the same pixel: each weapon is drawn whole on one Page and then taken apart.

    <id>_metal_icon            gray: blade, guard, pommel
    <id>_<hilt>_icon           grip and everything that is never painted; its model shows it together with the metal
    <id>_asleep_icon           the vein, dull
    <id>_awake_icon            the vein, bright and running, and the spirit that leaves the blade; <id>_awake_heart_icon its heart

A new weapon is one function with @weapon: it draws with a Blade, whose places are (t, s): t along the weapon from its middle to the tip, s across it,
negative on the upper left, where the cutting edge is. One step of t or s is one pixel right and one up or down.
"""
import argparse
import math

import numpy as np
from PIL import Image

from forge_kit import HILTS, NS, colours, write_json
from icons import RAMPS, SIZE, Page, look, rgb, save_frames

RAMPS.update({
    'metal': [rgb(c) for c in ('2B2E34', '4A4F58', '6A717B', '8C939D', 'AEB5BE', 'CDD3D9', 'E9EDF1', 'FFFFFF')],
    'leather': [rgb(c) for c in ('20120C', '40241A', '643A22', '86532F', 'A66F43', 'C6935F', 'E3BC8C', 'F7E2C4')],
    'bone': [rgb(c) for c in ('40362A', '71634A', 'A0916C', 'C5B78F', 'DFD4B2', 'F1EAD2', 'FCF9EC', 'FFFFFF')],
    'blaze': [rgb(c) for c in ('5A1F08', '93390A', 'C9620C', 'EE8F18', 'FFBB2C', 'FFDA5E', 'FFF1A0', 'FFFFE4')],
    'black': [rgb(c) for c in ('101114', '1E2024', '2E3136', '42464D', '5B6068', '7B818A', 'A3A9B1', 'D5D9DD')],
    'cloth': [rgb(c) for c in ('2A0810', '52101A', '7E1A22', 'A82A2C', 'CC4438', 'E87A5C', 'F8B494', 'FFE8D8')],
    'wood': [rgb(c) for c in ('1C110E', '35211A', '523424', '704A31', '8E6341', 'AC8057', 'CDA67C', 'EBD0AC')],
})
FRAMES = 8
CHANNEL = 3
MIDDLE = 16


class Blade(Page):
    """A Page that is drawn on along the diagonal."""

    def __init__(self, scale=1.0, middle=(MIDDLE, MIDDLE)):
        super().__init__()
        self.scale, self.middle = scale, middle
        self.channel = False                                               # whether the vein lies in a channel that is dark on both sides
        self.vein, self.heart, self.sparks, self.later = {}, set(), {}, []                 # (x, y): how far along it is; those of it that are its heart; outside

    def at(self, t, s):
        return self.middle[0] + (t + s) * self.scale, self.middle[1] + (s - t) * self.scale

    def ts(self, x, y):
        x, y = (x + .5 - self.middle[0]) / self.scale, (y + .5 - self.middle[1]) / self.scale
        return (x - y) / 2, (x + y) / 2

    def xy(self, points):
        """Places given in pixels of the full size page."""
        return [(self.middle[0] + (x - MIDDLE) * self.scale, self.middle[1] + (y - MIDDLE) * self.scale) for x, y in points]

    def spots(self, t0, t1, left, right=None):
        """Pixels from t0 to t1 between two lines across; left and right are numbers or functions of t."""
        right = right if right is not None else (lambda t, l=left: -l(t)) if callable(left) else -left
        f = lambda v, t: v(t) if callable(v) else v
        return [(x, y) for y in range(SIZE) for x in range(SIZE) for t, s in [self.ts(x, y)] if t0 <= t <= t1 and f(left, t) <= s <= f(right, t)]

    def area(self, points, ramp, step):
        return self.poly([self.at(*p) for p in points], ramp, step)

    def fill(self, spots, ramp, step):
        """step: a number or a function of (t, s)."""
        for x, y in spots:
            self.dot(x, y, ramp, step(*self.ts(x, y)) if callable(step) else step)
        return spots

    def rod(self, points, r, ramp, step, r1=None):
        """A bar along a row of places, r thick on either side, r1 at its end."""
        got = []
        for y in range(SIZE):
            for x in range(SIZE):
                t, s = self.ts(x, y)
                near = None
                for i, ((t0, s0), (t1, s1)) in enumerate(zip(points, points[1:])):
                    k = ((t - t0) * (t1 - t0) + (s - s0) * (s1 - s0)) / max(1e-9, (t1 - t0) ** 2 + (s1 - s0) ** 2)
                    k = max(0, min(1, k))
                    far = math.hypot(t - t0 - k * (t1 - t0), s - s0 - k * (s1 - s0))
                    along = (i + k) / (len(points) - 1)
                    if far <= r + ((r1 if r1 is not None else r) - r) * along and (near is None or far < near):
                        near = far
                if near is not None:
                    got.append((x, y))
        return self.fill(got, ramp, step)

    def disc(self, t, s, r, ramp, step):
        return self.fill([(x, y) for y in range(SIZE) for x in range(SIZE) for a, b in [self.ts(x, y)] if math.hypot(a - t, b - s) <= r], ramp, step)

    def gem(self, *spots):
        """Pixels of the vein somewhere else than in the blade: the first of them is its heart."""
        for i, (x, y) in enumerate(spots):
            self.dot(x, y, 'metal', 2)
            self.vein[x, y] = self.ts(x, y)[0]
            if i == 0:
                self.heart.add((x, y))

    def before(self, part, step=1):
        """Draws a part that stands in front of what is there: a dark seam goes round it."""
        was = dict(self.px)
        self.px = {}
        part()
        new = self.px
        self.px = {**was, **new}
        for x, y in new:
            for o in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                if o in was and o not in new:
                    self.px[o] = (was[o][0], step)
                    self.vein.pop(o, None)
                    self.heart.discard(o)

    def twig(self, t, s, dx, dy, long):
        """A side branch of the vein: straight up or to the right from here."""
        x, y = (math.floor(v) for v in self.at(t, s))
        self.light([(x + dx * i, y + dy * i) for i in range(long)])

    def light(self, spots, heart=()):
        for x, y in spots:
            if (x, y) in self.px:
                self.vein[x, y] = self.ts(x, y)[0]
        self.heart |= {q for q in heart if q in self.vein}

    # the spirit that leaves an awake weapon; it goes only where nothing else is, so it is put in after the outline

    def sliver(self, t, s, long=2):
        """A splinter that floats beside the weapon, its bright end toward the tip."""
        def put():
            x, y = (math.floor(v) for v in self.at(t, s))
            for i in range(long):
                self._free(x + i, y - i, i == long - 1, 255)
        self.later.append(put)

    def feather(self, t, s, side, long=3, lean=0):
        """A tongue that grows out of the edge: side -1 straight up from the upper left edge, side 1 to the right from the lower right one. (t, s): a place
        within the blade beside which it starts. lean: it drifts aside by one pixel after so many."""
        def put():
            x, y = (math.floor(v) for v in self.at(t, s))
            dx, dy = (0, -1) if side < 0 else (1, 0)
            while (x, y) in self.px:
                x, y = x + dx, y + dy
            for i in range(long):
                off = -(i // lean) if lean else 0
                self._free(x + dx * i + (off if side < 0 else 0), y + dy * i + (off if side > 0 else 0), False, 235 - 150 * i // max(1, long - 1))
        self.later.append(put)

    def ghost(self, t0, t1, side, mid=lambda t: 0, alpha=200, far=1, only=None):
        """A second edge of light outside the edge. only: a function of (x, y) that says where."""
        def put():
            had = set(self.px)
            for i in range(far):
                new = [(x, y) for y in range(SIZE) for x in range(SIZE) for t, s in [self.ts(x, y)] if (x, y) not in had and t0 <= t <= t1 and (s - mid(t)) * side > 0 and (only is None or only(x, y))
                       and ((x - side, y) in had or (x, y - side) in had)]
                for q in new:
                    self._free(*q, False, alpha >> i)
                had |= set(new)
        self.later.append(put)

    def wisp(self, points, alpha=230, fade=110, bright=()):
        """A thread of light through these places, weaker toward its ends. bright: the pixels of it (counted from its start) in the colour of the heart."""
        def put():
            spots = []
            for t, s in curve(points, 20):
                q = tuple(math.floor(v) for v in self.at(t, s))
                if q not in spots:
                    spots.append(q)
            for i, q in enumerate(spots):
                k = abs(2 * i / max(1, len(spots) - 1) - 1)
                self._free(*q, i in bright, round(alpha - (alpha - fade) * k ** 2))
        self.later.append(put)

    def _free(self, x, y, bright, alpha):
        if (x, y) not in self.px and (x, y) not in self.sparks and 0 <= x < SIZE and 0 <= y < SIZE:
            self.sparks[x, y] = (bright, alpha)


DRAWN = {}


def weapon(fn):
    DRAWN['spirit_' + fn.__name__] = fn
    return fn


def grip(b, t0, t1, left=-.5, right=1.0):
    """The grip: 'hilt' is the ramp that is swapped for leather, bone or blaze."""
    def step(t, s):
        bright = 5 if s < 0 else 4 if s < .5 else 3 if s < 1 else 2
        return bright if (t - s) % 2.5 >= 1 else bright - 2
    return b.fill(b.spots(t0, t1, left, right), 'hilt', step)


def lit(t, s):
    """A round metal part: light on its upper left."""
    return 6 if s < -1.5 else 5 if s < 0 else 4 if s < 1.5 else 3


def curve(points, n=40):
    """A smooth line through these points (Catmull-Rom)."""
    p = [points[0]] + list(points) + [points[-1]]
    out = []
    for i in range(1, len(p) - 2):
        a, b, c, d = (np.array(q, float) for q in p[i - 1:i + 3])
        for k in np.linspace(0, 1, n, endpoint=i == len(p) - 3):
            out.append(tuple(.5 * (2 * b + (c - a) * k + (2 * a - 5 * b + 4 * c - d) * k ** 2 + (3 * b - a - 3 * c + d) * k ** 3)))
    return out


@weapon
def dagger(b):
    b.channel = True
    half = lambda t: 1.6 + 1.2 * math.sin(max(0, min(1, (t + 3) / 11)) * math.pi * .62) if t < 3.5 else 2.72 - (t - 3.5) * .4
    left, right = lambda t: -half(t), lambda t: half(t) + .5
    b.fill(b.spots(-4, 10, left, right), 'metal', lambda t, s: 7 if s < left(t) + .6 else 5 if s < 0 else 3 if s < right(t) - .6 else 4)
    b.light(b.spots(-3, 6.5, -.5, 1), b.spots(-3, 5, 0, .5))
    b.twig(1, -.5, 0, -1, 3)
    b.twig(2.5, 1, 1, 0, 3)
    grip(b, -9.5, -4.5)

    def guard():
        b.rod([(-.6, -5), (-2.6, -4.6), (-4, -2.8), (-4.3, .25), (-4, 3.3), (-2.6, 5.1), (-.6, 5.5)], .7, 'metal', lambda t, s: 6 if s < -2 else 5 if s < 1 else 3, .45)
    b.before(guard)
    b.fill(b.spots(-9.6, -9.1, -1, 1.5), 'brass', lambda t, s: 6 if s < 0 else 4)
    b.fill(b.spots(-5.6, -5.1, -1, 1.5), 'brass', lambda t, s: 6 if s < 0 else 4)
    b.dots([(11, 19), (12, 19), (13, 20), (13, 21), (11, 20), (12, 21)], 'brass', 5)
    b.gem((12, 20), (11, 21), (12, 19))
    b.before(lambda: b.disc(-11.5, .25, 1.9, 'metal', lit))
    b.gem((4, 27), (5, 27), (4, 28), (5, 28))
    b.wisp([(-1, -5.5), (3, -5.4), (7.5, -4), (10.5, -1.6), (13, 1.5)], bright=range(6, 10))
    b.wisp([(1, 5.2), (4, 5), (7, 3.8)], 170, 90)
    b.sliver(-4.2, -7, 2)
    b.sliver(-3.5, 7.5, 2)


@weapon
def sword(b):
    b.channel = True
    half = lambda t: 2 if t < 9 else 2 - (t - 9) * .4
    left, right = lambda t: -half(t), lambda t: half(t) + .5
    b.fill(b.spots(-5, 14, left, right), 'metal', lambda t, s: 7 if s < left(t) + .4 else 5 if s < 0 else 3 if s < right(t) - .4 else 4)
    b.light(b.spots(-3.5, 10, -.5, 1), b.spots(-3.5, 9, 0, .5))
    b.twig(1, -.5, 0, -1, 3)
    b.twig(4.5, 1, 1, 0, 3)
    b.twig(7.5, -.5, 0, -1, 2)
    grip(b, -11.5, -6)

    def guard():
        b.rod([(-2, -6), (-4, -5), (-5.2, -3), (-5.5, .25), (-5.2, 3.5), (-4, 5.5), (-2, 6.5)], .62, 'metal', lambda t, s: 6 if s < -3 else 5 if s < 1 else 4 if s < 3 else 3)
        b.disc(-2, -6, .6, 'brass', 5)
        b.disc(-2, 6.5, .6, 'brass', 4)
    b.before(guard)
    b.fill(b.spots(-6.9, -6.4, -1, 1.5), 'brass', lambda t, s: 5 if s < 0 else 3)
    b.before(lambda: b.disc(-12.5, .25, 1.55, 'metal', lit))
    b.dots([(10, 20), (12, 22), (11, 20), (12, 21), (10, 22)], 'brass', 5)
    b.gem((11, 21), (10, 21), (11, 22))
    b.gem((3, 28), (4, 28), (3, 29))
    for t in (0, 4, 8):
        b.feather(t, -1, -1)
        b.feather(t + 1, 1, 1)
    b.sliver(-1.5, -7.5, 2)
    b.sliver(-1, 8, 2)


@weapon
def rapier(b):
    thin = 9
    b.fill(b.spots(-6, 15, lambda t: -.5 if t < thin else 0, lambda t: 1 if t < thin else .5), 'metal', lambda t, s: 7 if s < 0 or t > thin and s < .3 else 3 if t < thin else 4)
    b.light(b.spots(-3, 8.5, 0, .5), b.spots(-3, 5, 0, .5))
    grip(b, -11.5, -6.5)
    b.rod([(-6, -2.5), (-7.5, -4.2), (-9.8, -4.3), (-11.6, -2.8), (-12, 0)], .5, 'metal', lambda t, s: 6 if t > -9 else 5)
    b.rod([(-5.4, -3), (-4, -4.6), (-2.6, -5.4)], .5, 'metal', 6)
    b.rod([(-6.5, 3), (-7.6, 4.8), (-7.8, 6)], .5, 'metal', 4)
    b.disc(-2, -5.6, .6, 'brass', 6)
    b.disc(-8, 6.6, .6, 'brass', 5)

    def cup():
        b.fill(b.spots(-5.9, -3.5, lambda t: -3.4 + (t + 5.9) * 1.1, lambda t: 3.9 - (t + 5.9) * 1.1), 'metal', lambda t, s: 7 if s < -1.6 else 5 if s < 0 else 4 if s < 1.6 else 3)
        b.fill(b.spots(-6.5, -6, -3.5, 4), 'brass', lambda t, s: 6 if s < -1 else 5 if s < 2 else 3)
    b.before(cup)
    b.before(lambda: b.disc(-12.5, .25, 1.1, 'metal', lit))
    b.gem(*b.spots(-5, -4, 0, .5))
    b.wisp([(-2.6, -2.5), (-1, -3.2), (.5, -3)], 230, 120)
    b.wisp([(-2.6, 3), (-1, 3.7), (.5, 3.5)], 230, 120)
    for i, t in enumerate((2, 4.5, 7, 9.5)):
        side = -1 if i % 2 else 1
        b.wisp([(t, side * 2.1 + .25), (t + 1.6, side * 2.1 + .25)], 230, 160)


@weapon
def katana(b):
    mid = lambda t: .0135 * (t - 1) ** 2 - 1.5 if t > -6 else -.84 - .19 * (t + 6)    # bends away from its edge
    left = lambda t: mid(t) - 1.3 + max(0, t - 9) ** 2 * .13
    b.fill(b.spots(-5, 13.5, left, lambda t: mid(t) + 1.3), 'metal', lambda t, s: 7 if s < left(t) + .8 else 5 if s < mid(t) - .2 else 2 if s > mid(t) + .8 else 4)
    b.light(b.spots(-4, 10.5, lambda t: mid(t) - .1, lambda t: mid(t) + .8), b.spots(-4, 8.5, lambda t: mid(t) + .2, lambda t: mid(t) + .7))
    b.fill(b.spots(-14, -7, lambda t: mid(t) - .9, lambda t: mid(t) + 1), 'hilt', lambda t, s: (6 if s < mid(t) else 4) if (math.floor(t + .5) + (s < mid(t))) % 2 else 2)
    b.fill(b.spots(-5.6, -4, lambda t: mid(t) - 1.4, lambda t: mid(t) + 1.5), 'brass', lambda t, s: 6 if s < mid(t) - .5 else 5 if s < mid(t) + .5 else 3)
    b.before(lambda: b.fill(b.spots(-7, -6, lambda t: mid(t) - 3, lambda t: mid(t) + 3), 'black', lambda t, s: 6 if s < mid(t) - 1 else 5 if s < mid(t) + 1 else 4))
    b.fill(b.spots(-14.6, -14, lambda t: mid(t) - .9, lambda t: mid(t) + 1), 'black', 4)
    b.ghost(-4, 15, -1, mid)


@weapon
def scythe(b):
    """A long thin shaft and one great crescent to its left; behind the shaft no more than a spur, or it looks like a pickaxe."""
    b.channel = True
    b.fill(b.spots(-13, 4, 0, .5), 'wood', lambda t, s: 5 if s < .5 else 3)
    b.fill(b.spots(-15, -13.5, 0, .5), 'metal', lambda t, s: 6 if s < .5 else 3)
    b.fill(b.spots(-13.4, -12.9, -.5, 1), 'brass', lambda t, s: 6 if s < .5 else 4)
    grip(b, -8.5, -1.5, -.5, .5)
    b.rod([(1.2, .8), (1.5, 2.2)], .4, 'hilt', 4)
    outer = b.xy(curve([(26, 8), (22, 5), (16.5, 3.4), (10.6, 4.9), (5.4, 9.4), (2.2, 15.6), (1.2, 23.4)]))
    inner = b.xy(curve([(1.2, 23.4), (4.6, 16.2), (9, 11.6), (14, 9.3), (18.5, 9.4), (22.4, 11.6)]))

    def blade():
        got = set(b.poly(outer + inner, 'metal', 5))
        for x, y in got:
            if (x, y + 1) not in got or (x + 1, y) not in got:
                b.dot(x, y, 'metal', 7)                                    # the edge, on its inside
            elif (x, y - 1) not in got:
                b.dot(x, y, 'metal', 3)                                    # the back
    b.before(blade)
    vein = b.xy(curve([(23, 8.5), (19.5, 6.9), (15.5, 6.3), (11, 7.7), (7, 11.2), (4, 16.4)], 12))
    line = []
    for (x0, y0), (x1, y1) in zip(vein, vein[1:]):
        line += b.line(*(math.floor(v) for v in (x0, y0, x1, y1)), 'metal', 3)
    b.light(line, line[:-8])
    for x, y in ((19, 7), (15, 7), (11, 8), (7, 12)):
        b.light([(x - i // 2, y + i) for i in range(2)])

    def head():
        b.fill(b.spots(4.5, 9.5, 0, .5), 'black', lambda t, s: 6 if s < .5 else 4)
        b.fill(b.spots(4, 4.5, -.5, 1), 'brass', lambda t, s: 6 if s < .5 else 4)
        b.fill(b.spots(9, 9.5, -.5, 1), 'brass', lambda t, s: 6 if s < .5 else 4)
        b.fill(b.spots(9.6, 10.6, 0, .5), 'metal', lambda t, s: 6 if s < .5 else 4)
    b.before(head)
    b.gem((23, 9), (22, 9), (22, 8), (23, 8))
    b.ghost(-20, 20, 1, lambda t: -99, only=lambda x, y: x < 18 and y > 9 and x + y < 27)
    for x, y, long in ((5, 10, 3), (8, 7, 4), (12, 5, 3), (16, 5, 2), (20, 5, 3)):
        b.feather(*b.ts(x, y), -1, long, 2)


@weapon
def spear(b):
    b.fill(b.spots(-13, 2, -.5, .5), 'cloth', lambda t, s: 4 if s < 0 else 3 if s < .5 else 2)
    b.fill(b.spots(-15, -13, -.5, .5), 'metal', lambda t, s: 6 if s < 0 else 4)
    b.fill(b.spots(-13.1, -12.4, -1, 1), 'brass', lambda t, s: 6 if s < 0 else 4)
    grip(b, -7.5, -1, -.5, .5)
    half = lambda t: .9 + 1.1 * math.sin(max(0, min(1, (t - 4) / 3.5)) * math.pi / 2) if t < 7.5 else 2 - (t - 7.5) * .27
    left, right = lambda t: -half(t), lambda t: half(t) + .5
    b.fill(b.spots(4, 14.5, left, right), 'metal', lambda t, s: 7 if s < left(t) + .7 else 5 if s < 0 else 3 if s < right(t) - .7 else 5)
    b.light(b.spots(5, 11, -.5, 1), b.spots(5, 10, 0, .5))

    def wings():
        b.rod([(3.6, -1), (3.8, -2.6), (5.2, -3.6)], .5, 'metal', lambda t, s: 6, .4)
        b.rod([(3.6, 1.5), (3.8, 3.1), (5.2, 4.1)], .5, 'metal', lambda t, s: 4, .4)
        b.fill(b.spots(2.5, 3.9, -.5, 1), 'black', lambda t, s: 6 if s < 0 else 5 if s < 1 else 3)
        b.fill(b.spots(4, 4.5, -1, 1.5), 'brass', lambda t, s: 6 if s < 0 else 4)
    b.before(wings)
    b.fill(b.spots(1.8, 2.4, -1, 1), 'brass', lambda t, s: 6 if s < 0 else 4)
    strand = {-3: .4, -2: -.6, -1: -1.1, 0: -1.6, 1: -1.1, 2: -1.6, 3: -.1}                     # a tuft of hair, its strands of unequal length
    b.fill([q for q in b.spots(-2, 1.7, -1.5, 1.5) if b.ts(*q)[0] >= strand[round(b.ts(*q)[1] * 2)]], 'page', lambda t, s: 6 if s < 0 else 5 if s < .5 else 4 if s < 1 else 3)
    b.gem((19, 13), (18, 13))
    b.wisp([(6.6, -4.3), (9, -4), (11.6, -2.7)], 240, 110, bright=(3, 4))
    b.wisp([(6.6, 4.8), (9, 4.5), (11.6, 3.2)], 240, 110, bright=(3, 4))
    b.feather(12.5, -.5, -1, 2)
    b.feather(12.5, .5, 1, 2)


@weapon
def shuriken(b):
    for dt, ds in ((1, 0), (-1, 0), (0, 1), (0, -1)):                        # a star of four points: along the diagonals of the slot and across them
        across = lambda k, w: (k * dt + w * ds, k * ds + w * dt)
        b.area([across(1.5, -4.2), across(13, 0), across(1.5, 4.2)], 'metal', 5 if ds < 0 or dt > 0 else 3)
        b.rod([across(3, 0), across(10.5, 0)], .45, 'metal', lambda t, s: 7, .3)
    b.disc(0, 0, 3.6, 'metal', lit)
    b.disc(0, 0, 1.9, 'hilt', lit)
    for lo, hi in ((3.5, 9), (-9, -3.5)):                                     # a line of light along every point, and the eye
        b.light(b.spots(lo, hi, -.5, .5))
        b.light(b.spots(-.5, .5, lo, hi))
    b.light(b.spots(-.6, .6, -.6, .6), b.spots(-.1, .6, -.1, .6))


def draw(id, scale=1.0, middle=(MIDDLE, MIDDLE), outline=True):
    """The whole weapon on one Page. scale: smaller, for its blueprint."""
    b = Blade(scale, middle)
    DRAWN[id](b)
    for x, y in list(b.vein):                                              # the channel it lies in: dark, so that a pale vein shows on pale steel too
        for o in ((x + 1, y), (x, y + 1)) + (((x - 1, y), (x, y - 1)) if b.channel else ()):
            if o not in b.vein and b.px.get(o, ('', 0))[0] == 'metal' and b.px[o][1] < 7:
                b.px[o] = ('metal', min(CHANNEL, b.px[o][1]))
    if outline:
        b.outline()
        for put in b.later:
            put()
    return b


def layers(id, hilt='leather', awake=True, frame=0):
    """{layer number: picture}, as the model has them."""
    b = draw(id)
    out = {n: np.zeros((SIZE, SIZE, 4), np.uint8) for n in range(4)}
    for (x, y), (ramp, step) in b.px.items():
        if (x, y) in b.vein:
            continue
        if ramp == 'metal':
            out[2][y, x] = (*RAMPS[ramp][step], 255)
        else:
            out[3][y, x] = (*RAMPS[hilt if ramp == 'hilt' else ramp][step], 255)
    for (x, y), t in b.vein.items():
        heart = (x, y) in b.heart
        if not awake:
            g = 92 if heart else 138
            out[0][y, x] = (g, g, g, 255)
        else:
            k = .5 + .5 * math.cos(math.tau * (t / 12 - frame / FRAMES))
            g = round(255 * (.8 + .2 * k))
            out[1 if heart else 0][y, x] = (g, g, g, 255)
    if awake:
        for (x, y), (bright, alpha) in b.sparks.items():
            out[1 if bright else 0][y, x] = (255, 255, 255, alpha)
    return {n: Image.fromarray(a) for n, a in out.items()}


def shown(id, sequence, hilt='leather', awake=True, frame=0, metal=None):
    """As the game shows it: every layer times its colour."""
    out = Image.new('RGBA', (SIZE, SIZE))
    tints = colours(sequence, metal) + ['FFFFFF']
    for n, im in layers(id, hilt, awake, frame).items():
        a = np.asarray(im).astype(float)
        a[..., :3] *= np.array(rgb(tints[n])) / 255
        out.alpha_composite(Image.fromarray(a.round().astype(np.uint8)))
    return out


# ---- files

def write():
    """Every weapon: its layers as textures, and the models that forge_kit.write_item's items/<id>.json refers to."""
    at = lambda name: f'item/spirit_forge/{name}'
    empty = f'{NS}:{at("empty")}'
    save_frames(at('empty'), [Image.new('RGBA', (SIZE, SIZE))])

    def model(name, *of):
        """of: the picture of layer 0, 1, ...; None where there is nothing."""
        write_json(f'models/{at(name)}.json', {'parent': 'minecraft:item/generated', 'textures': {f'layer{i}': f'{NS}:{at(t)}' if t else empty for i, t in enumerate(of)}})

    for id in DRAWN:
        for hilt in HILTS:
            save_frames(at(f'{id}_{hilt}_icon'), [layers(id, hilt)[3]])
            model(f'{id}_{hilt}_icon', None, None, f'{id}_metal_icon', f'{id}_{hilt}_icon')
        save_frames(at(f'{id}_metal_icon'), [layers(id)[2]])
        save_frames(at(f'{id}_asleep_icon'), [layers(id, awake=False)[0]])
        model(f'{id}_asleep_icon', f'{id}_asleep_icon')
        moving = [layers(id, frame=f) for f in range(FRAMES)]
        save_frames(at(f'{id}_awake_icon'), [m[0] for m in moving], 2)
        save_frames(at(f'{id}_awake_heart_icon'), [m[1] for m in moving], 2)
        model(f'{id}_awake_icon', f'{id}_awake_icon', f'{id}_awake_heart_icon')
    return len(DRAWN)


if __name__ == '__main__':
    a = argparse.ArgumentParser()
    a.add_argument('--look', metavar='FILE', help='draw a sheet instead of writing')
    o = a.parse_args()
    if o.look:
        look([(f'{id}: asleep (leather, bone, blaze), then awake, Sequence 9 to 0', [shown(id, n, h, False) for n, h in ((9, 'leather'), (5, 'bone'), (2, 'blaze'))]
               + [shown(id, n, HILTS[(9 - n) % 3]) for n in range(9, -1, -1)]) for id in DRAWN], o.look, 4)
    else:
        print(write(), 'weapons')
