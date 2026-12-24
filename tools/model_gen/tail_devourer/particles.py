"""The particles and lines of the Tail Devourer pathway: textures/particle/fx/tail_devourer (white where the effect tints them, else in their
own colours). They need no registering: ParticleFx.of("fx/tail_devourer/crumb_0"), SlashFx.line("fx/tail_devourer/line_streak").

    wisp_0 .. 2         the dark that leaks from behind the teeth (own colour)      puff_0 .. 2       a soft puff: steam, dust, stink (white)
    chip_0, 1           splinters of teeth and bone                                 crumb_0 .. 2      crumbs of bread and roast
    grain_0, 1          salt, pepper, sand (white, small and hard)                  drop              a drop (white)
    rag_0, 1            scraps of cloth                                             herb_0, 1         leaves of herbs
    bubble              a foul bubble, with a shine (white)                         ember             a spark of the stove
    glint               a four-pointed flash (white)                                flame_0 .. 3      a tongue of fire, standing, burning down
    zzz, note           sleep; a merry note (white)                                 feather_0, 1      a feather, a petal (white)
    line_streak         what is swallowed: a comet, its head at the right (white)   line_cut          a cut of the cleaver (white, hard edge)
    line_steam          a ragged band of steam (white)                              line_oil          a film of oil on water (own colours)
    line_teeth          a row of teeth, their roots outside (below), 8 to a length  line_belch        a front of wind and stink (white)
    line_drip           sauce or saliva: thick, with drops under it (white)
"""
import math
import os

import numpy as np

import textures  # noqa: F401
from kit import art
from textures import Ink, blur, grid, mix, oil, picture, ramp, smooth, soft_noise

FOLDER = 'textures/particle/fx/tail_devourer'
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


def white(h, w):
    return np.full((h, w, 3), 255.)


def lit(mask, *colors, r=1.3, seed=1, noise=.35):
    """A small solid thing: lit from above and the left, its colours from dark to light."""
    h, w = mask.shape
    gy, gx = np.gradient(blur(mask, r))
    t = .5 + (gx + gy * 1.2) * 1.5 + (soft_noise(w, h, 3, seed) - .5) * noise
    return picture(ramp(t, *colors), np.clip(mask * 1.2, 0, 1))


@several(3)
def wisp(i):
    n = 32
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    k = soft_noise(n, n, 8, 300 + i)
    a = np.clip(1.15 - np.hypot(x + .2 * np.sin(y * 3 + i * 2), y) - (k - .4) * .9, 0, 1)
    c = ramp(k * .8 + .1, '0A0509', '1C101A', '3A2130', '6A2C3E')
    return picture(c, np.clip(a * 1.9, 0, 1) * smooth(1.0, .62, np.hypot(x, y)) * .95)


@several(3)
def puff(i):
    n = 32
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    a = np.zeros((n, n))
    rnd = np.random.RandomState(310 + i)
    for _ in range(7):
        q, r, s = rnd.rand() * math.tau, rnd.rand() * .42, .34 + rnd.rand() * .24
        a = np.maximum(a, np.clip(1 - (np.hypot(x - r * math.cos(q), y - r * math.sin(q)) / s) ** 2, 0, 1))
    a = blur(a, 1.2) * (.7 + .5 * soft_noise(n, n, 6, 320 + i))
    t = np.clip(.62 - y * .3 - x * .1 + (soft_noise(n, n, 5, 330 + i) - .5) * .5, 0, 1)
    return picture(ramp(t, 'A8A8AC', 'E2E2E4', 'FFFFFF'), np.clip(a * 1.15, 0, 1) * smooth(1.0, .7, np.hypot(x, y)) * .9)


@several(2)
def chip(i):
    pts = ([(7, 1), (11, 5), (12.6, 13), (9, 15), (4.4, 11), (4, 5)], [(2, 10), (6, 3), (13, 2), (14, 6), (9, 10), (6, 14)])[i]
    return lit(Ink(16, units=(16, 16)).poly(pts).mask, '7A5E44', 'C9B28C', 'F2EAD8', 'FFFFFF', seed=340 + i)


@several(3)
def crumb(i):
    rnd = np.random.RandomState(350 + i)
    pts = [(8 + (3.4 + rnd.rand() * 3.2) * math.cos(a), 8 + (3.0 + rnd.rand() * 3.0) * math.sin(a)) for a in np.linspace(0, math.tau, 8)[:-1]]
    look = (('6E3C14', 'B8742C', 'E8B464', 'FFE2A4'), ('3A1A10', '7A4024', 'B06A3C', 'DCA06A'), ('9A7A40', 'DCC084', 'F6E8BE', 'FFFFFF'))[i]
    return lit(Ink(16, units=(16, 16)).blob(pts).mask, *look, seed=355 + i, noise=.7)


