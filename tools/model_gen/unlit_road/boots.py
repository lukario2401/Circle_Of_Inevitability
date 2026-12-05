"""The Unlit Road, the uniqueness of the Darkness pathway: a pair of night-black boots. Their leather is the sky of a
moonless night, black at the sole and deep violet toward the knee; a violet cuff with a silver rim, a silver strap at the ankle, a crescent
moon on the outer side, and a closed silver eye (sleep) sits on each shin. No toes: the boot keeps to the leg. The soles are pure black.

One geometry for both looks:

  unlit_road/boots.worn.json        the worn boots, in leg-model pixels (y down from the hip, the foot at y 12), one
                                    list of cubes per leg part; read by client/uniqueness/WornJsonModel
  models/item/unlit_road_uniqueness.json   the pair side by side as the 3-D item
  textures/item/unlit_road_uniqueness.png and textures/entity/equipment/humanoid/unlit_road_uniqueness.png
                                    the shared atlas (128x64, 32x16 regions)

Run from any directory: python tools/model_gen/unlit_road/boots.py   (Pillow required)
"""
import json
import math
import random
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[3]
ASSETS = ROOT / 'src/main/resources/assets/circle_of_inevitability'
NS = 'circle_of_inevitability:'
ID = 'unlit_road_uniqueness'
W, H = 128, 64
REGIONS = {'leather': (0, 0), 'leather_dark': (32, 0), 'violet': (64, 0), 'silver': (96, 0),
           'sole': (0, 16), 'shadow': (32, 16), 'star': (64, 16), 'moon': (96, 16), 'shadow_tip': (0, 32)}


def boot(side):
    """The cubes of one boot: (origin, size, region) in leg pixels. side -1 = right leg (outer face at -x), +1 = left.

    Clean and close to the leg: no toe, one smooth shaft from the knee down, a thin flat sole, a violet cuff with a
    silver rim, one silver strap at the ankle, a closed eye on the shin and a crescent on the outer side."""
    b = []

    def add(o, sz, r):
        x, y, z = o
        sx, sy, sz_ = sz
        if side > 0:                                   # mirror across x for the left boot
            x = -(x + sx)
        b.append(([round(x, 3), round(y, 3), round(z, 3)], [round(sx, 3), round(sy, 3), round(sz_, 3)], r))

    add((-2.3, 6.0, -2.3), (4.6, 6.0, 4.6), 'leather')             # the shaft, knee to ground
    add((-2.4, 11.9, -2.4), (4.8, .5, 4.8), 'sole')                 # a thin flat sole, no toe
    add((-2.55, 5.3, -2.55), (5.1, 1.1, 5.1), 'violet')             # the cuff
    add((-2.6, 5.15, -2.6), (5.2, .3, 5.2), 'silver')               # its silver rim
    add((-2.4, 10.3, -2.4), (4.8, .4, 4.8), 'silver')               # one strap at the ankle
    # a closed eye on the shin: the lid's curve and three lashes
    fz = -2.45
    for dx, dy, w in ((-1.15, 7.7, .6), (-.6, 7.95, .6), (0, 8.05, .6), (.6, 7.95, .6), (1.15, 7.7, .6)):
        add((dx - w / 2, dy, fz), (w, .3, .2), 'silver')
    for dx in (-.6, 0, .6):
        add((dx - .1, 8.35, fz), (.2, .5, .2), 'silver')
    # a crescent moon on the outer side
    ox = -2.5
    for dy, dz, length in ((0, -.7, .5), (.45, -1.0, .6), (1.0, -1.1, .7), (1.65, -1.0, .6), (2.15, -.7, .5)):
        add((ox, 6.9 + dy, dz), (.25, length, .45), 'moon')
    return b


def boxes():
    return {'right_leg': boot(-1), 'left_leg': boot(1)}


def paint(region, x, y, rng):
    """Smooth, low-noise materials: the night is clean."""
    t = y / 15
    if region in ('leather', 'leather_dark'):
        # black at the foot, a deep night violet toward the knee (the texture's lower rows are the shaft's sides)
        c = (10 + 14 * (1 - t), 9 + 8 * (1 - t), 20 + 26 * (1 - t))
        if x % 8 == 0:
            c = tuple(v * .8 for v in c)                                        # faint panel seams
        return tuple(int(v) for v in c) + (255,)
    if region == 'violet':
        c = (58 - 18 * t, 24 - 8 * t, 92 - 30 * t)
        return tuple(int(v) for v in c) + (255,)
    if region == 'silver':
        s_ = .85 + .2 * math.sin(x * .6) ** 2
        return tuple(min(255, int(v * s_)) for v in (200, 206, 226)) + (255,)
    if region == 'moon':
        return (234, 238, 252, 255)
    if region == 'star':
        return (240, 240, 255, 255)
    if region == 'sole':
        return (5, 4, 9, 255)
    if region in ('shadow', 'shadow_tip'):
        return (16, 10, 26, 255)
    return 0, 0, 0, 0


