"""The pictures of the 22 cards of the Major Arcana. One function for each, 32 wide and 44 high, y downwards, drawn with ../icon_kit.py. The same picture is on the
card in the game (plates.py: card_<id>), on the icon and beside the hotbar (icons.py: card_<id>).

A new card (one of the Minor Arcana, say) is one more function under @card here and one more line in kit.ARCANA.
"""
import math
import os
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
import icon_kit as ink  # noqa: E402
from kit import ARCANA  # noqa: E402

W, H = 32, 44
OLD, PALE, SHADE, INKY, RED, GOLD, DULL, FOG, SEA, GREEN, SKIN = 'E7DABC', 'F6EEDB', 'B9A67E', '1B171C', 'B3272D', 'D9AE34', '7A6A4A', 'B9BCC4', '3E6E78', '5B7142', 'E0B48E'
SKY = {'day': 'D8C48C', 'dusk': 'C98B5A', 'night': '2B2936', 'fog': '9A9CA4', 'red': '8E2A2C', 'sea': '6E98A0', 'paper': OLD}
SCENES = {}


def card(sky):
    def keep(fn):
        def draw(p):
            p.box(0, 0, W, H, SKY[sky])
            fn(p)
        SCENES[fn.__name__] = draw
        return fn
    return keep


def robed(p, x, y, h, robe, face=SKIN, trim=None, hood=None, wide=.3):
    """Somebody in a long robe, their feet at (x, y)."""
    p.poly([(x - h * .1, y - h * .74), (x + h * .1, y - h * .74), (x + h * wide, y), (x - h * wide, y)], robe, ink.mix(robe, INKY, .4), .5)
    if trim:
        p.line([(x, y - h * .7), (x, y - .5)], trim, h * .05)
    if hood:
        p.oval(x, y - h * .84, h * .16, h * .19, fill=hood)
    p.oval(x, y - h * .84, h * .105, h * .13, fill=face)


def hill(p, y, colour, bend=3, phase=0.0):
    p.poly([(x, y - math.sin(math.pi * x / W + phase) * bend) for x in range(0, W + 1, 2)] + [(W, H), (0, H)], colour)


def pillar(p, x, w, y0, y1, colour):
    p.box(x - w / 2, y0, x + w / 2, y1, colour)
    p.box(x - w * .8, y0, x + w * .8, y0 + 2, colour)
    p.box(x - w * .8, y1 - 2, x + w * .8, y1, colour)
    p.line([(x + w * .2, y0 + 3), (x + w * .2, y1 - 3)], ink.mix(colour, INKY, .3), .7)


@card('day')
def the_fool(p):
    p.oval(25, 8, 5, fill=PALE)
    p.poly([(0, 34), (17, 30), (20, 33), (17, 44), (0, 44)], DULL)
    p.poly([(0, 34), (17, 30), (20, 33), (0, 37)], GREEN)
    p.line([(9, 9), (24, 17)], INKY, 1)                                 # the stick with a bundle
    p.oval(8, 9, 3, fill=RED)
    p.person = ink.person(p, 14, 32, 20, RED, SKIN, 'out')
    p.poly([(9, 14), (11.5, 8.5), (14, 11.5), (16.5, 8.5), (19, 14)], INKY)  # a cap with bells
    for x, y in ((9, 14.4), (19, 14.4)):
        p.oval(x, y, 1.1, fill=GOLD)
    p.oval(22, 34.5, 2.2, 1.6, fill=PALE)                                # and a little dog
    p.line([(23.6, 33.4), (25, 32)], PALE, 1.4)
    p.line([(20.6, 35), (20.6, 38)], PALE, .9)
    p.line([(23, 35), (23, 38)], PALE, .9)


