"""The Door unsealed (door-unsealed/CONTRACT.md): the art of its two new forms.

The unsealed key   the sealed key's own shape (door/models.py key()), woken: starlight runs in cracks through the black
                   iron, the keyhole and the collar burn brighter, eight motes circle the star bow instead of four, the
                   door at the bit stands wide open and pours light, and three more motes climb the shaft.

The Leggings of the Threshold   the key opened round your legs, built for defence:
  the trousers     night sky cloth, deep indigo with stars, a seam of starlight down each outer side
  the belt         black iron with silver studs, its buckle an eight-pointed silver star round a keyhole full of night
  the tassets      two iron plates hanging over the front of the thighs, edged in silver
  the thighs       on the outer side of each thigh, a small door frame of pale gold with starlight in the gap
  the knees        round black-iron knee plates, each with a silver star stud
  the hem          a silver band where the leggings end above the boots
  the key          the little key itself hangs from the belt at the right hip, on a short silver ring

Run from any directory: python tools/model_gen/door_unsealed/leggings.py   (Pillow required)
Writes
  models/item/door_uniqueness_unsealed.json + textures/item/door_uniqueness_unsealed_model.png   the unsealed key
  door_unsealed/leggings.worn.json        the worn leggings, in body/leg-model pixels, read by WornJsonModel
  models/item/door_uniqueness_leggings.json   the leggings as a 3-D item (the PANTS form in the inventory)
  textures/item/door_leggings.png and textures/entity/equipment/humanoid_leggings/door_leggings.png   their atlas
  equipment/door_leggings.json            the equipment asset (DoorUnsealed.LEGGINGS_ASSET)
  items/door_uniqueness.json              the key's item model: flag 1 leggings, flag 0 the unsealed key, else sealed
  textures/gui/door/unsealed_key.png, leggings.png   the form rows of the key's list
  textures/gui/door/ambush_door.png, swap_places.png, seal_away.png   the rows of Ambush Door, Swap Places and Seal Away (DoorUnsealed)
  and a preview picture: /mnt/project-files/door-unsealed/leggings_preview.png when that folder exists, else next to
  this script.
"""
import json
import math
import random
import sys
from pathlib import Path

from PIL import Image, ImageDraw

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent / 'door'))
import models as door  # noqa: E402  (the sealed key: its geometry, its palette, its texture)

ROOT = Path(__file__).resolve().parents[3]
ASSETS = ROOT / 'src/main/resources/assets/circle_of_inevitability'
NS = 'circle_of_inevitability:'
KEY = 'door_uniqueness'
LEGGINGS = 'door_leggings'

IRON, IRON_LIGHT, SILVER, STARLIGHT, NIGHT, GOLD = door.IRON, door.IRON_LIGHT, door.SILVER, door.STARLIGHT, door.NIGHT, door.GOLD
clamp, mix = door.clamp, door.mix


# =====================================================================================
# The unsealed key
# =====================================================================================

def unsealed_texture():
    """The sealed key's texture, woken: cracks of starlight through the iron, a brighter keyhole and collar."""
    img = door.paint()
    px = img.load()
    rnd = random.Random(77)
    size = door.TEX

    def zone_box(name):
        u0, v0, _, _ = door.zone_uv(name)
        return u0 * size // 16, v0 * size // 16

    # Cracks: short random walks of starlight over the iron zones.
    for name in ('iron', 'studs', 'star_face', 'iron_edge'):
        x0, y0 = zone_box(name)
        for _ in range(3):
            x, y = rnd.randrange(16), rnd.randrange(16)
            for step in range(14):
                if 0 <= x < 16 and 0 <= y < 16:
                    t = step / 14
                    px[x0 + x, y0 + y] = clamp(mix((255, 255, 255), STARLIGHT, t)) + (255,)
                x += rnd.choice((-1, 0, 1))
                y += rnd.choice((0, 1, 1))
    # Keyhole, collar and gap a step brighter.
    for name, amount in (('keyhole', .25), ('collar', .35), ('gap', .2), ('night', .15)):
        x0, y0 = zone_box(name)
        for y in range(16):
            for x in range(16):
                r, g, b, a = px[x0 + x, y0 + y]
                px[x0 + x, y0 + y] = clamp(mix((r, g, b), (255, 255, 255), amount)) + (a,)
    return img


