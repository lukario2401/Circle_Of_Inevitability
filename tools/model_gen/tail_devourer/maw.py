"""Mouths: what every key of this Pathway comes back to.

    jaws            the great jaws that every bite uses, opening to the front: 0 shut, 4 wide
    maw_ring        a round mouth in the ground, all teeth: 0 shut, 4 wide
    maw_hole, maw_floor    only the dark behind the teeth, standing and lying; tooth: one tooth out of the ground, for rings of any size
    taotie          the Pathway's sign: the mask of the old bronzes, two eyes over a mouth without a lower jaw. 0 its eyes shut, 2 wide
    sheen_ball, sheen_ring, sheen_drop    every colour at once, like oil on water: what is in the Stomach
    streak          what is being swallowed: a comet, its head up. White: the code tints it
"""
import math

import numpy as np

import textures  # noqa: F401
from kit import Thing, ball, facing, frames, lathe, lid, model, place, rib, unit

V = np.array
TAU = math.tau


def bow(s, rx, rz, y=0.0, wide=96, sharp=.86):
    """A place on the arch of a jaw: s -1 (its left corner, +X) .. 0 (the front) .. 1; and the way out of the mouth there."""
    a = math.radians(wide * s)
    sx, cz = math.sin(a), math.cos(a)
    k = lambda v, p: math.copysign(abs(v) ** p, v)
    p = V((-rx * k(sx, sharp), y, -rz * k(cz, 1.0)))
    return p, unit((-sx / rx, 0, -cz / rz))


JAW_X, JAW_Z, HINGE = 8.6, 13.0, 7.0


def upper_jaw(m, seed=1):
    lip = lambda s: 1.0 * (1 - s * s) * -.6 + 1.6 * abs(s) ** 3                                 # the gum rises to its corners, and dips in front
    line = [bow(s, JAW_X, JAW_Z, 1.6 + lip(s)) for s in np.linspace(-1, 1, 15)]
    m.tube('gum', [p for p, _ in line], lambda t: 1.75 - 1.0 * abs(2 * t - 1) ** 3, '@lip', 7, squash=.85)
    rows = ((.16, 10.6, .10), (.46, 10.0, .06), (.74, 8.2, .02), (.95, 5.6, .0), (1.09, 2.6, .0))

    def crest(r, c):
        i = r * (len(rows) - 1)
        k, y, _ = rows[int(round(i))]
        s = 1 - 2 * c
        p, _ = bow(-s, JAW_X * k, JAW_Z * (k * .8 + .2 * k * k) * 1.0, 0)
        brow = 1.5 * math.exp(-((abs(s) - .34) / .13) ** 2) * (1 if .3 < k < .9 else .2)
        nose = 1.4 * math.exp(-(s / .16) ** 2) * (1 if k > .8 else 0)
        return p + (0, y * (1 - .28 * abs(s) ** 2) + brow + lip(s) * .5, -nose)
    m.flap('hide', rib(5, 15, crest), '@hide')
    m.flap('roof', rib(4, 11, lambda r, c: bow(2 * c - 1, JAW_X * (.12 + .8 * r), JAW_Z * (.12 + .8 * r), 6.4 - 4.2 * r * r)[0]), '@palate', flip=True)
    for e in (-1, 1):                                                                           # eyes under the brow: half shut, they look at what is in the mouth
        c = (1 + e * .40) / 2
        a, b, d = (crest(r, c + q) for r, q in ((.5, 0), (.75, .05), (.75, -.05)))
        out = unit(np.cross(b - d, a - (b + d) / 2))
        out = out if out[2] < 0 else -out
        m.panel(f'eye{e}', a * .55 + (b + d) * .225 + out * .3, a - (b + d) / 2 + V((-e * .8, 0, 0)), out, 4.8, 2.4, ('@slit', 0, 0, 1, 1) if e < 0 else ('@slit', 1, 0, 0, 1))
    fr = []
    for s in (-.86, -.72, -.59, -.46, -.33, -.2, -.075, .05, .175, .31, .44, .57, .7, .84):
        p, out = bow(s, JAW_X * 1.0, JAW_Z * 1.0, 1.0 + lip(s))
        fr.append((p, (0, -1, 0), out, s))
    size = lambda s: 4.4 - 1.7 * abs(s) + (4.2 if .27 < abs(s) < .38 else 0) - (1.3 if abs(s) < .1 else 0)
    rnd = np.random.RandomState(seed)
    for i, (p, way, out, s) in enumerate(fr):
        k = 1 + (rnd.rand() - .5) * .34
        long = size(s) * k * (.45 if i == 10 else 1)
        m.fang(f'up{i}', p, V(way) + out * .16 + V(((rnd.rand() - .5) * .3, 0, 0)), long, 2.5 if long > 6 else 1.9 + rnd.rand() * .5, '@fang_old' if i in (4, 10) else '@fang',
               -out * long * .16, spin=math.degrees(math.atan2(out[0], -out[2])))
    for i, s in enumerate(np.linspace(-.62, .62, 9)):                                           # a second row behind it
        p, out = bow(s, JAW_X * .74, JAW_Z * .76, 2.6 + lip(s))
        m.fang(f'in{i}', p, (0, -1, 0), 2.0 + rnd.rand() * 1.2, 1.3, '@fang_old', -out * .5, 1)


