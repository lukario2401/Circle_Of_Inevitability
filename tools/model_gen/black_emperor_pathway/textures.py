"""What the new Black Emperor models are painted with. Materials (32 x 32, one shared picture, 2 texture pixels a model pixel) and plates
(pictures of their own). The Pathway's colours: tarnished gold #9C7A2E (its own: the Justiciar's brass gone black with age), black #0E0C12,
old paper #E9E0C8 with ink #1B1A22, cold silver #C7CCD6, eyes in dark red #7A1F2B. Pictures of laws, lines and worlds: emblems.py.
"""
import math

import numpy as np
from PIL import Image, ImageDraw

from kit import CELL, art, material, moving, paints, plate
from letters import LETTERS

ramp, soft_noise, picture = art.ramp, art.soft_noise, art.picture
mix, smooth, solid, brushed, noise, grain, U, V = paints.mix, paints.smooth, paints.solid, paints.brushed, paints.noise, paints.grain, paints.U, paints.V
TAU = math.tau

GOLD, BLACK, PAPER, INK, SILVER, RED = '9C7A2E', '0E0C12', 'E9E0C8', '1B1A22', 'C7CCD6', '7A1F2B'


def rgb(h, a=255):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (a,)


def bumps(z, k=1.0):
    """How a height field catches light from the upper left."""
    gy, gx = np.gradient(z)
    return (gx + gy * 1.3) * k


def _soft(seed, *colors, scale=8, k=.7):
    return solid(noise(scale, seed) * k + soft_noise(CELL, CELL, 1.4, seed + 1) * (1 - k), *colors)


def _cloth(seed, *colors, folds=2.5):
    fold = .5 + .5 * np.sin((U * folds + (noise(10, seed) - .5) * .8) * TAU)
    weave = ((np.arange(CELL)[:, None] + np.arange(CELL)[None, :]) % 2) * .06
    return solid(fold * .6 + noise(5, seed + 1) * .25 + weave, *colors)


def _hair(seed, *colors, curl=1.6, long=3):
    """Curly hair: strands that run down and wind as they go."""
    z = soft_noise(CELL * long, CELL * long, 4.2, seed, wrap=True)
    y, x = np.mgrid[0:CELL, 0:CELL]
    w = np.sin(y / CELL * TAU * 3 + soft_noise(CELL, CELL, 9, seed + 1, wrap=True) * 6) * curl
    t = z[(y * 1) % (CELL * long), ((x + w).astype(int) * long) % (CELL * long)]
    ringlets = .5 + .5 * np.sin((x / CELL * 6 + np.sin(y / CELL * TAU * 3) * .22 + soft_noise(CELL, CELL, 7, seed + 2, wrap=True)) * TAU)
    return solid(t * .5 + ringlets * .42 + .02, *colors)


# ------------------------------------------------------------------ materials: gold, silver, iron

@material
def gold(seed):
    return brushed(seed, '2A1E08', '5C4616', GOLD, 'CDA94E', 'F2DE96')


@material
def gold_dark(seed):
    return brushed(seed, '150F06', '32250C', '5C4619', '8A6C2A')


@material
def gold_bright(seed):
    return _soft(seed, '97732A', 'C49E45', 'E4C677', 'F8E8B4', scale=5)


@material
def silver(seed):
    return brushed(seed, '3C414C', '737A88', SILVER, 'EEF1F6', 'FFFFFF')


@material
def silver_dark(seed):
    return brushed(seed, '1A1C22', '363A44', '5C626F', '8C93A1')


@material
def black_iron(seed):
    return brushed(seed, '050408', BLACK, '201C28', '3B3546', '6A6276')


@material
def iron(seed):
    return brushed(seed, '15161A', '2C2E36', '494D58', '6E737F')


# ------------------------------------------------------------------ materials: stone

@material
def black_stone(seed):
    c = noise(9, seed) * .45 + soft_noise(CELL, CELL, 1.6, seed + 1) * .25
    vein = np.exp(-(np.abs(noise(7, seed + 3) - .5) / .02) ** 2) * .3
    return solid(c + vein, '060508', BLACK, '1D1A24', '34303E', '575064')


@material
def black_edge(seed):
    return solid(noise(6, seed) * .5 + (1 - V) * .3, '16131C', '2A2634', '463F54', '6B6280')


