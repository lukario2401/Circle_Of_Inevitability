"""The box models of keys 6 and 7 of the Second Law pathway: Decline, Certain Death, Sure Hit, the Left Hand, time, senescence and
Ragnarok (kit.py says how a model is made, textures_highest.py draws the pictures).

    python3 tools/model_gen/second_law/highest.py build        writes them into model_fx/second_law/highest
    python3 tools/model_gen/second_law/highest.py look out     contact sheets and the effects as they stand in the game

To add one: a function under @model, named as the model; SecondLawFxHighest has a constant for each. Every pivot is (8, 0, 8)
unless its credit says otherwise. "On a body": in a player's own measure, 16 to the block, feet at 0.
"""
import math

import numpy as np

import models as older                                                  # noqa: F401  (its extrude() is round 0, as everything here)
from kit import MODELS, Sculpt, ball, blister, facing, lathe, lid, on_ground, place, unit

MODELS.clear()                                                          # those of keys 1 to 3 are written by build_models.py
from kit import model  # noqa: E402
import textures_highest  # noqa: E402,F401  (registers the pictures)

TAU = math.tau
polar = older.polar


def tube(m, name, pts, radii, look, segs=8, flat=1.0, front=(0, 0, -1), back=None, lap=1.05, dent=None, cap=True, stretch=1.0):
    """A soft body along the points, the top one first. radii: one each (or (across, deep)); front: which way its flat side looks.
    look: a plate (its height stretched over the whole length) or a material."""
    pts = [np.array(p, float) for p in pts]
    rows, front = [], np.array(front, float)
    for i, p in enumerate(pts):
        a, b = pts[max(0, i - 1)], pts[min(len(pts) - 1, i + 1)]
        up = unit(a - b)
        z = unit(-(front - up * (front @ up)))
        x = np.cross(up, z)
        r = radii[i]
        rx, rz = r if isinstance(r, tuple) else (r, r * flat)
        rows.append([p - x * rx * (dent(i, s) if dent else 1) * math.sin(TAU * s / segs) - z * rz * (dent(i, s) if dent else 1) * math.cos(TAU * s / segs) for s in range(segs)])
    n = len(rows) - 1
    pic = look if not look.startswith('@') else lambda r, c: (look, c / segs, r / n * stretch % 1.0001, (c + 1) / segs, r / n * stretch % 1.0001 + stretch / n)
    m.skin(name, rows, pic, back=back, lap=lap)
    if cap:
        r = radii[0] if not isinstance(radii[0], tuple) else sum(radii[0]) / 2
        lid(m, name + '_end', pts[0], r, look if not look.startswith('@') else (look, .4, 0, .55, .1), unit(pts[0] - pts[1]), 8 if segs % 6 else 12)


def spike(m, name, tip, foot, r, look, segs=4, rows=4, flat=1.0, front=(0, 0, -1), bow=0.0):
    """A point: from r at its foot down to nothing at its tip."""
    tip, foot = np.array(tip, float), np.array(foot, float)
    d = foot - tip
    out = unit(np.array(front, float) - unit(d) * (unit(d) @ np.array(front, float)))
    ts = [i / rows for i in range(rows + 1)]
    tube(m, name, [tip + d * t + out * bow * math.sin(t * math.pi) for t in ts], [max(.06, r * t ** .85) for t in ts], look, segs, flat, front, cap=False, lap=1.0)


# ------------------------------------------------------------------ the Left Hand

# base of each finger (x, y), how it leans, how long its three bones are, how thick
FINGERS = [((4.5, 11.2), .17, (4.4, 3.2, 2.5), 1.28), ((1.5, 12.2), .05, (5.0, 3.7, 2.7), 1.36), ((-1.6, 11.9), -.07, (4.7, 3.4, 2.6), 1.3), ((-4.4, 10.4), -.22, (3.5, 2.6, 2.1), 1.12)]
THUMB = ((4.4, 4.8), .92, (3.6, 3.2, 2.5), 1.55)


def finger(m, name, base, lean, bones, thick, curl, spread, swell, shell, z=0.0, thumb=False):
    p = np.array([base[0], base[1], z], float)
    aim = lean * spread
    side = np.array([math.sin(aim), math.cos(aim), 0.])
    pts, radii, bend = [p.copy()], [thick * 1.02 * swell], 0.0
    for j, long in enumerate(bones):
        bend += math.radians((12, 26, 24)[j] * .4 + (62, 78, 52)[j] * curl) * (.7 if thumb else 1)
        d = side * math.cos(bend) + np.array([0, 0, -1.]) * math.sin(bend)
        fat = thick * (1 - .1 * j)
        pts += [p + d * long * .5, p + d * long]
        radii += [fat * 1.2 * swell, fat * (.9 if j < 2 else .8) * (1 + .4 * (swell - 1))]
        p = p + d * long
    tip = pts[-1] + d * thick * .42
    pts.append(tip)
    radii.append(thick * .42)
    front = unit(np.array([0, 0, -1.]) * math.cos(bend / 2) - side * math.sin(bend / 2) * -1)
    tube(m, name, pts[::-1], radii[::-1], shell, 8, 1.0, front, lap=1.06, stretch=1.0)
    for j in range(3):                                                 # its bones, inside
        a, b = pts[j * 2], pts[j * 2 + 2]
        tube(m, f'{name}_bone{j}', [b + (a - b) * .06, (a + b) / 2, a + (b - a) * .06], [.52, .32, .56], 'bone_blue', 4, cap=False)
    nail = pts[-2] - np.array([0, 0, -1.]) * thick * .1
    n = unit(np.cross(np.cross(d, (0, 0, 1.)), d)) if abs(d[2]) < .95 else np.array([0, 1., 0])
    m.panel(f'{name}_nail', nail + n * thick * .78 * swell - d * thick * .25, d - n * .12, n + d * .12, thick * .95, thick * 1.15, 'nail', 'nail', .3, 'nail')


@model
def left_hand():
    """All of the growth went into it."""
    frames, hints = [], {}
    for f, (curl, spread, swell) in enumerate(((.95, .5, .72), (.26, .9, 1.0), (.02, 1.45, 1.14), (.12, 1.3, 1.27))):
        m = Sculpt('the Left Hand of Decay, raised, its palm to the front: swollen, blue, half clear, its bones showing through. 0 it is still closed, 1 open, 2 spread, 3 swollen even more: '
                   'go between 2 and 3 for its pulse (.frames(4).smooth()). 1.5 blocks tall from the wrist. .seeThrough(). Pivot 8,0,8 = the wrist.', hints)
        k = .9 + .1 * swell
        rows = [((.2, 13.2, .1), (1.6, .9)), ((.1, 12.4, 0), (5.0, 1.7)), ((.1, 10.4, -.1), (5.9, 2.3)), ((.3, 7.2, -.2), (5.8, 2.8)), ((.4, 4.2, 0), (4.6, 2.5)), ((.2, 1.8, .1), (3.1, 2.1)), ((0, -.6, .1), (2.7, 2.1))]
        tube(m, 'palm', [p for p, _ in rows], [(a * k, b * swell) for _, (a, b) in rows], '@flesh_skin', 12, cap=False)
        for i, (base, lean, bones, thick) in enumerate(FINGERS):
            finger(m, f'f{i}', base, lean, bones, thick, curl, spread, swell, '@flesh_skin')
            a, b = np.array([base[0], base[1], 0]), np.array([base[0] * .36, 2.2, .1])
            tube(m, f'meta{i}', [a, (a + b) / 2, b], [.55, .36, .5], 'bone_blue', 4, cap=False)
        base, lean, bones, thick = THUMB
        finger(m, 'thumb', base, lean, bones, thick, curl * .7, .75 + .35 * spread, swell, '@flesh_skin', -.6, True)
        m.panel('lines', (.2, 7.4, -2.98 * swell), (0, 1, 0), (0, 0, -1), 9.4, 9.4, '@palm_lines')
        for i, (x, y, r) in enumerate(((3.4, 3.8, .95), (-3.2, 5.0, 1.15), (-3.9, 8.6, .75), (.8, 5.3, .7), (4.6, 9.2, .8), (-1.2, 2.6, .6))):
            deep = 2.75 * swell * math.sqrt(max(.1, 1 - (x / 6.4) ** 2))
            blister(m, f's{i}', (x, y, -deep), (x * .06, 0, -1), r, .5 + .75 * (swell - .7) * 2, seed=i)
        frames.append(m)
    return frames


