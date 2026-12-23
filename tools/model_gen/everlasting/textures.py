"""The materials (32 x 32, shared by all, 2 texture pixels a model pixel) and the plates (pictures) of the Everlasting models:
seven metals, light with a rim, and writing nobody can read. Colours and script come from emblems.py.
"""
import math

import numpy as np

from emblems import GATES, INDIGO, LILAC, NIGHT, RED_SCRIPT, SHAPES, VIOLET, VOICE, glyph, script, stroke
from emblems import mask as emblem_mask
from kit import CELL, art, material, plate

Ink, blur, edge, flat, glow, metal, picture, ramp, soft_noise, stack = (
    getattr(art, n) for n in ('Ink', 'blur', 'edge', 'flat', 'glow', 'metal', 'picture', 'ramp', 'soft_noise', 'stack'))

V, U = (np.mgrid[0:CELL, 0:CELL] + .5) / CELL


def grid(w, h=None):
    h = h or w
    v, u = np.mgrid[0:h, 0:w]
    return (u + .5) / w, (v + .5) / h


def noise(scale, seed):
    return soft_noise(CELL, CELL, scale, seed)


def solid(t, *colors, alpha=1.0):
    return picture(ramp(t, *colors), np.broadcast_to(alpha, t.shape).astype(float))


def mix(under, over, mask):
    return under * (1 - mask[..., None]) + over * mask[..., None]


# ------------------------------------------------------------------ materials

def brushed(seed, *colors, across=False, contrast=1.0):
    """Metal with a soft shine and fine strokes."""
    a, b = (V, U) if across else (U, V)
    shine = np.exp(-((a - .32) / .16) ** 2) * .34 + np.exp(-((a - .82) / .07) ** 2) * .14
    return solid(.34 + shine + (noise(9, seed) - .5) * .4 * contrast + (soft_noise(CELL, CELL, 1.4, seed + 1) - .5) * .16 * contrast, *colors)


def of(gate, *more):
    g = GATES[gate]
    return (g.dark, g.deep, g.mid, g.light, g.shine) + more


@material
def lead(seed):
    return brushed(seed, *of('lead')[:4], contrast=1.3)


@material
def lead_dark(seed):
    return solid(noise(7, seed) * .8, '171A20', '2B3038', '434A57')


@material
def tin(seed):
    return brushed(seed, 'A9627E', 'D98FAC', 'F1BFD0', 'FFF3F6')


@material
def tin_deep(seed):
    return solid(noise(7, seed) * .8 + .1, '5E2F44', '8F4E6A', 'C27C98')


@material
def stem(seed):
    """What Venus's flowers grow on."""
    return solid(noise(5, seed) * .6 + U * .3, '4A5E52', '7C9A80', 'B9D0AE')


@material
def bronze(seed):
    return brushed(seed, *of('bronze')[1:])


@material
def bronze_dark(seed):
    t = noise(6, seed)
    return picture(mix(ramp(t, '3E2413', '7E5327', '9A6B38'), ramp(t, '2F5A50', '5E9A86'), np.clip((noise(4, seed + 3) - .62) * 5, 0, .8)), np.ones_like(t))


@material
def iron(seed):
    return brushed(seed, '56818F', '86B4C4', 'BFE3EE', 'FFFFFF')


@material
def iron_deep(seed):
    return solid(noise(7, seed) * .8 + .1, '24414D', '3F6473', '6B97A6')


@material
def quicksilver(seed):
    """Liquid: hard bands of light and dark."""
    t = .5 + .5 * np.sin((V * 2.1 + noise(10, seed) * 1.1 + U * .6) * math.tau)
    return solid(t ** 1.3, '4E7C8C', '9FD0E0', 'E3F7FD', 'FFFFFF')


@material
def red(seed):
    return brushed(seed, '762620', 'A53E33', 'D4614B', 'FFC9A6')


@material
def red_dark(seed):
    return solid(noise(6, seed) * .85, '240A0A', '4F1814', '7E2A22')


@material
def steel(seed):
    return brushed(seed, '3A3D46', '646974', '9399A4', 'D7DBE0', contrast=1.5)


@material
def copper(seed):
    return brushed(seed, '6A3420', 'A3583A', 'D18A62', 'F6CBA6', contrast=1.4)


@material
def silver(seed):
    return brushed(seed, '7383A3', 'B4C2DC', 'E6EEFA', 'FFFFFF')


@material
def silver_deep(seed):
    return solid(noise(7, seed) * .8 + .1, '39435E', '5F6E90', '94A4C4')


@material
def gold(seed):
    return brushed(seed, 'B97F21', 'E0AB38', 'FAD673', 'FFFBE0')


@material
def gold_deep(seed):
    return solid(noise(7, seed) * .8 + .1, '6B4512', '94651A', 'C48D2A')


@material
def night(seed):
    return solid(noise(7, seed), '0B0914', '141026', '1F193C')


@material
def indigo(seed):
    return solid(noise(7, seed) * .9, '141029', INDIGO, '2C2559')


@material
def violet(seed):
    return brushed(seed, '2E2459', VIOLET, '6D59BC', 'A693E8')


@material
def lilac(seed):
    return brushed(seed, '8E7BD0', 'B4A0F2', LILAC, 'F3EDFF')


@material
def soul(seed):
    """The likeness that climbs the ladder."""
    return solid(noise(9, seed) * .5 + (1 - V) * .4 + .1, 'CDBBFF', 'E9E0FF', 'FFFFFF', alpha=.86)


@material
def voice(seed):
    return brushed(seed, 'E2BE7C', 'F6DDA4', VOICE, 'FFFFFF')


@material
def pale(seed):
    """The Formless Door's frame: nearly white, with nothing in it."""
    return solid(noise(9, seed) * .6 + (1 - V) * .3 + .1, 'BDB4E6', 'E6E1FA', 'FFFFFF')


def lit_glass(seed, dark, mid, light, inside, rim=1.0):
    """Light in the shape of a thing: brightest at its left and upper edge, thin inside."""
    e = np.maximum(np.exp(-U * CELL / 2.2), np.exp(-V * CELL / 2.2) * .8)
    return solid(e * .8 + noise(10, seed) * .3, dark, mid, light, alpha=np.clip(inside + e * rim + (noise(12, seed + 1) - .5) * .12, 0, 1))


@material
def light_lilac(seed):
    return lit_glass(seed, '9D86EA', LILAC, 'FFFFFF', .62)


@material
def light_voice(seed):
    return lit_glass(seed, 'F0C982', VOICE, 'FFFFFF', .7)


@material
def paper(seed):
    return solid(noise(9, seed) * .5 + noise(2, seed + 1) * .15 + .3, 'BFB3A2', 'E4DACA', 'FBF6EA')


@material
def paper_edge(seed):
    return solid(.4 + .5 * np.sin(V * 40) * .5, 'A79A88', 'CFC3B0', 'F0E7D8')


@material
def ink(seed):
    return solid(noise(6, seed), '0F0C1E', '1E1838', '342B63')


@material
def skin_drum(seed):
    r = np.hypot(U - .5, V - .5) * 2
    return solid(1 - r * .5 + (noise(6, seed) - .5) * .35, '8A5A44', 'C99A78', 'F0D4B4')


@material
def rope(seed):
    t = .5 + .5 * np.sin((U * 5 + V * 9) * math.tau)
    return solid(t * .8 + .1, '5C4630', '9A7B52', 'D4B88A')