@material
def black_rough(seed):
    z = noise(5, seed) * .6 + soft_noise(CELL, CELL, 1.5, seed + 2) * .4
    return solid(.35 + bumps(z, 3) + (z - .5) * .4, '050407', '110E16', '221E2A', '3A3446')


@material
def ruled_stone(seed):
    """Black stone with the straight gold lines of a page of law cut into it."""
    base = np.asarray(black_stone(seed)).astype(float)
    line = (np.arange(CELL)[:, None] % 8 == 3) * (noise(4, seed + 4) > .3)
    return picture(mix(base[..., :3], np.array(rgb('8A6C2A')[:3], float), line.astype(float) * .9), np.ones((CELL, CELL)))


@material
def ruled_gold(seed):
    """Tarnished gold with black lines."""
    base = np.asarray(gold(seed)).astype(float)
    line = np.broadcast_to((np.arange(CELL)[:, None] % 8 == 3), (CELL, CELL))
    return picture(mix(base[..., :3], np.array(rgb('1A1408')[:3], float), line.astype(float) * .85), np.ones((CELL, CELL)))


@material
def rubble(seed):
    z = noise(6, seed) * .6 + soft_noise(CELL, CELL, 1.6, seed + 2) * .4
    return solid(.4 + bumps(z, 3) + (z - .5) * .5, '2C2A2E', '4C494E', '6E6A6E', '928D90', 'B4AFB0')


@material
def dust(seed):
    return _soft(seed, '7C7264', '9C9080', 'BDB2A0', 'D8CFBE', scale=5)


@material
def earth(seed):
    return _soft(seed, '1E1610', '35281C', '4E3C2A', '6A543C', scale=4)


@material
def moon(seed):
    return _soft(seed, '8C8E96', 'AEB0B8', 'CFD1D8', 'EDEEF2', scale=7)


@material
def moon_dark(seed):
    return _soft(seed, '4A4B54', '666873', '85878F', scale=6)


# ------------------------------------------------------------------ materials: paper, ink, wax, wood

@material
def paper(seed):
    return _soft(seed, 'CFC4A4', 'DDD2B4', PAPER, 'F6F0DE', scale=12, k=.75)


@material
def paper_edge(seed):
    line = np.broadcast_to((np.arange(CELL)[:, None] % 3 == 0) * .35, (CELL, CELL))
    return solid(noise(9, seed) * .4 + .45 - line, '7E7358', 'A89C7C', 'CDC2A2', 'EAE2C8')


@material
def paper_old(seed):
    return _soft(seed, '7A6A48', '9C8A62', 'BCAB82', 'D2C49E', scale=6)


@material
def ruled_paper(seed):
    base = np.asarray(paper(seed)).astype(float)
    line = np.broadcast_to((np.arange(CELL)[:, None] % 5 == 2), (CELL, CELL)) * (noise(3, seed + 4) > .28)
    return picture(mix(base[..., :3], np.array(rgb(INK)[:3], float), line * .72), np.ones((CELL, CELL)))


@material
def ink(seed):
    return _soft(seed, '08070C', '111018', INK, '2C2A38', scale=8)


@material
def ink_red(seed):
    return _soft(seed, '4A0E18', RED, 'A83040', 'CC5560', scale=5)


@material
def wax(seed):
    return solid(noise(5, seed) * .5 + np.exp(-((U - .3) / .2) ** 2 - ((V - .25) / .2) ** 2) * .5, '3A0A12', '5E141F', RED, 'A8323F', 'E07A7C')


@material
def ember(seed):
    """The red of the eyes and of the crown's stones."""
    return solid(noise(5, seed) * .6 + np.exp(-((U - .35) / .22) ** 2 - ((V - .3) / .22) ** 2) * .6, '4A0D18', RED, 'B8313D', 'F2675C', 'FFC2A8')


@material
def wood(seed):
    return grain(seed, '1E130C', '38241A', '543828', '73503A', rows=4)


@material
def wood_light(seed):
    return grain(seed, '6A4C2C', '8C6A40', 'AF8B58', 'CDAE78', rows=4)


@material
def leather(seed):
    return _soft(seed, '1C0E0C', '34191A', '502628', '6E383A', scale=4)


@material
def rope(seed):
    t = .5 + .5 * np.sin((U * 3 + V * 7) * TAU)
    return solid(t * .6 + .2, '4A3C28', '776244', 'A68C64', 'CDB68A')


@material
def candle(seed):
    return solid(noise(8, seed) * .4 + (1 - V) * .4 + .1, 'B9AD90', 'DACFB4', 'F0E8D2', 'FFFBEE')


