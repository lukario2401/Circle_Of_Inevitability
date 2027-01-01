"""The three straight spirit weapons: spirit_dagger (a fang), spirit_sword (an arming sword), spirit_rapier (a needle in a basket of steel).

    python3 tools/model_gen/spirit_forge/blades.py                          writes all three (models, textures, meshes, items/*.json)
    python3 tools/model_gen/spirit_forge/blades.py --look DIR [dagger ...]   pictures only

Space and layers: see forge_kit.Weapon (y up to the tip, flat sides +-z, cutting edge -x). What all three share stands first:

    Ground      a blade from its outline: every edge is one long turned plate, so a taper is a straight line and not stairs. Knows how thick the
                blade is anywhere (rise), which is how the vein lies flush on a slope
    strut/path  a bar between two points in space, a bar along a row of points (thinner toward its end): guards, bows, veins
    leather, bone, blaze    the three grips, made to fill the room between a guard's collar and a pommel's
    lick, aura, sliver, ring    the half clear spirit that grows out of a weapon that is awake. Its boxes are ghosts: they shade nothing and hide nothing
"""
import argparse
import math
import os
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from forge_kit import (Weapon, Flow, Mat, turned, speckle, VEIN, CORE, METAL, HILTS,     # noqa: E402
                       STEEL, DARK_STEEL, IRON, BRASS, LEATHER, BONE, BLAZE, VEIN_ASLEEP)

DENSITY = 4


# ---- turning boxes to where they belong

def unit(v):
    v = np.array(v, float)
    return v / np.linalg.norm(v)


def angles(R):
    """The x, y, z (degrees) of a model element that turns it by R (x first, then y, then z)."""
    b = math.asin(max(-1.0, min(1.0, -R[2, 0])))
    if abs(R[2, 0]) > .999999:
        return 0.0, math.degrees(b), math.degrees(math.atan2(-R[0, 1], R[1, 1]))
    return math.degrees(math.atan2(R[2, 1], R[2, 2])), math.degrees(b), math.degrees(math.atan2(R[1, 0], R[0, 0]))


def strut(p, a, b, wide, thick, mat, n=(0, 0, 1), over=0.0, seat=.5, **more):
    """A bar from a to b (each x, y or x, y, z). 'n': where its flat side looks, 'thick' is along n, 'wide' across. 'over': how much longer at each end
    (one number, or one for each end). 'seat': where the line a-b runs in its thickness, 0 along its underside, 1 along its top."""
    a, b = (np.array([*q, 0.0][:3], float) for q in (a, b))
    y = unit(b - a)
    z = unit(np.array(n, float) - (np.array(n, float) @ y) * y)
    o0, o1 = over if isinstance(over, (tuple, list)) else (over, over)
    a, b = a - y * o0, b + y * o1
    mid, long = (a + b) / 2, np.linalg.norm(b - a)
    low = mid + np.array([-wide / 2, -long / 2, -thick * seat])
    return p.box(low, low + np.array([wide, long, thick]), mat, turn=angles(np.stack([np.cross(y, z), y, z], 1)), about=mid, **more)


def path(p, points, wide, thick, mat, n=(0, 0, 1), seat=.5, rib=None, closed=False, ends=(0, 0), **more):
    """Struts along a row of points. 'wide' and 'thick': a number, (first, last) or one for each bar; n: one for all or fn(i, middle). 'rib': (share of the
    width, more thickness), a second narrower bar on it that takes the squareness off."""
    q = [np.array([*v, 0.0][:3], float) for v in points]
    if closed:
        q.append(q[0])
    count = len(q) - 1

    def pick(v, i):
        if isinstance(v, (int, float)):
            return v
        if len(v) == count and count != 2:
            return v[i]
        return v[0] + (v[-1] - v[0]) * (i / max(1, count - 1))
    out = []
    for i in range(count):
        w, t = pick(wide, i), pick(thick, i) - .032 * (i % 2)                  # uneven, so that two bars never share a plane
        over = []
        for j, k in ((i - 1, i), (i, i + 1)):                                # outer corners of two bars that meet at an angle just touch
            if closed:
                j, k = j % count, k % count
            if j < 0 or k >= count:
                over.append(ends[0] if j < 0 else ends[1])
                continue
            bend = math.acos(max(-1.0, min(1.0, float(unit(q[j + 1] - q[j]) @ unit(q[k + 1] - q[k])))))
            over.append(w / 2 * math.tan(bend / 2) + .01)
        side = n(i, (q[i] + q[i + 1]) / 2) if callable(n) else n
        out.append(strut(p, q[i], q[i + 1], w, t, mat, side, tuple(over), seat, **more))
        if rib:
            out.append(strut(p, q[i], q[i + 1], w * rib[0], t + rib[1], rib[2] if len(rib) > 2 else mat, side, tuple(v * .6 for v in over), seat, **more))
    for box in out:
        box.joined = True
    return out


def diamond(p, x, y, size, z, mat, turn=45, tall=1.0, **more):
    """A square on its corner that goes through the weapon, seen on both flat sides. 'z': half its thickness."""
    return p.box((x - size / 2, y - size * tall / 2, -z), (x + size / 2, y + size * tall / 2, z), mat, turn=(0, 0, turn), **more)


def mirrored(points):
    return [(-q[0], *q[1:]) for q in points]


# ---- paint of our own

class Paint(Mat):
    """A Mat with a soft shine along the blade: wide light and dark bands, as polished metal has."""
    shine, band = .07, .62

    def but(self, **changes):
        m = object.__new__(type(self))
        m.__dict__.update(self.__dict__)
        for k, v in changes.items():
            setattr(m, k, v)
        return m

    def tones(self, c):
        if getattr(c.box, 'joined', False) and c.face not in ('up', 'down') and c.h > 2:       # no worn edge where the next bar of a path goes on
            c.edge = c.edge.copy()
            c.edge[0], c.edge[-1] = c.edge[1], c.edge[-2]
        y, x = c.world[..., 1], c.world[..., 0]
        return super().tones(c) + self.shine * np.sin(y * self.band + x * .9 + 1.0) + self.shine * .6 * np.sin(y * self.band * 2.3 - x * 1.3)


