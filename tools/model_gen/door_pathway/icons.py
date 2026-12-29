"""The icons of the Door pathway: every entry of its seven keys and of their lists (32x32), its Pathway icon (16x16), the seven stars over the hotbar
and the marks on the screen. A new ability: one function named after it, under the key it belongs to (the drawing kit is ../icon_kit.py).

    python3 tools/model_gen/door_pathway/icons.py                    all of them, into textures/gui
    python3 tools/model_gen/door_pathway/icons.py --sheet out.png    and a page to look at
"""
import argparse
import math
import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))

from icon_kit import INK, WHITE, Icons, arch, arrow, bolt, book, chain, cloud, door, eye, flame, gable, hand, key, keyhole, mix, padlock, page, person, rays, ring, snowflake, square, star  # noqa: E402

BRASS, CYAN, IVORY, VIOLET, INDIGO, ROSE, SILVER = 'D9A441', '4FD1E8', 'F3E6C4', '8E6BFF', '5A5CC8', 'F08FC0', 'A9BBD6'
BRIGHT, NIGHT, DEEP, STAR, WOOD, DARKWOOD, RED, GLOVE = 'FFD97A', '1B2356', '0B0E26', 'DCE6FF', '9A6A3C', '6A4426', 'C23A40', 'F2F0F4'
GREY, STEEL, SKIN = '6E7086', 'C4CCDC', 'E2B492'
P = 'door_pathway/'
FAMILY = {'door': BRASS, 'trick': 'E8564E', 'act': 'E8B04A', 'position': CYAN, 'replication': IVORY, 'space': VIOLET, 'concealment': INDIGO, 'conceptualization': ROSE, 'seals': SILVER}
icons = Icons('door_pathway', FAMILY)
icon = icons.icon


def crossed(p, colour=RED):
    p.line([(5, 27), (27, 5)], INK, 4.6)
    p.line([(5, 27), (27, 5)], colour, 2.8)


# ================================================================== key 1: Door

@icon('door')
def keyhole_(p):
    rays(p, 13, 16, 8, 13, 8, mix(BRASS, INK, .25), 1.6)
    keyhole(p, 13, 16, 19, BRASS)
    keyhole(p, 13, 16, 10, WHITE)
    p.line([(15, 14), (29, 9)], BRIGHT, 2.4)
    star(p, 28, 9.4, 4.5, WHITE)


@icon('door')
def door_opening(p):
    door(p, 9, 2, 29, 30, WOOD, P + 'way_light', DARKWOOD, .7, gable)
    star(p, 21, 16, 5, WHITE)


@icon('door')
def open_yourself(p):
    person(p, 16, 30, 27, NIGHT, STAR)
    door(p, 11.5, 12, 20.5, 23.5, BRASS, WHITE, None, 0, gable, 1.4)
    star(p, 16, 18.4, 3, BRIGHT)
    for x, y in ((5, 8), (27, 8), (4, 20), (28, 20)):
        star(p, x, y, 2.8, STAR)


@icon('door')
def peephole(p):
    p.box(3, 3, 29, 29, WOOD)
    for x in (11.6, 20.4):
        p.line([(x, 4), (x, 28)], DARKWOOD, 1)
    p.oval(16, 16, 9.5, fill=BRASS)
    p.oval(16, 16, 7.4, fill=DEEP)
    eye(p, 16, 16, 6.8, CYAN)


@icon('door')
def wooden_door(p):
    door(p, 6, 2, 26, 30, DARKWOOD, WOOD, WOOD, 0, square, 2.4)
    for y in (10, 22):
        p.box(8.4, y - 1.2, 20, y + 1.2, STEEL)
    p.oval(22, 17, 1.6, fill=BRIGHT)


@icon('door')
def open_everything(p):
    for x, y, k, s in ((3, 12, 1, gable), (12, 3, 1.15, arch), (22, 12, 1, gable)):
        door(p, x, y, x + 8 * k, y + 14 * k, BRASS, WHITE, WOOD, .3, s, 1.2)
    star(p, 16, 27, 4.6, BRIGHT)


@icon('door')
def close_everything(p):
    door(p, 4, 2, 28, 30, 'B98F45', NIGHT, NIGHT, 0, arch, 2.4)
    chain(p, [(3, 9), (29, 24)], STEEL, 2.4, 1.4)
    chain(p, [(29, 9), (3, 24)], STEEL, 2.4, 1.4)
    padlock(p, 16, 18, 10, BRASS)


@icon('door')
def body_door(p):
    """Open Yourself, on somebody else: a wall lets you through."""
    p.box(3, 3, 29, 29, GREY)
    for y in (9.5, 16, 22.5):
        p.line([(3, y), (29, y)], '4A4C60', 1.2)
    for x, y in ((11, 6), (21, 6), (7, 26), (25, 26)):
        p.line([(x, y - 2.6), (x, y + 2.6)], '4A4C60', 1.2)
    door(p, 8, 7, 24, 29, BRASS, WHITE, None, 0, arch, 1.4)
    person(p, 16, 28.6, 17, NIGHT, legs=True)


# ================================================================== key 2: the tricks

@icon('trick')
def flash(p):
    hand(p, 11, 23, 9.5, GLOVE)
    star(p, 21, 11, 11, WHITE, 8, .5)
    star(p, 21, 11, 10, 'FFF2B0')
    p.oval(21, 11, 3, fill=WHITE)


@icon('trick')
def loud_noise(p):
    p.poly([(13, 4), (18, 5.4), (22, 19), (4, 19), (8, 6)], BRASS)
    p.box(2.6, 18, 23.4, 22, BRIGHT)
    p.oval(13, 24.4, 3, fill='8A6424')
    p.line([(12, 6), (14, 11), (11, 14), (13.6, 18.6)], INK, 1.2)
    for r in (5, 9):
        p.arc(21, 13, r, .06, .44, WHITE, 1.8)


@icon('trick')
def black_screen(p):
    p.line([(2, 4), (30, 4)], BRASS, 2.6)
    for i in range(6):
        x = 3 + i * 4.4
        p.poly([(x, 5), (x + 4.4, 5), (x + 4.6, 27 + (i % 2) * 2), (x + 2.2, 29 - (i % 2) * 2), (x - .2, 27 + (i % 2) * 2)], ('1C1436', '34245E')[i % 2])
    for x, y in ((9, 12), (21, 10), (16, 20), (25, 22)):
        star(p, x, y, 2.4, STAR)


@icon('trick')
def fog(p):
    cloud(p, 18, 10, 9, 'D8DEE8', 'A8B0C2')
    p.box(9, 16, 13, 19, 'A8713C')
    p.poly([(7, 19), (15, 19), (17, 22), (17, 30), (5, 30), (5, 22)], 'BFD8E8')
    cloud(p, 11, 26, 5, 'EEF2F8')


@icon('trick')
def gas_transfer(p):
    ring(p, 13, 18, 10, 'CFE8F8', 2)
    cloud(p, 13, 18, 6.5, '9CCB5A', '6E9C3A')
    arrow(p, [(16, 6), (24, 4.5), (28, 13)], VIOLET, 2.4, 6)
    p.oval(25, 21, 2.2, fill='B8E070')


@icon('trick')
def object_manipulation(p):
    p.line([(6, 5), (26, 5)], DARKWOOD, 3)
    p.line([(16, 2), (16, 8)], DARKWOOD, 3)
    for x0, x1 in ((7, 9), (25, 23), (16, 16)):
        p.line([(x0, 6), (x1, 20)], 'C8B4FF', 1.1)
    p.poly([(7, 19), (16, 15.5), (25, 19), (25, 27), (16, 31), (7, 27)], WOOD)
    p.poly([(7, 19), (16, 22.5), (25, 19), (16, 15.5)], 'C08A54')
    p.line([(16, 22.5), (16, 30)], DARKWOOD, 1)


@icon('trick')
def escape_trick(p):
    cloud(p, 16, 23, 10.5, 'C8CCDC', '8E94AC')
    p.oval(16, 16.5, 11, 3, fill='1E1830')
    p.poly([(9, 16.5), (8, 4), (24, 4), (23, 16.5)], '1E1830')
    p.poly([(8.9, 15.8), (8.6, 12.2), (23.4, 12.2), (23.1, 15.8)], RED)
    star(p, 27, 8, 4, WHITE)
    p.poly([(2, 22), (6, 20), (9, 26), (5, 28)], WHITE)


