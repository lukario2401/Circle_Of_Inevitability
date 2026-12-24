"""Key 6: what the philosophical world of The Question and the doctrines are made of (EverlastingFxHigher.question to nihilismOn). Everything
stands round 0, its front at -Z; what is worn on a body fits a player (1.8 blocks) and Java stretches it for others. Frames are for
.smooth() unless the credit says otherwise; it also says what each frame is.
"""
import math

import numpy as np

import textures  # noqa: F401
import textures_higher  # noqa: F401
from creatures import frames
from higher import model
from kit import Thing, ball, lathe, lid, place, unit

V = np.array
TAU = math.tau


def grown(t, start, takes):
    """How much of something is there at t (0 to 1), when it begins at 'start' and takes so long."""
    return max(.02, min(1.0, (t - start) / takes))


# ------------------------------------------------------------------ The Question

@model
def pool_dim():
    m = Thing('a pool of dim light on the floor, 2 blocks wide.')
    m.flat('pool', '@pool_dim', 32, .3)
    return m


STEPS, HALF, WIDE, RISE = 4, 13.0, 6.0, 1.5                              # treads on a side, middle of the way, how broad it is, how high a step


def _corner(i):
    """The four corners of the way, one after another."""
    return V((HALF, 0, -HALF)) * V(((1, 1, 1), (-1, 1, 1), (-1, 1, -1), (1, 1, -1))[i % 4])


@model
def stair_endless():
    """Penrose's stair, built: every tread sinks as much as every riser rises, so it goes up all the way round and ends where it began."""
    def build(m, f):
        free = 2 * HALF - WIDE
        for i in range(4):
            a, b = _corner(i), _corner(i + 1)
            d = unit(b - a)
            m.panel(f'landing{i}', a, (0, 0, 1), (0, 1, 0), WIDE, WIDE, 'marble', 'marble_dim', 2.4, 'marble_dim')
            ball(m, f'under{i}', a - V((0, 3.0, 0)), 1.5, 'marble_rough', 6, 3)
            for s in range(STEPS):
                p = a + d * (WIDE / 2 + free * s / STEPS) + V((0, RISE / 2, 0))
                q = a + d * (WIDE / 2 + free * (s + 1) / STEPS) - V((0, RISE / 2, 0))
                m.slab(f'tread{i}{s}', p, q, WIDE - .3 * (s % 2), 2.6, (0, 1, 0), 'marble', 'marble_dim', ext=.02)
                m.slab(f'nose{i}{s}', p + V((0, .16, 0)) - d * .1, p + V((0, .06, 0)) + d * .7, WIDE, .5, (0, 1, 0), 'gold')
            out = unit((a + b) / 2)                                    # a low wall on the outside, so that one sees where it leads
            for s in range(3):
                at = a + d * (WIDE / 2 + free * (s + .5) / 3) + out * (WIDE / 2 - .4)
                m.brick(f'post{i}{s}', at + V((-.4, 0, -.4)), at + V((.4, 3.0, .4)), 'marble_dim')
        for i in range(4):                                             # four who climb it, each where the next one was before
            a, b = _corner(i), _corner(i + 1)
            t = f / (STEPS + 1)
            at, d = a + (b - a) * t, unit(b - a)
            yaw = math.degrees(math.atan2(-d[0], -d[2])) - (45 if f == 0 else -45 if f == STEPS + 1 else 0)
            with m.turned(place(tuple(at + V((0, .9, 0))), y=yaw, x=-6)):
                m.brick(f'cloak{i}', (-1.0, 0, -.8), (1.0, 2.9, .9), 'indigo')
                m.brick(f'hem{i}', (-1.3, 0, -1.0), (1.3, .9, 1.3), 'violet')
                m.brick(f'head{i}', (-.75, 2.9, -.75), (.75, 4.3, .75), 'pale')
                m.brick(f'lamp{i}', (-1.7, 1.7, -1.7), (-.9, 2.5, -.9), 'light_voice')
    return frames("Penrose's stair, 32 units wide, 7 high, and four small ones who climb it for ever. 0 to 5 they go on by one side, 5 looks like 0. .frames(6).smooth(). Pivot 8,0,8", STEPS + 2, build)


