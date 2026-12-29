"""Parts that more than one shelf needs: things that break and fly, burst rays, a bent arrow, a mask, a hanging sign, a stamp."""
import math

import numpy as np

from kit import TAU, V, ball, lathe, lerp, lid, place, polar, through, unit, word_width


def hits_floor(y, low=0.0):
    return max(low, y)


def shards(m, name, places, k, look, rear=None, seed=0, size=(1.2, 3.0), thick=.6, spin=200, fall=0.0):
    """Pieces that fly. places: [(where it sat, which way it goes)], k: how far along. The same pieces in every frame."""
    rnd = np.random.RandomState(seed)
    looks = look if isinstance(look, (list, tuple)) else [look]
    for i, (at, way) in enumerate(places):
        a, b, t = rnd.rand(3), rnd.rand(), rnd.rand(3) - .5
        s = lerp(size[0], size[1], b)
        p = V(at, float) + V(way, float) * k * (.7 + .6 * a[0]) - V((0, fall * k * k, 0))
        with m.turned(place(tuple(p), x=t[0] * spin * k, y=t[1] * spin * k, z=t[2] * spin * k)):
            m.brick(f'{name}{i}', (-s * (.4 + .2 * a[1]), -s * (.4 + .2 * a[2]), -thick / 2), (s * (.4 + .2 * a[1]), s * (.4 + .2 * a[2]), thick / 2), looks[i % len(looks)], {'south': rear} if rear else None)


def clumps(m, name, spots, look, seed=0, segs=6, rows=3, dent=.2, tall=1.0):
    """Round clumps: [(where, radius)]."""
    for i, (c, r) in enumerate(spots):
        ball(m, f'{name}{i}', tuple(c), r, look[i % len(look)] if isinstance(look, (list, tuple)) else look, segs, rows, dent, seed + i, tall)


def ground_ring(m, name, r, w, look, n=32, y=.3, thick=.4, gap=0.0, seed=None):
    """A flat ring on the ground, or its dashes (gap: how much of each step is missing)."""
    rnd = np.random.RandomState(seed or 0)
    for i in range(n):
        j = (rnd.rand() - .5) * .08 * r if seed is not None else 0
        m.slab(f'{name}{i}', polar(i / n, r + j, y), polar((i + 1 - gap) / n, r + j, y), w, thick, (0, 1, 0), look, ext=0 if gap else w * .1)


def ground_cracks(m, name, count, reach, w, look, seed, y=.22, depth=.4, kinks=5, start=.12, spread=.03):
    """Jagged cracks that run outward over the ground, widest where they begin."""
    rnd = np.random.RandomState(seed)
    for i in range(count):
        a, far = (i + rnd.rand() * .5) / count, reach * (.65 + .35 * rnd.rand())
        pts = [polar(a + (rnd.rand() - .5) * spread * 2 * (j > 0), far * (start + (1 - start) * j / kinks), y) for j in range(kinks + 1)]
        for j in range(kinks):
            m.slab(f'{name}{i}_{j}', pts[j + 1], pts[j], max(.15, w * (1 - (j + .3) / kinks) ** .8), depth, (0, 1, 0), look, ext=.05)


def slabs_up(m, name, count, r, size, tilt, look, top, seed, thick=1.6, y=0.0, wide=1.0):
    """Plates of the ground that a blow has set on edge, in a ring round the middle, their outer edge up."""
    rnd = np.random.RandomState(seed)
    for i in range(count):
        a = (i + .25 * rnd.rand()) / count
        s = size * (.75 + .5 * rnd.rand())
        with m.turned(place(tuple(polar(a, r * (.92 + .16 * rnd.rand()), y)), y=-a * 360)):
            with m.turned(place((0, 0, 0), x=-tilt * (.8 + .4 * rnd.rand()), z=(rnd.rand() - .5) * 14)):
                m.brick(f'{name}{i}', (-s * .55 * wide, -thick, -s * .5), (s * .55 * wide, 0, s * .5), look, {'up': top})


def arrow_line(m, name, pts, w, look, head=2.6, long=None, normal=(0, 0, -1), n=8, thick=None, tail=None):
    """An arrow along a smooth line, its broad side along 'normal'; tail: another look for its first third."""
    thick, long = thick or w * .6, long or w * head * 1.1
    line = through([V(p, float) for p in pts], n)
    for i in range(len(line) - 1):
        q = lerp(line[i], line[i + 1], 1.0)
        m.slab(f'{name}{i}', line[i], q, w, thick, normal, tail if tail and i < n / 3 else look, ext=w * .16)
    way = unit(line[-1] - line[-2])
    m.ray(f'{name}h', line[-1] - way * w * .2, line[-1] + way * long, w * head, look, thick * 1.15, normal, parts=4)


def stamp(m, words, look='ink_red', h=5.2, lean=7, y=9.0, pad=(3.0, 2.4)):
    """Words in a double frame, like the print of a rubber stamp."""
    half = word_width(words, h) / 2
    with m.turned(place((0, y, 0), z=lean)):
        for e, (x, v, w) in enumerate(((half + pad[0], h / 2 + pad[1], 1.1), (half + pad[0] - 1.3, h / 2 + pad[1] - 1.2, .4))):
            for s in (-1, 1):
                m.brick(f'h{e}{s}', (-x, s * v - w / 2, -.5), (x, s * v + w / 2, .5), look)
                m.brick(f'v{e}{s}', (s * x - w / 2, -v - w / 2, -.5), (s * x + w / 2, v + w / 2, .5), look)
        m.words('w', words, (0, 0, 0), h, look, 1.0)


def round_column(m, name, c, r, h, look, segs=12, cap=None, foot=None):
    """An upright column with a foot and a head."""
    x, y, z = c
    lathe(m, name, [(r, y + h), (r, y)], look, segs, cx=x, cz=z)
    for i, (yy, k, hh, mat) in enumerate(((y, 1.25, h * .08, foot or cap or look), (y + h - h * .08, 1.25, h * .08, cap or look))):
        lathe(m, f'{name}r{i}', [(r * k, yy + hh), (r * k, yy)], mat, segs, cx=x, cz=z)
        lid(m, f'{name}t{i}', (x, yy + hh, z), r * k, mat, segs=segs)


def splash_star(m, name, c, count, r0, r1, w, look, normal=(0, 0, -1), seed=0, thick=.5):
    """Rays round a point, facing the reader."""
    rnd = np.random.RandomState(seed)
    for i in range(count):
        a = i / count * TAU
        d = V((math.sin(a), math.cos(a), 0))
        k = 1 if i % 2 else .7 + .2 * rnd.rand()
        m.ray(f'{name}{i}', V(c, float) + d * r0, V(c, float) + d * (r0 + (r1 - r0) * k), w, look, thick, normal, parts=3)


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
