"""Shelf 'threads': key 5, Puppetry. The threads of the spirit body, what one does with them, the worms that live in puppets, and what gets up that was alive once."""
import math

import numpy as np

import textures  # noqa: F401
from common import cross, eye, knot, outline_of_lie, rays, rising, scatter, shards, small_eye, smoke, worm, wriggle
from kit import LOOKS, TAU, Thing, V, add, ball, ease, frames, front_to, lathe, lerp, lid, looks, place, polar, pose, shelf, states, through, unit  # noqa: F401

threads = shelf('threads')

# where the threads of a body begin: head, shoulders, elbows, hands, knees, back
ROOTS = [(0, 32, 0), (4.6, 24, 0), (-4.6, 24, 0), (6.4, 17, .4), (-6.4, 17, .4), (6.2, 12, -.8), (-6.2, 12, -.8), (2.2, 7, -2.0), (-2.2, 7, -2.0), (0, 21, 2.6)]


# ------------------------------------------------------------------ everybody hangs on them

@threads
@looks('g')
def threads_over():
    """The threads of the spirit body: ten of them, thinner than hair, rise from head, shoulders, elbows, hands, knees and back and are lost in nothing. Worn, 2 blocks over the head. For the eyes of one player. Frames sway."""
    def build(m, f):
        t = f / 8
        for i, r in enumerate(ROOTS):
            rising(m, f't{i}', r, 62 - r[1] - (i * 7) % 12, .22, 'thread_seen', 5, 1.2, t + i * .17, end='thread_seen')
            m.stud(f'k{i}', r, .45, 'puppetry_light')
    return frames('everybody hangs on threads', 8, build)


@threads
@looks('gu')
def thread():
    """One thread, black, thinner than hair, a pale gleam running along it: 1 block long to the front (stretch it). From a body to a hand, or between any two things. Frames run."""
    def build(m, f):
        t = f / 6
        p = lambda q: V((.25 * math.sin(q * TAU), -.7 * math.sin(math.pi * q), -16 * q))
        for i in range(8):
            m.slab(f't{i}', p(i / 8), p((i + 1) / 8), .2, .2, (0, 1, .1), 'thread', ext=.04)
        q = t
        a, b = p(max(0, q - .08)), p(min(1, q + .08))
        m.slab('g', a, b, .28, .28, (0, 1, .1), 'thread_pale')
    return frames('one thread', 6, build)


@threads
@looks('gu')
def thread_tight():
    """The same, pulled tight: straight, trembling, brighter. 1 block long to the front. Frames tremble."""
    def build(m, f):
        for i in range(8):
            s = (-1) ** f * .16
            p = lambda q: V((s * math.sin(q * math.pi * 5), s * .7 * math.sin(q * math.pi * 3), -16 * q))
            m.slab(f't{i}', p(i / 8), p((i + 1) / 8), .26, .26, (0, 1, .1), 'thread_seen' if (i + f) % 3 else 'thread_pale', ext=.04)
    return frames('a thread pulled tight', 4, build)


@threads
@looks('gu')
def thread_snaps():
    """Pain tears a thread: it breaks in the middle and both ends curl back. 1 block long to the front. Frames 0 to 6."""
    def build(m, f):
        t = f / 6
        z = 1.06 - ease(.6, 1, t)
        for s in (0, 1):
            base = V((0, 0, -16 * s))
            d = V((0, 0, -1 if s == 0 else 1))
            pts = []
            for i in range(9):
                q = i / 8
                a = q * q * 7 * t
                pts.append(base + d * 8 * q * (1 - .75 * t * q) + V((math.sin(a) * 3.4 * t * q * (1 if s else -1), (1 - math.cos(a)) * 2.0 * t * q - 3 * t * t * q, 0)))
            for i in range(8):
                m.slab(f't{s}{i}', pts[i], pts[i + 1], .26 * z, .26 * z, (0, 1, .1), 'thread_seen' if i > 5 else 'thread', ext=.04)
        w = math.exp(-(t / .3) ** 2) + .02
        rays(m, 'k', (0, 0, -8), 8, .4, 1.4 + 3 * t, .5 * w, 'white_light', (0, 0, 1), seed=3)
    return frames('a thread tears', 7, build)


@threads
def threads_taken():
    """How far you are: ten threads over a body are drawn together, one after the other, into one bundle that leans to the front, to your hand. Worn, front to you. Frame n: n of 10 are in your hand."""
    def build(m, f):
        top = V((0, 46, -15))
        for i, r in enumerate(ROOTS):
            r = V(r, float)
            if i < f:
                pts = [r, lerp(r, top, .5) + V((r[0] * .2, 3, 0)), top + V(((i % 3 - 1) * .3, 0, 0))]
                line = through(pts, 5)
                for q in range(5):
                    m.slab(f't{i}{q}', line[q], line[q + 1], .34, .34, (.3, 0, -1), 'thread_seen', ext=.04)
                m.stud(f'k{i}', tuple(r), .7, 'puppetry_light')
            else:
                rising(m, f't{i}', tuple(r), 24, .2, 'thread', 5, 1.0, i * .17)
                m.stud(f'k{i}', tuple(r), .4, 'thread')
        for i in range(3):
            m.slab(f'b{i}', top + V(((i - 1) * .3, 0, 0)), top + V((0, 3, -9)), .34 if f else .1, .34 if f else .1, (.3, 0, -1), 'thread_seen')
    return states('threads in your hand', 11, build)


