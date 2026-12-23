"""Screen pictures for the second and third part of the Chaos Mist pathway (Sequence 6 to 0).

python3 tools/model_gen/truth/icons2.py src/main/resources/assets/circle_of_inevitability [preview.png]

  textures/gui/ability_menus/truth/*.png   32x32, one per wheel entry, on the same round table as icons.py; each key has its cloth
  textures/gui/truth/*.png                 16x16: moods, demands, requests, words, flows, patterns, pairs, the two halves of a
                                           truth ("something" is a bare picture, "counts as" is the same kind of picture cut
                                           into a pale stone tablet) and the events Nothing Is Certain can question
  textures/gui/truth/vortex_background.png 256x160, the cloth the Vortex is drawn on

To add one: a function under @w(CLOTH) named as the entry's key, or @small. The Words come from pictures2.WORDS.
"""
import math
import os
import random
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from icons import base, coin, eye, gavel, person  # noqa: E402
from pictures import (BLACK, BLOOD, BRASS, BRASS_LIGHT, DARK, EMBER, GRAY, PALE, PAPER, WHITE, WOOD, WOOD_DARK,  # noqa: E402
                      WOOD_LIGHT, Pen, outlined)
from pictures2 import WORDS  # noqa: E402

# each key's cloth: (middle, edge)
AMBITION = ((66, 68, 78), (24, 25, 31))
UNDER_THE_TABLE = ((88, 60, 38), (22, 15, 10))
OVERSEER = ((112, 114, 122), (52, 54, 61))
CHAOS = ((52, 52, 58), (6, 6, 9))
MID = (108, 109, 116, 255)

WHEEL, SMALL = {}, {}


def w(cloth):
    def add(fn):
        def draw():
            p = Pen(32)
            fn(p)
            img = base(cloth)
            img.alpha_composite(outlined(p.img))
            return img
        WHEEL[fn.__name__.rstrip('_')] = draw
        return fn
    return add


def small(fn):
    def draw():
        p = Pen(16)
        fn(p)
        return outlined(p.img)
    SMALL[fn.__name__.rstrip('_')] = draw
    return fn


def pixels(p, x, y, rows, colors):
    """Pixel by pixel: one letter of 'rows' is one pixel, '.' is nothing."""
    for j, row in enumerate(rows):
        for i, c in enumerate(row):
            if c != '.':
                p.img.putpixel((x + i, y + j), colors[c])


INK = {'K': BLACK, 'W': WHITE, 'P': PALE, 'G': GRAY, 'M': MID, 'D': DARK, 'B': BLOOD, 'E': EMBER, 'Y': PAPER, 'O': WOOD, 'L': WOOD_LIGHT,
       'N': WOOD_DARK, 'R': BRASS, 'S': BRASS_LIGHT}


def art(name, *rows, plate=False):
    """A 16x16 icon drawn as letters (INK). plate: cut into the stone tablet of the 'counts as' side."""
    def draw():
        p = Pen(16)
        if plate:
            tablet(p)
        x, y = (16 - len(rows[0])) // 2, (16 - len(rows)) // 2
        pixels(p, x, y, rows, INK)
        return outlined(p.img)
    SMALL[name] = draw


def tablet(p):
    p.rect(1, 1, 15, 15, (190, 191, 197, 255))
    p.rect(1, 1, 15, 2, WHITE)
    p.rect(1, 1, 2, 15, (222, 223, 228, 255))
    p.rect(14, 2, 15, 15, GRAY)
    p.rect(2, 14, 15, 15, GRAY)


# ------------------------------------------------------------------ pieces

def star(p, x, y, r, fill=WHITE, thin=.28):
    pts = []
    for i in range(8):
        k = r if i % 2 == 0 else r * thin
        pts.append((x + math.sin(i * math.pi / 4) * k, y - math.cos(i * math.pi / 4) * k))
    p.poly(pts, fill)


def crown(p, x, y, k=1.0, fill=GRAY, light=WHITE):
    """The incomplete crown: five points, one of them broken off."""
    p.poly([(x - 4.4 * k, y + 3 * k), (x - 5 * k, y - 1.6 * k), (x - 2.8 * k, y + .6 * k), (x - 1.8 * k, y - 3.2 * k), (x, y + .2 * k),
            (x + 1.8 * k, y - 3.2 * k), (x + 2.8 * k, y + .6 * k), (x + 3.4 * k, y + .2 * k), (x + 3 * k, y + 1.4 * k), (x + 4.4 * k, y + 1.6 * k),
            (x + 4 * k, y + 3 * k)], fill)
    p.rect(x - 4.4 * k, y + 2.2 * k, x + 4 * k, y + 3.4 * k, light)


def hand_up(p, x, y, k=1.0, fill=PALE):
    """An open palm, fingers up."""
    p.poly([(x - 2.4 * k, y), (x + 2.4 * k, y), (x + 2 * k, y + 4 * k), (x - 1.6 * k, y + 4 * k)], fill)
    for i, h in enumerate((3.0, 4.0, 3.8, 2.8)):
        p.rect(x - 2.4 * k + i * 1.25 * k, y - h * k, x - 1.45 * k + i * 1.25 * k, y + .4 * k, fill)
    p.poly([(x - 2.4 * k, y + 2.8 * k), (x - 4.4 * k, y + .4 * k), (x - 3.6 * k, y - .4 * k), (x - 2 * k, y + 1.2 * k)], fill)


