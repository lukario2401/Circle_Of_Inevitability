"""The particles and lines of the Chaos Primogenitor pathway: textures/particle/fx/chaos_primogenitor (white where the effect tints them, else
in their own colours). They need no registering: ParticleFx.of("fx/chaos_primogenitor/leaf_0"), SlashFx.line("fx/chaos_primogenitor/line_thread").

    leaf_0 .. 3         leaves: young, of a rose, serrated, of ivy                  leaf_dead_0, 1    withered ones
    petal_0, 1          petals (white)                                              fluff             a seed that flies on its hairs (white)
    thorn, twig         a thorn; a bit of twig                                      stalk_0 .. 2      cut stalks of grass and grain
    soil_0, 1           crumbs of soil                                              puff_0 .. 2       a soft puff: dust, smoke, steam (white)
    mote                a soft round spark (white)                                  glint             a four-pointed flash (white)
    lick_0 .. 3         black flame with a green edge, burning down                 sun_0 .. 3        the same of the spring sun
    ink_0 .. 2          a wisp of ink                                               soul_0, 1         a wisp of soul (white)
    bead                a bead of red glass                                         shard_0, 1        splinters of red glass
    clear               a splinter of clear glass (white)                           thread_0, 1       a bit of thread, curled (white)
    chip_0, 1           chips of old stone                                          shell_0, 1        flakes of eggshell
    spore               a grain of mould with a rim (white)                         coin              a coin, seen aslant
    drop                a drop (white)                                              letter_0 .. 2     signs of a script nobody reads
    line_thread         three threads, twisted (white)                              line_light        a comet of light, its head at the right (white)
    line_mow            the sweep of a scythe: a bright edge outside (below)        line_blood        glass drawn long: a hard edge, splinters (own colour)
    line_roots          roots side by side, their tips at the right (own colour)    line_word         a line of script (white)
    line_smoke          a ragged band of dust or smoke (white)                      line_wind         thin long strokes (white)
    line_leaves         a garland (own colours)
"""
import math
import os

import numpy as np

import kit
import textures  # noqa: F401
from kit import art
from textures import Ink, blur, grid, mix, one, picture, ramp, smooth, soft_noise

FOLDER = 'textures/particle/fx/chaos_primogenitor'
theirs = kit.tail('particles', kit)
lit, white = theirs.lit, theirs.white
PICS = {}


def pic(fn):
    PICS[fn.__name__] = fn
    return fn


def several(n):
    """name_0 .. name_(n-1): fn(i)."""
    def deco(fn):
        for i in range(n):
            PICS[f'{fn.__name__}_{i}'] = lambda i=i: fn(i)
        return fn
    return deco


# ------------------------------------------------------------------ what grows

def _leaf(outline, rib, veins, colors, seed, line='E8F8A8', n=20):
    m = Ink(n, units=(16, 16)).blob(outline)
    v = Ink(n, units=(16, 16)).line(rib, .9)
    for a, b in veins:
        v.line([a, b], .5)
    im = np.asarray(lit(m.mask, *colors, seed=seed), float)
    im[..., :3] = mix(im[..., :3], np.broadcast_to(art.rgb(line), (n, n, 3)), np.clip(v.mask, 0, 1) * .6 * (m.mask > .2))
    im[..., 3] = np.maximum(im[..., 3], v.mask * 255 * (np.arange(n)[:, None] > n * .7))
    return art.Image.fromarray(im.clip(0, 255).astype(np.uint8), 'RGBA')


