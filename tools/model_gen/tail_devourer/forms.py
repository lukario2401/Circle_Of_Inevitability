"""The Mythical Forms of the Tail Devourer (shelf 'higher'), all in their real size: 16 is a block.

    sea_head 0 shut .. 3 wide, sea_eyes, sea_segment, sea_segment_fin, sea_tail       4: the Sea Monster; its body follows its head piece by piece
    (hydra_body and the necks and heads are in beasts.py)                              3: the Hydra
    angel_maw, angel_shell_a, _b, angel_tendril, angel_neck                            2: the Angel of Devouring
    juice_body, juice_core, juice_mouth                                                1: Chaos Gastric Juices
    ring_body, ring_head, ring_face, ring_horns, ring_shroud                           0: Tail Devourer
"""
import math

import numpy as np

import skins  # noqa: F401
from beasts import Loft, along, cheeks, gums, row_of_teeth, skull, smooth_, snake, sockets, sweep, _dragon
from kit import Thing, ball, frames, lathe, lid, named, place, rib, shelf, unit

higher = shelf('higher')
V = np.array
TAU = math.tau


# ------------------------------------------------------------------ 4: the Sea Monster: a gulper eel with the skin and teeth of a shark

SEA_OPENS = (0, 13, 40, 74)
SEA_HINGE = (0, 0, 4)


def _sea_lofts():
    brow = lambda t, s: 2.6 * math.exp(-((abs(s) - .56) / .13) ** 2) * math.exp(-((t - .72) / .09) ** 2)
    up_ = Loft([(26, 15, -10, 15.5, 1), (17, 17.4, -9, 17.4, 1), (8, 19.4, -5, 18.4, 1), (-2, 20.4, -1.5, 18.0, .95), (-13, 20.0, .5, 16.6, .95), (-24, 18.6, 1.0, 14.6, .92), (-35, 16.0, .8, 12.2, .9), (-45, 12.6, .8, 10.0, .9), (-52, 8.4, 1.8, 8.4, .95), (-56, 3.6, 3.6, 7.0, 1)], brow)
    low_ = Loft([(24, 14, -10, -15, 1), (13, 16.6, -8, -19, .95), (2, 18.8, -3.4, -21.5, .95), (-9, 19.2, .0, -20.5, .92), (-20, 18.2, .6, -17.6, .9), (-31, 16.0, .4, -13.6, .9), (-41, 12.6, .0, -9.6, .9), (-48, 8.4, .4, -6.4, .95), (-51.5, 3.8, 1.2, -3.6, 1)])
    return up_, low_


SEA_EYES = [((13.6, 11.6, -33.5), (-.3, 1, .1), (.78, .42, -.36), 6.2, 4.0, '@eye_slit')]


def _sea_turns(f):
    a = SEA_OPENS[f]
    return place(about=SEA_HINGE, x=a * .42), place(about=SEA_HINGE, x=-a * .58)