@model
def question_stone():
    m = Thing('a question mark hewn from marble, 38 units high, violet light in what is carved into it. Pivot 8,19,8.')
    hook = [(9.0 * math.sin(a), 27 + 9.0 * math.cos(a) * 1.02, 0) for a in np.radians(np.linspace(-108, 148, 12))]
    pts = hook + [(1.6, 16.6, 0), (0, 14.0, 0), (0, 10.4, 0)]
    m.arch('mark', pts, lambda t: 5.6 - 1.2 * abs(t - .35), 5.8, lambda t: 'marble' if int(t * 14) % 3 else 'marble_rough', edge='marble_dim')
    for s in (-1, 1):
        m.thread(f'light{s}', [(x, y, s * 3.05) for x, y, _ in pts[1:-1]], lambda t: .95 - .5 * abs(t - .5), 'hot_violet')
    for i, (at, r) in enumerate((((hook[0][0] - .4, hook[0][1] - 1.6, 0), 2.9), ((0, 4.0, 0), 4.0))):
        ball(m, f'end{i}', at, r, 'marble', 7, 4, .2, 3 + i)
    with m.turned(place((0, 4.0, 0), z=24)):
        m.brick('band', (-4.3, -.4, -4.3), (4.3, .4, 4.3), 'hot_violet')
    r = np.random.RandomState(4)
    for i in range(6):                                                 # bits that have come loose and do not fall
        a = TAU * i / 6 + .4
        ball(m, f'chip{i}', (math.cos(a) * (9 + 5 * r.rand()), 6 + 30 * r.rand(), math.sin(a) * 5), .55 + .5 * r.rand(), 'marble', 5, 3, .3, i)
    return m


def _rind(m, boxes, t, high, tile, k=.9, seed=12):
    """Slabs of marble on every side of a body's boxes, up to where t (0 to 1) has come. A few are missing."""
    r = np.random.RandomState(seed)
    count = 0
    for lo, hi in boxes:
        lo, hi = V(lo, float) * k, V(hi, float) * k
        for axis in range(3):
            for sign in (-1, 1):
                n = V((0, 0, 0), float)
                n[axis] = sign
                u, v = [i for i in range(3) if i != axis]
                if axis != 1:
                    u, v = (2 if axis == 0 else 0), 1
                nu, nv = [max(1, round((hi[i] - lo[i]) / tile)) for i in (u, v)]
                for i in range(nu):
                    for j in range(nv):
                        gone, late, thick, tilt = r.rand() < .1, r.rand() * .12, .7 + .7 * r.rand(), (r.rand(2) - .5) * .13
                        count += 1
                        if gone:
                            continue
                        at = V((0, 0, 0), float)
                        at[u], at[v] = lo[u] + (hi[u] - lo[u]) * (i + .5) / nu, lo[v] + (hi[v] - lo[v]) * (j + .5) / nv
                        at[axis] = (hi if sign > 0 else lo)[axis] + sign * .55
                        s = grown(t, .72 * max(0, at[1]) / high + late, .16)
                        up = V((0, 0, -1), float) if axis == 1 else V((0, 1, 0), float)
                        up[u] += tilt[0]
                        look = 'marble_rough' if count % 6 == 0 else 'marble'
                        m.panel(f'p{count}', at, up, n + tilt[1] * V((1, 1, 1)) * (n == 0), (hi[u] - lo[u]) / nu * 1.06 * s, (hi[v] - lo[v]) / nv * 1.06 * s, look, None, thick * s, 'marble_dim')
                        if count % 9 == 0:
                            lean = V((0, 0, 0), float)
                            lean[u], lean[v] = .5, 1
                            m.panel(f'vein{count}', at + n * .55 * s, lean, n, .4 * s, (hi[v] - lo[v]) / nv * .95 * s, 'hot_violet')


