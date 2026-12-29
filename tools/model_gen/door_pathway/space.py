"""Shelf 'space': key 5. Blink, the coordinate, the invisible hand, the six doors of Exile, the nine places of Wander, the rift, nine planets,
Collapse, and Another World with its ten rules. A place behind a door is one picture in ways.py, a rule is one line in RULES."""
import math

import numpy as np

import ways
from common import LOOKS_OF_DOORS, door, flat_person, foot_of, ground, outline_of, planet, slit, spark_star, top_of
from kit import TAU, V, Thing, add, ball, frames, lathe, lerp, lid, place, polar, pose, shelf, states, through, together, unit
from tricks import crystal, tongues

space = shelf('space')


# ------------------------------------------------------------------ Blink, Coordinate

@space
def blink():
    """Blink: a tall thin tear of light where you were (and where you will be), a shape folds into it. Frames 0 open, 1 2 3 it snaps shut."""
    def build(m, f):
        w = (1, .6, .22, .02)[f]
        m.crack('t', [(1.5 * w, 36, 0), (-2 * w, 27, 0), (2.6 * w, 18, 0), (-2.2 * w, 9, 0), (1.2 * w, 0, 0)], 7 * w + .1, 'white_light', 1.2, power=.6)
        m.crack('u', [(1.5 * w, 38, .8), (-2 * w, 27, .8), (2.6 * w, 18, .8), (-2.2 * w, 9, .8), (1.2 * w, -1, .8)], 13 * w + .2, 'space_thin', .6, power=.5)
        for i in range(8):
            y = 2 + i * 4.6
            s = (-1) ** i
            m.slab(f'l{i}', (s * (3 + 17 * w), y, 0), (s * 2.2 * w, y, 0), .7, .5, (0, 0, -1), ('space_light', 'starlight')[i % 2])
        spark_star(m, 's', (0, 18, 0), 9 + 7 * (1 - w), 'space_light', 6, 2, (1, 2.2))
    return frames('a tear of light, gone', 4, build)


@space
def coordinate():
    """A Coordinate: a star with a long spike pinned into the ground, a round of numbers without digits round it. Frames 0 1 2 turn."""
    def build(m, f):
        with m.turned(place((0, 15, 0), y=f * 30)):
            for n in (0, 1):
                m.star(f's{n}', (0, 0, 0), 7, 'space_light', w=3.2, thick=1.3, normal=(n, 0, n - 1), core='white_light')
        m.fang('p', (0, 9.5, 0), (0, -1, 0), 9.5, 1.7, 'silver')
        m.ring_of('c', (0, 9.6, 0), 1.5, 1.0, .8, 'brass_bright', 8)
        ground(m, 'g', '@ring_anchor', 24, .12)
        for i in range(3):
            m.loop(f'o{i}', (0, 15, 0), 9.4 + i * .7, .4, 'space', polar(i / 3 + f * .06, 1, .7 * (i - 1)), segs=20)
    return frames('a coordinate', 3, build)


@space
def coordinate_far():
    """A coordinate seen from far: a violet star that stands on the horizon and shines through everything, turned to you."""
    m = Thing('a far coordinate')
    m.star('s', (0, 0, 0), 7, 'space_light', w=2.6, thick=.6, core='white_light')
    m.star('t', (0, 0, .3), 3.6, 'space', w=2.2, thick=.5, spin=TAU / 8)
    m.loop('r', (0, 0, .4), 4.4, .4, 'space_light', segs=16)
    m.ray('l', (0, -6, 0), (0, -13, 0), 1.0, 'space_light', .4, parts=2)
    return m


# ------------------------------------------------------------------ the Invisible Hand

@space
def hand():
    """The Invisible Hand: a great hand of violet glass and starlight, two blocks high, palm to the front. Frames 0 open, 1 half shut, 2 a fist round something."""
    def build(m, f):
        k = (.12, .5, .8)[f]
        m.fist('h', (0, 0, 0), (0, 1, 0), (0, 0, -1), 30, 'space_thin', k, 1, 1, None, thumb=.35 + .4 * k)
        for i in range(7):                                             # small stars at its joints
            p = [(-7, 12, 0), (-2.4, 13.5, 0), (2.4, 13, 0), (7, 11, 0), (9.6, 4, -2), (-4, 2, -1), (4, 2, -1)][i]
            m.star(f's{i}', V(p) + (0, 0, -2.4), 1.7, ('white_light', 'space_light')[i % 2], parts=2)
        m.loop('w', (0, .5, 0), 6.4, 1.4, 'space_light', (0, 1, 0), segs=14)
        for i in range(8):
            m.ray(f'r{i}', polar(i / 8, 6, 0), polar(i / 8 + .04, 4.5, -11 - (i % 3) * 3), 2.2, 'space_thin', .4, polar(i / 8, 1), parts=2)
    return frames('the invisible hand', 3, build)


@space
def hand_arm():
    """The arm behind the hand: one block of a rope of violet light, pointing to the front. Stretch its depth from you to the hand."""
    m = Thing('one block of an arm of light')
    for q in range(3):
        pts = [(math.sin(t * TAU + q * TAU / 3) * 1.5, math.cos(t * TAU + q * TAU / 3) * 1.5, -16 * t) for t in np.linspace(0, 1, 9)]
        for i in range(8):
            m.slab(f't{q}{i}', pts[i + 1], pts[i], .55, .55, (pts[i][0], pts[i][1], 0), ('space', 'space_light', 'starlight_dim')[q], ext=.05)
    return m