@higher
def sea_head():
    def build(m, f):
        (top, low), (up_, low_) = _sea_turns(f), _sea_lofts()
        with m.turned(top):
            skull(m, 'skull', up_, '@sea_hide', cols=13, inside='@sea_mouth', vault=.4)
            gums(m, 'gum', up_, 1.9, a=.13, b=.87, n=19)
            size = lambda s: 6.2 + 5.8 * math.exp(-((s - .40) / .05) ** 2) + 1.6 * (s - .2) * 3
            for ring, (k, lift, long, wide) in enumerate(((.99, 0, 1, 1), (.84, 1.2, .72, .85), (.69, 2.6, .55, .75))):
                places = [(s + ring * .011, size(s) * long, 4.4 * wide) for s in np.linspace(.17, .5 - ring * .012, 13 - ring * 2)]
                row_of_teeth(m, f'up{ring}', up_, places, -1, 61 + ring, k=k, lift=lift, look='@shark_tooth', old=0, parts=1 if ring else 2, curl=.12, spread=.16)
            sockets(m, SEA_EYES, k=1.6)
            for e in (1, -1):
                z = 0
                m.flap(f'dorsal{e}', rib(5, 5, lambda r, c, e=e: V((e * (.7 - .6 * (1 - r)), 17.0 + 21 * (1 - r), 24 - 30 * ((1 - c) if e < 0 else c) + (1 - r) * 13))), lambda r, c, e=e: ('@sea_fin', 1 - c / 4, r / 4, 1 - (c + 1) / 4, (r + 1) / 4) if e > 0 else ('@sea_fin', c / 4, r / 4, (c + 1) / 4, (r + 1) / 4))
                m.tube(f'brow{e}', [(e * a, b, c) for a, b, c in ((15.0, 12.0, -23), (14.8, 13.8, -29), (12.6, 13.6, -36), (9.4, 11.0, -42))], lambda t: .8 + 1.7 * math.sin(math.pi * min(1, t + .1)) ** .8, '@shark_fin_dark', 6)
        with m.turned(low):
            skull(m, 'jaw', low_, '@sea_under', cols=13, inside='@sea_mouth', flip=True, vault=.62)
            gums(m, 'lowgum', low_, 1.7, a=.15, b=.85, n=19)
            size = lambda s: 5.0 + 3.6 * math.exp(-((s - .43) / .04) ** 2) + 1.0 * (s - .2) * 3
            for ring, (k, lift, long, wide) in enumerate(((.91, .6, 1, 1), (.82, -.6, .7, .85))):
                places = [(s + ring * .011, size(s) * long, 4.0 * wide) for s in np.linspace(.19, .5 - ring * .012, 12 - ring * 2)]
                row_of_teeth(m, f'low{ring}', low_, places, 1, 71 + ring, k=k, lift=lift, look='@shark_tooth', old=0, parts=1 if ring else 2, curl=.1, spread=.14)
            m.tube('tongue', [(0, -8, 4), (0, -5.5, -8), (0, -4.5 + f * .5, -20), (0, -4 + f * 1.4, -30 - f), (1, -4.4 + f * 2.4, -38 - 2 * f)], lambda q: 6.4 - 4.2 * q, '@tongue', 8, squash=.35)
            for e in (1, -1):                                          # its breast fins
                m.blade(f'fin{e}', (e * 15.5, -11, 16), (e * 42, -24, 36), 24, (e * .45, 1, .2), '@sea_fin', bend=4.0, parts=3)
        P, Q = Loft([(14, 17.6, -9, 9, 1), (-16, 19.6, .4, 9, 1)]), Loft([(14, 16.4, -9, -9, 1), (-16, 18.4, .2, -9, 1)])
        cheeks(m, 'cheek', top, low, P, Q, (0, 1), rows=4)
        a4 = lambda q, p: (q @ V((*p, 1)))[:3]
        # the throat: rings of teeth going down into the dark
        for k, (z, back) in enumerate(((-6, 1.0), (4, .84), (12, .66))):
            a, b = a4(top, (0, 8, z)), a4(low, (0, -11, z))
            c, tall, wide = (a + b) / 2, float(np.linalg.norm(a - b)) / 2, 17.5 * back
            up = unit(a - b)
            for i in range(11):
                q = TAU * (i + .5 * (k % 2)) / 11
                out = V((math.sin(q) * wide, 0, 0)) + up * math.cos(q) * tall * back
                m.fang(f'throat{k}_{i}', c + out, -unit(out) + V((0, 0, -.55)), (8.5 - 1.6 * k) * (.55 + .15 * f), 3.6, '@fang_old' if (i + k) % 4 == 0 else '@fang', (0, 0, 2), 1 if k else 2, spin=0)
        a, b = a4(top, (0, 12, 14)), a4(low, (0, -14, 14))
        m.panel('dark', (a + b) / 2, a - b, (0, 0, -1), 40, float(np.linalg.norm(a - b)) * 1.06, '@maw_dark')
    return frames('the head of the Sea Monster, 5 blocks long and nearly all of it mouth. 0 shut, 1 breathing, 2 half, 3 wide. .frames(4).smooth(). Pivot 8,0,8 = where its body begins, on its middle line', 4, build)


@higher
def sea_eyes():
    def build(m, f):
        with m.turned(_sea_turns(f)[0]):
            for i, (c, up, n, w, h, pic) in enumerate(SEA_EYES):
                for e in (1, -1):
                    q = V((e, 1, 1))
                    m.panel(f'eye{i}{e}', V(c) * q + unit(V(n) * q) * .2, V(up) * q, V(n) * q, w, h, (pic, 0, 0, 1, 1) if e < 0 else (pic, 1, 0, 0, 1))
                    m.panel(f'shine{i}{e}', V(c) * q + unit(V(n) * q) * .5, V(up) * q, V(n) * q, w * 2.2, h * 2.6, '@eye_shine')
    return frames('its eyes, white. .unshaded().seeThrough()', 4, build)


def _segment(fin):
    m = Thing('a piece of the Sea Monster\'s body, 1.25 blocks long and 1.9 thick, its front to the front. Scale it down toward the tail; each lies over the next' + (', with a fin' if fin else ''))
    rows = [(-10.4, 14.6), (-5, 15.4), (2, 15.2), (8, 14.0), (12.5, 12.0)]
    n = 12
    grid_ = [[V((-math.sin(TAU * s / n) * r * .92, -math.cos(TAU * s / n) * r, z)) for s in range(n)] for z, r in rows]                 # u 0 = its belly; its top row is its front
    m.skin('skin', grid_, lambda r, c: ('@sea_skin', c / n, r / 4, (c + 1) / n, (r + 1) / 4), lap=1.05, lap_h=1.1)
    if fin:
        for e in (1, -1):
            m.flap(f'fin{e}', rib(4, 4, lambda r, c, e=e: V((e * (.6 - .5 * (1 - r)), 14.0 + 15 * (1 - r), 10 - 20 * ((1 - c) if e < 0 else c) + (1 - r) * 9))), lambda r, c, e=e: ('@sea_fin', 1 - c / 3, r / 3, 1 - (c + 1) / 3, (r + 1) / 3) if e > 0 else ('@sea_fin', c / 3, r / 3, (c + 1) / 3, (r + 1) / 3))
    else:
        for i, z in enumerate((-6, 3)):
            m.fang(f'spine{i}', (0, 14, z), (0, 1, .9), 8.5, 4.4, '@spine', (0, 0, 2.5), 2, thick=.32)
    return m


