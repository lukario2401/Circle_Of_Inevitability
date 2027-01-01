"""Draws the item pictures of the Spirit Forge: spirit shards and ingots of every Sequence, the blueprints, the forging books.

    python3 icons.py                     writes textures/item/spirit_forge, models/item/spirit_forge and items
    python3 icons.py --look sheet.png    draws them all on one page instead, in slots and large

Everything is a table. A new Sequence: one line in SHARDS and one in INGOTS (its colours come from forge_kit.VEINS and CORES, its metal from metal_of).
A new weapon's blueprint: one line in BLUEPRINTS. A new book: one line in BOOKS and its emblem.

A picture is a Page of 32 x 32 pixels. A pixel holds the name of a ramp and a step on it (0 the outline .. 7 white), never a colour, so light,
shade and shimmer stay on the ramps and no stray colour gets in. Light comes from the upper left. x to the right, y down; shapes are given in
pixels and filled hard, without smoothing.
"""
import argparse
import colorsys
import math
import os

import numpy as np
from PIL import Image, ImageDraw

from forge_kit import ASSETS, CORES, NS, VEINS, metal_of, write_json

SIZE = 32


# ---- colours

def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def mix(a, b, t):
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


def ramp_of(vein, core):
    """Eight steps from a dark outline to white. Shadows turn toward violet (cold colours) or wine red (warm ones) and get fuller."""
    vein, core = rgb(vein), rgb(core)
    h, s, v = colorsys.rgb_to_hsv(*(c / 255 for c in vein))
    warm = h < .2 or h > .93
    goal = .97 if warm else .72
    out = []
    for turn, full, dark in ((.62, .42, .20), (.42, .46, .36), (.24, .40, .55), (.10, .22, .78)):
        d = (goal - h + .5) % 1 - .5
        c = colorsys.hsv_to_rgb((h + d * turn) % 1, min(1, s + (.95 - s) * full * (1 if s > .3 else .62)), v * dark)
        out.append(tuple(round(x * 255) for x in c))
    return out + [vein, mix(vein, core, .55), core, (255, 255, 255)]


RAMPS = {
    'iron': [rgb(c) for c in ('23252E', '3E424F', '5A606D', '7C838F', '9FA6AF', 'C3C9CE', 'E2E7E9', 'FFFFFF')],
    'diamond': [rgb(c) for c in ('0E2A3A', '17505E', '1F7C84', '2FA9A6', '53CFC4', '8BEADB', 'C6FAEE', 'FFFFFF')],
    'netherite': [rgb(c) for c in ('140F14', '231C22', '332A30', '453A3F', '5A4D51', '74666A', '9A8A8B', 'C9BBB6')],
    'brass': [rgb(c) for c in ('2E1A14', '573218', '85551D', 'B07F28', 'D6A83C', 'EFCB62', 'FCE9A2', 'FFFBE0')],
    'page': [rgb(c) for c in ('4A3524', '7D6344', 'A88D64', 'C9B186', 'E0CEA4', 'F0E4C2', 'FBF5DF', 'FFFFFF')],
    'print': [rgb(c) for c in ('0E1A38', '16295A', '1F3C7A', '294A8B', '3E6CB4', '7FA6DA', 'C5DDF6', 'FFFFFF')],
    'wax': [rgb(c) for c in ('32070F', '5E0E18', '8C1A20', 'B92C2A', 'DB4A38', 'F0785A', 'FFB294', 'FFFFFF')],
    'silver': [rgb(c) for c in ('1C2230', '353F52', '55627A', '7C8BA2', 'A6B4C6', 'CBD6E2', 'E9F0F6', 'FFFFFF')],
}
RAMPS.update({f'vein{n}': ramp_of(VEINS[n], CORES[n]) for n in VEINS})
RAMPS['vein0'][:4] = [rgb(c) for c in ('38201A', '8A5A2C', 'C99A4E', 'F0CE84')]      # white has no colour of its own to shade with: gold


# ---- the page

