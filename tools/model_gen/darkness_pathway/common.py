"""Parts that more than one shelf needs:

    sign(m, 's', authority, c, r, state)         the sign of an authority: 'off', 'on' or 'lit' (or look= any material)
    crescent(m, 'c', c, r, w, look, edge)        a thin moon with a bright outer edge; phase(...) a moon as full as you like
    pool(m, 'p', rows, f)                        a body of black water round something: a skin with a crimson rim, its surface, its waves
    shore(m, 'r', pts)                           only the crimson line where water ends
    splash(m, ...), drops(m, ...), water_arm(m, ...)
    eye(m, 'e', c, w, open_, look)               an eye with lids that open; look: where it looks (x, y)
    ghost(m, 'g', joints, look, ...)             somebody without a body: from the breast down only a veil that thins out
    verse(m, 'v', poem, line, r, y, h)           a line of a poem in a ring (pictures.VERSES)
    sketch_box(m, 'b', lo, hi, gone)             a box as a pencil drawing, 'gone' of it rubbed out; sketch_person(...)
    scatter(...), rays(...), petals of darkness: shards(...), burst(...)
    bone_sword(...), scythe(...)                 the two weapons of the Pathway
    horse(m, 'h', phase), rider(m, 'r', t)       a galloping horse and somebody on it
    robe_rows(m, 's', rows, look)                a skirt or a sleeve with folds
    WOLF, WOLF_RED                               the looks for ../creature_kit.py
"""
import math

import numpy as np

from creature_kit import body, horse_head, horse_leg, mane
from kit import NAMES, TAU, V, ball, ease, front_to, lathe, lerp, lid, place, polar, through, unit

WOLF = dict(fur='fur', skin='nose', nail='nail', tooth='tooth', gum='gum', maw='maw', tongue='tongue', tufts=('@tuft', '@tuft_long'))
WOLF_RED = dict(WOLF, tufts=('@tuft', '@tuft_red', '@tuft_long'))
HORSE = dict(fur='fur', skin='nose', maw='maw', tooth='tooth_root', tufts=('@tuft', '@tuft_long'))
HORSE_RED = dict(HORSE, tufts=('@tuft_red', '@tuft_long', '@tuft'))


# ------------------------------------------------------------------ the five signs

def crescent(m, name, c, r, w, look='shadow', edge='crimson_light', thick=1.0, normal=(0, 0, -1), up=(0, 1, 0), span=.62, n=14, edge_w=.16, bulge=0.0, inner=None):
    """A thin moon round c in the plane that faces 'normal', its back toward 'up' and its horns away from it. r: the radius of its middle line,
    w: how wide it is there. span: how much of the circle it takes (turns). edge: the look of its outer rim; bulge: its middle stands out toward the normal."""
    with m.turned(front_to(c, normal, up)):
        at = lambda t: V((math.sin((t - .5) * span * TAU), math.cos((t - .5) * span * TAU), 0))
        wide = lambda t: w * max(.02, math.sin(math.pi * min(1, max(0, t)))) ** .8
        out = lambda t: V((0, 0, -bulge * math.sin(math.pi * t)))
        half = .55 * TAU * r * span / n
        for i in range(n):
            a, b = i / n, (i + 1) / n
            t = (a + b) / 2
            ww = wide(t)
            p, q = at(a) * r + out(a), at(b) * r + out(b)
            m.slab(f'{name}{i}', p, q, ww, thick * (.35 + .65 * math.sin(math.pi * t)), (0, 0, -1), look, ext=half * ww / r * .52)
            if edge:
                e = max(.12, w * edge_w * (.5 + .5 * math.sin(math.pi * t)))
                p, q = at(a) * (r + wide(a) * .5) + out(a), at(b) * (r + wide(b) * .5) + out(b)
                m.slab(f'{name}e{i}', p, q, e, thick * (.5 + .7 * math.sin(math.pi * t)), (0, 0, -1), edge, ext=half * .06 + e * .1)
            if inner:
                p, q = at(a) * (r - wide(a) * .5) + out(a), at(b) * (r - wide(b) * .5) + out(b)
                m.slab(f'{name}i{i}', p, q, max(.08, w * edge_w * .5), thick * .9, (0, 0, -1), inner, ext=.02)


def phase(m, name, c, r, full, look='crimson_glow', dark='shadow', thick=1.0, normal=(0, 0, -1), rows=14, rim='crimson_deep'):
    """A moon that is 'full' (0 .. 1) lit, from its right side as you look at it: strips across, so its edge is a real terminator."""
    with m.turned(front_to(c, normal)):
        for i in range(rows):
            y = -r + 2 * r * (i + .5) / rows
            half = math.sqrt(max(0, r * r - y * y))
            cut = half * (1 - 2 * full)                                 # light lies from here to the right edge (-X)
            h = 2 * r / rows * 1.02
            for tag, x0, x1, l, t in (('l', -half, -cut, look, thick), ('d', -cut, half, dark, thick * .8)):
                w = max(.02, x1 - x0)
                m.brick(f'{name}{tag}{i}', ((x0 + x1) / 2 - w / 2, y - h / 2, -t / 2), ((x0 + x1) / 2 + w / 2, y + h / 2, t / 2), l)
        if rim:
            m.loop(name + 'r', (0, 0, 0), r * 1.02, r * .1, rim, deep=thick * 1.3, segs=24)