@higher
def sea_segment():
    return _segment(False)


@higher
def sea_segment_fin():
    return _segment(True)


@higher
def sea_tail():
    def build(m, f):
        side = (f - 1) * 7.0
        bend = lambda z: side * (max(0, z) / 40) ** 1.6
        rows, n = [(-10, 14.6), (0, 13.0), (12, 9.6), (24, 6.0), (36, 3.0), (44, 1.0)], 10
        m.skin('skin', [[V((bend(z) - math.sin(TAU * s / n) * r * .85, -math.cos(TAU * s / n) * r, z)) for s in range(n)] for z, r in rows], lambda r, c: ('@sea_skin', c / n, r % 4 / 4, (c + 1) / n, r % 4 / 4 + .25), lap=1.05, lap_h=1.1)
        for up, tall, long in ((1, 34, 26), (-1, 22, 18)):             # the tail fin of a shark, its upper half the longer one
            for e in (1, -1):
                def at(r, c, e=e, up=up, tall=tall, long=long):
                    k, q = 1 - r, (1 - c if e * up < 0 else c)
                    z = 48 - long * q + k * 20
                    return V((bend(z) + e * .3, up * (2 + tall * k), z))
                m.flap(f'caudal{up}{e}', rib(4, 4, at), lambda r, c, e=e, up=up: ('@sea_fin', 1 - c / 3, r / 3, 1 - (c + 1) / 3, (r + 1) / 3) if e * up > 0 else ('@sea_fin', c / 3, r / 3, (c + 1) / 3, (r + 1) / 3), flip=up < 0)
        for i, z in enumerate((-4, 6, 16)):
            m.fang(f'spine{i}', (bend(z), 12.4 - i * 2.6, z), (0, 1, .9), 7.5 - i, 4.0, '@spine', (0, 0, 2.5), 2, thick=.32)
    return frames('the end of the Sea Monster: a shark\'s tail fin, 3.4 blocks long. It beats: 0 to its right, 1 straight, 2 to its left. .frames(3).smooth()', 3, build)


# ------------------------------------------------------------------ 2: the Angel of Devouring. Round (0, 0, 0): its middle hangs in the air

RIM = 34.0                                                             # its mouth is 4.3 blocks wide


def _on(a, r, z, squash=1.0):
    """A place on a circle that looks to the front; a in turns, 0 = up, running to the left (+X)."""
    return V((math.sin(TAU * a) * r, math.cos(TAU * a) * r * squash, z))


@higher
def angel_maw():
    def build(m, f):
        k = (0, .5, 1)[f]                                              # the teeth lean inward, then stand open
        n = 20
        rows = [(RIM, 0), (RIM * .86, 9), (RIM * .70, 17), (RIM * .52, 25), (RIM * .34, 34), (RIM * .2, 44)]
        m.skin('funnel', [[_on(-s / n, r, z) for s in range(n)] for r, z in rows], '@vortex_in', flip=False, lap=1.08, lap_h=1.08, back='void')
        m.panel('deep', (0, 0, 43), (0, 1, 0), (0, 0, -1), RIM * .46, RIM * .46, '@maw_dark')
        m.panel('end', (0, 0, 44.6), (0, 1, 0), (0, 0, 1), RIM * .4, RIM * .4, 'void')
        for ring, (r, z, many, long, w) in enumerate(((RIM * .99, .5, 23, 13, 4.2), (RIM * .80, 11, 17, 9, 3.4), (RIM * .60, 20.5, 12, 7.5, 3.0), (RIM * .41, 30, 8, 6, 2.6))):
            rnd = np.random.RandomState(80 + ring)
            for i in range(many):
                a = (i + .37 * ring) / many
                q = 1 + (rnd.rand() - .5) * .5
                inward = -unit(_on(a, 1, 0))
                lean = math.radians(18 + 34 * k + (rnd.rand() - .5) * 16)
                way = inward * math.cos(lean) + V((0, 0, -1)) * math.sin(lean)
                m.fang(f't{ring}_{i}', _on(a, r, z), way, long * q, w * (.85 + .3 * rnd.rand()), '@fang_white', inward * long * .22 * q + V((0, 0, 2.0)), 2, spin=math.degrees(-TAU * a) + 90 * 0)
        rnd = np.random.RandomState(88)
        for i in range(26):                                            # the dark licks out over its rim
            a = (i + rnd.rand() * .5) / 26
            out = unit(_on(a, 1, 0))
            swing = unit(np.cross((0, 0, 1), out))
            m.fang(f'lick{i}', _on(a, RIM * .97, 1.5), out + swing * .9 + V((0, 0, .1 + .3 * rnd.rand())), 13 + 10 * rnd.rand(), 7.5, '@shadow_lick', swing * 6 - out * 2, 2, thick=.3)
    return frames('the mouth of the Angel of Devouring: a funnel of darkness 4.3 blocks wide with four rings of white teeth going down into it. 0 its teeth lean in, 2 they stand open. .frames(3).smooth(). Turn it by roll. Pivot 8,0,8 = its middle', 3, build)


