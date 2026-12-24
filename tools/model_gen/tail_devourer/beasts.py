"""The heads of the Hydra and of the Sea Monster (shelf 'higher'), and the necks they sit on.

    head_serpent, head_shark, head_wolf, head_dragon, head_human     0 shut, 1 half open, 2 wide; .frames(3).smooth(). Pivot 8,0,8 = where
                                                                     the neck ends; the head looks to the front
    eyes_serpent, eyes_shark, eyes_wolf, eyes_dragon                 only its eyes, with the same frames: white, the code gives them the
                                                                     colour of their Pathway (.unshaded().seeThrough())
    neck_0 .. neck_3 shapes: see NECKS                               the necks, swaying

A head is two lofts (skull and lower jaw: Loft) with teeth along its lips, skin between the jaws, the dark behind, and what makes it what
it is. Textures: skins.py.
"""
import math

import numpy as np

import skins  # noqa: F401
import textures  # noqa: F401
from kit import Thing, ball, frames, lid, named, place, rib, shelf, unit

higher = shelf('higher')
V = np.array
TAU = math.tau


class Loft:
    """Half a head from its neck (first row) to its snout. rows: (z, half width, y of the lip, y of the crown or chin, squareness 1 round .. .5 boxy).
    crest(t 0 neck .. 1 snout, s -1 .. 1 across) lifts the skin along its normal height."""

    def __init__(self, rows, crest=None):
        self.rows, self.crest = [V(r, float) for r in rows], crest

    def at(self, t):
        x = min(max(t, 0), 1) * (len(self.rows) - 1)
        i = min(int(x), len(self.rows) - 2)
        return self.rows[i] + (self.rows[i + 1] - self.rows[i]) * (x - i)

    def point(self, t, s, k=1.0):
        """s: 1 the left lip (+X), 0 the middle, -1 the right one. k: nearer to the axis than the skin."""
        z, w, lip, top, p = self.at(t)
        a = math.pi / 2 * s
        x, y = math.copysign(abs(math.sin(a)) ** p, s), abs(math.cos(a)) ** p
        lift = self.crest(t, s) if self.crest else 0
        return V((w * x * k, lip + (top - lip) * y * k + lift * math.copysign(1, top - lip), z))

    def lip(self, s, k=1.0):
        """Along the lip: s 0 the left corner at the neck, .5 the snout, 1 the right corner. (place, way out of the mouth)"""
        far, side = abs(2 * s - 1), 1 if s < .5 else -1
        t = 1 - max(0, far - .07) / .93                                # the last bit runs across the snout
        z, w, lip, _, _ = self.at(t)
        if far < .07:
            return V((side * w * k * far / .07, lip, z)), V((side * .4 * far / .07, 0, -1.))
        dz = self.at(min(1, t + .04)) - self.at(max(0, t - .04))
        out = unit((side * abs(dz[0]) + side * 1e-3, 0, -max(0, -dz[1]) * 1.0)) if t < .97 else V((0, 0, -1.))
        return V((side * w * k, lip, z)), out


def skull(m, name, loft, look, cols=9, inside='@palate', flip=False, vault=.55, cap=None):
    """The skin outside, the palate (or the floor of the mouth) inside, and the snout closed."""
    n = len(loft.rows)
    side = -1 if flip else 1                                           # the lower jaw is seen from below: its rows run the other way
    m.flap(name, rib(n, cols, lambda r, c: loft.point(r, side * (1 - 2 * c))), look)

    def inner(r, c):
        z, w, lip, top, _ = loft.at(r)
        s = side * (2 * c - 1)
        return V((w * .93 * s, lip + (top - lip) * vault * (1 - s * s) * (.55 if r > .9 else 1), z + (.35 if r > .99 else 0)))
    m.flap(name + '_in', rib(n, 5, inner), inside)
    z, w, lip, top, _ = loft.rows[-1]
    m.panel(name + '_cap', (0, (lip + top) / 2, z + .02), (0, 1, 0), (0, 0, -1), w * 2.0, abs(top - lip) * 1.05, cap or (look, .3, .93, .7, 1) if isinstance(look, str) and look.startswith('@') else look)


def gums(m, name, loft, fat, look='@lip', a=.05, b=.95, n=15, lift=0.0, k=.97):
    pts = [loft.lip(s, k)[0] + (0, lift, 0) for s in np.linspace(a, b, n)]
    m.tube(name, pts, lambda t: fat * (1 - .5 * abs(2 * t - 1) ** 3), look, 6, squash=.8)


def row_of_teeth(m, name, loft, places, up, seed=0, old=.15, k=.95, lift=0.0, look=None, parts=2, spread=.12, curl=.14):
    """places: (s 0..0.5 along the lip, long, wide[, look]); each stands on both sides. up: 1 for a lower jaw."""
    rnd = np.random.RandomState(seed)
    for i, one in enumerate(places):
        s, long, w = one[:3]
        for e in (0, 1):
            if s > .485 and e:
                continue
            q = (1 - s if e else s) + (rnd.rand() - .5) * .012
            p, out = loft.lip(q, k)
            h = long * (1 + (rnd.rand() - .5) * .3)
            pic = one[3] if len(one) > 3 else '@fang_old' if rnd.rand() < old else look or '@fang'
            m.fang(f'{name}{i}_{e}', p + (0, lift - up * .4, 0), V((0, up, 0)) + out * spread + V(((rnd.rand() - .5) * .22, 0, (rnd.rand() - .5) * .22)), h, w, pic,
                   -out * h * curl + V((0, 0, h * curl * .8)), parts, spin=math.degrees(math.atan2(out[0], -out[2])))