@threads
def hand_threads():
    """In your hand: threads wound round all five fingers, running off to the front into nothing, taut. At the hand. Frames pull."""
    def build(m, f):
        t = f / 6
        s = math.sin(t * TAU)
        for i in range(5):
            x = (i - 2) * 1.15
            for q in range(2):
                m.ring_of(f'r{i}{q}', (x, 1.5 + (.9 if i in (1, 2, 3) else 0) - q * .7, -.4), .66, .28, .26, 'thread_seen', 7)
            a = V((x, 1.5, -1.0))
            b = V((x * 2.6 + .3 * s, 2.5 + (i % 3) + .5 * math.sin(t * TAU + i), -16))
            line = [lerp(a, b, k / 5) - V((0, .9 * math.sin(math.pi * k / 5) * (.6 + .4 * math.sin(t * TAU + i)), 0)) for k in range(6)]
            for k in range(5):
                w = .28 * (1 - .15 * k)
                m.slab(f't{i}{k}', line[k], line[k + 1], w, w, (0, 1, .1), 'thread_seen', ext=.04)
    return frames('threads round five fingers', 6, build)


@threads
def cross_():
    """The crossed sticks a puppet hangs on, with four threads that run down from them: over a puppet of yours, 1 block over its head. Worn. For your eyes. Frames sway."""
    def build(m, f):
        t = f / 8
        s = math.sin(t * TAU)
        with m.turned(place((0, 0, 0), z=5 * s, x=3 * math.cos(t * TAU), about=(0, 48, 0))):
            cross(m, 'c', (0, 48, 0), .9)
        for i, (d, r) in enumerate((((6.2, 48, 0), (6.2, 12, -.8)), ((-6.2, 48, 0), (-6.2, 12, -.8)), ((0, 48, -5), (0, 32, -1)), ((0, 48, 5), (0, 22, 2.6)))):
            a = V((d[0], 47.6 + (d[0] * math.sin(math.radians(5 * s))), d[2]))
            for k in range(4):
                m.slab(f't{i}{k}', lerp(a, V(r), k / 4), lerp(a, V(r), (k + 1) / 4), .24, .24, (.3, 0, -1), 'thread_seen', ext=.03)
    return frames('a puppet of yours', 8, build)


@threads
def puppet_marks():
    """How one tells a puppet: thin dark lines at its elbows, knees, wrists and at the corners of its mouth, like the joints of a wooden doll. Worn; for the eyes of whoever can see it."""
    m = Thing('the joints of a puppet')
    for s in (-1, 1):
        m.ring_of(f'e{s}', (s * 6, 17.6, .1), 2.75, .5, .35, 'puppetry_dark', 10)
        m.ring_of(f'w{s}', (s * 6, 13.2, .0), 2.75, .4, .35, 'puppetry_dark', 10)
        m.ring_of(f'k{s}', (s * 2, 6.6, 0), 2.8, .5, .35, 'puppetry_dark', 10)
        for y in (17.6, 6.6):
            m.stud(f'p{s}{y}', (s * (8.7 if y > 10 else 4.7), y, 0), .7, 'brass')
        m.slab(f'm{s}', (s * 1.5, 26.2, -4.3), (s * 1.5, 23.9, -4.3), .35, .25, (0, 0, -1), 'puppetry_dark')
    m.ring_of('n', (0, 24.1, 0), 3.4, .5, .4, 'puppetry_dark', 12)
    return m


@threads
def puppet_rises():
    """A body belongs to you now: the crossed sticks come down out of the dark over it, four threads fall from them and pull it up straight. Worn. Frames 0 to 9, it stands at frame 7."""
    def build(m, f):
        t = f / 9
        y = lerp(66, 48, ease(0, .5, t)) + 1.5 * math.sin(math.pi * ease(.55, 1, t))
        k = ease(0, .25, t)
        with m.turned(place((0, 0, 0), z=9 * math.sin(t * 8) * (1 - t), about=(0, y, 0))):
            cross(m, 'c', (0, y, 0), .3 + .6 * k)
        for i, (d, r) in enumerate((((6.2, 0, 0), (6.2, 12, -.8)), ((-6.2, 0, 0), (-6.2, 12, -.8)), ((0, 0, -5), (0, 32, -1)), ((0, 0, 5), (0, 22, 2.6)))):
            low = lerp(y - 1, r[1], ease(.25 + .04 * i, .6 + .04 * i, t))
            for q in range(4):
                a = V((lerp(d[0], r[0], q / 4), lerp(y, low, q / 4), lerp(d[2], r[2], q / 4)))
                b = V((lerp(d[0], r[0], (q + 1) / 4), lerp(y, low, (q + 1) / 4) - .05, lerp(d[2], r[2], (q + 1) / 4)))
                bend = V((1.2 * math.sin(q * 2 + i) * (1 - ease(.5, .75, t)), 0, 0))
                m.slab(f't{i}{q}', a + bend * (q > 0), b + bend * (q < 3), .28, .28, (.3, 0, -1), 'thread_seen', ext=.03)
            w = math.exp(-((t - .68) / .08) ** 2)
            m.star(f's{i}', (r[0], r[1], r[2] - 1), .1 + 3 * w, 'puppetry_light', 4, w=.05 + .5 * w, thick=.2)
    return frames('it hangs on your threads now', 10, build)


