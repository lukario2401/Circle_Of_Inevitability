"""The Fate Spindle's world models (ModelFx), drawn by item/artifacts/uniqueness/fate_spindle/FateSpindleFx, and the pictures it
lays over its bearer's screen.

Writes models/model_fx/fate_spindle/moments/*.json, textures/model_fx/fate_spindle/moments/*.png and textures/gui/fate_spindle/fx_*.png.
It is drawn with the Eternal Edict's own art kit (tools/model_gen/blade_of_fate: kit, sculpt, art and its materials), because the
spindle belongs to that pathway: moonlit silver, river blue, near-black, linen, violin wood; muted red only where something is cut.
What the pathway has already (the women, the river, loom, cards, shroud, hourglass of an end...) is not drawn again.

  eye_0..4            the carved eye of the spindle's head, as wide as a person is tall: shut, waking, open, staring, wide.   pivot 8, 8, 8, it looks to the front
  loosened_0..3       the wound threads: on the spindle, slack, flung out, falling                     pivot 8, 8, 8
  skein_0..1          one thread wound round a body from its feet to its breast: slack, tight
  fork_0..3           a moment that splits: one thread, parting, two futures, one of them let go
  anchor              the whorl pinned into the ground, its threads pegged down
  anchor_line_0..2    the taut thread that goes up from it: still, and swinging to either side
  scar_0..2           an old wound: open, sewn, healed over                                            pivot 8, 8, 8, it looks to the front
  tangle_0..2         two threads in one knot: slack, tight, pulled                                    pivot 8, 8, 8
  web_node            the little web in which one of the caught hangs                                  pivot 8, 8, 8
  debt_cord_0..8      the ledger: a cord with eight knots; so many of them are tied, and it is that taut   pivot 8, 8, 8
  hand_0..3           the arm the Gatherer has not: open, reaching, closing, closed over someone who stands at its pivot   pivot 8, 14, 8
  law_blade           the Judge's great knife with the words of a law on it, broken three times        pivot 8, 0, 8 (its point)
  rift_0..2           threads drawn aside like a curtain, and the dark behind them: shut, parting, open
  gash_0..2           a cut that hangs in the air: thin, open, closing; upright                        pivot 8, 8, 8
  blessing_0..2       a ribbon round a breast: whole, cut, falling                                     pivot 8, 8, 8
  balance_0..2        the spindle as the beam of a balance: level, tipped, its thread cut              pivot 8, 8, 8 (the beam)
  thread_heart_0..3   a heart of wound thread: whole, one half comes loose, it falls, half a heart      pivot 8, 8, 8
  fan_0..3            nine strings that fan out from one hand: still, swinging to either side, snapped
  grand_stave         three staves that wind outward and up from whoever stands in their middle, white: tint it
  page_0..2           a strip of linen on two spindles: rolled up, half open, open, written on         pivot 8, 8, 8
  needle              a silver needle with its thread behind it, point up                              pivot 8, 8, 8
  pale_flame_0..2     cold fire that eats a thread (kinds of one flame, not steps)

Run from any directory:  python3 tools/model_gen/fate_spindle/fx.py                    writes everything
                         python3 tools/model_gen/fate_spindle/fx.py --sheet out.png    draws all of it, and how it stands in the world
Needs Pillow and numpy.
"""
import json
import math
import os
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..', 'blade_of_fate'))
import kit  # noqa: E402
from art import (BRIGHT, CUT, DARK, GOLD, LINEN, NIGHT, RIVER, SILVER, STEEL, Ink, blur, edge, flat, glow, letter, metal, picture, ramp, soft_noise, stack)  # noqa: E402
from kit import material, model, plate  # noqa: E402
import textures  # noqa: E402,F401  (registers the pathway's materials)
import pictures  # noqa: E402,F401  (its plates)
from sculpt import Sculpt, around, place, unit  # noqa: E402

ASSETS = os.path.join(HERE, '../../../src/main/resources/assets/circle_of_inevitability')
FOLDER = 'fate_spindle/moments'
sin, cos, pi, tau = math.sin, math.cos, math.pi, math.tau
LIT = '.glow().unshaded().seeThrough()'


# ------------------------------------------------------------------ materials and plates of its own

@material
def lid(seed):
    """Pale skin that a wound has pulled together."""
    return textures.solid(.5 + (textures.noise(8, seed) - .5) * .6 + (1 - textures.V) * .25, '8E97AC', 'C9CFDB', LINEN)


@material
def lid_wood(seed):
    """An eyelid carved in the spindle's own wood, its grain running with the lid."""
    grain = .5 + .5 * np.sin((textures.V * 3.2 + textures.noise(5, seed) * 1.5) * tau)
    return textures.solid(.2 + grain * .4 + textures.noise(9, seed + 1) * .2 + (1 - textures.V) * .12, '32170F', '59301C', '7A4227', 'A0673E')


@material
def rim_silver(seed):
    """The eye's frame: silver worn by hands, dark where it is deep."""
    return textures.solid(.35 + (1 - textures.V) * .45 + (textures.noise(7, seed) - .5) * .5, '525C76', '8C99B1', 'BCC7D8', 'EEF3F9')


@material
def lid_shadow(seed):
    return textures.solid(textures.noise(6, seed) * .7, '454C61', '7C859C')


@material
def cord_dark(seed):
    """A thread gone nearly black."""
    return textures.solid(textures.noise(4, seed), '14161F', '2C3246', '55607C')


@material
def fire_pale(seed):
    return textures.solid(textures.noise(5, seed), RIVER, GOLD, 'FFF6DC', alpha=.95)


@material
def wood(seed):
    """The spindle's violin wood under old varnish: darker than a violin's, or by day it would shout."""
    flame = .5 + .5 * np.sin((textures.U * 4.5 + textures.noise(9, seed) * 1.1) * tau)
    return textures.solid(flame * .35 + textures.noise(3, seed) * .3 + (1 - textures.V) * .2, '2B1710', '55321F', '7A4A2A', '96673E')


@material
def wood_deep(seed):
    return textures.solid(textures.noise(5, seed) * .8, '1E110D', '3A2116', '573420')


@material
def marble(seed):
    """Her skin, where she has any: cold stone."""
    vein = np.exp(-((textures.noise(9, seed) - .5) / .05) ** 2)
    return textures.solid(.72 + (textures.noise(7, seed + 3) - .5) * .5 - vein * .22, '8993AB', 'C2CAD8', 'E8E9EC', 'FBFAF7')


def disc(n):
    v, u = np.mgrid[0:n, 0:n]
    u, v = (u + .5) / n * 2 - 1, 1 - (v + .5) / n * 2
    return np.hypot(u, v), np.arctan2(v, u), u, v


@plate
def eye_ball():
    """The ball: linen white, colder toward the lids, with threads instead of veins."""
    n = 48
    r, a, u, v = disc(n)
    shade = np.clip(1.05 - .75 * np.abs(v) ** 1.5 - .5 * np.abs(u) ** 3, 0, 1)
    ink = Ink(n, n)
    rnd = np.random.RandomState(4)
    for s in (-1, 1):
        for i in range(5):
            x, y = 8 + s * 7.6, 8 + (i - 2) * 1.3
            pts = [(x, y)]
            for _ in range(3):
                x, y = x - s * (1.1 + rnd.rand()), y + (rnd.rand() - .5) * 1.6
                pts.append((x, y))
            ink.curve(pts, .28)
    return stack(picture(ramp(shade, '5B6680', 'AEB9CC', 'E9EDF2', 'FFFFFF'), np.ones((n, n))), flat(ink.mask, RIVER, .75))


@plate
def iris():
    """The iris is thread wound on a spindle; its pupil the dark hole of the whorl, with one light in it."""
    n = 48
    r, a, u, v = disc(n)
    wound = .5 + .5 * np.sin(r * 34 + a * 1.0)                                   # one thread, round and round
    ray = .5 + .5 * np.sin(a * 22 + np.sin(r * 9) * 1.5)
    t = .22 + .4 * wound + .22 * ray * (r > .42) + .25 * np.clip(-v, 0, 1)
    c = ramp(t, '1D3350', '4A78A6', RIVER, 'E4F1FC')
    dark = np.clip((r - .8) / .16, 0, 1)[..., None]
    c = c * (1 - dark * .85) + np.array([16, 20, 34]) * dark * .85
    hole = np.clip((.36 - r) / .06, 0, 1)[..., None]
    c = c * (1 - hole) + np.array([7, 8, 14]) * hole
    ring = np.exp(-((r - .4) / .045) ** 2)[..., None]
    c = c * (1 - ring * .85) + np.array([230, 236, 246]) * ring * .85
    spark = np.clip(1 - np.hypot(u + .26, v - .3) / .15, 0, 1)[..., None] ** .5 + .6 * np.clip(1 - np.hypot(u - .2, v + .3) / .09, 0, 1)[..., None] ** .5
    c = c * (1 - np.clip(spark, 0, 1)) + 255 * np.clip(spark, 0, 1)
    return picture(c, (r < .985).astype(float))


@plate
def whorl():
    """The whorl from above: turned violin wood, a silver spiral let into it, eight little holes at its rim."""
    n = 64
    r, a, u, v = disc(n)
    grain = soft_noise(n, n, 5, 11) * .4 + .3 * (.5 + .5 * np.sin(r * 60)) + .3 * np.clip(.5 - u * .4 + v * .5, 0, 1)
    c = ramp(grain, '24130C', '4F2D1C', '7A4A2A', 'A0703F')
    spiral = np.abs(((r - .34) * 7.2 - a / tau * 1.0) % 1 - .5)
    lines = np.where((r > .3) & (r < .78), np.clip(1 - (spiral) / .13, 0, 1), 0)
    rim = np.maximum(np.exp(-((r - .86) / .022) ** 2), np.exp(-((r - .27) / .03) ** 2))
    silver = np.clip(np.maximum(lines, rim), 0, 1)[..., None]
    c = c * (1 - silver) + np.array([214, 224, 238]) * silver
    dots = np.zeros((n, n))
    for i in range(8):
        dots = np.maximum(dots, np.clip(1.6 - np.hypot(u - .93 * np.cos(i * tau / 8), v - .93 * np.sin(i * tau / 8)) / .05, 0, 1))
    c = c * (1 - dots[..., None]) + np.array([20, 18, 24]) * dots[..., None]
    c *= np.where(r > .955, .6, 1)[..., None]
    return picture(c, (r < .995).astype(float))