@icon('trick')
def freezing(p):
    for x, h, w in ((8, 18, 6), (25, 15, 6), (16, 28, 9)):
        p.poly([(x - w / 2, 30), (x - w / 2, 31 - h + w * .7), (x, 30 - h), (x + w / 2, 31 - h + w * .7), (x + w / 2, 30)], '8CCBEE')
        p.poly([(x, 30 - h), (x + w / 2, 31 - h + w * .7), (x + w / 2, 30), (x, 30)], '5BA2D6')
    snowflake(p, 25, 7, 5.6, WHITE, 1.2)


@icon('trick')
def tumble(p):
    p.oval(16, 27, 13, 3.6, fill='7A6430')
    p.oval(13, 26.4, 5, 1.2, fill='D8C070')
    p.oval(8, 11, 4, fill=SKIN)
    p.line([(11, 14), (19, 17)], RED, 5)
    p.line([(19, 17), (26, 11), (29, 6)], NIGHT, 3)
    p.line([(19, 18), (26, 20)], NIGHT, 3)
    p.line([(13, 13), (16, 6)], RED, 2.2)
    star(p, 4, 4, 2.6, BRIGHT)


@icon('trick')
def wind(p):
    for y, x1, r in ((10, 20, 4.4), (17, 24, 4.6), (24, 15, 3.6)):
        p.line([(2, y), (x1, y)], 'D4F0F0', 2.6)
        up = -1 if y < 20 else 1
        p.arc(x1, y + up * r, r, .5 if up < 0 else 0, -.22 if up < 0 else .72, 'D4F0F0', 2.6)
    for x, y in ((6, 5), (28, 27)):
        p.line([(x, y), (x + 3, y)], WHITE, 1.6)


@icon('trick')
def electric_shock(p):
    bolt(p, 16, 16, 29, 'FFE45A')
    bolt(p, 16.4, 16, 17, WHITE)
    for x, y in ((5, 8), (27, 23)):
        bolt(p, x, y, 10, '8CD8FF')


@icon('trick')
def ignition(p):
    hand(p, 11, 23, 8.4, GLOVE, fist=True)
    p.box(4.4, 28, 18, 31, NIGHT)
    flame(p, 22, 20, 18)


# ---- the Acts, each on its bill

def bill(draw, name):
    def paint(p):
        p.poly([(4, 3), (28, 3), (28, 29), (24, 27.6), (20, 29), (16, 27.6), (12, 29), (8, 27.6), (4, 29)], 'F0DFB4')
        p.box(2.6, 1.4, 29.4, 5, RED)
        for x in (5, 27):
            p.oval(x, 3.2, 1.2, fill=BRIGHT)
        draw(p)
    icon('act', name)(paint)
    return draw


act = lambda name: lambda draw: bill(draw, name)


@act('act_shatter')
def _(p):
    for i in range(7):
        a = math.tau * i / 7
        p.poly([(16 + math.sin(a) * 3, 16.5 - math.cos(a) * 3), (16 + math.sin(a - .22) * 7, 16.5 - math.cos(a - .22) * 7), (16 + math.sin(a) * 11, 16.5 - math.cos(a) * 11), (16 + math.sin(a + .22) * 7, 16.5 - math.cos(a + .22) * 7)], ('4C9CD8', '86C8EE')[i % 2])
    star(p, 16, 16.5, 4, WHITE)


@act('act_burning_mist')
def _(p):
    cloud(p, 16, 21, 8.6, 'A8ACBC', '7E8296')
    for x, h in ((10, 11), (22, 11), (16, 17)):
        flame(p, x, 23, h)


@act('act_storm_in_a_jar')
def _(p):
    p.box(12, 7, 20, 10, WOOD)
    p.poly([(10, 11), (22, 11), (24, 14), (24, 27), (8, 27), (8, 14)], '5C6C90')
    bolt(p, 16, 19, 15, 'FFE45A')


@act('act_firedamp')
def _(p):
    star(p, 16, 17, 11.5, 'E85020', 9, .62)
    star(p, 16, 17, 8, 'FFB030', 9, .62, .05)
    p.oval(16, 17, 3.2, fill='FFF4C0')
    p.oval(8, 9, 2, fill='8CBC4C')
    p.oval(24.5, 24.5, 1.8, fill='8CBC4C')


@act('act_fire_breath')
def _(p):
    p.oval(9, 13, 4, fill=SKIN)
    p.poly([(5, 17.6), (13, 17.6), (14, 26), (4, 26)], NIGHT)
    p.poly([(13, 13.4), (21, 7), (27, 9), (26, 14), (27, 19), (20, 19)], 'F07020')
    p.poly([(14, 13.6), (20, 10.4), (24, 13.6), (20, 16.4)], 'FFD860')


@act('act_grease_fire')
def _(p):
    p.oval(16, 24, 10.5, 3, fill='7A6430')
    for x, h in ((9.5, 11), (22.5, 12), (16, 17)):
        flame(p, x, 24, h)


@act('act_grapeshot')
def _(p):
    for x, y, r, c in ((23, 12, 2.6, '7C7886'), (19, 18, 2.2, '9A6A3C'), (24, 20, 2, '7C7886'), (14, 13, 2, 'C8A868'), (15, 23, 1.8, '7C7886')):
        p.line([(x - 9, y - 1), (x, y)], '8CA8B8', 1.2)
        p.oval(x, y, r, fill=c)


@act('act_curtain_call')
def _(p):
    p.box(6, 8, 26, 26, DEEP)
    for s in (-1, 1):
        p.poly([(16 + s * 10.5, 7), (16 + s * 1, 7), (16 + s * 7, 18), (16 + s * 5.6, 26), (16 + s * 10.5, 26)], RED)
        p.line([(16 + s * 10, 18), (16 + s * 6.6, 18)], BRIGHT, 1.6)
    star(p, 16, 21, 3.6, 'FFF2B0')


@act('act_vanishing_act')
def _(p):
    p.oval(16, 24, 9, 2.6, fill='1E1830')
    p.box(10.4, 11, 21.6, 24, '1E1830')
    p.box(10.4, 19, 21.6, 22, RED)
    for x, y in ((8, 12), (24, 10), (16, 8)):
        star(p, x, y, 3, VIOLET)


@act('act_encore')
def _(p):
    p.arc(16, 17, 8, .06, .9, RED, 2.6)
    p.poly([(11.4, 6.6), (18, 9.4), (12.6, 14)], RED)
    star(p, 16, 17, 6, 'E0A030')


# ================================================================== key 3: Position

@icon('position')
def slam_the_door(p):
    p.poly([(13, 2), (29, 6), (29, 26), (13, 30)], '8A4A2C')
    for i in range(4):
        x = 14.6 + i * 3.6
        for y in (7 + i * .7, 25 - i * .7):
            p.oval(x, y, 1, fill='D8A070')
    p.line([(13, 2), (13, 30)], '5A2C1A', 2.6)
    p.oval(16.4, 16, 1.6, fill=BRIGHT)
    for y0, y1 in ((6, 9), (16, 16), (26, 23)):
        p.line([(2, y0), (9, y1)], WHITE, 2.2)


@icon('position')
def crystal_ball(p):
    p.poly([(7, 30), (25, 30), (21, 25), (11, 25)], BRASS)
    p.oval(16, 14.5, 12, fill='22306E')
    p.oval(15, 13.4, 9.4, fill='34499C')
    p.arc(16, 14.5, 6.4, .05, .62, CYAN, 2)
    star(p, 16, 14.5, 5.4, WHITE)
    p.oval(10.6, 8.6, 2, fill=WHITE)
    for x in (6.6, 25.4):
        p.line([(x, 20), (x + (16 - x) * .3, 26)], BRIGHT, 2.2)


def asks(p, small=True):
    """The ball behind a question, in the lower corner."""
    p.oval(24.5, 24.5, 5.6, fill='34499C')
    p.arc(24.5, 24.5, 5.6, 0, 1, CYAN, 1.2)
    star(p, 24.5, 24.5, 3.2, WHITE)


@icon('position')
def ask_where_is_it(p):
    p.line([(3, 27), (8, 20), (15, 18)], CYAN, 1.8)
    for x, y in ((3, 27), (8, 20), (15, 18)):
        star(p, x, y, 2.8, WHITE)
    p.poly([(15, 18), (9.4, 8), (20.6, 8)], RED)
    p.oval(15, 8, 5.6, fill=RED)
    p.oval(15, 8, 2.4, fill=WHITE)
    asks(p)