@space
def hand_strikes():
    """The hand throws: five long fingers of light rake forward. Frames 0 1 2."""
    def build(m, f):
        for i in range(5):
            x = (i - 2) * 5.0
            z0, z1 = 6 - f * 16, -16 - f * 16
            m.ray(f'f{i}', (x * .7, 3 - abs(i - 2) * 2, z0), (x, 4 - abs(i - 2) * 2.6, z1), 4.4 * (1, .9, .35)[f], ('space_light', 'white_light')[i == 2], 1.2, (0, 1, 0), parts=4)
        m.loop('r', (0, 0, -f * 16), 9 + f * 6, 1.4 * (1, .7, .2)[f], 'space', (0, 0, -1), segs=18)
    return frames('five fingers of light', 3, build)


# ------------------------------------------------------------------ Exile

EXILES = (('storm', 'plain', 'square', 'way_storm', dict(double=True, w=22, h=36), 'double doors, behind them an endless storm'),
          ('frozen_sea', 'nail', 'square', 'way_ice', dict(w=20, h=36, inset=5, deep=6), 'a deeply recessed door, behind it a frozen sea'),
          ('war', 'pattern', 'arch', 'way_war', dict(w=20, h=36), 'a patterned door, behind it an old war'),
          ('darkness', 'thin', 'pointed', 'way_nothing', dict(w=20, h=36), 'a hollow door, behind it nothing'),
          ('meadow', 'golem', 'arch', 'way_meadow', dict(w=20, h=34), 'a garden gate, behind it a meadow'),
          ('treasury', 'nail', 'round', 'way_vault', dict(w=30, h=30), 'a round vault, behind it gold'))

for _n, _look, _shape, _way, _more, _says in EXILES:
    def _exile(n=_n, look=_look, shape=_shape, way=_way, more=_more):
        kind = {**LOOKS_OF_DOORS[look], **({'frame': 'night_stone', 'bar': 3} if n in ('darkness', 'frozen_sea') else {})}

        def build(m, f):
            a = (0, 30, 70, 104)[f]
            door(m, 'd', kind, shape, open_=a, behind='@' + way, **more)
            h = more['h']
            k = f / 3
            if n == 'storm':
                for i in range(6):
                    m.slab(f'x{i}', (-9 + i * 3.6, 8 + i % 3 * 9 - 4, -2 - 12 * k), (-8 + i * 3.6, 8 + i % 3 * 9, -1), .5, .3, (0, 1, 0), 'water')
            elif n == 'frozen_sea':
                for i in range(7):
                    crystal(m, f'x{i}', ((i - 3) * 2.8, 1.5, -2.4), ((i - 3) * 3.4, 2 + (3 + (i * 5) % 6) * (.2 + .8 * k), -4 - 5 * k), 1.8, 'ice', None)
            elif n == 'war':
                for i, (x, z) in enumerate(((-13.5, -3), (13.5, -3.6))):
                    with m.turned(place((x, 0, z), z=(8, -11)[i])):
                        m.limb(f'x{i}', [(0, 0, 0), (0, 30, 0)], .6, .6, 'wood_dark', 6, n=1)
                        m.fang(f'y{i}', (0, 30, 0), (0, 1, 0), 5, 2.4, 'iron')
                        m.panel(f'z{i}', ((-3, 3)[i], 24, 0), (0, 1, 0), (0, 0, -1), 6, 9, 'curtain_red', 'curtain_red')
            elif n == 'darkness':
                for i in range(7):
                    m.ray(f'x{i}', ((i - 3) * 2.4, 4 + i % 3 * 10, -1), ((i - 3) * 4, 3 + i % 3 * 11, -3 - 15 * k), 2.4 * (.1 + .9 * k), 'shadow', .5, (0, 1, 0), parts=3)
            elif n == 'meadow':
                for i in range(9):
                    x = -12 + i * 3
                    m.limb(f'x{i}', [(x, 0, -4), (x + math.sin(i) * .6, 3 + i % 3 * 1.4, -4.4)], .25, .2, 'grass', 5, n=1)
                    m.star(f'y{i}', (x + math.sin(i) * .6, 3.6 + i % 3 * 1.4, -4.5), 1.4, ('paint_ivory', 'conceptualization_light', 'gold')[i % 3], points=6, thick=.4)
            else:
                rnd = np.random.RandomState(2)
                for i in range(12):
                    p = V((-10 + 20 * rnd.rand(), .5 + .6 * (i % 2), -4 - 8 * rnd.rand() * (.3 + .7 * k)))
                    lathe(m, f'x{i}', [(1.4, p[1] + .4), (1.4, p[1])], 'gold', 6, cx=p[0], cz=p[2])
                    lid(m, f'y{i}', (p[0], p[1] + .4, p[2]), 1.4, 'gold', segs=6)
        return frames(f'a door of Exile: {n.replace("_", " ")}', 4, build)
    add(space, 'exile_' + _n, _exile, f'Exile: {_says}. Frames 0 shut to 3 open.')

