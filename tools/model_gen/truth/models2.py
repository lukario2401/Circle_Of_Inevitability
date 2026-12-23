"""The second third of the Chaos Mist pathway's models (Ambition, Under the Table, Overseer, the Vortex, the first fog forms).

Run from the repository root (generate.py runs this and everything else):
    python3 tools/model_gen/truth/models2.py src/main/resources/assets/circle_of_inevitability

The shapes come from kit.py, the materials from textures.py; every JSON's "credit" says what it is, where its pivot is and how to
play it. Front = north (-Z); right = +X. To add a model: a function (its atlas' materials) -> [models], then BUILDERS.
"""
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from kit import Shape, build, grid, picture, plate, ramp, soft  # noqa: E402
from models import mid, post, sheet_ew, sheet_ns  # noqa: E402
from pictures2 import WORDS  # noqa: E402
from pictures import Pen, outlined  # noqa: E402


def frames(n):
    """(step, hints shared by the steps, n > 1)"""
    hints = {}
    return [(i, hints) for i in range(n)]


# ------------------------------------------------------------------ 1. Ambition

def ambition_crown(mats):
    models = []
    c = [8, 0, 8]
    # one entry per point, going round from the front: height, width; None = the piece that was never forged
    points = {0: (12.5, 3.4), 45: (8.0, 2.8), 90: (13.5, 3.4), 135: (7.0, 2.8), 180: (11.0, 3.4), 225: (8.5, 2.8), 270: (4.2, 3.0)}
    gap = (13, 14)                                                                # of the band's 16 boxes
    for step, hints in frames(2):
        o = step * 1.0                                                            # how far it has opened
        m = Shape(f'ambition_crown_{step}', 'the crown of an ambition: dark iron, jagged, with blades of pale glass, and '
                  'one part of it never finished (its shards hang there). 1.3 blocks wide. 2 steps: 0 closed, 1 open '
                  '(.frames(2).smooth(), go slowly to and fro). Pivot 8,0,8 = the middle of its lower edge. '
                  '.seeThrough()', mats, hints)
        m.ring('band', c, 8.4 + o * .4, (0, 2.6), 1.5, 'dark_iron', skip=gap)
        m.ring('band_low', c, 8.6 + o * .4, (-.5, .5), 2.1, 'iron', skip=gap)
        m.ring('band_top', c, 8.5 + o * .4, (2.4, 3.2), 2.0, 'iron', skip=gap)
        for theta, (h, w) in points.items():
            broken = theta == 270
            parts = 3 if broken else 5
            for i in range(parts):                                                # each point leans outward in steps
                y0, y1 = 3 + i * h / parts, 3 + (i + 1) * h / parts + .25
                r = 8.5 + o * .4 + (i + .5) ** 1.35 * (.22 + o * .42)
                width = w * (1 - i / (parts + .2)) + .25
                m.around(f'iron_{theta}_{i}', c, theta, r, (y0, y1), width, 1.3 - i * .14, 'dark_iron')
                if not broken:
                    m.around(f'glass_{theta}_{i}', c, theta, r - .95, (y0 - .6, y1 + (2.2 if i == parts - 1 else 0)), max(.5, width * .52),
                             .7, 'glass_pale')
            if not broken:                                                        # a stud under each blade
                m.around(f'stud_{theta}', c, theta, 9.4 + o * .4, (.5, 2.1), 1.5, .8, 'white' if theta % 90 else 'glass_pale')
        for i, (theta, y, r, s) in enumerate(((292.5, 3.0, 9.4, 1.7), (315, 6.2, 10.0, 1.3), (292.5, 8.6, 9.6, 1.0), (315, 1.6, 9.0, 1.4),
                                              (270, 9.4, 9.2, .9))):
            r += o * 1.3                                                          # the missing part, in shards
            m.around(f'shard_{i}', c, theta, r, (y + o * .5, y + o * .5 + s * 1.8), s, s * .7, 'glass_pale' if i % 2 else 'dark_iron')
        models.append(m)
    return models


@plate
def brand():
    """The crown cut into a dark iron disc."""
    p = Pen(48)
    p.oval(.2, .2, 15.8, 15.8, (27, 28, 33, 255))
    p.oval(1.2, 1.2, 14.8, 14.8, (58, 60, 68, 255))
    p.arc(1.2, 1.2, 14.8, 14.8, 90, 270, (16, 16, 20, 255), .7)
    p.arc(1.2, 1.2, 14.8, 14.8, 270, 450, (190, 192, 199, 255), .7)
    p.poly([(3.8, 11.4), (3.2, 5.6), (5.6, 8), (6.8, 3.6), (8.4, 7.2), (10, 3.6), (10.8, 7.4), (11.6, 7), (11.2, 8.8), (12.6, 9), (12.2, 11.4)],
           (226, 227, 232, 255))
    p.rect(3.8, 10.6, 12.2, 12, (120, 122, 130, 255))
    return p.img


def ambition_brand(mats):
    m = Shape('ambition_brand', 'the mark of an ambition, worn small: a dark iron disc with the unfinished crown on it, a '
              'ring half black and half white, three short spikes. 0.8 blocks across, upright, both sides. Pivot 8,8,8 = its '
              'middle; scale 0.4 on a chest or over a head.', mats)
    c = [8, 8, 8]
    m.disc('disc', c, 5.6, (-.5, .5), 'dark_iron')
    m.flat('front', [8, 8, 7.4], 10.4, 10.4, '@brand')
    m.flat('back', [8, 8, 8.6], 10.4, 10.4, '@brand')
    m.ring('rim', c, 6.1, (-.9, .9), 1.0, lambda t: 'thread_gray' if t in (90, 270) else 'white' if 90 < t < 270 else 'black', 'z')
    for i, (x, h) in enumerate(((4.6, 2.2), (8, 3.8), (11.4, 1.4))):
        y = 13.2 if i == 1 else 12.0
        m.box(f'spike_{i}', [x - .8, y, 7.5], [x + .8, y + h, 8.5], 'dark_iron')
        m.box(f'spike_{i}_t', [x - .4, y + h, 7.6], [x + .4, y + h + 1.0, 8.4], 'glass_pale')
    return [m]


def hand(m, name, wrist, fwd, right, up, k, mat, bend, spread=0.0, long=1.0, nail=None, side=1, seam=None):
    """A hand of real joints. bend: how far each finger curls (0 straight .. 1 closed), one number or five (thumb first).
    side 1: the thumb is on its left. Returns where each finger ends."""
    wrist, fwd, right, up = (np.array(v, float) for v in (wrist, fwd, right, up))
    if not isinstance(bend, (list, tuple)):
        bend = [bend] * 5
    palm = wrist + fwd * 2.6 * k
    size = np.abs(fwd) * 4.8 * k + np.abs(right) * 4.8 * k + np.abs(up) * 1.9 * k
    m.box(f'{name}_palm', palm - size / 2, palm + size / 2, mat)
    back = palm + up * .95 * k
    size = np.abs(fwd) * 3.4 * k + np.abs(right) * 3.8 * k + np.abs(up) * .5 * k
    m.box(f'{name}_back', back - size / 2, back + size / 2, seam or mat)
    tips = []
    for i, (off, length) in enumerate(((-1.85, 3.9), (-.62, 4.5), (.62, 4.2), (1.85, 3.3))):
        root = wrist + fwd * 4.8 * k + right * side * off * k
        d_side = right * side * off * spread * .16
        p, angle = root, 0.0
        m.box(f'{name}_knuckle_{i}', *mid(*(root + up * .15 * k), *([1.35 * k] * 3)), mat)
        for j, part in enumerate((.42, .33, .27)):
            angle += bend[i + 1] * (62, 78, 58)[j]
            d = fwd * math.cos(math.radians(angle)) - up * math.sin(math.radians(angle)) + d_side
            q = p + d * length * part * k * long
            m.seg(f'{name}_f{i}_{j}', p, q, (1.12 - j * .14) * k, nail if nail and j == 2 else mat, .22 * k)
            p = q
        tips.append(p)
    p = wrist + fwd * 1.4 * k - right * side * 2.3 * k
    for j, length in enumerate((2.3, 1.9)):
        a = math.radians(20 + bend[0] * 50 * (j + 1))
        d = -right * side * math.cos(a) * (1 - j * .45) + fwd * (math.sin(a) + .35 + j * .3) - up * (.25 + bend[0] * .3)
        d /= np.linalg.norm(d)
        q = p + d * length * k * long ** .5
        m.seg(f'{name}_thumb_{j}', p, q, (1.35 - j * .2) * k, nail if nail and j else mat, .3 * k)
        p = q
    return tips


