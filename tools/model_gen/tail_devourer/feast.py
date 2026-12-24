"""The great things of key 7 and Sequence 0 (shelf 'highest'; what is eaten itself: things.py).

    sky_mouth 0 shut .. 3 wide     the sky that is a mouth, seen from below: lips, three rings of teeth, a throat. 3 blocks wide at size 1 (24 px from
                                   its middle to its lips), so .scale(radius / 1.5). Its teeth point down
    sky_skin                       the sky round it, drawn together into lips
    sky_eyes 0 .. 2                two eyes far beyond it, low over the horizon
    box_lid, box_tier, box_low     the Box of the Great Old Ones: a food box of black lacquer and old bronze in three layers; the lowest has teeth in it
    courses 0 .. 5                 six covered plates in a row: which course is served now, which are empty
    teeth_dome 0 open .. 4 shut    fourteen great teeth round a place that bend until they are a ball: .scale(radius / 1.5)
    wind_cone                      the air that runs into the vortex, 4 blocks long, its tip at the pivot. White
    ball_of_all                    Convergence: everyone wound up into one ball of thread
    rays                           light that stands behind a thing. White
    front, front_teeth             a wave that runs over the ground, a ring of teeth that closes: 1 block of radius, .scale(radius, high, radius)
    shed_left, shed_right          the old skin, whole round whoever is born in it; it falls open
"""
import math

import numpy as np

import skins  # noqa: F401
from carve import Carving, highest, solid
from kit import Thing, art, ball, frames, moving, plate, rib, unit
from textures import BONE, Ink, _tooth, blur, cloud, grid, mix, patina, picture, ramp, smooth, soft_noise, taper, thunder  # noqa: F401

V = np.array
TAU = math.tau


SKIN, SKIN_HOLE = 60.0, 24.6 / 60                                       # half the width of the sky's skin; where its hole ends


def at(turn, r, y):
    """turn 0..1 round the middle, 0 in front."""
    return V((-math.sin(TAU * turn) * r, y, -math.cos(TAU * turn) * r))


# ------------------------------------------------------------------ plates

@plate
def fang_vast():
    """A tooth as tall as a house: cracks, a stain at its root, and somebody has cut thunder lines into it. Its outline closes a ball: see teeth_dome."""
    w, h = 40, 112
    u, v = grid(w, h)
    half = .5 * np.cos((1 - v) * math.pi / 2) ** .92
    x = (u - .5) / np.maximum(half, 1e-3)
    grain = soft_noise(w, h * 5, 5, 801)[::5]
    t = .60 - x * .20 + np.exp(-((x + .5) / .2) ** 2) * .22 + (grain - .5) * .34 + (soft_noise(w, h, 9, 802) - .5) * .22 - smooth(.6, 1, v) * .24
    c = ramp(t, '6E5C44', 'A8946E', 'D8C8A4', BONE, 'FFFDF4')
    c = mix(c, ramp(soft_noise(w, h, 5, 803), '2A1018', '5A2A32'), smooth(.80, 1.02, v + (soft_noise(w, h, 6, 804) - .5) * .12) * .9)
    ink = Ink(w, h, units=(20, 56), big=4)
    for k in range(3):
        thunder(ink, 10, 47 - k * 8.4, 1.5 - k * .22, 2, left=bool(k % 2), width=.62)
    for a, b in (((4, 38), (7, 33)), ((14, 30), (12, 24)), ((9, 18), (10.4, 12)), ((6, 26), (8, 21))):
        ink.curve([a, ((a[0] + b[0]) / 2 + .8, (a[1] + b[1]) / 2), b], .4)
    c = mix(c, np.broadcast_to(art.rgb('5A3E28'), c.shape), ink.mask * .62)
    return picture(c, (np.abs(u - .5) <= half + .4 / w).astype(float))


@plate
def fang_sky():
    """The same for the mouth in the sky: straight, pointed, no carvings."""
    return _tooth(24, 72, 811, '7E6A50', 'BEAA86', 'E6DAC0', 'FBF6EA', 'FFFFFF', cracks=5, stain=.8, root='3A1420')


@moving(4, 8)
def throat():
    """The way up into it: u once round, v from the lips in. Folds of dark flesh that swallow, veins of wine light in them."""
    w, h, out = 160, 96, []
    u, v = grid(w, h)
    n = soft_noise(w, h, 9, 821, True)
    for p in range(8):
        q = p / 8
        ridge = .5 + .5 * np.sin((v * 5.5 + (n - .5) * .7 - q) * math.tau)
        vein = np.exp(-((soft_noise(w, h, 13, 823, True) - .5 + .05 * np.sin(v * 12 + q * math.tau)) / .035) ** 2)
        c = ramp(ridge * .62 * (1 - v * .75) + (n - .5) * .3 + .10 - v * .06, '040103', '1A0810', '4E1828', '92384A', 'E08078')
        c = mix(c, ramp(.4 + .6 * ridge, '5A1424', 'E05A5A', 'FFC49A'), vein * .55 * (1 - v * .5))
        out.append(np.asarray(picture(c, np.ones((h, w)))))
    return art.Image.fromarray(np.concatenate(out), 'RGBA')