def _thorns(m, t, rx, rz, size):
    """Where it broke out of the floor round the feet."""
    for i in range(8):
        a = TAU * i / 8 + .3
        s, out = grown(t, .02 * i, .3), V((math.sin(a) * rx, 0, -math.cos(a) * rz))
        far = unit(out)
        m.thread(f'thorn{i}', [out, out + far * 1.2 * size + V((0, 2.4 * s * size, 0)), out + far * 1.6 * size + V((0, (4.2 + i % 3 * 1.8) * s * size, 0))], lambda q: (2.6 - 2.1 * q) * s * size, 'marble')


@model
def marble_rind():
    def build(m, f):
        _rind(m, BODY, f / 4, 29, 4.4)
        _thorns(m, f / 4, 7.4, 5.0, 1)
    return frames('marble that grows over a player, slab by slab, from the feet up: 18 units wide, 30 high, a few holes in it. 0 almost nothing, 4 all of it. .frames(5).smooth()', 5, build)


@model
def marble_rind_box():
    def build(m, f):
        _rind(m, [((-8, 0, -8), (8, 16, 8))], f / 4, 16, 5.4, 1.0, 5)
        _thorns(m, f / 4, 9.0, 9.0, .8)
    return frames('the same round whatever is not shaped like a player: a block of 16 units, stretched to its size. .frames(5).smooth()', 5, build)


@model
def shadow_heads():
    def build(m, f):
        sway = (-1, 0, 1)[f]
        m.panel('way', (0, .35, 6.5), (0, 0, 1), (0, 1, 0), 13, 14, ('@shadow_many', .12, .5, .88, 1), ('@shadow_many', .88, .5, .12, 1))
        m.stand('body', '@shadow_many', (0, 14.0, 12.6), 21, 28)
        for i, (x, lean, high, w) in enumerate(((-7.0, -34, 21, 9.6), (-3.4, -15, 25, 9.0), (.4, 3, 29, 10.6), (3.8, 20, 24, 9.0), (7.2, 40, 20, 9.4))):
            a = math.radians(lean + sway * (7 if i % 2 else -6))
            root = V((x, 22.5 - abs(x) * .35, 12.6 - .25 * i))
            m.blade(f'head{i}', root, root + V((math.sin(a) * high, math.cos(a) * high, -2.5 * (i % 2))), w, (0, 0, -1), '@shadow_head', bend=(1.6 if i % 2 else -1.4) * (1 + sway * .5), parts=3)
    return frames('a shadow that has stood up behind someone, five laughing heads on it: 52 units high, 40 wide. 0 and 2 the heads sway to either side. .frames(3).smooth(), unshaded, see-through', 3, build)


@model
def crack_shell():
    m = Thing('cracks all round a body, white: tint them. 20 units wide, 30 high.')
    for i, (c, n, w) in enumerate((((0, 15.5, -4.6), (0, 0, -1), 18), ((0, 15.5, 4.6), (0, 0, 1), 18), ((-8.6, 15.5, 0), (-1, 0, 0), 13), ((8.6, 15.5, 0), (1, 0, 0), 13))):
        m.panel(f'crack{i}', c, (0, 1, 0), n, w, 31, '@crack_glow', ('@crack_glow', 1, 0, 0, 1))
    return m


@model
def rays_burst():
    m = Thing('light that breaks out of a body on every side, 4 blocks wide. Pivot 8,8,8 = its middle.')
    n = 22
    r = np.random.RandomState(5)
    for i in range(n):
        y = 1 - 2 * (i + .5) / n
        a, k = i * 2.39996, math.sqrt(1 - y * y)
        d, far = V((k * math.cos(a), y, k * math.sin(a))), 17 + 14 * r.rand()
        m.thread(f'ray{i}', [V((0, 8, 0)) + d * q for q in (2.5, far * .45, far)], lambda t: 2.4 * (1 - t) + .12, 'light_lilac' if i % 3 else 'hot_violet')
    return m


# ------------------------------------------------------------------ thought into being, and thought away

