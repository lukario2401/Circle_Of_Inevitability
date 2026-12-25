"""Key 5 of the Chaos Primogenitor: the wings, the feathers, what one sees of a shriek, the curse, the egg one comes back from.
Shelf 'higher'. Pictures: higher_skins.py. What is called (devil, wraith...): summons.py.
"""
import math

import numpy as np

import giving
import higher_particles
import higher_skins  # noqa: F401
from kit import TAU, Thing, V, ball, ease, facing, frames, lathe, lid, named, place, plate, shelf, through, unit

higher = shelf('higher')

# torn air that runs over the ground: spreading() in PrimogenitorFx.java looks for ring_LINE among the models without a shelf
plate(higher_particles.line_torn)
named('ring_torn', giving._ring('line_torn', 4, .34))


# ------------------------------------------------------------------ the wings

# how a wing is held: elbow from the shoulder, wrist from the elbow, end of the hand from the wrist (x outward, y up, z back);
# where the outermost and the innermost long feather point, where those of the arm point
WING = [
    ((2.6, -2.5, 3.6), (1.2, 12.0, 1.4), (1.8, -7.0, 1.2), (.10, -1, .05), (-.16, -1, .10), (-.22, -1, .12)),      # 0 folded: the wrists stand over the shoulders
    ((4.6, 1.5, 3.6), (4.2, 11.0, 1.0), (4.0, -5.0, 1.0), (.42, -1, .08), (.02, -1, .14), (-.10, -1, .16)),        # 1 half folded: at rest
    ((6.4, 4.4, 2.6), (6.8, 10.0, .4), (6.6, -.6, .8), (.80, -.55, .10), (.16, -1, .16), (-.02, -1, .18)),         # 2 opening
    ((7.0, 5.6, 1.8), (9.0, 9.8, .6), (6.4, 6.4, .8), (.80, .74, .10), (.42, -.86, .14), (.10, -1, .20)),          # 3 up, wide open
    ((8.2, 3.0, .8), (12.0, 2.6, -1.0), (8.8, 1.8, -1.6), (1, .34, .16), (.30, -1, .20), (.10, -1, .22)),          # 4 half way down: the air bends the tips back
    ((7.8, -1.2, -.2), (10.8, -4.0, -2.6), (7.6, -3.2, -3.0), (.86, -.46, -.10), (.12, -1, .10), (.04, -1, .16)),  # 5 down, before the body
    ((6.6, 2.4, 2.6), (6.2, 6.8, 2.2), (6.0, -3.6, 1.8), (.52, -.92, .22), (.04, -1, .24), (-.04, -1, .22)),       # 6 up again, drawn in
    ((7.0, 5.6, 1.8), (9.0, 9.8, .6), (6.4, 6.4, .8), (.80, .74, .10), (.42, -.86, .14), (.10, -1, .20)),          # 7 = 3
]
SHOULDER = (2.6, 23.0, 2.2)
BENT = (1.2, 1.4, 1.0, .6, 3.0, 1.6, -2.4, .6)                                                     # how the air bends the long feathers