# ------------------------------------------------------------------ embossed metal: a height drawn with inks, then lit

class Plate:
    """A picture of w x h units, S pixels a unit. raise_ and lower draw into its height; paint lights it."""

    def __init__(self, w, h, S=3):
        self.w, self.h, self.S = w, h, S
        self.W, self.H = int(round(w * S)), int(round(h * S))
        self.z, self.shape = np.zeros((self.H, self.W)), np.ones((self.H, self.W))
        self.over = []

    def ink(self):
        return Ink(self.W, self.H, units=(self.w, self.h), big=4)

    def mask(self, draw):
        i = self.ink()
        draw(i)
        return i.mask

    def raise_(self, draw, much=1.0, soft=1.0):
        m = self.mask(draw)
        self.z += much * (blur(m, soft) if soft else m)
        return m

    def level(self, draw, at=1.0):
        """Whatever was there is planed off: something new stands here."""
        m = self.mask(draw)
        self.z = self.z * (1 - m) + at * m
        return m

    def lower(self, draw, much=1.0, soft=.8):
        return self.raise_(draw, -much, soft)

    def color(self, mask, *colors, strength=1.0):
        self.over.append((mask * strength, colors))

    def light(self, mask, color, strength=1.0):
        self.over.append((mask * strength, color))

    def paint(self, *colors, seed=1, rough=.3, power=.62, fall=.18, grime=None):
        gy, gx = np.gradient(self.z)
        u, v = grid(self.W, self.H)
        deep = np.clip(blur((self.z - self.z.min()) / (np.ptp(self.z) + 1e-6), 5) - (self.z - self.z.min()) / (np.ptp(self.z) + 1e-6), 0, 1)
        n = soft_noise(self.W, self.H, 7 * self.S / 2, seed) * .6 + soft_noise(self.W, self.H, 1.6, seed + 1) * .4
        t = .47 + (gx + 1.25 * gy) * power + (n - .5) * rough + (.5 - v) * fall - deep * 1.1 + self.z * .06
        c = ramp(t, *colors)
        if grime:
            c = mix(c, ramp(t + .1, *grime), np.clip(deep * 5 - .15, 0, .85))
        for m, col in self.over:
            c = mix(c, ramp(t, *col) if isinstance(col, tuple) else np.broadcast_to(art.rgb(col), c.shape), np.clip(m, 0, 1))
        return picture(c, self.shape)


def rivets(i, pts, r=.7):
    for x, y in pts:
        i.dot(x, y, r)


def framed(p, x0, y0, x1, y1, w=1.4, much=1.4, sunk=.6):
    """A raised border and a sunk field within it."""
    p.raise_(lambda i: i.poly([(x0, y0), (x1, y0), (x1, y1), (x0, y1)]), much, .8)
    p.lower(lambda i: i.poly([(x0 + w, y0 + w), (x1 - w, y0 + w), (x1 - w, y1 - w), (x0 + w, y1 - w)]), much + sunk, .8)


def engraved(p, x, y, width, k, seed, color, nib=1.6, strength=.95):
    """A line of the script, cut into the metal and shining."""
    m = p.mask(lambda i: script(i, x, y, width, k, seed, nib))
    p.z -= .8 * blur(m, .5)
    p.light(blur(m, 1.6), color, .35)
    p.light(m, color, strength)


# ------------------------------------------------------------------ the gates. DOOR: the opening is 34 units wide and 48 high
DOOR_W, DOOR_H = 34, 48


def _seam(p, h=DOOR_H, x=17):
    p.lower(lambda i: i.line([(x, 0), (x, h)], .7), 1.6, .4)


@plate
def door_lead():
    """Slabs, rivets and a bell."""
    p = Plate(DOOR_W, DOOR_H)
    for n in range(5):
        y = .5 + n * 9.6
        for x0 in (.4, 17.4):
            p.raise_(lambda i: i.poly([(x0, y), (x0 + 16.2, y), (x0 + 16.2, y + 8.6), (x0, y + 8.6)]), 1.8, 1.1)
        p.raise_(lambda i: rivets(i, [(x, y + yy) for x in (2.2, 15, 19, 31.8) for yy in (1.9, 6.7)], .85), 1.5, .5)
    bell = [(17, 12.4), (20.4, 13.4), (22.6, 17), (23.6, 23), (24.6, 28.6), (27.4, 32.4), (6.6, 32.4), (9.4, 28.6), (10.4, 23), (11.4, 17), (13.6, 13.4)]
    p.level(lambda i: i.poly(bell), 1.6)
    m = p.raise_(lambda i: i.poly(bell), 3.4, 1.8)
    p.raise_(lambda i: i.line([(8, 31.4), (26, 31.4)], 1.6).line([(9.6, 27.6), (24.4, 27.6)], .9).line([(11.4, 17.4), (22.6, 17.4)], .8), 1.5, .5)
    p.raise_(lambda i: i.oval(17, 34.6, 2.2).oval(17, 10.6, 2, width=1), 2.4, .8)
    p.color(m, '343A45', '6C7686', 'A6B1C0', 'DCE4EE')
    engraved(p, 11.4, 22.6, 11.4, .56, 5, GATES['lead'].glow, 1.9)
    for x, y0, y1 in ((6, 10, 15), (28.6, 19.6, 27), (4.2, 29, 34), (30.4, 39, 44), (12.4, 39, 42.6)):    # it has run
        p.raise_(lambda i: i.line([(x, y0), (x, y1)], lambda t: 1.1 - .5 * t).dot(x, y1, .9), 1.2, .5)
    _seam(p)
    return p.paint('1C2027', '434A57', '6C7686', '98A3B3', 'D3DBE6', seed=3, rough=.42)


