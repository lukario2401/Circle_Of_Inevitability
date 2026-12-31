"""The icons of the Fool pathway: every entry of its seven keys and of their lists (32x32), its Pathway icon (16x16), what stands over the hotbar and over heads, and
the marks on the screen. A new ability: one function named after it, under the key it belongs to (the drawing kit is ../icon_kit.py). One more card, idea, picture ...
in a list: one more function (or line of the table) with the list's prefix.

    python3 tools/model_gen/fool_pathway/icons.py                    all of them, into textures/gui
    python3 tools/model_gen/fool_pathway/icons.py --sheet out.png    and a page to look at (--part 0 160 for some of them)
"""
import argparse
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from icon_kit import (GUI, INK, WHITE, Icons, about, arrow, bell, blade, bolt, book, card, chain, closed_eye, cloud, coin, door, drop, eye, flame, ghost, hand, key,  # noqa: E402
                      keyhole, knot, mask, mix, page, paper_bird, paper_dagger, paper_man, person, rays, ring, seam, skull, snowflake, speech, star, sticks, tentacle,
                      threads, tree, wall, water, wolf, worm)

FOG, DARK, YELLOW, GOLD, PAPER, RED, STEEL = 'B9BCC4', '15131A', 'C9A227', 'F4D870', 'EFE6D2', 'B3272D', '9AA2B0'
DEEP, PALE, SKIN, WAX, TWINE, WOOD, NIGHT = '4A4C56', 'E4E6EC', 'D9B49A', 'E8CDA8', 'D9A86C', '7A5230', '262430'
FIRE, SEA, LEAF, VELVET, BLOOD, STONE = 'F07020', '3E7F92', '6F9A4A', '3A2A52', 'D8343A', '7C7E88'
AUTHORITY = {'destiny': YELLOW, 'spirit_world': '4FB9C4', 'fooling': 'D8454C', 'grafting': 'C08A5A', 'shapeshifting': 'E3BFA0', 'puppetry': 'A59DBE', 'mysteries': '8E68B8',
             'miracles': 'F4EFE0', 'history': FOG}
icons = Icons('fool_pathway', dict(AUTHORITY, fog=FOG))
icon = icons.icon


def sad(p, x, y, r, fill=RED, up=False, width=2.0):
    """A smile, or the other way round."""
    p.arc(x, y + (r * .5 if up else -r * .5), r, *((-.18, .18) if up else (.32, .68)), fill, width)


def lie(p, x0, y0, x1, y1, fill=GOLD, width=1.3):
    """The thin yellow line round something that is not true."""
    n = 4
    for a, b in (((x0, y0), (x1, y0)), ((x1, y0), (x1, y1)), ((x1, y1), (x0, y1)), ((x0, y1), (x0, y0))):
        for i in range(n):
            u, v = i / n + .03, (i + .7) / n
            p.line([(a[0] + (b[0] - a[0]) * u, a[1] + (b[1] - a[1]) * u), (a[0] + (b[0] - a[0]) * v, a[1] + (b[1] - a[1]) * v)], fill, width)


def crossed(p, x0=5, y0=27, x1=27, y1=5, colour=RED):
    p.line([(x0, y0), (x1, y1)], INK, 4.4)
    p.line([(x0, y0), (x1, y1)], colour, 2.6)


def fogs(p, y, y1=32, fill=FOG, phase=0.0, x0=0, x1=32):
    """A bank of gray fog from y down."""
    for i in range(5):
        p.oval(x0 + (x1 - x0) * (i + .5) / 5, y + 2 + 1.6 * math.sin(i * 2.4 + phase * 6), 4.6, fill=mix(fill, WHITE if i % 2 else INK, .1))
    p.box(x0, y + 3, x1, y1, fill)


def face_of(p, x, y, r, fill=SKIN, eyes=INK, mouth=None, smile=0.0, hair=None):
    p.oval(x, y, r * .86, r, fill=fill)
    if hair:
        p.arc(x, y - r * .1, r * .78, -.26, .26, hair, r * .42, r * .86)
    if eyes:
        for s in (-1, 1):
            p.oval(x + s * r * .34, y - r * .08, r * .13, fill=eyes)
    if mouth:
        p.line([(x + r * .42 * u, y + r * (.44 + .18 * smile * (1 - u * u))) for u in np.linspace(-1, 1, 7)], mouth, r * .16)


def crowd(p, y, fill=NIGHT, n=5, h=9):
    for i in range(n):
        x = 32 * (i + .5) / n
        p.oval(x, y + (i % 2) * 1.4, h * .26, fill=fill)
        p.poly([(x - h * .4, y + h), (x - h * .34, y + h * .4), (x + h * .34, y + h * .4), (x + h * .4, y + h)], fill)


def sign(p, which, c, x=16, y=16, r=8.0):
    """The signs of the nine authorities, r = half their height, as on the emblem."""
    w = max(.9, r * .2)
    if which == 'destiny':                                             # a coin with an eye
        p.oval(x, y, r, fill=None, edge=c, width=w)
        p.oval(x, y, r * .6, r * .34, fill=c)
        p.oval(x, y, r * .18, fill=INK)
    elif which == 'spirit_world':                                      # a ring, a second one half through it
        ring(p, x - r * .28, y, r * .66, c, w)
        ring(p, x + r * .34, y, r * .66, mix(c, WHITE, .35), w * .8)
    elif which == 'fooling':                                           # a laughing mouth
        p.poly([(x - r * .95, y - r * .45)] + [(x - math.cos(a) * r * .95, y - r * .45 + math.sin(a) * r * 1.25) for a in np.linspace(0, math.pi, 13)], c)
        p.box(x - r * .62, y - r * .32, x + r * .62, y - r * .02, WHITE)
    elif which == 'grafting':                                          # a needle and its thread
        p.line([(x - r * .8, y + r * .85), (x + r * .72, y - r * .72)], c, w)
        ring(p, x + r * .72, y - r * .72, r * .24, c, w * .7)
        p.line([(x + r * .75, y - r * .5), (x + r * .95, y + r * .2), (x + r * .2, y + r * .5), (x + r * .5, y + r * .95)], mix(c, WHITE, .4), w * .6)
    elif which == 'shapeshifting':                                     # two faces, half and half
        p.poly([(x, y - r), (x - r * .72, y - r * .7), (x - r * .74, y + r * .2), (x, y + r)], c)
        p.poly([(x, y - r), (x + r * .72, y - r * .7), (x + r * .74, y + r * .2), (x, y + r)], mix(c, INK, .45))
        p.oval(x - r * .36, y - r * .14, r * .15, fill=INK)
        p.oval(x + r * .36, y - r * .14, r * .15, fill=c)
    elif which == 'puppetry':                                          # crossed sticks and threads
        ends = sticks(p, x, y - r * .6, r * 1.7, c, .04)
        for i, e in enumerate(ends[:3]):
            p.line([e, (e[0] * .7 + x * .3, y + r * (.5 if i < 2 else .2))], mix(c, WHITE, .3), w * .5)
        p.oval(x, y + r * .4, r * .22, fill=c)
        p.poly([(x - r * .26, y + r), (x - r * .16, y + r * .6), (x + r * .16, y + r * .6), (x + r * .26, y + r)], c)
    elif which == 'mysteries':                                         # a curtain with a gap
        for s in (-1, 1):
            p.poly([(x + s * r * .9, y - r * .8), (x + s * r * .04, y - r * .8), (x + s * r * .3, y + r * .1), (x + s * r * .24, y + r * .9), (x + s * r * .9, y + r * .9)], c)
            p.line([(x + s * r * .62, y - r * .6), (x + s * r * .62, y + r * .8)], mix(c, INK, .4), w * .6)
        p.line([(x - r, y - r * .86), (x + r, y - r * .86)], mix(c, WHITE, .45), w)
    elif which == 'miracles':                                          # a star with eight points
        star(p, x, y, r * 1.05, c, 4, .24)
        star(p, x, y, r * .68, mix(c, YELLOW, .35), 4, .3, spin=.125)
    else:                                                              # an hourglass of fog, points of light in it
        p.poly([(x - r * .72, y - r * .85), (x + r * .72, y - r * .85), (x + r * .1, y), (x + r * .72, y + r * .85), (x - r * .72, y + r * .85), (x - r * .1, y)], mix(c, INK, .3))
        for s in (-1, 1):
            p.line([(x - r * .85, y + s * r * .9), (x + r * .85, y + s * r * .9)], c, w)
        for a, b in ((0, -.5), (-.24, .62), (.22, .5), (.02, .3)):
            p.oval(x + a * r, y + b * r, r * .12, fill=WHITE)


def emblem(p, x=16, y=16, r=13.0, c=FOG, eye_=True, lines=1.4):
    """An eye without a pupil, nine twisted lines round it."""
    for i in range(9):
        a = math.tau * i / 9
        p.line([(x + math.sin(a + b) * r * q, y - math.cos(a + b) * r * q) for q, b in ((.42, 0), (.6, .26), (.76, .0), (.98, .22))], c if i % 2 else mix(c, YELLOW, .5), lines)
    if eye_:
        pts = [(x + math.cos(t) * r * .42, y - math.sin(t) * r * .27) for t in np.linspace(0, math.tau, 21)]
        p.poly(pts, PALE, INK, r * .06)


# ================================================================== key 1: Destiny and the Spirit World

@icon('destiny')
def throw_a_card(p):
    for i, x in enumerate((3, 6.4, 9.4)):
        p.line([(x, 25 - i * 3), (x + 7, 20 - i * 3)], mix(YELLOW, INK, .35 - .12 * i), 1.5)
    card(p, 19, 13, 20, PAPER, .1, mark=RED)


@icon('spirit_world')
def spirit_vision(p):
    eye(p, 16, 17, 13, AUTHORITY['spirit_world'], WHITE, INK, None)
    for i, c in enumerate((RED, GOLD, '7FD08A', '6FA8E0')):
        p.arc(16, 18, 9 + i * 2.1, -.17, .17, c, 1.5)


@icon('destiny')
def flip_a_coin(p):
    coin(p, 16, 12, 9.4, wide=.92)
    for s in (-1, 1):
        p.arc(16, 12, 12.8, .32 if s > 0 else .57, .43 if s > 0 else .68, GOLD, 1.4)
    p.line([(9, 28.4), (14, 25.4), (19, 26.6), (24, 25)], SKIN, 4)
    p.line([(17.4, 26), (18.4, 22.6)], SKIN, 3.2)


@icon('destiny')
def dowsing_rod(p):
    p.line([(4, 5), (14.6, 14)], WOOD, 2.8)
    p.line([(28, 5), (17.4, 14)], WOOD, 2.8)
    p.line([(16, 13), (16, 22)], '9A6A40', 3)
    star(p, 16, 27, 4.6, GOLD)
    for r in (5.6, 8.4):
        p.arc(16, 26, r, .36, .64, YELLOW, 1.1)


@icon('spirit_world')
def dream_divination(p):
    p.oval(16, 13.6, 13.4, 9.6, fill='2E5A66', edge='A6E4EA', width=1.5)
    p.oval(22.6, 25.8, 2.2, fill='A6E4EA')
    p.oval(26.4, 29.2, 1.4, fill='A6E4EA')
    closed_eye(p, 16, 14.4, 7, PALE, 2, 5)


@icon('destiny')
def jam_fate(p):
    ring(p, 16, 16, 11, YELLOW, 3.2)
    for i in range(12):
        a = math.tau * i / 12
        p.line([(16 + math.sin(a) * 11.4, 16 - math.cos(a) * 11.4), (16 + math.sin(a) * 14, 16 - math.cos(a) * 14)], YELLOW, 2.4)
    for i in range(4):
        a = math.tau * (i / 4 + .06)
        p.line([(16, 16), (16 + math.sin(a) * 10, 16 - math.cos(a) * 10)], '8E6F16', 1.8)
    p.line([(5, 28.6), (26, 3.6)], INK, 5.4)
    p.line([(5, 28.6), (26, 3.6)], STEEL, 3.4)
    p.line([(24, 2.6), (28.6, 6)], STEEL, 3)


@icon('spirit_world')
def walk_in_the_spirit_world(p):
    for i, (y, w) in enumerate(((29, 14), (24.6, 11), (20.8, 8.6), (17.6, 6.6))):
        p.oval(16, y, w, 2.4, fill=mix('4FB9C4', INK, .5 - .13 * i))
    p.oval(16, 9, 8.6, fill='2E5A66', edge='A6E4EA', width=1.4)
    ghost(p, 16, 14, 19, PALE, INK, 'A6E4EA')


SEVEN = {'red': 'E0483E', 'orange': 'EE8A3C', 'yellow': 'F2CF4A', 'green': '6CBF6A', 'blue': '4F8FE0', 'indigo': '5A5AC8', 'violet': 'A062CC'}


@icon('spirit_world')
def the_seven_lights(p):
    for i, c in enumerate(SEVEN.values()):
        a = math.tau * (i / 7)
        x, y = 16 + math.sin(a) * 10.6, 16 - math.cos(a) * 10.6
        p.oval(x, y, 3.7, fill=mix(c, INK, .3))
        p.oval(x, y, 2.6, fill=c)
        p.oval(x - .7, y - .7, 1, fill=WHITE)
    star(p, 16, 16, 6.4, WHITE, 7, .4)


for _name, _c in SEVEN.items():
    def _light(p, c=_c):
        p.oval(16, 16, 13.6, fill=mix(c, INK, .62))
        rays(p, 16, 16, 9.6, 14, 7, c, 2)
        p.oval(16, 16, 9, fill=c)
        p.oval(13.4, 13, 3.4, fill=mix(c, WHITE, .75))
        p.arc(16, 16, 6.8, .36, .56, mix(c, WHITE, .4), 1.2)
    icon(_c, 'light_' + _name)(_light)


@icon('destiny')
def speak_the_future(p):
    speech(p, 3, 4, 29, 22, YELLOW, tail=(.3, 1))
    star(p, 11, 13, 5.6, PAPER)
    for x in (18, 22, 26):
        p.oval(x, 13, 1.4, fill='5A4710')


# the 22 cards: their pictures out of tarot.py
def _card(which):
    import tarot
    pic = tarot.scene(which, 3)

    def draw(p):
        p.poly([(5, .6), (27, .6), (27, 31.4), (5, 31.4)], 'EFE6D2', '3A3226', 1.2)
        p.picture(pic, [(6.8, 2.4), (25.2, 2.4), (25.2, 29.6), (6.8, 29.6)])
    return draw


from kit import ARCANA  # noqa: E402

for _a in ARCANA:
    _id = _a if isinstance(_a, str) else _a[0]
    icon('destiny', 'card_' + _id)(_card(_id))


@icon('destiny')
def deck_empty(p):
    """The deck begins again: every card has been thrown."""
    for i in range(3):
        card(p, 13 + i * 3, 17 - i * 1.6, 22, PAPER, -.02 + .02 * i, back='7A1C28' if i < 2 else None)
    arrow(p, [(24, 24), (28, 18), (25, 12)], GOLD, 2, 5)


# what a dream shows
def _dreaming(p):
    p.oval(16, 15, 14, 12.4, fill='2E5A66', edge='A6E4EA', width=1.5)
    p.oval(26, 28.6, 1.9, fill='A6E4EA')


@icon('spirit_world')
def dream_a_place(p):
    _dreaming(p)
    p.poly([(5, 22), (12, 11), (17, 18), (21, 13), (27, 22)], '5E8A66')
    p.box(13, 16, 19, 22, PAPER)
    p.poly([(12, 16), (16, 12.4), (20, 16)], RED)


@icon('spirit_world')
def dream_the_other_side(p):
    _dreaming(p)
    wall(p, 5, 8, 15, 23, '8C8E98')
    p.line([(15, 6), (15, 24)], INK, 1.4)
    person(p, 21.4, 23, 13, GOLD, SKIN)


