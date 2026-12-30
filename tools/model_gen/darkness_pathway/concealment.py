"""Shelf 'concealment': key 5. The world as a pencil drawing: mist, ties that are cut, the line that crosses out, the eraser, what is revealed,
the monastery under the crimson moon, the crimson signs and the Tenebrous Heaven."""
import math

import numpy as np

import textures  # noqa: F401  (first: the pictures need it)
from common import PERSON, crescent, crooked_star, crumbs, dark_cloth, eye, rays, scatter, shards, sketch_box, sketch_line, sketch_person
from kit import TAU, Thing, V, add, ball, ease, frames, front_to, lathe, lerp, lid, looks, place, polar, pose, shelf, shining, states, through, together, unit  # noqa: F401
from pictures import GLYPHS

concealment = shelf('concealment')


# ------------------------------------------------------------------ Dark Mist

def _mist(m, name, k, t, count=26, wide=1.0):
    """Dark mist round somebody: soft clouds that overlap, and long rags that turn round them. k: how much of it is there."""
    for i in range(count):
        a = i * 2.39996 + t * .25
        y = 1 + 34 * ((i * 7) % count) / count
        r = (4.5 + 4.5 * abs(math.sin(i * 1.7))) * wide * (.4 + .6 * k)
        c = V((math.sin(a) * r, y + 1.2 * math.sin(t + i), -math.cos(a) * r))
        out = unit(c * (1, 0, 1) + V((.01, .25 * math.sin(i * 2.7) * r, .01)))
        s = (17 + 6 * math.sin(i * 2.3)) * k + .1
        m.panel(f'{name}b{i}', tuple(c), unit(V((.3 * math.sin(i), 1, .3 * math.cos(i * 1.3))) - out * .2), out, s, s, '@dark_glow', '@dark_glow')
        if i % 2:
            side = V((math.cos(a), .15 * math.sin(t + i), math.sin(a)))
            m.ray(f'{name}r{i}', c + out * 2, c + out * 2 + side * (12 + 4 * math.sin(t + i * 2)) * k + V((0, .2, 0)), 2.6 * k + .05, 'mist_thick' if i % 4 == 1 else 'shadow_thin', .4 * k + .03, out, parts=3)


@concealment
def dark_mist():
    """Dark Mist: nobody can see who stands in it. Worn, frames glide."""
    return frames('a dreamy dark mist', 4, lambda m, f: _mist(m, 'm', 1, f / 4 * TAU))


@concealment
def dark_mist_comes():
    """The mist rises round somebody. Frames 0 to 5, then dark_mist. Backward it lifts."""
    return frames('mist rises', 6, lambda m, f: _mist(m, 'm', ease(0, 1, f / 5), f * .4, wide=1.6 - .6 * f / 5))


@concealment
def mist_strikes():
    """The first blow out of the mist: it is torn open to the front by a black cut with a crimson edge. Frames 0 to 5."""
    def build(m, f):
        t = f / 5
        k = math.sin(math.pi * min(1, .2 + .8 * t))
        crescent(m, 'c', (0, 10, -8 - 16 * t), 14 + 7 * t, 5 * k + .1, 'shadow', 'crimson_light', 1.0 * k + .05, normal=(0, 0, -1), up=(.8, 1, 0), span=.42, n=14, edge_w=.16)
        for i in range(14):
            a = i / 14 * TAU
            d = V((math.cos(a), math.sin(a), 0))
            p = V((0, 18, 2)) + d * (3 + 5 * t)
            m.ray(f'm{i}', p, p + d * (7 + 9 * t) + V((0, 0, 6 - 16 * t)), 4.4 * (1 - .8 * t), 'shadow_thin' if i % 2 else 'mist_thick', .5, (0, 0, 1), parts=2)
    return frames('a blow out of the mist', 6, build)


# ------------------------------------------------------------------ Cut the Ties

@concealment
def tie():
    """A mystical tie, made visible: a thin crimson thread with small knots, 1 block long to the front. Frames glide."""
    def build(m, f):
        t = f / 4
        pts = [V((.5 * math.sin((z / 8 + t) * TAU), .5 * math.cos((z / 8 + t) * TAU * .5), -2.0 * z)) for z in range(9)]
        for i in range(8):
            m.slab(f't{i}', pts[i], pts[i + 1], .28, .28, (0, 1, 0), 'crimson_light', ext=.1)
        for i in (2, 6):
            m.stud(f'k{i}', tuple(pts[i]), .55, 'crimson_glow')
    return frames('a tie', 4, build)


@concealment
def ties_cut():
    """Cut the Ties: threads that led to somebody from all sides go taut, are cut, and their ends curl back; darkness closes round them. Frames 0 to 7, worn; at 3 they are cut."""
    def build(m, f):
        t = f / 7
        cut = ease(.38, 1, t)
        for i in range(12):
            y = 1 - 2 * (i + .5) / 12
            a = i * 2.39996
            d = V((math.cos(a) * math.sqrt(1 - y * y), y * .8, math.sin(a) * math.sqrt(1 - y * y)))
            c = V((0, 18, 0))
            near, mid, far = c + d * 5, c + d * (15 - 7 * cut), c + d * (17 + 13 * cut)
            m.slab(f'a{i}', near, mid + V((0, -3 * cut, 0)), .35, .35, (.1, 1, .2), 'crimson_glow')
            m.slab(f'b{i}', far + V((0, -2 * cut, 0)), c + d * 34, .35, .35, (.1, 1, .2), 'crimson_glow')
            m.stud(f's{i}', tuple(c + d * 16), 1.6 * math.sin(math.pi * ease(.3, .75, t)) + .03, 'letter')
        dark_cloth(m, 'k', (0, 34 , 0), 7.5, 33 * ease(.3, 1, t) + .3, 'shadow', 'crimson_dark', 12, f * .5, 3, .25)
    return frames('all ties are cut', 8, build)


# ------------------------------------------------------------------ Cross Out

def _scrawl(m, name, a, b, w, seed, strokes=3, look='pencil_black', parts=7):
    """A thick pencil line: a few strokes over each other that never quite meet."""
    rnd = np.random.RandomState(seed)
    a, b = V(a, float), V(b, float)
    d = unit(b - a)
    side = unit(np.cross(d, (0, 0, 1) if abs(d[2]) < .8 else (0, 1, 0)))
    up = np.cross(d, side)
    for s in range(strokes):
        off = (s - (strokes - 1) / 2) * w * .42
        last = None
        for i in range(parts + 1):
            p = lerp(a, b, i / parts) + side * (off + (rnd.rand() - .5) * w * .5) + up * (rnd.rand() - .5) * w * .3
            if last is not None:
                m.slab(f'{name}{s}_{i}', last, p, w * (.34 + .3 * rnd.rand()), w * .3, up, look if s != 1 else 'lead_core', ext=.08)
            last = p


@concealment
def cross_line():
    """Cross Out: the black pencil line that stands in the air where you looked, 1 block long to the front. States: 4 drawings that jump, as drawn by a hand that isn't quite still."""
    return states('a pencil line', 4, lambda m, f: _scrawl(m, 'l', (0, 0, 0), (0, 0, -16), 1.5, 50 + f))