@model
def left_arm():
    frames, hints = [], {}
    for f, fat in enumerate((.8, 1.0, 1.12)):
        m = Sculpt('the arm that carries it: from a person\'s left shoulder up to the wrist, swollen blue; 0 thin, 2 pulsing (.frames(3).smooth()). On a body; the wrist is at (-9.4, 33, -1.4). .seeThrough()', hints)
        pts = [(-9.4, 33.6, -1.4), (-9.8, 30.6, -1.2), (-10.4, 27.4, -.6), (-10.2, 24.6, 0), (-8.2, 22.6, .2), (-5.8, 21.8, .1), (-3.8, 21.4, 0)]
        tube(m, 'arm', pts, [r * fat for r in (2.5, 3.0, 3.5, 3.2, 3.5, 3.4, 2.4)], '@flesh_skin', 10, cap=False)
        tube(m, 'bone', [pts[0], pts[1], pts[2], pts[3]], [.8, .5, .5, .9], 'bone_blue', 4, cap=False)
        tube(m, 'bone2', [pts[3], pts[4], pts[5]], [.9, .55, .8], 'bone_blue', 4, cap=False)
        for i, (c, n, r) in enumerate((((-13.2, 27.8, -.8), (-1, .2, -.2), 1.3), ((-10.6, 26, -3.4), (-.1, 0, -1), 1.1), ((-7.2, 25.6, .2), (0, 1, 0), 1.4), ((-9.2, 30.6, -3.8), (0, .2, -1), .8), ((-10.2, 25.4, 3.1), (-.1, 0, 1), 1.5))):
            c = np.array(c) + np.array(n) * (fat - 1) * 3
            blister(m, f's{i}', c, n, r, .9 * fat, seed=i)
        for i in range(4):                                              # its veins run up out of the chest
            y = 19.6 - i * 1.7
            m.slab(f'v{i}', (-7.4 + i * .5, 21.4, -2.6), (-1.4 + i * 1.3, y - 1.2, -2.35), .5 - .06 * i, .3, (0, 0, -1), 'vein_blue')
        frames.append(m)
    return frames


@model
def hand_halo():
    m = Sculpt('rings and rays behind the hand, upright, 1 block across, the same from both sides. Pivot 8,8,8. .unshaded().seeThrough()')
    m.sheet('a', (0, 8, 0), 16, 16, 'halo')
    return m


@model
def hand_print():
    m = Sculpt('the print of the Left Hand on someone, upright, 1 block tall, front only. Pivot 8,8,8. .unshaded().seeThrough()')
    m.sheet('a', (0, 8, 0), 16, 16, 'hand_print')
    return m


# ------------------------------------------------------------------ Certain Death

def helix(m, name, r, turns, high, width, look, start=0.0, n=20, deep=None):
    pts = [np.array([r * math.sin(TAU * (start + turns * i / n)), high * i / n, r * math.cos(TAU * (start + turns * i / n))]) for i in range(n + 1)]
    for i in range(n):
        out = (pts[i] + pts[i + 1]) / 2 * (1, 0, 1)
        m.slab(f'{name}{i}', pts[i + 1], pts[i], width, deep or width, out, look, ext=.12)


@model
def death_beam():
    m = Sculpt('4 blocks of the beam of Certain Death, standing up, 1 block thick at its core\'s shell: a black heart, dark green strands round it, torn smoke outside. Its ends fit onto each other: '
               'set one on the other and give all of them the same .spin(). .seeThrough()')
    lathe(m, 'core', [(4.4, 64), (4.4, 0)], 'death_core', 8, lap=1.05)
    rows = [64 - i * 16 for i in range(5)]
    for name, r, plate_, segs in (('skin', 5.6, 'death_skin', 10), ('wisp', 8.0, 'death_wisp', 10)):
        grid = [[np.array([-r * math.sin(TAU * s / segs), y, -r * math.cos(TAU * s / segs)]) for s in range(segs)] for y in rows]
        look = lambda rr, c, p=plate_, q=segs: ('@' + p, c / q, rr % 2 / 2, (c + 1) / q, rr % 2 / 2 + .5)
        m.skin(name, grid, look, back=look, lap=1.02, lap_h=1.0)
    for i in range(3):
        helix(m, f'h{i}_', 6.3, 1, 64, .55 if i else .8, 'death_light' if i == 0 else 'death_core', i / 3, 18)
    return m


@model
def death_line():
    m = Sculpt('4 blocks of the line along which it will come: a thin pale thread in black, a chevron on it every 2 blocks that points up. Its ends fit onto each other. .unshaded().seeThrough()')
    for w, look in ((.5, 'death_light'),):
        m.slab('thread', (0, 64, 0), (0, 0, 0), w, w, (0, 0, -1), look)
    for i in range(4):
        x, z = ((1.3, 0), (-1.3, 0), (0, 1.3), (0, -1.3))[i]
        m.slab(f'dark{i}', (x, 64, z), (x, 0, z), .45, .45, (0, 0, -1), 'death_core')
    for i in range(2):
        for j, a in enumerate((0.0, 90.0)):
            with m.turned(place((0, 16 + i * 32, 0), y=a)):
                m.sheet(f'c{i}{j}', (0, 0, 0), 11, 11, 'death_chevron')
    return m


@model
def death_floor():
    m = Sculpt('4 blocks of the ground it will pass over, 2 blocks wide, along -Z (the front). Pivot 8,0,8 = the middle of the end it comes from. .unshaded().seeThrough()')
    m.panel('a', (0, .14, -32), (0, 0, -1), (0, 1, 0), 32, 64, '@death_floor')
    return m


@model
def death_seed():
    """What gathers in the hand."""
    frames, hints = [], {}
    rnd = np.random.RandomState(9).rand(20, 4)
    for f, t in enumerate((0, .5, 1.0)):
        m = Sculpt('Certain Death in a hand: 0 splinters far out, 2 a black ball they have gone into (.frames(3).smooth()), 1 block across. Pivot 8,8,8. .seeThrough()', hints)
        c = np.array([0, 8, 0.])
        ball(m, 'core', c, .8 + 2.7 * t, 'death_core', 10, 6)
        ball(m, 'shell', c, 1.4 + 3.4 * t, '@death_skin', 10, 6)
        for i in range(20):
            y = 1 - 2 * (i + .5) / 20
            a = i * 2.39996 + t * 1.6
            d = np.array([math.cos(a) * math.sqrt(1 - y * y), y, math.sin(a) * math.sqrt(1 - y * y)])
            far = (7.8 - 2.8 * rnd[i, 0]) * (1 - t) + (4.2 + 1.4 * rnd[i, 0]) * t
            long = (1.6 + 1.6 * rnd[i, 1]) * (1 - .35 * t)
            m.slab(f'n{i}', c + d * (far + long / 2), c + d * (far - long / 2), .55, .55, (0, 0, -1) if abs(d[2]) < .8 else (1, 0, 0), 'death_light' if i % 3 == 0 else 'death_core')
        frames.append(m)
    return frames