@icon('spirit_world')
def dream_a_thing(p):
    _dreaming(p)
    p.box(9.6, 13, 22.4, 21.4, WOOD)
    p.poly([(9.6, 13), (11, 8.8), (21, 8.8), (22.4, 13)], '9A6A40')
    p.line([(9.6, 13.6), (22.4, 13.6)], INK, 1.2)
    p.box(14.6, 12, 17.4, 16, GOLD)


@icon('spirit_world')
def dream_somebody(p):
    _dreaming(p)
    face_of(p, 16, 14, 7.6, SKIN, INK, 'A0564A', .4, '5A3A2A')


@icon('spirit_world')
def dream_yourself(p):
    _dreaming(p)
    ring(p, 16, 14.6, 7.6, GOLD, 1.7)
    person(p, 16, 21.6, 12, NIGHT, SKIN)


# the six ways to jam fate
def _gear(p, c=YELLOW, x=16, y=16, r=11.4):
    p.oval(x, y, r, fill=mix(c, INK, .45))
    for i in range(10):
        a = math.tau * i / 10
        p.line([(x + math.sin(a) * r * .9, y - math.cos(a) * r * .9), (x + math.sin(a) * r * 1.22, y - math.cos(a) * r * 1.22)], mix(c, INK, .2), 2.8)
    p.oval(x, y, r * .8, fill=NIGHT)


@icon('destiny')
def jam_hits(p):
    _gear(p)
    ring(p, 16, 16, 5.6, PAPER, 1.4)
    arrow(p, [(3, 27), (27, 6)], RED, 2.6, 7)


@icon('destiny')
def jam_works(p):
    _gear(p)
    star(p, 16, 16, 7.6, '9ACBE8', 4, .34)
    crossed(p, 7, 25, 25, 7)


@icon('destiny')
def jam_holds(p):
    _gear(p)
    p.poly([(16, 6.6), (24, 9.6), (23, 18.6), (16, 25.6), (9, 18.6), (8, 9.6)], STEEL)
    p.line([(16, 8), (17.6, 14), (14.6, 17), (16.4, 24)], INK, 1.7)


@icon('destiny')
def jam_ends_well(p):
    _gear(p)
    p.poly([(16, 24)] + [(16 + s * (4.2 + math.sin(t) * 4.2), 12.6 - math.cos(t) * 4 + max(0, t - 1.6) * 3.6) for s, ts in ((-1, np.linspace(2.4, -1.2, 9)), (1, np.linspace(-1.2, 2.4, 9))) for t in ts], RED)


@icon('destiny')
def jam_worth_it(p):
    _gear(p)
    for i, (x, y) in enumerate(((11, 20), (17, 20.4), (21, 18), (14, 15.6), (18.6, 14.4), (15.6, 10.6))):
        coin(p, x, y, 3.8, mark=None)


@icon('destiny')
def jam_struck(p):
    _gear(p)
    person(p, 16, 25, 14, PAPER, SKIN)
    bolt(p, 19, 9.6, 14, GOLD)


# what one can say about the future
def _said(p, c=YELLOW):
    speech(p, 2, 2.6, 30, 24.6, c, tail=(.22, 1))
    p.box(4.4, 5, 27.6, 22.2, NIGHT)


@icon('destiny')
def say_you_will_fall(p):
    _said(p)
    p.poly([(5, 22), (5, 15), (13, 15), (13, 22)], STONE)
    p.poly([(27, 22), (27, 17), (23, 17), (23, 22)], STONE)
    p.line([(15.4, 9), (20.6, 13.4)], PAPER, 3)
    p.oval(22, 14.8, 2.1, fill=SKIN)
    arrow(p, [(18, 14.6), (18, 21.6)], RED, 1.6, 3.6)


@icon('destiny')
def say_nobody_leaves(p):
    _said(p)
    p.box(11, 7, 21, 21.6, WOOD)
    for y in (10, 14.4, 18.8):
        p.line([(8, y + 1), (24, y - 1)], 'C8955A', 2.2)
        p.oval(10, y + .7, .8, fill=INK)
        p.oval(22, y - .8, .8, fill=INK)


@icon('destiny')
def say_nobody_dies(p):
    _said(p)
    skull(p, 16, 13, 6.4, PAPER)
    crossed(p, 8, 21, 24, 6)


@icon('destiny')
def say_help_comes(p):
    _said(p)
    p.oval(16, 21.6, 10, 2.4, fill='8E6F16')
    for x, h, c in ((10, 11, FOG), (22, 11, FOG), (16, 14, GOLD)):
        person(p, x, 21.6, h, c, SKIN, 'up' if x == 16 else 'down')


@icon('destiny')
def say_ends_badly(p):
    _said(p)
    p.line([(7, 8.6), (13, 10.4), (17, 9.4), (21, 14), (25, 20)], GOLD, 1.8)
    arrow(p, [(18, 12), (25, 20.4)], RED, 2.2, 5)
    p.oval(9, 18, 2.6, fill=RED)


@icon('destiny')
def say_my_friend(p):
    _said(p)
    p.line([(6, 13), (12, 13), (17, 15)], SKIN, 4.2)
    p.line([(26, 13), (20, 13), (15, 15)], WAX, 4.2)
    for i in range(3):
        p.line([(14 + i * 2, 13.4), (15 + i * 2, 17.4)], mix(SKIN, INK, .25), 1.3)


@icon('destiny')
def say_will_be_back(p):
    _said(p)
    p.arc(16, 14, 6.4, .2, .95, GOLD, 2.2)
    p.poly([(16, 4.6), (16, 11), (11, 7.4)], GOLD)
    person(p, 16, 18.6, 9, PAPER, SKIN)


# ================================================================== key 2: Fooling

@icon('fooling')
def paper_daggers(p):
    paper_dagger(p, 3, 18, 21, 2.6, 6)
    paper_dagger(p, 7, 25, 29, 9, 6)
    paper_dagger(p, 15, 30, 30, 19, 5.4)


@icon('fooling')
def smile(p):
    mask(p, 16, 16, 28, 'F1EADB', INK, RED, 1)
    for s in (-1, 1):
        p.oval(16 + s * 7, 18, 1.9, fill='E79A8E')


@icon('fooling')
def somersault(p):
    p.arc(16, 17, 11.4, -.24, .5, FOG, 1.5)
    p.poly([(16, 31.6), (16, 25), (11, 28.4)], FOG)
    x, y = 16, 12
    p.oval(x, y + 6.6, 2.8, fill=SKIN)
    p.line([(x, y + 3.6), (x - 1, y - 2)], RED, 4.4)
    p.line([(x - 1.4, y - 2), (x - 5, y - 7)], GOLD, 2.6)
    p.line([(x - .4, y - 2), (x + 5, y - 6)], GOLD, 2.6)
    p.line([(x, y + 2.6), (x + 6, y + 6)], RED, 2)
    p.line([(x, y + 2.6), (x - 6, y + 6)], RED, 2)


@icon('fooling')
def paper_figurine(p):
    paper_man(p, 16, 16, 29, PAPER, 'C9BD9E', INK)
    p.poly([(16, 17.4), (13.4, 14.6), (14.8, 13.2), (16, 14.2), (17.2, 13.2), (18.6, 14.6)], RED)


@icon('fooling')
def illusion(p):
    lie(p, 3, 3, 29, 29)
    p.poly([(7, 26), (7, 15), (16, 7), (25, 15), (25, 26)], '5A5C68')
    p.poly([(16, 26), (16, 18.4), (21, 18.4), (21, 26)], INK)
    p.line([(25.6, 5.6), (17, 14)], WOOD, 2.4)
    p.poly([(17.6, 11.4), (19.6, 13.6), (12.6, 18)], RED)


@icon('fooling')
def hide_a_thing(p):
    p.poly([(3, 26), (6, 15), (12, 9), (20, 9), (26, 15), (29, 26), (24, 24), (20, 27), (15, 24), (10, 27)], VELVET)
    for x0, x1 in ((9, 7), (16, 16), (23, 25)):
        p.line([(16 + (x0 - 16) * .5, 11), (x1, 23)], '5A4478', 1.4)
    p.line([(13, 14), (13, 17)], GOLD, 1.4)
    p.line([(19, 14), (19, 17)], GOLD, 1.4)


@icon('fooling')
def reveal(p):
    p.poly([(16, 1), (1.6, 31), (30.4, 31)], '6A5A2A')
    p.poly([(16, 1), (7, 31), (25, 31)], GOLD)
    p.oval(16, 28, 10, 2.6, fill='FFF2C0')
    p.line([(9.4, 18.6), (13, 14.6)], DARK, 2.6)
    p.line([(18, 16.8), (24.4, 14)], DARK, 2.6)
    person(p, 16, 28, 17, DARK, SKIN)
    p.box(11.6, 9.6, 20.4, 11, DARK)
    p.box(13.4, 5.6, 18.6, 10, DARK)


@icon('fooling')
def false_thought(p):
    face_of(p, 11, 23, 8, SKIN, INK, 'A0564A', -.6, '3A2A20')
    speech(p, 13, 2.4, 30, 14, PAPER, tail=None)
    sad(p, 21.4, 8.4, 5, RED)
    p.oval(18.6, 6, 1, fill=INK)
    p.oval(24.2, 6, 1, fill=INK)


@icon('fooling')
def blind_stupidity(p):
    face_of(p, 16, 18, 12.6, SKIN, None, 'A0564A', -.2)
    p.arc(16, 17, 10.6, -.26, .26, 'D8454C', 5.4, 13)
    for s in (-1, 1):
        ring(p, 16 + s * 4.6, 17, 3.2, INK, 1.1)
        p.oval(16 + s * 4.6, 17, 1, fill=INK)
    p.poly([(5, 8), (1.4, 15), (6.6, 12)], GOLD)
    p.poly([(27, 8), (30.6, 15), (25.4, 12)], GOLD)
    p.oval(2, 16, 1.6, fill=GOLD)
    p.oval(30, 16, 1.6, fill=GOLD)


@icon('fooling')
def fool_time(p):
    p.oval(16, 17, 12.8, fill='8E6F16')
    p.oval(16, 17, 10.6, fill=PAPER)
    for i in range(12):
        a = math.tau * i / 12
        p.line([(16 + math.sin(a) * 8.4, 17 - math.cos(a) * 8.4), (16 + math.sin(a) * 9.4, 17 - math.cos(a) * 9.4)], INK, 1)
    p.line([(10.6, 16), (12.4, 14.6), (14.2, 16)], INK, 1.4)
    p.line([(17.8, 16), (19.6, 14.6), (21.4, 16)], INK, 1.4)
    sad(p, 16, 21.6, 6, RED)
    p.line([(13, 3), (19, 3)], '8E6F16', 2.6)


@icon('fooling')
def fool_history(p):
    book(p, 16, 18, 28, '6A3A2A', PAPER, None, False)
    p.oval(9.6, 16.6, 1.2, fill=INK)
    p.oval(22.4, 16.6, 1.2, fill=INK)
    sad(p, 16, 21.4, 8, RED)
    for x, y in ((8, 5), (16, 3), (24, 5)):
        p.oval(x, y, 1.5, fill=PALE)


@icon('fooling')
def fool_fate(p):
    _gear(p, 'D8454C')
    for s in (-1, 1):
        p.line([(16 + s * 5, 12), (16 + s * 3.4, 14.4)], PAPER, 1.6)
        p.line([(16 + s * 3.4, 12), (16 + s * 5, 14.4)], PAPER, 1.6)
    sad(p, 16, 19, 6, GOLD)


@icon('fooling')
def lies_talk(p):
    """What one of your Lies does next."""
    lie(p, 3, 5, 18, 30)
    person(p, 10.6, 28, 20, FOG, SKIN)
    arrow(p, [(20, 17), (29.6, 17)], GOLD, 2.6, 6)


# the nine pictures one paints on the air
def _painted(p, back='2E3542'):
    p.box(2, 2, 30, 30, '6A4A2A')
    p.box(4.4, 4.4, 27.6, 27.6, back)


@icon('fooling')
def paint_fire(p):
    _painted(p)
    flame(p, 16, 26.6, 21)


@icon('fooling')
def paint_pit(p):
    _painted(p, '6E8A5A')
    p.oval(16, 18, 10, 6.4, fill='4A3A2A')
    p.oval(16, 19, 8.6, 5, fill='0A080E')


@icon('fooling')
def paint_wall(p):
    _painted(p, '9AB4C8')
    wall(p, 4.4, 11, 27.6, 27.6)


@icon('fooling')
def paint_beast(p):
    _painted(p)
    wolf(p, 14.6, 16, 9.6, '7A6A5A', GOLD)


@icon('fooling')
def paint_thunder(p):
    _painted(p)
    cloud(p, 16, 10, 6.4, '6A7084')
    bolt(p, 16, 20.6, 14, GOLD)


@icon('fooling')
def paint_treasure(p):
    _painted(p)
    p.box(7, 16, 25, 25.6, WOOD)
    p.poly([(7, 13), (9, 8), (23, 8), (25, 13)], '9A6A40')
    for x in (10, 14, 18, 22):
        p.oval(x, 14.6, 2.6, fill=GOLD)
    p.box(14.4, 17, 17.6, 20.6, GOLD)


@icon('fooling')
def paint_stranger(p):
    _painted(p)
    p.poly([(8, 27.6), (10, 17), (22, 17), (24, 27.6)], '3A3C48')
    face_of(p, 16, 12.6, 5.4, SKIN)
    p.box(9.6, 8, 22.4, 9.6, DARK)
    p.box(12, 4.6, 20, 8.4, DARK)


@icon('fooling')
def paint_falling_sky(p):
    _painted(p, '1C2440')
    for x, y, r in ((9, 8, 3), (22, 7, 2.4), (24, 15, 2)):
        star(p, x, y, r, PALE)
    for a, b in (((5, 6), (13, 14)), ((13, 14), (10, 20)), ((13, 14), (21, 17)), ((21, 17), (27, 12)), ((21, 17), (20, 27))):
        p.line([a, b], '9AB4E8', 1.4)
    arrow(p, [(16, 17), (16, 27)], RED, 2, 5)


@icon('fooling')
def paint_made_up(p):
    _painted(p, 'E9E0CC')
    p.line([(9, 21), (12, 11), (16, 19), (20, 9), (23, 21)], RED, 1.9)
    p.line([(26.6, 27), (19.6, 19)], WOOD, 2.6)
    p.poly([(21, 18), (18.6, 20.6), (16, 15.4)], INK)


# the six thoughts
def _thinks(p, c=PAPER):
    speech(p, 2.6, 2.6, 29.4, 22.6, c, tail=None)


@icon('fooling')
def thought_already_dead(p):
    _thinks(p)
    p.poly([(11, 21), (11, 11)] + [(16 - math.cos(a) * 5, 11 - math.sin(a) * 5) for a in np.linspace(0, math.pi, 9)] + [(21, 21)], STONE)
    p.line([(13.6, 11.6), (18.4, 11.6)], INK, 1.2)
    p.line([(16, 9), (16, 16.6)], INK, 1.2)


@icon('fooling')
def thought_traitor(p):
    _thinks(p)
    person(p, 11, 21, 14, '5A6A8A', SKIN)
    person(p, 20.6, 21, 14, RED, SKIN)
    blade(p, 18.6, 15, 12.6, 12, 2, STEEL, INK, INK)


@icon('fooling')
def thought_behind_me(p):
    _thinks(p)
    p.poly([(14, 21.4), (16, 8), (20, 4.8), (25, 8), (27.4, 21.4)], INK)
    p.oval(18.8, 9.6, 1.2, fill=RED)
    p.oval(22.8, 9.6, 1.2, fill=RED)
    person(p, 9.6, 21, 12, '8A6A4A', SKIN)


@icon('fooling')
def thought_empty_hands(p):
    _thinks(p)
    hand(p, 10.6, 13, 6, SKIN)
    hand(p, 21.4, 13, 6, SKIN)


