"""The Death servant of the Death Uniqueness (the Death Lantern): a hooded psychopomp of the Pale Emperor.

A tall, floating figure in a black-green robe. Under a deep hood with a drooping point sits a bare skull with
Death's pale flame for eyes and a jaw that drops when it casts or reaps. The robe is open at the chest over a ribcage
with the same flame burning inside it. A high collar and a mantle with bone spikes and white feathers on the shoulders
(the lantern's roof), a short tattered cape, a chain belt with a skull buckle, a scale-green sash and a little copy of
the Death Lantern at its hip. Wide bell sleeves over bare arm bones: the right hand grips a scythe with a curved,
glowing-edged blade (a chain of four segments), the left is an open claw of finger bones. No legs: the skirt splits
into seven tattered strips over a trailing wisp of pale flame. Three small souls circle it while it is awake.

One rig, two palettes. The renderer picks the palette, the model shows or hides the seal:
  awake   the lantern is in its bearer's off hand: Death's pale-white flame with a green rim, bright bone
  sealed  the lantern is only carried: greyed and guttering, its souls gone, wrapped in two chains with a padlock on
          its chest and a paper seal hanging over its face (as the sealed lantern is)

Run from any directory: python tools/model_gen/death_servant/servant.py   (Pillow required)
Writes death/death_servant.rig.json (CubeRig, Java model pixels: y down, the front is -z) and the atlases
textures/entity/death/servant_<palette>.png and servant_<palette>_emissive.png. The atlas is painted at DENSITY
texels per model pixel and stored at STORE (the rig declares the layout size; Minecraft samples by normalised UV, so the
finer picture just works, and quarter-pixel cube sizes land exactly on texels). Preview without the game: python tools/model_gen/death_servant/preview.py

To change it: add cubes with box(...) in servant(); a cube's material picks its painter (paint_face) and, if the
material is in GLOWING, it also lands on the emissive map. 'art' on a cube selects a special picture for its front
face (a skull, teeth, a paper seal...). New bones are reachable from DeathServantModel by name.
"""
import json
import math
import random
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parents[3] / 'src/main/resources/assets/circle_of_inevitability'
LAYOUT = (256, 128)            # the rig's texture_size (model pixels)
DENSITY = 2                    # painted texels per model pixel
STORE = 4                      # stored texels per model pixel (exact for sizes in quarter pixels)
GLOWING = ('eye', 'flame', 'trim', 'edge', 'wisp', 'soul')

# Death's colours (the lantern and the Pale Emperor icons): bone, the pale-white flame with its green rim, the
# Pale Emperor's scale green and a stain of pale oil.
PALETTES = {
    'awake': dict(robe=(26, 31, 28), robe_dark=(14, 18, 16), tatter=(30, 37, 33), void=(4, 8, 6),
                  trim=(120, 214, 140), sash=(30, 58, 37), sash_light=(50, 90, 60), oil=(217, 207, 122),
                  bone=(232, 228, 208), bone_dark=(150, 144, 120), socket=(10, 12, 10),
                  eye=(246, 255, 240), flame=(242, 246, 238), flame_rim=(110, 210, 130), wisp=(170, 236, 190),
                  soul=(236, 252, 238), iron=(64, 68, 70), iron_dark=(32, 35, 36), chain=(96, 102, 106),
                  wood=(44, 36, 32), blade=(132, 142, 140), edge=(214, 250, 222), feather=(226, 228, 218),
                  paper=(236, 222, 176), seal=(170, 30, 26)),
    'sealed': dict(robe=(36, 37, 38), robe_dark=(24, 25, 26), tatter=(42, 43, 44), void=(8, 8, 9),
                   trim=(70, 92, 78), sash=(54, 64, 58), sash_light=(84, 96, 88), oil=(140, 136, 112),
                   bone=(170, 168, 160), bone_dark=(112, 110, 102), socket=(6, 6, 7),
                   eye=(120, 150, 130), flame=(132, 150, 138), flame_rim=(62, 96, 72), wisp=(84, 112, 94),
                   soul=(110, 130, 116), iron=(58, 58, 62), iron_dark=(28, 28, 31), chain=(108, 112, 118),
                   wood=(40, 34, 32), blade=(100, 104, 106), edge=(132, 156, 140), feather=(196, 196, 190),
                   paper=(236, 222, 176), seal=(170, 30, 26)),
}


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


