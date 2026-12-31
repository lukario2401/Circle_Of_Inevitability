"""The building set for a whole Pathway's models, for any Pathway: everything the older kits can do (limbs, faces, rings, reliefs, lathe, ball,
panels, letters, chains, fists: see black_emperor_pathway/kit.py and what lies behind it), the writing, the catalogue the game reads and the
list for the docs. A new Pathway needs a folder with four small files; door_pathway/ is the one to copy:

    kit.py           from pathway_kit import *;  setup('door_pathway', 'Door pathway', {'doors': 'Standing Doors', ...})
    textures.py      its materials (@material) and pictures (@plate)
    <shelf>.py       one script for each shelf: doors = shelf('doors'), then a function under @doors for each model
    generate.py      import kit; kit.main(__doc__)

    python3 tools/model_gen/<folder>/generate.py src/main/resources/assets/circle_of_inevitability --list docs/pathways/<folder>/MODELS.md

writes models/model_fx/<folder>/<shelf>/, textures/model_fx/<folder>/ and <folder>_models.txt, which particles/fx/ModelShelf.java reads
(so a new model is known to the game, to its preview command and to its tests without touching Java). ../pathway_look.py draws models without the game.

What is new here beside the older kits:

    m.star(name, c, r, look, ...)                a flat star of any number of points
    m.disc(name, c, r, look, normal)             a round flat thing, from both sides
    m.loop(name, c, r, w, look, normal)          a thin round ring facing 'normal'
    m.dashes(name, pts, look, w, ...)            beads or dashes along a line
    m.outline(name, pts, w, depth, look)         a bar round a closed or open outline in the front plane
    m.hinged(at, angle)                          with m.hinged(...): what is built inside turns round that upright line, like a door leaf
    m.doll(name, pose, ...)                      a plain person of round limbs in any pose, for images, silhouettes and copies
    m.hung(at, angle)                            the same with (0, 0, 0) on that line
    borrowed(folder, script)                     a script of another Pathway's generator (its brushes), without its materials
"""
import argparse
import importlib.util
import json
import math
import multiprocessing
import os
import sys
import zlib
from contextlib import contextmanager

import numpy as np

TOOLS = os.path.dirname(os.path.abspath(__file__))
NAMESPACE = 'circle_of_inevitability'


def _load(folder, script, alias):
    """A script of another folder under a name of its own, so that its 'kit' and ours never meet."""
    if alias not in sys.modules:
        at = os.path.join(TOOLS, folder)
        mine, path = sys.modules.pop('kit', None), list(sys.path)
        sys.path.insert(0, at)
        spec = importlib.util.spec_from_file_location(alias, os.path.join(at, script + '.py'))
        sys.modules[alias] = module = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(module)
        sys.path[:] = path
        sys.modules.pop('kit', None)
        if mine is not None:
            sys.modules['kit'] = mine
    return sys.modules[alias]


_be = _load('black_emperor_pathway', 'kit', 'black_emperor_pathway_kit')
sys.path.append(os.path.join(TOOLS, 'black_emperor_pathway'))          # letters.py, which m.words asks for
borrow, _kit, art = _be.borrow, _be._kit, _be.art
material, plate, turn, CELL = _be.material, _be.plate, _be.turn, _be.CELL
MATERIALS, PLATES = _be.MATERIALS, _be.PLATES
place, around, unit, facing = _be.place, _be.around, _be.unit, _be.facing
lathe, ball, puff, oval = _be.lathe, _be.ball, _be.puff, _be.oval
through, ease, paints, lerp = _be.through, _be.ease, _be.paints, _be.lerp
shelf, add, moving, together, polar, lid, word_width = _be.shelf, _be.add, _be.moving, _be.together, _be.polar, _be.lid, _be.word_width
SHELVES, MOVES, SETS = _be.SHELVES, _be.MOVES, _be.SETS
V, TAU = np.array, math.tau


def front_to(at, normal, up=(0, 1, 0)):
    """For m.turned: what is built facing front (-Z) with its top up then faces 'normal' at 'at', its top toward 'up' (toward -Z where it lies flat)."""
    return _be.front_to(at, normal, up if abs(unit(V(up, float)) @ unit(V(normal, float))) < .999 else (0, 0, -1))


