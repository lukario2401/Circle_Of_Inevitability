"""Shelf 'poems': key 2. The crimson words that cut, the verses that float round you, and what each poem does to those who hear it.

A new poem: one line in pictures.VERSES makes its verse, and poem_<name> comes by itself."""
import math

import numpy as np

from common import crescent, drops, ghost, rays, scatter, shards, splash, verse
from kit import CRIMSON, TAU, Thing, V, add, ball, ease, frames, front_to, lathe, lerp, lid, place, polar, pose, shelf, states, through, unit  # noqa: F401
import textures  # noqa: F401  (first: the pictures need it)
from letters import LETTERS
from pictures import VERSES

poems = shelf('poems')

WORDS = ('oh', 'the', 'threat', 'of', 'horror', 'hope', 'crimson', 'cries')


# ------------------------------------------------------------------ Crimson Cry

for _w in WORDS:
    def _word(w=_w):
        def build(m, f):
            t = f / 4 * TAU
            long = (sum(len(LETTERS[c].split()[0]) + 1 for c in w.upper()) - 1) * .8
            m.words('w', w.upper(), (0, 8, 0), 6.4, 'crimson_light', 1.1, both=True, back='crimson_light')
            for s in (-1, 1):                                          # it flies like a thrown knife: a blade under it, two edges before it
                m.ray(f'b{s}', (0, 3.6, -.6), (s * (long / 2 + 5), 3.9, .6), 1.6, 'crimson_glow', .5, parts=3)
                m.ray(f'e{s}', (s * (long / 2 + 1.2), 12.4, .2), (s * (long / 2 + 2.6), 3.6, -4.6), .9, 'crimson_light', .5, (s, 0, 0), parts=2)
            n = max(3, len(w))
            for i in range(n):
                x = (i - (n - 1) / 2) * long / n
                k = 8 + 2.4 * math.sin(t + i * 2)
                m.ray(f'r{i}', (x, 8 + 2.2 * math.sin(i * 3), .8), (x * 1.1, 8 + 2.6 * math.sin(i * 3 + t * .5), k), 2.0, 'crimson_thin' if i % 2 else 'shadow_thin', .3, (0, 1, 0), parts=2)
        return frames(f'a word of the Crimson Cry: {w}', 4, build)
    add(poems, 'word_' + _w, _word, f'Crimson Cry: the word "{_w}" in crimson letters, flying to the front; it can be read from both sides. Frames glide.')


@poems
def word_hits():
    """A crimson word cuts somebody: two crossed slashes, the letters burst. Frames 0 to 5 at the breast."""
    def build(m, f):
        t = f / 5
        k = math.sin(math.pi * min(1, .3 + t * .7))
        for s in (-1, 1):
            crescent(m, f'c{s}', (0, -5, -1 - s), 11 + 2 * t, 2.6 * k + .1, 'crimson_glow', 'crimson_light', .7, up=(s * .8, 1, 0), span=.34, n=8, edge_w=.3)
        shards(m, 's', 16, (0, 2, 0), 2, 14, ('crimson_light', 'crimson_glow', 'shadow'), t, (.8, 2.2), 5)
    return frames('a crimson word cuts', 6, build)


@poems
def cry_begins():
    """At your mouth as the first word leaves it: a crimson breath that opens to the front. Frames 0 to 4."""
    def build(m, f):
        t = f / 4
        k = math.sin(math.pi * min(1, .2 + t * .8))
        for i in range(12):
            a = i / 12 * TAU
            d = V((math.sin(a), math.cos(a), 0))
            m.ray(f'r{i}', d * 1.2, d * (3 + 5 * t) + V((0, 0, -4 - 9 * t)), 1.4 * k, 'crimson_glow' if i % 2 else 'shadow_edge', .4, parts=2)
        m.ring_of('o', (0, 0, -2 - 6 * t), 1.6 + 4.5 * t, .5 * k + .05, .5 * k + .05, 'crimson_light', 16, (0, 0, 1))
    return frames('a cry', 5, build)


