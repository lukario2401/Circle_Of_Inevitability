"""Key 7, Reality: the pillar that falls out of the clouds, five giants that get up, eyes that open in things, what is real, armour that
closes, six laws of the world. Shelf 'highest'. Pictures: highest_plates.py.

  pillar                 8 blocks wide, 30 high, standing broken off (scale it by the place it needs). Its foot is at y 0. Frames 0 fallen apart, 1 whole
  pillar_night           the night in its broken top and the light in its cracks (.glow().unshaded(), the same frames)
  giant_KIND             stone earth metal ice wood: 80 pixels, 5 blocks tall. Frames 0 a heap, 1 stands, 2 3 4 5 6 = 2 walks (its left foot is in
                         front at 2), 7 its arms up, 8 they come down, 9 they have struck the ground before it, 10 = 1
  giant_KIND_light       its eyes and what shines in it (the same frames, .glow().unshaded())
"""
import math

import numpy as np

import forms_plates  # noqa: F401
import highest_plates  # noqa: F401
from forms import _turned, apart, egg, lerp
import kit
from kit import TAU, V, ball, facing, lathe, lid, named, place, shelf, through, unit

highest = shelf('highest')

FALLS, STANDS, STEPS, UP, SWINGS, STRUCK = 0, 1, (2, 3, 4, 5, 6), 7, 8, 9


# ------------------------------------------------------------------ shapes this key needs

class Thing(kit.Thing):
    """The kit's, but its tubes and roots turn their outside outward (the game hides what is seen from behind)."""

    def tube(self, name, pts, r, look, segs=6, up=(0, 1, 0), squash=1.0, ends=True, lap=1.06):
        pts, n = [V(p, float) for p in pts], len(pts)
        grid = []
        for i, p in enumerate(pts):
            way = unit(pts[max(0, i - 1)] - pts[min(n - 1, i + 1)])
            x = np.cross(V(up, float), way)
            x = unit(x if np.linalg.norm(x) > 1e-3 else np.cross((0, 0, 1), way))
            y = np.cross(way, x)
            k = r(i / (n - 1)) if callable(r) else r
            grid.append([p + (x * math.cos(b) + y * squash * math.sin(b)) * k for b in (TAU * s / segs for s in range(segs))])
        self.skin(name, grid, look, lap=lap)
        if ends:
            cap = look if not look.startswith('@') else (look, .3, .3, .6, .6)
            for tag, row, way in (('_a', 0, pts[0] - pts[1]), ('_z', n - 1, pts[-1] - pts[-2])):
                k = float(np.linalg.norm(grid[row][0] - pts[row]))
                if k > .05:
                    lid(self, name + tag, pts[row], k, cap, way, segs)


def frames(says, n, build):
    """n steps of one shape for .frames(n).smooth(): build(m, f)."""
    out, hints = [], {}
    for f in range(n):
        m = Thing(says, hints)
        build(m, f)
        out.append(m)
    return out


def coat(look, wide, high, u0=0.0, v0=0.0, round_=60.0, tall=40.0, segs=8, rows=4, flip=1):
    """A skin's picture, as coarse as it is meant to be: the plate stands for wide x high pixels, the thing is round_ x tall; from u0, v0."""
    du, dv = min(1.0, round_ / wide), min(1.0, tall / high)
    u0, v0 = u0 * (1 - du), v0 * (1 - dv)
    return lambda r, c: (look, u0 + du * c / segs, v0 + dv * r / rows, u0 + du * (c + 1) / segs, v0 + dv * (r + 1) / rows)


def rock(m, name, c, r, look, segs=7, rows=4, seed=0, boxy=.55, turn=(0, 0, 0), dent=.1, wide=48.0, high=40.0, cap='granite', v0=None, under=None):
    """A boulder or a hewn block: r its three half sizes, boxy 1 round .. .3 a block."""
    rnd = np.random.RandomState(seed)
    t, c, r = _turned(turn), V(c, float), V(r, float)
    k = lambda x: math.copysign(abs(x) ** boxy, x)
    grid = []
    for i in range(rows + 1):
        q = math.radians(24 + 132 * i / rows)
        row = []
        for j in range(segs):
            a = TAU * j / segs + .2 * seed
            d = 1 + (rnd.rand() - .5) * 2 * dent
            row.append(c + t @ (r * V((-k(math.sin(a)) * k(math.sin(q)), k(math.cos(q)), -k(math.cos(a)) * k(math.sin(q)))) * d))
        grid.append(row)
    around_, tall = TAU * (r[0] + r[2]) / 2, 2 * r[1]
    pic = coat(look, wide, high, rnd.rand(), rnd.rand() if v0 is None else v0, around_, tall, segs, rows) if look[0] == '@' else look
    m.skin(name, grid, pic, lap=1.06, lap_h=1.06)
    for tag, row, s in (('_t', grid[0], 1), ('_b', grid[-1], -1)):
        mid = sum(row) / segs
        lid(m, name + tag, mid, float(np.mean([np.linalg.norm(p - mid) for p in row])) * 1.02, cap if s > 0 else under or cap, t @ V((0, s, 0)), min(segs, 8))


TIPS = {'@ice_hide': '@ice_tip', 'rime': '@rime_tip', '@menhir': '@stone_tip', 'granite_dark': '@stone_tip'}


def crystal(m, name, a, b, r, look='@ice_hide', segs=6, tip=.22, tail=.7, seed=0):
    """A crystal from a to b, six sides, pointed at b; tail: how wide it is where it begins."""
    a, b, rnd = V(a, float), V(b, float), np.random.RandomState(seed)
    way = unit(b - a)
    x = unit(np.cross((.13, 1, .31) if abs(way[1]) < .9 else (0, .1, 1), way))
    y = np.cross(x, way)
    ring = lambda t, k: [a + (b - a) * t + (x * math.cos(-q * TAU / segs) + y * math.sin(-q * TAU / segs)) * k * r for q in range(segs)]
    long, wide = float(np.linalg.norm(b - a)), ring(1 - tip, 1)
    m.skin(name, [wide, ring(0, tail)], coat(look, 40, 40, rnd.rand(), rnd.rand(), r * TAU, long, segs, 1) if look[0] == '@' else look, lap=1.02, lap_h=1.0)
    lid(m, name + '_z', a, r * tail, look if look[0] != '@' else 'rime' if 'ice' in look else 'granite', -way, segs)
    for q in range(segs):                                              # its point: triangles that lean together
        p0, p1 = wide[q], wide[(q + 1) % segs]
        mid = (p0 + p1) / 2
        up = b - mid
        n = unit(np.cross(p1 - p0, up))
        n = n if n @ (mid - a - way * ((mid - a) @ way)) > 0 else -n
        m.panel(f'{name}t{q}', (mid + b) / 2, up, n, float(np.linalg.norm(p1 - p0)) * 1.04, float(np.linalg.norm(up)) * 1.02, TIPS.get(look, '@ice_tip'))


def joint(a, b, l1, l2, pole):
    """Where the knee or the elbow is between a and b."""
    a, b = V(a, float), V(b, float)
    d = b - a
    far = min(l1 + l2 - .05, max(abs(l1 - l2) + .05, float(np.linalg.norm(d))))
    d = unit(d)
    x = (l1 * l1 - l2 * l2 + far * far) / (2 * far)
    p = V(pole, float) - d * (V(pole, float) @ d)
    return a + d * x + unit(p) * math.sqrt(max(0, l1 * l1 - x * x))


def face_on(m, name, c, w, h, look, bulge=2.0, lean=0.0, cols=3, rows=3):
    """A face: a curved sheet in front of a head."""
    c = V(c, float)
    grid = []
    for r in range(rows + 1):
        y = .5 - r / rows
        grid.append([c + V(((.5 - q / cols) * w, y * h, ((q / cols - .5) * 2) ** 2 * bulge + (abs(y) * 2) ** 2 * bulge * .5 - y * lean)) for q in range(cols + 1)])
    m.flap(name, grid, look)


def tuft(m, name, c, w, h, turn=0.0, lean=0.0, look='@meadow'):
    """Grass and flowers: two sheets that cross."""
    for i in range(2):
        a = math.radians(turn + 90 * i)
        m.panel(f'{name}{i}', V(c, float) + (0, h / 2 - .4, 0), (math.sin(a) * lean, 1, math.cos(a) * lean), (math.sin(a), 0, math.cos(a)), w, h, look, look)


def young_tree(m, name, foot, high, seed=0, looks=('@spray_a', '@spray_b'), lean=(0, 0), sprays=9, bark='bark'):
    """A small tree on somebody's back."""
    rnd, foot = np.random.RandomState(seed), V(foot, float)
    top = foot + (lean[0], high * .62, lean[1])
    m.root(name, [foot - (0, 1, 0), foot + (lean[0] * .2, high * .3, lean[1] * .5), top], high * .055, high * .025, bark, 5)
    for i in range(sprays):
        a = i * 2.4 + seed
        y = 1 - 1.7 * (i + .5) / sprays
        d = V((math.cos(a) * math.sqrt(max(0, 1 - y * y)), y, math.sin(a) * math.sqrt(max(0, 1 - y * y))))
        look = looks[i % len(looks)]
        m.panel(f'{name}l{i}', top + (0, high * .12, 0) + d * high * .21, (rnd.rand() - .5, 1, rnd.rand() - .5), unit(d + (0, .35, 0)), high * .5, high * .5, look, look)