def sign(m, name, which, c=(0, 0, 0), r=4.0, state='on', thick=.9, normal=(0, 0, -1), look=None):
    """The sign of an authority, r = half its height. state: 'off' dark, 'on' its colour, 'lit' of light, 'dark'; or look= any material."""
    look = look or which + {'off': '_off', 'on': '', 'lit': '_light', 'dark': '_dark'}[state]
    with m.turned(front_to(c, normal)):
        if which == 'darkness':                                        # a crescent, open to the right
            crescent(m, name, (r * .2, 0, 0), r * .72, r * .56, look, None, thick, up=(1, 0, 0), span=.66, n=12)
        elif which == 'spirit':                                        # a small flame with a hollow in it
            pts = [(0, -.92), (.56, -.62), (.66, -.12), (.36, .34), (.1, 1.08), (-.14, .5), (-.5, .16), (-.66, -.24), (-.5, -.66), (0, -.92)]
            m.arch(name + 'o', through([V((x, y, 0)) * r for x, y in pts], 18), lambda t: r * (.24 - .1 * math.sin(math.pi * t) ** 6), thick, look, ext=r * .02)
            for i, (y, w) in enumerate(((-.42, .3), (-.24, .36), (-.06, .22), (.08, .1))):
                m.brick(f'{name}c{i}', (-w * r * .62, (y - .11) * r, -thick * .4), (w * r * .62, (y + .1) * r, thick * .4), look)
        elif which == 'concealment':                                   # a closed eye
            lidline = [(math.cos(a) * r * 1.05, math.sin(a) * r * .5 + r * .26, 0) for a in np.linspace(math.pi * 1.04, math.pi * 1.96, 9)]
            m.arch(name + 'l', lidline, r * .24, thick, look)
            for i in range(5):
                a = math.pi * (1.14 + .18 * i)
                p = V((math.cos(a) * r * 1.02, math.sin(a) * r * .5 + r * .26, 0))
                d = unit(V((math.cos(a) * .8, math.sin(a) * 1.4, 0)))
                m.slab(f'{name}h{i}', p + d * r * .55, p, r * .17, thick * .8, (0, 0, -1), look)
        elif which == 'misfortune':                                    # a crooked star that hangs from a thread
            crooked_star(m, name, (0, -r * .12, 0), r * .92, look, thick)
        else:                                                          # an open eye
            for s in (-1, 1):
                line = [(math.cos(a) * r * 1.08, s * math.sin(a) * r * .62, 0) for a in np.linspace(0, math.pi, 9)]
                m.arch(f'{name}l{s}', line, r * .2, thick, look)
            m.loop(name + 'i', (0, 0, 0), r * .33, r * .16, look, deep=thick, segs=12)
            m.stud(name + 'p', (0, 0, 0), r * .15, look)
            for i in range(3):
                a = math.pi * (.32 + .18 * i)
                p = V((math.cos(a) * r * 1.02, math.sin(a) * r * .66, 0))
                m.slab(f'{name}h{i}', p + unit(V((math.cos(a), math.sin(a) * 1.3, 0))) * r * .36, p, r * .15, thick * .8, (0, 0, -1), look)


def crooked_star(m, name, c, r, look='shadow', thick=1.0, normal=(0, 0, -1), spin=0.0, rim=None, uneven=.28, core=None):
    """A star of five points of which no two are alike. rim: a thin line along its edges."""
    reach = (1.12, .8, 1.0, .72, .94)
    turns = (0.0, .035, -.02, .03, -.03)
    with m.turned(front_to(c, normal)):
        tips, dips = [], []
        for i in range(5):
            a = (i / 5 + turns[i] * uneven / .28 + spin) * TAU
            b = ((i + .5) / 5 + spin) * TAU
            tips.append(V((math.sin(a), math.cos(a), 0)) * r * (1 + (reach[i] - 1) * uneven / .28))
            dips.append(V((math.sin(b), math.cos(b), 0)) * r * .36)
        for i in range(5):
            m.ray(f'{name}{i}', tips[i] * .1, tips[i], r * .56, look, thick, parts=3, end=r * .05, power=1.1)
            if rim:
                for e, d in enumerate((dips[i - 1], dips[i])):
                    m.slab(f'{name}r{i}{e}', tips[i], d * 1.02, r * .07, thick * 1.3, (0, 0, -1), rim, ext=r * .02)
        m.disc(name + 'c', (0, 0, -thick * .52), r * .3, core or look, segs=8)


# ------------------------------------------------------------------ water

def shore(m, name, pts, w=.7, look='water_edge', deep=None, normal=(0, 1, 0), closed=True):
    """The crimson line where the water ends."""
    pts = [V(p, float) for p in pts]
    n = len(pts) - (0 if closed else 1)
    for i in range(n):
        m.slab(f'{name}{i}', pts[i], pts[(i + 1) % len(pts)], w, deep or w, normal, look, ext=w * .2)


def pool(m, name, rows, f=0.0, segs=16, look='@water_side', top='@water_top', wave=.06, high=.6, rim=.62, seed=0, thin=None):
    """Black water round something, from its shore on the ground up to its surface. rows: [(y, half width, half depth)], the highest first.
    f: 0..1, where its waves are (it comes back to where it began). high: how high the waves of its edge are."""
    grid = []
    for q, (y, rx, rz) in enumerate(rows):
        row = []
        for i in range(segs):
            a = i / segs * TAU
            k = 1 + wave * math.sin(3 * a + f * TAU + q * .9 + seed) + wave * .6 * math.sin(5 * a - f * TAU * 2 + q * 1.7)
            up = high * (math.sin(4 * a + f * TAU * 2 + seed) + .5 * math.sin(7 * a - f * TAU)) if q == 0 else 0
            row.append(V((math.sin(a) * rx * k, y + up, -math.cos(a) * rz * k)))
        grid.append(row)
    m.skin(name, grid, look, lap=1.05, lap_h=1.03, back='water', flip=True)
    if rim:
        shore(m, name + 'r', grid[0], rim, deep=rim * 1.2)
    if top:                                                            # the surface: strips across, clipped to the ellipse
        y, rx, rz = rows[0]
        n = segs // 2
        for i in range(n):
            x0, x1 = -rx + 2 * rx * i / n, -rx + 2 * rx * (i + 1) / n
            mid = (x0 + x1) / 2
            half = rz * math.sqrt(max(.02, 1 - (mid / rx) ** 2)) * .98
            uv = (top, .5 - x1 / rx / 2, .5 - half / rz / 2, .5 - x0 / rx / 2, .5 + half / rz / 2) if top.startswith('@') else top
            m.panel(f'{name}t{i}', (mid, y - high * .3, 0), (0, 0, -1), (0, 1, 0), (x1 - x0) * 1.02, half * 2, uv)
    return grid