@several(4)
def leaf(i):
    if i == 0:
        return _leaf([(8, 1), (11.6, 4.6), (12, 9), (8, 13.6), (4, 9), (4.4, 4.6)], [(8, 15.4), (8, 3)], [((8, 10), (10.8, 6.8)), ((8, 10), (5.2, 6.8))], ('6E9A2C', 'A6CC44', 'D9EE7A', 'F8FFD0'), 401)
    if i == 1:
        return _leaf([(8, 1), (12.6, 5.6), (12.8, 10), (8, 13.4), (3.2, 10), (3.4, 5.6)], [(8, 15.4), (8, 3)], [((8, 11), (11.6, 7.4)), ((8, 11), (4.4, 7.4)), ((8, 7.6), (10.4, 5)), ((8, 7.6), (5.6, 5))], ('16361C', '2F6A2E', '5C9A40', 'A4D06A'), 402, 'A8D478')
    if i == 2:
        return _leaf([(3, 2.6), (8.4, 3), (13, 6.6), (13.8, 12.8), (8, 11.8), (4.4, 8)], [(14.6, 14), (4.6, 4)], [((10, 9.6), (10.6, 5.8)), ((10, 9.6), (6, 9))], ('2C5A24', '4F8A34', '8ABF52', 'D4EE96'), 403, 'D4EE96')
    return _leaf([(8, 1.4), (9.8, 5.6), (14.2, 6), (11.4, 9.6), (11, 13), (8, 12), (5, 13), (4.6, 9.6), (1.8, 6), (6.2, 5.6)], [(8, 15.4), (8, 4)], [((8, 11), (12, 7)), ((8, 11), (4, 7))], ('12301E', '27523A', '4A7E50', '9AC48A'), 404, 'BCD8A0')


@several(2)
def leaf_dead(i):
    return _leaf(([(8, 1.6), (11.4, 4), (10, 8), (12, 11), (8, 13.4), (5.4, 10), (6, 6.4), (4.4, 4.4)], [(3, 4), (8, 2.4), (12.6, 6), (12, 12), (8.6, 9.4), (5, 10.6)])[i], [(8, 15), (8, 3)] if i == 0 else [(13.6, 13.6), (5, 5)],
                 [], ('2E1A10', '5E3A20', '95683A', 'CFA468'), 406 + i, '3A2414')


@several(2)
def petal(i):
    n = 20
    u, v = grid(n)
    x, y = (u - .5) * 2 + .2 * np.cos(v * 4 + i), (v - .5) * 2
    wide = (.62, .44)[i] * np.clip(np.sin(np.clip((y + .9) / 1.76, 0, 1) ** (.62, .9)[i] * math.pi), 0, 1) ** .7
    a = np.clip((wide - np.abs(x)) * 9, 0, 1) * (1 - (np.hypot(x, y + .98) < .22) * (i == 0))
    t = .74 - .22 * smooth(-.4, .9, y) + .1 * np.sin(np.arctan2(x, y - 1.4) * 22) + .16 * (x < 0)
    return picture(ramp(t, 'B4B0B0', 'E8E6E4', 'FFFFFF'), a)


@pic
def fluff():
    ink = Ink(24, units=(24, 24), big=6)
    ink.line([(12, 21), (12.4, 11)], .8)
    ink.dot(12, 21, 1.5)
    for k in range(11):
        a = math.radians(-100 + 20 * k)
        ink.line([(12.4, 11), (12.4 + 9.5 * math.sin(a), 11.5 - 8.5 * math.cos(a))], .42)
    m = ink.mask
    return picture(ramp(m, 'E4DFD0', 'FFFFFF'), np.clip(m * 1.5 + blur(m, 1.6) * .25, 0, 1))


@pic
def thorn():
    return lit(Ink(16, units=(16, 16)).blob([(8, .8), (9.6, 6), (12.4, 14), (8, 15), (3.8, 13.6), (6.8, 6)]).mask, '3A1D10', '8A4A2A', 'C85A48', 'FFC8A8', seed=410)


@pic
def twig():
    ink = Ink(16, units=(16, 16)).line([(2, 13), (7, 9.4), (9, 6), (14, 2.6)], lambda t: 2.0 - .9 * t).line([(7.6, 8.8), (12, 10)], .9)
    return lit(ink.mask, '2E1A10', '6E4426', 'A5673F', 'DCAE7C', seed=411)