class Wrapped(Paint):
    """A strip wound round a grip: lighter along its middle, darker where it dips under the next."""

    def tones(self, c):
        across = (c.local[..., 0] - c.box.frm[0]) / (c.box.to[0] - c.box.frm[0])
        return super().tones(c) - c.edge * self.edge + .13 - .9 * (across - .46) ** 2


class Honed(Paint):
    """The ground slope of a blade: a white honed line at the edge, darker toward its back, and the ridge where two slopes meet."""
    hone, fall, ridge = .44, .15, .12

    def tones(self, c):
        d = np.abs(c.local[..., 0] - c.box.about[0])
        px = 1 / c.density
        t = super().tones(c) - c.edge * self.edge
        t = t + self.hone * (d < px) + self.hone * .3 * ((d >= px) & (d < 2 * px)) - self.fall * np.clip(d / 1.2, 0, 1)
        nick = speckle(np.stack([c.world[..., 1], np.zeros(d.shape), np.zeros(d.shape)], -1), (.5, 9, 9), 31) > .93
        t = t - .22 * (nick & (d < px))
        ground = c.box.ground
        middle = np.abs(c.world[..., 0] - ground.ridge_at(c.world[..., 1])) < px * .9
        t = t + self.ridge * middle * (d > px * 1.5)
        return t


def paint_of(kind, mat, **more):
    m = object.__new__(kind)
    m.__dict__.update(mat.__dict__)
    for k, v in more.items():
        setattr(m, k, v)
    return m


FLAT = paint_of(Paint, STEEL, tone=.60, rough=.08)
SLOPE = paint_of(Honed, STEEL, tone=.53, rough=.07)
GROOVE = paint_of(Paint, DARK_STEEL, tone=.40, grain='brushed', along='y', shine=.05)
RAIL = paint_of(Paint, STEEL, tone=.74, rough=.06, edge=.22)
GUARD = paint_of(Paint, DARK_STEEL, tone=.50, edge=.36)
BRIGHT = paint_of(Paint, STEEL, tone=.55, edge=.34)


class Ground:
    """A blade with a diamond cross section, from the outline of its two edges (each a row of (x, y) from the guard to the tip, the left one first).
    'slope': how steeply it gets thicker behind an edge, 'thin': half the thickness of the edge itself, 'hollow': (left, right) rails of a fuller as
    rows of points, where the slopes leave room for it."""

    def __init__(self, left, right, slope=.36, thin=.05, hollow=None):
        self.edges = [(np.array(a, float), np.array(b, float), s) for row, s in ((left, 1), (right, -1)) for a, b in zip(row, row[1:])]
        self.slope, self.thin, self.hollow, self.tip = slope, thin, hollow, np.array(left[-1], float)

    def own(self, i, p):
        """How far these places are behind edge i."""
        a, b, _ = self.edges[i]
        d = b - a
        q = np.asarray(p, float)[..., :2]
        t = np.clip((q - a) @ d / (d @ d), 0, 1)
        return np.linalg.norm(q - a - t[..., None] * d, axis=-1)

    def nearest(self, p):
        return np.min([self.own(i, p) for i in range(len(self.edges))], axis=0)

    def ridge_at(self, y):
        """The x of the ridge: half way between both edges."""
        rows = [[e for e in self.edges if e[2] == s] for s in (1, -1)]
        at = [np.interp(y, [e[0][1] for e in r] + [r[-1][1][1]], [e[0][0] for e in r] + [r[-1][1][0]]) for r in rows]
        return (at[0] + at[1]) / 2

    def rise(self, x, y):
        """Half the blade's thickness there."""
        return self.thin + self.slope * float(self.nearest(np.array([x, y])))

    def on(self, x, y, side, out=.0):
        """That place on the surface of side +1 (+z) or -1, lifted by 'out'."""
        return x, y, side * (self.rise(x, y) + out)

    def normal(self, x, y, side):
        e = .05
        gx = (self.rise(x + e, y) - self.rise(x - e, y)) / (2 * e)
        gy = (self.rise(x, y + e) - self.rise(x, y - e)) / (2 * e)
        return unit((-gx, -gy, side))

    def inside(self, p):
        """Is it in the fuller?"""
        y = p[..., 1]
        (l, r) = (np.array(v, float) for v in self.hollow)
        return (y > l[0, 1]) & (y < l[-1, 1]) & (p[..., 0] > np.interp(y, l[:, 1], l[:, 0])) & (p[..., 0] < np.interp(y, r[:, 1], r[:, 0]))

    def slopes(self, p, mat, wide=1.7):
        top = self.tip[1]
        bright = FLAT.but(tone=.74, edge=0)
        for low, high, broad in ((3.0, 1.9, .26), (2.0, 1.1, .18), (1.3, .35, .15), (.9, -.02, .085)):      # a core: nothing to look into between the slopes' ends, and the very point
            a, b = ((float(self.ridge_at(top - v)), top - v) for v in (low, high))
            strut(p, a, b, broad, max(broad, 2 * self.rise(*b) - .10), bright if high < 1 else FLAT.but(tone=.5, edge=0), skip=('down',))
        for i, (a, b, inward) in enumerate(self.edges):
            mid, long = (a + b) / 2, float(np.linalg.norm(b - a))
            turn = math.degrees(math.atan2(-(b - a)[0], (b - a)[1]))
            for f in (1, -1):
                about = np.array([mid[0], mid[1], f * self.thin])
                box = p.box(about + np.array([0, -long / 2 - .02, 0]), about + np.array([inward * wide, long / 2 + .02, -f * 2 * self.thin]), mat,
                            turn=(0, -inward * f * math.degrees(math.atan(self.slope)), turn), about=about,
                            only=('south' if f > 0 else 'north', 'west' if inward > 0 else 'east'))
                box.ground, box.edge_of, box.ghost = self, i, True                 # cut to shape below: as a whole box it would shade what it does not cover

                def cut(c, i=i, inward=inward):
                    away = self.own(i, c.world) > self.nearest(c.world) + .8 / c.density
                    a, b, _ = next(v for v in reversed(self.edges) if v[2] != inward)         # near the tip: nothing may stick out past the other edge
                    d = unit(b - a)
                    past = ((c.world[..., 0] - a[0]) * d[1] - (c.world[..., 1] - a[1]) * d[0]) * inward
                    away |= (past > -.45 / c.density) & (c.world[..., 1] > a[1])
                    if self.hollow is not None:
                        away |= self.inside(c.world)
                    c.px[away] = 0
                box.draw('south' if f > 0 else 'north', cut)