def unsealed_key():
    els = door.key()
    # The door at the bit swings wide open: the leaf is the last-but-two element in door.key().
    for el in els:
        rot = el.get('rotation')
        if rot and rot['axis'] == 'y' and rot['angle'] == -45:
            rot['angle'] = -22.5                        # a model rotation must be a multiple of 22.5; with the
            el['from'][2] -= .6                         # leaf drawn back and out it reads as wide open
            el['to'][2] -= .6
        if el['faces']['north']['uv'] == door.zone_uv('keyhole'):
            el['light_emission'] = 15
        if el['faces']['north']['uv'] == door.zone_uv('collar'):
            el['light_emission'] = 15
    # Eight motes round the bow (the sealed key has four, on the diagonals) and three up the shaft.
    for i in range(8):
        a = math.pi * 2 * i / 8 + math.pi / 8
        cx, cy = 8 + math.cos(a) * 6.1, door.BOW_Y + math.sin(a) * 6.1
        if not (-16 < cx < 32 and -16 < cy < 32):
            continue
        els.append(door.cube((cx - .35, cy - .35, 7.65), (cx + .35, cy + .35, 8.35), 'mote',
                             rot=(45, 'z', (cx, cy, 8)), light=15, shade=False))
    for cy, dx in ((13.5, -1.4), (16.2, 1.5), (20.5, -1.3)):
        cx = 8 + dx
        els.append(door.cube((cx - .3, cy - .3, 7.7), (cx + .3, cy + .3, 8.3), 'mote',
                             rot=(45, 'z', (cx, cy, 8)), light=15, shade=False))
    # A thread of starlight through the open door, out past the frame.
    els.append(door.cube((12.6, 18.9, 7.9), (14.4, 23.1, 8.1), 'gap', light=15, shade=False))
    return els


def unsealed_key_model():
    m = door.model()
    m['credit'] = 'Generated by tools/model_gen/door_unsealed/leggings.py'
    m['textures'] = {'all': f'{NS}item/{KEY}_unsealed_model', 'particle': f'{NS}item/{KEY}'}
    m['elements'] = unsealed_key()
    return m


# =====================================================================================
# The Leggings of the Threshold
# =====================================================================================

W, H = 128, 64
REGIONS = {'cloth': (0, 0), 'iron': (32, 0), 'silver': (64, 0), 'gold': (96, 0),
           'gap': (0, 16), 'keyhole': (32, 16), 'belt': (64, 16), 'mote': (96, 16),
           'seam': (0, 32), 'knee': (32, 32), 'tasset': (64, 32), 'leaf': (96, 32)}


def leg(side):
    """One leg's cubes, (origin, size, region) in leg pixels (y down from the hip, the knee near 6).
    side -1 = right leg (its outer face at -x), +1 = left leg (mirrored)."""
    b = []

    def add(o, sz, r):
        x, y, z = o
        sx, sy, sz_ = sz
        if side > 0:
            x = -(x + sx)
        b.append(([round(x, 3), round(y, 3), round(z, 3)], [round(sx, 3), round(sy, 3), round(sz_, 3)], r))

    add((-2.35, -.1, -2.35), (4.7, 9.9, 4.7), 'cloth')                 # the trouser leg, hip to above the boot
    add((-2.45, 9.2, -2.45), (4.9, .6, 4.9), 'silver')                 # the hem
    add((-2.5, 1.2, -.35), (.2, 7.6, .7), 'seam')                      # the starlight seam down the outer side
    # the knee plate and its star stud
    add((-2.1, 4.9, -2.75), (4.2, 2.4, .45), 'knee')
    add((-.35, 5.75, -2.95), (.7, .7, .25), 'silver')
    add((-.15, 5.35, -2.95), (.3, 1.5, .22), 'silver')
    add((-.75, 5.95, -2.95), (1.5, .3, .22), 'silver')
    # the tasset hanging over the front of the thigh
    add((-2.2, -.4, -2.7), (4.4, 3.3, .35), 'tasset')
    add((-2.2, 2.75, -2.75), (4.4, .25, .4), 'silver')
    # a door frame on the outer thigh: two posts, a lintel, a threshold, the light in the gap and the leaf half open
    ox = -2.55
    add((ox, .9, -1.55), (.25, 3.8, .35), 'gold')
    add((ox, .9, 1.2), (.25, 3.8, .35), 'gold')
    add((ox, .9, -1.55), (.25, .35, 3.1), 'gold')
    add((ox, 4.35, -1.55), (.25, .35, 3.1), 'gold')
    add((ox + .05, 1.25, -1.2), (.15, 3.1, 1.4), 'gap')
    add((ox - .2, 1.25, .2), (.25, 3.1, 1.0), 'leaf')
    return b


