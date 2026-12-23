"""The building set of the Everlasting models: the Second Law's set (../second_law/kit.py: lathe, ball, facing, lid...; behind it
../blade_of_fate/kit.py and sculpt.py) with this pathway's folder and what gates, light and writing need:

    m = Thing('what it is')                         a Sculpt (round 0, front at -Z, feet at y 0; pivot 8, 0, 8 in the game) with
    m.brick(name, lo, hi, look, faces, skip)        a box of the turned frame; faces={'north': another look}. Of a plate each
                                                    side shows the part that lies there when look = Over('@plate', w, h)
    m.relief(name, '@plate', c, w, thick)           a small picture made solid, pixel for pixel, turned with the rest
    m.leaf(name, '@plate', x0, x1, top, low, ...)   a door leaf cut to any outline out of upright strips
    m.arch(name, pts, w, depth, look)               a bar along a bent line (an arch, a rim)
    m.flat(name, '@plate', size, y)                 a picture on the floor, seen from above and below
    m.stand(name, '@plate', c, w, h)                a standing picture, read from the front (mirrored from behind)
    m.feather(...), m.petal(...)                    curved blades

A model is a function under @model returning a Thing or a list of frames. Colours and script: emblems.py; materials and plates:
textures.py. write(assets, only) writes the registered models with the plates they use.
"""
import importlib.util
import json
import math
import os
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
NAMESPACE, FOLDER = 'circle_of_inevitability', 'everlasting'


def _second_law():
    """Its kit under a name of its own. While it loads it must be 'kit', because sculpt.py asks for that."""
    name = 'second_law_kit'
    if name not in sys.modules:
        mine, path = sys.modules.pop('kit', None), list(sys.path)
        spec = importlib.util.spec_from_file_location(name, os.path.join(HERE, '../second_law/kit.py'))
        sys.modules[name] = module = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(module)
        sys.path[:] = path
        sys.modules.pop('kit', None)
        if mine is not None:
            sys.modules['kit'] = mine
    return sys.modules[name]


_law = _second_law()
borrow, _kit, art = _law.borrow, _law._kit, _law.art
material, plate, model, turn, CELL = _law.material, _law.plate, _law.model, _law.turn, _law.CELL
MATERIALS, PLATES, MODELS = _law.MATERIALS, _law.PLATES, _law.MODELS
Sculpt, place, around, unit = _law.Sculpt, _law.place, _law.around, _law.unit
facing, lathe, lid, ball, puff, card = _law.facing, _law.lathe, _law.lid, _law.ball, _law.puff, _law.card


def euler(r):
    return [round(math.degrees(v), 3) for v in (math.atan2(r[2, 1], r[2, 2]), math.asin(max(-1, min(1, -r[2, 0]))), math.atan2(r[1, 0], r[0, 0]))]


class Over:
    """Look of a brick that shows a plate as if it lay over the whole thing: the plate covers x0..x1 (its left = +X) and y0..y1."""

    def __init__(self, pic, x0, x1, y0, y1):
        self.pic, self.x0, self.x1, self.y0, self.y1 = pic, x0, x1, y0, y1

    def part(self, xa, xb, ya, yb):
        u = lambda x: min(1, max(0, (self.x1 - x) / (self.x1 - self.x0)))
        v = lambda y: min(1, max(0, (self.y1 - y) / (self.y1 - self.y0)))
        return u(xb), v(yb), u(xa), v(ya)