# ---- the spirit

class Mist(Flow):
    """A Flow that is clear at both rims (across x), for rings. 'rim' and 'heart': how solid, 0..255."""

    def __init__(self, rim=40, heart=190, **more):
        super().__init__(low=.72, **more)
        self.rim, self.heart = rim, heart

    def paint(self, c, frame=0):
        out = super().paint(c, frame)
        u = (c.local[..., 0] - c.box.frm[0]) / (c.box.to[0] - c.box.frm[0])
        out[..., 3] = self.rim + (self.heart - self.rim) * np.clip(1.25 - np.abs(u - .5) * 1.7, .1, 1)
        return out


def ghost(*boxes):
    for b in boxes:
        for one in (b if isinstance(b, (list, tuple)) else [b]):
            one.ghost = True
    return boxes


def lick(p, x, y, out, long, foot, mats, lean=18, wide=.34, bend=13):
    """A tongue of fire on an edge at (x, y): two clear bars that start 'foot' apart on the edge and meet in a point, a bright one between them."""
    clear, bright = mats
    a = math.radians(lean)
    o, up = np.array([x, y, 0.0]), np.array([0, 1.0, 0])
    d = np.array([out * math.sin(a), math.cos(a), 0])
    b = math.radians(lean + bend)                                             # the very tip bends on
    tip, start = o + d * long * .86, o + up * foot * .5
    ghost(strut(p, start + (tip - start) * .22, tip, wide * .40, .15, bright), strut(p, tip - d * .12, tip + long * .24 * np.array([out * math.sin(b), math.cos(b), 0]), wide * .44, .12, bright),
          strut(p, o, tip, wide, .10, clear), strut(p, o + up * foot, tip, wide * .9, .07, clear))


def aura(p, row, off, wide, mat, thick=.07):
    """A clear rim that runs along an edge (a row of (x, y) up to the tip) 'off' outside of it."""
    q = [np.array(v, float) for v in row]
    side = 1 if q[0][0] > 0 else -1
    lines = []
    for a, b in zip(q, q[1:]):
        d = unit(b - a)
        m = np.array([side * d[1], -side * d[0]])
        lines.append((a + m * off, d))
    pts = [lines[0][0]]
    for (a, d), (b, e) in zip(lines, lines[1:]):
        k = np.linalg.solve(np.stack([d, -e], 1), b - a)[0]
        pts.append(a + d * k)
    a, d = lines[-1]
    pts.append(a + d * (-a[0] / d[0]))
    ghost(path(p, pts, wide, thick, mat))


def sliver(p, at, long, wide, mats, lean=0.0, tip=0.0):
    """A floating crystal: four bars round a lit core that meet in a point above and below. 'lean' about z, 'tip' about x (degrees)."""
    light, dark, heart = mats
    R = turned(0, 0, lean) @ turned(tip, 0, 0)
    at = np.array(at, float)
    spot = lambda x, y: at + R @ np.array([x, y, 0.0])
    n, belly, bar = R @ np.array([0, 0, 1.0]), wide * .30, wide * .48
    ghost(strut(p, spot(0, -long * .26), spot(0, long * .32), wide * .3, wide * .55, heart, n))
    for s, mat in ((1, light), (-1, dark)):
        ghost(strut(p, spot(s * belly, -long * .10), spot(0, long * .58), bar, wide * .44 - s * .02, mat, n), strut(p, spot(s * belly, -long * .02), spot(0, -long * .5), bar, wide * .36 - s * .02, mat, n))


def ring(p, at, radius, mat, wide=.3, thick=.06, sides=12, tilt=(0, 0, 0)):
    """A flat ring round the weapon, lying (x, z) before its tilt."""
    R = turned(*tilt)
    at = np.array(at, float)
    c = [at + R @ np.array([radius * math.cos(math.radians(360 / sides * i)), 0, radius * math.sin(math.radians(360 / sides * i))]) for i in range(sides)]
    for i in range(sides):
        ghost(strut(p, c[i], c[(i + 1) % sides], wide, thick * (1 - .1 * (i % 2)), mat, n=R @ np.array([0, 1, 0]), over=wide / 2 * math.tan(math.pi / sides)))


LIT = Flow(VEIN, wave=8, low=.74, high=1.0, noise=.10)
HEART = Flow(CORE, wave=8, low=.80, high=1.0, noise=.08, seed=9)
DULL = VEIN_ASLEEP.but(tone=.80, rough=.3)
DULL_GEM = VEIN_ASLEEP.but(tone=.62, edge=.34, rough=.2)


# ---- grips. Each fills y0..y1 with about r round the middle line