# ------------------------------------------------------------------ materials: cloth

@material
def robe(seed):
    return _cloth(seed, '050408', '0E0B14', '1A1622', '2C2638', '40384E')


@material
def robe_in(seed):
    return _cloth(seed, '1C060B', '3A0E17', '5C1822', '7E2832')


@material
def fringe(seed):
    """Silver threads that hang down."""
    s = .5 + .5 * np.sin(U * TAU * 10 + noise(8, seed) * 3)
    return solid(s * .7 + noise(6, seed + 1) * .25, '2E323C', '6A707E', 'A5ACBA', 'E2E6EE')


@material
def glove(seed):
    return _soft(seed, 'B8B6BC', 'D8D6DA', 'F0EEF0', 'FFFFFF', scale=9)


@material
def glove_shade(seed):
    return _soft(seed, '77757F', '96949E', 'B4B2BA', scale=9)


@material
def velvet(seed):
    return _cloth(seed, '1C0509', '430C16', '6C1723', '962A35', 'BE4E52', folds=3)


# ------------------------------------------------------------------ materials: the baboon

@material
def fur(seed):
    return _hair(seed, '030205', '0B090E', '191520', '30293A', '574D66')


@material
def fur_tip(seed):
    return _hair(seed, '0E0B12', '221D2A', '3C3446', '62586F', '8D829B')


@material
def skin_dark(seed):
    z = soft_noise(CELL, CELL, 2.6, seed) * .65 + soft_noise(CELL, CELL, 1.2, seed + 1) * .35
    return solid(.42 + bumps(z, 1) * .55 + (z - .5) * .5, '141117', '221E25', '332E37', '453F4A', '5C5562')


@material
def skin_face(seed):
    z = noise(6, seed) * .7 + soft_noise(CELL, CELL, 1.5, seed + 1) * .3
    return solid(.4 + bumps(z, 2) + (z - .5) * .3, '1C161C', '382E36', '5A4C54', '826F76', 'A8959A')


@material
def skin_ridge(seed):
    """The bare ridges beside a baboon's nose, here the colour of old wine."""
    r = .5 + .5 * np.sin(V * 5 * TAU)
    return solid(r * .55 + noise(6, seed) * .35, '3A0D15', '641824', '8E2835', 'B4505A')


@material
def nail(seed):
    return solid(noise(7, seed) * .4 + (1 - V) * .4, '08070A', '1A171C', '383238', '6C6468')


@material
def fang(seed):
    return solid(noise(8, seed) * .4 + (1 - V) * .45, 'A08C66', 'CDBE9A', 'EDE4CC', 'FFFCF0')


@material
def mouth(seed):
    return _soft(seed, '120408', '280A12', '45141D', scale=6)


# ------------------------------------------------------------------ materials: shadow, ash, air and light (light: for .unshaded() models)

@material
def shadow(seed):
    return solid(noise(9, seed) * .8, '030204', '09070C', '120F17')


@material
def shadow_thin(seed):
    t = noise(7, seed)
    return solid(t * .8, '030204', '09070C', '15121C', alpha=np.clip(.62 + t * .34, 0, 1))


@material
def smoke(seed):
    t = noise(5, seed) * .7 + soft_noise(CELL, CELL, 2, seed + 1) * .3
    return solid(t, '17141D', '2B2734', '464053', alpha=np.clip(.16 + t * .5, 0, 1))


@material
def dust_air(seed):
    t = noise(5, seed) * .7 + soft_noise(CELL, CELL, 2, seed + 1) * .3
    return solid(t, '9C9080', 'BDB2A0', 'E0D8C8', alpha=np.clip(.1 + t * .5, 0, 1))


@material
def wind(seed):
    s = .5 + .5 * np.sin((V * 4 + noise(10, seed) * .8) * TAU)
    return solid(s, 'A8AEBC', 'D4D8E2', 'FFFFFF', alpha=np.clip(s ** 2 * .5 + .1, 0, 1))


@material
def ash(seed):
    return _soft(seed, '34323A', '55525B', '7C7881', 'A5A1A9', scale=3)


@material
def ash_pale(seed):
    return _soft(seed, '79767E', '9B98A0', 'BFBCC3', 'DDDBE0', scale=4)


