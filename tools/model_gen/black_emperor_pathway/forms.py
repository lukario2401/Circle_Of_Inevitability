"""Shelf 'forms': the Mythical Forms. All stand with their feet at the pivot and look to -Z.

    form_earl     3 blocks   Sequence 4. Four arms, black curly fur up to the shoulders. It has no head: the player's own goes on its neck (NECK)
                             frames 0 stands, 1 breathes, 2 left foot forward, 3 right foot forward, 4 strikes, 5 holds somebody
    form_mage     5 blocks   Sequence 3. Six arms, a muzzle, the shadow of a crown over the head. The same six frames
    form_duke     9 blocks   Sequence 2, the whole baboon, without its arms: frames 0 stands, 1 breathes, 2 left foot forward, 3 right foot forward
    duke_arm_1 .. duke_arm_9 its nine arms, each where it belongs (the same place, turn and scale as form_duke), 1 to 8 in pairs from the top
                             (odd: its left), 9 from the middle of the back. Frames: 0 hangs, 1 raised to strike, 2 strikes, 3 guards, 4 grips, 5 limp
    duke_tail, duke_crown, robe_prince, robe_emperor, emperor_crown   lie over it in the same way
    shadow_of_order  Sequence 0, the other choice: a crowned shadow on a throne (the 'throne' model, same place). Each frame is what one of them saw

For Sequence 1 (12 blocks) and 0 (20 blocks) play the same models larger: scale 12/9 and 20/9. The sets at the end say which go together and how large.
Which arm does what in a stance: STANCES.
"""
import math

import numpy as np

import emblems  # noqa: F401
from kit import TAU, V, Thing, add, ball, ease, frames, lathe, lerp, lid, place, polar, shelf, states, together, unit

forms = shelf('forms')
NECK = 35.5                                                              # form_earl: where the neck ends, in model units; the head there is 1.67 times a player's


# ------------------------------------------------------------------ the parts of an ape

def rings(m, name, rows, look, segs=12):
    """A body of rings, the top one first: rows of (centre, half width, half depth, how far it leans to the front in degrees)."""
    grid = []
    for c, rx, rz, lean in rows:
        a = math.radians(lean)
        row = []
        for s in range(segs):
            t = s / segs * TAU
            x, z = -math.sin(t) * rx, -math.cos(t) * rz
            row.append(V(c, float) + V((x, z * math.sin(a), z * math.cos(a))))
        grid.append(row)
    m.skin(name, grid, look, lap=1.06, lap_h=1.05)
    return grid


def locks(m, name, places, size, seed, pics=('@curls_long', '@curls', '@curls_tip'), lay=.35):
    """Locks of curly hair. places: [(where, away from the body)]. lay: how far they stand off."""
    rnd = np.random.RandomState(seed)
    for i, (at, out) in enumerate(places):
        out = unit(out)
        down = V((0, -1, 0)) + out * (.25 + lay * rnd.rand())
        down = unit(down + V(((rnd.rand() - .5) * .35, 0, (rnd.rand() - .5) * .2)))
        s = size * (.8 + .45 * rnd.rand())
        pic = pics[i % len(pics)]
        h = s * (1.7 if pic == '@curls_long' else 1.15)
        n = unit(out - down * (out @ down))
        m.panel(f'{name}{i}', V(at, float) + out * .5 + down * h * .42, -down, n, s, h, pic, pic)


def leg(m, name, s, hip, ankle, k=1.0, look='fur', foot='skin_dark'):
    """A leg from hip to ankle, its knee to the front and out, on a foot like a hand."""
    hip, ankle = V(hip, float), V(ankle, float)
    knee = lerp(hip, ankle, .5) + V((s * 5, 2, -9)) * k
    m.limb(name + 't', [hip, lerp(hip, knee, .55) + V((s * 1.5, 0, -1)) * k, knee], 10.5 * k, 7.0 * k, look, 9, n=3)
    m.limb(name + 's', [knee, lerp(knee, ankle, .4) + V((0, 0, 1.6)) * k, ankle], 7.0 * k, 4.2 * k, look, 8, n=3)
    ball(m, name + 'k', tuple(knee), 6.6 * k, look, 7, 4)
    y = ankle[1]
    m.slab(name + 'f0', ankle + V((s * .6, -2.4 * 1, -9)) * (1, 1, k) + V((0, -(y - 2.4 * k) + 2.4, 0)) * 0, ankle + V((0, 0, 3 * k)), 8.4 * k, 4.4 * k, (0, 1, 0), foot)
    for i in range(4):
        x = (i - 1.5) * 2.6 * k
        a = ankle + V((x + s * .6 * k, -(y - 2.0 * k), -8 * k))
        m.limb(f'{name}g{i}', [a, a + V((x * .16, .8 * k, -3 * k)), a + V((x * .3, -.6 * k, -6 * k))], 1.5 * k, 1.1 * k, foot, 5, n=2)
        m.fang(f'{name}n{i}', tuple(a + V((x * .3, -.4 * k, -6 * k))), (0, -.25, -1), 2.6 * k, 1.6 * k, 'nail', parts=1)
    a = ankle + V((-s * 4.0 * k, -(y - 2.0 * k), -3 * k))
    m.limb(name + 'gt', [a, a + V((-s * 2.4 * k, 0, -3.6 * k))], 1.6 * k, 1.2 * k, foot, 5, n=1)