@plate
def beyond():
    """What is behind the threads: the dark, and far down in it the river's lights."""
    w, h = 32, 80
    t = soft_noise(w, h, 9, 3)
    c = ramp(t, '05060B', '0C1020', '16203A')
    ink = Ink(w, h, units=(16, 40))
    rnd = np.random.RandomState(7)
    for i in range(7):
        x = 2 + 12 * rnd.rand()
        ink.curve([(x + 1.2 * sin(k * .9 + i), 40 * k / 7) for k in range(8)], .22 + .2 * rnd.rand())
    for _ in range(26):
        ink.dot(1 + 14 * rnd.rand(), 1 + 38 * rnd.rand(), .16 + .16 * rnd.rand())
    return stack(picture(c, np.ones((h, w))), flat(ink.mask, RIVER, .55), flat(np.clip(ink.mask - .55, 0, 1) * 2, BRIGHT, .8))


@plate
def law_side():
    """The knife's side from its point (below) up: a black spine, a silver edge, and the law written between them."""
    w, h = 40, 132
    v, u = (np.mgrid[0:h, 0:w] + .5) / [[[h]], [[w]]]
    n = soft_noise(w, h, 7, 5)
    split = .5 + .05 * np.sin(v * 9)
    black = ramp(np.clip(n * .5 + np.exp(-((u - .28) / .07) ** 2) * .45, 0, 1), '0B0D15', '1C2130', '4E5A78')
    steel = ramp(np.clip(.35 + (u - .5) * 1.1 + (n - .5) * .3, 0, 1), '66769A', 'A9BAD2', SILVER, 'FFFFFF')
    c = np.where((u < split)[..., None], black, steel)
    line = np.exp(-((u - split) / .018) ** 2)[..., None]
    c = c * (1 - line) + np.array([250, 252, 255]) * line
    ink = Ink(w, h, units=(16, 52.8))
    for i in range(9):
        letter(ink, i * 5 + 2, 4.3, 8.5 + i * 4.1, .33, 1.5)
    words = ink.mask[..., None]
    c = c * (1 - words) + np.array([168, 200, 232]) * words
    nick = np.zeros((h, w))
    for y in (.33, .52, .74):                                                    # three times it was broken: three notches in its edge
        nick = np.maximum(nick, np.clip(1 - (np.abs(v - y) / .012 + np.clip(.93 - u, 0, 1) / .14), 0, 1))
    return picture(c, 1 - (nick > .12))


@plate
def written_linen():
    """A length of linen with a law sewn on it: letters in thread, a red one where it was cut to size."""
    w, h = 44, 96
    base = np.asarray(textures.linen(5).resize((44, 96)), float)[..., :3] * .97
    ink, red = Ink(w, h, units=(16, 35)), Ink(w, h, units=(16, 35))
    for row in range(7):
        y = 3.6 + row * 4.3
        for i in range(5 if row % 3 else 6):
            letter(ink, row * 7 + i * 3, 2.7 + i * 2.15, y, .24, 1.5)
    ink.line([(1.4, .8), (1.4, 34)], .2).line([(14.6, .8), (14.6, 34)], .2)
    for i in range(12):                                                          # stitches down both sides
        red.line([(.5, 1.6 + i * 2.8), (1.0, 2.8 + i * 2.8)], .3)
    rnd = np.random.RandomState(2)
    alpha = np.ones((h, w))
    alpha[-3:] *= rnd.rand(1, w) > np.array([[.1], [.35], [.6]])
    return stack(picture(base, alpha), flat(ink.mask * alpha, '232838', .95), flat(red.mask * alpha, CUT, .9))


@plate
def ribbon_silver():
    """A blessing: a silver ribbon with little knots."""
    w, h = 32, 10
    v, u = (np.mgrid[0:h, 0:w] + .5) / [[[h]], [[w]]]
    t = .4 + .35 * np.sin(u * tau * 4 + v * 2) + .3 * (1 - np.abs(v * 2 - 1))
    rim = (np.abs(v * 2 - 1) > .78)[..., None]
    c = np.where(rim, np.array([250, 252, 255]), ramp(np.clip(t, 0, 1), '6E8AB0', RIVER, SILVER, BRIGHT))
    return picture(c, np.full((h, w), .95))


def flame_picture(seed):
    w, h = 24, 40
    v, u = (np.mgrid[0:h, 0:w] + .5) / [[[h]], [[w]]]
    up = 1 - v
    n = soft_noise(w, h, 5, seed) - .5
    lean = .12 * np.sin(up * 5 + seed) * up
    half = np.where(up < .25, .28 + up * .5, .405 * (1 - (up - .25) / .75) ** .85) + n * .13
    d = np.abs(u - .5 - lean) / np.maximum(.02, half)
    heat = np.clip(1.15 - d, 0, 1) * np.clip(1.25 - up * .9, 0, 1)
    c = ramp(heat, '3A5C86', RIVER, 'DCE6F0', GOLD, 'FFF8E4')
    return picture(c, np.clip((1 - d) * 2.6, 0, 1) * np.clip(1.1 - up * .6, 0, 1))


@plate
def flame_a():
    return flame_picture(3)


@plate
def flame_b():
    return flame_picture(12)


@plate
def flame_c():
    return flame_picture(25)


# ------------------------------------------------------------------ building

class Shape(Sculpt):
    """sculpt's Sculpt, with strands: threads whose pieces have no ends (they are inside the next one), so that many of them stay light."""

    def strand(self, name, pts, width, look, normal=(0, 0, -1), ext=.03):
        n = len(pts) - 1
        for i in range(n):
            t = (i + .5) / n
            p, q = np.array(pts[i], float), np.array(pts[i + 1], float)
            along = p - q
            long = float(np.linalg.norm(along))
            if long < 1e-3:                                                      # (a frame in which it is folded up: still a piece, for .smooth())
                along, long = np.array([0, .01, 0]), .01
            nrm = np.array(normal, float)
            if abs(unit(along) @ unit(nrm)) > .95:
                nrm = np.array((.3, 1, .2)) if abs(unit(along)[1]) < .9 else np.array((.2, .3, -1))
            nrm = nrm - unit(along) * (unit(along) @ nrm)
            w = width(t) if callable(width) else width
            lk = look(t) if callable(look) else look
            self.panel(f'{name}_{i}', (p + q) / 2, along, nrm, w, long + 2 * ext + w * .5, lk, lk, w, lk)
            nm, frm, to, faces, rot = self.elements[-1]
            side = self.hints[f'{name}_{i}']
            for end in (('north', 'south') if side in ('up', 'down') else ('up', 'down')):
                faces.pop(end, None)

    def drop(self, name, tip, k=1.0, pic='bead'):
        """A drop that hangs with its tip at 'tip', 3.2 k high: its picture on two crossed sheets."""
        c = np.array(tip, float) + (0, -1.6 * k, 0)
        self.sheet(f'{name}_a', c, 2.0 * k, 3.2 * k, pic)
        self.sheet(f'{name}_b', c, 2.0 * k, 3.2 * k, pic, 'ew')


def frames(count, credit, draw, flip=False):
    """draw(m, f) for each frame f; all with one dict of hints, so that .smooth() can glide."""
    hints, out = {}, []
    for f in range(count):
        m = Shape(credit, hints)
        draw(m, f)
        m.flip = flip
        out.append(m)
    return out


def mix(a, b, t):
    return np.array(a, float) + (np.array(b, float) - np.array(a, float)) * t


# ------------------------------------------------------------------ the eye

EYE = 13.0                                                                       # half its width


def bulge(x, y):
    """How far the ball stands out at this place (toward the front)."""
    return -(math.sqrt(max(0.0, 256 - x * x - 1.15 * y * y)) - 9.2)


def lids(o):
    """The two lids' edges at this openness (0 shut, 1 open), and the socket round them: functions of -1..1."""
    arch = lambda u, p: max(0.0, 1 - u * u) ** p
    high, low = (lambda u: 7.4 * arch(u, .72) + .5 * u), (lambda u: -5.6 * arch(u, .85) + .5 * u)
    shut = lambda u: -2.9 * arch(u, .9) + .5 * u
    return high, low, (lambda u: shut(u) + (high(u) * .84 - shut(u)) * o), (lambda u: shut(u) + (low(u) * .8 - shut(u)) * o)


