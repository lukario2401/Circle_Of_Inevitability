"""The building set of the Patriarch models: the Chaos Primogenitor's set (../chaos_primogenitor/kit.py: tubes, leaves, petals, roses,
flaps; behind it lathe, ball, panels, slabs, reliefs) with what a tree that wants things needs.

    m = Thing('what it is')                              front at -Z, feet at y 0, round 0 (pivot 8, 0, 8 in the game), 16 = 1 block
    m.limb(name, pts, r0, r1, look)                      a trunk, branch, arm or root through the points
    m.crown(name, c, r, leaf)                            a head of leaves: a dark solid middle with sprays round it
    m.face(name, c, w, h, look, eyes=, mouth=)           a sculpted face (brow, nose, lips, lids), looking to the front
    m.badge(name, '@plate', c, w, thick)                 a picture made solid, pixel for pixel
    m.hang(name, top, long, what)                        a thread with something on its end
    frames(says, n, build)                               n steps of one shape for .frames(n).smooth(): build(m, f)

A model is a function under what shelf('NAME') gives: it goes to models/model_fx/patriarch/NAME. write(assets, shelf, only) writes a shelf.
Colours and materials: textures.py.
"""
import importlib.util
import json
import math
import os
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
NAMESPACE, FOLDER = 'circle_of_inevitability', 'patriarch'


def _chaos():
    """The Chaos Primogenitor's kit under a name of its own, so that its 'kit' and ours never meet."""
    alias = 'chaos_primogenitor_kit'
    if alias not in sys.modules:
        mine, path = sys.modules.pop('kit', None), list(sys.path)
        spec = importlib.util.spec_from_file_location(alias, os.path.join(HERE, '../chaos_primogenitor/kit.py'))
        sys.modules[alias] = module = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(module)
        sys.path[:] = path
        sys.modules.pop('kit', None)
        if mine is not None:
            sys.modules['kit'] = mine
    return sys.modules[alias]


_chaos_kit = _chaos()
borrow, _kit, art = _chaos_kit.borrow, _chaos_kit._kit, _chaos_kit.art
material, plate, turn, CELL = _chaos_kit.material, _chaos_kit.plate, _chaos_kit.turn, _chaos_kit.CELL
MATERIALS, PLATES = _chaos_kit.MATERIALS, _chaos_kit.PLATES
place, around, unit, facing = _chaos_kit.place, _chaos_kit.around, _chaos_kit.unit, _chaos_kit.facing
lathe, lid, ball, puff, oval = _chaos_kit.lathe, _chaos_kit.lid, _chaos_kit.ball, _chaos_kit.puff, _chaos_kit.oval
through, ease, paints = _chaos_kit.through, _chaos_kit.ease, _chaos_kit.paints

SHELVES, MOVES = {}, {}
V = np.array
TAU = math.tau


def shelf(name):
    """The decorator of the models that go into models/model_fx/patriarch/NAME."""
    def model(fn):
        SHELVES.setdefault(name, {})[fn.__name__.rstrip('_')] = fn
        return fn
    return model


def add(register, name, fn):
    """One of a series, made in a loop (a table of desires, trees, roles...)."""
    fn.__name__ = name
    return register(fn)


def moving(ticks, pieces, smooth=True):
    """Over a function that returns a strip of so many equal pictures, one under the other, each shown for so many ticks."""
    def mark(fn):
        MOVES[fn.__name__] = (ticks, smooth, pieces)
        return plate(fn)
    return mark


def lerp(a, b, t):
    return a + (b - a) * t


