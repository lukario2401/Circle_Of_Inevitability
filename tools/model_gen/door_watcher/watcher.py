"""The Watcher of Someone Is Watching (the Door Uniqueness): something from beyond the starry sky, looking through.

A door of starlight hanging in the air, a little taller than a player. Two posts and a lintel of deep indigo stone,
carved with glowing runes and edged in pale gold, a keyhole plaque on the lintel and a star finial on each top corner.
Its two leaves (dark indigo, inlaid with gold stars) swing open toward whoever it watches. Behind them is no room
but the starry sky: a field of stars on deep blue and violet, four small eyes opening in it, and in the middle one
great eye, a pale blue-white almond with a gold-and-indigo iris and a slit pupil, that turns to follow its bearer and
sometimes blinks. Five star-worm tendrils hang from its threshold, glowing at the tips; three Worms of Star circle it,
and a ring of star motes turns slowly behind the frame.

Run from any directory: python tools/model_gen/door_watcher/watcher.py   (Pillow required)
Writes door/door_watcher.rig.json (CubeRig, Java model pixels: y down, the front is -z, y=24 is the ground) and the
atlases textures/entity/door/watcher.png and watcher_emissive.png, painted at DENSITY texels per model pixel and
stored at STORE (as the Death servant's generator does). Preview: python tools/model_gen/door_watcher/preview.py

Bones DoorWatcherModel moves by name: door (bob), leaf_l / leaf_r (open), eye, iris (look), lids (blink),
eye_small0..3, tendril0..4 with tendril<k>_1/_2, worm0..2, halo.
"""
import json
import math
import random
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parents[3] / 'src/main/resources/assets/circle_of_inevitability'
LAYOUT = (256, 128)
DENSITY = 2
STORE = 4
GLOWING = ('void', 'sclera', 'iris', 'star', 'worm', 'rune', 'tip')

# The Door pathway's colours: starlight pale blue-white and gold, on deep indigo (pathway colour 0x9DB4FF).
PAL = dict(frame=(42, 36, 84), frame_dark=(24, 20, 52), gold=(214, 178, 92), gold_dark=(140, 108, 50),
           rune=(157, 180, 255), leaf=(30, 26, 64), leaf_dark=(18, 15, 40),
           void=(6, 8, 26), nebula=(48, 24, 92), nebula_b=(20, 46, 98), star=(240, 244, 255), star_gold=(255, 226, 150),
           sclera=(150, 162, 200), vein=(150, 120, 70), iris=(190, 130, 30), iris_dark=(46, 30, 120),
           pupil=(4, 4, 12), lid=(40, 34, 82), lash=(10, 8, 26),
           tendril=(36, 44, 104), tendril_dark=(18, 22, 60), tip=(170, 200, 255), worm=(176, 232, 255))

LIGHT = {'up': 1.1, 'down': .72, 'front': 1.0, 'back': .9, 'side': .9}


def box(x, y, z, w, h, d, material, art=None):
    cube = dict(origin=[x, y, z], size=[w, h, d], material=material)
    if art:
        cube['art'] = art
    return cube


class Rig:
    def __init__(self):
        self.bones = []

    def bone(self, name, parent, pivot, cubes, rotation=(0, 0, 0)):
        self.bones.append(dict(name=name, parent=parent, pivot=list(pivot), rotation=list(rotation), cubes=cubes))


TOP, BOT, IN = -18, 8, 7            # the doorway: its top and bottom (model y) and half its width