def _wing(m, s, f):
    """s 1: its own left, -1: its right."""
    e, w, t, out, inn, arm = (V(p, float) for p in WING[f])
    S = V(SHOULDER, float)
    E = S + e
    W = E + w
    T = W + t
    side = lambda p: V((p[0] * s, p[1], p[2]))
    span = unit(T - S)
    down = unit(inn + arm)
    n = unit(np.cross(span, down))                                                                # out of its face, to the front
    n = n if n[2] < 0 else -n
    bend = BENT[f]
    N = side(n)

    def feather(name, root, way, long, wide, look, off, bend_, lean, parts=2, fold=9):
        root = root + n * off
        m.leaf(name, side(root), side(root + unit(way) * long), wide, -N, look, bend=bend_, fold=fold * .8, parts=parts, tilt=lean * s, back='@feather_under' if look != '@feather_covert' else look)
    for i in range(10):                                                                            # the long ones of the hand
        q = i / 9
        root = W + (T - W) * (.04 + .96 * q)
        way = unit(inn) * (1 - q) + unit(out) * q
        long = (21.5, 23, 24.5, 26, 27.4, 28.4, 28.8, 28.2, 26.4, 22.5)[i]
        feather(f'p{s}{i}', root, way + n * -.02, long, 4.5 - .9 * q, '@feather_long', -.05 * i, bend * (.6 + .7 * q), 12, 3)
    for i in range(9):                                                                             # those of the arm
        q = (i + .5) / 9
        root = E + (W - E) * q
        way = unit(arm) * (1 - q) + unit(inn) * q
        feather(f's{s}{i}', root, way, 15.5 + 5.5 * q, 5.0, '@feather_mid', .1 + .05 * (9 - i), bend * .5, 12, 2)
    for i in range(4):
        q = (i + .3) / 4
        root = S + (E - S) * q
        feather(f't{s}{i}', root, unit(arm) + V((-.10 * (1 - q), 0, 0)), 12.5 + 2.6 * q, 4.6, '@feather_mid', .7 - .05 * i, .5, 12, 1)
    line = through([S, E, W, T], 15)                                                               # rows of short ones over their roots, on both sides
    for row, (long, wide, off, count) in enumerate(((10.4, 4.0, .75, 15), (6.6, 3.5, 1.35, 15))):
        for i in range(count):
            q = i / (count - 1)
            root = line[min(15, i + 0)]
            way = unit(arm) * (1 - q) + unit(inn) * q if q < .62 else unit(inn) * (1 - (q - .62) / .38) + unit(out) * ((q - .62) / .38)
            for face in (1, -1):
                feather(f'c{s}{row}{i}{"fb"[face < 0]}', root, way + n * .05 * face, long * (.85 + .3 * q), wide, '@feather_covert', off * face, .5 * face, 10 * face, 1)
    m.tube(f'arm{s}', [side(p) for p in through([S + (-.8, -.6, .2), S, E, W, T], 9)], lambda q: 2.0 - 1.15 * q, '@plumage', 6, up=N, squash=.9)


@higher
def wings():
    def build(m, f):
        for s in (-1, 1):
            _wing(m, s, f)
    return frames('a pair of chestnut wings on the back of a player (32 high), 7 blocks from tip to tip. 0 folded, 1 half folded, 2 opening, 3 up, 4 half way down, 5 down, 6 drawn up, '
                  '7 is 3 again: 3 .. 7 over and over is a beat. .frames(8).smooth(). Pivot 8,0,8', 8, build)


@higher
def wing_tip():
    m = Thing('what one sees of the own wing at the edge of the view: six long feathers fanned out of one point, 26 long, pointing up. Mirror it for the other side. Pivot 8,0,8')
    for i in range(6):
        a = math.radians(-26 + 13 * i)
        way = V((math.sin(a), math.cos(a), .06 * i))
        m.leaf(f'f{i}', V((0, 0, .2 * i)), way * (23 + 3 * math.sin(i)), 5.0, (0, 0, 1), '@feather_long', bend=1.6, parts=3, fold=8, back='@feather_under', tilt=10)
    return m


def _one_feather(look, says, long=26.0, w=5.6, back=None):
    m = Thing(says)
    m.leaf('f', (0, 8 - long / 2, 0), (0, 8 + long / 2, 0), w, (0, 0, -1), look, bend=1.5, parts=4, fold=16, back=back)
    m.slab('quill', (0, 8 - long * .3, .3), (0, 8 - long / 2 - 1.6, 0), .5, .5, (0, 0, -1), 'bone')
    m.slab('rib', (0, 8 + long * .34, -.9), (0, 8 - long * .34, -.7), .34, .4, (0, 0, -1), 'bone')
    return m


@higher
def feather():
    return _one_feather('@feather_blade', 'a feather with edges, 26 long, its point up. Pivot 8,8,8')


@higher
def feather_gray_():
    return _one_feather('@feather_gray', 'a great gray feather out of the wind, 26 long, its point up. Pivot 8,8,8', w=7.6)


@higher
def feather_black():
    return _one_feather('@feather_ink', 'a feather of ink with a green edge, 26 long, its point up. Pivot 8,8,8', w=6.4)


# ------------------------------------------------------------------ the shriek