def lower_jaw(m, seed=5):
    dip = lambda s: .9 * (1 - s * s) * .5 - 1.4 * abs(s) ** 3
    line = [bow(s, JAW_X * .95, JAW_Z * .95, -1.6 + dip(s)) for s in np.linspace(-1, 1, 15)]
    m.tube('chin_gum', [p for p, _ in line], lambda t: 1.6 - .9 * abs(2 * t - 1) ** 3, '@lip', 7, squash=.85)
    rows = ((1.05, -2.2), (.9, -4.6), (.62, -6.2), (.25, -6.8))

    def chin(r, c):
        k, y = rows[int(round(r * 3))]
        s = 2 * c - 1
        return bow(s, JAW_X * k, JAW_Z * k * .98, y * (1 - .35 * s * s) + dip(s) * .5)[0]
    m.flap('chin', rib(4, 15, chin), lambda r, c: ('@hide', c / 14, 1 - r / 3 * .72, (c + 1) / 14, 1 - (r + 1) / 3 * .72))
    m.flap('floor', rib(4, 11, lambda r, c: bow(1 - 2 * c, JAW_X * (.12 + .78 * r), JAW_Z * (.12 + .78 * r), -4.6 + 2.6 * r * r)[0]), '@palate', flip=True)
    rnd = np.random.RandomState(seed)
    for i, s in enumerate((-.8, -.655, -.52, -.4, -.27, -.13, -.005, .12, .25, .385, .51, .64, .78)):
        p, out = bow(s, JAW_X * .9, JAW_Z * .9, -1.0 + dip(s))
        long = (3.7 - 1.5 * abs(s) + (3.2 if .23 < abs(s) < .28 else 0)) * (1 + (rnd.rand() - .5) * .34) * (.4 if i == 3 else 1)
        m.fang(f'low{i}', p, V((0, 1, 0)) + out * .12 + V(((rnd.rand() - .5) * .3, 0, 0)), long, 2.3 if long > 5 else 1.8 + rnd.rand() * .4, '@fang_old' if i in (3, 8) else '@fang',
               -out * long * .1, spin=math.degrees(math.atan2(out[0], -out[2])))


def gape(m, top, low):
    """What is between the two jaws: skin stretched at the corners, and the dark. The dark has no back: whoever looks out of the mouth sees past it."""
    at = lambda t, s, y, k: (t @ V((*bow(s, JAW_X * k, JAW_Z * k, y)[0], 1)))[:3]
    for e in (-1, 1):
        for i, (a, b) in enumerate(((.74, .86), (.86, .98))):
            q = [at(top, e * a, 2.2, .96), at(top, e * b, 2.6, .96), at(low, e * a, -1.8, .92), at(low, e * b, -2.2, .92)]
            up, side = (q[0] + q[1] - q[2] - q[3]) / 2, (q[1] + q[3] - q[0] - q[2]) / 2
            part = ('@cheek', i * .5, 0, i * .5 + .5, 1)
            m.panel(f'cheek{e}{i}', sum(q) / 4, up, np.cross(side, up), float(np.linalg.norm(side)) * 1.1, float(np.linalg.norm(up)), part, part)
    a, b = at(top, 0, 5.5, .25), at(low, 0, -4.5, .25)
    m.panel('dark', (a + b) / 2, a - b, (0, 0, -1), JAW_X * 2.15, float(np.linalg.norm(a - b)) * 1.12, '@maw_dark')