def splash(m, name, c, r, h, t=.5, n=12, look='water', edge='water_edge', seed=0, w=None):
    """A crown of water that is thrown up round c. t: 0 begins .. .5 stands .. 1 has fallen back."""
    rnd = np.random.RandomState(seed)
    up = math.sin(math.pi * min(1, max(0, t)))
    c = V(c, float)
    for i in range(n):
        a = i / n + rnd.rand() * .3 / n
        k = .6 + .6 * rnd.rand()
        d = polar(a, 1)
        root = c + d * r * (.7 + .5 * t)
        tip = root + d * r * (.2 + .5 * t) * k + V((0, h * k * up + .1, 0))
        ww = (w or TAU * r / n * 1.05) * (.5 + .5 * up)
        p1, p2 = lerp(root, tip, .42) - d * r * .1, lerp(root, tip, .76) - d * r * .05
        m.slab(f'{name}{i}a', p1, root, ww, ww * .4, d, look)
        m.slab(f'{name}{i}b', p2, p1, ww * .56, ww * .28, d, 'water_wet' if look == 'water' else look)
        m.slab(f'{name}{i}c', tip, p2, ww * .24, ww * .18, d, edge)
        m.stud(f'{name}{i}d', tuple(tip + V((0, h * .1 * k * up + ww * .2, 0)) + d * r * .08), max(.1, ww * (.12 + .1 * k)), edge if i % 3 == 0 else look)


def drops(m, name, count, box, c=(0, 0, 0), size=(.3, .8), look='water', edge='water_edge', seed=0, fall=0.0):
    """Drops in a box (half its width, height, depth)."""
    rnd = np.random.RandomState(seed)
    for i in range(count):
        p = V(c, float) + (rnd.rand(3) * 2 - 1) * V(box, float) - V((0, fall * (.6 + .8 * rnd.rand()), 0))
        s = lerp(size[0], size[1], rnd.rand())
        m.slab(f'{name}{i}', p + V((0, s * 1.6, 0)), p, s * .55, s * .55, (0, 0, -1), look)
        m.stud(f'{name}{i}s', tuple(p), s * .52, edge if i % 4 == 0 else look)


def water_arm(m, name, pts, r0, r1, look='water', hand=0.0, curl=.3, way=None, palm=None, right=1, n=7, edge=None):
    """A rope of water, with a hand at its end if hand > 0 (its size)."""
    line = through([V(p, float) for p in pts], n)
    m.limb(name, line, r0, r1, look, 7)
    d = unit(line[-1] - line[-2])
    if edge:
        for q in (.35, .7):
            i = int(q * n)
            m.ring_of(f'{name}e{i}', tuple(line[i]), (r0 + (r1 - r0) * q) * 1.05, r1 * .3, r1 * .3, edge, 8, unit(line[i + 1] - line[i]))
    if hand:
        m.fist(name + 'h', line[-1] - d * r1 * .4, way if way is not None else d, palm if palm is not None else np.cross(d, (1, 0, .1)), hand, look, curl, 1.2, right, None)


# ------------------------------------------------------------------ eyes

