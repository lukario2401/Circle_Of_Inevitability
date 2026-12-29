"""Shelf 'position': key 3. The crystal ball and what it shows, the veil, the Star Key, and what happens to somebody's place, past, future and mind."""
import math

import numpy as np

from common import chain_ring, ground, key, keyhole, rays, scatter, sign, spark_star
from kit import TAU, V, Thing, add, ball, between_poses, ease, frames, lathe, lerp, lid, looks, place, polar, pose, shelf, states, through, unit
from tricks import bolt

position = shelf('position')


# ------------------------------------------------------------------ the crystal ball

def _stand(m, name='s', y=0.0):
    """Three brass claws on a round foot."""
    lathe(m, name + 'f', [(4.6, y + 1.8), (5.6, y + 1.0), (6.2, y)], 'brass', 12)
    lid(m, name + 'l', (0, y + 1.8, 0), 4.6, 'brass_dark', segs=12)
    m.ring_of(name + 'r', (0, y + 1.2, 0), 5.7, .7, .6, 'brass_bright', 14)
    for i in range(3):
        a = i / 3 + .5
        m.limb(f'{name}c{i}', [polar(a, 4.4, y + 1), polar(a, 7.2, y + 3.4), polar(a, 7.4, y + 6.6), polar(a, 5.8, y + 9.4)], 1.0, .5, 'brass', 6, n=6)
        m.stud(f'{name}k{i}', polar(a, 5.7, y + 9.6), .8, 'brass_bright')


@position
def crystal_ball():
    """The Crystal Ball on its three brass claws, a small galaxy turning in it. Frames 0 to 3 turn once round (a quarter each)."""
    def build(m, f):
        _stand(m)
        c = V((0, 9.6, 0))
        ball(m, 'b', tuple(c), 7.2, 'glass', 14, 7)
        for q in (0, 1):
            with m.turned(place(tuple(c), y=f * 30, x=20 - 30 * q)):
                m.flat(f'g{q}', '@galaxy', 12.4 - 3 * q, 0)
        m.star('s', c, 2.4, 'white_light', thick=.6)
        for i in range(8):
            a = i / 8 + f * .083
            m.star(f't{i}', c + polar(a, 4.6 + (i % 3) * .6, math.sin(i * 2.1) * 3), .9, ('starlight', 'position_light')[i % 2], parts=1)
        ball(m, 'h', tuple(c + (2.4, 3.2, -3.6)), .9, 'white_light', 6, 3)
    return frames('a crystal ball', 4, build)


@position
def crystal_answers():
    """It answers: a shaft of stars rises out of the ball and opens like a flower. Lay it over the ball. Frames 0 to 3."""
    def build(m, f):
        k = (.15, .6, 1, 1.1)[f]
        c = V((0, 9.6, 0))
        for i in range(7):
            a = i / 7
            m.ray(f'r{i}', c + polar(a, 1.5, 3), c + polar(a + .04, 4 + 13 * k, 6 + 24 * k), 3.4 * (1.15 - .5 * k), 'light_thin', .3, polar(a, 1, -.4), parts=3, power=.4)
        for i in range(14):
            t = ((i * .31) % 1) * k
            m.star(f's{i}', c + polar(i * .38 + f * .05, 2 + 12 * t, 5 + 25 * t), .8 + 1.3 * t, ('white_light', 'position_light')[i % 2], normal=polar(i * .38 + f * .05, 1), parts=2)
        for i in range(2):
            m.loop(f'o{i}', c + (0, 8 + i * 9 * k, 0), 3 + (6 + i * 5) * k, .8 - .3 * i, 'position_light', (0, 1, 0), segs=18)
    return frames('the ball answers', 4, build)


