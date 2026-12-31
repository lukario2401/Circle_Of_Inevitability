"""Shelf 'cards': key 1, Throw a Card. The invisible tarot deck, the 22 cards of the Major Arcana, how one flies and hits, and what each of them does when it comes true."""
import math

import numpy as np

import textures  # noqa: F401
from common import CARD, SEVEN, card, confetti, drops, eye, fire, rays, scatter, shards, small_eye, smoke
from kit import ARCANA, LOOKS, TAU, Thing, V, add, ball, ease, frames, front_to, lathe, lerp, lid, looks, place, polar, pose, shelf, states, through, unit  # noqa: F401

cards = shelf('cards')
NAME = {i: t.title() if t.startswith('THE') else {'HIGH PRIESTESS': 'The High Priestess', 'HIEROPHANT': 'The Hierophant', 'FORTUNE': 'Wheel of Fortune', 'HANGED MAN': 'The Hanged Man'}.get(t, t.title())
        for i, _, t in ARCANA}
FACES = ['@card_' + i for i, _, _ in ARCANA]


# ------------------------------------------------------------------ the deck

@cards
def deck():
    """The deck, face down, in a loose pile: for the ground and for a hand. The top card is the one with the eye on its back."""
    m = Thing('a tarot deck')
    rnd = np.random.RandomState(4)
    for i in range(9):
        a = (rnd.rand() - .5) * .16
        card(m, f'c{i}', FACES[i * 2], (rnd.rand() * .5 - .25, .3 + i * .42, rnd.rand() * .5 - .25), (math.sin(a), 0, -math.cos(a)), (0, -1, 0), thick=.34)
    return m


@cards
def deck_shuffles():
    """The deck is empty and shuffles itself: all cards leave the air round the hand in two arcs and fall into each other. Frame 0 they are strewn .. 9 a pile."""
    def build(m, f):
        t = ease(0, 1, f / 9)
        n = 22
        for i in range(n):
            s = 1 if i % 2 else -1
            q = max(0, min(1, t * 1.7 - i / n * .7))
            bow = math.sin(math.pi * q)
            p = lerp(V((s * (9 + 5 * math.sin(i * 1.9)), 6 + 7 * math.sin(i * 1.3), 4 * math.cos(i * 2.3))), V((0, -3.5 + i * .3, 0)), q) + V((s * 5 * bow, 7 * bow, 0))
            tip = (1 - q) * 1.2 * s
            up = unit(V((math.sin(tip) * .8, math.cos(tip) * (1 - q), -q - .05)))
            n_ = unit(V((-s * bow * .5, -q, -(1 - q) - .05)))
            card(m, f'c{i}', FACES[i], tuple(p), up, n_, 9.0, thick=.26)
    return frames('the deck shuffles itself', 10, build)


@cards
def deck_fan():
    """The two cards you may choose from, and those behind them: a fan in the hand, faces to the front (the holder sees them with yaw + 180). Frames: they spread (0 shut, 5 open)."""
    def build(m, f):
        o = ease(0, 1, f / 5)
        for i in range(5):
            a = (i - 2) * .26 * o
            up = V((-math.sin(a), math.cos(a), 0))
            card(m, f'c{i}', FACES[(1, 18, 19, 17, 0)[i]], tuple(V((0, -7, 0)) + up * 13.5 + V((0, 0, .5 * i - 1))), up, (0, 0, -1), 9.0, thick=.24)
    return frames('a fan of cards', 6, build)


@cards
def deck_under():
    """A card you don't like is thrown to the ground: it slides under the deck and does nothing. Frames 0 to 6."""
    def build(m, f):
        t = f / 6
        q = ease(0, 1, t)
        for i in range(5):
            card(m, f'd{i}', FACES[i], (.15 * math.sin(i * 3), 1.2 + i * .45 + 2.6 * math.sin(math.pi * q), 0), (0, 0, -1), (0, -1, 0), 9, thick=.34)
        card(m, 'c', '@card_back', tuple(lerp(V((3, 8, -13)), V((0, .35, 0)), q)), unit(V((.4 * (1 - q), 0, -1))), (0, -1, 0), 9, back='@card_back', thick=.3)
    return frames('a card goes under the deck', 7, build)


# ------------------------------------------------------------------ every card (card_<id>)

for _i, (_id, _roman, _) in enumerate(ARCANA):
    def _card(i=_i, id_=_id):
        def build(m, f):
            t = f / 4
            s = math.sin(t * TAU)
            card(m, 'c', '@card_' + id_, (0, .3 * s, 0), unit(V((.05 * s, 1, .06 * s))), unit(V((.12 * math.cos(t * TAU), .05 * s, -1))), strips=4, bend=.35 + .2 * s)
        return frames('the tarot card ' + NAME[id_], 4, build)
    add(cards, 'card_' + _id, _card, f'{NAME[_id]} ({_roman}), upright with its picture to the front, for a hand, over a head or on a table. Frames glide: it lies on the air.')
    LOOKS['card_' + _id] = 'd'

    def _flies(i=_i, id_=_id):
        def build(m, f):
            a = f / 4 * TAU / 2                                        # half a turn: a card looks the same from both ends, nearly
            up = V((math.sin(a), 0, -math.cos(a)))
            card(m, 'c', '@card_' + id_, (0, 0, 0), up, (0, 1, 0), 8.0, bend=.3)
        return states('the tarot card ' + NAME[id_] + ' flies', 4, build)
    add(cards, 'flies_' + _id, _flies, f'{NAME[_id]} as it is thrown: flat, spinning round its middle. Four pictures of half a turn, played over and over.')
    LOOKS['flies_' + _id] = 'd'