@plate
def door_tin():
    """Vines that meet in one flower."""
    p = Plate(DOOR_W, DOOR_H)
    p.raise_(lambda i: i.poly([(0, 0), (34, 0), (34, 48), (0, 48)]), .5, 0)
    for s in (-1, 1):
        x = lambda v: 17 + s * v
        p.raise_(lambda i: i.curve([(x(1.4), 46.6), (x(12.6), 44), (x(14.6), 34), (x(6), 27.4), (x(3.4), 35), (x(8), 39)], 1.3), 2, .7)
        p.raise_(lambda i: i.curve([(x(14.8), 34), (x(15.2), 20), (x(9), 9), (x(1.4), 3.4)], 1.3), 2, .7)
        p.raise_(lambda i: i.curve([(x(14.6), 18), (x(8), 14.6), (x(6.6), 9.4), (x(10.6), 6.6)], .9), 1.6, .6)
        for a, b, q in ((12.4, 41, 40), (14.2, 27.6, 80), (5.4, 31, -30), (12.8, 14, 130), (4.4, 42.6, 10), (9.6, 34.4, 200)):
            q = math.radians(q)
            leaf = [(x(a + 2.9 * r * math.cos(q + t)), b - 2.9 * r * math.sin(q + t)) for r, t in ((0, 0), (.7, .45), (1.35, 0), (.7, -.45))]
            m = p.raise_(lambda i: i.blob(leaf), 1.7, .6)
            p.color(m, '5B7565', 'A9C3A4', 'DDEBD2')
        for a, b, r in ((9.6, 38.6, 1.9), (10.8, 6.2, 2.1), (14.4, 45, 1.7)):
            m = p.raise_(lambda i: [i.oval(x(a + r * .62 * math.cos(t)), b + r * .62 * math.sin(t), r * .5) for t in np.linspace(0, math.tau, 6)[:5]], 2, .5)
            p.color(m, 'D67F9E', 'FFD6E2', 'FFFFFF')
            p.raise_(lambda i: i.dot(x(a), b, r * .3), 1.5, .3)
    pet = lambda i, r, w, turn_, y=22.4: [i.blob([(17, y)] + [(17 + r * k * math.cos(t + d), y + r * k * math.sin(t + d)) for k, d in ((.7, -w), (1.05, -w * .45), (.94, 0), (1.05, w * .45), (.7, w))])
                                          for t in [math.tau * n / 5 - math.pi / 2 + turn_ for n in range(5)]]
    p.level(lambda i: pet(i, 9.4, .56, 0), .8)
    m = p.raise_(lambda i: pet(i, 9.4, .56, 0), 3, 1)
    for n in range(5):
        t = math.tau * n / 5 - math.pi / 2
        p.lower(lambda i: i.line([(17 + 3 * math.cos(t), 22.4 + 3 * math.sin(t)), (17 + 8 * math.cos(t), 22.4 + 8 * math.sin(t))], .5), 1.2, .4)
    m2 = p.raise_(lambda i: pet(i, 5.4, .6, math.pi / 5), 2.2, .7)
    p.color(m, 'B35D80', 'EFA8BF', 'FFE1EA', 'FFFFFF')
    p.color(m2, 'D67F9E', 'FFD6E2', 'FFFFFF')
    c = p.raise_(lambda i: i.oval(17, 22.4, 2.1), 2.4, .5)
    p.color(c, 'C98A3A', 'FFE39A', 'FFFFFF')
    _seam(p)
    return p.paint('7A3F58', 'BE7893', 'E9A6BE', 'F9D3DF', 'FFF3F6', seed=8, rough=.22)


@plate
def door_bronze():
    """Coffers, each with a boss or a bolt, green in the corners."""
    p = Plate(DOOR_W, DOOR_H)
    for s, x0 in ((0, .6), (1, 17.6)):
        for r in range(5):
            for c in range(2):
                x, y = x0 + c * 8, .7 + r * 9.4
                framed(p, x, y, x + 7.5, y + 8.8, 1.1, 1.9, 1.2)
                cx, cy = x + 3.75, y + 4.4
                if (r + c + s) % 2:
                    p.raise_(lambda i: i.oval(cx, cy, 1.9), 2.4, .8)
                    p.raise_(lambda i: [i.dot(cx + 2.6 * math.cos(a), cy + 2.6 * math.sin(a), .4) for a in np.linspace(0, math.tau, 9)[:8]], 1.2, .3)
                else:
                    d = -1 if s else 1
                    m = p.raise_(lambda i: i.poly([(cx + d * 1.5, cy - 3), (cx - d * 1.6, cy + .5), (cx - d * .1, cy + .5), (cx - d * 1.2, cy + 3.1), (cx + d * 1.8, cy - .7), (cx + d * .3, cy - .7), (cx + d * 2.2, cy - 3)]), 2, .5)
                    p.color(m, 'B07A32', 'FFD98F', 'FFFFFF')
    for x in (13.6, 20.4):                                             # the rings to knock with
        m = p.raise_(lambda i: i.oval(x, 24.4, 2.5, width=1).oval(x, 21.8, 1.2), 3, .6)
        p.color(m, 'A3702C', 'F2C87E', 'FFF6DE')
    _seam(p)
    return p.paint('2B170B', '6E4520', 'B07C3E', 'DDAF6C', 'FFE9BE', seed=12, rough=.34, grime=('21433D', '4C8576', '7FB8A4'))


@plate
def door_iron():
    """A wing on each leaf and the slots of a post office."""
    p = Plate(DOOR_W, DOOR_H)
    p.raise_(lambda i: [i.poly([(-20 + n * 6.4, 48), (-17 + n * 6.4, 48), (11 + n * 6.4, 0), (8 + n * 6.4, 0)]) for n in range(8)], .55, .5)
    for s in (-1, 1):
        x = lambda v: 17 + s * v
        for n in range(6):                                             # feathers, the longest above
            a, long = math.radians(74 - n * 13), 15.6 - n * 1.5
            tip = (x(2.4 + long * math.cos(a) * .98), 27 - long * 1.32 * math.sin(a))
            root = (x(2.2 + n * .5), 28 - n * .3)
            side = np.array([-(tip[1] - root[1]), tip[0] - root[0]]) / long * 2.0
            mid = (np.array(root) * .42 + np.array(tip) * .58)
            m = p.raise_(lambda i: i.blob([root, tuple(mid - side * .8), tip, tuple(mid + side * .55)]), 2.1, .6)
            p.lower(lambda i: i.line([root, tip], .4), 1.2, .3)
            p.color(m, '4F7A8A', 'A9D6E4', 'EAF9FE', 'FFFFFF')
        for r in range(2):
            y = 34 + r * 7
            framed(p, *sorted((x(2.4), x(14.8)))[:1], y, sorted((x(2.4), x(14.8)))[1], y + 5.4, .8, 1.5, .3)
            p.lower(lambda i: i.line([(x(4.6), y + 2.2), (x(12.6), y + 2.2)], 1.1), 2.6, .4)
            slot = p.mask(lambda i: i.line([(x(4.6), y + 2.2), (x(12.6), y + 2.2)], .7))
            p.light(slot, '14303A')
        letter = p.raise_(lambda i: i.poly([(x(5.6), 34.4), (x(10.4), 33.4), (x(10.8), 36.1), (x(6), 36.1)]), 1.4, .4)
        p.color(letter, 'B8C8CC', 'F6FBFC', 'FFFFFF')
    p.level(lambda i: i.oval(17, 28.6, 3.2), 1)
    c = p.raise_(lambda i: i.oval(17, 28.6, 3.2), 2.6, .8)
    p.color(c, '56818F', 'CDECF5', 'FFFFFF')
    _seam(p)
    return p.paint('24414D', '56818F', '9FD0E0', 'CDECF5', 'FFFFFF', seed=15, rough=.26)


