"""What key 7 and Sequence 0 eat: every rule and every concept as a thing with a mouthful gone (shelf 'highest'), carved with carve.py.
Two blocks high and wide at size 1; frames: 0 whole, 1 one mouthful gone, 2 two, 3 what is left. The same signs as the small pictures of the wheel.

    light fire gravity healing edges armour shots passage                          the rules: a sun, a flame, an apple that falls, a stitched heart,
                                                                                   a sword, a breastplate, a target, a door
    emotions memories spirit consciousness day_night good_evil order disaster      the concepts: two masks, a portrait, a ghost, a head with one eye,
                                                                                   sun and moon, a heart with two wings, scales, a volcano
    flesh blood world                                                              the other dishes of the Third Layer: a heart, a goblet, a piece of the world
    mind                                                                           Digest Your Own Mind: a brain
"""
import math

import numpy as np

from carve import bitten
from textures import Ink, smooth, soft_noise  # noqa: F401

TAU = math.tau
GOLD, STEEL, BONE_ = '5A3410 A86C1E E6A93A FFDC7C FFF8D8', '2A2F3C 5A6478 98A4B8 D4DCE8 FFFFFF', '7A6748 BBA67E E6D8B6 FBF4E0 FFFFFF'
STONE, WOOD = '2C2A30 55525C 86838C B8B5BA E8E6E4', '3A1E0E 6E4020 A86A34 D89A58 F6CE94'


def ring_of(n, r0, r1, wide, x=16, y=16, turn=0.0, bend=0.0):
    """Rays: n triangles from r0 out to r1 (a number or one of its number)."""
    def draw(ink):
        for i in range(n):
            a, far = TAU * i / n + turn, r1(i) if callable(r1) else r1
            p = lambda ang, r: (x + r * math.sin(ang), y - r * math.cos(ang))
            if bend and i % 2:
                ink.line([p(a + bend * math.sin(t * 6.3), r0 + (far - r0) * t) for t in np.linspace(0, 1, 9)], lambda t: wide * r0 * 1.7 * (1 - t) + .5)
            else:
                ink.poly([p(a - wide, r0), p(a, far), p(a + wide, r0)])
    return draw


# ------------------------------------------------------------------ the rules

def light(c):
    c.put(ring_of(16, 8.0, lambda i: 13.4 if i % 2 else 15.8, .17, bend=.10), '7A3E0A D98414 FFC234 FFF0A0', 1.6, 1.4, rim=.35)
    c.put(lambda k: k.oval(16, 16, 9.4), '7A3E0A C8740E F0A01E FFD050', 2.2, .9, rim=.3)
    c.put(lambda k: k.oval(16, 16, 8.4), 'B86A0C F6A81C FFD248 FFF0A0 FFFFF0', 4.6, 8, base=1.8, gloss=.35)
    for e in (-1, 1):                                                  # it sleeps
        c.sink(lambda k: k.curve([(16 + e * 1.6, 14.2), (16 + e * 3.2, 15.5), (16 + e * 5.0, 14.2)], .8), .8, .42)
        c.sink(lambda k: k.curve([(16 + e * 1.5, 12.2), (16 + e * 3.4, 11.2), (16 + e * 5.4, 12.2)], .5), .3, .62)
        c.paint(lambda k: k.oval(16 + e * 5.1, 18.0, 1.5, 1.1), 'F0782A', .5)
    c.put(lambda k: k.poly([(15.6, 13), (16.4, 13), (17.2, 17.2), (14.8, 17.2)]), 'D88A14 FFD85A FFF6C0', 1.0, 1, base=6.0, rim=.1)
    c.sink(lambda k: k.curve([(13, 19.2), (14.6, 20.5), (16, 20.1), (17.4, 20.5), (19, 19.2)], .85), .8, .42)


def fire(c):
    c.put(lambda k: k.blob([(16.5, .8), (18.2, 5), (17.8, 9), (21, 12), (22.6, 8.2), (25.6, 14), (26.4, 20), (23.4, 27), (16, 30.6), (8.8, 27.4), (5.6, 20.6), (7.0, 13.8), (9.6, 9.8), (10.6, 13.4), (13, 11.4), (13.2, 6)]),
          '8A1A0A D43A12 F4701C FFA03A', 3.6, 5, gloss=.1, rim=.25)
    c.put(lambda k: k.blob([(16.2, 9.6), (17.6, 14.2), (20.6, 16.6), (21.4, 14.4), (23, 20.4), (21, 26.4), (16, 28.8), (11, 26.4), (9.0, 21), (10.6, 17), (12.2, 18.4), (14.4, 14.6)]), 'E06014 FF9420 FFC244 FFE070', 1.8, 3, base=3.0, gloss=.1, rim=.15)
    c.put(lambda k: k.blob([(16.4, 17.6), (18.6, 21.4), (19, 25), (16, 27.6), (13, 25), (13.4, 21.6)]), 'FFC23A FFE88A FFFFF0', 1.4, 2.4, base=4.6, gloss=.2, rim=.1)
    for x, y, r in ((6.4, 8.4, 1.1), (25.4, 5.2, 1.2), (9.6, 4.0, .8)):  # sparks
        c.put(lambda k: k.poly([(x, y - r * 1.5), (x + r, y), (x, y + r * 1.5), (x - r, y)]), 'E06014 FFB030 FFF0A0', 1.2, .8, rim=.1)


