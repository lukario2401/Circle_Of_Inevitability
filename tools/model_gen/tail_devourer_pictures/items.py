"""The items of the Tail Devourer pathway, 16 x 16, in the manner of the game's own food: no black lines, few colours, a dark edge at the
lower right and a lighter one at the upper left.

python3 tools/model_gen/tail_devourer_pictures/items.py src/main/resources/assets/circle_of_inevitability [folder for a contact sheet]

  textures/item/tail_devourer_cut_ID.png     a cut of a creature; ID: the tastes (Tastes), silverfish and evoker
  textures/item/tail_devourer_dish_ID.png    a dish; ID: the ten signature dishes, field, beyonder

To add one: a function under @item('cut_ID') that returns an Image. piece(shape, COLORS) makes a lit, grained lump of any shape (an Ink(16),
one unit a pixel; five colours from the darkest to the lightest); pixels(image, {'RRGGBB': 'x,y x,y x-X,y'}) sets single pixels.
"""
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
if HERE not in sys.path:
    sys.path.insert(0, HERE)

from brush import *  # noqa: E402,F403
from brush import Ink, OILS, blur, grid, ramp, rgb, stack  # noqa: E402

ITEM = {}

# five colours each, the darkest first
RED_MEAT = ('4E1016', '86222A', 'B63A3C', 'D85E54', 'F29A86')
COOKED = ('32160C', '5C2E16', '86481F', 'AE6A34', 'D69A5C')
IVORY = ('786650', 'A89474', 'D2C2A0', 'EEE4CA', 'FFFFFF')
CHITIN = ('1E1214', '3A2628', '5A4240', '7E645C', 'A88C7E')
COPPERS = ('4C2210', '7A401E', 'A86234', 'CE8A50', 'F6C890')
TIMBER = ('2A170C', '4C2E18', '6E4626', '8E6238', 'B0844E')
IRONS = ('26222C', '484450', '6E6A76', '9A96A2', 'D4D0DA')
CHINA = ('8C8078', 'B8AEA4', 'DED6CA', 'F4EEE4', 'FFFFFF')
GLASSES = ('4A6470', '7E9EA8', 'B4CED2', 'DCECEC', 'FFFFFF')


def new():
    return Ink(16)


def item(name):
    def take(fn):
        ITEM['tail_devourer_' + name] = fn
        return fn
    return take


def piece(shape, colors, seed=1, grain=.5, across=False, rim=True):
    """A lump of something. grain: how streaky it is; across: the streaks run from the lower left to the upper right (as in the game's meat)."""
    m = (shape.mask if isinstance(shape, Ink) else shape) > .5
    b = blur(m.astype(float), 1.5)
    gy, gx = np.gradient(b)
    rnd = np.random.RandomState(seed)
    n = rnd.rand(16, 16)
    if across:
        n = (n + np.roll(np.roll(n, 1, 0), -1, 1) + np.roll(np.roll(n, 2, 0), -2, 1)) / 3
        n = (n - n.min()) / (n.max() - n.min())
    t = .5 + (gx + gy * 1.25) * 1.5 + (n - .5) * grain
    tone = np.clip((t * 3.2 + 1).round().astype(int), 1, 4)
    if rim:
        p = np.pad(m, 1)
        light, shade = ~p[:-2, 1:-1] | ~p[1:-1, :-2], ~p[2:, 1:-1] | ~p[1:-1, 2:]
        tone = np.where(light, 1, tone)
        tone = np.where(shade, 0, tone)
    c = np.array([rgb(x) for x in colors])[tone]
    return Image.fromarray(np.dstack([c, m * 255.]).round().astype('uint8'), 'RGBA')


def pixels(image, spots):
    """spots {'RRGGBB': '3,4 5,6 2-5,9'}"""
    for color, where in spots.items():
        c = tuple(int(v) for v in rgb(color)) + (255,)
        for spot in where.split():
            x, y = spot.split(',')
            a, b = (x.split('-') + x.split('-'))[:2]
            for i in range(int(a), int(b) + 1):
                image.putpixel((i, int(y)), c)
    return image