@model
def death_ring():
    m = Sculpt('a ring of black splinters round the beam, 2 blocks across, lying flat (the beam goes up through it). Pivot 8,0,8. .seeThrough()')
    for i in range(26):
        a = i * 360 / 26
        r = 12.5 + (i * 7 % 5) * .5
        p, q = polar(a, r + 3.6, 0), polar(a + 13, r - .8, 0)
        spike(m, f'a{i}', p + (0, 1.5, 0), q, 1.0, 'death_core', 4, 3)
        m.slab(f'b{i}', p * .97 + (0, 1.7, 0), q * 1.06 + (0, .3, 0), .28, .3, (0, 1, 0), 'death_light')
    return m


@model
def death_star():
    m = Sculpt('the black place where something died at once, flat on the ground, 2 blocks across. .seeThrough()')
    on_ground(m, 'a', 'death_star', 32, .1)
    return m


@model
def death_spikes():
    """It is over: black spikes stand up out of the place, and sink."""
    frames, hints = [], {}
    rnd = np.random.RandomState(21).rand(14, 3)
    for f, t in enumerate((0, 1.0, .85)):
        m = Sculpt('a crown of black splinters that shoot up round a body, 1 block across, 2 tall: 0 in the ground, 1 up, 2 leaning out (.frames(3).smooth()). .seeThrough()', hints)
        for i in range(14):
            a = i * 360 / 14
            r = 6.4 if i % 2 else 8.4
            high = (15 + 16 * rnd[i, 0]) * (1 if i % 2 else .66) * t
            lean = (.1 + .12 * rnd[i, 1]) * (1 if f < 2 else 2.4)
            foot, tip = polar(a, r, -.5), polar(a + 6 * rnd[i, 2], r + high * lean, max(.3, high))
            w = 1.9 if i % 2 else 1.5
            spike(m, f's{i}', tip, foot, w * .8, 'death_core', 4, 5, 1, polar(a, 1), .8)
            m.slab(f'e{i}', tip + polar(a, .1), foot + (tip - foot) * .5 + polar(a, .8 + w * .45), .3, .3, polar(a, 1), 'death_light')
        frames.append(m)
    return frames


@model
def dying_candle():
    """How much of it is left."""
    frames, hints = [], {}
    for f, left in enumerate((1.0, .08)):
        m = Sculpt('a black candle that burns down over someone who is Dying: 0 new, 1 a stump in its own wax (.frames(2).smooth()), 1 block tall. .seeThrough()', hints)
        top = 1.6 + 8.6 * left
        lathe(m, 'dish', [(.1, .7), (3.6, .7), (4.6, 1.3), (4.6, .9), (3.4, 0)], 'iron', 10, back='iron')
        lathe(m, 'wax', [(.1, top - .1), (1.6, top + .1), (1.9, top - .5), (1.9 + .4 * (1 - left), 1.4 + .3 * left), (2.3 + 1.0 * (1 - left), .7)], 'black', 8)
        for i in range(5):
            a = i * 72 + 20
            long = (1.4 + (i * 3 % 4) * 1.1) * left
            m.slab(f'd{i}', polar(a, 1.95, top), polar(a, 2.0, top - .5 - long), .8, .6, polar(a, 1), 'death_core')
            ball(m, f'l{i}', polar(a, 2.05 + .6 * (1 - left), max(1.0, top - .7 - long)), .55, 'death_core', 6, 3)
        m.slab('wick', (0, top + .9, 0), (0, top - .2, 0), .3, .3, (0, 0, -1), 'ink')
        for j, a in enumerate((0.0, 90.0)):
            with m.turned(place((0, top + 3.3, 0), y=a + 45)):
                m.sheet(f'flame{j}', (0, 0, 0), 3.9, 5.8, 'flame_dead')
        frames.append(m)
    return frames


@model
def dying_veins():
    m = Sculpt('black veins on a person, chest, back, arms, neck: they pulse with .scale. .seeThrough(). On a body.')
    for s in (-1, 1):
        m.panel(f'v{s}', (.4 * s, 18.0, s * 2.72), (.2, 1, 0), (0, 0, s), 13.5, 13.5, '@veins_dead')
        m.panel(f'leg{s}', (s * 2.1, 7, -2.7), (s * .3, -1, 0), (0, 0, -1), 6.5, 8, '@veins_dead')
        m.panel(f'arm{s}', (s * 8.3, 18, 0), (0, 1, .3 * s), (s, 0, 0), 7, 8.6, '@veins_dead')
    m.panel('brow', (0, 26.6, -4.7), (.3, 1, 0), (0, 0, -1), 8, 6.4, '@veins_dead')
    m.panel('nape', (0, 27.2, 4.7), (-.3, 1, 0), (0, 0, 1), 8, 7.4, '@veins_dead')
    return m


# ------------------------------------------------------------------ Sure Hit

@model
def sure_beam():
    m = Sculpt('2 blocks of the beam of Sure Hit, standing up, 1 block thick: a bright cord, a skin of dark yellow light, two strands wound round it. Its ends fit onto each other. .unshaded().seeThrough()')
    lathe(m, 'core', [(2.5, 32), (2.5, 0)], 'sure_core', 8, lap=1.05)
    segs, r = 10, 5.6
    look = lambda rr, c: ('@sure_skin', c / segs, rr / 2, (c + 1) / segs, rr / 2 + .5)
    m.skin('skin', [[np.array([-r * math.sin(TAU * s / segs), y, -r * math.cos(TAU * s / segs)]) for s in range(segs)] for y in (32, 16, 0)], look, back=look, lap=1.02, lap_h=1.0)
    for i in range(2):
        helix(m, f'h{i}_', 6.8, 1, 32, .9, 'sure' if i else 'sure_core', i / 2, 14)
    return m


@model
def sure_joint():
    m = Sculpt('where Sure Hit turns a corner: a knot of light with four short points, 1 block across, the same from every side. Pivot 8,8,8. .unshaded().seeThrough()')
    ball(m, 'core', (0, 8, 0), 3.4, 'sure_core', 10, 6)
    ball(m, 'shell', (0, 8, 0), 5.4, '@sure_skin', 10, 6)
    for i, d in enumerate(((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1))):
        d = np.array(d, float)
        spike(m, f'p{i}', np.array([0, 8, 0]) + d * 10, np.array([0, 8, 0]) + d * 4.6, 1.3, 'sure_core', 4, 3, 1, (0, 0, -1) if abs(d[2]) < .5 else (1, 0, 0))
    return m


