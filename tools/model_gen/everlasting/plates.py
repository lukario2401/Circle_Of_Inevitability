"""The pictures of everything that is not a gate: signs, cards, cloth, feathers, eyes. Emblems and script: emblems.py."""
import math

import numpy as np

from emblems import GATES, NIGHT, glyph, script, stroke
from kit import art, plate
from textures import Ink, _polar, _rim, blur, edge, flat, glow, grid, metal, mix, picture, ramp, soft_noise, stack

PAPER = ('CDBFA8', 'EFE6D4', 'FFFBF0')
RED = 'B52A34'


def white(h, w):
    return np.full((h, w, 3), 255.)


# ------------------------------------------------------------------ signs: 16 x 16, white metal with a dark rim: the effect tints them

SIGNS = {}


def sign(fn):
    SIGNS[fn.__name__[5:]] = fn

    def made():
        i = Ink(16, units=(16, 16), big=16)
        fn(i)
        m = (i.mask > .46).astype(float)
        return stack(edge(m, '15112B', 1.0, 1), metal(m, '9A93B4', 'D4CEE6', 'F6F2FF', 'FFFFFF', r=.8, tilt=.3))
    made.__name__ = fn.__name__
    plate(made)
    return fn


@sign
def sign_strike(i):
    i.poly([(15, .8), (14.6, 4.6), (7.8, 11.4), (4.8, 8.4), (11.4, 1.6)]).line([(2.6, 7.2), (8.8, 13.4)], 1.8).line([(4.8, 11.2), (2, 14)], 2.2)


@sign
def sign_shoot(i):
    i.arc(5.2, 8, 6.6, 6.6, -68, 68, 1.6).line([(7.6, 1.9), (4.8, 8), (7.6, 14.1)], .8)
    i.line([(1.4, 8), (13.4, 8)], 1.1).poly([(12, 5.6), (15.2, 8), (12, 10.4)])


@sign
def sign_cast(i):
    p = []
    for n in range(8):
        a, r = math.tau * n / 8 - math.pi / 2, 7.1 if n % 2 == 0 else 2.3
        p.append((8 + r * math.cos(a), 8 + r * math.sin(a)))
    i.poly(p).dot(13, 3, 1).dot(3.2, 12.8, 1)


@sign
def sign_burst(i):
    """A round shell, its fuse lit."""
    i.oval(6.6, 10, 5.2).poly([(8.4, 3.4), (11.6, 5.2), (10, 8), (6.8, 6.2)])
    i.cut(i.new().oval(4.8, 8.6, 1.1)).line([(10.6, 4), (12, 2.4)], 1).line([(13.4, .6), (13.4, 4.6)], 1.1).line([(11.4, 2.6), (15.4, 2.6)], 1.1)


@sign
def sign_flee(i):
    """A boot in full stride."""
    i.poly([(5.6, 1), (11, 1), (10.6, 7), (14.8, 9), (15.2, 12.2), (5.2, 12.2)]).poly([(5.2, 11.6), (8, 11.6), (8, 14.2), (5.2, 14.2)])
    i.cut(i.new().line([(5, 3.8), (11, 3.8)], .8))
    i.line([(1, 3), (4, 3)], 1.2).line([(.6, 6.6), (4, 6.6)], 1.2).line([(1.4, 10.2), (4, 10.2)], 1.2)


@sign
def sign_heal(i):
    i.poly(art.smooth([(8, 4.6), (10.2, 1.8), (13.6, 2.2), (14.6, 5.6), (12, 9.8), (8, 14)]) + art.smooth([(8, 14), (4, 9.8), (1.4, 5.6), (2.4, 2.2), (5.8, 1.8), (8, 4.6)]))
    i.cut(i.new().line([(8, 5.4), (8, 9.8)], 1.3).line([(5.8, 7.6), (10.2, 7.6)], 1.3))


@sign
def sign_hide(i):
    i.curve([(1.2, 6.4), (4.4, 9.4), (8, 10.3), (11.6, 9.4), (14.8, 6.4)], 1.9)
    for p, q in (((3.4, 9.4), (2, 12)), ((6.4, 10.8), (5.8, 13.8)), ((9.6, 10.8), (10.2, 13.8)), ((12.6, 9.4), (14, 12))):
        i.line([p, q], 1.2)


@sign
def sign_guard(i):
    i.poly([(8, .9), (14, 2.8), (13.8, 8.4), (11.8, 12), (8, 15), (4.2, 12), (2.2, 8.4), (2, 2.8)])
    i.cut(i.new().line([(8, 3.4), (8, 12.6)], 1.1).line([(4, 6.6), (12, 6.6)], 1.1))


