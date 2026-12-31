"""Shelf 'paper': key 2, what a Clown folds. Paper Daggers and all they can turn into, the Paper Figurine, confetti."""
import math

import numpy as np

import textures  # noqa: F401
from common import bird, confetti, dagger, drops, fire, paper_person, rays, rising, scatter, shards, sheet, smoke
from kit import LOOKS, TAU, Thing, V, add, ball, ease, frames, front_to, lathe, lerp, lid, looks, place, polar, pose, shelf, states, through, unit  # noqa: F401

paper = shelf('paper')


# ------------------------------------------------------------------ the daggers

@paper
def dagger_():
    """A Paper Dagger, folded, hard as steel, a strip of red round its grip. It lies in the air with its point to the front, 1 block long."""
    m = Thing('a paper dagger')
    dagger(m, 'd', (0, 0, 1), k=1.05)
    return m


@paper
def dagger_flies():
    """One in flight: it turns round its long axis, thin torn edges whirl behind it. Frames turn (an eighth each, then it begins again)."""
    def build(m, f):
        a = f / 8 * TAU
        dagger(m, 'd', (0, 0, 0), (0, 0, -1), (math.sin(a), math.cos(a), 0), 1.05)
        for i in range(4):
            q = (f / 8 + i / 4) % 1
            p = V((1.6 * math.sin(a + i * 1.6), 1.6 * math.cos(a + i * 1.6), 5 + 12 * q))
            m.slab(f't{i}', p, p + V((0, 0, 3.4 * (1 - q) + .4)), .7 * (1 - q) + .06, .1, (math.sin(a + i), math.cos(a + i), 0), 'paper_edge')
    return states('a paper dagger flies', 8, build)


@paper
def dagger_stuck():
    """One that has stuck: half in the stone, 1 block of ledge to stand on. Frame 0 it goes in .. 5 it has stopped trembling; hold frame 5. Its point looks to the front; the wall is at the middle."""
    def build(m, f):
        s = math.sin(f * 2.4) * (1 - f / 5) * .16
        dagger(m, 'd', (0, 0, 7.5 - (3 if f == 0 else 0)), (s, s * .5, -1), k=1.45)
        for i in range(6):
            a = i / 6 * TAU + .3
            d = V((math.sin(a), math.cos(a), 0))
            m.crack(f'c{i}', [d * 1.2, d * 3.2 + V((.5, .3, 0)), d * (4.6 + 1.6 * (i % 2))], .8 * min(1, .3 + f / 4), 'stone_dark', .3)
    return frames('a paper dagger sticks in the stone', 6, build)


@paper
def daggers_sleeve():
    """They come out of the sleeve: five daggers spread like a hand of cards. At the hand, points to the front. Frames 0 to 5."""
    def build(m, f):
        t = ease(0, 1, f / 5)
        for i in range(5):
            a = (i - 2) * .3 * t
            d = V((math.sin(a), 0, -math.cos(a)))
            dagger(m, f'd{i}', tuple(d * (2 + 5.5 * t) + V((0, .3 * i, 0))), d, (0, 1, 0), .35 + .45 * t)
    return frames('five daggers out of a sleeve', 6, build)


@paper
def daggers_circle():
    """From Sequence 1 on: they are not thrown, they arrive. Ten daggers stand in the air all round somebody, points inward, and close. Frame 0 they are there .. 7 they are in. Worn."""
    def build(m, f):
        t = f / 7
        for i in range(10):
            a = i / 10
            y = 16 + 11 * math.sin(i * 2.4)
            r = lerp(27, 5, ease(.25, 1, t))
            p = polar(a, r, y)
            way = unit(V((0, 17, 0)) - p)
            k = min(1.15, .2 + t * 5)
            dagger(m, f'd{i}', tuple(p), way, (0, 1, .01), k)
    return frames('daggers from every side', 8, build)