@material
def rot(seed):
    z = noise(4, seed)
    hole = noise(2.4, seed + 5) > .74
    c = np.asarray(solid(z * .8, '0B0A0C', '1B1A1C', '312E30', '4B4648')).copy()
    c[hole] = (4, 3, 5, 255)
    return Image.fromarray(c)


@material
def light(seed):
    return _soft(seed, 'EBC765', 'FFE59C', 'FFF6D6', 'FFFFFF', scale=6)


@material
def light_gold(seed):
    return _soft(seed, 'B98F35', 'DDB551', 'F6DA85', 'FFF1BC', scale=6)


@material
def light_thin(seed):
    t = noise(6, seed)
    return solid(t, 'DDB551', 'F6DA85', 'FFF1BC', alpha=np.clip(.22 + t * .4, 0, 1))


@material
def light_silver(seed):
    return _soft(seed, 'A9B1C2', SILVER, 'E8ECF3', 'FFFFFF', scale=6)


@material
def light_red(seed):
    return _soft(seed, RED, 'B8313D', 'EE6A5E', 'FFC9B4', scale=6)


@material
def flame(seed):
    return solid((1 - V) * .3 + noise(6, seed) * .6, 'D86A1C', 'F2A030', 'FFD86A', 'FFFBE0')


@material
def flame_soul(seed):
    return solid((1 - V) * .3 + noise(6, seed) * .6, '3C1420', '7A2A38', 'C8606A', 'FFD8CC')


@material
def water(seed):
    w = .5 + .5 * np.sin((V * 3 + np.sin(U * TAU) * .3 + noise(8, seed) * .6) * TAU)
    return solid(w * .7 + noise(6, seed) * .3, '2E6A9A', '5CA0CC', '9CD2EC', 'F0FBFF', alpha=.78)


@material
def glass(seed):
    e = np.maximum(np.exp(-U * CELL / 3), np.exp(-(1 - U) * CELL / 3))
    e = np.maximum(e, np.maximum(np.exp(-V * CELL / 3), np.exp(-(1 - V) * CELL / 3)))
    shine = np.exp(-((U + V - .7) / .07) ** 2) * .6 + np.exp(-((U + V - .95) / .03) ** 2) * .4
    return solid(np.clip(.4 + e * .4 + shine, 0, 1), '8FA0B4', 'C7CCD6', 'F4F7FB', alpha=np.clip(.16 + e * .3 + shine * .7, 0, 1))


@material
def glass_rose(seed):
    shine = np.exp(-((U + V - .7) / .08) ** 2) * .6
    return solid(np.clip(.4 + noise(8, seed) * .2 + shine, 0, 1), 'A83A5E', 'E078A0', 'FFC8DC', alpha=np.clip(.62 + shine * .4, 0, 1))


# ------------------------------------------------------------------ materials: flowers and other nice things

@material
def stem(seed):
    return _soft(seed, '16240F', '2A421C', '42622C', '638844', scale=4)


@material
def rose_black(seed):
    return solid(noise(7, seed) * .45 + (1 - V) * .45, '040305', '110C12', '2A1620', '5A2230', '9C4650')


@material
def dove(seed):
    return _soft(seed, 'C4C6D0', 'E0E2E8', 'F4F5F8', 'FFFFFF', scale=8)


@material
def dove_shade(seed):
    return _soft(seed, '8A8E9C', 'AAAEBB', 'C8CBD4', scale=8)


@material
def orange(seed):
    return _soft(seed, 'B4601E', 'DC8A34', 'F4B45C')


@material
def emerald(seed):
    shine = np.exp(-((U + V - .7) / .12) ** 2)
    return solid(noise(6, seed) * .5 + shine * .5, '0A4A28', '17864A', '3CC878', 'A8F6C6', 'F0FFF6')


@material
def diamond(seed):
    shine = np.exp(-((U + V - .7) / .12) ** 2)
    return solid(noise(6, seed) * .5 + shine * .5, '1E6E7C', '3CA8B4', '86E2E4', 'E0FFFF')


for _n, _c in {'petal_red': ('6E1420', 'A8283A', 'DC5460', 'FFA8A8'), 'petal_blue': ('28407E', '4A6CB8', '8AAAE4', 'D8E8FF'), 'petal_sun': ('A8640E', 'E09C1E', 'F8CC48', 'FFF0A0'),
               'petal_violet': ('42246A', '6E48A0', 'A67CD4', 'DCC0F4'), 'petal_white': ('BEBCCC', 'DCDAE6', 'F4F3F8', 'FFFFFF'), 'petal_pink': ('9A3C66', 'CE6C96', 'F0A2C0', 'FFDCE8')}.items():
    def _petal(seed, c=_c):
        return solid(noise(7, seed) * .45 + (1 - V) * .45, *c)
    _petal.__name__ = _n
    material(_petal)