@icon('position')
def ask_where_was_i(p):
    p.poly([(2, 15), (12, 5), (22, 15)], RED)
    p.box(4.6, 14, 19.4, 26, 'D8C49A')
    door(p, 9.4, 17, 14.8, 26, WOOD, DARKWOOD, None, 0, square, .8)
    p.arc(15, 14, 13.4, .02, .28, CYAN, 1.8)
    asks(p)


@icon('position')
def ask_is_it_who(p):
    person(p, 9, 28, 24, CYAN)
    person(p, 15, 28, 24, ROSE)
    p.text('?', 25, 9, WHITE, 15)
    asks(p)


@icon('position')
def ask_what_next(p):
    p.poly([(4, 27), (2.4, 25), (15, 11), (18, 14)], STEEL)
    p.line([(3, 21), (9, 28)], BRASS, 2.2)
    p.arc(8, 25, 20, .03, .2, CYAN, 2.4)
    p.arc(8, 25, 16, .04, .18, mix(CYAN, INK, .4), 1.6)
    star(p, 25.4, 13.4, 4, WHITE)
    asks(p)


@icon('position')
def ask_where_are_they(p):
    for r in (12, 7.6):
        ring(p, 13, 13, r, mix(CYAN, INK, .35), 1.4)
    p.line([(13, 13), (22, 5)], CYAN, 2)
    p.oval(13, 13, 2, fill=WHITE)
    for x, y in ((6, 8), (17.4, 20), (19, 9.6)):
        p.oval(x, y, 1.9, fill=RED)
    asks(p)


@icon('position')
def ask_what_happened(p):
    ring(p, 13, 13, 10.6, BRASS, 2.2)
    p.oval(13, 13, 9.6, fill='F4ECD4')
    p.line([(13, 13), (13, 6)], INK, 1.8)
    p.line([(13, 13), (8, 15)], INK, 1.8)
    p.arc(13, 13, 14.4, .74, .98, CYAN, 1.8)
    p.poly([(12, -2.6), (12, 1.6), (15.4, -.6)], CYAN)
    asks(p)


@icon('position')
def interference(p):
    for r, a in ((13, .1), (9, .45), (5, .8)):
        p.arc(16, 16, r, a, a + .36, CYAN, 2)
        p.arc(16, 16, r, a + .5, a + .8, mix(CYAN, INK, .4), 2)
    star(p, 16, 16, 5, WHITE)
    crossed(p)


@icon('position')
def dimension_sight(p):
    ring(p, 16, 16, 13, BRASS, 2.6)
    p.picture(P + 'way_overworld', [(16 + math.sin(math.tau * i / 24) * 11.6, 16 - math.cos(math.tau * i / 24) * 11.6) for i in range(24)])
    for s in (-1, 1):
        p.poly([(16 + s * 11, 9), (16 + s * 4, 5.4), (16 + s * 9, 15), (16 + s * 5, 26), (16 + s * 11, 23)], 'C8DCF4')


@icon('position')
def star_key(p):
    pts = [(6, 26), (12, 20), (17, 15), (22, 10), (27, 12), (28, 6), (22, 4), (19, 7)]
    p.line(pts[:4] + [(27, 12), (28, 6), (22, 4), (22, 10)], CYAN, 1.7)
    p.line([(6, 26), (10, 30)], CYAN, 1.7)
    p.line([(10.6, 21.6), (14, 25)], CYAN, 1.7)
    for i, (x, y) in enumerate(((6, 26), (10, 30), (12, 20), (14.6, 25.6), (17, 15), (22, 10), (27.4, 12), (28, 5.6), (22, 4))):
        star(p, x, y, 3.8 if i in (0, 5) else 2.8, WHITE)


@icon('position')
def exchange(p):
    person(p, 7, 29, 20, CYAN)
    person(p, 25, 29, 20, VIOLET)
    p.arc(16, 13, 9, -.2, .2, WHITE, 2.2, 8)
    p.poly([(27.6, 11), (20.6, 9.6), (25.4, 4.8)], WHITE)
    p.arc(16, 18, 6, .32, .68, WHITE, 2.2, 8)
    p.poly([(9, 19), (14.4, 22), (9.6, 25.6)], WHITE)


@icon('position')
def same_place(p):
    person(p, 11, 29, 24, CYAN)
    person(p, 21, 29, 24, VIOLET)
    star(p, 16, 15, 11, WHITE, 8, .36)
    star(p, 16, 15, 6, 'FFE9A0', 8, .4)


@icon('position')
def lost(p):
    p.oval(16, 16, 13.4, fill=BRASS)
    p.oval(16, 16, 11, fill='F4ECD4')
    for i in range(8):
        a = math.tau * i / 8
        p.line([(16 + math.sin(a) * 8.6, 16 - math.cos(a) * 8.6), (16 + math.sin(a) * 10, 16 - math.cos(a) * 10)], INK, 1)
    p.poly([(16, 16), (23.6, 9.4), (18.2, 18)], RED)
    p.poly([(16, 16), (8.4, 22.6), (13.8, 14)], CYAN)
    p.arc(16, 16, 5.4, .3, .62, mix(CYAN, INK, .5), 1.2)
    p.text('?', 16, 16.4, INK, 12)


def steps(p, colour, pts):
    for i, (x, y) in enumerate(pts):
        s = 1 if i % 2 else -1
        p.oval(x, y, 2.3, 3.2, fill=colour)
        p.oval(x - s * .4, y + 4.6, 1.6, 1.8, fill=colour)


@icon('position')
def where_it_was(p):
    p.oval(18, 13, 9.6, fill='4A3418')
    p.arc(18, 13, 9.8, .02, .8, BRASS, 2.6)
    p.poly([(12.4, .6), (12.4, 9), (5.4, 5.6)], BRASS)
    p.line([(18, 7.6), (18, 13), (22, 15.4)], WHITE, 2)
    steps(p, 'F0C47A', ((20, 27), (12, 24), (4, 25)))


@icon('position')
def where_it_will_be(p):
    steps(p, '7CE4F4', ((5, 23), (10, 17), (15, 22)))
    ring(p, 23, 13, 7, WHITE, 1.8)
    person(p, 23, 20, 15, CYAN)
    for i in range(6):
        a = math.tau * i / 6
        star(p, 23 + math.sin(a) * 7.4, 13 - math.cos(a) * 7.4, 2.4, WHITE)
    arrow(p, [(3, 30), (24, 27)], CYAN, 1.8, 5)


@icon('position')
def where_its_mind_is(p):
    p.poly([(4, 30), (5, 24), (3, 17), (6, 9), (13, 6), (20, 9), (22, 16), (24, 20), (21, 21.6), (21, 26), (16, 26), (15, 30)], '3C4470')
    door(p, 8, 10, 16, 20, ROSE, DEEP, None, 0, arch, 1.2)
    p.line([(13, 14), (20, 7), (26, 7)], ROSE, 1.4)
    star(p, 26, 7, 5.4, WHITE, 8, .45)


# ================================================================== key 4: Replication

@icon('replication')
def record(p):
    book(p, 13, 21, 25, NIGHT)
    p.poly([(29, 3), (20, 9), (15.6, 18.4), (18.4, 17.4), (27.4, 11.4)], WHITE)
    p.line([(28, 4), (14.6, 20.6)], '9AA4C4', 1.2)
    p.line([(16.4, 18.4), (14.2, 21.4)], BRASS, 2)


@icon('replication')
def read_a_page(p):
    book(p, 16, 23, 28, NIGHT)
    rays(p, 16, 17, 5, 14, 5, BRIGHT, 1.8, -.16)
    page(p, 16, 11, 11, 13, 'FFF8E4', '8A7AB0', -.12)
    star(p, 16, 10.6, 3.6, VIOLET)


@icon('replication')
def copy_a_state(p):
    person(p, 10, 29, 25, '5A6490')
    person(p, 21, 29, 25, IVORY)
    for y in (9, 15, 21):
        p.line([(12.6, y), (18, y)], BRIGHT, 1.5)
    star(p, 27, 6, 3.6, WHITE)


def state(name):
    def keep(draw):
        def paint(p):
            draw(p)
            p.poly([(20, 32), (32, 20), (32, 32)], IVORY)              # the corner of the page it is on
            p.line([(20.6, 31), (31.4, 20.4)], 'B8A070', 1.2)
        icon('replication', 'state_' + name)(paint)
        return draw
    return keep