class Page:
    def __init__(self, size=SIZE):
        self.size = size
        self.px = {}                                                       # (x, y): (ramp, step)
        self.glow = {}                                                     # (x, y): (colour, alpha), only where nothing else is

    def copy(self):
        p = Page(self.size)
        p.px, p.glow = dict(self.px), dict(self.glow)
        return p

    def dot(self, x, y, ramp, step):
        if 0 <= x < self.size and 0 <= y < self.size:
            self.px[x, y] = (ramp, max(0, min(7, step)))

    def dots(self, spots, ramp, step):
        for x, y in spots:
            self.dot(x, y, ramp, step)

    def inside(self, points):
        """The pixels whose middle lies within the outline."""
        xs, ys = [p[0] for p in points], [p[1] for p in points]
        out = []
        for y in range(max(0, math.floor(min(ys))), min(self.size, math.ceil(max(ys)) + 1)):
            for x in range(max(0, math.floor(min(xs))), min(self.size, math.ceil(max(xs)) + 1)):
                cx, cy, hit = x + .5, y + .5, False
                for (x0, y0), (x1, y1) in zip(points, list(points[1:]) + [points[0]]):
                    if (y0 > cy) != (y1 > cy) and cx < (x1 - x0) * (cy - y0) / (y1 - y0) + x0:
                        hit = not hit
                if hit:
                    out.append((x, y))
        return out

    def poly(self, points, ramp, step):
        spots = self.inside(points)
        self.dots(spots, ramp, step)
        return spots

    def line(self, x0, y0, x1, y1, ramp, step, only=None):
        """From pixel to pixel. only: nothing outside these."""
        out = []
        n = max(abs(x1 - x0), abs(y1 - y0), 1)
        for i in range(n + 1):
            x, y = round(x0 + (x1 - x0) * i / n), round(y0 + (y1 - y0) * i / n)
            if only is None or (x, y) in only:
                self.dot(x, y, ramp, step)
                out.append((x, y))
        return out

    def map(self, x, y, rows, key):
        """A little drawing in letters, its upper left at (x, y). key: letter -> (ramp, step)."""
        for j, row in enumerate(rows):
            for i, c in enumerate(row):
                if c in key:
                    self.dot(x + i, y + j, *key[c])

    def lift(self, spots, by):
        for s in spots:
            if s in self.px and self.px[s][1] > 0:
                r, k = self.px[s]
                self.px[s] = (r, max(1, min(7, k + by)))

    def tidy(self, keep=()):
        """Takes away pixels that hang on by one side only, except near these points."""
        for x, y in list(self.px):
            if sum((x + dx, y + dy) in self.px for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))) < 2 and all(math.hypot(x + .5 - a, y + .5 - b) > 2 for a, b in keep):
                del self.px[x, y]

    def outline(self, ramp=None, step=0, corners=False, skip=()):
        """A dark line round everything, in the ramp of what it goes round."""
        new = {}
        near = [(1, 0), (-1, 0), (0, 1), (0, -1)] + ([(1, 1), (-1, 1), (1, -1), (-1, -1)] if corners else [])
        for y in range(self.size):
            for x in range(self.size):
                if (x, y) in self.px:
                    continue
                for dx, dy in near:
                    hit = self.px.get((x + dx, y + dy))
                    if hit and (x + dx, y + dy) not in skip:
                        new[x, y] = (ramp or hit[0], step)
                        break
        self.px.update(new)

    def shine(self, ramp, rings=((1, 110), (2, 55)), step=4, around=None):
        """A soft light round the picture (or round 'around'), outside it only."""
        have = set(around if around is not None else self.px)
        done = set(have)
        for far, alpha in rings:
            new = {(x + dx, y + dy) for x, y in done for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))} - done
            for s in new:
                if s not in self.px and 0 <= s[0] < self.size and 0 <= s[1] < self.size and alpha > self.glow.get(s, (0, 0))[1]:
                    self.glow[s] = (RAMPS[ramp][step], alpha)
            done |= new

    def image(self):
        out = Image.new('RGBA', (self.size, self.size))
        for s, (c, a) in self.glow.items():
            if s not in self.px:
                out.putpixel(s, (*c, a))
        for s, (r, k) in self.px.items():
            out.putpixel(s, (*RAMPS[r][k], 255))
        return out


def shimmer(page, ramps, frames=12, hearts=(), wide=2.2):
    """A band of light that wanders over the picture, lower left to upper right, then a rest; the hearts breathe. Only colours change."""
    out = []
    for f in range(frames):
        p = page.copy()
        at = -6 + f * (2 * page.size + 20) / frames
        p.lift([(x, y) for (x, y), (r, _) in page.px.items() if r in ramps and abs(x + (page.size - y) * 1.0 - at) < wide], 1)
        if math.cos(math.tau * f / frames) < -.3:
            p.lift(hearts, 1)
        out.append(p.image())
    return out


# ---- shards