def cheeks(m, name, top, low, up_, low_, ts, look='@cheek', rows=3):
    """The skin between the jaws at their corners, sagging in when they open. ts: from .. to along the jaws."""
    a4 = lambda t, p: (t @ V((*p, 1)))[:3]
    for e in (1, -1):
        cols = 4

        def at(r, c):
            t = ts[0] + (ts[1] - ts[0]) * (c if e > 0 else 1 - c)
            z, w, lip, _, _ = up_.at(t)
            z2, w2, lip2, _, _ = low_.at(t)
            p, q = a4(top, (e * w * .95, lip + .4, z)), a4(low, (e * w2 * .95, lip2 - .4, z2))
            mid = math.sin(math.pi * r)
            return p + (q - p) * r + V((-e * mid * .16, 0, mid * .12)) * float(np.linalg.norm(p - q))
        m.flap(f'{name}{e}', rib(rows, cols, at), look, back='wine_dark')


def dark(m, name, top, low, up_, low_, t, wide=2.0):
    """The dark at the back of the mouth, seen from the front."""
    a4 = lambda q, p: (q @ V((*p, 1)))[:3]
    a, b = up_.at(t), low_.at(t)
    p, q = a4(top, (0, a[2] + (a[3] - a[2]) * .5, a[0])), a4(low, (0, b[2] + (b[3] - b[2]) * .5, b[0]))
    m.panel(name, (p + q) / 2, p - q, (0, 0, -1), a[1] * wide, float(np.linalg.norm(p - q)) * 1.05, '@maw_dark')


OPEN = {}


def head(kind, says, opens, hinge, share, build, eyes=None):
    """Registers head_KIND and eyes_KIND: three frames. build(m, top, low, f): top, low place what belongs to the skull and to the lower jaw."""
    def turns(f):
        a = opens[f]
        return tuple(place(about=(0, *hinge), x=a * q) for q in (share, share - 1))

    def make():
        return frames(says + ' 0 shut, 1 half open, 2 wide. .frames(3).smooth(). Pivot 8,0,8 = where the neck ends', 3, lambda m, f: build(m, *turns(f), f))
    named('head_' + kind, make, higher)
    if eyes:
        def look():
            def one(m, f):
                with m.turned(turns(f)[0]):
                    for i, (c, up, n, w, h, pic) in enumerate(eyes):
                        for e in (1, -1):
                            q = V((e, 1, 1))
                            part = (pic, 0, 0, 1, 1) if e < 0 else (pic, 1, 0, 0, 1)
                            m.panel(f'eye{i}{e}', V(c) * q + unit(V(n) * q) * .1, V(up) * q, V(n) * q, w, h, part)
                            m.panel(f'shine{i}{e}', V(c) * q + unit(V(n) * q) * .3, V(up) * q, V(n) * q, w * 1.9, max(w, h) * 1.9, '@eye_shine')
            return frames('the eyes of head_' + kind + ', white: the code tints them. .unshaded().seeThrough()', 3, one)
        named('eyes_' + kind, look, higher)


def sockets(m, eyes, deep='@socket', k=1.5):
    for i, (c, up, n, w, h, _) in enumerate(eyes):
        for e in (1, -1):
            q = V((e, 1, 1))
            m.panel(f'socket{i}{e}', V(c) * q, V(up) * q, V(n) * q, w * k, h * k, deep)


# ------------------------------------------------------------------ the serpent: a cobra with a viper's jaws

SERPENT_EYES = [((6.5, 4.3, -10.2), (-.35, 1, 0), (.82, .42, -.5), 3.8, 2.5, '@eye_slit')]


def _serpent(m, top, low, f):
    brow = lambda t, s: 1.1 * math.exp(-((abs(s) - .62) / .16) ** 2) * math.exp(-((t - .48) / .16) ** 2)
    up_ = Loft([(3, 4.2, -.5, 4.4, 1), (-1.5, 6.6, .3, 5.8, .95), (-5.5, 8.6, .5, 6.8, .9), (-9.5, 7.7, .0, 7.0, .9), (-13.5, 5.9, -.5, 5.5, .9), (-17.5, 4.5, -.2, 4.1, .85), (-21, 3.4, .2, 3.1, .85), (-23, 2.2, .6, 2.3, .9)], brow)
    low_ = Loft([(3, 4.0, -.6, -4.4, 1), (-1.5, 6.3, .2, -4.4, .95), (-6, 7.8, .4, -4.2, .9), (-11, 6.2, -.1, -3.6, .9), (-15.5, 4.5, -.6, -3.0, .9), (-19.5, 3.0, -.3, -2.4, .9), (-21.8, 1.9, .1, -1.6, .9)])
    with m.turned(top):
        skull(m, 'skull', up_, '@serpent_hide')
        gums(m, 'gum', up_, .85)
        row_of_teeth(m, 'up', up_, [(.18, 1.6, 1.0), (.24, 1.9, 1.1), (.30, 2.2, 1.1), (.355, 2.0, 1.1), (.462, 1.5, .9)], -1, 3)
        row_of_teeth(m, 'fang', up_, [(.415, 8.2, 2.3)], -1, 4, old=0, k=.86, parts=3, curl=.26, spread=.02)
        sockets(m, SERPENT_EYES)
        for e in (1, -1):                                              # brows like a hood over each eye
            m.tube(f'brow{e}', [(e * a, b, c) for a, b, c in ((7.6, 5.0, -5.6), (7.7, 5.9, -8.6), (6.6, 5.9, -11.6), (5.0, 4.6, -14.4))], lambda t: .3 + .95 * math.sin(math.pi * min(1, t + .12)) ** .8, '@scale_dark', 5)
            m.fang(f'horn{e}', (e * 6.6, 6.0, -6.2), (e * .5, .5, 1), 5.6, 2.2, '@spine', (e * .4, 1.6, 0), 2)
    with m.turned(low):
        skull(m, 'jaw', low_, '@serpent_under', flip=True)
        gums(m, 'lowgum', low_, .75)
        row_of_teeth(m, 'low', low_, [(.2, 1.4, .9), (.27, 1.7, 1.0), (.34, 1.7, 1.0), (.41, 1.9, 1.0), (.452, 3.4, 1.3)], 1, 6, lift=.3)
        t = (0, .5, 1)[f]
        for e in (1, -1):                                              # the tongue shoots out as it opens
            tongue = [(0, .3, -6), (0, .9 + t, -12 - 3 * t), (e * .25, .7 + 1.6 * t, -16 - 8 * t), (e * 1.3 * t, .4 + 1.2 * t, -18 - 11 * t), (e * (.4 + 2.6 * t), .3 + 2.4 * t, -19 - 14 * t)]
            m.tube(f'tongue{e}', tongue, lambda q: .62 - .5 * q, 'wine', 4, squash=.5, ends=False)
    cheeks(m, 'cheek', top, low, up_, low_, (.1, .4))
    dark(m, 'dark', top, low, up_, low_, .16)
    for e in (1, -1):                                                  # the hood spreads along the neck, which bends down behind the head
        def side(r, c, e=e):
            a = math.radians(-6 + 96 * r)
            wide = 3.0 + (2.0 + 10.5 * math.sin(math.pi * min(1, r * .9 + .08)) ** .8) * c
            k = 11.5 - 3.4 * c * c
            return V((e * wide, -7.5 + k * math.cos(a), 1.0 + k * math.sin(a)))
        m.flap(f'hood{e}', rib(7, 4, side), '@hood', flip=e < 0)
        m.flap(f'hoodin{e}', rib(7, 4, lambda r, c, e=e: side(r, 1 - c, e) + (0, -.1, -.12)), '@hood_in', flip=e < 0)
    for i in range(3):
        m.fang(f'spine{i}', (0, 5.6 - i * 1.0, .5 + i * 3.4), (0, 1, .55), 3.6 - i * .4, 1.9, '@spine', (0, 0, .9), 2, thick=.45)