@higher
def torn_ring():
    def build(m, f):
        t = (.12, .6, 1.0)[f]
        rnd = np.random.RandomState(12)
        n = 22
        jag = [(rnd.rand(), rnd.rand(), rnd.rand()) for _ in range(n)]
        rows = []
        for r in range(4):
            line = []
            for i in range(n):
                a = i * TAU / n
                j = jag[i]
                rad = (8 - (1.0 + 2.2 * j[0]) * t, 8 - .30 * t, 8 + .34 * t, 8 + (1.0 + 2.8 * j[1]) * t)[r]
                z = (-(1.4 + 2.4 * j[2]) * t, 0, 0, (.8 + 2.6 * j[0]) * t)[r]                      # the inner lip stands to the front, the outer one behind
                line.append(V((-math.sin(a) * rad, 8 + math.cos(a) * rad, z)))
            rows.append(line)
        k = lambda v0, v1: lambda r, c: ('@torn_air', (c % n) * 2 / n % 1, v0, (c % n) * 2 / n % 1 + 2 / n, v1)
        m.skin('in', rows[:2], k(0, .46), back=lambda r, c: ('@torn_air', (c % n) * 2 / n % 1 + 2 / n, 0, (c % n) * 2 / n % 1, .46), lap=1.05)
        m.skin('out', rows[2:], k(.54, 1), back=lambda r, c: ('@torn_air', (c % n) * 2 / n % 1 + 2 / n, .54, (c % n) * 2 / n % 1, 1), lap=1.05)
        for i in range(12):                                                                       # scraps that fly off it
            a = i * TAU / 12 + rnd.rand() * .4
            out = V((-math.sin(a), math.cos(a), 0))
            root = V((0, 8, .6)) + out * (8.4 + 1.6 * t * rnd.rand())
            m.leaf(f'scrap{i}', root, root + out * (1.0 + 3.4 * t * (.6 + rnd.rand())) + (0, 0, 1.0 + 2.4 * t * rnd.rand()), 1.7, unit(V((out[1], -out[0], .8))), '@sliver', bend=.7 * t, parts=1, fold=20)
    return frames('a ring torn into the air, 16 wide, seen along its axis, its front to the north: the lips of the tear curl to both sides. White: tint it. 0 a slit .. 2 torn open. '
                  '.frames(3).smooth().unshaded().seeThrough(). Pivot 8,8,8', 3, build)


@higher
def torn_ring_dark():
    m = Thing('what is behind the tear of torn_ring: ink, a ring 16 wide. Pivot 8,8,8. .unshaded().seeThrough()')
    n = 22
    rows = [[V((-math.sin(a) * r, 8 + math.cos(a) * r, z)) for a in np.arange(n) * TAU / n] for r, z in ((7.1, .1), (8.9, .1))]
    m.skin('d', rows, lambda r, c: ('@torn_dark', c * 3 / n % 1, 0, c * 3 / n % 1 + 3 / n, 1), back=True)
    return m


@higher
def drill():
    def build(m, f):
        for s in range(3):                                                                        # three long shreds wound round one line, wide at the far end
            n, grid = 20, []
            for i in range(n + 1):
                q = i / n
                a = f * TAU / 12 + s * TAU / 3 + q * TAU * 1.5
                r, out = .6 + 6.8 * q ** 1.5, V((math.sin(a), math.cos(a), 0))
                along = V((math.cos(a), -math.sin(a), 0)) * .55 + V((0, 0, 1)) * .8
                c, w = out * r + (0, 8, 15 - 30 * q), .6 + 3.4 * q
                grid.append([c - along * w / 2 - out * .5 * q, c, c + along * w / 2 + out * .7 * q])
            m.flap(f'd{s}', grid[::-1], '@smoke_wisp_white', back=lambda r, c: ('@smoke_wisp_white', 1 - c / 2, r / n, .5 - c / 2, (r + 1) / n), lap=1.06)
    return frames('the voice itself: three shreds of air wound like a drill, 30 long, from the mouth (south, narrow) to the front (north, 15 wide). White: tint it. 0 .. 4: a third of a turn, 4 looks '
                  'like 0. .frames(5).smooth().unshaded().seeThrough(). Pivot 8,8,23 (the mouth)', 5, build)