@sign
def sign_wander(i):
    i.oval(3, 9.4, 2.3).oval(8.2, 6.4, 2.3).oval(13.2, 9.4, 2.3)


@sign
def sign_away(i):
    """Go away: a door that points outside."""
    i.line([(9, 2), (2.4, 2), (2.4, 14), (9, 14)], 1.7).line([(6, 8), (12, 8)], 1.9).poly([(10.6, 4.4), (15.2, 8), (10.6, 11.6)])


@sign
def sign_drop(i):
    """An open hand, and what fell out of it."""
    i.line([(3, 6.4), (3, 3)], 1.5).line([(5.6, 5.6), (5.6, 1.6)], 1.5).line([(8.2, 5.6), (8.2, 1.4)], 1.5).line([(10.8, 6), (10.8, 2.4)], 1.5).line([(11.6, 8), (14, 5.4)], 1.5)
    i.poly([(2.2, 5.6), (11.8, 5.6), (11.6, 8.6), (9.6, 10.4), (4.6, 10.4), (2.4, 8.4)]).line([(5, 14.2), (10, 12.6)], 1.7)


@sign
def sign_lie_down(i):
    i.line([(1.6, 6), (1.6, 14)], 1.6).line([(1.6, 11.6), (14.4, 11.6)], 2).line([(14.4, 11.6), (14.4, 14)], 1.6).oval(4.8, 8.6, 1.7).poly([(7, 7.2), (13, 8), (14.4, 10.2), (7, 10.2)])
    i.line([(8.6, 1.6), (12, 1.6), (8.8, 5), (12.4, 5)], 1)


@sign
def sign_with_me(i):
    """Two under one flag."""
    i.line([(8, 1.6), (8, 14.6)], 1.3).poly([(8, .8), (14.8, .8), (13, 2.9), (14.8, 5), (8, 5)])
    for x in (3.6, 12.4):
        i.oval(x, 8, 1.9).poly([(x - 2.6, 15), (x - 2.2, 11.4), (x, 10.4), (x + 2.2, 11.4), (x + 2.6, 15)])


@sign
def sign_tell_me(i):
    """A mouth that opens."""
    i.poly(art.smooth([(1, 7.4), (4.6, 4), (6.8, 3.2), (8, 4), (9.2, 3.2), (11.4, 4), (15, 7.4)]) + art.smooth([(15, 7.4), (11.6, 11.8), (8, 13), (4.4, 11.8), (1, 7.4)]))
    i.cut(i.new().poly(art.smooth([(3.8, 7.4), (6, 6.2), (8, 6.4), (10, 6.2), (12.2, 7.4)]) + art.smooth([(12.2, 7.4), (10.4, 9.8), (8, 10.5), (5.6, 9.8), (3.8, 7.4)])))


@sign
def sign_question(i):
    i.curve([(4.4, 5), (5.4, 2.4), (8.4, 1.8), (11, 3.6), (10.6, 6.4), (8, 8), (7.8, 10.6)], 2.1).dot(7.8, 13.8, 1.25)


@sign
def sign_flame(i):
    i.blob([(8.4, .8), (9.4, 4), (12.4, 6.6), (13, 10.4), (10.4, 14.2), (6, 14.4), (3.2, 11.2), (3.8, 7.2), (6, 5.6), (6.8, 3)])
    i.cut(i.new().blob([(8.2, 8.2), (10, 11), (8.8, 13), (7.2, 13), (6.2, 11)]))


@sign
def sign_drops(i):
    i.drop(5.2, 1.4, 1.7).drop(11, 6, 1.9)


@sign
def sign_fall(i):
    i.line([(8, 1), (8, 9)], 2.4).poly([(2.8, 7.4), (13.2, 7.4), (8, 13)]).line([(2.4, 14.6), (13.6, 14.6)], 1.4)


@sign
def sign_waves(i):
    for y in (4.4, 8.4, 12.4):
        i.curve([(1, y), (3.4, y - 1.6), (6, y), (8.6, y + 1.4), (11.2, y), (13, y - 1.4), (15, y)], 1.6)


@sign
def sign_missed(i):
    """A blow beside the mark."""
    i.oval(10.2, 5.8, 5, width=1.5).dot(10.2, 5.8, 1.5).line([(1.2, 7.4), (8.4, 14.6)], 1.9)


@sign
def sign_spoon(i):
    i.oval(11.6, 4.4, 3.2, 3.6).line([(9.8, 6.8), (2.4, 14)], 1.8)
    i.cut(i.new().oval(11.2, 3.9, 1.1, 1.5))


@sign
def sign_crown(i):
    i.poly([(1.4, 4), (4.8, 8), (8, 1.8), (11.2, 8), (14.6, 4), (13.2, 11), (2.8, 11)]).line([(2.8, 13.4), (13.2, 13.4)], 1.9)


