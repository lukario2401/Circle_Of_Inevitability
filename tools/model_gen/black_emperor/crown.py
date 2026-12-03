"""The Black Emperor uniqueness: a crown of black iron and gold, its spikes uneven, a pair of tipped scales hanging
from its front spire (the law, bent). One geometry for both looks:

  black_emperor/crown.worn.json        the worn crown, in head-model pixels (y down, head top at y -8); read by
                                       client/uniqueness/BlackEmperorCrownModel
  models/item/black_emperor_uniqueness.json   the same cubes scaled up as the 3-D item
  textures/item/black_emperor_uniqueness.png and textures/entity/equipment/humanoid/black_emperor_uniqueness.png
                                       the shared atlas (128x64, 32x16 regions)
  textures/gui/black_emperor/disorder.png     the HUD sigil next to the Disorder meter

Run from any directory: python tools/model_gen/black_emperor/crown.py   (Pillow required)
"""
import json
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[3]
ASSETS = ROOT / 'src/main/resources/assets/circle_of_inevitability'
NS = 'circle_of_inevitability:'
ID = 'black_emperor_uniqueness'
W, H = 128, 64
REGIONS = {'gold': (0, 0), 'jet': (32, 0), 'violet': (64, 0), 'velvet': (96, 0), 'bright': (0, 16), 'chain': (32, 16)}


def boxes():
    """Every cube of the crown: (origin, size, region) in head pixels."""
    b = []

    def add(o, s, r):
        b.append(([round(v, 3) for v in o], [round(v, 3) for v in s], r))

    R, T, top, bottom = 4.6, .7, -9.6, -7.2            # band: outer half-width, thickness, top and bottom y
    h = bottom - top
    add((-R, top, -R), (2 * R, h, T), 'jet')            # front
    add((-R, top, R - T), (2 * R, h, T), 'jet')         # back
    add((-R, top, -R + T), (T, h, 2 * R - 2 * T), 'jet')
    add((R - T, top, -R + T), (T, h, 2 * R - 2 * T), 'jet')
    for y, t in ((bottom - .2, .45), (top - .25, .45)):  # gold rims, a little proud of the band
        r = R + .15
        add((-r, y, -r), (2 * r, t, .5), 'gold')
        add((-r, y, r - .5), (2 * r, t, .5), 'gold')
        add((-r, y, -r + .5), (.5, t, 2 * r - 1), 'gold')
        add((r - .5, y, -r + .5), (.5, t, 2 * r - 1), 'gold')
    add((-R + T, top + .3, -R + T), (2 * (R - T), 1.4, 2 * (R - T)), 'velvet')     # the cap inside
    add((-2.6, top - .7, -2.6), (5.2, 1, 5.2), 'velvet')
    add((-.5, top - 1.3, -.5), (1, .7, 1), 'bright')                                # its gold button

    def spike(x, z, height, wide=1.2):
        base = top - .25
        add((x - wide / 2, base - height * .55, z - .3), (wide, height * .55, .6), 'gold')
        add((x - wide * .32, base - height * .9, z - .25), (wide * .64, height * .35, .5), 'gold')
        add((x - .22, base - height - .5, z - .22), (.44, .6, .44), 'bright')

    e = R - .35
    for sx in (-1, 1):
        for sz in (-1, 1):
            spike(sx * (e - .2), sz * e, 3.6)                                         # corners: tall
    for sx in (-1, 1):
        spike(sx * e, 0, 2.3)                                                         # sides: short
        spike(sx * 2.3, e, 1.5, .9)                                                   # back: small, uneven
        spike(sx * 2.3, -e, 1.9 if sx < 0 else 1.3, .9)                               # front: uneven on purpose
    spike(0, e, 2.6)
    # the front spire with its violet stone, and the tipped scales hanging from it
    spike(0, -e, 5.4, 1.5)
    add((-.75, top - 2.6, -R - .45), (1.5, 1.6, .5), 'violet')
    add((-.4, top - 6.1, -R - .25), (.8, .8, .8), 'violet')
    bar_y = top - 4.3
    add((-2.2, bar_y, -R - .55), (4.4, .3, .3), 'gold')
    add((-2.1, bar_y + .3, -R - .5), (.15, 1.5, .15), 'chain')                       # left: heavy, hangs low
    add((-2.7, bar_y + 1.8, -R - .75), (1.3, .25, .7), 'bright')
    add((1.95, bar_y + .3, -R - .5), (.15, .7, .15), 'chain')                        # right: light, rides high
    add((1.4, bar_y + 1.0, -R - .75), (1.3, .25, .7), 'bright')
    # small stones round the band
    for x, z in ((-R - .2, 0), (R - .2, 0)):
        add((x, top + .7, z - .5), (.4, 1, 1), 'violet')
    add((-.5, top + .7, R - .2), (1, 1, .4), 'violet')
    return b