def leather(g, y0, y1, r, turns, tail=True):
    """A thong wound round and round, a stitched band at its upper end, its loose ends hanging under the lower one."""
    p = g.part('grip')
    dark = LEATHER.but(tone=.24)
    p.prism('y', (0, 0), r * .84, y0 - .25, y1 + .25, dark, sides=6, first=30, caps=(False, False))
    top = y1 - .75
    pitch = (top - y0) / turns
    R = r / math.cos(math.pi / 6)
    count = turns * 6
    at = lambda i: (R * math.cos(math.radians(60 * i)), y0 + pitch * (.5 + i / 6) - .1, R * math.sin(math.radians(60 * i)))
    for i in range(count - 2):
        a = math.radians(60 * i + 30)
        shade = paint_of(Wrapped, LEATHER, tone=(.44, .39, .47)[i % 3], seed=1 + i % 4, along='y', shine=0)
        strut(p, at(i), at(i + 1), pitch * .84, .2, shade, n=(math.cos(a), 0, math.sin(a)), seat=.75, over=.055, skip=('up', 'down', 'north'))
    band = p.prism('y', (0, 0), r * 1.04, top - .12, y1 + .1, LEATHER.but(tone=.40), sides=6, first=30)

    def stitch(c):
        for x in range(0, c.w, 2):
            c.dot(x + 1 if c.w > 2 else x, c.h - 2, 'd9c39a' if x % 4 == 0 else 'b89a6a')
            if c.h > 4:
                c.dot(x, 1, 'b89a6a')
    for b in band:
        b.draw(('east', 'west'), stitch)
    if tail:
        x = r * .95
        path(p, [(x * .5, y0 + .45, r * .95), (x * 1.0, y0 - .25, r * 1.25), (x * 1.25, y0 - 1.15, r * 1.3), (x * 1.1, y0 - 1.9, r * 1.2)], (.34, .26), .12, LEATHER.but(tone=.58), n=(.3, 0, 1))
        path(p, [(x * .8, y0 + .35, r * .75), (x * 1.5, y0 - .35, r * .95), (x * 1.9, y0 - 1.1, r * .9)], (.32, .26), .12, LEATHER.but(tone=.46), n=(.5, 0, 1))
        p.box((x * .45, y0 + .12, r * .72), (x * 1.15, y0 + .62, r * 1.22), LEATHER.but(tone=.6), turn=(0, 20, 12))
    return p


def bone(g, y0, y1, r, knuckles):
    """A spine: knuckles with a waist between them, a comb of spurs along the back."""
    p = g.part('grip')
    step = (y1 - y0) / knuckles
    p.prism('y', (0, 0), r * .80, y0 - .25, y1 + .25, BONE.but(tone=.50), sides=8, caps=(False, False))
    for i in range(knuckles):
        y = y0 + step * (i + .5)
        tone = .62 - .03 * (i % 2)
        p.prism('y', (0, 0), r * 1.06, y - step * .20, y + step * .24, BONE.but(tone=tone + .04, seed=i + 5), sides=8)
        for s, lean in ((-1, -14), (1, 14)):                                 # the two heads of each knuckle, seen on both flat sides
            p.box((s * r * .06, y - step * .16, -r * 1.2), (s * r * .64, y + step * .36, r * 1.2), BONE.but(tone=tone + .1), turn=(0, 0, lean))
        strut(p, (r * .8, y - step * .05), (r * 1.72, y + step * .36), step * .34, r * .5, BONE.but(tone=tone + .08))
        strut(p, (r * 1.5, y + step * .22), (r * 2.02, y + step * .62), step * .2, r * .32, BONE.but(tone=tone + .16))
    return p


def blaze(g, y0, y1, r, clasps=3, twist=150):
    """Three blaze rods wound round each other, held by black iron clasps with claws; sparks on them."""
    p = g.part('grip')
    p.prism('y', (0, 0), r * .42, y0 - .25, y1 + .25, BLAZE.but(tone=.10, glow=8), sides=6, caps=(False, False))
    parts = (clasps - 1) * 2
    for k in range(3):
        pts = []
        for i in range(parts + 1):
            a = math.radians(120 * k + 90 + twist * i / parts)
            pts.append((r * .58 * math.cos(a), y0 - .15 + (y1 - y0 + .3) * i / parts, r * .58 * math.sin(a)))
        hot = BLAZE.but(tone=(.54, .40, .62)[k], seed=3 + k, rough=.42)
        path(p, pts, r * .72, r * .72, hot, n=lambda i, m: (m[0], 0, m[2]))
    black = IRON.but(tone=.20, edge=.36)
    for i in range(clasps):
        y = y0 + .2 + (y1 - y0 - .4) * i / (clasps - 1)
        p.prism('y', (0, 0), r * 1.12, y - .22, y + .22, black, sides=8)
        for k in range(3):
            a = math.radians(120 * k + 30 + twist * i / (clasps - 1))
            up = 1 if i == 0 else -1 if i == clasps - 1 else (1 if k % 2 else -1)
            c, s = math.cos(a), math.sin(a)
            strut(p, (r * 1.1 * c, y, r * 1.1 * s), (r * .98 * c, y + up * .85, r * .98 * s), .28, .2, black, n=(c, 0, s))
    spark = BLAZE.but(tone=.95, glow=15)
    for i in range(5):
        a, y = math.radians(97 * i + 20), y0 + .6 + (y1 - y0 - 1.2) * ((i * .37) % 1)
        x, z = r * 1.0 * math.cos(a), r * 1.0 * math.sin(a)
        p.box((x - .09, y - .09, z - .09), (x + .09, y + .09, z + .09), spark, turn=(0, 30, 45))
    return p


# ---- the sword