# ------------------------------------------------------------------ the pillar

WIDE, HIGH = 64.0, 480.0                                               # half as wide, as high


def _rubble(p, r):
    """It comes down inward and lies in a mound."""
    a, far = math.atan2(p[0], p[2]) + (r[2] - .5) * 1.1, 20 + 190 * r[0] ** 1.3
    return math.sin(a) * far, 6 + max(0, 70 - .42 * far) * r[1], math.cos(a) * far


def _torn(a):
    """How high the pillar still is, so far round it: broken off slanting, in steps."""
    return HIGH - 26 + 30 * math.sin(a + .6) + 15 * math.sin(3 * a + 1.2) + 9 * math.sin(7 * a)


def _pillar(m):
    segs, u = 24, lambda c: c / 24
    ring = lambda r, y: [V((-math.sin(a) * r, y(a) if callable(y) else y, -math.cos(a) * r)) for a in np.arange(segs) * TAU / segs]
    lathe(m, 'plinth', [(WIDE * 1.36, 20), (WIDE * 1.42, 14), (WIDE * 1.42, 2)], 'marble', 12, cx=0, cz=0)
    m.skin('swell', [ring(WIDE * 1.06, 50), ring(WIDE * 1.3, 43), ring(WIDE * 1.36, 34), ring(WIDE * 1.2, 26)][0:4], lambda r, c: ('@pillar_flutes', c / 8 % 1, r / 3, c / 8 % 1 + .125, (r + 1) / 3), lap=1.04)
    m.skin('frieze', [ring(WIDE * 1.17, 82), ring(WIDE * 1.13, 50)], lambda r, c: ('@pillar_frieze', (c % 8) / 8, 0, (c % 8 + 1) / 8, 1), lap=1.03)
    lathe(m, 'fillet', [(WIDE * 1.2, 87), (WIDE * 1.2, 81)], 'marble', 12)
    top = 86.0
    drums = 5
    for d in range(drums):                                             # drums of stone, one on another, each a little moved
        a0, y0, y1 = d * 1.7, top + (HIGH - 26 - top) * d / drums, top + (HIGH - 26 - top) * (d + 1) / drums
        off = V((math.sin(a0), 0, math.cos(a0))) * (1.6 if d else 0)
        r = lambda y: WIDE * (1.06 - .14 * ((y - top) / (HIGH - top)) ** 1.5)
        last = d == drums - 1
        rows = [ring(r(y1) - (0 if last else 1.6), _torn if last else y1), ring(r(y1) + .4, (lambda a: min(_torn(a) - 6, y1 - 34)) if last else y1 - 4), ring(r(y0), y0 + 4), ring(r(y0) - 1.6, y0)]
        v = [0, .12, .92, 1]
        m.skin(f'drum{d}', [[p + off for p in row] for row in rows], lambda i, c, d=d: ('@pillar_flutes', ((c + 5 * d) % 24) / 24, v[i], ((c + 5 * d) % 24 + 1) / 24, v[i + 1]), lap=1.03, lap_h=1.01)
    rnd = np.random.RandomState(5)
    inner = [V((-math.sin(a) * WIDE * .5, _torn(a) - 22, -math.cos(a) * WIDE * .5)) for a in np.arange(12) * TAU / 12]
    outer = [V((-math.sin(a) * WIDE * .93, _torn(a) + .5, -math.cos(a) * WIDE * .93)) for a in np.arange(12) * TAU / 12]
    m.skin('break', [inner, outer], 'marble', lap=1.08, lap_h=1.1, flip=True)
    for i in range(16):                                                # splinters that stand up at the break
        a = TAU * i / 16 + rnd.rand() * .2
        p = V((-math.sin(a), 0, -math.cos(a)))
        k = .62 + .3 * rnd.rand()
        rock(m, f'tooth{i}', p * WIDE * k + (0, _torn(a) - 6 + 6 * rnd.rand(), 0), (6 + 4 * rnd.rand(), 11 + 13 * rnd.rand(), 5 + 3 * rnd.rand()), 'marble', 5, 2, i, .5, (rnd.rand() * 24 - 12, rnd.rand() * 90, rnd.rand() * 24 - 12), .2, cap='marble')
    for i in range(9):                                                 # pieces of it that have not fallen: they hang where they broke off
        a = i * 2.4
        p = V((math.sin(a) * WIDE * (.7 + .5 * rnd.rand()), HIGH + 14 + 46 * rnd.rand(), math.cos(a) * WIDE * (.7 + .5 * rnd.rand())))
        rock(m, f'adrift{i}', p, V((7, 5, 6)) * (.6 + rnd.rand()), 'marble', 6, 2, 40 + i, .5, tuple(rnd.rand(3) * 90), .2, cap='marble')
    for i in range(7):                                                 # roots hold it, as they hold everything of this pathway
        a, turn, long = TAU * i / 7 + .3, (-1) ** i * (1.1 + .7 * rnd.rand()), 160 + 190 * rnd.rand()
        pts = []
        for t in np.linspace(0, 1, 8):
            y = _torn(a) + 4 - long * t if i % 2 else 8 + long * t
            r = WIDE * (1.44 - .4 * min(1, t * 2.2) if not i % 2 else .98 + .1 * t) + 3
            q = a + turn * t + .12 * math.sin(t * 9 + i)
            pts.append(V((math.sin(q) * r, y, math.cos(q) * r)))
        m.root(f'root{i}', pts, 7.5 - (i % 2) * 2, 1.0, '@oak_hide', 6)
        for k in (2, 4, 6):
            d = unit(pts[k] * (1, 0, 1))
            side = np.cross(d, (0, 1, 0))
            m.leaf(f'ivy{i}{k}', pts[k], pts[k] + side * 13 * (-1) ** k + (0, -9, 0) + d * 5, 13, d, '@leaf_ivy', bend=1, parts=1)
    for i in range(10):
        a = TAU * i / 10 + .2
        with m.turned(facing((math.sin(a) * WIDE * 1.3, 18, math.cos(a) * WIDE * 1.3), (math.sin(a) * .6, 1, math.cos(a) * .6), i * 40)):
            ball(m, f'moss{i}', (0, 0, 0), 12 + 8 * rnd.rand(), '@oak_moss', 6, 2, .3, i, .4)


@highest
@apart(_rubble, chunk=26, size=.9, tumble=80)
def pillar():
    m = Thing('a pillar that held up the sky, broken off')
    _pillar(m)
    return m


@highest
@apart(_rubble, chunk=26, size=.3, tumble=80)
def pillar_night():
    m = Thing('the sky that is in it')
    lid(m, 'heart', (0, HIGH - 46, 0), WIDE * .72, '@pillar_heart', segs=12)
    rnd = np.random.RandomState(9)
    for i in range(7):                                                 # it runs over: stars go up out of it
        a = i * 2.4
        p = V((math.sin(a) * WIDE * .38 * rnd.rand() ** .5, HIGH - 30 + 60 * i / 7, math.cos(a) * WIDE * .38 * rnd.rand() ** .5))
        for n in ((0, 0, 1), (1, 0, 0)):
            m.panel(f'star{i}{n[0]}', p, (0, 1, 0), n, 17 - i, 17 - i, '@star', '@star')
    return m


@highest
def ground_cracks():
    """Lies on the ground, 4 blocks wide. .scale"""
    m = Thing('the ground where something came down')
    m.panel('cracks', (0, .3, 0), (0, 0, -1), (0, 1, 0), 64, 64, '@crack_ground', '@crack_ground')
    return m


@highest
def slab_up():
    """Ground that has been thrown up: seven slabs of it lean outward in a ring of 2 blocks. Frames 0 lies flat, 1 stands up."""
    def build(m, f):
        rnd = np.random.RandomState(3)
        for i in range(9):
            a = TAU * i / 9 + rnd.rand() * .3
            d, up = V((math.sin(a), 0, math.cos(a))), (28 + 34 * rnd.rand()) * f
            size = 5 + 4 * rnd.rand()
            with m.turned(facing(d * (24 + 5 * rnd.rand()) + (0, -2.5 + 5 * f, 0), unit(d * math.sin(math.radians(up)) * -1 + V((0, math.cos(math.radians(up)), 0))), rnd.rand() * 60)):
                rock(m, f'slab{i}', (0, 0, 0), (size, 2.4, size * .8), '@sod_hide', 6, 2, i, .5, (0, 0, 0), .16, v0=0, cap='turf', under='soil')
    return frames('the ground, thrown up', 2, build)


# ------------------------------------------------------------------ five giants

def _stride(g):
    """What a giant does in frame g of those it is built with: how its feet are, how its arms are, how it bends."""
    walks = 1 <= g <= 5
    q = (g - 1) * TAU / 4 if walks else 0
    up, swing, down = g == 6, g == 7, g == 8

    def foot(s, long, high):
        if not walks:
            return 0.0, 0.0
        p = q + (0 if s > 0 else math.pi)
        return long * math.cos(p), high * max(0.0, -math.sin(p))       # forward, up
    lean = 11 if up else -14 if swing else -32 if down else -3 if walks else 0
    return dict(foot=foot, walks=walks, q=q, lean=lean, up=up, swing=swing, down=down, sway=math.sin(q) * walks, low=1.6 * abs(math.cos(q)) * walks + (7 if down else 0),
                arm=lambda s: -math.cos(q + (0 if s > 0 else math.pi)) * walks)


