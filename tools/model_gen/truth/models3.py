"""The last third of the Chaos Mist pathway's models (Blasphemer, Truth, Chaos Mist).

Run from the repository root (generate.py runs this and everything else):
    python3 tools/model_gen/truth/models3.py src/main/resources/assets/circle_of_inevitability

Made like models2.py: shapes from kit.py, materials from textures.py; every JSON's "credit" says what it is, where its pivot is and
how to play it. Front = north (-Z); right = +X. A flaw's emblem is a drawing in FLAWS; its solid model follows from it.
"""
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from kit import Shape, build, grid, picture, plate, ramp, soft  # noqa: E402
from models import mid  # noqa: E402
from models2 import frames, glyph, wisp  # noqa: E402
from pictures import BLACK, BRASS_LIGHT, GRAY, PALE, WHITE  # noqa: E402

MIDDLE = [8, 8, 8]
FOOT = [8, 0, 8]


# ------------------------------------------------------------------ 1. Blasphemy

def divide_plate(step):
    """A circle, half black and half white; step by step the line between them eats both."""
    n = 128
    u, v = grid(n)
    x, y = u * 2 - 1, v * 2 - 1
    r, a = np.hypot(x, y), np.arctan2(y, x)
    line = x + .34 * np.sin(y * math.pi)
    grain, big = soft(n, n, 5, 60 + step), soft(n, n, 22, 61)
    rgb = np.where((line > 0)[..., None], ramp(big, 'e2e3e7', 'ffffff'), ramp(big, '060609', '1c1c22'))
    for cx, cy, dark in ((0, .5, False), (0, -.5, True)):                              # the drop of each in the other
        rgb[np.hypot(x - cx, y - cy) < .09] = (12, 12, 16) if dark else (246, 246, 248)
    segment = np.abs(((a / math.tau * 16) % 1) - .5) * 2 > .93
    rgb[segment & (r > .56)] = (128, 129, 136)                                         # cut into sixteen
    rgb[np.abs(r - .56) < .012] = (128, 129, 136)
    rgb[np.abs(r - .84) < .010] = (128, 129, 136)
    reach = (.05, .46, 1.25)[step]
    eaten = np.clip((reach * (.45 + grain * 1.1) - np.abs(line)) * 7, 0, 1)
    eaten = np.maximum(eaten, np.clip((reach * .62 * (.4 + grain * 1.2) - (1 - r)) * 9, 0, 1))
    gray = ramp(grain * .6 + big * .4, '5f6168', 'c4c5ca')
    rgb = rgb * (1 - eaten[..., None]) + gray * eaten[..., None]
    alpha = np.clip((1 - r) * 40, 0, 1) * (.96 - eaten * (.08, .3, .5)[step] * (.4 + (1 - grain)))
    return picture(rgb, alpha)


for _step in range(3):
    plate((lambda s: lambda: divide_plate(s))(_step), f'divide_{_step}')


def divide(mats):
    models = []
    for step, hints in frames(3):
        m = Shape(f'divide_{step}', 'Deconstruct: a circle on the ground, one half black and the other white, cut into sixteen '
                  'pieces that lose their colour and come apart. 3 steps: 0 whole, 1 the line between them spreads, 2 all gray '
                  '(.frames(3), not smooth: its picture changes). 2.9 blocks across, almost flat. Pivot 8,0,8 = the ground. '
                  '.seeThrough()', mats, hints)
        m.box('floor', [-14.6, .05, -14.6], [30.6, .11, 30.6], f'@divide_{step}', full=('up', 'down'), skip=('north', 'south', 'east', 'west'))
        rnd = np.random.RandomState(12)
        for i in range(16):
            theta = i * 22.5
            near = min(theta % 180, 180 - theta % 180)                                # 0 = where black and white meet
            lost = near < (1, 50, 91)[step]
            lift, out = (rnd.rand() * (0, .7, 2.6)[step] if lost else 0), (rnd.rand() * (0, .2, .8)[step] if lost else 0)
            mat = 'thread_gray' if lost and step else 'white' if theta > 180 else 'black' if 0 < theta < 180 else 'thread_gray'
            m.around(f'piece_{i}', FOOT, theta, 22.2 + out, (lift, lift + 1.1), 8.4 - (step if lost else 0) * .9, 1.5, mat)
            m.around(f'inner_{i}', FOOT, theta, 12.7, (.05 + lift * .5, .55 + lift * .5), 4.4 - (step if lost else 0) * .6, .6,
                     'thread_gray' if lost and step else 'black' if theta > 180 else 'white' if 0 < theta < 180 else 'thread_gray')
            m.around(f'tooth_{i}', FOOT, theta, 20.0, (.05, .5 + lift * .6), .8, 3.0, mat)
        for i in range(10):                                                           # crumbs along the line
            y = -17 + i * 3.8
            line = -.34 * math.sin(y / 22.6 * math.pi) * -22.6
            s = .8 + rnd.rand() * .8
            p = [8 + line + (rnd.rand() - .5) * step * 6, .5 + rnd.rand() * step * 3.0, 8 - y]
            m.box(f'crumb_{i}', *mid(*p, s, s, s), 'thread_gray', ('y', 45.0, p))
        for i in range(4):
            wisp(m, f'rise_{i}', FOOT, i * 90 + 45, 9.0 + i, .1, 9, 1.0 + step * 5.0)
        models.append(m)
    return models