@higher
def angel_whirl():
    """Round (0, 0, 0)."""
    m = Thing('the arms of darkness round the mouth of the Angel, a disc 7.5 blocks wide with a hole in it, seen from both sides. .seeThrough(). Turn it by roll')
    for e in (1, -1):
        for i in range(8):                                             # a shallow cone: it reaches back at its rim
            a, b = i / 8, (i + 1) / 8
            for k, (r0, r1, z0, z1) in enumerate(((26, 44, 3, 7), (44, 60, 7, 15))):
                p = [_on(q, r, z) for q, r, z in ((a, r1, z1), (b, r1, z1), (a, r0, z0), (b, r0, z0))]
                uv = [((v[0] / 60 + 1) / 2, (1 - v[1] / 60) / 2) for v in p]
                c, up = sum(p) / 4, (p[0] + p[1] - p[2] - p[3]) / 2
                m.panel(f'arm{e}_{i}_{k}', c, up, np.cross(p[1] - p[0], up) * -e, float(np.linalg.norm(p[1] - p[0])) * 1.0, float(np.linalg.norm(up)), ('@whirl_arm', (i % 4) / 4 if e > 0 else (i % 4 + 1) / 4, 1 - (k + 1) / 2, (i % 4 + 1) / 4 if e > 0 else (i % 4) / 4, 1 - k / 2))
    return m


def _shell(seed, side, reach):
    def make():
        m = Thing('a coat of whirling dark behind the mouth of the Angel, white teeth in spirals on it. .seeThrough(). Turn it by roll')
        n = 20
        rows = [(RIM * 1.03, -1), (RIM * 1.10, 8), (RIM * 1.02, 20), (RIM * .82, 33), (RIM * .56, 46), (RIM * .30, 58), (RIM * .1, 70)]
        rows = [(r * reach, z * reach) for r, z in rows]
        m.skin('coat', [[_on(side * s / n, r, z) for s in range(n)] for r, z in rows], '@vortex', flip=side > 0, lap=1.08, lap_h=1.1)
        rnd = np.random.RandomState(seed)
        for arm in range(4):
            for i in range(9):
                t = (i + .5) / 9
                z = t * 58 * reach
                r = float(np.interp(z, [b for _, b in rows], [a for a, _ in rows]))
                a = arm / 4 + side * t * .55 + rnd.rand() * .02
                out = unit(_on(a, 1, 0))
                m.fang(f'tooth{arm}_{i}', _on(a, r * .97, z), out * .8 + V((0, 0, .9)) + unit(np.cross((0, 0, 1), out)) * -side * .7, (12 - 7 * t) * (.8 + .5 * rnd.rand()), 4.6 - 2 * t, '@fang_white', V((0, 0, 3)), 2)
        return m
    return make


named('angel_shell_a', _shell(3, 1, 1.0), higher)
named('angel_shell_b', _shell(5, -1, .86), higher)


@higher
def angel_tendril():
    def build(m, f):
        a = TAU * f / 4
        pts = []
        for i in range(13):
            t = i / 12
            k = t ** 1.3
            pts.append(V((math.sin(a - t * 4.6) * 11 * k, -58 * t + 5 * math.sin(a * 1 - t * 3 + 1) * k, 26 * t ** 1.6 + math.cos(a - t * 4.0) * 9 * k)))
        rings = snake(pts[::1], lambda t: 5.6 * (1 - t) ** .75 + .35, (0, .2, -1), 7)
        n = 12
        m.skin('arm', rings[1][::-1], lambda r, c: ('@shadow_skin', (c + 1) / 7, (r + 1) / n, c / 7, r / n), lap=1.1, lap_h=1.12, flip=True)
    return frames('a tendril of shadow that hangs down 3.6 blocks and waves. 0 .. 3 one round, 4 = 0. .frames(5).smooth().seeThrough(). Pivot 8,0,8 = its root', 5, build)


def crown_line(f, rows=9):
    a = TAU * f / 4
    out = []
    for i in range(rows):
        t = i / (rows - 1)
        k = smooth_(t)
        out.append(sweep(t, (0, 1.7, .9), (0, 2.6, 1.5), (0, 3.5, 1.2), (0, 3.9, .3), (0, 3.8, -.5)) + V((.28 * math.sin(a - t * 2) * k, .14 * math.cos(a - t * 2) * k, .16 * math.sin(a + 1) * k)))
    return [p * 16 for p in out]


