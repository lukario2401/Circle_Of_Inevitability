"""Shelf 'fate': key 1, Destiny and the Spirit World. Spirit Vision, the coin, the dowsing rod, dreams, fate that is jammed, the way through the Spirit World, the Seven Lights,
and what comes true when the Fool says it."""
import math

import numpy as np

import textures  # noqa: F401
from common import SEVEN, confetti, drops, eye, fire, fog_skin, fool_eye, outline_of_lie, rays, scatter, seam, shards, small_eye, tentacle
from kit import LOOKS, TAU, Thing, V, add, ball, ease, frames, front_to, lathe, lerp, lid, looks, place, polar, pose, shelf, states, through, unit  # noqa: F401
from plates import LIGHTS

fate = shelf('fate')


# ------------------------------------------------------------------ Spirit Vision

@fate
@looks('g')
def spirit_vision():
    """Spirit Vision: two fingers have tapped the brow, and a second pair of lids opens there. In front of the brow (scale 0.5). Frames: it opens (0 to 7)."""
    def build(m, f):
        t = ease(0, 1, f / 7)
        eye(m, 'e', (0, 0, 0), 9, t, (.3 * math.sin(t * 5), 0), h=5.6, iris='@iris_yellow', cols=8, lashes=0, rim='yellow')
        m.loop('a', (0, 0, .4), 6.2 + 2.6 * t, .35, 'yellow_light', deep=.4, segs=22)
        rays(m, 'r', (0, 0, .5), 14, 6.4, 6.6 + 5 * t, .6, 'yellow_light', seed=3)
    return frames('a second sight opens', 8, build)


@fate
@looks('gs')
def aura():
    """The colour round somebody that shows how healthy they are: a thin skin of light in the shape of a person. Frame n: 0 well (green), 1 hurt (yellow), 2 badly hurt (orange), 3 near death (red), 4 magical (violet), 5 dead or a puppet (gray)."""
    looks_ = ('light_green_thin', 'light_yellow_thin', 'light_orange_thin', 'light_red_thin', 'light_violet_thin', 'fog_veil')

    def build(m, f):
        rows = [(35, 1.0), (34, 4.4), (29, 5.4), (25, 4.4), (23, 9.0), (18, 10.4), (11, 9.6), (6, 7.6), (0, 7.8)]
        grid = [[V((-math.sin(a) * r, y, -math.cos(a) * r * .62)) for a in (i / 14 * TAU for i in range(14))] for y, r in rows]
        m.skin('s', grid, looks_[f], lap=1.03, lap_h=1.02)
        solid = looks_[f].replace('_thin', '').replace('_veil', '_light')
        for i in range(9):
            p = polar(i / 9, 10.2 if i % 2 else 9.0)
            y = 4 + (i * 11) % 27
            m.ray(f'r{i}', p + V((0, y, 0)), p * 1.12 + V((0, y + 5, 0)), 1.0, solid, .4, polar(i / 9, 1), parts=2)
    return states('the colour round somebody', 6, build)


@fate
@looks('g')
def mood():
    """What somebody feels, over their head: frame 0 red flames (angry), 1 a yellow star that trembles (afraid), 2 a still blue drop (calm)."""
    def build(m, f):
        if f == 0:
            for i in range(5):
                a = (i - 2) * .42
                m.ray(f'r{i}', (math.sin(a) * 1.6, -1.6, 0), (math.sin(a) * 4.6, 3.6 - abs(i - 2) * .9 + 1.4 * (i == 2), 0), 2.6, 'light_red', 1.2, parts=3)
            m.stud('c', (0, -.9, 0), 1.6, 'light_orange')
        elif f == 1:
            m.star('s', (0, 0, 0), 4.6, 'light_yellow', 7, w=1.8, thick=1.0, short=.5)
        else:
            ball(m, 'd', (0, -.6, 0), 2.5, 'light_blue', 9, 6)
            m.ray('t', (0, 1.0, 0), (0, 5.0, 0), 3.0, 'light_blue', 1.8, parts=3)
            m.ring_of('r', (0, -2.6, 0), 4.0, .25, .4, 'light_blue_thin', 16)
    return states('what somebody feels', 3, build)


@fate
@looks('gs')
def moment_ahead():
    """From Sequence 2 on: the pale image of what somebody will do a second from now (a person about to strike). Turn it like them and set it where they will be. Frames glide."""
    def build(m, f):
        t = f / 5
        j = pose('strikes', hand_r=(-5 + .6 * math.sin(t * TAU), 24, -9 - .8 * math.cos(t * TAU)))
        m.doll('d', j, 'white_thin', 'fog_veil', 'white_thin')
    return frames('what it will do a second from now', 5, build)


# ------------------------------------------------------------------ the coin

def _coin(m, name, c, normal, up=(0, 1, 0), r=4.0, front='@coin_heads', back='@coin_tails'):
    with m.turned(front_to(c, normal, up)):
        n = 12
        for i in range(n):
            a = (i + .5) / n * TAU
            d = V((math.sin(a), math.cos(a), 0))
            m.slab(f'{name}e{i}', V((math.sin(a - TAU / n / 2), math.cos(a - TAU / n / 2), 0)) * r * .965, V((math.sin(a + TAU / n / 2), math.cos(a + TAU / n / 2), 0)) * r * .965, .5, r * .15, d, 'gold_dark' if i % 2 else 'gold', ext=.05)
        m.panel(name, (0, 0, 0), (0, 1, 0), (0, 0, -1), r * 2, r * 2, front, back, r * .12, False) if False else None
        for s, pic in ((-1, front), (1, back)):
            m.panel(f'{name}s{s}', (0, 0, s * r * .085), (0, 1, 0), (0, 0, s), r * 2, r * 2, pic)