# ------------------------------------------------------------------ cuts

@item('cut_livestock')
def livestock():
    """A good steak with its rim of fat."""
    fat = piece(new().blob([(2.0, 10.6), (3.0, 7.0), (6.6, 3.4), (11.0, 2.2), (14.0, 4.4), (13.4, 8.4), (10.0, 11.4), (6.0, 13.8), (3.0, 13.2)]), ('A87A5E', 'D8B090', 'F0D8BC', 'FCF0DC', 'FFFFFF'), 2, .2)
    lean = piece(new().blob([(3.6, 10.6), (4.6, 7.6), (7.6, 4.8), (10.8, 3.8), (12.4, 5.2), (11.6, 8.0), (8.8, 10.0), (5.8, 12.0), (4.0, 12.0)]), ('8E2430', 'A8323A', 'C44A48', 'DC6E62', 'F0A090'), 7, 1.0, True)
    return pixels(stack(fat, lean), {'F4E6CC': '9,6 8,7 8,6 7,8', 'C8A888': '9,7 7,9'})


@item('cut_spider')
def spider():
    """One leg, jointed, with a pale end."""
    legs = new().line([(3.4, 13.0), (5.4, 6.6), (9.6, 3.6)], lambda t: 3.6 - 1.0 * t).line([(9.6, 3.6), (12.8, 7.4), (13.4, 13.6)], lambda t: 2.9 - 2.1 * t)
    return pixels(piece(legs, CHITIN, 5, .5), {'F0D8C0': '2-3,13 3,12', 'C89C84': '4,13 2,12 3,14', '1E1214': '8,1 11,2 14,7 3,8 12,4', 'D8303E': '9,3', '7E645C': '6,5 7,4'})


@item('cut_skeleton')
def skeleton():
    """A marrow bone."""
    shaft = piece(new().line([(5.6, 10.4), (11.2, 4.6)], 6.2).dot(12.0, 2.9, 1.9).dot(13.2, 5.0, 1.9), IVORY, 3, .25)
    face = piece(new().oval(5.2, 10.8, 3.6, 3.6), ('A89474', 'D2C2A0', 'EEE4CA', 'FFFFFF', 'FFFFFF'), 3, .1)
    marrow = piece(new().oval(5.2, 10.8, 2.0, 2.0), ('8A4434', 'A85C46', 'C87E60', 'E0A484', 'F0C4A4'), 4, .4)
    return stack(shaft, face, marrow)


@item('cut_zombie')
def zombie():
    """Green where it should be brown."""
    m = piece(new().blob([(2.0, 9.6), (3.8, 5.4), (7.4, 3.0), (11.6, 2.6), (14.0, 5.0), (13.0, 9.0), (9.8, 12.0), (5.6, 13.8), (2.6, 12.6)]), ('26321E', '3E5230', '5C7446', '7E9862', 'A8C08A'), 9, 1.1, True)
    return pixels(m, {'7A2C30': '6,6 7,5 6,7 9,8 10,7 9,9', 'A84A44': '7,6 10,8', 'F0E6CC': '4,9 5,9 4,10 5,10', 'B8A488': '6,10 5,11', '26321E': '8,12'})


@item('cut_creeper')
def creeper():
    """A round green roast with a fuse in it. Do not flambé."""
    m = piece(new().blob([(2.6, 9.6), (4.0, 6.4), (7.4, 5.2), (11.0, 6.2), (12.6, 9.4), (11.4, 12.8), (7.6, 14.4), (4.0, 13.2)]), ('20441E', '3A6E30', '569648', '7EBC66', 'B4E094'), 12, 1.2)
    return pixels(m, {'0E1A0E': '5,9 5,10 6,9 9,9 9,10 10,9 7,11 8,11 7,12 8,12', '8A7A64': '9,5 10,4 10,3', '5E5040': '11,3', 'F7AC40': '12,2 11,1 13,3 13,1', 'FFF4B8': '12,1', 'DC621E': '14,2 12,3'})


