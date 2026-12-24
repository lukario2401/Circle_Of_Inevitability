"""The five Mythical Forms, worn on the body of whoever takes them (EverlastingFxForms). 16 units = 1 block, feet at 0, front at -Z; a
player's shoulders are at 22, the top of their head at 29. What sits on the head (hood, face) is a model of its own round the top of the
head (0, 0, 0), so that it looks where they look. Frames, all for .smooth():

    thinker, thinker_light          4: seven of rig.py: 0 stands, 1 has breathed in, 2 to 6 one round of its walk
    *_robe                          3, 2, 0: 0 1 2 its cloth sways (there and back), 3 4 5 the same blown back, as it flies
    envoy_wings                     0 laid back, 1 raised, 2 level, 3 down
    attendant_limbs                 0 to 6 one round of their writhing, 6 = 0
"""
import math

import numpy as np

import textures_higher  # noqa: F401
from emblems import GATES
from higher import model
from kit import Thing, art, ball, facing, lathe, lid, oval, place, unit
from models import _rig, tube

V = np.array
TAU = math.tau


def frames(says, n, build):
    out, hints = [], {}
    for f in range(n):
        m = Thing(says, hints)
        build(m, f)
        out.append(m)
    return out


def part(pic, u0, v0, u1, v1):
    return (pic, u0, v0, u1, v1)


# ------------------------------------------------------------------ 4: the Unfinished Thought

WALK = dict(stride=24, knee=32, bob=.5, sway=2.4, arms=7)
SAYS4 = 'the Unfinished Thought: a thinker of cracked marble, 36 units high, its left arm never finished, its crown broken open. Frames as in rig.py (.frames(7).smooth()).'


def torso_ring(y):
    """Half width, half depth and middle of the trunk at a height."""
    ys = (15, 17.5, 20, 23, 26, 27.6, 28.7, 30)
    return [float(np.interp(y, ys, v)) for v in ((5.0, 4.7, 4.5, 5.5, 6.7, 6.4, 4.3, 2.2), (3.2, 3.2, 3.0, 3.7, 3.9, 3.5, 2.8, 2.2), (.3, .2, .2, .1, .2, .4, .3, 0))]


def trunk(w):
    return place((0, w.up + .25 * w.breath, 0), z=w.lean, y=w.turn, x=-5, about=(0, 15, 0))         # bent a little: it thinks


def thinker_head(m, w):
    """Where its head hangs: bowed over the hand."""
    return m.turned(trunk(w) @ place((0, 28.9, -1.2), x=-19 - 3 * w.breath, y=8))


def limb(m, name, p, q, radii, look='@marble_skin', segs=9):
    tube(m, name, p, q, radii, look, segs)


