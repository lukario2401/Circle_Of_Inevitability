"""Free shapes for figures and cloth, on top of kit.Model: the game's ModelFx reader (particles/fx/ModelFxModels) takes any angle
round all three axes at once and any coordinates, so a body can be sculpted instead of stacked.

    m = Sculpt('what it is', hints)                             hints: one dict for all frames of a model, as in kit
    m.panel(name, c, up, normal, w, h, look)                    a flat picture round c that looks along 'normal'; back= the other side
    m.slab(name, p, q, w, depth, normal, look)                  a solid stick from p (its top) to q, its broad side along 'normal'
    m.thread(name, points, width, look)                         a thread through the points (width, look: also functions of 0..1)
    m.skin(name, grid, look, ...)                               a surface over rows of points, the top row first; seen from outside a row
                                                                runs to the right. look = a plate (stretched over all of it), or
                                                                f(row, column)
    with m.turned(matrix): ...                                  everything inside is moved by this 4 x 4 matrix (place(...) makes one)

Frames for .smooth() need the same pieces in the same order: change the points, never the counts. Coordinates here are round
0 with the front at -Z and the feet at y 0; the model is written with 0 at (8, 0, 8), ModelFx's own pivot.
"""
import math
from contextlib import contextmanager

import numpy as np

from kit import Model, turn

SIDES = {'north': (0, 0, -1), 'south': (0, 0, 1), 'east': (1, 0, 0), 'west': (-1, 0, 0), 'up': (0, 1, 0), 'down': (0, -1, 0)}
OTHER = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east', 'up': 'down', 'down': 'up'}


def unit(v):
    v = np.array(v, float)
    return v / max(1e-9, float(np.linalg.norm(v)))


def place(at=(0, 0, 0), x=0.0, y=0.0, z=0.0, about=(0, 0, 0), size=1.0):
    """Turned by x, then y, then z degrees round 'about', then moved by 'at'."""
    m, a = np.eye(4), np.array(about, float)
    m[:3, :3] = turn('z', z) @ turn('y', y) @ turn('x', x) * size
    m[:3, 3] = a - m[:3, :3] @ a + np.array(at, float)
    return m


def around(t, rx, rz, y, cx=0.0, cz=0.0):
    """A point on an oval: t in turns, 0 = front, running to the right as seen from outside."""
    a = math.tau * t
    return np.array([cx - rx * math.sin(a), y, cz - rz * math.cos(a)])