@card('red')
def the_magician(p):
    p.arc(16, 6, 2.4, 0, 1, GOLD, 1.1, 1.7)
    p.arc(16, 6, 2.4, 0, 1, GOLD, 1.1, 1.7)
    for s in (-1, 1):
        p.arc(16 + s * 2.6, 6, 2.6, 0, 1, GOLD, 1.1, 1.7)
    robed(p, 16, 34, 25, PALE, trim=RED)
    p.line([(18.5, 17), (25, 11), (25.6, 5)], PALE, 2.4)
    p.line([(25.6, 7), (26.4, 1.6)], INKY, 1.2)
    p.line([(13.5, 17), (8, 24)], PALE, 2.4)
    p.box(3, 32, 29, 35, DULL)
    p.box(5, 35, 7, 44, DULL)
    p.box(25, 35, 27, 44, DULL)
    p.oval(9, 30.4, 1.7, fill=GOLD)                                      # what he works with: coin, cup, blade, staff
    p.poly([(12.6, 27.6), (16, 27.6), (15, 30), (15, 32), (13.6, 32), (13.6, 30)], GOLD)
    p.line([(18.4, 31.4), (23.6, 28)], FOG, 1.1)
    p.line([(20, 31.6), (27, 31.2)], 'C49A5A', 1.2)


@card('night')
def the_high_priestess(p):
    pillar(p, 5, 5, 5, 40, INKY)
    pillar(p, 27, 5, 5, 40, PALE)
    p.box(8, 8, 24, 36, '5C4B6A')
    for i in range(3):
        ink.star(p, 11 + i * 5, 12 + (i % 2) * 4, 1.6, GOLD)
    robed(p, 16, 40, 27, SEA, trim=PALE, hood=PALE, wide=.36)
    ink.crescent(p, 16, 12.6, 3, PALE, turn=0)
    p.box(12.6, 27, 19.4, 31, OLD, INKY, .5)
    p.line([(14, 29), (18, 29)], INKY, .7)


@card('day')
def the_empress(p):
    hill(p, 34, GREEN, 4)
    p.poly([(7, 40), (7, 18), (11, 13), (21, 13), (25, 18), (25, 40)], RED, INKY, .6)
    robed(p, 16, 40, 25, PALE, trim=None, wide=.38)
    for x, y in ((13, 28), (17, 32), (12, 35), (20, 37), (16, 25)):
        p.oval(x, y, 1, fill=RED)
    for i in range(5):
        ink.star(p, 12 + i * 2, 16.4 - (1.6 - abs(i - 2) * .8), 1.3, GOLD)
    for x in (2.5, 5, 27.5, 30):                                        # wheat
        p.line([(x, 44), (x, 32)], GOLD, .8)
        for q in range(3):
            p.oval(x, 31 + q * 2, 1.1, 1.3, fill=GOLD)


@card('dusk')
def the_emperor(p):
    p.poly([(0, 30), (7, 16), (12, 24), (20, 12), (32, 28), (32, 44), (0, 44)], '8A4A34')
    p.box(6, 12, 26, 44, FOG)
    p.box(6, 12, 26, 14, '8E9098')
    for x in (7.5, 24.5):
        p.oval(x, 12, 2.6, fill='8E9098')
    robed(p, 16, 43, 27, RED, wide=.4)
    p.poly([(12.6, 24), (19.4, 24), (16, 30.6)], PALE)
    p.poly([(12.6, 18), (12, 13.4), (14.4, 15.4), (16, 12), (17.6, 15.4), (20, 13.4), (19.4, 18)], GOLD)
    p.line([(23, 40), (23, 26)], GOLD, 1.4)
    p.oval(23, 25, 1.8, fill=GOLD)


@card('fog')
def the_hierophant(p):
    pillar(p, 4, 5, 3, 44, '6E7078')
    pillar(p, 28, 5, 3, 44, '6E7078')
    robed(p, 16, 37, 28, RED, trim=PALE, wide=.36)
    for i, w in enumerate((3.4, 2.7, 1.9)):
        p.box(16 - w, 9.4 - i * 2.2, 16 + w, 11 - i * 2.2, GOLD)
    p.line([(23.4, 34), (23.4, 14)], GOLD, 1.1)
    for y, w in ((15.5, 1.8), (18, 2.6), (20.5, 3.3)):
        p.line([(23.4 - w, y), (23.4 + w, y)], GOLD, 1)
    ink.key(p, 11, 43, 20, 37.4, GOLD, k=.55)
    ink.key(p, 21, 43, 12, 37.4, PALE, k=.55)