@concealment
def cross_cut():
    """On whatever the line crossed: it is crossed out: two thick strokes over it, crumbs of lead. States 0 to 3: the first stroke, the second, both, they fade."""
    def build(m, f):
        a = (1, .5)[f == 0]
        _scrawl(m, 'a', (-10, 12, 0), lerp(V((-10, 12, 0)), V((10, -12, 0)), 1 if f else .55), 2.4 * (1 if f < 3 else .4), 60 + f)
        _scrawl(m, 'b', (10, 11, -.6), lerp(V((10, 11, -.6)), V((-10, -11, -.6)), (0.02, .6, 1, 1)[f]), 2.4 * (0.05, 1, 1, .4)[f], 70 + f)
        crumbs(m, 'c', 14, (0, -2 - 2 * f, -.5), (9, 9, 2), 5 + f, ('pencil_black', 'lead_core'), 1.5 * f, .5 * a + .2)
    return states('crossed out', 4, build)


@concealment
def cross_twice():
    """Sequence 0: where two lines meet: a star of black strokes with a white heart of bare paper. Frames 0 to 5."""
    def build(m, f):
        t = f / 5
        k = math.sin(math.pi * min(1, .15 + .85 * t))
        for i in range(6):
            a = i / 6 * math.pi
            d = V((math.cos(a), math.sin(a), 0)) * (9 + 7 * t) * (1 if i % 2 else 1.4)
            m.ray(f'a{i}', (0, 0, 0), d, 2.6 * k + .05, 'pencil_black', .6, parts=3)
            m.ray(f'b{i}', (0, 0, 0), -d, 2.6 * k + .05, 'pencil_black', .6, parts=3)
        m.disc('w', (0, 0, -.8), 3.4 * k + .05, 'sketch_paper', segs=10)
        crumbs(m, 'c', 16, (0, 0, 0), (6 + 8 * t, 6 + 8 * t, 3), 9, ('pencil_black', 'crumb'), 7 * t)
    return frames('crossed out twice', 6, build)


@concealment
def pencil():
    """The pencil that draws: a short black one, chewed at its end, its point at the pivot, leaning away from the front. Frames 0 to 3 scribble."""
    def build(m, f):
        with m.turned(place((.7 * math.sin(f * 1.9), 0, 0), x=-34 + 3 * math.sin(f * 2.3), z=16 + 4 * math.cos(f * 1.7))):
            m.fang('t', (0, 1.6, 0), (0, -1, 0), 1.6, 1.0, 'lead_core')
            lathe(m, 'w', [(1.5, 4.6), (.5, 1.5)], 'wood', 8)
            lathe(m, 'b', [(1.55, 20), (1.55, 4.6)], 'pencil_black', 6)
            m.ring_of('r', (0, 20.6, 0), 1.6, .5, 1.6, 'brass', 8)
            ball(m, 'e', (0, 22, 0), 1.5, 'eraser_worn', 7, 4)
            for i in range(3):
                m.slab(f'c{i}', polar(i / 3, 1.6, 17.4), polar(i / 3 + .1, 1.6, 15.8), .5, .4, polar(i / 3, 1), 'wood')
    return frames('a pencil', 4, build)


# ------------------------------------------------------------------ Erase

@concealment
def eraser():
    """The eraser: a worn block of pale rubber, black at its corner, going back and forth, crumbs under it. Frames 0 to 5 rub in a ring; its worn corner is at the pivot."""
    def build(m, f):
        a = f / 6 * TAU
        x = 7 * math.sin(a)
        with m.turned(place((x, 0, 0), z=24 + 5 * math.cos(a), x=-12)):
            m.brick('b', (-3.4, .8, -2.4), (3.4, 11, 2.4), 'eraser')
            m.brick('w', (-3.2, 0, -2.2), (2.4, 1.0, 2.2), 'eraser_worn')
            m.brick('s', (-3.6, 4.4, -2.6), (3.6, 10.4, 2.6), 'sketch_paper')
            m.brick('l', (-3.7, 5.4, -2.7), (3.7, 6.2, 2.7), 'crimson_dark')
        m.panel('m', (0, -.2, .4), (0, 1, 0), (0, 0, -1), 22, 5, '@smudge', '@smudge')
        crumbs(m, 'c', 12, (0, -2.5, -1), (9, 2, 2), 3, ('crumb', 'eraser_worn'), 1.5 + 1.2 * math.sin(a), .6)
    return frames('an eraser', 6, build)


@concealment
def erased():
    """Erase: somebody turns into a drawing of themselves, and the drawing is rubbed out from the feet up. As big as a person, worn. Frames 0 (drawn) to 9 (gone). Backward they come back."""
    def build(m, f):
        t = f / 9
        order = ('leg_l', 'leg_r', 'arm_r', 'body', 'arm_l', 'head')
        gone = {p: ease(.1 + i * .11, .36 + i * .11, t) for i, p in enumerate(order)}
        sketch_person(m, 'p', gone, seed=4, w=.5, grow=.35)
        y = lerp(3, 30, ease(.1, .9, t))
        crumbs(m, 'c', 26, (0, y, -1), (7, 4, 4), 8, fall=5 * t, size=.7 * math.sin(math.pi * min(1, .1 + .9 * t)) + .05)
        m.panel('s', (0, y, -4.6), (0, 1, 0), (0, 0, -1), 17, 7 * math.sin(math.pi * t) + .05, '@smudge', '@smudge')
    return frames('rubbed out', 10, build)


@concealment
def erased_rest():
    """Where somebody was rubbed out: a few lines that the eraser missed, and crumbs on the ground. It stays as long as they are gone; only the one who erased them sees it."""
    m = Thing('what the eraser missed')
    sketch_person(m, 'p', .9, seed=4, w=.42)
    crumbs(m, 'c', 18, (0, .5, 0), (9, .3, 7), 8, size=.8)
    m.flat('s', '@smudge', 24, .1)
    return m


PARTS = {'head': ('head',), 'arms': ('arm_l', 'arm_r'), 'legs': ('leg_l', 'leg_r'), 'body': ('body',)}

for _part, _which in PARTS.items():
    def _erased(which=_which, name=_part):
        def build(m, f):
            t = f / 6
            sketch_person(m, 'p', ease(.1, .95, t) * .86, which, seed=6, w=.5, grow=.45)
            for i, p in enumerate(which):
                lo, hi = (V(q, float) for q in PERSON[p])
                c = (lo + hi) / 2
                w, h = hi[0] - lo[0], hi[1] - lo[1]
                k = ease(.1, .8, t)
                m.panel(f's{i}', (c[0], c[1], lo[2] - .7), (0, 1, 0), (0, 0, -1), w * 1.35, h * 1.1 * k + .05, '@smudge', '@smudge')
                m.panel(f'q{i}', (c[0], c[1], hi[2] + .7), (0, 1, 0), (0, 0, 1), w * 1.35, h * 1.1 * k + .05, '@smudge', '@smudge')
                crumbs(m, f'c{i}', 10, (c[0], lo[1] + h * (1 - t), -1), (w * .7, h * .3, 4), 5 + i, fall=4 * t, size=.6 * math.sin(math.pi * min(1, .1 + .9 * t)) + .06)
        return frames(f'erased: {name}', 7, build)
    add(concealment, 'erase_' + _part, _erased, f'Erase a Part: the {_part} of somebody are a drawing that is rubbed out. Worn, frames 0 to 6; frame 6 stays as long as the part is gone.')


