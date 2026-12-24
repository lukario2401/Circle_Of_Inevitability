"""Things carved like a medallion: drawn from the front, each part domed and lit by itself, then made solid in steps, pixel for pixel. And bitten:
a bite takes a mouthful out of the picture and out of the body, with the marks of the teeth at its rim. Only for what is always turned to
whoever looks (TailDevourerFx.facing): behind it is flat.

    c = Carving()                                                   32 units wide and high, two pixels a unit, y down
    c.put(lambda ink: ink.oval(16, 16, 8), 'D98A1E FFC83A FFF3A0', high=5, soft=8)      one part: how high it stands, how soft its edge falls
    c.paint(lambda ink: ink.line(...), '5A2010')                    only colour on what is there
    c.sink(lambda ink: ink.line(...), 1.2)                          a groove
    bitten(name, says, carve, bites, flesh)                         registers name_0 whole, name_1 .. _3 bitten; one picture holds all four
"""
import math

import numpy as np

from kit import CELL, PLATES, Thing, art, plate, shelf  # noqa: F401
from textures import Ink, mix, ramp, smooth, soft_noise

highest = shelf('highest')
N, BIG = 64, 2                                                         # pixels of the picture; drawn so many times finer
UNITS, STEP = 32, 1.5                                                 # units across; how deep one step of the relief is
BACK = 1.6
_far = {}


def _distance(mask):
    """How far (units) each place inside is from the rim."""
    n = mask.shape[0]
    p = np.pad(mask, 1)
    rim = p[1:-1, 1:-1] & ~(p[:-2, 1:-1] & p[2:, 1:-1] & p[1:-1, :-2] & p[1:-1, 2:])
    out = np.zeros(mask.shape)
    ys, xs = np.nonzero(rim)
    if not len(ys):
        return out
    at = np.argwhere(mask)
    for i in range(0, len(at), 2048):
        q = at[i:i + 2048]
        d = np.sqrt(((q[:, None, 0] - ys) ** 2 + (q[:, None, 1] - xs) ** 2).min(1).astype(float))
        out[q[:, 0], q[:, 1]] = (d + .5) * UNITS / n
    return out


