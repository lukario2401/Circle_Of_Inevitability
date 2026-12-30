"""Builds a piece of 3D gear (a gun, a bag, anything held or worn) out of boxes and paints it by itself: every face gets
its own spot in one texture, and the light in the corners, the worn edges and the grain of the material are worked out
from the shape. One shape then gives both files the game needs:

    gear.save_item(...)     models/item/<id>.json     what is seen in the inventory, on the ground and in item frames
    gear.save_mesh(...)     gear/<id>.mesh.json       the same shape in moving parts, drawn in the hand or on the body
                                                      (client/gear/GearMesh)

    g = Gear('revolver_1', density=2)
    body = g.part('body')
    body.box((-1, 0, -4), (1, 2, 4), STEEL)                          # units: 16 to a block; x right, y up, front is -z
    body.box((-1, 0, 4), (1, 6, 6), WOOD, turn=(20, 0, 0), about=(0, 0, 4))
    drum = g.part('drum', pivot=(0, -1, 0))                           # moves on its own in the hand
    drum.prism('z', (0, -1), 1.9, -2, 2, STEEL, sides=12)
    g.paint()
    g.picture('/tmp/look.png')

A material (Mat) is a row of colours from dark to light and how its surface looks (brushed, wood, leather, cloth, cast).
Pictures on a face: box(...).draw('east', fn), where fn(canvas) may set canvas.px[y, x] = (r, g, b, a) after the paint.
"""
import json
import math
import os
import zlib

import numpy as np
from PIL import Image

NS = 'circle_of_inevitability'
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '../../..'))
ASSETS = os.path.join(ROOT, 'src/main/resources/assets', NS)
FACES = ('north', 'south', 'west', 'east', 'up', 'down')
NORMAL = {'north': (0, 0, -1), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0), 'up': (0, 1, 0), 'down': (0, -1, 0)}


def rgb(c):
    if isinstance(c, str):
        c = c.lstrip('#')
        c = tuple(int(c[i:i + 2], 16) for i in range(0, len(c), 2))
    return tuple(c) if len(c) == 4 else (*c, 255)


def mix(a, b, t):
    a, b = rgb(a), rgb(b)
    return tuple(int(round(x + (y - x) * t)) for x, y in zip(a, b))


def turned(x, y, z):
    """The turn the game gives a model element with rotation {x, y, z}: about x first, then y, then z (degrees)."""
    a, b, c = (math.radians(v) for v in (x, y, z))
    rx = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]])
    ry = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]])
    rz = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]])
    return rz @ ry @ rx


# ---- grain

def _hash(ix, iy, iz, seed):
    n = (ix.astype(np.int64) * 374761393 + iy.astype(np.int64) * 668265263 + iz.astype(np.int64) * 2147483647 + seed * 974711) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    n = ((n ^ (n >> 16)) * 2246822519) & 0xFFFFFFFF
    return ((n ^ (n >> 13)) & 0xFFFF) / 65535.0


def speckle(p, cell, seed):
    """One random value 0..1 for each cell of 'cell' (a size, or one for each axis)."""
    q = np.floor(p / np.array(cell, float) + 1e-4)
    return _hash(q[..., 0], q[..., 1], q[..., 2], seed)


def clouds(p, cell, seed):
    """The same, smooth between the cells."""
    q = p / np.array(cell, float)
    f = np.floor(q)
    t = q - f
    t = t * t * (3 - 2 * t)
    out = 0
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                w = (t[..., 0] if dx else 1 - t[..., 0]) * (t[..., 1] if dy else 1 - t[..., 1]) * (t[..., 2] if dz else 1 - t[..., 2])
                out = out + w * _hash(f[..., 0] + dx, f[..., 1] + dy, f[..., 2] + dz, seed)
    return out