class _Shop:
    folder, title, shelves, tool, dim = '', '', {}, '', False


SHOP = _Shop()


def setup(folder, title, shelves, dim=False):
    """folder: under model_fx/, and the generator's own. title: for the credit line of every file. shelves: {name of the shelf and its script: its heading}, in order.
    dim: for a dark Pathway: whatever does not glow has a faint light of its own (ModelShelf.DIM), so it can be made out at night."""
    SHOP.dim = dim
    SHOP.folder, SHOP.title, SHOP.shelves = folder, title, dict(shelves)
    SHOP.catalog = folder + '_models.txt'
    SHOP.home = os.path.join(TOOLS, folder)


def borrowed(folder, script='textures'):
    """A script of another Pathway's generator, for its brushes or its parts (common.py). What it adds to the materials and plates is taken out again: ours
    stay ours, and so do our folder and shelves. A part that names a material finds yours of that name."""
    before, shop, lights, hows = (set(MATERIALS), set(PLATES), set(MOVES)), dict(vars(SHOP)), set(SHINES), dict(LOOKS)
    alias = folder + '_' + script
    if alias not in sys.modules:
        kit_alias = folder + '_kit'
        at = os.path.join(TOOLS, folder)
        theirs = {f[:-3] for f in os.listdir(at) if f.endswith('.py')} | {'kit', 'textures'}
        keep = {k: sys.modules.pop(k, None) for k in theirs}           # their scripts and ours may bear the same names
        path = list(sys.path)
        sys.path.insert(0, at)
        sys.modules['kit'] = _load(folder, 'kit', kit_alias)
        spec = importlib.util.spec_from_file_location(alias, os.path.join(at, script + '.py'))
        sys.modules[alias] = sys.modules[script] = module = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(module)
        sys.path[:] = path
        for k, was in keep.items():
            sys.modules.pop(k, None)
            if was is not None:
                sys.modules[k] = was
    for register, had in zip((MATERIALS, PLATES, MOVES), before):
        for name in set(register) - had:
            del register[name]
    vars(SHOP).clear()                                                 # its kit.py has called setup(...) for itself
    vars(SHOP).update(shop)
    SHINES.intersection_update(lights)
    LOOKS.clear()
    LOOKS.update(hows)
    return sys.modules[alias]


# ------------------------------------------------------------------ poses for m.doll

# joints of a person 32 units high, as it stands: x to its left (+X), y up, z to the back. Every pose says only what is different.
STANDS = dict(hip=(0, 12, 0), chest=(0, 21, 0), neck=(0, 24, 0), head=(0, 28, 0),
              shoulder_l=(4.6, 23, 0), elbow_l=(5.6, 17.5, .4), hand_l=(5.8, 12.6, -.6), shoulder_r=(-4.6, 23, 0), elbow_r=(-5.6, 17.5, .4), hand_r=(-5.8, 12.6, -.6),
              leg_l=(1.9, 12, 0), knee_l=(2.1, 6.3, -.3), foot_l=(2.2, .9, 0), leg_r=(-1.9, 12, 0), knee_r=(-2.1, 6.3, -.3), foot_r=(-2.2, .9, 0))