@model
def sure_head():
    m = Sculpt('the point of it: a barbed arrowhead of light, its top the way it flies, 1 block long. Pivot 8,8,8. .unshaded()')
    spike(m, 'tip', (0, 17, 0), (0, 5, 0), 3.4, 'sure_core', 4, 6)
    lid(m, 'under', (0, 5, 0), 3.4, 'sure', (0, -1, 0))
    for i in range(4):
        a = i * 90 + 45
        m.slab(f'barb{i}', polar(a, 1.8, 9), polar(a, 6.6, .6), 1.5, 1.1, polar(a, 1), 'sure')
        m.slab(f'edge{i}', polar(a, 2.6, 9.4), polar(a, 7.3, .9), .5, .6, polar(a, 1), 'sure_core')
    m.slab('stem', (0, 6, 0), (0, -2, 0), 1.6, 1.6, (0, 0, -1), 'sure_core')
    return m


@model
def sure_star():
    m = Sculpt('a four-pointed glint in a ring, upright, 1 block across. Pivot 8,8,8. .unshaded().seeThrough()')
    m.sheet('a', (0, 8, 0), 16, 16, 'sure_star')
    return m


@model
def sure_arm():
    m = Sculpt('Sure Hit wound round a person\'s right arm, a barb over the back of the hand. .unshaded().seeThrough(). On a body.')
    n = 34
    pts = []
    for i in range(n + 1):
        t = i / n
        a = TAU * (4.2 * t)
        half = 3.0 + .25 * math.sin(t * 9)
        x, z = math.sin(a), math.cos(a)
        k = half / max(abs(x), abs(z)) * .5 + half * .62                 # rounder than the arm's box
        pts.append(np.array([6 + x * k, 23.4 - 11.8 * t, z * k]))
    m.thread('coil', pts, lambda t: .75 + .5 * t, lambda t: 'sure_core' if t > .55 else 'sure')
    m.slab('barb', (6, 9.4, -4.4), (6, 13.6, -2.6), 1.5, .9, (0, 0, -1), 'sure_core')
    for y, r in ((12.4, 3.9), (22.6, 3.7)):
        lathe(m, f'ring{y}', [(r, y + .5), (r, y - .5)], 'sure', 8, back='sure_core', cx=6)
    return m


# ------------------------------------------------------------------ Decline, the palm, the dirt

@model
def decline_rim():
    out = []
    for f in range(2):
        m = Sculpt('8 blocks of the edge of Decline: a low curtain of dust with rust in it on a bright rusty line, bent a little. Its front looks in; seen from both sides (.frames(2): two shapes). .seeThrough()')
        m.flip = True
        rnd = np.random.RandomState(40 + f)
        n = 8
        for layer, (deep, high) in enumerate(((0, 34), (5, 24))):
            for i in range(n):
                x0, x1 = 64 - 128 * i / n, 64 - 128 * (i + 1) / n
                z = lambda x: deep + 2.2 * math.sin(x * .07 + f * 2 + layer * 2)
                a, b = np.array([x0, 0, z(x0)]), np.array([x1, 0, z(x1)])
                w = float(np.linalg.norm(b - a))
                u0, u1 = i / n, (i + 1) / n
                if layer == f % 2:
                    u0, u1 = 1 - u0, 1 - u1
                nrm = np.cross(np.array([0, 1., 0]), b - a)
                nrm = nrm if nrm[2] < 0 else -nrm
                h = high
                m.panel(f'd{layer}{i}', (a + b) / 2 + (0, h / 2 - 1, 0), (0, 1, 0), nrm, w * 1.01, h, ('@rim_dust', u0, 0, u1, 1), ('@rim_dust', u1, 0, u0, 1))
        for i in range(16):                                             # stones and flakes along it
            x, s = 60 - 120 * (i + rnd.rand()) / 16, .8 + rnd.rand() * 1.5
            with m.turned(place((x, s * .3 + (rnd.rand() < .3) * rnd.rand() * 20, 4 * rnd.rand() - 1), x=rnd.rand() * 90, y=rnd.rand() * 90)):
                m.panel(f'c{i}', (0, 0, 0), (0, 1, 0), (0, 0, -1), s * 1.5, s, 'rust' if i % 3 else 'stone', 'rust', s * .5, 'rust')
        out.append(m)
    return out


@model
def rust_ground():
    m = Sculpt('ground that has rusted and cracked, flat, 4 blocks across. .seeThrough()')
    on_ground(m, 'a', 'rust_ground', 64, .1)
    return m


@model
def drift():
    m = Sculpt('a scarf of dust that drifts to the front, 3 blocks long, two crossed sheets with flakes in it. Pivot 8,8,8. .seeThrough()')
    for i, a in enumerate((-20.0, 35.0)):
        with m.turned(place((0, 8, 0), z=a)):
            m.panel(f's{i}', (0, 0, 0), (0, 1, 0), (1, 0, 0), 48, 16, ('@drift', 0, 0, 1, 1), ('@drift', 1, 0, 0, 1))
    rnd = np.random.RandomState(3)
    for i in range(14):
        p = (rnd.rand(3) - .5) * (9, 9, 40) + (0, 8, 0)
        with m.turned(place(p, x=rnd.rand() * 180, y=rnd.rand() * 180)):
            s = .6 + rnd.rand() * .9
            m.panel(f'c{i}', (0, 0, 0), (0, 1, 0), (0, 0, -1), s * 1.3, s, 'rust' if i % 2 else 'dust', 'rust' if i % 2 else 'dust', .2, 'rust')
    return m


@model
def wither_palm():
    """The same hand as skin and bone, held out like a shield."""
    frames, hints = [], {}
    for f, (curl, spread) in enumerate(((.5, .7), (.03, 1.2), (.1, 1.1))):
        m = Sculpt('a great withered palm, open to the front, dry skin over bone: 0 half closed, 1 spread, 2 a little less (.frames(3).smooth()), 1.5 blocks tall from the wrist. Pivot 8,0,8.', hints)
        rows = [((.2, 12.6, .1), (4.9, .7)), ((.1, 10.4, 0), (5.2, 1.0)), ((.3, 7.0, .1), (4.7, 1.1)), ((.4, 4.0, 0), (3.6, 1.1)), ((.2, 1.8, .1), (2.3, 1.1)), ((0, -1.4, .1), (2.0, 1.2))]
        tube(m, 'palm', [p for p, _ in rows], [r for _, r in rows], 'husk', 10)
        for i, (base, lean, bones, thick) in enumerate(FINGERS):
            p, aim, bend = np.array([base[0], base[1], 0.]), lean * spread, 0.0
            side = np.array([math.sin(aim), math.cos(aim), 0.])
            for j, long in enumerate(bones):
                bend += math.radians((10, 18, 18)[j] * .4 + (62, 78, 52)[j] * curl)
                d = side * math.cos(bend) + np.array([0, 0, -1.]) * math.sin(bend)
                q = p + d * long
                tube(m, f'f{i}{j}', [q, (p + q) / 2, p], [.62 if j < 2 else .3, .5 - .05 * j, .74], 'husk', 6, front=(0, 0, -1) if abs(d[2]) < .9 else (0, 1, 0))
                p = q
            m.slab(f't{i}', (base[0], base[1], -1.0), (base[0] * .4, 3, -1.25), .5, .4, (0, 0, -1), 'bone')
        base, lean, bones, thick = THUMB
        p, bend = np.array([base[0], base[1], -.3]), 0.0
        side = np.array([math.sin(lean * (.7 + .3 * spread)), math.cos(lean * (.7 + .3 * spread)), 0.])
        for j, long in enumerate(bones):
            bend += math.radians(8 + 30 * curl)
            d = side * math.cos(bend) + np.array([0, 0, -1.]) * math.sin(bend)
            q = p + d * long
            tube(m, f'th{j}', [q, (p + q) / 2, p], [.7 if j < 2 else .35, .6, .9], 'husk', 6)
            p = q
        frames.append(m)
    return frames


