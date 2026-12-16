"""3-D item model of The Key With No Door (the Door Pathway uniqueness, the Key Of Stars class in code):

  A key of black iron and starlight, standing upright like the Justiciar's sword so it is held like one:
  the bow at the bottom   an eight-pointed star (two squares, one turned 45 degrees) of black iron edged in silver, with
                          a round boss on each face and, through the middle, an open keyhole full of night sky and
                          stars (it glows). Four starlight motes float round it.
  the collar              two silver rings with a band of starlight between them.
  the shaft               black iron, square, set with silver star studs that climb it.
  the bit at the top      a tiny door frame of pale gold standing out to the side of the shaft: two posts, a lintel, a
                          threshold, and a door leaf swung half open, with starlight shining through the gap.
                          Two little teeth under it (it is still a key).

Run from any directory: python tools/model_gen/door/models.py   (Pillow required)
Writes models/item/door_uniqueness.json, its texture textures/item/door_uniqueness_model.png, the flat picture
textures/item/door_uniqueness.png (particles) and the key's gui pictures textures/gui/door/ (key: the HUD and the
list, open_a_door, spirit_world, seen: the rows of its list).

Model space is Minecraft's: pixels, +Y up, every coordinate inside -16..32. The key stands on y = 0 centred on
x = z = 8, its faces looking north and south. It is the same 3-D model in the hand and in the inventory; its display
transforms are the Justiciar sword's (the vanilla handheld ones turned -45 degrees about Z).
"""
import json
import math
import random
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[3]
ASSETS = ROOT / 'src/main/resources/assets/circle_of_inevitability'
NS = 'circle_of_inevitability:'
NAME = 'door_uniqueness'

ZONES = ['iron', 'iron_edge', 'silver', 'star_face',
         'keyhole', 'starlight', 'frame', 'leaf',
         'gap', 'mote', 'collar', 'studs',
         'boss', 'night', 'teeth', 'rim']
TEX = 64

IRON = (34, 36, 48)
IRON_LIGHT = (70, 76, 102)
SILVER = (196, 206, 226)
STARLIGHT = (169, 196, 255)     # DoorUniqueness.STARLIGHT_RGB 0xA9C4FF
NIGHT = (18, 20, 52)            # a little bluer than DoorUniqueness.NIGHT_RGB
GOLD = (232, 214, 150)


def clamp(c):
    return tuple(max(0, min(255, int(round(v)))) for v in c)


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(len(a)))