def sacred_shatter(mats):
    models = []
    for step, hints in frames(3):
        t = (0, .42, 1.0)[step]
        m = Shape(f'sacred_shatter_{step}', 'Profane the Sacred: a halo over a head, breaking. 3 steps: 0 whole, a crack in it, 1 '
                  'in pieces, 2 falling apart (.frames(3).smooth(), quickly). 1.3 blocks across at first, 2.4 at the end. Lies '
                  'level, like a halo. Pivot 8,8,8 = its middle.', mats, hints)
        rnd = np.random.RandomState(3)
        for i in range(16):
            theta, group = i * 22.5, i // 3                                           # it breaks into six pieces
            g = np.random.RandomState(group + 20)
            out, fall = t * (2.0 + g.rand() * 7.0), t * (g.rand() * 9.5 - 2.5)
            gap = t * (.4 + rnd.rand() * 1.4)
            y = 8 - fall - t * rnd.rand() * 1.6
            m.around(f'ring_{i}', [8, y, 8], theta, 8.6 + out, (-.9, .9), 3.75 - gap, 1.5, 'eye' if i % 3 else 'stone_pale')
            m.around(f'lip_{i}', [8, y, 8], theta, 7.5 + out, (-.4, .4), 3.2 - gap, .7, 'glass_pale')
            if i % 2 == 0:                                                            # its rays
                m.around(f'ray_{i}', [8, y, 8], theta, 11.0 + out * 1.12, (-.4, .4), .9, 2.6 + (i % 4 == 0) * 1.4, 'white')
        for i in range(3):                                                            # the crack that starts it
            m.around(f'crack_{i}', [8, 8, 8], 22.5, 8.6 + t * (4 + i * 3), (-1.0 + i * .5 - t * i * 4, -.2 + i * .5 - t * i * 4), .7, 1.9, 'black')
        for i in range(14):                                                           # splinters
            a, s = i * math.tau / 14 + rnd.rand() * .4, .6 + rnd.rand() * .9
            r = 8.6 + t * (rnd.rand() * 11 - 3)
            p = [8 + math.cos(a) * r, 8 + t * (rnd.rand() * 14 - 9), 8 + math.sin(a) * r]
            m.box(f'chip_{i}', *mid(*p, s, s * 1.5, s * .6), 'white' if i % 3 else 'thread_gray', ('xyz'[i % 3], 45.0 - step * 22.5, p))
        models.append(m)
    return models


# ------------------------------------------------------------------ 2. Truth

def tablet_plate(side):
    """Half a tablet of gray stone: lines of small signs cut into it, and one line cut deeper than the rest."""
    w, h = 26, 60
    u, v = grid(w, h)
    n, fine = soft(w, h, 8, 70 + side), soft(w, h, 2.2, 72 + side)
    rgb = ramp(n * .75 + fine * .25, '83858c', 'c9cace')
    rnd = np.random.RandomState(74 + side)
    for row in range(6, h - 5, 5):
        deep = 26 <= row <= 34
        if deep and row != 31:
            continue
        x = 3
        while x < w - 4:
            n_ = rnd.randint(2, 5)
            for i in range(x, min(w - 3, x + n_)):
                up = rnd.randint(0, 3)
                color = (24, 24, 29) if deep else (70, 72, 79)
                rgb[row - (2 if deep else 0):row + 1 + (1 if deep else 0), i] = color
                if up == 0:
                    rgb[max(0, row - 2):row, i] = color
                rgb[row + 1 + (1 if deep else 0), i] = (226, 227, 231)                     # the lower edge of a cut catches the light
            x += n_ + rnd.randint(1, 3)
    edge = np.minimum(np.minimum(u, 1 - u) * w, np.minimum(v, 1 - v) * h)
    rgb[edge < 1] = (92, 94, 101)
    return picture(rgb, np.ones((h, w)))


plate(lambda: tablet_plate(0), 'tablet_left')
plate(lambda: tablet_plate(1), 'tablet_right')