@sign
def sign_alone(i):
    i.oval(8, 4, 2.3).poly([(4.8, 13), (5.2, 8.6), (8, 7), (10.8, 8.6), (11.2, 13)])
    for x in (1.6, 14.4):
        i.dot(x, 13, .9)


@sign
def sign_crowd(i):
    for x, y in ((3.6, 5.2), (12.4, 5.2)):
        i.oval(x, y, 1.8).poly([(x - 2.4, 13), (x - 2, 8.6), (x, 7.8), (x + 2, 8.6), (x + 2.4, 13)])
    i.cut(i.new().poly([(4.8, 15), (5, 8), (8, 5.6), (11, 8), (11.2, 15)]).oval(8, 4, 3))
    i.oval(8, 4.2, 2.1).poly([(5.6, 14), (6, 8.6), (8, 7.4), (10, 8.6), (10.4, 14)])


@sign
def sign_eye(i):
    i.poly(art.smooth([(.8, 8), (4.4, 4.2), (8, 3.2), (11.6, 4.2), (15.2, 8)]) + art.smooth([(15.2, 8), (11.6, 11.8), (8, 12.8), (4.4, 11.8), (.8, 8)]))
    i.cut(i.new().oval(8, 8, 3.5)).oval(8, 8, 2)


@sign
def sign_hourglass(i):
    i.line([(3, 1.8), (13, 1.8)], 1.7).line([(3, 14.2), (13, 14.2)], 1.7).poly([(4.4, 2), (11.6, 2), (11, 5), (8.7, 8), (11, 11), (11.6, 14), (4.4, 14), (5, 11), (7.3, 8), (5, 5)])
    i.cut(i.new().poly([(6.2, 3.4), (9.8, 3.4), (9.4, 4.4), (6.6, 4.4)]))


@sign
def sign_arms(i):
    """A sword laid on the ground, and an arrow that says so."""
    i.poly([(15.4, 11.6), (13, 13.2), (6.4, 13.2), (6.4, 10), (13, 10)]).line([(5.4, 7.6), (5.4, 15.4)], 1.7).line([(.9, 11.6), (5, 11.6)], 1.8)
    i.line([(9.6, .8), (9.6, 4.4)], 1.7).line([(6.8, 3.8), (9.6, 6.8), (12.4, 3.8)], 1.7)


@plate
def arrow_warn():
    """Which way it comes from: a barbed chevron."""
    n = 24
    i = Ink(n, units=(24, 24)).poly([(12, 2), (22, 15), (18.6, 21), (12, 13.4), (5.4, 21), (2, 15)])
    m = (i.mask > .46).astype(float)
    return stack(edge(m, '15112B', 1, 1), metal(m, '9A93B4', 'D4CEE6', 'FFFFFF', 'FFFFFF', r=1))


# ------------------------------------------------------------------ stars

def _star(*colors):
    i = Ink(20, units=(20, 20), big=12)
    pts = [(10 + (9.4 if n % 2 == 0 else 4.4) * math.sin(math.tau * n / 10), 10.6 - (9.4 if n % 2 == 0 else 4.4) * math.cos(math.tau * n / 10)) for n in range(10)]
    i.poly(pts)
    m = (i.mask > .46).astype(float)
    y, x = np.mgrid[0:20, 0:20] + .5
    a = np.arctan2(x - 10, -(y - 10.6))
    facet = ((a / math.tau * 10) % 2 < 1).astype(float)                # ten facets, as if cut
    c = ramp(np.clip(.52 + .26 * facet - (y - 10) * .03, 0, 1), *colors)
    return stack(edge(m, '1A1636', 1, 1), picture(c, m))


@plate
def star_on():
    return _star('B97F21', 'F2C14A', 'FFE9A0', 'FFFFFF')


@plate
def star_off():
    return _star('141029', '2C2559', '4B3B8F', '6D59BC')


# ------------------------------------------------------------------ Critique: six blows, sketched