@model
def thinker():
    rig = _rig()

    def build(m, f):
        w = rig.walk(f, **WALK)
        with m.turned(trunk(w)):
            rows = [(y, *torso_ring(y)) for y in (30, 28.7, 27.6, 25.6, 23.5, 21.4, 19.3, 17.2, 15)]
            rig.swept(m, 'trunk', [((0, y, cz), rx, rz) for y, rx, rz, cz in rows], '@marble_torso', 14, lap=1.05)
            for s in (-1, 1):
                ball(m, f'deltoid{s}', (s * 6.7, 26.4, .3), 2.7, '@marble_skin', 9, 4, tall=1.05)
            # the right arm: its fist under its chin
            limb(m, 'upper1', (7.0, 26.6, .2), (6.4, 20.2, -5.4), [2.1, 2.45, 2.0, 1.7])
            limb(m, 'fore1', (6.3, 19.8, -5.2), (1.8, 26.2, -6.6), [1.6, 2.0, 1.75, 1.35])
            ball(m, 'fist', (1.4, 27.1, -6.7), 1.75, '@marble_skin', 8, 4, tall=.9)
            for k in range(4):
                m.slab(f'finger{k}', (2.6 - k * .8, 28.1, -7.2), (2.4 - k * .75, 26.3, -8.4), .75, .8, (0, 0, -1), 'marble')
            # the left arm ends above its elbow; the rest is only thought of so far
            limb(m, 'upper-1', (-7.0, 26.6, .2), (-8.6, 21.6, -.8), [2.1, 2.45, 2.2])
            rnd = np.random.RandomState(4)
            for k in range(5):
                a = k * TAU / 5
                m.slab(f'stump{k}', (-8.5 + 1.2 * math.cos(a), 21.9, -.8 + 1.2 * math.sin(a)), (-8.7 + 1.3 * math.cos(a), 20.3 - rnd.rand() * 1.3, -.9 + 1.3 * math.sin(a)), 1.3, 1.0, (math.cos(a), 0, math.sin(a)), 'marble_rough')
            hover = (.0, .55, .2, .5, .1, .5, .2)[f]
            for k, (at, r) in enumerate((((-9.2, 17.6, -1.5), 2.0), ((-9.6, 14.4, -2.7), 1.8), ((-9.3, 11.3, -3.9), 1.9), ((-10.4, 8.4, -4.7), .85), ((-9.0, 7.9, -5.2), .9), ((-7.8, 8.7, -4.9), .8))):
                with m.turned(place(V(at) + (0, hover * (1 if k % 2 else -.6), 0), x=20 * k + 6 * hover, y=37 * k, z=14 * k - 8 * hover)):
                    ball(m, f'piece{k}', (0, 0, 0), r, 'marble_rough' if k % 2 else 'marble', 6, 3, .22, 20 + k, tall=1.0 if k < 3 else 1.5)
        # the cloth round its hips, cut in the same stone
        lift = [w.left, w.right]
        rows = []
        for i, (y, rx, rz) in enumerate(((17.2, 5.3, 3.8), (15.4, 5.9, 4.3), (12.6, 6.5, 4.9), (10.0, 7.0, 5.3), (7.9, 7.3, 5.5))):
            t = i / 4
            ring = []
            for c in range(16):
                a = TAU * c / 16
                x, z = -rx * math.sin(a), -rz * math.cos(a)
                pull = lift[0] * max(0, -x / rx) + lift[1] * max(0, x / rx) if w.moving else 0
                front = math.cos(a)
                z -= max(0, pull * front) * front * .13 * t * 1.2                          # the knee that goes ahead pushes it
                ring.append(V((x * (1 + .05 * math.sin(a * 5 + 1) * t), y + w.up - (.9 * math.sin(a + .6) * t), z * (1 + .05 * math.sin(a * 6) * t))))
            rows.append(ring)
        m.skin('cloth', rows, '@marble_drape', back='marble_dim', lap=1.05)
        with m.turned(place((0, w.up, 0))):
            m.thread('belt', [V((-5.6 * math.sin(a), 17.3 - .7 * math.sin(a), -4.1 * math.cos(a))) for a in np.linspace(0, TAU, 13)], 1.1, 'marble')
        for s, swing, knee in ((-1, w.left, w.left_knee), (1, w.right, w.right_knee)):
            rough = s > 0                                                                 # its right leg is still half in the block
            with m.turned(place((s * 3.0, 15.6 + w.up, .2), x=swing, z=s * 2)):
                limb(m, f'thigh{s}', (0, .8, 0), (0, -7.2, 0), [2.5, 3.0, 2.5, 2.1])
                with m.turned(place((0, -7.2, 0), x=knee)):
                    if rough:
                        limb(m, f'shin{s}', (0, .6, 0), (0, -7.0, 0), [2.1, 2.7, 2.9, 3.2], 'marble_rough', 5)
                    else:
                        limb(m, f'shin{s}', (0, .6, 0), (0, -7.0, 0), [2.0, 2.45, 1.9, 1.45])
                    with m.turned(place((0, -7.0, 0), x=-(swing + knee) * .7)):
                        if rough:
                            m.brick(f'foot{s}', (-2.9, -1.4, -4.6), (2.9, 1.0, 2.6), 'marble_rough')
                            m.brick(f'chip{s}', (-1.6, -1.5, -5.7), (2.1, -.2, -3.9), 'marble_rough')
                        else:
                            m.brick(f'foot{s}', (-1.5, -1.4, -3.8), (1.5, .4, 1.6), 'marble')
                            m.brick(f'toes{s}', (-1.55, -1.45, -4.9), (1.55, -.5, -3.6), 'marble')
        # its head, bowed; the crown has burst from within
        with thinker_head(m, w):
            limb(m, 'neck', (0, 1.4, .2), (0, -1.6, .6), [2.2, 2.3])
            rows = [(3.35, 7.6), (3.85, 5.9), (3.9, 4.0), (3.5, 2.1), (2.6, .6), (1.3, -.3)]
            grid = [[V((-r * .92 * math.sin(TAU * c / 14), y + (.9 * math.sin(c * 2.1) if i == 0 else 0), -r * math.cos(TAU * c / 14) - .5 - (.35 if i > 2 else 0))) for c in range(14)] for i, (r, y) in enumerate(rows)]
            m.skin('head', grid, '@marble_face', back='hot', lap=1.05)
            m.panel('nose', (0, 3.9, -4.6), (0, 1, .32), (0, .3, -1), 1.05, 2.5, 'marble', None, .9, 'marble')
            m.panel('chin', (0, .5, -3.9), (0, 1, 0), (0, -.1, -1), 2.2, 1.3, 'marble', None, 1.0, 'marble')
            for s in (-1, 1):
                m.panel(f'ear{s}', (s * 3.75, 4.1, -.3), (0, 1, 0), (s, 0, .2), 1.4, 2.0, 'marble', None, .6, 'marble')
                for k in range(4):                                                        # short locks, cut roughly
                    a = math.radians(62 + k * 34)
                    m.slab(f'lock{s}{k}', (s * 3.7 * math.sin(a), 7.0, -3.9 * math.cos(a) - .4), (s * 3.95 * math.sin(a), 4.4 - .5 * k, -4.1 * math.cos(a) - .4), 1.9, .8, (s * math.sin(a), 0, -math.cos(a)), 'marble_rough')
            for k, (a, y, r) in enumerate(((20, 9.4, 2.2), (95, 10.6, 1.8), (165, 9.8, 2.3), (235, 11.4, 1.6), (310, 10.4, 2.0))):      # what the crown was, over it
                q = math.radians(a)
                c = V((3.3 * math.sin(q), y + hover * (1 if k % 2 else -.7), -3.3 * math.cos(q) - .4))
                m.panel(f'shard{k}', c, (math.sin(q) * -.6, 1, math.cos(q) * .6), (math.sin(q), .8 + .3 * (k % 2), -math.cos(q)), r * 1.5, r * 1.15, 'marble', 'hot', .75, 'marble_rough')
    return frames(SAYS4, 7, build)


# cracks: places on the trunk (degrees round it, 0 = front, 90 = its right; height), joined by light
CRACKS = [[(-62, 28.0), (-44, 26.2), (-50, 24.6), (-24, 23.4), (-30, 21.8), (-8, 20.6), (-14, 18.4)], [(-24, 23.4), (4, 24.8), (14, 26.6)], [(-30, 21.8), (-58, 20.6), (-74, 18.8)],
          [(150, 28), (166, 25.6), (150, 23.6), (176, 21.6), (164, 19.0)], [(150, 23.6), (118, 22.4), (100, 23.6)], [(176, 21.6), (208, 20.4), (222, 22.6), (238, 21.0)]]


def on_trunk(deg, y, out=1.03):
    rx, rz, cz = torso_ring(y)
    a = math.radians(deg)
    return V((rx * out * math.sin(a), y, cz - rz * out * math.cos(a))), unit((math.sin(a) / rx, 0, -math.cos(a) / rz))


