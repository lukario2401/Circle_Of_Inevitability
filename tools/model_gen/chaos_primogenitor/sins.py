"""Key 7, Original Sin and what belongs to it: attacks that open an eye, six small beasts that were attacks, a sword that goes limp and bites, the
apple that shows how much sin is in somebody, one who grows younger until there is an egg. Shelf 'highest'. Pictures: highest_plates.py.

  beast_KIND             fire lightning frost dark light force: about 1 block long, feet at y 0 (light flies), front at -Z. Frames 0 1 2 3 4 = 0 a run
  sin_1 .. sin_7         the apple over a head, 1 block: 1 2 the body (red), 3 4 the mind (half black), 5 6 the spirit (black), 7 all three
"""
import math

import numpy as np

import forms_plates  # noqa: F401
import highest_plates  # noqa: F401
from forms import lerp
from kit import TAU, V, ball, ease, facing, lathe, lid, named, place, through, unit
from reality import Thing, crystal, frames, highest


# ------------------------------------------------------------------ attacks that live

def _attack_egg(m, name, c, r, open_, turn):
    """An egg with an eyelid: a slit, then an eye."""
    c = V(c, float)
    with m.turned(place(tuple(c), y=turn, about=(0, 0, 0))):
        lathe(m, name, [(r * .3, r * 1.3), (r * .78, r * .86), (r * 1.0, r * .1), (r * .8, -r * .66), (r * .36, -r * .98)], '@shell_cosmic', 9)
        lid(m, name + 't', (0, r * 1.3, 0), r * .32, 'eggshell', segs=6)
        lid(m, name + 'u', (0, -r * .98, 0), r * .38, 'eggshell_in', (0, -1, 0), 6)
        m.panel(name + 'eye', (0, r * .12, -r * 1.0), (0, 1, 0), (0, 0, -1), r * 1.44, r * .9, '@eye_born')
        for e in (-1, 1):
            grid = []
            for i in range(2):
                grid.append([V((x * r, r * (.12 + e * ((.5 if i == 0 else .46 * open_ * (1 - (x / .8) ** 2) - .02))), -r * (1.04 + .03 * i) + abs(x) * r * .14)) for x in (.8, .4, 0, -.4, -.8)])
            m.skin(f'{name}lid{e}', grid if e > 0 else grid[::-1], 'eggshell', closed=False, lap=1.05, lap_h=1.05)


@highest
def attack_eggs():
    """Seven eggs in a ring of 1.6 blocks, one for each attack that has not been struck yet; their eyes look outward. Frames 0 they sleep, 1 blink."""
    def build(m, f):
        for i in range(7):
            a = TAU * i / 7
            _attack_egg(m, f'egg{i}', (math.sin(a) * 25, 3.4 * math.sin(i * 2.1), -math.cos(a) * 25), 2.9, f if i % 3 == 0 else 0, -math.degrees(a))
            for k in range(3):                                         # a thread to the next: a wreath, all one brood
                b, c = a + TAU / 7 * (k / 3), a + TAU / 7 * ((k + 1) / 3)
                y = lambda t, j=i: lerp(3.4 * math.sin(j * 2.1), 3.4 * math.sin((j + 1) % 7 * 2.1), t) - 2.4 * math.sin(t * math.pi)
                p, q = V((math.sin(b) * 25, y(k / 3), -math.cos(b) * 25)), V((math.sin(c) * 25, y((k + 1) / 3), -math.cos(c) * 25))
                m.slab(f'thread{i}{k}', p, q, .7, .7, (0, 1, 0), 'pale_wood', ext=.2)
    return frames('attacks that have not hatched', 2, build)


@highest
def born_eye():
    """An eye that opens in an attack, 1 block, looking to the front and to the back. White: .color(). Frames 0 shut, 1 wide open, 2 narrow."""
    def build(m, f):
        o = (.03, 1.0, .5)[f]
        for s in (-1, 1):
            m.panel(f'eye{s}', (0, 8, -s * .3), (0, 1, 0), (0, 0, -s), 15, .1 + 9.6 * o, '@eye_born')
            for e in (-1, 1):                                          # tongues of what it is made of, along both lids
                for i in range(7):
                    x = (i - 3) * 2.1
                    y = 4.6 * o * max(0, 1 - (x / 7.4) ** 2)
                    way = unit(V((x * .16, e * 1.0, 0)))
                    long = (5.6 - abs(i - 3) * .7) * (.7 + .5 * o)
                    m.panel(f'lash{s}{e}{i}', V((x, 8 + e * y, -s * .15)) + way * long / 2, way, (0, 0, -s), 2.7, long, '@tongue_white', '@tongue_white')
    return frames('it opens an eye', 3, build)


# ------------------------------------------------------------------ six small beasts

def beast(kind):
    def made(build):
        named(f'beast_{kind}', lambda: frames(f'a small beast of {kind}', 5, lambda m, f: build(m, f * TAU / 4)), highest)
        return build
    return made


def _legs(q, long, high, places, hips=0.0):
    """Feet of something that runs: in front and behind by turns."""
    out = []
    for i, (x, y, z) in enumerate(places):
        p = q + (0, math.pi, math.pi, 0)[i % 4] + hips * (i > 1)
        out.append((V((x, y, z)), V((x * 1.1, .4 + high * max(0, -math.sin(p)), z - long * math.cos(p)))))
    return out