@plate
def lip_sky():
    """The lips of the sky: one sees them from below, where nothing is lit, so they are painted lighter than those of the jaws. Wet, swollen, cracked."""
    w, h = 48, 128
    u, v = grid(w, h)
    folds, crack = soft_noise(w, h, 5, 825), soft_noise(w, h, 11, 826)
    lines = .5 + .5 * np.sin((v * 16 + (crack - .5) * 2.2) * math.tau)
    t = .42 + (folds - .5) * .3 - lines ** 5 * .34 + np.exp(-((u - .62) / .06) ** 2) * .5 + np.exp(-((u - .84) / .08) ** 2) * .34 + np.exp(-((u - .3) / .1) ** 2) * .16
    return picture(ramp(t, '14060C', '3E1220', '7E2C40', 'B85A66', 'FFD0C4'), np.ones((h, w)))


@plate
def sky_skin():
    """The sky, gathered into lips, seen from below: a round sheet with a hole in it. Folds run into the hole, bronze lines lie round it, and far out it is torn."""
    n = 448
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r, a = np.hypot(x, y), np.arctan2(y, x)
    t = (r - SKIN_HOLE) / (1 - SKIN_HOLE)                              # 0 at the lips, 1 where it is still sky
    au, big, small = a / math.tau + .5, soft_noise(n, n, 60, 831), soft_noise(n, n, 14, 832)
    fold = .5 + .5 * np.sin((au * 34 + (big - .5) * 3.0 * np.clip(t, 0, 1) + .35 * np.sin(t * 9 + a * 3)) * math.tau)
    lit = fold * .46 * (1 - t * .8) + (small - .5) * .36 + .16 + np.exp(-(t / .06) ** 2) * .3 + (big - .5) * .4 * t
    c = ramp(lit, '06030B', '170C20', '3A1832', '6E2A44', 'B45868')
    # thunder lines, bent round the hole
    ink = Ink(320, 40, units=(160, 20), big=3)
    for k in range(20):
        thunder(ink, 4 + k * 8, 9, 2.1, 2, left=bool(k % 2), width=.95)
        ink.line([(k * 8, 17.6), (k * 8 + 4, 16.2), (k * 8 + 8, 17.6)], .8)
        ink.line([(k * 8, 1.0), (k * 8 + 4, 2.0), (k * 8 + 8, 1.0)], .8)
    band, i, j = ink.mask, np.mod(au * 320, 320).astype(int), ((t - .02) / .30 * 40)
    m = np.where((j >= 0) & (j < 40), band[np.clip(j.astype(int), 0, 39), i], 0)
    c = mix(c, ramp(small, '6E3A20', 'D08A48', 'FFD090'), m * np.clip(big * 1.6 - .15, .2, 1) * .85)
    torn = smooth(1.0, .40, t + (big - .5) * .55 + (small - .5) * .3)
    return picture(c, np.where(t < 0, 0, np.clip(torn * 1.2, 0, 1) * .96))


@plate
def rays():
    """Light behind a thing: broad and thin beams, soft at their ends."""
    n = 128
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r, a = np.hypot(x, y), np.arctan2(y, x)
    beam = np.clip(np.sin(a * 9) * .7 + np.sin(a * 5 + 1.3) * .5 + np.sin(a * 23 + .4) * .25, 0, 1.2) / 1.2
    m = beam * smooth(1.0, .18, r) * .8 + np.exp(-(r / .34) ** 2) * .55
    return picture(np.full((n, n, 3), 255.), np.clip(m, 0, 1) * (r < .99))


@plate
def wind():
    """Air one can see: threads that run along the strip (up). White."""
    w, h = 32, 128
    u, v = grid(w, h)
    n = soft_noise(w, h, 40, 841)[::1]
    line_ = np.zeros((h, w))
    for k, (x, wide, k0) in enumerate(((.18, .05, .9), (.34, .03, .6), (.5, .08, 1.0), (.68, .03, .7), (.82, .05, .8))):
        line_ += np.exp(-((u - x - .05 * np.sin(v * 7 + k * 2)) / wide) ** 2) * k0 * smooth(0, .3, np.minimum(1, .35 + .65 * np.sin(v * 9 + k * 1.9)))
    return picture(np.full((h, w, 3), 255.), np.clip(line_ * .8, 0, 1) * smooth(0, .1, v) * smooth(1, .85, v) * (.6 + .4 * n))