@item('cut_slime')
def slime():
    """A slice of jelly that is still wobbling."""
    m = new().poly([(2, 5), (4, 3), (13, 3), (14, 4), (14, 12), (12, 14), (3, 14), (2, 13)])
    core = new().poly([(5, 7), (11, 7), (11, 12), (5, 12)])
    return pixels(stack(piece(m, ('3A6A34', '5E9A4E', '84BE6C', 'A4D68A', 'C8F0AC'), 3, .1), piece(core, ('4A8240', '4A8240', '5E9A4E', '5E9A4E', '6CAA5A'), 3, .2)),
                  {'F4FFE4': '4,5 5,5 4,6', 'C8F0AC': '4-12,4 3,5 3,6 3,7', '20401C': '6,8 9,8 8,10', '84BE6C': '12,13', '5E9A4E': '13,11'})


@item('cut_enderman')
def enderman():
    """Long, dark, and not quite here."""
    m = piece(new().line([(2.8, 13.0), (12.6, 3.6)], lambda t: 3.4 + .9 * SIN(t * math.pi)), ('08050A', '181020', '2A1E34', '40304E', '5E4A70'), 6, .9, True)
    return pixels(m, {'E090F0': '8,7 9,7', 'FFE4FF': '8,8', 'B050C8': '5,10 11,4 6,11', 'D070E0': '3,7 13,9 6,2 11,12 1,10', '7A3A8E': '2,5 14,7 9,14 4,4', 'C4A0C8': '2,13 3,13 2,12', '80607E': '3,14 1,12'})


@item('cut_blaze')
def blaze():
    """A chop that never went out."""
    rod = piece(new().line([(2.4, 13.6), (7.4, 8.6)], 2.0), ('9A5210', 'C87A1C', 'F0AC38', 'FFD868', 'FFF4B0'), 2, .3)
    m = piece(new().blob([(6.0, 8.6), (6.2, 5.0), (8.6, 2.8), (12.2, 2.4), (13.8, 4.8), (13.0, 8.2), (10.4, 10.4), (7.6, 10.4)]), ('7A200C', 'B4400F', 'E27A1E', 'F8AE3C', 'FFE07C'), 8, 1.2)
    return pixels(stack(rod, m), {'FFF6C8': '9,5 10,6 9,6', 'F7AC40': '14,1 12,1 5,4 15,6 13,10', 'DC621E': '4,2 15,3 11,12 7,1'})


@item('cut_witch')
def witch():
    """The nose. The wart is the best part."""
    m = piece(new().blob([(6.2, 1.8), (9.4, 1.6), (10.4, 5.0), (11.8, 8.6), (13.6, 11.2), (12.2, 13.8), (9.8, 13.2), (7.6, 14.4), (5.4, 13.4), (3.0, 13.4), (2.8, 10.8), (4.8, 8.0), (5.6, 5.0)]), ('6E4234', '9C6A54', 'C4927A', 'DCB49C', 'F4DCC8'), 4, .5)
    return pixels(m, {'3A1E1C': '5,12 6,12 10,12 11,12', '6A8A3E': '9,8 10,8', '96B45A': '9,7', '486228': '10,9', '26321A': '9,6'})


