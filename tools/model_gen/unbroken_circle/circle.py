"""The Unbroken Circle, the uniqueness of the Angel Of Redemption pathway (the Circle of Inevitability, whose last
step is the Eternal Aeon). Not an angel's look: the look of the Circle itself, in the pathway's colours (dark iron,
crimson, the slate grey 8C93A8, as its circle_ring, inevitable_crown and giant_aeon models).

  - the Ring of Fate: a dark iron ring that hangs level around the waist, never touching it, twelve crimson studs on it
    like the hours of a clock and three slate stones for the Beginning, the Process and the End
  - the Wheel: a small clock wheel on the upper back, an iron rim, a crimson inner ring and three slate hands (past,
    present, future) of three lengths
  - an iron gorget around the neck with a crimson trim, iron pauldrons with a crimson stud on each shoulder
  - the Chain: iron links crossing the chest from the left shoulder to the right hip, and back again behind

Nothing rises above the shoulders, so the head never meets it, standing or gliding.

One geometry for both looks:

  unbroken_circle/circle.worn.json     the worn piece, one list of cubes per body part (body: x -4..4, y 0 at the neck
                                       down to 12, the back at z +2; arms in arm pixels), read by
                                       client/uniqueness/WornJsonModel
  models/item/unbroken_circle_uniqueness.json   the same cubes as the 3-D item
  textures/item/unbroken_circle_uniqueness.png and textures/entity/equipment/humanoid/unbroken_circle_uniqueness.png
                                       the shared atlas (128x64, 32x16 regions)

Run from any directory: python tools/model_gen/unbroken_circle/circle.py   (Pillow required)
"""
import json
import math
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[3]
ASSETS = ROOT / 'src/main/resources/assets/circle_of_inevitability'
NS = 'circle_of_inevitability:'
ID = 'unbroken_circle_uniqueness'
W, H = 128, 64
REGIONS = {'iron': (0, 0), 'iron_edge': (32, 0), 'crimson': (64, 0), 'crimson_glow': (96, 0),
           'slate': (0, 16), 'slate_dark': (32, 16), 'chain': (64, 16), 'bone': (96, 16)}

RING_Y = 8.4            # the Ring of Fate: its height (waist), radius, segments, tilt (back higher by this much)
RING_RADIUS = 9.2
RING_SEGMENTS = 52
RING_TILT = 1.4
LOOP_Y = 8.2            # the Loop: a thinner crimson ring crossing it, tilted side to side (an armillary of two)
LOOP_RADIUS = 10.4
LOOP_TILT = 2.6
STONES = (90, 210, 330)  # degrees around the ring (90 = the back): the Beginning, the Process, the End
WHEEL = (0.0, 4.6, 2.55)  # the Wheel on the back: centre (z: its front face, just off the back)
WHEEL_RADIUS = 3.4
HANDS = ((100, 2.9), (220, 2.2), (335, 1.6))  # (degrees, length): past, present, future