def reach_fist(mats):
    m = Shape('reach_fist', 'Reach for More: a hand of shadow, half closed, tearing forward out of nothing, gray streaks '
              'behind it. 2.6 blocks long. Points to the front. Pivot 8,8,8 = the palm. .seeThrough()', mats)
    k = 2.1
    hand(m, 'hand', [8, 8.4, 5.0], [0, 0, -1], [1, 0, 0], [0, 1, 0], k, 'shadow', [.3, .3, .36, .42, .5], .9, 1.15, 'thread_gray')
    m.box('wrist', [5.0, 6.0, 4.4], [11.0, 10.6, 9.4], 'shadow')
    m.box('arm_a', [4.6, 5.6, 9.0], [11.4, 11.0, 15.0], 'shadow')
    m.box('arm_b', [4.0, 5.0, 14.6], [12.0, 11.6, 20.6], 'shadow', faces={'south': 'shadow_tatter'})
    for i, (x, y, w, z0, z1) in enumerate(((8, 12.4, 9, 2, 28), (8, 4.2, 8, 4, 26))):               # streaks over and under it
        m.box(f'stream_{i}', [x - w / 2, y, z0], [x + w / 2, y + .06, z1], 'streak', faces={'up': 'streak', 'down': 'streak_r'},
              skip=('north', 'south', 'east', 'west'))
    for side in (-1, 1):
        for i, (dx, dz) in enumerate(((4.9, 0), (6.6, 4))):
            m.box(f'stream_{side}_{i}', [8 + side * dx - 3, 7.0 + i * 1.8, 1 + dz], [8 + side * dx + 3, 7.06 + i * 1.8, 25 + dz], 'streak',
                  ('z', 45.0 * side * (1 if i else -1), [8 + side * dx, 7.0 + i * 1.8, 8]), faces={'up': 'streak', 'down': 'streak_r'},
                  skip=('north', 'south', 'east', 'west'))
    m.puff('dark', [8, 8.3, 22.0], 13, 13, '@puff_dark')
    m.puff('dark_far', [8, 8.6, 26.6], 9, 9, '@puff_dark')
    rnd = np.random.RandomState(5)
    for i in range(8):                                                            # splinters of shadow it leaves
        a, r, z = i * math.tau / 8 + .3, 5.4 + rnd.rand() * 2.0, 6 + rnd.rand() * 18
        x, y = 8 + math.cos(a) * r, 8.3 + math.sin(a) * r * .8
        m.seg(f'splinter_{i}', [x, y, z], [x, y, z + 3 + rnd.rand() * 4], .45, 'thread_gray' if i % 3 else 'white')
    return [m]


def unbound(mats):
    models = []
    for step, hints in frames(3):
        t = step / 2
        m = Shape(f'unbound_{step}', 'Refuse to Rest: a heavy shackle round the body breaking in two, its chains flying '
                  'apart. 3 steps: 0 whole, 1 cracked open, 2 gone to pieces (.frames(3).smooth(), quickly). 1.3 blocks '
                  'wide at first, 2.6 at the end. Pivot 8,8,8 = the middle of the body.', mats, hints)
        for side in (-1, 1):
            c = [8 + side * t * 9.5, 8 + side * t * 1.6, 8 - t * 1.5]
            inside = [i for i in range(16) if (math.sin(math.radians(i * 22.5)) * side) < -.01]
            skip = [i for i in range(16) if i not in inside]
            m.ring(f'half_{side}', c, 7.6, (-2.2, 2.2), 2.0, 'dark_iron', skip=skip)
            m.ring(f'rim_up_{side}', c, 7.8, (1.8, 2.9), 2.7, 'iron', skip=skip)
            m.ring(f'rim_low_{side}', c, 7.8, (-2.9, -1.8), 2.7, 'iron', skip=skip)
            for theta in (45, 90, 135):
                m.around(f'rivet_{side}_{theta}', c, theta if side < 0 else 360 - theta, 9.0, (-.8, .8), 1.6, .8, 'glass_pale')
            for end, z in ((0, -7.8), (1, 7.8)):                                  # torn ends, pale where the iron broke
                m.box(f'torn_{side}_{end}', [c[0] - (1.4 if side > 0 else 0), c[1] - 1.6, c[2] + z - .9],
                      [c[0] + (0 if side > 0 else 1.4), c[1] + 1.2, c[2] + z + .9], 'white')
                m.box(f'torn_b_{side}_{end}', [c[0] - (.6 if side > 0 else 0), c[1] + .4, c[2] + z - .6],
                      [c[0] + (0 if side > 0 else .6), c[1] + 2.6, c[2] + z + .6], 'white')
            for i in range(5):                                                    # the chain it hung on
                x = c[0] + side * (10.0 + i * (1.9 - t * 1.3))
                y = c[1] - i * i * .35 * (1 - t) + i * t * 2.4
                m.box(f'link_{side}_{i}', *mid(x, y, c[2], 2.6, .7 if i % 2 else 1.8, 1.8 if i % 2 else .7), 'iron')
        lock = [8, 8 - t * 6.0, -.6 - t * 9.0]
        m.box('lock', *mid(*lock, 4.0, 4.8, 2.2), 'dark_iron', ('z', 22.5 * step, lock))
        m.box('lock_face', *mid(lock[0], lock[1] - .2, lock[2] - 1.2, 2.4, 2.8, .4), 'thread_gray', ('z', 22.5 * step, lock))
        m.box('lock_hole', *mid(lock[0], lock[1] - .2, lock[2] - 1.45, .7, 1.5, .2), 'black', ('z', 22.5 * step, lock))
        rnd = np.random.RandomState(8)
        for i in range(12):                                                       # splinters
            a, up, s = i * math.tau / 12 + rnd.rand() * .4, rnd.rand() * 2 - .7, .8 + rnd.rand() * .9
            r = 6.6 + t * (7 + rnd.rand() * 6)
            p = [8 + math.cos(a) * r, 8 + up * (1 + t * 6), 8 + math.sin(a) * r]
            m.box(f'chip_{i}', *mid(*p, s, s * 1.6, s * .7), 'white' if i % 3 == 0 else 'iron', ('xyz'[i % 3], 45.0 - 22.5 * step, p))
        models.append(m)
    return models


# ------------------------------------------------------------------ 2. Under the Table

@plate
def table_far():
    """The table's top from its lit side (top of the picture) into the dark, where it stops being there."""
    w, h = 88, 52
    u, v = grid(w, h)
    grain = soft(w, h, 9, 3)
    long = np.random.RandomState(4).rand(h)[:, None] * .22
    board = (v * 5).astype(int)
    line = (v * 5) % 1 < .09
    ring = .5 + .5 * np.sin(((v * 5 % 1) * 7 + grain * 6 + board * 1.7) * 1.8 + u * 7)
    wood = ramp(ring * .55 + grain * .3 + long, '34261b', '8a6a4c')
    wood[line] = (20, 15, 11)
    dark = np.clip((v - .16) * 1.9 + (soft(w, h, 13, 7) - .5) * .35, 0, 1)[..., None]
    rgb = wood * (1 - dark) + np.array([5, 5, 7]) * dark
    alpha = 1 - np.clip((v - .72 + (soft(w, h, 9, 11) - .5) * .4) * 4.2, 0, 1)
    alpha *= 1 - np.clip((np.abs(u - .5) * 2 - .8) * 5, 0, 1) * np.clip(v * 2.4 - .7, 0, 1)
    return picture(rgb, alpha)