def crystal(page, ramp, base, tip, wide, step=4, point=.95, root=.5, lean=0.0):
    """A six-sided crystal: three faces seen, each with its cut at the point and at the root. point, root: how long those cuts are, in widths.
    lean: how far the point stands off the middle (-1 .. 1)."""
    (bx, by), (tx, ty) = base, tip
    far = math.hypot(tx - bx, ty - by)
    ux, uy = (tx - bx) / far, (ty - by) / far                              # along it
    nx, ny = -uy, ux                                                       # across it
    if nx < 0:
        nx, ny = -nx, -ny
    at = lambda along, across: (bx + ux * along + nx * across, by + uy * along + ny * across)
    w = wide / 2
    top, low = far - wide * point, wide * root
    up = nx * .6 + ny * .8 < .75                                           # its left side looks at the light; if not, its upper one does
    a, b = -w * .3, w * .38                                                # the two long edges
    left, mid, right = (step + 1, step, step - 2) if up else (step - 1, step + 1, step - 1)
    apex, heel = at(far, lean * w), at(0, lean * w * .4)
    for pts, k in (
            ([at(low, -w), at(top, -w), at(top - w * .45, a), at(low + w * .4, a)], left),
            ([at(low + w * .4, a), at(top - w * .45, a), at(top - w * .1, b), at(low + w * .2, b)], mid),
            ([at(low + w * .2, b), at(top - w * .1, b), at(top + w * .1, w), at(low, w)], right),
            ([at(top, -w), apex, at(top - w * .45, a)], left + 1),
            ([at(top - w * .45, a), apex, at(top - w * .1, b)], mid + 2),
            ([at(top - w * .1, b), apex, at(top + w * .1, w)], right + 1),
            ([at(low, -w), heel, at(low + w * .4, a)], left - 1),
            ([at(low + w * .4, a), heel, at(low + w * .2, b)], mid - 1),
            ([at(low + w * .2, b), heel, at(low, w)], right - 1)):
        page.poly(pts, ramp, k)


BITS = {                                                                   # loose splinters that float round the great ones
    'gem': ['.6.', '654', '.3.'],
    'long': ['.6.', '.5.', '654', '.43', '.3.'],
}


def loose(page, ramp, kind, x, y):
    for j, row in enumerate(BITS[kind]):
        for i, c in enumerate(row):
            if c != '.':
                page.dot(x + i, y + j, ramp, int(c))


# Sequence: crystals (base, tip, width, step, lean) from back to front. Above Sequence 4 also: bits (kind, x, y), heart (x, y, size) the light within,
# ring (x, y, rx, ry) a hoop of light round its middle, shine: light outside it. root: how pointed the lower ends are
SHARDS = {
    9: dict(crystals=[((9, 25), (21, 8), 7, 3, .6)], chips=[(11, 23), (12, 24), (12, 23), (11, 24), (10, 24), (19, 16), (18, 17)]),
    8: dict(crystals=[((15, 24), (24, 15), 5, 3, 0), ((12, 25), (16, 7), 7, 4, .4)]),
    7: dict(crystals=[((12, 24), (6, 12), 5, 3, 0), ((16, 25), (26, 14), 5, 3, 0), ((13, 27), (18, 5), 7, 4, .4)]),
    6: dict(crystals=[((13, 24), (6, 8), 6, 3, 0), ((17, 24), (28, 11), 6, 3, 0), ((14, 28), (19, 2), 8, 4, .4), ((15, 28), (26, 21), 5, 4, 0)]),
    5: dict(crystals=[((14, 22), (9, 3), 6, 3, 0), ((17, 23), (26, 6), 6, 3, 0), ((14, 25), (2, 15), 6, 3, 0), ((14, 28), (18, 1), 8, 4, .4), ((15, 28), (28, 19), 6, 4, 0)]),
    4: dict(crystals=[((14, 21), (8, 2), 6, 3, 0), ((18, 21), (25, 3), 6, 3, 0), ((13, 23), (2, 10), 6, 3, 0), ((19, 24), (30, 11), 6, 3, 0),
                      ((15, 29), (17, 0), 9, 4, .3), ((13, 29), (4, 20), 6, 4, 0), ((17, 29), (28, 21), 6, 4, 0)]),
    3: dict(crystals=[((14, 24), (4, 10), 5, 3, 0), ((18, 24), (28, 10), 5, 3, 0), ((14, 28), (5, 21), 5, 3, 0), ((18, 28), (27, 21), 5, 3, 0), ((16, 31), (16, 1), 10, 4, 0)],
            bits=[('gem', 7, 3), ('gem', 22, 3)], heart=(16, 14, 4), root=1, shine=1),
    2: dict(crystals=[((15, 22), (9, 1), 5, 3, 0), ((17, 22), (23, 1), 5, 3, 0), ((14, 25), (3, 7), 6, 3, 0), ((18, 25), (29, 7), 6, 3, 0), ((16, 31), (16, 4), 10, 4, 0)],
            bits=[('long', 2, 16), ('long', 27, 16), ('gem', 7, 25), ('gem', 22, 25)], heart=(16, 17, 5), root=1, shine=2),
    1: dict(crystals=[((16, 16), (7, 6), 6, 3, 0), ((16, 16), (25, 6), 6, 3, 0), ((16, 17), (7, 26), 6, 3, 0), ((16, 17), (25, 26), 6, 2, 0), ((18, 16), (1, 16), 6, 3, 0),
                      ((14, 16), (31, 16), 6, 3, 0), ((16, 31), (16, 1), 9, 4, 0)],
            bits=[('gem', 2, 2), ('gem', 27, 2), ('gem', 2, 27), ('gem', 27, 27)], heart=(16, 15, 5), root=1, shine=2),
    0: dict(crystals=[((16, 31), (16, 1), 12, 4, 0)],
            bits=[('long', 4, 4), ('long', 25, 4), ('gem', 4, 24), ('gem', 25, 24)], ring=(15.5, 16, 14, 4.5), heart=(16, 13, 4), root=1, shine=2),
}


