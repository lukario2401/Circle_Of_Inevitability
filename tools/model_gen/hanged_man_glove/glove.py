"""The Hanged Man (the soul glove Uniqueness): its texture, its 3-D item model and a flat picture.

  The glove  pale, ash-white leather, a flared cuff edged with braided rope, a twist of hangman's rope wound round the
             wrist with a loose end that hangs down past the knuckles and ends in a small noose, bone plates over the
             knuckles, and on the back of the hand a soul eye. Faint veins run under the leather.

The soul eye and the veins are painted in greys and tinted in game with the glow colour of the souls the glove holds
(HangedManGlow.colour: a dim ash teal when empty, a bright soul cyan at 33 souls). items/hanged_man.json takes the tint
from the stack's custom_model_data colour 0, which HangedManGlow.paint keeps up to date.

On a player the glove is not drawn as a held item: client/hanged_man/HangedManGlove draws it fitted on the arm (shape
in client/hanged_man/GloveShape, plain Java) with THIS texture, in third person and in first person. The item model
written here is what the inventory, a dropped glove and an item frame show (and the fallback in the hand).

Run from any directory: python tools/model_gen/hanged_man_glove/glove.py   (Pillow required)
Writes textures/item/hanged_man_model.png (64 x 64, shared by the item model and the worn glove; its zones are listed in
ZONES and must match GloveShape's rects), models/item/hanged_man.json, items/hanged_man.json and the flat picture
textures/item/hanged_man.png (particles).

Model space is Minecraft's: pixels, +Y up, every coordinate inside -16..32. The glove stands on its cuff at y = 0,
fingers up, centred on x = z = 8, the back of the hand (eye, knuckle plates) facing south (+Z).
"""
import json
import math
import random
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[3]
ASSETS = ROOT / 'src/main/resources/assets/circle_of_inevitability'
NS = 'circle_of_inevitability:'
NAME = 'hanged_man'
TEX = 64

# zone name -> (x, y) of its 16 x 16 pixel square in the 64 x 64 texture. GloveShape uses the same squares.
ZONES = {
    'leather': (0, 0), 'fingers': (16, 0), 'cuff': (32, 0), 'rope': (48, 0),
    'bone': (0, 16), 'eye': (16, 16), 'veins': (32, 16), 'inner': (48, 16),
    'palm': (0, 32), 'veins_hand': (16, 32), 'cord': (32, 32), 'noose': (48, 32),
}

LEATHER = (214, 208, 196)
LEATHER_SHADE = (176, 168, 156)
STITCH = (96, 74, 70)
CUFF = (188, 180, 168)
HEMP = (152, 130, 98)
HEMP_DARK = (98, 80, 60)
BONE = (232, 228, 212)
INNER = (34, 30, 34)


def clamp(c):
    return tuple(max(0, min(255, int(round(v)))) for v in c)


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(len(a)))


def zone_uv(name):
    """The zone in item-model uv units (0..16 across the whole texture)."""
    x, y = ZONES[name]
    return [x / 4, y / 4, (x + 16) / 4, (y + 16) / 4]