BODY = [((-4, 24, -4), (4, 32, 4)), ((-4, 12, -2), (4, 24, 2)), ((-8, 12, -2), (-4, 24, 2)), ((4, 12, -2), (8, 24, 2)), ((-4, 0, -2), (0, 12, 2)), ((0, 0, -2), (4, 12, 2))]
EDGES = [((a, b, 0), (a, b, 1)) for a in (0, 1) for b in (0, 1)] + [((a, 0, b), (a, 1, b)) for a in (0, 1) for b in (0, 1)] + [((0, a, b), (1, a, b)) for a in (0, 1) for b in (0, 1)]


def _edges(boxes, k=.9, wider=.35):
    """The edges of a body's boxes, from the head down, none twice."""
    out, seen = [], set()
    for lo, hi in boxes:
        lo, hi = V(lo, float) - wider, V(hi, float) + wider
        for a, b in EDGES:
            p, q = lo + (hi - lo) * V(a), lo + (hi - lo) * V(b)
            key = tuple(np.round((p + q) / 2, 0))
            if key not in seen:
                seen.add(key)
                out.append((p * k, q * k))
    return out


def _stroke(m, name, p, q, w, look='pencil'):
    d = unit(q - p)
    m.slab(name, p, q, w, w, (0, 0, 1) if abs(d[2]) < .5 else (0, 1, 0), look, look)


@model
def outline_drawn():
    def build(m, f):
        edges = _edges(BODY)
        r = np.random.RandomState(2)
        for i, (p, q) in enumerate(edges):
            slip, turn = (r.rand(6) - .5).reshape(2, 3) * .8, r.rand() < .5
            if turn:
                p, q = q, p
            s = grown(f / 4, .7 * i / len(edges), .3)
            over = (q - p) * .05                                       # a pencil does not stop exactly at the corner
            _stroke(m, f'line{i}', p - over * s, p + (q - p + over) * s, .4)
            _stroke(m, f'again{i}', p + slip[0], p + (q - p) * s + slip[1], .2)
    return frames('a player drawn with a pencil, every edge twice: 29 units high. 0 nothing yet, 4 all of it, from the head down. .frames(5).smooth(), unshaded', 5, build)


def _dashes(m, edges, long, w):
    for i, (p, q) in enumerate(edges):
        n = max(1, round(float(np.linalg.norm(q - p)) / long))
        for j in range(n):
            _stroke(m, f'dash{i}_{j}', p + (q - p) * (j + .2) / n, p + (q - p) * (j + .78) / n, w)


@model
def outline_dotted():
    m = Thing('the dotted outline of a player, 29 units high: where someone is only believed to be. Unshaded.')
    _dashes(m, _edges(BODY), 3.7, .42)
    return m


@model
def outline_box():
    m = Thing('a dotted box, 16 units on every side: the same for whatever is not shaped like a player (stretched to its size). Unshaded.')
    _dashes(m, _edges([((-8, 0, -8), (8, 16, 8))], 1.0, 0), 2.3, .32)
    return m


# ------------------------------------------------------------------ Materialism

@model
def floor_plain():
    m = Thing('a floor that has been measured, grey, 2 blocks wide.')
    m.flat('floor', '@daylight_grid', 32, .25)
    return m


@model
def plate_iron():
    m = Thing('an iron plate on its foot, a block high: the wall round what there is. Its face to the front.')
    with m.turned(place((0, 0, 0), x=-7)):
        m.panel('plate', (0, 9, 0), (0, 1, 0), (0, 0, -1), 17, 17, '@iron_plate', '@iron_plate', 1.6, 'gray_iron')
        for s in (-1, 1):
            m.slab(f'stay{s}', (s * 5.5, 13.5, 1.0), (s * 5.5, -.4, 7.4), 1.3, 1.0, (0, 1, 1), 'gray_dark')
    m.brick('foot', (-7.6, 0, -1.8), (7.6, 1.3, 7.8), 'gray_dark')
    return m


