"""The Last Hourglass's world models (ModelFx), drawn by item/artifacts/uniqueness/last_hourglass/HourglassFx and HourglassSky, and
the sand that combat/SandBody dresses bodies in.

Writes models/model_fx/last_hourglass/*.json, textures/model_fx/last_hourglass/*.png and textures/entity/sand_body/*.png.
All are made of the same few things: grey sand and ash, old glass, blackened bronze, and ember only at the end.

  glass_shards_0..3     the two bulbs in pieces: whole, burst, thrown out, falling            pivot 8, 8, 8 (the neck)
  sand_wave_0..2        a ring of sand running outward: swell, crest, spilled
  dust_ring             a flat ragged ring of blown sand
  clock_face            a clock of sand on the ground, a sign for each Hour at its quarters (its top to the front)
  clock_hand            its worn hand; at rest it points to the front
  dial_0..2             a small standing clock: whole, cracked, in pieces                     pivot 8, 8, 8
  dial_hand             the hand for it, up at rest                                           pivot 8, 8, 8 (the hub)
  sand_glass_0..4       a small hourglass running out                                        pivot 8, 8, 8
  filed_sheet           a sheet pressed out of sand, with a seal on it                        pivot 8, 8, 8
  stamp_obsolete, stamp_void   seals of sand: a worn-out blade struck through; an arrow that arrives nowhere   pivot 8, 8, 8
  sand_arms_0..3        arms of sand closed over someone like a bud, opening
  sand_heap_0..2        a heap growing
  sand_figure_0..5, sand_beast_0..5   a body of sand crumbling from the head down
  sand_pillar           a pillar two blocks tall, to be raised out of the ground
  sand_stream           sand pouring down (moving texture)
  sand_ribbon           a ribbon of sand winding up round a body
  sand_crust_0..2       sand climbing up someone's legs
  hollow_breast         a black hole in a breast with sand running out of it                  pivot 8, 8, 8, its front to the front
  time_ripple_0..1      a ring of still air: whole, and jumped apart
  heart_dust_0..2       a heart of sand: whole, cracked, falling                               pivot 8, 8, 8
  black_hand            the clock hand that kills: its point is its foot
  death_dial            a black dial on the ground, ember in its cracks
  ash_flake_0..2        three flakes of ash (kinds, not steps)                                pivot 8, 8, 8
  ember_coal            a piece of the end, still burning                                     pivot 8, 8, 8
  ember_horizon         a skyline of dunes with the last light behind it, all round whoever stands inside
  great_horn_0..2       the great horn: cracked, more cracked, broken                          pivot 8, 8, 8, its mouth to the front

Run from any directory:  python3 tools/model_gen/last_hourglass/fx.py            writes everything
                         python3 tools/model_gen/last_hourglass/fx.py --sheet out.png   and draws a contact sheet of it
Needs Pillow and numpy.
"""
import json
import math
import os
import random
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..'))
from modelkit import Model, Texture, lerp, ramp  # noqa: E402

ASSETS = os.path.join(HERE, '../../../src/main/resources/assets/circle_of_inevitability')
FOLDER = 'last_hourglass/'

# ------------------------------------------------------------------ colours

ASH, PALE, GRAIN, GLINT = (140, 138, 132), (201, 197, 186), (74, 72, 67), (157, 163, 106)
GLASS, BRONZE, VERDIGRIS, WORN = (220, 232, 238), (58, 51, 43), (94, 127, 112), (138, 111, 71)
EMBER, HOT, SOOT, CREAM = (200, 85, 43), (255, 178, 96), (26, 23, 21), (226, 222, 211)
CLEAR = (0, 0, 0, 0)


def noise(n, seed, octaves=(4, 8, 16), wrap=True):
    """n x n of soft noise, 0..1, that joins with itself at its edges."""
    rnd, out, total = np.random.RandomState(seed), np.zeros((n, n)), 0
    for i, cells in enumerate(octaves):
        g = rnd.rand(cells, cells)
        t = np.arange(n) * cells / n
        a, f = t.astype(int), t % 1
        f = f * f * (3 - 2 * f)
        b = (a + 1) % cells
        rows = g[a] * (1 - f)[:, None] + g[b] * f[:, None]
        out += (rows[:, a] * (1 - f) + rows[:, b] * f) / 2 ** i
        total += 1 / 2 ** i
    out /= total
    return (out - out.min()) / (out.max() - out.min())


SOFT, SPECK = noise(128, 5, (3, 6, 12, 32)), np.random.RandomState(9).rand(128, 128)


def sandy(x, y, light=0.0, glint=0.008):
    """The colour of one grain: soft drifts, sharp grains, now and then a dark one, seldom a living glint."""
    s = SOFT[y % 128, x % 128]
    c = lerp((118, 115, 109), PALE, (s - .22) * 1.5 + light)
    k = SPECK[y % 128, x % 128]
    if k > .965:
        c = lerp(c, GRAIN, .62)
    elif k > .84:
        c = lerp(c, GRAIN, .2)
    elif k < glint:
        c = lerp(c, GLINT, .8)
    elif k < .13:
        c = lerp(c, CREAM, .4)
    return c


def solid(c, a=255):
    return (int(c[0]), int(c[1]), int(c[2]), int(max(0, min(255, a))))


# ------------------------------------------------------------------ the shared texture: 256 x 256, zones of 64 pixels (4 uv)

