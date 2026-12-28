"""The wheel icons of the Patriarch Pathway (32x32) and its Pathway icon (16x16). A new ability: one drawing function, named after its key.

    python3 tools/model_gen/patriarch_icons.py
"""
from pathlib import Path

from PIL import Image, ImageDraw

ASSETS = Path(__file__).resolve().parents[2] / 'src/main/resources/assets/circle_of_inevitability/textures/gui'
S = 8                                                   # drawn this many times larger, then shrunk
ROSE, DARK, GOLD, BARK = (233, 139, 176), (70, 24, 48), (216, 176, 74), (107, 74, 58)
LEAF, CREAM, SKIN, SKY = (111, 163, 91), (246, 236, 214), (224, 176, 140), (150, 200, 235)
ICONS = {}


def icon(draw):
    ICONS[draw.__name__] = draw
    return draw


class Pen:
    def __init__(self, size):
        self.image = Image.new('RGBA', (size * S, size * S), (0, 0, 0, 0))
        self.d = ImageDraw.Draw(self.image)

    def oval(self, x, y, rx, ry=None, fill=CREAM, outline=DARK, width=1.4):
        ry = ry or rx
        self.d.ellipse([(x - rx) * S, (y - ry) * S, (x + rx) * S, (y + ry) * S], fill=fill, outline=outline, width=int(width * S))

    def poly(self, points, fill=CREAM, outline=DARK, width=1.4):
        pts = [(x * S, y * S) for x, y in points]
        self.d.polygon(pts, fill=fill)
        if outline:
            self.d.line(pts + pts[:2], fill=outline, width=int(width * S), joint='curve')

    def line(self, points, fill=DARK, width=2.0):
        self.d.line([(x * S, y * S) for x, y in points], fill=fill, width=int(width * S), joint='curve')


def heart(p, x, y, r, fill=ROSE):
    p.poly([(x, y + r), (x - r, y - r * .1), (x - r * .9, y - r * .65), (x - r * .45, y - r * .9), (x, y - r * .45),
            (x + r * .45, y - r * .9), (x + r * .9, y - r * .65), (x + r, y - r * .1)], fill)


def flower(p, x, y, r, petals=ROSE, middle=GOLD, n=5):
    import math
    for i in range(n):
        a = math.tau * i / n - math.pi / 2
        p.oval(x + math.cos(a) * r * .62, y + math.sin(a) * r * .62, r * .48, fill=petals, width=.9)
    p.oval(x, y, r * .34, fill=middle, width=.9)


@icon
def toss_a_coin(p):
    p.line([(4, 27), (8, 18), (14, 12)], CREAM, 1.4)
    p.oval(20, 12, 9, fill=GOLD)
    p.oval(20, 12, 5.5, fill=None)
    p.line([(20, 16), (20, 8)], DARK, 1.4)


@icon
def table_scraps(p):
    p.poly([(4, 24), (5, 16), (11, 10), (19, 9), (27, 14), (28, 23), (20, 27), (9, 27)], (201, 138, 75))
    for x in (11, 17, 23):
        p.line([(x + 2, 13), (x - 1, 20)], DARK, 1.4)


@icon
def that_is_mine(p):
    p.poly([(2, 16), (9, 8), (16, 6), (23, 8), (30, 16), (23, 24), (16, 26), (9, 24)], CREAM)
    p.oval(16, 16, 7, fill=GOLD)
    p.oval(16, 16, 2.6, fill=DARK)


@icon
def pay_up(p):
    p.poly([(9, 12), (23, 12), (28, 26), (22, 29), (10, 29), (4, 26)], BARK)
    p.line([(10, 12), (16, 9), (22, 12)], GOLD, 2.5)
    p.oval(16, 21, 4.5, fill=GOLD)
    p.oval(16, 5, 3, fill=GOLD)


@icon
def tight_fist(p):
    p.poly([(8, 12), (24, 10), (26, 20), (22, 28), (12, 28), (7, 22)], SKIN)
    for x in (8, 12.2, 16.4, 20.6):
        p.oval(x + 2, 12, 2.4, 4, fill=SKIN, width=1.1)
    p.poly([(5, 17), (16, 18), (17, 22), (7, 23)], SKIN)