@higher
def angel_neck():
    def build(m, f):
        fat = lambda t: 6.6 - 1.8 * t
        pts, rings, backs = snake(crown_line(f), fat)
        m.skin('neck', rings, lambda r, c: ('@neck_scales', c / 9, r / 8 * .5, (c + 1) / 9, (r + 1) / 8 * .5), lap=1.06, lap_h=1.14)
        for i in range(1, 7):
            down = along(pts, i)
            m.fang(f'spine{i}', pts[i] + backs[i] * (fat(1 - i / 8) * .94 - .8), backs[i] + down * .7, 6.0, 3.0, '@spine', down * 1.2, 2, thick=.32)
    return frames('a short neck of the crown the Angel wears: it stands up from the rim of the mouth. 0 .. 3 one round of its sway, 4 = 0. Its head goes where TailDevourerFxHeads.CROWN says', 5, build)


# ------------------------------------------------------------------ 1: Chaos Gastric Juices: a living shape of liquid

JUICE_ROWS = [(3.0, 60), (7.6, 57), (11.2, 52), (12.8, 46), (12.2, 40), (12.6, 35), (16.0, 30), (18.2, 24), (17.0, 17), (15.0, 11), (17.2, 6), (23.0, 2.6), (30.0, .5)]
JUICE_AT = lambda y: float(np.interp(-y, [-b for _, b in JUICE_ROWS], [a for a, _ in JUICE_ROWS]))


def _wobble(r, y, s, f, seed=0.0):
    a, q = TAU * s, TAU * f / 4
    k = y / 57
    w = 1 + .10 * math.sin(a * 2 + q + y * .11) + .09 * math.sin(a * 3 - q + y * .16 + seed) + .05 * math.sin(a * 5 + 2 * q - y * .1)
    lean = V((4.6 * math.sin(q + k * 2.0) * k, 0, -3.0 * k + 2.4 * math.cos(q + k * 2.6) * k))
    return V((-math.sin(a) * r * w, y + 1.3 * math.sin(q + a) * k, -math.cos(a) * r * w * .92)) + lean


@higher
def juice_body():
    def build(m, f):
        n = 14
        m.skin('body', [[_wobble(r, y, s / n, f) for s in range(n)] for r, y in JUICE_ROWS], '@juice_skin', lap=1.06, lap_h=1.1)
        lid(m, 'top', _wobble(0, 60.3, 0, f), 3.4, ('@juice_skin', .2, 0, .4, .1), segs=8)
        q = TAU * f / 4
        for e, (x, y, long, late) in enumerate(((1, 29, 30, 0), (-1, 27, 34, 1.9), (1, 20, 20, 3.4), (-1, 34, 18, 4.4))):          # arms run out of it, and back into it
            t0 = q + late
            root = _wobble(11, y, -.25 * x, f)
            line = []
            for i in range(8):
                t = i / 7
                line.append(root + V((x * long * (t - .22 * t * t), 9 * math.sin(t * 2.6 + t0 * 1) * t - 15 * t ** 2.4, -11 * math.sin(math.pi * t * .8) + 6 * math.cos(t0 + t * 3) * t)))
            fat = lambda t, late=late: (4.6 - 2.4 * t + 1.5 * math.exp(-((t - .93) / .1) ** 2)) * (1 + .13 * math.sin(t * 9 - t0))
            pts, rings, _ = snake(line, fat, (0, 1, .1), 8)
            m.skin(f'arm{e}', rings, lambda r, c: ('@juice_skin', c / 8, r / 7, (c + 1) / 8, (r + 1) / 7), lap=1.08, lap_h=1.14)
            lid(m, f'hand{e}', pts[0], fat(1) * .95, ('@juice_skin', .3, .3, .5, .5), pts[0] - pts[1], 8)
        for i in range(8):                                             # drops hang from the arms and the chin
            t = (f / 4 + i * .37) % 1
            a = i / 8 + .06
            top = _wobble(15.0, 25 - (i % 3) * 3, a, f)
            m.fang(f'drip{i}', top, (0, -1, 0), 5.0 + 4.0 * math.sin(math.pi * t), 3.4, '@juice_drip', (0, 0, 0), 1)
    return frames('Chaos Gastric Juices: a shape of liquid 3.6 blocks tall in every colour at once, that leans and reaches. 0 .. 3 one round, 4 = 0. .frames(5).smooth().seeThrough().unshaded()', 5, build)


JUICE_MOUTHS = ((0, 46, 8.0, 6.6, 1.0), (.02, 22, 9.6, 6.8, .85), (.36, 19, 6.0, 4.4, .6), (.68, 26, 6.4, 4.6, .6), (.5, 42, 5.6, 4.8, .6))       # turns, y, half width, half height, how large its teeth