@item('cut_guardian')
def guardian():
    """A slice across, skin, spikes and all."""
    m = piece(new().oval(8, 8.4, 5.4, 5.0), ('1C4648', '2E6A68', '4A8E88', '76B4A6', 'AEDCCC'), 5, .5)
    meat = piece(new().oval(8, 8.4, 3.8, 3.4), ('C88A74', 'E0A88E', 'F0C4AA', 'FADCC8', 'FFF0E4'), 11, .8)
    return pixels(stack(m, meat), {'E88A40': '7-8,2 13,4 14,8 13,12 3,12 2,4 1,8 7-8,14 3,5 12,4 13,7 13,8 13,11 3,11 3,4 2,7 2,8 12,12', 'FFD09A': '7,1 14,3 1,3 0,7', 'B8501E': '15,8 14,13 2,13 8,15', '8A5044': '8,8 7,8', 'FFFFFF': '7,7', 'E0907A': '9,10 6,10 10,7'})


@item('cut_shulker')
def shulker():
    """Served in the shell."""
    shell = piece(new().poly([(1, 8), (15, 8), (14, 12), (11, 15), (5, 15), (2, 12)]), ('3C2244', '5E3C68', '845C90', 'A880B2', 'D0B0D8'), 5, .5)
    meat = piece(new().blob([(3.0, 8.6), (4.0, 5.4), (6.8, 3.6), (9.8, 3.8), (12.2, 5.6), (13.0, 8.6), (10.6, 10.2), (5.4, 10.2)]), ('98884C', 'BEB074', 'DCD29A', 'F2ECC0', 'FFFFEE'), 6, .5)
    return pixels(stack(shell, meat), {'4E3250': '6,6 10,6', '98884C': '7,8 8,8 9,8', 'D0B0D8': '1,8 2,9 14,8', '3C2244': '5,12 8,13 11,12 5,13 11,13', 'A880B2': '3,10 12,10'})


@item('cut_phantom')
def phantom():
    """Mostly wing."""
    m = new().poly([(2, 14), (1, 11), (3, 6), (7, 2), (14, 1), (15, 3), (13, 5), (13.5, 8), (10.5, 8), (10, 11), (7, 10.6), (6, 13.4)])
    return pixels(piece(m, ('1E264A', '34407A', '4E5E9A', '7484BC', 'A8B6E0'), 8, .7), {'D8DCEC': '3,12 4,11 5,9 6,7 8,5 10,4 12,2 13,2', 'A8AEC8': '3,13 5,10 6,8 7,6 9,4 11,3', 'E0A898': '2,12 2,13', 'B87468': '3,14', '26305A': '9,8 8,9 11,6 12,5'})


@item('cut_breeze')
def breeze():
    """A roll of cold air, sliced."""
    m = piece(new().oval(8, 8.4, 6.2, 5.8), ('4E5A94', '7480B8', 'A0ACDC', 'CAD4F4', 'F4F8FF'), 5, .3)
    return pixels(m, {'5C68A4': '5-9,5 4,6 4,7 4,8 4,9 5,10 6-10,11 11,10 11,9 11,8 10,7 7-9,7 6,8 7,9 8,9', 'FFFFFF': '5-8,4 7,8 8,8 5,6 5,7', 'E4ECFF': '6,10 7,10 9,10', 'CAD4F4': '14,2 1,3 2,13', 'A0ACDC': '15,2 13,2 0,3 3,13'})


@item('cut_wither_skeleton')
def wither_skeleton():
    """Ribs, burnt long before the kitchen."""
    ribs = new()
    for x, y in ((3.6, 6.4), (7.0, 5.2), (10.4, 4.0)):
        ribs.curve([(x, y), (x + 2.2, y + 2.4), (x + 2.6, y + 5.4), (x + 1.2, y + 8.0)], 1.9)
    ribs.line([(2.2, 6.8), (12.4, 3.2)], 3.0)
    return pixels(piece(ribs, ('121016', '28262E', '44424C', '66646F', '94929E'), 5, .6), {'B8B4C0': '3,5 6,4 9,3', '7A3E34': '4,14 8,13 11,12', 'B06A54': '4,13 7,13 11,11', '6E2A28': '4,7 7,6 10,5', '94929E': '6,9 10,8 13,7'})