@icon('fooling')
def thought_save_myself(p):
    _thinks(p)
    p.oval(20.6, 7.6, 2.4, fill=SKIN)
    p.line([(19, 10.6), (16, 15)], '5A6A8A', 3.6)
    p.line([(16, 15), (19.6, 18), (18.6, 21)], '5A6A8A', 2)
    p.line([(16, 15), (12.4, 18), (8.6, 17.4)], '5A6A8A', 2)
    p.line([(18.6, 11.4), (22.6, 13.6)], '5A6A8A', 1.7)
    for y in (8, 11.6, 15):
        p.line([(4.8, y), (10, y)], 'B0A486', 1.2)


@icon('fooling')
def thought_have_won(p):
    _thinks(p)
    p.poly([(9, 19), (7.6, 8.6), (12, 12.4), (16, 6), (20, 12.4), (24.4, 8.6), (23, 19)], YELLOW)
    p.oval(16, 15, 1.8, fill=RED)


# ================================================================== key 3: Grafting

@icon('grafting')
def air_bullet(p):
    p.line([(2.6, 28.4), (8, 23)], SKIN, 5)
    p.line([(8, 23), (14.4, 18.6)], SKIN, 3)
    p.line([(8, 23), (9, 15)], SKIN, 3)
    for i, r in enumerate((3, 4.6, 6.4)):
        x, y = 17.6 + i * 3.4, 16 - i * 3.4
        p.arc(x, y, r, .0, .25, (WHITE, PALE, FOG)[i], 1.8)
    star(p, 13, 15, 3.4, GOLD)


@icon('grafting')
def damage_transfer(p):
    p.oval(9, 9, 6.6, fill=SKIN)
    p.oval(23, 23, 6.6, fill=SKIN)
    for i in (-1, 0, 1):
        p.line([(20.6, 22 + i * 2.6), (25.4, 24 + i * 2.6)], BLOOD, 1.4)
    p.line([(6, 9), (12, 9)], mix(SKIN, INK, .3), 1.2)
    p.line([(13, 13), (15.4, 13.4), (16.4, 17), (19, 18)], TWINE, 1.7)
    arrow(p, [(21, 6), (25.6, 8), (26, 14)], BLOOD, 1.8, 4.6)


@icon('grafting')
def flaming_jump(p):
    flame(p, 8.6, 28.6, 20)
    flame(p, 24, 28.6, 20)
    p.arc(16, 11, 7.4, -.23, .23, PALE, 1.8, 6)
    p.poly([(24.6, 13.6), (20.4, 10.4), (25.6, 7.6)], PALE)


@icon('grafting')
def control_flames(p):
    hand(p, 16, 23, 8.4, SKIN)
    flame(p, 16, 19, 18)


@icon('grafting')
def sleight_of_hand(p):
    p.poly([(32, 18), (24, 14.6), (21, 19), (25, 27), (32, 29)], DARK)
    p.poly([(24, 14.6), (21, 13.4), (18, 18), (21, 19.4)], WHITE)
    hand(p, 14, 14, 8.6, PALE, turn=-1.1)
    card(p, 6.6, 20.6, 14, PAPER, -.1, mark=RED)
    for x, y in ((5, 6), (11, 3), (27, 7)):
        star(p, x, y, 2.4, GOLD)


@icon('grafting')
def two_places(p):
    p.box(1.6, 3, 15, 29, '7FA8C8')
    p.poly([(1.6, 29), (1.6, 20), (8, 14), (15, 21), (15, 29)], '5E8A56')
    p.box(17, 3, 30.4, 29, '2A2234')
    p.poly([(17, 29), (17, 23), (23, 17), (30.4, 24), (30.4, 29)], '7A3A2A')
    seam(p, [(16, 2), (15.4, 11), (16.6, 21), (16, 30)], 6, 8)


@icon('grafting')
def no_way_out(p):
    ring(p, 16, 16, 12, TWINE, 2.6)
    for i in range(14):
        a = math.tau * i / 14
        p.line([(16 + math.sin(a) * 9.6, 16 - math.cos(a) * 9.6), (16 + math.sin(a + .14) * 14.4, 16 - math.cos(a + .14) * 14.4)], '8A5A30', 1.5)
    person(p, 16, 22.6, 13, PALE, SKIN)


@icon('grafting')
def skip_the_middle(p):
    p.box(2, 11, 9.4, 21, YELLOW)
    p.box(22.6, 11, 30, 21, RED)
    for x in (12, 16, 20):
        p.line([(x, 14.6), (x, 17.4)], '6A5A4A', 1.4)
    p.arc(16, 13, 10, -.22, .22, TWINE, 2.2, 9)
    p.poly([(26.6, 13), (21.4, 10.4), (27, 6.4)], TWINE)


@icon('grafting')
def another_target(p):
    for r, c in ((9, RED), (6.4, PAPER), (3.6, RED)):
        p.oval(21, 11, r, fill=c)
    p.oval(21, 11, 1.4, fill=INK)
    p.line([(2, 29), (6, 24)], FOG, 1.6)
    arrow(p, [(3, 14), (9, 20.4), (17, 14)], TWINE, 2.4, 6)


@icon('grafting')
def lend_a_concept(p):
    ring(p, 16, 13, 10.4, TWINE, 2.2)
    p.poly(about([(-.5, .1), (-.16, -.24), (.5, -.3), (.2, .16), (-.3, .26)], -.02, 16, 13, 15), PAPER)
    p.line([(9.6, 17), (21, 9.6)], '8A7A5A', 1.2)
    knot(p, 16, 25.4, 3.6, TWINE)


@icon('grafting')
def no_distance(p):
    hand(p, 8.4, 20, 6.6, SKIN, fist=True)
    seam(p, [(16, 6), (15.6, 16), (16, 28)], 4, 6)
    for i in range(6):
        a = math.tau * (.02 + i / 6 * .5)
        p.line([(22 + math.sin(a) * 2.6, 18 - math.cos(a) * 2.6), (22 + math.sin(a) * 8, 18 - math.cos(a) * 8)], WHITE if i % 2 else GOLD, 1.9)
    p.oval(21.4, 18, 2.6, fill=RED)


@icon('grafting')
def the_star(p):
    rays(p, 16, 16, 9, 15, 12, 'F07020', 2.6)
    p.oval(16, 16, 10, fill='F0A030')
    p.oval(16, 16, 7.6, fill='FFE08A')
    p.oval(13.4, 13.4, 3, fill=WHITE)


@icon('grafting')
def star_breaks(p):
    """The star in your own hands, when a blow puts it out."""
    p.oval(16, 14, 10, fill='5A2A1A')
    p.oval(16, 14, 8, fill='F07020')
    for pts in (((16, 3), (14, 10), (19, 14), (15, 24)), ((19, 14), (26, 13)), ((14, 10), (6.6, 12))):
        p.line(pts, INK, 1.8)
    hand(p, 8, 27, 5, SKIN, turn=.4)
    hand(p, 24, 27, 5, SKIN, turn=-.4)


@icon('grafting')
def flames_ring(p):
    p.oval(16, 22, 13, 5, fill=None, edge='C8501A', width=2)
    for i in range(7):
        a = math.tau * (.26 + .48 * i / 6)
        flame(p, 16 + math.sin(a) * 13, 24 - math.cos(a) * 5, 9 + (i % 2) * 2)
    person(p, 16, 23, 15, DARK, SKIN)


@icon('grafting')
def flames_whip(p):
    pts = [(4, 29), (9, 20), (17, 22), (24, 15), (19, 7), (28, 3)]
    p.line(pts, 'C8501A', 4)
    p.line(pts, FIRE, 2.6)
    p.line(pts[:-1], 'FFD860', 1)
    star(p, 28, 4, 4, 'FFD860', 5)


@icon('grafting')
def flames_call(p):
    flame(p, 21, 29, 16)
    for a, b in (((20, 10), (14, 6)), ((16, 14), (9, 11)), ((14, 19), (6, 17))):
        arrow(p, [a, b], GOLD, 1.7, 4)


@icon('grafting')
def flames_out(p):
    p.poly([(12, 28), (10, 23), (14, 18), (16, 21), (19, 16), (22, 23), (20, 28)], '4A4048')
    p.oval(16, 26, 2.6, fill='E0581E')
    p.line([(16, 15), (13.6, 11), (18, 7), (15, 2)], FOG, 2)
    crossed(p, 6, 26, 26, 8)


@icon('grafting')
def flames_wait(p):
    p.oval(16, 16, 10, fill='C8501A')
    p.oval(16, 16, 7.4, fill='FFB040')
    p.line([(6, 16), (26, 16)], TWINE, 2)
    p.line([(16, 6), (16, 26)], TWINE, 2)
    knot(p, 16, 16, 3.4, TWINE)
    p.oval(26, 6, 4.6, fill=PAPER)
    p.line([(26, 3.4), (26, 6.4), (28, 7.4)], INK, 1.1)


@icon('grafting')
def flames_jump_friend(p):
    flame(p, 16, 30, 28, 'F07020', 'FFD860')
    person(p, 12, 28, 13, DARK, SKIN)
    person(p, 20.4, 28, 13, '5A6A8A', SKIN)


@icon('grafting')
def sleight_take(p):
    p.poly([(16, 32), (14, 20), (24, 17), (32, 21), (32, 32)], '5A4A3A')
    p.line([(15, 21), (30, 19)], '3A2E22', 2)
    hand(p, 14, 13, 7.6, PALE, turn=2.4)
    p.oval(9, 22, 3.2, fill=GOLD)


@icon('grafting')
def sleight_swap(p):
    blade(p, 5, 13, 14, 4, 3, STEEL, GOLD, WOOD)
    p.oval(23, 23, 5, fill='B04A3A')
    p.line([(23, 18.6), (24.6, 15.6)], LEAF, 1.8)
    arrow(p, [(17, 6), (25, 7), (26, 14)], TWINE, 2, 4.8)
    arrow(p, [(15, 26), (7, 25), (6, 18)], TWINE, 2, 4.8)


@icon('grafting')
def sleight_pull(p):
    p.box(6, 24.4, 26, 27, DARK)
    p.poly([(9, 25), (8, 14), (24, 14), (23, 25)], DARK)
    p.line([(8.8, 21), (23.2, 21)], RED, 2.4)
    for s in (-1, 1):
        p.line([(16 + s * 2.2, 12), (16 + s * 3.4, 3.4)], WHITE, 3)
        p.line([(16 + s * 2.4, 10), (16 + s * 3.2, 5)], 'E8A8A8', 1.2)
    p.oval(16, 13, 4.6, 3.6, fill=WHITE)
    p.oval(14.2, 12.6, .8, fill=INK)
    p.oval(17.8, 12.6, .8, fill=INK)


@icon('grafting')
def let_go(p):
    """The knot is undone."""
    for s, c in ((-1, TWINE), (1, '8A5A30')):
        p.line([(16 + s * 14, 9), (16 + s * 7, 10), (16 + s * 3.6, 16), (16 + s * 7, 22), (16 + s * 14, 23)], c, 3.4)
    star(p, 16, 16, 4, WHITE)


# what one skips: a beginning tied to its end
def _skipped(p):
    p.box(1.6, 26, 9, 30.4, YELLOW)
    p.box(23, 26, 30.4, 30.4, RED)
    p.arc(16, 28, 7, -.25, .25, TWINE, 1.7, 5)
    p.poly([(24.6, 28.4), (20.6, 26.6), (25, 23.6)], TWINE)


@icon('grafting')
def skip_furnace(p):
    _skipped(p)
    wall(p, 7, 2, 25, 21, '8C8E98', high=4.6)
    p.box(11, 11, 21, 19, INK)
    flame(p, 16, 19, 8)


@icon('grafting')
def skip_potion(p):
    _skipped(p)
    p.box(14, 2, 18, 9, PALE)
    p.oval(16, 14.6, 7.2, fill=PALE)
    p.poly([(9.6, 14)] + [(16 - math.cos(a) * 6, 14 + math.sin(a) * 6.4) for a in np.linspace(0, math.pi, 11)], 'C04A9A')
    p.oval(14, 17, 1.1, fill='F0A8DC')


@icon('grafting')
def skip_field(p):
    _skipped(p)
    for x, k in ((8, 0), (13, 1), (19, 0), (24, 1)):
        p.line([(x, 22), (x + 1, 7 + k)], 'B08A2E', 1.4)
        for i in range(4):
            p.oval(x + (1.6 if i % 2 else -.4), 5 + k + i * 2.6, 1.5, 2, fill=GOLD)


@icon('grafting')
def skip_animal(p):
    _skipped(p)
    p.oval(16, 12, 8.4, 5.6, fill=WHITE)
    p.box(9.6, 15, 11.8, 21.6, '5A4A3A')
    p.box(19.6, 15, 21.8, 21.6, '5A4A3A')
    p.oval(24.4, 9, 3.2, fill='5A4A3A')


@icon('grafting')
def skip_bow(p):
    _skipped(p)
    p.arc(10, 12, 10, .02, .48, WOOD, 2.4)
    p.line([(10.6, 2.4), (8, 12), (10.6, 21.6)], PALE, 1)
    arrow(p, [(8, 12), (28, 12)], STEEL, 1.7, 5)


@icon('grafting')
def skip_fuse(p):
    _skipped(p)
    p.box(9, 8, 23, 21.6, RED)
    p.box(9, 12.4, 23, 17.4, PAPER)
    p.line([(16, 8), (17, 5), (20.6, 3.6)], INK, 1.4)
    star(p, 22, 3.6, 3.4, GOLD, 5)


@icon('grafting')
def skip_curse(p):
    _skipped(p)
    skull(p, 16, 11.4, 7.6, 'C8B8DC', '2A1A3A')


@icon('grafting')
def skip_meal(p):
    _skipped(p)
    p.oval(17.6, 9, 6.6, 5.8, fill='B8683A')
    p.line([(12, 14.6), (7.4, 19)], PAPER, 2.8)
    p.oval(6.4, 18.4, 1.7, fill=PAPER)
    p.oval(8.4, 20.4, 1.7, fill=PAPER)


@icon('grafting')
def skip_life(p):
    _skipped(p)
    p.poly([(16, 21)] + [(16 + s * (4.4 + math.sin(t) * 4.4), 8.6 - math.cos(t) * 4.2 + max(0, t - 1.6) * 3.8) for s, ts in ((-1, np.linspace(2.4, -1.2, 9)), (1, np.linspace(-1.2, 2.4, 9))) for t in ts], RED)
    p.line([(16, 4.6), (14, 9), (18, 12), (16, 19)], INK, 1.5)


# whom everything is aimed at from now on
def _aim(p, x=16, y=16, r=13):
    ring(p, x, y, r, RED, 1.8)
    for i in range(4):
        a = math.tau * i / 4
        p.line([(x + math.sin(a) * r * .72, y - math.cos(a) * r * .72), (x + math.sin(a) * r * 1.16, y - math.cos(a) * r * 1.16)], RED, 1.8)


@icon('grafting')
def target_enemy(p):
    person(p, 16, 26, 20, '6A3A3A', SKIN)
    _aim(p)


@icon('grafting')
def target_stone(p):
    p.poly([(7, 24), (8, 15), (13, 10), (20, 9.6), (25, 15), (25.4, 24)], STONE)
    p.line([(12, 15), (15, 12.4)], PALE, 1.4)
    _aim(p)


@icon('grafting')
def target_itself(p):
    person(p, 16, 25, 17, '6A3A3A', SKIN)
    p.arc(16, 16, 12.6, .1, .82, RED, 2)
    p.poly([(4.6, 5.4), (11, 6.6), (6.2, 11.4)], RED)


