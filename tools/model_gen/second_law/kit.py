"""The building set of the Second Law models. It is the Eternal Edict's set (../blade_of_fate/kit.py: boxes, sticks, pictures;
sculpt.py: figures and cloth; art.py: ink and shading) with this pathway's folder and a few shapes of its own:

    blister(m, name, c, normal, r, swell)      a sore standing on a skin
    ball(m, name, c, r, look)                  a round lump, 'dent' makes it uneven
    puff(m, name, c, r, seed)                  a small cloud of lumps
    card(m, name, c, w, h, front, back)        a sheet of paper with an edge
    text(ink, words, x, y, k)                  block letters

A model is a function under @model(...) returning a Sculpt or a list of frames; coordinates are round 0 with the front at -Z
and the feet at y 0 (pivot 8, 0, 8 in the game). Colours: textures.py (materials) and its plates.
"""
import importlib.util
import json
import math
import os
import sys
from contextlib import contextmanager

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
OTHER = os.path.join(HERE, '../blade_of_fate')
NAMESPACE, FOLDER = 'circle_of_inevitability', 'second_law'


def borrow(name):
    """A script of ../blade_of_fate under a name of its own, so its 'kit' and ours never meet."""
    alias = 'blade_of_fate_' + name
    if alias not in sys.modules:
        spec = importlib.util.spec_from_file_location(alias, os.path.join(OTHER, name + '.py'))
        sys.modules[alias] = module = importlib.util.module_from_spec(spec)
        path = list(sys.path)
        spec.loader.exec_module(module)
        sys.path[:] = path                                             # their kit.py puts its own folder first
    return sys.modules[alias]


_kit, art = borrow('kit'), borrow('art')
Model, turn, material, plate, model = _kit.Model, _kit.turn, _kit.material, _kit.plate, _kit.model
CELL, MATERIALS, PLATES, MODELS = _kit.CELL, _kit.MATERIALS, _kit.PLATES, _kit.MODELS
sys.modules.setdefault('kit', sys.modules[__name__])                  # sculpt.py asks for 'kit'
_sculpt = borrow('sculpt')
Sculpt, place, around, unit = _sculpt.Sculpt, _sculpt.place, _sculpt.around, _sculpt.unit


# ------------------------------------------------------------------ shapes

def facing(at, normal, spin=0.0):
    """A place on a skin: its up (+Y) stands away along 'normal'."""
    n = unit(normal)
    side = np.cross(n, (0, 0, 1) if abs(n[2]) < .9 else (0, 1, 0))
    x = unit(side)
    z = np.cross(x, n)
    m = np.eye(4)
    m[:3, 0], m[:3, 1], m[:3, 2], m[:3, 3] = x, n, z, at
    s = np.eye(4)
    s[:3, :3] = turn('y', spin)
    return m @ s


def lathe(m, name, rows, look, segs=8, back=None, lap=1.04, dent=None, cx=0.0, cz=0.0, squash=1.0):
    """A round body from (radius, height) rows, the top row first. dent(row, seg) scales a radius."""
    grid = [[around(s / segs, r * (dent(i, s) if dent else 1), r * squash * (dent(i, s) if dent else 1), y, cx, cz) for s in range(segs)] for i, (r, y) in enumerate(rows)]
    m.skin(name, grid, look, back=back, lap=lap)


def lid(m, name, c, r, look, normal=(0, 1, 0), segs=8):
    """Closes a round body: two (for eight sides) or three (for twelve) squares turned against each other fill its last ring."""
    many = 3 if segs % 6 == 0 else 2
    n = unit(normal)
    side = unit(np.cross(n, (0, 0, 1) if abs(n[2]) < .9 else (1, 0, 0)))
    other = np.cross(n, side)
    for i in range(many):
        a = math.pi / 2 / many * i + math.pi / segs
        m.panel(f'{name}_{i}', np.array(c, float) + n * .012 * i, side * math.cos(a) + other * math.sin(a), n, r * 1.56, r * 1.56, look)


def blister(m, name, c, normal, r, swell=1.0, look='blister', segs=8, seed=0):
    """A swollen sore of radius r. swell: 0 flat and spent, 1 full, 1.6 about to burst."""
    h = r * .95 * swell
    wide = r * (1 + .12 * max(0, swell - 1)) * (1.15 if swell < .3 else 1)
    with m.turned(facing(c, normal, seed * 37)):
        rows = [(wide * .3, h), (wide * .72, h * .8), (wide * .97, h * .34), (wide * 1.18, -.12 * r)]
        lathe(m, name, rows, '@' + look, segs)
        lid(m, name + '_lid', (0, h - .01, 0), wide * .32, ('@' + look, .4, 0, .52, .08), segs=segs)


def ball(m, name, c, r, look, segs=8, rows=4, dent=0.0, seed=0, tall=1.0):
    """A lump. look: a plate (stretched round it, top to bottom) or a material."""
    rnd = np.random.RandomState(seed).rand(rows + 1, segs)
    first = .12 if rows > 3 else .17
    turns = [first + (1 - 2 * first) * i / (rows - 1) for i in range(rows)]
    ring = [(r * math.sin(math.pi * t), c[1] + r * tall * math.cos(math.pi * t)) for t in turns]
    lathe(m, name, ring, look, segs, dent=lambda i, s: 1 - dent * rnd[i, s], cx=c[0], cz=c[2], lap=1.06)
    top, low = (look, look) if not look.startswith('@') else ((look, .3, 0, .5, .14), (look, .3, .86, .5, 1))
    lid(m, name + '_top', (c[0], ring[0][1], c[2]), ring[0][0], top, segs=segs)
    lid(m, name + '_low', (c[0], ring[-1][1], c[2]), ring[-1][0], low, (0, -1, 0), segs)