@cards
@looks('gs')
def card_trail():
    """What a flying card leaves in the air: two thin golden lines and a pale edge, 1 block long to the front, thinning out behind. Frames glide."""
    def build(m, f):
        t = f / 4
        for s in (-1, 1):
            for i in range(6):
                a, b = i / 6, (i + 1) / 6
                p = lambda q: V((s * (2.4 + .8 * math.sin((q * 1.5 + t) * TAU)) * (1 - q * .3), 0, -16 * (1 - q)))
                m.slab(f'l{s}{i}', p(a), p(b), .5 * (1 - a) + .08, .2, (0, 1, 0), 'yellow_light', ext=.05)
        m.ray('h', (0, 0, -16), (0, 0, 0), 4.6, 'yellow_halo', .2, (0, 1, 0), parts=3)
    return frames('the trail of a card', 4, build)


@cards
def card_hits():
    """A card cuts and comes true: it stands in the target, its picture bursts out of the frame as light, scraps of its edges fly off. Frames 0 to 7. The front looks at the thrower."""
    def build(m, f):
        t = f / 7
        k = 1 + 1.7 * ease(0, 1, t)
        for i, (x, y, w, h) in enumerate(((0, .5, 1, .1), (0, -.5, 1, .1), (.5, 0, .1, 1), (-.5, 0, .1, 1))):   # its frame grows and thins
            m.slab(f'f{i}', V((x - (w > .5) * .5, y - (h > .5) * .5, 0)) * V((8, 12, 0)) * k, V((x + (w > .5) * .5, y + (h > .5) * .5, 0)) * V((8, 12, 0)) * k, 1.1 * (1.03 - t), .3, (0, 0, -1), 'yellow_light')
        rays(m, 'r', (0, 0, .3), 12, 3 + 7 * t, 7 + 14 * t, 1.3 * (1.04 - t), 'yellow_light', seed=3, thick=.3)
        m.stud('c', (0, 0, 0), 3.4 * (1.02 - ease(0, .8, t)), 'white_light')
        shards(m, 's', 12, (0, 0, 0), 2, 15, ('paper', 'paper_edge', 'yellow'), t, (.5, 1.3), 4)
    return frames('a card comes true', 8, build)


@cards
@looks('g')
def comes_true():
    """Under every card that comes true: its emblem lights up over the target, a golden circle with the eye without a pupil, and sinks into it. Frames 0 to 7. Pair it with true_<card>."""
    def build(m, f):
        t = f / 7
        r = lerp(9, 3, ease(0, 1, t))
        w = .8 * (1.05 - t)
        m.loop('a', (0, 0, 0), r, w, 'yellow_light', deep=w, segs=24)
        m.loop('b', (0, 0, 0), r * .8, w * .4, 'yellow', deep=w * .6, segs=24)
        for i in range(8):
            a = i / 8 * TAU + t * .6
            d = V((math.sin(a), math.cos(a), 0))
            m.slab(f't{i}', d * r * .97, d * r * .83, w * .7, w * .6, (0, 0, -1), 'yellow_light')
    return frames('it comes true', 8, build)


@cards
def two_cards():
    """You see the next two cards and choose: they stand side by side in the air and lean toward each other. Frames glide. (Put the two real ones there with card_<id>; this is the frame of light behind them.)"""
    def build(m, f):
        t = f / 4
        for s in (-1, 1):
            k = 1.05 + .03 * math.sin(t * TAU + s)
            pts = [V((s * 6.2 + x * 5.4 * k, y * 8 * k, .5)) for x, y in ((-1, -1), (1, -1), (1, 1), (-1, 1))]
            m.outline(f'o{s}', pts, .35, .3, 'yellow_light', closed=True)
            for i, p in enumerate(pts):
                m.stud(f's{s}{i}', tuple(p), .6, 'yellow_light')
    return frames('two cards to choose from', 4, build)


# ------------------------------------------------------------------ how they come true (true_<id>)

def _over(pic):
    return '@card_' + pic


@cards
def true_the_fool():
    """The Fool: the last three cards come true again. Three pale cards turn round the target, flash one after the other, a cap with bells over it. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        for i in range(3):
            a = i / 3 + t * .5
            on = math.exp(-((t * 3.4 - .5 - i) / .5) ** 2)
            p = polar(a, 13 - 4 * t, 15 + 2 * math.sin(a * TAU))
            card(m, f'c{i}', FACES[(16, 19, 13)[i]], tuple(p), (0, 1, 0), polar(a, 1), 7 * (1 + .4 * on) * (1.05 - .5 * t))
            m.panel(f'g{i}', p * V((.96, 1, .96)), (0, 1, 0), polar(a, 1), 13 * (on + .02), 17 * (on + .02), '@glow_gold', '@glow_gold')
        k = math.sin(math.pi * min(1, .1 + t))
        for i, l in enumerate(('conf_red', 'conf_yellow', 'conf_teal')):
            a = (i - 1) * .9
            tip = V((math.sin(a) * 9, 37 + 5 * math.cos(a) - abs(i - 1) * 3, 0)) * 1.0
            m.limb(f'h{i}', [V((math.sin(a) * 2, 33, 0)), V((math.sin(a) * 5, 38.5, 0)), tip], 2.8 * k + .2, .5 * k + .15, l, 6, n=3)
            m.stud(f'b{i}', tuple(tip - V((0, 1, 0))), 1.1 * k + .04, 'gold')
    return frames('The Fool comes true', 10, build)


@cards
@looks('g')
def true_the_magician():
    """The Magician: the next card costs half. A wand draws a lying eight in the air, four small lights at its corners. For the hand. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        n = 28
        for i in range(n):
            a, b = i / n * TAU, (i + 1) / n * TAU
            p = lambda q: V((math.sin(q) * 9, math.sin(q) * math.cos(q) * 5.4, 0))
            on = max(.04, min(1, (t * 1.6 - i / n) * 5)) * (1.04 - ease(.7, 1, t))
            m.slab(f'l{i}', p(a), p(b), 1.0 * on, .8 * on, (0, 0, -1), 'yellow_light' if i % 5 else 'white_light', ext=.1)
        for i, l in enumerate(('light_red', 'light_blue', 'light_yellow', 'light_green')):
            a = (i / 4 + .125) * TAU
            m.stud(f's{i}', (math.sin(a) * 11, math.cos(a) * 8, 0), .9 * math.sin(math.pi * min(1, .08 + t * .92)) + .03, l)
    return frames('The Magician comes true', 10, build)