def giant(kind, goes, chunk=9, size=.92, tumble=80):
    """A giant and, by the name of its pieces (lit_), what shines in it: two models with the same frames."""
    def made(build):
        def both(lit):
            def one():
                out = frames(f'a giant of {kind}' + (', what shines in it' if lit else ''), 10, lambda m, g: build(m, _stride(g), g))
                for m in out:
                    m.elements = [e for e in m.elements if e[0].startswith('lit_') == lit]
                return out
            return one
        named(f'giant_{kind}', apart(goes, chunk, size, tumble)(both(False)), highest)
        named(f'giant_{kind}_light', apart(goes, chunk, size, tumble)(both(True)), highest)
        return build
    return made


def _mound(p, r):
    a, far = math.atan2(p[0], p[2]) + (r[2] - .5) * 1.8, 4 + 36 * r[0] ** .8
    return math.sin(a) * far, 1.5 + (17 - .42 * far) * r[1], math.cos(a) * far


def _hands(w, s, rest, side=1.0, wide=24.0, high=64.0, reach=30.0):
    """Where a hand is: hanging, swinging, up, on its way, on the ground before it."""
    if w['up']:
        return V((s * wide * .62, high + 28, 9))
    if w['swing']:
        return V((s * wide * .6, high - 2, -reach - 4))
    if w['down']:
        return V((s * wide * .42, 7, -reach + 1))
    k = w['arm'](s)
    return V(rest, float) * (s, 1, 1) + V((0, abs(k) * 2.0, -10.5 * k))


@giant('stone', _mound)
def _stone(m, w, g):
    hips = V((0, 33 - w['low'], 0))
    for s in (-1, 1):                                                  # two uprights
        ahead, lift = w['foot'](s, 11, 7)
        foot = V((s * 9.5, 4.4 + lift, 1.5 - ahead))
        knee = joint(hips + (s * 8.5, 0, 0), foot, 15.5, 15.5, (0, 0, -1))
        rock(m, f'foot{s}', foot + (0, 0, -2), (7.6, 4.6, 10), '@menhir', 7, 2, 11 + s, .5, (0, 4 * s, 0), .12)
        limb_rock(m, f'shin{s}', knee, foot + (0, 1, 0), 7.2, 14 + s)
        limb_rock(m, f'thigh{s}', hips + (s * 8.5, 1, 0), knee, 7.6, 17 + s)
        ball(m, f'lit_knee{s}', knee, 4.6, 'light', 6, 3)
    with m.turned(place((w['sway'] * 1.2, -w['low'], 0), x=w['lean'], z=w['sway'] * 3, y=w['sway'] * 7, about=(0, 34, 0))):
        rock(m, 'hips', (0, 35.5, 0), (14.5, 6.0, 9.6), '@menhir', 8, 2, 21, .45, (0, 5, 3), .08)
        ball(m, 'lit_waist', (0, 42, 0), 8.6, 'light', 8, 3, .1, 2, .7)
        rock(m, 'chest', (0, 52.5, .5), (17.5, 10.2, 12.4), '@menhir', 9, 4, 24, .5, (2, -6, -2), .09)
        rock(m, 'lintel', (0, 66.4, 1.0), (28.5, 5.6, 9.8), '@menhir', 8, 2, 27, .36, (0, 2, 4), .07)
        rock(m, 'lintel2', (5, 73.4, 5.4), (15, 3.4, 7), '@menhir', 7, 2, 28, .4, (0, -9, -5), .1)
        m.panel('carved', (0, 53, -12.7), (.05, 1, 0), (0, 0, -1), 19, 19, '@spiral_cut')
        for s in (-1, 1):
            m.panel(f'carved{s}', (s * 20.5, 67.2 + s * 1.4, -9.0), (.07, 1, 0), (0, 0, -1), 9.5, 9.5, '@spiral_cut')
        m.panel('carvedb', (0, 53, 13.4), (0, 1, 0), (0, 0, 1), 19, 19, '@spiral_cut')
        rock(m, 'head', (0, 71.5, -11.4), (8.0, 12.0, 6.4), '@menhir', 7, 3, 30, .5, (-2, 0, -2), .06)
        face_on(m, 'face', (0, 71.8, -18.4), 15.6, 21.6, '@menhir_face', 1.8, 1.0)
        for s in (-1, 1):
            m.panel(f'lit_eye{s}', (s * 3.35, 73.0, -18.95), (0, 1, 0), (0, 0, -1), 4.6, 3.4, '@lit_hole', None)
        for i, (x, z, r) in enumerate(((-19, 0, 6.4), (-9, 4, 5.2), (13, -2, 5.6), (24, 2, 4.8))):          # what has settled on it
            with m.turned(facing((x, 71.4 + .07 * x + (5 if x == 13 else 0), z), (.1, 1, .05), i * 70)):
                ball(m, f'moss{i}', (0, 0, 0), r, '@oak_moss', 7, 2, .3, i, .42)
        for i, (x, z) in enumerate(((-23, 3), (-14, -3), (-4, 6), (20, 3), (25, -2))):
            tuft(m, f'grass{i}', (x, 71 + .07 * x + (4 if 0 < x < 20 else 0), z), 7.5, 7 + i % 3, i * 37)
        young_tree(m, 'tree', (-17.5, 71, 2), 25, 4, ('@spray_a', '@spray_c'), (-2.5, 1.5), 9)
        for i, x in enumerate((-22, 9, 20)):                           # ivy hangs from the lintel
            for k in range(3):
                m.leaf(f'ivy{i}{k}', (x + (k % 2) * 2, 63.6 - k * 4.2 + .07 * x, -9.4), (x + (k % 2) * 4 - 1, 58.2 - k * 4.2 + .07 * x, -10.8), 5.4, (0, .1, -1), '@leaf_ivy', parts=1)
        for s in (-1, 1):
            _stone_arm(m, w, s)
    for i in range(4):                                                 # small stones that go with it and touch nothing
        a = i * TAU / 4 + g * .35
        rock(m, f'pebble{i}', (math.sin(a) * 27, 46 + 6 * math.sin(i * 2 + g * .8), math.cos(a) * 21), (2.6, 2.0, 2.3), '@menhir', 5, 2, 60 + i, .6, (g * 25, i * 40, 0), .2)


def _back(w):
    """Undoes how the upper body is turned, for a place that is fixed in the world."""
    return np.linalg.inv(place((w['sway'] * 1.2, -w['low'], 0), x=w['lean'], z=w['sway'] * 3, y=w['sway'] * 7, about=(0, 34, 0)))


def _seen(w, p):
    q = _back(w) @ V((*p, 1.0))
    return V(q[:3])


def _stone_arm(m, w, s):
    hand = _seen(w, _hands(w, s, (29.5, 23, -4), wide=27, high=64, reach=31)) if g_strikes(w) else _hands(w, s, (29.5, 23, -4))
    sh = V((s * 25.0, 62.0 + s * 1.6, 0))
    el = joint(sh, hand, 18, 19, (s * .55, -.3, 1) if not w['up'] else (s, 0, -.3))
    ball(m, f'lit_shoulder{s}', sh, 4.6, 'light', 6, 3)
    limb_rock(m, f'upper{s}', sh, el, 6.4, 41 + s)
    ball(m, f'lit_elbow{s}', el, 4.4, 'light', 6, 3)
    limb_rock(m, f'lower{s}', el, el + (hand - el) * .78, 7.8, 45 + s)
    rock(m, f'fist{s}', hand, (7.6, 7.2, 8.2), '@menhir', 7, 3, 49 + s, .45, (0, 20 * s, 0), .12)


def g_strikes(w):
    return w['up'] or w['swing'] or w['down']


def limb_rock(m, name, a, b, r, seed, look='@menhir', cap='granite', wide=48.0, high=40.0, segs=7):
    """A long stone from a to b."""
    a, b = V(a, float), V(b, float)
    with m.turned(facing((a + b) / 2, a - b)):
        rock(m, name, (0, 0, 0), (r, float(np.linalg.norm(b - a)) / 2 * .96, r * 1.06), look, segs, 3, seed, .5, (0, 0, 0), .11, cap=cap, wide=wide, high=high)


# ------------------------------------------------------------------ of earth

def _hill(m, name, rows, look='@sod_hide', segs=11, seed=1, dent=.07, wide=72.0, high=48.0):
    """A body of soil: rows (y, half width, half depth, how far forward), grass over its upper edge."""
    rnd, grid = np.random.RandomState(seed), []
    for y, rx, rz, z in rows:
        grid.append([V((-math.sin(a) * rx, y, z - math.cos(a) * rz)) * V((1, 1, 1)) + V((-math.sin(a), 0, -math.cos(a))) * (rnd.rand() - .5) * 2 * dent * rx for a in np.arange(segs) * TAU / segs])
    n = len(rows) - 1
    m.skin(name, grid, (lambda r, c: (look, c / segs, r / n, (c + 1) / segs, (r + 1) / n)) if look[0] == '@' else look, lap=1.05, lap_h=1.04)


