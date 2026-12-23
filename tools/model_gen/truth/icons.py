"""Screen pictures for the Chaos Mist pathway.

python3 tools/model_gen/truth/icons.py src/main/resources/assets/circle_of_inevitability [preview.png]

  textures/gui/ability_menus/truth/*.png   32x32, one per wheel entry: a round table seen from above, one half of its rim
                                           black and the other white, gray where they meet; each wheel has its own cloth
  textures/gui/truth/*.png                 16x16: the crimes (crime_<id>), the goods and the statuses over the hotbar
  textures/gui/pathway_icons/truth.png     16x16, the Pathway's icon

To add one: a function under @w(WHEEL) named as the entry's key, or @small. Crime icons come from pictures.SYMBOLS.
"""
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from pictures import (BLACK, BLOOD, BRASS, BRASS_LIGHT, DARK, EMBER, GRAY, PALE, PAPER, SYMBOLS, WHITE, WOOD, WOOD_DARK,  # noqa: E402
                      WOOD_LIGHT, Pen, mark, outlined)

# each wheel's cloth: (middle, edge)
BROKERING = ((74, 58, 42), (38, 29, 21))
SHADOWS = ((40, 40, 48), (14, 14, 18))
PROSECUTION = ((92, 93, 100), (44, 45, 51))

WHEEL, SMALL = {}, {}


def base(cloth):
    img = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    px = img.load()
    for y in range(32):
        for x in range(32):
            r, a = math.hypot(x - 15.5, y - 15.5), math.atan2(y - 15.5, x - 15.5)
            if r <= 12.9:
                t = r / 12.9
                px[x, y] = tuple(int(cloth[0][i] + (cloth[1][i] - cloth[0][i]) * t) for i in range(3)) + (255,)
            elif r <= 13.7 or 15.0 < r <= 15.7:
                px[x, y] = BLACK
            elif r <= 15.0:
                t = max(0.0, min(1.0, 0.5 + math.cos(a + 0.5) * 2.2))
                px[x, y] = tuple(int(BLACK[i] + 26 + (WHITE[i] - BLACK[i] - 26) * t) for i in range(3)) + (255,)
    return img


def w(cloth):
    def add(fn):
        def draw():
            p = Pen(32)
            fn(p)
            small = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
            art = outlined(p.img)
            small.alpha_composite(art)
            img = base(cloth)
            img.alpha_composite(small)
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


# ------------------------------------------------------------------ pieces

def person(p, x, y, fill, k=1.0):
    p.oval(x - 1.3 * k, y, x + 1.3 * k, y + 2.6 * k, fill)
    p.poly([(x - 1.9 * k, y + 6.6 * k), (x - 1.5 * k, y + 3 * k), (x + 1.5 * k, y + 3 * k), (x + 1.9 * k, y + 6.6 * k)], fill)


def coin(p, x, y, r):
    p.oval(x - r, y - r, x + r, y + r, WHITE)
    p.d.pieslice([(x - r) * p.k, (y - r) * p.k, (x + r) * p.k - 1, (y + r) * p.k - 1], 90, 270, fill=DARK)


def balance(p, x, y, k=1.0, tilt=0.0, beam=BRASS_LIGHT):
    p.line([(x, y), (x, y + 7 * k)], BRASS, 0.8)
    p.line([(x - 2.2 * k, y + 7 * k), (x + 2.2 * k, y + 7 * k)], BRASS, 0.9)
    p.line([(x - 4 * k, y + 1 * k + tilt), (x + 4 * k, y + 1 * k - tilt)], beam, 0.8)
    p.arc(x - 5.6 * k, y + tilt + 1.6 * k, x - 2.4 * k, y + tilt + 5 * k, 0, 180, GRAY, 1.0)
    p.arc(x + 2.4 * k, y - tilt + 1.6 * k, x + 5.6 * k, y - tilt + 5 * k, 0, 180, WHITE, 1.0)