POSES = {
    'stands': {},
    'walks': dict(knee_l=(2, 6.8, -3.4), foot_l=(2, 1.4, -4.6), knee_r=(-2, 6, 1), foot_r=(-2, 1.4, 5), elbow_l=(5.6, 17.8, 2.4), hand_l=(5.6, 13.4, 3.4), elbow_r=(-5.6, 17.8, -1.6), hand_r=(-5.4, 14, -4.6)),
    'runs': dict(hip=(0, 11.6, .6), chest=(0, 20.4, -2.4), neck=(0, 23.2, -3.6), head=(0, 27, -4.6), shoulder_l=(4.6, 22.2, -2.8), shoulder_r=(-4.6, 22.2, -2.8),
                 leg_l=(1.9, 11.6, .6), knee_l=(2, 9, -4.6), foot_l=(2, 3.4, -4.4), leg_r=(-1.9, 11.6, .6), knee_r=(-2, 6, 2.4), foot_r=(-2, 4, 8),
                 elbow_l=(5.8, 18.4, 1.6), hand_l=(5, 15.6, 4.4), elbow_r=(-5.8, 18.8, -5.6), hand_r=(-4.6, 21.6, -8.4)),
    'strikes': dict(elbow_r=(-6.4, 24.6, -3.4), hand_r=(-5, 24, -9), knee_l=(2.4, 6.8, -3), foot_l=(2.4, .9, -4), foot_r=(-2.4, .9, 3), knee_r=(-2.3, 6.2, 1.4), elbow_l=(6, 18.4, 1.6), hand_l=(4.6, 16.4, -2.4)),
    'casts': dict(elbow_r=(-6, 21.6, -4), hand_r=(-3.4, 23.6, -8.6), elbow_l=(5.8, 18, .8), hand_l=(6.4, 13, 1), foot_l=(2.3, .9, -2), foot_r=(-2.3, .9, 1.6)),
    'both_up': dict(elbow_r=(-7.6, 26, -1), hand_r=(-8, 31, -2), elbow_l=(7.6, 26, -1), hand_l=(8, 31, -2)),
    'floats': dict(knee_l=(2, 7.4, -1.8), foot_l=(1.9, 2.6, 1), knee_r=(-1.9, 6.8, -.4), foot_r=(-1.6, 1.6, 2), elbow_l=(6.8, 18.6, 0), hand_l=(8.4, 14.6, -1.4), elbow_r=(-6.8, 18.6, 0), hand_r=(-8.4, 14.6, -1.4)),
    'bows': dict(chest=(0, 19.6, -4), neck=(0, 21, -6.6), head=(0, 22.6, -10.2), shoulder_l=(4.6, 21, -5.2), shoulder_r=(-4.6, 21, -5.2), elbow_l=(7.8, 18.6, -2), hand_l=(10.4, 17, 1.4), elbow_r=(-4.8, 16.6, -7), hand_r=(.6, 16.6, -7.4)),
    'hangs': dict(head=(0, 27.4, -1.8), elbow_l=(5.2, 17.6, .2), hand_l=(5, 12.2, .4), elbow_r=(-5.2, 17.6, .2), hand_r=(-5, 12.2, .4), knee_l=(1.8, 6.4, .2), foot_l=(1.6, 1.4, .8), knee_r=(-1.8, 6.4, .2), foot_r=(-1.6, 1.4, .8)),
}


def pose(name, **more):
    """The joints of a pose, with changes: pose('casts', hand_l=(9, 30, -2))."""
    return {k: V(v, float) for k, v in {**STANDS, **POSES[name], **more}.items()}


def between_poses(a, b, t):
    return {k: a[k] + (b[k] - a[k]) * t for k in a}


