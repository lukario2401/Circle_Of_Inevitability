"""The two stations of the fire: spirit_crucible (furnace, bowl and bellows) and spirit_anvil (with its hammer), and spirit_billet, the glowing bar
that goes from one to the other. See docs/SPIRIT_FORGE.md, "Models and looks", and forge_kit.Station.

    python3 tools/model_gen/spirit_forge/fire_stations.py                  writes every file
    python3 tools/model_gen/spirit_forge/fire_stations.py --look DIR       pictures only

(0, 0, 0) is the middle of the block's floor, the player stands at -z and so sees +x on the left. The minigames are drawn on top of these models by
client/spirit_forge/station (CrucibleShape, AnvilShape, GaugeShape) in measures of their own, and the models keep to them: POT, FLOOR, RIM, BOWL_LOW and BOWL_FULL
of the crucible, TOP, PLATE and RAIL of the anvil. Nothing of the crucible is over y 9 on its -x side: the heat gauge floats there.

What the game moves, and how far ('turn about its pivot, then move'):

    bellows_top    open at rest; pressed: turn x by PRESSED - OPEN degrees. handle hangs on it (turn it back by half of that and the grip stays level)
    bellows_bag    scale y by squeeze(pump) round its pivot
    melt           empty at rest; full: BOWL_FULL - BOWL_LOW up. Hide it in an empty pot, and while the minigame draws its own
    flames         shown while it burns; flames_top (round the pot) hangs on it: make that one flicker with scale y .8 to 1.15
    hammer         in its fork at rest; swing(k, x, z, up) is its pose on the way to a blow on the anvil at x, z: turn 120 k degrees about (1, -1, -1), move
                   k (3.5 + x, 14.65 + up, 1.85 + z) + sin(180 k) (0, 5, -9). At k 1 its face lies flat at y 14 + up. The arc brings it round the plate's edge

What glows with heat (coals, flames, melt, the billet) is painted in grays and multiplied by the heat's colour: see heat(t). Such a part has nothing else in it.
"""
import argparse
import functools
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from forge_kit import (ASSETS, BRASS, IRON, NS, PLAYER, STEEL, VEIN, WOOD, ForgeGear, Gear, Mat, Station, _skin, clouds, mix, moved, place, render, rgb, sheet,   # noqa: E402
                       speckle, turned, view, write_json)

HEAT = ((0, '241815'), (.3, 'B5200F'), (.6, 'FF7A18'), (.8, 'FFC84A'), (1, 'FFF6DC'))


def heat(t):
    """The colour of glowing metal, 0 dark to 1 white."""
    t = max(0.0, min(1.0, t))
    for (a, one), (b, two) in zip(HEAT, HEAT[1:]):
        if t <= b:
            return '%02X%02X%02X' % mix(one, two, (t - a) / (b - a))[:3]


# ---- materials

def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


class Worn(Mat):
    """A material with a 'mark' of its own: mark(canvas) -> how much darker (-) or lighter (+) each pixel is, on the same few colours."""
    mark = None

    def tones(self, c):
        t = super().tones(c)
        return t if self.mark is None else t + self.mark(c)


def worn(mat, **changes):
    m = Worn.__new__(Worn)
    m.__dict__.update(mat.but(**changes).__dict__)
    return m


class Hot(Mat):
    """Gray light for the heat to colour. Bright patches from 'low' to 'high'; 'crust': how much is covered by cooler scale, of the gray 'dark' (nothing
    in between: half gray times yellow is olive, not fire). 'cell': the size of the patches, 'rim': how much edges cool, 'top': ash on what faces up."""

    def __init__(self, low=.74, high=1.0, crust=.3, dark=.2, cell=1.1, seed=3, rim=.12, top=0.0):
        super().__init__(['808080'], 'none', glow=15, seed=seed)
        self.tint, self.low, self.high, self.crust, self.dark, self.cell, self.rim, self.top = VEIN, low, high, crust, dark, cell, rim, top

    def paint(self, c):
        n = clouds(c.world, self.cell, self.seed) * .68 + clouds(c.world, self.cell * .45, self.seed + 9) * .32
        k = n - c.edge * self.rim - (self.top if c.face == 'up' else 0) + (speckle(c.world, .5, self.seed + 4) - .5) * .1
        bright = np.clip((k - self.crust) / (.85 - self.crust), 0, 1)
        g = np.where(k < self.crust, self.dark * (.8 + .5 * np.clip(k / max(self.crust, .01), 0, 1)), self.low + (self.high - self.low) * np.round(bright * 5) / 5)
        g = g * (.88 + .12 * abs(float(c.box.normal(c.face) @ (.42, .8, -.42))))        # light has no shade: a hint of one keeps its shape
        out = np.empty((c.h, c.w, 4), np.uint8)
        out[..., :3] = np.clip(g * 255, 0, 255).astype(np.uint8)[..., None]
        out[..., 3] = 255
        return out


PLAIN_STEEL = STEEL.but(tint=None)
ROCK = worn(Mat(['171413', '241F1D', '342E2A', '48403A', '5E544C', '766A60', '908376', 'AD9F90'], 'cast', rough=.26, edge=.15, shade=.5, tone=.5))
FIREBRICK = worn(Mat(['1A1110', '2B1B17', '432920', '5E3A2B', '7A4D38', '946349', 'AE7F62'], 'cast', rough=.24, edge=.16, shade=.5, tone=.5, seed=4))
MORTAR = Mat(['0F0D0C', '191614', '25211E', '332E2A', '403A35'], 'cast', rough=.3, edge=0, shade=.5, tone=.5)
SOOT = Mat(['060505', '0B0909', '120F0E', '1A1614', '241E1B'], 'cast', rough=.3, edge=0, shade=.35, tone=.5)
CLAY = worn(Mat(['1E1613', '33261F', '4E3B2F', '6E5543', '8D7159', 'AA8D71', 'C6AB8C', 'DEC8A9'], 'cast', rough=.16, edge=.16, shade=.45, tone=.62, seed=8))
DARK_IRON = worn(IRON)
WORN_IRON = worn(IRON.but(tone=.5, edge=.36))
HIDE = worn(Mat(['1C0E09', '30180F', '482417', '623321', '7D452D', '985B3D', 'B47A55'], 'leather', rough=.2, edge=.24, shade=.62, tone=.5))
OAK = worn(WOOD)
BARK = worn(Mat(['140E0A', '221811', '33241A', '463325', '5C4634', '745C47', '8D745C'], 'wood', rough=.34, edge=.14, shade=.55, tone=.46, along='y'))
CLOTH = worn(Mat(['2A0F0E', '441817', '612321', '7E322D', '98453C', 'AF6253'], 'cloth', rough=.2, edge=.2, shade=.5, tone=.5))


# ---- shapes

class Slivers:
    """gear_kit leaves out a face when the middle of each of its pixels is buried in another box, also when a narrow strip of it still shows: a hole in
    the game. This keeps such faces."""

    def _light(self, faces, *how):
        out = super()._light(faces, *how)
        u, v = np.meshgrid((np.arange(14) + .5) / 14, (np.arange(14) + .5) / 14)
        for i, c in enumerate(faces):
            light, hidden = out[i]
            if hidden.all():
                p = c.box.world(c.box.point(c.face, u, v)) + c.box.normal(c.face) * .02
                buried = np.zeros(u.shape, bool)
                for o in c.box.part.boxes:
                    if o is not c.box and not o.ghost and not hasattr(o, 'round'):
                        buried |= o.holds(p)
                if (~buried).mean() * np.prod(c.box.span(c.face)) > .08:
                    out[i] = (np.full_like(light, .7), np.zeros_like(hidden))
        return out


class Forge(Slivers, Station):
    pass


class Piece(Slivers, ForgeGear):
    pass


def euler(R):
    """The turn (x, y, z) of a matrix, as gear_kit.turned and a model element take it."""
    y = math.asin(max(-1.0, min(1.0, -R[2, 0])))
    if abs(R[2, 0]) > 1 - 1e-9:                                             # straight to the side: x and z turn about the same line
        return math.degrees(math.atan2(-R[1, 2], R[1, 1])), math.degrees(y), 0.0
    return tuple(math.degrees(v) for v in (math.atan2(R[2, 1], R[2, 2]), y, math.atan2(R[1, 0], R[0, 0])))


def put(part, mid, size, mat, R=None, **more):
    """A box by its middle and size, turned by the matrix R."""
    mid, half = np.array(mid, float), np.array(size, float) / 2
    return part.box(mid - half, mid + half, mat, turn=None if R is None else euler(R), about=mid, **more)


