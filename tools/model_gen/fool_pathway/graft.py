"""Shelf 'graft': key 3, Grafting. The Air Bullet, wounds that are moved, flames, sleight of hand, seams in the air, knots, and ideas tied to somebody."""
import math

import numpy as np

import textures  # noqa: F401
from common import drops, eye, fire, knot, outline_of_lie, rays, scatter, seam, shards, smoke
from kit import LOOKS, TAU, Thing, V, add, ball, ease, frames, front_to, lathe, lerp, lid, looks, place, polar, pose, shelf, states, through, unit  # noqa: F401

graft = shelf('graft')


# ------------------------------------------------------------------ the Air Bullet

@graft
@looks('gus')
def air_bullet():
    """The Air Bullet: nobody can see air, only how it bends the light. A pointed lump, three rings that run back over it, a thin tail. Flies to the front, 1 block long. Frames spin."""
    def build(m, f):
        t = f / 6
        rows = [(.1, -5), (1.0, -3.6), (1.7, -1.4), (1.8, 1), (1.3, 3), (.2, 4.4)]
        grid = [[V((-math.sin(a + z * .2 + t * TAU / 3) * r, math.cos(a + z * .2 + t * TAU / 3) * r, z)) for a in (i / 9 * TAU for i in range(9))] for r, z in rows]
        m.skin('b', grid, 'air', lap=1.05, lap_h=1.05)
        for i in range(3):
            q = (t + i / 3) % 1
            m.loop(f'r{i}', (0, 0, lerp(-5, 10, q)), 1.4 + 2.6 * q, .5 * (1 - q) + .05, 'white_thin', normal=(0, 0, -1), deep=.5, segs=14)
        for i in range(5):
            a = i / 5 * TAU + t * TAU
            m.ray(f't{i}', (math.sin(a) * 1.2, math.cos(a) * 1.2, 3), (math.sin(a + 1.4) * .4, math.cos(a + 1.4) * .4, 13), .8, 'white_thin', .2, (math.sin(a), math.cos(a), 0), parts=2)
    return frames('pressed air', 6, build)


@graft
@looks('gus')
def air_snap():
    """The snap it begins with: a ring of air bursts forward off two fingers. At the hand, or one step beside the target. Frames 0 to 5. Front to the target."""
    def build(m, f):
        t = f / 5
        for i in range(3):
            q = min(1, t * (1.2 - .25 * i) + .1)
            m.loop(f'r{i}', (0, 0, -8 * q * (1 + .5 * i)), 1 + (7 - 2 * i) * q, 1.4 * (1.06 - q) + .03, 'white_light' if i == 0 else 'white_thin', deep=1.0 * (1.1 - q), segs=18)
        rays(m, 'k', (0, 0, -1), 9, 1 + 4 * t, 3 + 9 * t, 1.0 * (1.05 - t), 'white_light', seed=2)
    return frames('two fingers snap', 6, build)


@graft
@looks('gus')
def air_hits():
    """It goes through: a hole in the air with a pale rim, a cone of dust behind it. Frames 0 to 6. The front looks at the shooter."""
    def build(m, f):
        t = f / 6
        z = 1.05 - ease(.55, 1, t)
        for i in range(3):
            m.loop(f'r{i}', (0, 0, 1.5 * i), 1.6 + (6 + 3 * i) * ease(0, 1, t), 1.5 * z * (1 - i * .25), 'white_light' if i == 0 else 'white_thin', deep=.6, segs=18)
        for i in range(12):
            a = i / 12 * TAU
            d = V((math.sin(a), math.cos(a), 0))
            m.ray(f'c{i}', d * 1.4 + V((0, 0, 1)), d * (3 + 6 * t) + V((0, 0, 5 + 14 * t)), 1.4 * z, 'white_thin' if i % 2 else 'smoke_pale', .4 * z, unit(d + V((0, 0, -.4))), parts=2)
    return frames('the air goes through', 7, build)


@graft
@looks('gus')
def air_cannon():
    """From Sequence 4 on it is a cannon: it bursts. A ball of white air that opens 3 blocks wide, dust thrown outward over the ground. Frames 0 to 8."""
    def build(m, f):
        t = f / 8
        q = ease(0, 1, t) ** .7
        ball(m, 'b', (0, 0, 0), 3 + 21 * q, 'air', 12, 8)
        ball(m, 'c', (0, 0, 0), max(.1, 9 * (1 - t * 1.4)), 'white_light', 9, 6)
        for i in range(2):
            m.ring_of(f'r{i}', (0, 0, 0), 4 + (24 + 7 * i) * q, 1.2 * (1.05 - t), 3.4 * (1.05 - t), 'white_thin' if i else 'white_light', 28)
        shards(m, 's', 22, (0, 0, 0), 3, 27, ('stone', 'earth', 'smoke_pale'), t, (.8, 2.0), 7, .5)
        rays(m, 'k', (0, 0, 0), 14, 3 + 14 * t, 9 + 22 * t, 1.8 * (1.04 - t), 'white_light', (0, 1, 0), seed=5)
    return frames('a cannon shot of air', 9, build)


@graft
@looks('gus')
def air_shell():
    """From Sequence 3 on it is coastal artillery: a wall of air 5 blocks wide that flies to the front, water-gray, the ground torn up under it. Frames roll."""
    def build(m, f):
        t = f / 6
        for i in range(4):
            q = (i + t) / 4
            m.loop(f'r{i}', (0, 18, -12 + 40 * q), 40 * math.sin(math.pi * (.14 + q * .56)), 3.2 * (1.05 - q), 'white_light' if i == 0 else 'white_thin', deep=4.6 * (1.1 - q), segs=28, wave=lambda a: 1 + .02 * math.sin(a * 40 + f))
        rows = [(1, -20), (15, -15), (29, -5), (36, 8), (30, 26)]
        grid = [[V((-math.sin(a + t * TAU / 4) * r, 18 + math.cos(a + t * TAU / 4) * r, z)) for a in (i / 16 * TAU for i in range(16))] for r, z in rows]
        m.skin('b', grid, 'air', lap=1.03, lap_h=1.03)
        for i in range(9):
            x = (i - 4) * 9
            h = 7 + 5 * math.sin(i * 2.3 + t * TAU)
            ball(m, f'd{i}', (x, h * .5 - 14, 14 + 3 * math.sin(i + t * TAU)), 5 + 1.5 * math.sin(i * 1.7), 'smoke_pale', 7, 4)
    return frames('a shell of the coastal artillery, made of air', 6, build)


