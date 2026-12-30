"""Shelf 'signs': what the whole Pathway uses: the signs of the five authorities, the sacred emblem of the night, the marks over somebody who is
Calm or in Horror, the gauge of the Tide, wet footprints, the rings that show how far something reaches."""
import math

import numpy as np

from common import crescent, crooked_star, drops, eye, phase, rays, sign, splash
from kit import AUTHORITIES, LOOKS, TAU, V, add, ball, ease, frames, lerp, looks, moving, polar, shelf, states, through, unit  # noqa: F401

signs = shelf('signs')
SAYS = {'darkness': 'Darkness, a crescent', 'spirit': 'Spirit Body and Spirituality, a small flame', 'concealment': 'Concealment, a closed eye',
        'misfortune': 'Misfortune and Catastrophe, a crooked black star', 'horror': 'Horror, an open eye'}
STATES = ('off', 'dark', 'on', 'lit')                                    # before its key opens, pale from then on, held in part, held in full

for _a, _ in AUTHORITIES:
    def _sign(which=_a):
        def build(m, f):
            sign(m, 's', which, (0, 0, 0), 5.2, STATES[f], thick=1.4)
            if f == 3:
                rays(m, 'r', (0, 0, .6), 9, 6.8, 9.6, .7, which + '_light', thick=.4, seed=2)
            if which == 'misfortune' and f:
                m.slab('t', (0, 11, 0), (0, 4.4, 0), .22, .22, (0, 0, -1), 'misfortune_light' if f == 3 else 'misfortune')
        return states('the sign of ' + SAYS[which], 4, build)
    add(signs, 'sign_' + _a, _sign, f'The sign of {SAYS[_a]}. Frames 0 dark (its key is still shut), 1 pale, 2 half bright (held in part), 3 bright (held in full).')
    LOOKS['sign_' + _a] = 'g'                                            # they are read at night


@signs
@looks('g')
def emblem_moon():
    """The half moon of the sacred emblem, how deep the Night is. Frame n: n of ten (0 a dark disc, 10 all crimson)."""
    def build(m, f):
        phase(m, 'p', (0, 0, 0), 6, f / 10, 'crimson_glow', 'shadow', 1.4, rows=16)
        m.loop('o', (0, 0, 0), 7.2, .5, 'silver', deep=1.0, segs=28)
        for i in range(10):
            a = i / 10 * TAU
            d = V((-math.sin(a), math.cos(a), 0))
            m.slab(f't{i}', d * 8.7, d * 7.6, .55, .8, (0, 0, -1), 'crimson_light' if i < f else 'silver_dark')
    return states('the moon of the emblem', 11, build)


@signs
def emblem():
    """The sacred emblem of the night in full: the half moon and the five signs round it. For the moment when somebody receives an authority, and for ascension."""
    def build(m, f):
        t = f / 5
        phase(m, 'p', (0, 0, 0), 9, .5, 'crimson_glow', 'shadow', 2.0, rows=18)
        m.loop('o', (0, 0, 0), 11.4 + .3 * math.sin(t * TAU), .7, 'silver', deep=1.4, segs=32)
        m.loop('q', (0, 0, .2), 27.5, .6, 'crimson_light', deep=.8, segs=40)
        for i, (which, _) in enumerate(AUTHORITIES):
            a = i / 5 * TAU
            c = V((-math.sin(a), math.cos(a), 0)) * 19.6
            k = 1 + .08 * math.sin((t + i / 5) * TAU)
            sign(m, f's{which}', which, c, 3.9 * k, 'lit', thick=1.2)
            m.loop(f'c{which}', c, 5.9, .4, 'silver', deep=.7, segs=16)
            b = a + TAU / 10
            m.slab(f'l{which}', V((-math.sin(b), math.cos(b), 0)) * 26.8, V((-math.sin(b), math.cos(b), 0)) * 12.6, .3, .5, (0, 0, -1), 'crimson_glow')
    return frames('the sacred emblem of the night', 5, build)


