"""Pictures of paper and marks: the pages of the book, the bills of the Acts, stamps, and the rings that lie on the ground."""
import math
import os

import numpy as np
from PIL import Image, ImageDraw

from kit import AUTHORITIES, NIGHT, STAR, look_assets, plate, shining
from textures import TAU, _constellation, _cut, _draw, _over, lettering, paper_sheet, picture, ramp, rgb, ruled, soft_noise, text_width, tint

# ------------------------------------------------------------------ the pages of the book

PAGES = {'white': (('CFCABC', 'E8E4DA', 'FAF8F2', 'FFFFFF'), '3A3F66', 'A9B8F0'), 'yellow': (('B98F2E', 'DDB64C', 'F4DA86', 'FFF0BC'), '5A3C10', 'C08418'),
         'brown': (('4A2E18', '6E4726', '9A6C44', 'C0946A'), '24120A', 'F0C890'), 'black': (('06060A', '11111C', '20203A', '34345C'), 'C8D4FF', '8E6BFF')}


def _page(color, seed):
    sheet, ink, mark = PAGES[color]

    def paint():
        img = ruled(paper_sheet(48, 64, seed, colors=sheet), 6, 42, 26, 58, 4, rgb(ink), seed + 1)

        def star(d, k):
            d.ellipse([15 * k, 4 * k, 33 * k, 22 * k], outline=rgb(ink), width=int(.7 * k))
            _constellation(d, k, [(24, 13)], [], mark, 3.8)
            _constellation(d, k, [(17, 9), (31, 9), (17, 18), (31, 18)], [], ink, .8)
        img.alpha_composite(_draw(48, 64, star))
        return img
    paint.__name__ = 'sheet_' + color
    return plate(paint)


for _i, _c in enumerate(PAGES):
    _page(_c, 300 + _i * 5)


@plate
def book_cover():
    """Night-blue leather: a Door, a star over it, brass corners."""
    w, h = 48, 64
    t = soft_noise(w, h, 9, 321) * .5 + soft_noise(w, h, 1.6, 322) * .35
    base = ramp(np.clip(t, 0, 1), '0C0E28', '1A1F52', '2A3178', '3C4698').astype(float)

    def paint(d, k):
        d.rectangle([3 * k, 3 * k, 45 * k, 61 * k], outline=rgb('B98F45'), width=int(1.1 * k))
        for x, y, sx, sy in ((3, 3, 1, 1), (45, 3, -1, 1), (3, 61, 1, -1), (45, 61, -1, -1)):
            d.polygon([(x * k, y * k), ((x + 9 * sx) * k, y * k), (x * k, (y + 9 * sy) * k)], fill=rgb('DDB969'))
        d.rectangle([16 * k, 27 * k, 32 * k, 52 * k], outline=rgb('DDB969'), width=int(1.3 * k))
        d.pieslice([16 * k, 19 * k, 32 * k, 35 * k], 180, 360, outline=rgb('DDB969'), width=int(1.3 * k))
        d.ellipse([22.4 * k, 34 * k, 25.6 * k, 37.2 * k], fill=rgb('DDB969'))
        d.polygon([(23.2 * k, 36 * k), (24.8 * k, 36 * k), (25.8 * k, 43 * k), (22.2 * k, 43 * k)], fill=rgb('DDB969'))
        _constellation(d, k, [(24, 11)], [], 'DCE6FF', 2.6)
    return _over(base, _draw(w, h, paint))