class Thing(_be.Thing):
    def star(self, name, c, r, look, points=4, w=None, thick=.6, normal=(0, 0, -1), spin=0.0, short=None, core=None, parts=3, up=(0, 1, 0)):
        """A flat star with its broad side along 'normal', its first point toward 'up'. short: how long every second point is (0..1). core: another look for its middle."""
        c, n = V(c, float), unit(normal)
        if abs(n @ unit(up)) > .9:
            up = (0, 0, -1)
        y = unit(V(up, float) - n * (n @ V(up, float)))
        x = np.cross(y, n)
        w = w or r * (.62 if points == 4 else 2.2 / points)
        for i in range(points):
            a = i / points * TAU + spin
            d = y * math.cos(a) + x * math.sin(a)
            k = r * (short if short and i % 2 else 1.0)
            self.ray(f'{name}{i}', c + d * w * .1, c + d * k, w * (.7 if parts == 1 else 1), look, thick, n, parts=parts, end=w * .08, power=1.5)
        q = w * .8
        self.panel(name + 'c', c, y * math.cos(spin + TAU / 8) + x * math.sin(spin + TAU / 8), n, q, q, core or look, core or look, thick * 1.16, core or look)

    def disc(self, name, c, r, look, normal=(0, 0, -1), segs=12, back=None):
        """Round and flat, seen from both sides."""
        n = unit(normal)
        lid(self, name, c, r, look, n, segs)
        lid(self, name + 'b', c, r, back or look, -n, segs)

    def loop(self, name, c, r, w, look, normal=(0, 0, -1), deep=None, segs=20, a0=0.0, a1=1.0, wave=None, up=(0, 1, 0)):
        """A thin ring round c facing 'normal', from a0 to a1 (turns, 0 = up, on to the right as you look at it). wave(t): scales its radius there."""
        c, n = V(c, float), unit(normal)
        if abs(n @ unit(up)) > .9:
            up = (0, 0, -1)
        y = unit(V(up, float) - n * (n @ V(up, float)))
        x = np.cross(y, n)
        at = lambda t: c + (y * math.cos(t * TAU) + x * math.sin(t * TAU)) * r * (wave(t) if wave else 1)
        for i in range(segs):
            a, b = a0 + (a1 - a0) * i / segs, a0 + (a1 - a0) * (i + 1) / segs
            self.slab(f'{name}{i}', at(a), at(b), w, deep or w, n, look(i) if callable(look) else look, ext=w * .5 * math.tan(math.pi * abs(a1 - a0) / segs) + .01)

    def dashes(self, name, pts, look, w=1.0, thick=None, normal=(0, 0, -1), n=8, gap=.4, taper=0.0):
        """Dashes along a smooth line through the points. taper: how much thinner its end is."""
        line = through([V(p, float) for p in pts], n)
        for i in range(n):
            a, b = line[i], lerp(line[i], line[i + 1], 1 - gap)
            k = 1 - taper * i / max(1, n - 1)
            self.slab(f'{name}{i}', b, a, w * k, (thick or w) * k, normal, look(i) if callable(look) else look)

    def outline(self, name, pts, w, depth, look, closed=False, normal=(0, 0, -1), edge=None):
        """A bar along an outline, its corners filled."""
        self.arch(name, list(pts) + ([pts[0]] if closed else []), w, depth, look, normal, edge, ext=w * .04)

    @contextmanager
    def hinged(self, at, angle, lean=0.0):
        """What is built inside turns 'angle' degrees round the upright line through 'at' (a door leaf on its hinges)."""
        with self.turned(place((0, 0, 0), y=angle, x=lean, about=tuple(at))):
            yield self

    @contextmanager
    def hung(self, at, angle, lean=0.0):
        """The same, but what is built inside has its own (0, 0, 0) on that line. A leaf that hangs at +X and runs from x = 0 to -16
        swings to the front with a negative angle, one that hangs at -X with a positive one."""
        with self.turned(place(tuple(at), y=angle, x=lean)):
            yield self

    def doll(self, name, joints, look, dark=None, head=None, k=1.0, coat=None, hood=None, hat=None, segs=7, thin=1.0, cape=None):
        """A person of round limbs in a pose: pose('casts') or pose('stands', hand_l=...). look: all of it, dark: its legs, head: its head.
        coat: the look of a long coat, hood: of a hood, hat: of a top hat, cape: of a cape behind it."""
        j = {q: p * k for q, p in joints.items()}
        dark, r = dark or look, k * thin
        for s in 'lr':
            self.limb(f'{name}t{s}', [j['leg_' + s], lerp(j['leg_' + s], j['knee_' + s], .5), j['knee_' + s]], 2.0 * r, 1.6 * r, dark, segs, n=2)
            self.limb(f'{name}s{s}', [j['knee_' + s], lerp(j['knee_' + s], j['foot_' + s], .4), j['foot_' + s]], 1.6 * r, 1.05 * r, dark, segs, n=2)
            f = j['foot_' + s]
            self.slab(f'{name}f{s}', f + V((0, -.1, -2.6)) * k, f + V((0, -.1, 1.0)) * k, 2.1 * k, 1.6 * k, (0, 1, 0), dark)
            self.limb(f'{name}u{s}', [j['shoulder_' + s], j['elbow_' + s]], 1.6 * r, 1.25 * r, look, segs, n=2)
            self.limb(f'{name}a{s}', [j['elbow_' + s], j['hand_' + s]], 1.25 * r, .85 * r, look, segs, n=2)
            ball(self, f'{name}o{s}', tuple(j['shoulder_' + s]), 1.75 * r, look, 6, 3)
            h, way = j['hand_' + s], unit(j['hand_' + s] - j['elbow_' + s])
            self.slab(f'{name}h{s}', h + way * 2.6 * k, h - way * .3 * k, 1.7 * k, 1.1 * k, np.cross(way, (0, 0, 1)) if abs(way[2]) < .9 else (1, 0, 0), head or look)
        hip, chest, neck, top = j['hip'], j['chest'], j['neck'], j['head']
        side = unit(j['shoulder_l'] - j['shoulder_r'])
        rows = []
        for p, rx, rz in ((neck, 1.5, 1.4), (lerp(chest, neck, .45), 4.2, 2.3), (chest, 4.5, 2.7), (lerp(hip, chest, .4), 3.6, 2.4), (hip, 3.5, 2.4), (hip - V((0, 1.4 * k, 0)), 3.0, 2.2)):
            up = unit(neck - hip)
            fwd = np.cross(side, up)
            rows.append([p + (-side * math.sin(a) * rx + fwd * math.cos(a) * rz) * r for a in (q / 8 * TAU for q in range(8))])
        self.skin(name + 'b', rows, look, lap=1.06, lap_h=1.06)
        self.limb(name + 'n', [neck - V((0, .6, 0)) * k, lerp(neck, top, .5)], 1.3 * r, 1.2 * r, head or look, 6, n=1)
        ball(self, name + 'c', tuple(top), 3.3 * k, head or look, 8, 5, tall=1.16)
        if hood:
            back = V((0, .5, .9)) * k
            ball(self, name + 'k', tuple(top + back), 4.0 * k, hood, 8, 4, tall=1.12)
        if hat:
            lathe(self, name + 'q', [(5.0 * k, top[1] + 3.0 * k), (5.0 * k, top[1] + 2.4 * k)], hat, 10, cx=top[0], cz=top[2])
            lid(self, name + 'ql', (top[0], top[1] + 3.0 * k, top[2]), 5.0 * k, hat, segs=10)
            lathe(self, name + 'qh', [(3.3 * k, top[1] + 8.6 * k), (2.9 * k, top[1] + 2.8 * k)], hat, 10, cx=top[0], cz=top[2])
            lid(self, name + 'qt', (top[0], top[1] + 8.6 * k, top[2]), 3.3 * k, hat, segs=10)
        if coat:
            foot = V((0, 3.2 * k, 0)) + hip * V((1, 0, 1))
            rows = [[c + (-side * math.sin(a) * rx + np.cross(side, (0, 1, 0)) * math.cos(a) * rz) * k for a in (q / 10 * TAU for q in range(10))]
                    for c, rx, rz in ((hip + V((0, 2 * k, 0)), 3.9, 2.8), (lerp(hip, foot, .5), 5.0, 4.0), (foot, 6.2, 5.2))]
            self.skin(name + 'e', rows, coat, back=coat, lap=1.05, lap_h=1.05, skip=((0, 0), (0, 9), (1, 0), (1, 9)))
        if cape:
            fwd = np.cross(side, unit(neck - hip))
            grid = []
            for q in range(5):
                t = q / 4
                mid = lerp(neck, hip * V((1, 0, 1)) + V((0, 2.4 * k, 0)), t) - fwd * (2.2 + 3.2 * t) * k
                grid.append([mid + side * (u * (4.4 + 3.4 * t)) * k + fwd * (abs(u) ** 2 * 2.2) * k for u in (1, .5, 0, -.5, -1)])
            self.skin(name + 'm', grid, cape, closed=False, back=cape, lap=1.05, flip=True)