def offer_table(mats):
    m = Shape('offer_table', 'Under the Table: the edge of a heavy table, 2.6 blocks wide, its near side lit, its far side '
              'lost in the dark. Between them lie a cloth and one coin, half black and half white. Pivot 8,0,8. The lit '
              'side = front, so it faces the one who offers (like night_table). .seeThrough()', mats)
    m.box('top', [-13, 13.0, -6.0], [29, 15.2, 20.0], '@table_far', full=('up', 'down'), skip=('north', 'south', 'east', 'west'))
    m.box('front', [-13, 13.0, -6.05], [29, 15.2, -5.9], 'table')
    m.box('rim', [-13.8, 12.4, -7.2], [29.8, 15.6, -5.6], 'table_edge')
    m.box('rim_low', [-13.2, 11.6, -6.8], [29.2, 12.4, -5.4], 'table')
    for side in (-1, 1):                                                          # the ends darken in three steps
        x = 8 + side * 21.4
        for i, mat in enumerate(('table_edge', 'table', 'dark_wood')):
            m.box(f'end_{side}_{i}', [x - .8, 12.4, -5.6 + i * 5.2], [x + .8, 15.6, -.4 + i * 5.2], mat)
        m.box(f'end_{side}_3', [x - .7, 12.6, 10.0], [x + .7, 15.4, 14.6], 'shadow')
        # a carved leg: block, ring, swelling, ring, foot
        lx = 8 + side * 17.6
        m.box(f'leg_{side}_block', [lx - 2.2, 8.6, -5.0], [lx + 2.2, 13.0, -.6], 'table')
        post(m, f'leg_{side}_ring', lx, -2.8, 7.6, 8.8, 4.6, 'table_edge')
        post(m, f'leg_{side}_neck', lx, -2.8, 6.2, 7.7, 2.4, 'table')
        post(m, f'leg_{side}_belly', lx, -2.8, 2.8, 6.4, 3.8, 'table')
        post(m, f'leg_{side}_ankle', lx, -2.8, 1.4, 2.9, 2.6, 'table_edge')
        m.box(f'leg_{side}_foot', [lx - 2.6, 0, -5.4], [lx + 2.6, 1.5, -.2], 'table_edge')
        sheet_ew(m, f'side_dark_{side}', -.6, 3.0, 14.0, 13.0, 8 + side * 20.6, 'shadow_tatter')
    for i in range(7):                                                            # the apron, scalloped, with studs
        x = -8.0 + i * 5.33
        m.box(f'apron_{i}', [x - 2.7, 9.6 - (1.4 if i % 2 == 0 else 0), -5.6], [x + 2.7, 11.8, -4.4], 'table')
        m.box(f'stud_{i}', *mid(x, 10.7, -5.8, 1.1, 1.1, .6), 'iron', ('z', 45.0, [x, 10.7, -5.8]))
    m.box('cloth', [2.4, 15.2, -7.0], [13.6, 15.55, 8.0], 'robe_pale')
    m.box('cloth_dark', [2.4, 15.2, 8.0], [13.6, 15.5, 13.0], 'robe_dark')
    sheet_ns(m, 'cloth_drop', 2.4, 7.4, 13.6, 15.5, -7.3, 'hem')
    m.disc('coin', [8, 15.8, 4.0], 2.3, (-.25, .25), 'coin_edge', 'y')
    m.box('coin_face', [5.8, 16.1, 1.8], [10.2, 16.14, 6.2], 'coin', full=('up',), skip=('north', 'south', 'east', 'west', 'down'))
    sheet_ns(m, 'far_dark', -11, 3.0, 27, 13.2, 11.0, 'shadow_tatter')
    m.puff('dark_l', [-3, 15.0, 17.6], 15, 9, '@puff_dark')
    m.puff('dark_r', [19, 15.0, 17.6], 15, 9, '@puff_dark')
    m.puff('dark_m', [8, 15.6, 19.0], 17, 10, '@puff_dark')
    return [m]


def dealing_hand(mats):
    models = []
    for step, hints in frames(2):
        m = Shape(f'dealing_hand_{step}', 'a gray-gloved hand on the table, dealing: 0 drawn back over the coin, 1 its '
                  'fingers out and the coin pushed across (.frames(2).smooth()). The sleeve ends in shadow. 1.6 blocks '
                  'long. Points to the front. Pivot 8,0,8 = the table top under the wrist. .seeThrough()', mats, hints)
        z = 8 - step * 4.0
        hand(m, 'hand', [8, 2.4, z], [0, 0, -1], [1, 0, 0], [0, 1, 0], 1.55, 'glove',
             [.1, .34, .36, .36, .36] if step == 0 else [.0, .13, .1, .12, .16], .5 + step * .5, 1.1, None, 1, 'glove')
        for i in range(3):                                                        # the stitching on its back
            m.box(f'seam_{i}', [8 - 1.95 + i * 1.7, 4.2, z - 6.4], [8 - 1.5 + i * 1.7, 4.5, z - 2.2], 'glove_seam')
        m.box('button', *mid(8, 4.0, z + .9, 1.3, .8, 1.3), 'black')
        m.box('wrist', [5.7, .7, z - 1.0], [10.3, 3.9, z + 2.6], 'glove')
        m.box('cuff', [4.6, .1, z + 2.2], [11.4, 5.0, z + 5.0], 'white')
        m.box('cuff_link', *mid(11.5, 2.4, z + 3.6, .5, 1.2, 1.2), 'black')
        m.box('sleeve', [4.0, -.0, z + 4.6], [12.0, 5.8, z + 11.4], 'robe_dark')
        m.box('sleeve_far', [3.8, .2, z + 11.2], [12.2, 6.2, z + 17.0], 'shadow')
        m.puff('dark', [8, 3.6, z + 17.4], 13, 10, '@puff_dark')
        coin_z = -4.4 - step * 8.4
        m.disc('coin', [8, .45, coin_z], 2.4, (-.35, .35), 'coin_edge', 'y')
        m.box('coin_face', [5.7, .86, coin_z - 2.3], [10.3, .9, coin_z + 2.3], 'coin', full=('up',), skip=('north', 'south', 'east', 'west', 'down'))
        models.append(m)
    return models


def third_chair(mats):
    m = Shape('third_chair', 'the Third Chair: tall, carved, and empty; one side of its back black, the other white. 1.9 '
              'blocks tall. Pivot 8,0,8. Whoever sat in it would face the front.', mats)
    for side, mat in ((-1, 'black'), (1, 'white')):
        x = 8 + side * 5.6
        m.box(f'back_post_{side}', [x - .9, 0, 12.4], [x + .9, 27.4, 14.2], 'table')
        m.box(f'back_inlay_{side}', [x - .4, 13.0, 12.1], [x + .4, 25.8, 14.5], mat)
        m.box(f'finial_{side}', *mid(x, 28.2, 13.3, 2.0, 2.0, 2.0), 'table_edge', ('z', 45.0, [x, 28.2, 13.3]))
        post(m, f'front_leg_{side}', x, 3.4, 1.0, 9.6, 1.7, 'table')
        m.box(f'front_foot_{side}', [x - 1.2, 0, 2.2], [x + 1.2, 1.2, 4.6], 'table_edge')
        m.box(f'front_knee_{side}', [x - 1.2, 8.2, 2.2], [x + 1.2, 10.0, 4.6], 'table_edge')
        m.box(f'rail_{side}', [x - .5, 3.6, 4.0], [x + .5, 4.6, 12.8], 'table')
        m.box(f'arm_{side}', [x - .9, 17.4, 2.6], [x + .9, 18.6, 12.8], 'table_edge')
        m.box(f'arm_end_{side}', [x - 1.2, 17.0, 1.6], [x + 1.2, 19.0, 3.6], 'table_edge')
        post(m, f'arm_post_{side}', x, 3.4, 11.4, 17.4, 1.1, 'table')
    m.box('rail_mid', [2.6, 3.7, 7.4], [13.4, 4.5, 8.4], 'table')
    m.box('seat', [1.6, 9.6, 1.8], [14.4, 11.4, 14.2], 'table_edge')
    m.box('cushion', [2.6, 11.4, 2.4], [13.4, 12.8, 12.6], 'robe')
    m.box('cushion_top', [3.6, 12.6, 3.4], [12.4, 13.3, 11.6], 'robe_pale')
    for i, y in enumerate((14.4, 24.6)):
        m.box(f'back_rail_{i}', [2.6, y, 12.7], [13.4, y + 1.8, 13.9], 'table_edge')
    for i in range(3):
        m.box(f'slat_{i}', [8 - 3.4 + i * 2.7, 16.2, 13.0], [8 - 2.0 + i * 2.7, 24.6, 13.6], 'table')
    m.box('crest', [4.6, 26.4, 12.6], [11.4, 28.6, 14.0], 'table_edge')                 # a crest with the coin in it
    m.box('crest_top', [6.0, 28.4, 12.7], [10.0, 30.4, 13.9], 'table_edge')
    m.box('crest_coin', [6.3, 26.5, 12.4], [9.7, 29.9, 14.2], 'coin', full=('north', 'south'), skip=('up', 'down', 'east', 'west'))
    return [m]