def gravity(c):
    for x, a, b in ((7.4, 2.4, 9.4), (24.6, 1.6, 8.0), (4.6, 7.6, 13.4), (27.4, 6.2, 12.2)):      # it falls
        c.put(lambda k: k.line([(x, a), (x, b)], 1.25), '9AA6B8 D6DEE8 FFFFFF', 1.2, .7, rim=.2)
    c.put(lambda k: k.curve([(16.6, 9.4), (16.2, 6.4), (17.4, 3.0)], 1.3), WOOD, 2.4, .8, base=.8)
    c.put(lambda k: k.blob([(17.2, 5.6), (20, 2.6), (24.6, 2.4), (22.4, 6.2), (19, 7.2)]), '1E4A18 3E8428 74BC40 C4EC8A', 1.8, 2, base=1.4)
    c.sink(lambda k: k.line([(17.8, 5.9), (23, 3.2)], .4), .2, .6)
    c.put(lambda k: k.blob([(16, 8.4), (19.6, 6.9), (24.4, 8.9), (25.8, 14), (23.4, 20.6), (19, 24.2), (16, 23.4), (13, 24.2), (8.6, 20.6), (6.2, 14), (7.6, 8.9), (12.4, 6.9)]), '4A0A16 98182A D43440 F27068 FFD8C8', 6.4, 9, gloss=.32)
    c.paint(lambda k: k.oval(16, 8.8, 2.6, 1.0), '5A1018', .7)
    c.paint(lambda k: k.blob([(10.2, 10.6), (12.2, 9.8), (11.2, 13.2), (9.6, 15.4), (9.0, 13)]), 'FFF4EC', .8)
    for i, y in enumerate((26.0, 28.6)):                               # and down it must
        c.put(lambda k: k.line([(11.4 + i * 1.6, y - .6), (16, y + 1.8 - i * .4), (20.6 - i * 1.6, y - .6)], 1.7), GOLD, 2.0, .9, rim=.35)


def heart_line(k, x=16, y=16, s=1.0):
    k.blob([(x + a * s, y + b * s) for a, b in ((0, -7.2), (3.2, -11.6), (8.2, -12.2), (12.6, -8.8), (13.2, -3.4), (9.8, 3.4), (4.8, 8.8), (0, 13.2), (-4.8, 8.8), (-9.8, 3.4), (-13.2, -3.4), (-12.6, -8.8), (-8.2, -12.2), (-3.2, -11.6))])


def healing(c):
    c.put(heart_line, '5A1830 A8385A E0708C F8A8B4 FFE8E8', 6.0, 9, gloss=.25)
    c.sink(lambda k: k.curve([(10.4, 8.6), (13.6, 12.6), (15.4, 16.6), (19.2, 20.4), (20.6, 24.0)], .9), 1.0, .42)          # it was torn, and somebody sewed it
    for x, y, a in ((11.6, 10.2, -38), (13.9, 13.4, -30), (15.6, 16.8, -36), (18.0, 19.4, -46), (20.2, 22.4, -22)):
        dx, dy = 2.5 * math.cos(math.radians(a)), 2.5 * math.sin(math.radians(a))
        c.put(lambda k: k.line([(x - dx, y - dy), (x + dx, y + dy)], 1.0), 'C8B898 F4ECD8 FFFFFF', 1.0, .6, base=5.0, rim=.2)
    c.paint(lambda k: k.blob([(6.6, 7.6), (9.4, 6.2), (8.4, 9.6), (6.2, 12.4), (5.4, 10.2)]), 'FFFFFF', .75)


def edges(c):
    at = lambda s, o: (6.2 + s * .7071 + o * .7071, 25.8 - s * .7071 + o * .7071)           # s along the blade from its guard, o to its lower side
    c.put(lambda k: k.poly([at(1, -3.0), at(24, -2.8), at(30.4, 0), at(24, 2.8), at(1, 3.0)]), '3A4254 7E8AA0 C0CAD8 F2F6FA FFFFFF', 3.0, 2.8, gloss=.4, rim=.2)
    c.paint(lambda k: k.poly([at(1, .1), at(30.2, .05), at(24, 2.8), at(1, 3.0)]), '4A5468 8C98AE', .55, light=smooth(6, 28, c.x))
    c.sink(lambda k: k.line([at(1, 0), at(20, 0)], .8), .6, .62)
    c.paint(lambda k: k.line([at(2, -2.5), at(23.6, -2.3), at(29.4, 0)], .55), 'FFFFFF', .9)
    c.put(lambda k: k.line([at(-6.6, 0), at(0, 0)], 2.5), WOOD, 2.6, 1.3)
    for s in (-5.6, -3.8, -2.0):
        c.sink(lambda k: k.line([at(s, -1.4), at(s + .7, 1.4)], .5), .5, .5)
    c.put(lambda k: k.curve([at(1.2, -6.8), at(-.2, -4.4), at(.3, 0), at(-.2, 4.4), at(1.2, 6.8)], 2.4), GOLD, 3.4, 1.2, base=.5)
    c.put(lambda k: k.oval(*at(-7.4, 0), 2.0), GOLD, 3.4, 2)
    c.put(lambda k: k.oval(*at(.4, 0), 1.2), '5A1020 A8324A F08CA0', 1.6, 1.2, base=3.4)


