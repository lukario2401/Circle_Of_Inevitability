"""The small pictures of the Pathway, drawn flat and then made solid (Thing.badge):

    DESIRES    name -> (colour, drawing): the picture that stands over a head and fills up from below. plate desire_NAME_0 .. _4
    MATCHES    name -> (colour, drawing): what somebody can be made to fall in love with. plate match_NAME

A new desire or match is one drawing and one line in its table.
"""
import math

import numpy as np
from PIL import Image

from kit import art, plate

Ink, blur, ramp, picture = art.Ink, art.blur, art.ramp, art.picture
SIZE = 24


def _ink():
    return Ink(SIZE, SIZE, units=(24, 24))


# ------------------------------------------------------------------ desires: a coin, bread, a ribbon, a lamp, a laurel, a ring, a running foot, a page

def coin():
    i = _ink().oval(12, 12, 9.6)
    i.oval(12, 12, 7.2, width=1.1, fill=0)
    i.line([(12, 17), (12, 9)], 1.3, fill=0).line([(12, 11), (9, 8.6)], 1.1, fill=0).line([(12, 11), (15, 8.6)], 1.1, fill=0)
    return i


def bread():
    i = _ink().blob([(2.5, 15), (3, 10), (7, 6.5), (12, 5.5), (17, 6.5), (21, 10), (21.5, 15), (19, 18.5), (12, 19), (5, 18.5)])
    for x in (7, 11.6, 16.2):
        i.line([(x + 1.6, 8), (x - .4, 12.4)], 1.2, fill=0)
    return i


def ribbon():
    i = _ink().blob([(12, 10.5), (7, 5), (3, 5.5), (2.5, 10), (4, 14), (8, 13)])
    i.blob([(12, 10.5), (17, 5), (21, 5.5), (21.5, 10), (20, 14), (16, 13)])
    i.poly([(10.5, 11), (13.5, 11), (9, 22), (8, 19), (5, 20)]).poly([(10.5, 11), (13.5, 11), (19, 20), (16, 19), (15, 22)])
    i.oval(12, 10.8, 2.6, 2.9)
    i.arc(6.4, 9.4, 2, 2.4, 0, 360, 1.0, fill=0).arc(17.6, 9.4, 2, 2.4, 0, 360, 1.0, fill=0)
    return i


def lamp():
    i = _ink().poly([(7, 4), (17, 4), (20, 13), (4, 13)]).dot(12, 4, 1.8).oval(12, 14.6, 3.2, 2.4)
    for a in (-52, -22, 8):
        x, y = math.sin(math.radians(a)), math.cos(math.radians(a))
        i.line([(12 + x * 5.6, 15 + y * 4), (12 + x * 9.4, 15 + y * 8)], 1.4)
    i.line([(12 + 7.4, 17.5), (12 + 11, 20)], 1.4)
    return i


def laurel():
    i = _ink()
    for side in (-1, 1):
        pts = [(12 + side * 9.4 * math.sin(math.radians(a)), 12 + 9 * math.cos(math.radians(a))) for a in range(12, 160, 8)]
        i.line(pts, 1.1)
        for a in range(30, 156, 21):
            x, y = 12 + side * 9.4 * math.sin(math.radians(a)), 12 + 9 * math.cos(math.radians(a))
            for out in (-1, 1):
                t = math.radians(a + out * 32)
                i.blob([(x, y), (x + side * math.sin(t) * 2 + out * .9, y + math.cos(t) * 2 - .9), (x + side * math.sin(t) * 3.6, y + math.cos(t) * 3.6 - 2),
                        (x + side * math.sin(t) * 2 - out * .6, y + math.cos(t) * 2 + .5)])
    return i.dot(12, 21, 1.6)


def ring():
    i = _ink().oval(12, 15, 7.2, width=2.7)
    i.poly([(8.2, 7.4), (10.2, 3.6), (13.8, 3.6), (15.8, 7.4), (12, 11)])
    i.line([(8.6, 7.4), (15.4, 7.4)], .8, fill=0).line([(10.6, 4), (12, 10)], .7, fill=0).line([(13.4, 4), (12, 10)], .7, fill=0)
    return i


def foot():
    i = _ink().poly([(9, 3), (15, 3), (14.4, 11), (17, 13.6), (21.4, 14.8), (22, 18), (9.6, 18), (8.4, 16)])
    i.line([(9.4, 20), (22, 20)], 1.3)
    i.line([(1.5, 8), (7, 8)], 1.2).line([(3, 12), (7, 12)], 1.2).line([(1.5, 16), (6, 16)], 1.2)
    i.line([(9.6, 5.4), (14.8, 5.4)], .8, fill=0)
    return i