@graft
@looks('gus')
def air_bounce():
    """From Sequence 2 on it bounces: a dent in the wall, an arrow of air that turns round in it. Frames 0 to 5. The front looks away from the wall."""
    def build(m, f):
        t = f / 5
        z = 1.06 - t
        for i in range(3):
            m.loop(f'r{i}', (0, 0, -.3 - i * .6), (3 + 7 * t) * (1 - .25 * i), 1.0 * z, 'white_light' if i == 1 else 'white_thin', deep=.4, segs=18)
        line = [V((math.sin(a) * 6, 0, -2 - 5 * math.cos(a) ** 2 * 1.6)) for a in np.linspace(-1.4, 1.4, 9)]
        for i in range(8):
            m.slab(f'l{i}', line[i], line[i + 1], (.4 + .15 * i) * z, .4 * z, (0, 1, 0), 'white_light', ext=.05)
        m.ray('h', line[-1], line[-1] + unit(line[-1] - line[-2]) * 4, 3.4 * z, 'white_light', .5 * z, (0, 1, 0), parts=2)
    return frames('it bounces off', 6, build)


# ------------------------------------------------------------------ Damage Transfer

def _wound(m, name, c, k, open_=1.0, normal=(0, 0, -1)):
    with m.turned(front_to(c, normal)):
        for i, (a, l) in enumerate(((.5, 4.6), (.62, 3.4), (.4, 3.0))):
            d = V((math.cos(a), math.sin(a), 0))
            o = V((0, (i - (i == 2) * 3) * 1.5, 0)) * k
            w = (1.6 - .4 * i) * k * open_
            for s in (-1, 1):
                m.ray(f'{name}a{i}{s}', o, o + d * s * l * k, w + .04, 'flesh', .5 * k, parts=2)
                m.ray(f'{name}b{i}{s}', o - V((0, 0, .3 * k)), o + d * s * l * .7 * k - V((0, 0, .3 * k)), w * .5 + .03, 'red_light', .4 * k, parts=2)


@graft
def wound():
    """A wound you have just got, as it can be taken into the hand: three red cuts, a thread of twine already through them. Frames throb."""
    def build(m, f):
        k = 1 + .08 * math.sin(f / 4 * TAU)
        _wound(m, 'w', (0, 0, 0), 1.2, k)
        for i in range(4):
            y = -3 + i * 2
            m.slab(f't{i}', (-2.6, y - .6, -.8), (2.6, y + .8, -.8), .4, .4, (0, 0, -1), 'twine')
    return frames('a wound in the hand', 4, build)


@graft
def wound_moves():
    """The wound is moved: it slides along a thread of twine, 1 block long to the front, and gets smaller as it goes. Frames 0 to 7."""
    def build(m, f):
        t = f / 7
        for i in range(8):
            p = lambda q: V((.5 * math.sin(q * TAU), 1.6 * math.sin(math.pi * q), -16 * q))
            m.slab(f't{i}', p(i / 8), p((i + 1) / 8), .45, .45, (0, 1, 0), 'twine', ext=.05)
            if i:
                m.stud(f'k{i}', tuple(p(i / 8)), .5, 'leather')
        q = ease(0, 1, t)
        p = V((.5 * math.sin(q * TAU), 1.6 * math.sin(math.pi * q), -16 * q))
        _wound(m, 'w', tuple(p), 1.1 * (1 - .6 * q), 1.0, (0, 1, -.4))
        ball(m, 'g', tuple(p), 4.0 * (1 - .6 * q), 'red_thin', 8, 5)
    return frames('the wound moves', 8, build)


@graft
def wound_sewn():
    """Where it has gone: a band of stitches round an arm or a leg, a red line under them. Worn round a limb 4 units thick; frames 0 to 5 it is pulled tight."""
    def build(m, f):
        t = ease(0, 1, f / 5)
        m.ring_of('r', (0, 0, 0), 3.3, .8, .4, 'red_light', 12)
        for i in range(8):
            d = polar(i / 8, 3.6 + 1.6 * (1 - t))
            n = polar(i / 8, 1)
            s = unit(np.cross(n, (0, 1, 0)))
            m.slab(f's{i}', d + V((0, 1.9, 0)) + s * .5, d - V((0, 1.9, 0)) - s * .5, .6, .5, n, 'twine')
        for s in (-1, 1):
            m.slab(f'e{s}', (s * .3, .4, -3.9), (s * (1.4 + 2 * (1 - t)), -2.6 - 1.6 * (1 - t), -4.6), .45, .4, (0, 0, -1), 'twine')
        m.stud('k', (0, .4, -4.0), .8, 'twine')
    return frames('the wound is sewn on', 6, build)


# ------------------------------------------------------------------ flames

@graft
def flame_in():
    """Flaming Jump: you step into a fire and are gone. Flames close over a person like two leaves, stretch into one thin tongue and go out. Worn. Frames 0 to 9; gone at frame 6."""
    def build(m, f):
        t = f / 9
        r = 9 * (1 - ease(.35, .85, t)) + .3
        h = 26 + 22 * ease(.2, .7, t)
        z = 1.05 - ease(.85, 1, t)
        for i in range(12):
            a = i / 12 + t * .35
            root = polar(a, r * 1.1 + .4, 0)
            mid = polar(a + .04, r * (1.25 - .3 * t) + .2, h * .42)
            tip = polar(a + .1, r * .18, h * (.85 + .2 * math.sin(i * 1.9 + t * 9)))
            w = (TAU * r / 12 * 1.5 + .7) * z
            m.slab(f'a{i}', mid, root, w, .7 * z, polar(a, 1), 'flame', ext=.2)
            m.ray(f'b{i}', mid, tip, w, 'flame' if i % 3 else 'flame_core', .6 * z, polar(a, 1), parts=3)
        for i in range(5):
            a = i / 5 + .1 - t * .3
            m.ray(f'c{i}', polar(a, r * .5, .5), polar(a, r * .1, h * .8), (r * .5 + .6) * z, 'flame_core', .8 * z, polar(a, 1), parts=2)
    return frames('into a fire', 10, build)