@higher
def juice_mouths():
    def build(m, f):
        for i, (a, y, w, h, k) in enumerate(JUICE_MOUTHS):
            r = JUICE_AT(y)
            c, d = _wobble(r, y, a, f), _wobble(r - 4, y, a, f)
            out = unit((c - d) * (1, 0, 1))
            c = c + out * 1.35
            side = unit(np.cross((0, 1, 0), out))
            open_ = h * (.62 + .38 * math.sin(TAU * f / 4 + i * 1.7))
            m.panel(f'hole{i}', c, (0, 1, 0), out, w * 2.05, open_ * 2.05 + 1.2, '@juice_hole')
            many = 11 if k > .7 else 7
            for up in (1, -1):
                for j in range(many):
                    x = (j + .5) / many * 2 - 1
                    root = c + side * x * w + V((0, up * open_ * math.sqrt(max(0, 1 - x * x)) * 1.0, 0)) + out * .4
                    m.fang(f'tooth{i}_{up}_{j}', root + V((0, up * .5, 0)), V((0, -up, 0)) - side * x * .5 + out * .22, (4.6 if j % 2 else 3.2) * k * (1.15 - .4 * abs(x)), 1.9 * k, '@juice_tooth', (0, 0, 0), 1)
    return frames('the mouths that open in the liquid: one in its face, one in its belly, more all round. Same frames as juice_body. .seeThrough()', 5, build)


@higher
def juice_pool():
    m = Thing('the pool it stands in, 5 blocks wide. .unshaded().seeThrough()')
    m.panel('pool', (0, .4, 0), (0, 0, -1), (0, 1, 0), 80, 80, '@juice_pool')
    return m


# ------------------------------------------------------------------ 0: Tail Devourer: a great ring round a face that is all mouth

RING = 76.0                                                            # from its middle to the middle of its body: 11 blocks from side to side
RING_FROM = .052                                                       # the head bites here, in turns; the tail ends inside its mouth


def _ring_line(rows=72):
    """From the neck round to the tip of the tail. The head looks along +turn at the front."""
    out = []
    for i in range(rows):
        t = i / (rows - 1)
        a = TAU * (-RING_FROM * 1.0 - t * (1 - RING_FROM * .42))
        r = RING + 2.0 * math.sin(a * 5) * smooth_(min(1, t * 6)) * smooth_(min(1, (1 - t) * 6))
        out.append(V((r * math.sin(a), 3.0 * math.sin(a * 3 + .6), -r * math.cos(a))))
    return out


def RING_FAT(t):
    return 12.6 * (1 - t ** 2.6) ** .8 * (.86 + .14 * min(1, t * 12)) + 1.6


def _ring_body():
    return snake(_ring_line()[::-1], lambda t: RING_FAT(1 - t), (0, 1, 0), 10)


@higher
def ring_body():
    m = Thing('the great ring without its head: a dragon\'s body 11 blocks across, lying round the middle; it goes the way .spin(-) turns it. Its real size. Pivot 8,0,8 = the middle')
    pts, rings, backs = _ring_body()
    n = len(rings)
    out_ = [unit(p * (1, 0, 1)) for p in pts]
    m.skin('body', rings, lambda r, c: ('@ring_scales', c / 10, r % 12 / 12, (c + 1) / 10, r % 12 / 12 + 1 / 12), lap=1.05, lap_h=1.12)
    for i in range(1, n - 4):                                          # flames along its back, fins at its outer side
        t, down = i / (n - 1), along(pts, i)
        fat = RING_FAT(t)
        m.fang(f'mane{i}', pts[i] + backs[i] * fat * .85, backs[i] + down * 1.0, (15 if i % 2 else 10) * (1 - .5 * t), 7.5 * (1 - .4 * t), '@mane', backs[i] * 3, 2, thick=.3)
        if i % 3 == 1:
            m.fang(f'spike{i}', pts[i] + out_[i] * fat * .85 - backs[i] * fat * .1, out_[i] + down * .8, 11 * (1 - .5 * t), 5.4 * (1 - .4 * t), '@spine', down * 3, 2, thick=.4)
    for i in range(5):
        m.fang(f'tuft{i}', pts[-3], unit(pts[-1] - pts[-3]) + V((.3 * math.sin(i * 1.26), .3 * math.cos(i * 1.26), 0)), 16, 6, '@mane', (0, 0, 0), 2, thick=.3)
    return m


@higher
def ring_glow():
    m = Thing('the thunder lines on the back of the great ring, as light. White. .unshaded().seeThrough()')
    pts, rings, backs = _ring_body()
    n = len(rings)
    lift = [[p + backs[i] * .35 for p in ring] for i, ring in enumerate(rings)]
    m.flap('lines', [row[3:8] for row in lift], lambda r, c: ('@ring_light', (c + 3) / 10, r % 12 / 12, (c + 4) / 10, r % 12 / 12 + 1 / 12), lap=1.0)
    return m


def _ring_mouth(f):
    a = TAU * -RING_FROM
    at = V((RING * math.sin(a), 0, -RING * math.cos(a)))
    # the head looks along the ring, on round the front to the left (+X)
    return place(at, y=-90 - math.degrees(a) + 8, size=1.02)