@model
def eye():
    openness = (0.0, .3, .74, 1.0, 1.16)

    def draw(m, f):
        o, cols = openness[f], 12
        high, low, up, down = lids(o)
        us = [-1 + 2 * i / cols for i in range(cols + 1)]
        at = lambda u, y, out: (-u * EYE, 8 + y, bulge(u * EYE, y) - out)        # (+x is its left)
        # the ball, a little behind the lids
        rows = 6
        ball = [[at(u, low(u) + (high(u) - low(u)) * (1 - r / rows), -.75) for u in us] for r in range(rows + 1)]
        m.skin('ball', ball, '@eye_ball', closed=False, lap=1.03)
        size, gaze = 5.0, .3
        spots = [-1 + 2 * i / 4 for i in range(5)]
        m.skin('iris', [[(-a * size, 8 + gaze + b * size, bulge(a * size, gaze + b * size) + .42) for a in spots] for b in reversed(spots)], '@iris', closed=False, lap=1.0, lap_h=1.0)
        # its lids: a crease, the lid, and the edge that is seen as a line
        upper = [[at(u, y(u), out) for u in us] for y, out in ((lambda u: high(u) * 1.0, .1), (lambda u: up(u) + (high(u) - up(u)) * .45, 1.0), (up, .95))]
        lower = [[at(u, y(u), out) for u in us] for y, out in ((down, .85), (lambda u: down(u) + (low(u) - down(u)) * .5, .8), (lambda u: low(u) * 1.0, .1))]
        m.skin('lid', upper, 'lid_wood', closed=False, back='wood_deep', lap=1.05, lap_h=1.04)
        m.skin('under', lower, 'lid_wood', closed=False, back='wood_deep', lap=1.05, lap_h=1.04)
        m.strand('line', [at(u, up(u) - .1, 1.15) for u in us], .5, 'light')
        m.strand('line_low', [at(u, down(u) - .05, 1.0) for u in us], .3, 'lid_shadow')
        # a crease cut into the upper lid, and a silver thread laid in it
        m.strand('crease', [at(u, up(u) + (high(u) - up(u)) * .55 + .25, 1.12) for u in us], .3, 'cord_dark')
        # the socket: a silver frame, dark wood behind
        for name, y, s in (('brow', high, 1), ('cheek', low, -1)):
            for i in range(cols):
                a, b = us[i], us[i + 1]
                p, q = np.array(at(a, y(a) + s * .75, .3)), np.array(at(b, y(b) + s * .75, .3))
                p, q = p + (0, 0, .5), q + (0, 0, .5)
                m.slab(f'{name}{i}', p, q, 1.9, 2.4, (0, s, -.15), 'rim_silver', 'rim_silver', ext=.25)
            m.strand(name + '_thread', [np.array(at(u, y(u) + s * 1.0, 1.05)) for u in us], .3, 'cord_dark')
        back = [[(-u * EYE * k, 8 + (high(u) if top else low(u)) * k, z) for u in us] for top, k, z in ((1, 1.1, .4), (1, .74, 3.6), (1, .2, 5.2))]
        back_low = [[(-u * EYE * k, 8 + low(u) * k, z) for u in us] for k, z in ((.2, 5.2), (.74, 3.6), (1.12, .4))]
        m.skin('back', back, 'wood_deep', closed=False, flip=True, lap=1.06, lap_h=1.05)
        m.skin('back_low', back_low, 'wood_deep', closed=False, flip=True, lap=1.06, lap_h=1.05)
        m.skin('back_mid', [back[2], back_low[0]], 'wood_deep', closed=False, flip=True, lap=1.1, lap_h=1.1)
        # the back of it is the back of the spindle's head: the whorl's silver spiral let into the wood
        m.panel('nape', (0, 8, 5.75), (0, 1, 0), (0, 0, 1), 9.4, 9.4, '@whorl')
        for s in (1, -1):                                                        # a knot of silver in each corner, its thread hanging
            c = np.array(at(-s, .5 * -s, .6))
            m.panel(f'corner{s}', c + (s * .9, 0, .4), (0, 1, 0), (0, 0, -1), 1.9, 1.9, 'silver', 'silver', 1.9, 'silver')
        # lashes are threads: they hang when it sleeps and stand up when it looks
        for i in range(9):
            u = (i - 4) / 4.9
            root = np.array(at(u, up(u) - .1, 1.2))
            fan = np.array([-u * .9, 0, 0])
            asleep, awake = unit(fan * .55 + (0, -1, -.35)), unit(fan * 1.1 + (0, 1, -.75))
            k = min(1, o)
            mid = unit(asleep * (1 - k) + awake * k + np.array([0, 0, -.9]) * (1 - abs(2 * k - 1)))
            long = (3.4 + 1.3 * (1 - u * u)) * (1.0 if i % 2 else 1.35)
            pts = [root, root + mid * long * .5 + (0, 0, -.25), root + mid * long + fan * .8 + (0, -.4 * (1 - k), 0)]
            m.strand(f'lash{i}', pts, lambda t: .42 - .14 * t, 'light')
            m.drop(f'tear{i}', pts[-1] + (0, .15, 0), .52 if i % 2 else .7)
    return frames(5, 'the eye carved into the spindle\'s head, 1.7 blocks wide: shut, waking, open, staring, wide (.frames(5).smooth()). Pivot 8,8,8, it looks to the front. '
                     '.glow().seeThrough()', draw)


# ------------------------------------------------------------------ threads

@model
def loosened():
    n = 22

    def draw(m, f):
        rnd = np.random.RandomState(5)
        for i in range(n):
            a0, h, far, bend, up, late = i / n + rnd.rand() * .03, -5.2 + 10.4 * ((i * 7) % n) / (n - 1), 12 + 7 * rnd.rand(), (rnd.rand() - .5) * .5, rnd.rand(), rnd.rand()
            pts = []
            for j in range(6):
                t = j / 5
                wound = around(a0 + t * .55, 2.5 + .12 * j, 2.5 + .12 * j, 8 + h + t * .9)
                slack = around(a0 + t * .5, 3 + 5.5 * t * (1 + .4 * late), 3 + 5.5 * t * (1 + .4 * late), 8 + h * 1.15 + sin(t * 5 + i) * 1.2)
                flung = around(a0 + bend * t, 2.2 + far * t, 2.2 + far * t, 8 + h * (1 + .7 * t) + (3 + 6 * up) * sin(t * pi * .8))
                falls = around(a0 + bend * 1.3 * t, 3 + far * 1.15 * t, 3 + far * 1.15 * t, 8 + h * (.9 + .5 * t) + 2 * sin(t * pi) - (7 + 6 * late) * t * t)
                pts.append((wound, slack, flung, falls)[f])
            m.strand(f't{i}', pts, lambda t: .46 - .2 * t, lambda t, i=i: ('light', 'river', 'light')[i % 3] if t < .75 else 'light_soft')
            m.drop(f'd{i}', pts[-1], (.3, .5, .75, .7)[f] * (1 if i % 2 else .7))
    return frames(4, f'the threads come off the spindle: wound, slack, flung out (2.3 blocks across), falling (.frames(4).smooth()). Pivot 8,8,8. {LIT}', draw)


