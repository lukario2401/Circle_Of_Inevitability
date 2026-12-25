"""The building set of the Chaos Primogenitor models: the Tail Devourer's set (../tail_devourer/kit.py: tubes, fangs, flaps, frames; behind it
lathe, ball, facing, panels, slabs) with what grows.

    m = Thing('what it is')                              front at -Z, feet at y 0, round 0 (pivot 8, 0, 8 in the game)
    m.leaf(name, root, tip, w, normal, look, ...)        a leaf folded along its rib and bent: two rows of panels, its picture's top is the tip
    m.root(name, pts, r0, r1, look, segs)                a root or a branch through the points, thinner to its end
    m.thorns(name, pts, long, w, count, ...)             thorns along a stem
    m.petals(name, c, normal, r, n, look, open, ...)     a ring of petals round a middle; open 0 shut .. 1 flat .. 1.4 hanging
    m.rose(name, c, normal, r, open)                     a rose: a wound heart and two rings of petals
    m.helix(name, r, y0, y1, turns, w, look, ...)        a thread wound round a body
    through(pts, n)                                      n + 1 points evenly along a smooth curve through the points
    frames(says, n, build)                               n steps of one shape for .frames(n).smooth(): build(m, f)

A model is a function under @model (it goes to models/model_fx/chaos_primogenitor) or, for the later keys, under what shelf('higher') gives
(models/model_fx/chaos_primogenitor/higher): one shelf, one folder, one materials.png. Under @moving(ticks, pieces) a plate is a strip of
pictures the game shows one after another. write(assets, shelf, only) writes a shelf. Colours and materials: textures.py.
"""
import importlib.util
import json
import math
import os
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
NAMESPACE, FOLDER = 'circle_of_inevitability', 'chaos_primogenitor'


def tail(name, kit=None):
    """A script of ../tail_devourer under a name of its own, so that its 'kit' and ours never meet. kit: which one it gets when it asks for 'kit'."""
    alias = 'tail_devourer_' + name
    if alias not in sys.modules:
        path, mine = list(sys.path), {k: sys.modules.pop(k, None) for k in ('kit', 'textures')}
        if kit is not None:
            sys.modules['kit'] = kit
        if alias != 'tail_devourer_textures' and 'tail_devourer_textures' in sys.modules:   # and its own textures, not ours
            sys.modules['textures'] = sys.modules['tail_devourer_textures']
        spec = importlib.util.spec_from_file_location(alias, os.path.join(HERE, '../tail_devourer', name + '.py'))
        sys.modules[alias] = module = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(module)
        sys.path[:] = path
        for k, was in mine.items():
            sys.modules.pop(k, None)
            if was is not None:
                sys.modules[k] = was
    return sys.modules[alias]


_tail = tail('kit')
borrow, _kit, art = _tail.borrow, _tail._kit, _tail.art
material, plate, turn, CELL = _tail.material, _tail.plate, _tail.turn, _tail.CELL
MATERIALS, PLATES = _tail.MATERIALS, _tail.PLATES
place, around, unit, facing = _tail.place, _tail.around, _tail.unit, _tail.facing
lathe, lid, ball, puff, card, oval, Over, rib = _tail.lathe, _tail.lid, _tail.ball, _tail.puff, _tail.card, _tail.oval, _tail.Over, _tail.rib

_kept = set(MATERIALS), set(PLATES)
paints = tail('textures', _tail)                                       # its brushes (ramp, soft_noise, mix...); its materials are not ours
for _name in set(MATERIALS) - _kept[0]:
    del MATERIALS[_name]
for _name in set(PLATES) - _kept[1]:
    del PLATES[_name]

SHELVES, MOVES = {}, {}
V = np.array
TAU = math.tau


def shelf(name=''):
    """The decorator of the models that go into models/model_fx/chaos_primogenitor/NAME."""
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


# ------------------------------------------------------------------ lines

def through(pts, n):
    """n + 1 points evenly along a smooth curve through the points."""
    fine = V(art.smooth([tuple(p) for p in pts], 12), float)
    far = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(fine, axis=0), axis=1))])
    at = np.linspace(0, far[-1], n + 1)
    return [V([np.interp(a, far, fine[:, i]) for i in range(3)]) for a in at]