@model
def thinker_light():
    rig = _rig()

    def build(m, f):
        w = rig.walk(f, **WALK)
        glow = 1 + .2 * w.breath
        with m.turned(trunk(w)):
            for i, line in enumerate(CRACKS):
                for k in range(len(line) - 1):
                    (p, n), (q, o) = on_trunk(*line[k]), on_trunk(*line[k + 1])
                    wide = (.75, .55, .5, .7, .45, .5)[i] * (1 - .5 * k / len(line)) * glow
                    m.slab(f'crack{i}{k}', p, q, wide, .3, n + o, 'hot', ext=wide * .4)
            for k, (deg, y, long, lean) in enumerate(((-34, 23.6, 13, 9), (-60, 27.6, 10, 14), (2, 20.2, 11, 6), (152, 25.0, 13, 9), (196, 21.2, 11, 8))):       # what it was about to say climbs out of them
                p, n = on_trunk(deg, y)
                m.blade(f'word{k}', p, p + n * lean * (.55 + .1 * w.breath) + (0, long, 0), 4.2, n, '@script_flow', bend=-1.6, parts=3)
            pts = [(-8.7, 20.4, -.9), (-9.1, 17.6, -1.5), (-9.6, 14.4, -2.7), (-9.3, 11.3, -3.9), (-9.2, 8.6, -5.0)]
            m.thread('nerve', pts, lambda t: .7 - .3 * t, 'hot')                          # light holds the pieces of its arm
            m.panel('stump', (-8.7, 20.9, -.9), (0, 0, -1), (0, -1, 0), 2.6, 2.6, 'hot')
        with m.turned(place((3.0, 15.6 + w.up, .2), x=w.right, z=2)):
            for k, (p, q) in enumerate((((-1.4, -2, -2.8), (.6, -4.4, -2.9)), ((.6, -4.4, -2.9), (-.4, -6.2, -2.6)), ((2.6, -1.6, -1.4), (2.75, -5.0, -.9)))):
                m.slab(f'leg{k}', p, q, .45, .3, (0, 0, -1) if k < 2 else (1, 0, 0), 'hot', ext=.2)
        with thinker_head(m, w):
            lathe(m, 'mind', [(1.4, 9.2), (2.9, 8.2), (3.2, 6.6), (2.6, 5.6)], 'hot', 10, squash=1.0, cz=-.5)
            lid(m, 'mind_top', (0, 9.2, -.5), 1.5, 'light_voice', segs=10)
            for k, (p, q) in enumerate((((1.6, 7.4, -3.7), (1.0, 5.9, -4.25)), ((1.0, 5.9, -4.25), (2.3, 4.6, -3.9)), ((2.3, 4.6, -3.9), (2.0, 2.2, -3.8)), ((2.3, 4.6, -3.9), (3.5, 3.6, -2.6)))):
                m.slab(f'face{k}', p, q, .42, .28, (.3, 0, -1), 'hot', ext=.16)
            for k in range(6):                                                            # and out of its open crown, like a flame
                a = TAU * k / 6 + .4
                d = V((math.sin(a), 0, -math.cos(a)))
                long = (15, 11, 14, 10, 15.5, 11.5)[k] + 1.2 * w.breath
                m.blade(f'flame{k}', d * 1.5 + (0, 7.2, -.5), d * (3.4 + .7 * (k % 2)) + (0, 7.2 + long, .6), 4.6, d, '@script_flow', bend=.9, parts=3)
    return frames('the light in ' + SAYS4 + ' Unshaded, see-through.', 7, build)


# ------------------------------------------------------------------ cloth that hangs from shoulders

def sway(f):
    """(how far to the side, how far back, phase) of a hem in a robe's frame."""
    return ((-1.0, 0, 0), (0, .3, 1.2), (1.0, 0, 2.4), (-.8, 5.2, 0), (.1, 6.4, 1.6), (.8, 5.0, 3.2))[f]


def cloth(m, name, rows, look, segs, f, folds=8, deep=.07, back='black', much=1.6, skip=(), a0=0.0, a1=TAU, lap=1.05, uv=None, torn=0.0):
    """rows of (height, half width, half depth, middle z) from the top. Hangs free below the first, moved by sway(f)."""
    side, behind, phase = sway(f)
    y0, y1 = rows[0][0], rows[-1][0]
    closed = a1 - a0 > TAU - .01
    cols = segs if closed else segs + 1
    grid = []
    for y, rx, rz, cz in rows:
        t = max(0, (y0 - y) / (y0 - y1)) ** 1.5
        ring = []
        for c in range(cols):
            a = a0 + (a1 - a0) * c / segs
            k = 1 + deep * t * math.sin(folds * a + phase) + .03 * t * math.sin(3 * a - phase * 1.4)
            ring.append(V((-rx * k * math.sin(a) + side * much * t, y + .35 * t * math.sin(folds * a + phase + 1), cz - rz * k * math.cos(a) + behind * t + .5 * side * t * math.sin(a))))
        grid.append(ring)
    if uv:
        u0, v0, u1, v1 = uv
        n = len(rows) - 1
        look_ = lambda r, c: (look, u0 + (u1 - u0) * c / segs, v0 + (v1 - v0) * r / n, u0 + (u1 - u0) * (c + 1) / segs, v0 + (v1 - v0) * (r + 1) / n)
    else:
        look_ = look
    m.skin(name, grid, look_, closed=closed, back=back, lap=lap, skip=skip)
    return grid


def hood(m, look, inside, trim, k=1.0, peak=(0, 0, 0), open_=50.0, low=-8.6, drop=0.0):
    """Round a head whose top is at 0 (it is about 8 wide): open to the front, a point behind. Returns its rim."""
    a0, a1, segs = math.radians(open_), TAU - math.radians(open_), 11
    rows = [(4.6, .5, .6, 2.4), (3.9, 2.2, 2.4, 1.6), (2.3, 4.2, 4.3, .5), (-.4, 5.3, 5.2, -.2), (-3.4, 5.5, 5.3, -.2), (-6.0, 5.3, 5.0, .2), (low, 6.0, 5.4, .8)]
    grid = []
    for i, (y, rx, rz, cz) in enumerate(rows):
        t = 1 - i / (len(rows) - 1)
        ring = []
        for c in range(segs + 1):
            a = a0 + (a1 - a0) * c / segs
            p = V((-rx * k * math.sin(a), y * k, (cz - rz * math.cos(a)) * k)) + V(peak) * max(0, t - .55) * 2.2
            ring.append(p)
        grid.append(ring)
    m.skin('hood', grid, look, closed=False, back=inside, lap=1.07)
    lid(m, 'hood_top', V((0, rows[0][0] * k, rows[0][3] * k)) + V(peak) * .99, .8 * k, look if not look.startswith('@') else inside, segs=8)
    # the brow: its rim runs over from one side to the other
    rim = [grid[i][0] for i in range(len(rows) - 1, 1, -1)]
    right = [grid[i][-1] for i in range(2, len(rows))]
    top = [V((x * k, y * k, z * k)) for x, y, z in ((-2.2, 3.1, -3.1), (0, 3.5, -3.5), (2.2, 3.1, -3.1))]
    pts = rim + top + right
    fill = [grid[1][0], grid[2][0], top[0], top[1], top[2], grid[2][-1], grid[1][-1]]
    m.skin('brow', [[grid[1][-1], (grid[1][-1] + grid[1][0]) / 2 + (0, .3 * k, -.4 * k), grid[1][0]], [top[2], top[1], top[0]]], look, closed=False, back=inside, lap=1.1, flip=True)
    for s, g, t_ in ((1, 0, 0), (-1, -1, 2)):
        m.panel(f'temple{s}', (grid[1][g] + grid[2][g] + top[t_]) / 3, (0, 1, .2), (-s * .5, .6, -1), 2.6 * k, 2.4 * k, look, inside)
    del fill
    if trim:
        m.thread('rim', pts, .75 * k, trim)
    return grid, pts