@threads
def puppet_falls():
    """A puppet that is too far away, or free: the threads go slack and fall, the sticks tip over and are gone. Worn. Frames 0 to 8."""
    def build(m, f):
        t = f / 8
        z = 1.05 - ease(.75, 1, t)
        y = 48 - 44 * ease(.1, 1, t) ** 2
        with m.turned(place((0, 0, 0), z=100 * t, x=30 * t, about=(0, y, 0))):
            cross(m, 'c', (0, y, 0), .9 * z)
        for i, r in enumerate(((6.2, 12, -.8), (-6.2, 12, -.8), (0, 32, -1), (0, 22, 2.6))):
            for q in range(5):
                u0, u1 = q / 5, (q + 1) / 5
                p = lambda u: V((r[0] * (1 + .5 * t) + 4 * t * math.sin(u * 5 + i * 2), lerp(lerp(r[1], 47, u), .5 + .2 * i, ease(.05, .85, t * (1.1 - .2 * u))), r[2] + 5 * t * math.sin(u * 4 + i) - 1))
                m.slab(f't{i}{q}', p(u0), p(u1), .26 * z, .26 * z, (.3, .2, -1), 'thread_seen', ext=.05)
    return frames('the threads go slack', 9, build)


# ------------------------------------------------------------------ Pull a Thread

@threads
def pull():
    """Pull a Thread: a hand of dark gloves above them jerks a thread, and their own arm comes up and strikes their own face. Worn by the victim. Frames 0 to 8, the blow at frame 4."""
    def build(m, f):
        t = f / 8
        o = math.sin(math.pi * min(1, .1 + t * .84)) ** .5
        y = 44 + 9 * ease(.1, .5, t) - 3 * ease(.7, 1, t)
        m.fist('g', (-7, y, -3), (0, -1, -.1), (0, 0, 1), 6.4 * o, 'suit', .75, .4, 1, None)
        m.ring_of('c', (-7, y + .3, -3), 1.9 * o, 1.6 * o, .5 * o, 'shirt', 9)
        el = V((-7.6, 18.6 + 1.5 * ease(.1, .5, t), -2 - 2 * ease(.1, .5, t)))
        ha = lerp(V((-6.2, 12, -1)), V((-1.6, 27.6, -6.2)), ease(.12, .5, t))
        for i in range(4):
            a, b = lerp(V((-7, y - 4 * o, -3.4)), ha, i / 4), lerp(V((-7, y - 4 * o, -3.4)), ha, (i + 1) / 4)
            m.slab(f't{i}', a, b, .4, .4, (.3, 0, -1), 'thread_seen', ext=.04)
        m.limb('u', [(-5.4, 23, 0), el], 1.5 * o, 1.3 * o, 'puppetry_thin', 7, n=1)
        m.limb('l', [el, ha], 1.3 * o, 1.0 * o, 'puppetry_thin', 7, n=1)
        m.fist('h', ha, unit(V((.9, .5, .35))), (0, 0, 1), 4.6 * o, 'puppetry_light', .95, .6, 1, None)
        w = math.exp(-((f - 4.3) / 1.0) ** 2) + .02
        rays(m, 'r', (0, 28.4, -6.2), 10, 1.5 + 3 * t, 4 + 9 * t, 1.1 * w, 'white_light', seed=6)
    return frames('your own hand strikes you', 9, build)


@threads
def pull_knot():
    """Two of them tied together: their threads meet in a knot over the middle, and it is pulled tight. Between the two, front from one to the other, 1 block long (stretch it). Frames 0 to 7, tight at frame 4."""
    def build(m, f):
        t = f / 7
        q = ease(0, .55, t)
        sag = 5 * (1 - q)
        for s in (0, 1):
            for i in range(3):
                x = (i - 1) * 1.8 * (1 - .7 * q)
                p = lambda u: V((x * (1 - u), -sag * math.sin(math.pi * u * .5) + u * sag * .3, -16 * s + (-8 if s == 0 else 8) * u))
                for k in range(4):
                    m.slab(f't{s}{i}{k}', p(k / 4), p((k + 1) / 4), .34, .34, (0, 1, .1), 'thread_seen', ext=.04)
        knot(m, 'k', (0, -sag * .7, -8), 2.6 - .9 * q, 'thread_seen', 'thread', .7, q, normal=(0, 1, 0))
        w = math.exp(-((f - 4.2) / 1.0) ** 2) + .02
        rays(m, 'r', (0, -sag * .7, -8), 9, 2, 3 + 5 * t, .8 * w, 'puppetry_light', (0, 1, 0), seed=2)
    return frames('two are tied together', 8, build)


