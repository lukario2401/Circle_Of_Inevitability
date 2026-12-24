"""What the world believes for a minute (EverlastingFxCreeds): for each of the six creeds a tablet and its sign.

    tablet_ID        a tablet 26 units wide and 46 high, of the creed's own stone, its relief cut right through, writing under it. Front and back alike
    sign_creed_ID    the relief alone, 20 units wide: over heads, on the horizon

IDs: peace, each, devotion, asceticism, despair, martyrdom (EverlastingCreeds). The reliefs are the pictures of its menu (pictures.py: CHOICE).
"""
import math

import numpy as np

from emblems import script
from highest import named
from kit import Over, Thing, art, ball, lathe, place, plate
from textures import Plate, blur, picture, soft_noise
from textures_higher import on, veins
from textures_highest import choice_art

TAU = math.tau
WIDE, HIGH = 13.0, 42.0

# each creed: its stone from shadow to shine, what shines in its writing, what runs through it
STONE = {
    'peace': (('6E7896', 'AEB8D2', 'E4EAF8', 'FFFFFF'), 'FFFFFF', '8E9ABC'),
    'each': (('3A2230', '7A4A62', 'B27C96', 'F0C8D8'), 'FF9C9C', '2A1420'),
    'devotion': (('5E2C34', 'A45C62', 'DC9C98', 'FFE4DA'), 'FFE08A', 'FFC27A'),
    'asceticism': (('5A4A36', '97815F', 'C9B48E', 'F0E4C6'), '3E3020', '6E5A40'),
    'despair': (('10131F', '2A3042', '4C566E', '8C9AB6'), '9CC4E8', '05070D'),
    'martyrdom': (('8C7856', 'CDBB92', 'F4E8CA', 'FFFFFF'), 'E08A20', 'E8B050'),
}


def _face(id_):
    colors, light, vein = STONE[id_]

    def made():
        p = Plate(26, 42, 4)
        edge = [(13 + x, 42 - y) for x, y in _outline(0)]
        p.raise_(lambda i: i.poly(edge), 1.6, .8)
        p.lower(lambda i: i.poly([(13 + x, 42 - y) for x, y in _outline(1.7)]), 2.4, .8)
        p.raise_(lambda i: i.poly([(13 + x, 42 - y) for x, y in _outline(2.5)]), 1.1, 1.0)
        p.lower(lambda i: i.oval(13, 15.4, 9.4), 1.2, 1.2)                                         # the round field its sign stands in
        ring = p.mask(lambda i: i.oval(13, 15.4, 9.7, width=.5))
        p.light(ring, light, .75)
        text = p.mask(lambda i: [script(i, 4.4 + (k == 3) * 3, y, 17.2 - (k == 3) * 6, .27, 600 + k + len(id_) * 7, 1.9) for k, y in enumerate((28.4, 31.6, 34.8, 38.0))])
        p.z -= .9 * blur(text, .5)
        p.light(blur(text, 1.6), light, .3)
        p.light(text, light, .95)
        v = veins(p.W, p.H, 90 + len(id_), 26, .03)
        if id_ == 'each':                                                                          # it is broken from top to bottom
            crack = p.mask(lambda i: i.line([(13, 0), (12, 6), (14.4, 11), (11.6, 17), (14, 23), (12.2, 29), (13.8, 35), (12.6, 42)], .8))
            p.z -= 4 * crack
            p.light(crack, '1A0A12', .95)
        if id_ == 'despair':
            for k in range(7):                                                                     # wet
                x, y = 3 + k * 3.4, 2 + (k * 5) % 9
                run = p.mask(lambda i: i.line([(x, y), (x + .3, y + 12 + (k * 7) % 16)], .35))
                p.light(run, 'BFD8F0', .5)
        pic = p.paint(*colors, seed=91 + len(id_), rough=.42, fall=.3)
        a = np.asarray(pic).astype(float)
        c = on(a[..., :3], vein, v * .5)
        if id_ == 'asceticism':                                                                    # never polished
            c = on(c, '4A3A28', np.clip((soft_noise(p.W, p.H, 5, 92) - .72) * 5, 0, .8))
        return picture(c, np.ones(v.shape))
    made.__name__ = 'tablet_face_' + id_
    return plate(made)


def _top(x):
    t = min(1, abs(x) / WIDE)
    return HIGH - 13 * t ** 2.6


def _outline(inset):
    side = [(x, _top(x) - inset * (1.1 if abs(x) < 8 else 1)) for x in np.linspace(WIDE - inset, 0, 9)]
    half = [(WIDE - inset, inset)] + side
    return half + [(-x, y) for x, y in half[::-1][1:]]


def _picture(id_):
    """Its sign, with a dark edge all round so that it stands out from anything."""
    def made():
        a = choice_art('creed_' + id_)
        full = np.zeros((34, 34))
        full[1:33, 1:33] = a[..., 3] / 255
        c = np.zeros((34, 34, 3)) + art.rgb('0E0A22')
        c[1:33, 1:33] = a[..., :3] * (a[..., 3:] / 255) + art.rgb('0E0A22') * (1 - a[..., 3:] / 255)
        near = (blur((full > .5).astype(float), .55) > .16)
        return picture(np.clip(c * 1.06 + 4, 0, 255), near.astype(float))
    made.__name__ = 'creed_' + id_
    return plate(made)