@concealment
def erase_shot():
    """Erase a Part, a shot: it becomes a drawing of itself in the air and is rubbed out before it arrives. Frames 0 to 5."""
    def build(m, f):
        g = ease(.15, 1, f / 5)
        sketch_line(m, 's', (0, 0, 9), (0, 0, -7), g, .6, seed=3, parts=6)
        for i in range(4):
            sketch_line(m, f't{i}', (0, 0, -9), polar(i / 4, 1.8, 0) * (1, 0, 0) + V((0, 1.8 * math.sin(i / 4 * TAU), -6)), g, .5, seed=10 + i, parts=2)
            sketch_line(m, f'f{i}', (0, 0, 6), V((2.2 * math.cos(i / 4 * TAU), 2.2 * math.sin(i / 4 * TAU), 9.5)), g, .5, seed=20 + i, parts=2)
        crumbs(m, 'c', 12, (0, -1, 0), (2, 2, 8), 4, fall=5 * f / 5, size=.55)
    return frames('a shot that never was', 6, build)


@concealment
def hole():
    """Erase a Part, the ground: the edge of a hole of 8 by 8 blocks, 12 deep, as if the ground were only drawn on paper: torn rim, hatched walls, a pencil line all round. True size."""
    m = Thing('a hole in the drawing')
    r = 64
    for i in range(4):
        with m.turned(place((0, 0, 0), y=i * 90)):
            for q in range(8):
                x = -r + 8 + q * 16
                h = 5 + 4 * math.sin(q * 2.1 + i)
                m.panel(f'e{i}{q}', (x, .25, -r - h / 2 + 1), (0, 0, -1), (0, 1, 0), 16.2, h, ('@hole_paper', q / 8, 0, (q + 1) / 8, .12), None)
                m.panel(f'w{i}{q}', (x, -96, -r + .2), (0, 1, 0), (0, 0, 1), 16.1, 192, 'pencil_grey' if (q + i) % 3 else 'pencil', None)
                for k in range(3):
                    m.slab(f'h{i}{q}{k}', (x - 7 + 2 * k, -8 - 22 * k - 9 * ((q * 3 + i) % 4), -r + .5), (x + 5 + k, -40 - 26 * k - 9 * ((q * 5 + i) % 4), -r + .5), .9, .3, (0, 0, 1), 'pencil_black')
            _scrawl(m, f'l{i}', (-r - 3, .6, -r - .5), (r + 3, .6, -r + .5), 1.8, 80 + i, 2, parts=10)
    m.panel('b', (0, -191.5, 0), (0, 0, -1), (0, 1, 0), 2 * r, 2 * r, 'pencil_black', None)
    crumbs(m, 'c', 40, (0, .6, 0), (r + 8, .2, r + 8), 2, size=1.8)
    return m


@concealment
def hidden_block():
    """A chest, a door or a wall that you have hidden, as you and your friends still see it: a dashed pencil outline, 1 block. Frames flicker a little."""
    return states('hidden from everybody else', 3, lambda m, f: sketch_box(m, 'b', (-8, 0, -8), (8, 16, 8), .42, .5, seed=40, line='silver' if f == 1 else 'pencil_soft', hatch=False))


# ------------------------------------------------------------------ Unwritten

@concealment
def unwritten():
    """Unwritten: three lines of writing appear in front of somebody, what they are about to do; the middle one is crossed out and rubbed away. Frames 0 to 8; at 4 it is crossed out."""
    def build(m, f):
        t = f / 8
        for row, text in enumerate(('I SHALL', 'STRIKE THEE', 'NOW AND HERE')):
            on = ease(row * .08, .2 + row * .08, t)
            letters = [c for c in text if c != ' ']
            for i, c in enumerate(letters):
                u = i / (len(letters) - 1)
                off = ease(.6 + u * .25, .72 + u * .25, t) if row == 1 else 0
                k = max(.03, on * (1 - off))
                m.words(f'w{row}{i}', c, ((.5 - u) * (29 if row == 1 else 25), 5.4 - row * 5.4 + .5 * math.sin(i * 2 + row), 0), 3.0 * k, 'letter' if row == 1 else 'letter_dim', .4 * k)
        q = ease(.36, .55, t)
        _scrawl(m, 's', (12, .6, -.8), lerp(V((12, .6, -.8)), V((-12, -.6, -.8)), q + .01), 1.7 * (1 - .9 * ease(.7, 1, t)) + .04, 33)
        crumbs(m, 'c', 14, (0, -2, -1), (10, 1.5, 1), 6, fall=8 * ease(.6, 1, t), size=.55 * ease(.55, .7, t) + .03)
    return frames('it was never written', 9, build)


# ------------------------------------------------------------------ Reveal

@concealment
def reveal_sweep():
    """Reveal: a silver line runs over the ground and up everything it meets, pencil lines light up behind it. Frames 0 to 7, 6 blocks from the middle at the end, the game plays it larger."""
    def build(m, f):
        t = f / 7
        r = 6 + 90 * t
        k = math.sin(math.pi * min(1, .1 + .9 * t)) + .02
        for i in range(40):
            p, q = polar(i / 40, r, .6), polar((i + 1) / 40, r, .6)
            m.slab(f'a{i}', p, q, 1.2 * k + .04, .6, (0, 1, 0), 'letter', ext=.1)
            h = (6 + 9 * ((i * 7) % 5) / 5) * k
            m.slab(f'b{i}', polar((i + .5) / 40, r, .4), polar((i + .5) / 40, r - 3 * k, h + .5), .45, .35, polar(i / 40, 1), 'silver' if i % 2 else 'pencil_soft')
    return frames('what is hidden comes out', 8, build)


@concealment
@looks('gs')
def reveal_eye():
    """The eye of Reveal: grey as a pencil drawing, over your hand; it opens and looks at the ground. Frames 0 to 6."""
    def build(m, f):
        o = (0, .2, .7, 1, 1, 1, .9)[f]
        eye(m, 'e', (0, 7, 0), 13, o, (.5 * math.sin(f * .9), -.4), h=7.5, iris='@iris_sky', white='sketch_paper', lid_look='pencil', rim='pencil_black', cols=12, lashes=9, brow=1.1)
        for i in range(9):
            a = math.pi * (i + .5) / 9
            d = V((math.cos(a), math.sin(a), 0))
            sketch_line(m, f'r{i}', V((0, 8, 0)) + d * V((9, 8, 0)), V((0, 8, 0)) + d * V((13, 12, 0)) * (.7 + .3 * o), 1 - o, .4, 'pencil_soft', i, 2)
    return frames('an eye that sees what is hidden', 7, build)


@concealment
def revealed():
    """Somebody hidden who has been revealed: their outline in silver pencil, as big as a person, worn. States: 3 drawings that jump."""
    def build(m, f):
        for i, (part, (lo, hi)) in enumerate(PERSON.items()):
            sketch_box(m, part, tuple(V(lo, float) - .7), tuple(V(hi, float) + .7), .12, .45, seed=90 + i * 13 + f * 5, line='letter' if i % 2 == f % 2 else 'silver', hatch=False)
    return states('nothing hides it now', 3, build)