class Mat:
    """A material. 'ramp': colours from dark to light. 'grain': none, brushed, cast, wood, leather, cloth. 'rough': how strong the grain is,
    'edge': how much lighter a worn edge gets, 'shade': how dark corners get, 'tone': where on the ramp a plain face is (0..1),
    'along': the axis the grain runs along (x, y or z). glow: drawn at full brightness (0..15 in the item model)."""

    def __init__(self, ramp, grain='cast', rough=.12, edge=.22, shade=.55, tone=.5, along='z', glow=0, seed=1, alpha=255):
        self.ramp = [rgb(c)[:3] for c in ramp]
        self.grain, self.rough, self.edge, self.shade, self.tone = grain, rough, edge, shade, tone
        self.along, self.glow, self.seed, self.alpha = along, glow, seed, alpha

    def but(self, **changes):
        m = Mat.__new__(Mat)
        m.__dict__.update(self.__dict__)
        for k, v in changes.items():
            setattr(m, k, [rgb(c)[:3] for c in v] if k == 'ramp' else v)
        return m

    def tones(self, c):
        p, d = c.local, 1 / c.density
        long = {'x': (6, d, d), 'y': (d, 6, d), 'z': (d, d, 6)}[self.along]
        if self.grain == 'none':
            n = 0
        elif self.grain == 'brushed':
            n = (speckle(p, long, self.seed) - .5) * .8 + (speckle(p, (d, d, d), self.seed + 7) - .5) * .5
        elif self.grain == 'wood':
            wave = np.sin((p @ np.array([1.1, .9, 1.3]) + clouds(p, 3, self.seed + 3) * 5) * 2.2)
            n = (speckle(p, long, self.seed) - .5) * 1.1 + wave * .35 + (speckle(p, (d, d, d), self.seed + 7) - .5) * .25
        elif self.grain == 'leather':
            n = (clouds(p, 2.2, self.seed) - .5) * 1.5 + (speckle(p, (d, d, d), self.seed + 5) - .5) * .5
            n = n + (speckle(p, (d * 3, d, d * 3), self.seed + 9) > .955) * .8
        elif self.grain == 'cloth':
            q = np.floor(p * c.density + 1e-4).sum(-1)
            n = ((q % 2) - .5) * .7 + (clouds(p, 2.5, self.seed) - .5) * .9
        else:
            n = (clouds(p, 1.6, self.seed) - .5) * .9 + (speckle(p, (d, d, d), self.seed + 5) - .5) * .6
        return self.tone + n * self.rough + c.edge * self.edge - (1 - c.light) * self.shade

    def paint(self, c):
        t = np.clip(self.tones(c), 0, .9999)
        ramp = np.array(self.ramp)
        out = np.empty((c.h, c.w, 4), np.uint8)
        out[..., :3] = ramp[(t * len(ramp)).astype(int)]
        out[..., 3] = self.alpha
        return out


class Canvas:
    """A face while it is painted: px[y, x] is a pixel (top left first), local/world the place of each on the gear, light 0..1 (dark in corners),
    edge 0..1 (1 on an open edge), w x h pixels."""

    def __init__(self, box, face, w, h, density):
        self.box, self.face, self.w, self.h, self.density = box, face, w, h, density
        self.px = None

    def dot(self, x, y, colour):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.px[int(y), int(x)] = rgb(colour)

    def rows(self, rows, key, x=0, y=0, mirror=False):
        """A small picture: one letter a pixel, 'key' says each letter's colour (a space, or one not in key: left alone)."""
        for j, row in enumerate(rows):
            for i, ch in enumerate(row[::-1] if mirror else row):
                if ch in key:
                    self.dot(x + i, y + j, key[ch])

    def darker(self, x, y, by=.35):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.px[int(y), int(x), :3] = (self.px[int(y), int(x), :3] * (1 - by)).astype(np.uint8)


class Box:
    def __init__(self, part, frm, to, mat, turn=None, about=None, skip=(), faces=None, only=None):
        self.part = part
        self.frm = np.minimum(np.array(frm, float), np.array(to, float))
        self.to = np.maximum(np.array(frm, float), np.array(to, float))
        self.mats = {f: (faces or {}).get(f, mat) for f in FACES if f not in skip and (only is None or f in only)}
        self.turn = tuple(turn) if turn and any(turn) else None
        self.about = np.array(about if about is not None else (self.frm + self.to) / 2, float)
        self.R = turned(*self.turn) if self.turn else np.eye(3)
        self.drawn = {}
        self.spots = {}
        self.ghost = False                      # True: it throws no shade and hides nothing (a see-through skin, flames)
        for f in list(self.mats):
            if min(self.span(f)) <= 1e-6:
                del self.mats[f]

    def draw(self, face, fn):
        for f in (FACES if face == 'all' else (face,) if isinstance(face, str) else face):
            self.drawn.setdefault(f, []).append(fn)
        return self

    def world(self, p):
        return (p - self.about) @ self.R.T + self.about

    def span(self, face):
        s = self.to - self.frm
        return {'north': (s[0], s[1]), 'south': (s[0], s[1]), 'west': (s[2], s[1]), 'east': (s[2], s[1]), 'up': (s[0], s[2]), 'down': (s[0], s[2])}[face]

    def point(self, face, u, v, out=0.0):
        """Where a spot of the face (0..1 from its top left, as the game lays the texture on) is, before the turn."""
        a, b = self.frm, self.to
        u, v = np.asarray(u, float), np.asarray(v, float)
        o = np.empty(u.shape + (3,))
        if face in ('north', 'south'):
            o[..., 0] = b[0] - (b[0] - a[0]) * u if face == 'north' else a[0] + (b[0] - a[0]) * u
            o[..., 1] = b[1] - (b[1] - a[1]) * v
            o[..., 2] = a[2] - out if face == 'north' else b[2] + out
        elif face in ('west', 'east'):
            o[..., 2] = a[2] + (b[2] - a[2]) * u if face == 'west' else b[2] - (b[2] - a[2]) * u
            o[..., 1] = b[1] - (b[1] - a[1]) * v
            o[..., 0] = a[0] - out if face == 'west' else b[0] + out
        else:
            o[..., 0] = a[0] + (b[0] - a[0]) * u
            o[..., 2] = a[2] + (b[2] - a[2]) * v if face == 'up' else b[2] - (b[2] - a[2]) * v
            o[..., 1] = b[1] + out if face == 'up' else a[1] - out
        return o

    def corners(self, face):
        """Its four corners: top left, top right, bottom right, bottom left of the texture."""
        return self.world(self.point(face, [0, 1, 1, 0], [0, 0, 1, 1]))

    def normal(self, face):
        return self.R @ np.array(NORMAL[face], float)

    def holds(self, p, slack=1e-4):
        """Which of these points are inside."""
        q = (p - self.about) @ self.R + self.about
        return np.all((q > self.frm + slack) & (q < self.to - slack), axis=-1)