def armour(c):
    c.put(lambda k: k.blob([(7.6, 4.6), (12, 3.2), (13.2, 6.4), (16, 7.8), (18.8, 6.4), (20, 3.2), (24.4, 4.6), (26.0, 10.4), (24.4, 14.2), (25.0, 19.4), (22.8, 26.2), (16, 28.8), (9.2, 26.2), (7.0, 19.4), (7.6, 14.2), (6.0, 10.4)]), STEEL, 5.2, 7, gloss=.3)
    for e in (-1, 1):
        c.put(lambda k: k.blob([(16 + e * 6.6, 3.8), (16 + e * 10.6, 2.6), (16 + e * 14.4, 5.4), (16 + e * 15, 10.6), (16 + e * 12.4, 13.2), (16 + e * 8.8, 10.8)]), STEEL, 3.8, 3.6, base=1.0, gloss=.35)
        for i in (0, 1):
            c.sink(lambda k: k.curve([(16 + e * (8.2 + i * 1.6), 5.4 + i * 3), (16 + e * (11.4 + i * .8), 5.6 + i * 2.6), (16 + e * (14 + i * .2), 7.6 + i * 2.4)], .5), .5, .5)
        c.sink(lambda k: k.curve([(16 + e * .8, 14.0), (16 + e * 4.6, 15.8), (16 + e * 8.0, 13.2)], .7), .7, .5)
        c.sink(lambda k: k.curve([(16 + e * .6, 21.4), (16 + e * 4.6, 22.0), (16 + e * 8.0, 20.4)], .5), .5, .6)
        c.paint(lambda k: k.oval(16 + e * 4.4 - 1, 10.8, 1.8, 1.4), 'FFFFFF', .5)
    c.sink(lambda k: k.line([(16, 8.4), (16, 27.6)], .6), .6, .5)
    c.put(lambda k: k.curve([(11.6, 4.2), (13.0, 7.2), (16, 8.8), (19, 7.2), (20.4, 4.2)], 1.3), GOLD, 1.6, .7, base=3.0)
    c.put(lambda k: k.curve([(7.6, 20.2), (11, 24.2), (16, 25.4), (21, 24.2), (24.4, 20.2)], 1.5), GOLD, 1.4, .8, base=3.4)


def shots(c):
    for i, (r, col) in enumerate(((13.4, '6A1224 A82A3E D84A58 F6909A'), (10.4, BONE_), (7.4, '6A1224 A82A3E D84A58 F6909A'), (4.4, BONE_), (1.9, '6A1224 C02A3E FF7080'))):
        c.put(lambda k: k.oval(16.6, 15.4, r), col, 1.2, 1.0, base=1.0 + i * .5, rim=.35, gloss=.2)
    c.put(lambda k: k.line([(3.6, 28.4), (17.2, 14.8)], 1.6), WOOD, 2.0, .8, base=5.0)                                     # it always finds its mark
    c.put(lambda k: k.poly([(18.6, 13.4), (13.6, 14.8), (17.2, 18.4)]), STEEL, 2.0, 1.2, base=4.6)
    for d in (0, 2.0, 4.0):
        c.put(lambda k: k.poly([(3.2 + d, 26.6 - d), (1.0 + d, 23.6 - d), (2.6 + d, 23.4 - d), (5.4 + d, 26.4 - d)]), '8A1A2C D8404E FF9A98', 1.6, .8, base=4.6, rim=.2)
        c.put(lambda k: k.poly([(5.4 + d, 28.8 - d), (8.4 + d, 31.0 - d), (8.6 + d, 29.4 - d), (5.6 + d, 26.6 - d)]), '8A1A2C D8404E FF9A98', 1.6, .8, base=4.6, rim=.2)


def passage(c):
    c.put(lambda k: k.poly([(4, 30.4), (4, 14), (5.0, 9), (8, 4.8), (12, 2.4), (16, 1.6), (20, 2.4), (24, 4.8), (27, 9), (28, 14), (28, 30.4)]), STONE, 4.2, 2.4, gloss=.15, scale=3, grain=.2)
    for a, b in (((4, 22), (8.4, 22)), ((4, 15), (8.4, 15.4)), ((23.6, 22), (28, 22)), ((23.6, 15.4), (28, 15)), ((6.2, 7.6), (10, 10.6)), ((25.8, 7.6), (22, 10.6)), ((12, 2.6), (13.4, 7)), ((20, 2.6), (18.6, 7))):
        c.sink(lambda k: k.line([a, b], .7), 1.0, .42)
    c.put(lambda k: k.poly([(8.8, 30.4), (8.8, 14.6), (10, 10.6), (13, 7.8), (16, 6.9), (19, 7.8), (22, 10.6), (23.2, 14.6), (23.2, 30.4)]), '1A0828 2E1048 4A1C78', .8, .8, base=.8, rim=.6)
    x, y = c.x - 16, (c.y - 18) / 1.35
    r, a = np.hypot(x, y), np.arctan2(y, x)
    arms = .5 + .5 * np.sin(a * 2 + r * 1.5)
    c.paint(lambda k: k.poly([(9.4, 30.4), (9.4, 14.8), (10.6, 11), (13.2, 8.4), (16, 7.6), (18.8, 8.4), (21.4, 11), (22.6, 14.8), (22.6, 30.4)]), '2A0C4A 5A24A0 9A50E0 D8A8FF FFFFFF', 1, light=arms * .62 + .5 * smooth(5, 0, r) + .04)
    c.put(lambda k: k.poly([(13.4, 1.0), (18.6, 1.0), (17.8, 7.4), (14.2, 7.4)]), STONE, 5.2, 1.4, gloss=.2)
    c.put(lambda k: k.poly([(2.8, 28.6), (29.2, 28.6), (29.2, 31.4), (2.8, 31.4)]), STONE, 5.4, 1.4, gloss=.1)