def hand_across(p, x, y, k=1.0, fill=PALE, cuff=DARK):
    """A hand reaching from the right to the left, palm down."""
    p.rect(x + 2.4 * k, y - 1.6 * k, x + 5 * k, y + 1.8 * k, cuff)
    p.poly([(x + 2.6 * k, y - 1.3 * k), (x - .4 * k, y - 1.5 * k), (x - 1.2 * k, y + 1.2 * k), (x + 2.6 * k, y + 1.4 * k)], fill)
    for i in range(3):
        p.rect(x - 4 * k + abs(i - 1) * .7 * k, y - 1.5 * k + i * 1.0 * k, x + .4 * k, y - .8 * k + i * 1.0 * k, fill)


def fog(p, x, y, rx, ry, fill, light=None, bumps=5, turn=0.0):
    for i in range(bumps):
        a = turn + i * math.tau / bumps
        cx, cy = x + math.cos(a) * rx * .55, y + math.sin(a) * ry * .5
        p.oval(cx - rx * .5, cy - ry * .55, cx + rx * .5, cy + ry * .55, fill)
    if light:
        p.oval(x - rx * .62, y - ry * .8, x + rx * .15, y - ry * .05, light)


def spiral(p, x, y, r, turns, fill, width, start=0.0, inner=.5):
    pts = []
    for i in range(41):
        t = i / 40
        a, q = start + t * turns * math.tau, inner + (r - inner) * t
        pts.append((x + math.cos(a) * q, y + math.sin(a) * q))
    p.line(pts, fill, width)


def heart(p, x, y, k=1.0, fill=BLOOD):
    p.poly([(x, y + 3.6 * k), (x - 3.8 * k, y - .2 * k), (x - 3.6 * k, y - 2.4 * k), (x - 1.8 * k, y - 3.2 * k), (x, y - 1.8 * k),
            (x + 1.8 * k, y - 3.2 * k), (x + 3.6 * k, y - 2.4 * k), (x + 3.8 * k, y - .2 * k)], fill)


def table_edge(p, y):
    """The table: its near rim lit, its right half gone in the dark."""
    p.rect(2.6, y, 13.4, y + 1.6, WOOD_LIGHT)
    p.rect(8, y, 13.4, y + 1.6, WOOD_DARK)
    p.rect(3.6, y + 1.6, 12.4, y + 2.6, WOOD)
    p.rect(8, y + 1.6, 12.4, y + 2.6, BLACK)


# ------------------------------------------------------------------ key 4, Ambition

@w(AMBITION)
def name_your_ambition(p):
    crown(p, 8.2, 5.8, 1.0)
    person(p, 8, 9.2, DARK, .62)


@w(AMBITION)
def refuse_to_rest(p):
    for side in (-1, 1):                                    # the shackle's halves flying apart round a fist
        x = 8 + side * 1.4
        p.arc(x - 4, 3.8, x + 4, 11.8, 110 if side < 0 else -70, 250 if side < 0 else 70, GRAY, 1.3)
    p.rect(6, 6, 10.2, 9.6, WHITE)
    for i in range(3):
        p.line([(7.3 + i * 1.05, 6), (7.3 + i * 1.05, 7.6)], DARK, .3)
    p.rect(6.8, 9.4, 9.4, 12.8, PALE)


@w(AMBITION)
def reach_for_more(p):
    for y, x, c in ((5, 12.6, GRAY), (7.6, 13.4, PALE), (10.2, 12.4, GRAY)):
        p.line([(x, y), (9.6, y)], c, .6)
    p.rect(8.6, 5.6, 11, 9.8, DARK)
    p.poly([(9, 4.6), (9, 10.6), (5, 10.6), (3.8, 9.4), (3.8, 5.6), (4.8, 4.6)], WHITE)
    for i in range(3):
        p.line([(3.6, 6.2 + i * 1.4), (6.2, 6.2 + i * 1.4)], DARK, .5)
    p.rect(5.4, 9.2, 8.6, 10.8, PALE)


@w(AMBITION)
def mythical_form(p):
    fog(p, 8, 10, 4.8, 3.6, MID, None, 6)
    fog(p, 7.6, 6.2, 3, 3.2, PALE, None, 5)
    p.oval(5.6, 5, 7.2, 7, BLACK)
    p.oval(8.2, 5, 9.8, 7, BLACK)
    p.line([(4, 11), (7, 10.2), (10, 11.4), (12.4, 10.6)], PALE, .7)


# ------------------------------------------------------------------ key 5, Under the Table

@w(UNDER_THE_TABLE)
def make_an_offer(p):
    table_edge(p, 10)
    hand_across(p, 8, 7.4, .95, GRAY, DARK)
    coin(p, 4.4, 8.6, 1.5)