@state('blaze')
def _(p):
    p.box(10, 4, 22, 15, 'F0B030')
    for x in (12.4, 17.6):
        p.box(x, 8, x + 2.4, 10.4, INK)
    for x, y in ((5, 12), (25, 9), (10, 19), (18, 21), (27, 20)):
        p.box(x - 1.4, y, x + 1.4, y + 9, 'FFD860')
    flame(p, 15, 31, 9)


@state('enderman')
def _(p):
    p.box(6, 6, 26, 25, '16121E')
    for x in (8, 18.6):
        p.box(x, 13, x + 6, 16, 'D070F8')
        p.box(x + 2, 13, x + 4, 16, 'FFE8FF')
    for x, y in ((3, 4), (28, 9), (4, 24), (22, 29)):
        p.box(x - 1.2, y - 1.2, x + 1.2, y + 1.2, VIOLET)


@state('golem')
def _(p):
    p.box(8, 3, 24, 23, 'DAD2C4')
    p.box(13.6, 11, 18.4, 21, 'C0B4A2')
    for x in (9.6, 18.8):
        p.box(x, 9, x + 3.6, 11.4, 'A8242C')
    p.line([(23, 4), (20, 7), (22, 12)], '5A8A3C', 1.6)
    p.oval(7, 25, 3.4, fill=RED)
    p.oval(7, 25, 1.2, fill=BRIGHT)


@state('shulker')
def _(p):
    p.box(4, 3, 28, 14, '9A6C9C')
    p.box(4, 19, 28, 29, '8A5C8E')
    p.box(3, 12, 29, 15, '6E4672')
    p.box(3, 18, 29, 21, '6E4672')
    p.box(13, 14.4, 19, 18.6, 'F4E490')


@state('warden')
def _(p):
    p.box(8, 8, 24, 28, '14424C')
    for s in (-1, 1):
        p.poly([(16 + s * 8, 14), (16 + s * 14, 8), (16 + s * 12.6, 2), (16 + s * 9, 6), (16 + s * 7, 10)], '2C8C94')
    p.box(11, 20, 21, 25, 'D8ECC8')
    p.oval(16, 14.6, 3, fill='5CF0E0')


@state('spider')
def _(p):
    for s in (-1, 1):
        for i, (y0, y1) in enumerate(((12, 4), (15, 11), (18, 21), (20, 28))):
            p.line([(16, 16), (16 + s * 8, y0 - 3 + i), (16 + s * 13.6, y1)], '4A3A30', 1.9)
    p.oval(16, 16, 7, 6.4, fill='3A2C26')
    for x, y, r in ((13, 14, 1.6), (19, 14, 1.6), (14.6, 18, 1.1), (17.4, 18, 1.1)):
        p.oval(x, y, r, fill='F03838')


@state('phantom')
def _(p):
    for s in (-1, 1):
        p.poly([(16, 14), (16 + s * 8, 6), (16 + s * 14.6, 12), (16 + s * 12, 20), (16 + s * 8, 16), (16 + s * 4, 22)], '4C5C9C')
        p.line([(16, 14), (16 + s * 8, 7), (16 + s * 14, 12)], 'C8D0E4', 1.6)
    p.poly([(12.6, 12), (19.4, 12), (18, 27), (14, 27)], '5C6CAC')
    for x in (13.8, 18.2):
        p.oval(x, 14.6, 1.4, fill='A8F848')


@state('guardian')
def _(p):
    rays(p, 16, 16, 8, 14.6, 10, 'E08848', 2.2)
    p.oval(16, 16, 10, fill='5C9484')
    p.oval(16, 16, 5.4, fill=WHITE)
    p.oval(16, 16, 2.6, fill='A82838')


@state('mythical')
def _(p):
    star(p, 16, 15, 13.6, VIOLET, 8, .5)
    p.oval(16, 15, 6, fill=NIGHT)
    eye(p, 16, 15, 5.4, BRASS)


@icon('replication')
def replicate_a_power(p):
    star(p, 10.6, 12, 9.4, CYAN, 6, .5)
    star(p, 20.6, 20, 9.8, INK, 6, .55)
    star(p, 20.6, 20, 9, IVORY, 6, .5)
    page(p, 26, 6, 8, 9, 'FFF8E4', '8A7AB0', .2, 2)


@icon('replication')
def replicate_a_person(p):
    person(p, 9, 29, 25, '5A6490', SKIN)
    person(p, 22, 29, 25, IVORY, WHITE)
    for i in range(4):
        p.box(25 + i % 2 * 2.4, 6 + i * 4, 26.6 + i % 2 * 2.4, 7.6 + i * 4, IVORY)
    p.line([(13, 14), (18, 14)], BRIGHT, 1.6)


def framed(p, x0=3, y0=3, x1=29, y1=25):
    p.box(x0, y0, x1, y1, BRASS)
    p.box(x0 + 1, y0 + 1, x1 - 1, y1 - 1, '8A6424')
    p.picture(P + 'way_overworld', square(x0 + 2.4, y0 + 2.4, x1 - 2.4, y1 - 2.4))


@icon('replication')
def replicate_a_scene(p):
    framed(p)
    star(p, 26, 25, 5.4, WHITE)
    star(p, 5, 27, 3, IVORY)


@icon('replication')
def scene_go_there(p):
    framed(p, 11, 2, 30, 24)
    person(p, 7, 30, 20, IVORY)
    arrow(p, [(11, 27), (21, 18)], WHITE, 2.4, 6)


@icon('replication')
def scene_bring_here(p):
    framed(p, 3, 2, 29, 18)
    arrow(p, [(16, 13), (16, 30)], WHITE, 3.4, 8)
    for x in (6, 26):
        star(p, x, 25, 3.4, IVORY)


@icon('replication')
def replicate_yourself(p):
    person(p, 16, 25, 22, mix(IVORY, INK, .45))
    person(p, 8, 30, 24, IVORY, WHITE)
    person(p, 24, 30, 24, IVORY, WHITE)


@icon('replication')
def replicate_an_authority(p):
    p.poly([(4, 26), (3, 11), (9.4, 17), (16, 6), (22.6, 17), (29, 11), (28, 26)], BRASS)
    p.box(4, 24, 28, 29, BRIGHT)
    for x, y, c in ((3.4, 9, CYAN), (16, 4.6, WHITE), (28.6, 9, VIOLET)):
        star(p, x, y, 3.4, c)
    for i, c in enumerate((CYAN, ROSE, VIOLET)):
        p.oval(9 + i * 7, 26.5, 1.5, fill=c)


# ================================================================== key 5: Space

@icon('space')
def blink(p):
    person(p, 8, 28, 21, '6A54B0')
    p.poly([(16, 2), (18.4, 11), (16.4, 16), (19, 22), (16, 31), (13.6, 22), (15.4, 16), (13.4, 10)], WHITE)
    person(p, 25, 28, 21, 'C8B8FF', WHITE)


@icon('space')
def travelers_door(p):
    door(p, 8, 2, 27, 30, NIGHT, P + 'way_overworld', '2C3880', .55, gable, 2.2)
    p.line([(8, 30), (8, 9.6), (17.5, 2.4), (27, 9.6), (27, 30)], VIOLET, 1.2)


@icon('space')
def coordinate(p):
    p.oval(16, 27, 11, 3.4, fill='3A2E78')
    p.arc(16, 27, 11, 0, 1, VIOLET, 1.2, 3.4)
    p.poly([(14.4, 12), (17.6, 12), (16, 28)], STEEL)
    star(p, 16, 11, 10, VIOLET, core=WHITE)


@icon('space')
def invisible_hand(p):
    hand(p, 16, 17, 12, 'B49CFF')
    for x, y in ((11, 5), (15, 4), (19.4, 5), (4.6, 16), (16, 20)):
        star(p, x, y, 2.6, WHITE)


@icon('space')
def exile(p):
    door(p, 14, 2, 30, 30, DARKWOOD, P + 'way_storm', None, 0, arch, 2)
    p.oval(8, 9, 3.4, fill=SKIN)
    p.line([(10, 12), (15, 16)], RED, 4.4)
    p.line([(9, 13), (4, 17)], RED, 2)
    p.line([(15, 17), (20, 14)], NIGHT, 2.6)
    p.line([(15, 17), (18, 22)], NIGHT, 2.6)
    for y in (21, 25):
        p.line([(2, y), (8, y - 1)], 'B49CFF', 1.8)