# ------------------------------------------------------------------ the concepts

def _mask_line(x, y, s, tilt):
    a = math.radians(tilt)
    return [(x + s * (p * math.cos(a) - q * math.sin(a)), y + s * (p * math.sin(a) + q * math.cos(a))) for p, q in ((-7, -8), (-3.4, -6.8), (0, -6.4), (3.4, -6.8), (7, -8), (7.8, -1), (6, 5.6), (0, 10.4), (-6, 5.6), (-7.8, -1))]


def _on(x, y, s, tilt):
    a = math.radians(tilt)
    return lambda p, q: (x + s * (p * math.cos(a) - q * math.sin(a)), y + s * (p * math.sin(a) + q * math.cos(a)))


def emotions(c):
    m = _on(21.6, 19.0, 1.08, 13)                                      # behind: the one that weeps
    c.put(lambda k: k.blob(_mask_line(21.6, 19.0, 1.08, 13)), '3A0A1C 7E1E38 B83A54 E07A88 FFC8C8', 4.4, 6.5, gloss=.25)
    for e in (-1, 1):
        c.sink(lambda k: k.blob([m(e * 1.4, -1.2), m(e * 3.6, -2.6), m(e * 5.6, -.6), m(e * 3.6, .4)]), 3, .12)
        c.put(lambda k: k.drop(*m(e * 3.8, 1.2), .95), '4A9CD8 A8E0FF FFFFFF', 1.0, .8, base=3.6, rim=.1)
    c.sink(lambda k: k.blob([m(-3.8, 6.4), m(-2, 4.2), m(0, 3.6), m(2, 4.2), m(3.8, 6.4), m(2, 5.8), m(0, 5.2), m(-2, 5.8)]), 3, .12)
    n = _on(10.8, 12.4, 1.24, -9)                                      # before it: the one that laughs
    c.put(lambda k: k.blob(_mask_line(10.8, 12.4, 1.24, -9)), '6A5638 B49E76 E4D6B4 FBF4E0 FFFFFF', 5.6, 7.5, base=1.6, gloss=.25)
    for e in (-1, 1):
        c.sink(lambda k: k.curve([n(e * 1.5, -1.4), n(e * 3.4, -3.4), n(e * 5.4, -1.4)], 1.5), 3, .12)
        c.paint(lambda k: k.oval(*n(e * 4.6, 1.6), 1.4, 1.0), 'E8707A', .6)
    c.sink(lambda k: k.blob([n(-4.4, 2.4), n(0, 3.8), n(4.4, 2.4), n(3, 6.2), n(0, 7.8), n(-3, 6.2)]), 3, .12)
    c.paint(lambda k: k.line([n(-3.2, 3.6), n(0, 4.8), n(3.2, 3.6)], 1.0), 'FFFFFF', .8)


def memories(c):
    c.put(lambda k: k.line([(9.5, 6), (16, .9), (22.5, 6)], .7), GOLD, .9, .5)
    c.put(lambda k: k.poly([(3.6, 5), (28.4, 5), (28.4, 30.6), (3.6, 30.6)]), '3A1E0C 8A5220 C88A3C F0C070 FFF0C0', 4.4, 2.2, gloss=.25)
    for x, y in ((4.4, 5.8), (27.6, 5.8), (4.4, 29.8), (27.6, 29.8)):
        c.put(lambda k: k.oval(x, y, 2.2), GOLD, 2.6, 1.8, base=2.8)
    c.put(lambda k: k.poly([(7.6, 9), (24.4, 9), (24.4, 26.6), (7.6, 26.6)]), 'A88850 D8BC84 F4E4B8 FFF8E0', .5, .5, base=2.2, rim=.7, scale=7, light=-.03 * np.hypot(c.x - 16, c.y - 16) + .15)
    c.paint(lambda k: k.poly([(8, 9.4), (24, 9.4), (24, 26.2), (8, 26.2)]), '8A6A44 C8A870 F0DCA8', .55, light=smooth(14, 2, np.hypot(c.x - 16, (c.y - 15) * .9)))
    inside = lambda k: k.poly([(8, 9.4), (24, 9.4), (24, 26.2), (8, 26.2)])
    for draw, col in ((lambda k: k.blob([(16, 20.4), (21.6, 21.8), (23.6, 26.6), (23.6, 27.6), (8.4, 27.6), (8.4, 26.6), (10.4, 21.8)]), '4A2A22 6A3E30'), (lambda k: k.poly([(14.6, 17), (17.4, 17), (17.6, 21.4), (14.4, 21.4)]), '5E3628'),
                      (lambda k: k.oval(16, 15.2, 3.5, 4.2), '6A4232 8A5A42'), (lambda k: k.blob([(12.0, 15.4), (12.2, 11.6), (16, 9.8), (20.0, 11.6), (20.2, 16.4), (19.0, 13.4), (16, 12.6), (13.2, 13.4)]), '3A1C16')):
        c.paint(draw, col, .92, on=inside)                             # somebody whose face one cannot quite recall


