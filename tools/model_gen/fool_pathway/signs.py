"""Shelf 'signs': what the whole Pathway uses: the nine signs, the emblem, the five eyes over a head, the thin line round a Lie, a Permission, the feeling for danger."""
import math

import numpy as np

import textures  # noqa: F401  (first: the pictures need it)
from common import CONFETTI, confetti, emblem, eye, fool_eye, outline_of_lie, rays, scatter, sheet, sign, small_eye, twisted
from kit import AUTHORITIES, LOOKS, NAMES, TAU, Thing, V, add, ball, ease, frames, front_to, lerp, looks, polar, shelf, states, through, unit  # noqa: F401

signs = shelf('signs')
SAYS = {'destiny': 'the Anchor of Destiny, an anchor', 'spirit_world': 'the Spirit World, a drop of colour', 'fooling': 'Fooling, a smile', 'grafting': 'Grafting, two ends in a knot',
        'shapeshifting': 'Shapeshifting, an empty face', 'puppetry': 'Puppetry, two crossed sticks', 'mysteries': 'the Realm of Mysteries, a curtain',
        'miracles': 'Miracles, a star with eight points', 'history': 'History, a clock without hands'}
STATES = ('off', 'dark', 'on', 'lit')

for _q, (_a, _) in enumerate(AUTHORITIES):
    def _sign(which=_a):
        def build(m, f):
            sign(m, 's', which, (0, 0, 0), 5.2, STATES[f], thick=1.4)
            if f == 3:
                rays(m, 'r', (0, 0, .7), 9, 7.0, 9.4, .6, 'yellow_light', thick=.4, seed=2)
        return states('the sign of ' + SAYS[which], 4, build)
    add(signs, 'sign_' + _a, _sign, f'The sign of {SAYS[_a]}. Frames 0 dark (its key is still shut), 1 pale, 2 half bright (held in part), 3 bright (held in full).')
    LOOKS['sign_' + _a] = 'g'


@signs
@looks('g')
def emblem_():
    """The emblem in full: an eye without a pupil, nine twisted lines round it, each ending in its sign. For the moment when somebody receives an authority, and for ascension. Frames glide."""
    def build(m, f):
        t = f / 5
        emblem(m, 'e', (0, 0, 0), 24, 'lit', t, open_=.94 + .06 * math.sin(t * TAU))
        m.loop('o', (0, 0, .4), 25.6, .5, 'yellow_light', deep=.7, segs=36)
    return frames('an eye without a pupil, nine twisted lines', 5, build)


@signs
@looks('g')
def emblem_eye():
    """Only the eye of it, for places where the signs would be too small. Frames: it opens (0 shut, 5 open)."""
    def build(m, f):
        o = ease(0, 1, f / 5)
        fool_eye(m, 'e', (0, 0, 0), 14, o)
        for q in range(9):
            twisted(m, f'l{q}', q, (0, 0, .3), 7.6, 8 + 7.4 * o, .7, 'fog_light', 'yellow_light', thick=.6)
    return frames('the eye of the emblem opens', 6, build)


@signs
@looks('g')
def emblem_ground():
    """The emblem lying on the ground, 4 blocks wide."""
    m = Thing('the emblem on the ground')
    m.flat('f', '@emblem_floor', 64, .14)
    return m


@signs
def line_grows():
    """One of the nine lines comes to light, for the moment its key opens or its authority is received: 1 block to the front from the eye to its end. Frames 0 to 7."""
    def build(m, f):
        t = ease(0, 1, f / 7)
        n = 12
        pts = [V((1.6 * math.sin(i / n * TAU * 1.15) * (1 - .5 * i / n), 0, -16 * i / n)) for i in range(n + 1)]
        for i in range(n):
            on = max(0, min(1, t * (n + 2) - i))
            m.slab(f'l{i}', pts[i], pts[i + 1], .3 + .7 * on * (1 - .4 * i / n), .3 + .4 * on, (0, 1, 0), 'fog_dark' if on < .5 else 'yellow_light', ext=.1)
        m.stud('e', tuple(pts[-1]), .2 + 1.2 * max(0, t * 3 - 2), 'yellow_light')
    return states('one of the nine lines comes to light', 8, build)