def sleeve(m, name, shoulder, wrist, r0, r1, look, inside, f, uv, segs=9, droop=2.2, edge=None):
    """A wide sleeve from a shoulder to a wrist; its mouth hangs."""
    rig = _rig()
    side, behind, phase = sway(f)
    p, q = V(shoulder, float), V(wrist, float) + (0, 0, behind * .12)
    mid = (p + q) / 2 + (0, -.8, .4)
    spine = [(p, r0 * 1.05, r0 * .9), ((p + mid) / 2, r0, r0 * .95), (mid, (r0 + r1) / 2, (r0 + r1) / 2 * .95), ((q + mid) / 2, r1 * .86, r1 * .9), (q, r1, r1 * 1.05)]
    grid = rig.swept(m, name, spine, look, segs, back=inside, lap=1.07, dent=None, wave=lambda i, a: 1 + .06 * i / 4 * math.sin(4 * a + phase)) if uv is None else None
    if uv is not None:
        u0, v0, u1, v1 = uv
        pts = [s[0] for s in spine]
        grid = [rig.ring(c, pts[max(0, i - 1)] - pts[min(4, i + 1)], rx, rz, segs, dent=lambda s, i=i: 1 + .06 * i / 4 * math.sin(4 * TAU * s / segs + phase)) for i, (c, rx, rz) in enumerate(spine)]
        low = grid[-1]
        for c in range(segs):                                                             # what is below hangs lower
            low[c] = low[c] + V((0, -droop * max(0, -unit(low[c] - q)[1]), 0))
        m.skin(name, grid, lambda r, c: (look, u0 + (u1 - u0) * c / segs, v0 + (v1 - v0) * r / 4, u0 + (u1 - u0) * (c + 1) / segs, v0 + (v1 - v0) * (r + 1) / 4), back=inside, lap=1.07)
    if edge:
        m.thread(name + '_edge', grid[-1] + [grid[-1][0]], .5, edge)
    m.panel(name + '_dark', (spine[3][0] + spine[4][0]) / 2, (0, 1, 0), q - mid, r1 * 1.5, r1 * 1.5, 'black', 'black')
    return grid


# ------------------------------------------------------------------ 3: the Envoy

ROBE3 = [(23.2, 3.4, 3.0, .2), (21.6, 6.2, 3.9, .2), (18.8, 6.0, 4.3, .2), (15.4, 6.0, 4.7, .3), (11.6, 6.9, 5.7, .5), (7.4, 7.9, 6.8, .8), (3.4, 9.0, 8.0, 1.1), (.5, 10.0, 9.0, 1.4)]
SAYS3 = 'the Envoy: robes of sealed letters, wings of pages, a letter for a face, a small door for a halo. '
ROBE_FRAMES = 'Frames: 0 1 2 its cloth sways, 3 4 5 the same blown back. .frames(6).smooth()'


def on_cloth(rows, y, a, f, much=1.6):
    """A place on such a robe, and the way it looks, in frame f."""
    side, behind, phase = sway(f)
    ys = [r[0] for r in rows][::-1]
    rx, rz, cz = (float(np.interp(y, ys, [r[k] for r in rows][::-1])) for k in (1, 2, 3))
    t = max(0, (rows[0][0] - y) / (rows[0][0] - rows[-1][0])) ** 1.5
    low = max(rows[-1][0], y - 1)
    slope = float(np.interp(low, ys, [r[1] for r in rows][::-1])) - rx
    p = V((-rx * math.sin(a) + side * much * t, y, cz - rz * math.cos(a) + behind * t + .5 * side * t * math.sin(a)))
    return p, unit((-math.sin(a) / rx, .1 + slope * .06, -math.cos(a) / rz))


@model
def envoy_robe():
    rnd = np.random.RandomState(11)
    luck = rnd.rand(400)

    def build(m, f):
        cloth(m, 'robe', ROBE3, '@robe_paper', 16, f, folds=7, deep=.06)
        side, behind, phase = sway(f)
        n = 0
        for row, (y, count) in enumerate(((20.4, 9), (17.6, 9), (14.7, 10), (11.7, 11), (8.6, 12), (5.4, 13))):                # shingles of letters, the lowest row first under the next
            for c in range(count):
                a = TAU * (c + .5 * (row % 2) + .12 * (luck[n] - .5)) / count
                p, out = on_cloth(ROBE3, y, a, f)
                flap = (.16 + .1 * math.sin(phase * 1.3 + n * 1.9)) * (1 + row * .22) + (.45 if behind and math.cos(a) < .3 else 0) * row / 5
                normal = unit(out + (0, .35 + flap, 0)) if False else unit(out + (0, -.1 - flap, 0))
                twist = (luck[n + 100] - .5) * .5
                right = unit(np.cross((0, 1, 0), out))
                kind = luck[n + 200]
                pic = '@letter_red' if kind < .34 else '@letter_violet' if kind < .6 else '@letter_front'
                back = '@letter_front' if pic != '@letter_front' else '@letter_red'
                w = 5.5 + .5 * luck[n + 50]
                m.panel(f'l{row}_{c}', p + out * (.65 + flap * .9) + (0, -.4, 0), V((0, 1, 0)) + right * twist, normal, w, w * .67, pic, back, .22, 'paper_edge')
                n += 1
        # a stole of its office, its ends over the breast
        for s in (-1, 1):
            pts = [V((s * 2.9, 23.8, 1.2)), V((s * 3.3, 23.3, -2.6))]
            for y in (21.2, 18.4, 15.4, 12.4, 9.4):
                p, out = on_cloth(ROBE3, y, -s * .36, f)
                pts.append(p + out * 1.55)
            for i in range(len(pts) - 1):
                p, q = pts[i], pts[i + 1]
                m.panel(f'stole{s}_{i}', (p + q) / 2, p - q, (s * .1, .15, -1) if i else (0, 1, -.4), 2.9, float(np.linalg.norm(p - q)) * 1.05, ('@stole', 0, i / 6, 1, (i + 1) / 6), 'indigo', .25, 'gold')
        # its right hand holds out a letter; its left lies on its breast
        mouth_ = sleeve(m, 'sleeve1', (5.6, 21.4, .2), (7.4, 14.6, -7.6), 2.2, 3.3, '@robe_paper', 'night', f, (0, .1, .5, 1.0), edge='gold')
        sleeve(m, 'sleeve-1', (-5.6, 21.4, .2), (-3.4, 15.4, -7.0), 2.2, 3.2, '@robe_paper', 'night', f, (.5, .1, 1, 1.0), edge='gold')
        del mouth_
        bob = .25 * side
        for s, at, to in ((1, (7.3, 15.0, -7.8), (6.9, 16.2, -10.6)), (-1, (-3.2, 15.6, -7.4), (-.6, 16.4, -8.2))):       # hands folded out of paper
            at, to = V(at, float), V(to, float) + (0, bob if s > 0 else 0, 0)
            m.slab(f'wrist{s}', at + (to - at) * -.3, at + (to - at) * .5, 1.5, 1.1, (0, 1, -.3), 'paper')
            for k in range(3):
                off = V(((k - 1) * .75, .1 * abs(k - 1), 0)) if s > 0 else V((0, (k - 1) * .75, 0))
                m.slab(f'finger{s}{k}', at + (to - at) * .45 + off * .8, to + off * 1.15 + (to - at) * .22, .62, .5, (0, 1, 0) if s > 0 else (0, 0, -1), 'paper', 'paper_edge')
        m.panel('sent', V((6.8, 18.6 + bob, -11.0)), (0, 1, .12), (0, .1, -1), 7.8, 5.2, '@letter_red', '@letter_front', .35, 'paper_edge')
    return frames(SAYS3 + ROBE_FRAMES, 6, build)