@plate
def front():
    """A wave of light from behind: a bright crest (top), below it streaks that thin out. White."""
    w, h = 128, 32
    u, v = grid(w, h)
    n, m = soft_noise(w, h, 9, 861, True), soft_noise(w, h, 24, 862, True)
    crest = np.exp(-(v / .10) ** 2)
    body = smooth(1, .1, v) ** 1.5 * (.25 + .75 * smooth(.35, .8, n)) * (.4 + .6 * m)
    lines_ = sum(np.exp(-((v - y - .02 * np.sin(u * math.tau * 3 + y * 40)) / .025) ** 2) * k * (m > .3) for y, k in ((.24, .8), (.42, .6), (.62, .4)))
    return picture(np.full((h, w, 3), 255.), np.clip(crest + body * .7 + lines_ * smooth(1, .2, v), 0, 1))


@plate
def yarn():
    """Threads of everybody, wound over each other: wine, bone, copper, moss, night, flesh."""
    w, h = 160, 96
    u, v = grid(w, h)
    colours = ('A8324A', 'F2EAD8', 'C77B43', '6E8C5A', '3A4A8A', 'D8A088', '5A2A52', 'E8C060')
    c, best = np.zeros((h, w, 3)), np.full((h, w), -1.0)
    rnd = np.random.RandomState(851)
    for k in range(9):                                                 # bundles, each wound its own way
        tilt, many, turn = rnd.rand() * 2.4 - 1.2, 15 + int(rnd.rand() * 6), rnd.rand()
        across = v * (h / 6) * math.cos(tilt) + np.sin(u * math.tau + turn * 6.28) * math.sin(tilt) * 7
        band = np.exp(-((v - .5 - .42 * math.sin(k * 2.1) - .16 * np.sin(u * math.tau + turn * 6)) / .20) ** 2) + soft_noise(w, h, 26, 860 + k, True) * .7
        i = np.floor(across).astype(int)
        light = np.sin((across % 1) * math.pi) ** .6
        colour = np.array([art.rgb(x) for x in colours])[(i * 5 + k * 3) % len(colours)]
        take = band > best + .02
        c = np.where(take[..., None], colour * (.30 + .75 * light)[..., None], c)
        best = np.maximum(best, band)
    return picture(c, np.ones((h, w)))


# ------------------------------------------------------------------ the sky that is a mouth

SKY_R = (.13, .42, .74, 1.0)                                           # how wide its lips stand, by frame
SKY = 24.0


def _lips(t, k):
    """The line of the lips: never quite round."""
    a = TAU * t
    return SKY * k * (1 + .045 * math.sin(a * 3 + .6) + .03 * math.sin(a * 5 + 2) + .02 * math.sin(a * 8))


@highest
def sky_mouth():
    def build(m, f):
        k, open_ = SKY_R[f], f / 3
        n = 40
        for name, more, y, fat in (('lip', 0, 0, 1.9), ('gum', -2.6, 1.3, 1.35), ('rim', 2.7, .9, 1.25)):
            m.tube(name, [at(i / n, _lips(i / n, k) + more * (.4 + .6 * open_), y - .35 * math.sin(i * 1.7) * (1 if more == 0 else .4)) for i in range(n + 1)], fat * (.72 + .28 * open_), '@lip_sky', 7, ends=False)
        deep = [(1.0, 1.2), (.86, 3.4), (.70, 7.0), (.52, 12.0), (.36, 18.5), (.22, 26.0)]
        m.skin('throat', [[at(s / 24, _lips(s / 24, k) * r, y * (.45 + .55 * open_)) for s in range(24)] for r, y in deep], lambda r, c: ('@throat', c * 2 % 24 / 24, r / 5, (c * 2 % 24 + 2) / 24, (r + 1) / 5), lap=1.08, lap_h=1.08, flip=False)
        rnd = np.random.RandomState(71)
        for ring, (many, r, y, long, w) in enumerate(((23, .985, -.9, 10.4, 4.3), (19, .80, 3.4, 7.6, 3.4), (15, .60, 8.6, 5.6, 2.7), (11, .40, 15.4, 4.2, 2.2))):
            for i in range(many):
                t = (i + .37 * ring + (rnd.rand() - .5) * .34) / many
                q = .72 + .5 * rnd.rand() + (.28 if ring == 0 and i % 6 == 2 else 0)
                broken = .42 if (ring, i) in ((0, 9), (1, 4)) else 1
                inward = -unit(at(t, 1, 0))
                lean = math.radians((86 - 62 * open_) + (rnd.rand() - .5) * 16 - ring * 4)                                  # shut: they lie over the middle; open: they hang
                way = inward * math.sin(lean) + V((0, -math.cos(lean), 0))
                squeeze = .55 + .45 * k                                # shut, there is only so much room
                m.fang(f't{ring}_{i}', at(t, _lips(t, k) * r, y * (.45 + .55 * open_)), way, long * q * broken * (.8 + .2 * open_), w * (.8 + .4 * rnd.rand()) * squeeze, '@fang_sky' if rnd.rand() > .2 else '@fang_old',
                       inward * long * q * .20 * open_, 3, spin=math.degrees(TAU * t), thick=.8)
    return frames('the sky that is a mouth, seen from below: lips, four rings of teeth, a throat going up. 3 blocks wide at size 1: .scale(radius / 1.5). 0 shut .. 3 wide. .frames(4).smooth(). Pivot 8,0,8 = the middle of its lips', 4, build)