def eye(m, name, c, w, open_=1.0, look=(0.0, 0.0), h=None, iris='@iris_red', size=.62, white='@eye_white', lid_look='shadow', rim='crimson_deep', lashes=9, deep=.22, cols=12, normal=(0, 0, -1),
        brow=1.5, back=None, lash_look=None):
    """A great eye w wide. open_: 0 shut .. 1 wide open. look: where it looks (-1 .. 1). size: how high the iris is against the open eye."""
    h = h or w * .56
    bulge = lambda u, v: -w * deep * math.sqrt(max(0, 1 - u * u * .92)) * math.sqrt(max(0, 1 - (v / (h * .75)) ** 2))
    full = lambda u: h / 2 * max(0, 1 - abs(u) ** 2.3) ** .82
    seam = lambda u: -full(u) * .34
    top = lambda u: lerp(seam(u), full(u), open_)
    low = lambda u: lerp(seam(u), -full(u) * .86, open_)
    with m.turned(front_to(c, normal)):
        us = [-.985 + 1.97 * i / cols for i in range(cols + 1)]
        for i in range(cols):                                          # the ball, only where the lids leave it bare
            u = (us[i] + us[i + 1]) / 2
            y0, y1 = low(u), max(top(u), low(u) + .04)
            x0, x1 = us[i] * w / 2, us[i + 1] * w / 2
            v0, v1 = .5 - y1 / h, .5 - y0 / h
            uv = (white, .5 - us[i + 1] / 2, v0, .5 - us[i] / 2, v1) if white.startswith('@') else white
            z = bulge(u, (y0 + y1) / 2)
            m.panel(f'{name}w{i}', ((x0 + x1) / 2, (y0 + y1) / 2, z), (0, 1, 0), V((u * .5, 0, -1)), (x1 - x0) * 1.06, (y1 - y0) * 1.04, uv, back)
        r = h * size * .5
        gx, gy = look[0] * w * .24, look[1] * h * .16
        k = 10
        for i in range(k):                                             # the iris in strips, cut off by the lids
            x0, x1 = gx - r + 2 * r * i / k, gx - r + 2 * r * (i + 1) / k
            u = max(-.97, min(.97, (x0 + x1) / w))
            y0, y1 = max(low(u), gy - r), min(top(u), gy + r)
            if y1 - y0 < .03:
                y1 = y0 + .03
            uv = (iris, 1 - (i + 1) / k, max(0, min(1, .5 - (y1 - gy) / r / 2)), 1 - i / k, max(0, min(1, .5 - (y0 - gy) / r / 2)))
            m.panel(f'{name}i{i}', ((x0 + x1) / 2, (y0 + y1) / 2, bulge(gx / w * 2, gy) - w * .012), (0, 1, 0), (0, 0, -1), (x1 - x0) * 1.01, y1 - y0, uv)
        out = lambda u: h * .5 * brow * max(.05, 1 - abs(u) ** 2.6) ** .7
        for tag, edge, far, s in (('u', top, out, 1), ('l', low, lambda u: -out(u) * .82, -1)):
            grid = []
            for q in range(4):                                         # a lid: from the edge of the eye over its bulge to the skin round it
                t = q / 3
                row = []
                for u in us:
                    y = lerp(edge(u), far(u), t)
                    z = lerp(bulge(u, edge(u)) - w * .03, w * .06, t ** 1.6)
                    row.append(V((u * w / 2 * (1 + .1 * t), y, z)))
                grid.append(row)
            if s < 0:
                grid = grid[::1]
            m.skin(f'{name}{tag}', grid if s < 0 else grid[::-1], lid_look, closed=False, lap=1.06, lap_h=1.06, back=lid_look, flip=True)
            line = [V((u * w / 2, edge(u), bulge(u, edge(u)) - w * .035)) for u in us]
            m.arch(f'{name}{tag}r', line, w * .022, w * .03, rim)
        for i in range(lashes):
            u = -.82 + 1.64 * i / max(1, lashes - 1)
            p = V((u * w / 2, top(u), bulge(u, top(u)) - w * .03))
            d = unit(V((u * .75, .42 + open_ * .6 - (1 - open_) * 1.1, -.8)))
            m.ray(f'{name}h{i}', p, p + d * h * (.26 - .08 * abs(u)), w * .02, lash_look or lid_look, w * .014, parts=2)


# ------------------------------------------------------------------ what has no body

def ghost(m, name, j, look='soul', core='soul_core', veil='soul_dim', k=1.0, long=1.0, sway=0.0, seed=0, face=None, hood=None, arms=True, segs=10, hands=True, ragged=9, wide=1.0, head=None):
    """Somebody without a body, in a pose (pathway_kit.pose): head, breast and arms are there, below them a veil that thins out.
    sway: how far its end drifts to the side. face: a plate for the face. hood: the look of a hood."""
    j = {q: p * k for q, p in j.items()}
    hip, chest, neck, top = j['hip'], j['chest'], j['neck'], j['head']
    side = unit(j['shoulder_l'] - j['shoulder_r'])
    fwd = np.cross((0, 1, 0), side)
    drift = lambda t: side * sway * k * t * t * 9 - fwd * k * t * t * 6 * long
    rows = []
    for t, rx, rz in ((0, 1.7, 1.5), (.09, 4.4, 2.3), (.22, 4.7, 2.9), (.42, 4.0, 2.8), (.62, 4.3, 3.3), (.82, 4.2, 3.6), (1.0, 3.2, 2.8)):
        c = lerp(neck, neck - V((0, 22 * k * long, 0)), t) + drift(t)
        rows.append([c + (-side * math.sin(a) * rx * wide + fwd * math.cos(a) * rz) * k * (1 + .1 * math.sin(3 * a + seed) * t) for a in (q / segs * TAU for q in range(segs))])
    m.skin(name + 'b', rows[:5], look, lap=1.05, lap_h=1.05)
    m.skin(name + 'v', rows[4:], veil, lap=1.05, lap_h=1.05)
    rnd = np.random.RandomState(seed)
    for i in range(ragged):                                            # its hem runs out in rags
        a = (i + rnd.rand() * .5) / ragged * TAU
        root = rows[-1][int(i * segs / ragged) % segs]
        d = V((0, -1, 0)) + drift(1) / (20 * k) + (-side * math.sin(a) + fwd * math.cos(a)) * .15
        m.ray(f'{name}r{i}', root + V((0, .6 * k, 0)), root + unit(d) * (5 + 5 * rnd.rand()) * k * long, 2.6 * k, veil, .3 * k, -side * math.sin(a) + fwd * math.cos(a), parts=2)
    m.limb(name + 'n', [neck - V((0, .8 * k, 0)), lerp(neck, top, .5)], 1.4 * k, 1.2 * k, look, 6, n=1)
    ball(m, name + 'h', tuple(top), 3.3 * k, head or look, 8, 5, tall=1.16)
    if face:
        up = unit(unit(top - neck) + V((0, 1.6, 0)))
        f = unit(np.cross(up, side))
        m.panel(name + 'f', top + f * 3.36 * k + V((0, -.1 * k, 0)), up, f, 5.0 * k, 6.4 * k, face)
    if hood:
        grid = []                                                      # open in front
        for q, (y, r) in enumerate(((4.6, 1.0), (3.6, 3.2), (1.2, 4.4), (-1.8, 4.5), (-4.4, 4.7))):
            grid.append([top + V((0, y * k, 0)) + (side * math.sin(a) * r - fwd * math.cos(a) * r * 1.04) * k for a in np.linspace(-2.25, 2.25, 9)])
        m.skin(name + 'q', grid, hood, closed=False, back=hood, lap=1.06, lap_h=1.05)
    if arms:
        for s in 'lr':
            m.limb(f'{name}u{s}', [j['shoulder_' + s], j['elbow_' + s]], 1.7 * k, 1.3 * k, look, 7, n=2)
            m.limb(f'{name}a{s}', [j['elbow_' + s], j['hand_' + s]], 1.3 * k, .8 * k, look, 7, n=2)
            if hands:
                h, way = j['hand_' + s], unit(j['hand_' + s] - j['elbow_' + s])
                across = unit(np.cross(way, fwd) if abs(way @ fwd) < .9 else side)
                for i in range(4):
                    m.ray(f'{name}g{s}{i}', h + across * (i - 1.5) * .45 * k, h + (way * 3.4 + across * (i - 1.5) * .95) * k, .75 * k, look, .5 * k, np.cross(way, across), parts=2)
    if core:
        m.stud(name + 'c', tuple(lerp(chest, neck, .3)), .95 * k, core)