def spirit(c):
    c.put(lambda k: k.blob([(16, 1.4), (22.6, 3.4), (26, 9.4), (26.4, 17), (27.4, 25), (28.6, 30.2), (24.6, 28.4), (22.2, 31), (19, 28.0), (16, 31.2), (13, 28.0), (9.8, 31), (7.4, 28.4), (3.4, 30.2), (4.6, 25), (5.6, 17), (6, 9.4), (9.4, 3.4)]),
          '4A8CA8 86C8DC C4EEF6 F4FFFF FFFFFF', 6.4, 10, gloss=.2, rim=.35)
    for e in (-1, 1):
        c.sink(lambda k: k.oval(16 + e * 4.1, 12.4, 1.9, 2.9), 2.4, .08)
        c.paint(lambda k: k.oval(16 + e * 4.1 - .5, 11.2, .6, .8), 'FFFFFF')
        c.put(lambda k: k.blob([(16 + e * 9.4, 15.6), (16 + e * 13.6, 14.0), (16 + e * 14.6, 17.0), (16 + e * 12.4, 19.4), (16 + e * 9.4, 19)]), '4A8CA8 86C8DC D4F4FA FFFFFF', 3.0, 2.4, base=2.2, rim=.25)
    c.sink(lambda k: k.oval(16, 19.6, 1.7, 2.6), 2.4, .08)


def consciousness(c):
    face = [(13.4, 1.8), (20, 2.4), (25.4, 6), (27.4, 12), (26.2, 18), (23.6, 22), (23.8, 30.6), (11.6, 30.6), (11.4, 26.8), (7.6, 26.4), (6.4, 24.2), (6.8, 21.6), (5.6, 20.6), (6.6, 19.4), (3.4, 17.6), (6.0, 13.4), (5.8, 8.4), (8.6, 4.0)]
    c.put(lambda k: k.blob(face), '1E2048 3E4486 6C74BC A6AEE6 E4E8FF', 5.8, 9, gloss=.2)
    for i, r in enumerate((10.0, 8.4)):                                # what goes on in there: rings of thought
        c.sink(lambda k: k.arc(17, 12, r, r * .82, 200 + i * 40, 350 + i * 60, .5), .5, .62)
    c.put(lambda k: k.blob([(8.6, 12.4), (12, 8.2), (17, 6.6), (22, 8.2), (25.2, 12.4), (22, 16.4), (17, 18), (12, 16.4)]), BONE_, 2.6, 4, base=4.0, gloss=.3, rim=.6)
    c.put(lambda k: k.oval(17, 12.3, 4.4), '5A1808 C84A10 FF9A2C FFD880', 1.6, 3, base=5.6, gloss=.2, rim=.5)
    c.paint(lambda k: k.oval(17, 12.3, 1.8), '0A0408')
    c.paint(lambda k: k.oval(15.6, 10.8, 1.0), 'FFFFFF')
    c.sink(lambda k: k.curve([(6.8, 22.4), (9.4, 22.6), (10.6, 22.0)], .6), .6, .5)


def day_night(c):
    c.put(ring_of(16, 8.0, lambda i: 13.6 if i % 2 else 15.6, .17), '7A3E0A D98414 FFC234 FFF0A0', 1.6, 1.4, rim=.3)
    right = c.x > 16
    c.h = np.where(right, 0, c.h)
    for x, y, r in ((27.6, 6.4, 2.0), (30, 14.6, 1.3), (28.4, 23.4, 1.7), (22.6, 2.6, 1.3), (22.8, 29.6, 1.3)):        # stars on the other side
        c.put(lambda k: k.poly([(x + (r if i % 2 == 0 else r * .36) * math.sin(TAU * i / 8), y - (r if i % 2 == 0 else r * .36) * math.cos(TAU * i / 8)) for i in range(8)]), '8088C8 D8E0FF FFFFFF', 1.2, .7, rim=.1)
    disc = lambda k: k.oval(16, 16, 10.0)
    inside = c._mask(disc)
    c.put(inside & ~right, 'B86A0C F6A81C FFD248 FFF0A0 FFFFF0', 5.0, 9, gloss=.35)
    c.put(inside & right, '1A1E4A 3A4488 7884C0 C4CCF0 F4F6FF', 5.0, 9, gloss=.25)
    for x, y, r in ((21, 11.2, 1.9), (19.6, 18.6, 1.4), (22.8, 17.8, 1.0), (20.4, 23, 1.2)):
        c.sink(lambda k: k.oval(x, y, r), .9, .62)
    c.sink(lambda k: k.curve([(9.4, 14.2), (11.2, 15.6), (13.4, 14.2)], .8), .8, .42)                          # one half sleeps, the other wakes
    c.sink(lambda k: k.oval(20, 14.6, 1.9, 1.3), .5, .2)
    c.paint(lambda k: k.oval(20, 14.6, .9), 'F0F4FF')
    c.sink(lambda k: k.line([(16, 6.2), (16, 25.8)], .5), .8, .4)
    c.sink(lambda k: k.curve([(12.6, 20.0), (16, 21.2), (19.4, 20.0)], .8), .7, .4)