@highest
def sky_skin():
    m = Thing('the sky round the mouth, gathered into folds, old bronze lines in it: a sheet 7.5 blocks wide with a hole, seen from below. The same size as sky_mouth. .unshaded().seeThrough()')
    m.panel('skin', (0, 1.2, 0), (0, 0, -1), (0, -1, 0), 2 * SKIN, 2 * SKIN, '@sky_skin')
    return m


@highest
def sky_eyes():
    def build(m, f):
        wide = (.04, .62, 1.0)[f]
        for e in (-1, 1):                                              # low over the edge of the world, under the tips of the teeth
            c = V((e * 14.5, -8.4, -43.0))
            look_ = unit(V((-e * .30, -.12, 1)))
            right = unit(np.cross((0, 1, 0), look_))
            up = np.cross(look_, right)
            right, up = right * math.cos(.13 * e) + up * math.sin(.13 * e), up * math.cos(.13 * e) - right * math.sin(.13 * e)
            m.panel(f'pit{e}', c - look_ * .5, up, look_, 27, 17, '@shade')
            m.panel(f'eye{e}', c, up, look_, 18, 8.4 * wide, ('@slit', 0, 0, 1, 1) if e > 0 else ('@slit', 1, 0, 0, 1))
            for name, s in (('top', 1), ('low', -1)):
                line_ = [c + right * x + up * (s * (4.3 * wide * (1 - abs(x / 9.6) ** 1.9) + .4)) + look_ * (.4 + .7 * (1 - (x / 9.6) ** 2)) for x in np.linspace(-9.8, 9.8, 9)]
                m.tube(f'{name}{e}', line_, lambda t: .35 + .75 * math.sin(math.pi * t), '@lip_sky', 6)
            m.tube(f'brow{e}', [c + right * x + up * (5.6 + 1.3 * math.sin((x * e + 11) / 22 * math.pi) - .12 * x * e) + look_ * .6 for x in np.linspace(-11, 11, 8)], lambda t: .3 + 1.0 * math.sin(math.pi * t), '@bronze_tube', 6)
    return frames('two eyes far out beyond the lips, low over the horizon, that look at the middle. Same size as sky_mouth. 0 shut .. 2 wide. .frames(3).smooth()', 3, build)


# ------------------------------------------------------------------ the Box of the Great Old Ones: a food box in three layers

def _lacquer(w, h, seed):
    u, v = grid(w, h)
    t = .22 + (soft_noise(w, h, 12, seed) - .5) * .3 + np.exp(-((v - .22) / .12) ** 2) * .24 + (soft_noise(w, h, 2, seed + 1) - .5) * .08
    return ramp(t, '060306', '150A12', '32121E', '6A2A38')


def _inlaid(w, h, ink, seed, base=None):
    m = ink.mask
    z = blur(m, .8)
    gy, gx = np.gradient(z)
    c = _lacquer(w, h, seed) if base is None else base
    c = c * (1 - .5 * np.clip(blur(m, 1.6) * 1.6 - m, 0, 1))[..., None]
    return mix(c, patina(w, h, .52 + (gx + gy) * 1.9, seed + 3, .30), np.clip(m * 1.3, 0, 1))


@plate
def box_side():
    """One side of a layer, 30 x 10 units: thunder lines in a frame, and in the middle the eyes of the taotie."""
    w, h = 240, 80
    ink = Ink(w, h, units=(30, 10), big=3)
    for y in (.45, 9.55):
        ink.line([(0, y), (30, y)], .7)
    for x in (.45, 29.55):
        ink.line([(x, 0), (x, 10)], .8)
    for s in (-1, 1):
        for k in range(3):
            thunder(ink, 15 + s * (13 - k * 3.3), 5, 1.25, 2, left=s > 0, width=.36)
        ink.curve([(15 + s * 1.0, 3.4), (15 + s * 2.4, 2.0), (15 + s * 4.4, 2.2), (15 + s * 5.4, 4.2)], .5)
        ink.curve([(15 + s * .5, 8.4), (15 + s * 1.4, 7.4), (15 + s * 3.0, 7.6), (15 + s * 4.8, 7.0), (15 + s * 5.2, 5.8)], .45)
    ink.line([(15, 1.4), (15, 6.6)], .5)
    c = _inlaid(w, h, ink, 901)
    u, v = grid(w, h)
    x, y = u * 30, v * 10
    for s in (-1, 1):
        d = np.hypot((x - 15 - s * 2.9) / 1.75, (y - 4.6) / 1.15)
        c = mix(c, ramp(1 - d, '7A1420', 'E0602A', 'FFC860'), np.clip((1 - d) * 5, 0, 1))
        c = mix(c, np.zeros_like(c) + 6, np.clip((1 - np.hypot((x - 15 - s * 2.9) / .42, (y - 4.6) / 1.0)) * 5, 0, 1))
    return picture(c, np.ones((h, w)))