@concealment
def scene():
    """Reveal, aimed at the ground: what happened here, as a drawing that stands up out of a sheet of paper. States 0 to 3: the picture moves like a flip book. 4 blocks wide."""
    def build(m, f):
        m.panel('g', (0, .2, 0), (0, 0, -1), (0, 1, 0), 66, 66, '@scene_past', '@scene_past')
        t = f / 4 * TAU
        for q, (x, z, yaw) in enumerate(((-13 + 4 * (f % 2), 2, -90), (13, -2 - 2 * (f // 2), 90))):
            with m.turned(place((x, .4, z), y=yaw + 6 * math.sin(t))):
                gone = {'arm_r': 1.0} if q == 0 and f % 2 else {}
                sketch_person(m, f'p{q}', {**{p: .12 for p in PERSON}, **gone}, seed=30 * q + 7 * f, w=.5)
                a = (14, 34, 58, 30)[f] if q == 0 else (20, 24, 10, 16)[f]
                with m.turned(place((-6, 23, 0), x=-a)):
                    sketch_line(m, f's{q}', (0, -10, 0), (0, -11, -19), .05, .8, seed=f + q, parts=4)
        for i in range(5):
            x = -26 + i * 13
            sketch_line(m, f't{i}', (x, .4, 24), (x + 2 * math.sin(i), 14 + 5 * math.sin(i * 2), 25), .1, .7, seed=70 + i + f, parts=4)
            for k in (-1, 1):
                sketch_line(m, f'u{i}{k}', (x + 1.4 * math.sin(i), 9 + 3 * math.sin(i * 2), 25), (x + k * 5, 15 + 3 * math.sin(i * 2), 25), .1, .5, seed=80 + i + f + k, parts=3)
    return states('what happened here', 4, build)


@concealment
def characteristic_drawn():
    """Reveal, aimed at a Beyonder who is nearly dead: the characteristic is pulled out of it: a black stone with a crimson moon in it, threads of silver that let go. Frames 0 to 8 at the breast; it moves to the front."""
    def build(m, f):
        t = f / 8
        z = -2 - 16 * ease(0, 1, t)
        c = V((0, 2 * math.sin(t * math.pi), z))
        k = .35 + .65 * ease(0, .5, t)
        with m.turned(place(tuple(c), y=40 * t, z=12)):
            for s in (-1, 1):
                m.fang(f'g{s}', (0, -s * .6, 0), (0, s, 0), 9 * k, 6.4 * k, 'shadow', parts=2)
                m.fang(f'q{s}', (s * 1.6 * k, -s, .6), (s * .5, s, .1), 6.4 * k, 3.8 * k, 'shadow_edge', parts=2)
                m.fang(f'x{s}', (-s * 1.5 * k, 0, -.8), (-s * .7, s * .8, -.3), 5.2 * k, 3.2 * k, 'shadow_edge', parts=2)
            crescent(m, 'mo', (0, .3, -3.3 * k), 2.0 * k, 1.2 * k, 'crimson_light', None, .5, up=(-1, .2, 0), span=.58, n=8)
            ball(m, 'h', (0, 0, 0), 2.7 * k, 'crimson_glow', 7, 4)
        for i in range(8):
            p = V((2.6 * math.cos(i / 8 * TAU), 2.6 * math.sin(i / 8 * TAU), 0))
            go = ease(.35 + .05 * i, .75 + .03 * i, t)
            m.slab(f't{i}', p * 1.4, lerp(c, p * 1.4, go * .92) + V((0, -2 * go, 0)), .3 * (1 - .7 * go), .3, (0, 1, .1), 'letter_dim')
    return frames('a characteristic, clean', 9, build)


# ------------------------------------------------------------------ Concealed World: the monastery

@concealment
def world_opens():
    """Concealed World: round whoever is pulled in the walls of a monastery draw themselves, line by line. Frames 0 to 8, 5 blocks wide."""
    def build(m, f):
        t = f / 8
        for i in range(10):
            a = i / 10
            up = ease(.05 + .04 * i, .45 + .05 * i, t)
            with m.turned(front_to(tuple(polar(a, 38)), polar(a, -1))):
                h = 56 * up + .4
                sketch_line(m, f'l{i}', (-11, 0, 0), (-11, h, 0), 0, .9, seed=i, parts=4)
                sketch_line(m, f'r{i}', (11, 0, 0), (11, h, 0), 0, .9, seed=20 + i, parts=4)
                for s in (-1, 1):
                    sketch_line(m, f'a{i}{s}', (s * 11, h * .72, 0), (0, h * .98 + .1, 0), 0, .9, seed=40 + i + s, parts=3)
                m.panel(f'p{i}', (0, h * .36, .5), (0, 1, 0), (0, 0, -1), 21, h * .72, 'pencil', 'pencil_soft')
        crescent(m, 'm', (0, 70 * ease(.4, 1, t) + 2, 0), 9, 6, 'crimson_glow', 'crimson_light', 1, up=(-1, .2, 0), span=.6, n=12)
    return frames('a world is drawn', 9, build)


def _wall(m, name, x0, x1, h, z, deep=5.0, windows=0, broken=0.0, seed=0, look='@monastery_wall'):
    """A piece of old wall with buttresses; its top is worn."""
    w = x1 - x0
    m.panel(name + 'f', ((x0 + x1) / 2, h / 2, z - deep / 2), (0, 1, 0), (0, 0, -1), w, h, look, None)
    m.panel(name + 'b', ((x0 + x1) / 2, h / 2, z + deep / 2), (0, 1, 0), (0, 0, 1), w, h, look, None)
    m.brick(name + 'c', (x0 + .1, 0, z - deep / 2 + .2), (x1 - .1, h - .1, z + deep / 2 - .2), 'stone_dark')
    rnd = np.random.RandomState(seed)
    n = max(2, int(w / 9))
    for i in range(n):
        a = x0 + w * i / n
        up = 3.5 * (i % 2) + 5 * broken * rnd.rand()
        m.brick(f'{name}t{i}', (a, h - 1, z - deep / 2 - .5), (a + w / n - 1.2, h + 1.5 + up, z + deep / 2 + .5), 'stone')
    for x in (x0, x1):
        m.brick(f'{name}p{x:.0f}', (x - 2.6, 0, z - deep / 2 - 2.6), (x + 2.6, h * .82, z + deep / 2 + 2.6), 'stone')
        m.brick(f'{name}q{x:.0f}', (x - 1.8, h * .82, z - deep / 2 - 1.6), (x + 1.8, h * .82 + 3.2, z + deep / 2 + 1.6), 'stone_pale')


def _spire(m, name, c, w, h, steps=7, look='roof'):
    """A steep roof over a square of half width w."""
    x, y, z = c
    for i in range(steps):
        a, b = i / steps, (i + 1) / steps
        r = w * (1 - a) ** .85 + .25
        m.brick(f'{name}{i}', (x - r, y + h * a, z - r), (x + r, y + h * b + .3, z + r), look)
    m.slab(name + 'x', (x, y + h, z), (x, y + h + 8, z), .7, .7, (0, 0, -1), 'iron')
    crescent(m, name + 'm', (x, y + h + 10, z), 2.4, 1.3, 'iron', 'silver', .7, up=(-1, .2, 0), span=.56, n=7)


def _pointed(m, name, c, w, h, look='void', frame_='stone_pale', deep=1.0, light=None, normal=(0, 0, -1)):
    """A window or a door with a pointed top; c: the middle of its sill."""
    with m.turned(front_to(tuple(c), normal)):
        m.panel(name + 'g', (0, h * .36, 0), (0, 1, 0), (0, 0, -1), w, h * .72, light or look)
        for i in range(4):
            a = i / 4
            r = w / 2 * (1 - a ** 1.5)
            m.slab(f'{name}t{i}', (-r, h * (.72 + .28 * (a + .125)), 0), (r, h * (.72 + .28 * (a + .125)), 0), h * .075, .3, (0, 0, -1), light or look)
        for s in (-1, 1):
            m.slab(f'{name}s{s}', (s * w * .53, 0, 0), (s * w * .53, h * .72, 0), w * .13, deep, (0, 0, -1), frame_)
            m.slab(f'{name}u{s}', (s * w * .53, h * .71, 0), (0, h * 1.03, 0), w * .13, deep, (0, 0, -1), frame_)


@concealment
def monastery_gate():
    """The gate of the monastery: two towers, a pointed arch, one wing of the door ajar, a crescent over it. 6 blocks wide."""
    m = Thing('the gate of a monastery')
    _gate(m)
    return m


def _gate(m):
    for s in (-1, 1):
        m.brick(f't{s}', (s * 38 - 11, 0, -10), (s * 38 + 11, 74, 10), 'stone')
        m.brick(f'u{s}', (s * 38 - 12.5, 66, -11.5), (s * 38 + 12.5, 72, 11.5), 'stone_dark')
        _spire(m, f's{s}', (s * 38, 74, 0), 12, 34)
        for q in range(2):
            _pointed(m, f'w{s}{q}', (s * 38, 18 + q * 26, -10.4), 6, 15, light='crimson_deep' if (s > 0) == (q > 0) else None)
        m.brick(f'j{s}', (s * 23 - 4.4, 0, -6), (s * 23 + 4.4, 40, 6), 'stone_pale')
    n = 9
    for i in range(n):                                                 # the arch
        a, b = i / n * 2 - 1, (i + 1) / n * 2 - 1
        g = lambda u: 40 + 20 * (1 - abs(u) ** 1.7)
        m.slab(f'a{i}', (a * 25, g(a), 0), (b * 25, g(b), 0), 7, 12, (0, 0, -1), 'stone_pale', ext=1)
        m.brick(f'o{i}', (a * 27, max(g(a), g(b)) + 2, -4), (b * 27, 66, 4), 'stone')
    m.panel('v', (0, 25, 4), (0, 1, 0), (0, 0, -1), 40, 52, 'void', 'void')
    for s, turn_ in ((-1, 0), (1, 42)):
        with m.turned(place((s * 19.5, 0, 0), y=turn_)):
            m.panel(f'd{s}', (-s * 9.7, 21, 0), (0, 1, 0), (0, 0, -1), 19.4, 42, ('@door_monastery', 0, 0, 1, 1) if s < 0 else ('@door_monastery', 1, 0, 0, 1), '@door_monastery', 1.6, 'wood_dark')
    m.panel('r', (0, 64, -7.2), (0, 1, 0), (0, 0, -1), 13, 13, '@rose_window')
    for i in range(3):
        m.brick(f'e{i}', (-26 - i * 5, -.2 - i * .2, -10 - i * 6), (26 + i * 5, 2.4 - i * .8, -4), 'stone_dark')


@concealment
def monastery_tower():
    """The bell tower: 9 blocks high, crooked windows, a bell that nobody rings."""
    m = Thing('a bell tower')
    _tower(m)
    return m


def _tower(m):
    for i, (w, y0, y1) in enumerate(((17, 0, 40), (15.5, 40, 84), (14, 84, 104))):
        m.brick(f'b{i}', (-w, y0, -w), (w, y1, w), 'stone' if i % 2 else 'stone_dark')
        m.brick(f'r{i}', (-w - 1.6, y1 - 2.4, -w - 1.6), (w + 1.6, y1 + 1.4, w + 1.6), 'stone_pale')
    for d, y in ((0, 14), (1, 50), (0, 56), (2, 22), (3, 60)):
        n = polar(d / 4, 1)
        _pointed(m, f'w{d}{y}', tuple(n * (17.3 if y < 40 else 15.8) + V((0, y, 0))), 7, 18, light='crimson_deep' if y in (50, 22) else None, normal=n)
    for s in (-1, 1):
        for q in (-1, 1):
            m.brick(f'c{s}{q}', (s * 11.5 - 2, 104, q * 11.5 - 2), (s * 11.5 + 2, 126, q * 11.5 + 2), 'stone_pale')
    m.brick('t', (-15, 126, -15), (15, 129.5, 15), 'stone_dark')
    lathe(m, 'g', [(1.6, 124), (4, 122.6), (4.8, 118), (5.6, 113), (7.4, 110)], 'iron', 12, back='void')
    m.limb('k', [(0, 118, 0), (.8, 108.6, 0)], .5, 1.1, 'iron', 5, n=1)
    _spire(m, 's', (0, 129.5, 0), 16, 44, 8)


@concealment
def monastery_hall():
    """The nave of the monastery: a long house with a rose window, high pointed windows, a steep roof with holes. 7 blocks wide and 10 long, its front to the front."""
    m = Thing('the nave of a monastery')
    _hall(m)
    return m


def _hall(m):
    for s in (-1, 1):
        with m.turned(place((s * 40, 0, 0), y=-90 * s)):
            m.panel(f'w{s}', (0, 30, 0), (0, 1, 0), (0, 0, -1), 160, 60, '@monastery_wall', None)
            for i in range(5):
                x = -64 + i * 32
                m.brick(f'b{s}{i}', (x - 3.4, 0, -8), (x + 3.4, 44, 1), 'stone')
                m.brick(f'c{s}{i}', (x - 2.6, 44, -4.6), (x + 2.6, 54, 1), 'stone_pale')
            for i in range(4):
                _pointed(m, f'o{s}{i}', (-48 + i * 32, 12, -.6), 12, 34, light='crimson_deep' if (i + s) % 3 == 0 else None)
    m.brick('i', (-39.4, 0, -79.4), (39.4, 59, 79.4), 'stone_dark')
    for i in range(8):                                                 # the gables and the roof
        a, b = i / 8, (i + 1) / 8
        w = 40 * (1 - a)
        for s in (-1, 1):
            m.brick(f'g{i}{s}', (-w, 60 + 46 * a, s * 80 - 2.5), (w, 60 + 46 * b, s * 80 + 2.5), 'stone')
            for q in range(5):
                if (i * 5 + q * 3 + s) % 11 == 0:                      # a hole in the roof
                    continue
                z0 = -78 + q * 31.2
                p, r = V((s * 43 * (1 - a) + s * 1, 60 + 47 * a - 1, z0)), V((s * 43 * (1 - b) + s * 1, 60 + 47 * b - 1, z0))
                m.brick(f'r{i}{s}{q}', (min(p[0], r[0]) - .8, p[1], z0), (max(p[0], r[0]) + .8, r[1] + .8, z0 + 31), 'roof')
    m.panel('n', (0, 60, -82.8), (0, 1, 0), (0, 0, -1), 34, 34, '@rose_window')
    m.loop('l', (0, 60, -83), 18, 3, 'stone_pale', deep=2, segs=20)
    _pointed(m, 'd', (0, 2, -80.6), 20, 36, frame_='stone_pale', deep=3)
    m.panel('k', (0, 15, -81.4), (0, 1, 0), (0, 0, -1), 18, 26, '@door_monastery')
    for s in (-1, 1):
        m.brick(f'q{s}', (s * 40 - 6, 0, -86), (s * 40 + 6, 78, -76), 'stone')
        _spire(m, f'y{s}', (s * 40, 78, -81), 7, 22, 5)


@concealment
def monastery_wall_piece():
    """A piece of the wall round the yard, 4 blocks long, its top worn away."""
    m = Thing('a wall of the monastery')
    _wall_piece(m)
    return m


def _wall_piece(m):
    _wall(m, 'w', -32, 32, 38, 0, broken=1, seed=3)


@concealment
def monastery_cloister():
    """A piece of the cloister: three pointed arches on thin pillars, a tiled roof that leans on nothing. 5 blocks long."""
    m = Thing('a cloister')
    _cloister(m)
    return m


def _cloister(m):
    for i in range(4):
        x = -39 + i * 26
        with m.turned(place((x, 0, 0))):
            lathe(m, f'p{i}', [(3.6, 27), (2.3, 24.5), (1.9, 20), (1.9, 6), (2.6, 4), (3.8, 2)], 'stone_pale', 8)
        m.brick(f'q{i}', (x - 4, 0, -4), (x + 4, 2.2, 4), 'stone')
        m.brick(f'c{i}', (x - 4, 27, -4), (x + 4, 29.4, 4), 'stone')
    for i in range(3):
        c = -26 + i * 26
        for q in range(8):                                             # a pointed arch between two pillars
            a, b = q / 8 * 2 - 1, (q + 1) / 8 * 2 - 1
            g = lambda u: 29 + 13 * (1 - abs(u) ** 1.6)
            m.slab(f'a{i}{q}', (c + a * 11, g(a), 0), (c + b * 11, g(b), 0), 3.2, 5, (0, 0, -1), 'stone_pale', ext=.6)
            m.brick(f'o{i}{q}', (c + min(a, b) * 13, max(g(a), g(b)) + 1, -2), (c + max(a, b) * 13, 47, 2), 'stone')
    m.brick('l', (-43, 47, -3.4), (43, 49.4, 3.4), 'stone_dark')
    for q in range(5):
        m.brick(f'r{q}', (-44, 49 + q * 3, -5 + q * 5.4), (44, 51.6 + q * 3, 1.4 + q * 5.4), 'roof')
    m.brick('f', (-43, -.4, -6), (43, .6, 26), 'stone_dark')


@concealment
def monastery_tree():
    """The dead tree in the yard: bare black branches like hands, one crow of shadow on it. 5 blocks high."""
    m = Thing('a dead tree')
    _tree(m)
    return m


def _tree(m):
    rnd = np.random.RandomState(12)
    trunk = through([(0, -2, 0), (2, 12, 1), (-1, 26, 0), (2, 40, -2)], 6)
    m.tube('t', trunk, lambda q: 5.4 * (1 - q) + 2.0, 'bark', 9)
    for i in range(6):
        a = i / 6
        m.limb(f'r{i}', [polar(a, 3, 3), polar(a + .03, 9, 1.4), polar(a, 15, -1)], 2.2, .4, 'bark', 6, n=3)
    n = 0
    for i in range(9):
        root = trunk[2 + i % 5]
        a = i * .382
        p1 = root + polar(a, 9 + 4 * rnd.rand(), 9 + 4 * rnd.rand())
        p2 = p1 + polar(a + .12 * (rnd.rand() - .5), 9, 5 + 7 * rnd.rand())
        m.limb(f'b{i}', through([root, p1, p2], 4), 1.9, .5, 'bark', 6, n=4)
        for q in range(3):
            d = polar(a + .16 * (q - 1), 1, .2 + .5 * rnd.rand())
            m.limb(f'c{n}', [p1 if q == 0 else p2, (p1 if q == 0 else p2) + d * 6 + V((0, 1.5, 0)), (p1 if q == 0 else p2) + d * 12], .6, .12, 'bark', 4, n=2)
            n += 1
    ball(m, 'k', (12, 40, -6), 2.0, 'shadow', 7, 4)
    m.fang('kb', (12, 40.4, -8), (0, -.2, -1), 1.8, .8, 'bone_black', parts=1)
    m.stud('ke', (12.8, 40.8, -7.4), .3, 'crimson_light')
    m.fang('kt', (12, 39.4, -4.6), (0, -.4, 1), 5, 2.2, 'shadow', thick=.4)


@concealment
def monastery_well():
    """The well in the yard, and in its black water the reflection of the crimson moon: the way out. Frames shine."""
    return frames('the well in the yard', 4, lambda m, f: _well(m, f / 4 * TAU))


def _well(m, t=0.0):
    for i in range(14):
        a = i / 14
        with m.turned(front_to(tuple(polar(a, 11)), polar(a, 1))):
            for q in range(3):
                m.brick(f's{i}{q}', (-2.7 + .2 * (q % 2), q * 4.0, -2.4), (2.5, q * 4.0 + 3.8, 2.0), 'stone' if (i + q) % 3 else 'stone_pale')
    m.panel('w', (0, 8.4, 0), (0, 0, -1), (0, 1, 0), 18, 18, '@well_moon')
    m.panel('g', (0, 12.6 + .3 * math.sin(t), 0), (0, 0, -1), (0, 1, 0), 30, 30, '@moon_glow', '@moon_glow')
    for s in (-1, 1):
        m.brick(f'p{s}', (s * 12 - 1.1, 0, -1.1), (s * 12 + 1.1, 32, 1.1), 'wood_dark')
    m.limb('b', [(-14, 29, 0), (14, 29, 0)], 1.0, 1.0, 'wood_dark', 6, n=1)
    m.limb('r', [(0, 29, 0), (0, 18 + .4 * math.sin(t), 0)], .3, .3, 'leather', 4, n=1)
    m.brick('k', (-2, 14 + .4 * math.sin(t), -2), (2, 18 + .4 * math.sin(t), 2), 'wood_grey')
    for i in range(5):
        for s in (-1, 1):
            m.brick(f'h{i}{s}', (min(s * (15 - i * 3), s * (12 - i * 3)), 31 + i * 2.0, -7), (max(s * (15 - i * 3), s * (12 - i * 3)), 33 + i * 2.0, 7), 'roof')



@concealment
def monastery_grave():
    """A row of old graves by the wall, no names on them."""
    m = Thing('graves without names')
    _grave(m)
    return m


def _grave(m):
    for i in range(3):
        with m.turned(place(((i - 1) * 20, 0, 2 * math.sin(i * 2)), z=(-6, 3, 9)[i], x=(4, -7, 2)[i])):
            h = (15, 19, 13)[i]
            m.brick(f's{i}', (-5, -2, -1.6), (5, h, 1.6), 'stone')
            m.brick(f't{i}', (-3.4, h, -1.5), (3.4, h + 1.8, 1.5), 'stone')
            m.panel(f'c{i}', (0, h * .6, -1.75), (0, 1, 0), (0, 0, -1), 6, 6, f'@symbol_{i * 4 + 1}')
        m.brick(f'e{i}', ((i - 1) * 20 - 6, 0, -20), ((i - 1) * 20 + 6, 1.8, -3), 'earth_dark')


@concealment
def monastery():
    """The whole monastery of the Concealed World, true size, 22 by 26 blocks: gate, yard with well and tree, graves, cloister, nave, bell tower. Its floor is at the pivot's height; hang night/night_moon over it."""
    m = Thing('a monastery at night')
    m.brick('floor', (-170, -3, -170), (170, -.2, 190), 'stone_dark')
    rnd = np.random.RandomState(2)
    for i in range(46):                                                # slabs of the yard
        x, z, w, d = -150 + 300 * rnd.rand(), -145 + 130 * rnd.rand(), 6 + 9 * rnd.rand(), 6 + 9 * rnd.rand()
        m.brick(f'y{i}', (x - w, -.3, z - d), (x + w, .15 + .5 * rnd.rand(), z + d), ('stone', 'stone_pale', 'moss')[i % 3])
    for fn, at, yaw in ((_gate, (0, 0, -158), 0), (_hall, (0, 0, 96), 0), (_tower, (96, 0, 34), 0), (_well, (-52, 0, -56), 20), (_tree, (62, 0, -78), 40), (_grave, (-120, 0, 30), 90), (_cloister, (-112, 0, -56), 90), (_cloister, (122, 0, -56), -90)):
        with m.turned(place(at, y=yaw)):
            fn(m)
    for i, (x, z, yaw) in enumerate(((-86, -158, 0), (-138, -158, 0), (86, -158, 0), (138, -158, 0), (-168, -126, 90), (-168, 36, 90), (-168, 100, 90), (168, -126, 90), (168, 100, 90), (168, 36, 90))):
        with m.turned(place((x, 0, z), y=yaw)):
            _wall_piece(m)
    return m


# ------------------------------------------------------------------ Symbols of Concealment and Terror

def _symbol(m, name, i, c, s, normal=(0, 0, -1), up=(0, 1, 0), glow=True):
    """Sign number i, s blocks of 1/16 high: solid enough to be seen from the side, a red haze behind it."""
    n = unit(normal)
    m.panel(name, c, up, n, s, s, f'@symbol_{i % GLYPHS}', f'@symbol_{i % GLYPHS}')
    m.panel(name + 'b', V(c, float) - n * s * .06, up, n, s, s, f'@symbol_{i % GLYPHS}', f'@symbol_{i % GLYPHS}')
    if glow:
        m.panel(name + 'g', V(c, float) - n * s * .1, up, n, s * 1.5, s * 1.5, '@moon_glow', '@moon_glow')


for _i in range(GLYPHS):
    def _sign(i=_i):
        m = Thing(f'crimson sign {i}')
        _symbol(m, 's', i, (0, 8, 0), 15)
        return m
    add(concealment, f'symbol_{_i}', _sign, f'Crimson sign number {_i} of {GLYPHS}, 1 block high, to be strewn through the dark: turn it slowly or toward whoever looks.')


@concealment
def symbols_cloud():
    """You as signs: about forty crimson signs in a ball of darkness 6 blocks wide. Scale it up, turn it, put one in another. Frames drift."""
    def build(m, f):
        t = f / 4 * TAU
        ball(m, 'd', (0, 0, 0), 26, 'shadow_veil', 12, 6)
        for i in range(40):
            y = 1 - 2 * (i + .5) / 40
            a = i * 2.39996
            d = V((math.cos(a) * math.sqrt(1 - y * y), y, math.sin(a) * math.sqrt(1 - y * y)))
            r = 30 + 14 * math.sin(i * 1.7) + 1.5 * math.sin(t + i)
            up = unit(V((.25 * math.sin(i * 3), 1, .2)) - d * y)
            _symbol(m, f's{i}', i, d * r, 7 + 5 * ((i * 5) % 7) / 7, d, up, i % 3 == 0)
    return frames('signs in the dark', 4, build)


@concealment
def symbols_gather():
    """At the end the signs come together where you choose to stand and become you. Frames 0 to 8; backward: you fall apart into signs. Worn."""
    def build(m, f):
        t = ease(0, 1, f / 8)
        rnd = np.random.RandomState(7)
        for i in range(30):
            part = list(PERSON.values())[i % 6]
            lo, hi = V(part[0], float), V(part[1], float)
            home = lo + (hi - lo) * rnd.rand(3)
            home[2] = (lo[2] - .5) if i % 2 else (hi[2] + .5)
            d = unit(rnd.rand(3) * 2 - 1)
            far = V((0, 18, 0)) + d * V((34, 26, 34)) * (.6 + .5 * rnd.rand())
            n = unit(lerp(d, V((0, 0, -1 if i % 2 else 1)), t))
            up = unit(V((0, 1, 0)) - n * n[1] * .98)
            _symbol(m, f's{i}', i, lerp(far, home, t), 9 - 4.6 * t, n, up, False)
    return frames('the signs become somebody', 9, build)


@concealment
@looks('gs')
def symbols_ground():
    """A ring of the signs on the ground, 6 blocks wide: where they begin, and where they end."""
    m = Thing('a ring of crimson signs')
    m.flat('r', '@symbols_ring', 96, .12)
    m.flat('d', '@dark_glow', 108, .08)
    return m


# ------------------------------------------------------------------ Tenebrous Heaven

@concealment
def heaven_gate():
    """Any dark doorway leads into the Tenebrous Heaven for whoever is invited: a tall black arch of night with stars like dust, crimson light on its step. Frames 0 to 4 it opens, 5 to 8 it stands and glides."""
    def build(m, f):
        o = ease(0, 1, min(f, 4) / 4)
        t = f / 4 * TAU
        w, h = 11 * o + .3, 44
        m.panel('v', (0, h * .4, .6), (0, 1, 0), (0, 0, -1), 2 * w, h * .8, '@dark', '@dark')
        for i in range(5):
            a = i / 5
            r = w * (1 - (a + .1) ** 1.7)
            m.slab(f't{i}', (-r, h * (.8 + .2 * (a + .1)), .6), (r, h * (.8 + .2 * (a + .1)), .6), h * .045, .3, (0, 0, -1), 'void')
        for s in (-1, 1):
            pts = through([(s * (w + 1.4), 0, 0), (s * (w + 1.6), h * .45, 0), (s * (w + 1.0), h * .8, 0), (0, h * 1.06, 0)], 8)
            m.tube(f'f{s}', pts, lambda q: 1.8 * (1 - q * .5), 'gown', 7)
            m.tube(f'e{s}', [p + V((-s * 1.3, -.6, -1.2)) for p in pts], .35, 'crimson_glow', 4)
            for i in range(6):
                p = pts[i + 1]
                m.ray(f'r{s}{i}', p, p + V((s * (7 + 2 * math.sin(t + i * 2)), 3 + i, 1.5)), 3.4, 'shadow_thin', .5, parts=2)
        for i in range(12):
            m.stud(f's{i}', (w * .85 * math.sin(i * 2.4), 6 + 32 * ((i * 5) % 12) / 12, -.2), .3 + .22 * math.sin(t + i * 1.7) ** 2, 'letter')
        crescent(m, 'c', (0, h * 1.06 + 5, 0), 4.4, 2.6, 'crimson_glow', 'crimson_light', 1.0, up=(-1, .2, 0), span=.58, n=10)
        for i in range(3):
            m.brick(f'q{i}', (-w - 3 - i * 2, -.2 - .8 * i, -3 - i * 3.4), (w + 3 + i * 2, .8 - .8 * i, 2), 'bone_black')
        m.flat('g', '@moon_glow', 40 * o + 1, .95 )
    return frames('a dark doorway', 9, build)


@concealment
def heaven_palace():
    """The Tenebrous Heaven from afar: a black palace of thin towers on a rock that floats in nothing, the crimson moon behind it. 12 blocks wide; hang it large in the sky of your Kingdom."""
    m = Thing('the Tenebrous Heaven')
    m.panel('m', (0, 74, 34), (0, 1, 0), (0, 0, -1), 124, 124, '@moon', '@moon')
    m.panel('g', (0, 74, 36), (0, 1, 0), (0, 0, -1), 230, 230, '@moon_glow', '@moon_glow')
    rnd = np.random.RandomState(21)
    for i, (x, z, w, h) in enumerate(((0, 0, 14, 62), (-24, 4, 9, 44), (25, 2, 10, 50), (-42, 8, 7, 30), (44, 9, 7, 34), (-12, -12, 7, 34), (13, -13, 7, 30), (-60, 12, 5, 18), (61, 13, 5, 20))):
        m.brick(f't{i}', (x - w, 0, z - w), (x + w, h, z + w), 'gown')
        m.brick(f'u{i}', (x - w - 1.5, h - 4, z - w - 1.5), (x + w + 1.5, h, z + w + 1.5), 'bone_black')
        steps = 7
        for q in range(steps):
            r = w * (1 - q / steps) ** .8 + .3
            m.brick(f's{i}{q}', (x - r, h + q * w * .55, z - r), (x + r, h + (q + 1) * w * .55 + .2, z + r), 'shadow_edge')
        for q in range(max(1, int(h / 16))):
            _pointed(m, f'w{i}{q}', (x + (3 if q % 2 else -3) * w / 14, 8 + q * 15, z - w - .4), w * .34, w * .9, frame_='bone_black', deep=.6, light='crimson_glow' if (i + q) % 3 == 0 else 'crimson_deep')
    for i in range(6):                                                 # bridges and arches between the towers
        x0, x1 = ((-24, 0), (0, 25), (-42, -24), (25, 44), (-60, -42), (44, 61))[i]
        y = (30, 34, 22, 26, 12, 13)[i]
        m.arch(f'b{i}', through([(x0, y - 6, 4), ((x0 + x1) / 2, y + 4, 4), (x1, y - 6, 4)], 6), 3, 6, 'bone_black')
    for i in range(16):                                                # the rock it stands on
        a, r = i * 2.39996, 14 + 56 * math.sqrt(i / 16)
        x, z = r * math.cos(a), 4 + r * .3 * math.sin(a)
        m.fang(f'r{i}', (x, 1, z), (-x * .006, -1, 0), 50 - r * .5 + 12 * rnd.rand(), 26, 'stone_dark', parts=3)
    for i in range(24):
        m.stud(f'k{i}', (150 * (rnd.rand() - .5), 130 * rnd.rand(), -20 + 30 * rnd.rand()), .5 + .7 * rnd.rand(), 'letter')
    return m


@concealment
def heaven_throne():
    """The throne in the middle of the Tenebrous Heaven: black bone with a high back of crescents, a cushion of night, moonflowers at its feet. 4 blocks high."""
    m = Thing('a throne under the night')
    for i in range(3):
        m.brick(f'a{i}', (-22 + i * 4, i * 3 - .5, -22 + i * 6), (22 - i * 4, i * 3 + 3, 16), 'bone_black' if i % 2 else 'stone_dark')
    m.brick('s', (-9, 9, -6), (9, 19, 9), 'bone_black')
    m.brick('c', (-8.4, 19, -6.6), (8.4, 21, 7), 'gown')
    for i in range(5):
        x = (i - 2) * 4.2
        h = 62 - abs(i - 2) * 9
        m.limb(f'b{i}', through([(x, 18, 8), (x * 1.1, h * .6, 10), (x * 1.5, h, 9)], 4), 2.0, .5, 'bone_black', 6, n=4)
    m.panel('v', (0, 38, 8.4), (0, 1, .06), (0, 0, -1), 17, 38, 'gown', 'gown')
    crescent(m, 'm', (0, 56, 7), 9, 5, 'crimson_glow', 'crimson_light', 1.6, up=(0, -1, 0), span=.56, n=14)
    eye(m, 'e', (0, 57, 5.6), 8, .55, h=4.6, iris='@iris_red', cols=9, lashes=0, brow=.7)
    for s in (-1, 1):
        m.limb(f'r{s}', through([(s * 9.4, 18, 7), (s * 10.6, 27, 4), (s * 10.6, 28, -7)], 5), 1.7, 1.2, 'bone_black', 6, n=4)
        crescent(m, f'h{s}', (s * 10.6, 28, -8), 2.6, 1.5, 'silver', 'letter', .7, normal=(s, 0, 0), up=(0, 0, 1), span=.56, n=8)
        for i in range(5):
            p = V((s * (12 + 2.2 * i), 6.2 - 3 * (i > 2), -4 - 3.4 * i))
            top = p + V((s * .8, 6 + 2 * math.sin(i * 2), -.6))
            m.limb(f'l{s}{i}', [p, top], .35, .25, 'stem', 4, n=2)
            m.petals(f'p{s}{i}', top, unit(V((s * .3, 1, -.6))), 3.6, 5, '@lily_petal', .55, cup=.25, parts=1, seed=i)
    return m


@concealment
def heaven_seal():
    """Thrown into the Heaven and kept there: three black rings with crimson signs turn round somebody, a crescent lock over them. Worn. Frames glide."""
    def build(m, f):
        a0 = f / 4 / 6
        for q in range(3):
            y, r = 7 + q * 11, 13 + 2 * (q % 2)
            tilt = ((.1, 1, .06), (-.08, 1, .1), (.05, 1, -.12))[q]
            m.ring_of(f'r{q}', (0, y, 0), r, 3.6, .8, 'shadow', 24, tilt)
            for i in range(6):
                p = polar(i / 6 + a0 * (1 if q % 2 else -1) + q * .05, r + .9, y)
                n = polar(i / 6 + a0 * (1 if q % 2 else -1) + q * .05, 1)
                m.panel(f's{q}{i}', p, (0, 1, 0), n, 4.2, 4.2, f'@symbol_{(q * 5 + i) % GLYPHS}', None)
        crescent(m, 'c', (0, 41, 0), 5.4, 3, 'crimson_glow', 'crimson_light', 1.4, up=(0, -1, 0), span=.6, n=12)
        m.stud('k', (0, 37.4, 0), 1.6, 'shadow')
    return frames('kept in the Tenebrous Heaven', 4, build)