@position
def sky_answers():
    """From Sequence 2 no ball is needed: the stars themselves stand round you, four blocks wide, joined to figures. Frames 0 1 2 turn."""
    def build(m, f):
        rnd = np.random.RandomState(6)
        for q in range(5):
            pts = []
            for i in range(5):
                a = q / 5 + i * .034 + f * .012
                pts.append(polar(a, 32 + 3 * rnd.rand(), 16 + 16 * rnd.rand() + 4 * math.sin(q)))
                m.star(f's{q}{i}', pts[-1], 2.6 if i == 2 else 1.7, 'starlight' if i != 2 else 'position_light', normal=polar(a, 1), parts=2)
            for i, (a, b) in enumerate(((0, 1), (1, 2), (2, 3), (3, 4), (1, 3))):
                m.slab(f'l{q}{i}', lerp(pts[a], pts[b], .1), lerp(pts[a], pts[b], .9), .35, .35, pts[a], 'position_light')
        ground(m, 'g', '@ring_chart', 64, .15)
    return frames('the stars stand round you', 3, build)


@position
def star_trail():
    """The line of stars that leads you there, four blocks of it, pointing to the front (put the next piece at its end). Frames 0 to 3 run forward; in the last
    every star stands where the next one stood in the first, so it can run without end."""
    def build(m, f):
        for i in range(8):
            z = -(i * 8 + f * 8 / 3)
            y = 2 + math.sin(z * TAU / 64) * 1.4
            with m.turned(place((0, y, z))):
                m.star(f's{i}', (0, 0, 0), 2.3, 'starlight', normal=(0, 1, 0), parts=2)
                m.star(f't{i}', (0, 0, 0), 2.3, 'starlight', parts=2)
        for i in range(12):
            z0, z1 = -i * 5.33 - .8, -i * 5.33 - 4.2
            m.slab(f'l{i}', (0, 2 + math.sin(z1 * TAU / 64) * 1.4, z1), (0, 2 + math.sin(z0 * TAU / 64) * 1.4, z0), .35, .35, (0, 1, 0), 'light_brass')
    return frames('a trail of stars', 4, build)


@position
def trail_end():
    """Here it is: a tall thin star stands over the place, rings round its foot. Frames 0 1 2 breathe."""
    def build(m, f):
        k = (1, 1.12, 1.24)[f]
        for n in (0, 1):
            m.star(f's{n}', (0, 38, 0), 12 * k, 'position_light', w=5, thick=1.2, normal=(n, 0, n - 1), core='white_light', short=.55)
        m.ray('d', (0, 26, 0), (0, .5, 0), 2.2, 'white_light', 2.2, parts=4)
        ground(m, 'g', '@ring_anchor', 32 * k, .15)
        for i in range(2):
            m.loop(f'r{i}', (0, 4 + i * 6, 0), (11 - i * 4) * k, .7, 'position_light', (0, 1, 0), segs=16)
    return frames('here it is', 3, build)


@position
def pin():
    """It shows through walls: a small cyan pin that turns over whoever's Position lock is open."""
    m = Thing('a pin over a head')
    for i in range(4):
        a, b = i / 4, (i + 1) / 4
        p, q = polar(a, 2.8, 6), polar(b, 2.8, 6)
        for t, tip in enumerate(((0, 9.6, 0), (0, 0, 0))):
            c = (p + q + V(tip, float)) / 3
            m.ray(f'p{i}{t}', (p + q) / 2, tip, 4.1, ('position_light', 'position')[(i + t) % 2], .3, (p + q) / 2 + (0, (3, -1.6)[t], 0), parts=3, power=1)
    m.loop('r', (0, 6, 0), 4.6, .6, 'white_light', (0, 1, 0), segs=12)
    return m


# ------------------------------------------------------------------ who is it, what will it do