@model
def jaws():
    def build(m, f):
        open_ = (0, 17, 36, 55, 74)[f]
        top, low = (place((0, 0, 0), about=(0, 0, HINGE), x=open_ * k) @ place((0, y, 0)) for k, y in ((.58, 1.5), (-.42, -1.5)))
        with m.turned(top):
            upper_jaw(m)
        with m.turned(low):
            lower_jaw(m)
        gape(m, top, low)
    return frames('great jaws opening to the front: teeth of old bone, a hide of darkness with thunder lines of copper that goes up in smoke. 17 wide, 20 long. 0 shut, 4 wide. .frames(5).smooth(). Pivot 8,0,8 = the middle of the bite.', 5, build)


# ------------------------------------------------------------------ the round mouth in the ground

@model
def maw_ring():
    def build(m, f):
        t = f / 4
        for ring, (n, r0, long, w, low) in enumerate(((17, 13.4, 10.4, 3.0, .4), (13, 10.0, 7.2, 2.4, -1.2), (10, 6.8, 5.0, 1.9, -2.8))):
            rnd = np.random.RandomState(20 + ring)
            for i in range(n):
                a = TAU * (i + ring * .37) / n + (rnd.rand() - .5) * .12
                out = V((-math.sin(a), 0, -math.cos(a)))
                k = 1 + (rnd.rand() - .5) * .42
                lean = math.radians((-64 + 86 * t) + (rnd.rand() - .5) * 16 * (.4 + t * .6) + ring * -5)     # inward over the middle .. outward
                r = r0 * (.80 + .20 * t)
                way = out * math.sin(lean) + V((0, math.cos(lean), 0))
                m.fang(f'r{ring}_{i}', out * r + V((0, low, 0)), way, long * k * (.45 if (ring, i) == (0, 11) else 1), w * (.9 + rnd.rand() * .25),
                       '@fang_old' if rnd.rand() < .22 else '@fang', -out * long * k * .2 * (1 - .4 * t) + V((0, .5, 0)), spin=math.degrees(a))
        for k, (r, y, fat) in enumerate(((14.4, .3, 1.7), (11.4, -.7, 1.35), (8.2, -2.2, 1.1))):                                 # lips between the rows
            q = r * (.80 + .20 * t)
            pts = [around_(a, q * (1 + .035 * math.sin(a * 5 + k)), y) for a in np.linspace(0, TAU, 21)]
            m.tube(f'lip{k}', pts, fat, '@lip', 6, squash=.7, ends=False)
        m.panel('dark', (0, -2.4 + .4 * t, 0), (0, 0, -1), (0, 1, 0), 24, 24, '@maw_dark')
        m.panel('shade', (0, .06, 0), (0, 0, -1), (0, 1, 0), 40, 40, '@shade')
    return frames('a round mouth in the ground, three rows of teeth round the dark, 30 wide. 0 shut, 4 wide open. .frames(5).smooth(). Pivot 8,0,8', 5, build)


def around_(a, r, y):
    return V((-r * math.sin(a), y, -r * math.cos(a)))


@model
def maw_hole():
    m = Thing('the dark behind the teeth, a standing disc 1 block wide that has no back. Pivot 8,8,8')
    m.panel('dark', (0, 8, 0), (0, 1, 0), (0, 0, -1), 16, 16, '@maw_dark')
    return m


@model
def maw_floor():
    m = Thing('the dark behind the teeth, lying on the ground, 1 block wide')
    m.panel('dark', (0, .1, 0), (0, 0, -1), (0, 1, 0), 16, 16, '@maw_dark')
    return m