@item('cut_warden')
def warden():
    """It hums if you hold it to your ear."""
    m = piece(new().blob([(2.0, 9.4), (3.4, 5.4), (7.0, 3.2), (11.4, 3.2), (13.8, 6.0), (13.2, 10.2), (10.2, 13.0), (6.0, 13.8), (2.8, 12.4)]), ('04121A', '0A2430', '143A48', '225464', '3C7682'), 9, .9, True)
    return pixels(m, {'3CE0D4': '5,6 6,7 7,7 8,6 9,6 10,7 7,8 7,9 6,10 11,8 8,10 9,11', 'B0FFF4': '7,7 9,6 6,10', '1C8E92': '5,5 10,6 11,9 5,10 7,10 9,12 4,7', 'E8D8A8': '12,4 13,3', 'A89868': '13,4 14,3'})


# two that have no taste and only go into a signature dish

@item('cut_silverfish')
def silverfish():
    """All of it. They are small."""
    body = new().curve([(2.6, 13.0), (5.4, 11.0), (8.0, 8.0), (11.8, 4.4)], lambda t: 1.0 + 4.4 * t ** .8)
    return pixels(piece(body, ('2E3038', '50545E', '7C828C', 'A8AEB6', 'DCE0E4'), 5, .3), {'50545E': '8,6 9,7 10,8 5,9 6,10 7,11 11,3 12,5', '2E3038': '10,9 7,12', 'DCE0E4': '9,5 7,8 11,4', '140B12': '12,3 13,5', 'A8AEB6': '1,14 2,14 14,1 15,3 4,8 12,9 8,13 5,6'})


@item('cut_evoker')
def evoker():
    """The tongue, grey, tied with gold. It has said a great deal."""
    m = piece(new().blob([(2.2, 12.0), (3.2, 8.6), (7.0, 5.4), (10.6, 2.6), (13.8, 3.0), (13.8, 6.4), (10.6, 9.8), (6.8, 13.4), (3.4, 14.2)]), ('4A3A44', '6E5A66', '94808A', 'B4A2A8', 'D8CACC'), 6, .5, True)
    return pixels(m, {'6E5A66': '5,11 6,10 7,9 8,8 4,12', '5A4854': '6,11 7,10 8,9', 'EABC50': '9,4 10,5 11,6 12,7', 'FFF2BC': '9,3 10,4', 'B67C22': '11,7 12,8 13,8', '3E7A4E': '8,3', '7CC08A': '8,2'})


# ------------------------------------------------------------------ dishes

def bowl(colors, soup, seed=4, top=7):
    """A bowl in the manner of the stews of the game."""
    b = piece(new().poly([(1, top + 1), (15, top + 1), (14, top + 5), (11, top + 7), (5, top + 7), (2, top + 5)]), colors, 5, .4)
    s = piece(new().oval(8, top + 1.2, 6.6, 1.9), soup, seed, .8, rim=False)
    rim = np.asarray(new().oval(8, top + 1.0, 7.4, 2.4).mask > .5) & ~np.asarray(new().oval(8, top + 1.2, 6.2, 1.8).mask > .5)
    return stack(b, s, piece(rim.astype(float), (colors[1], colors[2], colors[3], colors[3], colors[4]), 5, .2, rim=False))


def dish(colors=CHINA, band='A8324A', y=11.0):
    """A plate from a little above."""
    p = piece(new().oval(8, y, 7.6, 3.6), colors, 3, .1)
    line = np.asarray(new().oval(8, y, 6.4, 2.7, width=.8).mask > .5)
    c = np.zeros((16, 16, 4), 'uint8')
    c[line] = tuple(int(v) for v in rgb(band)) + (255,)
    return stack(p, Image.fromarray(c, 'RGBA'))


