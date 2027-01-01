"""Draws the four forging minigames without the game, the way the game would.

StationsDump.java runs the game's own classes (GaugeShape, CrucibleShape, AnvilShape, BasinShape, AltarShape), so every block, rune and
line in these pictures is where the game puts it. The stations themselves are read out of their block models, with stand-ins for the game's own
textures. The graphics card is played by fate_spindle/ladies_preview.py, with the game's rules.

  J=src/main/java/net/lukario/circleofinevitability
  javac -d /tmp/forge $J/particles/fx/LiveMesh.java $J/item/spirit_forge/station/ForgeTuning.java \\
      $(grep -L "net.minecraft" $J/client/spirit_forge/station/*.java) tools/model_gen/spirit_forge/StationsDump.java
  python3 tools/model_gen/spirit_forge/stations_preview.py /tmp/forge OUT.png [crucible anvil basin altar]

Needs Pillow and numpy.
"""
import json
import math
import os
import struct
import subprocess
import sys
from multiprocessing import Pool
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent / 'fate_spindle'))
sys.path.insert(0, str(HERE))
import ladies_preview as lp                                                # noqa: E402
import stations_fx as fx                                                   # noqa: E402
from ladies_preview import Camera, Canvas, font                            # noqa: E402

ROOT = HERE.parents[2]
ASSETS = ROOT / 'src/main/resources/assets/circle_of_inevitability'
OUTLINES = ROOT / 'src/main/resources/data/circle_of_inevitability/circle_of_inevitability/forge_outline'
CLASSES = '/tmp/forge'
VEINS = {9: '9FB4C8', 8: '5FC9B4', 7: '58C95A', 6: '3FA2F0', 5: '5B66F2', 4: 'A04BF0', 3: 'E8388F', 2: 'F0452A', 1: 'FFB020', 0: 'FFF3D0'}
SMITH = (.5, 1.62, -.95)                                                   # the smith's eyes before the station
SIZE = tuple(int(v) for v in os.environ.get('SIZE', '460x400').split('x'))
NIGHT, DAY = (11 << 4, .5), (15 << 20, 1)                                  # the game's packed light, how light the world is


# ---- the stations' blocks, with stand-ins for the game's textures