@paper
def dagger_hits():
    """Where one has cut: a slit of white, the sheet it was made of bursts into scraps. Frames 0 to 6. The front looks at the thrower."""
    def build(m, f):
        t = f / 6
        w = 1.8 * math.sin(math.pi * min(1, .2 + t * .8)) * (1.05 - t) + .04
        m.ray('a', (0, 0, -.4), (6 + 5 * t, 5 + 4 * t, -.4), w, 'white_light', .4, parts=3)
        m.ray('b', (0, 0, -.4), (-6 - 5 * t, -5 - 4 * t, -.4), w, 'white_light', .4, parts=3)
        shards(m, 's', 12, (0, 0, 0), 1.5, 14, ('paper', 'paper_shade', 'paper_edge'), t, (.6, 1.6), 3, .12, -4)
        for i in range(5):
            q = V((math.sin(i * 1.3) * 4, math.cos(i * 1.9) * 3, 0)) * (1 + 2 * t)
            m.stud(f'r{i}', tuple(q - V((0, 5 * t * t, 0))), .55 * (1.05 - t), 'red')
    return frames('a cut', 7, build)


@paper
def dagger_steps():
    """How far up the wall they are steps: a faint golden line round a stuck dagger, only for whoever threw it. Frames glide."""
    def build(m, f):
        k = 1 + .05 * math.sin(f / 4 * TAU)
        m.outline('o', [V((x * k, y * k, 0)) for x, y in ((-5, -2.4), (5, -2.4), (5, 2.4), (-5, 2.4))], .3, .3, 'yellow_light', closed=True)
        m.ray('u', (0, 3.4, 0), (0, 7.4 * k, 0), 3.0, 'yellow_light', .4, parts=2)
    return frames('a step', 4, build)


@paper
def dagger_thread():
    """From Sequence 5 on they fly back on threads: a black thread, a scrap of paper on it every now and then, 1 block long to the front. Frames run back."""
    def build(m, f):
        t = f / 4
        for i in range(8):
            p = lambda q: V((.3 * math.sin((q * 1.5 + t) * TAU), .25 * math.cos((q + t) * TAU), -16 * q))
            m.slab(f't{i}', p(i / 8), p((i + 1) / 8), .28, .28, (0, 1, 0), 'thread', ext=.05)
        for i in range(3):
            z = -16 * (1 - (i + t) / 3)
            m.slab(f's{i}', (.8, .6, z), (-.8, -.4, z + .8), 1.0, .1, (.4, 1, .2), 'paper')
    return frames('they fly back into the sleeve', 4, build)


# ------------------------------------------------------------------ any weapon

@paper
def cane():
    """The cane: a walking stick made of one rolled sheet, a round knob, printed lines still to be seen on it. In a hand, upright, 2 blocks long; the hand is at (0, 10, 0) under the knob."""
    m = Thing('a cane of rolled paper')
    for i in range(6):
        y = 10 - i * 4.2
        m.limb(f's{i}', [(0, y, 0), (0, y - 4.3, 0)], .82 - .05 * i, .78 - .05 * i, 'paper' if i % 2 else 'paper_old', 7, n=1)
    m.ring_of('r', (0, 9.4, 0), 1.05, .8, .5, 'gold', 8)
    ball(m, 'k', (0, 11.6, 0), 1.9, 'paper_shade', 8, 5)
    m.helix('h', .92, -13, 9, 2.6, .3, 'ink', steps=9)
    m.fang('f', (0, -15.2, 0), (0, -1, 0), 1.6, 1.1, 'gold_dark', parts=1)
    return m


@paper
def cane_swings():
    """The cane strikes: it goes round from left to right, 4 blocks of air thrown before it. At the hand of a person, 1 block out. Frames 0 to 6."""
    def build(m, f):
        t = f / 6
        a = lerp(-1.5, 1.5, ease(0, .7, t))
        d = V((-math.sin(a), 0, -math.cos(a)))
        for i in range(5):
            m.limb(f's{i}', [d * (3 + 5 * i), d * (8.1 + 5 * i)], .9, .85, 'paper' if i % 2 else 'paper_old', 7, n=1)
        ball(m, 'k', tuple(d * 29), 2.1, 'paper_shade', 8, 5)
        for i in range(12):                                            # the sweep behind it
            b0, b1 = a - (i + 1) * .11, a - i * .11
            lit = max(0, 1 - i / 12) * (1.05 - ease(.6, 1, t)) * (1 if b0 > -1.7 else .05)
            p = lambda q, r: V((-math.sin(q) * r, 0, -math.cos(q) * r))
            m.slab(f'w{i}', p(b0, 24), p(b1, 24), 8 * lit + .05, .3 * lit + .05, (0, 1, 0), 'white_thin', ext=.05)
    return frames('a cane strikes', 7, build)