@threads
def pull_throw():
    """Thrown like a doll on a string: ten threads run up from a body to one point, whip over in an arc and let go. Worn, the throw goes to the front. Frames 0 to 8."""
    def build(m, f):
        t = f / 8
        a = lerp(-.9, 1.25, ease(.1, .8, t))
        top = V((0, 26 + 40 * math.cos(a), -36 * math.sin(a)))
        z = 1.04 - ease(.8, 1, t)
        for i, r in enumerate(ROOTS[:8]):
            r = V(r, float)
            bow = 7 * math.sin(math.pi * min(1, .04 + t * .96))
            line = through([r, lerp(r, top, .5) + V((0, bow, bow * .7)), top], 4)
            for k in range(4):
                m.slab(f't{i}{k}', line[k], line[k + 1], .4 * z, .4 * z, (.3, .2, -1), 'thread_seen', ext=.04)
        for i in range(7):                                             # the arc it flies along
            b0, b1 = lerp(-.9, a, i / 7), lerp(-.9, a, (i + 1) / 7) + .01
            m.slab(f'a{i}', (0, 26 + 40 * math.cos(b0), -36 * math.sin(b0)), (0, 26 + 40 * math.cos(b1), -36 * math.sin(b1)), (.3 + 1.6 * i / 7) * z, .3 * z, (1, 0, 0), 'puppetry_thin', ext=.05)
        m.stud('p', tuple(top), 1.0 * z, 'puppetry_light')
    return frames('thrown like a doll', 9, build)


@threads
def pull_cut():
    """From Sequence 0 on you cut the threads instead: a pair of old black scissors closes over a head, everything that hung falls. Worn, 1 block over the head. Frames 0 to 8, it cuts at frame 4."""
    def build(m, f):
        t = f / 8
        o = lerp(34, 1, ease(.15, .5, t)) + 12 * ease(.7, 1, t)
        z = math.sin(math.pi * min(1, .1 + t * .86)) ** .5
        c = V((0, 42, -1))
        for s in (-1, 1):
            with m.turned(place((0, 0, 0), z=90 + s * o, about=tuple(c)) @ place((0, 0, 0))):
                m.ray(f'b{s}', c + V((0, -1.5, .4 * s)) , c + V((0, 15, .4 * s)) * 1.0, 3.4 * z, 'iron_edge', .8 * z, (0, 0, -1), parts=3)
                m.slab(f'h{s}', c + V((0, -1, .4 * s)), c + V((s * 2.4, -9, .4 * s)), 1.5 * z, 1.0 * z, (0, 0, -1), 'iron')
                m.loop(f'r{s}', tuple(c + V((s * 3.4, -12, .4 * s))), 3.2 * z, .9 * z, 'iron', deep=.9 * z, segs=12)
        m.stud('n', tuple(c + V((0, 0, -.9))), 1.1 * z, 'brass')
        q = ease(.5, 1, t)
        for i, r in enumerate(ROOTS):
            r = V(r, float)
            x = r[0] * .6
            zz = 1.05 - ease(.85, 1, t) * .8
            for k in range(3):
                a, b = lerp(r, V((x, 42, 0)), k / 3), lerp(r, V((x, 42, 0)), (k + 1) / 3)
                fall = V((2.5 * q * math.sin(i * 2 + k), -q * q * (a[1] - 2) * .9 * (k > 0), 0))
                fall2 = V((2.5 * q * math.sin(i * 2 + k + 1), -q * q * (b[1] - 2) * .9, 0))
                m.slab(f't{i}{k}', a + fall, b + fall2, .26 * zz, .26 * zz, (.3, .1, -1), 'thread_seen', ext=.04)
            m.slab(f'u{i}', (x, 43 + 6 * q, 0), (x * 1.1, 56 + 8 * q, 0), .24 * (1.05 - q), .24 * (1.05 - q), (.3, 0, -1), 'thread')
        w = math.exp(-((f - 4) / .9) ** 2) + .02
        rays(m, 'k', (0, 42, -2), 11, 2, 5 + 10 * t, .9 * w, 'white_light', seed=4)
    return frames('scissors', 9, build)


# ------------------------------------------------------------------ Give an Order, Through Its Eyes

@threads
@looks('gu')
def order():
    """Give an Order: a jerk runs down the threads from the sticks into the head of a puppet, and is understood. Worn, over the head. Frames 0 to 6."""
    def build(m, f):
        t = f / 6
        for i in range(3):
            q = max(0, min(1, t * 1.4 - i * .16))
            k = math.sin(math.pi * min(1, .04 + q * .96)) + .03
            m.loop(f'r{i}', (0, 48 - 15 * q, 0), 1.6 + 2.0 * q, .5 * k, 'puppetry_light', normal=(0, 1, 0), deep=.5 * k, segs=14)
        m.slab('t', (0, 48, 0), (0, 32, 0), .3, .3, (.3, 0, -1), 'thread_pale')
        w = ease(.6, .8, t) * (1.05 - ease(.85, 1, t)) + .02
        rays(m, 'k', (0, 34, 0), 8, 3, 7, .7 * w, 'puppetry_light', (0, 1, 0), seed=1)
    return frames('an order runs down the threads', 7, build)