@several(3)
def stalk(i):
    ink = Ink(20, units=(20, 20), big=6)
    ink.line([(9, 19), (10, 11), (11.6, 2 + i)], lambda t: 1.3 - .7 * t)
    if i == 0:
        ink.line([(10, 12), (14.6, 6), (17, 6.4)], lambda t: 1.4 * (1 - t) + .3)
    elif i == 1:
        for k in range(4):
            for s in (-1, 1):
                ink.line([(11 + k * .2, 9 - 2 * k), (11 + s * 2.4, 6.6 - 2 * k)], 1.1)
    else:
        ink.line([(10, 13), (5.4, 8), (3, 9.4)], lambda t: 1.4 * (1 - t) + .3)
    return lit(ink.mask, *(('3E6A26', '78A83C', 'B8DC68', 'F0FFB0'), ('8A6A2A', 'C8A04A', 'EED488', 'FFFAD8'), ('4E7A2C', '94B848', 'D0E67C', 'F8FFC8'))[i], seed=412 + i)


@several(2)
def soil(i):
    rnd = np.random.RandomState(415 + i)
    pts = [(8 + (3 + rnd.rand() * 3.4) * math.cos(a), 8 + (2.8 + rnd.rand() * 3) * math.sin(a)) for a in np.linspace(0, math.tau, 8)[:-1]]
    return lit(Ink(16, units=(16, 16)).blob(pts).mask, '1C110B', '3E281A', '6A4A30', '9A7650', seed=417 + i, noise=.8)


@several(3)
def puff(i):
    return theirs.puff(i)


@pic
def mote():
    n = 16
    u, v = grid(n)
    r = np.hypot(u - .5, v - .5) * 2
    return picture(white(n, n), np.clip(np.exp(-(r / .26) ** 2) + np.exp(-(r / .56) ** 2) * .5, 0, 1) * smooth(1, .8, r))


@pic
def glint():
    return theirs.glint()


# ------------------------------------------------------------------ fire, ink, souls

def _burn(i, colors, seed):
    n = 32
    u, v = grid(n)
    x = (u - .5) * 2 + .3 * np.sin(v * 6 + i * 1.7) * (1 - v)
    y = 1 - (1 - v) / (1.0, .94, .8, .58)[i]
    half = np.where(y > 0, np.clip(np.sin(np.clip(y * .9 + .06, 0, 1) * math.pi) ** .9 * (.24 + .5 * y), .01, 1), .01)
    d = np.abs(x) / half + (soft_noise(n, n, 6, seed + i) - .5) * (.6 + .4 * i)
    if i == 3:                                                                                  # the last of it tears
        d += np.clip(soft_noise(n, n, 4, seed + 9) - .5, 0, 1) * 1.8
    return picture(ramp(np.clip(d * .95, 0, 1), *colors), np.clip((1 - d) * 5, 0, 1) * (y > 0))


@several(4)
def lick(i):
    return _burn(i, ('030503', '0A100A', '12180F', '1E3A18', '62A832', 'E2FF98'), 420)


@several(4)
def sun(i):
    return _burn(i, ('FFFFFF', 'FFFFE0', 'F2FFB0', 'D9EE7A', 'A4C83A', '6E9A24'), 430)


@several(3)
def ink(i):
    n = 32
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    k = soft_noise(n, n, 7, 440 + i)
    q = np.arctan2(y, x) + np.hypot(x, y) * (2.4 + i * .6)
    r = np.hypot(x, y)
    a = np.clip((.5 + .5 * np.cos(q * (2 + i % 2) + i)) * 1.5 - .35 + smooth(.45, .1, r), 0, 1) * smooth(.98, .45, r + (k - .5) * .5)
    return picture(ramp(np.clip(k * .6 + smooth(.5, 1, r) * .5, 0, 1), '040604', '12180F', '243A1C', '4C7A2C'), a * .95)


@several(2)
def soul(i):
    w, h = 24, 32
    u, v = grid(w, h)
    x = (u - .5) * 2 + .4 * np.sin(v * 6 + i * 2.2) * v
    half = .74 * np.sin(np.clip((1 - v) * .86 + .1, 0, 1) ** 1.7 * math.pi) ** .8
    a = np.clip((half - np.abs(x)) * 2.6, 0, 1) * (.55 + .45 * soft_noise(w, h, 5, 450 + i)) * smooth(1, .7, v)
    a = np.clip(a + np.exp(-((np.abs(x) - half * .8) / .1) ** 2) * .35 * (half > .1), 0, 1)
    return picture(ramp(.7 - v * .3 + a * .3, 'C4D2CC', 'F0F6F2', 'FFFFFF'), a * smooth(1, .85, v))