def hoop(x, y, rx, ry):
    """The pixels of a ring seen from above: (back half, front half)."""
    back, front = [], []
    for i in range(720):
        a = math.tau * i / 720
        spot = (round(x + math.cos(a) * rx), round(y + math.sin(a) * ry))
        half = front if math.sin(a) >= 0 else back
        if spot not in half:
            half.append(spot)
    return back, front


def shard(n):
    p, r, s = Page(), f'vein{n}', SHARDS[n]
    back, front = hoop(*s['ring']) if 'ring' in s else ((), ())
    p.dots(back, 'vein1', 2)
    for b, t, w, k, lean in s['crystals']:
        before = set(p.px)
        q = Page()
        crystal(q, r, b, t, w, k, lean=lean, root=s.get('root', .5))
        for x, y in q.px:                                                  # a dark seam where one stands before another
            for o in ((x + 1, y), (x - 1, y), (x, y - 1)):
                if o in before and o not in q.px:
                    p.px[o] = (r, 1)
        p.px.update(q.px)
    for spot in s.get('chips', ()):
        p.px.pop(spot, None)
    p.tidy([t for _, t, *_ in s['crystals']])
    hearts = []
    if 'heart' in s:
        x, y, big = s['heart']
        far = lambda q: abs(q[0] + .5 - x) * 1.5 + abs(q[1] + .5 - y) * .8
        hearts = [q for q in p.px if far(q) < big]
        p.lift(hearts, 1)
        p.lift([q for q in hearts if far(q) < big * .6], 2)
    if front:
        p.dots([(x, y + 1) for x, y in front], r, 1)
        p.dots(front, 'vein1', 4)
        p.dots([f for f in front if f[0] < 14], 'vein1', 6)
    for kind, x, y in s.get('bits', ()):
        loose(p, r, kind, x, y)
    p.outline()
    if 'shine' in s:
        p.shine(r, ((1, 120), (1, 60))[:s['shine']])
    return shimmer(p, (r,), hearts=hearts) if n <= 3 else [p.image()]


# ---- ingots

ACROSS, ALONG, HIGH = (10, 5), (18, -9), 7                                 # the bar lies to the upper right, as the game's own ingots do
CORNER = 2                                                                 # where its left corner is
TAPER = .12


def place(low, u, v, h):
    """Where a spot of the bar is on the page. low: the height of its left corner. u: along it, v: across it (0 the far side, 1 the near one),
    h: 0 the floor, 1 its top."""
    u, v = .5 + (u - .5) * (1 - TAPER * h), .5 + (v - .5) * (1 - TAPER * 1.3 * h)
    return CORNER + ACROSS[0] * v + ALONG[0] * u, low + ACROSS[1] * v + ALONG[1] * u - HIGH * h


DIGITS = {c: rows.split() for c, rows in {
    0: '### #.# #.# #.# ###', 1: '.#. ##. .#. .#. ###', 2: '### ..# ### #.. ###', 3: '### ..# .## ..# ###', 4: '#.# #.# ### ..# ..#',
    5: '### #.. ### ..# ###', 6: '### #.. ### #.# ###', 7: '### ..# ..# .#. .#.', 8: '### #.# ### #.# ###', 9: '### #.# ### ..# ###'}.items()}