def sword():
    w = Weapon('spirit_sword', density=DENSITY, hand_scale=.88)
    b = w.body.part('body')
    G = 3.2                                                                  # the guard's middle line
    left = [(-1.36, G), (-1.02, 16.2), (-.86, 18.0), (-.52, 19.7), (0, 21.0)]
    rails = [(-.52, G + .3), (-.40, 13.2), (-.02, 15.0)]
    blade = Ground(left, mirrored(left), slope=.38, hollow=(rails, mirrored(rails)))
    blade.slopes(b, SLOPE)
    b.box((-.58, G, -.2), (.58, 15.0, .2), GROOVE, only=('north', 'south'))
    for side in (1, -1):
        rail = [(side * abs(x) + (side * .08), y) for x, y in rails]
        path(b, rail, .26, (1.02, .98), RAIL, ends=(0, .1))

    # guard: a block with a setting for the gem, arms that bend toward the tip and split at their ends, a second leaf of brass under them
    b.box((-1.2, G - .62, -.8), (1.2, G + .62, .8), GUARD)
    b.box((-.95, G - .85, -.68), (.95, G + .85, .68), GUARD.but(tone=.42))
    diamond(b, 0, G, 1.5, .93, BRASS)
    diamond(b, 0, G, 1.16, 1.0, GUARD.but(tone=.2))
    for s in (1, -1):
        path(b, [(s * 1.0, G), (s * 2.7, G + .06), (s * 4.0, G + .48), (s * 4.75, G + 1.15)], (.92, .60), (1.06, .7), GUARD, rib=(.55, .16, BRIGHT))
        path(b, [(s * .9, G - .62), (s * 2.1, G - .58), (s * 3.05, G - .28)], (.34, .24), (.86, .6), BRASS)
        path(b, [(s * 4.55, G + .95), (s * 5.15, G + 1.75), (s * 5.1, G + 2.45)], (.5, .26), (.56, .36), GUARD.but(tone=.58))
        path(b, [(s * 4.5, G + .8), (s * 5.35, G + .85), (s * 5.85, G + .45)], (.46, .24), (.52, .34), GUARD.but(tone=.58))
        diamond(b, s * 4.72, G + 1.05, .62, .5, BRASS)
        strut(b, (s * 1.0, G + .5), (s * .74, G + 2.3), .42, 1.16, GUARD.but(tone=.56))                 # claws that hold the blade
        strut(b, (s * .84, G + 1.9), (s * .66, G + 2.9), .24, 1.04, BRASS)

    # collars and pommel: an eight sided wheel with a boss
    b.prism('y', (0, 0), .98, 2.05, 2.5, BRASS, sides=8)
    b.prism('y', (0, 0), .94, -3.72, -3.2, BRASS, sides=8)
    P = -4.75
    b.prism('z', (0, P), 1.28, -.46, .46, GUARD, sides=8, first=22.5)
    b.prism('z', (0, P), 1.06, -.66, .66, BRIGHT, sides=8, first=22.5)
    b.prism('z', (0, P), .72, -.76, .76, BRASS, sides=8, first=22.5)
    b.box((-.42, -6.0, -.36), (.42, -5.8, .36), BRASS)

    leather(w.hilts['leather'], -3.25, 2.1, .80, 5)
    bone(w.hilts['bone'], -3.25, 2.1, .80, 5)
    blaze(w.hilts['blaze'], -3.25, 2.1, .815)

    # the vein: a trunk in the fuller, nerves that climb over the rails to the edges
    trunk = [(0, G + .5), (.13, 5.6), (-.12, 7.9), (.11, 10.2), (-.08, 12.4), (0, 14.6)]
    tipward = [(0, 14.4), (0, 16.6), (0, 18.9)]
    twigs = [[(.04, 5.4), (.60, 6.4), (.95, 7.9)], [(-.04, 6.5), (-.58, 7.7), (-1.05, 9.2)], [(.02, 8.9), (.52, 9.9), (.86, 11.3)],
             [(-.02, 10.8), (-.52, 11.8), (-.90, 13.4)], [(.02, 12.7), (.42, 13.7), (.72, 15.2)], [(-.02, 15.0), (-.4, 16.0), (-.62, 17.2)],
             [(.02, 16.4), (.34, 17.2), (.46, 18.2)]]
    for awake, g in ((False, w.asleep), (True, w.awake)):
        p = g.part('vein')
        mat, gem = (LIT, LIT) if awake else (DULL, DULL_GEM)
        wide = 1.25 if awake else 1.0
        path(p, trunk, (.36 * wide, .28 * wide), .49, mat, only=('north', 'south', 'east', 'west'))
        for side in (1, -1):
            up = [blade.on(x, y, side, .0) for x, y in tipward]
            path(p, up, (.26 * wide, .18 * wide), .1, mat, n=(0, 0, side), skip=('north',))
            for t in twigs:
                pts = [(x, y, side * max(.24, blade.rise(x, y))) for x, y in t]
                pts[1] = (*t[1], side * (.54 if t[1][1] < 15 else blade.rise(*t[1]) + .03))
                path(p, pts, (.2 * wide, .15 * wide), .1, mat, n=lambda i, m, side=side: blade.normal(m[0], m[1], side), skip=('north',))
        diamond(p, 0, G, .84, 1.12, gem)
        diamond(p, 0, P, .66, .86, gem)
        if awake:
            ghost(path(p, trunk, (.16, .12), .58, HEART))
            diamond(p, 0, G, .46, 1.2, HEART)
            s = w.awake.part('spirit')
            rim = Flow(VEIN, wave=7, low=.8, alpha_low=45, alpha_high=120, seed=3)
            fire = (Flow(VEIN, wave=6, low=.8, alpha_low=60, alpha_high=130, seed=4), Flow(VEIN, wave=6, low=.85, alpha_low=130, alpha_high=225, seed=4))
            edge = [(-1.28, 5.4)] + left[1:]
            aura(s, edge, .16, .5, rim)
            aura(s, mirrored(edge), .16, .5, rim)
            side = lambda y: np.interp(y, [G, 16.2, 18], [1.36, 1.02, .86]) - .04
            for y, long, foot, lean in ((5.0, 3.6, 1.5, 21), (7.7, 4.3, 1.7, 18), (10.6, 4.4, 1.7, 17), (13.5, 3.9, 1.5, 16), (16.0, 2.7, 1.1, 20)):
                lick(s, -side(y), y, -1, long, foot * .72, fire, lean, .40)
            for y, long, foot, lean in ((6.2, 3.1, 1.3, 17), (9.1, 3.6, 1.4, 15), (12.1, 3.5, 1.4, 15), (15.0, 2.9, 1.2, 15)):
                lick(s, side(y), y, 1, long, foot * .72, fire, lean, .34)
            strut(s, (0, 20.6), (0, 21.7), .28, .28, fire[1], n=(1, 0, 1)).ghost = True
            strut(s, (0, 20.8), (0, 22.3), .14, .14, fire[1], n=(1, 0, 1)).ghost = True
            ice = (Flow(VEIN, wave=5, low=.86, alpha_low=130, alpha_high=190, seed=7), Flow(VEIN, wave=5, low=.6, high=.8, alpha_low=130, alpha_high=190, seed=7), HEART)
            for x, y, z, long, lean in ((-3.25, 6.5, .3, 2.9, 13), (3.2, 6.7, -.3, 2.6, -13)):
                sliver(s, (x, y, z), long, .62, ice, lean=lean, tip=8)
            ring(s, (0, P, 0), 2.15, Mist(rim=60, heart=200), wide=.34, tilt=(30, 0, -14), sides=10)
    return w