together('exile_doors', *('exile_' + e[0] for e in EXILES))


@space
def exile_throw():
    """Something is thrown through the door: a cone of torn air that narrows to the pivot. Its wide end to the front, two blocks long. Frames 0 1 2."""
    def build(m, f):
        for i in range(5):
            t = ((i / 5 - f / 15) % 1)
            m.loop(f'r{i}', (0, 0, -2 - t * 30), 2 + t * 13, .4 + 1.3 * t, ('space_light', 'space', 'starlight')[i % 3], (0, 0, -1), segs=18)
        for i in range(12):
            a = i / 12 * TAU + f * .25
            d = V((math.sin(a), math.cos(a), 0))
            m.slab(f'l{i}', d * 13 + (0, 0, -30 + (i % 3) * 5), d * 4 + (0, 0, -10 + (i % 3) * 4), .7, .4, d, 'starlight')
    return frames('drawn through a door', 3, build)


@space
def exiled():
    """The time of an Exile over the door it went through: a dial of twelve small doors that shut one after the other. Frame n of 0 to 12: n are shut."""
    def build(m, f):
        for i in range(12):
            a = i / 12 * TAU
            d = V((math.sin(a), math.cos(a), 0))
            on = i >= f
            with m.turned(place(tuple(d * 11))):
                m.outline(f'o{i}', V([(1.3, -2.1, 0), (1.3, 1, 0), (0, 2.4, 0), (-1.3, 1, 0), (-1.3, -2.1, 0)]), .5, .6, 'brass_bright' if on else 'brass_dark', closed=True)
                m.panel(f'v{i}', (0, -.4, .1), (0, 1, 0), (0, 0, -1), 2.3, 3.2, 'space_light' if on else 'night_deep', 'night_deep')
        m.loop('r', (0, 0, .4), 7.6, .5, 'space', segs=20)
        m.star('s', (0, 0, 0), 4.6, 'space_light' if f < 12 else 'space_dark', core='white_light' if f < 12 else 'space_dark')
    return states('the time of an exile', 13, build)


# ------------------------------------------------------------------ Wander

WANDERS = (('nether', 'netherrack', 'lava', 'square', 'the Nether'), ('end', 'endstone', 'space_light', 'square', 'the End'),
           ('overworld', 'wood', 'grass', 'arch', 'the Overworld'), ('astral', 'night_stone', 'starlight', 'pointed', 'the Astral World'),
           ('mirror', 'silver', 'white_light', 'arch', 'the Mirror World'), ('underworld', 'bone', 'soul_fire', 'pointed', 'the Underworld'),
           ('dream', 'paint_ivory', 'conceptualization_light', 'arch', 'dreams'), ('cosmos', 'void', 'position_light', 'round', 'the Cosmos'),
           ('higher', 'glass', 'space_light', 'square', 'a higher dimension'))

for _n, _stone, _light, _shape, _says in WANDERS:
    def _wander(n=_n, stone=_stone, light=_light, shape=_shape):
        def build(m, f):
            k = (.06, .5, 1, 1)[f]
            w, h = (34, 34) if shape == 'round' else (24, 40)
            pts = V(outline_of(shape, w, h, 2.2))
            m.outline('fr', pts, 4.4, 5, stone)
            m.outline('li', outline_of(shape, w, h, .1), .8, 5.6, light)
            n_ = 12                                                    # the picture opens from the middle
            for i in range(n_):
                x0, x1 = -w / 2 + w * i / n_, -w / 2 + w * (i + 1) / n_
                xm = (x0 + x1) / 2
                lo, hi = foot_of(shape, w, h)(xm), top_of(shape, w, h)(xm)
                mid = (lo + hi) / 2
                a, b = mid - (mid - lo) * k, mid + (hi - mid) * k
                u0, u1 = 1 - (i + 1) / n_, 1 - i / n_
                m.panel(f'v{i}', (xm, (a + b) / 2, .5 + .2 * math.sin(f * 1.7 + i)), (0, 1, 0), (0, 0, -1), w / n_ * 1.02, b - a, ('@way_' + n, u0, 1 - b / h, u1, 1 - a / h), ('@way_' + n, u0, 1 - b / h, u1, 1 - a / h))
            for s in (-1, 1):
                m.star(f's{s}', (s * (w / 2 + 2.2), 3 if shape != 'round' else h / 2, -3.2), 2.8, light, thick=.8)
            m.star('st', (0, h + 2.4, -3.2), 3.6, light, thick=1.0, core='white_light')
            for i in range(10):
                a = i / 10 * math.pi
                r = 1.16 + .08 * math.sin(i * 2 + f * 2)
                m.star(f'g{i}', (math.cos(a) * w / 2 * r * 1.15, h * .5 + math.sin(a) * h * .5 * r, -2 - i % 3), 1.2 * k + .1, light, parts=2)
        return frames(f'a way to {n}', 4, build)
    add(space, 'wander_' + _n, _wander, f'Wander: a gate to {_says}, two and a half blocks high. Frames 0 a slit, 1 it opens, 2 3 open and stirring.')

together('wander_doors', *('wander_' + e[0] for e in WANDERS))


