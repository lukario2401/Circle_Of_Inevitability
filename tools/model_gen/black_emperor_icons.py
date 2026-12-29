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


def arrow(p, points, color, width=2.6, head=4.5):
    """A line with a head at its last point."""
    (x0, y0), (x, y) = points[-2:]
    a = math.atan2(y - y0, x - x0)
    p.line(points, INK, width + 1.8)
    p.poly([(x + math.cos(a + t) * r, y + math.sin(a + t) * r) for t, r in ((0, head * .9), (2.4, head), (-2.4, head))], color, INK, 1)
    p.line(points, color, width)


def door(p, x, y, w, h, fill=(110, 74, 44)):
    p.poly([(x, y), (x + w, y), (x + w, y + h), (x, y + h)], fill, INK)
    p.oval(x + w * .8, y + h * .55, 1.2, fill=BRIGHT, outline=INK, width=.6)


def skull(p, x, y, r):
    p.poly([(x - r * .5, y + r * .4), (x + r * .5, y + r * .4), (x + r * .5, y + r * 1.2), (x - r * .5, y + r * 1.2)], PAPER, INK, 1)
    p.oval(x, y, r, r * .9, fill=PAPER, outline=INK, width=1.2)
    for side in (-1, 1):
        p.oval(x + side * r * .4, y + r * .05, r * .24, fill=INK, outline=None)


@icon
def turn_it_aside(p):
    p.poly([(16, 9), (26, 12), (25, 22), (16, 29), (7, 22), (6, 12)], INK, GOLD, 1.6)
    crown(p, 16, 19, 5)
    arrow(p, [(2, 9), (13, 9), (22, 4)], STEEL)


@icon
def distort(p):
    for i in range(4):
        p.line([(3 + k, 7 + i * 6 + math.sin(k / 3 + i) * (3.4 - abs(k - 13) * .22)) for k in range(27)], (GOLD, WINE, STONE, GOLD)[i], 2.4)
    p.oval(16, 16, 6, fill=PAPER, outline=INK)
    p.oval(17.5, 15.5, 2.6, fill=WINE, outline=INK, width=1)


@icon
def twist_its_words(p):
    p.poly([(3, 5), (29, 5), (29, 21), (15, 21), (8, 28), (9, 21), (3, 21)], PAPER, INK)
    arrow(p, [(8, 10), (21, 10)], WINE, 1.8, 3.4)
    arrow(p, [(24, 16), (11, 16)], GOLD, 1.8, 3.4)


@icon
def open_and_shut(p):
    p.poly([(4, 4), (28, 4), (28, 29), (4, 29)], STONE, INK)
    p.poly([(7, 7), (16, 7), (16, 29), (7, 29)], (236, 212, 140), INK, 1)
    p.poly([(7, 7), (12, 10), (12, 31), (7, 29)], (110, 74, 44), INK, 1)
    door(p, 16, 7, 9, 22)


@icon
def pass_it_on(p):
    p.poly([(2, 10), (14, 10), (14, 19), (2, 19)], PAPER, INK)
    p.line([(2, 10), (8, 15), (14, 10)], INK, 1.2)
    for y in (5, 15, 26):
        arrow(p, [(16, 14.5), (23, y)], WINE, 1.4, 3)
        p.oval(28, y, 2.6, fill=GOLD, outline=INK, width=1)


@icon
def fifty_fifty(p):
    p.poly([(5, 3), (17, 3), (13, 10), (18, 16), (13, 22), (16, 29), (5, 29)], PAPER, INK)
    p.poly([(20, 3), (28, 3), (28, 29), (19, 29), (16, 22), (21, 16), (16, 10)], INK, GOLD, 1.2)
    for y in (9, 14, 19):
        p.line([(7, y), (12, y)], STONE, 1)
    p.oval(9, 25, 2.2, fill=RED, outline=INK, width=.8)
    p.oval(24.5, 25, 2.2, fill=RED, outline=GOLD, width=.8)