@w(UNDER_THE_TABLE)
def the_sealed_table(p):
    p.oval(3, 5.2, 13, 12.2, WOOD_LIGHT)
    p.d.pieslice([3 * p.k, 5.2 * p.k, 13 * p.k - 1, 12.2 * p.k - 1], -90, 90, fill=BLACK)
    p.arc(3, 5.2, 13, 12.2, 90, 270, WOOD, .6)
    p.rect(5, 7.4, 7.2, 9.6, PAPER)
    p.oval(9.4, 6.6, 10.4, 7.6, WHITE)
    p.oval(11.2, 6.6, 12.2, 7.6, WHITE)


@w(UNDER_THE_TABLE)
def third_chair(p):
    p.rect(5.4, 2.8, 6.8, 13.2, WOOD_LIGHT)
    p.rect(9.6, 2.8, 11, 8.8, WOOD_LIGHT)
    for y in (3.4, 5.6):
        p.rect(6.4, y, 10, y + 1.2, PALE)
    p.rect(5, 8.2, 11.8, 9.8, WOOD_LIGHT)
    p.rect(10.4, 9.8, 11.6, 13.2, WOOD)


@w(UNDER_THE_TABLE)
def skim(p):
    p.poly([(5, 7), (11, 7), (12.6, 11), (10.8, 13), (5.2, 13), (3.4, 11)], WOOD_LIGHT)
    p.rect(5.4, 6, 10.6, 7.4, WOOD)
    for x, y in ((4.4, 3.4), (8, 2.8), (11.6, 3.6)):
        p.oval(x - 1.1, y - .8, x + 1.1, y + 1.4, BRASS_LIGHT)
        p.line([(x, y + 1.4), (8 + (x - 8) * .4, 6)], GRAY, .5)


# ------------------------------------------------------------------ key 6, Overseer and Vortex

@w(OVERSEER)
def oversee(p):
    p.arc(2.6, 2.6, 13.4, 13.4, 0, 360, WHITE, .7)
    eye(p, 8, 8, 4.8, 2.6, DARK)
    for a in range(4):
        x, y = 8 + math.cos(a * math.pi / 2) * 5.2, 8 + math.sin(a * math.pi / 2) * 5.2
        p.rect(x - .5, y - .5, x + .5, y + .5, BLACK)


@w(OVERSEER)
def all_secrets(p):
    p.poly([(3.4, 4), (8, 2.6), (12.6, 4), (12.4, 9.6), (8, 13.4), (3.6, 9.6)], DARK)
    p.poly([(8, 2.6), (12.6, 4), (12.4, 9.6), (8, 13.4), (9.2, 10), (7.2, 7.4), (9, 5.2)], WHITE)
    p.oval(4.8, 5.8, 6.8, 7.6, WHITE)
    p.oval(9.6, 5.8, 11.4, 7.6, BLACK)


@w(OVERSEER)
def words_of_order(p):
    p.poly([(2.8, 3.6), (13.2, 3.6), (13.2, 9.8), (8.6, 9.8), (6.4, 13), (6.2, 9.8), (2.8, 9.8)], WHITE)
    p.rect(5, 5, 6.2, 8.4, BLACK)
    p.rect(9.8, 5, 11, 8.4, BLACK)
    p.rect(4.2, 6.2, 11.8, 7.2, BLACK)


@w(OVERSEER)
def look_through(p):
    person(p, 8, 3, DARK, 1.35)
    eye(p, 8, 8.4, 3.8, 1.9, GRAY)


@w(OVERSEER)
def weave_the_vortex(p):
    spots = [(8, 3.6), (12, 6.8), (10.6, 11.8), (5.4, 11.8), (4, 6.8)]
    for i in range(5):
        p.line([spots[i], spots[(i + 2) % 5]], BLACK if i % 2 else WHITE, .6)
    for i, (x, y) in enumerate(spots):
        p.oval(x - 1.1, y - 1.1, x + 1.1, y + 1.1, WHITE if i % 2 else DARK)
    p.oval(6.8, 7, 9.2, 9.4, GRAY)


@w(OVERSEER)
def close_the_vortex(p):
    spiral(p, 8, 7.8, 4.6, 1.6, WHITE, .9)
    spiral(p, 8, 7.8, 4.6, 1.6, DARK, .9, math.pi)
    p.line([(3.6, 12.2), (12.4, 3.4)], BLACK, 1.9)
    p.line([(3.6, 12.2), (12.4, 3.4)], PALE, .8)


# ------------------------------------------------------------------ key 7, Truth and Chaos

@w(CHAOS)
def deconstruct(p):
    p.d.pieslice([2.8 * p.k, 2.8 * p.k, 11.6 * p.k, 13.2 * p.k], 90, 270, fill=DARK)
    p.d.pieslice([4.4 * p.k, 2.8 * p.k, 13.2 * p.k, 13.2 * p.k], -90, 90, fill=WHITE)
    for i, (x, y) in enumerate(((7.6, 3.6), (8.4, 5.4), (7.4, 7), (8.6, 8.4), (7.5, 10), (8.4, 11.6))):
        p.rect(x - .5, y - .5, x + .6, y + .6, GRAY)