@model
def palm_swirl():
    m = Sculpt('the still whirl before the Withering Palm, upright, 1 block across, both sides. Pivot 8,8,8: turn it with roll. .unshaded().seeThrough()')
    m.sheet('a', (0, 8, 0), 16, 16, 'palm_swirl')
    return m


@model
def rot_burst():
    m = Sculpt('flakes flying apart, upright, 1 block across. Pivot 8,8,8. .seeThrough()')
    m.sheet('a', (0, 8, 0), 16, 16, 'rot_burst')
    m.sheet('b', (0, 8, 0), 12, 12, 'rot_burst', 'ew')
    return m


def clod(m, name, c, r, seed):
    ball(m, name, c, r, 'soil', 7, 5, .3, seed, .9)


@model
def grave_clod():
    m = Sculpt('a fistful of grave: earth, roots, a pebble and the end of a bone, 1 block across. Pivot 8,8,8.')
    clod(m, 'a', (0, 8, 0), 5.2, 1)
    clod(m, 'b', (3.4, 9.8, -1.6), 3.2, 2)
    clod(m, 'c', (-3.6, 6.2, 1.8), 3.0, 3)
    clod(m, 'd', (1.6, 4.4, 1.2), 2.8, 5)
    clod(m, 'e', (-2.2, 9.6, 2.6), 2.6, 6)
    ball(m, 'stone', (-2.6, 10.6, -3.0), 1.7, 'stone', 6, 4, .2, 4)
    tube(m, 'bone', [(5.6, 14.8, -4.2), (4.9, 13.8, -3.8), (2, 9.8, -2)], [1.1, .6, .6], 'bone', 6)
    ball(m, 'knob', (6.3, 14.4, -4.6), .85, 'bone', 6, 4)
    for i in range(5):
        a = i * 72 + 10
        p = np.array([0, 12 - i * 1.7, 0]) + polar(a, 3.4)
        m.thread(f'root{i}', [p, p + polar(a, 1.9, .9), p + polar(a + 30, 3.4, .3 - .5 * i)], lambda t: .45 - .25 * t, 'wood_dark')
    for i in range(9):                                                  # and the grass it was ripped up with
        p = np.array([0, 12.6, 0]) + polar(i * 40, .8 + (i * 5 % 4) * .8)
        m.slab(f'grass{i}', p + polar(i * 47, 1.3, 2.2 + (i % 3) * .7), p, .7, .2, polar(i * 47, 1), 'leaf_dead' if i % 2 else 'green_dark')
    return m


@model
def grave_shot():
    m = Sculpt('one piece of grave dirt in flight, its top the way it flies, with its streak behind it, 2 blocks long. Pivot 8,8,8.')
    clod(m, 'a', (0, 9, 0), 2.6, 7)
    ball(m, 'stone', (.9, 10.6, -.6), 1.3, 'stone', 6, 4, .2, 4)
    for i in range(6):
        a = i * 60
        long = 9 + (i * 5 % 4) * 4
        m.slab(f's{i}', polar(a, 1.7, 7.5), polar(a, .7, 7.5 - long), .55, .4, polar(a, 1), 'soil' if i % 2 else 'dust')
    for i, y in enumerate((-2, -6, -11)):
        clod(m, f'd{i}', (math.sin(i * 2) * 1.2, y, math.cos(i * 2) * 1.1), .9 - .15 * i, 9 + i)
    return m


@model
def grave_hole():
    m = Sculpt('where the ground was ripped up: a ragged black hole with a rim of thrown earth, 1.4 blocks across.')
    lid(m, 'in', (0, .12, 0), 7.4, 'hollow', segs=12)
    rnd = np.random.RandomState(2)
    for i in range(22):
        r = 1.5 + rnd.rand() * 1.3
        ball(m, f'r{i}', polar(i * 360 / 22 + rnd.rand() * 9, 7.2 + rnd.rand() * 2.6, .3), r, 'soil', 6, 4, .3, i, .62)
    for i in range(7):
        a = i * 51 + 20
        m.slab(f'g{i}', polar(a, 9.6, 2.6), polar(a, 8.2, .8), .8, .2, polar(a, 1), 'green_dark')
    return m


# ------------------------------------------------------------------ time

@model
def dial():
    m = Sculpt('the face of a clock in shallow water, flat on the ground, 1 block across. .unshaded().seeThrough()')
    on_ground(m, 'a', 'dial', 16, .1)
    return m


def pointer(m, long, wide, tail):
    look = 'water_solid'
    m.slab('a', (0, .5, tail), (0, .5, -long * .72), wide * .62, .5, (0, 1, 0), look)
    m.slab('b', (0, .52, -long * .3), (0, .52, -long * .62), wide * 1.2, .5, (0, 1, 0), look)
    for s in (-1, 1):
        m.slab(f'tip{s}', (s * wide * .5, .5, -long * .7), (0, .5, -long), wide * .62, .5, (0, 1, 0), look)
        m.slab(f'edge{s}', (s * wide * .34, .72, tail), (s * wide * .34, .72, -long * .7), wide * .14, .3, (0, 1, 0), 'slate')
    lathe(m, 'hub', [(.1, 1.2), (wide * .8, 1.1), (wide * 1.0, .1)], 'slate', 8)


@model
def dial_hand_long():
    m = Sculpt('the long hand of that clock, pointing to the front, .43 blocks: turn it with yaw, the same scale as the dial.')
    pointer(m, 6.8, .62, 1.5)
    return m


@model
def dial_hand_short():
    m = Sculpt('the short hand of that clock, pointing to the front, .28 blocks.')
    pointer(m, 4.4, .8, 1.1)
    return m


def wall(m, pic, high):
    """8 blocks of a wall of 'pic', which goes on sideways without a seam; seen from both sides."""
    for i in range(4):
        u0, u1 = i / 4, (i + 1) / 4
        m.panel(f'w{i}', (48 - i * 32, high / 2, 0), (0, 1, 0), (0, 0, -1), 32.05, high, ('@' + pic, u0, 0, u1, 1), ('@' + pic, u1, 0, u0, 1))


@model
def rim_water():
    m = Sculpt('8 blocks of a low wall of thin water, 2 blocks high: tile it round a circle, its front looks in; seen from both sides. .unshaded().seeThrough()')
    wall(m, 'water_wall', 32)
    return m


@model
def rim_sky():
    m = Sculpt('8 blocks of the hem of Ragnarok, a wall of dark licking up, 4 blocks high: tile it round a circle as rim_water. .unshaded().seeThrough()')
    wall(m, 'sky_hem', 64)
    return m


@model
def time_drop():
    m = Sculpt('a great drop of water that takes its time, 1 block tall, a small ring of light on it. Pivot 8,8,8. .seeThrough()')
    rows = [(.1, 16), (.9, 13.6), (2.4, 10.4), (4.0, 6.6), (4.2, 4.0), (3.0, 1.5), (1.1, .4)]
    lathe(m, 'drop', rows, 'water', 10)
    lid(m, 'low', (0, .4, 0), 1.1, 'water', (0, -1, 0))
    lathe(m, 'in', [(.1, 9.6), (1.4, 7.4), (1.9, 5), (1.0, 3)], 'water_solid', 8)
    return m


