"""Shelf 'replication': key 4. The book, its pages, the pen, the ink stamp, what a page turns into, the states you can wear and the fourth wall's frame."""
import math

import numpy as np

from common import ground, sign, worm
from kit import NAMES, V, Thing, add, ball, between_poses, frames, lathe, lerp, lid, place, polar, pose, shelf, together, unit

replication = shelf('replication')
SHEETS = ('white', 'yellow', 'brown', 'black')


def leaf(m, name, at, w, h, face, back, bend=0.0, turn_=0.0, tilt=0.0, n=4, bright=False):
    """A page: hinged at its inner edge (at), w wide, h long, bent by bend, turned about the spine by turn_ degrees (0 lies to the +X side)."""
    pts = []
    for i in range(n + 1):
        t = i / n
        a = math.radians(turn_) + bend * math.sin(t * math.pi) * .5
        pts.append(V((math.cos(a) * w * t, math.sin(a) * w * t + abs(bend) * math.sin(t * math.pi) * 1.4, 0)))
    for i in range(n):
        p, q = pts[i], pts[i + 1]
        d = unit(q - p)
        up = unit(np.cross(d, (0, 0, -1)))
        if up[1] < 0 and abs(turn_) < 90:
            up = -up
        # the picture's top is the far edge (+z is towards the reader's chest, so -z is up), its left the spine
        m.panel(f'{name}{i}', V(at, float) + (p + q) / 2, (0, 0, -1), up, float(np.linalg.norm(q - p)) * 1.02, h, face(i / n, (i + 1) / n), back(i / n, (i + 1) / n))


def _face(pic):
    return lambda a, b: (pic, a, 0, b, 1)


def _flip(pic):
    return lambda a, b: (pic, 1 - a, 0, 1 - b, 1)


def book_on(m, open_, k=1.0, kind='white', stir=0.0, tilt=38):
    """The book, its spine at (0, 0, 0) along Z, covers open by open_ (0 to 1), seen by a reader who stands at +Z and looks at -Z... its pages face up."""
    w, h, thick = 10.5 * k, 14.0 * k, 1.5 * k
    with m.turned(place((0, 0, 0), x=tilt)):
        for s in (-1, 1):
            a = lerp(84, 6, open_)
            with m.turned(place((0, 0, 0), z=s * a)):
                with m.turned(place((0, 0, 0), y=0 if s > 0 else 180)):
                    m.brick(f'c{s}', (0, -.55 * k, -h / 2 - .5 * k), (w + .7 * k, 0, h / 2 + .5 * k), 'leather', {'down': '@book_cover'})
                    m.brick(f'b{s}', (.1, 0, -h / 2), (w, thick, h / 2), 'paper_edge', {'up': '@sheet_' + kind, 'down': 'paper'})
                    for z in (-1, 1):
                        m.brick(f'k{s}{z}', (w - 1.2 * k, -.75 * k, z * (h / 2 - .5 * k) - .9 * k), (w + .9 * k, .2 * k, z * (h / 2 - .5 * k) + .9 * k), 'brass')
        m.brick('sp', (-1.0 * k, -.9 * k, -h / 2 - .5 * k), (1.0 * k, -.25 * k, h / 2 + .5 * k), 'leather')
        for z in (-.6, 0, .6):
            m.brick(f'sr{z}', (-1.2 * k, -1.1 * k, z * h / 2 - .4 * k), (1.2 * k, -.2 * k, z * h / 2 + .4 * k), 'brass')
        m.slab('rb', (.6 * k, thick + .3 * k, h / 2 + 3.4 * k), (.3 * k, thick + .2 * k, -h / 2), 1.0 * k, .15, (0, 1, 0), 'ribbon')
        for i in range(3):                                             # loose leaves stand up and stir
            leaf(m, f'l{i}', (0, thick * .9, 0), w * .96, h * .97, _face('@sheet_' + kind), _flip('@sheet_' + kind), .5 * open_, lerp(88, 40 + i * 50 + stir * 14 * math.sin(i * 2 + stir * 9), open_))