@giant('earth', _mound)
def _earth(m, w, g):
    hips = V((0, 24 - w['low'], 2))
    for s in (-1, 1):
        ahead, lift = w['foot'](s, 9, 6)
        foot = V((s * 14, 3 + lift, 2 - ahead))
        knee = joint(hips + (s * 11, 0, 0), foot, 11, 11, (s * .4, 0, -1))
        m.tube(f'leg{s}', through([hips + (s * 11, 6, 0), knee, foot + (0, 1, 0)], 4), lambda t: 10.5 - 1.6 * math.sin(t * math.pi) + 1.0 * t, '@sod_hide', 9)
        ball(m, f'foot{s}', foot + (0, -.4, -2), 10.4, '@sod_hide', 9, 3, .1, 5 + s, .42)
        for k in range(4):                                             # toes are roots
            a = (k - 1.5) * .5
            d = V((math.sin(a), 0, -math.cos(a)))
            m.root(f'toe{s}{k}', [foot + d * 7 + (0, .6, -2), foot + d * 12 + (0, .4, -2), foot + d * 16 + (0, -2.4, -2)], 2.3, .5, '@root_skin', 5)
    with m.turned(place((w['sway'] * 1.6, -w['low'], 0), x=w['lean'] * .72, z=w['sway'] * 4, y=w['sway'] * 6, about=(0, 26, 0))):
        _hill(m, 'belly', [(50, 26, 20, 1), (40, 25.5, 20.5, -.5), (30, 22, 18, 0), (20, 15, 13, 1)], seed=2)
        _hill(m, 'back', [(66, 24.5, 19.5, 6), (58, 28, 22, 4), (50, 28.5, 23, 2.5), (42, 26.5, 21.5, 1.5)], seed=3)
        _hill(m, 'mantle', [(81, 9, 8, 10), (77.5, 17, 14, 9), (71, 23.5, 18.8, 7.4), (63.6, 27.4, 21.8, 5.4)], 'turf', seed=4)
        lid(m, 'top', (0, 81, 10), 10.6, 'turf', segs=8)
        ball(m, 'headhill', (0, 53, -23), 15.2, '@sod_hide', 10, 4, .08, 9, .86)          # its head hangs before its breast
        with m.turned(facing((0, 63.0, -23.5), (0, 1, -.15), 0)):
            ball(m, 'brow', (0, 0, 0), 15.4, 'turf', 9, 2, .18, 11, .32)
        face_on(m, 'face', (0, 52.8, -39.0), 25.5, 20, '@sod_face', 6.0, 0, 4, 3)
        for s in (-1, 1):
            m.panel(f'lit_eye{s}', (s * 5.4, 54.3, -39.3), (0, 1, 0), (s * .2, 0, -1), 4.0, 4.0, '@lit_hole', None)
        rnd = np.random.RandomState(12)
        for i in range(22):                                            # a meadow on its back and over its brow
            a, y = i * 2.4, 62 + 18 * ((i * .618) % 1)
            k = float(np.interp(y, (50, 63, 71, 77, 81), (28.5, 27.4, 23.5, 17, 9)))
            p = V((math.sin(a) * k * .96, y, 5 + math.cos(a) * k * .8))
            tuft(m, f'meadow{i}', p, 10 + 3 * rnd.rand(), 7.5 + 4 * rnd.rand(), i * 50)
        for i in range(6):
            a = (i - 2.5) * .42
            tuft(m, f'fringe{i}', (math.sin(a) * 15, 62.4, -23.5 - math.cos(a) * 14), 9, 6.0, math.degrees(a), -.25)
        young_tree(m, 'tree_a', (-9, 78, 12), 26, 3, ('@spray_b', '@spray_a'), (-3, 2), 10)
        young_tree(m, 'tree_b', (13, 76, 15), 18, 5, ('@spray_c', '@spray_a'), (3, 1), 8, 'wood')
        rock(m, 'stone', (14, 79, 2), (5, 7.5, 4.4), '@menhir', 6, 3, 8, .5, (6, 20, -14), .16)
        rock(m, 'stone2', (-22, 70, 1), (5, 4.2, 5), '@menhir', 6, 2, 9, .5, (0, 20, 24), .16)
        for i, (x, y, z) in enumerate(((2, 80, 3), (-13, 77, 0), (7, 73, -11))):
            with m.turned(facing((x, y, z), (0, 1, 0), i * 40)):
                m.petals(f'flower{i}', (0, 2, 0), (0, 1, -.2), 4.2, 6, ('@petal_poppy', '@petal_white', '@petal_spring')[i], .7, seed=i, parts=1)
        for s in (-1, 1):
            hand = _seen_low(w, _hands(w, s, (33, 13, -10), 1, 30, 56, 38)) if g_strikes(w) else _hands(w, s, (33, 13, -10))
            sh = V((s * 24, 55, -2))
            el = joint(sh, hand, 24, 25, (s, -.1, .6))
            m.tube(f'arm{s}', through([sh, (sh + el) / 2 + (s * 1, .6, 0), el], 4), lambda t: 9.6 - 2.6 * t, '@sod_hide', 8)
            m.tube(f'fore{s}', through([el, (el + hand) / 2, hand], 4), lambda t: 6.6 + 3.4 * math.sin(t * 2.2), '@sod_hide', 8)
            with m.turned(facing(sh + (s * 2, 7.0, 0), (s * .3, 1, 0), 0)):
                ball(m, f'cap{s}', (0, 0, 0), 9.6, 'turf', 8, 2, .16, 13 + s, .36)
            tuft(m, f'tuft{s}', sh + (s * 3, 9, 0), 11, 9, 20 * s)
            ball(m, f'palm{s}', hand, 8.4, '@sod_hide', 8, 3, .12, 15 + s, .8)
            way = unit(hand - el)
            side = unit(np.cross(way, (0, 0, 1) if abs(way[2]) < .8 else (0, 1, 0)))
            across = np.cross(way, side)
            for k in range(5):                                         # and its fingers are roots
                a = (k - 2) * .55
                d = unit(side * math.sin(a) - across * math.cos(a) * .5 + way * .9)
                p = hand + d * 6
                m.root(f'finger{s}{k}', [p, p + d * 6 - across * 1.5, p + d * 9 + way * 4 + across * 1.0], 2.5, .45, '@root_skin', 5)


def _seen_low(w, p):
    q = np.linalg.inv(place((w['sway'] * 1.6, -w['low'], 0), x=w['lean'] * .72, z=w['sway'] * 4, y=w['sway'] * 6, about=(0, 26, 0))) @ V((*p, 1.0))
    return V(q[:3])


# ------------------------------------------------------------------ of metal

def _block(m, name, c, r, look, turn=(0, 0, 0), bevel=.0):
    """A block of iron: r its three half sizes."""
    with m.turned(place(tuple(c), x=turn[0], y=turn[1], z=turn[2], about=(0, 0, 0))):
        m.slab(name, (0, r[1], 0), (0, -r[1], 0), 2 * r[0], 2 * r[2], (0, 0, -1), look)


def _anvil(m, name, c, s, size=1.0):
    """A shoulder: an anvil, its horn outward."""
    c = V(c, float)
    k = size
    _block(m, name + 'top', c + (s * 1 * k, 5 * k, 0), (10 * k, 3.2 * k, 6.4 * k), 'iron_worn')
    _block(m, name + 'face', c + (s * 1 * k, 8.6 * k, 0), (9 * k, .7 * k, 5.6 * k), 'steel')
    m.tube(name + 'horn', [c + (s * 10.6 * k, 5 * k, 0), c + (s * 15 * k, 5.8 * k, 0), c + (s * 20 * k, 7.6 * k, 0), c + (s * 23 * k, 9.4 * k, 0)], lambda t: (4.4 * (1 - t) ** .6 + .3) * k, 'iron_worn', 8, up=(.1, 1, .2), squash=.8)
    _block(m, name + 'waist', c + (0, 0, 0), (6 * k, 3.4 * k, 4.6 * k), 'iron_black')
    _block(m, name + 'foot', c + (0, -4.2 * k, 0), (8.6 * k, 1.8 * k, 6.6 * k), 'iron_worn')


def _plates(m, name, pts, radii, look='@iron_hide', segs=9, wide=64.0, high=54.0):
    """A limb in riveted iron: overlapping cuffs, each a little wider than the next."""
    for i in range(len(pts) - 1):
        a, b = V(pts[i], float), V(pts[i + 1], float)
        r0, r1 = radii[i]
        with m.turned(facing(b, a - b)):
            l = float(np.linalg.norm(a - b))
            u, v = .19 * i % .6, .23 * i % .5
            lathe(m, f'{name}{i}', [(r1 * 1.0, l * 1.03), (r0, -l * .02)], lambda r, c: (look, u + .4 * c / segs, v, u + .4 * (c + 1) / segs, v + .3), segs)
            lathe(m, f'{name}r{i}', [(r0 * 1.06, l * .1), (r0 * 1.06, -l * .06)], 'iron_worn', segs)