# the vein, in the order in which it grows: lines over the top (u, v, 1), and down the near side (u, 1, h)
NERVE = [
    [(.0, .55, 1), (.28, .36, 1), (.6, .62, 1), (.82, .4, 1), (1, .5, 1)],
    [(.6, .62, 1), (.64, 1, 1), (.62, 1, .2)],
    [(.28, .36, 1), (.36, .0, 1)],
    [(.82, .4, 1), (.93, 1, 1), (.91, 1, .25)],
    [(.63, 1, .65), (.76, 1, .15)],
    [(.82, .4, 1), (.78, .0, 1)],
    [(.28, .36, 1), (.33, 1, 1), (.32, 1, .3)],
    [(.32, 1, .7), (.19, 1, .2)],
    [(.32, 1, .6), (.44, 1, .15)],
    [(.28, .36, 1), (.12, .0, 1)],
]
# Sequence: how many lines of the nerve, step of its light, whether it lights the metal beside it, whether its knots are bright,
# crystals that break through (u, v, tip dx, dy, width), loose bits, shine
INGOTS = {
    9: (1, 3, 0, 0, [], [], 0),
    8: (2, 4, 0, 0, [], [], 0),
    7: (3, 4, 0, 1, [], [], 0),
    6: (4, 4, 1, 0, [], [], 0),
    5: (5, 5, 1, 1, [], [], 0),
    4: (7, 5, 1, 1, [], [], 0),
    3: (8, 5, 1, 1, [(.72, .36, 2, -9, 5)], [], 1),
    2: (9, 5, 1, 1, [(.78, .36, 4, -7, 5), (.5, .36, -1, -10, 5)], [], 1),
    1: (9, 5, 1, 1, [(.84, .36, 4, -6, 5), (.28, .4, -4, -7, 5), (.55, .4, 1, -12, 6)], [], 2),
    0: (10, 6, 1, 1, [(.84, .36, 4, -6, 5), (.28, .4, -4, -7, 5), (.55, .4, 1, -12, 6)], [('gem', 2, 7), ('gem', 7, 2), ('gem', 26, 3)], 2),
}