@plate
def door_mixed():
    """Whatever metal there was, riveted together and cut open again."""
    p = Plate(DOOR_W, DOOR_H)
    parts = [([(0, 0), (12, 0), (9.6, 13), (0, 15.4)], 'C'), ([(12, 0), (17, 0), (17, 19.6), (9.2, 14.4)], 'S'), ([(0, 15.4), (9.4, 13.4), (17, 19), (17, 30), (6, 31.6), (0, 27.4)], 'R'),
             ([(0, 27.4), (6, 31.6), (4.6, 48), (0, 48)], 'S'), ([(6, 31.6), (17, 30), (17, 48), (4.6, 48)], 'B'),
             ([(17, 0), (26, 0), (24, 9.8), (17, 12)], 'R'), ([(26, 0), (34, 0), (34, 20.6), (25.4, 17), (24, 9.8)], 'S'), ([(17, 12), (24, 9.8), (25.6, 17), (22.4, 33), (17, 33.6)], 'C'),
             ([(25.6, 17), (34, 20.6), (34, 38), (22.8, 33)], 'R'), ([(17, 33.6), (22.6, 33), (34, 38), (34, 48), (17, 48)], 'S')]
    look = {'C': ('6A3420', 'B5694A', 'E8A982'), 'S': ('2C2F37', '5E636E', 'A4AAB5'), 'R': ('4F1814', '9C352B', 'E07E62'), 'B': ('5B431C', '9F7B3A', 'E3C283')}
    for pts, kind in parts:
        c = np.mean(pts, 0)
        small = [tuple(c + (np.array(q) - c) * .955) for q in pts]
        m = p.raise_(lambda i: i.poly(small), 1.6, .7)
        p.color(m, *look[kind])
        ring = [tuple(np.array(a) * (1 - t) + np.array(b) * t) for a, b in zip(small, small[1:] + small[:1]) for t in (.12, .5, .88) if math.dist(a, b) > 5]
        p.raise_(lambda i: rivets(i, [tuple(c + (np.array(q) - c) * .87) for q in ring], .5), 1.7, .35)
    p.level(lambda i: i.oval(17, 24, 7.6), 1.6)
    m = p.raise_(lambda i: i.oval(17, 24, 7.6), 2.6, 1)                                     # a shield over the seam
    p.lower(lambda i: i.oval(17, 24, 5.9), 1.3, .6)
    b = p.raise_(lambda i: i.oval(17, 24, 2.3).line([(17, 17), (17, 31)], 1.4).line([(10, 24), (24, 24)], 1.4), 1.9, .6)
    p.color(m, '3A0F0D', '8E2F26', 'D4614B', 'FFB48E')
    p.color(b, '5B431C', 'C79C50', 'FFE9B4')
    for a, b in (((3, 6), (14.6, 22)), ((30.6, 24.4), (20, 44)), ((26.6, 3.4), (31.6, 12.6)), ((3.6, 34), (12.6, 45))):
        p.lower(lambda i: i.line([a, b], lambda t: .2 + 1.5 * math.sin(math.pi * t)), 3, .4)
        p.light(p.mask(lambda i: i.line([a, b], lambda t: .1 + .8 * math.sin(math.pi * t))), 'FF8A5C', .85)
    _seam(p)
    return p.paint('200B0A', '5B2620', '9A4A3C', 'D08A6C', 'FFD9BC', seed=21, rough=.5)


@plate
def door_silver():
    """A round door that is one closed eye. 40 x 40 units."""
    p = Plate(40, 40)
    p.raise_(lambda i: i.oval(20, 20, 20), 1, 0)
    p.lower(lambda i: i.oval(20, 20, 17.6), .7, .7)
    for n in range(12):
        a = math.tau * n / 12
        x, y = 20 + 18.7 * math.sin(a), 20 - 18.7 * math.cos(a)
        m = p.raise_(lambda i: i.oval(x, y, .95), 1.6, .4)
        shade = abs(6 - n) / 6                                         # the moon's phases round the rim
        p.light(p.mask(lambda i: i.oval(x + (1 if n < 6 else -1) * shade * 1.7, y, .95)) * m, '39435E', .8 if n not in (0,) else .0)
    lid = p.raise_(lambda i: i.poly(art.smooth([(4.4, 21), (10, 15), (20, 12.4), (30, 15), (35.6, 21)]) + art.smooth([(35.6, 21), (29, 26), (20, 27.8), (11, 26), (4.4, 21)])), 3.2, 2)
    p.color(lid, '7F90B4', 'C9D6EC', 'FFFFFF')
    for n in range(3):
        p.lower(lambda i: i.curve([(7 + n, 19.6 - n * .6), (13, 15.8 - n * 1.3 + 2.4), (20, 14.6 - n * .4 + 1.4), (27, 15.8 - n * 1.3 + 2.4), (33 - n, 19.6 - n * .6)], .35), .9, .3)
    dark = p.mask(lambda i: i.curve([(4, 20.8), (11, 26.4), (20, 28.4), (29, 26.4), (36, 20.8)], lambda t: .5 + 1.3 * math.sin(math.pi * t)))
    p.lower(lambda i: i.curve([(4, 20.8), (11, 26.4), (20, 28.4), (29, 26.4), (36, 20.8)], 1), 1.6, .5)
    lash = p.mask(lambda i: [i.curve([(x, y), (x + dx * .4, y + 2.6), (x + dx, y + 4.6 - abs(dx) * .3)], lambda t: 1.1 - .8 * t)
                             for x, y, dx in ((7.4, 23.8, -3), (11, 26.2, -2.2), (15.2, 27.8, -1.2), (20, 28.4, 0), (24.8, 27.8, 1.2), (29, 26.2, 2.2), (32.6, 23.8, 3))])
    p.light(np.maximum(dark, lash), '2B3350', .92)
    for x, y, r in ((20, 6.6, 1.5), (12.6, 8.4, .8), (27.4, 8.4, .8), (8, 12.4, .55), (32, 12.4, .55), (14, 34.8, .6), (26, 34.8, .6), (20, 36, .8)):
        m = p.raise_(lambda i: i.poly([(x, y - r * 1.8), (x + r * .4, y - r * .4), (x + r * 1.8, y), (x + r * .4, y + r * .4), (x, y + r * 1.8), (x - r * .4, y + r * .4), (x - r * 1.8, y), (x - r * .4, y - r * .4)]), 1.2, .3)
        p.color(m, 'B9C8E6', 'FFFFFF', 'FFFFFF')
    _seam(p, 40, 20)
    p.shape = p.mask(lambda i: i.oval(20, 20, 19.9))
    return p.paint('39435E', '7383A3', 'B9C6E0', 'E6EEFA', 'FFFFFF', seed=24, rough=.2)


@plate
def door_gold():
    """One sun over both leaves."""
    p = Plate(DOOR_W, DOOR_H)
    cy = 25
    for n in range(24):
        a, r = math.tau * n / 24, 40 if n % 2 else 40
        wav = lambda t, side: (17 + (6 + t * 34) * math.cos(a) - side * (1.5 * (1 - t) + 2.6 * t) * math.sin(a) + (.9 * math.sin(t * 9) * -math.sin(a) if n % 2 else 0),
                               cy + (6 + t * 34) * math.sin(a) + side * (1.5 * (1 - t) + 2.6 * t) * math.cos(a) + (.9 * math.sin(t * 9) * math.cos(a) if n % 2 else 0))
        ts = np.linspace(0, 1, 14)
        m = p.raise_(lambda i: i.poly([wav(t, -.62) for t in ts] + [wav(t, .62) for t in ts[::-1]]), 1.5 if n % 2 else 1, .7)
        if n % 2:
            p.color(m, 'B97F21', 'FFD968', 'FFFBE0')
    p.level(lambda i: i.oval(17, cy, 8.4), 1.2)
    ring = p.raise_(lambda i: i.oval(17, cy, 8.4), 2.6, 1)
    p.lower(lambda i: i.oval(17, cy, 6.6), 1, .5)
    disc = p.raise_(lambda i: i.oval(17, cy, 5.8), 2.2, 1.5)
    p.color(ring, '94651A', 'F2C14A', 'FFF1B8')
    p.color(disc, 'D99A2E', 'FFE58F', 'FFFFFF')
    face = p.mask(lambda i: i.curve([(12.6, 24), (14, 25), (15.6, 24)], .6).curve([(18.4, 24), (20, 25), (21.4, 24)], .6).curve([(15, 27.8), (17, 28.6), (19, 27.8)], .6))
    p.light(face, '8A5A14', .9)
    for y in (2.2, 45.8):
        p.raise_(lambda i: i.poly([(0, y - 1.7), (34, y - 1.7), (34, y + 1.7), (0, y + 1.7)]), 2.2, .6)
    _seam(p)
    return p.paint('6B4512', 'B97F21', 'E9B440', 'FFE08A', 'FFFBE0', seed=27, rough=.2)