@giant('metal', lambda p, r: _mound(p, r), 11, .95)
def _metal(m, w, g):
    hips = V((0, 35 - w['low'], 0))
    for s in (-1, 1):
        ahead, lift = w['foot'](s, 11, 7)
        foot = V((s * 9.5, 5 + lift, 0 - ahead))
        top = hips + (s * 8.5, 0, 0)
        knee = joint(top, foot, 16, 15.6, (0, 0, -1))
        _plates(m, f'thigh{s}', [top, lerp(top, knee, .5), knee], [(8.2, 7.2), (7.2, 6.2)])
        ball(m, f'lit_knee{s}', knee, 4.8, 'molten', 7, 3)
        with m.turned(facing(knee + (0, 0, -5.4), (0, 0, -1), 0)):
            lathe(m, f'kneecap{s}', [(2.0, 2.2), (4.6, .8), (5.2, -1.6)], 'iron_worn', 8)
        _plates(m, f'shin{s}', [lerp(knee, foot, .12), lerp(knee, foot, .55), foot], [(7.6, 6.0), (9.4, 7.2)])
        _block(m, f'sole{s}', foot + (0, -2.8, -3), (7.8, 2.4, 12), 'iron_worn')
        _block(m, f'toe{s}', foot + (0, -.2, -8.6), (6.6, 2.6, 5.4), 'iron_black', (14, 0, 0))
        for k in (-1, 1):
            m.fang(f'heel{s}{k}', foot + (k * 5, -3.4, 8), (k * .4, -.2, 1), 5, 3, '@thorn_iron')
    with m.turned(place((w['sway'] * 1.0, -w['low'], 0), x=w['lean'], z=w['sway'] * 2.4, y=w['sway'] * 8, about=(0, 35, 0))):
        for i in range(8):                                             # a skirt of plates
            a = i * TAU / 8
            d = V((math.sin(a), 0, -math.cos(a)))
            m.slab(f'skirt{i}', V((0, 40, 0)) + d * (11, 0, 8.6), V((0, 27 + 2 * (i % 2), 0)) + d * (15.5, 0, 13), 11, 1.6, d, ('@iron_hide', .25 * (i % 4), 0, .25 * (i % 4) + .25, .5), edge='iron_worn')
        lathe(m, 'belt', [(12.8, 42.6), (13.4, 38.0)], 'steel_dark', 10, squash=.8)
        with m.turned(facing((0, 40.4, -11), (0, 0, -1), 0)):
            lathe(m, 'buckle', [(2.4, 1.8), (4.8, 1.0), (5.2, -.4)], 'gold', 8)
        lathe(m, 'lit_waist', [(9.4, 47.4), (9.4, 42)], 'molten', 10, squash=.8)
        rows = [(68.5, 8, 7), (66.5, 15.5, 11), (60, 19, 14.4), (53, 16.4, 13), (47, 11.4, 9.8)]
        segs = 12
        grid = [[V((-math.sin(a) * rx, y, -math.cos(a) * rz)) for a in np.arange(segs) * TAU / segs] for y, rx, rz in rows]
        m.skin('chest', grid, lambda r, c: ('@iron_hide', c / segs, r / 4, (c + 1) / segs, (r + 1) / 4), lap=1.04)
        lid(m, 'collar', (0, 68.4, 0), 8.2, 'iron_black', segs=10)
        m.slab('keel', (0, 66, -12.6), (0, 47, -11.4), 2.4, 3.4, (0, .1, -1), 'iron_worn')                # a ridge down its breast
        for i in range(5):                                             # a grate in its chest, fire behind it
            for s in (-1, 1):
                m.panel(f'lit_grate{i}{s}', (s * (4.5 + 2.2 * i) * .82, 57.6 - .3 * i, -14.9 + .42 * i ** 1.4 * .9), (0, 1, 0), (s * .16 * i, 0, -1), 1.05, 8.6 - .9 * i, 'molten', None)
        for s in (-1, 1):                                              # it has a chimney on each side of its back
            p = V((s * 7.5, 60, 12))
            with m.turned(facing(p, (s * .12, 1, .28), 0)):
                lathe(m, f'chimney{s}', [(3.4, 27), (2.7, 25.6), (2.7, 3), (3.6, 0)], 'iron_black', 8)
                lathe(m, f'band{s}', [(3.3, 14), (3.3, 12)], 'gold', 8)
                lid(m, f'lit_flue{s}', (0, 26.8, 0), 2.7, 'molten', segs=8)
            _anvil(m, f'anvil{s}', (s * 22.5, 66.5, 0), s, .92)
        with m.turned(place((0, 0, 0), x=-.4 * w['lean'], about=(0, 70, -2))):
            lathe(m, 'gorget', [(6.6, 73.5), (9.0, 69), (10.4, 66.8)], 'iron_worn', 10)
            lathe(m, 'helm', [(2.0, 91.4), (6.0, 88.6), (8.4, 83), (8.6, 74), (7.4, 70)], lambda r, c: ('@iron_hide', c / 10 * .8, r / 8, (c + 1) / 10 * .8, (r + 1) / 8), 10, cz=-2)
            lid(m, 'crown', (0, 91.4, -2), 2.2, 'iron_worn', segs=8)
            face_on(m, 'face', (0, 79, -11.6), 15.6, 18.6, '@iron_face', 4.4, 0, 4, 2)
            for s in (-1, 1):
                m.panel(f'lit_eye{s}', (s * 3.3, 81.6, -11.9 + .5), (0, 1, 0), (s * .24, 0, -1), 5.0, 1.9, 'molten', None)
                m.slab(f'brow{s}', (s * .4, 83.0, -12.6), (s * 7.6, 85.6, -8.6), 1.8, 1.4, (0, 0, -1), 'gold')
            for i in range(6):                                         # a crest like a saw
                t = i / 5
                m.panel(f'crest{i}', (0, 88.5 + 4.2 * math.sin(t * 2.4 + .4), -8 + 13 * t), (0, 1, .5 * (t - .4)), (1, 0, 0), 4.4, 7.0, '@thorn_iron', '@thorn_iron')
        for s in (-1, 1):
            hand = _seen(w, _hands(w, s, (31, 21, -5), 1, 28, 66, 33)) if g_strikes(w) else _hands(w, s, (31, 21, -5))
            sh = V((s * 24, 62.0, 0))
            el = joint(sh, hand, 19, 20, (s * .5, -.2, 1) if not w['up'] else (s, 0, -.3))
            _plates(m, f'arm{s}', [sh, lerp(sh, el, .55), el], [(6.4, 5.8), (5.8, 5.0)])
            ball(m, f'lit_elbow{s}', el, 4.7, 'molten', 7, 3)
            fore = lerp(el, hand, .72)
            _plates(m, f'fore{s}', [lerp(el, hand, .1), lerp(el, hand, .5), fore], [(6.4, 5.0), (7.6, 6.0)])
            way = unit(hand - el)
            with m.turned(facing(hand, -way, 0)):                      # hammers for fists
                _block(m, f'hammer{s}', (0, -1.6, -1), (7.4, 6.4, 9.0), 'iron_worn')
                for e in (-1, 1):
                    _block(m, f'hoop{s}{e}', (0, -1.6, -1 + e * 6.6), (8.1, 7.1, 1.6), 'iron_black')
                    m.panel(f'head{s}{e}', (0, -1.6, -1 + e * 9.15), (0, 1, 0), (0, 0, e), 14, 12, 'steel')


# ------------------------------------------------------------------ of ice

def _shatter(p, r):
    a, far = math.atan2(p[0], p[2]) + (r[2] - .5) * 1.2, 8 + 52 * r[0] ** .9
    return math.sin(a) * far, 1.5 + 6 * r[1] ** 3, math.cos(a) * far