@threads
@looks('gu')
def order_place():
    """Guard: a circle of thread on the ground with eight pegs, 1 block from the middle to it (widen it to 8). Frames run round."""
    def build(m, f):
        t = f / 4
        for i in range(24):
            m.slab(f'l{i}', polar(i / 24, 16, .8), polar((i + 1) / 24, 16, .8), .3, .3, (0, 1, 0), 'thread_seen', ext=.05)
            if i % 3 == 0:
                m.slab(f'p{i}', polar(i / 24, 16, 1.9), polar(i / 24, 16, 0), .5, .5, polar(i / 24, 1), 'wood_dark')
        for i in range(4):
            a = (i + t) / 4
            m.slab(f'g{i}', polar(a - .012, 16, .85), polar(a + .012, 16, .85), .55, .5, (0, 1, 0), 'puppetry_light')
    return frames('this place is guarded', 4, build)


@threads
@looks('gu')
def eyes_through():
    """Through Its Eyes: your own body stands there with closed eyes. Two pale closed lids over its eyes and one thread that goes from the brow into nothing. Worn over the face. Frames breathe."""
    def build(m, f):
        t = f / 8
        for s in (-1, 1):
            m.arch(f'l{s}', [V((s * 2 + math.cos(a) * 1.5, 28 - math.sin(a) * .9, -4.5)) for a in np.linspace(0, math.pi, 6)], .4, .3, 'puppetry_light')
            for i in range(3):
                a = math.pi * (.25 + .25 * i)
                m.slab(f'h{s}{i}', (s * 2 + math.cos(a) * 1.5, 28 - math.sin(a) * .9, -4.5), (s * 2 + math.cos(a) * 2.2, 27.3 - math.sin(a) * 1.2, -4.6), .28, .25, (0, 0, -1), 'puppetry_light')
        p = lambda q: V((1.2 * math.sin(q * 5 + t * TAU) * q, 31 + 9 * q, -4.4 - 11 * q))
        for i in range(6):
            w = .34 * (1.1 - i / 6)
            m.slab(f't{i}', p(i / 6), p((i + 1) / 6), w, w, (0, 1, .1), 'thread_pale', ext=.04)
        m.stud('b', (0, 31, -4.4), .5 + .1 * math.sin(t * TAU), 'puppetry_light')
    return frames('with closed eyes', 8, build)


@threads
@looks('gu')
def eyes_opens():
    """And opens the puppet's: two eyes of gray light open over its own, a thread at the brow. Worn over the face. Frames 0 to 6; hold frame 6."""
    def build(m, f):
        t = f / 6
        for s in (-1, 1):
            small_eye(m, f'e{s}', (s * 2.1, 28.2, -4.8), 3.0, ease(.1, .8, t) * 1.0, 0)
        for i in range(5):
            y = 31 + i * 2.6
            m.slab(f't{i}', (0, y, -4.4), (0, y + 2.7, -4.4), .3, .3, (.2, 0, -1), 'thread_pale')
        w = math.sin(math.pi * min(1, .04 + t * .92))
        rays(m, 'r', (0, 28.2, -5), 10, 5, 6 + 3 * w, .5 * w + .02, 'puppetry_light', seed=5)
    return frames('you look out of its eyes', 7, build)


# ------------------------------------------------------------------ Worms of Spirit

@threads
@looks('s')
def worm_():
    """A Worm of Spirit in true size, half a block long: small, see-through, dark patterns of tentacles round it, feelers at its mouth. Lies along the front. Frames wriggle."""
    def build(m, f):
        worm(m, 'w', wriggle((0, 1.1, 0), (0, 0, -1), 8, 1.3, f / 8, 8), 1.0, feelers=5)
    return frames('a Worm of Spirit', 8, build)


@threads
@looks('s')
def worm_held():
    """One stands up on a palm and looks about. Frames look."""
    def build(m, f):
        t = f / 8
        s, c = math.sin(t * TAU), math.cos(t * TAU)
        pts = [(.8 * s, 6.6 + .3 * c, -1.2 + .8 * c), (.6 * s, 5.2, -.6), (.2 * s, 3.4, .5), (-.4, 1.7, .8), (-1.4, .9, 0), (-1.6, .8, -1.6), (0, .7, -2.4), (1.6, .6, -1.8)]
        worm(m, 'w', pts, .95, feelers=5)
    return frames('it looks about', 8, build)


@threads
@looks('s')
def worm_in():
    """You put a worm into a puppet: it leaps from the front in an arc, lands on the neck and goes under the skin. Worn by the puppet, its front to you. Frames 0 to 9, it is in at frame 7."""
    def build(m, f):
        t = f / 9.7
        q = ease(0, .75, t)
        path = lambda u: V((2.5 * math.sin(u * 3), 14 + 10.5 * u + 13 * math.sin(math.pi * u) * .8, lerp(-26, -3.4, u)))
        pts = [path(max(0, min(1, q - i * .045 * (1 - .15 * q)))) + V((.7 * math.sin(i * 1.6 + f * 1.3), 0, .04 * i)) - V((0, .55 * i * ease(.7, 1, q), 0)) for i in range(8)]
        k = 1.05 - .25 * ease(.75, 1, t)
        worm(m, 'w', pts, .95 * k, feelers=4)
        w = math.sin(math.pi * ease(.65, 1, t)) + .03
        for i in range(3):
            m.loop(f'r{i}', (0, 24.4, -3.6), 1 + 2.0 * i * ease(.65, 1, t) + .3, .35 * w, 'puppetry_light', deep=.3, segs=12)
    return frames('a worm goes in', 10, build)