def sentence_tablet(mats):
    models = []
    for step, hints in frames(2):
        gap = 2.6 * (1 - step)
        m = Shape(f'sentence_tablet_{step}', 'This Is the Truth: a tall slab of gray stone in two halves, each with a line cut '
                  'into it, and between them the seal that says one is the other (=). 2 steps: 0 the halves apart and the seal '
                  'not yet pressed, 1 joined (.frames(2).smooth()). 1.9 blocks tall, 1.5 wide. Written on both sides; the seal is '
                  'on both. Pivot 8,0,8.', mats, hints)
        for side, name in ((1, 'left'), (-1, 'right')):                               # +X is the reader's left
            x0 = 8 + side * gap
            x1 = x0 + side * 11.4
            a, b = min(x0, x1), max(x0, x1)
            y = 2.4 + (1 - step) * (1.2 if side > 0 else 0)
            m.box(f'half_{name}', [a, y, 6.2], [b, y + 23, 9.8], 'stone', faces={'north': f'@tablet_{name}', 'south': f'@tablet_{name}'})
            m.box(f'shoulder_{name}', [min(x0, x1 - side * 1.6), y + 23, 6.5], [max(x0, x1 - side * 1.6), y + 25.4, 9.5], 'stone')
            m.box(f'top_{name}', [min(x0, x1 - side * 4.4), y + 25.4, 6.8], [max(x0, x1 - side * 4.4), y + 27.2, 9.2], 'stone')
            m.box(f'edge_{name}', [x1 - .7, y - .2, 5.8], [x1 + .7, y + 22, 10.2], 'black' if side > 0 else 'white')
            for i, (dy, h, d) in enumerate(((1.0, 4.4, .8), (6.4, 3.0, 1.3), (15.4, 4.0, 1.2), (20.0, 2.8, .7))):    # the broken joint
                m.box(f'joint_{name}_{i}', [min(x0, x0 - side * d) if i % 2 == (side > 0) else a, y + dy, 6.6],
                      [max(x0, x0 - side * d) if i % 2 == (side > 0) else b, y + dy + h, 9.4], 'stone_dark')
        m.box('plinth', [-5.6, 0, 3.6], [21.6, 1.4, 12.4], 'stone_dark')
        m.box('step', [-4.6, 1.4, 4.6], [20.6, 2.5, 11.4], 'stone')
        for z, face in ((-1, 'front'), (1, 'back')):                                  # the seal
            zc = 8 + z * (2.3 + (1 - step) * 4.0)
            c = [8, 15.0, zc]
            m.disc(f'seal_{face}', c, 4.4, (-.5, .5), 'stone_smooth')
            m.ring(f'seal_rim_{face}', c, 4.5, (-.8, .8), .9, lambda t: 'white' if 90 < t < 270 else 'black' if t % 180 != 90 else 'thread_gray',
                   'z', n=16)
            for i in (-1, 1):
                m.box(f'equal_{face}_{i}', *mid(8, 15 + i * 1.25, zc + z * .45, 4.8, 1.3, .7), 'black')
        for i, (x, y) in enumerate(((-6.4, 12), (22.6, 18), (-5.6, 24.4), (22.0, 8.4))):       # chips that have not come down
            p = [x, y - step * 1.0, 8 + (i % 2) * 1.6]
            m.box(f'chip_{i}', *mid(*p, 1.4, 2.0, 1.2), 'stone', ('z', 22.5 if i % 2 else 45.0, p))
        models.append(m)
    return models


def greed(p):
    """Fingers closed over a coin."""
    p.oval(4, 1, 12, 9, BRASS_LIGHT)
    p.rect(7.2, 2.6, 8.8, 7, BLACK)
    p.poly([(2.4, 9), (13.6, 9), (12.4, 15), (3.6, 15)], PALE)
    for i in range(4):
        p.rect(2.4 + i * 2.95, 5.4 if i in (0, 3) else 7, 4.6 + i * 2.95, 10.4, WHITE)


def wrath(p):
    """Bared teeth under a frown."""
    p.poly([(1, 2), (3, 1.4), (7.4, 5), (7.4, 7.2), (4, 6.6)], WHITE)
    p.poly([(15, 2), (13, 1.4), (8.6, 5), (8.6, 7.2), (12, 6.6)], WHITE)
    p.rect(1, 9, 15, 15, BLACK)
    for i in range(4):
        x = 1 + i * 4
        p.rect(x, 9, x + 2, 11, WHITE)
        p.rect(x + (i > 1), 11, x + 1 + (i > 1), 12, WHITE)
        if i < 3:
            p.rect(x + 2, 13, x + 4, 15, PALE)
            p.rect(x + 2 + (i > 0), 12, x + 3 + (i > 0), 13, PALE)


def pride(p):
    """A crown nobody may touch."""
    p.poly([(1.6, 11), (1, 3.4), (4.8, 7), (8, 1), (11.2, 7), (15, 3.4), (14.4, 11)], WHITE)
    p.rect(1.8, 11, 14.2, 14.6, GRAY)
    for x in (3.4, 7, 10.6):
        p.rect(x, 12, x + 2, 13.6, BLACK)


def fear(p):
    """An eye stretched open, and what runs down from it."""
    p.oval(1.4, 1, 14.6, 11.4, WHITE)
    p.oval(4.6, 2.8, 11.4, 9.6, GRAY)
    p.oval(6, 4.2, 10, 8.2, BLACK)
    p.rect(6, 4, 7, 5, WHITE)
    for x, y in ((3.4, 14.8), (7.2, 13.2), (11, 15)):
        p.rect(x, 9.6, x + 1.7, y, GRAY)