@card('day')
def the_lovers(p):
    ink.rays(p, 16, 5, 4.6, 9, 11, GOLD, 1)
    p.oval(16, 5, 4, fill=GOLD)
    hill(p, 36, GREEN, 3)
    for s in (-1, 1):
        p.poly([(16, 13), (16 + s * 12, 9), (16 + s * 11, 14), (16 + s * 4, 17)], RED)
    p.oval(16, 14, 2.3, fill=SKIN)
    p.poly([(12.6, 20), (19.4, 20), (16, 16)], PALE)
    ink.person(p, 8.4, 41, 17, INKY, SKIN, 'out')
    ink.person(p, 23.6, 41, 17, PALE, SKIN, 'out')
    p.poly([(16, 32), (13.4, 28.6), (14.8, 27), (16, 28.4), (17.2, 27), (18.6, 28.6)], RED)


@card('sea')
def the_chariot(p):
    p.poly([(6, 8), (26, 8), (24, 13), (8, 13)], RED)
    for i in range(4):
        ink.star(p, 9.5 + i * 4.4, 10.4, 1.4, GOLD)
    p.line([(8, 12), (8, 26)], GOLD, 1)
    p.line([(24, 12), (24, 26)], GOLD, 1)
    ink.person(p, 16, 34, 18, FOG, SKIN)
    p.poly([(12.6, 19), (13.2, 15.4), (16, 17), (18.8, 15.4), (19.4, 19)], GOLD)
    p.box(7, 25, 25, 34, 'C49A5A', INKY, .6)
    ink.star(p, 16, 29.5, 3, RED)
    for x in (5, 27):
        ink.ring(p, x, 34, 4, INKY, 1.3)
        ink.rays(p, x, 34, 0, 4, 6, INKY, .7)
    for x, c in ((10.5, INKY), (21.5, PALE)):                           # a dark horse and a pale one
        p.poly([(x - 2.4, 44), (x - 3, 38), (x, 35), (x + 3, 38), (x + 2.4, 44)], c)
        p.poly([(x - 2, 37), (x - 2.4, 33.6), (x, 35.4), (x + 2.4, 33.6), (x + 2, 37)], c)
        p.oval(x, 41, .7, fill=RED)


@card('day')
def strength(p):
    hill(p, 35, GREEN, 2)
    for s in (-1, 1):
        p.arc(16 + s * 2.4, 5.5, 2.4, 0, 1, GOLD, 1, 1.6)
    robed(p, 21, 41, 30, PALE, trim=None, wide=.24)
    p.line([(19, 21), (13, 26)], PALE, 2.4)
    for i in range(10):                                                 # a lion that lets her
        a = math.tau * i / 10
        p.oval(10 + math.sin(a) * 5, 30 - math.cos(a) * 5, 2.6, fill='B4672C')
    p.oval(10, 30, 5, fill='D9923E')
    for s in (-1, 1):
        p.oval(10 + s * 2, 28.6, .8, fill=INKY)
    p.poly([(8.6, 31), (11.4, 31), (10, 32.8)], INKY)
    p.line([(7.6, 34.4), (12.4, 34.4)], RED, 1.4)
    p.box(4, 36, 15, 42, 'D9923E')


@card('night')
def the_hermit(p):
    p.poly([(0, 38), (10, 32), (20, 37), (32, 33), (32, 44), (0, 44)], FOG)
    robed(p, 14, 40, 31, '6E7078', face=PALE, hood='565860', wide=.26)
    p.poly([(12, 17), (16, 17), (14, 26)], PALE)
    p.line([(6, 42), (7.6, 15)], 'C49A5A', 1.3)
    p.line([(17, 21), (24, 16)], '6E7078', 3)
    ink.rays(p, 25, 19, 3, 7, 10, GOLD, .8)
    p.poly([(25, 13.6), (28, 16.6), (28, 21.6), (22, 21.6), (22, 16.6)], INKY)
    ink.star(p, 25, 19, 2.4, 'FFE9A0', 6, .5)