class Thing(_chaos_kit.Thing):
    def fang(self, name, root, way, long, w, look='@fang', curl=(0, 0, 0), parts=2, spin=0.0, thick=1.0):
        """A point from its root along 'way', its tip moved by 'curl'. Of a material it is a solid cone, of a plate four leaning faces."""
        if look.startswith('@'):
            return super().fang(name, root, way, long, w, look, curl, parts, spin, thick)
        root, way, curl = V(root, float), unit(way), V(curl, float)
        pts = [root + way * long * t + curl * t * t for t in (i / parts for i in range(parts + 1))]
        axis = unit(pts[-1] - pts[0])
        x = unit(np.cross(axis, (.17, 1, .29) if abs(axis[1]) < .9 else (1, 0, .2)))
        y = np.cross(axis, x)
        grid = []
        for i, p in enumerate(pts[::-1]):                                # the tip first: a skin's top row
            r = max(.03, w / 2 * (1 - (1 - i / parts)) ** .8)
            grid.append([p + (x * math.cos(b) + y * thick * math.sin(b)) * r for b in (math.tau * k / 4 for k in range(4))])
        self.skin(name, grid, look, lap=1.04, fit=.55)

    def limb(self, name, pts, r0, r1=.3, look='bark', segs=7, n=None, power=1.0, ends=True, squash=1.0):
        """Round and bent, r0 wide where it begins and r1 at its end. n: that many pieces on a smooth curve through the points."""
        self.root(name, pts, r0, r1, look, segs, squash=squash, n=n, ends=ends, power=power)

    def crown(self, name, c, r, leaf='@leaf_oak', core='leaf_dark', sprays=14, seed=0, tall=.8, size=1.0, sway=0.0):
        """A head of leaves about r wide round c. sway: the sprays turned by so much (radians), for frames."""
        rnd, c = np.random.RandomState(seed), V(c, float)
        ball(self, name + '_c', tuple(c), r * .62, core, 7, 4, .18, seed, tall)
        for i in range(sprays):
            y = 1 - 2 * (i + .5) / sprays
            a = i * 2.39996 + sway * (1 if i % 2 else .5)
            d = V((math.cos(a) * math.sqrt(1 - y * y), y * tall, math.sin(a) * math.sqrt(1 - y * y)))
            at = c + d * r * (.72 + .16 * rnd.rand())
            up = unit(np.cross(d, (.3, 1, .2)) + (0, .6, 0))
            w = r * (.86 + .3 * rnd.rand()) * size
            self.panel(f'{name}_s{i}', at, up, unit(d + (rnd.rand(3) - .5) * .5), w, w, leaf, leaf)
            if i % 2:                                                   # one across it, so no side is ever bare
                self.panel(f'{name}_x{i}', at - d * r * .08, up, unit(np.cross(d, up)), w * .8, w * .8, leaf, leaf)

    def face(self, name, c, w, h, look='face_wood', eyes='closed', mouth='rest', lid_look=None, lips=None, brows=None, turn_=0.0, cols=8, rows=11, deep=None):
        """A sculpted face w wide and h high round c, looking to -Z. eyes: 'closed', 'open' or 'hollow'. mouth: 'rest', 'open' or 'smile'."""
        c = V(c, float)
        deep = deep if deep is not None else w * .42

        def z(u, v):                                                    # u -1..1 to the right as seen, v -1 (chin) .. 1 (brow)
            au = abs(u)
            out = math.sqrt(max(0, 1 - (au * .92) ** 2)) * math.sqrt(max(0, 1 - (v * .78) ** 2))
            out += .34 * math.exp(-(u / .16) ** 2) * ease(.42, -.2, v) * ease(-.34, -.22, v)          # the nose
            out -= .2 * math.exp(-((au - .42) / .2) ** 2 - ((v - .2) / .15) ** 2)                      # the sockets
            out += .13 * math.exp(-((au - .4) / .34) ** 2 - ((v - .42) / .1) ** 2)                     # the brow
            out += .1 * math.exp(-(u / .3) ** 2 - ((v + .5) / .1) ** 2)                               # the lips
            out += .1 * math.exp(-(u / .26) ** 2 - ((v + .86) / .12) ** 2)                            # the chin
            return out

        def at(u, v):
            narrow = 1 - .34 * ease(.1, -1, v) - .1 * ease(.6, 1, v)
            return c + V((-u * w / 2 * narrow, v * h / 2, -z(u, v) * deep))
        with self.turned(place((0, 0, 0), y=turn_, about=tuple(c))):
            grid = [[at(-1 + 2 * j / cols, 1 - 2 * i / rows) for j in range(cols + 1)] for i in range(rows + 1)]
            self.skin(name + '_f', grid, look, closed=False, lap=1.08, lap_h=1.08)
            for e in (-1, 1):
                eye = at(e * .42, .2)
                fwd = V((0, 0, -deep * .1))
                lid_ = lid_look or 'face_shade'
                if eyes == 'closed':
                    self.thread(f'{name}_lid{e}', [at(e * .66, .2) + fwd, at(e * .42, .14) + fwd, at(e * .18, .2) + fwd], h * .035, 'face_line')
                    self.thread(f'{name}_top{e}', [at(e * .68, .26) + fwd * .8, at(e * .42, .29) + fwd * 1.3, at(e * .16, .26) + fwd * .8], h * .045, lid_)
                elif eyes == 'open':
                    self.panel(f'{name}_eye{e}', eye + fwd * 1.2, (0, 1, 0), (0, 0, -1), w * .2, h * .11, '@eye_bright')
                    self.thread(f'{name}_top{e}', [at(e * .68, .24) + fwd, at(e * .42, .33) + fwd * 1.5, at(e * .16, .24) + fwd], h * .04, lid_)
                else:
                    self.panel(f'{name}_eye{e}', eye + fwd * 1.1, (0, 1, 0), (0, 0, -1), w * .24, h * .14, '@hollow')
                if brows:
                    self.thread(f'{name}_brow{e}', [at(e * .72, .4) + fwd, at(e * .44, .47) + fwd * 1.2, at(e * .14, .4) + fwd], h * .045, brows)
            lip = lips or 'face_shade'
            f = V((0, 0, -deep * .12))
            gap = .11 if mouth == 'open' else 0
            corner = .06 if mouth == 'smile' else -.02
            self.thread(f'{name}_lipu', [at(-.3, -.5 + corner) + f, at(-.1, -.46) + f, at(0, -.48) + f, at(.1, -.46) + f, at(.3, -.5 + corner) + f], h * .034, lip)
            self.thread(f'{name}_lipl', [at(-.28, -.52 + corner) + f, at(-.1, -.57 - gap) + f, at(0, -.575 - gap) + f, at(.1, -.57 - gap) + f, at(.28, -.52 + corner) + f], h * .045, lip)
            self.panel(f'{name}_mouth', at(0, -.52 - gap / 2) + f * .6, (0, 1, 0), (0, 0, -1), w * .24, h * (.015 + gap * .48), 'face_line')

    def badge(self, name, pic, c, w, thick=1.6, back=None):
        """A picture made solid, pixel for pixel, seen from both sides."""
        self.relief(name, pic, c, w, thick, back=back)

    def ring_of(self, name, c, r, w, deep, look, segs=16, tilt=(0, 1, 0), a0=0.0, a1=1.0):
        """A band round c, lying across 'tilt'. a0..a1: only that part of the circle (turns)."""
        n = unit(tilt)
        x = unit(np.cross(n, (0, 0, 1) if abs(n[2]) < .9 else (1, 0, 0)))
        z = np.cross(x, n)
        c = V(c, float)
        many = max(1, round(segs * (a1 - a0)))
        if abs(n[2]) > .9:                                              # facing front: 'w' is the width one sees
            w, deep = deep, w
        for i in range(many):
            a, b = a0 + (a1 - a0) * i / many, a0 + (a1 - a0) * (i + 1) / many
            p = c + (x * math.cos(a * TAU) + z * math.sin(a * TAU)) * r
            q = c + (x * math.cos(b * TAU) + z * math.sin(b * TAU)) * r
            out = unit((p + q) / 2 - c)
            self.slab(f'{name}_{i}', p, q, w, deep, out, look, ext=r * .06 * 16 / max(8, segs))

    def hang(self, name, top, long, what, size=3.0, thread='string', sway=0.0):
        """A thread from 'top' with a picture or a small solid thing on its end. what: '@plate' or a function of (m, name, at)."""
        top = V(top, float)
        end = top + V((math.sin(sway) * long, -math.cos(sway) * long, 0))
        self.thread(name + '_t', [top, end], max(.25, size * .09), thread)
        at = end + V((0, -size * .45, 0))
        if callable(what):
            what(self, name, at)
        else:
            self.panel(name + '_a', at, (0, 1, 0), (0, 0, -1), size, size, what, (what, 1, 0, 0, 1))
            self.panel(name + '_b', at, (0, 1, 0), (-1, 0, 0), size * .7, size * .9, what, (what, 1, 0, 0, 1))


