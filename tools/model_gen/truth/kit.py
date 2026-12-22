"""Shapes shared by models2.py and models3.py: rings, strands that follow any curve, fog, and plates (bigger pictures).

A model's texture is the usual 32-pixel atlas (textures.py). A face whose material starts with '@' shows a plate instead: a
picture of its own, made by a function in PLATES and saved to textures/model_fx/truth/plates/<name>.png.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from models import ANGLES, FOLDER, NAMESPACE, Model  # noqa: E402
from textures import atlas  # noqa: E402

PLATES = {}
AXES = 'xyz'


def turn(axis, angle):
    a, i = math.radians(angle), AXES.index(axis)
    c, s, m = math.cos(a), math.sin(a), np.eye(3)
    j, k = (i + 1) % 3, (i + 2) % 3
    m[j, j], m[j, k], m[k, j], m[k, k] = c, -s, s, c
    return m


class Cells(dict):
    def __missing__(self, key):                                   # a plate: its uv is set afterwards
        return 0, 0


class Shape(Model):
    """hints: which way each strand's boxes lie. Frames of one model share it, so .smooth() can glide between them."""

    def __init__(self, name, credit, materials, hints=None):
        super().__init__(name, credit, materials)
        self.hints = {} if hints is None else hints
        self.parts = {}                                           # a box' name -> which part of its plate each face shows

    def json(self, cells, w, h):
        out = super().json(Cells(cells), w, h)
        for element, (name_, _, _, mat, _, _, _, other) in zip(out, self.elements):
            for face, data in element['faces'].items():
                name = other.get(face, mat)
                if name.startswith('@'):
                    data.update(uv=self.parts.get(name_, {}).get(face, [0, 0, 16, 16]), texture='#' + name[1:])
        return out

    def plates(self):
        return sorted({n[1:] for e in self.elements for n in [e[3], *e[7].values()] if n.startswith('@')})

    # -------------------------------------------------------------- strands

    def seg(self, name, p, q, width, mat, ext=.25, **kw):
        """A box from p to q, turned as nearly that way as one 22.5 degree turn allows. width: a number or (a, b)."""
        p, q = np.array(p, float), np.array(q, float)
        d = q - p
        length = float(np.linalg.norm(d)) or 1e-3
        best = None
        for b in range(3):
            for a in range(3):
                if a == b or (name in self.hints and self.hints[name] != (b, a)):
                    continue
                for angle in ANGLES:
                    score = abs(float(turn(AXES[a], angle)[:, b] @ d)) / length - abs(angle) * 1e-5 - a * 1e-6
                    if best is None or score > best[0]:
                        best = (score, b, a, angle)
        _, b, a, angle = best
        self.hints.setdefault(name, (b, a))
        size, (w1, w2) = [0, 0, 0], width if isinstance(width, tuple) else (width, width)
        size[b] = length + ext * 2
        size[(b + 1) % 3], size[(b + 2) % 3] = w1, w2
        c = (p + q) / 2
        self.box(name, [c[i] - size[i] / 2 for i in range(3)], [c[i] + size[i] / 2 for i in range(3)], mat,
                 (AXES[a], angle, list(c)) if angle else None, **kw)

    def path(self, name, pts, width, mat, **kw):
        """A strand through the points. width and mat may be functions of 0..1 along it."""
        n = len(pts) - 1
        for i in range(n):
            t = (i + .5) / n
            self.seg(f'{name}_{i}', pts[i], pts[i + 1], width(t) if callable(width) else width, mat(t) if callable(mat) else mat, **kw)

    # -------------------------------------------------------------- round things

    def around(self, name, center, theta, r, along, tangent, depth, mat, axis='y', slide=0.0, **kw):
        """A box standing at angle theta (a multiple of 22.5) on a circle round 'axis' and turned to face its middle.
        along = (from, to) on the axis, from the center; tangent = its width along the circle; depth = its thickness outward;
        slide = moved along the circle's tangent by this much.
        axis y: 0 = front (north), 90 = left (west). axis z: 0 = left, 90 = down... (cyclic: x>y>z>x)."""
        quarter = round(theta / 90 - 1e-6)
        angle, quarter = theta - quarter * 90, quarter % 4
        bx, bz = ((0, -1), (-1, 0), (0, 1), (1, 0))[quarter]
        sx, sz = (tangent, depth) if quarter % 2 == 0 else (depth, tangent)
        x, z = bx * r - bz * slide, bz * r + bx * slide
        lo, hi = [x - sx / 2, along[0], z - sz / 2], [x + sx / 2, along[1], z + sz / 2]
        shift = {'y': 0, 'z': 1, 'x': 2}[axis]
        lo, hi = ([v[(i - shift) % 3] + center[i] for i in range(3)] for v in (lo, hi))
        self.box(name, lo, hi, mat, (axis, float(angle), list(center)) if angle else None, **kw)

    def outward(self, name, center, theta, r, y, w, h, mat, slide=0.0):
        """An upright picture w wide and h high, seen only from outside the circle."""
        face = ('north', 'west', 'south', 'east')[round(theta / 90 - 1e-6) % 4]
        self.around(name, center, theta, r, (y - h / 2, y + h / 2), w, .06, mat, slide=slide, full=(face,),
                    skip=[f for f in ('north', 'south', 'east', 'west', 'up', 'down') if f != face])

    def ring(self, name, center, r, along, depth, mat, axis='y', n=16, skip=(), lap=1.02, start=0.0, **kw):
        """A round ring of n boxes (8 or 16). mat may be a function of theta. skip: the numbers left out."""
        for i in range(n):
            if i in skip:
                continue
            theta = start + i * 360 / n
            self.around(f'{name}_{i}', center, theta, r, along, 2 * (r + depth / 2) * math.tan(math.pi / n) * lap, depth,
                        mat(theta) if callable(mat) else mat, axis, **kw)

    def disc(self, name, center, r, along, mat, axis='z', **kw):
        """A filled round plate: four crossed boxes. Their ends lie at slightly different heights, so they never flicker."""
        for i in range(4):
            e = i * .012
            shift = {'y': 0, 'z': 1, 'x': 2}[axis]
            half = r * math.tan(math.pi / 8)
            lo, hi = [-half, along[0] - e, -r], [half, along[1] + e, r]
            if i >= 2:
                lo, hi = [-r, along[0] - e, -half], [r, along[1] + e, half]
            lo, hi = ([v[(k - shift) % 3] + center[k] for k in range(3)] for v in (lo, hi))
            self.box(f'{name}_{i}', lo, hi, mat, (axis, 45.0, list(center)) if i % 2 else None, **kw)

    # -------------------------------------------------------------- sheets and fog

    def flat(self, name, c, w, h, mat, side='ns', rot=None):
        """An upright (ns, ew) or lying (ud) sheet round c, seen from both sides; made smaller where it would leave -16..32."""
        room = [2 * min(31.95 - v, v + 15.95) for v in c]
        w, h = min(w, room[2 if side == 'ew' else 0]), min(h, room[2 if side == 'ud' else 1])
        if side == 'ud':
            size, faces, skip = (w, .06, h), ('up', 'down'), ('north', 'south', 'east', 'west')
        elif side == 'ew':
            size, faces, skip = (.06, h, w), ('east', 'west'), ('up', 'down', 'north', 'south')
        else:
            size, faces, skip = (w, h, .06), ('north', 'south'), ('up', 'down', 'east', 'west')
        self.box(name, [c[i] - size[i] / 2 for i in range(3)], [c[i] + size[i] / 2 for i in range(3)], mat, rot, faces, skip)

    def puff(self, name, c, w, h, mat='@puff_a', lying=False):
        """A ball of fog: upright sheets through its middle in four directions, each cut in two along the middle. The game sorts
        see-through faces by their middles, so halves are drawn in the right order and no hard edge shows where they cross.
        lying: also a level one (then everything is cut at half height too)."""
        room = min(min(31.95 - c[i], c[i] + 15.95) for i in (0, 2)) * 2
        w, h = min(w, room), min(h, 2 * min(31.95 - c[1], c[1] + 15.95))
        rows = ((-1, 0, 8, 16), (0, 1, 0, 8)) if lying else ((-1, 1, 0, 16),)
        full = ('north', 'south', 'east', 'west')
        for i in range(8):
            for j, (y0, y1, v0, v1) in enumerate(rows):
                axis, plus, a = i % 2, i // 2 % 2, 45.0 if i > 3 else 0.0
                lo, hi = [0, y0 * h / 2, 0], [0, y1 * h / 2, 0]
                k = 2 if axis else 0
                lo[k], hi[k], lo[2 - k], hi[2 - k] = (0, w / 2, -.03, .03) if plus else (-w / 2, 0, -.03, .03)
                sides = ('east', 'west') if axis else ('north', 'south')           # the first reads against the axis
                part = f'{name}_{i}_{j}'
                self.parts[part] = {side: [8 * (n == plus), v0, 8 * (n == plus) + 8, v1] for n, side in enumerate(sides)}
                self.box(part, [c[n] + lo[n] for n in range(3)], [c[n] + hi[n] for n in range(3)], mat, ('y', a, list(c)) if a else None,
                         full, ('up', 'down', *[f for f in full if f not in sides]))
        if lying:
            for i, (x, z) in enumerate(((-1, -1), (0, -1), (-1, 0), (0, 0))):
                part, u, v = f'{name}_flat_{i}', (x + 1) * 8, (z + 1) * 8
                self.parts[part] = {'up': [u, v, u + 8, v + 8], 'down': [u, 8 - v, u + 8, 16 - v]}
                self.box(part, [c[0] + x * w / 2, c[1] - .03, c[2] + z * w / 2], [c[0] + (x + 1) * w / 2, c[1] + .03, c[2] + (z + 1) * w / 2],
                         mat, None, ('up', 'down'), full)