@cards
@looks('g')
def true_the_high_priestess():
    """The High Priestess: you see its next attack before it comes. Behind the target two pillars, black and white, and a veil between them that opens on an eye. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        k = math.sin(math.pi * min(1, .06 + t)) ** .6
        for s, l in ((-1, 'black'), (1, 'white_light')):
            lathe(m, f'p{s}', [(2.6, 34 * k + .1), (2.0, 32 * k), (2.0, 2 * k), (2.6, 0)], l, 8, cx=s * 13, cz=5)
            m.stud(f't{s}', (s * 13, 34 * k + 1, 5), 2.0 * k + .05, 'yellow_light')
        for s in (-1, 1):
            x0 = lerp(1, 7, ease(.15, .7, t))
            for i in range(4):
                a, b = lerp(x0, 11, i / 4), lerp(x0, 11, (i + 1) / 4)
                m.panel(f'v{s}{i}', (s * (a + b) / 2, 17 * k, 5 + .7 * (i % 2)), (0, 1, 0), (0, 0, -1), (b - a) * 1.05, 28 * k + .1, 'fog', 'fog')
        eye(m, 'e', (0, 20 * k + 2, 6), 10, ease(.35, .8, t), h=6, iris='@iris_yellow', cols=8)
    return frames('The High Priestess comes true', 10, build)


@cards
def true_the_empress():
    """The Empress: flowers hold its feet. Stems wind up round both legs and open into red and yellow blossoms. Worn. Frame 0 to 9: they grow; hold frame 9."""
    def build(m, f):
        t = ease(0, 1, f / 9)
        for s in (-1, 1):
            m.helix(f'h{s}', lambda q: 3.6 - .5 * q, 0, 11.5 * t + .1, 1.6, .9, 'leaf', steps=12, start=.25 * s, wobble=.05)
        rnd = np.random.RandomState(5)
        for i in range(11):
            a = i / 11 + rnd.rand() * .05
            y = (1.5 + 10 * rnd.rand()) * t + .2
            r = 5.4 + 1.6 * rnd.rand()
            p = polar(a, r * (.6 + .4 * t), y)
            o = max(.05, min(1, t * 1.8 - i / 11 * .8))
            m.slab(f's{i}', polar(a + .05, 3.2, max(.1, y - 3 * t)), p, .5, .5, (0, 1, .1), 'leaf')
            m.petals(f'p{i}', p, polar(a, 1, .5), 2.5 * o, 6, ('red', 'yellow', 'conf_white')[i % 3], open_=.75 * o)
            m.stud(f'c{i}', tuple(p + unit(polar(a, 1, .5)) * .3), .7 * o, 'yellow_light' if i % 3 != 1 else 'wood')
        for i in range(10):
            p = polar(i / 10, 5 + 3 * t, .3)
            m.leaf(f'l{i}', tuple(polar(i / 10, 3, .2)), tuple(p + V((0, 1.5, 0))), 2.2 * t + .05, (0, 1, 0), 'leaf', bend=.6)
    return frames('The Empress comes true', 10, build)


@cards
def true_the_emperor():
    """The Emperor: its armour counts for nothing. A stone throne stands behind the target, its breastplate falls apart in front of it. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        k = ease(0, .4, t) * (1 - ease(.8, 1, t)) + .02
        m.brick('b', (-9 * k, 0, 7), (9 * k, 34 * k, 10), 'stone')
        m.brick('s', (-9 * k, 0, 3), (9 * k, 10 * k, 7), 'stone_pale')
        for s in (-1, 1):
            m.brick(f'a{s}', (s * 10 * k - 1.6 * k, 0, 1), (s * 10 * k + 1.6 * k, 16 * k, 10), 'stone')
            m.stud(f'h{s}', (s * 10 * k, 17.5 * k, 2.5), 2.2 * k, 'gold')
            m.fang(f'q{s}', (s * 7 * k, 34 * k, 8.5), (s * .3, 1, 0), 6 * k, 3 * k, 'gold')
        m.stud('g', (0, 31 * k, 6.6), 2.2 * k, 'red')
        q = ease(.15, .9, t)
        for i, (x, y) in enumerate(((-2.6, 21), (2.6, 21), (-2.6, 16.5), (2.6, 16.5), (0, 13))):
            p = V((x * (1 + 2.2 * q), y - y * q * q * .95 + .4, -3.4 - 6 * q))
            a = q * 1.4 * (1 if i % 2 else -1)
            m.slab(f'p{i}', p + V((0, 2.2 * math.cos(a), 2.2 * math.sin(a))), p - V((0, 2.2 * math.cos(a), 2.2 * math.sin(a))), 4.8, .8, (.2 * x, math.sin(a), -math.cos(a)), 'steel', edge='iron_edge')
    return frames('The Emperor comes true', 10, build)


