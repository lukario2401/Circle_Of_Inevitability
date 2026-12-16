"""The Death servant of the Death Uniqueness (the soul lantern): a hooded psychopomp with a bare skull for a face,
soul fire for eyes, a scythe, a small soul lamp at its belt and no legs, only a robe that trails off into tatters.

One rig, two palettes. The model (client/death/DeathServantModel) animates it; the renderer picks the palette:
  awake   the lantern is in its bearer's off hand: deep black robe, bright soul-fire trim and eyes
  sealed  the lantern is only carried: a greyed, guttering echo of the same figure

Run from any directory: python tools/model_gen/death_servant/servant.py   (Pillow required)
Writes death/death_servant.rig.json (CubeRig, Java model pixels: y down) and the atlases
textures/entity/death/servant_<palette>.png and servant_<palette>_emissive.png.
"""
import json
import math
import random
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parents[3] / 'src/main/resources/assets/circle_of_inevitability'
SIZE = 256
GLOWING = ('eye', 'soulfire', 'trim')

PALETTES = {
    'awake': dict(robe=(24, 24, 34), robe_dark=(14, 14, 22), robe_hem=(30, 30, 44), trim=(70, 200, 215),
                  bone=(214, 208, 190), bone_dark=(150, 142, 128), socket=(8, 8, 12), eye=(150, 248, 255),
                  soulfire=(80, 225, 245), iron=(70, 72, 80), shaft=(34, 28, 30), blade=(150, 165, 175),
                  edge=(190, 245, 255), chain=(90, 92, 104)),
    'sealed': dict(robe=(36, 36, 40), robe_dark=(24, 24, 28), robe_hem=(44, 44, 50), trim=(64, 96, 104),
                   bone=(162, 160, 152), bone_dark=(112, 110, 102), socket=(6, 6, 8), eye=(80, 130, 140),
                   soulfire=(56, 106, 116), iron=(60, 60, 64), shaft=(30, 26, 28), blade=(110, 115, 120),
                   edge=(132, 152, 158), chain=(70, 70, 78)),
}


def box(x, y, z, w, h, d, material):
    return dict(origin=[x, y, z], size=[w, h, d], material=material)


class Rig:
    def __init__(self):
        self.bones = []

    def bone(self, name, parent, pivot, cubes, rotation=(0, 0, 0)):
        self.bones.append(dict(name=name, parent=parent, pivot=list(pivot), rotation=list(rotation), cubes=cubes))


def servant():
    rig = Rig()
    # ---- the robe: a torso, a heavy mantle, a belt of chain with a soul lamp, and a trailing skirt in three pieces
    rig.bone('body', None, (0, 0, 0), [box(-4.5, 0, -2.5, 9, 12, 5, 'robe'),
                                        box(-1, 0.5, -2.8, 2, 11, 1, 'trim'),             # soul-thread seam
                                        box(-5, 8, -3, 10, 2, 6, 'chain')])                 # belt of chain
    rig.bone('lamp', 'body', (3.5, 9.5, -3), [box(-1, 0, -1, 2, 1, 2, 'iron'),
                                              box(-1, 1, -1, 2, 3, 2, 'soulfire'),
                                              box(-1.5, 4, -1.5, 3, 1, 3, 'iron')])
    rig.bone('mantle', 'body', (0, 0, 0), [box(-6, -0.5, -3.5, 12, 4, 7, 'robe_dark'),
                                           box(-6, 3, -3.5, 12, 1, 7, 'trim')])
    rig.bone('tail1', 'body', (0, 12, 0), [box(-4, 0, -2.3, 8, 5, 5, 'robe')])
    rig.bone('tail2', 'tail1', (0, 5, 0), [box(-3, 0, -1.8, 6, 5, 4, 'robe')])
    rig.bone('tail3', 'tail2', (0, 5, 0), [box(-2, 0, -1.3, 4, 5, 3, 'robe_hem')])
    # ---- the head: a skull with burning eyes, under a deep hood
    rig.bone('head', None, (0, 0, 0), [box(-3.5, -7.5, -3.5, 7, 7, 7, 'bone'),
                                        box(-3, -5, -3.7, 2, 2, 1, 'socket'),
                                        box(1, -5, -3.7, 2, 2, 1, 'socket'),
                                        box(-2.5, -1.5, -3.8, 5, 2, 1, 'bone_dark')])       # teeth
    rig.bone('eyes', 'head', (0, 0, 0), [box(-2.5, -4.5, -3.9, 1, 1, 1, 'eye'), box(1.5, -4.5, -3.9, 1, 1, 1, 'eye')])
    rig.bone('hood', 'head', (0, 0, 0), [box(-5, -9, -5, 10, 1, 10, 'robe_dark'),
                                         box(-5, -8, -5, 1, 8, 10, 'robe'),
                                         box(4, -8, -5, 1, 8, 10, 'robe'),
                                         box(-4, -8, 4, 8, 8, 1, 'robe'),
                                         box(-4, -8.5, -5.5, 8, 1, 1, 'trim'),              # glowing hood rim
                                         box(-2, -10.5, 1.5, 4, 2, 4, 'robe_dark')])        # hood peak
    # ---- arms: wide sleeves, glowing cuffs, bony hands
    for side, name in ((-1, 'right'), (1, 'left')):
        out = -2.5 if side < 0 else -1.5
        rig.bone(name + '_arm', None, (side * 6, 1, 0), [box(out, -1.5, -2.5, 4, 9, 5, 'robe'),
                                                         box(out - .5, 6, -3, 5, 2, 6, 'trim'),
                                                         box(-1.5, 8, -1.5, 3, 3, 3, 'bone')])
    # ---- the scythe, held upright in the right hand (the hand is at y 9.5 of the arm)
    rig.bone('scythe', 'right_arm', (0, 9.5, 0), [box(-0.5, -16, -0.5, 1, 30, 1, 'shaft'),
                                                  box(-1, -16, -1, 2, 1, 2, 'iron'),
                                                  box(-0.5, -17, -14, 1, 2, 14, 'blade'),
                                                  box(-0.5, -15, -13, 1, 1, 12, 'edge'),
                                                  box(-0.5, -16, -15, 1, 4, 1, 'edge'),
                                                  box(-0.5, 14, -0.5, 1, 1, 1, 'soulfire')])
    return rig