@model
def tooth():
    m = Thing('one great tooth out of the ground, bent to the front, 1 block high, with the gum it comes from. For rings of any size')
    m.fang('tooth', (0, -.6, 2.4), (0, 1, 0), 16.6, 6.4, '@fang', (0, 0, -4.6), 4, thick=.82)
    m.fang('small', (4.0, -.4, 2.6), (.16, 1, 0), 5.4, 2.6, '@fang_old', (0, 0, -1.2), 2)
    m.fang('stump', (-3.8, -.4, 2.0), (-.2, 1, 0), 4.0, 2.4, '@fang_old', (0, 0, -.8), 2)
    pts = [(x, .35 + .25 * math.sin(x * 1.3), 2.2 + .5 * math.cos(x * .5)) for x in np.linspace(-6.4, 6.4, 8)]
    m.tube('gum', pts, lambda t: .5 + 1.6 * math.sin(math.pi * t) ** .6, '@lip', 6, squash=.8)
    return m


# ------------------------------------------------------------------ the sign of it all

@model
def taotie():
    def build(m, f):
        wide = (.04, .6, 1.0)[f]
        T = '@bronze_tube'

        def skin(r, c):
            x, y = (1 - 2 * c) * 12.6, 19.0 - 13.6 * r
            z = 1.6 - 3.4 * (1 - (x / 13.4) ** 2)
            z -= 1.5 * math.exp(-(((abs(x) - 5.8) / 3.6) ** 2 + ((y - 7.6) / 2.4) ** 2)) - 1.2 * math.exp(-(((abs(x) - 6.0) / 3.4) ** 2 + ((y - 12.4) / 2.2) ** 2))      # cheeks out, the hollows of the eyes in
            return V((x, y, z))
        m.flap('face', rib(9, 13, skin), '@bronze_face', back='bronze_dark')
        for i in range(5):                                                                                         # the flange down its middle, in steps like cast bronze
            y1, y0 = 22.4 - i * 3.1, 22.4 - (i + 1) * 3.1 + .5
            m.slab(f'ridge{i}', (0, y1, -2.4 - .2 * i), (0, y0, -2.6 - .2 * i), 1.5, 2.4 - .25 * (i % 2), (0, 0, -1), 'copper', 'bronze_dark')
        m.fang('crest', (0, 21.4, -1.0), (0, 1, .1), 5.4, 3.4, '@bronze_leaf', parts=2, thick=.55)
        for e in (-1, 1):
            m.fang(f'leaf{e}', (e * 1.7, 21.0, -.9), (e * .55, 1, .1), 4.4, 2.6, '@bronze_leaf', (e * .6, -.6, 0), 2, thick=.55)
            nose = [(e * a, b, c) for a, b, c in ((.5, 9.4, -3.4), (1.7, 7.5, -4.3), (3.4, 7.0, -4.2), (4.2, 8.2, -3.7), (3.3, 9.0, -3.6), (2.6, 8.4, -3.8))]
            m.tube(f'nose{e}', nose, lambda t: 1.1 - .6 * t, T, 6)
            horn = [(e * a, b, c) for a, b, c in ((1.6, 17.2, -2.2), (3.6, 20.2, -2.2), (7.4, 22.6, -1.6), (11.6, 23.0, -.6), (15.2, 21.0, .5), (16.2, 17.6, 1.0), (14.4, 15.4, .8), (11.9, 16.0, .2), (11.2, 18.1, 0), (12.6, 19.4, .1), (13.9, 18.4, .3))]
            m.tube(f'horn{e}', horn, lambda t: .5 + 2.0 * (1 - t) ** .8 * (.55 + .9 * math.sin(math.pi * min(1, t * 1.5 + .25)) ** 2), T, 8, squash=.8)
            brow = [(e * a, b, c) for a, b, c in ((.9, 13.0, -3.5), (2.6, 15.4, -3.8), (5.6, 16.4, -3.5), (8.8, 15.6, -2.6), (11.0, 13.4, -1.4), (13.2, 13.4, -.2), (14.2, 14.8, .4))]
            m.tube(f'brow{e}', brow, lambda t: .35 + 1.25 * math.sin(math.pi * min(1, t * 1.05 + .1)) ** .8, T, 7, squash=.9)
            with m.turned(place((e * 5.9, 12.0, -2.75), y=-e * 20, z=-e * 13)):                                    # an almond that opens between two lids
                m.panel(f'pit{e}', (0, 0, .5), (0, 1, 0), (0, 0, -1), 6.0, 3.2 * wide + .4, 'pitch')
                m.panel(f'eye{e}', (0, 0, -.35), (0, 1, 0), (0, 0, -1), 7.6, 4.7 * wide, ('@slit', 0, 0, 1, 1) if e < 0 else ('@slit', 1, 0, 0, 1))
                for k, up in (('top', 1), ('low', -1)):
                    lid_ = [(x, up * (2.5 * wide * (1 - abs(x / 4.0) ** 1.9)) + up * .3 - e * -.0, -.7 - .9 * (1 - (x / 4) ** 2)) for x in np.linspace(-4.2, 4.2, 7)]
                    m.tube(f'{k}{e}', lid_, lambda t: .35 + .45 * math.sin(math.pi * t), 'copper', 5)
            jaw = [(e * a, b, c) for a, b, c in ((.0, 6.0, -4.0), (3.0, 5.3, -4.0), (6.4, 5.6, -3.5), (9.6, 6.6, -2.4), (12.4, 6.2, -1.2), (13.6, 3.6, -.8), (11.8, 1.8, -1.0), (10.0, 2.8, -1.4), (10.8, 4.0, -1.4))]
            m.tube(f'lip{e}', jaw, lambda t: 1.6 - 1.05 * t, T, 7)                                                 # the upper lip runs out into a hook on each side
            for i, (x, y, l, w) in enumerate(((1.0, 5.2, 3.8, 1.9), (2.9, 4.9, 3.2, 1.9), (5.1, 5.0, 8.4, 2.7), (7.2, 5.4, 3.8, 1.8), (8.9, 5.9, 2.8, 1.5))):
                m.fang(f'tooth{e}{i}', (e * x, y, -3.8 + .1 * x), (e * .06, -1, -.05), l * (1.08 if (i + e) % 2 else .9), w, '@fang_old' if (e, i) in ((1, 1), (-1, 3)) else '@fang',
                       (-e * l * .14 if i == 2 else 0, 0, l * .12), 2)
            ear = [(e * a, b, c) for a, b, c in ((12.2, 11.4, .2), (15.4, 12.4, .8), (17.2, 10.4, 1.2), (15.6, 8.4, 1.0), (14.2, 9.6, .8))]
            m.tube(f'ear{e}', ear, lambda t: 1.3 - .8 * t, T, 6, squash=.7)
    return frames('the mask of the old bronzes: two eyes over a mouth without a lower jaw, 34 wide, 27 high. 0 its eyes shut, 1 half open, 2 wide. .frames(3).smooth(). Pivot 8,12,8', 3, build)