def ingot(n):
    p, v, metal = Page(), f'vein{n}', metal_of(n)
    lines, step, cast, knots, grown, bits, shine = INGOTS[n]
    bar = lambda u, v, h: place(22 if grown else 19, u, v, h)              # lower when something stands on it
    top = set(p.poly([bar(0, 0, 1), bar(1, 0, 1), bar(1, 1, 1), bar(0, 1, 1)], metal, 5))
    end = set(p.poly([bar(0, 0, 0), bar(0, 0, 1), bar(0, 1, 1), bar(0, 1, 0)], metal, 4))
    side = set(p.poly([bar(0, 1, 0), bar(0, 1, 1), bar(1, 1, 1), bar(1, 1, 0)], metal, 2))
    p.tidy()
    top -= side | end
    end -= side
    for x, y in top:                                                       # the edges of the top catch the light
        if (x, y + 1) in side or (x, y + 1) in end or (x, y - 1) not in top:
            p.dot(x, y, metal, 6)
    for x, y in side | end:                                                # darker toward the floor
        if (x, y + 1) not in p.px:
            p.lift([(x, y)], -1)
        elif (x, y) in end and (x + 1, y) in side:
            p.dot(x, y, metal, 5)
    spots, joints = [], []
    for path in NERVE[:lines]:
        for a, b in zip(path, path[1:]):
            (x0, y0), (x1, y1) = bar(*a), bar(*b)
            got = p.line(*(math.floor(c) for c in (x0, y0, x1, y1)), v, step, only=top | side)
            spots += got
            joints += got[:1]
    lit = set(spots)
    if cast:
        for x, y in lit:
            for o in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                if o not in lit and o in side:
                    p.dot(*o, v, 1)
                elif o not in lit and o in top and o[1] > y:
                    p.dot(*o, v, 3)
    else:
        for x, y in lit:
            if (x, y + 1) in top and (x, y + 1) not in lit:
                p.dot(x, y + 1, metal, 4)
    p.lift([q for q in lit if q in side], -1)
    if knots:
        p.lift(joints, 1)
    x, y = (math.floor(c) for c in bar(0, .5, .5))                         # the Sequence, stamped into its end
    for i in range(-2, 3):
        for j in range(-3, 4):
            p.dot(x + i, y + j + (i + 2) // 2 - 1, metal, 1)
    for j, row in enumerate(DIGITS[n]):
        for i, c in enumerate(row):
            if c == '#':
                p.dot(x - 1 + i, y - 2 + j, v, max(5, step))
    for u, w, dx, dy, wide in grown:
        a, b = bar(u, w, 1)
        q = Page()
        crystal(q, v, (a, b + 2), (a + dx, b + dy), wide, 4, root=.3)
        for x, y in q.px:
            for o in ((x + 1, y), (x - 1, y), (x, y + 1)):
                if o in p.px and o not in q.px:
                    p.px[o] = (v, 1)
        p.px.update(q.px)
    for kind, x, y in bits:
        loose(p, v, kind, x, y)
    p.outline()
    if shine:
        p.shine(v, ((1, 120), (1, 60))[:shine])
    return shimmer(p, (v,), hearts=spots) if n <= 3 else [p.image()]


# ---- books

EMBLEMS = {                                                                # letters: see BOOKS
    'flame': [
        '......a.....',
        '.....aa.....',
        '....aba.....',
        '....abba..a.',
        '.a..abba.aa.',
        '.aa.abbbaba.',
        '.abaabbbbba.',
        'abbbbbcbbbba',
        'abbbbccbbbba',
        'abbbcccdcbba',
        'abbbcddcccba',
        '.abbcdddcba.',
        '.aabcddccaa.',
        '..aabccbaa..',
        '....aaaa....'],
    'anvil': [
        '......e.......',
        '...e..e..e....',
        '....e...e.....',
        '..............',
        'ddddddddddd...',
        'cccccccccccddd',
        '.bbbbbbbbbbcc.',
        '...bbbbbbbb...',
        '.....bccb.....',
        '.....abcb.....',
        '....abbccb....',
        '...abbbbccb...',
        '...aaabbbbb...'],
    'drop': [
        '......b......',
        '......b......',
        '.....bcb.....',
        '.....bcb.....',
        '....bccbb....',
        '....bdcbb....',
        '....bdccb....',
        '.....bbb.....',
        '.............',
        '...dd....dd..',
        '..dccd..dccd.',
        'ddcbbcddcbbcd',
        'ccbbbbccbbbbc',
        'bbbbabbbbabbb',
        '.bbaabbbaabb.',
        '...bbbbbbb...'],
    'eye': [
        '.......c.......',
        '...c...c...c...',
        '....c.....c....',
        '.....ccccc.....',
        '...ccdddddcc...',
        '..cdddeeeddddc.',
        '.cdddeefeedddc.',
        'cdddeeffgeedddc',
        '.cdddeeffeedddc',
        '..cdddeeeddddc.',
        '...bbdddddbb...',
        '.....bbbbb.....',
        '....b.....b....',
        '...b...b...b...',
        '.......b.......'],
}
# name: leather, its metal, emblem, letters of the emblem -> (ramp, step), clasps (rows), what the corners are like (size), ribbon
BOOKS = {
    'fire': ('8E2A20', 'brass', 'flame', {'a': ('wax', 4), 'b': ('vein1', 4), 'c': ('vein1', 6), 'd': ('brass', 7)}, (13,), 4, 'vein1'),
    'anvil': ('4C4F5E', 'silver', 'anvil', {'a': ('silver', 2), 'b': ('silver', 3), 'c': ('silver', 5), 'd': ('silver', 7), 'e': ('vein1', 5)}, (8, 19), 5, 'wax'),
    'basin': ('1C6C7E', 'silver', 'drop', {'a': ('vein6', 3), 'b': ('vein6', 5), 'c': ('vein6', 6), 'd': ('vein6', 7)}, (14,), 3, 'silver'),
    'waking': ('52307E', 'brass', 'eye', {'b': ('brass', 3), 'c': ('brass', 5), 'd': ('page', 6), 'e': ('vein4', 3), 'f': ('vein4', 0), 'g': ('vein4', 7)}, (7, 20), 3, 'vein3'),
}


def book(name):
    colour, metal, emblem, key, clasps, corner, ribbon = BOOKS[name]
    RAMPS['leather'] = ramp_of(colour, '%02X%02X%02X' % mix(rgb(colour), (255, 226, 190), .55))
    p, L = Page(), 'leather'
    box = lambda x0, y0, x1, y1, r, k: [p.dot(x, y, r, k) for y in range(y0, y1 + 1) for x in range(x0, x1 + 1)]
    box(6, 4, 27, 29, L, 2)                                                # the cover behind
    box(6, 4, 26, 28, 'page', 5)                                           # the leaves, seen at the right and below
    for y in range(4, 28, 2):
        p.dot(26, y, 'page', 3)
    for x in range(7, 27):
        p.dot(x, 28, 'page', 3 if x % 3 == 0 else 4)
    p.dots([(25, y) for y in range(4, 28)] + [(x, 27) for x in range(6, 26)], 'page', 2)
    box(5, 2, 24, 26, L, 4)                                                # the cover
    box(5, 2, 24, 2, L, 5)
    box(5, 26, 24, 26, L, 3)
    box(24, 3, 24, 26, L, 3)
    box(3, 3, 3, 27, L, 2)                                                 # its back, rounded, with raised bands
    box(4, 2, 4, 27, L, 4)
    box(5, 2, 5, 27, L, 3)
    box(6, 3, 6, 26, L, 2)
    for y in (5, 11, 18, 24):
        p.dots([(3, y), (5, y)], metal, 3)
        p.dot(4, y, metal, 6)
        p.dots([(3, y + 1), (4, y + 1), (5, y + 1)], L, 1)
    for x, y in ((11, 4), (12, 4), (19, 5), (22, 11), (22, 12), (9, 20), (9, 21), (14, 24), (15, 24), (20, 23)):
        p.dot(x, y, L, 3)                                                  # worn leather
    for x in range(9, 23):                                                 # a line pressed into it
        p.dots([(x, 4), (x, 24)], L, 2)
    for y in range(6, 23):
        p.dots([(8, y), (22, y)], L, 2)
    for cx, cy, dx, dy in ((7, 2, 1, 1), (24, 2, -1, 1), (7, 26, 1, -1), (24, 26, -1, -1)):
        for i in range(corner):
            for j in range(corner - i):
                p.dot(cx + dx * i, cy + dy * j, metal, 3 if i + j == corner - 1 else 5 if dy > 0 else 4)
        p.dot(cx + dx, cy + dy, metal, 7)
    rows = EMBLEMS[emblem]
    x0, y0 = 15 - len(rows[0]) // 2, 14 - len(rows) // 2
    for j, row in enumerate(rows):                                         # its shadow, then the emblem
        for i, c in enumerate(row):
            if c != '.':
                p.dot(x0 + i, y0 + j + 1, L, 1)
    p.map(x0, y0, rows, key)
    for y in clasps:
        p.map(23, y - 1, ['......', '.5665.', '564453', '54gh33', '.4332.'] if len(clasps) == 1 else ['......', '666663', '5g4443', '433332'],
              {**{str(k): (metal, k) for k in range(8)}, 'g': (ribbon if len(clasps) == 1 else metal, 6 if len(clasps) == 1 else 1), 'h': (ribbon, 4)})
    box(10, 29, 11, 30, ribbon, 4)
    p.dot(10, 30, ribbon, 3)
    p.outline()
    return [p.image()]


# ---- blueprints

SHEET = 'print'
# weapon: how large it is drawn on its sheet, where its middle lies
BLUEPRINTS = {'dagger': (.68, 15, 18), 'sword': (.72, 15, 17.5), 'rapier': (.72, 15.5, 17.5), 'katana': (.74, 15, 18), 'scythe': (.78, 15, 17.5), 'spear': (.72, 15, 17.5), 'shuriken': (.74, 15, 18)}


def blueprint(name):
    from weapon_icons import draw                                          # here, because that file stands on this one
    p = Page()
    box = lambda x0, y0, x1, y1, r, k: [p.dot(x, y, r, k) for y in range(y0, y1 + 1) for x in range(x0, x1 + 1)]
    box(3, 5, 27, 29, SHEET, 2)                                            # the sheet
    for x in range(6, 28, 5):                                              # its squares
        box(x, 7, x, 29, SHEET, 3)
    for y in range(9, 30, 5):
        box(3, y, 27, y, SHEET, 3)
    box(3, 7, 3, 29, SHEET, 4)                                             # worn edges
    box(3, 29, 27, 29, SHEET, 1)
    box(27, 7, 27, 29, SHEET, 1)
    for x, y in ((3, 13), (27, 12), (27, 13), (9, 29), (10, 29), (3, 25), (18, 29)):
        p.px.pop((x, y))
    box(2, 2, 28, 2, 'page', 6)                                            # rolled up at the top: one sees its back
    box(2, 3, 28, 3, 'page', 5)
    box(2, 4, 28, 4, 'page', 4)
    box(2, 5, 28, 5, 'page', 2)
    box(3, 6, 27, 6, SHEET, 1)
    for x in (1, 29):
        p.dots([(x, 3), (x, 4)], 'page', 3)
    p.dots([(2, 3), (2, 4), (28, 3), (28, 4)], 'page', 2)
    p.dots([(9, 3), (10, 3), (20, 4)], 'page', 3)
    for i in range(6):                                                     # the lower right corner curls up
        for j in range(6 - i):
            p.px.pop((27 - i, 29 - j), None)
    for i in range(6):
        for j in range(i + 1):
            p.dot(22 + i - j, 24 + j, 'page', 6 if j == 0 else 4 if i == 5 else 5)
    for i in range(7):
        if (21 + i, 23) in p.px:
            p.dot(21 + i, 23, SHEET, 1)
    size, mx, my = BLUEPRINTS[name]
    w = draw('spirit_' + name, size, (mx, my), outline=False)
    for (x, y), (ramp, step) in w.px.items():                              # the weapon: its outline in white, its faces pale
        rim = any((x + dx, y + dy) not in w.px for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        if 4 <= x <= 26 and 7 <= y <= 28:
            p.dot(x, y, SHEET, 7 if rim else 5 if (x, y) in w.vein else 4)
    p.outline()
    return [p.image()]


# ---- files

def everything():
    """(name of the picture, id of the item, its frames), all of them."""
    for n in SHARDS:
        yield f'shard_{n}', f'spirit_shard_{n}', shard(n)
    for n in INGOTS:
        yield f'ingot_{n}', f'spirit_ingot_{n}', ingot(n)
    for n in BLUEPRINTS:
        yield f'blueprint_{n}', f'spirit_blueprint_{n}', blueprint(n)
    for n in BOOKS:
        yield f'book_{n}', f'forging_book_{n}', book(n)


def save_frames(path, frames, frametime=3):
    """textures/<path>.png, its pictures one under the other, with an .mcmeta when there are several."""
    full = os.path.join(ASSETS, 'textures', path + '.png')
    os.makedirs(os.path.dirname(full), exist_ok=True)
    w, h = frames[0].size
    strip = Image.new('RGBA', (w, h * len(frames)))
    for i, f in enumerate(frames):
        strip.paste(f, (0, h * i))
    strip.save(full, optimize=True)
    if len(frames) > 1:
        write_json(full + '.mcmeta', {'animation': {'frametime': frametime, 'interpolate': True}})
    elif os.path.exists(full + '.mcmeta'):
        os.remove(full + '.mcmeta')


def write():
    count = 0
    for name, id, frames in everything():
        ref = f'{NS}:item/spirit_forge/{name}'
        save_frames(f'item/spirit_forge/{name}', frames)
        write_json(f'models/item/spirit_forge/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': ref}})
        write_json(f'items/{id}.json', {'model': {'type': 'minecraft:model', 'model': ref}})
        count += 1
    return count


