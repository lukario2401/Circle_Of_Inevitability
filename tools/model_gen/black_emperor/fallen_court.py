"""The Fallen Court of the Black Emperor uniqueness: corrupted courtiers who climb out of the ground to demand tribute.

One rig for every rank; the model (client/uniqueness/FallenCourtModel) shows or hides bones by rank:
  0 Barbarian  horns, a fur mantle, a loincloth, a studded club
  1 Lawyer     a powdered wig, a long black robe with white bands, a ledger and a gavel
  2 Briber     a top hat, a violet coat with tails and gold trim, a fat purse and a coin between the fingers
  3 Earl       a gold circlet, a ruff, a doublet, gold epaulettes, a cape and a rapier
  4 Emperor    the Earl's clothes with a great uneven crown, a long imperial cape and a sceptre (drawn larger)
Their skin is ashen and veined with violet (the corruption), their eyes burn gold (an emissive layer).
Every foot is ONE cube.

Run from any directory: python tools/model_gen/black_emperor/fallen_court.py   (Pillow required)
Writes black_emperor/fallen_court.rig.json (CubeRig: Java model pixels, y down, feet at y 24) and the atlases
textures/entity/black_emperor/<palette>.png and <palette>_emissive.png (court, emperor).
"""
import json
import math
import random
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parents[3] / 'src/main/resources/assets/circle_of_inevitability'
SIZE = 256

PALETTES = {
    'court': dict(skin=(118, 106, 122), vein=(120, 52, 160), eye=(255, 204, 80), mouth=(40, 20, 40),
                  fur=(92, 70, 52), leather=(70, 48, 34), wood=(84, 58, 36), iron=(96, 96, 104),
                  robe=(22, 20, 28), white=(214, 210, 200), wig=(200, 196, 190), coat=(78, 30, 104),
                  gold=(208, 160, 62), trim=(236, 196, 96), velvet=(64, 18, 70), blade=(176, 180, 190),
                  hose=(34, 28, 40), boot=(30, 22, 22), paper=(226, 214, 180), gem=(168, 92, 232)),
    'emperor': dict(skin=(96, 84, 104), vein=(170, 70, 220), eye=(255, 236, 150), mouth=(30, 10, 30),
                    fur=(92, 70, 52), leather=(70, 48, 34), wood=(84, 58, 36), iron=(96, 96, 104),
                    robe=(16, 12, 22), white=(226, 220, 206), wig=(200, 196, 190), coat=(90, 24, 120),
                    gold=(232, 182, 70), trim=(255, 222, 130), velvet=(96, 16, 110), blade=(200, 200, 214),
                    hose=(26, 20, 32), boot=(22, 16, 20), paper=(226, 214, 180), gem=(196, 120, 255)),
}


def box(x, y, z, w, h, d, material):
    return dict(origin=[x, y, z], size=[w, h, d], material=material)


class Rig:
    def __init__(self):
        self.bones = []

    def bone(self, name, parent, pivot, cubes, rotation=(0, 0, 0)):
        self.bones.append(dict(name=name, parent=parent, pivot=list(pivot), rotation=list(rotation), cubes=cubes))