@card('sea')
def wheel_of_fortune(p):
    for i in range(3):
        p.oval(6 + i * 10, 40 + (i % 2) * 2, 7, 4, fill=PALE)
    p.oval(16, 21, 13, fill=GOLD)
    p.oval(16, 21, 10.4, fill=RED)
    ink.rays(p, 16, 21, 0, 10.6, 8, GOLD, 1.3)
    p.oval(16, 21, 4, fill=GOLD)
    p.oval(16, 21, 2, fill=INKY)
    for i in range(8):
        a = math.tau * (i + .5) / 8
        ink.star(p, 16 + math.sin(a) * 7.4, 21 - math.cos(a) * 7.4, 1.3, PALE)
    p.poly([(13, 8), (16, 3), (19, 8)], INKY)


@card('red')
def justice(p):
    pillar(p, 4, 4, 3, 44, FOG)
    pillar(p, 28, 4, 3, 44, FOG)
    robed(p, 16, 42, 32, PALE, trim=GOLD, wide=.3)
    p.box(12.8, 9.2, 19.2, 11.2, GOLD)
    ink.blade(p, 8, 30, 8, 6, 2.6, FOG, GOLD, INKY)
    p.line([(20, 21), (26, 21)], GOLD, 1)
    for x in (20, 26):
        p.line([(x, 21), (x, 26)], INKY, .6)
        p.poly([(x - 2.4, 26), (x + 2.4, 26), (x + 1.2, 28), (x - 1.2, 28)], GOLD)


@card('fog')
def the_hanged_man(p):
    p.line([(4, 44), (4, 4)], DULL, 2.6)
    p.line([(28, 44), (28, 4)], DULL, 2.6)
    p.line([(2, 5), (30, 5)], DULL, 2.8)
    p.line([(16, 6), (16, 12)], INKY, 1)
    p.line([(16, 12), (15.4, 24)], RED, 2.6)
    p.line([(15.4, 23), (20.6, 18), (15.6, 16)], RED, 2.4)
    p.poly([(12.4, 24), (19.6, 24), (20.4, 33), (11.6, 33)], SEA)
    p.line([(12, 32), (9.4, 27.4), (14, 26)], SEA, 2)
    p.line([(20, 32), (22.6, 27.4), (18, 26)], SEA, 2)
    ink.rays(p, 16, 36.4, 4, 6.4, 12, GOLD, .9)
    p.oval(16, 36.4, 3.3, fill=SKIN)
    p.line([(14, 39.6), (18, 39.6)], INKY, 1.4)


@card('red')
def death(p):
    p.oval(25, 30, 4, fill=GOLD)
    p.box(0, 34, 32, 44, INKY)
    p.poly([(5, 37), (7, 26), (12, 22), (22, 23), (26, 28), (24, 38), (21, 38), (21, 31), (11, 31), (9, 38), (6, 38)], PALE)
    p.poly([(5, 28), (2, 20), (5, 15), (9, 18), (12, 24)], PALE)
    p.oval(4.8, 19, .8, fill=INKY)
    robed(p, 16, 28, 20, INKY, face=PALE, hood=INKY, wide=.26)
    for s in (-1, 1):
        p.oval(16 + s, 11, .8, fill=INKY)
    p.line([(21, 27), (21, 4)], INKY, 1)
    p.poly([(21, 4), (31, 5), (29.4, 9), (31, 13), (21, 13)], INKY)
    ink.star(p, 25.6, 8.6, 2.8, PALE, 5, .5)


@card('day')
def temperance(p):
    ink.rays(p, 16, 9, 5, 8, 14, GOLD, .9)
    for s in (-1, 1):
        p.poly([(16 + s * 2, 17), (16 + s * 14, 8), (16 + s * 13, 20), (16 + s * 5, 27)], RED)
    p.box(0, 38, 32, 44, SEA)
    robed(p, 16, 40, 34, PALE, wide=.24)
    p.poly([(7, 22), (11, 22), (10, 26), (8, 26)], GOLD)
    p.poly([(20, 29), (25, 29), (24, 33), (21, 33)], GOLD)
    p.arc(10, 32, 12, .0, .2, 'BFE0E4', 1.4, 9)
    p.line([(13, 20), (10, 23)], PALE, 2)
    p.line([(19, 20), (22, 28)], PALE, 2)