@item('dish_ice_lemon_fish')
def ice_lemon_fish():
    fish = grid(('................', '................', '............kk..', '...kkkkkk..kook.', '..kLLllook.kok..', '.kLwlolookkook..', '.kLkllolloooik..', '.kllolloliiook..', '..kiilliikkiok..', '...kkkkkk..kiok.', '............kk..'),
                {'k': '6E2418', 'o': 'C86444', 'l': 'E48E68', 'L': 'F8BE9C', 'i': 'A84A34', 'w': 'FFFFFF'})
    fish.putpixel((3, 6), (20, 11, 18, 255))
    plate_ = pixels(dish(y=11.0), {'E8FAFA': '2,12 3,12 12,12', 'A8D4DE': '2,13 3,13 13,12 12,13', '7ABACA': '4,13 13,13'})
    out = Image.new('RGBA', (16, 16))
    out.alpha_composite(plate_)
    out.alpha_composite(fish, (0, 1))
    return pixels(out, {'C89A20': '6-8,1 5,2 9,2 5,3 9,3 6-8,4', 'F0CC40': '6-8,2 6,3 8,3', 'FFF6B0': '7,3 6,2'})


@item('dish_vampires_consomme')
def vampires_consomme():
    return pixels(bowl(('0E0A12', '221A28', '3A2E40', '5A4A60', '8E7E94'), ('5A0A16', '7A1220', '9C2030', 'C43C48', 'F07C80')), {'FFFFFF': '8,6 8,7', 'D8E4F0': '7,8 8,8 9,8 7,7', 'A8BCD0': '9,7 8,9', 'E0B858': '5,11 6,11 9,11 10,11 7,12 8,12 4,11 11,11', 'C8B8B8': '5,4 4,3 5,2 11,4 12,3 11,2'})


@item('dish_moonlit_steak')
def moonlit_steak():
    m = piece(new().blob([(2.4, 9.0), (4.0, 5.6), (8, 4.4), (12.0, 5.4), (13.6, 8.6), (11.6, 11.4), (7.8, 12.2), (4.0, 11.4)]), ('220E12', '3E1C1E', '5E2E2A', '82483C', 'AC7058'), 6, .8, True)
    return pixels(stack(dish(('2E3454', '4E5880', '7884B0', 'A4B0D8', 'D8E0FA'), 'D8E0FA', 10.8), m), {'F4F8FF': '8,5 7,6 6,7 6,8 7,9 8,10', 'C8D4F8': '9,5 7,7 7,8 8,9 9,10 10,10', '8E9CD0': '8,6 6,9 7,10', 'D8E4FF': '3,2 13,3 8,1'})


@item('dish_black_insect_cordial')
def black_insect_cordial():
    glass = piece(new().blob([(6.2, 5.6), (9.8, 5.6), (12.6, 8.2), (13.0, 12.0), (11.0, 14.8), (5.0, 14.8), (3.0, 12.0), (3.4, 8.2)]).poly([(6, 2.6), (10, 2.6), (10, 6.6), (6, 6.6)]), GLASSES, 3, .1)
    drink = piece(new().blob([(5.0, 8.4), (11.0, 8.4), (12.0, 10.8), (10.6, 13.8), (5.4, 13.8), (4.0, 10.8)]), ('6A3410', '8E4E18', 'B87428', 'DCA044', 'F6D080'), 4, .3)
    return pixels(stack(glass, drink), {'5C3820': '7-8,0', '8E5E36': '6-7,1 6,2', 'B0844E': '7,1 7,2', '6E4626': '8-9,1 8-9,2', '0A0509': '8,9 7-8,10 7-8,11 7-8,12 5,9 6,10 5,11 6,11 5,13 6,12 10,9 9,10 10,11 9,11 10,13 9,12', '5C5268': '7,10 7,11', 'FFFFFF': '4,9 4,10 6,4'})