@graft
def flame_out():
    """And out of another one: the fire leaps up, a person of flame stands in it, the flames fall off them. Frames 0 to 9; you are there at frame 4. Worn."""
    def build(m, f):
        t = f / 9
        up = math.sin(math.pi * min(1, .12 + t * .75)) ** .7
        z = 1.06 - ease(.65, 1, t)
        for i in range(13):
            a = i / 13
            r = 5 + 9 * ease(.2, 1, t)
            m.ray(f'f{i}', polar(a, r, 0), polar(a + .06, r * (1.1 + .3 * t), (20 + 14 * (i % 2)) * up * z + .2), 4.4 * z, 'flame' if i % 3 else 'flame_core', 1.2 * z, polar(a, 1), parts=3)
        k = max(.04, 1 - ease(.25, .6, t))
        for i in range(9):
            y = 2 + i * 3.6
            wide = (3.6, 3.8, 4, 6.4, 7.6, 8.4, 8, 5, 4)[i]
            m.ring_of(f'b{i}', (0, y, 0), wide * (.6 + .4 * k), 3.7 * k + .05, 1.4 * k + .05, 'flame_core' if i % 2 else 'flame', 12)
        for i in range(10):
            q = (t * 1.4 + i / 10) % 1
            m.stud(f's{i}', tuple(polar(i * .381, 6 + 9 * q, 5 + 32 * q)), .8 * (1 - q) * z + .03, 'ember')
    return frames('out of another fire', 10, build)


@graft
@looks('gs')
def flame_way():
    """The way between two fires: a thread of twine that burns from end to end, 1 block long to the front. Frames burn."""
    def build(m, f):
        t = f / 6
        for i in range(8):
            p = lambda q: V((.4 * math.sin(q * TAU), .9 * math.sin(math.pi * q), -16 * q))
            m.slab(f't{i}', p(i / 8), p((i + 1) / 8), .3, .3, (0, 1, 0), 'twine', ext=.05)
            q = ((i + t) / 8)
            h = 2.6 * (.6 + .4 * math.sin(i * 2.1 + t * TAU))
            m.ray(f'f{i}', p(q), p(q) + V((.4 * math.sin(i + t * TAU), h, .8)), 1.5, 'flame' if i % 2 else 'flame_core', .5, (1, 0, 0), parts=2)
    return frames('a thread that burns', 6, build)


@graft
def whip():
    """Control Flames: a whip of fire, from the hand along a curve that runs out and snaps, 1 block long to the front (stretch it). Frames 0 to 6, the snap at frame 4."""
    def build(m, f):
        t = f / 6
        n = 14
        def p(q):
            a = (1 - ease(0, .7, t)) * 2.6 * (1 - q) + math.sin(q * 6 - t * 7) * .5 * (1 - t * .7)
            return V((math.sin(a) * 4.5 * q, 3 * math.sin(math.pi * q) * (1 - t) + .8 * math.sin(q * 9 - t * 9) * q, -16 * q * (.5 + .5 * ease(0, .65, t))))
        for i in range(n):
            a, b = p(i / n), p((i + 1) / n)
            w = 1.5 * (1 - .75 * i / n)
            m.slab(f'w{i}', a, b, w, w, (0, 1, .1), 'flame_core' if i % 3 == 0 else 'flame', ext=.1)
            m.ray(f'f{i}', a, a + V((.3 * math.sin(i * 2 + f), 2.4 * w, .9)), w * 1.4, 'flame_thin', .3, (1, 0, .2), parts=2)
        o = math.exp(-((f - 4.2) / .9) ** 2) + .02
        rays(m, 'k', tuple(p(1)), 9, .6, 6, 1.1 * o, 'flame_core', seed=3)
    return frames('a whip of fire', 7, build)


@graft
def flame_ring():
    """From Sequence 5 on a ring of fire goes with you: flames all round, 1.5 blocks out, at knee height. Worn. Frames run round."""
    def build(m, f):
        t = f / 6
        for i in range(24):
            a = i / 24 + t / 24
            h = 7 + 3.5 * math.sin((i / 6 + t) * TAU)
            m.ray(f'f{i}', polar(a, 24, 6), polar(a - .025, 24.8, 6 + h), 5.6, 'flame' if i % 3 else 'flame_core', 1.0, polar(a, 1), parts=3)
            m.slab(f'b{i}', polar(a, 24, 6), polar(a + 1 / 24, 24, 6), 1.8, 1.6, polar(a, 1), 'flame_core', ext=.1)
    return frames('a ring of fire that goes with you', 6, build)


@graft
def flame_ball():
    """A flame that has been shaped into a ball, for the throw: 1 block wide, tongues trailing behind it. Flies to the front. Frames burn."""
    def build(m, f):
        t = f / 6
        ball(m, 'c', (0, 0, 0), 4.2, 'flame_core', 9, 6)
        ball(m, 'b', (0, 0, 0), 5.6 + .4 * math.sin(t * TAU), 'flame_thin', 10, 6)
        for i in range(14):
            a = i / 14 * TAU + t * TAU / 14
            d = V((math.sin(a), math.cos(a), 0))
            r = 4.4 if i % 2 else 2.4
            m.ray(f't{i}', d * r + V((0, 0, .5)), d * r * .5 + V((0, 0, 11 + 4 * math.sin(i * 2 + t * TAU))), 3.0, 'flame' if i % 3 else 'flame_core', .8, d, parts=3)
    return frames('a ball of fire', 6, build)


@graft
def flame_waits():
    """A fireball or a blast that was about to go off waits: a ball of fire that has stopped, a cage of twine tied round it, a knot on top. 1 block wide. Frames strain."""
    def build(m, f):
        s = 1 + .04 * math.sin(f / 4 * TAU * 2)
        ball(m, 'c', (0, 0, 0), 5.0 * s, 'flame', 9, 6)
        ball(m, 'd', (0, 0, 0), 6.0 * s, 'flame_thin', 9, 6)
        for i, n in enumerate(((0, 1, 0), (1, 0, 0), (0, 0, 1), (1, 0, 1))):
            m.ring_of(f'r{i}', (0, 0, 0), 6.6 * s, .7, .7, 'twine', 18, n)
        knot(m, 'k', (0, 7.6 * s, 0), 2.2, 'twine', w=.8)
        for i in range(8):
            a = i / 8 * TAU + .2
            d = V((math.sin(a), math.cos(a * 1.3) * .7, math.cos(a)))
            m.ray(f'f{i}', unit(d) * 6.2 * s, unit(d) * (8.6 + .6 * math.sin(i + f * 2)), 1.6, 'flame_core', .6, np.cross(d, (0, 1, .1)), parts=2)
    return frames('a blast that waits', 4, build)


@graft
def flame_pulled():
    """Fire is pulled out of somebody who burns: it leaves their body in one piece, still in their shape, toward your hand. Worn; it goes to the front. Frames 0 to 8."""
    def build(m, f):
        t = f / 8
        q = ease(.05, 1, t)
        for i in range(16):
            y = 2 + (i * 11) % 30
            a = i / 16
            r = 6 if y < 24 else 4.4
            p0 = polar(a, r, y)
            p1 = V((0, 18, -30))
            u = max(0, min(1, q * 1.35 - .35 * (i % 5) / 5))
            p = lerp(p0, p1, u) + V((3 * math.sin(i * 2) * math.sin(math.pi * u), 4 * math.sin(math.pi * u), 0))
            back = lerp(V((0, 1, 0)), unit(p0 - p1), min(1, u * 2))
            k = 1 - .45 * u
            m.ray(f'f{i}', p, p + unit(back) * 9 * k, 4.4 * k, 'flame' if i % 3 else 'flame_core', 1.4 * k, (1, 0, .1), parts=3)
    return frames('fire is pulled out of somebody', 9, build)