def good_evil(c):
    feather = lambda k, y, long, w: k.blob([(14, y + 1), (9.6, y - w), (14 - long, y - w * 1.9), (13 - long, y - w * .5), (9.6, y + w * .7)])
    for y, long, w in ((23.0, 8.0, 1.7), (19.6, 11.0, 2.0), (15.8, 13.2, 2.2), (11.8, 13.8, 2.4)):                            # a wing of feathers ...
        c.put(lambda k: feather(k, y, long, w), '7C86A0 C0CADC F4F8FF FFFFFF', 2.2, 1.6, rim=.4)
    c.put(lambda k: k.poly([(17, 13), (21.4, 5.4), (30.6, 1.4), (31.6, 8.4), (29.0, 11.6), (31.4, 16.2), (28.0, 17.2), (28.8, 22.6), (24.4, 21.4), (22.4, 25.4), (17, 21)]), '12060E 3A1226 70203E A04060', 1.6, 2.2, rim=.25)      # ... and one of skin
    for a in ((30.4, 1.8), (31.0, 16.0), (28.4, 22.2)):
        c.put(lambda k: k.line([(18, 15), (21.8, 6.2) if a[1] < 4 else (23.4, 13), a], .9), '1E0A14 4A1C2C 7A3A4A', 1.4, .5, base=.9)
    half = c._mask(lambda k: heart_line(k, 16, 18.2, .74))
    crack = 16 + 2.0 * (np.abs(((c.y * .23) % 1) - .5) * 2 - .5)
    c.put(half & (c.x < crack - .25), '8A8472 C8C2AC F2ECDA FFFFFF', 5.6, 7, base=1.4, gloss=.25)
    c.put(half & (c.x > crack + .25), '16040C 4A0E22 8A1C38 C84860 F4A0A8', 5.6, 7, base=1.4, gloss=.25)
    c.put(lambda k: k.oval(11.2, 5.4, 5.0, 1.7, 1.0), GOLD, 1.6, .7, base=2.0, rim=.2)
    c.put(lambda k: k.poly([(18.4, 10.6), (19.2, 7.0), (22.4, 4.0), (22.6, 7.6), (22.0, 11.0)]), '2A0A14 6A2030 B85A60', 2.2, 1.2, base=3.0)


def order(c):
    c.put(lambda k: k.poly([(9, 30.8), (23, 30.8), (21, 28), (11, 28)]), GOLD, 4.4, 1.6)
    c.put(lambda k: k.line([(16, 4), (16, 29)], 2.0), GOLD, 4.2, 1.0)
    c.put(lambda k: k.oval(16, 27, 3.0, 1.5), GOLD, 4.6, 1.4)
    for e in (-1, 1):
        x = 16 + e * 10.6
        for q in (-4.6, 4.6):
            c.put(lambda k: k.line([(x, 7.6), (x + q, 19.6)], .55), GOLD, 1.0, .4)
        c.put(lambda k: k.line([(16, 6.6), (16 + e * 5.4, 6.0), (x, 7.6)], 1.7), GOLD, 3.0, .9, base=.6)
        c.put(lambda k: k.oval(x, 7.4, 1.4), GOLD, 3.4, 1.2, base=.6)
        c.put(lambda k: k.blob([(x - 5.4, 19.4), (x, 19.0), (x + 5.4, 19.4), (x + 3.8, 23.2), (x, 24.6), (x - 3.8, 23.2)]), GOLD, 4.4, 3)
        c.sink(lambda k: k.line([(x - 4.8, 20.2), (x + 4.8, 20.2)], .45), .5, .5)
    c.put(lambda k: k.oval(16, 4.2, 2.5), GOLD, 5.4, 2.2)
    c.put(lambda k: k.oval(16, 4.2, 1.1), '3A4ADC 8CA0FF FFFFFF', 1.0, .9, base=5.4)


def disaster(c):
    c.put(lambda k: k.poly([(1.6, 30.8), (8.0, 21), (12, 13.6), (20, 13.6), (24, 21), (30.4, 30.8)]), '1C1418 4A3A3E 7A6462 A89088 D8C8BC', 4.6, 6, gloss=.1, scale=3, grain=.28)
    c.put(lambda k: k.blob([(12, 14.6), (16, 12.6), (20, 14.6), (19.2, 19), (21.4, 24.4), (20.0, 26.2), (17.4, 21.6), (16.4, 28.2), (14.6, 28.4), (14.6, 21), (12.0, 24.4), (11.2, 22.4), (13.2, 18)]), 'B82A08 F0641A FFA82E FFE88A', 1.6, 1.5, base=3.4, gloss=.1, rim=.15)
    for x, y, r in ((12, 7.8, 4.4), (20.4, 7.4, 4.6), (16, 4.8, 4.4), (25, 5.2, 3.0), (7.6, 5.4, 3.0), (16.4, 9.4, 3.8)):
        c.put(lambda k: k.oval(x, y, r, r * .86), '2A2228 544A50 847A7E B8AEAE', 4.2, r, over=False, gloss=.1, grain=.2)
    c.put(lambda k: k.poly([(26.6, 7.6), (22.2, 15.4), (25.0, 15.2), (22.4, 23), (30.2, 13.0), (27, 13.2), (30, 7.6)]), 'F0A818 FFE860 FFFFFF', 2.0, .9, base=3.6, rim=.2)
    for x, y, r in ((5.4, 13.4, 1.2), (9.0, 11.6, 1.0), (3.4, 19.4, .9)):
        c.put(lambda k: k.oval(x, y, r), '5A1408 E05A18 FFC040', 1.6, 1, rim=.4)