def envy(p):
    """The small one beside the great one and its crown."""
    p.poly([(8, 4), (7.6, .4), (9.6, 2), (11, 0), (12.4, 2), (14.4, .4), (14, 4)], PALE)
    p.oval(8.4, 4.4, 13.6, 8.6, WHITE)
    p.poly([(7, 15), (8, 9.6), (14, 9.6), (15, 15)], WHITE)
    p.oval(1, 7.6, 5, 11.4, GRAY)
    p.poly([(.6, 15), (1.2, 12.4), (4.8, 12.4), (5.4, 15)], GRAY)


def loyalty(p):
    """A shield, and the one who stands behind it."""
    p.oval(5.4, .8, 10.6, 5.6, PALE)
    p.poly([(2, 5.6), (14, 5.6), (13.4, 11), (8, 15.4), (2.6, 11)], WHITE)
    p.poly([(8, 12.6), (4.8, 9), (5, 7.6), (6.4, 7), (8, 8.2), (9.6, 7), (11, 7.6), (11.2, 9)], BLACK)


FLAWS = {'greed': (greed, 'a hand closed over a coin'), 'wrath': (wrath, 'bared teeth under a frown'), 'pride': (pride, 'a crown'),
         'fear': (fear, 'an eye stretched open, weeping'), 'envy': (envy, 'the small one beside the great one and its crown'),
         'loyalty': (loyalty, 'a shield before someone')}


def flaws(mats):
    models = []
    for name, (draw, words) in FLAWS.items():
        m = Shape(f'flaw_{name}', f'the flaw of {name}: {words}. A solid emblem 0.9 blocks tall in a diamond of black and white bars '
                  'with one corner broken off. Upright; read it from the front. Pivot 8,8,8 = its middle. .glow()', mats)
        glyph(m, draw, .82)
        r = 13.8                                                                      # the diamond: its corners are up, down, left, right
        for i, (sx, sy) in enumerate(((1, 1), (-1, 1), (-1, -1), (1, -1))):
            mat = 'white' if sx > 0 else 'black'
            c = [8 + sx * r / 2, 8 + sy * r / 2, 8]
            half = r / math.sqrt(2)
            turn = 45.0 * sx * sy                                                     # +45 tips up toward -X
            if (sx, sy) == (-1, 1):                                                   # the broken one: a piece slipped out
                for j, (k, long, out) in enumerate(((-.62, .62, 0), (.05, .42, 1.2), (.66, .34, 2.8))):
                    p = [c[0] + k * r / 2 + (-out if j else 0), c[1] + k * r / 2 + out, 8]
                    m.box(f'bar_{i}_{j}', *mid(p[0], p[1], 8, 1.4, half * 2 * long * .5, 1.5), mat, ('z', turn, p))
            else:
                m.box(f'bar_{i}', *mid(*c, 1.4, half * 2 - .9, 1.5), mat, ('z', turn, c))
        for i, (x, y) in enumerate(((0, 1), (1, 0), (0, -1), (-1, 0))):
            p = [8 + x * r, 8 + y * r, 8]
            if i == 0:
                p[1] += 1.6
            m.box(f'corner_{i}', *mid(*p, 2.1, 2.1, 2.3), 'stone_pale', ('z', 45.0, p))
        models.append(m)
    return models


def gray_gavel(mats):
    m = Shape('gray_gavel', 'the Gray Verdict: the world\'s gavel again, but all of gray stone and as old as it, cracked through, '
              'fog in the cracks. Same shape and pivot as the first gavel: a head 2 blocks long (upright), a handle to the '
              'back. Pivot 8,8,24 = the end of the handle: swing it with pitch (raised -80, struck 0). Play it huge.', mats)
    m.box('handle', [6.9, 6.9, 1], [9.1, 9.1, 25], 'stone')
    m.box('handle_t', [6.9, 6.9, 1], [9.1, 9.1, 25], 'stone', ('z', 45.0, [8, 8, 12]))
    for i, z in enumerate((5.0, 11.0, 17.0)):
        m.disc(f'handle_ring_{i}', [8, 8, z], 2.3, (0, 1.4), 'stone_dark')
    m.disc('grip', [8, 8, 19], 1.95, (0, 6.4), 'dark_iron')
    m.disc('pommel', [8, 8, 25.2], 2.6, (0, 2.2), 'stone_pale')
    m.disc('neck', [8, 8, .4], 3.0, (0, 2.6), 'stone_dark')
    c = [8, 0, -3.2]
    for half, (y0, y1) in enumerate(((8.6, 20.6), (-4.6, 7.4))):                       # two blocks of stone, a crack between them
        m.disc(f'head_{half}', c, 5.0, (y0, y1), 'stone', 'y')
        far = y1 if half == 0 else y0
        s = 1 if half == 0 else -1
        for j, (a, b, r, mat) in enumerate(((-1.4, .6, 5.7, 'stone_dark'), (.4, 1.9, 5.3, 'stone_pale'), (1.7, 2.9, 4.3, 'stone'))):
            y = sorted((far + s * a, far + s * b))
            m.disc(f'cap_{half}_{j}', c, r, tuple(y), mat, 'y')
        near = y0 if half == 0 else y1
        y = sorted((near + s * .4, near + s * 2.4))
        m.disc(f'band_{half}', c, 5.5, tuple(y), 'dark_iron', 'y')
        for i in range(8):                                                            # signs cut round each half
            theta = i * 45
            m.around(f'sign_{half}_{i}', c, theta, 5.02, (near + s * 5.6 - 1.6, near + s * 5.6 + 1.6) if i % 2 else
                     (near + s * 5.6 - .6, near + s * 5.6 + .6), .9 if i % 2 else 2.4, .3, 'stone_dark')
            m.around(f'stud_{half}_{i}', c, theta + 22.5, 5.5, (min(y) + .5, max(y) - .5), 1.0, .7, 'stone_pale')
    m.disc('core', c, 4.2, (7.2, 8.8), 'thread_gray', 'y')                               # what shows through the crack
    for i in range(6):                                                                # a second crack, running down
        x = 3.0 + .5 * math.sin(i * 2.1)
        m.box(f'crack_{i}', [8 - x - .5, 9.6 + i * 1.7, -8.35], [8 - x + .25, 11.4 + i * 1.7, -8.05], 'black', ('z', 22.5 if i % 2 else -22.5, [8 - x, 10.5 + i * 1.7, -8.2]))
    for i in range(8):
        wisp(m, f'fog_{i}', c, i * 45 + 22.5, 6.2, 3.5 + i % 3 * 1.2, 7, 11)
    return [m]


