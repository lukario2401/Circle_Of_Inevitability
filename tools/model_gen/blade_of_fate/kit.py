"""The building set of the Eternal Edict models (Goddess of Fate): every script of this folder draws with it, and the
scripts of later keys should too.

A model is a function under @model(...) that returns a Model, or a list of them for one with frames. main(assets) of any
script writes the models registered in it: see the end of models.py. There are three ways to colour a face:

    'silver'                       a material: a function in textures.py under @material. All of them share one picture,
                                   textures/model_fx/blade_of_fate/materials.png, 2 texture pixels per model pixel
    '@stave'                       a plate: a picture of its own, a function under @plate returning an image; the whole of
                                   it is stretched over the face
    ('@stave', u0, v0, u1, v1)     a part of a plate, 0..1 from its top left corner (u0 > u1 mirrors it)

Free shapes (any angle, bodies and cloth): sculpt.py. Shapes here: box, seg (a stick from p to q), path (a thread through points), ring and band (round things), sheet (a flat
picture), extrude (a small picture made solid). Coordinates stay within -16..32, a box turns by 0, 22.5 or 45 degrees on
one axis; front = north (-Z), right = +X. Rotations follow the right-hand rule: axis x: +Y tilts toward +Z; axis z: +Y
tilts toward -X; axis y: +X toward -Z.

Frames meant for .smooth() need the same boxes in the same order with the same pictures; their uv may change (the score
writes itself that way), but ModelFxRenderer.glideToward glides only corners: until it does the uv too, a changed uv jumps at the next frame.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

NAMESPACE, FOLDER = 'circle_of_inevitability', 'blade_of_fate'
ANGLES, AXES = (-45.0, -22.5, 0.0, 22.5, 45.0), 'xyz'
SIDES = ('north', 'south', 'east', 'west', 'up', 'down')
MATERIALS, PLATES, MODELS = {}, {}, {}
CELL, PER_ROW = 32, 8


def material(fn):
    MATERIALS[fn.__name__.rstrip('_')] = fn
    return fn


def plate(fn):
    PLATES[fn.__name__.rstrip('_')] = fn
    return fn


def model(fn):
    """fn returns a Model or a list of frames; its name is the model's (frames get _0, _1...)."""
    MODELS[(fn.__module__, fn.__name__.rstrip('_'))] = fn
    return fn


def turn(axis, angle):
    a, i = math.radians(angle), AXES.index(axis)
    c, s, m = math.cos(a), math.sin(a), np.eye(3)
    j, k = (i + 1) % 3, (i + 2) % 3
    m[j, j], m[j, k], m[k, j], m[k, k] = c, -s, s, c
    return m