@model
def plumb():
    m = Thing('a plumb line, 56 units long, its point just over the floor. Pivot 8,56,8 = where it hangs.')
    m.slab('line', (0, 56, 0), (0, 10.4, 0), .55, .55, (0, 0, 1), 'chalk', 'chalk')
    m.brick('nail', (-1.3, 55.2, -1.3), (1.3, 56.2, 1.3), 'gray_dark')
    lathe(m, 'bob', [(.9, 10.4), (1.3, 9.6), (3.0, 8.8), (3.1, 6.4), (1.9, 3.6), (.15, .6)], 'gray_iron', 8)
    lathe(m, 'belt', [(3.3, 8.2), (3.3, 7.2)], 'pale', 8)
    lid(m, 'cap', (0, 10.4, 0), .9, 'gray_iron', segs=8)
    return m


# ------------------------------------------------------------------ Zeno

@model
def zeno_rings():
    """Five rings of measuring tape, each half as far as the last. At scale 8 the widest is 8 blocks from the middle."""
    m = Thing('five rings of measuring tape at 16, 8, 4, 2 and 1 units, milestones on them: at scale 8 they are 8, 4, 2, 1 and half a block wide. Flat on the ground.')
    for i, segs in enumerate((40, 28, 18, 12, 8)):
        r, w = 16 / 2 ** i, (.62, .46, .32, .22, .15)[i]
        for s in range(segs):
            a = TAU * (s + .5) / segs
            out = V((math.sin(a), 0, -math.cos(a)))
            u = (s % 4) / 4
            m.panel(f'tape{i}_{s}', out * r + V((0, .035 + .004 * i, 0)), out, (0, 1, 0), 2 * r * math.tan(math.pi / segs) * 1.03, w, ('@ruler', u, 0, u + .25, 1), ('@ruler', u + .25, 0, u, 1))
        for s in range((8, 6, 4, 3, 2)[i]):                            # a stone at every eighth, sixth ... of the way round
            a, k = TAU * s / (8, 6, 4, 3, 2)[i] + i * .5, (1, .8, .6, .42, .28)[i]
            with m.turned(place((math.sin(a) * r, 0, -math.cos(a) * r), y=-math.degrees(a), size=k)):
                m.brick(f'stone{i}_{s}', (-.32, 0, -.2), (.32, .92, .2), 'marble')
                m.brick(f'cap{i}_{s}', (-.22, .92, -.16), (.22, 1.12, .16), 'marble_dim')
                m.brick(f'gold{i}_{s}', (-.34, .55, -.22), (.34, .66, .22), 'gold')
    return m


@model
def tortoise():
    def build(m, f):
        step = math.sin(TAU * f / 4)
        lathe(m, 'shell', [(1.4, 8.1), (3.6, 7.4), (5.4, 5.9), (6.3, 4.0), (6.0, 2.8)], 'bronze_dark', 10, squash=1.16)
        lid(m, 'shell_top', (0, 8.1, 0), 1.5, 'bronze_dark', segs=10)
        for i in range(6):                                             # the plates of its back, one raised in the middle of each
            a = TAU * (i + .5) / 6
            n = unit((math.sin(a) * .62, .78, -math.cos(a) * .62))
            m.panel(f'scute{i}', (math.sin(a) * 4.35, 6.3, -math.cos(a) * 5.0), n * V((-1, 0, -1)) + V((0, .9, 0)), n, 3.7, 3.4, 'bronze', None, .5, 'gold')
        m.panel('scute_top', (0, 8.3, 0), (0, 0, -1), (0, 1, 0), 3.6, 4.2, 'bronze', None, .7, 'gold')
        lathe(m, 'rim', [(6.8, 3.2), (6.9, 2.3)], 'gold', 10, squash=1.16)
        m.brick('belly', (-4.8, 1.7, -5.6), (4.8, 3.2, 5.6), 'marble_dim')
        for i, (x, z, s) in enumerate(((-1, -1, 1), (1, 1, 1), (1, -1, -1), (-1, 1, -1))):
            fwd, up = -1.5 * step * s, max(0, math.cos(TAU * f / 4) * s) * .9
            m.thread(f'leg{i}', [(x * 4.0, 2.8, z * 4.4), (x * 5.6, 1.7 + up, z * 5.0 + fwd * .6), (x * 6.0, .3 + up, z * 5.4 + fwd)], 1.9, 'lead')
        m.thread('neck', [(0, 3.4, -5.8), (0, 4.6, -8.0), (0, 5.6 + .3 * step, -9.4)], 2.0, 'lead')
        m.brick('head', (-1.5, 4.7 + .3 * step, -12.4), (1.5, 7.0 + .3 * step, -8.8), 'lead')
        for s in (-1, 1):
            m.brick(f'eye{s}', (s * 1.45, 5.9 + .3 * step, -11.4), (s * 1.62, 6.6 + .3 * step, -10.6), 'light_voice')
        m.thread('tail', [(0, 2.8, 6.4), (.6 * step, 2.0, 8.6)], lambda t: 1.1 - .8 * t, 'lead')
    return frames("Zeno's tortoise, 15 units long, 8 high. 0 to 4 one round of its walk, 4 = 0. .frames(5).smooth()", 5, build)