# ------------------------------------------------------------------ materials: tiles

def _tile(seed, *colors, mark=None):
    base = np.asarray(solid(.45 + (noise(8, seed) - .5) * .5, *colors)).astype(float)
    y, x = np.mgrid[0:CELL, 0:CELL]
    rim = (x < 2) | (y < 2)
    low = (x > CELL - 3) | (y > CELL - 3)
    base[rim, :3] = base[rim, :3] * .6 + 255 * .4 * (np.array(rgb(colors[-1])[:3]) / 255)
    base[low, :3] *= .62
    return picture(base[..., :3], np.ones((CELL, CELL)))


@material
def tile_pale(seed):
    return _tile(seed, 'BDB292', 'D6CBAC', PAPER)


@material
def tile_black(seed):
    return _tile(seed, '0A080D', '17141D', '2B2634')


@material
def tile_back(seed):
    return _tile(seed, '2A1E08', '5C4616', GOLD)


# ------------------------------------------------------------------ plates

def _draw(w, h, paint, big=4, back=(0, 0, 0, 0)):
    """paint(d, k) draws on a picture 'big' times as large; k = pixels of the small picture."""
    img = Image.new('RGBA', (w * big, h * big), back)
    paint(ImageDraw.Draw(img), big)
    return img.resize((w, h), Image.LANCZOS)


def _cut(img, at=100):
    """Hard edges: a pixel is there or it is not (see-through edges sort badly in the game)."""
    a = np.asarray(img).copy()
    a[..., 3] = np.where(a[..., 3] > at, 255, 0)
    return Image.fromarray(a)


def lettering(img, text, x, y, color, k=1, space=1, middle=True):
    """Pixel capitals onto a picture, their top at y; x: the middle (or the left end)."""
    width = (sum(len(LETTERS[t].split()[0]) + space if t != ' ' else 4 for t in text) - space) * k
    at = int(x - width / 2) if middle else int(x)
    px = img.load()
    for t in text:
        if t == ' ':
            at += 4 * k
            continue
        rows = LETTERS[t].split()
        for r, row in enumerate(rows):
            for q, p in enumerate(row):
                if p == '#':
                    for a in range(k):
                        for b in range(k):
                            xx, yy = at + q * k + a, int(y) + r * k + b
                            if 0 <= xx < img.width and 0 <= yy < img.height:
                                px[xx, yy] = color
        at += (len(rows[0]) + space) * k
    return img


def text_width(text, space=1):
    return sum(len(LETTERS[t].split()[0]) + space if t != ' ' else 4 for t in text) - space


def paper_sheet(w, h, seed=1, edge=True, *, colors=('BDB08C', 'D6CBAC', PAPER, 'F6F0DE')):
    t = soft_noise(w, h, 14, seed) * .6 + soft_noise(w, h, 2, seed + 1) * .25 + .12
    y, x = np.mgrid[0:h, 0:w]
    if edge:
        d = np.minimum(np.minimum(x, w - 1 - x), np.minimum(y, h - 1 - y))
        t = t - np.exp(-d / 1.6) * .45
    return picture(ramp(np.clip(t, 0, 1), *colors), np.ones((h, w))).copy()


def black_sheet(w, h, seed=1):
    t = soft_noise(w, h, 12, seed) * .5 + soft_noise(w, h, 2, seed + 1) * .25
    return picture(ramp(np.clip(t, 0, 1), '060508', BLACK, '1D1A24', '34303E'), np.ones((h, w))).copy()


def ruled(img, x0, x1, y0, y1, step, color, seed=0, gaps=.12, thick=1):
    """Lines of small print between y0 and y1: words of ink with gaps between them."""
    rnd = np.random.RandomState(seed)
    px = img.load()
    for row, y in enumerate(range(int(y0), int(y1), step)):
        x = x0
        end = x1 if rnd.rand() > .3 else x1 - (x1 - x0) * rnd.rand() * .4
        while x < end:
            w = 2 + int(rnd.rand() * 7)
            for a in range(int(x), int(min(end, x + w))):
                for b in range(thick):
                    if rnd.rand() > gaps * .4:
                        px[a, y + b] = color
            x += w + 1 + int(rnd.rand() * 1.5)
    return img


