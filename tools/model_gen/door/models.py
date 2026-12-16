"""3-D item model of The Key With No Door (the Door Pathway uniqueness, the Key Of Stars class in code):

  A key of black iron, silver and starlight, standing upright like the Justiciar's sword so it is held like one.
  the bow at the bottom   an octagonal silver ring engraved with stars, an eight-pointed star of black iron inside it
                          whose points touch the ring, and in the star's heart a raised keyhole plate: a silver rim
                          round a keyhole cut through to the night sky (it glows). Starlight gems sit on the ring at
                          the left, right and bottom; four motes float on the diagonals.
  the collar              two faceted silver flanges round a burning band of starlight, then a narrow neck.
  the shaft               octagonal black iron (a box and the same box turned 45 degrees), a silver band with a
                          starlight stud on each face half way up, and a star finial at the very top.
  the bit                 a tiny door on the shaft's right: gold posts and lintel under a pointed pediment with a
                          keystone gem, a step of a threshold, and the leaf swung half open on its far hinge with
                          starlight pouring from the gap. Three stepped wards hang under it (it is still a key).

The unsealed key (tools/model_gen/door_unsealed/leggings.py) is this key woken: key(unsealed=True).

Run from any directory: python tools/model_gen/door/models.py   (Pillow required)
Writes models/item/door_uniqueness.json, its texture textures/item/door_uniqueness_model.png, the flat picture
textures/item/door_uniqueness.png (particles) and the key's gui pictures textures/gui/door/ (key: the HUD and the
list, open_a_door, spirit_world, seen: the rows of its list). tools/model_gen/door/preview.py draws the models.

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

# The texture is a grid of 8 x 8 zones of 16 x 16 pixels; every face shows one whole zone.
GRID = 8
ZPX = 16
TEX = GRID * ZPX
ZONES = ['iron', 'iron_edge', 'silver', 'silver_dark', 'star_face', 'keyhole', 'night', 'starlight',
         'gem', 'mote', 'collar', 'shaft', 'band', 'gold', 'gold_dark', 'frame',
         'leaf', 'leaf_edge', 'light', 'ward', 'ring', 'ring_inner', 'pediment', 'finial',
         # the unsealed key's own zones (painted on the same sheet, unused by the sealed key)
         'iron_cracked', 'shaft_cracked', 'star_cracked', 'ring_cracked', 'blade', 'blade_edge', 'light_bright', 'keyhole_open']

IRON = (30, 32, 44)
IRON_LIGHT = (74, 80, 108)
SILVER = (200, 210, 230)
SILVER_DARK = (112, 120, 150)
STARLIGHT = (169, 196, 255)     # DoorUniqueness.STARLIGHT_RGB 0xA9C4FF
NIGHT = (16, 18, 50)            # a little bluer than DoorUniqueness.NIGHT_RGB
GOLD = (236, 212, 140)
GOLD_DARK = (150, 120, 66)
WHITE = (255, 255, 255)


def clamp(c):
    return tuple(max(0, min(255, int(round(v)))) for v in c)


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(len(a)))


def zone_uv(name):
    i = ZONES.index(name)
    s = 16 / GRID
    u, v = (i % GRID) * s, (i // GRID) * s
    return [u, v, u + s, v + s]


def stars(rnd, x, y, base, density=.08):
    """A night sky pixel: deep blue with violet drifts, now and then a star (white or starlight blue)."""
    r = rnd.random()
    if r < density * .35:
        return WHITE
    if r < density:
        return mix(STARLIGHT, WHITE, rnd.random() * .5)
    return tuple(v + rnd.uniform(-4, 4) for v in mix(base, (44, 30, 96), (math.sin(x * .7 + y * .4) + 1) / 5))


# ---------------------------------------------------------------------------------------------- the texture

def bevel(x, y, lit, dark, base, w=1):
    """Metal with a bevel: the top and left edge catch the light, the bottom and right fall into shadow."""
    if y < w or x < w:
        return lit
    if y >= ZPX - w or x >= ZPX - w:
        return dark
    return base


def crack_mask(seed, walks=4, length=16):
    """Pixels of thin starlight cracks wandering over a zone (a set of (x, y) -> brightness)."""
    rnd = random.Random(seed)
    out = {}
    for _ in range(walks):
        x, y = rnd.randrange(2, 14), rnd.randrange(0, 4)
        for step in range(length):
            if 0 <= x < ZPX and 0 <= y < ZPX:
                out[(x, y)] = max(out.get((x, y), 0), 1 - step / (length * 1.3))
            x += rnd.choice((-1, 0, 0, 1))
            y += 1
            if rnd.random() < .15:                                            # a short branch
                bx, by = x + rnd.choice((-1, 1)), y
                for _ in range(3):
                    if 0 <= bx < ZPX and 0 <= by < ZPX:
                        out[(bx, by)] = max(out.get((bx, by), 0), .5)
                    bx += rnd.choice((-1, 1)); by += 1
    return out


def paint():
    rnd = random.Random(1924)
    img = Image.new('RGBA', (TEX, TEX), (0, 0, 0, 0))
    px = img.load()

    def fill(name, fn):
        i = ZONES.index(name)
        x0, y0 = (i % GRID) * ZPX, (i // GRID) * ZPX
        for y in range(ZPX):
            for x in range(ZPX):
                c = fn(x, y)
                px[x0 + x, y0 + y] = clamp(c[:3]) + ((255,) if len(c) == 3 else (int(c[3]),))

    def noise(a):
        return rnd.uniform(-a, a)

    def n(c, a=4):
        return tuple(v + noise(a) for v in c)

    # Black iron: blue-black, a faint brushed grain, brighter at the bevelled edge, a rare fleck of starlight.
    def iron(x, y):
        edge = min(x, y, 15 - x, 15 - y)
        base = mix(IRON_LIGHT, IRON, min(1, edge / 2.5))
        base = mix(base, (44, 48, 70), .25 * (math.sin(y * 1.3 + x * .2) + 1) / 2)       # brushed grain
        if rnd.random() < .012:
            base = mix(base, STARLIGHT, .35)
        return n(base)
    fill('iron', iron)
    fill('iron_edge', lambda x, y: n(mix(SILVER, IRON_LIGHT, .35 + .5 * abs(y - 7.5) / 8)))

    def silver(x, y):
        t = ((x + y * .6) % 9) / 9                                           # bright polish bands
        base = mix((246, 250, 255), (150, 160, 190), t * .8)
        return n(bevel(x, y, (255, 255, 255), (120, 128, 160), base), 3)
    fill('silver', silver)
    fill('silver_dark', lambda x, y: n(bevel(x, y, SILVER, (70, 76, 100), mix(SILVER_DARK, (90, 96, 126), y / 16)), 3))

    # The star's faces: iron with a silver line round the edge and fine engraved rays from the middle.
    def star_face(x, y):
        if x in (0, 15) or y in (0, 15):
            return mix(SILVER, WHITE, .2) if (x == 0 or y == 0) else SILVER_DARK
        if x in (1, 14) or y in (1, 14):
            return mix(SILVER_DARK, IRON, .4)
        a = math.atan2(y - 7.5, x - 7.5)
        d = math.hypot(x - 7.5, y - 7.5)
        if abs(math.sin(a * 4)) < .12 and 2.5 < d < 7:
            return mix(IRON_LIGHT, SILVER, .45)
        return iron(x, y)
    fill('star_face', star_face)

    # The keyhole plate: a bevelled silver rim, then the hole (round top, tapering foot) full of night and stars.
    def keyhole(x, y, bright=0.0):
        cx, top = 7.5, 5.6
        r = math.hypot(x - cx, y - top)
        in_round = r < 3.1
        in_foot = 6 <= y <= 13 and abs(x - cx) < 1.1 + (y - 6) * .28
        if in_round or in_foot:
            c = stars(rnd, x, y, mix(NIGHT, (30, 34, 90), bright), .14 + bright * .2)
            glow = max(0.0, 1 - r / 3.4) * .25 + bright * .25                  # the night is lit from within
            return mix(c, STARLIGHT, glow)
        ring = r < 4.3 or (5 <= y <= 14 and abs(x - cx) < 2.3 + (y - 6) * .28)
        if ring:
            return mix(SILVER, WHITE, .35 if (x < cx and y < top + 1) else 0)
        return bevel(x, y, SILVER, SILVER_DARK, iron(x, y))
    fill('keyhole', keyhole)
    fill('keyhole_open', lambda x, y: keyhole(x, y, 1.0))
    fill('night', lambda x, y: stars(rnd, x, y, NIGHT, .12))

    # Starlight: white at the heart, blue at the rim.
    fill('starlight', lambda x, y: mix(WHITE, STARLIGHT, math.hypot(x - 7.5, y - 7.5) / 9))

    def gem(x, y):
        d = abs(x - 7.5) + abs(y - 7.5)                                     # a cut gem: facets by quadrant
        if d > 10:
            return SILVER
        facet = (x < 8) * 1 + (y < 8) * 2
        return mix(WHITE, STARLIGHT, (.15, .45, .3, .7)[facet] + d / 30)
    fill('gem', gem)

    def mote(x, y):
        d = abs(x - 7.5) + abs(y - 7.5)                                     # a four-pointed sparkle
        return mix(WHITE, STARLIGHT, d / 9)
    fill('mote', mote)

    def collar(x, y):
        if y in (0, 15):
            return SILVER
        t = abs(y - 7.5) / 7
        c = mix(WHITE, STARLIGHT, t)
        if (x + y) % 7 == 0:
            c = mix(c, WHITE, .6)
        return c
    fill('collar', collar)

    # The shaft: iron with a bright ridge down the middle of each face and a faint engraved line of stars.
    def shaft(x, y):
        ridge = abs(x - 7.5)
        base = mix(IRON_LIGHT, IRON, min(1, ridge / 5))
        if x in (0, 15):
            base = mix(base, SILVER_DARK, .6)
        if ridge < 1 and y % 5 == 2:
            base = mix(base, STARLIGHT, .55)                                # tiny inlaid stars climbing it
        return n(base, 3)
    fill('shaft', shaft)

    def band(x, y):
        if abs(x - 7.5) + abs(y - 7.5) < 3.2:
            return mix(WHITE, STARLIGHT, (abs(x - 7.5) + abs(y - 7.5)) / 3.2)   # a starlight stud
        return silver(x, y)
    fill('band', band)

    fill('gold', lambda x, y: n(bevel(x, y, (255, 240, 190), GOLD_DARK, mix(GOLD, (214, 186, 110), ((x + y) % 6) / 8)), 4))
    fill('gold_dark', lambda x, y: n(mix(GOLD_DARK, (110, 86, 44), y / 16), 4))

    def frame(x, y):                                                         # a moulded post: two grooves
        if x in (4, 11):
            return n(GOLD_DARK, 3)
        if x in (3, 12):
            return n((255, 240, 190), 3)
        return n(mix(GOLD, (214, 186, 110), abs(x - 7.5) / 8), 4)
    fill('frame', frame)

    def pediment(x, y):
        if y < 2:
            return (255, 242, 200)
        if y > 13:
            return GOLD_DARK
        if (x + y * 2) % 8 == 0:
            return mix(GOLD, STARLIGHT, .5)                                 # engraved star dots
        return n(GOLD, 4)
    fill('pediment', pediment)

    # The door leaf: dark wood in a gold border, two panels that show the night, a little gold knob.
    def leaf(x, y):
        if x in (0, 15) or y in (0, 15):
            return mix(GOLD, GOLD_DARK, .3)
        if (2 <= x <= 13) and (2 <= y <= 6 or 9 <= y <= 13) and x not in (7, 8):
            edge = x in (2, 13, 6, 9) or y in (2, 6, 9, 13)
            return mix(GOLD_DARK, (60, 46, 30), .3) if edge else stars(rnd, x, y, (28, 30, 78), .1)
        if x == 12 and y == 8:
            return (255, 236, 170)
        return n((62, 42, 30) if y % 3 else (54, 36, 26), 4)
    fill('leaf', leaf)
    fill('leaf_edge', lambda x, y: n(mix(GOLD, GOLD_DARK, .4), 4))

    fill('light', lambda x, y: mix(WHITE, STARLIGHT, min(1, abs(x - 7.5) / 8 + abs(y - 7.5) / 24)))
    fill('light_bright', lambda x, y: mix(WHITE, STARLIGHT, min(1, abs(x - 7.5) / 12)))

    def ward(x, y):                                                          # iron teeth with a gold tip at the bottom
        if y >= 12:
            return n(mix(GOLD, GOLD_DARK, (y - 12) / 4), 4)
        return iron(x, y)
    fill('ward', ward)

    # The ring round the bow: polished silver, a groove down the middle with tiny stars set in it.
    def ring(x, y):
        if y in (7, 8):
            return (255, 255, 255) if x % 5 == 2 else mix(SILVER_DARK, IRON, .5)
        return silver(x, y)
    fill('ring', ring)
    fill('ring_inner', lambda x, y: mix(STARLIGHT, WHITE, .3 + .2 * math.sin(x * .9)))

    def finial(x, y):
        d = abs(x - 7.5) + abs(y - 7.5)
        return mix(WHITE, STARLIGHT, d / 10)
    fill('finial', finial)

    # The unsealed zones: the same metal split by cracks of starlight.
    def cracked(base_fn, seed):
        mask = crack_mask(seed)

        def fn(x, y):
            if (x, y) in mask:
                return mix(STARLIGHT, WHITE, mask[(x, y)])
            near = any((x + dx, y + dy) in mask for dx in (-1, 1) for dy in (-1, 0, 1))
            c = base_fn(x, y)
            return mix(c, STARLIGHT, .3) if near else c
        return fn
    fill('iron_cracked', cracked(iron, 11))
    fill('shaft_cracked', cracked(shaft, 12))
    fill('star_cracked', cracked(star_face, 13))
    fill('ring_cracked', cracked(ring, 14))

    # The blade: night sky with a white-hot edge (blade_edge is the edge itself).
    def blade(x, y):
        if x >= 13:
            return mix(STARLIGHT, WHITE, (x - 12) / 3)
        return mix(stars(rnd, x, y, (22, 24, 70), .16), STARLIGHT, max(0, (x - 7) / 14))
    fill('blade', blade)
    fill('blade_edge', lambda x, y: mix(WHITE, STARLIGHT, abs(x - 7.5) / 10))
    return img


# ---------------------------------------------------------------------------------------------- the geometry

def cube(frm, to, zone, rot=None, faces=None, light=0, shade=True):
    faces = faces or {}
    el = {'from': [round(v, 3) for v in frm], 'to': [round(v, 3) for v in to], 'faces': {}}
    for face in ('north', 'east', 'south', 'west', 'up', 'down'):
        el['faces'][face] = {'uv': [round(v, 4) for v in zone_uv(faces.get(face, zone))], 'texture': '#all'}
    if rot:
        angle, axis, origin = rot
        el['rotation'] = {'angle': angle, 'axis': axis, 'origin': [round(v, 3) for v in origin]}
    if light:
        el['light_emission'] = light
    if not shade:
        el['shade'] = False
    return el


def octagon(x, y0, y1, half, zone, faces=None, light=0, z=8.0):
    """A faceted round bar standing upright: a square box and the same box turned 45 degrees about Y."""
    a = cube((x - half, y0, z - half), (x + half, y1, z + half), zone, faces=faces, light=light)
    b = cube((x - half, y0, z - half), (x + half, y1, z + half), zone, faces=faces, light=light,
             rot=(45, 'y', (x, (y0 + y1) / 2, z)))
    return [a, b]


BOW_Y = 5.6                     # the middle of the bow
RING_OUT, RING_W = 5.3, .85     # the ring's outer apothem and its width
STAR_HALF = 3.15                # half the side of each of the star's two squares (its points touch the ring)
Z0, Z1 = 7.45, 8.55             # the star's thickness
RZ0, RZ1 = 7.3, 8.7             # the ring's thickness
SHAFT_X = 8.0
SHAFT_HALF = .78
COLLAR_Y = BOW_Y + RING_OUT - .15
SHAFT_Y0, SHAFT_Y1 = COLLAR_Y + 2.7, 27.6
DOOR = (SHAFT_X + SHAFT_HALF, 13.7, 20.0, 25.4)   # the bit's frame: x0, x1, y0, y1


def key(unsealed=False):
    """The key's elements. unsealed: the iron split by starlight cracks, the keyhole open and burning, the door swung
    wide with light pouring out, an edge of night along the shaft's other side, more motes."""
    U = unsealed
    els = []
    o = (8, BOW_Y, 8)

    # The ring: eight silver segments, four straight and four turned 45 degrees about the bow's middle.
    side = 2 * RING_OUT * math.tan(math.radians(22.5)) / 2 + .02
    ring_zone = 'ring_cracked' if U else 'ring'
    for k in range(4):
        a = k * 90
        if a == 0:
            frm, to = (8 + RING_OUT - RING_W, BOW_Y - side, RZ0), (8 + RING_OUT, BOW_Y + side, RZ1)
            inner = 'west'
        elif a == 90:
            frm, to = (8 - side, BOW_Y + RING_OUT - RING_W, RZ0), (8 + side, BOW_Y + RING_OUT, RZ1)
            inner = 'down'
        elif a == 180:
            frm, to = (8 - RING_OUT, BOW_Y - side, RZ0), (8 - RING_OUT + RING_W, BOW_Y + side, RZ1)
            inner = 'east'
        else:
            frm, to = (8 - side, BOW_Y - RING_OUT, RZ0), (8 + side, BOW_Y - RING_OUT + RING_W, RZ1)
            inner = 'up'
        for turn in (0, 45):
            # unshaded: the silver keeps its shine in the inventory's dim side light
            els.append(cube(frm, to, ring_zone, rot=(turn, 'z', o) if turn else None,
                            faces={inner: 'ring_inner'}, light=4 if U else 0, shade=False))

    # The star: two squares, the second turned 45 degrees; its points reach the ring.
    star_zone = 'star_cracked' if U else 'star_face'
    for turn in (0, 45):
        els.append(cube((8 - STAR_HALF, BOW_Y - STAR_HALF, Z0), (8 + STAR_HALF, BOW_Y + STAR_HALF, Z1), star_zone,
                        rot=(turn, 'z', o) if turn else None,
                        faces={'up': 'iron_edge', 'down': 'iron_edge', 'east': 'iron_edge', 'west': 'iron_edge'}))
    # The keyhole plate, proud of both faces, and a thin silver bezel round it.
    els.append(cube((8 - 2.25, BOW_Y - 2.25, Z0 - .3), (8 + 2.25, BOW_Y + 2.25, Z1 + .3),
                    'keyhole_open' if U else 'keyhole',
                    faces={'up': 'silver', 'down': 'silver_dark', 'east': 'silver_dark', 'west': 'silver'},
                    light=15 if U else 12))
    # Gems on the ring at the right, left and bottom (diamonds: little cubes turned 45 degrees).
    for gx, gy in ((8 + RING_OUT - .4, BOW_Y), (8 - RING_OUT + .4, BOW_Y), (8, BOW_Y - RING_OUT + .4)):
        g = .62
        els.append(cube((gx - g, gy - g, RZ0 - .25), (gx + g, gy + g, RZ1 + .25), 'gem', rot=(45, 'z', (gx, gy, 8)),
                        light=13, shade=False))
    # Motes floating on the diagonals (eight round the bow when unsealed).
    count = 8 if U else 4
    for i in range(count):
        a = math.tau * i / count + math.pi / 4
        r = 7.0 if U and i % 2 else 6.6
        mx, my = 8 + math.cos(a) * r, BOW_Y + math.sin(a) * r
        if my < -1 or my > COLLAR_Y + 1.5 and abs(mx - 8) < 2:
            continue
        s = .34 if i % 2 else .42
        els.append(cube((mx - s, my - s, 8 - s), (mx + s, my + s, 8 + s), 'mote', rot=(45, 'z', (mx, my, 8)),
                        light=15, shade=False))

    # The collar: a faceted silver flange, a band of starlight, another flange, a narrow neck.
    y = COLLAR_Y
    els += octagon(8, y, y + .7, 1.45, 'silver', faces={'up': 'silver', 'down': 'silver_dark'})
    els += octagon(8, y + .7, y + 1.6, 1.15, 'collar', light=15 if U else 11)
    els += octagon(8, y + 1.6, y + 2.3, 1.45, 'silver', faces={'up': 'silver', 'down': 'silver_dark'})
    els += octagon(8, y + 2.3, y + 2.7, 1.0, 'silver_dark')

    # The shaft, octagonal, a silver band with starlight studs half way up, and a star finial on top.
    shaft_zone = 'shaft_cracked' if U else 'shaft'
    els += octagon(SHAFT_X, SHAFT_Y0, SHAFT_Y1, SHAFT_HALF, shaft_zone, faces={'up': 'iron', 'down': 'iron'},
                   light=3 if U else 0)
    by = 16.4
    els += octagon(SHAFT_X, by, by + .9, 1.08, 'band', faces={'up': 'silver', 'down': 'silver_dark'}, light=6)
    els += octagon(SHAFT_X, SHAFT_Y1, SHAFT_Y1 + .55, 1.1, 'silver', faces={'up': 'silver', 'down': 'silver_dark'})
    fy = SHAFT_Y1 + 1.75
    for turn in (0, 45):
        els.append(cube((8 - .85, fy - .85, 7.6), (8 + .85, fy + .85, 8.4), 'finial',
                        rot=(turn, 'z', (8, fy, 8)) if turn else None, light=15, shade=False))
    els.append(cube((8 - .25, fy + .85, 7.75), (8 + .25, fy + 2.3, 8.25), 'finial', light=15, shade=False))

    # The bit: a little door standing out to the right of the shaft's top.
    x0, x1, y0, y1 = DOOR
    t = .6
    dz0, dz1 = 7.3, 8.7
    els.append(cube((x0, y0, dz0), (x0 + t, y1, dz1), 'frame', faces={'up': 'gold', 'down': 'gold_dark'}))   # posts
    els.append(cube((x1 - t, y0, dz0), (x1, y1, dz1), 'frame', faces={'up': 'gold', 'down': 'gold_dark'}))
    els.append(cube((x0 - .15, y1 - t, dz0 - .1), (x1 + .15, y1, dz1 + .1), 'gold'))                          # lintel
    els.append(cube((x0, y0 - .45, dz0 - .3), (x1 + .2, y0, dz1 + .3), 'gold', faces={'down': 'gold_dark'}))  # threshold
    # the pediment: two sloping gold beams meeting over the middle, and a keystone gem
    mid = (x0 + x1) / 2
    half = (x1 - x0) / 2 + .1
    span = half / math.cos(math.radians(22.5))
    for sgn in (-1, 1):
        cx = mid + sgn * half / 2
        cy = y1 + half / 2 * math.tan(math.radians(22.5)) + .2
        els.append(cube((cx - span / 2, cy - .3, dz0 + .1), (cx + span / 2, cy + .3, dz1 - .1), 'pediment',
                        rot=(-22.5 * sgn, 'z', (cx, cy, 8))))
    py = y1 + half * math.tan(math.radians(22.5)) + .35
    els.append(cube((mid - .5, py - .5, dz0 - .1), (mid + .5, py + .5, dz1 + .1), 'gem', rot=(45, 'z', (mid, py, 8)),
                    light=14, shade=False))
    # the light in the doorway, and the leaf swung open on its far (right) hinge
    els.append(cube((x0 + t, y0, 7.88), (x1 - t, y1 - t, 8.12), 'light_bright' if U else 'light', light=15, shade=False))
    lx0, lx1 = x0 + t + .05, x1 - t
    if U:   # wide open: the leaf stands out from the frame at 45 degrees, further forward
        els.append(cube((lx0, y0 + .05, 7.0), (lx1, y1 - t - .05, 7.3), 'leaf', rot=(45, 'y', (lx1 + .2, y0, 7.15)),
                        faces={'up': 'leaf_edge', 'down': 'leaf_edge', 'east': 'leaf_edge', 'west': 'leaf_edge'}))
    else:   # ajar: a narrow bright gap at the hinge side opposite
        els.append(cube((lx0 + .75, y0 + .05, 7.5), (lx1, y1 - t - .05, 7.8), 'leaf', rot=(22.5, 'y', (lx1, y0, 7.65)),
                        faces={'up': 'leaf_edge', 'down': 'leaf_edge', 'east': 'leaf_edge', 'west': 'leaf_edge'}))
    # three stepped wards under the door
    for wx, top in ((x0 + .7, 1.9), (x0 + 2.0, 2.7), (x0 + 3.3, 1.5)):
        els.append(cube((wx, y0 - .45 - top, 7.55), (wx + 1.0, y0 - .45, 8.45), 'ward',
                        faces={'down': 'gold', 'up': 'iron'}))

    if U:
        # An edge of night along the shaft's left side, from the collar to past the finial, white-hot at its edge.
        ex0, ex1 = SHAFT_X - SHAFT_HALF - 2.1, SHAFT_X - SHAFT_HALF + .1
        ey0, ey1 = SHAFT_Y0 + .3, SHAFT_Y1 + .2
        els.append(cube((ex0, ey0, 7.8), (ex1, ey1, 8.2), 'blade',
                        faces={'west': 'blade_edge', 'up': 'blade_edge', 'down': 'blade_edge', 'east': 'blade'},
                        light=12))
        # its point: a turned piece leaning in to the finial
        els.append(cube((ex0 + .2, ey1 - .8, 7.82), (ex1 - .2, ey1 + 1.9, 8.18), 'blade',
                        rot=(-22.5, 'z', (ex0 + 1.0, ey1, 8)),
                        faces={'west': 'blade_edge', 'up': 'blade_edge', 'east': 'blade'}, light=12))
        # sparks climbing the shaft and drifting out of the open door
        for cy, dx in ((14.6, 1.7), (19.0, -3.6), (22.4, 1.6), (25.8, -3.4)):
            cx = 8 + dx
            els.append(cube((cx - .28, cy - .28, 7.72), (cx + .28, cy + .28, 8.28), 'mote', rot=(45, 'z', (cx, cy, 8)),
                            light=15, shade=False))
        for cx, cy, cz in ((10.6, 22.0, 6.2), (12.0, 24.0, 5.6), (11.2, 20.8, 5.0)):
            els.append(cube((cx - .25, cy - .25, cz - .25), (cx + .25, cy + .25, cz + .25), 'mote',
                            rot=(45, 'z', (cx, cy, cz)), light=15, shade=False))
    return els