@model
def arrow_still():
    m = Thing('an arrow that does not arrive, 26 units long, its point to the front. Pivot 8,8,8.')
    m.slab('shaft', (0, 8, 11), (0, 8, -10), .8, .8, (0, 1, 0), 'pale', 'pale')
    for i in range(4):
        q = TAU * i / 4 + TAU / 8
        d = V((math.cos(q), math.sin(q), 0))
        m.panel(f'point{i}', V((0, 8, -12.2)) + d * .7, (0, 0, -1), V((d[1], -d[0], 0)), 1.5, 5.0, 'gold', 'gold')
        m.panel(f'feather{i}', V((0, 8, 9.0)) + d * 1.4, (0, 0, -1), V((d[1], -d[0], 0)), 2.2, 5.4, 'light_lilac', 'light_lilac')
    m.brick('tip', (-.5, 7.5, -15.0), (.5, 8.5, -12.0), 'gold')
    return m


# ------------------------------------------------------------------ Stoicism

# x to the right of whoever looks at it: left, right, top, bottom of each piece, in units from the middle of the mask
SHARDS = [(-5.5, -.4, 6.8, 1.8), (-.4, 5.5, 6.8, 1.1), (-5.5, .5, 1.8, -2.1), (.5, 5.5, 1.1, -2.7), (-5.5, .1, -2.1, -6.8), (.1, 5.5, -2.7, -6.8)]


def _mask(m, apart, cracks):
    """The mask in six pieces: whole at apart 0. It lies round the front of a head."""
    w, h = 11.0, 13.6
    for i, (x0, x1, y1, y0) in enumerate(SHARDS):
        mx, my = (x0 + x1) / 2, (y0 + y1) / 2
        out = V((mx * .5, my * .16 - 1.5, -1.2)) * apart
        with m.turned(place((mx + out[0], -4 + my + out[1], -5.5 + abs(mx) * .12 + out[2]), y=-mx * 3.2, z=(1 if i % 2 else -1) * 9 * apart, x=8 * apart * (i % 3 - 1))):
            u0, u1, v0, v1 = .5 - x1 / w, .5 - x0 / w, .5 - y1 / h, .5 - y0 / h
            m.panel(f'shard{i}', (0, 0, 0), (0, 1, 0), (0, 0, -1), (x1 - x0) * 1.02, y1 - y0, ('@mask_face', u0, v0, u1, v1), ('@mask_inside', u1, v0, u0, v1))
    lines = [[(.2, 6.2), (-.7, 3.2), (.5, .9), (-.2, -2.0), (.4, -6.2)], [(-4.6, 1.6), (-2.6, .9), (.5, .9)], [(.5, .9), (3.0, -1.8), (4.5, -2.2)], [(-4.2, -3.2), (-2.0, -2.2), (-.2, -2.0)]]
    for i, line in enumerate(lines):
        s = max(.02, min(1, cracks * 1.6 - i * .3))
        pts = [V((x * s + (1 - s) * line[0][0], y * s + (1 - s) * line[0][1] - 4, -5.62 + abs(x) * .2)) for x, y in line]
        m.thread(f'crack{i}', pts, .34 * s, 'hot_violet')