def arm(m, name, shoulder, elbow, wrist, way, palm, curl, r=6.4, hand=17.0, right=1, look='fur', spread=.9, skin='skin_dark', seed=0, wrap=True):
    """A long furry arm with a strong hand. The same pieces in every pose."""
    shoulder, elbow, wrist = (V(p, float) for p in (shoulder, elbow, wrist))
    ball(m, name + 's', tuple(shoulder), r * 1.12, look, 7, 4)
    m.limb(name + 'u', [shoulder, lerp(shoulder, elbow, .45) + unit(np.cross(elbow - shoulder, (0, 0, 1)) + (0, 0, -.01)) * r * .12, elbow], r, r * .78, look, 8, n=3)
    m.limb(name + 'f', [elbow, lerp(elbow, wrist, .35), wrist], r * .8, r * .5, look, 8, n=3)
    ball(m, name + 'e', tuple(elbow), r * .8, look, 6, 3)
    d = unit(wrist - elbow)
    side = unit(np.cross(d, (0, 1, .1)) if abs(d[1]) < .95 else np.cross(d, (0, 0, 1)))
    up = np.cross(side, d)
    spots = []                                                           # locks along it
    for i in range(6):
        a = i / 6 * TAU
        o = side * math.cos(a) + up * math.sin(a)
        spots.append((lerp(elbow, wrist, .12 + .12 * (i % 3)) + o * r * .6, o - d * .2))
    locks(m, name + 'l', spots, r * .95, seed, ('@curls', '@curls_long'))
    if wrap:
        m.limb(name + 'b', [wrist - d * r * .75, wrist - d * r * .2], r * .66, r * .62, 'gold', 8, n=1)
        m.limb(name + 'c', [wrist - d * r * .62, wrist - d * r * .34], r * .72, r * .7, 'black_iron', 8, n=1)
    m.fist(name + 'h', wrist, way, palm, hand, skin, curl, spread, right, 'nail')