# ------------------------------------------------------------------ the frames of the gates: writing over the lintel, faces of the pillars

def _lintel(gate, w, h, k, seed, S=3, deco=None, rough=.3, lines=1, colors=None):
    g = GATES[gate]
    p = Plate(w, h, S)
    framed(p, .3, .3, w - .3, h - .3, .9, 1.6, .6)
    if deco:
        deco(p)
    engraved(p, 2.4, h / 2, w - 4.8, k, seed, g.glow, 1.7)
    return p.paint(*(colors or (g.dark, g.deep, g.mid, g.light, g.shine)), seed=seed + 40, rough=rough)


@plate
def lintel_lead():
    return _lintel('lead', 52, 9, .56, 11, rough=.45)


@plate
def lintel_tin():
    return _lintel('tin', 34, 5, .32, 12, rough=.2)


@plate
def lintel_bronze():
    return _lintel('bronze', 54, 6, .38, 13)


@plate
def lintel_iron():
    return _lintel('iron', 42, 5, .33, 14, rough=.2)


@plate
def lintel_mixed():
    return _lintel('mixed', 46, 7, .44, 15, rough=.55, colors=('200B0A', '4B3B3C', '7C6E70', 'B4A4A0', 'F0DCCB'))


@plate
def lintel_silver():
    return _lintel('silver', 30, 5, .33, 16, rough=.18, colors=('39435E', '7383A3', 'B9C6E0', 'E6EEFA', 'FFFFFF'))


@plate
def lintel_gold():
    return _lintel('gold', 42, 6, .38, 17, rough=.18)


@plate
def pillar_lead():
    """A front of stacked blocks, a chain down its middle."""
    p = Plate(10, 50)
    for n in range(5):
        y = .4 + n * 10
        p.raise_(lambda i: i.poly([(.3, y), (9.7, y), (9.7, y + 9.2), (.3, y + 9.2)]), 1.9, 1)
        p.raise_(lambda i: rivets(i, [(1.6, y + 1.5), (8.4, y + 1.5), (1.6, y + 7.7), (8.4, y + 7.7)], .7), 1.4, .4)
    for n in range(13):
        y = 1 + n * 3.9
        m = p.raise_(lambda i: i.oval(5, y, 1.35 if n % 2 else .6, 2.1, width=.75) if n % 2 else i.line([(5, y - 2), (5, y + 2)], .9), 2, .4)
        p.color(m, '1E2228', '5C6573', 'BFC9D6')
    return p.paint('1C2027', '434A57', '6C7686', '98A3B3', 'D3DBE6', seed=33, rough=.45)


@plate
def pillar_bronze():
    """Round a fluted column: tiles sideways."""
    w, h = 64, 96
    u, v = grid(w, h)
    f = .5 + .5 * np.cos(u * 12 * math.tau)
    t = .2 + f ** .6 * .6 + (soft_noise(w, h, 8, 5, True) - .5) * .3
    c = mix(ramp(t, '3E2413', '7E5327', 'C08A4A', 'F0CB8E'), ramp(t + .1, '2F5A50', '76B09C'), np.clip((soft_noise(w, h, 10, 7, True) - .6) * 4, 0, .75) * (1 - f * .6))
    return picture(c, np.ones((h, w)))


@plate
def pillar_mixed():
    """Shafts bound together."""
    p = Plate(9, 50)
    for n, (x, c) in enumerate(((1.6, ('2C2F37', '6A707C', 'C2C8D2')), (4.5, ('4F1814', 'A33C30', 'F0987A')), (7.4, ('5B431C', 'A5803E', 'EFD095')))):
        m = p.raise_(lambda i: i.line([(x, -1), (x, 51)], 2.7), 2.6, .9)
        p.color(m, *c)
    for y in (4, 15.6, 27, 38.6, 47):
        m = p.raise_(lambda i: i.poly([(0, y - 1.5), (9, y - 2), (9, y + 1), (0, y + 1.5)]), 2.4, .5)
        p.color(m, '1D1614', '53433C', '9A8478')
        p.raise_(lambda i: rivets(i, [(1.4, y), (4.6, y - .3), (7.8, y - .5)], .45), 1.4, .3)
    return p.paint('200B0A', '5B2620', '9A4A3C', 'D08A6C', 'FFD9BC', seed=36, rough=.5)


@plate
def pillar_gold():
    p = Plate(7, 48)
    framed(p, .3, .3, 6.7, 47.7, .9, 1.7, .4)
    for n in range(9):                                                 # tongues of flame, one out of the other
        y = 3.4 + n * 5.1
        m = p.raise_(lambda i: i.blob([(3.5, y - 2.4), (5, y + .8), (3.5, y + 2.4), (2, y + .8)]), 2, .5)
        p.color(m, 'C48D2A', 'FFE58F', 'FFFFFF')
    return p.paint('6B4512', 'B97F21', 'E9B440', 'FFE08A', 'FFFBE0', seed=39, rough=.2)


# ------------------------------------------------------------------ what is behind the leaves: 34 x 48 units, 2 pixels a unit

def _sky(w=68, h=96):
    u, v = grid(w, h)
    return u, v, w, h


def _shine(c, u, v, x, y, r, color, much):
    return mix(c, np.broadcast_to(art.rgb(color), c.shape), np.clip(np.exp(-((u - x) ** 2 + ((v - y) * 1.41) ** 2) / r ** 2) * much, 0, 1))


def _ink(w=68, h=96):
    return Ink(w, h, units=(34, 48), big=4)


@plate
def sky_lead():
    """Bells hanging over a grey sea."""
    u, v, w, h = _sky()
    c = ramp(v / .68, 'EAF1FA', 'B9C6D8', '8C9AAF')
    sea = v > .68
    waves = soft_noise(w, h, 3, 4) * .6 + .4 * np.sin((v * 60 + soft_noise(w, h, 9, 2) * 5))
    c = np.where(sea[..., None], ramp(waves * .5 + (1 - v) * .8, '3C4553', '6E7C90', 'C4D0E0'), c)
    c = _shine(c, u, v, .5, .64, .3, 'FFFFFF', .8)
    i = _ink()
    for x, y, k in ((17, 12, 1.5), (6, 7, .9), (27, 8, 1), (11, 25, .55), (24, 24, .6), (30.5, 22, .4), (3.4, 23, .42)):
        i.line([(x, -1), (x, y)], .35 * max(.7, k))
        i.poly([(x + a * k, y + b * k) for a, b in ((0, -.6), (1.4, 0), (2.2, 2), (2.6, 5), (4, 7), (-4, 7), (-2.6, 5), (-2.2, 2), (-1.4, 0))]).dot(x, y + 7.6 * k, .8 * k)
    return picture(mix(c, ramp(v * 1.6, '56616F', '38414E'), i.mask * .95), np.ones((h, w)))