class Thing(Sculpt):
    def brick(self, name, lo, hi, look, faces=None, skip=()):
        lo, hi = np.minimum(lo, hi).astype(float), np.maximum(lo, hi).astype(float)
        shown = {}
        for side in ('north', 'south', 'east', 'west', 'up', 'down'):
            if side in skip:
                continue
            at = (faces or {}).get(side, look)
            if isinstance(at, Over):
                u0, v0, u1, v1 = at.part(lo[0], hi[0], lo[1], hi[1])
                px = 1.0 / 64
                at = {'north': (at.pic, u0, v0, u1, v1), 'south': (at.pic, u1, v0, u0, v1), 'east': (at.pic, u0, v0, min(1, u0 + px * 2), v1),
                      'west': (at.pic, max(0, u1 - px * 2), v0, u1, v1), 'up': (at.pic, u0, v0, u1, min(1, v0 + px * 2)),
                      'down': (at.pic, u0, max(0, v1 - px * 2), u1, v1)}[side]
            shown[side] = at
        r = self.now[:3, :3]
        k = float(np.linalg.norm(r[:, 0]))
        c = r @ ((lo + hi) / 2) + self.now[:3, 3] + (8, 0, 8)
        half = np.maximum((hi - lo) * k, .02) / 2
        self.elements.append((name, [round(float(v), 4) for v in c - half], [round(float(v), 4) for v in c + half], shown, ('xyz', euler(r / k), c)))

    def relief(self, name, pic, c, w, thick, cut=110, back=None):
        """Every filled pixel of the plate as deep as 'thick'; its left is +X. Neighbours share no faces."""
        img = _pixels(pic[1:])
        a = img >= cut
        h, n = a.shape
        k, free, count = w / n, a.copy(), 0
        x0, y1 = c[0] + w / 2, c[1] + h * k / 2
        for r in range(h):
            for q in range(n):
                if not free[r, q]:
                    continue
                q1 = q
                while q1 < n and free[r, q1]:
                    q1 += 1
                r1 = r + 1
                while r1 < h and free[r1, q:q1].all():
                    r1 += 1
                free[r:r1, q:q1] = False
                part = lambda qa, ra, qb, rb: (pic, qa / n, ra / h, qb / n, rb / h)
                faces, skip = {'north': part(q, r, q1, r1), 'south': (back or pic,) + part(q1, r, q, r1)[1:]}, []
                for side, hidden, look in (('east', q > 0 and a[r:r1, q - 1].all(), part(q, r, q + 1, r1)), ('west', q1 < n and a[r:r1, q1].all(), part(q1 - 1, r, q1, r1)),
                                           ('up', r > 0 and a[r - 1, q:q1].all(), part(q, r, q1, r + 1)), ('down', r1 < h and a[r1, q:q1].all(), part(q, r1 - 1, q1, r1))):
                    if hidden:
                        skip.append(side)
                    else:
                        faces[side] = look
                self.brick(f'{name}_{count}', (x0 - q1 * k, y1 - r1 * k, c[2] - thick / 2), (x0 - q * k, y1 - r * k, c[2] + thick / 2), pic, faces, skip)
                count += 1

    def leaf(self, name, look, x0, x1, top, low, z0, z1, edge, strips=6):
        """A leaf from x0 to x1 between low(x) and top(x) (numbers or functions), in upright strips. look: an Over."""
        f = lambda v: v if callable(v) else (lambda x: v)
        top, low = f(top), f(low)
        for i in range(strips):
            a, b = x0 + (x1 - x0) * i / strips, x0 + (x1 - x0) * (i + 1) / strips
            mid = (a + b) / 2
            y0, y1 = low(mid), top(mid)
            if y1 - y0 < .3:
                continue
            skip = [s for s, last in (('west', i > 0), ('east', i < strips - 1)) if last and not callable(top) and not callable(low)]
            self.brick(f'{name}_{i}', (a, y0, z0), (b, y1, z1), look, {s: edge for s in ('east', 'west', 'up', 'down')}, skip)

    def arch(self, name, pts, w, depth, look, normal=(0, 0, -1), edge=None, ext=.0):
        """A bar w wide and 'depth' deep along the points."""
        n = len(pts) - 1
        for i in range(n):
            t = (i + .5) / n
            wide = w(t) if callable(w) else w
            p, q = np.array(pts[i], float), np.array(pts[i + 1], float)
            bend = 0.0
            if n > 1:                                                  # long enough to close the outer side of the bend
                near = [np.array(pts[j + 1], float) - np.array(pts[j], float) for j in (max(0, i - 1), min(n - 1, i + 1))]
                bend = max(math.acos(max(-1, min(1, float(unit(v) @ unit(q - p))))) for v in near)
            self.slab(f'{name}_{i}', p, q, wide, depth, normal, look(t) if callable(look) else look, edge, ext=ext + math.tan(bend / 2) * wide / 2)

    def flat(self, name, pic, size, y=.1, x=0.0, z=0.0, both=True):
        self.panel(name, (x, y, z), (0, 0, -1), (0, 1, 0), size, size, pic, (pic, 1, 0, 0, 1) if both else None)

    def stand(self, name, pic, c, w, h, both=True, normal=(0, 0, -1), up=(0, 1, 0), part=(0, 0, 1, 1)):
        u0, v0, u1, v1 = part
        if not pic.startswith('@'):                                    # a material
            self.panel(name, c, up, normal, w, h, pic, pic if both else None)
            return
        self.panel(name, c, up, normal, w, h, (pic, u0, v0, u1, v1), (pic, u1, v0, u0, v1) if both else None)

    def blade(self, name, root, tip, w, normal, look, bend=0.0, parts=3, thick=.0, edge=None, back=True):
        """A long thin plate from root to tip, bent toward its normal by 'bend': feathers, petals, tongues of light. The plate's top is the tip."""
        root, tip, n = np.array(root, float), np.array(tip, float), unit(normal)
        pts = [root + (tip - root) * t + n * bend * 4 * t * (1 - t) for t in np.linspace(0, 1, parts + 1)]
        if isinstance(look, str) and look.startswith('@'):              # sides would show round the picture's empty corners
            thick, edge = 0.0, None
        for i in range(parts):
            a, b = pts[i], pts[i + 1]
            part = (look, 0, 1 - (i + 1) / parts, 1, 1 - i / parts) if isinstance(look, str) and look.startswith('@') else look
            behind = (part[0], part[3], part[2], part[1], part[4]) if isinstance(part, tuple) else part
            along = b - a
            self.panel(f'{name}_{i}', (a + b) / 2, along, n - unit(along) * (unit(along) @ n), w, float(np.linalg.norm(along)) * 1.02, part, behind if back else None, thick, edge)


