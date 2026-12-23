"""The models of key 7 of the Eternal Edict pathway (Weave, Judge, Gather): the loom, the web, the Blade of Fate and its giant
sister, what Sever and the Eternal Edict show, the river. sculpt.py says how a figure is made, pictures3.py draws the plates.

    python3 tools/model_gen/blade_of_fate/generate.py src/main/resources/assets/circle_of_inevitability --only models3
    python3 tools/model_gen/blade_of_fate/key7_look.py out.png                  the scenes as EternalEdictFxHighest places them
"""
import math
import sys

import numpy as np

from kit import PLATES, Model, model, write
import textures  # noqa: F401
import pictures  # noqa: F401
import pictures3  # noqa: F401
from models import drop
from models2 import FRAMES, rounds
from pictures3 import SIGNS3
from sculpt import Sculpt, around, place, unit

sin, cos, pi, tau = math.sin, math.cos, math.pi, math.tau
LIT = '.glow().unshaded().seeThrough()'


# ------------------------------------------------------------------ the loom

def standing_loom(m, p, torn=0.0):
    """p: where in its round of movement; torn 0..1: its threads snapped and flying back."""
    x, top, n = 13.0, 27.0, 13
    lean = 9 * torn
    for s in (1, -1):
        with m.turned(place(z=-s * lean, about=(s * x, 0, 0))):
            m.slab(f'post{s}', (s * x, top, 0), (s * x, 0, 0), .6, .6, (0, 0, -1), 'light_soft')
            m.slab(f'post_in{s}', (s * (x - .9), top - 1, 0), (s * (x - .9), 1.4, 0), .18, .18, (0, 0, -1), 'light')
            m.slab(f'foot{s}', (s * x, .25, 3.6), (s * x, .25, -3.6), .5, .5, (0, 1, 0), 'light')
            for q in (1, -1):
                m.slab(f'brace{s}_{q}', (s * x, 5, 0), (s * x, .4, q * 3.2), .22, .22, (1, 0, 0), 'light_soft')
            drop(m, f'finial{s}', (s * x, top + 2.6, 0), 1.0)
    crown_ = [(-x + 2 * x * i / 12, top + 1.6 * sin(pi * i / 12) - 5 * torn * sin(pi * i / 12), 0) for i in range(13)]
    m.thread('arch', crown_, .3, 'light')
    m.slab('beam_top', (x + .9, top - 1.6 - 2 * torn, 0), (-x - .9, top - 1.6 + 1.4 * torn, 0), .42, .42, (0, 0, -1), 'light')
    m.slab('beam_low', (x + .9, 3.0, 0), (-x - .9, 3.0, 0), .42, .42, (0, 0, -1), 'light')
    for i in range(n):
        wx = (i - (n - 1) / 2) * 1.86
        shed = (1.0 if i % 2 else -1.0) * sin(p)
        high, low = top - 1.8, 3.2
        if torn:                                                    # each half curls back to its beam
            k = torn * (.75 + .25 * ((i * 5) % 4) / 3)
            curl = lambda y0, y, way: (wx + 2.2 * k * sin(abs(y - y0) * .55 + i) * abs(y - y0) / 12, y0 + (y - y0) * (1 - .55 * k), -way * 2.6 * k * abs(y - y0) / 12)
            pts_up = [curl(high, y, 1) for y in (high, 21.6, 18.0, 15.0)]
            pts_low = [curl(low, y, 1) for y in (15.0, 12.0, 8.0, low)]
        else:
            z = lambda y: shed * max(0, 1 - abs(y - 15) / 10.5)
            pts_up = [(wx, y, z(y)) for y in (high, 21.6, 18.0, 15.0)]
            pts_low = [(wx, y, z(y)) for y in (15.0, 12.0, 8.0, low)]
        m.thread(f'warp_up{i}', pts_up, .15, lambda t, i=i: 'light' if i % 2 else 'light_soft')
        m.thread(f'warp_low{i}', pts_low, .15, lambda t, i=i: 'light' if i % 2 else 'light_soft')
        t = .5 + .5 * sin(p + i * 1.7)                              # a drop slides along each, up and down
        y = 12.8 + 8.4 * t
        drop(m, f'slide{i}', (wx + (3 * torn * sin(i)), y - 9 * torn, -.35), .52 if i % 3 else .74)
        drop(m, f'hang{i}', (wx, 1.0 - .6 * (i % 2) - .15 * sin(p + i) - 1.2 * torn, 0), .42)
        m.slab(f'hang_thread{i}', (wx, 3.0, 0), (wx, 1.6 - .6 * (i % 2), 0), .1, .1, (0, 0, -1), 'light_soft')
    for j in range(6):                                              # what is woven already
        y = 4.1 + j * 1.15
        m.slab(f'weft{j}', (11.6, y, -.05 - 1.5 * torn * j / 6), (-11.6, y + torn * 1.2 * sin(j), -.05), .92, .02, (0, 0, -1), 'threads_soft' if j < 5 else 'light_faint')
        for c in range(7):
            m.panel(f'knot{j}_{c}', ((c - 3 + .5 * (j % 2) - .25) * 3.3, y, -.2 - 1.5 * torn * j / 6), (1, 1, 0), (0, 0, -1), .55, .55, 'silver', 'silver')
    sx = 9.6 * sin(p)
    m.slab('weft_thread', (11.6, 10.6, 0), (sx, 12.4 - 6 * torn, -.3), .13, .13, (0, 0, -1), 'light')
    with m.turned(place((sx, 12.4 - 6 * torn, -.6), z=30.0 * torn)):
        shuttle_shape(m, 'shuttle', .42)