def cubes():
    parts = {'body': [], 'right_arm': [], 'left_arm': []}

    def add(part, o, s, r):
        parts[part].append(([round(v, 3) for v in o], [round(v, 3) for v in s], r))

    body = lambda o, s, r: add('body', o, s, r)

    # the gorget around the neck, its crimson trim
    body((-4.35, -0.4, -2.35), (8.7, 1.5, 4.7), 'iron')
    body((-4.45, 0.95, -2.45), (8.9, .35, 4.9), 'crimson')
    body((-.6, .1, -2.75), (1.2, 1.2, .4), 'crimson_glow')            # a stone at the throat

    # the Ring of Fate around the waist, tipped a little (higher behind), and the Loop crossing it side to side
    def ring_at(a):
        x, z = math.cos(a) * RING_RADIUS, math.sin(a) * RING_RADIUS
        return x, RING_Y - math.sin(a) * RING_TILT, z

    for i in range(RING_SEGMENTS):
        x, y, z = ring_at(2 * math.pi * i / RING_SEGMENTS)
        t = 1.35
        body((x - t / 2, y - .45, z - t / 2), (t, .9, t), 'iron')
        body((x - .45, y - .55, z - .45), (.9, .1, .9), 'iron_edge')    # a pale line under it
    for h in range(12):                                                 # the hours
        x, y, z = ring_at(2 * math.pi * h / 12)
        body((x - .45, y - 1.0, z - .45), (.9, .6, .9), 'crimson')
    for deg in STONES:                                                  # Beginning, Process, End
        x, y, z = ring_at(math.radians(deg))
        body((x - .9, y - 1.4, z - .9), (1.8, 1.8, 1.8), 'slate')
        body((x - .4, y - 1.65, z - .4), (.8, .3, .8), 'crimson_glow')
    for i in range(72):
        a = 2 * math.pi * i / 72
        x, z = math.cos(a) * LOOP_RADIUS, math.sin(a) * LOOP_RADIUS
        y = LOOP_Y + math.cos(a) * LOOP_TILT
        body((x - .5, y - .45, z - .5), (1.0, .9, 1.0), 'crimson')

    # the Wheel on the upper back: rim, crimson inner ring, hub and three hands
    cx, cy, cz = WHEEL
    for i in range(28):
        a = 2 * math.pi * i / 28
        x, y = cx + math.cos(a) * WHEEL_RADIUS, cy - math.sin(a) * WHEEL_RADIUS
        body((x - .6, y - .6, cz), (1.2, 1.2, .9), 'iron')
    for i in range(20):
        a = 2 * math.pi * i / 20
        x, y = cx + math.cos(a) * 2.1, cy - math.sin(a) * 2.1
        body((x - .35, y - .35, cz + .5), (.7, .7, .3), 'crimson')
    body((cx - 3.6, cy - 3.6, cz - .05), (7.2, 7.2, .3), 'slate_dark')  # the dark face behind it all
    body((cx - .7, cy - .7, cz + .3), (1.4, 1.4, 1.0), 'iron_edge')     # the hub
    for deg, length in HANDS:
        a = math.radians(deg)
        for k in range(1, int(length / .45) + 1):
            d = k * .45
            x, y = cx + math.cos(a) * d, cy - math.sin(a) * d
            body((x - .25, y - .25, cz + .8), (.5, .5, .3), 'slate')
    for h in range(12):                                                 # the hour marks on the rim
        a = 2 * math.pi * h / 12
        x, y = cx + math.cos(a) * WHEEL_RADIUS, cy - math.sin(a) * WHEEL_RADIUS
        body((x - .3, y - .3, cz + .85), (.6, .6, .25), 'bone')

    # the Chain: from the left shoulder across the chest to the right hip, and back behind
    for side_z, face in ((-2.45, -.5), (2.05, .4)):
        for k in range(14):
            u = k / 13
            x = 3.4 - 6.8 * u if side_z < 0 else -3.4 + 6.8 * u
            y = 1.2 + 9.0 * u
            if k % 2 == 0:
                body((x - .45, y - .35, side_z), (.9, .7, .45), 'chain')
            else:
                body((x - .2, y - .45, side_z - .05 if side_z < 0 else side_z), (.4, .9, .55), 'iron_edge')

    # pauldrons: an iron cap on each shoulder, a crimson stud on its outer face
    for part, side in (('right_arm', -1), ('left_arm', 1)):
        def arm(o, s, r):
            x, y, z = o
            if side > 0:
                x = -(x + s[0])                                         # mirror (right arm box x -3..1, left -1..3)
            add(part, (x, y, z), s, r)
        arm((-3.45, -2.5, -2.45), (4.6, 2.6, 4.9), 'iron')
        arm((-3.55, -.2, -2.55), (4.8, .5, 5.1), 'crimson')
        arm((-3.85, -1.9, -.7), (.5, 1.4, 1.4), 'crimson_glow')
        arm((-3.3, -3.0, -1.6), (4.3, .6, 3.2), 'iron_edge')
    return parts


def paint(region, x, y):
    t = y / 15
    if region == 'iron':
        c = 30 + 10 * (1 - t)
        if (x + y) % 7 == 0:
            c += 8
        return int(c), int(c), int(c + 8), 255
    if region == 'iron_edge':
        return 92, 96, 110, 255
    if region == 'crimson':
        return int(150 - 30 * t), 22, 34, 255
    if region == 'crimson_glow':
        return 236, 78, 88, 255
    if region == 'slate':
        s = .9 + .1 * math.sin(x * .8)
        return int(140 * s), int(147 * s), int(168 * s), 255
    if region == 'slate_dark':
        return 44, 46, 56, 255
    if region == 'chain':
        return 70, 72, 84, 255
    if region == 'bone':
        return 214, 208, 192, 255
    return 0, 0, 0, 0