@icon
def captivating_look(p):
    p.poly([(2, 17), (9, 9), (16, 7), (23, 9), (30, 17), (23, 24), (16, 26), (9, 24)], CREAM)
    p.oval(16, 16.5, 7.5, fill=ROSE)
    heart(p, 16, 17, 4.5, DARK)


@icon
def sweet_talk(p):
    p.poly([(3, 6), (29, 6), (29, 21), (15, 21), (8, 28), (9, 21), (3, 21)], CREAM)
    heart(p, 16, 14, 6)


@icon
def head_over_heels(p):
    heart(p, 13, 13, 10)
    heart(p, 23, 22, 7, (255, 180, 205))


@icon
def scents(p):
    p.poly([(11, 14), (21, 14), (27, 24), (24, 29), (8, 29), (5, 24)], (245, 200, 220))
    p.poly([(12, 9), (20, 9), (20, 14), (12, 14)], CREAM)
    p.oval(16, 6, 4, 3, fill=BARK)
    flower(p, 16, 22, 5.5)


@icon
def read_the_pulse(p):
    heart(p, 16, 16, 13)
    p.line([(3, 17), (10, 17), (13, 10), (17, 23), (20, 15), (22, 17), (29, 17)], CREAM, 2.0)


@icon
def let_down(p):
    p.poly([(15, 27), (5, 16), (5, 9), (10, 6), (15, 11), (12, 16), (17, 20)], ROSE)
    p.poly([(18, 26), (21, 20), (16, 15), (19, 9), (23, 6), (28, 10), (28, 17)], (170, 90, 120))


@icon
def scent_sleeping_gas(p):
    flower(p, 14, 18, 11, (170, 195, 240), GOLD, 4)
    for x, y, r in ((23, 10, 3), (27, 4, 2)):
        p.line([(x - r, y - r), (x + r, y - r), (x - r, y + r), (x + r, y + r)], CREAM, 1.3)


@icon
def scent_smelling_salts(p):
    p.line([(16, 30), (16, 18)], LEAF, 2.2)
    for x, y in ((10, 10), (16, 6), (22, 10), (10, 16), (16, 13), (22, 16), (16, 19)):
        flower(p, x, y, 4.2, (170, 110, 205))


@icon
def scent_truth_serum(p):
    p.line([(8, 30), (9, 14), (16, 6), (25, 6)], LEAF, 2.0)
    for x, y in ((12, 15), (18, 10), (25, 11)):
        p.poly([(x - 1.5, y - 2), (x + 1.5, y - 2), (x + 4, y + 5), (x, y + 3.6), (x - 4, y + 5)], CREAM, width=1.0)


@icon
def scent_perfume(p):
    flower(p, 16, 16, 14, ROSE, (255, 200, 220), 8)
    flower(p, 16, 16, 8, (255, 175, 205), GOLD, 6)


@icon
def scent_nectar(p):
    flower(p, 16, 15, 14, (245, 200, 60), BARK, 10)
    p.poly([(23, 20), (27, 26), (25, 30), (21, 30), (19, 26)], GOLD, width=1.1)


def mask(p, x=16, y=16, r=11, fill=CREAM):
    p.poly([(x - r, y - r), (x + r, y - r), (x + r * .8, y + r * .4), (x, y + r), (x - r * .8, y + r * .4)], fill)
    for dx in (-r * .42, r * .42):
        p.oval(x + dx, y - r * .3, r * .2, r * .16, fill=DARK)
    p.line([(x - r * .4, y + r * .25), (x, y + r * .48), (x + r * .4, y + r * .25)], DARK, 1.4)


@icon
def take_a_role(p):
    mask(p, 12, 13, 9, ROSE)
    mask(p, 21, 19, 9)


@icon
def in_character(p):
    mask(p)


