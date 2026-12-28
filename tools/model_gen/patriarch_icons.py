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