_seen = {}


def _pixels(name):
    if name not in _seen:
        _seen[name] = np.asarray(PLATES[name]())[..., 3].copy()
    return _seen[name]


def oval(rx, ry, a, b, n, cx=0.0, cy=0.0, z=0.0):
    """Points of an arc in the front plane; degrees, 0 = +X, 90 = up."""
    return [(cx + rx * math.cos(math.radians(a + (b - a) * i / n)), cy + ry * math.sin(math.radians(a + (b - a) * i / n)), z) for i in range(n + 1)]


# ------------------------------------------------------------------ writing

def write(assets, only=()):
    """Every registered model (or those whose name begins with one of 'only') with the plates they use and the shared materials."""
    textures_at, models_at, out = os.path.join(assets, 'textures/model_fx', FOLDER), os.path.join(assets, 'models/model_fx', FOLDER), []
    os.makedirs(textures_at, exist_ok=True)
    os.makedirs(models_at, exist_ok=True)
    mine = {name: fn for (_, name), fn in MODELS.items()}
    if not only:                                                       # what is not made any more goes; what others put here stays: see OWN
        _sweep(textures_at, models_at)
    img, cells = _kit.atlas()
    img.save(os.path.join(textures_at, 'materials.png'))
    out.append(os.path.join(textures_at, 'materials.png'))
    wanted, made_names = set(), []
    for name, fn in mine.items():
        if only and not any(name.startswith(o) for o in only):
            continue
        made = fn()
        frames = made if isinstance(made, list) else [made]
        shape = lambda f: [(e[0], sorted((s, l if isinstance(l, str) else l[0]) for s, l in e[3].items())) for e in f.elements]
        ready = [_kit.to_json(m, cells, img.size) for m in frames]
        enlarge = _kit.shrink([elements for elements, _ in ready])
        for i, m in enumerate(frames):
            if shape(m) != shape(frames[0]) and not getattr(m, 'flip', False):
                raise ValueError(f'{name}_{i}: not the same boxes as the frame before it (set .flip = True if it is never .smooth())')
            elements, used = ready[i]
            wanted |= used - {'0'}
            ref = f'{NAMESPACE}:model_fx/{FOLDER}/'
            pics = {u: ref + ('materials' if u == '0' else u) for u in sorted(used)}
            pics['particle'] = next(iter(pics.values()))
            path = os.path.join(models_at, name + (f'_{i}' if isinstance(made, list) else '') + '.json')
            with open(path, 'w') as f:
                json.dump({'credit': f'Circle Of Inevitability - Everlasting: {m.credit} Generated by tools/model_gen/everlasting.',
                           **({'enlarge': enlarge} if enlarge > 1 else {}), 'textures': pics, 'elements': elements}, f, separators=(',', ':'))
            out.append(path)
            made_names.append(os.path.basename(path))
    for name in sorted(wanted):
        path = os.path.join(textures_at, name + '.png')
        PLATES[name]().save(path)
        out.append(path)
    if not only:
        with open(os.path.join(HERE, OWN), 'w') as f:
            f.write('\n'.join(sorted(os.path.basename(p) for p in out)) + '\n')
    return out


OWN = 'written.txt'                                                    # what the last full run wrote: the next one takes away only that


def _sweep(*folders):
    path = os.path.join(HERE, OWN)
    if not os.path.exists(path):
        return
    with open(path) as f:
        old = set(f.read().split())
    for folder in folders:
        for name in os.listdir(folder):
            if name in old:
                os.remove(os.path.join(folder, name))
