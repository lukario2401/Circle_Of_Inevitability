"""Shelf 'miracles': key 6 before the Curtain. What nobody can explain, the worms that are let out, wishes, and the eight miracles somebody can be struck by."""
import math

import numpy as np

import textures  # noqa: F401
from common import confetti, drops, eye, fire, knot, lamp, outline_of_lie, rays, scatter, shards, small_eye, smoke, splash, tentacle, worm, wriggle
from kit import LOOKS, TAU, Thing, V, add, ball, ease, frames, front_to, lathe, lerp, lid, looks, place, polar, pose, shelf, states, through, unit  # noqa: F401

miracles = shelf('miracles')


# ------------------------------------------------------------------ Something Is Wrong

@miracles
@looks('d')
def lamp_flickers():
    """Something Is Wrong: an old lamp nobody has put there, that goes dim and bright. 1 block high, on the ground or in the air. Frames: its light, twelve steps without a rhythm."""
    lits = (1, .9, .3, .85, 1, .12, .1, .7, .2, 1, 1.1, .5)

    def build(m, f):
        lamp(m, 'l', (0, 0, 0), 1.25, lits[f])
    return frames('a lamp nobody has put there', 12, build)


@miracles
@looks('g')
def light_wrong():
    """Over a lamp of the place itself: its light goes out from the middle, a dark ball with a thin rim of the light that was there. 1 block. Frames flicker."""
    lits = (1, .8, .25, .9, .5, .15, .7, .35)

    def build(m, f):
        k = lits[f]
        ball(m, 'd', (0, 8, 0), 5 * (1.25 - k), 'black_veil', 10, 6)
        for i in range(3):
            m.loop(f'r{i}', (0, 8, 0), 5.6 + 1.6 * i * k, .5 * k, 'lamp_thin', normal=((0, 0, 1), (1, 0, 0), (0, 1, 0))[i], deep=.4, segs=18)
    return frames('the light goes dim and bright', 8, build)


@miracles
@looks('s')
def wrong_steps():
    """Steps that come a little too late, and nobody makes them: one foot after the other presses into the ground. 3 blocks to the front. Frame n: the n-th print is pressed in, the one before fades."""
    def build(m, f):
        for i in range(6):
            age = f - i
            k = 1.0 if age == 0 else (.72 if age == 1 else (.4 if age == 2 else (.18 if age > 0 else .06)))
            x = 2.3 * (1 if i % 2 else -1)
            z = -4 - 8 * i
            m.disc(f's{i}', (x, .12, z), 2.0 * k + .1, 'black_thin', (0, 1, 0), 8)
            m.disc(f'h{i}', (x, .14, z + 4.0 * k), 1.4 * k + .1, 'black_thin', (0, 1, 0), 8)
            for q in range(6):
                a = q / 6
                m.stud(f'd{i}{q}', tuple(V((x, .4 + 1.5 * (age == 0), z)) + polar(a, 2.4 + (age == 0))), .5 * k + .05, 'earth')
    return states('steps that come too late', 7, build)