@icon
def spotlight(p):
    p.poly([(12, 3), (20, 3), (28, 27), (4, 27)], (250, 236, 150), None)
    p.oval(16, 27, 12, 3.5, fill=GOLD)
    p.oval(16, 4, 5, 3, fill=BARK)


@icon
def imitate(p):
    mask(p, 11, 15, 8)
    mask(p, 22, 17, 8, (150, 140, 160))


@icon
def anothers_shadow(p):
    p.oval(20, 8, 5, fill=SKIN)
    p.poly([(14, 14), (26, 14), (24, 24), (16, 24)], ROSE)
    p.poly([(16, 24), (24, 24), (12, 30), (2, 30), (8, 25)], DARK)


@icon
def final_bow(p):
    flower(p, 16, 14, 11)
    p.poly([(4, 24), (16, 20), (28, 24), (16, 30)], (170, 40, 70))


@icon
def adrenaline_rush(p):
    heart(p, 16, 16, 13, (220, 60, 80))
    p.poly([(18, 6), (10, 18), (16, 17), (13, 27), (23, 13), (17, 14)], GOLD)


@icon
def never_enough(p):
    p.poly([(7, 6), (25, 6), (20, 18), (18, 19), (18, 25), (23, 28), (9, 28), (14, 25), (14, 19), (12, 18)], CREAM)
    p.oval(16, 12, 3, 2, fill=GOLD)
    p.line([(20, 22), (27, 19)], DARK, 1.4)


@icon
def well_done(p):
    for i in range(5):
        for x in (7 + i * i * .5, 25 - i * i * .5):
            p.oval(x, 7 + i * 4.6, 3, 2.2, fill=LEAF, width=.9)
    flower(p, 16, 15, 6, GOLD, CREAM)


@icon
def acclaim(p):
    for x, y in ((6, 8), (26, 8), (6, 25), (26, 25)):
        p.oval(x, y, 4.5, 3, fill=CREAM)
        p.oval(x, y, 1.5, fill=DARK)
    heart(p, 16, 16, 8)


@icon
def receive(p):
    p.poly([(2, 18), (10, 20), (15, 26), (10, 30), (3, 25)], SKIN)
    p.poly([(30, 18), (22, 20), (17, 26), (22, 30), (29, 25)], SKIN)
    heart(p, 16, 11, 8, GOLD)


def beast(p, fill, ears, x=16, y=18):
    for dx in (-1, 1):
        p.poly([(x + dx * a, y + b) for a, b in ears], fill)
    p.oval(x, y, 10, 9, fill=fill)
    for dx in (-4, 4):
        p.oval(x + dx, y - 2, 1.6, fill=DARK, width=.2)
    p.oval(x, y + 4, 2.5, 1.8, fill=DARK, width=.2)


@icon
def role_nobody(p):
    p.oval(16, 16, 11, 13, fill=(190, 190, 190))


@icon
def role_dead(p):
    p.oval(16, 14, 11, 10, fill=CREAM)
    p.poly([(10, 21), (22, 21), (21, 28), (11, 28)], CREAM)
    for x in (12, 20):
        p.oval(x, 14, 3, fill=DARK)


@icon
def role_serpent(p):
    p.line([(5, 27), (20, 25), (8, 17), (24, 12), (20, 7)], LEAF, 4.5)
    p.oval(21, 7, 5, 4, fill=LEAF)
    p.oval(22, 6, 1, fill=DARK, width=.2)


@icon
def role_wolf(p):
    beast(p, (170, 170, 175), [(10, -4), (10, -16), (3, -9)])


@icon
def role_cat(p):
    beast(p, (235, 160, 80), [(10, -3), (9, -13), (3, -8)])


@icon
def role_goat(p):
    beast(p, CREAM, [(3, -8), (13, -16), (11, -9), (7, -5)])


@icon
def role_spider(p):
    for dx in (-1, 1):
        for y in (8, 14, 20, 25):
            p.line([(16, 17), (16 + dx * 9, y - 3), (16 + dx * 14, y + 4)], DARK, 1.8)
    p.oval(16, 18, 7, 8, fill=(70, 60, 70))
    for x in (13.5, 18.5):
        p.oval(x, 15, 1.6, fill=(220, 40, 40), width=.2)