@higher
def air_crack():
    m = Thing('a crack in something clear, or in the air, 16 wide, with splinters that stand off it to the front. White: tint it. .unshaded().seeThrough(). Pivot 8,8,8')
    m.stand('star', '@crack_star', (0, 8, 0), 18, 18)
    rnd = np.random.RandomState(3)
    for i in range(11):
        a, r = i * TAU / 11 + rnd.rand() * .4, 1.6 + rnd.rand() * 4.6
        root = V((math.cos(a) * r, 8 + math.sin(a) * r, 0))
        m.leaf(f's{i}', root, root + (math.cos(a) * 2.2, math.sin(a) * 2.2, -1.6 - 2.4 * rnd.rand()), 1.5, (-math.sin(a), math.cos(a), .4), '@sliver', parts=1, fold=12)
    return m


# ------------------------------------------------------------------ the curse

def _curse(m, count):
    """So many angles of two black feathers each, one over the other, their points down: what weighs on a back."""
    for k in range(count):
        y = 13.2 - 5.2 * k + (count - 1) * 2.4
        for s in (-1, 1):
            root, tip = V((s * 6.8, y + 5.2, .5 * k)), V((s * .1, y - 2.2, .5 * k - .5))
            m.leaf(f'f{k}{s}', root, tip, 3.7, (0, 0, 1), '@feather_ink', bend=1.0, parts=3, fold=14, tilt=s * 10)
            m.slab(f'q{k}{s}', root + unit(root - tip) * 1.4, root - unit(root - tip) * 1.2, .4, .4, (0, 0, 1), 'silver_dark')
            m.leaf(f'd{k}{s}', root + (0, .2, .2), root + V((-s * 1.2, -3.0, .5)), 2.2, (0, 0, 1), '@feather_ink', bend=.5, parts=1, fold=10)
        ball(m, f'drop{k}', (0, y - 3.2, .1), .5, 'ink', 5, 3, tall=1.7)


for _n in (1, 2, 3):
    def _made(n=_n):
        m = Thing(f'{n} of the Weakening Curse: angles of black feathers on a back (their face to the south), 14 wide, their points down. Pivot 8,8,8')
        _curse(m, n)
        return m
    _made.__name__ = f'curse_{_n}'
    higher(_made)


# ------------------------------------------------------------------ the egg one comes back from

EGG = [(1.2, 25.4), (3.6, 24.4), (5.6, 21.8), (7.0, 18.2), (7.6, 14.2), (7.3, 10.2), (6.0, 6.8), (3.8, 4.4), (1.6, 3.4)]


def _egg_skin(m, name, look, k=1.0, segs=12, rows=EGG, **more):
    lathe(m, name, [(r * k, 14 + (y - 14) * k) for r, y in rows], look, segs, **more)


def _girth(y):
    return 1.0 + float(np.interp(y, [r[1] for r in EGG][::-1], [r[0] for r in EGG][::-1]))


def _held(m, t=1.0, seed=41, grip=1.0, count=8):
    """Roots that come out of the ground and close round it. t 0 .. 1: how far they have grown, grip 1 closed .. 0 open."""
    from kit import grown
    rnd = np.random.RandomState(seed)
    for i in range(count):
        a = i * TAU / count + rnd.rand() * .3
        c, s = math.cos(a), math.sin(a)
        high = 13 + 8 * rnd.rand()
        b = a + (.8 + rnd.rand() * .7) * (1 if i % 2 else -1)
        o = 1 + (1 - grip) * .9
        pts = [V((c * (16.5 + 2 * rnd.rand()), -1.2, s * 16.5)), V((c * 12, 1.8, s * 12)), V((math.cos(a + b * .0) * 8.4 * o, 3.0, math.sin(a) * 8.4 * o)), V((math.cos((a + b) / 2) * 8.5 * o, 5 + high * .38, math.sin((a + b) / 2) * 8.5 * o)),
               V((math.cos(b) * _girth(high + 1) * o, high + 1, math.sin(b) * _girth(high + 1) * o))]
        line = grown(through(pts, 11), t)
        m.root(f'root{i}', line, 2.0 - .4 * (i % 3), .3, '@root_skin' if i % 3 else '@root_dark', 5)
        if i % 2 == 0:
            tip = line[-1]
            m.leaf(f'leaf{i}', tip, tip + V((math.cos(b) * 2.0, 2.6, math.sin(b) * 2.0)) * max(.05, t * t), 1.9 * max(.1, t), (math.cos(b), -.3, math.sin(b)), '@leaf_young', bend=.5, parts=1)
        side = line[4]
        m.root(f'twig{i}', [side, side + V((math.cos(a + 1) * 2.0, .4, math.sin(a + 1) * 2.0)) * t, side + V((math.cos(a + 1) * 3.4, -.8, math.sin(a + 1) * 3.4)) * t], .5, .1, '@root_skin', 4)


