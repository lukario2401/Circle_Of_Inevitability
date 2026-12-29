"""The wheel icons of the Black Emperor Pathway (32x32) and its Pathway icon (16x16). A new ability: one drawing function, named after its key.

    python3 tools/model_gen/black_emperor_icons.py
"""
import math

from patriarch_icons import ASSETS, Pen, save

GOLD, BRIGHT, INK, PAPER = (156, 122, 46), (226, 188, 92), (24, 20, 28), (236, 226, 200)
STONE, WINE, SKIN, STEEL, RED = (92, 88, 100), (112, 24, 40), (222, 176, 142), (176, 182, 196), (196, 52, 44)
ICONS = {}


def icon(draw):
    ICONS[draw.__name__] = draw
    return draw


def crown(p, x, y, r, fill=GOLD):
    p.poly([(x - r, y + r * .6), (x - r, y - r * .5), (x - r * .5, y), (x, y - r * .9), (x + r * .5, y), (x + r, y - r * .5), (x + r, y + r * .6)], fill, INK, 1.2)


def fist(p, x, y, r):
    p.poly([(x - r, y - r * .5), (x + r * .8, y - r * .6), (x + r, y + r * .3), (x + r * .6, y + r * .8), (x - r * .7, y + r * .8), (x - r, y + r * .3)], SKIN, INK)
    for i in range(4):
        p.oval(x - r * .7 + i * r * .47, y - r * .5, r * .25, r * .42, SKIN, INK, 1)


def coin(p, x, y, r):
    p.oval(x, y, r, fill=BRIGHT, outline=INK)
    crown(p, x, y, r * .5, GOLD)


@icon
def cross_examine(p):
    p.poly([(5, 4), (21, 4), (21, 25), (5, 25)], PAPER, INK)
    for y in (9, 13, 17, 21):
        p.line([(8, y), (18, y)], STONE, 1)
    p.line([(22, 22), (29, 29)], GOLD, 3.4)
    p.oval(18, 17, 7, fill=(205, 222, 236), outline=GOLD, width=2.2)
    p.poly([(16, 14), (20, 14), (20, 18), (16, 18)], INK, None)


@icon
def objection(p):
    pts = []
    for i in range(20):
        a, r = math.tau * i / 20, 15 if i % 2 else 10.5
        pts.append((16 + math.cos(a) * r, 16 + math.sin(a) * r * .9))
    p.poly(pts, PAPER, INK)
    p.poly([(14, 7), (19, 7), (17.8, 18), (15.2, 18)], RED, INK, 1)
    p.oval(16.5, 22, 2.3, fill=RED, outline=INK, width=1)


@icon
def precedent(p):
    p.poly([(2, 9), (15, 12), (15, 28), (2, 25)], PAPER, INK)
    p.poly([(30, 9), (17, 12), (17, 28), (30, 25)], PAPER, INK)
    p.line([(16, 12), (16, 28)], WINE, 2.4)
    fist(p, 16, 11, 8)


@icon
def after_you(p):
    p.oval(9, 8, 4, fill=SKIN, outline=INK)
    p.poly([(5, 13), (13, 13), (15, 28), (3, 28)], INK, GOLD, 1)
    p.line([(12, 15), (22, 18)], SKIN, 3)
    p.poly([(21, 13), (30, 18), (21, 23)], BRIGHT, INK)


@icon
def reasonable_doubt(p):
    p.oval(16, 9, 6, fill=STONE, outline=INK)
    p.poly([(7, 28), (10, 16), (22, 16), (25, 28)], STONE, INK)
    p.line([(13, 11), (13, 7), (16, 5), (19, 7), (19, 10), (16, 13), (16, 17)], BRIGHT, 2.6)
    p.oval(16, 22, 1.8, fill=BRIGHT, outline=INK, width=.6)


@icon
def head_on(p):
    for y in (8, 16, 24):
        p.line([(2, y), (12, y)], STEEL, 2)
    p.poly([(12, 5), (29, 16), (12, 27), (17, 16)], WINE, INK)
    crown(p, 19, 15.5, 4)


@icon
def thrown_out(p):
    p.line([(4, 27), (10, 13), (19, 8)], STEEL, 1.8)
    p.oval(23, 8, 3.6, fill=SKIN, outline=INK)
    p.line([(20, 11), (14, 15)], WINE, 4.5)
    p.line([(20, 12), (24, 18)], SKIN, 2.4)
    p.line([(14, 15), (9, 11)], INK, 2.4)
    fist(p, 8, 25, 5)