def court():
    rig = Rig()
    # ---- the body under the clothes
    rig.bone('body', None, (0, 0, 0), [box(-4, 0, -2, 8, 12, 4, 'skin')])
    rig.bone('head', None, (0, 0, 0), [box(-4, -8, -4, 8, 8, 8, 'skin'),
                                        box(-2, -2.5, -4.2, 4, 1, 1, 'mouth')])
    rig.bone('eyes', 'head', (0, 0, 0), [box(-3, -5, -4.25, 2, 1, 1, 'eye'), box(1, -5, -4.25, 2, 1, 1, 'eye')])
    for side, name in ((-1, 'right'), (1, 'left')):
        out = -3 if side < 0 else -1
        rig.bone(name + '_arm', None, (side * 5, 2, 0), [box(out, -2, -2, 4, 12, 4, 'skin')])
        rig.bone(name + '_leg', None, (side * 1.9, 12, 0), [box(-2, 0, -2, 4, 12, 4, 'hose'),
                                                            box(-2.3, 9, -3, 4.6, 3, 5.3, 'boot')])   # foot: one cube
    # ---- 0 Barbarian
    rig.bone('fur_mantle', 'body', (0, 0, 0), [box(-5.5, -1, -3, 11, 4, 6, 'fur'), box(-4.5, 3, -2.6, 9, 2, 5.2, 'fur')])
    rig.bone('loincloth', 'body', (0, 10, 0), [box(-4.5, 0, -2.6, 9, 2, 5.2, 'leather'),
                                               box(-2.5, 2, -2.8, 5, 6, 1, 'leather'), box(-2.5, 2, 1.8, 5, 5, 1, 'leather')])
    rig.bone('horns', 'head', (0, 0, 0), [box(-6, -9, -1, 2, 2, 2, 'wig'), box(-7, -11, -1, 1.5, 2.5, 1.5, 'wig'),
                                          box(4, -9, -1, 2, 2, 2, 'wig'), box(5.5, -11, -1, 1.5, 2.5, 1.5, 'wig')])
    for name in ('right', 'left'):
        out = -3 if name == 'right' else -1
        rig.bone(name + '_wraps', name + '_arm', (0, 0, 0), [box(out - .4, 5, -2.4, 4.8, 4, 4.8, 'leather')])
    rig.bone('club', 'right_arm', (-1, 9.5, 0), [box(-.75, -.75, -10, 1.5, 1.5, 12, 'wood'),
                                                 box(-1.75, -1.75, -14, 3.5, 3.5, 5, 'wood'),
                                                 box(-2, -.5, -13, 4, 1, 1, 'iron'), box(-.5, -2, -12, 1, 4, 1, 'iron')])
    # ---- 1 Lawyer
    rig.bone('robe', 'body', (0, 0, 0), [box(-4.5, -.3, -2.5, 9, 12.3, 5, 'robe'),
                                         box(-1.5, 0, -2.8, 1.2, 4, .5, 'white'), box(.3, 0, -2.8, 1.2, 4, .5, 'white')])
    rig.bone('robe_skirt', 'body', (0, 12, 0), [box(-4.7, 0, -2.7, 9.4, 9, 5.4, 'robe')])
    rig.bone('wig', 'head', (0, 0, 0), [box(-4.5, -8.6, -4.5, 9, 2, 9, 'wig'),
                                        box(-5.5, -7, -3.5, 2, 5, 7, 'wig'), box(3.5, -7, -3.5, 2, 5, 7, 'wig'),
                                        box(-1.5, -6, 4, 3, 5, 2, 'wig')])
    for name in ('right', 'left'):
        out = -3 if name == 'right' else -1
        rig.bone(name + '_sleeve', name + '_arm', (0, 0, 0), [box(out - .4, -2.3, -2.4, 4.8, 10, 4.8, 'robe')])
    rig.bone('ledger', 'left_arm', (1, 9.5, 0), [box(-.5, -1, -3, 1.5, 6, 5, 'leather'), box(-.3, -.6, -2.6, 1.2, 5.2, 4.4, 'paper')])
    rig.bone('gavel', 'right_arm', (-1, 9.5, 0), [box(-.5, -.5, -6, 1, 1, 7, 'wood'),
                                                  box(-1.5, -1.5, -9, 3, 3, 4, 'robe'), box(-1.6, -1.6, -8, 3.2, 3.2, 1, 'gold')])
    # ---- 2 Briber
    rig.bone('coat', 'body', (0, 0, 0), [box(-4.5, -.3, -2.6, 9, 12, 5.2, 'coat'),
                                         box(-.5, -.3, -2.9, 1, 12, .5, 'trim'),
                                         box(-4.6, 9.5, -2.8, 9.2, 1, 5.6, 'leather')])
    rig.bone('coat_tails', 'body', (0, 11, 2), [box(-4, 0, 0, 3.6, 8, .8, 'coat'), box(.4, 0, 0, 3.6, 8, .8, 'coat')], (8, 0, 0))
    rig.bone('tophat', 'head', (0, -8, 0), [box(-5.5, -1, -5.5, 11, 1, 11, 'robe'), box(-3.5, -8, -3.5, 7, 7, 7, 'robe'),
                                            box(-3.6, -2.5, -3.6, 7.2, 1.2, 7.2, 'gold')])
    rig.bone('purse', 'body', (3, 10, -2.8), [box(-1.5, 0, -1.5, 3, 3.5, 2.5, 'gold'), box(-.5, -.8, -1, 1, .8, 1.5, 'leather')])
    for name in ('right', 'left'):
        out = -3 if name == 'right' else -1
        rig.bone(name + '_cuff', name + '_arm', (0, 0, 0), [box(out - .4, -2.3, -2.4, 4.8, 8, 4.8, 'coat'),
                                                             box(out - .5, 5.5, -2.5, 5, 1.5, 5, 'trim')])
    rig.bone('coin', 'right_arm', (-1, 10, -1), [box(-1.5, -1.5, -.3, 3, 3, .6, 'trim')])
    # ---- 3 Earl (4 Emperor wears the same clothes)
    rig.bone('doublet', 'body', (0, 0, 0), [box(-4.5, -.3, -2.6, 9, 12, 5.2, 'robe'),
                                            box(-3, .5, -2.9, 6, 9, .5, 'gold'), box(-2, 1, -3.1, 4, 8, .4, 'robe'),
                                            box(-4.6, 9.5, -2.8, 9.2, 1, 5.6, 'gold')])
    rig.bone('ruff', 'body', (0, 0, 0), [box(-5, -1.5, -3, 10, 2, 6, 'white')])
    rig.bone('cape', 'body', (0, .5, 2.6), [box(-5, 0, 0, 10, 19, 1, 'velvet'), box(-5.5, -.8, -.6, 11, 2, 2, 'gold')], (8, 0, 0))
    for name, side in (('right', -1), ('left', 1)):
        px = -4.5 if side < 0 else -1.5
        rig.bone(name + '_epaulette', name + '_arm', (0, 0, 0), [box(px, -2.8, -2.6, 6, 2, 5.2, 'gold'),
                                                                   box(px + .5, -1, -2.4, 5, 1.2, 4.8, 'trim')])
        out = -3 if name == 'right' else -1
        rig.bone(name + '_glove', name + '_arm', (0, 0, 0), [box(out - .3, 6, -2.3, 4.6, 4.2, 4.6, 'white')])
    rig.bone('circlet', 'head', (0, -8, 0), [box(-4.6, -.2, -4.6, 9.2, 1, 9.2, 'gold'), box(-.6, -1.4, -4.9, 1.2, 1.2, .5, 'gem')])
    rig.bone('rapier', 'right_arm', (-1, 9.5, 0), [box(-.5, -.5, -1, 1, 1, 3, 'leather'), box(-2, -1.5, -1.5, 4, 3, .6, 'gold'),
                                                   box(-.25, -.25, -16, .5, .5, 15, 'blade')])
    # ---- 4 Emperor
    crown = [box(-5, -2, -5, 10, 2.5, 10, 'robe'), box(-5.2, .2, -5.2, 10.4, .5, 10.4, 'gold'), box(-5.2, -2.3, -5.2, 10.4, .5, 10.4, 'gold')]
    for x, z, h in ((-4.5, -4.5, 4), (4.5, -4.5, 3), (-4.5, 4.5, 3.5), (4.5, 4.5, 4.5), (0, -5, 6), (-4.7, 0, 2.5), (4.7, 0, 2), (0, 4.7, 3)):
        crown += [box(x - .7, -2.3 - h * .6, z - .4, 1.4, h * .6, .8, 'gold'), box(x - .3, -2.3 - h, z - .3, .6, h * .4, .6, 'trim')]
    crown += [box(-.8, -4.5, -5.6, 1.6, 1.6, .6, 'gem')]
    rig.bone('emperor_crown', 'head', (0, -8, 0), crown)
    rig.bone('emperor_cape', 'body', (0, .5, 2.6), [box(-6, 0, 0, 12, 23, 1, 'velvet'), box(-6, 20, -.1, 12, 3, 1.2, 'gold'),
                                                    box(-6.5, -1, -.8, 13, 2.5, 2.5, 'fur')], (6, 0, 0))
    rig.bone('scepter', 'right_arm', (-1, 9.5, 0), [box(-.5, -.5, -14, 1, 1, 16, 'gold'), box(-1.5, -1.5, -17, 3, 3, 3, 'robe'),
                                                    box(-1, -1, -18.5, 2, 2, 2, 'gem'), box(-1.2, -1.2, -13.5, 2.4, 2.4, .8, 'trim')])
    return rig