@w(CHAOS)
def profane_the_sacred(p):
    p.arc(4, 2.6, 12, 6.8, 160, 330, WHITE, 1.1)
    p.arc(4, 2.6, 12, 6.8, 10, 110, GRAY, 1.1)
    p.poly([(8.4, 5.6), (6.8, 8.6), (8.4, 9), (7.4, 12.8), (10.2, 8), (8.6, 7.8), (9.8, 5.6)], PALE)
    for x, y in ((4.4, 9.4), (11.8, 10), (5.6, 11.6)):
        p.rect(x - .5, y - .5, x + .5, y + .5, GRAY)


@w(CHAOS)
def this_is_the_truth(p):
    p.poly([(4, 3.4), (11, 2.8), (12, 13), (4.4, 13)], PALE)
    p.line([(5.4, 5), (10.2, 4.8)], DARK, .5)
    p.rect(5.6, 6.6, 10.4, 7.8, BLACK)
    p.rect(5.6, 8.9, 10.4, 10.1, BLACK)
    p.line([(5.6, 11.6), (10.6, 11.6)], DARK, .5)


@w(CHAOS)
def the_flaw_in_everyone(p):
    person(p, 8, 2.8, PALE, 1.5)
    p.line([(8.6, 6.4), (7.2, 8.4), (8.8, 9.6), (7.6, 12.8)], BLACK, .8)
    heart(p, 11.2, 5, .5, GRAY)


@w(CHAOS)
def gray_verdict(p):
    gavel(p, 7, 5.4, 1.15)
    for x in (4.4, 8, 11.6):
        p.oval(x - 1.1, 11.2, x + 1.1, 13.2, BLOOD)


@w(CHAOS)
def nothing_is_certain(p):
    for dx, c in ((-1.3, MID), (1.0, WHITE)):
        p.arc(4.8 + dx, 2.8, 10.8 + dx, 8.4, 170, 400, c, 1.2)
        p.line([(9.9 + dx, 7.4), (7.8 + dx, 9), (7.8 + dx, 10.4)], c, 1.2)
        p.oval(7 + dx, 11.2, 8.7 + dx, 12.9, c)


@w(CHAOS)
def chaos_mist(p):
    spiral(p, 8, 8, 5.4, 1.5, GRAY, 1.7, .4)
    spiral(p, 8, 8, 5.2, 1.4, WHITE, .9, .4 + math.pi)
    p.oval(6.9, 6.9, 9.1, 9.1, BLACK)


@w(CHAOS)
def settle_the_mist(p):
    fog(p, 8, 10.4, 5, 2.6, MID, None, 6)
    star(p, 8, 6.4, 4.2, WHITE, .24)
    p.oval(7.2, 5.6, 8.8, 7.2, WHITE)


# ------------------------------------------------------------------ moods: masks. Pale and still, dark and slanted, thin and wide-eyed

art('mood_calm',
    '..WWWWWWWW..',
    '.WWWWWWWWWW.',
    'WWWWWWWWWWWW',
    'WWWWWWWWWWWW',
    'WKKKWWWWKKKW',
    'WKKKWWWWKKKW',
    'WWWWWWWWWWWP',
    'WWWWWWWWWWWP',
    'WWWWWWWWWPPP',
    'WWWKKKKKKPPP',
    '.WWWWWWWPPP.',
    '..PPPPPPPP..')

art('mood_angry',
    'D..........D',
    'DDD......DDD',
    'DDDDDDDDDDDD',
    'DWDDDDDDDDWD',
    'DWWWDDDDWWWD',
    'DDWWWDDWWWDD',
    'DDDWWDDWWDDD',
    'DDDDDDDDDDDD',
    'DDWWWWWWWWDD',
    'DDWDWDWDWWDD',
    '.DDWWWWWWDD.',
    '..DDDDDDDD..')

art('mood_afraid',
    '..GGGGGGGG..',
    '.GGGGGGGGGG.',
    'GWWWWGGWWWWG',
    'GWKKWGGWKKWG',
    'GWKKWGGWKKWG',
    'GWWWWGGWWWWG',
    'GGGGGGGGGGGG',
    'GGGGKKKKGGGG',
    'GGGGKKKKGGGG',
    '.GGGKKKKGGG.',
    '..GGKKKKGG..',
    '...GGGGGG...')


@small
def soul_contract(p):
    pixels(p, 1, 1, ['..........YYY.',
                     '.........YYYYO',
                     '........YYYYYO',
                     '.......YYYYYO.',
                     '......YYYYYP..',
                     '.....YYYYYP...',
                     '....GGYYYP....',
                     '...GMMGYP.....',
                     '..YGMWGP......',
                     '.YYYGGPK......',
                     'OYYYYPW.K.....',
                     'OYYYP.W.K.....',
                     '.OOP...W.K....'], INK)


# ------------------------------------------------------------------ demands (Make an Offer)

@small
def demand_let_go(p):
    hand_up(p, 8.6, 7.4, 1.35, PALE)
    p.oval(1.4, 11.4, 6, 14.6, None, GRAY, 1)
    p.oval(10.6, 11.4, 15, 14.6, None, GRAY, 1)


