"""Drawing for the Eternal Edict pictures: smooth strokes on a big sheet, made small, then lit like silver.

    ink = Ink(24, 24)                  a sheet of 24 x 24 pixels; you draw in 16 x 16 units (or units=(w, h))
    ink.line([(2, 2), (14, 9)], 1)     also: curve (through the points), poly, oval, arc, dot, cut(...) to take away
    metal(ink.mask)                    silver, lit from the upper left
    flat(ink.mask, '8FB4D8')           one colour
    glow(ink.mask, 3, 'D8E2EE', .5)    a soft halo
    stack(a, b, c)                     one over the other
"""
import math

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

SILVER, RIVER, DARK, LINEN = 'D8E2EE', '8FB4D8', '1A1C26', 'F2F0EA'
CUT, WOOD, GOLD, VIOLET = 'B03A4A', '7A4A2A', 'E0C070', '8A6AB0'
BRIGHT, STEEL, NIGHT = 'FBFDFF', '7F93B2', '0C0E16'
BIG = 8


def rgb(hexstr):
    return np.array([int(hexstr[i:i + 2], 16) for i in (0, 2, 4)], float)


def smooth(pts, steps=10, closed=False):
    """A curve through the points (Catmull-Rom)."""
    pts = [np.array(p, float) for p in pts]
    p = [pts[-1]] + pts + [pts[0], pts[1]] if closed else [2 * pts[0] - pts[1]] + pts + [2 * pts[-1] - pts[-2]]
    out = []
    for i in range(1, len(p) - 2):
        a, b, c, d = p[i - 1:i + 3]
        for s in range(steps):
            t = s / steps
            out.append(tuple(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3)))
    if not closed:
        out.append(tuple(pts[-1]))
    return out