class Carving:
    def __init__(self):
        n = N * BIG
        self.h, self.c, self.seed = np.zeros((n, n)), np.zeros((n, n, 3)), 1
        self.y, self.x = (np.mgrid[0:n, 0:n] + .5) * UNITS / n

    def _mask(self, draw):
        if not callable(draw):
            return draw
        ink = Ink(N * BIG, units=(UNITS, UNITS), big=2)
        draw(ink)
        return ink.mask > .5

    def put(self, draw, colors, high=3.0, soft=3.0, base=0.0, gloss=.3, grain=.12, scale=5, rim=.3, over=True, light=None, tilt=.0):
        """high: how far its middle stands above 'base' (a number or a field). soft: how broad its rounded edge is. rim: how dark its outline. light: a field added to its light. over False: only where it stands higher."""
        self.seed += 1
        m = self._mask(draw)
        d = _distance(m)
        t = np.clip(d / max(soft, .01), 0, 1)
        z = np.broadcast_to(base, m.shape) + high * np.sqrt(np.clip(1 - (1 - t) ** 2, 0, 1)) + tilt * (UNITS / 2 - self.y) / UNITS
        k = UNITS / z.shape[0]
        gy, gx = np.gradient(z, k)
        gx, gy = (np.where(m, np.clip(g, -3, 3), 0) for g in (gx, gy))
        n = np.sqrt(1 + gx ** 2 + gy ** 2)
        lit = (.55 * gx + .72 * gy + .55) / n                          # from the upper left, and from before it
        lit = .22 + .62 * np.clip(lit, 0, 1.25) + gloss * np.clip((lit - .86) / .2, 0, 1) ** 2
        lit += (soft_noise(*m.shape[::-1], scale * BIG, self.seed * 7) - .5) * grain * 2 - rim * smooth(.9, .0, d)
        if light is not None:
            lit = lit + light
        take = m if over else m & (z > self.h)
        self.c = np.where(take[..., None], ramp(lit, *colors.split()), self.c)
        self.h = np.where(take, np.maximum(z, .3), self.h)
        return self

    def paint(self, draw, colors, k=1.0, light=None, on=None):
        """Colour on what is there already (on: only within this drawing). light: a field that picks from the colours."""
        m = self._mask(draw) & (self.h > 0)
        if on is not None:
            m &= self._mask(on)
        colors = colors.split()
        c = ramp(np.broadcast_to(.5 if light is None else light, m.shape), *(colors * 2 if len(colors) == 1 else colors))
        self.c = mix(self.c, c, m * k)
        return self

    def sink(self, draw, deep=1.0, dark=.55):
        """A groove, or a hole in it."""
        m = self._mask(draw) & (self.h > 0)
        self.h = np.where(m, np.maximum(.3, self.h - deep), self.h)
        self.c = np.where(m[..., None], self.c * dark, self.c)
        return self

    def hole(self, draw):
        self.h = np.where(self._mask(draw), 0, self.h)
        return self

    def bite(self, cx, cy, r, flesh, teeth=13, turn=0.0, deep=2.1):
        """A mouthful gone: a round of teeth marks, and inside the rim what it is made of."""
        dx, dy = self.x - cx, self.y - cy
        a = np.arctan2(dy, dx) + math.radians(turn)
        rim = r + r * .17 * (np.abs(np.sin(a * teeth / 2)) ** .75 - .62) + .25 * np.sin(a * 3 + r)      # every tooth has left its own round mark
        d = np.hypot(dx, dy) - rim
        there = self.h > 0
        band = there & (d >= 0) & (d < deep)
        t = np.clip(d / deep, 0, 1)
        lit = .92 - t * .62 + (soft_noise(*self.h.shape[::-1], 4, 5) - .5) * .3
        self.c = np.where(band[..., None], ramp(lit, *flesh.split()), self.c)
        self.h = np.where(band, np.maximum(.3, self.h * (.42 + .45 * t)), self.h)
        self.h = np.where(d < 0, 0, self.h)
        edge = there & (d >= deep) & (d < deep + .7)
        self.c = np.where(edge[..., None], self.c * .45, self.c)
        return self

    def small(self):
        """(height, colour) at the size of the picture."""
        h = self.h.reshape(N, BIG, N, BIG)
        filled = (h > 0).mean((1, 3)) >= .5
        w = (h > 0)[..., None]
        c = (self.c.reshape(N, BIG, N, BIG, 3) * w).sum((1, 3)) / np.maximum(1, w.sum((1, 3)))
        return np.where(filled, np.where(h > 0, h, 0).max((1, 3)), 0), c


def _rects(m):
    """The cells of a mask as few rectangles: (row, col, row end, col end)."""
    free, out = m.copy(), []
    n, k = m.shape
    for r in range(n):
        for q in range(k):
            if not free[r, q]:
                continue
            q1 = q
            while q1 < k and free[r, q1]:
                q1 += 1
            r1 = r + 1
            while r1 < n and free[r1, q:q1].all():
                r1 += 1
            r2 = r                                                     # the other way round: down first
            while r2 < n and free[r2, q]:
                r2 += 1
            q2 = q + 1
            while q2 < k and free[r:r2, q2].all():
                q2 += 1
            if (r2 - r) * (q2 - q) > (r1 - r) * (q1 - q):
                r1, q1 = r2, q2
            free[r:r1, q:q1] = False
            out.append((r, q, r1, q1))
    return out