@cards
@looks('g')
def true_the_hierophant():
    """The Hierophant: its best effect moves to you. A pair of crossed keys lifts a light out of the target. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        k = math.sin(math.pi * min(1, .08 + t * .95)) ** .7 + .02
        y = 12 + 22 * ease(0, 1, t)
        for s, l in ((-1, 'gold'), (1, 'silver')):
            d = unit(V((s * .62, .8, 0)))
            c = V((0, y, -1 + s * .6))
            m.slab(f's{s}', c + d * 7 * k, c - d * 8 * k, 1.2 * k, 1.0 * k, (0, 0, -1), l)
            m.loop(f'o{s}', tuple(c + d * 9.4 * k), 2.4 * k, .9 * k, l, segs=12)
            for i in range(2):
                m.slab(f't{s}{i}', c - d * (7.2 - i * 2.2) * k, c - d * (7.2 - i * 2.2) * k + V((-d[1], d[0], 0)) * s * 2.6 * k, 1.1 * k, 1.0 * k, (0, 0, -1), l)
        ball(m, 'l', (0, y + 9 * k, -1), 2.6 * k, 'yellow_light', 8, 5)
        ball(m, 'h', (0, y + 9 * k, -1), 5.0 * k, 'yellow_halo', 8, 5)
    return frames('The Hierophant comes true', 10, build)


@cards
@looks('g')
def true_the_lovers():
    """The Lovers: whoever stands nearest takes the same. A red thread from heart to heart, 1 block long to the front, a small heart at both ends. Frames beat."""
    def build(m, f):
        b = 1 + .22 * math.exp(-((f % 6 - 1) / .9) ** 2)
        for i in range(8):
            p = lambda q: V((0, 1.4 * math.sin(math.pi * q) * -1 + .3 * math.sin(q * 9 + f), -16 * q))
            m.slab(f't{i}', p(i / 8), p((i + 1) / 8), .5, .5, (0, 1, 0), 'red_light', ext=.05)
        for e, z in ((0, 0), (1, -16)):
            for s in (-1, 1):
                m.slab(f'a{e}{s}', (s * 1.6 * b, 1.4 * b, z), (0, -2.1 * b, z), 2.2 * b, 1.2 * b, (0, 0, -1), 'red')
                m.stud(f'b{e}{s}', (s * 1.15 * b, 1.3 * b, z), 1.35 * b, 'red')
            m.stud(f'c{e}', (.9, 1.6 * b, z - 1.1 * b), .4, 'red_light')
    return frames('The Lovers come true', 6, build)


@cards
@looks('gs')
def true_the_chariot():
    """The Chariot: you run faster. Two sphinx-pale wheels of light at your feet and streaks behind you. Worn. Frames run."""
    def build(m, f):
        t = f / 6
        for s in (-1, 1):
            with m.turned(place((s * 7.5, 5, 1))):
                m.loop(f'w{s}', (0, 0, 0), 4.6, .7, 'yellow_light', normal=(1, 0, 0), deep=.7, segs=16)
                for i in range(6):
                    a = (i / 6 + t / 6) * TAU
                    m.slab(f'k{s}{i}', (0, 0, 0), (0, math.sin(a) * 4.4, math.cos(a) * 4.4), .5, .4, (1, 0, 0), 'yellow')
                m.stud(f'n{s}', (0, 0, 0), 1.0, 'white_light')
            for i in range(4):
                y = 3 + i * 6
                z = 4 + 3 * math.sin((t + i / 4) * TAU)
                m.ray(f'r{s}{i}', (s * (6 - i * .6), y, z), (s * (6.4 - i * .6), y + .6, z + 12), 1.0, 'white_thin', .3, (1, 0, 0), parts=2)
    return frames('The Chariot comes true', 6, build)


@cards
def true_strength():
    """Strength: it flies back. The head of a lion of light bites forward and is gone, 2 blocks to the front. Frames 0 to 7."""
    def build(m, f):
        t = f / 7
        k = (1.1 - .35 * t) * (1.08 - ease(.75, 1, t))
        z = -6 - 22 * ease(0, 1, t)
        jaw = .15 + .8 * math.sin(math.pi * min(1, t * 1.3))
        c = V((0, 0, z))
        ball(m, 'h', tuple(c), 6 * k, 'fur', 9, 6)
        m.limb('m', [c + V((0, 0, -3)) * k, c + V((0, .4, -9.4)) * k], 4 * k, 2.8 * k, 'fur', 7, n=2)
        m.limb('j', [c + V((0, -3, -2)) * k, c + V((0, -3.4 - 3 * jaw, -8)) * k], 3 * k, 1.8 * k, 'fur', 6, n=2)
        m.stud('n', tuple(c + V((0, 1.6, -11.6)) * k), 1.3 * k, 'fur_dark')
        for s in (-1, 1):
            m.stud(f'e{s}', tuple(c + V((s * 2.6, 3.2, -4.8)) * k), .9 * k, 'yellow_light')
            for i in range(3):
                m.fang(f't{s}{i}', tuple(c + V((s * 1.6, -1.6, -9.6 + i * 1.9)) * k), (0, -1, 0), (2.6 - i * .6) * k, 1.0 * k, 'tooth')
                m.fang(f'u{s}{i}', tuple(c + V((s * 1.3, -3.0 - 3 * jaw, -8 + i * 1.7)) * k), (0, 1, 0), (2.0 - i * .4) * k, .9 * k, 'tooth')
        for i in range(18):
            a = i / 18 * TAU
            d = V((math.sin(a), math.cos(a), 0))
            r = 6 + 2.2 * (i % 2)
            m.ray(f'l{i}', c + (d * 4.4 + V((0, 0, .5))) * k, c + (d * (6 + r) + V((0, 0, 6))) * k, 4.2 * k, 'yellow_light' if i % 3 == 0 else 'gold_dark', .8 * k, unit(V((d[0], d[1], -.6))), parts=2)
    return frames('Strength comes true', 8, build)


@cards
@looks('gs')
def true_the_hermit():
    """The Hermit: all others lose sight of you. A gray hood sinks over you, a lantern is held up and goes out. Worn. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        k = ease(0, .4, t)
        rows = []
        for q, (y, r) in enumerate(((35, 1.2), (33, 4.2), (27, 5.6), (18, 7.6), (6, 9.4), (0, 10.4))):
            yy = 35 - (35 - y) * k
            rows.append([V((-math.sin(a) * r * (1 + .05 * math.sin(5 * a + q)), yy, -math.cos(a) * r)) for a in (i / 14 * TAU for i in range(14))])
        m.skin('c', rows, 'fog_thin' if t < 2 else 'fog', back='fog_thin', lap=1.05, lap_h=1.05)
        l = (1 - ease(.5, .9, t))
        p = V((-12, 24, -8))
        m.slab('s', p + V((0, 5, 0)), (-6, 20, -4), .8, .8, (0, 0, -1), 'wood')
        for i in range(4):
            a = i / 4 * TAU
            m.slab(f'g{i}', p + V((math.sin(a) * 1.7, 2.2, math.cos(a) * 1.7)), p + V((math.sin(a) * 1.7, -2.2, math.cos(a) * 1.7)), .5, .5, (0, 0, -1), 'brass')
        m.star('l', tuple(p), 2.6 * l + .05, 'yellow_light', 6, thick=1.0)
        ball(m, 'h', tuple(p), 6 * l + .05, 'yellow_halo', 8, 5)
    return frames('The Hermit comes true', 10, build)