@fate
def coin():
    """The coin on a table: it spins on its edge and doesn't fall. An eighth of a turn from frame to frame (it begins again after 8). 8 units wide."""
    def build(m, f):
        a = f / 8 * TAU
        _coin(m, 'c', (0, 4.05, 0), (math.sin(a), 0, -math.cos(a)))
    return states('a coin that spins and does not fall', 8, build)


@fate
def coin_flips():
    """It is thrown from the thumb: up, turning over and over, and down again. 12 pictures, the coin rises 1.5 blocks and comes back at frame 11."""
    def build(m, f):
        t = f / 11
        a = t * TAU * 3.5
        _coin(m, 'c', (0, 1 + 96 * t * (1 - t), 0), (0, math.sin(a), -math.cos(a)), (0, math.cos(a), math.sin(a)))
    return states('a coin is thrown', 12, build)


@fate
def coin_falls():
    """The answer. Frame 0 heads (yes), 1 tails (no), 2 it stays on its edge (it will be close)."""
    def build(m, f):
        if f < 2:
            _coin(m, 'c', (0, .4, 0), (0, 1, 0), (0, 0, -1), 4.0, *(('@coin_heads', '@coin_tails') if f == 0 else ('@coin_tails', '@coin_heads')))
        else:
            _coin(m, 'c', (0, 4.0, 0), (1, 0, .3))
    return states('the coin has fallen', 3, build)