class Ink:
    def __init__(self, w, h=None, units=(16, 16), big=BIG):
        self.w, self.h, self.big = w, h or w, big
        self.kx, self.ky = self.w * big / units[0], self.h * big / units[1]
        self.img = Image.new('L', (self.w * big, self.h * big), 0)
        self.d = ImageDraw.Draw(self.img)

    def at(self, pts):
        return [(x * self.kx, y * self.ky) for x, y in pts]

    def line(self, pts, width=1.0, fill=255):
        """width: a number, or a function of 0..1 along it (a brush)."""
        pts = self.at(pts)
        if not callable(width):
            r = width * self.kx / 2
            self.d.line(pts, fill=fill, width=max(1, round(r * 2)), joint='curve')
            for x, y in (pts[0], pts[-1]):
                self.d.ellipse([x - r, y - r, x + r, y + r], fill=fill)
            return self
        n = len(pts) - 1
        for i in range(n):
            (x0, y0), (x1, y1) = pts[i], pts[i + 1]
            steps = max(1, int(math.hypot(x1 - x0, y1 - y0) / 2))
            for s in range(steps):
                t = s / steps
                x, y, r = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, width((i + t) / n) * self.kx / 2
                self.d.ellipse([x - r, y - r, x + r, y + r], fill=fill)
        return self

    def curve(self, pts, width=1.0, closed=False, fill=255):
        pts = smooth(pts, closed=closed)
        return self.line(pts + pts[:2] if closed else pts, width, fill)

    def poly(self, pts, fill=255):
        self.d.polygon(self.at(pts), fill=fill)
        return self

    def blob(self, pts, fill=255):
        return self.poly(smooth(pts, closed=True), fill)

    def oval(self, x, y, rx, ry=None, width=None, fill=255):
        """Round (x, y); width = only its rim."""
        ry = rx if ry is None else ry
        return self.arc(x, y, rx, ry, 0, 360, width, fill)

    def arc(self, x, y, rx, ry, a, b, width=None, fill=255):
        """Degrees, 0 = right, 90 = down."""
        n = max(12, int(abs(b - a) / 4))
        pts = [(x + rx * math.cos(math.radians(a + (b - a) * i / n)), y + ry * math.sin(math.radians(a + (b - a) * i / n))) for i in range(n + 1)]
        return self.poly(pts, fill) if width is None else self.line(pts, width, fill)

    def dot(self, x, y, r=.5, fill=255):
        return self.oval(x, y, r, fill=fill)

    def note(self, x, y, k=1.0, flag=True, up=6.0):
        """An eighth note with its head at (x, y)."""
        head = [(x + 1.45 * k * math.cos(a) * math.cos(-.4) - .95 * k * math.sin(a) * math.sin(-.4),
                 y + 1.45 * k * math.cos(a) * math.sin(-.4) + .95 * k * math.sin(a) * math.cos(-.4)) for a in np.linspace(0, math.tau, 24)]
        self.poly(head)
        self.line([(x + 1.2 * k, y - .3 * k), (x + 1.2 * k, y - up * k)], .5 * k)
        if flag:
            self.curve([(x + 1.2 * k, y - up * k), (x + 2.1 * k, y - (up - 1.6) * k), (x + 3.3 * k, y - (up - 2.8) * k), (x + 2.7 * k, y - (up - 4.4) * k)],
                       lambda t: (.95 - .7 * t) * k)
        return self

    def clef(self, x, y, k=1.0):
        """A treble clef, 24 units high at k 1, its upper left corner at (x, y)."""
        pts = [(5.2, 14.6), (4.1, 16), (3.5, 13.9), (5.7, 12), (8.2, 13.9), (7.7, 17.2), (4.7, 18.4), (1.7, 16.4), (1.5, 12.8), (4.2, 9.2),
               (6.9, 6.2), (6.9, 2.6), (5.5, 1.3), (4.2, 4), (4.7, 9), (6, 18.6), (5.9, 21.8), (4.3, 22.9)]
        self.curve([(x + a * k, y + b * k) for a, b in pts], lambda t: (1.15 if .3 < t < .72 else .8) * k)
        return self.dot(x + 3.5 * k, y + 21.6 * k, 1.15 * k)

    def drop(self, x, y, k=1.0):
        """A drop, its tip at (x, y), 4 units high at k 1."""
        return self.blob([(x, y), (x + .75 * k, y + 1.6 * k), (x + 1.25 * k, y + 2.8 * k), (x, y + 4.1 * k), (x - 1.25 * k, y + 2.8 * k), (x - .75 * k, y + 1.6 * k)])

    def cut(self, other):
        """Take another ink away."""
        a = np.asarray(self.img, int) - np.asarray(other.img, int)
        self.img = Image.fromarray(np.clip(a, 0, 255).astype('uint8'), 'L')
        self.d = ImageDraw.Draw(self.img)
        return self

    def new(self):
        out = Ink(self.w, self.h, big=self.big)
        out.kx, out.ky = self.kx, self.ky
        return out

    @property
    def mask(self):
        """0..1, h x w."""
        a = np.asarray(self.img, float) / 255
        return a.reshape(self.h, self.big, self.w, self.big).mean((1, 3))


# ------------------------------------------------------------------ looks

def ramp(t, *colors):
    """t 0..1 through the colours, h x w x 3."""
    t = np.clip(t, 0, 1) * (len(colors) - 1)
    i = np.minimum(t.astype(int), len(colors) - 2)
    c = np.array([rgb(x) for x in colors])
    return c[i] + (c[i + 1] - c[i]) * (t - i)[..., None]


def picture(color, alpha):
    a = np.clip(alpha, 0, 1) * 255
    a[a < 7] = 0
    return Image.fromarray(np.dstack([np.clip(color, 0, 255), a]).round().astype('uint8'), 'RGBA')


def flat(mask, color, strength=1.0):
    return picture(np.broadcast_to(rgb(color), mask.shape + (3,)), mask * strength)


def blur(mask, r):
    return np.asarray(Image.fromarray((np.clip(mask, 0, 1) * 255).astype('uint8'), 'L').filter(ImageFilter.GaussianBlur(r)), float) / 255


def metal(mask, *colors, r=1.0, tilt=.25):
    """Lit from the upper left; colours from its shadow to its highlight (silver when none are given)."""
    colors = colors or (STEEL, 'B4C4DA', SILVER, BRIGHT)
    b = blur(mask, r)
    gy, gx = np.gradient(b)
    v = np.linspace(0, 1, mask.shape[0])[:, None]
    light = .6 + (gx + gy * 1.3) * 1.9 * r + (.5 - v) * tilt
    return picture(ramp(light, *colors), mask)


def glow(mask, r, color, strength=.6):
    b = blur(np.pad(mask, 0), r)
    return flat(np.clip(b * 1.6, 0, 1), color, strength)


