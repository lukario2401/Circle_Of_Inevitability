"""The icons of the Darkness pathway: every entry of its seven keys and of their lists (32x32), its Pathway icon (16x16), the moon, the five points and the
Tide over the hotbar, and the marks on the screen. A new ability: one function named after it, under the key it belongs to (the drawing kit is ../icon_kit.py).

    python3 tools/model_gen/darkness_pathway/icons.py                    all of them, into textures/gui
    python3 tools/model_gen/darkness_pathway/icons.py --sheet out.png    and a page to look at
"""
import argparse
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))

from icon_kit import (GUI, INK, WHITE, Icons, arch, arrow, bell, blade, bolt, book, chain, closed_eye, cloud, crescent, door, drop, eye, flame, gable, ghost, hand, mix,  # noqa: E402
                      moon, page, pencil, person, rays, ring, scythe, skull, snowflake, star, tooth, tree, water, wolf)

RED, DEEP, SILVER, PENCIL, BLACK = 'E61D37', '8E1526', 'C9CEDB', '8B8E98', '17141F'
GLOW, NIGHT, SOUL, SKIN, BONE, LAMP, ROSE = 'FF6B78', '2C2838', 'E4DCEB', 'D9B49A', 'D9CDB4', 'FFC45A', 'FF6B5E'
FUR, DUSK, SEA, LILAC, WINE = '3A3546', 'F0A050', '4A6A70', 'B7A9C9', '5C1020'
FAMILY = {'night': RED, 'poem': SILVER, 'dream': 'B05A78', 'spirit': SOUL, 'concealment': PENCIL, 'misfortune': '8E3A5C', 'horror': ROSE}
icons = Icons('darkness_pathway', FAMILY)
icon = icons.icon


def red_moon(p, x=16, y=16, r=13, fill='C2203A'):
    moon(p, x, y, r, fill, '9A1830')


def letters(p, lines, fill, width=1.7):
    """Lines of writing: (x0, x1, y), broken into words."""
    for k, (x0, x1, y) in enumerate(lines):
        x = x0
        i = k
        while x < x1 - 1:
            w = (3.4, 5.2, 2.4, 4.2)[i % 4]
            p.line([(x, y), (min(x1, x + w), y)], fill, width)
            x += w + 2.6
            i += 1