@higher
def ring_head():
    def build(m, f):
        k = (12, 25, 48)[f]
        with m.turned(_ring_mouth(f)):
            _dragon(m, *(place(about=(0, 0, 1.0), x=k * q) for q in (.4, -.6)), f)
    return frames('the head of the great ring, its own tail in its mouth. 0 it bites, 1 it holds, 2 it lets go. .frames(3).smooth(). Same pivot as ring_body', 3, build)


@higher
def ring_eyes():
    from beasts import DRAGON_EYES

    def build(m, f):
        k = (12, 25, 48)[f]
        with m.turned(_ring_mouth(f)), m.turned(place(about=(0, 0, 1.0), x=k * .4)):
            for i, (c, up, n, w, h, pic) in enumerate(DRAGON_EYES):
                for e in (1, -1):
                    q = V((e, 1, 1))
                    m.panel(f'eye{i}{e}', V(c) * q + unit(V(n) * q) * .15, V(up) * q, V(n) * q, w, h, (pic, 0, 0, 1, 1) if e < 0 else (pic, 1, 0, 0, 1))
                    m.panel(f'shine{i}{e}', V(c) * q + unit(V(n) * q) * .4, V(up) * q, V(n) * q, w * 2.4, h * 3, '@eye_shine')
    return frames('the eyes of the great ring, white', 3, build)


FACE = 17.0


@higher
def ring_face():
    """Round (0, 0, 0)."""
    def build(m, f):
        k = (.16, .42, .74, 1.0)[f]
        n = 24
        wide, tall = lambda q: FACE * (.90 + .05 * q), lambda q: FACE * (.90 * q)
        # the back of the head, from its rim at the front to its pole behind
        rows = []
        for i in range(8):
            a = math.pi * (.30 + .66 * i / 7)
            rows.append((math.sin(a) * FACE * 1.0, -math.cos(a) * FACE * 1.06))
        stretch = 1 + .16 * k
        m.skin('skull', [[V((math.sin(TAU * s / n) * r, math.cos(TAU * s / n) * r * stretch * 1.08, z)) for s in range(n)] for r, z in rows], lambda r, c: ('@bald', c / n, 1 - (r + 1) / 7 * 1.0, (c + 1) / n, 1 - r / 7), flip=False, lap=1.06, lap_h=1.1)
        lid(m, 'crown', (0, 0, rows[-1][1] + .4), rows[-1][0] * 1.15, ('@bald', .3, .02, .5, .1), (0, 0, 1), 12)
        rim_r, rim_z = rows[0]
        mouth = lambda s, q, z: V((math.sin(TAU * s / n) * FACE * .74 * q * (1.10 - .10 * k), math.cos(TAU * s / n) * FACE * .74 * q * (k * 1.0) * stretch * 1.1, z))
        rim = [V((math.sin(TAU * s / n) * rim_r, math.cos(TAU * s / n) * rim_r * stretch * 1.08, rim_z)) for s in range(n)]
        front = -FACE * .92
        blend_ = lambda s, t, z: rim[s] * (1 - t) + mouth(s, 1.05, front) * t + V((0, 0, z))
        cheek = [[blend_(s, 0, 0) for s in range(n)], [blend_(s, .4, -2.2) for s in range(n)], [blend_(s, .78, -2.6) for s in range(n)], [mouth(s, 1.06, front - 1.0) for s in range(n)]]
        m.skin('cheeks', cheek, lambda r, c: ('@bald', c / n, .86 - r * .1, (c + 1) / n, .96 - r * .1), flip=True, lap=1.08, lap_h=1.14)
        lip_ = [[mouth(s, 1.08, front - .6) for s in range(n)], [mouth(s, 1.0, front - 2.8) for s in range(n)], [mouth(s, .91, front - 1.6) for s in range(n)], [mouth(s, .86, front + 2) for s in range(n)], [mouth(s, .82, front + 12) for s in range(n)]]
        m.skin('lips', lip_, lambda r, c: ('@lips', c * 4 % n / n, min(r, 2) / 3, (c * 4 % n + 1) / n, (min(r, 2) + 1) / 3) if r < 3 else ('@maw_dark', .4, .4, .6, .6), flip=True, lap=1.08, lap_h=1.14)
        m.panel('dark', (0, 0, front + 13), (0, 1, 0), (0, 0, -1), FACE * 1.62, FACE * 1.72 * max(.2, k), '@maw_dark')
        for ring, (q, z, many, long, w, pic) in enumerate(((.90, .6, 28, 4.4, 3.0, '@incisor'), (.80, 4.2, 20, 5.8, 2.6, '@fang'), (.68, 7.6, 15, 5.0, 2.3, '@fang_old'), (.52, 10.6, 11, 3.8, 2.0, '@fang'))):
            rnd = np.random.RandomState(90 + ring)
            for i in range(many):
                s = (i + .5 * (ring % 2)) / many * n
                p = mouth(s, q, front + z)
                inward = unit(V((0, 0, 0)) - p * (1, 1, 0) * (1, 1 / max(.3, k), 0))
                long_ = long * (.8 + .4 * rnd.rand()) * (.5 + .5 * k + .0)
                m.fang(f't{ring}_{i}', p, inward + V((0, 0, -.34 if ring else -.12)), long_, w, pic, inward * (long_ * .12 if ring else 0), 1 if ring == 0 else 2, thick=.5 if ring == 0 else 1, spin=math.degrees(math.atan2(-inward[0], inward[1])))
    return frames('a face that is all mouth, 2.2 blocks wide: a bald head whose whole front is lips and rings of teeth. 0 nearly shut .. 3 wide. .frames(4).smooth(). Pivot 8,0,8 = its middle', 4, build)