@icon
def role_dolphin(p):
    p.poly([(3, 24), (8, 12), (17, 8), (20, 3), (22, 10), (27, 16), (30, 18), (24, 20), (15, 19), (9, 22), (10, 29)], SKY)
    p.oval(23, 15, 1.2, fill=DARK, width=.2)


@icon
def role_soldier(p):
    p.poly([(5, 20), (7, 9), (16, 4), (25, 9), (27, 20), (22, 20), (20, 15), (12, 15), (10, 20)], (170, 180, 190))
    p.line([(8, 29), (26, 23)], BARK, 2.2)


@icon
def role_doctor(p):
    p.poly([(5, 8), (27, 8), (27, 27), (5, 27)], CREAM)
    p.poly([(13, 11), (19, 11), (19, 15), (23, 15), (23, 21), (19, 21), (19, 25), (13, 25), (13, 21), (9, 21), (9, 15), (13, 15)], (200, 60, 70), None)


@icon
def role_merchant(p):
    p.poly([(11, 8), (21, 8), (19, 13), (27, 22), (23, 29), (9, 29), (5, 22), (13, 13)], BARK)
    p.oval(16, 21, 4.5, fill=GOLD)


@icon
def role_someone(p):
    p.oval(16, 11, 7, fill=SKIN)
    p.poly([(5, 29), (8, 21), (16, 19), (24, 21), (27, 29)], ROSE)
    p.line([(13, 9), (15, 7), (19, 8), (19, 11), (16, 13), (16, 14)], DARK, 1.5)


def tree(p, x=16, y=13, r=9, leaf=LEAF):
    p.poly([(x - 3, 29), (x - 2, y + 4), (x + 2, y + 4), (x + 3, 29)], BARK)
    p.oval(x, y, r, r * .85, fill=leaf)


def face(p, x, y, c=DARK):
    p.oval(x - 2.5, y, 1, fill=c, width=.2)
    p.oval(x + 2.5, y, 1, fill=c, width=.2)
    p.line([(x - 2, y + 3.5), (x + 2, y + 3.5)], c, 1.2)


@icon
def host_tree(p):
    tree(p, y=10)
    face(p, 16, 19, CREAM)


@icon
def vines(p):
    for x in (7, 16, 25):
        p.line([(x, 30), (x - 3, 23), (x + 3, 15), (x - 1, 7), (x + 2, 3)], LEAF, 2.4)
        p.oval(x + 3, 14, 2, fill=ROSE, width=.7)


@icon
def drink_deep(p):
    p.poly([(16, 3), (24, 17), (21, 25), (16, 27), (11, 25), (8, 17)], ROSE)
    p.line([(4, 30), (10, 24), (16, 27), (22, 24), (28, 30)], BARK, 2.4)


@icon
def branch_arrow(p):
    p.line([(5, 27), (26, 6)], BARK, 3)
    p.poly([(29, 3), (20, 6), (26, 12)], CREAM)
    p.oval(9, 18, 3, 2, fill=LEAF, width=.8)
    p.oval(18, 22, 3, 2, fill=LEAF, width=.8)


@icon
def mirage(p):
    flower(p, 16, 14, 13)
    p.line([(3, 28), (10, 26), (16, 28), (22, 26), (29, 28)], SKY, 2)


def cloud(p, fill=CREAM):
    for x, y, r in ((10, 16, 6), (17, 12, 8), (24, 17, 5.5), (17, 19, 7)):
        p.oval(x, y, r, fill=fill, outline=fill)


@icon
def dream_visit(p):
    cloud(p, SKY)
    heart(p, 16, 15, 6)


@icon
def dream_true(p):
    cloud(p, SKY)
    p.line([(9, 15), (14, 20), (24, 9)], DARK, 3)


@icon
def dream_denied(p):
    cloud(p, SKY)
    p.line([(10, 9), (23, 22)], DARK, 3)
    p.line([(23, 9), (10, 22)], DARK, 3)