def _slab(m, id_):
    n, look = 13, Over('@tablet_face_' + id_, -WIDE, WIDE, 0, HIGH)
    edge = {'peace': 'marble', 'each': 'red_dark', 'devotion': 'copper', 'asceticism': 'marble_rough', 'despair': 'lead_dark', 'martyrdom': 'ivory'}[id_]
    for i in range(n):
        x0, x1 = -WIDE + 2 * WIDE * i / n, -WIDE + 2 * WIDE * (i + 1) / n
        mid = (x0 + x1) / 2
        h = _top(mid)
        low = 0.0
        if id_ == 'asceticism':                                                                   # a corner is gone, and nobody minds
            h -= max(0, (mid - 5)) * 1.7 + (1.2 if i % 3 == 0 and mid > 2 else 0)
        lean = 0
        if id_ == 'each':                                                                         # two halves that want nothing from each other
            lean = 5 if mid > 0 else -5
        with m.turned(place((math.copysign(1.2, mid) if lean else 0, 0, 0), z=-lean)):
            m.brick(f'slab{i}', (x0, low, -2.3), (x1, h, 2.3), look, {s: edge for s in ('up', 'down')} | {'east': look, 'west': look}, [s for s, gone in (('west', 0 < i and abs(mid) < 8), ('east', i < n - 1 and abs(mid) < 8)) if gone and not lean and id_ != 'asceticism'])


def _tablet(id_):
    def build():
        m = Thing(f'the tablet of the creed {id_}, 26 units wide, 46 high, front and back alike. Pivot 8,0,8')
        plinth = {'peace': 'marble', 'each': 'marble_dim', 'devotion': 'marble', 'asceticism': 'marble_rough', 'despair': 'lead_dark', 'martyrdom': 'marble'}[id_]
        m.brick('step', (-16, 0, -5.6), (16, 1.8, 5.6), plinth)
        m.brick('foot', (-14.4, 1.8, -4), (14.4, 4, 4), plinth)
        with m.turned(place((0, 4, 0))):
            _slab(m, id_)
            m.relief('sign', '@creed_' + id_, (0, HIGH - 15.4, 0), 17.4, 7.2)
            if id_ == 'peace':                                                                    # flowers have grown on it
                for k, (x, y, r) in enumerate(((-12.6, 27, 1.9), (-10.2, 33.5, 1.5), (12.4, 25, 1.6), (8.4, 37.6, 1.8), (-13.2, 9, 1.5), (13, 6, 1.9))):
                    for j in range(5):
                        a = TAU * j / 5 + k
                        m.brick(f'petal{k}{j}', (x + r * math.cos(a) - r * .52, y + r * math.sin(a) - r * .52, -3.5 - .06 * j), (x + r * math.cos(a) + r * .52, y + r * math.sin(a) + r * .52, -2.4), 'pale')
                    m.brick(f'heart{k}', (x - r * .42, y - r * .42, -4), (x + r * .42, y + r * .42, -2.6), 'gold')
            elif id_ == 'devotion':                                                               # a crown of rays
                for k in range(9):
                    a = math.radians(-64 + 16 * k)
                    long = 6.4 if k % 2 == 0 else 3.8
                    root = (13.4 * math.sin(a), 28.4 + 14 * math.cos(a), 0)
                    m.blade(f'ray{k}', root, (root[0] + long * math.sin(a), root[1] + long * math.cos(a), 0), 1.6, (0, 0, -1), 'gold', parts=1, thick=1.1, edge='gold_deep')
            elif id_ == 'despair':                                                                # what hangs from it never falls
                for k in range(6):
                    x = -11 + k * 4.4
                    m.slab(f'drip{k}', (x, _top(x) + .4, -2.7), (x, _top(x) - 5 - (k * 5) % 9, -2.7), 1.3, .9, (0, 0, -1), 'lead')
                for s in (-1, 1):
                    m.arch(f'chain{s}', [(s * 13.2, 24, 0), (s * 14.6, 17, 0), (s * 14.2, 10, 0), (s * 15.2, 2, 0)], 1.1, 1.1, 'gray_iron')
            elif id_ == 'asceticism':                                                             # and a rope holds it together
                for k, y in enumerate((23.8, 25.4)):
                    m.brick(f'rope{k}', (-13.7, y - .6, -3), (13.7, y + .6, 3), 'rope')
        if id_ == 'martyrdom':                                                                    # candles, and what has run down from them
            for k, (x, z, h) in enumerate(((-13.6, -4.2, 9), (-10.8, -5, 5.6), (13.6, -4.2, 7), (10.9, -5, 10), (-13.4, 4.4, 7), (13.4, 4.4, 8))):
                lathe(m, f'candle{k}', [(1.15, 1.8 + h), (1.3, 1.8 + h * .5), (1.9, 1.7)], 'ivory', 6, cx=x, cz=z)
                ball(m, f'flame{k}', (x, 1.8 + h + 1.5, z), .95, 'light_voice', 6, 4, tall=1.8)
        return m
    return build


def _alone(id_):
    def build():
        m = Thing(f'the sign of the creed {id_}, 20 units wide, its face to the front. Unshaded. Pivot 8,8,8 = its middle')
        m.relief('sign', '@creed_' + id_, (0, 8, 0), 20, 2.4)
        return m
    return build


for _id in STONE:
    _face(_id)
    _picture(_id)
    named('tablet_' + _id, _tablet(_id))
    named('sign_creed_' + _id, _alone(_id))