@model
def envoy_head():
    m = Thing('the hood and face of ' + SAYS3 + 'Round the top of the head (8,0,8).')
    hood(m, 'indigo', 'black', 'gold', .92, peak=(0, .6, .8), open_=48, low=-8.0)
    m.panel('face', (0, -3.7, -3.9), (0, 1, .06), (0, 0, -1), 6.6, 9.2, '@letter_face', None, .4, 'paper_edge')
    m.panel('dark', (0, -3.4, -1.6), (0, 1, 0), (0, 0, -1), 9.0, 9.6, 'black', 'black')
    for s in (-1, 1):                                                                     # two more behind it, one on each side: it has many things to say
        m.panel(f'under{s}', (s * 1.5, -3.9, -3.3), (s * .16, 1, .05), (s * .1, 0, -1), 6.2, 8.6, '@letter_front', None, .3, 'paper_edge')
    lathe(m, 'collar', [(4.7, -7.0), (6.6, -8.4), (7.6, -10.2)], 'indigo', 12, back='black', cz=.6, squash=.86)
    m.thread('collar_rim', [V((7.65 * math.sin(a), -10.2, .6 - 6.6 * math.cos(a))) for a in np.linspace(0, TAU, 13)], .55, 'gold')
    return m


@model
def envoy_halo():
    m = Thing('the halo of ' + SAYS3 + 'A small door behind the head, light from it. 1.6 blocks wide. Pivot 8,8,8 = its middle; its front to the front.')
    m.stand('rays', '@halo_rays', (0, 8, .5), 36, 36)
    return m


@model
def envoy_door():
    def build(m, f):
        ajar = (22, 74)[f]
        w, h, y0 = 4.0, 8.2, 1.4
        pts = [(-w, y0, 0), (-w, y0 + h, 0)] + [(-w * math.cos(a), y0 + h + w * math.sin(a), 0) for a in np.linspace(0, math.pi, 7)][1:-1] + [(w, y0 + h, 0), (w, y0, 0)]
        m.arch('frame', pts, 1.1, 1.8, 'pale', edge='gold')
        m.brick('sill', (-w - .9, y0 - .8, -1.2), (w + .9, y0, 1.2), 'gold')
        for i, (y, k) in enumerate(((y0 + 2, 1), (y0 + 6, 1), (y0 + 9.2, .86), (y0 + h + 3, .5))):
            m.panel(f'light{i}', (0, y, .3), (0, 1, 0), (0, 0, -1), 2 * w * k, 4.1 if i < 2 else 2.6 if i < 3 else 1.6, 'light_voice', 'light_voice')
        for s in (-1, 1):                                                                 # two leaves, open to the back and to the front alike
            with m.turned(place((s * (w - .2), 0, 0), y=s * ajar)):
                m.panel(f'leaf{s}', (-s * w / 2, y0 + h / 2 + .4, 0), (0, 1, 0), (0, 0, -1), w - .1, h + .8, ('@door_night', 0 if s > 0 else .5, 0, .5 if s > 0 else 1, 1), ('@door_night', .5, 0, 0, 1) if s > 0 else ('@door_night', 1, 0, .5, 1), .5, 'gold')
        for i in range(12):                                                               # a crown of small letters round it
            a = TAU * i / 12
            c = V((math.sin(a) * 11.4, 8 + math.cos(a) * 11.4, 0))
            m.panel(f'post{i}', c, c - (0, 8, 0), (0, 0, -1), 2.7, 1.8, '@letter_red' if i % 3 == 0 else '@letter_violet' if i % 3 == 1 else '@letter_front', '@letter_front', .25, 'paper_edge')
    return frames('the small door in that halo, a ring of letters round it. 0 ajar, 1 open. .frames(2).smooth(). Pivot 8,8,8.', 2, build)


@model
def envoy_wings():
    def build(m, f):
        for s in (-1, 1):
            root = V((s * 2.4, 21.2, 4.6))
            for k in range(8):
                t = k / 7
                # degrees up from the horizon, how far it reaches back, its length
                up = (-46 - 38 * t, 78 - 74 * t, 40 - 84 * t, -2 - 70 * t)[f]
                back = (.34 + .1 * t, .34, .3, .22)[f]
                long = (18.5 - 3.5 * t, 25 - 8 * t, 26 - 9 * t, 24 - 8 * t)[f]
                q = math.radians(up)
                d = unit((s * math.cos(q), math.sin(q), back))
                p = root + V((s * t * (1 if f else -1.2), -2.6 * t + (2.6 if f == 0 else 0), .16 * k))
                n = V((0, .12, -1.0)) if f else V((-s * .35, .3, -1.0))
                m.blade(f'far{s}{k}', p + d * 3.2, p + d * (3.2 + long), 5.2, n, '@page_feather', bend=(-1.4 if f in (1, 3) else -.5), parts=3)
                if k < 6:
                    m.blade(f'near{s}{k}', p + (0, .3, -.55) + d * 1.2, p + (0, .3, -.55) + d * (1.2 + long * .52), 4.6, n, '@page_feather', bend=-.5, parts=2)
                if k < 5:
                    m.panel(f'seal{s}{k}', p + (0, .2, -.85) + d * 3.4, d, n, 3.4, 5.0, ('@letter_red', 1, 0, 0, 1) if k % 2 else '@letter_violet', '@letter_front', .25, 'paper_edge')
            tip = root + unit(V((s * (.55, .8, 1.4, 1.2)[f], (-1.0, 1.5, .8, .1)[f], .35))) * 7.5
            m.slab(f'arm{s}', tip, root, 1.6, 1.4, (0, 0, -1), 'indigo', 'gold')
    return frames('the wings of ' + SAYS3 + 'Eight written pages on each side. 0 laid back, 1 raised, 2 level, 3 down. .frames(4).smooth()', 4, build)