@icon
def dream_remembered(p):
    cloud(p, SKY)
    p.oval(17, 15, 3, fill=GOLD)


@icon
def cue(p):
    p.oval(16, 20, 6, 8, fill=GOLD)
    p.line([(16, 12), (15, 6), (21, 3)], LEAF, 2.2)


@icon
def cue_when(p):
    p.oval(16, 16, 12, fill=CREAM)
    p.line([(16, 8), (16, 16), (22, 19)], DARK, 2.2)


@icon
def cue_then(p):
    p.poly([(3, 12), (18, 12), (18, 6), (29, 16), (18, 26), (18, 20), (3, 20)], ROSE)


@icon
def will_to_live(p):
    heart(p, 16, 17, 12)
    p.line([(16, 24), (16, 13), (12, 9)], LEAF, 2.2)
    p.line([(16, 17), (21, 12)], LEAF, 2.2)


@icon
def pray(p):
    tree(p, y=10)
    p.line([(5, 30), (9, 22)], SKIN, 3)
    p.line([(27, 30), (23, 22)], SKIN, 3)


@icon
def pray_mother(p):
    tree(p, leaf=ROSE, r=11)
    face(p, 16, 12)


@icon
def call_treants(p):
    for x in (8, 24):
        tree(p, x, 11, 6.5)
        face(p, x, 21, CREAM)


@icon
def command_treants(p):
    tree(p, 11, 12, 8)
    p.poly([(18, 14), (30, 14), (30, 8), (18, 8)], GOLD)
    p.line([(18, 8), (18, 28)], DARK, 2)


@icon
def treant_strike(p):
    p.poly([(5, 27), (20, 6), (27, 10), (13, 29)], BARK)
    p.oval(24, 7, 6, fill=LEAF)


@icon
def treant_wall(p):
    for x in (6, 16, 26):
        tree(p, x, 10, 5)


@icon
def treant_shoulder(p):
    tree(p, 10, 18, 7)
    p.line([(14, 12), (20, 4), (28, 8)], GOLD, 2.2)
    p.oval(28, 8, 3, fill=SKIN)


@icon
def treant_rock(p):
    p.poly([(8, 14), (15, 7), (25, 10), (27, 20), (19, 26), (9, 23)], (150, 150, 150))


@icon
def treant_sleep(p):
    tree(p)
    p.line([(11, 11), (14, 11)], DARK, 1.6)
    p.line([(18, 11), (21, 11)], DARK, 1.6)


@icon
def wooden_castle(p):
    p.poly([(4, 29), (4, 8), (9, 8), (9, 13), (13, 13), (13, 4), (19, 4), (19, 13), (23, 13), (23, 8), (28, 8), (28, 29)], BARK)
    p.poly([(12, 29), (12, 22), (16, 18), (20, 22), (20, 29)], DARK)


@icon
def page_of_light(p):
    p.poly([(4, 8), (16, 11), (28, 8), (28, 26), (16, 29), (4, 26)], CREAM)
    p.line([(16, 11), (16, 29)], DARK, 1.4)
    for y in (15, 19, 23):
        p.line([(7, y - 1), (13, y)], BARK, 1.1)
        p.line([(19, y), (25, y - 1)], BARK, 1.1)


@icon
def mythical_form(p):
    p.poly([(11, 30), (12, 13), (20, 13), (21, 30)], BARK)
    p.line([(13, 18), (4, 10), (5, 4)], BARK, 3)
    p.line([(19, 18), (28, 10), (27, 4)], BARK, 3)
    p.oval(16, 8, 6, fill=ROSE)
    face(p, 16, 7)


@icon
def pronounce_the_end(p):
    p.poly([(8, 5), (24, 5), (16, 16)], GOLD)
    p.poly([(8, 27), (24, 27), (16, 16)], GOLD)
    p.line([(3, 16), (29, 16)], DARK, 2.4)