def gui_fit(elements, scale, rotation=-45):
    """The gui translation that puts the middle of the model's bounding box in the middle of the slot."""
    xs = [v for el in elements for v in (el['from'][0], el['to'][0])]
    ys = [v for el in elements for v in (el['from'][1], el['to'][1])]
    cx, cy = (min(xs) + max(xs)) / 2 - 8, (min(ys) + max(ys)) / 2 - 8
    a = math.radians(rotation)
    rx, ry = cx * math.cos(a) - cy * math.sin(a), cx * math.sin(a) + cy * math.cos(a)
    return [round(-rx * scale, 2), round(-ry * scale, 2), 0]


def display(elements):
    """The Justiciar sword's transforms; in the inventory the whole key fills the slot corner to corner."""
    gs = 0.62
    t = gui_fit(elements, gs)
    return {
        'gui': {'rotation': [0, 0, -45], 'translation': t, 'scale': [gs, gs, gs]},
        'ground': {'translation': [0, 1, 0], 'scale': [0.4, 0.4, 0.4]},
        'fixed': {'rotation': [0, 0, -45], 'translation': t, 'scale': [gs, gs, gs]},
        'head': {'rotation': [0, 0, -45], 'translation': [0, 10, 0], 'scale': [0.6, 0.6, 0.6]},
        'thirdperson_righthand': {'rotation': [0, -90, 10], 'translation': [0, 4.0, 0.5], 'scale': [0.62, 0.62, 0.62]},
        'thirdperson_lefthand': {'rotation': [0, 90, -10], 'translation': [0, 4.0, 0.5], 'scale': [0.62, 0.62, 0.62]},
        'firstperson_righthand': {'rotation': [0, -90, -20], 'translation': [1.13, 3.4, 1.13], 'scale': [0.5, 0.5, 0.5]},
        'firstperson_lefthand': {'rotation': [0, 90, 20], 'translation': [1.13, 3.4, 1.13], 'scale': [0.5, 0.5, 0.5]},
    }