# ------------------------------------------------------------------ glass, thread, stone, shell

@pic
def bead():
    n = 16
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r = np.hypot(x, y)
    shine = np.exp(-(((x + .3) / .2) ** 2 + ((y + .34) / .16) ** 2))
    return picture(ramp(np.clip(.3 + shine * .8 + smooth(.5, .85, r) * (y > 0) * .35, 0, 1), '4A0814', '8E1B2B', 'D8485A', 'FFE0DA'), np.clip((.8 - r) * 9, 0, 1) * .96)


def _splinter(i, colors, seed):
    pts = ([(8, .6), (11.4, 6), (10, 15), (5.4, 10)], [(2, 4), (9, 1.4), (14.4, 8), (8, 14.4), (6.6, 8.6)])[i]
    m = Ink(16, units=(16, 16)).poly(pts).mask
    u, v = grid(16)
    e = np.clip(m - blur(m, 1.1), 0, 1) * 2.4
    facet = (u * (1.2 - i) + v * (.4 + i) > .72).astype(float)
    return picture(ramp(np.clip(.22 + facet * .28 + e * .7, 0, 1), *colors), m * np.clip(.7 + e, 0, 1))


@several(2)
def shard(i):
    return _splinter(i, ('4A0814', '8E1B2B', 'E05A68', 'FFE4DE'), 1)


@pic
def clear():
    return _splinter(0, ('A8BCAE', 'E2EDE2', 'FFFFFF'), 2)


@several(2)
def thread(i):
    line = ([(3, 14), (4, 8), (9, 8.6), (9.4, 4), (14, 2.6)], [(2.6, 8), (6, 3.4), (10, 5), (8.4, 9.6), (5.6, 7.6), (9, 13.6), (14, 12.4)])[i]
    k = Ink(20, units=(16, 16), big=6).curve(line, 1.25)
    u, v = grid(20)
    return picture(ramp(.55 + .45 * np.sin((u + v) * 34), 'A8A8AC', 'E8E8EA', 'FFFFFF'), np.clip(k.mask * 1.3, 0, 1))


@several(2)
def chip(i):
    pts = ([(7, 1), (12, 5), (13, 12), (8, 14.6), (3, 11), (4, 5)], [(2, 9), (6, 3), (13, 3), (14, 8), (9, 11), (6, 14)])[i]
    return lit(Ink(16, units=(16, 16)).poly(pts).mask, '3E3D38', '77756B', 'A9A698', 'DAD7C8', seed=460 + i, noise=.7)


@several(2)
def shell(i):
    pts = ([(3, 5), (8, 1.6), (13.4, 4.6), (12, 9), (13.6, 13), (7, 13.6), (5, 10.4)], [(2, 8), (7, 4), (12, 5.4), (14, 10), (9, 9.4), (6, 12.6)])[i]
    return lit(Ink(16, units=(16, 16)).poly(pts).mask, '9A7A52', 'DCC9A2', 'F6EDDA', 'FFFFFF', seed=464 + i, noise=.4, r=2.2)


@pic
def spore():
    n = 16
    u, v = grid(n)
    r = np.hypot(u - .5, v - .5) * 2
    rim = np.exp(-((r - .62) / .13) ** 2)
    return picture(ramp(.5 + rim * .5 - (r < .5) * .2, 'B8BEB4', 'E6EAE2', 'FFFFFF'), np.clip(rim + (r < .6) * .7, 0, 1))


@pic
def coin():
    n = 16
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2 / .72
    r = np.hypot(x, y)
    t = .5 - y * .25 - x * .2 + np.exp(-((r - .8) / .1) ** 2) * .4 + np.exp(-(np.hypot(x * 1.3, y) / .22) ** 2) * .4 - np.exp(-((r - .6) / .08) ** 2) * .4
    return picture(ramp(t, '5E3E12', 'A87A28', 'E6C050', 'FFF4B0'), np.clip((.96 - r) * 8, 0, 1))


@pic
def drop():
    return theirs.drop()