# ---- the dagger

def dagger():
    w = Weapon('spirit_dagger', density=DENSITY, hand_scale=1.05)
    b = w.body.part('body')
    G = 2.15
    left = [(-.86, G), (-.80, 3.6), (-1.28, 6.3), (-1.24, 8.1), (-.80, 10.2), (.14, 12.2)]
    right = [(.86, G), (.70, 3.7), (1.02, 6.2), (.98, 8.0), (.70, 10.1), (.14, 12.2)]
    rails = [(-.42, G + .2), (-.40, 7.0), (.04, 8.7)], [(.42, G + .2), (.40, 7.0), (.06, 8.7)]
    blade = Ground(left, right, slope=.46, hollow=rails)
    blade.slopes(b, SLOPE)
    b.box((-.5, G, -.16), (.5, 8.7, .16), GROOVE, only=('north', 'south'))
    for s, row in zip((-1, 1), rails):
        path(b, [(x + s * .07, y) for x, y in row], .22, (.98, 1.02), RAIL, ends=(0, .1))
    for y, long in ((4.35, 1.0), (5.3, .8)):                                 # teeth on the back that catch a blade
        strut(b, (.5, y + .42), (.88 + long * .36, y - .06), .36, .26, FLAT)
        strut(b, (.6, y + .32), (.95 + long * .70, y - .34), .17, .18, FLAT.but(tone=.78))

    # guard: an eye between two fangs
    b.box((-.95, G - .42, -.72), (.95, G + .46, .72), GUARD)
    b.box((-.62, G - .62, -.62), (.62, G + .8, .62), GUARD.but(tone=.40))
    for s in (1, -1):
        fang = [(s * .8, G - .04), (s * 1.5, G - .12), (s * 2.1, G + .08), (s * 2.54, G + .52), (s * 2.78, G + 1.08), (s * 2.84, G + 1.66), (s * 2.76, G + 2.18), (s * 2.58, G + 2.66)]
        path(b, fang, [.84, .78, .68, .55, .41, .28, .16], [1.0, .96, .88, .76, .62, .46, .30], GUARD, rib=(.45, .12, BRIGHT))
        strut(b, (s * .04, G - .68), (s * 1.22, G + .02), .24, 1.66, BRASS)                                 # lids of the eye
        strut(b, (s * 1.22, G - .02), (s * .04, G + .80), .24, 1.60, BRASS)

    # collars, and a ring for the finger with a talon under it
    b.prism('y', (0, 0), .84, 1.32, 1.66, BRASS, sides=8)
    b.prism('y', (0, 0), .86, -2.62, -2.2, BRASS, sides=8)
    P, R = -3.40, .82
    hoop = [(R * math.sin(math.radians(45 * i + 22.5)), P + R * math.cos(math.radians(45 * i + 22.5))) for i in range(8)]
    path(b, hoop, .40, [.74, .66, .58, .50, .50, .58, .66, .74], GUARD, closed=True)
    path(b, [(.62, P - .5), (.60, P - 1.0), (.25, P - 1.42), (-.3, P - 1.6)], [.44, .34, .18], [.5, .4, .26], BRIGHT)

    leather(w.hilts['leather'], -2.25, 1.4, .68, 4, tail=False)
    bone(w.hilts['bone'], -2.25, 1.4, .68, 4)
    blaze(w.hilts['blaze'], -2.25, 1.4, .72, twist=130)

    # the vein: three talons, one in the fuller and one on each slope, that hook in toward the tip
    trunk = [(0, G + .7), (.12, 4.2), (-.1, 5.7), (.09, 7.1), (.04, 8.5)]
    tipward = [(.04, 8.4), (.07, 9.8), (.11, 11.0)]
    talons = [[(-.10, 3.4), (-.50, 4.6), (-.86, 6.1), (-.84, 7.7), (-.46, 9.3)], [(.10, 3.8), (.46, 4.9), (.72, 6.2), (.68, 7.6), (.40, 9.0)]]
    thorns = [[(-.86, 6.1), (-1.14, 6.9)], [(-.84, 7.7), (-1.04, 8.5)], [(.72, 6.2), (.9, 7.0)]]
    for awake, g in ((False, w.asleep), (True, w.awake)):
        p = g.part('vein')
        mat, gem = (LIT, LIT) if awake else (DULL, DULL_GEM)
        wide = 1.25 if awake else 1.0
        path(p, trunk, (.32 * wide, .26 * wide), .41, mat)
        for side in (1, -1):
            path(p, [blade.on(x, y, side, .12) for x, y in tipward], (.24 * wide, .15 * wide), .1, mat, n=(0, 0, side))
            for t in talons + thorns:
                pts = [blade.on(x, y, side, .02) for x, y in t]
                if len(t) > 2:
                    pts[0], pts[1] = (*t[0], side * .2), (*t[1], side * .53)
                path(p, pts, (.22 * wide, .15 * wide), .1, mat, n=lambda i, m, side=side: blade.normal(m[0], m[1], side))
        for k, (x, y) in enumerate(((1, 1), (-1, 1), (-1, -1), (1, -1))):       # an almond: four bars along its rim that close over its middle
            strut(p, (x * .66, G + .05), (0, G + .05 + y * .21), .34, 1.70 + .035 * k, gem, over=(0, .06))
        if awake:
            ghost(path(p, trunk, (.15, .11), .50, HEART))
            strut(p, (0, G - .36), (0, G + .49), .17, 1.9, HEART)
            s = p = w.awake.part('spirit')
            rim = Flow(VEIN, wave=6, low=.8, alpha_low=45, alpha_high=120, seed=3)
            fire = (Flow(VEIN, wave=6, low=.8, alpha_low=80, alpha_high=150, seed=4), Flow(VEIN, wave=6, low=.85, alpha_low=140, alpha_high=230, seed=4))
            aura(s, left[1:], .14, .42, rim)
            aura(s, right[1:], .14, .42, rim)
            crescent = [(-1.32, 2.95), (-1.66, 4.1), (-1.98, 5.6), (-2.12, 7.3), (-2.0, 9.0), (-1.58, 10.6), (-.88, 12.1), (.05, 13.4), (1.0, 14.3)]
            ghost(path(s, [(x + .06, y) for x, y in crescent[1:7]], [.14, .22, .28, .24, .14], .17, fire[1]), path(s, crescent, [.2, .42, .62, .76, .72, .56, .36, .17], .10, fire[0]))
            back = [(1.38, 4.9), (1.62, 6.1), (1.70, 7.5), (1.50, 9.1), (1.06, 10.7), (.62, 11.8)]
            ghost(path(s, back, [.16, .34, .44, .34, .16], .10, fire[0]))
            ice = (Flow(VEIN, wave=5, low=.86, alpha_low=130, alpha_high=190, seed=7), Flow(VEIN, wave=5, low=.6, high=.8, alpha_low=130, alpha_high=190, seed=7), HEART)
            sliver(s, (0, P, 0), 1.0, .42, ice)
    return w