def body():
    """The belt round the waist (body pixels: y down from the neck, the waist at 12), the buckle and the hanging key."""
    b = []

    def add(o, sz, r):
        b.append(([round(v, 3) for v in o], [round(v, 3) for v in sz], r))

    add((-4.55, 10.3, -2.55), (9.1, 2.0, 5.1), 'belt')
    add((-4.6, 10.2, -2.6), (9.2, .3, 5.2), 'silver')
    # the buckle: an eight-pointed star (a plus and a smaller cross) round a keyhole of night
    add((-1.4, 10.0, -2.85), (2.8, 2.4, .3), 'silver')
    add((-.7, 9.4, -2.9), (1.4, 3.6, .3), 'silver')
    add((-2.0, 10.5, -2.9), (4.0, 1.4, .3), 'silver')
    add((-.55, 10.4, -3.05), (1.1, 1.6, .2), 'keyhole')
    # the little key at the right hip: a silver ring on the belt, an iron shaft, its gold bit
    add((-4.95, 11.4, -.4), (.35, .8, .8), 'silver')
    add((-4.95, 12.2, -.15), (.3, 2.6, .3), 'iron')
    add((-4.95, 14.0, .15), (.3, .7, .7), 'gold')
    add((-5.05, 12.5, -.55), (.25, .25, .25), 'mote')
    return b


def parts():
    return {'body': body(), 'right_leg': leg(-1), 'left_leg': leg(1)}


def paint_region(region, x, y, rnd):
    if region == 'cloth':
        # night sky: deep indigo, darker toward the hem, with small stars
        t = y / 15
        base = mix((34, 32, 86), (12, 12, 36), t)
        r = rnd.random()
        if r < .025:
            return (255, 255, 255, 255)
        if r < .06:
            return clamp(mix(STARLIGHT, (255, 255, 255), rnd.random() * .5)) + (255,)
        if x % 8 == 4:
            base = mix(base, (60, 64, 130), .35)                       # faint panel seams
        return clamp(tuple(v + rnd.uniform(-3, 3) for v in base)) + (255,)
    if region == 'seam':
        return clamp(mix((255, 255, 255), STARLIGHT, .3 + .4 * abs(math.sin(y * .7)))) + (255,)
    if region in ('iron', 'knee', 'tasset'):
        edge = min(x, y, 31 - x, 15 - y)
        if region == 'tasset' and (y >= 13 or x in (0, 31)):
            return clamp(SILVER) + (255,)
        if region == 'knee' and edge == 0:
            return clamp(SILVER) + (255,)
        base = mix(IRON_LIGHT, IRON, min(1, edge / 3))
        if rnd.random() < .03:
            base = mix(base, STARLIGHT, .45)                           # flecks of starlight in the metal
        return clamp(tuple(v + rnd.uniform(-4, 4) for v in base)) + (255,)
    if region == 'silver':
        s = .85 + .2 * math.sin(x * .6) ** 2
        return clamp(tuple(v * s for v in (206, 214, 236))) + (255,)
    if region == 'gold':
        return clamp(tuple(v + rnd.uniform(-5, 5) for v in (mix(GOLD, (160, 140, 90), .5) if x % 5 == 0 else GOLD))) + (255,)
    if region == 'gap':
        return clamp(mix((255, 255, 255), STARLIGHT, abs(x - 15.5) / 16)) + (255,)
    if region == 'keyhole':
        return clamp(door.stars(rnd, x, y, NIGHT, .14)) + (255,)
    if region == 'belt':
        if y in (0, 15):
            return clamp(SILVER) + (255,)
        if x % 6 == 3 and y % 6 == 3:
            return (236, 242, 255, 255)                                 # silver studs
        return clamp(tuple(v + rnd.uniform(-3, 3) for v in (26, 26, 38))) + (255,)
    if region == 'mote':
        return clamp(mix((255, 255, 255), STARLIGHT, .3)) + (255,)
    if region == 'leaf':
        if x % 6 in (0, 5) or y in (0, 15):
            return clamp(mix(GOLD, (120, 100, 60), .3)) + (255,)
        return clamp(tuple(v + rnd.uniform(-4, 4) for v in (58, 40, 30))) + (255,)
    return 0, 0, 0, 0


