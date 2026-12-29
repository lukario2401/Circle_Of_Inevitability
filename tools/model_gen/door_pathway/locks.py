"""Shelf 'locks': the seven locks over an enemy's head, and the seven authorities. Every one of a kind is made in a loop over kit.AUTHORITIES,
so its colour comes from textures.py and its sign from common.sign.

    lock_<authority>          hangs where it belongs in the row: play all seven at the same place. Frames 0 shut, 1 springs, 2 open
    opens_<authority>         the moment a lock opens, large, in front of the body
    permission_<authority>    whoever does what needs your permission sees this
"""
import math

import numpy as np

from common import chain_ring, ground, keyhole, rays, sign
from doors import _padlock
from kit import LOOKS, NAMES, TAU, V, Thing, add, frames, lerp, looks, place, polar, shelf, together, unit

locks = shelf('locks')
CALLED = {'door': 'Door', 'position': 'Position', 'replication': 'Replication', 'space': 'Space', 'concealment': 'Concealment', 'conceptualization': 'Conceptualization', 'seals': 'Seals'}


def slot(i):
    """Where the lock number i (0 to 6) hangs: a shallow bow, 1.9 blocks wide."""
    u = i - 3
    return V((-u * 4.9, 2.6 - .24 * u * u, 0)), u * 5.0


for _i, _a in enumerate(NAMES):
    def _lock(i=_i, a=_a):
        def build(m, f):
            at, lean = slot(i)
            shut = f == 0
            with m.turned(place(tuple(at), z=lean)):
                dark = a + '_off'
                k = (0, .55, 1)[f]
                m.disc('p', (0, 0, .5), 1.95, 'night_deep' if shut else a + '_dark', segs=8)
                m.loop('r', (0, 0, 0), 2.05, .42, ('lead', 'brass', 'brass_bright')[f], deep=.9, segs=8)
                with m.hinged((1.2, 0, 0), 60 * k):                    # its shackle: over it while it is shut, thrown back when it opens
                    m.arch('s', [(1.2, 1.7 + k, 0), (1.2, 2.7 + k, 0), (0, 3.4 + k, 0), (-1.2, 2.7 + k, 0), (-1.2, 1.7 + k, 0)], .46, .6, ('lead', 'brass', 'brass_bright')[f])
                sign(m, 'i', a, (0, 0, -.5), (1.25, 1.7, 1.5)[f], look=(dark, a, a + '_light')[f], thick=.5)
                for q in range(4):                                     # it is a small star as soon as it is open
                    b = q / 4 * TAU + TAU / 8
                    d = V((math.sin(b), math.cos(b), 0))
                    m.ray(f'l{q}', d * 1.9, d * (1.95 + 2.1 * k), .06 + .9 * k, a + '_light', .3, parts=2)
        return frames(f'the lock of {CALLED[a]} over a head', 3, build)
    add(locks, 'lock_' + _a, _lock, f'The {CALLED[_a]} lock over an enemy, number {_i + 1} of 7, hanging in its own place in the row. Frames 0 shut, 1 springs, 2 open.')

    def _opens(a=_a):
        def build(m, f):
            k, far = (.35, 1.0, 1.12, 1.2)[f], (0, 2.5, 6, 9)[f]
            sign(m, 'i', a, (0, 0, -.6), 4.6 * k, look=a + ('_light' if f < 3 else ''), thick=(1.2, 1.2, .8, .1)[f], spread=1 + (0, 0, .15, .8)[f])
            for s in (0, 1):                                           # its lock comes apart in two halves
                d = (-1 if s else 1) * far
                m.loop(f'r{s}', (-d, 0, 0), 6.0 + far * .2, (1.3, 1.1, .7, .12)[f], 'brass_bright' if f < 2 else a, deep=1.0, segs=9, a0=s * .5 + .02, a1=s * .5 + .48)
            rays(m, 'l', (0, 0, .3), 10, 5 + far * .8, 6 + far * 1.7, (.3, 1.5, 1.2, .2)[f], a + '_light', seed=3)
            for i in range(6):
                b = i / 6 * TAU + .4
                m.star(f's{i}', (math.sin(b) * (6 + far * 1.5), math.cos(b) * (6 + far * 1.5), -1), (.4, 1.6, 1.3, .3)[f], a + '_light', parts=1)
        return frames(f'the lock of {CALLED[a]} springs open', 4, build)
    add(locks, 'opens_' + _a, _opens, f'The {CALLED[_a]} lock springs open: its sign, large, before the body. Frames 0 to 3.')

    def _permission(a=_a):
        def build(m, f):
            k = (.4, .9, 1)[f]
            with m.turned(place((0, 0, 0), size=k)):
                m.disc('d', (0, 0, 1.0), 9.4, a + '_dark', segs=16)
                m.loop('r', (0, 0, 0), 9.8, 1.5, 'brass', deep=2.0, segs=20)
                m.loop('q', (0, 0, -.7), 8.2, .45, a + '_light', deep=.6, segs=20)
                sign(m, 'i', a, (0, 0, -.8), 5.6, 'lit', 1.3)
                for i in range(7):                                     # seven wards; as many as authorities
                    b = i / 7 * TAU
                    with m.turned(place((0, 0, 0), z=-math.degrees(b) - (0, 9, 0)[f])):
                        m.brick(f'w{i}', (-1.3, 10.2, -.9), (1.3, 12.4, .9), 'brass_bright')
                        m.brick(f'v{i}', (-.6, 12.3, -.7), (.6, 13.8, .7), a + '_light')
        return frames(f'the Permission of {CALLED[a]}', 3, build)
    add(locks, 'permission_' + _a, _permission, f'The Permission of {CALLED[_a]}: what somebody sees who does what needs yours. Frames 0 to 2 open.')

    def _held(a=_a):
        m = Thing(f'the sign of {CALLED[a]}')
        sign(m, 'i', a, (0, 0, 0), 5, 'lit', 1.4)
        sign(m, 'j', a, (0, 0, .5), 5.4, 'dark', 1.0)
        return m
    add(locks, 'sign_' + _a, _held, f'The sign of {CALLED[_a]} alone, half a block high.')