def shuttle_shape(m, name, k=1.0):
    """A boat of silver lying along x, 7.6 long at k 1, a drop in its open middle."""
    xs = ((3.8, .12), (2.6, .75), (1.3, 1.12), (-1.3, 1.12), (-2.6, .75), (-3.8, .12))
    for i in range(5):
        (a, ra), (b, rb) = xs[i], xs[i + 1]
        r = (ra + rb) / 2
        for s in (1, -1):
            if i == 2:
                m.slab(f'{name}_rail{s}', (a * k, s * .95 * k, 0), (b * k, s * .95 * k, 0), .34 * k, 1.5 * k, (0, 0, -1), 'silver', ext=.12 * k)
            else:
                m.slab(f'{name}_{i}_{s}', (a * k, s * ra * .55 * k, 0), (b * k, s * rb * .55 * k, 0), r * 1.0 * k, r * 1.35 * k, (0, 0, -1), 'silver' if i in (1, 3) else 'light', ext=.05 * k)
    with m.turned(place(z=90)):
        drop(m, name + '_drop', (0, 0, 0), .58 * k)


@model
def great_loom():
    out = rounds(lambda m, p: standing_loom(m, p), f'an illusory loom, 1.7 blocks wide and 1.9 high, before whoever weaves at it: frames 0 to 4 its round of movement '
                 f'(4 = 0), 5 and 6 its threads snapping back (.frames(7).smooth()). Pivot 8,0,8. {LIT}')
    for torn in (.45, 1.0):
        m = Sculpt(out[0].credit, out[0].hints)
        standing_loom(m, 0.0, torn)
        out.append(m)
    return out


@model
def shuttle():
    m = Sculpt(f'a silver shuttle lying along x, a drop in it, its thread trailing behind it (to +x). 0.7 blocks, the thread 1 more. Pivot 8,8,8. .glow().seeThrough()')
    with m.turned(place((0, 8, 0))):
        shuttle_shape(m, 's', 1.5)
        m.thread('trail', [(5.6 + 3 * i, 1.0 * sin(i * .9), .5 * sin(i * 1.3)) for i in range(7)], lambda t: .3 - .16 * t, lambda t: 'light' if t < .5 else 'light_soft' if t < .8 else 'light_faint')
    return m


@model
def pattern():
    """0 good, 1 with a red thread."""
    out = []
    for name in ('pattern_good', 'pattern_bad'):
        m = Model(f'a round of plaited threads, a drop at its heart: 0 good, 1 with one red thread (.frames(2)). Standing, 1 block. Pivot 8,8,8. {LIT}')
        m.flip = True
        m.sheet('front', (8, 8, 8), 16, 16, name)
        out.append(m)
    return out


# ------------------------------------------------------------------ what a weave brings

def rock(m, k=1.0, seed=3):
    """A jagged piece of the sky: flat above, broken below."""
    rnd = np.random.RandomState(seed)
    n = 9
    base = [rnd.uniform(.82, 1.16) for _ in range(n)]
    ring = lambda y, r, j: [around((i + .5) / n, r * (base[i] + rnd.uniform(-j, j)), r * (base[i] + rnd.uniform(-j, j)), y + rnd.uniform(-j, j) * 5) for i in range(n)]
    rows = [ring(13.5, 7.4, .02), ring(11.8, 9.6, .05), ring(6.6, 8.6, .1), ring(2.6, 5.0, .14), ring(-1.6, 1.5, .2)]
    look = lambda r, c: ('@sky_face', c / n, .1 + r * .2, (c + 1) / n, .3 + r * .2)
    m.skin('stone', [[v * k for v in row] for row in rows], look, lap=1.12, lap_h=1.1, fit=.8)
    m.panel('top', (0, 13.5 * k, 0), (0, 0, -1), (0, 1, 0), 13.4 * k, 13.4 * k, '@sky_face')
    m.panel('top_b', (0, 13.44 * k, 0), (1, 0, -1), (0, 1, 0), 13.4 * k, 13.4 * k, '@sky_face')
    for i in range(n):                                              # its edge is still bright where it broke off
        m.slab(f'rim{i}', rows[1][i] * k, rows[1][(i + 1) % n] * k, .5, .5, (0, 1, 0), 'light', ext=.12)
        if i % 2:
            m.slab(f'crack{i}', rows[1][i] * k, rows[3][i] * k * 1.0 + np.array([0, 0, 0]), .3, .3, unit((rows[1][i][0], 0, rows[1][i][2])), 'light', ext=.05)