@plate
def box_top():
    """Its lid from above, 30 x 30: rings of thunder lines round a mouth."""
    n = 192
    ink = Ink(n, units=(30, 30), big=3)
    for a, wd in ((.5, .8), (2.4, .35)):
        ink.line([(a, a), (30 - a, a), (30 - a, 30 - a), (a, 30 - a), (a, a)], wd)
    for k in range(4):
        for i in range(5):
            x, y = 6.6 + i * 4.2, 4.6
            for _ in range(k):
                x, y = 30 - y, x
            thunder(ink, x, y, .95, 2, left=bool(i % 2), width=.32)
    ink.oval(15, 15, 7.6, width=.7)
    ink.oval(15, 15, 6.6, width=.25)
    for i in range(18):
        a, b = TAU * i / 18, TAU * (i + .5) / 18
        p = lambda q, r: (15 + r * math.sin(q), 15 - r * math.cos(q))
        ink.poly([p(a - .13, 6.2), p(a, 2.6 if i % 2 else 3.6), p(a + .13, 6.2)])
        ink.dot(*p(b, 6.9), .2)
    return picture(_inlaid(n, n, ink, 911), np.ones((n, n)))


@plate
def box_in():
    """What is in a layer: lined with red lacquer, dark to its middle."""
    n = 64
    u, v = grid(n)
    r = np.maximum(np.abs(u - .5), np.abs(v - .5)) * 2
    return picture(ramp(smooth(.25, 1, r) * .8 + (soft_noise(n, n, 5, 921) - .5) * .14, '030103', '1A060C', '5E1424', 'A82C3C'), np.ones((n, n)))


HALF, HIGH = 15.0, 10.0


def _tray(m, y=0.0, floor=True):
    """Four walls with cut bronze corners, a rim, and what lies in it."""
    for i in range(4):
        a = i / 4
        out = -at(a, 1, 0) * -1
        m.panel(f'side{i}', out * HALF + V((0, y + HIGH / 2, 0)), (0, 1, 0), out, 2 * HALF, HIGH, '@box_side')
        m.panel(f'inner{i}', out * (HALF - 1.4) + V((0, y + HIGH / 2 + 1, 0)), (0, 1, 0), -out, 2 * HALF - 2.8, HIGH - 2, 'wine_dark')
        side = np.cross((0, 1, 0), out)
        m.brick(f'corner{i}', *(lambda p: (p - V((1.3, 0, 1.3)) + V((0, y - .3, 0)), p + V((1.3, 0, 1.3)) + V((0, y + HIGH + .3, 0))))((out + side) * (HALF - .4)), 'bronze')
        for yy in (y + .2, y + HIGH - .5):
            p, q = out * (HALF + .15) + side * HALF, out * (HALF + .15) - side * HALF
            m.slab(f'rim{i}_{yy:.0f}', p + (0, yy, 0), q + (0, yy, 0), 1.3, 1.0, out, 'copper')
        m.slab(f'edge{i}', (out * (HALF - .7) + side * HALF) + (0, y + HIGH, 0), (out * (HALF - .7) - side * HALF) + (0, y + HIGH, 0), 1.6, .5, (0, 1, 0), 'bronze')
    if floor:
        m.panel('floor', (0, y + 1.0, 0), (0, 0, -1), (0, 1, 0), 2 * HALF - 2.4, 2 * HALF - 2.4, '@box_in')
    m.panel('under', (0, y, 0), (0, 0, -1), (0, -1, 0), 2 * HALF, 2 * HALF, 'bronze_dark')


@highest
def box_tier():
    m = Thing('one layer of the Box of the Great Old Ones, open above, 30 wide and 10 high')
    _tray(m)
    return m


@highest
def box_low():
    m = Thing('its third and lowest layer: it stands on claws, and there are teeth in it')
    _tray(m, floor=False)
    m.panel('dark', (0, 5.0, 0), (0, 0, -1), (0, 1, 0), 2 * HALF - 2.4, 2 * HALF - 2.4, '@maw_dark')
    m.panel('floor', (0, 1.0, 0), (0, 0, -1), (0, 1, 0), 2 * HALF - 2.4, 2 * HALF - 2.4, '@box_in')
    rnd = np.random.RandomState(31)
    for i in range(4):
        out = at(i / 4, 1, 0)
        side = np.cross((0, 1, 0), out)
        for j in range(6):
            x = (j + .5) / 6 * 2 - 1
            m.fang(f'tooth{i}_{j}', out * (HALF - 2.2) + side * x * (HALF - 3) + V((0, HIGH - 2.4, 0)), V((0, 1, 0)) - out * .55, 6.5 + 4 * rnd.rand(), 3.4, '@fang', -out * 2.0, 2, spin=90 * i)
        p = (out + side) * (HALF - .6)
        m.fang(f'claw{i}', p + V((0, 1.0, 0)), V((0, -1, 0)) + (out + side) * .35, 6.4, 4.4, '@bronze_leaf', (out + side) * 1.6, 3)
    return m