def atlas():
    rnd = random.Random(1926)
    img = Image.new('RGBA', (W, H))
    for name, (ox, oy) in REGIONS.items():
        for y in range(16):
            for x in range(32):
                img.putpixel((ox + x, oy + y), paint_region(name, x, y, rnd))
    return img


def check_uv(cubes):
    """A cube's box UV must fit in its 32x16 region."""
    for part, list_ in cubes.items():
        for o, s, r in list_:
            sx, sy, sz = (math.ceil(v) for v in s)
            assert 2 * (sx + sz) <= 32 and sz + sy <= 16, (part, s, r)


# ---------- the leggings as one figure (body pixels: x across, y down from the neck, z front to back)

LEG_SHIFT = {'right_leg': (-1.9, 12, 0), 'left_leg': (1.9, 12, 0), 'body': (0, 0, 0)}


def figure(cubes):
    """Every cube in body pixels: [(origin, size, region)]."""
    out = []
    for part, list_ in cubes.items():
        dx, dy, dz = LEG_SHIFT[part]
        for (ox, oy, oz), s, r in list_:
            out.append(((ox + dx, oy + dy, oz + dz), s, r))
    return out


def leggings_item_model(cubes):
    k = 1.2

    def uv(region, s):
        x, y = REGIONS[region]
        sx, sy, sz = s
        u0, v0 = x + math.ceil(sz), y + math.ceil(sz)
        u1, v1 = min(x + 32, u0 + max(1, math.ceil(sx))), min(y + 16, v0 + max(1, math.ceil(sy)))
        return [round(u0 * 16 / W, 4), round(v0 * 16 / H, 4), round(u1 * 16 / W, 4), round(v1 * 16 / H, 4)]

    elements = []
    for (ox, oy, oz), s, region in figure(cubes):
        sx, sy, sz = s
        frm = [8 + k * ox, k * (22.6 - (oy + sy)), 8 + k * oz]
        to = [8 + k * (ox + sx), k * (22.6 - oy), 8 + k * (oz + sz)]
        faces = {f: {'texture': '#atlas', 'uv': uv(region, s)} for f in ('north', 'south', 'east', 'west', 'up', 'down')}
        el = {'from': [round(v, 3) for v in frm], 'to': [round(v, 3) for v in to], 'faces': faces}
        if region in ('gap', 'keyhole', 'seam', 'mote'):
            el['light_emission'] = 12
        elements.append(el)
    for e in elements:
        for i in range(3):
            assert -16 <= e['from'][i] <= 32 and -16 <= e['to'][i] <= 32, e
    return {
        'credit': 'Generated by tools/model_gen/door_unsealed/leggings.py',
        'textures': {'atlas': NS + 'item/' + LEGGINGS, 'particle': NS + 'item/' + LEGGINGS},
        'elements': elements,
        'display': {
            'gui': {'rotation': [20, -30, 0], 'translation': [0, 0.5, 0], 'scale': [0.7, 0.7, 0.7]},
            'ground': {'translation': [0, 2, 0], 'scale': [0.4, 0.4, 0.4]},
            'fixed': {'rotation': [0, 180, 0], 'scale': [0.75, 0.75, 0.75]},
            'head': {'translation': [0, -16, 0], 'scale': [0.8, 0.8, 0.8]},
            'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.4, 0.4, 0.4]},
            'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.4, 0.4, 0.4]},
            'firstperson_righthand': {'rotation': [0, -135, 0], 'translation': [2, 3, 1], 'scale': [0.28, 0.28, 0.28]},
            'firstperson_lefthand': {'rotation': [0, -135, 0], 'translation': [2, 3, 1], 'scale': [0.28, 0.28, 0.28]},
        },
    }