def _sketch(i, kind):
    w = 1.0
    if kind == 'melee':
        i.line([(5, 26), (22, 7)], w).line([(8, 28.6), (24.4, 10)], w).line([(22, 7), (26, 5.4), (24.4, 10)], w).line([(4.6, 20.6), (12.6, 29)], w * 1.5).line([(7, 26.4), (3.4, 30)], w * 2)
        i.arc(9, 25, 19, 19, -62, 8, w * .7)
    elif kind == 'shot':
        i.line([(3, 24.6), (24, 9)], w).poly([(27.6, 6.2), (25.4, 13), (21, 7.6)])
        for k in range(3):
            i.line([(4 + k * 2.4, 23.8 - k * 1.8), (2.4 + k * 2.4, 19.2 - k * 1.8)], w * .8).line([(4 + k * 2.4, 23.8 - k * 1.8), (8.6 + k * 2.4, 25.4 - k * 1.8)], w * .8)
        i.oval(25, 8.4, 6, width=w * .6)
    elif kind == 'fire':
        i.curve([(16, 3), (18.4, 10), (24.6, 16), (23.6, 25), (16, 29), (8.4, 25), (7.6, 17), (12, 13), (13, 8), (16, 3)], w)
        i.curve([(16.4, 15.6), (19.6, 21), (16, 26), (12.6, 21), (16.4, 15.6)], w * .8)
    elif kind == 'blast':
        for n in range(12):
            a, r = math.tau * n / 12, 13.4 if n % 2 else 9.4
            i.line([(16 + 5 * math.cos(a), 16 + 5 * math.sin(a)), (16 + r * math.cos(a), 16 + r * math.sin(a))], w)
        i.oval(16, 16, 3.6, width=w)
    elif kind == 'spell':
        i.oval(16, 16, 12, width=w * .8).oval(16, 16, 9.8, width=w * .5)
        glyph(i, 15, 16, 16, 1.25, 1.1)
        for n in range(8):
            i.dot(16 + 14.4 * math.cos(math.tau * (n + .5) / 8), 16 + 14.4 * math.sin(math.tau * (n + .5) / 8), .8)
    else:                                                              # fall
        i.oval(16, 7, 2.6, width=w).line([(16, 9.6), (15, 17)], w).line([(15.6, 11.4), (9.4, 7.4)], w).line([(15.6, 11.4), (22.4, 8)], w).line([(15, 17), (10.4, 21.4)], w).line([(15, 17), (20.6, 20.4)], w)
        for x in (6, 25.4):
            i.line([(x, 3), (x, 13)], w * .7)
        i.line([(3, 28.4), (29, 28.4)], w * 1.4).line([(9, 28.4), (6, 25)], w * .7).line([(22, 28.4), (26, 24.6)], w * .7)


KINDS = ('melee', 'shot', 'fire', 'blast', 'spell', 'fall')


def _red_stroke(i, part=1.0, w=3.4):
    pts = art.smooth([(2.4, 24.6), (9, 19.4), (15.4, 17), (22, 12.6), (30, 6.4)])
    pts = pts[:max(2, int(len(pts) * part))]
    return i.line(pts, lambda t: w * (.45 + .55 * math.sin(math.pi * min(1, .15 + t * .85))))


for _kind in KINDS:
    def _card(kind=_kind):
        """A small card: the sketch, struck out, and a line of remarks."""
        w, h = 60, 80
        u, v = grid(w, h)
        c = ramp(.45 + (soft_noise(w, h, 14, 3) - .5) * .5 + (.5 - v) * .2, *PAPER)
        rim = np.minimum(np.minimum(u, 1 - u) * w, np.minimum(v, 1 - v) * h)
        c = mix(c, np.broadcast_to(art.rgb('6D59BC'), c.shape), ((rim > 2.4) & (rim < 3.6)) * .75)
        i = Ink(w, h, units=(32, 42.67))
        _sketch(i, kind)
        c = mix(c, np.broadcast_to(art.rgb('2C2559'), c.shape), np.clip(i.mask * 1.2, 0, 1) * (rim > 4))
        t = Ink(w, h, units=(32, 42.67))
        script(t, 4, 34.4, 24, .32, len(kind) + 3, 1.8)
        c = mix(c, np.broadcast_to(art.rgb('4B3B8F'), c.shape), t.mask * .85)
        c = mix(c, np.broadcast_to(art.rgb(RED), c.shape), _red_stroke(Ink(w, h, units=(32, 42.67))).mask * .95)
        return picture(c, np.ones((h, w)))
    _card.__name__ = 'card_' + _kind
    plate(_card)

    def _air(kind=_kind):
        """The same in the air: lines of light."""
        i = Ink(96, units=(32, 32))
        _sketch(i, kind)
        m = i.mask
        return picture(ramp(m, 'A78BFA', 'E6DBFF', 'FFFFFF'), np.clip(m * 1.1 + blur(m, 2.4) * .55, 0, 1))
    _air.__name__ = 'sketch_' + _kind
    plate(_air)


@plate
def card_back():
    w, h = 60, 80
    u, v = grid(w, h)
    rim = np.minimum(np.minimum(u, 1 - u) * w, np.minimum(v, 1 - v) * h)
    c = ramp(soft_noise(w, h, 12, 5), '1A1636', '2C2559')
    i = Ink(w, h, units=(30, 40))
    for n in range(5):
        script(i, 3.4, 6 + n * 7, 23.2, .42, 40 + n, 1.7)
    c = mix(c, np.broadcast_to(art.rgb('A78BFA'), c.shape), i.mask * .85)
    return picture(mix(c, np.broadcast_to(art.rgb('CDBBFF'), c.shape), ((rim > 2.4) & (rim < 3.6)) * .9), np.ones((h, w)))