def verse(m, name, poem, line, r, y, h=2.6, segs=16, spin=0.0, tilt=0.0, wave=.8, inside=True):
    """A line of a poem, once round somebody. h: how high the strip is; its letters are a little over half of that."""
    pic = f'@verse_{poem}_{line}'
    with m.turned(place((0, 0, 0), z=tilt, y=spin * 360, about=(0, y, 0))):
        for i in range(segs):
            a = (i + .5) / segs
            p = V((math.sin(a * TAU) * r, y + wave * math.sin(a * TAU * 3), -math.cos(a * TAU) * r))
            n = V((math.sin(a * TAU), 0, -math.cos(a * TAU)))
            wide = 2 * r * math.tan(math.pi / segs) * 1.01
            slope = wave * math.cos(a * TAU * 3) * 3 / r
            up = unit(V((0, 1, 0)) - np.cross(n, (0, 1, 0)) * -slope)
            u0, u1 = 1 - (i + 1) / segs, 1 - i / segs                    # from the outside it reads to the right
            m.panel(f'{name}{i}', p, up, n, wide, h, (pic, u0, 0, u1, 1), (pic, u1, 0, u0, 1) if inside else None)


# ------------------------------------------------------------------ the pencil

def sketch_line(m, name, a, b, gone=0.0, w=.42, look='pencil_black', seed=0, parts=4, over=.5):
    """A pencil line that overshoots its corners a little; 'gone' of its parts have been rubbed out (they are too thin to be seen)."""
    rnd = np.random.RandomState(seed)
    a, b = V(a, float), V(b, float)
    d = unit(b - a)
    a, b = a - d * over * rnd.rand(), b + d * over * rnd.rand()
    for i in range(parts):
        off = (rnd.rand(3) - .5) * w * .5
        p, q = lerp(a, b, i / parts) + off, lerp(a, b, (i + 1) / parts) + off
        there = rnd.rand() >= gone
        k = 1.0 if there else .04
        m.slab(f'{name}{i}', p, q, w * k, w * k, (.3, .5, -1), look if there else 'pencil_soft', ext=.05)


def sketch_box(m, name, lo, hi, gone=0.0, w=.42, face='pencil', seed=0, line='pencil_black', hatch=True):
    """A box as somebody drew it: twelve lines, and hatching on some of its sides. gone: 0 whole .. 1 rubbed out."""
    (x0, y0, z0), (x1, y1, z1) = lo, hi
    rnd = np.random.RandomState(seed + 100)
    n = 0
    for a, b in (((x0, y0, z0), (x1, y0, z0)), ((x0, y1, z0), (x1, y1, z0)), ((x0, y0, z1), (x1, y0, z1)), ((x0, y1, z1), (x1, y1, z1)),
                 ((x0, y0, z0), (x0, y1, z0)), ((x1, y0, z0), (x1, y1, z0)), ((x0, y0, z1), (x0, y1, z1)), ((x1, y0, z1), (x1, y1, z1)),
                 ((x0, y0, z0), (x0, y0, z1)), ((x1, y0, z0), (x1, y0, z1)), ((x0, y1, z0), (x0, y1, z1)), ((x1, y1, z0), (x1, y1, z1))):
        sketch_line(m, f'{name}l{n}', a, b, gone, w, line, seed + n, 3)
        n += 1
    if hatch:
        c = (V(lo, float) + V(hi, float)) / 2
        dx, dy, dz = x1 - x0, y1 - y0, z1 - z0
        for tag, at, nn, ww, hh in (('n', (c[0], c[1], z0), (0, 0, -1), dx, dy), ('s', (c[0], c[1], z1), (0, 0, 1), dx, dy), ('e', (x1, c[1], c[2]), (1, 0, 0), dz, dy), ('w', (x0, c[1], c[2]), (-1, 0, 0), dz, dy)):
            there = rnd.rand() > gone * 1.15
            k = 1 if there else .02
            m.panel(f'{name}f{tag}', at, (0, 1, 0), nn, ww * k, hh * k, face if there and rnd.rand() > gone * .6 else 'pencil_soft', None)


PERSON = {'head': ((-4, 24, -4), (4, 32, 4)), 'body': ((-4, 12, -2), (4, 24, 2)), 'arm_l': ((4.2, 12, -2), (8, 24, 2)), 'arm_r': ((-8, 12, -2), (-4.2, 24, 2)),
          'leg_l': ((.1, 0, -2), (3.9, 12, 2)), 'leg_r': ((-3.9, 0, -2), (-.1, 12, 2))}