@giant('ice', _shatter, 7, .9, 100)
def _ice(m, w, g):
    hips = V((0, 40 - w['low'] * .8, 0))
    for s in (-1, 1):                                                  # it walks on points
        ahead, lift = w['foot'](s, 12, 8)
        foot = V((s * 8, .4 + lift, 1 - ahead))
        top = hips + (s * 5.5, 0, 0)
        knee = joint(top, foot, 20, 23, (s * .15, 0, -1))
        crystal(m, f'thigh{s}', top + (0, 5, 0), knee + (0, -2, 0), 5.0, seed=3 + s)
        crystal(m, f'knee{s}', knee + (0, -4, 1), knee + (s * 2, 7, -8), 3.2, seed=5 + s)
        crystal(m, f'shin{s}', knee + (0, 4, 0), foot, 4.7, tip=.62, seed=7 + s)
        for k in range(3):
            a = (k - 1) * .8
            crystal(m, f'spur{s}{k}', lerp(knee, foot, .62) + (0, 0, 1), lerp(knee, foot, .30 + .1 * k) + (math.sin(a) * 6, 0, math.cos(a) * 9), 1.5, 'rime', 5, seed=k)
    with m.turned(place((w['sway'] * 1.0, -w['low'] * .8, 0), x=w['lean'] * .95, z=w['sway'] * 3, y=w['sway'] * 10, about=(0, 40, 0))):
        crystal(m, 'waist', (0, 52, 0), (0, 32, 0), 7.0, tip=.5, seed=11)
        crystal(m, 'core', (0, 74, .5), (0, 40, -.5), 14.4, segs=8, tip=.62, tail=.62, seed=12)
        for i in range(7):                                             # its breast opens; something shines in there
            a = (i - 3) * .36
            crystal(m, f'rib{i}', (math.sin(a) * 13, 70 - 2 * abs(i - 3), -math.cos(a) * 9), (math.sin(a) * 9, 49 - 1.5 * abs(i - 3), -math.cos(a) * 15), 2.5, 'rime' if i % 2 else '@ice_hide', 5, .5, seed=20 + i)
        for n in ((0, 0, -1), (1, 0, 0)):
            m.panel(f'lit_core{n[0]}', (0, 60, -13 if n[2] else -9), (0, 1, 0), n, 26, 26, '@star', '@star')
        for s in (-1, 1):                                              # shoulders like a mountain ridge
            for i, (dx, dy, dz, l, r) in enumerate(((1, .75, 0, 27, 5.2), (.75, 1.2, .3, 24, 4.4), (1.2, .28, -.1, 23, 4.2), (.9, .8, .9, 20, 3.6), (.7, .9, -.7, 15, 3.0))):
                d = unit(V((s * dx, dy, dz)))
                crystal(m, f'ridge{s}{i}', V((s * 9, 66, 0)) + d * 1, V((s * 9, 66, 0)) + d * l, r, tip=.45, seed=30 + i + 5 * s)
        with m.turned(place((0, 0, 0), x=-.4 * w['lean'], about=(0, 72, -3))):
            crystal(m, 'neck', (0, 80, -3), (0, 66, -2), 3.8, seed=40)
            crystal(m, 'head', (0, 93, -4), (0, 69, -7.5), 7.6, segs=6, tip=.62, tail=.55, seed=41)
            for i in range(9):                                         # a crown of splinters
                a = (i - 4) * .42
                d = V((math.sin(a), 1.25 - .1 * abs(i - 4), .5 - .25 * abs(i - 4) * .5))
                crystal(m, f'crown{i}', V((math.sin(a) * 4.5, 85, -2)), V((math.sin(a) * 4.5, 85, -2)) + unit(d) * (21 - 2.4 * abs(i - 4)), 2.0, 'rime' if i % 2 else '@ice_hide', 5, .6, seed=50 + i)
            for s in (-1, 1):
                m.panel(f'lit_eye{s}', (s * 3.4, 80.4, -12.4), (s * .55, 1, .2), (s * .55, -.15, -1), 3.0, 6.4, '@lit_cold', None)
        for i in range(8):                                             # pieces of it that keep their distance
            a = i * TAU / 8 + g * .22
            p = V((math.sin(a) * 25, 45 + 4 * math.sin(i * 2.1 + g), math.cos(a) * 21))
            crystal(m, f'adrift{i}', p - (0, 4, 0), p + (0, 4.5, 0), 1.7, 'rime' if i % 3 else '@ice_hide', 5, .5, .5, seed=60 + i)
        for s in (-1, 1):
            hand = _seen_ice(w, _hands(w, s, (25, 17, -5), 1, 24, 70, 36)) if g_strikes(w) else _hands(w, s, (25, 17, -5))
            sh = V((s * 19, 66, 0))
            el = joint(sh, hand, 21, 31, (s * .6, -.1, 1) if not w['up'] else (s, 0, -.2))
            crystal(m, f'arm{s}', sh + unit(sh - el) * 5, el + unit(el - sh) * 1.5, 3.7, seed=70 + s)
            crystal(m, f'elbow{s}', el + unit(hand - el) * 5, el - unit(hand - el) * 9 + (s * 2, 0, 0), 3.0, 'rime', seed=72 + s)
            crystal(m, f'blade{s}', el - unit(hand - el) * 1, hand + unit(hand - el) * 6, 5.2, tip=.66, seed=74 + s)
            side = unit(np.cross(hand - el, (0, 0, 1) if abs(unit(hand - el)[2]) < .8 else (0, 1, 0)))
            for k in range(4):
                q = lerp(el, hand, .3 + .14 * k)
                crystal(m, f'edge{s}{k}', q, q + unit(side * s * 1.0 + unit(hand - el) * .9) * (9 - k), 1.4, 'rime', 5, .6, seed=80 + k)


def _seen_ice(w, p):
    q = np.linalg.inv(place((w['sway'] * 1.0, -w['low'] * .8, 0), x=w['lean'] * .95, z=w['sway'] * 3, y=w['sway'] * 10, about=(0, 40, 0))) @ V((*p, 1.0))
    return V(q[:3])


# ------------------------------------------------------------------ and of wood

def _fallen_tree(p, r):
    a, far = math.atan2(p[0], p[2]) + (r[2] - .5) * 1.4, 5 + 46 * r[0] ** .9
    return math.sin(a) * far, 1.5 + 11 * r[1] ** 2, math.cos(a) * far


def _bough(m, name, pts, r0, r1, segs=7, look='@oak_hide', power=.8, n=None):
    if n:
        pts = through(pts, n)
    share = min(.4, max(.1, (r0 + r1) * TAU / 2 / 110))
    count = len(pts) - 1
    m.tube(name, pts, lambda t: r0 + (r1 - r0) * t ** power, look, segs, up=(.13, 1, .31))


@giant('wood', _fallen_tree, 8, .95, 60)
def _wood(m, w, g):
    hips = V((0, 34 - w['low'], 0))
    q = w['q']
    for s in (-1, 1):                                                  # its legs are its roots, three wound round each other
        ahead, lift = w['foot'](s, 13, 9)
        foot = V((s * 12, 2.5 + lift, 1 - ahead))
        top = hips + (s * 6, 5, 0)
        knee = joint(top, foot, 20, 20, (s * .5, 0, -1))
        line = through([top, lerp(top, knee, .6), knee, lerp(knee, foot, .6), foot], 6)
        for k in range(3):
            wound = [p + V((math.cos(k * TAU / 3 + i * .65), 0, math.sin(k * TAU / 3 + i * .65))) * (4.2 - .25 * i) for i, p in enumerate(line)]
            m.root(f'leg{s}{k}', wound, 4.6, 3.2, '@oak_hide', 5)
        for k in range(6):                                             # and end in more of them
            a = k * TAU / 6 + .5
            d = V((math.sin(a), 0, -math.cos(a)))
            m.root(f'toe{s}{k}', [foot + d * 2 + (0, 2.5, 0), foot + d * 10 + (0, 2.0, 0), foot + d * 18 + (0, -1.8, 0)], 3.2, .6, '@oak_hide', 5)
    with m.turned(place((w['sway'] * 1.4, -w['low'], 0), x=w['lean'], z=w['sway'] * 4, y=w['sway'] * 7, about=(0, 34, 0))):
        trunk = [(67, 10.5, 10), (60, 12.4, 11.6), (50, 13.6, 12.6), (41, 13.2, 12.0), (33, 11.5, 10.5)]
        segs = 12
        grid = [[V((-math.sin(a) * rx * (1 + .07 * math.sin(3 * a + y)), y, -math.cos(a) * rz * (1 + .06 * math.sin(4 * a)))) for a in np.arange(segs) * TAU / segs] for y, rx, rz in trunk]
        m.skin('trunk', grid, lambda r, c: ('@oak_hide', c / segs * .62, .1 + r * .1, (c + 1) / segs * .62, .2 + r * .1), lap=1.05, lap_h=1.04)
        face_on(m, 'face', (0, 52, -14.4), 25, 23, '@walker_face', 5.4, 0, 5, 3)
        for s in (-1, 1):
            m.panel(f'lit_eye{s}', (s * 5.6, 54.6, -14.6), (0, 1, 0), (s * .3, 0, -1), 6.2, 4.4, '@glow_eye', None)
            m.root(f'brow{s}', [(s * 1.6, 57.6, -14.4), (s * 6, 60.4, -14.2), (s * 11.4, 60.2, -10.6), (s * 14, 63, -7)], 2.2, .8, '@oak_hide', 5)
        m.root('nose', [(0, 57, -13.8), (.5, 53, -16.6), (0, 50.4, -16.0)], 1.8, 1.4, '@oak_hide', 5)
        for i in range(5):                                             # a beard of moss
            x = (i - 2) * 4.2
            m.panel(f'beard{i}', (x, 40.5 - 1.6 * (2 - abs(i - 2)), -13.2 + abs(i - 2) * 1.0), (0, 1, .12), (.08 * (i - 2), .1, -1), 6.0, 14, '@pale_moss', '@pale_moss')
        for i, (a, up, far, r) in enumerate(((.7, 20, 18, 4.6), (2.2, 24, 16, 4.4), (3.7, 22, 19, 4.8), (5.3, 25, 15, 4.4))):     # its crown
            d = V((math.sin(a), 0, math.cos(a)))
            m.root(f'fork{i}', [(d[0] * 5, 62, d[2] * 5), (d[0] * far * .6, 62 + up * .6, d[2] * far * .6), (d[0] * far, 62 + up, d[2] * far)], r, 1.4, '@oak_hide', 6)
        rnd = np.random.RandomState(31)
        heart = V((0, 88, 1))
        for i in range(3):
            ball(m, f'dark{i}', heart + ((i - 1) * 12, 5 * (i == 1), (i % 2) * 3), 13, '@crown_dark', 7, 3, .16, i, .8)
        for i in range(58):
            y = 1 - 1.72 * (i + .5) / 58
            a = i * 2.39996
            d = V((math.cos(a) * math.sqrt(1 - y * y), y, math.sin(a) * math.sqrt(1 - y * y)))
            p = heart + d * (27, 18, 21) * (1 + .1 * math.sin(3 * a + 1)) * (.92 + .16 * rnd.rand()) + (0, .6 * math.sin(q * 2 + i), 0)
            m.panel(f'spray{i}', p, (rnd.rand() - .5, .9, rnd.rand() - .5), unit(d + V((rnd.rand() - .5, rnd.rand() * .5, rnd.rand() - .5)) * .8), 17 + 5 * rnd.rand(), 17 + 5 * rnd.rand(), *(('@spray_a', '@spray_b', '@spray_c')[i % 3],) * 2)
        for i in range(7):                                             # fruit of light in its leaves
            a = i * 2.4
            ball(m, f'lit_fruit{i}', heart + (math.sin(a) * 23, -9 + 5 * math.sin(i * 1.7), math.cos(a) * 18), 2.0, 'light', 6, 3)
        with m.turned(facing((14, 66, -8), (.2, 1, -.2), 0)):          # somebody lives there
            lathe(m, 'nest', [(5.4, 3.4), (5.0, .4), (2.4, -1.4)], '@wicker', 9)
            for i in range(3):
                egg(m, f'egg{i}', (2.0 * math.sin(i * 2.1), 2.6, 2.0 * math.cos(i * 2.1)), 1.7, (.2 * (i - 1), 1, .1))
        for s in (-1, 1):
            hand = _seen(w, _hands(w, s, (30, 24, -7), 1, 28, 66, 34)) if g_strikes(w) else _hands(w, s, (30, 24, -7))
            sh = V((s * 9, 62, 0))
            el = joint(sh, hand, 26, 26, (s * 1.0, .25, .5))
            m.root(f'arm{s}', through([sh, lerp(sh, el, .5) + (0, 1.6, 0), el, lerp(el, hand, .5) + (s * .8, 0, 0), hand], 7), 6.4, 3.6, '@oak_hide', 6, power=.7)
            for k in range(3):                                         # twigs with leaves at the elbow
                d = unit(V((s * (.7 + .3 * k), .9 - .5 * k, .5 - .5 * k)))
                m.root(f'twig{s}{k}', [el, el + d * 6 + (0, 1, 0), el + d * 12], 1.4, .3, '@oak_hide', 4)
                for e in range(2):
                    m.panel(f'twigleaf{s}{k}{e}', el + d * 12 + (0, e * 2, 0), (.2, 1, .3 * e), unit(V((s * (1 - e), .4, e - .3))), 12, 12, '@spray_c', '@spray_a')
            way = unit(hand - el)
            side = unit(np.cross(way, (0, 0, 1) if abs(way[2]) < .8 else (0, 1, 0)))
            across = np.cross(way, side)
            for k in range(5):
                a = k * TAU / 5
                d = unit(side * math.cos(a) + across * math.sin(a) + way * 1.3)
                m.root(f'finger{s}{k}', [hand - way * 1.5 + d, hand + d * 7, hand + d * 9 + way * 9], 1.9, .4, '@oak_hide', 4)


