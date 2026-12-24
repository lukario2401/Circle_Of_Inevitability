"""The building set of the Tail Devourer models: the Everlasting's set (../everlasting/kit.py: bricks, reliefs, arches, blades; behind it lathe,
ball, facing, lid, tube, skin...) with teeth, and with folders of its own.

    m = Thing('what it is')                              front at -Z, feet at y 0, round 0 (pivot 8, 0, 8 in the game)
    m.fang(name, root, way, long, w, ...)                a tooth: four leaning faces that meet in a point, bent by 'curl'
    m.teeth(name, places, long, w, ...)                  a whole uneven row of them; places: [(root, way, out)]
    m.flap(name, grid, look, ...)                        a skin over rows of points that is open at its sides (a lip, a cloth, a cheek)
    m.tube(name, pts, r, look, segs)                     a round thing along any bent line (a lip, a tail, a pipe); r also a function of 0..1
    frames(says, n, build)                               n steps of one shape for .frames(n).smooth(): build(m, f)

A model is a function under @model (it goes to models/model_fx/tail_devourer) or, for the later keys, under what shelf('higher') gives
(models/model_fx/tail_devourer/higher): one shelf, one folder, one materials.png. Under @moving(ticks, pieces) a plate is a strip of
pictures the game shows one after another. write(assets, shelf, only) writes a shelf. Colours and materials: textures.py.
"""
import importlib.util
import json
import math
import os
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
NAMESPACE, FOLDER = 'circle_of_inevitability', 'tail_devourer'


def _borrowed(folder, name, alias):
    """A script of another pathway under a name of its own, so that its 'kit' and ours never meet."""
    if alias not in sys.modules:
        mine, path = sys.modules.pop('kit', None), list(sys.path)
        spec = importlib.util.spec_from_file_location(alias, os.path.join(HERE, '..', folder, name + '.py'))
        sys.modules[alias] = module = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(module)
        sys.path[:] = path
        sys.modules.pop('kit', None)
        if mine is not None:
            sys.modules['kit'] = mine
    return sys.modules[alias]


_ever = _borrowed('everlasting', 'kit', 'everlasting_kit')
borrow, _kit, art = _ever.borrow, _ever._kit, _ever.art
material, plate, turn, CELL = _ever.material, _ever.plate, _ever.turn, _ever.CELL
MATERIALS, PLATES = _ever.MATERIALS, _ever.PLATES
Sculpt, place, around, unit, facing = _ever.Sculpt, _ever.place, _ever.around, _ever.unit, _ever.facing
lathe, lid, ball, puff, card, oval, Over = _ever.lathe, _ever.lid, _ever.ball, _ever.puff, _ever.card, _ever.oval, _ever.Over

SHELVES, MOVES = {}, {}
V = np.array


def shelf(name=''):
    """The decorator of the models that go into models/model_fx/tail_devourer/NAME."""
    def model(fn):
        SHELVES.setdefault(name, {})[fn.__name__.rstrip('_')] = fn
        return fn
    return model


model = shelf()


def named(name, fn, register=model):
    """The same for one of a series, made in a loop."""
    fn.__name__ = name
    return register(fn)


def moving(ticks, pieces, smooth=True):
    """Over a function that returns a strip of so many equal pictures, one under the other, each shown for so many ticks."""
    def mark(fn):
        MOVES[fn.__name__] = (ticks, smooth, pieces)
        return plate(fn)
    return mark


# ------------------------------------------------------------------ teeth

def taper(t):
    """How wide a tooth still is, t from its root (0) to its tip (1). The picture (textures.fang) has the same outline."""
    return max(0.0, 1 - max(0.0, t)) ** .72