# ------------------------------------------------------------------ how a model wants to be drawn

SHINES, LOOKS = set(), {}


def shining(fn):
    """Over @material or @plate: this one is light. A model made mostly of such things glows in the game by itself (.glow().unshaded())."""
    SHINES.add(fn.__name__.rstrip('_'))
    return fn


def looks(how):
    """Over a model, where the kit would guess wrong: 'g' glows, 'd' has a faint light of its own, 'u' unshaded, 's' see-through; '-' none of them."""
    def mark(fn):
        LOOKS[fn.__name__.rstrip('_')] = how
        return fn
    return mark


_soft = {}


def _is_soft(name):
    """Whether a material or plate has half see-through places (it then needs .seeThrough() in the game)."""
    if name not in _soft:
        img = PLATES[name[1:]]() if name.startswith('@') else MATERIALS[name](1)
        a = np.asarray(img.convert('RGBA'))[..., 3]
        _soft[name] = bool(((a > 12) & (a < 243)).mean() > .02)
    return _soft[name]


def look_of(title, steps):
    look = LOOKS.get(title) or _guess(steps)
    return look if not SHOP.dim or 'g' in look or LOOKS.get(title) == '-' else 'd' + look.strip('-')


def _guess(steps):
    used, light, every = set(), 0, 0
    for m in steps:
        for e in m.elements:
            for l in e[3].values():
                name = l if isinstance(l, str) else l[0]
                used.add(name)
                every += 1
                light += name.lstrip('@') in SHINES
    return ('gu' if light > every * .5 else '') + ('s' if any(_is_soft(u) for u in used) else '') or '-'