# fifteen ideas, each in its ring of twine
def _idea(p):
    p.oval(16, 14, 13.2, fill=TWINE)
    p.oval(16, 14, 11.2, fill=NIGHT)
    for i in range(12):
        a = math.tau * i / 12
        p.line([(16 + math.sin(a) * 11.4, 14 - math.cos(a) * 11.4), (16 + math.sin(a + .14) * 13, 14 - math.cos(a + .14) * 13)], '8A5A30', .9)
    p.line([(16, 27), (13, 31.4)], TWINE, 1.7)
    p.line([(16, 27), (19, 31.4)], TWINE, 1.7)
    p.oval(16, 27.4, 2, fill='B8803A')


def idea(name):
    def keep(draw):
        def both(p):
            _idea(p)
            draw(p)
        icon('grafting', 'idea_' + name)(both)
        return draw
    return keep


@idea('light')
def _(p):
    p.poly([(9, 20), (10, 13), (17, 6.6), (23, 6), (21, 13), (14, 19)], PAPER)
    p.line([(8, 22), (20, 9)], '9A8A6A', 1.1)


@idea('heavy')
def _(p):
    p.poly([(7, 9), (21, 9), (26, 10.6), (20, 14.4), (18, 14.4), (18, 17), (21, 20), (10, 20), (13, 17), (13, 14.4), (9, 13)], STEEL)


@idea('slippery')
def _(p):
    p.poly([(9, 10), (18, 7), (23.6, 10), (23.6, 18), (15, 21.4), (9, 18)], '9AD4F0')
    p.line([(9, 10), (15, 13), (23.6, 10)], WHITE, 1.1)
    p.line([(15, 13), (15, 21)], WHITE, 1.1)


@idea('burning')
def _(p):
    p.line([(16, 22.6), (16, 14)], WOOD, 2.8)
    flame(p, 16, 15, 10)


@idea('brittle')
def _(p):
    p.box(9.6, 7.6, 22.4, 20.4, 'BFE0EC')
    for a, b in (((16, 13), (11, 8.6)), ((16, 13), (22, 11)), ((16, 13), (18, 20)), ((16, 13), (10, 18))):
        p.line([a, b], '2A4A5A', 1.1)


@idea('dry')
def _(p):
    p.box(8.6, 9.6, 23.4, 18.8, 'E0C04A')
    for x, y in ((11, 12), (14.6, 15.6), (17.6, 11.6), (21, 15.4), (11.4, 16.6)):
        p.oval(x, y, 1.1, fill='8E6F16')


@idea('loud')
def _(p):
    bell(p, 16, 14, 14, GOLD, '8E6F16')
    p.arc(16, 14, 9.6, .18, .32, PALE, 1.2)
    p.arc(16, 14, 9.6, .68, .82, PALE, 1.2)


@idea('soft')
def _(p):
    for x, y, r in ((12, 15, 4.4), (20, 15, 4.4), (16, 11.4, 5), (16, 17, 4.6)):
        p.oval(x, y, r, fill=PALE)
    p.arc(16, 13, 3, .5, .95, FOG, 1)


@idea('prickly')
def _(p):
    p.box(13, 6.6, 19, 21.6, LEAF)
    for i in range(5):
        for s in (-1, 1):
            p.line([(16 + s * 2.8, 8.4 + i * 2.8), (16 + s * 6, 7.4 + i * 2.8)], PAPER, 1)


@idea('sticky')
def _(p):
    p.poly([(9, 7), (23, 7), (23, 11), (21.4, 11), (21.4, 17), (19, 17), (19, 12), (16.4, 12), (16.4, 21), (13.8, 21), (13.8, 12), (11, 12), (11, 15), (9, 15)], 'F0A830')
    p.line([(10.6, 8.6), (17, 8.6)], 'FFE0A0', 1.1)


@idea('slow')
def _(p):
    p.oval(16, 14, 7.6, fill=PAPER)
    p.line([(16, 14), (16, 9)], INK, 1.4)
    p.line([(16, 14), (19.4, 15.4)], INK, 1.4)


@idea('target')
def _(p):
    arrow(p, [(9, 21), (22.6, 7.4)], PAPER, 1.7, 5.4)
    p.line([(8, 18), (9, 21), (12, 22)], RED, 1.8)


@idea('delicious')
def _(p):
    p.poly([(7.6, 16.4), (9, 11), (13, 8.6), (19, 8.6), (23, 11), (24.4, 16.4), (21, 19), (11, 19)], 'D89A4A')
    for x in (12, 16, 20):
        p.line([(x - 1, 14), (x + 1, 11)], '8A5A2A', 1.2)


@idea('young')
def _(p):
    p.oval(16, 19, 3, 2.6, fill=WOOD)
    p.line([(16, 17), (16, 10.6)], LEAF, 1.6)
    p.poly([(16, 11.6), (10, 11), (9, 6.6), (14, 7)], '8CC05A')
    p.poly([(16, 11.6), (22, 11), (23, 6.6), (18, 7)], '8CC05A')


@idea('open')
def _(p):
    book(p, 16, 14, 16, '8A3A3A', PAPER, '6A5A4A')


# ================================================================== key 4: Shapeshifting

@icon('shapeshifting')
def take_a_face(p):
    face_of(p, 9, 13, 7.6, SKIN, INK, 'A0564A', .4, '6A3A20')
    mask(p, 22.6, 17, 19, WAX, INK, 'A0564A', .5)
    arrow(p, [(9, 25), (12, 29), (17.4, 28.4)], GOLD, 1.8, 5)


@icon('shapeshifting')
def no_face(p):
    p.poly([(5, 32), (7, 24), (25, 24), (27, 32)], NIGHT)
    mask(p, 16, 14, 25, WAX, None)
    p.oval(12.4, 12, 1.6, 1.1, fill=mix(WAX, INK, .16))
    p.oval(19.6, 12, 1.6, 1.1, fill=mix(WAX, INK, .16))
    p.arc(16, 16, 5, .4, .6, mix(WAX, INK, .16), 1)


@icon('shapeshifting')
def wipe_the_face(p):
    face_of(p, 13, 18, 11.4, SKIN, None)
    p.oval(8.6, 17, 1.6, fill=INK)
    p.poly([(12, 4), (32, 4), (32, 30), (17, 30)], NIGHT)
    hand(p, 22, 17, 9, WHITE, turn=.12)
    for x, y in ((13, 7), (14.4, 27), (12.4, 23)):
        p.oval(x, y, 1.2, fill=PALE)


@icon('shapeshifting')
def give_a_face(p):
    hand(p, 9, 24, 6.6, SKIN, turn=.6)
    mask(p, 19, 13, 21, WAX, INK, RED, .9, lean=.03)
    star(p, 28, 5, 3, GOLD)


@icon('shapeshifting')
def small_as_a_bookmark(p):
    book(p, 16, 18, 29, '5A3A2A', PAPER, 'B0A486')
    p.poly([(13, 3), (20, 3), (20, 26), (16.5, 22.6), (13, 26)], 'D89078')
    eye(p, 16.5, 10, 3.9, GOLD, WHITE, INK, INK)


@icon('shapeshifting')
def body_and_spirit(p):
    person(p, 16, 30, 28, SKIN, SKIN)
    ghost(p, 21.4, 15, 25, PALE, INK, 'A6E4EA')
    p.line([(16, 2), (16, 30)], GOLD, 1.3)


@icon('shapeshifting')
def change_the_place(p):
    p.poly([(2, 24), (9, 12), (16, 24)], LEAF)
    p.box(2, 24, 16, 29, '6A4A2A')
    water(p, 16, 30, 22, 29, SEA, PALE, 1.5, 1.4)
    p.arc(16, 13, 9, -.22, .2, GOLD, 2)
    p.poly([(26.4, 11.6), (22.6, 6), (28, 5.6)], GOLD)


@icon('shapeshifting')
def shrink_an_enemy(p):
    """Small as a Bookmark, turned on an enemy: between the pages with them."""
    book(p, 16, 19, 30, '4A2A2A', PAPER, None, False)
    person(p, 16, 25, 17, '6A3A3A', SKIN, 'up')
    p.line([(4, 6), (11, 10)], RED, 2)
    p.line([(28, 6), (21, 10)], RED, 2)


@icon('shapeshifting')
def the_list(p):
    """The faces you know."""
    p.box(3, 2, 29, 30, PAPER)
    for i, (x, y) in enumerate(((10, 9.6), (22, 9.6), (10, 22), (22, 22))):
        mask(p, x, y, 10.6, (WAX, 'C9A08A', 'F1EADB', 'A88468')[i], INK, 'A0564A', (.6, -.6, 0, .9)[i])


def _wiped(p, gone):
    mask(p, 16, 16, 27, WAX, None if 'eyes' in gone else INK, None if 'mouth' in gone else 'A0564A', .3)


@icon('shapeshifting')
def wipe_eyes(p):
    _wiped(p, ('eyes',))
    for s in (-1, 1):
        p.line([(16 + s * 2.6, 13.6), (16 + s * 8, 13.6)], 'B89A78', 1.5)


@icon('shapeshifting')
def wipe_mouth(p):
    _wiped(p, ('mouth',))
    p.line([(11.6, 22), (20.4, 22)], 'C8AC88', 1.4)


@icon('shapeshifting')
def wipe_name(p):
    p.box(2, 9, 30, 23, '6A4A2A')
    p.box(4, 11, 28, 21, PAPER)
    p.line([(7, 16), (12, 14.6), (13, 17)], 'C8B48E', 1.7)
    p.poly([(14, 11), (28, 11), (28, 21), (17, 21)], WAX)
    p.oval(6.4, 6, 1.4, fill=PALE)
    p.oval(25.6, 26, 1.4, fill=PALE)


@icon('shapeshifting')
def wipe_shape(p):
    p.poly([(12, 4), (20, 4), (22, 10), (19, 13), (25, 16), (26, 24), (21, 27), (22, 31), (17, 27), (13, 30.6), (12, 26), (6, 24), (7, 16), (12.4, 13), (9.6, 9)], WAX)
    for x, y in ((8, 27.4), (25, 29), (4.6, 20)):
        drop(p, x, y, 4.4, WAX)


@icon('shapeshifting')
def wipe_hands(p):
    for x in (9.6, 22.4):
        p.oval(x, 13, 6.6, fill=WAX)
        p.box(x - 4, 17, x + 4, 29, '5A6A8A')
        p.oval(x - 1.6, 10.6, 1.8, fill='F8E8D0')


@icon('shapeshifting')
def wipe_neighbour(p):
    mask(p, 23.4, 18, 18, mix(WAX, INK, .3), None)
    p.box(14.6, 9, 17.4, 27, '3A3432')
    mask(p, 8.6, 18, 18, WAX, None)
    arrow(p, [(8, 6.6), (16, 3), (23.4, 6.8)], GOLD, 1.6, 4)


@icon('shapeshifting')
def wipe_itself(p):
    p.oval(16, 7.6, 5, fill=None, edge=WAX, width=1.4)
    for a, b in (((16, 13), (16, 21)), ((16, 15), (9, 20)), ((16, 15), (23, 20)), ((16, 21), (11, 29)), ((16, 21), (21, 29))):
        for i in range(3):
            u, v = i / 3, (i + .5) / 3
            p.line([(a[0] + (b[0] - a[0]) * u, a[1] + (b[1] - a[1]) * u), (a[0] + (b[0] - a[0]) * v, a[1] + (b[1] - a[1]) * v)], WAX, 1.6)


# what a whole place can become
@icon('shapeshifting')
def place_sea(p):
    p.box(1.6, 3, 30.4, 29, '9AC4D8')
    water(p, 1.6, 30.4, 14, 29, SEA, WHITE, 2, 1.8)
    water(p, 1.6, 30.4, 21, 29, '2A5A6E', 'A6D4E0', 2.5, 1.4, .4)


@icon('shapeshifting')
def place_sky(p):
    p.box(1.6, 3, 30.4, 29, '7FB4E0')
    cloud(p, 10, 25, 5, WHITE)
    cloud(p, 23, 22, 4.4, PALE)
    p.oval(17, 8, 2.1, fill=SKIN)
    p.line([(17, 10.6), (16, 14.6)], RED, 3.2)
    p.line([(17, 11), (12, 8)], RED, 1.7)
    p.line([(17, 11), (22, 8)], RED, 1.7)


@icon('shapeshifting')
def place_desert(p):
    p.box(1.6, 3, 30.4, 29, 'F0D08A')
    p.oval(16, 10, 6.4, fill='FFF2C0')
    rays(p, 16, 10, 7.6, 11, 12, 'FFFFFF', 1.2)
    p.poly([(1.6, 29), (1.6, 23), (10, 18.6), (20, 23), (30.4, 19), (30.4, 29)], 'C8944A')


@icon('shapeshifting')
def place_stage(p):
    p.box(1.6, 3, 30.4, 29, DARK)
    p.poly([(16, 3), (9, 25), (23, 25)], GOLD)
    p.box(1.6, 24, 30.4, 29, WOOD)
    for s in (-1, 1):
        p.poly([(16 + s * 14.4, 3), (16 + s * 5, 3), (16 + s * 9.4, 13), (16 + s * 8.6, 24.6), (16 + s * 14.4, 24.6)], RED)
        p.line([(16 + s * 12, 5), (16 + s * 11.6, 23)], '7A1820', 1.3)


@icon('shapeshifting')
def place_library(p):
    p.box(1.6, 2, 30.4, 30, '4A3220')
    cs = (RED, '4F7A9A', YELLOW, '6F8A4A', '7A5A8A', PAPER)
    for r in range(3):
        y = 4 + r * 8.8
        for i in range(9):
            p.box(4 + i * 2.7, y + (i * 5 + r) % 3 * .6, 6.3 + i * 2.7, y + 7, cs[(i * 2 + r * 3) % 6])


@icon('shapeshifting')
def place_city(p):
    p.box(1.6, 3, 30.4, 29, '2A3044')
    for x0, x1, y in ((3, 11, 12), (12, 21, 6), (22, 29, 14)):
        p.box(x0, y, x1, 29, '5A5058')
        p.poly([(x0 - .6, y), ((x0 + x1) / 2, y - 4), (x1 + .6, y)], '3A2E34')
        for r in range(4):
            for c in range(2):
                yy = y + 2.6 + r * 5
                if yy < 26:
                    p.box(x0 + 1.2 + c * 3.8, yy, x0 + 3.4 + c * 3.8, yy + 3, GOLD)


# ================================================================== key 5: Puppetry

THREAD = 'C9C2DE'


def puppet(p, x, y, h, fill='6A6284', face=PAPER, arms=None):
    """A small wooden doll. Gives back where its hands are."""
    p.oval(x, y - h * .84, h * .15, fill=face)
    p.poly([(x - h * .15, y - h * .66), (x + h * .15, y - h * .66), (x + h * .11, y - h * .36), (x - h * .11, y - h * .36)], fill)
    hands = []
    for s in (-1, 1):
        a = (arms or ((-.36, -.5), (.36, -.5)))[0 if s < 0 else 1]
        e = (x + s * h * .28, y - h * .5)
        q = (x + a[0] * h, y + a[1] * h)
        p.line([(x + s * h * .14, y - h * .62), e, q], fill, h * .085)
        p.oval(*e, h * .05, fill=GOLD)
        hands.append(q)
        k = (x + s * h * .11, y - h * .18)
        p.line([(x + s * h * .07, y - h * .36), k, (x + s * h * .13, y - h * .01)], fill, h * .095)
        p.oval(*k, h * .05, fill=GOLD)
    return hands


@icon('puppetry')
def take_the_threads(p):
    hand(p, 16, 9, 8, SKIN, turn=math.pi)
    for i, x in enumerate((9.6, 13.4, 17.6, 21.6)):
        p.line([(x, 17), (x + (x - 16) * .5, 31)], THREAD, 1.1)
    p.line([(24, 9), (29, 24)], THREAD, 1.1)