# ------------------------------------------------------------------ the other dishes, and one's own mind

def flesh(c):
    c.put(heart_line, '4A0612 9A1024 D8263A F85A5C FFC0B0', 7.0, 9.5, gloss=.3)
    c.paint(lambda k: k.blob([(5.8, 8.4), (8.8, 6.0), (11.4, 6.6), (8.6, 9.4), (6.4, 13.0), (5.0, 11)]), 'FFF0EC', .9)
    c.paint(lambda k: k.oval(20.4, 7.6, 1.6, 1.1), 'FFD8D0', .8)


def blood(c):
    """Of the vine, let us say."""
    c.put(lambda k: k.poly([(9.6, 31), (22.4, 31), (19.6, 28.4), (12.4, 28.4)]), GOLD, 4.4, 1.6)
    c.put(lambda k: k.poly([(14.8, 18), (17.2, 18), (17.6, 29), (14.4, 29)]), GOLD, 3.8, 1.2)
    c.put(lambda k: k.oval(16, 23.2, 2.6, 1.6), GOLD, 5.0, 1.8)
    c.put(lambda k: k.blob([(6.4, 4.8), (16, 6.0), (25.6, 4.8), (25.0, 11.6), (21.2, 17.4), (16, 19.4), (10.8, 17.4), (7.0, 11.6)]), GOLD, 6.2, 8, gloss=.3)
    for x in (10.6, 16, 21.4):
        c.put(lambda k: k.poly([(x, 9.6), (x + 1.7, 12), (x, 14.6), (x - 1.7, 12)]), '5A0A1C B02840 FF90A0', 1.0, 1, base=5.0, rim=.3)
    c.put(lambda k: k.oval(16, 4.6, 9.8, 2.5), GOLD, 2.0, 1.0, base=2.6)
    c.put(lambda k: k.oval(16, 4.5, 8.3, 1.7), '3A0612 7E1228 C02E44 F08C90', .4, .5, base=3.4, rim=.4)
    c.put(lambda k: k.drop(8.2, 7.2, 1.5), '7E1228 C82E44 FFA8A8', 1.4, 1.0, base=4.0, rim=.2)


def world(c):
    """A piece of it as everybody knows it: grass on earth, and the stone under it."""
    a, b, d, e, f, g, h = (16, 1.4), (29.6, 8), (16, 14.6), (2.4, 8), (29.6, 23.4), (16, 30.6), (2.4, 23.4)
    n = soft_noise(c.h.shape[1], c.h.shape[0], 4, 71)
    chunk = np.floor(c.x * 1.0) * 13.7 + np.floor(c.y * 1.0) * 7.3
    bits = np.mod(np.sin(chunk) * 43758.5, 1)
    c.put(lambda k: k.poly([e, d, g, h]), '24160C 4E321E 7A5232 A67A4E', 3.6, .8, rim=.35, light=(bits - .5) * .34 + .08, tilt=0)
    c.put(lambda k: k.poly([d, b, f, g]), '1C100A 3E2818 5E3E26 80582E', 3.6, .8, rim=.35, light=(bits - .5) * .34 - .12)
    c.put(lambda k: k.poly([a, b, d, e]), '2E5A1C 4E8C2C 7ABC44 B4E47A', 4.6, .8, rim=.3, light=(bits - .5) * .4 + .1)
    side = c.y - (14.6 - np.abs(c.x - 16) * (6.6 / 13.6))
    hang = 2.4 + 1.6 * (np.mod(np.sin(np.floor(c.x * 1.0) * 5.1) * 917.3, 1))
    for left in (True, False):
        c.paint(((c.x < 16) == left) & (side > 0) & (side < hang), '3E7A24 64A438' if left else '2A5818 447A28', 1, light=bits)
    under = side > 10.4 + 1.4 * np.sin(c.x * 1.7)
    c.paint(under & (c.x < 16), '4A4A50 6E6E76 92929A', 1, light=bits)
    c.paint(under & (c.x >= 16), '34343A 505058 6C6C74', 1, light=bits)
    for x, y in ((20, 24.4), (24.2, 23.6), (8.6, 24.6)):
        c.paint(lambda k: k.poly([(x, y - 1), (x + 1, y), (x, y + 1), (x - 1, y)]), '6CE8E4' if x > 10 else 'F0C84A')
    c.put(lambda k: k.line([(20.4, 6.6), (20.4, 3.4)], .7), '2E6A1C 58A030', 1, .5, base=4.4)
    c.put(lambda k: k.oval(20.4, 2.8, 1.5), 'A81424 F04050 FFA8A0', 1.6, 1.2, base=4.4)