def frames(says, n, build):
    """n steps of one shape for .frames(n).smooth(): build(m, f). The same pieces in every step."""
    out, hints = [], {}
    for f in range(n):
        m = Thing(says, hints)
        build(m, f)
        out.append(m)
    return out


def states(says, n, build):
    """n pictures shown one at a time (.frames(n) without .smooth()): each may have pieces of its own."""
    out = []
    for f in range(n):
        m = Thing(says)
        build(m, f)
        out.append(m)
    out[0].flip = True
    return out


# ------------------------------------------------------------------ writing

USED = set()                                                           # the plates of all shelves written in this run


def catalogue(assets):
    path = os.path.join(assets, SHOP.catalog)
    if not os.path.exists(path):
        return {}
    with open(path) as f:
        return {row[0]: tuple(row[1:]) for row in (line.split() for line in f) if row and row[0] not in ('#', 'set')}


def _bounds(ready, enlarge):
    """Width, height, depth and lowest point in blocks, over all frames, every box as it stands after its own turn."""
    lo, hi = np.full(3, 1e9), np.full(3, -1e9)
    for elements, _ in ready:
        for e in elements:
            a, b = V(e['from'], float), V(e['to'], float)
            pts = V([[(a, b)[i][0], (a, b)[j][1], (a, b)[q][2]] for i in (0, 1) for j in (0, 1) for q in (0, 1)])
            if 'rotation' in e:
                r = e['rotation']
                m = turn(r['axis'], r['angle']) if 'axis' in r else turn('z', r['z']) @ turn('y', r['y']) @ turn('x', r['x'])
                pts = (pts - r['origin']) @ m.T + r['origin']
            lo, hi = np.minimum(lo, pts.min(0)), np.maximum(hi, pts.max(0))
    size = [round(float(v) * enlarge / 16, 2) for v in hi - lo]
    return (*size, round(float((8 + (lo[1] - 8) * enlarge) / 16), 2))


def _made(job):
    name, title, cells, size = job
    made = SHELVES[name][title]()
    steps = made if isinstance(made, list) else [made]
    glide = isinstance(made, list) and not getattr(steps[0], 'flip', False)
    picture_of = lambda l: (l if isinstance(l, str) else l[0]) if (l if isinstance(l, str) else l[0]).startswith('@') else 'a material'   # those may change: they jump
    shape = lambda f: [(e[0], sorted((s, picture_of(l)) for s, l in e[3].items())) for e in f.elements]
    for i, m in enumerate(steps):
        for e in m.elements:                                           # a piece without length, or without a picture: say which
            if not all(math.isfinite(v) for v in (*e[1], *e[2], *e[4][1])) or not all(e[3].values()):
                raise ValueError(f'{title}_{i}: the piece {e[0]} has no length, or a side without a picture')
        if glide and shape(m) != shape(steps[0]):
            a, b = shape(steps[0]), shape(m)
            first = next((x for x, y in zip(a, b) if x != y), (len(a), len(b)))
            raise ValueError(f'{title}_{i}: not the same boxes as the frame before it: {first}')
        for a, b in zip(m.elements, m.elements[1:]):
            if a[0] == b[0]:
                raise ValueError(f'{title}_{i}: two pieces in a row are called {a[0]}')
    ready = [_kit.to_json(m, cells, size) for m in steps]
    room = _bounds(ready, 1)
    return title, isinstance(made, list), glide, [m.credit for m in steps], ready, _kit.shrink([elements for elements, _ in ready]), (*room, look_of(title, steps))


