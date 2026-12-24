"""The True Name, the ear that listens and the Voice of the Heart (EverlastingFxHearts), with what only they are painted with.

    name_mouth      a black mouth, 5 frames: shut to wide open; inside a throat of writing
    name_sign_0-3   what the name looks like: symbols nobody can read
    name_tear       a tear in the picture, 4 frames: shut to wide
    torn_person     the picture of a person in strips, 4 frames: whole, and more and more torn; torn_beast: of anything else
    ear_vast        an ear made of writing, a door for an earring
    heart_voice     a heart of ink with a mouth in it, 4 frames: at rest, a beat, speaking, a beat while speaking
    heart_door      an upright mouth as large as a person, 4 frames: shut to open
"""
import math

import numpy as np

import textures_highest  # noqa: F401
from creatures import frames
from emblems import glyph, script
from highest import model, named
from kit import Over, Thing, art, oval, place, plate
from models import _lips
from textures import Ink, Plate, blur, grid, picture, ramp, soft_noise
from textures_higher import on

V = np.array
TAU = math.tau


# ------------------------------------------------------------------ what they are painted with

@plate
def lips_black():
    """Down = from the outer edge of a lip over its crest to the inside: black, with a cold shine."""
    w, h = 96, 24
    u, v = grid(w, h)
    crease = .5 + .5 * np.cos(TAU * (u * 25 + .3 * np.sin(u * 37)))
    crown = np.exp(-((v - .38) / .17) ** 2) * (.55 + .45 * (1 - np.abs(u - .5) * 2))
    c = ramp(.08 + crown * .8 - crease * .2 * np.clip(1.1 - np.abs(v - .4) * 2, 0, 1) + (soft_noise(w, h, 7, 81) - .5) * .2, '020106', '0E0A1E', '2B2150', '7A66C8', 'F0EAFF')
    c = on(c, 'CDBBFF', np.exp(-((v - .06) / .06) ** 2) * .75)                               # light catches its edge, or nobody would see it at night
    return picture(on(c, '000000', np.clip((v - .74) * 7, 0, 1)), np.ones((h, w)))


@plate
def name_throat():
    """Round = across, down = into the depth: writing goes down in it and gets dark."""
    p = Plate(64, 24, 3)
    m = np.zeros((p.H, p.W))
    for k, y in enumerate((3.4, 8.6, 13.4, 17.6, 21)):
        m = np.maximum(m, p.mask(lambda i: script(i, 0, y, 64, .42 - k * .055, 520 + k, 1.7)) * (1 - k * .17))
    u, v = grid(p.W, p.H)
    c = ramp(soft_noise(p.W, p.H, 12, 82) * .5 * (1 - v), '010003', '0B0716', '1E1540')
    c = on(on(c, '6D59BC', blur(m, 1.6) * .5), 'EDE6FF', m * (1 - v * .55))
    return picture(c, np.ones((p.H, p.W)))


@plate
def name_static():
    """Where the picture is broken: black, white strips, and pieces of letters. 20 x 34 units."""
    w, h = 80, 136
    rnd = np.random.RandomState(83)
    ink = Ink(w, h, units=(20, 34))
    for k, (g, x, y, s, a) in enumerate(((6, 6, 5, 1.0, 20), (14, 13.5, 11, 1.2, -35), (3, 5.5, 18, 1.1, 80), (10, 14, 24, 1.1, 10), (12, 6.5, 30, .9, -20))):
        glyph(ink, g, x, y, s, 1.7, a)
    m = ink.mask.copy()
    y = 0
    while y < h:                                                                             # every few rows slip to one side
        n = rnd.randint(2, 7)
        m[y:y + n] = np.roll(m[y:y + n], rnd.randint(-14, 15), 1)
        y += n
    c = np.broadcast_to(art.rgb('060410'), (h, w, 3)).copy()
    c = on(c, '2B2160', soft_noise(w, h, 9, 84) * .6)
    c = on(c, 'F6F2FF', m)
    dash = np.zeros((h, w))
    for _ in range(46):
        y, x, n = rnd.randint(h), rnd.randint(w), rnd.randint(5, 26)
        dash[y, x:x + n] = rnd.rand() * .8 + .2
    c = on(c, 'CDBBFF', dash)
    return picture(c, np.ones((h, w)))


