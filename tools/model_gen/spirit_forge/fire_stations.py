"""The two stations of the fire: spirit_crucible (furnace, bowl and bellows) and spirit_anvil (with its hammer), and spirit_billet, the glowing bar
that goes from one to the other. See docs/SPIRIT_FORGE.md, "Models and looks", and forge_kit.Station.

    python3 tools/model_gen/spirit_forge/fire_stations.py                  writes every file
    python3 tools/model_gen/spirit_forge/fire_stations.py --look DIR       pictures only

(0, 0, 0) is the middle of the block's floor, the player stands at -z and so sees +x on the left. What the game moves, and how far:

    bellows_top    open at rest; pressed: turn x by PRESSED - OPEN degrees. handle hangs on it (turn it back by half of that and the grip stays level)
    bellows_bag    scale y by squeeze(pump) round its pivot
    melt           empty at rest; full: BOWL_FULL - BOWL_LOW up. Hide it in an empty bowl
    flames         shown while it burns; flames_top (round the bowl) hangs on it: make that one flicker with scale y .8 to 1.15
    hammer         in its fork at rest; struck_at(x, z) is the pose with its face flat on the anvil there: turn (90, 0, -90), move (3.3 + x, 14.85, 1.1 + z).
                   On the way it has to rise by 6 and come 6 toward the smith (times sin of the way), or it goes through the anvil's edge
    the billet     lies in FREE on the anvil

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


def rivets(c, every=5, at=None, colour=('7A818A', '23262B'), inset=1):
    """Two-pixel rivet heads in a row along a strip."""
    along = c.w if c.w >= c.h else c.h
    across = (min(c.w, c.h) - 1) // 2 if at is None else at
    for i in range(inset, along - inset, every):
        for d, col in ((0, colour[0]), (1, colour[1])):
            x, y = (i, across + d) if c.w >= c.h else (across, i + d)
            c.dot(x, y, col)


# ---- the crucible

FX = -2.1                                     # the furnace's middle; the bellows stand on its other side
BOWL_LOW, BOWL_FULL = 11.35, 14.45            # the melt's surface, empty and full
BX, HINGE = 7.5, (5.25, 3.6)                  # the bellows' middle line, and their hinge (y, z)
OPEN, PRESSED = 25.0, 3.0                     # how far the upper board stands open, and pressed (degrees)


def furnace_soot(p):
    """Where smoke has blackened the stones: over the fire mouth and round the top."""
    x, y, z = p[..., 0] - FX, p[..., 1], p[..., 2]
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
    courses = ((2.05, 4.25, 5.85), (4.25, 6.3, 5.65), (6.3, 8.35, 5.45))
    for n, (lo, hi, half) in enumerate(courses):
        out = lambda: half + rng.uniform(-.05, .3)
        for sx in (-1, 1):
            for sz in (-1, 1):
                lx, lz = (3.4, 2.2) if (n + (sx * sz > 0)) % 2 else (2.2, 3.4)
                if sz < 0 and lx > 3:
                    lx = 2.75
                ox, oz = out(), out()
                part.box((FX + sx * (half - lx), lo + gap, sz * (half - lz)), (FX + sx * ox, hi - gap, sz * oz), pick())
        for side in (1, 2, 3):                               # back, left, right: what is between the corners
            if side == 1:
                a, b = -half + (3.4 if n % 2 else 2.2), half - (3.4 if (n + 1) % 2 else 2.2)
            else:
                sx = 1 if side == 2 else -1
                a, b = (e * (half - (2.2 if (n + (sx * e > 0)) % 2 else 3.4)) for e in (-1, 1))
            cut = a + (b - a) * rng.uniform(.38, .62)
            for lo2, hi2 in ((a, cut), (cut, b)):
                o = out()
                if side == 1:
                    part.box((FX + lo2 + gap * 2, lo + gap, half - 1.1), (FX + hi2 - gap * 2, hi - gap, o), pick())
                else:
                    part.box((FX + sx * (half - 1.1), lo + gap, lo2 + gap * 2), (FX + sx * o, hi - gap, hi2 - gap * 2), pick())


def mixed(a, b, t):
    return [mix(p, q, t)[:3] for p, q in zip(a.ramp, b.ramp)]


def crucible():
    g = Forge('spirit_crucible', 2)
    f = g.part('base')
    brick = FIREBRICK.but(mark=stone_marks)

    # an iron tray on four feet carries it
    for sx in (-1, 1):
        for sz in (-1, 1):
            x, z = FX + sx * 4.7, sz * 4.7
            f.box((x - 1.35, 0, z - 1.35), (x + 1.35, .55, z + 1.35), DARK_IRON)
            f.box((x - .9, .5, z - .9), (x + .9, 1.4, z + .9), DARK_IRON.but(tone=.34))
    f.box((FX - 6.1, 1.3, -6.1), (FX + 6.1, 2.1, 6.1), WORN_IRON).draw(('north', 'south', 'west', 'east'), lambda c: rivets(c, 6, 0, inset=2))

    # the core behind the stones, hollow where the fire burns
    f.box((FX - 5.1, 2.0, -5.1), (FX - 2.5, 8.6, 5.1), MORTAR, faces={'east': SOOT})
    f.box((FX + 2.5, 2.0, -5.1), (FX + 5.1, 8.6, 5.1), MORTAR, faces={'west': SOOT})
    f.box((FX - 2.5, 2.0, -.6), (FX + 2.5, 8.6, 5.1), MORTAR, faces={'north': SOOT})
    f.box((FX - 2.5, 6.9, -5.1), (FX + 2.5, 8.6, -.6), MORTAR, faces={'down': SOOT})
    f.box((FX - 2.5, 2.0, -5.1), (FX + 2.5, 2.7, -.6), SOOT)
    stones(f)

    # the fire mouth: two stones a side, seven in the arch, an iron sill and a low grate
    f.box((FX - 2.8, 6.6, -5.45), (FX + 2.8, 8.3, -4.9), ROCK.but(tone=.56, mark=stone_marks))
    spring, inner, outer = 4.5, 2.3, 3.65
    for s in (-1, 1):
        f.box((FX + s * 2.3, 2.15, -6.45), (FX + s * 3.6, 3.35, -4.6), brick.but(tone=.5))
        f.box((FX + s * 2.3, 3.47, -6.35), (FX + s * 3.8, 4.55, -4.6), brick.but(tone=.56, seed=7))
    for i in range(7):
        a = math.radians(180 * (i + .5) / 7)
        key = i == 3
        o = outer + (.5 if key else .12 * (i % 2))
        r = (inner + o) / 2
        wide = 2 * inner * math.tan(math.pi / 14) * 1.22
        put(f, (FX + r * math.cos(a), spring + r * math.sin(a), -5.55 - (.18 if key else 0)), (o - inner, wide, 1.7 + .1 * (i % 3) + (.2 if key else 0)),
            brick.but(tone=.5 + .05 * (i % 3) + (.06 if key else 0), seed=20 + i), turned(0, 0, math.degrees(a)))
    f.box((FX - 3.0, 2.05, -7.5), (FX + 3.0, 2.5, -4.9), WORN_IRON)
    f.box((FX - 3.0, 2.0, -7.7), (FX + 3.0, 2.8, -7.4), DARK_IRON.but(tone=.5))
    for i in range(5):
        x = FX - 1.8 + .9 * i
        f.box((x - .17, 2.4, -6.2), (x + .17, 4.25, -5.86), DARK_IRON)
        f.box((x - .17, 4.2, -6.2), (x + .17, 4.65, -5.86), DARK_IRON.but(tone=.6), turn=(0, 45, 0))
    f.box((FX - 2.35, 3.72, -6.26), (FX + 2.35, 4.06, -5.8), WORN_IRON)

    # a band of iron under the top, its corners clasped
    y0, y1, half = 8.25, 9.0, 5.72
    for s in (-1, 1):
        f.box((FX - half, y0, s * half), (FX + half, y1, s * (half - .5)), WORN_IRON).draw(('north', 'south'), lambda c: rivets(c, 7, 0, inset=5))
        f.box((FX + s * half, y0, -half + .5), (FX + s * (half - .5), y1, half - .5), WORN_IRON).draw(('west', 'east'), lambda c: rivets(c, 7, 0, inset=4))
        for t in (-1, 1):
            f.box((FX + s * (half - 1.5), y0 - .9, t * (half - 1.5)), (FX + s * (half + .2), y1 + .2, t * (half + .2)), DARK_IRON.but(tone=.52)).draw(
                ('north', 'south', 'west', 'east'), lambda c: [c.dot(c.w // 2 + dx, c.h // 2 + dy, '9AA0A8' if dx + dy == 0 else '202327') for dx, dy in ((0, 0), (0, 1))])
    f.box((FX - half + .3, 8.4, -half + .3), (FX + half - .3, 8.85, half - .3), ROCK.but(mark=lambda c: -.2 - .1 * (speckle(c.world, .5, 3) > .7)), only=('up',))

    # the collar of firebrick, the fire shows between it and the bowl
    ring(f, (FX, 0), 5.4, 1.15, 8.75, 10.35, lambda i: brick.but(tone=.5 + .06 * (i % 3), seed=40 + i), sides=10, tilt=-3, wide=.96)
    f.prism('y', (FX, 0), 4.5, 8.7, 9.1, SOOT, sides=10, caps=(False, True))

    # the back: a small iron door for the ash
    f.box((FX - 1.9, 3.0, 5.7), (FX + 1.9, 6.1, 6.2), DARK_IRON.but(tone=.36))
    f.box((FX - 1.55, 3.3, 6.0), (FX + 1.55, 5.8, 6.45), WORN_IRON).draw('south', slots)
    for y in (3.7, 5.2):
        f.box((FX + .9, y - .2, 6.2), (FX + 2.15, y + .2, 6.6), DARK_IRON.but(tone=.6))
    f.box((FX - 1.3, 4.3, 6.3), (FX - .9, 4.8, 6.85), BRASS)

    # an anchor plate on the free side: the tie rod that holds the stones together
    f.prism('x', (5.3, .6), 1.5, FX - 6.25, FX - 5.5, DARK_IRON.but(tone=.5), sides=8, caps=(True, False))
    put(f, (FX - 6.25, 5.3, .6), (.3, .55, 2.5), WORN_IRON, turned(0, 0, 0))
    put(f, (FX - 6.24, 5.3, .6), (.3, 2.5, .55), WORN_IRON, turned(0, 0, 0))
    put(f, (FX - 6.45, 5.3, .6), (.6, .95, .95), WORN_IRON.but(tone=.6), turned(45, 0, 0))

    bowl(f)
    bellows(g, f)
    fire(g)
    return g


def slots(c):
    for y in range(1, c.h - 1, 2):
        for x in range(1, c.w - 1):
            c.dot(x, y, '0A0909')


def clay_marks(c):
    """Scorched from below, glazed drips from the rim."""
    p = c.world
    y = p[..., 1]
    d = -smooth(12.9, 9.6, y + (clouds(p, 1.3, 5) - .5) * 2.2) * .5
    a = np.arctan2(p[..., 2], p[..., 0] - FX) * 5.5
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
    clay = CLAY.but(mark=clay_marks)
    inside = CLAY.but(tone=.3, edge=0, shade=.12, mark=lambda c: -smooth(14.8, 11.5, c.world[..., 1]) * .18)
    at = (FX, 0)
    f.box((FX - 2.4, 8.8, -2.4), (FX + 2.4, 10.1, 2.4), SOOT)
    f.prism('y', at, 3.65, 10.0, 11.3, clay, sides=12, cap=inside)
    lip = 3                                                                 # the side that faces -x has the lip
    ring(f, at, 3.95, .8, 11.1, 14.2, clay, tilt=11, faces={'south': inside}, skip=('down',))
    ring(f, at, 4.72, 1.1, 14.0, 15.1, lambda i: clay.but(tone=.7 + .03 * (i % 2)), tilt=4, keep=lambda i: i != lip, faces={'south': inside.but(tone=.42)}, skip=('down',) * 0)
    # the pouring lip, like a jug's: two cheeks that meet, a floor between them, a chin under it
    x, top = FX - 3.9, 15.1
    for s in (-1, 1):
        put(f, (x - 1.35, top - .58, s * .98), (3.3, 1.15, .8), clay.but(tone=.7), turned(0, -s * 17, 0) @ turned(0, 0, -4), faces={'north' if s > 0 else 'south': inside.but(tone=.42)})
    put(f, (x - 1.3, top - 1.05, 0), (3.5, .6, 1.3), clay.but(tone=.6), turned(0, 0, -4), faces={'up': inside.but(tone=.42)})
    put(f, (x - 1.0, top - 1.85, 0), (2.7, .8, 1.5), clay.but(tone=.56), turned(0, 0, -33))
    # an iron hoop, four legs on the collar, a seal in front, a ring behind
    ring(f, at, 4.38, .4, 12.3, 13.1, WORN_IRON, tilt=11)
    for a in (45, 135, 225, 315):
        o = turned(0, a, 0)
        leg = lambda r, y: np.array([FX, y, 0]) + o @ np.array([0, 0, -r])
        put(f, leg(4.72, 11.75), (1.0, 3.0, .5), DARK_IRON.but(tone=.5), o @ turned(-9, 0, 0)).draw('north', lambda c: [c.dot(x, 1, col) for x, col in ((0, 'E5C96C'), (1, '82601F'))])
        put(f, leg(4.8, 10.5), (1.5, .45, 1.4), DARK_IRON.but(tone=.56), o)
    seal(f, (FX, 12.65, -4.8), turned(-11, 0, 0))
    f.box((FX - .55, 12.1, 4.5), (FX + .55, 13.3, 5.2), DARK_IRON.but(tone=.5))
    for dx in (-1, 1):
        f.box((FX + dx * 1.05, 11.0, 5.2), (FX + dx * 1.4, 12.6, 4.85), WORN_IRON)
    f.box((FX - 1.4, 10.65, 5.22), (FX + 1.4, 11.0, 4.87), WORN_IRON)
    f.box((FX - 1.4, 12.5, 5.18), (FX + 1.4, 12.82, 4.89), WORN_IRON)


# ---- its bellows

def bellows(g, f):
    H = np.array([BX, *HINGE])
    long, wide, narrow, front = 10.9, 6.3, 2.4, 6.6                          # from the hinge to the broad end; where it begins to taper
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
        put(f, (BX + s * 2.45, 2.2, -5.2), (1.05, 4.5, 1.05), OAK.but(along='y', tone=.44), turned(0, 0, -s * 7))
        put(f, (BX + s * 2.72, .35, -5.2), (1.35, .7, 1.35), DARK_IRON, None)
    f.box((BX - 2.5, 1.6, -5.5), (BX + 2.5, 2.35, -4.9), OAK.but(along='x', tone=.5))
    f.box((BX - 3.0, 3.75, -5.75), (BX + 3.0, 4.5, -4.65), OAK.but(along='x', tone=.4))
    f.box((BX - .6, .5, 1.9), (BX + .6, 4.5, 3.1), OAK.but(along='y', tone=.44))
    f.box((BX - .85, 0, 1.65), (BX + .85, .7, 3.35), DARK_IRON)
    put(f, (BX, 1.65, -1.55), (.7, .7, 7.0), OAK.but(along='z', tone=.42), turned(0, 0, 0))

    # the nozzle: a block that holds the hinge, and an iron pipe round the corner into the fire
    f.box((BX - 1.55, 4.1, 3.3), (BX + 1.55, 6.35, 4.9), OAK.but(tone=.38, along='x')).draw('up', lambda c: rivets(c, 4, 0, ('F0D37A', '5C3F17')))
    f.prism('z', (BX, 5.2), .95, 4.85, 5.5, BRASS, sides=8, caps=(False, True))
    f.prism('z', (BX, 5.2), .7, 5.4, 6.35, DARK_IRON, sides=8, caps=(False, True))
    f.prism('x', (5.2, 5.9), .72, FX + 5.6, BX + .55, DARK_IRON.but(along='x'), sides=8, caps=(False, True))
    f.prism('x', (5.2, 5.9), 1.0, FX + 5.9, FX + 6.5, BRASS, sides=8, caps=(False, True))

    # the upper board
    t = g.part('bellows_top', pivot=H)
    leaf(t, up, .45, .85, oak, draw=studs)
    at = lambda x, y, d: H + up @ np.array([x, y, -d])
    strap = DARK_IRON.but(along='z', tone=.48)
    put(t, at(0, .95, 6.3), (1.0, .3, 9.4), strap, up).draw('up', lambda c: rivets(c, 6, 0, inset=2))
    put(t, at(0, .93, 7.6), (6.5, .3, .9), strap.but(along='x'), up).draw('up', lambda c: rivets(c, 4, 0, inset=1))
    t.prism('x', (HINGE[0], HINGE[1]), .55, BX - 1.3, BX + 1.3, BRASS, sides=6)

    # the folds: three leather pleats, each rising to a ridge; they all meet in the hinge
    bag = g.part('bellows_bag', pivot=H)
    n = 3
    each = OPEN / n
    for i in range(n):
        R = turned(each * (i + .5), 0, 0)
        fold = 2 * long * math.tan(math.radians(each / 2))
        for broad, high, tone, edge in ((-.8, 1.02, .3, 0), (-.42, .64, .42, .1), (-.06, .27, .56, .3)):
            leaf(bag, R, 0, fold * high, HIDE.but(tone=tone, edge=edge, seed=3 + i, along='z'), grow=broad - .02 * i, whole=False)

    h = g.part('handle', pivot=at(0, .9, 10.2), parent='bellows_top')
    put(h, at(0, 1.45, 11.2), (.95, .95, 6.2), OAK.but(along='z', tone=.58), up)
    put(h, at(0, 1.45, 8.9), (1.5, 1.35, .7), DARK_IRON.but(tone=.55), up)
    put(h, at(0, 1.45, 10.7), (1.5, 1.35, .7), DARK_IRON.but(tone=.55), up)
    for a in (0, 45):                                                           # a round grip across, for both hands
        put(h, at(0, 1.45, 14.1), (4.6 - a * .001, .84, .84), OAK.but(along='x', tone=.66), up @ turned(a, 0, 0))
    for s in (-1, 1):
        put(h, at(s * 2.15, 1.45, 14.1), (.45, 1.15, 1.15), BRASS, up)
    put(h, at(0, 1.45, 14.1), (1.15, 1.2, 1.2), DARK_IRON.but(tone=.55), up)


# ---- its fire

def tongue(c, seed, count, strength=1.0):
    """Flames standing side by side on the lower edge of the picture: broad and nearly solid at the root, licking to a side, a spark over the tip."""
    rng = np.random.default_rng(seed)
    u = (np.arange(c.w) + .5) / c.w
    if c.face == 'south':
        u = 1 - u
    v = 1 - (np.arange(c.h) + .5) / c.h                                     # 0 at the root
    hot = np.zeros((c.h, c.w))
    for i in range(count):
        tall = (1, .68, .84)[i % 3] * rng.uniform(.92, 1)
        mid, half = (i + .5) / count, .56 / count
        sway = rng.choice((-1, 1)) * rng.uniform(.14, .22)
        for j, t in enumerate(v):
            k = t / tall
            if k >= 1:
                continue
            at = mid + sway * math.sin(k * 4.4) * k ** .7
            reach = half * (1 - k ** 1.25) * (1 + .25 * math.sin(k * 3.1))
            hot[j] = np.maximum(hot[j], np.clip(1 - (np.abs(u - at) / max(reach, 1e-3)) ** 1.5, 0, 1) * (1 - k * .5))
    g = np.select([hot > .62, hot > .34, hot > .04], [255, 232, 205], 0)
    a = np.select([hot > .62, hot > .34, hot > .04], [240, 205, 125], 0) * strength
    c.px[..., :3] = g[..., None]
    c.px[..., 3] = a


FLAME = Mat(['FFFFFF'], 'none', glow=15).but(tint=VEIN)


def fire(g):
    rng = np.random.default_rng(5)
    coals = g.part('coals', pivot=(FX, 2.7, -3))
    coal = lambda: Hot(low=.66, high=1, crust=rng.uniform(.34, .5), dark=.2, cell=rng.uniform(.8, 1.3), seed=int(rng.integers(1, 99)), rim=.08, top=.1)
    lump = lambda x, y, z, s: put(coals, (x, y, z), s * rng.uniform(.8, 1.15, 3), coal(), turned(*rng.uniform(-38, 38, 3)))
    coals.box((FX - 2.45, 2.72, -5.7), (FX + 2.45, 3.3, -.65), Hot(low=.78, high=1, crust=.2, cell=.8, seed=8, rim=0), only=('up', 'north'))
    for z, y, many in ((-4.9, 3.5, 4), (-3.6, 4.0, 3), (-2.2, 4.5, 3)):
        for i in range(many):
            lump(FX - 1.8 + 3.6 * i / (many - 1) + rng.uniform(-.2, .2), y + rng.uniform(-.15, .2), z + rng.uniform(-.3, .3), 1.45 if many > 3 else 1.75)
    ring(coals, (FX, 0), 4.35, 1.3, 9.1, 9.5, Hot(low=.72, high=1, crust=.2, cell=.8, seed=6, rim=0), sides=10, only=('up',))
    for i in range(8):
        a = math.radians(45 * i + 22 + rng.uniform(-6, 6))
        lump(FX - 3.85 * math.sin(a), 9.6 + rng.uniform(-.1, .2), -3.85 * math.cos(a), 1.15)

    melt = g.part('melt', pivot=(FX, BOWL_LOW, 0), item=False)
    surface = Hot(seed=31)
    melt.disc('y', (FX, 0), 3.82, BOWL_LOW, 'up', surface, 12).draw('up', skin_of_metal)
    melt.boxes[-1].ghost = True

    def sheet_of(part, mid, size, R, fn, faces=('north', 'south')):
        b = put(part, mid, size, FLAME, R, only=faces)
        b.draw(faces, fn)
        b.ghost = True

    flames = g.part('flames', pivot=(FX, 3.2, -3), item=False)
    for n, (z, w, tall, many) in enumerate(((-4.6, 4.2, 2.6, 3), (-3.2, 4.6, 3.3, 2), (-1.8, 4.6, 2.6, 3))):
        sheet_of(flames, (FX, 3.5 + .45 * n + tall / 2, z), (w, tall, .02), None, functools.partial(tongue, seed=60 + n, count=many))
    top = g.part('flames_top', pivot=(FX, 9.6, 0), parent='flames', item=False)
    for i in range(8):
        a = 45 * i + 22.5
        tall = (3.4, 4.6, 5.4, 7.2, 7.6, 5.4, 4.6, 3.8)[i]                  # the highest behind, where the bowl does not hide them
        R = turned(0, a, 0) @ turned(-20, 0, 0)
        mid = np.array([FX, 9.4, 0]) + turned(0, a, 0) @ np.array([0, 0, -4.15]) + R @ np.array([0, tall / 2, 0])
        sheet_of(top, mid, (3.4, tall, .02), R, functools.partial(tongue, seed=80 + i, count=2))


def skin_of_metal(c):
    """Cooler skin drifting on the melt, a hot ring where it touches the clay."""
    p = c.world - np.array([FX, 0, 0])
    r = np.hypot(p[..., 0], p[..., 2])
    swirl = np.stack([p[..., 0] * np.cos(r * .35) - p[..., 2] * np.sin(r * .35), r * 0, p[..., 0] * np.sin(r * .35) + p[..., 2] * np.cos(r * .35)], -1)
    n = clouds(swirl * np.array([.55, 1, 1.25]), 1.0, 91)
    g = np.select([n > .8, n > .7, n > .62, n > .3], [188, 210, 228, 243], 255)
    g = np.where(r > 3.35, 255, g)
    on = c.px[..., 3] > 0
    c.px[on, :3] = g[on][..., None]


# ---- the anvil

TOP = 14.4                                    # the worked face
FREE = (-6.1, -3.0, 6.1, 3.0, TOP)          # x0, z0, x1, z1, y: free for the billet
GRIP, HEAD = np.array([-3.3, 2.3, -6.95]), np.array([-3.3, 8.15, -6.95])      # the hammer at rest: where the hand holds it, the middle of its head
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
    """The worked face: brushed bright along its length, duller to the ends, a few dents of a slipped hammer and lines of a slipped chisel."""
    p = c.world
    x, z = p[..., 0], p[..., 2]
    d = (clouds(p * np.array([.35, 1, 1.6]), 1.2, 3) - .5) * .08 + smooth(6.5, 1.5, np.abs(x + .2)) * smooth(3.2, 1.4, np.abs(z)) * .17
    for px, pz in ((-4.2, .8), (-2.1, -1.4), (.4, 1.3), (1.9, -.4), (4.1, 1.6), (4.6, -1.7)):
        d = d - ((np.abs(x - px) < .5) & (np.abs(z - pz) < .5)) * .09 + ((np.abs(x - px) < .5) & (np.abs(z - pz - .75) < .25)) * .07
    for px, a, b in ((-.9, -2.2, -.4), (2.9, .2, 2.0), (5.4, -1.1, .9)):
        d = d - ((np.abs(x - px) < .25) & (z > a) & (z < b)) * .14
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


STUMP = 6.7


def stump(f):
    bark = BARK.but(mark=bark_marks)
    f.prism('y', (0, 0), 5.75, 0, STUMP, bark.but(tone=.4), sides=12, caps=(False, True), cap=rings())
    rng = np.random.default_rng(4)
    for i in range(12):                                                     # slabs of bark, no two alike
        thick = rng.uniform(.5, .95)
        a = 30 * i
        o = turned(0, a, 0)
        high = STUMP - rng.uniform(.25, .9)
        put(f, np.array([0, high / 2, 0]) + o @ np.array([rng.uniform(-.2, .2), 0, -5.6 - thick / 2 + .3]), (3.0 + rng.uniform(-.25, .2), high, thick), bark.but(tone=.44 + .04 * (i % 3), seed=i), o)
    for a, tall, lean in ((350, 2.1, 25), (78, 1.7, 30), (140, 2.5, 22), (200, 1.9, 28), (248, 2.2, 26), (303, 1.8, 28)):      # the first of its roots
        o = turned(0, a, 0)
        put(f, np.array([0, tall * .42, 0]) + o @ np.array([0, 0, -6.25]), (2.3, tall, 1.3), bark.but(tone=.5, seed=a), o @ turned(lean, 0, 0))
    for y in (1.75, 4.85):
        f.prism('y', (0, 0), 6.5, y, y + .85, WORN_IRON.but(along='x'), sides=12)
    for a, y in ((0, 1.7), (0, 4.8), (150, 1.7), (210, 4.8)):                     # where the hoops are riveted together
        o = turned(0, a, 0)
        put(f, np.array([0, y + .48, 0]) + o @ np.array([0, 0, -6.55]), (1.9, 1.05, .35), DARK_IRON.but(tone=.5), o).draw(
            'north', lambda c: [c.dot(x, 1, '9AA0A8') for x in (0, c.w - 1)])


def body(f):
    iron = DARK_IRON.but(mark=hammer_marks, tone=.44, edge=.22)
    y = STUMP
    # four feet on one plate, each spiked to the wood
    f.box((-4.0, y, -2.35), (4.0, y + .95, 2.35), iron)
    for sx in (-1, 1):
        for sz in (-1, 1):
            f.box((sx * 2.3, y, sz * 1.4), (sx * 4.9, y + .8, sz * 3.25), iron.but(tone=.5, edge=.3))
            put(f, (sx * 4.35, y + .8, sz * 2.75), (.55, .9, .55), WORN_IRON.but(tone=.66), turned(0, 20 + 30 * sx, 0))
    # the waist: drawn in from the feet, spreading again under the body
    for lo, hi, hx, hz in ((.9, 1.4, 3.45, 2.1), (1.35, 1.85, 2.95, 1.9), (1.8, 2.4, 2.55, 1.7), (2.35, 3.65, 2.25, 1.55), (3.6, 4.1, 2.6, 1.7), (4.05, 4.5, 3.2, 2.0), (4.45, 4.9, 4.1, 2.4)):
        f.box((-hx, y + lo, -hz), (hx, y + hi, hz), iron.but(tone=.41 + .01 * hi, edge=.1, shade=.34))
    # the body; the heel grows thin, the throat swells into the horn
    f.box((-5.4, 11.55, -2.75), (6.4, 13.75, 2.75), iron.but(edge=.3))
    for k, (x, low) in enumerate(((-6.2, 11.95), (-7.1, 12.35), (-8.1, 12.75))):
        f.box((x, low, -2.75 + .02 * k), (-5.3, 13.75, 2.75 - .02 * k), iron.but(tone=.42, edge=.16))
    # the face of steel
    steel = worn(PLAIN_STEEL, along='x', tone=.5, edge=.2, rough=.1, mark=struck)
    f.box((-8.25, 13.7, -3.1), (6.45, TOP, 3.1), worn(PLAIN_STEEL, along='x', tone=.4, edge=.2), faces={'up': steel}).draw('up', holes)
    # the table and the horn
    f.box((6.3, 11.6, -2.5), (7.5, 13.65, 2.5), iron.but(tone=.5, edge=.2, shade=.12))
    horn(f, iron.but(tone=.5, edge=0, rough=.1, shade=0, along='x', mark=lambda c: hammer_marks(c) * .6 - smooth(8.4, 7.4, c.world[..., 0]) * .12))
    seal(f, (.3, 12.65, -2.75), size=.86)


def horn(f, iron):
    """Round and nearly level on its back. Made of many short rods, each only a hair thinner than the last, so its steps hardly show. They reach into each other;
    each step lowers every side by more than .011, so no two sides share a plane."""
    n, x, long = 18, 7.45, 4.45
    for i in range(n):
        t = i / (n - 1)
        r = .45 + .55 * (1 - t) + 1.25 * (1 - t ** 1.6) ** .9
        f.prism('x', (13.6 - r - .215 * t, 0), r, max(7.3, x + i * long / n - .4), x + (i + 1) * long / n, iron, sides=8, caps=(False, True), cap=iron.but(tone=iron.tone + .1))


def holes(c):
    """The square hole for tools and the round one for punching, in the heel."""
    for px, pz, r in ((-7.15, 0, .55), (-6.85, 1.6, .3)):
        on = (np.abs(c.world[..., 0] - px) < r) & (np.abs(c.world[..., 2] - pz) < r)
        c.px[on] = rgb('08090A')


def hanging(f):
    """What a smith wants at hand: tongs on a hook, a shelf with punch and chisel, a rag."""
    # the fork for the hammer
    x, _, z = HEAD
    for s in (-1, 1):
        f.box((x + s * .68, 6.6, -8.3), (x + s * 1.2, 7.08, -3.45), WORN_IRON.but(along='z'))
        f.box((x + s * .68, 7.0, -8.42), (x + s * 1.2, 7.8, -8.04), WORN_IRON.but(tone=.6))
    f.box((x - 1.75, 6.68, -5.3), (x + 1.75, 7.26, -4.5), DARK_IRON.but(tone=.52, along='x')).draw('up', lambda c: [c.dot(x, c.h // 2, '9AA0A8') for x in (0, c.w - 1)])
    # the tongs
    x, z = 3.3, -6.75
    f.box((x - .35, 5.72, -7.35), (x + .35, 6.3, -4.6), DARK_IRON.but(tone=.5))
    for s in (-1, 1):
        k = z - .22 * s
        iron = WORN_IRON.but(along='y', tone=.5 + .05 * s)
        put(f, (x + s * .6, 3.3, k), (.48, 5.3, .42), iron, turned(0, 0, s * 9))
        put(f, (x - s * .12, 6.25, k), (.72, 1.3, .44), iron, turned(0, 0, s * 22))
        put(f, (x - s * .66, 7.45, k), (.5, 1.6, .46), iron, turned(0, 0, s * 16))
        put(f, (x - s * .55, 8.7, z), (.46, 1.5, .8), iron.but(tone=.62), turned(0, 0, -s * 14))
    f.prism('z', (x, 6.05), .45, z - .55, z + .5, BRASS, sides=6, caps=(True, False))
    # the shelf under the horn
    f.box((5.2, 4.3, -3.0), (9.3, 4.85, 3.0), OAK.but(along='z', tone=.55))
    for s in (-1, 1):
        put(f, (7.4, 3.3, s * 2.1), (3.0, .5, .55), DARK_IRON.but(tone=.5), turned(0, 0, 42))
    f.box((9.15, 4.5, -3.0), (9.5, 5.3, 3.0), OAK.but(along='z', tone=.48))
    for k, (z, tall, lean) in enumerate(((-2.1, 3.3, 5), (-.9, 2.6, -6))):          # a punch and a chisel in their holes
        R = turned(0, 25 + 30 * k, 0) @ turned(0, 0, lean)
        put(f, np.array([7.7, 4.5, z]) + R @ np.array([0, tall / 2, 0]), (.7, tall, .7), WORN_IRON.but(along='y', tone=.5), R)
        put(f, np.array([7.7, 4.5, z]) + R @ np.array([0, tall, 0]), (1.0, .4, 1.0), WORN_IRON.but(tone=.74), R)
    cloth = CLOTH
    f.box((7.0, 4.8, .3), (9.5, 5.15, 2.6), cloth)
    f.box((9.4, 2.6, .35), (9.75, 5.13, 2.55), cloth.but(tone=.56))
    f.box((9.3, 2.1, .75), (9.66, 2.8, 1.75), cloth.but(tone=.48))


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
    h.box((x - .55, 4.3, z - .42), (x + .55, y + 1.45, z + .42), wood)
    h.box((x - .12, y + 1.2, z - .3), (x + .12, y + 1.55, z + .3), PLAIN_STEEL.but(tone=.6))
    h.box((x - .62, .95, z - .5), (x + .62, 4.5, z + .5), HIDE.but(tone=.5, along='x', mark=lambda c: -(np.floor((c.world[..., 1] + c.world[..., 0] * .5) * 2) % 3 == 0) * .22))
    h.box((x - .7, .45, z - .58), (x + .7, 1.05, z + .58), BRASS)


def struck_at(x=0.0, z=0.0, up=0.0, tip=0.0):
    """The hammer's pose (turn, move) with its face on the anvil's face at x, z; 'up' over it, its head tipped back by 'tip' degrees."""
    R = turned(tip, 0, 0) @ STRIKE
    face = HEAD + np.array([FACE, 0, 0])
    return R, np.array([x, TOP + up, z]) - GRIP - R @ (face - GRIP)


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