for _n, _way, _frame, _shape in (('storm', 'way_storm', '7A7468', square), ('frozen_sea', 'way_ice', DARKWOOD, square), ('war', 'way_war', NIGHT, arch), ('darkness', 'way_nothing', '6A78C0', gable),
                                 ('meadow', 'way_meadow', '6C7060', arch), ('treasury', 'way_vault', BRASS, None)):
    def _exile(p, way=_way, frame=_frame, shape=_shape):
        if shape is None:
            p.oval(16, 16, 14, fill=frame)
            p.picture(P + way, [(16 + math.sin(math.tau * i / 24) * 11, 16 - math.cos(math.tau * i / 24) * 11) for i in range(24)])
            for i in range(8):
                a = math.tau * i / 8
                p.oval(16 + math.sin(a) * 12.6, 16 - math.cos(a) * 12.6, 1.1, fill=INK)
        else:
            door(p, 5, 1.6, 27, 30.4, frame, P + way, None, 0, shape, 2.8)
    icon('space', 'exile_' + _n)(_exile)


@icon('space')
def space_tearing(p):
    top = [(3, 26), (8, 16), (13, 15), (18, 8), (24, 8), (29, 4)]
    low = [(29, 4), (26, 13), (20, 16), (17, 22), (10, 23), (3, 26)]
    p.poly(top + low, VIOLET)
    p.poly([(5, 24.6), (9.4, 17.6), (14, 17), (19, 10), (24.4, 9.6), (27.4, 6), (24.6, 11.8), (19, 14.4), (15.6, 20.4), (9.6, 21.4)], DEEP)
    for x, y in ((13, 19), (21, 12)):
        star(p, x, y, 2.4, WHITE)
    for a, b in (((9, 9), (12, 5)), ((22, 27), (25, 22)), ((4, 14), (2, 9))):
        p.line([a, b], 'B49CFF', 1.6)


@icon('space')
def wander(p):
    door(p, 2, 8, 12, 28, '7A2C1C', P + 'way_nether', None, 0, gable, 1.4)
    door(p, 20, 8, 30, 28, 'D8D49A', P + 'way_end', None, 0, gable, 1.4)
    door(p, 9, 2, 23, 30, VIOLET, P + 'way_overworld', None, 0, gable, 1.8)


for _n, _frame, _shape in (('nether', '8A2C1C', square), ('end', 'DCD8A0', square), ('overworld', WOOD, arch), ('astral', '4458B8', gable), ('mirror', SILVER, arch), ('underworld', 'D8D4C4', gable),
                           ('dream', 'F8DCEC', arch), ('cosmos', '2C2458', None), ('higher', 'A8E8E8', square)):
    def _wander(p, n=_n, frame=_frame, shape=_shape):
        if shape is None:
            p.oval(16, 16, 14.4, fill=frame)
            p.picture(P + 'way_' + n, [(16 + math.sin(math.tau * i / 24) * 12.4, 16 - math.cos(math.tau * i / 24) * 12.4) for i in range(24)])
        else:
            door(p, 5, 1.6, 27, 30.4, frame, P + 'way_' + n, None, 0, shape, 2.4)
    icon('space', 'wander_' + _n)(_wander)


@icon('space')
def make_them_wander(p):
    door(p, 14, 2, 30, 30, VIOLET, P + 'way_cosmos', None, 0, arch, 2)
    for x, y, c in ((5, 29, 'D06060'), (10, 25, 'D09050'), (15, 29, '70A860')):
        person(p, x, y, 15, c)
    arrow(p, [(3, 9), (15, 8)], WHITE, 2.2, 5)


@icon('space')
def nine_planets(p):
    p.arc(16, 16, 13.6, 0, 1, mix(VIOLET, INK, .2), 1.2, 9)
    p.oval(16, 16, 4.4, fill='F0C050')
    p.arc(16, 16, 7.4, 0, 1, 'FFF0C0', 1.2, 2.4)
    for i, c in enumerate(('E87830', 'E4BC78', '54A4DC', 'E48CB4', '78A860', 'D0ECF8', '8E6BFF', '3A48A0')):
        a = math.tau * i / 8 + .2
        p.oval(16 + math.sin(a) * 13, 16 - math.cos(a) * 9.4, 2.7, fill=c)


@icon('space')
def collapse(p):
    p.oval(16, 16, 9, fill=DEEP)
    p.arc(16, 16, 9, 0, 1, VIOLET, 1.8)
    star(p, 16, 16, 4, WHITE)
    for i in range(4):
        a = math.tau * (i / 4 + .125)
        s, c = math.sin(a), -math.cos(a)
        arrow(p, [(16 + s * 19, 16 + c * 19), (16 + s * 8, 16 + c * 8)], 'B49CFF', 2.4, 5.6)


@icon('space')
def another_world(p):
    p.oval(16, 17, 13, fill='1C1850')
    p.picture(P + 'way_astral', [(16 + math.sin(math.tau * i / 24) * 11.4, 17 - math.cos(math.tau * i / 24) * 11.4) for i in range(24)])
    p.arc(16, 17, 12.6, 0, 1, VIOLET, 1.8)
    door(p, 12, 14, 20, 28, BRASS, WHITE, None, 0, gable, 1.3)
    for x, y in ((5, 5), (27, 5)):
        star(p, x, y, 3.4, WHITE)


def rule(name, struck=True):
    def keep(draw):
        def paint(p):
            p.oval(16, 16, 14.4, fill='241C5C')
            p.arc(16, 16, 13.6, 0, 1, VIOLET, 2)
            draw(p)
            if struck:
                p.line([(7, 25), (25, 7)], INK, 3.4)
                p.line([(7, 25), (25, 7)], RED, 2)
        icon('space', 'rule_' + name)(paint)
        return draw
    return keep


@rule('no_way_out')
def _(p):
    door(p, 10.6, 6.6, 21.4, 25, BRASS, WOOD, WOOD, 0, gable, 1.5)


@rule('no_distance')
def _(p):
    arrow(p, [(16, 16), (6, 16)], WHITE, 2.4, 5)
    arrow(p, [(16, 16), (26, 16)], WHITE, 2.4, 5)


@rule('no_names')
def _(p):
    p.poly([(5.6, 16), (9, 11), (26, 11), (26, 21), (9, 21)], IVORY)
    for y in (14.4, 17.6):
        p.line([(12, y), (23, y)], '6A5A8A', 1.3)


@rule('no_ground')
def _(p):
    for x in (6, 13, 20):
        p.box(x, 21 + (x % 2) * 2, x + 5.4, 24 + (x % 2) * 2, '9A7A54')
    arrow(p, [(16, 6), (16, 19)], WHITE, 3, 6)


@rule('no_healing')
def _(p):
    for s in (-1, 1):
        p.oval(16 + s * 3.6, 12.6, 4.4, fill='F05060')
    p.poly([(8, 14.6), (24, 14.6), (16, 24.6)], 'F05060')


@rule('no_second_time', False)
def _(p):
    p.arc(16, 16, 7, .08, .86, WHITE, 2.4)
    p.poly([(9, 7), (15.6, 8), (10.6, 13)], WHITE)
    p.text('1', 16.2, 16.4, BRIGHT, 10)


@rule('no_light')
def _(p):
    p.oval(16, 16, 4.6, fill='FFE070')
    rays(p, 16, 16, 6.8, 10, 8, 'FFE070', 1.8)


@rule('no_weapon')
def _(p):
    p.poly([(16, 5), (18.4, 8), (18.4, 19), (13.6, 19), (13.6, 8)], STEEL)
    p.line([(10.6, 20), (21.4, 20)], BRASS, 2.4)
    p.line([(16, 21), (16, 26)], DARKWOOD, 2.6)


@rule('no_hurry')
def _(p):
    for y in (6.8, 25.2):
        p.line([(10, y), (22, y)], BRASS, 2.2)
    p.poly([(11, 8), (21, 8), (16, 16)], 'CFE8F8')
    p.poly([(16, 16), (21, 24), (11, 24)], 'E8C878')


@rule('no_end', False)
def _(p):
    for s in (-1, 1):
        p.arc(16 + s * 4.7, 16, 4.4, 0, 1, WHITE if s > 0 else 'C8B8FF', 2.6)


@icon('space')
def everywhere(p):
    for x, y, h, c in ((5, 13, 11, '6A54B0'), (27, 13, 11, '6A54B0'), (6, 30, 14, '9A82E8'), (26, 30, 14, '9A82E8'), (16, 27, 22, WHITE)):
        person(p, x, y, h, c, arms='out')
    star(p, 16, 4, 4, VIOLET)