# ------------------------------------------------------------------ 3. nothing is certain

def uncertain_mark(mats):
    models = []
    for step, hints in frames(3):
        s = step - 1
        m = Shape(f'uncertain_mark_{step}', 'Nothing Is Certain: a question tied out of thread, twice, a black one and a white one that '
                  'never lie quite over each other. 3 steps: the two slip past each other (.frames(3).smooth(), to and fro). 1.6 '
                  'blocks tall. Upright, reads right from the front. Pivot 8,8,8 = its middle.', mats, hints)
        for side, mat in ((1, 'thread_white'), (-1, 'thread_black')):
            dx, dy, dz = side * (1.5 * s + .9), side * (.8 - .7 * s), side * 1.3
            pts = []
            for i in range(20):                                                       # the hook, with a loop tied into its bend
                t = i / 19
                if t < .62:
                    a = math.radians(205 - t / .62 * 262)
                    # +X is on the reader's left, so the hook opens to +X
                    x, y = -math.cos(a) * 5.6, 5.4 + math.sin(a) * 5.4
                else:
                    q = (t - .62) / .38
                    x, y = -math.cos(math.radians(-57)) * 5.6 * (1 - q) ** 1.3 + math.sin(q * math.pi) * .9, 5.4 - 4.5 - q * 7.2
                pts.append([8 + x + dx, 8 + y + dy, 8 + dz + math.sin(t * math.tau * 1.5) * .5])
            gray = lambda t, b=mat: 'thread_gray' if .56 < t < .68 or t > .95 else b
            m.path(f'hook_{side}', pts, lambda t: 1.9 - .5 * abs(t - .5), gray, ext=.3)
            knot = pts[12]                                                            # the knot
            for i in range(6):
                a = i * math.tau / 6
                b = (i + 1) * math.tau / 6
                m.seg(f'knot_{side}_{i}', [knot[0] + math.cos(a) * 1.7, knot[1] + math.sin(a) * 1.7, knot[2] - side * .3 + math.sin(a) * .8],
                      [knot[0] + math.cos(b) * 1.7, knot[1] + math.sin(b) * 1.7, knot[2] - side * .3 + math.sin(b) * .8], 1.1, mat)
            p = [8 + dx * 1.3, 8 - 11.2 + dy, 8 + dz]
            m.box(f'dot_{side}', *mid(*p, 2.9, 2.9, 2.0), mat, ('z', 45.0, p))
            m.box(f'dot_in_{side}', *mid(*p, 1.6, 1.6, 2.4), 'thread_gray', ('z', 45.0, p))
        models.append(m)
    return models


@plate
def eddy():
    """Fog going round, seen from above: four arms, the same after a quarter turn."""
    return eddy_plate(3, 1.0)


@plate
def eddy_low():
    return eddy_plate(5, .78)


def eddy_plate(seed, strength):
    n = 112
    u, v = grid(n)
    x, y = u * 2 - 1, v * 2 - 1
    r, a = np.hypot(x, y), np.arctan2(y, x)
    q = soft(n, n, 13, seed)
    q = (q + np.rot90(q) + np.rot90(q, 2) + np.rot90(q, 3)) / 4                        # so that a quarter turn fits
    f = soft(n, n, 5, seed + 1)
    f = (f + np.rot90(f) + np.rot90(f, 2) + np.rot90(f, 3)) / 4
    phase = a * 4 + np.log(r + .06) * 6.2 + (q - .5) * 7 + (f - .5) * 3
    arm = .5 + .5 * np.sin(phase)
    light = arm * .6 + (q - .5) * 1.1 + .2
    alpha = np.clip((1 - r) * 1.7, 0, 1) ** 1.4 * np.clip((r - .05) * 4, 0, 1) * (.3 + arm * .5 + (f - .5) * .5) * strength
    return picture(ramp(light, '74757e', 'e6e6eb'), np.clip(alpha, 0, .85))