@poems
def cry_for_all():
    """Sequence 0: the last word strikes everybody at once: a crimson ring of splinters that runs along the ground. 3 blocks from the middle, the game plays it larger. Frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        m.ring_of('r', (0, 5, 0), 48, 1.6, .7, 'crimson_light', 40)
        for i in range(40):
            p = polar(i / 40, 48, 5)
            k = 5 + 2.6 * math.sin(t + i * 1.9)
            m.ray(f's{i}', p, polar(i / 40 + .006, 48 - 9, 5 + k), 2.4, 'crimson_glow' if i % 3 else 'shadow_edge', .5, polar(i / 40, 1), parts=2)
    return frames('the last word', 4, build)


# ------------------------------------------------------------------ the verses

_RINGS = ((26.5, 13.5, 6), (18.5, 16.5, -5), (10.5, 15.0, 7), (34.5, 11.5, -6))  # one ring for each line: height, radius, tilt

for _poem in VERSES:
    def _verses(poem=_poem):
        def build(m, f):
            for i in range(f + 1):
                y, r, tilt = _RINGS[i]
                verse(m, f'v{i}', poem, i % 2, r, y, 4.0, 16, .13 * i + .5, tilt)
        return states(f'the verses of {poem}', 4, build)
    add(poems, 'poem_' + _poem, _verses, f'The verses of {_poem.replace("_", " ").title()} round whoever recites it, in silver letters. Frame n: n + 1 lines are spoken. Let it turn.')


@poems
def letters_fall():
    """You stop reciting: the silver letters lose hold of each other and fall. Frames 0 to 6 round you."""
    def build(m, f):
        t = f / 6
        rnd = np.random.RandomState(12)
        word = 'EVERNIGHT THE CRIMSON REIGNS'.replace(' ', '')
        for i in range(24):
            a = i / 24
            r = 14 + 2.5 * rnd.rand() + 4 * t
            y = 27 - 9 * (i % 3) + rnd.rand() * 2 - 26 * t * t * (.7 + .5 * rnd.rand())
            spin = 44 * t * (1 if rnd.rand() > .5 else -1)
            with m.turned(front_to(tuple(polar(a, r, max(.4, y))), polar(a, 1)) @ place((0, 0, 0), z=spin)):
                m.words(f'l{i}', word[i], (0, 0, 0), 2.6 * (1 - .75 * t), 'letter' if i % 4 else 'letter_dim', .35)
    return frames('the letters fall', 7, build)


WAVES = {'tranquilize': 'calm', 'lullaby': 'calm', 'pacify': 'calm', 'the_threat_of_horror': 'horror', 'agitate': 'horror', 'elegy': 'death', 'evensong': 'dusk'}
_LIGHT = {'calm': ('letter_thin', 'silver_thin'), 'horror': ('crimson_light', 'crimson_thin'), 'death': ('soul_dim', 'shadow_thin'), 'dusk': ('dusk', 'dusk_thin')}
_SAYS = {'calm': 'What brings peace: water under the moon', 'horror': 'What frightens: crimson teeth', 'death': 'Grave mist with cold lights in it', 'dusk': 'The last light of the evening'}

for _poem, _kind in [*WAVES.items(), *((k, k) for k in _SAYS)]:           # the seven poems, and the same four waves without words
    def _line(poem=_poem, kind=_kind):
        def build(m, f):
            t = f / 7
            k = min(1, .25 + t * 2.2) * (1 - .55 * max(0, t - .55) / .45)
            r, h, n = 9 + 39 * t, 5.2 * k, 24
            for i in range(n):                                        # the surf, leaning outward; four times round
                a = (i + .5) / n
                out, wide = polar(a, 1), 2 * r * math.tan(math.pi / n) * 1.01
                u = (i % 6) / 6
                up = unit(V((0, 1, 0)) + out * .35)
                m.panel(f'w{i}', polar(a, r) + up * h / 2, up, out, wide * 1.02, h, (f'@surf_{kind}', u, 0, u + 1 / 6, 1), (f'@surf_{kind}', u + 1 / 6, 0, u, 1))
            m.ring_of('a', (0, .15, 0), r * 1.004, .7 * k + .05, .18, _LIGHT[kind][0], n)
            m.ring_of('b', (0, .1, 0), max(.5, r * .86), .4 * k + .05, .12, _LIGHT[kind][1], n)
            if poem != kind:
                verse(m, 'v', poem, 0, r * 1.05 + .8, h * .95 + .4, h * .95, 24, .02 * f, 0, .25)    # the words themselves ride on it
        return frames(f'a line of a poem goes out: {poem}', 8, build)
    add(poems, 'line_' + _poem, _line, (f'A line of {_poem.replace("_", " ").title()} works: its words run outward over the ground.' if _poem != _kind else 'A wave over the ground, without words.') + f' {_SAYS[_kind]}. Frames 0 to 7, 6 blocks wide at the end: the game plays it larger.')


# ------------------------------------------------------------------ A Single Line

@poems
def single_line():
    """A Single Line: a strip of silver words that shoots out and closes round somebody like a noose. Frames 0 to 3 it flies in, 4 it snaps shut, 7 it lets go. Worn at the breast."""
    def build(m, f):
        r = (30, 24, 17, 11, 7.6, 8.0, 8.4, 11)[f]
        y = (24, 23, 22, 21, 20, 20, 20, 20)[f]
        verse(m, 'v', 'tranquilize', 0, r, y, 4.0, 16, f * .06, (16, 12, 8, 4, 0, 0, 0, 0)[f], .4)
        k = (.1, .1, .1, .1, 1, .7, .4, .1)[f]
        m.ring_of('a', (0, 22.4, 0), r * 1.03, .5 * k + .05, .4 * k + .05, 'letter', 20)
        m.ring_of('b', (0, 17.6, 0), r * 1.03, .5 * k + .05, .4 * k + .05, 'letter', 20)
    return frames('a single line', 8, build)


@poems
def broken_cast():
    """What somebody was casting breaks off: a ring of light in front of them cracks and falls to pieces. Frames 0 to 6."""
    def build(m, f):
        t = f / 6
        rnd = np.random.RandomState(8)
        for i in range(18):
            a = i / 18 * TAU
            d = V((math.sin(a), math.cos(a), 0))
            off = d * 5 * t * rnd.rand() + V((0, -14 * t * t * (.6 + .6 * rnd.rand()), -3 * t * rnd.rand()))
            with m.turned(place(tuple(d * 8.4 + off), z=-math.degrees(a) + 42 * t * (rnd.rand() - .5) * 2)):
                m.brick(f'r{i}', (-1.55, -.55, -.35), (1.55, .55, .35), 'letter' if i % 3 else 'letter_dim')
                if i % 2:
                    m.brick(f'g{i}', (-.5, -2.6, -.25), (.5, -1.2, .25), 'letter_dim')
        rays(m, 'c', (0, 0, -.6), 7, .6, 9 * (1 - .4 * t), .9 * (1 - t) + .04, 'shadow', seed=3, uneven=.6)
    return frames('a cast breaks off', 7, build)


@poems
def line_slides():
    """Somebody resists a line: the letters slide off them like rain off a coat. Frames 0 to 5, worn."""
    def build(m, f):
        t = f / 5
        for i in range(14):
            a = i / 14
            y = 33 - 25 * t - 3 * (i % 3)
            r = 6.5 + 5 * t + (i % 2)
            with m.turned(front_to(tuple(polar(a, r, y)), polar(a, 1))):
                m.words(f'l{i}', 'CALMISTHENIGHT'[i], (0, 0, 0), 2.4 * (1 - .6 * t), 'letter_dim', .3)
        m.ring_of('r', (0, 34 - 26 * t, 0), 6.4 + 4.5 * t, .4, .4 * (1 - t) + .05, 'letter_thin', 18)
    return frames('a line is resisted', 6, build)


@poems
def voice():
    """You sing: silver bands that open to the front, one behind the other. Frames glide."""
    def build(m, f):
        t = f / 5
        for i in range(4):
            q = (i + t) / 4
            k = math.sin(math.pi * q)
            m.loop(f'b{i}', (0, 0, -2 - 26 * q), 1.4 + 8.5 * q, 1.1 * k + .05, 'letter_thin', (0, 0, 1), .35 * k + .05, 16, .08 * i, .08 * i + .82, lambda a, q=q: 1 + .1 * math.sin(a * TAU * 4 + q * 9))
    return frames('somebody sings', 5, build)


@poems
def singer():
    """Sequence 5: a spirit recites a second poem for you: a small pale singer with a torn veil and an open book of nothing. Beside your shoulder, frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        j = pose('stands', hand_r=(-3.0, 19.5, -6.5), hand_l=(3.0, 19.5, -6.5), elbow_r=(-6.5, 17.5, -2), elbow_l=(6.5, 17.5, -2))
        ghost(m, 'g', j, 'soul_dim', 'soul_core', 'soul_faint', .8, .9, .8 * math.sin(t), 3, hood='veil')
        with m.turned(place((0, 17.2, -6.4), x=-28)):
            for s in (-1, 1):
                m.slab(f'b{s}', (s * .2, 0, 0), (s * 4.4, .9, 0), 5.2, .35, (0, 1, 0), 'shadow')
                for i in range(3):
                    m.slab(f'l{s}{i}', (s * .9, .45 + .1, -1.5 + i * 1.4), (s * 3.8, 1.1, -1.5 + i * 1.4), .35, .2, (0, 1, 0), 'letter')
        m.ring_of('m', (0, 23, -5.4 - 1.2 * math.sin(t)), 1.4 + .5 * math.sin(t), .3, .2, 'letter_thin', 12, (0, 0, 1))
    return frames('a spirit recites', 4, build)