@cards
@looks('g')
def true_wheel_of_fortune():
    """Wheel of Fortune: anything from no damage to three times as much. A wheel over the target spins and stops. Frame n: a twelfth of a turn, 0 to 11, then it begins again; the hand on top stands still."""
    def build(m, f):
        a0 = f / 12 * TAU
        m.loop('o', (0, 0, 0), 11, 1.4, 'gold', deep=1.8, segs=24)
        m.loop('i', (0, 0, 0), 5, .9, 'gold_dark', deep=1.6, segs=16)
        for i in range(12):
            a = i / 12 * TAU + a0
            d = V((math.sin(a), math.cos(a), 0))
            m.slab(f's{i}', d * 1.5, d * 10.6, .7, .8, (0, 0, -1), 'brass')
            l = ('black', 'red_light', 'yellow_light', 'white_light')[i % 4]
            q = V((math.sin(a + TAU / 24), math.cos(a + TAU / 24), 0))
            m.slab(f'f{i}', q * 5.6, q * 10.2, 3.6, .5, (0, 0, -1), l)
            m.stud(f'n{i}', tuple(d * 11.6), .9, 'gold')
        m.stud('c', (0, 0, -.6), 2.0, 'gold')
        m.ray('h', (0, 16.4, -1.4), (0, 9.8, -1.4), 3.2, 'red', 1.0, parts=2)
        m.stud('k', (0, 16.6, -1.4), 1.2, 'gold')
    return states('the Wheel of Fortune turns', 12, build)