# ---- the rapier

def rapier():
    w = Weapon('spirit_rapier', density=DENSITY, hand_scale=.85)
    b = w.body.part('body')
    G = 2.55
    left = [(-.52, 5.6), (-.33, 22.4), (0, 25.0)]
    groove = [(-.15, 5.6), (-.11, 21.5), (-.02, 22.4)]
    blade = Ground(left, mirrored(left), slope=.62, hollow=(groove, mirrored(groove)))
    blade.slopes(b, SLOPE, wide=.8)
    b.box((-.24, 5.6, -.17), (.24, 22.4, .17), GROOVE, only=('north', 'south'))

    # ricasso: the thick square root of the blade, with a collar where the edges begin
    b.box((-.68, G, -.36), (.68, 6.1, .36), BRIGHT)
    b.box((-.50, G, -.46), (.50, 6.5, .46), BRIGHT.but(tone=.66))
    for s in (1, -1):
        strut(b, (s * .55, 5.5), (s * .92, 6.5), .26, .46, GUARD.but(tone=.6))
        strut(b, (s * .7, 6.1), (s * 1.02, 7.0), .13, .28, BRIGHT)

    # the cup: ribs that swirl from a hub to a rim, with gaps between them
    ribs = 10
    wheel = lambda r, y, a: (r * math.cos(math.radians(a)), y, r * math.sin(math.radians(a)))
    bowl = ((1.0, 4.45, 0), (2.0, 4.28, 10), (2.66, 3.72, 20), (2.84, 2.9, 29))     # a rib's points: radius, height, how far round

    def dome(k, m):                                                          # which way the bowl looks at its k-th ring
        (r0, y0, _), (r1, y1, _) = bowl[k], bowl[k + 1]
        u = unit((m[0], 0, m[2]))
        return u * (y0 - y1) + np.array([0, r1 - r0, 0])
    rib = lambda i, lift=0.0: [wheel(r + lift * (.3 + .25 * k), y + lift * (1 - .25 * k), 360 / ribs * i + a) for k, (r, y, a) in enumerate(bowl)]
    b.prism('y', (0, 0), 1.22, 4.22, 4.62, GUARD.but(edge=.2), sides=8)
    b.prism('y', (0, 0), .98, 4.3, 4.85, BRASS, sides=8)
    for i in range(ribs):
        path(b, rib(i), [.52, .84, 1.0], .2, GUARD.but(tone=.52 + .05 * (i % 2), edge=.26), n=dome)
    path(b, [wheel(3.08, 2.74, 30 * i + 15) for i in range(12)], .36, .44, BRASS, n=(0, 1, 0), closed=True)

    # block, quillons in an S, the bow over the knuckles and two sweeping bars from it up to the rim
    b.box((-1.05, G - .55, -.72), (1.05, G + .45, .72), GUARD)
    b.box((-.8, G - .75, -.9), (.8, G + .6, .9), GUARD.but(tone=.42))
    for s, rise in ((1, -1), (-1, 1)):
        path(b, [(s * .9, G - .15), (s * 3.2, G - .15 + rise * .02), (s * 4.2, G - .15 + rise * .25), (s * 4.95, G - .15 + rise * .78), (s * 5.35, G - .15 + rise * 1.55), (s * 5.4, G - .15 + rise * 2.35)],
             [.56, .52, .46, .40, .34], [.56, .52, .46, .40, .34], GUARD.but(tone=.58), n=(1, 0, 1))
        diamond(b, s * 5.39, G - .15 + rise * 2.6, .64, .32, BRASS)
    bow = [(-2.95, 2.5), (-3.45, 1.1), (-3.4, -.8), (-2.85, -2.5), (-1.85, -3.6), (-.6, -3.95)]
    path(b, bow, (.50, .42), (.50, .42), GUARD.but(tone=.58), n=(1, 0, 1))
    for z in (1, -1):
        path(b, [(-3.42, .6, 0), (-2.75, 1.35, z * 1.45), (-1.2, 1.95, z * 2.55), (.9, 2.4, z * 2.8), (2.3, 2.75, z * 1.95)], (.34, .28), .34, GUARD.but(tone=.54), n=lambda i, m: (m[0], 0, m[2]))

    # collars and an urn
    b.prism('y', (0, 0), .86, 1.5, 1.95, BRASS, sides=8)
    b.prism('y', (0, 0), .80, -3.1, -2.72, BRASS, sides=8)
    plain = GUARD.but(edge=.14)
    b.prism('y', (0, 0), .80, -4.55, -3.0, plain.but(tone=.50), sides=8)
    b.prism('y', (0, 0), 1.04, -4.2, -3.38, plain.but(tone=.60), sides=8)
    b.prism('y', (0, 0), .36, -5.05, -4.6, BRASS, sides=6)

    leather(w.hilts['leather'], -2.75, 1.6, .70, 4, tail=False)
    bone(w.hilts['bone'], -2.75, 1.6, .68, 4)
    blaze(w.hilts['blaze'], -2.75, 1.6, .74)

    # the vein: a rose's stem up the blade, thorns to both edges, roots over the cup
    roots = [1, 3, 6, 8]
    for awake, g in ((False, w.asleep), (True, w.awake)):
        p = g.part('vein')
        mat, gem = (LIT, LIT) if awake else (DULL, DULL_GEM)
        wide = 1.2 if awake else 1.0
        path(p, [(0, 3.1), (0, 6.6)], .34 * wide, 1.02, mat)
        path(p, [(0, 6.4), (0, 14.0), (0, 22.9)], (.26 * wide, .18 * wide), .46, mat)
        for i in range(7):
            y, s = 7.6 + 2.05 * i, 1 if i % 2 else -1
            for side in (1, -1):
                strut(p, (s * .05, y, side * .27), blade.on(s * (.46 - .02 * i), y + 1.15, side, .03), .17 * wide, .1, mat, n=blade.normal(s * .3, y + .6, side))
        for i in roots:
            path(p, rib(i, .12), [.26 * wide, .24 * wide, .2 * wide], .12, mat, n=dome)
        diamond(p, 0, G - .05, .74, 1.0, gem)
        if awake:
            ghost(path(p, [(0, 3.1), (0, 6.6)], .15, 1.1, HEART), path(p, [(0, 6.5), (0, 14.0), (0, 21.5)], (.12, .08), .54, HEART))
            s = w.awake.part('spirit')
            fire = (Flow(VEIN, wave=7, low=.8, alpha_low=70, alpha_high=150, seed=4), Flow(VEIN, wave=7, low=.85, alpha_low=130, alpha_high=230, seed=4))
            vine, steps = [], 18
            for i in range(steps + 1):
                u = i / steps
                r, a = 1.30 - .82 * u ** .8, 360 * 2.6 * u + 40
                vine.append((r * math.cos(math.radians(a)), 7.0 + 16.4 * u, r * math.sin(math.radians(a))))
            ghost(path(s, vine, (.36, .18), .07, Flow(VEIN, wave=7, low=.85, alpha_low=165, alpha_high=235, seed=4), n=lambda i, m: (m[0], 0, m[2])))
            for i in range(6):
                a = 60 * i + 30
                petal = [wheel(1.2, 4.7, a), wheel(2.2, 5.5, a + 4), wheel(2.85, 6.7, a + 9), wheel(2.98, 7.9, a + 14)]
                ghost(path(s, petal, [.9, 1.36, 1.3], .07, fire[0], n=lambda k, m: (m[0], -.5, m[2])))
                for turn in (10, -10):                                       # its point: two bars that meet
                    ghost(strut(s, wheel(3.0, 7.75, a + 14 + turn * .75), wheel(2.55, 9.7, a + 19), .46, .06 + .002 * turn, fire[0], n=(petal[3][0], .3, petal[3][2])))
            strut(s, (0, 24.3), (0, 26.2), .22, .22, fire[1], n=(1, 0, 1)).ghost = True
            strut(s, (0, 24.6), (0, 27.0), .12, .12, fire[1], n=(1, 0, 1)).ghost = True
    return w


WEAPONS = {'dagger': dagger, 'sword': sword, 'rapier': rapier}


def main():
    a = argparse.ArgumentParser()
    a.add_argument('names', nargs='*')
    a.add_argument('--look', metavar='DIR')
    o = a.parse_args()
    for name in o.names or WEAPONS:
        w = WEAPONS[name]().paint()
        for layer, g in w.layers().items():
            print(f'{w.id} {layer}: {len(g.boxes())} boxes, {g.image.size}, {len(g.frames)} frames, clashes {len(g.clashes())}')
        if o.look:
            w.look(o.look)
        else:
            w.save()


if __name__ == '__main__':
    main()