@plate
def sky_tin():
    """Flowers, and all of them look at you."""
    u, v, w, h = _sky()
    c = ramp(v, 'FFF7FA', 'FFDCE7', 'F7B4CA', 'C97F9C')
    c = _shine(c, u, v, .5, .3, .4, 'FFFFFF', .9)
    rnd = np.random.RandomState(4)
    spots = [(17, 33, 1.6)] + [(rnd.rand() * 34, 27 + rnd.rand() * 22, .55 + rnd.rand() * .7) for _ in range(20)]
    stems, leaf = _ink(), _ink()
    for x, y, k in spots:
        stems.curve([(x, y), (x + math.sin(x) * 1.4, y + 8), (x + math.sin(x * 2), 50)], .5 * k + .15)
    c = mix(c, ramp(v, '8FB08E', '5C8468'), stems.mask * .85)
    for x, y, k in sorted(spots, key=lambda s: s[1]):
        pet, eye = _ink(), _ink()
        for n in range(6):
            a = math.tau * n / 6 + x
            pet.oval(x + 1.9 * k * math.cos(a), y + 1.9 * k * math.sin(a), 1.35 * k)
        eye.oval(x, y, 1.15 * k)
        c = mix(c, ramp(np.clip(np.hypot(u * 34 - x, v * 48 - y) / (3.2 * k), 0, 1), 'E77FA5', 'FFC3D6', 'FFF1F6'), pet.mask)
        c = mix(c, np.broadcast_to(art.rgb('FFE39A'), c.shape), eye.mask)
        dot = _ink().dot(x, y, .55 * k)
        c = mix(c, np.broadcast_to(art.rgb('5E2F44'), c.shape), dot.mask)
    return picture(c, np.ones((h, w)))


@plate
def sky_bronze():
    """An empty throne above the storm."""
    u, v, w, h = _sky()
    n = soft_noise(w, h, 13, 3) * .6 + soft_noise(w, h, 5, 6) * .4
    c = ramp(np.clip(v * .9 + (n - .5) * .7, 0, 1), 'FFF3D6', 'FFCF8A', 'D28F4E', '7A4A2A', '3E2413')
    c = _shine(c, u, v, .5, .36, .3, 'FFFFFF', .95)
    bolt = _ink()
    for pts in ([(5, 20), (8, 27), (5.6, 29), (9.6, 38), (7.4, 40), (10, 48)], [(29.6, 17), (26, 25), (28.6, 27.4), (24.8, 37), (27.4, 39), (25, 48)]):
        bolt.line(pts, lambda t: 1.1 - .7 * t)
    c = mix(c, np.broadcast_to(art.rgb('FFF7E4'), c.shape), np.clip(blur(bolt.mask, 1.6) * .8 + bolt.mask, 0, 1))
    throne = _ink().poly([(12.4, 30), (12.4, 13.4), (14, 10.4), (17, 8.4), (20, 10.4), (21.6, 13.4), (21.6, 30)]).poly([(10, 21.6), (12.6, 21.6), (12.6, 30), (10, 30)]).poly([(21.4, 21.6), (24, 21.6), (24, 30), (21.4, 30)])
    throne.poly([(8, 30), (26, 30), (26, 32), (8, 32)]).poly([(6, 32), (28, 32), (28, 34.2), (6, 34.2)])
    c = mix(c, ramp(v * 1.7, '8A5A2C', '4C2C14'), throne.mask)
    back = _ink().poly([(13.8, 24), (13.8, 14), (17, 10.8), (20.2, 14), (20.2, 24)]).poly([(12.6, 24.4), (21.4, 24.4), (21.4, 26), (12.6, 26)])
    c = mix(c, np.broadcast_to(art.rgb('F2B867'), c.shape), back.mask * .85)
    cloud = np.clip((soft_noise(w, h, 9, 12) + (v - .82) * 5), 0, 1)
    return picture(mix(c, ramp(n, '5A3318', 'B0743C'), cloud * .9), np.ones((h, w)))


@plate
def sky_iron():
    """Letters that sort themselves."""
    u, v, w, h = _sky()
    c = ramp(v + (soft_noise(w, h, 12, 5) - .5) * .3, 'FFFFFF', 'DDF5FC', 'A5DCEC', '6FA9BC')
    c = _shine(c, u, v, .5, .42, .32, 'FFFFFF', 1)
    swirl = _ink()
    for n in range(4):
        swirl.curve([(17 + (3 + t * 15) * math.cos(t * 5 + n * 1.57), 20 + (3 + t * 21) * math.sin(t * 5 + n * 1.57)) for t in np.linspace(0, 1, 9)], .35)
    c = mix(c, np.broadcast_to(art.rgb('FFFFFF'), c.shape), swirl.mask * .8)
    rnd = np.random.RandomState(9)
    for n in range(30):
        t = .06 + .94 * n / 30
        a = t * 5 + (n % 4) * 1.57 + rnd.rand() * .3
        x, y, k, q = 17 + (3 + t * 15) * math.cos(a), 20 + (3 + t * 21) * math.sin(a), .35 + t * .85, rnd.rand() * math.tau
        r = lambda p: (x + k * (p[0] * math.cos(q) - p[1] * math.sin(q)), y + k * (p[0] * math.sin(q) + p[1] * math.cos(q)))
        body = _ink().poly([r(p) for p in ((-2.6, -1.7), (2.6, -1.7), (2.6, 1.7), (-2.6, 1.7))])
        fold = _ink().line([r((-2.6, -1.7)), r((0, .4)), r((2.6, -1.7))], .4 * k)
        c = mix(c, np.broadcast_to(art.rgb('5C8B9B'), c.shape), np.clip(blur(body.mask, .7), 0, 1) * .55)
        c = mix(c, np.broadcast_to(art.rgb('FFFFFF' if n % 3 else 'EAF3F2'), c.shape), body.mask)
        c = mix(c, np.broadcast_to(art.rgb('6FA3B4'), c.shape), fold.mask * .9)
        if n % 2 == 0:
            c = mix(c, np.broadcast_to(art.rgb('B4483C'), c.shape), _ink().dot(*r((0, .5)), .6 * k).mask)
    return picture(c, np.ones((h, w)))


@plate
def sky_mixed():
    """Two armies in red rain."""
    u, v, w, h = _sky()
    n = soft_noise(w, h, 11, 5)
    c = ramp(np.clip(v * 1.05 + (n - .5) * .35, 0, 1), '5B1613', 'A8322A', 'F07A55', 'FFC58E')
    c = _shine(c, u, v, .5, .62, .26, 'FFF0D0', .95)
    rnd = np.random.RandomState(6)
    for row, (y, k, col) in enumerate(((31, .75, 'A03A2C'), (36, 1, '5E1D18'), (42, 1.4, '270A0A'))):
        i = _ink()
        for x in np.arange(-1, 36, 1.9 * k):
            x += rnd.rand() * .6
            if abs(x - 17) < 2.4 + row * 1.6:
                continue
            top = y + rnd.rand() * 1.2 * k
            i.oval(x, top, .8 * k).poly([(x - 1.2 * k, top + .7 * k), (x + 1.2 * k, top + .7 * k), (x + 1.3 * k, 50), (x - 1.3 * k, 50)])
            lean = (1 if x < 17 else -1) * 1.1 * k
            i.line([(x + k, top + 3 * k), (x + k + lean, top - (6 + rnd.rand() * 3) * k)], .28 * k + .08)
            i.poly([(x + k + lean * q + o * k, top - r * k) for q, o, r in ((1.0, -.4, 7), (1.25, 0, 9.4), (1.0, .4, 7))])
        c = mix(c, np.broadcast_to(art.rgb(col), c.shape), i.mask)
    rain = _ink()
    for _ in range(46):
        x, y, l = rnd.rand() * 36 - 1, rnd.rand() * 46, 2 + rnd.rand() * 4
        rain.line([(x, y), (x - l * .12, y + l)], .26)
    return picture(mix(c, np.broadcast_to(art.rgb('FFB49A'), c.shape), rain.mask * .7), np.ones((h, w)))