@model
def sky_piece():
    m = Sculpt('a loose piece of the sky, starry, silver where it broke, 1.2 blocks across; its lowest point at the pivot 8,-1.6,8. .glow()')
    rock(m)
    return m


@model
def sky_shards():
    """0 together, 1 flung apart."""
    frames, hints = [], {}
    for f in (0, 1):
        rnd = np.random.RandomState(4)
        m = Sculpt('the same piece breaking on the ground: 0 together, 1 flung out (.frames(2).smooth()). Pivot 8,0,8. .glow()', hints)
        for i in range(14):
            a, r, y = tau * i / 14 + rnd.uniform(-.2, .2), rnd.uniform(2, 6), rnd.uniform(1, 9)
            size = np.array([rnd.uniform(2.2, 4.4), rnd.uniform(2.6, 5), rnd.uniform(.5, 1.3)])
            out = np.array([sin(a), 0, cos(a)])
            c = out * r + (0, y, 0)
            turn_ = rnd.uniform(-60, 60)
            if f:
                c = out * (r + rnd.uniform(12, 24)) + (0, rnd.uniform(1, 8), 0)
                turn_ += 150
            u, v = rnd.rand(2) * .7
            up = unit((sin(math.radians(turn_)) * cos(a), cos(math.radians(turn_)), -sin(math.radians(turn_)) * sin(a)))
            m.panel(f's{i}', c, up, out, size[0], size[1], ('@sky_face', u, v, u + .28, v + .28), ('@sky_face', u, v, u + .28, v + .28), size[2], 'silver' if i % 3 else 'light')
        frames.append(m)
    return frames


@model
def sky_hole():
    m = Model(f'the hole a piece of the sky fell out of, 1 block, lying (seen from below and above). Pivot 8,8,8. {LIT}')
    m.sheet('hole', (8, 8, 8), 16, 16, 'sky_hole', 'ud')
    return m


@model
def still_heart():
    def make(m, p):
        m.extrude('heart', 'heart', (8, 9, 8), 11, 3.2)
        return m
    m = Model('a silver heart in a cage of threads, 0.9 blocks. Standing. Pivot 8,8,8. .glow().seeThrough()')
    make(m, 0)
    for i, (dx, dy) in enumerate(((-4.2, 3), (0, 1.4), (4.2, 3))):                       # it hangs on three
        m.box(f'hold{i}', [8 + dx - .14, 9 + dy, 7.86], [8 + dx + .14, 21 - abs(dx) * .4, 8.14], 'light_soft')
    return m