@icon
def strip_reason(p):
    p.oval(16, 18, 9, fill=SKIN)
    p.oval(12.5, 17, 2, fill=CREAM)
    p.oval(19.5, 17, 2, fill=CREAM)
    p.line([(11, 9), (8, 3)], SKY, 2)
    p.line([(16, 8), (16, 2)], SKY, 2)
    p.line([(21, 9), (24, 3)], SKY, 2)


# ---- key 7: Love, Envy, Reason, Blathering

BLUE, RED, GREY, GREEN = (120, 170, 235), (192, 64, 64), (150, 140, 140), (130, 190, 90)


def arrow(p, x0, y0, x1, y1, shaft=GOLD, tip=CREAM):
    import math
    p.line([(x0, y0), (x1, y1)], shaft, 2.2)
    a = math.atan2(y1 - y0, x1 - x0)
    p.poly([(x1 + math.cos(a) * 3, y1 + math.sin(a) * 3), (x1 + math.cos(a + 2.4) * 4.5, y1 + math.sin(a + 2.4) * 4.5),
            (x1 + math.cos(a - 2.4) * 4.5, y1 + math.sin(a - 2.4) * 4.5)], tip, width=1.0)


@icon
def true_heart(p):
    heart(p, 16, 16, 11)
    arrow(p, 3, 29, 26, 6)


@icon
def make_a_match(p):
    heart(p, 10, 13, 8)
    heart(p, 22, 20, 8, (255, 190, 210))
    p.line([(14, 6), (24, 8), (27, 14)], GOLD, 1.6)


@icon
def match_with(p):
    heart(p, 11, 16, 9)
    p.line([(20, 10), (24, 7), (28, 10), (28, 13), (24, 17), (24, 21)], CREAM, 2.6)
    p.oval(24, 26, 2, fill=CREAM)


@icon
def love_me(p):
    p.oval(16, 9, 6, fill=SKIN)
    p.poly([(6, 29), (9, 18), (23, 18), (26, 29)], ROSE)
    heart(p, 16, 23, 4.5, CREAM)


@icon
def envy(p):
    p.poly([(2, 16), (9, 8), (16, 6), (23, 8), (30, 16), (23, 24), (16, 26), (9, 24)], GREEN)
    p.oval(16, 16, 7, fill=CREAM)
    p.oval(19, 16, 3.4, fill=DARK)


@icon
def what_you_have(p):
    arrow(p, 6, 10, 24, 10)
    arrow(p, 26, 22, 8, 22, ROSE, ROSE)
    p.oval(6, 22, 4, fill=GOLD)
    p.oval(26, 9, 4, fill=GREEN)


@icon
def envious_things(p):
    for x, y, c in ((9, 9, GREY), (23, 9, BLUE), (9, 23, LEAF), (23, 23, GOLD)):
        p.oval(x, y, 5.6, fill=c)
        p.oval(x + 1.5, y, 1.6, fill=DARK, width=.6)


@icon
def heartless(p):
    heart(p, 16, 16, 12, GREY)
    p.oval(16, 14, 4.5, fill=(25, 15, 20))


@icon
def dominate(p):
    p.poly([(5, 14), (9, 4), (13, 11), (16, 3), (19, 11), (23, 4), (27, 14)], GOLD)
    p.oval(16, 21, 4, fill=SKIN)
    p.poly([(8, 30), (11, 24), (21, 24), (24, 30)], BARK)


@icon
def father_of_all(p):
    p.line([(16, 30), (16, 14)], BARK, 4)
    for x, y, r in ((16, 9, 8), (7, 14, 5), (25, 14, 5)):
        p.oval(x, y, r, fill=LEAF)
    for x, y in ((8, 25), (24, 25)):
        p.oval(x, y, 2.6, fill=SKIN)


@icon
def the_blather(p):
    p.oval(9, 16, 6, fill=ROSE)
    p.oval(10, 16, 2, 4, fill=DARK)
    for r in (8, 13, 18):
        p.d.arc([(9 - r) * S, (16 - r) * S, (9 + r) * S, (16 + r) * S], -45, 45, fill=CREAM, width=int(2 * S))