def eye(p, x, y, hw, hh, iris=GRAY):
    p.poly([(x - hw, y), (x - hw * .4, y - hh), (x + hw * .4, y - hh), (x + hw, y), (x + hw * .4, y + hh), (x - hw * .4, y + hh)], WHITE)
    p.oval(x - hh * .8, y - hh * .8, x + hh * .8, y + hh * .8, iris)
    p.oval(x - hh * .35, y - hh * .35, x + hh * .35, y + hh * .35, BLACK)


def gavel(p, x, y, k=1.0):
    p.line([(x + 1 * k, y + 1 * k), (x + 5 * k, y + 5 * k)], WOOD_LIGHT, 1.2 * k)
    p.poly([(x - 3.4 * k, y + .6 * k), (x + .8 * k, y - 3.6 * k), (x + 3 * k, y - 1.4 * k), (x - 1.2 * k, y + 2.8 * k)], PALE)
    p.poly([(x - 3.4 * k, y + .6 * k), (x - 1.3 * k, y - 1.5 * k), (x + .9 * k, y + .7 * k), (x - 1.2 * k, y + 2.8 * k)], DARK)


# ------------------------------------------------------------------ key 1, Brokering

@w(BROKERING)
def size_up(p):
    eye(p, 8, 6.4, 4.4, 2.1)
    coin(p, 8, 11.6, 1.7)


@w(BROKERING)
def introduce(p):
    person(p, 4.6, 4.8, DARK)
    person(p, 11.4, 4.8, WHITE)
    p.line([(6.6, 6), (9.4, 9)], BLOOD, 0.9)
    p.line([(9.4, 6), (6.6, 9)], BLOOD, 0.9)


@w(BROKERING)
def silver_word(p):
    p.poly([(3, 4.4), (12.6, 4.4), (12.6, 9.6), (7.6, 9.6), (5, 12.4), (5.2, 9.6), (3, 9.6)], PALE)
    p.line([(4.8, 6.2), (10.8, 6.2)], DARK, 0.7)
    p.line([(4.8, 7.9), (8.8, 7.9)], GRAY, 0.7)


@w(BROKERING)
def contacts(p):
    p.rect(3.8, 6, 12.2, 12, PALE)
    p.rect(7.3, 6, 8.7, 12, WOOD_LIGHT)
    p.rect(3.8, 8.2, 12.2, 9.4, WOOD_LIGHT)
    p.poly([(8, 6), (5.6, 3.8), (6.8, 6)], WOOD_LIGHT)
    p.poly([(8, 6), (10.4, 3.8), (9.2, 6)], WOOD_LIGHT)


@w(BROKERING)
def call_in_a_favour(p):
    p.rect(4, 3.6, 10.4, 11.8, PAPER)
    for y in (5.2, 6.8, 8.4):
        p.line([(5, y), (9.2, y)], GRAY, 0.6)
    p.poly([(8.6, 13), (13, 13), (13, 9), (11.8, 7), (11, 9.2), (9.6, 9.6)], WHITE)


# ------------------------------------------------------------------ key 2, Shadows

@w(SHADOWS)
def shadow_form(p):
    person(p, 8, 3, PALE, .85)
    p.poly([(6.4, 9.4), (9.6, 9.4), (12.8, 12.8), (4.4, 12.8)], BLACK)
    p.oval(3.6, 11.2, 12.8, 13.6, BLACK)
    p.arc(3.6, 11.2, 12.8, 13.6, 0, 360, GRAY, .5)


@w(SHADOWS)
def fake_shadow(p):
    person(p, 6, 4.6, PALE)
    person(p, 10.6, 4.6, BLACK)
    p.line([(12.8, 6), (12.8, 11.2)], GRAY, .5)


@w(SHADOWS)
def shadow_concealment(p):
    p.poly([(8, 2.8), (11.6, 6), (12, 13), (4, 13), (4.4, 6)], DARK)
    p.oval(5.8, 5, 10.2, 10, BLACK)
    p.rect(6.4, 7, 7.4, 7.7, WHITE)
    p.rect(8.6, 7, 9.6, 7.7, WHITE)