@signs
def emblem_ground():
    """The sacred emblem lying on the ground, 4 blocks wide."""
    from kit import Thing
    m = Thing('the sacred emblem of the night on the ground')
    m.flat('f', '@seal_night', 64, .14)
    return m


@signs
def permission():
    """A Permission opens round its holder: the crimson ring runs outward over the ground, five lights ride on it. Frames 0 to 7."""
    def build(m, f):
        t = ease(0, 1, f / 7)
        r = 4 + 40 * t
        w = 1.6 * (1 - t) + .25
        m.ring_of('a', (0, .5, 0), r, .5 + 2.4 * (1 - t), w, 'crimson_light', 32)
        m.ring_of('b', (0, .3, 0), r * .82, .3, w * .6, 'shadow', 32)
        for i in range(5):
            p = polar(i / 5 + t * .1, r, 1.5 + 5 * (1 - t))
            m.slab(f'l{i}', p + V((0, 2.6 * (1.2 - t), 0)), p - V((0, 1.4, 0)), .9 * (1.15 - t), .5, polar(i / 5, 1), 'crimson_light')
    return frames('a Permission opens', 8, build)


# ------------------------------------------------------------------ marks over somebody

@signs
def mark_calm():
    """Over whoever is Calm: a still drop of silver over an even ring of water. Frames glide."""
    def build(m, f):
        t = f / 6
        y = .35 * math.sin(t * TAU)
        m.slab('d1', (0, 5.4 + y, 0), (0, 3.0 + y, 0), .7, .7, (0, 0, -1), 'silver_bright')
        ball(m, 'd2', (0, 2.3 + y, 0), 1.25, 'silver_bright', 8, 4)
        for i in range(2):
            q = (t + i / 2) % 1
            m.ring_of(f'r{i}', (0, 0, 0), 1.2 + 3.4 * q, .22, .5 * (1 - q) + .06, 'letter_dim', 16)
        m.ring_of('s', (0, -.3, 0), 4.8, .3, .4, 'shadow_edge', 20)
    return frames('the mark of Calm', 6, build)


@signs
@looks('g')
def mark_horror():
    """Over whoever is in Horror: an eye that is open too wide and trembles. Frames glide."""
    def build(m, f):
        t = f / 6
        eye(m, 'e', (.35 * math.sin(f * 2.4), 2.6 + .25 * math.cos(f * 3.1), 0), 8, .85 + .15 * math.sin(t * TAU), (.35 * math.sin(f * 1.9), .3 * math.cos(f * 2.7)), h=5.4, iris='@iris_slit', size=.72,
            cols=8, lashes=7, rim='crimson_light', brow=1.35)
    return frames('the mark of Horror', 6, build)


@signs
@looks('g')
def mark_both():
    """Both at once, from Sequence 3 on: the eye is open and the water lies still."""
    def build(m, f):
        t = f / 6
        eye(m, 'e', (0, 3.4, 0), 7.4, .9, (.2 * math.sin(t * TAU), 0), h=4.6, iris='@iris_red', size=.76, cols=8, lashes=7, rim='silver_bright', brow=1.35)
        for i in range(2):
            q = (t + i / 2) % 1
            m.ring_of(f'r{i}', (0, 0, 0), 1.2 + 3.6 * q, .22, .5 * (1 - q) + .06, 'crimson_light', 16)
        m.slab('d', (0, .9, 0), (0, -.9, 0), .5, .5, (0, 0, -1), 'crimson_glow')
    return frames('Calm and Horror together', 6, build)


