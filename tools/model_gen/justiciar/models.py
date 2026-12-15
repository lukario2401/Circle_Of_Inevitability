"""3-D item models of The Justiciar (the Hand Of Order uniqueness), one for each of its two forms:

  Sword of Judgment   a brass and white-gold longsword. Its crossguard is a pair of scales: a beam across the
                      blade with a pan hanging from each end on fine chains, a small fulcrum spire over the middle.
                      A wrapped ivory grip, a pommel set with a pale gem, a white-gold blade with a glowing fuller.
  Brass Book          the Trunsoest Brass Book: covers of thin brass sheets riveted at the corners, a raised scales
                      emblem on the front with words in mercury that glow, cream pages, a clasp and a red ribbon.

Run from any directory: python tools/model_gen/justiciar/models.py   (Pillow required)
Writes models/item/justiciar_uniqueness.json (the sword), models/item/justiciar_uniqueness_book.json (the book) and
their shared texture textures/item/justiciar_uniqueness_model.png. The flat pictures textures/item/
justiciar_uniqueness.png and justiciar_uniqueness_book.png stay as they are (particles). items/justiciar_uniqueness.json
picks the book while the stack's custom_model_data flag 0 is on (Uniqueness.setForm).

Model space is Minecraft's: pixels, +Y up, every coordinate inside -16..32.
The sword stands along Y through x = z = 8, the flat of its blade facing north and south, its grip centred at y = -2.
Its display transforms are the vanilla handheld ones turned by -45 degrees about Z (a vanilla sword picture runs
corner to corner; this one stands upright), so it is held like any sword, about a third longer.
The book stands upright with its front cover facing south (+Z), its spine on the west, centred on (8, 8, 8).
"""
import json
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[3]
ASSETS = ROOT / 'src/main/resources/assets/circle_of_inevitability'
NS = 'circle_of_inevitability:'
NAME = 'justiciar_uniqueness'

# The texture is a 4x4 grid of 16x16 texel zones (4 uv units each).
ZONES = ['blade', 'blade_edge', 'fuller', 'gold',
         'gold_dark', 'grip', 'gem', 'chain',
         'cover', 'cover_side', 'pages', 'pages_end',
         'mercury', 'ribbon', 'spine', 'pan']
TEX = 64

BRASS = (201, 162, 75)          # 0xC9A24B
WHITE_GOLD = (240, 214, 140)    # 0xF0D68C
BRASS_DARK = (128, 92, 40)
STEEL = (226, 222, 206)
IVORY = (236, 226, 200)
MERCURY = (214, 228, 240)