@space
def crowd():
    """The gate for a whole crowd (Make Them Wander, Everywhere): a gate of stars, five blocks wide and four and a half high, rises out of the ground. Frames 0 to 3."""
    def build(m, f):
        k = (.12, .5, .85, 1)[f]
        w, h = 64.0, 62.0
        with m.turned(place((0, -h * (1 - k) * .2, 0))):
            pts = V(outline_of('arch', w, h, 3)) * (1, k, 1)
            m.outline('fr', pts, 7, 6, 'night_stone')
            m.outline('li', V(outline_of('arch', w, h, -.6)) * (1, k, 1), 1.0, 6.6, 'starlight')
            for i, p in enumerate(V(outline_of('arch', w, h, 3))[::2]):
                m.star(f's{i}', p * (1, k, 1) + (0, 0, -3.8), 3.2, 'light_brass', thick=.8)
            t = top_of('arch', w, h)
            for i in range(16):
                x = -w / 2 + w * (i + .5) / 16
                hi = t(x)
                u0, u1 = 1 - (i + 1) / 16, 1 - i / 16
                m.panel(f'v{i}', (x, hi * k / 2, .4), (0, 1, 0), (0, 0, -1), w / 16 * 1.02, hi * k, ('@way_cosmos', u0, 1 - hi / h, u1, 1), ('@way_cosmos', u0, 1 - hi / h, u1, 1))
        for i in range(12):
            m.ray(f'r{i}', (-30 + i * 5.4, 0, -4), (-34 + i * 6.2, .4, -14 - 12 * k), 4 * k, 'light_thin', .3, (0, 1, 0), parts=3)
    return frames('a gate for a crowd', 4, build)


@space
def astral_self():
    """You in the Astral World: a body of starlight joined by fine lines, a silver cord at its back that runs up. Frames 0 1 2 float."""
    def build(m, f):
        with m.turned(place((0, 2 + math.sin(f * 2.1) * .8, 0))):
            m.doll('d', pose('floats'), 'skin_star', head='skin_star')
            m.thread('c', through([(0, 18, 3), (0, 20, 10), (3, 27, 15), (1, 38, 17 + f)], 8), .6, 'silver')
        for i in range(9):
            m.star(f's{i}', polar(i / 9 + f * .04, 11 + i % 3, 5 + (i * 11) % 28), 1.3, ('starlight', 'space_light')[i % 2], parts=2)
    return frames('a body of starlight', 3, build)


@space
def mirror_pane():
    """The Mirror World: a tall pane in a silver frame, your own shape behind it the wrong way round, a crack across. Frames 0 1 2: a ripple runs over it."""
    def build(m, f):
        w, h = 26.0, 44.0
        m.outline('fr', V([(w / 2, 1, 0), (w / 2, h - 6, 0), (w / 4, h, 0), (-w / 4, h, 0), (-w / 2, h - 6, 0), (-w / 2, 1, 0)]), 2.6, 3, 'silver')
        m.panel('g', (0, h / 2, .4), (0, 1, 0), (0, 0, -1), w - 1, h - 3, '@way_mirror', '@way_mirror')
        with m.turned(place((0, 3, -.3))):
            flat_person(m, 'd', 'light_thin', 1.06, (0, .12))
        m.crack('c', [(11, 38, -.5), (5, 31, -.5), (7, 25, -.5), (-3, 17, -.5), (-2, 10, -.5), (-10, 4, -.5)], .9, 'white_light', .3)
        for i in range(2):
            m.loop(f'r{i}', (0, 22, -.8), 3 + f * 4 + i * 3.4, .7 - i * .25, 'silver', segs=18)
        for s in (-1, 1):
            m.star(f's{s}', (s * w / 2, h / 2, -1.8), 2.6, 'white_light')
    return frames('a pane of the Mirror World', 3, build)


@space
def underworld_ground():
    """The Underworld shows through: a round of cracked grey ground, bones and small blue fires, three blocks wide. Frames 0 1 2 flicker."""
    def build(m, f):
        m.disc('v', (0, .12, 0), 24, 'night_deep', (0, 1, 0), segs=16)
        rnd = np.random.RandomState(8)
        for i in range(16):
            a, r = i * 2.39996, 22 * math.sqrt((i + .5) / 16)
            m.disc(f'g{i}', (math.sin(a) * r, .2 + .02 * i, math.cos(a) * r), 4.4 + 2 * rnd.rand(), ('stone_dark', 'char')[i % 2], (0, 1, 0), segs=6)
        tongues(m, 't', [(polar(i / 6, 17, .5), 7 + (i * 3) % 5) for i in range(6)], ('soul_fire', 'soul_fire', 'white_light'), 4, f)
        for i in range(5):
            p = polar(i / 5 + .07, 11, .9)
            m.limb(f'b{i}', [p, p + polar(i * .3, 5, .3)], .6, .6, 'bone', 6, n=1)
            for q, e in enumerate((p, p + polar(i * .3, 5, .3))):
                ball(m, f'k{i}{q}', tuple(e), 1.0, 'bone', 6, 3)
        with m.turned(place((3, 1.8, -5), y=24, x=-14)):
            ball(m, 'sk', (0, 1, 0), 2.6, 'bone', 8, 4)
            for s in (-1, 1):
                m.stud(f'se{s}', (s * 1.0, .9, -2.4), .7, 'void')
    return frames('the Underworld shows through', 3, build)