# ------------------------------------------------------------------ 2: the Attendant

ROBE2 = [(24.0, 3.4, 3.2, .3), (22.4, 6.6, 4.4, .3), (19.4, 6.6, 4.8, .3), (16.0, 6.4, 5.2, .4), (12.4, 7.4, 6.4, .7), (8.8, 8.8, 7.8, 1.2), (5.2, 10.0, 9.2, 1.8), (1.2, 11.0, 10.4, 2.4)]
SAYS2 = 'the Attendant: a black robe with nobody in it, writhing tentacles beneath. It hangs half a block over the ground. '


@model
def attendant_robe():
    def build(m, f):
        cloth(m, 'robe', ROBE2, '@robe_night', 18, f, folds=9, deep=.09, much=2.0)
        lathe(m, 'shoulders', [(2.6, 26.2), (4.6, 25.4), (6.9, 23.8), (7.6, 21.8), (7.9, 19.8)], 'velvet', 14, back='black', cz=.3, squash=.72)
        m.thread('shoulder_rim', [V((7.95 * math.sin(a), 19.8, .3 - 5.75 * math.cos(a))) for a in np.linspace(0, TAU, 15)], .4, 'violet')
        for s in (-1, 1):
            pts = [V((s * 2.5, 25.8, 1.6)), V((s * 3.0, 25.3, -2.6))]
            for y in (22.8, 19.4, 16.0, 12.6, 9.2, 5.8):
                p, out = on_cloth(ROBE2, y, -s * .34, f, 2.0)
                pts.append(p + out * (2.5 if y > 19 else 1.6))
            for i in range(len(pts) - 1):
                p, q = pts[i], pts[i + 1]
                m.panel(f'stole{s}_{i}', (p + q) / 2, p - q, (s * .1, .15, -1) if i else (0, 1, -.4), 3.0, float(np.linalg.norm(p - q)) * 1.05, ('@stole', 0, i / 7, 1, (i + 1) / 7), 'black', .25, 'gold')
            side, behind, phase = sway(f)
            sleeve(m, f'sleeve{s}', (s * 6.4, 21.8, .3), (s * 9.6, 12.6, -5.6), 2.5, 4.2, '@robe_night', 'black', f, (0 if s > 0 else .5, .2, .5 if s > 0 else 1, .9), droop=3.4, edge='violet')
    return frames(SAYS2 + ROBE_FRAMES, 6, build)


@model
def attendant_hood():
    m = Thing('the hood of ' + SAYS2 + 'Nothing is in it. Round the top of the head (8,0,8).')
    grid, pts = hood(m, 'velvet', 'black', 'violet', 1.02, peak=(0, 1.6, 2.6), open_=46, low=-8.4)
    m.panel('nobody', (0, -3.4, -1.2), (0, 1, 0), (0, 0, -1), 10.4, 11.4, 'black', 'black')
    m.panel('nobody2', (0, -2.9, -2.9), (0, 1, 0), (0, 0, -1), 8.2, 9.4, 'black')
    return m


def tentacle(m, name, pts, r0, look='@tentacle_skin', segs=6, r1=.35, belly=None):
    """Along the points, thinner to its end; its suckers look down (or along 'belly')."""
    rig = _rig()
    n = len(pts)
    grid = []
    for i, p in enumerate(pts):
        t = i / (n - 1)
        r = r0 + (r1 - r0) * t ** .8
        along = pts[max(0, i - 1)] - pts[min(n - 1, i + 1)]
        across = unit(np.cross(along, belly if belly is not None else (0, 1, 0)))
        if not np.any(across):
            across = V((1, 0, 0))
        grid.append(rig.ring(p, along, r, r, segs, across=across))
    m.skin(name, grid, look, lap=1.1)
    tip = pts[-1] + unit(pts[-1] - pts[-2]) * r1 * 2
    m.slab(name + '_tip', tip, pts[-1], r1 * 1.5, r1 * 1.5, (0, 0, -1), 'slime')


def arm_points(root, a, long, f, n, k, up=0.0, curl=1.0, rest=0.0):
    """A tentacle that comes down from under the robe, along the ground and up again at its tip; waves run through it."""
    ph = TAU * f / n + k * 2.1
    pts, p, step = [V(root, float)], V(root, float), long / 9
    for i in range(1, 10):
        t = i / 9
        down = -78 + 92 * min(1, t * 1.7) ** 1.2 + 74 * max(0, t - .62) / .38 * curl + 13 * math.sin(ph - t * 5.2) * (.3 + t) + up * t
        turn_ = a + math.radians(26) * math.sin(ph * 1.0 - t * 4.4 + 1) * (.25 + t) + math.radians(50) * curl * max(0, t - .5) * (1 if k % 2 else -1)
        q = math.radians(down)
        p = p + V((math.cos(q) * math.sin(turn_), math.sin(q), -math.cos(q) * math.cos(turn_))) * step
        if p[1] < rest + .7 * (1 - t):
            p = V((p[0], rest + .7 * (1 - t), p[2]))
        pts.append(p)
    return pts


@model
def attendant_limbs():
    rnd = np.random.RandomState(5).rand(40)

    def build(m, f):
        for k in range(9):
            a = TAU * (k + .3 * rnd[k]) / 9 + .2
            r = 5.6 if k % 2 else 4.2
            long = 21 + 8 * rnd[k + 10]
            root = V((r * math.sin(a), 6.0, 1.6 - r * math.cos(a)))
            tentacle(m, f't{k}', arm_points(root, a, long, f, 6, k, rest=-7.4 + 1.2 * rnd[k + 20], curl=.6 + .8 * rnd[k + 30]), 2.5 - .5 * (k % 2), segs=6)
        for s in (-1, 1):                                                                 # out of each sleeve two thin ones
            for j in range(2):
                ph = TAU * f / 6 + j * 2.6 + s
                p, pts = V((s * 9.2, 13.4, -5.0)), []
                pts.append(p)
                for i in range(1, 8):
                    t = i / 7
                    q = math.radians(-52 + 70 * t + 24 * math.sin(ph - t * 4) * t + 40 * j * t)
                    b = s * (.22 + .5 * j * t) + .5 * math.sin(ph - t * 3 + 1) * t
                    p = p + V((math.sin(b) * math.cos(q), math.sin(q), -math.cos(b) * math.cos(q))) * (1.95 - .25 * j)
                    pts.append(p)
                tentacle(m, f'h{s}{j}', pts, 1.15 - .25 * j, segs=5, r1=.25)
    return frames('the tentacles of ' + SAYS2 + '0 to 6 one round of their writhing, 6 = 0. .frames(7).smooth()', 7, lambda m, f: build(m, f % 6))