@replication
def book():
    """Your book: night-blue leather, brass corners, an eye of a star on its cover. Frames 0 shut, 1 2 it opens, 3 4 it lies open and the leaves stir."""
    def build(m, f):
        book_on(m, (0, .45, .85, 1, 1)[f], stir=(0, 0, 0, 0, 1)[f])
    return frames('the book of Replication', 5, build)


@replication
def book_floats():
    """The book as it hangs before you while you choose a page: wide open, light comes out of it, three signs of it turn over it. Frames 0 1 2."""
    def build(m, f):
        book_on(m, 1, stir=f * .4)
        for i in range(5):
            m.ray(f'r{i}', (0, 1, -1), ((i - 2) * 4.6, 17 + (i % 2) * 4, -9), 3.4, 'light_thin', .3, parts=3, power=.4)
        for i in range(3):
            a = i / 3 + f * .09
            sign(m, f's{i}', 'replication', polar(a, 10, 15 + math.sin(f + i) * 1.2), 2.0, 'lit', .4, normal=polar(a, 1))
        for i in range(10):
            m.star(f'g{i}', polar(i * .38 + f * .05, 5 + i * .8, 4 + (i * 3.7 + f * 2) % 14), 1.0, 'replication_light', parts=1)
    return frames('the open book', 3, build)


for _n in SHEETS:
    def _page(n=_n):
        def build(m, f):
            leaf(m, 'p', (-4.4, 0, 0), 8.8, 12.4, _face('@sheet_' + n), _flip('@sheet_' + n), (.35, -.3, .15, -.4)[f], (4, -8, 6, 0)[f], n=5)
        return frames(f'a loose {n} page', 4, build)
    add(replication, 'page_' + _n, _page, f'A loose {_n} page of the book, lying flat, its writing up. Frames 0 to 3 flutter.')


@replication
def page_flies():
    """The recorded page flies back to the book: a white leaf rolled by its own wind, its front to -Z, a tail of letters behind it. Frames 0 1 2."""
    def build(m, f):
        with m.turned(place((0, 0, 0), z=(14, -10, 4)[f], x=(12, 26, 18)[f])):
            leaf(m, 'p', (-4.4, 0, 0), 8.8, 12.4, _face('@sheet_white'), _flip('@sheet_white'), (.8, 1.1, .7)[f], (-10, 0, 8)[f], n=5)
        for i in range(12):
            t = ((i / 12 + f * .09) % 1)
            a = i * 2.4 + f
            p = V((math.sin(a) * 3 * (1 - t), math.cos(a) * 2 * (1 - t) + 1, 7 + t * 22))
            m.slab(f'i{i}', p, p + (0, 0, 1.6 + (i % 3)), .55 * (1.1 - t), .3, (0, 1, 0), ('ink', 'replication_light')[i % 2])
        for s in (-1, 1):
            m.ray(f'w{s}', (s * 4, 0, 6), (s * 1.5, .5, 26), 1.4, 'wind', .3, (0, 1, 0))
    return frames('a page on its way', 3, build)


@replication
def page_burns():
    """A page is spent: it lights up and burns away from its upper corner. Front to -Z, standing. Frames 0 to 4."""
    def build(m, f):
        k = (0, .25, .5, .75, .97)[f]
        rnd = np.random.RandomState(5)
        nx, ny = 6, 8
        w, h = 9.0, 12.4
        for i in range(nx):
            for j in range(ny):
                edge = (i / nx + (ny - 1 - j) / ny) / 2 + (rnd.rand() - .5) * .16
                gone = edge < k
                burning = edge < k + .13 and k > 0
                s = .02 if gone else 1
                c = (w / 2 - (i + .5) * w / nx, (j + .5) * h / ny - h / 2, 0)
                uv = ('@sheet_white', i / nx, 1 - (j + 1) / ny, (i + 1) / nx, 1 - j / ny)
                m.panel(f'p{i}{j}', c, (0, 1, 0), (0, 0, -1), w / nx * s * 1.01, h / ny * s * 1.01, uv, uv)
                if (i + j) % 2 == 0:
                    b = 1 if burning and not gone else .02
                    m.ray(f'f{i}{j}', V(c) + (0, -.6 * b, -.3), V(c) + (0, 3.4 * b, -.3), 2.0 * b, ('door_light', 'white_light')[i % 2], .3 * b + .01, parts=2)
        for i in range(8):
            t = min(1, k + .1)
            m.star(f's{i}', (w / 2 - i * w / 8, 4 + 9 * t * ((i * .37) % 1), -.6), .9 * t + .05, 'replication_light', parts=1)
    return frames('a page that burns', 5, build)