def solid(m, name, h, pic, where=(0, 0, 1, 1), size=32.0, middle=(0, 16, 0)):
    """The relief as panels. where: the part of the plate that shows it."""
    n = h.shape[0]
    k = size / n
    q = np.ceil(h / STEP - .25).astype(int) * (h > 0)
    q = np.where((h > 0) & (q < 1), 1, q)
    cx, cy, cz = middle
    X, Y, Z = lambda c: cx + size / 2 - c * k, lambda r: cy + size / 2 - r * k, lambda s: cz - s * STEP * size / 32
    U, W = lambda c: where[0] + (where[2] - where[0]) * c / n, lambda r: where[1] + (where[3] - where[1]) * r / n
    back = BACK * size / 32
    count = [0]

    def put(side, x0, x1, y0, y1, z0, z1, u0, v0, u1, v1):
        """One face of a box that is no box: nothing here is turned, so the file stays small."""
        lo, hi = ([round(min(a, b) + o, 2) for (a, b), o in zip(((x0, x1), (y0, y1), (z0, z1)), (8, 0, 8))], [round(max(a, b) + o, 2) for (a, b), o in zip(((x0, x1), (y0, y1), (z0, z1)), (8, 0, 8))])
        m.elements.append((f'{name}{count[0]}', lo, hi, {side: (pic, u0, v0, u1, v1)}, None))
        count[0] += 1
    for s in range(1, q.max() + 1):
        for r0, c0, r1, c1 in _rects(q == s):
            put('north', X(c0), X(c1), Y(r0), Y(r1), Z(s), Z(s), U(c0), W(r0), U(c1), W(r1))
    for r0, c0, r1, c1 in _rects(q > 0):
        put('south', X(c0), X(c1), Y(r0), Y(r1), cz + back, cz + back, U(c1), W(r0), U(c0), W(r1))
    p = np.pad(q, 1)
    for flat in (False, True):                                         # the steps between them: upright walls, then lying ones
        g = p.T if flat else p
        for a in range(n + 1):
            r = 1
            while r <= n:
                left, right = g[r, a], g[r, a + 1]
                if left == right:
                    r += 1
                    continue
                r1 = r + 1
                while r1 <= n and g[r1, a] == left and g[r1, a + 1] == right:
                    r1 += 1
                hi, lo = max(left, right), min(left, right)
                near, far = Z(hi), cz + back if lo == 0 else Z(lo)
                own = a - 1 if left > right else a                     # the row of pixels that stands higher
                if flat:                                               # a lies between two rows; the one above is 'left'
                    put('down' if left > right else 'up', X(r - 1), X(r1 - 1), Y(a), Y(a), near, far, U(r1 - 1), W(own + .2), U(r - 1), W(own + .8))
                else:
                    put('west' if left > right else 'east', X(a), X(a), Y(r - 1), Y(r1 - 1), near, far, U(own + .2), W(r - 1), U(own + .8), W(r1 - 1))
                r = r1


def bitten(name, says, carve, bites=((27, 6, 8.2), (6, 27.5, 7.6), (7, 7, 7)), flesh='7A4A20 E8B060 FFF0C8', register=highest):
    """carve(c) draws the whole thing. bites: (x, y, r[, teeth]) of the first, the second and the third mouthful."""
    made = []

    def stages():
        if not made:
            for f in range(4):
                c = Carving()
                carve(c)
                for i, b in enumerate(bites[:f]):
                    c.bite(*b[:3], flesh, *(b[3:4] or (13,)), turn=17 * i + 5)
                made.append(c.small())
        return made

    def picture_():
        out = np.zeros((2 * N, 2 * N, 4))
        for f, (h, c) in enumerate(stages()):
            r, q = f // 2 * N, f % 2 * N
            out[r:r + N, q:q + N, :3], out[r:r + N, q:q + N, 3] = c, (h > 0) * 255.
        return art.Image.fromarray(np.clip(out, 0, 255).round().astype('uint8'), 'RGBA')
    picture_.__name__ = name
    plate(picture_)

    def models():
        out = []
        for f, (h, _) in enumerate(stages()):
            m = Thing(f'{says}. {("Whole", "One mouthful gone", "Two mouthfuls gone", "What is left of it")[f]}. .frames(4), never smooth. Pivot 8,16,8 = its middle; turn its front to whoever looks')
            m.flip = True
            solid(m, 'p', h, '@' + name, (f % 2 / 2, f // 2 / 2, f % 2 / 2 + .5, f // 2 / 2 + .5))
            out.append(m)
        return out
    models.__name__ = name
    return register(models)