def paint():
    rnd = random.Random(3301)
    img = Image.new('RGBA', (TEX, TEX), (0, 0, 0, 0))
    px = img.load()

    def fill(name, fn):
        x0, y0 = ZONES[name]
        for y in range(16):
            for x in range(16):
                c = fn(x, y)
                px[x0 + x, y0 + y] = clamp(c[:3]) + ((255,) if len(c) == 3 else (int(c[3]),))

    def n(a):
        return rnd.uniform(-a, a)

    def leather(x, y):
        grain = n(7) + (6 if (x * 7 + y * 3) % 11 == 0 else 0)
        c = mix(LEATHER, LEATHER_SHADE, y / 30 + .1 * math.sin(x * .9 + y * .4))
        if x in (0, 15):                                  # seams down the sides
            c = mix(c, STITCH, .55 if y % 2 == 0 else .2)
        return tuple(v + grain for v in c)

    def fingers(x, y):
        c = leather(x, y)
        if x % 4 == 0 and y > 3:                          # the gaps between four fingers
            c = mix(c, STITCH, .6)
        if y < 3:                                         # the knuckle crease
            c = mix(c, LEATHER_SHADE, .5)
        if y == 15:
            c = mix(c, LEATHER_SHADE, .7)
        return c

    def cuff(x, y):
        c = tuple(v + n(6) for v in mix(CUFF, LEATHER_SHADE, .25 * math.sin(x * .7)))
        if y <= 2 or y >= 13:                             # braided rope edges
            twist = (x + (y if y <= 2 else y - 13)) % 3
            c = mix(HEMP, HEMP_DARK, .25 + .3 * twist) + ()
        elif y in (3, 12):
            c = mix(c, STITCH, .6)
        return c

    def rope(x, y):
        strand = ((x + y) % 6) / 6                        # twisted strands running diagonally
        c = mix(HEMP, HEMP_DARK, abs(strand - .5) * 1.6)
        if (x + y) % 6 == 0:
            c = mix(c, (60, 48, 36), .6)
        return tuple(v + n(8) for v in c)

    def bone(x, y):
        c = mix(BONE, (196, 190, 170), (abs(x - 7.5) / 8) ** 2 + y / 40)
        if y % 5 == 4:
            c = mix(c, (150, 140, 120), .5)
        return tuple(v + n(5) for v in c)

    def eye(x, y):
        # a soul eye in greys (tinted in game): bright almond, darker rim, a black slit of a pupil
        dx, dy = (x - 7.5) / 7.5, (y - 7.5) / 4.6
        d = dx * dx + dy * dy
        if d > 1:
            return mix(LEATHER, LEATHER_SHADE, .5)
        if abs(x - 7.5) < 1.0 and abs(y - 7.5) < 3.4:
            return (20, 22, 24)
        g = 255 - 120 * d
        return (g, g, g)

    def veins(name_seed):
        r = random.Random(name_seed)
        grid = [[0.0] * 16 for _ in range(16)]
        for _ in range(5):                                # a few branching veins crawling up the leather
            x, y = r.uniform(0, 16), 16.0
            for _ in range(28):
                if 0 <= int(x) < 16 and 0 <= int(y) < 16:
                    grid[int(y)][int(x)] = max(grid[int(y)][int(x)], .75 + r.uniform(0, .25))
                x += r.choice((-1, 0, 0, 1)) * .8
                y -= .6
                if r.random() < .12:
                    bx, by = x, y
                    for _ in range(5):
                        bx += r.choice((-1, 1)) * .8
                        by -= .5
                        if 0 <= int(bx) < 16 and 0 <= int(by) < 16:
                            grid[int(by)][int(bx)] = max(grid[int(by)][int(bx)], .5)
        return lambda x, y: (235, 235, 235, int(255 * grid[y][x])) if grid[y][x] > 0 else (0, 0, 0, 0)

    def inner(x, y):
        return tuple(v + n(4) for v in mix(INNER, (60, 52, 56), y / 16))

    def palm(x, y):
        c = mix(LEATHER_SHADE, (150, 142, 132), .3 + n(.08))
        if (x - 8) ** 2 + (y - 9) ** 2 < 20 and (x + y) % 3 == 0:
            c = mix(c, STITCH, .35)                       # a worn patch in the palm
        return c

    def cord(x, y):
        c = mix(HEMP, HEMP_DARK, abs(((x * 2 + y) % 5) / 5 - .5) * 1.8)
        return tuple(v + n(6) for v in c)

    def noose(x, y):
        c = rope(x, y)
        if y % 4 == 0:                                    # the wraps of the knot
            c = mix(c, (60, 48, 36), .7)
        return c

    fill('leather', leather)
    fill('fingers', fingers)
    fill('cuff', cuff)
    fill('rope', rope)
    fill('bone', bone)
    fill('eye', eye)
    fill('veins', veins(7))
    fill('inner', inner)
    fill('palm', palm)
    fill('veins_hand', veins(19))
    fill('cord', cord)
    fill('noose', noose)
    return img