def round_card(m, name, c, r, pic):
    for s, n in ((-1, 'f'), (1, 'b')):
        m.panel(name + n, (c[0], c[1], c[2] + s * .55), (0, 1, 0), (0, 0, s), r * 2, r * 2, '@' + pic if s < 0 else ('@' + pic, 0, 0, 1, 1))
    with m.turned(place(c, x=90)):
        lathe(m, name + 'rim', [(r * .93, .5), (r * .93, -.5)], 'slate', 14)


for _name, _what in (('moment_begin', 'a seed that has opened: the beginning'), ('moment_course', 'a wheel that turns: the process'), ('moment_end', 'a skull: the outcome')):
    def _made(name=_name, what=_what):
        m = Sculpt(f'one third of an event, a round window with {what}. 1 block across, read from the front and from behind. Pivot 8,8,8. .seeThrough()')
        round_card(m, 'c', (0, 8, 0), 7.6, name)
        return m
    _made.__name__ = _name
    model(_made)


@model
def moment_link():
    m = Sculpt('the bit of thread between two of them, across, .5 blocks long. Pivot 8,8,8.')
    m.slab('a', (4, 8, 0), (-4, 8, 0), .8, .8, (0, 0, -1), 'water_solid')
    for s in (-1, 1):
        ball(m, f'k{s}', (s * 3.6, 8, 0), .8, 'slate', 6, 4)
    return m


@model
def moment_blade():
    m = Sculpt('the cut: a thin upright blade of light, pointed at both ends, 2 blocks tall. Pivot 8,8,8. .unshaded().seeThrough()')
    for a in (0.0, 90.0):
        with m.turned(place((0, 8, 0), y=a)):
            tube(m, f't{a}', [(0, 17, 0), (0, 5, 0), (0, 0, 0), (0, -5, 0), (0, -17, 0)], [(.02, .02), (.5, .1), (.75, .12), (.5, .1), (.02, .02)], 'milk', 4, cap=False)
    return m


# ------------------------------------------------------------------ senescence

@model
def cobwebs():
    frames, hints = [], {}
    for f, t in enumerate((.12, .5, .8, 1.0)):
        m = Sculpt('years on a person: cobwebs from the shoulders and arms to the ground, dust lying on head and shoulders, long thin hair; 0 hardly any, 3 all of it (.frames(4).smooth()). On a body. .seeThrough()', hints)
        for i, (a, r, y, w) in enumerate(((35, 6.5, 22, 13), (-40, 6.5, 21, 14), (145, 6, 23, 14), (-140, 6, 21, 13), (90, 8.4, 19, 11), (-90, 8.4, 20, 11))):
            size = w * (.25 + .75 * t)
            top = polar(a, r, y)
            out = polar(a, 1)
            up = unit(np.array([0, 1, 0]) - out * .62)
            side = np.cross(up, unit(out + (0, .6, 0)))
            c = top - up * size / 2 + side * size * .1
            look = ('@cobweb', 0, 0, 1, 1) if i % 2 else ('@cobweb', 1, 0, 0, 1)
            m.panel(f'web{i}', c + out * .8, up, np.cross(side, up), size, size, look, look)
        for i in range(9):                                              # hair and beard: thin white strands
            a = (-24, 0, 24, 75, 105, 180, 150, 210, 285)[i]
            long = (5 + (i * 5 % 4) * 1.4) * t + .3
            r = 4.5
            p = polar(a, r, 24.4 if i < 3 else 27)
            q = p + polar(a, .5 + .5 * t, -long)
            m.slab(f'hair{i}', p, q, 1.9 if i < 3 else 1.6, .5, polar(a, 1), 'pillow')
            m.slab(f'thin{i}', q + (0, .2, 0), q + polar(a + 20, .5, -long * .5), .8, .4, polar(a, 1), 'milk')
        for i, (c, s) in enumerate((((0, 32.2, 0), (7.6, 7.6)), ((-6.2, 24.2, 0), (4.2, 3.8)), ((6.2, 24.2, 0), (4.2, 3.8)))):
            m.panel(f'dust{i}', np.array(c) + (0, .7 * t - .6, 0), (0, 0, -1), (0, 1, 0), s[0], s[1], 'dust', None, .2 + 1.3 * t, 'dust')
        frames.append(m)
    return frames


@model
def moon():
    m = Sculpt('a pale, pitted moon, 1 block across. Pivot 8,8,8.')
    ball(m, 'a', (0, 8, 0), 6.2, 'bone', 12, 8, .02, 3)
    for i in range(9):
        a, y = i * 2.4, -.7 + .17 * i
        d = np.array([math.cos(a) * math.sqrt(1 - y * y), y, math.sin(a) * math.sqrt(1 - y * y)])
        with m.turned(facing(np.array([0, 8, 0]) + d * 6.15, d, i * 40)):
            r = .8 + (i * 5 % 4) * .42
            lathe(m, f'pit{i}', [(r * .7, .02), (r, .28), (r * 1.25, -.1)], 'dust', 8)
            lid(m, f'floor{i}', (0, .04, 0), r * .75, 'dust')
    return m


@model
def old_sun():
    m = Sculpt('a sun that goes over in a second: a glowing ball in a flat wheel of rays that looks up and down, 1 block across: hold it out over someone by its pivot and they see all of it. Pivot 8,8,8. .unshaded()')
    ball(m, 'a', (0, 8, 0), 3.9, 'gold', 12, 8)
    for i in range(12):
        a = i * 30
        d = polar(a, 1)
        long = 8 if i % 2 == 0 else 6.4
        spike(m, f'r{i}', np.array([0, 8, 0]) + d * long, np.array([0, 8, 0]) + d * 4.1, 1.15, 'gold', 4, 4, 1, (0, 1, 0))
    return m


@model
def old_gear():
    """It has run long enough."""
    frames, hints = [], {}
    rnd = np.random.RandomState(6).rand(16, 4) - .5
    for f, t in enumerate((0, .14, 1.0)):
        m = Sculpt('a rusted wheel that breaks: 0 whole, 1 cracked, 2 its pieces on the ground (.frames(3).smooth()), upright, 1 block across, its middle 8 over the ground. Pivot 8,8,8.', hints)
        n = 12
        for i in range(n):
            mid = TAU * (i + .5) / n
            c = np.array([math.sin(mid), math.cos(mid), 0]) * 5.5
            r = rnd[i % 16]
            rest = np.array([c[0] * 1.45 + r[0] * 5, -7.5 + abs(r[1]) * .8, r[2] * 9])
            at = (c * (1 + t * 1.2 * (i % 4 != 0)) if f < 2 else rest) + (0, 8, 0)
            with m.turned(place(at, x=(90 + 20 * r[3]) * (t if f == 2 else 0), y=0, z=-math.degrees(mid) + r[1] * 90 * t)):
                m.panel(f'arc{i}', (0, 0, 0), (0, 1, 0), (0, 0, -1), 3.12, 1.5, 'rust', 'rust', 1.5, 'rust')
                m.panel(f'rail{i}', (0, .66, 0), (0, 1, 0), (0, 0, -1), 3.35, .55, 'iron', 'iron', 2.1, 'iron')
                m.panel(f'tooth{i}', (0, 1.5, 0), (0, 1, 0), (0, 0, -1), 1.5, 1.3, 'iron' if i % 4 == 1 else 'rust', 'rust', 1.3, 'rust')
                m.panel(f'cap{i}', (0, 2.25, 0), (0, 1, 0), (0, 0, -1), .95, .5, 'rust', 'rust', 1.0, 'rust')
        for i in range(6):
            a = TAU * i / 6 + .26
            d, r = np.array([math.sin(a), math.cos(a), 0]), rnd[(i + 9) % 16]
            at = d * 3.2 * (1 + t * .6 * (i % 2)) if f < 2 else np.array([r[0] * 10, -7.6, r[1] * 10])
            with m.turned(place(np.array(at) + (0, 8, 0), x=88 if f == 2 else 0, z=-math.degrees(a) + r[2] * 70 * t)):
                m.panel(f'spoke{i}', (0, 0, 0), (0, 1, 0), (0, 0, -1), .8, 3.7, 'rust', 'rust', .8, 'rust')
        with m.turned(place((0, 8, 0) if f < 2 else (.8, .7, -1), x=90 if f < 2 else 0)):
            lathe(m, 'hub', [(.1, 1.5), (1.0, 1.5), (1.0, .9), (1.8, .9), (1.8, -.9), (1.0, -.9), (1.0, -1.5), (.1, -1.5)], 'iron', 8)
        frames.append(m)
    return frames