@icon('puppetry')
def pull_a_thread(p):
    hs = puppet(p, 14, 31, 21, arms=((-.36, -.42), (.02, -.82)))
    p.line([hs[1], (24, 5)], THREAD, 1.4)
    hand(p, 25, 5, 4.6, SKIN, fist=True)
    for a in (.8, .9, 1.0):
        p.line([(14 + math.sin(math.tau * a) * 5.6, 13.4 - math.cos(math.tau * a) * 5.6), (14 + math.sin(math.tau * a) * 8.8, 13.4 - math.cos(math.tau * a) * 8.8)], GOLD, 1.5)


@icon('puppetry')
def give_an_order(p):
    e = sticks(p, 16, 5, 20)
    hs = puppet(p, 16, 31, 19, arms=((-.4, -.66), (.4, -.66)))
    p.line([e[0], hs[0]], THREAD, 1.1)
    p.line([e[1], hs[1]], THREAD, 1.1)
    p.line([(16, 6), (16, 12)], THREAD, 1.1)


@icon('puppetry')
def through_its_eyes(p):
    p.poly([(3, 16), (9, 6), (23, 6), (29, 16), (23, 27), (9, 27)], PAPER)
    for s in (-1, 1):
        eye(p, 16 + s * 6, 14, 4.8, 'A59DBE', WHITE, INK, INK)
        p.line([(16 + s * 3.6, 20), (16 + s * 3.6, 27)], INK, 1.2)
    p.line([(12.4, 20), (19.6, 20)], INK, 1.2)


@icon('puppetry')
def worm_of_spirit(p):
    worm(p, [(23, 8), (17, 6), (10, 10), (13, 17), (21, 18), (24, 24), (17, 28), (8, 26)], 3.4)
    for s in (-1, 0, 1):
        p.line([(25, 7 + s), (29.4, 6 + s * 3.4)], '3A3A46', 1.1)


@icon('puppetry')
def change_places(p):
    person(p, 8, 24, 17, DARK, SKIN)
    puppet(p, 24, 24, 17)
    arrow(p, [(10, 5), (16, 2.6), (23, 5)], THREAD, 1.7, 4.4)
    arrow(p, [(22, 28), (16, 30.4), (9, 28)], THREAD, 1.7, 4.4)


@icon('puppetry')
def old_threads(p):
    skull(p, 16, 21, 8.6, PAPER)
    threads(p, ((9, 17), (13, 12.6), (19, 12.6), (23, 17)), 1.5, THREAD, 1.2)


@icon('puppetry')
def threads_of_a_concept(p):
    p.arc(16, 22, 8.6, -.1, .72, '7FB4E0', 2.6, 6)
    p.arc(16, 22, 4.6, .1, .95, PALE, 2.2, 3.2)
    bolt(p, 16, 26, 9, GOLD)
    threads(p, ((7, 19), (12, 15.6), (20, 15.6), (25, 19)), (16, 2), THREAD, 1.1)


@icon('puppetry')
def one_word(p):
    p.poly([(3, 16), (9, 10.6), (14, 12.6), (19, 10.6), (25, 16), (19, 23), (9, 23)], RED)
    p.poly([(7, 16), (21, 16), (17, 19.6), (11, 19.6)], INK)
    for r in (4, 7.4):
        p.arc(24, 16, r, .15, .35, THREAD, 1.6)


@icon('puppetry')
def pull_arm(p):
    hs = puppet(p, 15, 31, 25, arms=((-.38, -.4), (.05, -.8)))
    p.line([hs[1], (26, 2)], THREAD, 1.5)
    star(p, 17, 10, 4.6, GOLD, 6)


@icon('puppetry')
def pull_knot(p):
    puppet(p, 7.6, 31, 17)
    puppet(p, 24.4, 31, 17)
    p.line([(8, 14), (16, 6), (24, 14)], THREAD, 1.5)
    knot(p, 16, 7, 4, THREAD, dark='4A4460')


@icon('puppetry')
def pull_throw(p):
    p.arc(10, 28, 19, .02, .2, THREAD, 1.2)
    p.poly(about([(-.18, -.5), (.18, -.5), (.12, .1), (-.12, .1)], .19, 20, 14, 14), '6A6284')
    p.oval(25, 10.6, 2.8, fill=PAPER)
    p.line([(17, 16), (11, 15)], '6A6284', 2)
    p.line([(17, 17), (12, 21)], '6A6284', 2)
    p.line([(20, 13), (18, 8)], '6A6284', 1.8)
    arrow(p, [(5, 28), (7, 12), (14, 4)], GOLD, 1.8, 5)


@icon('puppetry')
def pull_cut(p):
    threads(p, ((6, 31), (11, 31), (16, 31), (21, 31), (26, 31)), 17, THREAD, 1.2)
    for s in (-1, 1):
        p.line([(16, 15), (16 + s * 13, 13 - s * 0)], STEEL, 2.8)
        p.line([(16, 15), (16 + s * 6, 5)], '5A5C68', 2.2)
        ring(p, 16 + s * 7.4, 4.4, 3, '5A5C68', 1.7)
    p.oval(16, 14.6, 1.3, fill=GOLD)


def _ordered(p, back=NIGHT):
    p.oval(16, 16, 14.6, fill=back, edge='A59DBE', width=1.4)


@icon('puppetry')
def order_fight(p):
    _ordered(p)
    blade(p, 9, 25, 23, 7, 3, STEEL, GOLD, WOOD)
    blade(p, 23, 25, 9, 7, 3, STEEL, GOLD, WOOD)


@icon('puppetry')
def order_guard(p):
    _ordered(p)
    p.poly([(16, 5), (25, 8.6), (24, 18), (16, 27), (8, 18), (7, 8.6)], STEEL)
    eye(p, 16, 14.6, 5.4, 'A59DBE', WHITE, INK, None)


@icon('puppetry')
def order_live(p):
    _ordered(p)
    p.oval(14, 15.6, 7, 5, fill=WHITE)
    p.oval(12, 14.4, 2, fill='5A4A3A')
    p.box(9, 18, 11, 24, '5A4A3A')
    p.box(17, 18, 19, 24, '5A4A3A')
    p.oval(21.4, 12, 3, fill='5A4A3A')
    p.line([(5, 25), (27, 25)], LEAF, 2)


@icon('puppetry')
def order_carry(p):
    _ordered(p)
    p.box(9, 8, 23, 18, WOOD)
    p.line([(9, 13), (23, 13)], '9A6A40', 1.6)
    p.line([(16, 8), (16, 18)], '9A6A40', 1.6)
    for s in (-1, 1):
        p.line([(16 + s * 6, 27), (16 + s * 7.6, 20), (16 + s * 5, 18.4)], PAPER, 2.2)


@icon('puppetry')
def order_speak(p):
    _ordered(p)
    speech(p, 7, 7, 25, 19, PAPER)
    for x in (12, 16, 20):
        p.oval(x, 13, 1.3, fill=INK)


@icon('puppetry')
def order_take(p):
    _ordered(p)
    hand(p, 16, 11.6, 6, PAPER, turn=math.pi)
    threads(p, ((11, 27), (14.4, 27.6), (18, 27.6), (21, 27)), 18, THREAD, 1.1)


@icon('puppetry')
def order_dress_up(p):
    _ordered(p)
    mask(p, 12, 15, 14, WAX, INK, RED, 1, -.02)
    mask(p, 20.6, 17.6, 14, FOG, INK, RED, -1, .03)


@icon('puppetry')
def order_work(p):
    _ordered(p)
    p.line([(10, 24), (19, 12)], WOOD, 2.4)
    p.poly([(14, 8), (18, 5.6), (24.6, 11), (22, 14.6)], STEEL)
    p.box(18, 19, 25, 25, WOOD)


@icon('puppetry')
def order_be_me(p):
    _ordered(p)
    person(p, 11, 25, 16, DARK, SKIN)
    person(p, 21, 25, 16, '6A6284', PAPER)
    p.box(7.6, 9.6, 14.4, 10.8, 'D8454C')
    p.box(17.6, 9.6, 24.4, 10.8, 'D8454C')


@icon('puppetry')
def old_bones(p):
    threads(p, ((8, 14), (16, 10), (24, 14)), 2, THREAD, 1.1)
    p.line([(6, 27), (26, 15)], PAPER, 3.2)
    p.line([(6, 15), (26, 27)], PAPER, 3.2)
    for x, y in ((5, 26), (6.6, 28.6), (27, 16), (25.4, 13.4), (5, 16), (6.6, 13.4), (27, 26), (25.4, 28.6)):
        p.oval(x, y, 2.2, fill=PAPER)


@icon('puppetry')
def old_wood(p):
    threads(p, ((8, 10), (16, 6), (24, 10)), 1.4, THREAD, 1.1)
    tree(p, 16, 31, 27, WOOD)
    p.line([(9, 18), (6, 24), (10, 27)], WOOD, 1.8)
    p.line([(23, 18), (26, 24), (22, 27)], WOOD, 1.8)


@icon('puppetry')
def old_leather(p):
    threads(p, ((9, 8), (23, 8)), 1.4, THREAD, 1.1)
    p.poly([(11, 8), (5, 11), (7, 17), (10, 15.6), (10, 29), (22, 29), (22, 15.6), (25, 17), (27, 11), (21, 8), (16, 11)], '9A6A3A')
    p.line([(16, 12), (16, 28)], '5A3A1A', 1.4)
    p.line([(10, 23), (22, 23)], '5A3A1A', 1.4)


@icon('puppetry')
def old_field(p):
    for i, x in enumerate((4, 9, 14, 19, 24, 28.6)):
        p.line([(x, 31), (x + (i % 2 - .5) * 2, 14 + (i % 3))], 'B08A2E', 1.7)
        p.oval(x + (i % 2 - .5) * 2, 13 + (i % 3), 2, 4, fill=GOLD)
        p.line([(x, 9 + (i % 3)), (x, 2)], THREAD, 1)
    p.line([(2, 22), (30, 20.4)], THREAD, 1.1)


@icon('puppetry')
def old_food(p):
    p.poly([(4, 24), (6, 17), (11, 14), (21, 14), (26, 17), (28, 24), (23, 28), (9, 28)], 'D89A4A')
    for x in (11, 16, 21):
        p.line([(x - 1, 22), (x + 1.6, 17.6)], '8A5A2A', 1.5)
    p.line([(16, 15), (16, 3)], THREAD, 1.3)
    p.arc(13.6, 15.4, 2.6, .2, .72, STEEL, 1.7)


# ================================================================== key 6: Miracles and Mysteries

@icon('mysteries')
def something_is_wrong(p):
    p.box(3, 9, 9, 30, WOOD)
    p.poly([(9, 9), (17, 12), (17, 32), (9, 30)], INK)
    p.poly([(17, 11), (22, 8), (22, 31), (17, 32)], '9A6A40')
    p.oval(12.6, 18, 1.1, fill=PALE)
    p.oval(15, 18.6, .9, fill=PALE)
    p.line([(26, 2), (26, 7)], STEEL, 1.4)
    p.box(23.4, 7, 28.6, 14, '4A4030')
    p.oval(26, 10.6, 1.8, fill=GOLD)


@icon('mysteries')
def let_them_out(p):
    p.poly([(0, 20), (0, 32), (9, 32), (14, 24), (8, 17)], DARK)
    p.poly([(8, 17), (14, 24), (16.4, 22), (10, 14.8)], WHITE)
    worm(p, [(29, 6), (24, 10), (20, 9), (14, 17)], 2.6)
    worm(p, [(30, 17), (25, 17), (21, 20), (15, 21)], 2.4)
    worm(p, [(27, 28), (23, 25), (19, 26), (14.4, 23)], 2.2)


@icon('mysteries')
def go_unseen(p):
    for a, b in (((9, 30), (11, 18)), ((23, 30), (21, 18)), ((11, 18), (21, 18))):
        for i in range(3):
            u, v = i / 3, (i + .55) / 3
            p.line([(a[0] + (b[0] - a[0]) * u, a[1] + (b[1] - a[1]) * u), (a[0] + (b[0] - a[0]) * v, a[1] + (b[1] - a[1]) * v)], '9A86B8', 1.6)
    for i in range(7):
        a = math.tau * i / 7
        p.arc(16, 10, 6, i / 7, (i + .55) / 7, '9A86B8', 1.6)
    closed_eye(p, 7, 14, 4.4, PALE, 1.5, 3)
    closed_eye(p, 25, 14, 4.4, PALE, 1.5, 3)


@icon('miracles')
def grant_a_wish(p):
    person(p, 16, 31, 17, '6A5A4A', SKIN, 'up')
    star(p, 16, 7.6, 7, GOLD, 4, .28)
    star(p, 16, 7.6, 4, WHITE, 4, .34, .125)


@icon('miracles')
def make_a_wish(p):
    star(p, 16, 14, 13, GOLD, 4, .24)
    star(p, 16, 14, 8, WHITE, 4, .3, .125)
    hand(p, 9.6, 27, 5.4, SKIN, turn=.45)
    hand(p, 22.4, 27, 5.4, SKIN, turn=-.45)


@icon('miracles')
def struck_by_a_miracle(p):
    p.oval(16, 27.4, 12.6, 3.8, fill='6A5A2A')
    whale(p, 16, 11.4, 24)
    for x in (6, 16, 26):
        p.line([(x, 20.6), (x, 25.6)], GOLD, 1.6)


def whale(p, x, y, w, fill='5A7A92'):
    p.poly(about([(-.5, .02), (-.42, -.16), (-.2, -.25), (.1, -.2), (.34, -.04), (.42, -.22), (.52, -.26), (.5, -.08), (.5, .06), (.3, .12), (.05, .22), (-.3, .22), (-.46, .14)], 0, x, y, w), fill)
    p.poly(about([(-.48, .1), (-.3, .1), (0, .12), (.1, .2), (-.1, .22), (-.32, .22)], 0, x, y, w), PALE)
    p.oval(x - w * .32, y - w * .02, w * .034, fill=INK)
    p.poly(about([(-.12, .12), (.08, .12), (.08, .32)], 0, x, y, w), mix(fill, INK, .3))


@icon('mysteries')
def the_curtain(p):
    p.box(3, 4, 29, 30, '0A080E')
    for s in (-1, 1):
        p.poly([(16 + s * 14, 4), (16 + s * .6, 4), (16 + s * 4, 16), (16 + s * 3, 30), (16 + s * 14, 30)], VELVET)
        for k in (6, 9.4, 12.4):
            p.line([(16 + s * k, 5), (16 + s * (k + .8), 29)], '5E4A84', 1.2)
    p.line([(1.6, 4), (30.4, 4)], GOLD, 2.4)
    p.oval(16, 17, 1.6, fill=PALE)


@icon('mysteries')
def your_kingdom(p):
    p.poly([(3, 30), (3, 14), (7, 14), (7, 9), (12, 9), (12, 5), (16, 1.4), (20, 5), (20, 9), (25, 9), (25, 14), (29, 14), (29, 30)], VELVET)
    for x, y in ((9.4, 13), (22.6, 13), (16, 9)):
        p.box(x - 1.2, y, x + 1.2, y + 4.4, GOLD)
    for x in (7.6, 16, 24.4):
        p.poly([(x - 2.8, 30), (x - 2.8, 22), (x, 19.4), (x + 2.8, 22), (x + 2.8, 30)], INK)
    fogs(p, 27, 32, FOG)


# what one can wish for
def _wish(p, c='3A3452'):
    star(p, 16, 16, 16, 'C9A227', 8, .72)
    p.oval(16, 16, 11.6, fill=c)


@icon('miracles')
def wish_there(p):
    _wish(p)
    for i, (x, y) in enumerate(((9, 21), (12.4, 18), (16, 16.4))):
        p.oval(x, y, 1.2, fill=PALE)
    p.poly([(16, 21), (16, 12), (20.6, 8.4), (25, 12), (25, 21)], PAPER)
    p.box(18.8, 15.6, 22.2, 21, WOOD)