for _n in range(5):
    def _ink_red(n=_n):
        """The stroke that takes it out, being drawn."""
        i = _red_stroke(Ink(96, units=(32, 32)), (n + 1) / 5, 3.8)
        if n == 4:
            for x, y, r in ((29.4, 9.6, .7), (31, 4.6, .5), (4, 27.4, .6), (6.4, 26, .4)):
                i.dot(x, y, r)
        return stack(flat(blur(i.mask, 1.4), '4A0E14', .5), metal(i.mask, '7E1A22', RED, 'E05A50', 'FF9A80', r=1.4))
    _ink_red.__name__ = f'red_{_n}'
    plate(_ink_red)


# ------------------------------------------------------------------ paper, cloth, feathers

@plate
def quill_feather():
    """The pen's feather, its tip above: pale lilac, dark at its edge."""
    w, h = 32, 80
    i = Ink(w, h, units=(16, 40)).blob([(9, .6), (13, 6), (14.4, 16), (12.4, 28), (8.8, 39), (7.4, 39), (3.6, 30), (2, 18), (4, 7)])
    for y in (11, 19.6, 27):
        i.cut(i.new().poly([(15.6, y), (15.6, y + 1.3), (9.6, y + 4)]))
    for y in (15, 24):
        i.cut(i.new().poly([(.4, y), (.4, y + 1.2), (6.6, y + 4)]))
    u, v = grid(w, h)
    fine = .5 + .5 * np.sin((v * 34 + np.abs(u - .5) * 16) * math.pi)
    c = ramp(np.clip(.3 + fine * .22 + (.55 - np.abs(u - .46)) * .5, 0, 1), '4B3B8F', 'A78BFA', 'E6DBFF', 'FFFFFF')
    rib = Ink(w, h, units=(16, 40)).line([(8.8, 2), (8, 39)], .9).mask
    return picture(mix(c, np.broadcast_to(art.rgb('FFF1C9'), c.shape), rib), i.mask)


@plate
def banner_script():
    """Indigo cloth, four lines of gold writing, a shut mouth at its end. 12 x 40 units."""
    w, h = 72, 240
    u, v = grid(w, h)
    c = ramp(.35 + soft_noise(w, h, 16, 3) * .4 + (soft_noise(w, h, 1.5, 4) - .5) * .16, '141029', '2A2360', '4B3B8F')
    rim = np.minimum(np.minimum(u, 1 - u) * w, v * h)
    c = mix(c, ramp(.6 + (.5 - u) * .5, '9A7B3A', 'F2D28A', 'FFF6DC'), np.clip(1.6 - np.abs(rim - 4.6), 0, 1))
    i = Ink(w, h, units=(12, 40))
    for n in range(4):
        script(i, 1.7, 4.6 + n * 5, 8.6, .36, 60 + n, 1.75)
    glyph(i, 4, 6, 25.6, .62, 1.5)
    lips = Ink(w, h, units=(12, 40)).curve([(2.6, 32.4), (4.4, 31.2), (5.4, 30.7), (6, 31.1), (6.6, 30.7), (7.6, 31.2), (9.4, 32.4)], .42).curve([(2.6, 32.4), (4.2, 34), (6, 34.6), (7.8, 34), (9.4, 32.4)], .42).line([(3.2, 32.45), (8.8, 32.45)], .3)
    m = np.clip(i.mask + lips.mask, 0, 1)
    c = mix(c, np.broadcast_to(art.rgb('FFE3A0'), c.shape), np.clip(blur(m, 2.2) * .35, 0, 1))
    c = mix(c, np.broadcast_to(art.rgb('FFF1C9'), c.shape), m)
    cut = v * 40 < 40 - 3.4 + 3.4 * np.abs(np.abs(u - .5) * 4 - 1)       # a swallow's tail, twice
    return picture(c, cut.astype(float))


