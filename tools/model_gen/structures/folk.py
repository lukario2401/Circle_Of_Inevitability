"""Who lives in the structures: the masked Beyonders of the Secret Gathering House, the pirates of the wreck, the shade of the Catacombs.

Run from any directory: python tools/model_gen/structures/folk.py  (Pillow required)
Writes structures/NAME.rig.json (CubeRig: Java model pixels, y down, feet at y 24) and textures/entity/structures/NAME*.png.
Every rig has the bones of a humanoid (head with a child 'hat', body, arms, legs), so HumanoidModel moves it; the rest hangs on them.

Another mask: a painter in MASKS, and MaskedBeyonder.MASKS one higher.
"""
import json
import math
import random
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parents[3] / 'src/main/resources/assets/circle_of_inevitability'
W, H = 128, 128
S = 2                                                                             # texture pixels to a model pixel


def box(x, y, z, w, h, d, material):
    return dict(origin=[x, y, z], size=[w, h, d], material=material)


class Rig:
    def __init__(self):
        self.bones = []

    def bone(self, name, parent, pivot, cubes=(), rotation=(0, 0, 0)):
        self.bones.append(dict(name=name, parent=parent, pivot=list(pivot), rotation=list(rotation), cubes=list(cubes)))


# ---------------------------------------------------------------- paint
def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c[:3])


def mix(a, b, t):
    return tuple(int(x + (y - x) * t) for x, y in zip(a, b))