# ================================================================== key 6: Concealment, Conceptualization

def shut_eye(p, x, y, r, fill, width=2.4):
    p.arc(x, y - r * .5, r, .3, .7, fill, width, r * .9)
    for i in range(5):
        a = math.tau * (.34 + .08 * i)
        p.line([(x + math.sin(a) * r, y - r * .5 - math.cos(a) * r * .9), (x + math.sin(a) * r * 1.42, y - r * .5 - math.cos(a) * r * 1.34)], fill, width * .8)


@icon('concealment')
def conceal_a_place(p):
    p.poly([(5, 18), (16, 9), (27, 18)], mix(RED, NIGHT, .5))
    p.box(8, 17, 24, 27, mix('D8C49A', NIGHT, .5))
    p.arc(16, 28, 14.4, -.25, .25, '9A9CF4', 2, 25)
    p.line([(1.6, 28), (30.4, 28)], '9A9CF4', 2)
    shut_eye(p, 16, 21, 6.4, WHITE, 1.8)


@icon('concealment')
def concealed_room(p):
    for x, y in ((3, 3), (11, 3), (19, 3), (3, 9), (15, 9), (23, 9)):
        p.box(x, y, x + 7, y + 5, '5A5C74')
    door(p, 8, 6, 24, 24, INDIGO, P + 'way_dream', None, 0, arch, 1.8)
    for x, y in ((7, 27), (13, 28), (19, 26.6), (25, 28.4)):
        star(p, x, y, 2.6, '9A9CF4')


@icon('concealment')
def keep_a_secret(p):
    p.oval(16, 9, 6.6, fill=SKIN)
    p.poly([(5, 31), (7, 19), (25, 19), (27, 31)], NIGHT)
    p.line([(16, 12), (16, 21)], mix(SKIN, WHITE, .3), 2.6)
    p.line([(16, 20), (20, 26)], INDIGO, 4.4)
    p.arc(12.6, 7, 1.8, .32, .68, INK, 1.1)
    p.arc(19.4, 7, 1.8, .32, .68, INK, 1.1)
    star(p, 27, 6, 4, '9A9CF4')


@icon('concealment')
def strike_out_a_name(p):
    p.poly([(2, 16), (7, 8.6), (30, 8.6), (30, 23.4), (7, 23.4)], IVORY)
    p.oval(7.4, 16, 1.5, fill=INK)
    for i, h in enumerate((3, 4.4, 3.4, 4.6, 3)):
        p.line([(12 + i * 3.6, 16 - h * .8), (12.8 + i * 3.6, 16 + h * .8)], '6A5A8A', 1.6)
    p.line([(4, 24), (29, 7)], INK, 3.4)
    p.line([(4, 24), (29, 7)], INDIGO, 1.6)


@icon('concealment')
def transfiguration(p):
    p.poly([(16, 4), (16, 30), (9, 30), (10, 20), (6, 18), (9, 9)], SKIN)
    p.poly([(16, 4), (16, 30), (23, 30), (22, 20), (26, 18), (23, 9)], '6E8A5C')
    p.oval(12.4, 12, 1.4, fill=INK)
    p.box(18, 10.6, 21, 13.6, 'D83030')
    p.line([(16, 2), (16, 31)], WHITE, 1.8)
    for s in (-1, 1):
        p.poly([(16 + s * 14.4, 5), (16 + s * 10.6, 7), (16 + s * 10.6, 27), (16 + s * 14.4, 30)], '2C3880')


def worm(p, pts, r, fill='B8C8FF', band=BRASS):
    n = 22
    line = []
    for i in range(n):
        t = i / (n - 1) * (len(pts) - 1)
        k = min(int(t), len(pts) - 2)
        u = t - k
        u = u * u * (3 - 2 * u)
        line.append((pts[k][0] + (pts[k + 1][0] - pts[k][0]) * u, pts[k][1] + (pts[k + 1][1] - pts[k][1]) * u))
    for i, (x, y) in enumerate(line):
        p.oval(x, y, r * (.5 + .6 * math.sin(math.pi * min(1, .15 + i / n * .85))), fill=band if i % 4 == 2 else fill)
    p.oval(*line[0], r * .9, fill=WHITE)


@icon('concealment')
def star_charm(p):
    p.arc(16, 8, 7, -.36, .36, SILVER, 1.6)
    star(p, 16, 11.6, 4, BRIGHT)
    p.oval(16, 22, 8.4, fill='30407C')
    p.arc(16, 22, 8.4, 0, 1, 'BFD8F0', 1.4)
    worm(p, [(12, 25), (16, 19), (20, 21), (17, 26)], 1.9, WHITE)


@icon('concealment')
def mythical_form(p):
    for s in (-1, 1):
        for i in range(3):
            x0, y0 = 16 + s * (8.4 + i * 1.6), 4 + i * 8
            door(p, x0 - 3, y0, x0 + 3, y0 + 10, BRASS, NIGHT, None, 0, gable, .9)
    p.poly([(9, 31), (12, 13), (20, 13), (23, 31)], NIGHT)
    p.oval(16, 9.4, 4.4, fill=STAR)
    star(p, 16, 9.4, 5, WHITE)
    star(p, 16, 21, 4, BRIGHT)


@icon('conceptualization')
def turn_into_a_toy(p):
    p.box(10, 4, 20, 12, 'F0D8B0')
    p.oval(12.8, 8, 1, fill=INK)
    p.oval(17.4, 8, 1, fill=INK)
    p.box(9, 12, 21, 22, 'D84848')
    p.box(6, 12.4, 9, 20, '4880D0')
    p.box(21, 12.4, 24, 20, '4880D0')
    p.box(10, 22, 14.4, 29, '4880D0')
    p.box(15.6, 22, 20, 29, '4880D0')
    p.line([(22, 25), (25.6, 25)], BRASS, 1.8)
    for y in (22.6, 27.4):
        ring(p, 27.4, y, 2, BRASS, 1.5)


@icon('conceptualization')
def snow_globe(p):
    p.oval(16, 13, 12, fill='7CA8D8')
    p.oval(16, 13, 10.4, fill='A8D0F0')
    p.poly([(6, 17), (12, 14.6), (20, 16.4), (26, 17), (22, 22), (10, 22)], WHITE)
    p.poly([(11, 13), (15, 9), (19, 13)], RED)
    p.box(12, 13, 18, 17, 'E8D0A0')
    p.poly([(7, 28), (9.6, 23), (22.4, 23), (25, 28), (25, 30), (7, 30)], DARKWOOD)
    for x, y in ((9, 9), (21, 7), (23, 13), (15, 5)):
        p.oval(x, y, 1, fill=WHITE)


@icon('conceptualization')
def symbolization(p):
    person(p, 9, 30, 24, mix(ROSE, NIGHT, .55))
    arrow(p, [(12, 14), (19, 14)], WHITE, 2, 5)
    star(p, 25, 6, 4, BRIGHT)
    keyhole(p, 25, 15.6, 8, ROSE)
    p.arc(25, 26, 3.4, 0, 1, VIOLET, 1.8)


@icon('conceptualization')
def symbol_wandering(p):
    for i, w in enumerate(('nether', 'end', 'overworld')):
        x, y = 3 + i * 7.6, 13 - i * 5.4
        door(p, x, y, x + 11, y + 18, (BRASS, ROSE, BRASS)[i], P + 'way_' + w, None, 0, gable, 1.3)


@icon('conceptualization')
def symbol_passage(p):
    for k, c in ((0, ROSE), (math.pi, VIOLET)):
        p.line([(16 + math.sin(t * .1 * math.tau * .9 + k) * 7.4, 2 + t * 2.8) for t in range(11)], c, 3.6)
    for x, y in ((16, 5), (16, 16), (16, 27), (27, 9), (5, 22)):
        star(p, x, y, 3, WHITE)


@icon('conceptualization')
def symbol_key(p):
    key(p, 10, 8, 23, 28, BRIGHT, ROSE, 1.35)
    keyhole(p, 26, 8, 8, ROSE)


@icon('conceptualization')
def symbol_door(p):
    door(p, 6, 2, 26, 30, ROSE, NIGHT, NIGHT, 0, gable, 2.2, star_=WHITE)
    for x, y in ((3, 6), (29, 6)):
        star(p, x, y, 2.8, WHITE)