class Model:
    """hints: which way each thread's boxes lie; give all frames of one model the same dict, so .smooth() can glide."""

    def __init__(self, credit, hints=None):
        self.credit, self.elements, self.hints = credit, [], {} if hints is None else hints

    def box(self, name, frm, to, mat, rot=None, skip=(), only=(), faces=None):
        """rot = (axis, angle, origin). skip: faces left out. only: just these. faces: {'north': another look}."""
        near = lambda v: -16.0 if -16.3 < v < -16 else 32.0 if 32 < v < 32.3 else round(float(v), 4)     # a hair over the edge
        frm, to = [near(v) for v in frm], [near(v) for v in to]
        for a, b in zip(frm, to):
            if a > b or a < -16 or b > 32:
                raise ValueError(f'{name}: bad box {frm} {to}')
        if rot and rot[1] not in ANGLES:
            raise ValueError(f'{name}: angle {rot[1]}')
        shown = [f for f in (only or SIDES) if f not in skip]
        self.elements.append((name, frm, to, {f: (faces or {}).get(f, mat) for f in shown}, rot if rot and rot[1] else None))

    def mid(self, name, c, size, mat, rot=None, **kw):
        """A box by its middle and size; rot = (axis, angle) turns it round its middle."""
        size = size if isinstance(size, (tuple, list)) else (size,) * 3
        self.box(name, [c[i] - size[i] / 2 for i in range(3)], [c[i] + size[i] / 2 for i in range(3)], mat,
                 (rot[0], rot[1], rot[2] if len(rot) > 2 else list(c)) if rot else None, **kw)

    # -------------------------------------------------------------- threads

    def seg(self, name, p, q, width, mat, ext=.05, **kw):
        """A stick from p to q, turned as nearly that way as one 22.5 degree turn allows. width: a number or (a, b)."""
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
        self.mid(name, (p + q) / 2, size, mat, (AXES[a], angle), **kw)

    def path(self, name, pts, width, mat, **kw):
        """A thread through the points. width and mat may be functions of 0..1 along it."""
        n = len(pts) - 1
        for i in range(n):
            t = (i + .5) / n
            self.seg(f'{name}_{i}', pts[i], pts[i + 1], width(t) if callable(width) else width, mat(t) if callable(mat) else mat, **kw)

    # -------------------------------------------------------------- round things

    def around(self, name, center, theta, r, along, tangent, depth, mat, axis='y', **kw):
        """A box standing at angle theta (a multiple of 22.5) on a circle round 'axis' and turned to face its middle.
        along = (from, to) on the axis, from the center; tangent = its width along the circle; depth = its thickness.
        axis y: 0 = front (north), 90 = left (west, -X). axis z: 0 = left (-X), 90 = down."""
        quarter = round(theta / 90 - 1e-6)
        angle, quarter = theta - quarter * 90, quarter % 4
        bx, bz = ((0, -1), (-1, 0), (0, 1), (1, 0))[quarter]
        sx, sz = (tangent, depth) if quarter % 2 == 0 else (depth, tangent)
        x, z = bx * r, bz * r
        lo, hi = [x - sx / 2, along[0], z - sz / 2], [x + sx / 2, along[1], z + sz / 2]
        shift = {'y': 0, 'z': 1, 'x': 2}[axis]
        lo, hi = ([v[(i - shift) % 3] + center[i] for i in range(3)] for v in (lo, hi))
        self.box(name, lo, hi, mat, (axis, float(angle), list(center)) if angle else None, **kw)

    def ring(self, name, center, r, along, depth, mat, axis='y', n=16, skip_at=(), lap=1.02, **kw):
        """A round ring of n boxes (8 or 16)."""
        for i in range(n):
            if i not in skip_at:
                self.around(f'{name}_{i}', center, i * 360 / n, r, along, 2 * (r + depth / 2) * math.tan(math.pi / n) * lap, depth, mat, axis, **kw)

    def band(self, name, center, r, y0, y1, pic, turns=1, n=16, lap=1.0, parts=None, inside=True):
        """An upright ribbon round the y axis showing a plate, 'turns' times round; it reads right from outside (and, seen
        through, mirrored from inside). parts: only these numbers of the n."""
        width = 2 * r * math.tan(math.pi / n) * lap
        for i in range(n):
            if parts is not None and i not in parts:
                continue
            theta = i * 360 / n
            out = ('north', 'west', 'south', 'east')[round(theta / 90 - 1e-6) % 4]
            back = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}[out]
            u0 = (i * turns / n) % 1                               # seen from outside theta runs to the right, as writing does
            u1 = u0 + turns / n
            faces = {out: ('@' + pic, u0, 0, u1, 1), back: ('@' + pic, u1, 0, u0, 1)}
            self.around(f'{name}_{i}', center, theta, r, (y0, y1), width, .02, None, faces=faces, only=(out, back) if inside else (out,))

    # -------------------------------------------------------------- pictures

    def sheet(self, name, c, w, h, pic, side='ns', rot=None, both=True, part=(0, 0, 1, 1)):
        """A flat picture round c. side ns: standing, read from the front (mirrored from behind); ew: from the left (-X)...
        ud: lying, its top to the front, read from above. both=False: only that first side."""
        u0, v0, u1, v1 = part
        look, mirror = ('@' + pic, u0, v0, u1, v1), ('@' + pic, u1, v0, u0, v1)
        if side == 'ud':
            size, faces = (w, .02, h), {'up': look, 'down': ('@' + pic, u0, v1, u1, v0)}
        elif side == 'ew':
            size, faces = (.02, h, w), {'west': look, 'east': mirror}
        else:
            size, faces = (w, h, .02), {'north': look, 'south': mirror}
        only = tuple(faces) if both else tuple(faces)[:1]
        self.mid(name, c, size, None, rot, faces=faces, only=only)

    def extrude(self, name, pic, c, size, thick, cut=110, rot=None, back=None, side=None, inset=0, open_front=False, open_back=False):
        """A small plate made solid: every filled pixel as deep as 'thick', 'size' model pixels wide. Read from the front.
        back: another plate behind (drawn as seen from the front). side: a material for the edges (else the edge's own pixels).
        inset: this many pixels smaller all round. open_front, open_back: that side is left out (something covers it)."""
        img = PLATES[pic]()
        a = np.asarray(img)[..., 3] >= cut
        for _ in range(inset):
            p = np.pad(a, 1)
            a = a & p[:-2, 1:-1] & p[2:, 1:-1] & p[1:-1, :-2] & p[1:-1, 2:]
        h, w = a.shape
        k, free, count = size / w, a.copy(), 0
        x0, y1 = c[0] + size / 2, c[1] + h * k / 2                 # the picture's left is +X
        for r in range(h):
            for q in range(w):
                if not free[r, q]:
                    continue
                q1 = q
                while q1 < w and free[r, q1]:
                    q1 += 1
                r1 = r + 1
                while r1 < h and free[r1, q:q1].all():
                    r1 += 1
                free[r:r1, q:q1] = False
                part = lambda qa, ra, qb, rb: ('@' + pic, qa / w, ra / h, qb / w, rb / h)
                faces = {} if open_front else {'north': part(q, r, q1, r1)}
                if not open_back:
                    faces['south'] = ('@' + (back or pic),) + part(q1, r, q, r1)[1:]
                if not (q > 0 and a[r:r1, q - 1].all()):
                    faces['east'] = part(q, r, q + 1, r1)
                if not (q1 < w and a[r:r1, q1].all()):
                    faces['west'] = part(q1 - 1, r, q1, r1)
                if not (r > 0 and a[r - 1, q:q1].all()):
                    faces['up'] = part(q, r, q1, r + 1)
                if not (r1 < h and a[r1, q:q1].all()):
                    faces['down'] = part(q, r1 - 1, q1, r1)
                if side:
                    faces.update({f: side for f in faces if f not in ('north', 'south')})
                self.box(f'{name}_{count}', [x0 - q1 * k, y1 - r1 * k, c[2] - thick / 2], [x0 - q * k, y1 - r * k, c[2] + thick / 2],
                         None, rot, only=tuple(faces), faces=faces)
                count += 1