def atlas():
    rng = random.Random(23)
    img = Image.new('RGBA', (W, H))
    for name, (ox, oy) in REGIONS.items():
        for y in range(16):
            for x in range(32):
                img.putpixel((ox + x, oy + y), paint(name, x, y, rng))
    return img


def item_model(parts):
    def uv(region):
        x, y = REGIONS[region]
        return [x * 16 / W, y * 16 / H, (x + 6) * 16 / W, (y + 6) * 16 / H]

    k = 1.25
    elements = []
    for part, shift in (('right_leg', -3.0), ('left_leg', 3.0)):
        for (ox, oy, oz), (sx, sy, sz), region in parts[part]:
            frm = [8 + k * (ox + shift), k * (12.5 - (oy + sy)), 8 + k * oz]
            to = [8 + k * (ox + sx + shift), k * (12.5 - oy), 8 + k * (oz + sz)]
            faces = {f: {'texture': '#atlas', 'uv': uv(region)} for f in ('north', 'south', 'east', 'west', 'up', 'down')}
            elements.append({'from': [round(v, 3) for v in frm], 'to': [round(v, 3) for v in to], 'faces': faces})
    for e in elements:
        for i in range(3):
            assert -16 <= e['from'][i] <= 32 and -16 <= e['to'][i] <= 32, e
    return {
        'credit': 'Generated by tools/model_gen/unlit_road/boots.py',
        'textures': {'atlas': NS + 'item/' + ID, 'particle': NS + 'item/' + ID},
        'elements': elements,
        'display': {
            'gui': {'rotation': [20, -40, 0], 'translation': [0, 0, 0], 'scale': [0.78, 0.78, 0.78]},
            'ground': {'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]},
            'fixed': {'rotation': [0, 180, 0], 'scale': [0.8, 0.8, 0.8]},
            'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.42, 0.42, 0.42]},
            'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.42, 0.42, 0.42]},
            'firstperson_righthand': {'rotation': [0, -135, 0], 'translation': [2, 4, 1], 'scale': [0.28, 0.28, 0.28]},
            'firstperson_lefthand': {'rotation': [0, -135, 0], 'translation': [2, 4, 1], 'scale': [0.28, 0.28, 0.28]},
        },
    }


def main():
    parts = boxes()
    img = atlas()
    for path in ('textures/item/' + ID + '.png', 'textures/entity/equipment/humanoid/' + ID + '.png'):
        (ASSETS / path).parent.mkdir(parents=True, exist_ok=True)
        img.save(ASSETS / path, optimize=True)
    worn = {'credit': 'Generated by tools/model_gen/unlit_road/boots.py', 'texture_size': [W, H],
            'regions': {k: list(v) for k, v in REGIONS.items()},
            'parts': {part: [{'origin': o, 'size': s, 'region': r} for o, s, r in cubes] for part, cubes in parts.items()}}
    (ASSETS / 'unlit_road').mkdir(exist_ok=True)
    (ASSETS / 'unlit_road/boots.worn.json').write_text(json.dumps(worn, indent=1) + '\n')
    (ASSETS / 'models/item' / (ID + '.json')).write_text(json.dumps(item_model(parts), indent=1) + '\n')
    (ASSETS / 'items' / (ID + '.json')).write_text(json.dumps({'model': {'type': 'minecraft:model', 'model': NS + 'item/' + ID}}, indent=2) + '\n')
    (ASSETS / 'equipment' / (ID + '.json')).write_text(json.dumps({'layers': {'humanoid': [{'texture': NS + ID}]}}, indent=2) + '\n')
    # a black square for the microsleeps (Sleepless), stretched over the whole screen
    gui = ASSETS / 'textures/gui/unlit_road'
    gui.mkdir(parents=True, exist_ok=True)
    Image.new('RGBA', (16, 16), (0, 0, 0, 255)).save(gui / 'microsleep.png')
    veil = Image.new('RGBA', (64, 64))
    for yy in range(64):
        for xx in range(64):
            d = math.hypot(xx - 31.5, yy - 31.5) / 45
            veil.putpixel((xx, yy), (4, 2, 10, int(255 * min(1, max(0, d - .25) * 1.6))))
    veil.save(gui / 'paralysis.png')
    print(sum(len(c) for c in parts.values()), 'cubes')


if __name__ == '__main__':
    main()