@plate
def round_table():
    """A round table top seen from above: the front half (top of the picture) lit, the back half black."""
    n = 88
    u, v = grid(n)
    x, y = u * 2 - 1, v * 2 - 1
    r = np.hypot(x, y)
    grain = soft(n, n, 10, 5)
    board = np.floor((x + 1) * 4)
    ring = .5 + .5 * np.sin(((x + 1) * 4 % 1 * 6 + grain * 6 + board * 2.1) * 1.8 + y * 6)
    wood = ramp(ring * .55 + grain * .45, '3a2a1e', '96744f')
    wood[((x + 1) * 4 % 1) < .08] = (24, 17, 12)
    inlay = (np.abs(r - .8) < .02)
    wood[inlay] = (214, 206, 186)
    side = np.clip((y + .1 * np.sin(x * math.pi)) * 14 + .5, 0, 1)[..., None]
    black = ramp(grain, '020203', '0f0f13')
    black[inlay] = (34, 34, 40)
    rgb = wood * (1 - side) + black * side
    band = np.abs(y + .1 * np.sin(x * math.pi)) < .035
    rgb[band & (r < .92)] = (150, 151, 158)
    return picture(rgb, (r < 1).astype(float))


def sealed_table(mats):
    m = Shape('sealed_table', 'the Sealed Table: round, 2.6 blocks across; this half of it lies in the light with a candle '
              'and a sheet to write on, the other half is black, and something there is looking back. Pivot 8,0,8. The lit '
              'half = front. .seeThrough()', mats)
    c = [8, 0, 8]
    m.box('top', [-12.6, 13.0, -12.6], [28.6, 15.0, 28.6], '@round_table', full=('up', 'down'), skip=('north', 'south', 'east', 'west'))
    tone = lambda lit, dim, dark: (lambda t: lit if t < 80 or t > 280 else dark if 100 < t < 260 else dim)
    m.ring('rim', c, 20.6, (12.7, 15.35), 1.5, tone('table_edge', 'table', 'black'))
    m.ring('apron', c, 18.6, (11.0, 13.0), 1.0, tone('table', 'dark_wood', 'black'))
    for i, (y0, y1, w) in enumerate(((1.6, 3.4, 8.0), (3.2, 5.0, 5.2), (5.0, 9.4, 3.8), (6.2, 8.0, 5.4), (9.4, 11.2, 5.2), (11.0, 13.0, 9.0))):
        post(m, f'pillar_{i}', 8, 8, y0, y1, w, 'table_edge' if i in (1, 3) else 'table')
    for i, theta in enumerate((45, 135, 225, 315)):
        mat = 'table' if i in (0, 3) else 'shadow'
        m.around(f'leg_{i}', c, theta, 7.4, (1.0, 2.8), 2.6, 8.4, mat)
        m.around(f'foot_{i}', c, theta, 11.6, (0, 1.9), 3.4, 3.2, 'table_edge' if mat == 'table' else 'black')
    m.box('page', [4.6, 15.05, -7.6], [11.0, 15.15, 1.0], 'parchment', faces={'up': 'writing'}, skip=('down',))
    m.box('page_2', [6.8, 15.02, -8.6], [13.0, 15.1, -.6], 'parchment', ('y', 22.5, [8, 15, -4]), skip=('down',))
    post(m, 'dish', -3.4, 1.4, 15.0, 15.6, 3.4, 'iron')                               # the candle, and its light
    post(m, 'candle', -3.4, 1.4, 15.5, 19.4, 1.7, 'parchment')
    m.box('wick', *mid(-3.4, 19.8, 1.4, .3, .9, .3), 'black')
    m.box('flame', *mid(-3.4, 21.2, 1.4, 1.0, 2.2, 1.0), 'white', ('y', 45.0, [-3.4, 21, 1.4]))
    m.puff('light', [-3.4, 21.0, 1.4], 7, 7, '@puff_thin')
    for i, (x, z, h) in enumerate(((17.4, -1.4, .9), (18.4, .8, .5), (16.2, 1.0, 1.3))):               # what you put down
        m.disc(f'coin_{i}', [x, 15.2, z], 1.4, (-.2, h), 'coin_edge', 'y')
    for i, (x, y, z, w, h, mat) in enumerate(((8, 18.4, 25.0, 24, 15, '@puff_dark'), (-3, 16.8, 20.4, 16, 9, '@puff_dark'),
                                              (19, 16.8, 20.4, 16, 9, '@puff_dark'), (8, 21.6, 23.4, 13, 13, '@puff_dark'))):
        m.puff(f'dark_{i}', [x, y, z], w, h, mat, lying=0 < i < 3)
    for i, side in enumerate((-1, 1)):                                                # two eyes, patient
        m.box(f'gaze_{i}', *mid(8 + side * 1.9, 22.0, 17.4, 1.5, .55, .2), 'eye')
    for i, theta in enumerate((135, 157.5, 180, 202.5, 225)):                         # the cloth of dark hanging on that side
        m.around(f'drop_{i}', c, theta, 21.4, (1.6 + i % 2 * 2.4, 13.4), 8.4, .06, 'shadow_tatter', full=('north', 'south', 'east', 'west'),
                 skip=('up', 'down'))
    return [m]


def unknown_hand(mats):
    models = []
    for step, hints in frames(3):
        m = Shape(f'unknown_hand_{step}', 'what sits across the Sealed Table: a hand too long, out of the dark at the back, '
                  'pushing a covered thing toward you. 3 steps: 0 only its fingers show, 2 it has reached across '
                  '(.frames(3).smooth()). Up to 2.8 blocks long. Points to the front. Pivot 8,0,8 = the table top. '
                  '.seeThrough()', mats, hints)
        z = 17.5 - step * 7.0                                                         # the wrist
        tips = hand(m, 'hand', [8, 4.2, z], [0, 0, -1], [1, 0, 0], [0, 1, 0], 1.45, 'shadow', [.05, .26, .22, .2, .24], .9 - step * .1, 1.75,
                    'thread_gray')
        back = min(28.0, z + 14)
        for i, (dy, w) in enumerate(((0, 3.0), (.3, 3.3), (.7, 3.7))):                    # wrist, thin forearm, sleeve of rags
            a, b = z - .5 + (back - z) * i / 3, z + (back - z) * (i + 1) / 3 + .4
            m.box(f'arm_{i}', [8 - w / 2, 3.0 + dy, a], [8 + w / 2, 3.0 + dy + w * .8, min(32, b)], 'shadow')
        for i, x in enumerate((-1, 0, 1)):                                                 # bones showing through
            m.box(f'bone_{i}', [8 + x * 1.7 - .22, 5.75, z - 5.8], [8 + x * 1.7 + .22, 6.1, z - .4], 'thread_gray')
        sheet_ns(m, 'rag', 4.6, 0.0, 11.4, 7.6, min(30.0, z + 9), 'shadow_tatter')
        sheet_ew(m, 'rag_l', min(20, z + 4), .2, min(30.6, z + 14.6), 6.4, 5.6, 'shadow_tatter')
        sheet_ew(m, 'rag_r', min(20, z + 4), .2, min(30.6, z + 14.6), 6.4, 10.4, 'shadow_tatter')
        tip = min(t[2] for t in tips)
        g = max(-13.4, tip - 2.6)                                                          # the covered thing
        post(m, 'thing', 8, g, 0, 3.6, 4.6, 'robe')
        post(m, 'thing_top', 8, g, 3.4, 4.8, 3.0, 'robe')
        m.box('thing_knot', *mid(8, 5.3, g, 1.4, 1.4, 1.4), 'thread_white', ('y', 45.0, [8, 5.3, g]))
        m.box('thing_cord', [5.5, 1.6, g - 2.5], [10.5, 2.1, g + 2.5], 'thread_white')
        for i, (x, y, w, h) in enumerate(((8, 7, 24, 18), (1.5, 5, 13, 12), (14.5, 5, 13, 12), (8, 12.5, 14, 12))):
            m.puff(f'dark_{i}', [x, y, 25.4 if i else 25.2], min(w, 13.2), h, '@puff_dark')
            m.flat(f'veil_{i}', [x, y, 22.6 + i * .4], w, h, '@puff_dark')
        models.append(m)
    return models


