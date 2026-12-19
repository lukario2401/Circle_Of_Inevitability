"""The Wheel of Fortune's die (the Snake Of Mercury / Wheel of Fortune Uniqueness): its texture and item model.

A bone white die with black edges and glowing blood red pips in dark red sockets (luka, 2026-12-19). Opposite faces add up to 7:
up 1, down 6, north 2, south 5, west 3, east 4 (the same faces as client/wheel_of_fortune/DieShape, whose die-space
-y is the model's up and -z its north).

Writes
  textures/item/wheel_of_fortune_model.png   64 x 64, 16 x 16 zones; row 0 is DieShape's ZONES (ivory, gold, socket,
                                             pip), row 1 holds the item model's face (bone white with a black rim)
  textures/item/wheel_of_fortune.png         16 x 16 flat die (particles when it breaks, anything that wants a flat icon)
  models/item/wheel_of_fortune.json          the item model: inventory icon, dropped, item frames, mobs holding it

The body is tinted in game (tintindex 0) with custom_model_data colour 0 and the pips (tintindex 1, light_emission 15)
with colour 1, both painted onto the stack by WheelOfFortuneLook: a little gold with Luck, dark violet with Hex. So the bone
and the pips here are near white, the edges black and the pips blood red (tinted).

Run from any directory: python tools/model_gen/wheel_of_fortune/die.py   (Pillow required)
"""
import json
import math
import random
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[3]
ASSETS = ROOT / 'src/main/resources/assets/circle_of_inevitability'
NS = 'circle_of_inevitability:'
NAME = 'wheel_of_fortune'
TEX = 64

# bone white body; the 'gold' zone is now the black edges (the names are kept so DieShape's zones still match)
IVORY = (240, 236, 224)
IVORY_DARK = (214, 206, 188)
GOLD = (24, 21, 21)
GOLD_LIGHT = (62, 56, 54)
GOLD_DARK = (6, 5, 5)
SOCKET = (58, 8, 10)
SOCKET_DARK = (22, 2, 4)
BLOOD = (150, 8, 14)
BLOOD_LIGHT = (196, 24, 30)

# DieShape: BEVEL .16, PIP_SPREAD .56, PIP_RADIUS .17 (of the half-size), SOCKET_RING .3
BEVEL, PIP_SPREAD, PIP_RADIUS, SOCKET_RING = .16, .56, .17, .3

PIPS = {
    1: [(0, 0)],
    2: [(-1, -1), (1, 1)],
    3: [(-1, -1), (0, 0), (1, 1)],
    4: [(-1, -1), (1, -1), (-1, 1), (1, 1)],
    5: [(-1, -1), (1, -1), (0, 0), (-1, 1), (1, 1)],
    6: [(-1, -1), (-1, 0), (-1, 1), (1, -1), (1, 0), (1, 1)],
}
FACES = {'up': 1, 'down': 6, 'north': 2, 'south': 5, 'west': 3, 'east': 4}


def clamp(c):
    return tuple(max(0, min(255, int(round(v)))) for v in c)


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(len(a)))