@signs
@looks('g')
def tide_gauge():
    """The water level that stands beside the enemy you look at: a crescent of old silver that fills with black water, a crimson line on top. Frame n: Tide n, 0 to 10."""
    def build(m, f):
        crescent(m, 'c', (0, 8, 0), 7.2, 3.6, 'silver_dark', 'silver', 1.0, up=(1, 0, 0), span=.5, n=16, edge_w=.2, inner='silver')
        pts = lambda t: V((math.cos((t - .5) * math.pi) * 7.2, 8 + math.sin((t - .5) * math.pi) * 7.2, 0))
        wide = lambda t: 3.6 * max(.02, math.sin(math.pi * t)) ** .8
        n = 20
        for i in range(n):
            a, b = i / n, (i + 1) / n
            on = a < .06 + f / 10 * .9 and f > 0
            w = max(.05, wide((a + b) / 2) * .62)
            m.slab(f'w{i}', pts(b), pts(a), w, 1.5, (0, 0, -1), 'water_wet' if on else 'void', ext=.1)
        for i in range(1, 6):
            t = .06 + i * .18
            d = unit(pts(t) - V((0, 8, 0)))
            lit = f >= i * 2
            m.slab(f'k{i}', pts(t) + d * (wide(t) * .5 + 2.2), pts(t) + d * (wide(t) * .5 + .6), .5, .8, (0, 0, -1), 'crimson_light' if lit else 'silver_dark')
        if f:
            t = .06 + f / 10 * .9
            d = unit(pts(t) - V((0, 8, 0)))
            m.slab('l', pts(t) + d * wide(t) * .42, pts(t) - d * wide(t) * .42, .6, 1.9, (0, 0, -1), 'crimson_light')
    return states('how high the water stands', 11, build)


# ------------------------------------------------------------------ on the ground

@signs
def footprint():
    """A wet footprint, left (frame 0) and right (frame 1). It dries by itself: play it for two seconds."""
    def build(m, f):
        uv = ('@footprint_wet', 0, 0, 1, 1) if f else ('@footprint_wet', 1, 0, 0, 1)
        m.panel('p', (0, .12, 0), (0, 0, -1), (0, 1, 0), 3.4, 6.0, uv)
    return states('a wet footprint', 2, build)


@signs
def ring_reach():
    """How far something reaches: a crimson circle on the ground, 1 block from the middle to its line (scale it)."""
    from kit import Thing
    m = Thing('a crimson circle on the ground')
    m.flat('f', '@moon_ring', 34.4, .1)
    return m


@signs
def ring_poem():
    """The same for what is heard: two silver circles with letters between them, 1 block from the middle to its line (scale it)."""
    from kit import Thing
    m = Thing('a silver circle on the ground')
    m.flat('f', '@ring_silver', 33, .1)
    return m


@signs
def danger():
    """Feeling for danger: what hunts you, as a crimson claw of light that points at it, 1 block long to the front. Frames glide."""
    def build(m, f):
        k = 1 + .12 * math.sin(f / 4 * TAU)
        for s in (-1, 0, 1):
            m.ray(f'r{s}', (s * 2.2, 0, -4), (s * .6, 0, -4 - 11 * k * (1 if s == 0 else .72)), 2.2, 'crimson_glow', .5, (0, 1, 0), parts=3, power=1.3)
            m.ray(f'q{s}', (s * 2.2, .3, -4), (s * .7, .3, -4 - 8 * k * (1 if s == 0 else .72)), .8, 'crimson_light', .4, (0, 1, 0), parts=2)
    return frames('where the danger is', 4, build)


@signs
def night_level():
    """The Night grows by one: a thin moon rises out of a dark ring and is gone. Frames 0 to 7."""
    def build(m, f):
        t = f / 7
        up = ease(0, .6, t)
        k = math.sin(math.pi * min(1, .12 + t * .88))
        crescent(m, 'c', (0, 3 + 9 * up, 0), 4.2 * (.4 + .6 * k), 2.4 * k + .1, 'crimson_glow', 'crimson_light', 1.0, up=(1, 0, 0), span=.6, n=12)
        m.ring_of('r', (0, .6, 0), 4 + 5 * t, .5, 1.4 * (1 - t) + .08, 'shadow', 20)
        m.ring_of('q', (0, .8, 0), 4 + 5 * t, .2, .4 * (1 - t) + .05, 'crimson_glow', 20)
    return frames('the Night grows', 8, build)