@icon
def straight_ahead(p):
    p.poly([(4, 30), (12, 13), (20, 13), (28, 30)], STONE, INK)
    p.poly([(16, 1), (26, 13), (20, 13), (20, 26), (12, 26), (12, 13), (6, 13)], BRIGHT, INK)


@icon
def out_of_order(p):
    p.line([(7, 3), (25, 3)], STEEL, 1.6)
    p.line([(8, 3), (6, 13)], STEEL, 1.6)
    p.line([(24, 3), (26, 9)], STEEL, 1.6)
    p.poly([(3, 13), (28, 8), (30, 22), (5, 27)], PAPER, INK)
    p.line([(10, 14), (23, 21)], RED, 3)
    p.line([(21, 12), (12, 23)], RED, 3)


@icon
def general_disorder(p):
    p.oval(16, 16, 14, fill=INK, outline=GOLD)
    for k in range(5):
        a = math.tau * k / 5 + .3
        x, y, t = 16 + math.cos(a) * 8, 16 + math.sin(a) * 8, a * 1.7
        p.poly([(x + math.cos(t + math.tau * i / 4) * 4, y + math.sin(t + math.tau * i / 4) * 4) for i in range(4)], (STONE, BRIGHT, WINE)[k % 3], INK, 1)


@icon
def a_few_steps(p):
    for x, y in ((6, 25), (15, 17), (24, 9)):
        p.oval(x, y, 4, 2.4, fill=STONE, outline=INK, width=1)
        p.oval(x, y - 3.5, 2.2, 3.4, fill=GOLD, outline=INK, width=1)
    arrow(p, [(3, 14), (10, 4), (17, 5)], BRIGHT, 1.6, 3.4)


@icon
def wrong_address(p):
    p.poly([(3, 8), (29, 8), (29, 26), (3, 26)], PAPER, INK)
    p.poly([(23, 10), (27, 10), (27, 15), (23, 15)], WINE, INK, .8)
    for y in (15, 19):
        p.line([(7, y), (17, y)], STONE, 1.2)
    p.line([(6, 21), (18, 12)], RED, 2.2)
    arrow(p, [(12, 23), (24, 21)], GOLD, 1.8, 3.6)


@icon
def lesson(p):
    p.poly([(3, 4), (29, 4), (29, 22), (3, 22)], (34, 62, 48), (110, 74, 44), 2.2)
    p.line([(8, 17), (12, 9), (16, 17), (20, 9)], PAPER, 1.6)
    p.line([(22, 17), (25, 17)], RED, 1.8)
    p.line([(10, 22), (6, 30)], (110, 74, 44), 2)
    p.line([(22, 22), (26, 30)], (110, 74, 44), 2)


@icon
def majesty(p):
    for i in range(9):
        a = math.pi * (1 + i / 8)
        p.line([(16 + math.cos(a) * 9, 17 + math.sin(a) * 9), (16 + math.cos(a) * 15, 17 + math.sin(a) * 15)], GOLD, 1.8)
    crown(p, 16, 17, 9, BRIGHT)
    for x in (6, 26):
        p.oval(x, 25, 2.2, fill=STONE, outline=INK, width=1)
        p.oval(x, 29.5, 3.6, 2.2, fill=STONE, outline=INK, width=1)


@icon
def bring_the_house_down(p):
    p.poly([(3, 12), (13, 3), (15, 12), (12, 18), (15, 24), (5, 24)], STONE, INK)
    p.poly([(16, 4), (29, 15), (26, 27), (18, 25), (15, 18), (19, 12)], STONE, INK)
    p.poly([(8, 14), (11, 14), (11, 18), (8, 18)], (236, 212, 140), INK, 1)
    for x, y, r in ((6, 28, 3), (14, 28, 2.4), (22, 29, 2.6)):
        p.poly([(x - r, y), (x, y - r), (x + r, y), (x, y + r * .7)], (130, 122, 130), INK, 1)