def mind(c):
    c.put(lambda k: k.blob([(19.4, 24.0), (23.6, 24.6), (22.6, 29.8), (19.4, 31), (18.4, 27)]), '4A2E5E 7E5A92 B48EC4', 2.6, 2)
    c.put(lambda k: k.blob([(20, 19.4), (27.6, 18.6), (29.2, 23), (25.4, 26.6), (19.6, 25.6)]), '4A2A5A 8A5A9A C492CC EFCCF0', 4.0, 3.4)
    for y in (21, 23, 24.8):
        c.sink(lambda k: k.curve([(20.6, y), (24.4, y - .6), (28.2, y - 1.6)], .5), .6, .5)
    c.put(lambda k: k.blob([(3.4, 15.4), (4.6, 8.6), (10, 3.6), (17, 2.2), (24.4, 4.4), (29.4, 10), (29.6, 17), (25.4, 21), (18.6, 21.6), (14.4, 24.8), (8.6, 24), (6.4, 20)]), '52305E 946098 CC98C8 F2CCE8 FFFFFF', 6.4, 8, gloss=.2)
    for pts in (((9.4, 5.0), (12.2, 8.6), (9.2, 11.4), (12.6, 14.2)), ((15.6, 3.0), (17.8, 6.6), (15.0, 9.6), (18.2, 12.6), (16.0, 16.2)), ((22.6, 4.4), (22.0, 8.2), (25.4, 10.4), (23.0, 13.8)), ((28.8, 11.0), (26.0, 13.4), (27.4, 17.0)), ((4.4, 12.0), (7.4, 13.4), (6.6, 17.2), (10.2, 18.8)),
                ((10.2, 18.8), (14.4, 17.6), (18.6, 19.0), (22.8, 17.2)), ((12.8, 21.4), (15.8, 21.0), (17.6, 21.6)), ((19.6, 14.8), (21.4, 16.2), (25.6, 15.8))):
        c.sink(lambda k: k.curve(pts, .95), 1.4, .46)


# ------------------------------------------------------------------ what each of them is made of, and where it is bitten

BITES = {'edges': ((20.6, 16.4, 5.4, 9), (27.6, 4.6, 6.2, 9), (6, 27, 5, 9)), 'gravity': ((26.4, 9.6, 7.6), (6.6, 20.6, 7.4), (8, 6, 6.5)), 'order': ((27.2, 19.2, 7.6), (8, 5, 7), (5, 24, 7)), 'emotions': ((18.4, 4.6, 7.4), (28, 25, 7.4), (3, 21, 7)),
         'day_night': ((27.4, 6.6, 8.4), (5, 25.4, 8.4), (24, 28, 7)), 'good_evil': ((27.4, 7.6, 9.4), (3, 17, 7), (17, 29, 7)), 'disaster': ((26, 21.6, 7.4), (6.6, 6.4, 7.6), (6, 28, 7)), 'blood': ((26, 7.4, 7.4), (6.6, 15.4, 6.6), (22, 30, 6)),
         'fire': ((24.6, 11.8, 6.8), (7.0, 23.6, 7), (15, 4, 6)), 'world': ((27, 7.4, 8.2), (5, 25.4, 8), (6, 6, 7)), 'mind': ((26, 6, 7.6), (6.6, 20.4, 7), (8, 5, 6.5)), 'passage': ((26.4, 8.6, 7.8), (6, 25, 7.4), (7, 4, 6.5))}
FLESH = {'light': 'F08A10 FFE070 FFFFF4', 'fire': 'FF8A20 FFE070 FFFFF0', 'gravity': 'C8B070 F4E8B8 FFFEF0', 'healing': '8A2038 E88090 FFE4E4', 'edges': '242A36 5E687C AEB8C8', 'armour': '20242E 4C5464 98A4B4', 'shots': '8A5A28 D8AC68 FFF0CC', 'passage': '3A1470 A060F0 F4E0FF',
         'emotions': '7A5A3A D8BC90 FFF4DC', 'memories': '6A3E18 C08A48 F6DCA0', 'spirit': '4AA0C0 B8F0FC FFFFFF', 'consciousness': '2E1A5E 8A6CE0 F0E4FF', 'day_night': '6A5AA0 E8D8F0 FFFFFF', 'good_evil': '7A2A44 E0A0A8 FFF0EC', 'order': '8A5A18 F0C860 FFFFE8', 'disaster': '7A1C08 F07820 FFE890',
         'flesh': '7A0C1C F07078 FFE0D8', 'blood': '6A3E10 E0A848 FFF4C8', 'world': '3A3A42 8C8C96 DCDCE0', 'mind': '6A3A78 E0A8DC FFF0FC'}
SAYS = {'light': 'Light shines: a sun that sleeps', 'fire': 'Fire burns: a flame', 'gravity': 'Things fall: an apple on its way down', 'healing': 'Wounds close: a heart that was sewn up', 'edges': 'Edges cut: a sword', 'armour': 'Armour holds: a breastplate', 'shots': 'What is thrown arrives: a target, hit',
        'passage': 'Here leads to there: a door', 'emotions': 'Emotions: two masks', 'memories': 'Memories: a portrait', 'spirit': 'Spirit: a ghost', 'consciousness': 'Consciousness: a head with one eye awake', 'day_night': 'Day and night: half a sun, half a moon', 'good_evil': 'Good and evil: a heart with two wings',
        'order': 'Order: scales', 'disaster': 'Disaster: a volcano, a storm', 'flesh': 'Flesh: a heart', 'blood': 'Blood: a goblet', 'world': 'The rules of the world: a piece of it', 'mind': 'One\'s own mind'}
for name_, says_ in SAYS.items():
    bitten(name_, says_, globals()[name_], BITES.get(name_, ((26.6, 6.4, 8.4), (6, 26.6, 7.8), (6.6, 7, 7))), FLESH[name_])