head('serpent', 'a cobra with the jaws of a viper, 26 long: wine-black scales, the mask in its hood.', (0, 34, 66), (0, 1.0), .45, _serpent, SERPENT_EYES)


# ------------------------------------------------------------------ the shark

SHARK_EYES = [((7.7, 5.0, -10.5), (-.2, 1, 0), (.93, .22, -.3), 2.7, 2.7, '@eye_round')]


def _shark(m, top, low, f):
    up_ = Loft([(11, 6.2, -5.2, 6.8, 1), (6.5, 7.6, -4.6, 7.9, 1), (2, 8.8, -2.6, 8.5, .95), (-3, 9.2, -.6, 8.5, .95), (-8, 8.8, .1, 8.0, .95), (-13, 7.8, .5, 7.2, .95), (-18, 6.2, 1.0, 6.2, .95), (-22.5, 4.5, 1.9, 5.2, .95), (-25.6, 2.9, 2.6, 4.7, 1), (-27.6, 1.1, 3.2, 4.1, 1)])
    bite = Loft([(-1, 8.0, .4, 6, 1), (-6, 8.0, .3, 6, 1), (-11, 7.0, .3, 6, 1), (-15.5, 5.0, .2, 6, 1), (-18.6, 2.0, .1, 6, 1)])
    low_ = Loft([(9, 5.6, -5.6, -7.6, 1), (3, 7.0, -3.4, -8.0, .95), (-2, 7.8, -.6, -7.0, .95), (-7, 7.5, .0, -5.6, .95), (-11.5, 6.4, .1, -4.6, .95), (-15.5, 4.4, .1, -3.5, .95), (-18, 1.9, .1, -2.4, .95)])
    with m.turned(top):
        skull(m, 'skull', up_, '@shark_hide', inside='@shark_palate', vault=.12, cap='@shark_under')
        gums(m, 'gum', bite, .9, a=.02, b=.98)
        for ring, (k, lift, long) in enumerate(((1.0, 0, 1), (.84, .5, .8), (.7, 1.0, .62))):
            row_of_teeth(m, f'up{ring}', bite, [(s + ring * .02, h * long, 2.4 * long) for s, h in ((.08, 2.0), (.15, 2.6), (.22, 3.2), (.29, 3.7), (.355, 4.2), (.41, 4.4), (.46, 4.0), (.5, 3.6))], -1, 11 + ring, k=k * .97, lift=lift,
                         look='@shark_tooth', old=0, parts=1, curl=.1)
        sockets(m, SHARK_EYES, k=1.4)
        m.flap('dorsal', rib(4, 4, lambda r, c: V((.55 - .5 * (1 - r), 7.6 + 9.4 * (1 - r), 4 + 11 * c - 7.5 + (1 - r) * 4.0))), '@shark_fin')
        m.flap('dorsal_', rib(4, 4, lambda r, c: V((-.55 + .5 * (1 - r), 7.6 + 9.4 * (1 - r), 4 + 11 * (1 - c) - 7.5 + (1 - r) * 4.0))), lambda r, c: ('@shark_fin', 1 - c / 3, r / 3, 1 - (c + 1) / 3, (r + 1) / 3))
        for e in (1, -1):                                              # small fins at the gills
            m.blade(f'fin{e}', (e * 6.6, -2.4, 5), (e * 14.5, -8.5, 11), 7.5, (e * .5, 1, .2), '@shark_fin', bend=1.0, parts=2)
    with m.turned(low):
        skull(m, 'jaw', low_, '@shark_under', flip=True, vault=.5)
        gums(m, 'lowgum', low_, .85, a=.2, b=.8)
        for ring, (k, lift, long) in enumerate(((.98, .3, 1), (.8, -.2, .75))):
            row_of_teeth(m, f'low{ring}', low_, [(s + ring * .015, h * long, 2.1 * long) for s, h in ((.2, 1.8), (.255, 2.3), (.31, 2.8), (.36, 3.1), (.41, 3.4), (.46, 3.6), (.5, 3.2))], 1, 21 + ring, k=k * .97, lift=lift,
                         look='@shark_tooth', old=0, parts=1, curl=.1)
    cheeks(m, 'cheek', top, low, Loft([(1, 8.4, -1.6, 6, 1), (-9, 8.0, .2, 6, 1)]), Loft([(1, 7.2, -1.8, -6, 1), (-9, 7.0, .0, -6, 1)]), (.0, .62))
    dark(m, 'dark', top, low, up_, low_, .3)