@graft
def flame_dies():
    """A flame is put out: it draws itself together into a glowing dot, a thread of smoke goes up. 1 block. Frames 0 to 8."""
    def build(m, f):
        t = f / 8
        fire(m, 'f', (0, 0, 0), 5 * (1.02 - ease(0, .5, t)), 13 * (1.02 - ease(0, .5, t)), t * 2, 8, 2)
        m.stud('d', (0, 1, 0), 1.4 * (1.05 - ease(.5, 1, t)), 'ember')
        smoke(m, 's', [(0, 1, 0), (1.5, 9, 0), (-1, 18, 1), (1, 27, 0)], .6, 2.6 * ease(.2, .7, t) * (1.06 - ease(.8, 1, t)) + .1, t, 'smoke_pale', 6)
    return frames('a flame is put out', 9, build)


@graft
def flame_air():
    """From Sequence 4 on flames come out of the air: a thin yellow seam opens and fire falls out of it. 1.5 blocks wide. Frames burn."""
    def build(m, f):
        t = f / 6
        seam(m, 's', [(-11, 1.2, 0), (0, -.6, 0), (11, .8, 0)], 3.2, .8, n=7, behind='flame_core')
        for i in range(11):
            x = (i - 5) * 1.9
            q = (t + i * .37) % 1
            h = 9 * math.sin(math.pi * q) + 1
            m.ray(f'f{i}', (x, 0, -.4), (x + 1.4 * math.sin(i * 2 + t * TAU), h, -1.2), 3.6 * math.sin(math.pi * q) + .3, 'flame' if i % 3 else 'flame_core', 1.0, parts=3)
            m.stud(f'd{i}', (x, -1 - 15 * q, -.8), 1.1 * (1 - q) + .05, 'ember')
    return frames('flames come out of the air', 6, build)


@graft
def frost_flame():
    """From Sequence 1 on fire and frost change places: flames as pale as ice, frost at their foot, flakes instead of sparks. 1 block. Frames flicker slowly."""
    def build(m, f):
        t = f / 6
        fire(m, 'f', (0, .4, 0), 5.4, 15, t, 10, 6, looks=('frost_flame', 'white_light', 'ice_thin'))
        for i in range(9):
            d = polar(i / 9 + .03, 1)
            m.ray(f'i{i}', d * 3 + V((0, .3, 0)), d * (7 + 2.5 * (i % 3)) + V((0, 2.4 + (i % 2) * 2, 0)), 2.2, 'ice', 1.4, (0, 1, .1), parts=2)
        for i in range(6):
            q = (t + i / 6) % 1
            m.star(f's{i}', tuple(polar(i * .381, 6, 4 + 17 * q)), 1.4 * math.sin(math.pi * q) + .05, 'white_light', 6, w=.3, thick=.2, spin=q)
    return frames('flames that freeze', 6, build)


# ------------------------------------------------------------------ Sleight of Hand

@graft
def sleight():
    """Sleight of Hand: a white glove comes out of a seam in the air, closes on something and is gone with it. At the thing; the glove comes from behind. Frames 0 to 9, it closes at frame 5."""
    def build(m, f):
        t = f / 9
        o = math.sin(math.pi * min(1, .06 + t * .96)) ** .6
        z = lerp(12, 1.5, ease(.05, .45, t)) + 11 * ease(.6, .95, t)
        seam(m, 's', [(-1, 8, 11), (0, 0, 11), (.8, -8, 11)], 9, o, n=6)
        k = max(.08, o)
        m.fist('g', (0, 0, z + 5 * k), (0, -.05, -1), (0, -1, 0), 7.4 * k, 'shirt', lerp(.05, .92, ease(.4, .6, t)), .9, 1, None)
        m.limb('a', [(0, 0, z + 5.4 * k), (0, 0, z + 9.5 * k)], 2.1 * k, 2.4 * k, 'suit', 8, n=1)
        m.ring_of('c', (0, 0, z + 5.4 * k), 2.4 * k, 1.3 * k, .6 * k, 'shirt', 9, (0, 0, 1))
    return frames('a hand out of nowhere', 10, build)


@graft
@looks('g')
def hands_swap():
    """What you hold for what they hold: two arcs of twine that run into each other's place, 1 block long to the front, a knot in the middle. Frames 0 to 8, the change at frame 4."""
    def build(m, f):
        t = f / 8
        for s in (-1, 1):
            for i in range(9):
                p = lambda q: V((s * 4.6 * math.sin(math.pi * q), s * 1.6 * math.sin(math.pi * q), -16 * q))
                head = t * 1.25
                q0 = i / 9 if s > 0 else 1 - i / 9
                q1 = (i + 1) / 9 if s > 0 else 1 - (i + 1) / 9
                on = math.exp(-((i / 9 - head) / .28) ** 2) + .1
                m.slab(f'l{s}{i}', p(q0), p(q1), 1.3 * on, 1.1 * on, (0, 1, 0), 'grafting_light', ext=.05)
        knot(m, 'k', (0, 0, -8), 2.4 * math.sin(math.pi * min(1, .06 + t * .94)) + .2, 'twine', w=.7, normal=(0, 1, 0))
    return frames('they change places', 9, build)