def grown(pts, t):
    """The first part (0..1) of a line, with as many points as before: what is still growing."""
    pts = V(pts, float)
    at, k = np.linspace(0, max(1e-3, t), len(pts)), np.linspace(0, 1, len(pts))
    return [V([np.interp(a, k, pts[:, i]) for i in range(3)]) for a in at]


def ease(a, b, x):
    x = max(0.0, min(1.0, (x - a) / (b - a)))
    return x * x * (3 - 2 * x)


class Thing(_tail.Thing):
    def leaf(self, name, root, tip, w, normal, look, bend=0.0, fold=22.0, parts=2, back=None, tilt=0.0):
        """From its stalk to its tip; bent toward 'normal' by so much, its halves folded up by 'fold' degrees. back: the picture of its underside.
        Its picture shows the whole leaf, tip above, rib in the middle; what is empty in it cuts its outline."""
        root, tip, n = V(root, float), V(tip, float), unit(normal)
        way = tip - root
        n = unit(n - unit(way) * (unit(way) @ n))
        if tilt:
            n = n * math.cos(math.radians(tilt)) + np.cross(unit(way), n) * math.sin(math.radians(tilt))
        pts = [root + way * t + n * bend * 4 * t * (1 - t) for t in np.linspace(0, 1, parts + 1)]
        c, s = math.cos(math.radians(fold)), math.sin(math.radians(fold))
        under = back or look
        for i in range(parts):
            a, b = pts[i], pts[i + 1]
            along, long = unit(b - a), float(np.linalg.norm(b - a))
            m = unit(n - along * (along @ n))
            right = np.cross(along, m)
            v0, v1 = 1 - (i + 1) / parts, 1 - i / parts
            for e in (-1, 1):
                mid = (a + b) / 2 + right * e * w / 4 * c + m * w / 4 * s
                u0, u1 = (0, .5) if e < 0 else (.5, 1)
                self.panel(f'{name}_{i}{"lr"[e > 0]}', mid, along, m * c - right * e * s, w / 2 * 1.02, long * 1.03, (look, u0, v0, u1, v1) if look[0] == '@' else look, (under, u1, v0, u0, v1) if under[0] == '@' else under)

    def root(self, name, pts, r0, r1=.15, look='@root_skin', segs=5, squash=1.0, n=None, ends=True, power=1.0):
        """Round and bent, r0 wide where it begins and r1 at its end. n: that many pieces on a smooth curve through the points."""
        if n:
            pts = through(pts, n)
        self.tube(name, pts, lambda t: r0 + (r1 - r0) * t ** power, look, segs, up=(.13, 1, .31), squash=squash, ends=ends)

    def thorns(self, name, pts, long, w, count, look='@thorn', seed=0, start=.1, stop=.95, r=.0, lean=.35, parts=1):
        """Along a stem: each stands off it to another side, leaning to its end."""
        rnd, pts = np.random.RandomState(seed), V(pts, float)
        k = np.linspace(0, 1, len(pts))
        for i in range(count):
            t = start + (stop - start) * (i + .3 + rnd.rand() * .4) / count
            at = V([np.interp(t, k, pts[:, j]) for j in range(3)])
            way = unit(V([np.interp(min(1, t + .05), k, pts[:, j]) - np.interp(max(0, t - .05), k, pts[:, j]) for j in range(3)]))
            a = i * 2.4 + rnd.rand()
            side = unit(np.cross(way, (.2, .3, 1)))
            out = side * math.cos(a) + np.cross(way, side) * math.sin(a)
            size = .8 + rnd.rand() * .4
            self.panel_thorn(f'{name}{i}', at + out * r, unit(out + way * lean), long * size, w * size, look)

    def panel_thorn(self, name, at, way, long, w, look):
        """A thorn: two crossed little sheets with its picture (cheap: they come by the dozen)."""
        way = unit(way)
        side = unit(np.cross(way, (.1, 1, .2) if abs(way[1]) < .9 else (1, 0, 0)))
        for i, n in enumerate((side, np.cross(way, side))):
            self.panel(f'{name}{i}', at + way * long / 2, way, n, w, long, look, look)

    def petals(self, name, c, normal, r, n, look, open_=.6, w=None, cup=.25, seed=0, parts=2, fold=14.0, back=None, spin=0.0, base=.08):
        """A ring of petals round c. open: 0 standing shut .. 1 flat .. more: hanging back."""
        rnd = np.random.RandomState(seed)
        nn = unit(normal)
        x = unit(np.cross(nn, (.12, .1, 1) if abs(nn[2]) < .9 else (0, 1, 0)))
        z = np.cross(x, nn)
        w = w or r * 2.4 / n * 1.5
        for i in range(n):
            a = TAU * i / n + spin + (rnd.rand() - .5) * .25
            out = x * math.cos(a) + z * math.sin(a)
            q = math.radians(90 * min(1.6, open_) * (.94 + .12 * rnd.rand()))
            way = nn * math.cos(q) + out * math.sin(q)
            normal_ = nn * math.sin(q) - out * math.cos(q)
            root = V(c, float) + out * r * base
            self.leaf(f'{name}{i}', root, root + way * r * (.93 + .14 * rnd.rand()), w, normal_, look, bend=-r * cup * .5, fold=fold, parts=parts, back=back)

    def rose(self, name, c, normal, r, open_=1.0, look='@petal_rose', heart='rose_deep', seed=0, sepals=True, parts=2):
        """A rose of radius r: open 0 a bud .. 1 in bloom. The number of its pieces is always the same."""
        nn = unit(normal)
        c = V(c, float)
        with self.turned(facing(c, nn, seed * 40)):
            k = r * (.34 + .12 * open_)
            lathe(self, name + '_h', [(k * .45, r * .78), (k * .95, r * .62), (k * 1.05, r * .3), (k * .6, r * .02)], heart, 5)
            lid(self, name + '_t', (0, r * .78, 0), k * .45, heart, segs=5)
        self.petals(name + '_a', c + nn * r * .06, nn, r * .92, 4, look, .16 + .3 * open_, w=r * 1.05, cup=.7, seed=seed, fold=26, parts=parts)
        self.petals(name + '_b', c, nn, r * 1.08, 5, look, .22 + .62 * open_, w=r * 1.12, cup=.45, seed=seed + 1, fold=18, spin=.6, parts=parts)
        if sepals:
            self.petals(name + '_s', c - nn * r * .1, nn, r * .8, 4, '@leaf_rose', .5 + .75 * open_, w=r * .4, cup=.2, seed=seed + 2, parts=1, spin=.3)

    def helix(self, name, r, y0, y1, turns, w, look, steps=10, start=0.0, wobble=0.0, seed=0, squash=1.0):
        """A thread round the up axis. r, w: numbers or functions of 0..1 along it."""
        rnd = np.random.RandomState(seed)
        n = int(turns * steps)
        pts = []
        for i in range(n + 1):
            t = i / n
            k = (r(t) if callable(r) else r) * (1 + wobble * (rnd.rand() - .5))
            a = start + t * turns * TAU
            pts.append(V((k * math.sin(a), y0 + (y1 - y0) * t + wobble * (rnd.rand() - .5) * 1.5, -k * squash * math.cos(a))))
        self.thread(name, pts, w, look, normal=(.1, 1, .1))