@cards
def true_justice():
    """Justice: it takes half of what it last did to you. A pair of scales over the target tips to one side, a sword falls through its middle. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        a = .5 * ease(.1, .5, t) * (1 + .12 * math.sin(t * 20) * (1 - t))
        k = min(1, .1 + t * 4) * (1.03 - ease(.85, 1, t))
        c = V((0, 34, 0))
        d = V((math.cos(a), math.sin(a), 0))
        m.slab('b', c + d * 11 * k, c - d * 11 * k, 1.1 * k, 1.1 * k, (0, 0, -1), 'gold')
        m.stud('n', tuple(c), 1.6 * k, 'gold')
        for s in (-1, 1):
            e = c + d * s * 10.6 * k
            for i in range(3):
                q = polar(i / 3, 3.4 * k)
                m.slab(f'l{s}{i}', e, e + V((q[0], -9 * k, q[2])), .25, .25, (0, 0, -1), 'gold_dark')
            lathe(m, f'p{s}', [(4.2 * k, e[1] - 8.8 * k), (2.4 * k, e[1] - 10.6 * k), (.3 * k, e[1] - 10.9 * k)], 'gold', 9, cx=e[0], cz=e[2], back='gold_dark')
        y = lerp(52, 9, ease(.35, .7, t) ** 2)
        kk = k * (1 if t > .3 else .05)
        m.slab('s1', (0, y + 19, -1.5), (0, y + 3, -1.5), 2.0 * kk, .7 * kk, (0, 0, -1), 'silver')
        m.ray('s2', (0, y + 3.4, -1.5), (0, y - 1, -1.5), 2.0 * kk, 'silver', .7 * kk, parts=2)
        m.slab('s3', (-3.6 * kk, y + 19, -1.5), (3.6 * kk, y + 19, -1.5), 1.1 * kk, 1.1 * kk, (0, 0, -1), 'gold')
        m.slab('s4', (0, y + 24, -1.5), (0, y + 19, -1.5), .9 * kk, .9 * kk, (0, 0, -1), 'red_dark')
        rays(m, 'r', (0, 14, -1.5), 8, 2, 3 + 14 * ease(.65, .9, t), 1.0 * (math.sin(math.pi * ease(.6, 1, t)) + .03), 'white_light', seed=2)
    return frames('Justice comes true', 10, build)


@cards
def true_the_hanged_man():
    """The Hanged Man: it hangs head down in the air. A beam of living wood over it, a rope that holds one foot. For somebody turned upside down whose feet are at 34 (scale with FxPlaces.bodySize). Frames sway."""
    def build(m, f):
        s = math.sin(f / 6 * TAU)
        m.limb('b', [(-13, 45, 0), (-4, 46, .6), (5, 45.4, -.4), (13, 46, 0)], 1.9, 1.6, 'bark', 7, n=6)
        for i in range(7):
            x = -11 + i * 3.7
            m.leaf(f'l{i}', (x, 46.5, 0), (x + 1.6 * math.sin(i * 2), 46.5 + (4 if i % 2 else -4.5), 2 * math.cos(i * 1.7)), 2.0, (0, 0, -1), 'leaf', bend=.5)
        m.thread('r', [(0, 44.6, 0), (.5 * s, 40, 0), (.9 * s, 35.5, 0)], .8, 'twine')
        for i in range(3):
            m.ring_of(f'k{i}', (.9 * s, 34.8 - i * .9, 0), 2.1, .7, .8, 'twine', 10)
        for i in range(2):
            m.ring_of(f'q{i}', (0, 45.4, 0 + i), 2.2, .7, .7, 'twine', 10, (1, 0, .2 * i))
        m.loop('h', (.9 * s, 1.5, 0), 5.2, .5, 'yellow_light', normal=(0, 1, .1), segs=20)
    return frames('The Hanged Man comes true', 6, build)


@cards
def true_death():
    """Death: a creature with less than a fifth of its health dies. A skull under a black hood stands behind it, the scythe sweeps through. Frames 0 to 9, front to the target."""
    from creature_kit import skull

    def build(m, f):
        t = f / 9
        k = math.sin(math.pi * min(1, .1 + .92 * t)) ** .6 + .02
        c = V((0, 32, 8 - 4 * t))
        skull(m, 's', c, 1.15 * k, 'bone', 'void', jaw=8 + 16 * t)
        rows = []
        for q, (y, r) in enumerate(((5.6, 1), (4.6, 4.4), (0, 6.2), (-6, 7.4), (-17, 10.5), (-27, 12))):
            rows.append([c + V((math.sin(a) * r, y, math.cos(a) * r + (1.4 if q < 3 else 0))) * k for a in np.linspace(-2.15, 2.15, 12)])
        m.skin('h', rows, 'black', closed=False, back='void', lap=1.06, lap_h=1.05)
        a = lerp(2.0, -1.2, ease(.2, .8, t))
        d = V((math.sin(a), .55, -math.cos(a) * .8))
        g = c + V((0, -10, -7)) * k
        e = g + unit(d) * 22 * k
        m.slab('p', e, g - unit(d) * 13 * k, 1.1 * k, 1.1 * k, (0, 0, -1), 'wood_dark')
        side = unit(np.cross(d, (0, 1, 0)))
        line = through([e, e + side * 9 * k - V((0, 1, 0)) * 1.5 * k, e + side * 17 * k - V((0, 6, 0)) * k], 7)
        for i in range(7):
            m.slab(f'b{i}', line[i], line[i + 1], (3.6 * (1 - i / 7.4)) * k, .5 * k, d, 'steel', ext=.2)
        for s in (-1, 1):
            m.fist(f'f{s}', c + V((s * 7, -9 - s * 2, -6)) * k, (-s * .7, -.2, -.5), (0, 0, 1), 4.4 * k, 'bone', .7, 1.0, s, None)
    return frames('Death comes true', 10, build)


@cards
def true_temperance():
    """Temperance: you heal. Water runs from one cup into the other over your head and comes down round you, warm and golden. Frames run."""
    def build(m, f):
        t = f / 6
        for s, y, a in ((-1, 45, -.9), (1, 37, .25)):
            with m.turned(place((s * 7, y, 0), z=math.degrees(a))):
                lathe(m, f'c{s}', [(2.9, 3.6), (2.3, .8), (.6, -.4), (.5, -2.6), (1.9, -3.2)], 'gold', 9, back='gold_dark')
        pts = through([(-4.4, 46.4, 0), (-1, 46, 0), (3, 43.5, 0), (6.4, 40.6, 0)], 8)
        for i in range(8):
            w = 1.3 + .35 * math.sin((i / 8 * 2 - t) * TAU)
            m.slab(f'w{i}', pts[i], pts[i + 1], w, w * .8, (0, 0, -1), 'yellow_light' if i % 3 else 'white_light', ext=.1)
        for i in range(16):
            q = (t + i * .382) % 1
            p = polar(i / 16 + .1 * math.sin(i), 8.5, 38 - 38 * q)
            z = .9 * math.sin(math.pi * q) + .04
            m.slab(f'd{i}', p + V((0, 1.6 * z, 0)), p, .6 * z, .6 * z, polar(i / 16, 1), 'yellow_light')
            m.stud(f'e{i}', tuple(p), .55 * z, 'yellow_light')
    return frames('Temperance comes true', 6, build)


@cards
def true_the_devil():
    """The Devil: it strikes whoever stands nearest. A chain round its neck, a pair of goat's horns over its head, red light in its eyes. Worn. Frames glide."""
    def build(m, f):
        t = f / 6
        s_ = math.sin(t * TAU)
        for s in (-1, 1):
            m.limb(f'h{s}', [(s * 2.6, 32.6, 0), (s * 5.4, 36.5, 1), (s * 8.6, 38.4, 2.4), (s * 9.6, 43 + .4 * s_, 1.4)], 1.7, .25, 'bone_dark', 7, n=6)
            for i in range(3):
                m.ring_of(f'r{s}{i}', (s * (3.6 + i * 1.7), 34.2 + i * 1.7, .5 + i * .6), 1.55 - .25 * i, .35, .4, 'black_edge', 8, (s * .7, .7, .2))
            m.stud(f'e{s}', (s * 1.8, 28.4, -4.4), .75 + .15 * s_, 'red_light')
        m.ring_of('c', (0, 24, 0), 4.3, 1.4, 1.0, 'iron', 14)
        m.chain('k', [(0, 23.6, -4.6), (1.5 * s_, 18, -8.5), (3, 11, -10), (2 + 1.5 * s_, 4, -9), (0, .8, -6)], 1.3, .45, 'iron_edge', 11)
        rays(m, 'p', (0, 40, 3), 5, 4, 6.4, .9, 'red_light', seed=1)
        m.star('s', (0, 40, 3), 3.2, 'red_light', 5, w=.9, thick=.5, spin=.1)
    return frames('The Devil comes true', 6, build)