@higher
def egg():
    def build(m, f):
        t = (.02, .55, 1.0)[f]
        with m.turned(place((0, -9 * (1 - ease(0, 1, t)), 0), about=(0, 3, 0), size=.25 + .75 * t)):
            _egg_skin(m, 'shell', '@egg_shell')
            lid(m, 'top', (0, 25.35, 0), 1.3, 'eggshell', segs=12)
        _held(m, max(.03, t))
    return frames('the egg somebody comes back from, held by roots, 26 high, 32 wide. 0 nothing yet .. 2 it lies there. .frames(3).smooth(). Pivot 8,0,8', 3, build)


def _cracks_on(n):
    def made():
        m = Thing(f'cracks {n} of 3 in the shell of the egg, just over it, light in them. .unshaded().seeThrough(). Pivot 8,0,8')
        _egg_skin(m, 'c', f'@egg_crack_{n}', 1.012)
        return m
    made.__name__ = f'egg_crack_{n}'
    return higher(made)


for _n in (1, 2, 3):
    _cracks_on(_n)


@higher
def egg_open():
    def build(m, f):
        t = (0, .3, .7, 1.0)[f]
        n, seam = 12, 4                                                                            # the lower half stays, the upper one falls apart in six pieces
        lathe(m, 'low', EGG[seam:], '@egg_shell_low', n, back='eggshell_in')
        rnd = np.random.RandomState(8)
        for i in range(6):
            a = -(i + .5) * TAU / 6                                                                # around(): 0 = front, to the right
            out = V((math.sin(a), 0, -math.cos(a)))
            hinge = V((0, 14.2, 0)) + out * 7.6
            axis = np.cross((0, 1, 0), out)
            ang = math.radians((104 + 26 * rnd.rand()) * t)
            c, s = math.cos(ang), math.sin(ang)

            def move(p, hinge=hinge, axis=axis, c=c, s=s):
                p = p - hinge
                return hinge + p * c + np.cross(axis, p) * s + axis * (axis @ p) * (1 - c)
            grid = []
            for r, y in [(max(.05, r), y) for r, y in EGG[:seam + 1]]:
                e = .5 + .10 * (1 if y in (24.4, 18.2) else -1)
                grid.append([move(V((math.sin(a - d) * r, y, -math.cos(a - d) * r))) for d in np.linspace(-e, e, 3) * TAU / 6])
            m.flap(f'piece{i}', grid, lambda r, q, i=i: ('@egg_shell', (i * 2 + q) / 12, r / 8, (i * 2 + q + 1) / 12, (r + 1) / 8), back='eggshell_in', flip=True)
        for i in range(9):                                                                         # teeth of the broken edge
            a = i * TAU / 9 + .2
            root = V((math.cos(a) * 7.4, 13.9, math.sin(a) * 7.4))
            m.panel(f'edge{i}', root + (0, .9 + .5 * (i % 2), 0), (math.sin(i), 2, 0), (math.cos(a), .1, math.sin(a)), 2.7, 2.4 + (i % 3) * .6, ('@shell_plate', 0, 0, 1, 1), ('@shell_plate', 1, 0, 0, 1))
        _held(m, 1.0, grip=1 - .75 * t)
    return frames('the egg opens: its upper half falls apart like petals, the roots let go. 0 whole .. 3 open. Follows egg. .frames(4).smooth(). Pivot 8,0,8', 4, build)