@several(2)
def grain(i):
    pts = ([(5, 4), (10, 3), (13, 7), (11, 12), (6, 13), (3, 9)], [(6, 5), (11, 5), (11, 10), (6, 11)])[i]
    m = Ink(16, units=(16, 16)).poly(pts).mask
    gy, gx = np.gradient(blur(m, 1.4))
    return picture(ramp(.62 + (gx + gy) * 1.4, '8C8C94', 'D6D6DA', 'FFFFFF'), m)


@pic
def drop():
    i = Ink(16, units=(16, 16)).blob([(8, 1.4), (10, 6), (12, 10), (10.4, 13.6), (8, 14.6), (5.6, 13.6), (4, 10), (6, 6)])
    u, v = grid(16)
    shine = np.exp(-(((u * 16 - 6.4) / 1.1) ** 2 + ((v * 16 - 10) / 1.8) ** 2))
    return picture(ramp(.55 + shine * .6 + v * .1, 'A8A8B0', 'DCDCE0', 'FFFFFF'), i.mask)


@several(2)
def rag(i):
    pts = ([(2, 4), (7, 2.4), (13.6, 4.4), (12.6, 8), (14, 12), (9, 11), (6, 14), (3.4, 11), (4.4, 8)], [(3, 2), (9, 4), (12, 3), (13, 9), (10, 14), (8, 10), (5, 13), (4, 8)])[i]
    w = Ink(16, units=(16, 16)).poly(pts)
    u, v = grid(16)
    weave = (.5 + .5 * np.sin(u * 16 * math.pi)) * .2 + (.5 + .5 * np.sin(v * 16 * math.pi)) * .2
    return picture(ramp(.3 + weave + (soft_noise(16, 16, 4, 360 + i) - .5) * .5, *(('4A3A2C', '7E6848', 'B49C74'), ('4E1C26', '8A3444', 'B86470'))[i]), w.mask)


@several(2)
def herb(i):
    pts = ([(2, 13.4), (4, 7), (9, 3), (14, 2), (12.4, 8), (8, 12.4)], [(8, 1.6), (11.4, 6), (10.4, 11), (8, 14.4), (5.4, 11), (4.6, 6)])[i]
    m = Ink(16, units=(16, 16)).blob(pts)
    vein = Ink(16, units=(16, 16)).line([(2.6, 13), (13, 3)] if i == 0 else [(8, 14), (8, 3)], .8)
    im = np.asarray(lit(m.mask, '1E4A22', '3E8A3A', '8ACB60', 'D8F2A0', seed=370 + i), float)
    im[..., :3] = mix(im[..., :3], np.broadcast_to(art.rgb('C8EC9A'), (16, 16, 3)), vein.mask * .7)
    return art.Image.fromarray(im.astype(np.uint8), 'RGBA')


@pic
def bubble():
    n = 24
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r = np.hypot(x, y)
    rim = np.exp(-((r - .8) / .1) ** 2)
    shine = np.exp(-(((x + .34) / .18) ** 2 + ((y + .36) / .13) ** 2)) + .4 * np.exp(-(((x - .4) / .1) ** 2 + ((y - .42) / .1) ** 2))
    return picture(ramp(.45 + rim * .3 + shine * .7, '8E8E96', 'D2D2D8', 'FFFFFF'), np.clip(rim + shine + (r < .82) * .26, 0, 1) * (r < .98))


@pic
def ember():
    n = 16
    u, v = grid(n)
    r = np.hypot(u - .5, v - .5) * 2
    return picture(ramp(1.1 - r * 1.1, 'B83A10', 'FF8A26', 'FFE08A', 'FFFFFF'), np.clip(np.exp(-(r / .3) ** 2) + np.exp(-(r / .6) ** 2) * .55, 0, 1))


@pic
def glint():
    n = 32
    u, v = grid(n)
    x, y = np.abs(u - .5) * 2, np.abs(v - .5) * 2
    a = np.exp(-(x / .05) ** 1.2) * np.clip(1 - y, 0, 1) ** 1.4 + np.exp(-(y / .05) ** 1.2) * np.clip(1 - x, 0, 1) ** 1.4 + np.exp(-(np.hypot(x, y) / .16) ** 2)
    return picture(white(n, n), np.clip(a, 0, 1))