def clamp(c):
    return tuple(max(0, min(255, int(round(v)))) for v in c)


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def zone_uv(name):
    i = ZONES.index(name)
    u, v = (i % 4) * 4, (i // 4) * 4
    return [u, v, u + 4, v + 4]


def paint():
    rnd = random.Random(1282)
    img = Image.new('RGBA', (TEX, TEX), (0, 0, 0, 0))
    px = img.load()

    def origin(name):
        u0, v0, _, _ = zone_uv(name)
        return u0 * TEX // 16, v0 * TEX // 16

    def fill(name, fn):
        x0, y0 = origin(name)
        for y in range(16):
            for x in range(16):
                c = fn(x, y)
                px[x0 + x, y0 + y] = clamp(c) + ((255,) if len(c) == 3 else (int(c[3]),))

    def noise(amount):
        return rnd.uniform(-amount, amount)

    # Blade: pale white-gold steel, brightest down the middle, faint hammer marks.
    def blade(x, y):
        d = abs(x - 7.5) / 7.5
        base = mix(STEEL, (176, 160, 118), d * .8)
        if rnd.random() < .05:
            base = mix(base, (150, 132, 90), .3)
        return tuple(v + noise(4) for v in base)
    fill('blade', blade)
    fill('blade_edge', lambda x, y: tuple(v + noise(5) for v in mix((255, 250, 232), (222, 214, 186), abs(x - 7.5) / 8)))

    # Fuller: a channel of light, gold at its sides, a line of small law-marks down it.
    def fuller(x, y):
        d = abs(x - 7.5) / 7.5
        base = mix((255, 246, 200), WHITE_GOLD, d * 1.3)
        if 6 <= x <= 9 and y % 4 == 1:
            base = (255, 255, 236)
        return base
    fill('fuller', fuller)

    # Brass, polished: a hard highlight line near the top, darker below.
    fill('gold', lambda x, y: tuple(v + noise(5) for v in
                                    ((255, 236, 170) if y == 2 else mix(WHITE_GOLD, BRASS, y / 15))))
    fill('gold_dark', lambda x, y: tuple(v + noise(5) for v in mix(BRASS, BRASS_DARK, y / 16)))

    # Grip: ivory leather wrapped in diagonal bands with a brass wire between them.
    def grip(x, y):
        band = (y + x // 3) % 5
        if band == 0:
            return tuple(v + noise(4) for v in BRASS)
        return tuple(v + noise(5) for v in mix(IVORY, (178, 164, 132), band / 5))
    fill('grip', grip)

    # Gem: a pale, clear stone (the scales' honesty), a white spark.
    def gem(x, y):
        d = math.hypot(x - 7.5, y - 7.5) / 8
        if d < .25:
            return (255, 255, 255)
        return mix((210, 236, 255), (70, 120, 170), d)
    fill('gem', gem)

    # Chain: small brass links.
    fill('chain', lambda x, y: tuple(v + noise(5) for v in
                                     (WHITE_GOLD if (y % 4 in (0, 1)) ^ (x % 4 in (0, 1)) else BRASS_DARK)))

    # Pans of the scales: shallow brass dishes, a ring line round them.
    def pan(x, y):
        d = math.hypot(x - 7.5, y - 7.5) / 8
        base = mix(WHITE_GOLD, BRASS_DARK, d)
        if .78 < d < .9:
            base = (255, 236, 170)
        return tuple(v + noise(4) for v in base)
    fill('pan', pan)

    # Book cover: thin brass sheets, the seams between them, a rivet at each corner of each sheet.
    def cover(x, y):
        base = mix(BRASS, BRASS_DARK, (y % 8) / 14)
        if y % 8 == 7:
            base = (98, 70, 30)
        if y % 8 == 0:
            base = (236, 204, 128)
        if x in (1, 14) and y % 8 in (2, 5):
            base = (250, 232, 170)
        return tuple(v + noise(5) for v in base)
    fill('cover', cover)
    fill('cover_side', lambda x, y: tuple(v + noise(5) for v in mix(BRASS, BRASS_DARK, (x % 4) / 6)))
    fill('spine', lambda x, y: tuple(v + noise(5) for v in
                                     ((236, 204, 128) if y % 5 == 0 else mix(BRASS_DARK, BRASS, x / 15))))

    # Pages: cream paper seen from the edge (fine lines), and the page ends.
    fill('pages', lambda x, y: tuple(v + noise(3) for v in ((214, 200, 168) if y % 2 else (244, 234, 210))))
    fill('pages_end', lambda x, y: tuple(v + noise(3) for v in ((214, 200, 168) if x % 2 else (244, 234, 210))))

    # Mercury: silver words that glow, a quicksilver shine.
    def mercury(x, y):
        shine = (math.sin((x + y) / 2.5) + 1) / 2
        base = mix((168, 184, 204), MERCURY, shine)
        if rnd.random() < .08:
            base = (250, 252, 255)
        return base
    fill('mercury', mercury)

    fill('ribbon', lambda x, y: tuple(v + noise(5) for v in mix((178, 24, 34), (104, 10, 20), x / 16)))
    return img


def cube(frm, to, zone, rot=None, faces=None, light=0, uv=None):
    """One element; every face shows the zone ('faces' overrides some: {'up': 'gold'}; 'uv' sets exact uvs)."""
    faces = faces or {}
    uv = uv or {}
    el = {'from': [round(v, 3) for v in frm], 'to': [round(v, 3) for v in to], 'faces': {}}
    for face in ('north', 'east', 'south', 'west', 'up', 'down'):
        el['faces'][face] = {'uv': uv.get(face, zone_uv(faces.get(face, zone))), 'texture': '#all'}
    if rot:
        angle, axis, origin = rot
        el['rotation'] = {'angle': angle, 'axis': axis, 'origin': [round(v, 3) for v in origin]}
    if light:
        el['light_emission'] = light
    return el


def flat(half_x, half_z, y0, y1, zone, **kw):
    """A box centred on the sword's axis."""
    return cube((8 - half_x, y0, 8 - half_z), (8 + half_x, y1, 8 + half_z), zone, **kw)


def sword():
    els = []
    # Pommel: a brass cap, a disc set with the pale gem (front and back), a small finial under it.
    els.append(flat(.5, .5, -8.6, -7.6, 'gold_dark'))
    els.append(flat(1.4, .9, -7.8, -5.4, 'gold', faces={'down': 'gold_dark'}))
    els.append(cube((7.3, -7.3, 6.95), (8.7, -5.9, 9.05), 'gem', light=10))
    # Grip, wrapped, between two brass collars.
    els.append(flat(.75, .75, -5.6, 1.6, 'grip'))
    els.append(flat(.95, .95, -5.7, -5.0, 'gold'))
    els.append(flat(.95, .95, 1.0, 1.7, 'gold'))
    # The scales: a beam across the blade, its ends turned down, a fulcrum spire over the middle.
    els.append(cube((1.2, 1.7, 7.45), (14.8, 2.7, 8.55), 'gold', faces={'down': 'gold_dark'}))
    els.append(flat(1.6, 1.0, 1.4, 3.4, 'gold_dark', faces={'up': 'gold'}))
    for side in (-1, 1):
        end = 8 + side * 6.8
        lo, hi = sorted((end, end - side * .8))
        els.append(cube((lo, 1.1, 7.6), (hi, 2.7, 8.4), 'gold_dark'))              # the beam's turned-down end
        # two fine chains down to the pan, a little apart
        for dz in (-.45, .45):
            els.append(cube((end - .12, -3.4, 8 + dz - .12), (end + .12, 1.2, 8 + dz + .12), 'chain'))
        els.append(cube((end - .14, -3.4, 7.86), (end + .14, 1.2, 8.14), 'chain'))
        # the pan: a shallow dish, wider at its rim
        els.append(cube((end - 1.3, -4.3, 6.7), (end + 1.3, -3.9, 9.3), 'pan', faces={'down': 'gold_dark'}))
        els.append(cube((end - 1.6, -3.9, 6.4), (end + 1.6, -3.5, 9.6), 'gold', faces={'up': 'pan'}))
    # Blade root (ricasso) in brass, then the white-gold blade narrowing to a point.
    els.append(cube((6.4, 2.7, 7.6), (9.6, 4.6, 8.4), 'gold_dark', faces={'up': 'gold'}))
    els.append(cube((6.6, 4.6, 7.66), (9.4, 21.5, 8.34), 'blade'))
    els.append(cube((6.9, 21.5, 7.68), (9.1, 25.5, 8.32), 'blade'))
    els.append(cube((7.25, 25.5, 7.7), (8.75, 27.8, 8.3), 'blade'))
    els.append(cube((7.3, 27.1, 7.72), (8.7, 28.5, 8.28), 'blade', rot=(45, 'z', (8, 27.8, 8))))
    # Bright edges and the glowing fuller down the middle of each face.
    els.append(cube((6.45, 4.8, 7.72), (6.65, 21.5, 8.28), 'blade_edge'))
    els.append(cube((9.35, 4.8, 7.72), (9.55, 21.5, 8.28), 'blade_edge'))
    els.append(cube((7.58, 4.6, 7.58), (8.42, 24.5, 8.42), 'fuller', light=9))
    # A small pair of scales engraved at the blade's root (a brass inlay, front and back).
    els.append(cube((7.0, 5.4, 7.56), (9.0, 5.7, 8.44), 'gold'))
    els.append(cube((7.85, 5.7, 7.56), (8.15, 7.2, 8.44), 'gold'))
    return els


def book():
    els = []
    x0, x1, y0, y1, z0, z1 = 3.0, 13.0, 1.0, 15.0, 6.2, 9.8
    t = .45                                   # thickness of a brass sheet
    # Back and front covers (sheets of brass), the page block between them, the rounded spine.
    els.append(cube((x0, y0, z0), (x1 + .3, y1, z0 + t), 'cover', faces={'up': 'cover_side', 'down': 'cover_side',
                                                                             'east': 'cover_side', 'west': 'cover_side'}))
    els.append(cube((x0, y0, z1 - t), (x1 + .3, y1, z1), 'cover', faces={'up': 'cover_side', 'down': 'cover_side',
                                                                             'east': 'cover_side', 'west': 'cover_side'}))
    els.append(cube((x0 + .4, y0 + .5, z0 + t), (x1, y1 - .5, z1 - t), 'pages',
                    faces={'east': 'pages', 'up': 'pages_end', 'down': 'pages_end'}))
    els.append(cube((x0 - .6, y0, z0 + .1), (x0 + .4, y1, z1 - .1), 'spine'))
    for y in (y0 + 2.2, y1 - 2.6):            # the spine's raised bands
        els.append(cube((x0 - .8, y, z0 + .2), (x0 - .4, y + .5, z1 - .2), 'gold'))
    # Corner guards and rivets on the front cover.
    for cx in (x1 - 1.2, x0 + .6):
        for cy in (y0, y1 - 1.2):
            els.append(cube((cx, cy, z1 - .1), (cx + 1.2, cy + 1.2, z1 + .25), 'gold'))
    # The emblem: a raised brass frame, a pair of scales inside it in mercury that glows.
    els.append(cube((x0 + 1.6, 4.2, z1 - .05), (x1 - 1.3, 4.6, z1 + .2), 'gold_dark'))
    els.append(cube((x0 + 1.6, 11.8, z1 - .05), (x1 - 1.3, 12.2, z1 + .2), 'gold_dark'))
    els.append(cube((x0 + 1.6, 4.6, z1 - .05), (x0 + 2.0, 11.8, z1 + .2), 'gold_dark'))
    els.append(cube((x1 - 1.7, 4.6, z1 - .05), (x1 - 1.3, 11.8, z1 + .2), 'gold_dark'))
    mid = (x0 + 1.8 + x1 - 1.5) / 2
    els.append(cube((mid - .2, 6.2, z1), (mid + .2, 10.6, z1 + .3), 'mercury', light=12))      # the post
    els.append(cube((mid - 2.6, 10.0, z1), (mid + 2.6, 10.4, z1 + .3), 'mercury', light=12))  # the beam
    for side in (-1, 1):
        px_ = mid + side * 2.2
        els.append(cube((px_ - .08, 8.4, z1), (px_ + .08, 10.0, z1 + .25), 'mercury', light=12))
        els.append(cube((px_ - 1.0, 8.0, z1), (px_ + 1.0, 8.4, z1 + .3), 'mercury', light=12))   # a pan
    els.append(cube((mid - 1.2, 6.0, z1), (mid + 1.2, 6.3, z1 + .3), 'mercury', light=12))      # the foot
    # A line of words in mercury under the emblem.
    els.append(cube((x0 + 2.4, 2.6, z1), (x1 - 2.1, 2.9, z1 + .15), 'mercury', light=10))
    # The clasp: a brass strap from the back cover round the fore-edge, its catch on the front.
    els.append(cube((x1 + .3, 7.0, z0), (x1 + .7, 9.0, z1), 'gold_dark'))
    els.append(cube((x1 - 1.2, 7.0, z1), (x1 + .7, 9.0, z1 + .3), 'gold', faces={'south': 'gold'}))
    # A red ribbon out of the bottom of the pages.
    els.append(cube((x0 + 3.0, y0 - 2.2, 7.95), (x0 + 3.8, y0 + .6, 8.05), 'ribbon',
                    rot=(-12, 'z', (x0 + 3.4, y0 + .6, 8))))
    return els


def sword_model():
    # Vanilla 'item/handheld' transforms turned -45 degrees about Z (see the module doc); scale for a longsword.
    return {
        'credit': 'Generated by tools/model_gen/justiciar/models.py',
        'textures': {'all': f'{NS}item/{NAME}_model', 'particle': f'{NS}item/{NAME}'},
        'elements': sword(),
        'display': {
            'gui': {'rotation': [0, 0, -45], 'translation': [-0.15, -0.15, 0], 'scale': [0.5, 0.5, 0.5]},
            'ground': {'translation': [0, 0, 0], 'scale': [0.3, 0.3, 0.3]},
            'fixed': {'rotation': [0, 0, -45], 'translation': [-0.15, -0.15, 0], 'scale': [0.5, 0.5, 0.5]},
            'head': {'rotation': [0, 0, -45], 'translation': [0, 10, 0], 'scale': [0.6, 0.6, 0.6]},
            'thirdperson_righthand': {'rotation': [0, -90, 10], 'translation': [0, 4, 0.5], 'scale': [0.6, 0.6, 0.6]},
            'thirdperson_lefthand': {'rotation': [0, 90, -10], 'translation': [0, 4, 0.5], 'scale': [0.6, 0.6, 0.6]},
            'firstperson_righthand': {'rotation': [0, -90, -20], 'translation': [1.13, 3.2, 1.13], 'scale': [0.48, 0.48, 0.48]},
            'firstperson_lefthand': {'rotation': [0, 90, 20], 'translation': [1.13, 3.2, 1.13], 'scale': [0.48, 0.48, 0.48]},
        },
    }


def book_model():
    return {
        'credit': 'Generated by tools/model_gen/justiciar/models.py',
        'textures': {'all': f'{NS}item/{NAME}_model', 'particle': f'{NS}item/{NAME}_book'},
        'elements': book(),
        'display': {
            'gui': {'rotation': [15, -25, 0], 'translation': [0, 0.5, 0], 'scale': [0.9, 0.9, 0.9]},
            'ground': {'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]},
            'fixed': {'scale': [1, 1, 1]},
            'head': {'translation': [0, 13, 0], 'scale': [0.8, 0.8, 0.8]},
            'thirdperson_righthand': {'rotation': [0, 0, 0], 'translation': [0, 2.5, 1], 'scale': [0.55, 0.55, 0.55]},
            'thirdperson_lefthand': {'rotation': [0, 0, 0], 'translation': [0, 2.5, 1], 'scale': [0.55, 0.55, 0.55]},
            'firstperson_righthand': {'rotation': [0, -70, 15], 'translation': [1.13, 3.2, 1.13], 'scale': [0.6, 0.6, 0.6]},
            'firstperson_lefthand': {'rotation': [0, 70, -15], 'translation': [1.13, 3.2, 1.13], 'scale': [0.6, 0.6, 0.6]},
        },
    }


def check(model):
    for el in model['elements']:
        for v in el['from'] + el['to']:
            assert -16 <= v <= 32, (el, v)


def main():
    paint().save(ASSETS / f'textures/item/{NAME}_model.png')
    for name, model in ((NAME, sword_model()), (NAME + '_book', book_model())):
        check(model)
        out = ASSETS / f'models/item/{name}.json'
        out.write_text(json.dumps(model, indent=2) + '\n', encoding='utf-8')
        print(out.relative_to(ROOT), len(model['elements']), 'elements')


if __name__ == '__main__':
    main()