@icon
def frenzy(p):
    p.poly([(16, 2), (28, 8), (16, 14), (4, 8)], (240, 232, 214), INK)
    p.poly([(4, 8), (16, 14), (16, 30), (4, 23)], WINE, INK)
    p.poly([(28, 8), (16, 14), (16, 30), (28, 23)], (150, 38, 56), INK)
    p.oval(16, 8, 2.4, 1.4, fill=INK, outline=None)
    for x, y in ((7.5, 14), (12.5, 23)):
        p.oval(x, y, 1.6, fill=PAPER, outline=None)
    for x, y in ((25, 13), (22, 18.5), (19, 24)):
        p.oval(x, y, 1.6, fill=PAPER, outline=None)


@icon
def riot(p):
    fist(p, 9, 11, 6.5)
    fist(p, 23, 11, 6.5)
    p.line([(9, 18), (9, 30)], SKIN, 4)
    p.line([(23, 18), (23, 30)], SKIN, 4)
    p.line([(16, 2), (16, 8)], RED, 2)
    p.line([(12, 27), (20, 27)], RED, 2)


@icon
def frenzied_blood(p):
    p.poly([(16, 2), (25, 17), (24, 24), (16, 29), (8, 24), (7, 17)], RED, INK)
    p.line([(8, 19), (13, 19), (15, 13), (18, 24), (20, 19), (24, 19)], PAPER, 1.8)


@icon
def frenzied_things(p):
    p.line([(3, 28), (17, 14)], (110, 74, 44), 2.4)
    p.poly([(15, 11), (22, 9), (20, 16)], STEEL, INK, 1)
    p.line([(10, 5), (20, 2), (28, 8), (28, 19), (20, 25)], INK, 4)
    arrow(p, [(10, 5), (20, 2), (28, 8), (28, 19), (20, 25)], BRIGHT, 2, 4)


@icon
def frenzied_sky(p):
    for x, y, r in ((8, 9, 6), (16, 7, 6.5), (24, 9, 6)):
        p.oval(x, y, r, fill=STONE, outline=INK)
    p.poly([(10, 13), (14, 13), (11, 19), (14, 19), (7, 29), (9, 21), (6, 21)], BRIGHT, INK, 1)
    p.poly([(17, 17), (29, 17), (27, 21), (24, 22), (26, 27), (18, 27), (21, 22), (17, 20)], (60, 60, 70), INK, 1)


@icon
def burn_out(p):
    p.poly([(16, 1), (21, 9), (26, 7), (28, 19), (23, 29), (9, 29), (4, 19), (8, 11), (12, 14)], (222, 106, 34), INK)
    skull(p, 16, 19, 6)


@icon
def spill(p):
    p.poly([(3, 6), (13, 2), (18, 13), (8, 18)], STEEL, INK)
    p.poly([(13, 3), (19, 12), (24, 20), (15, 16)], WINE, INK, 1)
    p.oval(20, 26, 11, 4, fill=WINE, outline=INK)
    p.oval(17, 25.5, 3, 1, fill=(170, 60, 80), outline=None)


# ---------- key 6 ----------

def head(p, x, y, r, fill=SKIN):
    p.oval(x, y, r, fill=fill, outline=INK)


def eyes(p, x, y, gap, r, color=INK):
    for side in (-1, 1):
        p.oval(x + side * gap, y, r, fill=color, outline=None)


@icon
def exploit(p):
    p.poly([(4, 3), (24, 3), (24, 29), (4, 29)], PAPER, INK)
    for y in (8, 12, 20, 24):
        p.line([(7, y), (21, y)], STONE, 1)
    p.line([(3, 16), (11, 14), (15, 18), (24, 15)], BRIGHT, 3)
    p.line([(15, 18), (17, 25)], BRIGHT, 2)
    arrow(p, [(15, 17), (22, 11), (29, 5)], RED, 2.2, 4.5)


@icon
def magnify(p):
    p.line([(20, 20), (29, 29)], GOLD, 4)
    p.oval(13, 13, 10.5, fill=(205, 222, 236), outline=GOLD, width=2.4)
    fist(p, 13, 13, 6.5)