def look(rows, path, k=5):
    """Rows of (title, pictures) on the gray of a slot and on black: true size, twice and k times as large."""
    cell = max(SIZE * k + 10, 152)
    wide = max(len(r) for _, r in rows) * cell + 10
    high = SIZE * k + SIZE * 2 + 44
    page = Image.new('RGB', (wide, len(rows) * high), (139, 139, 139))
    d = ImageDraw.Draw(page)
    for j, (title, pictures) in enumerate(rows):
        y = j * high
        d.text((8, y + 3), title, fill=(30, 30, 34))
        d.rectangle([0, y + SIZE * k + 24, wide, y + high - 1], fill=(139, 139, 139))
        for i, im in enumerate(pictures):
            x = i * cell + 8
            large = im.resize((im.width * k, im.height * k), Image.NEAREST)
            page.paste(large, (x, y + 16), large)
            twice = im.resize((im.width * 2, im.height * 2), Image.NEAREST)
            low = y + SIZE * k + 22
            d.rectangle([x + 104, low, x + 143, low + 66], fill=(24, 22, 30))
            for a, at in ((im, (x, low + 16)), (twice, (x + 36, low)), (im, (x + 108, low + 16))):
                page.paste(a, at, a)
    page.save(path)


if __name__ == '__main__':
    a = argparse.ArgumentParser()
    a.add_argument('--look', metavar='FILE', help='draw a sheet instead of writing')
    o = a.parse_args()
    if o.look:
        first = {name: frames[0] for name, _, frames in everything()}
        pick = lambda kind: [im for name, im in first.items() if name.startswith(kind)]
        look([('spirit_shard 9 to 0', pick('shard')), ('spirit_ingot 9 to 0', pick('ingot')), ('blueprints, forging books', pick('blueprint') + pick('book'))], o.look)
    else:
        print(write(), 'items')