# ---------- flat pictures: the form rows' icons

def draw_leggings(size):
    img = Image.new('RGBA', (size, size))
    d = ImageDraw.Draw(img)
    s = size / 32
    cloth, dark = (40, 38, 100, 255), (20, 20, 52, 255)
    d.rectangle([7 * s, 3 * s, 25 * s - 1, 7 * s], fill=(30, 30, 44, 255), outline=SILVER + (255,))       # belt
    d.polygon([(7 * s, 8 * s), (15 * s, 8 * s), (14 * s, 29 * s), (8 * s, 29 * s)], fill=cloth, outline=dark)
    d.polygon([(17 * s, 8 * s), (25 * s, 8 * s), (24 * s, 29 * s), (18 * s, 29 * s)], fill=cloth, outline=dark)
    d.rectangle([8 * s, 27 * s, 14 * s, 29 * s], fill=SILVER + (255,))                                      # hems
    d.rectangle([18 * s, 27 * s, 24 * s, 29 * s], fill=SILVER + (255,))
    for cx in (11, 21):                                                                                     # knee stars
        d.rectangle([(cx - .5) * s, 17 * s, (cx + .5) * s, 21 * s], fill=SILVER + (255,))
        d.rectangle([(cx - 2) * s, 18.5 * s, (cx + 2) * s, 19.5 * s], fill=SILVER + (255,))
    d.rectangle([14 * s, 2 * s, 18 * s, 8 * s], fill=SILVER + (255,))                                       # buckle
    d.rectangle([15.2 * s, 3.5 * s, 16.8 * s, 6.5 * s], fill=NIGHT + (255,))
    d.rectangle([8 * s, 10 * s, 9 * s, 14 * s], fill=GOLD + (255,))                                         # a door
    d.rectangle([9 * s, 10 * s, 10.5 * s, 14 * s], fill=(255, 255, 255, 255))
    rnd = random.Random(5)
    for _ in range(int(10 * s)):
        x, y = rnd.randrange(int(8 * s), int(24 * s)), rnd.randrange(int(9 * s), int(26 * s))
        if img.getpixel((x, y)) == cloth:
            img.putpixel((x, y), (255, 255, 255, 255))
    return img


def draw_unsealed_key(size):
    img = door.draw_key(size)
    px = img.load()
    rnd = random.Random(9)
    for _ in range(size):                                         # a halo of starlight motes round it
        x, y = rnd.randrange(size), rnd.randrange(size)
        if px[x, y][3] == 0 and rnd.random() < .35:
            px[x, y] = clamp(mix((255, 255, 255), STARLIGHT, rnd.random())) + (255,)
    return img


def draw_ambush(size):
    """Ambush Door: a starlight door, and a dark figure stepping out of it at a red-eyed creature's back."""
    img = door.draw_door(size, True)
    d = ImageDraw.Draw(img)
    s = size / 32
    d.rectangle([17 * s, 9 * s, 21 * s, 26 * s], fill=(16, 18, 40, 255))           # you, stepping out
    d.ellipse([17 * s, 5 * s, 21 * s, 9 * s], fill=(16, 18, 40, 255))
    d.rectangle([24 * s, 11 * s, 30 * s, 27 * s], fill=(60, 64, 70, 255))           # its back
    d.rectangle([22 * s, 15 * s, 24 * s, 16 * s], fill=(255, 255, 255, 255))         # the blow
    return img


def draw_swap(size):
    """Swap Places: two small doors with arrows crossing between them."""
    img = Image.new('RGBA', (size, size))
    d = ImageDraw.Draw(img)
    s = size / 32
    for x0 in (2, 20):
        d.rectangle([x0 * s, 6 * s, (x0 + 10) * s, 28 * s], fill=GOLD + (255,))
        d.rectangle([(x0 + 2) * s, 8 * s, (x0 + 8) * s, 28 * s], fill=clamp(mix((255, 255, 255), STARLIGHT, .4)) + (255,))
    d.line([10 * s, 12 * s, 22 * s, 12 * s], fill=(255, 255, 255, 255), width=max(1, int(2 * s)))
    d.polygon([(22 * s, 9 * s), (26 * s, 12 * s), (22 * s, 15 * s)], fill=(255, 255, 255, 255))
    d.line([10 * s, 21 * s, 22 * s, 21 * s], fill=STARLIGHT + (255,), width=max(1, int(2 * s)))
    d.polygon([(10 * s, 18 * s), (6 * s, 21 * s), (10 * s, 24 * s)], fill=STARLIGHT + (255,))
    return img