# ------------------------------------------------------------------ Tranquilize

@poems
def sun_sinks():
    """Tranquilize: a small sun sinks behind the edge of the world over somebody's head, and dew settles. Frames 0 to 8."""
    def build(m, f):
        t = f / 8
        y = 3.6 - 7.4 * t
        k = 1 - .3 * t
        for i in range(9):                                             # what can be seen of its disc: strips that go under one by one
            v = -1 + 2 * (i + .5) / 9
            w = 2 * math.sqrt(max(.02, 1 - v * v)) * 4.4 * k
            yy = y + v * 4.4 * k
            h = 8.8 / 9 * k * 1.04
            top, low = yy + h / 2, max(yy - h / 2, 0)
            up = max(.03, top - low)
            m.slab(f's{i}', (-w / 2 if top > 0 else -.05, low + up / 2, 0), (w / 2 if top > 0 else .05, low + up / 2, 0), up, .7, (0, 0, -1), 'dusk')
        for i in range(5):
            w = 13 - i * 2.4 + 1.2 * math.sin(t * 6 + i)
            m.slab(f'h{i}', (-w / 2, -.3 - i * 1.0, 0), (w / 2, -.3 - i * 1.0, 0), .42, .5, (0, 0, -1), 'silver' if i else 'letter')
        rnd = np.random.RandomState(2)
        for i in range(12):
            q = (t * 1.2 + rnd.rand()) % 1
            m.stud(f'd{i}', ((rnd.rand() - .5) * 15, 6 - 14 * q, (rnd.rand() - .5) * 6), .45 * math.sin(math.pi * q) + .04, 'letter')
    return frames('the sun sinks in the west', 9, build)


