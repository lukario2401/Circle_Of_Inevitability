"""Flat pictures of the Chaos Mist pathway as ModelFx models (one or two sheets with a 64x64 picture), and the symbols the wheel
icons share with them.

python3 tools/model_gen/truth/pictures.py src/main/resources/assets/circle_of_inevitability

  mark_<crime>    the seven crimes, floating over a head (Discern Crimes): seen from the front and the back
  guilty          the seal the world presses on the guilty (Accuse), standing upright
  guilty_ground   the same lying on the ground, 1 block across (scale it)
  shadow_pool_0..2  Shadow Form: a person's shadow lying on the ground, wavering
  wall_shadow     a person's shadow standing on a wall

A symbol is fn(p): it draws on a Pen in a 16x16 square, whatever the picture's real size. To add a crime's mark: a symbol
here in SYMBOLS under the crime's id (status/Crimes) and nothing else; its icon and its model follow.
"""
import json
import math
import os
import random
import sys

from PIL import Image, ImageDraw

NAMESPACE = 'circle_of_inevitability'
BLACK, WHITE = (14, 14, 18, 255), (244, 244, 247, 255)
GRAY, PALE, DARK = (146, 147, 153, 255), (206, 207, 212, 255), (72, 73, 80, 255)
WOOD, WOOD_LIGHT, WOOD_DARK = (106, 79, 56, 255), (160, 128, 94, 255), (52, 38, 28, 255)
BRASS, BRASS_LIGHT = (176, 154, 106, 255), (222, 206, 164, 255)
PAPER, BLOOD, EMBER = (228, 222, 206, 255), (138, 44, 48, 255), (196, 122, 74, 255)


class Pen:
    """Draws in 16x16 units on a picture of any size."""

    def __init__(self, size, img=None):
        self.k, self.img = size / 16, img or Image.new('RGBA', (size, size), (0, 0, 0, 0))
        self.d = ImageDraw.Draw(self.img)

    def at(self, pts):
        return [(x * self.k, y * self.k) for x, y in pts]

    def w(self, width):
        return max(1, int(round(width * self.k)))

    def box(self, x0, y0, x1, y1):
        """Whole pixels, at least one each way."""
        a, b = round(x0 * self.k), round(y0 * self.k)
        return [a, b, max(a, round(x1 * self.k) - 1), max(b, round(y1 * self.k) - 1)]

    def poly(self, pts, fill):
        self.d.polygon(self.at(pts), fill=fill)

    def line(self, pts, fill, width=1.0):
        self.d.line(self.at(pts), fill=fill, width=self.w(width), joint='curve')

    def oval(self, x0, y0, x1, y1, fill=None, outline=None, width=1.0):
        self.d.ellipse(self.box(x0, y0, x1, y1), fill=fill, outline=outline, width=self.w(width))

    def rect(self, x0, y0, x1, y1, fill):
        self.d.rectangle(self.box(x0, y0, x1, y1), fill=fill)

    def arc(self, x0, y0, x1, y1, a, b, fill, width=1.0):
        self.d.arc(self.box(x0, y0, x1, y1), a, b, fill=fill, width=self.w(width))