@plate
def recorded_stamp():
    """I CAME, I SAW, I RECORDED, in violet ink round a star."""
    def paint(d, k):
        for r, t in ((31, 1.6), (28.6, .6), (17, .8)):
            d.ellipse([(32 - r) * k, (32 - r) * k, (32 + r) * k, (32 + r) * k], outline=rgb('5C3FD0'), width=int(t * k))
        _constellation(d, k, [(32, 32)], [], '5C3FD0', 7.4)
    img = _draw(64, 64, paint)
    text = 'I CAME * I SAW * I RECORDED * '
    big = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
    for i, t in enumerate(text):
        if t == ' ':
            continue
        cell = Image.new('RGBA', (9, 11), (0, 0, 0, 0))
        if t == '*':
            ImageDraw.Draw(cell).polygon([(4, 1), (5, 4), (8, 5), (5, 6), (4, 9), (3, 6), (0, 5), (3, 4)], fill=rgb('5C3FD0'))
        else:
            lettering(cell, t, 4.5, 2, rgb('5C3FD0'))
        a = i / len(text) * 360
        turned = cell.resize((27, 33), 0).rotate(-a, Image.BICUBIC, expand=True)
        x, y = 128 + math.sin(math.radians(a)) * 91, 128 - math.cos(math.radians(a)) * 91
        big.alpha_composite(turned, (int(x - turned.width / 2), int(y - turned.height / 2)))
    img.alpha_composite(big.resize((64, 64), Image.LANCZOS))
    return _cut(img, 90)


# ------------------------------------------------------------------ the bills of the Acts: a new Act is one line

ACTS = {                                                               # name: (what stands on the bill, paper, ink)
    'shatter': ('SHATTER', 'ice'), 'burning_mist': ('MIST', 'fire'), 'storm_in_a_jar': ('STORM', 'jar'), 'firedamp': ('DAMP', 'gas'), 'fire_breath': ('BREATH', 'breath'),
    'grease_fire': ('GREASE', 'fire'), 'grapeshot': ('SHOT', 'shot'), 'curtain_call': ('CURTAIN', 'curtain'), 'vanishing_act': ('VANISH', 'hat'), 'encore': ('ENCORE', 'star'),
}