def _eyes(m, c, apart_, size, look='@eye_glint', tilt=0.0):
    for s in (-1, 1):
        m.panel(f'eye{s}', V(c, float) + (s * apart_, 0, 0), (0, 1, 0), (s * .55, .15, -1), size, size, look, None)


@beast('fire')
def _fire(m, q):
    """A fox: its coat burns, its tail is a flame."""
    up = .8 * abs(math.sin(q))
    line = [V((0, 8.6 + up, 6.5)), V((0, 9.2 + up + .5 * math.sin(q), 2)), V((0, 9.0 + up, -2.4)), V((0, 10.2 + up, -5.4))]
    m.tube('body', through(line, 5), lambda t: 2.5 + .7 * math.sin(t * 2.6), 'flame_mid', 7, up=(1, .1, 0))
    for i, (hip, foot) in enumerate(_legs(q, 4.6, 3.0, ((2, 7.4, -3.4), (-2, 7.4, -3.4), (2, 7.4, 5), (-2, 7.4, 5)))):
        knee = (hip + (0, up, 0) + foot) / 2 + (0, 0, -1.2 if i < 2 else 1.4)
        m.tube(f'leg{i}', [hip + (0, up, 0), knee, foot], lambda t: 1.4 - .7 * t, 'flame_deep', 5)
    with m.turned(place((0, up, 0), x=5 * math.sin(q), about=(0, 11, -6))):
        ball(m, 'head', (0, 11.6, -7.6), 3.0, 'flame_mid', 8, 4)
        m.fang('snout', (0, 10.9, -9.4), (0, -.16, -1), 5.0, 2.8, '@thorn_gold', (0, 0, 0), 2)
        for s in (-1, 1):
            m.fang(f'ear{s}', (s * 1.7, 13.4, -7.0), (s * .3, 1, .2), 4.6, 2.2, '@thorn_gold', (0, 0, 1), 2, thick=.5)
        _eyes(m, (0, 12.2, -10.0), 1.5, 1.7, '@eye_ember')
    for i in range(9):                                                 # its coat
        t = i / 8
        at = V((0, 11.2 + up - 1.2 * t, -5 + 11.5 * t))
        for k in (-1, 0, 1):
            m.panel(f'coat{i}{k}', at + (k * 1.7, 1.7 - abs(k) * 1.1, 1.2), (k * .55, .9, .75 + .2 * math.sin(q + i)), (1, 0, 0) if k == 0 else (k * .8, .2, -.5), 3.8, 5.6 - abs(k), '@ember_lick', '@ember_lick')
    for i in range(7):                                                 # and its tail
        t = i / 6
        a = .5 * math.sin(q + t * 2.4)
        at = V((a * 5 * t, 9.4 + up + 5.5 * t ** 1.4, 7 + 9.5 * t))
        size = 4.6 + 4.4 * math.sin(math.pi * (.25 + .7 * t))
        for n in ((1, 0, .1), (.1, .8, -.6)):
            m.panel(f'tail{i}{n[0]}', at, (a * .5, .5 + .5 * t, 1), n, size, size * 1.35, '@sun_fire', '@sun_fire')