@position
def silhouettes():
    """Is it who it says it is? Two silhouettes slide over each other. Frames 0 apart, 1 closer, 2 they fit."""
    def build(m, f):
        x = (12, 5, 0)[f]
        for s, look in ((-1, 'position_thin'), (1, 'conceptualization_thin')):
            with m.turned(place((s * x, 0, s * .2))):
                m.doll(f'd{s}', pose('stands'), look)
        m.loop('r', (0, 30, 0), 17 - x * .2, .7, 'white_light' if f == 2 else 'starlight_dim', (0, 1, 0), segs=20)
    return frames('two silhouettes', 3, build)


@position
def silhouettes_differ():
    """It is not: what does not fit stands out in red light, and the false one cracks. Frames 0 1."""
    def build(m, f):
        m.doll('a', pose('stands'), 'position_thin')
        with m.turned(place((1.6 + f * 1.5, 0, .4))):
            m.doll('b', pose('stands', hand_l=(9, 17, -4), elbow_l=(7.6, 19, -1), head=(1.2, 27, -1.4), knee_r=(-3.4, 7, -2.6), foot_r=(-4, 1.4, -1)), 'flame_deep')
        for i in range(3):
            m.crack(f'c{i}', [(1 + i * 1.6, 31 - i * 6, -4.6), (3 - i, 27 - i * 6, -4.8), (1 + i, 23 - i * 6, -4.6), (4 - i, 18 - i * 5, -4.4)], .7 + f * .5, 'white_light', .5)
    return frames('a false one is found out', 2, build)


@position
def blow_ahead():
    """What will it do next? The way its blow will go, one second early: an arc of starlight before it. Its front to -Z. Frames 0 1 2 run."""
    def build(m, f):
        for q in range(3):
            r = 26 - q * 4.5
            for i in range(14):
                a = lerp(-.2, .2, i / 13)
                y = 26 - i * 1.3
                k = math.sin(math.pi * (i + .5) / 14) * (1.25 if (i + f * 4 + q) % 12 < 5 else .7)
                b = lerp(-.2, .2, (i + .8) / 13)
                m.slab(f'a{q}{i}', polar(b, r, y - 1.0), polar(a, r, y), 2.6 * k * (1 - q * .24), .35, (0, 1, .1), ('white_light', 'position_light', 'position_thin')[q])
        m.star('e', polar(.215, 26, 8), 4.4, 'white_light', normal=(0, 1, 0))
    return frames('the way a blow will go', 3, build)


@position
def shot_ahead():
    """The same for a shot, and for the blow that Premonition feels: one block of a dashed line, pointing to the front."""
    m = Thing('one block of the way a shot will go')
    for i in range(3):
        z = -.8 - i * 5.33
        m.brick(f'd{i}', (-.45, -.45, z - 3.2), (.45, .45, z), 'position_light')
        m.ray(f'h{i}', (0, 0, z - 2.9), (0, 0, z - 4.8), 2.2, 'white_light', .4, (0, 1, 0), parts=2)
    return m


@position
def happened_here():
    """What happened here? Footmarks of powers: a ring of dim signs that light up one after the other. Frames 0 1 2."""
    def build(m, f):
        for i, a in enumerate(('door', 'position', 'replication', 'space', 'concealment', 'conceptualization', 'seals')):
            on = i % 3 <= f
            with m.turned(place(tuple(polar(i / 7, 18, 9 + 2 * math.sin(i * 2))), y=-i / 7 * 360)):
                sign(m, f's{i}', a, (0, 0, 0), 3.0, 'lit' if on else 'dark', .6)
        m.loop('r', (0, .4, 0), 20, .8, 'starlight', (0, 1, 0), segs=26)
        for i in range(12):                                            # the hands of a clock that runs back
            m.slab(f'h{i}', polar(i / 12, 16, .5), polar(i / 12, 19, .5), .7 if i % 3 else 1.3, .4, (0, 1, 0), 'light_brass')
        a = -f * .09
        m.ray('n', (0, .7, 0), polar(a, 14, .7), 1.6, 'light_brass', .4, (0, 1, 0))
    return frames('what happened at a place', 3, build)


# ------------------------------------------------------------------ Interference