@small
def demand_lower_guard(p):
    p.poly([(1.6, 2), (10, 2), (10, 8), (5.8, 12.6), (1.6, 8)], GRAY)
    p.poly([(1.6, 2), (5.8, 2), (5.8, 12.6), (1.6, 8)], DARK)
    p.rect(11.6, 3, 13.4, 10, WHITE)
    p.poly([(9.6, 9.4), (15.4, 9.4), (12.5, 14)], WHITE)


@small
def demand_put_down(p):
    p.rect(7, 1, 9, 4, WOOD_LIGHT)
    p.rect(4, 4, 12, 5.4, GRAY)
    p.poly([(6.6, 5.4), (9.4, 5.4), (9.4, 10), (8, 12.6), (6.6, 10)], WHITE)
    p.rect(1.6, 13, 14.4, 14.4, DARK)


@small
def demand_leave(p):
    p.rect(1.6, 1.6, 8.4, 14.4, GRAY)
    p.rect(3.2, 3.2, 8.4, 14.4, BLACK)
    p.rect(5.6, 7, 11, 9, WHITE)
    p.poly([(10.4, 4.6), (14.8, 8), (10.4, 11.4)], WHITE)


@small
def demand_lend(p):
    star(p, 8, 4.8, 4.4, WHITE, .3)
    p.poly([(1.6, 10), (5, 10.6), (10, 10.6), (14.4, 8.6), (14, 10.8), (9.6, 14), (4, 14), (1.6, 12.8)], PALE)


@small
def demand_stand(p):
    person(p, 5, 2.4, DARK, 1.55)
    person(p, 11, 2.4, WHITE, 1.55)
    p.rect(1.4, 13, 14.6, 14.2, GRAY)


# ------------------------------------------------------------------ requests (The Sealed Table)

@small
def request_item(p):
    p.poly([(5, 5), (11, 5), (14, 10.6), (12, 14), (4, 14), (2, 10.6)], WOOD_LIGHT)
    p.poly([(5, 5), (8, 5), (6.4, 14), (4, 14), (2, 10.6)], WOOD)
    p.poly([(4.6, 1.8), (8, 3), (11.4, 1.8), (10.6, 4.4), (5.4, 4.4)], WOOD_LIGHT)
    p.rect(4.8, 4.2, 11.2, 5.6, PALE)


@small
def request_find(p):
    p.line([(10, 10), (14, 14)], WOOD_LIGHT, 2)
    p.oval(1.4, 1.4, 11.4, 11.4, PALE)
    p.oval(3, 3, 9.8, 9.8, DARK)
    person(p, 6.4, 3.4, WHITE, .85)


@small
def request_remove(p):
    person(p, 8, 1.8, GRAY, 1.8)
    p.line([(2.4, 13), (13.4, 3)], BLACK, 3)
    p.line([(2.4, 13), (13.4, 3)], WHITE, 1.2)


@small
def request_safe(p):
    p.poly([(8, 1.4), (14, 6.6), (12.6, 6.6), (12.6, 14), (3.4, 14), (3.4, 6.6), (2, 6.6)], PALE)
    p.poly([(8, 1.4), (14, 6.6), (2, 6.6)], GRAY)
    p.rect(6.4, 8.4, 9.6, 14, WOOD)
    p.rect(8.4, 10.4, 9.4, 11.4, BRASS_LIGHT)


@small
def request_take(p):
    p.poly([(8, 1), (11.4, 6), (10.6, 8.6), (8, 9.6), (5.4, 8.6), (4.6, 6)], DARK)
    p.rect(6, 6, 7, 7.6, GRAY)
    p.poly([(1.4, 8.4), (3.4, 9), (4.8, 11), (11.2, 11), (12.6, 9), (14.6, 8.4), (13, 12.6), (10.4, 14.6), (5.6, 14.6), (3, 12.6)], PALE)


for _word, _glyph in WORDS.items():
    SMALL[_word] = (lambda g: lambda: _small_glyph(g))(_glyph)


def _small_glyph(glyph):
    p = Pen(16)
    glyph(p)
    return outlined(p.img)


# ------------------------------------------------------------------ what can flow in the Vortex

@small
def flow_wounds(p):
    for x in (0, 4, 8):
        p.poly([(4.6 + x, 1.6), (6 + x, 1.8), (3.4 + x, 11), (1.6 + x, 11.6)], PALE)
    p.poly([(12, 8.4), (14.2, 12), (13.4, 14.4), (10.8, 14.4), (10, 12)], BLOOD)


@small
def flow_health(p):
    heart(p, 8, 8.2, 1.6, BLOOD)
    p.rect(4, 4.4, 6, 6.2, (214, 126, 130, 255))


@small
def flow_strength(p):
    pixels(p, 1, 1, ['...........WWW',
                     '..........WWWW',
                     '.........WWWPW',
                     '........WWWPP.',
                     '.......WWWPP..',
                     '......WWWPP...',
                     '.G...WWWPP....',
                     '.GG.WWWPP.....',
                     '..GGWWPP......',
                     '...GGPP.......',
                     '..LLGG........',
                     '.LL..GG.......',
                     'LL....G.......',
                     'L.............'], INK)