head('shark', 'a shark, 37 long with its gills: three rows of teeth, scars, a fin on its neck.', (6, 30, 58), (-1.5, 1.0), .5, _shark, SHARK_EYES)


# ------------------------------------------------------------------ the wolf

WOLF_EYES = [((4.7, 6.4, -9.8), (-.55, 1, .1), (.62, .3, -.72), 3.6, 1.9, '@eye_slit')]


def _wolf(m, top, low, f):
    cheek = lambda t, s: .9 * math.exp(-((abs(s) - .4) / .18) ** 2) * math.exp(-((t - .42) / .12) ** 2) - .5 * math.exp(-(s / .16) ** 2) * math.exp(-((t - .5) / .14) ** 2)
    up_ = Loft([(4, 5.6, -2.0, 7.2, 1), (0, 7.4, -.8, 8.6, 1), (-4, 7.7, -.2, 9.0, .95), (-8, 6.4, .0, 8.2, .95), (-11, 4.7, -.2, 5.9, .85), (-15, 3.9, -.5, 4.9, .8), (-19, 3.5, -.3, 4.5, .8), (-22, 3.0, .1, 4.2, .8), (-23.6, 2.0, .7, 3.5, .8)], cheek)
    low_ = Loft([(4, 5.0, -2.4, -5.8, 1), (0, 6.6, -1.0, -5.2, .95), (-5, 6.2, -.2, -4.2, .95), (-10, 4.4, .0, -3.4, .9), (-15, 3.4, -.4, -2.9, .85), (-19.5, 2.8, -.1, -2.5, .85), (-22, 1.9, .2, -1.8, .85)])
    with m.turned(top):
        skull(m, 'skull', up_, '@wolf_hide')
        gums(m, 'gum', up_, .6)
        row_of_teeth(m, 'up', up_, [(.2, 1.7, 1.3), (.25, 2.2, 1.5), (.3, 2.4, 1.5), (.345, 1.9, 1.2), (.41, 5.6, 1.9), (.445, 1.7, .9), (.475, 1.9, .9), (.49, 1.8, .9)], -1, 31, parts=2)
        ball(m, 'nose', (0, 3.7, -23.4), 1.75, 'pitch', 8, 4, tall=.72)
        m.panel('shine', (.5, 4.5, -24.95), (0, 1, .5), (.1, .6, -1), 1.0, .55, 'iron_edge')
        sockets(m, WOLF_EYES, k=1.6)
        for e in (1, -1):
            m.fang(f'ear{e}', (e * 4.7, 7.4, -1.6), (e * .42, 1, .22), 9.6, 5.4, '@wolf_ear', (e * .8, 0, 1.6), 3, thick=.38, spin=e * -16)
            m.fang(f'brow{e}', (e * 5.6, 7.6, -10.2), (e * .15, .45, 1), 5.4, 2.6, '@fur_tuft', (0, 1.0, 0), 2, thick=.4)
            for i in range(3):
                m.fang(f'jowl{e}{i}', (e * 6.8, 1.8 + i * 1.8, -4.6 + i * 1.2), (e * .75, -.35 + i * .3, 1), 6.4, 3.4, '@fur_tuft', (e * -.8, 0, 1), 2, thick=.35)
    with m.turned(low):
        skull(m, 'jaw', low_, '@wolf_under', flip=True)
        gums(m, 'lowgum', low_, .55)
        row_of_teeth(m, 'low', low_, [(.24, 1.6, 1.2), (.29, 1.9, 1.3), (.34, 1.7, 1.2), (.43, 3.5, 1.6), (.46, 1.5, .8)], 1, 33, lift=.2, k=.88)
        t = (.1, .6, 1)[f]
        m.tube('tongue', [(0, .2, -5), (0, 1.2, -11), (0, 1.0 + .6 * t, -16), (.5, .2 + .6 * t, -20 - t), (.9, -1.6 * t + .2, -22.6 - 1.4 * t)], lambda q: 1.9 - .7 * q, '@tongue', 6, squash=.4)
        for i in range(3):
            m.fang(f'chin{i}', ((i - 1) * 2.4, -4.2, -7 + abs(i - 1) * 1.5), ((i - 1) * .3, -.8, .8), 5.0, 2.8, '@fur_tuft', (0, -.4, .8), 2, thick=.35)
    cheeks(m, 'cheek', top, low, up_, low_, (.12, .42))
    dark(m, 'dark', top, low, up_, low_, .16)
    rnd = np.random.RandomState(5)
    for ring, (z, r, n, long) in enumerate(((-1.5, 6.6, 9, 8.6), (3.0, 6.0, 9, 10.0), (7.5, 4.6, 8, 10.5))):                         # the mane
        for i in range(n):
            a = TAU * (i + ring * .5) / n
            out = V((math.sin(a), math.cos(a), 0))
            c = V((0, 1.6 - ring * 1.9, z))
            m.fang(f'mane{ring}_{i}', c + out * V((r, r * .95, 0)), out * .62 + V((0, -.06 * ring, .95)), long * (.8 + rnd.rand() * .45), 4.6, '@fur_tuft', V((0, -1.6, 0)) - out * .6, 2, thick=.3, spin=rnd.rand() * 30 - 15 + math.degrees(-a))


head('wolf', 'a black wolf with a mane, 27 long.', (0, 24, 46), (-.6, 0.0), .35, _wolf, WOLF_EYES)