@miracles
def wrong_door():
    """A door that was shut is open: nothing but the crack of light it lets in, across the ground, 2 blocks long to the front, and a hand on its edge that lets go. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        q = ease(0, .8, t)
        m.ray('l', (0, .15, 32), (0, .15, 0), 2 + 15 * q, 'lamp_thin', .1, (0, 1, 0), parts=3)
        m.slab('v', (-1.2 - 5.6 * q, 0, .3), (-1.2 - 5.6 * q, 32, .3), .6, .4, (0, 0, -1), 'lamp_thin')
        k = max(.05, 1 - ease(.55, .85, t))
        for i in range(4):
            y = 19 + i * 1.6
            m.slab(f'f{i}', (-1.6 - 5.6 * q, y, -.6), (2.2 * k - 1.6 - 5.6 * q, y - .3, -1.2), 1.2 * k, 1.0 * k, (0, 0, -1), 'skin_dead')
    return frames('it was shut a moment ago', 10, build)


@miracles
def picture_looks():
    """A thing that has turned its face to you: a small picture in a crooked frame, the eyes of whoever is in it follow. For a wall, 1 block. Frames follow you from left to right and back."""
    def build(m, f):
        s = math.sin(f / 8 * TAU)
        with m.turned(place((0, 0, 0), z=7 + 1.5 * s)):
            m.panel('p', (0, 0, -.6), (0, 1, 0), (0, 0, -1), 10, 13, 'fog_deep', 'wood_dark', .8, 'wood_dark')
            for a, b in (((-6, -7.6, 0), (6, -7.6, 0)), ((-6, 7.6, 0), (6, 7.6, 0)), ((-6, -7.6, 0), (-6, 7.6, 0)), ((6, -7.6, 0), (6, 7.6, 0))):
                m.slab(f'f{a}{b}', V(a) - V((0, 0, .9)), V(b) - V((0, 0, .9)), 1.6, 1.4, (0, 0, -1), 'gold_dark', ext=.8)
            ball(m, 'b', (0, -6.4, -.6), 4.4, 'suit', 9, 5, tall=.7)
            m.disc('h', (0, 1.4, -1.2), 3.0, 'skin_dead', segs=12)
            m.disc('i', (0, 3.6, -1.1), 2.9, 'black_edge', segs=12)
            for e in (-1, 1):
                m.disc(f'w{e}', (e * 1.2, 1.4, -1.35), .75, 'conf_white', segs=8)
                m.disc(f'q{e}', (e * 1.2 + .36 * s, 1.4, -1.5), .36, 'void', segs=6)
    return frames('the eyes of a picture', 8, build)


@miracles
def haunted_eye():
    """From Sequence 1 on the house is haunted, at 0 the whole village looks back: an eye in the wall, between the stones, that opens. The front looks away from the wall, 1.5 blocks wide. Frames 0 to 6; then it stays and looks (small_eye on it). Backwards it is a wall again."""
    def build(m, f):
        t = ease(0, 1, f / 6)
        eye(m, 'e', (0, 0, -1.0 - 1.2 * t), 17, max(.04, t), (.0, 0), iris='@iris_gray')
        for i in range(12):
            a = i / 12 * TAU
            d = V((math.sin(a) * 1.35, math.cos(a), 0))
            m.crack(f'c{i}', [d * 8.0 * (.5 + .5 * t) * (.8 if i % 2 else 1), d * (9.5 + 2 * (i % 3)) * (.45 + .55 * t) + V((.8, .5, 0)), d * (11 + 3 * (i % 3)) * (.45 + .55 * t)], .9 * (.2 + .8 * t), 'black_edge', .2)
    return frames('the wall looks back', 7, build)


@miracles
@looks('s')
def wrong_air():
    """The edge of the place where something is wrong, over the ground, 1 block from the middle to it: a thin smear of gray that is not quite round and does not stand still. Frames creep."""
    def build(m, f):
        t = f / 8
        for i in range(30):
            k = lambda a: 16 * (1 + .03 * math.sin(a * TAU * 5 + t * TAU) + .02 * math.sin(a * TAU * 8 - t * TAU))
            a, b = i / 30, (i + 1) / 30
            w = 1.0 + .7 * math.sin(a * TAU * 3 + t * TAU)
            m.slab(f's{i}', polar(a, k(a), .3), polar(b, k(b), .3), w, .15, (0, 1, 0), 'mysteries_thin' if i % 4 else 'black_thin', ext=.1)
    return frames('here something is wrong', 8, build)


@miracles
@looks('g')
def go_unseen():
    """Go Unseen: nobody pays attention to you. The looks that come at you bend round you: gray lines from the front that part before the body and close again behind it. Worn. Frames run."""
    def build(m, f):
        t = f / 6
        for i in range(8):
            s = 1 if i % 2 else -1
            y = 5 + i * 3.6
            p = lambda q: V((s * (.6 + 9.5 * math.exp(-((q - .5) / .2) ** 2)), y + 1.2 * math.sin(q * 6 + i), -21 + 42 * q))
            for k in range(7):
                q0 = (k + t) / 7
                q1 = min(1, q0 + .1)
                w = .5 * math.sin(math.pi * q0) ** .5 + .03
                m.slab(f'l{i}{k}', p(q0), p(q1), w, w * .6, (0, 1, .1), 'fog_thin' if k % 2 else 'mysteries_thin', ext=.03)
    return frames('looks that bend round you', 6, build)


@miracles
@looks('g')
def unseen_shut():
    """What the others see for a moment, over their own eyes: a closed eye that turns away. Over a head. Frames 0 to 7."""
    def build(m, f):
        t = f / 7
        with m.turned(place((0, 0, 0), y=70 * ease(.4, 1, t))):
            z = 1.05 - ease(.75, 1, t)
            m.arch('l', [V((math.cos(a) * 5, -math.sin(a) * 2.4, 0)) for a in np.linspace(.05, math.pi - .05, 9)], .8 * z, .6 * z, 'mysteries_light')
            for i in range(5):
                a = math.pi * (.18 + .16 * i)
                m.slab(f'h{i}', (math.cos(a) * 5, -math.sin(a) * 2.4, 0), (math.cos(a) * 7, -math.sin(a) * 3.9 - .8, 0), .6 * z, .5 * z, (0, 0, -1), 'mysteries_light')
    return frames('nobody looks', 8, build)


# ------------------------------------------------------------------ Let Them Out

@miracles
@looks('s')
def worms_sleeve():
    """Let Them Out: worms stream out of your sleeve, a rope of them that lengthens to the front, 1 block long (stretch it to 8). Frames 0 to 9; hold 6 to 9 while they pour."""
    def build(m, f):
        t = f / 9
        q = ease(0, .65, t)
        for i in range(7):
            a = i / 7 * TAU + .6 * t
            r = 1.0 + 1.7 * ((i * .37) % 1)
            u0 = max(.02, min(1, q * (.75 + .25 * ((i * .618) % 1)) * (1 if i % 2 else .82)))
            pts = []
            for k in range(7):
                z = -16 * u0 * (1 - k / 6)
                s = math.sin(k * 1.4 + i + f * 1.1)
                pts.append(V((math.cos(a + k * .5) * r * (.3 + .7 * (1 - k / 6)) + .5 * s, math.sin(a + k * .5) * r * (.3 + .7 * (1 - k / 6)) + .4 * s, z - .05 * (6 - k))))
            worm(m, f'w{i}', pts, .78, feelers=3)
    return frames('worms out of a sleeve', 10, build)


@miracles
@looks('s')
def worms_ground():
    """They cover the ground: a carpet of a dozen worms, 2 blocks wide, that crawl over each other. Put several beside each other, or with worms_ring out to 12 blocks. Frames crawl."""
    def build(m, f):
        t = f / 8
        for i in range(14):
            a, r = i * 2.4, 13.5 * math.sqrt((i + .5) / 14)
            way = V((math.cos(i * 1.7), 0, math.sin(i * 1.7)))
            c = V((math.cos(a) * r, .9 + .5 * (i % 3), math.sin(a) * r))
            worm(m, f'w{i}', wriggle(c, way, 7 + 2 * (i % 3), 1.2, t + i * .29, 6), .8 + .1 * (i % 2), feelers=0, rings=3)
    return frames('the ground is worms', 8, build)


@miracles
@looks('s')
def worms_ring():
    """From Sequence 3 on they run out to all sides: a ring of worms that opens from 1 block to 4 (widen it to 12). Frames 0 to 9, over the ground."""
    def build(m, f):
        t = f / 9
        r = lerp(6, 60, ease(0, 1, t))
        z = 1.05 - .3 * ease(.85, 1, t)
        for i in range(20):
            a = i / 20
            d = polar(a, 1)
            c = polar(a + .01 * math.sin(i * 2), r * (.88 + .12 * ((i * .618) % 1)), .9 + 1.2 * abs(math.sin(i + t * 6)))
            worm(m, f'w{i}', wriggle(c, d, 9, 1.2, t * 1.6 + i * .3, 5), 1.0 * z, rings=2)
    return frames('worms to all sides', 10, build)


@miracles
@looks('s')
def worm_bites():
    """They crawl over somebody and bite: five worms wound round a body. Worn. Frames crawl; a gray gleam where each mouth is."""
    def build(m, f):
        t = f / 8
        for i in range(5):
            y = 4 + i * 5.6
            r = (3.4, 4.6, 6.2, 6.4, 4.8)[i] + 1.4
            a0 = i * .37 + t * .2 * (1 if i % 2 else -1)
            s = 1 if i % 2 else -1
            pts = [polar(a0 + s * k * .085, r + .3 * math.sin(k * 2 + t * TAU), y + k * .55 + .6 * math.sin(k + t * TAU)) for k in range(7)]
            worm(m, f'w{i}', pts, .95, feelers=3)
            h = pts[0]
            m.stud(f'g{i}', tuple(h * V((.9, 1, .9))), .8 + .3 * math.sin(t * TAU + i), 'red_light')
    return frames('they bite', 8, build)


@miracles
def worms_stand_up():
    """From Sequence 1 on they lay threads, at 0 you stand up somewhere else in one of them: worms run together to a heap that rises to the height of a person and falls away from you. Worn where you appear. Frames 0 to 9, you are there at frame 6."""
    def build(m, f):
        t = f / 9
        up = ease(.05, .6, t)
        off = ease(.65, 1, t)
        for i in range(16):
            y = (i * 2.1 + 1) * up * (1 - off) + .9
            r = lerp(13, 5.4 - .1 * i, ease(0, .5, t)) + 9 * off
            a = i * .381 + t * .5
            pts = [polar(a + k * .055, r + .3 * math.sin(k * 2), y + .3 * k * up * (1 - off)) for k in range(6)]
            worm(m, f'w{i}', pts, 1.1 * (1.04 - .25 * off), rings=2)
    return frames('you stand up in one of them', 10, build)


@miracles
def tentacle_out():
    """From Sequence 2 on tentacles that nobody sees grow out of you: one, dark and wet, 1 block long to the front (stretch it), its tip feeling about. Show it only to whoever is past seeing. Frames sway."""
    def build(m, f):
        t = f / 8
        pts = [V((2.2 * math.sin(q * 4 + t * TAU) * q, 3.2 * math.sin(q * 3 - t * TAU) * q, -16 * q)) for q in np.linspace(0, 1, 7)]
        line = tentacle(m, 't', pts, 2.4, .3, 12)
        for i in range(8):
            q = (i + 1.5) / 11
            p = line[int(q * 12)]
            m.stud(f's{i}', (p[0] - 1.6 * (1 - q), p[1] - .9 * (1 - q), p[2]), .75 * (1 - .6 * q), 'skin_dead')
    return frames('a tentacle nobody sees', 8, build)


@miracles
def tentacle_grabs():
    """One comes up out of the ground beside somebody, winds round them three times and holds. Worn by the victim. Frames 0 to 8; hold frame 8."""
    def build(m, f):
        t = ease(0, 1, f / 8)
        n = 16
        pts = [V((11, -1, 9))]
        for i in range(n):
            q = i / (n - 1)
            on = min(1, max(0, t * 1.3 - q * .3))
            a = q * 2.6 * on + .35
            p = polar(a, lerp(12, 7.4 - 1.2 * q, on), 2 + 25 * q * on)
            free = V((11 - 2 * q, 2 + 30 * q * (.3 + .7 * t), 9 + 3 * math.sin(q * 4)))
            pts.append(lerp(free, p, on * on))
        line = tentacle(m, 't', pts, 2.6, .4, 26)
    return frames('something holds you', 9, build)


# ------------------------------------------------------------------ wishes

@miracles
@looks('gu')
def wish_star():
    """A small star floats over everybody who wishes for something: pale gold, eight points, half a block wide, it breathes and turns. Over a head. Frames glide."""
    def build(m, f):
        t = f / 8
        s = math.sin(t * TAU)
        m.star('a', (0, 4 + .6 * s, 0), 3.4 + .3 * s, 'miracles_light', 4, w=1.1, thick=.7)
        m.star('b', (0, 4 + .6 * s, -.1), 2.0, 'yellow_light', 4, w=.8, thick=.6, spin=math.pi / 4)
        m.disc('h', (0, 4 + .6 * s, .5), 4.6 + .5 * s, 'yellow_halo', segs=14)
        for i in range(4):
            q = (t + i / 4) % 1
            m.stud(f'd{i}', (2.2 * math.sin(i * 2.4), 2 - 5 * q, .8 * math.cos(i * 2.4)), .35 * math.sin(math.pi * q) + .03, 'yellow_light')
    return frames('somebody wishes for something', 8, build)


@miracles
@looks('gu')
def wish_granted():
    """Grant a Wish: the star over their head opens like a flower, and gold dust falls over them. Worn, over the head. Frames 0 to 10."""
    def build(m, f):
        t = f / 10
        z = 1.05 - ease(.7, 1, t)
        c = V((0, 44, 0))
        k = 1 + 2.4 * ease(0, .5, t)
        for i in range(8):
            a = i / 8
            d = polar(a, 1)
            lift = lerp(1.2, -.35, ease(0, .6, t))
            u = V((d[0] * math.cos(lift), math.sin(lift), d[2] * math.cos(lift)))
            m.ray(f'p{i}', c, c + u * 4.2 * k, 2.4 * k * z * .7, 'miracles_light' if i % 2 else 'yellow_light', .5 * z, np.cross(u, (d[2], 0, -d[0])), parts=3)
        ball(m, 'h', tuple(c), 2.2 * k * z, 'yellow_halo', 9, 6)
        for i in range(26):
            q = max(0, min(1, t * 1.25 - (i % 7) * .04))
            p = polar(i * .381 + q * .2, 2 + 7 * math.sin(math.pi * .5 * q) * (.5 + .5 * ((i * .618) % 1)), 44 - 42 * q * q)
            m.stud(f'd{i}', tuple(p), .6 * math.sin(math.pi * min(1, .06 + q * .92)) + .03, 'yellow_light' if i % 3 else 'white_light')
    return frames('a wish comes true', 11, build)


@miracles
@looks('gu')
def wishes_held():
    """The Wishes you have earned circle round your hand: small stars on a ring, 1 block wide. Frame n: n of 9 of them are bright (for 18 and 36 use two and four rings)."""
    def build(m, f):
        for i in range(9):
            on = i < f
            p = polar(i / 9, 7, .8 * math.sin(i * 2))
            m.star(f's{i}', tuple(p), 1.9 if on else .8, 'yellow_light' if on else 'miracles_off', 4, w=.7 if on else .35, normal=tuple(polar(i / 9, 1)), thick=.5)
        for i in range(27):
            m.slab(f'r{i}', polar(i / 27, 7, 0), polar((i + 1) / 27, 7, 0), .18, .18, (0, 1, 0), 'yellow_thin')
    return states('Wishes', 10, build)


@miracles
@looks('gu')
def wish_():
    """Make a Wish: you shut your eyes, and all of your stars fall into one before your breast; it is held in both hands, and everything gets quiet. Worn. Frames 0 to 11, it is said at frame 8."""
    def build(m, f):
        t = f / 11
        c = V((0, 20, -9))
        q = ease(0, .6, t)
        for i in range(9):
            a = i / 9 + t * .6
            p = lerp(V((0, 26, 0)) + polar(a, 19, 6 * math.sin(i * 2)), c, ease(i * .03, .45 + i * .03, t))
            k = 2.2 * (1.04 - ease(.35, .7, t))
            m.star(f's{i}', tuple(p), k + .06, 'yellow_light', 4, w=.4 * k + .03, thick=.3)
        k = 1 + 4.5 * ease(.3, .75, t) - 4.4 * ease(.88, 1, t)
        m.star('w', tuple(c), 1.6 * k, 'white_light', 8, w=.45 * k, thick=.4, short=.5, spin=t * .8)
        ball(m, 'h', tuple(c), 1.5 * k, 'yellow_halo', 10, 6)
        w = math.exp(-((f - 8.3) / 1.2) ** 2) + .015
        for i in range(2):
            m.ring_of(f'r{i}', tuple(c), 4 + 26 * ease(.65, 1, t) * (1 - .3 * i), .5, 2.4 * w * (1 - .4 * i), 'miracles_light', 26, (0, 1, 0) if i == 0 else (0, 0, 1))
        rays(m, 'x', tuple(c), 16, 6, 10 + 24 * ease(.6, 1, t), 1.6 * w, 'white_light', seed=3)
    return frames('I wish', 12, build)


@miracles
@looks('g')
def wish_twists():
    """The bigger the wish, the more it twists: the star turns over once and one of its points is black. Over a head or the thing. Frames 0 to 8."""
    def build(m, f):
        t = f / 8
        with m.turned(place((0, 0, 0), y=180 * ease(.1, .9, t), z=30 * math.sin(math.pi * t))):
            for i in range(8):
                a = i / 8 * TAU
                d = V((math.sin(a), math.cos(a), 0))
                bad = i == 3 and t > .3
                m.ray(f'p{i}', (0, 0, 0), d * (7 if i % 2 == 0 else 4.4) * (1.35 if bad else 1), 2.2, 'black' if bad else 'miracles_light', .7, parts=2)
            m.stud('c', (0, 0, 0), 1.4, 'yellow_light' if t < .5 else 'mysteries')
        for i in range(5):
            m.slab(f'k{i}', (5 * math.sin(i * 1.3), -3 - i, 0), (5 * math.sin(i * 1.3 + .8), -4 - i - 3 * t, 0), .5 * t + .05, .3, (0, 0, -1), 'black_thin')
    return frames('it comes out a little differently', 9, build)


@miracles
@looks('gu')
def well_again():
    """I were well: light washes down a body, and everything bad falls off it as black scales. Worn. Frames 0 to 8."""
    def build(m, f):
        t = f / 8
        y = lerp(36, 1, ease(0, .8, t))
        for i in range(3):
            m.ring_of(f'r{i}', (0, min(36, y + i * 2.8), 0), 7 + .5 * i, .5, 1.8 - .5 * i, 'miracles_light' if i == 0 else 'yellow_halo', 18)
        for i in range(12):
            y0 = 4 + (i * 11) % 28
            q = max(0, min(1, (36 - y0) / 36 * -1 + t * 1.6))
            p = polar(i * .381, 6.5 + 5 * q, max(.4, y0 - 26 * q * q))
            k = 1.3 * (1.06 - q)
            m.slab(f's{i}', p + V((0, k, 0)), p - V((0, k, 0)), 1.6 * k, .4 * k, polar(i * .381, 1), 'black_edge')
    return frames('well again', 9, build)


@miracles
@looks('gu')
def unsaid():
    """It had not been said: a sentence in the air is crossed out, letter after letter runs back into the mouth it came from. 2 blocks wide, over the enemy. Frames 0 to 8."""
    def build(m, f):
        t = f / 8
        z = 1.04 - ease(.8, 1, t)
        for i in range(11):
            x = 15 - i * 3
            q = ease((10 - i) * .05, .45 + (10 - i) * .05, t)
            p = lerp(V((x, 5 + .8 * math.sin(i * 2), 0)), V((0, -9, 0)), ease(0, 1, q))
            k = 1.05 - q * .85
            m.slab(f'a{i}', p + V((0, 1.6 * k, 0)), p - V((0, 1.6 * k, 0)), .7 * k, .3, (0, 0, -1), 'mysteries_light')
            m.slab(f'b{i}', p + V((-.9 * k, (.9 if i % 2 else -.7) * k, 0)), p + V((.9 * k, (.7 if i % 3 else -1) * k, 0)), .6 * k, .3, (0, 0, -1), 'mysteries_light')
        q = ease(0, .3, t)
        m.slab('x', (18, 4.4, -.5), (lerp(17.5, -18, q), lerp(4.4, 5.8, q), -.5), 1.1 * z, .4 * z, (0, 0, -1), 'red_light')
    return frames('it was never said', 9, build)


@miracles
@looks('gu')
def mended():
    """It had never been broken: a stone comes back out of its splinters, gold in its cracks for a moment. 1 block. Frames 0 to 8. For each block that stands again."""
    def build(m, f):
        t = f / 8
        q = ease(0, .75, t)
        rnd = np.random.RandomState(3)
        for i in range(8):
            s = V(((i & 1) * 2 - 1, (i >> 1 & 1) * 2 - 1, (i >> 2 & 1) * 2 - 1))
            c = V((0, 8, 0)) + s * 4 + (s * (5 + 6 * rnd.rand()) + V((0, 6 * rnd.rand(), 0))) * (1 - q)
            u = unit(V((0, 1, 0)) * q + (rnd.rand(3) - .5) * 2 * (1 - q) + V((0, .01, 0)))
            n = unit(np.cross(u, (1, .01, 0)))
            h = 4 * (.55 + .45 * q)
            m.slab(f'b{i}', c + u * h, c - u * h, 2 * h, 2 * h, n, 'miracles_thin')
        w = math.sin(math.pi * ease(.5, 1, t)) + .03
        for i, n in enumerate(((1, 0, 0), (0, 1, 0), (0, 0, 1))):
            m.loop(f'l{i}', (0, 8, 0), 8.6, .7 * w, 'yellow_light', normal=n, deep=.7 * w, segs=4, wave=None)
    return frames('it stands again', 9, build)


@miracles
@looks('gu')
def friends_come():
    """We were not alone: a point of light comes down and a friend steps out of it. Worn by whoever arrives. Frames 0 to 8, they are there at frame 4."""
    def build(m, f):
        t = f / 8
        o = math.sin(math.pi * min(1, .06 + t * .9)) ** .7
        lathe(m, 'c', [(4.5 * o + .2, 60), (6.8 * o + .2, 20), (9 * o + .2, 0)], 'yellow_halo', 14)
        lathe(m, 'd', [(2.2 * o + .1, 66), (4 * o + .1, 0)], 'white_halo', 12)
        m.ring_of('r', (0, .4, 0), 5 + 12 * t, .4, 1.6 * (1.05 - t), 'miracles_light', 20)
        for i in range(12):
            q = (t * 1.3 + i / 12) % 1
            m.stud(f'd{i}', tuple(polar(i * .381 + q * .3, 8 - 2 * q, 34 * q)), .6 * math.sin(math.pi * q) * o + .03, 'yellow_light')
    return frames('a friend is here', 9, build)


@miracles
@looks('g')
def smaller():
    """This place were smaller: a frame of twine-thin light round something big draws itself together to a quarter, and what is in it with it. 4 blocks high, scale it to the creature. Frames 0 to 8."""
    def build(m, f):
        t = f / 8
        k = lerp(1, .25, ease(.1, .85, t))
        z = 1.05 - .6 * ease(.85, 1, t)
        a, h = 20 * k, 64 * k
        cs = [V((sx * a, y, sz * a)) for y in (.4, h) for sx, sz in ((1, 1), (1, -1), (-1, -1), (-1, 1))]
        for i in range(4):
            for q, (u, v) in enumerate(((cs[i], cs[(i + 1) % 4]), (cs[4 + i], cs[4 + (i + 1) % 4]), (cs[i], cs[4 + i]))):
                m.slab(f'e{i}{q}', u, v, 1.1 * z, 1.1 * z, (.1, .2, 1) if q < 2 else (1, 0, .1), 'miracles_light')
            d = unit(cs[4 + i] * V((1, 0, 1)))
            m.ray(f'r{i}', cs[4 + i] + d * 9 + V((0, 6, 0)), cs[4 + i] + d * 1.5 + V((0, 1, 0)), 2.6 * z, 'yellow_light', .5 * z, (0, 1, .2), parts=2)
    return frames('this place were smaller', 9, build)


@miracles
@looks('g')
def no_gods():
    """There were no gods here: an empty throne of pale lines over somebody whose powers do not work now, crossed out. Over a head, 1 block. Frames glide."""
    def build(m, f):
        s = .4 * math.sin(f / 6 * TAU)
        o = V((0, s, 0))
        for a, b in (((-4, 0, 2), (-4, 13, 2)), ((4, 0, 2), (4, 13, 2)), ((-4, 13, 2), (0, 16, 2)), ((0, 16, 2), (4, 13, 2)), ((-4, 5, 2), (4, 5, 2)), ((-4, 5, -3), (4, 5, -3)), ((-4, 5, 2), (-4, 5, -3)), ((4, 5, 2), (4, 5, -3)), ((-4, 0, -3), (-4, 8, -3)), ((4, 0, -3), (4, 8, -3)), ((-4, 8, -3), (-4, 8, 2)), ((4, 8, -3), (4, 8, 2))):
            m.slab(f'l{a}{b}', V(a) + o, V(b) + o, .55, .55, (.3, .2, -1), 'miracles_light', ext=.2)
        for q in (-1, 1):
            m.slab(f'x{q}', V((q * -7, 1, -5)) + o, V((q * 7, 15, -5)) + o, 1.2, .5, (0, 0, -1), 'red_light')
    return frames('no gods here', 6, build)


@miracles
@looks('gu')
def more_than_i_am():
    """I were more than I am: a second, taller you of pale light stands round you, a step higher. Worn, 1.5 times a person. Frames glide."""
    def build(m, f):
        t = f / 8
        s = math.sin(t * TAU)
        j = pose('casts', hand_l=(7, 15 + .8 * s, -4), hand_r=(-7, 15 - .8 * s, -4))
        with m.turned(place((0, 0, 1.5), size=1.45)):
            m.doll('d', j, 'miracles_thin', 'yellow_halo', 'miracles_thin')
        for i in range(7):
            a = (i - 3) * .3
            d = V((math.sin(a), math.cos(a), 0))
            m.ray(f'c{i}', V((0, 41, 3)) + d * 7.6, V((0, 41, 3)) + d * (13 + 2 * (i % 2 == 1) + s), 1.8, 'yellow_light', .4, parts=2)
    return frames('more than I am', 8, build)


@miracles
def city_rises():
    """There were a city here: a house pushes up out of the ground, plaster falls off it, its windows light one after the other. 3 blocks wide, 5 high. Frames 0 to 11; hold frame 11, or put blocks in its place."""
    def build(m, f):
        t = f / 11
        h = 78
        y = -h * (1 - ease(0, .75, t))
        lo = -.0
        top = y + h
        def wall(name, c, n, w):
            if top > 1:
                v = min(1, top / h)
                m.panel(name, (c[0], top / 2, c[2]), (0, 1, 0), n, w, top, ('@house_plain', 0, 0, 1, v))
        wall('f', (0, 0, -20), (0, 0, -1), 46)
        wall('b', (0, 0, 20), (0, 0, 1), 46)
        wall('l', (23, 0, 0), (1, 0, 0), 40)
        wall('r', (-23, 0, 0), (-1, 0, 0), 40)
        for s in (-1, 1):
            m.slab(f'r{s}', (0, max(2, top) + 16, s * .4), (0, max(1.5, top) + .5, s * 22), 50, 1.4, (0, .6, s), ('@roof', 0, 0, 1, 1))
            m.ray(f'g{s}', (s * 22.6, max(1, top), 0), (s * 22.6, max(1.5, top) + 15, 0), 38, 'stone_dark', 1.0, (1, 0, 0), parts=4)
        m.brick('k', (9, max(2, top) + 4, 5), (15, max(2, top) + 23, 11), 'rust')
        q = 1.06 - ease(.65, 1, t)
        for i in range(26):
            a = i / 26
            d = polar(a, 1)
            r = 25 / max(abs(d[0]), abs(d[2]) * 1.1)
            ball(m, f'e{i}', tuple(d * (r + 2 * math.sin(i)) + V((0, 1 + 2 * abs(math.sin(i * 1.7 + f)), 0))), 4.4 * q + .1, 'earth' if i % 3 else 'smoke_pale', 6, 4, .15, i)
    return states('a house comes up', 12, build)


# ------------------------------------------------------------------ Struck by a Miracle

@miracles
def train():
    """A train drives through, whether there are rails or not: a black locomotive with a brass bell, a lamp and a coal-black funnel, 7 blocks long, 3 wide, 4 high. In true size, front ahead, wheels at y 0. Frames roll."""
    def build(m, f):
        t = f / 6
        a = -t * TAU / 6                                               # its wheels have six spokes
        lathe_z = lambda name, rows, look, c, segs=12: m.skin(name, [[V((c[0] - math.sin(q / segs * TAU) * r, c[1] + math.cos(q / segs * TAU) * r, z)) for q in range(segs)] for z, r in rows], look, lap=1.03, lap_h=1.02)
        lathe_z('b', [(-44, 11.2), (-20, 11.6), (22, 11.6)], 'iron', (0, 32, 0), 14)
        m.disc('fr', (0, 32, -44.4), 11.4, 'iron_edge', segs=14)
        m.disc('fd', (0, 32, -44.9), 8.4, 'iron', segs=14)
        m.loop('fl', (0, 32, -45), 9.0, 1.2, 'brass', deep=1.0, segs=16)
        for i, z in enumerate((-36, -18, 0, 14)):
            m.ring_of(f'h{i}', (0, 32, z), 11.9, 1.6, .5, 'brass' if i % 2 else 'iron_edge', 14, (0, 0, 1))
        lathe(m, 'fu', [(5.6, 64), (4.2, 60), (3.8, 42)], 'iron', 10, cz=-34, back='void')
        m.ring_of('fk', (0, 63.4, -34), 5.8, 1.8, 1.0, 'brass', 12)
        lathe(m, 'do', [(.5, 50), (4.0, 48), (4.6, 41)], 'brass', 10, cz=-12)
        m.brick('ca', (-15, 18, 22), (15, 58, 44), 'red_dark')
        m.brick('ct', (-18, 58, 19), (18, 61, 47), 'iron')
        for s in (-1, 1):
            m.panel(f'w{s}', (s * 15.2, 45, 33), (0, 1, 0), (s, 0, 0), 13, 13, 'lamp', None, .1)
            m.brick(f'ru{s}', (min(s * 11, s * 16), 17, -46), (max(s * 11, s * 16), 19.4, 46), 'iron_edge')
            for i, (z, r) in enumerate(((-32, 7), (-14, 9.4), (8, 9.4), (32, 8))):
                x = s * 12.6
                m.loop(f'o{s}{i}', (x, r, z), r, 1.6, 'steel', normal=(s, 0, 0), deep=2.4, segs=16)
                for k in range(6):
                    q = a * (9.4 / r) * (1 if True else 0) + k / 6 * TAU if r == 9.4 else a + k / 6 * TAU
                    m.slab(f'p{s}{i}{k}', (x, r, z), (x, r + math.cos(q) * (r - .6), z + math.sin(q) * (r - .6)), 1.1, 1.0, (s, 0, 0), 'red')
                m.stud(f'n{s}{i}', (x, r, z), 1.8, 'brass')
            u = V((0, math.cos(a) * 4.4, math.sin(a) * 4.4)) if False else V((0, 3.6 * math.cos(t * TAU), 3.6 * math.sin(t * TAU)))
            m.slab(f'co{s}', V((s * 14.6, 9.4, -14)) + u, V((s * 14.6, 9.4, 8)) + u, 1.8, 1.1, (s, 0, 0), 'steel', ext=1)
            m.slab(f'cp{s}', (s * 14.4, 14, -40), V((s * 14.6, 9.4, -14)) + u, 1.4, 1.0, (s, 0, 0), 'steel')
            m.brick(f'bu{s}', (s * 9 - 2.6, 16, -53), (s * 9 + 2.6, 21, -46), 'iron')
        m.brick('fb', (-16, 14, -49), (16, 23, -45.5), 'red')
        for i in range(9):                                             # the cowcatcher
            x = (i - 4) * 3.4
            m.slab(f'cc{i}', (x, 14, -48), (x * 1.05, 1.2, -58 + abs(i - 4) * 1.5), 1.6, 1.4, (0, .4, -1), 'iron_edge')
        lathe(m, 'la', [(3.8, 3), (4.4, 0)], 'brass', 10)  if False else None
        ball(m, 'll', (0, 47, -47), 3.6, 'lamp', 9, 6)
        m.loop('lr', (0, 47, -48), 4.4, 1.3, 'brass', deep=4, segs=12)
        m.ray('lb', (0, 47, -110), (0, 47, -49), 26, 'lamp_thin', .4, (0, 1, 0), parts=3, tip=.3) if False else m.ray('lb', (0, 47, -50), (0, 42, -96), 9, 'lamp_thin', .5, (0, 1, 0), parts=2)
        for i in range(6):
            q = (t + i) / 6
            ball(m, f's{i}', (2.5 * math.sin(i * 2), 68 + 22 * q ** .7, -32 + 78 * q), 4.2 + 8 * q, 'smoke' if i % 2 else 'smoke_pale', 7, 4, .12, i)
        for i in range(4):
            q = (t + i / 4) % 1
            for s in (-1, 1):
                ball(m, f'v{s}{i}', (s * (16 + 8 * q), 6 + 3 * q, -40 + 16 * q), 1.6 + 3.4 * q, 'smoke_pale', 6, 3)
    return frames('a train', 6, build)


@miracles
def rails():
    """Rails that were never there: 3 blocks of them to the front, sleepers and all, that lie down before the train. Frame n of 8: how much of them is there."""
    def build(m, f):
        for i in range(8):
            on = i < f + 1
            z = -3 - 6 * i
            k = 1.0 if on else .06
            y = .7 if i < f else 2.2
            m.brick(f's{i}', (-15 * k - .1, y - .7, z - 1.5 * k - .02), (15 * k + .1, y + .7 * k, z + 1.5 * k + .02), 'wood_dark')
            for s in (-1, 1):
                m.slab(f'r{s}{i}', (s * 12.4, y + 1.6, z + 3), (s * 12.4, y + 1.6, z - 3), 1.4 * k + .03, 1.8 * k + .03, (0, 1, 0), 'steel')
    return states('rails that were never there', 9, build)


@miracles
def anchor():
    """A ship's anchor on its chain, 4 blocks high, rusty, weed on it. In true size, its lowest point at y 0, the chain goes up out of sight. It falls and pins."""
    m = Thing('a ship\'s anchor')
    m.limb('s', [(0, 6, 0), (0, 50, 0)], 3.2, 2.4, 'rust', 8, n=3)
    m.limb('t', [(0, 45, -15), (0, 45, 15)], 1.8, 1.8, 'iron', 7, n=2)
    for s in (-1, 1):
        ball(m, f'b{s}', (0, 45, s * 15), 2.6, 'iron', 7, 5)
        pts = [(0, 5, 0), (s * 9, 6.5, 0), (s * 17, 13, 0), (s * 21, 23, 0)]
        m.limb(f'a{s}', pts, 3.4, 2.0, 'rust', 8, n=6)
        m.ray(f'f{s}', (s * 18, 17, 0), (s * 22.5, 31, 0), 12, 'iron', 2.2, (s * .9, -.3, 0), parts=3)
        for i in range(3):
            m.slab(f'w{s}{i}', (s * (6 + 4 * i), 8 + i * 1.5, 2.6), (s * (6.6 + 4 * i), 1.5 + i, 3.2), 1.1, .3, (0, 0, 1), 'leaf')
    m.ray('p', (0, 9, 0), (0, -.5, 0), 9, 'rust', 3.0, parts=2)
    m.loop('r', (0, 53, 0), 4.2, 1.5, 'iron', normal=(1, 0, 0), deep=1.5, segs=12)
    m.chain('c', [(0, 56, 0), (2, 74, 1), (-1, 92, 0), (0, 112, 0)], 2.4, 1.0, 'iron')
    return m