@replication
def page_turns():
    """A page turns by itself before a power is given back: a broad leaf swings over from one side to the other. Frames 0 to 4, its spine on the pivot."""
    def build(m, f):
        with m.turned(place((0, 0, 0), x=58)):
            leaf(m, 'p', (0, 0, 0), 12, 16, _face('@sheet_white'), _flip('@sheet_white'), (.4, .8, .1, -.8, -.4)[f], (4, 48, 90, 132, 176)[f], n=6)
            m.limb('s', [(0, 0, -8.4), (0, 0, 8.4)], .5, .5, 'brass', 6, n=1)
        for i in range(6):
            m.star(f's{i}', polar(i / 6 + f * .06, 8 + i % 2 * 3, 6), 1.2, 'replication_light', parts=2)
    return frames('a page turns', 5, build)


@replication
def pen():
    """A white quill with a brass nib, its point at the pivot, ink wet on it. Frames 0 1 2 write."""
    def build(m, f):
        with m.turned(place((0, 0, 0), z=(-28, -20, -34)[f], x=(-14, -20, -10)[f])):
            m.fang('n', (0, 3.0, 0), (0, -1, 0), 3.0, 1.0, 'brass_bright')
            m.limb('q', [(0, 2.8, 0), (.4, 9, 0), (0, 21, 0)], .5, .25, 'paper', 6, n=4)
            for s in (-1, 1):
                for i in range(9):
                    y = 7 + i * 1.6
                    l = 3.6 * math.sin(math.pi * (.16 + .8 * i / 9)) + .4
                    m.slab(f'v{s}{i}', (s * l, y + 2.8, 0), (0, y, 0), 1.7, .3, (0, 0, -1), 'feather')
            m.stud('i', (0, .3, 0), .35, 'ink')
        pts = [V((6.2 - i * .5, .1, math.sin(i * 2.1) * 1.0 * (i < 12))) for i in range(13)]
        for i in range(12):                                            # the line grows with what is written
            w = .42 if i < 4 + f * 4 else .02
            m.slab(f'w{i}', pts[i + 1], pts[i], w, .15, (0, 1, 0), 'ink')
    return frames('a quill that writes', 3, build)


@replication
def recorded():
    """"Recorded": a round stamp of ink comes down and leaves its print. Frames 0 the stamp hangs, 1 strikes, 2 lifts, 3 only the print is left, shining."""
    def build(m, f):
        y = (13, .4, 8, 26)[f]
        lathe(m, 'h', [(1.6, y + 11), (2.4, y + 9.4), (1.5, y + 7), (1.2, y + 4), (4.6, y + 2.4), (4.8, y + .2)], 'wood_dark', 10)
        lid(m, 'ht', (0, y + 11, 0), 1.6, 'brass_bright', segs=10)
        m.ring_of('hr', (0, y + 2.2, 0), 4.7, .9, .6, 'brass', 12)
        lid(m, 'hb', (0, y + .2, 0), 4.8, 'ink', (0, -1, 0), 12)
        s = (.01, 10.4, 10.4, 10.8)[f]
        m.flat('p', '@recorded_stamp', s, .12)
        for i in range(10):
            r = (.02, 6.4, 8.4, 10)[f]
            m.stud(f'd{i}', polar(i / 10 + .02 * (i % 3), r + (i % 3) * .8, .2), (.02, .6, .45, .02)[f], 'ink')
        m.loop('o', (0, .3, 0), (.1, 6, 9, 13)[f], (.05, 1.2, .7, .1)[f], 'replication_light', (0, 1, 0), segs=18)
    return frames('recorded', 4, build)