# ------------------------------------------------------------------ the dragon of the old scrolls

DRAGON_EYES = [((6.0, 7.2, -11.6), (-.3, 1, 0), (.72, .3, -.62), 4.0, 2.7, '@eye_slit')]


def _dragon(m, top, low, f):
    crest = lambda t, s: (1.4 * math.exp(-((abs(s) - .5) / .15) ** 2) * math.exp(-((t - .46) / .1) ** 2) + 1.7 * math.exp(-((abs(s) - .42) / .2) ** 2) * math.exp(-((t - .92) / .07) ** 2)
                          - .8 * math.exp(-(s / .3) ** 2) * math.exp(-((t - .7) / .13) ** 2))
    up_ = Loft([(4, 5.4, -1.4, 6.6, 1), (0, 7.0, -.6, 8.0, 1), (-5, 7.6, .0, 8.6, .95), (-10, 6.8, .4, 8.4, .9), (-14, 5.4, .3, 6.4, .8), (-19, 4.7, -.4, 5.2, .75), (-23.5, 4.7, -.4, 5.2, .75), (-26.5, 4.2, .4, 5.4, .75), (-28, 2.9, 1.4, 4.6, .8)], crest)
    low_ = Loft([(4, 5.0, -2.0, -5.6, 1), (-1, 6.4, -.8, -5.4, .95), (-7, 6.2, .1, -4.6, .9), (-12.5, 4.9, .1, -3.8, .85), (-18, 4.2, -.6, -3.4, .8), (-23, 3.9, -.3, -3.2, .8), (-26, 2.6, .4, -2.4, .85)])
    with m.turned(top):
        skull(m, 'skull', up_, '@dragon_hide')
        gums(m, 'gum', up_, .75)
        row_of_teeth(m, 'up', up_, [(.18, 1.9, 1.3), (.23, 2.4, 1.4), (.28, 2.6, 1.4), (.325, 2.2, 1.3), (.37, 5.8, 2.0), (.415, 2.2, 1.2), (.445, 2.4, 1.2), (.468, 3.4, 1.4), (.483, 2.4, 1.3), (.497, 2.2, 1.2)], -1, 41)
        sockets(m, DRAGON_EYES)
        for e in (1, -1):
            horn = [(e * a, b, c) for a, b, c in ((3.4, 8.0, -3), (4.4, 11.6, 1.0), (4.8, 14.2, 6.2), (6.0, 17.6, 11), (8.4, 20.6, 15))]
            m.tube(f'horn{e}', horn, lambda t: 1.45 - 1.15 * t, '@antler', 6)
            for i, (at, way, long) in enumerate((((4.7, 12.8, 3.2), (.75, 1, -.35), 6.2), ((5.3, 15.6, 8.2), (-.35, 1, .1), 5.6), ((6.6, 18.4, 12.2), (1, .5, .1), 4.2))):
                m.tube(f'prong{e}{i}', [V((e, 1, 1)) * (V(at) + V(way) / np.linalg.norm(way) * long * k + (0, .6 * k * k, 0)) for k in (0, .5, 1)], lambda t: .85 - .7 * t, '@antler', 5)
            for i, (at, way, long) in enumerate((((5.8, 7.4, -13.2), (.5, .8, .7), 6), ((6.4, 7.4, -9.6), (.7, .7, .9), 7), ((7.2, 6.0, -4.5), (1, .35, .8), 9.5), ((7.0, 2.8, -2.5), (1, -.1, .9), 10), ((6.2, .4, -1), (.8, -.5, 1), 9),
                                                 ((3.4, 8.4, 0), (.35, 1, 1), 9), ((5.2, 6.6, 2.6), (.75, .6, 1.2), 12), ((5.2, 2.6, 4.0), (.8, .0, 1.3), 12), ((3.6, -1.4, 4.4), (.5, -.7, 1.1), 10))):
                m.fang(f'mane{e}{i}', V(at) * (e, 1, 1), V(way) * (e, 1, 1), long, 4.4, '@mane', (e * .4, 1.8, 1.0), 3, thick=.28, spin=i * 23 * e)
            t = f / 2
            whisker = [(e * a, b, c) for a, b, c in ((4.6, 3.0, -25), (8.0, 3.6 + t, -28.4), (12.4, 1.6 + 2.4 * t, -27.6), (16.4, 2.4 + 3.4 * t, -22.6), (18.4, 6.2 + 3.0 * t, -16.6), (18.0, 9.4 + 1.6 * t, -11.0), (19.6, 9.8, -6.6))]
            m.tube(f'whisker{e}', whisker, lambda q: .5 - .42 * q, 'gold', 4)
        for e in (1, -1):                                              # nostrils that stand up like a camel's
            m.tube(f'nostril{e}', [(e * 1.5, 5.2, -24.5), (e * 2.5, 6.6, -26.2), (e * 2.7, 6.2, -28.3), (e * 1.7, 4.9, -29.0), (e * .8, 4.4, -28.4)], lambda q: 1.25 - .5 * q, '@scale_wine', 6)
        m.fang('crest', (0, 8.6, -8), (0, 1, .8), 8.5, 4.4, '@mane', (0, 1.5, 1.5), 3, thick=.35)
        m.fang('crest2', (0, 8.0, -2), (0, .9, 1), 11.5, 5.0, '@mane', (0, 1.5, 2), 3, thick=.35)
    with m.turned(low):
        skull(m, 'jaw', low_, '@dragon_under', flip=True)
        gums(m, 'lowgum', low_, .7)
        row_of_teeth(m, 'low', low_, [(.22, 1.8, 1.2), (.27, 2.2, 1.3), (.32, 2.0, 1.2), (.405, 4.0, 1.7), (.44, 1.8, 1.1), (.47, 2.0, 1.1), (.49, 1.9, 1.1)], 1, 43, lift=.2, k=.88)
        t = (.1, .6, 1)[f]
        m.tube('tongue', [(0, .2, -5), (0, 1.4, -12), (0, .8 + 1.4 * t, -19), (.3, .6 + 2.0 * t, -23 - 3 * t), (.8, .4 + .4 * t, -25 - 5.5 * t)], lambda q: 1.9 - 1.6 * q, '@tongue', 6, squash=.42)
        for i, (x, z, way) in enumerate(((0, -23, (0, -1, .35)), (1.9, -21, (.3, -1, .5)), (-1.9, -21, (-.3, -1, .5)), (1.4, -17, (.2, -.9, .8)), (-1.4, -17, (-.2, -.9, .8)))):
            m.fang(f'beard{i}', (x, -3.0, z), way, (9.5, 7, 7, 6, 6)[i], 3.0, '@mane', (0, -.6, 2.2), 3, thick=.35)
    cheeks(m, 'cheek', top, low, up_, low_, (.12, .42))
    dark(m, 'dark', top, low, up_, low_, .16)