def page():
    i = _ink().poly([(1.5, 5), (8, 4), (11.4, 6), (11.4, 20), (8, 18.4), (1.5, 19)]).poly([(22.5, 5), (16, 4), (12.6, 6), (12.6, 20), (16, 18.4), (22.5, 19)])
    for y in (8, 11, 14):
        i.line([(3.6, y), (9.4, y - .2)], 1.25, fill=0).line([(14.6, y - .2), (20.4, y)], 1.25, fill=0)
    return i


def heart():
    return _ink().blob([(12, 7.5), (15.5, 4), (20.5, 5), (22, 9.5), (19.5, 14), (12, 21.5), (4.5, 14), (2, 9.5), (3.5, 5), (8.5, 4)])


def envy():
    i = _ink().blob([(1.5, 12), (6, 6.5), (12, 4.8), (18, 6.5), (22.5, 12), (18, 17.5), (12, 19.2), (6, 17.5)])
    i.oval(12, 12, 5.4, fill=0)
    i.oval(12, 12, 3.6).oval(12, 12, 1.0, 2.8, fill=0)
    return i


def crown():
    i = _ink().poly([(3, 19), (2, 6), (7.4, 11), (12, 3.5), (16.6, 11), (22, 6), (21, 19)])
    i.line([(3.4, 16.2), (20.6, 16.2)], 1.0, fill=0)
    return i.dot(2.4, 5, 1.5).dot(12, 3, 1.6).dot(21.6, 5, 1.5)


DESIRES = {  # in the order of the table of desires: Greed, Gluttony, Infatuation, Applause, Fulfilment, Possession, Survival, Knowledge
    'greed': ('D8B04A', coin), 'gluttony': ('C8893C', bread), 'infatuation': ('E98BB0', ribbon), 'applause': ('F6E27A', lamp),
    'fulfilment': ('6FA35B', laurel), 'possession': ('C45AD8', ring), 'survival': ('5EC8C0', foot), 'knowledge': ('A8C4F0', page),
    'love': ('E8406C', heart), 'envy': ('8CD63C', envy), 'domination': ('F0C860', crown),     # authorities: nothing to reach
}
LEVELS = 5


def _mask(ink):
    return np.asarray(ink.img.resize((SIZE, SIZE), Image.LANCZOS)) > 110


def _rim(mask):
    grown = mask.copy()
    for dy, dx in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        grown |= np.roll(np.roll(mask, dy, 0), dx, 1)
    return grown & ~mask


def _shaded(mask, color, fill=1.0):
    """The picture in its colour up to 'fill' of its height; above that only its dim shape."""
    base = art.rgb(color)
    y, x = np.mgrid[0:SIZE, 0:SIZE].astype(float)
    rows = np.where(mask.any(1))[0]
    top, low = rows.min(), rows.max() + 1
    lit = y >= low - (low - top) * fill - .01
    light = 1.22 - .5 * ((x + y) / (2 * SIZE))
    full = np.clip(base[None, None] * light[..., None], 0, 255)
    dim = np.array([74, 62, 80], float) * (1.12 - .3 * (y / SIZE))[..., None]
    out = np.where(lit[..., None], full, dim)
    above = np.roll(mask, 1, 0) == 0
    out = np.where((mask & lit & above)[..., None], np.clip(out + 60, 0, 255), out)
    if 0 < fill < 1:                                                   # the line it has risen to
        line = mask & lit & ~np.roll(lit, 1, 0)
        out = np.where(line[..., None], 255, out)
    rim = _rim(mask)
    out = np.where(rim[..., None], np.array([30, 16, 24], float), out)
    a = np.where(mask | rim, 255, 0)
    return Image.fromarray(np.dstack([out, a]).astype('uint8'), 'RGBA')


for _name, (_color, _draw) in DESIRES.items():
    for _level in range(LEVELS):
        def _made(color=_color, draw=_draw, level=_level):
            return _shaded(_mask(draw()), color, level / (LEVELS - 1))
        _made.__name__ = f'desire_{_name}_{_level}'
        plate(_made)


# ------------------------------------------------------------------ what one can fall in love with

def m_somebody():
    return _ink().oval(9, 12, 6.2, width=2.4).oval(15.4, 12, 6.2, width=2.4)


def m_killing():
    i = _ink().poly([(19.5, 2.5), (22, 2.5), (21.5, 5.5), (10, 17), (7, 14)])
    i.line([(5, 13), (11.4, 19.4)], 2.2).line([(7.6, 16.6), (3.2, 21)], 2.4).dot(3, 21, 1.8)
    return i


def m_death():
    i = _ink().blob([(12, 2.5), (17.4, 4.6), (19, 10), (19, 19), (5, 19), (5, 10), (6.6, 4.6)])    # a grave stone
    i.line([(12, 7), (12, 15)], 1.8, fill=0).line([(8.8, 9.6), (15.2, 9.6)], 1.8, fill=0)
    return i.line([(2, 21), (22, 21)], 2.4)