@icon
def illusory_pursuit(p):
    p.oval(7, 24, 4, fill=SKIN)
    for x, y in ((13, 21), (17, 17)):
        p.oval(x, y, 1.4, fill=CREAM, width=.5)
    heart(p, 23, 9, 7, (190, 160, 230))


@icon
def let_it_spread(p):
    for x, y in ((16, 16), (6, 8), (26, 7), (7, 26), (26, 25)):
        p.line([(16, 16), (x, y)], LEAF, 1.4)
    flower(p, 16, 16, 7)
    for x, y in ((6, 8), (26, 7), (7, 26), (26, 25)):
        flower(p, x, y, 4)


@icon
def imitate_book(p):
    p.poly([(3, 7), (15, 10), (15, 28), (3, 25)], CREAM)
    p.poly([(29, 7), (17, 10), (17, 28), (29, 25)], CREAM)
    for y in (14, 18, 22):
        p.line([(6, y - 1), (12, y)], BARK, 1.2)
        p.line([(20, y), (26, y - 1)], BARK, 1.2)


@icon
def heart_give(p):
    heart(p, 16, 11, 8)
    p.poly([(4, 22), (14, 24), (28, 20), (29, 24), (16, 30), (4, 28)], SKIN)


@icon
def heart_whisper(p):
    heart(p, 12, 19, 9)
    for r in (5, 9):
        p.d.arc([(21 - r) * S, (11 - r) * S, (21 + r) * S, (11 + r) * S], -75, 15, fill=CREAM, width=int(1.8 * S))


@icon
def heart_crush(p):
    heart(p, 16, 16, 12, RED)
    p.line([(17, 5), (13, 13), (19, 17), (14, 27)], DARK, 2.0)


@icon
def heart_next(p):
    heart(p, 11, 15, 8)
    arrow(p, 17, 22, 27, 22, CREAM)


@icon
def match_somebody(p):
    p.oval(8, 11, 4.5, fill=SKIN)
    p.oval(24, 11, 4.5, fill=SKIN)
    heart(p, 16, 22, 8)


@icon
def match_killing(p):
    p.line([(7, 27), (24, 6)], GREY, 4)
    p.line([(5, 21), (13, 29)], BARK, 3)
    heart(p, 23, 23, 6, RED)


@icon
def match_death(p):
    p.oval(16, 13, 10, 9, fill=CREAM)
    p.poly([(11, 20), (21, 20), (20, 28), (12, 28)], CREAM)
    for x in (12, 20):
        p.oval(x, 14, 2.8, fill=DARK)


@icon
def match_silence(p):
    p.oval(16, 16, 12, fill=SKIN)
    p.line([(9, 21), (23, 21)], DARK, 2)
    for x in (12, 16, 20):
        p.line([(x, 18), (x, 24)], DARK, 1.2)


@icon
def match_ground(p):
    p.poly([(2, 22), (30, 22), (30, 29), (2, 29)], BARK)
    p.poly([(2, 20), (30, 20), (30, 23), (2, 23)], LEAF)
    heart(p, 16, 12, 8)


@icon
def match_sky(p):
    for x, y, r in ((9, 23, 5), (16, 21, 7), (23, 23, 5)):
        p.oval(x, y, r, fill=CREAM, width=1.0)
    arrow(p, 16, 17, 16, 5, BLUE, BLUE)


@icon
def match_fire(p):
    p.poly([(16, 2), (24, 14), (26, 23), (20, 29), (12, 29), (6, 23), (9, 13), (13, 16)], (235, 120, 50))
    p.poly([(16, 14), (21, 23), (17, 28), (12, 24)], GOLD)


@icon
def match_victory(p):
    p.poly([(9, 4), (23, 4), (22, 15), (16, 19), (10, 15)], GOLD)
    p.line([(16, 19), (16, 25)], GOLD, 3)
    p.poly([(9, 25), (23, 25), (25, 29), (7, 29)], BARK)


@icon
def match_lightning(p):
    p.poly([(18, 2), (7, 18), (14, 18), (11, 30), (25, 12), (17, 12), (22, 2)], GOLD)