@paper
def brick_():
    """A brick, folded out of a newspaper: what the daggers are when they come from above. 1 block long."""
    m = Thing('a brick of newspaper')
    m.brick('b', (-4, -3, -8), (4, 3, 8), 'paper_old', faces={'north': ('@paper_printed', .1, .1, .9, .5), 'south': ('@paper_printed', .1, .1, .9, .5), 'up': ('@paper_printed', 0, 0, 1, 1), 'down': ('@paper_printed', 0, 0, 1, 1),
                                                               'east': ('@paper_printed', 0, .3, 1, .8), 'west': ('@paper_printed', 0, .3, 1, .8)})
    for z in (-3.6, 3.6):
        m.brick(f't{z}', (-4.3, -3.3, z - .4), (4.3, 3.3, z + .4), 'twine')
    m.stud('k', (0, 3.6, 3.6), .8, 'twine')
    return m


@paper
def brick_hits():
    """It lands on a head: pages fly, three small stars go round. Frames 0 to 8. At the crown of whoever it hits."""
    def build(m, f):
        t = f / 8
        for i in range(9):
            a = i / 9
            r = 3 + 12 * ease(0, 1, t)
            p = polar(a + t * .15, r, 2 + 7 * math.sin(math.pi * min(1, t * 1.2)) - 10 * t * t + (i % 3))
            z = 1.08 - ease(.75, 1, t)
            sheet(m, f'p{i}', tuple(p), unit(V((math.sin(i + t * 2), .8, math.cos(i * 2 + t * 2)))), polar(a, 1, .3), 5 * z, 6.6 * z, '@paper_printed', 'paper_shade', .8, 2, .12)
        for i in range(3):
            a = i / 3 + t * 1.1
            m.star(f's{i}', tuple(polar(a, 7.4, 3.5)), 1.9 * math.sin(math.pi * min(1, .12 + t * .9)) + .04, 'yellow_light', 5, w=.8, thick=.4, normal=tuple(polar(a, 1)))
    return frames('a brick on the head', 9, build)


@paper
def sheet_():
    """A sheet of paper with somebody's handwriting on it, sailing through the air: nobody raises a shield against it. Frames sway."""
    def build(m, f):
        s = math.sin(f / 6 * TAU)
        c = math.cos(f / 6 * TAU)
        sheet(m, 's', (0, 0, 0), unit(V((.12 * s, .25 + .1 * c, -1))), unit(V((.1 * c, 1, .25))), 9, 12, bend=1.5 + .8 * s, strips=5)
    return frames('a harmless sheet of paper', 6, build)


@paper
def sheet_turns():
    """And then it was a dagger: the sheet folds itself together in the air. Frame 0 a sheet .. 7 a point of steel to the front."""
    def build(m, f):
        t = f / 7
        q = ease(0, .75, t)
        for s in (-1, 1):
            a = q * 1.35
            out = V((s * math.cos(a), math.sin(a), 0))
            for i in range(3):
                z0, z1 = 5 - 4 * i, 1 - 4 * i
                w = (4.4 * (1 - .55 * q)) * (1 if i < 2 else 1 - .8 * q)
                m.slab(f'h{s}{i}', out * w * .5 + V((0, 0, z0)), out * w * .5 + V((0, 0, z1)), w, .16, np.cross(out, (0, 0, 1)), 'paper' if s > 0 else 'paper_shade', ext=.05)
        k = max(.05, ease(.5, 1, t))
        dagger(m, 'd', (0, .2, 1), k=1.05 * k)
    return frames('a sheet folds itself', 8, build)


# ------------------------------------------------------------------ birds

@paper
def bird_():
    """From Sequence 4 on they are alive: a bird of folded paper that looks to the front and flies, 1 block of wings. Frames beat."""
    def build(m, f):
        a = math.sin(f / 6 * TAU)
        bird(m, 'b', (0, -.8 * a, 0), 1.05, a)
    return frames('a paper bird', 6, build)


