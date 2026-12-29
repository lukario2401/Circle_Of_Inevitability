"""The building set of the new Black Emperor pathway's models: the Patriarch's set (../patriarch/kit.py: limbs, faces, rings, reliefs, frames;
behind it lathe, ball, panels, slabs, leaves, petals) with this pathway's folder and what lawyers and emperors need:

    m = Thing('what it is')                              front at -Z, feet at y 0, round 0 (pivot 8, 0, 8 in the game), 16 = 1 block
    m.words(name, 'TEXT', c, h, look, thick)             solid capital letters, h high, the middle of the line at c, read from the front
    m.lines(name, pts, count, gap, w, look, up)          straight ruled lines side by side along a (bent) line: the sign of the Pathway
    m.tile(name, c, size, lean, look)                    one of the tiles that lie the right or the wrong way
    m.stud(name, c, r, look)                             a small knob
    m.post(name, c, r, h, look)                          an upright four-sided pillar with a foot and a head
    m.chain(name, pts, r, w, look)                       links along a line
    m.crack(name, pts, w, depth, look, normal)           a jagged crack that is widest in its middle
    m.crown(name, c, r, h, ...)                          the dark crown: a band and uneven spikes
    m.fist(name, wrist, way, palm, size, look, curl)     a strong hand with thick fingers of two joints; curl 0 open .. 1 a fist
    frames(says, n, build)                               n steps of one shape for .frames(n).smooth(): build(m, f)
    states(says, n, build)                               n pictures of one thing that are shown one at a time (.frames(n) without .smooth())

A model is a function under what shelf('NAME') gives: it goes to models/model_fx/black_emperor/NAME. The files that lie directly in
model_fx/black_emperor belong to the crown (item/artifacts, ../black_emperor) and are never touched. write(assets, shelf, only) writes a
shelf. Colours and materials: textures.py. Letters: letters.py. Pictures of laws, lines and worlds: emblems.py.
"""
import importlib.util
import json
import math
import multiprocessing
import os
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
NAMESPACE, FOLDER = 'circle_of_inevitability', 'black_emperor'


def _patriarch():
    """The Patriarch's kit under a name of its own, so that its 'kit' and ours never meet."""
    alias = 'patriarch_kit'
    if alias not in sys.modules:
        mine, path = sys.modules.pop('kit', None), list(sys.path)
        spec = importlib.util.spec_from_file_location(alias, os.path.join(HERE, '../patriarch/kit.py'))
        sys.modules[alias] = module = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(module)
        sys.path[:] = path
        sys.modules.pop('kit', None)
        if mine is not None:
            sys.modules['kit'] = mine
    return sys.modules[alias]


_pat = _patriarch()
borrow, _kit, art = _pat.borrow, _pat._kit, _pat.art
material, plate, turn, CELL = _pat.material, _pat.plate, _pat.turn, _pat.CELL
MATERIALS, PLATES = _pat.MATERIALS, _pat.PLATES
place, around, unit, facing = _pat.place, _pat.around, _pat.unit, _pat.facing
lathe, ball, puff, oval = _pat.lathe, _pat.ball, _pat.puff, _pat.oval
through, ease, paints, lerp = _pat.through, _pat.ease, _pat.paints, _pat.lerp

SHELVES, MOVES, SETS = {}, {}, {}
V = np.array
TAU = math.tau


def shelf(name):
    """The decorator of the models that go into models/model_fx/black_emperor/NAME."""
    def model(fn):
        SHELVES.setdefault(name, {})[fn.__name__.rstrip('_')] = fn
        return fn
    return model


def add(register, name, fn, says=None):
    """One of a series, made in a loop over a table: one more entry in the table is one more model. says: what the list of models calls it."""
    fn.__name__ = name
    fn.__doc__ = says or fn.__doc__
    return register(fn)