@fate
def coin_turned():
    """A hand that nobody sees turns the coin over: it stands on its edge for a moment, golden cracks run over the ground from it, and the other side is up. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        a = ease(.1, .8, t) * math.pi
        h = .4 + 3.8 * math.sin(a)
        _coin(m, 'c', (0, h, 0), (0, math.cos(a), math.sin(a) + 1e-3), (0, -math.sin(a) - 1e-3, -math.cos(a)))
        q = ease(.5, 1, t)
        for i in range(7):
            b = i / 7 + .03
            pts = [polar(b, 3.4, .15), polar(b + .03, 4 + 5 * q, .15), polar(b - .02, 4.4 + 11 * q, .15), polar(b + .02, 5 + 17 * q, .15)]
            m.crack(f'k{i}', pts, .9 * q + .03, 'yellow_light', .3, (0, 1, 0))
    return frames('the coin is turned over', 10, build)


# ------------------------------------------------------------------ the dowsing rod

def _rod(m, name, bend=0.0, side=0.0, look='wood', shake=0.0):
    tip = V((side * 2.2, -bend * 2.6, -14 + abs(bend) * 1.4))
    fork = V((side * .4, 0, -4.4))
    m.limb(name + 't', through([fork, lerp(fork, tip, .5) + V((0, .5 * bend, 0)), tip], 5), 1.0, .5, look, 6)
    for s in (-1, 1):
        m.limb(f'{name}a{s}', through([fork, (s * 3.2 + side * .2, .4, -.6), (s * 4.6, .3 + shake * s, 4.6)], 5), .85, .6, look, 6)
        m.ring_of(f'{name}g{s}', (s * 4.4, .3 + shake * s, 3.4), .95, 2.2, .3, 'leather', 7, (s * .3, 0, 1))
    m.stud(name + 'k', tuple(tip + V((0, .2, 1.2))), .6, 'bark')
    return tip


@fate
def rod():
    """The dowsing rod: a forked stick, held at its two ends, its point to the front. Frames: it trembles."""
    def build(m, f):
        s = math.sin(f / 4 * TAU)
        _rod(m, 'r', .15 * s, .12 * math.cos(f / 4 * TAU), shake=.1 * s)
    return frames('a forked stick', 4, build)


@fate
def rod_pulls():
    """It has found something: its point is pulled to the front and down, a pale thread of light runs from it. Frames pull."""
    def build(m, f):
        t = f / 6
        b = .75 + .25 * abs(math.sin(t * TAU))
        tip = _rod(m, 'r', b, .1 * math.sin(t * TAU * 2), shake=.2 * math.sin(t * TAU * 2))
        for i in range(6):
            q = (i + t * 2 % 1) / 6
            p = tip + V((0, -.8 * q, -14 * q))
            m.slab(f'l{i}', p, p + V((0, -.08, -1.3)), .42 * (1.05 - q), .42 * (1.05 - q), (0, 1, 0), 'yellow_light')
    return frames('the stick is pulled', 6, build)


@fate
@looks('gs')
def rod_way():
    """The way to what it has found: small golden marks that run along the ground, 1 block long to the front. From Sequence 5 a black thread lies between them. Frames run."""
    def build(m, f):
        t = f / 6
        for i in range(4):
            z = -16 * ((i + t) / 4)
            k = math.sin(math.pi * (i + t) / 4) ** .5 + .05
            for s in (-1, 1):
                m.slab(f'a{i}{s}', (0, .3, z - 1.7 * k), (s * 1.6 * k, .3, z + .4 * k), .6 * k, .3, (0, 1, 0), 'yellow_light', ext=.05)
        for i in range(6):
            p = lambda q: V((.35 * math.sin(q * TAU * 1.5), .22, -16 * q))
            m.slab(f't{i}', p(i / 6), p((i + 1) / 6), .22, .2, (0, 1, 0), 'thread', ext=.05)
    return frames('the way the stick shows', 6, build)


@fate
@looks('g')
def rod_found():
    """Here it is: a golden ring closes round the thing (1 block large), a mark points down at it. Frames glide. Seen through walls."""
    def build(m, f):
        t = f / 6
        for i in range(2):
            a = 11 + 1.2 * math.sin(t * TAU + i * math.pi)
            m.ring_of(f'r{i}', (0, 4 + 8 * i, 0), a, .5, .5, 'yellow_light', 24)
        y = 20 + 1.6 * math.sin(t * TAU)
        for i in range(4):
            d = polar(i / 4, 1)
            m.ray(f'p{i}', V((0, y + 4.6, 0)) + d * 1.6, (0, y - 1.5, 0), 2.4, 'yellow_light', .5, d, parts=2)
    return frames('here it is', 6, build)


# ------------------------------------------------------------------ dreams

@fate
@looks('gs')
def dream():
    """Dream Divination: over somebody who sleeps or sits with closed eyes a gray cloud with a clear middle, in which the dream is seen. Four large, one small ring of haze under it. Frames glide; the picture stands at (0, 14, 0)."""
    def build(m, f):
        t = f / 6
        k = 1 + .03 * math.sin(t * TAU)
        m.panel('h', (0, 14, 0), (0, 1, 0), (0, 0, -1), 32 * k, 24 * k, '@dream_haze', '@dream_haze')
        for i in range(10):
            a = i / 10 * TAU
            p = V((math.sin(a) * 13.4, 14 + math.cos(a) * 9.6, .6 * math.sin(t * TAU + i)))
            ball(m, f'c{i}', tuple(p), 2.6 + .5 * math.sin(t * TAU + i * 2), 'fog_thin', 7, 4)
        for i in range(3):
            ball(m, f's{i}', (-3 + 2.0 * i + .3 * math.sin(t * TAU + i), -6 + 3.0 * i, 0), .8 + .7 * i, 'fog_thin', 7, 4)
    return frames('a dream', 6, build)


_LOOK = {'stands': {}, 'talks': dict(elbow_r=(-6.6, 19, -2.6), hand_r=(-5, 22, -6)), 'kneels': dict(hip=(0, 7, 0), chest=(0, 16, -.6), neck=(0, 19, -.8), head=(0, 22.6, -2), shoulder_l=(4.6, 18, -.6), shoulder_r=(-4.6, 18, -.6), leg_l=(1.9, 7, 0),
         knee_l=(2.1, 6, -5), foot_l=(2.2, .9, -5), leg_r=(-1.9, 7, 0), knee_r=(-2.1, 1.2, -1), foot_r=(-2.2, .9, 5), elbow_l=(6, 13, -2.6), hand_l=(4.4, 9, -5.4), elbow_r=(-6, 13, -2), hand_r=(-4.6, 6, -5)),
         'falls': dict(hip=(0, 6, 2), chest=(0, 11, -4), neck=(0, 12.4, -6.4), head=(0, 13, -10), shoulder_l=(4.6, 12, -6), shoulder_r=(-4.6, 12, -6), elbow_l=(8, 8, -8), hand_l=(7, 2, -9), elbow_r=(-8, 8, -7), hand_r=(-9, 2, -8),
                       leg_l=(1.9, 6, 2), knee_l=(2.4, 3.6, 7), foot_l=(2.6, .9, 12), leg_r=(-1.9, 6, 2), knee_r=(-2.4, 2.4, 7), foot_r=(-2.6, .9, 11))}


@fate
def dream_shape():
    """What happened here, as a shape without a face: gray, smooth, dust runs off it. Frame 0 somebody stands, 1 walks, 2 strikes, 3 talks, 4 kneels at something, 5 falls, 6 runs."""
    def build(m, f):
        j = [pose('stands'), pose('walks'), pose('strikes'), pose('stands', **_LOOK['talks']), pose('stands', **_LOOK['kneels']), pose('stands', **_LOOK['falls']), pose('runs')][f]
        m.doll('d', j, 'fog', 'fog_dark', 'fog_pale', coat='fog_dark' if f in (0, 1, 3) else None)
        rnd = np.random.RandomState(f)
        for i in range(12):
            p = lerp(j['hip'], j['neck'], rnd.rand()) + V(((rnd.rand() - .5) * 9, 3 * rnd.rand(), 3 + 7 * rnd.rand()))
            m.stud(f's{i}', tuple(p), .25 + .4 * rnd.rand(), 'fog_pale')
    return states('a shape without a face', 7, build)


@fate
@looks('gs')
def dream_eyes():
    """Whoever dreams with open eyes (Sequence 2), or looks out from the other side of a wall: a pale eye that is half in the stone, 1 block wide. Frames look about."""
    def build(m, f):
        t = f / 8
        eye(m, 'e', (0, 0, -.6), 13, .9 - .85 * max(0, math.cos(t * TAU)) ** 16, (.7 * math.sin(t * TAU), .3 * math.sin(t * TAU * 2)), h=8, lid_look='fog_thin', rim='fog_light', lashes=0, iris='@iris_gray')
        for i in range(2):
            q = (t + i / 2) % 1
            m.loop(f'r{i}', (0, 0, 0), 6 + 7 * q, .5 * (1 - q) + .06, 'fog_light', deep=.3, segs=24)
    return frames('a dream looks out of the wall', 8, build)


# ------------------------------------------------------------------ fate, jammed

@fate
@looks('gs')
def fate_river():
    """The river of fate: threads of old gold in dark water, 1 block long to the front and 1 wide. Put pieces behind each other, it flows by itself."""
    m = Thing('the river of fate')
    for i in range(4):
        z = -2 - 4 * i
        m.panel(f'r{i}', (0, .4 + .35 * math.sin(i * 1.7), z), unit(V((0, .09 * math.cos(i * 1.7), -1))), (0, 1, 0), 16, 4.05, ('@fate_water', 0, i / 4, 1, (i + 1) / 4), ('@fate_water', 1, i / 4, 0, (i + 1) / 4))
    return m


JAMS = {'hits': 'an arrow that goes past its target', 'works': 'a wheel whose teeth break', 'holds': 'a buckle that comes apart', 'ends_well': 'a blade that stops a hair before a throat of thread',
        'worth_it': 'a coin that falls upright', 'struck': 'a small bolt that knows its way'}


def _jam(kind, m, f):
    """A brass wheel of fate, 12 teeth, with a thing stuck in it: for each kind its own."""
    t = f / 6
    jerk = .06 * math.sin(t * TAU * 2) * (1 if f % 2 else -1)
    for w, (x, r, s) in enumerate(((-6.4, 7.0, 1), (6.6, 6.2, -1))):
        a0 = s * (jerk + .1 * w)
        m.loop(f'w{w}', (x, 0, 0), r * .8, r * .24, 'brass', deep=1.6, segs=18)
        for i in range(12):
            a = i / 12 * TAU + a0
            d = V((math.sin(a), math.cos(a), 0))
            m.slab(f't{w}{i}', V((x, 0, 0)) + d * r * .86, V((x, 0, 0)) + d * r * 1.08, 1.7, 1.5, (0, 0, -1), 'brass')
        for i in range(4):
            a = i / 4 * TAU + a0
            d = V((math.sin(a), math.cos(a), 0))
            m.slab(f's{w}{i}', (x, 0, 0), V((x, 0, 0)) + d * r * .72, 1.1, 1.0, (0, 0, -1), 'gold_dark')
        m.stud(f'n{w}', (x, 0, 0), 1.6, 'gold')
    b = .4 * math.sin(t * TAU)
    if kind == 'hits':
        d = unit(V((.35, 1, 0)))
        m.slab('a', d * -8 + V((b, 0, -1)), d * 7 + V((b, 0, -1)), .8, .8, (0, 0, -1), 'wood_pale')
        m.ray('h', d * 6.4 + V((b, 0, -1)), d * 11 + V((b, 0, -1)), 3.4, 'steel', .9, parts=2)
        for s in (-1, 1):
            m.ray(f'f{s}', d * -5 + V((b, 0, -1)), d * -9.6 + V((b + s * 1.8, 0, -1)), 2.0, 'red', .3, parts=2)
    elif kind == 'works':
        for i, (x, y) in enumerate(((-1, 1.5), (1.5, -2), (.6, 4), (-1.6, -5))):
            m.slab(f'b{i}', (x + b, y, -1.6), (x + 2.2 + b, y + 1.8, -2.0), 1.6, 1.4, (0, 0, -1), 'rust')
        m.crack('c', [(-11, 5, -1.1), (-7, 1.4, -1.1), (-4, 2, -1.1), (0, -4, -1.1)], 1.2, 'yellow_light', .4)
    elif kind == 'holds':
        for s in (-1, 1):
            m.slab(f'l{s}', (s * 2.4, 9, -1.6), (s * (3.6 + b), -8, -1.6), 2.6, .9, (0, 0, -1), 'leather')
            m.stud(f'r{s}', (s * (3.0 + b * .5), -2, -2.2), .7, 'brass')
        m.loop('k', (.6 + b, 0, -2), 2.8, .8, 'rust', deep=.8, segs=10, a0=.05, a1=.78)
    elif kind == 'ends_well':
        m.slab('b1', (0, 14, -1.6), (0, 3.4 + b, -1.6), 2.6, .7, (0, 0, -1), 'silver')
        m.ray('b2', (0, 3.6 + b, -1.6), (0, .6 + b, -1.6), 2.6, 'silver', .7, parts=2)
        m.slab('g', (-2.8, 13.6, -1.6), (2.8, 13.6, -1.6), 1.1, 1.1, (0, 0, -1), 'gold')
        m.slab('t', (-9, -.8, -1.6), (9, -.8, -1.6), .4, .4, (0, 0, -1), 'yellow_light')
        m.stud('o', (0, -.8, -1.6), .8, 'yellow_light')
    elif kind == 'worth_it':
        _coin(m, 'c', (0, 1 + b, -2.4), (0, .15, -1), r=4.6)
        rays(m, 'r', (0, 1 + b, -1.8), 9, 5.4, 9, .9, 'yellow_light', seed=2)
    else:
        pts = [(3, 15, -1.6), (-1.4, 8, -1.6), (2, 6.6, -1.6), (-2.6, -1, -1.6), (.8, -1.6, -1.6), (-1.6, -10, -1.6)]
        for i, (p, q) in enumerate(zip(pts, pts[1:])):
            m.slab(f'b{i}', p, q, 1.5 * (1 - i * .13), .9, (0, 0, -1), 'bolt', ext=.3)


for _k, _s in JAMS.items():
    def _one(kind=_k):
        return frames('fate is jammed: ' + JAMS[kind], 6, lambda m, f: _jam(kind, m, f))
    add(fate, 'jam_' + _k, _one, f'Jam Fate ({_k.replace("_", " ")}): two brass wheels that jerk and cannot turn, between them {_s}. Over whoever it is for. Frames jerk.')


# ------------------------------------------------------------------ the Spirit World

@fate
@looks('gs')
def spirit_gate():
    """The way into the Spirit World: a round opening two blocks high in which all colours run into each other, a painted edge round it. Upright, its foot on the ground. Frames glide; the colours turn by themselves."""
    def build(m, f):
        t = f / 6
        m.panel('d', (0, 17, 0), (0, 1, 0), (0, 0, -1), 28, 32, '@spirit_way', '@spirit_way')
        for i in range(21):
            a = i / 21 * TAU + t * TAU / 3
            k = 1 + .06 * math.sin(a * 3 + t * TAU)
            d = V((math.sin(a) * 14.2 * k, 17 + math.cos(a) * 16.4 * k, 0))
            e = V((math.sin(a + .42) * 14.8 * k, 17 + math.cos(a + .42) * 17 * k, 0))
            m.slab(f'e{i}', d, e, 2.4, 1.2, (0, 0, -1), 'light_' + SEVEN[i % 7])
    return frames('a way into the Spirit World', 6, build)


@fate
@looks('gs')
def spirit_ground():
    """The ground of the Spirit World round a walker: colours painted over each other, no direction in them. 6 blocks wide, thinning out at its edge. Moves by itself."""
    m = Thing('the colours of the Spirit World')
    rnd = np.random.RandomState(2)
    for i in range(26):
        a, r = i * .618, 44 * math.sqrt((i + .5) / 26)
        s = 16 * (1.1 - r / 70)
        u, v = rnd.rand() * .5, rnd.rand() * .5
        w = rnd.rand() * TAU
        m.panel(f'p{i}', polar(a, r, .12 + .03 * i), unit(V((math.sin(w), 0, math.cos(w)))), (0, 1, 0), s, s * (.6 + .5 * rnd.rand()), ('@too_bright', u, v, u + .5, v + .5))
    return m


@fate
@looks('gs')
def spirit_self():
    """The spirit that walks alone: somebody made of clear light, colours running in them, trailing out below the knees. Worn by nobody: set it at its place. Frames drift."""
    from common import _dark

    def build(m, f):
        t = f / 6
        j = pose('floats') if 'floats' else pose('stands')
        _dark.ghost(m, 'g', j, 'white_thin', 'light_yellow', 'spirit_world_thin', long=.9, sway=.3 * math.sin(t * TAU), hands=True, ragged=7)
        for i in range(7):
            q = (t + i / 7) % 1
            m.stud(f's{i}', tuple(polar(i / 7 + q * .3, 5.4, 6 + 26 * q)), .55 * math.sin(math.pi * q) + .04, 'light_' + SEVEN[i])
    return frames('a spirit that has left its body', 6, build)


@fate
@looks('gs')
def spirit_steps():
    """One step in there is eight out here: a stroke of all seven colours that is drawn through the air, 1 block long to the front. Frames 0 to 5: it is painted, then runs out."""
    def build(m, f):
        t = f / 5
        for i, l in enumerate(SEVEN):
            y = (i - 3) * .8
            q = min(1, t * 2.2 + .12)
            w = (1.2 - .15 * abs(i - 3)) * (1.05 - ease(.4, 1, t))
            for s in range(3):
                a, b = q * s / 3, q * (s + 1) / 3
                p = lambda v: V((.5 * math.sin(v * 7 + i), y + .6 * math.sin(v * 5 + i * .7), -16 * v))
                m.slab(f's{i}{s}', p(a), p(b), w, .4, (1, .2, 0), 'light_' + l, ext=.05)
    return frames('a stroke of seven colours', 6, build)


# ------------------------------------------------------------------ the Seven Lights

LIGHT = {'red': ('Aiur Moria', 'will and creatures: a red flame with the horns of a stag'), 'orange': ('Hilarion', 'knowledge and alchemy: an orange retort in which lead drips'),
         'yellow': ('Venithan', 'reason and the stars: a yellow star with seven small ones'), 'green': ('Serapis', 'harmony and the arts: a green harp that nobody plays'),
         'blue': ('Kuthumi', 'love and wisdom: a blue book with an open hand of light'), 'indigo': ('Iesus', 'dedication and prayers: an indigo shield of folded wings'),
         'violet': ('Saint Germain', 'ritual magic: a violet circle in a circle, everything in it twice')}


def _light(which, m, f):
    t = f / 6
    l, thin = f'light_{which}', f'light_{which}_thin'
    s = math.sin(t * TAU)
    c = V((0, 18 + .8 * s, 0))
    ball(m, 'g', tuple(c), 13 + .4 * s, thin, 10, 6)
    for i in range(9):                                                 # every one of them: a robe of light that hangs down from it
        a = i / 9
        m.ray(f'r{i}', c + polar(a, 4), V((0, 1.5 + 1.2 * math.sin(t * TAU + i), 0)) + polar(a + .04 * s, 8.5), 3.6, thin if i % 2 else l, .5, polar(a, 1), parts=3)
    if which == 'red':
        for i in range(7):
            a = i / 7 * TAU
            m.ray(f'f{i}', c + V((math.sin(a) * 2, -3, math.cos(a) * 2)), c + V((math.sin(a) * 1.4 + s, 8 + 2 * (i % 2), math.cos(a) * 1.4)), 3.6, l, 1.4, V((math.sin(a), 0, math.cos(a))), parts=3)
        for q in (-1, 1):
            line = through([c + V((q * 2, 5, 0)), c + V((q * 6, 9, 0)), c + V((q * 8, 15, .5)), c + V((q * 6.6, 20, 0))], 6)
            m.tube(f'h{q}', line, lambda v: 1.1 * (1 - v) + .2, 'white_light', 5)
            for i in (2, 3, 5):
                m.fang(f'i{q}{i}', tuple(line[i]), (q * .7, .7, 0), 5, 1.1, 'white_light', thick=.8)
    elif which == 'orange':
        ball(m, 'b', tuple(c + V((0, -1, 0))), 5.4, l, 10, 6)
        m.tube('n', through([c + V((0, 3, 0)), c + V((0, 8, 0)), c + V((4, 11, 0)), c + V((9, 7, 0)), c + V((10, 2, 0))], 8), lambda v: 1.5 - .7 * v, 'white_light', 6)
        for i in range(3):
            q = (t + i / 3) % 1
            m.stud(f'd{i}', tuple(c + V((10, 1 - 12 * q, 0))), 1.0 * math.sin(math.pi * q) + .05, 'iron_edge')
    elif which == 'yellow':
        m.star('s', tuple(c), 9, l, 7, w=3.4, thick=2.0, core='white_light')
        for i in range(7):
            a = (i / 7 + t / 7) * TAU
            m.star(f'q{i}', tuple(c + V((math.sin(a) * 13, math.cos(a) * 13, 2 * math.sin(a * 2)))), 2.0, 'white_light', 4, thick=.6)
    elif which == 'green':
        line = through([c + V((-5, -8, 0)), c + V((-6, 2, 0)), c + V((-3, 8, 0)), c + V((3, 7, 0)), c + V((6, 9.5, 0))], 8)
        m.tube('p', line, 1.1, 'white_light', 6)
        m.tube('q', [c + V((-5, -8, 0)), c + V((1, -2, 0)), c + V((6, 9.5, 0))], 1.2, l, 6)
        for i in range(7):
            v = (i + 1) / 8
            a, b = lerp(c + V((-5, -8, 0)), c + V((6, 9.5, 0)), v), line[min(8, 2 + i)]
            m.slab(f's{i}', a, b + V((.25 * math.sin(t * TAU * 2 + i), 0, 0)), .3, .3, (0, 0, -1), 'white_light')
    elif which == 'blue':
        for q in (-1, 1):
            m.panel(f'b{q}', c + V((q * 4.4, -2, 0)), unit(V((q * .1, 1, .3))), unit(V((-q * .35, .3, -1))), 8.4, 11, l, l, 1.0, 'white_light')
            for i in range(4):
                m.slab(f'l{q}{i}', c + V((q * 1.6, 1.5 - i * 2.2, -1.3)), c + V((q * 7, 1.9 - i * 2.2, -1.1 + .6)), .5, .2, (0, 0, -1), 'white_light')
        m.fist('h', c + V((0, 5, 0)), (0, 1, 0), (0, 0, -1), 7.0, 'white_light', .05, 1.2, 1, None)
    elif which == 'indigo':
        for q in (-1, 1):
            for i in range(6):
                a = .25 + i * .3
                root = c + V((q * 1.2, 5 - i * 1.6, -5))
                tip = c + V((q * (9.5 - i * .9), 9 - i * 5.0, -3.4 + .8 * s))
                m.blade(f'w{q}{i}', root, tip, 3.6, (q * .2, 0, -1), l if i % 2 else 'white_light', bend=1.0, thick=.4)
        m.stud('c', tuple(c + V((0, 1, -6))), 2.0, 'white_light')
    else:
        for i, (r, l2) in enumerate(((10, l), (6.6, 'white_light'), (3.4, l))):
            m.loop(f'o{i}', tuple(c), r, .8, l2, deep=.9, segs=24)
        for q in (0, 1):
            for i in range(3):
                a, b = (i / 3 + q / 6 + t / 3) * TAU, ((i + 1) / 3 + q / 6 + t / 3) * TAU
                m.slab(f't{q}{i}', c + V((math.sin(a), math.cos(a), 0)) * 10, c + V((math.sin(b), math.cos(b), 0)) * 10, .6, .6, (0, 0, -1), 'white_light')
        m.stud('c', tuple(c), 1.6, 'white_light')


for _k, (_n, _s) in LIGHT.items():
    def _l(which=_k):
        return frames(f'the {which} Light {LIGHT[which][0]}', 6, lambda m, f: _light(which, m, f))
    add(fate, 'light_' + _k, _l, f'{_k.title()} Light, {_n}: {_s}, in a robe of its own light, 2 blocks high. It stands in the air beside whoever called it. Frames glide.')
    LOOKS['light_' + _k] = 'gs'


@fate
@looks('gs')
def light_comes():
    """One of the Seven Lights is called: a slit of too many colours opens from the sky to the ground and closes again. 3 blocks high. Frames 0 to 9; the Light steps out at frame 5."""
    def build(m, f):
        t = f / 9
        o = math.sin(math.pi * min(1, .04 + t * .96)) ** .8
        for i in range(12):
            y0, y1 = 48 * i / 12, 48 * (i + 1) / 12
            w = 13 * o * math.sin(math.pi * (i + .5) / 12) ** .7 + .06
            m.panel(f's{i}', (0, (y0 + y1) / 2, 0), (0, 1, 0), (0, 0, -1), w, 4.05, ('@too_bright', .5 - w / 32, i / 12, .5 + w / 32, (i + 1) / 12), ('@too_bright', .5 - w / 32, i / 12, .5 + w / 32, (i + 1) / 12))
            for s in (-1, 1):
                m.slab(f'e{i}{s}', (s * w / 2, y0, 0), (s * w / 2, y1, 0), .5 + .4 * o, .7, (0, 0, -1), 'white_light')
    return frames('the Spirit World opens', 10, build)


@fate
@looks('g')
def light_star():
    """One of the seven stars of Venithan: it falls, its trail over it. Let it come down along its own up. Frames burn."""
    def build(m, f):
        t = f / 4
        m.star('s', (0, 0, 0), 7, 'light_yellow', 8, w=2.8, thick=2.4, short=.55, core='white_light', spin=t / 8)
        ball(m, 'b', (0, 0, 0), 3.2, 'white_light', 8, 5)
        for i in range(6):
            a = i / 6
            m.ray(f't{i}', polar(a, 2.2, 1), polar(a + .06, .8, 22 + 9 * math.sin((t + i / 6) * TAU)), 3.0, 'light_yellow_thin' if i % 2 else 'light_yellow', .6, polar(a, 1), parts=3)
    return frames('a star falls', 4, build)


# ------------------------------------------------------------------ what you say happens

@fate
@looks('g')
def spoken_line():
    """Under words that will come true: a thin golden line that draws itself, 3 blocks wide, small eyes without pupils at both ends. Frames 0 to 7."""
    def build(m, f):
        t = ease(0, 1, f / 7)
        n = 16
        for i in range(n):
            u = (i + .5) / n * 2 - 1
            on = max(.05, min(1, (t * 1.25 - abs(u)) * 8))
            m.slab(f'l{i}', ((u - 1 / n) * 24, .5 * math.sin(u * 9) * (1 - abs(u)), 0), ((u + 1 / n) * 24, .5 * math.sin((u + 2 / n) * 9) * (1 - abs(u)), 0), .5 * on * (1.1 - .5 * abs(u)), .4, (0, 0, -1), 'yellow_light', ext=.05)
        for s in (-1, 1):
            k = max(.05, t * 1.6 - .6)
            m.loop(f'e{s}', (s * 26.5, 0, 0), 1.6 * k, .45 * k, 'yellow_light', deep=.4, segs=12)
    return frames('a golden line under a sentence', 8, build)


@fate
def hole_opens():
    """You will fall: the ground opens. A hole two blocks wide with torn edges, slabs that tip into it, nothing under it. Frames 0 to 9; hold frame 9 while it is open."""
    def build(m, f):
        t = ease(0, 1, f / 9)
        m.flat('d', '@pit_down', 34 * t + .5, .1)
        for i in range(12):
            a = i / 12
            r = 17 * t + .5
            tip = 62 * t * (.8 + .2 * math.sin(i * 2.3))
            p = polar(a, r + 2.4, .5)
            d = polar(a, 1)
            u = V((-d[0] * math.cos(math.radians(tip)), -math.sin(math.radians(tip)), -d[2] * math.cos(math.radians(tip))))
            m.slab(f's{i}', p, p + u * (5 + 1.6 * math.sin(i * 1.7)), 7.6, 1.5, np.cross(u, np.cross((0, 1, 0), d)), 'stone_dark' if i % 3 else 'earth')
            m.crack(f'c{i}', [p, polar(a + .02, r + 7 * t + 3, .25), polar(a - .015, r + 12 * t + 3.4, .25)], 1.4 * t + .03, 'void', .2, (0, 1, 0))
    return frames('the ground opens', 10, build)


@fate
@looks('gs')
def nobody_leaves():
    """Nobody leaves: a piece of the border, 1 block wide and 2 high. Golden lines as in an old map, a small shut door in each. Stand the pieces side by side in a ring. Frames glide."""
    def build(m, f):
        t = f / 6
        for i in range(5):
            y = 2 + i * 7
            m.slab(f'h{i}', (-8, y, 0), (8, y, 0), .3, .3, (0, 0, -1), 'yellow_light')
            q = (t + i * .37) % 1
            m.stud(f'd{i}', (8 - 16 * q, y, 0), .6, 'white_light')
        for x in (-5.4, 5.4):
            m.slab(f'v{x}', (x, 0, 0), (x, 32, 0), .3, .3, (0, 0, -1), 'yellow_light')
        m.panel('d', (0, 9, -.3), (0, 1, 0), (0, 0, -1), 8, 16, '@door_boards', '@door_boards', .8, 'wood_dark')
        m.arch('a', [(4.4, 0, 0), (4.4, 17.4, 0), (-4.4, 17.4, 0), (-4.4, 0, 0)], 1.0, 1.4, 'stone')
        for s in (-1, 1):
            m.slab(f'k{s}', (s * 4, 13, -1), (-s * 4, 5, -1), 1.0, .5, (0, 0, -1), 'iron')
        m.panel('g', (0, 16, .3), (0, 1, 0), (0, 0, -1), 16, 32, 'yellow_halo', 'yellow_halo')
    return frames('nobody leaves', 6, build)


@fate
@looks('g')
def nobody_dies():
    """Today nobody dies: over somebody who should be dead a half heart that beats on, a golden thread sewn through it. Frames beat."""
    def build(m, f):
        b = 1 + .16 * math.exp(-((f - 1) / .8) ** 2)
        for i, (x0, x1) in enumerate(((1.6, 3.4), (.3, 4.4), (0, 4.8), (0, 4.8), (0, 4.0), (0, 2.8), (0, 1.5))):   # its left half
            y = (3.6 - 1.15 * i) * b
            m.brick(f'h{i}', (x0 * b, y - 1.16 * b, -1.0 * b), (x1 * b, y, 1.0 * b), 'red' if i > 1 else 'lips')
            m.brick(f'e{i}', (-.4 * b, y - 1.16 * b, -.8 * b), (.05 * b, y - .2 * b * (i % 2), .8 * b), 'red_dark')
        for i in range(5):
            y = 3 - i * 1.5
            m.slab(f't{i}', (-1.4, y * b, -1.3), (1.5, (y - .8) * b, -1.3), .45, .45, (0, 0, -1), 'yellow_light')
        m.loop('r', (0, 0, .6), 6.6, .35, 'yellow_light', deep=.4, segs=24)
    return frames('half a heart that beats on', 6, build)


@fate
def help_comes():
    """Help is coming: somebody walks out of golden dust, a banner on their shoulder. Frame 0 a wolf's tracks, 1 a golem's, 2 a hero's: the standard that goes before them. 2.5 blocks high, for the place where they appear."""
    def build(m, f):
        cloth = ('fur', 'iron_edge', 'red')[f]
        m.limb('s', [(0, 0, 0), (0, 40, 0)], .8, .7, 'wood', 6, n=2)
        m.fang('t', (0, 40, 0), (0, 1, 0), 5, 2.0, 'gold')
        grid = [[V((-1 - 15 * u, 37 - 13 * v - 2 * u * v, 1.8 * math.sin(u * 6 + v))) for u in np.linspace(0, 1, 7)] for v in np.linspace(0, 1, 4)]
        m.skin('b', grid, cloth, closed=False, back=cloth, lap=1.04)
        c = V((-8.5, 30, -1.8))
        if f == 0:
            m.stud('p', tuple(c), 1.8, 'yellow')
            for i in range(4):
                m.stud(f'q{i}', tuple(c + V(((i - 1.5) * 1.7, 2.6 - abs(i - 1.5) * .5, 0))), .8, 'yellow')
        elif f == 1:
            m.brick('g', tuple(c - V((2.4, 2.2, .4))), tuple(c + V((2.4, 2.4, .4))), 'yellow')
            for s in (-1, 1):
                m.stud(f'e{s}', tuple(c + V((s * 1.1, .6, -.6))), .5, 'red_light')
        else:
            m.star('h', tuple(c), 3.6, 'yellow', 8, w=1.2, thick=.8, short=.55)
        for i in range(8):
            m.stud(f'd{i}', tuple(polar(i / 8, 4 + 3 * (i % 2), .6 + (i % 3))), .6 + .3 * (i % 3), 'yellow_light')
    return states('help is coming', 3, build)