@space
def dream_bubble():
    """A dream: a bubble as big as a room door with clouds and a small moon in it. Frames 0 1 2 wobble."""
    def build(m, f):
        k = (1, 1.05, .97)[f]
        ball(m, 'o', (0, 18, 0), 17 * k, 'conceptualization_thin', 14, 7, tall=1 / k)
        for i in range(6):
            a = i / 6 + f * .03
            for q in range(3):
                ball(m, f'c{i}{q}', tuple(polar(a + q * .035, 9, 9 + (i * 7) % 14 + q % 2)), 2.8 - q * .5, 'paint_ivory', 6, 3, .1, i, .7)
        with m.turned(place((0, 25, 0), y=f * 20)):
            m.arch('m', [(math.cos(a) * 4, math.sin(a) * 4, 0) for a in np.linspace(-2.2, 1.0, 8)], 1.8, 1.2, 'light_brass')
        for i in range(8):
            m.star(f's{i}', polar(i / 8 - f * .02, 12, 6 + (i * 5) % 22), 1.3, 'white_light', parts=2)
    return frames('a dream in a bubble', 3, build)


# ------------------------------------------------------------------ Space Tearing

@space
def rift():
    """Space Tearing: a rift, four blocks long, that stands in the air: black with stars in it, violet flesh at its lips. Frames 0 a hair, 1 2 it gapes, 3 it heals."""
    def build(m, f):
        k = (.05, .75, 1, .25)[f]
        n = 22
        rnd = np.random.RandomState(3)
        line = [(33 - 66 * i / n, 4 * math.sin(i * .55) + 1.6 * (i % 2)) for i in range(n + 1)]
        jag = .8 + .4 * rnd.rand(n + 1)
        half = lambda t: 11 * k * math.sin(math.pi * t) ** .7 * jag[int(round(t * n))] + .12
        slit(m, 'a', line, half, '@tear_inside', 'space_light', .8 + .5 * k, depth=1.4)
        for i in range(1, n, 2):                                       # flesh of space hangs from its lips
            x, y = line[i]
            for s in (-1, 1):
                p = V((x, y + s * half(i / n), -.2))
                l = (3 + 6 * rnd.rand()) * k
                m.ray(f'f{i}{s}', p, p + (rnd.rand() * 3 - 1.5, s * l + .05 * s, 0), 2.6 * k + .1, 'rift_flesh', .7, parts=2)
                m.ray(f'g{i}{s}', p, p + (rnd.rand() - .5, -s * l * .8 - .05 * s, -.4), 1.6 * k + .1, 'rift_flesh', .7, parts=2)
        for i in range(9):
            m.star(f's{i}', ((i - 4) * 7.4, math.sin(i * 2.2) * 5 * k, -.7), 1.4 * k + .1, 'starlight', parts=2)
    return frames('a rift', 4, build)


@space
def rift_flies():
    """The cut on its way: a thin crescent of torn space, three blocks wide, flying to the front. Frames 0 1 2 flicker."""
    def build(m, f):
        for q, (look, w, r) in enumerate((('void', 4.6, 24), ('space_light', 1.3, 25), ('space_thin', 7, 21))):
            for i in range(14):
                a, b = lerp(-.2, .2, i / 14), lerp(-.2, .2, (i + 1) / 14)
                k = math.sin(math.pi * (i + .5) / 14) ** .8
                off = V((0, 0, 24))
                jag = .7 * math.sin(i * 2.3 + f * 2) * (q == 1)
                m.slab(f'c{q}{i}', polar(b, r + jag, 0) + off, polar(a, r + jag, 0) + off, w * k, .5 + .3 * (q == 1), (0, 1, 0), look, ext=.1)
        for i in range(6):
            x = (i - 2.5) * 6
            m.slab(f't{i}', (x, 0, 10 + (i * 5 + f * 3) % 9), (x * .96, 0, 3), .5, .4, (0, 1, 0), 'starlight')
    return frames('a cut through space', 3, build)


@space
def rift_ground():
    """The cut across a whole field at Sequence 1 and 0: a chasm of stars in the ground, one piece of four blocks, running to the front (lay them end to end). Frames 0 to 2 it opens."""
    def build(m, f):
        k = (.12, .65, 1)[f]
        rnd = np.random.RandomState(12)
        n = 12
        wl, wr = 6 + 6 * rnd.rand(n + 1), 6 + 6 * rnd.rand(n + 1)
        wl[-1], wr[-1] = wl[0], wr[0]
        for i in range(n):
            z0, z1 = -64 * i / n, -64 * (i + 1) / n
            a, b = (wl[i] + wl[i + 1]) / 2 * k, (wr[i] + wr[i + 1]) / 2 * k
            m.panel(f'v{i}', ((a - b) / 2, .25, (z0 + z1) / 2), (0, 0, -1), (0, 1, 0), a + b, 64 / n * 1.02, ('@tear_inside', 0, 1 - (i + 1) / n, 1, 1 - i / n), ('@tear_inside', 0, 1 - (i + 1) / n, 1, 1 - i / n))
            for s, w in ((1, wl), (-1, wr)):
                p, q = V((s * w[i] * k, .5, z0)), V((s * w[i + 1] * k, .5, z1))
                m.slab(f'l{i}{s}', q, p, 1.2, 1.0, (0, 1, 0), 'space_light', ext=.2)
                if i % 2:
                    m.ray(f'r{i}{s}', p, p + (s * (5 + 6 * rnd.rand()) * k, .1, -3), 2 * k, 'void', .4, (0, 1, 0), parts=2)
                    m.ray(f'h{i}{s}', p, p + (s * 1.5, 13 * k * rnd.rand() + 2, 0), 2.4 * k, 'space_thin', .4, (0, 0, -1), parts=2)
    return frames('a chasm of stars', 3, build)