@small
def flow_speed(p):
    pixels(p, 1, 2, ['.....WWWW.....',
                     '.....DDDD.....',
                     'PPP..GGGG.....',
                     '.....GGGG.....',
                     'WWWW.GGGG.....',
                     '.....GGGGG....',
                     '..PP.GGGGGGGG.',
                     '.....GGGGGGGGG',
                     '.....GGGGGGGGG',
                     '.....DDDDDDDDD',
                     '.....DD....DDD'], INK)


@small
def flow_spirituality(p):
    p.oval(2, 3, 14, 15, GRAY)
    p.oval(3.6, 4.6, 12.4, 13.4, DARK)
    star(p, 8, 8.6, 6.8, WHITE, .3)


@small
def flow_afflictions(p):
    pixels(p, 2, 1, ['...PPPPPP...',
                     '..WWWWWWPP..',
                     '.WWWWWWWWPP.',
                     '.WWWWWWWWPP.',
                     '.WKKKWWKKKP.',
                     '.WKKKWWKKKP.',
                     '.WKKWKKWKKP.',
                     '..WWWKKWWP..',
                     '...WWWWPP...',
                     '...WKWKWP...',
                     '...WKWKWP...',
                     '....W.W.....',
                     'M..........M'], INK)


# ------------------------------------------------------------------ patterns of the Vortex

@small
def pattern_scapegoat(p):
    pixels(p, 1, 1, ['.GG........GG.',
                     'GG..........GG',
                     'G............G',
                     'GG..WWWWWW..GG',
                     '.GGWWWWWWWWGG.',
                     '..WWWWWWWWWW..',
                     'PPWKKWWWWKKWPP',
                     '.PWWKWWWWKWWP.',
                     '...WWWWWWWW...',
                     '....WWWWWP....',
                     '....WWWWWP....',
                     '....WKWWKP....',
                     '.....WWPP.....',
                     '......PP......'], INK)


@small
def pattern_feast(p):
    p.poly([(2.6, 1.6), (13.4, 1.6), (12.4, 6.6), (9.6, 9), (6.4, 9), (3.6, 6.6)], PALE)
    p.rect(3.4, 2.4, 12.6, 4, BLOOD)
    p.rect(7, 9, 9, 12.6, GRAY)
    p.rect(4, 12.6, 12, 14.4, PALE)


@small
def pattern_leveller(p):
    for x, h, c in ((1.6, 10, WHITE), (5, 5, DARK), (8.4, 5, GRAY), (11.8, 5, PALE)):
        p.rect(x, 14 - h, x + 2.6, 14, c)
    p.line([(4.8, 4.6), (13, 4.6)], PALE, 1)
    p.poly([(11, 2), (14.8, 4.6), (11, 7.4)], PALE)


@small
def pattern_last(p):
    p.arc(2, 2, 14, 14, -40, 230, PALE, 2)
    p.poly([(8.4, 1), (14.6, 2.4), (11, 7.4)], WHITE)
    p.oval(6.4, 6.4, 9.6, 9.6, GRAY)


@small
def pattern_draw(p):
    p.line([(3, 12.6), (8, 13.4)], GRAY, 1)
    p.oval(1.4, 10.8, 5, 14.4, WHITE)
    p.oval(9, 11.4, 12.2, 14.6, DARK)
    p.poly([(6.4, 11), (7, 7.6), (12, 1.4), (14.6, 3.6), (9.6, 9.8)], WOOD_LIGHT)
    p.poly([(6.4, 11), (7, 7.6), (9.6, 9.8)], PAPER)


# ------------------------------------------------------------------ pairs (Deconstruct)

@small
def pair_light_shadow(p):
    p.poly([(8, 1), (10, 4), (14, 3), (12.4, 6.6), (15, 8), (12.4, 9.6), (14, 13), (10, 12), (8, 15)], WHITE)
    p.d.pieslice([2, 2, 13, 13], 90, 270, fill=DARK)
    p.d.pieslice([4, 4, 12, 11], 90, 270, fill=GRAY)


@small
def pair_sacred_profane(p):
    p.oval(3, 1, 13, 5, None, WHITE, 1)
    p.poly([(2, 6.6), (4.6, 9), (11.4, 9), (14, 6.6), (13.4, 11), (10.8, 14.6), (5.2, 14.6), (2.6, 11)], DARK)
    p.rect(5, 10.4, 7, 11.6, WHITE)
    p.rect(9, 10.4, 11, 11.6, WHITE)


@small
def pair_friend_foe(p):
    for x, c in ((5.4, WHITE), (10.6, DARK)):                 # two people run into one: nobody has a side
        p.oval(x - 2.4, 1.6, x + 2.4, 6.4, c)
        p.poly([(x - 4, 14), (x - 3.4, 8.6), (x - 1.6, 7), (x + 1.6, 7), (x + 3.4, 8.6), (x + 4, 14)], c)
    p.rect(6.6, 7, 9.4, 14, GRAY)
    p.rect(7, 2.6, 9, 5.6, GRAY)