def servant():
    rig = Rig()
    # ---- the torso: the robe is open down the chest over a ribcage with Death's flame burning in it
    rig.bone('body', None, (0, 0, 0), [
        box(-4, 0, -1.5, 8, 10.5, 4, 'robe'),                            # the robe's back and core
        box(-4, 0, -2.5, 2.75, 10.5, 1, 'robe', 'panel'),                 # the two front panels, a gap between them
        box(1.25, 0, -2.5, 2.75, 10.5, 1, 'robe', 'panel'),
        box(-1.25, 0.5, -1.75, 2.5, 8, 0.25, 'void'),                     # darkness inside the chest
        box(-0.9, 2.5, -1.95, 1.8, 3, 0.4, 'flame', 'heart'),            # the flame where a heart was
        *[box(-1.75, 1.6 + k * 1.45, -2.2, 3.5, 0.6, 0.6, 'bone') for k in range(4)],   # ribs
        box(-0.3, 1, -2.35, 0.6, 5.5, 0.5, 'bone'),                       # sternum
        box(-4.5, 8, -3, 9, 1.5, 6, 'chain'),                             # belt of chain
        box(-1, 7.6, -3.35, 2, 2.2, 0.5, 'bone', 'buckle'),               # a little skull for a buckle
        box(-4.5, -3.5, 0.5, 9, 4, 1, 'robe_dark'),                       # a high collar behind the head
        box(-4.5, -3, -1.5, 1, 3.5, 2, 'robe_dark'),
        box(3.5, -3, -1.5, 1, 3.5, 2, 'robe_dark'),
        box(-4.6, -3.8, 0.4, 9.2, 0.4, 1.2, 'trim'),
    ])
    # ---- the mantle: shoulder caps, a tattered lower layer, the lantern's bone spikes and white feathers
    mantle = [box(-6, -0.5, -0.5, 12, 4.5, 3.5, 'robe_dark'),
              box(-6.5, -1, -3, 4, 3.5, 6, 'robe_dark'),
              box(2.5, -1, -3, 4, 3.5, 6, 'robe_dark'),
              box(-7, 2.5, -3.25, 4.5, 2.5, 6.5, 'tatter'),
              box(2.5, 2.5, -3.25, 4.5, 2.5, 6.5, 'tatter'),
              box(-6.6, 2.3, -3.1, 4.2, 0.4, 6.2, 'trim'),
              box(2.4, 2.3, -3.1, 4.2, 0.4, 6.2, 'trim')]
    for sx in (-1, 1):
        mantle.append(box(sx * 4.75 - 0.6, 2, -3.45, 1.2, 4, 0.2, 'feather', 'feather'))
    rig.bone('mantle', 'body', (0, 0, 0), mantle)
    for side, name in ((-1, 'r'), (1, 'l')):               # bone spikes leaning out from each shoulder
        for k, (x, z, h) in enumerate(((5.25, 0, 3.5), (3.5, 1.25, 2.5))):
            rig.bone(f'spike_{name}{k}', 'mantle', (side * x, -0.75, z),
                     [box(-0.5, -h, -0.5, 1, h, 1, 'bone'), box(-0.25, -h - 1, -0.25, 0.5, 1, 0.5, 'bone_dark')],
                     (-12, 0, side * (22 + k * 10)))
    rig.bone('cape', 'body', (0, 0.5, 2.6), [box(-5.5, 0, 0, 11, 13, 0.75, 'tatter', 'tatters')])
    # ---- the head: a skull with flame in its sockets, under a deep hood with a drooping point
    rig.bone('head', 'body', (0, -0.5, -1.25), [
        box(-3.25, -8.25, -3, 6.5, 5.75, 6.5, 'bone', 'skull'),
        box(-3.5, -4.25, -2.75, 1, 1.5, 2.5, 'bone'),                     # cheekbones
        box(2.5, -4.25, -2.75, 1, 1.5, 2.5, 'bone'),
        box(-2.5, -2.5, -2.9, 5, 1, 4, 'bone', 'teeth'),                  # the upper jaw
    ])
    rig.bone('eyes', 'head', (0, 0, 0), [box(-1.95, -5.4, -3.1, 0.75, 0.75, 0.25, 'eye'),
                                         box(1.2, -5.4, -3.1, 0.75, 0.75, 0.25, 'eye')])
    rig.bone('jaw', 'head', (0, -1.5, 0), [box(-2.25, 0, -2.8, 4.5, 1.25, 3.8, 'bone', 'jaw')])
    rig.bone('hood', 'head', (0, 0, 0), [
        box(-4.5, -9.75, -4.75, 9, 1.25, 9.5, 'robe_dark'),               # crown
        box(-3.5, -10.25, -3.5, 7, 0.5, 7.5, 'robe_dark'),                # a rounded top
        box(-4.75, -8.5, -5, 1.25, 8.75, 9.75, 'robe'),                   # sides, reaching forward round the face
        box(3.5, -8.5, -5, 1.25, 8.75, 9.75, 'robe'),
        box(-3.5, -8.5, 3.5, 7, 9, 1.25, 'robe'),                         # back
        box(-4.5, -8.75, -5.5, 9, 2, 1.25, 'robe_dark'),                  # the brim, shading the eyes
        box(-1.5, -7, -5.6, 3, 0.75, 1, 'robe_dark'),                     # its peak
        box(-4.6, -6.9, -5.75, 9.2, 0.4, 0.3, 'trim'),                    # the glowing rim of the opening
        box(-1.6, -6.35, -5.75, 3.2, 0.4, 0.3, 'trim'),
        box(-5, -6.75, -5.2, 0.4, 7, 0.3, 'trim'),
        box(4.6, -6.75, -5.2, 0.4, 7, 0.3, 'trim'),
    ])
    rig.bone('hood_tip', 'hood', (0, -8.75, 4.25), [box(-2.75, -0.75, 0, 5.5, 2.75, 3, 'robe_dark')], (-35, 0, 0))
    rig.bone('hood_tip2', 'hood_tip', (0, 0, 3), [box(-1.75, -0.5, 0, 3.5, 2, 2.5, 'robe_dark'),
                                                  box(-0.75, -0.25, 2.5, 1.5, 1.25, 1.5, 'robe_dark')], (-30, 0, 0))
    # sealed only: a paper seal pasted to the brim, hanging over the face (as on the sealed lantern)
    rig.bone('seal_paper', 'head', (0, -7.25, -5.7), [box(-1.25, 0, 0, 2.5, 6, 0.2, 'paper', 'paper')], (-6, 0, 4))
    # ---- arms: a sleeve, a wide bell cuff, bare arm bones, bone hands
    for side, name in ((-1, 'right'), (1, 'left')):
        rig.bone(name + '_arm', 'body', (side * 5.5, 1, 0), [box(-1.75 + side * .25, -1.5, -2, 3.5, 6, 4, 'robe')])
        rig.bone(name + '_forearm', name + '_arm', (side * .25, 4.5, 0), [
            box(-2.5, 0, -2.5, 5, 4.25, 5, 'robe'),
            box(-2.75, 3.75, -2.75, 5.5, 1.75, 5.5, 'tatter', 'cuff'),
            box(-2.6, 3, -2.6, 5.2, 0.75, 5.2, 'trim'),
            box(-0.9, 3.5, -0.4, 0.6, 3.25, 0.6, 'bone'),                 # the two bones of the forearm
            box(0.3, 3.5, -0.4, 0.6, 3.25, 0.6, 'bone_dark'),
        ])
    rig.bone('right_hand', 'right_forearm', (0, 6.5, 0), [box(-1.1, 0, -0.9, 2.2, 2.5, 1.8, 'bone', 'fist'),
                                                          box(-1.4, 0.4, -0.6, 0.4, 1.4, 1, 'bone_dark')])  # thumb
    rig.bone('left_hand', 'left_forearm', (0, 6.5, 0), [box(-1.1, 0, -1, 2.2, 1.5, 2, 'bone')])
    for k, x in enumerate((-0.85, -0.3, 0.25, 0.8)):           # long, splayed finger bones that curl forward
        rig.bone(f'left_finger{k}', 'left_hand', (x, 1.4, -0.6), [box(-0.25, 0, -0.25, 0.5, 2.4 - abs(k - 1.5) * .3, 0.5, 'bone')],
                 (-15, 0, (k - 1.5) * 9))
        rig.bone(f'left_finger{k}_tip', f'left_finger{k}', (0, 2.3 - abs(k - 1.5) * .3, 0),
                 [box(-0.2, 0, -0.2, 0.4, 1.5, 0.4, 'bone_dark')], (-35, 0, 0))
    rig.bone('left_thumb', 'left_hand', (1.1, 0.8, -0.6), [box(-0.25, 0, -0.25, 0.5, 1.8, 0.5, 'bone')], (-20, 0, -35))
    # ---- the scythe: a long snath with iron rings and a grip, a skull pommel, and a curved blade of four segments
    rig.bone('scythe', 'right_hand', (0, 1.25, 0), [
        box(-0.5, -20, -0.5, 1, 33, 1, 'wood'),
        box(-0.75, -19.5, -0.75, 1.5, 0.75, 1.5, 'iron'),
        box(-0.75, -10, -0.75, 1.5, 0.75, 1.5, 'iron'),
        box(-0.75, 4, -0.75, 1.5, 0.75, 1.5, 'iron'),
        box(-0.5, -7, -3, 1, 1, 2.5, 'wood'),                             # the second grip
        box(-0.75, -7.25, -3.75, 1.5, 1.5, 0.75, 'bone_dark'),
        box(-1, 13, -1, 2, 2, 2, 'bone', 'skull_small'),                  # skull pommel
        box(-0.25, 15, -0.25, 0.5, 1.75, 0.5, 'bone_dark'),
        box(-1.1, -22.5, -1.1, 2.2, 2.75, 2.2, 'iron', 'collar'),         # the collar that holds the blade
        box(-0.6, -23.5, -0.6, 1.2, 1, 1.2, 'bone'),
    ])
    blade = [(5, 2.6), (4.5, 2.2), (4, 1.7), (3.25, 1.1)]
    parent, pivot = 'scythe', (0, -21.5, -0.5)
    for k, (length, height) in enumerate(blade):
        name = f'blade{k}'
        cubes = [box(-0.4, -1, -length, 0.8, height, length, 'blade'),
                 box(-0.5, -1.3, -length, 1, 0.5, length, 'iron_dark'),            # the spine
                 box(-0.3, height - 1, -length, 0.6, 0.6, length, 'edge')]         # the glowing inner edge
        if k == len(blade) - 1:
            cubes.append(box(-0.25, -0.9, -length - 1.25, 0.5, 0.9, 1.25, 'edge'))  # the point
        rig.bone(name, parent, pivot, cubes, (0 if k == 0 else 17, 0, 0))
        parent, pivot = name, (0, 0, -length)
    # ---- belt finery: a little Death Lantern at the hip, a scale-green sash hanging down the front
    rig.bone('lamp', 'body', (4.9, 9, -0.75), [
        box(-0.25, 0, -0.25, 0.5, 1.25, 0.5, 'chain'),
        box(-0.75, 1.25, -0.75, 1.5, 0.5, 1.5, 'iron'),
        box(-1.5, 1.75, -1.5, 3, 0.75, 3, 'iron_dark'),
        box(-1, 2.5, -1, 2, 2.75, 2, 'flame', 'lamp_flame'),
        *[box(x, 2.5, z, 0.5, 2.75, 0.5, 'iron') for x in (-1.25, 0.75) for z in (-1.25, 0.75)],
        box(-1.5, 5.25, -1.5, 3, 0.75, 3, 'iron_dark'),
        box(-0.75, 6, -0.75, 1.5, 0.75, 1.5, 'bone', 'skull_small'),
    ])
    rig.bone('sash', 'body', (-2.25, 9.5, -3.1), [box(-0.9, 0, -0.2, 1.8, 8.5, 0.4, 'sash', 'sash')])
    # ---- the skirt: a wide top, then seven tattered strips over a wisp of flame
    rig.bone('skirt', 'body', (0, 10, 0), [box(-4.5, 0, -2.75, 9, 4, 5.5, 'robe', 'skirt')])
    strips = {'front_r': ((-2.25, 4, -1.9), (4.5, 6, 1.5), (4, 5, 1.2)),
              'front_l': ((2.25, 4, -1.9), (4.5, 6, 1.5), (4, 5, 1.2)),
              'side_r': ((-3.6, 4, 0.2), (2, 5.5, 4), (1.6, 4.5, 3.2)),
              'side_l': ((3.6, 4, 0.2), (2, 5.5, 4), (1.6, 4.5, 3.2)),
              'back_r': ((-2.4, 4, 1.9), (4.2, 7, 1.5), (3.8, 6.5, 1.2)),
              'back_l': ((2.4, 4, 1.9), (4.2, 7, 1.5), (3.8, 6.5, 1.2)),
              'back_c': ((0, 3.5, 2.4), (3.2, 8.5, 1), (2.6, 7, 0.8))}
    for name, (pivot, (w, h, d), (w2, h2, d2)) in strips.items():
        rig.bone('strip_' + name, 'skirt', pivot, [box(-w / 2, 0, -d / 2, w, h, d, 'robe', 'strip')])
        rig.bone('strip_' + name + '2', 'strip_' + name, (0, h, 0), [box(-w2 / 2, 0, -d2 / 2, w2, h2, d2, 'tatter', 'tatters')])
    rig.bone('wisp', 'skirt', (0, 4, 0), [box(-1.75, 0, -1.5, 3.5, 9, 3, 'wisp', 'wisp')])
    # ---- three souls that circle it while it is awake (the model moves them)
    for k in range(3):
        rig.bone(f'soul{k}', 'body', (0, 4, 0), [box(-0.6, -0.6, -0.6, 1.2, 1.2, 1.2, 'soul'),
                                                box(-0.35, -0.35, 0.6, 0.7, 0.7, 1.4, 'wisp', 'soul_tail')])
    # ---- sealed only: two chains wound round it and a padlock on its chest
    for name, y, roll in (('seal_chain_a', 3.2, 18), ('seal_chain_b', 6.8, -14)):
        rig.bone(name, 'body', (0, y, 0.5), [box(-4.9, -0.5, -3.6, 9.8, 1, 0.7, 'chain', 'links'),
                                            box(-4.9, -0.5, 2.9, 9.8, 1, 0.7, 'chain', 'links'),
                                            box(-4.9, -0.5, -3.6, 0.7, 1, 7.2, 'chain', 'links'),
                                            box(4.2, -0.5, -3.6, 0.7, 1, 7.2, 'chain', 'links')], (0, 0, roll))
    rig.bone('seal_lock', 'body', (0, 5, -3.6), [box(-1.1, 0, -0.8, 2.2, 2.2, 0.8, 'iron', 'lock'),
                                                 box(-0.7, -0.8, -0.55, 0.3, 0.8, 0.3, 'chain'),
                                                 box(0.4, -0.8, -0.55, 0.3, 0.8, 0.3, 'chain'),
                                                 box(-0.7, -1.1, -0.55, 1.4, 0.3, 0.3, 'chain')])
    return rig