def zone_uv(name):
    i = ZONES.index(name)
    u, v = (i % 4) * 4, (i // 4) * 4
    return [u, v, u + 4, v + 4]


def stars(rnd, x, y, base, density=.08):
    """A night sky pixel: deep blue, now and then a star (white or starlight blue)."""
    r = rnd.random()
    if r < density * .35:
        return (255, 255, 255)
    if r < density:
        return mix(STARLIGHT, (255, 255, 255), rnd.random() * .5)
    return tuple(v + rnd.uniform(-4, 4) for v in mix(base, (40, 30, 90), (x * 7 + y * 3) % 11 / 30))


def paint():
    rnd = random.Random(1924)
    img = Image.new('RGBA', (TEX, TEX), (0, 0, 0, 0))
    px = img.load()

    def fill(name, fn):
        u0, v0, _, _ = zone_uv(name)
        x0, y0 = u0 * TEX // 16, v0 * TEX // 16
        for y in range(16):
            for x in range(16):
                c = fn(x, y)
                px[x0 + x, y0 + y] = clamp(c[:3]) + ((255,) if len(c) == 3 else (int(c[3]),))

    def noise(a):
        return rnd.uniform(-a, a)

    # Black iron with a faint blue sheen, worn a little brighter at the edges.
    def iron(x, y):
        edge = min(x, y, 15 - x, 15 - y)
        base = mix(IRON_LIGHT, IRON, min(1, edge / 3))
        if rnd.random() < .015:
            base = mix(base, STARLIGHT, .2)             # a fleck of starlight in the metal
        return tuple(v + noise(4) for v in base)
    fill('iron', iron)
    fill('iron_edge', lambda x, y: tuple(v + noise(4) for v in mix(SILVER, IRON_LIGHT, abs(y - 7.5) / 9)))
    fill('silver', lambda x, y: tuple(v + noise(5) for v in mix((236, 242, 255), (150, 160, 186), ((x + y) % 8) / 9)))
    fill('rim', lambda x, y: tuple(v + noise(4) for v in mix(SILVER, (120, 130, 160), (y % 4) / 5)))

    # The star's faces: iron with a silver line round its edge and fine engraved rays from the middle.
    def star_face(x, y):
        if x in (0, 15) or y in (0, 15):
            return SILVER
        a = math.atan2(y - 7.5, x - 7.5)
        if abs(math.sin(a * 4)) < .08 and 3 < math.hypot(x - 7.5, y - 7.5) < 7:
            return mix(IRON_LIGHT, SILVER, .5)
        return iron(x, y)
    fill('star_face', star_face)

    # The keyhole: a silver ring round the hole, and the hole itself is night sky with stars (the old keyhole shape:
    # a round top and a tapering foot).
    def keyhole(x, y):
        cx, top = 7.5, 5.5
        in_round = math.hypot(x - cx, y - top) < 3.4
        in_foot = 6 <= y <= 13 and abs(x - cx) < 1.2 + (y - 6) * .25
        if in_round or in_foot:
            return stars(rnd, x, y, NIGHT, .12)
        ring = math.hypot(x - cx, y - top) < 4.6 or (5 <= y <= 14 and abs(x - cx) < 2.4 + (y - 6) * .25)
        return mix(SILVER, (255, 255, 255), .2) if ring else iron(x, y)
    fill('keyhole', keyhole)
    fill('night', lambda x, y: stars(rnd, x, y, NIGHT, .1))
    fill('gap', lambda x, y: mix((255, 255, 255), STARLIGHT, abs(x - 7.5) / 8 + noise(.08)))

    # Starlight: white at the heart, blue at the rim (bands, motes).
    fill('starlight', lambda x, y: mix((255, 255, 255), STARLIGHT, math.hypot(x - 7.5, y - 7.5) / 9))

    def mote(x, y):
        d = abs(x - 7.5) + abs(y - 7.5)                  # a four-pointed sparkle
        return mix((255, 255, 255), STARLIGHT, d / 9) + (255 if d < 9 else 120,)
    fill('mote', mote)

    # The door: a pale gold frame with a groove, a leaf of dark wood with starlit panels and a tiny knob.
    fill('frame', lambda x, y: tuple(v + noise(5) for v in (mix(GOLD, (160, 140, 90), .5) if x in (5, 10) else GOLD)))

    def leaf(x, y):
        if x in (0, 15) or y in (0, 15):
            return mix(GOLD, (120, 100, 60), .3)
        if (2 <= x <= 13) and (2 <= y <= 6 or 9 <= y <= 13) and x not in (7, 8):
            return stars(rnd, x, y, (30, 34, 80), .06)  # its panels show the night
        if x == 12 and y == 8:
            return GOLD
        return tuple(v + noise(4) for v in (58, 40, 30))
    fill('leaf', leaf)

    fill('collar', lambda x, y: (SILVER if y in (0, 1, 14, 15) else mix(STARLIGHT, (255, 255, 255), .3 + noise(.1))))

    # The shaft: iron with small silver four-pointed stars climbing it.
    def studs(x, y):
        for sx, sy in ((4, 3), (11, 9), (6, 13)):
            if abs(x - sx) + abs(y - sy) <= 1 or (x == sx and abs(y - sy) == 2) or (y == sy and abs(x - sx) == 2):
                return SILVER if abs(x - sx) + abs(y - sy) else (255, 255, 255)
        return iron(x, y)
    fill('studs', studs)

    def boss(x, y):
        d = math.hypot(x - 7.5, y - 7.5)
        return mix((255, 255, 255), SILVER, d / 8) if d < 7.5 else SILVER
    fill('boss', boss)
    fill('teeth', lambda x, y: tuple(v + noise(4) for v in mix(GOLD, (150, 130, 80), (x % 4) / 4)))
    return img


def cube(frm, to, zone, rot=None, faces=None, light=0, shade=True):
    faces = faces or {}
    el = {'from': [round(v, 3) for v in frm], 'to': [round(v, 3) for v in to], 'faces': {}}
    for face in ('north', 'east', 'south', 'west', 'up', 'down'):
        el['faces'][face] = {'uv': zone_uv(faces.get(face, zone)), 'texture': '#all'}
    if rot:
        angle, axis, origin = rot
        el['rotation'] = {'angle': angle, 'axis': axis, 'origin': [round(v, 3) for v in origin]}
    if light:
        el['light_emission'] = light
    if not shade:
        el['shade'] = False
    return el


BOW_Y = 4.6                     # the star's centre
BOW_HALF = 3.1                  # half the side of each of its two squares (points reach about 4.4 out)
Z0, Z1 = 7.3, 8.7               # the key's thickness
SHAFT_Y0, SHAFT_Y1 = 9.6, 24.0
SHAFT = (7.35, 8.65)


def key():
    els = []
    o = (8, BOW_Y, 8)
    # The bow: an eight-pointed star of two squares, the keyhole through its middle.
    for angle in (0, 45):
        els.append(cube((8 - BOW_HALF, BOW_Y - BOW_HALF, Z0), (8 + BOW_HALF, BOW_Y + BOW_HALF, Z1), 'star_face',
                        rot=(angle, 'z', o) if angle else None,
                        faces={'up': 'iron_edge', 'down': 'iron_edge', 'east': 'iron_edge', 'west': 'iron_edge'}))
    # The keyhole: proud of both faces, night sky in a silver ring; it glows.
    els.append(cube((8 - 2.2, BOW_Y - 2.2, Z0 - .2), (8 + 2.2, BOW_Y + 2.2, Z1 + .2), 'keyhole',
                    faces={'up': 'rim', 'down': 'rim', 'east': 'rim', 'west': 'rim'}, light=12))
    # Silver bosses on the tips of the four upright points, and the starlight motes floating out past the diagonal points.
    for dx, dy in ((0, 1), (0, -1), (1, 0), (-1, 0)):
        cx, cy = 8 + dx * (BOW_HALF + .55), BOW_Y + dy * (BOW_HALF + .55)
        els.append(cube((cx - .45, cy - .45, Z0 - .15), (cx + .45, cy + .45, Z1 + .15), 'boss', light=6))
    for dx, dy in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
        cx, cy = 8 + dx * 5.1, BOW_Y + dy * 5.1
        els.append(cube((cx - .4, cy - .4, 7.6), (cx + .4, cy + .4, 8.4), 'mote', rot=(45, 'z', (cx, cy, 8)),
                        light=15, shade=False))
    # The collar: two silver rings and a band of starlight between them.
    y = BOW_Y + BOW_HALF * math.sqrt(2) - .5
    els.append(cube((6.7, y, 6.7), (9.3, y + .6, 9.3), 'silver'))
    els.append(cube((6.95, y + .6, 6.95), (9.05, y + 1.5, 9.05), 'collar', light=10))
    els.append(cube((6.7, y + 1.5, 6.7), (9.3, y + 2.1, 9.3), 'silver'))
    # The shaft, with its studs, and a silver ring where the bit begins.
    els.append(cube((SHAFT[0], y + 2.1, SHAFT[0]), (SHAFT[1], SHAFT_Y1, SHAFT[1]), 'studs',
                    faces={'up': 'iron', 'down': 'iron'}))
    els.append(cube((7.1, 17.4, 7.1), (8.9, 17.9, 8.9), 'silver'))
    # The bit: a tiny door frame standing out to the east of the shaft's top.
    fx0, fx1, fy0, fy1 = 8.65, 12.6, 18.4, 23.6
    t = .55
    els.append(cube((fx0, fy0, 7.45), (fx0 + t, fy1, 8.55), 'frame'))                       # posts
    els.append(cube((fx1 - t, fy0, 7.45), (fx1, fy1, 8.55), 'frame'))
    els.append(cube((fx0, fy1 - t, 7.45), (fx1, fy1, 8.55), 'frame'))                       # lintel
    els.append(cube((fx0, fy0, 7.45), (fx1, fy0 + t, 8.55), 'frame'))                       # threshold
    els.append(cube((fx0 + t, fy0 + t, 7.85), (fx1 - t, fy1 - t, 8.15), 'gap', light=15, shade=False))   # the light
    # The leaf swung half open on its east hinge.
    els.append(cube((fx0 + t + .1, fy0 + t, 8.15), (fx1 - t, fy1 - t, 8.45), 'leaf',
                    rot=(-45, 'y', (fx1 - t, fy0, 8.3)), faces={'up': 'frame', 'down': 'frame', 'east': 'frame', 'west': 'frame'}))
    # Two little teeth under the frame.
    els.append(cube((9.6, 17.0, 7.6), (10.4, 18.4, 8.4), 'teeth'))
    els.append(cube((11.2, 17.5, 7.6), (12.0, 18.4, 8.4), 'teeth'))
    return els


def model():
    return {
        'credit': 'Generated by tools/model_gen/door/models.py',
        'textures': {'all': f'{NS}item/{NAME}_model', 'particle': f'{NS}item/{NAME}'},
        'elements': key(),
        'display': {
            'gui': {'rotation': [0, 0, -45], 'translation': [-0.2, -0.6, 0], 'scale': [0.55, 0.55, 0.55]},
            'ground': {'translation': [0, 0, 0], 'scale': [0.35, 0.35, 0.35]},
            'fixed': {'rotation': [0, 0, -45], 'translation': [-0.2, -0.6, 0], 'scale': [0.55, 0.55, 0.55]},
            'head': {'rotation': [0, 0, -45], 'translation': [0, 10, 0], 'scale': [0.6, 0.6, 0.6]},
            'thirdperson_righthand': {'rotation': [0, -90, 10], 'translation': [0, 3.5, 0.5], 'scale': [0.6, 0.6, 0.6]},
            'thirdperson_lefthand': {'rotation': [0, 90, -10], 'translation': [0, 3.5, 0.5], 'scale': [0.6, 0.6, 0.6]},
            'firstperson_righthand': {'rotation': [0, -90, -20], 'translation': [1.13, 3.0, 1.13], 'scale': [0.5, 0.5, 0.5]},
            'firstperson_lefthand': {'rotation': [0, 90, 20], 'translation': [1.13, 3.0, 1.13], 'scale': [0.5, 0.5, 0.5]},
        },
    }


# ---------- flat pictures: the particle texture, the HUD key and the rows of the key's list

def canvas(size):
    return Image.new('RGBA', (size, size), (0, 0, 0, 0))


def put(px, size, x, y, c):
    if 0 <= x < size and 0 <= y < size:
        px[x, y] = c


def draw_key(size):
    """The key corner to corner, the star bow at the bottom left, the door bit at the top right."""
    img = canvas(size)
    px = img.load()
    s = size / 16
    # The shaft along the diagonal.
    for i in range(int(5 * s), int(14 * s)):
        for w in range(max(1, int(s))):
            put(px, size, i + w, size - 1 - i, IRON_LIGHT + (255,))
            put(px, size, i, size - 1 - i - w, IRON + (255,))
    # The bow: an eight-pointed star round a night-sky hole.
    cx, cy, r = 3.6 * s, size - 3.6 * s, 3.3 * s
    for y in range(size):
        for x in range(size):
            dx, dy = x + .5 - cx, y + .5 - cy
            d = math.hypot(dx, dy)
            a = math.atan2(dy, dx)
            edge = r * (.72 + .28 * abs(math.cos(a * 4)) ** 3)
            if d < r * .38:
                px[x, y] = (STARLIGHT if (x + y) % 3 == 0 else NIGHT) + (255,)
            elif d < edge:
                px[x, y] = (SILVER if d > edge - s * .9 else IRON) + (255,)
    # The door at the top right: a gold frame, light inside.
    x0, y0 = int(11 * s), int(1 * s)
    for y in range(y0, y0 + int(4 * s)):
        for x in range(x0, x0 + int(3.6 * s)):
            border = x in (x0, x0 + int(3.6 * s) - 1) or y in (y0, y0 + int(4 * s) - 1)
            px[x, y] = (GOLD if border else (255, 255, 255) if x < x0 + 2 * s else STARLIGHT) + (255,)
    return img


def draw_door(size, open_wide):
    """Open a Door: a starlight door in its frame; Spirit World uses the same frame filled with grey mist."""
    img = canvas(size)
    px = img.load()
    s = size / 16
    for y in range(int(1 * s), int(15 * s)):
        for x in range(int(3 * s), int(13 * s)):
            border = x < 4 * s or x >= 12 * s or y < 2 * s or y >= 14.5 * s
            if border:
                px[x, y] = GOLD + (255,)
            elif open_wide:
                t = abs(x / s - 8) / 4
                px[x, y] = clamp(mix((255, 255, 255), STARLIGHT, t)) + (255,)
            else:
                g = 150 + int(60 * math.sin((x + y * 1.7) / (1.3 * s)))
                px[x, y] = (g, g, min(255, g + 30), 200)
    if open_wide:                                    # the leaf swung back against the frame, dark
        for y in range(int(2 * s), int(14.5 * s)):
            for x in range(int(4 * s), int(6 * s)):
                px[x, y] = (58, 40, 30, 255)
    else:                                            # a figure stepping through, faint
        for y in range(int(5 * s), int(13 * s)):
            for x in range(int(7 * s), int(9 * s)):
                px[x, y] = (230, 236, 255, 150)
        for y in range(int(3.5 * s), int(5 * s)):
            for x in range(int(7.25 * s), int(8.75 * s)):
                px[x, y] = (230, 236, 255, 150)
    return img


def draw_seen(size):
    """A seen ability: an eye made of a keyhole, starlight in its pupil."""
    img = canvas(size)
    px = img.load()
    s = size / 16
    for y in range(size):
        for x in range(size):
            fx, fy = x / s - 8, y / s - 8
            lid = 1 - (fx / 7) ** 2
            if lid > 0 and abs(fy) < 4.5 * lid:
                d = math.hypot(fx, fy + .6)
                foot = 0 <= fy <= 3.5 and abs(fx) < .8 + fy * .3
                if d < 2.2 or foot:
                    px[x, y] = (NIGHT if (x * 3 + y) % 5 else STARLIGHT) + (255,)
                elif abs(fy) > 4.5 * lid - 1.1 * s / s:
                    px[x, y] = SILVER + (255,)
                else:
                    px[x, y] = (236, 240, 255, 255)
    return img


def check(m):
    for el in m['elements']:
        for v in el['from'] + el['to']:
            assert -16 <= v <= 32, (el, v)
        if 'rotation' in el:
            assert el['rotation']['angle'] in (-45, -22.5, 0, 22.5, 45), el


def main():
    paint().save(ASSETS / f'textures/item/{NAME}_model.png')
    draw_key(32).save(ASSETS / f'textures/item/{NAME}.png')
    gui = ASSETS / 'textures/gui/door'
    gui.mkdir(parents=True, exist_ok=True)
    draw_key(16).save(gui / 'key.png')
    draw_door(32, True).save(gui / 'open_a_door.png')
    draw_door(32, False).save(gui / 'spirit_world.png')
    draw_seen(32).save(gui / 'seen.png')
    m = model()
    check(m)
    out = ASSETS / f'models/item/{NAME}.json'
    out.write_text(json.dumps(m, indent=2) + '\n', encoding='utf-8')
    print(out.relative_to(ROOT), len(m['elements']), 'elements')


if __name__ == '__main__':
    main()