@item('dish_clear_broth')
def clear_broth():
    b = bowl(CHINA, ('A87830', 'C89848', 'E4C070', 'F6E0A0', 'FFFBE0'), 7)
    return pixels(b, {'A8324A': '3,11 4,12 5-10,12 11,12 12,11', 'C49AE4': '8,3 8,4 8,5 8,6 11,5 11,6', 'F8E8FF': '7,4 7,5 10,6', '8A58B0': '9,4 9,5 9,6 9,7 8,7 11,7', '5C3488': '7,7 7,6 10,7 8,2', 'C77B43': '3-5,6', 'FAD09A': '4,5', '8C4C24': '6,6 5,5 3,7', 'F2EAD8': '4,7 4,8'})


@item('dish_the_judges_roast')
def the_judges_roast():
    board = piece(new().poly([(0, 12), (16, 12), (15, 15), (1, 15)]), TIMBER, 4, .7)
    m = piece(new().blob([(1.2, 10.4), (2.4, 7.6), (6.0, 6.2), (11.0, 6.2), (14.4, 8.4), (14.6, 11.4), (12.0, 13.6), (4.4, 13.6), (1.8, 12.8)]), COOKED, 8, .5)
    return pixels(stack(board, m), {'F0E0C0': '3,8 4,9 4,10 4,11 3,12 7,8 8,9 8,10 8,11 7,12 11,7 12,8 12,9 12,10 12,11 11,12', '181018': '6-9,1 5-10,2 5-10,3 5-10,4 6-9,5 7-8,6', '4A3C48': '7,1 6,2 9,2 5,3 6,4 8,5', '7A6A78': '7,2 6,3', 'E0C860': '7-8,3 8,2', '4A5E2C': '4,5 11,5 4,4', '7C9048': '3,4 11,4 12,4 5,5 10,5'})


@item('dish_twins_stew')
def twins_stew():
    return pixels(bowl(TIMBER, ('7A3414', '9C4A1C', 'C06C2C', 'DE9446', 'F6C47C'), 6), {'FFFFFF': '3-6,7 3-6,8 9-12,7 9-12,8 4-5,6 10-11,6', 'D8D0C4': '4-5,9 10-11,9 6,8 12,8', 'F4AC34': '4-5,7 4-5,8 10-11,7 10-11,8', 'FFE488': '4,7 10,7', 'C87A18': '5,8 11,8', '7C9048': '7,6 8,9', 'C4D088': '8,6', 'C8B8A8': '5,4 4,3 5,2 11,4 12,3 11,2'})


@item('dish_heart_of_the_deep')
def heart_of_the_deep():
    h = piece(new().poly([(3, 2), (6, 2), (8, 4), (10, 2), (13, 2), (14, 3), (14, 7), (9, 12), (7, 12), (2, 7), (2, 3)]), ('04141C', '0E303C', '1C4E5A', '347480', '6CB0B2'), 7, .25)
    return pixels(stack(dish(CHINA, 'EABC50', 11.8), h), {'5CF0DC': '7,5 7,6 8,7 8,8 7,9 8,10 6,6 5,5 9,6 10,5 9,8 10,8', 'D0FFF4': '7,6 8,8', '1C4E5A': '6,0 6,1 10,0 9,1', '6CB0B2': '5,0 9,0 5,1'})


@item('dish_dragon_ragout')
def dragon_ragout():
    b = bowl(('120E18', '261E2E', '40344C', '62526E', '9484A2'), ('5A1658', '7E2676', 'A83E9A', 'D070C0', 'F8B8EC'), 9)
    return pixels(b, {'8E6AA0': '4,6 3,7 5,7 7,6 9,6 11,6 12,7 8,6', 'C8A4D4': '4,7 8,5 7,7 11,7 7,5', 'F4E0FA': '3,6 7,5 11,6', '5A3A6A': '5,8 9,7 12,8 8,8', 'F070D8': '5,11 6,11 9,11 10,11', 'D070C0': '5,4 4,3 5,2 5,1 10,4 11,3 10,2 10,1', 'FFC8F0': '4,2 11,2 5,3 10,3', '8A2A80': '6,3 9,3'})