@position
def interference():
    """Interference: whoever asks the stars about you gets a wrong answer. Stars on crossed orbits round the body, arrows that disagree. Frames 0 1 2 turn."""
    def build(m, f):
        for q, (tx, tz, r) in enumerate(((24, 10, 12.5), (-30, 16, 14.5), (8, -34, 16.5))):
            with m.turned(place((0, 17, 0), x=tx, z=tz)):
                m.loop(f'o{q}', (0, 0, 0), r, .4, ('position_light', 'starlight', 'concealment_light')[q], (0, 1, 0), segs=24)
                for i in range(3):
                    a = i / 3 + f * (.08, -.06, .05)[q]
                    m.star(f's{q}{i}', polar(a, r, 0), 2.0, 'white_light', normal=(0, 1, 0), parts=2)
                a = .5 + q * .3 - f * .11
                m.ray(f'w{q}', polar(a, r * .55, 0), polar(a, r * 1.18, 0), 3.0, 'position_light', .4, (0, 1, 0), parts=3)
    return frames('the wrong answer', 3, build)


@position
def signpost():
    """The false trail: a signpost whose arms all point elsewhere, a star on its tip. Its four arms carry no words."""
    m = Thing('a signpost that lies')
    m.post('p', (0, 0, 0), 1.3, 34, 'wood_dark', trim='brass')
    for i, (y, a, w) in enumerate(((29, 20, 15), (24, 200, 13), (19, 105, 14), (14, 290, 11))):
        with m.turned(place((0, y, 0), y=a, z=(-4, 5, 3, -6)[i])):
            m.brick(f'b{i}', (.8, -1.7, -1.9), (w, 1.7, -.9), 'wood_night', {'north': 'wood_night'})
            m.ray(f't{i}', (w - .1, 0, -1.4), (w + 4.4, 0, -1.4), 3.6, 'wood_night', 1.0, parts=3)
            m.star(f's{i}', (w * .5, 0, -2.0), 1.4, 'position_light', thick=.3)
            for s in (-1, 1):
                m.brick(f'e{i}{s}', (.8, s * 1.7 - .25, -2.05), (w, s * 1.7 + .25, -.8), 'brass')
    m.star('s', (0, 38.4, 0), 3.6, 'starlight', thick=.9)
    return m


@position
def found_out():
    """From Sequence 1 whoever looks for you is found: an eye opens over their head and a pin of light goes through it. Frames 0 1 2."""
    def build(m, f):
        k = (.15, .7, 1)[f]
        for s in (-1, 1):
            m.arch(f'l{s}', [(math.cos(a) * 7, s * math.sin(a) * 4.4 * k, 0) for a in np.linspace(.02, math.pi - .02, 10)], 1.0, 1.0, 'position')
        m.disc('i', (0, 0, .2), 3.4 * k, 'position_dark', segs=10)
        m.star('p', (0, 0, -.6), 4.6 * k, 'position_light', thick=.7, core='white_light')
        m.ray('n', (0, 12 - 5 * k, -8 + 7 * k), (0, -7 * k, 1), 1.6, 'white_light', 1.6, parts=3)
    return frames('the one who looks is found', 3, build)


# ------------------------------------------------------------------ Dimension Sight, Star Key