head('dragon', 'a dragon of the old scrolls, 32 long: antlers, whiskers, a mane of embers, thunder lines of gold.', (0, 25, 48), (0, 1.0), .4, _dragon, DRAGON_EYES)


# ------------------------------------------------------------------ the ninth: a human head with nothing on it but a mouth

def _human(m, top, low, f):
    from kit import around
    HEAD = ((14.1, .9, 1.2), (13.5, 2.9, 3.7), (12.4, 5.2, 6.4), (10.6, 6.7, 8.3), (7.8, 7.6, 9.2), (4.8, 7.7, 9.3), (2.2, 7.2, 8.9), (.2, 6.8, 8.6))       # y, half width, half depth
    JAW = ((-.2, 6.6, 8.4), (-2.6, 6.1, 7.9), (-5.0, 5.0, 6.8), (-6.8, 3.0, 4.6))
    cz, n = -6.4, 20

    def ring(row, s, front=0.0):
        y, rx, rz = row
        p = around(s / n + .5, rx, rz, y, 0, cz)                       # u .5 is the front
        k = max(0, -(p[2] - cz) / rz)
        k = min(1, k)
        smile = 1.5 * (1 - k) ** 1.5 * (1 if y < 3 else 0) * max(0, 1 - abs(y) / 3)     # the lip runs up toward the ears
        turn_ = s / n * 360 - 180
        hollow = math.exp(-((abs(turn_) - 34) / 15) ** 2 - ((y - 5.6) / 2.2) ** 2) * 1.3 - math.exp(-((abs(turn_) - 26) / 24) ** 2 - ((y - 8.6) / 1.3) ** 2) * .5 - math.exp(-(turn_ / 11) ** 2 - ((y - 4.2) / 1.8) ** 2) * .9
        p[0], p[2] = p[0] * (1 - hollow * .11), cz + (p[2] - cz) * (1 - hollow * .11)
        return p + (0, smile, 0)
    with m.turned(top):
        m.skin('face', [[ring(r, s) for s in range(n)] for r in HEAD], '@pale_skin', lap=1.05, lap_h=1.07)
        lid(m, 'crown', (0, HEAD[0][0], cz), 1.1, ('@pale_skin', .3, 0, .4, .1), segs=8)
        m.panel('palate', (0, 1.6, cz), (0, 0, 1), (0, -1, 0), 12, 15, '@palate')
    with m.turned(low):
        m.skin('jaw', [[ring(r, s) for s in range(n)] for r in JAW], '@pale_jaw', lap=1.05, lap_h=1.07)
        lid(m, 'chin', (0, JAW[-1][0], cz), 3.6, ('@pale_jaw', .4, .7, .6, 1), (0, -1, 0), 8)
        m.panel('floor', (0, -1.8, cz), (0, 0, 1), (0, 1, 0), 12, 14, '@palate')
        t = (.0, .5, 1)[f]
        m.tube('tongue', [(0, -1.4, -4), (0, -.4, -9), (.2, .2 + t, -14 - 1.5 * t), (.8, -.6 - .8 * t, -15.4 - 5 * t), (1.6, -3.0 * t - .8, -15.8 - 6.4 * t)], lambda q: 1.9 - 1.2 * q, '@tongue', 6, squash=.42)
    rnd = np.random.RandomState(3)
    for up, mat, y in ((-1, top, 1.0), (1, low, -1.0)):
        with m.turned(mat):
            for tag, k, many, long, w, pic in (('a', .97, 17, 2.7, 1.55, '@incisor'), ('b', .78, 11, 4.2, 1.5, '@fang_old'), ('c', .56, 7, 3.4, 1.3, '@fang')):
                pts = []
                for i in range(many):
                    a = math.radians(-104 + 208 * i / (many - 1))
                    p = V((math.sin(a) * 6.6 * k, y + (0 if tag == 'a' else -up * .8), cz - math.cos(a) * 8.4 * k))
                    fr = max(0, math.cos(a))
                    p[1] += 1.5 * (1 - fr) ** 1.5
                    m.fang(f't{up}{tag}{i}', p, (math.sin(a) * .1, up, -.12 * fr), long * (.75 + rnd.rand() * .4) * (.75 + .25 * fr), w, pic, (0, 0, 0) if tag == 'a' else (-math.sin(a) * .8, 0, .8 * fr), 1 if tag == 'a' else 2,
                           thick=.5 if tag == 'a' else 1, spin=math.degrees(-a))
                    if tag == 'a':
                        pts.append(p + (0, -up * .25, 0))
                if pts:
                    m.tube(f'gum{up}', pts, lambda q: .8 - .55 * abs(2 * q - 1) ** 4, '@lip', 6, squash=.9)
    P, Q = Loft([(-.5, 6.8, 1.6, 6, 1), (-9.5, 6.3, 0.6, 6, 1)]), Loft([(-.5, 6.6, 1.0, -6, 1), (-9.5, 6.1, .2, -6, 1)])
    cheeks(m, 'cheek', top, low, P, Q, (0, 1))
    a4 = lambda q, p: (q @ V((*p, 1)))[:3]
    p, q = a4(top, (0, 2.4, -2)), a4(low, (0, -2.4, -2))
    m.panel('dark', (p + q) / 2, p - q, (0, 0, -1), 12.4, float(np.linalg.norm(p - q)) * 1.02, '@maw_dark')
    for i in range(7):                                                 # it was not born with this neck: the seam of teeth it grew on
        a = TAU * i / 7
        m.fang(f'seam{i}', (math.sin(a) * 4.4, 1.0 + math.cos(a) * 4.4, 3.2), (math.sin(a) * .25, math.cos(a) * .25, -1), 4.2, 2.2, '@fang_old', (0, 0, 0), 1, thick=.5, spin=math.degrees(-a))