@miracles
def anchor_lands():
    """Where it hits: the ground jumps up in clods and flat stones, a ring of dust, 5 blocks wide. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        z = 1.05 - ease(.7, 1, t)
        for i in range(18):
            a = i / 18
            d = polar(a, 1)
            r = 8 + 14 * ease(0, 1, t) * (1 + .3 * (i % 3))
            y = 1 + 22 * math.sin(math.pi * min(1, .05 + t * .95)) * (.4 + .6 * ((i * .618) % 1))
            u = unit(V((d[0] * math.cos(t * 1.5 + i), math.sin(t * 1.5 + i), d[2])))
            m.slab(f's{i}', d * r + V((0, y, 0)) + u * 3 * z, d * r + V((0, y, 0)) - u * 3 * z, 5 * z, 2.2 * z, np.cross(u, (d[2], .1, -d[0])), ('stone', 'earth', 'grass')[i % 3])
        for i in range(14):
            ball(m, f'd{i}', tuple(polar(i / 14 + .03, 10 + 28 * ease(0, 1, t), 2.5 + 2 * t)), (3 + 4 * t) * z + .1, 'smoke_pale', 6, 4, .1, i)
        for i in range(8):
            d = polar(i / 8 + .06, 1)
            m.crack(f'c{i}', [d * 3 + V((0, .3, 0)), d * (12 + 5 * t) + V((1.4, .3, 1)), d * (20 + 12 * t) + V((0, .3, 0))], 2.6, 'black_edge', .3)
    return frames('the ground jumps', 10, build)


@miracles
def wave():
    """The sea remembers this place: a wave 9 blocks wide and 4 high that rolls to the front, its crest white. In true size. Frames roll."""
    def build(m, f):
        t = f / 8
        n = 12
        prof = [(26, .5), (18, 9), (9, 25), (0, 46), (-8, 58), (-17, 60), (-22, 53), (-19, 45)]
        grid = []
        for z, y in prof:
            grid.append([V((lerp(-72, 72, i / n), y * (1 - .42 * abs(2 * i / n - 1) ** 2.4) + 1.5 * math.sin(i * 1.7 + t * TAU), z + 5 * abs(2 * i / n - 1) ** 2 + 1.2 * math.sin(i * 2.3 - t * TAU))) for i in range(n + 1)])
        m.skin('w', grid, '@wave_face', closed=False, back='@wave_face', lap=1.04, lap_h=1.03)
        front = [[V((lerp(-72, 72, i / n), y * (1 - .42 * abs(2 * i / n - 1) ** 2.4) + 1.2 * math.sin(i * 1.7 + t * TAU), z + 5 * abs(2 * i / n - 1) ** 2)) for i in range(n + 1)] for z, y in ((-17, 45), (-9, 32), (-9, 14), (-20, .5))]
        m.skin('v', front, '@wave_face', closed=False, back='@wave_face', lap=1.04, lap_h=1.03)
        for i in range(26):
            u = i / 25
            k = 1 - .42 * abs(2 * u - 1) ** 2.4
            q = (t + i * .37) % 1
            ball(m, f'f{i}', (lerp(-70, 70, u), 58 * k - 9 * q + 2 * math.sin(i), -20 - 5 * q + 5 * abs(2 * u - 1) ** 2), 3.6 + 1.4 * math.sin(i * 2.1), 'foam', 6, 4, .1, i)
            ball(m, f'g{i}', (lerp(-72, 72, u), 1.6, -20 - 4 * math.sin((t + i * .23) * TAU)), 3 + math.sin(i), 'foam', 6, 3, .1, i)
        for i in range(12):
            q = (t + i / 12) % 1
            m.stud(f'd{i}', (lerp(-60, 60, (i * .618) % 1), 58 + 9 * math.sin(math.pi * q), -14 - 18 * q), 1.1 * math.sin(math.pi * q) + .05, 'water_thin')
    return frames('the sea remembers', 8, build)


@miracles
def whale():
    """A whale falls out of a clear sky: 8 blocks long, belly down, blue-gray with pale grooves, fins spread, its tail bent up. In true size, its belly at y 0, front ahead. Frames: it paddles in the air."""
    def build(m, f):
        t = f / 8
        s = math.sin(t * TAU)
        spine = [(-60, 15, 3), (-54, 16, 10), (-40, 17, 17), (-18, 18, 20), (8, 18, 18), (30, 20 + .6 * s, 12), (48, 24 + 1.6 * s, 6.5), (60, 28 + 3 * s, 3.4)]
        segs = 14
        rows = []
        for z, y, r in spine:
            rows.append([V((-math.sin(a) * r, y + math.cos(a) * r * .86, z)) for a in (i / segs * TAU for i in range(segs))])
        m.skin('b', rows, 'whale', lap=1.04, lap_h=1.03)
        for i in range(7):                                             # the grooves of its belly
            x = (i - 3) * 4.2
            for q, (z0, z1) in enumerate(((-52, -34), (-34, -12), (-12, 6))):
                def under(z):
                    r = np.interp(z, [p[0] for p in spine], [p[2] for p in spine]) * 1.02
                    yy = np.interp(z, [p[0] for p in spine], [p[1] for p in spine])
                    return V((x * r / 20, yy - r * .87 * math.sqrt(max(.05, 1 - (x / 20) ** 2)), z))
                m.slab(f'g{i}{q}', under(z0), under(z1), 2.5, .8, (x * .04, -1, 0), 'whale_pale', ext=.2)
        for e in (-1, 1):
            for q in range(4):                                         # scars along its side
                y = 24 - 2.2 * q
                m.slab(f's{e}{q}', (e * (18.6 + .5 * q), y, -20 + 7 * q), (e * (18.9 + .4 * q), y - 1.4, -8 + 6 * q), .7, .8, (e, .2, 0), 'whale_pale')
            m.stud(f'y{e}', (e * 15.2, 16, -44), 2.0, 'void')
            m.arch(f'z{e}', [V((e * (15.8 + .3 * math.sin(a * 3)), 17.6 + 1.4 * math.sin(a), -44 + 2.6 * math.cos(a))) for a in np.linspace(.2, 2.9, 5)], .9, .6, 'whale_pale')
            for q in range(5):
                u, v = q / 5, (q + 1) / 5
                lift = 9 * s * .7
                p = lambda k: V((e * (16 + 26 * k), 11 - 5 * k + lift * k * k, -20 + 15 * k * k))
                m.slab(f'f{e}{q}', p(u), p(v), 13 * (1 - .75 * u), 2.4 - 1.6 * u, (0, 1, .2), 'whale', ext=.3)
            m.ray(f't{e}', (e * .5, 28 + 3 * s, 58), (e * 24, 34 + 5 * s, 71), 13, 'whale', 2.2, (0, 1, -.3), parts=4)
        m.ray('d', (0, 35, 22), (0, 43, 33), 9, 'whale', 2.2, (1, 0, 0), parts=2)

        for i in range(8):
            q = (t + i / 8) % 1
            m.stud(f'w{i}', (12 * math.sin(i * 2.2), 30 + 22 * q, -30 + 60 * ((i * .37) % 1)), 1.2 * math.sin(math.pi * q) + .04, 'water_thin')
    return frames('a whale', 8, build)


@miracles
@looks('gu')
def lightning():
    """Lightning from a sky without a cloud: a white bolt 10 blocks high with branches, its foot at y 0. States: four other ways it can strike."""
    def build(m, f):
        rnd = np.random.RandomState(30 + f)
        y, x, z = 160.0, (rnd.rand() - .5) * 30, (rnd.rand() - .5) * 30
        pts = [V((x, y, z))]
        for i in range(11):
            q = (i + 1) / 12
            pts.append(V((x * (1 - q) + (rnd.rand() - .5) * 15 * (1 - q * .7), 160 * (1 - q), z * (1 - q) + (rnd.rand() - .5) * 15 * (1 - q * .7))))
        pts.append(V((0, 0, 0)))
        for i in range(12):
            w = 2.6 - .8 * abs(i - 6) / 6
            m.slab(f'b{i}', pts[i], pts[i + 1], w, w, (.3, 0, -1), 'bolt', ext=.12)
            m.slab(f'h{i}', pts[i], pts[i + 1], w * 3, w * 3, (.3, 0, -1), 'bolt_thin', ext=.1)
        for j in range(6):
            k = 2 + int(rnd.rand() * 7)
            p = pts[k]
            d = unit(V((rnd.rand() - .5, -.7, rnd.rand() - .5)))
            for q in range(3):
                e = p + d * (9 + 5 * rnd.rand()) + V((rnd.rand() - .5, 0, rnd.rand() - .5)) * 9
                m.slab(f'c{j}{q}', p, e, 1.3 - .35 * q, 1.3 - .35 * q, (.3, 0, -1), 'bolt', ext=.1)
                p = e
    return states('a bolt out of a clear sky', 4, build)


@miracles
@looks('gu')
def lightning_jumps():
    """And jumps to the next: 1 block long to the front, jagged. Frames flicker."""
    def build(m, f):
        rnd = np.random.RandomState(50 + f)
        pts = [V(((rnd.rand() - .5) * 5 * math.sin(math.pi * q), (rnd.rand() - .5) * 5 * math.sin(math.pi * q), -16 * q)) for q in np.linspace(0, 1, 7)]
        for i in range(6):
            m.slab(f'b{i}', pts[i], pts[i + 1], .8, .8, (0, 1, .1), 'bolt', ext=.12)
            m.slab(f'h{i}', pts[i], pts[i + 1], 2.4, 2.4, (0, 1, .1), 'bolt_thin', ext=.1)
    return states('it jumps', 4, build)


@miracles
def church_bell():
    """The bell of a church comes down over somebody: bronze, 3 blocks high and wide, with bands and a crown, its beam broken off. In true size, its rim at y 0, hollow. Frames: struck once, it hums."""
    def build(m, f):
        k = .25 * math.sin(f / 4 * TAU)
        rows = [(3, 47), (9, 45), (12.5, 41), (13.5, 33), (15, 22), (18.5, 11), (24 + k, 3), (25 + k, 0)]
        lathe(m, 'b', rows, 'bronze', 18, back='gold_dark')
        lid(m, 't', (0, 47, 0), 3, 'bronze', segs=10)
        for i, (y, r) in enumerate(((3.4, 24.3 + k), (6.4, 21.9 + k), (39, 13.2), (36.6, 13.5), (18, 16.7))):
            m.ring_of(f'r{i}', (0, y, 0), r, 1.3, .9, 'brass', 20)
        for i in range(8):
            m.star(f's{i}', tuple(polar(i / 8, 14.8, 28)), 2.6, 'brass', 5, w=1.0, normal=tuple(polar(i / 8, 1)), thick=.6)
        for i in range(4):
            a = i / 4
            m.arch(f'c{i}', [polar(a, 1 + 3.4 * math.sin(math.pi * q), 46.5 + 8 * q) for q in np.linspace(0, 1, 5)], 1.8, 1.6, 'bronze')
        m.brick('w', (-13, 54, -3), (13, 60, 3), 'wood_dark')
        for s in (-1, 1):
            m.fang(f'x{s}', (s * 13, 57, 0), (s, .2, 0), 4.5, 4.5, 'wood_pale', 4)
        for i in range(3):
            m.loop(f'h{i}', (0, 8 + 9 * i, 0), 28 - 3 * i + 1.6 * k * (1 if i % 2 else -1) * 3, .6, 'yellow_halo', normal=(0, 1, 0), deep=.4, segs=26)
    return frames('the bell of a church', 4, build)


@miracles
def piano():
    """A grand piano out of a window that is not there: black lacquer, its lid up, ivory keys, a golden frame with strings, 4 blocks long, 2.6 high with the lid. In true size, legs at y 0, keys to the front."""
    m = Thing('a grand piano')
    rim = [(-21, -24), (-21, 4), (-18, 20), (-10, 31), (-1, 34), (6, 31), (9, 22), (13, 13), (21, 6), (21, -24)]
    y0, y1 = 17, 26
    for i in range(len(rim)):
        a, b = rim[i], rim[(i + 1) % len(rim)]
        if i == len(rim) - 1:
            continue
        p, q = V((a[0], y1, a[1])), V((b[0], y1, b[1]))
        d = unit(q - p)
        n = unit(np.cross((0, 1, 0), d)) * -1
        m.panel(f'r{i}', (p + q) / 2 - V((0, (y1 - y0) / 2, 0)), (0, 1, 0), n, np.linalg.norm(q - p) * 1.04, y1 - y0, 'lacquer', 'lacquer', 1.4, 'lacquer')
    for i in range(10):                                                # floor and golden frame, in strips
        z = -22 + i * 5.6
        xs = [np.interp(z + 2.8, [4, 20, 31, 34], [-21, -18, -10, -1]), np.interp(z + 2.8, [-24, 6, 13, 22, 31, 34], [21, 21, 13, 9, 6, -1])]
        if xs[1] - xs[0] < 1:
            continue
        m.brick(f'f{i}', (xs[0], y0, z), (xs[1], y0 + 1.2, z + 5.7), 'lacquer')
        if i > 1:
            m.brick(f'g{i}', (xs[0] + 1, y0 + 4, z), (xs[1] - 1, y0 + 4.8, z + 5.7), 'gold_dark')
    for i in range(9):
        x = -17 + i * 3.6
        z1 = np.interp(x, [-21, -18, -10, -1, 6, 9, 13, 21], [4, 20, 31, 33, 30, 21, 12, 5])
        m.slab(f's{i}', (x, y0 + 5.6, -12), (x, y0 + 5.6, max(-6, z1 - 3)), .3, .2, (0, 1, 0), 'silver')
    m.brick('kb', (-21, y0 + 1, -31), (21, y0 + 4.4, -23), 'lacquer')
    m.panel('k', (0, y0 + 5.0, -27.4), (0, 0, 1), (0, 1, 0), 39, 7, '@piano_keys', None, .6, 'ivory')
    for s in (-1, 1):
        m.brick(f'ka{s}', (min(s * 19.4, s * 21.6), y0 + 1, -31), (max(s * 19.4, s * 21.6), y0 + 8, -23), 'lacquer')
    m.brick('fb', (-19.6, y0 + 4.6, -23.8), (19.6, y0 + 10, -22.4), 'lacquer')
    m.slab('n', (0, y0 + 10, -20), (0, y0 + 19, -16), 20, 1.0, (0, .4, -1), 'lacquer')
    m.panel('nn', (0, y0 + 14.8, -18.8), unit((0, 9, 4)), (0, .4, -1), 13, 8, '@paper_printed')
    lid_ = place((0, 0, 0), z=42, about=(-21, y1, 0))                  # the lid, hinged at its left
    with m.turned(lid_):
        for i in range(9):
            z = -16 + i * 5.5
            x0 = np.interp(z + 2.8, [4, 20, 31, 34], [-21, -18, -10, -1])
            x1 = np.interp(z + 2.8, [-24, 6, 13, 22, 31, 34], [21, 21, 13, 9, 6, -1])
            if x1 - x0 > 1:
                m.brick(f'l{i}', (x0, y1 + .2, z), (x1, y1 + 1.4, z + 5.6), 'lacquer')
    m.slab('st', (13, y1, 0), (4.6, y1 + 23.4, 0), 1.0, 1.0, (0, 0, -1), 'gold_dark')
    for i, (x, z) in enumerate(((-17, -19), (17, -19), (-2, 25))):
        lathe(m, f'p{i}', [(2.6, 17), (3.2, 12), (1.8, 5), (2.4, 2)], 'lacquer', 8, cx=x, cz=z)
        ball(m, f'q{i}', (x, 1.2, z), 1.2, 'brass', 6, 4)
    m.slab('pd', (0, 17, -16), (0, 4, -18), 3, 1, (0, 0, -1), 'lacquer')
    for i in range(3):
        m.slab(f'pp{i}', ((i - 1) * 1.6, 3.6, -18), ((i - 1) * 1.6, 2.6, -21.5), 1.0, .4, (0, 1, 0), 'brass')
    return m


@miracles
def piano_bursts():
    """It hits the ground and flies to pieces: black boards, strings that whip, white and black keys everywhere, notes. 5 blocks wide. Frames 0 to 11."""
    def build(m, f):
        t = f / 11
        z = 1.05 - ease(.75, 1, t)
        rnd = np.random.RandomState(9)
        q = ease(0, 1, t) ** .75
        for i in range(46):
            a, r = rnd.rand(), 10 + 32 * rnd.rand()
            hi = 8 + 28 * rnd.rand()
            d = polar(a, 1)
            p = d * (4 + r * q) + V((0, max(1, 8 + hi * math.sin(math.pi * min(1, q * 1.02)) - 7 * q), 0))
            turn_ = q * 1.5
            u0 = unit(rnd.rand(3) - .5)
            s0 = unit(np.cross(u0, (.2, 1, .1)))
            u = u0 * math.cos(turn_) + s0 * math.sin(turn_)
            n = unit(np.cross(u, np.cross(u0, s0) + V((.01, 0, 0))))
            kind = i % 4
            if kind == 0:
                m.slab(f'b{i}', p + u * 5 * z, p - u * 5 * z, 6 * z, 1.2 * z, np.cross(u0, s0), 'lacquer', edge='wood_dark')
            elif kind in (1, 2):
                m.slab(f'k{i}', p + u * 2.6 * z, p - u * 2.6 * z, 1.4 * z, .8 * z, np.cross(u0, s0), 'ivory' if kind == 1 else 'lacquer')
            else:
                m.slab(f'w{i}', p + u * 2.4 * z, p - u * 2.4 * z, .8 * z, .8 * z, np.cross(u0, s0), 'wood_pale')
        for i in range(8):
            d = polar(i / 8 + .05, 1)
            pts = [d * 2 + V((0, 3, 0)), d * (8 + 10 * t) + V((0, 13 + 9 * t, 0)), d * (15 + 14 * t) + V((3 * math.sin(i), 12 + 12 * math.sin(t * 6 + i), 0))]
            for k in range(2):
                m.slab(f's{i}{k}', pts[k], pts[k + 1], .5 * z, .4 * z, (0, 1, .1), 'silver')
        for i in range(12):
            ball(m, f'd{i}', tuple(polar(i / 12, 8 + 27 * q, 2.5 + 3 * q)), (3 + 4 * t) * z + .1, 'smoke_pale', 6, 4, .1, i)
        m.disc('f', (0, 1, 0), 4 + 14 * q, 'white_thin', (0, 1, 0), 14)
    return frames('a piano on the ground', 12, build)


@miracles
def weapon_bursts():
    """Their own weapon bursts in their hand: a blade breaks into seven pieces, a flash, sparks. At the hand, blade upward, 1.5 blocks. Frames 0 to 8."""
    def build(m, f):
        t = f / 8
        q = ease(.12, 1, t) ** .8
        z = 1.05 - ease(.75, 1, t)
        rnd = np.random.RandomState(2)
        for i in range(7):
            y = 3 + i * 2.7
            d = unit(V((rnd.rand() - .5, rnd.rand() - .2, rnd.rand() - .5)))
            p = V((0, y, 0)) + d * 17 * q - V((0, 9 * q * q, 0))
            a = q * 1.5 * (1 if i % 2 else -1)
            u = V((math.sin(a), math.cos(a), 0))
            (m.ray if i == 6 else m.slab)(f'b{i}', p - u * 1.4 * z, p + u * (1.4 if i < 6 else 2.4) * z, 3.0 * z, *((('steel', .7 * z, (0, 0, -1))) if i == 6 else (.7 * z, (0, 0, -1), 'steel')))
        m.slab('g', (-3.4, 1.4, 0), (3.4, 1.4, 0), 1.2 * z, 1.2 * z, (0, 0, -1), 'iron')
        m.slab('h', (0, 1, 0), (0, -4, 0), 1.0 * z, 1.0 * z, (0, 0, -1), 'leather')
        w = math.exp(-((t - .15) / .16) ** 2) + .02
        rays(m, 'k', (0, 10, 0), 14, 2, 6 + 16 * t, 2.0 * w, 'white_light', seed=8)
        shards(m, 's', 16, (0, 10, 0), 2, 20, ('ember', 'flame_core'), q, (.5, 1.0), 4, .5)
    return frames('their own weapon bursts', 9, build)


@miracles
@looks('gus')
def white_flash():
    """Before every miracle: one white flash with no source. 6 blocks wide. Frames 0 to 5."""
    def build(m, f):
        t = f / 5
        ball(m, 'b', (0, 0, 0), 4 + 44 * ease(0, 1, t), 'white_halo', 14, 8)
        k = 1.04 - t
        m.star('s', (0, 0, 0), 54 * k + 1, 'white_light', 8, w=6 * k + .1, thick=2 * k + .05, short=.45)
        for i in range(2):
            m.ring_of(f'r{i}', (0, 0, 0), 6 + 40 * t, .8, 3 * k, 'white_thin', 26, (0, 1, 0) if i else (1, .2, 0))
    return frames('a flash with no source', 6, build)


@miracles
@looks('g')
def miracle_here():
    """Where it will happen: a thin yellow line in the form of a question on the ground, 3 blocks wide, that nobody can read in time. Frames draw it, 0 to 5; hold frame 5."""
    def build(m, f):
        n = 22
        pts = []
        for i in range(n + 1):
            q = i / n
            if q < .72:
                a = lerp(-1.9, 2.6, q / .72)
                pts.append(V((-math.sin(a) * 12, .4, -math.cos(a) * 12 - 6)))
            else:
                k = (q - .72) / .28
                pts.append(V((-math.sin(2.6) * 12 * (1 - k), .4, lerp(-math.cos(2.6) * 12 - 6, 14, k))))
        show = (f + 1) / 6 * n
        for i in range(n):
            m.slab(f'l{i}', pts[i], pts[i + 1], 1.5 if i < show else .05, .3, (0, 1, 0), 'lie', ext=.05)
        m.disc('d', (0, .4, 21), 1.8 if f == 5 else .1, 'lie', (0, 1, 0), 10)
    return states('what will it be', 6, build)