def paint_face(img, rect, mat, pal, face, seed):
    x0, y0, w, h = rect
    rnd = random.Random(seed)
    base = pal[mat]
    light = {'up': 1.12, 'down': .7, 'front': 1.0, 'back': .9, 'side': .94}[face]
    for j in range(h):
        for i in range(w):
            t = j / max(1, h - 1)
            n = rnd.uniform(-1, 1)
            c = [v * light for v in base]
            a = 255
            if mat in ('robe', 'robe_dark', 'robe_hem'):
                c = [v * (1 - .25 * t + .1 * n) for v in c]
                if (i + seed) % 3 == 0:
                    c = [v * .8 for v in c]                                        # folds
                if (i * 5 + j * 3 + seed) % 29 == 0:
                    c = [v * .7 + s * .3 for v, s in zip(c, pal['trim'])]          # a stray soul thread
                if mat == 'robe_hem' and face in ('front', 'back', 'side') and j >= h - 3 \
                        and rnd.random() < (.5 if j == h - 1 else .2):
                    a = 0                                                          # tattered hem
            elif mat in ('bone', 'bone_dark'):
                c = [v * (1.05 - .15 * t + .05 * n) for v in c]
                if rnd.random() < .06:
                    c = [v * .75 for v in c]                                       # cracks
            elif mat == 'socket':
                c = [v + 3 * n for v in c]
            elif mat in ('eye', 'soulfire'):
                c = [min(255, v * (1.1 - .2 * t) + 20 * (j == 0)) for v in pal[mat]]
            elif mat == 'trim':
                c = [v * (1 + .08 * n) for v in pal[mat]]
            elif mat in ('iron', 'chain'):
                c = [v * (1.1 - .2 * t + .05 * n) for v in c]
                if mat == 'chain' and (i + j) % 2 == 0:
                    c = [v * .7 for v in c]                                        # links
            elif mat == 'shaft':
                c = [v * (1 + .1 * n - .12 * (j % 3 == 0)) for v in c]
            elif mat == 'blade':
                c = [v * (1.1 - .2 * (i % 2) + .05 * n) for v in c]
            elif mat == 'edge':
                c = [v * (1 + .05 * n) for v in pal[mat]]
            img.putpixel((x0 + i, y0 + j), tuple(max(0, min(255, int(v))) for v in c) + (a,))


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
    out_tex = ASSETS / 'textures/entity/death'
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
                if mat in GLOWING:
                    paint_face(glow, rect, mat, pal, face, n)
        atlas.save(out_tex / f'servant_{name}.png', optimize=True)
        glow.save(out_tex / f'servant_{name}_emissive.png', optimize=True)
    out = ASSETS / 'death'
    out.mkdir(exist_ok=True)
    bones = []
    for bone in rig.bones:
        header = {k: v for k, v in bone.items() if k != 'cubes'}
        cubes = ',\n'.join('        ' + json.dumps({k: v for k, v in c.items() if k != 'material'} | {'material': c['material']})
                           for c in bone['cubes'])
        bones.append('    ' + json.dumps(header)[:-1] + ', "cubes": [\n' + cubes + '\n    ]}')
    (out / 'death_servant.rig.json').write_text('{\n  "texture_size": [%d, %d],\n  "bones": [\n' % (SIZE, SIZE // 2)
                                                + ',\n'.join(bones) + '\n  ]\n}\n')
    print(out / 'death_servant.rig.json', sum(len(b['cubes']) for b in rig.bones), 'cubes')


if __name__ == '__main__':
    export(servant())