def sketch_person(m, name, gone=0.0, parts=tuple(PERSON), seed=0, w=.42, grow=0.0):
    """A person as a drawing, as big as a player. gone: a number, or a dict {part: number}. grow: how far it stands off the body."""
    for i, part in enumerate(parts):
        lo, hi = PERSON[part]
        g = gone.get(part, 0) if isinstance(gone, dict) else gone
        sketch_box(m, f'{name}{part}', tuple(V(lo, float) - grow), tuple(V(hi, float) + grow), g, w, seed=seed + i * 17)


def crumbs(m, name, count, c, box, seed=0, look=('crumb', 'eraser_worn', 'pencil_black'), fall=0.0, size=.55):
    """What falls when something is rubbed out: little rolled crumbs."""
    rnd = np.random.RandomState(seed)
    for i in range(count):
        p = V(c, float) + (rnd.rand(3) * 2 - 1) * V(box, float) - V((0, fall * (.5 + rnd.rand()), 0))
        d = unit(rnd.rand(3) - .5)
        s = size * (.5 + rnd.rand())
        m.slab(f'{name}{i}', p, p + d * s * 1.9, s * .5, s * .45, (0, 1, .1), look[i % len(look)])


# ------------------------------------------------------------------ strewn things

def scatter(m, name, count, box, look, size=(.4, 1.0), seed=0, c=(0, 0, 0), hollow=0.0):
    """Small dark splinters or lights strewn through a box."""
    rnd = np.random.RandomState(seed)
    for i in range(count):
        d = rnd.rand(3) * 2 - 1
        if hollow:
            d = unit(d) * (hollow + (1 - hollow) * rnd.rand())
        s = lerp(size[0], size[1], rnd.rand() ** 2)
        m.stud(f'{name}{i}', tuple(V(c, float) + d * V(box, float)), s, look[i % len(look)] if isinstance(look, (tuple, list)) else look)


def rays(m, name, c, count, r0, r1, w, look, normal=(0, 0, -1), thick=.4, seed=0, uneven=.35, spin=0.0, bend=0.0):
    """Flat rays round a point."""
    rnd = np.random.RandomState(seed)
    with m.turned(front_to(c, normal)):
        for i in range(count):
            a = i / count * TAU + spin
            d = V((math.sin(a), math.cos(a), 0))
            e = V((math.sin(a + bend), math.cos(a + bend), 0))
            m.ray(f'{name}{i}', d * r0, e * (r0 + (r1 - r0) * (1 - uneven * rnd.rand())), w, look, thick, (0, 0, -1), parts=2)


def shards(m, name, count, c, r0, r1, look, t=1.0, size=(1, 3), seed=0, flat=.3, up=0.0, edge=None):
    """Splinters that fly outward from c: t 0 together .. 1 apart. Each turns less than 45 degrees from step to step."""
    rnd = np.random.RandomState(seed)
    for i in range(count):
        d = unit(rnd.rand(3) * 2 - 1)
        p = V(c, float) + d * lerp(r0, r1 * (.6 + .5 * rnd.rand()), t) + V((0, up * t, 0))
        s = lerp(size[0], size[1], rnd.rand()) * (1 - .4 * t)
        side = unit(np.cross(d, rnd.rand(3) - .5))
        side = unit(side * math.cos(t * 1.6) + np.cross(d, side) * math.sin(t * 1.6))
        l = look[i % len(look)] if isinstance(look, (tuple, list)) else look
        m.slab(f'{name}{i}a', p + side * s, p - side * s * .2, s * .7, s * flat, d, l, edge)
        m.slab(f'{name}{i}b', p - side * s * .2, p - side * s, s * .38, s * flat * .8, d, l, edge)


def dark_cloth(m, name, c, r, h, look='shadow', edge='crimson_dark', n=12, sway=0.0, seed=0, flare=.35, ragged=.4):
    """A cloak of darkness that hangs round a point: long rags, each with a thin lit edge."""
    rnd = np.random.RandomState(seed)
    c = V(c, float)
    for i in range(n):
        a = i / n
        d = polar(a, 1)
        k = 1 - ragged * rnd.rand()
        p0 = c + d * r
        p1 = c + d * r * (1 + flare * .5) + V((math.sin(sway + i) * .6, -h * .5 * k, 0))
        p2 = c + d * r * (1 + flare) + V((math.sin(sway + i) * 1.8, -h * k, math.cos(sway + i * 1.3) * .8))
        w = TAU * r / n * 1.25
        m.slab(f'{name}{i}a', p1, p0, w, .5, d, look, ext=.1)
        m.ray(f'{name}{i}b', p1, p2, w * 1.05, look, .45, d, parts=2)
        if edge:
            m.slab(f'{name}{i}c', p2, p1 + np.cross(d, (0, 1, 0)) * w * .4, w * .1, .5, d, edge)


def names():
    return NAMES


# ------------------------------------------------------------------ the two weapons