def puff(m, name, c, r, seed=0, lumps=5, look='@spore', segs=6, spread=.62):
    """A cloud of lumps round c, about r wide."""
    rnd = np.random.RandomState(seed)
    ball(m, f'{name}_0', c, r * .72, look, segs + 2, 4, .12, seed)
    for i in range(1, lumps):
        a = math.tau * (i / (lumps - 1) + rnd.rand() * .15)
        k = .36 + rnd.rand() * .2
        at = (c[0] + math.cos(a) * r * spread, c[1] + (rnd.rand() - .5) * r * .8, c[2] + math.sin(a) * r * spread)
        ball(m, f'{name}_{i}', at, r * k, look, segs + 1, 4, .12, seed + i)


def card(m, name, c, w, h, front, back=None, thick=.3, edge='paper_edge', up=(0, 1, 0), normal=(0, 0, -1)):
    """A sheet of paper. front, back: plates or materials; back is mirrored so that it reads right from behind."""
    look = lambda p: p if p in MATERIALS or isinstance(p, tuple) else '@' + p
    m.panel(name, c, up, normal, w, h, look(front), look(back or front), thick, edge)


def on_ground(m, name, pic, size=32.0, y=.12, x=0.0, z=0.0, both=False):
    """A flat picture on the floor, its top to the front."""
    m.panel(name, (x, y, z), (0, 0, -1), (0, 1, 0), size, size, '@' + pic, ('@' + pic, 0, 1, 1, 0) if both else None)


# ------------------------------------------------------------------ letters: 5 x 7, rows from the top

FONT = {
    'A': '01110 10001 10001 11111 10001 10001 10001', 'C': '01111 10000 10000 10000 10000 10000 01111', 'D': '11110 10001 10001 10001 10001 10001 11110',
    'E': '11111 10000 10000 11110 10000 10000 11111', 'F': '11111 10000 10000 11110 10000 10000 10000', 'G': '01111 10000 10000 10111 10001 10001 01110',
    'I': '11111 00100 00100 00100 00100 00100 11111', 'L': '10000 10000 10000 10000 10000 10000 11111', 'M': '10001 11011 10101 10101 10001 10001 10001',
    'N': '10001 11001 10101 10101 10011 10001 10001', 'O': '01110 10001 10001 10001 10001 10001 01110', 'P': '11110 10001 10001 11110 10000 10000 10000',
    'R': '11110 10001 10001 11110 10100 10010 10001', 'S': '01111 10000 10000 01110 00001 00001 11110', 'T': '11111 00100 00100 00100 00100 00100 00100',
    'U': '10001 10001 10001 10001 10001 10001 01110', 'V': '10001 10001 10001 10001 10001 01010 00100', 'Y': '10001 10001 01010 00100 00100 00100 00100',
    'H': '10001 10001 10001 11111 10001 10001 10001', 'K': '10001 10010 10100 11000 10100 10010 10001', 'B': '11110 10001 10001 11110 10001 10001 11110',
    '!': '00100 00100 00100 00100 00100 00000 00100', '?': '01110 10001 00001 00110 00100 00000 00100', ' ': '00000 ' * 6 + '00000'}


def text(ink, words, x, y, k=1.0, angle=0.0, bold=1.0, middle=True):
    """Block letters, a pixel of them k units wide, round (x, y) or from it; angle in degrees, clockwise."""
    c, s = math.cos(math.radians(angle)), math.sin(math.radians(angle))
    wide = len(words) * 6 - 1
    x0, y0 = (-wide / 2, -3.5) if middle else (0, 0)
    for n, letter in enumerate(words):
        for r, row in enumerate(FONT[letter].split()):
            for q, on in enumerate(row):
                if on == '1':
                    a, b, e = (x0 + n * 6 + q) * k, (y0 + r) * k, k * bold
                    ink.poly([(x + px * c - py * s, y + px * s + py * c) for px, py in ((a, b), (a + e, b), (a + e, b + k), (a, b + k))])
    return ink


# ------------------------------------------------------------------ writing

def write(assets):
    """Every registered model, the plates they use and the shared materials."""
    folder, models, out = os.path.join(assets, 'textures/model_fx', FOLDER), os.path.join(assets, 'models/model_fx', FOLDER), []
    os.makedirs(folder, exist_ok=True)
    os.makedirs(models, exist_ok=True)
    for old in (folder, models):                                      # what is not made any more goes
        for name in os.listdir(old):
            if name.endswith(('.json', '.png')):
                os.remove(os.path.join(old, name))
    img, cells = _kit.atlas()
    img.save(os.path.join(folder, 'materials.png'))
    out.append(os.path.join(folder, 'materials.png'))
    wanted = set()
    for (_, name), fn in MODELS.items():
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
            textures = {u: ref + ('materials' if u == '0' else u) for u in sorted(used)}
            textures['particle'] = next(iter(textures.values()))
            path = os.path.join(models, name + (f'_{i}' if isinstance(made, list) else '') + '.json')
            with open(path, 'w') as f:
                json.dump({'credit': f'Circle Of Inevitability - Second Law: {m.credit} Generated by tools/model_gen/second_law.',
                           **({'enlarge': enlarge} if enlarge > 1 else {}), 'textures': textures, 'elements': elements}, f, separators=(',', ':'))
            out.append(path)
    for name in sorted(wanted):
        path = os.path.join(folder, name + '.png')
        PLATES[name]().save(path)
        out.append(path)
    return out