SCRIPT = ([[(3, 3), (3.6, 13)], [(3, 7), (8, 4), (12, 8), (8, 12), (5, 9)], [(12, 8), (13.4, 14)]],
          [[(2.6, 5), (8, 3), (13, 5)], [(8, 3), (7.4, 14)], [(4, 9), (7.6, 11), (12.4, 8.6), (13, 13)], [(3.4, 14), (5, 12)]],
          [[(4, 2.6), (4.6, 8), (3.6, 13.4)], [(4.6, 8), (9, 5), (12.6, 8.6), (9.6, 12.4)], [(9.4, 8.4), (9.8, 9)], [(12, 2.6), (13.4, 4)]])


@several(3)
def letter(i):
    k = Ink(20, units=(16, 16), big=6)
    for s in SCRIPT[i]:
        k.curve(s, 1.5) if len(s) > 2 else k.line(s, 1.6)
    m = k.mask
    glow = blur(m, 1.5)
    return picture(ramp(np.clip(m, 0, 1), '86C23C', '1A2C12', '070C07'), np.clip(m * 1.3 + glow * .9, 0, 1))


# ------------------------------------------------------------------ lines: x runs along them, below is outside on an arc

@pic
def line_thread():
    w, h = 128, 20
    u, v = grid(w, h)
    a, t = np.zeros((h, w)), np.zeros((h, w))
    for k in range(3):
        q = u * math.tau * 5 + k * math.tau / 3
        y = .5 + .24 * np.sin(q)
        d = np.exp(-((v - y) / .085) ** 2)
        front = .5 + .5 * np.cos(q)
        t = np.where(d * (.4 + front) > a, .3 + front * .6, t)
        a = np.maximum(a, d * (.4 + front))
    return picture(ramp(t, '8E8E94', 'E0E0E4', 'FFFFFF'), np.clip(a * 1.2, 0, 1) * smooth(0, .03, u) * smooth(1, .97, u))


@pic
def line_light():
    return theirs.line_streak()


@pic
def line_mow():
    """A scythe through grass: a bright edge outside, behind it strokes like bent blades of grass."""
    w, h = 160, 40
    u, v = grid(w, h)
    lean = soft_noise(w * 1, h, 3.2, 470) * .6 + soft_noise(w, h, 9, 471) * .4
    blades = .5 + .5 * np.sin((u * 46 + (1 - v) ** 1.6 * 9 + (soft_noise(w, h, 12, 472) - .5) * 5) * math.tau * .5)
    body = smooth(.05, .95, v) ** 1.5 * (.25 + .75 * blades) * (.5 + .7 * lean) * (v < .9)
    edge = np.exp(-((v - .9) / .045) ** 2) + np.exp(-((v - .74) / .02) ** 2) * .3
    c = ramp(np.clip(.2 + v * .55 + edge * .6, 0, 1), '5E8A2C', 'A8CC4C', 'E6F2B0', 'FFFFFF')
    return picture(c, np.clip(body * .85 + edge, 0, 1) * smooth(0, .06, u) * smooth(1, .92, u))


@pic
def line_blood():
    w, h = 128, 32
    u, v = grid(w, h)
    ink, rnd = Ink(w, h, units=(64, 16), big=4), np.random.RandomState(474)
    for i in range(22):                                                                         # splinters that lie along it
        x, y, l = rnd.rand() * 58, 5 + 9 * rnd.rand() ** .6, 5 + rnd.rand() * 10
        ink.poly([(x, y), (x + l * .55, y - 1.4 - rnd.rand()), (x + l, y - .3), (x + l * .4, y + 1.0)])
    m = ink.mask
    e = np.clip(m - blur(m, 1.6), 0, 1) * 2.2
    edge = np.exp(-((v - .88) / .05) ** 2)
    a = np.clip(m * (.5 + .5 * v) + e * .4 + edge + smooth(.2, .9, v) * (v < .88) * .28, 0, 1)
    return picture(ramp(np.clip(.25 + e * .6 + edge * .75 + v * .1, 0, 1), '3C0610', '8E1B2B', 'E05A68', 'FFE8E2'), a * smooth(0, .05, u) * smooth(1, .92, u))