def bone_sword(m, name, at, way=(0, 1, 0), flat=(0, 0, -1), k=1.0, pattern='@sword_pattern', long=44.0, dark=1.0, trail=True):
    """The Sword of Darkness: a blade of bone with patterns that light up, darkness running off its edges. at: the middle of its grip."""
    with m.turned(front_to(at, flat, way) @ place((0, 0, 0), size=k)):
        n = 8
        for i in range(n):                                             # the blade: broad, notched like a spine, drawn out to a point
            a, b = i / n, (i + 1) / n
            y0, y1 = 7 + (long - 7) * a, 7 + (long - 7) * b
            w = 6.4 * (1 - a * .35) if i < n - 1 else 3.6
            bend = .9 * math.sin(a * 5)
            uv = (pattern, 0, 1 - b, 1, 1 - a) if pattern.startswith('@') else pattern
            back = (pattern, 1, 1 - b, 0, 1 - a) if pattern.startswith('@') else pattern
            m.panel(f'{name}b{i}', (bend, (y0 + y1) / 2, 0), (0, 1, 0), (0, 0, -1), w, y1 - y0 + .1, uv, back, 1.5, 'bone')
            for s in (-1, 1):                                          # vertebrae: thorns along both edges
                m.fang(f'{name}v{i}{s}', (bend + s * w * .46, y0 + 1.6, 0), (s, .75, 0), 3.0 * (1 - a * .4), 1.6, 'bone_dark', parts=1)
        m.fang(name + 'p', (.3, long - .4, 0), (-.05, 1, 0), 6.5, 3.4, 'bone', thick=.45)
        for s in (-1, 1):                                              # the guard: two ribs and a dark crescent
            m.tube(f'{name}g{s}', through([(0, 5.8, 0), (s * 4, 6.6, 0), (s * 7.6, 9.6, 0), (s * 8.4, 13, 0)], 5), lambda t: 1.35 * (1 - t) + .2, 'bone', 5)
            m.tube(f'{name}q{s}', through([(0, 5.0, 0), (s * 3.4, 4.4, 0), (s * 5.4, 2.4, 0)], 3), lambda t: .95 * (1 - t) + .15, 'bone_dark', 5)
        m.stud(name + 'e', (0, 6.2, -.7), 1.5, 'crimson_light')
        m.limb(name + 'h', [(0, 5.4, 0), (0, -4.6, 0)], .95, .85, 'leather', 6, n=1)
        for i in range(4):
            m.ring_of(f'{name}w{i}', (0, 4 - i * 2.4, 0), 1.05, .5, .3, 'bone_dark', 6)
        ball(m, name + 'k', (0, -5.6, 0), 1.5, 'bone', 6, 4)
        if trail:                                                      # the dark that runs off it
            for i in range(6):
                s = 1 if i % 2 else -1
                y = 12 + i * 5.4
                m.ray(f'{name}d{i}', (s * 2.2, y, 0), (s * (5.4 + .8 * i * dark), y - 7 * dark, 1.5), 2.4, 'shadow_thin', .4, parts=2)


def scythe(m, name, at, way=(0, 1, 0), flat=(0, 0, -1), k=1.0, long=62.0, reach=34.0, rags=5, edge='crimson_light', sway=0.0):
    """The night scythe, black like the night: a crooked shaft and a long blade that stands off to its right (-X seen from the front). at: where a hand holds it, a third up."""
    with m.turned(front_to(at, flat, way) @ place((0, 0, 0), size=k)):
        y0, y1 = -long * .36, long * .64
        shaft = [(1.6, y0, 0), (-.6, lerp(y0, y1, .25), 0), (.9, lerp(y0, y1, .5), 0), (-.3, lerp(y0, y1, .78), 0), (.6, y1, 0)]
        m.limb(name + 's', shaft, 1.1, 1.25, 'bone_black', 6, n=8)
        for i, t in enumerate((.12, .42, .7)):
            m.ring_of(f'{name}r{i}', (.2, lerp(y0, y1, t), 0), 1.55, 1.3, .5, 'crimson_deep', 6)
        ball(m, name + 'j', (.6, y1 - .6, 0), 2.6, 'bone_black', 7, 4)
        m.fang(name + 'x', (1.8, y1, 0), (1, .35, 0), 7.5, 2.6, 'bone_black', thick=.6)
        n = 10
        curve = [V((-reach * t, y1 + 3.5 * math.sin(t * math.pi) * (1 - t * .2) - reach * .46 * t ** 2.1, 0)) for t in (i / n for i in range(n + 1))]
        for i in range(n):                                             # the blade
            t = (i + .5) / n
            w = 7.6 * (1 - t) ** .75 + .5
            d = unit(curve[i + 1] - curve[i])
            low = V((d[1], -d[0], 0)) * (1 if d[0] < 0 else -1)
            low = low if low[1] < 0 else -low
            m.slab(f'{name}b{i}', curve[i + 1] + low * w * .4, curve[i] + low * w * .4, w, .9, (0, 0, -1), 'shadow', ext=.35)
            m.slab(f'{name}e{i}', curve[i + 1] + low * w * .92, curve[i] + low * w * .92, .55 + w * .06, .6, (0, 0, -1), edge, ext=.3)
            m.slab(f'{name}k{i}', curve[i + 1], curve[i], 1.3 * (1 - t * .6), 1.5, (0, 0, -1), 'bone_black', ext=.2)
        for i in range(rags):
            t = .1 + .7 * i / max(1, rags - 1)
            p = curve[int(t * n)]
            m.ray(f'{name}g{i}', p + V((0, .6, 0)), p + V((3 + 3 * math.sin(sway + i), 8 - 2 * t + math.sin(sway * 2 + i), 1.2 * math.cos(sway + i))), 3.2, 'shadow_thin', .4, parts=2)


def robe_rows(m, name, rows, look, segs=12, back=None, lap=1.05):
    """A skirt or a sleeve of cloth from rows (centre, half width, half depth, how deep its folds are), the highest first; folds run down it."""
    grid = []
    for q, (c, rx, rz, fold) in enumerate(rows):
        grid.append([V(c, float) + V((-math.sin(a) * rx * (1 + fold * (1 if i % 2 else -1)), 0, -math.cos(a) * rz * (1 + fold * (1 if i % 2 else -1)))) for i, a in enumerate(j / segs * TAU for j in range(segs))])
    m.skin(name, grid, look, back=back or look, lap=lap, lap_h=1.04)
    return grid


# ------------------------------------------------------------------ riders