@w(SHADOWS)
def shadow_contract(p):
    p.rect(4.4, 3.4, 11.6, 12.4, PAPER)
    p.rect(3.8, 2.8, 12.2, 4.2, WOOD_LIGHT)
    p.rect(3.8, 11.8, 12.2, 13.2, WOOD_LIGHT)
    for y in (5.6, 8.8):
        p.line([(5.4, y), (10.4, y)], DARK, .6)
    p.line([(5.4, 7.2), (10.4, 7.2)], (190, 186, 174, 255), .6)
    p.oval(8.6, 9.2, 11.2, 11.8, GRAY)


@w(SHADOWS)
def night_market(p):
    p.poly([(8, 2.4), (11, 5), (12, 9.4), (4, 9.4), (5, 5)], GRAY)
    p.oval(6.2, 4.4, 9.8, 8.8, BLACK)
    p.rect(2.8, 9.4, 13.2, 11, WOOD_LIGHT)
    p.rect(3.6, 11, 4.8, 13, WOOD)
    p.rect(11.2, 11, 12.4, 13, WOOD)
    for x, c in ((5, BLACK), (8, PALE), (11, BRASS)):
        p.rect(x - .7, 8, x + .7, 9.4, c)


# ------------------------------------------------------------------ key 3, Prosecution

@w(PROSECUTION)
def discern_crimes(p):
    eye(p, 8, 9.6, 4.6, 2.2, BLOOD)
    for x, y in ((4.6, 4.6), (8, 3.6), (11.4, 4.6)):
        p.poly([(x, y - 1.2), (x + 1.1, y), (x, y + 1.2), (x - 1.1, y)], WHITE)


@w(PROSECUTION)
def accuse(p):
    gavel(p, 7, 6.4, 1.1)
    p.rect(2.8, 11.6, 8.4, 13, WOOD)


@w(PROSECUTION)
def caught_in_the_act(p):
    p.rect(3, 5.4, 13, 10.8, WOOD_LIGHT)
    p.line([(3, 8.1), (13, 8.1)], WOOD_DARK, .5)
    p.oval(6.2, 6.2, 9.8, 10, BLACK)
    p.oval(3.6, 7.1, 5.2, 9, BLACK)
    p.oval(10.8, 7.1, 12.4, 9, BLACK)
    p.rect(3, 10.8, 4.2, 13, WOOD)
    p.rect(11.8, 10.8, 13, 13, WOOD)


@w(PROSECUTION)
def turn_the_charge(p):
    p.oval(8.4, 3.2, 13, 12.8, PALE)
    p.d.pieslice([8.4 * p.k, 3.2 * p.k, 13 * p.k - 1, 12.8 * p.k - 1], 90, 270, fill=GRAY)
    p.line([(2.6, 5), (8.4, 7.8)], BLOOD, .9)
    p.line([(8.4, 8.2), (3.4, 11)], WHITE, .9)
    p.poly([(2.4, 11.6), (5.2, 11.4), (4, 9.2)], WHITE)


@w(PROSECUTION)
def let_the_victims_speak(p):
    for x, y, k, c in ((4.6, 5.4, .8, GRAY), (11.4, 5.4, .8, GRAY), (8, 3.4, 1.1, WHITE)):
        p.oval(x - 1.7 * k, y, x + 1.7 * k, y + 3.8 * k, c)
        p.poly([(x - 1.9 * k, y + 2.4 * k), (x + 1.9 * k, y + 2.4 * k), (x + 2.1 * k, y + 7 * k), (x + 1 * k, y + 6 * k), (x, y + 7.6 * k),
                (x - 1 * k, y + 6 * k), (x - 2.1 * k, y + 7 * k)], c)
        p.rect(x - 1 * k, y + 1.3 * k, x - .2 * k, y + 2.2 * k, BLACK)
        p.rect(x + .2 * k, y + 1.3 * k, x + 1 * k, y + 2.2 * k, BLACK)
        p.oval(x - .6 * k, y + 2.6 * k, x + .6 * k, y + 4 * k, BLACK)


# ------------------------------------------------------------------ 16x16: goods, terms, statuses