@plate
def sky_silver():
    """A house with every lamp out under too large a moon. 40 x 40 units."""
    w = h = 80
    u, v = grid(w, h)
    ink_ = lambda: Ink(w, h, units=(40, 40), big=4)
    c = ramp(v, '1B2342', '3A4A7C', '8FA6D8', 'DCE8FF')
    halo = np.exp(-((u - .5) ** 2 + (v - .4) ** 2) / .06)
    c = mix(c, np.broadcast_to(art.rgb('E8F1FF'), c.shape), halo * .85)
    moon = ink_().oval(20, 15.6, 9.4).mask
    c = mix(c, ramp(1 - soft_noise(w, h, 6, 3) * .5 + (.4 - u) * .2, 'B8C8E8', 'F2F7FF', 'FFFFFF'), moon)
    star = ink_()
    rnd = np.random.RandomState(2)
    for _ in range(34):
        x, y = rnd.rand() * 40, rnd.rand() * 24
        star.dot(x, y, .28 + rnd.rand() * .35)
    c = mix(c, np.broadcast_to(art.rgb('FFFFFF'), c.shape), star.mask * (1 - moon) * .95)
    house = ink_().poly([(9, 40), (9, 24), (7.4, 24), (13.6, 17), (19.8, 24), (20, 24), (20, 40)]).poly([(18.4, 40), (18.4, 21.4), (17, 21.4), (25, 13), (33, 21.4), (31.4, 21.4), (31.4, 40)]).poly([(27.6, 18), (27.6, 12.4), (29.8, 12.4), (29.8, 18)])
    c = mix(c, ramp(v, '141A33', '232C4F'), house.mask)
    win = ink_()
    for x, y in ((11, 27), (15.4, 27), (11, 33), (15.4, 33), (21, 24), (25.6, 24), (21, 30), (25.6, 30)):
        win.poly([(x, y), (x + 2.4, y), (x + 2.4, y + 3.4), (x, y + 3.4)])
    c = mix(c, np.broadcast_to(art.rgb('5A6A9C'), c.shape), win.mask * .85)
    lids = ink_()
    for x, y in ((11, 27), (15.4, 27), (11, 33), (15.4, 33), (21, 24), (25.6, 24), (21, 30), (25.6, 30)):
        lids.curve([(x + .2, y + 1.7), (x + 1.2, y + 2.5), (x + 2.2, y + 1.7)], .42)
    c = mix(c, np.broadcast_to(art.rgb('F3F8FF'), c.shape), lids.mask)
    return picture(c, ink_().oval(20, 20, 19.4).mask)


@plate
def sky_gold():
    """A sun that has not gone down for a long time."""
    u, v, w, h = _sky()
    x, y = u * 34 - 17, v * 48 - 25
    a, r = np.arctan2(y, x), np.hypot(x, y)
    rays = .5 + .5 * np.cos(a * 12 + np.sin(r * .35) * .5)
    c = ramp(np.clip(r / 30 + (1 - rays) * .24 * np.clip(r / 9 - .7, 0, 1), 0, 1), 'FFFFFF', 'FFF6CC', 'FFDD7A', 'F6B23E', 'D98324')
    return picture(c, np.ones((h, w)))


@plate
def void():
    """What is behind all doors: 34 x 48 units of nothing, and something in it that has stopped talking."""
    u, v, w, h = _sky()
    n = soft_noise(w, h, 14, 8) * .6 + soft_noise(w, h, 5, 9) * .4
    c = ramp(np.clip((n - .35) * 1.5 * (1 - np.hypot(u - .5, (v - .45) * 1.2)), 0, 1), '05040A', '0B0914', '1A1636', '3A2F74')
    star, rnd = _ink(), np.random.RandomState(13)
    for _ in range(40):
        star.dot(rnd.rand() * 34, rnd.rand() * 48, .16 + rnd.rand() * .22)
    c = mix(c, np.broadcast_to(art.rgb('CDBBFF'), c.shape), star.mask * .8)
    lips = _ink().curve([(9.6, 21.6), (13, 19.8), (15.6, 19), (17, 19.8), (18.4, 19), (21, 19.8), (24.4, 21.6)], .7).curve([(9.6, 21.6), (13, 24.6), (17, 25.8), (21, 24.6), (24.4, 21.6)], .8).curve([(10.6, 21.7), (17, 21.9), (23.4, 21.7)], .5)
    c = mix(c, np.broadcast_to(art.rgb('6D59BC'), c.shape), np.clip(blur(lips.mask, 1.8) * .5 + lips.mask * .55, 0, 1))
    return picture(c, np.ones((h, w)))


# ------------------------------------------------------------------ light

@plate
def ray():
    """A beam: thin where it comes out (below), widest in its middle, gone at its end."""
    u, v = grid(24, 64)
    a = np.exp(-((u - .5) / (.13 + .12 * (1 - v))) ** 2) * np.sin(np.clip((1 - v) * 1.02, 0, 1) ** .55 * math.pi) ** 1.2
    return picture(np.full((64, 24, 3), 255.), a * .42)


@plate
def floor_light():
    """Light that falls out of a door over the floor: the door is at its upper edge."""
    u, v = grid(80, 96)
    half = .2 + .26 * v
    side = np.clip((half - np.abs(u - .5)) / (.03 + .09 * v), 0, 1)
    n = soft_noise(80, 96, 8, 3)
    a = side * np.clip(1 - v * 1.02, 0, 1) ** 1.1 * (.75 + n * .25)
    return picture(np.full((96, 80, 3), 255.), a * .8)


def _polar(n):
    u, v = grid(n)
    x, y = u - .5, v - .5
    return np.hypot(x, y) * 2, np.arctan2(x, -y)


def _rim(r, at, w):
    return np.clip(1 - np.abs(r - at) / w, 0, 1) ** .8


@plate
def ring_sound():
    """Rings of sound: a strong one, thinner ones before and behind it, and all of them tremble."""
    r, a = _polar(128)
    wob = .008 * np.sin(a * 18) + .006 * np.sin(a * 7 + 1)
    m = _rim(r + wob, .84, .032) + _rim(r + wob * 1.6, .7, .018) * .75 + _rim(r + wob, .95, .014) * .7 + _rim(r - wob * 2, .57, .013) * .45
    gaps = np.clip(1.25 - np.clip(np.sin(a * 5 + r * 9) * 1.6 - .75, 0, 1), 0, 1)
    body = np.exp(-((r - .82) / .1) ** 2) * .22
    return picture(np.full((128, 128, 3), 255.), np.clip(m * gaps + body, 0, 1) * (r < .99))