@model
def mask_stoic():
    def build(m, f):
        _mask(m, (0, 0, .12)[f], (0, .55, 1)[f])
    return frames('a calm mask of marble before a face, 11 units wide, 13 high. 0 whole, 1 cracked, 2 held together by nothing. Its origin is the top of the head. .frames(3).smooth(), Pivot 8,0,8', 3, build)


@model
def mask_shards():
    def build(m, f):
        _mask(m, (.12, 1.6)[f], (1, .02)[f])
    return frames('the same mask in pieces: 0 as mask_stoic 2, 1 flown apart. .frames(2).smooth()', 2, build)


@model
def tally():
    def build(m, f):
        for i in range(4):
            s = 1 if f > i else .02
            m.slab(f'stroke{i}', (6.2 - i * 3.4 + .5, 8 + 5.4 * s, 0), (6.2 - i * 3.4 - .4, 8 - 5.4 * s, 0), 1.25 * s, .7 * s, (0, 0, -1), 'chalk', 'chalk')
        s = 1 if f > 4 else .02
        m.slab('across', (8.4 * s, 8 - 3.4 * s, -.2), (-7.6 * s, 8 + 3.6 * s, -.2), 1.25 * s, .9 * s, (0, 0, -1), 'red', 'red')
    return frames('tally marks, 17 units wide, 11 high: frame n shows n of them, the fifth lies across. .frames(6), NOT smooth, unshaded. Pivot 8,8,8', 6, build)


@model
def bill():
    def build(m, f):
        long = (3, 15, 30)[f]
        r = np.random.RandomState(9)
        m.panel('sheet', (0, -long / 2, 0), (0, 1, 0), (0, 0, -1), 13, long, 'paper', 'paper', .3, 'paper_edge')
        m.brick('roll', (-6.8, -long - 1.6, -1.0), (6.8, -long + .5, 1.0), 'paper_edge')
        m.brick('rod', (-7.6, -.5, -.7), (7.6, .7, .7), 'gold')
        for i in range(11):                                            # what it owes, line by line
            y = -2.6 - i * 2.2
            s = 1.0 if -y < long - .6 else .02
            wide = (4.4 + 2.6 * r.rand()) * s
            for side in (-1, 1):
                m.panel(f'line{i}{side}', (4.9 - wide / 2, y * s, -.2 * side), (0, 1, 0), (0, 0, -side), wide, .8 * s, 'indigo')
                m.panel(f'sum{i}{side}', (-4.2, y * s, -.2 * side), (0, 1, 0), (0, 0, -side), 1.9 * s, .9 * s, 'red')
    return frames('a bill that rolls open, 15 units wide: 0 shut, 1 half, 2 all of its 30 units. Its origin is the rod on top. .frames(3).smooth(). Pivot 8,0,8', 3, build)


# ------------------------------------------------------------------ Nihilism

@model
def ash_veil():
    m = Thing('a disc of ash where colour was, 2 blocks wide.')
    m.flat('veil', '@ash_veil', 32, .3)
    return m


@model
def hollow_ring():
    m = Thing('a ring with nothing in it, 16 units wide, white: tint it. Lies flat; pivot 8,0,8.')
    m.flat('ring', '@hollow_mark', 16, 0.0)
    for i in range(7):                                                 # what crumbles off it
        a = TAU * (i + .3 * (i % 3)) / 7
        m.brick(f'crumb{i}', (math.cos(a) * 6.6 - .4, -.9 - (i % 3) * .8, math.sin(a) * 6.6 - .4), (math.cos(a) * 6.6 + .3, -.3 - (i % 3) * .8, math.sin(a) * 6.6 + .3), 'chalk')
    return m