def edge(mask, color=NIGHT, strength=1.0, r=1):
    """An outline r pixels wide round the shape (to lay under it)."""
    m = mask > .3
    out = m.copy()
    for _ in range(r):
        p = np.pad(out, 1)
        out = p[1:-1, 1:-1] | p[:-2, 1:-1] | p[2:, 1:-1] | p[1:-1, :-2] | p[1:-1, 2:]
    return flat(out.astype(float), color, strength)


def stack(*layers):
    out = Image.new('RGBA', layers[0].size, (0, 0, 0, 0))
    for layer in layers:
        out.alpha_composite(layer)
    return out


def soft_noise(w, h, scale, seed, wrap=False):
    """Smooth noise 0..1; wrap = it tiles sideways."""
    rnd = np.random.RandomState(seed)
    gw = max(2, round(w / scale))
    g = rnd.rand(int(h / scale) + 3, gw + 3)
    if wrap:
        g[:, gw:] = g[:, :3]
    y, x = np.mgrid[0:h, 0:w].astype(float)
    x, y = x * gw / w, y / scale
    x0, y0 = x.astype(int), y.astype(int)
    fx, fy = x - x0, y - y0
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    return (g[y0, x0] * (1 - fx) + g[y0, x0 + 1] * fx) * (1 - fy) + (g[y0 + 1, x0] * (1 - fx) + g[y0 + 1, x0 + 1] * fx) * fy


# ------------------------------------------------------------------ the letters of fate: 14 of them, each in a 6 x 10 square

LETTERS = [                                                         # bent thread: loops, knots and drops
    [((.8, 9), (3, 10), (5, 7.4), (3, 4.6), (1, 2.4), (3, 0), (5, 2)), ((3, 4.6), (3, 7.4))],
    [((3, 3), (3, 10)), ((.6, 0), (1.2, 2.4), (3, 3.4), (4.8, 2.4), (5.4, 0)), ((1, 7), (5, 7))],
    [((5.2, 1.4), (2, .6), (.8, 5), (2, 9.4), (5.2, 8.6)), ((3, 3.4), (4.4, 5), (3, 6.6), (1.8, 5), (3, 3.4))],
    [((1, 0), (1.2, 6), (3, 8), (4.8, 6), (5, 0)), ((3, 8), (3, 10)), ((1.6, 10), (4.4, 10))],
    [((3, 0), (.8, 4), (3, 6.4), (5.2, 4), (3, 0)), ((3, 6.4), (3, 10))],
    [((1, 10), (1, 3), (3, .6), (5, 3), (5, 10)), ((3, 4), (3, 7.4))],
    [((.8, 1), (5.2, 1)), ((3, 1), (3, 8), (1.2, 10)), ((3, 5), (5.2, 5.4), (5, 8))],
    [((.8, .6), (4.6, 2.6), (4.6, 5.6), (1.4, 6), (1.4, 8.6), (5.2, 10))],
    [((3, 0), (3, 3)), ((3, 3), (.9, 5.4), (3, 8), (5.1, 5.4), (3, 3)), ((1.6, 10), (4.4, 10))],
    [((1, 1), (1, 7), (3, 9), (5, 7), (5, 1)), ((3, 2.4), (3, 5.4))],
    [((3, 10), (3, 5), (.8, 3), (2, .6), (3, 2.6), (4, .6), (5.2, 3), (3, 5))],
    [((1, 0), (1, 10)), ((5, 1), (2.6, 3), (2.6, 7), (5, 9))],
    [((1, 0), (4.8, 1.6), (1.4, 4), (4.8, 6), (1.6, 8), (3, 10))],
    [((5, 3), (3, 1), (1, 3.4), (3, 5.6), (5, 3)), ((5, 3), (4.8, 8), (2.4, 10), (1, 8.4))],
]


def letter(ink, which, x, y, k=1.0, width=.8, angle=0.0):
    """A letter round (x, y); angle in degrees, clockwise."""
    c, s = math.cos(math.radians(angle)), math.sin(math.radians(angle))
    for stroke in LETTERS[which % len(LETTERS)]:
        pts = [((a - 3) * k, (b - 5) * k) for a, b in stroke]
        pts = [(x + a * c - b * s, y + a * s + b * c) for a, b in pts]
        (ink.curve if len(pts) > 2 else ink.line)(pts, width * k)
    return ink