@threads
@looks('g')
def worm_shines():
    """A puppet that carries a worm: one sees it move under the skin of neck and breast, a gray gleam in the form of a worm. Worn; for whoever may see it. Frames creep."""
    def build(m, f):
        t = f / 8
        pts = [V((2.4 * math.sin(i * .9 + t * TAU), 24.6 - i * 1.5, -2.5 - .35 * math.cos(i * .9 + t * TAU))) for i in range(8)]
        for i in range(7):
            w = .95 * (1 - .09 * i)
            m.slab(f's{i}', pts[i], pts[i + 1], w, .5, (0, 0, -1), 'spirit_world_light' if False else 'worm_marks', ext=.1)
            m.slab(f'g{i}', pts[i] - V((0, 0, .06)), pts[i + 1] - V((0, 0, .06)), w * .4, .5, (0, 0, -1), 'puppetry_light', ext=.1)
        m.stud('h', tuple(pts[0]), .75, 'puppetry_light')
    return frames('something moves under its skin', 8, build)


@threads
@looks('s')
def worm_dies():
    """The worm is gone with its puppet: it falls out, curls up, turns gray and to dust. Frames 0 to 8."""
    def build(m, f):
        t = f / 8
        z = 1.05 - .6 * ease(.7, 1, t)
        r = lerp(4.2, 1.5, ease(0, .6, t))
        pts = [V((math.cos(i * .75 * (1 + t)) * r * (1 - i * .07), 1 + 9 * (1 - ease(0, .3, t)), math.sin(i * .75 * (1 + t)) * r * (1 - i * .07))) for i in range(8)]
        worm(m, 'w', pts, 1.0 * z, look='worm' if t < .5 else 'smoke_pale', marks='worm_dark' if t < .6 else 'fog_dark')
        for i in range(8):
            q = ease(.5, 1, t)
            m.stud(f'd{i}', tuple(polar(i / 8, 2 + 3 * q, 1 + 6 * q * (1 + .3 * (i % 3)))), .6 * math.sin(math.pi * min(1, q + .03)) + .03, 'fog_pale')
    return states('a worm is gone', 9, build)


# ------------------------------------------------------------------ Change Places

@threads
def swap():
    """Change Places: a person falls apart into black threads that run up, and out of the same threads the other one is there. Worn, at both ends. Frames 0 to 8, the change at frame 4."""
    def build(m, f):
        t = f / 8
        o = math.sin(math.pi * min(1, .05 + t * .92))
        for i in range(22):
            a = i * .381
            r = 5.6 + 1.6 * math.sin(i * 1.7)
            y0 = (i * 9) % 25
            up = 16 * t
            tw = .25 * t
            p0, p1 = polar(a + tw, r * (1.2 - .5 * o), y0 + up * .5), polar(a + tw + .06, r * (1.2 - .5 * o), y0 + 8 + 10 * o + up)
            w = 1.5 * o + .05
            m.slab(f'l{i}', p0, lerp(p0, p1, .5) + polar(a, 1.5 * o), w, w * .4, polar(a, 1), 'black' if i % 3 else 'puppetry_dark', ext=.05)
            m.slab(f'u{i}', lerp(p0, p1, .5) + polar(a, 1.5 * o), p1, w * .7, w * .4, polar(a, 1), 'thread', ext=.05)
        for i in range(2):
            m.ring_of(f'r{i}', (0, 1 + 33 * (t if i else 1 - t), 0), 7.4, .3, .6 * o + .03, 'puppetry_light', 16)
    return frames('two change places', 9, build)


@threads
@looks('gu')
def swap_line():
    """A line between the two for the blink of an eye: a thread that is pulled through, 1 block long to the front. Frames 0 to 5."""
    def build(m, f):
        t = f / 5
        z = 1.06 - t
        for i in range(8):
            q = i / 8
            on = 1.4 - abs(q - t) * 1.6
            m.slab(f't{i}', (0, 0, -16 * q), (0, 0, -16 * (q + .125)), max(.08, .6 * on) * z, max(.08, .6 * on) * z, (0, 1, .1), 'puppetry_light', ext=.03)
    return frames('pulled through', 6, build)


# ------------------------------------------------------------------ Old Threads, Threads of a Concept