@replication
def record_fails():
    """The power was too strong to keep: the page tears down the middle and falls in two, its ink runs out. Front to -Z. Frames 0 to 3."""
    def build(m, f):
        t = (0, .3, .7, 1.1)[f]
        w, h, n = 9.0, 12.4, 7
        rnd = np.random.RandomState(8)
        jag = (rnd.rand(n + 1) - .5) * .22
        for s in (-1, 1):
            with m.turned(place((s * 6.5 * t, -7 * t * t, 0), z=-s * 38 * t, y=s * 25 * t)):
                for j in range(n):
                    cut = jag[j] * w
                    a, b = (cut, w / 2) if s > 0 else (-w / 2, cut)
                    c = ((a + b) / 2, h / 2 - (j + .5) * h / n, 0)
                    u0, u1 = .5 - b / w, .5 - a / w
                    uv = ('@sheet_white', u0, j / n, u1, (j + 1) / n)
                    m.panel(f'p{s}{j}', c, (0, 1, 0), (0, 0, -1), b - a, h / n * 1.01, uv, uv)
        for i in range(7):
            m.ray(f'i{i}', ((i - 3) * 1.1, 2 - i % 3 * 2 - 3 * t, -.4), ((i - 3) * 1.1, 1 - i % 3 * 2 - 13 * t, -.4), .9, 'ink', .4, parts=2)
        ball(m, 'b', (0, -8 - 7 * t, -.4), .2 + 2.2 * min(1, t), 'ink', 8, 4, .15, 1, .4)
    return frames('a page torn in two', 4, build)


# ------------------------------------------------------------------ states of creatures

@replication
def state_blaze():
    """The state of a Blaze: seven rods of fire circle round the body. Frames 0 1 2 turn."""
    def build(m, f):
        for i in range(7):
            q = i % 2
            a = i / 7 + f * (.05, -.04)[q]
            p = polar(a, (11, 14)[q], (22, 9)[q] + math.sin(i * 2 + f * 1.5) * 1.5)
            m.brick(f'r{i}', p - (1.2, 5, 1.2), p + (1.2, 5, 1.2), 'blaze')
            m.star(f's{i}', p + (0, 6.4, 0), 1.8, 'flame', parts=2)
        m.loop('o', (0, .4, 0), 11, 1.0, 'ember', (0, 1, 0), segs=20)
    return frames('rods of a Blaze', 3, build)


@replication
def state_enderman():
    """The state of an Enderman: violet shards jump round the body and two violet eyes hang at the brow. Frames 0 1 2, each somewhere else."""
    def build(m, f):
        for s in (-1, 1):
            m.slab(f'e{s}', (s * 4.4, 28.6, -5.4), (s * 1.2, 28.6, -5.4), 1.2, .5, (0, 0, -1), 'space_light')
            m.stud(f'p{s}', (s * 2.8, 28.6, -5.8), .4, 'white_light')
        rnd = np.random.RandomState(3)
        for i in range(14):
            a = rnd.rand() + f * (.31 if i % 3 == 0 else .02)
            p = polar(a, 9 + 5 * rnd.rand(), 3 + 28 * rnd.rand())
            s = .5 + .8 * rnd.rand()
            m.brick(f'c{i}', p - s, p + s, ('space', 'space_dark', 'ender')[i % 3])
            m.slab(f't{i}', p + (0, 2.6, 0), p, s * .6, s * .6, (0, 0, -1), 'space_thin')
    return frames('shards of an Enderman', 3, build)


@replication
def state_golem():
    """The state of an Iron Golem: plates of iron on chest, shoulders and forearms, a vine and a poppy grown on them. Fits a body that stands."""
    m = Thing('plates of an Iron Golem')
    m.brick('c', (-5.4, 12, -4), (5.4, 24.6, 4), 'golem', skip=('up', 'down'))
    m.brick('b', (-4.7, 9.6, -3.4), (4.7, 12.2, 3.4), 'iron_dark')
    for s in (-1, 1):
        m.brick(f's{s}', (min(s * 4.6, s * 10.4), 20, -4.2), (max(s * 4.6, s * 10.4), 26, 4.2), 'golem')
        m.brick(f'a{s}', (min(s * 5.0, s * 9.6), 11, -3.4), (max(s * 5.0, s * 9.6), 17, 3.4), 'golem')
        for i in range(3):
            m.stud(f'n{s}{i}', (s * (6 + i * 1.6), 24.4, -4.4), .5, 'iron_dark')
    m.crack('v', [(-4, 23, -4.2), (-2, 20, -4.2), (-3, 17, -4.2), (1, 14, -4.2), (0, 12.4, -4.2)], .8, 'moss', .4)
    m.crack('w', [(4, 24, -4.2), (3, 21.6, -4.2), (4.6, 19, -4.2)], .7, 'moss', .4)
    m.rose('r', (-3, 18.4, -4.4), (0, .2, -1), 1.5, .8, 'curtain_red', 'curtain_red', 2, sepals=False, parts=1)
    return m