def constellation(p, pts, lines, fill, r=3.2):
    for a, b in lines:
        p.line([pts[a], pts[b]], fill, 1.4)
    for x, y in pts:
        star(p, x, y, r, WHITE, thin=.38)


@icon('conceptualization')
def conceptualize(p):
    p.oval(16, 16, 14, fill='2C1C48')
    constellation(p, [(6, 13), (12, 6), (17, 15), (26, 8), (22, 24), (10, 25)], ((0, 1), (1, 2), (2, 3), (2, 4), (4, 5), (5, 0)), ROSE, 4)


@icon('conceptualization')
def conceptualize_yourself(p):
    person(p, 16, 29, 23, mix(ROSE, NIGHT, .35), ROSE)
    constellation(p, [(6, 29), (5, 15), (9, 6), (16, 2.6), (23, 6), (27, 15), (26, 29)], ((0, 1), (1, 2), (2, 3), (3, 4), (4, 5), (5, 6)), ROSE, 3)


@icon('conceptualization')
def conceptualize_them(p):
    pts = [(16, 5), (16, 12), (7, 14), (25, 14), (16, 20), (10, 29), (22, 29)]
    for a, b in ((0, 1), (1, 2), (1, 3), (1, 4), (4, 5), (4, 6)):
        (x0, y0), (x1, y1) = pts[a], pts[b]
        p.line([(x0, y0), (x0 + (x1 - x0) * .32, y0 + (y1 - y0) * .32)], ROSE, 1.5)
        p.line([(x1, y1), (x1 + (x0 - x1) * .32, y1 + (y0 - y1) * .32)], ROSE, 1.5)
    for x, y in pts:
        star(p, x, y, 3.4, WHITE)
    p.line([(4, 24), (28, 8)], RED, 1.6)


# ================================================================== key 7: Seals

@icon('seals')
def spatial_cage(p):
    p.box(3, 5, 29, 27, '20223A')
    person(p, 16, 26, 17, mix(SILVER, NIGHT, .4))
    for x in (4, 10, 16, 22, 28):
        p.line([(x, 3), (x, 29)], SILVER, 1.9)
    for y in (5, 27):
        p.line([(3, y), (29, y)], '7C8CA8', 2.4)


@icon('seals')
def starlight_seal(p):
    p.poly([(16, 1.6), (22, 13), (22, 18), (16, 23), (10, 18), (10, 13)], 'C8D8FF')
    star(p, 16, 14, 7, WHITE)
    door(p, 10, 19, 22, 31, SILVER, NIGHT, NIGHT, 0, gable, 1.3)


def sealed(name):
    def keep(draw):
        def paint(p):
            draw(p)
            padlock(p, 24.6, 25, 9.6, SILVER)
        icon('seals', 'seal_' + name)(paint)
        return draw
    return keep


@sealed('sight')
def _(p):
    eye(p, 14, 13, 12, '5C8CD0')
    p.line([(3, 21), (25, 4)], INK, 2.2)


@sealed('hearing')
def _(p):
    p.poly([(8, 26), (4, 17), (4, 9), (9, 3), (17, 3), (22, 9), (20, 16), (15, 19), (14, 25), (11, 28)], SKIN)
    p.arc(13, 10.6, 5, .68, 1.3, '9A6448', 2)
    p.line([(13, 11), (11.6, 15), (13, 18)], '9A6448', 2)


@sealed('voice')
def _(p):
    p.poly([(2, 12), (9, 6), (14, 8.4), (19, 6), (26, 12), (14, 15)], 'D85868')
    p.poly([(2, 12), (14, 13.6), (26, 12), (20, 20), (14, 22), (8, 20)], 'B83C50')
    p.line([(3.4, 12.4), (14, 13.6), (24.6, 12.4)], INK, 1.5)
    for x in (8, 14, 20):
        p.line([(x, 9), (x, 18)], STAR, 1.3)


@sealed('hands')
def _(p):
    hand(p, 13, 14, 10, SKIN)
    p.line([(6, 25), (19, 25)], SILVER, 3.6)


@sealed('feet')
def _(p):
    p.poly([(8, 2), (17, 2), (17, 18), (27, 21), (28, 26), (8, 26)], DARKWOOD)
    p.box(7, 25, 28, 28, INK)
    p.line([(6.4, 13), (18.4, 13)], SILVER, 3.4)


@sealed('wounds')
def _(p):
    for s in (-1, 1):
        p.oval(14 + s * 5.4, 10.4, 6.2, fill='D03848')
    p.poly([(3, 13), (25, 13), (14, 27)], 'D03848')
    p.line([(9, 7), (15, 12), (11, 16), (16, 22)], '701828', 2)
    for x, y in ((10, 11), (15, 15)):
        p.line([(x - 2.4, y + 1.4), (x + 2.6, y - 1.6)], STAR, 1.4)


@sealed('soul')
def _(p):
    flame(p, 14, 28, 26, '3CA8C8', 'C8F8FF')
    p.oval(11.6, 20, 1.5, fill=INK)
    p.oval(16.6, 20, 1.5, fill=INK)


@icon('seals')
def labyrinth(p):
    p.box(2, 2, 30, 30, '1C2040')
    for r, g in ((12.6, 0), (8.4, 2), (4.2, 1)):
        c = [(16 - r, 16 - r), (16 + r, 16 - r), (16 + r, 16 + r), (16 - r, 16 + r)]
        for i in range(4):
            a, b = c[i], c[(i + 1) % 4]
            if i == g:
                m = lambda t: (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t)
                p.line([a, m(.32)], SILVER, 1.9)
                p.line([m(.7), b], SILVER, 1.9)
            else:
                p.line([a, b], SILVER, 1.9)
    star(p, 16, 16, 3.4, BRIGHT)


@icon('seals')
def starry_sky(p):
    p.poly([(16 + math.cos(math.pi * i / 20) * 14, 26 - math.sin(math.pi * i / 20) * 23) for i in range(21)], NIGHT)
    p.arc(16, 26, 14, -.25, .25, SILVER, 1.8, 23)
    p.line([(2, 27), (30, 27)], SILVER, 2.6)
    pts = [(8, 18), (13, 11), (20, 13), (24, 20)]
    p.line(pts, '7C8CC8', 1.1)
    for x, y in pts + [(16, 20), (17, 6)]:
        star(p, x, y, 3, WHITE)


@icon('seals')
def seal_away(p):
    pts = [(16 + math.sin(math.tau * i / 12) * 12, 16 - math.cos(math.tau * i / 12) * 12) for i in range(13)]
    chain(p, pts, SILVER, 2.4, 1.5)
    padlock(p, 16, 17, 12.6, BRASS)


def away(name):
    def keep(draw):
        def paint(p):
            draw(p)
            pts = [(16 + math.sin(math.tau * i / 12) * 13, 16 - math.cos(math.tau * i / 12) * 13) for i in range(13)]
            chain(p, pts, SILVER, 2.3, 1.4)
            padlock(p, 16, 26, 8.4, SILVER)
        icon('seals', name)(paint)
        return draw
    return keep


@away('away_ability')
def _(p):
    star(p, 16, 14.6, 9, BRIGHT, 6, .5)
    p.oval(16, 14.6, 2.6, fill=WHITE)


@away('away_possibility')
def _(p):
    p.line([(16, 21), (16, 14)], STAR, 2.2)
    p.line([(8.6, 8), (16, 14), (23.4, 8)], STAR, 2.2)
    for x in (8.6, 23.4):
        star(p, x, 8, 3.4, WHITE)


@away('away_connection')
def _(p):
    for s in (-1, 1):
        p.arc(16 + s * 4.6, 14, 4, 0, 1, STAR if s < 0 else ROSE, 2.2)
    p.line([(13, 14), (19, 14)], WHITE, 1.8)


@away('away_convergence')
def _(p):
    for i, c in enumerate((BRASS, CYAN, IVORY, VIOLET, ROSE)):
        a = math.tau * i / 5
        arrow(p, [(16 + math.sin(a) * 10, 14.4 - math.cos(a) * 10), (16 + math.sin(a) * 3, 14.4 - math.cos(a) * 3)], c, 1.8, 4)
    p.oval(16, 14.4, 2.2, fill=WHITE)


@away('law_fire')
def _(p):
    flame(p, 16, 23, 18)


@away('law_falling')
def _(p):
    p.box(12.4, 6, 19.6, 13, '9A8A78')
    arrow(p, [(16, 14), (16, 22)], STAR, 2.4, 5)