@position
def veil():
    """Dimension Sight: a round veil, three blocks high, that opens on another place. Frames 0 a point, 1 2 it opens, 3 open. Its picture is a night sky;
    show what is really there through the camera, or leave it so."""
    def build(m, f):
        k = (.1, .55, .9, 1)[f]
        c, r = V((0, 25, 0)), 22.0 * k
        m.panel('v', c + (0, 0, .4), (0, 1, 0), (0, 0, -1), r * 1.96, r * 1.96, '@sky_ground', '@sky_ground')
        m.loop('b', c, r, 1.8 * k + .2, 'brass', deep=2.2, segs=26)
        m.loop('d', c + (0, 0, -.8), r * 1.09, .6, 'position_light', deep=.6, segs=26, wave=lambda t: 1 + .02 * math.sin(t * TAU * 6 + f))
        n = 20                                                         # gauze drawn aside, in folds along the rim
        for i in range(n):
            a = i / n * TAU
            d = V((math.sin(a), math.cos(a), 0))
            deep = .2 + .1 * math.sin(i * 2.3)
            m.panel(f'g{i}', c + d * r * (1 - deep / 2) + (0, 0, -.6 - .5 * (i % 2)), d, (0, 0, -1), TAU * r / n * 1.06, r * deep, 'light_thin', 'light_thin')
        for i in range(8):
            a = i / 8 * TAU + .2 * f
            m.star(f's{i}', c + V((math.sin(a), math.cos(a), -.06)) * r * 1.2, 2.4 * k, 'starlight', parts=2)
    return frames('a round veil opens', 4, build)


KEY_STARS = ((0, 0, -30), (0, 0, -20), (0, 0, -9), (0, 0, 2), (0, 5.5, 8), (0, -5.5, 8), (0, 0, 15), (0, -5, -28), (0, -4, -23))
KEY_LINES = ((0, 1), (1, 2), (2, 3), (3, 4), (3, 5), (4, 6), (5, 6), (0, 7), (1, 8))


@position
def star_key():
    """The Star Key: stars shift out of their places, join up to a key two blocks long and point to the front. Frames 0 strewn, 1 2 they come, 3 the key."""
    def build(m, f):
        t = (0, .45, .85, 1)[f]
        rnd = np.random.RandomState(19)
        at = []
        for i, p in enumerate(KEY_STARS):
            far = unit(rnd.rand(3) - .5) * V((26, 18, 30)) * (.7 + .3 * rnd.rand())
            at.append(lerp(far, V(p, float), ease(0, 1, t)))
            m.star(f's{i}', at[-1], (3.4, 2.4)[i % 2], 'starlight', normal=(1, 0, 0), core='white_light')
            m.star(f't{i}', at[-1], (3.4, 2.4)[i % 2], 'starlight', normal=(0, 1, 0), core='white_light')
        for i, (a, b) in enumerate(KEY_LINES):
            p, q = at[a], at[b]
            m.slab(f'l{i}', lerp(p, q, .08), lerp(p, q, .92), .1 + .9 * t ** 3, .1 + .9 * t ** 3, (1, 0, 0), 'light_brass')
        m.ray('d', (0, 0, -32), (0, 0, -33 - 14 * max(0, t - .8) * 5), .1 + 2.4 * t ** 4, 'position_light', .8, (0, 1, 0), parts=3)
    return frames('stars that form a key', 4, build)


# ------------------------------------------------------------------ Exchange, Same Place, Lost

@position
def exchange_threads():
    """Exchange: two threads cross between two things. One block of it from end to end (pointing to the front): stretch its depth over the way.
    Frames 0 1 2: they cross, pull tight and flash."""
    def build(m, f):
        k = (1, .55, .2)[f]
        for s in (-1, 1):
            pts = [(s * math.cos(t * math.pi) * 5 * k, 3 * math.sin(t * math.pi) * k * s, -16 * t) for t in np.linspace(0, 1, 9)]
            for i in range(8):
                m.slab(f't{s}{i}', pts[i + 1], pts[i], (.5, .6, .9)[f], (.5, .6, .9)[f], (0, 1, 0), ('position_light', 'space_light')[s > 0], ext=.02)
        m.star('x', (0, 0, -8), (1.6, 2.4, 4.4)[f], 'white_light', normal=(0, 1, 0))
    return frames('two threads that cross', 3, build)