@replication
def state_shulker():
    """The state of a Shulker: two halves of a shell close round the body and open again. Frames 0 open, 1, 2 shut."""
    def build(m, f):
        k = (0, .5, 1)[f]
        for s, y0, y1 in ((1, 18, 36), (-1, 0, 18)):
            lift = s * (1 - k) * 7
            w = 11
            for q in range(4):
                a = q / 4
                d = polar(a, 1)
                m.panel(f'p{s}{q}', d * w + (0, (y0 + y1) / 2 + lift, 0), (0, 1, 0), d, 2 * w, y1 - y0, 'shulker', 'shulker')
                m.panel(f'q{s}{q}', d * (w + .5) + (0, 18 + s * 2.2 + lift, 0), (0, 1, 0), d, 2 * w + 1.6, 3.6, 'space_dark', 'space_dark')
            m.panel(f't{s}', (0, (y1 if s > 0 else y0) + lift, 0), (0, 0, 1), (0, s, 0), 2 * w, 2 * w, 'shulker', 'shulker')
        ball(m, 'e', (0, 18, 0), 2.2 * (1.05 - k), 'position_light', 8, 4)
    return frames('the shell of a Shulker', 3, build)


@replication
def state_warden():
    """The state of a Warden: two horns of sculk over the head, a beating soul before the chest, rings of sound run from it. Frames 0 1 2 beat."""
    def build(m, f):
        for s in (-1, 1):
            m.limb(f'h{s}', [(s * 3.6, 30, 0), (s * 8, 32.6, 0), (s * 9.6, 37.6, 0), (s * 8.4, 42, 0)], 1.4, .6, 'warden', 6, n=6)
            for i, (x, y) in enumerate(((8.2, 33), (9.6, 37))):
                m.limb(f'i{s}{i}', [(s * x, y, 0), (s * (x + 4.4), y + 2.4, 0)], .8, .4, 'warden', 6, n=2)
            m.stud(f'g{s}', (s * 8.4, 42.4, 0), .7, 'soul_fire')
        k = (.8, 1.35, 1)[f]
        ball(m, 'c', (0, 18.4, -4.6), 2.2 * k, 'soul_fire', 8, 4)
        for i in range(4):
            m.brick(f'r{i}', (-4.4, 14 + i * 2.4, -5.2), (-1.4 - .5 * (i % 2), 15 + i * 2.4, -4.2), 'warden')
            m.brick(f'l{i}', (1.4 + .5 * (i % 2), 14 + i * 2.4, -5.2), (4.4, 15 + i * 2.4, -4.2), 'warden')
        for i in range(3):
            m.loop(f'o{i}', (0, 18.4, -5 - i * 1.5 - f), 4 + i * 3.4 + f * 1.1, .8 - .2 * i, 'position_dark' if i % 2 else 'position', (0, 0, -1), segs=16)
    return frames('horns and heart of a Warden', 3, build)