def materials():
    t = Texture(FOLDER + 'materials', 256, 256)

    def sand(light):
        return lambda tx, ty, x, y, f: solid(sandy(x + int(light * 90), y, light))

    def bronze(tx, ty, x, y, f):
        s, k = SOFT[y * 2 % 128, x * 2 % 128], SPECK[y, x]
        c = lerp((34, 30, 27), (78, 68, 55), s)
        if s > .62:
            c = lerp(c, VERDIGRIS, (s - .62) * 1.9)
        if k > .93:
            c = lerp(c, WORN, .8)
        return solid(c)

    def horn(tx, ty, x, y, f):
        s, k = SOFT[(y * 2 + 40) % 128, x % 128], SPECK[y + 40, x]
        c = lerp((92, 80, 64), (176, 160, 130), s * .9)
        if y % 32 < 3:
            c = lerp(c, (52, 45, 37), .7)
        if s < .2 or k > .95:
            c = lerp(c, VERDIGRIS, .55)
        if k < .03:
            c = (44, 38, 33)
        return solid(c)

    def glass(tx, ty, x, y, f):
        near = min(tx, 1 - tx, ty, 1 - ty)
        streak = 1 if abs((x - y) % 47 - 23) < 2 else 0
        return solid(GLASS, 200 if near < .05 else 60 + 70 * streak)

    def shards(tx, ty, x, y, f):
        """Four broken pieces of glass, 32 pixels each."""
        n, u, v = (x // 32) + 2 * (y // 32), (x % 32 + .5) / 2, (y % 32 + .5) / 2
        poly = [[(1, 2), (14, 1), (10, 15), (4, 11)], [(3, 1), (15, 6), (8, 15)], [(2, 4), (9, 1), (15, 13), (1, 14)], [(7, 0), (13, 9), (9, 15), (1, 8)]][n]
        edge = 99
        for (ax, ay), (bx, by) in zip(poly, poly[1:] + poly[:1]):
            edge = min(edge, ((bx - ax) * (v - ay) - (by - ay) * (u - ax)) / math.hypot(bx - ax, by - ay))
        if edge < 0:
            return CLEAR
        shine = abs(u + v * .6 - 13) < 1.3
        return solid(lerp(GLASS, (255, 255, 255), .6 if edge < .8 or shine else 0), 240 if edge < .8 else 150 if shine else 78)

    def embers(tx, ty, x, y, f):
        s = abs(SOFT[y * 2 % 128, x * 2 % 128] - .5)
        c = lerp((58, 53, 50), SOOT, SPECK[y, x])
        if s < .05:
            c = lerp(HOT, EMBER, s / .05)
        elif s < .1:
            c = lerp(EMBER, c, (s - .05) / .05)
        return solid(c)

    def black(tx, ty, x, y, f):
        k = SPECK[y, x + 60]
        return solid(lerp((14, 12, 12), (44, 38, 34), k ** 3))

    def streaks(tx, ty, x, y, f):
        """Blown sand: long grains along u, thinning out to both edges (v)."""
        across = 1 - abs(ty * 2 - 1)
        s = SOFT[y * 4 % 128, (x + y * 37) % 128]
        k = SPECK[y, (x // 5 + y * 7) % 128]
        a = 255 * min(1, across * 2.2) * (.5 + .5 * (k > .35)) * (.65 + .35 * s)
        return solid(sandy(x, y, .1), a if k > .16 else 0)

    def fades(tx, ty, x, y, f):
        """Sand that thins out upward, grain by grain."""
        k = SPECK[y + 30, x + 30]
        return solid(sandy(x, y, .05), 255) if k < ty * 1.25 else CLEAR

    def still(tx, ty, x, y, f):
        """Air in which time has slipped: cold and faint."""
        across = 1 - abs(ty * 2 - 1)
        return solid(lerp((150, 168, 176), GLASS, across), 40 + 175 * across ** 2)

    zones = [('sand', sand(0)), ('light', sand(.22)), ('dark', sand(-.42)), ('bronze', bronze), ('horn', horn), ('glass', glass), ('shards', shards), ('embers', embers),
             ('black', black), ('streaks', streaks), ('fades', fades), ('still', still)]
    for i, (name, paint) in enumerate(zones):
        t.zone(name, i % 4 * 4, i // 4 * 4, i % 4 * 4 + 4, i // 4 * 4 + 4, paint)
    return t


# ------------------------------------------------------------------ building: coordinates round 0, feet at y 0, the front at -Z

def unit(v):
    v = np.array(v, float)
    return v / max(1e-9, np.linalg.norm(v))


class Shape(Model):
    """modelkit's Model with pieces turned freely, several textures, and models larger than 48 pixels (ModelFx's 'enlarge')."""

    def __init__(self, name, tex, credit, seed=1):
        super().__init__(FOLDER + name, tex, 'The Last Hourglass: ' + credit)
        self.rnd, self.others, self.wide = random.Random(seed), {}, 1.0

    def window(self, zone, w, h):
        """A spot of a material as many of its pixels wide as the face is, so grains stay the same size."""
        if zone not in ('sand', 'light', 'dark', 'bronze', 'horn', 'embers', 'black'):
            return self.tex.uv(zone)
        u0, v0, u1, v1 = self.tex.zones[zone]
        k = 32 / self.tex.w                                                          # two of its pixels to one of the model's
        w, h = min(u1 - u0, max(.125, w * k)), min(v1 - v0, max(.125, h * k))
        u, v = u0 + self.rnd.random() * (u1 - u0 - w), v0 + self.rnd.random() * (v1 - v0 - h)
        return [u, v, u + w, v + h]

    def box(self, c, size, zone, turn=None, faces=None, skip=()):
        """A box round c, turned by a matrix. zone: a material, or {side: material or uv}."""
        c, (w, h, d) = np.array(c, float) + (8, 0, 8), size
        dims = {'north': (w, h), 'south': (w, h), 'east': (d, h), 'west': (d, h), 'up': (w, d), 'down': (w, d)}
        look = {s: (faces or {}).get(s, zone) for s in dims if s not in skip}
        uv = {s: z if isinstance(z, list) else self.window(z, *dims[s]) for s, z in look.items() if z}
        e = self.cube('p%d' % len(self.elements), c - np.array(size) / 2, c + np.array(size) / 2, 'sand', faces=uv, skip=[s for s in dims if s not in uv])
        if turn is not None:
            m = np.array(turn, float)
            y = math.asin(max(-1, min(1, -m[2, 0])))
            e['rotation'] = {'x': round(math.degrees(math.atan2(m[2, 1], m[2, 2])), 3), 'y': round(math.degrees(y), 3),
                             'z': round(math.degrees(math.atan2(m[1, 0], m[0, 0])), 3), 'origin': [round(v, 4) for v in c]}
        return e

    def panel(self, c, up, normal, w, h, front, back=None, thick=0.0, edge=None):
        """A sheet whose front looks along 'normal'. back: its other side (None: it has none)."""
        n = unit(normal)
        u = np.array(up, float) - n * np.dot(up, n)
        u = unit(u)
        m = np.column_stack([np.cross(n, u), u, -n])
        c = np.array(c, float) - n * thick / 2
        if edge is None:
            return self.box(c, (w, h, thick), front, m, {'south': back}, () if back else ('south',) if False else ('east', 'west', 'up', 'down')) if back \
                else self.box(c, (w, h, thick), front, m, skip=('south', 'east', 'west', 'up', 'down'))
        return self.box(c, (w, h, thick), edge, m, {'north': front, 'south': back or front})

    def use(self, other):
        """Another texture for faces: returns its key."""
        key = self.others.setdefault(other.name, (str(len(self.others) + 1), other))[0]
        return key

    def picture(self, e, side, other, uv=(0, 0, 16, 16)):
        e['faces'][side] = {'uv': [round(v, 4) for v in uv], 'texture': '#' + self.use(other)}

    def json(self):
        most = max(abs(v - 8) for e in self.elements for k in ('from', 'to') for v in e[k])
        k = max(1.0, self.wide, math.ceil(most / 23.9 * 100) / 100)
        kept = self.elements
        if k > 1:
            small = lambda p: [round(8 + (v - 8) / k, 4) for v in p]
            self.elements = [{**e, 'from': small(e['from']), 'to': small(e['to']), **({'rotation': {**e['rotation'], 'origin': small(e['rotation']['origin'])}} if 'rotation' in e else {})} for e in kept]
        data = super().json()
        self.elements = kept
        if k > 1:
            data['enlarge'] = k
        for key, other in self.others.values():
            data['textures'][key] = other.id()
        used = {f['texture'] for e in kept for f in e['faces'].values()}
        if '#0' not in used:
            del data['textures']['0']
            data['textures']['particle'] = next(iter(self.others.values()))[1].id()
        return data

    def save(self, root, suffix=''):
        """As modelkit's, on one line: they are many boxes, and nobody edits them by hand."""
        path = os.path.join(root, 'models/model_fx', self.name + suffix + '.json')
        data = self.json()
        with open(path, 'w') as f:
            json.dump(data, f, separators=(',', ':'))
        return path


def around(turn, r, y=0.0):
    """A point on a circle: turn 0 = the front, and on to the right."""
    a = turn * math.tau
    return np.array([math.sin(a) * r, y, -math.cos(a) * r])


def spun(axis, degrees):
    a, i, m = math.radians(degrees), 'xyz'.index(axis), np.eye(3)
    j, k = (i + 1) % 3, (i + 2) % 3
    m[j, j], m[j, k], m[k, j], m[k, k] = math.cos(a), -math.sin(a), math.sin(a), math.cos(a)
    return m


def lathe(s, rows, zone, segs=8, back=None, dent=None, c=(0, 0, 0), lap=1.05):
    """A round skin through (radius, height) rows, the top first."""
    for i, ((r0, y0), (r1, y1)) in enumerate(zip(rows, rows[1:])):
        for q in range(segs):
            k = dent(i, q) if dent else 1
            a, b = around((q + .5) / segs, r0 * k, y0), around((q + .5) / segs, r1 * k, y1)
            up = a - b
            side = around((q + .5) / segs + .25, 1)
            tall = np.linalg.norm(up)
            wide = 2 * max(r0, r1) * k * math.tan(math.pi / segs) * lap
            n = np.cross(up, side)
            n = n if np.dot(n, around((q + .5) / segs, 1)) + n[1] * .01 > 0 else -n
            s.panel(np.array(c) + (a + b) / 2, up, n, wide, tall * lap, zone, back)


# ------------------------------------------------------------------ the glass

def bulb(y):
    """The hourglass's own outline, y -8..8 from its neck."""
    a = abs(y) / 8
    return 1.0 + 4.9 * math.sin(min(1, a * 1.12) * math.pi / 2) ** 1.6 * (1 - max(0, a - .82) * 1.4)


def glass_shards(mat):
    frames = []
    for f in range(4):
        s = Shape('glass_shards', mat, 'the glass bursts.', 3)
        rnd = random.Random(12)
        for side in (-1, 1):
            for row in range(4):
                y = side * (1.3 + row * 1.9)
                for q in range(9):
                    turn = (q + row * .5 + rnd.random() * .3) / 9
                    size, n = 2.2 + rnd.random() * 2.4, rnd.randrange(4)
                    speed, axis, by = .6 + rnd.random() * .9, unit([rnd.random() - .5 for _ in range(3)]), 200 + rnd.random() * 260
                    out = around(turn, 1)
                    far = (0, 3.2, 9.5, 13.5)[f] * speed
                    at = around(turn, bulb(y)) + out * far + (0, 8 + y + side * far * .22 - (0, 0, 1.5, 9)[f], 0)
                    a = math.radians((0, 14, 60, 100)[f] / 100 * by)
                    k = np.array([[0, -axis[2], axis[1]], [axis[2], 0, -axis[0]], [-axis[1], axis[0], 0]])
                    m = np.eye(3) + math.sin(a) * k + (1 - math.cos(a)) * k @ k
                    u0, v0, _, _ = mat.zones['shards']
                    uv = [u0 + n % 2 * 2, v0 + n // 2 * 2, u0 + n % 2 * 2 + 2, v0 + n // 2 * 2 + 2]
                    e = s.panel(at, m @ np.array([0, 1, 0]), m @ out, size, size, uv, [uv[2], uv[1], uv[0], uv[3]])
        frames.append(s)
    return frames


def sand_glass(mat):
    """A small hourglass that runs out: bronze, glass, and what is left of the sand."""
    frames = []
    for f in range(5):
        s = Shape('sand_glass', mat, 'a hit is filed: the sand runs until it is due.', 4)
        left = 1 - f / 4
        for y in (-1, 1):
            s.box((0, 8 + y * 7.4, 0), (9.4, 1.2, 9.4), 'bronze', spun('y', 0))
            s.box((0, 8 + y * 7.4, 0), (9.4, 1.18, 9.4), 'bronze', spun('y', 45))
            s.box((0, 8 + y * 6.5, 0), (6.4, .9, 6.4), 'bronze', spun('y', 22.5))
        for q in range(4):
            s.box(around(q / 4 + .125, 5.2, 8), (.9, 14, .9), 'bronze', spun('y', 45))
            s.box(around(q / 4 + .125, 5.2, 8), (1.4, 1.4, 1.4), 'bronze', spun('y', 0))
        k = .66
        for y0, y1 in ((6, 3.4), (3.4, 1.2), (1.2, -1.2), (-1.2, -3.4), (-3.4, -6)):
            lathe(s, [(bulb(y0 * 1.3) * k + .2, 8 + y0), (bulb(y1 * 1.3) * k + .2, 8 + y1)], 'glass', 8)
        top, low = 8 + .5 + 4.6 * left, 8 - 6 + 4.4 * (1 - left)
        for i in range(3):                                                       # above: three rounds, each as wide as the glass there
            h = (top - 8.4) / 3
            y = 8.4 + h * (i + .5)
            w = max(.2, bulb((y - 8) * 1.3) * k * 1.5)
            for a in (0, 45):
                s.box((0, y, 0), (w, max(.02, h), w), 'light' if i == 2 else 'sand', spun('y', a))
        for i in range(3):                                                       # below: a heap
            h = (low - 2) / 3
            w = 5.4 * (1 - i * .27)
            for a in (0, 45):
                s.box((0, 2 + h * (i + .5), 0), (w, max(.02, h), w), 'light' if i == 2 else 'sand', spun('y', a))
        s.box((0, 5.6, 0), (.5 if f < 4 else .02, 5.6, .5 if f < 4 else .02), 'light')
        frames.append(s)
    return frames


# ------------------------------------------------------------------ on the ground

def sand_wave(mat):
    frames = []
    segs, r = 22, 17.0
    for f in range(3):
        s = Shape('sand_wave', mat, 'a wave of sand runs outward.', 6)
        rnd = random.Random(8)
        for q in range(segs):
            k = .95 + .3 * math.sin(q * 1.9) + (rnd.random() - .5) * .3
            high, lip, back = ((2.4, .8, 6), (7.4, 4.2, 8), (1.6, 3.4, 10))[f]
            high *= k
            t, out = q / segs, around(q / segs, 1)
            hollow = (0, 1.7, .3)[f]                                             # the face it runs with is hollow, and its crest leans over
            foot, mid, crest = around(t, r + 2.2, 0), around(t, r + .9 - hollow, high * .5), around(t, r + 1 + lip * .3, high)
            heel, tip = around(t, r - back, 0), around(t, r + 1 + lip, high * (.8 if f < 2 else .2))
            wide = 2 * math.pi * r / segs * 1.24
            for a, b, z, n, behind in ((foot, mid, 'dark', out, None), (mid, crest, 'sand', out - (0, .3, 0), None), (heel, crest, 'fades', -out + (0, 1.4, 0), None), (tip, crest, 'light', (0, 1, 0) + out * .2, 'dark')):
                up = (b - a) if z != 'fades' else (a - b)
                s.panel((a + b) / 2, up, n, wide, np.linalg.norm(b - a) * 1.06, z, behind)
            for i in range(2):                                                   # grains flung off the crest
                g = around(t + (rnd.random() - .5) / segs, r + lip + 1 + rnd.random() * 3 * (f + .3), high * (.7 + rnd.random() * .8))
                w = .5 + rnd.random() * .8
                s.box(g, (w, w, w), 'light', spun('y', rnd.random() * 90))
        frames.append(s)
    return frames


def dust_ring_plate():
    t = Texture(FOLDER + 'dust_ring', 128, 128)
    ragged = noise(128, 21, (8, 16, 32))

    def paint(tx, ty, x, y, f):
        dx, dy = tx * 2 - 1, ty * 2 - 1
        r, a = math.hypot(dx, dy), math.atan2(dy, dx)
        n = ragged[int(r * 60) % 128, int((a / math.tau + .5) * 127.9)]
        edge = .9 + .08 * n
        if r > edge or r < .5:
            return CLEAR
        body = (r - .5) / (edge - .5)
        k = SPECK[y, x]
        return solid(sandy(x, y, .1 * body), 255 * min(1, body ** 1.6 * 1.25)) if k < .25 + body * .8 else CLEAR
    t.zone('all', 0, 0, 16, 16, paint)
    return t


def flat(name, plate, credit, size=46.0, y=.25):
    s = Shape(name, plate, credit)
    s.panel((0, y, 0), (0, 0, -1), (0, 1, 0), size, size, 'all')
    return s


def ink(px, points, w):
    """How dark a line through these points is at px (0..1), w wide."""
    best = 9
    for (ax, ay), (bx, by) in zip(points, points[1:]):
        l2 = (bx - ax) ** 2 + (by - ay) ** 2
        t = 0 if l2 == 0 else max(0, min(1, ((px[0] - ax) * (bx - ax) + (px[1] - ay) * (by - ay)) / l2))
        best = min(best, math.hypot(px[0] - ax - t * (bx - ax), px[1] - ay - t * (by - ay)))
    return max(0, min(1, (w - best) / (w * .5)))


def sign(hour, u, v):
    """The four signs (u, v from its middle, -1..1, v up): a rising sun, a full one, a sinking one, a skull-like moon."""
    r, a = math.hypot(u, v), math.atan2(v, u)
    rays = lambda r0, r1, lo=0: r0 < r < r1 and abs((a / math.tau * 8) % 1 - .5) > .3 and v > lo
    if hour == 0:
        return (r < .5 and v > -.05) or rays(.64, .95, .02) or (abs(v + .16) < .07 and abs(u) < .95)
    if hour == 1:
        return r < .46 or rays(.6, .98, -9)
    if hour == 2:
        return (abs(r - .5) < .1 and v < .02) or (abs(v - .1) < .07 and abs(u) < .95) or (abs(v + .7) < .06 and abs(u) < .4) or (abs(v + .92) < .05 and abs(u) < .2)
    return r < .8 and math.hypot(u - .34, v - .2) > .62


def clock_plate():
    """The great clock face: rings, sixty worn ticks, twelve strokes, and a sign for the Hours at 9, 12, 3 and 6."""
    n = 160
    t = Texture(FOLDER + 'clock_face', n, n)
    worn = noise(128, 33, (5, 10, 20))

    def paint(tx, ty, x, y, f):
        u, v = tx * 2 - 1, 1 - ty * 2
        r, a = math.hypot(u, v), (math.atan2(u, v) / math.tau) % 1                 # a: 0 = the front, clockwise
        w = worn[int(ty * 127), int(tx * 127)]
        if r > .985 - .05 * w:
            return CLEAR
        c, cut, high = sandy(x, y, -.05), 0.0, 0.0
        for ring, wide in ((.93, .016), (.80, .012), (.44, .012)):
            cut = max(cut, 1 - abs(r - ring) / wide)
        q = (a * 60) % 1
        if .83 < r < .9 and min(q, 1 - q) < .16:
            cut = 1
        h = (a * 12 + .5) % 1 - .5
        number = round(a * 12) % 12
        if number % 3 and .55 < r < .76 and abs(h) * r * 6.28 / 12 < .022 + (r - .55) * .05:
            cut = 1
        for hour, turn in ((0, .75), (1, 0), (2, .25), (3, .5)):
            cx, cy = math.sin(turn * math.tau) * .62, math.cos(turn * math.tau) * .62
            if sign(hour, (u - cx) / .155, (v - cy) / .155):
                cut = 1
        for spoke in range(4):                                                    # a faint star in the middle
            if r < .42 and abs(((a * 8 + .5) % 1) - .5) * r < .012 + .03 * (.42 - r):
                high = .8
        for line in (((-.1, .15), (-.35, .42), (-.3, .66), (-.55, .82)), ((.12, -.2), (.33, -.3), (.42, -.62), (.7, -.7)), ((.33, -.3), (.62, -.12))):
            cut = max(cut, ink((u, v), line, .014) * .9)
        cut *= 1 if w > .3 else .45                                                # eaten away here and there
        c = lerp(lerp(c, GRAIN, max(0, cut) * .95), CREAM, high * .6)
        body = .86 if r < .93 else 1
        gone = SPECK[y % 128, x % 128] > 1.25 - max(0, r - .9) * 5 - (.34 if w < .16 else 0)
        return solid(c, 0 if gone else 255 * body)
    t.zone('all', 0, 0, 16, 16, paint)
    return t


def clock_face(mat, plate):
    s = Shape('clock_face', mat, 'the clock of sand whose hand points at the Hour.', 9)
    s.picture(s.panel((0, .3, 0), (0, 0, -1), (0, 1, 0), 46, 46, 'sand'), 'north', plate)
    rnd = random.Random(5)
    for q in range(36):                                                          # the rim: a low wall of heaped sand, broken in places
        if q in (4, 5, 17, 26):
            continue
        h = .7 + rnd.random() * 1.1
        s.box(around(q / 36, 22.3, h / 2), (4.1, h, 1.5 + rnd.random()), 'sand', spun('y', -q * 10) @ spun('x', rnd.random() * 10 - 5), {'up': 'light'}, ('down',))
    for q in range(4):                                                           # a stone at each quarter
        s.box(around(q / 4, 22.6, 1.3), (3.6, 2.6, 3.0), 'bronze', spun('y', -q * 90 + 4), {'up': 'dark'}, ('down',))
        s.box(around(q / 4, 22.6, 2.9), (2.2, .8, 1.8), 'dark', spun('y', -q * 90 - 8), {'up': 'light'}, ('down',))
    for i, (w, h) in enumerate(((5, .9), (3.4, 1.8))):
        for a in (0, 45):
            s.box((0, h / 2 + .3, 0), (w, h, w), 'bronze', spun('y', a), {'up': 'bronze'}, ('down',))
    return s


def clock_hand(mat):
    """A long hand, worn thin, a bite out of it, its point like a spade."""
    s = Shape('clock_hand', mat, 'the hand of the clock of sand.', 2)
    y = 2.6
    s.box((0, y, 5.0), (2.0, .7, 5.0), 'bronze')                                 # the tail, with a ring at its end
    for q in range(8):
        p = around(q / 8, 1.7)
        s.box((p[0], y, 8.6 + p[2]), (1.6, .8, .8), 'bronze', spun('y', -q * 45))
    s.box((0, y, 0), (2.6, 1.0, 2.6), 'bronze', spun('y', 45))
    s.box((0, y + .1, -4.2), (1.7, .7, 7.0), 'bronze')
    s.box((-.45, y, -9.0), (.8, .7, 3.0), 'bronze')                              # eaten nearly through
    s.box((.05, y, -12.2), (1.4, .7, 4.0), 'bronze')
    s.box((0, y, -15.4), (3.8, .8, 3.8), 'bronze', spun('y', 45))
    s.box((0, y, -18.6), (1.2, .7, 4.6), 'bronze')
    s.box((0, y, -21.0), (.6, .5, 1.6), 'dark')
    for i, z in enumerate((-2.5, -6, -13, -16.2)):                               # sand lies on it and runs off
        s.box((.2 * (-1) ** i, y + .5, z), (1.3, .4, 1.6), 'light', spun('y', i * 25))
    return s


def small_plate():
    """The small dial: like the great one, only what is read from afar."""
    n = 64
    t = Texture(FOLDER + 'dial', n, n)

    def paint(tx, ty, x, y, f):
        u, v = tx * 2 - 1, 1 - ty * 2
        r, a = math.hypot(u, v), (math.atan2(u, v) / math.tau) % 1
        if r > .97:
            return CLEAR
        h = abs((a * 12 + .5) % 1 - .5) * r * 6.28 / 12
        cut = .8 < r < .86 or (.52 < r < .74 and h < (.055 if round(a * 12) % 3 == 0 else .025))
        if r > .88:
            return solid(lerp(BRONZE, WORN if SPECK[y, x] > .8 else VERDIGRIS, SOFT[y, x] * .5))
        return solid(lerp(sandy(x, y, .15), GRAIN, .95 if cut else 0))
    t.zone('all', 0, 0, 16, 16, paint)
    return t


def dial(mat, plate):
    """The small dial in a grid of pieces, so that it can break."""
    frames, n, size = [], 4, 15.0
    for f in range(3):
        s = Shape('dial', mat, 'a small clock of sand standing in the air.', 3)
        rnd = random.Random(14)
        for i in range(n):
            for j in range(n):
                cell = size / n
                x, y = (i - (n - 1) / 2) * cell, (j - (n - 1) / 2) * cell
                out, fall, tilt = rnd.random(), rnd.random(), rnd.random() - .5
                k = (0, .7, 5.0)[f]
                at = (x * (1 + .06 * k * (.4 + out)), 8 + y + k * (.1 * y / size - (fall * 2.4 if f == 2 else 0)), (tilt * .9 * k))
                m = spun('z', tilt * 13 * k) @ spun('x', (out - .5) * 16 * k)
                e = s.box(at, (cell, cell, 1.4), 'dark', m, skip=('east', 'west', 'up', 'down'))
                u0, v0 = 16 * i / n, 16 * (n - 1 - j) / n
                w = 16 / n
                s.picture(e, 'south', plate, (u0, v0, u0 + w, v0 + w))
                s.picture(e, 'north', plate, (16 - u0 - w, v0, 16 - u0, v0 + w))
        for q in range(20):                                                       # its rim goes to pieces with it
            p, a, b = around((q + .5) / 20, 7.25), rnd.random(), rnd.random() - .5
            k = (0, .7, 5.0)[f]
            s.box((p[0] * (1 + .05 * k * a), 8 - p[2] - (a * 13 if f == 2 else 0), b * .9 * k), (2.4, .8, 2.1), 'bronze', spun('z', -(q + .5) * 18 + b * 14 * k))
        frames.append(s)
    return frames


def dial_hand(mat):
    s = Shape('dial_hand', mat, 'the hand of the small clock.', 2)
    for z in (-1.1, 1.1):
        s.box((0, 8, z), (1.5, 1.5, .5), 'bronze', spun('z', 45))
        s.box((0, 10.4, z), (.8, 4.2, .4), 'black')
        s.box((0, 12.6, z), (1.6, 1.6, .4), 'black', spun('z', 45))
        s.box((0, 6.7, z), (.7, 1.6, .4), 'black')
    return s


# ------------------------------------------------------------------ seals and paper

def seal_plate(name, draw):
    n = 64
    t = Texture(FOLDER + name, n, n)
    worn = noise(128, 71, (6, 12, 24))

    def paint(tx, ty, x, y, f):
        u, v = tx * 2 - 1, 1 - ty * 2
        r, a = math.hypot(u, v), math.atan2(v, u)
        w = worn[y * 2, x * 2]
        if r > .95 + .03 * math.sin(a * 9) - .07 * (w > .8):
            return CLEAR
        cut = max(1 - abs(r - .8) / .05, draw(u, v))
        light = .28 if u * -.5 + v * .7 > 0 and r > .84 else 0
        c = lerp(sandy(x, y, .1 + light), (52, 49, 45), max(0, min(1, cut)) * (.95 if w > .22 else .5))
        if r > .9 and u * -.5 + v * .7 < 0:
            c = lerp(c, GRAIN, .5)
        return solid(c)
    t.zone('all', 0, 0, 16, 16, paint)
    return t


def draw_obsolete(u, v):
    """A sword, notched and broken off, and a heavy stroke through it."""
    blade = ink((u, v), ((-.34, -.42), (.12, .14)), .11)
    guard = ink((u, v), ((-.46, -.2), (-.12, -.5)), .08)
    rest = ink((u, v), ((.24, .26), (.44, .5)), .09)
    return max(blade, guard, rest, ink((u, v), ((-.52, .46), (.52, -.4)), .1))


def draw_void(u, v):
    """An arrow that comes, breaks into dots and never arrives at its ring."""
    shaft = ink((u, v), ((-.66, 0), (-.22, 0)), .08)
    dots = max(ink((u, v), ((x, 0), (x, 0)), w) for x, w in ((-.04, .08), (.1, .055)))
    r = math.hypot(u - .42, v)
    return max(shaft, dots, 1 - abs(r - .22) / .07, ink((u, v), ((-.2, 0), (-.36, .17)), .07), ink((u, v), ((-.2, 0), (-.36, -.17)), .07),
               ink((u, v), ((-.6, 0), (-.72, .13)), .05), ink((u, v), ((-.6, 0), (-.72, -.13)), .05))


def seal(mat, plate, name, credit):
    """A round seal of pressed sand, thick, with a crumbling edge."""
    s = Shape(name, mat, credit, 7)
    e = s.box((0, 8, 0), (15, 15, .1), 'sand', skip=('east', 'west', 'up', 'down'))
    e['from'][2], e['to'][2] = 8 - 1.05, 8 + 1.05
    s.picture(e, 'north', plate)
    s.picture(e, 'south', plate)
    for q in range(18):
        p = around(q / 18, 6.75)
        s.box((p[0], 8 - p[2], 0), (2.5, .8, 1.9 - (q * 7 % 5) * .08), 'dark' if 5 < q < 14 else 'light', spun('z', -q * 20))
    return s


def sheet_plate():
    t = Texture(FOLDER + 'filed_sheet', 48, 64)

    def paint(tx, ty, x, y, f):
        edge = min(x, 47 - x, y, 63 - y)
        if edge < 1 + 2 * SOFT[y, x * 2] - (SPECK[y, x] > .5):
            return CLEAR
        c = lerp(sandy(x, y, .35, 0), CREAM, .35)
        written = 14 <= y <= 46 and y % 5 < 2 and 7 < x < (40 if (y // 5) % 3 else 29) and SPECK[y, x // 2] > .12
        if (6 <= y <= 9 and 14 < x < 34) or written:
            c = lerp(c, GRAIN, .8)
        r = math.hypot(x - 34, y - 50)
        if r < 7.5:
            c = lerp(BRONZE, WORN, .75 if abs(r - 5.4) < .8 or (r < 3.4 and abs(x - 34) <= abs(y - 50) * .8 + .5) else .1)
        return solid(c)
    t.zone('all', 0, 0, 16, 16, paint)
    return t


def filed_sheet(mat, plate):
    s = Shape('filed_sheet', mat, 'the hit is filed: a sheet pressed out of sand.')
    rows = [(16, 0), (11.5, .1), (7, -.35), (2.6, -1.3), (0, -2.5)]
    for i, ((y0, z0), (y1, z1)) in enumerate(zip(rows, rows[1:])):
        a, b = np.array((0, y0, z0)), np.array((0, y1, z1))
        up = a - b
        n = np.cross(np.array((1, 0, 0)), up) * 1
        n = n if n[2] < 0 else -n
        e = s.panel((a + b) / 2, up, n, 12, np.linalg.norm(up) * 1.01, 'light', 'light')
        v0, v1 = (16 - y0), (16 - y1)
        s.picture(e, 'north', plate, (0, v0, 16, v1))
        s.picture(e, 'south', plate, (16, v0, 0, v1))
    return s


# ------------------------------------------------------------------ bodies of sand

def heap_rows(r, h):
    return [(r * .08, h), (r * .34, h * .82), (r * .68, h * .42), (r, h * .06), (r * 1.12, -.2)]


def heap(s, r, h, seed=0, zone='sand', segs=10):
    rnd = np.random.RandomState(seed).rand(6, segs)
    rows = heap_rows(r, h)
    lathe(s, rows[:2], 'light', segs, dent=lambda i, q: .9 + .2 * rnd[i, q])
    s.panel((0, h * 1.0, 0), (0, 0, 1), (0, 1, 0), r * .3, r * .3, 'light')
    lathe(s, rows[1:], zone, segs, dent=lambda i, q: .88 + .24 * rnd[i + 1, q], lap=1.12)


def sand_heap(mat):
    frames = []
    for f, (r, h) in enumerate(((2.5, .6), (7, 4.4), (10.5, 3.4))):
        s = Shape('sand_heap', mat, 'a heap of sand.', 5)
        heap(s, r, h)
        rnd = random.Random(4)
        for i in range(14):                                                      # loose grains round it
            w = .5 + rnd.random()
            s.box(around(rnd.random(), r * (1 + rnd.random() * .45), w * .3), (w, w * .7, w), ('light', 'dark', 'sand')[i % 3], spun('y', rnd.random() * 90))
        frames.append(s)
    return frames


PERSON = [((x, y, z), (4, 4, 4)) for x in (-2, 2) for y in (30, 26) for z in (-2, 2)] \
    + [((x, y, 0), (4, 4, 4)) for x in (-2, 2) for y in (22, 18, 14)] + [((x, y, 0), (4, 4, 4)) for x in (-6, 6) for y in (22, 18, 14)] \
    + [((x, y, 0), (3.96, 4, 3.96)) for x in (-2, 2) for y in (10, 6, 2)]
BEAST = [((x, y, z), (4, 4, 4)) for x in (-2, 2) for y in (18, 14) for z in (-13, -9)] \
    + [((x, y, z), (5, 5, 5)) for x in (-2.5, 2.5) for y in (13.5, 8.5) for z in (-4.5, .5, 5.5)] + [((x, y, z), (3.4, 3.6, 3.4)) for x in (-3, 3) for z in (-5, 6) for y in (5, 1.8)]


def crumbling(mat, name, parts, credit):
    """A body in lumps. The higher a lump is the sooner it goes: it leans out, falls, and is a part of the heap."""
    frames = []
    top = max(p[1] for p, _ in parts)
    low = min(p[1] for p, _ in parts)
    for f in range(6):
        s, t = Shape(name, mat, credit, 11), f / 5
        rnd = random.Random(23)
        for i, ((x, y, z), size) in enumerate(parts):
            begin = (top - y) / (top - low) * .62 + rnd.random() * .06
            q = max(0.0, min(1.0, (t - begin) / .34))
            turn, lean, tilt = rnd.random(), rnd.random(), rnd.random() - .5
            out = around(turn, (1.5 + 6 * lean) * q)
            h = y + (size[1] * .2 - y) * q * q
            k = 1.03 - .62 * q
            rough = .3 * rnd.random()
            e = s.box((x + out[0], h, z + out[2]), [v * k + rough * q for v in size], ('sand', 'light', 'dark', 'sand')[i % 4], spun('x', tilt * 80 * q) @ spun('z', (lean - .5) * 90 * q),
                      {'up': 'light', 'down': 'dark'})
        heap(s, 2 + 8.5 * t, .15 + 4.6 * t ** 1.5, 2)
        frames.append(s)
    return frames


def limb(s, points, wide, zone='sand'):
    """A chain of boxes through points, thinner towards its end."""
    for i, (a, b) in enumerate(zip(points, points[1:])):
        w = wide * (1 - .13 * i)
        up = b - a
        side = np.cross(up, (0, 0, 1)) if abs(unit(up)[2]) < .9 else np.array([1, 0, 0])
        s.panel((a + b) / 2, up, side, w, np.linalg.norm(up) + w * .35, zone, zone, w, zone)


def sand_arms(mat):
    """Seven arms round a middle: 0 folded over it like a bud, 1 reaching up, 2 parted, 3 let go and sinking."""
    frames = []
    bends = ((5.5, 7.6, 5.4, 1.4), (6, 7.4, 6.4, 4.6), (6.6, 10, 13, 16.5), (7, 11, 15, 18.5))
    highs = ((0, 11, 21, 27), (0, 12, 24, 34), (0, 9, 15, 17), (-1, 3, 3.4, .6))
    for f in range(4):
        s = Shape('sand_arms', mat, 'arms of sand open and someone stands up between them.', 13)
        rnd = random.Random(6)
        for q in range(7):
            t, k = (q + rnd.random() * .3) / 7, .82 + rnd.random() * .3
            pts = [around(t + .012 * i, r, h * k) for i, (r, h) in enumerate(zip(bends[f], highs[f]))]
            limb(s, pts, 3.5, 'sand' if q % 2 else 'dark')
            way = unit(pts[-1] - pts[-2])
            side = unit(np.cross(way, around(t, 1)))
            palm = pts[-1] + way * 1.2
            s.panel(palm, way, around(t, 1), 3.4, 3.4, 'light', 'light', 1.6, 'sand')
            for i in range(4):                                                    # fingers: curled in at first, then spread
                spread = (i - 1.5) * (.22 if f < 2 else .42)
                curl = (-.7, -.15, .25, .3)[f]
                d = unit(way + side * spread + around(t, 1) * curl)
                root = palm + way * 1.5 + side * (i - 1.5) * .95
                s.panel(root + d * 1.4, d, around(t, 1), .8, 3.1, 'light', 'light', .8, 'sand')
        heap(s, (8, 9, 10.5, 12)[f], (3, 2.4, 1.8, 1.4)[f], 3)
        frames.append(s)
    return frames


def sand_crust(mat):
    """Plates of sand climbing a body that is 8 pixels wide."""
    frames = []
    for f in range(3):
        s = Shape('sand_crust', mat, 'the years climb up its legs.', 17)
        rnd = random.Random(31)
        high = (4, 13, 23)[f]
        for i in range(58):
            t, h = rnd.random(), rnd.random() ** 1.3
            y = h * high
            w = (3.6 - 1.7 * h) * (.7 + .5 * rnd.random())
            r = 5.2 - .7 * h + rnd.random() * .4
            s.panel(around(t, r, y + .3), (0, 1, 0) + around(t, .2), around(t, 1) + (0, .25, 0), w, w * 1.35, ('sand', 'light', 'dark')[i % 3], None, .9, 'dark')
        heap(s, 7.5 + f, 1.2 + .5 * f, 8)
        frames.append(s)
    return frames


def heart_dust(mat):
    shape = ['0110110', '1111111', '1111111', '0111110', '0011100', '0001000']
    frames = []
    for f in range(3):
        s = Shape('heart_dust', mat, 'a heart is gone for good.', 19)
        rnd = random.Random(2)
        for j, row in enumerate(shape):
            for i, on in enumerate(row):
                a, b, c = rnd.random(), rnd.random(), rnd.random() - .5
                if on == '0':
                    continue
                left = i + (j % 2) * .5 < 3.2                                     # the crack runs down its middle, jagged
                x, y = (i - 3) * 2, 8 + (2.5 - j) * 2
                part = (0, .55, .9)[f] * (-1 if left else 1)
                fall = (0, 0, 4 + 9 * a)[f]
                k = (1, 1, .5 + .3 * b)[f]
                zone = 'light' if (j == 1 and i == 1) or (j == 1 and i == 2) else 'dark' if j > 2 and i > 3 else 'sand'
                s.box((x + part + (c * 6 if f == 2 else 0), y - fall, c * (0, .4, 5)[f]), (2 * k, 2 * k, 2.6 * k), zone, spun('z', c * (0, 8, 90)[f] - part * 7))
        frames.append(s)
    return frames


# ------------------------------------------------------------------ sand in the air

def stream_plate():
    n, h, many = 16, 64, 8
    t = Texture(FOLDER + 'stream', n, h, frames=many, frametime=1, interpolate=False)
    grains = [(random.Random(i).random() * 16, random.Random(i + 900).random() * 64, 1 + random.Random(i + 50).randrange(4)) for i in range(130)]

    def paint(tx, ty, x, y, f):
        mid = 1 - abs(tx * 2 - 1)
        dense = SPECK[(y - f * 8) % 64, x + 20]
        a = 0
        if mid > .35 and dense < mid * 1.05:
            a = 235
        for gx, gy, long in grains:
            if int(gx) == x and (y - int(gy) - f * 8) % 64 < long and abs(gx - 8) < 7 * (.55 + .45 * ((gy * 7) % 1)):
                a = 255
        fade = min(1, ty * 9, (1 - ty) * 5)
        return solid(sandy(x * 3, (y - f * 8) % 64, .12), a if SPECK[y, x] < fade * 1.1 else 0)
    t.zone('all', 0, 0, 16, 16, paint)
    return t


def sand_stream(plate):
    s = Shape('sand_stream', plate, 'sand pours down.')
    for a in (0, 60, 120):
        m = spun('y', a)
        s.panel((0, 16, 0), (0, 1, 0), m @ np.array([0, 0, -1]), 8, 32, 'all', 'all')
    return s


def sand_ribbon(mat):
    s = Shape('sand_ribbon', mat, 'a ribbon of sand winds up round someone.', 21)
    steps, turns = 46, 1.9
    for arm in range(2):
        for i in range(steps):
            t0, t1 = i / steps, (i + 1) / steps
            at = lambda t: around(t * turns + arm / 2, 11 - 3.2 * t + math.sin(t * 9) * .5, .8 + 30 * t)
            a, b = at(t0), at(t1)
            mid, way = (a + b) / 2, b - a
            out = unit(mid * (1, 0, 1))
            wide = (1.6 + 4.4 * math.sin(math.pi * (t0 + t1) / 2)) * (1 if arm == 0 else .55)
            u0, v0, u1, v1 = mat.zones['streaks']
            u = u0 + (i % 6) / 6 * (u1 - u0)
            uv = [u, v0, u + (u1 - u0) / 6, v1]
            s.panel(mid, np.cross(out, way), out, np.linalg.norm(way) * 1.12, wide, uv, uv)
    return s


def time_ripple(mat):
    frames = []
    for f in range(2):
        s = Shape('time_ripple', mat, 'time jumps.', 22)
        rnd = random.Random(40)
        for ring, (r, wide) in enumerate(((13, 5.2), (19, 3.2))):
            many = 14 if ring == 0 else 18
            for q in range(many):
                a, b, c = rnd.random() - .5, rnd.random() - .5, rnd.random() - .5
                t = q / many + f * a * .05
                at = around(t, r + f * b * 5, .5 + f * c * 6)
                s.panel(at, around(t, 1) + (0, f * c * .5, 0), (0, 1, 0), 2 * math.pi * r / many * (1.03 if f == 0 else .8), wide, 'still', 'still')
        frames.append(s)
    return frames


def hollow_breast(mat):
    s = Shape('hollow_breast', mat, 'it has been hollowed out.', 24)
    for a in (0, 45):
        s.box((0, 8, 0), (5.2, 5.2, .3), 'black', spun('z', a))
    rnd = random.Random(3)
    for q in range(13):
        p = around((q + rnd.random() * .4) / 13, 3.1 + rnd.random() * .6)
        w = 1.2 + rnd.random() * 1.1
        s.box((p[0], 8 - p[2], -.35), (w, w * .8, .7 + rnd.random() * .6), ('sand', 'light', 'dark')[q % 3], spun('z', rnd.random() * 90))
    for i, (x, w, h) in enumerate(((-.7, .8, 5), (.6, 1.1, 7.5), (1.6, .5, 4))):   # and it runs out
        s.box((x, 6.4 - h / 2, -.5 - .1 * i), (w, h, .35), 'light' if i == 1 else 'sand')
    return s


def sand_pillar(mat):
    s = Shape('sand_pillar', mat, 'health runs level.', 26)
    rnd = np.random.RandomState(7).rand(9, 10)
    rows = [(4.4, 30.6)] + [(4.2 + .5 * math.sin(i * 2.1), 30 - i * 3.8) for i in range(9)]
    lathe(s, rows, 'sand', 10, dent=lambda i, q: .94 + .12 * rnd[i % 9, q], lap=1.1)
    for a in (0, 45):
        s.box((0, 30.6, 0), (7.0, .5, 7.0), 'light', spun('y', a))
        s.box((0, 31.0, 0), (4.4, .5, 4.4), 'light', spun('y', a + 22))
    for i in range(12):
        s.box(around(i / 12 + .02, 4.7, 5 + i * 13 % 25), (1.0, 2.4, .7), 'dark' if i % 2 else 'light', spun('y', -i * 30))
    return s


# ------------------------------------------------------------------ the end

def black_hand(mat):
    """The same hand as the clock's, grown, black, ember in its cracks. Its point is at y 0."""
    s = Shape('black_hand', mat, 'the hand that cannot miss.', 28)
    rows = [(1.0, 0, 5), (2.4, 4.5, 4), (6.2, 8.2, 6.2), (2.6, 14.5, 9), (1.8, 23, 9), (2.8, 30.5, 7)]
    for i, (w, y, h) in enumerate(rows):
        if i == 2:
            s.box((0, y + 1, 0), (5, 5, 1.6), 'black', spun('z', 45), {'north': 'embers', 'south': 'embers'})
            s.box((0, y + 1, 0), (2.6, 2.6, 2.1), 'embers', spun('z', 45))
        else:
            s.box((0, y + h / 2, 0), (w, h, 1.3 if i else .8), 'black', None, {'north': 'embers', 'south': 'embers'} if i in (3, 5) else {})
    for x in (-1.9, 1.9):
        s.box((x, 24, 0), (.7, 5, .9), 'black', spun('z', -6 if x > 0 else 6))
    for q in range(10):
        p = around(q / 10, 3.4)
        s.box((p[0], 40.4 - p[2], 0), (2.3, 1.1, 1.2), 'black', spun('z', -q * 36))
    s.box((0, 40.4, 0), (1.8, 1.8, 1.6), 'embers', spun('z', 45))
    return s


def death_plate():
    t = Texture(FOLDER + 'death_dial', 128, 128)

    def paint(tx, ty, x, y, f):
        u, v = tx * 2 - 1, 1 - ty * 2
        r, a = math.hypot(u, v), (math.atan2(u, v) / math.tau) % 1
        if r > .97 or r < .1:
            return CLEAR
        h = abs((a * 12 + .5) % 1 - .5) * r * 6.28 / 12
        ring = max(1 - abs(r - .9) / .045, 1 - abs(r - .5) / .02)
        mark = .58 < r < .82 and h < (.05 if round(a * 12) % 3 == 0 else .02) * (1.4 - r * .6)
        crack = max(ink((u, v), line, .02) for line in (((.05, .12), (.2, .4), (.12, .62), (.3, .92)), ((-.1, -.05), (-.44, -.16), (-.6, -.44), (-.9, -.4)), ((.12, -.08), (.4, -.3), (.42, -.7), (.62, -.76)), ((-.44, -.16), (-.62, .12))))
        k = SPECK[y, x]
        if crack > .15:
            return solid(lerp(EMBER, HOT, crack), 255 * min(1, crack * 1.6))
        if mark or ring > 0:
            return solid(lerp(WORN if mark else (92, 78, 60), SOOT, k * .55), 255)
        return solid(lerp(SOOT, GRAIN, k * .35), 215 if k < 1.05 - .55 * abs(r - .72) else 0)
    t.zone('all', 0, 0, 16, 16, paint)
    return t


def ash_flake(mat):
    frames = []
    for f, parts in enumerate((((0, 0, 0), (1.6, .7, 20), (-1.7, .5, -26)), ((0, 0, 0), (1.5, .3, 34)), ((0, 0, 0), (1.3, .5, 18), (2.6, 1.4, 40)))):
        s = Shape('ash_flake', mat, 'a flake of ash.', 30 + f)
        s.flip = True
        for i, (x, y, a) in enumerate(parts):
            w = (2.6, 1.8, 1.4)[i]
            s.box((x, 8 + y, 0), (w, .22, (3.0, 2.2, 2.6)[f] * (1 - .2 * i)), ('dark', 'sand', 'embers' if f == 2 else 'dark')[i], spun('z', a))
        frames.append(s)
    return frames


def ember_coal(mat):
    s = Shape('ember_coal', mat, 'a piece of the end.', 34)
    for i, (c, w) in enumerate((((0, 8, 0), 4), ((1.6, 8.8, .6), 2.8), ((-1.4, 7.4, -.9), 2.6), ((.3, 6.6, 1.6), 2.2))):
        s.box(c, (w, w * .8, w), 'embers', spun('y', i * 37) @ spun('x', i * 23))
    return s


def horizon_plate():
    """Dunes and broken towers, black, the last light behind them. It joins with itself."""
    n, h = 256, 64
    t = Texture(FOLDER + 'ember_horizon', n, h)
    rnd = random.Random(77)
    ground = [14 + 6 * math.sin(x / n * math.tau * 2 + 1) + 4 * math.sin(x / n * math.tau * 5) + 2.4 * math.sin(x / n * math.tau * 11 + 2) for x in range(n)]
    low = list(ground)                                                           # the light stands behind the dunes, not behind each tower
    for x0, w, up in ((22, 7, 13), (31, 4, 8), (74, 10, 9), (118, 5, 19), (125, 9, 7), (170, 6, 12), (205, 12, 8), (219, 4, 15), (238, 6, 7)):
        for x in range(x0, x0 + w):
            ground[x] += up - (rnd.random() * 4 if x < x0 + w - 1 else 5)

    def paint(tx, ty, x, y, f):
        high = h - 1 - y
        if high < ground[x]:
            near = ground[x] - high
            c = lerp((74, 40, 28), SOOT, near / 3)
            return solid(c, 245 * min(1, (high + 1) / 9))
        over = (high - low[x]) / (h - 22)
        sun = math.exp(-(((x - 118 + n / 2) % n - n / 2) / 34) ** 2)
        glow = max(0, min(1, 1 - over)) ** 1.7 * (.5 + .5 * sun)
        band = .82 + .18 * SOFT[high * 3 % 128, (x // 2) % 128]
        c = ramp([(0, (92, 44, 36)), (.45, EMBER), (1, HOT)], glow * 1.15)
        return solid(c, 225 * glow * band * min(1, (h - 1 - high) / 10))
    t.zone('all', 0, 0, 16, 16, paint)
    return t


def ember_horizon(plate):
    s = Shape('ember_horizon', plate, 'the last light all round.')
    segs, r = 24, 44.0
    for q in range(segs):
        c = around((q + .5) / segs, r, 26)
        s.panel(c, (0, 1, 0), -around((q + .5) / segs, 1), 2 * r * math.tan(math.pi / segs) * 1.002, 2 * math.pi * r / 4, [16 * q / segs, 0, 16 * (q + 1) / segs, 16])
    return s


def great_horn(mat):
    """A horn as long as a house once it is scaled: bent like a ram's, banded, eaten, cracked; at the last call it goes to pieces."""
    frames, many = [], 22
    for f in range(3):
        s = Shape('great_horn', mat, 'the horn at the beginning, the middle and the end.', 36)
        rnd = random.Random(9)
        bits = [(rnd.random() - .5, rnd.random() - .5, rnd.random() - .5, rnd.random()) for _ in range(8)]
        pts, rs = [], []
        for i in range(many + 1):
            t = i / many
            a = math.radians(-48 - 212 * t)                                      # from the mouthpiece in front, back and up, and forward over it
            r = 10.5 + 7 * t
            pts.append(np.array([2.5 * math.sin(t * 5), 6 + r * math.sin(a), 1 - r * math.cos(a)]))
            rs.append(.8 + 2.9 * t ** 1.3 + 4.2 * max(0, (t - .8) / .2) ** 1.8)
        for i in range(many):
            a, b = pts[i], pts[i + 1]
            way = b - a
            axis = unit(way)
            side = unit(np.array([1.0, 0, 0]) - axis * axis[0])
            other = np.cross(axis, side)
            piece = min(7, i * 8 // many)
            p = bits[piece]
            apart = (0, .55, 1)[f]
            shift = np.array([p[0] * 5, -p[3] * (.6 if f == 1 else 11), p[1] * 5]) * apart
            turn = spun('x', p[0] * 50 * apart ** 2) @ spun('z', p[2] * 60 * apart ** 2)
            pivot = pts[min(many, piece * many // 8 + 1)]
            band = i % 4 == 3 or i == many - 1
            for q in range(8):
                ang = math.tau * (q + .5) / 8
                out = side * math.cos(ang) + other * math.sin(ang)
                r0, r1 = rs[i], rs[i + 1]
                if band:
                    r0, r1 = r0 + .35, r1 + .35
                m0, m1 = a + out * r0, b + out * r1
                gone = (i, q) in ((9, 2), (9, 3), (10, 2), (18, 6), (19, 6), (20, 6), (21, 6), (21, 1), (5, 1), (13, 4), (14, 4))
                if gone:
                    continue
                up = m1 - m0
                nrm = np.cross(up, np.cross(axis, out))
                nrm = nrm if np.dot(nrm, out) > 0 else -nrm
                c = pivot + turn @ ((m0 + m1) / 2 - pivot) + shift
                s.panel(c, turn @ up, turn @ nrm, 2 * max(r0, r1) * math.tan(math.pi / 8) * 1.06, np.linalg.norm(up) * 1.1, 'bronze' if band else 'horn', 'black' if i > 8 else None)
        frames.append(s)
    return frames


# ------------------------------------------------------------------ sand on a body (combat/SandBody)

SKINS = 128                                                                      # pixels a side; a skin of 64 x 64 gets two grains to the pixel
FLOW = 8                                                                         # pictures a round


def body_skins():
    """Sand that runs down over whatever it is laid on, half see-through so that what is under it still shows. 'self' is laid out like a
    player's skin and thinner over the face, which has it twice (the hat lies over it); 'husk' fits any body and hides nearly all."""
    out = {}
    drift, fine = noise(SKINS, 51, (4, 8, 16, 32)), np.random.RandomState(3).rand(SKINS, SKINS)
    falling, grains = noise(SKINS // 2, 53, (4, 8, 16)), np.random.RandomState(4).rand(SKINS // 2, SKINS // 2)
    columns = noise(SKINS, 52, (16, 32))[0]
    outer = [(32, 0, 64, 16), (16, 32, 56, 48), (0, 32, 16, 48), (0, 48, 16, 64), (48, 48, 64, 64)]
    eyes, mouth = [(9, 12), (10, 12), (13, 12), (14, 12)], [(10, 14), (11, 14), (12, 14), (13, 14)]
    from PIL import Image
    for kind in ('self', 'husk'):
        for f in range(FLOW):
            px = np.zeros((SKINS, SKINS, 4), np.uint8)
            for y in range(SKINS):
                for x in range(SKINS):
                    lane = columns[x] > .5
                    run = (y - f * SKINS // 2 // FLOW) % (SKINS // 2)             # each picture 8 pixels lower: it joins after the last
                    d, k = (falling[run, x % (SKINS // 2)], grains[run, x % (SKINS // 2)]) if lane else (drift[y, x], fine[y, x])
                    c = lerp((112, 110, 105), (194, 190, 179), d) if kind == 'self' else lerp((78, 76, 73), (168, 164, 155), d)
                    if k > .93:
                        c = lerp(c, GRAIN, .6)
                    elif k < .09:
                        c = lerp(c, CREAM, .45)
                    elif k < .095:
                        c = GLINT
                    a = 230 if kind == 'self' else 240
                    if kind == 'self':
                        sx, sy = x // 2, y // 2
                        face = 8 <= sy < 16 and (8 <= sx < 16 or 40 <= sx < 48)
                        if face:                                                  # laid on twice (skin and hat): thin, or nobody would be known by it
                            a = 172 if sx < 16 else 62 if sy > 10 and 41 <= sx < 47 else 196
                        elif any(x0 <= sx < x1 and y0 <= sy < y1 for x0, y0, x1, y1 in outer):
                            a = 204
                        if (sx, sy) in eyes or (sx, sy) in mouth:                 # hollows where eyes and a mouth are, so that it has a face at all
                            c, a = lerp(c, (34, 32, 30), .85), 176
                    elif k > .985:
                        c, a = (38, 36, 34), 250                                  # holes in the ash
                    px[y, x] = (*c, min(255, a))
            out[f'{kind}_{f}'] = Image.fromarray(px, 'RGBA')
    return out


# ------------------------------------------------------------------ all of it

def everything():
    mat = materials()
    plates = [mat, dust_ring_plate(), clock_plate(), small_plate(), seal_plate('stamp_obsolete', draw_obsolete), seal_plate('stamp_void', draw_void), sheet_plate(), stream_plate(), death_plate(), horizon_plate()]
    by = {p.name.split('/')[1]: p for p in plates}
    models = {
        'glass_shards': glass_shards(mat), 'sand_wave': sand_wave(mat), 'dust_ring': flat('dust_ring', by['dust_ring'], 'blown sand.'),
        'clock_face': clock_face(mat, by['clock_face']), 'clock_hand': clock_hand(mat), 'dial': dial(mat, by['dial']), 'dial_hand': dial_hand(mat),
        'sand_glass': sand_glass(mat), 'filed_sheet': filed_sheet(mat, by['filed_sheet']),
        'stamp_obsolete': seal(mat, by['stamp_obsolete'], 'stamp_obsolete', 'it does not work any more.'), 'stamp_void': seal(mat, by['stamp_void'], 'stamp_void', 'it comes to nothing.'),
        'sand_arms': sand_arms(mat), 'sand_heap': sand_heap(mat), 'sand_figure': crumbling(mat, 'sand_figure', PERSON, 'a person of sand falls in.'),
        'sand_beast': crumbling(mat, 'sand_beast', BEAST, 'a beast of sand falls in.'), 'sand_pillar': sand_pillar(mat), 'sand_stream': sand_stream(by['stream']),
        'sand_ribbon': sand_ribbon(mat), 'sand_crust': sand_crust(mat), 'hollow_breast': hollow_breast(mat), 'time_ripple': time_ripple(mat), 'heart_dust': heart_dust(mat),
        'black_hand': black_hand(mat), 'death_dial': flat('death_dial', by['death_dial'], 'the dial under who is about to die.'), 'ash_flake': ash_flake(mat), 'ember_coal': ember_coal(mat),
        'ember_horizon': ember_horizon(by['ember_horizon']), 'great_horn': great_horn(mat)}
    return plates, models


def write():
    plates, models = everything()
    for sub, end in (('textures', ('.png', '.mcmeta')), ('models', ('.json',))):       # what is not made any more goes
        folder = os.path.join(ASSETS, sub, 'model_fx', FOLDER)
        os.makedirs(folder, exist_ok=True)
        for old in os.listdir(folder):
            if old.endswith(end):
                os.remove(os.path.join(folder, old))
    for p in plates:
        p.save(ASSETS)
    names, pieces = [], 0
    for name, made in models.items():
        many = made if isinstance(made, list) else [made]
        sizes = {len(m.elements) for m in many}
        if len(sizes) > 1 and not getattr(many[0], 'flip', False):
            raise ValueError(f'{name}: its frames have {sizes} boxes; .smooth() needs the same')
        grow = max(m.json().get('enlarge', 1) for m in many)                           # the same for all frames, so that they glide
        for i, m in enumerate(many):
            m.wide = grow
            m.save(ASSETS, f'_{i}' if isinstance(made, list) else '')
            names.append(FOLDER + name + (f'_{i}' if isinstance(made, list) else ''))
        pieces += len(many[0].elements)
        print(f'{name:16} {len(many)} x {len(many[0].elements):3} boxes')
    skins = os.path.join(ASSETS, 'textures/entity/sand_body')
    os.makedirs(skins, exist_ok=True)
    for name, img in body_skins().items():
        img.save(os.path.join(skins, name + '.png'), optimize=True)
    return names


if __name__ == '__main__':
    made = write()
    print(len(made), 'models')
    if '--sheet' in sys.argv:
        sys.path.insert(0, os.path.join(HERE, '../blade_of_fate'))
        import look
        look.sheet(made, 9, 240, ((-32, 24),)).save(sys.argv[sys.argv.index('--sheet') + 1])