@fate
def ends_badly():
    """This will end badly: a crooked black thread hangs over somebody, on it swing one after the other a brick, a pot, a knife and a lamp. Worn over the head. Frames swing."""
    def build(m, f):
        t = f / 6
        for i in range(4):
            a = i / 4 + .1
            sw = .22 * math.sin((t + i / 4) * TAU)
            root = polar(a, 9, 52)
            e = root + V((math.sin(sw) * 12, -math.cos(sw) * 12, .5 * math.sin(sw * 3)))
            m.slab(f't{i}', root, e, .3, .3, (.3, 0, -1), 'thread_seen')
            if i == 0:
                m.brick('b', tuple(e - V((2.6, 2.6, 1.3))), tuple(e + V((2.6, 0, 1.3))), 'rust')
            elif i == 1:
                lathe(m, 'p', [(2.3, e[1]), (2.6, e[1] - .9), (1.5, e[1] - 4.4)], 'twine', 8, cx=e[0], cz=e[2], back='earth')
                m.leaf('pl', tuple(e), tuple(e + V((1.5, 3.5, 0))), 2, (0, 0, -1), 'leaf', bend=.4)
            elif i == 2:
                m.slab('k1', e, e - V((0, 2.6, 0)), 1.1, .9, (0, 0, -1), 'wood')
                m.ray('k2', e - V((0, 2.6, 0)), e - V((0, 9, 0)), 1.9, 'steel', .4, parts=2)
            else:
                lathe(m, 'l', [(.6, e[1]), (2.8, e[1] - 2.4)], 'brass', 8, cx=e[0], cz=e[2], back='lamp')
                ball(m, 'lb', tuple(e - V((0, 2.8, 0))), 1.2, 'lamp', 6, 4)
        m.arch('a', [polar(i / 12, 9 + .8 * math.sin(i * 2.1), 52) for i in range(13)], .5, .5, 'thread', normal=(0, 1, 0))
    return frames('one accident after the other', 6, build)