def outlined(img, color=BLACK):
    """Every empty pixel next to a filled one becomes the outline."""
    out, src = img.copy(), img.load()
    dst, (w, h) = out.load(), img.size
    for y in range(h):
        for x in range(w):
            if src[x, y][3] < 40 and any(0 <= x + dx < w and 0 <= y + dy < h and src[x + dx, y + dy][3] >= 40
                                         for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                dst[x, y] = color
    return out


# ------------------------------------------------------------------ symbols

def assault(p):
    """A fist coming down."""
    p.poly([(3, 6), (11, 6), (12, 8), (12, 11), (10, 13), (4, 13), (3, 11)], PALE)
    for i in range(4):
        p.rect(3 + i * 2.1, 4.6, 4.8 + i * 2.1, 8.6, WHITE)
    p.rect(8.5, 9, 12.6, 11, WHITE)
    for a, b in (((1, 2), (3, 4)), ((7.5, 0.8), (7.5, 3)), ((14, 2), (12, 4))):
        p.line([a, b], GRAY, 0.9)


def theft(p):
    """A hand closing on a coin."""
    p.oval(5.2, 1.5, 10.8, 7.1, WHITE)
    p.poly([(8, 1.5), (5.4, 3), (5.4, 6), (8, 7.1)], DARK)
    p.poly([(3, 9), (13, 9), (11.5, 14.5), (4.5, 14.5)], PALE)
    for x, tip in ((3, 5.2), (5.4, 7.6), (9.4, 7.6), (11.8, 5.2)):
        p.rect(x, tip, x + 1.5, 10, PALE)


def fraud(p):
    """A contract torn in two."""
    p.poly([(2.5, 2), (7.6, 2), (6.4, 5), (8, 8), (6.2, 11), (7.2, 14), (2.5, 14)], PAPER)
    p.poly([(9.6, 3), (13.8, 3), (13.8, 15), (9.2, 15), (8.2, 12), (10, 9), (8.4, 6)], PAPER)
    for y in (4.6, 7, 9.4):
        p.line([(3.6, y), (5.4, y)], DARK, 0.7)
        p.line([(11, y + 1), (12.8, y + 1)], DARK, 0.7)
    p.oval(10.4, 11.4, 13, 14, GRAY)


def arson(p):
    """A flame, gray but for its heart."""
    p.poly([(8, 1), (11, 5), (12.8, 9), (11.6, 13.4), (8, 15), (4.4, 13.4), (3.2, 9), (5.4, 7), (6.2, 4)], PALE)
    p.poly([(8.4, 6), (10.4, 10), (9.8, 13), (8, 14.2), (6, 12.8), (5.8, 10.4), (7.6, 9)], EMBER)


def desecration(p):
    """A grave with a hand coming out of it."""
    p.poly([(4, 13), (4, 5), (6, 2.6), (10, 2.6), (12, 5), (12, 13)], GRAY)
    p.line([(8, 4.4), (8, 9)], DARK, 1)
    p.line([(6.2, 6), (9.8, 6)], DARK, 1)
    p.rect(1.5, 12.6, 14.5, 14.8, WOOD_DARK)
    p.rect(10.4, 9, 12.6, 13, WHITE)
    for x in (10, 11.2, 12.4):
        p.rect(x, 6.8, x + 0.8, 9.6, WHITE)


def murder(p):
    """A dagger, wet."""
    p.poly([(7, 6), (9, 6), (9, 12), (8, 15), (7, 12)], WHITE)
    p.rect(4.4, 4.8, 11.6, 6.2, GRAY)
    p.rect(7.2, 1, 8.8, 4.8, WOOD)
    p.poly([(8, 9), (9, 9.6), (9, 12), (8, 15)], BLOOD)
    p.oval(10.6, 11, 12.4, 13.6, BLOOD)


def blasphemy(p):
    """A broken halo over a shut eye."""
    p.arc(3, 1, 13, 6.4, 150, 320, WHITE, 1.2)
    p.arc(3, 1, 13, 6.4, 350, 490, GRAY, 1.2)
    p.arc(2, 5, 14, 13, 20, 160, WHITE, 1.4)
    for x, y in ((4, 13.6), (8, 15), (12, 13.6)):
        p.line([(8 + (x - 8) * 0.75, 12.2 if x != 8 else 12.8), (x, y)], PALE, 0.9)


SYMBOLS = {'assault': assault, 'theft': theft, 'fraud': fraud, 'arson': arson, 'desecration': desecration, 'murder': murder,
           'blasphemy': blasphemy}


def mark(symbol, size=64):
    p = Pen(size)
    symbol(p)
    return outlined(outlined(p.img)) if size > 32 else outlined(p.img)


def seal(size=64):
    """GUILTY: a rough stamped ring, its two halves not meeting, a balance broken to one side."""
    img, rnd = Image.new('RGBA', (size, size), (0, 0, 0, 0)), random.Random(3)
    p = Pen(size, img)
    p.arc(0.6, 0.6, 15.4, 15.4, 100, 260, BLACK, 1.3)
    p.arc(0.6, 0.6, 15.4, 15.4, 280, 440, WHITE, 1.3)
    p.arc(2.6, 2.6, 13.4, 13.4, 0, 360, GRAY, 0.4)
    p.line([(8, 3.4), (8, 12.4)], PALE, 0.9)
    p.line([(3.8, 7.4), (12.2, 4.4)], PALE, 0.8)
    p.arc(2.4, 7, 5.8, 10.4, 0, 180, WHITE, 0.8)
    p.arc(10.4, 3.6, 13.8, 7, 0, 180, GRAY, 0.8)
    p.line([(5.6, 12.6), (10.4, 12.6)], PALE, 0.9)
    px = img.load()
    for y in range(size):                                           # stamped by hand: worn spots
        for x in range(size):
            if px[x, y][3] and rnd.random() < 0.09:
                px[x, y] = px[x, y][:3] + (90,)
    return img


def person_shadow(size=64, waver=0.0):
    """A person's shadow, seen from above it: feet at the bottom, soft at the edge."""
    p = Pen(size)
    s = lambda y: math.sin(y * 0.9 + waver) * 0.55
    p.oval(5.7 + s(2), 0.6, 10.3 + s(2), 5.2, BLACK)
    p.poly([(4 + s(5), 5.4), (12 + s(5), 5.4), (12.6 + s(8), 10.4), (10.8 + s(10), 10.2), (10.4 + s(15), 15.8), (8.4 + s(15), 15.8),
            (8 + s(11), 11.6), (7.4 + s(15), 15.8), (5.4 + s(15), 15.8), (5 + s(10), 10.2), (3.2 + s(8), 10.4)], BLACK)
    img, out = p.img, Image.new('RGBA', (size, size), (0, 0, 0, 0))
    src, dst = img.load(), out.load()
    for y in range(size):
        for x in range(size):
            near = sum(1 for dx in range(-2, 3) for dy in range(-2, 3)
                       if 0 <= x + dx < size and 0 <= y + dy < size and src[x + dx, y + dy][3])
            if near:
                dst[x, y] = (10, 10, 14, int(225 * near / 25))
    return out


# ------------------------------------------------------------------ writing them as models

def sheet(assets, name, img, credit, flat=False):
    tex = os.path.join(assets, 'textures/model_fx/truth/pictures', name + '.png')
    os.makedirs(os.path.dirname(tex), exist_ok=True)
    img.save(tex)
    face = {'uv': [0, 0, 16, 16], 'texture': '#0'}
    if flat:
        box, faces = ([0, 0, 0], [16, 0.1, 16]), {'up': face, 'down': face}
    else:
        box, faces = ([0, 0, 7.95], [16, 16, 8.05]), {'north': face, 'south': face}
    ref = f'{NAMESPACE}:model_fx/truth/pictures/{name}'
    path = os.path.join(assets, 'models/model_fx/truth', name + '.json')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump({'credit': f'Circle Of Inevitability - Chaos Mist: {credit} Generated by tools/model_gen/truth.',
                   'texture_size': list(img.size), 'textures': {'0': ref, 'particle': ref},
                   'elements': [{'name': name, 'from': box[0], 'to': box[1], 'faces': faces}]}, f, indent=1)
    return [tex, path]


def main(assets):
    out = []
    for crime, symbol in SYMBOLS.items():
        out += sheet(assets, 'mark_' + crime, mark(symbol), f'the mark of {crime}, 1 block across, upright. Pivot 8,8,8.')
    out += sheet(assets, 'guilty', seal(), 'the guilty seal, 1 block across, upright. Pivot 8,8,8. .glow()')
    out += sheet(assets, 'guilty_ground', seal(), 'the guilty seal lying down, 1 block across. Pivot 8,0,8. .glow()', True)
    for i in range(3):
        out += sheet(assets, f'shadow_pool_{i}', person_shadow(waver=i * 2.1),
                     'a person\'s shadow on the ground, 1 block (scale 2), its head to the front; 3 wavering frames '
                     '(.frames(3)). Pivot 8,0,8. .seeThrough()', True)
    out += sheet(assets, 'wall_shadow', person_shadow(), 'a person\'s shadow standing on a wall, 1 block. Pivot 8,0,8.')
    return out


if __name__ == '__main__':
    print('\n'.join(main(sys.argv[1])))