def skim_purse(mats):
    models = []
    c = [8, 0, 8]
    for step, hints in frames(2):
        m = Shape(f'skim_purse_{step}', 'Skim: a small leather purse in the air with its mouth open, drawing coins in on '
                  'threads of black and white. 2 steps: 0 the coins far, 1 the coins near and the purse fuller '
                  '(.frames(2).smooth()). 1 block tall, 2 wide with its threads. Pivot 8,8,8 = its middle.', mats, hints)
        f = step * .7
        m.disc('base', [8, 1.2, 8], 4.0 + f, (0, 1.4), 'leather', 'y')
        m.disc('belly_low', [8, 2.2, 8], 5.4 + f, (0, 2.6), 'leather', 'y')
        m.disc('belly', [8, 4.4, 8], 6.0 + f, (0, 3.2), 'leather', 'y')
        m.disc('shoulder', [8, 7.4, 8], 4.8 + f * .6, (0, 1.6), 'leather', 'y')
        m.disc('neck', [8, 8.8, 8], 3.2, (0, 1.7), 'leather', 'y')
        m.disc('cord', [8, 9.1, 8], 3.65, (0, .9), 'rope', 'y')
        for i in range(8):                                                            # the ruffle round its mouth
            m.around(f'ruffle_{i}', c, i * 45, 3.7 + (i % 2) * .5 + f * .4, (10.3, 12.9 - i % 2 * .7), 2.7, .8, 'leather')
        m.disc('inside', [8, 10.2, 8], 3.0, (0, .5), 'black', 'y')
        for side in (-1, 1):                                                          # the ends of its cord
            m.path(f'tail_{side}', [[8 + side * 1.0, 9.6, 4.4], [8 + side * 2.0, 8.4, 3.2], [8 + side * 2.4, 6.0, 1.9 - f]], .5, 'rope')
            m.box(f'bead_{side}', *mid(8 + side * 2.4, 5.6, 1.8 - f, 1.1, 1.1, 1.1), 'black' if side < 0 else 'white')
        m.box('patch', [6.2, 4.6, 1.55 - f], [9.8, 7.4, 1.95 - f], 'glove', faces={'north': 'wax'})
        for i in range(6):                                                            # coins on threads, falling in
            a = i * math.tau / 6 + .35
            far, high = (15.0 - step * 3.2) * (1 - .12 * (i % 2)), 15.5 + (i * 2.3) % 5 - step * 1.0
            end = np.array([8 + math.cos(a) * far, high, 8 + math.sin(a) * far])
            pts = []
            for j in range(9):
                t = j / 8
                p = np.array([8, 11.0, 8]) * (1 - t) + end * t
                p[1] += math.sin(t * math.pi) * 4.2
                pts.append(p)
            m.path(f'thread_{i}', pts, .42, 'thread_black' if i % 2 else 'thread_white', ext=.22)
            axis = 'zxy'[i % 3]
            m.disc(f'coin_{i}', end, 1.9, (-.35, .35), 'gold', axis)
            m.disc(f'coin_{i}_in', end, 1.1, (-.5, .5), 'gold', axis)
        for i, (x, z, y) in enumerate(((7.0, 7.4, 10.9), (9.2, 8.6, 11.2), (8.0, 9.6, 10.8))):
            m.box(f'full_{i}', *mid(x, y + f * .5, z, 2.4, .7, 2.4), 'gold', ('z' if i % 2 else 'x', 22.5, [x, y, z]))
        models.append(m)
    return models


# ------------------------------------------------------------------ 3. the Overseer

@plate
def iris():
    """Gray glass: a black pupil, rays, one half answering light and one half dark."""
    u, v = grid(48)
    x, y = u * 2 - 1, v * 2 - 1
    r, a = np.hypot(x, y), np.arctan2(y, x)
    rays = .5 + .5 * np.sin(a * 24 + soft(48, 48, 5, 3) * 7)
    side = np.clip((x + .3 * np.sin(y * math.pi)) * 3 + .5, 0, 1)
    rgb = ramp(rays * .45 + side * .55, '2e3037', 'd4d6dc')
    rgb[r > .86] = (24, 25, 30)
    rgb[(r > .5) & (r < .56)] = (92, 94, 102)
    rgb[r < .34] = (5, 5, 8)
    rgb[np.hypot(x + .32, y + .38) < .15] = (255, 255, 255)
    return picture(rgb, (r < 1).astype(float))


def overseer_eye(mats):
    models = []
    c = [8, 8, 8]
    for step, hints in frames(3):
        opening = (.06, .55, 1.0)[step]
        m = Shape(f'overseer_eye_{step}', 'the Overseer\'s eye: lids of pale stone round an eye of gray glass, in two rings with '
                  'marks cut in them. 2.9 blocks across. 3 steps: 0 shut, 1 half open, 2 wide open (.frames(3).smooth()). It looks '
                  'to the front (its back is a smooth stone shell). Pivot 8,8,8 = its middle.', mats, hints)
        m.ring('outer', c, 21.4, (-1.3, 1.3), 2.0, 'stone_pale', 'z', lap=.93)
        m.ring('outer_in', c, 20.0, (-.7, .7), 1.0, lambda t: 'thread_gray' if t % 180 == 90 else 'white' if 90 < t < 270 else 'black', 'z')
        m.ring('inner', c, 16.6, (-.8, .8), .9, 'dark_iron', 'z')
        for i in range(8):                                                            # marks between the rings, points outside
            theta = i * 45
            m.around(f'mark_{i}', c, theta, 18.3, (-.6, .6), 1.3 if i % 2 else 2.0, 2.6, 'glass_pale' if i % 2 else 'white', 'z')
            if i % 2 == 0:
                m.around(f'point_{i}', c, theta, 22.6, (-.9, .9), 2.6, 1.6, 'stone_pale', 'z')
        # the eyeball: discs stepping forward
        for i, (r, z0, z1) in enumerate(((13.2, 0.0, 2.4), (12.0, 2.2, 3.6), (9.8, 3.4, 4.5))):
            m.disc(f'ball_{i}', c, r * (1 if i else .98), (-z1, -z0), 'eye')
        m.disc('shell', c, 13.6, (-.2, 3.0), 'stone_pale')
        m.disc('shell_b', c, 9.4, (2.8, 4.6), 'stone_pale')
        m.disc('shell_c', c, 4.6, (4.4, 5.6), 'stone_dark')
        m.disc('iris_rim', c, 7.4, (-5.2, -4.2), 'dark_iron')
        m.box('iris', [1.2, 1.2, 2.55], [14.8, 14.8, 2.7], '@iris', full=('north',), skip=('south', 'up', 'down', 'east', 'west'))
        # the lids: nine columns whose edges follow the shape of an eye
        def edge(i):
            return 9.6 * max(0.0, 1 - ((i - 4) / 4.35) ** 2) ** .8 * opening

        for i in range(9):
            x = 8 + (i - 4) * 3.4
            outer = math.sqrt(max(0, 15.2 ** 2 - (x - 8) ** 2)) + .4
            z = 1.6 + abs(i - 4) ** 1.6 * .26
            for side, word in ((1, 'up'), (-1, 'low')):
                k = 1.0 if side > 0 else .82
                h = min(edge(i) * k, outer - .8)
                y = sorted((8 + side * h, 8 + side * outer))
                m.box(f'lid_{word}_{i}', [x - 1.75, y[0], z], [x + 1.75, y[1], 8.6], 'stone_smooth')
                m.box(f'brow_{word}_{i}', [x - 1.75, 8 + side * (h + (outer - h) * .55) - .35, z - .45],
                      [x + 1.75, 8 + side * (h + (outer - h) * .55) + .35, z + .2], 'stone_pale')
                outward = i + (1 if i > 4 else -1 if i < 4 else 0)                      # down to the next column's edge: one line
                low = 8 + side * (min(h, edge(outward) * k) - .15 if i not in (0, 8) else h - .15)
                y = sorted((low, 8 + side * (h + 1.0)))
                m.box(f'lash_{word}_{i}', [x - 1.8, y[0], z - .7], [x + 1.8, y[1], z + .4], 'stone_dark')
        for side in (-1, 1):                                                          # the corners of the eye
            m.box(f'corner_{side}', *mid(8 + side * 15.6, 8, 7.0, 3.4, 3.4, 3.0), 'stone_dark', ('z', 45.0, [8 + side * 15.6, 8, 7]))
        models.append(m)
    return models