# ------------------------------------------------------------------ Nine Planets, Collapse

PLANETS = tuple(ways.PLANETS)

for _i, _pn in enumerate(PLANETS):
    def _planet(n=_pn, i=_i):
        def build(m, f):
            with m.turned(place((0, 0, 0), y=f * 30, z=12)):
                planet(m, 'p', (0, 0, 0), 7, n, ring=n == 'gold', tilt=16)
        return frames(f'the planet {n}', 3, build)
    add(space, 'planet_' + _pn, _planet, f'Nine Planets: number {_i + 1}, of {_pn}, seven eighths of a block across' + (', with a ring (the real one of a Sequence 1 mob wears it).' if _pn == 'gold' else '.') + ' Frames 0 1 2 turn.')

together('planets', *('planet_' + p for p in PLANETS))


@space
def planet_orbit():
    """The rings the nine planets run on: three thin circles of light, tilted, eight blocks wide (scale them)."""
    m = Thing('the orbits of nine planets')
    for i, (tx, tz, r) in enumerate(((10, 6, 64), (-14, 9, 52), (6, -18, 40))):
        with m.turned(place((0, 0, 0), x=tx, z=tz)):
            m.loop(f'o{i}', (0, 0, 0), r, .5, ('space_light', 'starlight', 'position_light')[i], (0, 1, 0), segs=48)
            for q in range(12):
                m.star(f's{i}{q}', polar(q / 12, r, 0), 1.6, 'starlight', normal=(0, 1, 0), parts=2)
    return m


@space
def planet_falls():
    """A planet comes down: the tail of fire and stars behind it, pointing up and back (+Z and up); put the planet at the pivot. Frames 0 1 2."""
    def build(m, f):
        back = unit(V((0, .8, 1)))
        for i in range(12):
            a = i / 12 * TAU + f * .2
            side = V((math.sin(a), math.cos(a) * .7, -math.cos(a) * .55))
            l = 24 + ((i * 7 + f * 5) % 13)
            m.ray(f'r{i}', side * 6.4 + back * 1, side * 2 + back * l, 5, ('flame', 'space_light', 'flame_deep', 'starlight')[i % 4], 1, side, parts=3, power=.7)
        m.loop('b', -back * 5, 8.4, 1.6, 'white_light', back, segs=16)
        for i in range(8):
            t = ((i / 8 + f * .12) % 1)
            m.star(f's{i}', back * (10 + 34 * t) + V((math.sin(i * 2.4) * 6, 0, math.cos(i * 2.4) * 3)), 2 * (1.1 - t), 'starlight', parts=2)
    return frames('a planet comes down', 3, build)


@space
def planet_breaks():
    """It strikes: the planet bursts into plates, a crater of light. Frames 0 to 4."""
    def build(m, f):
        t = (.05, .35, .65, .9, 1.15)[f]
        rnd = np.random.RandomState(33)
        for i in range(22):
            y = 1 - 2 * (i + .5) / 22
            a = i * 2.39996
            d = V((math.cos(a) * math.sqrt(1 - y * y), y * .8 + .35, math.sin(a) * math.sqrt(1 - y * y)))
            p = V((0, 5, 0)) + d * (6 + 34 * t * (.6 + .6 * rnd.rand())) - (0, 16 * t * t, 0)
            s = (3.6 + 2.4 * rnd.rand()) * (1.1 - .7 * t)
            with m.turned(place(tuple(p), x=rnd.rand() * 360 + 160 * t, y=rnd.rand() * 360, z=200 * t)):
                m.brick(f'p{i}', (-s, -s * .3, -s * .8), (s, s * .3, s * .8), 'ember', {'up': ('stone_dark', 'pole_ember')[i % 2], 'down': 'flame'})
        for i in range(3):
            m.loop(f'r{i}', (0, .6 + i * .4, 0), (6 + 52 * t) * (1 - i * .22), max(.1, (5 - 4 * t) * (1 - i * .25)), ('white_light', 'space_light', 'flame')[i], (0, 1, 0), segs=26)
        for i in range(12):
            d = polar(i / 12, 1, .8 + .4 * (i % 2))
            m.ray(f'l{i}', d * 5, d * (8 + 34 * t), max(.1, 6 * (1.1 - t)), ('white_light', 'space_light')[i % 2], .8, polar(i / 12, 1, -.6), parts=2)
    return frames('a planet bursts', 5, build)