@pic
def line_roots():
    w, h = 128, 32
    ink, rnd = Ink(w, h, units=(64, 16), big=4), np.random.RandomState(475)
    for i in range(6):
        y = 2.6 + i * 2.2
        end = 63 - rnd.rand() * 16
        pts = [(x, y + 1.3 * math.sin(x * .16 + i * 1.7) + (rnd.rand() - .5) * 1.0) for x in np.linspace(0, end, 9)]
        ink.curve(pts, lambda t: 2.2 - 1.7 * t)
        for k in (3, 5, 6):
            x, q = pts[k]
            ink.line([(x, q), (x + 5, q + (2.4 if (i + k) % 2 else -2.4))], lambda t: .8 - .5 * t)
    m = ink.mask
    gy, gx = np.gradient(blur(m, 1.4))
    return picture(ramp(.5 + gy * 2.2 + (soft_noise(w, h, 3, 476) - .5) * .4, '2A170D', '6E3E22', 'A5673F', 'E2B888'), np.clip(m * 1.2, 0, 1))


@pic
def line_word():
    w, h = 192, 24
    ink = Ink(w, h, units=(128, 16), big=5)
    for i in range(9):
        for s in SCRIPT[(i * 2) % 3]:
            pts = [(x * .82 + 1.5 + i * 14, y * .82 + 1.4 + .8 * math.sin(i * 2)) for x, y in s]
            ink.curve(pts, 1.25) if len(pts) > 2 else ink.line(pts, 1.4)
    m = ink.mask
    return picture(ramp(m, 'B8B8BC', 'FFFFFF'), np.clip(m * 1.25 + blur(m, 2) * .5, 0, 1))


@pic
def line_smoke():
    return theirs.line_steam()


@pic
def line_wind():
    w, h = 128, 32
    u, v = grid(w, h)
    a, rnd = np.zeros((h, w)), np.random.RandomState(478)
    for i in range(9):
        y, x, l = .1 + .8 * (i + rnd.rand() * .5) / 9, rnd.rand() * .5, .3 + rnd.rand() * .4
        a = np.maximum(a, np.exp(-((v - y - .02 * np.sin(u * 7 + i)) / .022) ** 2) * smooth(x, x + l * .7, u) * smooth(x + l + .02, x + l - .05, u) * (.5 + .5 * rnd.rand()))
    return picture(white(h, w), a)


@pic
def line_leaves():
    """A garland: a stem with leaves of the rose on both sides."""
    w, h = 160, 32
    im = art.Image.new('RGBA', (w, h))
    ink = Ink(w, h, units=(80, 16), big=4).curve([(x, 8 + 1.6 * math.sin(x * .17)) for x in np.linspace(0, 80, 15)], 1.1)
    im.alpha_composite(lit(ink.mask, '2A3E18', '4E7A2C', '8AB84C', 'D0E88A', seed=480))
    for i in range(13):
        x = 4 + i * 11.6
        p = PICS[('leaf_1', 'leaf_0', 'leaf_1')[i % 3]]().resize((16, 16), art.Image.BICUBIC).rotate((-62 if i % 2 else -118) + (i * 37) % 24 - 12, resample=art.Image.BICUBIC)
        y = 16 + 3.2 * math.sin(x / 2 * .17)
        im.alpha_composite(p, (int(max(0, min(w - 16, x - 3))), int(max(0, min(h - 16, y - (15 if i % 2 else 1))))))
    return im


def main(assets):
    import higher_particles  # noqa: F401  those of keys 5 and 6
    folder, out = os.path.join(assets, FOLDER), []
    os.makedirs(folder, exist_ok=True)
    for old in os.listdir(folder):
        if old.endswith('.png'):
            os.remove(os.path.join(folder, old))
    for name, fn in PICS.items():
        out.append(os.path.join(folder, name + '.png'))
        fn().save(out[-1])
    return out


def sheet(assets, path):
    """Every picture on dark, 4 times as large."""
    theirs.PICS, theirs.FOLDER = PICS, FOLDER
    theirs.sheet(assets, path)


if __name__ == '__main__':
    import sys
    print(len(main(sys.argv[1])), 'files')
    if len(sys.argv) > 2:
        sheet(sys.argv[1], sys.argv[2])