def paint():
    rnd = random.Random(1966)
    img = Image.new('RGBA', (TEX, TEX), (0, 0, 0, 0))
    px = img.load()

    def zone(zx, zy, fn):
        for y in range(16):
            for x in range(16):
                c = fn(x, y)
                px[zx + x, zy + y] = clamp(c[:3]) + ((255,) if len(c) == 3 else (int(c[3]),))

    def ivory(x, y):
        # old bone: warm, a faint grain running one way and a few darker flecks
        grain = math.sin(y * 1.7 + math.sin(x * .6) * 1.3) * 5
        c = mix(IVORY, IVORY_DARK, .18 + rnd.uniform(0, .12))
        c = tuple(v + grain for v in c)
        if rnd.random() < .04:
            c = mix(c, IVORY_DARK, .6)
        return c

    def gold(x, y):
        shine = .5 + .5 * math.sin((x + y) * .55)
        c = mix(GOLD, GOLD_LIGHT, shine * .55)
        if rnd.random() < .08:
            c = mix(c, GOLD_DARK, .5)
        return c

    def socket(x, y):
        d = math.hypot(x - 7.5, y - 7.5) / 7.5
        return mix(SOCKET_DARK, SOCKET, min(1, d * 1.2)) if d < 1 else SOCKET

    def pip(x, y):
        # near white, brightest in the middle, so the tint (pip colour) shows strongly and the centre glows
        d = math.hypot(x - 7.5, y - 7.5) / 7.5
        v = 255 - 40 * min(1, d) ** 2
        return (v, v, v)

    def face(x, y):
        # the item model's face: bone white with a black rim two texels wide (luka: black edges) and a soft grey line
        if x in (0, 1, 14, 15) or y in (0, 1, 14, 15):
            return gold(x, y)
        if x in (2, 13) or y in (2, 13):
            return mix(ivory(x, y), GOLD_DARK, .25)
        return ivory(x, y)

    zone(0, 0, ivory)
    zone(16, 0, gold)
    zone(32, 0, socket)
    zone(48, 0, pip)
    zone(0, 16, face)
    return img


def flat_icon():
    """A 16 x 16 die seen corner-on, its own colours (no tint): particles and anywhere a flat picture is wanted."""
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    top = [(8, 1), (15, 4.5), (8, 8), (1, 4.5)]
    left = [(1, 4.5), (8, 8), (8, 15), (1, 11.5)]
    right = [(8, 8), (15, 4.5), (15, 11.5), (8, 15)]

    def inside(poly, x, y):
        n, c = len(poly), False
        for i in range(n):
            (x1, y1), (x2, y2) = poly[i], poly[(i + 1) % n]
            if (y1 > y) != (y2 > y) and x < (x2 - x1) * (y - y1) / (y2 - y1) + x1:
                c = not c
        return c
    for y in range(16):
        for x in range(16):
            cx, cy = x + .5, y + .5
            for poly, shade in ((top, 1.0), (left, .78), (right, .62)):
                if inside(poly, cx, cy):
                    px[x, y] = clamp(tuple(v * shade for v in IVORY)) + (255,)
    for x, y in ((0, 4), (15, 4), (0, 11), (15, 11), (7, 0), (8, 0), (7, 15), (8, 15), (7, 8), (8, 8)):
        if 0 <= x < 16 and 0 <= y < 16:
            px[x, y] = GOLD_DARK + (255,)
    # pips: one on top (the 1), two on the left, three on the right
    for x, y in ((8, 4),):
        px[x, y] = BLOOD_LIGHT + (255,)
        px[x - 1, y] = BLOOD_LIGHT + (255,)
    for x, y in ((3, 7), (6, 12)):
        px[x, y] = BLOOD + (255,)
    for x, y in ((10, 12), (12, 10), (14, 8)):
        px[x, y] = BLOOD + (255,)
    return img


def uv(zone_x, zone_y, u0=0, v0=0, u1=16, v1=16):
    """A uv in model units (0..16 over the whole 64 px texture) of part of a 16 px zone."""
    s = 16 / TEX
    return [round((zone_x + u0) * s, 4), round((zone_y + v0) * s, 4), round((zone_x + u1) * s, 4), round((zone_y + v1) * s, 4)]


def element(frm, to, faces, light=0, shade=True):
    e = {'from': [round(v, 4) for v in frm], 'to': [round(v, 4) for v in to], 'faces': faces}
    if light:
        e['light_emission'] = light
    if not shade:
        e['shade'] = False
    return e