@position
def exchange_mark():
    """Round each of the two that change places: a ring of two arrows that chase each other. Frames 0 1 2 turn."""
    def build(m, f):
        for s in (0, 1):
            a0 = s * .5 + f * .1
            m.loop(f'r{s}', (0, 1, 0), 11, 1.6, ('position_light', 'space_light')[s], (0, 1, 0), segs=12, a0=a0, a1=a0 + .36)
            at = a0 + .36
            p = V((math.sin(at * TAU) * 11, 1, -math.cos(at * TAU) * 11))
            tan = V((math.cos(at * TAU), 0, math.sin(at * TAU)))
            m.ray(f'h{s}', p - tan * .4, p + tan * 5.2, 5.4, ('position_light', 'space_light')[s], 1.0, (0, 1, 0), parts=4)
            m.loop(f'q{s}', (0, 26, 0), 8, .7, ('space_light', 'position_light')[s], (0, 1, 0), segs=10, a0=-a0, a1=-a0 - .36)
        m.star('c', (0, .7, 0), 5, 'starlight', normal=(0, 1, 0))
    return frames('they change places', 3, build)


@position
def same_place():
    """Same Place: two things are forced into one: two shapes run into each other, and light breaks out where both would be. Frames 0 to 4."""
    def build(m, f):
        x, burst = (16, 8, 2, .3, .3)[f], (0, 0, .35, 1, 1.35)[f]
        for s, look in ((-1, 'position_light'), (1, 'space_light')):
            with m.turned(place((s * x, 0, 0), size=(1, 1, 1, .85, .1)[f])):
                m.doll(f'd{s}', between_poses(pose('stands'), pose('hangs'), min(1, burst)), look + '' if f < 3 else 'white_light')
        c = V((0, 18, 0))
        for i in range(16):
            d = unit(V((math.sin(i * 2.4), math.cos(i * 1.9) * .9, math.cos(i * 2.4))))
            m.ray(f'r{i}', c + d * 2, c + d * (2.2 + 32 * burst * (.7 + .3 * (i % 2))), .1 + 4 * burst * (1.5 - burst), ('white_light', 'position_light', 'space_light')[i % 3], .6, (0, 0, -1), parts=2)
        for i in range(2):
            m.loop(f'o{i}', c, 4 + 26 * burst, .1 + 2 * burst * (1.45 - burst), 'white_light', (i, 1 - i, 0), segs=20)
    return frames('two things in one place', 5, build)


@position
def lost():
    """Lost: a brass compass over the head without a north; its needle turns and does not stop, stars fall off its rim. Frames 0 to 3 turn."""
    def build(m, f):
        with m.turned(place((0, 0, 0), x=-24)):
            lathe(m, 'b', [(6.4, 1.4), (6.6, 0)], 'brass', 14)
            lid(m, 'l', (0, 0, 0), 6.6, 'brass_dark', (0, -1, 0), 14)
            lid(m, 'f', (0, 1.0, 0), 6.0, 'paint_ivory', segs=14)
            m.ring_of('r', (0, 1.4, 0), 6.5, .9, .9, 'brass_bright', 16)
            for i in range(8):
                m.slab(f'm{i}', polar(i / 8, 5.4, 1.2), polar(i / 8, 3.8 if i % 2 else 3.0, 1.2), .4 if i % 2 else .8, .2, (0, 1, 0), 'ink')
            a = (0, .34, .55, .82)[f]
            m.ray('n', (0, 2, 0), polar(a, 5.2, 2), 1.7, 'position_light', .5, (0, 1, 0))
            m.ray('o', (0, 2, 0), polar(a + .5, 4.4, 2), 1.7, 'curtain_red', .5, (0, 1, 0))
            m.stud('c', (0, 2.2, 0), .8, 'brass_bright')
        for i in range(5):
            t = ((i * .21 + f * .25) % 1)
            m.star(f's{i}', polar(i / 5 + .1, 7 + 4 * t, 1 - 9 * t), 1.3 * (1.1 - t), 'starlight', parts=2)
    return frames('a compass without a north', 4, build)


# ------------------------------------------------------------------ time, destiny, mind