@model
def skein():
    turns, per = 6, 10

    def draw(m, f):
        def at(t):
            k = 14.5 - 4 * t if f == 0 else 7.0 - 1.4 * t + .5 * sin(t * 40)
            return around(t * turns, k, k, .8 + 24 * t + (2.2 * sin(t * tau * turns * .5 + 1) if f == 0 else .6 * sin(t * tau * turns * .5)))
        for i in range(turns * per):
            p, q = at(i / (turns * per)), at((i + 1) / (turns * per))
            m.strand(f's{i}', [p, q], .62 if i % 4 else .5, ('light', 'light', 'river')[i // per % 3], normal=(p + q) / 2 * (1, 0, 1))
        end = at(1.0)
        loose = [end, end + (2, 2.4, -1), end + (1.4, 5.2, -2.4), end + (3.2, 7.4, -2.0)]
        m.strand('end', loose, lambda t: .5 - .2 * t, 'light_soft')
        m.drop('end_drop', loose[-1], .7)
        for i in range(6):
            m.drop(f'bead{i}', at((i + .5) / 6) + (0, -.2, 0), .55)
    return frames(2, f'one thread wound round a body 0.9 blocks wide and 1.6 tall: slack, tight (.frames(2).smooth()). Pivot 8,0,8. {LIT}', draw)


@model
def fork():
    """Two threads run up as one, and at the knot they part: silver to the left, river blue to the right."""
    split, top = 13.0, 33.0

    def draw(m, f):
        for s in (1, -1):
            wide = (.5, 5.0, 11.5, 11.5)[f]
            fallen = f == 3 and s < 0
            pts = []
            for j in range(5):                                                   # the stem: they are wound round each other
                t = j / 5
                pts.append((s * .75 * cos(t * 9), split * t, s * .75 * sin(t * 9)))
            for j in range(9):
                t = j / 8
                x, y = wide * sin(t * pi / 2) ** 1.25, split + (top - split) * t
                if fallen:                                                       # let go: it sinks beside its foot
                    x, y = 13.5 * sin(t * 2.2) + 1.5 * t, split + 5 * sin(t * pi) - (split - .6) * t ** 1.6
                pts.append((s * x, y, s * .5 * (1 - t)))
            look = 'light' if s > 0 else 'river'
            m.strand(f'arm{s}', pts, lambda t: .95 - .35 * t, lambda t, look=look: look if t < .86 else 'light_soft')
            m.drop(f'arm_drop{s}', pts[-1], 1.35)
            for i, k in enumerate((8, 10, 11)):                                  # what might have come of it: twigs
                root = np.array(pts[k])
                out = np.array([s * (-1 if i % 2 else 1) * 1.0, .35 if fallen else 1.0, (.5 if i % 2 else -.5)])
                long = (.3, 2.6, 4.8 - i, 4.8 - i if s > 0 else 2.0)[f]
                twig = [root, root + out * long * .5 + (0, .1, 0), root + out * long * (1, .8, 1.6)]
                m.strand(f'twig{s}_{i}', twig, .42, 'light_soft')
                m.drop(f'twig_drop{s}_{i}', twig[-1], (.15, .45, .7, .7)[f])
        for i in range(3):                                                       # the knot itself
            with m.turned(place((0, split, 0), y=60.0 * i, x=35)):
                m.panel(f'knot{i}', (0, 0, 0), (0, 1, 0), (0, 0, -1), 1.5, 4.2 - .4 * i, 'silver', 'silver', 1.5, 'silver')
        for i in range(8):                                                       # it stands in a small ring of its own
            a, b = around(i / 8, 4.6, 4.6, .3), around((i + 1) / 8, 4.6, 4.6, .3)
            m.strand(f'ring{i}', [a, b], .4, 'light_soft', normal=(0, 1, 0))
    return frames(4, f'a moment that splits, 2.1 blocks high: one thread, parting, two futures, the right one let go (.frames(4).smooth()). Pivot 8,0,8. {LIT}', draw)


# ------------------------------------------------------------------ the anchor

@model
def anchor():
    m = Shape('the whorl of the spindle pinned into the ground, its threads pegged down round it, 1.8 blocks across and 0.9 high. Pivot 8,0,8. .glow().seeThrough()')
    with m.turned(place((0, 1.5, 0), x=7.0, z=-5.0)):
        n = 16
        m.panel('top', (0, 1.55, 0), (0, 0, -1), (0, 1, 0), 15.2, 15.2, '@whorl')
        m.panel('dome', (0, 2.0, 0), (0, 0, -1), (0, 1, 0), 5.0, 5.0, ('@whorl', .335, .335, .665, .665), None, 1.0, 'wood_deep')
        for i in range(n):                                                       # its rim: turned wood, a silver band round it
            p = around((i + .5) / n, 7.15, 7.15, .55)
            w = 2 * 7.4 * math.tan(pi / n) * 1.03
            m.panel(f'rim{i}', p, (0, 1, 0), p * (1, 0, 1), w, 2.0, 'wood', None, 1.1, 'wood_deep')
            p = around((i + .5) / n, 7.55, 7.55, .55)
            m.panel(f'band{i}', p, (0, 1, 0), p * (1, 0, 1), w * 1.02, .5, 'light', None, .3, 'silver')
        # the shaft goes right through it, and down
        for i, (y0, y1, w, look) in enumerate(((13.6, 10.6, 1.0, 'wood'), (10.6, 9.6, 1.9, 'silver'), (9.6, 4.6, 1.5, 'wood'), (4.6, 3.4, 2.4, 'silver'), (3.4, -3.4, 1.9, 'wood_deep'))):
            m.slab(f'shaft{i}', (0, y1, 0), (0, y0, 0), w, w, (.4, 0, -1), look)
            m.slab(f'shaft_turned{i}', (0, y1 + .05, 0), (0, y0 - .05, 0), w * .96, w * .96, (1, 0, -.55), look)
        for i in range(5):                                                       # thread wound on it, just over the whorl
            for q in range(6):
                a, b = around(q / 6 + i * .1, 1.75, 1.75, 5.0 + i * .85), around((q + 1) / 6 + i * .1, 1.75, 1.75, 5.05 + i * .85)
                m.strand(f'wound{i}_{q}', [a, b], .8, 'light' if i % 2 else 'river', normal=a * (1, 0, 1))
        m.panel('head', (0, 14.2, 0), (0, 1, 0), (0, 0, -1), 1.7, 1.7, 'silver', 'silver', 1.7, 'silver')
    for i in range(6):                                                           # six threads hold it, each on a silver peg
        a = (i + .3) / 6
        p, q = around(a, 6.9, 6.9, 2.4), around(a + .015 * (-1) ** i, 13.6, 13.6, .5)
        mid = mix(p, q, .55) + (0, -.2, 0)
        m.strand(f'stay{i}', [p, mid, q], .34, 'light')
        with m.turned(place(q, x=0.0, y=-a * 360, about=(0, 0, 0))):
            m.slab(f'peg{i}', (0, -1.4, .7), (0, 1.9, -.5), .8, .8, (0, 0, -1), 'silver')
        m.drop(f'peg_drop{i}', mix(p, q, .5) + (0, -.05, 0), .5)
    return m


@model
def anchor_line():
    def draw(m, f):
        n, long = 9, 62.0
        pts = [((0, 1.5, -1.5)[f] * sin(pi * i / n) * (1 if i % 2 or f == 0 else .9), 15 + long * i / n, 0) for i in range(n + 1)]
        m.strand('line', pts, lambda t: .52 - .2 * t, lambda t: 'light' if t < .45 else 'light_soft' if t < .78 else 'light_faint')
        for i in range(4):
            m.drop(f'drop{i}', mix(pts[1 + i * 2], pts[2 + i * 2], .4) + (0, 0, 0), .8 - .12 * i)
        for i in range(3):                                                       # rings that hold it to the sky
            y = pts[2 + 2 * i][1]
            for q in range(8):
                r = 1.5 + .5 * i
                a, b = around(q / 8, r, r, y, pts[2 + 2 * i][0]), around((q + 1) / 8, r, r, y, pts[2 + 2 * i][0])
                m.strand(f'ring{i}_{q}', [a, b], .26, 'light_soft', normal=(0, 1, 0))
    return frames(3, f'the taut thread that goes up from the anchor, 3.9 blocks: still, and swinging to either side (.frames(3).smooth()). Pivot 8,0,8, as the anchor. {LIT}', draw)


# ------------------------------------------------------------------ wounds, knots, webs

@model
def scar():
    def draw(m, f):
        n = 8
        gap, pull = (2.1, .5, .32)[f], (0.0, 1.0, 1.0)[f]
        mid = lambda t: np.array([1.5 * sin(t * 4.2) - 3.0 * (t - .5), 17.5 - 19 * t, 0])
        half = lambda t: gap * sin(pi * min(1, max(0, t))) ** .7
        for s in (1, -1):
            edge_ = [mid(i / n) + (s * (half(i / n) + .25), 0, -.35) for i in range(n + 1)]
            m.strand(f'lip{s}', edge_, .85 if f < 2 else .05, 'cut')
            m.strand(f'old{s}', edge_, .05 if f < 2 else .8, 'lid_shadow')
            outer = [mid(i / n) + (s * (half(i / n) + .95), 0, -.1) for i in range(n + 1)]
            m.strand(f'skin{s}', outer, .7, 'lid')
        for i in range(n):                                                       # the dark in it
            a, b = i / n, (i + 1) / n
            c = mix(mid(a), mid(b), .5)
            m.panel(f'dark{i}', c + (0, 0, .05), mid(a) - mid(b), (0, 0, -1), 2 * half((a + b) / 2) + .3, float(np.linalg.norm(mid(a) - mid(b))) * 1.08, 'night')
        for i in range(5):                                                       # five stitches, each a thread that goes over it aslant
            t = (i + .75) / 5.6
            c, w = mid(t), (3.1 if f else 4.4)
            p, q = c + (w * .85, 1.0, -.5 - (0 if f else 1.6)), c + (-w * .85, -1.0, -.5 - (0 if f else .4))
            top = c + (0, .1 if f else 1.4, -1.2 - (.0 if f else 2.6))
            m.strand(f'stitch{i}', [p, mix(p, top, 1), q], .55, 'light')
            for k, e in enumerate((p, q)):
                m.panel(f'hole{i}_{k}', e + (0, 0, .1), (0, 1, 0), (0, 0, -1), .95, .95, 'cord_dark', None, .5, 'cord_dark')
        end = mid(1.0)
        tail = [mid(.9) + (-2.4, -.8, -.6), end + (-3.2, -1.5, -1.2 - pull), end + (-2.4, -3.6, -.8), end + (-3.4, -5.2, -.6)]
        m.strand('tail', tail, .42, 'light')
        m.drop('tail_drop', tail[-1], .75)
    return frames(3, 'an old wound, 1.2 blocks long: open, sewn shut, healed over (.frames(3).smooth()). Pivot 8,8,8, it looks to the front. .glow().seeThrough()', draw)


@model
def tangle():
    def draw(m, f):
        r = (6.4, 3.5, 3.0)[f]
        flat_ = (1.0, 1.0, .62)[f]
        for s, look in ((1, 'light'), (-1, 'river')):
            n = 26
            ball = lambda t: np.array([r * sin(2 * t + .6 * s) * (1.5 if f == 2 else 1), r * flat_ * sin(3 * t + 1.1) * s, r * .85 * cos(5 * t * .5 + s)])
            pts = [np.array([s * 13.0, (3.0 if f == 0 else .4) * -s, 0]), np.array([s * 9.0, (-2.0 if f == 0 else .2) * s, .4])]
            pts += [ball(tau * i / n * 1.02 + .3) for i in range(n + 1)]
            pts = [p + (0, 8, 0) for p in pts]
            m.strand(f'str{s}', pts, .72 if f < 2 else .8, look)
            m.drop(f'end{s}', pts[0] + (0, .1, 0), .7)
        for i in range(3):                                                       # what holds it: three turns of the dark one
            with m.turned(place((0, 8, 0), x=40.0 * i, z=60.0 * i)):
                k = (3.2, 2.2, 2.0)[f]
                for q in range(8):
                    a, b = around(q / 8, k, k, 0), around((q + 1) / 8, k, k, 0)
                    m.strand(f'hold{i}_{q}', [a, b], .55, 'cord_dark', normal=a)
    return frames(3, 'two threads in one knot, 0.8 blocks, their ends to the left and right: slack, tight, pulled (.frames(3).smooth()). Pivot 8,8,8. .glow().seeThrough()', draw)


@model
def web_node():
    m = Shape(f'the little web in which one of the caught hangs, upright, 1 block wide. Pivot 8,8,8. {LIT}')
    n, rnd = 9, np.random.RandomState(3)
    lens = [6.6 + 2.6 * rnd.rand() for _ in range(n)]
    at = lambda i, r, z=0.0: np.array([-r * sin(tau * i / n + .2), 8 + r * cos(tau * i / n + .2), z])
    for i in range(n):
        m.strand(f'spoke{i}', [at(i, .8), at(i, lens[i] * .55, .35), at(i, lens[i], 1.4)], lambda t: .42 - .14 * t, 'light')
        m.panel(f'hook{i}', at(i, lens[i], 1.4), (0, 1, 0), (0, 0, -1), .75, .75, 'silver', 'silver', .75, 'silver')
        for k, r in enumerate((2.4, 4.2, 6.0)):                                  # its rings sag between the spokes
            a, b = at(i, r, .1 * k), at(i + 1, r, .1 * k)
            m.strand(f'ring{k}_{i}', [a, mix(a, b, .5) * 1 + (at(i + .5, .0) - mix(a, b, .5)) * .1, b], .28, 'light_soft' if k else 'light')
    for i in range(3):
        m.drop(f'drop{i}', at(i * 3 + 1, 5.9) + (0, 0, -.2), .55)
    with m.turned(place((0, 8, -.2), z=45)):
        m.panel('heart', (0, 0, 0), (0, 1, 0), (0, 0, -1), 2.0, 2.0, 'silver', 'silver', 1.3, 'light')
        m.panel('heart_dark', (0, 0, -.5), (0, 1, 0), (0, 0, -1), 1.0, 1.0, 'night', None, .9, 'night')
    return m


# ------------------------------------------------------------------ debt

@model
def debt_cord():
    knots = 8

    def draw(m, f):
        sag = 6.0 * (1 - f / knots) ** 1.3 + .35
        at = lambda u: np.array([15 * u, 8 + 3.2 - sag * (1 - u * u), 0])        # -1..1, from its right to its left
        n = 24
        tw = .33
        for s in (0, 1):                                                         # two strands, laid round each other
            pts = [at(-1 + 2 * i / n) + (0, tw * cos(i * 1.3 + s * pi), tw * sin(i * 1.3 + s * pi)) for i in range(n + 1)]
            m.strand(f'cord{s}', pts, .62, 'light' if s else 'silver_dark')
        for s in (1, -1):                                                        # what it is tied to: a wooden peg at each end
            e = at(s)
            m.slab(f'peg{s}', e + (0, -2.4, 0), e + (0, 2.6, 0), 1.5, 1.5, (0, 0, -1), 'wood')
            m.panel(f'peg_top{s}', e + (0, 3.1, 0), (0, 1, 0), (0, 0, -1), 2.2, 1.1, 'silver', 'silver', 2.2, 'silver')
        for i in range(knots):
            c, k = at((i - (knots - 1) / 2) / knots * 1.72), 1.0 if i < f else .16
            tied = i < f
            for j, (x, z) in enumerate(((38, 20), (-42, 65), (12, -50))):
                with m.turned(place(c, x=float(x), z=float(z))):
                    m.panel(f'knot{i}_{j}', (0, 0, 0), (0, 1, 0), (0, 0, -1), 1.35 * k, 3.1 * k, 'cord_dark', 'cord_dark', 1.35 * k, 'cord_dark')
            m.panel(f'red{i}', c, (.5, 1, 0), (0, 0, -1), .8 * k, 2.7 * k, 'cut', 'cut', 2.7 * k, 'cut')
            tail = [c + (0, -1.0 * k, 0), c + (.35 * k, -2.6 * k, 0), c + (-.2 * k, -(5.2 if i % 2 else 4.2) * k, 0)]
            m.strand(f'tail{i}', tail, .4 * (1 if tied else .3), 'light_soft')
            m.drop(f'tail_drop{i}', tail[-1], .62 * k)
    return frames(9, 'the ledger of Fate: a cord between two pegs, 2 blocks long; as many of its eight knots are tied as the frame says, and it is that taut (.frames(9).smooth()). '
                     'Pivot 8,8,8. .glow().seeThrough()', draw)


@model
def hand():
    """The Gatherer has no arms. This is where they are."""
    lengths, thick = (8.2, 6.6, 5.4), (3.1, 2.7, 2.2)
    #        a finger: where it begins, and which way is outward (turns: 0 = front)
    roots = [((-5.4, 29.5, -4.6), -.065, .92), ((-1.9, 29.8, -5.8), -.02, 1.0), ((1.7, 29.8, -5.8), .02, 1.04), ((5.1, 29.5, -4.8), .065, .96), ((6.2, 30.0, 3.4), .36, .84)]
    bends = ((14, 34, 52), (30, 62, 86), (50, 94, 126), (64, 122, 160))

    def draw(m, f):
        spread = (1.25, 1.1, 1.0, .9)[f]
        # the palm hangs flat over whoever it takes
        with m.turned(place((0, 0, 0), x=(-8.0, -4.0, 0.0, 0.0)[f], about=(0, 33, 0))):
            m.panel('palm', (0, 31.6, -.6), (0, 0, -1), (0, 1, 0), 13.0, 11.0, 'marble', 'marble', 4.2, 'marble')
            m.panel('palm_soft', (4.3, 30.8, 2.0), (0, 0, -1), (0, 1, 0), 5.6, 7.4, 'marble', 'marble', 4.8, 'marble')
            m.panel('heel', (0, 32.8, 3.6), (0, 0, -1), (0, 1, 0), 9.4, 5.6, 'marble', 'marble', 4.4, 'marble')
            for i in range(4):                                                   # sinews are threads under the skin
                x = -5.0 + i * 3.35
                m.strand(f'sinew{i}', [(x * .45, 36.4, 2.5), (x * .8, 34.4, -1.0), (x, 33.3, -4.6)], .7, 'river')
        for i, (root, turn_, k) in enumerate(roots):
            out = np.array([sin(tau * turn_ * spread), 0, -cos(tau * turn_ * spread)])
            p, thumb = np.array(root, float), i == 4
            for j in range(3):
                a = math.radians(bends[f][j] * (.92 if thumb else 1) + (0 if thumb else (i - 1.5) * 2.0))
                d = out * cos(a) + np.array([0, -1, 0]) * sin(a)
                q = p + d * lengths[j] * k
                m.slab(f'f{i}_{j}', p, q, thick[j] * (1.12 if thumb else 1), thick[j], out + (0, .3, 0), 'marble', 'marble', ext=.45)
                m.slab(f'j{i}_{j}', p - d * .9, p + d * .9, thick[j] * 1.12, thick[j] * 1.12, out + (0, .3, 0), 'marble', 'marble')
                p = q
            n = np.cross(np.cross(d, out + (0, .31, 0)), d)
            m.slab(f'nail{i}', p - d * 2.4 + unit(n) * .75, p + d * 1.0 + unit(n) * .55, 1.55, 1.0, n, 'night', 'cord_dark')
            hang = (9, 7, 2.2, .5)[f] * (1 if i % 2 else .75)                    # a thread on every finger
            m.strand(f'thread{i}', [p, p + (0, -hang * .5, 0), p + (0, -hang, 0)], .32, 'light')
            m.drop(f'thread_drop{i}', p + (0, -hang, 0), (.95, .85, .5, .3)[f])
        # the arm: linen at the wrist, and over that it is not there: only the threads it hangs from
        m.slab('wrist', (0, 32.5, 3.0), (0, 40.5, 4.2), 6.6, 5.0, (0, 0, -1), 'marble', 'marble')
        m.slab('arm', (0, 40.0, 4.1), (0, 47.0, 4.8), 7.4, 5.8, (0, 0, -1), 'marble', 'marble')
        for i in range(12):
            a = (i + .5) / 12
            p = around(a, 4.6, 3.8, 39.4, 0, 4.0)
            q = around(a, 5.7, 4.8, 48.0 + 1.6 * sin(i * 2.4), 0, 4.8)
            m.panel(f'sleeve{i}', mix(p, q, .5), q - p, (p - (0, 0, 4.0)) * (1, 0, 1), 3.0, float(np.linalg.norm(q - p)), 'linen', 'dress_in')
        for i in range(3):                                                       # wound three times with thread
            for q in range(10):
                a, b = around(q / 10, 4.9, 4.1, 39.6 + i * 1.05, 0, 4.0), around((q + 1) / 10, 4.9, 4.1, 39.6 + i * 1.05 + (.1 if i else 0), 0, 4.0)
                m.strand(f'cuff{i}_{q}', [a, b], .7, 'cord_dark' if i == 1 else 'light', normal=a - (0, 0, 4.0))
        for i in range(13):
            a = i / 13
            base = around(a, 4.2, 3.4, 47.0, 0, 4.8)
            high = [base + np.array([1.7 * sin(j * 1.1 + i), j * (4.0 + 1.6 * ((i * 5) % 4) / 3), 1.4 * cos(j * .9 + i)]) * (1 if j else 0) for j in range(4)]
            m.strand(f'unravel{i}', high, lambda t: .6 - .25 * t, lambda t, i=i: ('light', 'river')[i % 2] if t < .4 else 'light_soft' if t < .75 else 'light_faint')
    return frames(4, 'an arm that ends in threads, 4 blocks long at scale 1.6: its hand open, reaching, closing, closed over whoever stands at its pivot (.frames(4).smooth()). '
                     'Pivot 8,14,8. .glow().seeThrough()', draw)


# ------------------------------------------------------------------ judgement

@model
def law_blade():
    m = Shape('the Judge\'s great knife, 3 blocks long, point down: black spine, silver edge, the words of the law it answers for, and the threads of that law round its guard. '
              'Pivot 8,0,8 = its point. .glow().seeThrough()')
    #       height, the spine's x, the edge's x: a broad knife whose edge runs down to a point under its spine
    rows = ((38.0, 3.2, -4.0), (33.0, 3.5, -4.6), (25.0, 3.6, -5.0), (16.0, 3.7, -4.6), (8.0, 3.6, -2.4), (2.6, 3.0, .6), (0.0, 2.3, 1.7))
    shift = -2.0
    for i, ((y0, a0, b0), (y1, a1, b1)) in enumerate(zip(rows, rows[1:])):
        a0, b0, a1, b1 = a0 + shift, b0 + shift, a1 + shift, b1 + shift
        cols = 3
        for c in range(cols):
            t0, t1 = c / cols, (c + 1) / cols
            top, low = np.array([mix(a0, b0, (t0 + t1) / 2), y0, 0]), np.array([mix(a1, b1, (t0 + t1) / 2), y1, 0])
            w = max(abs(a0 - b0), abs(a1 - b1)) / cols * 1.08
            thick = (1.3, .95, .5)[c]
            v0, v1 = 1 - y0 / 38, 1 - y1 / 38
            # seen from the front its spine is on the left (+x)
            m.panel(f'side{i}_{c}', (top + low) / 2, top - low, (0, 0, -1), w, float(np.linalg.norm(top - low)) * 1.02, ('@law_side', t0, v0, t1, v1), ('@law_side', t1, v0, t0, v1), thick,
                    'blade_dark' if c < 2 else 'silver')
    # guard, grip, pommel
    m.panel('guard', (-1.6, 39.2, 0), (0, 1, 0), (0, 0, -1), 14.0, 1.7, 'silver', 'silver', 2.6, 'silver')
    for s in (1, -1):
        with m.turned(place((-1.6 + s * 7.2, 39.6, 0), z=-s * 32.0)):
            m.panel(f'horn{s}', (0, 0, 0), (0, 1, 0), (0, 0, -1), 2.2, 3.0, 'silver', 'silver', 2.0, 'silver')
    m.slab('grip', (-1.6, 40.0, 0), (-1.6, 48.5, 0), 2.0, 2.0, (0, 0, -1), 'ebony')
    for i in range(4):
        m.panel(f'wire{i}', (-1.6, 41.4 + i * 2.0, 0), (0, 1, 0), (0, 0, -1), 2.4, .5, 'silver', 'silver', 2.4, 'silver')
    with m.turned(place((-1.6, 49.9, 0), z=45)):
        m.panel('pommel', (0, 0, 0), (0, 1, 0), (0, 0, -1), 2.8, 2.8, 'silver', 'silver', 2.2, 'light')
    for i in range(3):                                                           # three knots on the guard: three times broken
        x = 2.6 - i * 4.2
        for j, (rx, rz) in enumerate(((35, 25), (-40, 60))):
            with m.turned(place((x, 38.6, -1.6), x=float(rx), z=float(rz))):
                m.panel(f'knot{i}_{j}', (0, 0, 0), (0, 1, 0), (0, 0, -1), 1.3, 2.7, 'light', 'light', 1.3, 'light')
        m.panel(f'knot_red{i}', (x, 38.6, -2.6), (0, 1, 0), (0, 0, -1), .9, .9, 'cut', 'cut', .6, 'cut')
        for s in (1, -1):
            pts = [(x, 38.2, -1.7 if s > 0 else 1.5), (x + s * 1.1, 35.4 - i, -2.2 * s), (x + s * .5, 31.8 - 2 * i, -1.9 * s), (x + s * 1.6, 28.6 - 2.5 * i, -2.0 * s)]
            m.strand(f'law{i}_{s}', pts, .42, lambda t: 'light' if t < .7 else 'light_soft')
            m.drop(f'law_drop{i}_{s}', pts[-1], .7)
    return m


@model
def rift():
    """A curtain of threads drawn aside, tall as a door. Its dark is seen from before and from behind."""
    tall, n = 40.0, 12

    def draw(m, f):
        wide = (.25, 4.0, 8.6)[f]
        half = lambda t: wide * sin(pi * t) ** .8 + .05
        for i in range(n):                                                       # the dark behind
            a, b = i / n, (i + 1) / n
            w = 2 * min(half(a), half(b)) + .55
            y = tall * (1 - (a + b) / 2)
            k = min(1.0, w / 17.5)
            m.panel(f'dark{i}', (0, y, 0), (0, 1, 0), (0, 0, -1), w, tall / n * 1.03, ('@beyond', .5 - k / 2, a, .5 + k / 2, b), ('@beyond', .5 + k / 2, a, .5 - k / 2, b))
        for s in (1, -1):
            for k in range(5):                                                   # threads pushed together at both sides, like cloth
                off, z = k * (.55 + .35 * f), (.55 if k % 2 else -.55) * (1 + .3 * k)
                pts = [np.array([s * (half(t) + off * sin(pi * t) ** .5 + .1 * k), tall * (1 - t) + (1.4 * k if t == 0 else 0) - (.5 * k if t == 1 else 0) * 0, z * sin(pi * t)]) for t in [j / 9 for j in range(10)]]
                m.strand(f'hang{s}_{k}', pts, .62 - .07 * k, ('light', 'cord_dark', 'light', 'river', 'light_soft')[k])
            for k in range(4):                                                   # what still crosses it hangs torn
                t = .22 + .17 * k
                root = np.array([s * half(t), tall * (1 - t), -.7])
                long = (.4, 1.6, 3.4)[f]
                torn = [root, root + (-s * long * .7, -.4 * long, -.2), root + (-s * long * .75, -1.35 * long, -.3)]
                m.strand(f'torn{s}_{k}', torn, .36, 'light_soft')
                m.drop(f'torn_drop{s}_{k}', torn[-1], (.1, .4, .62)[f])
        for y, s in ((tall + .4, 1), (-.0, -1)):
            m.panel(f'end{s}', (0, y + (0 if s > 0 else .7), 0), (0, 1, 0), (0, 0, -1), 1.7, 1.7, 'silver', 'silver', 1.7, 'silver')
        up = [(0, tall + 1 + 3 * j, 0) for j in range(4)]
        m.strand('up', up, .5, lambda t: 'light' if t < .3 else 'light_soft' if t < .7 else 'light_faint')
    return frames(3, 'threads drawn aside, 2.5 blocks high and 1.1 wide when they are open: shut, parting, open (.frames(3).smooth()). Pivot 8,0,8. .glow().seeThrough()', draw)


@model
def gash():
    def draw(m, f):
        n, long = 9, 46.0
        wide = (.35, 3.1, .5)[f]
        line = lambda t: np.array([1.1 * sin(t * 7), 8 + long / 2 - long * t, 0])
        half = lambda t: wide * (max(0.0, sin(pi * t)) ** .75) * (1 + .22 * sin(t * 23)) + .06
        for i in range(n):
            a, b = i / n, (i + 1) / n
            p, q = line(a), line(b)
            c, w = (p + q) / 2, 2 * (half((a + b) / 2) if 0 < i < n - 1 else .55 * half((a + b) / 2))
            m.panel(f'dark{i}', c, p - q, (0, 0, -1), w + .1, float(np.linalg.norm(p - q)) * 1.06, 'night', 'night')
        for s in (1, -1):
            lip = [line(i / n) + (s * half(i / n), 0, 0) for i in range(n + 1)]
            m.strand(f'red{s}', lip, lambda t: .28 + .5 * sin(pi * t), 'cut')
            rim = [line(i / n) + (s * (half(i / n) + .55 * sin(pi * i / n)), 0, 0) for i in range(n + 1)]
            m.strand(f'rim{s}', rim, lambda t: .2 + .26 * sin(pi * t), 'light')
            for k in range(6):                                                   # threads it went through: their ends spring back
                t = .16 + .135 * k
                root = line(t) + (s * (half(t) + .4), 0, .1 * s)
                reach, drop_ = (6.0, 7.4, 5.6)[f] * (1 if k % 2 else .7), (0, 1.4, 6.0)[f]
                pts = [root, root + (s * reach * .5, .7 - drop_ * .2, .5 * s), root + (s * reach, .2 - drop_, .9 * s)]
                m.strand(f'thread{s}_{k}', pts, .36, lambda u: 'light' if u < .5 else 'light_soft')
    return frames(3, 'a cut that hangs in the air, 2.9 blocks long, upright: thin, open, closing (.frames(3).smooth()). Pivot 8,8,8. .glow().seeThrough()', draw)


@model
def blessing():
    n = 16

    def draw(m, f):
        for i in range(n):
            t = (i + .5) / n
            if f == 0:
                p, turn_, lean = around(t, 9.2, 9.2, 8), t, 0.0
            else:                                                                # it opens at the front (where it is cut) and falls
                open_ = (0, .1, .24)[f]
                u = open_ + t * (1 - 2 * open_)
                r = (0, 9.8, 12.5)[f]
                end = abs(t - .5) * 2
                p, turn_, lean = around(u, r, r, 8 + (0, .2, -5.5)[f] - (0, 1.6, 4.5)[f] * end ** 2 + (0, 0, 2.2)[f] * sin(t * 9), 0, (0, .6, 2.0)[f]), u, (0, 8.0, 30.0)[f] * sin(t * 9)
            out = around(turn_, 1, 1, 0)
            w = 2 * 9.2 * math.tan(pi / n) * 1.04
            up = unit(np.array([0, 1, 0]) + out * math.tan(math.radians(lean)))
            m.panel(f'band{i}', p, up, out, w, 2.7, ('@ribbon_silver', 0, 0, .5, 1), ('@ribbon_silver', .5, 0, 0, 1))
            if i % 4 == 1:
                m.drop(f'drop{i}', p + (0, -1.2, 0), .85)
        for s, i in ((1, 0), (-1, n - 1)):                                       # red where it was cut
            e = m.elements[0]
            t = (0.0 if s > 0 else 1.0)
            open_ = (0, .1, .24)[f]
            u, r = open_ + t * (1 - 2 * open_), (9.2, 9.8, 12.5)[f]
            p = around(u, r, r, 8 + (0, .2, -5.5)[f] - (0, 1.6, 4.5)[f] + (0, 0, 2.2)[f] * sin(t * 9), 0, (0, .6, 2.0)[f])
            m.panel(f'red{s}', p, (0, 1, 0), around(u, 1, 1, 0), .55 if f else .05, 2.8 if f else .05, 'cut', 'cut', .3, 'cut')
    return frames(3, 'a silver ribbon round a breast, 1.2 blocks across: whole, cut at the front, falling (.frames(3).smooth()). Pivot 8,8,8. .glow().seeThrough()', draw)


@model
def balance():
    def draw(m, f):
        tip = (0.0, 21.0, 34.0)[f]
        fall = (0, 0, 3.0)[f]
        with m.turned(place((0, 8 - fall, 0), z=tip)):                           # the spindle lies across: that is the beam
            for i, (x0, x1, w, look) in enumerate(((-13, -9, 1.0, 'wood'), (-9, -4.2, 1.5, 'wood_deep'), (4.2, 9, 1.5, 'wood_deep'), (9, 13, 1.0, 'wood'), (-4.4, 4.4, 1.7, 'wood'))):
                m.slab(f'beam{i}', (x1, 0, 0), (x0, 0, 0), w, w, (0, 0, -1), look)
            for i in range(7):                                                   # thread wound on its middle
                x = -3.0 + i
                k = 2.9 - .22 * abs(i - 3)
                with m.turned(place((x, 0, 0), x=45.0 * (i % 2))):
                    m.panel(f'wound{i}', (0, 0, 0), (0, 1, 0), (0, 0, -1), 1.04, k, 'light' if i % 2 else 'river', 'light' if i % 2 else 'river', k, 'light' if i % 2 else 'river')
            for s in (1, -1):
                m.panel(f'collar{s}', (s * 4.6, 0, 0), (0, 1, 0), (0, 0, -1), .9, 3.4, 'silver', 'silver', 3.4, 'silver')
                m.panel(f'cap{s}', (s * 13.2, 0, 0), (0, 1, 0), (0, 0, -1), 1.3, 1.7, 'silver', 'silver', 1.7, 'silver')
            m.panel('eyelet', (0, 2.1, 0), (0, 1, 0), (0, 0, -1), 1.0, 1.4, 'silver', 'silver', 1.0, 'silver')
        a = math.radians(tip)
        for s in (1, -1):                                                        # the pans hang straight whatever the beam does
            e = np.array([s * 12.6 * cos(a), 8 - fall + s * 12.6 * sin(a), 0])
            dish = e + (0, -9.5, 0)
            for q in range(3):
                r = around(q / 3 + .08, 3.7, 3.7, dish[1] + .4, dish[0])
                m.strand(f'cord{s}_{q}', [e, mix(e, r, .55) + (0, .2, 0), r], .3, 'light')
            for q in range(8):
                p = around((q + .5) / 8, 2.9, 2.9, dish[1] - .35, dish[0])
                m.panel(f'pan{s}_{q}', p, (p - dish) * (1, 0, 1) + (0, 1.6, 0), (p - dish) * (1, 0, 1) + (0, -2.2, 0), 2.5, 2.7, 'silver', 'light')
            m.panel(f'dish{s}', dish + (0, -1.2, 0), (0, 0, -1), (0, 1, 0), 3.6, 3.6, 'light', 'silver', .4, 'silver')
        left = np.array([12.6 * cos(a), 8 - fall + 12.6 * sin(a) - 10.0, 0])
        right = np.array([-12.6 * cos(a), 8 - fall - 12.6 * sin(a) - 10.0, 0])
        m.drop('soul', left + (0, 4.6, 0), 1.75)                        # a drop against a knife: what was lived against what is owed
        with m.turned(place(right + (0, 1.2, 0), z=62.0, y=24.0)):
            m.slab('knife', (0, -2.6, 0), (0, 2.2, 0), 1.3, .5, (0, 0, -1), 'blade_dark', 'silver')
            m.slab('knife_edge', (.75, -2.3, 0), (.75, 2.2, 0), .5, .3, (0, 0, -1), 'light')
            m.panel('knife_guard', (0, 2.5, 0), (0, 1, 0), (0, 0, -1), 2.4, .6, 'silver', 'silver', .9, 'silver')
            m.slab('knife_grip', (0, 2.6, 0), (0, 4.8, 0), .8, .7, (0, 0, -1), 'ebony')
        top = [np.array([0, 10.2 - fall * .2, 0]), np.array([(0, 0, 1.0)[f], 15.0, 0]), np.array([0, 20.0, 0]), np.array([0, 27.0, 0])]
        m.strand('hung', top, .46, lambda t: 'light' if t < .6 else 'light_soft')
        m.panel('cut', (0, 10.6, 0), (0, 1, 0), (0, 0, -1), (.05, .05, .9)[f], (.05, .05, .9)[f], 'cut', 'cut', (.05, .05, .9)[f], 'cut')
    return frames(3, 'the spindle as the beam of a balance, a drop in one pan and a knife in the other, 1.8 blocks wide: level, tipped to the knife, its thread cut (.frames(3).smooth()). '
                     'Pivot 8,8,8 = the beam. .glow().seeThrough()', draw)


@model
def thread_heart():
    """Wound like a ball of yarn: eleven rows of thread; its left half (seen from the front, the right) comes off."""
    rows = [(6.0, 1.2, 4.6), (4.9, .5, 5.9), (3.7, 0, 6.6), (2.5, 0, 6.7), (1.3, 0, 6.4), (.1, 0, 5.8), (-1.1, 0, 5.0), (-2.3, 0, 4.0), (-3.5, 0, 3.0), (-4.7, 0, 1.9), (-5.8, 0, .9)]

    def draw(m, f):
        for j, (y, x0, x1) in enumerate(rows):
            for s in (1, -1):
                deep = 1.1 + 1.7 * math.sqrt(max(.05, 1 - (y / 7.2) ** 2))
                goes = s < 0                                                     # which half
                for side in (-1, 1):                                             # its front and its back
                    base = [np.array([s * (x0 + .1), 8 + y + .22 * sin(j), side * deep]), np.array([s * (x0 + (x1 - x0) * .6), 8 + y - .15, side * deep * .86]), np.array([s * x1, 8 + y - .3, side * .3])]
                    if goes and f:                                               # it comes off whole, turns as it falls, and only then its rows slip apart
                        off, turn_, open_, k = ((1.1, -.5, 0), 9.0, 1.0, 1.0) if f == 1 else ((4.0, -3.2, -.8), 33.0, 1.06, .94) if f == 2 else ((6.4, -10.5, -1.4), 74.0, 1.55, .72)
                        c, sn = cos(math.radians(turn_)), sin(math.radians(turn_))
                        slip = (0, 0, .25, 1.5)[f] * sin(j * 1.9)
                        base = [np.array([-(4.0 + (-x - 3.0) * k * c + (y_ - 8) * k * open_ * sn + slip * c + off[0]) + 1.0, 8 + (y_ - 8) * k * open_ * c - (-x - 3.0) * k * sn - slip * sn + off[1], z * k + off[2]])
                                for x, y_, z in base]
                    m.strand(f'r{j}_{s}_{side}', base, .92 if not goes or f == 0 else (.9, .8, .55)[f - 1], ('light', 'river', 'light')[(j + (side > 0)) % 3], normal=(0, .2, side))
        for j in range(7):                                                       # where it was torn: red
            y = 4.2 - j * 1.6
            k = (.03, .5, 1.0, .9)[f]
            m.panel(f'red{j}', (.12, 8 + y, -.2 if j % 2 else .3), (.3 * (-1) ** j, 1, 0), (0, 0, -1), 1.0 * k, 1.9 * k, 'cut', 'cut', 2.6 * k, 'cut')
        thread = [(2.0, 14.0, -1.5), (3.2, 17, -.6), (1.0, 19.2, 0), (2.2, 22.0, 0)]
        m.strand('hung', thread, .4, 'light_soft')
    return frames(4, 'a heart of wound thread, 0.85 blocks: whole, one half comes loose, falls, half a heart (.frames(4).smooth()). Pivot 8,8,8. .glow().seeThrough()', draw)


# ------------------------------------------------------------------ music

@model
def fan():
    n = 9

    def draw(m, f):
        for i in range(n):
            u = (i - (n - 1) / 2) / ((n - 1) / 2)
            a = math.radians(58 * u)
            long = 27 - 5.5 * abs(u) ** 1.5
            way, side = np.array([-sin(a), cos(a), 0]), np.array([cos(a), sin(a), 0])
            pts = []
            for j in range(8):
                t = j / 7
                p = way * long * t + (0, 0, -3.2 * sin(t * pi / 2) * (1 - .35 * u * u))
                if f in (1, 2):                                                  # each swings in its own number of waves
                    p = p + side * (.95 * sin(pi * t * (1 + i % 3)) * (1 if (f == 1) == (i % 2 == 0) else -1))
                if f == 3:                                                       # snapped: the ends fly up and curl, the rest falls to the front
                    p = way * long * t * (1 - .35 * t) + side * 2.6 * sin(t * 7 + i) * t + (0, -9.5 * t * t - 2 * t, -4 * t - 3 * t * sin(i * 2.0))
                pts.append(p)
            m.strand(f's{i}', pts, lambda t: .34 + .14 * t, lambda t, i=i: 'light' if t < .85 else 'light_soft')
            m.drop(f'd{i}', pts[-1] + (0, .3, 0), 1.0 if i % 2 else .75)
        for s in (1, -1):                                                        # what they are stretched over; it breaks in the middle
            arc = []
            for j in range(6):
                u = -s * j / 5
                p = np.array([-sin(math.radians(58 * u)) * 15.5, cos(math.radians(58 * u)) * 15.5, -2.35])
                if f == 3:
                    p = np.array([s * (4.0 + 1.7 * j), 13.5 - 2.6 * j - 3.5 * (1 - j / 5) ** 2 * 1.2, -3.5 - .5 * j])
                arc.append(p)
            m.strand(f'bridge{s}', arc, .62, 'silver')
            m.drop(f'bridge_drop{s}', arc[-1], .9)
            m.panel(f'torn{s}', arc[0], (0, 1, 0), (0, 0, -1), .9 if f == 3 else .05, .9 if f == 3 else .05, 'cut', 'cut', .9 if f == 3 else .05, 'cut')
        with m.turned(place((0, .3, 0), z=45)):
            m.panel('root', (0, 0, 0), (0, 1, 0), (0, 0, -1), 1.6, 1.6, 'silver', 'silver', 1.6, 'silver')
    return frames(4, f'nine strings that fan out from one hand, 2.6 blocks wide and 1.7 high: still, swinging to either side, snapped (.frames(4), .smooth() for the last). Pivot 8,0,8. {LIT}', draw)


@model
def grand_stave():
    m = Shape(f'three staves that wind outward and up from whoever stands in the middle, 6 blocks across and 1.9 high, white: tint it. Pivot 8,0,8. {LIT}')
    arms, segs = 3, 15
    for arm in range(arms):
        def at(t):
            r = 13 + 36 * t ** 1.1
            return around(arm / arms + t * .62, r, r, 3.5 + 19 * t ** 1.4 + 2.0 * sin(t * 9 + arm))
        for i in range(segs):
            t0, t1 = i / segs, (i + 1) / segs
            a, b = at(t0), at(t1)
            mid, way = (a + b) / 2, b - a
            out = unit(mid * (1, 0, 1))
            high = 5.4 + 5.2 * (t0 + t1) / 2
            u0, u1 = (i * .14 + arm * .33) % 1, 0
            u1 = min(1.0, u0 + .14)
            up = np.cross(way, np.cross(np.array([0, 1, 0]), way))
            m.panel(f'arm{arm}_{i}', mid, up, out, float(np.linalg.norm(way)) * 1.03, high, ('@stave', u0, 0, u1, 1), ('@stave', u1, 0, u0, 1))
        end = at(1.0)
        for k in range(3):
            p = at(.55 + .2 * k)
            pts = [p + (0, -3.2 - k, 0), p + (0, -6.0 - 1.6 * k, 0)]
            m.strand(f'hang{arm}_{k}', pts, .4, 'light_soft')
            m.drop(f'drop{arm}_{k}', pts[-1], 1.6)
    return m


# ------------------------------------------------------------------ the page of an Edict

@model
def page():
    rows, wide, long = 8, 12.0, 26.0

    def draw(m, f):
        open_ = (.06, .5, 1.0)[f]
        top = 8 + long / 2 * (.35 + .65 * open_)
        for k, y in ((0, top), (1, top - long * open_ - 1.6)):                   # a spindle above, one below
            for i, (x0, x1, w, look) in enumerate(((-8.6, 8.6, 1.1, 'wood'), (-wide / 2 - .3, wide / 2 + .3, (3.0, 2.3, 1.9)[f] if k else 2.0, 'linen'))):
                m.slab(f'rod{k}_{i}', (x1, y, 0), (x0, y, 0), w, w, (0, 0, -1), look)
                m.slab(f'rod_turned{k}_{i}', (x1 - .05, y, 0), (x0 + .05, y, 0), w * .95, w * .95, (0, 1, -1), look)
            for s in (1, -1):
                m.panel(f'knob{k}_{s}', (s * 8.9, y, 0), (0, 1, 0), (0, 0, -1), 1.2, 2.1, 'silver', 'silver', 2.1, 'silver')
        wave = lambda t: .9 * sin(t * 6.0) * open_
        for i in range(rows):
            t0, t1 = i / rows, (i + 1) / rows
            a, b = np.array([0, top - .8 - long * open_ * t0, wave(t0)]), np.array([0, top - .8 - long * open_ * t1, wave(t1)])
            m.panel(f'cloth{i}', (a + b) / 2, a - b, np.cross(np.array([1, 0, 0]), a - b) * (1 if np.cross(np.array([1, 0, 0]), a - b)[2] < 0 else -1), wide,
                    float(np.linalg.norm(a - b)) * 1.03, ('@written_linen', 0, t0, 1, t1), ('@written_linen', 1, t0, 0, t1))
        for s in (1, -1):                                                        # hung by two threads
            pts = [(s * 7.6, top + .4, 0), (s * 5.0, top + 5, 0), (0, top + 9, 0)]
            m.strand(f'hung{s}', pts, .36, 'light')
        m.strand('up', [(0, top + 9, 0), (0, top + 13, 0), (0, top + 17, 0)], .4, lambda t: 'light' if t < .5 else 'light_soft')
        for s in (1, -1):
            m.drop(f'tassel{s}', (s * 8.9, top - long * open_ - 2.6, 0), 1.0)
    return frames(3, 'a strip of linen between two spindles with a law sewn on it, 1.1 blocks wide and 2 long: rolled up, half open, open (.frames(3).smooth()). Pivot 8,8,8, it is read '
                     'from the front. .glow().seeThrough()', draw)


@model
def needle():
    m = Shape('a silver needle, its thread behind it, 1 block and as much thread, point up. Pivot 8,8,8. .glow().seeThrough()')
    for i, (y0, y1, w) in enumerate(((18.0, 15.5, .35), (15.5, 11, .7), (11, 4, .95), (4, 1.6, 1.25), (-.6, -1.6, 1.0))):
        m.slab(f'steel{i}', (0, y1, 0), (0, y0, 0), w, w, (.3, 0, -1), 'silver' if i else 'light', 'light')
    for s in (1, -1):                                                            # the eye
        m.slab(f'eye{s}', (s * .55, -.7, 0), (s * .55, 1.8, 0), .42, .8, (0, 0, -1), 'silver')
    pts = [(0, .4, -.6), (.7, -1.8, .5), (-.6, -5, 1.0), (.9, -8.5, .2), (-.7, -12, -.7), (.6, -15.5, 0), (0, -18.5, .4)]
    m.strand('thread', pts, lambda t: .5 - .2 * t, lambda t: 'light' if t < .45 else 'light_soft' if t < .8 else 'light_faint')
    return m


@model
def pale_flame():
    out = []
    for f, pic in enumerate(('flame_a', 'flame_b', 'flame_c')):
        m = Shape(f'cold fire that eats a thread, 1 block wide and 1.6 high, three pictures of it (.frames(3)). Pivot 8,0,8. {LIT}')
        m.flip = True
        for i in range(3):
            c, s = cos(math.radians(60 * i + 20 * f)), sin(math.radians(60 * i + 20 * f))
            u0, u1 = ((0, 1), (1, 0))[(i + f) % 2]
            m.panel(f'p{i}', (0, 13, 0), (0, 1, 0), (s, 0, -c), 15.5, 26, (f'@{pic}', u0, 0, u1, 1), (f'@{pic}', u1, 0, u0, 1))
        out.append(m)
    return out


# ------------------------------------------------------------------ pictures over the screen (textures/gui/fate_spindle/fx_*.png)

SCREEN = (256, 144)


def rim(power=2.0, wide=1.0):
    """0 in the middle of the screen, 1 at its corners."""
    w, h = SCREEN
    v, u = (np.mgrid[0:h, 0:w] + .5) / [[[h]], [[w]]] * 2 - 1
    return np.clip((np.abs(u) ** 2.6 + np.abs(v) ** 2.6) ** (1 / 2.6) * wide, 0, 1.4) ** power


def edge_threads(ink, seed, count, reach, width=.5):
    """Threads that come in from the edge of the screen and bend back out of it."""
    rnd = np.random.RandomState(seed)
    w, h = 64, 36
    for i in range(count):
        side, t = i % 4, rnd.rand()
        r = reach * (.5 + .5 * rnd.rand())
        a, b, c = {0: ((t * w, -1), ((t + .1) * w, r), ((t + .24) * w, -1)), 1: ((w + 1, t * h), (w - r * 1.4, (t + .12) * h), (w + 1, (t + .3) * h)),
                   2: ((t * w, h + 1), ((t - .1) * w, h - r), ((t - .24) * w, h + 1)), 3: ((-1, t * h), (r * 1.4, (t - .12) * h), (-1, (t - .3) * h))}[side]
        ink.curve([a, mixed(a, b, .6), b, mixed(b, c, .5), c], width)
    return ink


def mixed(a, b, t):
    return tuple(p + (q - p) * t for p, q in zip(a, b))


def screen_shiver():
    """Something is about to happen: silver threads at the edge of sight, drawn tight."""
    ink = edge_threads(Ink(*SCREEN, units=(64, 36), big=4), 3, 26, 6.5, .26)
    m = np.clip(rim(1.4) - .25, 0, 1)
    return stack(picture(np.broadcast_to(np.array([143, 180, 216.]), ink.mask.shape + (3,)), np.clip(rim(3.2) - .5, 0, 1) * .5), flat(ink.mask * m, SILVER, .95))


def screen_blind():
    """The lids of a carved eye, sewn shut: nearly everything is dark, and five thin lines of music go through it."""
    w, h = SCREEN
    v, u = (np.mgrid[0:h, 0:w] + .5) / [[[h]], [[w]]] * 2 - 1
    n = soft_noise(w, h, 26, 8)
    seam = .1 - .16 * (1 - u * u)
    near = np.exp(-(np.abs(v + seam) / .035) ** 1.2)
    c = ramp(np.clip(.25 + n * .4 + near * .3 - np.abs(v) * .2, 0, 1), '020307', '0A0C14', '1B2030')
    alpha = np.clip(.985 - near * .3, 0, 1)
    ink = Ink(w, h, units=(64, 36), big=4)
    for i in range(11):                                                          # the stitches over the seam
        x = 5 + i * 5.4
        y = 18 + (-.1 + .16 * (1 - (x / 32 - 1) ** 2)) * 18
        ink.line([(x - .9, y - 1.7), (x + .9, y + 1.7)], .42).dot(x - .9, y - 1.8, .42).dot(x + .9, y + 1.8, .42)
    music = Ink(w, h, units=(64, 36), big=4)
    for i in range(5):
        music.curve([(x, 27.5 + i * 1.15 + 1.1 * sin(x * .13)) for x in range(-2, 68, 5)], .12)
    return stack(picture(c, alpha), flat(music.mask, RIVER, .3), flat(ink.mask, SILVER, .85))


def screen_backlash():
    """Threads snap back into the hand that wove them: red at their ends."""
    ink = edge_threads(Ink(*SCREEN, units=(64, 36), big=4), 9, 22, 9, .3)
    red = edge_threads(Ink(*SCREEN, units=(64, 36), big=4), 21, 13, 7, .4)
    dark = np.clip(rim(2.4) - .42, 0, 1)
    return stack(picture(np.broadcast_to(np.array([60, 14, 24.]), dark.shape + (3,)), dark * .75), flat(ink.mask * np.clip(rim(1.2), 0, 1), SILVER, .7), flat(red.mask, CUT, .95))


def screen_debt():
    """Fate comes to collect: the dark draws in, and cords with knots hang into the picture from above."""
    w, h = SCREEN
    dark = np.clip(rim(2.0) - .3, 0, 1)
    ink, knots, red = (Ink(w, h, units=(64, 36), big=4) for _ in range(3))
    rnd = np.random.RandomState(6)
    for i in range(12):
        x = (i + .5) * 64 / 12 + (rnd.rand() - .5) * 2
        out = abs(x / 32 - 1)
        long = 3 + 15 * out ** 2 + 3 * rnd.rand()
        ink.curve([(x, -1), (x + .3, long * .5), (x - .2, long)], .3)
        for k in range(1 + int(3 * out + rnd.rand())):
            y = long * (1 - .24 * k)
            knots.dot(x, y, .85 + .3 * out)
            red.dot(x, y, .34)
    return stack(picture(np.broadcast_to(np.array([8, 9, 16.]), dark.shape + (3,)), dark * 1.15), flat(ink.mask, '9DB0CC', .8), flat(knots.mask, '2C3246', 1), flat(red.mask, CUT, .95))


def screen_eyeless():
    """The Weaver leads: her cloth lies over the bearer's eyes, thin enough to see what is near."""
    w, h = SCREEN
    v, u = (np.mgrid[0:h, 0:w] + .5) / [[[h]], [[w]]]
    weave = .5 + .25 * ((np.arange(w)[None, :] + np.arange(h)[:, None]) % 2) + .25 * (np.arange(h)[:, None] % 3 == 0)
    fold = .5 + .5 * np.sin(u * 15 + soft_noise(w, h, 40, 2) * 6)
    c = ramp(np.clip(.3 + .4 * fold + .3 * weave, 0, 1), '8E97AC', 'CBD2DE', LINEN)
    a = np.clip(rim(1.7) - .28, 0, 1) * (.75 + .25 * weave)
    return picture(c, a * .9)


SCREENS = {'fx_shiver': screen_shiver, 'fx_blind': screen_blind, 'fx_backlash': screen_backlash, 'fx_debt': screen_debt, 'fx_eyeless': screen_eyeless}


# ------------------------------------------------------------------ all of it

def write():
    kit.FOLDER = FOLDER
    for sub, end in (('textures', ('.png', '.mcmeta')), ('models', ('.json',))):  # what is not made any more goes
        folder = os.path.join(ASSETS, sub, 'model_fx', FOLDER)
        os.makedirs(folder, exist_ok=True)
        for old in os.listdir(folder):
            if old.endswith(end):
                os.remove(os.path.join(folder, old))
    names, count = [], {}
    for path in kit.write(ASSETS, __name__):
        if not path.endswith('.json'):
            continue
        with open(path) as f:
            text = f.read()
        text = text.replace('Eternal Edict: ', 'The Fate Spindle: ', 1).replace('Generated by tools/model_gen/blade_of_fate.', 'Generated by tools/model_gen/fate_spindle/fx.py.', 1)
        with open(path, 'w') as f:
            f.write(text)
        name = os.path.basename(path)[:-5]
        names.append(FOLDER + '/' + name)
        count.setdefault(name.rstrip('0123456789').rstrip('_'), []).append(len(json.loads(text)['elements']))
    for name, boxes in count.items():
        print(f'{name:14} {len(boxes)} x {boxes[0]:3} boxes')
    gui = os.path.join(ASSETS, 'textures/gui/fate_spindle')
    os.makedirs(gui, exist_ok=True)
    for name, draw in SCREENS.items():
        draw().save(os.path.join(gui, name + '.png'), optimize=True)
    return names


if __name__ == '__main__':
    made = write()
    print(len(made), 'models')
    if '--sheet' in sys.argv:
        import scenes
        scenes.sheet(made).save(sys.argv[sys.argv.index('--sheet') + 1])