@signs
def permission():
    """A Permission opens round its holder: a thin golden circle runs outward over the ground, nine lights ride on it, fog behind it. Frames 0 to 7."""
    def build(m, f):
        t = ease(0, 1, f / 7)
        r = 4 + 42 * t
        m.ring_of('a', (0, .6, 0), r, .3 + 2.4 * (1 - t), 1.2 * (1 - t) + .22, 'yellow_light', 32)
        m.ring_of('b', (0, .4, 0), r * .86, .3 + 1.2 * (1 - t), 3.2 * (1 - t) + .1, 'fog_veil', 24)
        for i in range(9):
            p = polar(i / 9 + t * .08, r, 1.4 + 5 * (1 - t))
            m.slab(f'l{i}', p + V((0, 3.0 * (1.15 - t), 0)), p - V((0, 1.4, 0)), .9 * (1.15 - t), .5, polar(i / 9, 1), 'fog_light')
    return frames('a Permission opens', 8, build)


@signs
@looks('g')
def refused():
    """What a Permission has taken away: over whoever tries it anyway, the eye of the emblem looks at them and shuts. Frames 0 to 7."""
    def build(m, f):
        t = f / 7
        o = math.sin(math.pi * min(1, .16 + t * .9)) ** .7
        fool_eye(m, 'e', (0, 0, 0), 10, o)
        k = 1 + .5 * t
        for q in range(9):
            twisted(m, f'l{q}', q, (0, 0, .3), 5.6 * k, 9.4 * k, .5 * (1.1 - t), 'fog', 'yellow', thick=.4)
    return frames('the eye looks, and shuts', 8, build)


# ------------------------------------------------------------------ the feeling for danger

@signs
@looks('g')
def danger():
    """Feeling for danger: from here something will come. Three short yellow strokes that point at it, 1 block long to the front. Frames glide."""
    def build(m, f):
        k = 1 + .14 * math.sin(f / 4 * TAU)
        for s in (-1, 0, 1):
            m.ray(f'r{s}', (s * 2.4, 0, -4), (s * 1.0, 0, -4 - 11 * k * (1 if s == 0 else .66)), 1.7, 'yellow_light', .5, (0, 1, 0), parts=3, power=1.3)
        m.arch('a', [V((math.sin(a) * 6.2, 0, -math.cos(a) * 6.2 + 3)) for a in np.linspace(-.8, .8, 9)], .5, .4, 'yellow', normal=(0, 1, 0))
    return frames('from here something will come', 4, build)


@signs
@looks('gs')
def danger_line():
    """The same from Sequence 2 on: a pale line in the air before it happens, 1 block long to the front. Frames glide."""
    def build(m, f):
        for i in range(8):
            q = (i / 8 + f / 4 / 8)
            m.slab(f'l{i}', (0, 0, -16 * q), (0, 0, -16 * min(1, q + .075)), .34, .34, (0, 1, 0), 'yellow_light' if i % 2 else 'white_light')
        m.slab('h', (0, 0, 0), (0, 0, -16), 1.1, .3, (0, 1, 0), 'yellow_halo')
    return frames('a pale line in the air before it happens', 4, build)


@signs
@looks('g')
def ring_reach():
    """How far something reaches: a thin golden circle on the ground, 1 block from the middle to its line (scale it)."""
    m = Thing('a golden circle on the ground')
    m.flat('f', '@ring_gold', 33.7, .1)
    return m


# ------------------------------------------------------------------ the five eyes

@signs
@looks('g')
def eye_open():
    """One of the five eyes, open: it looks about. Frames glide."""
    def build(m, f):
        t = f / 6
        small_eye(m, 'e', (0, 0, 0), 5.0, 1 - .9 * max(0, math.cos(t * TAU)) ** 12 * 0, math.sin(t * TAU) * .8)
    return frames('an open eye looks about', 6, build)


@signs
@looks('g')
def eye_shut():
    """One of the five eyes, closed. Frames glide: its lashes tremble."""
    def build(m, f):
        small_eye(m, 'e', (0, .1 * math.sin(f / 4 * TAU), 0), 5.0, 0.0, dark=True)
    return frames('a closed eye', 4, build)


@signs
@looks('g')
def eye_shuts():
    """An eye closes for good, and the thin yellow line runs round it once. Frames 0 to 7; backwards it opens again."""
    def build(m, f):
        t = f / 7
        o = 1 - ease(.1, .75, t)
        small_eye(m, 'e', (0, 0, 0), 5.0 * (1 + .25 * math.sin(math.pi * t)), o, 0)
        for i in range(12):
            a = i / 12 * TAU
            on = max(.03, math.sin(math.pi * max(0, min(1, t * 1.7 - i / 12 * .7))))
            d = V((math.sin(a) * 4.2, math.cos(a) * 3.0, 0))
            m.slab(f'r{i}', d, V((math.sin(a + .5) * 4.2, math.cos(a + .5) * 3.0, 0)), .4 * on, .3 * on, (0, 0, -1), 'lie')
    return frames('an eye closes', 8, build)