def atlas():
    img = Image.new('RGBA', (W, H))
    for name, (ox, oy) in REGIONS.items():
        for y in range(16):
            for x in range(32):
                img.putpixel((ox + x, oy + y), paint(name, x, y))
    return img


ARM_OFFSET = {'right_arm': (-5, 2), 'left_arm': (5, 2)}


def item_model(parts):
    def uv(region):
        x, y = REGIONS[region]
        return [x * 16 / W, y * 16 / H, (x + 6) * 16 / W, (y + 6) * 16 / H]

    k = .9
    elements = []
    for part, cubes_ in parts.items():
        if part != 'body':                                              # the item is the Circle itself: no pauldrons
            continue
        dx, dy = ARM_OFFSET.get(part, (0, 0))
        for (ox, oy, oz), (sx, sy, sz), region in cubes_:
            ox, oy = ox + dx, oy + dy
            frm = [8 + k * ox, k * (12 - (oy + sy)) + 1, 8 + k * oz]
            to = [8 + k * (ox + sx), k * (12 - oy) + 1, 8 + k * (oz + sz)]
            faces = {f: {'texture': '#atlas', 'uv': uv(region)} for f in ('north', 'south', 'east', 'west', 'up', 'down')}
            elements.append({'from': [round(v, 3) for v in frm], 'to': [round(v, 3) for v in to], 'faces': faces})
    for e in elements:
        for i in range(3):
            assert -16 <= e['from'][i] <= 32 and -16 <= e['to'][i] <= 32, e
    return {
        'credit': 'Generated by tools/model_gen/unbroken_circle/circle.py',
        'textures': {'atlas': NS + 'item/' + ID, 'particle': NS + 'item/' + ID},
        'elements': elements,
        'gui_light': 'front',
        'display': {
            'gui': {'rotation': [22, 20, 0], 'translation': [0, 1.5, 0], 'scale': [0.62, 0.62, 0.62]},
            'ground': {'translation': [0, 2, 0], 'scale': [0.35, 0.35, 0.35]},
            'fixed': {'rotation': [0, 180, 0], 'scale': [0.6, 0.6, 0.6]},
            'thirdperson_righthand': {'rotation': [75, 180, 0], 'translation': [0, 2.5, 0], 'scale': [0.3, 0.3, 0.3]},
            'thirdperson_lefthand': {'rotation': [75, 180, 0], 'translation': [0, 2.5, 0], 'scale': [0.3, 0.3, 0.3]},
            'firstperson_righthand': {'rotation': [0, 160, 0], 'translation': [2, 3, 1], 'scale': [0.25, 0.25, 0.25]},
            'firstperson_lefthand': {'rotation': [0, 160, 0], 'translation': [2, 3, 1], 'scale': [0.25, 0.25, 0.25]},
        },
    }


def main():
    parts = cubes()
    for cubes_ in parts.values():                                       # every cube's texture must fit its region
        for _, (sx, sy, sz), _r in cubes_:
            assert 2 * (sx + sz) <= 32 and sz + sy <= 16, (sx, sy, sz)
    img = atlas()
    for path in ('textures/item/' + ID + '.png', 'textures/entity/equipment/humanoid/' + ID + '.png'):
        (ASSETS / path).parent.mkdir(parents=True, exist_ok=True)
        img.save(ASSETS / path, optimize=True)
    worn = {'credit': 'Generated by tools/model_gen/unbroken_circle/circle.py', 'texture_size': [W, H],
            'regions': {k: list(v) for k, v in REGIONS.items()},
            'parts': {part: [{'origin': o, 'size': s, 'region': r} for o, s, r in cubes_] for part, cubes_ in parts.items()}}
    (ASSETS / 'unbroken_circle').mkdir(exist_ok=True)
    (ASSETS / 'unbroken_circle/circle.worn.json').write_text(json.dumps(worn, indent=1) + '\n')
    (ASSETS / 'models/item' / (ID + '.json')).write_text(json.dumps(item_model(parts), indent=1) + '\n')
    (ASSETS / 'items' / (ID + '.json')).write_text(json.dumps({'model': {'type': 'minecraft:model', 'model': NS + 'item/' + ID}}, indent=2) + '\n')
    (ASSETS / 'equipment' / (ID + '.json')).write_text(json.dumps({'layers': {'humanoid': [{'texture': NS + ID}]}}, indent=2) + '\n')
    print(sum(len(c) for c in parts.values()), 'cubes')


if __name__ == '__main__':
    main()