@paper
def birds_rise():
    """A handful of daggers falls apart into birds: they rise in a spiral out of the hand. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        for i in range(7):
            q = max(0, min(1, t * 1.5 - i * .07))
            a = i / 7 + q * .9
            r = 1 + 13 * q
            p = polar(a, r, 1 + 21 * q)
            way = unit(polar(a + .22, 1) + V((0, .5, 0)))
            bird(m, f'b{i}', tuple(p), (.12 + .65 * q) * (1.1 - ease(.85, 1, t)), math.sin(t * 14 + i * 1.7), way)
    return frames('birds out of a hand', 10, build)


# ------------------------------------------------------------------ cuts that open again

@paper
def cuts_open():
    """From Sequence 3 on every cut opens once more: five slits on a body open together, gray fog and red in them, torn scraps stand out. Worn. Frames 0 to 7."""
    def build(m, f):
        t = f / 7
        o = math.sin(math.pi * min(1, .06 + t * .97)) ** .7
        for i, (x, y, z, a) in enumerate(((-3.4, 21, -3.2, .5), (3, 17, -3.4, -.7), (-1, 13, -3.2, .2), (6.6, 19, -1.6, .9), (-6.8, 15, -1.4, -.4))):
            d = V((math.cos(a), math.sin(a), 0))
            w = 2.0 * o + .06
            m.ray(f'a{i}', (x, y, z), V((x, y, z)) + d * 3.8, w, 'red_light', .3, parts=2)
            m.ray(f'b{i}', (x, y, z), V((x, y, z)) - d * 3.8, w, 'red_light', .3, parts=2)
            m.ray(f'c{i}', V((x, y, z - .2)) - d * 2.4, V((x, y, z - .2)) + d * 2.4, w * .45, 'white_light', .2, parts=2)
            for q in range(3):
                e = V((math.sin(i * 2 + q * 2), math.cos(i * 3 + q), -1.2))
                p = V((x, y, z)) + unit(e) * (2 + 9 * t)
                m.slab(f's{i}{q}', p, p + V((.6, .9, .2)) * (1.1 - t), .8 * (1.1 - t), .1, (0, .3, -1), 'paper' if q else 'fog_pale')
    return frames('the cuts open again', 8, build)


# ------------------------------------------------------------------ the figurine

@paper
def figurine_folds():
    """A small figure is folded out of a strip of paper, for two seconds: the strip, two halves, a person. Between both hands. Frame 0 to 9."""
    def build(m, f):
        t = f / 9
        k = .3 + .32 * ease(.2, 1, t)
        paper_person(m, 'p', (0, -4.4, 0), k * 1.0, ease(.1, .95, t), arms=lerp(-1.2, .35, ease(.4, 1, t)), legs=.22 * ease(.5, 1, t))
        for s in (-1, 1):
            q = 1.06 - ease(.0, .7, t)
            m.slab(f's{s}', (s * (1 + 3 * t), 5 * q, -.6), (s * (1 + 3 * t), -5 * q, -.6), 2.2 * q, .14, (s * t, 0, -1), 'paper_shade' if s < 0 else 'paper')
        for i in range(5):
            m.stud(f'd{i}', (math.sin(i * 2.4 + t * 2) * (3 + 3 * t), 3 - i * 1.6 - 4 * t, -1), .22, 'paper_edge')
    return frames('a small figure is folded', 10, build)


@paper
def figurine():
    """A Paper Figurine, unfolded, 1 block high: it sways a little, waves with one hand. Frames glide."""
    def build(m, f):
        s = math.sin(f / 6 * TAU)
        paper_person(m, 'p', (0, 0, 0), 1.0, .92 + .06 * s, wave=.35 * s + .3, up=unit(V((.06 * s, 1, 0))))
    return frames('a paper figurine', 6, build)


@paper
def figurine_folded():
    """The same as it is carried in a sleeve: folded together, a red thread round it. 5 units long."""
    m = Thing('a folded paper figurine')
    for i in range(3):
        m.slab(f's{i}', (-.2, .3 + i * .4, 2.6), (.2, .3 + i * .4, -2.6), 2.5 - .3 * i, .3, (0, 1, 0), 'paper' if i % 2 else 'paper_shade')
    m.panel('f', (0, 1.32, -1.2), (0, 0, -1), (0, 1, 0), 1.9, 1.9, '@face_of_paper')
    m.brick('t', (-1.4, .05, .4), (1.4, 1.5, .8), 'red')
    m.stud('k', (0, 1.6, .6), .4, 'red')
    return m


@paper
def figurine_grows():
    """It is thrown to the ground and gets up as you: a paper figure rises, twice as high as before, and fills out. Frame 0 to 9; at frame 7 the image takes over. 2 blocks high."""
    def build(m, f):
        t = f / 9
        k = lerp(.4, 2.0, ease(.1, .8, t))
        up = unit(V((0, .05 + ease(0, .5, t), -1 + ease(0, .5, t) * 1.0 + 1e-3)))
        n = unit(V((0, 1, 0)) * (1 - ease(0, .5, t)) + V((0, 0, -1)) * (ease(0, .5, t) + 1e-3))
        paper_person(m, 'p', (0, .3, 0), k, .95, arms=.5 * math.sin(t * 9) * (1 - t), normal=tuple(n), up=tuple(up))
        for i in range(12):
            q = max(0, t * 1.2 - i * .02)
            m.slab(f'd{i}', polar(i / 12, 3 + 9 * q, .4 + 3 * math.sin(math.pi * min(1, q))), polar(i / 12 + .02, 4.4 + 9 * q, .6 + 3 * math.sin(math.pi * min(1, q))), .9 * (1.05 - t), .1, (0, 1, .2), 'paper_edge')
    return frames('it gets up as you', 10, build)


@paper
def figurine_takes():
    """The blow that was meant for you: where you stood a paper figure of your size is torn through the middle, a thread left in the air. Frames 0 to 8. You stand 8 blocks away."""
    def build(m, f):
        t = f / 8
        q = ease(.05, 1, t)
        rnd = np.random.RandomState(7)
        for s in (-1, 1):                                              # its upper and its lower half drift apart
            off = V((s * 5 * q, s * 3 * q - (2 if s < 0 else 8) * q * q * .4, 0))
            up = unit(V((-s * .8 * q, 1, .2 * q)))
            side = unit(np.cross(up, (0, 0, 1)))
            base = V((0, 18, 0)) + off
            z = 1.05 - ease(.8, 1, t) * .9
            if s > 0:
                m.slab('h', base + up * 14 * z, base + up * 7 * z, 7.4 * z, .3, (0, 0, -1), 'paper')
                m.slab('b', base + up * 7 * z, base, 7 * z, .3, (0, 0, -1), 'paper')
                for e in (-1, 1):
                    m.slab(f'a{e}', base + up * 6 * z + side * e * 3 * z, base + up * 5 * z + side * e * 11 * z, 3 * z, .3, (0, 0, -1), 'paper_shade')
                m.panel('f', base + up * 10.6 * z + V((0, 0, -.3)), up, (0, 0, -1), 7 * z, 7 * z, '@face_of_paper')
            else:
                for e in (-1, 1):
                    m.slab(f'l{e}', base + side * e * 2 * z, base - up * 17 * z + side * e * 4.4 * z, 3.6 * z, .3, (0, 0, -1), 'paper_shade' if e > 0 else 'paper')
        for i in range(16):
            d = unit(rnd.rand(3) - .5)
            p = V((d[0] * 3, 18 + d[1] * 2, d[2] * 2)) + d * 17 * q - V((0, 10 * q * q, 0))
            m.slab(f's{i}', p, p + unit(d + V((.3, .5, 0))) * 1.7 * (1.05 - .7 * t), 1.3 * (1.05 - .7 * t), .1, (0, .4, -1), 'paper' if i % 3 else 'paper_edge')
        rising(m, 't', (0, 34, 0), 16 * (1.05 - t), .3, 'thread_seen', 4, 1.0, t)
    return frames('it was only a figure of paper', 9, build)


@paper
def figurine_burns():
    """Fire is the end of it: the figure (1 block high) burns from its feet upward, black edges, sparks. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        paper_person(m, 'p', (0, 0, 0), 1.0, .85, arms=.35 + .5 * t, char=t)
        y = 15 * t
        fire(m, 'f', (0, y, 0), 3.2, 8.5 * math.sin(math.pi * min(1, .15 + t * .85)) + .2, t * 3, 7, 4)
        for i in range(9):
            q = (t * 2 + i / 9) % 1
            m.stud(f's{i}', (math.sin(i * 2.1) * 4, y + 13 * q, math.cos(i * 1.7) * 2), .45 * (1 - q) + .03, 'ember')
    return states('a paper figurine burns', 10, build)