def model(unsealed=False, texture=None):
    return {
        'credit': 'Generated by tools/model_gen/door/models.py',
        'texture_size': [TEX, TEX],
        'textures': {'all': texture or f'{NS}item/{NAME}_model', 'particle': f'{NS}item/{NAME}'},
        'elements': key(unsealed),
        'display': display(key(unsealed)),
    }


# ---------- flat pictures: the particle texture, the HUD key and the rows of the key's list

def canvas(size):
    return Image.new('RGBA', (size, size), (0, 0, 0, 0))


def put(px, size, x, y, c):
    if 0 <= x < size and 0 <= y < size:
        px[x, y] = c


def draw_key(size):
    """The key corner to corner: the ringed star bow at the bottom left, the shaft, the little door at the top right."""
    img = canvas(size)
    px = img.load()
    s = size / 16
    # The shaft along the diagonal, a lit edge and a dark edge.
    for i in range(int(5.2 * s), int(14.4 * s)):
        for w in range(max(1, int(s))):
            put(px, size, i + w, size - 1 - i, IRON_LIGHT + (255,))
            put(px, size, i, size - 1 - i - w, IRON + (255,))
    # A silver band half way up.
    bx = int(9.4 * s)
    for w in range(-1, max(2, int(s)) + 1):
        put(px, size, bx + w, size - 1 - bx + w, SILVER + (255,))
    # The bow: a silver ring, an iron star inside, a night-sky keyhole in the middle.
    cx, cy, r = 3.7 * s, size - 3.7 * s, 3.5 * s
    for y in range(size):
        for x in range(size):
            dx, dy = x + .5 - cx, y + .5 - cy
            d = max(abs(dx), abs(dy), (abs(dx) + abs(dy)) / math.sqrt(2))       # an octagon
            a = math.atan2(dy, dx)
            if r - s * .9 < d <= r:
                px[x, y] = (SILVER if dy < 0 or dx < 0 else SILVER_DARK) + (255,)
            elif d < r - s * .9:
                star = (r - s) * (.62 + .38 * abs(math.cos(a * 4)) ** 3)
                if math.hypot(dx, dy) < r * .3:
                    px[x, y] = (STARLIGHT if (x + y) % 3 == 0 else NIGHT) + (255,)
                elif math.hypot(dx, dy) < star:
                    px[x, y] = IRON_LIGHT + (255,) if dx + dy < 0 else IRON + (255,)
    # The door at the top right: a gold frame with a pointed top, light inside.
    x0, y0, w, h = int(10.8 * s), int(1.6 * s), int(3.8 * s), int(4.0 * s)
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            border = x in (x0, x0 + w - 1) or y in (y0, y0 + h - 1)
            px[x, y] = (GOLD if border else WHITE if x < x0 + w * .55 else STARLIGHT) + (255,)
    for k in range(int(w / 2) + 1):
        put(px, size, x0 + k, y0 - 1 - k // 2, GOLD + (255,))
        put(px, size, x0 + w - 1 - k, y0 - 1 - k // 2, GOLD + (255,))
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
                px[x, y] = clamp(mix(WHITE, STARLIGHT, t)) + (255,)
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
                elif abs(fy) > 4.5 * lid - 1.1:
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