@item('dish_teachers_pot_roast')
def teachers_pot_roast():
    pot = piece(new().poly([(2, 8), (14, 8), (13, 13), (12, 15), (4, 15), (3, 13)]), IRONS, 4, .3)
    m = piece(new().dot(5.6, 6.2, 3.0), COOKED, 5, .5)
    return pixels(stack(m, pot), {'6E6A76': '0-1,9 14-15,9 2-13,8', '9A96A2': '1-14,7', '484450': '0-1,10 14-15,10', 'F2EAD8': '14,2 14,3 13,4 13,5 13,6 14,4', 'A8324A': '10-13,1 10-13,2 9-12,3 9-12,4 9-12,5 9-12,6', '74192E': '10,1 10,2 9,3 9,4 9,5 9,6', 'E2787E': '11,1', 'EABC50': '11,3 11,4 10,4', 'D8AC58': '2,6 3,6 8,6', 'F8E0A0': '2,5', 'A87830': '3,5 8,7 2,7'})


@item('dish_field')
def field():
    pan = piece(new().dot(7, 9, 6.2), IRONS, 4, .2)
    dip = piece(new().dot(7, 9, 4.6), ('16121A', '1E1A22', '2A262E', '36323C', '443E4A'), 4, .3)
    m = piece(new().blob([(3.2, 9.0), (5.0, 6.4), (8.4, 6.0), (10.8, 8.2), (9.8, 11.0), (6.6, 12.0), (4.0, 11.2)]), COOKED, 6, .8, True)
    return pixels(stack(pan, dip, m), {'6E4626': '12,3 13,2 14,1 11,4', '8E6238': '12,2 13,1 11,3', '4C2E18': '13,3 14,2 15,1 12,4', '32160C': '5,8 6,9 7,10 7,7 8,8 9,9', '7C9048': '3,11 4,12 10,11', 'C4D088': '4,11', 'FFFFFF': '6,8 8,9'})


@item('dish_beyonder')
def beyonder():
    """Aspic in the colour of the Stomach, and something in it that shines."""
    m = new().poly([(2, 12), (3, 6), (5, 3), (11, 3), (13, 6), (14, 12)])
    v, u = np.mgrid[0:16, 0:16] / 15.
    wave = ramp(((u * .8 + v * 1.05 + .12 * np.sin(v * 9)) * 1.15) % 1, *OILS)
    lump = np.asarray(piece(m, ('505050', '7C7C7C', '9C9C9C', 'B8B8B8', 'E0E0E0'), 3, .1)).astype(float)
    lump[..., :3] = np.clip(lump[..., :3] / 200. * wave, 0, 255)
    return pixels(stack(dish(y=11.8), Image.fromarray(lump.round().astype('uint8'), 'RGBA')), {'4A1E2C': '7,3 6,5 6,4 8,4 5,6 9,6 4,6 10,6 4,8 10,8 5,9 9,9 6,10 8,10 7,11 8,5 6,9 8,9', 'FFFFFF': '7,7 4,5', 'FFF2BC': '7,6 7,8 6,7 8,7', 'EABC50': '7,4 7,5 7,9 7,10 4-5,7 9-10,7 6,6 8,6 6,8 8,8'})


# ------------------------------------------------------------------ everything

def main(assets, sheets=None):
    folder = os.path.join(assets, 'textures/item')
    os.makedirs(folder, exist_ok=True)
    made = {name: draw() for name, draw in ITEM.items()}
    for name, image in made.items():
        image.save(os.path.join(folder, name + '.png'))
    if sheets:
        from generate import wall
        wall([(n.replace('tail_devourer_', ''), i) for n, i in made.items()], 10, 9, real=(1, 2, 3), back=(139, 139, 139, 255)).save(os.path.join(sheets, 'items.png'))
    return made


if __name__ == '__main__':
    print(len(main(*sys.argv[1:3])), 'files')