@plate
def page():
    img = paper_sheet(48, 64, 3)
    lettering(img, 'LAW', 24, 6, rgb(INK))
    return ruled(img, 6, 42, 19, 58, 4, rgb('3A3742'), 5)


@plate
def page_fist():
    """A page of a book of precedents: small print, and the print of the fist that did it first."""
    img = ruled(paper_sheet(48, 64, 8), 6, 42, 6, 60, 4, rgb('4A4650'), 9)
    d = ImageDraw.Draw(img)
    for x, y, w, h in ((12, 26, 6, 9), (19, 24, 6, 11), (26, 24, 6, 11), (33, 26, 5, 9), (13, 37, 22, 9), (7, 34, 6, 9)):
        d.rounded_rectangle([x, y, x + w, y + h], 2, fill=rgb(RED))
    return img


@plate
def page_script():
    return ruled(paper_sheet(48, 64, 12), 5, 43, 6, 60, 3, rgb('45414C'), 13)


@plate
def fur_wide():
    """The baboon's coat, hung over a whole body: curls that run down, darker between them."""
    w, h = 128, 128
    y, x = np.mgrid[0:h, 0:w].astype(float)
    a = soft_noise(w, h, 11, 5, wrap=True)
    wave = np.sin(y / h * TAU * 6 + a * 7) * 3.4
    s = soft_noise(w * 4, h, 3.4, 6, wrap=True)
    strands = s[y.astype(int), ((x + wave) * 4).astype(int) % (w * 4)]
    locks = .5 + .5 * np.sin(((x + wave) / w * 15 + soft_noise(w, h, 16, 7, wrap=True) * 1.6) * TAU)
    rows = (y / h * 9 + soft_noise(w, h, 10, 8, wrap=True) * 1.8) % 1
    t = strands * .42 + locks * .3 + (1 - rows) ** 2 * .3 - .06
    return picture(ramp(np.clip(t, 0, 1), '020103', '08060B', '15111B', '2A2434', '4C4359', '776B87'), np.ones((h, w)))


def _curl_plate(w, h, seed, colors, curls=7, thick=2.3):
    """A lock of curly hair, its root above, ending in curls."""
    rnd = np.random.RandomState(seed)

    def paint(d, k):
        for layer in range(3):
            for i in range(curls):
                x0 = w * (.12 + .76 * (i + rnd.rand() * .7) / curls)
                end = h * (.66 + .3 * rnd.rand()) * (1 if layer else .9)
                pts, phase, amp = [], rnd.rand() * TAU, 1.0 + rnd.rand() * 1.4
                top = (.02 + .16 * rnd.rand()) * h                       # no straight edge where they begin
                for s in range(26):
                    t = s / 25
                    x = x0 + (w / 2 - x0) * .25 * t + math.sin(phase + t * 9) * amp * (.3 + t)
                    pts.append((x * k, (top + t * (end - top)) * k))
                cx, cy, r = pts[-1][0] / k, pts[-1][1] / k, 1.6 + rnd.rand()
                side = 1 if rnd.rand() > .5 else -1
                pts += [((cx + side * (r - r * math.cos(q))) * k, (cy + r * math.sin(q)) * k) for q in np.linspace(.3, 4.6, 12)]
                shade = colors[min(len(colors) - 1, layer + int(rnd.rand() * 2))]
                d.line(pts, fill=rgb(shade), width=int(thick * k * (1.25 - layer * .25)), joint='curve')
    a = np.asarray(_cut(_draw(w, h, paint), 90)).astype(float)
    a[..., :3] *= np.clip(.42 + np.linspace(0, 1.5, h), 0, 1)[:, None, None]      # dark at the root, so that it grows out of the coat
    return Image.fromarray(a.astype(np.uint8), 'RGBA')


@plate
def curls():
    return _curl_plate(32, 32, 4, ('08060B', '15111B', '262030', '40384D'))


@plate
def curls_tip():
    return _curl_plate(32, 32, 9, ('15111B', '2A2434', '4C4359', '776B87'))


@plate
def curls_long():
    return _curl_plate(32, 64, 14, ('08060B', '15111B', '2A2434', '50475E'), curls=8)