@poems
def true_shape():
    """The true shape of one who has lost control shines through: a second, wrong body of light stands off from theirs, with too many arms and a mouth that goes too far down. Frames 0 to 6, worn."""
    def build(m, f):
        t = f / 6
        k = math.sin(math.pi * min(1, .15 + t * .85))
        s = .4 + .6 * k
        look, core = 'soul_dim', 'crimson_glow'
        ball(m, 'h', (1.2 * s, 31 + 2 * k, -.6), 5.4 * s, look, 9, 5, tall=1.25)
        for e in ((-2.0, 1.6), (1.5, 2.4), (.3, -.2), (2.9, .3)):
            m.stud(f'e{e[0]}', (1.2 * s + e[0] * s, 31.5 + 2 * k + e[1] * s, -5.6 * s), .85 * s, core)
        m.slab('m', (1.0 * s, 29.5 + k, -5.7 * s), (.6 * s, 21, -5.6 * s), 1.6 * s, .5, (0, 0, -1), 'maw')
        for i in range(5):
            m.fang(f't{i}', (.8 * s - .9, 28 - i * 1.5, -5.9 * s), (1, 0, -.2), 1.6 * s, .8, 'tooth', parts=1)
        for i in range(6):                                             # arms, more than there should be
            e = -1 if i % 2 else 1
            y = 24 - 4 * (i // 2)
            root = V((e * 4.6, y, .5))
            out = V((e * (9 + 4 * k), 6 + 3 * math.sin(i * 2 + t * 3) - 5 * (i // 2), -2 - 2 * (i // 2)))
            m.fist(f'f{i}', root + out * s, unit(V((e, .1 - .4 * (i // 2), -.6))), (0, -1, 0), 3.4 * s, look, .3, 1.5, e, 'crimson_light')
            m.limb(f'a{i}', [root, root + out * .5 * s + V((0, 2.5, 1)), root + out * s], 1.5 * s, .9 * s, look, 6, n=3)
        for i in range(7):
            a = i / 7
            m.ray(f'r{i}', polar(a, 5, 14), polar(a, 11 + 3 * k, 1 + 2 * math.sin(i)), 4 * s, 'soul_faint', .5, polar(a, 1), parts=2)
    return frames('the true shape', 7, build)


# ------------------------------------------------------------------ Lullaby

@poems
def cradle_moon():
    """Lullaby: a silver moon that rocks like a cradle over whoever hears it, something small asleep in it. Frames glide in a ring (there and back)."""
    def build(m, f):
        a = 13 * math.sin(f / 8 * TAU)
        with m.turned(place((0, 14, 0), z=a)):
            for s in (-1, 1):
                m.slab(f't{s}', (0, 0, 0), (s * 5.6, -6.4, 0), .18, .18, (0, 0, -1), 'letter_dim')
            crescent(m, 'c', (0, -6.6, 0), 6.0, 3.0, 'silver', 'letter', 2.4, up=(0, -1, 0), span=.52, n=12)
            ball(m, 'b', (-1.6, -9.6, 0), 1.35, 'soul', 7, 4)
            m.limb('k', [(-.6, -10.0, 0), (1.2, -9.8, 0), (3.0, -8.9, 0)], 1.35, .6, 'soul_dim', 6, n=3)
        for i in range(3):
            q = (f / 8 + i / 3) % 1
            m.words(f'z{i}', 'O', (3 + 3.4 * q + i * .4, 8 + 8 * q, 0), 1.9 * math.sin(math.pi * q) + .1, 'letter_dim', .25)
    return frames('a cradle song', 8, build)


# ------------------------------------------------------------------ Pacify

def _flower(m, name, base, h, dead, petals_, size, look, lean=0.0, seed=0, heart='letter_dim', fall=0.0):
    """A flower on its stem. dead: 0 .. 1 how far it has withered; fall: how far its petals have fallen."""
    base = V(base, float)
    droop = dead * 1.0
    top = base + V((lean * h + droop * h * .45, h * (1 - .42 * droop), 0))
    mid = base + V((lean * h * .3, h * .62, 0))
    m.limb(name + 's', [base, mid, lerp(mid, top, .6) + V((0, h * .10, 0)), top], .55 - .15 * dead, .4, 'stem', 5, n=5)
    way = unit(V((.35 + droop * 1.1, 1 - 1.5 * droop, -.45)))
    for i, t in enumerate((.3, .52)):
        p = lerp(base, mid, t / .62)
        s = 1 if i else -1
        m.leaf(f'{name}l{i}', p, p + V((s * size * .9, size * (.55 - 1.3 * dead), -size * .2)), size * .42, (0, 1, -.3), 'stem', bend=.5 * dead)
    m.stud(name + 'h', tuple(top), size * .16, heart)
    x = unit(np.cross(way, (.2, .3, 1)))
    y = np.cross(way, x)
    rnd = np.random.RandomState(seed)
    for i in range(petals_):
        a = i / petals_ * TAU
        go = ease(i / petals_ * .6, i / petals_ * .6 + .4, fall)
        open_ = .55 - .75 * dead
        d = unit(way * open_ + (x * math.cos(a) + y * math.sin(a)))
        root = top + d * size * .1
        tip = top + d * size * (1 - .3 * dead)
        down = V(((rnd.rand() - .3) * size * 1.6, -(top[1] - .6) * go, (rnd.rand() - .5) * size * 1.6)) * (go, 1, go)
        for q, (pic, much) in enumerate(((look, 1 - ease(.35, .75, dead)), ('@petal_withered', ease(.25, .65, dead)))):    # the pale ones shrink into brown ones
            m.leaf(f'{name}p{q}{i}', root + down, lerp(root, tip, .06 + .94 * much) + down, size * (.55 - .15 * dead) * (.08 + .92 * much), unit(way + d * .2), pic, bend=.25 + .6 * dead)


@poems
def withers():
    """Pacify: a pale flower over somebody's heart faints, withers and is gone. Frame 0 in bloom; 2, 4 and 6 are the first three lines, 8 the fourth: its petals lie on the ground."""
    def build(m, f):
        t = f / 8
        _flower(m, 'f', (0, 0, 0), 15, ease(.05, .75, t), 6, 6.4, '@lily_petal', 0, 4, 'dusk', ease(.6, 1, t))
        m.flat('g', '@dark_glow', 24 + 6 * t, .1)
    return frames('a flower withers', 9, build)


@poems
def limp():
    """They lie limp: grey petals that come down on them without end. Worn, frames glide."""
    def build(m, f):
        rnd = np.random.RandomState(5)
        for i in range(12):
            q = (f / 6 + rnd.rand()) % 1
            a, r = rnd.rand(), 3 + 8 * rnd.rand()
            p = polar(a + .05 * math.sin(q * 6), r, 28 - 26 * q)
            tip = unit(V((math.cos(q * 5 + i), -.4, math.sin(q * 5 + i))))
            k = math.sin(math.pi * q)
            m.leaf(f'p{i}', p, p + tip * (2.6 * k + .1), 1.7 * k + .05, (.2, 1, .1), '@petal_withered', bend=.3)
    return frames('no will to live', 6, build)


# ------------------------------------------------------------------ The Threat of Horror

@poems
def bloom_dies():
    """The Threat of Horror: a crimson flower bursts open in front of somebody's face, shows the eye in it, and dies. Frames 0 to 9; at 4 it is wide open."""
    def build(m, f):
        t = f / 9
        o = ease(0, .42, t)
        d = ease(.5, 1, t)
        for ring in range(2):
            n = 9 - ring * 2
            r = (13 - 4.5 * ring) * (.35 + .65 * o)
            for i in range(n):
                a = (i / n + ring * .06) * TAU
                out = V((math.cos(a), math.sin(a), 0))
                way = unit(out * (.25 + .95 * o - .35 * d) + V((0, -.9 * d, -.95 * (1 - o) - .12)))
                root = out * 1.4 + V((0, 0, -.4 * ring))
                fall = V((0, -11 * ease(.6 + .02 * i, 1, t), 0))
                m.leaf(f'p{ring}{i}', root + fall, root + way * r + fall, r * .62 * (1 - .35 * d) + .1, (0, 0, -1), '@petal_red', bend=.3 + .5 * d)
        k = math.sin(math.pi * ease(.25, .95, t)) + .02
        m.disc('w', (0, 0, -1.6), 3.4 * k, 'void', segs=12)
        m.panel('i', (0, 0, -1.9), (0, 1, 0), (0, 0, -1), 5.4 * k, 5.4 * k, '@iris_slit', '@iris_slit')
        for i in range(12):
            a = i / 12 * TAU
            q = ease(.3, 1, t)
            m.fang(f'd{i}', (math.cos(a) * 3.4 * k, math.sin(a) * 3.4 * k, -1.7), (math.cos(a) * -1, math.sin(a) * -1, -.8), 1.8 * k * (1 - .5 * q), .9 * k, 'tooth', parts=1)
    return frames('the flower that once has bloomed', 10, build)


# ------------------------------------------------------------------ Agitate

@poems
def soul_crack():
    """Agitate: the crack in somebody's soul shows across their breast; whoever strikes it hurts more. Frame n: n + 1 lines were sung, frame 4 a blow hits it."""
    def build(m, f):
        k = (.35, .6, .85, 1.1, 1.5)[f]
        lines = ([(-.6, 7.5, 0), (.9, 4.2, 0), (-.8, 1.6, 0), (.7, -1.8, 0), (-.4, -5.0, 0), (.2, -8.2, 0)],
                 [(.9, 4.2, 0), (3.4, 5.4, 0), (5.4, 4.4, 0)], [(-.8, 1.6, 0), (-3.6, .6, 0), (-5.6, 1.8, 0)],
                 [(.7, -1.8, 0), (3.2, -3.2, 0), (4.8, -2.4, 0)], [(-.4, -5, 0), (-2.8, -6.4, 0), (-3.6, -8.4, 0)])
        for i, pts in enumerate(lines):
            m.crack(f'd{i}', [V(p) * (.6 + .4 * k, .6 + .4 * k, 1) + V((0, 0, .15)) for p in pts], 2.0 * k, 'shadow', .4)
            m.crack(f'c{i}', [V(p) * (.6 + .4 * k, .6 + .4 * k, 1) for p in pts], 1.0 * k, 'crimson_light' if f == 4 else 'soul_core', .6)
        rays(m, 'r', (0, 0, .3), 9, 1, 5 + 6 * k * (f == 4) + 2 * k, .7 * k, 'crimson_thin', seed=2)
    return states('the crack in the soul', 5, build)


@poems
def agitated():
    """Things fall apart: a tangle of crimson scribble that turns and jerks over the head of whoever is agitated. States: 4 pictures that jump."""
    def build(m, f):
        rnd = np.random.RandomState(20 + f)
        for q in range(3):
            pts = [V((rnd.rand() - .5, rnd.rand() - .5, rnd.rand() - .5)) * (9, 6, 9) + V((0, 4, 0)) for _ in range(7)]
            line = through(pts, 14)
            for i in range(14):
                m.slab(f'{q}{i}', line[i], line[i + 1], .5, .5, (0, 0, -1), 'crimson_glow' if q else 'shadow')
        for i in range(4):
            a = rnd.rand()
            m.fang(f's{i}', tuple(polar(a, 4.5, 4 + 3 * (rnd.rand() - .5))), polar(a, 1, rnd.rand() - .3), 4, 1.0, 'crimson_light', parts=1)
    return states('agitated', 4, build)


# ------------------------------------------------------------------ Elegy

@poems
def grave():
    """Elegy: a gravestone comes up out of the ground where somebody died, black earth breaks before it. Frames 0 to 7."""
    def build(m, f):
        t = f / 7
        up = ease(0, .75, t)
        with m.turned(place((0, -21 * (1 - up), 7), x=-5, z=2.5)):
            m.brick('b', (-7.5, -1, -2.2), (7.5, 2.2, 2.2), 'stone_dark')
            m.brick('s', (-6, 2, -1.4), (6, 14, 1.4), 'stone')
            for i in range(4):                                         # its round head
                w = 6 * math.sqrt(1 - ((i + .2) / 4.4) ** 2)
                m.brick(f'h{i}', (-w, 14 + i * 1.3, -1.4), (w, 15.4 + i * 1.3, 1.4), 'stone')
            crescent(m, 'c', (0, 13.2, -1.6), 2.4, 1.2, 'letter_dim', 'letter', .4, up=(-1, .3, 0), span=.56, n=8)
            for i in range(3):
                m.slab(f'l{i}', (-3.6 + .5 * i, 9 - i * 2, -1.55), (3.6 - .8 * i, 9 - i * 2, -1.55), .5, .3, (0, 0, -1), 'lead')
            for s in (-1, 1):
                m.limb(f'i{s}', through([(s * 5.4, 2, -1.8), (s * 4.2, 6, -1.9), (s * 5.6, 10, -1.7), (s * 4.0, 14, -1.8)], 5), .35, .15, 'stem', 4, n=5)
        for i in range(12):                                            # the earth of the grave
            a, r = i * 2.4, 3 + 7 * ((i * 7 % 12) / 12)
            p = V((math.cos(a) * r * .8, 0, math.sin(a) * r - 4))
            s = (1.6 + 1.2 * math.sin(i * 3) ** 2) * (.4 + .6 * up)
            m.brick(f'e{i}', p - V((s, .6, s)), p + V((s, s * 1.0, s)), 'earth_dark' if i % 3 else 'moss')
    return frames('a grave', 8, build)


@poems
def dead_hand():
    """The dead rise: a pale hand out of the ground, then the arm. Frames 0 to 6."""
    def build(m, f):
        t = f / 6
        up = ease(0, .8, t)
        w = V((.8, -7 + 18 * up, -1.5 * up))
        m.limb('a', [(0, -9, 0), (-1.2, -7 + 9 * up, .6), w], 2.0, 1.5, 'skin_dead', 7, n=4)
        m.fist('h', w, unit((.1, 1, -.35 - .5 * t)), (0, -.3, -1), 4.6, 'skin_dead', .9 - .75 * math.sin(math.pi * min(1, t * 1.2)), 1.2, 1, 'bone_dark')
        m.limb('s', [(0, -9, 0), (-1.0, -8 + 6 * up, .5)], 2.7, 2.4, 'shroud', 7, n=2)
        for i in range(9):
            p = polar(i / 9, 4.4 + math.sin(i * 2.3), -.4)
            s = 1.2 + .5 * math.sin(i * 1.7)
            m.brick(f'e{i}', p - V((s, 1, s)), p + V((s, s * (.5 + .9 * up), s)), 'earth_dark')
    return frames('the dead rise', 7, build)


@poems
def dead_wreath():
    """Over somebody whom the dead protect: a wreath of black leaves and pale lilies. It takes one death for them. Frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        for i in range(20):
            a = i / 20
            p = polar(a, 6.4, .4 * math.sin(t + a * TAU * 2))
            d = unit(polar(a + .25, 1, .35 * (1 if i % 2 else -1)) + polar(a, .4))
            m.leaf(f'l{i}', p, p + d * 4.2, 1.7, (0, 1, 0) if i % 2 else polar(a, 1), 'shadow_edge' if i % 3 else 'stem', bend=.4)
        for i in range(5):
            p = polar(i / 5 + .05, 6.6, .9 + .4 * math.sin(t + i))
            m.petals(f'f{i}', p, unit(polar(i / 5 + .05, .7, .8)), 2.7, 5, '@lily_petal', .6, cup=.2, parts=1, seed=i)
    return frames('the dead stand before you', 4, build)


@poems
def dead_shade():
    """Whoever died here since yesterday, risen for the night: a grey shade in a shroud, a cold light where its heart was. As big as a person, frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        j = pose('stands', hand_r=(-8.5, 15, -5 + math.sin(t)), hand_l=(8.5, 14, -4 - math.sin(t)), elbow_r=(-8, 17.5, .5), elbow_l=(8, 17.5, .5))
        ghost(m, 'g', j, 'soul_dim', 'soul_core', 'soul_faint', 1.0, 1.0, .9 * math.sin(t), 7, hood='shroud', face='@mask_hollow')
        m.stud('h', (1.4, 20.5, -3.2), 1.1 + .15 * math.sin(t), 'soul_core')
    return frames('one of the dead', 4, build)


# ------------------------------------------------------------------ Evensong

@poems
def evening_sun():
    """Evensong: the low sun of the last evening stands behind you, half gone, its light in long bars. 7 blocks wide, frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        n = 10
        for i in range(n):
            v = (i + .5) / n
            w = 34 * math.sqrt(1 - v * v)
            m.slab(f's{i}', (-w, 34 * v, 0), (w, 34 * v, 0), 3.5, .8, (0, 0, -1), 'dusk')
        for i in range(13):
            a = math.pi * (i + .5) / 13
            d = V((math.cos(a), math.sin(a), 0))
            m.ray(f'r{i}', d * 38, d * (52 + 7 * math.sin(t + i * 2)), 4.6 if i % 2 else 3.0, 'dusk_thin', .5, parts=3)
        for i in range(4):
            w = 50 - 8 * i + 3 * math.sin(t + i)
            m.slab(f'b{i}', (-w, -1.2 - i * 2.8, -1), (w, -1.2 - i * 2.8, -1), 1.3 - .2 * i, .5, (0, 0, -1), 'dusk' if i < 2 else 'dusk_thin')
    return frames('the evening star', 4, build)


@poems
def giant_of_dusk():
    """Behind you while you recite Evensong: the Twilight Giant as a silhouette of evening light, on one knee, its hands on the pommel of a great sword. 6 blocks high, frames breathe."""
    def build(m, f):
        t = f / 4 * TAU
        up = .25 * math.sin(t)
        with m.turned(place((0, 0, 0), size=2.9)):
            j = pose('stands', hand_r=(-1.0, 17 + up, -7.5), hand_l=(1.0, 18 + up, -7.5), elbow_r=(-7.6, 15.5 + up, -2.5), elbow_l=(7.6, 15.5 + up, -2.5),
                     knee_r=(-3.4, 9.5, -6), foot_r=(-3.6, 0, -6.4), knee_l=(3.2, 1.6, -2), foot_l=(3.2, 1.0, 8))
            m.doll('g', j, 'dusk_thin', 'dusk_thin', None, 1.0, segs=6)
            m.slab('b', (0, 15, -7.6), (0, 0, -7.6), 2.6, .7, (0, 0, -1), 'dusk')
            m.slab('q', (-4.4, 15.6, -7.6), (4.4, 15.6, -7.6), 1.2, 1.0, (0, 0, -1), 'dusk')
            m.stud('p', (0, 20.6 + up, -7.6), 1.1, 'dusk')
            m.stud('e', (0, 28.6, -4.6), .9 + .1 * math.sin(t), 'sun_light')
    return frames('the giant of the dusk', 4, build)


@poems
def dusk_shield():
    """The light of dusk stands round your side as a shield: one plate for each line. Frame n: n + 1 plates are left, worn."""
    def build(m, f):
        for i in range(f + 1):
            a = .02 + i / 4
            for q in range(4):
                b = a - .075 + q * .05
                p = polar(b, 14.5, 17)
                m.panel(f'p{i}{q}', p, (0, 1, 0), polar(b, 1), 4.7, 21, ('@shield_dusk', 1 - (q + 1) / 4, 0, 1 - q / 4, 1), ('@shield_dusk', q / 4, 0, (q + 1) / 4, 1))
            m.slab(f't{i}', polar(a - .1, 14.6, 27.6), polar(a + .1, 14.6, 27.6), .6, .6, (0, 1, 0), 'dusk')
    return states('the light of dusk', 4, build)


@poems
def aged():
    """The armour of an enemy has grown old in the light of dusk: rust and holes over breast, arms and legs, flakes that fall. Worn, frames glide."""
    def build(m, f):
        rnd = np.random.RandomState(9)
        for i in range(26):
            part = i % 4
            x, y, z = ((4.6 * (rnd.rand() * 2 - 1), 13 + 11 * rnd.rand(), -2.7), (6.2 * (1 if rnd.rand() > .5 else -1) + rnd.rand() - .5, 13 + 10 * rnd.rand(), -2.7),
                       (2 * (1 if rnd.rand() > .5 else -1) + 2 * rnd.rand() - 1, 1 + 11 * rnd.rand(), -2.7), (4.4 * (rnd.rand() * 2 - 1), 13 + 11 * rnd.rand(), 2.7))[part]
            s = .8 + 1.2 * rnd.rand()
            m.brick(f'r{i}', (x - s, y - s * .7, z - .35), (x + s, y + s * .7, z + .35), 'rust')
        for i in range(8):
            q = (f / 5 + rnd.rand()) % 1
            p = V((9 * (rnd.rand() - .5), 24 - 22 * q, -3.4 + 6 * (rnd.rand() > .5)))
            m.stud(f'f{i}', tuple(p), .6 * math.sin(math.pi * q) + .04, 'rust')
    return frames('grown old', 5, build)