@replication
def state_spider():
    """The state of a Spider: eight thin legs stand out of the back, six red eyes at the brow. Frames 0 1 2 stir."""
    def build(m, f):
        for s in (-1, 1):
            for i in range(4):
                a = -34 + i * 24
                sw = math.sin(f * 2.1 + i * 1.7 + s) * 1.6
                d = V((s * math.cos(math.radians(a)), 0, math.sin(math.radians(a))))
                pts = [(s * 2, 19, 3), V((s * 2, 19, 3)) + d * 7 + (0, 8 + sw, 1), V((s * 2, 19, 3)) + d * 14 + (0, 2 + sw, 1.4), V((s * 2, 19, 3)) + d * 17 + (0, -9, 1.6)]
                m.limb(f'l{s}{i}', pts, 1.0, .35, 'spider', 6, n=6)
            for i, (x, y, r) in enumerate(((1.2, 28.6, .7), (3, 29.6, .5), (2.4, 27.2, .4))):
                m.stud(f'e{s}{i}', (s * x, y, -5.0), r, 'curtain_red')
    return frames('legs of a Spider', 3, build)


@replication
def state_phantom():
    """The state of a Phantom: two skins of blue bone from the shoulders, green eyes. Frames 0 up, 1, 2 down."""
    def build(m, f):
        a = (28, 4, -20)[f]
        for s in (-1, 1):
            r = math.radians(a)
            root = V((s * 3, 21, 3.4))
            mid = root + V((s * math.cos(r) * 13, math.sin(r) * 13, 1))
            tip = mid + V((s * math.cos(r * .4) * 12, math.sin(r * .2) * 12, 5))
            m.limb(f'b{s}', [root, mid, tip], 1.0, .5, 'bone', 6, n=4)
            for i in range(6):
                t0, t1 = i / 6, (i + 1) / 6
                p = lerp(root, mid, t0 * 2) if t0 < .5 else lerp(mid, tip, t0 * 2 - 1)
                q = lerp(root, mid, t1 * 2) if t1 <= .5 else lerp(mid, tip, t1 * 2 - 1)
                deep = 10 * (1 - t0 * .6)
                m.panel(f'w{s}{i}', (p + q) / 2 + (0, -1.2, deep / 2), (0, -.25, 1), np.cross(q - p, (0, -.25, 1)) * s, float(np.linalg.norm(q - p)) * 1.03, deep, 'phantom', 'phantom')
        for s in (-1, 1):
            m.stud(f'e{s}', (s * 2.4, 28.6, -5.2), .7, 'grass')
    return frames('wings of a Phantom', 3, build)


@replication
def state_guardian():
    """The state of a Guardian: a coat of twelve prickles and one great eye before the chest. Frames 0 out, 1 half, 2 drawn in."""
    def build(m, f):
        k = (1, .6, .25)[f]
        for i in range(12):
            a, y = i / 12, 8 + (i % 3) * 8
            d = unit(polar(a, 1, (y - 16) * .04))
            root = polar(a, 6.4, y)
            m.limb(f'p{i}', [root, root + d * 7.5 * k], .8, .5, 'guardian', 6, n=1)
            m.fang(f't{i}', tuple(root + d * 7.5 * k), d, 2.4, 1.6, 'flame')
        ball(m, 'e', (0, 17, -6), 3.2, 'paint_ivory', 10, 5)
        m.disc('i', (0, 17, -9.1), 1.9, 'curtain_red', segs=8)
        m.disc('j', (0, 17, -9.3), .9, 'void', segs=8)
    return frames('prickles of a Guardian', 3, build)


@replication
def state_mythical():
    """The state of a Mythical Form, for a while: worms of light and small doors turn about the body. Frames 0 1 2."""
    def build(m, f):
        for i in range(4):
            a = i / 4 + f * .06
            pts = [polar(a + t * .5, 9 + 3 * math.sin(t * 5 + i), 5 + 24 * t + math.sin(i + f) * 2) for t in np.linspace(0, 1, 7)]
            worm(m, f'w{i}', pts, 1.0, 'body_star')
        for i in range(5):
            a = i / 5 - f * .05
            p = polar(a, 14, 8 + (i * 7) % 22)
            with m.turned(place(tuple(p), y=-a * 360)):
                m.outline(f'd{i}', V([(2.2, -3.4, 0), (2.2, 1.6, 0), (0, 3.8, 0), (-2.2, 1.6, 0), (-2.2, -3.4, 0)]), .6, .6, 'light_brass')
                m.panel(f'v{i}', (0, -.4, .1), (0, 1, 0), (0, 0, -1), 4, 5.6, '@way_light', '@way_light')
    return frames('a Mythical Form about a body', 3, build)