@small
def set_against(p):
    p.line([(3, 3), (12, 12)], PALE, 1.4)
    p.line([(12, 3), (3, 12)], GRAY, 1.4)
    p.line([(9, 13), (13, 9)], WOOD_LIGHT, 1.2)
    p.line([(2, 9), (6, 13)], WOOD_LIGHT, 1.2)


@small
def make_peace(p):
    p.poly([(1.5, 8), (5, 5), (9, 7), (8, 10.5), (3, 11)], DARK)
    p.poly([(14.5, 8), (11, 5), (7, 7), (8, 10.5), (13, 11)], PALE)


@small
def common_goods(p):
    p.rect(3, 6, 13, 13, WOOD)
    p.rect(3, 6, 13, 7.6, WOOD_LIGHT)
    p.rect(6.6, 6, 9.4, 13, WOOD_DARK)


@small
def provisions(p):
    p.oval(2, 6, 14, 13, WOOD_LIGHT)
    for x in (5, 8, 11):
        p.line([(x, 7), (x - 1.4, 10)], WOOD, 1)


@small
def enchanted_book(p):
    p.rect(3, 3, 13, 13.5, DARK)
    p.rect(4.4, 3, 13, 12, GRAY)
    coin(p, 8.8, 7.4, 2.2)


@small
def map_(p):
    p.rect(2, 3, 14, 13, PAPER)
    p.line([(3.4, 11), (6, 8), (9, 9.4), (12, 5)], GRAY, 1)
    p.line([(10.8, 4), (13, 6.4)], BLOOD, 1)
    p.line([(13, 4), (10.8, 6.4)], BLOOD, 1)


def bullet(p, glass, light):
    p.rect(5.4, 8.6, 10.6, 14, BRASS)
    p.rect(5.4, 8.6, 6.8, 14, BRASS_LIGHT)
    p.poly([(5.8, 8.6), (5.8, 5), (8, 1.4), (10.2, 5), (10.2, 8.6)], glass)
    p.line([(7, 7.6), (7, 5)], light, 1)


@small
def life_drinking_bullet(p):
    bullet(p, BLOOD, (220, 120, 124, 255))


@small
def implosion_bullet(p):
    bullet(p, DARK, WHITE)


@small
def ingredients(p):
    p.poly([(6, 2), (10, 2), (10, 6), (13, 13), (3, 13), (6, 6)], PALE)
    p.poly([(5.4, 8.4), (10.6, 8.4), (12.6, 13), (3.4, 13)], GRAY)


@small
def characteristic(p):
    p.poly([(8, 1.6), (12.4, 6), (10.6, 13), (5.4, 13), (3.6, 6)], GRAY)
    p.poly([(8, 1.6), (12.4, 6), (8, 8)], WHITE)
    p.poly([(5.4, 13), (8, 8), (3.6, 6)], DARK)


@small
def substitute_figurine(p):
    p.oval(5, 1.4, 11, 7, PAPER)
    p.rect(5.4, 7, 8, 13.4, DARK)
    p.rect(8, 7, 10.6, 13.4, PALE)
    p.rect(3, 7.6, 5.4, 9.4, DARK)
    p.rect(10.6, 7.6, 13, 9.4, PALE)


@small
def counterfeit_exit(p):
    p.rect(3, 1.6, 13, 14.4, GRAY)
    p.rect(4.6, 3.2, 11.4, 14.4, WHITE)
    p.poly([(4.6, 3.2), (8, 4.6), (8, 14.4), (4.6, 14.4)], WOOD)


@small
def no_harm(p):
    p.poly([(8, 1.4), (13, 3.4), (12.4, 9.4), (8, 14), (3.6, 9.4), (3, 3.4)], PALE)
    p.poly([(8, 1.4), (3, 3.4), (3.6, 9.4), (8, 14)], DARK)


@small
def share_damage(p):
    p.oval(1.6, 4, 8.6, 11, None, PALE, 1.4)
    p.oval(7.2, 5, 14.2, 12, None, GRAY, 1.4)


@small
def regular_payment(p):
    for y in (11, 8.4, 5.8):
        p.oval(3.4, y, 12.6, y + 3.4, GRAY)
        p.oval(3.4, y - .8, 12.6, y + 2.4, PALE)