def ring(part, mid, r, thick, y0, y1, mat, sides=12, tilt=0.0, keep=None, first=0.0, wide=1.0, **more):
    """A round wall standing round (x, z): 'r' from the middle to the flat of its outside, at the foot; it leans out by 'tilt' degrees. Side 0 faces -z
    and the next ones go round by -x (the player's right), 180 degrees is the back."""
    out = []
    t = math.radians(tilt)
    high = (y1 - y0) / math.cos(t)
    for i in range(sides):
        if keep and not keep(i):
            continue
        a = first + 360 * i / sides
        R = turned(0, a, 0) @ turned(-tilt, 0, 0)
        m = mat(i) if callable(mat) else mat
        at = r - thick / 2 * math.cos(t) + (high / 2) * math.sin(t)
        half = (r + high * max(0, math.sin(t))) * math.tan(math.pi / sides) * wide
        c = np.array([mid[0], (y0 + y1) / 2, mid[1]]) + turned(0, a, 0) @ np.array([0, 0, -at])
        out.append(put(part, c, (2 * half, high, thick), m, R, **more))
    return out


def slab(part, p0, p1, out, wide, thick, mat, over=(0.0, 0.0), **more):
    """A plank whose outer side has the line p0 - p1 down its middle and looks toward 'out'; 'over' makes it that much longer at each end."""
    p0, p1, n = (np.array(v, float) for v in (p0, p1, out))
    v = (p1 - p0) / np.linalg.norm(p1 - p0)
    p0, p1 = p0 - v * over[0], p1 + v * over[1]
    n = n - v * (n @ v)
    n /= np.linalg.norm(n)
    return put(part, (p0 + p1) / 2 - n * thick / 2, (wide, np.linalg.norm(p1 - p0), thick), mat, np.column_stack([np.cross(v, -n), v, -n]), **more)


def hip(part, p0, p1, out, thick, mat, over=(0.0, 0.0), **more):
    """A square bar lying on its edge: that edge runs from p0 to p1 and looks toward 'out'. It closes the corner between two slopes."""
    p0, p1, n = (np.array(v, float) for v in (p0, p1, out))
    v = (p1 - p0) / np.linalg.norm(p1 - p0)
    p0, p1 = p0 - v * over[0], p1 + v * over[1]
    n = n - v * (n @ v)
    n /= np.linalg.norm(n)
    x = (n + np.cross(v, n)) / math.sqrt(2)
    return put(part, (p0 + p1) / 2 - n * thick / math.sqrt(2), (thick, np.linalg.norm(p1 - p0), thick), mat, np.column_stack([x, v, np.cross(x, v)]), **more)


def flare(part, a, b, mat, thick=1.2, rib=1.4, skip=(), core=True):
    """Four slopes and their corners from one level rectangle to another one over it, each (x0, x1, z0, z1, y). 'skip': sides left out."""
    (ax0, ax1, az0, az1, ay), (bx0, bx1, bz0, bz1, by) = a, b
    x0, x1, z0, z1 = max(ax0, bx0), min(ax1, bx1), max(az0, bz0), min(az1, bz1)
    x, z = (x0 + x1) / 2, (z0 + z1) / 2
    mats = mat if callable(mat) else lambda side: mat
    for side, p, q, out, wide in (('north', (x, ay, az0), (x, by, bz0), (0, 0, -1), x1 - x0), ('south', (x, ay, az1), (x, by, bz1), (0, 0, 1), x1 - x0),
                                  ('west', (ax0, ay, z), (bx0, by, z), (-1, 0, 0), z1 - z0), ('east', (ax1, ay, z), (bx1, by, z), (1, 0, 0), z1 - z0)):
        if side not in skip:
            slab(part, p, q, out, wide, thick, mats(side), (.1, .1))
    for (p, q, side) in (((ax0, ay, az0), (bx0, by, bz0), (-1, 0, -1)), ((ax1, ay, az0), (bx1, by, bz0), (1, 0, -1)),
                         ((ax0, ay, az1), (bx0, by, bz1), (-1, 0, 1)), ((ax1, ay, az1), (bx1, by, bz1), (1, 0, 1))):
        hip(part, p, q, side, rib, mats('hip'), (.1, .1))
    if core:
        part.box((x0 + .05, min(ay, by), z0 + .05), (x1 - .05, max(ay, by), z1 - .05), mats('hip'))


def outline(half, round_, steps=2):
    """The edges of a square with rounded corners, seen from above: [(middle (x, z), length, outward (x, z))], the first one faces -z and the next ones
    go round by -x. 'half': from the middle to a side, 'round_': the radius of its corners, each corner made of 'steps' edges."""
    m, out = half - round_, []
    for q in range(4):
        pts = [(m, -half)] + [(-m - round_ * math.sin(math.pi / 2 * i / steps), -m - round_ * math.cos(math.pi / 2 * i / steps)) for i in range(steps + 1)]
        c, s = ((1, 0), (0, -1), (-1, 0), (0, 1))[q]
        pts = [np.array([x * c - z * s, x * s + z * c]) for x, z in pts]
        for a, b in zip(pts, pts[1:]):
            d = b - a
            n = np.array([-d[1], d[0]]) / np.linalg.norm(d)
            mid = (a + b) / 2
            out.append((mid, float(np.linalg.norm(d)), n if n @ mid > 0 else -n))
    return out


def wall(part, low, high, y0, y1, thick, mat, wide=1.0, keep=None, **more):
    """A wall standing round the middle: its outside from the outline 'low' at y0 to 'high' at y1 (see outline). 'thick': a number or an outline, its inside."""
    out = []
    for i, ((p, a, n), (q, b, _)) in enumerate(zip(low, high)):
        if keep and not keep(i):
            continue
        y = y1 - .035 * (i % 2)                                             # so that no two of them share a plane on top
        t = thick if not isinstance(thick, list) else float((q - thick[i][0]) @ n)
        out.append(slab(part, (p[0], y0, p[1]), (q[0], y, q[1]), (n[0], 0, n[1]), max(a, b) * wide, t, mat(i) if callable(mat) else mat, **more))
    return out


def rivets(c, every=5, at=None, colour=('7A818A', '23262B'), inset=1):
    """Two-pixel rivet heads in a row along a strip."""
    along = c.w if c.w >= c.h else c.h
    across = (min(c.w, c.h) - 1) // 2 if at is None else at
    for i in range(inset, along - inset, every):
        for d, col in ((0, colour[0]), (1, colour[1])):
            x, y = (i, across + d) if c.w >= c.h else (across, i + d)
            c.dot(x, y, col)


# ---- the crucible

POT, FLOOR, RIM = 3.5, 11.0, 15.0              # the hole of the pot: free from -POT to POT both ways, its floor and its rim. CrucibleShape.java has the same numbers
BOWL_LOW, BOWL_FULL = 11.1, 14.3              # the melt's surface, empty and full
BX, HINGE = 9.05, (5.3, 3.3)                  # the bellows' middle line, and their hinge (y, z)
OPEN, PRESSED = 27.0, 3.0                     # how far the upper board stands open, and pressed (degrees)


def furnace_soot(p):
    """Where smoke has blackened the stones: over the fire mouth and round the top."""
    x, y, z = p[..., 0], p[..., 1], p[..., 2]
    over = smooth(3.4, .6, np.abs(x) - (y - 7) * .25) * smooth(4.5, 7.5, y) * smooth(-4, -5.5, z)
    top = smooth(7.6, 10.2, y) * .45
    return np.clip(np.maximum(over, top) + (clouds(p, 1.7, 77) - .5) * .5 * np.maximum(over, top), 0, 1)


def stone_marks(c):
    """Soot, a warm side toward the fire, chipped corners and a few pits."""
    d = -furnace_soot(c.world) * .3
    d = d - (speckle(c.world, .5, 41) > .94) * .13 + (speckle(c.world, .5, 43) > .95) * .1
    return d - smooth(3.4, 2.0, c.world[..., 1]) * .08


def stones(part):
    """Three courses of fitted stones round a core, longer and shorter ones by turns at the corners. The fire mouth stays free."""
    rng = np.random.default_rng(11)
    tones = [ROCK.but(tone=t, seed=s) for t, s in ((.5, 1), (.57, 2), (.63, 3), (.7, 4))] + [ROCK.but(tone=.52, seed=5, ramp=mixed(ROCK, FIREBRICK, .45))]
    for m in tones:
        m.mark = stone_marks
    pick = lambda: tones[rng.integers(len(tones))]
    gap = .13
    courses = ((2.05, 4.25, 5.6), (4.25, 6.3, 5.45), (6.3, 8.35, 5.3))
    for n, (lo, hi, half) in enumerate(courses):
        out = lambda: half + rng.uniform(-.05, .24)
        for sx in (-1, 1):
            for sz in (-1, 1):
                lx, lz = (3.3, 2.1) if (n + (sx * sz > 0)) % 2 else (2.1, 3.3)
                if sz < 0 and lx > 3:
                    lx = 2.55
                ox, oz = out(), out()
                part.box((sx * (half - lx), lo + gap, sz * (half - lz)), (sx * ox, hi - gap, sz * oz), pick())
        for side in (1, 2, 3):                               # back, left, right: what is between the corners
            if side == 1:
                a, b = -half + (3.3 if n % 2 else 2.1), half - (3.3 if (n + 1) % 2 else 2.1)
            else:
                sx = 1 if side == 2 else -1
                a, b = (e * (half - (2.1 if (n + (sx * e > 0)) % 2 else 3.3)) for e in (-1, 1))
            cut = a + (b - a) * rng.uniform(.38, .62)
            for lo2, hi2 in ((a, cut), (cut, b)) if side > 1 or n > 1 else ((a, -1.8), (1.8, b)):       # behind, the ash door is between them
                o = out()
                if side == 1:
                    part.box((lo2 + gap * 2, lo + gap, half - 1.1), (hi2 - gap * 2, hi - gap, o), pick())
                else:
                    part.box((sx * (half - 1.1), lo + gap, lo2 + gap * 2), (sx * o, hi - gap, hi2 - gap * 2), pick())