def paint_face(img, rect, mat, pal, face, seed):
    x0, y0, w, h = rect
    rnd = random.Random(seed)
    base = pal[mat]
    light = {'up': 1.12, 'down': .72, 'front': 1.0, 'back': .9, 'side': .94}[face]
    for j in range(h):
        for i in range(w):
            t = j / max(1, h - 1)
            n = rnd.uniform(-1, 1)
            c = [v * light for v in base]
            if mat == 'skin':
                c = [v * (1 + .12 * n) for v in c]
                if (i * 5 + j * 3 + seed) % 19 == 0 or ((i + seed) % 7 == 0 and (j + i // 2) % 4 == 0):
                    c = list(pal['vein'])                                  # the corruption under the skin
            elif mat in ('robe', 'coat', 'velvet'):
                c = [v * (1 - .25 * t + .07 * n) for v in c]
                if (i + seed) % 4 == 0:
                    c = [v * .8 for v in c]                                # folds
            elif mat in ('gold', 'trim'):
                c = [v * (1.18 - .3 * t + .05 * n) for v in c]
                if (i + 2 * j) % 6 == 0:
                    c = [min(255, v * 1.2) for v in c]
            elif mat == 'fur':
                c = [v * (1 + .25 * n - .2 * ((i + j) % 3 == 0)) for v in c]
            elif mat in ('wig', 'white', 'paper'):
                c = [v * (1 + .06 * n - .12 * ((i * 2 + j) % 5 == 0)) for v in c]
            elif mat == 'blade':
                c = [v * (1.1 - .15 * (i % 2) + .04 * n) for v in c]
            elif mat == 'gem':
                c = [min(255, v * (1.25 - .4 * t)) for v in c]
            elif mat == 'eye':
                c = list(pal['eye'])
            else:
                c = [v * (1 + .1 * n) for v in c]
            img.putpixel((x0 + i, y0 + j), tuple(max(0, min(255, int(v))) for v in c) + (255,))


def export(rig):
    cubes = [c for bone in rig.bones for c in bone['cubes']]
    dims = {id(c): tuple(int(math.ceil(v)) for v in c['size']) for c in cubes}
    order = sorted(cubes, key=lambda c: -(dims[id(c)][2] + dims[id(c)][1]))
    x = y = row = 0
    layout = []
    for cube in order:
        w, h, d = dims[id(cube)]
        uw, uh = 2 * (w + d), d + h
        if x + uw > SIZE:
            x, y, row = 0, y + row + 1, 0
        assert y + uh <= SIZE // 2, 'atlas full'
        cube['uv'] = [x, y]
        layout.append((cube, x, y, w, h, d))
        x += uw + 1
        row = max(row, uh)
    out_tex = ASSETS / 'textures/entity/black_emperor'
    out_tex.mkdir(parents=True, exist_ok=True)
    for name, pal in PALETTES.items():
        atlas = Image.new('RGBA', (SIZE, SIZE // 2))
        glow = Image.new('RGBA', (SIZE, SIZE // 2))
        for n, (cube, x, y, w, h, d) in enumerate(layout):
            mat = cube['material']
            faces = [((x + d, y, w, d), 'up'), ((x + d + w, y, w, d), 'down'),
                     ((x, y + d, d, h), 'side'), ((x + d, y + d, w, h), 'front'),
                     ((x + d + w, y + d, d, h), 'side'), ((x + d + w + d, y + d, w, h), 'back')]
            for rect, face in faces:
                paint_face(atlas, rect, mat, pal, face, n * 31 + rect[0] + rect[1])
                if mat in ('eye', 'gem'):
                    paint_face(glow, rect, mat, pal, face, n)
        atlas.save(out_tex / f'{name}.png', optimize=True)
        glow.save(out_tex / f'{name}_emissive.png', optimize=True)
    out = ASSETS / 'black_emperor'
    out.mkdir(exist_ok=True)
    bones = []
    for bone in rig.bones:
        header = {k: v for k, v in bone.items() if k != 'cubes'}
        cubes = ',\n'.join('        ' + json.dumps({k: v for k, v in c.items() if k != 'material'} | {'material': c['material']})
                           for c in bone['cubes'])
        bones.append('    ' + json.dumps(header)[:-1] + ', "cubes": [\n' + cubes + '\n    ]}')
    (out / 'fallen_court.rig.json').write_text('{\n  "texture_size": [%d, %d],\n  "bones": [\n' % (SIZE, SIZE // 2)
                                               + ',\n'.join(bones) + '\n  ]\n}\n')
    print(out / 'fallen_court.rig.json', sum(len(b['cubes']) for b in rig.bones), 'cubes')


if __name__ == '__main__':
    export(court())