def overseer_halo(mats):
    m = Shape('overseer_halo', 'worn behind the head by an Overseer: two thin rings, half black and half white and gray where '
              'they meet, with twelve marks between them. 1.7 blocks across. Upright, the same from both sides. Pivot 8,8,8 '
              '= its middle.', mats)
    c = [8, 8, 8]
    tone = lambda t: 'thread_gray' if t % 180 == 90 else 'white' if 90 < t < 270 else 'black'
    other = lambda t: 'thread_gray' if t % 180 == 90 else 'black' if 90 < t < 270 else 'white'
    m.ring('outer', c, 13.0, (-.35, .35), .8, tone, 'z')
    m.ring('inner', c, 9.4, (-.3, .3), .55, other, 'z')
    for i in range(16):
        theta = i * 22.5
        if i % 4 == 0:                                                                # four pointers through both rings
            m.around(f'pointer_{i}', c, theta, 12.0, (-.55, .55), .9, 7.6, 'stone_pale', 'z')
            m.around(f'tip_{i}', c, theta, 16.4, (-.35, .35), .5, 1.8, 'white', 'z')
        elif i % 2 == 0:
            m.around(f'mark_{i}', c, theta, 11.2, (-.45, .45), 1.5, 1.5, 'glass_pale', 'z')
        else:
            m.around(f'tick_{i}', c, theta, 11.2, (-.25, .25), .45, 2.2, 'thread_gray', 'z')
    return [m]


def hexagon(x, y):
    """Distance from the middle in a hexagon with flat sides left and right (1 = its edge)."""
    return np.maximum(np.abs(x), np.abs(x) * .5 + np.abs(y) * .8660254)


@plate
def hex_pane():
    n = 64
    u, v = grid(n)
    x, y = (u * 2 - 1) * 1.0, v * 2 - 1
    h = hexagon(x * 1.0, y) / .866
    grain = soft(n, n, 12, 8)
    streak = (np.abs(x * .8 + y - .15) < .07) | (np.abs(x * .8 + y + .12) < .025)
    a = .20 + grain * .16 + np.clip(h - .55, 0, 1) * .75 + streak * .22
    rgb = ramp(grain * .5 + .35 + streak * .4, '6f727a', 'fafafc')
    return picture(rgb, np.where(h < .95, a, 0))


@plate
def hex_rim():
    """The pane's frame and the net of smaller cells in it, half dark and half light."""
    n = 64
    u, v = grid(n)
    x, y = u * 2 - 1, v * 2 - 1
    h = hexagon(x, y) / .866
    side = np.clip(x * 5 + .5, 0, 1)
    rgb = ramp(side, '101014', 'f6f6f8')
    rgb[np.abs(x) < .1] = (150, 151, 158)
    edge = ((h > .87) & (h < 1.0)).astype(float)
    inner = ((np.abs(h - .5) < .035)).astype(float) * .85
    a = np.arctan2(y, x)
    spokes = ((np.abs(np.sin(a * 3 + math.pi / 2)) < .07 / np.maximum(h, .05)) & (h > .5) & (h < .88)).astype(float) * .6
    return picture(rgb, np.maximum(np.maximum(edge, inner), spokes))


def protection_panel(mats):
    m = Shape('protection_panel', 'Protection: one six-sided pane of gray glass, its rim half black and half white, a stone knot '
              'at each corner. 1.8 blocks tall, stands on a corner; put several side by side. Upright, both sides alike. Pivot '
              '8,8,8 = its middle. .seeThrough().glow()', mats)
    m.flat('pane', [8, 8, 8], 28, 28, '@hex_pane')
    m.flat('rim_front', [8, 8, 7.35], 28, 28, '@hex_rim')
    m.flat('rim_back', [8, 8, 8.65], 28, 28, '@hex_rim')
    r = 14.0 * .93
    for i in range(6):
        a = math.radians(i * 60 + 30)
        x, y = 8 + math.cos(a) * r, 8 + math.sin(a) * r
        m.box(f'knot_{i}', *mid(x, y, 8, 2.2, 2.2, 2.2), 'stone_pale', ('z', 45.0, [x, y, 8]))
        m.box(f'knot_{i}_in', *mid(x, y, 8, 1.0, 1.0, 2.7), 'black' if x < 8 else 'white', ('z', 45.0, [x, y, 8]))
    for i in (0, 1):                                                              # the two upright sides are real bars
        x = 8 + (i * 2 - 1) * 14 * .81
        m.box(f'bar_{i}', [x - .5, 2.6, 7.4], [x + .5, 13.4, 8.6], 'white' if i else 'black')
    m.disc('eye', [8, 8, 8], 2.0, (-.5, .5), 'dark_iron')
    m.box('eye_in', *mid(8, 8, 8, 1.7, 1.7, 1.5), 'white', ('z', 45.0, [8, 8, 8]))
    return [m]


def glyph(m, draw, k):
    """A 16x16 symbol (drawn on a Pen) as solid stone round the middle of the model, k model pixels for each of its own: whites
    stand out furthest, grays less, black is the ground behind them."""
    p = Pen(16)
    draw(p)
    wide = Image.new('RGBA', (18, 18), (0, 0, 0, 0))                                  # room for the outline on every side
    wide.paste(p.img, (1, 1))
    px, n = outlined(wide).load(), 0

    def tone(c):
        if c[3] < 40:
            return None
        if c[0] - c[2] > 40:
            return 'gold'
        return 'eye' if c[0] > 230 else 'black' if c[0] < 40 else 'stone_smooth' if c[0] > 180 else 'thread_gray'

    cell = [[tone(px[x, y]) for x in range(18)] for y in range(18)]
    for y in range(18):
        for x in range(18):
            mat = cell[y][x]
            if not mat:
                continue
            w = h = 1
            while x + w < 18 and cell[y][x + w] == mat:
                w += 1
            while y + h < 18 and all(cell[y + h][x + i] == mat for i in range(w)):
                h += 1
            for j in range(h):
                for i in range(w):
                    cell[y + j][x + i] = None
            deep = {'eye': 1.6, 'gold': 1.4, 'stone_smooth': 1.25, 'thread_gray': 1.1, 'black': .8}[mat]
            # the picture's left is the reader's left, and the reader stands in front: that is +X
            m.box(f'cut_{n}', [8 - (x + w - 9) * k, 8 - (y + h - 9) * k, 8 - deep], [8 - (x - 9) * k, 8 - (y - 9) * k, 8 + deep], mat)
            n += 1