@fate
@looks('g')
def my_friend():
    """You will be my friend: a golden thread tied round its wrist in a bow, a small smile over it. Worn, at the right hand of somebody 32 high. Frames glide."""
    def build(m, f):
        s = math.sin(f / 6 * TAU)
        c = V((-6, 13.6, -.4))
        for i in range(3):
            m.ring_of(f'r{i}', tuple(c + V((0, .7 * i, 0))), 2.3, .5, .5, 'yellow_light', 10)
        for q in (-1, 1):
            m.loop(f'b{q}', tuple(c + V((q * 1.9, .8 + .3 * s * q, -2.4))), 1.5, .45, 'yellow_light', deep=.4, segs=10)
            m.slab(f'e{q}', c + V((q * .3, .6, -2.4)), c + V((q * 2.0, -4.2 + .5 * s, -2.8)), .45, .3, (0, 0, -1), 'yellow_light')
        m.stud('k', tuple(c + V((0, .8, -2.5))), .8, 'yellow_light')
        m.arch('s', [V((math.cos(a) * 3.4, 38 - math.sin(a) * 2.2 + .4 * s, 0)) for a in np.linspace(.15, math.pi - .15, 9)], .8, .7, 'yellow_light')
        for q in (-1, 1):
            m.stud(f'y{q}', (q * 1.6, 40.6 + .4 * s, 0), .6, 'yellow_light')
    return frames('your friend for five minutes', 6, build)


@fate
def will_be_back():
    """I will be back: a card stuck upright in the ground, the Fool on it, a golden thread from it up into nothing. Frames glide."""
    def build(m, f):
        from common import card, rising
        t = f / 6
        card(m, 'c', '@card_the_fool', (0, 8.6, 0), (.16, 1, .05), (0, .05, -1), 11)
        for i in range(6):
            m.crack(f'k{i}', [polar(i / 6, 1.5, .14), polar(i / 6 + .03, 5, .14), polar(i / 6, 8 + i % 3, .14)], .9, 'void', .2, (0, 1, 0))
        rising(m, 't', (1.2, 16.6, 0), 22, .5, 'yellow_light', 6, 1.0, t, end='yellow')
        m.panel('g', (0, 9, .5), (0, 1, 0), (0, 0, -1), 22 + math.sin(t * TAU), 26, '@glow_gold', '@glow_gold')
    return frames('a card that waits for you', 6, build)