# ------------------------------------------------------------------ what wakes

@highest
def waking_eyes():
    """A pair of eyes that open in a thing: lids of what it is made of, 1.5 blocks wide, looking to the front. Frames 0 shut, 1 half, 2 open, 3 shut again."""
    def build(m, f):
        o = (0, .5, 1, 0)[f]
        for s in (-1, 1):
            c = V((s * 6.4, 8, 0))
            with m.turned(place(tuple(c), z=s * 7, y=s * -4, about=(0, 0, 0))):
                m.panel(f'ball{s}', (0, 0, .5), (0, 1, 0), (0, 0, -1), 10.4, 6.6, '@eye_wakes')
                for e in (-1, 1):                                      # lids: they bend round the ball, and up and down
                    cols, grid = 9, []
                    for r in range(3):
                        row = []
                        for q in range(cols + 1):
                            x = 6.2 - 12.4 * q / cols
                            k = max(0.0, 1 - (x / 6.2) ** 2)
                            open_, rim = 3.5 * k * o - .1, 5.0 * k ** .7 + .7
                            row.append(V((x, e * (rim + (open_ - rim) * r / 2), -.3 - (1.0 + .7 * r) * k)))
                        grid.append(row)
                    m.skin(f'lid{s}{e}', grid if e > 0 else grid[::-1], lambda r, c: ('@oak_hide', c * .03, .3 + r * .04, c * .03 + .03, .34 + r * .04), closed=False, back='bark_dark', lap=1.12, lap_h=1.12)
    return frames('eyes that open in a thing', 4, build)


@highest
def wake_ring():
    """Round the place where something has woken: the bark or the stone bulges and splits, 2 blocks, standing upright, facing the front."""
    m = Thing('it splits where it wakes')
    m.panel('cracks', (0, 8, 0), (0, 1, 0), (0, 0, -1), 32, 32, '@crack_ground', '@crack_ground')
    return m


# ------------------------------------------------------------------ only what is real

@highest
def real_cage():
    """Hard light along the twelve edges of a box of one block (scale it to a body). Frames 0 far too big and open at its corners, 1 it fits, 2 its
    corners fly off."""
    def build(m, f):
        r = 8.0
        for i in range(8):
            c = V((1 if i & 1 else -1, 1 if i & 2 else -1, 1 if i & 4 else -1))
            p = c * r * (1.0, 1.0, 1.7)[f] + (0, 8, 0)
            for a in range(3):
                d = V([0.0, 0.0, 0.0])
                d[a] = -c[a]
                l = (r * .55, r * 1.0, r * .3)[f]
                with m.turned(facing(p + d * l / 2, d, 0) if a != 1 else place(tuple(p + d * l / 2), about=(0, 0, 0))):
                    m.slab(f'edge{i}{a}', (0, l / 2, 0), (0, -l / 2, 0), .34, .34, (0, 0, -1), 'real_light')
    return frames('only what is real', 3, build)


@highest
def real_rim():
    """A piece of the rim of what is real, 6 blocks along x, its middle on the ground: a hard line of light with the marks of a ruler, and a post cut
    from the same light at one end of it. Unshaded. Front: outward."""
    m = Thing('up to here')
    for i in range(6):                                                 # bent like a ring of 24 blocks
        x0, x1 = -48 + 16 * i, -32 + 16 * i
        z0, z1 = (384 - math.sqrt(384 ** 2 - x * x) for x in (x0, x1))
        m.slab(f'line{i}', (x0, .7, z0), (x1, .7, z1), 1.4, 1.4, (0, 1, 0), 'real_light', ext=.05)
        for q in range(4):
            x = x0 + 4 * q + 2
            z = 384 - math.sqrt(384 ** 2 - x * x)
            long = 9 if q == 0 else 4.5
            m.slab(f'mark{i}{q}', (x, .3, z), (x, .3, z + long), .7, .5, (0, 1, 0), 'real_light')
    z = 384 - math.sqrt(384 ** 2 - 48 ** 2)
    m.slab('post', (48, 0, z), (48, 34, z), 1.7, 1.7, (0, 0, -1), 'real_light')
    for y, w in ((34, 5.4), (27, 3.4)):
        m.slab(f'cap{y}', (48 - w, y, z), (48 + w, y, z), 1.1, 1.1, (0, 0, -1), 'real_light')
    return m


# ------------------------------------------------------------------ armour that closes

@highest
def iron_bands():
    """Bands of iron round a body one block wide and two high. Frames 0 open wide, 1 shut, 2 tighter still."""
    def build(m, f):
        gap, k = (150, 14, 4)[f], (1.45, 1.0, .9)[f]
        for i, (y, r, lean) in enumerate(((27.5, 6.6, 6), (22, 9.4, -5), (16.6, 9.0, 4), (11.4, 8.4, -7), (6.2, 8.8, 3), (1.8, 8.4, -2))):
            turn = i * 61
            with m.turned(place((0, y, 0), z=lean, y=turn, about=(0, 0, 0))):
                n = 9
                for q in range(n):
                    a = math.radians(gap / 2 + (360 - gap) * (q + .5) / n)
                    d = V((math.sin(a), 0, -math.cos(a)))
                    wide = 2 * r * k * math.tan(math.radians((360 - gap) / n / 2)) * 1.06
                    m.slab(f'band{i}_{q}', d * r * k + (0, 1.5, 0), d * r * k - (0, 1.5, 0), wide, .9, d, 'iron_worn' if q % 3 else 'iron_black')
                    m.panel(f'rivet{i}_{q}', d * (r * k + .6), (0, 1, 0), d, .9, .9, 'steel', None)
                for s in (-1, 1):                                      # what it closes with
                    a = math.radians(s * (gap / 2 + 4))
                    d = V((math.sin(a), 0, -math.cos(a)))
                    m.slab(f'clasp{i}{s}', d * (r * k + 1.1) + (0, 2.1, 0), d * (r * k + 1.1) - (0, 2.1, 0), 1.9, 1.7, d, 'steel_dark')
                    m.fang(f'tooth{i}{s}', d * (r * k - .3), -d, 2.6, 1.5, '@thorn_iron')
    return frames('armour that closes', 3, build)


# ------------------------------------------------------------------ six laws