@signs
@looks('g')
def eyes_row():
    """The five eyes over somebody's head, small. Frame n: n of them are closed (0 to 5), from their left. For more than one look, set them one by one with eye_open and eye_shut."""
    def build(m, f):
        for i in range(5):
            x = (i - 2) * 3.5
            shut = i < f
            small_eye(m, f'e{i}', (x, -.16 * (i - 2) ** 2 + .6, .12 * (i - 2) ** 2), 3.0, 0.0 if shut else 1.0, .4 * math.sin(i * 2), dark=shut)
    return states('five small eyes over a head', 6, build)


@signs
@looks('g')
def stares():
    """All five are closed: it stands there and stares. Over its head the five eyes turn round slowly, shut, with confetti between them. Frames glide."""
    def build(m, f):
        t = f / 6
        for i in range(5):
            a = (i / 5 + t / 5)
            p = polar(a, 6.4, 1.0 + .5 * math.sin((t + i / 5) * TAU))
            small_eye(m, f'e{i}', tuple(p), 3.0, 0.0, normal=unit(V((p[0], 0, p[2]))), dark=True)
        m.ring_of('r', (0, .4, 0), 6.4, .25, .25, 'lie', 20)
        for i in range(10):
            p = polar(i / 10 + t / 5 + .05, 6.4 + 1.2 * math.sin(i * 2.4), 1.2 + 1.7 * math.sin(i * 1.7))
            m.slab(f'c{i}', p + V((.4, .3, 0)), p - V((.4, .3, 0)), .7, .1, polar(i / 10, 1, .4), CONFETTI[i % 6])
    return frames('it stands there and stares', 6, build)


@signs
@looks('g')
def thinks():
    """It stands still and thinks: an eye that opens slowly over its head, a circle that fills round it. Frame 0 it begins .. 8 the eye is open."""
    def build(m, f):
        t = f / 8
        small_eye(m, 'e', (0, 0, 0), 5.0, ease(.35, 1, t), 0, dark=t < .5)
        for i in range(16):
            a = -(i + .5) / 16 * TAU
            on = i < t * 16
            d = V((math.sin(a), math.cos(a), 0))
            m.slab(f'r{i}', d * 5.6, d * (4.8 if on else 5.3), .9, .6 if on else .3, (0, 0, -1), 'white_light' if on else 'fog_dark')
    return states('it stands still and thinks', 9, build)


# ------------------------------------------------------------------ the thin line round what isn't true

def _body(k=1.0):
    """The outline of a person, 32 high, from the crown down the left side and back up."""
    half = [(0, 33), (3.2, 32.4), (4.6, 30), (4.4, 26.4), (3.4, 24.6), (7.0, 23.6), (9.2, 21), (9.4, 11.4), (6.6, 11.2), (6.4, 18), (5.2, 11), (5.4, -.2), (.7, -.2), (.4, 9.6)]
    pts = [V((x, y, 0)) for x, y in half] + [V((-x, y, 0)) for x, y in half[::-1][:-1]]
    return [p * k for p in pts]


@signs
@looks('g')
def lie_line():
    """The thin yellow line round a Lie in the shape of a person: only the one whose Lie it is sees it. It turns with whoever looks. Frames glide."""
    def build(m, f):
        t = f / 6
        pts = [p * (1.02 + .012 * math.sin(t * TAU + i)) for i, p in enumerate(_body())]
        outline_of_lie(m, 'l', pts, .34, 'lie')
    return frames('a thin yellow line round what is not true', 6, build)


@signs
@looks('g')
def lie_box():
    """The same round a thing, one block large with its foot at the ground: scale it for a wall, a chest, a fire. Twelve thin lines. Frames glide."""
    def build(m, f):
        g = 8.3 + .15 * math.sin(f / 4 * TAU)
        c = [V((x, y, z)) for y in (0, 2 * g - .4) for x, z in ((-g, -g), (g, -g), (g, g), (-g, g))]
        for i in range(4):
            for tag, a, b in (('a', c[i], c[(i + 1) % 4]), ('b', c[4 + i], c[4 + (i + 1) % 4]), ('c', c[i], c[i + 4])):
                m.slab(f'{tag}{i}', a, b, .34, .34, (.3, .4, -1), 'lie')
    return frames('twelve thin yellow lines round a thing', 4, build)