@plate
def banner_bronze():
    """An army's cloth: deep red-brown, Jupiter's sign. 14 x 26 units."""
    w, h = 84, 156
    u, v = grid(w, h)
    c = ramp(.35 + soft_noise(w, h, 14, 13) * .5, '4A1C12', '8A3A1E', 'B5562C')
    rim = np.minimum(np.minimum(u, 1 - u) * w, v * h)
    gold = ('8A5A24', 'E7BB78', 'FFF3D0')
    c = mix(c, ramp(.6 + (.5 - u) * .5, *gold), np.clip(1.9 - np.abs(rim - 4), 0, 1))
    from emblems import mask
    m = np.zeros((h, w))
    e = mask('bronze', 58)
    m[26:84, 13:71] = e
    i = Ink(w, h, units=(14, 26))
    script(i, 2, 17.4, 10, .42, 77, 1.7)
    m = np.clip(m + i.mask, 0, 1)
    c = mix(c, ramp(.35 + (.6 - v) * .9, *gold), m)
    cut = v * 26 < 22.4 + 3.6 * np.abs(u - .5) * 2
    return picture(c, cut.astype(float))


@plate
def book_page():
    w, h = 48, 64
    u, v = grid(w, h)
    c = ramp(.5 + (soft_noise(w, h, 12, 3) - .5) * .4 - (u < .12) * .3, *PAPER)
    i = Ink(w, h, units=(12, 16))
    for n in range(6):
        script(i, 1.3, 2 + n * 2.4, 9.4, .19, 80 + n, 1.8)
    return picture(mix(c, np.broadcast_to(art.rgb('4B3B8F'), c.shape), i.mask), np.ones((h, w)))


# ------------------------------------------------------------------ mouths, eyes, hands

@plate
def mouth_dark():
    """The inside of a mouth of light: night, and a letter on its tongue."""
    n = 48
    r, _ = _polar(n)
    u, v = grid(n)
    c = ramp(np.clip(1.1 - r, 0, 1) * .6 + soft_noise(n, n, 9, 3) * .3, '05040A', '120E26', '2C2559')
    i = Ink(n, units=(16, 16))
    glyph(i, 14, 8, 9, .72, 1.6)
    halo = blur(i.mask, 3)
    c = mix(mix(c, np.broadcast_to(art.rgb('FFD98A'), c.shape), halo * .9), np.broadcast_to(art.rgb('FFFBE8'), c.shape), i.mask)
    return picture(c, (r < 1).astype(float))


@plate
def lip():
    """Round a lip from its outer edge (above) to its inner one: gold where it turns away, white on its crest."""
    u, v = grid(32, 24)
    t = np.exp(-((v - .42) / .2) ** 2) * .85 + .03 * np.sin(u * 50 + v * 3) * (v > .2) * (v < .7) + np.clip(.3 - v, 0, 1) * .5 + .12
    return picture(ramp(t, 'A8703A', 'E2B36E', 'FFE3A8', 'FFFBEA'), np.ones((24, 32)))


@plate
def iris():
    """An eye of light: rings of sound, writing, and a door for a pupil."""
    n = 96
    r, a = _polar(n)
    c = ramp(np.clip(r * 1.05, 0, 1), 'FFF6D8', 'FFE3A0', 'CDBBFF', 'FFFFFF')
    fine = .5 + .5 * np.sin(a * 40 + np.sin(r * 20))
    c = mix(c, np.broadcast_to(art.rgb('8E7BD0'), c.shape), (fine * .35 * ((r > .3) & (r < .72))))
    for at in (.34, .5, .72):
        c = mix(c, np.broadcast_to(art.rgb('4B3B8F'), c.shape), _rim(r, at, .03) * .9)
    d = Ink(n, units=(16, 16)).poly([(6.7, 10.6), (6.7, 7)] + [(8 + 1.3 * math.cos(t), 7 - 1.7 * math.sin(t)) for t in np.linspace(math.pi, 0, 9)] + [(9.3, 7), (9.3, 10.6)])
    c = mix(c, np.broadcast_to(art.rgb('0B0914'), c.shape), np.clip(d.mask + blur(d.mask, 1.4) * .5, 0, 1))
    s = Ink(n, units=(16, 16)).line([(8, 6), (8, 10)], .3)
    c = mix(c, np.broadcast_to(art.rgb('FFFFFF'), c.shape), s.mask)
    white_ = np.clip((r - .74) / .06, 0, 1)
    c = mix(c, ramp(1 - np.clip((r - .74) * 3, 0, 1), 'B4A0F2', 'F6F2FF'), white_)
    return picture(c, (r < 1).astype(float))


@plate
def eye_white():
    r, a = _polar(48)
    return picture(ramp(1.1 - r, '8E7BD0', 'CDBBFF', 'F6F2FF', 'FFFFFF'), (r < 1).astype(float))