def horse(m, name, phase, look=HORSE, k=1.0, eye='@eyes_glint', bridle='leather', hoof='iron', open_=8.0, stretch=1.0, reins=True, smoke=True, seed=0):
    """A galloping horse that looks to the front, withers about 27 k high. phase: 0 .. 1 of its stride; stretch: how far its legs go."""
    t = phase * TAU
    up = 1.4 * math.sin(t) * stretch
    with m.turned(place((0, up * k, 0), x=2.6 * math.cos(t) * stretch, size=k)):
        body(m, name + 'b', [(0, 24.6, -9.5, 3.6, 5.2), (0, 23.6, -5.5, 4.6, 6.0), (0, 22.8, 0, 4.9, 6.1), (0, 22.8, 6, 4.5, 5.6), (0, 23.6, 10.5, 4.4, 5.4), (0, 23.4, 14, 3.0, 3.8)], look['fur'], 10)
        horse_head(m, name + 'h', (0, 37.0 + .6 * math.cos(t), -20.5), .98, look, neck=(0, 26.4, -8.5), open_=open_, eye='@iris_red', bridle=bridle, nod=5 * math.sin(t))
        mane(m, name + 'm', [(0, 41, -17.4), (0, 38, -13), (0, 33, -9), (0, 29, -5)], 5.4, look['tufts'], blow=(0, .1 + .2 * math.sin(t), 1), n=9, seed=seed)
        for i in range(4):
            fore, s = i < 2, -1 if i % 2 == 0 else 1
            a = t + (0 if fore else math.pi * .9) + (.55 if s > 0 else 0)
            x = s * (2.9 if fore else 2.7)
            hip = (x, 22.0, -7.4 if fore else 10.6)
            at = (x, max(0, math.sin(a)) * 8.5 * stretch, hip[2] - math.cos(a) * 12.5 * stretch + (-1 if fore else 1))
            horse_leg(m, f'{name}l{i}', hip, tuple(V(at) - V((0, up, 0))), .96, look, fore, 1.0, hoof, look['tufts'][:1])
        for i in range(7):                                             # its tail
            a = (i - 3) * .22
            p = V((.5 * a, 26.4, 13.6))
            d = unit(V((a * .8, .25 + .22 * math.sin(t + i), 1)))
            m.panel(f'{name}q{i}', p + d * 7.5, -d, unit(V((1, .1, a))), 4.2, 16, look['tufts'][i % len(look['tufts'])], look['tufts'][i % len(look['tufts'])])
        if reins:
            for s in (-1, 1):
                m.slab(f'{name}r{s}', (s * 2.0, 30.6, -29.5), (s * 1.6, 33.2, -5.5), .45, .5, (0, 1, 0), bridle)
        if smoke:                                                      # the dark that its hooves tread out, its breath
            for i in range(6):
                a = t + i * 1.05
                m.ray(f'{name}s{i}', (3.5 * math.sin(i * 2), 3 + 3 * math.sin(a), 4 + 3 * i), (5.5 * math.sin(i * 2 + .3), 6 + 4 * math.sin(a + 1), 17 + 4 * i), 4.6, 'shadow_thin', .5, (0, 1, 0), parts=3)
            for s in (-1, 1):
                m.ray(f'{name}n{s}', (s * .9, 27.2, -30.6), (s * (3 + math.sin(t)), 26, -36 - 2 * math.cos(t)), 1.4, 'mist', .3, (0, 1, 0), parts=2)


def rider(m, name, t, look='shadow', dark='shadow_edge', k=1.0, cloak='shroud', head=None, sit=(0, 27.5, 1.5), raise_=0.0, cloak_long=1.0):
    """Somebody who sits on horse(...), with a cloak that flies. raise_: 0 both hands on the reins .. 1 its right hand lifted high. Returns where its right hand is."""
    x, y, z = sit
    a = V((-6.5, 14 + 13 * raise_, -7 + 5 * raise_))
    j = dict(hip=(x, y, z), chest=(x, y + 8.5, z - 1.6), neck=(x, y + 11.4, z - 2.4), head=(x, y + 15.2, z - 3.2), shoulder_l=(4.6, y + 10.6, z - 1.8), shoulder_r=(-4.6, y + 10.6, z - 1.8),
             elbow_l=(6.2, y + 6.0, z - 3.4), hand_l=(2.2, y + 5.2, z - 8.4), elbow_r=tuple(V((-6.6, y + 6.0 + 7 * raise_, z - 2.6))), hand_r=tuple(lerp(V((-2.2, y + 5.2, z - 8.4)), V((-7.6, y + 19, z - 5)), raise_)),
             leg_l=(2.6, y - .4, z - .4), leg_r=(-2.6, y - .4, z - .4), knee_l=(6.4, y - 4.4, z - 5.6), knee_r=(-6.4, y - 4.4, z - 5.6), foot_l=(6.2, y - 12.5, z - 2.6), foot_r=(-6.2, y - 12.5, z - 2.6))
    m.doll(name + 'd', {q: V(p, float) for q, p in j.items()}, look, dark, head, k, segs=7)
    if cloak:
        n = 7
        rows = []
        for q in range(6):
            g = q / 5
            rows.append([V(((i / (n - 1) - .5) * 2 * (4.6 + 7.5 * g), y + 11.4 - 8 * g + 3.2 * math.sin(t + g * 4) * g + 1.4 * math.sin(i * 1.9 + t) * g, z + .8 + 19 * g * cloak_long)) for i in range(n)])
        m.skin(name + 'c', rows, cloak, closed=False, back=cloak, lap=1.05, lap_h=1.05)
        for i in range(n):
            p = rows[-1][i]
            m.ray(f'{name}e{i}', p - V((0, 0, .8)), p + V((0, 1.4 * math.sin(t + i), 6 + 2 * math.sin(i * 2.3))), 3.0, cloak, .4, (0, 1, 0), parts=2)
    return j['hand_r']