def cloth(color, trim=None, ragged=0, fold=5, trim_at='bottom'):
    def paint(i, j, w, h, face, r):
        k = 1.06 - .34 * j / max(1, h - 1) + r.uniform(-.05, .05) + .10 * math.sin((i + (3 if face == 'side' else 0)) * 2 * math.pi / fold)
        if face == 'back': k *= .92
        if face == 'up': k = 1.05 + r.uniform(-.04, .04)
        if face == 'down': k = .45
        if ragged and face not in ('up', 'down') and j >= h - ragged * (.35 + .65 * abs(math.sin(i * 1.7) * math.cos(i * .6 + 1))): return None
        if trim and face not in ('up', 'down') and (j in (h - 2, h - 3) if trim_at == 'bottom' else j in (0, 1)): return shade(trim, .8 + .3 * ((i // 2) % 2))
        return shade(color, k)
    return paint


def leather(color):
    return lambda i, j, w, h, face, r: shade(color, (1.05 - .3 * j / max(1, h - 1)) * (.86 if (i + j) % 7 == 0 else 1) * (.7 if j == h - 1 else 1) + r.uniform(-.07, .07))


def metal(color):
    return lambda i, j, w, h, face, r: shade(color, 1.25 - .5 * j / max(1, h - 1) + (.25 if i == j else 0) + r.uniform(-.04, .04))


def skin(color, stubble=False, mouth=True, eyes=(60, 40, 30)):
    def paint(i, j, w, h, face, r):
        k = 1.05 - .2 * j / max(1, h - 1) + r.uniform(-.04, .04)
        if face == 'front' and w == 16:
            if j in (7, 8) and i in (3, 4, 5, 10, 11, 12):
                if i in (4, 11): return eyes
                return (225, 218, 205)
            if j == 5 and (2 <= i <= 6 or 9 <= i <= 13): return shade(color, .42)                          # brows
            if j == 6 and (2 <= i <= 6 or 9 <= i <= 13): return shade(color, .75)
            if i in (7, 8) and 7 <= j <= 10: return shade(color, 1.12 if j < 10 else .75)              # nose
            if mouth and j == 12 and 5 <= i <= 10: return shade(color, .5)
            if stubble and j >= 11: k *= .82 if (i + j) % 2 else .7
            if i == 12 and 9 <= j <= 12: return shade(color, 1.25)                                       # an old scar
        return shade(color, k)
    return paint


def hair(color):
    return lambda i, j, w, h, face, r: None if face not in ('up', 'down') and j >= h - 2 and (i * 7 + j) % 3 == 0 else shade(color, .8 + .35 * ((i * 5 + j // 3) % 4) / 3 + r.uniform(-.06, .06))


def plain(color):
    return lambda i, j, w, h, face, r: shade(color, 1 + r.uniform(-.05, .05))


# ---------------------------------------------------------------- the five masks: the front of a plate, 16 by 18 pixels
def porcelain(i, j):                                                                # white, a thin gold smile
    c = (232, 226, 214)
    if j in (6, 7) and (3 <= i <= 5 or 10 <= i <= 12): return (14, 10, 14)
    if j == 5 and (2 <= i <= 5 or 10 <= i <= 13): return (196, 152, 60)
    if (j == 13 and i in (3, 12)) or (j == 14 and 4 <= i <= 11): return (196, 152, 60)
    if i in (7, 8) and 8 <= j <= 11: return (250, 246, 236)
    if j in (10, 11) and i in (2, 3, 12, 13): return (214, 150, 140)
    return shade(c, 1.02 - .012 * j)


def plague(i, j):                                                                   # leather, glass eyes (the beak is a bone of its own)
    d = min(math.hypot(i - 3.5, j - 6.5), math.hypot(i - 11.5, j - 6.5))
    if d < 1.6: return (120, 26, 22)
    if d < 2.8: return (176, 140, 66)
    if j in (2, 14) and i % 3 == 0: return (30, 20, 16)
    return shade((88, 62, 44), 1.05 - .02 * j - (.12 if (i + 2 * j) % 5 == 0 else 0))


def crescent(i, j):                                                                 # black, a crimson moon over one eye
    if j in (6, 7) and 10 <= i <= 12: return (200, 196, 214)
    if math.hypot(i - 5, j - 7) < 4.4 and math.hypot(i - 6.7, j - 6) > 3.5: return (206, 34, 44)
    if (i, j) == (4, 7): return (255, 120, 110)
    return shade((34, 30, 42), 1.2 - .03 * j)


def sun(i, j):                                                                      # gold, rays around closed eyes
    x, y = i - 7.5, j - 8.5
    if j == 8 and (3 <= i <= 6 or 9 <= i <= 12): return (70, 40, 14)
    if j == 7 and i in (3, 12): return (70, 40, 14)
    if j == 13 and 6 <= i <= 9: return (110, 64, 20)
    r = math.hypot(x, y)
    if r > 6 and int((math.atan2(y, x) + math.pi) * 16 / (2 * math.pi)) % 2: return (150, 92, 26)
    return shade((226, 176, 68), 1.12 - .035 * r)


def halved(i, j):                                                                   # half white, half black, one tear
    left = i < 8
    if j in (6, 7) and (3 <= i <= 5 or 10 <= i <= 12): return (12, 10, 14) if left else (224, 218, 208)
    if left and i == 4 and 8 <= j <= 13: return (44, 82, 160)
    if j == 13 and (5 <= i <= 10): return (150, 30, 36)
    return shade((226, 220, 210) if left else (40, 36, 44), 1.04 - .015 * j)


MASKS = [porcelain, plague, crescent, sun, halved]


def mask(painter):
    def paint(i, j, w, h, face, r):
        if face != 'front': return shade(painter(1, 9), .7)
        if (i in (0, w - 1) and j < 2) or (i in (0, w - 1) and j > h - 5) or (i in (1, w - 2) and j == h - 1): return None
        return shade(painter(i, j), 1 + r.uniform(-.03, .03))
    return paint


# ---------------------------------------------------------------- the rigs
def masked():
    P = {'cloak': cloth((52, 44, 62), (150, 118, 58), fold=8), 'cape': cloth((40, 34, 50), (150, 118, 58), fold=7), 'hood': cloth((46, 39, 56), fold=16),
         'dark': plain((10, 8, 12)), 'coat': cloth((36, 34, 40), fold=9), 'boot': leather((44, 32, 26)), 'glove': leather((70, 50, 36)),
         'gold': metal((196, 154, 66)), 'beak': leather((104, 74, 52))}
    rig = Rig()
    rig.bone('head', None, (0, 0, 0), [box(-4, -8, -4, 8, 8, 8, 'dark')])
    rig.bone('hat', 'head', (0, 0, 0), [box(-5, -9, -5, 10, 2, 10, 'hood'), box(-5, -7, -5, 1, 8, 10, 'hood'), box(4, -7, -5, 1, 8, 10, 'hood'),
                                        box(-4, -7, 4, 8, 8, 1, 'hood'), box(-2, -8.5, 5, 4, 4, 2, 'hood')])
    for n, painter in enumerate(MASKS):
        P[f'mask{n}'] = mask(painter)
        rig.bone(f'mask_{n}', 'head', (0, 0, 0), [box(-4, -7.6, -5.2, 8, 9, 1, f'mask{n}')])
    rig.bone('beak', 'mask_1', (0, -3, -5.2), [box(-1.5, -1, -3, 3, 3, 3, 'beak'), box(-1, -.4, -6, 2, 2, 3, 'beak')], (18, 0, 0))
    rig.bone('body', None, (0, 0, 0), [box(-4, 0, -2, 8, 12, 4, 'coat')])
    rig.bone('capelet', 'body', (0, 0, 0), [box(-6, -.6, -3, 12, 6, 6, 'cape'), box(-1, .6, -3.7, 2, 2, 1, 'gold')])
    rig.bone('cloak_back', 'body', (0, 0, 2.2), [box(-5, 0, 0, 10, 21, 1, 'cloak')], (5, 0, 0))
    rig.bone('robe', 'body', (0, 10, 0), [box(-4.5, 0, -2.6, 4, 11, 1, 'cloak'), box(.5, 0, -2.6, 4, 11, 1, 'cloak'),
                                          box(-4.8, 0, -2.4, 1, 11, 5, 'cloak'), box(3.8, 0, -2.4, 1, 11, 5, 'cloak'), box(-4.5, -.5, -2.7, 9, 1, 5, 'gold')])
    arms(rig, 'coat', 'glove', 'cape')
    legs(rig, 'coat', 'boot')
    return rig, P


def arms(rig, sleeve, hand, cuff=None):
    for side, name in ((-1, 'right'), (1, 'left')):
        x = -3 if side < 0 else -1
        rig.bone(name + '_arm', None, (side * 5, 2, 0), [box(x, -2, -2, 4, 9, 4, sleeve), box(x, 7, -2, 4, 3, 4, hand)])
        if cuff: rig.bone(name + '_cuff', name + '_arm', (0, 0, 0), [box(x - .5, 3.5, -2.5, 5, 4, 5, cuff)])


def legs(rig, cloth_, boot):
    for side, name in ((-1, 'right'), (1, 'left')):
        rig.bone(name + '_leg', None, (side * 1.9, 12, 0), [box(-2, 0, -2, 4, 12, 4, cloth_)])
        rig.bone(name + '_boot', name + '_leg', (0, 0, 0), [box(-2.4, 6, -2.4, 5, 4, 5, boot), box(-2.4, 10, -3.2, 5, 2, 6, boot)])


def pirate():
    P = {'skin': skin((190, 142, 108), stubble=True), 'hand': skin((186, 138, 104)), 'shirt': None, 'vest': leather((74, 48, 34)), 'sash': cloth((150, 34, 34), fold=4),
         'trousers': cloth((64, 58, 62), fold=5), 'boot': leather((50, 36, 28)), 'bandana': cloth((160, 36, 36), fold=6), 'gold': metal((220, 172, 66)),
         'coat': cloth((96, 22, 30), (206, 162, 66), fold=7), 'collar': cloth((206, 162, 66), fold=3), 'felt': cloth((34, 28, 32), fold=20), 'felt_trim': cloth((212, 168, 70), fold=9),
         'beard': hair((46, 34, 30)), 'patch': plain((20, 16, 18)), 'plume': hair((214, 206, 192)), 'lace': cloth((226, 218, 204), fold=3), 'belt': leather((40, 28, 22)), 'bone': plain((226, 220, 200))}
    P['shirt'] = lambda i, j, w, h, face, r: shade((206, 198, 180) if (j // 3) % 2 else (56, 74, 108), 1 - .15 * j / h + r.uniform(-.05, .05))
    rig = Rig()
    rig.bone('head', None, (0, 0, 0), [box(-4, -8, -4, 8, 8, 8, 'skin')])
    rig.bone('hat', 'head', (0, 0, 0))
    rig.bone('crew_head', 'head', (0, 0, 0), [box(-4.5, -8.6, -4.5, 9, 3, 9, 'bandana'), box(-1, -7, 4.2, 2, 5, 1, 'bandana'), box(-5, -3, -1, 1, 2, 1, 'gold')])
    rig.bone('captain_head', 'head', (0, 0, 0), [box(-4.5, -9, -4.5, 9, 3, 9, 'felt'), box(-4, -11, -4, 8, 2, 8, 'felt'),
                                                 box(-4.4, -6, 3.2, 9, 8, 1, 'beard'), box(-4.4, -6, -1, 1, 6, 5, 'beard'), box(3.4, -6, -1, 1, 6, 5, 'beard'),
                                                 box(-3.5, -2.2, -4.8, 7, 5, 1, 'beard'), box(-2, 2.8, -4.7, 1, 2, 1, 'beard'), box(1, 2.8, -4.7, 1, 2, 1, 'beard'),
                                                 box(1, -5, -4.4, 3, 2, 1, 'patch')])
    rig.bone('brim_front_right', 'captain_head', (0, -7, -4), [box(-8, -3, -.5, 8, 4, 1, 'felt'), box(-8, -4, -.6, 8, 1, 1, 'felt_trim')], (0, 28, 0))
    rig.bone('brim_front_left', 'captain_head', (0, -7, -4), [box(0, -3, -.5, 8, 4, 1, 'felt'), box(0, -4, -.6, 8, 1, 1, 'felt_trim')], (0, -28, 0))
    rig.bone('brim_back', 'captain_head', (0, -7, 5), [box(-7, -3, -.5, 14, 4, 1, 'felt'), box(-7, -4, -.4, 14, 1, 1, 'felt_trim')], (-12, 0, 0))
    rig.bone('badge', 'captain_head', (0, -8.6, -5.4), [box(-1, -1, 0, 2, 2, 1, 'bone')])
    rig.bone('plume', 'captain_head', (5, -9, 1), [box(-.5, -6, -1, 1, 7, 3, 'plume')], (-35, 0, 25))
    rig.bone('body', None, (0, 0, 0), [box(-4, 0, -2, 8, 12, 4, 'shirt')])
    rig.bone('crew_body', 'body', (0, 0, 0), [box(-4.4, -.2, -2.5, 3, 10, 5, 'vest'), box(1.4, -.2, -2.5, 3, 10, 5, 'vest'), box(-4.5, 9, -2.6, 9, 2, 5, 'sash'), box(2, 11, -2.7, 2, 5, 1, 'sash')])
    rig.bone('captain_body', 'body', (0, 0, 0), [box(-4.6, -.4, -2.6, 3, 12, 5, 'coat'), box(1.6, -.4, -2.6, 3, 12, 5, 'coat'), box(-4.6, -.4, 1.6, 9, 12, 1, 'coat'),
                                                 box(-1.5, 0, -2.8, 3, 4, 1, 'lace'), box(-4.8, 9, -2.9, 9, 2, 6, 'belt'), box(-1.2, 8.8, -3.4, 2, 2, 1, 'gold'), box(-4.5, -1, -2.2, 9, 2, 5, 'collar')])
    rig.bone('tail_right', 'captain_body', (-2.4, 11, 0), [box(-2.4, 0, -2.7, 1, 10, 5, 'coat'), box(-2.4, 0, 1.6, 4, 10, 1, 'coat')], (0, 0, 4))
    rig.bone('tail_left', 'captain_body', (2.4, 11, 0), [box(1.4, 0, -2.7, 1, 10, 5, 'coat'), box(-1.6, 0, 1.6, 4, 10, 1, 'coat')], (0, 0, -4))
    arms(rig, 'shirt', 'hand')
    for side, name in ((-1, 'right'), (1, 'left')):
        x = -3 if side < 0 else -1
        rig.bone(name + '_coat_sleeve', name + '_arm', (0, 0, 0), [box(x - .4, -2.4, -2.4, 5, 8, 5, 'coat'), box(x - .8, 4.4, -2.8, 6, 3, 6, 'coat'),
                                                                 box(x - .6, -3, -2.6, 5, 1, 5, 'gold')])
    legs(rig, 'trousers', 'boot')
    return rig, P


def catacomb_shade():
    P = {'robe': cloth((26, 24, 30), ragged=12, fold=6), 'hood': cloth((30, 28, 36), fold=18), 'dark': plain((4, 3, 6)), 'sleeve': cloth((28, 26, 33), ragged=7, fold=5),
         'claw': plain((92, 88, 84)), 'eye': plain((190, 226, 255)), 'chain': metal((90, 88, 84)), 'wax': plain((206, 196, 170))}
    rig = Rig()
    rig.bone('head', None, (0, 0, -1), [box(-3.5, -7, -3, 7, 7, 6, 'dark'), box(-2.6, -4.4, -3.3, 1, 1, 1, 'eye'), box(1.6, -4.4, -3.3, 1, 1, 1, 'eye')])
    rig.bone('hat', 'head', (0, 0, 0), [box(-5, -9, -5, 10, 2, 10, 'hood'), box(-5, -7, -5, 1, 9, 10, 'hood'), box(4, -7, -5, 1, 9, 10, 'hood'), box(-4, -7, 4, 8, 9, 1, 'hood'), box(-3, -10, -3, 6, 1, 9, 'hood')])
    rig.bone('body', None, (0, 0, 0), [box(-5, 0, -3, 10, 9, 6, 'hood')])
    rig.bone('robe', 'body', (0, 8, 0), [box(-5.5, 0, -3.5, 11, 17, 7, 'robe')])
    rig.bone('veil', 'body', (0, 1, 3), [box(-6, 0, 0, 12, 22, 1, 'robe')], (10, 0, 0))
    rig.bone('chain', 'body', (0, 0, 0), [box(-4.5, 1.5, -3.6, 9, 1, 1, 'chain'), box(-1, 2.5, -4, 2, 4, 1, 'wax')])
    for side, name in ((-1, 'right'), (1, 'left')):
        x = -3 if side < 0 else -1
        rig.bone(name + '_arm', None, (side * 6, 2, 0), [box(x, -2, -2, 4, 11, 4, 'sleeve'), box(x + .5, 9, -1, 3, 3, 2, 'claw')]
                 + [box(x + .5 + k * 1.2, 12, -.5, 1, 5 - (k == 0), 1, 'claw') for k in range(3)])
        rig.bone(name + '_leg', None, (side * 1.9, 12, 0))
    return rig, P


# ---------------------------------------------------------------- files
def export(name, rig, paints, glow=None):
    cubes = [c for b in rig.bones for c in b['cubes']]
    order = sorted(cubes, key=lambda c: -(c['size'][2] + c['size'][1]))
    x = y = row = 0
    atlas, light = Image.new('RGBA', (W * S, H * S)), Image.new('RGBA', (W * S, H * S))
    for n, c in enumerate(order):
        w, h, d = c['size']
        uw, uh = 2 * (w + d), d + h
        if x + uw > W: x, y, row = 0, y + row, 0
        assert y + uh <= H, name + ': the atlas is full'
        c['uv'] = [x, y]
        for (fx, fy, fw, fh), face in (((x + d, y, w, d), 'up'), ((x + d + w, y, w, d), 'down'), ((x, y + d, d, h), 'side'), ((x + d, y + d, w, h), 'front'),
                                       ((x + d + w, y + d, d, h), 'side'), ((x + d + w + d, y + d, w, h), 'back')):
            r = random.Random(n * 31 + fx * 7 + fy)
            for j in range(fh * S):
                for i in range(fw * S):
                    color = paints[c['material']](i, j, fw * S, fh * S, face, r)
                    if color is None: continue
                    atlas.putpixel((fx * S + i, fy * S + j), tuple(color[:3]) + (255,))
                    if c['material'] == glow: light.putpixel((fx * S + i, fy * S + j), tuple(color[:3]) + (255,))
        x += uw
        row = max(row, uh)
    out = ASSETS / 'textures/entity/structures'
    out.mkdir(parents=True, exist_ok=True)
    atlas.save(out / f'{name}.png', optimize=True)
    if glow: light.save(out / f'{name}_glow.png', optimize=True)
    folder = ASSETS / 'structures'
    folder.mkdir(exist_ok=True)
    bones = []
    for b in rig.bones:
        head = json.dumps({k: v for k, v in b.items() if k != 'cubes'})[:-1]
        bones.append('    ' + head + ', "cubes": [' + ', '.join(json.dumps({k: c[k] for k in ('origin', 'size', 'uv')}) for c in b['cubes']) + ']}')
    (folder / f'{name}.rig.json').write_text('{\n  "texture_size": [%d, %d],\n  "bones": [\n' % (W, H) + ',\n'.join(bones) + '\n  ]\n}\n')
    print(name, len(cubes), 'cubes, atlas used to', y + row, 'of', H)


if __name__ == '__main__':
    export('masked_beyonder', *masked())
    export('pirate', *pirate())
    export('catacomb_shade', *catacomb_shade(), glow='eye')