def draw_seal(size):
    """Seal Away: a shut door of dark wood with a silver lock plate and a starlight keyhole."""
    img = Image.new('RGBA', (size, size))
    d = ImageDraw.Draw(img)
    s = size / 32
    d.rectangle([6 * s, 2 * s, 26 * s, 30 * s], fill=GOLD + (255,))
    d.rectangle([8 * s, 4 * s, 24 * s, 30 * s], fill=(58, 40, 30, 255))
    for y in (9, 22):
        d.rectangle([8 * s, y * s, 24 * s, (y + 1) * s], fill=(30, 30, 44, 255))      # iron bands
    d.rectangle([13 * s, 13 * s, 19 * s, 20 * s], fill=SILVER + (255,))
    d.ellipse([15 * s, 14 * s, 17 * s, 16 * s], fill=STARLIGHT + (255,))
    d.rectangle([15.5 * s, 16 * s, 16.5 * s, 19 * s], fill=STARLIGHT + (255,))
    return img


# ---------- a preview picture: the leggings on a grey figure, turned three-quarters

def preview(cubes, tex, out):
    S = 1100
    scale = 44
    img = Image.new('RGBA', (S, S), (24, 26, 40, 255))
    # a faint grey figure for scale: legs and lower body
    figure_cubes = [((-4, 6, -2), (8, 6, 4), None), ((-3.9, 12, -2), (3.8, 12, 4), None), ((.1, 12, -2), (3.8, 12, 4), None)]
    yaw, pitch = math.radians(-35), math.radians(-18)

    def project(p):
        x, y, z = p
        x1 = x * math.cos(yaw) - z * math.sin(yaw)
        z1 = x * math.sin(yaw) + z * math.cos(yaw)
        y1 = y * math.cos(pitch) - z1 * math.sin(pitch)
        z2 = y * math.sin(pitch) + z1 * math.cos(pitch)
        return S / 2 + x1 * scale, S * .5 + (y1 - 16) * scale, z2

    light = {'north': .95, 'south': .6, 'east': .7, 'west': .85, 'up': 1.0, 'down': .45}
    polys = []

    def faces(o, s):
        x0, y0, z0 = o
        x1, y1, z1 = x0 + s[0], y0 + s[1], z0 + s[2]
        return {
            'north': [(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)],
            'south': [(x1, y0, z1), (x0, y0, z1), (x0, y1, z1), (x1, y1, z1)],
            'west': [(x0, y0, z1), (x0, y0, z0), (x0, y1, z0), (x0, y1, z1)],
            'east': [(x1, y0, z0), (x1, y0, z1), (x1, y1, z1), (x1, y1, z0)],
            'up': [(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)],
            'down': [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)],
        }

    texpx = tex.load()
    for o, s, region in figure_cubes + figure(cubes):
        for name, quad in faces(o, s).items():
            pts = [project(p) for p in quad]
            # back faces away (screen winding)
            area = sum(pts[i][0] * pts[(i + 1) % 4][1] - pts[(i + 1) % 4][0] * pts[i][1] for i in range(4))
            if area >= 0:
                continue
            depth = sum(p[2] for p in pts) / 4
            polys.append((depth, quad, pts, region, light[name]))
    polys.sort(key=lambda p: (p[3] is not None, -p[0]))          # the grey figure first: it is inside
    draw = ImageDraw.Draw(img)
    for depth, quad, pts, region, shade in polys:
        if region is None:
            draw.polygon([(p[0], p[1]) for p in pts], fill=(88, 92, 104, 255), outline=(70, 72, 82, 255))
            continue
        ox, oy = REGIONS[region]
        glow = region in ('gap', 'keyhole', 'seam', 'mote')
        n = 24
        a, b, c, d = pts
        for i in range(n):
            for j in range(n):
                u0, u1, v0, v1 = i / n, (i + 1) / n, j / n, (j + 1) / n

                def at(u, v):
                    top = (a[0] + (b[0] - a[0]) * u, a[1] + (b[1] - a[1]) * u)
                    bot = (d[0] + (c[0] - d[0]) * u, d[1] + (c[1] - d[1]) * u)
                    return top[0] + (bot[0] - top[0]) * v, top[1] + (bot[1] - top[1]) * v
                col = texpx[ox + min(31, int((i + .5) / n * 32)), oy + min(15, int((j + .5) / n * 16))]
                k = 1.0 if glow else shade
                draw.polygon([at(u0, v0), at(u1, v0), at(u1, v1), at(u0, v1)],
                             fill=clamp(tuple(v * k for v in col[:3])) + (255,))
    img = img.resize((S // 2, S // 2), Image.LANCZOS)
    out.parent.mkdir(parents=True, exist_ok=True)
    img.save(out)
    return out


def main():
    # the unsealed key
    unsealed_texture().save(ASSETS / f'textures/item/{KEY}_unsealed_model.png')
    m = unsealed_key_model()
    door.check(m)
    (ASSETS / f'models/item/{KEY}_unsealed.json').write_text(json.dumps(m, indent=2) + '\n', encoding='utf-8')
    # the leggings
    cubes = parts()
    check_uv(cubes)
    tex = atlas()
    for path in (f'textures/item/{LEGGINGS}.png', f'textures/entity/equipment/humanoid_leggings/{LEGGINGS}.png'):
        (ASSETS / path).parent.mkdir(parents=True, exist_ok=True)
        tex.save(ASSETS / path, optimize=True)
    worn = {'credit': 'Generated by tools/model_gen/door_unsealed/leggings.py', 'texture_size': [W, H],
            'regions': {k: list(v) for k, v in REGIONS.items()},
            'parts': {part: [{'origin': o, 'size': s, 'region': r} for o, s, r in list_] for part, list_ in cubes.items()}}
    (ASSETS / 'door_unsealed').mkdir(exist_ok=True)
    (ASSETS / 'door_unsealed/leggings.worn.json').write_text(json.dumps(worn, indent=1) + '\n')
    (ASSETS / f'models/item/{KEY}_leggings.json').write_text(json.dumps(leggings_item_model(cubes), indent=1) + '\n')
    (ASSETS / f'equipment/{LEGGINGS}.json').write_text(json.dumps(
        {'layers': {'humanoid_leggings': [{'texture': NS + LEGGINGS}]}}, indent=2) + '\n')
    # the key's item model: the leggings (flag 1), the unsealed key (flag 0), else the sealed key
    item = {'model': {
        'type': 'minecraft:condition', 'property': 'minecraft:custom_model_data', 'index': 1,
        'on_true': {'type': 'minecraft:model', 'model': f'{NS}item/{KEY}_leggings'},
        'on_false': {
            'type': 'minecraft:condition', 'property': 'minecraft:custom_model_data', 'index': 0,
            'on_true': {'type': 'minecraft:model', 'model': f'{NS}item/{KEY}_unsealed'},
            'on_false': {'type': 'minecraft:model', 'model': f'{NS}item/{KEY}'}}}}
    (ASSETS / f'items/{KEY}.json').write_text(json.dumps(item, indent=2) + '\n')
    gui = ASSETS / 'textures/gui/door'
    draw_unsealed_key(16).save(gui / 'unsealed_key.png')
    draw_leggings(32).save(gui / 'leggings.png')
    draw_ambush(32).save(gui / 'ambush_door.png')
    draw_swap(32).save(gui / 'swap_places.png')
    draw_seal(32).save(gui / 'seal_away.png')
    shared = Path('/mnt/project-files/door-unsealed')
    out = preview(cubes, tex, (shared if shared.is_dir() else HERE) / 'leggings_preview.png')
    print(len(m['elements']), 'key elements;', sum(len(c) for c in cubes.values()), 'leggings cubes; preview', out)


if __name__ == '__main__':
    main()
