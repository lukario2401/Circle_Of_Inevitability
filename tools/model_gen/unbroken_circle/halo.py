"""The Unbroken Circle, the uniqueness of the Angel Of Redemption pathway: a pale gold halo worn on the back, held by
two white wings that rise and spread from the shoulder blades. Three rose marks sit on the ring: the
Beginning (top), the Process and the End. A thin pale mantle lies over the shoulders, closed by a gold clasp.

One geometry for both looks:

  unbroken_circle/halo.worn.json       the worn piece, in body-model pixels (x -4..4, y 0 at the neck down to 12,
                                       the back at z +2), read by client/uniqueness/WornJsonModel
  models/item/unbroken_circle_uniqueness.json   the same cubes as the 3-D item
  textures/item/unbroken_circle_uniqueness.png and textures/entity/equipment/humanoid/unbroken_circle_uniqueness.png
                                       the shared atlas (128x64, 32x16 regions)

Run from any directory: python tools/model_gen/unbroken_circle/halo.py   (Pillow required)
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
REGIONS = {'halo': (0, 0), 'halo_glow': (32, 0), 'mark': (64, 0), 'feather': (96, 0),
           'feather_dark': (0, 16), 'feather_tip': (32, 16), 'mantle': (64, 16), 'bone': (96, 16)}

HALO_CENTER = (0.0, -3.0, 5.0)     # behind the head (the head's back is at z +4), its top just over the crown
HALO_RADIUS = 6.4
HALO_SEGMENTS = 36
MARKS = (90, 210, 330)             # degrees, 90 = top: Beginning, Process, End
WING_ROOT = 1.6                    # the wings leave the back this far from the spine
WING_SPAN = 13.0                   # x of the wing tip
WING_SWEEP = .17                   # z gained per pixel outward: the wings sweep a little back, away from the arms


def wing_top(x):
    """The wing's leading edge: rises from the shoulder blade to the wrist, then levels toward the tip."""
    u = (x - WING_ROOT) / (WING_SPAN - WING_ROOT)
    return 2.2 - 8.0 * math.sin(min(1.0, u * 1.25) * math.pi / 2) + 1.2 * max(0.0, u - .8) / .2


def wing_bottom(x):
    """The trailing edge, where the longest feathers end: low near the body, rising to a point at the tip."""
    u = (x - WING_ROOT) / (WING_SPAN - WING_ROOT)
    return 11.0 - 3.0 * u - 6.5 * u ** 3