@icon('miracles')
def wish_well(p):
    _wish(p)
    p.poly([(16, 25)] + [(16 + s * (4.4 + math.sin(t) * 4.4), 12.6 - math.cos(t) * 4.2 + max(0, t - 1.6) * 3.8) for s, ts in ((-1, np.linspace(2.4, -1.2, 9)), (1, np.linspace(-1.2, 2.4, 9))) for t in ts], RED)
    p.line([(16, 12), (16, 20)], WHITE, 2.2)
    p.line([(12, 16), (20, 16)], WHITE, 2.2)


@icon('miracles')
def wish_unsaid(p):
    _wish(p)
    speech(p, 7.4, 9.4, 24.6, 19, PAPER)
    for x in (12, 16, 20):
        p.oval(x, 14, 1.2, fill=INK)
    p.line([(7, 23), (25, 7)], RED, 2.4)


@icon('miracles')
def wish_unbroken(p):
    _wish(p)
    p.poly([(9, 23), (9, 14), (16, 8), (23, 14), (23, 23)], 'C8B48E')
    p.box(14, 17, 18, 23, WOOD)
    p.line([(16, 8), (14, 13), (18, 16), (16, 23)], GOLD, 1.5)


@icon('miracles')
def wish_not_alone(p):
    _wish(p)
    for x, h, c in ((10, 12, FOG), (22, 12, '7A9ABC'), (16, 14, GOLD)):
        person(p, x, 23.4, h, c, SKIN)


@icon('miracles')
def wish_smaller(p):
    _wish(p)
    p.poly([(7, 24), (7, 13), (10, 9), (16, 9), (19, 13), (19, 24)], '6A4A5A')
    p.oval(11, 13.4, 1.1, fill=RED)
    p.oval(15, 13.4, 1.1, fill=RED)
    p.poly([(21, 24), (21, 21), (22, 20), (24, 20), (25, 21), (25, 24)], '6A4A5A')
    arrow(p, [(20, 11), (23.6, 17.4)], GOLD, 1.5, 4)


@icon('miracles')
def wish_no_gods(p):
    _wish(p)
    p.poly([(9, 20), (8, 11), (12.4, 14.4), (16, 8.6), (19.6, 14.4), (24, 11), (23, 20)], GOLD)
    p.line([(8, 24.6), (24.6, 8)], RED, 2.6)


@icon('miracles')
def wish_more(p):
    _wish(p)
    person(p, 16, 25, 13, PALE, SKIN, 'up')
    arrow(p, [(9.4, 22), (9.4, 10)], GOLD, 1.8, 5)
    arrow(p, [(22.6, 22), (22.6, 10)], GOLD, 1.8, 5)


@icon('miracles')
def wish_city(p):
    _wish(p)
    for x0, x1, y in ((6.4, 12, 15), (12.6, 18.6, 9), (19.2, 25.4, 14)):
        p.box(x0, y, x1, 24, 'C8B48E')
        p.poly([(x0 - .4, y), ((x0 + x1) / 2, y - 3.4), (x1 + .4, y)], RED)
        p.box(x0 + 1.6, y + 2, x0 + 3.6, y + 4.6, INK)


@icon('miracles')
def wish_limit(p):
    """Only here, only for ten seconds: half as strong, and it never twists."""
    _wish(p)
    ring(p, 16, 16, 8, PAPER, 1.6)
    p.line([(16, 16), (16, 10.6)], PAPER, 1.7)
    p.line([(16, 16), (20, 18)], PAPER, 1.7)


# the wishes of others
def _asks(p):
    speech(p, 2.6, 2.6, 29.4, 23, '4A4460', 'F4EFE0', tail=None)


@icon('miracles')
def asks_bread(p):
    _asks(p)
    p.poly([(7, 17), (9, 11), (13, 8.6), (20, 8.6), (24, 11), (25, 17), (21, 19.6), (11, 19.6)], 'D89A4A')
    for x in (12, 16, 20):
        p.line([(x - 1, 15), (x + 1, 11.4)], '8A5A2A', 1.3)


@icon('miracles')
def asks_emerald(p):
    _asks(p)
    p.poly([(16, 5), (22, 10), (22, 16), (16, 21), (10, 16), (10, 10)], '3EBF6A')
    p.line([(16, 5), (16, 21)], 'B8F0CC', 1.2)


@icon('miracles')
def asks_bed(p):
    _asks(p)
    p.box(6, 12, 26, 18, RED)
    p.box(6, 10, 12, 14, WHITE)
    p.box(6, 18, 8, 20.6, WOOD)
    p.box(24, 18, 26, 20.6, WOOD)


@icon('miracles')
def asks_lamp(p):
    _asks(p)
    p.box(12, 9, 20, 19, '6A5A3A')
    p.box(13.6, 10.6, 18.4, 17.4, GOLD)
    p.arc(16, 8.6, 2.4, -.25, .25, '8A7A5A', 1.4)
    rays(p, 16, 14, 7.4, 9.4, 8, GOLD, 1.2)


@icon('miracles')
def asks_raid_stops(p):
    _asks(p)
    p.line([(10, 5), (10, 21)], WOOD, 1.8)
    p.box(11, 5.4, 22, 14, PALE)
    skull(p, 16.6, 9.4, 3, INK, PALE)
    p.line([(7, 20.6), (25, 5.4)], RED, 2.2)


@icon('miracles')
def asks_come_back(p):
    _asks(p)
    face_of(p, 16, 13, 6.6, '7A9A6A', INK, INK, -.6)
    p.arc(16, 13, 9.4, .55, .95, GOLD, 1.6)
    p.poly([(12, 1.8), (17, 4), (12.6, 7)], GOLD)


@icon('miracles')
def asks_food(p):
    _asks(p)
    for x, k in ((11, 0), (16, -1), (21, 0)):
        p.line([(x, 20), (x, 8 + k)], 'B08A2E', 1.4)
        for i in range(3):
            p.oval(x + (1.2 if i % 2 else -.8), 7 + k + i * 2.8, 1.5, 2, fill=GOLD)


@icon('miracles')
def asks_young(p):
    _asks(p)
    for x, y, r in ((12, 13, 5), (21, 16, 3)):
        p.oval(x, y, r * 1.1, r * .8, fill=WHITE)
        p.oval(x + r, y - r * .5, r * .5, fill='5A4A3A')
        p.line([(x - r * .5, y + r * .6), (x - r * .5, y + r * 1.2)], '5A4A3A', r * .3)
        p.line([(x + r * .5, y + r * .6), (x + r * .5, y + r * 1.2)], '5A4A3A', r * .3)


@icon('miracles')
def asks_wolf_gone(p):
    _asks(p)
    wolf(p, 15, 13, 6.6, FOG, RED)
    p.line([(7, 20.6), (25, 5.4)], RED, 2.2)


@icon('miracles')
def asks_sell_last(p):
    _asks(p)
    coin(p, 12, 13, 4.6)
    p.poly([(18, 18), (18, 11), (22, 7), (26, 11), (26, 18)], WOOD)
    p.box(20.6, 14, 23.4, 18, INK)


@icon('miracles')
def asks_last_wish(p):
    _asks(p)
    p.poly([(12, 20), (12, 11)] + [(16 - math.cos(a) * 4, 11 - math.sin(a) * 4) for a in np.linspace(0, math.pi, 9)] + [(20, 20)], STONE)
    star(p, 16, 12, 3, GOLD)


@icon('miracles')
def asks_written(p):
    _asks(p)
    page(p, 14, 13, 12, 14, PAPER, '6A5A8A', -.06)
    p.line([(25, 6), (18, 17)], WOOD, 1.8)


# the eight miracles
def _struck(p, back='2E3A54'):
    p.oval(16, 16, 15, fill=back, edge=WHITE, width=1.3)


@icon('miracles')
def miracle_train(p):
    _struck(p)
    p.box(5, 13, 19, 21.6, RED)
    p.box(18, 8, 26, 21.6, '7A1820')
    p.box(20, 10, 24, 14, GOLD)
    p.box(7, 7.6, 10.4, 13, INK)
    for x in (8.6, 15, 22):
        p.oval(x, 22.6, 3, fill=INK)
        p.oval(x, 22.6, 1.2, fill=STEEL)
    p.oval(11, 5, 2, fill=PALE)
    p.oval(15, 4, 1.6, fill=PALE)


@icon('miracles')
def miracle_anchor(p):
    _struck(p)
    ring(p, 16, 6.6, 2.4, STEEL, 1.7)
    p.line([(16, 9), (16, 26)], STEEL, 2.6)
    p.line([(11, 12.6), (21, 12.6)], STEEL, 2.2)
    p.arc(16, 17, 8.8, .28, .72, STEEL, 2.6)
    p.poly([(5, 15.6), (10, 18.4), (5.8, 21)], STEEL)
    p.poly([(27, 15.6), (22, 18.4), (26.2, 21)], STEEL)


@icon('miracles')
def miracle_wave(p):
    _struck(p)
    p.poly([(3, 23), (6, 14), (13, 7), (21, 7), (26, 11.4), (24, 15), (20.6, 12.4), (17, 14), (16.6, 19), (21, 23), (28, 23.4), (24, 28), (8, 28)], SEA)
    p.line([(7, 13.4), (13, 7.4), (21, 7), (26, 11.4), (24, 15), (20.6, 12.4)], WHITE, 1.7)


@icon('miracles')
def miracle_whale(p):
    _struck(p, '6E9AC0')
    whale(p, 15.6, 14.6, 25, '3A5A74')


@icon('miracles')
def miracle_bolt(p):
    _struck(p, '4E7AA0')
    bolt(p, 16, 16, 24, GOLD)


@icon('miracles')
def miracle_bell(p):
    _struck(p)
    bell(p, 16, 15.6, 20, 'D8A03A', '7A5210')


@icon('miracles')
def miracle_piano(p):
    _struck(p)
    p.poly([(5, 17), (5, 10), (11, 6), (18, 7.4), (21, 12), (27, 13), (27, 17)], '1A1822')
    p.poly([(5, 10), (11, 3), (23, 4.6), (21, 12), (18, 7.4), (11, 6)], '34303E')
    p.box(4.6, 16.6, 27.4, 20, WHITE)
    for x in range(7, 27, 3):
        p.box(x, 16.6, x + 1.2, 18.6, INK)
    for x in (7, 25):
        p.line([(x, 20), (x, 26)], '1A1822', 2.2)


@icon('miracles')
def miracle_weapon(p):
    _struck(p)
    p.line([(8, 24), (12, 20)], WOOD, 3)
    p.line([(9.6, 17.6), (14.4, 22.4)], GOLD, 2)
    for pts in (((13, 17), (16, 20), (18, 16), (16, 14)), ((18, 11), (21, 13), (22.6, 9.6), (20, 8)), ((23, 15), (26, 16.4), (25, 12.6)), ((14, 9), (16.4, 10), (16, 6))):
        p.poly(pts, STEEL)
    star(p, 17, 14, 4, GOLD, 6)


# the doors of your palace
def _gate(p, frame, inside, leaf=None, open_=0.0, knob='FFE6A0', shadow=True):
    if shadow:
        p.poly([(8, 28.6), (24, 28.6), (31, 31.6), (14, 31.6)], '0A080E')
    p.box(6.6, 2, 25.4, 29, frame)
    p.box(9, 4.4, 23, 29, inside)
    if leaf:
        x1 = 23 - 14 * (1 - open_)
        p.poly([(23, 4.4), (x1, 4.4 + 2.4 * open_), (x1, 29 + 1.4 * open_), (23, 29)], leaf)
        if knob:
            p.oval(x1 + 2.2, 17.4, 1.2, fill=knob)


@icon('mysteries')
def door_wet(p):
    _gate(p, '4A3A2A', SEA, '5A4A34')
    for x in (11.6, 15, 18.6):
        p.line([(x, 5), (x, 9 + (x * 3) % 5)], LEAF, 1.4)
    water(p, 7, 25, 27, 31.4, '4FB9C4', WHITE, 2, .8)


@icon('mysteries')
def door_low(p):
    wall(p, 4, 2, 28, 17, '5A5468', '3A3448')
    p.poly([(10, 28.6), (22, 28.6), (28, 31.6), (15, 31.6)], '0A080E')
    p.box(8, 15, 24, 29, '4A3220')
    p.box(10.4, 17.4, 21.6, 29, WOOD)
    p.oval(12.4, 23.6, 1.2, fill=GOLD)


@icon('mysteries')
def door_warm(p):
    _gate(p, '4A2A22', 'FFB040', '3A3A44')
    for y in (5, 28.4):
        p.line([(9.6, y), (22.4, y)], FIRE, 1.6)
    p.line([(9.6, 5), (9.6, 28.4)], FIRE, 1.6)
    p.line([(22.4, 5), (22.4, 28.4)], FIRE, 1.6)
    flame(p, 16, 25, 11)


@icon('mysteries')
def door_glass(p):
    _gate(p, STEEL, '7A98AC')
    person(p, 16, 28.6, 20, '4A5A6A', PALE)
    p.line([(11, 13), (19, 5)], WHITE, 1.6)
    p.line([(11, 18), (22, 7)], WHITE, 1)


@icon('mysteries')
def door_ajar(p):
    _gate(p, '4A3A2A', 'F4EFE0', '6A4A30', .3)


@icon('mysteries')
def door_silent(p):
    _gate(p, '5A3A22', INK, '8A5A34', knob=None)
    for r in range(4):
        for c in range(3):
            p.oval(11.6 + c * 4.4, 7.6 + r * 6, .9, fill=GOLD)
    p.line([(11, 28), (21, 5)], INK, 1.7)


@icon('mysteries')
def door_painted(p):
    wall(p, 3, 1.6, 29, 30, '7C7E88')
    p.box(9, 5, 23, 28, 'A06A38')
    p.line([(9, 28), (9, 5), (23, 5), (23, 28)], '4A2A12', 1.6)
    p.oval(20.4, 17, 1.2, fill=GOLD)
    for x, y in ((11.4, 30.6), (15, 31), (19.4, 30.4)):
        p.line([(x, 27), (x, y)], 'A06A38', 1.8)


@icon('mysteries')
def door_right(p):
    _gate(p, YELLOW, '2A2430', INK, 0, None, shadow=False)
    keyhole(p, 16, 17, 7, GOLD)


# ================================================================== key 7: History

@icon('history')
def borrow_from_yesterday(p):
    person(p, 20.6, 28, 25, mix(FOG, WHITE, .2), PALE)
    person(p, 12, 30.4, 25, DARK, SKIN)
    p.line([(17, 13.6), (13.6, 14.6)], PALE, 2)


@icon('history')
def borrow_from_tomorrow(p):
    person(p, 20, 30.4, 25, DARK, SKIN)
    person(p, 11, 28, 25, 'F4EFE0', WHITE)
    star(p, 5, 6, 4, GOLD)


@icon('history')
def call_it_up(p):
    p.oval(16, 16, 14, fill='4A4C56')
    for x, y in ((6, 10), (9, 24), (25, 8), (26.4, 22), (20, 27)):
        p.oval(x, y, 1, fill=PALE)
    person(p, 16, 27, 20, FOG, PALE)
    fogs(p, 23, 29, '6A6C78', x0=5, x1=27)
    p.oval(16, 14.6, 1.8, fill=WHITE)


@icon('history')
def hide_in_the_fog(p):
    p.oval(16, 9.6, 5, fill=NIGHT)
    p.poly([(8, 30), (10, 16), (22, 16), (24, 30)], NIGHT)
    p.oval(14, 9.4, .9, fill=PALE)
    p.oval(18, 9.4, .9, fill=PALE)
    fogs(p, 17, 31, FOG)
    fogs(p, 24, 31, PALE, .5)


@icon('history')
def fog_and_frost(p):
    for i, (x, y, r) in enumerate(((8, 22, 6), (16, 20, 7.4), (24, 22, 6), (12, 26, 5.4), (21, 26, 5.4))):
        p.oval(x, y, r, fill=mix(FOG, WHITE if i % 2 else INK, .12))
    snowflake(p, 16, 12, 10, 'CFE8F4')


