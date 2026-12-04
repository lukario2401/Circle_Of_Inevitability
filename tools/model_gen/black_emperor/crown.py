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
REGIONS = {'gold': (0, 0), 'jet': (32, 0), 'violet': (64, 0), 'velvet': (96, 0), 'bright': (0, 16), 'chain': (32, 16),
           'ruby': (64, 16), 'pearl': (96, 16), 'gold_dark': (0, 32), 'orb': (32, 32)}


def boxes():
    """Every cube of the crown: (origin, size, region) in head pixels."""
    b = []

    def add(o, sz, r):
        b.append(([round(v, 3) for v in o], [round(v, 3) for v in sz], r))

    R, T, top, bottom = 4.6, .7, -9.6, -7.2            # band: outer half-width, thickness, top and bottom y
    h = bottom - top
    # the band: black iron panels between gold posts, a gem set in each panel
    add((-R, top, -R), (2 * R, h, T), 'jet')
    add((-R, top, R - T), (2 * R, h, T), 'jet')
    add((-R, top, -R + T), (T, h, 2 * R - 2 * T), 'jet')
    add((R - T, top, -R + T), (T, h, 2 * R - 2 * T), 'jet')
    for y, t in ((bottom - .25, .5), (top - .3, .5)):  # gold rims, a little proud of the band
        r = R + .2
        add((-r, y, -r), (2 * r, t, .55), 'gold')
        add((-r, y, r - .55), (2 * r, t, .55), 'gold')
        add((-r, y, -r + .55), (.55, t, 2 * r - 1.1), 'gold')
        add((r - .55, y, -r + .55), (.55, t, 2 * r - 1.1), 'gold')
    # a row of pearls along the lower rim
    for k in range(-3, 4):
        x = k * 1.25
        add((x - .2, bottom - .05, -R - .45), (.4, .4, .4), 'pearl')
        add((x - .2, bottom - .05, R + .05), (.4, .4, .4), 'pearl')
        add((-R - .45, bottom - .05, x - .2), (.4, .4, .4), 'pearl')
        add((R + .05, bottom - .05, x - .2), (.4, .4, .4), 'pearl')
    # gold posts between the panels (four to a side), and the gems between them
    for k in (-1, 1):
        for z in (-R - .1, R - .3):
            add((k * 2.3 - .2, top, z), (.4, h, .4), 'gold_dark')
        for x in (-R - .1, R - .3):
            add((x, top, k * 2.3 - .2), (.4, h, .4), 'gold_dark')
    gems = (('ruby', -3.45), ('violet', 0), ('ruby', 3.45))
    for region, c in gems:
        add((c - .55, top + .7, -R - .25), (1.1, 1.1, .3), region)            # front
        add((c - .55, top + .7, R - .05), (1.1, 1.1, .3), region)             # back
        add((-R - .25, top + .7, c - .55), (.3, 1.1, 1.1), region)            # left
        add((R - .05, top + .7, c - .55), (.3, 1.1, 1.1), region)             # right
    # the cap inside, and two arches of gold crossing over it to a black orb
    add((-R + T, top + .3, -R + T), (2 * (R - T), 1.4, 2 * (R - T)), 'velvet')
    add((-3.2, top - 1.1, -3.2), (6.4, 1.4, 6.4), 'velvet')
    add((-2.2, top - 1.9, -2.2), (4.4, .9, 4.4), 'velvet')
    rise = [(-3.9, .0), (-3.5, 1.4), (-2.8, 2.6), (-1.9, 3.4), (-.9, 3.3)]   # (offset from centre, height): it dips
    for u, hgt in rise:
        for side in (-1, 1):
            add((side * u - .35, top - .3 - hgt - .5, -.35), (.7, .9, .7), 'gold')     # left-right arch
            add((-.35, top - .3 - hgt - .5, side * u - .35), (.7, .9, .7), 'gold')     # front-back arch
            add((side * u - .2, top - .3 - hgt - .75, -.2), (.4, .3, .4), 'pearl')    # pearls along them
            add((-.2, top - .3 - hgt - .75, side * u - .2), (.4, .3, .4), 'pearl')
    orb_y = top - 3.3 - 2.0
    add((-1.1, orb_y, -1.1), (2.2, 2.2, 2.2), 'orb')
    add((-1.25, orb_y + .85, -1.25), (2.5, .5, 2.5), 'gold')                      # the orb's band
    add((-.25, orb_y - 1.6, -.25), (.5, 1.6, .5), 'gold')                        # a short gold spine...
    add((-.8, orb_y - 1.15, -.2), (1.6, .4, .4), 'gold')                         # ...its bar broken off on one side
    add((.9, orb_y - 1.6, -.15), (.35, .3, .3), 'gold')                          # (the broken piece, adrift)
    add((-.2, orb_y - 2.1, -.2), (.4, .45, .4), 'bright')

    def spike(x, z, height, wide=1.2, stone=None):
        """A fleur: a tall blade, two leaves curling out, a bright tip and maybe a stone at its foot."""
        base = top - .3
        add((x - wide / 2, base - height * .5, z - .3), (wide, height * .5, .6), 'gold')
        add((x - wide * .32, base - height * .85, z - .25), (wide * .64, height * .35, .5), 'gold')
        add((x - .18, base - height - .45, z - .18), (.36, .6, .36), 'bright')
        leaf = height * .28
        add((x - wide / 2 - .55, base - height * .45 - leaf * .5, z - .2), (.55, leaf * .5, .4), 'gold_dark')
        add((x + wide / 2, base - height * .45 - leaf * .5, z - .2), (.55, leaf * .5, .4), 'gold_dark')
        add((x - wide / 2 - .75, base - height * .45 - leaf * .85, z - .15), (.3, leaf * .4, .3), 'bright')
        add((x + wide / 2 + .45, base - height * .45 - leaf * .85, z - .15), (.3, leaf * .4, .3), 'bright')
        if stone:
            add((x - .35, base - height * .3, z - .45), (.7, .7, .3), stone)

    e = R - .35
    for sx in (-1, 1):
        for sz in (-1, 1):
            spike(sx * (e - .2), sz * e, 3.6, stone='ruby')                           # corners: tall
    for sx in (-1, 1):
        spike(sx * e, 0, 2.3)                                                         # sides: short
        spike(sx * 2.3, e, 1.5, .9)                                                   # back: small, uneven
    spike(-2.3, -e, 1.9, .9)                                                          # front: uneven on purpose,
    add((1.85, top - .3 - .7, -e - .3), (.9, .7, .6), 'gold')                         # the right one snapped off
    add((2.25, top - 2.2, -e - .5), (.5, .6, .4), 'gold')                             # and its tip adrift above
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
    return b