@small
def pair_attack_defence(p):
    p.poly([(7.6, 2.8), (14.6, 2.8), (14.6, 9), (11, 14), (7.6, 10.4)], PALE)
    p.poly([(11, 2.8), (14.6, 2.8), (14.6, 9), (11, 14)], GRAY)
    p.poly([(4, 1), (6, 3.4), (6, 9.6), (2.2, 9.6), (2.2, 3.4)], WHITE)
    p.rect(1.2, 9.6, 7, 11, DARK)
    p.rect(3.2, 11, 5, 14.6, WOOD_LIGHT)


@small
def pair_order_disorder(p):
    for y in (2, 6.2, 10.4):
        p.rect(1.6, y, 4.2, y + 2.8, WHITE)
        p.rect(4.9, y, 7.5, y + 2.8, WHITE)
    for x, y, s in ((9, 1.6, 2.4), (12.6, 4, 2.2), (9.6, 6.8, 2), (12.8, 9.4, 2.4), (9.2, 12, 2.4)):
        p.poly([(x, y + s * .4), (x + s * .6, y), (x + s, y + s * .7), (x + s * .4, y + s)], MID)


# ------------------------------------------------------------------ This Is the Truth: the something

art('truth_fire',
    '.....P......',
    '.....PP.....',
    '....PPP..P..',
    '.P..PPPP.PP.',
    '.PPPPEPPPPP.',
    'PPPPEEPPPPPP',
    'PPPEEEEPPPPP',
    'PPPEEEEEEPPP',
    'PPEEESEEEPPP',
    '.PEESSSEEPP.',
    '.PPESSSEEPP.',
    '..PPPSEPPP..')

art('truth_falling',
    '.G...GG...G.',
    '.G..W..W..G.',
    '.G..W..W..G.',
    '....W..W....',
    '..W.WWWW.W..',
    '..W.WWWW.W..',
    '..WWWWWWWW..',
    '.....WW.....',
    '....WWWW....',
    '....WWWW....',
    '....WWWW....',
    '............',
    'DDDDDDDDDDDD')

art('truth_healing',
    '.BBB....BBB.',
    'BBBBB..BBBBB',
    'BBBBBWWBBBBB',
    'BBBBBWWBBBBB',
    'BBBWWWWWWBBB',
    'BBBWWWWWWBBB',
    '.BBBBWWBBBB.',
    '..BBBWWBBB..',
    '...BBBBBB...',
    '....BBBB....',
    '.....BB.....')

art('truth_standing_still',
    '....WWWW....',
    '....WWWW....',
    '....WWWW....',
    '.....WW.....',
    '..WWWWWWWW..',
    '..W.WWWW.W..',
    '..W.WWWW.W..',
    '..W.WWWW.W..',
    '....W..W....',
    '....W..W....',
    '....W..W....',
    'GGGGGGGGGGGG')

art('truth_running',
    '.......WWW..',
    '.......WWW..',
    'GG.WWWWWW...',
    '..WW.WWWW.W.',
    '..W..WWWWWW.',
    'GGG.WWWW....',
    '....WWWW....',
    '...WWWWWW...',
    'WWWWW...WW..',
    'W........WW.',
    '..........WW')

art('truth_casting',
    '.....W......',
    '....WWW.....',
    '..WWWWWWW...',
    '....WWW..G..',
    '..G..W......',
    '............',
    '.PP.PP.PP...',
    '.PP.PP.PP.P.',
    '.PPPPPPPPPP.',
    '.PPPPPPPPPP.',
    '..PPPPPPPP..',
    '...PPPPPP...')

art('truth_being_struck',
    '......W..W..',
    '.PPP...W.W.W',
    '.PPP....WWW.',
    '.PPP..WWWWWW',
    '..PPPPP.WWW.',
    'PPPPPP.W.W.W',
    'P.PPPP...W..',
    '..PPPPP.....',
    '..PP..PP....',
    '.PP....PP...',
    '.PP.....PP..')

# ------------------------------------------------------------------ ...and what it counts as (cut into stone)

art('counts_healing',
    '.BB..BB.',
    'BBBBBBBB',
    'BBBBBBBB',
    'BBBBBBBB',
    '.BBBBBB.',
    '..BBBB..',
    '...BB...', plate=True)

art('counts_wound',
    '.....DDD',
    '....DDD.',
    '...DDD..',
    '..DDD...',
    '.DDD..B.',
    'DDD..BBB',
    '.....BBB',
    '......B.', plate=True)

art('counts_debt',
    '..RRRR..',
    '.RSSSSR.',
    'RSSKKSSR',
    'RSSKSSSR',
    'RSSSKSSR',
    'RSSKKSSR',
    '.RSSSSR.',
    '..RRRR..', plate=True)

art('counts_crime',
    '..DDD...',
    '.DDDDD..',
    'DDDDDDD.',
    '.DDDDOO.',
    '..DDDOOO',
    '...D..OO',
    '........',
    'KKKKK...', plate=True)