@several(4)
def flame(i):
    n = 32
    u, v = grid(n)
    x = (u - .5) * 2 + .22 * np.sin(v * 7 + i * 1.6) * (1 - v)
    high = (1.0, .92, .74, .5)[i]
    y = 1 - (1 - v) / high
    half = np.where(y > 0, np.clip(np.sin(np.clip(y * .9 + .06, 0, 1) * math.pi) ** .8 * (.3 + .55 * y), .01, 1), .01)
    d = np.abs(x) / half + (soft_noise(n, n, 6, 380 + i) - .5) * (.7 + .25 * i)
    a = np.clip((1 - d) * 4, 0, 1) * (y > 0)
    t = np.clip(1.15 - d * .8, 0, 1) * (.45 + .7 * np.clip(y, 0, 1)) - .06 * i
    return picture(ramp(np.clip(t, 0, 1), '5E0F18', 'C23A18', 'FF8A26', 'FFD55E', 'FFFBE0'), a)


@pic
def zzz():
    i = Ink(24, units=(24, 24))
    for x, y, s in ((3, 13, 8), (11, 7, 6), (17, 2.4, 4.6)):
        i.line([(x, y), (x + s, y), (x, y + s), (x + s, y + s)], .9 + s * .12)
    return picture(ramp(i.mask, 'C8C8D8', 'FFFFFF'), np.clip(i.mask * 1.1 + blur(i.mask, 1.4) * .3, 0, 1))


@pic
def note():
    i = Ink(16, units=(16, 16)).note(5.4, 12.4, 1.7, True, 6.2)
    return picture(white(16, 16), np.clip(i.mask * 1.1 + blur(i.mask, 1.2) * .3, 0, 1))


# ------------------------------------------------------------------ lines: x runs along them, below is outside on an arc

@pic
def line_streak():
    w, h = 128, 24
    u, v = grid(w, h)
    y = (v - .5) * 2
    half = np.where(u < .93, .04 + .75 * u ** 1.9, .7 * np.sqrt(np.clip(1 - ((u - .93) / .07) ** 2, 0, 1)))
    torn = soft_noise(w * 3, h, 6, 390)[:, ::3]
    core = np.exp(-(y / np.maximum(half * .45, .02)) ** 2)
    a = np.clip((half - np.abs(y)) / .2, 0, 1) * (.35 + .4 * torn) + core * smooth(0, .4, u) * .8
    return picture(white(h, w), np.clip(a * smooth(0, .2, u), 0, 1))


@pic
def line_cut():
    """Steel: one hard bright edge outside, a pale body torn into strokes behind it."""
    w, h = 128, 32
    u, v = grid(w, h)
    strokes = soft_noise(w * 1, h * 6, 7, 391)[::6]
    body = smooth(.0, .92, v) ** 1.7 * (.35 + .9 * strokes) * (v < .93)
    edge = np.exp(-((v - .9) / .05) ** 2) + np.exp(-((v - .7) / .025) ** 2) * .35
    return picture(ramp(.55 + edge * .5 + (strokes - .5) * .4, 'B8BEC8', 'F0F3F6', 'FFFFFF'), np.clip(body * .75 + edge, 0, 1) * smooth(0, .06, u) * smooth(1, .94, u))


@pic
def line_steam():
    w, h = 128, 32
    u, v = grid(w, h)
    k = soft_noise(w, h, 14, 392, True) * .6 + soft_noise(w, h, 6, 393, True) * .4
    a = np.exp(-(((v - .5 - .2 * (soft_noise(w, h, 24, 394, True) - .5)) / .3) ** 2)) * np.clip((k - .22) * 2.2, 0, 1)
    return picture(ramp(k, 'C8C8CC', 'F2F2F4', 'FFFFFF'), a * .9)


@pic
def line_oil():
    w, h = 128, 24
    u, v = grid(w, h)
    k = soft_noise(w, h, 16, 395, True)
    c = oil(np.mod(u * 2 + (k - .5) * 1.2 + v * .9, 1))
    c = c[..., :3] if c.shape[-1] == 4 else c
    c = c * 1.15 + np.exp(-((v - .82) / .06) ** 2)[..., None] * 90
    return picture(np.clip(c, 0, 255), np.clip(np.sin(np.clip(v, 0, 1) * math.pi) ** .7 * (.6 + .5 * k), 0, 1))


@pic
def line_teeth():
    """Teeth from the gum outside (below) to the middle, 8 of them, none like the next."""
    w, h = 192, 48
    u, v = grid(w, h)
    ink, rnd = Ink(w, h, units=(48, 12), big=4), np.random.RandomState(396)
    for i in range(8):
        x, l, lean, half = 3 + i * 6, 7.2 + rnd.rand() * 3.4, (rnd.rand() - .5) * 3, 2.3 + rnd.rand() * .8
        ink.blob([(x - half, 11.6), (x - half * .8, 11.2 - l * .4), (x + lean * .5 - half * .34, 11.2 - l * .78), (x + lean, 11.2 - l), (x + lean * .5 + half * .3, 11.2 - l * .75),
                  (x + half * .85, 11.2 - l * .4), (x + half, 11.6)])
    m = ink.mask
    gy, gx = np.gradient(blur(m, 2))
    t = .62 + gx * 3.2 + (soft_noise(w, h, 5, 397) - .5) * .3 - smooth(.6, 1, v) * .42
    c = ramp(t, '6A4632', 'B89A72', 'F2EAD8', 'FFFFFF')
    gum = smooth(.86, .93, v)
    c = mix(c, ramp(soft_noise(w, h, 6, 398, True), '2A0C16', '6A2234'), gum)
    return picture(c, np.maximum(m, gum))