@graft
def out_of_the_hat():
    """From Sequence 2 on you pull any ordinary thing out of nowhere: a top hat turns over, two long white ears come up, a rabbit looks out. Frames 0 to 9; hold frame 9."""
    def build(m, f):
        t = f / 9
        up = ease(.2, .9, t)
        lathe(m, 'h', [(5.6, 9), (5.0, 0)], 'suit', 12, back='velvet_red')
        lid(m, 'hb', (0, .1, 0), 5.0, 'suit', segs=12)
        lathe(m, 'r', [(8.6, 9.6), (5.5, 9)], 'suit', 12, back='suit')
        m.ring_of('b', (0, 7.6, 0), 5.65, 1.6, .3, 'red', 14)
        y = lerp(1.5, 12.5, up)
        ball(m, 'k', (0, y, 0), 3.0, 'conf_white', 9, 6)
        ball(m, 'n', (0, y - .8, -2.4), 1.5, 'conf_white', 7, 4)
        m.stud('q', (0, y - .3, -3.8), .5, 'lips')
        for s in (-1, 1):
            m.stud(f'e{s}', (s * 1.7, y + .7, -2.3), .6, 'ink')
            tip = V((s * (2.2 + 1.5 * (1 - up)), y + 9.4 * (.5 + .5 * up), .6 + .8 * math.sin(t * 9 + s)))
            m.limb(f'a{s}', [(s * 1.2, y + 2.4, .3), (s * 1.8, y + 6 * (.6 + .4 * up), .2), tip], 1.0, .5, 'conf_white', 6, n=3)
            m.stud(f'p{s}', (s * 2.4, 9.6 + 1.0 * up, -5.4), 1.1 * (up + .08), 'conf_white')
        rays(m, 's', (0, 14, 1), 9, 7, 7 + 6 * math.sin(math.pi * t) + .1, .7 * math.sin(math.pi * min(1, .06 + t * .92)), 'yellow_light', seed=4)
    return frames('out of the hat', 10, build)


# ------------------------------------------------------------------ seams and knots

@graft
def seam_():
    """A seam in the air, as if two pictures had been sewn together: 1 block high, upright, thick stitches. The sign that something here has been tied to something else. Frames strain."""
    def build(m, f):
        s = math.sin(f / 4 * TAU)
        seam(m, 's', [(.6 * s, 16, 0), (-.8, 8, 0), (.5, 0, 0)], 3.4, .06 + .05 * s, n=6)
    return frames('a seam in the air', 4, build)


@graft
def seam_ray():
    """The same lying, 1 block long to the front: a line of stitches along something that has been tied on. Frames run."""
    def build(m, f):
        t = f / 4
        for i in range(8):
            p = lambda q: V((.35 * math.sin(q * TAU * 1.5), 0, -16 * q))
            m.slab(f'l{i}', p(i / 8), p((i + 1) / 8), .4, .3, (0, 1, 0), 'void', ext=.05)
        for i in range(6):
            q = (i + t) / 6
            k = math.sin(math.pi * q) ** .4 + .05
            p = V((.35 * math.sin(q * TAU * 1.5), .3, -16 * q))
            m.slab(f's{i}', p + V((1.5 * k, 0, .4)), p - V((1.5 * k, 0, .4)), .55 * k, .5 * k, (0, 1, 0), 'twine')
    return frames('a line of stitches', 4, build)


@graft
def two_places_opens():
    """Two Places: the air is cut open, 3 blocks wide and high, the stitches come out one after the other, gray light behind it. Frames 0 to 9; then two_places."""
    def build(m, f):
        t = f / 9
        seam(m, 's', [(1.6, 48, 0), (-1.4, 34, 0), (1.2, 18, 0), (-.8, .5, 0)], 44, ease(.05, 1, t) * 1.0, n=9, behind='fog_light')
    return frames('two places are tied together', 10, build)


@graft
def two_places():
    """The opening between two places as long as it lasts, 3 blocks wide and high: torn edges that hang and stir, broken stitches, a thin rim of light. Its middle is empty: the other place shows there (Passages). Frames stir."""
    def build(m, f):
        t = f / 6
        n = 11
        line = through([V((1.6, 48, 0)), V((-1.4, 34, 0)), V((1.2, 18, 0)), V((-.8, .5, 0))], n * 2)
        for i in range(n * 2):
            q = (i + .5) / (n * 2)
            half = 22 * math.sin(math.pi * q) ** .8 + 1.4
            for s in (-1, 1):
                w = half + .5 * math.sin((t + i * .13) * TAU)
                h1 = 22 * math.sin(math.pi * min(1, (i + 1.5) / (n * 2))) ** .8 + 1.4
                a, b = line[i] + V((s * w, 0, 0)), line[i + 1] + V((s * (h1 + .5 * math.sin((t + (i + 1) * .13) * TAU)), 0, 0))
                m.slab(f'l{i}{s}', a, b, 2.2, .9, (0, 0, -1), 'leather', ext=.3)
                m.slab(f'g{i}{s}', a - V((s * 1.3, 0, .1)), b - V((s * 1.3, 0, .1)), .6, .5, (0, 0, -1), 'fog_light', ext=.2)
                if i % 2:
                    e = a + V((s * 3.4, .6, -.4))
                    m.slab(f'q{i}{s}', e, a - V((s * 1.4, -.2, .7)), 1.0, .9, (0, 0, -1), 'twine')
                    m.slab(f'h{i}{s}', a - V((s * 1.4, -.2, .7)), a - V((s * (2.6 + .4 * math.sin((t + i * .2) * TAU)), 3.2, 1.2)), .8, .7, (0, 0, -1), 'twine')
    return frames('an opening between two places', 6, build)


@graft
@looks('g')
def no_way_out():
    """No Way Out: the circle whose end has been sewn to its beginning, for the ground, 1 block from the middle to its line (scale it to 16)."""
    m = Thing('a circle that has been sewn')
    m.flat('f', '@ring_sewn', 34, .1)
    return m


@graft
@looks('g')
def way_turns():
    """Whoever leaves it comes back in on the other side: a way that bites its own tail. An arrow of twine-coloured light that runs once round and into its beginning. Over the ground, 1 block wide. Frames run round."""
    def build(m, f):
        t = f / 8
        n = 16
        for i in range(n):
            a = t - (i + .5) / n * .86
            k = 1 - i / n * .75
            m.slab(f'l{i}', polar(a - .5 / n, 6.4), polar(a + .5 / n, 6.4), 1.5 * k, .7 * k, (0, 1, 0), 'grafting_light', ext=.1)
        m.ray('h', polar(t - .02, 6.4), polar(t + .1, 6.2), 4.4, 'grafting_light', .9, (0, 1, 0), parts=3)
        knot(m, 'k', tuple(polar(t + .12, 6.4)), 1.7, 'twine', w=.6, normal=(0, 1, 0))
    return states('a way that bites its own tail', 8, build)