class Sculpt(Model):
    def __init__(self, credit, hints=None):
        super().__init__(credit, hints)
        self.now = np.eye(4)

    @contextmanager
    def turned(self, matrix):
        before, self.now = self.now, self.now @ matrix
        yield self
        self.now = before

    def panel(self, name, c, up, normal, w, h, look, back=None, depth=0.0, edge=None):
        """look: a material, '@plate' or ('@plate', u0, v0, u1, v1), its top toward 'up'. depth and edge make it solid."""
        r = self.now[:3, :3]
        size = float(np.linalg.norm(r[:, 0]))
        c = r @ np.array(c, float) + self.now[:3, 3]
        n = unit(r @ np.array(normal, float))
        u = r @ np.array(up, float)
        u = unit(u - n * (n @ u))
        side = self.hints.setdefault(name, max(SIDES, key=lambda s: float(np.dot(SIDES[s], n))))
        w, h, d = w * size, h * size, max(.02, depth * size)
        x, y, z = {'north': (np.cross(u, -n), u, -n), 'south': (np.cross(u, n), u, n), 'east': (n, u, np.cross(n, u)), 'west': (-n, u, np.cross(-n, u)),
                   'up': (np.cross(n, -u), n, -u), 'down': (np.cross(-n, u), -n, u)}[side]
        size = {'n': (w, h, d), 's': (w, h, d), 'e': (d, h, w), 'w': (d, h, w), 'u': (w, d, h), 'd': (w, d, h)}[side[0]]
        m = np.column_stack([x, y, z])
        angles = [math.degrees(v) for v in (math.atan2(m[2, 1], m[2, 2]), math.asin(max(-1, min(1, -m[2, 0]))), math.atan2(m[1, 0], m[0, 0]))]
        faces = {side: look}
        if back:
            faces[OTHER[side]] = back
        if edge:
            faces.update({s: edge for s in SIDES if s not in (side, OTHER[side])})
        c = c + (8, 0, 8)
        self.elements.append((name, [round(float(c[i] - size[i] / 2), 3) for i in range(3)], [round(float(c[i] + size[i] / 2), 3) for i in range(3)],
                              faces, ('xyz', [round(a, 2) for a in angles], c)))

    def sheet(self, name, c, w, h, pic, side='ns', rot=None, both=True, part=(0, 0, 1, 1)):
        """As in kit, but round 0 and turned with the rest."""
        u0, v0, u1, v1 = part
        up, normal = {'ns': ((0, 1, 0), (0, 0, -1)), 'ew': ((0, 1, 0), (-1, 0, 0)), 'ud': ((0, 0, -1), (0, 1, 0))}[side]
        if rot:
            r = turn(*rot[:2])
            up, normal = r @ np.array(up, float), r @ np.array(normal, float)
        self.panel(name, c, up, normal, w, h, ('@' + pic, u0, v0, u1, v1), ('@' + pic, u1, v0, u0, v1) if both else None)

    def slab(self, name, p, q, w, depth, normal, look, edge=None, ext=0.0):
        """edge: another look for the narrow sides, or False for none."""
        p, q = np.array(p, float), np.array(q, float)
        along = p - q
        if abs(unit(along) @ unit(normal)) > .98:
            normal = (0, 1, 0) if abs(unit(along)[1]) < .9 else (0, 0, -1)
        self.panel(name, (p + q) / 2, along, np.array(normal, float) - unit(along) * (unit(along) @ np.array(normal, float)), w,
                   float(np.linalg.norm(along)) + ext * 2, look, look, depth, None if edge is False else edge or look)

    def thread(self, name, pts, width, look, normal=(0, 0, -1), ext=.04):
        n = len(pts) - 1
        for i in range(n):
            t = (i + .5) / n
            w = width(t) if callable(width) else width
            self.slab(f'{name}_{i}', pts[i], pts[i + 1], w, w, normal, look(t) if callable(look) else look, ext=ext)

    def skin(self, name, grid, look, closed=True, back=None, lap=1.03, lap_h=1.02, skip=(), flip=False, fit=1.0):
        """fit: where a piece's rows differ in length, 1 = as wide as the longer (they overlap), 0 = as the shorter. back: a material for the inside, or True for the same picture. flip: rows run to the left."""
        rows, cols = len(grid) - 1, len(grid[0]) - (0 if closed else 1)
        for r in range(rows):
            for c in range(cols):
                if (r, c) in skip:
                    continue
                a, b = grid[r][c], grid[r][(c + 1) % len(grid[r])]
                d, e = grid[r + 1][c], grid[r + 1][(c + 1) % len(grid[r])]
                a, b, d, e = (np.array(v, float) for v in (a, b, d, e))
                up, right = (a + b - d - e) / 2, (b + e - a - d) / 2
                w0, w1 = sorted((float(np.linalg.norm(b - a)), float(np.linalg.norm(e - d))))
                w = (w0 + (w1 - w0) * (fit(r) if callable(fit) else fit)) * lap
                pic = look(r, c) if callable(look) else (look, c / cols, r / rows, (c + 1) / cols, (r + 1) / rows) if look.startswith('@') else look
                self.panel(f'{name}_{r}_{c}', (a + b + d + e) / 4, up, np.cross(right, up) * (-1 if flip else 1), w, float(np.linalg.norm(up)) * lap_h + .02, pic,
                           pic if back is True else back(r, c) if callable(back) else back)
