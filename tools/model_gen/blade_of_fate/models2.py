"""The models of keys 5 and 6 of the Eternal Edict pathway: the three women of the Mythical Form, and what False Death and
Fatebending show. sculpt.py says how a figure is made, pictures2.py draws the plates.

    python3 tools/model_gen/blade_of_fate/generate.py src/main/resources/assets/circle_of_inevitability --only models2
    python3 tools/model_gen/blade_of_fate/form_look.py out.png                  the women as EternalEdictFxHigher places them
"""
import math
import sys

import numpy as np

from kit import Model, model, write
import textures  # noqa: F401
import pictures  # noqa: F401
import pictures2  # noqa: F401
from models import drop
from pictures2 import NECK
from sculpt import Sculpt, around, place, unit

FRAMES = 5                                                          # a round of movement: the last frame is the first again
sin, cos, pi, tau = math.sin, math.cos, math.pi, math.tau


def rounds(make, credit):
    """The frames of one full round of movement; make(m, phase) fills one."""
    hints, out = {}, []
    for f in range(FRAMES):
        m = Sculpt(credit + f' {FRAMES} frames, a loop (4 = 0): .frames(5).smooth().', hints)
        make(m, tau * f / (FRAMES - 1))
        out.append(m)
    return out


# ------------------------------------------------------------------ a dress on a body

def body_ring(y):
    """Half width, half depth, middle of the body at this height."""
    ys = (0, 4.6, 9.6, 14.2, 17.0, 20.7, 22.4, 23.4, NECK)
    return [float(np.interp(y, ys, v)) for v in ((5.4, 4.35, 3.45, 2.75, 1.95, 2.4, 2.8, 2.5, 1.0), (4.9, 3.9, 2.95, 2.1, 1.5, 1.72, 1.5, 1.35, 1.0),
                                                  (.3, .2, .1, 0, 0, -.25, -.05, .05, .05))]


def hang(y, p, own):
    """How far the cloth has swung at this height: sideways, back. It trails the body, more toward the hem."""
    k = max(0.0, (17 - y) / 17)
    return .55 * k ** 1.5 * sin(p + own - 1.3 * k), .4 * k ** 1.6 * cos(p + own - 1.0 * k)


def dress(m, p, pic, own=0.0, torso=8, skirt=12):
    def ring(y, n):
        rx, rz, cz = body_ring(y)
        k = max(0.0, (17 - y) / 17)
        dx, dz = hang(y, p, own)
        out = []
        for i in range(n):
            t = (i + .5) / n + .5                                   # the picture's middle is the front: it begins behind
            fold = 1 + (.1 * k * (1 if i % 2 else -1) + .05 * k * sin(3 * tau * t - p + own) + .04 * k * sin(2 * tau * t + own * 2) if n == skirt else 0)
            out.append(around(t, rx * fold, rz * fold, y + .25 * k * k * sin(2 * tau * t + p), dx, cz + dz))
        return out

    def rows(name, ys, n, **kw):
        look = lambda r, c: ('@' + pic, (c + .5) / n, 1 - ys[r] / NECK, (c + 1.5) / n, 1 - ys[r + 1] / NECK) if c < n - 1 else \
            ('@' + pic, 0, 1 - ys[r] / NECK, 1 / n, 1 - ys[r + 1] / NECK)
        m.skin(name, [ring(y, n) for y in ys], look, **kw)

    rows('top', (NECK, 23.1, 20.7, 17.0), torso, back='dress', fit=.75)
    rows('skirt', (17.2, 12.4, 5.8, 0), skirt, back='dress_in' if pic in ('dress_plain', 'dress_judge') else True, lap=1.05)


def head(m, pic, neck=True):
    """Its face to the front, 5 high from the chin to the crown; everything behind the temples is left to the hair."""
    if neck:
        m.slab('neck', (0, 26.6, .25), (0, 23.8, .1), 1.45, 1.45, (0, 0, -1), 'skin')
    rows = ((30.0, .8, .6, -.6, -1.68), (28.6, 1.72, 1.08, -.6, -2.05), (27.0, 1.56, .95, -.6, -2.02), (25.6, .78, .5, -.7, -1.72))
    grid = [[(x1, y, z1), (x0, y, z0), (-x0, y, z0), (-x1, y, z1)] for y, x1, x0, z1, z0 in rows]
    us, vs = (0, .19, .81, 1), (0, .36, .7, 1)
    m.skin('face', grid, lambda r, c: ('@' + pic, us[c], vs[r], us[c + 1], vs[r + 1]), closed=False, lap=1.02, fit=lambda r: .55 if r else .35)
    m.slab('nose', (0, 28.25, -1.93), (0, 27.4, -2.14), .36, .3, (0, 0, -1), 'skin')
    m.panel('jaw', (0, 25.62, -.7), (0, 0, -1), (0, -1, 0), 1.7, 1.9, 'skin')
    m.slab('skull', (0, 29.6, .3), (0, 26.3, .3), 2.5, 2.3, (0, 0, -1), 'skin')


