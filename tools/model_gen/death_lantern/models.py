"""3-D item models of The Death Lantern (the Death Pathway uniqueness), awake and sealed:

  Awake   a soul lantern of blackened iron: a stepped foot with a small bone skull set in its front, four corner posts,
          pale green-tinted glass, an iron band round its middle, a stepped roof with a bone spike and a white feather at
          each corner, a cap and a carrying ring. Inside, on a dish of soul embers, burns Death's pale-white flame
          (green at its rim), and it glows.
  Sealed  the same lantern wrapped in two iron chains with a padlock on the front, a paper seal pasted across the
          glass, and the flame shrunk to a dim ember.

The flame, its glow, the ember and the glass streaks are painted in greys and tinted in game (tintindex 0) with the
colour of the bearer's flame meter (DeathLantern.colour: bone white, teal, grave green, underworld violet), which the
bearer never sees as a number. items/death_lantern.json takes the tint from the stack's custom_model_data colour 0.

Run from any directory: python tools/model_gen/death_lantern/models.py   (Pillow required)
Writes models/item/death_lantern.json (awake), models/item/death_lantern_sealed.json, their shared texture
textures/item/death_lantern_model.png, the flat picture textures/item/death_lantern.png (particles) and the HUD icon
textures/gui/death_lantern/flame.png (tinted with the same colour on the HUD). items/death_lantern.json picks the sealed model while the stack's
custom_model_data flag 0 is on (DeathLanternBoons.Seal sets it whenever the lantern is not in the off hand).

Model space is Minecraft's: pixels, +Y up, every coordinate inside -16..32. The lantern stands on y = 0 centred on
x = z = 8, its skull facing south (+Z). It is the same 3-D model in the hand and in the inventory.
"""
import json
import math
import random
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[3]
ASSETS = ROOT / 'src/main/resources/assets/circle_of_inevitability'
NS = 'circle_of_inevitability:'
NAME = 'death_lantern'

ZONES = ['iron', 'iron_dark', 'glass', 'flame',
         'glow', 'ember', 'bone', 'skull',
         'roof', 'feather', 'chain', 'lock',
         'paper', 'flame_dim', 'band', 'ring']
TEX = 64

IRON = (58, 62, 64)
IRON_DARK = (30, 32, 34)
BONE = (232, 228, 208)          # 0xE8E4D0
PALE = (242, 246, 238)          # 0xF2F6EE
RIM = (110, 210, 130)           # 0x6ED282
SPIRIT = (200, 236, 226)        # 0xC8ECE2
SCALE = (47, 93, 58)            # 0x2F5D3A


def clamp(c):
    return tuple(max(0, min(255, int(round(v)))) for v in c)


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(len(a)))