@model
def tentacle_reach():
    """Grows out of the ground, winds round who stands there."""
    def build(m, f):
        t0 = (.12, .45, .8, 1)[f]
        pts = []
        for i in range(17):
            t = i / 16 * t0
            a = TAU * 1.9 * t + 2.4
            r = 10.4 - 1.2 * t + 8 * max(0, .16 - t) * 4
            pts.append(V((r * math.sin(a), -2 + 27 * t ** .92, -r * .8 * math.cos(a))))
        tentacle(m, 'arm', pts, 2.5, segs=7, r1=.5)
    return frames('a tentacle that comes out of the ground and winds round a player, 1.7 high. 0 its tip, 3 all of it. .frames(4).smooth()', 4, build)


# ------------------------------------------------------------------ 0: Everlasting

ROBE0 = [(24.6, 4.0, 3.6, .4), (22.6, 8.0, 5.4, .4), (19.4, 8.6, 6.2, .5), (15.6, 9.2, 7.2, .8), (11.6, 10.4, 8.6, 1.4), (7.4, 12.0, 10.4, 2.2), (3.2, 13.8, 12.4, 3.2), (-.6, 15.4, 14.2, 4.4)]
SAYS0 = 'Everlasting: a towering empty robe over a starry void, the Formless Door for a face. At scale 1 for a body as large as a player; Java draws it as large as its wearer is. '
OPEN0 = .5                                                             # half the angle its front stands open (radians) at the hem


@model
def ever_robe():
    def build(m, f):
        side, behind, phase = sway(f)
        n, segs = len(ROBE0) - 1, 20
        # the cloth, open before the breast and wider to the ground
        grid = []
        for r, (y, rx, rz, cz) in enumerate(ROBE0):
            t = max(0, (ROBE0[0][0] - y) / (ROBE0[0][0] - ROBE0[-1][0])) ** 1.5
            gap = .16 + (OPEN0 - .16) * (r / n) ** .8
            ring = []
            for c in range(segs + 1):
                a = gap + (TAU - 2 * gap) * c / segs
                k = 1 + .08 * t * math.sin(9 * a + phase) + .03 * t * math.sin(3 * a - phase)
                ring.append(V((-rx * k * math.sin(a) + side * 1.8 * t, y + .4 * t * math.sin(7 * a + phase), cz - rz * k * math.cos(a) + behind * 1.3 * t + .5 * side * t * math.sin(a))))
            grid.append(ring)
        m.skin('robe', grid, lambda r, c: ('@robe_ever', c / segs, r / n, (c + 1) / segs, (r + 1) / n), closed=False, back='night', lap=1.05)
        for e, c in ((1, 0), (-1, -1)):                                                   # its edges, gold
            m.thread(f'edge{e}', [grid[r][c] + (0, 0, -.2) for r in range(n + 1)], .95, 'gold')
        hem = grid[-1]
        m.thread('hem', hem, .8, 'gold')
        # over its shoulders
        lathe(m, 'mantle', [(3.0, 25.4), (5.6, 24.7), (8.8, 23.2), (10.2, 20.8), (10.8, 17.6)], '@mantle_ever', 16, back='night', cz=.4, squash=.74)
        ball(m, 'clasp', (0, 21.2, -7.4), 1.2, 'gold', 8, 4)
        m.panel('clasp_eye', (0, 21.2, -8.65), (0, 1, 0), (0, 0, -1), 1.5, 1.5, 'light_lilac')
        for s in (-1, 1):
            sleeve(m, f'sleeve{s}', (s * 8.0, 22.2, .4), (s * 16.4, 15.6 + .6 * side * s, -6.6), 3.2, 5.6, '@robe_ever', 'night', f, (0 if s > 0 else .5, .1, .5 if s > 0 else 1, 1), droop=4.4, edge='gold')
    return frames(SAYS0 + ROBE_FRAMES, 6, build)


@model
def ever_void():
    def build(m, f):
        side, behind, phase = sway(f)
        rows = []
        for y, rx, rz, cz in ROBE0[1:]:
            t = max(0, (ROBE0[0][0] - y) / (ROBE0[0][0] - ROBE0[-1][0])) ** 1.5
            rows.append([V((-rx * .84 * math.sin(a) + side * 1.8 * t, y, cz - rz * .82 * math.cos(a) + behind * 1.3 * t)) for a in np.linspace(-1.15, 1.15, 7)])
        n = len(rows) - 1
        m.skin('void', rows, lambda r, c: ('@void_stars', c / 6, r / n, (c + 1) / 6, (r + 1) / n), closed=False, lap=1.06, flip=False)
        for s in (-1, 1):                                                                 # the same looks out of its sleeves
            p = V((s * 15.6, 15.9 + .6 * side * s, -5.8))
            m.panel(f'hand{s}', p, (0, 1, -.3), V((s * 8.4, -6.0, -7.0)), 9.0, 9.4, ('@void_stars', 0, 0, .6, .6), ('@void_stars', 0, 0, .6, .6))
            for i in range(5):                                                            # and pours from them
                q = p + (s * (1.2 + .5 * i), -3.2 - i * 2.3 + .5 * math.sin(phase + i), -2.2 - .5 * i)
                m.panel(f'pour{s}{i}', q, (.2 * s, 1, .2), (0, 0, -1), .9 - .1 * i, .9 - .1 * i, 'light_voice' if i % 2 else 'light_lilac', 'light_voice')
        for i in range(9):                                                                # stars large enough to see from afar
            y = 21 - i * 2.35
            a = .55 * math.sin(i * 2.7 + 1)
            t = max(0, (ROBE0[0][0] - y) / (ROBE0[0][0] - ROBE0[-1][0])) ** 1.5
            ys = [r[0] for r in ROBE0][::-1]
            rx, rz, cz = (float(np.interp(y, ys, [r[k] for r in ROBE0][::-1])) for k in (1, 2, 3))
            q = V((-rx * .84 * math.sin(a) + side * 1.8 * t, y, cz - rz * .86 * math.cos(a) + behind * 1.3 * t))
            for j, (w, h) in enumerate(((.35, 1.9), (1.9, .35))):
                m.panel(f'star{i}{j}', q + (0, 0, -.1 * j), (0, 1, 0), (-math.sin(a), 0, -math.cos(a)), w * (1 if i % 3 else 1.5), h * (1 if i % 3 else 1.5), 'light_voice')
    return frames('the starry void in ' + SAYS0 + ROBE_FRAMES + ' Unshaded.', 6, build)