def body():
    """The cubes on the body part: (origin, size, region) in body pixels (x -4..4, y 0 at the neck down to 12,
    the back at z +2, the front at z -2)."""
    b = []

    def add(o, s, r):
        b.append(([round(v, 3) for v in o], [round(v, 3) for v in s], r))

    # the mantle over the shoulders, a collar in front closed by a gold clasp, and a fall down the upper back
    add((-4.35, -0.35, -2.4), (8.7, 1.4, 4.8), 'mantle')
    add((-4.4, 1.0, -2.45), (8.8, 1.2, .45), 'mantle')                    # the collar in front
    add((-0.7, 0.4, -2.75), (1.4, 1.4, .4), 'halo')                       # the clasp
    add((-.35, .75, -2.85), (.7, .7, .15), 'mark')                        # a rose stone in it
    add((-4.4, 1.0, 1.95), (8.8, 3.4, .5), 'mantle')                      # falling down the back
    add((-4.45, 4.3, 1.9), (8.9, .35, .6), 'halo')                        # its gold hem
    # the halo: a ring of short segments, a bright inner line on its back face. It hangs on the HEAD part (same pivot,
    # the neck, so the same pixels): it follows the head and never clips through it, even gliding.
    body_add, add = add, head_add
    cx, cy, cz = HALO_CENTER
    for i in range(HALO_SEGMENTS):
        a = 2 * math.pi * i / HALO_SEGMENTS
        x, y = cx + math.cos(a) * HALO_RADIUS, cy - math.sin(a) * HALO_RADIUS
        t = 1.6                                                           # overlapping, so the ring reads smooth
        add((x - t / 2, y - t / 2, cz - .35), (t, t, .7), 'halo')
        add((x - .5, y - .5, cz + .35), (1.0, 1.0, .1), 'halo_glow')
        add((x - .5, y - .5, cz - .45), (1.0, 1.0, .1), 'halo_glow')
    for deg in MARKS:                                                     # Beginning (top), Process, End
        a = math.radians(deg)
        x, y = cx + math.cos(a) * HALO_RADIUS, cy - math.sin(a) * HALO_RADIUS
        add((x - 1.0, y - 1.0, cz - .5), (2.0, 2.0, 1.0), 'mark')
        add((x - .45, y - .45, cz - .62), (.9, .9, 1.24), 'halo_glow')    # a light at its heart, both sides
    add = body_add
    # the bone of light that holds the halo to the back, between the wings
    add((-.5, cy + HALO_RADIUS - .4, 2.3), (1.0, 1.2, cz - 2.6), 'bone')
    # the wings: an arm rising from the shoulder blade, feathers hanging from it to a curved trailing edge
    for side in (-1, 1):
        def wadd(x0, y0, z0, sx, sy, sz, r):
            x = x0 if side > 0 else -(x0 + sx)
            add((x, y0, z0), (sx, sy, sz), r)

        def z_at(x):
            return 2.35 + WING_SWEEP * (x - WING_ROOT)
        n = 9
        step = (WING_SPAN - WING_ROOT) / n
        for i in range(n):                                                # the arm, a staircase up and out
            x = WING_ROOT + i * step
            top = wing_top(x + step / 2)
            wadd(x, top - .4, z_at(x) + .5, step + .15, 1.4, .9, 'bone')
        for i in range(n):                                                # primaries, the long back row
            x = WING_ROOT + i * step
            top = wing_top(x + step / 2) + .6
            bottom = wing_bottom(x + step / 2)
            wadd(x + .05, top, z_at(x) + .55, step - .1, bottom - top, .6,
                 'feather' if i % 2 == 0 else 'feather_dark')
            wadd(x + .15, bottom - 1.1, z_at(x) + .5, step - .3, 1.1, .7, 'feather_tip')
        for i in range(n - 1):                                            # coverts, a shorter row over them
            x = WING_ROOT + .3 + i * step
            top = wing_top(x + step / 2) + .7
            bottom = top + (wing_bottom(x + step / 2) - top) * .48
            wadd(x, top, z_at(x) + 1.1, step + .2, bottom - top, .45, 'feather')
    for (o, s, r) in b:                                                   # each cube's box UV fits its 32x16 region
        assert 2 * (s[0] + s[2]) <= 32 and s[1] + s[2] <= 16, (o, s, r)
    return b


HEAD = []                          # the halo's cubes (filled by body())


def head_add(o, s, r):
    HEAD.append(([round(v, 3) for v in o], [round(v, 3) for v in s], r))


def boxes():
    HEAD.clear()
    b = body()
    return {'body': b, 'head': list(HEAD)}


def paint(region, x, y):
    t = y / 15
    if region == 'halo':
        s = 1.0 - .05 * t                                                 # one even gold: no seams between segments
        return tuple(min(255, int(v * s)) for v in (238, 204, 116)) + (255,)
    if region == 'halo_glow':
        return (255, 248, 222, 255)
    if region == 'mark':
        return (int(222 - 30 * t), int(108 - 20 * t), int(124 - 20 * t), 255)
    if region == 'feather':
        c = 246 - 34 * t
        if x % 6 == 0:
            c -= 18                                                       # the shaft
        return int(c), int(c), int(c + 6 if c < 249 else 255), 255
    if region == 'feather_dark':
        c = 222 - 40 * t
        return int(c), int(c), int(min(255, c + 12)), 255
    if region == 'feather_tip':
        return (236, 212, 150, 255)
    if region == 'mantle':
        c = 232 - 22 * t
        return int(c), int(c - 6), int(c - 20), 255
    if region == 'bone':
        return (250, 240, 210, 255)
    return 0, 0, 0, 0