# ------------------------------------------------------------------ writing

def atlas():
    names = list(MATERIALS)
    rows = 1
    while rows * PER_ROW < len(names):
        rows *= 2
    img = Image.new('RGBA', (CELL * PER_ROW, CELL * rows), (0, 0, 0, 0))
    cells = {}
    for i, name in enumerate(names):
        cells[name] = (i % PER_ROW * CELL, i // PER_ROW * CELL)
        img.paste(MATERIALS[name](i + 1), cells[name])
    return img, cells


def to_json(m, cells, atlas_size):
    out, used, (w, h) = [], set(), atlas_size
    for name, frm, to, faces, rot in m.elements:
        dx, dy, dz = (to[i] - frm[i] for i in range(3))
        shown = {}
        for face, look in faces.items():
            fw, fh = {'north': (dx, dy), 'south': (dx, dy), 'east': (dz, dy), 'west': (dz, dy)}.get(face, (dx, dz))
            if isinstance(look, tuple) or look.startswith('@'):
                pic, u0, v0, u1, v1 = look if isinstance(look, tuple) else (look, 0, 0, 1, 1)
                used.add(pic[1:])
                shown[face] = {'uv': [round(n * 16, 4) for n in (u0, v0, u1, v1)], 'texture': '#' + pic[1:]}
                continue
            used.add('0')
            x, y = cells[look]
            pw, ph = min(CELL, max(1.0, fw * 2)), min(CELL, max(1.0, fh * 2))
            shown[face] = {'uv': [round(n, 4) for n in (x / w * 16, y / h * 16, (x + pw) / w * 16, (y + ph) / h * 16)], 'texture': '#0'}
        element = {'name': name, 'from': frm, 'to': to}
        if rot:
            origin = [round(float(v), 4) for v in rot[2]]
            element['rotation'] = dict(zip('xyz', rot[1]), origin=origin) if rot[0] == 'xyz' else {'angle': rot[1], 'axis': rot[0], 'origin': origin}
        element['faces'] = shown
        out.append(element)
    return out, used


def shrink(frames):
    """The game complains about cuboids outside -16..32. Makes all frames of a larger model smaller round (8, 8, 8), and says how
    many times larger particles/fx/ModelFxModels has to draw them ("enlarge" in the file)."""
    far = max((abs(c - 8) for elements in frames for e in elements for c in e['from'] + e['to']), default=0)
    if far <= 24:
        return 1
    k = math.ceil(far / 24 * 2) / 2
    for elements in frames:
        for e in elements:
            for part, key in [(e, 'from'), (e, 'to')] + ([(e['rotation'], 'origin')] if 'rotation' in e else []):
                part[key] = [round(8 + (c - 8) / k, 5) for c in part[key]]
    return k


def write(assets, module):
    """Every model registered by this module, the plates they use and the shared materials."""
    folder, out = os.path.join(assets, 'textures/model_fx', FOLDER), []
    os.makedirs(folder, exist_ok=True)
    os.makedirs(os.path.join(assets, 'models/model_fx', FOLDER), exist_ok=True)
    img, cells = atlas()
    img.save(os.path.join(folder, 'materials.png'))
    out.append(os.path.join(folder, 'materials.png'))
    wanted = set()
    for (mod, name), fn in MODELS.items():
        if mod != module:
            continue
        made = fn()
        frames = made if isinstance(made, list) else [made]
        first = [(e[0], sorted((f, l if isinstance(l, str) else l[0]) for f, l in e[3].items())) for e in frames[0].elements]
        ready = [to_json(m, cells, img.size) for m in frames]
        enlarge = shrink([elements for elements, _ in ready])
        for i, m in enumerate(frames):
            shape = [(e[0], sorted((f, l if isinstance(l, str) else l[0]) for f, l in e[3].items())) for e in m.elements]
            if shape != first and not getattr(m, 'flip', False):
                raise ValueError(f'{name}_{i}: not the same boxes as the frame before it (set .flip = True if it is never .smooth())')
            elements, used = ready[i]
            wanted |= used - {'0'}
            ref = f'{NAMESPACE}:model_fx/{FOLDER}/'
            textures = {('0' if u == '0' else u): ref + ('materials' if u == '0' else u) for u in sorted(used)}
            textures['particle'] = next(iter(textures.values()))
            path = os.path.join(assets, 'models/model_fx', FOLDER, name + (f'_{i}' if isinstance(made, list) else '') + '.json')
            with open(path, 'w') as f:
                json.dump({'credit': f'Circle Of Inevitability - Eternal Edict: {m.credit} Generated by tools/model_gen/blade_of_fate.',
                           **({'enlarge': enlarge} if enlarge > 1 else {}), 'textures': textures, 'elements': elements}, f, separators=(',', ':'))
            out.append(path)
    for name in sorted(wanted):
        path = os.path.join(folder, name + '.png')
        PLATES[name]().save(path)
        out.append(path)
    return out