@icon
def bestow(p):
    crown(p, 16, 7, 5.5, BRIGHT)
    p.oval(16, 20, 8, 9, fill=PAPER, outline=INK)
    eyes(p, 16, 18, 3, 1.4)
    p.line([(12, 24), (16, 26), (20, 24)], INK, 1.4)
    p.line([(4, 13), (7, 16)], BRIGHT, 2)
    p.line([(28, 13), (25, 16)], BRIGHT, 2)


@icon
def bestow_money(p):
    head(p, 16, 16, 12, BRIGHT)
    for x in (11, 21):
        coin(p, x, 13, 4)
    p.poly([(9, 20), (23, 20), (20, 26), (12, 26)], INK, None)
    p.poly([(14, 20), (18, 20), (17.5, 23), (14.5, 23)], BRIGHT, None)


@icon
def bestow_impatience(p):
    head(p, 16, 16, 12, (222, 106, 34))
    p.oval(16, 16, 7.5, fill=PAPER, outline=INK, width=1.2)
    p.line([(16, 16), (16, 10.5)], INK, 1.8)
    p.line([(16, 16), (20, 18)], INK, 1.8)
    p.line([(3, 6), (8, 8)], RED, 2)
    p.line([(29, 6), (24, 8)], RED, 2)


@icon
def bestow_despair(p):
    head(p, 16, 16, 12, (104, 124, 158))
    p.line([(8, 12), (13, 14)], INK, 1.8)
    p.line([(24, 12), (19, 14)], INK, 1.8)
    p.line([(11, 16), (11, 24)], (190, 214, 240), 2.4)
    p.line([(21, 16), (21, 22)], (190, 214, 240), 2.4)
    p.line([(12, 25), (16, 22), (20, 25)], INK, 1.8)


@icon
def bestow_sloth(p):
    head(p, 16, 18, 11, (136, 112, 84))
    p.line([(8, 17), (13, 18)], INK, 2)
    p.line([(24, 17), (19, 18)], INK, 2)
    p.oval(16, 24, 2.4, 1.8, fill=INK, outline=None)
    p.line([(20, 8), (25, 8), (20, 13), (25, 13)], PAPER, 1.8)
    p.line([(26, 2), (29.5, 2), (26, 5.5), (29.5, 5.5)], PAPER, 1.5)


@icon
def demarcate(p):
    p.oval(16, 20, 14, 8, fill=None, outline=BRIGHT, width=2.4)
    for x, y in ((4, 19), (28, 19), (16, 27)):
        p.poly([(x - 2.4, y + 3), (x - 2.4, y - 6), (x, y - 8), (x + 2.4, y - 6), (x + 2.4, y + 3)], STONE, INK, 1)
    p.poly([(11, 4), (21, 4), (21, 19), (11, 19)], PAPER, INK)
    for y in (8, 11.5, 15):
        p.line([(13, y), (19, y)], INK, 1)


def tablet(p):
    p.poly([(4, 30), (4, 8), (10, 2), (22, 2), (28, 8), (28, 30)], STONE, INK)
    p.poly([(6.5, 28), (6.5, 9), (11, 4.5), (21, 4.5), (25.5, 9), (25.5, 28)], (60, 56, 68), None)


@icon
def law_down(p):
    tablet(p)
    arrow(p, [(12, 25), (12, 8)], STEEL, 2, 4)
    arrow(p, [(20, 8), (20, 25)], BRIGHT, 3, 5.5)


@icon
def law_first(p):
    tablet(p)
    fist(p, 16, 14, 6.5)
    for x in (10, 16, 22):
        p.line([(x, 23), (x, 26)], BRIGHT if x == 10 else STEEL, 2.4)


@icon
def law_aim(p):
    tablet(p)
    p.oval(16, 16, 7, fill=PAPER, outline=INK)
    p.oval(16, 16, 3, fill=RED, outline=INK, width=1)
    arrow(p, [(7, 26), (15, 17)], BRIGHT, 2, 4)


@icon
def law_shield(p):
    tablet(p)
    p.poly([(9, 9), (23, 9), (23, 18), (16, 26), (9, 18)], GOLD, INK)
    p.line([(16, 10), (16, 24)], INK, 1.4)
    p.line([(10, 15), (22, 15)], INK, 1.4)