def _soles(m, name, at, yaw, look, k=1.0):
    for s in (-1, 1):
        with m.turned(place(tuple(at), y=yaw)):
            with m.turned(place((s * 2.4 * k, 0, -s * 3.4 * k), y=-s * 6)):
                m.disc(f'{name}{s}a', (0, .2, -1.7 * k), 1.55 * k, look, (0, 1, 0), segs=8)
                m.brick(f'{name}{s}b', (-1.05 * k, .1, -1.6 * k), (1.05 * k, .3, 1.8 * k), look)
                m.disc(f'{name}{s}c', (0, .21, 2.3 * k), 1.1 * k, look, (0, 1, 0), segs=8)


for _n, _look, _says in (('yesterday', 'yesterday', 'Footsteps of yesterday, in the colour of old lamps: where it was. They lead away behind it'),
                         ('tomorrow', 'tomorrow', 'Footsteps of tomorrow, in pale cyan: where it will be. They lead on before it')):
    def _steps(n=_n, look=_look):
        def build(m, f):
            for i in range(4):
                k = 1.0 if (i - f) % 4 == 0 else .72
                z = (8 + i * 15) * (1 if n == 'yesterday' else -1)
                _soles(m, f's{i}', (math.sin(i * 1.1) * 3, .1 + .3 * (k > .9), z), math.sin(i) * 10, look, k * 1.2)
                m.star(f't{i}', (math.sin(i * 1.1) * 3, 1.6 + 2 * (k > .9), z), 1.8 * k, 'light_brass' if n == 'yesterday' else 'position_light', normal=(0, 1, 0), parts=2)
        return frames(f'footsteps of {n}', 4, build)
    add(position, 'steps_' + _n, _steps, _says + ', four blocks of them. Frames 0 to 3 run along.')

    def _self(n=_n, look=_look):
        def build(m, f):
            m.doll('d', pose(('stands', 'walks', 'strikes', 'floats')[f]), look)
            m.loop('r', (0, .4, 0), 7.5, .7, 'light_brass' if n == 'yesterday' else 'position_light', (0, 1, 0), segs=14)
        return states(f'somebody as they {"were" if n == "yesterday" else "will be"}', 4, build)
    add(position, 'self_' + _n, _self, f'Somebody as they {"were ten seconds ago" if _n == "yesterday" else "will stand in three seconds"}: a shape of light. Frame n: 0 stands, 1 walks, 2 strikes, 3 falls or floats.')


@position
def turned_back():
    """Where It Was: a dial of brass and stars round the body, its hand runs back. Frames 0 to 4."""
    def build(m, f):
        c = V((0, 17, 1))
        m.loop('r', c, 19, 1.5, 'brass_bright', deep=1.2, segs=26)
        m.loop('q', c, 16.6, .4, 'light_brass', segs=26)
        for i in range(12):
            a = i / 12 * TAU
            d = V((math.sin(a), math.cos(a), 0))
            gone = i > 12 - (0, 3, 6, 9, 11)[f]
            if i % 3:
                m.slab(f'm{i}', c + d * 14, c + d * 16, .9, .6, (0, 0, -1), 'yesterday' if gone else 'light_brass')
            else:
                m.star(f'm{i}', c + d * 14.4, 2.4, 'yesterday' if gone else 'light_brass')
        for q, (l, w, sp) in enumerate(((12.4, 1.9, 1), (8, 2.4, .25))):
            a = -(0, .25, .5, .75, .97)[f] * TAU * sp
            d = V((math.sin(a), math.cos(a), 0))
            m.ray(f'h{q}', c - d * 2 + (0, 0, -.7 - q * .4), c + d * l + (0, 0, -.7 - q * .4), w, ('white_light', 'light_brass')[q], .5)
        m.stud('c', c + (0, 0, -1.4), 1.3, 'brass_bright')
        for i in range(8):
            t = (i / 8 - f * .06)
            m.star(f's{i}', c + V((math.sin(t * TAU), math.cos(t * TAU), 0)) * (21.5 + (i % 2) * 1.6), 1.3, 'starlight', parts=2)
    return frames('time turned back', 5, build)