@plate
def eyelid():
    """A lid of pale light, its rim below; lines of writing on it."""
    w, h = 96, 32
    u, v = grid(w, h)
    c = ramp(.35 + v * .55 + (soft_noise(w, h, 8, 3) - .5) * .2, '5B4AA3', 'A78BFA', 'E6DBFF')
    i = Ink(w, h, units=(48, 16))
    script(i, 4, 7.6, 40, .5, 91, 1.6)
    c = mix(c, np.broadcast_to(art.rgb('FFFFFF'), c.shape), i.mask * .6)
    return picture(mix(c, np.broadcast_to(art.rgb('FFF1C9'), c.shape), np.clip((v - .84) * 9, 0, 1)), np.ones((h, w)))


@plate
def lid_moon():
    """A shut eye by itself, 32 x 16 units: a line, a lid's shade and lashes."""
    w, h = 128, 64
    lid = Ink(w, h, units=(32, 16)).poly(art.smooth([(1.6, 7.4), (8, 3.4), (16, 1.8), (24, 3.4), (30.4, 7.4)]) + art.smooth([(30.4, 7.4), (24, 10.6), (16, 11.6), (8, 10.6), (1.6, 7.4)]))
    i = Ink(w, h, units=(32, 16)).curve([(1.2, 7), (8, 10.7), (16, 11.8), (24, 10.7), (30.8, 7)], lambda t: .35 + .75 * math.sin(math.pi * t))
    for x, y, dx in ((4.4, 9, -2), (8.2, 10.8, -1.5), (12, 11.7, -.8), (16, 11.9, 0), (20, 11.7, .8), (23.8, 10.8, 1.5), (27.6, 9, 2)):
        i.curve([(x, y), (x + dx * .4, y + 1.9), (x + dx, y + 3.4)], lambda t: .72 - .5 * t)
    i.curve([(4, 5.4), (10, 3), (16, 2.2), (22, 3), (28, 5.4)], .3)
    m = i.mask
    c = ramp(np.clip(m + .1, 0, 1), 'B4C2DC', 'FFFFFF')
    return picture(c, np.clip(m + blur(m, 2.2) * .5 + lid.mask * .3, 0, 1))


@plate
def hand_glow():
    """Skin of light: script running up it, brighter at its edges."""
    w, h = 64, 64
    u, v = grid(w, h)
    c = ramp(.45 + (soft_noise(w, h, 12, 7) - .5) * .4 + (.5 - v) * .2, 'A78BFA', 'CDBBFF', 'FFF1C9', 'FFFFFF')
    i = Ink(w, h, units=(64, 64))
    for n in range(4):
        script(i, 0, 8 + n * 16, 64, .85, 100 + n, 1.5)
    return picture(mix(c, np.broadcast_to(art.rgb('FFFFFF'), c.shape), i.mask * .85), np.full((h, w), .8) + i.mask * .2)


@plate
def rail():
    """Of the ladder: gone at its upper end."""
    u, v = grid(12, 128)
    e = np.exp(-((u - .5) / .3) ** 2)
    return picture(ramp(e, 'CDBBFF', 'FFF6DE', 'FFFFFF'), np.clip(v * 2.6, 0, 1) * (.72 + .28 * e))


@plate
def soul_cloth():
    """The likeness that climbs: pale at the shoulders, nothing at its hem; folds."""
    w, h = 64, 64
    u, v = grid(w, h)
    fold = .5 + .5 * np.cos(u * 9 * math.tau + np.sin(v * 3) * 1.2)
    c = ramp(.3 + fold * .4 + (1 - v) * .35, '7A67C8', 'BBA8F5', 'EFE8FF', 'FFFFFF')
    return picture(c, np.clip(1.05 - v ** 1.7 * 1.05 + (soft_noise(w, h, 7, 3) - .5) * .2, 0, 1) * .86)


# ------------------------------------------------------------------ small round things

@plate
def corona():
    """Light round a sun, uneven, seen from the front."""
    n = 160
    r, a = _polar(n)
    f = .5 + .5 * np.sin(a * 11 + np.sin(a * 3) * 1.6)
    g = .5 + .5 * np.sin(a * 23 + 1)
    edge_ = .5 + .4 * f ** 1.6 + .1 * g
    body = np.clip((edge_ - r) / .3, 0, 1) ** 1.4
    c = ramp(np.clip(1.15 - r * 1.2, 0, 1), 'F2A93A', 'FFD56A', 'FFF1B8', 'FFFFFF')
    return picture(c, body * .95)


@plate
def halo_soft():
    r, _ = _polar(64)
    return picture(white(64, 64), np.clip(1 - r, 0, 1) ** 1.8 * .85)


@plate
def sun_skin():
    w, h = 64, 32
    n = soft_noise(w, h, 9, 5, True) * .6 + soft_noise(w, h, 4, 6, True) * .4
    return picture(ramp(n * 1.2, 'FFC94A', 'FFE58F', 'FFF8DC', 'FFFFFF'), np.ones((h, w)))