def write(assets, models, tex_name, materials, seed):
    img, cells = atlas(materials, seed)
    path = os.path.join(assets, 'textures/model_fx', FOLDER, tex_name + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)
    tex, out, check = f'{NAMESPACE}:model_fx/{FOLDER}/{tex_name}', [path], {}
    for m in models:
        for mat in {n for e in m.elements for n in [e[3], *e[7].values()]}:
            if not mat.startswith('@') and mat not in cells:
                raise ValueError(f'{m.name}: {mat} is not in its atlas')
        textures = {'0': tex, 'particle': tex}
        for name in m.plates():
            file = os.path.join(assets, 'textures/model_fx', FOLDER, 'plates', name + '.png')
            if file not in out:
                os.makedirs(os.path.dirname(file), exist_ok=True)
                PLATES[name]().save(file)
                out.append(file)
            textures[name] = f'{NAMESPACE}:model_fx/{FOLDER}/plates/{name}'
        out.append(os.path.join(assets, 'models/model_fx', m.name + '.json'))
        os.makedirs(os.path.dirname(out[-1]), exist_ok=True)
        with open(out[-1], 'w') as f:
            json.dump({'credit': m.credit, 'texture_size': list(img.size), 'textures': textures,
                       'elements': m.json(cells, *img.size)}, f, indent=1)
        base = m.name.rsplit('_', 1)
        if base[1].isdigit():                                     # .smooth() needs the same faces in the same order
            shape = [(e[0], e[6]) for e in m.elements]
            if check.setdefault(base[0], shape) != shape:
                raise ValueError(f'{m.name}: not the same boxes as the frame before it')
    return out


