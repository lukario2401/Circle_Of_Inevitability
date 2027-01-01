"""Spirit katana, scythe and spear: shape, paint and files. Built on forge_kit (read its head first: +y is the way to the tip, the fist is at 0, the edge -x).

    python3 tools/model_gen/spirit_forge/polearms.py                       writes all three (models, textures, meshes, items)
    python3 tools/model_gen/spirit_forge/polearms.py --look DIR            pictures only
    python3 tools/model_gen/spirit_forge/polearms.py --only katana ...     one of them

How the curves are made: a blade is two outlines (Line), its edge and its back. Short boxes lie along them, each with one long side exactly on the outline
(slab: a flat piece, wedge: the two slanted faces of a bevel). Everything painted on them asks the outlines where a pixel is (how far along, how far from
the edge), so a temper line or a vein runs on over the joints as if the blade were one piece.
"""
import argparse
import math
import os
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from forge_kit import (Weapon, Mat, HAND, HILTS, VEIN, CORE, _xyz, clouds, speckle,        # noqa: E402
                       STEEL, DARK_STEEL, IRON, BRASS, LEATHER, BONE, BLAZE, VEIN_ASLEEP)

FLAT = ('north', 'south')


# ---- lines

class Line:
    """A line in the plane of the blade: points (x, y) measured along. 'right' of its way is +u."""

    def __init__(self, pts):
        self.p = np.array(pts, float)
        d = np.diff(self.p, axis=0)
        self.s = np.concatenate([[0], np.cumsum(np.hypot(d[:, 0], d[:, 1]))])
        self.long = float(self.s[-1])

    @classmethod
    def through(cls, pts, n=24):
        """Smooth through a few points (Catmull-Rom)."""
        p = np.array(pts, float)
        p = np.concatenate([[2 * p[0] - p[1]], p, [2 * p[-1] - p[-2]]])
        out = []
        for i in range(1, len(p) - 2):
            a, b, c, d = p[i - 1:i + 3]
            for t in np.arange(n) / n:
                out.append(.5 * ((2 * b) + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
        return cls(out + [p[-2]])

    def at(self, s):
        s = np.asarray(s, float)
        q = np.stack([np.interp(s, self.s, self.p[:, i]) for i in (0, 1)], -1)
        first, last = self._dir(0), self._dir(self.long)
        return q + np.minimum(s, 0)[..., None] * first + np.maximum(s - self.long, 0)[..., None] * last

    def _dir(self, s):
        s = np.clip(s, 0, self.long)
        a, b = max(0.0, float(s) - .05), min(self.long, float(s) + .05)
        q = [np.array([np.interp(v, self.s, self.p[:, i]) for i in (0, 1)]) for v in (a, b)]
        return (q[1] - q[0]) / max(1e-9, np.hypot(*(q[1] - q[0])))

    def right(self, s):
        d = self._dir(s)
        return np.array([d[1], -d[0]])

    def lean(self, s):
        """The turn about z (degrees) that lays +y along the line here."""
        d = self._dir(s)
        return math.degrees(math.atan2(-d[0], d[1]))

    def beside(self, off, n=160):
        """The line 'off'(s) to the right of this one."""
        return Line([self.at(s) + self.right(s) * off(s) for s in np.linspace(0, self.long, n)])

    def bends(self, s0, s1, n, stiff=7.0):
        """n pieces from s0 to s1 that turn about alike: short where it bends. 'stiff': degrees that count as much as one unit of length."""
        s = np.linspace(s0, s1, 200)
        a = np.unwrap(np.radians([self.lean(v) for v in s]))
        cost = np.concatenate([[0], np.cumsum(np.diff(s) + np.abs(np.degrees(np.diff(a))) / stiff)])
        return np.interp(np.linspace(0, cost[-1], n + 1), cost, s)

    def near(self, q):
        """How far along (s) and how far to the right (u) each point (..., 2) is."""
        q = np.asarray(q, float)
        flat = q.reshape(-1, 2)
        a, d = self.p[:-1], np.diff(self.p, axis=0)
        ll = np.maximum((d ** 2).sum(1), 1e-12)
        s, u = np.empty(len(flat)), np.empty(len(flat))
        for i in range(0, len(flat), 4000):
            w = flat[i:i + 4000, None] - a[None]
            t = (w * d[None]).sum(-1) / ll
            lo, hi = np.zeros(len(a)), np.ones(len(a))
            lo[0], hi[-1] = -1e9, 1e9
            t = np.clip(t, lo, hi)
            g = w - t[..., None] * d[None]
            dist = (g ** 2).sum(-1)
            k = dist.argmin(1)
            r = np.arange(len(k))
            s[i:i + 4000] = self.s[k] + t[r, k] * np.sqrt(ll[k])
            side = np.sign(w[r, k, 0] * d[k, 1] - w[r, k, 1] * d[k, 0])
            u[i:i + 4000] = np.sqrt(dist[r, k]) * np.where(side == 0, 1, side)
        return s.reshape(q.shape[:-1]), u.reshape(q.shape[:-1])


# ---- pieces along a line

def _chord(p, q):
    p, q = np.array(p, float), np.array(q, float)
    d = q - p
    return (p + q) / 2, float(np.hypot(*d)), math.degrees(math.atan2(-d[0], d[1]))


def slab(part, p, q, u0, u1, z, mat, over=(.1, .1), **more):
    """A flat piece with the chord p -> q as its measure: from u0 to u1 (right of the chord is +), 'z' thick each way (or (from, to)), longer by 'over' at both ends."""
    m, long, a = _chord(p, q)
    z0, z1 = (-z, z) if np.isscalar(z) else z
    return part.box((m[0] + u0, m[1] - long / 2 - over[0], z0), (m[0] + u1, m[1] + long / 2 + over[1], z1), mat, turn=(0, 0, a), about=(m[0], m[1], 0), **more)


def wedge(part, p, q, u_edge, u_in, z_edge, z_in, mat, over=(.1, .1), thick=.09, faces=('out', 'rim')):
    """The two slanted faces of a bevel: z_edge (half) thick at u_edge, z_in at u_in."""
    m, long, a = _chord(p, q)
    (ua, za), (ub, zb) = sorted(((u_edge, z_edge), (u_in, z_in)))
    wide, slope = math.hypot(ub - ua, zb - za), math.degrees(math.atan2(zb - za, ub - ua))
    c, s = math.cos(math.radians(a)), math.sin(math.radians(a))
    rim = 'west' if u_edge < u_in else 'east'
    out = []
    for side in (1, -1):
        at = (m[0] + c * ua, m[1] + s * ua, side * za)
        only = (('south' if side > 0 else 'north'),) + ((rim,) if 'rim' in faces else ()) + (('up', 'down') if 'ends' in faces else ())
        z = (at[2] - thick, at[2]) if side > 0 else (at[2], at[2] + thick)
        out.append(part.box((at[0], at[1] - long / 2 - over[0], z[0]), (at[0] + wide, at[1] + long / 2 + over[1], z[1]), mat,
                            turn=(0, -slope * side, a), about=at, only=only))
    return out


def band(part, at, lean, half, y0, y1, mat, tilt=(0, 0), **more):
    """A box round a leaning rod: half = (x, z) half widths, from y0 to y1 along it. tilt = (about x, about z) turns it out of square."""
    x, y = at
    hx, hz = half
    return part.box((x - hx, y + y0, -hz), (x + hx, y + y1, hz), mat, turn=(tilt[0], more.pop('spin', 0), lean + tilt[1]), about=(x, y, 0), **more)


def round_rod(part, at, lean, r, y0, y1, mat, **more):
    """A rod of eight sides out of two boxes (chamfered corners)."""
    return [band(part, at, lean, (r, r * .58), y0, y1, mat, **more), band(part, at, lean, (r * .58, r - .012), y0 + .006, y1 - .006, mat, **more)]


def strip(part, a, b, normal, half, mat, over=(.04, .04)):
    """A thin flat strip from a to b (x, y, z) that lies on a surface with this normal: one side branch of a vein, straight however it is turned."""
    a, b = np.array(a, float), np.array(b, float)
    y = (b - a) / np.linalg.norm(b - a)
    z = np.array(normal, float)
    z -= y * (z @ y)
    z /= np.linalg.norm(z)
    x = np.cross(y, z)
    turn = [math.degrees(v) for v in (math.atan2(y[2], z[2]), -math.asin(max(-1, min(1, x[2]))), math.atan2(x[1], x[0]))]
    m, long = (a + b) / 2, float(np.linalg.norm(b - a))
    out = part.box((m[0] - half, m[1] - long / 2 - over[0], m[2] - .05), (m[0] + half, m[1] + long / 2 + over[1], m[2]), mat, turn=turn, about=m, only=('south',))
    out.ghost = True
    return out


def inside(line, q, side, slack=.02):
    """Whether all points are on that side (+1 right, -1 left) of the line."""
    return bool((line.near(np.array(q))[1] * side >= -slack).all())


def roomy(p, q, sign, line, side, most, slack=.02):
    """How wide a piece on the chord p -> q may be (toward sign) before its far corners cross the line."""
    m, long, a = _chord(p, q)
    r = np.array([math.cos(math.radians(a)), math.sin(math.radians(a))]) * sign
    w = most
    while w > .12 and not inside(line, [np.array(p) + r * w, np.array(q) + r * w], side, slack):
        w -= .04
    return w


# ---- paint

class Art(Mat):
    """A material whose tone a function may change: fn(canvas, tone) -> tone."""

    def __init__(self, base, fn, **changes):
        self.__dict__.update(base.but(**changes).__dict__)
        self.fn = fn

    def tones(self, c):
        return self.fn(c, super().tones(c))


class Strokes:
    """A vein: strokes [(points, half width at its start, at its end)] in the plane of the blade."""

    def __init__(self, strokes):
        self.lines = [(Line(p), a, b) for p, a, b in strokes]

    def far(self, q, extra=0.0):
        """How deep inside the vein each point is (> 0 inside), and how far along its stroke."""
        best = np.full(q.shape[:-1], -99.0)
        for line, a, b in self.lines:
            s, u = line.near(q)
            t = np.clip(s / line.long, 0, 1)
            out = np.maximum(np.maximum(-s, s - line.long), 0)
            best = np.maximum(best, a + (b - a) * t + extra - np.hypot(np.abs(u), out))
        return best


class Dull(Mat):
    """The vein asleep: gray inside the strokes, clear elsewhere. where(canvas) -> points in the strokes' plane."""

    def __init__(self, strokes, where=None, **changes):
        self.__dict__.update(VEIN_ASLEEP.but(**{'ramp': DULL.ramp, 'tone': .5, **changes}).__dict__)
        self.strokes, self.where = strokes, where or (lambda c: c.world[..., :2])

    def paint(self, c, frame=0):
        out = super().paint(c)
        deep = self.strokes.far(self.where(c))
        out[..., 3] = np.where(deep >= -.04, 255, 0)
        return out


DULL = VEIN_ASLEEP.but(ramp=['505050', '6A6A6A', '838383', '9C9C9C', 'B4B4B4', 'CCCCCC'], tone=.5)


class Spirit(Mat):
    """Light that is alive, in 'frames' pictures. fn(canvas, phase) -> (bright 0..1, clear 0..1), phase 0..1 comes round to where it began."""

    def __init__(self, fn, tint=VEIN, frames=16, low=.45, glow=15, seed=3):
        super().__init__(['808080'], 'none', glow=glow, seed=seed)
        self.fn, self.tint, self.frames, self.low = fn, tint, frames, low

    def paint(self, c, frame=0):
        bright, solid = self.fn(c, frame / self.frames)
        out = np.empty((c.h, c.w, 4), np.uint8)
        out[..., :3] = np.clip((self.low + (1 - self.low) * bright) * 255, 0, 255)[..., None]
        out[..., 3] = np.clip(solid * 255, 0, 255)
        return out


def kept(c, name, make):
    """Worked out once for a canvas (the pictures of one face ask the same again and again)."""
    if not hasattr(c, 'store'):
        c.store = {}
    if name not in c.store:
        c.store[name] = make()
    return c.store[name]


def pulse(s, phase, wave, sharp=1.6, turns=1):
    """Light running along s, one crest every 'wave' units."""
    return (.5 + .5 * np.sin((s / wave - turns * phase) * 2 * math.pi)) ** sharp


def drift(a, b, phase, size, seed):
    """Soft noise over (a, b) that flows and comes round."""
    t = phase * 2 * math.pi
    return clouds(np.stack([a / size, b / size + .8 * math.cos(t), .8 * math.sin(t) + np.zeros_like(a)], -1), 1, seed)


# ---- in the hand

class Held(Weapon):
    """first: where the fist is in your own view (x, y, z from the hand's place, pixels; a vanilla sword's is 1.1, -.9, -.4) and how large the weapon is there.
    A long weapon held like a sword would leave the picture, so these hold it lower and further off. The turn stays the game's own (swings count on it)."""

    def __init__(self, id, first, **more):
        super().__init__(id, **more)
        self.in_view = first
        for g in self.layers().values():
            _keep_ends(g)

    def display(self):
        out = super().display()
        s, off = self.fit()
        turn, _, _ = HAND['firstperson']
        x, y, z, size = self.in_view
        k = size / s
        t = np.array([x, y, z]) - _xyz(turn[0], turn[1], turn[2] - 45) @ (np.array(off) - 8 + np.array([0, self.hold * s, 0])) * k
        out['firstperson_righthand'].update(translation=[round(float(v), 3) for v in t], scale=[round(k, 4)] * 3)
        return out


def _keep_ends(gear):
    """The kit drops a face when the middle of each of its pixels is buried in another box. A face one pixel wide may still show at its ends: look closer."""
    light = gear._light

    def closer(faces, *more):
        out = light(faces, *more)
        for c, (bright, hidden) in zip(faces, out):
            if hidden.all():
                u, v = np.meshgrid(np.linspace(.03, .97, 9), np.linspace(.03, .97, 9))
                p = c.box.world(c.box.point(c.face, u, v, .02))
                shut = np.zeros(u.shape, bool)
                for b in c.box.part.boxes:
                    if b is not c.box and not b.ghost and not hasattr(b, 'round'):
                        shut |= b.holds(p)
                if (~shut).sum() > 3:
                    hidden[...] = False
                    bright[...] = .85
        return out
    gear._light = closer


# ---- grips: three that really differ, along any line, (hx, hz) half as thick as what they wrap

def bone_grip(part, line, s0, s1, hx, hz, n, spur=.55, back=1):
    """A spine: vertebrae with a carved face and a spur each along the back (back = +1: on the +x side)."""
    step = (s1 - s0) / n
    dark, pale = BONE.but(tone=.36), BONE.but(tone=.66)
    mid = lambda s: (line.at(s), line.lean(s))
    for i in range(0, n, 2):                                                     # what shows between them
        a, b = s0 + i * step, min(s1, s0 + (i + 2) * step)
        at, lean = mid((a + b) / 2)
        band(part, at, lean, (hx * .95, hz * .84), -(b - a) / 2 - .05, (b - a) / 2 + .05, dark)
    for i in range(n):
        s = s0 + (i + .5) * step
        at, lean = mid(s)
        k = 1.0 + .07 * math.sin(math.pi * (i + .5) / n) - .02 * (i % 2)
        band(part, at, lean, (hx * 1.12 * k, hz * .92 * k), -step * .36, step * .30, BONE, tilt=(0, -4 * back)).draw(FLAT, carved(i))
        band(part, at, lean, (hx * .74 * k, hz * 1.2 * k), -step * .27, step * .36, pale, tilt=(0, -4 * back)).draw(FLAT, carved(i + 50))
        if spur:
            c, d = math.cos(math.radians(lean)), math.sin(math.radians(lean))
            x = back * hx * 1.02 * k
            p = (at[0] + c * x, at[1] + d * x)
            part.box((p[0] - .2, p[1] - .22, -hz * .34), (p[0] + .2, p[1] + .22 + spur, hz * .34), pale, turn=(0, 0, lean - back * 48), about=(p[0], p[1], 0))


def carved(seed):
    """A hair crack and a worn pore or two."""
    def fn(c):
        rng = np.random.default_rng(seed * 7 + (c.face == 'north'))
        x, y = int(rng.integers(1, max(2, c.w - 1))), 0
        for _ in range(int(rng.integers(2, 5))):
            c.darker(x, y, .28)
            x, y = x + int(rng.integers(-1, 2)), y + 1
    return fn


def ember(c):
    """A blaze rod's skin: bands of hotter and darker fire that wind round it."""
    p = c.world
    w = np.sin((p[..., 1] * .9 + p[..., 0] * 1.5 + p[..., 2] * 1.5) * 2.4) * .2 + (speckle(p, (.5, .5, .5), 11) - .5) * .28
    edge = np.minimum(np.arange(c.w) + .5, c.w - np.arange(c.w) - .5)[None] / max(1, c.w / 2)
    t = np.clip(.5 + w + (np.clip(edge, 0, 1) - .55) * .5, 0, .999)
    ramp = np.array(BLAZE.ramp)
    c.px[..., :3] = ramp[(t * len(ramp)).astype(int)]


def blaze_grip(part, line, s0, s1, hx, hz, clasps, rods=((-.5, 0), (.5, 0)), thick=.42, specks=7, seed=4, core=True, claws=True, turned=True, pieces=None):
    """Burning rods side by side in dark clasps; rods: where (x, z, as a share of hx, hz)."""
    n = pieces or max(2, round((s1 - s0) / 3.2))
    for i in range(n):
        a, b = s0 + (s1 - s0) * i / n, s0 + (s1 - s0) * (i + 1) / n
        at, lean = line.at((a + b) / 2), line.lean((a + b) / 2)
        for j, (rx, rz) in enumerate(rods):
            c, d = math.cos(math.radians(lean)), math.sin(math.radians(lean))
            x, y = at[0] + c * rx * hx, at[1] + d * rx * hx
            t = thick - .012 * (i % 2)
            for p, q in ((t, t * .6), (t * .6, t - .01)) if turned else ((t, t),):
                part.box((x - p, y - (b - a) / 2 - .03, rz * hz - q), (x + p, y + (b - a) / 2 + .03, rz * hz + q), BLAZE, turn=(0, 0, lean), about=(x, y, 0),
                         skip=('up', 'down')).draw(('north', 'south', 'east', 'west'), ember)
        if core:
            band(part, at, lean, (hx * .5, hz * .22), (a - b) / 2 - .02, (b - a) / 2 + .02, IRON.but(tone=.2), skip=('up', 'down'))      # the dark between them
    for i in range(clasps):
        s = s0 + .28 + (s1 - s0 - .56) * i / (clasps - 1)
        at, lean = line.at(s), line.lean(s)
        end = i in (0, clasps - 1)
        h = .3 if end else .22
        band(part, at, lean, (hx * 1.13, hz * .98), -h, h, IRON)
        band(part, at, lean, (hx * .62, hz * 1.16), -h * .72, h * .72, IRON.but(tone=.56))
        if claws and not end:                                                    # a claw on each side holds the rods
            for side in (-1, 1):
                c, d = math.cos(math.radians(lean)), math.sin(math.radians(lean))
                x, y = at[0] + c * side * hx * 1.08, at[1] + d * side * hx * 1.08
                part.box((x - .13, y - .5, -.17), (x + .13, y + .5, .17), IRON.but(tone=.5), turn=(0, 0, lean), about=(x, y, 0))
    rng = np.random.default_rng(seed)
    hot = BLAZE.but(tone=.9, glow=15)
    for i in range(specks):                                                       # sparks that broke out of the skin
        s = s0 + .8 + (s1 - s0 - 1.6) * (i + .2 + .5 * rng.random()) / specks
        at, lean = line.at(s), line.lean(s)
        rx, rz = rods[i % len(rods)]
        out, r = (1 if i % 4 < 2 else -1), .12 + .05 * rng.random()
        x = at[0] + rx * hx + (rng.random() - .5) * .4
        part.box((x - r, at[1] - r, rz * hz + out * thick - r), (x + r, at[1] + r, rz * hz + out * thick + r), hot, turn=(0, 0, 45))


# ---- katana

def arc(lean, s0, s1, n=200):
    """Points along a line that leans lean(s) degrees toward +x, through (0, 0) at s = 0."""
    s = np.linspace(s0, s1, n)
    a = np.radians([lean(v) for v in s])
    x = np.concatenate([[0], np.cumsum(np.diff(s) * (np.sin(a[1:]) + np.sin(a[:-1])) / 2)])
    y = np.concatenate([[0], np.cumsum(np.diff(s) * (np.cos(a[1:]) + np.cos(a[:-1])) / 2)])
    return np.stack([x - np.interp(0, s, x), y - np.interp(0, s, y)], 1)


class Katana:
    FROM, YOKOTE, TIP = 3.2, 22.9, 26.0                                            # along the middle line, from the fist

    def __init__(self):
        self.w = w = Held('spirit_katana', (.3, -3.6, -5.9, .66), density=4)
        lean = lambda s: -4 + (1.12 * max(0, s - 3) + .7 * min(0, s - 3))
        whole = arc(lean, -9, self.TIP, 600)
        s = np.linspace(-9, self.TIP, 600)
        pick = lambda a, b: Line(np.stack([np.interp(np.linspace(a, b, 260), s, whole[:, i]) for i in (0, 1)], 1))
        self.mid, self.hilt = pick(self.FROM, self.TIP), pick(-8.6, self.FROM + 1)
        self.h0 = -8.6
        wide = lambda s: 2.55 - .75 * (s / (self.YOKOTE - self.FROM)) ** .8 if s > 0 else 2.55
        self.wide = wide
        k = self.YOKOTE - self.FROM
        tip = self.mid.long - k

        def edge(s):
            t = max(0.0, (s - k) / tip)
            return -.56 * wide(min(s, k)) + 1.0 * wide(k) * t ** 2.1
        self.edge = self.mid.beside(edge, 300)
        self.back = self.mid.beside(lambda s: .44 * wide(min(s, k)), 300)
        self.k = k
        self.cuts = list(np.linspace(0, k, 13))
        self.veins()
        self.blade()
        self.fittings()
        self.grips()
        self.asleep()
        self.awake()

    def half(self, s):
        """Half its thickness at the back, thinner toward the tip."""
        return .52 - .17 * s / self.mid.long

    def spot(self, s, v):
        """A place on the blade: s along, v 0 at the edge to 1 at the back."""
        return (1 - v) * self.edge.at(self.on_edge(s)) + v * self.back.at(self.on_back(s))

    def on_edge(self, s):
        return self.edge.near(self.mid.at(s) - self.mid.right(s) * .5)[0] if s < self.k else self.edge.long * s / self.mid.long

    def on_back(self, s):
        return self.back.near(self.mid.at(s))[0]

    def veins(self):
        """A river with its arms: it runs up under the back, and each arm leaves for the temper line, toward the tip."""
        sway = lambda s: .795 + .03 * math.sin(s * .8 + .6)
        self.main = [self.spot(s, sway(s)) for s in self.cuts + [self.k + 1.1]]
        self.arms = []                                                           # [(s, v), ...]: each on the flat first, then down the bevel
        for s, long, deep in ((2.1, 2.7, .34), (5.2, 2.4, .40), (8.2, 2.8, .32), (11.3, 2.4, .40), (14.2, 2.6, .34), (17.0, 2.2, .42)):
            v0 = sway(s)
            self.arms.append([(s, v0), (s + .42 * long, .585), (s + .72 * long, .585 + (deep - .585) * .62), (s + long, deep)])

    def surface(self, s, v, side):
        """(place, way out) on the blade's skin, side +1 or -1."""
        i = int(np.clip(np.searchsorted(self.cuts, s) - 1, 0, len(self.cuts) - 2))
        m = (self.cuts[i] + self.cuts[i + 1]) / 2
        z, w = self.half(m), self.wide(m)
        r, slope = self.mid.right(s), 0.0
        if v < .575:
            slope = (z - .08) / (.66 * w)
            z = .05 + slope * v * w
        return np.array([*self.spot(s, v), side * z]), np.array([-slope * r[0], -slope * r[1], side])

    def blade(self):
        b = self.w.body.part('blade')
        def wave(s):                                                              # rounded waves of uneven size
            q = s * 1.65 + .5 * np.sin(s * .7)
            return .27 + .55 * np.abs(np.sin(q)) ** .8 * (.8 + .2 * np.sin(s * .9 + 1))

        def steel(c, tone):
            q = c.world[..., :2]
            s, u = self.edge.near(q)
            sb, ub = self.back.near(q)
            noise = tone - STEEL.tone
            h = wave(s) * np.clip((self.edge.long - s) / 1.4, .45, 1)
            ridge = np.abs(u) / np.maximum(np.abs(u) + np.abs(ub), 1e-6)            # 0 the edge, 1 the back
            t = np.where(ridge > .6, .52, .58) + noise * .7
            t = np.where((u < h + .3) & (u >= h), .42 + noise * .4, t)               # the dark breath over the temper line
            t = np.where(u < h, .80 + noise * .2, t)
            t = np.where((u < h) & (u > h - .25), .99, t)                              # the line itself
            if c.face in ('east',):
                z = np.abs(c.world[..., 2])
                t = np.where(z < .16, .78, .5) + noise
            return t
        M = Art(STEEL, steel, edge=.0)
        for i, (a, e) in enumerate(zip(self.cuts, self.cuts[1:])):
            m = (a + e) / 2
            z = self.half(m)
            w = self.wide(m)
            slab(b, self.back.at(self.on_back(a)), self.back.at(self.on_back(e)), -.42 * w, 0, z, M, skip=('up', 'down', 'west'))
            wedge(b, self.edge.at(self.on_edge(a)), self.edge.at(self.on_edge(e)), 0, .6 * w, .05, .05 + (z - .08) * .6 / .66, M)
        # the point: short pieces that turn with the edge, filled up from the back
        E, S = self.edge, self.back
        e0, s0 = self.on_edge(self.k), self.on_back(self.k)
        at = E.bends(e0, E.long, 8)
        for i, (a, e) in enumerate(zip(at, at[1:])):
            p, q, f = E.at(a), E.at(e), (a - e0) / (E.long - e0)
            w = roomy(p, q, 1, S, -1, 1.25)
            z = self.half(self.k + 1.0 + i * .3) * (1 - .6 * f)
            wedge(b, p, q, 0, w, .045, .045 + (z - .07) * min(1, w / 1.1), M, over=(.1, .04 if i < 7 else -.02), faces=('out', 'rim', 'ends'))
        for i, (a, e) in enumerate(((0, .4), (.4, .68), (.68, .86), (.86, .985))):
            p, q = S.at(s0 + (S.long - s0) * a), S.at(s0 + (S.long - s0) * e)
            w = roomy(p, q, -1, E, 1, .42 * self.wide(self.k) - .06 * i, .06 if i < 2 else .11)
            slab(b, p, q, -w, 0, self.half(self.k + 1 + i) * (1 - .2 * i) - .01, M, over=(.1, .03 if i < 3 else 0), skip=('down',))

        a, e, t = (E.at(at[4]) + S.at(s0 + (S.long - s0) * .5)) / 2, (E.at(at[6]) + S.at(s0 + (S.long - s0) * .82)) / 2, S.at(S.long - .1)
        slab(b, a, e, -.3, .3, .2, M, over=(0, .1))                                        # fills the point from within
        slab(b, e, t, -.13, .1, .1, M, over=(.1, 0))
        self.stream(b, STEEL.but(tone=.14, edge=0), .34, .21, .018)                          # the groove the vein lies in

    def along(self, s):
        """(place, lean) on the grip's line, s from the fist."""
        return self.hilt.at(s - self.h0), self.hilt.lean(s - self.h0)

    def fittings(self):
        g = self.w.body.part('fittings')
        iron, gold = IRON.but(tone=.34), BRASS
        at, a = self.along(4.15)

        def file_marks(c, tone):
            up = np.floor((c.local[..., 1] - at[1]) * 4 + 1e-3)
            x = np.floor((c.local[..., 0] - at[0]) * 4 * np.sign(c.local[..., 2]) + 1e-3)
            return .56 + c.edge * .2 + np.where((x + up) % 3 == 0, -.17, 0) * (c.face in FLAT)
        habaki = Art(gold, file_marks, rough=.05)
        off = -.06 * self.wide(1)
        band(g, (at[0] + off, at[1]), a, (1.40, .64), -.75, .75, habaki)
        band(g, (at[0] + off - .1, at[1]), a, (1.16, .59), .7, 1.05, habaki)
        # guard: a ring of twelve pieces with four lobes, on four spokes, open between them
        at, a = self.along(3.0)
        for i in range(12):
            f = 360 / 12 * i
            lobe = abs(math.cos(math.radians(2 * f)))                               # the lobes lie along x and along z
            r = 2.35 + .6 * lobe ** 1.5
            half = (r + .1) * math.tan(math.radians(15)) + .04
            h = .27 - .012 * (i % 2)
            g.box((at[0] + r - .62, at[1] - h, -half), (at[0] + r, at[1] + h, half), iron, turn=(0, f, a), about=(at[0], at[1], 0),
                  faces={'east': iron.but(tone=.46)})
            if i % 3 == 0:                                                       # a dot of brass let into each lobe
                g.box((at[0] + r - .42, at[1] - h - .05, -.2), (at[0] + r + .05, at[1] + h + .05, .2), gold, turn=(0, f, a), about=(at[0], at[1], 0))
        for i, f in enumerate((45, 135)):
            g.box((at[0] - 2.5, at[1] - .2 - .01 * i, -.3), (at[0] + 2.5, at[1] + .2 + .01 * i, .3), iron.but(tone=.38), turn=(0, f, a), about=(at[0], at[1], 0))
        g.box((at[0] - 1.75, at[1] - .235, -1.3), (at[0] + 1.6, at[1] + .235, 1.3), iron, turn=(0, 0, a), about=(at[0], at[1], 0))
        for s, h, sx, sz in ((3.34, .11, 1.5, .98), (2.66, .11, 1.42, .98)):
            p, l = self.along(s)
            band(g, p, l, (sx, sz), -h, h, gold.but(tone=.6))
        p, l = self.along(2.25)
        band(g, p, l, (1.16, .92), -.34, .34, iron)
        band(g, p, l, (1.22, .97), -.1, .06, gold)
        # pommel cap, its cord and charm
        p, l = self.along(-7.2)
        band(g, p, l, (1.14, .9), -.45, .5, iron)
        band(g, p, l, (1.2, .96), .22, .42, gold)
        band(g, p, l, (.9, .7), -.75, -.4, iron.but(tone=.5))
        cord = Mat(['2A0B0E', '43131A', '5F1C24', '7D2830', '9A3A40', 'B65A5C'], 'cloth', rough=.22, edge=.15, shade=.5, tone=.5)
        pts = [(p[0] + 1.0, p[1] + .1), (p[0] + 1.6, p[1] + .05), (p[0] + 1.95, p[1] - .4), (p[0] + 1.95, p[1] - .95)]
        for i, (q, r) in enumerate(zip(pts, pts[1:])):
            slab(g, q, r, -.14, .14, .14 - .01 * (i % 2), cord, over=(.08, .08))
        e = pts[-1]
        g.box((e[0] - .32, e[1] - .5, -.32), (e[0] + .32, e[1] + .05, .32), gold, turn=(0, 45, 0))
        g.box((e[0] - .25, e[1] - 1.5, -.25), (e[0] + .25, e[1] - .45, .25), cord.but(along='y'), turn=(0, 20, 0))

    def grips(self):
        s0, s1, hx, hz = -6.72, 1.93, .92, .74
        line = self.hilt
        o = self.h0
        # leather: wound crosswise over ray skin, diamonds left open
        p = self.w.hilts['leather'].part('grip')
        skin = Mat(['6E6552', '8D846D', 'AAA189', 'C6BEA6', 'DDD7C3', 'F0ECDD'], 'none', rough=0, edge=.05, shade=.6, tone=.6)
        ray = Art(skin, lambda c, t: t + np.where(speckle(c.local, (.25, .25, .25), 3) > .62, .22, -.1))
        for i in range(3):
            a, b = s0 + (s1 - s0) * i / 3, s0 + (s1 - s0) * (i + 1) / 3
            at, l = self.along((a + b) / 2)
            band(p, at, l, (hx * .9 - .025 * (i % 2), hz * .86 - .025 * (i % 2)), (a - b) / 2 - .04, (b - a) / 2 + .04, ray, skip=('up', 'down'))
        n = 5
        pitch = (s1 - s0 - .7) / n
        tilt = math.degrees(math.atan2(pitch / 2, hx))
        strap = LEATHER.but(tone=.5, along='x')
        for i in range(n):
            at, l = self.along(s0 + .35 + pitch * (i + .5))
            for j, sign in enumerate((1, -1) if i % 2 else (-1, 1)):
                z = hz * 1.06 - .035 * j
                band(p, at, l, (math.hypot(hx, pitch / 2) * 1.02, z), -.27, .27, strap.but(tone=.52 - .07 * j), tilt=(0, sign * tilt)).draw(FLAT, seam)
        for s, h in ((s0 + .2, .24), (s1 - .2, .24)):
            at, l = self.along(s)
            band(p, at, l, (hx * 1.1, hz * 1.12), -h, h, LEATHER.but(tone=.4)).draw(FLAT + ('east', 'west'), stitched)
        at, l = self.along(s0 + .35 + pitch * 4)
        band(p, at, l, (.22, hz * .97), -.42, .42, BRASS.but(tone=.7), tilt=(0, 12))         # a small ornament under the wrap
        bone_grip(self.w.hilts['bone'].part('grip'), line, s0 - o, s1 - o, hx, hz, 7, spur=.5)
        blaze_grip(self.w.hilts['blaze'].part('grip'), line, s0 - o, s1 - o, hx, hz, 5, rods=((-.53, 0), (.55, 0)), thick=.42)

    # ---- the vein

    def stream(self, part, mat, w0, w1, out):
        """The vein's trunk: flat pieces along its line, through the blade, so that it has no stair steps."""
        n = len(self.main) - 1
        for i, (p, q) in enumerate(zip(self.main, self.main[1:])):
            w = w0 + (w1 - w0) * i / n
            slab(part, p, q, -w, w, self.half(i * self.cuts[1] - self.cuts[1]) + out, mat, over=(.04, .04), only=FLAT).ghost = True

    def branches(self, part, mat, out=.05):
        for arm in self.arms:
            for side in (1, -1):
                for j, (a, e) in enumerate(zip(arm, arm[1:])):
                    _, normal = self.surface((a[0] + e[0]) / 2, (a[1] + e[1]) / 2, side)
                    lift = np.array([0, 0, side * (.048 if j == 0 else out)])
                    if j == 0:
                        p, q = self.surface(*a, side)[0], self.surface(e[0], .58, side)[0]
                    else:
                        p, q = (self.surface(s, min(v, .574), side)[0] for s, v in (a, e))
                    strip(part, p + lift, q + lift, normal, (.17, .155, .1)[j], mat, over=(.03, .05)).ghost = True

    def asleep(self):
        p = self.w.asleep.part('vein')
        self.stream(p, DULL, .24, .13, .042)
        self.branches(p, DULL)

    def awake(self):
        g = self.w.awake
        mid = self.mid

        def vein(c, phase):
            s = kept(c, 's', lambda: mid.near(c.world[..., :2])[0])
            return pulse(s, phase, 9) * .8 + .2 * drift(s, s * 0, phase, 1.5, 3), np.ones_like(s)

        def heart(c, phase):
            s = kept(c, 's', lambda: mid.near(c.world[..., :2])[0])
            return .55 + .45 * pulse(s, phase, 9), np.ones_like(s)
        v = g.part('vein')
        self.stream(v, Spirit(vein, VEIN, low=.5), .24, .13, .042)
        self.branches(v, Spirit(vein, VEIN, low=.5))
        self.stream(g.part('heart'), Spirit(heart, CORE, low=.6), .12, .06, .066)
        self.second_edge(g.part('spirit'))

    def second_edge(self, part):
        """A larger blade of light round this one: it grows along the edge and stands out past the point."""
        mid, k, long = self.mid, self.k, self.mid.long
        grow = lambda s: 1.45 * max(0, min(1, (s - 1.5) / (long - 3))) ** 1.1 - .1
        more = 2.6
        tip = long + more - k
        rim = Line([mid.at(s) + mid.right(s) * (-.56 * self.wide(min(s, k)) - grow(s) + (self.wide(k) + grow(long)) * max(0, (s - k) / tip) ** 2.0)
                    for s in np.linspace(.6, long + more, 260)])
        back = Line([mid.at(s) + mid.right(s) * .44 * self.wide(min(s, k)) for s in np.linspace(.6, long + more, 200)])

        def light(c, phase):
            q = c.world[..., :2]
            s, u = kept(c, 'rim', lambda: rim.near(q))
            ub = kept(c, 'back', lambda: back.near(q)[1])
            flick = (drift(s, u, phase, 1.3, 8) - .35) * .5
            run = pulse(s, phase, 9)
            fade = np.clip(s / 5, 0, 1)
            a = (.2 + .22 * run + .5 * np.clip(.7 - u - flick, 0, 1)) * fade
            return .3 + .5 * run, np.where((u < .14) | (ub > 0), 0, a)

        def shine(c, phase):
            s = kept(c, 'rim', lambda: rim.near(c.world[..., :2]))[0]
            return .55 + .45 * pulse(s, phase, 9), np.ones_like(s)
        veil(part, rim, rim.bends(0, rim.long, 7, 4.0), -.1, lambda s: min(2.5, grow(s) + 1.0), Spirit(light, VEIN, low=.4), ahead=.2)
        bright = Spirit(shine, VEIN, low=.55)
        cuts = rim.bends(2.0, rim.long, 15, 5.0)
        for i, (a, e) in enumerate(zip(cuts, cuts[1:])):
            wide = .12 + .2 * min(1, i / 6)
            slab(part, rim.at(a), rim.at(e), 0, wide, .07 + .024 * (i % 2), bright, over=(.03, .03 if i < 14 else 0), skip=('up', 'down') if i < 14 else ('down',)).ghost = True


def veil(part, line, cuts, u0, wide, mat, soft=.7, ahead=0.0, z=.012):
    """Clear plates along a line. Where two meet they fade into each other, so no seam shows."""
    for i, (a, e) in enumerate(zip(cuts, cuts[1:])):
        p, q = line.at(a), line.at(e)
        bend = max(abs(_off(p, q, line.at(v))) for v in np.linspace(a, e, 9))               # how far the line bows out of the chord
        more = soft + wide(e) * math.tan(math.radians(abs(line.lean(a) - line.lean(e)) / 2)) * .5
        slab(part, p, q, u0 - bend, wide(e), z + .02 * (i % 3), Faded(mat, line, a if i else None, e if i < len(cuts) - 2 else None, soft),
             over=(more if i else .1, more if i < len(cuts) - 2 else ahead), only=FLAT).ghost = True


def _off(p, q, r):
    """How far r lies to the right of the line from p to q."""
    d = (q - p) / np.hypot(*(q - p))
    return (r - p)[0] * d[1] - (r - p)[1] * d[0]


class Faded(Mat):
    """Another material that fades in round s0 and out round s1 of a line."""

    def __init__(self, mat, line, s0, s1, soft):
        self.__dict__.update(mat.__dict__)
        self.mat, self.line, self.s0, self.s1, self.soft = mat, line, s0, s1, soft

    def paint(self, c, frame=0):
        out = self.mat.paint(c, frame)
        s = kept(c, 'own', lambda: self.line.near(c.world[..., :2])[0])
        k = np.ones_like(s)
        if self.s0 is not None:
            k = k * np.clip((s - self.s0) / self.soft / 2 + .5, 0, 1)
        if self.s1 is not None:
            k = k * np.clip((self.s1 - s) / self.soft / 2 + .5, 0, 1)
        out[..., 3] = (out[..., 3] * k).astype(np.uint8)
        return out


def seam(c):
    """A strap's folded rim: a darker line along both long sides."""
    for x in range(c.w):
        c.darker(x, 0, .22)
        c.darker(x, c.h - 1, .3)


def stitched(c):
    """Light stitches across a leather band."""
    for x in range(1, c.w - 1, 2):
        y = c.h // 2
        c.dot(x, y, 'D8C49A')


# ---- scythe

def horn(g, pts, wide, thick, M=DARK_STEEL):
    """A bent spike: each piece narrower, its first ones with a raised ridge along the middle."""
    for i, (p, q) in enumerate(zip(pts, pts[1:])):
        h, z, last = wide[i], thick[i], i == len(pts) - 2
        slab(g, p, q, -h, h, z, M.but(tone=.40 + .04 * i), over=(.24, .2 if not last else 0))
        if i < len(pts) - 3:
            slab(g, p, q, -h * .5, h * .35, z + .09, M.but(tone=.62), over=(.06, .1))


OLD_BRASS = BRASS.but(tone=.4)
EBONY = Mat(['0B0807', '15100D', '201813', '2D221A', '3C2E24', '4F3D30', '665141'], 'wood', rough=.26, edge=.2, shade=.5, tone=.46, along='y')


class Crescent:
    """A blade between two outlines that run from its heel to its point, each measured 0..1."""

    def __init__(self, edge, back):
        self.edge, self.back = Line.through(edge), Line.through(back)

    def spot(self, t, v):
        return (1 - v) * self.edge.at(t * self.edge.long) + v * self.back.at(t * self.back.long)

    def line(self, v, t0=0.0, t1=1.0, n=160):
        return Line([self.spot(t, v) for t in np.linspace(t0, t1, n)])

    def wide(self, t):
        return float(np.hypot(*(self.spot(t, 1) - self.spot(t, 0))))


class Wrap:
    """Strokes wound round a rod: points are (the way round, along), both in units."""

    def __init__(self, line, r, strokes):
        self.line, self.r, self.round = line, r, 2 * math.pi * r
        self.strokes = Strokes([([(x + k * self.round, y) for x, y in p], a, b) for p, a, b in strokes for k in (-1, 0, 1)])

    def where(self, c):
        def make():
            s, u = self.line.near(c.world[..., :2])
            return np.stack([np.arctan2(c.world[..., 2], u) * self.r, s], -1)
        return kept(c, 'round', make)

    def far(self, c, extra=0.0):
        return self.strokes.far(self.where(c), extra)


def creeper(part, line, r, vine, half, mat):
    """A vine that winds round a rod of eight sides (round_rod): strips from one corner to the next, so that each lies flat on a side.
    vine: [(angle about the rod, how far along)]; half: half its width at its start and at its end."""
    def side(a):
        return int(np.searchsorted((-150, -120, -60, -30, 30, 60, 120, 150), (math.degrees(a) + 180) % 360 - 180)) % 8

    def spot(a, v):
        x, z = abs(math.cos(a)), abs(math.sin(a))
        far = r * min(1 / max(x, 1e-6), 1 / max(z, 1e-6), 1.58 / (x + z))
        p = line.at(v) + line.right(v) * math.cos(a) * far
        return np.array([p[0], p[1], math.sin(a) * far])
    cuts = [0] + [i for i in range(1, len(vine)) if side(vine[i][0]) != side(vine[i - 1][0])] + [len(vine) - 1]
    for i, j in zip(cuts, cuts[1:]):
        (a, v), (b, u) = vine[i], vine[j]
        m = math.radians(180 + 45 * side((a + b) / 2))
        w = line.right((u + v) / 2)
        strip(part, spot(a, v), spot(b, u), (w[0] * math.cos(m), w[1] * math.cos(m), math.sin(m)), half[0] + (half[1] - half[0]) * (i + j) / 2 / len(vine), mat)


def leather_spiral(part, line, s0, s1, r, turns, tail=True, dark=0.0, tilt=(-13, 15)):
    """One strap wound up a rod, each turn over the last, its ends under stitched bands."""
    step = (s1 - s0 - .5) / turns
    n = max(1, round((s1 - s0) / 3))
    for i in range(n):                                                            # dark leather beneath
        a, b = s0 + (s1 - s0) * i / n, s0 + (s1 - s0) * (i + 1) / n
        band(part, line.at((a + b) / 2), line.lean((a + b) / 2), (r * 1.08, r * 1.07 - .015 * (i % 2)), (a - b) / 2 - .03, (b - a) / 2 + .03, LEATHER.but(tone=.24), skip=('up', 'down'))
    for i in range(turns):
        s = s0 + .25 + step * (i + .5)
        at, l = line.at(s), line.lean(s)
        k = 1.2 + .03 * math.sin(i * 2.4)
        band(part, at, l, (r * k, r * k - .03), -step * .40, step * .36, LEATHER.but(tone=.5 - dark + .04 * math.sin(i * 1.7), along='x'), tilt=tilt).draw(('north', 'south', 'east', 'west'), seam)
    for j, s in enumerate((s0 + .22, s1 - .22)):
        at, l = line.at(s), line.lean(s)
        band(part, at, l, (r * 1.27, r * 1.25), -.27, .27, LEATHER.but(tone=.36)).draw(('north', 'south', 'east', 'west'), stitched)
    if tail:                                                                      # the strap's loose end
        at = line.at(s0 + .25)
        slab(part, (at[0] + r * 1.2, at[1] + .05), (at[0] + r * 1.75, at[1] - 1.1), -.09, .09, .26, LEATHER.but(tone=.46), over=(.05, .05))
        slab(part, (at[0] + r * 1.75, at[1] - 1.1), (at[0] + r * 1.6, at[1] - 2.3), -.085, .085, .25, LEATHER.but(tone=.5), over=(.05, .0))


class Scythe:
    R = .64                                                                       # half the shaft's width

    def __init__(self):
        self.w = Held('spirit_scythe', (1.6, -7.8, -6.2, .95), density=3, hand_scale=.88)
        self.w.asleep.density = self.w.awake.density = 4
        self.shaft = Line.through([(1.5, -14.6), (1.55, -10.5), (.75, -5), (0, 0), (-.35, 4), (-1.15, 9), (-1.0, 13.5), (-.1, 17.4), (.35, 20.6)])
        self.zero = float(self.shaft.near(np.array([[0.0, 0.0]]))[0][0])           # the fist, along the shaft
        self.blade = Crescent([(-.4, 16.1), (-4.6, 17.6), (-9.0, 17.2), (-13.2, 14.8), (-16.8, 10.7), (-19.6, 5.2)],
                              [(-.4, 20.0), (-3.7, 22.5), (-8.2, 23.0), (-13.0, 20.8), (-17.0, 15.4), (-19.7, 5.0)])
        self.cuts = np.linspace(0, .945, 13) ** .98
        self.veins()
        self.head()
        self.joint()
        self.staff()
        self.grips()
        self.asleep()
        self.awake()

    def half(self, t):
        return .46 - .28 * t

    def veins(self):
        b = self.blade
        sway = lambda t: .60 - .13 * t * t + .03 * math.sin(t * 9)                    # it stays clear of the rib along the back
        self.main = Line([b.spot(t, sway(t)) for t in np.linspace(0, .95, 120)])
        self.nerve = Strokes([(self.main.p, .32, .13)])                              # for the channel in the steel. The light itself is strips, see 'stream'
        # its branches are strips (see 'ribs'), like the ribs of a wing: long ones down to the edge, short ones up. [(where on the blade it starts, its points, half widths)]
        self.branches = []
        for i, t in enumerate((.12, .22, .32, .42, .52, .62, .73)):
            v0, k = sway(t), 1 - .35 * i / 6
            self.branches.append((t, [b.spot(t + .085 * q ** 1.5, v0 - (v0 - .35) * q) for q in (0, .55, 1)], (.19 * k, .11 * k)))
            if i < 5:
                t += .055
                end = min(.79, .97 - min(.95 / b.wide(t + .055), .36))                # it stops short of the rib
                self.branches.append((t, [b.spot(t + .055 * q, sway(t) + (end - sway(t)) * q) for q in (0, 1)], (.11 * k,)))
        # two roots that creep down the shaft from the jewel and cross
        r, top, z = self.R, self.shaft.long - 3.2, self.zero
        q = 2 * math.pi * r / 4
        roots, self.vines = [], []
        for k, low in ((1, z + 5.0), (-1, z + 6.6)):
            at = lambda v: k * (q + .95 * q * math.sin((top - v) * .62))
            ys = np.linspace(top, low, 120)
            roots.append(([(at(v), v) for v in ys], .17, .12))
            self.vines.append([(at(v) / r, v) for v in ys])
        self.roots = Wrap(self.shaft, r, roots)

    def head(self):
        g, b = self.w.body.part('blade'), self.blade
        E, B = b.edge, b.back

        def steel(c, tone):
            q = c.world[..., :2]
            (s, u), (_, ub) = E.near(q), B.near(q)
            noise = tone - STEEL.tone
            v = np.abs(u) / np.maximum(np.abs(u) + np.abs(ub), 1e-6)
            fold = np.abs(np.sin(v * 16 + .8 * np.sin(s * .55)))                        # faint layers of folded steel
            t = np.where(v > .31, .50 + .06 * (fold > .9), .66) + noise * .45
            t = np.where((v <= .31) & (np.sin(s * 3.1 + u * 2.0) > .94), t - .09, t)                            # marks of the whetstone
            t = np.where(u < .34, .97, t)
            if c.face in FLAT:
                deep = self.nerve.far(q, .22)
                t = np.where((deep > 0) & (v > .29), np.minimum(t, .16), t)
            return t
        M = Art(STEEL, steel, edge=.05)

        def rib(c, tone):
            s, u = B.near(c.world[..., :2])
            t = tone + np.where(np.abs(u) < .34, .2, 0)
            return np.where((s % 1.5 < .36) & (np.abs(u) > .3), t - .22, t) if c.face in FLAT else t + .12
        D = Art(DARK_STEEL, rib, edge=.12)
        ridge = b.line(.31)
        for i, (a, e) in enumerate(zip(self.cuts, self.cuts[1:])):
            m = (a + e) / 2
            w, z = b.wide(m), self.half(m)
            slab(g, B.at(a * B.long), B.at(e * B.long), -min(.95, w * .36), 0, z + .13 - .06 * m, D, skip=('up', 'down'))
            p, q = ridge.at(a * ridge.long), ridge.at(e * ridge.long)
            d = (q - p) / np.hypot(*(q - p)) * .3
            slab(g, p, q, 0, roomy(p - d * bool(i), q + d, 1, B, -1, max(.14, w * .69 - .3), -.1), z, M, only=FLAT, over=(.3 if i else 0, .3))
            wedge(g, E.at(a * E.long), E.at(e * E.long), 0, w * .31 + .12, .045, z - .04, M, over=(.22, .22))
        p, q = b.spot(.93, .5), b.spot(.975, .5)                                        # the needle it ends in
        d = (q - p) / np.hypot(*(q - p))
        for w, z, a, e in ((b.wide(.945) * .5, .17, 0, .9), (b.wide(.97) * .5, .13, .7, 1.7), (.08, .085, 1.5, 2.5)):
            slab(g, p + d * a, p + d * e, -w, w, z, D.but(tone=.72, edge=.2), over=(0, 0))
        # thorns along the back, bent away from the stroke
        r = lambda a: np.array([-math.sin(math.radians(a)), math.cos(math.radians(a))])
        for i, (t, long) in enumerate(((.24, 2.1), (.41, 1.9), (.58, 1.6))):
            p, l = B.at(t * B.long), B.lean(t * B.long)
            p = p - B.right(t * B.long) * .25
            for j, (turn, part, w) in enumerate(((-114, .44, .36), (-132, .36, .22), (-150, .34, .1))):
                q = p + r(l + turn) * long * part
                slab(g, p, q, -w, w * .8, (.3, .2, .1)[j] - .008 * i, D.but(tone=.5) if j else D, over=(.12, .08 if j < 2 else 0))
                p = q
        # a small barb under the heel
        horn(g, [(-1.55, 16.9), (-1.85, 15.8), (-2.5, 15.05), (-3.4, 14.75)], (.42, .28, .12), (.34, .25, .12))

    def at_shaft(self, s):
        """(place, lean) on the shaft, s from the fist."""
        return self.shaft.at(s + self.zero), self.shaft.lean(s + self.zero)

    def joint(self):
        g = self.w.body.part('joint')
        iron, gold = IRON.but(tone=.34), OLD_BRASS
        top = self.shaft.long - self.zero
        # socket the blade is set in and its bands, slimmer toward the top. All of it stays small: the blade is what one should see
        for s0, s1, r, m in ((top - 4.6, top - 1.45, .72, iron), (top - 4.95, top - 4.5, .86, gold), (top - 1.6, top - 1.3, .80, gold)):
            at, l = self.at_shaft((s0 + s1) / 2)
            round_rod(g, at, l, r, (s0 - s1) / 2, (s1 - s0) / 2, m)
        # cheeks that clasp the heel
        at = np.array([-.35, 18.3])
        g.box((at[0] - 1.9, at[1] - 1.25, -.545), (at[0] + .6, at[1] + 1.25, .545), iron, turn=(0, 0, 6))
        g.box((at[0] - 2.25, at[1] - .75, -.485), (at[0] - 1.8, at[1] + .75, .485), iron.but(tone=.44), turn=(0, 0, 6))
        # the setting of the jewel: a diamond frame on both sides
        self.jewel = at
        x, y = at
        g.box((x - .84, y - .84, -.84), (x + .84, y + .84, .84), gold, turn=(0, 0, 45)).draw(FLAT, setting)
        # behind it no more than a spur that weighs against the blade, and the shaft's own point
        horn(g, [(.35, 18.3), (1.25, 18.25), (1.85, 17.8), (2.1, 17.15)], (.34, .24, .12), (.3, .22, .12))
        horn(g, [(.12, 19.0), (.22, 20.2), (.0, 21.3)], (.33, .15), (.33, .15))

    def staff(self):
        g = self.w.body.part('shaft')
        iron, gold = IRON.but(tone=.34), OLD_BRASS
        r = self.R
        n = 11
        cuts = np.linspace(0, self.shaft.long - 4.5, n + 1)

        def grain(c, tone):                                                         # the channels its veins creep in
            deep = self.roots.far(c, .2)
            return np.where(deep > 0, np.minimum(tone, .2), tone)
        wood = Art(EBONY, grain)
        for i, (a, b) in enumerate(zip(cuts, cuts[1:])):
            at, l = self.shaft.at((a + b) / 2), self.shaft.lean((a + b) / 2)
            round_rod(g, at, l, r + .022 * (i % 2), (a - b) / 2 - .05, (b - a) / 2 + .05, wood, skip=('up', 'down'))
        for s, h, k in ((-4.75, .36, 1.42), (4.75, .36, 1.42)):
            at, l = self.at_shaft(s)
            round_rod(g, at, l, r * k, -h, h, iron)
            round_rod(g, at, l, r * k + .09, -.11, .11, gold)
        # foot
        low = -self.zero
        for s0, s1, k, m in ((.0, 2.1, 1.3, iron), (1.9, 2.25, 1.5, gold), (.35, .62, 1.45, gold)):
            at, l = self.at_shaft(low + (s0 + s1) / 2)
            round_rod(g, at, l, r * k, (s0 - s1) / 2, (s1 - s0) / 2, m)
        at, l = self.at_shaft(low)
        for h0, h1, w in ((-.75, .1, .66), (-1.45, -.7, .4), (-2.0, -1.4, .2)):
            band(g, at, l, (w, w), h0, h1, DARK_STEEL.but(tone=.5), spin=45)
        # the second grip: a peg held by a clamp
        at, l = self.at_shaft(9.0)
        round_rod(g, at, l, r * 1.35, -.62, .62, iron)
        self.peg = Line([(at[0] + .4, at[1] - .05), (at[0] + 1.3, at[1] + .08), (at[0] + 3.5, at[1] + .7)])
        p, pl = self.peg.at(.95), self.peg.lean(.95)
        band(g, p, pl, (.56, .56), -.42, .18, gold.but(tone=.45))
        for i, (a, b) in enumerate(((.5, 3.2),)):
            band(g, self.peg.at((a + b) / 2), self.peg.lean(2.5), (.34, .34), (a - b) / 2, (b - a) / 2, EBONY)
        p = self.peg.at(3.2)
        band(g, p, self.peg.lean(2.5), (.58, .58), -.2, .24, iron)
        band(g, p, self.peg.lean(2.5), (.36, .36), .2, .45, gold, spin=45)

    def grips(self):
        L, z, r = self.shaft, self.zero, self.R
        s0, s1 = z - 4.42, z + 4.42
        p = self.w.hilts['leather'].part('grip')
        leather_spiral(p, L, s0, s1, r, 9)
        leather_spiral(p, self.peg, 1.15, 3.05, .38, 2, tail=False, tilt=(0, 12))
        p = self.w.hilts['bone'].part('grip')
        bone_grip(p, L, s0, s1, r * 1.16, r * 1.3, 7, spur=.5)
        bone_grip(p, self.peg, 1.1, 3.05, .45, .5, 2, spur=0)
        p = self.w.hilts['blaze'].part('grip')
        blaze_grip(p, L, s0, s1, r * 1.35, r * 1.35, 4, rods=((-.8, 0), (.8, 0), (0, -.8), (0, .8)), thick=.30, specks=4, core=False, claws=False, turned=False)
        blaze_grip(p, self.peg, 1.1, 3.05, .46, .46, 2, rods=((0, 0),), thick=.42, specks=1, core=False)

    # ---- the vein

    def stream(self, part, mat, w0, w1, out):
        """The vein itself: strips along its line, through the blade, so that it has no stair steps."""
        for a, e in zip(self.cuts, self.cuts[1:]):
            m = (a + e) / 2
            w = w0 + (w1 - w0) * m
            slab(part, self.main.at(a / .95 * self.main.long), self.main.at(e / .95 * self.main.long), -w, w, self.half(a) + .018 + out, mat, only=FLAT, over=(.05, .05)).ghost = True

    def ribs(self, part, mat):
        for i, (t, pts, half) in enumerate(self.branches):
            for j, (p, q) in enumerate(zip(pts, pts[1:])):
                slab(part, p, q, -half[j], half[j], self.half(t) + .086 + .011 * j, mat, over=(.05, .03), only=FLAT).ghost = True

    def creep(self, part, mat):
        for vine in self.vines:
            creeper(part, self.shaft, self.R + .05, [p for p in vine if p[1] < self.shaft.long - 4.5], (.17, .08), mat)

    def gem(self, part, mat, heart=None):
        x, y = self.jewel
        part.box((x - .58, y - .58, -.95), (x + .58, y + .58, .95), mat, turn=(0, 0, 45), only=FLAT + ('east', 'west', 'up', 'down'))
        if heart:
            part.box((x - .31, y - .31, -1.03), (x + .31, y + .31, 1.03), heart, turn=(0, 0, 45))

    def asleep(self):
        p = self.w.asleep.part('vein')
        self.stream(p, DULL, .30, .12, .02)
        self.ribs(p, DULL)
        self.creep(p, DULL)
        self.gem(p, Art(VEIN_ASLEEP, cut_gem, ramp=['404040', '5A5A5A', '747474', '909090', 'B0B0B0', 'D4D4D4']))

    def awake(self):
        g = self.w.awake
        mid = self.blade.line(.6)

        def far(c):                                                                  # along the blade from the jewel
            return kept(c, 's', lambda: mid.near(c.world[..., :2])[0])

        solid = lambda c: np.ones((c.h, c.w))

        def vein(c, phase):
            s = far(c)
            return pulse(s, phase, 11) * .8 + .2 * drift(s, s * 0, phase, 1.5, 3), solid(c)
        def root(c, phase):
            s = kept(c, 's', lambda: self.shaft.long - self.shaft.near(c.world[..., :2])[0])
            return pulse(s, phase, 11), solid(c)

        def jewel(c, phase):
            return np.clip(cut_gem(c, np.full((c.h, c.w), .5)) + .25 * math.sin(phase * 2 * math.pi), 0, 1), np.ones((c.h, c.w))
        v = g.part('vein')
        self.stream(v, Spirit(vein, VEIN, low=.5), .30, .12, .02)
        self.ribs(v, Spirit(vein, VEIN, low=.55))
        self.stream(v, Spirit(lambda c, phase: (.5 + .5 * pulse(far(c), phase, 11), solid(c)), CORE, low=.6), .13, .05, .105)
        self.creep(v, Spirit(root, VEIN, low=.45))
        self.gem(v, Spirit(jewel, VEIN, low=.5), Spirit(lambda c, p: (.8 + .2 * math.sin(p * 2 * math.pi) + np.zeros((c.h, c.w)), np.ones((c.h, c.w))), CORE, low=.5))
        self.flames(g.part('spirit'))

    def flames(self, part):
        """Fire of the spirit on the back, blown away from the stroke, and a second point and edge of light inside the curve."""
        b, B = self.blade, self.blade.back
        for i, t in enumerate((.19, .29, .39, .49, .59, .69, .78, .87)):
            size = (2.9, 3.6, 3.9, 3.8, 3.5, 3.0, 2.5, 2.0)[i]
            p, l = B.at(t * B.long), B.lean(t * B.long)
            a = math.radians(l - 104 + 5 * math.sin(i * 2.2))
            d = np.array([-math.sin(a), math.cos(a)])
            mat = Spirit(flame(i, size), VEIN, low=.35)
            slab(part, p - d * .5, p + d * size, -size * .24, size * .52, .05 + .03 * (i % 3), mat, over=(0, 0), only=FLAT).ghost = True
        rim = Line([b.spot(t, 0) + b.edge.right(t * b.edge.long) * -(.05 + .95 * math.sin(math.pi * min(1, t * .9 + .04)) ** .8) for t in np.linspace(.04, 1, 160)])

        def light(c, phase):
            s, u = kept(c, 'rim', lambda: rim.near(c.world[..., :2]))
            run = pulse(s, phase, 11)
            return .3 + .5 * run, np.where((u < .13) | (s > rim.long) | (kept(c, 'edge', lambda: b.edge.near(c.world[..., :2])[1]) > .1), 0, (.22 + .2 * run + .4 * np.clip(.6 - u, 0, 1)) * np.clip(s / 2, 0, 1))
        veil(part, rim, rim.bends(0, rim.long, 6, 6.0), -.05, lambda s: 1.5, Spirit(light, VEIN, low=.4))
        bright = Spirit(lambda c, p: (.5 + .5 * pulse(kept(c, 'rim', lambda: rim.near(c.world[..., :2]))[0], p, 11), np.ones((c.h, c.w))), VEIN, low=.5)
        cuts = np.linspace(.3, rim.long, 12)
        for i, (a, e) in enumerate(zip(cuts, cuts[1:])):
            slab(part, rim.at(a), rim.at(e), 0, .14 + .12 * math.sin(math.pi * (i + 1) / 13), .07 + .024 * (i % 2), bright, over=(.03, .03), skip=('up', 'down')).ghost = True


# ---- spear

LACQUER = Mat(['170807', '260D0B', '381511', '4C1E17', '61291F', '79382A', '96503B'], 'wood', rough=.2, edge=.22, shade=.5, tone=.44, along='y')
HAIR = Mat(['4A4438', '6B6454', '8C8571', 'ACA58F', 'C9C3AE', 'E2DDCB', 'F4F1E4'], 'brushed', rough=.3, edge=.12, shade=.45, tone=.62, along='y')


def around(part, phi, p, q, half, mat, over=(.05, .05), x=0.0, **more):
    """A flat piece that stands round the upright axis at angle phi: p and q are (y, how far out)."""
    (y0, z0), (y1, z1) = p, q
    long = math.hypot(y1 - y0, z1 - z0)
    up = math.degrees(math.atan2(z1 - z0, y1 - y0))
    a = math.radians(phi)
    m = ((y0 + y1) / 2, (z0 + z1) / 2)
    at = (x + math.sin(a) * m[1], m[0], math.cos(a) * m[1])
    return part.box((at[0] - half[0], at[1] - long / 2 - over[0], at[2] - half[1]), (at[0] + half[0], at[1] + long / 2 + over[1], at[2] + half[1]), mat, turn=(up, phi, 0), about=at, **more)


class Spear:
    R = .56
    SLOT = (18.0, 22.0)                                                            # the window in the head

    def __init__(self):
        self.w = Held('spirit_spear', (.4, -5.5, -6, .62), density=3)
        self.w.asleep.density = self.w.awake.density = 4
        self.shaft = Line(np.stack([np.zeros(80), np.linspace(-15.2, 14.6, 80)], 1))
        self.zero = 15.2
        edge = [(-.62, 15.4), (-1.35, 16.5), (-2.05, 18.4), (-2.2, 20.4), (-1.75, 23.3), (-1.05, 26.6), (-.42, 29.2), (0, 30.8)]
        self.leaf = Line.through(edge)
        self.veins()
        self.head()
        self.wings()
        self.staff()
        self.tassel()
        self.grips()
        self.asleep()
        self.awake()

    # the head is the same on both sides of x = 0: everything asks about its left half
    left = staticmethod(lambda c: np.stack([-np.abs(c.world[..., 0]), c.world[..., 1]], -1))

    def thick(self, y):
        return .62 - .36 * max(0, (y - 17) / 14)

    def veins(self):
        """A leaf's: a stem up the ridge, ribs that leave it in turn for both edges."""
        stem = [(0, y) for y in np.linspace(21.8, 29.3, 30)]
        self.nerve, self.heart = Strokes([(stem, .22, .12)]), Strokes([(stem, .125, .1)])
        x = lambda y: abs(float(np.interp(y, self.leaf.p[:, 1], self.leaf.p[:, 0])))
        self.ribs = []                                                             # [(from, to, half its width)], straight pieces on the skin
        for side in (-1, 1):
            round_it = [(.97, 17.9), (.97, 21.3), (.5, 22.55), (.1, 23.1)]                # round the window
            self.ribs += [((side * a, c), (side * b, d), .13) for (a, c), (b, d) in zip(round_it, round_it[1:])]
            for y in (19.4, 22.9, 25.3) if side > 0 else (18.5, 21.1, 24.1, 26.4):
                start, end = .97 if y < 22 else .12, x(y + 1.5) - .36
                self.ribs.append(((side * start, y), (side * end, y + 1.3 + .3 * (y > 22)), .12 - .015 * (y > 25)))
        r, z = self.R, self.zero
        turn = 2 * math.pi * r
        ys = np.linspace(11.5, 4.2, 60)                                              # a thin shoot winds down the shaft
        at = lambda y: .3 * turn + (11.5 - y) * .46
        self.vine = [(at(y) / r, y + z) for y in ys]
        self.roots = Wrap(self.shaft, r, [([(at(y), y + z) for y in ys], .1, .06)])

    def surface(self, x, y):
        """(how high, its slope as (x, y)) the skin of the head's front is here."""
        best = (-1, None)
        for a, e in zip(self.cuts, self.cuts[1:]):
            p, q = self.leaf.at(a), self.leaf.at(e)
            d = (q - p) / np.hypot(*(q - p))
            at = np.array([-abs(x), y]) - p
            if -.1 <= at @ d <= np.hypot(*(q - p)) + .1:
                wide = -(p[0] + q[0]) / 2 / max(.3, d[1])
                slope = (self.thick((p[1] + q[1]) / 2) - .05) / wide
                high = .05 + slope * (at[0] * d[1] - at[1] * d[0])
                if high > best[0]:
                    best = (high, slope * np.array([d[1] * (1 if x < 0 else -1), -d[0]]))
        return best

    def head(self):
        g, E = self.w.body.part('head'), self.leaf

        def steel(c, tone):
            q = self.left(c)
            s, u = E.near(q)
            noise = tone - STEEL.tone
            x = np.abs(q[..., 0])
            v = np.abs(u) / np.maximum(np.abs(u) + x, 1e-6)                                # 0 the edge, 1 the ridge
            t = np.where(np.abs(u) > .66, .49, .70) + noise * .35
            
            t = np.where(np.abs(u) < .3, .96, t)
            return t
        M = Art(STEEL, steel, edge=.05)
        self.cuts = E.bends(0, E.long, 10, 9.0)
        for i, (a, e) in enumerate(zip(self.cuts, self.cuts[1:])):
            p, q = E.at(a), E.at(e)
            y = (p[1] + q[1]) / 2
            x = -(p[0] + q[0]) / 2
            slot = self.SLOT[0] < y < self.SLOT[1]
            z = self.thick(y)
            last = i == len(self.cuts) - 2
            for side in (1, -1):
                f = lambda v: (v[0] * side, v[1])
                wide = (x - (.62 if slot else -.0)) / max(.3, math.cos(math.radians(E.lean((a + e) / 2)))) * (1 if not last else .8)
                zi = .05 + (z - .05) * min(1, (x - .62) / x if slot else 1)
                wedge(g, f(p), f(q), 0, side * max(.08, wide), .05, max(.1, zi), M, over=(.08, .08 if not last else -.42))
        lo, hi = self.SLOT
        for side in (1, -1):                                                         # the window's frame
            g.box((side * .55, lo - .05, -.47), (side * .75, hi + .05, .47), STEEL.but(tone=.6))
        # the ridge: a bar on its edge above and below the window
        for y0, y1, x, z in ((29.95, 30.55, .17, .1), (30.5, 31.0, .08, .06)):                # the very point
            g.box((-x, y0, -z), (x, y1, z), STEEL.but(tone=.9))
        bar = Art(STEEL, lambda c, t: np.where(self.nerve.far(c.world[..., :2], .12) > 0, .2, t + .05))
        for y0, y1, r in ((15.0, lo + .1, .50), (hi - .1, 24.6, .43), (24.5, 27.4, .37), (27.3, 29.05, .28), (28.95, 30.1, .17)):
            g.box((-r, y0, -r), (r, y1, r), bar, turn=(0, 45, 0))

    def wings(self):
        g = self.w.body.part('wings')
        iron, gold = IRON.but(tone=.34), BRASS.but(tone=.46)
        bright = STEEL.but(tone=.5, edge=.34)
        for side in (1, -1):                                                         # two crescents, like a second pair of points
            pts = [(side * x, y) for x, y in ((.6, 14.5), (1.9, 14.25), (3.05, 14.75), (3.95, 15.85), (4.35, 17.3), (4.3, 18.8), (3.95, 20.1))]
            for i, (p, q) in enumerate(zip(pts, pts[1:])):
                h, z = (.62, .56, .47, .36, .24, .11)[i], (.5, .42, .35, .28, .2, .12)[i]
                last = i == 5
                slab(g, p, q, -h, h, z * .55, bright, over=(.16, .14 if not last else 0))
                if i < 5:
                    slab(g, p, q, -h * .5, h * .5, z, bright.but(tone=.64, edge=.15), over=(.1, .12))
            g.box((side * 1.5, 13.6, -.62), (side * 1.86, 15.0, .62), gold, turn=(0, 0, -side * 5))
        for y0, y1, r, m in ((11.1, 15.5, .88, iron), (11.0, 11.55, 1.08, gold), (12.3, 12.6, 1.0, iron.but(tone=.52)), (13.35, 15.15, 1.1, iron), (15.1, 15.5, 1.2, gold)):
            round_rod(g, (0, 0), 0, r, y0, y1, m)
        g.box((-.45, 13.82, -1.2), (.45, 14.72, 1.2), gold, turn=(0, 0, 45)).draw(FLAT, setting)

    def staff(self):
        g = self.w.body.part('shaft')
        iron, gold = IRON.but(tone=.34), BRASS.but(tone=.46)
        r = self.R

        def grain(c, tone):
            return np.where(self.roots.far(c, .18) > 0, np.minimum(tone, .16), tone)
        wood = Art(LACQUER, grain)
        cuts = [-14.4, -8, 0, 4.5, 11.2]
        for i, (a, b) in enumerate(zip(cuts, cuts[1:])):
            round_rod(g, (0, 0), 0, r - .02 * (i % 2), a - .03, b + .03, wood, skip=('up', 'down'))
        for y in (-3.95, 3.95):
            round_rod(g, (0, 0), 0, r * 1.45, y - .25, y + .25, iron)
            round_rod(g, (0, 0), 0, r * 1.45 + .09, y - .1, y + .1, gold)
        for y in (-8.55, -11.45):
            round_rod(g, (0, 0), 0, r * 1.38, y - .2, y + .2, iron)
        # the weight at its foot
        round_rod(g, (0, 0), 0, .82, -14.7, -13.5, iron)
        round_rod(g, (0, 0), 0, .96, -13.75, -13.4, gold)
        D = DARK_STEEL
        round_rod(g, (0, 0), 0, 1.12, -16.0, -14.75, D.but(tone=.5))
        round_rod(g, (0, 0), 0, .9, -16.45, -14.35, D.but(tone=.42))
        for y0, y1, w in ((-17.2, -16.3, .5), (-17.95, -17.1, .3), (-18.5, -17.85, .14)):
            g.box((-w, y0, -w), (w, y1, w), D.but(tone=.5), turn=(0, 45, 0))
        round_rod(g, (0, 0), 0, 1.2, -15.55, -15.2, gold)

    def tassel(self):
        """Horsehair under the head, blown a little to one side."""
        g = self.w.body.part('tassel')
        rng = np.random.default_rng(12)
        for i in range(8):
            phi = 45 * i + 12 + rng.uniform(-9, 9)
            lee = math.sin(math.radians(phi))                                           # +1 on the side the wind blows to
            long = 4.4 + .7 * lee + rng.uniform(-1.3, .7)
            a, b = (10.95, .66), (9.5, 1.12 + .12 * lee + rng.uniform(-.1, .12))
            c = (9.5 - (long - 1.5) * .96, b[1] + .28 * lee + rng.uniform(-.38, .12))
            hair = HAIR.but(tone=.58 + .08 * (i % 3), seed=i)
            w = .27 + .09 * rng.random()
            around(g, phi, b, a, (w, .19 - .012 * (i % 3)), hair, over=(.12, .1), skip=('up',))
            around(g, phi, c, b, (w * .82, .14 - .012 * (i % 3)), hair, over=(0, .1)).draw(('north', 'south', 'east', 'west'), ends)
        round_rod(g, (0, 0), 0, 1.0, 10.55, 11.05, Mat(['3A0E12', '571820', '76252D', '95383D', 'B25553'], 'cloth', rough=.2, edge=.2, shade=.5, tone=.5))

    def grips(self):
        L, z, r = self.shaft, self.zero, self.R
        for name in HILTS:
            p = self.w.hilts[name].part('grip')
            for s0, s1, n in ((z - 3.72, z + 3.72, 8), (z - 11.3, z - 8.7, 3)):
                main = n > 3
                if name == 'leather':
                    leather_spiral(p, L, s0, s1, r, n, tail=main)
                elif name == 'bone':
                    bone_grip(p, L, s0, s1, r * 1.16, r * 1.3, 6 if main else 2, spur=.45 if main else 0)
                else:
                    blaze_grip(p, L, s0, s1, r * 1.38, r * 1.38, 4 if main else 2, rods=((-.8, 0), (.8, 0), (0, -.8), (0, .8)), thick=.28, specks=5 if main else 0, core=False,
                               claws=False, turned=False, pieces=1)

    # ---- the vein

    def skin(self, part, mat, out=.04):
        """The ribs: straight strips on the slanted faces, so that they have no stair steps."""
        for i, (p, q, half) in enumerate(self.ribs):
            _, slope = self.surface((p[0] + q[0]) / 2, (p[1] + q[1]) / 2)
            p, q = np.array(p), np.array(q)
            a, b = self.surface(*p)[0], self.surface(*q)[0]
            out_here = out + .013 * (i % 3) + max(self.surface(*(p + (q - p) * t))[0] - a - (b - a) * t for t in np.linspace(0, 1, 15))      # over every joint on its way
            for side in (1, -1):
                strip(part, (*p, side * (a + out_here)), (*q, side * (b + out_here)), (-slope[0], -slope[1], side), half, mat, over=(.05, .05))

    def stem(self, part, mat, out):
        for y0, y1, r in ((21.95, 24.55, .43), (24.55, 27.35, .37), (27.35, 29.0, .28)):
            part.box((-r - out, y0, -r - out), (r + out, y1, r + out), mat, turn=(0, 45, 0), skip=('up', 'down')).ghost = True

    def creep(self, part, mat):
        creeper(part, self.shaft, self.R + .045, self.vine, (.15, .09), mat)

    def crystal(self, part, mat, heart=None):
        """What hangs in the window of the head."""
        lo, hi = self.SLOT
        m = (lo + hi) / 2
        for h, w, t in ((1.05, .36, 0), (1.6, .24, 0)):
            part.box((-w, m - h, -w), (w, m + h, w), mat, turn=(0, 45, 0))
        if heart:
            part.box((-.13, m - 1.3, -.5), (.13, m + 1.3, .5), heart, only=FLAT)
        part.box((-.3, 14.27 - .3, -1.3), (.3, 14.27 + .3, 1.3), heart or mat, turn=(0, 0, 45))

    def asleep(self):
        p = self.w.asleep.part('vein')
        self.skin(p, DULL)
        self.stem(p, Dull(self.nerve), .02)
        self.creep(p, DULL)
        self.crystal(p, Art(VEIN_ASLEEP, cut_gem, ramp=['404040', '5A5A5A', '747474', '909090', 'B0B0B0', 'D4D4D4']))

    def awake(self):
        g = self.w.awake
        y = lambda c: c.world[..., 1]
        flat = lambda c: np.ones((c.h, c.w))

        def vein(c, phase):
            return pulse(y(c), phase, 9) * .8 + .2 * drift(y(c), y(c) * 0, phase, 1.5, 3), flat(c)

        def heart(c, phase):
            return .5 + .5 * pulse(y(c), phase, 9), np.where(kept(c, 'deep', lambda: self.heart.far(c.world[..., :2])) >= 0, 1.0, 0)
        v = g.part('vein')
        self.skin(v, Spirit(vein, VEIN, low=.5))
        self.stem(v, Spirit(heart, CORE, low=.6), .03)
        self.creep(v, Spirit(lambda c, phase: (pulse(y(c), phase, 9), flat(c)), VEIN, low=.45))
        self.crystal(v, Spirit(lambda c, p: (np.clip(cut_gem(c, flat(c)) + .25 * math.sin(p * 2 * math.pi), 0, 1), flat(c)), VEIN, low=.5),
                     Spirit(lambda c, p: (.75 + .25 * math.sin(p * 2 * math.pi) + 0 * y(c), flat(c)), CORE, low=.5))
        s = g.part('spirit')
        # a second leaf of light round the first, that closes over the point
        out = [(-1.6, 16.9), (-2.45, 18.6), (-2.8, 20.6), (-2.5, 23.4), (-1.85, 26.8), (-1.1, 30.0), (-.45, 32.3), (0, 33.6)]
        self.rim = rim = Line.through(out)
        s.box((-3.0, 16.4, -.012), (3.0, 33.6, .012), Spirit(self.veil, VEIN, low=.35), only=FLAT).ghost = True
        bright = Spirit(lambda c, p: (.5 + .5 * pulse(y(c), p, 9), flat(c)), VEIN, low=.5)
        cuts = rim.bends(.4, rim.long, 8, 8.0)
        for i, (a, e) in enumerate(zip(cuts, cuts[1:])):
            for side in (1, -1):
                f = lambda v: (v[0] * side, v[1])
                w = .1 + .04 * min(i, 7 - i)
                slab(s, f(rim.at(a)), f(rim.at(e)), 0 if side > 0 else -w, w if side > 0 else 0, .07 + .024 * (i % 2), bright, over=(.03, .03 if i < 7 else 0), skip=('up', 'down')).ghost = True
        # splinters that circle the wings
        for i, (phi, low, far, k) in enumerate(((90, 21.3, 4.5, 1.5), (270, 21.3, 4.5, 1.5), (40, 17.3, 3.5, 1.1), (140, 17.9, 3.5, 1.1), (220, 17.3, 3.5, 1.1), (320, 17.9, 3.5, 1.1))):
            glass, heart = Spirit(sliver(i), VEIN, low=.4), Spirit(sliver(i + .5, .8), CORE, low=.6)
            p, q = (low, far), (low + 3.6 * k, far - .5 * k)
            cut = lambda a, b: (tuple(p[j] + (q[j] - p[j]) * a for j in (0, 1)), tuple(p[j] + (q[j] - p[j]) * b for j in (0, 1)))
            around(s, phi, *cut(.0, 1.0), (.085, .085), heart, over=(0, 0)).ghost = True
            around(s, phi, *cut(.14, .76), (.19, .19), glass, over=(0, 0)).ghost = True
            around(s, phi, *cut(.27, .55), (.29, .28), glass, over=(0, 0)).ghost = True

    def veil(self, c, phase):
        x, h = np.abs(c.world[..., 0]), c.world[..., 1]
        q = np.stack([-x, h], -1)
        steel, far = kept(c, 'steel', lambda: self.leaf.near(q)[1]), kept(c, 'far', lambda: self.rim.near(q)[1])
        run = pulse(h, phase, 9)
        flick = drift(h - 0 * x, x, phase, 1.2, 21)
        a = (.16 + .2 * run + .45 * np.clip(.75 - far, 0, 1) * (.5 + flick)) * np.clip((h - 16.6) / 3, 0, 1)
        return .25 + .55 * run, np.where((far < .14) | ((steel > .15) & (h < 30.4)), 0, a)


def sliver(seed, solid=.45):
    """A splinter of light, brighter at its middle, that glints in its turn."""
    def fn(c, phase):
        v = (np.arange(c.h) + .5)[:, None] / c.h + np.zeros((c.h, c.w))
        glint = np.clip(1 - np.abs(((v + phase + seed / 6) % 1) - .5) * 5, 0, 1)
        mid = 1 - np.abs(v - .5) * 1.6
        return np.clip(.25 + .4 * mid + .5 * glint, 0, 1), np.clip(solid + .3 * mid + .3 * glint, 0, .97)
    return fn


def ends(c):
    """Hair that ends unevenly and darker."""
    for x in range(c.w):
        for y in range(c.h - 2, c.h):
            if y >= 0:
                c.darker(x, y, .18 + .12 * ((x + y) % 2))


def setting(c):
    """A jewel's setting: a bright rim round a dark bed."""
    for y in range(c.h):
        for x in range(c.w):
            if 1 <= x < c.w - 1 and 1 <= y < c.h - 1:
                c.dot(x, y, '141317')


def cut_gem(c, tone):
    """A jewel's facets: lighter toward one corner."""
    u, v = np.meshgrid((np.arange(c.w) + .5) / c.w, (np.arange(c.h) + .5) / c.h)
    t = .55 + np.where(u + v < .8, .3, 0) - np.where(u + v > 1.35, .25, 0) + np.where(np.maximum(np.abs(u - .5), np.abs(v - .5)) < .24, .12, 0)
    return t


def flame(seed, size):
    """One tongue: its root at the bottom, its tip at the top, leaning, half clear; it sways and comes round."""
    def fn(c, phase):
        u, v = np.meshgrid((np.arange(c.w) + .5) / c.w, (np.arange(c.h) + .5) / c.h)
        t = 1 - v                                                                    # 0 root, 1 tip
        x = (1 - u if c.face == 'north' else u) * .76 - .24                          # the right way round on both sides, as shares of its length
        ph = phase * 2 * math.pi + seed * 1.9
        bend = .05 + .40 * t ** 2.2 + .035 * t * np.sin(t * 6 - ph)
        half = .20 * (1 - t) ** .8 * (.8 + .3 * np.sin(np.clip(t * 4, 0, math.pi))) + .012
        d = 1 - np.abs(x - bend) / half
        long = .93 + .07 * np.sin(ph)
        fork = np.abs(x - .02 - .05 * np.sin(t * 5 - ph)) / .05 + np.abs(t - .42) / .22      # a hole torn in it low down
        a = np.where((d > 0) & (t < long), .30 + .45 * np.clip(d, 0, 1) + .2 * (1 - t), 0)
        hot = np.clip(.25 + d * .9 - t * .55, 0, 1)
        return .2 + .8 * hot, np.where((a > .12) & (fork > 1), a * np.clip(t * 6 + .2, 0, 1), 0)
    return fn


MAKERS = {'katana': lambda: Katana().w, 'scythe': lambda: Scythe().w, 'spear': lambda: Spear().w}


def main():
    a = argparse.ArgumentParser()
    a.add_argument('--look')
    a.add_argument('--only', nargs='*', default=list(MAKERS))
    a.add_argument('--sequence', type=int, default=6)
    o = a.parse_args()
    for name in o.only:
        w = MAKERS[name]()
        w.paint()
        report(w)
        if o.look:
            w.look(o.look, o.sequence)
        else:
            w.save()


def report(w):
    low, high = w.reach()
    n = {k: len(g.boxes()) for k, g in w.layers().items()}
    print(f'{w.id}: tip {high[1]:.1f}, lowest {low[1]:.1f}, x {low[0]:.1f}..{high[0]:.1f}, z {low[2]:.1f}..{high[2]:.1f}; boxes {n}, '
          f'shown at most {n["body"] + n["awake"] + max(n[h] for h in HILTS)}; textures { {k: g.image.size for k, g in w.layers().items()} }, fit {w.fit()}')
    for k, g in w.layers().items():
        c = g.clashes()
        if c:
            print(f'  {k}: {len(c)} clashes', c[:4])


if __name__ == '__main__':
    main()