def _bill(name, words, sign, seed):
    def paint():
        img = paper_sheet(72, 96, seed, colors=('B9A878', 'D8C89C', 'F0E4C0', 'FAF2DA'))
        red, dark = rgb('9A2434'), rgb('1A1C34')

        def draw(d, k):
            d.rectangle([2.4 * k, 2.4 * k, 45.6 * k, 61.6 * k], outline=dark, width=int(.9 * k))
            d.rectangle([4.2 * k, 4.2 * k, 43.8 * k, 59.8 * k], outline=red, width=int(.5 * k))
            L = lambda pts, c, w=1.6: d.line([(x * k, y * k) for x, y in pts], fill=c, width=int(w * k), joint='curve')
            P = lambda pts, c: d.polygon([(x * k, y * k) for x, y in pts], fill=c)
            O = lambda x, y, r, c, w=None: d.ellipse([(x - r) * k, (y - r) * k, (x + r) * k, (y + r) * k], fill=None if w else c, outline=c if w else None, width=int((w or 1) * k))
            cy = 39
            if sign == 'ice':
                for i in range(9):
                    a = i / 9 * TAU
                    P([(24 + math.sin(a) * 4, cy - math.cos(a) * 4), (24 + math.sin(a + .2) * 9, cy - math.cos(a + .2) * 9), (24 + math.sin(a) * 16, cy - math.cos(a) * 16), (24 + math.sin(a - .2) * 8, cy - math.cos(a - .2) * 8)], rgb(('3676B4', '64A6DA')[i % 2]))
            elif sign in ('fire', 'breath'):
                if sign == 'fire':
                    P([(12, 53), (9, 42), (15, 34), (16, 40), (21, 24), (27, 34), (29, 28), (37, 40), (37, 50), (32, 54)], red)
                    P([(17, 53), (16, 45), (22, 36), (27, 44), (31, 42), (31, 51), (28, 54)], rgb('E0902C'))
                else:
                    O(12, 34, 5.4, dark)
                    P([(8, 54), (8, 42), (16, 42), (18, 54)], dark)
                    P([(17, 35), (30, 27), (28, 32), (42, 29), (35, 36), (42, 42), (30, 40)], red)
                    P([(20, 35), (30, 32), (36, 35.4), (29, 37)], rgb('E0902C'))
            elif sign == 'jar':
                L([(14, 28), (34, 28)], dark, 2.6)
                d.rounded_rectangle([13 * k, 30 * k, 35 * k, 54 * k], 4 * k, outline=dark, width=int(1.4 * k))
                P([(26, 32), (18, 43), (23, 43), (20, 52), (30, 40), (25, 40), (29, 32)], rgb('C08418'))
            elif sign == 'gas':
                for x, y, r in ((17, 44, 7), (26, 40, 9), (33, 46, 6), (24, 49, 7)):
                    O(x, y, r, rgb('6E8A34'))
                P([(25, 24), (28, 32), (24, 36), (21, 31)], red)
            elif sign == 'shot':
                for i in range(12):
                    x, y = 14 + (i * 7.3) % 26, 30 + (i * 11.7) % 22
                    P([(x, y), (x + 4, y - 1.5), (x + 5, y + 2), (x + 1, y + 3)], dark)
                    L([(x - 6, y + 2.6), (x - 1, y + 1.4)], red, .6)
            elif sign == 'curtain':
                for s in (-1, 1):
                    P([(24 + s * 17, 27), (24 + s * 1, 27), (24 + s * 3, 38), (24 + s * 12, 46), (24 + s * 14, 54), (24 + s * 17, 54)], red)
                    for q in range(3):
                        L([(24 + s * (5 + q * 4), 28), (24 + s * (9 + q * 3), 42), (24 + s * (14 + q), 53)], rgb('5E1220'), .7)
                L([(6, 26.5), (42, 26.5)], rgb('A67C36'), 2)
            elif sign == 'hat':
                P([(15, 48), (33, 48), (35, 30), (13, 30)], dark)
                L([(8, 49.5), (40, 49.5)], dark, 3)
                L([(15.6, 44), (32.4, 44)], red, 2.4)
                _constellation(d, k, [(24, 25), (34, 27), (14, 26)], [], 'B98F45', 1.6)
            else:
                _constellation(d, k, [(24, 40)], [], '9A2434', 8)
                O(24, 40, 14.5, dark, .8)
        img.alpha_composite(_draw(72, 96, lambda d, k: draw(d, k * 1.5)))
        lettering(img, words, 36, 14, dark)
        d = ImageDraw.Draw(img)
        d.line([(12, 30), (59, 30)], fill=red, width=2)
        return img
    paint.__name__ = 'bill_' + name
    return plate(paint)


for _i, (_n, (_w, _s)) in enumerate(ACTS.items()):
    _bill(_n, _w, _s, 340 + _i * 3)


# ------------------------------------------------------------------ rings on the ground: the old pathway's drawings, in their own colours now

OLD_RINGS = {                                                          # ours: (the picture of the old Door pathway, colours dark to light)
    'ring_gate': ('star_gate', ('8E6BFF', STAR, 'FFFFFF')), 'ring_chart': ('constellation', ('4FD1E8', STAR, 'FFFFFF')), 'ring_seal': ('seal_ring', ('6F7FB0', 'A9BBD6', 'FFFFFF')),
    'ring_kingdom': ('door_kingdom', ('B98F45', 'FFE6A6', 'FFFFFF')), 'ring_anchor': ('star_anchor', ('4FD1E8', 'BFF2FC', 'FFFFFF')), 'ring_maze': ('labyrinth', ('5C6CB8', 'A9BBD6', 'FFFFFF')),
}


def _ring(name, old, colors):
    def paint():
        img = Image.open(os.path.join(look_assets(), 'textures/model_fx/key_of_stars', old + '.png')).convert('RGBA')
        a = np.asarray(img).astype(float)
        t = a[..., :3].mean(-1) / 255 * (a[..., 3] / 255)
        return picture(ramp(np.clip(t * 1.1, 0, 1), *colors), np.clip(a[..., 3] / 255 * 1.35, 0, 1))
    paint.__name__ = name
    return plate(shining(paint))


for _n, (_o, _c) in OLD_RINGS.items():
    _ring(_n, _o, _c)