@icon
def match_arrows(p):
    heart(p, 16, 16, 7)
    for x, y in ((3, 4), (29, 5), (4, 29), (28, 28)):
        arrow(p, x, y, x + (16 - x) * .4, y + (16 - y) * .4, BARK)


@icon
def match_weight(p):
    p.poly([(8, 13), (24, 13), (28, 28), (4, 28)], GREY)
    p.oval(16, 9, 4.5, fill=None, width=2.2)


@icon
def match_distance(p):
    p.oval(16, 16, 13, fill=None, width=1.8)
    heart(p, 16, 16, 6)
    arrow(p, 2, 16, 4, 16, CREAM)


@icon
def match_luck(p):
    for x, y in ((11, 11), (21, 11), (11, 21), (21, 21)):
        p.oval(x, y, 5.6, fill=GREEN)
    p.line([(16, 16), (18, 30)], LEAF, 2)


@icon
def envy_armour(p):
    p.poly([(6, 6), (12, 9), (20, 9), (26, 6), (28, 14), (23, 16), (23, 28), (9, 28), (9, 16), (4, 14)], GREY)
    for x, y in ((12, 14), (19, 19), (13, 23)):
        arrow(p, x + 5, y - 4, x, y, RED, RED)


@icon
def envy_shadow(p):
    p.oval(10, 9, 4.5, fill=SKIN)
    p.poly([(5, 28), (7, 15), (13, 15), (15, 28)], BLUE)
    p.oval(22, 11, 4.5, fill=(40, 25, 45))
    p.poly([(17, 29), (19, 17), (25, 17), (28, 29)], (40, 25, 45))


@icon
def envy_arrows(p):
    arrow(p, 5, 27, 18, 14, BARK)
    p.poly([(14, 9), (20, 4), (23, 10), (30, 6), (27, 14), (20, 15)], CREAM)


@icon
def envy_small(p):
    p.oval(9, 24, 4, fill=GREY)
    p.oval(20, 13, 10, fill=GREEN)
    arrow(p, 8, 16, 12, 9, CREAM)


@icon
def envy_ground(p):
    p.poly([(2, 17), (9, 14), (16, 18), (23, 14), (30, 17), (30, 29), (2, 29)], BLUE)
    p.poly([(8, 6), (20, 4), (25, 12), (20, 19), (10, 17)], GREY)


@icon
def envy_sky(p):
    p.oval(12, 16, 9, fill=GOLD)
    p.oval(21, 16, 9, fill=(60, 60, 120))


@icon
def envy_hourglass(p):
    p.poly([(7, 4), (25, 4), (17, 16), (25, 28), (7, 28), (15, 16)], CREAM)
    p.poly([(11, 26), (16, 20), (21, 26)], GOLD, None)
    p.poly([(11, 7), (21, 7), (16, 13)], GOLD, None)


def pathway(p):
    """A tree with two faces in its crown, and something small and shiny hanging from a branch."""
    p.line([(8, 15), (8, 9)], BARK, 2.0)
    for x in (4.8, 11.2):
        p.oval(x, 6, 3.8, fill=ROSE, width=.9)
        p.oval(x - 1, 5.8, .5, fill=DARK, width=.1)
        p.oval(x + 1, 5.8, .5, fill=DARK, width=.1)
    p.line([(8, 11), (13, 10), (13, 12)], BARK, .8)
    p.oval(13, 13, 1.6, fill=GOLD, width=.6)


def save(draw, size, path):
    pen = Pen(size)
    draw(pen)
    path.parent.mkdir(parents=True, exist_ok=True)
    small = pen.image.resize((size, size), Image.LANCZOS)
    small.putalpha(small.getchannel('A').point(lambda a: 255 if a >= 128 else 0))
    small.save(path)
    return small


if __name__ == '__main__':
    for name, draw in ICONS.items():
        save(draw, 32, ASSETS / 'ability_menus/patriarch' / f'{name}.png')
    save(pathway, 16, ASSETS / 'pathway_icons/patriarch.png')