@highest
def heavy():
    """Weight: an anvil on a chain with a collar, 1 block; hung on a weapon or a neck. Its ring is at y 16."""
    m = Thing('it weighs a thousand pounds')
    with m.turned(place((0, 0, 0), about=(0, 0, 0))):
        k = .62
        _block(m, 'top', (1, 7.0, 0), (8 * k + 1, 2.0, 4), 'iron_worn')
        _block(m, 'face', (1, 9.2, 0), (7.6 * k + 1, .5, 3.5), 'steel')
        m.tube('horn', [(-5, 7, 0), (-8, 7.4, 0), (-11.4, 8.4, 0)], lambda t: 2.6 * (1 - t) ** .6 + .2, 'iron_worn', 8, up=(.1, 1, .2), squash=.8)
        _block(m, 'waist', (.6, 3.8, 0), (3.6, 2.2, 2.6), 'iron_black')
        _block(m, 'foot', (.6, 1.1, 0), (6, 1.2, 4.4), 'iron_worn')
    for i in range(3):
        with m.turned(place((.6, 10.8 + 2.3 * i, 0), y=90 * (i % 2), about=(0, 0, 0))):
            for q in range(8):
                a = q * TAU / 8
                p, d = V((math.sin(a) * .95, math.cos(a) * 1.45, 0)), V((math.sin(a + TAU / 8) * .95, math.cos(a + TAU / 8) * 1.45, 0))
                m.slab(f'link{i}{q}', p, d, .5, .5, (0, 0, -1), 'iron_black', ext=.1)
    return m


@highest
def ground_grips():
    """The ground takes hold of two feet: slabs of earth and roots like fingers, 1.5 blocks wide. Frames 0 lies flat, 1 rises, 2 closed."""
    def build(m, f):
        rnd = np.random.RandomState(17)
        o = (0.0, .7, 1.0)[f]
        for i in range(7):
            a = TAU * i / 7 + .2
            d, up = V((math.sin(a), 0, math.cos(a))), 10 + 86 * o
            c = d * (10.5 - 3.4 * o) + (0, -2.5 + 5.6 * o, 0)
            n = unit(d * -math.sin(math.radians(up)) * .9 + V((0, math.cos(math.radians(up)), 0)) + d * (.6 if f == 1 else 0))
            with m.turned(facing(c, n, i * 0)):
                rock(m, f'slab{i}', (0, 0, 0), (4.2 + rnd.rand(), 1.5, 4.4), '@sod_hide', 6, 2, i, .5, (0, 0, 0), .16, v0=0, cap='turf', under='soil')
        for i in range(8):
            a = TAU * i / 8 + .4
            d = V((math.sin(a), 0, math.cos(a)))
            side = V((d[2], 0, -d[0])) * (-1) ** i
            whole = [d * 11 + (0, -2, 0), d * 9.6 + (0, 6, 0) + side, d * 6.2 + (0, 10.4 + (i % 3), 0) + side * 3, d * 3.4 + (0, 9.6 + (i % 3) * 1.4, 0) + side * 6]
            flat = [d * 11 + (0, -2, 0), d * 11 + (0, -.6, 0), d * 13 + (0, 0, 0) + side * 2, d * 14 + (0, -.4, 0) + side * 4]
            m.root(f'root{i}', through([lerp(p, q, o) for p, q in zip(flat, whole)], 5), 1.5, .4, '@root_skin', 5)
    return frames('the ground takes hold', 3, build)


@highest
def far_rule():
    """Distance: a measuring rod of light, a block high, 8 blocks long, for modelAlong (its length is z, .scale(1, 1, how far / 8))."""
    m = Thing('so far is it now')
    for s in (-1, 1):
        for i in range(4):
            z = -48 + 32 * i
            m.panel(f'rod{s}{i}', (s * .1, 5, z), (0, 1, 0), (s, 0, 0), 32, 10, ('@rule', i / 4, 0, (i + 1) / 4, 1) if s > 0 else ('@rule', (3 - i) / 4, 0, (4 - i) / 4, 1))
    return m


@highest
def far_end():
    """The end of the rod: a post of light with arrows outward (front), 2 blocks high."""
    m = Thing('from here')
    m.slab('post', (0, 30, 0), (0, 0, 0), .8, .8, (0, 0, -1), 'real_light')
    for i, z in enumerate((-2, -5.5, -9)):                             # and three arrows: farther, farther
        for s in (-1, 1):
            m.slab(f'arrow{i}{s}', (0, 16, z - 3.4), (0, 16 + s * 4.4, z), .7, .5, (1, 0, 0), 'real_light', ext=.2)
    return m


@highest
def bell_jar():
    """Air: a bell of glass over a head, 1 block wide, its rim at y 0. For .seeThrough()."""
    m = Thing('there is no air in it')
    n = 10
    rows = [(2.0, 17.2), (5.4, 16.0), (7.6, 12.6), (8.2, 8), (8.2, 3), (9.2, 0)]
    grid = [[V((-math.sin(a) * r, y, -math.cos(a) * r)) for a in np.arange(n) * TAU / n] for r, y in rows]
    m.skin('glass', grid, lambda r, c: ('@bell_glass', c / n, r / 5, (c + 1) / n, (r + 1) / 5), back=lambda r, c: ('@bell_glass', (c + 1) / n, r / 5, c / n, (r + 1) / 5), lap=1.005, lap_h=1.0)
    return m


@highest
def bell_knob():
    """Its knob and its brass foot, which one can see."""
    m = Thing('a bell of glass')
    ball(m, 'knob', (0, 18.6, 0), 1.7, 'glass', 8, 4)
    lathe(m, 'neck', [(1.0, 17.6), (2.2, 16.9)], 'brass', 8)
    lathe(m, 'foot', [(9.3, .9), (9.8, .2), (9.8, -.6)], 'brass', 12)
    return m


@highest
def dull_blade():
    """Edges: a blade as long as a sword, its picture's edge gone round. Frames 0 sharp, 1 blunt, 2 moss and a snail's pace. Its middle at 8,8,8."""
    def build(m, f):
        wave = (0, .5, 1.0)[f]
        at = lambda t: V((wave * 3.4 * math.sin(t * 5.2) * t, 9 + t * (25 - 5 * wave) - (9 * wave * max(0, t - .6) ** 1.5), wave * -2.0 * t * t))
        grid = []
        for i in range(8):                                             # four faces that meet in two edges: sharp, then as thick as they are wide
            t = 1 - i / 7
            w = (2.3 - .5 * t) * (1 if t < .9 else .2 + .8 * wave) * (1 + .1 * wave)
            thick = .55 + 1.5 * wave * (1 if t < .95 else .6)
            c, across = at(t), unit(V((1, -.3 * wave * math.cos(t * 5.2), 0)))
            grid.append([c - (0, 0, thick), c - across * w, c + (0, 0, thick), c + across * w])
        m.skin('blade', grid, lambda r, c: ('steel', 'steel_dark', 'steel', 'silver')[c], lap=1.02)
        m.slab('guard', (-5.4, 8.6, 0), (5.4, 8.6, 0), 1.5, 1.9, (0, 0, -1), 'brass')
        for s in (-1, 1):
            ball(m, f'end{s}', (s * 5.8, 8.6, 0), 1.2, 'gold', 6, 3)
        m.tube('grip', [(0, 8, 0), (0, 5, 0), (0, 2, 0)], .85, 'leather', 6)
        ball(m, 'pommel', (0, 1.2, 0), 1.4, 'gold', 6, 3)
        for i in range(7):                                             # moss takes it, from the tip
            c = at(1 - i * .13)
            with m.turned(facing(c + (1.2 * (-1) ** i * wave, 0, -.6 - wave), (.5 * (-1) ** i, .6, -.7), i * 60)):
                ball(m, f'moss{i}', (0, 0, 0), .05 + 2.5 * wave * (1 - i * .1), '@oak_moss', 6, 2, .3, i, .6)
    return frames('it has no edge any more', 3, build)


@highest
def stone_spikes():
    """Stone: seven spikes out of the ground, 2.5 blocks high. Frames 0 beneath it, 1 up, 2 a little back. They lean to their middle."""
    def build(m, f):
        o = (0.0, 1.08, 1.0)[f]
        rnd = np.random.RandomState(23)
        for i in range(8):
            a = TAU * i / 7 + rnd.rand() * .3
            d = V((math.sin(a), 0, math.cos(a))) * (0 if i == 7 else 1)
            long = (22 + 16 * rnd.rand()) if i < 7 else 46
            foot = d * (13 + 4 * rnd.rand())
            tip = foot * (1 - .72) + (0, long, 0) + V((rnd.rand() - .5, 0, rnd.rand() - .5)) * 4
            p0, p1 = foot - (0, 3 + (1 - o) * long * 1.06, 0), tip - (0, (1 - o) * long * 1.06, 0)
            crystal(m, f'spike{i}', p0, p1, 4.4 if i < 7 else 6.4, '@menhir', 6, .6, .9, i)
            for k in (-1, 1):
                q = unit(V((k * .5, .8, .3 * k)) + d * .4)
                crystal(m, f'side{i}{k}', p0 + (0, 3, 0) + d, p0 + d * 2 + q * long * .45, 2.6, 'granite_dark', 5, .6, .9, i)
    return frames('the stone itself', 3, build)