@small
def keep_a_secret(p):
    p.oval(3, 2, 13, 12, PALE)
    p.rect(5, 5, 6.6, 6.6, BLACK)
    p.rect(9.4, 5, 11, 6.6, BLACK)
    p.rect(5, 8.6, 11, 9.8, BLOOD)


@small
def plain_terms(p):
    p.rect(3.6, 2, 12.4, 14, PAPER)
    for y in (4.6, 7, 9.4):
        p.line([(5, y), (11, y)], DARK, .8)


@small
def one_sided(p):
    balance(p, 8, 2.6, 1.15, 1.6)


@small
def longer(p):
    p.poly([(4, 2), (12, 2), (8.8, 8), (12, 14), (4, 14), (7.2, 8)], PALE)
    p.poly([(5.6, 13.4), (10.4, 13.4), (8, 9.6)], GRAY)


@small
def tithe(p):
    p.poly([(8, 13.6), (2.6, 8), (3, 4.4), (5.6, 3), (8, 5), (10.4, 3), (13, 4.4), (13.4, 8)], BLOOD)
    p.rect(9, 9, 15, 11, WHITE)


@small
def shadow(p):
    person(p, 8, 1.8, GRAY, 1.3)
    p.oval(2.4, 11, 13.6, 14.4, BLACK)
    p.arc(2.4, 11, 13.6, 14.4, 0, 360, GRAY, .8)


@small
def concealed(p):
    p.poly([(8, 1.4), (12.6, 5.4), (13, 14), (3, 14), (3.4, 5.4)], DARK)
    p.rect(5.8, 7, 7.2, 8, WHITE)
    p.rect(8.8, 7, 10.2, 8, WHITE)


@small
def discerning(p):
    eye(p, 8, 8, 6.4, 3.4, BLOOD)


@small
def guilty(p):
    gavel(p, 7, 5.6, 1.4)


@small
def mirrored(p):
    p.oval(4, 1.4, 12, 14.6, PALE)
    p.d.pieslice([4, 1, 11, 14], 90, 270, fill=GRAY)


@small
def silver_tongue(p):
    p.poly([(2, 3), (14, 3), (14, 10), (8, 10), (5, 14), (5, 10), (2, 10)], PALE)
    p.line([(4.4, 6.4), (11.6, 6.4)], DARK, 1)


def pathway_icon():
    """A table seen from above, black on one side, white on the other, and a gray line of truth where they meet."""
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(16):
        for x in range(16):
            u, v = (x - 7.5) / 7.5, (y - 7.5) / 7.5
            r, side = math.hypot(u, v), u + .34 * math.sin(v * math.pi)
            if r > 1.02:
                continue
            c = GRAY if abs(side) < .16 else WHITE if side > 0 else BLACK
            px[x, y] = DARK if r > .88 else c
    px[4, 5] = px[4, 4] = WHITE
    px[11, 10] = px[11, 11] = BLACK
    return img


for _crime, _symbol in SYMBOLS.items():
    SMALL['crime_' + _crime] = (lambda s: lambda: mark(s, 16))(_symbol)


def main(assets, preview=None):
    todo = [('ability_menus/truth/' + n, fn) for n, fn in WHEEL.items()] + [('truth/' + n, fn) for n, fn in SMALL.items()]
    out = []
    for name, fn in todo + [('pathway_icons/truth', pathway_icon)]:
        path = os.path.join(assets, 'textures/gui', name + '.png')
        os.makedirs(os.path.dirname(path), exist_ok=True)
        fn().save(path)
        out.append(path)
    if preview:
        cell = 104
        sheet = Image.new('RGBA', (cell * 12, cell * ((len(out) + 11) // 12)), (60, 60, 68, 255))
        for i, path in enumerate(out):
            sheet.alpha_composite(Image.open(path).convert('RGBA').resize((96, 96), Image.NEAREST), (i % 12 * cell + 4, i // 12 * cell + 4))
        sheet.save(preview)
    return out


if __name__ == '__main__':
    print('\n'.join(main(sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else None)))