@plate
def eye_red():
    """The emperor's eye: dark red, a slit of light."""
    def paint(d, k):
        d.polygon([(x * k, y * k) for x, y in ((0, 8), (6, 3), (13, 2), (20, 4), (24, 8), (18, 13), (10, 14), (4, 12))], fill=rgb('0A0507'))
        d.ellipse([5 * k, 2.6 * k, 18 * k, 13.6 * k], fill=rgb(RED))
        d.ellipse([7.4 * k, 4.4 * k, 15.6 * k, 12 * k], fill=rgb('D2483F'))
        d.ellipse([10.2 * k, 3.6 * k, 12.9 * k, 12.8 * k], fill=rgb('160407'))
        d.ellipse([8 * k, 4.6 * k, 10.6 * k, 7.2 * k], fill=rgb('FFE2C4'))
    return _cut(_draw(24, 16, paint))


@plate
def clock_face():
    """A clock whose numbers have stopped agreeing with each other."""
    img = paper_sheet(64, 64, 21, edge=False)

    def paint(d, k):
        for i in range(12):
            a = TAU * i / 12 + (.2 if i in (2, 7) else 0)
            r0 = 20 if i % 3 else 17
            d.line([((32 + math.sin(a) * r0) * k, (32 - math.cos(a) * r0) * k), ((32 + math.sin(a) * 25) * k, (32 - math.cos(a) * 25) * k)], fill=rgb(INK), width=int((1.6 if i % 3 else 2.6) * k))
        for r, w in ((29, 1.4), (12, .8)):
            d.ellipse([(32 - r) * k, (32 - r) * k, (32 + r) * k, (32 + r) * k], outline=rgb('5C4616'), width=int(w * k))
    img.alpha_composite(_draw(64, 64, paint))
    a = np.asarray(img).copy()
    y, x = np.mgrid[0:64, 0:64] + .5
    a[np.hypot(x - 32, y - 32) > 31.5] = 0
    return Image.fromarray(a)


@plate
def moon_face():
    w = 96
    y, x = np.mgrid[0:w, 0:w].astype(float)
    t = .72 + (soft_noise(w, w, 16, 3) - .5) * .5 + (soft_noise(w, w, 3, 4) - .5) * .2
    rnd = np.random.RandomState(5)
    for _ in range(26):
        cx, cy, r = rnd.rand() * w, rnd.rand() * w, 2 + rnd.rand() ** 2 * 10
        q = np.hypot(x - cx, y - cy) / r
        shade = ((x - cx) + (y - cy)) / (r * 1.6)
        t += np.where(q < 1, -.16 + shade * .16, 0) + np.exp(-((q - 1.05) / .12) ** 2) * .14
    alpha = np.hypot(x + .5 - w / 2, y + .5 - w / 2) < w / 2 - .5
    return picture(ramp(np.clip(t, 0, 1), '3E3F48', '71737D', 'A4A6AF', 'D2D4DA', 'F4F5F8'), alpha.astype(float))


@plate
def door_leaf():
    """A tall black leaf: sunk panels, ruled lines, a keyhole that is nobody's."""
    img = black_sheet(48, 96, 31)

    def paint(d, k):
        for y0, y1 in ((5, 30), (35, 56), (61, 90)):
            d.rectangle([5 * k, y0 * k, 43 * k, y1 * k], outline=rgb(GOLD), width=int(1.5 * k))
            d.rectangle([8 * k, (y0 + 3) * k, 40 * k, (y1 - 3) * k], outline=rgb('3B3546'), width=k)
            for y in range(y0 + 7, y1 - 5, 4):
                d.line([(11 * k, y * k), (37 * k, y * k)], fill=rgb('5C4616'), width=k)
    img.alpha_composite(_draw(48, 96, paint))
    return img


@plate
def tile_wrong():
    """The face of a tile that has turned: black, its line the wrong way."""
    img = black_sheet(16, 16, 41)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=rgb('5C4616'))
    d.line([(3, 12), (12, 3)], fill=rgb('CDA94E'), width=2)
    return img


@plate
def tile_right():
    img = paper_sheet(16, 16, 42)
    d = ImageDraw.Draw(img)
    for y in (4, 7, 10, 13):
        d.line([(3, y - 1), (12, y - 1)], fill=rgb('6A6470'))
    return img


@plate
def tile_red():
    img = black_sheet(16, 16, 43)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=rgb(RED))
    d.line([(3, 3), (12, 12)], fill=rgb('E05A52'), width=2)
    d.line([(3, 12), (12, 3)], fill=rgb('E05A52'), width=2)
    return img