@cards
def true_the_tower():
    """The Tower: a second later lightning strikes. A small tower of stone stands on the target's shadow, is struck, its crown flies off, it breaks. Frames 0 to 11; lightning at frame 6 (tick 20 if you show it for 40)."""
    def build(m, f):
        t = f / 11
        q = ease(.52, 1, t)
        up = ease(0, .3, t)
        for i in range(5):
            y0 = i * 7 * up
            off = V((math.sin(i * 2.2), .15 * i, math.cos(i * 1.7))) * q * (4 + 5 * i) - V((0, y0 * q * q, 0))
            with m.turned(place(tuple(off), z=40 * q * (1 if i % 2 else -1) * i / 4, about=(0, y0 + 3, 0))):
                lathe(m, f'w{i}', [(6.4 - .3 * i, y0 + 7 * up + .1), (6.7 - .3 * i, y0)], 'stone', 10, back='stone_dark')
                m.brick(f'o{i}', (-1, y0 + 2 * up, -7), (1, y0 + 5 * up, -5.6), 'lamp' if t < .55 else 'ember')
        c = V((6 * q, 36 * up + 16 * math.sin(math.pi * q) - 34 * q * q, -5 * q))
        with m.turned(place(tuple(c), z=-75 * q)):
            lathe(m, 'c', [(6.4, 4), (6.0, 0)], 'gold', 10, back='gold_dark')
            for i in range(6):
                m.fang(f'z{i}', tuple(polar(i / 6, 6.2, 3.6)), (0, 1, 0), 3.6, 2.6, 'gold')
        on = max(.03, math.exp(-((f - 6.4) / 1.3) ** 2))
        pts = [(6, 92, 2), (1, 76, 0), (7, 64, 1), (-2, 52, -1), (3, 44, 0), (0, 34, 0)]
        for i, (a, b) in enumerate(zip(pts, pts[1:])):
            m.slab(f'b{i}', a, b, 2.2 * on, 2.0 * on, (0, 0, -1), 'bolt', ext=.4 * on)
            m.slab(f'g{i}', a, b, 5 * on, 4.4 * on, (.2, 0, -1), 'bolt_thin', ext=.4 * on)
        fire(m, 'f', (0, 1, 0), 6 * q + .1, 12 * math.sin(math.pi * q) + .1, t * 3, 7, 3, core=False)
    return frames('The Tower comes true', 12, build)


@cards
@looks('g')
def true_the_star():
    """The Star: it glows, through walls too. One large star with eight points over its head, seven small ones round it. Frames glide."""
    def build(m, f):
        t = f / 6
        k = 1 + .08 * math.sin(t * TAU)
        m.star('s', (0, 0, 0), 6.4 * k, 'yellow_light', 8, w=2.2, thick=1.2, short=.5, core='white_light')
        for i in range(7):
            a = (i / 7 + t / 7) * TAU
            q = 1 + .3 * math.sin((t + i / 7) * TAU)
            m.star(f'q{i}', (math.sin(a) * 9.6, math.cos(a) * 9.6, 0), 1.7 * q, 'yellow_light', 4, thick=.5)
    return frames('The Star comes true', 6, build)