def ape_head(m, c, k=1.0, muzzle=1.0, ridges=True, jaw=.0, mane=True, whiskers=10):
    """A baboon's head round c (the middle of its skull), k: its size, muzzle: how long, jaw: how far open."""
    with m.turned(place(tuple(c), size=k)):
        ball(m, 'skull', (0, 1.5, 1), 9.6, 'fur', 10, 5, tall=1.02)
        L = 15 * muzzle
        # the muzzle: a long box with rounded edges, bare
        rows = [((0, -1.4, -5), 6.6, 6.2, 90), ((0, -2.8, -9), 5.8, 5.4, 90), ((0, -4.4, -9 - L * .5), 4.8, 4.3, 90), ((0, -5.6, -9 - L), 4.7, 3.7, 90)]
        grid = []
        for (x, y, z), rx, ry, _ in rows:
            grid.append([V((x - math.sin(a) * rx, y + math.cos(a) * ry, z)) for a in (s / 10 * TAU for s in range(10))])
        m.skin('muz', grid[::-1], 'skin_face', lap=1.06, lap_h=1.06)
        end = V((0, -5.6, -9 - L))
        for i in range(3):                                               # its end, a broad nose
            y0, y1 = -3.6 + i * 2.4, -1.2 + i * 2.4
            m.brick(f'end{i}', (-4.4 + abs(i - 1) * .7, end[1] + y0, end[2] - .7), (4.4 - abs(i - 1) * .7, end[1] + y1, end[2] + .5), 'skin_face')
        m.brick('nose', (-3.5, end[1] + 1.2, end[2] - 1.6), (3.5, end[1] + 4.3, end[2] + .8), 'skin_ridge')
        m.slab('bridge', end + (0, 4.0, .4), (0, 2.6, -8.8), 3.0, 1.6, (0, 1, 0), 'skin_ridge')              # red from the front too
        for s in (-1, 1):
            m.brick(f'nst{s}', (s * 1.7 - .8, end[1] + 2.0, end[2] - 1.75), (s * 1.7 + .8, end[1] + 3.3, end[2] - 1.4), 'mouth')
            if ridges:                                                   # the bare ridges beside its nose
                for j in range(3):
                    a, b = V((s * (1.7 + j * 1.5), 1.8 - j * 1.5, -8.8)), V((s * (1.8 + j * 1.3), -1.0 - j * 1.1, -8 - L * .93))
                    m.slab(f'rg{s}{j}', b, a, 1.25, 1.5, (s * (.3 + j * .4), 1 - j * .25, 0), 'skin_ridge')
        with m.turned(place((0, -6, -5), x=jaw)):                        # the lower jaw
            for i in range(3):
                z0, z1 = -L * .34 * i - 1, -L * .34 * (i + 1) - 1
                w = 4.4 - i * .35
                m.brick(f'jaw{i}', (-w, -3.4 + i * .3, z1), (w, -.9, z0), 'skin_face')
            m.brick('gum', (-3.4, -1.1, -L - .6), (3.4, -.6, -1), 'mouth')
            for s in (-1, 1):
                m.fang(f'fl{s}', (s * 2.7, -.9, -L + .6), (s * .08, 1, -.05), 3.2, 1.3, 'fang', parts=2)
        for s in (-1, 1):
            m.fang(f'fu{s}', (s * 3.5, -6.6, -7 - L), (s * .06, -1, .05), 5.4, 1.7, 'fang', parts=2)
            for i in range(3):
                m.fang(f'ft{s}{i}', (s * 3.9, -6.8, -3.4 - L * (.35 + .22 * i)), (0, -1, 0), 1.8, 1.3, 'fang', parts=1)
        # the brow and the eyes under it
        m.limb('brow', [(8.2, 3.2, -4.4), (4.6, 5.4, -8.4), (0, 4.0, -9.4), (-4.6, 5.4, -8.4), (-8.2, 3.2, -4.4)], 2.1, 2.1, 'skin_dark', 7, n=8)
        for s in (-1, 1):
            m.panel(f'soc{s}', (s * 4.9, 2.7, -8.1), (0, 1, .25), (s * .35, 0, -1), 6.2, 4.8, 'mouth')
            m.panel(f'eye{s}', (s * 4.9, 2.6, -8.9), (0, 1, .25), (s * .35, 0, -1), 5.8, 4.0, '@eye_red', None)
            with m.turned(place((s * 9.6, 2.6, 1.6), y=s * -24, z=s * 12)):
                m.brick(f'ear{s}', (-1.0, -2.8, -1.8), (1.0, 3.0, 2.0), 'skin_dark')
                m.brick(f'eari{s}', (-1.1, -1.8, -1.95), (1.1, 1.8, -1.6), 'skin_ridge')
        spots = []
        for s in (-1, 1):                                                # its whiskers stand off to the sides
            for i in range(whiskers // 2):
                y = 6.5 - i * 3.2
                spots.append(((s * (8.2 - .1 * i), y, -2.2 + .8 * i), (s, .15, -.35)))
        locks(m, 'wh', spots, 6.4, 5, ('@curls_tip', '@curls_long'), .8)
        spots = [((math.sin(a) * 8.6, 5.4 + 3.4 * math.cos(a * .5), 1 + 7.4 * math.cos(a + math.pi)), (math.sin(a), .5, -math.cos(a))) for a in np.linspace(math.radians(70), math.radians(290), 9)]
        locks(m, 'cap', [(p, o) for p, o in spots], 6.6, 7, lay=.2)


def mane_rows(centre, radii, n, turn_=0.0, front=1.0):
    """Places for locks in rings round a body. radii: [(y, half width, half depth, z)]."""
    out = []
    for q, (y, rx, rz, z) in enumerate(radii):
        for i in range(n):
            a = (i + .5 * (q % 2)) / n * TAU + turn_
            d = V((math.sin(a), 0, -math.cos(a)))
            out.append((V((centre + d[0] * rx, y, z + d[2] * rz)), d + (0, .15, 0)))
    return out


# ------------------------------------------------------------------ Sequence 4: the Earl

POSES = ('stands', 'breathes', 'left foot', 'right foot', 'strikes', 'holds')


@forms
def form_earl():
    """The Mythical Form of an Earl of the Fallen: 3 blocks tall, four arms, black curly fur up to the shoulders. The face is still the player's own, so it has no head. Frames 0 stands, 1 breathes, 2 3 steps, 4 strikes, 5 holds."""
    def build(m, f):
        breath = .5 if f == 1 else 0
        step = (0, 0, 4.2, -4.2, 3.4, 0)[f]
        lean = (0, 0, 2, 2, 7, 4)[f]
        for s in (-1, 1):
            z = -s * step
            hip, foot = V((s * 3.4, 17.4, 0)), V((s * 4.0, 2.4 + (.8 if z > 2 and f < 4 else 0), z))
            knee = lerp(hip, foot, .5) + V((s * .8, .4, -2.2))
            m.limb(f'lt{s}', [hip, knee], 3.5, 2.7, 'robe', 8, n=2)
            m.limb(f'ls{s}', [knee, foot + (0, 2, 0)], 2.7, 2.0, 'robe', 8, n=2)
            m.limb(f'lr{s}', [foot + (0, 3.4, 0), foot + (0, 2.0, 0)], 2.9, 2.8, 'gold', 8, n=1)
            m.limb(f'lk{s}', [foot + (0, 2.8, .2), foot + (0, -1.2, .2)], 1.8, 1.7, 'skin_dark', 8, n=1)
            m.slab(f'lf{s}', foot + (s * .3, -1.3, -4.4), foot + (0, -1.0, 2.2), 3.9, 2.2, (0, 1, 0), 'skin_dark')
            for i in range(3):
                m.fang(f'ln{s}{i}', tuple(foot + (s * .3 + (i - 1) * 1.2, -1.5, -4.2)), (0, -.2, -1), 1.5, 1.0, 'nail', parts=1)
        with m.turned(place((0, 0, 0), x=-lean, about=(0, 17, 0))):
            b = breath
            rings(m, 'body', [((0, NECK - 1.6, .4), 2.6, 2.5, 0), ((0, 33.0, .5), 6.4, 4.2, 0), ((0, 29.6 + b * .4, .1), 8.4 + b * .3, 5.2 + b, 0), ((0, 25, -.2), 7.6 + b * .3, 5.0 + b, 0), ((0, 20.4, .2), 5.8, 4.1, 0), ((0, 16.6, .2), 6.2, 4.2, 0)], 'fur', 12)
            lathe(m, 'neck', [(2.4, NECK), (2.7, NECK - 2.4)], 'skin_face', 8, cz=.4)
            lid(m, 'neckl', (0, NECK, .4), 2.4, 'skin_face', segs=8)
            lathe(m, 'belt', [(6.4, 19.2), (6.5, 17.2)], 'leather', 12, squash=.72)
            m.brick('buckle', (-2, 17, -5.3), (2, 19.4, -4.3), 'gold')
            m.badge('bc', '@gold_crown', (0, 18.2, -5.5), 2.6, .4)
            for i in range(9):                                           # what is left of a black coat
                a = (i + .5) / 9
                p = polar(a, 1, 0) * (6.5, 0, 4.8)
                long = 7.6 + (i * 5) % 4 * 1.4
                m.slab(f'co{i}', p * 1.5 + (0, 17.8 - long, .6 * step * (.3 if i % 2 else -.3)), p + (0, 18, 0), 3.8, .4, p, 'robe')
            def skin(x, y):                                              # where the front of his chest is
                w, d = np.interp(y, (16.6, 20.4, 25, 29.6, 33), (6.2, 5.8, 7.6, 8.4, 6.6)), np.interp(y, (16.6, 20.4, 25, 29.6, 33), (4.2, 4.1, 5.0 + b, 5.2 + b, 4.3))
                return V((x, y, .1 - d * math.sqrt(max(.05, 1 - (x / (w + .3)) ** 2)) - .55))
            strap = [skin(-5.2 + 10.4 * i / 7, 19.4 + 13 * i / 7) for i in range(8)]
            for i in range(7):                                           # a sash over it
                n = unit(((strap[i] + strap[i + 1])[0] * .1, 0, -1))
                m.slab(f'sash{i}', strap[i], strap[i + 1], 2.0, .8, n, 'black_iron', ext=.25)
                m.slab(f'sasi{i}', strap[i] + n * .2, strap[i + 1] + n * .2, 1.0, .8, n, 'gold', ext=.25)
            spots = mane_rows(0, [(34.2, 5.6, 3.8, .4), (31.4, 8.6, 5.0, .2)], 13)
            locks(m, 'ma', [q for q in spots if q[1][2] > -.8 or q[0][1] > 33], 3.9, 3, ('@curls', '@curls_long', '@curls_tip'), .3)
            for s in (-1, 1):
                for t in range(2):
                    sh = V((s * (8.6 - t * .3), 31 - t * 4.6, .4 + t * 1.8))
                    if f == 4:
                        a, w, way, palm, c = ((s * 6, -1, -6.4), (-s * 4, -1, -7.6), (-s * .3, 0, -1), (0, -1, 0), 1.0) if t == 0 else ((s * 7.4, -2, 1), (s * 1, 3, -7), (0, .4, -1), (0, -1, 0), 1.0)
                    elif f == 5:
                        a, w, way, palm, c = ((s * 6.8, 4.4, -1), (s * .8, 8.2, -2.4), (0, 1, -.2), (0, 0, -1), 1.0) if t == 0 else ((s * 5.4, -4, -4), (-s * 1.6, 1.2, -8), (-s * .3, .2, -1), (-s, .1, 0), .55)
                    else:
                        sw = s * step * (.5 if t == 0 else -.4)
                        a, w, way, palm, c = ((s * 3.6, -7.6, .6 + sw * .5), (s * .6, -7.6, -3 + sw * .6), (0, -1, -.3), (-s, 0, 0), .35) if t == 0 else ((s * 6.6, -5.4, 1.6), (s * .6, -4.6, -6), (-s * .1, -.5, -1), (-s, 0, 0), .4)
                    el = sh + V(a) * (1 if t == 0 else .92)
                    arm(m, f'a{s}{t}', sh, el, el + V(w) * (1 if t == 0 else .92), way, palm, c, 2.5 - .25 * t, 5.7, s, seed=4 + t, wrap=True)
    return frames('the Mythical Form of an Earl of the Fallen', 6, build)


# ------------------------------------------------------------------ Sequence 3: the Frenzied Mage

def _pose(kind, s, t, big=1.0):
    """Upper arm, forearm, way of the hand, palm, curl for the arm of side s, tier t (0 the top one). Lengths in units of one."""
    if kind == 'raise':
        a = math.radians((62, 34, 6, -22)[t])
        b = a + math.radians((26, 34, 42, 46)[t])
        return (s * math.cos(a), math.sin(a), .12), (s * math.cos(b), math.sin(b), -.32), (s * math.cos(b) * .6, math.sin(b), -.5), (0, .2, -1), 1.0
    if kind == 'strike':
        return (s * (.62 + .1 * t), .1 - .28 * t, -.72), (-s * (.32 - .04 * t), .06 - .06 * t, -1), (-s * .2, -.04, -1), (0, -1, 0), 1.0
    if kind == 'guard':
        return (s * .95, .34 - .34 * t, -.5), (-s * (.1 - .16 * t), 1 - .12 * t, -.5), (0, 1, -.12), (0, 0, -1), .03
    if kind == 'grip':
        return (s * .85, -.2 - .22 * t, -.62), (-s * (.12 + .03 * t), .1 + .02 * t, -1), (-s * .25, .05, -1), (-s, .25, .1), .5
    if kind == 'limp':
        return (s * .42, -1, .2), (s * .06, -1, .02), (0, -1, .05), (-s, 0, .1), .16
    a = math.radians((-32, -44, -56, -68)[t])                            # hangs, a little apart
    return (s * math.cos(a), math.sin(a), .06 + .1 * t), (s * .1 * (1 - t), -1, -.42), (0, -1, -.2), (-s, 0, .1), .32


@forms
def form_mage():
    """The Mythical Form of a Frenzied Mage: 5 blocks tall, six arms, the muzzle of a baboon, and over the head the shadow of a crown. Frames 0 stands, 1 breathes, 2 3 steps, 4 strikes, 5 holds two in the lower hands and strikes with the others."""
    def build(m, f):
        b = 1.0 if f == 1 else 0
        step = (0, 0, 9, -9, 5, 0)[f]
        for s in (-1, 1):
            z = -s * step
            leg(m, f'l{s}', s, (s * 6.4, 31, 2), (s * 8.4, 3.6 + (1.6 if z > 4 and f < 4 else 0), z + 1), .6)
        with m.turned(place((0, 0, 0), x=-(0, 0, 3, 3, 9, 5)[f], about=(0, 32, 0))):
            rings(m, 'body', [((0, 63.5, -3.4), 6.4, 5.6, -10), ((0, 59.4, -1.2), 13.4, 8, -8), ((0, 53, -.6), 15 + b * .4, 9.4 + b, 0), ((0, 45, 0), 12.6 + b * .3, 8.6 + b, 0), ((0, 37, .6), 9.6, 7.2, 0), ((0, 30, 1.4), 9.8, 7.4, 0)], 'fur', 12)
            lathe(m, 'belt', [(10.6, 35), (10.8, 31.6)], 'black_iron', 12, squash=.78, cz=1)
            for i in range(12):
                m.stud(f'bs{i}', tuple(V((0, 33.3, 1)) + polar((i + .5) / 12, 1) * (11, 0, 8.7)), .8, 'gold')
            m.badge('bc', '@gold_crown', (0, 33.6, -8.4), 6, .9)
            for i in range(13):                                          # a torn robe from the hips down
                a = (i + .5) / 13
                p = polar(a, 1, 0) * (10.4, 0, 8.0) + (0, 0, 1)
                long = 15 + (i * 7) % 5 * 2.2
                sway = step * .25 * (1 if i % 2 else -1)
                q = p * (1.42, 1, 1.42) + (0, 32 - long * .55, sway * .4)
                m.slab(f'ro{i}', q, p + (0, 32, 0), 6.0, .6, p, 'robe', ext=.1)
                m.slab(f'rp{i}', q * (1.06, 1, 1.06) + (0, -long * .45, sway * .6), q, 5.4, .5, p, 'robe')
                m.slab(f'rf{i}', q * (1.07, 1, 1.07) + (0, -long * .45 - 1.6, sway * .7), q * (1.06, 1, 1.06) + (0, -long * .45, sway * .6), 5.2, .4, p, 'silver_dark')
            spots = mane_rows(0, [(63, 8.4, 6.6, -2.4), (59.4, 13.4, 8.6, -1.4), (54.6, 15.4, 9.8, -.6)], 14)
            locks(m, 'ma', spots, 7.2, 3, lay=.3)
            ape_head(m, (0, 67.6, -6.4), .64, .82, True, (4, 7, 4, 4, 24, 14)[f], whiskers=8)
            for s in (-1, 1):
                for t in range(3):
                    kind = 'hang' if f < 4 else ('strike' if (f == 4 or t < 2) else 'grip')
                    if f == 5 and t == 0:
                        kind = 'raise'
                    u, w, way, palm, c = _pose(kind, s, t)
                    sh = V((s * (13.6 - .3 * t), 59 - 6.2 * t, -.6 + 2.6 * t))
                    sw = V((0, 0, s * step * .035 * (1 if t % 2 else -1))) if f < 4 else 0
                    e = sh + unit(V(u) + sw) * 17.5
                    arm(m, f'a{s}{t}', sh, e, e + unit(V(w) + sw) * 17, way, palm, c, 3.9 - .2 * t, 10.4, s, seed=4 + t)
            for q, (r, h) in enumerate(((6.4, 11),)):                    # the shadow of a crown: it is not there yet
                m.crown('sc', (0, 76.4, -5.6), r, h, look='shadow_thin', trim='smoke', gem='ember', spikes=9, sides=10, tilt=-6)
    return frames('the Mythical Form of a Frenzied Mage', 6, build)


# ------------------------------------------------------------------ Sequence 2: the Duke, whole

SHOULDERS = ((22.5, 109, -2), (25.5, 98.5, 3), (24.5, 88, 8.5), (21, 77.5, 13))
STANCES = {  # fists (raised, then they strike), guarding hands, grips: the numbers of the arms
    'tyrant': ((1, 2, 3, 4, 9, 6), (5, 7), (8,)),
    'throne': ((1, 2), (3, 4, 5, 6, 9, 7), (8,)),
    'jailer': ((1, 2), (3, 4), (5, 6, 7, 8, 9)),
}
ARM_FRAMES = ('hang', 'raise', 'strike', 'guard', 'grip', 'limp')


@forms
def form_duke():
    """The whole baboon, 9 blocks tall, without its nine arms: they are models of their own (duke_arm_1 to 9), so that each can have its own task. Frames 0 stands, 1 breathes, 2 left foot forward, 3 right foot forward."""
    def build(m, f):
        b = 1.6 if f == 1 else 0
        step = (0, 0, 15, -15)[f]
        for s in (-1, 1):
            z = -s * step
            leg(m, f'l{s}', s, (s * 11.5, 54, 8), (s * 15.5, 5.6 + (3 if z > 6 else 0), z + 3), 1.06)
        rings(m, 'body', [((0, 119, -14), 11.5, 10.5, -30), ((0, 112.5, -6), 20, 14.5, -18), ((0, 103, -1), 25 + b * .4, 17.5 + b, -8), ((0, 91, 1), 24.5 + b * .5, 18 + b, 0),
                          ((0, 78, 4), 20.5 + b * .3, 16 + b * .6, 4), ((0, 65, 7), 17, 14.5, 6), ((0, 54, 9), 17.5, 14.5, 4), ((0, 47, 10), 14, 12, 0)], 'fur', 14)
        for i in range(5):                                               # the bare breast, ribbed
            y = 104 - i * 6.4
            for s in (-1, 1):
                m.slab(f'br{i}{s}', (s * (11.6 - i * 1.1), y + 1.8, -15.4 + abs(i - 1) * .3 - b), (s * .8, y, -17.6 + abs(i - 1.4) * .5 - b), 5.4, 2.0, (s * .2, 0, -1), 'skin_dark')
        lathe(m, 'belt', [(18.6, 61), (18.9, 54.5)], 'black_iron', 14, squash=.86, cz=8)
        for y in (54.5, 61):
            m.ring_of(f'beltr{y}', (0, y, 8), 17.2, 1.8, 1.4, 'gold', 28)
        m.badge('bc', '@gold_crown', (0, 58, -9.8), 13, 1.8)
        for i in range(5):                                               # a kilt of ruled plates in front and at the sides
            for s in (-1, 1):
                a = s * (.045 + i * .085)
                p = V((0, 54, 8)) + polar(a, 1) * (18.6, 0, 16)
                m.slab(f'kl{i}{s}', p + polar(a, 1) * 4 + (0, -15 + i * 1.6, 0), p, 7.6, 1.4, polar(a, 1), 'ruled_stone')
                m.slab(f'kg{i}{s}', p + polar(a, 1) * 4.6 + (0, -17 + i * 1.6, 0), p + polar(a, 1) * 4 + (0, -15 + i * 1.6, 0), 7.8, 1.6, polar(a, 1), 'gold')
        spots = mane_rows(0, [(119, 14, 13, -11), (113, 20.5, 16, -6), (105, 25.5, 18.5, -1.5), (96, 26, 19, 1)], 18)
        locks(m, 'ma', [q for q in spots if not (q[1][2] < -.8 and q[0][1] < 108)], 12, 3, lay=.3)
        spots = mane_rows(0, [(86, 23.5, 18, 2.4), (74, 19.5, 16, 5.4)], 15, .1)
        locks(m, 'mb', [q for q in spots if q[1][2] > -.55], 10, 8, lay=.2)
        ape_head(m, (0, 126, -22), 1.12, 1.0, True, (3, 6, 3, 3)[f], whiskers=12)
    return frames('the Mythical Form of a Duke of Entropy, the whole baboon', 4, build)


@forms
def duke_tail():
    """The tail of the baboon, over form_duke; leave it out under the Emperor's robe. Frames 0 and 1: it swings."""
    def build(m, f):
        tail = [(0, 55, 21), (0, 48, 34), (4, 50, 48), (10, 64, 56), (12 - 5 * f, 80, 52), (6 - 7 * f, 88, 45)]
        m.limb('tail', tail, 4.4, 2.0, 'fur', 7, n=9)
        t = V(tail[-1], float)
        ball(m, 'tuft', tuple(t), 4.6, 'fur', 7, 4)
        locks(m, 'tt', [(t + polar(i / 7, 3.6, 2), polar(i / 7, 1, .3)) for i in range(7)], 7, 2, lay=.8)
    return frames('the tail of the baboon', 2, build)


def duke_arm(m, n, kind):
    """Arm n (1 to 9) of the baboon in one of the poses of ARM_FRAMES."""
    if n < 9:
        s, t = (1 if n % 2 else -1), (n - 1) // 2
        x, y, z = SHOULDERS[t]
        sh = V((s * x, y, z))
        u, w, way, palm, c = _pose(kind, s, t)
        U, F = 33 - 1.2 * t, 33 - 1.0 * t
        e = sh + unit(u) * U
        arm(m, 'a', sh, e, e + unit(w) * F, way, palm, c, 7.4 - .35 * t, 19.5 - .6 * t, s, seed=n)
        return
    sh = V((0, 112, 13))                                                 # the ninth, from between the shoulders
    e, w, way, palm, c = {
        'hang': ((9, 128, 36), (17, 104, 50), (.1, -1, .1), (-.4, 0, -1), .34),
        'raise': ((3, 146, 22), (0, 178, 12), (0, 1, -.25), (0, 0, -1), 1.0),
        'strike': ((0, 153, 2), (0, 158, -32), (0, -.45, -1), (0, -1, .3), 1.0),
        'guard': ((2, 150, 14), (0, 171, -12), (0, .5, -1), (0, -1, -.4), .05),
        'grip': ((0, 153, 3), (0, 163, -28), (0, -.6, -1), (0, -1, .5), .55),
        'limp': ((12, 118, 38), (16, 86, 44), (.05, -1, 0), (-.4, 0, -1), .16),
    }[kind]
    arm(m, 'a', sh, e, w, way, palm, c, 7.0, 19, 1, seed=9)


def _duke_arm(n):
    where = 'from the middle of its back, over the crown' if n == 9 else f'the {("top", "second", "third", "lowest")[(n - 1) // 2]} one on its {"left" if n % 2 else "right"}'

    def made():
        return frames(f'arm {n} of the baboon, {where}', len(ARM_FRAMES), lambda m, f: duke_arm(m, n, ARM_FRAMES[f]))
    made.__doc__ = f'Arm {n} of the baboon, {where}. Frames 0 hangs, 1 raised to strike, 2 strikes, 3 guards, 4 grips, 5 limp.'
    return made


for _n in range(1, 10):
    add(forms, f'duke_arm_{_n}', _duke_arm(_n))


@forms
def duke_crown():
    """The dark crown of the baboon. Lay it over form_duke."""
    m = Thing('the dark crown')
    m.crown('c', (0, 134, -20.5), 11, 22, spikes=9, sides=14, tilt=-8)
    return m


@forms
def robe_prince():
    """For a Prince of Abolition: a torn black robe with silver fringes, over form_duke. Frames 0 hangs, 1 moves."""
    def build(m, f):
        sway = (0, 4)[f]
        for i in range(26):                                              # strips that hang from the shoulders, open in front
            a = .13 + .74 * (i + .5) / 26
            d = polar(a, 1)
            long = 78 + (i * 7) % 9 * 3 - (10 if i in (3, 11, 19) else 0)
            pts = [V((0, 113, -2)) + d * (21, 0, 15.5), V((0, 98, 2)) + d * (29.5, 0, 22), V((0, 72, 6)) + d * (29, 0, 23), V((0, 44, 9)) + d * (31, 0, 25) + d * sway * .5, V((0, 113 - long - 6, 10)) + d * (35, 0, 28) + d * sway * (1.4 if i % 2 else .4)]
            for j in range(4):
                m.slab(f's{i}{j}', pts[j + 1], pts[j], (5.6, 7.4, 7.6, 7.4)[j], .9, d, 'robe', ext=.2)
            for q in range(3):                                           # its fringes
                p = pts[4] + np.cross(d, (0, 1, 0)) * (q - 1) * 2.3
                m.slab(f'f{i}{q}', p + d * (.6 + sway * .3) - (0, 6 + (i + q) % 3 * 1.6, 0), p, 1.0, .6, d, 'fringe')
        for s in (-1, 1):                                                # its border in front
            pts = [(s * 14, 114, -13), (s * 18, 98, -17.4), (s * 21, 72, -14), (s * 24, 44, -12), (s * 28, 26, -13 - sway * .4)]
            for j in range(4):
                m.slab(f'b{s}{j}', pts[j + 1], pts[j], 3.0, 1.6, (s * .5, 0, -1), 'silver', ext=.3)
                m.slab(f'c{s}{j}', V(pts[j + 1]) + (-s * 1.1, 0, -.5), V(pts[j]) + (-s * 1.1, 0, -.5), .8, 1.8, (s * .5, 0, -1), 'black_iron', ext=.3)
        m.limb('col', [(17, 113, -10), (20, 116, 2), (10, 119, 10), (-10, 119, 10), (-20, 116, 2), (-17, 113, -10)], 3.4, 3.4, 'robe', 8, n=9)
        m.chain('ch', [(15, 112, -14), (6, 106, -20), (-6, 106, -20), (-15, 112, -14)], 2.2, .8, 'silver', 9)
        m.badge('br', '@silver_crack', (0, 105.4, -21.2), 9, 1.2)
        return m
    return frames('a torn black robe with silver fringes', 2, build)


@forms
def robe_emperor():
    """For the Black Emperor himself: the full robe over form_duke, black with ruled lines and gold, a collar of fur, a train behind. Frames 0 hangs, 1 moves."""
    def build(m, f):
        sway = (0, 3)[f]
        n = 24
        for i in range(n):
            a = .1 + .8 * (i + .5) / n
            d = polar(a, 1)
            back = max(0.0, -math.cos(a * TAU))                          # the train
            pts = [V((0, 113, -2)) + d * (22, 0, 16), V((0, 98, 2)) + d * (31, 0, 23), V((0, 70, 6)) + d * (31, 0, 25), V((0, 36, 9)) + d * (35, 0, 28 + 8 * back) + d * sway * .4, V((0, 2.2, 11)) + d * (41, 0, 33 + 30 * back) + d * sway]
            for j in range(4):
                look = 'ruled_stone' if j == 1 and i % 2 else 'robe'
                m.slab(f's{i}{j}', pts[j + 1], pts[j], (6.4, 8.6, 9.0, 10.4)[j], 1.0, d, 'robe', ext=.4)
                if i % 3 == 1:
                    m.slab(f'l{i}{j}', pts[j + 1] + d * .7, pts[j] + d * .7, .9, .5, d, 'gold', ext=.1)
            m.slab(f'h{i}', pts[4] + d * .7, lerp(pts[4], pts[3], .16) + d * .7, 10.6, .9, d, 'gold')
            m.slab(f'g{i}', lerp(pts[4], pts[3], .2) + d * .8, lerp(pts[4], pts[3], .24) + d * .8, 10.6, .7, d, 'gold_bright')
        for s in (-1, 1):
            pts = [(s * 15, 114, -14), (s * 19, 98, -19), (s * 21, 72, -17), (s * 24, 40, -15), (s * 28, 2, -17 - sway * .4)]
            for j in range(4):
                m.slab(f'b{s}{j}', pts[j + 1], pts[j], 6.4, 1.6, (s * .5, 0, -1), 'ruled_gold', ext=.4)
                m.slab(f'e{s}{j}', V(pts[j + 1]) + (-s * 3, 0, -.4), V(pts[j]) + (-s * 3, 0, -.4), 1.2, 2.2, (s * .5, 0, -1), 'gold_bright', ext=.3)
            for q in range(3):                                           # stiff shoulders, like steps of a pyramid
                m.brick(f'sh{s}{q}', (min(s * (14 + q * 1.5), s * (33 - q * 4.6)), 110 + q * 3.2, -12 + q * 2), (max(s * (14 + q * 1.5), s * (33 - q * 4.6)), 113.4 + q * 3.2, 14 - q * 2), 'black_stone')
                m.brick(f'sg{s}{q}', (min(s * (14 + q * 1.5), s * (33.6 - q * 4.6)), 112.6 + q * 3.2, -12.6 + q * 2), (max(s * (14 + q * 1.5), s * (33.6 - q * 4.6)), 113.8 + q * 3.2, 14.6 - q * 2), 'gold')
        spots = mane_rows(0, [(121, 15.5, 14, -8), (117, 19, 16.5, -5)], 18)
        locks(m, 'fu', spots, 9, 6, ('@curls_tip', '@curls'), .7)
        m.slab('sa', (0, 26, -21), (0, 60, -16), 11, 1.4, (0, .1, -1), 'ruled_gold')
        m.slab('sb', (0, 21, -21.6), (0, 26, -21), 11.4, 1.8, (0, .1, -1), 'gold_bright')
        m.badge('sc', '@gold_eye', (0, 44, -19.6), 9, 1.6)
        m.chain('ch', [(17, 112, -15), (9, 101, -22), (0, 97, -23), (-9, 101, -22), (-17, 112, -15)], 2.8, 1.0, 'gold', 11)
        m.badge('br', '@gold_crown', (0, 95, -24), 13, 2)
    return frames('the robe of the Black Emperor', 2, build)


@forms
def emperor_crown():
    """The great crown of the Black Emperor, over form_duke in place of duke_crown: nine spikes, each with its law, and a halo of ruled lines."""
    m = Thing('the crown of the Black Emperor')
    c = V((0, 134, -20.5))
    m.crown('c', tuple(c), 12.6, 34, spikes=9, sides=16, tilt=-6)
    with m.turned(place(tuple(c), x=-6)):
        m.crown('d', (0, 1, 0), 9.6, 19, look='gold_dark', trim='gold_bright', gem='ember', spikes=9, seed=8, sides=12, spread=-.1)
        for i in range(9):
            a = i / 9
            ball(m, f'o{i}', tuple(polar(a, 17, 25 + (i % 2) * 5)), 1.6, 'ember' if i % 2 else 'gold_bright', 6, 3)
        for q, (r, y, w) in enumerate(((21, 22, 1.4), (24, 25, .7))):
            for i in range(27):
                m.slab(f'h{q}{i}', polar(i / 27, r, y), polar((i + .8) / 27, r, y), w, .8, (0, 1, 0), 'light_gold' if q else 'gold', ext=0)
    return m


# ------------------------------------------------------------------ Sequence 0: the Shadow of Order

@forms
def shadow_of_order():
    """The Shadow of Order: a crowned shadow on a throne (the 'throne' model in the same place), which no two people describe the same way. Frame 0 a king, 1 an ape with many hands, 2 only ruled lines with eyes. Show each watcher another one."""
    def build(m, f):
        seat = 26.2
        def eyes(y, z, gap, r=1.0, look='ember'):
            for s in (-1, 1):
                m.brick(f'e{s}', (s * gap - 1.5 * r, y - .5 * r, z - .4), (s * gap + 1.5 * r, y + .6 * r, z + .4), look)
        if f == 0:                                                       # a king: tall, upright, a long robe
            rings(m, 'b', [((0, 62, 3), 4.4, 4, 0), ((0, 58, 3.4), 12, 6.6, 0), ((0, 48, 3.6), 10.6, 6.6, 0), ((0, 36, 3), 9.4, 7, 0), ((0, seat, 2), 11.6, 9, 0)], 'shadow', 12)
            for s in (-1, 1):
                m.limb(f'l{s}', [(s * 4.6, seat + 3, 0), (s * 5.4, seat + 3, -14)], 5.4, 5, 'shadow', 8, n=2)
                m.limb(f'k{s}', [(s * 5.4, seat + 3, -14), (s * 5.6, 14, -17), (s * 6, 8.4, -17)], 5, 6.4, 'shadow', 8, n=3)
                m.limb(f'a{s}', [(s * 11.6, 57, 3), (s * 17, 45, 0), (s * 17.6, 40.4, -10)], 3.6, 2.6, 'shadow', 7, n=4)
                m.fist(f'h{s}', (s * 17.6, 40.6, -10), (0, -.1, -1), (0, -1, 0), 8.6, 'shadow', .3, right=s, nail=None)
            ball(m, 'h', (0, 68.6, 1.4), 5.8, 'shadow', 10, 5, tall=1.2)
            eyes(69, -4.6, 2.3)
            m.crown('c', (0, 73, 1.4), 5.4, 14, spikes=9, sides=12)
            for i in range(11):                                          # the robe runs out over the steps
                x = (i - 5) * 3.6
                m.limb(f'r{i}', [(x * .8, 20, -17), (x, 11, -21), (x * 1.4, 2, -28 - (i * 3) % 7)], 2.6, .5, 'shadow_thin', 5, n=4)
        elif f == 1:                                                     # an ape: hunched, long arms, more of them than one can count
            rings(m, 'b', [((0, 60, -7), 6.6, 6, -20), ((0, 57, -2), 14, 9, -14), ((0, 47, 2), 15, 11, 0), ((0, 36, 3), 12.6, 10, 0), ((0, seat, 2), 13, 10, 0)], 'shadow', 12)
            spots = mane_rows(0, [(61, 9, 8, -5), (56, 15, 10.5, -1), (49, 16, 12, 2)], 14)
            locks(m, 'ma', spots, 8, 3, lay=.5)
            ape_head(m, (0, 64, -12), .66, .95, True, 8, whiskers=8)
            for s in (-1, 1):
                m.limb(f'l{s}', [(s * 7, seat + 4, 0), (s * 13, seat + 8, -12), (s * 10, 14, -16)], 6, 4, 'shadow', 8, n=5)
                for t in range(4):
                    a = math.radians(58 - 34 * t)
                    e = V((s * (13 + math.cos(a) * 17), 56 - 5 * t + math.sin(a) * 17, 2 + 2 * t))
                    b = a + .7
                    w = e + V((s * math.cos(b) * 15, math.sin(b) * 15, -7))
                    m.limb(f'a{s}{t}', [(s * 13, 56 - 5 * t, 2 * t), e, w], 3.8, 2.2, 'shadow' if t % 2 == 0 else 'shadow_thin', 7, n=5)
                    m.fist(f'h{s}{t}', w, (s * math.cos(b), math.sin(b), -.4), (0, 0, -1), 9.4, 'shadow', .15 + .2 * t, right=s, nail=None)
            m.crown('c', (0, 69.4, -10.6), 7, 15, spikes=9, sides=12, tilt=-8)
        else:                                                            # nobody: ruled lines that bend round where he should be
            for i in range(21):
                y = 14 + i * 3.0
                wide = 9 + 6 * math.exp(-((y - 54) / 9) ** 2) + 8 * math.exp(-((y - 24) / 11) ** 2) - 5 * math.exp(-((y - 63) / 5) ** 2)
                z = -16 * ease(34, 20, y) + 3
                for j in range(12):
                    a0, a1 = j / 12, (j + (.95 if (i * 5 + j) % 7 else .5)) / 12
                    p, q = (polar(a, 1, 0) * (wide, 0, wide * .6) + (0, y, z) for a in (a0, a1))
                    m.slab(f'l{i}{j}', p, q, (1.1, .55, .8)[i % 3], .5, V((p[0], 0, p[2] - z)), ('gold', 'light_gold', 'ink')[i % 3], ext=.05)
            ball(m, 'd', (0, 48, 3), 7, 'shadow_thin', 9, 5, tall=1.9)
            for i in range(9):                                           # and more eyes than two
                a = (i - 4) * .06
                p = polar(a, 1, 0) * (10, 0, 7) + (0, 68 - abs(i - 4) * 4 + (i % 2) * 3, 1)
                m.panel(f'y{i}', p, (0, 1, 0), polar(a, 1), 5.4 - abs(i - 4) * .5, 3.6 - abs(i - 4) * .3, '@eye_red')
            m.crown('c', (0, 76, 2), 7.4, 16, spikes=9, sides=12)
        for i in range(8):                                               # what every one of them has: it stands in no light
            a = i / 8 + .06
            m.limb(f's{i}', [polar(a, 13, 20 + i % 3 * 4), polar(a + .04, 17, 40 + i % 2 * 8), polar(a - .03, 14, 66 + i % 3 * 6)], 2.4, .2, 'shadow_thin', 5, n=5)
    return states('the Shadow of Order', 3, build)


# ------------------------------------------------------------------ what goes together

def _stance(name):
    """[(arm, frame)]: fists are raised (frame 1; 2 while they strike), guards 3, grips 4."""
    fists, guards, grips = STANCES[name]
    return [(f'duke_arm_{n}', 1 if n in fists else 3 if n in guards else 4) for n in range(1, 10)]


_ARMS_DOWN = [(f'duke_arm_{n}', 0) for n in range(1, 10)]
for _who, _blocks, _with in (('duke', 9, ['duke_tail', 'duke_crown']), ('prince', 12, ['duke_tail', 'duke_crown', 'robe_prince']), ('emperor', 20, ['emperor_crown', 'robe_emperor'])):
    together(_who, 'form_duke', *_with, *_ARMS_DOWN, scale=_blocks / 9)
    for _name in STANCES:
        together(f'{_who}_{_name}', 'form_duke', *_with, *_stance(_name), scale=_blocks / 9)
together('shadow', 'throne', 'shadow_of_order')