@highest
def box_lid():
    m = Thing('its lid: a low roof of bronze and lacquer, a mouth on it, and the knob is an eye. 30 wide, 6 high; it lies on what is under it at y 0')
    m.panel('top', (0, 3.4, 0), (0, 0, -1), (0, 1, 0), 2 * HALF - 3, 2 * HALF - 3, '@box_top')
    m.panel('under', (0, .05, 0), (0, 0, -1), (0, -1, 0), 2 * HALF, 2 * HALF, '@box_in')
    for i in range(4):
        out = at(i / 4, 1, 0)
        side = np.cross((0, 1, 0), out)
        m.panel(f'slope{i}', out * (HALF - .4) + V((0, 1.8, 0)), V((0, 3.4, 0)) - out * 1.5, out + V((0, .44, 0)), 2 * HALF + .4, 3.8, ('@box_side', 0, .3, 1, .7))
        m.fang(f'horn{i}', (out + side) * (HALF - .4) + V((0, 2.0, 0)), (out + side) * .7 + V((0, 1, 0)), 7.5, 3.6, '@bronze_leaf', V((0, 2.4, 0)), 3)
    ball(m, 'knob', (0, 6.0, 0), 3.0, 'bronze', 8, 5)
    for i in range(4):
        m.panel(f'eye{i}', at(i / 4, 3.1, 6.0), (0, 1, 0), at(i / 4, 1, 0), 3.6, 2.0, '@slit')
    m.tube('collar', [at(i / 10, 3.2, 3.9) for i in range(11)], .8, 'copper', 5, ends=False)
    return m


# ------------------------------------------------------------------ which course is served

GOLD = '5A3410 A86C1E E6A93A FFDC7C FFF8D8'


def _courses(f):
    c = Carving()
    k_ = 32 / 6.0
    for i in range(6):
        x, y = (i + .5) * k_, 16 + 1.1 * abs(i - 2.5) ** 1.5 * -.35
        now, gone = i == f, i < f
        s = 1.0 if now else .74
        c.put(lambda k: k.oval(x, y + 2.0, 2.5 * s, .9 * s), '5A4A36 A89878 E4D8BC FFFCF0' if not gone else '2A2024 4A3C40 6E5E60', 1.6, .8, rim=.3)
        if gone:                                                       # eaten: an empty plate with a tooth mark in it
            c.bite(x + 2.0 * s, y + 1.4, 1.1, '6E5E60 A89898', teeth=5, deep=.5)
            continue
        c.put(lambda k: k.blob([(x - 2.0 * s, y + 1.6 * s), (x - 1.8 * s, y - .6 * s), (x, y - 1.9 * s), (x + 1.8 * s, y - .6 * s), (x + 2.0 * s, y + 1.6 * s)]), GOLD if now else '2E2630 5A4E5C 8A7E8C B8AEB8', 3.0, 2, base=.8, rim=.35)
        c.put(lambda k: k.oval(x, y - 2.2 * s, .55 * s), GOLD if now else '4A404C 8A7E8C C0B6C0', 2.2, .5, rim=.2)
    return c.small()