@paper
def figurine_heart():
    """From Sequence 3 on one sits in your chest in place of your heart: a folded figure behind five ribs, black threads round it. In front of the breast, 0.7 blocks. Frames beat."""
    def build(m, f):
        b = 1 + .1 * math.exp(-((f - 1) / .8) ** 2)
        paper_person(m, 'p', (0, -4.4 * b, 0), .55 * b, .75, arms=-.2)
        for i in range(5):
            y = 5 - i * 2.4
            for s in (-1, 1):
                line = [V((s * math.sin(a) * 5.4, y - 1.2 * a, 2.4 - math.cos(a) * -1 * 0 - 4.6 * math.sin(a * .9))) for a in np.linspace(.2, 1.5, 5)]
                m.arch(f'r{i}{s}', line, .8, .7, 'bone')
        for i in range(4):
            m.slab(f't{i}', polar(i / 4 + .1, 1.6, -3), polar(i / 4 + .1, 5.6, 6 - 3 * i), .2, .2, (0, 0, -1), 'thread')
    return frames('paper in place of a heart', 6, build)


@paper
def figurine_guise():
    """It believes it is you: a sheet of light runs over a paper figure of your size and leaves a person behind. Worn by the figurine's image. Frames 0 to 7."""
    def build(m, f):
        t = f / 7
        y = 34 * (1 - t)
        m.ring_of('a', (0, y, 0), 8, .7, .5, 'yellow_light', 18)
        m.ring_of('b', (0, y + 1.6, 0), 7.4, .3, .4, 'white_light', 18)
        for i in range(12):
            p = polar(i / 12, 7.6, y + 1 + 5 * ((i * .37 + t * 2) % 1))
            m.slab(f'p{i}', p, p + V((0, 1.6, 0)), 1.2, .1, polar(i / 12, 1), 'paper' if i % 3 else 'paper_edge')
    return frames('paper becomes somebody', 8, build)