def zone_uv(name):
    i = ZONES.index(name)
    u, v = (i % 4) * 4, (i // 4) * 4
    return [u, v, u + 4, v + 4]


def paint():
    rnd = random.Random(909)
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

    # Blackened iron, worn bright at the edges, pitted.
    def iron(x, y):
        edge = min(x, y, 15 - x, 15 - y)
        base = mix((96, 102, 104), IRON, min(1, edge / 2.5))
        if rnd.random() < .06:
            base = mix(base, (20, 22, 22), .6)
        return tuple(v + noise(5) for v in base)
    fill('iron', iron)
    fill('iron_dark', lambda x, y: tuple(v + noise(4) for v in mix(IRON_DARK, (50, 54, 56), (y % 4) / 6)))
    fill('band', lambda x, y: tuple(v + noise(4) for v in ((110, 116, 118) if y in (0, 15) else
                                                          (SCALE if x % 5 == 2 and 5 <= y <= 10 else IRON))))

    # Glass: clear (cut out, so the flame shows in every render mode), a pale green streak of light, a frame line.
    def glass(x, y):
        if x in (0, 15) or y in (0, 15):
            return IRON_DARK + (255,)
        if (x + y) % 11 in (0, 1):
            return (236, 236, 236, 150)
        return (0, 0, 0, 0)
    fill('glass', glass)

    # The flame: white at the heart, green at the rim, tongues licking up.
    def flame(x, y):
        d = abs(x - 7.5) / 7.5
        t = d + (1 - y / 15) * .25 + .1 * math.sin(y * 1.3 + x)
        return mix((255, 255, 255), (150, 150, 150), t * 1.1)
    fill('flame', flame)

    def glow(x, y):
        d = math.hypot(x - 7.5, y - 7.5) / 10
        return mix((255, 255, 255), (190, 190, 190), d) + (int(170 - 120 * d),)
    fill('glow', glow)
    fill('flame_dim', lambda x, y: mix((150, 150, 150), (60, 60, 60), abs(x - 7.5) / 7.5 + noise(.1)))

    # Soul embers: dark sand with blue-green sparks.
    fill('ember', lambda x, y: (RIM if rnd.random() < .12 else tuple(v + noise(8) for v in (62, 48, 38))))

    # Bone: ivory, darker in the cracks.
    def bone(x, y):
        base = mix(BONE, (176, 166, 140), ((x * 3 + y) % 7) / 10)
        return tuple(v + noise(5) for v in base)
    fill('bone', bone)

    # Skull face (seen on the south face): ivory, two sockets with a green spark, a nose, teeth.
    def skull(x, y):
        c = bone(x, y)
        for ex in (4.5, 10.5):
            if math.hypot(x - ex, y - 6) < 2.3:
                return RIM if math.hypot(x - ex, y - 6) < .9 else (24, 26, 24)
        if 7 <= x <= 8 and 9 <= y <= 10:
            return (40, 40, 36)
        if 12 <= y <= 13 and 3 <= x <= 12:
            return (60, 58, 50) if x % 2 else BONE
        return c
    fill('skull', skull)

    fill('roof', lambda x, y: tuple(v + noise(4) for v in (mix(IRON, IRON_DARK, (y % 5) / 5) if x % 6 else (90, 96, 98))))

    # A white feather stained with pale oil at the shaft.
    def feather(x, y):
        if 7 <= x <= 8:
            return (217, 207, 122)
        return tuple(v + noise(4) for v in mix((250, 250, 244), (200, 204, 196), abs(x - 7.5) / 8 + (y % 3) / 10))
    fill('feather', feather)

    # Chain links and the padlock.
    fill('chain', lambda x, y: tuple(v + noise(5) for v in
                                     ((128, 134, 138) if (y % 6 in (0, 1, 2)) ^ (x % 6 in (0, 1, 2)) else (34, 36, 38))))
    fill('lock', lambda x, y: (12, 12, 12) if 6 <= x <= 9 and 6 <= y <= 11 and not (x in (7, 8) and y == 6)
         else tuple(v + noise(5) for v in mix((150, 140, 110), (88, 80, 60), y / 15)))
    fill('ring', lambda x, y: tuple(v + noise(5) for v in mix((120, 126, 130), IRON_DARK, abs(y - 7.5) / 8)))

    # The paper seal: yellowed paper, a vermilion mark down it.
    def paper(x, y):
        if 6 <= x <= 9 and 2 <= y <= 13 and (y % 3 or x in (7, 8)):
            return (170, 30, 26)
        return tuple(v + noise(4) for v in (236, 222, 176))
    fill('paper', paper)
    return img


TINTED = {'glass', 'flame', 'glow', 'flame_dim'}       # tinted in game with the flame's colour


def cube(frm, to, zone, rot=None, faces=None, light=0, shade=True):
    faces = faces or {}
    el = {'from': [round(v, 3) for v in frm], 'to': [round(v, 3) for v in to], 'faces': {}}
    for face in ('north', 'east', 'south', 'west', 'up', 'down'):
        z = faces.get(face, zone)
        el['faces'][face] = {'uv': zone_uv(z), 'texture': '#all'}
        if z in TINTED:
            el['faces'][face]['tintindex'] = 0
    if rot:
        angle, axis, origin = rot
        el['rotation'] = {'angle': angle, 'axis': axis, 'origin': [round(v, 3) for v in origin]}
    if light:
        el['light_emission'] = light
    if not shade:
        el['shade'] = False
    return el


def box(half, y0, y1, zone, **kw):
    return cube((8 - half, y0, 8 - half), (8 + half, y1, 8 + half), zone, **kw)


BODY_Y0, BODY_Y1 = 2.0, 10.0
POST = (4.7, 10.3)          # posts' inner corners


def lantern(sealed):
    els = []
    # Foot: a dark plate and a plinth, the skull set in the front of the plinth.
    els.append(box(3.6, 0, 1, 'iron_dark'))
    els.append(box(3.1, 1, BODY_Y0, 'iron', faces={'up': 'iron_dark'}))
    els.append(cube((6.7, .2, 11.0), (9.3, 2.4, 11.9), 'bone', faces={'south': 'skull'}))
    # Four corner posts and the glass between them.
    for x in POST:
        for z in POST:
            els.append(cube((x, BODY_Y0, z), (x + 1.0, BODY_Y1, z + 1.0), 'iron'))
    els.append(cube((5.2, BODY_Y0, 5.2), (10.8, BODY_Y1, 10.8), 'glass', faces={'up': 'iron_dark', 'down': 'iron_dark'}))
    # The band round the middle.
    els.append(cube((4.9, 5.7, 4.9), (11.1, 6.3, 11.1), 'band', faces={'up': 'iron_dark', 'down': 'iron_dark'}))
    # Inside: a dish of soul embers and the flame.
    els.append(box(1.7, BODY_Y0, BODY_Y0 + .8, 'ember'))
    if sealed:
        els.append(box(.6, BODY_Y0 + .8, BODY_Y0 + 2.2, 'flame_dim', light=5, shade=False))
    else:
        els.append(box(1.6, BODY_Y0 + .6, BODY_Y0 + 5.2, 'glow', light=15, shade=False))
        els.append(box(.9, BODY_Y0 + .8, BODY_Y0 + 5.6, 'flame', light=15, shade=False))
        els.append(box(.45, BODY_Y0 + 5.6, BODY_Y0 + 6.6, 'flame', light=15, shade=False))
    # Roof: stepped, a cap, a carrying ring.
    els.append(box(3.6, BODY_Y1, BODY_Y1 + .8, 'iron_dark', faces={'up': 'roof'}))
    els.append(box(2.6, BODY_Y1 + .8, BODY_Y1 + 1.6, 'roof'))
    els.append(box(1.6, BODY_Y1 + 1.6, BODY_Y1 + 2.4, 'roof'))
    els.append(box(.7, BODY_Y1 + 2.4, BODY_Y1 + 3.0, 'iron'))
    y = BODY_Y1 + 3.0
    els.append(cube((6.0, y - .2, 7.7), (6.6, y + 2.6, 8.3), 'ring'))
    els.append(cube((9.4, y - .2, 7.7), (10.0, y + 2.6, 8.3), 'ring'))
    els.append(cube((6.0, y + 2.6, 7.7), (10.0, y + 3.2, 8.3), 'ring'))
    # A bone spike and a feather at each roof corner, leaning outwards.
    for sx in (-1, 1):
        for sz in (-1, 1):
            cx, cz = 8 + sx * 3.1, 8 + sz * 3.1
            els.append(cube((cx - .35, BODY_Y1 + .8, cz - .35), (cx + .35, BODY_Y1 + 2.6, cz + .35), 'bone',
                            rot=(sx * -22.5, 'z', (cx, BODY_Y1 + .8, cz))))
            fx = cx + sx * .4
            els.append(cube((fx - .5, BODY_Y1 + .4, cz - .05), (fx + .5, BODY_Y1 + 2.8, cz + .05), 'feather',
                            rot=(sx * -45, 'z', (fx, BODY_Y1 + .4, cz))))
    if sealed:
        # Two chains round the body, a padlock on the front, a paper seal across the glass.
        for cy in (3.6, 8.0):
            els.append(cube((4.5, cy, 4.5), (11.5, cy + .7, 11.5), 'chain', faces={'up': 'chain', 'down': 'chain'}))
        els.append(cube((7.1, 6.6, 11.4), (8.9, 8.6, 12.0), 'lock'))
        els.append(cube((7.4, 8.6, 11.6), (8.6, 9.3, 11.8), 'chain'))
        els.append(cube((6.9, 2.6, 10.85), (9.1, 9.6, 10.95), 'paper', rot=(-8, 'z', (8, 6, 10.9))))
    return els


def model(sealed):
    return {
        'credit': 'Generated by tools/model_gen/death_lantern/models.py',
        'textures': {'all': f'{NS}item/{NAME}_model', 'particle': f'{NS}item/{NAME}'},
        'elements': lantern(sealed),
        'display': {
            'gui': {'rotation': [20, -30, 0], 'translation': [0, -1.25, 0], 'scale': [0.82, 0.82, 0.82]},
            'ground': {'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]},
            'fixed': {'translation': [0, -1, 0], 'scale': [0.9, 0.9, 0.9]},
            'head': {'translation': [0, 14, 0], 'scale': [0.8, 0.8, 0.8]},
            'thirdperson_righthand': {'rotation': [0, 0, 0], 'translation': [0, -1.5, 1.5], 'scale': [0.6, 0.6, 0.6]},
            'thirdperson_lefthand': {'rotation': [0, 0, 0], 'translation': [0, -1.5, 1.5], 'scale': [0.6, 0.6, 0.6]},
            'firstperson_righthand': {'rotation': [0, -25, 0], 'translation': [1.13, 2.2, 1.13], 'scale': [0.6, 0.6, 0.6]},
            'firstperson_lefthand': {'rotation': [0, 25, 0], 'translation': [1.13, 2.2, 1.13], 'scale': [0.6, 0.6, 0.6]},
        },
    }


def icon(size, scale):
    """A flat picture of the awake lantern (particles), and the Pallor HUD icon at 16x16."""
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    px = img.load()
    s = size / 16

    def rect(x0, y0, x1, y1, c):
        for y in range(int(y0 * s), int(y1 * s)):
            for x in range(int(x0 * s), int(x1 * s)):
                px[x, y] = c

    rect(6, 0, 10, 1, (120, 126, 130, 255))          # ring
    rect(6, 0, 7, 3, (120, 126, 130, 255))
    rect(9, 0, 10, 3, (120, 126, 130, 255))
    rect(5, 3, 11, 4, (30, 32, 34, 255))             # roof
    rect(4, 4, 12, 5, (58, 62, 64, 255))
    rect(4, 5, 12, 13, (30, 32, 34, 255))            # frame
    rect(5, 5, 11, 13, (150, 150, 150, 255))         # glass (grey: the HUD tints it)
    rect(6, 9, 10, 12, (205, 205, 205, 255))         # flame (white heart, grey rim)
    rect(7, 7, 9, 12, (255, 255, 255, 255))
    rect(3, 13, 13, 15, (58, 62, 64, 255))           # foot
    rect(7, 13, 9, 15, BONE + (255,))                # skull
    return img


def check(m):
    for el in m['elements']:
        for v in el['from'] + el['to']:
            assert -16 <= v <= 32, (el, v)


def main():
    paint().save(ASSETS / f'textures/item/{NAME}_model.png')
    icon(32, 2).save(ASSETS / f'textures/item/{NAME}.png')
    gui = ASSETS / 'textures/gui/death_lantern'
    gui.mkdir(parents=True, exist_ok=True)
    icon(16, 1).save(gui / 'flame.png')
    for name, m in ((NAME, model(False)), (NAME + '_sealed', model(True))):
        check(m)
        out = ASSETS / f'models/item/{name}.json'
        out.write_text(json.dumps(m, indent=2) + '\n', encoding='utf-8')
        print(out.relative_to(ROOT), len(m['elements']), 'elements')


if __name__ == '__main__':
    main()