def _courses_picture():
    out = np.zeros((128, 192, 4))
    for f in range(6):
        h, c = _courses(f)
        out[f // 3 * 64:f // 3 * 64 + 64, f % 3 * 64:f % 3 * 64 + 64] = np.dstack([c, (h > 0) * 255.])
    return art.Image.fromarray(np.clip(out, 0, 255).round().astype('uint8'), 'RGBA')


_courses_picture.__name__ = 'courses'
plate(_courses_picture)


@highest
def courses():
    out = []
    for f in range(6):
        m = Thing(f'six covered plates in a row, course {f + 1} is served: that one shines, those before it are empty. .frames(6), never smooth. Pivot 8,16,8')
        m.flip = True
        solid(m, 'p', _courses(f)[0], '@courses', (f % 3 / 3, f // 3 / 2, (f % 3 + 1) / 3, (f // 3 + 1) / 2))
        out.append(m)
    return out


# ------------------------------------------------------------------ Devour the Place: teeth round a ball

DOME, MANY = 24.0, 14


def _meridian(f, parts, long=1.0, seed=0.0):
    """The middle line of one tooth as (out from the middle, up), and the way it points there. Frame 4 is a quarter of a circle."""
    shut = (0, .18, .46, .78, 1.0)[f]
    start, bend = math.radians(-30 * (1 - shut) ** 1.3 + seed * (1 - shut)), math.radians(34 + 56 * shut)
    whole, pts, ways, p = math.pi / 2 * DOME * long, [], [], V((DOME, 0.0))
    for j in range(parts + 1):
        a = start + bend * j / parts
        pts.append(p.copy())
        ways.append(V((-math.sin(a), math.cos(a))))
        mid = a + bend / parts / 2
        p = p + V((-math.sin(mid), math.cos(mid))) * whole / parts
    return pts, ways


@highest
def teeth_dome():
    def build(m, f):
        parts, wide = 7, TAU * DOME / MANY
        rnd = np.random.RandomState(77)
        for i in range(MANY):
            t, wild = i / MANY, (rnd.rand() - .5) * 9
            out, side = at(t, 1, 0), at(t + .25, 1, 0)
            pts, ways = _meridian(f, parts, 1.0, wild)
            for j in range(parts):
                p, q, way = pts[j], pts[j + 1], unit(ways[j] + ways[j + 1])
                normal = V((way[1], -way[0]))                          # away from the middle
                c = (p + q) / 2
                on = lambda c2, n2, d: out * (c2[0] + n2[0] * d) + V((0, c2[1] + n2[1] * d, 0))
                thick = 1.9 * math.cos(math.pi / 2 * (j + .5) / parts) ** .8 + .25
                part = ('@fang_vast', 0, 1 - (j + 1) / parts, 1, 1 - j / parts)
                long = float(np.linalg.norm(q - p)) * 1.05
                up = out * way[0] + V((0, way[1], 0))
                m.panel(f'o{i}_{j}', on(c, normal, thick * .5), up, out * normal[0] + V((0, normal[1], 0)), wide * 1.03, long, part)
                m.panel(f'i{i}_{j}', on(c, normal, -thick * .5), up, -(out * normal[0] + V((0, normal[1], 0))), wide * 1.03, long, part)
                for e in (-1, 1):                                      # its two edges
                    half = [wide / 2 * math.cos(math.pi / 2 * (j + s) / parts) ** .92 for s in (0, 1)]
                    a_, b_ = on(p, normal, 0) + side * e * half[0] * .97, on(q, normal, 0) + side * e * half[1] * .97
                    n_ = np.cross(b_ - a_, out * normal[0] + V((0, normal[1], 0))) * e
                    m.panel(f'e{i}_{j}{e}', (a_ + b_) / 2, b_ - a_, n_ if n_ @ side * e > 0 else -n_, thick, float(np.linalg.norm(b_ - a_)) * 1.05, 'bone_old')
            small = at(t + .5 / MANY, 1, 0)                            # a little one between each two: as they close it is hidden
            m.fang(f's{i}', small * (DOME + .6), V((0, 1, 0)) + small * (.25 - .1 * f), 7.6 * (.8 + .4 * rnd.rand()), 3.8, '@fang_old', -small * 1.2, 2, spin=math.degrees(TAU * t))
        n = 28
        m.tube('gum', [at(i / n, DOME + .4 + .5 * math.sin(i * 2.2), .3 + .4 * math.sin(i * 1.3)) for i in range(n + 1)], 2.0, '@lip', 6, squash=.8, ends=False)
    return frames('fourteen teeth in a ring, 3 blocks wide, that stand up like a flower (0) and bend together until they are half a ball (4): .scale(radius / 1.5). .frames(5).smooth(). Turn it upside down for the other half. Pivot 8,0,8', 5, build)


# ------------------------------------------------------------------ the Vortex, Convergence, Swallow Your Own Tail

@highest
def wind_cone():
    m = Thing('air that runs in spirals into a mouth: a cone 4 blocks long and 3.6 wide at its end, its tip at the pivot, open to the front. White. .unshaded().seeThrough(), turn it by roll. Pivot 8,0,8')
    rnd = np.random.RandomState(19)
    for i in range(24):                                                 # two dozen wisps on one winding, each a piece of the way
        turn_, t0 = i * 2.39996, .02 + .62 * ((i * 11) % 24) / 24
        t1, parts = min(1, t0 + .3 + .12 * rnd.rand()), 17
        line_ = []
        for j in range(parts + 1):
            t = t0 + (t1 - t0) * j / parts
            a, r = turn_ + TAU * 1.15 * t ** .8, (1.2 + 27.6 * t ** 1.05) * (.9 + .1 * (i % 3) / 2)
            line_.append((V((-math.sin(a) * r, math.cos(a) * r, -2 - 62 * t)), a, r))
        for j in range(parts):
            (p, a, r), (q, b, r2) = line_[j], line_[j + 1]
            mid = (a + b) / 2
            out = V((-math.sin(mid), math.cos(mid), 0)) + V((0, 0, .75))                                    # leaning to whoever looks into it, or out of it
            w = 1.1 + 2.6 * (t0 + (t1 - t0) * (j + .5) / parts)
            part = ('@wind', 0, 1 - (j + 1) / parts, 1, 1 - j / parts)
            m.panel(f'w{i}_{j}', (p + q) / 2, q - p, out, w, float(np.linalg.norm(q - p)) * .99, part, part)
    return m


@highest
def ball_of_all():
    m = Thing('everybody wound up into one ball of thread, 2 blocks thick, loose ends hanging out of it. Pivot 8,16,8 = its middle')
    ball(m, 'ball', (0, 16, 0), 14.5, '@yarn', 16, 10, dent=.05, seed=5)
    rnd = np.random.RandomState(41)
    looks = ('wine', 'bone', 'copper', 'rag', 'steel_dark', 'steak_in')
    for i in range(12):                                                # threads that lie over the others
        axis, turn_ = unit(rnd.rand(3) - .5), rnd.rand() * TAU
        x = unit(np.cross(axis, (0, 1, .2)))
        y = np.cross(axis, x)
        n, r = 9, 14.9 + rnd.rand() * .8
        m.tube(f'loop{i}', [V((0, 16, 0)) + (x * math.cos(turn_ + s) + y * math.sin(turn_ + s)) * r + axis * (rnd.rand() - .5) * 3 for s in np.linspace(0, 2.6 + rnd.rand() * 2, n)], .62, looks[i % 6], 5)
    for i in range(11):                                                # and ends that have not been wound up yet
        root = unit(rnd.rand(3) - .5)
        side = unit(np.cross(root, (0, 1, .1)))
        m.tube(f'end{i}', [V((0, 16, 0)) + root * (13 + 11 * t) + side * 3.4 * math.sin(t * 5 + i) * t + V((0, -5 * t * t, 0)) for t in np.linspace(0, 1, 6)], lambda t: .75 - .5 * t, looks[(i * 5 + 2) % 6], 5)
    return m


@highest
def rays_():
    m = Thing('light that stands behind a thing, 4 blocks wide. White. .unshaded().seeThrough(). Pivot 8,8,8')
    m.panel('rays', (0, 8, 0), (0, 1, 0), (0, 0, -1), 64, 64, '@rays')
    return m


@highest
def front_():
    m = Thing('a wave that has run out to 1 block all round: .scale(radius, high / .08, radius). White. .unshaded().seeThrough(). Pivot 8,0,8')
    n = 48
    for i in range(n):
        a, part = (i + .5) / n, (i % 8) / 8
        for name, (r0, y0), (r1, y1) in (('out', (16, 0), (15.3, 1.28)), ('in', (13.6, 0), (15.3, 1.28))):    # steep before it, long behind it
            foot, crest = at(a, r0, y0), at(a, r1, y1)
            up_ = crest - foot
            side = unit(at(a + .001, r0, 0) - at(a, r0, 0))
            m.panel(f'{name}{i}', (foot + crest) / 2, up_, np.cross(up_, side), TAU * (r0 + r1) / 2 / n * 1.02, float(np.linalg.norm(up_)), ('@front', part, 0, part + .125, 1), ('@front', part, 0, part + .125, 1))
    return m


@highest
def front_teeth():
    m = Thing('teeth in a ring of 1 block, leaning to its middle: .scale(radius, high / .17, radius). Pivot 8,0,8')
    rnd = np.random.RandomState(871)
    n = 38
    for i in range(n):
        a = i / n + rnd.rand() * .006
        m.fang(f't{i}', at(a, 15.6, -.25), at(a, -.45, 1), 2.1 + 1.0 * rnd.rand(), 1.55, '@fang_old', at(a, -1, 0), 2, thick=.5)
    return m


SHELL = [(1.0, 41), (6.2, 38), (9.6, 32), (11.6, 24.5), (12.0, 17), (10.6, 9.6), (7.4, 3.4), (3.0, 0)]


def _shed(e):
    def make():
        m = Thing('one half of the old skin, 2.6 blocks tall: an egg of scales, torn down its front and its back. Let both fall open. Pivot 8,0,8')
        n = 9
        rows = []
        for i, (r, y) in enumerate(SHELL):
            tear = .018 * math.sin(i * 2.7 + 1) + .012
            rows.append([at(e * (tear + (.5 - 2 * tear) * s / (n - 1)), r, y) for s in range(n)])
        m.skin('skin', rows, lambda r, c: ('@ring_scales', c / 8 if e > 0 else 1 - c / 8, r / 7, (c + 1) / 8 if e > 0 else 1 - (c + 1) / 8, (r + 1) / 7), closed=False, back='wine_dark', lap=1.05, lap_h=1.08, flip=e < 0)
        for s in (0, n - 1):                                           # its torn edges curl
            m.tube(f'edge{s}', [rows[i][s] + unit(rows[i][s] * (1, 0, 1) + V((1e-6, 0, 0))) * .3 for i in range(len(rows))], .55, 'bone_old', 5)
        for i in range(1, 6):
            p = (rows[i][n // 2])
            m.fang(f'spine{i}', p, unit(p * (1, 0, 1)) + V((0, .5, 0)), 4.6, 3.0, '@spine', (0, 1, 0), 2, thick=.35)
        return m
    return make


for name_, e_ in (('shed_left', 1), ('shed_right', -1)):
    fn_ = _shed(e_)
    fn_.__name__ = name_
    highest(fn_)