@model
def ever_hood():
    m = Thing('the hood of ' + SAYS0 + 'Round the top of the head (8,0,8).')
    grid, pts = hood(m, 'velvet', 'night', 'gold', 1.5, peak=(0, 2.4, 3.4), open_=58, low=-5.8)
    # the door in it: only a frame, and nothing
    w, h, y0, z = 3.6, 5.6, -6.6, -6.4
    pts = [(-w, y0, z), (-w, y0 + h, z)] + [(-w * math.cos(a), y0 + h + w * math.sin(a), z) for a in np.linspace(0, math.pi, 8)][1:-1] + [(w, y0 + h, z), (w, y0, z)]
    m.arch('frame', pts, 1.25, 2.0, 'pale')
    m.brick('sill', (-w - .9, y0 - .8, z - 1.4), (w + .9, y0, z + 1.2), 'pale')
    for i in range(9):
        a = math.pi * i / 8
        d = V((-math.cos(a), math.sin(a), 0))
        c = V((0, y0 + h, z - .2))
        m.slab(f'ray{i}', c + d * 4.9, c + d * (5.9 + (i % 2) * .8), .6, .5, (0, 0, -1), 'pale')
    return m


@model
def ever_face():
    m = Thing('what is in that door: the night, and a light far away in it. Unshaded. Round the top of the head (8,0,8).')
    w, h, y0, z = 3.6, 5.6, -6.6, -5.8
    for i, (y, k, high) in enumerate(((y0 + 1.6, 1, 3.2), (y0 + 4.7, 1, 3.2), (y0 + 7.2, .9, 2.0), (y0 + 8.4, .6, 1.2))):
        m.panel(f'night{i}', (0, y, z), (0, 1, 0), (0, 0, -1), 2 * w * k, high, ('@void_stars', .1, i * .25, .9, i * .25 + .25))
    m.panel('far', (0, y0 + 4.8, z - .3), (0, 1, 0), (0, 0, -1), 6.2, 6.2, '@far_light')
    return m


@model
def ever_gates():
    """The seven gates on a ring round it."""
    m = Thing('the seven gates in small on a ring 3.4 blocks wide, looking outward, each half open. .spin(...) turns them. Pivot 8,0,8 = the middle of the ring at their feet.')
    names = list(GATES)[:7]
    for n, g in enumerate(names):
        look = {'mixed': 'red'}.get(g, g)
        dark = {'mixed': 'red_dark', 'tin': 'tin_deep', 'iron': 'iron_deep', 'silver': 'silver_deep', 'gold': 'gold_deep', 'lead': 'lead_dark', 'bronze': 'bronze_dark'}[g]
        with m.turned(place(y=-n * 360 / 7) @ place((0, 0, -27))):
            w, h = 2.7, 7.0
            for s in (-1, 1):
                m.brick(f'{g}post{s}', (s * w, 0, -.9), (s * (w + 1.2), h + .4, .9), look)
                m.brick(f'{g}foot{s}', (s * (w - .2), -.7, -1.2), (s * (w + 1.5), .5, 1.2), dark)
                with m.turned(place((s * w, 0, -.7), y=s * 58)):
                    m.panel(f'{g}leaf{s}', (-s * w / 2, h / 2, 0), (0, 1, 0), (0, 0, -1), w - .05, h, ('@door_' + g, 0 if s > 0 else .5, 0, .5 if s > 0 else 1, 1), dark, .35, look)
            m.panel(f'{g}sky', (0, h / 2, .5), (0, 1, 0), (0, 0, -1), 2 * w, h, '@sky_' + g, ('@sky_' + g, 1, 0, 0, 1))
            m.brick(f'{g}lintel', (-w - 1.6, h, -1.2), (w + 1.6, h + 1.7, 1.2), look, {'north': '@lintel_' + g, 'south': '@lintel_' + g})
            pts = [(-w - .6, h + 1.7, 0), (-w * .5, h + 3.1, 0), (0, h + 3.7, 0), (w * .5, h + 3.1, 0), (w + .6, h + 1.7, 0)]
            m.arch(f'{g}arch', pts, .8, 1.4, dark)
            m.panel(f'{g}sign', (0, h + 5.8, 0), (0, 1, 0), (0, 0, -1), 4.4, 4.4, '@emblem_' + g, ('@emblem_' + g, 1, 0, 0, 1))
        a = TAU * (n + .5) / 7
        m.panel(f'band{n}', (27 * math.sin(a), 4.4, -27 * math.cos(a)), (0, 1, 0), (math.sin(a), 0, -math.cos(a)), 15.5, 2.2, '@band_script', '@band_script')
    return m


# ------------------------------------------------------------------ what comes and goes with them

@model
def void_pool():
    m = Thing('the starry void spilled over the ground, 2 blocks wide.')
    m.flat('pool', '@void_pool', 32, .3)
    return m


@model
def letter_one():
    m = Thing('one sealed letter, half a block wide. Pivot 8,8,8.')
    m.panel('letter', (0, 8, 0), (0, 1, 0), (0, 0, -1), 8.4, 5.6, '@letter_red', '@letter_front', .35, 'paper_edge')
    return m


@model
def marble_chunk():
    m = Thing('a broken piece of marble, half a block. Pivot 8,8,8.')
    ball(m, 'chunk', (0, 8, 0), 4, 'marble', 7, 4, .3, 3)
    m.panel('hot', (1.2, 8.4, -3.4), (.3, 1, 0), (.2, 0, -1), 1.0, 4.6, 'hot')
    return m


@model
def tentacle_long():
    def build(m, f):
        pts = []
        for i in range(13):
            t = i / 12
            a = TAU * (f / 4) - t * 7
            pts.append(V((math.sin(a) * 3.4 * math.sin(math.pi * t), 48 * t, math.cos(a) * 2.2 * math.sin(math.pi * t))))
        tentacle(m, 'arm', pts, 2.6, segs=7, r1=.45, belly=V((1, 0, .2)))
    return frames('a tentacle stretched out, 3 blocks long, its tip up: for modelAlong. 0 to 4 one wave through it, 4 = 0. .frames(5).smooth()', 5, build)
