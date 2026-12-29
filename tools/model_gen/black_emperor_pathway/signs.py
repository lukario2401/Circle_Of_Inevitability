"""Shelf 'signs': what hangs over a head and what the whole Pathway shares: the Disorder and the Entropy meter, loopholes, misfires, being on
guard, being bought, rank. The sign of all of it: straight ruled lines, as on a page of law, that run through everything and bend around him.
"""
import math

import numpy as np

import emblems  # noqa: F401
from kit import TAU, V, Thing, add, ball, frames, lathe, lerp, lid, place, polar, shelf, states, unit

signs = shelf('signs')


# ------------------------------------------------------------------ the two meters

def _slot(i, y=5.0):
    """Where the i-th of the twenty tiles sits: two rows of ten, filled from the left as one reads it."""
    return V((9.9 - (i % 10) * 2.2, y + (1.15 if i < 10 else -1.15), 0))


def _frame(m, name='f', y=5.0, look='gold', dark='gold_dark'):
    m.brick(name + 'back', (-11.4, y - 2.5, .3), (11.4, y + 2.5, .9), 'black_stone')
    for s in (-1, 1):
        m.brick(f'{name}h{s}', (-12, y + s * 2.75 - .35, -.7), (12, y + s * 2.75 + .35, 1.1), look)
        m.brick(f'{name}v{s}', (s * 11.75 - .4, y - 2.7, -.7), (s * 11.75 + .4, y + 2.7, 1.1), look)
        m.stud(f'{name}k{s}', (s * 12.4, y, .2), 1.0, dark)
    m.brick(name + 'top', (-1.6, y + 3, -.6), (1.6, y + 3.9, 1.0), dark)


@signs
def disorder_meter():
    """The Disorder meter over a head, 0 to 20: every point turns one tile the wrong way. Frame n = n points."""
    def build(m, f):
        rnd = np.random.RandomState(4)
        _frame(m)
        for i in range(20):
            lean = (rnd.rand(3) - .5) * (24, 24, 90)
            if i < f:
                red = f >= 15 and i >= 15 or f == 20
                m.tile(f'q{i}', _slot(i) + (0, 0, -.55), 1.95, (lean[0], lean[1], 45 * (1 if i % 2 else -1) * .4 + lean[2] * .4), face='@tile_red' if red else '@tile_wrong', thick=.45)
            else:
                m.tile(f'q{i}', _slot(i) + (0, 0, -.1), 2.0, face='@tile_right', thick=.4)
    return states('the Disorder meter, one tile for each point', 21, build)


@signs
def disorder_flips():
    """The meter is full: all twenty tiles flip at once and fly out. Frames 0 to 3."""
    def build(m, f):
        rnd = np.random.RandomState(9)
        _frame(m)
        for i in range(20):
            d = rnd.rand(3) - .5
            k = (0, .25, .6, 1.0)[f]
            at = _slot(i)
            out = unit(V((at[0] * .16, at[1] - 5 + d[1] * 1.5, -1.2 + d[2])))
            m.tile(f'q{i}', at + (0, 0, -.5) + out * k * (7 + 6 * rnd.rand()), 1.95, (d[0] * 60 * k, 180 * min(1, k * 2.2) * (1 if i % 2 else -1), d[2] * 160 * k), face='@tile_red', rear='@tile_wrong', thick=.45)
    return frames('a full Disorder meter: all tiles flip at once', 4, build)