@card('night')
def the_devil(p):
    for s in (-1, 1):
        p.poly([(16 + s * 3, 16), (16 + s * 15, 6), (16 + s * 14, 15), (16 + s * 10, 16), (16 + s * 9, 22), (16 + s * 4, 23)], '4A2A30')
        p.line([(16 + s * 2, 9), (16 + s * 5, 7), (16 + s * 4.6, 2)], PALE, 1.3)
    p.poly([(12, 16), (20, 16), (21, 28), (11, 28)], RED)
    p.oval(16, 11.4, 4, fill=RED)
    for s in (-1, 1):
        p.oval(16 + s * 1.5, 11, .8, fill=GOLD)
    p.box(10, 28, 22, 33, FOG)
    ink.star(p, 16, 5, 2.4, PALE, 5, .42, .5)
    for s in (-1, 1):
        ink.person(p, 16 + s * 9, 43, 13, SKIN, SKIN)
        ink.chain(p, [(16 + s * 1.5, 31), (16 + s * 8, 35)], FOG, 1, .7)


@card('night')
def the_tower(p):
    hill(p, 38, '4A4038', 4)
    p.poly([(11, 40), (12, 14), (21, 14), (22, 40)], FOG, INKY, .6)
    with_teeth = [(11, 14), (11, 10), (13, 10), (13, 12), (15.4, 12), (15.4, 10), (17.6, 10), (17.6, 12), (20, 12), (20, 10), (22, 10), (22, 14)]
    p.poly([(x + 3, y - 5 + (x - 16) * .3) for x, y in with_teeth], GOLD)
    ink.bolt(p, 9, 8, 15, 'FFE9A0')
    for x, y in ((15, 19), (18.6, 25), (15, 31)):
        p.box(x - 1, y - 1.6, x + 1, y + 1.6, INKY)
        ink.flame(p, x, y + 1, 5, RED, GOLD)
    p.poly([(4, 24), (6, 22), (8, 26), (7, 30), (4, 29)], RED)
    p.poly([(27, 28), (29, 27), (30, 32), (27, 34)], SEA)
    p.oval(6, 31.4, 1.6, fill=SKIN)
    p.oval(28, 35.6, 1.6, fill=SKIN)


@card('sea')
def the_star(p):
    ink.star(p, 16, 10, 8.4, 'FFF3C0', 8, .4)
    p.oval(16, 10, 2.4, fill=GOLD)
    for x, y in ((4, 6), (28, 6), (4, 16), (28, 16), (8, 23), (24, 23), (16, 22)):
        ink.star(p, x, y, 2, PALE)
    p.poly([(0, 33), (18, 30), (22, 44), (0, 44)], GREEN)
    p.poly([(18, 30), (32, 32), (32, 44), (22, 44)], '2F545C')
    p.poly([(11, 38), (12, 29), (16, 28), (17, 33), (20, 38)], SKIN)
    p.oval(14, 26, 2.4, fill='8A5A34')
    p.poly([(18, 31), (22, 30), (22, 33)], RED)
    p.line([(22, 33), (23.4, 39)], 'BFE0E4', 1.6)


@card('night')
def the_moon(p):
    ink.rays(p, 16, 11, 8, 11.4, 18, '9C8A4A', .8)
    p.oval(16, 11, 7.6, fill=GOLD)
    ink.crescent(p, 16, 11, 7.6, 'FFF0B4', turn=.25, bite=.4)
    p.oval(14.4, 10, .8, fill=INKY)
    hill(p, 32, GREEN, 3)
    p.poly([(14, 44), (15.4, 33), (17.4, 33), (22, 44)], 'C9A86A')
    for x in (4, 28):
        p.box(x - 2.6, 20, x + 2.6, 33, FOG)
        p.box(x - 3.2, 19, x + 3.2, 21, '8E9098')
        p.box(x - .7, 24, x + .7, 27, INKY)
    for s, c in ((-1, INKY), (1, 'C9C3B4')):                              # a dog and a wolf
        x = 16 + s * 7
        p.poly([(x + s * 3, 40), (x + s * 2.6, 34), (x - s * 1, 31), (x - s * 2.6, 26), (x - s * 3.4, 30), (x - s * 1.6, 35), (x - s * 1.4, 40)], c)