@icon
def break_it_down(p):
    p.poly([(6, 5), (26, 5), (26, 17), (16, 29), (6, 17)], STEEL, INK)
    p.line([(17, 4), (13, 12), (19, 16), (14, 29)], INK, 2.6)
    fist(p, 24, 22, 6)


@icon
def contempt(p):
    p.oval(16, 25, 13, 4, fill=(0, 0, 0, 0), outline=GOLD, width=2)
    p.oval(16, 8, 4.6, fill=SKIN, outline=INK)
    p.poly([(9, 14), (23, 14), (21, 27), (11, 27)], INK, GOLD, 1.2)
    p.line([(10, 17), (22, 22)], SKIN, 2.8)
    p.line([(22, 17), (10, 22)], SKIN, 2.8)
    for x in (4, 27):
        p.oval(x, 20, 2, fill=(0, 0, 0, 0), outline=STEEL, width=1.4)


@icon
def trial_by_combat(p):
    p.line([(16, 4), (16, 27)], GOLD, 2.4)
    p.line([(9, 28), (23, 28)], GOLD, 2.6)
    p.line([(4, 12), (28, 7)], GOLD, 2.4)
    for x, y in ((5, 12), (27, 7)):
        p.line([(x, y), (x - 4, y + 9)], INK, 1)
        p.line([(x, y), (x + 4, y + 9)], INK, 1)
        p.poly([(x - 5, y + 9), (x + 5, y + 9), (x + 2, y + 13), (x - 2, y + 13)], BRIGHT, INK, 1)


@icon
def weaken(p):
    p.poly([(14, 3), (18, 3), (18, 15), (14, 17)], STEEL, INK)
    p.poly([(12, 21), (17, 19), (21, 28), (16, 30)], STEEL, INK)
    p.line([(4, 26), (13, 27)], GOLD, 2.4)
    coin(p, 24, 21, 6)


@icon
def charm(p):
    p.poly([(16, 27), (4, 14), (5, 7), (11, 5), (16, 10), (21, 5), (27, 7), (28, 14)], WINE, INK)
    coin(p, 16, 14, 6)


@icon
def arrogance(p):
    p.oval(16, 20, 8, 9, fill=SKIN, outline=INK)
    p.line([(10, 19), (14, 18)], INK, 1.8)
    p.line([(18, 18), (22, 19)], INK, 1.8)
    p.line([(13, 25), (19, 24)], INK, 1.6)
    crown(p, 16, 8, 9, BRIGHT)


@icon
def connection(p):
    pts = [(4 + i, 16 + math.sin(i / 3.2) * 7) for i in range(25)]
    p.line(pts, INK, 4.4)
    p.line(pts, BRIGHT, 2.4)
    p.oval(5, 16, 3.4, fill=GOLD, outline=INK)
    p.oval(27, 21, 3.4, fill=GOLD, outline=INK)


@icon
def one_hand_washes_the_other(p):
    p.poly([(2, 19), (13, 14), (19, 17), (13, 23), (2, 27)], PAPER, INK)
    p.poly([(30, 13), (19, 18), (13, 15), (19, 9), (30, 5)], INK, GOLD, 1)
    coin(p, 16, 16, 4.6)


@icon
def everyone_has_a_price(p):
    p.poly([(13, 4), (28, 4), (28, 19), (16, 30), (3, 17)], PAPER, INK)
    p.oval(23.5, 9, 2.2, fill=INK, outline=GOLD, width=1)
    coin(p, 15, 17, 6)


@icon
def disorder(p):
    for x in range(3):
        for y in range(3):
            cx, cy, a = 7 + x * 9, 7 + y * 9, .5 if (x, y) in ((1, 1), (2, 0)) else 0
            pts = [(cx + math.cos(a + math.tau * (k + .5) / 4) * 5, cy + math.sin(a + math.tau * (k + .5) / 4) * 5) for k in range(4)]
            p.poly(pts, BRIGHT if a else STONE, INK, 1)


def pathway(p):
    """A crown over a line of small print that does not keep straight."""
    crown(p, 8, 5.6, 5.4, BRIGHT)
    p.line([(1.5, 11.5), (6, 11.5), (8, 14), (10, 11.5), (14.5, 11.5)], GOLD, 1.5)


if __name__ == '__main__':
    for name, draw in ICONS.items():
        save(draw, 32, ASSETS / 'ability_menus/black_emperor' / f'{name}.png')
    save(pathway, 16, ASSETS / 'pathway_icons/black_emperor.png')