@icon
def law_strong(p):
    tablet(p)
    head(p, 13, 10, 3.6)
    p.poly([(8, 26), (8, 15), (18, 15), (18, 26)], WINE, INK)
    head(p, 21.5, 18, 2.4)
    p.poly([(19, 26), (19, 21), (24, 21), (24, 26)], BRIGHT, INK, 1)


@icon
def law_elements(p):
    tablet(p)
    p.poly([(11.5, 8), (15.5, 15), (14, 21), (9, 21), (7.5, 15)], (222, 106, 34), INK, 1)
    p.poly([(20.5, 11), (24, 19), (22.5, 24), (18.5, 24), (17, 19)], (74, 130, 200), INK, 1)


@icon
def law_finders(p):
    tablet(p)
    coin(p, 16, 11, 5)
    p.poly([(8, 19), (13, 21), (21, 19), (24, 21), (19, 26), (9, 26)], SKIN, INK)


@icon
def law_rest(p):
    tablet(p)
    p.poly([(16, 25), (8, 16), (9, 11), (13, 10), (16, 13), (19, 10), (23, 11), (24, 16)], RED, INK)
    p.line([(12, 17), (20, 17)], PAPER, 2)


@icon
def law_toll(p):
    tablet(p)
    p.line([(9, 26), (9, 12)], GOLD, 3)
    p.line([(9, 13), (25, 13)], PAPER, 3.4)
    for x in (13, 19):
        p.line([(x, 13), (x + 2, 13)], RED, 3.4)
    coin(p, 19, 21, 4)


@icon
def mythical_form(p):
    for x, y in ((4, 13), (28, 13), (5, 22), (27, 22)):
        p.line([(16, 17), (x, y)], INK, 4.4)
        p.oval(x, y, 2.4, fill=STONE, outline=INK, width=1)
    p.poly([(8, 30), (9, 15), (23, 15), (24, 30)], (44, 36, 48), INK)
    p.oval(16, 11, 7, 6.5, fill=(44, 36, 48), outline=STONE, width=1)
    p.oval(16, 13.5, 4, 3, fill=STONE, outline=INK, width=1)
    eyes(p, 16, 9.5, 3, 1.3, RED)
    crown(p, 16, 3.6, 4.6, BRIGHT)


@icon
def have_a_seat(p):
    p.poly([(9, 2), (21, 2), (21, 19), (9, 19)], WINE, GOLD, 2)
    p.poly([(7, 18), (25, 18), (25, 22), (7, 22)], GOLD, INK)
    p.line([(9, 22), (9, 30)], GOLD, 2.6)
    p.line([(23, 22), (23, 30)], GOLD, 2.6)
    arrow(p, [(28, 4), (28, 14)], BRIGHT, 2.2, 4)


@icon
def stature(p):
    p.poly([(9, 30), (7, 12), (25, 12), (23, 30)], INK, GOLD, 1.4)
    head(p, 16, 9, 4.4)
    crown(p, 16, 3.4, 4, BRIGHT)
    head(p, 28, 25, 1.7)
    p.line([(28, 27), (28, 30)], STEEL, 2.4)
    p.line([(4, 28), (4, 4)], BRIGHT, 1.8)
    p.line([(2, 4), (6, 4)], BRIGHT, 1.8)
    p.line([(2, 28), (6, 28)], BRIGHT, 1.8)


def pathway(p):
    """A crown over a line of small print that does not keep straight."""
    crown(p, 8, 5.6, 5.4, BRIGHT)
    p.line([(1.5, 11.5), (6, 11.5), (8, 14), (10, 11.5), (14.5, 11.5)], GOLD, 1.5)


if __name__ == '__main__':
    for name, draw in ICONS.items():
        save(draw, 32, ASSETS / 'ability_menus/black_emperor' / f'{name}.png')
    save(pathway, 16, ASSETS / 'pathway_icons/black_emperor.png')