def frames(says, n, build):
    out, hints = [], {}
    for f in range(n):
        m = Thing(says, hints)
        build(m, f)
        out.append(m)
    return out


# ------------------------------------------------------------------ writing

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
        if only and not any(title == o[1:] if o.startswith('=') else title.startswith(o) or o.startswith(title + '_') for o in only):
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
                json.dump({'credit': f'Circle Of Inevitability - Chaos Primogenitor: {m.credit} Generated by tools/model_gen/chaos_primogenitor.',
                           **({'enlarge': enlarge} if enlarge > 1 else {}), 'textures': pics, 'elements': elements}, f, separators=(',', ':'))
            out.append(path)
        print(f'  {folder}/{title}: {len(steps[0].elements)} pieces' + (f' x {len(steps)}' if len(steps) > 1 else ''))
    for pic in sorted(wanted):
        path, made = os.path.join(textures_at, pic + '.png'), PLATES[pic]()
        made.save(path)
        out.append(path)
        if pic in MOVES:
            ticks, smooth, n = MOVES[pic]
            with open(path + '.mcmeta', 'w') as f:
                json.dump({'animation': {'frametime': ticks, 'interpolate': smooth, 'width': made.width, 'height': made.height // n}}, f)
            out.append(path + '.mcmeta')
    return out