def chaos_eddy(mats):
    models = []
    for step, hints in frames(4):
        angle = -45.0 + step * 22.5
        m = Shape(f'chaos_eddy_{step}', 'the Chaos Mist turning: four arms of fog drawn round an empty middle, low banks carried along '
                  'the rim. 4 steps of a quarter turn that fits onto itself (show 0,1,2,3,0...; or keep one step and use a slow '
                  '.spin(-1)). 2.9 blocks across, 0.8 high: scale it up. Pivot 8,0,8 = the ground. .seeThrough().unshaded()', mats)
        for i, (y, size, mat, extra) in enumerate(((.4, 46, '@eddy_low', 0), (2.6, 45, '@eddy', 0), (5.4, 38, '@eddy_low', 1), (8.4, 30, '@eddy', 1),
                                                   (11.4, 21, '@eddy_low', 0))):
            turned = angle + (22.5 if extra else 0)                                   # each layer a little ahead of the one below
            turned = turned - 90 if turned > 45 else turned
            m.flat(f'layer_{i}', [8, y, 8], size, size, mat, 'ud', ('y', turned, [8, y, 8]) if turned else None)
        base = math.radians(-angle)                                                   # +22.5 about y takes +X toward -Z
        for i in range(8):                                                            # low banks along the rim
            a = base + math.radians(i * 45)
            far = 16 - i % 2 * 5
            m.puff(f'bank_{i}', [8 + math.cos(a) * far, 5 + i % 2 * 2, 8 + math.sin(a) * far], 17, 12, '@puff_thin')
        models.append(m)
    return models


@plate
def fog_mass():
    """The body of the Chaos Mist: a hill of fog with shoulders, one of them higher, open at the foot."""
    w, h = 112, 78
    u, v = grid(w, h)
    x = np.abs(u * 2 - 1)
    half = np.interp(v, [0, .04, .12, .2, .27, .33, .45, .62, .78, .9, 1], [.0, .16, .27, .3, .3, .48, .62, .68, .76, .88, .97])
    n, fine = soft(w, h, 17, 81), soft(w, h, 7, 83)
    a = (half * (1.08 + (n - .5) * .55) - x) / (.10 + .16 * v) + (fine - .5) * .9
    a = np.clip(a, 0, 1) * (.74 + n * .34) * np.clip((1 - v) * 7, 0, 1) * (1 - .3 * v ** 3)
    swirl = .5 + .5 * np.sin(v * 13 - x * 6 + n * 11 + fine * 3)
    return picture(ramp(.12 + n * .5 + swirl * .42 - v * .22 + x * .12, '3a3b42', 'f1f1f4'), np.clip(a, 0, .95))


def looking(m, name, theta, r, y, k, gape, slide=0.0):
    """A face in the fog that looks away from the middle, whichever way it stands."""
    m.outward(f'{name}_skin', FOOT, theta, r, y, 11.5 * k, 14 * k, '@visage', slide)
    for s in (-1, 1):
        m.outward(f'{name}_eye_{s}', FOOT, theta, r + .2, y + 1.7 * k, (2.7 + gape * .2) * k, (2.5 + gape * .8) * k, '@hollow', slide + s * 2.2 * k)
        m.outward(f'{name}_spark_{s}', FOOT, theta, r + .35, y + 1.7 * k, .4 * k, .4 * k, 'eye', slide + s * 2.2 * k)
    m.outward(f'{name}_mouth', FOOT, theta, r + .2, y - (3.7 + gape * .3) * k, (3.8 - gape * .9) * k, (1.3 + gape * 3.2) * k, '@hollow', slide)