@card('sea')
def the_sun(p):
    ink.rays(p, 16, 12, 8, 13, 16, GOLD, 1.5)
    p.oval(16, 12, 8, fill='FFD860')
    p.oval(13.4, 11, .9, fill=DULL)
    p.oval(18.6, 11, .9, fill=DULL)
    p.arc(16, 12.6, 3, .33, .67, DULL, .9)
    p.box(0, 30, 32, 34, FOG)
    for x in (4, 12, 20, 28):
        p.line([(x, 30), (x, 26)], GREEN, 1)
        p.oval(x, 25, 2, fill=GOLD)
        p.oval(x, 25, .9, fill=DULL)
    p.poly([(6, 44), (7, 36), (12, 33), (22, 34), (26, 38), (25, 44)], PALE)
    p.poly([(7, 38), (3, 34), (6, 29), (11, 33)], PALE)
    ink.person(p, 16, 38, 12, SKIN, SKIN, 'up', False)
    p.poly([(21, 27), (28, 25), (29, 31), (21, 32)], RED)


@card('fog')
def judgement(p):
    for s in (-1, 1):
        p.poly([(16 + s * 2, 12), (16 + s * 14, 5), (16 + s * 13, 13), (16 + s * 5, 17)], RED)
    p.oval(16, 8, 3, fill=SKIN)
    p.poly([(12, 18), (13, 11), (19, 11), (20, 18)], PALE)
    p.line([(17, 11), (25, 22)], GOLD, 1.4)
    p.poly([(23.6, 22.6), (27, 19.6), (28.6, 26)], GOLD)
    p.box(0, 33, 32, 44, SEA)
    for x, k in ((7, 1), (16, 1.15), (25, 1)):
        p.box(x - 4 * k, 36, x + 4 * k, 42, '5A5C64', INKY, .5)
        ink.person(p, x, 38, 11 * k, SKIN, SKIN, 'up', False)


@card('sea')
def the_world(p):
    p.oval(16, 22, 12, 18, fill=GREEN)
    p.oval(16, 22, 9, 15, fill='BFD3D0')
    for i in range(16):
        a = math.tau * i / 16
        p.oval(16 + math.sin(a) * 10.5, 22 - math.cos(a) * 16.5, 1.5, fill='7E9A58' if i % 2 else GREEN)
    p.line([(13, 5.6), (19, 5.6)], RED, 2.4)
    p.line([(13, 38.4), (19, 38.4)], RED, 2.4)
    ink.person(p, 16, 34, 21, SKIN, SKIN, 'out')
    p.poly([(12, 20), (20, 18), (22, 27), (12, 26)], RED)
    for x, y, c in ((3.4, 4, SKIN), (28.6, 4, INKY), (3.4, 40, 'D9923E'), (28.6, 40, 'B4672C')):
        p.oval(x, y, 3, fill=c)
        p.oval(x - 1, y - .4, .5, fill=PALE)
        p.oval(x + 1, y - .4, .5, fill=PALE)


assert set(SCENES) == {name for name, _, _ in ARCANA}, set(SCENES) ^ {name for name, _, _ in ARCANA}


def scene(name, k=4):
    """The picture alone, 32 k x 44 k."""
    pen = ink.Pen(H)
    SCENES[name](pen)
    img = pen.image.crop((0, 0, W * ink.S, H * ink.S))
    return img.resize((W * k, H * k), Image.LANCZOS)


# letters 3 wide and 5 high, row by row: a bit for each pixel
TINY = dict(zip('ABCDEFGHIJKLMNOPQRSTUVWXYZ', ('25755', '65656', '34443', '65556', '74647', '74644', '34553', '55755', '72227', '11152', '55655', '44447', '57755',
                                               '65555', '25552', '65644', '25563', '65655', '34216', '72222', '55557', '55552', '55775', '55255', '55222', '71247')))


def small_print(d, text, x, y, colour):
    for q, c in enumerate(text):
        for r, row in enumerate(TINY.get(c, '00000')):
            for bit in range(3):
                if int(row) >> (2 - bit) & 1:
                    d.point((int(x) + q * 4 + bit, y + r), fill=ink.rgb(colour))