together('states', *('state_' + n for n in 'blaze enderman golem shulker warden spider phantom guardian mythical'.split()))


@replication
def state_copied():
    """The state is copied: a pale cast of it is drawn off over the body, line by line, like a rubbing. Frames 0 to 3 rise."""
    def build(m, f):
        k = (.1, .45, .8, 1.05)[f]
        for i in range(9):
            y = 34 * k - i * 3
            r = 7.4 + math.sin(i) * .6
            on = .1 if y < 0 else 1
            m.loop(f'r{i}', (0, max(.3, y), 0), r, 1.0 * on * (1 - i * .08), ('replication_light', 'replication')[i % 2], (0, 1, 0), segs=12)
        for i in range(10):
            m.slab(f'l{i}', polar(i / 10, 7.6, max(.5, 34 * k - 14)), polar(i / 10, 7.6, max(1, 34 * k)), .5, .3, polar(i / 10, 1), 'replication_light')
    return frames('a state is copied', 4, build)


# ------------------------------------------------------------------ persons, scenes, yourself, authority

@replication
def pale_person():
    """Replicate a Person: a pale likeness, dust of paper runs up its legs until it stands. Frames 0 1 2 it is written, 3 done (then show the body itself)."""
    def build(m, f):
        k = (.25, .6, .9, 1)[f]
        m.doll('d', pose('stands'), 'paper', head='paper', k=1)
        for i in range(8):
            y = 34 * k
            a = i / 8 + f * .07
            m.slab(f'l{i}', polar(a + .06, 8 + (i % 2) * 2, y - (i % 3) * 2), polar(a, 8 + (i % 2) * 2, y - (i % 3) * 2), .9, .2, polar(a, 1), 'ink')
        m.loop('r', (0, 34 * k, 0), 8.6, 1.2, 'replication_light', (0, 1, 0), segs=16)
        ground(m, 'g', '@ring_chart', 22, .12)
    return frames('a pale likeness', 4, build)


@replication
def twin():
    """Replicate Yourself: light falls apart into two of you, one steps out of the other. Frames 0 to 3."""
    def build(m, f):
        x = (.4, 4, 9, 14)[f]
        m.doll('a', pose('stands'), 'replication_thin')
        with m.turned(place((x, 0, 0))):
            m.doll('b', between_poses(pose('stands'), pose('walks'), (0, .7, 1, .2)[f]), 'replication_light')
        for i in range(7):
            m.thread(f't{i}', [(0, 4 + i * 4, 0), (x / 2, 5 + i * 4 + math.sin(i + f), 0), (x + .02, 4 + i * 4, 0)], .1 + .4 * (f < 3), 'replication')
    return frames('two of you', 4, build)


@replication
def scene_door():
    """Replicate a Scene, going there: a gilt frame as high as a house door stands open on a remembered place. Frames 0 shut book-wise to 4 open."""
    def build(m, f):
        k = (0, .3, .65, .9, 1)[f]
        w, h = 30.0, 44.0
        m.brick('st', (-20, 0, -5), (20, 2, 5), 'wood_dark')
        for s in (-1, 1):
            m.brick(f'p{s}', (min(s * w / 2, s * (w / 2 + 4)), 2, -2), (max(s * w / 2, s * (w / 2 + 4)), 2 + h, 2), 'gold')
            for y in (4, 2 + h - 2):
                m.star(f'c{s}{y}', (s * (w / 2 + 2), y, -2.6), 3.2, 'brass_bright', points=6, thick=.8)
        m.brick('t', (-w / 2 - 4, 2 + h, -2), (w / 2 + 4, 6 + h, 2), 'gold')
        m.brick('b', (-w / 2, 2, -2), (w / 2, 5, 2), 'gold')
        m.panel('v', (0, 3.5 + h / 2, .9), (0, 1, 0), (0, 0, -1), w, h - 2, '@way_dream', '@way_dream')
        for s in (-1, 1):                                              # two pages are its leaves
            with m.hung((s * w / 2, 5, -1.4), -s * lerp(0, 118, k)):
                m.brick(f'l{s}', (min(0, -s * w / 2), 0, -.4), (max(0, -s * w / 2), h - 3, .4), 'paper', {'north': '@sheet_brown', 'south': '@sheet_brown'})
        for i in range(8):
            m.star(f's{i}', (math.cos(i / 7 * math.pi) * 21, 8 + h * .5 + math.sin(i / 7 * math.pi) * (h * .5), -4), 1.7 * k + .1, 'replication_light', parts=2)
    return frames('a frame that opens on a remembered place', 5, build)