@model
def web():
    m = Sculpt(f'a spider\'s web lying on the ground, 1 block across (scale it to twice the radius). Pivot 8,0,8. {LIT}')
    for i in range(4):
        m.sheet(f'q{i}', (8 * (i % 2) - 4, .1, -4 + 8 * (i // 2)), 8, 8, f'web_{i}', 'ud')
    return m


@model
def cocoon():
    m = Sculpt(f'threads wound round a body, 1 block across and 1 high, open above and below. .spin(). Pivot 8,0,8. {LIT}')
    n = 12
    ring = lambda y, r: [around((i + .5) / n, r, r, y) for i in range(n)]
    m.skin('out', [ring(16, 6.6), ring(10.5, 7.4), ring(5, 7.6), ring(0, 8.4)], '@cocoon', back=True, lap=1.02)
    return m


@model
def past_pane():
    """0..3 the four pictures, 4..7 the same sewn in with red."""
    out = []
    for f in range(8):
        m = Sculpt(f'a faded picture on threads, 0.7 blocks wide: 0 a house, 1 two hand in hand, 2 a child under a tree, 3 a road; 4 to 7 the same, sewn on with red thread '
                   f'(.frames(8)). Standing, read from the front, a blank back. Pivot 8,8,8. .glow().seeThrough()')
        m.flip = True
        i, bad = f % 4, f >= 4
        with m.turned(place((0, 8, 0))):
            m.panel('pane', (0, 0, 0), (0, 1, 0), (0, 0, -1), 11, 13, f'@pane_{i}', 'paper', .3)
            for s in (1, -1):
                for t in (1, -1):                                   # torn off its threads at every corner
                    c = np.array([s * 5.1, t * 6.1, -.2])
                    m.thread(f'corner{s}{t}', [c, c + (s * 1.6, t * 1.2, -.3), c + (s * 2.4, t * 3.2, .2), c + (s * 4.4, t * 4.2, .6)], .2, lambda q: 'light' if q < .6 else 'light_soft')
            if bad:
                for j in range(6):
                    y, x = 5.6 - j * 2.2, -1.9 + 1.0 * ((j * 5) % 3)
                    m.slab(f'stitch{j}', (x + 1.3, y + .7, -.32), (x - 1.3, y - .7, -.32), .3, .2, (0, 0, -1), 'cut')
                m.slab('seam', (.4, 6.2, -.24), (-.7, -6.4, -.24), .16, .1, (0, 0, -1), 'cut')
        out.append(m)
    return out


@model
def three_fates():
    def make(m, p):
        for i, (x, low, z) in enumerate(((11, 0, 1.4), (0, -1.6, 0), (-11, .4, 1.4))):
            sway = .5 * sin(p + i * 2)
            with m.turned(place((x + sway, 8 + low + .3 * cos(p + i), z), y=-x * 1.6 + 6 * sin(p + i * 2.1), z=1.6 * sin(p + i))):
                m.panel(f'card{i}', (0, 0, 0), (0, 1, 0), (0, 0, -1), 7.4, 11.8, '@card_back', '@card_back', .3, 'silver')
                drop(m, f'drop{i}', (0, -9.2, 0), .8)
                m.slab(f'tie{i}', (0, -5.8, 0), (0, -7.8, 0), .14, .14, (0, 0, -1), 'light')
            m.thread(f'thread{i}', [(x + sway, 13.8 + low, z), (x + sway * .7, 18, z), (x + sway * .3, 23, z), (x, 28, z)], .2, lambda t: 'light' if t < .5 else 'light_soft' if t < .8 else 'light_faint')
    return rounds(make, 'three cards hanging side by side on threads of fate, their backs to the front, 1.9 blocks wide. Pivot 8,8,8. .glow().seeThrough()')


@model
def fate_card():
    m = Sculpt('one of the three alone, on a short thread, a drop under it. 0.75 blocks high. Pivot 8,8,8. .glow().seeThrough()')
    with m.turned(place((0, 8, 0))):
        m.panel('card', (0, 0, 0), (0, 1, 0), (0, 0, -1), 7.4, 11.8, '@card_back', '@card_back', .35, 'silver')
        m.slab('up', (0, 10.5, 0), (0, 5.7, 0), .22, .22, (0, 0, -1), 'light')
        drop(m, 'drop', (0, -8.6, 0), .8)
    return m


# ------------------------------------------------------------------ the blade

def profile(t):
    """The blade at t (0 guard, 1 point): how far its edge and its back stand off the middle, how thick, how far it has curved."""
    edge = 1.0 * (1 - max(0, (t - .62) / .38) ** 2.2) * (1 - .12 * t)
    back = .82 * (1 - max(0, (t - .84) / .16) ** 1.5) * (1 - .1 * t)
    return edge, back, .30 * (1 - .75 * t ** 2), -.55 * t ** 2.4


def blade(m, y0, long, wide, moon, night, rows, thick=1.0):
    """Standing, its silver edge to +x."""
    ts = [1 - (i / rows) ** 1.25 * 1.0 for i in range(rows + 1)]
    grid = []
    for t in ts:
        e, b, d, c = profile(min(t, .995))
        y = y0 + long * t
        e, b, d, c = e * wide, b * wide, d * wide * thick, c * wide
        grid.append([(c + e, y, 0), (c + .06 * wide, y, -d), (c - b, y, 0), (c + .06 * wide, y, d)])

    def look(r, c):
        v0, v1 = 1 - ts[r], 1 - ts[r + 1]
        pic, u0, u1 = ((moon, 0, 1), (night, 1, 0), (night, 0, 1), (moon, 1, 0))[c]
        return ('@' + pic, u0, v0, u1, v1)
    m.skin('blade', grid, look, lap=1.05, lap_h=1.03, fit=.62)
    #   the line where the moonlight ends, before and behind
    for s in (1, -1):
        for r in range(rows):
            a, b = np.array(grid[r][1 if s > 0 else 3]), np.array(grid[r + 1][1 if s > 0 else 3])
            m.slab(f'ridge{s}_{r}', a, b, .1 * wide, .05 * wide, (0, 0, -s), 'light', ext=.03)


def hilt(m, y1, k, p, tails=True):
    """The guard at y1, all of it below: a crescent open to the blade, three drops, a grip wound with linen, a ring."""
    v = lambda x, y, z=0.0: (x * k, y1 + y * k, z * k)
    arc = [v(2.5 * sin(a), .95 - 1.15 * cos(a) + .0, 0) for a in np.linspace(-1.75, 1.75, 11)]
    m.thread('guard', arc, lambda t: (.34 + .34 * sin(pi * t)) * k, 'silver', ext=.06 * k)
    m.panel('heart', v(0, -.1), (1, 1, 0), (0, 0, -1), .95 * k, .95 * k, 'silver', 'silver', .95 * k, 'silver')
    for s in (1, -1):
        m.panel(f'eye{s}', v(0, -.1, -.52 * s), (1, 1, 0), (0, 0, -s), .5 * k, .5 * k, 'light')
        drop(m, f'horn{s}', v(s * 2.5, 1.95), .3 * k)
    m.slab('grip', v(0, -.5), v(0, -5.3), .62 * k, .62 * k, (0, 0, -1), 'night')
    for i in range(8):
        y = -.95 - i * .56
        m.slab(f'wind{i}', v(.36, y + .16), v(-.36, y - .16), .3 * k, .76 * k, (0, 0, -1), 'linen' if i % 2 else 'silver_dark')
    for i in range(8):                                              # a ring for its pommel
        a, b = tau * i / 8, tau * (i + 1) / 8
        m.slab(f'ring{i}', v(.62 * sin(a), -5.95 + .62 * cos(a)), v(.62 * sin(b), -5.95 + .62 * cos(b)), .26 * k, .26 * k, (0, 0, -1), 'silver', ext=.04 * k)
    if tails:                                                       # what it cut last still hangs from it
        for i, (long, late) in enumerate(((5.4, 0), (3.6, 1.4))):
            pts = [v(.12 * i + .24 * j * .3 * sin(p - j * .8 + late), -6.5 - long * j / 4, .22 * j * .3 * cos(p - j * .8 + late)) for j in range(5)]
            m.thread(f'tail{i}', pts, .13 * k, lambda t: 'light' if t < .6 else 'light_soft')
            if i == 0:
                drop(m, 'tail_drop', np.array(pts[-1]) - (0, .7 * k, 0), .32 * k)
            else:
                m.panel('tail_cut', pts[-1], (1, 1, 0), (0, 0, -1), .26 * k, .26 * k, 'cut', 'cut', .26 * k, 'cut')


@model
def fate_blade():
    def make(m, p):
        blade(m, 6.6, 23, 1.05, 'blade_moon', 'blade_night', 13)
        hilt(m, 6.3, .95, p)
    return rounds(make, 'the Blade of Fate: a long thin knife, one side night, the other moonlit (its edge, to +x), a crescent for a guard, the end of a cut thread at its '
                        'pommel. 2.1 blocks, pivot 8,3.4,8 = the grip. .glow().seeThrough()')


@model
def judgement_blade():
    """14 blocks at scale 3.5: point up; its point is the pivot."""
    m = Sculpt('the blade of the Final Judgement, point up, 4 blocks at scale 1 (14 at 3.5). Pivot 8,64,8 = its point: modelAlong(DOWN) and it falls point first. .glow().seeThrough()')
    blade(m, 15.6, 48.2, 3.5, 'judge_moon', 'judge_night', 18, 1.1)
    hilt(m, 15.2, 2.1, .7, False)
    for i in range(6):                                              # threads it has gathered, each with its drop
        s, x = (1 if i % 2 else -1), 2.2 + i // 2 * 1.5
        long = 7 + (i * 5) % 7
        y = 17.6 - .9 * abs(x - 5) * .6
        m.thread(f't{i}', [(s * x, y, 0), (s * (x + .6), y - long * .5, .5 * s), (s * (x + .3), y - long, .3 * s)], .16, lambda t: 'light' if t < .6 else 'light_soft')
        drop(m, f'd{i}', (s * (x + .3), y - long - 1.6, .3 * s), .8)
    return m


@model
def blade_threads():
    """0 in the shape of the blade, 1 risen and adrift."""
    frames, hints = [], {}
    for f in (0, 1):
        rnd = np.random.RandomState(6)
        m = Sculpt(f'the giant blade when only threads are left of it: 0 in its shape, 1 adrift toward the hilt (.frames(2).smooth()). Pivot 8,64,8 as judgement_blade. {LIT}', hints)
        for i in range(20):
            q = (i % 10 + .5) / 10 * 2 - 1
            t1 = rnd.uniform(.5, 1.0) * (1 - .35 * abs(q))
            t0 = rnd.uniform(0, .3)
            e, b, d, c = profile(.3)
            x, z = q * 3.1, (1 if i < 10 else -1) * .7
            pts = []
            for j in range(6):
                t = t1 + (t0 - t1) * j / 5
                y = 15.6 + 48.2 * t
                w = 1 - max(0, (t - .7) / .3) ** 2 * .9
                pt = np.array([x * w - 1.6 * t ** 2.4, y, z])
                if f:
                    a = i * 1.3 + j * .9
                    pt = pt + (4.5 * sin(a) * (.5 + .1 * j) + x * .9, -16 - rnd.uniform(0, 3) - 5 * ((i * 3) % 5) / 4, 4.5 * cos(a) * (.5 + .1 * j) + z * 3)
                pts.append(pt)
            m.thread(f't{i}', pts, .24, 'light' if i % 3 else 'river')
        frames.append(m)
    return frames


@model
def cleft():
    m = Sculpt(f'the slit the blade left in the ground, light and a line of red in it, 1 block. Pivot 8,0,8. {LIT}')
    m.sheet('cleft', (0, .1, 0), 16, 16, 'cleft', 'ud', both=False)
    return m


@model
def night_dome():
    m = Sculpt('the sky as the judge sees it: a dome, 1 block across at scale 1 (scale it to twice the radius), seen only from inside. Pivot 8,0,8. .glow().unshaded()')
    n, r = 20, 8.0
    ring = lambda a: [around(i / n, r * cos(a), r * cos(a), r * sin(a)) for i in range(n)]
    angles = [math.radians(a) for a in (88, 66, 46, 28, 12, -3)]
    m.skin('sky', [ring(a) for a in angles], lambda row, c: ('@night_dome', c / n, row / 5, (c + 1) / n, (row + 1) / 5), lap=1.01, lap_h=1.01, flip=True)
    return m


# ------------------------------------------------------------------ Sever

@model
def taut_thread():
    """0 taut, 1 cut, 2 both ends flown back."""
    frames, hints = [], {}
    for f in range(3):
        m = Sculpt(f'one thread of fate from the ground to the sky: 0 taut, 1 just cut, 2 its ends flown back and curled (.frames(3).smooth()). 5 blocks, its cut at the pivot '
                   f'8,8,8. {LIT}', hints)
        n = 16
        for s in (1, -1):
            pts = []
            for j in range(n + 1):
                q = j / n                                           # 0 at the cut
                away = 40 * q
                if f == 0:
                    pt = (0, 8 + s * away, 0)
                elif f == 1:
                    pt = (1.6 * sin(q * 7) * (1 - q), 8 + s * (away + 2.2 * (1 - q)), .8 * cos(q * 6) * (1 - q))
                else:                                               # it winds up like a spring
                    a, r = (1 - q) * 9.5, 6.5 * (1 - q) ** .8
                    pt = (r * sin(a) * s, 8 + s * (12 + 28 * q), r * cos(a) - r)
                pts.append(pt)
            m.thread(f't{s}', pts, lambda t: .42 - .2 * t, lambda t: ('cut' if t < .1 else 'light' if t < .7 else 'light_soft' if t < .9 else 'light_faint'))
        frames.append(m)
    return frames


@model
def branch():
    """One branch of a fate: 0 whole, 1 cut, 2 fallen away."""
    frames, hints = [], {}
    for f in range(3):
        m = Sculpt(f'a thread that branches: 0 whole, 1 one branch cut, 2 it falls (.frames(3).smooth()). 1.5 blocks high. Pivot 8,8,8. {LIT}', hints)
        with m.turned(place((0, 8, 0))):
            m.thread('stem', [(0, -12, 0), (.5, -6, 0), (-.3, 0, 0), (.4, 6, 0), (0, 12, 0)], .36, lambda t: 'light')
            m.thread('left', [(-.3, 0, 0), (-3, 3.5, 0), (-4.4, 8, 0)], .26, lambda t: 'light' if t < .6 else 'light_soft')
            m.thread('stub', [(.5, -5, 0), (2.4, -2.6, 0)], .3, 'light' if f == 0 else 'light')
            m.panel('end', (2.4, -2.6, 0), (1, 1, 0), (0, 0, -1), .7 if f else .3, .7 if f else .3, 'cut', 'cut', .5, 'cut')
            off = np.array([(0, 0, 0), (1.6, .2, -.6), (4.6, -9.5, -2)][f], float)
            spin = (0, 14, 75)[f]
            with m.turned(place(off, z=-spin, about=(4.6, 0, 0))):
                m.thread('cut', [(2.6, -2.4, 0), (4.8, .8, 0), (6.6, 5.4, 0), (6.8, 9, 0)], .28, lambda t: 'light' if t < .8 else 'light_soft')
                m.thread('twig', [(4.8, .8, 0), (8, 2.6, 0)], .2, 'light')
                m.panel('end_b', (2.6, -2.4, 0), (1, 1, 0), (0, 0, -1), .6, .6, 'cut', 'cut', .5, 'cut')
                drop(m, 'leaf', (8.4, 1.4, 0), .5)
        frames.append(m)
    return frames


def severed(name):
    def make():
        frames, hints = [], {}
        for f in range(2):
            m = Model(f'the sign of what Sever takes ({name[4:]}), in two halves: 0 whole, 1 slid apart along the cut (.frames(2).smooth()). 1 block. Pivot 8,8,8. .glow().seeThrough()', hints)
            for i, way in enumerate(((-1, 1), (1, -1))):
                m.extrude(f'h{i}', f'half_{name}_{i}', (8 - way[0] * 2.6 * f, 8 + way[1] * (2.0 if i == 0 else 3.4) * f, 8 + i * .02), 15, 2.6)
            frames.append(m)
        return frames
    make.__name__ = 'severed_' + name[4:]
    return make


def named_end(name):
    def make():
        m = Model(f'the sign of an end the Eternal Edict names ({name[4:]}), solid, 1 block. Standing. Pivot 8,8,8. .glow().seeThrough()')
        m.extrude('sign', 'sign_' + name, (8, 8, 8), 16, 2.4)
        return m
    make.__name__ = 'sign_' + name
    return make


for _name in SIGNS3:
    model(severed(_name) if _name.startswith('cut_') else named_end(_name))


# ------------------------------------------------------------------ the Eternal Edict

@model
def hourglass():
    """0 full, 1 run out."""
    frames, hints = [], {}
    for f in (0, 1):
        m = Sculpt('an hourglass made of silver thread, light for its sand: 0 full, 1 run out (.frames(2).smooth(): the sand sinks and piles up between them). 1.5 blocks high. Pivot 8,0,8. '
                   '.glow().seeThrough()', hints)
        n = 10
        ring = lambda y, r: [around((i + .5) / n, r, r, y) for i in range(n)]
        for j, y in enumerate((.6, 23.4)):                          # the two plates: rings with a web across
            for i in range(n):
                m.slab(f'rim{j}_{i}', ring(y, 6.3)[i], ring(y, 6.3)[(i + 1) % n], .8, .7, (0, 1, 0), 'silver', ext=.1)
            for i in range(5):
                a = pi * i / 5
                m.slab(f'spoke{j}_{i}', (6.2 * sin(a), y, 6.2 * cos(a)), (-6.2 * sin(a), y, -6.2 * cos(a)), .22, .16, (0, 1, 0), 'light')
        for i in range(3):                                          # three to hold it, each twisted of two
            a = tau * i / 3 + .5
            c = np.array([6.0 * sin(a), 0, 6.0 * cos(a)])
            for s in (0, 1):
                m.thread(f'post{i}_{s}', [c + (.42 * sin(j * 1.4 + pi * s), 1 + j * 2.2, .42 * cos(j * 1.4 + pi * s)) for j in range(11)], .3, 'silver' if s else 'light')
            drop(m, f'top{i}', c + (0, 26.2, 0), .7)
        prof = ((22.8, 4.9), (19.4, 4.7), (15.6, 2.6), (12.6, .62), (11.4, .62), (8.4, 2.6), (4.6, 4.7), (1.2, 4.9))
        m.skin('glass', [ring(y, r) for y, r in prof], 'glass_thin', back='glass_thin', lap=1.02)
        #   the sand: above it keeps to the funnel as it sinks, below it heaps up
        level = 19.8 - 6.9 * f
        r_at = lambda y: float(np.interp(y, [p[0] for p in prof][::-1], [p[1] for p in prof][::-1])) * .9
        ys = [level, level - (level - 12.4) * .45, 12.3]
        tops = [ring(y, max(.05, r_at(y))) for y in ys]
        m.skin('sand_up', tops, 'light', lap=1.05)
        m.panel('sand_up_top', (0, level, 0), (0, 0, -1), (0, 1, 0), max(.05, 2 * r_at(level) * .9), max(.05, 2 * r_at(level) * .9), 'light')
        high = .3 + 6.4 * f
        heap = [ring(1.3 + high, .12 + .3 * f), ring(1.3 + high * .45, .3 + 3.1 * f), ring(1.25, .5 + 3.8 * f)]
        m.skin('sand_low', heap, 'light', lap=1.05)
        m.slab('falls', (0, 12.4, 0), (0, 1.6 + high * .8, 0), .22, .22, (0, 0, -1), 'light')
        frames.append(m)
    return frames


# ------------------------------------------------------------------ the river of fate

@model
def fate_river():
    m = Sculpt('dark water that lies over the ground, 1 block across at scale 1 (scale it to twice the radius): one plate, mirrored four times. Pivot 8,0,8. .glow().unshaded()')
    for i in range(4):
        x, z = 1 - 2 * (i % 2), 2 * (i // 2) - 1
        u0, u1 = (0, 1) if x < 0 else (1, 0)
        v0, v1 = (0, 1) if z < 0 else (1, 0)
        m.panel(f'q{i}', (4 * x, .1, 4 * z), (0, 0, -1), (0, 1, 0), 8, 8, ('@fate_water', u0, v0, u1, v1), ('@fate_water', u0, v1, u1, v0))
    return m


@model
def fate_current():
    """Two of them."""
    out = []
    for f in (0, 1):
        m = Sculpt(f'streams of light in the river, 1 block wide and 4 long, running to the front (.frames(2)). Lying. Pivot 8,0,8. {LIT}')
        m.flip = True
        m.sheet('light', (0, .1, 0), 16, 64, f'current_{f}', 'ud', both=False)
        out.append(m)
    return out


@model
def drifting_drops():
    def make(m, p):
        rnd = np.random.RandomState(9)
        for i in range(12):
            x, z, y, k = rnd.uniform(-52, 52), rnd.uniform(-52, 52), rnd.uniform(3, 20), rnd.uniform(.7, 1.6)
            bob = 1.4 * sin(p + i * 1.9)
            drop(m, f'd{i}', (x, y + bob, z), k, 4 if i % 4 == 0 else 2)
            m.thread(f't{i}', [(x, y + bob + 1.8 * k, z), (x + .8 * sin(p + i), y + bob + 4.5 * k, z + 3), (x + 1.2 * sin(p + i - .8), y + bob + 5.6 * k, z + 8)], .16, lambda t: 'light' if t < .5 else 'light_faint')
    return rounds(make, f'a dozen drops adrift over 7 x 7 blocks, their threads trailing behind them, bobbing. Pivot 8,0,8. {LIT}')


# ------------------------------------------------------------------ Eternal Life

def in_body(i, n):
    """Places along the outline of someone standing, 31 high, seen from every side."""
    q = i / n
    if q < .26:                                                     # the head
        k = (i + .5) / (n * .26)
        a = tau * k * 2.0
        return np.array([3.3 * sin(a) * sin(pi * k) ** .5, 23.6 + 7.4 * k, 3.0 * cos(a) * sin(pi * k) ** .5])
    side, j = 1 if i % 2 else -1, i // 2
    if q < .5:                                                      # the arms
        return np.array([side * (5.2 + .25 * (j % 3)), 21.6 - (j - n * .13) * 2.0, -.5 + .6 * (j % 2)])
    if q < .72:                                                     # the body
        k = (i - n * .5) / (n * .22)
        return np.array([2.7 * sin(tau * k * 2.6), 21.4 - 9 * k, 1.8 * cos(tau * k * 2.6)])
    return np.array([side * (1.7 + .5 * (j % 2)), 11.4 - (j - n * .36) * 1.75, .8 - 1.6 * (j % 2)])


@model
def body_of_drops():
    """0 far apart and low, 1 rising round the place, 2 someone standing there."""
    frames, hints, n = [], {}, 46
    for f in range(3):
        rnd = np.random.RandomState(3)
        m = Sculpt(f'46 drops: 0 scattered over 4 blocks of ground, 1 risen and turning in, 2 the shape of someone standing (.frames(3).smooth()). Pivot 8,0,8. {LIT}', hints)
        for i in range(n):
            a, r = tau * i * .382, rnd.uniform(13, 34)
            far, last = np.array([r * sin(a), rnd.uniform(.8, 2.5), r * cos(a)]), in_body(i, n)
            c = far if f == 0 else last if f == 2 else (np.array([10 * sin(a + 1.3), 0, 10 * cos(a + 1.3)]) + (0, last[1] * .7 + 2, 0))
            k = (.45, .6, .66)[f] * (.8 + .4 * rnd.rand())
            drop(m, f'd{i}', c, k)
        frames.append(m)
    return frames


def main(assets):
    return write(assets, __name__)


if __name__ == '__main__':
    print('\n'.join(main(sys.argv[1])))