class Thing(_ever.Thing):
    def panel(self, name, c, up, facing_, *more, **named):
        up = unit(up)
        if abs(up[0]) > .9999:                                         # exactly along x the angles of a turn cannot be read back
            up = up + (0, .004, .004)
        return super().panel(name, c, up, facing_, *more, **named)

    def fang(self, name, root, way, long, w, look='@fang', curl=(0, 0, 0), parts=2, spin=0.0, thick=1.0):
        """From its root along 'way', its tip moved by 'curl'. thick: how deep against its width."""
        root, way, curl = V(root, float), unit(way), V(curl, float)
        side = np.cross(way, (0, 0, 1) if abs(way[2]) < .9 else (0, 1, 0))
        x = unit(side)
        z = np.cross(x, way)
        a = math.radians(spin)
        x, z = x * math.cos(a) + z * math.sin(a), z * math.cos(a) - x * math.sin(a)
        mid = lambda t: root + way * long * t + curl * t * t
        for i, (d, half, wide) in enumerate(((x, w / 2, w * thick), (z, w * thick / 2, w), (-x, w / 2, w * thick), (-z, w * thick / 2, w))):
            for j in range(parts):
                a_, b_ = j / parts, (j + 1) / parts
                p, q = mid(a_) + d * half * taper(a_), mid(b_) + d * half * taper(b_)
                self.panel(f'{name}_{i}{j}', (p + q) / 2, q - p, d - unit(q - p) * (unit(q - p) @ d), wide * 1.04, float(np.linalg.norm(q - p)) * 1.03,
                           (look, 0, 1 - b_, 1, 1 - a_))

    def teeth(self, name, places, long, w, look='@fang', seed=0, uneven=.25, lean=.12, curl=.0, parts=2, gone=()):
        """A row. places: [(root, way, out)], 'out' away from the mouth's middle. long, w: numbers or functions of 0..1 along the row.
        gone: these stand broken: a short stump."""
        rnd, n = np.random.RandomState(seed), len(places)
        for i, (root, way, out) in enumerate(places):
            t = i / max(1, n - 1)
            k = 1 + (rnd.rand() - .5) * 2 * uneven
            a, b, c = rnd.rand() - .5, rnd.rand() - .5, rnd.rand()
            l, wide = (long(t) if callable(long) else long) * k, (w(t) if callable(w) else w) * (1 + (k - 1) * .4)
            side = np.cross(way, out)
            if i in gone:
                l *= .42
            self.fang(f'{name}{i}', root, unit(V(way, float) + V(out, float) * b * lean * 2 + side * a * lean * 2), l, wide, look, V(out, float) * -curl * l, parts, spin=a * 40)

    # -------------------------------------------------------------- open skins and bent tubes

    def flap(self, name, grid, look, back=None, lap=1.03, flip=False):
        """grid: rows of points, the top row first; seen from outside a row runs to the right. Its two sides stay open."""
        self.skin(name, grid, look, closed=False, back=back, lap=lap, flip=flip)

    def tube(self, name, pts, r, look, segs=6, up=(0, 1, 0), squash=1.0, ends=True, lap=1.06):
        """Round (squash: flatter along 'up') along a bent line. look: a plate goes once round it (u) and along it (v)."""
        pts, n = [V(p, float) for p in pts], len(pts)
        grid = []
        for i, p in enumerate(pts):
            way = unit(pts[max(0, i - 1)] - pts[min(n - 1, i + 1)])
            x = np.cross(V(up, float), way)
            x = unit(x if np.linalg.norm(x) > 1e-3 else np.cross((0, 0, 1), way))
            y = np.cross(way, x)
            k = r(i / (n - 1)) if callable(r) else r
            grid.append([p + (x * math.cos(b) + y * squash * math.sin(b)) * k for b in (-math.tau * s / segs for s in range(segs))])
        self.skin(name, grid, look, lap=lap)
        if ends:
            cap = look if not look.startswith('@') else (look, .3, .3, .6, .6)
            for tag, row, way in (('_a', 0, pts[0] - pts[1]), ('_z', n - 1, pts[-1] - pts[-2])):
                k = float(np.linalg.norm(grid[row][0] - pts[row]))
                if k > .05:
                    lid(self, name + tag, pts[row], k, cap, way, segs)


def frames(says, n, build):
    out, hints = [], {}
    for f in range(n):
        m = Thing(says, hints)
        build(m, f)
        out.append(m)
    return out


def rib(rows, cols, at):
    """A grid of points: at(row 0..1, col 0..1)."""
    return [[V(at(r / (rows - 1), c / (cols - 1)), float) for c in range(cols)] for r in range(rows)]


# ------------------------------------------------------------------ writing

def _plate(name):
    return PLATES[name]()


def write(assets, name='', only=()):
    """A shelf: every model (or those whose name begins with one of 'only') with the plates they use and the shared materials."""
    folder = FOLDER + ('/' + name if name else '')
    textures_at, models_at, out = os.path.join(assets, 'textures/model_fx', folder), os.path.join(assets, 'models/model_fx', folder), []
    os.makedirs(textures_at, exist_ok=True)
    os.makedirs(models_at, exist_ok=True)
    if not only:                                                       # what is not made any more goes
        for old in (textures_at, models_at):
            for f in os.listdir(old):
                if f.endswith(('.json', '.png', '.mcmeta')):
                    os.remove(os.path.join(old, f))
    img, cells = _kit.atlas()
    img.save(os.path.join(textures_at, 'materials.png'))
    out.append(os.path.join(textures_at, 'materials.png'))
    wanted, ref = set(), f'{NAMESPACE}:model_fx/{folder}/'
    for title, fn in SHELVES.get(name, {}).items():
        if only and not any(title.startswith(o) or o.startswith(title + '_') for o in only):
            continue
        made = fn()
        steps = made if isinstance(made, list) else [made]
        shape = lambda f: [(e[0], sorted((s, l if isinstance(l, str) else l[0]) for s, l in e[3].items())) for e in f.elements]
        ready = [_kit.to_json(m, cells, img.size) for m in steps]
        enlarge = _kit.shrink([elements for elements, _ in ready])
        for i, m in enumerate(steps):
            if shape(m) != shape(steps[0]) and not getattr(m, 'flip', False):
                raise ValueError(f'{title}_{i}: not the same boxes as the frame before it (set .flip = True if it is never .smooth())')
            elements, used = ready[i]
            wanted |= used - {'0'}
            pics = {u: ref + ('materials' if u == '0' else u) for u in sorted(used)}
            pics['particle'] = next(iter(pics.values()))
            path = os.path.join(models_at, title + (f'_{i}' if isinstance(made, list) else '') + '.json')
            with open(path, 'w') as f:
                json.dump({'credit': f'Circle Of Inevitability - Tail Devourer: {m.credit} Generated by tools/model_gen/tail_devourer.',
                           **({'enlarge': enlarge} if enlarge > 1 else {}), 'textures': pics, 'elements': elements}, f, separators=(',', ':'))
            out.append(path)
    for pic in sorted(wanted):
        path, made = os.path.join(textures_at, pic + '.png'), _plate(pic)
        made.save(path)
        out.append(path)
        if pic in MOVES:
            ticks, smooth, n = MOVES[pic]
            with open(path + '.mcmeta', 'w') as f:
                json.dump({'animation': {'frametime': ticks, 'interpolate': smooth, 'width': made.width, 'height': made.height // n}}, f)
            out.append(path + '.mcmeta')
    return out