@signs
def entropy_meter():
    """The Entropy meter, 0 to 100 in steps of ten: the same bar crumbles into ash from the left. Frame n = n * 10."""
    def build(m, f):
        rnd = np.random.RandomState(6)
        _frame(m, look='silver_dark', dark='iron')
        for i in range(20):
            col = i % 10
            at = _slot(i)
            d = rnd.rand(4) - .5
            if col < f:
                for j in range(4):
                    q = V(((j % 2 - .5) * .95, (j // 2 - .5) * .95, 0))
                    drop = (rnd.rand() * 1.6 if col < f - 1 else .15) * (1 + f * .05)
                    m.tile(f'q{i}{j}', at + q * 1.15 + (d[0] * .7, -drop - (1.0 if j < 2 else 0) * .3, -.4 - rnd.rand() * .7), .62 + rnd.rand() * .2, (d[1] * 90, d[2] * 90, d[3] * 120), look='ash' if j % 2 else 'ash_pale', back='ash', thick=.4)
            else:
                m.tile(f'q{i}', at + (0, 0, -.1), 2.0, face='@tile_wrong', thick=.4)
        for j in range(f * 2):                                           # what has already fallen
            m.tile(f'a{j}', (11 - rnd.rand() * 2.2 * max(1, f), 1.6 - rnd.rand() * 3.4, -.4 + rnd.rand() * .8), .3 + rnd.rand() * .4, tuple(rnd.rand(3) * 180), look='ash_pale' if j % 3 else 'ash', back='ash', thick=.3)
    return states('the Entropy meter, crumbling into ash', 11, build)


# ------------------------------------------------------------------ loopholes and misfires

def crack_line(seed, long, wide=1.0, n=7):
    """A jagged line from top to bottom round the middle."""
    rnd = np.random.RandomState(seed)
    y = np.cumsum([0] + [.6 + rnd.rand() for _ in range(n)])
    return [V(((rnd.rand() * .9 + (.1 if i % 2 else -1.0)) * wide * .62 * math.sin(math.pi * (i + .6) / (n + 1.2)), long / 2 - long * y[i] / y[-1], 0)) for i in range(n + 1)]


def gold_crack(m, name, c, long, w, seed, branches=2):
    """A crack with light in it: dark edges, a bright middle, small side cracks."""
    c = V(c, float)
    line = [p + c for p in crack_line(seed, long, long * .3, 9)]
    m.crack(name + 'e', line, w * 1.9, 'gold_dark', .5, power=1.0)
    m.crack(name + 'm', [p + (0, 0, -.22) for p in line], w * 1.2, 'light_gold', .5, power=1.0)
    m.crack(name + 'l', [p + (0, 0, -.42) for p in line], w * .6, 'light', .4, power=1.0)
    rnd = np.random.RandomState(seed + 7)
    for b in range(branches):
        at = line[3 + b * 3]
        s = 1 if b % 2 else -1
        tip = at + (s * long * (.16 + .1 * rnd.rand()), -long * (.08 + .08 * rnd.rand()), 0)
        m.crack(f'{name}b{b}', [at, lerp(at, tip, .5) + (0, long * .03, 0), tip], w * .8, 'light_gold', .4)


@signs
def loophole():
    """The loopholes somebody carries, one to three gold cracks under the meter. Frame n = n + 1 of them."""
    def build(m, f):
        for i in range(f + 1):
            gold_crack(m, f'c{i}', ((f / 2 - i) * 4.2, 3.6, 0), 6.4, .85, 3 + i * 5)
    return states('gold cracks: a loophole for each', 3, build)


@signs
def loophole_opens():
    """A body-high crack that splits open as he goes through it. Frames 0 closed, 1 2 opening, 3 through."""
    def build(m, f):
        k = (.12, .45, 1.0, 1.45)[f]
        rnd = np.random.RandomState(12)
        line = [p + (0, 15, 0) for p in crack_line(21, 26, 7, 9)]
        for s in (-1, 1):
            rim = [p + (s * 3.6 * k * math.sin(math.pi * i / 9) ** .7, 0, 0) for i, p in enumerate(line)]
            m.crack(f'e{s}', rim, 1.8, 'gold', 1.3, power=.35)
            m.crack(f'd{s}', [p + (s * .9, 0, .3) for p in rim], 1.6, 'gold_dark', 1.0, power=.35)
        for i in range(9):                                               # the light between the edges
            a, b = line[i], line[i + 1]
            half = 3.6 * k * math.sin(math.pi * (i + .5) / 9) ** .7
            m.panel(f'l{i}', (a + b) / 2 + (0, 0, .1), (0, 1, 0), (0, 0, -1), half * 2 + .3, abs(a[1] - b[1]) * 1.04, 'light', 'light')
        for i in range(12):                                              # splinters of the rule that was in the way
            p = line[1 + i % 8]
            s = 1 if i % 2 else -1
            far = 2 + k * (4 + 7 * rnd.rand())
            m.tile(f's{i}', p + (s * far, (rnd.rand() - .5) * 4 * k, -k * 5 * rnd.rand()), 1.0 + rnd.rand() * 1.2, tuple((rnd.rand(3) - .5) * 240 * k), face='@tile_wrong', rear='@tile_right', thick=.4)
        for i in range(7):                                               # rays
            y = 5 + i * 3.4
            s = 1 if i % 2 else -1
            m.slab(f'r{i}', (s * (3 + 11 * k), y + s * (i - 3) * .5 * k, -.4), (s * 1.0, y, -.4), .5 * min(1, k) + .06, .3, (0, 0, -1), 'light_gold')
    return frames('a loophole splits open', 4, build)


@signs
def misfire():
    """A tile over the head that turns the wrong way and pops. Frames 0 lies right, 1 turns, 2 wrong, 3 gone in pieces."""
    def build(m, f):
        spin, over = (0, 30, 75, 90)[f], (180, 110, 30, 0)[f]
        k = (0, .05, .15, 1.0)[f]
        for i in range(9):                                               # nine pieces that are one tile until they fly
            q = V(((1 - i % 3) * 2.7, (1 - i // 3) * 2.7, 0))
            far = q * 1.5 * k + V((0, 0, -4 * k * (i % 2)))
            with m.turned(place((0, 6, 0), z=spin, y=over)):
                with m.turned(place(tuple(q + far), x=80 * k * (i % 3 - 1), y=70 * k * (i // 3 - 1))):
                    u, v = (i % 3) / 3, (i // 3) / 3
                    m.brick(f't{i}', (-1.36, -1.36, -.6), (1.36, 1.36, .6), 'tile_back', {'north': ('@tile_wrong', u, v, u + 1 / 3, v + 1 / 3), 'south': ('@tile_right', 2 / 3 - u, v, 1 - u, v + 1 / 3)})
        for i in range(8):                                               # a little star of ruled lines
            a = i / 8
            d = V((math.sin(a * TAU), math.cos(a * TAU), 0))
            r0, r1 = 5.2 + 3 * k, 5.4 + (.2, 1.2, 3.4, 5.6)[f]
            m.slab(f'l{i}', V((0, 6, 0)) + d * r1, V((0, 6, 0)) + d * r0, .5, .5, (0, 0, -1), 'gold')
    return frames('something does not do what it should', 4, build)


# ------------------------------------------------------------------ on guard, bought, wishes

def book(m, name, c, w, h, thick, open_=0.0, cover='leather', trim='gold', pages='paper_edge', left=None, right=None):
    """A book standing upright with its back to +Z when shut ... open_ 1: both covers lie open toward the reader at -Z."""
    c = V(c, float)
    a = 90 - 82 * open_                                                  # each half against the front plane
    for s in (-1, 1):
        with m.turned(place(tuple(c + (0, 0, thick * .1)), y=s * a)):
            m.brick(f'{name}c{s}', (0 if s > 0 else -w, -h / 2, -.1), (w if s > 0 else 0, h / 2, .55), cover)
            body = lerp(thick / 2 - .5, thick * .42, open_)
            m.brick(f'{name}p{s}', (.3 if s > 0 else -w + .5, -h / 2 + .5, -body), (w - .5 if s > 0 else -.3, h / 2 - .5, -.05), pages,
                    {'north': (left if s > 0 else right) or 'ruled_paper'})
            for e in (-1, 1):
                x = s * (w - .7)
                m.brick(f'{name}k{s}{e}', (x - .75, e * (h / 2 - .7) - .75, .3), (x + .75, e * (h / 2 - .7) + .75, .85), trim)
    m.brick(name + 'back', tuple(c + (-lerp(thick / 2 + .3, .8, open_), -h / 2, .1)), tuple(c + (lerp(thick / 2 + .3, .8, open_), h / 2, 1.0)), cover)


@signs
def on_guard():
    """A small shut book over the head: this one does not fall for the same trick again yet."""
    m = Thing('a closed book: on guard against that trick')
    with m.turned(place((0, 4.6, 0), x=-12, y=0)):
        m.brick('front', (-3.6, -4.6, -1.6), (3.6, 4.6, -1.0), 'leather')
        m.brick('rear', (-3.6, -4.6, 1.0), (3.6, 4.6, 1.6), 'leather')
        m.brick('pages', (-3.3, -4.2, -1.0), (3.2, 4.2, 1.0), 'paper_edge')
        m.brick('spine', (3.0, -4.6, -1.6), (3.9, 4.6, 1.6), 'leather')
        for y in (-3, 0, 3):
            m.brick(f'band{y}', (2.9, y - .35, -1.8), (4.1, y + .35, 1.8), 'gold')
        for x, y in ((-3.1, 4.1), (-3.1, -4.1)):
            m.brick(f'k{y}', (x - .7, y - .7, -1.85), (x + .7, y + .7, 1.85), 'gold')
        m.brick('strap', (-4.0, -.8, -1.9), (-2.4, .8, 1.9), 'gold_dark')
        m.badge('eye', '@gold_eye', (.2, 0, -1.85), 4.4, .5)
    return m


BRIBES = {  # name: the icon on its coin, the metal of its rim
    'weaken': ('sword_bent', 'gold_dark'), 'charm': ('heart', 'wax'), 'arrogance': ('crown', 'gold_dark'), 'connection': ('knot', 'silver_dark'),
}


def coin(m, name, c, r, thick, look='gold', rim='gold_dark', pic=None, back=None, turned=0.0, pics=.0):
    """A coin standing up, its faces to the front and back, with a relief on each."""
    with m.turned(place(tuple(c), y=turned)):
        rows = 12
        for i in range(rows):
            y0, y1 = -r + 2 * r * i / rows, -r + 2 * r * (i + 1) / rows
            half = math.sqrt(max(0, r * r - ((y0 + y1) / 2) ** 2))
            m.brick(f'{name}_{i}', (-half, y0, -thick / 2), (half, y1, thick / 2), look)
        for s in (-1, 1):
            m.ring_of(f'{name}rim{s}', (0, 0, s * thick * .55), r * .95, r * .15, thick * .35, rim, 24, (0, 0, 1))
        if pic:
            m.badge(name + 'pic', '@' + pic, (0, pics * r, -thick * .56), r * 1.3, thick * .28)
        if back:
            with m.turned(place((0, 0, 0), y=180)):
                m.badge(name + 'bk', '@' + back, (0, pics * r, -thick * .56), r * 1.3, thick * .28)


def _bought(name):
    def build():
        m = Thing(f'the small coin of somebody who is bought: {name}')
        coin(m, 'coin', (0, 4.4, 0), 4.2, 1.1, rim=BRIBES[name][1], pic='ink_' + BRIBES[name][0], back='ink_coin')
        return m
    return build


for _name in BRIBES:
    add(signs, 'bought_' + _name, _bought(_name), f'The small coin of somebody who took the gift "{_name}".')


@signs
def wish():
    """A little gilt picture frame: in it, the thing somebody would like (the item itself is drawn into it by the screen)."""
    m = Thing('a picture frame for what somebody would like')
    m.brick('paper', (-4.6, 1.4, -.1), (4.6, 10.6, .6), 'paper')
    for s in (-1, 1):
        m.brick(f'h{s}', (-6, 6 + s * 5.4 - .8, -.8), (6, 6 + s * 5.4 + .8, .9), 'gold')
        m.brick(f'v{s}', (s * 5.4 - .8, .6, -.7), (s * 5.4 + .8, 11.4, .85), 'gold')
        m.brick(f'ih{s}', (-4.6, 6 + s * 4.5 - .2, -.5), (4.6, 6 + s * 4.5 + .2, .2), 'gold_dark')
        m.brick(f'iv{s}', (s * 4.5 - .2, 1.6, -.5), (s * 4.5 + .2, 10.4, .2), 'gold_dark')
        for e in (-1, 1):
            m.stud(f'k{s}{e}', (s * 5.5, 6 + e * 5.5, 0), 1.3, 'gold_dark')
    m.thread('cord', [(3.6, 12, .3), (0, 14.6, .3), (-3.6, 12, .3)], .4, 'rope')
    m.stud('nail', (0, 14.8, .2), .7, 'gold_dark')
    return m


# ------------------------------------------------------------------ rank

@signs
def strata():
    """Strata: layers of ruled stone, gold and paper in front of him, each smaller than the one behind it. Abilities of the weak stop on them.
    Frames 0 still, 1 struck: the layers give way, 2 they spring back."""
    def build(m, f):
        for q, (r, look, back, wide, high) in enumerate(((15, 'ruled_stone', 'black_edge', .44, 34), (19, 'ruled_gold', 'gold_dark', .30, 23), (23, 'ruled_paper', 'paper_edge', .17, 13))):
            push = (0, (2.0, 4.0, 6.4)[q], -(.8, 1.4, 2.0)[q])[f]
            cols, rows = (9, 7, 5)[q], (5, 3, 3)[q]
            for i in range(cols):
                for j in range(rows):
                    u, v = (i + .5) / cols * 2 - 1, (j + .5) / rows * 2 - 1
                    if abs(u) ** 3 + abs(v) ** 3 > 1.15:                 # rounded corners
                        continue
                    a = u * wide / 2
                    hit = math.exp(-(u * 1.4) ** 2 - (v * 1.4) ** 2)
                    d = polar(a, 1)
                    m.panel(f'p{q}{i}{j}', d * (r - push * hit - 1.6 * v * v) + (0, 16 + v * high / 2, 0), (0, 1, d[2] * v * .12), d + (0, v * .22, 0), math.tau * r * wide / cols * .95, high / rows * .95, look, back, .7, back)
    return frames('layers that the abilities of the weak do not get through', 3, build)


@signs
def weight():
    """How much more he weighs than you: one to four brass weights over the head. Frame n = n + 1 points."""
    def build(m, f):
        y = 0.0
        for i in range(f + 1):
            r = 5.6 - i * 1.0
            lathe(m, f'w{i}', [(r * .8, y + 2.7), (r, y + 2.3), (r, y + .4), (r * .86, y)], 'ruled_gold' if i % 2 else 'gold', 12)
            lid(m, f't{i}', (0, y + 2.7, 0), r * .82, 'gold_dark', segs=12)
            if i == 0:
                lid(m, 'under', (0, 0, 0), r * .86, 'gold_dark', (0, -1, 0), 12)
            y += 2.8
        lathe(m, 'neck', [(1.0, y + 1.6), (1.4, y)], 'gold_dark', 8)
        ball(m, 'knob', (0, y + 2.4, 0), 1.5, 'gold_bright', 8, 4)
    return states('weights: how far he stands above you', 4, build)


@signs
def ruled_lines():
    """The sign of the Pathway on the ground, 4 blocks wide: straight lines of small print that bend around the one who stands in them. Frames 0 straight, 1 bent."""
    def build(m, f):
        for i in range(11):
            y = (i - 5) * 5.2
            side = 1 if y > 0 or i == 5 else -1
            pts = []
            for j in range(17):
                x = 32 - j * 4
                r = math.hypot(x, y)
                push = max(0.0, 15 - abs(y)) * math.exp(-(x / 13) ** 2) * f
                pts.append(V((x, .35 + .1 * (i % 2), y + side * push)))
            edge = math.sqrt(max(0, 1 - (y / 32) ** 2))
            pts = [V((p[0] * edge, p[1], p[2])) for p in pts]
            for j in range(16):
                gap = (i * 5 + j * 3) % 7 == 0
                m.slab(f'l{i}_{j}', pts[j], pts[j + 1], (1.0 if i % 3 else 1.5) * (.3 if gap else 1), .3, (0, 1, 0), 'light_gold' if i % 3 else 'gold', ext=0 if gap else .15)
    return frames('ruled lines that bend around him', 2, build)


@signs
def page_turns():
    """A page is turned: the sound and the sign of a rule read another way. Frames 0 to 4."""
    def build(m, f):
        book(m, 'b', (0, 7, 2), 7.4, 11, 3, 1.0, left='@page', right='@page_script')
        a = math.radians((172, 130, 90, 50, 8)[f])
        curl = (.4, 1.6, 2.0, 1.6, .4)[f]
        for i in range(4):
            q0, q1 = i / 4, (i + 1) / 4
            at = lambda q: V((math.cos(a) * 7 * q, 7, .8 - math.sin(a) * 7 * q - curl * math.sin(math.pi * q)))
            p, r = at(q0), at(q1)
            d = r - p
            n = V((d[2], 0, -d[0]))
            m.panel(f'pg{i}', (p + r) / 2, (0, 1, 0), n, float(np.linalg.norm(d)) * 1.03, 10, ('@page', 1 - q1, 0, 1 - q0, 1), ('@page_script', q0, 0, q1, 1))
    return frames('a page of law is turned', 5, build)


@signs
def tile_wave():
    """What Disorder looks like in the air: a ring of tiles round a body, more and more of them wrong. Frames 0 1 2 (turn it with keys)."""
    def build(m, f):
        rnd = np.random.RandomState(31)
        for i in range(22):
            a = i / 22
            y = 5 + (i * 7) % 24
            r = 11 + rnd.rand() * 4
            d = rnd.rand(3) - .5
            wrong = i % 3 < 2
            with m.turned(place(tuple(polar(a + f * .02, r + f * 1.2, y + math.sin(i + f * 1.6) * 1.4)), y=-a * 360, about=(0, 0, 0))):
                m.tile(f'q{i}', (0, 0, 0), 2.6 + rnd.rand() * 1.2, tuple(d * (60, 60, 120) + V((40, 30, 95)) * f * (1 if i % 2 else -1)), face='@tile_wrong' if wrong else '@tile_right', rear='@tile_right' if i % 2 else '@tile_wrong', thick=.5)
    return frames('tiles that lie the wrong way', 3, build)