def crooked(p, x, y, r, fill, spin=.02, edge=None):
    """The black star of Misfortune: five points, none like the other."""
    pts = []
    for i in range(10):
        a = math.tau * (i / 10 + spin)
        k = r * ((1, .92, 1.08, .86, 1.0)[i // 2] if i % 2 == 0 else (.42, .36, .45, .38, .4)[i // 2])
        pts.append((x + math.sin(a) * k, y - math.cos(a) * k))
    p.poly(pts, fill, edge, 1.2)


def z(p, x, y, r, fill):
    p.line([(x - r, y - r), (x + r, y - r), (x - r, y + r), (x + r, y + r)], fill, r * .55)


def sleeper(p, x, y, w, fill=FUR, face=SKIN, cover=DEEP):
    """Somebody who lies there, their head to the left."""
    p.oval(x - w * .38, y - w * .06, w * .15, fill=face)
    p.poly([(x - w * .25, y - w * .16), (x + w * .5, y - w * .08), (x + w * .5, y + w * .12), (x - w * .5, y + w * .12), (x - w * .5, y + w * .06), (x - w * .25, y + w * .04)], cover)


def dream(p, x=16, y=16, rx=13.5, ry=10.5, fill='4B3A5C', edge='E9C9DA'):
    """The oval light over a sleeper, in which one sees what they dream."""
    p.oval(x, y, rx, ry, fill=fill, edge=edge, width=1.6)


def crossed(p, x0=5, y0=27, x1=27, y1=5, colour=RED):
    p.line([(x0, y0), (x1, y1)], INK, 4.4)
    p.line([(x0, y0), (x1, y1)], colour, 2.6)


# ================================================================== key 1: Night

@icon('night')
def black_crescent(p):
    for i, (x, y, w) in enumerate(((3, 11, 8), (2, 17, 10), (5, 23, 8))):
        p.line([(x, y), (x + w, y)], DEEP, 1.3)
    crescent(p, 17, 16, 13, '2A2433', turn=.75, bite=.5, edge=RED, width=1.8)


@icon('night')
def lights_out(p):
    p.box(9, 8, 23, 11, '4A4552')
    p.box(10.5, 11, 21.5, 24, '2A2632')
    p.box(8, 24, 24, 28, '4A4552')
    p.arc(16, 8, 4, -.25, .25, '6A6474', 1.6)
    p.line([(16, 22), (16, 18.6)], '0C0A10', 1.6)
    for q, (x, y) in enumerate(((16.4, 16), (14.6, 12.6), (17.6, 9), (15, 5), (18, 1.6))):
        p.oval(x, y, 1.6 + q * .5, fill=('B9B3C4', '9E98AA', '827C90', '69637A', '544E66')[q])
    crossed(p, 4, 28, 28, 8)


@icon('night')
def ask_the_night(p):
    p.oval(16, 16, 14, fill=BLACK)
    for i in range(11):
        a = math.tau * (i / 11 + .03)
        p.oval(16 + math.sin(a) * 11.6, 16 - math.cos(a) * 11.6, .7, fill='6A6278')
    eye(p, 16, 16, 12, RED, SILVER, INK, None)
    crescent(p, 16, 16, 4.2, INK, turn=.25)


@icon('night')
def black_hair(p):
    red_moon(p, 16, 13, 11)
    for i, x in enumerate((3, 7, 11, 15, 19, 23, 27, 30)):
        s = math.sin(i * 2.1) * 4
        p.line([(x, 32), (x + s * .4, 25), (16 + (x - 16) * .5 - s * .4, 18), (16 + (x - 16) * .35 + s * .5, 10 - (i % 3) * 2)], '0E0B14', 2.3)
    p.line([(9, 20), (16, 22), (23, 20)], '3E374C', 1.3)
    p.line([(10, 25), (16, 27), (22, 25)], '3E374C', 1.3)


@icon('night')
def wolfs_jaws(p):
    p.oval(16, 28.6, 14, 3.4, fill=DEEP)
    for s in (-1, 1):
        p.poly([(16 + s * 1, 29), (16 + s * 14, 28), (16 + s * 13, 14), (16 + s * 7, 3), (16 + s * 8.4, 15), (16 + s * 5, 24)], '2B2536')
        for y, h in ((8.5, 6), (13.4, 5.4), (18.4, 5), (23, 4)):
            x = 16 + s * (8.6 if y > 10 else 8.2)
            p.poly([(x, y - 2), (x, y + 2.4), (x - s * h, y + .8)], 'F1EADB')
    p.poly([(16, 29), (11, 27), (13, 20), (16, 17), (19, 20), (21, 27)], RED)


@icon('night')
def night_domain(p):
    p.poly([(16 + math.cos(a) * 13.4, 24 - math.sin(a) * 20) for a in np.linspace(0, math.pi, 24)], '1D1928', RED, 1.6)
    p.oval(16, 25, 14.6, 4, fill='0E0C15', edge=RED, width=1.4)
    crescent(p, 16, 13, 5, SILVER, turn=.25)
    person(p, 16, 27, 9, '5A5268', SKIN)


@icon('night')
def domain_calm(p):
    """Night Domain, calm water: for you and your friends."""
    p.oval(16, 16, 13.8, fill='1D1928', edge=SILVER, width=1.6)
    crescent(p, 16, 10.6, 5, 'F1EADB', turn=0)
    for y, w in ((19, 9), (22.6, 7), (26, 4)):
        p.line([(16 - w, y), (16 + w, y)], SILVER, 1.4)


@icon('night')
def domain_black(p):
    """Night Domain, black water: for your enemies."""
    p.oval(16, 16, 13.8, fill='1D1928', edge=RED, width=1.6)
    hand(p, 16, 13, 7, '6A6278')
    water(p, 4, 28, 20, 25.4, '08070C', RED, 2.2, 1.5)
    p.poly([(5, 24), (27, 24), (22, 28.4), (16, 29.6), (10, 28.4)], '08070C')


@icon('night')
def demonic_wolf(p):
    red_moon(p, 18, 13, 11.4)
    wolf(p, 15, 18, 12.6, '1B1823', '0A080E', open_=.7)


@icon('night')
def sword_of_darkness(p):
    p.poly([(1, 30), (3, 14), (12, 4), (30, 1), (18, 10), (12, 20)], '241F30')
    blade(p, 4, 28, 28, 4, 3.0, BONE, '8F8268', '4A3A30', RED)
    for t in (.42, .56, .7):
        x, y = 4 + 24 * t, 28 - 24 * t
        p.line([(x - 1.2, y - 1.6), (x + 1.4, y + 1.2)], RED, .9)


@icon('night')
def nightfall(p):
    p.box(2, 2, 30, 30, '1A1624')
    p.poly([(2, 24), (30, 24), (30, 30), (2, 30)], '0B0910')
    p.poly([(2, 24), (6, 20), (10, 24), (15, 17), (20, 24), (24, 21), (30, 24)], '0B0910')
    red_moon(p, 20, 11, 6.4, RED)
    for x, y in ((7, 7), (11, 13), (28, 20), (5, 15)):
        p.oval(x, y, .8, fill=SILVER)
    p.line([(2, 24.4), (30, 24.4)], DEEP, 1.2)


@icon('night')
def eternal_rest(p):
    crescent(p, 23, 8.6, 6.6, RED, turn=.75)
    p.poly([(2, 22), (30, 22), (28, 29), (4, 29)], '2B2536')
    sleeper(p, 16, 20.6, 24, cover='5A5268')
    z(p, 8, 9, 2.6, SILVER)
    z(p, 13, 5.4, 1.7, LILAC)


@icon('night')
def reap(p):
    p.arc(15, 18, 13, .62, 1.12, RED, 2.6)
    p.arc(15, 18, 10.4, .66, 1.08, DEEP, 1.4)
    scythe(p, 24, 31, 21, 6, 19, '2B2536', '6A6278', RED)


@icon('night')
def the_destination_of_all_things(p):
    for r, c in ((14.4, '3A0D18'), (11.8, '241624'), (9.4, '120E18'), (7, '000000')):
        p.oval(16, 16, r, fill=c)
    ring(p, 16, 16, 14, RED, 1.2)
    for i in range(7):
        a = math.tau * i / 7
        p.line([(16 + math.sin(a + .5) * 13, 16 - math.cos(a + .5) * 13), (16 + math.sin(a) * 8.6, 16 - math.cos(a) * 8.6)], GLOW, 1.1)
    p.oval(16, 16, 1.1, fill=SILVER)


# ================================================================== key 2: Midnight Poems

def mouth(p, x, y, w, fill=RED, dark='2A0A12'):
    p.poly([(x - w, y), (x - w * .3, y - w * .52), (x, y - w * .34), (x + w * .3, y - w * .52), (x + w, y), (x + w * .4, y + w * .56), (x - w * .4, y + w * .56)], fill)
    p.poly([(x - w * .66, y), (x, y - w * .14), (x + w * .66, y), (x, y + w * .26)], dark)


@icon('poem')
def crimson_cry(p):
    mouth(p, 8.4, 17, 7.4)
    for i, (y, n) in enumerate(((6.6, 14), (13.4, 13), (20.4, 13), (27, 14))):
        x0 = 17.4 if i in (1, 2) else 14
        p.poly([(x0, y - 1.7), (28, y - 1.4), (31.4, y), (28, y + 1.4), (x0, y + 1.7)], RED if i % 2 else GLOW)


@icon('poem')
def a_single_line(p):
    p.line([(2, 16), (30, 16)], SILVER, 2.2)
    letters(p, [(4, 28, 12.6)], WHITE, 1.8)
    p.poly([(12, 21), (20, 21), (20, 28), (12, 28)], DEEP)
    p.line([(14.4, 22.6), (14.4, 26.6)], WHITE, 1.6)
    p.line([(17.6, 22.6), (17.6, 26.6)], WHITE, 1.6)
    p.line([(13, 3), (16, 8), (19, 3)], RED, 1.6)


@icon('poem')
def tranquilize(p):
    p.box(3, 4, 29, 21, '3A2230')
    p.poly([(16 + math.cos(a) * 8, 21 - math.sin(a) * 8) for a in np.linspace(0, math.pi, 16)], DUSK)
    for i in range(5):
        a = math.pi * (i + .5) / 5
        p.line([(16 + math.cos(a) * 10, 21 - math.sin(a) * 10), (16 + math.cos(a) * 13, 21 - math.sin(a) * 13)], 'F7C98A', 1.4)
    p.line([(3, 21.4), (29, 21.4)], SILVER, 1.6)
    letters(p, [(5, 27, 25), (7, 25, 28.6)], SILVER, 1.5)


@icon('poem')
def lullaby(p):
    crescent(p, 13, 14, 11.4, SILVER, turn=.25)
    z(p, 22, 7.4, 3, WHITE)
    z(p, 27.4, 14, 2.1, LILAC)
    letters(p, [(7, 27, 27)], SILVER, 1.8)


@icon('poem')
def pacify(p):
    p.line([(16, 30), (15, 20), (17.4, 12), (23, 9)], '4E5A42', 2)
    p.poly([(21, 5), (28, 8), (28, 15), (23, 18), (20, 12)], '6A3A48')
    p.poly([(23, 8), (28, 10), (25, 17), (22, 14)], '8E4C5E')
    for x, y in ((25, 22), (20, 26), (27, 28.6)):
        p.oval(x, y, 1.9, 1.2, fill='8E4C5E')
    p.poly([(15.4, 22), (8, 19), (5, 23), (11, 25)], '4E5A42')
    letters(p, [(3, 13, 6), (3, 12, 10), (3, 11, 14)], SILVER, 1.5)


@icon('poem')
def the_threat_of_horror(p):
    page(p, 13, 16, 19, 26, '221D2B', '8A8398', -.06, 4)
    for i in range(6):
        a = math.tau * i / 6
        p.oval(21 + math.sin(a) * 4.8, 19 - math.cos(a) * 4.8, 3.2, fill=DEEP)
    p.oval(21, 19, 3.6, fill='F6E7C9')
    p.oval(21, 19, 1.7, fill=INK)
    p.line([(21, 25), (20, 31)], '4E5A42', 1.8)


@icon('poem')
def agitate(p):
    for s in (-1, 1):
        p.oval(16 + s * 8, 16, 6.6, fill='5A5268' if s < 0 else '463E54')
        p.line([(16 + s * 10.4, 12), (16 + s * 6, 14)], INK, 1.6)
        p.oval(16 + s * 7.4, 16, 1.1, fill=RED)
        p.line([(16 + s * 9.6, 20.4), (16 + s * 5.4, 19.4)], INK, 1.5)
    bolt(p, 16, 9, 13, RED)
    p.line([(4, 27), (28, 27)], SILVER, 1.4)
    letters(p, [(6, 26, 30)], SILVER, 1.4)


@icon('poem')
def elegy(p):
    p.poly(arch(9, 7, 25, 27), '6E6A78')
    p.line([(17, 11), (17, 19)], '3E3A48', 2)
    p.line([(13.6, 14), (20.4, 14)], '3E3A48', 2)
    p.poly([(3, 26), (31, 26), (30, 30), (4, 30)], '2A2230')
    for i, x in enumerate((4, 6.4, 8.8)):
        p.line([(x + 1, 27), (x, 20 - (i % 2) * 1.6)], SOUL, 1.7)
    p.line([(3.4, 27), (9.6, 27)], SOUL, 3)
    letters(p, [(3, 29, 3.4)], SILVER, 1.6)


@icon('poem')
def evensong(p):
    p.oval(16, 26, 13, 13, fill=DUSK)
    p.box(0, 26, 32, 32, '3A2230')
    p.poly([(16, 5), (25, 9), (24, 19), (16, 25), (8, 19), (7, 9)], 'F7D9A0', 'B4682E', 1.4)
    p.line([(16, 9), (16, 21)], 'B4682E', 1.6)
    p.line([(11, 13), (21, 13)], 'B4682E', 1.6)
    letters(p, [(4, 28, 29)], 'F7D9A0', 1.6)


# ================================================================== key 3: Dreams

@icon('dream')
def undertow(p):
    p.oval(16, 18, 14.4, 11, fill='0E0B14')
    for r, a0 in ((13, .1), (9.4, .45), (5.8, .8)):
        p.arc(16, 18, r, a0, a0 + .62, RED if r > 9 else GLOW, 1.9, r * .74)
    p.oval(16, 18, 2.4, 1.8, fill='000000')
    for s in (-1, 1):
        arrow(p, [(16 + s * 13, 3), (16 + s * 7, 9.4)], SILVER, 1.8, 4.4)


def limb(p, pts, fill, k=1.0):
    for (a, b), w in zip(zip(pts, pts[1:]), (3.6, 2.8, 2.0)):
        p.line([a, b], fill, w * k)
    (x0, y0), (x1, y1) = pts[-2:]
    p.oval(*pts[1], 2.1 * k, fill=mix(fill, WHITE, .14))


@icon('dream')
def nightmare_limbs(p):
    person(p, 16, 30, 20, '6A6278', SKIN)
    for s in (-1, 1):
        limb(p, [(16 + s * 2, 18), (16 + s * 9, 9), (16 + s * 14, 14), (16 + s * 15, 21)], '1D1726')
        limb(p, [(16 + s * 2, 17), (16 + s * 6, 5), (16 + s * 11, 2), (16 + s * 14.6, 5)], '1D1726')
        p.oval(16 + s * 14.8, 21.6, 1.2, fill=RED)
        p.oval(16 + s * 14.8, 5, 1.2, fill=RED)


@icon('dream')
def pull_into_a_dream(p):
    dream(p, 19, 11, 11.6, 8.8)
    sleeper(p, 16, 28, 21, cover='5A5268')
    crescent(p, 19, 11, 5, 'F1D9E4', turn=.25)
    p.oval(9.4, 21.4, 1.5, fill='E9C9DA')
    p.oval(7.4, 24, 1, fill='E9C9DA')


@icon('dream')
def shape_the_dream(p):
    dream(p, 16, 13, 14, 10.6)
    p.line([(8, 15), (13, 8.6), (18.4, 13.4), (24, 8)], '8A6A9A', 1.1)
    p.box(5.8, 12.8, 10.2, 17.2, 'E9C9DA')
    p.oval(13, 8.4, 2.5, fill=RED)
    p.poly([(18.4, 10.4), (21.4, 16), (15.4, 16)], SILVER)
    star(p, 24, 8.6, 3.6, LAMP)
    hand(p, 16, 27, 5.6, SKIN)


@icon('dream')
def walk_in_dreams(p):
    sleeper(p, 14, 28, 22, cover=NIGHT)
    ghost(p, 20, 12, 21, SOUL, INK, None, 3, .3)
    p.line([(9, 25), (12, 21), (17, 20)], GLOW, 1.2)


@icon('dream')
def nightmare_world(p):
    p.oval(16, 16, 14, fill='3A3040')
    p.poly([(4, 23), (4, 15), (8, 11), (12, 15), (12, 23)], '6A5C70')
    p.poly([(20, 9), (20, 17), (24, 21), (28, 17), (28, 9)], '6A5C70')
    p.box(7, 18, 9.4, 23, INK)
    p.box(22.6, 9, 25, 14, INK)
    p.line([(3, 23), (15, 23)], 'E9C9DA', 1.3)
    p.line([(17, 9), (29, 9)], 'E9C9DA', 1.3)
    eye(p, 16, 16, 5, RED, 'F4E6EC')


@icon('dream')
def it_was_only_a_dream(p):
    p.arc(16, 16, 12.4, .12, .92, SILVER, 2.6)
    p.poly([(16, .4), (16, 8), (22.4, 4.2)][::-1], SILVER)
    dream(p, 16, 17, 8.4, 6.4)
    closed_eye(p, 16, 16.6, 5.4, WHITE, 1.6, 3)


# ---- Shape the Dream

@icon('dream')
def the_chase(p):
    dream(p)
    person(p, 21, 23, 14, SOUL)
    for i in range(3):
        p.line([(4 + i * 2, 11 + i * 4.4), (12.6 - i, 12 + i * 3.6)], '120E18', 2.6)
    p.oval(9, 12, 4, fill='120E18')
    p.oval(8, 11.4, .9, fill=RED)
    p.oval(11, 11.4, .9, fill=RED)


@icon('dream')
def the_fall(p):
    dream(p)
    p.poly([(16, 21), (12, 13), (8, 15), (11, 11), (10, 6), (14, 10), (18, 10), (22, 5.6), (21, 11), (24, 15), (20, 13)], SOUL)
    p.oval(16, 21.4, 2.4, fill=SKIN)
    for x in (6.6, 25.4):
        p.line([(x, 11), (x, 18)], 'E9C9DA', 1.1)


@icon('dream')
def confession(p):
    dream(p)
    mouth(p, 10.4, 17, 5, RED)
    letters(p, [(18, 27, 12), (18, 28, 16), (18, 26, 20)], 'F4E6EC', 1.5)


@icon('dream')
def home(p):
    dream(p, fill='5C4250')
    p.poly([(7, 15), (16, 7), (25, 15)], '9A4A50')
    p.box(9.4, 14.6, 22.6, 23.4, 'C79A78')
    p.box(14, 17.6, 18, 23.4, '5A3428')
    p.box(10.8, 16.6, 13, 19, LAMP)
    p.box(19, 16.6, 21.2, 19, LAMP)


@icon('dream')
def an_old_friend(p):
    dream(p)
    person(p, 11, 24, 15, SOUL, SKIN, 'out')
    person(p, 21, 24, 15, '8E3A5C', SKIN, 'out')
    p.oval(16, 9, 1.8, fill=LAMP)


@icon('dream')
def sleepwalk(p):
    dream(p)
    p.oval(14, 9.6, 2.7, fill=SKIN)
    p.line([(12.6, 9.4), (13.8, 9.8)], INK, .9)
    p.poly([(11, 13), (17, 13), (18, 24), (10, 24)], SOUL)
    p.line([(15, 14.4), (24, 14)], SOUL, 2)
    p.line([(15, 16.6), (23.4, 16.4)], mix(SOUL, INK, .15), 2)


@icon('dream')
def never_woke_up(p):
    for r, c in ((14, '3B2E49'), (10, '57435F'), (6, '7A5C78')):
        dream(p, 16, 16, r, r * .78, c)
    closed_eye(p, 16, 15.6, 3.8, WHITE, 1.4, 3)


@icon('dream')
def their_own_death(p):
    dream(p)
    skull(p, 16, 15.4, 7.4)


@icon('dream')
def no_morning(p):
    dream(p)
    p.poly([(16 + math.cos(a) * 6.4, 19 - math.sin(a) * 6.4) for a in np.linspace(0, math.pi, 14)], 'D98A50')
    p.line([(5.4, 19.4), (26.6, 19.4)], 'E9C9DA', 1.4)
    crossed(p, 8, 25, 25, 7)


# ================================================================== key 4: Spirits

@icon('spirit')
def requiem(p):
    ghost(p, 16, 20, 21, SOUL, None or '6A6278', None)
    p.line([(12, 15.4), (14.2, 16)], INK, 1.2)
    p.line([(17.8, 16), (20, 15.4)], INK, 1.2)
    p.arc(16, 6, 6, 0, 1, 'F1E6C8', 1.5, 2)
    for x, y in ((4, 10), (28, 14), (4.6, 24)):
        p.oval(x, y + 3, 1.5, 1.2, fill=LILAC)
        p.line([(x + 1.2, y + 3), (x + 1.2, y - 2.4), (x + 3, y - 1.2)], LILAC, 1)


@icon('spirit')
def knell(p):
    for r in (12, 14.6):
        p.arc(16, 15, r, .12, .3, RED, 1.4)
        p.arc(16, 15, r, .7, .88, RED, 1.4)
    bell(p, 16, 16, 22, 'A9AEBD', '4A4C5A', .03)


@icon('spirit')
def seal_a_spirit(p):
    tooth(p, 13, 19, 23, 'F4EEDF', 'C9BC9E')
    ghost(p, 22, 9, 15, SOUL, INK, None, 2, -.5)
    arrow(p, [(28, 17), (24, 22), (18, 20)], RED, 1.6, 4)


@icon('spirit')
def tap_a_tooth(p):
    p.poly([(3, 6), (29, 6), (27, 11), (5, 11)], '8E2A3C')
    for i, x in enumerate((7, 13, 19, 25)):
        h = 14
        tooth(p, x, 17, h, 'F4EEDF' if i != 1 else GLOW)
    rays(p, 13, 18, 7.4, 10, 8, GLOW, 1.1)
    p.line([(13, 31), (13, 26)], SKIN, 3.6)


@icon('spirit')
def wild_hunt(p):
    for i, y in enumerate((6, 14, 22)):
        x = 21 - i * 3
        p.oval(x + 4, y, 3, 2.4, fill='2B2536')
        p.poly([(x + 5, y - 2), (x + 10, y - 1), (x + 10, y + 1.4), (x + 5, y + 2)], '2B2536')
        p.poly([(x + 4, y + 3), (x - 9, y + 5), (x - 14, y + 2.4), (x - 7, y - .8), (x + 3, y - 2)], '2B2536')
        p.oval(x - 1, y - 2.4, 2.1, fill=SOUL)
        p.poly([(x - 3, y - 1), (x + 1, y - 1), (x - 1, y + 3), (x - 9, y + 2)], SOUL)
        p.oval(x + 6, y - .4, .8, fill=RED)
    p.line([(2, 29), (30, 29)], RED, 1.4)


@icon('spirit')
def break_a_tooth(p):
    tooth(p, 16, 16, 24, 'F4EEDF', 'C9BC9E')
    p.line([(17, 3), (14, 11), (19, 16), (14, 22), (17, 30)], INK, 1.8)
    for a in (.1, .2, .34, .62, .8, .9):
        x, y = 16 + math.sin(a * math.tau) * 13, 16 - math.cos(a * math.tau) * 13
        p.poly([(x - 1.6, y), (x, y - 2), (x + 1.8, y + .6)], RED)


@icon('spirit')
def bloodline(p):
    drop(p, 16, 15, 27, RED)
    p.oval(12.4, 19, 2, 3.2, fill=GLOW)
    crescent(p, 17.6, 19, 5, 'FBE3E6', turn=.25)


@icon('spirit')
def commander_of_spirits(p):
    for x, y, h in ((7, 23, 15), (25, 23, 15), (16, 25, 16)):
        ghost(p, x, y, h, SOUL if x == 16 else LILAC, INK)
        p.oval(x - h * .125, y - h * .2, .9, fill=RED)
        p.oval(x + h * .125, y - h * .2, .9, fill=RED)
    p.poly([(8, 12), (8, 3), (12.4, 7), (16, 1.4), (19.6, 7), (24, 3), (24, 12)], '5A5664')
    p.oval(16, 8.6, 1.5, fill=RED)


@icon('spirit')
def call_the_spirit_out(p):
    person(p, 10, 30, 23, '3A3546', '6A6070')
    ghost(p, 22, 13, 21, SOUL, INK, RED, 3, .25)
    p.line([(10, 17), (14, 15), (18, 17)], RED, 1.5)


# ---- the spirits in your teeth

@icon('spirit')
def severed_hands(p):
    hand(p, 10, 17, 9, SOUL, turn=-.35)
    hand(p, 22, 17, 9, LILAC, turn=.35)
    for x in (6.6, 25.4):
        p.oval(x, 26.4, 3.4, 1.7, fill=DEEP)


@icon('spirit')
def mud_spirit(p):
    p.poly([(4, 29), (6, 18), (11, 9), (18, 7), (24, 12), (27, 21), (29, 29)], '4A3A30')
    p.poly([(8, 14), (10, 21), (7, 27)], '6A5444')
    p.poly([(23, 13), (22, 20), (25, 26)], '6A5444')
    for x in (12.6, 19.4):
        p.oval(x, 15.6, 2, 2.6, fill='120E0C')
        p.oval(x, 16, .8, fill=SOUL)
    p.oval(16, 22, 2.8, 1.8, fill='120E0C')
    p.oval(16, 29.4, 15, 2.2, fill='2C221C')


@icon('spirit')
def feather_spirit(p):
    p.poly([(5, 29), (9, 15), (18, 5), (28, 2), (26, 12), (18, 21), (9, 26)], 'EDE8F2')
    p.line([(5, 29.4), (13, 19), (26, 4)], '9A90AC', 1.4)
    for a, b in (((13, 19), (18.6, 20)), ((17, 14.6), (22.4, 15.4)), ((11.4, 21), (9.6, 15.4)), ((15.4, 16), (15, 9)), ((19.4, 11.6), (20.4, 5.4))):
        p.line([a, b], 'BDB3CE', 1)


@icon('spirit')
def shapeshifting_spirit(p):
    person(p, 12, 30, 25, '5A5268', SKIN)
    person(p, 21, 30, 25, SOUL, SOUL)
    for y in range(8, 30, 5):
        p.line([(17.6, y), (24.4, y - 1.6)], mix(SOUL, INK, .3), 1)


@icon('spirit')
def terror_banshee(p):
    for s in (-1, 1):
        p.poly([(16 + s * 3, 17), (16 + s * 15, 5), (16 + s * 14, 14), (16 + s * 15, 20), (16 + s * 10, 20), (16 + s * 10, 26), (16 + s * 4, 23)], '6A5C74')
    p.poly([(9, 7), (23, 7), (25, 24), (7, 24)], '2A2230')
    p.oval(16, 12.4, 5.4, 6.4, fill='F1E4E6')
    for s in (-1, 1):
        p.oval(16 + s * 2.2, 11.4, 1, 1.4, fill=INK)
    p.oval(16, 16, 1.7, 2.4, fill=DEEP)
    p.poly([(12, 20), (20, 20), (18, 30), (14, 30)], '5E6A4A')


@icon('spirit')
def shadow(p):
    person(p, 9, 21, 19, '8A8398', SKIN)
    p.poly([(7, 21), (12, 21), (22, 25), (29, 25), (30, 29), (22, 30), (14, 26)], '120E18')
    p.oval(27.4, 27, 3.2, 2.2, fill='120E18')
    p.oval(27, 26.6, .8, fill=RED)
    p.oval(28.9, 27.2, .8, fill=RED)


@icon('spirit')
def wraith(p):
    person(p, 16, 30, 27, '4A4456', '6A6070')
    ghost(p, 16, 18, 17, SOUL, RED, None, 2)


@icon('spirit')
def lamplighter(p):
    p.line([(8, 30), (22, 5)], '6A6474', 2.2)
    p.poly([(18, 6), (26, 6), (27.6, 16), (16.4, 16)], LAMP)
    p.box(17.4, 3.6, 26.6, 6.4, '4A4552')
    p.box(16, 15.6, 28, 18, '4A4552')
    p.oval(22, 11, 2, 2.8, fill='FFF3CF')
    ghost(p, 9, 17, 15, SOUL, INK)


@icon('spirit')
def evil_spirit(p):
    ghost(p, 16, 17, 27, '3A1420', GLOW, None, 4)
    for s in (-1, 1):
        p.poly([(16 + s * 4, 6), (16 + s * 10, .8), (16 + s * 8, 9)], '3A1420')
        p.line([(16 + s * 7, 18), (16 + s * 13, 14), (16 + s * 14, 9)], '3A1420', 2.4)
    p.poly([(11, 17), (21, 17), (19, 21), (13, 21)], RED)
    for x in (13, 16, 19):
        p.poly([(x - 1, 17), (x + 1, 17), (x, 19.6)], WHITE)


@icon('spirit')
def intangible_spirit(p):
    p.poly([(9, 2), (23, 2), (27, 9), (27, 23), (23, 30), (9, 30), (5, 23), (5, 9)], '8A8398')
    p.poly([(10, 5), (22, 5), (24.4, 10), (24.4, 22), (22, 27), (10, 27), (7.6, 22), (7.6, 10)], 'CFD4E2')
    ghost(p, 16, 17, 19, 'FFFFFF', '6A6278')
    p.line([(10, 21), (17, 7)], 'FFFFFF', 1.4)
    p.line([(20, 25), (23, 18)], 'FFFFFF', 1.4)


@icon('spirit')
def shade(p):
    """The two shades of your own that always ride: for an empty tooth."""
    ghost(p, 16, 17, 25, '4A4456', '9A92AC', None, 4)
    ring(p, 16, 17, 14, '6A6278', 1.1)


# ---- whose blood

def blood(p, k=1.0):
    drop(p, 16, 15, 28 * k, 'B0182E')


@icon('spirit')
def blood_evernight(p):
    blood(p)
    crescent(p, 17, 18.6, 5.8, 'F6E3E6', turn=.25)


@icon('spirit')
def blood_death(p):
    blood(p)
    skull(p, 16, 18.6, 5.6)


@icon('spirit')
def blood_eternal_blazing_sun(p):
    blood(p)
    p.oval(16, 19, 3.4, fill='FFE08A')
    rays(p, 16, 19, 4.6, 7, 8, 'FFE08A', 1.3)


@icon('spirit')
def blood_lord_of_storms(p):
    blood(p)
    bolt(p, 16, 18.6, 14, 'EAF2FF')


@icon('spirit')
def blood_god_of_knowledge(p):
    blood(p)
    book(p, 16, 18.6, 13, 'F6E3E6', 'FFF6E6', '6A3040')


@icon('spirit')
def blood_god_of_steam(p):
    blood(p)
    for i in range(8):
        a = math.tau * i / 8
        p.line([(16 + math.sin(a) * 3, 19 - math.cos(a) * 3), (16 + math.sin(a) * 6.4, 19 - math.cos(a) * 6.4)], 'E8C27A', 2.4)
    p.oval(16, 19, 4.4, fill='E8C27A')
    p.oval(16, 19, 1.8, fill='6A1A28')


@icon('spirit')
def blood_earth_mother(p):
    blood(p)
    p.line([(16, 25), (16, 14)], 'BFE08A', 1.6)
    for s in (-1, 1):
        for y in (15, 19, 23):
            p.oval(16 + s * 3, y - 1.4, 2.4, 1.3, fill='BFE08A')
    p.oval(16, 12.6, 1.5, 2.2, fill='BFE08A')


@icon('spirit')
def blood_god_of_combat(p):
    blood(p)
    hand(p, 16, 19, 6, 'F7C98A', fist=True)


# ================================================================== key 5: Concealment

@icon('concealment')
def dark_mist(p):
    person(p, 16, 29, 26, '8A8398', '8A8398')
    cloud(p, 8, 15, 6.6, '4A445C', '2A2636')
    cloud(p, 24, 18, 7, '3E384E', '2A2636')
    cloud(p, 14, 26, 8.4, '564F6A', '2A2636')
    p.oval(14.4, 7.8, 1, fill=SILVER)
    p.oval(17.8, 7.8, 1, fill=SILVER)


@icon('concealment')
def cut_the_ties(p):
    person(p, 16, 30, 18, '5A5668', SKIN)
    for i, (x, y) in enumerate(((3, 4), (11, 2), (21, 2), (29, 4))):
        mx, my = 16 + (x - 16) * .5, 9
        p.line([(x, y), (mx + (x - 16) * .1, my - 1)], SILVER, 1.2)
        p.line([(mx - (x - 16) * .12, my + 2.6), (16 + (x - 16) * .15, 14)], SILVER, 1.2)
    p.line([(3, 11.4), (29, 7)], RED, 2)


@icon('concealment')
def cross_out(p):
    person(p, 15, 29, 24, '9A9CA8', 'C2C4CE')
    p.line([(2, 21), (30, 10)], INK, 3.6)
    p.line([(3, 23), (29, 13.4)], '3A3842', 1.4)
    pencil(p, 31, 1, 22, 13, 4)


def sketch(p, x, y, h, gone=0.0, fill='B9BCC6'):
    """A person drawn with a pencil: only their outline."""
    person(p, x, y, h, fill, fill)
    person(p, x, y - h * .05, h * .84, 'F0EFEA', 'F0EFEA')


def rubber(p, x, y, k=1.0, turn=0.0):
    c, s = math.cos(turn), math.sin(turn)
    at = lambda a, b: (x + (a * c - b * s) * k, y + (a * s + b * c) * k)
    p.poly([at(-7, -4), at(7, -4), at(7, 4), at(-7, 4)], 'E79AA4')
    p.poly([at(-7, -4), at(-1.6, -4), at(-1.6, 4), at(-7, 4)], '4A4C5A')
    p.line([at(-1.6, -4), at(-1.6, 4)], SILVER, 1.2 * k)


@icon('concealment')
def erase(p):
    p.box(3, 3, 29, 29, 'EDEBE6')
    person(p, 13, 28, 23, '6E707C', '6E707C')
    p.poly([(9, 19), (30, 8), (30, 30), (12, 30)], 'EDEBE6')
    for x, y in ((14, 26), (18, 28), (22, 25.6), (11, 23)):
        p.oval(x, y, .9, fill='B08088')
    rubber(p, 21, 17, 1.05, -.5)


def part(name, draw):
    @icon('concealment', name)
    def _(p):
        p.box(2.6, 2.6, 29.4, 29.4, 'EDEBE6')
        draw(p)


def _body(p, skip):
    x, y, h, c = 16, 28, 24, '6E707C'
    r = h * .16
    if skip != 'head':
        p.oval(x, y - h + r, r, fill=c)
    if skip != 'body':
        p.box(x - 4, y - h + r * 2.2, x + 4, y - h * .36, c)
    for s in (-1, 1):
        if skip != 'arms':
            p.line([(x + s * 5.6, y - h + r * 2.7), (x + s * 6.6, y - h * .38)], c, 2.6)
        if skip != 'legs':
            p.line([(x + s * 2, y - h * .33), (x + s * 2.3, y - 1)], c, 3)


def _crumbs(p, x, y, n=5, w=6):
    for i in range(n):
        p.oval(x + math.sin(i * 2.4) * w, y + math.cos(i * 1.7) * w * .5, 1, fill='C9727F')


part('erase_the_head', lambda p: (_body(p, 'head'), rubber(p, 18, 8, .8, -.4), _crumbs(p, 11, 9, 4, 3)))
part('erase_the_arms', lambda p: (_body(p, 'arms'), rubber(p, 24, 16, .74, -1.2), _crumbs(p, 8.6, 17, 5, 3)))
part('erase_the_legs', lambda p: (_body(p, 'legs'), rubber(p, 19, 25, .8, -.3), _crumbs(p, 11, 25, 4, 3)))
part('erase_the_body', lambda p: (_body(p, 'body'), rubber(p, 17, 15, .8, -.4), _crumbs(p, 12, 18, 4, 3)))
part('erase_a_shot', lambda p: (p.line([(27, 5), (17, 15)], '6E707C', 2), p.poly([(28, 3), (28, 9), (22, 4)], '6E707C'), rubber(p, 13, 20, .95, -.75), _crumbs(p, 8, 25, 6, 4)))
part('erase_the_ground', lambda p: (p.box(3, 17, 29, 29, '7A7468'), p.box(9, 15, 23, 29, '1A1722'), p.line([(3, 17), (9, 17)], '9AA07A', 2), p.line([(23, 17), (29, 17)], '9AA07A', 2),
                                    rubber(p, 16, 9, .9, -.2), _crumbs(p, 16, 21, 5, 5)))
part('hide_a_block', lambda p: (p.box(7, 12, 25, 27, 'C9CBD2'), p.box(9, 14, 23, 25, 'EDEBE6'), p.line([(7, 18), (25, 18)], 'C9CBD2', 1.6), p.box(14.6, 16, 17.4, 20, 'C9CBD2'), closed_eye(p, 16, 7.6, 5, '3A3842', 1.6, 4)))


@icon('concealment')
def erase_a_part(p):
    p.box(3, 3, 29, 29, 'EDEBE6')
    _body(p, 'arms')
    p.oval(16, 9, 5.6, fill=None, edge=RED, width=1.4)
    rubber(p, 24, 22, .9, -1.0)
    _crumbs(p, 8, 18, 5, 3)


@icon('concealment')
def unwritten(p):
    page(p, 14, 17, 22, 26, 'EDEBE6', '8B8E98', 0, 5)
    p.box(5, 13, 23, 20, 'EDEBE6')
    p.line([(5, 16.4), (13, 16.4)], '8B8E98', 1.6)
    p.line([(14.6, 16.4), (17, 16.4)], 'C9CBD2', 1.4)
    p.poly([(31, 27), (30, 18), (24, 14), (20, 15), (22, 18), (24, 22), (25, 28)], SKIN)
    p.line([(25, 17), (18, 15.6)], SKIN, 2.8)


@icon('concealment')
def reveal(p):
    p.oval(16, 16, 13.6, fill='221E2C')
    eye(p, 16, 16, 11.4, RED, 'F4F2F6', INK, SILVER)
    for a in (-.12, -.04, .04, .12):
        p.line([(16 + math.sin(a * math.tau) * 11.6, 17 - math.cos(a * math.tau) * 11.6), (16 + math.sin(a * math.tau) * 15.4, 17 - math.cos(a * math.tau) * 15.4)], SILVER, 1.6)


@icon('concealment')
def concealed_world(p):
    red_moon(p, 16, 11, 9.6, RED)
    for x0, x1, y in ((3, 10, 17), (12, 20, 11), (22, 29, 16)):
        p.box(x0, y, x1, 27, '2A2534')
        p.poly([(x0 - .8, y), ((x0 + x1) / 2, y - 6), (x1 + .8, y)], '3A3446')
    p.poly(arch(14, 19, 18, 27), LAMP)
    p.oval(16, 28, 13.6, 2.6, fill='14101C')
    p.oval(24, 28, 3, 1.3, fill=RED)


SIGNS = {'crescent': lambda p, x, y, r, c: crescent(p, x, y, r, c, turn=.25), 'eye': lambda p, x, y, r, c: closed_eye(p, x, y, r, c, r * .34, 3),
         'tri': lambda p, x, y, r, c: p.line([(x, y - r), (x + r, y + r * .7), (x - r, y + r * .7), (x, y - r)], c, r * .32),
         'cross': lambda p, x, y, r, c: (p.line([(x, y - r), (x, y + r)], c, r * .34), p.line([(x - r * .7, y - r * .3), (x + r * .7, y - r * .3)], c, r * .34)),
         'ring': lambda p, x, y, r, c: (ring(p, x, y, r * .8, c, r * .3), p.oval(x, y, r * .25, fill=c))}


@icon('concealment')
def symbols_of_concealment_and_terror(p):
    p.oval(16, 16, 14.4, fill='14101C')
    for i, (x, y, r, k) in enumerate(((16, 16, 5.4, 'crescent'), (7.6, 10, 3.2, 'tri'), (24, 9, 3.2, 'eye'), (24.6, 21, 3.2, 'cross'), (8.4, 22, 3.2, 'ring'), (16, 5, 2.2, 'cross'), (16, 27, 2.2, 'tri'))):
        SIGNS[k](p, x, y, r, RED if i % 2 == 0 else GLOW)


@icon('concealment')
def tenebrous_heaven(p):
    p.poly([(2, 30), (2, 22), (6, 22), (6, 15), (10, 15), (10, 9), (13, 9), (16, 2), (19, 9), (22, 9), (22, 15), (26, 15), (26, 22), (30, 22), (30, 30)], '2A2534')
    p.poly(arch(12, 14, 20, 30), '0A080E')
    crescent(p, 16, 21, 3.8, RED, turn=.25)
    for x in (4, 8, 24, 28):
        p.line([(x, 25), (x, 28)], RED, 1.4)
    p.arc(16, 22, 17, -.16, .16, SILVER, 1.2)


# ================================================================== key 6: Misfortune

@icon('misfortune')
def curse_of_misfortune(p):
    crooked(p, 16, 11, 11, '120E18', edge='D05A7C')
    p.oval(16, 26.6, 5, fill='6A6278')
    p.poly([(8, 32), (10, 29.6), (22, 29.6), (24, 32)], '6A6278')
    p.line([(16, 17), (16, 20)], 'D05A7C', 1.2)


@icon('misfortune')
def let_it_happen(p):
    hand(p, 16, 20, 10, SKIN, fist=True)
    crooked(p, 16, 6.6, 6, '120E18', .06, 'D05A7C')
    for s in (-1, 1):
        p.line([(16 + s * 9, 5), (16 + s * 12, 10)], 'D05A7C', 1.4)
        p.line([(16 + s * 13, 4), (16 + s * 15, 8)], 'D05A7C', 1.4)


@icon('misfortune')
def ill_fated_ground(p):
    p.oval(16, 21, 14.6, 8.6, fill='2A1826', edge='D05A7C', width=1.4)
    for x, y, r in ((9, 20, 4), (22, 18.6, 4.4), (16, 25, 3.8)):
        crooked(p, x, y, r, '8E3A5C', x * .03)
    p.line([(20, 2), (13, 12)], SILVER, 1.8)
    p.line([(13, 12), (17, 15)], SILVER, 1.8)
    p.poly([(21, .6), (22.6, 4.8), (18, 2.4)], SILVER)


def horse_head(p, x, y, r, fill, eye_=RED, mane=None):
    at = lambda a, b: (x + a * r, y + b * r)
    if mane:
        for i in range(6):
            t = i / 5
            p.poly([at(.12 - .75 * t, -.9 + 1.2 * t), at(-.62 - .6 * t, -1.0 + 1.0 * t), at(-.1 - .8 * t, -.55 + 1.25 * t)], mane)
    p.poly([at(-.1, -.8), at(.06, -1.15), at(.2, -.78), at(.62, -.3), at(1.0, .28), at(.92, .56), at(.62, .6), at(.34, .28), at(.12, .3), at(.1, .7), at(.26, 1.1), at(-.95, 1.1), at(-.72, .2), at(-.4, -.5)], fill)
    p.oval(*at(.28, -.34), r * .1, fill=eye_)
    p.oval(*at(.86, .36), r * .05, fill=INK)


@icon('misfortune')
def black_charge(p):
    for y in (9, 15, 21):
        p.line([(1, y), (9, y)], 'D05A7C', 1.4)
    horse_head(p, 17, 16, 13.6, '1D1926', RED, '7A1A30')
    p.line([(20, 12.6), (27, 20)], '6A6278', 1)


@icon('misfortune')
def your_misfortune_is_me(p):
    p.poly([(4, 31), (6, 16), (11, 6), (16, 2), (21, 6), (26, 16), (28, 31)], '1D1926')
    p.oval(16, 12.4, 5.4, 6.4, fill='07060A')
    p.oval(13.8, 12, 1.1, fill=RED)
    p.oval(18.2, 12, 1.1, fill=RED)
    crooked(p, 16, 24, 5.4, '8E3A5C')


@icon('misfortune')
def a_nations_misfortune(p):
    cloud(p, 16, 8, 10, '6A6874', '4A4854')
    p.poly([(4, 29), (4, 20), (9, 15.6), (14, 20), (14, 29)], '5A5060')
    p.poly([(16, 29), (16, 22), (21, 18), (26, 22), (26, 25), (23, 25), (24, 29)], '4A4050')
    p.line([(9, 18), (7, 23), (10, 25), (8, 29)], INK, 1.2)
    p.line([(2, 29.6), (30, 29.6)], '8A7A5A', 1.8)
    for x in (27, 29.4):
        p.line([(x, 29), (x + .8, 24)], '8A7A5A', 1)
    crooked(p, 23, 7, 4.6, '120E18', 0, 'D05A7C')


@icon('misfortune')
def catastrophe(p):
    p.poly([(12, 12), (20, 0), (27, 0), (30, 3), (20, 14)], '7A1A30')
    red_moon(p, 15, 15, 9.4, RED)
    p.line([(9, 13), (14, 16), (12, 21)], INK, 1.3)
    p.poly([(0, 31), (3, 25), (7, 29), (11, 23), (16, 28), (21, 23), (25, 29), (29, 25), (32, 31)], '3A3040')
    p.line([(4, 24), (1, 19)], GLOW, 1.4)
    p.line([(27, 24), (31, 19)], GLOW, 1.4)


# ---- the disasters

@icon('misfortune')
def flood(p):
    p.poly([(9, 19), (9, 11), (16, 5), (23, 11), (23, 19)], '8A7468')
    p.poly([(7, 12), (16, 4), (25, 12), (23.6, 13.4), (16, 7), (8.4, 13.4)], '9A4A50')
    water(p, 1, 31, 18, 31, '1D2630', SILVER, 2, 1.7)
    water(p, 1, 31, 24, 31, '10151D', '6A7E88', 2.5, 1.3, .3)


@icon('misfortune')
def quake(p):
    p.box(2, 13, 30, 30, '5A4E48')
    p.poly([(13, 13), (19, 13), (16, 19), (20, 24), (15, 30), (12, 30), (15, 24), (12, 19)], '0A080A')
    p.line([(2, 13), (12.6, 13)], '7E8A5C', 2.4)
    p.line([(19.4, 15), (30, 15)], '7E8A5C', 2.4)
    for x, y in ((9, 7), (16, 4), (23, 8)):
        p.poly([(x - 2.4, y + 1), (x, y - 2.4), (x + 2.6, y), (x + 1, y + 2.6)], '7A6C64')


@icon('misfortune')
def drought(p):
    p.oval(16, 9, 6, fill='FFC45A')
    rays(p, 16, 9, 7.4, 10, 9, 'FFC45A', 1.4)
    p.box(2, 19, 30, 30, 'B08A5A')
    for pts in ([(2, 22), (8, 24), (10, 30)], [(8, 24), (15, 21), (17, 19)], [(15, 21), (20, 26), (19, 30)], [(20, 26), (30, 23)]):
        p.line(pts, '5A3E28', 1.4)


@icon('misfortune')
def long_winter(p):
    snowflake(p, 16, 14, 11.6, 'E6EEF6', 1.9)
    p.poly([(2, 30), (6, 26), (13, 28), (20, 25), (27, 28), (30, 30)], 'C4D0DC')


@icon('misfortune')
def storm(p):
    bolt(p, 17, 21, 20, GLOW)
    cloud(p, 16, 9, 11, '5A5664', '34303E')


@icon('misfortune')
def the_storm(p):
    for x, y, h in ((7, 20, 18), (25, 20, 18), (16, 22, 20)):
        bolt(p, x, y, h, 'FFD6DA' if x == 16 else RED)
    cloud(p, 16, 8, 12, '3A3444', '1C1824')


@icon('misfortune')
def the_quake(p):
    p.box(2, 17, 30, 30, '4A403C')
    p.poly([(8, 17), (24, 17), (21, 21), (11, 21)], '0A080A')
    p.oval(16, 13, 4.6, fill=SKIN)
    p.oval(14.4, 12.6, .8, fill=INK)
    p.oval(17.6, 12.6, .8, fill=INK)
    p.oval(16, 15.4, 1.1, 1.4, fill=INK)
    for i in range(6):
        x = 6 + i * 4
        p.poly([(x - 1.8, 18), (x + 1.8, 18), (x, 23 + (i % 2) * 2)][::-1], 'D9CDB4')
    p.line([(2, 26), (9, 28), (16, 26), (24, 29), (30, 27)], RED, 1.3)


@icon('misfortune')
def the_flood(p):
    p.poly([(1, 30), (3, 14), (9, 5), (17, 3), (24, 7), (25, 13), (20, 11), (16, 13), (16, 20), (22, 26), (31, 28), (31, 31), (1, 31)], '0E0B14')
    p.line([(3, 20), (6, 11), (12, 6), (19, 5.4), (24, 9)], RED, 1.8)
    p.line([(7, 24), (10, 14), (15, 10)], '4A4258', 1.4)
    for x, y in ((27, 14), (23, 16), (29, 19)):
        p.oval(x, y, 1.2, fill=GLOW)


@icon('misfortune')
def the_falling_moon(p):
    p.poly([(6, 13), (12, 0), (20, 0), (26, 13)], '5C1020')
    p.poly([(10, 11), (14, 0), (18, 0), (22, 11)], RED)
    red_moon(p, 16, 17, 10.6, RED)
    p.line([(10, 13), (15, 17), (12, 23)], INK, 1.4)
    p.line([(15, 17), (21, 20)], INK, 1.4)


# ================================================================== key 7: Horror

@icon('horror')
def horror_aura(p):
    rays(p, 16, 16, 9, 15, 14, '2A1420', 3)
    rays(p, 16, 16, 9, 13.4, 14, RED, 1.2, .5 / 14)
    p.oval(16, 16, 9.6, fill='120C12')
    person(p, 16, 23.6, 15, '3A2A34', '3A2A34')
    p.oval(14.7, 11.4, .9, fill=ROSE)
    p.oval(17.3, 11.4, .9, fill=ROSE)


@icon('horror')
def the_look(p):
    p.oval(16, 16, 15, 11.6, fill='120C12')
    eye(p, 16, 16, 13, RED, 'F4E6E0', INK, None)
    for a in (.1, .3, .55, .7, .9):
        p.line([(16 + math.sin(a * math.tau) * 12, 16 - math.cos(a * math.tau) * 7), (16 + math.sin(a * math.tau) * 7.6, 16 - math.cos(a * math.tau) * 4.8)], RED, .9)


@icon('horror')
def your_deepest_fear(p):
    p.poly(gable(5, 1, 27, 30), '3A2A34')
    p.poly(gable(7.6, 4.6, 24.4, 30), '07060A')
    for s in (-1, 1):
        p.oval(16 + s * 3.2, 14, 1.6, 1.1, fill=ROSE)
        p.line([(16 + s * 8, 30), (16 + s * 6.4, 23), (16 + s * 8.6, 20)], '241A24', 2.2)
        p.poly([(16 + s * 9.6, 21), (16 + s * 8.4, 16.6), (16 + s * 7.4, 21)], 'D9CDB4')
    for i in range(5):
        p.poly([(11.6 + i * 2.2, 19), (13.4 + i * 2.2, 19), (12.5 + i * 2.2, 22)], 'F4F0E4')


@icon('horror')
def something_in_the_dark(p):
    p.box(2, 2, 30, 30, '0C0A10')
    for x, y in ((8, 8), (22, 13), (12, 21), (25, 25)):
        for s in (-1, 1):
            p.oval(x + s * 1.8, y, 1.05, .8, fill=ROSE)
    p.line([(3, 29), (29, 29)], '2A2430', 1.6)
    for i, (x, y) in enumerate(((17, 6), (19, 19))):
        p.oval(x, y, 1.4, 1, fill='3A3344')
        for q in range(3):
            p.oval(x - 1.4 + q * 1.4, y - 1.8, .5, fill='3A3344')


def heart(p, x, y, r, fill):
    pts = [(x + r * 1.05 * math.sin(t) ** 3, y - r * (.85 * math.cos(t) - .33 * math.cos(2 * t) - .13 * math.cos(3 * t) - .06 * math.cos(4 * t))) for t in np.linspace(0, math.tau, 40)]
    p.poly(pts, fill)


@icon('horror')
def dead_of_fright(p):
    heart(p, 16, 15, 13.4, RED)
    p.line([(17, 5), (13, 12), (19, 16), (14, 23), (16, 29)], INK, 2)
    p.line([(1, 17), (9, 17), (11, 12), (13.6, 21), (15.4, 17), (31, 17)], WHITE, 1.7)


@icon('horror')
def the_night_looks_back(p):
    p.box(1.6, 1.6, 30.4, 30.4, '14101C')
    p.poly([(2, 29), (6, 24), (10, 29), (15, 23), (20, 29), (25, 25), (30, 30), (2, 30)], '2A2434')
    eye(p, 16, 11.6, 13, RED, '2A0A12', 'FFE2DC', GLOW)
    p.poly([(14.4, 18), (17.6, 18), (22, 28), (10, 28)], 'E61D3766')


# ---- what they are afraid of

def fear(name, draw):
    @icon('horror', 'fear_' + name)
    def _(p):
        p.oval(16, 16, 14.6, fill='1E1420', edge='8E2A3C', width=1.2)
        draw(p)


def _warden(p):
    p.box(9, 12, 23, 24, '1C3034')
    p.box(11.4, 18.6, 20.6, 21.4, '05080A')
    for s in (-1, 1):
        p.poly([(16 + s * 7, 13), (16 + s * 13, 5), (16 + s * 11, 15)], '3E6A6E')
    p.oval(16, 27, 2, fill='4FD1C0')


def _cat(p):
    p.poly([(8, 25), (7, 13), (8.4, 5), (13, 10), (19, 10), (23.6, 5), (25, 13), (24, 25), (16, 28)], '2E2723')
    for s in (-1, 1):
        p.oval(16 + s * 4.2, 16.6, 2.6, 2.2, fill='F2D24A')
        p.oval(16 + s * 4.2, 16.6, .7, 2, fill=INK)
        p.line([(16 + s * 4, 22), (16 + s * 12, 20.6)], SILVER, .9)
    p.poly([(14.8, 20), (17.2, 20), (16, 21.6)], 'D07A80')


def _wall(p):
    p.poly([(5, 27), (6, 10), (13, 4), (22, 6), (24, 12), (18, 10), (16, 16), (20, 23), (28, 26)], SEA)
    p.line([(7, 18), (9, 11), (14, 7), (21, 7.4)], 'DCE8EC', 1.7)
    p.line([(10, 24), (11, 15), (14, 11)], '7E9EA4', 1.3)


def _piglin(p):
    p.box(10, 5, 22, 15, '6E8A5C')
    p.box(13, 10, 19, 13, '86A270')
    p.oval(12.4, 9, 1, fill=INK)
    p.oval(19.6, 9, 1, fill=INK)
    p.box(9, 17.6, 23, 27, 'D09A84')
    p.box(13, 21.6, 19, 25, 'E2B4A0')
    p.oval(12, 20.6, 1, fill=INK)
    p.oval(20, 20.6, 1, fill=INK)


def _ravager(p):
    p.box(8, 9, 24, 24, '6E6870')
    p.box(12, 14, 20, 20, '878088')
    for s in (-1, 1):
        p.line([(16 + s * 8, 13), (16 + s * 12.6, 12), (16 + s * 12, 6)], 'D9CDB4', 2.4)
        p.box(16 + s * 5 - 1.4, 12, 16 + s * 5 + 1.4, 13.6, RED)
        p.poly([(16 + s * 6, 24), (16 + s * 3, 24), (16 + s * 4.6, 19)], 'F4F0E4')


def _sun(p):
    p.box(10.4, 10.4, 21.6, 21.6, 'FFE08A')
    p.box(12.6, 12.6, 19.4, 19.4, 'FFF8DC')
    rays(p, 16, 16, 8.6, 13, 8, 'FFC45A', 2)


def _silence(p):
    p.oval(16, 12, 7, 8, fill='C9BEC6')
    p.line([(12.6, 16), (19.4, 16)], '8E2A3C', 1.8)
    p.line([(16, 27), (16, 13)], SKIN, 2.6)
    hand(p, 16, 26, 4.6, SKIN, fist=True)


def _goddess(p):
    red_moon(p, 16, 12, 9)
    p.poly([(16, 5), (20, 11), (21, 18), (26, 28), (6, 28), (11, 18), (12, 11)], '0C0A10')
    for x in (13, 16, 19):
        p.line([(x, 7), (x + (x - 16) * .2, 2.4)], '6A6474', 1.3)


def _corpse(p):
    p.poly(arch(8, 5, 24, 27), '4A4456')
    person(p, 16, 26, 18, 'A8A2AE', 'C2BCC4')
    p.line([(14.6, 10.8), (15.6, 11.4)], INK, .8)
    p.line([(17.4, 10.8), (16.6, 11.4)], INK, .8)


fear('warden', _warden)
fear('lost_control', lambda p: (p.oval(16, 17, 8.4, 9, fill='8E2A34'), [p.line([(16 + math.sin(a) * 7, 17 - math.cos(a) * 7), (16 + math.sin(a + .3) * 13.4, 16 - math.cos(a + .3) * 13)], '8E2A34', 2.4) for a in (.8, 1.7, 2.6, 3.7, 4.6, 5.5)],
                               eye(p, 13, 13, 3.4, RED), eye(p, 19.6, 16, 2.6, RED), p.poly([(11, 21), (21, 21), (18, 25), (14, 25)], INK), [p.poly([(x - 1, 21), (x + 1, 21), (x, 23.4)], WHITE) for x in (13, 16, 19)]))
fear('cat', _cat)
fear('wolf', lambda p: wolf(p, 15, 17, 10, '2E2836', RED, open_=.6))
fear('armadillo', lambda p: ([p.oval(18, 20, 9 - i * .2, 9 - i * 1.7, fill=('8A635C', 'A67A70', '8A635C', 'A67A70')[i]) for i in range(4)], p.poly([(10, 17), (3, 21), (4, 24), (12, 24)], 'A67A70'), p.oval(7, 20.6, .9, fill=INK), p.box(12, 26, 15, 28.6, '6A4A44'), p.box(22, 26, 25, 28.6, '6A4A44')))
fear('water', _wall)
fear('piglin', _piglin)
fear('ravager', _ravager)
fear('witch', lambda p: (p.oval(16, 17, 6, 6.6, fill='A89A8C'), p.poly([(5, 13), (27, 13), (21, 10.6), (17.6, 2), (11, 10.6)], '221A2C'), p.poly([(15, 15.4), (17, 15.4), (18.4, 22), (15.4, 20)], '8E8072'), p.oval(13, 15.6, .9, fill='6A3A8E'), p.oval(19, 15.6, .9, fill='6A3A8E'), p.poly([(8, 28), (11, 23), (21, 23), (24, 28)], '3A2A48')))
fear('sun', _sun)
fear('silence', _silence)
fear('goddess', _goddess)
fear('own_corpse', _corpse)


# ================================================================== passives, forms

@icon('night', 'mythical_form')
def _(p):
    red_moon(p, 16, 14, 13)
    p.poly([(5, 31), (8, 20), (12, 15), (20, 15), (24, 20), (27, 31)], '14101A')
    wolf(p, 16, 11, 9, '14101A', RED, open_=.3)
    for s in (-1, 1):
        p.line([(16 + s * 6, 20), (16 + s * 13, 22), (16 + s * 14, 17)], '14101A', 2.6)
        p.line([(16 + s * 6, 24), (16 + s * 12, 28)], '14101A', 2.6)


PASSIVES = {
    'sleepless': lambda p: (crescent(p, 21, 9, 7, SILVER, turn=.25), eye(p, 13, 20, 11, RED, 'F4F2F6', INK, None), [p.line([(13 + (i - 2) * 4, 14 - (2 - abs(i - 2)) * 1.4), (13 + (i - 2) * 5, 10.4 - (2 - abs(i - 2)) * 1.6)], SILVER, 1.4) for i in range(5)]),
    'eyes_of_the_night': lambda p: (p.box(2, 5, 30, 27, '120F18'), eye(p, 9.4, 16, 6.4, RED, '3A3044'), eye(p, 22.6, 16, 6.4, RED, '3A3044')),
    'feeling_for_danger': lambda p: (p.box(2, 2, 30, 30, '1D1926'), [p.box(30 - i * 2.6, 2, 32 - i * 2.6 + .8, 30, c) for i, c in ((4, '3A1420'), (3, '5C1020'), (2, '8E1526'), (1, RED))], person(p, 10, 28, 20, '8A8398', SKIN)),
    'trained_by_night': lambda p: (red_moon(p, 21, 10, 8), hand(p, 13, 19, 11, SKIN, fist=True)),
    'you_see_spirits': lambda p: (ghost(p, 16, 12, 20, SOUL, INK), eye(p, 16, 25, 8, RED, 'F4F2F6')),
    'two_things_at_once': lambda p: (hand(p, 9, 17, 8.4, SKIN), hand(p, 23, 17, 8.4, SKIN), crescent(p, 9, 6, 4, RED), letters(p, [(18, 29, 5), (18, 28, 8.4)], SILVER, 1.5)),
    'half_a_god': lambda p: (rays(p, 16, 13, 9, 14, 12, RED, 1.6), p.oval(16, 13, 8.4, fill='1D1926'), person(p, 16, 30, 24, '6A6278', SKIN)),
    'prayers': lambda p: (hand(p, 12, 20, 9.4, SKIN, turn=.18), hand(p, 20, 20, 9.4, mix(SKIN, INK, .14), turn=-.18), letters(p, [(5, 27, 3), (7, 25, 6.4), (9, 23, 9.6)], SILVER, 1.5)),
    'peace': lambda p: (crescent(p, 16, 14, 11, SILVER, turn=0), p.line([(16, 30), (16, 18)], '7E8A5C', 1.8), [p.oval(16 + s * 3, y, 2.8, 1.4, fill='A9B48A') for s, y in ((-1, 25), (1, 22), (-1, 19))], p.oval(16, 15, 2.4, 3.2, fill='F4EEF6')),
    'nobody_copies_you': lambda p: (person(p, 11, 29, 23, '3A3546', SKIN), person(p, 22, 29, 23, 'B9BCC6', 'D6D8DE'), crossed(p, 16, 28, 29, 8)),
    'body_of_a_knight': lambda p: (p.poly([(16, 2), (27, 6), (26, 19), (16, 30), (6, 19), (5, 6)], '2B2536', RED, 1.6), horse_head(p, 15.4, 15, 8.4, '6A6278')),
    'servant_of_darkness': lambda p: (p.oval(16, 27, 14, 4, fill='08070C', edge=RED, width=1.4), hand(p, 16, 16, 9.4, '4A4456'), p.line([(16, 22), (16, 27)], '4A4456', 6)),
    'the_tide': lambda p: (person(p, 16, 28, 25, '8A8398', SKIN), water(p, 2, 30, 16, 30, '0E0B14', RED, 2.2, 1.6)),
    'calm': lambda p: (p.oval(16, 16, 13, fill='2B2838'), closed_eye(p, 10.6, 15, 3.6, SILVER, 1.6, 3), closed_eye(p, 21.4, 15, 3.6, SILVER, 1.6, 3), p.arc(16, 18, 4.6, .36, .64, SILVER, 1.6)),
    'horror': lambda p: (p.oval(16, 16, 13, fill='3A1420'), [(p.oval(16 + s * 5, 13, 3.2, 3.8, fill='F4E6E0'), p.oval(16 + s * 5, 13.4, 1, fill=INK)) for s in (-1, 1)], p.oval(16, 22.6, 3, 4, fill=INK)),
}
for _name, _draw in PASSIVES.items():
    icons.icon('night', 'passive_' + _name)(_draw)


# ================================================================== the five authorities, and their Permissions

AUTHORITY = {'darkness': 'E61D37', 'spirit': 'E4DCEB', 'concealment': '8B8E98', 'misfortune': '8E3A5C', 'horror': 'FF6B5E'}


def sign(p, which, c, x, y, r):
    """The sign of an authority: a crescent, a small flame, a closed eye, a black star, an open eye."""
    if which == 'darkness':
        crescent(p, x, y, r, c, turn=.25)
    elif which == 'spirit':
        p.poly([(x + a * r, y + b * r) for a, b in ((0, -1.1), (.3, -.5), (.7, -.1), (.66, .5), (.3, .95), (-.3, .95), (-.66, .5), (-.6, 0), (-.25, -.3))], c)
        p.oval(x, y + r * .45, r * .26, r * .36, fill=mix(c, INK, .55))
    elif which == 'concealment':
        closed_eye(p, x, y, r, c, r * .32, 3 if r < 6 else 5)
    elif which == 'misfortune':
        crooked(p, x, y, r * 1.05, c)
    else:
        eye(p, x, y, r, c, mix(c, WHITE, .75), INK, None)


for _name, _c in AUTHORITY.items():
    def _permission(p, name=_name, c=_c):
        p.poly([(16, 1.6), (29, 8), (29, 20), (16, 30.6), (3, 20), (3, 8)], '1D1926', c, 1.7)
        sign(p, name, c, 16, 15.6, 7.6)
    icons.icon(_c, 'permission_' + _name)(_permission)


# ================================================================== for the screen

SCREEN = 'darkness_pathway'


def moon_state(k):
    """The moon beside the hotbar fills with crimson from its lower edge: 0 to 10."""
    @icons.icon(RED, f'moon_{k}', 16, SCREEN)
    def _(p):
        p.oval(8, 8, 6.6, fill='3A3644')
        if k:
            h = 13.2 * k / 10
            y0 = 14.6 - h
            pts = [(8 + s * math.sqrt(max(0, 6.6 ** 2 - (y - 8) ** 2)), y) for s, ys in ((-1, np.linspace(y0, 14.6, 16)), (1, np.linspace(14.6, y0, 16))) for y in ys]
            p.poly(pts, RED if k < 10 else 'FF4A5E')
        for x, y, r in ((5.6, 5.6, 1.4), (10.4, 9.4, 1.2), (6.4, 11, .9)):
            p.oval(x, y, r, fill='00000040')
        if k == 10:
            p.arc(8, 8, 6.4, .62, .9, 'FFC2C8', 1)


for _k in range(11):
    moon_state(_k)

# its key is still shut, it is open, you hold the authority in part, you hold it in full, somebody stronger holds it down
POINT = {'dark': (0, lambda c: '3A3644'), 'pale': (1, lambda c: mix(c, '8C8796', .72)), 'half': (1, lambda c: c), 'full': (2, lambda c: mix(c, WHITE, .25)), 'held': (3, None)}
for _name, _c in AUTHORITY.items():
    for _state, (_n, _colour) in POINT.items():
        def _point(p, name=_name, c=_c, n=_n, colour=_colour):
            if n == 2:
                p.oval(5, 5, 4.7, fill=mix(c, INK, .55))
            if n == 3:
                sign(p, name, mix(c, INK, .45), 5, 5, 3.4)
                p.line([(1.4, 8.6), (8.6, 1.4)], 'C9CEDB', 1.2)
                return
            sign(p, name, colour(c), 5, 5, 3.6)
        icons.icon(_c, f'point_{_name}_{_state}', 10, SCREEN)(_point)


def tide_state(k):
    """The water level beside the enemy you look at: a glass that fills, 0 to 10. The marks: 3 to the knees, 6 to the shoulders, 8 to the mouth."""
    @icons.icon(RED, f'tide_{k}', 16, SCREEN)
    def _(p):
        p.box(4.4, .8, 11.6, 15.2, '2A2634')
        p.box(5.4, 1.8, 10.6, 14.2, '4A4658')
        if k:
            y = 14.2 - 12.4 * k / 10
            p.box(5.4, y, 10.6, 14.2, '0A080E')
            p.line([(5.6, y + .3), (10.4, y + .3)], RED, 1.1)
        for mark in (3, 6, 8):
            y = 14.2 - 12.4 * mark / 10
            p.line([(10, y), (11.4, y)], 'C9CEDB' if k < mark else 'FF6B78', .9)
        if k == 10:
            p.oval(8, 4.6, 1.5, fill=RED)


for _k in range(11):
    tide_state(_k)


@icons.icon(RED, 'under', 32, SCREEN)
def _(p):
    """You are under, for servers that don't let the screen go black."""
    p.oval(16, 16, 14, fill='0A080E', edge=RED, width=1.8)
    closed_eye(p, 16, 14, 7, SILVER, 2, 5)
    water(p, 5, 27, 23, 24, RED, RED, 2, 1)


@icons.icon(SILVER, 'calm', 16, SCREEN)
def _(p):
    p.oval(8, 8, 6.8, fill='2B2838')
    closed_eye(p, 5.4, 7.6, 1.9, SILVER, 1.1, 0)
    closed_eye(p, 10.6, 7.6, 1.9, SILVER, 1.1, 0)
    p.line([(6.4, 11.4), (9.6, 11.4)], SILVER, 1)


@icons.icon(ROSE, 'horror', 16, SCREEN)
def _(p):
    p.oval(8, 8, 6.8, fill='4A1420')
    for s in (-1, 1):
        p.oval(8 + s * 2.6, 6.4, 1.7, 2.1, fill='F4E6E0')
        p.oval(8 + s * 2.6, 6.8, .6, fill=INK)
    p.oval(8, 11.2, 1.4, 1.9, fill=INK)


@icons.icon('D05A7C', 'misfortune', 16, SCREEN)
def _(p):
    crooked(p, 8, 8.4, 7, '1A1420', edge='D05A7C')


@icons.icon(SILVER, 'verse_said', 16, SCREEN)
def _(p):
    """The lines of a poem you have recited: one of these for each."""
    p.line([(1.6, 8), (5.6, 8)], WHITE, 2)
    p.line([(8, 8), (10, 8)], WHITE, 2)
    p.line([(12.4, 8), (14.4, 8)], WHITE, 2)


@icons.icon(PENCIL, 'verse_unsaid', 16, SCREEN)
def _(p):
    p.line([(1.6, 8), (5.6, 8)], '6A6874', 1.6)
    p.line([(8, 8), (10, 8)], '6A6874', 1.6)
    p.line([(12.4, 8), (14.4, 8)], '6A6874', 1.6)


@icons.icon(SOUL, 'tooth_empty', 16, SCREEN)
def _(p):
    tooth(p, 8, 8, 13, '6A6474')


@icons.icon(SOUL, 'tooth_full', 16, SCREEN)
def _(p):
    tooth(p, 8, 8, 13, 'F4EEDF', 'C9BC9E')
    p.oval(8, 5.6, 1.5, fill=RED)


@icons.icon(PENCIL, 'erased', 16, SCREEN)
def _(p):
    """You are erased: nobody sees you."""
    ring(p, 8, 4, 2.6, 'B9BCC6', 1.2)
    p.line([(4, 15), (4.4, 10), (6.4, 8.4)], 'B9BCC6', 1.3)
    p.line([(10.6, 8.6), (12, 10.4)], 'B9BCC6', 1.3)
    p.line([(8, 12), (8, 15)], 'B9BCC6', 1.2)
    for x, y in ((12.4, 13), (10.6, 15), (14, 15)):
        p.oval(x, y, .8, fill='E79AA4')


@icons.icon(LAMP, 'seen_through', 16, SCREEN)
def _(p):
    """Hold still: how to get rid of a fear or of Horror."""
    p.oval(8, 8, 6.8, fill='2B2838')
    p.box(4.8, 4.6, 7, 11.4, LAMP)
    p.box(9, 4.6, 11.2, 11.4, LAMP)


@icons.icon(RED, 'darkness_pathway', 16, 'pathway_icons')
def _(p):
    p.oval(8, 8, 7.4, fill='14101C')
    crescent(p, 8, 7, 5.4, RED, turn=.25, bite=.52)
    p.line([(3, 12.4), (13, 12.4)], SILVER, 1.1)


# ------------------------------------------------------------------ pictures as large as the screen

def full(name, w, h, frames, paint, frametime=3, blur=True):
    """A picture that covers the screen. paint(x, y, t) with x, y 0 .. 1 (y down) and t 0 .. 1 gives (r, g, b, a) as arrays, colours 0 .. 255, a 0 .. 1. Several frames: an endless strip."""
    y, x = np.mgrid[0:h, 0:w]
    strip = []
    for f in range(frames):
        r, g, b, a = paint((x + .5) / w, (y + .5) / h, f / frames)
        strip.append(np.dstack([np.broadcast_to(np.clip(c, 0, 255), (h, w)) for c in (r, g, b)] + [np.clip(a, 0, 1) * 255]))
    path = GUI / SCREEN / f'{name}.png'
    path.parent.mkdir(parents=True, exist_ok=True)
    Image.fromarray(np.vstack(strip).astype('uint8'), 'RGBA').save(path)
    if frames > 1:
        (path.parent / (path.name + '.mcmeta')).write_text('{\n  "animation": {\n    "frametime": %d,\n    "interpolate": true,\n    "height": %d\n  }\n}\n' % (frametime, h))


def surface(x, t, wave=.018):
    return wave * (np.sin(math.tau * (2 * x + t)) + .6 * np.sin(math.tau * (3 * x - t) + 1) + .35 * np.sin(math.tau * (7 * x + 2 * t) + 2))


def rising(level):
    """Black water on the screen of whoever sinks, as high as their Tide."""
    top = 1 - (.0, .12, .2, .28, .36, .44, .53, .62, .72, .86, 1.12)[level]

    def paint(x, y, t):
        s = top + surface(x, t)
        d = y - s                                                      # how deep below the surface
        body = np.clip(d / .02, 0, 1)
        deep = np.clip(d / .35, 0, 1)
        light = np.exp(-(d / .008) ** 2)                              # the crimson edge
        glint = np.clip(np.sin(math.tau * (5 * x + 2.2 * y + t)) * np.sin(math.tau * (3 * x - 4 * y - t)), 0, 1) ** 4 * body * (1 - deep) * .5
        a = body * (.62 + .3 * deep)
        k = np.clip(light + glint * .5, 0, 1)
        return 8 + 222 * k, 8 + 22 * k, 13 + 42 * k, np.maximum(a, light * .9)
    return paint


def edge(side):
    """The edge of your screen glows crimson on the side where something hunts you. side: left, right, all."""
    def paint(x, y, t):
        d = {'left': x, 'right': 1 - x, 'all': np.minimum(np.minimum(x, 1 - x), np.minimum(y, 1 - y) * .8)}[side]
        beat = .8 + .2 * math.sin(math.tau * t)
        a = np.clip(1 - d / .24, 0, 1) ** 2.2 * beat
        return 200 + 40 * a, 20 + 20 * a, 44 + 20 * a, a * .8
    return paint


def under(x, y, t):
    """They are under: nearly nothing, far above a crimson gleam."""
    g = np.exp(-(((x - .5) / .16) ** 2 + ((y - .12 - .01 * math.sin(math.tau * t)) / .05) ** 2)) * (.7 + .3 * np.sin(math.tau * (6 * x + t)))
    return 4 + 170 * g, 3 + 14 * g, 7 + 26 * g, np.full_like(x, 1.0) if x.shape == y.shape else 1.0


def dim(x, y, t):
    """A dream, Calm, a poem of night: the edges of the world go soft and dark."""
    d = np.hypot((x - .5) * 1.15, y - .5)
    a = np.clip((d - .28) / .42, 0, 1) ** 1.5
    return 20 + 0 * x, 14 + 0 * x, 24 + 0 * x, a * .86


def eyelids(x, y, t):
    """Eyes that close: lay it over the screen at the moment somebody falls asleep."""
    c = .5 - .16 * (1 - ((x - .5) / .5) ** 2)
    a = np.clip((np.abs(y - .5) - (.5 - c)) / .1 + .5, 0, 1)
    return 6 + 0 * x, 5 + 0 * x, 9 + 0 * x, a


def dread(x, y, t):
    """Horror on your own screen: the edges shiver, eyes in the corners."""
    d = np.hypot((x - .5) * 1.1, y - .5)
    j = .02 * np.sin(math.tau * (9 * np.arctan2(y - .5, x - .5) / math.tau + t * 2))
    a = np.clip((d + j - .36) / .3, 0, 1) ** 1.3
    r, g, b = 34 + 40 * a, 6 + 0 * a, 12 + 4 * a
    for ex, ey, k in ((.07, .2, 1), (.93, .3, .8), (.1, .82, .7), (.9, .86, 1)):
        u, v = (x - ex) / (.036 * k), (y - ey) / (.022 * k)
        lid = np.clip(1.1 - np.abs(v) - .8 * u ** 2, 0, 1) * (.75 + .25 * math.sin(math.tau * (t + ex)))
        pupil = np.exp(-((u * 2.4) ** 2 + (v * 1.3) ** 2) * 1.6)
        r, g, b = r + 200 * lid * (1 - pupil), g + 60 * lid * (1 - pupil), b + 60 * lid * (1 - pupil)
        a = np.maximum(a, lid * .9)
    return r, g, b, a * .9


def unseeing(x, y, t):
    """Erased, or their head is rubbed out: black fog with a hole that wanders."""
    d = np.hypot((x - .5 - .05 * math.sin(math.tau * t)) * 1.4, y - .5 - .04 * math.cos(math.tau * t))
    n = .05 * (np.sin(math.tau * (3 * x + t)) + np.sin(math.tau * (4 * y - t)) + np.sin(math.tau * (5 * x + 3 * y + t)))
    a = np.clip((d + n) / .34, 0, 1) ** .7
    c = 16 + 50 * np.clip(n * 6, 0, 1)
    return c, c, c + 4, a * .97


def grey(x, y, t):
    """A Nation's Misfortune, a withered land: ash over everything."""
    d = np.hypot((x - .5) * 1.1, y - .5)
    return 96 + 0 * x, 94 + 0 * x, 100 + 0 * x, .16 + .22 * np.clip((d - .2) / .5, 0, 1)


def screens():
    for level in range(1, 11):
        full(f'water_{level}', 256, 144, 8, rising(level), 3)
    for side in ('left', 'right', 'all'):
        full(f'danger_{side}', 128, 72, 6, edge(side), 3)
    full('under_water', 128, 72, 6, under, 4)
    full('dream', 128, 72, 1, dim)
    full('eyelids', 128, 72, 1, eyelids)
    full('dread', 256, 144, 6, dread, 2)
    full('unseeing', 128, 72, 8, unseeing, 5)
    full('grey', 64, 36, 1, grey)


if __name__ == '__main__':
    a = argparse.ArgumentParser()
    a.add_argument('--sheet')
    a.add_argument('--columns', type=int, default=14)
    a = a.parse_args()
    print(icons.write(), 'icons')
    screens()
    if a.sheet:
        icons.sheet(a.sheet, a.columns, title='Darkness pathway')