@threads
def old_threads():
    """Old Threads: what was alive once gets its threads back. Black threads come up out of the ground, feel about, and stand straight. 1 block wide, 2 high. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        for i in range(11):
            a, r = i * .618, 7.5 * math.sqrt((i + .5) / 11)
            q = max(.05, min(1, t * 1.5 - (i % 5) * .09))
            rising(m, f't{i}', tuple(polar(a, r, 0)), 30 * q * (.75 + .25 * ((i * .37) % 1)), .3, 'thread_seen', 5, 3.4 * (1 - .8 * ease(.5, 1, t)), t * 1.2 + i * .2)
            ball(m, f'e{i}', tuple(polar(a, r, .3)), .9 * math.sin(math.pi * min(1, q)) + .3, 'earth', 5, 3, .2, i)
    return frames('old threads come up', 10, build)


@threads
def bones_rise():
    """Bones on the ground get up: they are drawn together by threads and a skeleton stands there. In true size. Frames 0 to 9; then a Skeleton is put in its place."""
    def build(m, f):
        t = f / 9
        rnd = np.random.RandomState(5)
        parts = [((-2, 12, 0), (-2, 6.4, 0), .8), ((-2, 6, 0), (-2, .6, 0), .7), ((2, 12, 0), (2, 6.4, 0), .8), ((2, 6, 0), (2, .6, 0), .7), ((0, 12, 0), (0, 23.5, 0), .9), ((-5.2, 22.6, 0), (-5.8, 17.4, 0), .7), ((-5.8, 17, 0), (-6, 12, -.6), .6),
                 ((5.2, 22.6, 0), (5.8, 17.4, 0), .7), ((5.8, 17, 0), (6, 12, -.6), .6), ((-5.2, 22.8, 0), (5.2, 22.8, 0), .7), ((-2.8, 12, 0), (2.8, 12, 0), 1.1)] + [((-3.4, y, -.4), (3.4, y, -.4), .55) for y in (14.6, 16.6, 18.6, 20.6)]
        for i, (a, b, r) in enumerate(parts):
            a, b = V(a, float), V(b, float)
            c, h = (a + b) / 2, (b - a) / 2
            q = ease(0, 1, max(0, min(1, t * 1.55 - c[1] / 50)))
            ang = rnd.rand() * TAU
            ly = V((math.cos(ang), 0, math.sin(ang))) * np.linalg.norm(h)
            c0 = V(((rnd.rand() - .5) * 17, .7, (rnd.rand() - .5) * 13))
            hh = unit(lerp(ly, h, q)) * np.linalg.norm(h)
            cc = lerp(c0, c, q) + V((0, 5 * math.sin(math.pi * q), 0))
            m.slab(f'b{i}', cc - hh, cc + hh, r * 1.5, r * 1.3, (.13, .3, -1), 'bone' if i % 3 else 'bone_dark')
            m.slab(f't{i}', cc, cc + V((0, 14, 0)), .2 * (math.sin(math.pi * min(1, .1 + q * .9)) + .1), .2, (.3, 0, -1), 'thread_seen')
        q = ease(.55, 1, t)
        hc = lerp(V((7, 3.4, -5)), V((0, 28, -.4)), q)
        with m.turned(place(tuple(hc), x=70 * (1 - q), y=40 * (1 - q))):
            ball(m, 'h', (0, .4, 0), 3.7, 'bone', 8, 6)
            for s in (-1, 1):
                m.stud(f'e{s}', (s * 1.5, .3, -3.3), .95, 'void')
                m.stud(f'g{s}', (s * 1.5, .3, -3.9), .1 + .35 * ease(.85, 1, t), 'puppetry_light')
            m.brick('j', (-1.9, -4.2, -3.2), (1.9, -2.4, .6), 'bone_dark')
    return frames('bones get up', 10, build)


@threads
def wood_grabs():
    """A tree, a fence, a wooden door takes hold of whoever stands beside it: branches bend round them like fingers. Worn by the victim, the wood is behind them. Frames 0 to 7, shut at frame 5; hold frame 7."""
    def build(m, f):
        t = ease(0, 1, f / 7)
        for i, (y, s, k) in enumerate(((10, -1, 1), (15, 1, 1.05), (20, -1, .95), (25, 1, .85))):
            pts = []
            for q in range(7):
                a = lerp(math.pi, math.pi - s * 4.9 * t - s * .3, q / 6)
                r = lerp(9 + 3 * q * (1 - t), 7.0, t)
                pts.append(V((-math.sin(a) * r, y + 1.4 * math.sin(q * 1.3 + i), -math.cos(a) * r)))
            pts.insert(0, V((s * -2, y - 3, 15)))
            line = through(pts, 10)
            for q in range(10):
                w = (2.0 - .13 * q) * k * (.5 + .5 * t)
                m.slab(f'b{i}{q}', line[q], line[q + 1], w, w, (0, 1, .1), 'bark' if q % 3 else 'wood_dark', ext=.2)
            for q in (4, 7):
                d = unit(line[q] * V((1, 0, 1)))
                m.ray(f't{i}{q}', line[q], line[q] + d * 2.6 + V((0, 2.2, 0)), 1.0, 'bark', .7, (0, 1, .1), parts=2)
    return frames('the wood takes hold', 8, build)


@threads
def field_closes():
    """A field of wheat or a meadow lets nobody through but your friends: ears and blades stand up like a wall, threads between them. 1 block wide, 1.4 high; put many side by side. Frames sway."""
    def build(m, f):
        t = f / 6
        for i in range(17):
            x, z = (i % 6 - 2.5) * 2.8 + (i % 2), (i // 6 - 1) * 4.6
            h = 17 + 5 * math.sin(i * 2.3)
            s = 1.0 * math.sin((t + i * .13) * TAU)
            a, b, c = V((x, 0, z)), V((x + .4 * s, h * .55, z)), V((x + 1.3 * s, h, z - .8))
            m.slab(f'a{i}', a, b, .8, .5, (.2, 0, -1), 'grass')
            m.slab(f'b{i}', b, c, .7, .5, (.2, .1, -1), 'wheat')
            m.ray(f'e{i}', c, c + V((.6 * s, 4.6, -.6)), 1.6, 'wheat', 1.0, parts=2)
        for i in range(3):
            y = 5 + 5 * i
            m.slab(f't{i}', (-8, y, -4), (8, y + 1.5 * math.sin(t * TAU + i), -4.6), .25, .25, (0, 0, -1), 'thread_seen')
    return frames('the field closes', 6, build)


@threads
def bread_thread():
    """Bread, meat, anything one can eat: a black thread hangs out of it. Whoever eats it swallows the hook. For an item on the ground or in the hand. Frames sway."""
    def build(m, f):
        t = f / 6
        p = lambda q: V((1.4 * math.sin(q * 4 + t * TAU) * q, 1 + 15 * q, .8 * math.cos(q * 3 + t * TAU) * q))
        for i in range(6):
            m.slab(f't{i}', p(i / 6), p((i + 1) / 6), .3 * (1.1 - i / 6) + .05, .3 * (1.1 - i / 6) + .05, (.3, 0, -1), 'thread_seen', ext=.04)
        m.arch('h', [V((math.sin(a) * 1.5, .2 - 1.5 * math.cos(a), 0)) for a in np.linspace(-.6, 3.6, 7)], .5, .4, 'iron_edge')
        m.fang('b', (-1.0, .9, 0), (-.7, 1, 0), 1.5, .5, 'iron_edge')
    return frames('a hook in the bread', 6, build)


@threads
@looks('gu')
def concept_threads():
    """Threads of a Concept: even a storm has threads now. A crown of 24 pale threads rises from anything made of power, a storm, a field of ice, a star, 1 block from the middle to them (scale it). Frames sway."""
    def build(m, f):
        t = f / 8
        for i in range(24):
            a = i / 24
            h = 26 + 12 * math.sin(i * 2.1)
            rising(m, f't{i}', tuple(polar(a, 16 * (.55 + .45 * ((i * .618) % 1)), 0)), h, .34, 'thread_pale', 4, 2.0, t + i * .13, end='puppetry_light')
        for i in range(24):
            m.slab(f'g{i}', polar(i / 24, 16, .3), polar((i + 1) / 24, 16, .3), .4, .3, (0, 1, 0), 'puppetry_light', ext=.05)
    return frames('even a storm has threads', 8, build)


@threads
@looks('gu')
def concept_taken():
    """It is yours and turns on its maker: all those threads are drawn together to one point above and pulled over to the front. The same size. Frames 0 to 9, it turns at frame 6."""
    def build(m, f):
        t = f / 9
        q = ease(0, .55, t)
        a = 1.1 * ease(.6, 1, t)
        top = V((0, 40 * math.cos(a), -40 * math.sin(a)))
        z = 1.04 - ease(.9, 1, t) * .5
        for i in range(24):
            r = polar(i / 24, 16 * (.55 + .45 * ((i * .618) % 1)), .2)
            free = r + V((2 * math.sin(i * 2), 30 + 8 * math.sin(i * 2.1), 0))
            e = lerp(free, top, q)
            mid = lerp(r, e, .5) + V((0, 4 * (1 - q), 0))
            for k, (u, v) in enumerate(((r, mid), (mid, e))):
                m.slab(f't{i}{k}', u, v, .38 * z, .38 * z, (.3, 0, -1), 'thread_pale' if k else 'puppetry_light', ext=.04)
        m.stud('p', tuple(top), .3 + 1.6 * q, 'puppetry_light')
        w = math.exp(-((f - 6) / 1.2) ** 2) + .02
        rays(m, 'r', tuple(top), 12, 2.5, 5 + 9 * t, 1.0 * w, 'white_light', (0, 1, .5), seed=2)
    return frames('it is yours now', 10, build)


@threads
@looks('gu')
def word():
    """One word, and a creature that is not yours obeys: a mouth of thread before its ear opens and shuts, rings go into the head from the side. Worn. Frames 0 to 7."""
    def build(m, f):
        t = f / 7
        o = .15 + .85 * abs(math.sin(t * math.pi * 1.5))
        c = V((-10.5, 28.4, 0))
        for s in (-1, 1):
            m.arch(f'l{s}', [c + V((.3 * s * 0, s * o * 1.9 * math.sin(a), 2.8 * math.cos(a))) for a in np.linspace(.02, math.pi - .02, 7)], .7, .6, 'puppetry_light')
        for i in range(3):
            q = (t * 1.2 + i / 3) % 1
            m.loop(f'r{i}', (-9.5 + 5 * q, 28.4, 0), 1.2 + 2.2 * (1 - q), .4 * math.sin(math.pi * q) + .03, 'puppetry_light', normal=(1, 0, 0), deep=.3, segs=12)
    return frames('one word', 8, build)