def m_silence():
    i = _ink().blob([(12, 3.5), (16.6, 6), (17.6, 13), (21, 17.5), (3, 17.5), (6.4, 13), (7.4, 6)]).dot(12, 20.4, 2.2).dot(12, 3, 1.5)
    i.line([(3, 3), (21, 21)], 3.4, fill=0)
    return i.line([(3.8, 3), (21.8, 21)], 1.6)


def m_ground():
    i = _ink().line([(12, 2), (12, 12)], 3.4).line([(2, 20.5), (22, 20.5)], 1.8)
    for pts in ([(12, 10), (8, 14), (7, 20)], [(12, 10), (16, 14), (17, 20)], [(12, 11), (12, 16), (11, 20)], [(9, 13), (4, 14.6), (3, 18)], [(15, 13), (20, 14.6), (21, 18)]):
        i.line(pts, 1.8)
    return i


def m_sky():
    i = _ink().oval(7, 15, 4.6).oval(13, 12, 6).oval(18, 15.6, 4).poly([(6, 15), (18, 15), (18, 19.6), (6, 19.6)])
    return i.line([(12, 8), (12, 1.6)], 1.6).line([(9, 4.6), (12, 1.6), (15, 4.6)], 1.6)


def m_fire():
    i = _ink().blob([(12, 1.5), (16, 8), (18.6, 6.5), (20.5, 14), (17, 21), (12, 22.5), (7, 21), (3.5, 15), (6, 9), (8.6, 12)])
    i.blob([(12.4, 11), (15.4, 16), (14, 20), (10.4, 20), (9, 16.4)], fill=0)
    return i


def m_victory():
    i = _ink().poly([(6, 3), (18, 3), (16.6, 11), (13.6, 14), (10.4, 14), (7.4, 11)]).line([(12, 13), (12, 18)], 2.6).poly([(7, 18), (17, 18), (18.4, 22), (5.6, 22)])
    return i.arc(6, 7, 4, 3.4, 90, 270, 1.5).arc(18, 7, 4, 3.4, -90, 90, 1.5)


def m_lightning():
    return _ink().poly([(14, 1.5), (4.5, 13.5), (10.5, 13.5), (8, 22.5), (20, 9), (13.5, 9), (18, 1.5)])


def m_arrows():
    i = _ink()
    for x, y in ((6, 4), (12, 2), (18, 4)):
        i.line([(x, y + 3), (12 + (x - 12) * .25, 20)], 1.4).poly([(x, y - .6), (x - 2.6, y + 4.4), (x + 2.6, y + 4.4)])
    return i.oval(12, 20.4, 3, 1.8)


def m_weight():
    i = _ink().poly([(6, 9), (18, 9), (21.5, 22), (2.5, 22)]).oval(12, 6, 3.8, width=2.2)
    i.line([(8, 15.6), (16, 15.6)], 1.6, fill=0)
    return i


def m_distance():
    i = _ink().oval(12, 12, 10, width=1.8).oval(12, 12, 5.6, width=1.4)
    return i.dot(12, 12, 2.2)


def m_luck():
    i = _ink()
    for dx, dy in ((0, -1), (1, 0), (0, 1), (-1, 0)):
        for side in (-1, 1):
            i.oval(12 + dx * 5.4 + dy * side * 2.3, 11 + dy * 5.4 + dx * side * 2.3, 3.2)
        i.poly([(12, 11), (12 + dx * 5.4 - dy * 3.4, 11 + dy * 5.4 - dx * 3.4), (12 + dx * 5.4 + dy * 3.4, 11 + dy * 5.4 + dx * 3.4)])
    i.line([(3, 2), (21, 20)], .7, fill=0).line([(21, 2), (3, 20)], .7, fill=0)
    return i.line([(12, 11), (16, 19), (18, 23)], 1.3)


MATCHES = {
    'somebody': ('E98BB0', m_somebody), 'killing': ('C8323C', m_killing), 'death': ('8E7AA8', m_death), 'silence': ('B8C4D8', m_silence),
    'ground': ('A87A4A', m_ground), 'sky': ('9CCCF4', m_sky), 'fire': ('F89030', m_fire), 'victory': ('E8C050', m_victory),
    'lightning': ('F8F070', m_lightning), 'arrows': ('C8D0DC', m_arrows), 'weight': ('8A8F9C', m_weight), 'distance': ('6ED0C0', m_distance),
    'luck': ('6CC850', m_luck),
}

for _name, (_color, _draw) in MATCHES.items():
    def _made(color=_color, draw=_draw):
        return _shaded(_mask(draw()), color)
    _made.__name__ = 'match_' + _name
    plate(_made)