def fog_giant(mats):
    models = []
    for step, hints in frames(4):
        a = step * math.pi / 2
        m = Shape(f'fog_giant_{step}', 'the full Mythical Form: a hill of fog that cannot decide what it is. Faces look out of it on every '
                  'side, arms and a leg begin and are not finished, two doors stand in it, one ajar. 2.9 blocks across and 2 '
                  'tall: scale 2.7 is 8 blocks wide. 4 steps that start over (.frames(4).smooth(), then back to 0). Pivot 8,0,8 = '
                  'under it. The greatest face = front. .seeThrough().unshaded()', mats, hints)
        w = lambda i, k=.8: math.sin(a + i * 1.7) * k
        m.puff('mass', [8 + w(0, .5), 15.9, 8 + w(2, .5)], 47, 31.6, '@fog_mass')
        for i in range(8):                                                            # lumps that come and go round it
            t = i * math.pi / 4 + .2 + (.45 if i == 5 else 0)                        # (not in front of the open door)
            r = 14.5 + (i % 3) * 1.6
            m.puff(f'lump_{i}', [8 + math.cos(t) * r + w(i), 5.6 + (i * 5 % 3) * 2.6 + w(i + 1, 1.0), 8 + math.sin(t) * r + w(i + 2)],
                   min(14, 2 * (22.5 - r)), 11 + w(i, 1.2), '@puff_b' if i % 2 else '@puff_a')
        # faces: one great one, five lesser
        looking(m, 'great', 0, 15.4 + w(1, .4), 20.4 + w(3, .7), 1.12, (.25, .5, .95, .55)[step])
        looking(m, 'left', 67.5, 17.4, 12.6 + w(4, .8), .62, (.9, .5, .1, .5)[step], 1.5)
        looking(m, 'right', 292.5, 17.0, 14.6 + w(5, .8), .55, (.2, .7, .9, .4)[step], -1.0)
        looking(m, 'back', 180, 15.6, 18.4 + w(6, .8), .8, (.8, .3, .1, .6)[step], 2.0)
        looking(m, 'low', 337.5, 19.6, 6.6 + w(7, .5), .46, (.3, .1, .5, .9)[step], 5.0)
        # arms of fog: a left one reaching, a right one raised, one more at the back that grew too low
        for i, (root, elbow, wrist, width, ahead) in enumerate((
                ([-2, 18.5, 3], [-11.0, 16.0, -1.0], [-10.6 + w(1), 10.4 + w(2), -9.4], 3.6, -1),
                ([18, 18.5, 5], [27.0, 17.0, 2.0], [26.0 + w(3, .6), 25.0 + w(4, .6), -2.0], 3.4, -1),
                ([0, 7.0, 15], [-6.5, 8.6, 20.5], [-8.0 + w(5), 4.6 + w(6, .5), 25.6], 2.8, 1))):
            root, elbow, wrist = (np.array(v, float) for v in (root, elbow, wrist))
            bend = [root * (1 - t) ** 2 + elbow * 2 * t * (1 - t) + wrist * t * t for t in np.linspace(0, 1, 7)]
            m.path(f'arm_{i}', bend, lambda t: width * (1.35 - .55 * t), 'ghost', ext=.35)
            m.box(f'palm_{i}', *mid(*wrist, width * 1.25, width * 1.1, width * .9), 'ghost')
            for j in range(4 + (i == 0)):                                             # and too many fingers
                x = wrist[0] + (j - 1.7) * width * .36
                up = i == 1
                q = [x + (j - 1.7) * .5, wrist[1] + (3.4 if up else -.8), wrist[2] + ahead * (1.0 if up else 3.0)]
                e = [x + (j - 1.7) * .9, q[1] + (1.6 if up else -2.2), q[2] + ahead * (1.5 if up else .8)]
                m.path(f'finger_{i}_{j}', [[x, wrist[1], wrist[2]], q, e], width * .27, 'ghost', ext=.2)
            m.puff(f'join_{i}', root, 8.5, 8.5, '@puff_a')
        # a leg that steps out at the back and has no foot
        m.path('leg', [[14, 11, 20.5], [16.5, 6.0, 24.5], [16.0 + w(2, .6), .9, 27.0]], 4.2, 'ghost', ext=.6)
        m.puff('leg_end', [16, 2.4, 27.0], 9, 4.8, '@puff_a')
        # two doors
        for i, (theta, r, y, ajar) in enumerate(((22.5, 18.2, .5, True), (247.5, 19.4, 5.0 + w(4, .7), False))):
            y0 = y
            k = 1.0 if i == 0 else .72
            for s in (-1, 1):
                m.around(f'jamb_{i}_{s}', FOOT, theta, r, (y0, y0 + 13 * k), 1.5 * k, 2.0, 'black' if s > 0 else 'white', slide=s * 4.1 * k)
            m.around(f'lintel_{i}', FOOT, theta, r, (y0 + 12.4 * k, y0 + 14.4 * k), 10.6 * k, 2.4, 'stone')
            m.around(f'sill_{i}', FOOT, theta, r, (y0 - .5, y0 + .5), 10.2 * k, 2.6, 'stone')
            m.around(f'inside_{i}', FOOT, theta, r - .5, (y0 + .4, y0 + 12.6 * k), 7.0 * k, .3, 'void')
            m.around(f'leaf_{i}', FOOT, theta, r + (2.4 if ajar else .3), (y0 + .5, y0 + 12.3 * k), .8 if ajar else 6.8 * k, 5.0 if ajar else .8, 'oak',
                     slide=3.6 * k if ajar else 0)
            m.around(f'knob_{i}', FOOT, theta, r + (4.4 if ajar else 1.0), (y0 + 5.6 * k, y0 + 6.7 * k), 1.6 if ajar else .9, .9, 'iron',
                     slide=3.6 * k if ajar else -2.2 * k)
        for i in range(8):                                                            # it frays away at its edge
            wisp(m, f'fray_{i}', FOOT, i * 45 + 22.5, 18.4 + w(i, .8), (.4, 6.0, 11.0)[i % 3] + w(i + 1, .9) + {0: 15.5, 5: 6.5}.get(i, 0), 9, 13 - (i == 5), 0,
                 turned=i % 2 == 0)                                                   # (above the doors, not in them)
        for i, mat in enumerate(('thread_black', 'thread_white')):                    # what is left of black and white
            pts = []
            for j in range(15):
                t = j / 14
                q = (.9 + t * math.pi) if i == 0 else (5.3 + t * math.pi * 1.25)          # never across the greatest face
                r = 20.0 - 9.0 * t + w(i, .4)
                pts.append([8 + math.cos(q) * r, 4.0 + t * 24 + w(i + 2, .6), 8 + math.sin(q) * r])
            m.path(f'thread_{i}', pts, lambda t: .95 - .4 * t, lambda t, b=mat: 'thread_gray' if t > .8 or t < .1 else b, ext=.35)
        models.append(m)
    return models