def frames(says, n, build):
    out, hints = [], {}
    for f in range(n):
        m = Thing(says, hints)
        build(m, f)
        out.append(m)
    return out


# ------------------------------------------------------------------ writing

CATALOG = 'patriarch_models.txt'                                       # in the assets folder: what there is, for the game
SHELF_ORDER = ('street', 'stage', 'grove', 'ends', 'heart', 'forms')


def _catalog(assets):
    path = os.path.join(assets, CATALOG)
    if not os.path.exists(path):
        return {}
    with open(path) as f:
        return {row[0]: tuple(row[1:]) for row in (line.split() for line in f) if row and row[0] != '#'}


def _bounds(ready, enlarge):
    """Width, height, depth and lowest point in blocks, over all frames (the boxes as they stand before their own turns)."""
    boxes = [e for elements, _ in ready for e in elements]
    lo = [min(min(e['from'][i], e['to'][i]) for e in boxes) for i in range(3)]
    hi = [max(max(e['from'][i], e['to'][i]) for e in boxes) for i in range(3)]
    size = [round((hi[i] - lo[i]) * enlarge / 16, 2) for i in range(3)]
    return (*size, round((8 + (lo[1] - 8) * enlarge) / 16, 2))       # 'enlarge' grows round (8, 8, 8); the pivot is at y 0