@graft
def skip():
    """Skip the Middle: a ribbon with a beginning and an end; its middle folds away, the two ends are sewn together, the rest falls. Over the thing, 2 blocks wide. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        q = ease(.1, .6, t)
        for s in (-1, 1):
            x = lerp(13, 3.0, q) * s
            m.slab(f'e{s}', (x + s * 3, 6, 0), (x - s * 3, 6, 0), 4.6, .4, (0, 0, -1), 'yellow' if s > 0 else 'red')
            m.words(f'w{s}', 'A' if s > 0 else 'Z', (x + s * .6, 6, -.4), 2.6, 'paper', .5)
        n = 8
        for i in range(n):                                             # the middle: a loop that hangs lower and lower, then falls
            u0, u1 = i / n * 2 - 1, (i + 1) / n * 2 - 1
            w = lerp(10, .3, q)
            drop = lambda u: -(1 - u * u) * 13 * q - 30 * ease(.65, 1, t) ** 2
            z = 1.05 - ease(.8, 1, t)
            p = lambda u: V((u * w + math.sin(u * math.pi) * 4 * q, 6 + drop(u) * 1.0, .6 * q * math.sin(u * 5)))
            d = unit(p(u1) - p(u0))
            m.slab(f'm{i}', p(u0), p(u1), 4.4 * z, .3, unit(np.cross(d, (0, 0, 1)) * .01 + V((0, 0, -1))), 'paper' if i % 2 else 'paper_shade', ext=.1)
        for i in range(4):
            k = max(.05, min(1, t * 8 - 5 - i * .4))
            m.slab(f's{i}', (-1.5 * k, 4.4 + i * 1.1, -.5), (1.5 * k, 4.9 + i * 1.1, -.5), .5 * k, .5 * k, (0, 0, -1), 'twine')
    return frames('the middle does not happen', 10, build)


@graft
@looks('g')
def target_mark():
    """Another Target: rings of red and paper, what everything will be aimed at from now on. 1 block wide, upright, over the enemy, the stone, or itself. Frames glide."""
    def build(m, f):
        k = 1 + .06 * math.sin(f / 6 * TAU)
        for i, (r, l) in enumerate(((7, 'red'), (5.4, 'conf_white'), (3.8, 'red'), (2.2, 'conf_white'))):
            m.disc(f'd{i}', (0, 0, -.15 * i), r * k, l, segs=18)
        m.stud('c', (0, 0, -.7), 1.0, 'red_light')
        m.loop('o', (0, 0, 0), 7.4 * k, .6, 'twine', deep=.8, segs=22)
        for i in range(8):
            a = i / 8 * TAU
            d = V((math.sin(a), math.cos(a), 0))
            m.slab(f's{i}', d * 8.6 * k, d * 6.4 * k + V((.5, 0, -.5)), .55, .5, (0, 0, -1), 'twine')
    return frames('the other target', 6, build)


@graft
def other_target():
    """The aim that has been turned: a gray line that wanted to go straight on is bent aside in a knot. At whoever aims, front to the new target, 1 block long. Frames run."""
    def build(m, f):
        t = f / 6
        for i in range(8):
            q = (i + t) / 8
            k = math.sin(math.pi * q) ** .5 + .05
            m.slab(f'l{i}', (0, 0, -16 * q), (0, 0, -16 * q - 1.3), .7 * k, .5 * k, (0, 1, 0), 'red_light')
        for i in range(4):
            m.slab(f'g{i}', (1.6 + i * 2.4, 0, .4), (3.0 + i * 2.4, 0, .5), .6 - .12 * i, .4, (0, 1, 0), 'fog_thin')
        knot(m, 'k', (0, 0, 0), 2.6, 'twine', w=.9, normal=(0, 1, 0))
    return frames('aimed at something else', 6, build)


@graft
def knot_ties():
    """Two ends are tied together: two ropes find each other, loop through each other and are pulled tight. 1 block wide. Frames 0 to 8; hold frame 8."""
    def build(m, f):
        t = f / 8
        knot(m, 'k', (0, 0, 0), 5.2, 'twine', 'thread_seen', 1.7, ease(.1, .9, t) * 1.0, ends=lerp(1.7, 1.25, t))
        o = math.sin(math.pi * ease(.7, 1, t)) + .02
        rays(m, 'r', (0, 0, .5), 10, 7, 7 + 6 * o, .9 * o, 'grafting_light', seed=2)
    return frames('two ends in a knot', 9, build)


@graft
def knot_breaks():
    """The Permission of Grafting: nothing is joined unless you let it. The knot jumps open, the ropes fly apart. Frames 0 to 7."""
    def build(m, f):
        t = f / 7
        z = 1.05 - ease(.75, 1, t)
        for s, l in ((-1, 'twine'), (1, 'thread_seen')):
            for i in range(7):
                a = (i / 7 - .5) * 3.4
                p = lambda v: V((s * (2 + 10 * t + 3.6 * math.cos(v) * (1 - .5 * t)), 4.6 * math.sin(v) * (1 + .5 * t) - 7 * t * t, 1.5 * math.sin(v * 2) * s))
                m.slab(f'r{s}{i}', p(a), p(a + 3.4 / 7), 1.7 * z, 1.7 * z, (0, 0, -1), l, ext=.2)
        rays(m, 'k', (0, 0, 0), 12, 1 + 6 * t, 3 + 13 * t, 1.1 * (1.04 - t), 'white_light', seed=5)
    return frames('the knot jumps open', 8, build)


@graft
def authority_stone():
    """From Sequence 0 on: an authority that belongs to a stone now. A plain gray stone with a crown of twine round it and a sign of light that has gone dim in it. 0.6 blocks. Frames: the stone does nothing with it."""
    def build(m, f):
        ball(m, 's', (0, 4, 0), 5, 'stone', 8, 5, .22, 3, tall=.8)
        m.ring_of('r', (0, 5, 0), 5.3, .8, .8, 'twine', 16, (.1, 1, .05))
        m.ring_of('q', (0, 4, 0), 5.2, .8, .8, 'twine', 16, (1, .1, .1))
        knot(m, 'k', (0, 9.2, 0), 2.2, 'twine', w=.8, normal=(0, 1, 0))
        m.disc('l', (0, 4.2, -4.9), 1.9 + .15 * math.sin(f / 6 * TAU), 'yellow_dark', segs=10)
        m.stud('p', (0, 4.2, -5.0), .8, 'yellow')
    return frames('an authority that belongs to a stone', 6, build)


# ------------------------------------------------------------------ No Distance

@graft
def no_distance():
    """No Distance: the blow has already arrived. A seam opens in its chest and a fist comes out of it, toward the front. Worn; the fist is at the height of the breast. Frames 0 to 8, the blow at frame 2."""
    def build(m, f):
        t = f / 8
        o = math.sin(math.pi * min(1, .14 + t * .86)) ** .6
        seam(m, 's', [(-1, 28, -3.4), (.6, 20, -3.6), (-.6, 11, -3.4)], 9, o, n=6, behind='void')
        z = lerp(1, -11, ease(0, .25, t)) + 11 * ease(.6, 1, t)
        k = max(.08, o)
        m.fist('f', (0, 19.6, z + 1.5), (0, 0, -1), (0, -1, 0), 8.4 * k, 'skin', .98, .7, 1, 'nail')
        m.limb('a', [(0, 19.6, z + 1.8), (0, 19.6, z + 8)], 2.1 * k, 2.6 * k, 'suit', 8, n=1)
        w = math.exp(-((f - 2) / 1.3) ** 2) + .02
        rays(m, 'r', (0, 19.6, -6 - 8 * t), 13, 3 + 8 * t, 7 + 17 * t, 1.7 * w, 'white_light', seed=1)
        m.loop('l', (0, 19.6, -6 - 4 * t), 4 + 11 * t, 1.6 * w, 'white_light', deep=.7 * w, segs=20)
    return frames('a blow without a way', 9, build)


@graft
def no_distance_from():
    """Where it began: you strike into the empty air and your hand is gone up to the wrist, in a seam. At the hand, front to where you strike. Frames 0 to 8."""
    def build(m, f):
        t = f / 8
        o = math.sin(math.pi * min(1, .14 + t * .86)) ** .6
        seam(m, 's', [(-.6, 7, -4), (.5, 0, -4), (-.4, -7, -4)], 6, o, n=5, behind='void')
        for i in range(2):
            m.loop(f'r{i}', (0, 0, -4.4), 3 + (6 + 3 * i) * t, .7 * (1.05 - t), 'grafting_light', deep=.4, segs=18)
    return frames('a hand that strikes into nothing', 9, build)


# ------------------------------------------------------------------ an idea, tied to somebody

IDEAS = {'light': ('Feather', 'light'), 'heavy': ('Anvil', 'heavy'), 'slippery': ('Ice', 'slippery'), 'burning': ('Torch', 'burning'), 'brittle': ('Glass', 'brittle'), 'dry': ('Sponge', 'dry'), 'loud': ('Bell', 'loud'),
         'soft': ('Wool', 'soft'), 'prickly': ('Cactus', 'prickly'), 'sticky': ('Honey', 'sticky'), 'slow': ('Clock', 'slow'), 'target': ('Arrow', 'a target'), 'delicious': ('Bread', 'delicious'), 'young': ('Seed', 'young'), 'open': ('Book', 'open')}


def _idea(which, m, f):
    t = f / 6
    s = math.sin(t * TAU)
    m.loop('o', (0, 8, 0), 7.6, .55, 'twine', deep=.6, segs=22, wave=lambda a: 1 + .015 * math.sin(a * TAU * 4 + t * TAU))
    knot(m, 'q', (0, .2, 0), 2.0, 'twine', w=.7)
    m.slab('t', (0, -.8, 0), (.4 * s, -6, 0), .35, .35, (0, 0, -1), 'twine')
    m.disc('g', (0, 8, .8), 7.0, 'fog_faint', segs=16)
    c = V((0, 8 + .3 * s, 0))
    if which == 'light':
        m.blade('f', c + V((-3, -5, 0)), c + V((3.4, 5, -.5)), 3.6, (0, 0, -1), 'conf_white', bend=.9, parts=5, thick=.2)
        m.slab('r', c + V((-3.8, -6, -.3)), c + V((3.0, 4.4, -.6)), .35, .35, (0, 0, -1), 'bone')
    elif which == 'heavy':
        m.brick('a', tuple(c + V((-4.6, 1, -1.8))), tuple(c + V((3.4, 3.8, 1.8))), 'iron')
        m.ray('n', c + V((3.2, 2.6, 0)), c + V((6.4, 3.0, 0)), 2.6, 'iron', 2.4, parts=2)
        m.brick('b', tuple(c + V((-1.6, -2, -1.4))), tuple(c + V((1.6, 1, 1.4))), 'iron')
        m.brick('c', tuple(c + V((-3.6, -4, -2))), tuple(c + V((3.4, -2, 2))), 'iron_edge')
    elif which == 'slippery':
        m.brick('i', tuple(c + V((-3.6, -3.6, -3))), tuple(c + V((3.6, 3.6, 3))), 'ice')
        for i in range(3):
            m.slab(f's{i}', c + V((-2.4 + i * 1.6, -2.4, -3.2)), c + V((-.4 + i * 1.2, 1.6, -3.2)), .4, .2, (0, 0, -1), 'white_light')
    elif which == 'burning':
        m.slab('s', c + V((0, 0, 0)), c + V((0, -5.6, 0)), 1.5, 1.5, (0, 0, -1), 'wood')
        fire(m, 'f', tuple(c + V((0, .2, 0))), 1.6, 5.6, t, 6, 2)
    elif which == 'brittle':
        m.panel('p', c, (.08, 1, 0), (0, 0, -1), 8, 8.4, 'glass', 'glass', .4, 'white_light')
        for i, (a, l) in enumerate(((.3, 4), (1.6, 3.4), (2.9, 4.2), (4.2, 3.2), (5.4, 4))):
            m.crack(f'c{i}', [c + V((.4, .6, -.4)), c + V((math.sin(a) * l * .5 + .4, math.cos(a) * l * .5, -.4)), c + V((math.sin(a + .2) * l, math.cos(a + .2) * l, -.4))], .7, 'white_light', .2)
    elif which == 'dry':
        ball(m, 'b', tuple(c), 4.4, 'yellow', 9, 6, .12, 4, tall=.8)
        for i in range(13):
            d = unit(V((math.sin(i * 2.4), math.cos(i * 1.9) * .8, -1.2)))
            m.stud(f'h{i}', tuple(c + d * V((4.1, 3.4, 4.1))), .5 + .2 * (i % 2), 'yellow_dark')
    elif which == 'loud':
        with m.turned(place((0, 0, 0), z=16 * s, about=tuple(c + V((0, 4.6, 0))))):
            lathe(m, 'b', [(.9, c[1] + 4.4), (2.4, c[1] + 3.4), (2.8, c[1] - .6), (4.4, c[1] - 3)], 'gold', 10, back='gold_dark')
            m.stud('k', tuple(c + V((0, -3.6, 0))), 1.0, 'iron')
        for e in (-1, 1):
            for i in range(2):
                m.arch(f'w{e}{i}', [c + V((e * (4.4 + i * 1.2) * math.cos(a) , 5.6 * math.sin(a) * .7, 0)) for a in np.linspace(-.5, .5, 4)], .35, .3, 'yellow_light')
    elif which == 'soft':
        for i, (x, y, r) in enumerate(((0, 0, 3.6), (-2.8, .6, 2.6), (2.8, .4, 2.6), (-1.4, 2.4, 2.4), (1.6, 2.2, 2.4), (0, -2.4, 2.6))):
            ball(m, f'b{i}', tuple(c + V((x, y, -.4 * (i % 2)))), r + .1 * math.sin(t * TAU + i), 'conf_white', 8, 5, .1, i)
    elif which == 'prickly':
        m.limb('b', [c + V((0, -5, 0)), c + V((0, 4.4, 0))], 2.6, 2.4, 'leaf', 8, n=2)
        for i in range(18):
            a = i * 2.4
            p = c + V((math.sin(a) * 2.4, -4 + i * .5, -abs(math.cos(a)) * 2.4))
            m.fang(f'n{i}', tuple(p), tuple(p - c - V((0, p[1] - c[1], 0))), 1.9, .45, 'bone')
        m.star('f', tuple(c + V((0, 5.2, -.6))), 1.8, 'red', 5, thick=.5)
    elif which == 'sticky':
        lathe(m, 'j', [(2.2, c[1] + 3.6), (3.6, c[1] + 2), (3.8, c[1] - 2), (2.6, c[1] - 4)], 'glass', 10)
        lathe(m, 'h', [(3.2, c[1] + 1.2), (3.4, c[1] - 1.8), (2.3, c[1] - 3.8)], 'gold', 10)
        for i, (x, l) in enumerate(((-2.6, 4), (0, 6), (2.4, 3.4))):
            m.slab(f'd{i}', c + V((x, 3.6, -3.0)), c + V((x, 3.6 - l * (1 + .12 * s), -3.6)), 1.1, .8, (0, 0, -1), 'yellow')
            m.stud(f'e{i}', tuple(c + V((x, 3.6 - l * (1 + .12 * s), -3.6))), .9, 'yellow')
    elif which == 'slow':
        m.panel('c', c, (0, 1, 0), (0, 0, -1), 10, 10, '@clock_blank', 'brass', .8, 'brass')
        a = -.05 * math.sin(t * TAU)
        m.slab('h', c + V((0, 0, -.7)), c + V((math.sin(a) * 3.8, math.cos(a) * 3.8, -.7)), .5, .3, (0, 0, -1), 'ink')
        m.slab('i', c + V((0, 0, -.7)), c + V((2.6, -.6, -.7)), .7, .3, (0, 0, -1), 'ink')
    elif which == 'target':
        d = unit(V((-1, 1, 0)))
        m.slab('s', c - d * 5.4, c + d * 4, .7, .7, (0, 0, -1), 'wood_pale')
        m.ray('h', c + d * 3.6, c + d * 7, 2.8, 'steel', .8, parts=2)
        for e in (-1, 1):
            m.ray(f'f{e}', c - d * 3.4, c - d * 6.6 + V((d[1], -d[0], 0)) * e * 1.6, 1.6, 'conf_white', .3, parts=2)
    elif which == 'delicious':
        ball(m, 'b', tuple(c), 4.6, 'fur', 10, 6, tall=.6)
        for i in range(3):
            m.slab(f'c{i}', c + V(((i - 1) * 2.4 - .7, 2.0, -2.2)), c + V(((i - 1) * 2.4 + .7, .4, -3.6)), .7, .5, (0, .6, -1), 'wheat')
            q = (t + i / 3) % 1
            m.stud(f's{i}', tuple(c + V(((i - 1) * 2.4 + .8 * math.sin(q * 7), 3.4 + 4 * q, -1))), .6 * math.sin(math.pi * q) + .04, 'smoke_pale')
    elif which == 'young':
        ball(m, 's', tuple(c + V((0, -3, 0))), 2.0, 'wood', 7, 5, tall=1.2)
        g = 5.6 + .5 * s
        m.limb('t', [c + V((0, -2, 0)), c + V((.5, 1, 0)), c + V((0, g - 2, 0))], .6, .35, 'leaf', 6, n=3)
        for e in (-1, 1):
            m.leaf(f'l{e}', tuple(c + V((0, g - 2.6, 0))), tuple(c + V((e * 4.6, g - .4, -.6))), 2.6, (0, .4, -1), 'leaf', bend=.6)
    else:
        for e in (-1, 1):
            m.panel(f'p{e}', c + V((e * 2.7, 0, .6)), (0, 1, .2), (-e * .4, .2, -1), 5.4, 7.6, '@paper_written', 'leather', .8, 'paper_edge')
        q = (t * 2) % 1
        a = math.pi * q
        m.panel('l', c + V((math.cos(a) * 2.6, .4, -.8 - math.sin(a) * 2.4)), (0, 1, .2), (-math.sin(a) - .01, .1, -abs(math.cos(a)) - .1), 5.0, 7.2, '@paper_written', '@paper_written')


for _k, (_t, _i) in IDEAS.items():
    def _one(which=_k):
        return frames(f'the idea of being {IDEAS[which][1]}', 6, lambda m, f: _idea(which, m, f))
    add(graft, 'idea_' + _k, _one, f'{_t}: the idea of being {_i}, taken out of the thing and hung in a ring of twine, a knot under it. Over whoever has got it. Frames glide.')


@graft
@looks('g')
def idea_moves():
    """An idea goes over from the thing in your hand into somebody: a light on a thread of twine, 1 block long to the front, a knot at both ends. Frames 0 to 7."""
    def build(m, f):
        t = f / 7
        for i in range(8):
            p = lambda q: V((0, 1.2 * math.sin(math.pi * q), -16 * q))
            m.slab(f't{i}', p(i / 8), p((i + 1) / 8), .4, .4, (0, 1, 0), 'twine', ext=.05)
        for i in range(3):
            q = max(0, min(1, t * 1.2 - i * .06))
            p = V((0, 1.2 * math.sin(math.pi * q), -16 * q))
            ball(m, f'l{i}', tuple(p), 1.7 - .4 * i, 'grafting_light', 7, 5)
        ball(m, 'h', (0, 1.2 * math.sin(math.pi * min(1, t * 1.2)), -16 * min(1, t * 1.2)), 3.0, 'grafting_thin', 8, 5)
    return frames('an idea goes over', 8, build)


@graft
@looks('g')
def idea_ground():
    """From Sequence 0 on an idea can be tied to a place: stitches of light that run over the ground, 1 block from the middle to the line (scale it). Frames run round."""
    def build(m, f):
        t = f / 4
        for i in range(28):
            a = (i + t) / 28
            m.slab(f's{i}', polar(a, 14.6, .4), polar(a + .012, 17.4, .4), .7, .4, (0, 1, 0), 'grafting_light')
        for i in range(24):
            m.slab(f'l{i}', polar(i / 24, 16, .2), polar((i + 1) / 24, 16, .2), .4, .3, (0, 1, 0), 'twine', ext=.05)
    return frames('an idea tied to a place', 4, build)