head('human', 'the ninth: a human head, pale, with nothing on it but a mouth that is far too wide.', (0, 28, 62), (.6, -1.0), .5, _human)


# ------------------------------------------------------------------ necks

def sweep(t, *pts):
    """A smooth way through points: t 0..1."""
    p = [V(q, float) for q in pts]
    p = [2 * p[0] - p[1]] + p + [2 * p[-1] - p[-2]]
    x = min(max(t, 0), 1) * (len(p) - 3)
    i = min(int(x), len(p) - 4)
    a, b, c, d, q = *p[i:i + 4], x - i
    return .5 * (2 * b + (c - a) * q + (2 * a - 5 * b + 4 * c - d) * q * q + (3 * b - a - 3 * c + d) * q ** 3)


# The Hydra's necks in blocks (x: to its left, which is +X here; y up; z back). Each leaves the trunk at 4.6 up and ends looking ahead (-z).
# 0 the middle one, 1 .. 4 those at its side (the other side: .mirrored()). points, how far its tip sways (side, up, ahead), when it does (turns)
NECKS = [
    (((0, 4.2, .2), (0, 6.6, 1.5), (0, 9.4, 1.7), (0, 11.9, .7), (0, 13.0, -.7), (0, 12.7, -2.1)), (.75, .22, .35), 0),
    (((.5, 4.2, .4), (1.5, 6.6, 1.9), (2.6, 9.2, 1.7), (3.2, 11.0, .5), (3.2, 11.6, -.9), (3.0, 11.2, -2.2)), (.7, .25, .4), .3),
    (((.7, 4.0, .2), (2.8, 5.8, 1.5), (4.9, 7.6, 1.5), (5.9, 9.2, .5), (6.0, 9.8, -.9), (5.7, 9.4, -2.2)), (.6, .3, .45), .62),
    (((.7, 3.7, -.1), (3.0, 4.4, .5), (5.4, 5.2, .5), (6.8, 6.5, -.3), (6.9, 7.1, -1.7), (6.5, 6.7, -3.0)), (.55, .3, .5), .12),
    (((.4, 3.8, -.6), (1.6, 5.2, -.9), (2.6, 6.8, -.9), (3.0, 7.9, -1.9), (2.8, 8.0, -3.3), (2.5, 7.5, -4.5)), (.6, .25, .4), .8),
]
ROUND = 4                                                              # frames of a round of the sway; one more closes it


def neck_line(which, f, rows=17):
    pts, (side, up, ahead), late = NECKS[which]
    a = TAU * (f / ROUND + late)
    out = []
    for i in range(rows):
        t = i / (rows - 1)
        k = smooth_(t)
        wave = math.sin(a - t * 2.2), math.cos(a - t * 2.6), math.sin(a * 1 + 1.1 - t * 1.6)
        out.append(sweep(t, *pts) + V((side * wave[0], up * wave[1], ahead * wave[2])) * k)
    return [p * 16 for p in out]


def smooth_(t):
    return t * t * (3 - 2 * t)


def neck_tip(which, f):
    """Where the head sits, in blocks and degrees, as ModelFx keys name it: (right, up, forward, yaw, pitch)."""
    line = neck_line(which, f)
    way = unit(line[-1] - line[-2] * .5 - line[-3] * .5)
    x, y, z = line[-1] / 16
    return round(x, 3), round(y, 3), round(-z, 3), round(math.degrees(math.atan2(way[0], -way[2])), 1), round(-math.degrees(math.asin(way[1])), 1)


def snake(line, fat, back_=(0, .5, 1), segs=9):
    """Rings round a bent line that begins at its root, the last ring first (the picture runs down it): (places, rings, the way to its back at each). u .5 = its back."""
    pts, n, rings, backs = line[::-1], len(line), [], []
    for i, p in enumerate(pts):
        way = unit(pts[max(0, i - 1)] - pts[min(n - 1, i + 1)])
        want = V(back_(1 - i / (n - 1)) if callable(back_) else back_, float)
        back = unit(want - way * (way @ want))
        k, x = fat(1 - i / (n - 1)), np.cross(way, back)
        rings.append([p - back * math.cos(TAU * s / segs) * k * .94 - x * math.sin(TAU * s / segs) * k for s in range(segs)])
        backs.append(back)
    return pts, rings, backs


def along(pts, i):
    return unit(pts[min(len(pts) - 1, i + 1)] - pts[max(0, i - 1)])


NECK_FAT = lambda t: (15.5 - 7.2 * t ** .7 + 1.1 * math.sin(t * 20)) * (1 if t > .02 else 1.1)