@signs
@looks('g')
def lie_ring():
    """The same on the ground, for a Lie that is a whole place: 1 block from the middle to the line (scale it). Frames glide."""
    def build(m, f):
        for i in range(32):
            a, b = i / 32, (i + 1) / 32
            w = 1 + .02 * math.sin(a * TAU * 5 + f / 4 * TAU), 1 + .02 * math.sin(b * TAU * 5 + f / 4 * TAU)
            m.slab(f'l{i}', polar(a, 16 * w[0], .5), polar(b, 16 * w[1], .5), .36, .36, (0, 1, 0), 'lie')
    return frames('a thin yellow line on the ground', 4, build)


@signs
@looks('g')
def lie_believed():
    """Somebody believes it, and it is true: the line turns red, tightens round the thing and is gone. In the shape of a person. Frames 0 to 7."""
    def build(m, f):
        t = f / 7
        k = 1 + .22 * (1 - ease(0, .5, t)) - .02
        w = .34 + 1.1 * math.sin(math.pi * min(1, t * 1.3)) * (1 - t)
        pts = [(p - V((0, 16, 0))) * k + V((0, 16, 0)) for p in _body()]
        outline_of_lie(m, 'l', pts, max(.05, w * (1.02 - t)), 'believed')
        for i in range(10):
            a = i / 10 * TAU
            d = V((math.sin(a) * .7, math.cos(a), 0))
            m.ray(f'r{i}', V((0, 16, 0)) + d * lerp(12, 20, t), V((0, 16, 0)) + d * lerp(14, 27, t), 1.1 * (1.05 - t), 'red_light', .4 * (1.05 - t), parts=2)
    return frames('the line turns red: it is true', 8, build)


@signs
@looks('g')
def lie_believed_ring():
    """The same for a Lie that is no person: a red line that runs together over the ground from 2 blocks away, and up. Frames 0 to 7."""
    def build(m, f):
        t = ease(0, 1, f / 7)
        r = lerp(30, 9, t)
        m.ring_of('a', (0, .5 + 14 * t * t, 0), r, .4 + .8 * math.sin(math.pi * t), .5, 'believed', 28)
        m.ring_of('b', (0, .5, 0), r * 1.05, .3, .5 * (1.1 - t), 'lie', 28)
        for i in range(12):
            p = polar(i / 12, r, .5)
            m.ray(f'r{i}', p, p + V((0, 5 * math.sin(math.pi * t) + .2, 0)) - polar(i / 12, 2), 1.3 * (1.05 - t), 'red_light', .4, polar(i / 12, 1), parts=2)
    return frames('it has become true', 8, build)


@signs
def lie_torn():
    """Fire or a blast tears a Lie that nobody has believed yet: it was paper all the time. Rags with burning edges fly apart. Frames 0 to 7."""
    def build(m, f):
        t = f / 7
        rnd = np.random.RandomState(3)
        for i in range(18):
            p0 = V(((rnd.rand() - .5) * 12, 2 + rnd.rand() * 28, (rnd.rand() - .5) * 5))
            d = unit(V((p0[0], (p0[1] - 14) * .5, p0[2] * 2)) + rnd.rand(3) - .5)
            p = p0 + d * 15 * ease(0, 1, t) - V((0, 11 * t * t, 0))
            a = rnd.rand() * TAU + t * 2.6
            u = V((math.cos(a), math.sin(a), .3 * math.sin(a * 2)))
            n = unit(np.cross(u, V((.2, .3, 1))))
            s = (1.6 + 1.8 * rnd.rand()) * (1.05 - .55 * t)
            m.slab(f'p{i}', p + u * s, p - u * s, s * 1.5, .14, n, ('@paper_printed', .1, .1, .6, .6) if i % 4 == 0 else ('paper' if i % 3 else 'paper_shade'))
            m.slab(f'e{i}', p + u * s * 1.02 + np.cross(u, n) * s * .7, p + u * s * 1.02 - np.cross(u, n) * s * .7, s * .34, .22, n, 'ember' if i % 2 else 'paper_burnt')
        confetti(m, 'c', 14, (0, 16, 0), 3, 20, t, 5, (.35, .7), 10)
    return frames('it was only paper', 8, build)