def paint(region, x, y, rng):
    """One texel of a material; x 0..31, y 0..15 inside its region."""
    n = 1 + rng.uniform(-.05, .05)
    if region in ('gold', 'gold_dark'):
        base = (226, 176, 66) if region == 'gold' else (168, 118, 38)
        shine = .78 + .38 * math.sin(x * .7 + y * .55) ** 4                      # a soft moving highlight
        if y % 6 == 0:
            shine *= .8                                                          # hammered seams
        return tuple(min(255, int(c * shine * n)) for c in base) + (255,)
    if region == 'bright':
        return tuple(min(255, int(c * n)) for c in (255, 228, 140)) + (255,)
    if region == 'jet':
        c = [18, 14, 24]
        if (x + y) % 8 == 0 or (x - y) % 8 == 0:
            c = [112, 84, 40]                                                    # gold tracery, diamond lattice
        elif (x * 3 + y) % 11 == 0:
            c = [54, 38, 74]                                                     # a violet sheen in the iron
        return tuple(int(v * n) for v in c) + (255,)
    if region in ('violet', 'ruby'):
        t = (y % 16) / 15
        c = (176 - 70 * t, 96 - 50 * t, 236 - 60 * t) if region == 'violet' else (210 - 90 * t, 30 - 15 * t, 48 - 20 * t)
        if (x + y) % 5 == 0:
            c = (235, 210, 255) if region == 'violet' else (255, 160, 160)      # glints
        return tuple(int(v) for v in c) + (255,)
    if region == 'pearl':
        v = 225 + int(25 * math.sin(x + y))
        return (v, v - 6, v - 14, 255)
    if region == 'orb':
        c = (24, 18, 34) if (x + 2 * y) % 9 else (150, 110, 230)                  # black, with violet stars
        return tuple(int(v * n) for v in c) + (255,)
    if region == 'velvet':
        c = (70, 14, 52) if (x // 2 + y) % 4 else (50, 8, 36)                    # a woven nap
        return tuple(int(v * (1 + rng.uniform(-.08, .08))) for v in c) + (255,)
    if region == 'chain':
        return (180, 136, 52, 255) if (x + y) % 2 else (110, 80, 30, 255)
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