def model():
    lo, hi = 4.0, 12.0
    half = (hi - lo) / 2
    centre = (lo + hi) / 2
    elements = [element((lo, lo, lo), (hi, hi, hi),
                        {f: {'uv': uv(0, 16), 'texture': '#all', 'tintindex': 0} for f in FACES})]
    flat = half * (1 - BEVEL)
    spread = flat * PIP_SPREAD
    r = half * PIP_RADIUS
    # each pip: a dark gold socket just proud of the face and the glowing pip proud of that, both small squares (a
    # square reads as a pip at icon size); only the face looking out is drawn
    axes = {  # face: (axis index, outward sign, (u axis, v axis))
        'up': (1, 1, (0, 2)), 'down': (1, -1, (0, 2)),
        'north': (2, -1, (0, 1)), 'south': (2, 1, (0, 1)),
        'west': (0, -1, (2, 1)), 'east': (0, 1, (2, 1)),
    }
    for face, value in FACES.items():
        k, s, (u, v) = axes[face]
        for pu, pv in PIPS[value]:
            for lift, radius, zone_x, tint, light in ((.05, r * (1 + SOCKET_RING), 32, None, 0),
                                                      (.1, r * .95, 48, 1, 15)):
                frm, to = [0.0] * 3, [0.0] * 3
                frm[u], to[u] = centre + pu * spread - radius, centre + pu * spread + radius
                frm[v], to[v] = centre + pv * spread - radius, centre + pv * spread + radius
                base = hi if s > 0 else lo
                frm[k], to[k] = (base, base + lift) if s > 0 else (base - lift, base)
                f = {'uv': uv(zone_x, 0, 3, 3, 13, 13), 'texture': '#all'}
                if tint is not None:
                    f['tintindex'] = tint
                elements.append(element(frm, to, {face: f}, light=light, shade=light == 0))
    return {
        'credit': 'Generated by tools/model_gen/wheel_of_fortune/die.py',
        'textures': {'all': NS + 'item/' + NAME + '_model', 'particle': NS + 'item/' + NAME},
        'elements': elements,
        'display': {
            'gui': {'rotation': [28, 38, 0], 'translation': [0, 0, 0], 'scale': [1.05, 1.05, 1.05]},
            'ground': {'translation': [0, 2, 0], 'scale': [.4, .4, .4]},
            'fixed': {'rotation': [0, 180, 0], 'scale': [.85, .85, .85]},
            'thirdperson_righthand': {'rotation': [15, 40, 0], 'translation': [0, 2.5, 1], 'scale': [.4, .4, .4]},
            'thirdperson_lefthand': {'rotation': [15, 40, 0], 'translation': [0, 2.5, 1], 'scale': [.4, .4, .4]},
            'firstperson_righthand': {'rotation': [10, 40, 0], 'translation': [1, 3, 0], 'scale': [.45, .45, .45]},
            'firstperson_lefthand': {'rotation': [10, 40, 0], 'translation': [1, 3, 0], 'scale': [.45, .45, .45]},
            'head': {'translation': [0, 13, 0], 'scale': [.7, .7, .7]},
        },
    }


def items_json():
    tint = lambda index, default: {'type': 'minecraft:custom_model_data', 'index': index, 'default': default}
    return {'model': {'type': 'minecraft:model', 'model': NS + 'item/' + NAME,
                      # WheelOfFortuneLook.IVORY and PIP_PLAIN when the die was never painted
                      'tints': [tint(0, 0xFFFFFF), tint(1, 0x8A0A0A)]}}


def main():
    (ASSETS / 'textures/item').mkdir(parents=True, exist_ok=True)
    paint().save(ASSETS / 'textures/item' / (NAME + '_model.png'))
    flat_icon().save(ASSETS / 'textures/item' / (NAME + '.png'))
    (ASSETS / 'models/item' / (NAME + '.json')).write_text(json.dumps(model(), indent=2) + '\n')
    (ASSETS / 'items' / (NAME + '.json')).write_text(json.dumps(items_json(), indent=2) + '\n')
    print('wrote', NAME + '_model.png,', NAME + '.png,', 'models/item/' + NAME + '.json,', 'items/' + NAME + '.json')


if __name__ == '__main__':
    main()