@position
def arrival():
    """Where It Will Be: the mark on the spot where it will stand in six seconds: a ring of six stars that go out one by one, a pale shape waits in it.
    Frame n: n seconds are gone (0 to 6; at 6 the ring shuts)."""
    def build(m, f):
        ground(m, 'g', '@ring_chart', 40, .12)
        m.loop('r', (0, .5, 0), 16, 1.2, 'position_light', (0, 1, 0), segs=24)
        for i in range(6):
            lit = i >= f
            m.star(f's{i}', polar(i / 6, 16, 1.2 + (2 if lit else 0)), 3.6 if lit else 1.8, 'white_light' if lit else 'position_dark', normal=(0, 1, 0))
            if lit:
                m.ray(f'l{i}', polar(i / 6, 16, 2), polar(i / 6, 15, 13), 1.2, 'position_light', .5, polar(i / 6, 1), parts=2)
        m.doll('d', pose('hangs'), 'tomorrow')
        a = f / 6
        m.ray('h', (0, .9, 0), polar(a, 13, .9), 1.8, 'light_brass', .5, (0, 1, 0))
        if f == 6:
            for i in range(10):
                m.ray(f'z{i}', polar(i / 10, 16, 1), polar(i / 10, 3, 22), 3, 'position_light', .5, polar(i / 10, 1), parts=2)
    return states('where it will be', 7, build)


@position
def mind_star():
    """Somebody's mind on its way: a star of many points with a tail of light, flying to the front. Frames 0 1 2 flicker."""
    def build(m, f):
        for q, n in enumerate(((0, 0, -1), (0, 1, 0), (1, 0, 0))):
            m.star(f's{q}', (0, 0, 0), 4.6, 'conceptualization_light', points=8, w=1.8, short=.55, thick=.5, normal=n, core='white_light', spin=f * .1)
        ball(m, 'b', (0, 0, 0), 1.9, 'white_light', 8, 4)
        for i in range(5):
            a = i / 5 * TAU + f * .4
            pts = [(math.sin(a + t * 3) * (1.2 + t * 2), math.cos(a + t * 3) * (1.2 + t * 2), 1.5 + t * 22) for t in np.linspace(0, 1, 6)]
            for j in range(5):
                m.slab(f't{i}{j}', pts[j], pts[j + 1], 1.1 * (1 - j / 5.5), .4, (math.sin(a), math.cos(a), 0), ('conceptualization_light', 'position_light')[i % 2], ext=.05)
    return frames('a mind on its way', 3, build)


@position
def empty_body():
    """The body stands empty: only its outline is left in dim light, a small hollow door stands open in its forehead, a thread leads out of it. Frames 0 1."""
    def build(m, f):
        m.doll('d', pose('hangs', head=(0, 27.2, -1.6 - f * .5)), 'shadow_veil', head='shadow_veil')
        c = V((0, 28.2, -5.3 - f * .5))
        m.arch('f', [c + p for p in V([(1.3, -1.8, 0), (1.3, 1, 0), (0, 2, 0), (-1.3, 1, 0), (-1.3, -1.8, 0)])], .6, .6, 'conceptualization_light')
        m.panel('v', c + (0, 0, .2), (0, 1, 0), (0, 0, -1), 2.4, 3.4, 'void', 'void')
        m.thread('t', through([c, c + (1, 3, -5), c + (-2, 8, -7), c + (0, 14 + f, -6)], 9), .4, 'conceptualization_light')
        for i in range(5):
            m.star(f's{i}', c + polar(i / 5 + f * .1, 3 + i, 4 + i * 2.2), 1.1, 'position_light', parts=2)
    return frames('an empty body', 2, build)