# ------------------------------------------------------------------ Second Law

@model
def the_arrow():
    m = Sculpt('the Arrow: a great old arrow, its point down at the pivot 8,0,8, its feathers in the air, 4 blocks long.')
    tube(m, 'shaft', [(0, 60, 0), (0, 36, 0), (0, 11, 0)], [.95, 1.1, 1.0], 'slate', 6)
    tube(m, 'point', [(0, 13.4, 0), (0, 11, 0), (0, 8.2, 0), (0, 5.4, 0), (0, 2.7, 0), (0, 0, 0)], [(1.1, 1.0), (4.4, 1.2), (3.5, 1.0), (2.4, .8), (1.2, .5), (.06, .06)], 'water_solid', 4, cap=False, lap=1.0)
    for s in (-1, 1):
        m.slab(f'barb{s}', (s * 1.1, 11.6, 0), (s * 5.8, 15.6, 0), 1.7, .8, (0, 0, -1), 'water_solid')
        m.slab(f'edge{s}', (s * 5.9, 15.9, 0), (s * .3, .4, 0), .5, .5, (0, 0, -1), 'milk')
    lathe(m, 'bind', [(1.7, 17), (1.7, 14)], 'brass', 8)
    for i in range(3):
        for j in range(6):
            a = i * 120
            y = 58 - j * 2.7
            m.slab(f'f{i}{j}', polar(a, 1, y - 2.2), polar(a, 5.4 - .32 * j, y + 1.6), 2.4, .3, np.cross(polar(a, 1), (0, 1, 0)), 'pillow' if j % 3 else 'water_solid')
    lathe(m, 'nock', [(1.5, 63.5), (1.3, 60)], 'slate', 6)
    lathe(m, 'bind2', [(1.5, 42), (1.5, 40)], 'brass', 8)
    return m


@model
def arrow_mark():
    m = Sculpt('a flat arrow of water that slides along the edge, pointing to the front, 2 blocks long. .unshaded().seeThrough()')
    m.slab('shaft', (0, .6, 14), (0, .6, -8), 3.0, .6, (0, 1, 0), 'water')
    for s in (-1, 1):
        m.slab(f'h{s}', (s * 7.5, .6, -2.6), (0, .6, -15), 3.0, .6, (0, 1, 0), 'water_solid')
        m.slab(f't{s}', (s * 5.5, .6, 17), (0, .6, 9), 2.2, .6, (0, 1, 0), 'water')
    return m


@model
def level():
    """All warmth evens out."""
    frames, hints = [], {}
    for f, tip in enumerate((26, 0)):
        t = f / 1.0
        m = Sculpt('a great balance of dark stone: in one bowl fire, in the other ice; 0 it leans, 1 it is level and both are lukewarm (.frames(2).smooth()). 2 blocks tall. .seeThrough()', hints)
        lathe(m, 'foot', [(.1, 2.6), (2.0, 2.4), (6.2, 1.2), (6.6, 0)], 'slate', 10)
        tube(m, 'post', [(0, 27, 0), (0, 14, 0), (0, 1.6, 0)], [1.0, 1.3, 1.7], 'slate', 8)
        ball(m, 'knob', (0, 28.6, 0), 1.7, 'brass', 8, 5)
        a = math.radians(tip)
        for s in (-1, 1):
            end = np.array([s * 12 * math.cos(a), 26 + s * 12 * math.sin(a), 0])
            m.slab(f'beam{s}', (0, 26, 0), end, 1.6, 1.3, (0, 0, -1), 'slate')
            ball(m, f'end{s}', end, 1.1, 'brass', 6, 4)
            low = end + (0, -11, 0)
            for k in range(3):
                m.slab(f'c{s}{k}', end, low + polar(k * 120 + 30, 4.6), .35, .35, (0, 0, -1), 'iron')
            lathe(m, f'pan{s}', [(5.6, low[1] + .7), (4.6, low[1] - .9), (2.4, low[1] - 1.9), (.2, low[1] - 2.2)], 'brass', 10, back='brass', cx=low[0])
            hot = s < 0
            big = (3.4 if hot else 1.1) * (1 - t) + 2.3 * t
            tube(m, f'glow{s}', [low + (0, big * 2.6, 0), low + (0, big * 1.3, 0), low + (0, .2, 0), low + (0, -.8, 0)], [.15, big * .62, big * .95, big * .6], 'warmth' if hot else 'water_solid', 8, cap=False)
            for k in range(4):
                p = low + polar(k * 90 + 20, big * .85, 0)
                tube(m, f'l{s}{k}', [p + (0, big * 1.4, 0), p + (0, -.4, 0)], [.1, big * .36], 'warmth' if hot else 'water_solid', 4, cap=False)
        frames.append(m)
    return frames


@model
def warmth():
    m = Sculpt('warmth on its way: a soft ember with a tail, its top is its front, 1 block long. Pivot 8,8,8. .unshaded()')
    tube(m, 'a', [(0, 14, 0), (0, 13, 0), (0, 11, 0), (0, 8.6, 0), (0, 6, 0), (0, 3.4, 0), (0, 1.2, 0), (0, -1, 0)], [.5, 1.6, 2.5, 2.5, 1.7, 1.0, .5, .08], 'warmth', 8, cap=False)
    for i in range(3):
        a = i * 120
        spike(m, f't{i}', polar(a, 1.9, 1.6 - i), polar(a, 1.9, 9), 1.0, 'warmth', 4, 4, 1, polar(a, 1), .7)
    return m