class Part:
    def __init__(self, gear, name, pivot, parent, item):
        self.gear, self.name, self.pivot, self.parent, self.item = gear, name, np.array(pivot, float), parent, item
        self.boxes = []

    def box(self, frm, to, mat, turn=None, about=None, skip=(), faces=None, only=None):
        b = Box(self, frm, to, mat, turn, about, skip, faces, only)
        self.boxes.append(b)
        return b

    def pair(self, frm, to, mat, turn=None, about=None, **more):
        """A box and its mirror image on the other side (x to -x)."""
        first = self.box(frm, to, mat, turn, about, **more)
        flip = lambda p: (-p[0], p[1], p[2])
        t = (turn[0], -turn[1], -turn[2]) if turn else None
        a, b = flip(frm), flip(to)
        about = first.about if about is None else about
        swap = {'west': 'east', 'east': 'west'}
        more = dict(more)
        if 'faces' in more and more['faces']:
            more['faces'] = {swap.get(k, k): v for k, v in more['faces'].items()}
        for k in ('skip', 'only'):
            if more.get(k):
                more[k] = tuple(swap.get(f, f) for f in more[k])
        return first, self.box(a, b, mat, t, flip(about), **more)

    def prism(self, axis, at, apothem, lo, hi, mat, sides=8, first=0.0, cap=None, caps=(True, True), keep=None, art=None):
        """A many-sided rod along 'axis' (x, y or z), its middle at the two other coordinates 'at' (in the order x, y, z), from lo to hi. 'apothem': from the
        middle to the flat of a side. 'mat' may be a function of the side's number. 'cap': the material of the ends, 'art': a picture on them (fn(canvas))."""
        half = apothem * math.tan(math.pi / sides)
        lows, highs = {'z': ('north', 'south'), 'y': ('down', 'up'), 'x': ('west', 'east')}[axis]
        end = cap or (mat(0) if callable(mat) else mat)
        ends = [f for f, on in ((lows, caps[0]), (highs, caps[1])) if on]
        boxes = []
        for i in range(sides // 2):
            a = first + 360.0 * i / sides
            mats = [mat(j) if callable(mat) else mat for j in (i, i + sides // 2)]
            if keep and not (keep(i) or keep(i + sides // 2)):
                continue
            if axis == 'z':
                frm, to = (at[0] - apothem, at[1] - half, lo), (at[0] + apothem, at[1] + half, hi)
                turn, about, one, two = (0, 0, a), (at[0], at[1], 0), 'east', 'west'
            elif axis == 'y':
                frm, to = (at[0] - apothem, lo, at[1] - half), (at[0] + apothem, hi, at[1] + half)
                turn, about, one, two = (0, a, 0), (at[0], 0, at[1]), 'east', 'west'
            else:
                frm, to = (lo, at[0] - apothem, at[1] - half), (hi, at[0] + apothem, at[1] + half)
                turn, about, one, two = (a, 0, 0), (0, at[0], at[1]), 'up', 'down'
            faces = {one: mats[0], two: mats[1], lows: end, highs: end}
            boxes.append(self.box(frm, to, mats[0], turn, about, faces=faces,
                                  only=[f for f, k in ((one, i), (two, i + sides // 2)) if not keep or keep(k)] + ends))
        if art:
            for face in ends:
                self.disc(axis, at, apothem * .97, lo - .03 if face == lows else hi + .03, face, end, sides, first).draw(face, art)
        return boxes

    def disc(self, axis, at, apothem, where, face, mat, sides=8, first=0.0):
        """One flat round picture: a square cut to the outline of a rod's end."""
        r = apothem / math.cos(math.pi / sides)
        back = where + (.05 if face in ('north', 'west', 'down') else -.05)
        if axis == 'z':
            e = self.box((at[0] - r, at[1] - r, where), (at[0] + r, at[1] + r, back), mat, only=(face,))
        elif axis == 'y':
            e = self.box((at[0] - r, where, at[1] - r), (at[0] + r, back, at[1] + r), mat, only=(face,))
        else:
            e = self.box((where, at[0] - r, at[1] - r), (back, at[0] + r, at[1] + r), mat, only=(face,))
        e.round = (sides, first, apothem)
        return e

    def strip(self, a, b, thick, wide, mat, x=0.0, over=0.0, **more):
        """A flat bar from a to b (each (y, z), seen from the side), 'thick' in that plane and 'wide' across x."""
        (y0, z0), (y1, z1) = a, b
        long = math.hypot(y1 - y0, z1 - z0) + 2 * over
        mid = ((y0 + y1) / 2, (z0 + z1) / 2)
        turn = -math.degrees(math.atan2(y1 - y0, z1 - z0))
        return self.box((x - wide / 2, mid[0] - thick / 2, mid[1] - long / 2), (x + wide / 2, mid[0] + thick / 2, mid[1] + long / 2), mat,
                        turn=(turn, 0, 0), about=(x, *mid), **more)


class Gear:
    def __init__(self, name, density=2, seed=None):
        self.name, self.density = name, density
        self.seed = seed if seed is not None else zlib.crc32(name.encode()) & 0xFFFF
        self.parts = {}
        self.image = None

    def part(self, name, pivot=(0, 0, 0), parent=None, item=True):
        """A part that moves on its own (or makes the one there is). 'item': also in the inventory model."""
        if name not in self.parts:
            self.parts[name] = Part(self, name, pivot, parent, item)
        return self.parts[name]

    def boxes(self, item_only=False):
        return [b for p in self.parts.values() if p.item or not item_only for b in p.boxes]

    # ---- painting

    def paint(self, rays=40, reach=3.0, size=None):
        """Works out the light, paints every face and packs them into one texture."""
        self.settle()
        rng = np.random.default_rng(self.seed)
        faces, points, normals, spans = [], [], [], []
        for b in self.boxes():
            for f, mat in b.mats.items():
                sw, sh = b.span(f)
                w, h = max(1, round(sw * self.density)), max(1, round(sh * self.density))
                c = Canvas(b, f, w, h, self.density)
                u, v = np.meshgrid((np.arange(w) + .5) / w, (np.arange(h) + .5) / h)
                c.local = b.point(f, u, v)
                c.world = b.world(c.local)
                c.mat = mat
                faces.append(c)
        lights = self._light(faces, rng, rays, reach)
        for c, (light, hidden) in zip(faces, lights):
            c.light, c.hidden = light, hidden
        self._edges(faces)
        shown = []
        for c in faces:
            if c.hidden.all():
                del c.box.mats[c.face]
                continue
            c.px = c.mat.paint(c)
            if hasattr(c.box, 'round'):
                self._cut(c)
            for fn in c.box.drawn.get(c.face, ()):
                fn(c)
            shown.append(c)
        self._pack(shown, size)
        return self

    def settle(self, step=.018):
        """Where two faces lie in one plane (they would flicker in the game), sinks the later one a hair."""
        for _ in range(12):
            found = self.clashes(tolerance=step * .6, raw=True)
            if not found:
                return self
            moved = set()
            for _, _, box, face in found:
                if (id(box), face) in moved:
                    continue
                moved.add((id(box), face))
                axis = {'west': 0, 'east': 0, 'up': 1, 'down': 1, 'north': 2, 'south': 2}[face]
                if face in ('west', 'down', 'north'):
                    box.frm[axis] += step
                else:
                    box.to[axis] -= step
        print(f'  {self.name}: {len(self.clashes(tolerance=step * .6))} faces still share a plane')
        return self

    def _light(self, faces, rng, rays, reach):
        """How open each pixel is to the sky round it (rays into the half space over it), and whether it is buried in another box of its part."""
        d = rng.normal(size=(rays, 3))
        d /= np.linalg.norm(d, axis=1, keepdims=True)
        by_part = {}
        for i, c in enumerate(faces):
            by_part.setdefault(c.box.part.name, []).append(i)
        out = [None] * len(faces)
        for name, ids in by_part.items():
            first = name == next(iter(self.parts))          # what stands still is shaded by all of it, a part that moves away only by itself
            still = [b for b in self.boxes() if (b.part.name == name or first and b.part.item) and not hasattr(b, 'round') and not b.ghost]
            p = np.concatenate([faces[i].world.reshape(-1, 3) for i in ids])
            n = np.concatenate([np.repeat(faces[i].box.normal(faces[i].face)[None], faces[i].w * faces[i].h, 0) for i in ids])
            own = np.concatenate([np.repeat(id(faces[i].box), faces[i].w * faces[i].h) for i in ids])
            start = p + n * .02
            hidden = np.zeros(len(p), bool)
            for b in still:
                if b.part.name == name:
                    hidden |= b.holds(start) & (own != id(b))
            hit = np.zeros((len(p), rays))
            dots = np.abs(n @ d.T)
            side = np.sign(n @ d.T)
            side[side == 0] = 1
            for b in still:
                o = (start - b.about) @ b.R + b.about
                dd = d @ b.R
                with np.errstate(divide='ignore', invalid='ignore'):
                    inv = 1 / np.where(np.abs(dd) < 1e-9, 1e-9, dd)
                    t0 = (b.frm - o)[:, None, :] * inv[None] * side[..., None]
                    t1 = (b.to - o)[:, None, :] * inv[None] * side[..., None]
                near = np.minimum(t0, t1).max(-1)
                far = np.maximum(t0, t1).min(-1)
                on = (far > np.maximum(near, 0)) & (near < reach) & (far > 1e-3)
                hit = np.maximum(hit, np.where(on, 1 - np.clip(near, 0, reach) / reach * .8, 0))
            light = 1 - (hit * dots).sum(1) / dots.sum(1)
            at = 0
            for i in ids:
                m = faces[i].w * faces[i].h
                shape = (faces[i].h, faces[i].w)
                out[i] = (light[at:at + m].reshape(shape), hidden[at:at + m].reshape(shape))
                at += m
        return out

    def _edges(self, faces):
        """1 on pixels at an edge with nothing beyond it (it catches the light and wears first)."""
        for c in faces:
            c.edge = np.zeros((c.h, c.w))
            b, n = c.box, c.box.normal(c.face)
            if hasattr(b, 'round'):
                continue
            others = [o for o in b.part.boxes if o is not b and not hasattr(o, 'round') and not o.ghost]
            sw, sh = b.span(c.face)
            for du, dv in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                along = c.w if du else c.h
                if along < 2:
                    continue
                u, v = np.meshgrid((np.arange(c.w) + .5) / c.w, (np.arange(c.h) + .5) / c.h)
                line = (u == u.min()) if du < 0 else (u == u.max()) if du > 0 else (v == v.min()) if dv < 0 else (v == v.max())
                u2 = np.where(line, (0 - .12 / sw if du < 0 else 1 + .12 / sw) if du else u, u)
                v2 = np.where(line, (0 - .12 / sh if dv < 0 else 1 + .12 / sh) if dv else v, v)
                beyond = b.world(b.point(c.face, u2, v2)) - n * .06
                shut = np.zeros((c.h, c.w), bool)
                for o in others:
                    shut |= o.holds(beyond)
                c.edge = np.maximum(c.edge, (line & ~shut) * 1.0)

    def _cut(self, c):
        """A disc is a square picture: cut it to the outline."""
        sides, first, apothem = c.box.round
        d = c.local - (c.box.frm + c.box.to) / 2
        x, y = {'n': (d[..., 0], d[..., 1]), 's': (d[..., 0], d[..., 1]), 'u': (d[..., 0], -d[..., 2]), 'd': (d[..., 0], -d[..., 2]),
                'w': (d[..., 1], d[..., 2]), 'e': (d[..., 1], d[..., 2])}[c.face[0]]
        far = np.zeros(x.shape)
        for i in range(sides):
            t = math.radians(first + 360 * i / sides)
            far = np.maximum(far, x * math.cos(t) + y * math.sin(t))
        c.px[far > apothem] = 0

    def _pack(self, shown, size):
        """Every face its own rectangle; faces painted alike share one."""
        seen, jobs = {}, []
        for c in shown:
            key = (c.w, c.h, c.px.tobytes())
            if key in seen:
                seen[key].append(c)
            else:
                seen[key] = [c]
                jobs.append(key)
        jobs.sort(key=lambda k: (-k[1], -k[0]))
        area = sum(k[0] * k[1] for k in jobs)
        w = h = 32
        while w * h < area * 1.05 or w < max(k[0] for k in jobs):
            if w <= h:
                w *= 2
            else:
                h *= 2
        if size:
            w, h = size
        while True:
            spots = self._shelves(jobs, w, h)
            if spots:
                break
            if w <= h:
                w *= 2
            else:
                h *= 2
        self.image = Image.new('RGBA', (w, h), (0, 0, 0, 0))
        px = np.array(self.image)
        for key, (x, y) in spots.items():
            for c in seen[key]:
                c.box.spots[c.face] = (x, y, c.w, c.h)
                px[y:y + c.h, x:x + c.w] = c.px
        self.image = Image.fromarray(px)
        self.shown = shown

    @staticmethod
    def _shelves(jobs, w, h):
        sky = [(0, 0, w)]                                     # x, y, width: the free line, lowest spot first
        out = {}
        for key in jobs:
            jw, jh = key[0], key[1]
            best = None
            for i in range(len(sky)):
                x, y, room, j = sky[i][0], 0, 0, i
                while j < len(sky) and room < jw:
                    y = max(y, sky[j][1])
                    room += sky[j][2]
                    j += 1
                if room >= jw and y + jh <= h and (best is None or (y, x) < best[:2]):
                    best = (y, x)
            if best is None:
                return None
            y, x = best
            out[key] = (x, y)
            new = []
            for sx, sy, sw in sky:
                if sx + sw <= x or sx >= x + jw:
                    new.append((sx, sy, sw))
                    continue
                if sx < x:
                    new.append((sx, sy, x - sx))
                if sx + sw > x + jw:
                    new.append((x + jw, sy, sx + sw - x - jw))
            new.append((x, y + jh, jw))
            new.sort()
            sky = []
            for s in new:
                if sky and sky[-1][1] == s[1] and sky[-1][0] + sky[-1][2] == s[0]:
                    sky[-1] = (sky[-1][0], s[1], sky[-1][2] + s[2])
                else:
                    sky.append(s)
        return out

    # ---- files

    def save_texture(self, folder='textures/item/gear', name=None):
        path = os.path.join(ASSETS, folder, (name or self.name) + '.png')
        os.makedirs(os.path.dirname(path), exist_ok=True)
        self.image.save(path, optimize=True)
        return path

    def in_slot(self, tip, yaw, roll=0, size=15.4, offset=(8, 8, 8), up=0.0):
        """The 'gui' entry of a display that fills the inventory slot: turned by yaw, tipped to the viewer, then rolled on the screen (degrees,
        negative: its left side up). 'size': how much of the slot's 16 pixels it takes, 'up': moves it (room for the bar under it)."""
        turn = turned(0, 0, roll) @ turned(tip, 0, 0) @ turned(0, yaw, 0)
        p = (np.concatenate([b.corners(f) for b in self.boxes(item_only=True) for f in b.mats]) + np.array(offset) - 8) @ turn.T
        low, high = p[:, :2].min(0), p[:, :2].max(0)
        scale = size / max(high - low)
        # the same turn as the game's x, y, z (z first)
        y = math.asin(max(-1.0, min(1.0, turn[0, 2])))
        x, z = math.atan2(-turn[1, 2], turn[2, 2]), math.atan2(-turn[0, 1], turn[0, 0])
        middle = (low + high) / 2 * scale
        return {'rotation': [round(math.degrees(v), 2) for v in (x, y, z)], 'translation': [round(float(-middle[0]), 2), round(float(up - middle[1]), 2), 0],
                'scale': [round(float(scale), 3)] * 3}

    def save_item(self, display, offset=(8, 8, 8), scale=1.0, texture=None, light='front', id=None):
        """models/item/<id>.json and items/<id>.json: the gear with every part at rest."""
        w, h = self.image.size
        elements = []
        for b in self.boxes(item_only=True):
            faces = {}
            glow = 0
            for f, mat in b.mats.items():
                x, y, fw, fh = b.spots[f]
                faces[f] = {'uv': [round(v, 4) for v in (x * 16 / w, y * 16 / h, (x + fw) * 16 / w, (y + fh) * 16 / h)], 'texture': '#0'}
                glow = max(glow, mat.glow)
            if not faces:
                continue
            put = lambda p: [round(float(v * scale + o), 4) for v, o in zip(p, offset)]
            e = {'from': put(b.frm), 'to': put(b.to), 'faces': faces}
            if b.turn:
                e['rotation'] = {'x': round(b.turn[0], 4), 'y': round(b.turn[1], 4), 'z': round(b.turn[2], 4), 'origin': put(b.about)}
            if glow:
                e['light_emission'] = glow
            for k in ('from', 'to'):
                if min(e[k]) < -16 or max(e[k]) > 32:
                    raise ValueError(f'{self.name}: a box leaves -16..32: {e["from"]} {e["to"]}')
            elements.append(e)
        ref = f'{NS}:{texture or "item/gear/" + self.name}'
        model = {'credit': 'Circle Of Inevitability, made by tools/model_gen/gear', 'texture_size': [w, h], 'gui_light': light,
                 'textures': {'0': ref, 'particle': ref}, 'display': display, 'elements': elements}
        id = id or self.name
        for path, data in ((f'models/item/{id}.json', model),
                           (f'items/{id}.json', {'model': {'type': 'minecraft:model', 'model': f'{NS}:item/{id}'}})):
            path = os.path.join(ASSETS, path)
            os.makedirs(os.path.dirname(path), exist_ok=True)
            with open(path, 'w') as f:
                json.dump(data, f, separators=(',', ':'))
                f.write('\n')
        return len(elements)

    def save_mesh(self, folder='gear', id=None, texture=None, extra=None, name='mesh', leave=()):
        """<folder>/<id>.<name>.json: for each part its pivot and its faces (four corners, then the rectangle on the texture). 'leave': parts not in it."""
        parts = []
        for p in self.parts.values():
            if p.name in leave:
                continue
            lit, glow = [], []
            for b in p.boxes:
                for f, mat in b.mats.items():
                    q = [round(float(v), 3) + 0.0 for v in b.corners(f).reshape(-1)] + list(b.spots[f])
                    (glow if mat.glow else lit).append(q)
            parts.append({'name': p.name, 'pivot': [round(float(v), 3) for v in p.pivot], 'parent': p.parent, 'lit': lit, 'glow': glow})
        data = {'credit': 'made by tools/model_gen/gear', 'texture': f'{NS}:textures/item/gear/{texture or self.name}.png',
                'texture_size': list(self.image.size), 'parts': parts}
        data.update(extra or {})
        path = os.path.join(ASSETS, folder, f'{id or self.name}.{name}.json')
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, 'w') as f:
            json.dump(data, f, separators=(',', ':'))
            f.write('\n')
        return sum(len(p['lit']) + len(p['glow']) for p in parts)

    # ---- checks

    def clashes(self, tolerance=.011, raw=False):
        """Faces of two boxes in the same plane, facing the same way and over each other: they flicker in the game."""
        found = []
        rows = [(b, f, b.corners(f), b.normal(f)) for b in self.boxes() for f in b.mats]
        n = np.array([r[3] for r in rows])
        d = np.array([r[2][0] @ r[3] for r in rows])
        c = np.array([r[2] for r in rows])
        low, high = c.min(1) - tolerance, c.max(1) + tolerance
        for i, (b, f, p, m) in enumerate(rows):
            near = (n[i + 1:] @ m > .999) & (np.abs(d[i + 1:] - d[i]) < tolerance) & (low[i + 1:] <= high[i]).all(1) & (high[i + 1:] >= low[i]).all(1)
            for j in np.nonzero(near)[0] + i + 1:
                o, g, q, _ = rows[j]
                if o is b:
                    continue
                ax, ay = (p[1] - p[0]) / np.linalg.norm(p[1] - p[0]), (p[3] - p[0]) / np.linalg.norm(p[3] - p[0])
                flat = lambda k: np.stack([(k - p[0]) @ ax, (k - p[0]) @ ay], 1)
                over = _overlap(flat(p), flat(q))
                if over > .02:
                    found.append((b, f, o, g) if raw else (b.part.name, f, np.round(b.frm, 2).tolist(), o.part.name, g, np.round(o.frm, 2).tolist(), round(over, 3)))
        return found

    # ---- pictures

    def quads(self, poses=None, parts=None):
        """[(corners, texture rectangle, normal, glow)] with each part moved by poses[name] = (turn 3x3, move)."""
        out = []
        for p in self.parts.values():
            if parts is not None and p.name not in parts:
                continue
            M, t = self.place(p, poses or {})
            for b in p.boxes:
                for f, mat in b.mats.items():
                    out.append((b.corners(f) @ M.T + t, b.spots[f], M @ b.normal(f), mat.glow))
        return out

    def place(self, p, poses):
        R, move = poses.get(p.name, (np.eye(3), np.zeros(3)))
        t = p.pivot - R @ p.pivot + np.array(move, float)
        if p.parent:
            M, u = self.place(self.parts[p.parent], poses)
            return M @ R, M @ t + u
        return R, t


def _overlap(p, q):
    """The area two convex shapes share."""
    def area(poly):
        x, y = poly[:, 0], poly[:, 1]
        return abs((x * np.roll(y, -1) - y * np.roll(x, -1)).sum()) / 2

    def side(a, b, r):
        return (b[0] - a[0]) * (r[1] - a[1]) - (b[1] - a[1]) * (r[0] - a[0])
    if ((q[1] - q[0])[0] * (q[2] - q[1])[1] - (q[1] - q[0])[1] * (q[2] - q[1])[0]) < 0:
        q = q[::-1]
    poly = [tuple(v) for v in p]
    for i in range(len(q)):
        a, b = q[i], q[(i + 1) % len(q)]
        new = []
        for j in range(len(poly)):
            r, s = poly[j], poly[(j + 1) % len(poly)]
            dr, ds = side(a, b, r), side(a, b, s)
            if dr >= 0:
                new.append(r)
            if dr * ds < 0:
                t = dr / (dr - ds)
                new.append((r[0] + (s[0] - r[0]) * t, r[1] + (s[1] - r[1]) * t))
        poly = new
        if len(poly) < 3:
            return 0.0
    return area(np.array(poly))


# ---- a small renderer, lit as the game lights items and entities

LIGHTS = [np.array(v) / np.linalg.norm(v) for v in ((.2, 1.0, -.7), (-.2, 1.0, .7))]


def render(items, eye, at, size=(640, 480), fov=45.0, ortho=None, back=(52, 57, 66), smooth=2, up=(0, 1, 0), lights=None, lit=False):
    """items: [(quads, image)]. Quads: (corners 4x3, rect, normal, glow)."""
    lights = lights or LIGHTS
    w, h = size[0] * smooth, size[1] * smooth
    colour = np.empty((h, w, 3), float)
    if isinstance(back, Image.Image):
        colour[:] = np.asarray(back.convert('RGB').resize((w, h)), float)
    else:
        colour[:] = back
    depth = np.full((h, w), 1e9)
    eye, at = np.array(eye, float), np.array(at, float)
    f = at - eye
    f /= np.linalg.norm(f)
    r = np.cross(f, up)
    r /= np.linalg.norm(r)
    u = np.cross(r, f)
    k = h / 2 / math.tan(math.radians(fov) / 2)
    glass = []
    for quads, image in items:
        tex = np.asarray(image.convert('RGBA'), float)
        for c, (tx, ty, tw, th), n, glow in quads:
            mid = c.mean(0)
            facing = (n @ (eye - mid)) if ortho is None else -(n @ f)
            if facing <= 0:
                continue
            d = c - eye
            z = d @ f
            if ortho is None and z.min() < .05:
                continue
            s = (h / ortho) if ortho else k / z
            x, y = w / 2 + (d @ r) * s, h / 2 - (d @ u) * s
            shade = 1.0 if glow or lit else min(1.0, .4 + .6 * sum(max(0.0, float(n @ l)) for l in lights))
            for tri, uv in (((0, 1, 2), ((0, 0), (1, 0), (1, 1))), ((0, 2, 3), ((0, 0), (1, 1), (0, 1)))):
                X, Y, Z = x[list(tri)], y[list(tri)], z[list(tri)]
                x0, x1 = max(0, int(X.min())), min(w - 1, int(X.max()) + 1)
                y0, y1 = max(0, int(Y.min())), min(h - 1, int(Y.max()) + 1)
                if x0 > x1 or y0 > y1:
                    continue
                gx, gy = np.meshgrid(np.arange(x0, x1 + 1) + .5, np.arange(y0, y1 + 1) + .5)
                den = (Y[1] - Y[2]) * (X[0] - X[2]) + (X[2] - X[1]) * (Y[0] - Y[2])
                if abs(den) < 1e-9:
                    continue
                a = ((Y[1] - Y[2]) * (gx - X[2]) + (X[2] - X[1]) * (gy - Y[2])) / den
                b = ((Y[2] - Y[0]) * (gx - X[2]) + (X[0] - X[2]) * (gy - Y[2])) / den
                g = 1 - a - b
                on = (a >= -1e-6) & (b >= -1e-6) & (g >= -1e-6)
                if not on.any():
                    continue
                if ortho:
                    iz = 1 / Z
                    pz = a * Z[0] + b * Z[1] + g * Z[2]
                    wa, wb, wg = a, b, g
                else:
                    iz = 1 / Z
                    q = a * iz[0] + b * iz[1] + g * iz[2]
                    pz = 1 / np.where(q == 0, 1, q)
                    wa, wb, wg = a * iz[0] * pz, b * iz[1] * pz, g * iz[2] * pz
                uu = wa * uv[0][0] + wb * uv[1][0] + wg * uv[2][0]
                vv = wa * uv[0][1] + wb * uv[1][1] + wg * uv[2][1]
                ix = np.clip((tx + np.clip(uu, 0, .9999) * tw).astype(int), 0, tex.shape[1] - 1)
                iy = np.clip((ty + np.clip(vv, 0, .9999) * th).astype(int), 0, tex.shape[0] - 1)
                t = tex[iy, ix]
                area = (slice(y0, y1 + 1), slice(x0, x1 + 1))
                on &= (pz < depth[area]) & (t[..., 3] > 25)
                solid = on & (t[..., 3] > 250)
                part = colour[area]
                part[solid] = t[solid][:, :3] * shade
                depth[area][solid] = pz[solid]
                thin = on & ~solid
                if thin.any():
                    glass.append((float(pz[thin].mean()), area, thin, t, shade, pz))
    for _, area, thin, t, shade, pz in sorted(glass, key=lambda e: -e[0]):
        on = thin & (pz < depth[area])
        a = t[on][:, 3:] / 255
        part = colour[area]
        part[on] = part[on] * (1 - a) + t[on][:, :3] * shade * a
    img = Image.fromarray(np.clip(colour, 0, 255).astype(np.uint8))
    return img.resize(size, Image.LANCZOS) if smooth > 1 else img


def round_view(quads, image, yaw, pitch, size=(480, 360), zoom=1.0, fit=None, **more):
    """A look at some quads from yaw (0: from the front, 90: its left side... as you walk round it) and pitch, fitted into the picture."""
    pts = np.concatenate([q[0] for q in fit or quads])
    a, b = math.radians(yaw), math.radians(pitch)
    f = -np.array([math.sin(a) * math.cos(b), math.sin(b), -math.cos(a) * math.cos(b)])
    r = np.cross(f, (0, 1, 0))
    r /= np.linalg.norm(r)
    u = np.cross(r, f)
    x, y = pts @ r, pts @ u
    mid = r * (x.min() + x.max()) / 2 + u * (y.min() + y.max()) / 2 + f * float((pts @ f).mean())
    high = max(np.ptp(y), np.ptp(x) * size[1] / size[0]) * 1.1 / zoom
    return render([(quads, image)], mid - f * 60, mid, size, ortho=high, **more)


def sheet(pictures, columns, gap=6, back=(28, 30, 36)):
    w, h = pictures[0].size
    rows = math.ceil(len(pictures) / columns)
    out = Image.new('RGB', (columns * (w + gap) + gap, rows * (h + gap) + gap), back)
    for i, p in enumerate(pictures):
        out.paste(p, (gap + i % columns * (w + gap), gap + i // columns * (h + gap)))
    return out