def moving(ticks, pieces, smooth=True):
    """Over a function that returns a strip of so many equal pictures, one under the other, each shown for so many ticks."""
    def mark(fn):
        MOVES[fn.__name__] = (ticks, smooth, pieces)
        return plate(fn)
    return mark


def together(name, *parts, scale=1.0):
    """A set: models that are played over each other (same place, pivot and scale). parts: 'model' or ('model', frame). scale: how large it is meant to be shown."""
    SETS[name] = (scale, [(p, 0) if isinstance(p, str) else p for p in parts])


def polar(a, r, y=0.0):
    """Turns (0 = front, on to the left as you stand in it) and a radius: a point round the middle."""
    return V((math.sin(a * TAU) * r, y, -math.cos(a * TAU) * r))


def front_to(at, normal, up=(0, 1, 0)):
    """For m.turned: what is built facing front (-Z) with its top up then faces 'normal' at 'at', its top toward 'up'."""
    z = -unit(normal)
    y = unit(V(up, float) - z * (V(up, float) @ z))
    out = np.eye(4)
    out[:3, 0], out[:3, 1], out[:3, 2], out[:3, 3] = np.cross(y, z), y, z, at
    return out


def lid(m, name, c, r, look, normal=(0, 1, 0), segs=8):
    """Closes a round body of 'segs' sides (an even number) exactly: a strip from every side to the one across from it."""
    n = unit(normal)
    side = unit(np.cross(n, (0, 0, 1) if abs(n[2]) < .9 else (1, 0, 0)))
    other = np.cross(n, side)
    for i in range(segs // 2):
        a = (i + .5) / segs * TAU
        m.panel(f'{name}_{i}', V(c, float) + n * .012 * i, side * math.cos(a) + other * math.sin(a), n, 2 * r * math.sin(math.pi / segs) * 1.02, 2 * r * math.cos(math.pi / segs), look)


def word_width(text, h, space=1):
    """How wide m.words writes it."""
    from letters import LETTERS
    return (sum(len(LETTERS[t].split()[0]) + space if t != ' ' else 4 for t in text) - space) * h / 8


class Thing(_pat.Thing):
    def ray(self, name, root, tip, w, look, thick=.5, normal=(0, 0, -1), parts=3, end=.12, power=1.0):
        """A flat pointed blade from root to tip that shows its broad side along 'normal'."""
        root, tip = V(root, float), V(tip, float)
        for i in range(parts):
            a, b = i / parts, (i + 1) / parts
            self.slab(f'{name}{i}', lerp(root, tip, b), lerp(root, tip, a), max(end, w * (1 - (a + b) / 2) ** power), thick, normal, look, ext=.02)

    def words(self, name, text, c, h, look, thick=1.0, space=1, both=False, back=None):
        """Solid letters. h: how high a capital is; the line's middle is at c. Every run of pixels is one piece. back: the look of their other side."""
        from letters import LETTERS
        k, c = h / 8, V(c, float)
        wide = sum(len(LETTERS[t].split()[0]) + space if t != ' ' else 4 for t in text) - space
        x = wide / 2
        for i, t in enumerate(text):
            if t == ' ':
                x -= 4
                continue
            rows = [[p == '#' for p in row] for row in LETTERS[t].split()]
            free = [row[:] for row in rows]
            n = 0
            for r, row in enumerate(rows):
                for q in range(len(row)):
                    if not free[r][q]:
                        continue
                    q1 = q
                    while q1 < len(row) and free[r][q1]:
                        q1 += 1
                    r1 = r + 1
                    while r1 < len(rows) and all(free[r1][q:q1]):
                        r1 += 1
                    for a in range(r, r1):
                        free[a][q:q1] = [False] * (q1 - q)
                    lo = (c[0] + (x - q1) * k, c[1] + (4 - r1) * k, c[2] - thick / 2)
                    hi = (c[0] + (x - q) * k, c[1] + (4 - r) * k, c[2] + thick / 2)
                    self.brick(f'{name}{i}_{n}', lo, hi, look, {'south': back} if back else None)
                    n += 1
            x -= len(rows[0]) + space
        return wide * k

    def lines(self, name, pts, count, gap, w, look, up=(0, 1, 0), deep=None, bend=None):
        """'count' thin lines side by side, 'gap' apart across the way (across = along 'up'). bend(i, t, p): moves point t (0..1) of line i (-1..1)."""
        pts = [V(p, float) for p in pts]
        for i in range(count):
            u = 0 if count == 1 else -1 + 2 * i / (count - 1)
            off = unit(up) * u * gap * (count - 1) / 2
            line = [p + off for p in pts]
            if bend:
                line = [V(bend(u, j / (len(line) - 1), p), float) for j, p in enumerate(line)]
            for j in range(len(line) - 1):
                a, b = line[j], line[j + 1]
                n = np.cross(b - a, V(up, float))
                self.slab(f'{name}{i}_{j}', a, b, w, deep or w, n if np.linalg.norm(n) > 1e-6 else (0, 0, -1), look, ext=w * .12)

    def stud(self, name, c, r, look):
        """A small knob: two cubes, one turned against the other."""
        for i in (0, 1):
            with self.turned(place(tuple(c), x=45 * i, y=45 * i)):
                self.brick(f'{name}{i}', (-r * .74, -r * .74, -r * .74), (r * .74, r * .74, r * .74), look)

    def tile(self, name, c, size, lean=(0, 0, 0), look='tile_pale', thick=None, face=None, back='tile_back', up='front', rear=None):
        """A square tile round c, standing with its face to the front (up='front') or lying (up='top'), then turned by 'lean' degrees (x, y, z)."""
        thick = thick or size * .16
        with self.turned(place(tuple(c), x=lean[0], y=lean[1], z=lean[2])):
            with self.turned(place((0, 0, 0), x=90 if up == 'top' else 0)):
                self.brick(name, (-size / 2, -size / 2, -thick / 2), (size / 2, size / 2, thick / 2), back, {'north': face or look, 'south': rear or back})

    def post(self, name, c, r, h, look, foot=1.35, head=1.3, trim=None):
        x, y, z = c
        trim = trim or look
        self.brick(name + 's', (x - r, y + r * .7, z - r), (x + r, y + h - r * .7, z + r), look)
        self.brick(name + 'f', (x - r * foot, y, z - r * foot), (x + r * foot, y + r * .8, z + r * foot), trim)
        self.brick(name + 'h', (x - r * head, y + h - r * .8, z - r * head), (x + r * head, y + h, z + r * head), trim)

    def chain(self, name, pts, r, w, look, n=None):
        """Links r wide of wire w thick, every second one turned."""
        pts = through(pts, n or max(2, int(sum(np.linalg.norm(V(b, float) - V(a, float)) for a, b in zip(pts, pts[1:])) / (r * 1.5))))
        for i, (p, q) in enumerate(zip(pts, pts[1:])):
            way = unit(q - p)
            side = unit(np.cross(way, (.1, .2, 1) if abs(way[2]) < .9 else (0, 1, 0)))
            if i % 2:
                side = np.cross(way, side)
            half = float(np.linalg.norm(q - p)) * .72
            mid, nn = (p + q) / 2, np.cross(way, side)
            for s in (-1, 1):
                self.slab(f'{name}{i}l{s}', mid + side * s * r * .5 + way * half * .7, mid + side * s * r * .5 - way * half * .7, w, w, nn, look)
                self.slab(f'{name}{i}e{s}', mid + way * s * half * .8 + side * r * .55, mid + way * s * half * .8 - side * r * .55, w, w, nn, look)

    def crack(self, name, pts, w, look, depth=.5, normal=(0, 0, -1), power=.7):
        """Along the points, widest in the middle and nothing at its ends."""
        n = len(pts) - 1
        for i in range(n):
            t = (i + .5) / n
            self.slab(f'{name}{i}', pts[i], pts[i + 1], max(.08, w * math.sin(math.pi * t) ** power), depth, normal, look, ext=w * .12)

    def spike(self, name, root, tip, w, look, thick=.55, parts=2, waist=1.0):
        """A flat blade-like spike of a crown."""
        root, tip = V(root, float), V(tip, float)
        for i in range(parts):
            a, b = i / parts, (i + 1) / parts
            ww = w * (1 - (a + b) / 2) ** .8 * (waist if i == 0 else 1)
            out = V((root[0], 0, root[2]))
            self.slab(f'{name}{i}', lerp(root, tip, b), lerp(root, tip, a), max(.12, ww), max(.12, w * thick * (1 - a * .6)), out if np.linalg.norm(out) > 1e-6 else (0, 0, -1), look, ext=w * .03)

    def crown(self, name, c, r, h, look='black_iron', trim='gold', gem='ember', spikes=9, seed=3, tilt=0.0, spread=.0, sides=12, broken=(), fall=0.0):
        """The dark crown round c (the middle of its band's foot): r its radius, h its highest spike. broken: spikes that have come off by 'fall'."""
        rnd = np.random.RandomState(seed)
        c = V(c, float)
        band = h * .3
        with self.turned(place(tuple(c), x=tilt)):
            rows = [(r * 1.06, band), (r * 1.0, band * .5), (r * 1.03, 0)]
            lathe(self, name + 'b', rows, look, sides, lap=1.05)
            lathe(self, name + 'i', [(r * .93, 0), (r * .95, band)], 'black_stone', sides, lap=1.05)
            for y, k in ((band * .06, 1.05), (band * .96, 1.08)):
                self.ring_of(f'{name}r{int(k * 100)}', (0, y, 0), r * k, band * .16, r * .09, trim, sides * 2)
            for i in range(spikes):
                a = i / spikes
                tall = h * (1.0 if i == 0 else (.62 + .3 * rnd.rand()) * (1 if i % 2 == 0 else .72))
                lean = .08 + .1 * rnd.rand() + spread
                off = V((0, 0, 0), float)
                if i in broken:
                    off = polar(a, r * .5 * fall) + V((0, h * .35 * fall * (1 - fall), 0))
                root, tip = polar(a, r * 1.0, band * .8) + off, polar(a + (rnd.rand() - .5) * .02, r * (1 + lean), tall) + off
                self.spike(f'{name}s{i}', root, tip, TAU * r / spikes * .82, look, .3, 3)
                self.slab(f'{name}e{i}', lerp(root, tip, .82) + polar(a, r * .05), root + polar(a, r * .05), r * .07, r * .05, polar(a, 1), trim)
                if i % 2 == 0:
                    ball(self, f'{name}g{i}', tuple(polar(a, r * 1.06, band * .5) + off), r * .12, gem, 6, 3)
                    ball(self, f'{name}t{i}', tuple(tip), r * .07, trim, 6, 3)
                else:
                    self.panel(f'{name}g{i}', polar(a, r * 1.1, band * .5) + off, (0, 1, 0), polar(a, 1), r * .15, band * .5, trim, None, .3, trim)
                    self.panel(f'{name}t{i}', tip, (0, 1, 0), polar(a, 1), .1, .1, trim)

    def fist(self, name, wrist, way, palm, size, look='skin_dark', curl=0.0, spread=1.0, right=1, nail='nail', thumb=1.0, deep=.34):
        """A strong hand: from the wrist toward 'way', the palm looking along 'palm'. curl 0 open .. 1 a fist. The same pieces in every pose."""
        wrist, way, palm = V(wrist, float), unit(way), unit(palm)
        palm = unit(palm - way * (way @ palm))
        side = np.cross(way, palm) * right
        for i, (a, b, w, d) in enumerate(((.0, .3, .46, deep * 1.05), (.24, .52, .58, deep))):
            self.slab(f'{name}p{i}', wrist + way * size * b, wrist + way * size * a, size * w, size * d, palm, look)
        c = max(0.0, min(1.0, curl))
        for i in range(4):
            u = i - 1.5
            at = wrist + way * size * (.5 - abs(u) * .022) + side * size * .142 * u - palm * size * .03
            long, thick = size * (.4, .47, .45, .36)[i], size * (.135, .142, .138, .122)[i]
            fan = side * u * .11 * spread * (1 - c)
            a1, a2, a3 = c * 1.45 + .1, c * 3.05 + .22, c * 4.3 + .34
            bent = lambda q: unit(way * math.cos(q) + palm * math.sin(q) + fan)
            j1 = at + bent(a1) * long * .42
            j2 = j1 + bent(a2) * long * .34
            j3 = j2 + bent(a3) * long * .26
            for j, (p, q, k) in enumerate(((at, j1, 1.0), (j1, j2, .94), (j2, j3, .84))):
                self.slab(f'{name}f{i}{j}', q, p, thick * k, thick * k, -palm, look, ext=thick * .16)
            if nail:
                back = unit(np.cross(j3 - j2, side)) * (1 if np.cross(j3 - j2, side) @ (unit(j3 - j2) * 0 - palm) > 0 or c > .5 else -1)
                self.slab(f'{name}n{i}', j3 + unit(j3 - j2) * thick * .34, j2 + (j3 - j2) * .55, thick * .55, thick * .5, back, nail)
        at = wrist + way * size * .13 + side * size * -.25
        out = -side
        j1 = at + unit(way * .55 + out * (.8 - .62 * c) * thumb + palm * (.22 + .8 * c)) * size * .25
        j2 = j1 + unit(way * (.85 - .5 * c) + out * (.35 - 1.5 * c) * thumb + palm * (.15 + .4 * c)) * size * .22
        for j, (p, q, k) in enumerate(((at, j1, .17), (j1, j2, .15))):
            self.slab(f'{name}t{j}', q, p, size * k, size * k, palm, look, ext=size * .02)
        if nail:
            self.slab(f'{name}nt', j2 + unit(j2 - j1) * size * .05, j1 + (j2 - j1) * .6, size * .08, size * .09, -palm, nail)


def frames(says, n, build):
    out, hints = [], {}
    for f in range(n):
        m = Thing(says, hints)
        build(m, f)
        out.append(m)
    return out


def states(says, n, build):
    """Pictures shown one at a time (a count, a meter): each may have pieces of its own."""
    out = []
    for f in range(n):
        m = Thing(says)
        build(m, f)
        out.append(m)
    out[0].flip = True
    return out


# ------------------------------------------------------------------ writing

CATALOG = 'black_emperor_models.txt'                                   # in the assets folder: what there is, for the game
SHELF_ORDER = ('signs', 'lawyer', 'barbarian', 'briber', 'baron', 'mentor', 'earl', 'entropy', 'emperor', 'forms')


def _catalog(assets):
    path = os.path.join(assets, CATALOG)
    if not os.path.exists(path):
        return {}
    with open(path) as f:
        return {row[0]: tuple(row[1:]) for row in (line.split() for line in f) if row and row[0] not in ('#', 'set')}


def _bounds(ready, enlarge):
    """Width, height, depth and lowest point in blocks, over all frames (the boxes as they stand before their own turns)."""
    boxes = [e for elements, _ in ready for e in elements]
    lo = [min(min(e['from'][i], e['to'][i]) for e in boxes) for i in range(3)]
    hi = [max(max(e['from'][i], e['to'][i]) for e in boxes) for i in range(3)]
    size = [round((hi[i] - lo[i]) * enlarge / 16, 2) for i in range(3)]
    return (*size, round((8 + (lo[1] - 8) * enlarge) / 16, 2))       # 'enlarge' grows round (8, 8, 8); the pivot is at y 0


def _made(job):
    """One model, ready to be written: its name, how many frames, whether they glide, what they are, their boxes, how much they are enlarged."""
    name, title, cells, size = job
    made = SHELVES[name][title]()
    steps = made if isinstance(made, list) else [made]
    glide = isinstance(made, list) and not getattr(steps[0], 'flip', False)
    shape = lambda f: [(e[0], sorted((s, l if isinstance(l, str) else l[0]) for s, l in e[3].items())) for e in f.elements]
    for i, m in enumerate(steps):
        if glide and shape(m) != shape(steps[0]):
            a, b = shape(steps[0]), shape(m)
            first = next((x for x, y in zip(a, b) if x != y), (len(a), len(b)))
            raise ValueError(f'{title}_{i}: not the same boxes as the frame before it: {first}')
    ready = [_kit.to_json(m, cells, size) for m in steps]
    return title, isinstance(made, list), glide, [m.credit for m in steps], ready, _kit.shrink([elements for elements, _ in ready])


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
    jobs = [(name, title, cells, img.size) for title in SHELVES.get(name, {})
            if not only or any(title == o[1:] if o.startswith('=') else title.startswith(o) for o in only)]
    with multiprocessing.get_context('fork').Pool() as pool:            # one model on each core
        done = pool.map(_made, jobs, chunksize=1)
    for title, numbered, glide, credits, ready, enlarge in done:
        for i, (elements, used) in enumerate(ready):
            wanted |= used - {'0'}
            pics = {u: ref + ('materials' if u == '0' else u) for u in sorted(used)}
            pics['particle'] = next(iter(pics.values()))
            path = os.path.join(models_at, title + (f'_{i}' if numbered else '') + '.json')
            for e in elements:
                e.pop('name', None)                                    # only the generator needs them
            with open(path, 'w') as f:
                json.dump({'credit': f'Circle Of Inevitability - Black Emperor: {credits[i]}. Generated by tools/model_gen/black_emperor_pathway.',
                           **({'enlarge': enlarge} if enlarge > 1 else {}), 'textures': pics, 'elements': elements}, f, separators=(',', ':'))
            out.append(path)
        if title in listed and listed[title][0] != name:
            raise ValueError(f'{title}: the {listed[title][0]} shelf has a model of that name already')
        listed[title] = (name, len(ready), int(glide), *_bounds(ready, enlarge))
        print(f'  {name}/{title}: {len(ready[0][0])} pieces' + (f' x {len(ready)}' if len(ready) > 1 else '') + (f', enlarge {enlarge}' if enlarge > 1 else ''))
    for pic in sorted(wanted):
        path, made = os.path.join(textures_at, pic + '.png'), PLATES[pic]()
        made.save(path)
        if pic in MOVES:
            ticks, smooth, n = MOVES[pic]
            with open(path + '.mcmeta', 'w') as f:
                json.dump({'animation': {'frametime': ticks, 'interpolate': smooth, 'width': made.width, 'height': made.height // n}}, f)
    with open(os.path.join(assets, CATALOG), 'w') as f:
        f.write('# Made by tools/model_gen/black_emperor_pathway, read by BlackEmperorModels.java.\n')
        f.write('# name shelf frames smooth width height depth bottom (blocks)\n')
        for title, line in sorted(listed.items(), key=lambda kv: (SHELF_ORDER.index(kv[1][0]), kv[0])):
            f.write(' '.join(str(v) for v in (title, *line)) + '\n')
        f.write('# set name scale model:frame ...   (models played over each other: the same place, turn and scale)\n')
        for title, (scale, parts) in SETS.items():
            f.write(f'set {title} {scale:.4g} ' + ' '.join(f'{p}:{i}' for p, i in parts) + '\n')
    return out