def cube(frm, to, zone, faces=None, tint=False, rot=None, light=0, skip=()):
    faces = faces or {}
    el = {'from': [round(v, 3) for v in frm], 'to': [round(v, 3) for v in to], 'faces': {}}
    for f in ('north', 'south', 'east', 'west', 'up', 'down'):
        if f in skip:
            continue
        z = faces.get(f, zone)
        face = {'uv': zone_uv(z), 'texture': '#all'}
        if tint or z in ('eye', 'veins', 'veins_hand'):
            face['tintindex'] = 0
        el['faces'][f] = face
    if rot:
        angle, axis, origin = rot
        el['rotation'] = {'angle': angle, 'axis': axis, 'origin': list(origin)}
    if light:
        el['light_emission'] = light
    return el


def glove():
    els = []
    # cuff: flared, open at the bottom (its inside shows when you look in)
    els.append(cube((4.4, 0, 5.4), (11.6, 4.2, 10.6), 'cuff', faces={'up': 'cuff', 'down': 'inner'}))
    # forearm and back of the hand
    els.append(cube((5.3, 4.2, 6.0), (10.7, 7.6, 10.0), 'leather'))
    els.append(cube((5.25, 4.2, 9.95), (10.75, 7.6, 10.05), 'veins', skip=('north', 'east', 'west', 'up', 'down')))
    # the rope wound round the wrist
    els.append(cube((5.0, 5.4, 5.7), (11.0, 6.4, 10.3), 'rope'))
    # the hand
    els.append(cube((5.0, 7.6, 6.2), (11.0, 11.6, 9.8), 'leather', faces={'north': 'palm', 'up': 'fingers'}))
    els.append(cube((4.95, 7.6, 9.75), (11.05, 11.6, 9.85), 'veins_hand', skip=('north', 'east', 'west', 'up', 'down')))
    # four fingers, slightly curled toward the palm (north)
    for i, (x, top) in enumerate(((5.1, 14.4), (6.6, 15.3), (8.1, 15.0), (9.6, 13.9))):
        els.append(cube((x, 11.6, 6.5), (x + 1.3, top, 8.3), 'fingers', faces={'north': 'palm'},
                        rot=(-22.5, 'x', (8, 11.6, 8))))
    # the thumb, on the west side, turned in
    els.append(cube((3.6, 8.2, 6.8), (5.0, 11.4, 8.6), 'fingers', faces={'north': 'palm'},
                    rot=(22.5, 'z', (5.0, 8.2, 7.7))))
    # bone plates over the knuckles (south, the back of the hand)
    els.append(cube((5.0, 10.6, 9.8), (11.0, 11.8, 10.4), 'bone'))
    els.append(cube((6.2, 8.0, 9.8), (9.8, 8.6, 10.2), 'bone'))
    # the soul eye on the back of the hand: tinted with the glow colour, and it glows
    els.append(cube((6.4, 8.7, 9.85), (9.6, 10.5, 10.35), 'eye', tint=True, light=12,
                    skip=('north',)))
    # the loose end of the rope, hanging from the wrist on the east side, ending in a small noose
    els.append(cube((11.0, 1.8, 7.5), (11.8, 5.9, 8.3), 'cord'))
    els.append(cube((11.0, -0.4, 7.2), (12.0, 1.8, 8.6), 'noose'))
    els.append(cube((10.9, -3.2, 7.6), (12.1, -2.6, 8.2), 'cord'))                  # bottom of the loop
    els.append(cube((10.9, -2.6, 7.6), (11.4, -0.4, 8.2), 'cord'))
    els.append(cube((11.6, -2.6, 7.6), (12.1, -0.4, 8.2), 'cord'))
    return els