@beast('lightning')
def _lightning(m, q):
    """A spider of sparks: eight legs, each of them a bolt; it is never quite where one looks."""
    j = V((1.0 * math.sin(q * 2), 7.6 + .7 * math.cos(q * 2), 0))
    ball(m, 'body', j + (0, .4, 2.6), 3.0, 'spark_deep', 7, 4)
    ball(m, 'core', j + (0, .4, 2.6), 3.3, 'spark_core', 5, 2, .3, 3)
    ball(m, 'head', j + (0, 0, -2.0), 2.0, 'spark_core', 7, 4)
    for i in range(8):
        s = 1 if i % 2 else -1
        a = (-.95 + .62 * (i // 2)) + .24 * math.sin(q + (i // 2 + (s > 0)) * math.pi)
        d = V((s * math.cos(a), 0, math.sin(a)))
        lift = 2.6 * max(0, math.cos(q + (i // 2 + (s > 0)) * math.pi))
        rnd = np.random.RandomState(i)
        pts = [j + d * 2, j + d * 6 + (0, 5.6 + rnd.rand() * 2, 0), j + d * 7.4 + (0, 2.6, 0), V((j[0], 0, j[2])) + d * 11.4 + (0, 5.2 + lift, 0), V((j[0], 0, j[2])) + d * 10.6 + (0, 3.4 + lift, 0), V((j[0], 0, j[2])) + d * (14 + 2 * rnd.rand()) + (0, lift * .8, 0)]
        for k in range(5):
            m.slab(f'leg{i}{k}', pts[k], pts[k + 1], .95 - .14 * k, .95 - .14 * k, (d[2], .3, -d[0]), 'spark_core' if k % 2 else 'spark_deep', ext=.15)
    for i in range(6):
        d = unit(V((math.sin(i * 2.4 + q), .8 * math.cos(i * 1.7), math.cos(i * 2.4 + q))))
        m.panel(f'spark{i}', j + (0, 1, 1) + d * 5.4, d, (d[2], .2, -d[0]), 4, 6, '@bolt', '@bolt')
    for k, (x, y) in enumerate(((.8, .8), (1.7, .2), (.6, -.4))):
        for s in (-1, 1):
            m.panel(f'eye{k}{s}', j + (s * x, y, -3.9 + .4 * x), (0, 1, 0), (s * .3, .1, -1), 1.0, 1.0, 'night', None)


@beast('frost')
def _frost(m, q):
    """A porcupine of ice."""
    up = .5 * abs(math.sin(q))
    c = V((0, 6.0 + up, 1))
    ball(m, 'body', c, 5.0, 'rime', 9, 4, .08, 2, .84)
    ball(m, 'head', c + (0, -.4, -5.0), 3.0, 'rime', 8, 4)
    m.fang('snout', c + (0, -1.0, -7), (0, -.1, -1), 3.4, 2.6, '@thorn_ice')
    ball(m, 'nose', c + (0, -1.3, -9.6), .7, 'ink', 5, 3)
    _eyes(m, c + (0, .7, -7.4), 1.5, 1.3)
    for i in range(26):
        y = 1 - 1.02 * (i + .5) / 26
        a = i * 2.39996
        d = V((math.cos(a) * math.sqrt(1 - y * y), y, math.sin(a) * math.sqrt(1 - y * y)))
        if d[2] < -.72:
            d = unit(d + V((0, .4, .9)))
        way = unit(d + V((0, .25, .8 + .2 * math.sin(q * 2 + i))))
        crystal(m, f'quill{i}', c + d * (4.4, 3.6, 4.4), c + d * (4.4, 3.6, 4.4) + way * (6.6 + 2.6 * math.sin(i * 1.9)), 1.0, '@ice_hide' if i % 2 else 'rime', 4, .6, seed=i)
    for i, (hip, foot) in enumerate(_legs(q, 2.2, 1.4, ((3, 4, -2.6), (-3, 4, -2.6), (3, 4, 3.6), (-3, 4, 3.6)))):
        m.tube(f'leg{i}', [hip + (0, up, 0), foot], lambda t: 1.4 - .3 * t, 'rime_deep', 5)


@beast('dark')
def _dark(m, q):
    """A cat: one sees its eyes; the rest of it one does not see, and that has the shape of a cat."""
    up = .6 * abs(math.sin(q))
    m.tube('body', through([(0, 9.4 + up, 6.5), (0, 9.0 + up, 2), (0, 9.6 + up, -3), (0, 11.0 + up, -5.6)], 5), lambda t: 2.3 + .5 * math.sin(t * 3), 'gloam', 7, up=(1, .1, 0))
    for i, (hip, foot) in enumerate(_legs(q, 4.4, 2.6, ((1.7, 8.4, -3.4), (-1.7, 8.4, -3.4), (1.7, 8.4, 5.4), (-1.7, 8.4, 5.4)))):
        m.tube(f'leg{i}', [hip + (0, up, 0), (hip + foot) / 2 + (0, 0, -.9 if i < 2 else 1.5), foot], lambda t: 1.3 - .5 * t, 'gloam', 5)
        m.panel(f'wisp{i}', foot + (0, 2.4, .8), (0, 1, .6), (1, 0, .1), 4.4, 6.4, '@smoke_wisp', '@smoke_wisp')
    h = V((0, 12.4 + up, -7.4))
    ball(m, 'head', h, 2.9, 'gloam', 8, 4, tall=.94)
    for s in (-1, 1):
        m.fang(f'ear{s}', h + (s * 1.7, 1.8, .4), (s * .25, 1, .05), 3.6, 2.2, '@thorn_night', (0, 0, 0), 2, thick=.5)
        for k in range(2):
            m.slab(f'whisker{s}{k}', h + (s * 1.4, -.8 - k * .4, -2.4), h + (s * 5.4, -.4 - k * 1.2, -2.0), .16, .16, (0, 1, 0), 'gloam_edge')
    _eyes(m, h + (0, .3, -2.75), 1.25, 2.1)
    line = [V((0, 9.6 + up, 7.4)), V((.8 * math.sin(q), 10.6 + up, 11)), V((1.8 * math.sin(q + .6), 14.6 + up, 13.4)), V((2.4 * math.sin(q + 1.2), 18.4 + up, 12.4)), V((2.2 * math.sin(q + 1.6), 20.6 + up, 9.6))]
    m.tube('tail', through(line, 7), lambda t: 1.1 - .5 * t, 'gloam', 5)
    for i in range(12):                                                # it does not end where it ends
        a = i * 2.39996
        t = (i + .5) / 12
        p = V((math.sin(a) * 2.2, 10.4 + up + math.cos(a) * 1.8, -5 + 12 * t))
        m.panel(f'smoke{i}', p + (math.sin(a) * 1.4, 1.8, 1.8), (math.sin(a) * .4, .7, .8), unit(V((math.cos(a), .2, .3))), 5.4, 7.4 + math.sin(q + i), '@smoke_rag', '@smoke_rag')


@beast('light')
def _light(m, q):
    """A thing with four wings and a long tail: more a letter of light than a bird. It flies, 0.7 blocks over the ground."""
    y = 13 + 1.1 * math.sin(q * 2)
    c = V((0, y, 0))
    ball(m, 'heart', c, 2.2, 'lumen', 8, 4)
    m.tube('neck', through([c + (0, .6, -1), c + (0, 2.6, -3.4), c + (0, 4.6, -4.4)], 3), lambda t: 1.3 - .4 * t, 'lumen', 6)
    ball(m, 'head', c + (0, 5.4, -5.2), 1.5, 'lumen', 7, 3)
    m.fang('beak', c + (0, 5.2, -6.3), (0, -.1, -1), 3.0, 1.1, '@thorn_gold')
    _eyes(m, c + (0, 5.7, -6.3), .8, 1.0, '@eye_glint')
    flap = math.sin(q)
    for s in (-1, 1):
        for k, (long, up, z) in enumerate(((15, .55, -1), (11, .05, 2.4))):
            e = up + .62 * flap * (1 if k == 0 else -.6)
            for j in range(4):                                         # each wing four feathers of light
                d = unit(V((s * 1.0, e - .22 * j, .12 + .34 * j)))
                m.leaf(f'wing{s}{k}{j}', c + (s * 1.2, 1.0 - k, z), c + (s * 1.2, 1.0 - k, z) + d * (long - 2.0 * j), 4.2, unit(V((-s * e, 1, 0))), '@feather_light', bend=1.4, fold=6, parts=2)
    for j in range(3):
        a = (j - 1) * .4
        m.leaf(f'tail{j}', c + (0, -.6, 1.6), c + (math.sin(a) * 7 + 1.2 * math.sin(q + j), -4.5 + 1.4 * math.cos(q + j), 15 + 3 * (j == 1)), 4.0, (0, 1, .3), '@feather_light', bend=1.6, fold=6, parts=3)
    m.panel('halo', c + (0, 5.6, -4.2), (0, 1, 0), (0, .25, 1), 8.6, 8.6, '@halo_soft', '@halo_soft')


@beast('force')
def _force(m, q):
    """A ram of nothing but air and dust: where it is, one sees the air bend."""
    up = .8 * abs(math.sin(q))
    line = through([(0, 8.6 + up, 7), (0, 9.4 + up, 2.6), (0, 9.8 + up, -2), (0, 9.8 + up, -5)], 6)
    for i, p in enumerate(line):                                       # its body is rings of air
        r = 3.0 + 1.4 * math.sin(.5 + i * .42)
        with m.turned(facing(p, unit(V((0, .16, -1))), i * 20)):
            lathe(m, f'ring{i}', [(r, .55), (r * 1.08, 0), (r, -.55)], 'gust', 10)
    m.tube('breath', line, 1.7, 'cloud', 6, up=(1, .1, 0))
    h = V((0, 10.6 + up + .8 * math.sin(q), -7.6))
    ball(m, 'head', h, 2.9, 'gust', 8, 4, tall=1.05)
    m.fang('snout', h + (0, -.8, -1.6), (0, -.5, -1), 3.8, 3.4, '@thorn_bone')
    _eyes(m, h + (0, .5, -2.5), 1.5, 1.2)
    for s in (-1, 1):                                                  # great horns, wound like snails
        pts = []
        for i in range(12):
            a = -.5 + i * .52
            r = 4.6 - .3 * i
            pts.append(h + V((s * (1.8 + .36 * i), 1.8 + math.cos(a) * r - 2.2, 1.6 + math.sin(a) * r)))
        m.tube(f'horn{s}', pts, lambda t: 1.5 * (1 - t) + .3, 'bone', 6, up=(1, .1, 0))
    for i, (hip, foot) in enumerate(_legs(q, 4.4, 2.6, ((2, 7.4, -4), (-2, 7.4, -4), (2, 7.4, 5.4), (-2, 7.4, 5.4)))):
        m.tube(f'leg{i}', [hip + (0, up, 0), (hip + foot) / 2 + (0, 0, -.8 if i < 2 else 1.2), foot], lambda t: 1.3 - .5 * t, 'gust', 5)
    for i in range(5):                                                 # the wind of its running
        a = i * TAU / 5 + .3
        p = V((math.sin(a) * 5.4, 9.6 + up + math.cos(a) * 4.6, 4))
        m.panel(f'wind{i}', p + (0, 0, 2.4), (0, 0, -1), (math.sin(a), math.cos(a), 0), 3.4, 13, '@smoke_wisp_white', '@smoke_wisp_white')


# ------------------------------------------------------------------ a sword that goes limp and bites

@highest
def limp_blade():
    """A sword that remembers it could be a snake: held at 8,8,8, its blade goes to the front. Frames 0 a sword, 1 its blade sinks, 2 it rears up and
    looks round at who holds it, 3 it bites, back over the hand, 4 hangs down, 5 a sword again."""
    ways = (
        [(0, 8, -2), (0, 11.4, -8), (0, 14.8, -14), (0, 18.2, -20), (0, 21.6, -26)],
        [(0, 8, -2), (.4, 9.6, -8), (1.0, 7.4, -14), (.4, 1.6, -17), (-.6, -3.6, -15.4)],
        [(0, 8, -2), (2.6, 7.8, -8), (3.2, 12.6, -11.6), (-.8, 18.0, -9.2), (-.6, 20.6, -3.0)],
        [(0, 8, -2), (2.2, 9.8, -6.4), (1.4, 15.4, -5.6), (-.4, 16.2, .6), (-.2, 11.4, 5.6)],
        [(0, 8, -2), (0, 8.4, -6.6), (0, 3.6, -8.8), (0, -3.6, -8.4), (0, -9.6, -7.8)],
        [(0, 8, -2), (0, 11.4, -8), (0, 14.8, -14), (0, 18.2, -20), (0, 21.6, -26)])

    def build(m, f):
        snake = (0, .4, 1, 1, .8, 0)[f]
        line = through(ways[f], 11)
        rows, sides = [], []
        for i, p in enumerate(line):
            t = i / 11
            way = unit(line[min(11, i + 1)] - line[max(0, i - 1)])
            side = unit(V((1, 0, 0)) - way * way[0])
            n = np.cross(way, side)
            w = lerp(2.1 - .7 * t if i < 11 else .15, 1.6 - .5 * t + .5 * (t > .85), snake) * (1 + .05 * snake * math.sin(i * 2))
            h = lerp(.5 if i < 11 else .1, 1.15 - .35 * t, snake)
            rows.append([p + side * math.cos(a) * w + n * math.sin(a) * h for a in np.arange(6) * TAU / 6])
            sides.append((way, side, n))
        m.skin('blade', rows[::-1], lambda r, c: ('@steel_scales', c / 6, r / 11, (c + 1) / 6, (r + 1) / 11), lap=1.04)
        way, side, n = sides[-1]
        head = line[-1]
        k = .05 + .95 * snake
        gape = (0, .1, .35, 1.0, .1, 0)[f]
        for e in (1, -1):                                              # two jaws
            d = unit(way + n * e * (.12 + .75 * gape))
            m.slab(f'jaw{e}', head + d * 4.4 * k, head - way * 1.0 * k + n * e * .3 * k, 2.8 * k, 1.0 * k, n * e, ('@steel_scales', .2, .1, .8, .25), edge='steel_dark')
            for s in (-1, 1):
                m.fang(f'fang{e}{s}', head + d * 3.7 * k + side * s * .9 * k, unit(-n * e + way * .1), (2.2 if e > 0 else 1.2) * k, .6 * k, '@thorn_bone')
        for s in (-1, 1):
            m.panel(f'eye{s}', head + way * 1.2 * k + side * s * 1.45 * k + n * .9 * k, n, unit(side * s + n * .5), 1.3 * k, 1.3 * k, '@eye_cold', None)
        for s in (-1, 1):                                              # a tongue
            m.slab(f'tongue{s}', head + way * 1.4 * k, head + way * (4.4 + 1.6 * gape) * k + side * s * .8 * k, .3 * k, .2 * k, n, 'velvet')
        m.slab('guard', (-5, 8, -1.2), (5, 8, -1.2), 1.5, 1.6, (0, 0, -1), 'brass')
        m.tube('grip', [(0, 8, -.8), (0, 6.6, 1.8), (0, 5.2, 4.4)], .8, 'leather', 6, up=(1, .1, 0))
        ball(m, 'pommel', (0, 4.9, 5.0), 1.3, 'brass', 6, 3)
    return frames('a sword that goes limp and bites', 6, build)


# ------------------------------------------------------------------ the apple

def _apple(a):
    """The outline of an apple cut through its core, r at the way a (0 above)."""
    top = math.cos(a)
    return 1 + .09 * abs(math.sin(a)) - .22 * math.exp(-((a % TAU if a % TAU < math.pi else TAU - a % TAU) / .34) ** 2) - .10 * math.exp(-((abs(a % TAU - math.pi)) / .3) ** 2) + .03 * top


def _half(m, name, c, r, skin, cut, z0, z1, turn=0.0, cuts=(1, 1), tilt=0.0):
    """A slice of an apple between two cuts (front z0, back z1), its core upright; cut: the picture of what is in it."""
    n = 14
    with m.turned(place(tuple(c), y=turn, z=tilt, about=(0, 0, 0))):
        zs = np.linspace(z1, z0, 5)
        k = [math.sqrt(max(.0, 1 - (z / 1.12) ** 2)) for z in zs]
        rings = [[V((-math.sin(a) * _apple(a) * r * q, math.cos(a) * _apple(a) * r * q, z * r)) for a in np.arange(n) * TAU / n] for z, q in zip(zs, k)]
        m.skin(name, rings, lambda i, c_: (skin, .5 - .5 * abs(((c_ + .5) / n * 2) % 2 - 1) * .98, i / 4, .5 - .5 * abs(((c_ + .5) / n * 2) % 2 - 1) * .98 + .12, (i + 1) / 4) if skin[0] == '@' else skin, lap=1.05, lap_h=1.03)
        for z, q, s, on in ((zs[0], k[0], 1, cuts[1]), (zs[-1], k[-1], -1, cuts[0])):
            if on:
                w = r * q * 2.3
                m.panel(f'{name}cut{s}', (0, 0, z * r + s * .05), (0, 1, 0), (0, 0, s), w, w * .97, cut, None)
            else:
                lid(m, f'{name}end{s}', (0, 0, z * r), r * q * 1.02, {'@apple_skin': 'apple_red', '@apple_half': 'apple_red', '@apple_foul': 'apple_black'}[skin], (0, 0, s), 14)


def _stalk(m, c, r, leaf='@leaf_young', look='bark_dark'):
    c = V(c, float)
    m.tube('stalk', [c + (0, r * .7, 0), c + (0, r * 1.1, 0), c + (r * .16, r * 1.5, 0)], lambda t: r * (.07 + .04 * t), look, 5)
    m.leaf('leaf', c + (r * .05, r * 1.15, 0), c + (r * .95, r * 1.55, -.1), r * .5, (-.3, 1, -.3), leaf, bend=r * .08, parts=2)


def _sin(count):
    skin = ('@apple_skin', '@apple_half', '@apple_foul')[min(2, (count - 1) // 2)]
    cut = ('@cut_star', '@cut_mind', '@cut_spirit')[min(2, (count - 1) // 2)] if count < 7 else '@cut_lit'

    def one():
        m = Thing(f'{count} of seven sins, over a head. Spin it slowly')
        c = V((0, 9, 0))
        r = 6.6 if count < 7 else 7.4
        _half(m, 'apple', c, r, skin, cut, -.52, .52)
        _stalk(m, c, r, ('@leaf_young', '@leaf_dead', '@leaf_dead', '@leaf_dead')[(count - 1) // 2])
        for i in range(3 if count == 7 else 0):                        # light breaks out of its star
            a = i * math.pi / 3 + .26
            for s in (-1, 1):
                m.panel(f'glow{i}{s}', c + (0, 0, s * 4.4), (math.cos(a), math.sin(a), 0), (0, 0, s), 5, 19, '@star', None)
        for i in range(7):                                             # seven seeds round it; so many are awake
            a = TAU * i / 7
            p = c + V((math.sin(a) * 13.2, math.cos(a) * 13.2, 0))
            lit = i < count
            with m.turned(facing(p, (math.sin(a), math.cos(a), 0), 0)):
                r = 1.7 if lit else 1.0
                lathe(m, f'seed{i}', [(r * .12, r * 1.7), (r * .7, r * .5), (r * .8, -r * .4), (r * .3, -r * 1.2)], ('lilac' if count == 7 else 'lumen') if lit else 'apple_black', 6)
        for i in range(count):                                         # roots take it, one more for each
            a = math.pi + (i - (count - 1) / 2) * .5
            p = lambda q, r_, z=0.0: c + V((math.sin(q) * r_, math.cos(q) * r_, z))
            m.root(f'root{i}', through([p(a, 12.4, 1.2 * (-1) ** i), p(a + .2, 9.6, 3.6 * (-1) ** i), p(a - .1, 7.2, 4.6 * (-1) ** i), p(a - .5, 4.6, 5.0 * (-1) ** i)], 5), 1.0, .25, 'apple_black', 5)
        return m
    return one


for _n in range(1, 8):
    named(f'sin_{_n}', _sin(_n), highest)


@highest
def sin_crown():
    """Over who lays the first sin on everyone: a great apple falls open, 3 blocks wide, black twigs behind it. Its middle at 8,8,8; front and back
    alike. Frames 0 shut, 1 open, 2 open wider."""
    def build(m, f):
        o = (0, 1, 1.25)[f]
        c = V((0, 8, 0))
        for s in (-1, 1):                                              # two halves, like a book that is opened to the front
            with m.turned(place((s * 8.4 * o, 0, 1.5 * o), y=s * (90 - 74 * o), about=(0, 8, 0))):
                _half(m, f'half{s}', c, 10.0, '@apple_skin' if s > 0 else '@apple_half', '@cut_star' if s > 0 else '@cut_lit', -.02, .72, cuts=(1, 0))
        for i in range(7):                                             # seven seeds have come out of it, seven twigs behind them
            a = (i - 3) * .52
            d = V((math.sin(a), math.cos(a), 0))
            p = c + d * (4 + 17 * o) + (0, 0, 2)
            with m.turned(facing(p, d, 0)):
                r = .6 + 1.7 * o
                lathe(m, f'seed{i}', [(r * .12, r * 1.7), (r * .7, r * .5), (r * .8, -r * .4), (r * .3, -r * 1.2)], 'lumen' if i % 2 else 'lilac', 6)
            side = V((d[1], -d[0], 0)) * (-1) ** i
            pts = through([c + d * 4 + (0, 0, 5), c + d * (5 + 9 * o) + side * 2.4 * o + (0, 0, 5), c + d * (5 + 16 * o) - side * 1.2 * o + (0, 0, 4), c + d * (5 + 23 * o) + side * 2 * o + (0, 0, 3)], 5)
            m.root(f'twig{i}', pts, 1.5, .3, 'ink', 5)
            m.thorns(f'thorn{i}', pts, 3.0 * o + .1, 1.2, 5, '@thorn_ink', seed=i, r=.6)
        m.root('stalk', [c + (0, 8, 1.5), c + (.4, 12, 1.5), c + (1.6, 15, 1.5)], .8, 1.0, 'bark_dark', 5)
    return frames('original sin', 3, build)


@highest
def sin_root():
    """A black root that runs out over the land, 8 blocks long from its back (+Z) to its front, half in the ground, side roots and thorns, a few
    seeds of light on it. Lay one after another: .scale(thick, thick, how long / 8), .pivot(8, 0, 72). Frames 0 nothing yet, 1 half, 2 all of it."""
    path = np.array(through([V((0, .6, 64)), V((4.5, 2.4, 44)), V((-3.5, 1.2, 24)), V((-5, 3.4, 4)), V((3, 1.4, -18)), V((4.5, 3.0, -40)), V((0, .6, -64))], 25))
    along = np.linspace(0, 1, len(path))
    at = lambda t: V([np.interp(t, along, path[:, j]) for j in range(3)])

    def build(m, f):
        g = (.03, .5, 1)[f]
        m.root('main', [at(t * g) for t in np.linspace(0, 1, 15)], 5.4, 5.0 if f == 2 else 1.0, '@root_sin', 6, squash=.8)
        for i, t in enumerate((.1, .22, .33, .45, .56, .68, .8, .9)):
            k = max(.02, min(1.0, (g - t) * 3.2 + (.25 if f == 2 else 0)))
            s = (-1) ** i
            p, long = at(min(t, g)), 21 + 11 * math.sin(i * 1.9) ** 2
            pts = [p + V((s * long * q * (1 - .12 * q), 1.5 * math.sin(q * 3.1) - .8 * q, -long * .8 * q ** 1.5 + 3 * math.sin(q * 6 + i))) * k for q in np.linspace(0, 1, 6)]
            m.root(f'side{i}', pts, 2.8 * (.3 + .7 * k), .35, '@root_sin', 5, squash=.8)
            twig = [pts[2], pts[2] + V((s * 4, 1.6, 3)) * k, pts[2] + V((s * 10, .4, 4.5)) * k]
            m.root(f'twig{i}', twig, 1.3 * k + .1, .25, 'ink', 4)
        for i, t in enumerate(np.linspace(.06, .94, 11)):
            up = 1.0 if g > t else .02
            p = at(min(t, g)) + (0, 3.4, 0)
            lean = V((math.sin(i * 2.4) * .8, 1, math.cos(i * 2.4) * .5))
            m.panel_thorn(f'thorn{i}', p, unit(lean), 5.6 * up, 2.4 * up, '@thorn_ink')
        for i, t in enumerate((.17, .5, .84)):                         # what it is all about
            up = 1.0 if g > t else .02
            p = at(min(t, g)) + (0, 4.6 * up, 0)
            ball(m, f'seed{i}', p, 1.7 * up, 'lilac', 6, 4, tall=1.6)
    return frames('it runs out under everything', 3, build)


@highest
def ink_veins():
    """What it does to a body: ink climbs up it, thin as roots, 1 x 2 blocks. Frames 0 at its feet, 1 half, 2 over its head."""
    def build(m, f):
        g = (.08, .6, 1)[f]
        for i in range(11):
            a0 = TAU * i / 11
            top = 24 + 10 * math.sin(i * 2.1) ** 2
            pts = []
            for t in np.linspace(0, g, 8):
                y = t * top
                a = a0 + .7 * math.sin(t * 5 + i) + .35 * math.sin(t * 13 + i * 2)
                r = float(np.interp(y, (0, 12, 14, 23, 25, 34), (6.6, 6.9, 8.6, 9.2, 5.7, 5.8)))
                pts.append(V((math.sin(a) * r, y, math.cos(a) * r)))
            for k in range(7):
                p, q = pts[k], pts[k + 1]
                d = unit((p + q) / 2 * (1, 0, 1))
                m.slab(f'vein{i}{k}', p, q, 1.5 - .16 * k, .5, d, 'ink' if k % 2 else 'apple_black', ext=.2)
            for k in (2, 5):
                d = unit(pts[k] * (1, 0, 1))
                s = V((d[2], 0, -d[0])) * (-1) ** k
                m.slab(f'twig{i}{k}', pts[k], pts[k] + (s * 3.4 + (0, 3.4, 0) - d * .4) * (g if k == 5 else 1), .7, .4, d, 'ink')
    return frames('ink in its veins', 3, build)


# ------------------------------------------------------------------ younger and younger

@highest
def year():
    """One year of a life, a ring of a tree, flat, 2 blocks wide. White: .color(). .unshaded().seeThrough()"""
    m = Thing('a year')
    m.panel('ring', (0, 0, 0), (0, 0, -1), (0, 1, 0), 32, 32, '@year_ring', '@year_ring')
    return m


def _shell_cells(rows=9, cols=14):
    """The cells of an egg round a body 1 x 2 blocks: where, which way, how big, its place in the picture."""
    out = []
    for r in range(rows):
        t0, t1 = r / rows, (r + 1) / rows                              # from below up
        prof = lambda t: (math.sin(math.pi * (.03 + .94 * t)) ** .8 * (13.4 - 3.0 * t), 36.0 * (.5 - .5 * math.cos(math.pi * (.03 + .94 * t))) - 1)
        n = max(6, round(cols * prof((t0 + t1) / 2)[0] / 12))
        for c in range(n):
            a = (c + .5 * (r % 2)) / n * TAU
            (r0, y0), (r1, y1) = prof(t0), prof(t1)
            d = V((math.sin(a), 0, -math.cos(a)))
            p0, p1 = d * r0 + (0, y0, 0), d * r1 + (0, y1, 0)
            out.append((r, c, n, a, (p0 + p1) / 2, unit(p1 - p0), unit(np.cross(p1 - p0, np.cross(p1 - p0, d))) * -1, 2 * math.pi * max(r0, r1) / n, float(np.linalg.norm(p1 - p0))))
    return out


@highest
def unborn_shell():
    """A shell closes round somebody who grows younger, 1 x 2 blocks. Frames 0 nothing yet, 1 .. 5 it is that far, 6 it bursts."""
    def build(m, f):
        g = (0, .22, .42, .62, .82, 1.0, 1.0)[f]
        for r, c, n, a, p, up, nrm, w, h in _shell_cells():
            rnd = np.random.RandomState(r * 31 + c)
            jag = .13 * math.sin(a * 3 + 1) + .07 * math.sin(a * 7 + r)
            o = ease(r / 9 - .02 + jag * .7, r / 9 + .12 + jag * .7, g * 1.12)
            k = .05 + .95 * o
            q = p + nrm * 5 * (1 - o) - (0, 7 * (1 - o), 0)
            if f == 6:
                q = p + nrm * (20 + 16 * rnd.rand()) + (0, 7 * rnd.rand(), 0)
                up_ = unit(up + V(rnd.rand(3) - .5) * 1.8)
                nn = unit(nrm - up_ * (up_ @ nrm))
                k = .8
            else:
                up_, nn = up, nrm
            v0, v1 = 1 - (r + 1) / 9, 1 - r / 9
            m.panel(f'cell{r}_{c}', q, up_, nn, w * 1.05 * k, h * 1.06 * k, ('@shell_cosmic', c / n, v0, (c + 1) / n, v1), 'eggshell_in', .9, 'eggshell_in')
        for i in range(9):                                             # roots hold it from below
            a = TAU * i / 9 + .2
            d = V((math.sin(a), 0, math.cos(a)))
            o = min(1, g * 1.5) * (1 if f < 6 else .6)
            side = V((d[2], 0, -d[0])) * (-1) ** i
            pts = [d * 17 + (0, -1, 0), d * lerp(16.4, 12.6, o) + (0, .1 + 3.4 * o, 0), d * lerp(16, 13.4, o) + (0, .1 + 9 * o, 0) + side * 2.4 * o, d * lerp(15.8, 13.8, o) + (0, .1 + (13 + 3 * (i % 3)) * o, 0) + side * 5 * o]
            m.root(f'root{i}', pts, .3 + 1.5 * o, .3, '@root_skin', 5)
    return frames('a shell closes', 7, build)


@highest
def unborn_egg():
    """There it lies: an egg held by roots, with a crack in it and a small star inside, 1 block. The sign of the pathway. Rock it with .pitch."""
    m = Thing('an egg held by roots')
    prof = [(1.5, 15.9), (3.6, 14.4), (5.2, 11.6), (5.9, 8.4), (5.5, 5.2), (3.8, 2.8), (1.6, 1.7)]
    skip = {(1, 7), (2, 7), (2, 8), (3, 8), (3, 7)}
    n = 14
    grid = [[V((-math.sin(a) * r, y, -math.cos(a) * r)) for a in (np.arange(n) - 7.5) * TAU / n] for r, y in prof]
    m.skin('egg', grid, lambda r, c: ('@shell_cosmic', c / n, r / 6, (c + 1) / n, (r + 1) / 6), back='night', lap=1.03, skip=skip)
    lid(m, 'top', (0, 15.9, 0), 1.6, 'eggshell', segs=8)
    lid(m, 'under', (0, 1.7, 0), 1.7, 'eggshell_in', (0, -1, 0), 8)
    for i, (x, y, l, s) in enumerate(((-1.9, 12.6, 4, 30), (1.5, 12.2, 3.4, -50), (2.7, 7.0, 4, 10), (-1.6, 6.0, 3.6, 60))):     # splinters round the hole
        with m.turned(place((x, y, -6.2 + abs(x) * .3), z=s, about=(0, 0, 0))):
            m.slab(f'splinter{i}', (0, l / 2, 0), (0, -l / 2, 0), 1.3, .5, (0, 0, -1), 'eggshell')
    for i in range(8):
        a = TAU * i / 8 + .3
        d = V((math.sin(a), 0, math.cos(a)))
        side = V((d[2], 0, -d[0])) * (-1) ** i
        m.root(f'root{i}', through([d * 9.6 + (0, -.8, 0), d * 7.2 + (0, 1.2, 0), d * 6.6 + (0, 4.4, 0) + side * .8, d * 6.7 + (0, 6.6 + 1.4 * (i % 3), 0) + side * 2.6], 5), 1.3, .3, '@root_skin', 5)
        if i % 2:
            m.leaf(f'leaf{i}', d * 7.0 + (0, 4, 0), d * 10 + (0, 6.4, 0) + side * 2, 2.6, (0, 1, .1), '@leaf_young', parts=1)
    return m


@highest
def unborn_star():
    """The star in it, and the light that comes out of the crack (.unshaded().seeThrough())."""
    m = Thing('a small star')
    for i, n_ in enumerate(((0, 0, 1), (1, 0, 0))):
        m.panel(f'star{i}', (0, 9, -1.5), (0, 1, 0), n_, 9, 9, '@star', '@star')
    m.panel('out', (.2, 9.6, -6.6), (0, 1, 0), (0, 0, -1), 8, 9, '@star', None)
    return m