def write(assets, name, only=()):
    """A shelf: every model (or those whose name begins with one of 'only', =name: only that) with its plates and the shared materials."""
    folder = FOLDER + '/' + name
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
    wanted, ref = set(), f'{NAMESPACE}:model_fx/{folder}/'
    listed = _catalog(assets)
    if not only:
        listed = {t: line for t, line in listed.items() if line[0] != name}
    for title, fn in SHELVES.get(name, {}).items():
        if only and not any(title == o[1:] if o.startswith('=') else title.startswith(o) for o in only):
            continue
        made = fn()
        steps = made if isinstance(made, list) else [made]
        shape = lambda f: [(e[0], sorted((s, l if isinstance(l, str) else l[0]) for s, l in e[3].items())) for e in f.elements]
        for i, m in enumerate(steps):
            if shape(m) != shape(steps[0]) and not getattr(steps[0], 'flip', False):
                a, b = shape(steps[0]), shape(m)
                first = next((x for x, y in zip(a, b) if x != y), (len(a), len(b)))
                raise ValueError(f'{title}_{i}: not the same boxes as the frame before it: {first}')
        ready = [_kit.to_json(m, cells, img.size) for m in steps]
        enlarge = _kit.shrink([elements for elements, _ in ready])
        for i, m in enumerate(steps):
            elements, used = ready[i]
            wanted |= used - {'0'}
            pics = {u: ref + ('materials' if u == '0' else u) for u in sorted(used)}
            pics['particle'] = next(iter(pics.values()))
            path = os.path.join(models_at, title + (f'_{i}' if isinstance(made, list) else '') + '.json')
            with open(path, 'w') as f:
                json.dump({'credit': f'Circle Of Inevitability - Patriarch: {m.credit} Generated by tools/model_gen/patriarch.',
                           **({'enlarge': enlarge} if enlarge > 1 else {}), 'textures': pics, 'elements': elements}, f, separators=(',', ':'))
            out.append(path)
        if title in listed and listed[title][0] != name:
            raise ValueError(f'{title}: the {listed[title][0]} shelf has a model of that name already (/patriarchfx takes the name alone)')
        listed[title] = (name, len(steps), int(isinstance(made, list) and not getattr(steps[0], 'flip', False)), *_bounds(ready, enlarge))
        print(f'  {folder}/{title}: {len(steps[0].elements)} pieces' + (f' x {len(steps)}' if len(steps) > 1 else '') + (f', enlarge {enlarge}' if enlarge > 1 else ''))
    for pic in sorted(wanted):
        path, made = os.path.join(textures_at, pic + '.png'), PLATES[pic]()
        made.save(path)
        if pic in MOVES:
            ticks, smooth, n = MOVES[pic]
            with open(path + '.mcmeta', 'w') as f:
                json.dump({'animation': {'frametime': ticks, 'interpolate': smooth, 'width': made.width, 'height': made.height // n}}, f)
    with open(os.path.join(assets, CATALOG), 'w') as f:
        f.write('# Made by tools/model_gen/patriarch, read by PatriarchModels.java. name shelf frames smooth width height depth bottom (blocks)\n')
        for title, line in sorted(listed.items(), key=lambda kv: (SHELF_ORDER.index(kv[1][0]), kv[0])):
            f.write(' '.join(str(v) for v in (title, *line)) + '\n')
    return out