def mixed(a, b, t):
    return [mix(p, q, t)[:3] for p, q in zip(a.ramp, b.ramp)]


def crucible():
    g = Forge('spirit_crucible', 2)
    f = g.part('base')
    brick = FIREBRICK.but(mark=stone_marks)

    # an iron tray on four feet carries it
    for sx in (-1, 1):
        for sz in (-1, 1):
            x, z = sx * 4.5, sz * 4.5
            f.box((x - 1.3, 0, z - 1.3), (x + 1.3, .55, z + 1.3), DARK_IRON)
            f.box((x - .9, .5, z - .9), (x + .9, 1.4, z + .9), DARK_IRON.but(tone=.34))
    f.box((-5.85, 1.3, -5.85), (5.85, 2.1, 5.85), WORN_IRON).draw(('north', 'south', 'west', 'east'), lambda c: rivets(c, 6, 0, inset=2))

    # the core behind the stones, hollow where the fire burns
    f.box((-4.85, 2.0, -4.85), (-2.5, 8.6, 4.85), MORTAR, faces={'east': SOOT})
    f.box((2.5, 2.0, -4.85), (4.85, 8.6, 4.85), MORTAR, faces={'west': SOOT})
    f.box((-2.5, 2.0, -.6), (2.5, 8.6, 4.85), MORTAR, faces={'north': SOOT})
    f.box((-2.5, 6.9, -4.85), (2.5, 8.6, -.6), MORTAR, faces={'down': SOOT})
    f.box((-2.5, 2.0, -4.85), (2.5, 2.7, -.6), SOOT)
    stones(f)

    # the fire mouth: two stones a side, seven in the arch, an iron sill and a low grate
    f.box((-2.8, 6.6, -5.2), (2.8, 8.3, -4.65), ROCK.but(tone=.56, mark=stone_marks))
    spring, inner, outer = 4.5, 2.3, 3.6
    for s in (-1, 1):
        f.box((s * 2.3, 2.15, -6.2), (s * 3.55, 3.35, -4.35), brick.but(tone=.5))
        f.box((s * 2.3, 3.47, -6.1), (s * 3.75, 4.55, -4.35), brick.but(tone=.56, seed=7))
    for i in range(7):
        a = math.radians(180 * (i + .5) / 7)
        key = i == 3
        o = outer + (.5 if key else .12 * (i % 2))
        r = (inner + o) / 2
        wide = 2 * inner * math.tan(math.pi / 14) * 1.22
        put(f, (r * math.cos(a), spring + r * math.sin(a), -5.3 - (.18 if key else 0)), (o - inner, wide, 1.7 + .1 * (i % 3) + (.2 if key else 0)),
            brick.but(tone=.5 + .05 * (i % 3) + (.06 if key else 0), seed=20 + i), turned(0, 0, math.degrees(a)))
    f.box((-3.0, 2.05, -7.2), (3.0, 2.5, -4.65), WORN_IRON)
    f.box((-3.0, 2.0, -7.4), (3.0, 2.8, -7.1), DARK_IRON.but(tone=.5))
    for i in range(5):
        x = -1.8 + .9 * i
        f.box((x - .17, 2.4, -5.95), (x + .17, 4.25, -5.61), DARK_IRON)
        f.box((x - .17, 4.2, -5.95), (x + .17, 4.65, -5.61), DARK_IRON.but(tone=.6), turn=(0, 45, 0))
    f.box((-2.35, 3.72, -6.01), (2.35, 4.06, -5.55), WORN_IRON)

    # a band of iron under the top, its corners clasped
    y0, y1, half = 8.25, 9.0, 5.5
    for s in (-1, 1):
        f.box((-half, y0, s * half), (half, y1, s * (half - .5)), WORN_IRON).draw(('north', 'south'), lambda c: rivets(c, 7, 0, inset=5))
        f.box((s * half, y0, -half + .5), (s * (half - .5), y1, half - .5), WORN_IRON).draw(('west', 'east'), lambda c: rivets(c, 7, 0, inset=4))
        for t in (-1, 1):
            f.box((s * (half - 1.45), y0 - .9, t * (half - 1.45)), (s * (half + .2), y1 + .2, t * (half + .2)), DARK_IRON.but(tone=.52)).draw(
                ('north', 'south', 'west', 'east'), lambda c: [c.dot(c.w // 2 + dx, c.h // 2 + dy, '9AA0A8' if dx + dy == 0 else '202327') for dx, dy in ((0, 0), (0, 1))])
    f.box((-half + .3, 8.4, -half + .3), (half - .3, 8.85, half - .3), ROCK.but(mark=lambda c: -.2 - .1 * (speckle(c.world, .5, 3) > .7)), only=('up',))

    # the collar of firebrick, the fire shows between it and the pot
    collar = wall(f, outline(5.42, 2.6), outline(5.32, 2.5), 8.75, 10.35, 1.1, lambda i: brick.but(tone=.5 + .06 * (i * 7 % 5) / 2, seed=40 + i), wide=.95, skip=('down',))
    for b in collar[::3]:
        b.draw(('north', 'up'), joints)
    f.box((-4.5, 8.7, -4.5), (4.5, 9.1, 4.5), SOOT, only=('up',))

    ash_door(f)

    # an anchor plate on the free side: the tie rod that holds the stones together
    f.prism('x', (5.3, .6), 1.5, -5.95, -5.2, DARK_IRON.but(tone=.5), sides=8, caps=(True, False))
    put(f, (-5.95, 5.3, .6), (.3, .55, 2.5), WORN_IRON)
    put(f, (-5.94, 5.3, .6), (.3, 2.5, .55), WORN_IRON)
    put(f, (-6.15, 5.3, .6), (.6, .95, .95), WORN_IRON.but(tone=.6), turned(45, 0, 0))

    bowl(f)
    bellows(g, f)
    fire(g)
    return g


def joints(c):
    """Parts a long stone into three: dark lines with a light edge beside them, and no two stones quite alike."""
    a, b = round(c.w * .34), round(c.w * .68)
    for x0, x1, k in ((0, a, 1.1), (b, c.w, .88)):
        c.px[:, x0:x1, :3] = np.clip(c.px[:, x0:x1, :3] * k, 0, 255)
    for x in (a, b):
        c.px[:, x, :3] = rgb('2E1C16')[:3]


def ash_door(f):
    """The back: an iron door with a draught slit (the embers show in it), and what has been raked out of it."""
    z = 5.3
    iron, dark = WORN_IRON.but(tone=.5), DARK_IRON.but(tone=.3)
    stone = FIREBRICK.but(mark=stone_marks)
    for k in (-1, 0, 1):                                                    # a flat arch over it, a jamb on each side
        put(f, (1.72 * k, 6.95 + .1 * (k == 0), z + .25), (1.66, 1.2 + .3 * (k == 0), 1.5), stone.but(tone=.5 + .05 * k, edge=.3, seed=70 + k), turned(0, 0, -9 * k))
    for s in (-1, 1):
        f.box((s * 1.95, 2.5, z - .3), (s * 2.75, 6.3, z + .8), dark.but(tone=.4))
    # the leaf: two plates, and a slit between them with three bars
    f.box((-2.0, 2.7, z - .2), (2.0, 4.1, z + .5), iron)
    f.box((-2.0, 5.0, z - .2), (2.0, 6.35, z + .5), iron)
    f.box((-2.0, 3.9, z - .75), (2.0, 5.2, z - .42), SOOT, only=('south',))
    for x in (-1.0, 0, 1.0):
        f.box((x - .22, 4.0, z - .1), (x + .22, 5.1, z + .36), dark.but(tone=.5))
    for y in (3.4, 5.66):                                                     # its hinges and the latch
        f.box((-.9, y - .25, z + .4), (2.3, y + .25, z + .75), dark.but(tone=.34)).draw('south', lambda c: [c.dot(x, 0, '8A9098') for x in (1, 4)])
        f.box((2.05, y - .5, z + .3), (2.6, y + .5, z + 1.1), dark.but(tone=.62))
    f.box((-2.5, 4.3, z + .4), (-1.3, 4.8, z + 1.0), BRASS.but(along='x'))
    # the sill, and ash on it
    f.box((-2.9, 2.2, z), (2.9, 2.75, z + 1.5), dark.but(tone=.5))
    ash = Mat(['4A4846', '66625E', '827E78', '9D988F', 'B8B3A9'], 'cast', rough=.45, edge=.1, shade=.4, tone=.56, seed=12)
    put(f, (-.1, 2.85, z + .95), (3.3, .5, 1.0), ash.but(tone=.44), turned(0, 6, 0))
    put(f, (-.45, 3.0, z + .85), (1.8, .8, .9), ash, turned(0, 20, 9))


def clay_marks(c):
    """Scorched from below, glazed drips from the rim."""
    p = c.world
    y = p[..., 1]
    d = -smooth(12.9, 9.6, y + (clouds(p, 1.3, 5) - .5) * 2.2) * .42
    a = np.arctan2(p[..., 2], p[..., 0]) * 5.5
    drip = clouds(np.stack([a, a * 0, a * 0], -1), .9, 15)
    if c.face in ('north', 'south'):
        d = d + (y > 14.4 - drip * 2.2) * .1
    return d - (speckle(p, .5, 21) > .95) * .12


def seal(part, mid, R=None, size=1.0):
    """The forge's seal: a watching eye in a diamond of dark iron on a brass plate. It faces -z before R turns it."""
    R = np.eye(3) if R is None else R
    at = lambda x, y, z: np.array(mid) + R @ (np.array([x, y, z]) * size)
    put(part, at(0, 0, 0), (3.1 * size, 2.3 * size, .5 * size), BRASS.but(along='x', tone=.46), R)
    put(part, at(0, 0, -.25), (1.5 * size, 1.5 * size, .3 * size), DARK_IRON.but(tone=.22, edge=.1), R @ turned(0, 0, 45))
    put(part, at(0, 0, -.38), (.8 * size, .8 * size, .3 * size), BRASS.but(tone=.78), R @ turned(0, 0, 45))
    for s in (-1, 1):
        put(part, at(s * 1.3, 0, -.25), (.3 * size, 1.7 * size, .25 * size), BRASS.but(tone=.7), R)


def bowl(f):
    """The pot: nearly square with round corners, for the metal in it is drawn as a square. Upright inside, leaning out on its outside."""
    clay = CLAY.but(mark=clay_marks)
    inside = CLAY.but(tone=.3, edge=0, shade=.12, mark=lambda c: -smooth(14.6, 11.3, c.world[..., 1]) * .18)
    hole = outline(POT, 1.5)
    f.box((-POT - .05, 9.95, -POT - .05), (POT + .05, FLOOR, POT + .05), clay.but(tone=.4), faces={'up': inside, 'down': SOOT})
    wall(f, outline(3.95, 2.0), outline(4.62, 2.2), 10.0, 14.2, .45, lambda i: clay.but(tone=.62 + .02 * (i % 3 == 1), shade=.32), skip=('up', 'down', 'south'))
    wall(f, [(m + n * .7, a * 1.5, n) for m, a, n in outline(POT, 1.3, 1)], [(m + n * .7, a * 1.5, n) for m, a, n in outline(POT, 1.3, 1)], FLOOR - .1, 14.1, .7, inside, only=('south',))
    wall(f, outline(4.78, 2.35), outline(4.9, 2.4), 13.95, RIM - .27, hole, lambda i: clay.but(tone=.72 + .02 * (i % 2)), wide=1.07, keep=lambda i: i not in (1, 2),
         faces={'south': inside.but(tone=.42)})
    # the pouring lip at the corner to the smith's right, like a jug's: two cheeks that meet, a floor between them, a chin under it
    o = turned(0, 45, 0)
    at = lambda side, y, far: o @ np.array([side, 0, -far]) + np.array([0, y, 0])
    for s in (-1, 1):
        put(f, at(s * 1.0, RIM - .87, 6.0), (.9, 1.15, 3.7), clay.but(tone=.72), o @ turned(0, s * 19, 0) @ turned(3, 0, 0),
            faces={'east' if s < 0 else 'west': inside.but(tone=.46)})
    put(f, at(0, RIM - 1.2, 5.9), (1.7, .7, 3.7), clay.but(tone=.62), o @ turned(3, 0, 0), faces={'up': inside.but(tone=.46)})
    put(f, at(0, RIM - 2.08, 5.6), (1.6, .9, 2.9), clay.but(tone=.56), o @ turned(33, 0, 0))
    # an iron hoop, four legs on the collar, a seal in front, a ring behind
    wall(f, outline(4.5, 2.25), outline(4.62, 2.3), 12.2, 13.0, .4, WORN_IRON)
    for a in (45, 135, 225, 315):
        o = turned(0, a, 0)
        leg = lambda r, y: np.array([0, y, 0]) + o @ np.array([0, 0, -r])
        put(f, leg(5.5, 11.7), (1.1, 3.0, .6), DARK_IRON.but(tone=.5), o @ turned(-6, 0, 0)).draw('north', lambda c: [c.dot(x, 1, col) for x, col in ((0, 'E5C96C'), (1, '82601F'))])
        put(f, leg(5.75, 10.5), (1.6, .45, 1.4), DARK_IRON.but(tone=.56), o)
    seal(f, (0, 12.55, -4.85), turned(-9, 0, 0))
    f.box((-.55, 12.0, 4.5), (.55, 13.2, 5.15), DARK_IRON.but(tone=.5))
    for s in (-1, 1):
        f.box((s * 1.05, 10.9, 5.15), (s * 1.4, 12.5, 4.8), WORN_IRON)
    f.box((-1.4, 10.55, 5.17), (1.4, 10.9, 4.82), WORN_IRON)
    f.box((-1.4, 12.4, 5.13), (1.4, 12.72, 4.84), WORN_IRON)


# ---- its bellows

def bellows(g, f):
    H = np.array([BX, *HINGE])
    long, wide, narrow, front = 10.0, 5.5, 2.2, 6.0                          # from the hinge to the broad end; where it begins to taper
    yaw = math.degrees(math.atan((wide - narrow) / 2 / front))
    side = math.hypot(front, (wide - narrow) / 2)
    studs = lambda c: rivets(c, 3, 0, ('F0D37A', '5C3F17'), 1)

    def leaf(part, flat, y, thick, mat, grow=0.0, draw=None, whole=True, **more):
        """A flat leaf with the bellows' pear outline, in the plane 'flat' through the hinge, 'y' over it. grow: that much broader all round."""
        at = lambda x, d: H + flat @ np.array([x, y, -d])
        boxes = [put(part, at(0, (front + long + grow) / 2 - .1), (wide + 2 * grow, thick, long + grow - front + .2), mat, flat, **more)]
        for s in (-1, 1):
            turn = turned(0, -s * yaw, 0)
            mid = np.array([s * (narrow / 2 + (wide - narrow) / 4), 0, -front / 2]) - turn @ np.array([s * (1.5 / 2 - grow), 0, 0])
            boxes.append(put(part, H + flat @ (mid + np.array([0, y, 0])), (1.5, thick, side), mat, flat @ turn, **more))
        if not whole:
            return boxes
        boxes.append(put(part, at(0, front / 2 + .1), (narrow + 2 * grow, thick, front), mat, flat, **more))
        boxes.append(put(part, at(0, front / 2 + 1.3), (narrow + 1.3 + 2 * grow, thick, front - 2.4), mat, flat, **more))
        if draw:
            for b in boxes[:3]:
                b.draw(('west', 'east', 'north'), draw)
        return boxes

    flat, up = np.eye(3), turned(OPEN, 0, 0)
    oak = OAK.but(mark=lambda c: -(speckle(c.local, (.5, 2, 2), 61) > .93) * .14, along='z')

    # the lower board stands still, on a trestle
    leaf(f, flat, -.45, .85, oak, draw=studs)
    for s in (-1, 1):
        put(f, (BX + s * 2.0, 2.3, -4.9), (1.0, 4.4, 1.05), OAK.but(along='y', tone=.44), turned(0, 0, s * 6))
        put(f, (BX + s * 2.2, .35, -4.9), (1.25, .7, 1.35), DARK_IRON, None)
    f.box((BX - 2.1, 1.6, -5.2), (BX + 2.1, 2.35, -4.6), OAK.but(along='x', tone=.5))
    f.box((BX - 2.65, 3.75, -5.45), (BX + 2.65, 4.55, -4.35), OAK.but(along='x', tone=.4))
    f.box((BX - .6, .5, 1.6), (BX + .6, 4.55, 2.8), OAK.but(along='y', tone=.44))
    f.box((BX - .85, 0, 1.35), (BX + .85, .7, 3.05), DARK_IRON)
    f.box((BX - .35, 1.3, -4.7), (BX + .35, 2.0, 1.7), OAK.but(along='z', tone=.42))

    # the nozzle: a block that holds the hinge, and an iron pipe round the corner into the fire
    y, z = HINGE
    f.box((BX - 1.45, y - 1.15, z), (BX + 1.45, y + 1.1, z + 1.1), OAK.but(tone=.38, along='x')).draw('up', lambda c: rivets(c, 4, 0, ('F0D37A', '5C3F17')))
    f.prism('z', (BX, y), .95, z + 1.05, z + 1.5, BRASS, sides=8, caps=(False, True))
    f.prism('x', (y, z + 1.7), .74, 5.2, BX + .7, DARK_IRON.but(along='x'), sides=8, caps=(False, True))
    f.prism('x', (y, z + 1.7), 1.02, 5.5, 6.25, BRASS, sides=8, caps=(False, True))

    # the upper board
    t = g.part('bellows_top', pivot=H)
    leaf(t, up, .45, .85, oak, draw=studs)
    at = lambda x, y, d: H + up @ np.array([x, y, -d])
    strap = DARK_IRON.but(along='z', tone=.48)
    put(t, at(0, .95, 5.75), (1.0, .3, 8.6), strap, up).draw('up', lambda c: rivets(c, 6, 0, inset=2))
    put(t, at(0, .93, 7.0), (5.7, .3, .9), strap.but(along='x'), up).draw('up', lambda c: rivets(c, 4, 0, inset=1))
    t.prism('x', (HINGE[0], HINGE[1]), .55, BX - 1.25, BX + 1.25, BRASS, sides=6)

    # the folds: three leather pleats, each rising to a ridge; they all meet in the hinge
    bag = g.part('bellows_bag', pivot=H)
    n = 3
    each = OPEN / n
    for i in range(n):
        R = turned(each * (i + .5), 0, 0)
        fold = 2 * long * math.tan(math.radians(each / 2))
        for broad, high, tone, edge in ((-.75, 1.02, .3, 0), (-.4, .64, .42, .1), (-.04, .27, .56, .3)):
            leaf(bag, R, 0, fold * high, HIDE.but(tone=tone, edge=edge, seed=3 + i, along='z'), grow=broad - .02 * i, whole=False)

    far = 9.2                                                                   # the handle begins here, its grip is 3.55 further out
    h = g.part('handle', pivot=at(0, .9, far), parent='bellows_top')
    put(h, at(0, 1.45, far + .9), (.95, .95, 5.8), OAK.but(along='z', tone=.58), up)
    for d in (-1.1, .55):
        put(h, at(0, 1.45, far + d), (1.5, 1.35, .7), DARK_IRON.but(tone=.55), up)
    d = far + 3.55
    for a in (0, 45):                                                           # a round grip across, for both hands
        put(h, at(0, 1.45, d), (4.5 - a * .001, .84, .84), OAK.but(along='x', tone=.66), up @ turned(a, 0, 0))
    for s in (-1, 1):
        put(h, at(s * 2.1, 1.45, d), (.45, 1.15, 1.15), BRASS, up)
    put(h, at(0, 1.45, d), (1.15, 1.2, 1.2), DARK_IRON.but(tone=.55), up)


# ---- its fire

def tongue(c, seed, count, blunt=.75):
    """Flames standing side by side on the lower edge of the picture: a broad belly over the root, a tip that licks to a side, a spark over it."""
    rng = np.random.default_rng(seed)
    u = (np.arange(c.w) + .5) / c.w
    if c.face == 'south':
        u = 1 - u
    v = 1 - (np.arange(c.h) + .5) / c.h                                     # 0 at the root
    hot = np.zeros((c.h, c.w))
    for i in range(count):
        tall = (1, .62, .82)[(i + seed) % 3] * rng.uniform(.92, 1)
        mid, half = (i + .5) / count, .62 / count
        sway, turns = rng.choice((-1, 1)) * rng.uniform(.3, .5) / count, rng.uniform(3.6, 5.2) * (1.5 if blunt < .6 else 1)
        for j, t in enumerate(v):
            k = t / tall
            if k >= 1:
                if k < 1.13 and k > 1.05 and i % 2 == seed % 2:
                    hot[j] = np.maximum(hot[j], (np.abs(u - mid - sway * 1.2) < .5 / c.w) * .3)
                continue
            at = mid + sway * math.sin(k * turns) * k ** .6
            reach = half * (1 - k) ** blunt * (.72 + .62 * math.sin(math.pi * min(1, k * 1.5 + .12)))
            hot[j] = np.maximum(hot[j], np.clip(1 - (np.abs(u - at) / max(reach, .55 / c.w)) ** 1.7, 0, 1) * (1 - k * .55))
    g = np.select([hot > .6, hot > .33, hot > .03], [255, 234, 200], 0)
    a = np.select([hot > .6, hot > .33, hot > .03], [245, 215, 135], 0)
    c.px[..., :3] = g[..., None]
    c.px[..., 3] = a


FLAME = Mat(['FFFFFF'], 'none', glow=15).but(tint=VEIN)


def fire(g):
    rng = np.random.default_rng(5)
    coals = g.part('coals', pivot=(0, 2.7, -3))
    coal = lambda: Hot(low=.66, high=1, crust=rng.uniform(.34, .5), dark=.2, cell=rng.uniform(.8, 1.3), seed=int(rng.integers(1, 99)), rim=.08, top=.1)
    lump = lambda x, y, z, s: put(coals, (x, y, z), s * rng.uniform(.8, 1.15, 3), coal(), turned(*rng.uniform(-38, 38, 3)))
    coals.box((-2.45, 2.72, -5.45), (2.45, 3.3, -.65), Hot(low=.78, high=1, crust=.2, cell=.8, seed=8, rim=0), only=('up', 'north'))
    for z, y, many in ((-4.7, 3.5, 4), (-3.5, 4.0, 3), (-2.2, 4.5, 3)):
        for i in range(many):
            lump(-1.8 + 3.6 * i / (many - 1) + rng.uniform(-.2, .2), y + rng.uniform(-.15, .2), z + rng.uniform(-.3, .3), 1.45 if many > 3 else 1.75)
    bed = Hot(low=.72, high=1, crust=.2, cell=.8, seed=6, rim=0)
    coals.box((-4.45, 9.1, -4.45), (4.45, 9.45, 4.45), bed, only=('up',))
    for i, (m, _, n) in enumerate(outline(4.0, 1.9)):
        if i % 3 != 1 and i not in (2, 11) or i == 7:
            x, z = m + np.array([-n[1], n[0]]) * rng.uniform(-.5, .5)
            lump(x, 9.62 + rng.uniform(-.1, .2), z, 1.15)
    coals.box((-1.95, 4.05, 4.6), (1.95, 5.05, 4.95), Hot(low=.7, high=.95, crust=.3, cell=.9, seed=14, rim=0), only=('south',))        # in the slit of the ash door

    melt = g.part('melt', pivot=(0, BOWL_LOW, 0), item=False)
    melt.box((-POT, BOWL_LOW - .1, -POT), (POT, BOWL_LOW, POT), Hot(seed=31), only=('up',)).draw('up', skin_of_metal)
    melt.boxes[-1].ghost = True

    flames = g.part('flames', pivot=(0, 3.2, -3), item=False)
    for n, (z, w, tall, many) in enumerate(((-4.5, 4.3, 2.5, 5), (-3.2, 4.6, 3.3, 4), (-1.8, 4.6, 2.6, 5))):
        sheet_of(flames, (0, 3.5 + .45 * n + tall / 2, z), (w, tall, .02), None, functools.partial(tongue, seed=60 + n, count=many))
    top = g.part('flames_top', pivot=(0, 9.6, 0), parent='flames', item=False)
    high = (2.9, 3.4, 4.2, 5.0, 6.4, 7.8, 8.4, 7.5, 6.2, 5.0, 4.2, 3.4)       # the highest behind, where the pot does not hide them
    for i, (m, a, n) in enumerate(outline(4.12, 1.9)):
        out = np.array([n[0], 0, n[1]])
        up = math.cos(math.radians(13)) * np.array([0, 1, 0]) + math.sin(math.radians(13)) * out
        p = np.array([m[0], 9.4, m[1]])
        tall = high[i] > 6
        b = fine(slab(top, p, p + up * high[i], out, a * (1.0 if i % 3 == 0 else 1.3), .02, FLAME, only=('north', 'south')))
        b.draw(('north', 'south'), functools.partial(tongue, seed=80 + i, count=(3 if tall else 4) if i % 3 == 0 else 1 if tall else 2, blunt=.5 if tall else .75))
        b.ghost = True


def sheet_of(part, mid, size, R, fn, faces=('north', 'south')):
    b = fine(put(part, mid, size, FLAME, R, only=faces))
    b.draw(faces, fn)
    b.ghost = True
    return b


def fine(box, times=2):
    """Gives a box that many times more pixels along each side than the rest has."""
    span = box.span
    box.span = lambda face: tuple(times * v for v in span(face))
    return box


def skin_of_metal(c):
    """Cooler skin drifting on the melt, a hot ring where it touches the clay."""
    p = c.world
    r = np.hypot(p[..., 0], p[..., 2])
    swirl = np.stack([p[..., 0] * np.cos(r * .35) - p[..., 2] * np.sin(r * .35), r * 0, p[..., 0] * np.sin(r * .35) + p[..., 2] * np.cos(r * .35)], -1)
    n = clouds(swirl * np.array([.55, 1, 1.25]), 1.0, 91)
    g = np.select([n > .8, n > .7, n > .62, n > .3], [188, 210, 228, 243], 255)
    at_wall = np.maximum(np.maximum(np.abs(p[..., 0]), np.abs(p[..., 2])), (np.abs(p[..., 0]) + np.abs(p[..., 2])) * .78)
    g = np.where(at_wall > POT - .5, 255, g)
    c.px[..., :3] = g[..., None]


# ---- the anvil

TOP = 14.0                                    # the worked face, quite flat. AnvilShape.java has the same number, and the two that follow
PLATE = (-7.42, 7.42, -6.6, 4.6)              # x0, x1, z0, z1 of the face plate: the cells lie on x -7..7, z -4..4
RAIL = (-4.95, 13.21)                         # from this z on its front edge slopes down to this y: the rail with the strikes left lies there, x -7..7, z -6.3..-4.5
MZ = -.9                                      # the middle of the body, a little forward of the stump's
GRIP, HEAD = np.array([-3.5, 2.1, -7.25]), np.array([-3.5, 7.5, -7.25])      # the hammer at rest: where the hand holds it, the middle of its head
FACE = 2.75                                   # from the middle of the head to its striking face
STRIKE = np.array([[0, 0, -1], [-1, 0, 0], [0, 1, 0]], float)               # turns the hammer from rest to lying on the face: its face down, its haft toward the player


class Rings(Worn):
    """The sawn end of a trunk: rings round (x, z), cracks from the middle, scale and scorch from the work."""
    about = (0, 0)

    def tones(self, c):
        p = c.world
        x, z = p[..., 0] - self.about[0], p[..., 2] - self.about[1]
        r = np.hypot(x, z) * (1 + .07 * np.sin(np.arctan2(z, x) * 3 + 1))
        a = np.arctan2(z, x)
        t = self.tone + np.sin(r * 4.4 + clouds(p, 2.2, 5) * 1.5) * .1 + (speckle(p, .5, 6) - .5) * .12
        for k, (at, wide) in enumerate(((.5, .05), (2.1, .04), (3.9, .06), (5.2, .04))):
            off = np.abs((a - at + math.pi) % (2 * math.pi) - math.pi)
            t = np.where((off < wide * (r / 3)) & (r > 2), t - .22, t)
        t = t - smooth(4.9, 6.1, r) * .12 - (speckle(p, .5, 12) > .93) * .16
        return t - (1 - c.light) * self.shade


def rings(**more):
    m = Rings.__new__(Rings)
    m.__dict__.update(Mat(['20140B', '362314', '523720', '6F4E2F', '8D6840', 'A88253', 'C29E6C', 'D8BA8A'], tone=.64, shade=.5, **more).__dict__)
    return m


def bark_marks(c):
    """Deep furrows that run up the trunk, damp at the foot."""
    p = c.local
    f = clouds(p * np.array([1, .22, 1]), .8, 31)
    return -(f < .36) * .2 + (f > .68) * .1 - smooth(1.8, 0, c.world[..., 1]) * .14


def struck(c):
    """The worked face: brushed bright along its length, duller to the edges, a few dents of a slipped hammer and lines of a slipped chisel."""
    p = c.world
    x, z = p[..., 0], p[..., 2]
    d = (clouds(p * np.array([.35, 1, 1.6]), 1.2, 3) - .5) * .09 + smooth(7.4, 2.0, np.abs(x + .2)) * smooth(5.0, 1.6, np.abs(z)) * .15
    for px, pz in ((-5.2, 1.8), (-2.1, -2.4), (.4, 2.3), (1.9, -.9), (4.6, 2.6), (5.1, -2.7), (-4.4, -1.2), (-6.3, -3.6)):
        d = d - ((np.abs(x - px) < .5) & (np.abs(z - pz) < .5)) * .09 + ((np.abs(x - px) < .5) & (np.abs(z - pz - .75) < .25)) * .07
    for px, a, b in ((-.9, -3.2, -1.4), (2.9, .2, 2.0), (6.1, -1.1, .9), (-3.3, 2.6, 4.2)):
        d = d - ((np.abs(x - px) < .25) & (z > a) & (z < b)) * .13
    return d


def hammer_marks(c):
    return (clouds(c.world, 1.1, 51) > .63) * .09 - (clouds(c.world, .9, 57) > .7) * .1


def anvil():
    g = Forge('spirit_anvil', 2)
    f = g.part('base')
    stump(f)
    body(f)
    hanging(f)
    hammer(g)
    return g


STUMP = 5.8


def stump(f):
    bark = BARK.but(mark=bark_marks)
    f.prism('y', (0, 0), 6.0, 0, STUMP, bark.but(tone=.4), sides=12, caps=(False, True), cap=rings())
    rng = np.random.default_rng(4)
    for i in range(12):                                                     # slabs of bark, no two alike
        thick = rng.uniform(.5, .95)
        a = 30 * i
        o = turned(0, a, 0)
        high = STUMP - rng.uniform(.2, .8)
        put(f, np.array([0, high / 2, 0]) + o @ np.array([rng.uniform(-.2, .2), 0, -5.85 - thick / 2 + .3]), (3.15 + rng.uniform(-.25, .2), high, thick), bark.but(tone=.44 + .04 * (i % 3), seed=i), o)
    for a, tall, lean in ((350, 1.9, 25), (78, 1.7, 30), (140, 2.3, 22), (200, 1.8, 28), (248, 2.1, 26), (303, 1.7, 28)):      # the first of its roots
        o = turned(0, a, 0)
        put(f, np.array([0, tall * .42, 0]) + o @ np.array([0, 0, -6.5]), (2.4, tall, 1.3), bark.but(tone=.5, seed=a), o @ turned(lean, 0, 0))
    for y in (1.55, 4.2):
        f.prism('y', (0, 0), 6.75, y, y + .8, WORN_IRON.but(along='x'), sides=12)
    for a, y in ((0, 1.5), (0, 4.15), (150, 1.5), (210, 4.15)):                   # where the hoops are riveted together
        o = turned(0, a, 0)
        put(f, np.array([0, y + .45, 0]) + o @ np.array([0, 0, -6.8]), (1.9, 1.0, .35), DARK_IRON.but(tone=.5), o).draw(
            'north', lambda c: [c.dot(x, 1, '9AA0A8') for x in (0, c.w - 1)])


def body(f):
    """An armourer's anvil: a broad plate of steel on a thick block, drawn in to a strong waist and spreading again to its feet. All of it slopes, nothing is stepped."""
    iron = DARK_IRON.but(mark=hammer_marks, tone=.44, edge=.22)
    plain = iron.but(edge=.1, shade=.38)
    y = STUMP
    at = lambda hx, hz, up, more=0.0, z=MZ: (-hx - more, hx, z - hz, z + hz, up)       # 'more': longer toward the heel
    # four feet on one plate, each spiked to the wood
    f.box((-4.3, y, MZ - 2.9), (4.3, y + .75, MZ + 2.9), iron.but(tone=.4))
    for sx in (-1, 1):
        for sz in (-1, 1):
            f.box((sx * 2.3, y, MZ + sz * 1.7), (sx * 4.9, y + .85, MZ + sz * 3.7), iron.but(tone=.5, edge=.3))
            put(f, (sx * 4.3, y + .95, MZ + sz * 3.1), (.6, .6, .6), WORN_IRON.but(tone=.66), turned(0, 20 + 30 * sx, 0))
    # the waist
    flare(f, at(4.3, 2.95, y + .7), at(3.55, 2.35, y + 1.35), plain)
    flare(f, at(3.55, 2.35, y + 1.35), at(3.2, 2.1, y + 2.1), plain)
    f.box((-3.2, y + 1.9, MZ - 2.1), (3.2, y + 3.1, MZ + 2.1), plain)
    flare(f, at(3.2, 2.1, y + 2.95), at(3.7, 2.6, y + 3.75), plain)
    flare(f, at(3.7, 2.6, y + 3.75), at(5.2, 4.3, y + 5.1), plain.but(tone=.47))
    # a rib runs up into the block before and behind
    for s in (-1, 1):
        rib = iron.but(tone=.49, edge=.17)
        slab(f, (0, y + 1.2, MZ + s * 2.75), (0, y + 3.0, MZ + s * 2.5), (0, 0, s), 2.0, .8, rib)
        slab(f, (0, y + 2.9, MZ + s * 2.5), (0, y + 4.9, MZ + s * 4.75), (0, -.5, s), 2.0, .9, rib)
    # the block under the plate, its heel drawn out thin
    top, low, z0, z1 = 12.8, 10.75, PLATE[2] + .55, PLATE[3] - .55
    f.box((-4.6, low, z0), (6.9, top, z1), iron.but(edge=.3))
    slab(f, (-4.2, low - .02, (z0 + z1) / 2), (-7.2, 11.95, (z0 + z1) / 2), (-.3, -1, 0), z1 - z0 - .03, 1.4, iron.but(tone=.42))
    f.box((-7.05, 11.9, z0 + .01), (-4.5, top, z1 - .01), iron.but(tone=.46, edge=.3))
    # the plate of steel: flat, its front edge sloping down
    x0, x1, pz0, pz1 = PLATE
    side = worn(PLAIN_STEEL, along='x', tone=.42, edge=.24)
    steel = worn(PLAIN_STEEL, along='x', tone=.45, edge=.24, rough=.1, mark=struck)
    f.box((x0, top - .05, pz0), (x1, RAIL[1] - .06, pz1), side)
    f.box((x0, top, RAIL[0]), (x1, TOP, pz1), side, faces={'up': steel})
    slab(f, (0, RAIL[1], pz0), (0, TOP - .01, RAIL[0]), (0, 1, -.4), x1 - x0 - .02, .7, side.but(tone=.45, rough=.06))
    # the table and the horn, and a rib that carries them
    f.box((6.8, 10.35, MZ - 2.3), (8.45, 12.98, MZ + 2.3), iron.but(tone=.5, edge=.26)).draw('up', holes)
    slab(f, (3.4, y + 3.3, MZ), (8.1, 10.25, MZ), (.3, -1, 0), 2.6, 1.2, iron.but(tone=.47, edge=.2))
    horn(f)
    seal(f, (0, 11.78, z0 - .02), size=.86)


def horn(f):
    """Level on its back, which is worn bright, round below, its tip lifted a little. Twelve sides, each of three planks that lie along it."""
    at = ((8.3, 12.95, 1.5, 2.15), (9.6, 13.0, 1.28, 1.78), (10.85, 13.1, .88, 1.16), (11.88, 13.18, .36, .42))       # x, its back, half its height, half its width
    sides = 12
    def corners(x, top, tall, wide):
        a = (np.arange(sides + 1) + .5) * 2 * math.pi / sides
        k = 1 / math.cos(math.pi / sides)
        return np.stack([np.full(a.shape, x), top - tall + np.cos(a) * tall * k, MZ + np.sin(a) * wide * k], 1)
    f.prism('x', (12.82, MZ), .3, 10.5, 11.96, DARK_IRON.but(tone=.62, edge=0), sides=6, caps=(False, True))
    for n, (one, two) in enumerate(zip(at, at[1:])):
        p, q = corners(*one), corners(*two)
        for k in range(sides):
            a, b = (p[k] + p[k + 1]) / 2, (q[k] + q[k + 1]) / 2
            out = np.cross(p[k + 1] - p[k], b - a)
            out = out if out @ (a - [a[0], one[1] - one[2], MZ]) > 0 else -out
            up = out[1] / np.linalg.norm(out)
            wide = np.linalg.norm(p[k + 1] - p[k]) * .75 + np.linalg.norm(q[k + 1] - q[k]) * .25
            slab(f, a, b, out, wide, max(.32, two[2] * .7), DARK_IRON.but(tone=.5 + .17 * max(0, up) + .04 * min(0, up), edge=0, rough=.07, shade=.22, along='y', seed=n * 12 + k), (.05, .04))


def holes(c):
    """In the table: the square hole for tools and the round one for punching."""
    for pz, r in ((MZ + 1.0, .5), (MZ - 1.25, .26)):
        on = (np.abs(c.world[..., 0] - 7.95) < .26) & (np.abs(c.world[..., 2] - pz) < r)
        c.px[on] = rgb('08090A')


def hanging(f):
    """What a smith wants at hand: tongs on a hook, a shelf with punch and chisel, a rag."""
    # the fork for the hammer
    x, y, z = HEAD
    low = y - 1.55
    for s in (-1, 1):
        f.box((x + s * .68, low, z - 1.35), (x + s * 1.2, low + .48, -3.9), WORN_IRON.but(along='z'))
        f.box((x + s * .68, low + .4, z - 1.47), (x + s * 1.2, low + .85, z - 1.09), WORN_IRON.but(tone=.6))
    f.box((x - 1.75, low - .1, -5.9), (x + 1.75, low + .6, -5.1), DARK_IRON.but(tone=.52, along='x')).draw('up', lambda c: [c.dot(x, c.h // 2, '9AA0A8') for x in (0, c.w - 1)])
    # the tongs
    x, z, d = 3.4, -7.05, -.45
    f.box((x - .35, 5.72 + d, -7.65), (x + .35, 6.3 + d, -4.9), DARK_IRON.but(tone=.5))
    for s in (-1, 1):
        k = z - .22 * s
        iron = WORN_IRON.but(along='y', tone=.5 + .05 * s)
        put(f, (x + s * .6, 3.3 + d, k), (.48, 5.3, .42), iron, turned(0, 0, s * 9))
        put(f, (x - s * .12, 6.25 + d, k), (.72, 1.3, .44), iron, turned(0, 0, s * 22))
        put(f, (x - s * .66, 7.45 + d, k), (.5, 1.6, .46), iron, turned(0, 0, s * 16))
        put(f, (x - s * .55, 8.7 + d, z), (.46, 1.5, .8), iron.but(tone=.62), turned(0, 0, -s * 14))
    f.prism('z', (x, 6.05 + d), .45, z - .55, z + .5, BRASS, sides=6, caps=(True, False))
    # the shelf under the horn
    d = -.25
    f.box((5.4, 4.3 + d, -3.0), (9.5, 4.85 + d, 3.0), OAK.but(along='z', tone=.55))
    for s in (-1, 1):
        put(f, (7.6, 3.3 + d, s * 2.1), (3.0, .5, .55), DARK_IRON.but(tone=.5), turned(0, 0, 42))
    f.box((9.35, 4.5 + d, -3.0), (9.7, 5.3 + d, 3.0), OAK.but(along='z', tone=.48))
    for k, (z, tall, lean) in enumerate(((-2.1, 3.3, 5), (-.9, 2.6, -6))):          # a punch and a chisel in their holes
        R = turned(0, 25 + 30 * k, 0) @ turned(0, 0, lean)
        put(f, np.array([7.9, 4.5 + d, z]) + R @ np.array([0, tall / 2, 0]), (.7, tall, .7), WORN_IRON.but(along='y', tone=.5), R)
        put(f, np.array([7.9, 4.5 + d, z]) + R @ np.array([0, tall, 0]), (1.0, .4, 1.0), WORN_IRON.but(tone=.74), R)
    cloth = CLOTH
    f.box((7.2, 4.8 + d, .3), (9.7, 5.15 + d, 2.6), cloth)
    f.box((9.6, 2.6 + d, .35), (9.95, 5.13 + d, 2.55), cloth.but(tone=.56))
    f.box((9.5, 2.1 + d, .75), (9.86, 2.8 + d, 1.75), cloth.but(tone=.48))


def hammer(g):
    """At rest its head lies in the fork, face to +x, the haft hangs down."""
    h = g.part('hammer', pivot=GRIP)
    x, y, z = HEAD
    iron = DARK_IRON.but(tone=.5, edge=.36)
    h.box((x - 1.0, y - 1.05, z - 1.05), (x + 1.0, y + 1.05, z + 1.05), iron)
    h.box((x + .95, y - .85, z - .85), (x + 1.6, y + .85, z + .85), iron.but(tone=.42))
    h.prism('x', (y, z), 1.2, x + 1.5, x + FACE - .25, iron.but(tone=.54), sides=8, caps=(True, True))
    h.prism('x', (y, z), 1.08, x + FACE - .3, x + FACE, PLAIN_STEEL.but(tone=.52, edge=.2), sides=8, caps=(False, True))
    h.box((x - 2.3, y - .5, z - .93), (x - .9, y + .5, z + .93), iron)          # the peen, a blunt wedge
    for s in (-1, 1):
        put(h, (x - 1.72, y + s * .41, z), (2.0, .84, 1.88 - .02 * s), iron.but(tone=.5), turned(0, 0, s * 15))
    h.box((x - 2.95, y - .38, z - .92), (x - 2.6, y + .38, z + .92), PLAIN_STEEL.but(tone=.5))
    wood = OAK.but(tone=.6, along='y')
    h.box((x - .55, 4.0, z - .42), (x + .55, y + 1.45, z + .42), wood)
    h.box((x - .12, y + 1.2, z - .3), (x + .12, y + 1.55, z + .3), PLAIN_STEEL.but(tone=.6))
    h.box((x - .62, .8, z - .5), (x + .62, 4.2, z + .5), HIDE.but(tone=.5, along='x', mark=lambda c: -(np.floor((c.world[..., 1] + c.world[..., 0] * .5) * 2) % 3 == 0) * .22))
    h.box((x - .7, .3, z - .58), (x + .7, .9, z + .58), BRASS)


def struck_at(x=0.0, z=0.0, up=0.0, tip=0.0):
    """The hammer's pose (turn, move) with its face on the anvil's face at x, z; 'up' over it, its head tipped back by 'tip' degrees."""
    R = turned(tip, 0, 0) @ STRIKE
    face = HEAD + np.array([FACE, 0, 0])
    return R, np.array([x, TOP + up, z]) - GRIP - R @ (face - GRIP)


def swing(k, x=0.0, z=0.0, up=0.0):
    """The hammer's pose on its way from the fork (k 0) to the blow (k 1). It comes toward the smith and up in an arc, so that it gets round the anvil's edge."""
    turn = math.radians(120 * k)
    a, b, c = np.array([1, -1, -1]) / math.sqrt(3)
    K = np.array([[0, -c, b], [c, 0, -a], [-b, a, 0]])
    return np.eye(3) + math.sin(turn) * K + (1 - math.cos(turn)) * K @ K, struck_at(x, z, up)[1] * k + np.array([0, 5, -9]) * math.sin(k * math.pi)


# ---- the billet

class Bar(Hot):
    """The billet: hottest in the middle, cooler to its ends, flakes of scale on its skin."""

    def paint(self, c):
        px = super().paint(c)
        p = c.world
        cool = smooth(2.8, 5.2, np.abs(p[..., 0] + .3)) * .12 + c.edge * .05
        flakes = (clouds(p * np.array([.7, 1, 1]), .75, 63) + speckle(p, .5, 64) * .3) > 1.04
        g = np.where(flakes, 150, px[..., 0] * (1 - np.round(cool * 12) / 12))
        px[..., :3] = g.astype(np.uint8)[..., None]
        return px


def billet():
    g = Piece('spirit_billet', 2)
    b = g.part('bar')
    skin = Bar(low=.86, high=1, crust=.1, dark=.7, cell=1.6, seed=17, rim=.04)
    # drawn out by hand: its two halves not quite in line, each with its corners beaten down
    for x0, x1, low, high, z0, z1 in ((-5.2, -4.3, .3, 1.65, -1.2, 1.15), (-4.4, .5, 0, 2.0, -1.55, 1.45), (.4, 4.3, 0, 1.7, -1.45, 1.75), (4.2, 5.1, .3, 1.4, -1.1, 1.4)):
        b.box((x0, low, z0 + .35), (x1, high, z1 - .35), skin)
        b.box((x0 + .02, low + .35, z0), (x1 - .02, high - .4, z1), skin)
    return g


# ---- looks

def scale(x, y, z):
    return np.diag([float(x), float(y), float(z)])


HOT_PARTS = {'coals': 'fire', 'flames': 'flame', 'flames_top': 'flame', 'melt': 'melt', 'bar': 'bar'}


def scene(g, poses=None, hide=(), base=None, **heats):
    """[(quads, picture)]: everything of g but 'hide', each glowing part in its heat (fire=, melt=, bar=: 0..1)."""
    poses, out = poses or {}, []
    heats.setdefault('flame', min(.78, heats.get('fire', 0) + .08))
    for kind in (None, 'fire', 'flame', 'melt', 'bar'):
        names = [n for n in g.parts if HOT_PARTS.get(n) == kind and n not in hide]
        if names:
            out.append((g.quads(poses, names), g.image if kind is None else g.tinted(0, [heat(heats.get(kind, 0))] * 3)))
    return out


def squeeze(k):
    """How high the bag stands (1 open) when the bellows are pressed by k (0..1)."""
    return math.tan(math.radians(OPEN + (PRESSED - OPEN) * k)) / math.tan(math.radians(OPEN))


def pumped(k, bowl=None):
    """The crucible's moving parts with the bellows pressed by k (0..1) and the bowl filled by 'bowl' (0..1)."""
    angle = OPEN + (PRESSED - OPEN) * k
    poses = {'bellows_top': (turned(angle - OPEN, 0, 0), (0, 0, 0)), 'bellows_bag': (scale(1, squeeze(k), 1), (0, 0, 0))}
    if bowl is not None:
        poses['melt'] = (np.eye(3), (0, (BOWL_FULL - BOWL_LOW) * bowl, 0))
    return poses


@functools.cache
def _room():
    g = Gear('room', 1)
    a, b = (Mat([c], 'none') for c in ('8A8D92', '7F8287'))
    p = g.part('all')
    for i in range(-2, 2):
        for j in range(-3, 2):
            p.box((i * 16 - 8 + 8, -1, j * 16 - 8 + 8), (i * 16 + 8 + 8, 0, j * 16 + 8 + 8), a if (i + j) % 2 else b, only=('up',))
    g.paint(rays=2)
    return g


def floor():
    return (_room().quads(), _room().image)


def smith():
    """A player in front of the block, looking at it."""
    return (moved(PLAYER(), turned(0, 180, 0), np.array([0, 0, -21])), _skin())


def eye(items, at=(0, 9, 0), stand=(0, 26, -24), size=(640, 480), fov=50, back=(70, 76, 86)):
    """As a player sees it who stands there."""
    return render(items, stand, at, size, fov=fov, back=back)


def icon(g, tip, yaw, roll=0, size=15.6, offset=(8, 0, 8), up=0.0):
    return g.in_slot(tip, yaw, roll, size, offset, up)


def in_slot_look(items, gui, offset, size=(256, 256)):
    """A model in an inventory slot, 'gui' being its display entry."""
    R, t = place(gui, 1.0, offset)
    return render([(moved(q, R, t), im) for q, im in items], (0, 0, 100), (0, 0, 0), size, ortho=16, back=(139, 139, 139), smooth=2)


# ---- files

def rewrite(path, change):
    """Opens one of the json files that Station.save wrote and puts something into it."""
    with open(os.path.join(ASSETS, path)) as file:
        data = json.load(file)
    change(data)
    write_json(path, data)


STATION_ICON = dict(tip=30, yaw=203)
EMBERS = .44                                  # the heat of the coals in the item
BILLET_COLD = 0x4A4C52
BILLET_SHOW = {
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [.5, .5, .5]},
    'fixed': {'rotation': [-90, 0, 45], 'translation': [0, 0, -1], 'scale': [1.1, 1.1, 1.1]},
    'head': {'rotation': [0, 0, 0], 'translation': [0, 9, 0], 'scale': [1, 1, 1]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 1], 'scale': [.55, .55, .55]},
    'firstperson_righthand': {'rotation': [0, 45, 8], 'translation': [0, 2.5, 0], 'scale': [.6, .6, .6]},
    'firstperson_lefthand': {'rotation': [0, 225, -8], 'translation': [0, 2.5, 0], 'scale': [.6, .6, .6]},
}


def save_station(g):
    g.save()
    path = os.path.join(ASSETS, 'textures', 'block', 'spirit_forge', g.name + '.png')         # no clear spot in the block's own texture (flames are
    solid = np.array(g.image)                                               # drawn from the mesh's): it stays a solid block
    solid[..., 3] = 255
    Image.fromarray(solid).save(path, optimize=True)
    gui = icon(g, **STATION_ICON)
    rewrite(f'models/item/spirit_forge/{g.name}.json', lambda d: d.update(display={'gui': gui}))
    if 'coals' in g.parts:                                                  # the item has nobody to tell it how hot it is
        rewrite(f'items/{g.name}.json', lambda d: d['model'].update(tints=[{'type': 'minecraft:constant', 'value': int(heat(EMBERS), 16)}]))


def save_billet(g):
    ref = f'{NS}:item/spirit_forge/spirit_billet'
    g.write_texture('item/spirit_forge/spirit_billet')
    g.write_mesh('spirit_billet')
    write_json('models/item/spirit_forge/spirit_billet.json', {
        'credit': 'Circle Of Inevitability, made by tools/model_gen/spirit_forge', 'texture_size': list(g.image.size), 'gui_light': 'side',
        'textures': {'0': ref, 'particle': ref}, 'display': {**BILLET_SHOW, 'gui': icon(g, 30, 200, -22, 15.4, (8, 7, 8))}, 'elements': g.elements((8, 7, 8))})
    write_json('items/spirit_billet.json', {'model': {'type': 'minecraft:model', 'model': ref, 'tints': [
        {'type': 'minecraft:custom_model_data', 'index': 0, 'default': BILLET_COLD}]}})


def main():
    p = argparse.ArgumentParser()
    p.add_argument('--look')
    a = p.parse_args()
    for g in (crucible(), anvil(), billet()):
        g.paint()
        found = g.clashes()
        print(f'{g.name}: {len(g.boxes())} boxes ({", ".join(f"{n} {len(q.boxes)}" for n, q in g.parts.items())}), texture {g.image.size}, {len(found)} clashes')
        if a.look:
            look(g, a.look)
        elif g.name == 'spirit_billet':
            save_billet(g)
        else:
            save_station(g)


def look(g, folder):
    os.makedirs(folder, exist_ok=True)
    fire = ('flames', 'flames_top', 'melt')
    if g.name == 'spirit_crucible':
        pictures = [view(scene(g, pumped(0), hide=fire, fire=.02), 0, 30), view(scene(g, pumped(1, .9), fire=.68, melt=.86), 0, 30),
                    view(scene(g, pumped(0), hide=fire, fire=.02), 40, 25), view(scene(g, pumped(.5, .9), fire=.68, melt=.86), -40, 30),
                    view(scene(g, pumped(0), hide=fire, fire=.3), 90, 12), view(scene(g, pumped(0), hide=fire, fire=.3), 180, 20)]
    elif g.name == 'spirit_anvil':
        pictures = [view(scene(g, {'hammer': pose} if pose else None), yaw, pitch) for yaw, pitch, pose in (
            (0, 30, None), (0, 30, struck_at()), (40, 25, None), (-40, 25, struck_at(1, 0, 7, -50)), (90, 12, None), (180, 20, None))]
    else:
        pictures = [view(scene(g, bar=t), -35, 28, (480, 320)) for t in (.05, .3, .5, .65, .8, .95)]
    sheet(pictures, 2).save(os.path.join(folder, g.name + '.png'))


if __name__ == '__main__':
    main()