def atlas():
    img = Image.new('RGBA', (W, H))
    for name, (ox, oy) in REGIONS.items():
        for y in range(16):
            for x in range(32):
                img.putpixel((ox + x, oy + y), paint(name, x, y))
    return img


def item_model(parts):
    def uv(region):
        x, y = REGIONS[region]
        return [x * 16 / W, y * 16 / H, (x + 6) * 16 / W, (y + 6) * 16 / H]

    k = .62
    elements = []
    for (ox, oy, oz), (sx, sy, sz), region in parts['body'] + parts['head']:
        frm = [8 + k * ox, k * (13 - (oy + sy)) + 1.5, 8 + k * (oz - 3)]
        to = [8 + k * (ox + sx), k * (13 - oy) + 1.5, 8 + k * (oz + sz - 3)]
        faces = {f: {'texture': '#atlas', 'uv': uv(region)} for f in ('north', 'south', 'east', 'west', 'up', 'down')}
        elements.append({'from': [round(v, 3) for v in frm], 'to': [round(v, 3) for v in to], 'faces': faces})
    for e in elements:
        for i in range(3):
            assert -16 <= e['from'][i] <= 32 and -16 <= e['to'][i] <= 32, e
    return {
        'credit': 'Generated by tools/model_gen/unbroken_circle/halo.py',
        'textures': {'atlas': NS + 'item/' + ID, 'particle': NS + 'item/' + ID},
        'elements': elements,
        'gui_light': 'front',                                             # lit like a flat icon: white wings, not grey
        'display': {
            'gui': {'rotation': [10, 20, 0], 'translation': [0, 0, 0], 'scale': [0.9, 0.9, 0.9]},
            'ground': {'translation': [0, 2, 0], 'scale': [0.4, 0.4, 0.4]},
            'fixed': {'rotation': [0, 180, 0], 'scale': [0.8, 0.8, 0.8]},
            'thirdperson_righthand': {'rotation': [75, 180, 0], 'translation': [0, 2.5, 0], 'scale': [0.4, 0.4, 0.4]},
            'thirdperson_lefthand': {'rotation': [75, 180, 0], 'translation': [0, 2.5, 0], 'scale': [0.4, 0.4, 0.4]},
            'firstperson_righthand': {'rotation': [0, 160, 0], 'translation': [2, 3, 1], 'scale': [0.3, 0.3, 0.3]},
            'firstperson_lefthand': {'rotation': [0, 160, 0], 'translation': [2, 3, 1], 'scale': [0.3, 0.3, 0.3]},
        },
    }


def main():
    parts = boxes()
    img = atlas()
    for path in ('textures/item/' + ID + '.png', 'textures/entity/equipment/humanoid/' + ID + '.png'):
        (ASSETS / path).parent.mkdir(parents=True, exist_ok=True)
        img.save(ASSETS / path, optimize=True)
    worn = {'credit': 'Generated by tools/model_gen/unbroken_circle/halo.py', 'texture_size': [W, H],
            'regions': {k: list(v) for k, v in REGIONS.items()},
            'parts': {part: [{'origin': o, 'size': s, 'region': r} for o, s, r in cubes] for part, cubes in parts.items()}}
    (ASSETS / 'unbroken_circle').mkdir(exist_ok=True)
    (ASSETS / 'unbroken_circle/halo.worn.json').write_text(json.dumps(worn, indent=1) + '\n')
    (ASSETS / 'models/item' / (ID + '.json')).write_text(json.dumps(item_model(parts), indent=1) + '\n')
    (ASSETS / 'items' / (ID + '.json')).write_text(json.dumps({'model': {'type': 'minecraft:model', 'model': NS + 'item/' + ID}}, indent=2) + '\n')
    (ASSETS / 'equipment' / (ID + '.json')).write_text(json.dumps({'layers': {'humanoid': [{'texture': NS + ID}]}}, indent=2) + '\n')
    print(sum(len(c) for c in parts.values()), 'cubes')


if __name__ == '__main__':
    main()