@higher
def ring_horns():
    m = Thing('the horns and brows of the old bronze mask, for the face that is all mouth. Pivot 8,0,8 = the middle of that face')
    for e in (-1, 1):
        horn = [(e * a, b, c) for a, b, c in ((6, 15.4, -6), (9, 21, -4), (15, 26, -1), (23, 27.4, 2), (30, 24, 4), (32.4, 17.6, 4.4), (29, 13, 4), (24.4, 13.6, 3), (23.4, 17.4, 2.6), (26.4, 19.4, 3), (28.4, 17.6, 3.2))]
        m.tube(f'horn{e}', horn, lambda t: .9 + 3.7 * (1 - t) ** .8 * (.6 + .8 * math.sin(math.pi * min(1, t * 1.5 + .25)) ** 2), '@bronze_tube', 8, squash=.85)
        brow = [(e * a, b, c) for a, b, c in ((1.2, 17.4, -9.4), (5, 19.4, -9.8), (10, 18.6, -8.0), (15, 14.8, -4.6), (19.4, 9.6, -1.4), (23.6, 8.8, .8), (25.4, 11.4, 1.6))]
        m.tube(f'brow{e}', brow, lambda t: .7 + 2.0 * math.sin(math.pi * min(1, t * 1.05 + .1)) ** .8, '@bronze_tube', 7, squash=.9)
        ear = [(e * a, b, c) for a, b, c in ((16.4, 2, 1), (21.4, 4, 3), (25.4, 1.4, 4.6), (23.4, -3.4, 4.4), (19.8, -2.2, 3.4))]
        m.tube(f'ear{e}', ear, lambda t: 2.3 - 1.4 * t, '@bronze_tube', 6, squash=.7)
        jaw = [(e * a, b, c) for a, b, c in ((15.4, -8.4, -2), (19, -12.4, 0), (23.4, -13.6, 2), (26.0, -9.6, 3), (23.0, -7.4, 3))]
        m.tube(f'hook{e}', jaw, lambda t: 2.1 - 1.2 * t, '@bronze_tube', 6, squash=.8)
        m.fang(f'leaf{e}', (e * 3.4, 18.4, -8), (e * .5, 1, .1), 11, 5.4, '@bronze_leaf', (e * 1, -1.2, 0), 2, thick=.55)
    m.fang('crest', (0, 18.6, -8.6), (0, 1, .1), 15, 7, '@bronze_leaf', parts=2, thick=.55)
    return m


@higher
def ring_shroud():
    def build(m, f):
        a, n = TAU * f / 4, 18
        rows = [(6.5, 0, 2), (10.5, -6, 2.5), (15.5, -11, 2.5), (17.0, -20, 2), (17.6, -31, 1.4), (19.6, -42, .6), (22.4, -53, 0)]
        rings = []
        for i, (r, y, z) in enumerate(rows):
            k = i / 6
            rings.append([V((-math.sin(TAU * s / n) * r, y, -math.cos(TAU * s / n) * r * .8 + z)) * 1.0 + V((-math.sin(TAU * s / n), 0, -math.cos(TAU * s / n))) * 2.6 * k * math.sin(a + s / n * TAU * 3 - k * 2) + V((2.4 * math.sin(a - k * 2) * k, 0, 2.0 * math.cos(a - k * 2) * k)) for s in range(n)])
        m.skin('cloth', rings, '@shroud', lap=1.05, lap_h=1.1, back='void')
    return frames('the darkness that hangs from the face down to the ground, 3.3 blocks: ragged cloth with thunder lines at its collar. 0 .. 3 one round, 4 = 0. .frames(5).smooth(). Pivot 8,0,8 = where its neck is', 5, build)


def java_tips():
    """CROWN of TailDevourerFxHeads: (up, forward, right, yaw, pitch) in blocks and degrees."""
    out = []
    for f in range(5):
        line = crown_line(f)
        way = unit(line[-1] - line[-2] * .5 - line[-3] * .5)
        x, y, z = line[-1] / 16
        out.append('{' + ', '.join(f'{v:g}f' for v in (round(x, 3) + 0.0, round(y, 3), round(-z, 3), round(math.degrees(math.atan2(way[0], -way[2])), 1), round(-math.degrees(math.asin(way[1])), 1))) + '}')
    return ', '.join(out)


if __name__ == '__main__':
    print(java_tips())