@icon('history')
def old_wounds(p):
    p.poly([(7, 32), (8, 9), (13, 4), (19, 4), (24, 9), (25, 32)], SKIN)
    for i, (x, y, l) in enumerate(((11, 12, 9), (13, 19, 8), (10.6, 26, 10))):
        p.line([(x, y), (x + l, y + 3)], RED, 2.4)
        for k in (.25, .5, .75):
            p.line([(x + l * k, y + 3 * k - 2), (x + l * k - .4, y + 3 * k + 2)], FOG, 1.1)


@icon('history')
def a_scene_from_the_past(p):
    p.box(2, 5, 30, 27, '8A7A5A')
    p.box(4, 7, 28, 25, 'C8C4B4')
    for x in (8, 14, 20):
        p.box(x, 11, x + 2.6, 23, '8C8A80')
    p.poly([(6, 11), (15.4, 7.6), (25, 11)], '8C8A80')
    p.line([(5, 23.4), (27, 23.4)], '6A685E', 1.6)
    p.poly([(28, 27), (30, 27), (30, 18), (24, 27)], NIGHT)


@icon('history')
def call_thing(p):
    p.oval(16, 16, 14, fill='4A4C56')
    blade(p, 9, 25, 24, 7, 4, PALE, FOG, '8C8E98')


@icon('history')
def call_creature(p):
    p.oval(16, 16, 14, fill='4A4C56')
    wolf(p, 15, 16, 9.4, FOG, WHITE)


@icon('history')
def call_friend(p):
    p.oval(16, 16, 14, fill='4A4C56')
    person(p, 11, 25, 17, FOG, PALE)
    person(p, 20.6, 25, 17, GOLD, SKIN, 'one')


@icon('history')
def call_yourself(p):
    p.oval(16, 16, 14, fill='4A4C56')
    person(p, 16, 26, 20, FOG, PALE)
    p.box(11, 5.6, 21, 7, 'D8454C')
    p.box(13, 2, 19, 6, 'D8454C')


@icon('history')
def call_stronger(p):
    p.oval(16, 16, 14, fill='4A4C56')
    person(p, 16, 29, 27, FOG, PALE)
    p.poly([(11.4, 5.4), (10.4, .6), (13.6, 2.8), (16, 0), (18.4, 2.8), (21.6, .6), (20.6, 5.4)], GOLD)


def _fog_deep(p, depth):
    p.oval(16, 16, 14.6, fill=mix(FOG, INK, .3 + .28 * depth), edge=PALE, width=1.2)
    for i in range(5 - depth):
        k = 1 - i * .2
        p.oval(16, 25 - i * (4 + depth), 8 * k, 1.8 * k, fill=mix(PALE, INK, .16 * i + .2 * depth))


@icon('history')
def fog_last_week(p):
    _fog_deep(p, 0)
    p.box(11.4, 5, 20.6, 13, PAPER)
    p.box(11.4, 5, 20.6, 7.4, RED)


@icon('history')
def fog_oldest_house(p):
    _fog_deep(p, 1)
    p.poly([(9.6, 14), (9.6, 9), (16, 4), (22.4, 9), (22.4, 14)], 'A89A84')
    p.box(14.4, 10, 17.6, 14, INK)


@icon('history')
def fog_before_people(p):
    _fog_deep(p, 2)
    star(p, 16, 9, 4, PALE)
    for x, y in ((9, 13), (23, 12), (20, 5)):
        p.oval(x, y, .9, fill=PALE)


@icon('history')
def scene_consuls(p):
    p.box(2, 3, 30, 29, '2A2038')
    for x, b in ((6, 2), (14, -2), (23, 2.4)):
        p.line([(x, 27), (x + b, 19), (x - b, 12), (x, 5)], '8E68B8', 3.4)
        p.box(x - 2.8, 3.6, x + 2.8, 5.6, GOLD)
        p.box(x - 2.8, 26, x + 2.8, 28, GOLD)


@icon('history')
def scene_battlefield(p):
    p.box(2, 3, 30, 29, '8A7A74')
    p.poly([(2, 29), (2, 22), (12, 20), (22, 23), (30, 20), (30, 29)], '4A3A30')
    p.line([(9, 24), (12, 5)], WOOD, 1.8)
    p.poly([(12, 5), (22, 7), (19, 9.6), (21.6, 13), (11, 13)], RED)
    blade(p, 24, 12, 21, 25, 2.4, STEEL, INK, INK)


@icon('history')
def scene_sea(p):
    p.box(2, 3, 30, 29, '1E4A5A')
    water(p, 2, 30, 7, 29, SEA, 'A6D4E0', 2, 1.2)
    p.poly([(7, 18), (14, 14), (20, 17), (25, 13.6), (25, 21), (20, 19), (13, 22)], '16323E')
    p.oval(10.6, 17.4, .9, fill=GOLD)
    p.line([(4, 29), (5, 22), (3.6, 17)], LEAF, 1.6)
    p.line([(27, 29), (26, 24)], LEAF, 1.6)


@icon('history')
def scene_silver(p):
    p.box(2, 3, 30, 29, '16161E')
    p.poly([(9, 29), (10, 11), (12, 8), (13, 11), (16, 7), (18, 11), (21, 9), (22, 29)], '7A8290')
    for x, y in ((13, 15), (18, 18), (13.6, 22)):
        p.box(x, y, x + 1.8, y + 3.4, INK)
    bolt(p, 25.6, 10, 14, PALE)


@icon('history')
def scene_harbour(p):
    p.box(2, 3, 30, 29, '5A6478')
    for i in range(5):
        p.line([(6 + i * 5, 3), (8 + i * 4, 9 + (i * 3) % 4), (6 + i * 4.6, 15)], '2A2E3C', 2)
    water(p, 2, 30, 22, 29, '2A4A5A', PALE, 2, 1)
    p.box(2, 20, 15, 22.6, WOOD)
    p.box(4, 22, 6, 28, WOOD)
    p.box(11, 22, 13, 28, WOOD)
    p.line([(23, 24), (24, 10)], WOOD, 1.8)
    p.line([(19, 14), (28.6, 13)], WOOD, 1.4)


@icon('history')
def scene_own(p):
    p.oval(16, 16, 13.6, fill='4A4C56', edge=PALE, width=1.5)
    p.poly([(9, 23), (9, 14), (16, 8), (23, 14), (23, 23)], FOG)
    p.box(14, 17, 18, 23, INK)
    p.oval(20.4, 15.6, 1.2, fill=GOLD)
    p.arc(16, 16, 10.6, .76, .92, WHITE, 1.4)


@icon('history')
def scene_record(p):
    """Keep this place as a scene of your own."""
    page(p, 13, 16, 19, 25, PAPER, None, -.05, 0)
    p.poly([(8, 22), (8, 15), (13, 11), (18, 15), (18, 22)], '8C8A80')
    p.line([(30, 5), (19, 22)], WOOD, 2.6)
    p.poly([(20.4, 18.6), (17.6, 24.6), (22, 20)], INK)


@icon('history')
def leave_in_the_fog(p):
    """At Sequence 0: an enemy is left in there."""
    fogs(p, 6, 30, FOG)
    p.line([(16, 28), (16, 16)], SKIN, 4)
    hand(p, 16, 12, 5.6, SKIN)
    fogs(p, 22, 31, PALE, .5)


# ================================================================== the passives

def _always(p, c):
    p.poly([(16, 1), (29.6, 9), (29.6, 23), (16, 31), (2.4, 23), (2.4, 9)], '22202C', c, 1.5)


def passive(c, name):
    def keep(draw):
        def both(p):
            _always(p, AUTHORITY.get(c, c))
            draw(p)
        icon(c, name)(both)
        return draw
    return keep


@passive('destiny', 'feeling_for_danger')
def _(p):
    p.poly([(5, 8), (9, 6), (9, 26), (5, 24)], GOLD)
    p.poly([(19, 7), (27, 23), (11.4, 23)], YELLOW)
    p.line([(19, 12), (19, 17.6)], INK, 2)
    p.oval(19, 20.4, 1.2, fill=INK)


@passive('destiny', 'a_good_memory')
def _(p):
    face_of(p, 16, 17, 9, SKIN, None)
    p.oval(16, 12.6, 7, 5, fill='E8A8A0')
    for a, b in (((12, 12), (15, 14)), ((15, 10), (18, 12.6)), ((19, 10.4), (20.6, 14))):
        p.line([a, b], 'A0564A', 1.2)
    p.oval(13, 20, 1.1, fill=INK)
    p.oval(19, 20, 1.1, fill=INK)


@passive('F07020', 'a_spark')
def _(p):
    p.line([(8, 26), (13, 18)], SKIN, 4)
    p.line([(13, 18), (15.6, 12)], SKIN, 2.8)
    p.line([(13, 19), (19, 14.6)], SKIN, 2.8)
    star(p, 20, 9.6, 5, GOLD, 5)


@passive('fooling', 'acrobat')
def _(p):
    p.line([(5, 25), (27, 25)], PALE, 1.4)
    p.oval(16, 8, 2.6, fill=SKIN)
    p.line([(16, 11), (16, 18)], RED, 3.6)
    p.line([(7, 15), (16, 12.4), (25, 10.6)], GOLD, 1.8)
    p.line([(16, 18), (16, 24.6)], RED, 2.2)
    p.line([(16, 18), (22, 20.4)], RED, 2.2)


@passive('fooling', 'a_face_that_says_nothing')
def _(p):
    mask(p, 16, 16, 20, 'F1EADB', INK, INK, 0)


@passive('destiny', 'who_is_behind_the_door')
def _(p):
    p.box(8, 6, 17, 26, WOOD)
    p.oval(15, 16.6, 1.1, fill=GOLD)
    person(p, 22, 26, 15, GOLD, WHITE)


@passive('4FB9C4', 'the_air_pipe')
def _(p):
    water(p, 5, 27, 12, 25, SEA, WHITE, 2, 1)
    p.line([(21, 6), (21, 16), (17, 18)], PAPER, 1.8)
    p.oval(13, 18, 3.6, fill=SKIN)
    p.oval(9, 14.6, 1, fill=WHITE)


@passive('grafting', 'soft_bones')
def _(p):
    chain(p, [(6, 16), (26, 16)], STEEL, 2.2, 1.3)
    p.line([(10, 25), (13, 18), (19, 14), (22, 7)], PAPER, 3.6)
    p.oval(22, 6.6, 2, fill=PAPER)
    p.oval(10, 25.4, 2, fill=PAPER)


@passive('grafting', 'quick_hands')
def _(p):
    hand(p, 18, 16, 7.4, SKIN)
    for y in (10, 14, 18, 22):
        p.line([(5, y), (10, y)], GOLD, 1.3)


@passive('shapeshifting', 'you_know_everybody')
def _(p):
    mask(p, 20.6, 17, 14, WAX, INK, RED, .8, .04)
    eye(p, 11.4, 12, 6.6, GOLD, WHITE, INK, None)


@passive('puppetry', 'half_a_god')
def _(p):
    person(p, 16, 27, 17, FOG, SKIN)
    p.oval(16, 8.6, 6.4, 1.9, fill=None, edge=GOLD, width=1.4)
    p.poly([(16, 14), (24.6, 9), (25.6, 18), (19, 19)], 'A59DBE')


@passive('puppetry', 'fifty_heads')
def _(p):
    for i, (x, y) in enumerate(((10, 10), (16, 8), (22, 10), (8.6, 16), (14, 15), (19.6, 15.4), (24, 17), (11, 21.6), (17, 21.4), (22, 22.6))):
        p.oval(x, y, 2.7, fill=mix(FOG, WHITE if i % 2 else INK, .16))
        p.oval(x, y, 1, fill=INK)


@passive('history', 'prayers')
def _(p):
    p.poly([(12, 27), (12.6, 17), (15.6, 9), (16, 27)], SKIN)
    p.poly([(20, 27), (19.4, 17), (16.4, 9), (16, 27)], mix(SKIN, INK, .14))
    for i, y in enumerate((6, 9.4, 12.8)):
        p.line([(21, y), (26 - i, y)], GOLD, 1.3)
        p.line([(6 + i, y), (11, y)], GOLD, 1.3)


@passive('history', 'getting_up_from_the_dead')
def _(p):
    p.poly([(6.6, 25), (6.6, 14)] + [(11.4 - math.cos(a) * 4.8, 14 - math.sin(a) * 4.8) for a in np.linspace(0, math.pi, 9)] + [(16.2, 25)], STONE)
    worm(p, [(24, 8), (21, 12), (24, 17), (19, 22), (13, 22)], 2.4)
    p.line([(5, 26), (27, 26)], LEAF, 1.6)


@passive('miracles', 'everything_grows_back')
def _(p):
    p.poly([(16, 25)] + [(16 + s * (4.6 + math.sin(t) * 4.6), 13 - math.cos(t) * 4.4 + max(0, t - 1.6) * 3.8) for s, ts in ((-1, np.linspace(2.4, -1.2, 9)), (1, np.linspace(-1.2, 2.4, 9))) for t in ts], RED)
    p.arc(16, 15, 6, .1, .8, WHITE, 1.6)
    p.poly([(11.6, 6.6), (16, 9.4), (11.4, 12)], WHITE)


@passive('B3272D', 'a_weak_body')
def _(p):
    person(p, 16, 27, 19, FOG, SKIN)
    p.line([(16, 11), (14, 16), (18, 19), (16, 26)], RED, 1.5)
    rays(p, 25, 9, 1, 4, 6, GOLD, 1.3)


@passive('destiny', 'careful_what_you_say')
def _(p):
    speech(p, 6, 7, 26, 18, PAPER)
    cloud(p, 16, 11, 3, STEEL)
    for x in (12, 16, 20):
        p.line([(x, 14.4), (x - .6, 16.8)], '4F8FE0', 1.2)


@icon('puppetry')
def mythical_form(p):
    p.poly([(16, 1), (9, 6), (7, 14), (4, 26), (28, 26), (25, 14), (23, 6)], '8C8E98')
    p.poly([(16, 4), (11.4, 8), (11, 14), (16, 18), (21, 14), (20.6, 8)], INK)
    mask(p, 16, 11, 11, PALE, None)
    for pts in (((7, 24), (4, 28), (1.4, 27)), ((13, 25), (11, 30), (7, 30.6)), ((19, 25), (21, 30), (25, 30.6)), ((25, 24), (28, 28), (30.6, 27))):
        tentacle(p, pts, 2, .6)


@icon('shapeshifting')
def heaps(p):
    """The Mythical Form of Sequence 3: go from one heap to the next."""
    for x, y, k in ((8, 26, 1), (24, 26, 1), (16, 15, 1.1)):
        for i, (a, b) in enumerate(((-4, 0), (0, .6), (4, 0), (-2, -3), (2, -3), (0, -6))):
            p.oval(x + a * k, y + b * k, 2.5 * k, fill=mix(FOG, INK if i % 2 else WHITE, .18))
        p.oval(x, y - 2, 1.4, fill=GOLD)
    p.arc(16, 24, 9, .36, .64, PALE, 1.2)


# ------------------------------------------------------------------ the nine Permissions

for _name, _c in AUTHORITY.items():
    def _permission(p, name=_name, c=_c):
        p.poly([(16, 1.6), (29, 8), (29, 20), (16, 30.6), (3, 20), (3, 8)], '1D1926', c, 1.7)
        sign(p, name, c, 16, 15.6, 7.6)
    icon(_c, 'permission_' + _name)(_permission)


# ================================================================== for the screen

SCREEN = 'fool_pathway'