art('counts_silence',
    '.K..K..K',
    '.K..K..K',
    'KKKKKKKK',
    'KKKKKKKK',
    '.K..K..K',
    '.K..K..K', plate=True)

art('counts_nothing',
    '..KKKK.K',
    '.K....K.',
    'K....K.K',
    'K...K..K',
    'K..K...K',
    'K.K....K',
    '.K....K.',
    'K.KKKK..', plate=True)

# ------------------------------------------------------------------ Nothing Is Certain: what can be questioned

art('event_death',
    '...GGGGGG...',
    '..GGGGGGGG..',
    '..GGGDDGGG..',
    '..GGGDDGGG..',
    '..GDDDDDDG..',
    '..GDDDDDDG..',
    '..GGGDDGGG..',
    '..GGGDDGGG..',
    '..GGGDDGGG..',
    '..GGGGGGGG..',
    'OOOOOOOOOOOO',
    'NNNNNNNNNNNN')

art('event_blow',
    'W....W....W.',
    '.W...W...W..',
    '..W..W..W...',
    '.....W......',
    '..WWWWWWWW..',
    '..WPWPWPWP..',
    '..WPWPWPWPP.',
    '..WWWWWWWPP.',
    '..PPPPPPPPP.',
    '..PPPPPPPP..',
    '....GGGG....',
    '....GGGG....')

art('event_move',
    'M..G..W.....',
    '.M..G..W....',
    '..M..G..WW..',
    '...M..G..WW.',
    '....M..G..WW',
    '...M..G..WW.',
    '..M..G..WW..',
    '.M..G..W....',
    'M..G..W.....')

art('event_word',
    'WWWWWWWWWWWW',
    'WWWWWWWWWWWW',
    'WWDDWDDWDDWW',
    'WWDDWDDWDDWW',
    'WWWWWWWWWWWW',
    'PPPPPPPPPPPP',
    '..PPP.......',
    '..PP........',
    '..P.........')

art('event_end',
    'OOOOOOOOOO',
    '.PPPPPPPP.',
    '.PP....PP.',
    '..PMMMMP..',
    '...PMMP...',
    '....PP....',
    '...P.MP...',
    '..P..M.P..',
    '.PP.MM.PP.',
    '.PMMMMMMP.',
    'OOOOOOOOOO')


# ------------------------------------------------------------------ the cloth the Vortex is drawn on

def vortex_background(width=256, height=160):
    """Dark table cloth: a fine weave, the ghost of a black and white swirl worn into it, a stitched border."""
    rnd = random.Random(21)
    img = Image.new('RGBA', (width, height))
    px = img.load()
    grid = [[rnd.random() for _ in range(width // 16 + 3)] for _ in range(height // 16 + 3)]

    def soft(x, y):
        gx, gy = x / 16, y / 16
        x0, y0 = int(gx), int(gy)
        fx, fy = gx - x0, gy - y0
        fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
        a = grid[y0][x0] * (1 - fx) + grid[y0][x0 + 1] * fx
        b = grid[y0 + 1][x0] * (1 - fx) + grid[y0 + 1][x0 + 1] * fx
        return a * (1 - fy) + b * fy

    for y in range(height):
        for x in range(width):
            u, v = (x - width / 2 + .5) / (height / 2), (y - height / 2 + .5) / (height / 2)
            r, a = math.hypot(u, v), math.atan2(v, u)
            swirl = math.sin(a * 2 + math.log(r + .12) * 5.2 + soft(x, y) * 1.2)
            swirl = max(-1.0, min(1.0, swirl * 1.6)) * max(0.0, 1 - abs(r - .62) / .75)
            value = 33 + soft(x, y) * 7 + swirl * 11 - max(0.0, r - .7) * 13
            value += 2.5 if (x + y) % 2 else 0
            value += rnd.random() * 2.5
            edge = min(x, y, width - 1 - x, height - 1 - y)
            if edge < 3:
                value = 14 + edge * 3
            elif edge == 6 and ((x if min(y, height - 1 - y) == 6 else y) // 3) % 2:
                value = 74
            px[x, y] = (int(value), int(value), int(value * 1.09), 255)
    return img


def main(assets, preview=None):
    todo = [('ability_menus/truth/' + n, fn) for n, fn in WHEEL.items()] + [('truth/' + n, fn) for n, fn in SMALL.items()]
    out = []
    for name, fn in todo + [('truth/vortex_background', vortex_background)]:
        path = os.path.join(assets, 'textures/gui', name + '.png')
        os.makedirs(os.path.dirname(path), exist_ok=True)
        fn().save(path)
        out.append(path)
    if preview:
        cell, icons = 104, out[:-1]
        sheet = Image.new('RGBA', (cell * 12, cell * ((len(icons) + 11) // 12)), (60, 60, 68, 255))
        for i, path in enumerate(icons):
            sheet.alpha_composite(Image.open(path).convert('RGBA').resize((96, 96), Image.NEAREST), (i % 12 * cell + 4, i // 12 * cell + 4))
        sheet.save(preview)
    return out


if __name__ == '__main__':
    print('\n'.join(main(sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else None)))