def paint(region, x, y, rng):
    if region == 'gold':
        shine = .82 + .3 * math.sin(x * .9 + y * .4) ** 2
        return tuple(min(255, int(c * shine * (1 + rng.uniform(-.05, .05)))) for c in (214, 166, 64)) + (255,)
    if region == 'bright':
        return tuple(min(255, int(c * (1 + rng.uniform(-.06, .06)))) for c in (255, 220, 120)) + (255,)
    if region == 'jet':
        c = [20, 16, 26]
        if (x + y) % 7 == 0:
            c = [58, 40, 78]                                                         # a violet sheen in the iron
        if y % 5 == 2 and x % 3 != 0:
            c = [36, 28, 44]                                                         # engraved lines
        return tuple(int(v * (1 + rng.uniform(-.1, .1))) for v in c) + (255,)
    if region == 'violet':
        t = (y % 16) / 15
        c = (176 - 70 * t, 96 - 50 * t, 236 - 60 * t)
        if (x + y) % 6 == 0:
            c = (230, 200, 255)
        return tuple(int(v) for v in c) + (255,)
    if region == 'velvet':
        return tuple(int(c * (1 + rng.uniform(-.12, .12))) for c in (58, 14, 46)) + (255,)
    if region == 'chain':
        return (160, 120, 48, 255) if (x + y) % 2 else (110, 80, 30, 255)
    return 0, 0, 0, 0


def atlas():
    rng = random.Random(11)
    img = Image.new('RGBA', (W, H))
    for name, (ox, oy) in REGIONS.items():
        for y in range(16):
            for x in range(32):
                img.putpixel((ox + x, oy + y), paint(name, x, y, rng))
    return img


def item_model(cubes):
    def uv(region):
        x, y = REGIONS[region]
        return [x * 16 / W, y * 16 / H, (x + 6) * 16 / W, (y + 6) * 16 / H]

    k = 1.3
    elements = []
    for (ox, oy, oz), (sx, sy, sz), region in cubes:
        frm = [8 + k * ox, 1 + k * (-7 - (oy + sy)), 8 + k * oz]
        to = [8 + k * (ox + sx), 1 + k * (-7 - oy), 8 + k * (oz + sz)]
        faces = {f: {'texture': '#atlas', 'uv': uv(region)} for f in ('north', 'south', 'east', 'west', 'up', 'down')}
        elements.append({'from': [round(v, 3) for v in frm], 'to': [round(v, 3) for v in to], 'faces': faces})
    for e in elements:
        for i in range(3):
            assert -16 <= e['from'][i] <= 32 and -16 <= e['to'][i] <= 32, e
    return {
        'credit': 'Generated by tools/model_gen/black_emperor/crown.py',
        'textures': {'atlas': NS + 'item/' + ID, 'particle': NS + 'item/' + ID},
        'elements': elements,
        'display': {
            'gui': {'rotation': [25, -35, 0], 'translation': [0, -1, 0], 'scale': [0.72, 0.72, 0.72]},
            'ground': {'translation': [0, 2, 0], 'scale': [0.45, 0.45, 0.45]},
            'fixed': {'rotation': [0, 180, 0], 'scale': [0.8, 0.8, 0.8]},
            'head': {'translation': [0, 6, 0], 'scale': [0.8, 0.8, 0.8]},
            'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.42, 0.42, 0.42]},
            'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.42, 0.42, 0.42]},
            'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [1, 3, 0], 'scale': [0.4, 0.4, 0.4]},
            'firstperson_lefthand': {'rotation': [0, 45, 0], 'translation': [1, 3, 0], 'scale': [0.4, 0.4, 0.4]},
        },
    }


def hud_sigil():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    gold, violet, jet = (230, 180, 70), (170, 100, 240), (24, 18, 30)
    d.rectangle([2, 9, 13, 12], fill=jet, outline=gold)                              # the band
    for x, top in ((2, 4), (5, 6), (7, 2), (10, 6), (13, 4)):                          # uneven points
        d.line([(x, 9), (x, top)], fill=gold)
    d.point((7, 1), fill=(255, 230, 140))
    d.rectangle([7, 10, 8, 11], fill=violet)
    d.line([(3, 14), (12, 13)], fill=violet)                                           # the tipped scales below
    return img


def main():
    cubes = boxes()
    img = atlas()
    for path in ('textures/item/' + ID + '.png', 'textures/entity/equipment/humanoid/' + ID + '.png'):
        (ASSETS / path).parent.mkdir(parents=True, exist_ok=True)
        img.save(ASSETS / path, optimize=True)
    worn = {'credit': 'Generated by tools/model_gen/black_emperor/crown.py', 'texture_size': [W, H],
            'regions': {k: list(v) for k, v in REGIONS.items()},
            'cubes': [{'origin': o, 'size': s, 'region': r} for o, s, r in cubes]}
    (ASSETS / 'black_emperor').mkdir(exist_ok=True)
    (ASSETS / 'black_emperor/crown.worn.json').write_text(json.dumps(worn, indent=1) + '\n')
    (ASSETS / 'models/item' / (ID + '.json')).write_text(json.dumps(item_model(cubes), indent=1) + '\n')
    (ASSETS / 'items' / (ID + '.json')).write_text(json.dumps({'model': {'type': 'minecraft:model', 'model': NS + 'item/' + ID}}, indent=2) + '\n')
    (ASSETS / 'equipment' / (ID + '.json')).write_text(json.dumps({'layers': {'humanoid': [{'texture': NS + ID}]}}, indent=2) + '\n')
    (ASSETS / 'textures/gui/black_emperor').mkdir(parents=True, exist_ok=True)
    hud_sigil().save(ASSETS / 'textures/gui/black_emperor/disorder.png')
    print(len(cubes), 'cubes')


if __name__ == '__main__':
    main()
