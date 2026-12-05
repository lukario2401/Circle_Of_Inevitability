"""The Unlit Road, the uniqueness of the Darkness pathway: a pair of night-black boots. Their leather is the sky of a
moonless night (faint stars in it), the cuffs are deep violet frayed into hanging shadow, silver straps hold a crescent
moon on the outer side, and a closed silver eye (sleep) sits on each shin. The soles are pure black.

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
    """The cubes of one boot: (origin, size, region) in leg pixels. side -1 = right leg (outer face at -x), +1 = left."""
    b = []

    def add(o, sz, r):
        x, y, z = o
        sx, sy, sz_ = sz
        if side > 0:                                   # mirror across x for the left boot
            x = -(x + sx)
        b.append(([round(x, 3), round(y, 3), round(z, 3)], [round(sx, 3), round(sy, 3), round(sz_, 3)], r))

    # the shaft, a little wider than the leg, and the foot reaching forward to a pointed toe
    add((-2.4, 6.4, -2.4), (4.8, 4.6, 4.8), 'leather')
    add((-2.45, 10.4, -3.4), (4.9, 1.7, 5.9), 'leather')
    add((-1.9, 10.7, -4.3), (3.8, 1.4, 1.0), 'leather_dark')     # the toe narrows...
    add((-1.1, 11.0, -5.0), (2.2, 1.1, .8), 'leather_dark')      # ...to a point
    add((-2.6, 12.0, -3.6), (5.2, .45, 6.25), 'sole')            # the sole
    add((-1.4, 12.0, -5.1), (2.8, .45, 1.6), 'sole')
    add((-2.2, 11.1, 2.3), (4.4, 1.35, .7), 'sole')              # the heel
    # the cuff: deep violet, flared, frayed into hanging shadow
    add((-2.8, 5.5, -2.8), (5.6, 1.15, 5.6), 'violet')
    add((-3.0, 5.2, -3.0), (6.0, .45, 6.0), 'violet')
    rng = random.Random(7 if side < 0 else 9)
    for face in range(4):
        for k in range(4):
            u = -2.4 + k * 1.45 + rng.uniform(-.2, .2)
            length = rng.uniform(1.0, 2.6)
            if face == 0:
                o, s = (u, 6.6, -2.95), (.55, length, .25)
            elif face == 1:
                o, s = (u, 6.6, 2.7), (.55, length, .25)
            elif face == 2:
                o, s = (-2.95, 6.6, u), (.25, length, .55)
            else:
                o, s = (2.7, 6.6, u), (.25, length, .55)
            add(o, s, 'shadow')
            add((o[0] + (.1 if s[0] > .3 else 0), o[1] + length, o[2] + (.1 if s[2] > .3 else 0)),
                (s[0] * .6 if s[0] > .3 else s[0], .5, s[2] * .6 if s[2] > .3 else s[2]), 'shadow_tip')
    # two silver straps around the shaft
    for y in (8.2, 9.7):
        add((-2.55, y, -2.55), (5.1, .45, 5.1), 'silver')
    # a crescent moon on the outer side, held by the straps
    ox = -2.75
    for dy, dz, length in ((0, -.9, .5), (.45, -1.2, .5), (.9, -1.35, .6), (1.45, -1.35, .6), (1.95, -1.2, .5), (2.4, -.9, .5)):
        add((ox, 7.7 + dy, dz), (.35, length, .55), 'moon')
    for dy, dz in ((.45, -.75), (1.95, -.75)):
        add((ox, 7.7 + dy, dz), (.35, .45, .35), 'moon')
    add((ox - .05, 8.6, .6), (.3, .3, .3), 'star')               # a star beside it
    add((ox - .05, 9.9, 1.2), (.25, .25, .25), 'star')
    # a closed silver eye on the shin: the lid's curve and the lashes hanging under it
    fz = -2.6
    for dx, dy, w in ((-1.3, 7.4, .5), (-.8, 7.75, .55), (-.25, 7.9, .5), (.25, 7.9, .5), (.75, 7.75, .55), (1.25, 7.4, .5)):
        add((dx - w / 2, dy, fz), (w, .35, .25), 'silver')
    for dx in (-1.0, -.35, .35, 1.0):
        add((dx - .1, 8.25, fz), (.2, .55, .2), 'silver')
    # stars studded into the leather
    for (x, y, z) in ((1.6, 6.9, -2.5), (-1.7, 9.2, -2.5), (2.45, 7.3, 1.0), (2.45, 9.0, -1.3), (.6, 10.8, -3.5),
                      (-.9, 6.95, 2.45), (1.2, 9.3, 2.45)):
        add((x - .12, y - .12, z), (.25, .25, .1), 'star')
    return b


def boxes():
    return {'right_leg': boot(-1), 'left_leg': boot(1)}


def paint(region, x, y, rng):
    n = 1 + rng.uniform(-.06, .06)
    if region in ('leather', 'leather_dark'):
        base = (24, 22, 44) if region == 'leather' else (14, 12, 28)
        fold = .8 + .3 * math.sin(y * .9 + x * .15) ** 2                        # soft creases
        if y % 5 == 0:
            fold *= .75                                                         # stitched seams
        c = [v * fold * n for v in base]
        return tuple(int(v) for v in c) + (255,)
    if region == 'violet':
        t = y / 15
        c = (64 - 30 * t, 26 - 12 * t, 92 - 40 * t)
        if (x + y * 2) % 7 == 0:
            c = (98, 54, 140)                                                   # a woven glint
        return tuple(int(v * n) for v in c) + (255,)
    if region == 'silver':
        s = .8 + .3 * math.sin(x * .8 + y * .4) ** 4
        return tuple(min(255, int(v * s * n)) for v in (196, 204, 222)) + (255,)
    if region == 'moon':
        return tuple(min(255, int(v * n)) for v in (232, 236, 250)) + (255,)
    if region == 'star':
        return (240, 240, 255, 255)
    if region == 'sole':
        return tuple(int(v * n) for v in (6, 5, 9)) + (255,)
    if region in ('shadow', 'shadow_tip'):
        t = y / 15
        c = (30 - 18 * t, 18 - 10 * t, 46 - 30 * t) if region == 'shadow' else (10, 6, 16)
        return tuple(max(0, int(v * n)) for v in c) + (255,)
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