def front(name, k=2, edge=INKY):
    """The whole card, 40 k x 60 k: worn paper, the picture in a frame, its number over it and its title under it."""
    number, title = next((n, t) for i, n, t in ARCANA if i == name)
    img = Image.new('RGBA', (40 * k, 60 * k), ink.rgb(OLD))
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 40 * k - 1, 60 * k - 1], outline=ink.rgb(edge), width=max(1, k // 2))
    d.rectangle([2 * k, 2 * k, 38 * k - 1, 58 * k - 1], outline=ink.rgb(SHADE), width=max(1, k // 2))
    pic = scene(name, k).crop((0, 0, 32 * k, 44 * k))
    img.paste(pic, (4 * k, 7 * k), pic)
    d.rectangle([4 * k - 1, 7 * k - 1, 36 * k, 51 * k], outline=ink.rgb(INKY), width=max(1, k // 2))
    # the number: strokes a pixel wide, so it can be read at this size
    x = 20 * k - sum({'I': 2, 'V': 4, 'X': 4, '0': 4}[c] for c in number) * k / 2
    for c in number:
        y0, y1 = 3 * k, 6 * k - 1
        if c == 'I':
            d.line([(x + k * .5, y0), (x + k * .5, y1)], fill=ink.rgb(INKY), width=k // 2 or 1)
        elif c == 'V':
            d.line([(x, y0), (x + 1.5 * k, y1), (x + 3 * k, y0)], fill=ink.rgb(INKY), width=k // 2 or 1)
        elif c == 'X':
            d.line([(x, y0), (x + 3 * k, y1)], fill=ink.rgb(INKY), width=k // 2 or 1)
            d.line([(x + 3 * k, y0), (x, y1)], fill=ink.rgb(INKY), width=k // 2 or 1)
        else:
            d.ellipse([x, y0, x + 3 * k, y1], outline=ink.rgb(INKY), width=k // 2 or 1)
        x += {'I': 2, 'V': 4, 'X': 4, '0': 4}[c] * k
    small_print(d, title, 20 * k - len(title) * 2 + .5, 53 * k, INKY)
    return img


def back(k=2):
    """The back of every card: black, an eye without a pupil in it and nine twisted lines round it."""
    img = Image.new('RGBA', (40 * k * 4, 60 * k * 4), ink.rgb(OLD))
    d, s = ImageDraw.Draw(img), k * 4
    d.rectangle([2 * s, 2 * s, 38 * s, 58 * s], fill=ink.rgb('24202C'))
    d.rectangle([3.4 * s, 3.4 * s, 36.6 * s, 56.6 * s], outline=ink.rgb(GOLD), width=s // 2)
    for i in range(9):
        a = math.tau * i / 9
        pts = []
        for q in range(20):
            r = 7 + q * .62
            b = a + math.sin(q * .75) * .16
            pts.append(((20 + math.sin(b) * r * .8) * s, (30 - math.cos(b) * r * 1.2) * s))
        d.line(pts, fill=ink.rgb(GOLD), width=int(.8 * s), joint='curve')
    d.polygon([((20 + math.cos(t / 12 * math.pi) * 7) * s, (30 - math.sin(t / 12 * math.pi) * (4.6 if t <= 12 else 4.6)) * s) for t in range(25)], fill=ink.rgb(PALE))
    d.ellipse([16.6 * s, 26.6 * s, 23.4 * s, 33.4 * s], fill=ink.rgb(FOG), outline=ink.rgb('6E7078'), width=s // 2)
    return img.resize((40 * k, 60 * k), Image.LANCZOS)


if __name__ == '__main__':                                             # python3 tarot.py out.png: all of them on one page
    page = Image.new('RGB', (12 * 168, 2 * 248), (40, 40, 48))
    for i, (name, _, _) in enumerate((*ARCANA, ('back', '', ''))):
        img = (back() if name == 'back' else front(name)).resize((160, 240), Image.NEAREST)
        page.paste(img, (4 + i % 12 * 168, 4 + i // 12 * 248))
    page.save(sys.argv[1])