def stand_in(name):
    """Something like the game's texture of this name, 16 x 16."""
    n = fx.noise(16, 16, sum(map(ord, name)), 3)
    base = {'bricks': '8C5648', 'polished_blackstone': '36333C', 'blackstone': '2C2A33', 'magma': 'C84E14', 'dark_oak_planks': '452C16', 'cut_copper': 'BE6A4C', 'copper_block': 'C26E50',
            'anvil': '46464A', 'iron_block': 'D8D8D8', 'amethyst_block': '8A64C4', 'polished_deepslate': '48484C', 'chiseled_deepslate': '3A3A3E', 'gold_block': 'F2CB46'}.get(name, '808080')
    px = np.ones((16, 16, 4))
    px[..., :3] = fx.rgb(base) / 255 * (.86 + .28 * n[..., None])
    if name == 'bricks':
        for y in range(16):
            for x in range(16):
                if y % 4 == 3 or (x + (y // 4 % 2) * 4) % 8 == 7:
                    px[y, x, :3] = np.array([.60, .55, .52]) * (.9 + .2 * n[y, x])
    if name in ('cut_copper', 'polished_deepslate', 'polished_blackstone', 'iron_block', 'gold_block', 'dark_oak_planks', 'copper_block'):
        px[0, :, :3] *= 1.18
        px[:, 0, :3] *= 1.1
        px[-1, :, :3] *= .72
        px[:, -1, :3] *= .78
    if name in ('cut_copper', 'dark_oak_planks'):
        px[7::8, :, :3] *= .74
        px[8, :, :3] *= 1.15
    if name == 'chiseled_deepslate':
        px[3, 3:13, :3] *= .6
        px[12, 3:13, :3] *= 1.4
        px[3:13, 3, :3] *= .6
        px[3:13, 12, :3] *= 1.3
    if name == 'magma':
        px[..., :3] = np.where((n > .5)[..., None], px[..., :3] * 1.35, px[..., :3] * .35)
    px[..., :3] = np.clip(px[..., :3], 0, 1)
    return px


def block(station, eye, light):
    """The station's block model as one mesh, and its textures as one sheet."""
    model = json.loads((ASSETS / f'models/block/{station}.json').read_text())
    names = sorted({t.split('/')[-1] for t in model['textures'].values()})
    sheet = np.concatenate([stand_in(n) for n in names], 1)
    p, c, l = [], [], []
    for e in model['elements']:
        (x0, y0, z0), (x1, y1, z1) = e['from'], e['to']
        for side, face in e['faces'].items():
            name = model['textures'][face['texture'][1:]].split('/')[-1]
            i = names.index(name)
            corners, n, (u0, v0, u1, v1) = {
                'up': (((x0, y1, z0), (x0, y1, z1), (x1, y1, z1), (x1, y1, z0)), (0, 1, 0), (x0, z0, x1, z1)),
                'down': (((x0, y0, z1), (x0, y0, z0), (x1, y0, z0), (x1, y0, z1)), (0, -1, 0), (x0, 16 - z1, x1, 16 - z0)),
                'north': (((x1, y1, z0), (x1, y0, z0), (x0, y0, z0), (x0, y1, z0)), (0, 0, -1), (16 - x1, 16 - y1, 16 - x0, 16 - y0)),
                'south': (((x0, y1, z1), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1)), (0, 0, 1), (x0, 16 - y1, x1, 16 - y0)),
                'west': (((x0, y1, z0), (x0, y0, z0), (x0, y0, z1), (x0, y1, z1)), (-1, 0, 0), (z0, 16 - y1, z1, 16 - y0)),
                'east': (((x1, y1, z1), (x1, y0, z1), (x1, y0, z0), (x1, y1, z0)), (1, 0, 0), (16 - z1, 16 - y1, 16 - z0, 16 - y0))}[side]
            uv = ((u0, v0), (u0, v1), (u1, v1), (u1, v0))
            shade = {'up': 1, 'down': .5, 'north': .8, 'south': .8}.get(side, .6)
            fine = 4                                       # small faces, so that the sorting of the game's own depth does not matter here
            q = np.array(corners, float) / 16
            row = [[*(q[k] - eye), (i + min(max(uv[k][0] / 16, 0), .999)) / len(names), min(max(uv[k][1] / 16, 0), .999), *(.2, 1, -.7)] for k in range(4)]
            p.append(row)
            own = 1 if name == 'magma' else light
            c.append([[shade * (.75 + .25 * shade)] * 3 + [1]] * 4)
            l.append([own] * 4)
            assert fine
    return (np.array(p, float), np.array(c, float), np.array(l, float)), sheet


def picture_of(image, at, size, turn, eye, thick=.03, light=.8):
    """An item's picture standing (or lying) in the world, for the things the game draws as items."""
    px = np.asarray(image.convert('RGBA')).astype(float) / 255
    out_p, out_c = [], []
    for k in np.linspace(-.5, .5, 5):
        for way in (1, -1):
            q = np.array([(-.5, .5, k * thick / size), (-.5, -.5, k * thick / size), (.5, -.5, k * thick / size), (.5, .5, k * thick / size)]) * size
            uv = [(0, 0), (0, 1), (1, 1), (1, 0)]
            if way < 0:
                q, uv = q[::-1], uv[::-1]
            q = q @ turn.T + at - eye
            out_p.append([[*q[i], min(uv[i][0], .999), min(uv[i][1], .999), .2, 1, -.7] for i in range(4)])
            f = 1 if abs(k) == .5 else .6
            out_c.append([[f, f, f, 1]] * 4)
    return (np.array(out_p, float), np.array(out_c, float), np.full((len(out_p), 4), light)), px


# ---- what the game's classes make

def dump(lines):
    env = {k: v for k, v in os.environ.items() if k != 'JAVA_TOOL_OPTIONS'}
    data = subprocess.run(['java', '-cp', CLASSES, 'net.lukario.circleofinevitability.client.spirit_forge.station.StationsDump'], input='\n'.join([*lines, 'draw']).encode(),
                          stdout=subprocess.PIPE, check=True, env=env).stdout
    out, at, kind = [], 0, np.dtype([('p', '>f4', 8), ('c', '>u4'), ('l', '>u4')])
    for _ in range(3):
        n = struct.unpack_from('>i', data, at)[0]
        raw = np.frombuffer(data, kind, n * 4, at + 4).reshape(n, 4)
        at += 4 + n * 160
        colour = np.stack([(raw['c'] >> s & 255) / 255 for s in (16, 8, 0, 24)], -1)
        out.append((raw['p'].astype(np.float64), colour, (raw['l'] >> 4 & 15) / 15))
    return out


def shape(name, **fields):
    text = lambda v: str(v).lower() if isinstance(v, bool) else ','.join(map(str, v)) if isinstance(v, (list, tuple)) else str(v)
    return ' '.join([name, *(f'{k}={text(v)}' for k, v in fields.items())])


def scene(job):
    label, station, lines, kw = job
    eye, target, fov = kw.get('eye', SMITH), kw.get('target', (.5, .95, .5)), kw.get('fov', 62)
    world, size = kw.get('world', 'dark'), kw.get('size', SIZE)
    camera = Camera(eye, target, fov)
    canvas = Canvas(camera, size, world, 0.0)
    packed, day = DAY if world == 'day' else NIGHT
    own = 0 if world == 'day' else .62
    for dx, name in [(0, station), *kw.get('beside', ())]:
        mesh, tex = block(name, camera.eye - np.array([dx, 0, 0]), own)
        canvas.faces(mesh, tex, 'solid')
    solid, soft, glow = dump([f'at {eye[0]} {eye[1]} {eye[2]} {packed} {day}', *lines])
    for item in kw.get('items', ()):
        mesh, tex = picture_of(*item, camera.eye)
        canvas.faces(mesh, tex, 'solid')
    sheet = np.asarray(fx.stations_sheet()).astype(float) / 255
    for mesh, way in ((solid, 'solid'), (soft, 'soft'), (glow, 'glow')):
        canvas.faces(mesh, sheet, way)
    picture = canvas.picture()
    d = ImageDraw.Draw(picture)
    d.text((8, 7), label, fill=(0, 0, 0), font=font(13))
    d.text((7, 6), label, fill=(236, 240, 246), font=font(13))
    return picture


# ---- outlines and what the hammer makes of them

def outline(weapon, sequence):
    levels = json.loads((OUTLINES / f'{weapon}.json').read_text())['levels']
    fits = [l for l in levels if l['from_sequence'] >= sequence]
    return min(fits, key=lambda l: l['from_sequence'])['rows']


def numbers(rows):
    return [0 if c == '.' else int(c) for row in rows for c in row]


def bar(wanted, columns):
    """The bar at the start: the same metal in a block in the middle, 4 thick at most."""
    rows, total = len(wanted) // columns, sum(wanted)
    cells, high = [0] * len(wanted), max(1, min(rows, round(math.sqrt(total / 4 / 2))))
    wide = math.ceil(total / 4 / high)
    spots = sorted(((abs(r - (rows - 1) / 2), abs(c - (columns - 1) / 2), r * columns + c) for r in range(rows) for c in range(columns)
                    if abs(r - (rows - 1) / 2) <= high / 2 and abs(c - (columns - 1) / 2) <= wide / 2))
    k = 0
    while total > 0:
        cells[spots[k % len(spots)][2]] += 1
        total -= 1
        k += 1
    return cells


def struck(cells, wanted, columns, strikes):
    """That many good strikes: from the thickest wrong place toward what is missing."""
    cells, n = list(cells), len(cells)
    for _ in range(strikes):
        over = [i for i in range(n) if cells[i] > wanted[i]]
        if not over:
            break
        best = None
        for i in over:
            r, c = divmod(i, columns)
            for j in [r * columns + c + d for d, ok in ((-1, c > 0), (1, c < columns - 1)) if ok] + [i + d for d in (-columns, columns) if 0 <= i + d < n]:
                if cells[j] < cells[i]:
                    gain = (wanted[j] - cells[j]) * 2 + (cells[i] - wanted[i]) + .5 * abs(c - columns / 2)
                    if best is None or gain > best[0]:
                        best = gain, i, j
        if best is None:
            break
        for _ in range(2):
            if cells[best[1]] > cells[best[2]]:
                cells[best[1]] -= 1
                cells[best[2]] += 1
    return cells


def nearly(wanted, columns, wrong):
    """The finished shape but for a few units that still lie one cell beside where they belong."""
    cells, rng, inside = list(wanted), np.random.default_rng(5), [i for i, t in enumerate(wanted) if t > 0]
    for _ in range(wrong):
        i = int(rng.choice(inside))
        r, c = divmod(i, columns)
        beside = [r * columns + c + d for d in (-1, 1) if 0 <= c + d < columns] + [i + d for d in (-columns, columns) if 0 <= i + d < len(cells)]
        j = int(rng.choice(beside))
        if cells[i] > 0:
            cells[i] -= 1
            cells[j] += 1
    return cells


def vein(sequence):
    return '0x' + VEINS[sequence]


def metal(sequence):
    return 0 if sequence >= 7 else 1 if sequence >= 4 else 2


# ---- the pictures

def crucible():
    look = dict(eye=(.62, 1.75, -1.35), target=(.34, 1.1, .5), fov=62)
    gauge = lambda **k: shape('gauge', **{**dict(shown=1, smelting=True, temperature=64, bandCentre=62, bandHalf=12, progress=.4, burn=0, fuel=900, vein=vein(7), time=40), **k})
    pot = lambda **k: shape('crucible', **{**dict(hasMetal=True, hasIngot=True, smelting=True, metal=0, vein=vein(7), temperature=64, progress=.4, time=40), **k})
    sword = '/'.join(outline('spirit_sword', 0))
    return [('1 crucible: three bars and the spirit ingot', 'spirit_crucible', [pot(smelting=False, temperature=5)], look),
            ('pumping, the heat is in the band', 'spirit_crucible', [pot(progress=.28), gauge(progress=.28)], look),
            ('too cold', 'spirit_crucible', [pot(progress=.5, temperature=33), gauge(progress=.5, temperature=33, bandCentre=57)], look),
            ('too hot: it burns', 'spirit_crucible', [pot(progress=.8, temperature=93, vein=vein(3), metal=2), gauge(progress=.8, temperature=93, bandHalf=7, burn=.75, fuel=150, vein=vein(3), time=43)], look),
            ('done: white hot', 'spirit_crucible', [shape('crucible', billet=True, heat=.95, metal=0, vein=vein(7), time=60), gauge(smelting=False, temperature=60)], look),
            ('a blade is heated again', 'spirit_crucible', [shape('crucible', billet=True, heat=.5, metal=0, vein=vein(7), time=60, blade=sword), gauge(smelting=False, temperature=34)], look),
            ('by day, 3 blocks away', 'spirit_crucible', [pot(progress=.6), gauge(progress=.6, bandCentre=66, temperature=70)], dict(eye=(1.1, 1.62, -2.6), target=(.4, 1.0, .5), fov=50, world='day'))]


def anvil():
    look = dict(eye=(.46, 1.72, -.62), target=(.5, .80, .46), fov=60)

    def work(weapon, sequence, strikes, heat, **k):
        rows = outline(weapon, sequence)
        wanted, columns = numbers(rows), len(rows[0])
        cells = nearly(wanted, columns, -strikes) if strikes < 0 else struck(bar(wanted, columns), wanted, columns, strikes)
        return shape('anvil', **{**dict(columns=columns, rows=len(rows), cells=cells, wanted=wanted, outline=True, billet=True, playing=True, heat=heat, metal=metal(sequence), strikesLeft=max(1, 46 - strikes),
                                        coldStrikes=0, time=44), **k})
    return [('2 anvil: the bar under the ghost of a sword', 'spirit_anvil', [work('spirit_sword', 9, 0, .97, strikesLeft=34)], look),
            ('half way, orange; the aimed cell', 'spirit_anvil', [work('spirit_sword', 9, 14, .66, strikesLeft=20, aimed=29)], look),
            ('the blow', 'spirit_anvil', [work('spirit_katana', 6, 22, .74, strikesLeft=41, struckCell=52, struckAge=2.2)], look),
            ('red; nearly there', 'spirit_anvil', [work('spirit_sword', 3, -7, .42, strikesLeft=12, aimed=71)], look),
            ('dark: a strike now would be cold', 'spirit_anvil', [work('spirit_scythe', 6, -16, .17, strikesLeft=17, coldStrikes=2, aimed=61)], look),
            ('by day, a diamond spear', 'spirit_anvil', [work('spirit_spear', 6, 26, .88, strikesLeft=4)], dict(look, world='day')),
            ('from beside', 'spirit_anvil', [work('spirit_rapier', 3, 20, .8, strikesLeft=58)], dict(eye=(1.75, 1.5, -.5), target=(.5, .85, .5), fov=46))]


def basin():
    look = dict(eye=(.5, 1.66, -1.15), target=(.5, 1.06, .5), fov=62)
    sword, katana = '/'.join(outline('spirit_sword', 0)), '/'.join(outline('spirit_katana', 0))
    stone = Image.open(ASSETS / 'textures/item/beyonder_characteristic.png')
    water = lambda **k: shape('basin', **{**dict(water=3, time=44, metal=0, vein=vein(7), heatBefore=.82), **k})
    work = lambda p, x, y=0.0, **k: water(**{**dict(water=2, billet=True, quenching=True, progress=p, leanX=x, leanY=y, blade=sword), **k})
    return [('3 basin: a Characteristic floats in the water', 'spirit_basin', [water()], dict(look, items=[(stone.crop((0, 0, stone.width, stone.width)), np.array((.5, .84, .5)), .34, lp.rot('y', 25) @ lp.rot('x', -35))])),
            ('it goes in', 'spirit_basin', [work(.02, .05)], look),
            ('held straight', 'spirit_basin', [work(.25, .12)], look),
            ('it leans: back to the left', 'spirit_basin', [work(.42, .82)], look),
            ('from Sequence 6 up: both ways', 'spirit_basin', [work(.6, -.35, .5, bothWays=True, blade=katana, metal=2, vein=vein(2))], look),
            ('nearly cold', 'spirit_basin', [work(.9, -.1)], look),
            ('by day', 'spirit_basin', [work(.3, -.55)], dict(look, world='day'))]


def altar():
    look = dict(eye=(.5, 1.78, -1.12), target=(.5, 1.08, .5), fov=60)
    sword, scythe = '/'.join(outline('spirit_sword', 0)), '/'.join(outline('spirit_scythe', 0))
    at = [v for i in range(5) for v in (round(.5 + (i - 2) * .22, 3), 1.35, .5)]
    off = [1000] * 5
    lit = lambda i, age: [age if k == i else 1000 for k in range(5)]
    work = lambda **k: shape('altar', **{**dict(billet=True, runes=1, at=at, litAge=off, row=4, done=0, light=0, metal=1, vein=vein(4), blade=sword, time=44), **k})
    hilt = (leather(), np.array((2.6 / 16, 13 / 16 + .03, 3.6 / 16)), .30, lp.rot('y', 20) @ lp.rot('x', -90))
    weapon = (weapon_picture(), np.array((.5, 13 / 16 + .34, .5)), .78, lp.rot('y', 180 - 14) @ lp.rot('z', -45))
    return [('4 altar: the quenched blade', 'spirit_altar', [work(runes=0, row=0)], look),
            ('the altar plays the row', 'spirit_altar', [work(showing=True, litAge=lit(3, 2))], dict(look, items=[hilt])),
            ('the smith repeats it; one is aimed at', 'spirit_altar', [work(done=2, light=.5, aimed=1)], dict(look, items=[hilt])),
            ('a right rune', 'spirit_altar', [work(done=3, light=.72, aimed=0, litAge=lit(0, 2.2))], dict(look, items=[hilt])),
            ('two wrong runes left their cracks', 'spirit_altar', [work(done=1, light=.2, wrong=2, metal=2, vein=vein(1), row=7, blade=scythe)], dict(look, items=[hilt])),
            ('awake', 'spirit_altar', [work(finished=True, billet=False, runes=0, finishedAge=12)], dict(look, items=[weapon])),
            ('by day', 'spirit_altar', [work(done=2, light=.5, aimed=3, litAge=lit(2, 3))], dict(look, world='day', items=[hilt]))]


def leather():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.polygon([(3, 3), (12, 2), (14, 9), (11, 13), (4, 12), (2, 8)], fill=(150, 84, 46, 255), outline=(74, 38, 20, 255))
    d.line([(5, 5), (11, 4)], fill=(190, 116, 68, 255))
    d.line([(6, 10), (10, 11)], fill=(112, 60, 32, 255))
    return img


def weapon_picture():
    """A stand-in for the finished sword (its own model is part 2's)."""
    img = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    for a, b, c, w in (((3, 28), (9, 22), (74, 44, 26), 3), ((6, 19), (12, 25), (60, 64, 74), 3), ((10, 21), (29, 2), (52, 60, 74), 6), ((10, 21), (28, 3), (150, 205, 205), 4), ((11, 20), (27, 4), (176, 96, 255), 1)):
        d.line([a, b], fill=(*c, 255), width=w)
    return img


def main():
    global CLASSES
    CLASSES, target = sys.argv[1], sys.argv[2]
    wanted = sys.argv[3:] or ['crucible', 'anvil', 'basin', 'altar']
    rows = [{'crucible': crucible, 'anvil': anvil, 'basin': basin, 'altar': altar}[w]() for w in wanted]
    jobs = [job for row in rows for job in row]
    with Pool(initializer=start, initargs=(CLASSES,)) as pool:
        pictures = pool.map(scene, jobs, chunksize=1)
    w, h = pictures[0].size
    out = Image.new('RGB', (max(len(r) for r in rows) * w, len(rows) * h), (18, 19, 24))
    k = 0
    for y, row in enumerate(rows):
        for x in range(len(row)):
            out.paste(pictures[k], (x * w, y * h))
            k += 1
    Path(target).parent.mkdir(parents=True, exist_ok=True)
    out.save(target)
    print('wrote', target, out.size)


def start(classes):
    global CLASSES
    CLASSES = classes


if __name__ == '__main__':
    main()