def _short(v):
    """Numbers without what nobody sees: the files are a third smaller."""
    if isinstance(v, float):
        v = round(v, 3)
        return int(v) if v == int(v) else v
    if isinstance(v, dict):
        return {k: _short(x) for k, x in v.items()}
    if isinstance(v, (list, tuple)):
        return [_short(x) for x in v]
    return v


def _mark(cells, size, many=None):
    """The places of the first 'many' materials on their shared picture, as one number."""
    places = sorted(cells.items(), key=lambda kv: (kv[1][1], kv[1][0]))[:many]
    return zlib.crc32(repr((size, places)).encode())


def _in_place(assets, cells, size):
    """Every model knows the places of its materials on materials.png. A new material in the middle of textures.py moves all that come after it, and the models that are
    not written this time would show the wrong ones: so writing only some models is refused then."""
    path = os.path.join(assets, SHOP.catalog)
    if os.path.exists(path):
        with open(path) as f:
            for row in (line.split() for line in f):
                if row[:2] == ['#', 'materials'] and _mark(cells, size, int(row[2])) != int(row[3]):
                    raise SystemExit('The materials have moved on materials.png (a new one, or one less): run it once without --models, for all models. New materials at the end of textures.py move nothing.')


def write(assets, name, only=()):
    """A shelf: every model (or those whose name begins with one of 'only', =name: only that) with its plates. The pictures of all shelves lie
    together in textures/model_fx/<folder>, the materials in one of them, materials.png."""
    folder = SHOP.folder + '/' + name
    textures_at, models_at, out = os.path.join(assets, 'textures/model_fx', SHOP.folder), os.path.join(assets, 'models/model_fx', folder), []
    os.makedirs(textures_at, exist_ok=True)
    os.makedirs(models_at, exist_ok=True)
    if not only:                                                       # what is not made any more goes
        for f in os.listdir(models_at):
            if f.endswith('.json'):
                os.remove(os.path.join(models_at, f))
    img, cells = _kit.atlas()
    img.save(os.path.join(textures_at, 'materials.png'))
    wanted, ref = set(), f'{NAMESPACE}:model_fx/{SHOP.folder}/'
    listed = catalogue(assets)
    if not only:
        listed = {t: line for t, line in listed.items() if line[0] != name}
    jobs = [(name, title, cells, img.size) for title in SHELVES.get(name, {})
            if not only or any(title == o[1:] if o.startswith('=') else title.startswith(o) for o in only)]
    with multiprocessing.get_context('fork').Pool() as pool:            # one model on each core
        done = pool.map(_made, jobs, chunksize=1)
    for title, numbered, glide, credits, ready, enlarge, room in done:
        for i, (elements, used) in enumerate(ready):
            wanted |= used - {'0'}
            pics = {u: ref + ('materials' if u == '0' else u) for u in sorted(used)}
            pics['particle'] = next(iter(pics.values()))
            path = os.path.join(models_at, title + (f'_{i}' if numbered else '') + '.json')
            for e in elements:
                e.pop('name', None)                                    # only the generator needs them
            with open(path, 'w') as f:
                json.dump({'credit': f'Circle Of Inevitability - {SHOP.title}: {credits[i]}. Generated by tools/model_gen/{SHOP.folder}.',
                           **({'enlarge': enlarge} if enlarge > 1 else {}), 'textures': pics, 'elements': _short(elements)}, f, separators=(',', ':'))
            out.append(path)
        if title in listed and listed[title][0] != name:
            raise ValueError(f'{title}: the {listed[title][0]} shelf has a model of that name already')
        listed[title] = (name, len(ready), int(glide), *room)
        print(f'  {name}/{title}: {len(ready[0][0])} pieces' + (f' x {len(ready)}' if len(ready) > 1 else '') + (f', enlarge {enlarge}' if enlarge > 1 else ''))
    for pic in sorted(wanted):
        path, made = os.path.join(textures_at, pic + '.png'), PLATES[pic]()
        made.save(path)
        if pic in MOVES:
            ticks, smooth, n = MOVES[pic]
            with open(path + '.mcmeta', 'w') as f:
                json.dump({'animation': {'frametime': ticks, 'interpolate': smooth, 'width': made.width, 'height': made.height // n}}, f)
    USED.update(wanted)
    order = list(SHOP.shelves)
    with open(os.path.join(assets, SHOP.catalog), 'w') as f:
        f.write(f'# Made by tools/model_gen/{SHOP.folder}, read by particles/fx/ModelShelf.java.\n')
        f.write(f'# materials {len(cells)} {_mark(cells, img.size)} (where they lie on materials.png)\n')
        f.write('# name shelf frames smooth width height depth bottom (blocks) look (g glows, d dim light, u unshaded, s see-through)\n')
        for title, line in sorted(listed.items(), key=lambda kv: (order.index(kv[1][0]), kv[0])):
            f.write(' '.join(str(v) for v in (title, *line)) + '\n')
        f.write('# set name scale model:frame ...   (models played over each other: the same place, turn and scale)\n')
        for title, (scale, parts) in SETS.items():
            f.write(f'set {title} {scale:.4g} ' + ' '.join(f'{p}:{i}' for p, i in parts) + '\n')
    return out


def scripts(only=()):
    """Loads textures.py and every shelf's script. The materials come first: their places on the shared picture stay the same."""
    sys.path.insert(0, SHOP.home)
    __import__('textures')
    for name in SHOP.shelves:
        if (not only or name in only) and os.path.exists(os.path.join(SHOP.home, name + '.py')):
            __import__(name)


def says_of(fn):
    return ' '.join((fn.__doc__ or '').split())


def listing(assets, doc):
    """Puts a table for every shelf into the doc, between its two marks."""
    rows, out = catalogue(assets), []
    for name, heading in SHOP.shelves.items():
        out += [f'### {heading} (`{name}`)', '', '| Model | Frames | Wide x high x deep (blocks) | What it is |', '|---|---|---|---|']
        for title, fn in SHELVES.get(name, {}).items():
            _, count, _, w, h, d, _, _ = rows[title]
            out.append(f'| `{title}` | {count} | {float(w):.1f} x {float(h):.1f} x {float(d):.1f} | {says_of(fn).replace("|", "/")} |')
        out.append('')
    if SETS:
        out += ['### Sets (played over each other)', '', '| Set | Scale | Its models (frame) |', '|---|---|---|']
        out += [f'| `{name}` | {scale:.4g} | ' + ', '.join(f'`{p}` ({i})' for p, i in parts) + ' |' for name, (scale, parts) in SETS.items()] + ['']
    with open(doc) as f:
        before, _, rest = f.read().partition('<!-- models -->')
    after = rest.partition('<!-- end of models -->')[2]
    with open(doc, 'w') as f:
        f.write(before + '<!-- models -->\n' + '\n'.join(out) + '<!-- end of models -->' + after)


def main(doc=''):
    parser = argparse.ArgumentParser(description=doc, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('assets', help='src/main/resources/assets/circle_of_inevitability')
    parser.add_argument('--models', default='', help='only these: a shelf, a shelf/beginning of a name, or shelf/=name')
    parser.add_argument('--list', default='', metavar='MODELS.md', help='also write the list of models in this doc')
    args = parser.parse_args()
    only, count = args.models.split(), 0
    scripts()
    if only:
        img, cells = _kit.atlas()
        _in_place(args.assets, cells, img.size)
    for name in SHOP.shelves:
        wanted = [o.partition('/')[2] for o in only if o.partition('/')[0] == name]
        if (wanted or not only) and SHELVES.get(name):
            count += len(write(args.assets, name, [w for w in wanted if w]))
    if not only:                                                       # pictures that nothing shows any more
        textures_at = os.path.join(args.assets, 'textures/model_fx', SHOP.folder)
        for f in os.listdir(textures_at):
            if f.partition('.')[0] not in USED | {'materials'} and f.endswith(('.png', '.mcmeta')):
                os.remove(os.path.join(textures_at, f))
    print(f'{count} files')
    if args.list:
        listing(args.assets, args.list)


def look_assets():
    """src/main/resources/assets/circle_of_inevitability: for pictures the mod has already."""
    return os.path.join(TOOLS, '../../src/main/resources/assets', NAMESPACE)