@space
def closing_ball():
    """Collapse: a ball of space closes over something, plates of night and violet light run together. Two blocks round. Frames 0 wide apart to 4 a point, 5 it is gone in a flash."""
    def build(m, f):
        k = (1.7, 1.25, 1, .6, .16, .05)[f]
        r = 18 * k
        rows, n = 6, 10
        for i in range(rows):
            for j in range(n):
                th0, th1 = math.pi * i / rows, math.pi * (i + 1) / rows
                th, a = (th0 + th1) / 2, (j + .5 * (i % 2)) / n
                d = V((math.sin(a * TAU) * math.sin(th), math.cos(th), -math.cos(a * TAU) * math.sin(th)))
                fill = min(1, 1.25 / k ** 1.5) * .96 if f < 3 else .98
                up = unit(V((0, 1, 0)) - d * d[1])
                m.panel(f'p{i}{j}', d * r, up, d, TAU * r * math.sin(th) / n * fill, math.pi * r / rows * fill, 'night' if (i + j) % 3 else 'space_dark', 'space_light')
        for i in range(3):
            m.loop(f'e{i}', (0, 0, 0), r * 1.06, .7 * min(1, k) + .05, 'space_light', V((math.sin(i * 2), .6 * i - .4, math.cos(i * 2))), segs=20)
        b = (.02, .02, .02, .1, .5, 1)[f]
        for q in range(3):
            m.star(f's{q}', (0, 0, 0), 34 * b, 'white_light', w=5 * b, thick=2 * b, normal=((0, 0, -1), (1, 0, 0), (0, 1, 0))[q])
    return frames('a ball of space that closes', 6, build)


# ------------------------------------------------------------------ Another World

RULES = ('no_way_out', 'no_distance', 'no_names', 'no_ground', 'no_healing', 'no_second_time', 'no_light', 'no_weapon', 'no_hurry', 'no_end')


def rule_sign(m, which, look='white_light', dim='space_light'):
    """What a rule takes away, as a sign in the front plane, about nine high."""
    if which == 'no_way_out':
        m.outline('a', V([(2.4, -4, 0), (2.4, 2, 0), (0, 4.2, 0), (-2.4, 2, 0), (-2.4, -4, 0)]), .9, .8, look, closed=True)
        m.stud('b', (-1.2, -.4, -.3), .6, dim)
    elif which == 'no_distance':
        m.slab('a', (3.4, 0, 0), (-3.4, 0, 0), .8, .8, (0, 0, -1), look)
        for s in (-1, 1):
            m.ray(f'b{s}', (s * 1.6, 0, 0), (s * 4.6, 0, 0), 3.4, look, .8, parts=3)
    elif which == 'no_names':
        m.outline('a', V([(4, -2, 0), (4, 2, 0), (-3, 2, 0), (-4.4, 0, 0), (-3, -2, 0)]), .8, .8, look, closed=True)
        for i in range(2):
            m.slab(f'b{i}', (2.8, .7 - i * 1.5, 0), (-1.8 + i, .7 - i * 1.5, 0), .6, .6, (0, 0, -1), dim)
    elif which == 'no_ground':
        for i in range(4):
            m.slab(f'a{i}', (-3.6 + i * 2.5 + .9, -2 - (i % 2) * 1.2, 0), (-3.6 + i * 2.5 - .9, -2 - (i % 2) * 1.2, 0), 1.3, .8, (0, 0, -1), dim)
        m.ray('b', (0, 4, 0), (0, -1, 0), 2.6, look, .8, parts=3)
    elif which == 'no_healing':
        m.outline('a', V([(0, -3.8, 0), (3.6, .2, 0), (3.2, 2.6, 0), (1.6, 3.2, 0), (0, 1.8, 0), (-1.6, 3.2, 0), (-3.2, 2.6, 0), (-3.6, .2, 0)]), .9, .8, look, closed=True)
        m.crack('b', [(.4, 2, -.3), (-.8, .4, -.3), (.8, -1, -.3), (0, -3, -.3)], .9, dim, .6)
    elif which == 'no_second_time':
        m.loop('a', (0, 0, 0), 3.4, .9, look, segs=14, a0=.1, a1=.93)
        m.ray('b', (2.2, 2.0, 0), (2.2, 5.0, 0), 2.6, look, .8, (0, 0, -1), parts=3)
        m.slab('c', (0, 1.4, 0), (0, -1.4, 0), .8, .7, (0, 0, -1), dim)
    elif which == 'no_light':
        m.disc('a', (0, 0, 0), 2.2, dim, segs=10)
        for i in range(8):
            a = i / 8 * TAU
            d = V((math.sin(a), math.cos(a), 0))
            m.slab(f'b{i}', d * 4.6, d * 3.1, .8, .7, (0, 0, -1), look)
    elif which == 'no_weapon':
        m.fang('a', (0, -1.4, 0), (0, 1, 0), 6, 1.5, look)
        m.slab('b', (2.2, -1.6, 0), (-2.2, -1.6, 0), .9, 1, (0, 0, -1), look)
        m.slab('c', (0, -4.4, 0), (0, -1.8, 0), .8, .8, (0, 0, -1), dim)
    elif which == 'no_hurry':
        for s in (-1, 1):
            m.slab(f'a{s}', (2.6, s * 4, 0), (-2.6, s * 4, 0), .9, .9, (0, 0, -1), look)
            m.outline(f'b{s}', V([(2.2, s * 3.6, 0), (0, 0, 0), (-2.2, s * 3.6, 0)]), .7, .7, look)
        m.ray('c', (0, -3.5, 0), (0, -1.2, 0), 3, dim, .6, parts=2)
    else:
        for s in (-1, 1):
            m.loop(f'a{s}', (s * 2.3, 0, 0), 2.1, .9, look if s > 0 else dim, segs=12)