def model():
    return {
        'credit': 'Generated by tools/model_gen/hanged_man_glove/glove.py',
        'textures': {'all': f'{NS}item/{NAME}_model', 'particle': f'{NS}item/{NAME}'},
        'elements': glove(),
        'display': {
            'gui': {'rotation': [15, -30, 10], 'translation': [0, 0.5, 0], 'scale': [0.8, 0.8, 0.8]},
            'ground': {'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]},
            'fixed': {'rotation': [0, 180, 0], 'scale': [0.85, 0.85, 0.85]},
            'head': {'translation': [0, 14, 0], 'scale': [0.8, 0.8, 0.8]},
            # only seen if the worn glove can't be drawn (HangedManGlove hides the held item and draws it on the arm)
            'thirdperson_righthand': {'rotation': [-90, 0, 0], 'translation': [0, 1, -2.5], 'scale': [0.5, 0.5, 0.5]},
            'thirdperson_lefthand': {'rotation': [-90, 0, 0], 'translation': [0, 1, -2.5], 'scale': [0.5, 0.5, 0.5]},
            'firstperson_righthand': {'rotation': [0, -100, 20], 'translation': [1.5, 2, 0], 'scale': [0.6, 0.6, 0.6]},
            'firstperson_lefthand': {'rotation': [0, 80, -20], 'translation': [1.5, 2, 0], 'scale': [0.6, 0.6, 0.6]},
        },
    }


def item_definition():
    return {
        'model': {
            'type': 'minecraft:model',
            'model': f'{NS}item/{NAME}',
            'tints': [{'type': 'minecraft:custom_model_data', 'index': 0, 'default': 0x5E7F7C}],
        }
    }


def icon(size):
    """A flat picture of the glove (particles)."""
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    px = img.load()
    s = size / 16

    def rect(x0, y0, x1, y1, c):
        for y in range(int(y0 * s), int(y1 * s)):
            for x in range(int(x0 * s), int(x1 * s)):
                px[x, y] = c

    lea, sh, rp = LEATHER + (255,), LEATHER_SHADE + (255,), HEMP + (255,)
    for i, top in enumerate((2, 1, 1.5, 3)):          # fingers
        rect(4 + i * 2, top, 5.6 + i * 2, 6, lea)
    rect(2, 6, 4, 9, sh)                              # thumb
    rect(4, 5, 12, 10, lea)                           # hand
    rect(4, 5, 12, 6, BONE + (255,))                  # knuckle plates
    rect(6.5, 7, 9.5, 8.5, (126, 232, 218, 255))      # the soul eye
    rect(7.6, 7, 8.4, 8.5, (20, 22, 24, 255))
    rect(4.5, 10, 11.5, 12, lea)                      # forearm
    rect(4.3, 11, 11.7, 12, rp)                       # rope round the wrist
    rect(4, 12, 12, 15, CUFF + (255,))                # cuff
    rect(4, 14, 12, 15, rp)
    rect(12, 11, 13, 14, rp)                          # loose end and noose
    rect(11.5, 14, 13.5, 16, rp)
    return img


def check(m):
    for el in m['elements']:
        for v in el['from'] + el['to']:
            assert -16 <= v <= 32, (el, v)
        r = el.get('rotation')
        if r:
            assert r['angle'] in (-45, -22.5, 0, 22.5, 45), r


def main():
    paint().save(ASSETS / f'textures/item/{NAME}_model.png')
    icon(32).save(ASSETS / f'textures/item/{NAME}.png')
    m = model()
    check(m)
    out = ASSETS / f'models/item/{NAME}.json'
    out.write_text(json.dumps(m, indent=2) + '\n', encoding='utf-8')
    print(out.relative_to(ROOT), len(m['elements']), 'elements')
    items = ASSETS / f'items/{NAME}.json'
    items.write_text(json.dumps(item_definition(), indent=2) + '\n', encoding='utf-8')
    print(items.relative_to(ROOT))


if __name__ == '__main__':
    main()