# ------------------------------------------------------------------ confetti

@paper
def confetti_():
    """Confetti: an image bursts, and all of it was coloured paper. A ball of scraps that flies apart, turns and sinks, 2 blocks. Frames 0 to 11."""
    def build(m, f):
        t = f / 11
        confetti(m, 'c', 56, (0, 0, 0), 1.0, 24, ease(0, 1, t) ** .7, 3, (.55 * (1.1 - ease(.8, 1, t)), 1.25 * (1.1 - ease(.8, 1, t))), 17, up=3)
    return frames('confetti', 12, build)


@paper
def confetti_falls():
    """Confetti that falls quietly round somebody or over a stage, 2 blocks wide and 3 high. Frames glide and begin again."""
    def build(m, f):
        from common import CONFETTI
        t = f / 8
        for i in range(30):
            q = (t + i * .618) % 1
            p = polar(i * .381, 4 + 13 * ((i * .37) % 1), 48 * (1 - q)) + V((1.6 * math.sin(q * 12 + i), 0, 1.6 * math.cos(q * 10 + i)))
            s = .95 * math.sin(math.pi * q) ** .5 + .04
            a = q * 9 + i
            w = V((math.cos(a) * .8, .5, math.sin(a) * .8))
            m.slab(f'c{i}', p + w * s, p - w * s, s * 1.4, .1, unit(np.cross(w, (0, 1, .2))), CONFETTI[i % 6])
    return states('confetti falls', 8, build)


@paper
def scraps():
    """Torn paper that lies on the ground when a show is over, 2 blocks wide."""
    m = Thing('scraps of paper on the ground')
    rnd = np.random.RandomState(8)
    from common import CONFETTI
    for i in range(34):
        p = polar(rnd.rand(), 15 * math.sqrt(rnd.rand()), .1 + .02 * i)
        a = rnd.rand() * TAU
        s = .6 + .8 * rnd.rand()
        m.slab(f's{i}', p, p + V((math.cos(a), .06, math.sin(a))) * s * 1.7, s * 1.3, .08, (.05, 1, .05), CONFETTI[i % 6] if i % 3 else 'paper')
    return m