def neck(which):
    def build(m, f):
        pts, rings, backs = snake(neck_line(which, f), NECK_FAT)
        m.skin('neck', rings, lambda r, c: ('@neck_scales', c / 9, r / 16, (c + 1) / 9, (r + 1) / 16), lap=1.05, lap_h=1.12)
        for i in range(1, 12):
            down = along(pts, i)
            m.fang(f'spine{i}', pts[i] + backs[i] * (NECK_FAT(1 - i / 16) * .94 - 1.5), backs[i] + down * .7, (13 if i % 2 else 9) * (.7 + .3 * i / 11), 5.4, '@spine', down * 2, 2, thick=.32,
                   spin=0)
    return frames(f'neck {which} of the Hydra, in its real size (a scale of 1 is 14 blocks tall). 0 .. 3 one round of its sway, 4 = 0. Its head goes where TailDevourerFxHeads.TIPS says', ROUND + 1, build)


def pattern(m, name, pts, rings, backs, fat, parts, v=1.0):
    """The thunder lines on its back alone, a hair over the skin."""
    n = len(rings)
    lift = [[p + backs[i] * fat(1 - i / (n - 1)) * .035 for p in ring] for i, ring in enumerate(rings)]
    m.flap(name, [row[3:7] for row in lift], lambda r, c: ('@neck_pattern', (c + 3) / 9, r / (n - 1) * v % 1, (c + 4) / 9, r / (n - 1) * v % 1 + v / (n - 1)), lap=1.0)


def neck_glow(which):
    return frames(f'the pattern hidden in neck {which}, as light. White: .unshaded().seeThrough()', ROUND + 1, lambda m, f: pattern(m, 'lines', *snake(neck_line(which, f), NECK_FAT), NECK_FAT, 16))


# ------------------------------------------------------------------ the body the necks grow from

def coil_line(rows=52):
    """From the tip of its tail round and round, and up: blocks."""
    out = []
    for i in range(rows):
        t = i / (rows - 1)
        a = TAU * (2.35 * (1 - t)) + 2.9
        r = 4.9 * (1 - t) ** .62 * smooth_(min(1, (1 - t) * 6)) + .55 * math.sin(min(1, t * 9) * math.pi) * (1 - t)
        y = .42 + .75 * smooth_(min(1, t * 3.2)) + 1.35 * smooth_(min(1, max(0, (t - .38) / .4))) + 2.0 * smooth_(max(0, (t - .72) / .28)) + .9 * (1 - min(1, t * 8)) ** 2
        out.append(V((r * math.sin(a), y, r * math.cos(a) + .1)) * 16)
    return out


def COIL_FAT(f):
    def fat(t):
        thick = 1.0 + 19.5 * min(1, t * 2.6) ** .75
        gulp = (t * 2 - f / ROUND) % 1                                 # what it has swallowed goes down in lumps
        return thick * (1 + .17 * math.exp(-((gulp - .5) / .13) ** 2) * min(1, t * 3))
    return fat


def _coil(m, f):
    line, fat = coil_line(), COIL_FAT(f)
    back = lambda t: V((0, 1.0, 0)) if t < .82 else V((0, 1 - (t - .82) / .18, .2 + (t - .82) / .18))
    return snake(line, fat, back, 9)


@higher
def hydra_body():
    def build(m, f):
        pts, rings, backs = _coil(m, f)
        n = len(rings)
        m.skin('coil', rings, lambda r, c: ('@neck_scales', c / 9, r * 3 % 51 / 51, (c + 1) / 9, r * 3 % 51 / 51 + 3 / 51), lap=1.06, lap_h=1.14)
        fat = COIL_FAT(f)
        for k, i in enumerate(range(8, n - 4, 2)):
            down = along(pts, i)
            m.fang(f'spine{k}', pts[i] + backs[i] * (fat(1 - i / (n - 1)) * .94 - 1.5), backs[i] + down * .6, 7 + 5 * (1 - i / n), 5.0, '@spine', down * 2, 2, thick=.32)
        rnd = np.random.RandomState(8)
        for ring, (y, r, many, long) in enumerate(((66, 21, 13, 17), (76, 17, 10, 14))):                                          # spines round the place where the necks part
            for i in range(many):
                a = TAU * (i + ring * .5) / many
                out = V((math.sin(a), 0, math.cos(a)))
                m.fang(f'collar{ring}_{i}', out * r + V((0, y, 1.6)), out + V((0, .55 - .25 * ring, 0)), long * (.8 + .4 * rnd.rand()), 7, '@spine', V((0, 5, 0)), 2, thick=.4, spin=math.degrees(a))
        ball(m, 'hub', (0, 70, 1.6), 24, '@scale_dark', 10, 5, tall=.82)
        for e in range(5):                                             # the end of its tail: a rattle of bone
            m.fang(f'rattle{e}', pts[-1] + (0, 1, 0), unit(pts[-1] - pts[-3]) + V((.5 * math.sin(e * 1.26), .5 * math.cos(e * 1.26), 0)), 13, 4.6, '@fang_old', (0, 0, 0), 2)
    return frames('the Hydra without its necks, in its real size: coils of a snake 10 blocks wide that rise to where the necks part. What it has eaten goes down in lumps: 0 .. 3 one round, 4 = 0', ROUND + 1, build)


@higher
def hydra_body_glow():
    def build(m, f):
        pts, rings, backs = _coil(m, f)
        pattern(m, 'lines', pts, rings, backs, COIL_FAT(f), 51, 3.0)
    return frames('the pattern hidden in its coils, as light. White', ROUND + 1, build)


for w_ in range(len(NECKS)):
    named(f'neck_{w_}', lambda w_=w_: neck(w_), higher)
    named(f'neck_glow_{w_}', lambda w_=w_: neck_glow(w_), higher)


def java_tips():
    """TIPS of TailDevourerFxHeads: python3 tools/model_gen/tail_devourer/beasts.py"""
    rows = []
    for which in range(len(NECKS)):
        rows.append('            {' + ', '.join('{' + ', '.join(f'{v:g}f' for v in neck_tip(which, f)) + '}' for f in range(ROUND + 1)) + '}')
    return ',\n'.join(rows)


if __name__ == '__main__':
    print(java_tips())