# ----------------------------------------------------------------------------------------------------------- paint

def clamp(c):
    return tuple(max(0, min(255, int(round(v)))) for v in c)


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def scale(c, f):
    return tuple(v * f for v in c)


LIGHT = {'up': 1.1, 'down': .72, 'front': 1.0, 'back': .9, 'side': .9}


def flame_color(pal, u, v):
    """Death's flame: white at the heart, green at the rim (u, v run 0..1 across the face)."""
    edge = max(abs(u - .5) * 2, abs(v - .55) * 1.6)
    return mix(pal['flame'], pal['flame_rim'], edge ** 1.6 * 1.1)


def paint_face(cube, face, W, H, pal, rnd, glow):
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
            c = pal[mat] if mat in pal else (255, 0, 255)
            if mat in ('robe', 'robe_dark', 'tatter'):
                c = scale(c, 1.06 - .22 * v + .06 * n)
                if (i // D + int(rnd.random() < .15)) % 3 == 0 and face != 'up':
                    c = scale(c, .78)                                                    # folds
                if j < 1 and face != 'up':
                    c = scale(c, 1.18)                                                   # a lit top edge
                if rnd.random() < .004:
                    c = mix(c, pal['trim'], .35)                                          # a stray soul thread
                if mat == 'tatter' or art in ('strip', 'tatters', 'cuff'):
                    if face != 'up' and face != 'down':
                        ragged = (i * 7919 + cube['uv'][0] * 31) % 5
                        depth = H * (.25 if art == 'tatters' else .12)
                        if j >= H - 1 - (ragged * depth / 4):
                            a = 0                                                        # a torn, ragged hem
                    if art == 'tatters' and face == 'down':
                        a = 0
                if art == 'panel' and face == 'front':
                    if (i == W - 1 and cube['origin'][0] < 0) or (i == 0 and cube['origin'][0] > 0):
                        c = mix(c, pal['trim'], .45)                                      # embroidered edges
                if art == 'skirt' and face in ('front', 'side', 'back') and j < D:
                    c = mix(c, pal['sash'], .7)
            elif mat == 'void':
                c = mix(pal['void'], pal['flame_rim'], .12 * max(0, 1 - abs(v - .4) * 3) + .03 * n)
            elif mat in ('bone', 'bone_dark'):
                c = scale(c, 1.04 - .14 * v + .04 * n)
                if rnd.random() < .05:
                    c = scale(c, .8)                                                     # pits and cracks
                if j == H - 1 and face != 'up':
                    c = scale(c, .82)
            elif mat == 'eye':
                c = mix(pal['eye'], pal['flame_rim'], .35 + .3 * v)
            elif mat == 'soul':
                c = mix(pal[mat], pal['flame_rim'], max(abs(u - .5), abs(v - .5)) * 1.2)
            elif mat == 'flame':
                c = flame_color(pal, u, v)
                if art == 'heart' and ((i + j) % 3 == 0):
                    c = mix(c, pal['flame_rim'], .4)
            elif mat == 'wisp':
                # tongues of pale flame that thin out as they trail away
                c = mix(pal['flame'], pal['wisp'], v * 1.3)
                tongue = math.sin(i / max(1, W) * math.tau * 2 + (cube['uv'][0] % 7)) * .5 + .5
                if art == 'wisp' and face != 'up' and v > .25 + .55 * tongue + .1 * n:
                    a = 0
                if art == 'wisp' and face in ('up', 'down'):
                    a = 0
                if art == 'soul_tail' and rnd.random() < .3:
                    a = 0
            elif mat == 'trim':
                c = scale(mix(pal['trim'], pal['flame'], .15 * (j == 0)), 1 + .07 * n)
                if (i // D) % 4 == 3:
                    c = mix(c, pal['oil'], .5)                                           # stitched pale oil
            elif mat in ('iron', 'iron_dark'):
                c = scale(c, 1.12 - .24 * v + .05 * n)
                if j == 0 or i == 0:
                    c = scale(c, 1.25)
            elif mat == 'chain':
                link = ((i // D) + (j // D)) % 2 == 0
                c = scale(c, (1.05 if link else .7) - .12 * v + .05 * n)
            elif mat == 'wood':
                c = scale(c, 1 + .1 * n - .14 * ((j // D) % 3 == 0))
                if (j // D) % 7 == 3:
                    c = mix(c, pal['bone_dark'], .4)                                     # a bound grip
            elif mat == 'blade':
                c = scale(c, 1.1 - .25 * v - .08 * (i % 2) + .05 * n)
                if rnd.random() < .04:
                    c = mix(c, pal['flame_rim'], .25)                                    # a soul-etched gleam
            elif mat == 'edge':
                c = scale(mix(pal['edge'], pal['flame_rim'], .2 * (1 - v)), 1 + .04 * n)
            elif mat in ('sash', 'sash_light'):
                scl = ((i // D) + (j // D) // 2) % 2
                c = mix(pal['sash'], pal['sash_light'], .35 * scl + .05 * n)            # scales
                if art == 'sash' and face == 'front' and (i in (0, W - 1)):
                    c = mix(c, pal['trim'], .5)                                           # stitched edges
                if art == 'sash' and j >= H - D and (i % 3 == 1):
                    a = 0                                                                # a fringe
            elif mat == 'feather':
                if abs(u - .5) < .12:
                    c = pal['oil']                                                       # the quill
                else:
                    c = mix(pal['feather'], scale(pal['feather'], .8), abs(u - .5) * 1.5 + (j % 3) * .05)
                if v > .85 and abs(u - .5) > .5 - (1 - v) * 2:
                    a = 0
            elif mat == 'paper':
                c = scale(pal['paper'], 1 + .04 * n - .1 * v)
                if face in ('front', 'back') and .3 < u < .7 and .12 < v < .9 and (j % 3 != 0 or abs(u - .5) < .1):
                    c = pal['seal']                                                      # a vermilion mark
            else:
                c = scale(c, 1 + .05 * n)
            lit = False
            if art and face == 'front':
                c, a, lit = front_art(art, cube, i, j, W, H, u, v, c, a, pal)
            glows = mat in GLOWING or lit
            c = scale(c, shade) if not glows else c if glow else scale(c, .6)
            if glow:
                out[j][i] = clamp(c) + (a,) if glows and a else (0, 0, 0, 0)
            else:
                out[j][i] = clamp(c) + (a,)
    return out


def front_art(art, cube, i, j, W, H, u, v, c, a, pal):
    """Pictures painted on a cube's front (-z) face."""
    if art == 'skull':
        # deep sockets, a nose cavity, a crack from the crown
        for ex in (.27, .73):
            if math.hypot((u - ex) * 1.5, (v - .55) * 1.2) < .21:
                r = math.hypot((u - ex) * 1.5, (v - .55) * 1.2) / .21
                return mix(pal['socket'], pal['flame_rim'], .45 * r ** 3), a, r > .6     # a green glow round the rim
        if v < .3:
            c = scale(c, .55 + v * 1.2)                                                  # the hood's shadow
        if .44 < u < .56 and v > .84 - abs(u - .5) * 0 and v > .82:
            return pal['socket'], a, False
        if abs(u - (.36 + v * .1)) < .03 and v < .35:
            return scale(c, .7), a, False
        if v < .12:
            return scale(c, 1.08), a, False
    elif art == 'teeth':
        if v > .3 and (i % 2 == 1 or j == H - 1):
            return pal['bone_dark'], a, False
        if v <= .3:
            return scale(c, .85), a, False
    elif art == 'jaw':
        if v < .45 and i % 2 == 1:
            return pal['bone_dark'], a, False
    elif art in ('skull_small', 'buckle'):
        for ex in (.3, .7):
            if abs(u - ex) < .17 and .3 < v < .55:
                return (pal['eye'] if art == 'buckle' else pal['socket']), a, art == 'buckle'
        if v > .78 and i % 2 == 1:
            return pal['bone_dark'], a, False
    elif art == 'fist':
        if j % (DENSITY * 2) == 0 or i % DENSITY == DENSITY - 1 and v > .3:
            return pal["bone_dark"], a, False                                                  # knuckles and fingers
    elif art == 'lock':
        if .4 < u < .6 and .35 < v < .75:
            return (10, 10, 10), a, False
    elif art == 'collar':
        if (j // DENSITY) % 2 == 0:
            return pal["bone"], a, False                                                       # vertebrae bands
    return c, a, False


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
        layout.append((cube, x, y, w, h, d))
        x += uw + 1
        row = max(row, uh)
    out_tex = ASSETS / 'textures/entity/death'
    out_tex.mkdir(parents=True, exist_ok=True)
    S = STORE
    for name, pal in PALETTES.items():
        for glow in (False, True):
            atlas = Image.new('RGBA', (W * S, H * S))
            px = atlas.load()
            for n, (cube, x, y, _, _, _) in enumerate(layout):
                # Minecraft lays the faces out with the cube's real (fractional) sizes
                w, h, d = cube['size']
                faces = [((x + d, y, w, d), 'up'), ((x + d + w, y, w, d), 'down'),
                         ((x, y + d, d, h), 'side'), ((x + d, y + d, w, h), 'front'),
                         ((x + d + w, y + d, d, h), 'side'), ((x + d + w + d, y + d, w, h), 'back')]
                for (fx, fy, fw, fh), face in faces:
                    rw, rh = max(1, round(fw * DENSITY)), max(1, round(fh * DENSITY))
                    pix = paint_face(cube, face, rw, rh, pal, random.Random(n * 977 + int(fx * 13 + fy)), glow)
                    x0, y0 = round(fx * S), round(fy * S)
                    sw, sh = max(1, round(fw * S)), max(1, round(fh * S))
                    for j in range(sh):
                        for i in range(sw):
                            px[x0 + i, y0 + j] = pix[min(rh - 1, j * rh // sh)][min(rw - 1, i * rw // sw)]
            atlas.save(out_tex / f'servant_{name}{"_emissive" if glow else ""}.png', optimize=True)
    out = ASSETS / 'death'
    out.mkdir(exist_ok=True)
    bones = []
    for bone in rig.bones:
        header = {k: v for k, v in bone.items() if k != 'cubes'}
        lines = ',\n'.join('        ' + json.dumps({k: v for k, v in c.items() if k in ('origin', 'size', 'uv')}
                                                   | {'material': c['material']}) for c in bone['cubes'])
        bones.append('    ' + json.dumps(header)[:-1] + ', "cubes": [\n' + lines + '\n    ]}')
    (out / 'death_servant.rig.json').write_text('{\n  "texture_size": [%d, %d],\n  "bones": [\n' % LAYOUT
                                                + ',\n'.join(bones) + '\n  ]\n}\n')
    print(out / 'death_servant.rig.json', len(rig.bones), 'bones', len(cubes), 'cubes')


if __name__ == '__main__':
    export(servant())