@away('law_healing')
def _(p):
    p.box(13.6, 7, 18.4, 21, 'F05060')
    p.box(9, 11.6, 23, 16.4, 'F05060')


@away('law_explosions')
def _(p):
    star(p, 16, 14.4, 10, 'F07020', 9, .6)
    star(p, 16, 14.4, 6, 'FFD860', 9, .6, .05)


@away('law_flight')
def _(p):
    for s in (-1, 1):
        p.poly([(16, 17), (16 + s * 3, 9), (16 + s * 10, 7), (16 + s * 8.6, 12), (16 + s * 7, 15), (16 + s * 4, 18)], WHITE)


@away('law_daylight')
def _(p):
    p.oval(16, 14.4, 4.6, fill='FFD84A')
    rays(p, 16, 14.4, 6.4, 9.4, 8, 'FFD84A', 1.7)


@icon('seals')
def dark_sphere(p):
    p.arc(16, 15, 13.4, .1, .4, '7C8CC8', 1.4, 5)
    p.oval(16, 15, 9.4, fill='08080E')
    p.arc(16, 15, 10, 0, 1, '4A4E78', 1.2)
    p.arc(16, 15, 14, .22, .78, SILVER, 1.8, 4.6)
    p.oval(12.4, 11, 1.6, fill='54587C')
    for x, y in ((4, 5), (28, 6), (6, 27), (26, 27)):
        star(p, x, y, 2.6, WHITE)


# ================================================================== the authorities: their signs, for lists, the guide and the locks

def sign(p, which, colour, x=16, y=16, k=1.0):
    if which == 'door':
        keyhole(p, x, y, 24 * k, colour)
    elif which == 'position':
        star(p, x, y, 14 * k, colour, thin=.27)
    elif which == 'replication':
        for s in (-1, 1):
            p.poly([(x + s * .8 * k, y - 8 * k), (x + s * 6 * k, y - 11 * k), (x + s * 13 * k, y - 8.6 * k), (x + s * 13 * k, y + 7 * k), (x + s * 6 * k, y + 5 * k), (x + s * .8 * k, y + 8.6 * k)], colour)
        p.line([(x - 13 * k, y + 10 * k), (x, y + 11.4 * k), (x + 13 * k, y + 10 * k)], colour, 1.8 * k)
    elif which == 'space':
        p.poly([(x + 7 * k, y - 14 * k), (x - 5 * k, y - 3 * k), (x + 1 * k, y - 1 * k), (x - 8 * k, y + 14 * k), (x + 5.6 * k, y + 2.4 * k), (x - .4 * k, y + .4 * k)], colour)
    elif which == 'concealment':
        shut_eye(p, x, y + 1.4 * k, 11.4 * k, colour, 3.2 * k)
    elif which == 'conceptualization':
        pts = [(x + a * k, y + b * k) for a, b in ((-11, -3), (-4, -11), (3, -2), (11, -8), (7, 9), (-6, 10))]
        for a, b in ((0, 1), (1, 2), (2, 3), (2, 4), (4, 5), (5, 0)):
            p.line([pts[a], pts[b]], mix(colour, INK, .25), 1.5 * k)
        for i, (a, b) in enumerate(pts):
            star(p, a, b, (4.4 if i % 2 else 3.8) * k, mix(colour, WHITE, .45), thin=.42)
    else:
        n = 8
        chain(p, [(x + math.sin(math.tau * (i + .5) / n) * 10.4 * k, y - math.cos(math.tau * (i + .5) / n) * 10.4 * k) for i in range(n + 1)], colour, 2.5 * k, 1.7 * k)


SIGNS = (('door', BRASS), ('position', CYAN), ('replication', IVORY), ('space', VIOLET), ('concealment', INDIGO), ('conceptualization', ROSE), ('seals', SILVER))

for _n, _c in SIGNS:
    icon(_c, 'authority_' + _n)(lambda p, n=_n, c=_c: sign(p, n, c))

    def _permission(p, n=_n, c=_c):                                    # its seal of starlight: the sign on a star within a ring
        p.oval(16, 16, 14.4, fill=mix(c, '0A0A18', .78))
        ring(p, 16, 16, 13.6, c, 2)
        star(p, 16, 16, 13, mix(c, INK, .45), 8, .6)
        sign(p, n, mix(c, WHITE, .35), 16, 16, .62)
    icon(_c, 'permission_' + _n)(_permission)

# ---- the seven stars over the hotbar: dark, pale, bright (9x9, one picture for each state)
for _n, _c in SIGNS:
    for _s, _state in enumerate(('dark', 'pale', 'bright')):
        def _star(p, c=_c, s=_s):
            if s == 2:
                star(p, 5.5, 5.5, 3.6, mix(c, WHITE, .1), 4, .5, .125)
            star(p, 5.5, 5.5, (4, 4.6, 5.4)[s], (mix(c, '14141E', .78), mix(c, '3A3A48', .35), mix(c, WHITE, .72))[s], thin=.38)
        icons.icon(_c, f'star_{_n}_{_state}', 11, 'door_pathway')(_star)


# ---- marks on the screen (textures/gui/door_pathway)

@icons.icon(CYAN, 'premonition', 32, 'door_pathway')
def _(p):
    star(p, 16, 16, 15, CYAN, thin=.2)
    star(p, 16, 16, 8, WHITE, 4, .4, .125)
    star(p, 16, 16, 12, WHITE, thin=.16)


@icons.icon(ROSE, 'audience', 16, 'door_pathway')
def _(p):
    for x in (4.6, 11.4):
        p.poly([(x - 1.6, 2), (x + 1.6, 2), (x + 3, 13), (x - 3, 13)], RED)
        p.box(x - 3, 11.6, x + 3, 14, BRIGHT)
        p.box(x - 1.8, 1.4, x + 1.8, 3.4, BRIGHT)
    p.line([(6, 7), (10, 7)], BRASS, 2)


@icons.icon(IVORY, 'book', 16, 'door_pathway')
def _(p):
    book(p, 8, 8, 14.4, '2C3880', lines=False)
    star(p, 11.4, 7.6, 2, VIOLET)


for _n, _c in (('white', 'F6F4EE'), ('yellow', 'F0D070'), ('brown', 'A8784A'), ('black', '2A2438')):
    icons.icon(IVORY, 'page_' + _n, 16, 'door_pathway')(lambda p, c=_c: page(p, 8, 8, 10, 13, c, mix(c, INK if c != '2A2438' else VIOLET, .6), .06, 3))


@icons.icon(CYAN, 'page_corner', 16, 'door_pathway')
def _(p):
    """Which reading of a page is left: a turned-down corner."""
    p.poly([(2, 2), (14, 2), (14, 14)], IVORY)
    p.poly([(2, 2), (8, 3.6), (14, 14)], mix(IVORY, INK, .3))


@icons.icon(VIOLET, 'coordinate_star', 16, 'door_pathway')
def _(p):
    star(p, 8, 8, 7.4, VIOLET, core=WHITE)


@icons.icon(BRASS, 'standing_door', 16, 'door_pathway')
def _(p):
    door(p, 3, 1, 13, 15, BRASS, NIGHT, NIGHT, 0, gable, 1.3, star_=STAR)


@icons.icon('9FB8FF', 'worm', 16, 'door_pathway')
def _(p):
    worm(p, [(3, 12), (6, 5), (10, 10), (13, 4)], 2.2)


@icons.icon(INDIGO, 'hidden', 16, 'door_pathway')
def _(p):
    shut_eye(p, 8, 8, 5, '9A9CF4', 1.8)


@icons.icon(SILVER, 'seal', 16, 'door_pathway')
def _(p):
    padlock(p, 8, 8.6, 9.6, SILVER)


# ================================================================== the Pathway itself

@icons.icon(BRASS, 'door_pathway', 16, 'pathway_icons')
def _(p):
    """A Door of night in a brass frame, one star in it, light at its foot."""
    door(p, 2.4, .8, 13.6, 15.2, BRASS, NIGHT, None, 0, arch, 1.8)
    star(p, 8, 7.4, 4.6, WHITE, thin=.36)
    p.box(4.2, 13.4, 11.8, 15.2, STAR)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--sheet', help='a page with all of them')
    parser.add_argument('--no-write', action='store_true')
    args = parser.parse_args()
    if not args.no_write:
        print(icons.write(), 'icons')
    if args.sheet:
        icons.sheet(args.sheet, 14, 3, 'Door pathway, icons')