def build(assets, builders):
    """builders: {texture: ((functions returning [models]), materials, seed)}"""
    out = []
    for tex, (fns, mats, seed) in builders.items():
        out += write(assets, [m for fn in fns for m in fn(mats)], tex, mats, seed)
    return out


# ------------------------------------------------------------------ plates

def plate(fn, name=None):
    PLATES[name or fn.__name__] = fn
    return fn


def grid(w, h=None):
    """u, v (0..1, at the middle of each pixel) as arrays."""
    h = h or w
    v, u = np.mgrid[0:h, 0:w]
    return (u + .5) / w, (v + .5) / h


def soft(w, h, scale, seed):
    """Smooth noise 0..1, two octaves."""
    out, rnd = np.zeros((h, w)), np.random.RandomState(seed)
    for s, k in ((scale, .68), (max(1.5, scale / 2.3), .32)):
        g = rnd.rand(int(h / s) + 3, int(w / s) + 3)
        y, x = np.mgrid[0:h, 0:w] / s
        x0, y0 = x.astype(int), y.astype(int)
        fx, fy = x - x0, y - y0
        fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
        out += k * ((g[y0, x0] * (1 - fx) + g[y0, x0 + 1] * fx) * (1 - fy) + (g[y0 + 1, x0] * (1 - fx) + g[y0 + 1, x0 + 1] * fx) * fy)
    return out