@model
def one_virus():
    """What is left when there is no body any more."""
    m = Sculpt('one virus, as large as a head: a faceted shell, a crown of knobbed spikes, a coil inside. 1 block across. Pivot 8,8,8. .seeThrough()')
    c = np.array([0, 8, 0.])
    phi = (1 + 5 ** .5) / 2
    corners_ = [unit(v) for v in [(0, s, t * phi) for s in (-1, 1) for t in (-1, 1)] + [(s, t * phi, 0) for s in (-1, 1) for t in (-1, 1)] + [(t * phi, 0, s) for s in (-1, 1) for t in (-1, 1)]]
    ball(m, 'shell', c, 4.3, 'slime', 10, 6)
    helix(m, 'coil', 1.7, 3, 5, .7, 'red_ink', 0, 26)
    for e in range(len(m.elements) - 26, len(m.elements)):              # the coil stands in its middle
        name, frm, to, faces, r = m.elements[e]
        m.elements[e] = (name, [frm[0], frm[1] + 5.5, frm[2]], [to[0], to[1] + 5.5, to[2]], faces, (r[0], r[1], r[2] + (0, 5.5, 0)))
    k = 0
    for i, a in enumerate(corners_):
        for b in corners_[i + 1:]:
            if np.linalg.norm(a - b) < 1.1:
                m.slab(f'e{k}', c + a * 4.6, c + b * 4.6, .55, .55, a + b, 'green_dark')
                k += 1
    for i, d in enumerate(corners_):
        n = (0, 0, -1) if abs(d[2]) < .7 else (1, 0, 0)
        m.slab(f's{i}', c + d * 6.9, c + d * 4.4, .5, .5, n, 'green')
        ball(m, f'k{i}', c + d * 7.2, .85, 'green', 6, 4)
    for i, d in enumerate(unit(a + b + e) for q, a in enumerate(corners_) for w, b in enumerate(corners_[q + 1:], q + 1) for e in corners_[w + 1:]
                          if max(np.linalg.norm(a - b), np.linalg.norm(b - e), np.linalg.norm(a - e)) < 1.1):
        n = (0, 0, -1) if abs(d[2]) < .7 else (1, 0, 0)
        m.slab(f't{i}', c + d * 5.8, c + d * 3.9, .32, .32, n, 'green_dark')
    return m


# ------------------------------------------------------------------ Ragnarok

@model
def sky():
    m = Sculpt('the sky of Ragnarok: a dome, 1 block across at scale 1 (scale it to twice the radius), seen only from inside, an old bruise that winds round its top. .glow().unshaded(), without .seeThrough()')
    n, r = 36, 8.0
    ring = lambda a: [np.array([-r * math.cos(a) * math.sin(TAU * i / n), r * math.sin(a), -r * math.cos(a) * math.cos(TAU * i / n)]) for i in range(n)]
    angles = [math.radians(a) for a in (90 - 1.2, 82, 72, 61, 50, 39, 28, 17, 7, -4)]
    q = len(angles) - 1
    m.skin('sky', [ring(a) for a in angles], lambda row, c: ('@sky_bruise', (c + 1) / n, row / q, c / n, (row + 1) / q), lap=1.012, lap_h=1.012, flip=True)
    m.panel('top', (0, 7.99, 0), (0, 0, -1), (0, -1, 0), .6, .6, 'black')
    return m


@model
def eclipse():
    m = Sculpt('a sun with nothing in it, flat, looking down, 1 block across. Pivot 8,0,8. .glow().unshaded()')
    m.panel('a', (0, 0, 0), (0, 0, -1), (0, -1, 0), 16, 16, '@eclipse')
    return m


@model
def number():
    out = []
    for n in range(10):
        m = Sculpt('a figure of the last minute, upright, .75 blocks wide and 1 tall, read from the front (.frames(10), frame = the figure). Pivot 8,8,8. .glow().unshaded()')
        m.flip = True
        m.panel('a', (0, 8, 0), (0, 1, 0), (0, 0, -1), 12, 16, f'@number_{n}', (f'@number_{n}', 0, 0, 1, 1))
        out.append(m)
    return out


@model
def great_horn():
    """It has waited since the beginning for this."""
    m = Sculpt('the horn of Ragnarok: a great curved horn, its mouth to the front, banded with dark iron and runes, 3 blocks long. Pivot 8,8,8.')
    n = 13
    pts, radii = [], []
    for i in range(n):
        t = i / (n - 1)                                                 # 0 its wide mouth
        a = 2.35 * t ** 1.05
        pts.append(np.array([2.6 * math.sin(t * 3), 8 + 17 * (1 - math.cos(a)) - 5, -20 + 25 * math.sin(a) * (1 - .12 * t) + 1.5 * t]))
        radii.append(7.0 * (1 - t) ** 1.25 + 1.0 + (1.6 if i == 0 else 0))
    front = (1, 0, 0)
    rows = []
    for i, p in enumerate(pts):
        up = unit(pts[max(0, i - 1)] - pts[min(n - 1, i + 1)])
        z = unit(-(np.array(front, float) - up * (np.array(front, float) @ up)))
        x = np.cross(up, z)
        rows.append([p - x * radii[i] * math.sin(TAU * s / 12) - z * radii[i] * math.cos(TAU * s / 12) for s in range(12)])
    m.skin('horn', rows, 'horn', back='hollow', lap=1.05)
    for k, (i, w) in enumerate(((0, .75), (2, .9), (5, .9), (8, .8), (11, .8))):
        up = unit(pts[max(0, i - 1)] - pts[min(n - 1, i + 1)])
        z = unit(-(np.array(front, float) - up * (np.array(front, float) @ up)))
        x = np.cross(up, z)
        r = radii[i] * 1.07 + .12
        ring = lambda c: [c - x * r * math.sin(TAU * s / 12) - z * r * math.cos(TAU * s / 12) for s in range(12)]
        m.skin(f'band{k}', [ring(pts[i] + up * w), ring(pts[i] - up * w)], 'iron', back='iron', lap=1.05)
        if 0 < k < 4:
            for s in range(0, 12, 2):                                   # runes on it
                d = -x * math.sin(TAU * s / 12) - z * math.cos(TAU * s / 12)
                m.slab(f'rune{k}{s}', pts[i] + d * (r + .12) + up * w * .62, pts[i] + d * (r + .12) - up * w * .62, .45, .3, d, 'gold')
    m.slab('cord', pts[2] + (0, radii[2], 0), pts[8] + (0, -radii[8] + .4, 0), .5, .5, (1, 0, 0), 'wood_dark')
    lathe(m, 'lip', [(1.5, pts[-1][1] + .9), (1.7, pts[-1][1] - .4)], 'brass', 8, back='brass', cx=pts[-1][0], cz=pts[-1][2])
    return m


@model
def cracked_sky():
    """0 whole, 1 breaking, 2 fallen."""
    frames, hints = [], {}
    rnd = np.random.RandomState(14).rand(48, 4) - .5
    for f, t in enumerate((0, .12, 1.0)):
        m = Sculpt('shards of the sky: a flat pane 3 blocks wide, looking down, that breaks (0, 1) and falls (2): .frames(3).smooth(). Pivot 8,0,8. .glow()', hints)
        for i in range(48):
            a, r = i * 2.39996, 3.3 * math.sqrt(i + .3)
            c = np.array([math.cos(a) * r, 0, math.sin(a) * r])
            fall = np.array([rnd[i, 0] * 10, -34 * t * (1 + rnd[i, 1]), rnd[i, 2] * 10]) * t
            with m.turned(place(c * (1 + .5 * t) + fall, x=rnd[i, 0] * 200 * t, y=i * 40, z=rnd[i, 3] * 200 * t)):
                s = 5.4 - 1.6 * abs(rnd[i, 1])
                m.panel(f'p{i}', (0, 0, 0), (0, 0, -1), (0, -1, 0), s, s * .8, 'bruise_solid', 'black', .7, 'black' if i % 3 else 'bruise_solid')
        frames.append(m)
    return frames