def words(mats):
    """The glyph of each word as solid stone (its 16x16 picture cut out in boxes), standing in a broken ring."""
    says = {'word_halt': 'Halt: two posts and a bar', 'word_silence': 'Silence: a mouth sewn shut',
            'word_exile': 'Exile: thrown out of the ring', 'word_release': 'Release: an open lock'}
    models = []
    for name, draw in WORDS.items():
        m = Shape(name, f'a Word of Order, {says[name]}. A solid glyph 1 block tall in a ring half black, half white. Upright; '
                  'read it from the front. Pivot 8,8,8 = its middle. .glow()', mats)
        glyph(m, draw, 1.0)
        c = [8, 8, 8]
        m.ring('ring', c, 12.4, (-.7, .7), 1.3, lambda t: 'white' if 90 < t < 270 else 'black', 'z', skip=(4, 12))
        m.ring('ring_in', c, 11.2, (-.3, .3), .5, 'thread_gray', 'z', skip=(3, 4, 5, 11, 12, 13))
        for theta in (0, 180):
            m.around(f'stud_{theta}', c, theta, 13.8, (-.9, .9), 2.0, 1.8, 'stone_pale', 'z')
        for theta in (90, 270):
            m.around(f'gem_{theta}', c, theta, 12.4, (-.5, .5), 1.5, 1.5, 'thread_gray', 'z')
        models.append(m)
    return models


# ------------------------------------------------------------------ 4. the Vortex

def vortex_core(mats):
    models = []
    c = np.array([8.0, 8.0, 8.0])
    for step, hints in frames(4):
        m = Shape(f'vortex_core_{step}', 'the heart of the Vortex: two black threads and two white ones, wound from pole '
                  'to pole into a ball and still being drawn in from outside, gray where they run together. 2.8 blocks across. 4 steps of one turn that starts '
                  'over (show 0,1,2,3,0...; step them, do not .smooth()). Pivot 8,8,8 = its middle. .seeThrough().unshaded()', mats)
        for i in range(4):
            start, black, side = i * math.pi / 2 + step * math.pi / 4, i % 2 == 0, 1 if i % 2 == 0 else -1
            mat = 'thread_black' if black else 'thread_white'
            for n in (0, 1):                                                          # the ball: eight lanes from pole to pole
                pts = []
                for j in range(9):
                    t = .1 + j / 8 * .8
                    a, r = start + n * math.pi / 4 + t * math.pi * 1.1, math.sin(t * math.pi) * 6.9
                    pts.append(c + [math.cos(a) * r, math.cos(t * math.pi) * 7.4, math.sin(a) * r])
                m.path(f'wound_{i}_{n}', pts, 1.9, lambda t, b=mat: 'thread_gray' if t < .13 or t > .87 else b, ext=.35)
            pts = []                                                                  # and the thread it is winding in
            for j in range(15):
                t = j / 14
                a, r = start + 1.0 + t * math.pi * 1.35, 7.2 + 14.6 * t ** .9
                pts.append(c + [math.cos(a) * r, side * 5.4 * math.cos(t * math.pi * 1.25), math.sin(a) * r])
            m.path(f'arm_{i}', pts, lambda t: 2.0 - 1.35 * t, lambda t, b=mat: 'thread_gray' if t > .9 or .33 < t < .47 else b, ext=.3)
        m.disc('pole', list(c), 3.6, (-7.8, 7.8), 'thread_gray', 'y')
        m.puff('haze', list(c), 30, 20, '@puff_thin', lying=True)
        for i in range(8):                                                            # drops of either colour thrown out
            a, r = i * math.pi / 4 + step * math.pi / 4 + .3, 15.5 + (i % 2) * 5.0
            y = 8 + ((i % 4) - 1.5) * 3.4
            m.box(f'drop_{i}', *mid(8 + math.cos(a) * r, y, 8 + math.sin(a) * r, 1.2, 1.2, 1.2), 'thread_black' if i % 2 else 'thread_white')
        models.append(m)
    return models


def vortex_knot(mats):
    models = []
    for step, hints in frames(2):
        k = 1 + step * .16
        m = Shape(f'vortex_knot_{step}', 'the knot that ties a party into the Vortex, worn at the chest: one thread black, one '
                  'white, through each other three times. 0.8 blocks across, upright, front and back alike. 2 steps: tight, '
                  'loose (.frames(2).smooth(), like a pulse). Pivot 8,8,8 = its middle; scale 0.5.', mats, hints)
        n = 30
        pts = []
        for i in range(n + 1):
            a = i / n * math.tau
            x = math.sin(a) + 2 * math.sin(2 * a)
            y = math.cos(a) - 2 * math.cos(2 * a)
            pts.append([8 + x * 2.0 * k, 8 + y * 2.0 * k, 8 + math.sin(3 * a) * 1.1])
        m.path('strand', pts, 1.25, lambda t: 'thread_gray' if abs(t - .5) < .035 or t < .035 or t > .965 else
               'thread_black' if t < .5 else 'thread_white', ext=.18)
        for side, mat in ((-1, 'thread_black'), (1, 'thread_white')):                      # loose ends
            m.path(f'end_{side}', [[8 + side * 1.0, 3.0, 7.4], [8 + side * 1.8, .8, 6.9], [8 + side * (2.2 + step * .6), -2.2, 7.3]], .9, mat)
        m.box('heart', *mid(8, 8, 8, 2.2 * k, 2.2 * k, 2.2), 'glass_pale', ('z', 45.0, [8, 8, 8]))
        models.append(m)
    return models


def vortex_thread(mats):
    m = Shape('vortex_thread', 'one block of a trade in the Vortex: a black thread and a white one twisted once round each other '
              'along Y, from 0 to 16, so blocks of it join end to end. Pivot 8,0,8 = its lower end. Stretch it with '
              'scale(x, y, z) or repeat it; spin it to make it run.', mats)
    n = 10
    for i, mat in enumerate(('thread_black', 'thread_white')):
        pts = [[8 + math.cos(j / n * math.tau + i * math.pi) * 1.25, 16 * j / n, 8 + math.sin(j / n * math.tau + i * math.pi) * 1.25]
               for j in range(n + 1)]
        for j in range(n):
            p, q = np.array(pts[j]), np.array(pts[j + 1])
            pad = 0.0 if j in (0, n - 1) else .12
            m.seg(f'strand_{i}_{j}', p, q, 1.5, mat, pad)
    m.box('core', [7.45, 0, 7.45], [8.55, 16, 8.55], 'thread_gray')
    return [m]


# ------------------------------------------------------------------ 5. the first fog forms

def wisp(m, name, c, theta, r, y, w, h, lean=0.0, mat='@wisp', turned=False):
    """A tongue of fog at a place round the body: along its outline, or (turned) standing away from it."""
    full, skip = ('north', 'south', 'east', 'west'), ('up', 'down')
    m.around(name, c, theta, r + lean, (y, y + h), .06 if turned else w, w if turned else .06, mat, full=full, skip=skip)


def fog_incomplete(mats):
    models = []
    c = [8, 0, 8]
    for step, hints in frames(3):
        m = Shape(f'fog_incomplete_{step}', 'the Incomplete Mythical Form, worn: wisps of gray fog leaking off the outline of the '
                  'body at the shoulders, hands, hips and feet, thicker behind; face and chest stay free. 3 steps of drifting '
                  '(.frames(3).smooth(), to and fro). Made for a body 2 blocks tall. Pivot 8,0,8 = the feet. .seeThrough().unshaded()', mats, hints)
        s = step - 1
        spots = []                                                                    # angle, radius, foot, width, height
        for i in range(16):
            theta = i * 22.5
            if i in (0, 1, 2, 14, 15):                                                       # nothing in front of the body
                continue
            behind = 1.0 if 5 <= i <= 11 else .75
            for j, y in enumerate((-.5, 5.5, 11.5, 17.0)):
                if (i * 5 + j * 3) % 5 < 2:
                    continue
                w = (6.0 + (i * 7 + j) % 3) * behind
                spots.append((theta, 6.2 + (i * 3 + j * 5) % 4 * .6 + (2.7 if i in (3, 4, 5, 11, 12, 13) else 0), y + (i * 11 + j * 7) % 5 * 1.25, w,
                              (10 + (i * 3 + j * 2) % 4) * behind))
        for i, (theta, r, y, w, h) in enumerate(spots):
            wave = math.sin(i * 2.4 + step * 1.6)
            wisp(m, f'wisp_{i}', c, theta, r + wave * .5, y + s * 1.5 * (.6 + i % 3 * .3) + wave * .6, w, min(h, 31 - y - 2.6), 0, turned=i % 4 == 0)
        for i, (x, y, z, w) in enumerate(((.4, 24.6, 9.4, 7), (15.6, 24.6, 9.4, 7), (-1.2, 11.0, 7, 6), (17.2, 11.0, 7, 6), (8, 29.0, 13.6, 7),
                                          (5, 17.0, 15.6, 9), (2.0, 2.0, 9.6, 8), (14.0, 2.0, 9.6, 8))):
            a = i * 1.9 + step * 1.5
            m.puff(f'leak_{i}', [x + math.cos(a) * .7, max(y + s * .9, w * .4 - 1.0), z + math.sin(a) * .5], w, w * .8, '@puff_thin')
        models.append(m)
    return models