for _a in NAMES:                                                         # meters and signs are read in every light
    LOOKS.update({'lock_' + _a: 'gu', 'permission_' + _a: 'gu', 'sign_' + _a: 'gu'})

together('locks_shut', *[('lock_' + a, 0) for a in NAMES])
together('locks_open', *[('lock_' + a, 2) for a in NAMES])
together('locks_three', *[('lock_' + a, 2 if a in ('door', 'position', 'space') else 0) for a in NAMES])


@locks
def all_open():
    """All seven are open: they fly together round the head, a wheel of seven colours, and light breaks out. Frames 0 to 3."""
    def build(m, f):
        r, k = (13, 11, 15, 22)[f], (.8, 1.2, 1.3, .3)[f]
        for i, a in enumerate(NAMES):
            b = i / 7 + f * .05
            p = V((math.sin(b * TAU) * r, 0, -math.cos(b * TAU) * r))
            with m.turned(place(tuple(p), y=-b * 360)):
                sign(m, f's{i}', a, (0, 0, 0), 2.4 * k, 'lit', .8 * k)
            m.slab(f'l{i}', polar(b + .5 / 7, r), polar(b - .5 / 7, r), (.5, .9, 1.4, .15)[f], .4, (0, 1, 0), a + '_light')
            d = unit(p) + V((0, .5, 0))
            m.ray(f'r{i}', d * r * .6, d * (r * .6 + (1, 4, 13, 20)[f]), (.3, 1.6, 2.4, .3)[f], a + '_light', .5, (0, 1, 0), parts=2)
        m.star('c', (0, 3, 0), (3, 6, 9, 3)[f], 'white_light', thick=1.0)
        m.star('d', (0, 3, 0), (3, 6, 9, 3)[f], 'white_light', thick=1.0, normal=(1, 0, 0))
    return frames('seven open locks', 4, build)


@locks
def all_shut():
    """The Slam bangs them shut: seven small doors clap together in the row, one blow of light. Frames 0 to 3."""
    def build(m, f):
        for i, a in enumerate(NAMES):
            at, lean = slot(i)
            with m.turned(place(tuple(at), z=lean)):
                for s in (-1, 1):
                    with m.hinged((s * 2.1, 0, 0), s * (75, 20, 0, 0)[f]):
                        m.brick(f'd{i}{s}', (0 if s > 0 else -2.1, -2.7, -.4), (2.1 if s > 0 else 0, 2.7, .4), 'iron', {'north': a + '_dark'})
                        m.brick(f'e{i}{s}', (.1 if s > 0 else -.6, -2.7, -.7), (.6 if s > 0 else -.1, 2.7, .7), 'brass')
                k = (0, .3, 1, .1)[f]
                m.ray(f'u{i}', (0, 2.6, 0), (0, 2.7 + 5 * k, 0), .1 + 1.6 * k, a + '_light', .4, parts=2)
                m.ray(f'v{i}', (0, -2.6, 0), (0, -2.7 - 5 * k, 0), .1 + 1.6 * k, a + '_light', .4, parts=2)
        m.brick('b', (-19 - f * 5, .4 - (.1, .3, 1.2, .15)[f], -1), (19 + f * 5, .4 + (.1, .3, 1.2, .15)[f], -.8), 'white_light')
    return frames('seven locks that bang shut', 4, build)


@locks
def control():
    """Three open locks: it is in your control. A small key stands over the row, three threads of light run down from it. Frames 0 1 turn."""
    def build(m, f):
        m.loop('r', (0, 11, 0), 3.2, .7, 'brass_bright', segs=12)
        m.star('s', (0, 11, 0), 2.6, 'white_light', thick=.7)
        with m.turned(place((0, 11, 0), y=(0, 90)[f])):
            m.brick('k', (-.5, -7.4, -.5), (.5, -3.1, .5), 'brass')
            for i, y in enumerate((-7.2, -5.6)):
                m.brick(f't{i}', (.4, y, -.45), (2.2 - i * .6, y + .9, .45), 'brass_bright')
        for i, x in enumerate((-9.8, 0, 9.8)):
            m.dashes(f'd{i}', [(0, 7.8, .6), (x * .6, 7, .6), (x, 4.2, .6)], ('position_light', 'door_light', 'seals_light')[i], .4, n=6)
    return frames('in your control', 2, build)


@locks
def once_bitten():
    """Nobody falls for the same thing twice in a row: a small shut lock with a star, over whoever is safe from it for the moment."""
    m = Thing('safe from the same hold for the moment')
    _padlock(m, 'l', (0, 0, 0), .8, 0, 'paint_ivory', 'silver', 'night_deep')
    m.star('s', (0, 9.4, 0), 2.0, 'starlight')
    return m


@locks
@looks('gus')
def permission_ground():
    """The edge of your Permissions, drawn on the ground (a ring of Doors, 1 block wide: scale it to their reach)."""
    m = Thing('a ring of Doors on the ground')
    ground(m, 'g', '@ring_gate', 16, .1)
    return m