def watcher():
    rig = Rig()
    H = BOT - TOP
    mid = (TOP + BOT) / 2
    # ---- the frame: two posts, a lintel and a threshold of indigo stone, runes carved down the posts
    rig.bone('door', None, (0, 0, 0), [
        box(-IN - 2, TOP, -1, 2, H, 2, 'frame', 'runes'),                 # the left post
        box(IN, TOP, -1, 2, H, 2, 'frame', 'runes'),                      # the right post
        box(-IN - 3.5, TOP - 3, -1.5, 2 * IN + 7, 3, 3, 'frame', 'lintel'),     # the lintel
        box(-IN - 3.5, BOT, -1.5, 2 * IN + 7, 2, 3, 'frame', 'threshold'),       # the threshold
        box(-IN - 2.5, TOP, -1.3, 0.5, H, 2.6, 'gold'),                    # gold edging outside the posts
        box(IN + 2, TOP, -1.3, 0.5, H, 2.6, 'gold'),
        box(-IN - 4, TOP - 3.5, -1.75, 2 * IN + 8, 0.5, 3.5, 'gold'),        # a gold cornice over the lintel
        box(-IN - 4, BOT + 2, -1.75, 2 * IN + 8, 0.5, 3.5, 'gold'),          # and a gold step under the threshold
        box(-2, TOP - 6, -2, 4, 3, 1, 'gold', 'keyhole'),                  # the keyhole plaque, standing on the lintel
        box(-IN, TOP, 0.6, 2 * IN, H, 0.5, 'void', 'stars'),               # the starry sky behind the doors
    ])
    for side, x in (('l', -IN - 3), ('r', IN + 3)):                       # star finials on the top corners
        rig.bone('star_' + side, 'door', (x, TOP - 4.5, 0), [box(-1, -1, -1, 2, 2, 2, 'star'),
                                                             box(-0.5, -2, -0.5, 1, 1, 1, 'star')], (0, 0, 45))
    # ---- the two leaves, hinged on the posts; they swing toward whoever it watches
    rig.bone('leaf_l', 'door', (-IN, TOP, -1.25), [box(0, 0, -0.5, IN, H, 1, 'leaf', 'leaf_l')])
    rig.bone('leaf_r', 'door', (IN, TOP, -1.25), [box(-IN, 0, -0.5, IN, H, 1, 'leaf', 'leaf_r')])
    # ---- the great eye in the doorway: almond, iris, a closed lid for blinking
    rig.bone('eye', 'door', (0, mid, 0.2), [box(-5, -3, -0.4, 10, 6, 0.6, 'sclera', 'almond')])
    rig.bone('iris', 'eye', (0, 0, -0.45), [box(-2.25, -2.25, -0.2, 4.5, 4.5, 0.3, 'iris', 'iris')])
    rig.bone('lids', 'eye', (0, 0, -0.7), [box(-5.25, -3.25, -0.2, 10.5, 6.5, 0.3, 'lid', 'closed')])
    # ---- four small eyes open in the stars
    for k, (x, y) in enumerate(((-4, TOP + 3), (3.75, TOP + 6.5), (-3.5, BOT - 6), (4, BOT - 2.5))):
        rig.bone(f'eye_small{k}', 'door', (x, y, 0.45), [box(-1.25, -0.75, -0.15, 2.5, 1.5, 0.2, 'sclera', 'small_eye')])
    # ---- five star-worm tendrils hang from the threshold, three segments each, glowing at the tip
    for k, x in enumerate((-6, -3, 0, 3, 6)):
        length = (3.5, 4, 4.5, 4, 3.5)[k]
        rig.bone(f'tendril{k}', 'door', (x, BOT + 2.5, 0), [box(-0.7, 0, -0.7, 1.4, length, 1.4, 'tendril')])
        rig.bone(f'tendril{k}_1', f'tendril{k}', (0, length, 0), [box(-0.5, 0, -0.5, 1, length, 1, 'tendril')])
        rig.bone(f'tendril{k}_2', f'tendril{k}_1', (0, length, 0), [box(-0.35, 0, -0.35, 0.7, length * .7, 0.7, 'tendril'),
                                                                   box(-0.5, length * .7, -0.5, 1, 1, 1, 'tip')])
    # ---- three Worms of Star, little glowing crescents, that the model sends circling it
    for k in range(3):
        rig.bone(f'worm{k}', None, (0, mid, 0), [box(-1.25, -0.5, -0.5, 2.5, 1, 1, 'worm'),
                                                box(1.25, -1.25, -0.5, 1, 1, 1, 'worm'),
                                                box(-2.25, -1.25, -0.5, 1, 1, 1, 'worm'),
                                                box(1.75, -2.25, -0.35, 0.7, 1, 0.7, 'worm'),
                                                box(-2.45, -2.25, -0.35, 0.7, 1, 0.7, 'worm')])
    # ---- a ring of star motes behind the frame, turning slowly
    motes = []
    for k in range(10):
        a = k / 10 * math.tau
        r = 16 if k % 2 == 0 else 14.5
        s = 1 if k % 2 == 0 else .6
        motes.append(box(math.cos(a) * r - s / 2, math.sin(a) * r - s / 2, -s / 2, s, s, s, 'star'))
    rig.bone('halo', 'door', (0, mid, 2.5), motes)
    return rig


# ----------------------------------------------------------------------------------------------------------- paint

def clamp(c):
    return tuple(max(0, min(255, int(round(v)))) for v in c)


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def scale(c, f):
    return tuple(v * f for v in c)


def lens(u, v, fat=1.0):
    """Inside an almond (an eye's outline) across a face: u, v run 0..1."""
    return abs(v - .5) < .5 * fat * (1 - (2 * abs(u - .5)) ** 2)