@plate
def moon_skin():
    w, h = 64, 64
    n = soft_noise(w, h, 9, 15) * .7 + soft_noise(w, h, 3, 16) * .3
    pits = Ink(w, h, units=(16, 16)).oval(5, 4, 1.1).oval(10, 7, .8).oval(6, 10.6, 1.4).oval(12, 12, .9)
    c = ramp(.4 + n * .55 - blur(pits.mask, 1) * .4, '8C9AB6', 'DCE6F5', 'FFFFFF')
    return picture(c, np.ones((h, w)))


@plate
def bell_wrap():
    """Round the great bell: writing and two raised rings. Tiles sideways."""
    w, h = 192, 64
    z = np.zeros((h, w))
    i = script(Ink(w, h, units=(96, 32)), 0, 17, 96, 1.0, 33, 1.7)
    for y in (5, 7.4, 24.4, 27):
        z += np.exp(-((np.mgrid[0:h, 0:w][0] / 2 - y) / .6) ** 2)
    gy, gx = np.gradient(blur(np.clip(z, 0, 1), 1))
    n = soft_noise(w, h, 13, 3, True) * .6 + soft_noise(w, h, 3, 4, True) * .4
    c = ramp(.36 + n * .34 + gy * 1.6, '1C2027', '434A57', '7B8698', 'C4CEDB')
    glow_ = blur(i.mask, 2)
    c = mix(mix(c, np.broadcast_to(art.rgb('A9B8CC'), c.shape), glow_ * .55), np.broadcast_to(art.rgb('E6EEFA'), c.shape), i.mask * .9)
    return picture(c, np.ones((h, w)))


@plate
def drum_wrap():
    """Its red shell and the ropes across it. Tiles sideways."""
    w, h = 160, 40
    u, v = grid(w, h)
    c = ramp(.3 + soft_noise(w, h, 10, 3, True) * .5, '3A0F0D', '7E2A22', 'B4483C')
    z = np.abs(((u * 8) % 1) * 2 - 1)
    ropes = np.clip(1.6 - np.abs(z - (.08 + .84 * v)) * 11, 0, 1)
    c = mix(c, np.broadcast_to(art.rgb('2A0B0A'), c.shape), np.clip(blur(ropes, 1.4) * 1.2, 0, 1) * .8)
    c = mix(c, ramp(.5 + .5 * np.sin((u * 80 + v * 12) * math.pi), '9A7B52', 'F0DDB4'), ropes)
    return picture(c, np.ones((h, w)))


@plate
def verdict():
    """What the stamp leaves: a shut mouth in a ring of writing. White, tint it."""
    n = 160
    r, a = _polar(n)
    from textures import _around
    i = _around(Ink(n, units=(32, 32)), 22, 12.2, .3, 44, nib=1.9)
    i.curve([(8.4, 16), (12.4, 13.4), (14.6, 12.4), (16, 13.4), (17.4, 12.4), (19.6, 13.4), (23.6, 16)], 1.1)
    i.curve([(8.4, 16), (12, 19.8), (16, 21), (20, 19.8), (23.6, 16)], 1.1).line([(9.6, 16.2), (22.4, 16.2)], .8)
    worn = np.clip(.62 + soft_noise(n, n, 5, 3) * .7, 0, 1)
    return picture(white(n, n), np.clip(i.mask + _rim(r, .95, .05) + _rim(r, .6, .025), 0, 1) * worn)


@plate
def smoke():
    n = 64
    r, a = _polar(n)
    s = soft_noise(n, n, 12, 3) * .55 + soft_noise(n, n, 5, 4) * .45
    return picture(ramp(s, '4B3B8F', 'A78BFA', 'E6DBFF'), np.clip((1.05 - r - (1 - s) * .5) * 2, 0, 1) * .85)


@plate
def line_soft():
    """A thin ribbon of light, bright in its middle."""
    u, v = grid(8, 16)
    return picture(white(16, 8), np.clip(np.exp(-((v - .5) / .13) ** 2) + np.exp(-((v - .5) / .32) ** 2) * .35, 0, 1))


@plate
def script_black():
    """A strip of black writing with a red glow, 48 x 8 units: what pours out of a mouth. Its letters run upward."""
    w, h = 256, 44
    i = script(Ink(w, h, units=(w, h)), 0, 22, 256, 2.7, 71, 1.7)
    halo = np.clip(blur(i.mask, 4) * 1.7, 0, 1)
    c = mix(np.broadcast_to(art.rgb('C23A48'), (h, w, 3)).astype(float), np.broadcast_to(art.rgb('0B0914'), (h, w, 3)), np.clip(i.mask * 1.2, 0, 1))
    return picture(c, np.clip(i.mask + halo * .7, 0, 1)).rotate(90, expand=True)