def face(m, name, c, k, gape=0.0, drift=0.0):
    """A face in the fog, looking to the front: hollow eyes with a point of light, a mouth. gape: 0 still .. 1 crying out."""
    x, y, z = c

    def front(part, px, py, pz, w, h, mat):                                           # seen from the front only
        m.box(f'{name}_{part}', *mid(px, py, pz, w, h, .06), mat, None, ('north',), ('south', 'up', 'down', 'east', 'west'))

    front('skin', x, y, z, 11.5 * k, 14 * k, '@visage')
    for side in (-1, 1):
        ex, ey = x + side * (2.2 + drift * .2) * k, y + (1.7 + side * drift * .3) * k
        front(f'eye_{side}', ex, ey, z - .2, (2.7 + gape * .2) * k, (2.5 + gape * .8) * k, '@hollow')
        front(f'spark_{side}', ex, ey, z - .4, .38 * k, .38 * k, 'eye')
    front('mouth', x + drift * .3 * k, y - (3.7 + gape * .3) * k, z - .2, (3.8 - gape * .9) * k, (1.3 + gape * 3.2) * k, '@hollow')


@plate
def fog_person():
    """The outline of a person, standing, in fog that frays at every edge and runs out at the feet."""
    w, h = 60, 76
    u, v = grid(w, h)
    x = np.abs(u * 2 - 1)
    half = np.interp(v, [0, .05, .11, .17, .215, .26, .31, .42, .56, .68, .82, .93, 1], [.0, .17, .23, .20, .13, .22, .44, .42, .34, .36, .5, .74, .9])
    n, fine = soft(w, h, 12, 41), soft(w, h, 6, 43)
    a = (half * (1.1 + (n - .5) * .5) - x) / (.10 + .22 * v ** 2) + (fine - .5) * .8
    a = np.clip(a, 0, 1) * (.72 + n * .35) * np.clip((1 - v) * 6, 0, 1) * (1 - .35 * v ** 3)
    swirl = .5 + .5 * np.sin(v * 17 + np.sin(u * 7 + n * 5) * 1.7 + n * 6)
    return picture(ramp(.2 + n * .45 + swirl * .38 - v * .18 + x * .15, '4a4b53', 'f3f3f5'), np.clip(a, 0, .93))


def fog_body(mats):
    models = []
    for step, hints in frames(4):
        a = step * math.pi / 2
        m = Shape(f'fog_body_{step}', 'the Mythical Form at Vortex Weaver: a body that is only fog, 2 blocks tall, with your face '
                  'drifting somewhere in it (it wanders from the head to the chest and back). 4 steps that start over '
                  '(.frames(4); .smooth() between them works). Pivot 8,0,8 = under it. Face = front. .seeThrough().unshaded()', mats, hints)
        w = lambda i, k=.8: math.sin(a + i * 1.7) * k
        m.puff('body', [8 + w(0, .4), 15.2 + w(1, .3), 8.4 + w(2, .3)], 25, 30.5 + w(3, .6), '@fog_person')          # one body, so no seams
        for side in (-1, 1):
            i = 3 + side
            m.puff(f'arm_{side}', [8 + side * 8.4 + w(i + 2, .6), 15.0 + w(i, .8), 6.4 - side * 1.0], 7, 15.5, '@puff_a')
            m.puff(f'hand_{side}', [8 + side * 9.8 + w(i + 3, .8), 7.4 + w(i + 1, 1.0), 4.0 - side * 1.4], 4.6, 5.4, '@puff_b')
        for i in range(8):                                                            # it frays upward all round
            wisp(m, f'fray_{i}', [8, 0, 8], i * 45 + 22.5, 8.8 + i % 3 + w(i, .8), (.6, 8.0, 14.6)[i % 3] + w(i + 2, 1.0), 6, 11.5, 0, turned=i % 4 == 0)
        fx, fy = 8 + (0, 1.6, .4, -1.8)[step], (24.6, 21.6, 18.0, 21.8)[step]
        face(m, 'face', [fx, fy, 1.4 - (.2, .4, .8, .4)[step]], .86, (.1, .5, .9, .4)[step], w(3, 1.0))
        models.append(m)
    return models


def fog_face(mats):
    models = []
    for step, hints in frames(2):
        m = Shape(f'fog_face_{step}', 'only the face that drifts in the fog, 1 block tall: hollow eyes with a point of light, a '
                  'mouth. 2 steps: 0 still, 1 crying out (.frames(2).smooth()). It looks to the front; nothing behind it but '
                  'fog. Pivot 8,8,8 = its middle. .seeThrough().unshaded()', mats, hints)
        for i, (dx, dy, dz, size) in enumerate(((.8, .6, 2.0, 17), (-1.2, 1.4, 4.2, 16), (.6, -1.0, 6.6, 13))):
            m.flat(f'behind_{i}', [8 + dx * (1 + step * .7), 8 + dy + step * .5, 7.6 + dz], size, size * 1.05, '@puff_b' if i % 2 else '@puff_a')
        m.puff('trail', [8 - step * .6, 8.6 + step, 17.0], 8, 11, '@puff_thin')
        face(m, 'face', [8, 8, 7.6], 1.2, step * 1.0, step * .8)
        for side in (-1, 1):
            wisp(m, f'lock_{side}', [8, 0, 9], 180 - side * 67.5, 7.0 + step * .6, 3.4 + step * 1.4, 7, 13)
        models.append(m)
    return models


IRON = ['dark_iron', 'iron', 'glass_pale', 'white', 'black', 'thread_gray', 'shadow', 'shadow_tatter', 'streak', 'streak_r']
TABLE = ['table', 'table_edge', 'dark_wood', 'shadow', 'shadow_tatter', 'iron', 'robe_pale', 'robe_dark', 'hem', 'coin', 'coin_edge', 'glove',
         'glove_seam', 'white', 'black', 'robe', 'parchment', 'writing', 'eye', 'thread_gray', 'thread_white', 'thread_black', 'leather', 'rope',
         'wax', 'gold']
WATCH = ['stone_pale', 'stone_smooth', 'stone_dark', 'dark_iron', 'glass_pale', 'white', 'black', 'thread_gray', 'eye']
WEB = ['thread_black', 'thread_white', 'thread_gray', 'stone_pale', 'glass_pale', 'eye']

BUILDERS = {                                    # one atlas each: (its builders, its materials, the texture's seed)
    'ambition': ((ambition_crown, ambition_brand, reach_fist, unbound), IRON, 21),
    'under_table': ((offer_table, dealing_hand, third_chair, sealed_table, unknown_hand, skim_purse), TABLE, 22),
    'overseer': ((overseer_eye, overseer_halo, protection_panel, words), WATCH, 23),
    'vortex': ((vortex_core, vortex_knot, vortex_thread, fog_incomplete, fog_body, fog_face), WEB, 24),
}


def main(assets):
    return build(assets, BUILDERS)


if __name__ == '__main__':
    print('\n'.join(main(sys.argv[1])))