for _r in RULES:
    def _rule(r=_r):
        def build(m, f):
            m.loop('o', (0, 0, .3), 7.4, .9, 'space_light', deep=.8, segs=24)
            m.loop('p', (0, 0, .5), 8.6, .4, 'starlight', deep=.5, segs=24)
            rule_sign(m, r)
            if r not in ('no_end', 'no_second_time'):
                m.slab('x', (4.6, 4.6, -.9), (-4.6, -4.6, -.9), 1.0, .6, (0, 0, -1), 'curtain_red')
            for i in range(4):
                a = i / 4 * TAU + f * .26
                m.star(f's{i}', V((math.sin(a), math.cos(a), 0)) * 8.6, 1.9, 'white_light', parts=2)
        return frames(f'the rule: {r.replace("_", " ")}', 3, build)
    add(space, 'rule_' + _r, _rule, f'Another World, the rule "{_r.replace("_", " ").capitalize()}", as a sign that hangs in its sky. Frames 0 1 2 turn.')

together('rules', *('rule_' + r for r in RULES))


@space
def world_edge():
    """The edge of Another World (and of your kingdom): one wall of it, three blocks wide and five high, night sky between thin pillars, front to -Z (inside).
    Frames 0 to 3 it rises out of the ground."""
    def build(m, f):
        k = (.06, .45, .85, 1)[f]
        w, h = 48.0, 80.0
        m.panel('v', (0, h * k / 2, .4), (0, 1, 0), (0, 0, -1), w, h * k, ('@sky_wide', 0, 1 - k, 1, 1), ('@sky_wide', 0, 1 - k, 1, 1))
        for i in range(4):
            x = -w / 2 + w * (i + .5) / 4
            m.outline(f'a{i}', V([(x + 5, 0, 0), (x + 5, (h - 18) * k, 0), (x, (h - 6) * k, 0), (x - 5, (h - 18) * k, 0), (x - 5, 0, 0)]), .7, .8, 'space_light')
            m.star(f's{i}', (x, (h - 1) * k, -.4), 2.6, 'light_brass', thick=.6)
        m.brick('b', (-w / 2, 0, -1.2), (w / 2, 1.8, 1.2), 'night_stone', {'up': 'night_edge'})
        m.slab('t', (w / 2, h * k, 0), (-w / 2, h * k, 0), .9, .9, (0, 0, -1), 'space_light')
    return frames('the edge of another world', 4, build)


@space
def world_door():
    """The one way out of it: a small plain door in a heap of night, its keyhole shines. Frames 0 shut to 3 open."""
    def build(m, f):
        door(m, 'd', 'star', 'pointed', 18, 34, (0, 24, 66, 104)[f], behind='@way_light', frame='night_stone')
        for i in range(8):
            a = -.36 + i * .1
            ball(m, f'b{i}', tuple(polar(a + .5, 13, 1.6)), 4 + (i * 3) % 3, 'night_deep', 7, 4, .2, i, .7)
        m.loop('r', (0, .4, -8), 9 + f * 2, .9, 'space_light', (0, 1, 0), segs=16)
    return frames('the way out', 4, build)


@space
def world_ring():
    """The mark on the ground where Another World opens, eight blocks wide (scale it): your kingdom's ring with nine small planets on it. Frames 0 1 2."""
    def build(m, f):
        ground(m, 'g', '@ring_kingdom', 128 * (.3, .75, 1)[f], .15)
        for i in range(9):
            planet(m, f'p{i}', polar(i / 9 + f * .03, 60 * (.3, .75, 1)[f], 4), 2.6, PLANETS[i], segs=6)
        m.loop('r', (0, .5, 0), 66 * (.3, .75, 1)[f], 1.4, 'space_light', (0, 1, 0), segs=40)
    return frames('the ring of a kingdom', 3, build)


@space
def everywhere():
    """Everywhere: you at every place at once: seven shapes of light in a round, each in another pose, joined to one star in the middle. Frames 0 1 2 come up."""
    def build(m, f):
        k = (.1, .6, 1)[f]
        for i, p in enumerate(((0, 0), (.3, .1), (0, .8), (.55, 0), (.8, .8), (.2, .5), (.5, .5))):
            at = polar(i / 7, 40, 0)
            with m.turned(place(tuple(at), y=-i / 7 * 360 + 180, size=.2 + .8 * k)):
                flat_person(m, f'd{i}', 'space_light' if i % 2 else 'starlight', lift=p)
            m.slab(f'l{i}', at * (.86, 1, .86) + (0, 18 * k, 0), (0, 20, 0), .4, .4, (0, 1, 0), 'starlight')
        for n in (0, 1):
            m.star(f's{n}', (0, 20, 0), 9 * k, 'white_light', normal=(n, 0, n - 1), core='space_light')
        m.loop('r', (0, .4, 0), 40, 1.0, 'space_light', (0, 1, 0), segs=36)
    return frames('at every place at once', 3, build)