@cards
@looks('g')
def true_the_moon():
    """The Moon: it closes an eye. An old moon with a sleeping face over the target, one of its eyes shuts, drops of gold fall. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        k = math.sin(math.pi * min(1, .1 + t * .95)) ** .5
        r = 8 * k + .1
        n = 14
        for i in range(n):
            a, b = (i / n * .66 - .33) * TAU, ((i + 1) / n * .66 - .33) * TAU
            w = 5.4 * k * math.sin(math.pi * (i + .5) / n) ** .8 + .1
            p, q = V((-math.cos(a) * -r, math.sin(a) * r, 0)), V((-math.cos(b) * -r, math.sin(b) * r, 0))
            m.slab(f'm{i}', p * .8, q * .8, w, 1.5 * k, (0, 0, -1), 'yellow', ext=.35)
        o = 1 - ease(.3, .7, t)
        small_eye(m, 'e', (3.6 * k, 2.2 * k, -1.2), 3.6 * k + .05, o)
        m.ray('n', (2.4 * k, 1.4 * k, -.6), (.2 * k, -1.2 * k, -.6), 1.6 * k, 'yellow', 1.0 * k, parts=2)
        m.slab('l', (1.8 * k, -2.8 * k, -.9), (4.2 * k, -3.2 * k, -.9), .5 * k, .5 * k, (0, 0, -1), 'yellow_dark')
        for i in range(9):
            q = (t * 1.4 + i * .381) % 1
            p = V(((i % 5 - 2) * 3.0, -8 - 10 * q, math.sin(i * 3) * 2))
            z = .8 * math.sin(math.pi * q) * k + .03
            m.slab(f'd{i}', p + V((0, 1.5 * z, 0)), p, .7 * z, .7 * z, (0, 0, -1), 'yellow_light')
        rays(m, 'r', (0, 0, 1.2), 14, r * 1.15, r * 1.75, .8 * k + .02, 'yellow_light', seed=4)
    return frames('The Moon comes true', 10, build)


@cards
def true_the_sun():
    """The Sun: it burns for 4 seconds. A sun with a calm face rises behind its shoulders, its rays turn, flames run over the body. Worn. Frames glide."""
    def build(m, f):
        t = f / 6
        c = V((0, 36, 5))
        ball(m, 'b', tuple(c), 6, 'sun', 10, 6)
        for i in range(16):
            a = (i / 16 + t / 8) * TAU
            d = V((math.sin(a), math.cos(a), 0))
            wave = i % 2
            tip = c + d * (12.6 if wave else 10.6)
            m.ray(f'r{i}', c + d * 6.2, tip, 2.4 if wave else 1.8, 'sun_core' if wave else 'yellow_light', .8, parts=3)
        for s in (-1, 1):
            m.slab(f'e{s}', tuple(c + V((s * 1.3, .8, -5.9))), tuple(c + V((s * 3.2, 1.0, -5.5))), .5, .4, (0, 0, -1), 'ember')
        m.slab('l', tuple(c + V((-1.6, -2.2, -5.7))), tuple(c + V((1.6, -2.2, -5.7))), .6, .4, (0, 0, -1), 'ember')
        for i, (x, y) in enumerate(((-4, 6), (4, 10), (0, 15), (-5, 20), (5, 22))):
            fire(m, f'f{i}', (x, y, -1 + 2 * (i % 2)), 2.0, 7.5, t + i * .3, 4, i, core=i % 2 == 0)
    return frames('The Sun comes true', 6, build)


@cards
@looks('gs')
def true_judgement():
    """Judgement: 40% of what your cards did in the last ten seconds, once more. A trumpet of light over the target, the pale cards of those seconds rise out of the ground round it and burst. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        k = math.sin(math.pi * min(1, .1 + t)) ** .6 + .02
        with m.turned(place((0, 47, -6), x=52)):
            lathe(m, 't', [(4.6 * k, 0), (2.2 * k, 2.6 * k), (1.1 * k, 6 * k), (.8 * k, 15 * k)], 'gold', 10, back='yellow_light')
            m.ring_of('q', (0, 9 * k, 0), 1.5 * k, 1.1 * k, .6 * k, 'gold_dark', 10)
        for i in range(3):
            q = max(0, min(1, t * 1.6 - i * .2))
            m.ring_of(f'w{i}', (0, 42 - 30 * q, 0), 3 + 10 * q, .4, .9 * math.sin(math.pi * q) + .03, 'yellow_thin', 20)
        for i in range(6):
            q = ease(i * .06, .6 + i * .06, t)
            z = 1.04 - ease(.7, 1, t)
            p = polar(i / 6 + .04, 11, -6 + 22 * q)
            card(m, f'c{i}', FACES[(4, 7, 19, 13, 8, 18)[i]], tuple(p), (0, 1, 0), polar(i / 6 + .04, 1), 6.4 * z)
            rays(m, f'r{i}', tuple(p), 5, 1, 1 + 8 * ease(.65, 1, t), .7 * math.sin(math.pi * ease(.6, 1, t)) + .02, 'yellow_light', tuple(polar(i / 6 + .04, 1)), seed=i)
    return frames('Judgement comes true', 10, build)


@cards
@looks('gs')
def true_the_world():
    """The World: the card hits every enemy you can see. A wreath grows out from you, four small lights ride on it, cards fly off it to all sides. Lies flat round you. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        r = lerp(8, 44, ease(0, 1, t))
        z = 1.04 - ease(.7, 1, t)
        m.ring_of('a', (0, 12, 0), r, .8 * z, 1.2 * z, 'leaf', 32)
        for i in range(32):
            a = i / 32
            p = polar(a, r, 12)
            d = unit(polar(a + .25, 1) + polar(a, .9 if i % 2 else -.9) + V((0, .4, 0)))
            m.leaf(f'l{i}', tuple(p), tuple(p + d * 5 * z), 2.0 * z, (0, 1, 0), 'leaf', bend=.3)
        for i in range(4):
            m.stud(f's{i}', tuple(polar(i / 4 + t * .1, r, 13)), 1.7 * z, ('light_red', 'light_blue', 'light_yellow', 'light_green')[i])
        for i in range(12):
            p = polar(i / 12 + .02, r * 1.12, 12)
            card(m, f'c{i}', FACES[(i * 5 + 1) % 22], tuple(p), polar(i / 12 + .02, 1), (0, 1, 0), 6 * z)
    return frames('The World comes true', 10, build)


@cards
@looks('gs')
def card_thread():
    """From Sequence 5 on it hangs on a thread: the black thread by which a card comes back, 1 block long to the front. Frames glide."""
    def build(m, f):
        for i in range(8):
            p = lambda q: V((.5 * math.sin((q + f / 4) * TAU), .4 * math.cos((q * 1.5 + f / 4) * TAU), -16 * q))
            m.slab(f't{i}', p(i / 8), p((i + 1) / 8), .3, .3, (0, 1, 0), 'thread' if i % 2 else 'thread_seen', ext=.05)
    return frames('a card on a thread', 4, build)