# its key is still shut, it is open, you hold the authority in part, you hold it in full, somebody stronger holds it down
POINT = {'dark': lambda c: '3A3644', 'pale': lambda c: mix(c, '8C8796', .7), 'half': lambda c: c, 'full': lambda c: mix(c, WHITE, .5), 'held': None}
for _name, _c in AUTHORITY.items():
    for _state, _colour in POINT.items():
        def _point(p, name=_name, c=_c, state=_state, colour=_colour):
            if state == 'full':
                p.oval(5, 5, 4.7, fill=mix(c, INK, .78))
            if state == 'held':
                sign(p, name, mix(c, INK, .45), 5, 5, 3.4)
                p.line([(1.4, 8.6), (8.6, 1.4)], 'C9CEDB', 1.2)
                return
            sign(p, name, colour(c), 5, 5, 3.7)
        icon(_c, f'point_{_name}_{_state}', 10, SCREEN)(_point)


@icon(YELLOW, 'emblem', 16, SCREEN)
def _(p):
    """The eye of the emblem, beside the hotbar: the nine points stand round it."""
    p.oval(8, 8, 7.4, fill=NIGHT)
    pts = [(8 + math.cos(t) * 5.6, 8 - math.sin(t) * 3.5) for t in np.linspace(0, math.tau, 21)]
    p.poly(pts, PALE, FOG, 1)


@icon(YELLOW, 'fool_pathway', 16, 'pathway_icons')
def _(p):
    emblem(p, 8, 8, 7.8, FOG, True, 1.0)


def _five(p, x, y, r, open_):
    if open_:
        pts = [(x + math.cos(t) * r, y - math.sin(t) * r * .62) for t in np.linspace(0, math.tau, 17)]
        p.poly(pts, 'F1EADB')
        p.oval(x, y, r * .46, fill=YELLOW)
        p.oval(x, y, r * .2, r * .4, fill=INK)
    else:
        p.arc(x, y - r * .5, r, .3, .7, '9A9CA8', r * .3, r * .8)
        for a in (.4, .5, .6):
            q = (x + math.sin(math.tau * a) * r, y - r * .5 - math.cos(math.tau * a) * r * .8)
            p.line([q, (q[0] + math.sin(math.tau * a) * r * .4, q[1] - math.cos(math.tau * a) * r * .4)], '9A9CA8', r * .22)


@icon(YELLOW, 'eye_open', 12, SCREEN)
def _(p):
    _five(p, 6, 6, 5, True)


@icon(FOG, 'eye_shut', 12, SCREEN)
def _(p):
    _five(p, 6, 6, 4.8, False)


@icon(YELLOW, 'think', 16, SCREEN)
def _(p):
    """Something is wrong. Stand still and think."""
    speech(p, 2, 1.6, 14, 10.4, PAPER, tail=None)
    p.text('?', 8.2, 6, INK, 8)


@icon(RED, 'believed', 16, SCREEN)
def _(p):
    """They fell for it."""
    mask(p, 8, 8, 13, 'F1EADB', INK, RED, 1)


@icon(PAPER, 'figurine_full', 12, SCREEN)
def _(p):
    paper_man(p, 6, 6, 11, PAPER)


@icon(FOG, 'figurine_empty', 12, SCREEN)
def _(p):
    paper_man(p, 6, 6, 11, '5A5C68')


@icon(GOLD, 'wish_full', 10, SCREEN)
def _(p):
    star(p, 5, 5, 4.8, GOLD, 4, .3)
    p.oval(5, 5, 1.1, fill=WHITE)


@icon(FOG, 'wish_empty', 10, SCREEN)
def _(p):
    star(p, 5, 5, 4.4, '5A5C68', 4, .3)


@icon(FOG, 'worm_free', 12, SCREEN)
def _(p):
    worm(p, [(9.4, 3.4), (6, 3), (3, 5.4), (6, 7.6), (8.6, 9.4), (4, 10)], 1.5)


@icon(FOG, 'worm_out', 12, SCREEN)
def _(p):
    worm(p, [(9.4, 3.4), (6, 3), (3, 5.4), (6, 7.6), (8.6, 9.4), (4, 10)], 1.5, '4A4C56', INK)


@icon(FOG, 'life_left', 12, SCREEN)
def _(p):
    """You can still get up from the dead: one of these for each time."""
    p.oval(6, 6, 5, fill='4A4C56')
    p.oval(6, 6, 2.2, fill=WHITE)
    p.arc(6, 6, 3.8, .05, .5, FOG, 1)


@icon(FOG, 'life_gone', 12, SCREEN)
def _(p):
    p.oval(6, 6, 5, fill='26262E')
    p.oval(6, 6, 1.2, fill='5A5C68')


def _bill(k):
    """What the smile still owes: the paper gets longer with every blow you laugh off, 0 to 10."""
    @icon(PAPER, f'bill_{k}', 16, SCREEN)
    def _(p):
        n = 3 + 1.15 * k
        p.poly([(3.6, .8), (12.4, .8), (12.4, .8 + n)] + [(12.4 - 1.76 * i - .88, .8 + n + (1.2 if i % 2 == 0 else 0)) for i in range(5)] + [(3.6, .8 + n)], PAPER if k < 8 else 'F0C8B8')
        for i in range(int(n / 2.2)):
            p.line([(5, 2.6 + i * 2.2), (8 + (i * 3) % 3, 2.6 + i * 2.2)], RED if k >= 8 else '8A7A5A', .9)
            p.line([(10.4, 2.6 + i * 2.2), (11.2, 2.6 + i * 2.2)], RED if k >= 8 else '8A7A5A', .9)


for _k in range(11):
    _bill(_k)


@icon(RED, 'laughing', 16, SCREEN)
def _(p):
    """The Smile is on: every blow becomes a laugh."""
    p.oval(8, 8, 7, fill='F1EADB')
    for s in (-1, 1):
        p.arc(8 + s * 2.8, 7, 1.7, -.25, .25, INK, 1.1)
    p.poly([(3.6, 8.6)] + [(8 - math.cos(a) * 4.4, 8.6 + math.sin(a) * 4.8) for a in np.linspace(0, math.pi, 9)], RED)


@icon(FOG, 'unseen', 16, SCREEN)
def _(p):
    closed_eye(p, 8, 7, 5.6, 'B8A4D8', 1.6, 5)


@icon(FOG, 'in_the_fog', 16, SCREEN)
def _(p):
    fogs(p, 6, 14.6, FOG, x0=1, x1=15)
    p.oval(8, 5, 1.6, fill=WHITE)


@icon(FOG, 'yesterday_left', 16, SCREEN)
def _(p):
    """Yesterday lends you its strength."""
    person(p, 10.4, 14.6, 13, FOG, PALE)
    person(p, 6, 15.4, 13, '3A3C48', SKIN)


@icon('A59DBE', 'puppet', 16, SCREEN)
def _(p):
    e = sticks(p, 8, 3, 11)
    hs = puppet(p, 8, 15.6, 10)
    p.line([e[0], hs[0]], THREAD, .8)
    p.line([e[1], hs[1]], THREAD, .8)


@icon('A59DBE', 'threads_held', 16, SCREEN)
def _(p):
    """Their threads are in your hand, or yours in theirs."""
    hand(p, 8, 4.6, 4, SKIN, turn=math.pi)
    threads(p, ((3, 15), (6.4, 15.4), (9.6, 15.4), (13, 15)), (8, 7), THREAD, .9)


@icon(YELLOW, 'danger_mark', 16, SCREEN)
def _(p):
    p.poly([(8, 1), (15, 14.4), (1, 14.4)], YELLOW)
    p.line([(8, 5.4), (8, 9.6)], INK, 1.5)
    p.oval(8, 12, .9, fill=INK)


# ------------------------------------------------------------------ pictures as large as the screen

def full(name, w, h, frames, paint, frametime=3):
    """A picture that covers the screen. paint(x, y, t) with x, y 0 .. 1 (y down) and t 0 .. 1 gives (r, g, b, a) as arrays, colours 0 .. 255, a 0 .. 1. Several frames: an endless strip."""
    y, x = np.mgrid[0:h, 0:w]
    strip = []
    for f in range(frames):
        r, g, b, a = paint((x + .5) / w, (y + .5) / h, f / frames)
        strip.append(np.dstack([np.broadcast_to(np.clip(c, 0, 255), (h, w)) for c in (r, g, b)] + [np.broadcast_to(np.clip(a, 0, 1), (h, w)) * 255]))
    path = GUI / SCREEN / f'{name}.png'
    path.parent.mkdir(parents=True, exist_ok=True)
    Image.fromarray(np.vstack(strip).astype('uint8'), 'RGBA').save(path)
    if frames > 1:
        (path.parent / (path.name + '.mcmeta')).write_text('{\n  "animation": {\n    "frametime": %d,\n    "interpolate": true,\n    "height": %d\n  }\n}\n' % (frametime, h))


def edge(side):
    """Feeling for danger: the edge of your screen turns yellow on the side it comes from. side: left, right, all."""
    def paint(x, y, t):
        d = {'left': x, 'right': 1 - x, 'all': np.minimum(np.minimum(x, 1 - x), np.minimum(y, 1 - y) * .8)}[side]
        a = np.clip(1 - d / .22, 0, 1) ** 2.2 * (.85 + .15 * math.sin(math.tau * t))
        return 214 + 40 * a, 170 + 50 * a, 40 + 60 * a, a * .82
    return paint


def _puffs(x, y, t, n=4):
    """Soft moving noise, 0 .. 1, that comes back to where it began."""
    v = 0
    for i in range(1, n + 1):
        v = v + (np.sin(math.tau * (i * 1.3 * x + t + .17 * i) + 2.1 * np.sin(math.tau * (i * .7 * y - t))) + np.sin(math.tau * (i * 1.1 * y - t + .3 * i) + 1.7 * np.sin(math.tau * (i * .9 * x + t)))) / i
    return np.clip(.5 + v / 7, 0, 1)


def fog(x, y, t):
    """You are in the gray fog of history: it stands at the edges, points of light in it far away."""
    n = _puffs(x, y, t)
    d = np.hypot((x - .5) * 1.15, y - .5)
    a = np.clip((d - .16 + .24 * (n - .5)) / .42, 0, 1) * .88
    c = 150 + 70 * n
    for i in range(16):
        px, py = (i * .7548777) % 1, (i * .5698403 + .11) % 1
        g = np.exp(-(((x - px) * 16) ** 2 + ((y - py) * 9) ** 2) * 18) * (.6 + .4 * math.sin(math.tau * (t + i * .3)))
        c = c + 110 * g
        a = np.maximum(a, g * .8)
    return c, c + 2, c + 9, a


def fog_thick(x, y, t):
    """In the fog of Fog and Frost, for whoever is not its master: nothing but gray, frost flowers at the edge."""
    n = _puffs(x, y, t)
    d = np.minimum(np.minimum(x, 1 - x), np.minimum(y, 1 - y))
    ice = np.clip(1 - d / (.1 + .05 * np.abs(np.sin(math.tau * (9 * x + 3 * y))) * np.abs(np.sin(math.tau * (8 * y - 4 * x)))), 0, 1)
    c = 168 + 46 * n + 60 * ice
    return c, c + 3 + 6 * ice, c + 10 + 12 * ice, .5 + .24 * n + .26 * ice


def eyelids(x, y, t):
    """All five eyes are shut: two heavy lids from above and below, a slit is left between them."""
    s = .2 * (1 - ((x - .5) / .56) ** 2)
    a = np.clip((np.abs(y - .5) - s) / .16, 0, 1)
    lash = np.clip(1 - np.abs(np.abs(y - .5) - s - .012) / .014, 0, 1) * np.clip(np.sin(math.tau * 26 * x) * 1.6, 0, 1)
    return 16 + 0 * x, 14 + 0 * x, 20 + 0 * x, np.maximum(a ** .8 * .93, lash * .8)


def wrong(x, y, t):
    """Something Is Wrong: the edges breathe, and are not straight."""
    d = np.minimum(np.minimum(x, 1 - x), np.minimum(y, 1 - y) * .8) + .035 * np.sin(math.tau * (3 * x - 2 * y + t)) + .02 * np.sin(math.tau * (7 * y + 2 * x - 2 * t))
    a = np.clip(1 - d / .19, 0, 1) ** 1.6
    return 40 + 0 * x, 30 + 0 * x, 58 + 0 * x, a * .78


def velvet(x, y, t):
    """The Curtain, from inside: black velvet to the left and the right, folds in it."""
    side = np.minimum(x, 1 - x)
    f = .5 + .5 * np.sin(math.tau * (side * 26 + .12 * np.sin(math.tau * (y * 2 + t)) + .2 * y))
    a = np.clip((.17 + .02 * np.sin(math.tau * (y * 1.5 + t)) - side) / .03, 0, 1)
    c = 8 + 34 * f ** 3
    return c, c * .88, c * 1.3, a * .96


def flash(x, y, t):
    """The white flash without a source, before a miracle."""
    d = np.hypot((x - .5) * 1.1, y - .5)
    return 255 + 0 * x, 253 + 0 * x, 246 + 0 * x, .74 + .26 * np.clip(d / .5, 0, 1)


def starlight(x, y, t):
    """Too near the star in your hands: light eats in from the edge."""
    n = _puffs(x, y, t)
    d = np.hypot((x - .5) * 1.1, y - .5)
    a = np.clip((d + .16 * (n - .5) - .3) / .3, 0, 1) ** 1.3
    return 255 + 0 * x, 176 + 70 * a, 70 + 130 * a, a * .92


def strings(x, y, t):
    """Your threads are in somebody's hand: thin black lines from the upper edge, your own edges dark."""
    d = np.hypot((x - .5) * 1.15, y - .5)
    a = np.clip((d - .36) / .36, 0, 1) * .7
    c = 14 + 0 * x
    for i in range(9):
        px = (i + .5) / 9
        q = px + (.5 - px) * .32 * y + .004 * math.sin(math.tau * (t + i * .2))
        line = np.clip(1 - np.abs(x - q) / .0035, 0, 1) * np.clip(1 - y / (.62 + .2 * math.sin(i * 2)), 0, 1)
        a = np.maximum(a, line * .95)
        c = np.maximum(c, 60 * line)
    return c, c, c * 1.15, a


def past(x, y, t):
    """A Scene from the Past: everything a little gray, the corners faded like an old photograph."""
    d = np.hypot((x - .5) * 1.1, y - .5)
    return 150 + 40 * d, 146 + 40 * d, 132 + 36 * d, .1 + .5 * np.clip((d - .3) / .36, 0, 1) ** 1.6


def blank(x, y, t):
    """Your face has been wiped: skin has grown over your eyes. One sees light and shadow through it."""
    n = _puffs(x, y, t)
    d = np.hypot((x - .5) * 1.1, y - .5)
    return 206 + 24 * n, 164 + 22 * n, 134 + 20 * n, .8 + .19 * np.clip(d / .4, 0, 1) - .08 * n


def screens():
    for side in ('left', 'right', 'all'):
        full(f'danger_{side}', 128, 72, 6, edge(side), 3)
    full('fog', 256, 144, 10, fog, 5)
    full('fog_thick', 192, 108, 8, fog_thick, 5)
    full('eyelids', 256, 144, 1, eyelids)
    full('wrong', 128, 72, 8, wrong, 4)
    full('velvet', 192, 108, 8, velvet, 4)
    full('flash', 32, 18, 1, flash)
    full('star', 128, 72, 8, starlight, 2)
    full('strings', 256, 144, 6, strings, 3)
    full('past', 64, 36, 1, past)
    full('blank', 128, 72, 8, blank, 5)


if __name__ == '__main__':
    a = argparse.ArgumentParser()
    a.add_argument('--sheet')
    a.add_argument('--columns', type=int, default=18)
    a.add_argument('--part', type=int, nargs=2, default=None, help='only the icons from .. to on the sheet')
    a = a.parse_args()
    if a.part:
        icons.drawn = dict(list(icons.drawn.items())[a.part[0]:a.part[1]])
    else:
        print(icons.write(), 'icons')
        screens()
    if a.sheet:
        icons.sheet(a.sheet, a.columns, title='Fool pathway')