def settled_star(mats):
    m = Shape('settled_star', 'Settle the Mist: one certain point of light, its ring whole and closed, risen out of fog that lies still under it. '
              '1.9 blocks from point to point. Upright, the same from every side. Pivot 8,8,8 = its middle. .seeThrough().unshaded().glow()', mats)
    for axis in range(3):                                                             # six rays, each in four steps
        for side in (-1, 1):
            at, length = 1.2, (15.0, 15.0, 9.5)[axis]
            for i, (long, w) in enumerate(((.18, 2.6), (.24, 1.8), (.28, 1.05), (.30, .5))):
                lo, hi = [8 - w / 2] * 3, [8 + w / 2] * 3
                a, b = at, at + (length - 1.2) * long
                lo[axis], hi[axis] = (8 + a, 8 + b) if side > 0 else (8 - b, 8 - a)
                m.box(f'ray_{axis}_{side}_{i}', lo, hi, 'eye')
                at = b
    for i, axis in enumerate('zxy'):
        for j, angle in enumerate((45.0, -45.0)):                                     # short ones between them
            half, long = [.45] * 3, 4.8
            half['xyz'.index('yzx'[i])] = long
            m.box(f'glint_{axis}_{j}', [8 - h for h in half], [8 + h for h in half], 'glass_pale', (axis, angle, MIDDLE))
    m.box('core', *mid(8, 8, 8, 3.4, 3.4, 3.4), 'eye')
    m.box('core_y', *mid(8, 8, 8, 3.4, 3.4, 3.4), 'eye', ('y', 45.0, MIDDLE))
    m.box('core_z', *mid(8, 8, 8, 3.4, 3.4, 3.4), 'eye', ('z', 45.0, MIDDLE))
    m.ring('whole', MIDDLE, 8.6, (-.3, .3), .55, lambda t: 'thread_gray' if t % 180 == 90 else 'white' if 90 < t < 270 else 'black', 'z')
    m.ring('whole_y', MIDDLE, 7.4, (-.25, .25), .45, lambda t: 'thread_gray', 'y')
    for i in range(8):                                                                # the fog has sunk down and keeps its distance
        a = i * math.tau / 8 + .2
        r = 12.6 + i % 2 * 2.4
        m.puff(f'fog_{i}', [8 + math.cos(a) * r, -4.6 - i % 3 * 1.5, 8 + math.sin(a) * r], 15, 9.5, '@puff_a' if i % 3 else '@puff_b')
    m.puff('fog_mid', [8, -9.5, 8], 18, 7, '@puff_thin')
    m.puff('light', MIDDLE, 12, 12, '@puff_light')
    return [m]


@plate
def puff_light():
    u, v = grid(32)
    r = np.hypot(u - .5, v - .5) * 2
    return picture(ramp(r, 'ffffff', 'dcdde2'), np.clip(1 - r, 0, 1) ** 1.6 * .5)


STONE = ['stone', 'stone_dark', 'stone_pale', 'stone_smooth', 'dark_iron', 'white', 'black', 'thread_gray', 'glass_pale', 'eye', 'gold']
FOG = ['ghost', 'void', 'oak', 'iron', 'stone', 'white', 'black', 'thread_gray', 'thread_black', 'thread_white', 'eye', 'glass_pale']

BUILDERS = {                                    # one atlas each: (its builders, its materials, the texture's seed)
    'truth': ((divide, sacred_shatter, sentence_tablet, flaws, gray_gavel), STONE, 31),
    'chaos': ((uncertain_mark, chaos_eddy, fog_giant, settled_star), FOG, 32),
}


def fog_bank():
    """The particle fx/fog_bank: a round cloud with nothing hard in it, white, so that a particle can give it any colour."""
    n = 64
    u, v = grid(n)
    x, y = u * 2 - 1, (v * 2 - 1) * 1.12
    big, fine = soft(n, n, 15, 91), soft(n, n, 7, 92)
    r = np.hypot(x, y) + (big - .5) * .55
    alpha = np.clip(1.02 - r, 0, 1) ** 1.35 * (.62 + big * .5 + (fine - .5) * .35)
    alpha *= np.clip((1 - np.maximum(np.abs(u * 2 - 1), np.abs(v * 2 - 1))) * 6, 0, 1)  # never cut off by the edge
    return picture(ramp(big * .6 + fine * .4, 'dedee3', 'fcfcfd'), np.clip(alpha, 0, .86))


def main(assets):
    path = os.path.join(assets, 'textures', 'particle', 'fx', 'fog_bank.png')
    fog_bank().save(path)
    return build(assets, BUILDERS) + [path]


if __name__ == '__main__':
    print('\n'.join(main(sys.argv[1])))