def crown(m, look, k=1.0, cols=10):
    """The hair on the head, parted over the brow: the top, and a ring that leaves the face free."""
    top = [[(0, 30.95, .1)] * cols, [around((i + .5) / cols + .5, .95 * k, 1.05 * k, 30.8, 0, .05) for i in range(cols)],
           [around((i + .5) / cols + .5, 1.78 * k, 2.0 * k, 29.9, 0, .1) for i in range(cols)]]
    m.skin('cap', top[1:], look, lap=1.12)
    m.panel('cap_top', (0, 30.82, .05), (0, 0, -1), (0, 1, 0), 1.8, 1.95, look(0, 4))
    side = [[around((i + .5) / cols + .5, rx * k, rz * k, y, 0, z) for i in range(cols)] for y, rx, rz, z in ((29.95, 1.8, 2.02, .1), (27.9, 2.05, 2.15, .25), (25.6, 1.95, 1.95, .5))]
    front = {(r, c) for r in range(2) for c in (cols // 2 - 2, cols // 2 - 1, cols // 2)}
    m.skin('side', side, look, skip=front, lap=1.1)


def brow(m, pic):
    """The parting: the hair lies from the middle of the brow to the temples and leaves the face free."""
    line = ((0, 30.2, -1.9), (.95, 29.55, -2.12), (1.55, 28.4, -1.95), (1.85, 27.0, -1.55))
    over = ((0, 30.95, -.7), (1.0, 30.7, -.85), (1.75, 29.9, -.85), (2.1, 28.0, -.55))
    for s in (1, -1):
        side = lambda v: (v[0] * s, v[1], v[2])
        rows = [[side(o), side(l)] if s > 0 else [side(l), side(o)] for o, l in zip(over, line)]
        u = .55 if s > 0 else .15
        m.skin(f'brow{s}', rows, lambda r, c: (f'@{pic}', u, .02 + r * .05, u + .3, .07 + r * .05), closed=False, lap=1.22, lap_h=1.18)


def locks(m, p, pic, edge):
    """A lock before each shoulder."""
    for s in (1, -1):
        pts = [(s * 1.72, 29.2, -.75), (s * 1.98, 24.6, -1.5), (s * (1.8 + .08 * sin(p)), 20.6, -2.0 - .1 * cos(p)), (s * (1.65 + .16 * sin(p - 1)), 16.4, -2.2 - .15 * cos(p - 1))]
        for i in range(3):
            m.slab(f'lock_{s}_{i}', pts[i], pts[i + 1], (.95, 1.0, .85)[i], .35, (s * .6, 0, -1),
                   (f'@{pic}', .3 + .3 * s, .1 + .3 * i, .5 + .3 * s, .4 + .3 * i), edge, ext=.08)


def sheet_of_hair(m, name, path, pic, cols, p, wave=.4, lag=.9, us=(0, 1), vs=(0, 1), rise=0.0):
    """path: (y, z, half width, middle x[, how round its cross-section is]) from the top to the ends."""
    grid = []
    for r, (y, z, half, mid, *bow) in enumerate(path):
        q = r / (len(path) - 1)
        row = []
        for c in range(cols + 1):
            s = c / cols * 2 - 1                                    # seen from behind, left to right: -x to +x
            swing = wave * q ** 1.3 * sin(p - lag * r + s * .8)
            row.append((mid + s * half + .6 * wave * q * cos(p - lag * r), y + rise * max(0, sin(p - lag * r * 1.3 + s * 2.4)) * q,
                        z - (bow[0] if bow else .6) * s * s + swing))
        grid.append(row)
    n = len(path) - 1
    look = lambda r, c: ('@' + pic, us[0] + (us[1] - us[0]) * c / cols, vs[0] + (vs[1] - vs[0]) * r / n,
                         us[0] + (us[1] - us[0]) * (c + 1) / cols, vs[0] + (vs[1] - vs[0]) * (r + 1) / n)
    m.skin(name, grid, look, closed=False, back=True, lap=1.12, lap_h=1.04)


# ------------------------------------------------------------------ arms

def sleeve(m, name, shoulder, elbow, wrist, drape=1.7, p=0.0):
    """A long plain sleeve: narrow at the shoulder, wide at the wrist, where its lower side hangs."""
    shoulder, elbow, wrist = (np.array(v, float) for v in (shoulder, elbow, wrist))
    s = 1 if shoulder[0] > 0 else -1
    first, second = unit(elbow - shoulder), unit(wrist - elbow)
    grid = []
    for at, way, wide, fall in ((shoulder - first * .5, first, .55, 0), (elbow, unit(first + second), .86, .12), (wrist, second, .92, drape)):
        side = unit(np.cross(way, (0, 1, 0) if abs(way[1]) < .9 else (0, 0, -1)))
        up = np.cross(side, way)
        ring = []
        for i in range(6):
            a = tau * (i + .5) / 6 * s
            q = max(0.0, -cos(a))                                   # its lower side
            ring.append(at + side * sin(a) * wide * s + up * cos(a) * wide + np.array([.12 * sin(p), -1, .18 * cos(p)]) * q * fall)
        grid.append(ring)
    m.skin(name, grid, 'dress', back=lambda r, c: 'dress_in' if r else None, lap=1.08, lap_h=1.06, fit=.8, flip=True)


def hand(m, name, wrist, along, palm, side, curl=(20, 35, 25), spread=8, size=1.0):
    """A hand: a palm, four fingers of two joints, a thumb. along: the way it points; palm: the way its inside looks; side: 1 when
    the thumb lies toward palm x along, else -1. curl: degrees at the knuckle, the joint, and what each finger adds."""
    wrist, along, palm = np.array(wrist, float), unit(along), unit(palm)
    palm = unit(palm - along * (palm @ along))
    across = np.cross(palm, along) * side                           # toward the thumb
    m.slab(name + '_palm', wrist, wrist + along * 1.15 * size, 1.05 * size, .42 * size, palm, 'skin', ext=.08)
    bend = lambda v, a: v * cos(math.radians(a)) + palm * sin(math.radians(a))
    for i in range(4):
        off = (i - 1.5) * -.27
        fan = unit(along + across * math.tan(math.radians(spread)) * -(i - 1.5) / 1.5)
        a = wrist + along * 1.12 * size + across * off * size
        long = (.62, .7, .66, .52)[i] * size
        b = a + bend(fan, curl[0] + curl[2] * i / 3) * long
        c = b + bend(fan, curl[0] + curl[1] + curl[2] * i / 3) * long * .9
        m.slab(f'{name}_f{i}', a, b, .25 * size, .27 * size, palm, 'skin', ext=.05)
        m.slab(f'{name}_t{i}', b, c, .21 * size, .23 * size, palm, 'skin', ext=.05)
    a = wrist + along * .35 * size + across * .5 * size
    m.slab(name + '_thumb', a, a + unit(along + across * .75 + palm * .5) * .85 * size, .28 * size, .28 * size, palm, 'skin')


# ------------------------------------------------------------------ the weaver

def hands_at(p):
    """Where her two hands are (the wrists): they pass each other before the loom."""
    return [np.array([s * (2.5 + 1.0 * s * sin(p)), 16.9 + .75 * cos(p + (0 if s > 0 else pi)), -5.6 - .45 * sin(p + (0 if s > 0 else pi))]) for s in (1, -1)]


def weaver(pic):
    def make(m, p):
        dress(m, p, pic, 0.0)
        look = lambda r, c: ('@hair_night_long', c / 10, r * .1, (c + 1) / 10, r * .1 + .12)
        with m.turned(place(x=0, about=(0, 25, 0)) @ place(x=-5 - 1.2 * cos(p), z=2.0 * sin(p), about=(0, 25, 0))):     # she bends over her work
            head(m, 'face_weaver')
            crown(m, look)
            brow(m, 'hair_night_long')
        path = [(28.9, 2.3, 1.75, 0, .7), (24.6, 2.55, 2.2, 0, .7), (19.0, 2.8, 2.35, 0, .7), (12.4, 3.45, 2.2, .05, .6), (5.4, 4.7, 1.5, .1, .3)]
        sheet_of_hair(m, 'back', path, 'hair_night_long', 4, p, .55, .8, vs=(.12, 1))
        locks(m, p, 'hair_night_long', 'hair_night')
        for s, w in zip((1, -1), hands_at(p)):
            elbow = (s * 3.9, 18.0 + .2 * sin(p), -1.7)
            sleeve(m, f'arm{s}', (s * 2.75, 22.7, 0), elbow, w + (s * .15, 0, .55), 1.8, p + s)
            hand(m, f'hand{s}', w, (-s * .35, .3, -1), (-s * .3, -1, -.25), -1 if s > 0 else 1, (10 + 12 * sin(p + s), 30 + 10 * cos(p + s), 14), 6)
    return make


@model
def form_weaver():
    return rounds(weaver('dress_plain'), 'the left of the three women: long black hair, a smooth face without eyes, her hands at the loom (form_loom). 1.9 '
                                         'blocks. Pivot 8,0,8. .glow()')


@model
def form_weaver_blurred():
    return rounds(weaver('dress_threads'), 'the same, her dress half threads (Sequence 4). .glow().seeThrough()')


# ------------------------------------------------------------------ the gatherer

def gatherer(m, p):
    dress(m, p, 'dress_plain', 2.0)
    for s in (1, -1):                                               # the cloth ends at the shoulders, folded over
        m.slab(f'shoulder{s}', (s * 2.3, 23.35, .05), (s * 3.55, 21.7, .05), 2.2, 1.0, (s, .8, 0), 'dress', ext=.12)
        m.slab(f'end{s}', (s * 3.3, 22.3, .05), (s * (3.35 + .06 * sin(p)), 20.5, .05), 1.9, .5, (s, .1, 0), 'dress')
    look = lambda r, c: ('@hair_river_long', c / 10, r * .05, (c + 1) / 10, r * .05 + .06)
    with m.turned(place(x=9 + 1.5 * cos(p), z=-3, about=(0, 25, 0))):                        # her face is lifted a little
        head(m, 'face_gatherer')
        crown(m, look, 1.03)
        brow(m, 'hair_river_long')
    path = [(28.8, 2.4, 1.8, 0, .7), (24.4, 2.8, 2.5, 0, .8), (18.5, 3.1, 3.0, 0, .9), (12, 4.0, 3.5, 0, .9), (6, 5.4, 4.2, 0, .8), (1.7, 7.6, 5.2, 0, .6),
            (.35, 11.5, 6.4, 0, .0), (.25, 16.5, 7.4, 0, -.8)]
    sheet_of_hair(m, 'river', path, 'hair_river_long', 5, p, .6, .95, vs=(.05, 1), rise=.55)
    for s in (1, -1):                                               # two streams over the shoulders, down the dress and out
        pts = [(s * 1.76, 29.1, -.8), (s * 2.1, 25.0, -1.55), (s * 2.15, 21.6, -2.0), (s * 2.0, 16.6, -2.0), (s * 2.9, 10.5, -3.6), (s * 3.8, 4.6, -4.6),
               (s * 5.0, .55, -6.0), (s * 6.8, .3, -7.6)]
        for i in range(7):
            sway = lambda j: np.array([.28 * sin(p - j * .95) * (j > 1), 0 if j < 5 else .15 * sin(p - j), .2 * cos(p - j) * (j > 1)])
            m.slab(f'stream_{s}_{i}', np.array(pts[i]) + sway(i), np.array(pts[i + 1]) + sway(i + 1), (.95, 1.1, 1.1, 1.2, 1.45, 1.8, 2.4)[i], .25,
                   (s * .5, .35 if i > 4 else 0, -1) if i < 6 else (0, 1, 0), ('@hair_river_long', .5 + .2 * s, .06 + .134 * i, .68 + .2 * s, .06 + .134 * (i + 1)),
                   'hair_river' if i < 4 else False, ext=.1)


@model
def form_gatherer():
    return rounds(gatherer, 'the middle one of the three women: no arms, her hair a river that runs down and away behind her. 1.9 blocks. Pivot 8,0,8. .glow()')


# ------------------------------------------------------------------ the judge

def knife(m, name, at, size=1.0):
    """Standing on its pommel, its edge to +x: a silver edge, a black back. 14 high at size 1, the grip 4."""
    x, y, z = at
    v = lambda a, b, c=0.0: (x + a * size, y + b * size, z + c * size)
    m.slab(name + '_grip', v(0, 4), v(0, .3), .62 * size, .62 * size, (0, 0, -1), 'night')
    for i in range(3):
        m.slab(f'{name}_wire_{i}', v(0, 1.35 + i), v(0, 1.1 + i), .72 * size, .72 * size, (0, 0, -1), 'silver_dark')
    m.panel(name + '_pommel', v(0, .2), (1, 1, 0), (0, 0, -1), .75 * size, .75 * size, 'silver', 'silver', .75 * size, 'silver')
    m.slab(name + '_guard', v(0, 4.45), v(0, 4.0), 2.6 * size, .85 * size, (0, 0, -1), 'silver')
    for s in (1, -1):
        m.panel(f'{name}_drop_{s}', v(s * 1.35, 4.25), (1, 1, 0), (0, 0, -1), .5 * size, .5 * size, 'light', 'light', .5 * size, 'light')
    m.slab(name + '_edge', v(.33, 12.2), v(.33, 4.4), .68 * size, .2 * size, (0, 0, -1), 'silver')
    m.slab(name + '_shine', v(.62, 12.0), v(.62, 4.5), .16 * size, .1 * size, (0, 0, -1), 'light')
    m.slab(name + '_back', v(-.33, 11.4), v(-.33, 4.4), .68 * size, .32 * size, (0, 0, -1), 'blade_dark')
    m.slab(name + '_point_a', v(-.02, 14.0), v(-.36, 11.1), .55 * size, .26 * size, (0, 0, -1), 'blade_dark')
    m.slab(name + '_point_b', v(.02, 14.0), v(.36, 11.9), .5 * size, .18 * size, (0, 0, -1), 'silver')


def judge(pic):
    def make(m, p):
        dress(m, p, pic, 4.0)
        ring = lambda y, r: [around((i + .5) / 8 + .5, r, r, y, 0, .05) for i in range(8)]
        m.skin('collar', [ring(25.5, 1.32), ring(NECK - .15, 1.1)], 'dress', back='dress_in', lap=1.06)      # a clean collar, and nothing in it
        m.skin('hem', [ring(25.75, 1.36), ring(25.5, 1.34)], 'light', back='light', lap=1.06)
        m.panel('dark', (0, 24.75, .05), (0, 0, -1), (0, 1, 0), 1.9, 1.9, 'night')
        up = .22 * sin(p)
        with m.turned(place((.25, up, 0), z=-3 + 1.5 * sin(p), x=-4 + 1.5 * cos(p), about=(0, 17.4, -4.6))):
            knife(m, 'knife', (0, 15.1, -4.6), 1.12)
            for j, s in enumerate((1, -1)):                         # both hands round the grip, one over the other
                y = 18.55 - 1.35 * j
                m.slab(f'fist{s}', (s * .62, y + .5, -4.35), (s * .62, y - .5, -4.35), .55, 1.25, (s, 0, 0), 'skin', ext=.1)
                for i in range(4):
                    m.slab(f'grip{s}_{i}', (s * .62, y + .48 - i * .3, -5.12), (-s * .42, y + .42 - i * .3, -5.14), .27, .3, (0, 0, -1), 'skin', ext=.05)
                m.slab(f'thumb{s}', (s * .55, y + .7, -4.6), (-s * .25, y + .78, -4.95), .3, .3, (0, 1, 0), 'skin', ext=.05)
        for j, s in enumerate((1, -1)):
            wrist = np.array([s * .95 + .25, 18.45 - 1.35 * j + up, -3.75])
            sleeve(m, f'arm{s}', (s * 2.75, 22.7, 0), (s * 3.75, 18.1 + up * .5, -.9), wrist, 1.9, p + s)
    return make


@model
def form_judge():
    return rounds(judge('dress_judge'), 'the right of the three women: no head, only a clean collar and threads that rise from it, a silver-black knife upright in '
                                        'both hands. 1.6 blocks, the knife 1.9. Pivot 8,0,8. .glow()')


@model
def form_judge_blurred():
    return rounds(judge('dress_judge_threads'), 'the same, her dress half threads (Sequence 2). .glow().seeThrough()')


def rise(m, p):
    for i in range(6):
        a, r = tau * i / 6 + .5, .55
        pts = [(r * cos(a) * (1 + .2 * j) + .17 * j * sin(p + i * 1.7 - j * .9), 24.8 + j * (1.35 + .2 * (i % 3)), .05 + r * sin(a) * (1 + .2 * j) + .14 * j * cos(p + i * 2 - j * .9))
               for j in range(6)]
        m.thread(f'rise_{i}', pts, lambda t: .2 - .08 * t, lambda t: 'light' if t < .5 else 'light_soft' if t < .8 else 'light_faint')


@model
def form_rise():
    return rounds(rise, 'what is left of the judge\'s head: six threads that go up out of her collar. Worn with form_judge. .glow().unshaded().seeThrough()')


# ------------------------------------------------------------------ the loom

def loom(m, p):
    """A frame of light, leaning toward her; its cloth grows drop by drop between her hands."""
    with m.turned(place((0, 9.2, -7.4), x=-14)):
        x, top = 5.0, 12.5
        for s in (1, -1):
            m.slab(f'post{s}', (s * x, top + .8, 0), (s * x, -1.6, 0), .34, .34, (0, 0, -1), 'light_soft')
            m.panel(f'post_top{s}', (s * x, top + 1.1, 0), (1, 1, 0), (0, 0, -1), .5, .5, 'light', 'light', .5, 'light')
        for i, y in enumerate((0, top)):
            m.slab(f'beam{i}', (x + .8, y, 0), (-x - .8, y, 0), .28, .28, (0, 0, -1), 'light')
        n = 11
        shed = lambda i, y: (.55 if i % 2 else -.55) * sin(p) * max(0, 1 - abs(y - 7.2) / 5.3)      # the threads part, this way and that
        for i in range(n):
            wx = (i - (n - 1) / 2) * .84
            m.thread(f'warp{i}', [(wx, top, 0), (wx, 7.2, shed(i, 7.2)), (wx, 0, 0)], .11, 'light')
            drop(m, f'warp_drop{i}', (wx, -1.3 - .5 * (i % 2) - .12 * sin(p + i), 0), .32)
        for j in range(4):                                          # what is woven already
            m.slab(f'weft{j}', (4.4, .8 + j * .95, 0), (-4.4, .8 + j * .95, 0), .8, .02, (0, 0, -1), 'threads_soft' if j < 3 else 'light_faint')
            for c in range(5):
                wx = (c - 2 + .5 * (j % 2)) * 1.7
                m.panel(f'drop{j}_{c}', (wx, .8 + j * .95, -.12), (1, 1, 0), (0, 0, -1), .42, .42, 'silver', 'silver')
        sx = 3.6 * sin(p)                                           # the shuttle: one drop on a thread, from hand to hand
        m.slab('weft_thread', (4.6, 4.9, 0), (sx, 6.3, 0), .1, .1, (0, 0, -1), 'light')
        with m.turned(place((sx, 6.3, 0), z=90)):
            drop(m, 'shuttle', (0, 0, 0), .55)


@model
def form_loom():
    return rounds(loom, 'the weaver\'s loom of light, 0.75 blocks wide, where her hands are when both stand on one spot. .glow().unshaded().seeThrough()')


# ------------------------------------------------------------------ round them

@model
def form_streams():
    m = Model('threads of light that run in from every side and wind into one ring, 1 block across, on the ground; .spin() makes them flow. Pivot 8,0,8. '
              '.glow().unshaded().seeThrough()')
    m.sheet('streams', (8, .1, 8), 16, 16, 'streams', 'ud')
    return m


@model
def form_halo():
    """Behind all three at Sequence 0."""
    def make(m, p):
        cy, z = 21.5, 4.5
        for ring, (n, wide) in enumerate(((26, .5), (24, .26), (21, .3), (18, .22))):
            reach = 2.0 - ring * .1
            #   a thinner circle a little lower for each: together a crescent, thickest over the middle one
            at = lambda a, r=23 - ring * .55, low=ring * .85: (r * sin(a), cy - low + r * cos(a), z)
            for i in range(n):
                a0, a1 = (-reach + 2 * reach * (i + v) / n for v in (.06, .82 if i % 3 else .6))        # it is cut, again and again
                k = 1 - abs((a0 + a1) / 2) / reach
                m.slab(f'arc{ring}_{i}', at(a0), at(a1), wide * (.35 + .9 * k ** .6), .12, (0, 0, -1), 'light' if k > .3 else 'light_soft')
                if ring == 3 and i % 2 == 0:                        # and from each cut a thread hangs
                    long = (3.2 + 2.6 * ((i * 7) % 5) / 4) * (.5 + .6 * k)
                    x, y, _ = at(a1)
                    mid = (x + .25 * sin(p + i), y - long * .55, z)
                    end = (x + .5 * sin(p + i - .7), y - long, z)
                    m.slab(f'hang_a{i}', (x, y, z), mid, .16, .16, (0, 0, -1), 'light')
                    m.slab(f'hang_b{i}', mid, end, .13, .13, (0, 0, -1), 'light_soft')
                    m.slab(f'hang_c{i}', end, np.array(end) + (.1 * sin(p + i - 1.2), -.8, 0), .2, .2, (0, 0, -1), 'cut')
    return rounds(make, 'a crescent of cut threads 3 blocks wide, open below, to stand behind the three (its middle over the middle one). Pivot 8,0,8. '
                        '.glow().unshaded().seeThrough()')


@model
def judge_knife():
    m = Sculpt('the judge\'s knife alone, standing on its pommel, its silver edge to +x (right), 1.8 blocks. Pivot 8,2,8 = the grip. .glow()')
    knife(m, 'knife', (0, 0, 0), 2.0)
    return m


# ------------------------------------------------------------------ False Death

@model
def shroud():
    """0 laid open in the air, 1 it sinks and bellies, 2 it has touched the head, 3 it hangs to the knees, 4 the same, breathing."""
    frames, hints = [], {}
    #            rings from the middle outward: (half width, height)
    shapes = (((.5, 40), (7, 40.4), (13, 39.8), (19, 40.6), (25, 39.6)), ((.5, 37), (7, 36.4), (12.5, 34.4), (17, 31), (20, 27)),
              ((.4, 33.8), (5.6, 32.9), (9.4, 28), (12, 21), (14.5, 14)), ((.4, 33.6), (5.6, 32.7), (8.6, 25), (9.4, 15), (10.4, 5.6)),
              ((.4, 33.6), (5.6, 32.7), (8.5, 25), (9.8, 15), (11.2, 6.0)))
    n = 16
    for f, shape in enumerate(shapes):
        m = Sculpt('a white burial cloth: open in the air (frame 0), sinking (1, 2), hanging over someone 2 blocks tall (3, 4 breathes) (.frames(5).smooth()). '
                   'Pivot 8,0,8 = the feet.', hints)
        grid = []
        for r, (half, y) in enumerate(shape):
            row = []
            for i in range(n):
                a = tau * (i + .5) / n + pi / n * 0
                square = 1 / max(abs(sin(a)), abs(cos(a)))          # it is a square cloth: its corners hang lowest
                corner = (square - 1) / .414
                hangs = f >= 2 and r >= 2
                fold = (1 + (.1 if i % 2 else -.1) * (r - 1) / 3 * (1 if f != 4 else .6)) if hangs else 1
                k = half * (square if not hangs else 1 + .25 * corner * (r - 1) / 3) * fold
                low = y - (1.1 if hangs else 0) * corner * max(0, r - 1) + (.9 * sin(a * 3 + f * 2) * r / 4 if f < 2 else 0)
                row.append((-k * sin(a), low, -k * cos(a)))
            grid.append(row)

        def look(r, i):                                             # the cloth's own picture: from its middle out to its rim
            u = (i % 4) / 4
            return ('@shroud_cloth', u, .5 + r / 8, u + .25, .5 + (r + 1) / 8)
        m.skin('cloth', grid, look, back='dress_in', lap=1.08, lap_h=1.04)
        frames.append(m)
    return frames


@model
def cut_strand():
    """Over the head of someone the world counts as dead."""
    def make(m, p):
        up = [(.3 * sin(p) * (1 - j / 4), 17 - j * 2.2, .2 * cos(p) * (1 - j / 4)) for j in range(5)]
        up = [(x, y + 7, z) for x, y, z in up][::-1]                # from the cut upward it is lost in the air
        m.thread('up', [(.9 * sin(p), 14.2, .5), (.35 * sin(p), 15.0, .1)] + [(.1 * sin(p - j), 15.0 + j * 2.6, 0) for j in range(1, 5)], .3,
                 lambda t: 'cut' if t < .18 else 'light' if t < .6 else 'light_soft' if t < .8 else 'light_faint')
        curl = [(-.1, 6.2), (.1, 8.6), (.5, 10.4), (1.7, 11.3), (2.7, 10.5), (2.5, 9.3), (1.6, 9.2)]      # the lower end has curled up
        m.thread('low', [(x + .3 * sin(p) * j / 6, y, .3 * cos(p) * j / 6) for j, (x, y) in enumerate(curl)], .3, lambda t: 'cut' if t > .8 else 'light')
        drop(m, 'drop', (-.1 + .1 * sin(p), 4.4, 0), 1.15)
        for i, a in enumerate((-.7, .1, .8)):                       # the fibres at the cut
            m.slab(f'fray{i}', (.9 * sin(p), 14.4, .5), (.9 * sin(p) + sin(a) * 1.3, 14.4 - cos(a) * 1.3, .5), .12, .12, (0, 0, -1), 'cut')
    return rounds(make, 'one thread of fate, snapped: its upper end sways, the lower one has curled up over its drop. 1.6 blocks. Pivot 8,0,8. '
                        '.glow().unshaded().seeThrough()')


@model
def folded_death():
    """0 open, 1 half folded, 2 folded and tied."""
    frames, hints = [], {}
    for f, (open_, tied) in enumerate(((78, 0), (50, .45), (20, 1))):
        m = Sculpt('a small person cut out of paper, folded down the middle, a silver thread wound round it: 0 open, 1 half, 2 folded and tied '
                   '(.frames(3).smooth()). 1 block. Pivot 8,8,8.', hints)
        with m.turned(place((0, 0, 0))):
            for s in (1, -1):
                a = math.radians(open_)
                right = np.array([-s * sin(a), 0, cos(a)])          # each half from the fold outward; it opens to the back
                n = np.cross((0, 1, 0), right) * -s
                c = np.array([0, 8, -2]) + right * 4
                a_, b_ = ('@paper_half', 0, 0, 1, 1), ('@paper_half', 1, 0, 0, 1)
                m.panel(f'half{s}', c, (0, 1, 0), n, 8, 16, *((a_, b_) if s > 0 else (b_, a_)), depth=.35)
            w = 1.0 + 3.2 * sin(math.radians(open_))
            for i in range(3):                                      # the thread: three turns round its waist
                y = 8.4 - i * .75 + (1 - tied) * (5 + i * 2)
                k = 1 + (1 - tied) * .8
                pts = [(-w * k * cos(q) * .62, y + .3 * sin(q), .2 - 2.9 * k * sin(q) * .95) for q in np.linspace(0, tau, 9)]
                m.thread(f'wind{i}', pts, .28, 'light')
            knot_ = np.array([0, 7.6 + (1 - tied) * 5, -3.0 - (1 - tied) * 2])
            m.panel('knot', knot_, (1, 1, 0), (0, 0, -1), 1.1, 1.1, 'silver', 'silver', 1.0, 'silver')
            for s in (1, -1):
                m.thread(f'end{s}', [knot_, knot_ + (s * 1.4, .7 - tied, -.2), knot_ + (s * 1.9, -1.6, -.1)], .22, 'light')
            m.thread('up', [(0, 15.5, -1.9), (.4, 18.5, -1.9), (-.2, 22, -1.9)], .2, lambda t: 'light' if t < .5 else 'light_soft')
        frames.append(m)
    return frames


# ------------------------------------------------------------------ Fatebending

@model
def bent_wrong():
    """Everything goes wrong: broken lines, red at the breaks."""
    def make(m, p):
        rnd = np.random.RandomState(12)
        for i in range(8):
            a, r = tau * i / 8, 9.5 + rnd.uniform(-1, 1.5)
            y, pts = rnd.uniform(-1, 3), []
            for j in range(7):
                jag = (1 if j % 2 else -1) * rnd.uniform(.06, .24) + .05 * sin(p * (1 if i % 2 else -1) + j * 2 + i)
                rr = r + rnd.uniform(-1.6, 1.6) + .5 * cos(p + j + i)
                pts.append((rr * sin(a + jag), y, rr * cos(a + jag)))
                y += rnd.uniform(2.6, 6.2)
            m.thread(f't{i}', pts, .28, lambda t: 'cut' if t > .82 else 'light' if t > .15 else 'light_soft', normal=(sin(a), 0, cos(a)))
            m.panel(f'tip{i}', pts[-1], (1, 1, 0), (sin(a), 0, cos(a)), .6, .6, 'cut', 'cut', .6, 'cut')
            m.panel(f'break{i}', pts[3], (1, 1, 0), (sin(a), 0, cos(a)), .55, .55, 'cut', 'cut', .55, 'cut')
    return rounds(make, 'eight threads round a body, crooked, red at their tips and breaks, twitching. 1.3 blocks across, 2 high. Pivot 8,0,8. '
                        '.glow().unshaded().seeThrough()')


@model
def bent_right():
    """Everything goes right: every line falls where it should."""
    def make(m, p):
        for i in range(8):
            a = tau * i / 8
            pts = []
            for j in range(9):
                q = j / 8
                turn_ = a + 1.5 * q + .06 * sin(p - q * 5)
                r = 10.2 - 3.2 * sin(pi * q) + .35 * sin(p - q * 6)
                pts.append((r * sin(turn_), 1 + 27 * q, r * cos(turn_)))
            m.thread(f't{i}', pts, lambda t: .2 + .16 * sin(pi * t), lambda t: 'light' if .12 < t < .9 else 'light_soft', normal=(sin(a), 0, cos(a)))
            if i % 2 == 0:
                drop(m, f'd{i}', np.array(pts[-1]) + (0, 1.6 + .3 * sin(p + i), 0), .8)
    return rounds(make, 'eight threads round a body that wind upward in even curves, a drop on every other. 1.3 blocks across, 1.9 high. Pivot 8,0,8. '
                        '.glow().unshaded().seeThrough()')


@model
def knot():
    """0 loose, 1 drawn tight."""
    frames, hints = [], {}
    n = 26
    for size, thick, tail in ((6.2, .55, 3), (3.1, .95, 8)):
        m = Sculpt('a knot in a silver thread: 0 loose, 1 drawn tight, its two ends out to either side (.frames(2).smooth()). 1.4 blocks. Pivot 8,8,8.', hints)
        at = lambda t: np.array([(sin(t) + 2 * sin(2 * t)) * size / 3, 8 + (cos(t) - 2 * cos(2 * t)) * size / 3, -sin(3 * t) * size / 3.2])
        pts = [at(tau * (i / n) + .3) for i in range(n)]
        for i in range(n - 1):
            m.slab(f'k{i}', pts[i], pts[i + 1], thick, thick, (0, 0, -1), 'silver' if i % 5 else 'light', ext=thick * .28)
        for s, a in ((-1, pts[0]), (1, pts[-1])):
            end = np.array([s * (size * .9 + tail), 8 + s * .8, 0])
            m.thread(f'end{s}', [a, (a + end) / 2 + (0, -.6, 0), end], (lambda k: lambda t: k * (.9 - .5 * t))(thick), lambda t: 'silver' if t < .5 else 'light')
        frames.append(m)
    return frames


@model
def wound_threads():
    m = Sculpt('two threads wound into one, 3 blocks long, standing on their beginning. Pivot 8,-16,8: modelAlong and .scale(width, length / 3, width); '
               '.spin() runs along it. .glow().unshaded().seeThrough()')
    n = 24
    for s in (0, 1):
        pts = []
        for j in range(n + 1):
            q = j / n
            r = 2.6 * abs(cos(pi * q)) ** 1.5 + .55                 # apart at both ends, one in the middle
            a = pi * s + tau * 2.25 * q
            pts.append((r * sin(a), -16 + 48 * q, r * cos(a)))
        m.thread(f't{s}', pts, .42, 'light' if s else 'river', normal=(1, 0, 0), ext=.1)
    return m


@model
def spindle():
    def make(m, p):
        with m.turned(place(z=-22.5, about=(0, 8, 0))):
            m.slab('shaft', (0, 16, 0), (0, 0, 0), .9, .9, (0, 0, -1), 'ebony')
            for y in (12.6, 3.4):
                m.skin(f'disc{y}', [[around((i + .5) / 8, r, r, h) for i in range(8)] for r, h in ((3.1, y + .35), (3.1, y - .35))], 'ebony', lap=1.05)
                for up in (1, -1):
                    m.panel(f'cap{y}{up}', (0, y + .36 * up, 0), (0, 0, -1), (0, up, 0), 4.6, 6.1, 'ebony')
                    m.panel(f'cap_b{y}{up}', (0, y + .352 * up, 0), (0, 0, -1), (0, up, 0), 6.1, 4.6, 'ebony')
            for i in range(7):                                      # wound with silver
                y, r = 4.4 + i * 1.2, 1.5 + .9 * sin(pi * (i + .5) / 7)
                m.skin(f'wind{i}', [[around((j + .5) / 8, r, r, y + .62 + .12 * sin(tau * j / 8)) for j in range(8)], [around((j + .5) / 8, r, r, y - .55 + .12 * sin(tau * j / 8)) for j in range(8)]],
                       'silver' if i % 2 else 'light', lap=1.05)
            for y in (16.3, -.3):
                m.panel(f'end{y}', (0, y, 0), (1, 1, 0), (0, 0, -1), 1.2, 1.2, 'silver', 'silver', 1.2, 'silver')
        x = 5.6
        m.thread('loose', [(2.4, 10.2, -1), (4.4, 10.4, -1), (x, 8.6, -1), (x + .2 * sin(p), 5.0, -1), (x + .4 * sin(p - .6), 1.6, -1)], .26, 'light')
        drop(m, 'drop', (x + .45 * sin(p - .8), -.2, -1), .95)
    return rounds(make, 'the Destiny Thread large: a dark spindle wound with silver thread, its end hanging down with a drop. 1 block. Pivot 8,8,8. .glow()')


def main(assets):
    return write(assets, __name__)


if __name__ == '__main__':
    print('\n'.join(main(sys.argv[1])))