def paint_face(cube, face, W, H, rnd, glow):
    """One face of a cube as a W x H list of RGBA rows. glow: only the glowing parts, the rest transparent."""
    mat, art = cube['material'], cube.get('art')
    out = [[(0, 0, 0, 0)] * W for _ in range(H)]
    shade = LIGHT[face]
    D = DENSITY
    for j in range(H):
        for i in range(W):
            u, v = (i + .5) / W, (j + .5) / H
            n = rnd.uniform(-1, 1)
            a = 255
            lit = mat in GLOWING
            c = PAL.get(mat, (255, 0, 255))
            if mat == 'frame':
                c = scale(PAL['frame'], 1.05 - .15 * v + .06 * n)
                if rnd.random() < .06:
                    c = scale(c, .75)                                                     # pits in the stone
                if (j // D) % 6 == 0 and art in ('runes',):
                    c = mix(c, PAL['frame_dark'], .5)                                     # courses of stone
                if art == 'runes' and face in ('front', 'back') and .25 < u < .75 and (j // D) % 6 in (2, 3, 4):
                    glyph = (j // D * 7 + i * 3 + int(cube['origin'][0])) % 5
                    if glyph in (0, 2) or (glyph == 3 and (j // D) % 6 == 3):
                        c, lit = mix(PAL['rune'], PAL['star'], .25 * (j % 2)), True       # carved, glowing runes
                if art == 'lintel' and face == 'front' and .2 < v < .8:
                    k = int(u * 19)
                    if k % 3 == 1 and abs(v - .5) < .2:
                        c, lit = PAL['rune'], True                                        # a row of runes
                    elif (k + j) % 7 == 0:
                        c = mix(c, PAL['gold'], .4)
                if art == 'threshold' and face == 'up':
                    c = scale(c, .85 + .15 * ((i // D) % 2))
            elif mat == 'gold':
                c = scale(mix(PAL['gold'], PAL['gold_dark'], .4 * v + .2 * (i % 2)), 1 + .05 * n)
                if art == 'keyhole' and face == 'front':
                    if math.hypot(u - .5, (v - .38) * 1.2) < .13 or (abs(u - .5) < .06 and .38 < v < .78):
                        c, lit = PAL['rune'], True                                        # light through the keyhole
                    elif abs(u - .5) > .4 or abs(v - .5) > .4:
                        c = scale(c, 1.2)
            elif mat == 'leaf':
                c = scale(PAL['leaf'], 1.04 - .1 * v + .05 * n)
                edge = min(i, W - 1 - i, j, H - 1 - j)
                if face in ('front', 'back'):
                    if edge < D:
                        c = mix(PAL['gold_dark'], PAL['gold'], .4 + .1 * n)               # a gold border
                    elif edge < D * 2:
                        c = PAL['leaf_dark']                                              # a sunk panel
                    elif (j // D) % 9 == 4:
                        c = mix(c, PAL['gold_dark'], .5)                                  # gold cross-bands
                    elif rnd.random() < .035:
                        c, lit = mix(PAL['star_gold'], PAL['star'], rnd.random()), True    # inlaid stars
                    inner = (i < W * .3) if art == 'leaf_r' else (i > W * .7)
                    if face == 'front' and inner and .48 < v < .56 and abs(u - (.15 if art == 'leaf_r' else .85)) < .12:
                        c = PAL['gold']                                                   # the handles
            elif mat == 'void':
                # deep blue and violet clouds with stars scattered through them
                cloud = .5 + .5 * math.sin(u * 7.3 + v * 11.1) * math.sin(v * 5.7 - u * 3.1)
                c = mix(mix(PAL['void'], PAL['nebula'], cloud * .7), PAL['nebula_b'], (1 - cloud) * .5 * v)
                r = rnd.random()
                if r < .045:
                    c = mix(PAL['star'], PAL['star_gold'], rnd.random() * .6)
                elif r < .09:
                    c = mix(c, PAL['star'], .35)
            elif mat == 'sclera':
                fat = 1.0
                if not lens(u, v, fat):
                    a = 0
                else:
                    c = mix(PAL['sclera'], PAL['vein'], max(0, abs(u - .5) * 2 - .45) * .8)
                    if art == 'almond' and rnd.random() < .05 and abs(u - .5) > .25:
                        c = PAL['vein']                                                   # fine gold veins
                    if art == 'small_eye' and math.hypot((u - .5) * 2.5, v - .5) < .28:
                        c, lit = PAL['pupil'], False                                      # a black pupil
            elif mat == 'iris':
                d = math.hypot(u - .5, v - .5)
                if d > .5:
                    a = 0
                elif abs(u - .5) < .07 + .06 * (1 - abs(v - .5) * 2) and abs(v - .5) < .42:
                    c, lit = PAL['pupil'], False                                          # a slit pupil
                else:
                    ang = math.atan2(v - .5, u - .5)
                    ray = .5 + .5 * math.sin(ang * 9 + n)
                    c = mix(PAL['iris'], PAL['iris_dark'], d * 1.6 - .1 + .15 * ray)
            elif mat == 'lid':
                if not lens(u, v, 1.05):
                    a = 0
                elif abs(v - .5) < .06 + .02 * (i % 2):
                    c = PAL['lash']                                                       # the closed line
                else:
                    c = scale(PAL['lid'], 1.1 - .3 * abs(v - .5) + .05 * n)
            elif mat == 'tendril':
                c = mix(PAL['tendril'], PAL['tendril_dark'], v * .6 + .1 * n)
                if (j + i // D) % 4 == 0:
                    c, lit = mix(c, PAL['tip'], .5), True                                 # glowing rings
            elif mat == 'tip':
                c = mix(PAL['star'], PAL['tip'], max(abs(u - .5), abs(v - .5)) * 1.5)
            elif mat == 'star':
                c = mix(PAL['star'], PAL['star_gold'], max(abs(u - .5), abs(v - .5)) * 1.6)
            elif mat == 'worm':
                c = mix(PAL['star'], PAL['worm'], v * .8 + .1 * n)
            c = scale(c, shade) if not lit else c if glow else scale(c, .7)
            if glow:
                out[j][i] = clamp(c) + (a,) if lit and a else (0, 0, 0, 0)
            else:
                out[j][i] = clamp(c) + (a,)
    return out


def export(rig):
    cubes = [c for bone in rig.bones for c in bone['cubes']]
    dims = {id(c): tuple(int(math.ceil(v - 1e-6)) for v in c['size']) for c in cubes}
    order = sorted(cubes, key=lambda c: -(dims[id(c)][2] + dims[id(c)][1]))
    W, H = LAYOUT
    x = y = row = 0
    layout = []
    for cube in order:
        w, h, d = dims[id(cube)]
        uw, uh = 2 * (w + d), d + h
        if x + uw > W:
            x, y, row = 0, y + row + 1, 0
        assert y + uh <= H, 'atlas full'
        cube['uv'] = [x, y]
        layout.append((cube, x, y))
        x += uw + 1
        row = max(row, uh)
    out_tex = ASSETS / 'textures/entity/door'
    out_tex.mkdir(parents=True, exist_ok=True)
    S = STORE
    for glow in (False, True):
        atlas = Image.new('RGBA', (W * S, H * S))
        px = atlas.load()
        for n, (cube, x, y) in enumerate(layout):
            w, h, d = cube['size']
            faces = [((x + d, y, w, d), 'up'), ((x + d + w, y, w, d), 'down'),
                     ((x, y + d, d, h), 'side'), ((x + d, y + d, w, h), 'front'),
                     ((x + d + w, y + d, d, h), 'side'), ((x + d + w + d, y + d, w, h), 'back')]
            for (fx, fy, fw, fh), face in faces:
                rw, rh = max(1, round(fw * DENSITY)), max(1, round(fh * DENSITY))
                pix = paint_face(cube, face, rw, rh, random.Random(n * 977 + int(fx * 13 + fy)), glow)
                x0, y0 = round(fx * S), round(fy * S)
                sw, sh = max(1, round(fw * S)), max(1, round(fh * S))
                for j in range(sh):
                    for i in range(sw):
                        px[x0 + i, y0 + j] = pix[min(rh - 1, j * rh // sh)][min(rw - 1, i * rw // sw)]
        atlas.save(out_tex / f'watcher{"_emissive" if glow else ""}.png', optimize=True)
    out = ASSETS / 'door'
    out.mkdir(exist_ok=True)
    bones = []
    for bone in rig.bones:
        header = {k: v for k, v in bone.items() if k != 'cubes'}
        lines = ',\n'.join('        ' + json.dumps({k: (round(v, 4) if isinstance(v, float) else [round(e, 4) for e in v])
                                                    for k, v in c.items() if k in ('origin', 'size', 'uv')}
                                                   | {'material': c['material']}) for c in bone['cubes'])
        bones.append('    ' + json.dumps(header)[:-1] + ', "cubes": [\n' + lines + '\n    ]}')
    (out / 'door_watcher.rig.json').write_text('{\n  "texture_size": [%d, %d],\n  "bones": [\n' % LAYOUT
                                               + ',\n'.join(bones) + '\n  ]\n}\n')
    print(out / 'door_watcher.rig.json', len(rig.bones), 'bones', len(cubes), 'cubes')


if __name__ == '__main__':
    export(watcher())