def _around(ink, n, r, k, seed, c=16.0, nib=1.5):
    """Letters round a circle, their feet to the middle."""
    rnd = np.random.RandomState(seed)
    last = -1
    for i in range(n):
        w = rnd.randint(16)
        w = (w + 3) % 16 if w == last else w
        last = w
        a = 360 * i / n
        glyph(ink, w, c + r * math.sin(math.radians(a)), c - r * math.cos(math.radians(a)), k, nib, a)
    return ink


@plate
def ring_script():
    """One line of writing between two thin rings."""
    r, _ = _polar(160)
    i = _around(Ink(160, units=(32, 32)), 30, 13.45, .25, 4, nib=1.8)
    halo = np.exp(-((r - .84) / .1) ** 2) * .16
    return picture(np.full((160, 160, 3), 255.), np.clip(i.mask + _rim(r, .955, .016) + _rim(r, .735, .013) * .9 + halo, 0, 1))


@plate
def ring_thin():
    r, a = _polar(128)
    return picture(np.full((128, 128, 3), 255.), np.clip(_rim(r + .004 * np.sin(a * 9), .93, .03) + np.exp(-((r - .9) / .07) ** 2) * .22, 0, 1) * (r < .99))


@plate
def ring_shock():
    """A hard front with thunder in it. White: the effect tints it."""
    r, a = _polar(128)
    n = np.abs(((a / math.tau * 26) % 1) * 2 - 1) * .07 + np.abs(((a / math.tau * 11 + .3) % 1) * 2 - 1) * .05
    front = _rim(r + n, .93, .05)
    body = np.exp(-((r + n - .84) / .13) ** 2) * .5 * (r + n < .95)
    inner = _rim(r + n * 1.8, .72, .022) * .7
    c = ramp(np.clip(front + inner * .5, 0, 1), 'B8B0C4', 'EDE8F2', 'FFFFFF')
    return picture(c, np.clip(front + body + inner, 0, 1) * (r < .995))


@plate
def ring_void():
    """A black ripple with a white lip."""
    r, a = _polar(128)
    w = .012 * np.sin(a * 12 + 2)
    dark = np.exp(-((r + w - .78) / .12) ** 2) * .95
    lip = _rim(r + w, .93, .022) + _rim(r + w, .62, .012) * .6
    c = mix(np.broadcast_to(art.rgb('07050F'), r.shape + (3,)), np.broadcast_to(art.rgb('EDE6FF'), r.shape + (3,)), np.clip(lip, 0, 1))
    return picture(c, np.clip(dark + lip, 0, 1) * (r < .99))


@plate
def circle_worship():
    """The ring they kneel in: writing, a ladder of seven rungs across it, seven marks for the seven gates."""
    n = 192
    r, a = _polar(n)
    i = _around(Ink(n, units=(32, 32)), 36, 14.2, .2, 9, nib=1.9)
    _around(i, 20, 8.6, .17, 12, nib=1.9)
    line = Ink(n, units=(32, 32))
    for s in (-1, 1):
        line.line([(16 + s * 1.7, 9.6), (16 + s * 1.7, 22.4)], .28)
    for k in range(7):
        line.line([(14.3, 10.6 + k * 1.8), (17.7, 10.6 + k * 1.8)], .28)
    col = np.full((n, n, 3), 255.) * (art.rgb('E4D9FF') / 255)
    alpha = np.clip(i.mask + line.mask + _rim(r, .985, .012) + _rim(r, .79, .01) + _rim(r, .625, .01) + _rim(r, .45, .01) + .1 * (r < .98) * (1 - r), 0, 1)
    for k, g in enumerate(list(GATES)[:7]):
        t = math.tau * k / 7
        size = int(n * 3.2 / 32)
        x, y = int((16 + 11.35 * math.sin(t)) / 32 * n - size / 2), int((16 - 11.35 * math.cos(t)) / 32 * n - size / 2)
        m = emblem_mask(g, size)
        col[y:y + size, x:x + size] = mix(col[y:y + size, x:x + size], np.broadcast_to(art.rgb(GATES[g].light), (size, size, 3)), np.clip(blur(m, 1.2) * 1.5, 0, 1))
        alpha[y:y + size, x:x + size] = np.maximum(alpha[y:y + size, x:x + size], m)
    return picture(col, alpha)


@plate
def band_script():
    """A ribbon of writing that closes on itself."""
    i = script(Ink(320, 20, units=(320, 20)), 0, 10, 320, 1.5, 21, 1.6)
    u, v = grid(320, 20)
    lines = np.exp(-((v - .04) / .05) ** 2) + np.exp(-((v - .96) / .05) ** 2)
    return picture(np.full((20, 320, 3), 255.), np.clip(i.mask + blur(i.mask, 1.4) * .4 + lines * .75, 0, 1))


@plate
def band_hand():
    """Quick handwriting, three lines, no letter finished."""
    w, h = 320, 40
    i = Ink(w, h, units=(w, h))
    rnd = np.random.RandomState(31)
    for row, y in enumerate((8, 20, 32)):
        x = 2.0 + rnd.rand() * 6
        while x < w - 8:
            long = min(w - 5 - x, 9 + rnd.rand() * 24)
            pts = [(x, y)]
            n = int(long / 2.2)
            for k in range(1, n):
                up = -5.4 if rnd.rand() < .16 else 4.6 if rnd.rand() < .1 else (-2.3 if k % 2 else 1.3)
                pts.append((x + long * k / n + (1.4 if k % 2 else -.6), y + up * (.75 + rnd.rand() * .5)))
            i.curve(pts, lambda t: .95 + .35 * math.sin(t * 40))
            if rnd.rand() < .25:
                i.line([(x, y + 3.6), (x + long * .9, y + 3)], .7)
            x += long + 4 + rnd.rand() * 4
    return picture(np.full((h, w, 3), 255.), np.clip(i.mask * 1.1 + blur(i.mask, 1.2) * .3, 0, 1))


@plate
def band_crown():
    """Black writing that stands up like the points of a crown, lit from behind."""
    w, h = 256, 48
    i, spikes = Ink(w, h, units=(w, h)), Ink(w, h, units=(w, h))
    rnd = np.random.RandomState(17)
    for n in range(12):
        x, big = (n + .5) * w / 12, 1 if n % 2 else 0
        top = 4 if big else 19
        spikes.poly([(x - 6.5, 41), (x - 2.2, 26 if big else 30), (x, top), (x + 2.2, 26 if big else 30), (x + 6.5, 41)])
        glyph(i, rnd.randint(16), x, 29 if big else 34, 1.45 if big else .95, 1.7)
    spikes.poly([(0, 36), (w, 36), (w, 46), (0, 46)])
    body = np.clip(spikes.mask, 0, 1)
    halo = np.clip(blur(body, 2.6) * 1.5, 0, 1) * (1 - body)
    c = np.broadcast_to(art.rgb('0B0914'), (h, w, 3)).astype(float)
    c = mix(c, np.broadcast_to(art.rgb('A78BFA'), (h, w, 3)), np.clip(halo * 1.2 + (body - blur(body, 1.1)) * 2.4 * body, 0, 1))
    c = mix(c, np.broadcast_to(art.rgb('E6DBFF'), (h, w, 3)), i.mask)
    line = Ink(w, h, units=(w, h)).line([(0, 41), (w, 41)], 1.2)
    c = mix(c, np.broadcast_to(art.rgb(RED_SCRIPT), (h, w, 3)), line.mask)
    return picture(c, np.clip(body + halo * .75, 0, 1))