@replication
def scene_edge():
    """The edge of a scene you brought here: one wall of it, three blocks wide and four high. The picture frame of brass runs along the ground, above it the air
    is grained like old film. Put them round the scene. Frames 0 1 2 flicker."""
    def build(m, f):
        m.brick('b', (-24, 0, -1.4), (24, 2.4, 1.4), 'gold')
        for i in range(7):
            m.stud(f's{i}', (-21 + i * 7, 1.2, -1.6), .8, 'brass_bright')
        for i in range(6):
            x = -20 + i * 8
            h = 58 - (i * 7 + f * 5) % 11
            m.panel(f'p{i}', (x, 2.4 + h / 2, 0), (0, 1, 0), (0, 0, -1), 8, h, 'replication_thin', 'replication_thin')
        rnd = np.random.RandomState(f)
        for i in range(5):
            x, y = -22 + 44 * rnd.rand(), 6 + 44 * rnd.rand()
            m.slab(f'l{i}', (x, y + 6 + 8 * rnd.rand(), -.2), (x, y, -.2), .3, .3, (0, 0, -1), 'replication_light')
    return frames('the edge of a scene', 3, build)


@replication
def scene_opens():
    """A scene is laid over the ground: leaves of the book lie down one beside the other, out from the middle, six blocks wide. Frames 0 to 3."""
    def build(m, f):
        t = (.1, .45, .8, 1.1)[f]
        for i in range(25):
            gx, gz = i % 5 - 2, i // 5 - 2
            d = math.hypot(gx, gz) / 2.9
            k = max(0, min(1, (t - d * .7) * 3.2))
            kind = ('brown', 'yellow', 'white')[(gx + gz) % 3]
            with m.turned(place((gx * 19 * (.3 + .7 * k), .3 + (1 - k) * 12, gz * 19 * (.3 + .7 * k)), y=(1 - k) * 160 + (i * 37 % 9) - 4, z=(1 - k) * 80)):
                s = .1 + .9 * k
                m.panel(f'p{i}', (0, 0, 0), (0, 0, -1), (0, 1, 0), 18.6 * s, 18.6 * s, '@sheet_' + kind, '@sheet_' + kind)
    return frames('leaves laid over the ground', 4, build)


@replication
def crown():
    """Replicate an Authority: a crown of seven signs hangs over the head, the borrowed one lit by you. Frames 0 1 2 turn."""
    def build(m, f):
        m.loop('r', (0, 0, 0), 9, 1.0, 'light_brass', (0, 1, 0), segs=24)
        m.loop('q', (0, 1.6, 0), 9.5, .4, 'replication_light', (0, 1, 0), segs=24)
        for i, a in enumerate(NAMES):
            t = i / 7 + f * .045
            p = polar(t, 9.4, 4)
            sign(m, f's{i}', a, p, 2.4, 'lit', .5, normal=polar(t, 1))
            m.ray(f'l{i}', polar(t, 9, .6), polar(t, 9.4, 2), .8, 'light_brass', .5, polar(t, 1), parts=1)
    return frames('a crown of seven signs', 3, build)


@replication
def replica_ring():
    """What is a copy wears this ring on the ground: ivory, one page-corner turned up, so everybody can tell. Frames 0 1 turn."""
    def build(m, f):
        for q in range(3):
            a = q / 3 + f * .06
            m.loop(f'r{q}', (0, .5, 0), 10, 1.0, 'replication_light', (0, 1, 0), segs=8, a0=a, a1=a + .24)
            sign(m, f's{q}', 'replication', polar(-a + .045, 10, .6), 1.9, 'lit', .3, normal=(0, 1, 0))
    return frames('the ring of a replica', 2, build)