@pic
def line_belch():
    w, h = 128, 32
    u, v = grid(w, h)
    k = soft_noise(w, h, 12, 399, True)
    wave = .07 * np.sin(u * math.tau * 4) + (k - .5) * .28
    a = np.exp(-((v + wave - .78) / .1) ** 2) + np.exp(-((v + wave * 1.4 - .48) / .08) ** 2) * .6 + np.exp(-((v + wave - .22) / .06) ** 2) * .35 + np.clip(v, 0, 1) ** 2 * (v + wave < .8) * .35 * k
    return picture(ramp(k + .2, 'C4C4C4', 'FFFFFF'), np.clip(a, 0, 1))


@pic
def line_drip():
    w, h = 128, 32
    u, v = grid(w, h)
    ink, rnd = Ink(w, h, units=(w, h)), np.random.RandomState(400)
    ink.line([(x, 9 + 2.4 * math.sin(x * .11) + 1.2 * math.sin(x * .31)) for x in range(3, 126, 4)], lambda t: 4.2 + 2.2 * math.sin(t * 17) * math.sin(math.pi * t))
    for _ in range(8):
        x, l = 8 + rnd.rand() * 110, 5 + rnd.rand() * 11
        ink.line([(x, 9), (x + .4, 11 + l)], lambda t: 1.7 - .9 * t)
        ink.dot(x + .4, 12 + l, 2.0)
    m = ink.mask
    gy, gx = np.gradient(blur(m, 1.6))
    return picture(ramp(.6 + (gx + gy) * 1.6, '9A9AA2', 'DEDEE2', 'FFFFFF'), m)


@several(2)
def feather(i):
    n = 32
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    q = x + .16 * np.cos(y * 2.2)                                      # it is bent a little
    if i:                                                              # a petal: a drop with a notch at its broad end
        wide = .52 * np.clip(np.sin(np.clip((y + .86) / 1.72, 0, 1) ** .7 * math.pi), 0, 1) ** .8
        mask = np.clip((wide - np.abs(q)) * 9, 0, 1) * (1 - smooth(.3, 0, np.hypot(q, y - .84)))
        t = .72 + .28 * smooth(.5, 0, np.abs(q)) - .2 * smooth(0, 1, y)
    else:                                                              # a feather: a quill, barbs, two gaps in its vane
        wide = .4 * np.clip(np.sin(np.clip((.95 - y) / 1.55, 0, 1) * math.pi), 0, 1) ** .6
        barbs = np.sin((y + np.abs(q) * 1.3) * 26)
        mask = np.clip((wide - np.abs(q) + barbs * .03) * 10, 0, 1) * (1 - ((np.abs(y + .1 + np.abs(q)) < .06) & (q > .1)) - ((np.abs(y - .3 + np.abs(q)) < .05) & (q < -.08)))
        mask = np.maximum(mask, np.clip((.055 - np.abs(q)) * 20, 0, 1) * (np.abs(y) < .92))
        t = .78 + barbs * .1 + .3 * smooth(.09, 0, np.abs(q))
    return picture(white(n, n) * np.clip(t, 0, 1)[..., None], np.clip(mask, 0, 1))


def main(assets):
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
    """Every picture on dark and on light, 4 times as large."""
    from PIL import Image, ImageDraw
    folder = os.path.join(assets, FOLDER)
    im = Image.new('RGBA', (1240, 1400), (44, 48, 56, 255))
    d, x, y, tall = ImageDraw.Draw(im), 6, 16, 0
    for name in PICS:
        p = Image.open(os.path.join(folder, name + '.png')).convert('RGBA')
        p = p.resize((p.width * 4, p.height * 4), 0)
        if x + p.width > 1234:
            x, y, tall = 6, y + tall + 20, 0
        im.alpha_composite(p, (x, y))
        d.text((x, y - 11), name, fill=(210, 210, 210))
        x, tall = x + p.width + 14, max(tall, p.height)
    im.crop((0, 0, 1240, y + tall + 8)).save(path)


if __name__ == '__main__':
    import sys
    print(len(main(sys.argv[1])), 'files')
    if len(sys.argv) > 2:
        sheet(sys.argv[1], sys.argv[2])