def ramp(t, a, b):
    """From color a to b (hex), as an h x w x 3 array."""
    t = np.clip(t, 0, 1)[..., None]
    a, b = (np.array([int(c[i:i + 2], 16) for i in (0, 2, 4)], float) for c in (a, b))
    return a + (b - a) * t


def picture(rgb, alpha):
    a = np.clip(alpha, 0, 1) * 255
    a[a < 6] = 0
    return Image.fromarray(np.dstack([np.clip(rgb, 0, 255), a]).round().astype('uint8'), 'RGBA')


def puff_plate(seed, dark, light, strength=1.0, size=48):
    u, v = grid(size)
    n = soft(size, size, 11, seed)
    wob = soft(size, size, 14, seed + 50) - .5
    r = np.hypot(u - .5, v - .5) * 2 * (1 + wob * .7)
    a = np.clip(1.05 - r, 0, 1) ** .9 * (.35 + n * 1.15)
    return picture(ramp(n * .9 + (.5 - v) * .5, dark, light), np.clip(a, 0, .95) * strength)


@plate
def puff_a():
    return puff_plate(1, '7c7e85', 'eceded')


@plate
def puff_b():
    return puff_plate(2, '686a71', 'd6d7db')


@plate
def puff_thin():
    return puff_plate(3, '85878e', 'f2f2f4', .55)


@plate
def puff_dark():
    return puff_plate(4, '050507', '3a3b42')


@plate
def hollow():
    """An eye or a mouth in the fog: black, soft at the edge."""
    u, v = grid(24)
    r = np.hypot(u - .5, v - .5) * 2 * (1 + (soft(24, 24, 8, 6) - .5) * .35)
    return picture(ramp(r * 1.1 - .2, '000000', '3c3d44'), np.clip((1 - r) * 2.1, 0, .97))


@plate
def visage():
    """The fog a face is made of: a brow, the pits round the eyes, the ridge of a nose, sunken cheeks. No eyes, no mouth."""
    w, h = 40, 48
    u, v = grid(w, h)
    x, y, n = u * 2 - 1, v * 2 - 1, soft(w, h, 9, 31)
    r = np.hypot(x * (1.05 + .35 * np.clip(y, 0, 1)), y) * (1 + (soft(w, h, 12, 32) - .5) * .5)
    light = .62 + n * .5 - np.clip(y, -1, 1) * .12
    spot = lambda cx, cy, sx, sy: np.exp(-((x - cx) / sx) ** 2 - ((y - cy) / sy) ** 2)
    for side in (-1, 1):
        light -= .62 * spot(side * .38, -.22, .24, .22) + .30 * spot(side * .52, .34, .16, .30)
        light += .30 * spot(side * .36, -.52, .34, .08) + .16 * spot(side * .46, .06, .2, .08)
    light += .26 * spot(0, -.02, .07, .3) - .22 * spot(0, .26, .2, .06) - .3 * spot(0, .52, .3, .16)
    return picture(ramp(light, '34353c', 'f4f4f6'), np.clip((1.02 - r) * 2.4, 0, .93))


@plate
def wisp():
    """A tongue of fog: thick at its foot, bent, gone at its tip."""
    u, v = grid(24, 48)
    n = soft(24, 48, 7, 9)
    mid = .5 + .16 * np.sin(v * 5.2 + .6) * (1 - v)
    width = .06 + .42 * v ** .8 * np.clip((1.02 - v) * 5, 0, 1)
    a = np.clip(1.15 - np.abs(u - mid) / np.maximum(width, .01), 0, 1) * np.clip(v * 2.2, 0, 1) * (.5 + n * .7)
    return picture(ramp(n, '888a91', 'ededf0'), a * .85)