# ------------------------------------------------------------------ what is in the Stomach

@model
def sheen_ball():
    m = Thing('a drop of every colour at once, 10 wide. Pivot 8,8,8')
    ball(m, 'ball', (0, 8, 0), 5.0, '@sheen_skin', 10, 6)
    return m


@model
def sheen_ring():
    m = Thing('a flat ring of oil on water, 1 block wide: grow it by scale')
    m.panel('ring', (0, .1, 0), (0, 0, -1), (0, 1, 0), 16, 16, '@sheen_ring', ('@sheen_ring', 1, 0, 0, 1))
    return m


@model
def sheen_drop():
    def build(m, f):
        k = (0, .16, -.12)[f]
        rows = [(.25, 13.4 + 3 * k), (1.3 - k, 11.2 + k), (2.6, 8.6), (3.4 + 2 * k, 6.2), (3.1 + 2 * k, 4.0), (1.5 + k, 2.6 - k)]
        lathe(m, 'drop', rows, '@sheen_skin', 9)
        lid(m, 'under', (0, 2.6 - k, 0), 1.5, ('@sheen_skin', .3, .8, .5, 1), (0, -1, 0), 9)
    return frames('a falling drop of every colour, 11 high; it wobbles. .frames(3).smooth(). Pivot 8,8,8', 3, build)


@model
def streak():
    m = Thing('what is being swallowed: a comet 2 blocks long, its head up. White: tint it. .unshaded().seeThrough(). For modelAlong, pivot 8,8,8')
    ball(m, 'head', (0, 20, 0), 2.1, '@glimmer', 7, 4, tall=1.35)
    for i in range(3):
        a = math.pi * i / 3
        n = (math.cos(a), 0, math.sin(a))
        m.panel(f'tail{i}', (0, 4, 0), (0, 1, 0), n, 5.4, 36, '@tail_light', '@tail_light')
    return m