@plate
def tear_void():
    """What is behind the picture. 24 x 66 units: nothing, and in it very small and very far away somebody's writing."""
    w, h = 96, 264
    i = Ink(w, h, units=(24, 66))
    for k in range(15):
        script(i, 1, 2.6 + k * 4.4, 22, .17, 540 + k, 1.7)
    u, v = grid(w, h)
    c = ramp(soft_noise(w, h, 22, 85) * .55, '000000', '07040F', '1A1238', '4B3B8F')
    c = on(c, '8A76D8', i.mask * .55 * soft_noise(w, h, 18, 86))
    return picture(on(c, 'FFF1C9', np.exp(-(((u - .5) / .06) ** 2 + ((v - .45) / .16) ** 2)) * .55), np.ones((h, w)))


def _sign(n, letters):
    """Letters written over each other and through each other, black with a white edge; then the picture slipped."""
    def made():
        s = 36
        ink = Ink(s, s, units=(18, 18))
        for g, x, y, k, a in letters:
            glyph(ink, g, x, y, k, 1.9, a)
        m = ink.mask > .42
        for y0, y1, by in ((s // 4 + n, s // 4 + n + 3, 3), (s // 2 + n * 2, s // 2 + n * 2 + 4, -4), (s - 9 + n, s - 7 + n, 2)):
            m[y0:y1] = np.roll(m[y0:y1], by, 1)
        near = blur(m.astype(float), .8) > .12
        shine = np.clip((V(m, float) - np.roll(m, 1, 0)), 0, 1)
        c = np.broadcast_to(art.rgb('FFFFFF'), (s, s, 3)).copy()
        c = on(c, '0A0716', m.astype(float))
        return picture(on(c, '6D59BC', shine * m * .8), near.astype(float))
    made.__name__ = f'name_glyph_{n}'
    plate(made)

    def build():
        m = Thing('a symbol nobody can read, 20 units wide, 3 thick, its face to the front. Unshaded. Pivot 8,8,8 = its middle')
        m.relief('sign', f'@name_glyph_{n}', (0, 8, 0), 20, 3)
        return m
    named(f'name_sign_{n}', build)


for _n, _letters in enumerate((((5, 7, 8, 1.35, 0), (14, 11, 10, 1.3, 95)), ((4, 9, 9, 1.4, 180), (15, 9, 9, 1.5, 40)), ((2, 9, 6, 1.5, 0), (8, 9, 11, 1.3, 140), (13, 5, 12, .8, 20)), ((11, 8, 9, 1.4, -30), (0, 11, 9, 1.4, 160)))):
    _sign(_n, _letters)


@plate
def ear_script():
    """The skin of the ear: dim writing on the night. 6 x 48 units, running up."""
    from PIL import Image
    p = Plate(48, 6, 4)
    p.raise_(lambda i: i.poly([(0, .2), (48, .2), (48, 5.8), (0, 5.8)]), 1.6, 1.4)
    m = p.mask(lambda i: script(i, .4, 3, 47.2, .4, 560, 1.8))
    p.light(blur(m, 1.4), '6D59BC', .5)
    p.light(m, 'CDBBFF', .92)
    return p.paint('0E0A22', '241B50', '453684', '7A66C8', seed=87, rough=.3).transpose(Image.ROTATE_90)


@plate
def heart_ink():
    """A heart of ink: 26 x 24 units; light runs in its veins."""
    w, h = 104, 96
    u, v = grid(w, h)
    i = Ink(w, h, units=(26, 24))
    for pts, k in (([(13, 23), (11, 16), (5, 12), (3, 6)], .7), ([(13, 23), (15, 17), (21, 13), (23, 6)], .7), ([(11, 16), (12, 9), (9, 3)], .5), ([(15, 17), (15, 10), (18, 4)], .5), ([(5, 12), (2, 12)], .35), ([(21, 13), (24, 12.4)], .35), ([(12, 9), (15, 6)], .35)):
        i.curve(pts, k)
    c = ramp(.5 + (.42 - v) * .5 + np.exp(-(((u - .3) / .14) ** 2 + ((v - .24) / .14) ** 2)) * .35 + (soft_noise(w, h, 10, 88) - .5) * .4, '160E38', '33256E', '5C48AE', 'A78BFA', 'EDE6FF')
    c = on(on(c, 'A78BFA', blur(i.mask, 2.4) * .55), 'FFF1C9', i.mask)
    return picture(c, np.ones((h, w)))


# ------------------------------------------------------------------ the True Name

@model
def name_mouth():
    def build(m, f):
        o = (.02, 1.7, 3.7, 6.0, 8.2)[f]
        wide = 8.6 - o * .24
        with m.turned(place((0, 8, 0))):
            _lips(m, wide, o, 0, 1.35, '@lips_black', 14)
            rows = [[(wide * k * x, max(o, .05) * k * y, z) for x, y in ((math.cos(a), math.sin(a)) for a in np.linspace(0, TAU, 14, endpoint=False))] for k, z in ((.97, -.2), (.84, 2.4), (.62, 5.2), (.36, 7.6))]
            m.skin('throat', rows, '@name_throat', back=True, fit=.9)
            m.stand('end', 'black', (0, 0, 7.7), wide * .74, max(.06, o * .74))
            m.stand('eye', 'soul', (0, 0, 7.6), .5, max(.02, o * .34), both=False)            # there is somebody at the bottom of it
    return frames('a black mouth, 17 units wide, its front to the front, a throat of writing 8 units deep. Pivot 8,8,8. 0 shut, 4 wide open. .frames(5).smooth()', 5, build)


@model
def name_tear():
    def build(m, f):
        m.flip = True
        rnd = np.random.RandomState(31)
        n, high = 20, 64.0
        h = high / n
        look = Over('@tear_void', -12, 12, 0, 66)
        x = 0.0
        for k in range(n):
            x = x * .5 + (rnd.rand() - .5) * 9
            env = math.sin(math.pi * (k + .6) / (n + .2)) ** .7
            left, right = (rnd.rand() * .7 + .5) * env * (0, 2.0, 5.6, 8.8)[f] + .02, (rnd.rand() * .7 + .5) * env * (0, 2.0, 5.6, 8.8)[f] + .02
            y0, y1 = k * h, (k + 1) * h - .04
            m.brick(f'gap{k}', (max(-11.9, x - left), y0, -.2), (min(11.9, x + right), y1, .2), look, skip=('up', 'down', 'east', 'west'))
            edge = .14 + .5 * env * min(1, f)
            m.brick(f'west{k}', (x - left - edge, y0, -.4), (x - left, y1, .4), 'lilac')              # the two halves of the picture do not fit any more
            m.brick(f'east{k}', (x + right, y0, -.4), (x + right + edge, y1, .4), 'light_voice')
            slip = (rnd.rand() - .3) * 16 * f / 3
            if k % 3 == 1 and slip > 0:
                m.brick(f'slip{k}', (x + right, y0 + h * .3, -.3), (x + right + .02 + slip, y0 + h * .55, .3), 'light_voice')
            elif k % 3 == 1:
                m.brick(f'slip{k}', (x - left - .02 + slip, y0 + h * .3, -.3), (x - left, y0 + h * .55, .3), 'lilac')
    return frames('a tear in the picture, 64 units high, up to 24 wide, standing, to be turned to whoever looks. Unshaded. 0 shut, 3 wide. .frames(4)', 4, build)


def _torn(says, rows, widths, top):
    """rows: heights; widths(y): half width and half depth there."""
    def build(m, f):
        rnd = np.random.RandomState(37)
        for k, (y0, y1) in enumerate(zip(rows, rows[1:])):
            w, d = widths((y0 + y1) / 2)
            side = 1 if k % 2 else -1
            dx = side * (0, 1.6, 4.6, 12)[f] * (.35 + rnd.rand()) * (1 if rnd.rand() < .8 else -1)
            dz = (0, .3, 1.2, 3)[f] * (rnd.rand() - .5)
            y0, y1 = y0 + .02, y1 - (.02, .3, .8, 1.3)[f] * (y1 - y0) / 2.4
            look = Over('@name_static', -10, 10, 0, top)
            m.brick(f'strip{k}', (dx - w - .35, y0, dz - d - .35), (dx + w + .35, y1, dz + d + .35), look)
            if k % 2:
                m.brick(f'ghost{k}', (dx * -1.3 - w * .8, y0 + .2, d * .4), (dx * -1.3 + w * .8, y0 + .6, d * .4 + .3), 'lilac' if k % 4 == 1 else 'light_voice')
    return frames(says, 4, build)


@model
def torn_person():
    return _torn('a person as the picture shows them when it tears: 32 units high, black and white strips. Unshaded. 0 whole, 3 in pieces. .frames(4). Pivot 8,0,8',
                 (0, 2.6, 5, 7.4, 9.8, 12, 14.4, 16.8, 19.2, 21.6, 24, 26.6, 29.4, 32), lambda y: (4, 2) if y < 12 else (8, 2) if y < 24 else (4, 4), 33)


@model
def torn_beast():
    return _torn('the same of anything that is no person: 16 units wide, high and deep, to be stretched. Unshaded. 0 whole, 3 in pieces. .frames(4). Pivot 8,0,8',
                 tuple(16 * k / 9 for k in range(10)), lambda y: (7.6, 7.6) if y > 5 else (6, 7), 17)


# ------------------------------------------------------------------ it listens

@model
def ear_vast():
    m = Thing('an ear of writing, 24 units wide and 42 high, its outside to the front, a little door hangs from its lobe. Pivot 8,20,8')
    sm = lambda pts, n: [(-x, y, z) for x, y, z in ((*p[:2], p[2] if len(p) > 2 else 0) for p in (lambda q: q[::max(1, len(q) // n)] + [q[-1]])(art.smooth([V(p, float) for p in pts], 8)))]
    skin = lambda t: ('@ear_script', 0, max(0, .92 - t * .9), 1, min(1, 1 - t * .9))
    helix = [(3, 19.5, -1), (-2.5, 18.5, -1.6), (-7, 22, -1.2), (-8.4, 29, -1), (-5, 36, -1), (2, 40, -1), (9.4, 37.4, -1), (13, 30, -1), (12, 21, -.8), (8.4, 13, -.4), (5.6, 6, 0), (1.6, 1.6, 0), (-3, 2.6, 0), (-5, 7.6, 0), (-6, 12, 0)]
    m.arch('helix', sm(helix, 26), lambda t: 3.4 + 1.2 * math.sin(math.pi * t) + (2.4 if .72 < t < .93 else 0), 3.4, skin, edge='violet')
    anti = [(-1.4, 33, .6), (4, 33.4, .4), (7.6, 29, .2), (7.2, 22, 0), (4.6, 15, 0), (.4, 11, 0), (-3.4, 11.4, 0)]
    m.arch('anti', sm(anti, 13), lambda t: 2.0 + 1.0 * t, 2.8, skin, edge='violet')
    m.arch('fork', sm([(-3, 28.6, .8), (2.4, 29.4, .6), (6.6, 26, .3)], 4), 1.8, 2.2, skin, edge='violet')
    m.arch('tragus', sm([(-6.8, 20, -.4), (-3.4, 17.4, -1.2), (-3.2, 14.4, -1.2), (-6.2, 12, -.4)], 5), 2.8, 3.0, skin, edge='violet')
    for k, (rx, ry, z, look) in enumerate(((5.4, 6.4, 1.4, 'indigo'), (4.0, 5.0, 1.1, 'night'), (2.6, 3.4, .8, 'black'))):                            # it goes in, and in
        for i in range(5):
            y = -ry + (i + .5) * 2 * ry / 5
            w = rx * math.sqrt(max(.05, 1 - (y / ry) ** 2))
            m.brick(f'deep{k}{i}', (1.6 - w, 17.2 + y - ry / 5, z), (1.6 + w, 17.2 + y + ry / 5, z + .5), look)
    for i in range(9):                                                                      # what is between: hollow skin
        y = 9 + 29 * (i + .5) / 9
        mid, w = -2.4 + (.9 if y < 16 else 0), 10.2 * math.sqrt(max(.1, 1 - ((y - 26) / 18.5) ** 2))
        m.brick(f'shell{i}', (mid - w, y - 1.62, 1.9), (mid + w, y + 1.62, 2.5), 'indigo')
    m.arch('hook', oval(1.5, 1.8, -120, 130, 6, -1.6, -1.2, 0), .5, .5, 'gold')
    with m.turned(place((-1.6, -9.6, 0))):
        m.arch('frame', [(2.7, 0, 0), (2.7, 4.2, 0), (1.6, 6.2, 0), (0, 7.0, 0), (-1.6, 6.2, 0), (-2.7, 4.2, 0), (-2.7, 0, 0)], .9, 1.3, 'gold')
        m.brick('door', (-2.4, 0, -.3), (2.4, 4.6, .3), 'indigo')
        m.brick('door2', (-1.5, 4.5, -.3), (1.5, 6.1, .3), 'indigo')
        m.panel('sign', (0, 2.9, -.36), (0, 1, 0), (0, 0, -1), 3.6, 3.4, '@mouth_dark')
        m.brick('sill', (-3.6, -.7, -.9), (3.6, .1, .9), 'gold')
    return m


# ------------------------------------------------------------------ in the heart

def _heart(x, y):
    """How thick a heart is at (x, y), 0 outside; it is about 2.3 wide and high."""
    a = x * x + y * y - 1
    f = a ** 3 - x * x * y ** 3
    return max(0.0, -f) ** .28 if f < 0 else 0


@model
def heart_voice():
    def build(m, f):
        o = (.02, 1.1, 2.0, 3.2)[f]
        big = (1, 1.13, 1.02, 1.17)[f]
        n, u = 11, 2.0
        with m.turned(place((0, 8, 0))):
            for r in range(n):
                y = (r - (n - 1) / 2) * u
                cells = [_heart((c - 5.5) * u / 10.4, (y + 1.4) / 10.2) for c in range(12)]
                c = 0
                while c < 12:
                    deep = round(cells[c] * 3.6) / 3.6 * 5.2
                    c1 = c
                    while c1 < 12 and round(cells[c1] * 3.6) / 3.6 * 5.2 == deep:
                        c1 += 1
                    if deep > 0:
                        lo, hi = ((c - 6) * u * big, (y - u / 2) * big, -deep * big), ((c1 - 6) * u * big, (y + u / 2) * big, deep * big)
                        m.brick(f'cell{r}_{c}', lo, hi, Over('@heart_ink', -13 * big, 13 * big, -12 * big, 12 * big), {'up': 'lilac', 'down': 'indigo'})
                    c = c1
            for k, (x, y, l, a) in enumerate(((-2.4, 10, 5, 14), (2.0, 10.4, 4, -12), (5.2, 9.4, 3, -34))):              # where its pipes were cut
                with m.turned(place((x * big, y * big, 0), z=a)):
                    m.brick(f'pipe{k}', (-1.3, -1.5, -1.3), (1.3, l * .8, 1.3), 'violet', {'up': 'ink'})
            with m.turned(place((0, -1.0 * big, -6.6 * big))):
                _lips(m, 5.2 - o * .2, o, 0, .95, '@lips_sky', 9)
                m.stand('night', 'black', (0, 0, .5), 9.2 - o * .5, max(.1, o * 2.3), both=False)
    return frames('a heart of ink with a mouth in it, 24 units wide, its front to the front. 0 at rest, 1 a beat, 2 speaking, 3 a beat and speaking. .frames(4).smooth(). Pivot 8,8,8', 4, build)


class Named:
    """A Thing to which the same pieces are given a second time, under other names."""

    def __init__(self, m, before):
        self.m, self.before = m, before

    def skin(self, name, *a, **kw):
        self.m.skin(self.before + name, *a, **kw)


@model
def heart_door():
    def build(m, f):
        o = (.03, 2.4, 5.8, 8.6)[f]
        long = 18.4 - o * .22
        with m.turned(place((0, 18, 0))):
            with m.turned(place(z=90)):
                _lips(m, long, o, 0, 1.5, '@lips_sky', 14)
            with m.turned(place(y=180)), m.turned(place((0, 0, -2.3), z=90)):                 # it is open to both sides
                _lips(Named(m, 'back_'), long, o, 0, 1.5, '@lips_sky', 14)
            n = 11
            for i in range(n):
                y0, y1 = -long * .96 + 1.92 * long * i / n, -long * .96 + 1.92 * long * (i + 1) / n
                w = o * 1.1 * math.sqrt(max(.02, 1 - ((y0 + y1) / 2 / long) ** 2)) + .05
                m.brick(f'night{i}', (-w, y0, 1.0), (w, y1, 1.3), Over('@door_night', -14, 14, -20, 20), None, ('east', 'west', 'up', 'down'))
    return frames('an upright mouth, 36 units high, up to 24 wide, the night behind it. Unshaded. 0 shut, 3 open. .frames(4).smooth(). Pivot 8,0,8 = under it', 4, build)
