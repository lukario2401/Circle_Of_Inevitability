"""What the models of keys 5 and 6 are painted with (shelf 'higher'): feathers, torn air, charred and starry skins, smoke, shrouds, old plate,
the lacquer of the carriage, the ground of five Paramitas and the nine little gods. Colours and brushes: textures.py. Pictures that the code tints are white.
"""
import math

import numpy as np

from kit import CELL, art, material, moving, plate
from textures import (BLOOD, CHESTNUT, DARK, EGGSHELL, GREEN, INK, LIGHT, RED, SHELL, SPRING, STONE, TAU, WOOD, Ink, U, V, _bark, _cracks, _leaf, _petal, _stone, _tongues, _veins,
                      blur, bumps, grid, mix, noise, one, paints, picture, ramp, smooth, soft_noise, solid)

EMBER = ('120807', '3A120A', '9A2E10', 'F07A22', 'FFE08A')
SMOKE = ('0B0910', '1E1826', '3E3450', '6E6288', 'B0A6C8')             # the evil spirit
SHROUD = ('141C1C', '2E4040', '5C7672', '94ACA4', 'D2E0D6')            # the wraith
NIGHT = ('05050E', '10102C', '262A62', '5A56B4', 'B8B4FF')             # the star spawn, the night
HIDE = ('050606', '0E1210', '1F2620', '3E4A3C', '7C8E70')              # the black demons
ASH = ('6E6C68', 'A4A29C', 'D2D0C8', 'EEEDE6', 'FFFFFF')               # the dead white wilderness
GOLD = ('4A2A0A', '9A6418', 'D9A032', 'FFDC7A', 'FFFBE0')
SILVER = ('3E4450', '747E8E', 'AEB8C6', 'E2E8F0', 'FFFFFF')
ICE = ('3E6A9A', '7AB0DA', 'B4DCF4', 'E8F8FF', 'FFFFFF')
WHITE = (255., 255., 255.)


def white(h, w, k=None):
    return np.full((h, w, 3), 255.) if k is None else np.repeat((np.clip(k, 0, 1) * 255)[..., None], 3, 2)


def long_noise(w, h, scale, seed, stretch=4.0, wrap=True):
    """Soft noise drawn out down the picture: streaks, folds, grain."""
    a = soft_noise(w, int(h / stretch) + 3, scale, seed, wrap)
    at = np.arange(h) / stretch
    i, f = at.astype(int), (at % 1)[:, None]
    return a[i] * (1 - f) + a[i + 1] * f


# ------------------------------------------------------------------ materials

def _plain(name, scale, *colors, k=.6, more=lambda s: 0):
    def fn(seed):
        return solid(noise(scale, seed) * k + bumps(noise(scale * .7, seed + 1), 1.2) + .2 + more(seed), *colors)
    fn.__name__ = name
    return material(fn)


_plain('char', 3.5, *EMBER[:2], '4A2A20', k=.5)
_plain('ember', 4, 'B03A10', 'F07A22', 'FFC860', 'FFF4C0', k=.8)
_plain('fur_char', 2.2, '0E0908', '241612', '46302A')
_plain('hoof', 5, '0A0908', '24201C', '5A5046')
_plain('claw', 5, '1A1512', '4E443A', 'A89C86', k=.7)
_plain('smoke_dark', 6, *SMOKE[:3])
_plain('shroud_dark', 6, '0A0F0F', '1A2626', '2E4040')
_plain('hide', 4, *HIDE[:4])
_plain('hide_light', 4, *HIDE[1:])
_plain('night', 5, *NIGHT[:4], k=.5)
_plain('night_light', 5, *NIGHT[2:], k=.6)
_plain('old_iron', 4, '1E2022', '4A4E50', '7E8482', 'BCC0BA')
_plain('old_iron_dark', 4, '0E0F10', '26292A', '45494A')
_plain('bone', 5, '6E644E', 'B0A486', 'DED4B8', 'F8F2DC')
_plain('ash', 5, *ASH[1:4])
_plain('ash_dark', 5, '3E3D3B', '6E6C68', 'A4A29C')
_plain('ice', 6, *ICE[1:], k=.8)
_plain('silver', 6, *SILVER)
_plain('silver_dark', 6, '1E222A', '3E4450', '747E8E')
_plain('sun_gold', 6, *GOLD[1:], k=.8)
_plain('cloud', 5, '6A7488', 'A0AABA', 'D4DAE2', 'FFFFFF')
_plain('cloud_dark', 5, '1E222E', '3A4254', '64708A', '9AA6BC')
_plain('feather_brown', 2.6, *WOOD[1:5])
_plain('mistletoe', 5, '5A6E22', '94A83E', 'C8D468', 'EEF4A8')
_plain('berry', 6, 'C8C49A', 'F0EED0', 'FFFFF4', 'FFFFFF')


@material
def lacquer(seed):
    """The black of the carriage: polished, one long reflection."""
    return solid(np.exp(-((V - .22 - U * .1) / .1) ** 2) * .55 + noise(9, seed) * .16 + .1, '050507', '101218', '2E3442', '8A94A8')


@material
def velvet(seed):
    return solid(noise(4, seed) * .5 + U * .2 + .1, '1E060A', '4A0E18', '7A1826', 'A83240')


@material
def velvet_black(seed):
    return solid(noise(3, seed) * .6, '08070A', '17151C', '2C2934')


@material
def lamp(seed):
    return solid(1 - np.hypot(U - .5, V - .5) * 1.1, 'E89A2C', 'FFD468', 'FFF6C8', 'FFFFFF')


@material
def lamp_green(seed):
    return solid(1 - np.hypot(U - .5, V - .5) * 1.1, '6EA82E', 'B8E45A', 'F0FFC0', 'FFFFFF')


@material
def cold(seed):
    """A light without warmth: the eyes of the wraith and the knight."""
    return solid(1 - np.hypot(U - .5, V - .5) * 1.2, '4A9AB0', '9ADCE6', 'E8FFFF', 'FFFFFF')


@material
def eye_red(seed):
    return solid(1 - np.hypot(U - .5, V - .5) * 1.2, 'B01810', 'FF5A2A', 'FFD080', 'FFFFE0')


@material
def eye_star(seed):
    return solid(1 - np.hypot(U - .5, V - .5) * 1.2, 'C88A18', 'FFD84A', 'FFF8B0', 'FFFFFF')


@material
def milk(seed):
    """Plain white: whatever the code tints."""
    return solid(np.ones((CELL, CELL)) * .9 + noise(8, seed) * .1, 'D8D8D8', 'FFFFFF')


# ------------------------------------------------------------------ feathers

def _feather(w, h, seed, colors, bars=0, bar='2A150B', tip=None, sharp=.0, quill=.14, rib='F1DDB8', narrow=.62, splits=3, edge=None, rim=.74, gap_=.012):
    """A feather, its tip above: barbs slope to the rib, bars across it, a few of them split. sharp: 0 round .. 1 a blade."""
    u, v = grid(w, h)
    t = 1 - v
    x = (u - .5) * 2 - .07 * np.sin(t * 2.6)
    q = np.clip((t - quill) / (1 - quill), 0, 1)
    half = np.clip(q / .16, 0, 1) ** .6 * (narrow + (1 - narrow) * smooth(0, .55, q)) * (1 - np.clip((q - (.8 - .45 * sharp)) / (.2 + .45 * sharp), 0, 1) ** (2.4 - 1.1 * sharp)) ** (.5 + .3 * sharp)
    side = np.where(x < 0, .8, 1.0) * .94
    across = np.abs(x) / np.maximum(half * side, 1e-3)
    slope = t - np.abs(x) * .32
    barbs = .5 + .5 * np.sin(slope * h * 1.15)
    lit = .55 - across * .16 - x * .16 + (barbs - .5) * .16 + (soft_noise(w, h, 7, seed) - .5) * .4
    c = ramp(np.clip(lit, 0, 1), *colors)
    if bars:
        b = np.clip((np.cos((slope * bars + .1) * TAU) - .38) * 3, 0, 1) * smooth(1.05, .5, across * .6) * smooth(.12, .3, q)
        c = mix(c, one(bar, (h, w)), b * .62)
    if tip:
        c = mix(c, one(tip, (h, w)), smooth(.86, .97, q) * .85)
    if edge:
        c = mix(c, one(edge, (h, w)), smooth(rim, .98, across) * .85)
    r = np.exp(-(x / (.085 * (1.15 - t) + .025)) ** 2)
    c = mix(c, one(rib, (h, w)), r * .85)
    a = (across <= 1) & (q > 0)
    rnd = np.random.RandomState(seed + 5)
    for i in range(splits):                                                                      # where the wind has parted it
        at, s = .25 + .6 * rnd.rand(), 1 if rnd.rand() < .5 else -1
        gap = np.abs(slope - at) < gap_ + 1.7 * gap_ * np.clip(across - .55, 0, 1)
        a &= ~(gap & (across > .55) & (np.sign(x) == s))
    a = a | ((np.abs(x) < .1) & (t < quill + .06))
    return picture(c, a.astype(float))


BROWN = ('32190D', '6A3D22', CHESTNUT, 'D09664', 'F0D0A2')


@plate
def feather_long():
    return _feather(24, 112, 501, BROWN, 6.5, tip='3A1E10')


@plate
def feather_mid():
    return _feather(28, 72, 502, BROWN, 4, tip='F1E2C2')


@plate
def feather_covert():
    return _feather(28, 44, 503, ('4A2817', '8A5230', 'B87C4C', 'E0B284', 'FBE6C4'), 1.6, tip='F6EAD0', quill=.08)


@plate
def feather_under():
    """Any of them from below: paler."""
    return _feather(24, 96, 504, ('7A5638', 'B08860', 'D8B68A', 'F1DDB8', 'FFF6E0'), 6.5, bar='7A4A2C', splits=2)


@plate
def feather_blade():
    """One that is thrown: a point, two edges that shine."""
    return _feather(24, 112, 505, BROWN, 5.5, sharp=.9, edge='FFF2D4', splits=0, quill=.18)


@plate
def feather_ink():
    """A curse: black, its edge green."""
    return _feather(32, 88, 506, ('040504', '0B0F0B', '161D15', '2A3626', '4A5C44'), 9, bar='030403', sharp=.2, edge='5C8E34', rib='8FA884', splits=9, rim=.9, gap_=.022, quill=.2)


@plate
def feather_gray():
    """Out of the nests of the Eyrie."""
    return _feather(28, 112, 507, ('5A626E', '98A0AA', 'CCD2D6', 'EEF1F1', 'FFFFFF'), 5, bar='6A7078', tip='4A515C')


@plate
def plumage():
    """Small feathers like scales, u round an arm, v along it."""
    w, h = 64, 96
    y, x = np.mgrid[0:h, 0:w] + .5
    lit = np.zeros((h, w))
    for k in range(2):                                                                           # two rows that lie over each other
        row = np.floor(y / 9 - k * .5)
        dx = np.mod(x / 8 + (row % 2) * .5, 1) - .5
        dy = np.mod(y / 9 - k * .5, 1)
        inside = (np.abs(dx) * 2) ** 2.2 + dy ** 2.4 < 1
        lit = np.where(inside, .3 + .5 * dy - .3 * dx, lit)
    return picture(ramp(np.clip(lit + (soft_noise(w, h, 9, 508, True) - .5) * .5, 0, 1), *BROWN), np.ones((h, w)))


# ------------------------------------------------------------------ a voice one can see

@plate
def torn_air():
    """Air torn like paper, u round a ring, v from its inner lip to its outer: two lips of white fibres, between them nothing. White."""
    w, h = 160, 40
    u, v = grid(w, h)
    n = lambda s, k: soft_noise(w, h, k, s, True)
    line = lambda s, k: soft_noise(w, 8, k, s, True)[3][None, :]
    a, b = .30 + (line(511, 7) - .5) * .34 + (line(512, 2.5) - .5) * .16, .64 + (line(513, 8) - .5) * .30 + (line(514, 2.5) - .5) * .16
    inner = smooth(a - .02, a - .05, v) * smooth(-.02 + .16 * line(515, 4), .22, v)
    outer = smooth(b + .02, b + .05, v) * smooth(1.0 - .2 * line(516, 5), .76, v)
    rim = np.exp(-((v - a + .05) / .035) ** 2) + np.exp(-((v - b - .05) / .035) ** 2)
    lit = .62 + .38 * np.clip(rim, 0, 1) + (n(517, 2) - .5) * .2
    return picture(white(h, w, lit), np.clip(inner * .8 + outer * .8 + rim * .9, 0, 1) * (.75 + .25 * n(518, 3)))


@plate
def torn_dark():
    """What one sees through the tear: ink, thin at its edges. u round, v across."""
    w, h = 96, 16
    u, v = grid(w, h)
    k = np.exp(-((v - .5) / .22) ** 2) * (.55 + .45 * soft_noise(w, h, 6, 519, True))
    return picture(ramp(soft_noise(w, h, 5, 520, True), '020302', '0E160C', '2C441E'), k * .9)


@plate
def sliver():
    """A scrap of torn air, curled. White."""
    w, h = 20, 48
    u, v = grid(w, h)
    x = (u - .5) * 2 - .3 * np.sin(v * 3)
    half = np.sin(v * math.pi) ** .8 * (.5 + .25 * soft_noise(w, h, 5, 521))
    return picture(white(h, w, .7 + .3 * (x > 0)), (np.abs(x) < half) * .9)


@plate
def crack_star():
    """Something clear has a crack in it: rays from one point, rings between them. White."""
    n = 128
    ink, rnd = Ink(n, n, units=(32, 32), big=4), np.random.RandomState(522)
    ends = []
    for i in range(13):
        a, r, l = i * TAU / 13 + rnd.rand() * .3, 0, 9 + 6.5 * rnd.rand()
        pts = [(16, 16)]
        for k in range(6):
            a += (rnd.rand() - .5) * .28
            r = l * (k + 1) / 6
            pts.append((16 + math.cos(a) * r, 16 + math.sin(a) * r))
        ends.append(pts)
        ink.line(pts, lambda t: .75 * (1 - t) + .12)
    for ring in (2, 3, 4):
        for i in range(13):
            if rnd.rand() < .72:
                p, q = ends[i][ring], ends[(i + 1) % 13][ring]
                ink.line([p, ((p[0] + q[0]) / 2 + (16 - p[0]) * .06, (p[1] + q[1]) / 2 + (16 - p[1]) * .06), q], .3)
    m = ink.mask
    u, v = grid(n)
    r = np.hypot(u - .5, v - .5) * 2
    return picture(white(n, n), np.clip(m * 1.1 + blur(m, 2) * .5 + smooth(.5, 0, r) * .12, 0, 1))


# ------------------------------------------------------------------ the devil

@plate
def ember_hide():
    """Charred hide, u round it, v down it: plates of char, between them it still glows."""
    w, h = 96, 96
    y, x = np.mgrid[0:h, 0:w].astype(float)
    rnd = np.random.RandomState(531)
    pts = np.array([(rnd.rand() * w, rnd.rand() * h) for _ in range(120)])
    d = np.sort(np.stack([np.hypot(np.minimum(np.abs(x - px), w - np.abs(x - px)), (y - py) * .8) for px, py in pts]), 0)
    gap = d[1] - d[0]
    z = np.clip(gap / 7, 0, 1)
    c = ramp(np.clip(.2 + z * .3 + bumps(z, 1.6) * .7 + (soft_noise(w, h, 3, 532, True) - .5) * .3, 0, 1), '0A0504', '2C1511', '5E3024', '9A6048')
    hot = np.clip(1.2 - gap / 1.1, 0, 1) * smooth(.56, .8, soft_noise(w, h, 15, 533, True))
    return picture(mix(c, ramp(np.clip(hot, 0, 1), '5A1A0A', 'D8501A', 'FFB03A', 'FFF0B0'), np.clip(hot * 1.6, 0, 1)), np.ones((h, w)))


@plate
def horn():
    """Ridges round it (u), its tip above."""
    w, h = 32, 96
    u, v = grid(w, h)
    ridge = np.abs(np.sin((v * 13 + .12 * np.sin(u * TAU)) * math.pi))
    return picture(ramp(np.clip(.2 + ridge ** .6 * .42 + (u - .3) ** 2 * -.7 + .12 + (1 - v) * .16 + (soft_noise(w, h, 4, 534, True) - .5) * .25, 0, 1), '15110E', '3E342A', '7E705A', 'C4B696', 'F4ECD0'), np.ones((h, w)))


@plate
def tuft():
    """Coarse hair hanging down in points."""
    w, h = 40, 56
    u, v = grid(w, h)
    hair = .5 + .5 * np.sin(u * 40 + (soft_noise(w, h, 9, 535) - .5) * 9)
    long = .55 + .42 * soft_noise(w, 8, 5, 536)[3][None, :]
    return picture(ramp(np.clip(hair * .6 + (1 - v) * .2, 0, 1), '0A0605', '20130F', '43291F', '6E4A38'), (v < long * (.82 + .18 * hair)).astype(float))


def _fire(seed, colors, n=8, w=32, h=56):
    """A tongue of fire, a strip of n steps: its sides run up it."""
    out = art.Image.new('RGBA', (w, h * n))
    u, v = grid(w, h)
    for i in range(n):
        p = i / n
        x = (u - .5) * 2 + .3 * np.sin((v * 1.4 + p) * TAU) * (1 - v) ** 1.1
        nse = .6 + .5 * np.interp((v + p) % 1, np.linspace(0, 1, 9), np.r_[np.random.RandomState(seed).rand(8), np.random.RandomState(seed).rand(1)])
        half = np.sin(np.clip(v, 0, 1) ** 1.7 * math.pi * .93) ** .8 * .86 * nse
        k = np.abs(x) / np.maximum(half, 1e-3)
        c = ramp(np.clip(1.15 - k * .8 - (1 - v) * .45, 0, 1), *colors)
        out.paste(picture(c, np.clip((1.02 - k) * 5, 0, 1) * smooth(0, .1, v)), (0, h * i))
    return out


@moving(2, 8)
def ember_lick():
    return _fire(537, ('8A1E0A', 'E85A1A', 'FFB43C', 'FFF6C0'))


@moving(2, 8)
def ink_fire():
    """The mane of the black demons, the plume of the dead."""
    return _fire(538, ('6EB038', '223A18', '0C120B', '040604'))


# ------------------------------------------------------------------ the evil spirit, the wraith

def _rag(w, h, seed, colors, folds=7, thin=.42, streaks=.3, start=1.16, holes=0.0):
    """Cloth that frays out below. u round it, v down it."""
    u, v = grid(w, h)
    z = .5 + .5 * np.sin((u * folds + (long_noise(w, h, 16, seed, 3) - .5) * 1.6) * TAU)
    c = ramp(np.clip(.12 + z * .5 + (long_noise(w, h, 4, seed + 1, 7) - .5) * streaks + (soft_noise(w, h, 14, seed + 6, True) - .5) * .25 + (1 - v) * .14, 0, 1), *colors)
    n = soft_noise(w, h * 1, 9, seed + 2, True) * .55 + soft_noise(w, h, 3.2, seed + 3, True) * .25 + np.repeat(soft_noise(w, 8, 4, seed + 4, True)[3][None, :], h, 0) * .3
    a = np.clip((start - v - n * thin) * 6, 0, 1)
    if holes:
        a = a * np.clip((soft_noise(w, h, 7, seed + 5, True) - holes * smooth(0, .8, v)) * 9, 0, 1)
    return picture(c, a)


@plate
def smoke_rag():
    return _rag(112, 96, 541, SMOKE, 8, .62, .4)


@plate
def smoke_wisp():
    """One loose end of it, its root above."""
    w, h = 28, 96
    u, v = grid(w, h)
    x = (u - .5) * 2 + .35 * np.sin(v * 7) * v
    half = (1 - v) ** .55 * (.62 + .3 * soft_noise(w, h, 7, 543))
    return picture(ramp(np.clip(.75 - np.abs(x) * .4 - v * .3 + (soft_noise(w, h, 5, 544) - .5) * .5, 0, 1), *SMOKE), np.clip((half - np.abs(x)) * 6, 0, 1))


@plate
def mask_wail():
    """A face of old porcelain, 14 x 20 units: two hollows, a long open mouth, fine cracks."""
    w, h = 84, 120
    u, v = grid(w, h)
    x, y = (u - .5) * 14, v * 20
    ink = Ink(w, h, units=(14, 20), big=4).blob([(7, .5), (11.6, 2.4), (13.2, 7.2), (11.8, 13), (9.4, 18), (7, 19.6), (4.6, 18), (2.2, 13), (.8, 7.2), (2.4, 2.4)])
    m = ink.mask
    z = blur(m, 6)
    lit = .74 + bumps(z, 5) * .9 - np.abs(x) * .03 + (soft_noise(w, h, 8, 545) - .5) * .12
    lit = lit + .22 * np.exp(-((x / .7) ** 2 + ((y - 9.4) / 2.6) ** 2)) - .2 * np.exp(-(((np.abs(x) - 4.1) / 1.0) ** 2 + ((y - 12.6) / 2.6) ** 2))
    c = ramp(np.clip(lit, 0, 1), '4E4660', '8A8098', 'C8C2CC', 'F0ECEE', 'FFFFFF')
    hole = np.clip(1.35 - np.hypot((np.abs(x) - 3.2 + (y - 7.4) * .22) / 1.75, (y - 7.4) / 1.55) ** 1.6, 0, 1) + np.clip(1.4 - np.hypot(x / 1.5, (y - 14.8) / 2.9) ** 2, 0, 1)
    c = mix(c, one('5A4A78', (h, w)), np.clip(blur(np.clip(hole, 0, 1), 2) * .8, 0, 1))
    c = mix(c, one('07050B', (h, w)), np.clip(hole * 2.4, 0, 1))
    glint = np.exp(-(((np.abs(x) - 3.2) / .34) ** 2 + ((y - 7.7) / .34) ** 2))
    c = mix(c, one('E2B8FF', (h, w)), np.clip(glint * 1.4, 0, 1))
    crack = _cracks(w, h, 546, 3, (14, 20), .16, 8)
    c = mix(c, one('4E4660', (h, w)), np.clip(crack, 0, 1) * .8)
    return picture(c, m)


@plate
def shroud():
    return _rag(128, 112, 551, SHROUD, 9, .46, .55, 1.12, .2)


@plate
def shroud_strip():
    """A strip of linen, frayed below."""
    w, h = 28, 96
    u, v = grid(w, h)
    lit = .5 + (long_noise(w, h, 4, 552, 6) - .5) * .7 - np.abs(u - .5) * .4
    weave = ((np.arange(w)[None, :] + np.arange(h)[:, None]) % 3 == 0) * .06
    side = .07 + .08 * soft_noise(w, h, 6, 553)
    return picture(ramp(np.clip(lit + weave, 0, 1), *SHROUD), (u > side) & (u < 1 - side) & (v < .7 + .3 * soft_noise(w, 8, 4, 554)[3][None, :]))


# ------------------------------------------------------------------ the star spawn

def _stars(w, h, seed, count, wrap=True):
    m, rnd = np.zeros((h, w)), np.random.RandomState(seed)
    y, x = np.mgrid[0:h, 0:w].astype(float)
    for _ in range(count):
        px, py, r = rnd.rand() * w, rnd.rand() * h, .5 + rnd.rand() ** 3 * 1.1
        dx = np.minimum(np.abs(x - px), w - np.abs(x - px)) if wrap else np.abs(x - px)
        dy = np.abs(y - py)
        m = np.maximum(m, np.exp(-(np.hypot(dx, dy) / r) ** 2) + (r > 1.1) * (np.exp(-(dx / .5) ** 2 - (dy / 3) ** 2) + np.exp(-(dy / .5) ** 2 - (dx / 3) ** 2)) * .7)
    return np.clip(m, 0, 1)


def _space(w, h, seed, count, wrap=True, k=1.0):
    n = soft_noise(w, h, w / 4, seed, wrap) * .6 + soft_noise(w, h, w / 10, seed + 1, wrap) * .4
    c = ramp(np.clip((n - .3) * 1.5 * k, 0, 1), '04040C', '0C0C26', '221E56', '4A3C94', '8A6AC8')
    return mix(c, ramp(soft_noise(w, h, 9, seed + 2, wrap), 'FFF4C8', 'E8EEFF'), _stars(w, h, seed + 3, count, wrap))


@plate
def cosmos():
    """Skin with a night sky in it, u round it, v from its crown down; its rim is wet light."""
    w, h = 128, 96
    u, v = grid(w, h)
    c = _space(w, h, 561, 60)
    rib = .5 + .5 * np.cos(u * 8 * TAU)
    return picture(mix(c, one('6E66D8', (h, w)), np.clip(rib ** 6 * .3 + smooth(.8, 1, v) * .5, 0, 1)), np.ones((h, w)))


@plate
def cosmos_arm():
    """An arm of it, u round, v from its root to its end: dark above, pale rings under it."""
    w, h = 48, 128
    u, v = grid(w, h)
    c = _space(w, h, 565, 26, True, .8)
    under = np.exp(-((u - .5) / .16) ** 2)
    ring = np.clip(np.sin(v * 22 * TAU) * 2, 0, 1)
    return picture(mix(c, ramp(np.clip(.4 + ring * .5, 0, 1), '3A3490', '8A84E8', 'D8D4FF'), under * .85), np.ones((h, w)))


def _slit_eye(n, seed, colors, slit=.12, upright=True):
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    lens = np.abs(x) / np.maximum(.86 * (1 - np.abs(y) ** 2.0) ** .8, 1e-3) if upright else np.abs(y) / np.maximum(.86 * (1 - np.abs(x) ** 2.0) ** .8, 1e-3)
    r = np.hypot(x, y)
    ray = .5 + .5 * np.sin(np.arctan2(y, x) * 17 + soft_noise(n, n, 5, seed) * 3)
    c = ramp(np.clip(1.15 - r * .95 + ray * .2, 0, 1), *colors)
    s = np.hypot(x / slit, y / .72) if upright else np.hypot(y / slit, x / .72)
    c = mix(c, one('05040A', (n, n)), np.clip((1 - s) * 6, 0, 1))
    c = mix(c, one('FFFFFF', (n, n)), np.clip((1 - np.hypot((x + .26) / .11, (y + .3) / .15)) * 4, 0, 1))
    c = mix(c, one('0A0A1E', (n, n)), smooth(.78, .98, lens))
    return picture(c, (lens <= 1).astype(float))


@plate
def eye_cosmos():
    return _slit_eye(48, 567, ('5A3208', 'C8861C', 'FFD23C', 'FFFBC0'))


@plate
def night_sky():
    """A hole into the night, 64 x 64: its edge torn."""
    n = 96
    u, v = grid(n)
    a = np.arctan2(v - .5, u - .5)
    r = np.hypot(u - .5, v - .5) * 2
    rim = .84 + .07 * np.sin(a * 7 + 1) + .05 * np.sin(a * 13 + 2)
    c = _space(n, n, 568, 70, False, 1.1)
    c = mix(c, one('C8C4FF', (n, n)), np.exp(-((r - rim) / .05) ** 2) * .9)
    return picture(c, np.clip((rim + .04 - r) * 14, 0, 1))


# ------------------------------------------------------------------ the black demons, the knight

@plate
def demon_hide():
    """Black hide over long muscles, u round it, v along it, a cold green light on its ridges."""
    w, h = 96, 96
    u, v = grid(w, h)
    z = long_noise(w, h, 16, 571, 2.4) * .7 + long_noise(w, h, 6, 572, 3) * .3
    lit = .3 + bumps(z, 3.0) + (soft_noise(w, h, 2, 573, True) - .5) * .14 + (.5 - np.abs(u - .5)) * .22
    c = ramp(np.clip(lit, 0, 1), *HIDE)
    return picture(mix(c, one('6EA83C', (h, w)), np.clip(bumps(z, 4) - .35, 0, .4)), np.ones((h, w)))


@plate
def old_plate():
    """Armour that has lain in the ground: u round it, v down it, dents, rust that runs, a pale edge."""
    w, h = 96, 64
    u, v = grid(w, h)
    z = soft_noise(w, h, 12, 575, True) * .7 + soft_noise(w, h, 4, 576, True) * .3
    c = ramp(np.clip(.42 + bumps(z, 2.6) + np.exp(-((u - .5) / .06) ** 2) * .22 + (soft_noise(w, h, 2, 577, True) - .5) * .14, 0, 1), '15181A', '3A4042', '6E7674', 'A8AEA6', 'E6E8DC')
    run = np.clip((long_noise(w, h, 6, 578, 5) - .52) * 4, 0, .85) * smooth(.1, .8, v)
    c = mix(c, ramp(soft_noise(w, h, 4, 579, True), '3A1E12', '7A4426', 'B0764A'), run)
    trim = np.exp(-((v - .04) / .035) ** 2) + np.exp(-((v - .95) / .035) ** 2)
    return picture(mix(c, one('D8D4C0', (h, w)), np.clip(trim, 0, 1) * .55), np.ones((h, w)))


@plate
def pale_cloak():
    """Once white, with what is left of a sign: a tree without leaves."""
    w, h = 112, 112
    im = np.asarray(_rag(w, h, 581, ('4A4844', '86837A', 'BDBAAE', 'E4E2D6', 'FBFAF2'), 7, .5, .4, 1.14, .18), float)
    ink = Ink(w, h, units=(56, 56), big=4)
    ink.line([(28, 36), (28, 14)], lambda t: 2.4 - 1.2 * t)
    for s in (-1, 1):
        for y, l, k in ((26, 9, 7), (21, 7, 7), (16, 4, 6)):
            ink.curve([(28, y), (28 + s * l * .6, y - k * .35), (28 + s * l, y - k)], lambda t: 1.2 * (1 - t) + .3)
        ink.curve([(28, 35), (28 + s * 4, 38), (28 + s * 7, 38.6)], lambda t: 1.4 * (1 - t) + .3)
    m = ink.mask * (.6 + .4 * soft_noise(w, h, 3, 585))
    im[..., :3] = mix(im[..., :3], one('3A3632', (h, w)), np.clip(m, 0, 1) * .75)
    return art.Image.fromarray(im.clip(0, 255).astype('uint8'), 'RGBA')


@plate
def old_sword():
    """A long blade, its point above: notched, rust in its groove."""
    w, h = 32, 160
    u, v = grid(w, h)
    x, t = (u - .5) * 2, 1 - v
    notch = np.clip(soft_noise(w, h, 5, 586) - .66, 0, 1) * 1.6 * (np.abs(x) > .4)
    half = np.minimum(.86, np.clip((1 - t) / .11, 0, 1) ** .8 * .86) - notch
    c = ramp(np.clip(.5 - x * .26 + (np.abs(x) > .58) * .28 + (long_noise(w, h, 5, 587, 6, False) - .5) * .35 - np.exp(-(x / .14) ** 2) * .4, 0, 1), '26292B', '5C6462', '9AA09A', 'E8EADF')
    rust = np.clip((soft_noise(w, h, 9, 588) - .55) * 4, 0, .8) * smooth(.5, .1, np.abs(x))
    return picture(mix(c, one('8A5030', (h, w)), rust), (np.abs(x) < half).astype(float))


@plate
def glow_eye():
    """The one eye of what got up again: a pale ring, spring light in it."""
    n = 40
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r = np.hypot(x, y)
    c = ramp(np.clip(1.25 - r * 1.2, 0, 1), '1E2A10', '5E7A1E', SPRING, 'FFFFF0')
    c = mix(c, one('0C1408', (n, n)), np.clip((1 - np.hypot(x / .16, y / .5)) * 5, 0, 1))
    return picture(c, np.clip((.94 - r) * 8, 0, 1))


@plate
def pale_moss():
    """A cushion of dead white moss with loose ends."""
    n = 64
    u, v = grid(n)
    r = np.hypot(u - .5, v - .5) * 2 + (soft_noise(n, n, 6, 589) - .5) * .6
    z = soft_noise(n, n, 3, 590) * .6 + soft_noise(n, n, 1.4, 591) * .4
    return picture(ramp(np.clip(.4 + bumps(z, .9) + (z - .5) * .5, 0, 1), '5A6450', '97A488', 'CBD4BA', 'F2F6E4'), np.clip((.86 - r) * 9, 0, 1))


# ------------------------------------------------------------------ the egg

@plate
def smoke_wisp_white():
    """A long shred that thins out to its root (below). White."""
    w, h = 24, 96
    u, v = grid(w, h)
    x = (u - .5) * 2
    half = (.25 + .7 * (1 - v)) * (.75 + .4 * (soft_noise(w, h, 5, 594) - .5))
    k = np.clip((half - np.abs(x)) * 6, 0, 1) * smooth(0, .08, v) * (.45 + .5 * long_noise(w, h, 5, 595, 5, False)) * smooth(1, .8, v)
    return picture(white(h, w, .7 + .3 * soft_noise(w, h, 4, 596)), k)


def _shell(w, h, seed, k0=0.0, k1=1.0):
    u, v = grid(w, h)
    y = k0 + (k1 - k0) * v
    lit = .92 - y * .55 + (soft_noise(w, h, 14, seed, True) - .5) * .22 + np.exp(-(((u - .3) / .1) ** 2 + ((y - .3) / .16) ** 2)) * .15
    c = ramp(np.clip(lit, 0, 1), '8A7352', 'CDB48A', EGGSHELL, 'FFFDF4')
    speck = np.clip((soft_noise(w, h, 2.2, seed + 1, True) - .68) * 6, 0, 1) * (.4 + .6 * soft_noise(w, h, 12, seed + 2, True))
    c = mix(c, one(CHESTNUT, (h, w)), speck * .75)
    m = _veins(w, h, seed + 3, (36, 28), 6, True, .5, 3) * smooth(.35, .95, y)
    return mix(c, one('8A5230', (h, w)), np.clip(m, 0, 1) * .55)


@plate
def egg_shell():
    return picture(_shell(96, 72, 601), np.ones((72, 96)))


@plate
def egg_shell_low():
    return picture(_shell(96, 40, 601, .5, 1), np.ones((40, 96)))


def _egg_crack(n):
    w, h = 144, 108
    ink, rnd = Ink(w, h, units=(48, 36), big=4), np.random.RandomState(610)
    for i in range((0, 3, 7, 14)[n]):
        x, y, a = 4 + 40 * rnd.rand(), 5 + 18 * rnd.rand(), rnd.rand() * TAU
        pts, l = [(x, y)], (0, 7, 10, 13)[n]
        for k in range(7):
            a += (rnd.rand() - .5) * 1.7
            x, y = x + math.cos(a) * l / 6, y + math.sin(a) * l / 7
            pts.append((x, y))
        ink.line(pts, lambda t: .7 * (1.1 - t))
        p, b = pts[3], a + 1.2
        ink.line([p, (p[0] + math.cos(b) * l * .25, p[1] + math.sin(b) * l * .25), (p[0] + math.cos(b + .6) * l * .42, p[1] + math.sin(b + .6) * l * .4)], lambda t: .45 * (1.1 - t))
    m = ink.mask
    c = mix(one('3A2413', (h, w)), ramp(np.clip(m, 0, 1), '9DBB3A', SPRING, 'FFFFF0'), smooth(.35, .8, m))
    return picture(c, np.clip(m * 1.4 + blur(m, 1.4) * .7, 0, 1))


for _n in (1, 2, 3):
    def _crack(n=_n):
        return _egg_crack(n)
    _crack.__name__ = f'egg_crack_{_n}'
    plate(_crack)


# ------------------------------------------------------------------ small things of the called ones

def _tooth(name, seed, *colors):
    """A claw, a tooth, a spike: its point above. Material and outline in one, for fang()."""
    def fn():
        w, h = 16, 40
        u, v = grid(w, h)
        t, x = 1 - v, (u - .5) * 2
        return picture(ramp(np.clip(.25 + t * .5 - x * .25 + (soft_noise(w, h, 4, seed) - .5) * .3, 0, 1), *colors), (np.abs(x) < np.clip(1 - t, 0, 1) ** .72 + .06).astype(float))
    fn.__name__ = name
    return plate(fn)


_tooth('thorn_bone', 621, '1E1712', '5E5142', 'B4A68C', 'F6EED8')
_tooth('thorn_hoof', 631, '060505', '1C1916', '3E362E', '7A6E60')
_tooth('thorn_char', 632, '0C0605', '2A1511', '5A3226', '9A6A50')
_tooth('thorn_night', 633, '14143A', '4A46A8', 'A49EFF', 'F0EEFF')
_tooth('thorn_ice', 634, '4A86B8', '9ACAEC', 'E0F4FF', 'FFFFFF')
_tooth('thorn_iron', 635, '1A1C1E', '4A4E50', '8E9490', 'D8DCD4')
_tooth('thorn_gold', 636, '6A3E0E', 'C88A22', 'FFD25A', 'FFFBE0')
_tooth('thorn_stone', 637, '3E3E3A', '7A786E', 'B4B1A3', 'E8E4D6')


@plate
def scorched():
    """The hem of a leather skirt that has been through fire: seven strips, one beside the other."""
    w, h = 112, 48
    u, v = grid(w, h)
    k = u * 7 % 1
    long = .72 + .26 * soft_noise(w, 8, 5, 622)[3][None, :]
    c = ramp(np.clip(.35 - np.abs(k - .5) * .5 + (soft_noise(w, h, 4, 623) - .5) * .5, 0, 1), '0C0706', '2A1812', '52301F', '8A5A3A')
    c = mix(c, ramp(np.clip((v - long + .12) * 8, 0, 1), 'B03A10', 'FFC860'), smooth(.10, .02, long - v))
    return picture(c, ((v < long) & (np.abs(k - .5) < .47)).astype(float))


@plate
def devil_ear():
    return _leaf(20, 40, 624, ('140A08', '2E1712', '5E3226', '9A5A40'), wide=lambda t: np.clip(1 - t, 0, 1) ** .6 * smooth(0, .12, t), rib='D8501A', ribs=.5, veins=3)


@plate
def spade():
    """The end of the tail."""
    w, h = 32, 40
    u, v = grid(w, h)
    x, t = np.abs(u - .5) * 2, 1 - v
    half = np.where(t < .3, .14 + .86 * smooth(.12, .3, t) * (t > .12), .98 * np.clip((1 - t) / .7, 0, 1) ** .9)
    return picture(ramp(np.clip(.6 - x * .5 + (soft_noise(w, h, 4, 625) - .5) * .4, 0, 1), '0C0605', '3A120A', '8A2A10', 'F07A22'), (x < half).astype(float))


@plate
def smoke_end():
    """A loose end of smoke, its tip above."""
    return art.Image.fromarray(np.asarray(kit_plate('smoke_wisp'))[::-1].copy(), 'RGBA')


@plate
def smoke_sleeve():
    """An arm of smoke: v along it, u from above to its ragged lower edge."""
    w, h = 40, 72
    u, v = grid(w, h)
    c = ramp(np.clip(.75 - u * .45 + (soft_noise(w, h, 7, 626) - .5) * .6, 0, 1), *SMOKE)
    return picture(c, np.clip((1.05 - u - .55 * soft_noise(w, h, 6, 627)) * 5, 0, 1))


@plate
def mask_old():
    """A face that is nearly gone."""
    im = np.asarray(kit_plate('mask_wail'), float).copy()
    im[..., :3] = im[..., :3] * .62 + np.array(art.rgb('6E6288')) * .38
    im[..., 3] *= .72
    return art.Image.fromarray(im.clip(0, 255).astype('uint8'), 'RGBA')


@plate
def strip_down():
    """The strip of linen, its loose end above."""
    return art.Image.fromarray(np.asarray(kit_plate('shroud_strip'))[::-1].copy(), 'RGBA')


def kit_plate(name):
    from kit import PLATES
    return PLATES[name]()


def _lens(name, *colors, slit=True):
    """A narrow burning eye: its light is brightest in the middle, its corners run out in points."""
    def fn():
        w, h = 48, 24
        u, v = grid(w, h)
        x, y = (u - .5) * 2, (v - .5) * 2
        k = np.abs(y + .25 * x) / np.maximum(.8 * (1 - np.abs(x) ** 1.7), 1e-3)
        c = ramp(np.clip(1.2 - np.hypot(x, y) * .9 - k * .25, 0, 1), *colors)
        if slit:
            c = mix(c, one('0A0504', (h, w)), np.clip((1 - np.hypot(x / .1, (y + .25 * x) / .75)) * 5, 0, 1))
        return picture(c, np.clip((1.05 - k) * 5, 0, 1))
    fn.__name__ = name
    return plate(fn)


_lens('eye_ember', '8A1408', 'FF4A1A', 'FFB84A', 'FFFFE0')
_lens('eye_blood', '3A0408', 'B01820', 'FF5A4A', 'FFE0C0')
_lens('eye_cold', '1E5A6E', '5AB8CC', 'C8FAFF', 'FFFFFF', slit=False)


@plate
def maw_ember():
    """A shut mouth full of teeth with fire behind them, 12 x 5."""
    w, h = 72, 30
    u, v = grid(w, h)
    x, y = (u - .5) * 2, (v - .5) * 2
    bow = y + .55 * x ** 2 - .15
    k = np.abs(bow) / np.maximum(.72 * (1 - np.abs(x) ** 3), 1e-3)
    c = ramp(np.clip(1 - np.abs(bow) * 1.4, 0, 1), '2A0804', '9A2A0C', 'F07A22')
    s1, s2 = np.abs((u * 9) % 1 - .5) * 2, np.abs((u * 9 + .5) % 1 - .5) * 2
    tooth = ((bow < -.04 - .55 * s1) | (bow > .16 + .5 * s2)) & (k < .95)
    c = mix(c, ramp(np.clip(.8 - np.abs(bow) * .5, 0, 1), '8A7458', 'DCCBA4', 'FFF6DC'), tooth.astype(float))
    c = mix(c, one('0A0504', (h, w)), smooth(.74, .95, k))
    return picture(c, (k <= 1.02).astype(float))


@plate
def mask_in():
    im = np.asarray(kit_plate('mask_wail'), float).copy()
    im[..., :3] = art.rgb('17121F')
    return art.Image.fromarray(im.clip(0, 255).astype('uint8'), 'RGBA')


@plate
def smoke_cowl():
    """A cowl of smoke: v from where it hangs (0) to its ragged mouth (1), u round it."""
    return _rag(96, 48, 641, SMOKE, 9, .5, .4, 1.2)


@plate
def demon_ear():
    return _leaf(20, 40, 651, HIDE[:4], wide=lambda t: np.clip(1 - t, 0, 1) ** .7 * smooth(0, .15, t), rib='5FA02E', ribs=.4, veins=2)


# ------------------------------------------------------------------ the carriage

@plate
def coach_door():
    """A panel of the carriage, 24 x 20 units: black lacquer, a brass line, the sign of the Pathway: an egg held by roots, a crack and a star in it."""
    w, h = 144, 120
    u, v = grid(w, h)
    base = ramp(np.clip(.12 + np.exp(-((v - .18 - u * .16) / .05) ** 2) * .5 + np.exp(-((v - .3 - u * .16) / .015) ** 2) * .3 + (soft_noise(w, h, 18, 661) - .5) * .12, 0, 1), '040406', '101218', '30384A', '8A96AC')
    ink = Ink(w, h, units=(24, 20), big=4)
    for d, k in ((1.0, .42), (1.9, .16)):
        ink.line([(d + 1.4, d), (24 - d - 1.4, d), (24 - d, d + 1.4), (24 - d, 20 - d - 1.4), (24 - d - 1.4, 20 - d), (d + 1.4, 20 - d), (d, 20 - d - 1.4), (d, d + 1.4), (d + 1.4, d)], k)
    egg = Ink(w, h, units=(24, 20), big=4).blob([(12, 4.4), (14.6, 6.6), (15.4, 9.8), (14.2, 12.4), (12, 13.2), (9.8, 12.4), (8.6, 9.8), (9.4, 6.6)]).mask
    for s in (-1, 1):
        for x, y, k in ((5.6, 16.4, 0), (3.6, 13.4, 1), (2.2, 9.6, 2)):
            ink.curve([(12, 16.6), (12 + s * 2.6, 15.4 - k * .4), (12 + s * (3.6 + .3 * k), 12.6 - 1.8 * k), (12 + s * (2.6 - .4 * k), 10.6 - 2.2 * k)], lambda t: .62 * (1 - t) + .14)
        ink.curve([(12, 16.4), (12 + s * 4, 17.2), (12 + s * 8, 15.6), (12 + s * 9, 12.6), (12 + s * 7.4, 11.4)], lambda t: .5 * (1 - t) + .12)
        for x, y in ((7.6, 11.0), (9.4, 13.8), (6.2, 16.8)):
            ink.oval(12 + s * x, y, .5, .8)
    m = ink.mask
    gy, gx = np.gradient(blur(m, .8))
    brass = ramp(np.clip(.52 + (gx + gy) * 2.4 + (soft_noise(w, h, 6, 662) - .5) * .3, 0, 1), '5A3410', 'B07A2E', 'E8BC62', 'FFF0BE')
    c = mix(base, ramp(np.clip(.8 - v * .5 + (soft_noise(w, h, 5, 663) - .5) * .2, 0, 1), '8A7352', EGGSHELL, 'FFFDF4'), egg)
    crack = Ink(w, h, units=(24, 20), big=4).line([(12.4, 4.8), (11.4, 7), (12.8, 8.6), (11.6, 10.4), (12.4, 12)], .42).mask
    c = mix(c, one(SPRING, (h, w)), np.clip(crack * 1.2 + blur(crack, 2) * .6, 0, 1) * (egg > .4))
    star = np.exp(-(np.abs(u * 24 - 12) / .22) ** 1.4 - ((v * 20 - 8.6) / 1.7) ** 2) + np.exp(-(np.abs(v * 20 - 8.6) / .22) ** 1.4 - ((u * 24 - 12) / 1.5) ** 2)
    c = mix(c, one('FFFFFF', (h, w)), np.clip(star, 0, 1))
    return picture(mix(c, brass, np.clip(m * 1.2, 0, 1)), np.ones((h, w)))


@plate
def coach_trim():
    """A strip of brass leaves on black."""
    w, h = 128, 16
    u, v = grid(w, h)
    ink = Ink(w, h, units=(64, 8), big=4)
    for i in range(8):
        x = 4 + 8 * i
        ink.curve([(x - 4, 4), (x - 1.6, 1.6), (x + .4, 3.4), (x - .6, 5)], .7).curve([(x - 4, 4), (x - 1, 6.4), (x + 2.4, 5.4), (x + 4, 4)], .8)
        ink.oval(x + 2.6, 2.4, .9)
    ink.line([(0, .5), (64, .5)], .6).line([(0, 7.5), (64, 7.5)], .6)
    m = ink.mask
    c = mix(one('0A0B0F', (h, w)), ramp(np.clip(.7 - v * .5 + (soft_noise(w, h, 4, 664) - .5) * .4, 0, 1), '6A4014', 'C08A38', 'FFE09A'), np.clip(m * 1.2, 0, 1))
    return picture(c, np.ones((h, w)))


def _curtain(w, h, seed, pinch, side):
    """A curtain gathered to one side by a cord."""
    u, v = grid(w, h)
    k = np.exp(-((v - pinch) / .16) ** 2)
    wide = np.where(v < pinch, 1 - .62 * k * smooth(0, pinch, v), .42 + .34 * smooth(pinch, 1, v))
    x = (u if side < 0 else 1 - u) / np.maximum(wide, .05)
    fold = .5 + .5 * np.sin((x * 6 + .4 * np.sin(v * 5)) * TAU)
    c = ramp(np.clip(.12 + fold * .55 - k * .12 + (soft_noise(w, h, 5, seed) - .5) * .2, 0, 1), '22060C', '58101E', '9A2436', 'CC5058')
    c = mix(c, ramp(np.clip(fold, 0, 1), '8A5A1E', 'FFE09A'), (np.abs(v - pinch) < .022).astype(float) + smooth(.955, .975, v) * .9)
    return picture(c, (x < 1).astype(float) * (v < .975 + .02 * np.sin(x * 40)))


@plate
def curtain_left():
    return _curtain(56, 96, 665, .58, -1)


@plate
def curtain_right():
    return _curtain(56, 96, 665, .58, 1)


@plate
def pelmet():
    """The short drape under the roof, with tassels."""
    w, h = 128, 28
    u, v = grid(w, h)
    k = u * 6 % 1
    low = .45 + .42 * np.sin(k * math.pi)
    c = ramp(np.clip(.55 + .3 * np.sin((k * 2 + v * .3) * TAU) - v * .35 + (soft_noise(w, h, 5, 667, True) - .5) * .2, 0, 1), '22060C', '58101E', '9A2436', 'C84A54')
    c = mix(c, ramp(1 - v, '8A5A1E', 'FFE09A'), smooth(.13, .06, low - v))
    tassel = (np.abs(k - .5) > .45) & (v < .82)
    c = np.where(tassel[..., None], ramp(np.clip(.4 + .5 * np.sin(u * w * 1.4), 0, 1), '9A6A24', 'FFE09A'), c)
    return picture(c, ((v < low) | tassel).astype(float))


@plate
def track_fire():
    """What a wheel leaves behind it: a black burn with green light in its cracks, u along it."""
    w, h = 96, 24
    u, v = grid(w, h)
    n = soft_noise(w, h, 5, 668, True)
    m = np.clip((.42 - np.abs(v - .5) + (n - .5) * .3) * 7, 0, 1)
    hot = _cracks(w, h, 669, 12, (32, 8), .3, 5)
    return picture(mix(ramp(n, '040504', '141A12'), ramp(hot, '4C7A2C', 'D4FF8A'), np.clip(hot * 1.4, 0, 1)), m * .92)


# ------------------------------------------------------------------ doors of the called ones, what else they need

@plate
def ember_pit():
    """What is under the broken ground, 64 x 64: fire, black at its edge."""
    n = 96
    u, v = grid(n)
    r = np.hypot(u - .5, v - .5) * 2 + (soft_noise(n, n, 9, 671) - .5) * .22
    m = _cracks(n, n, 672, 16, (32, 32), .5, 12)
    c = ramp(np.clip(1.1 - r * .95 + (soft_noise(n, n, 6, 673) - .5) * .5, 0, 1), '1A0805', '8A1E0A', 'F07A22', 'FFE08A', 'FFFFF0')
    c = mix(c, one('2A0C06', (n, n)), np.clip(m, 0, 1) * .8)
    return picture(c, np.clip((.96 - r) * 9, 0, 1))


@plate
def iron_leaf():
    """Half of an iron gate, 16 x 32: bars, curls, a face among them that looks away."""
    w, h = 96, 192
    ink = Ink(w, h, units=(16, 32), big=4)
    ink.line([(.7, 31.6), (.7, 6)], 1.2).line([(15.3, 31.6), (15.3, 2.2)], 1.2)
    ink.curve([(.7, 6.2), (5, 5.6), (10, 4.2), (15.3, 2.2)], 1.1)
    ink.line([(.7, 31.2), (15.3, 31.2)], 1.1).line([(.7, 20), (15.3, 20)], 1.0)
    for i in range(5):
        x = 3.2 + 2.4 * i
        ink.line([(x, 31), (x, 6.6 - .7 * i)], .62)
        ink.poly([(x - .7, 5.4 - .7 * i), (x, 2.4 - .7 * i if i < 3 else 2.8 - .7 * i + 1), (x + .7, 5.4 - .7 * i)])
    for x, y, k in ((4.4, 24.4, 1), (11.6, 24.4, -1), (4.4, 13.4, 1), (11.6, 13.4, -1)):
        ink.curve([(x - 3 * k, y + 3), (x - 3.2 * k, y - 2.4), (x + 1.2 * k, y - 3), (x + 2.4 * k, y), (x + .4 * k, y + 1.8), (x - 1 * k, y + .4), (x - .1 * k, y - .7)], .7)
    m = ink.mask
    gy, gx = np.gradient(blur(m, .8))
    u, v = grid(w, h)
    c = ramp(np.clip(.42 + (gx + gy) * 1.8 + (soft_noise(w, h, 4, 674) - .5) * .4, 0, 1), '060706', '1A1E1A', '3E463C', '8A9A7A')
    return picture(mix(c, one('6EA83C', (h, w)), np.clip(blur(m, 3) - m, 0, 1) * .4), np.clip(m * 1.3, 0, 1))


@plate
def grave_cloth():
    """The shroud lying flat, folds running to its middle, 64 x 64."""
    n = 96
    u, v = grid(n)
    a, r = np.arctan2(v - .5, u - .5), np.hypot(u - .5, v - .5) * 2
    z = .5 + .5 * np.sin(a * 11 + r * 2 + (soft_noise(n, n, 14, 675) - .5) * 5)
    return picture(ramp(np.clip(.2 + z * .5 * smooth(0, .4, r) + (soft_noise(n, n, 4, 676) - .5) * .3, 0, 1), *SHROUD), np.clip((.93 - r + (soft_noise(n, n, 5, 677) - .5) * .4) * 10, 0, 1))


@plate
def star_dust():
    """A ring of small stars, once round: u round it, v across. White."""
    w, h = 192, 24
    return picture(white(h, w), np.clip(_stars(w, h, 678, 46), 0, 1))


# ------------------------------------------------------------------ what lies in an old field

@plate
def old_banner():
    """A torn banner, 16 x 28: the leafless tree on dirty white."""
    w, h = 80, 140
    im = np.asarray(_rag(w, h, 681, ('55524C', '8E8A80', 'C2BEB2', 'E8E6DA', 'FBFAF2'), 3, .42, .5, 1.1, .2), float).copy()
    ink = Ink(w, h, units=(16, 28), big=4)
    ink.line([(8, 17), (8, 8)], lambda t: 1.3 - .6 * t)
    for s in (-1, 1):
        for y, l, k in ((13, 4.4, 3.4), (10.4, 3.4, 3.2), (8.6, 1.8, 3)):
            ink.curve([(8, y), (8 + s * l * .6, y - k * .35), (8 + s * l, y - k)], lambda t: .6 * (1 - t) + .16)
    m = ink.mask * (.55 + .45 * soft_noise(w, h, 3, 686))
    im[..., :3] = mix(im[..., :3], one('34302C', (h, w)), np.clip(m, 0, 1) * .8)
    return art.Image.fromarray(im.clip(0, 255).astype('uint8'), 'RGBA')


@plate
def sliver_night():
    """A scrap of sky: night on it, a rim of light. Its tip above."""
    w, h = 32, 40
    u, v = grid(w, h)
    x, t = np.abs(u - .5) * 2, 1 - v
    half = np.clip(1 - t, 0, 1) ** .6 * (.8 + .3 * soft_noise(w, h, 5, 691))
    return picture(mix(_space(w, h, 692, 7, False), one('C8C4FF', (h, w)), smooth(.8, 1, x / np.maximum(half, 1e-3))), (x < half).astype(float))


@plate
def star_fall():
    """A star that falls, its head below."""
    w, h = 12, 64
    u, v = grid(w, h)
    x = np.abs(u - .5) * 2
    a = np.exp(-(x / (.12 + .3 * v ** 3)) ** 2) * v ** 1.6 + np.exp(-((x / .7) ** 2 + ((v - .93) / .05) ** 2))
    return picture(ramp(v, '6E66D8', 'C8C4FF', 'FFFFFF'), np.clip(a, 0, 1) * smooth(1, .97, v))


@plate
def socket():
    n = 32
    u, v = grid(n)
    r = np.hypot((u - .5) * 2, (v - .5) * 2.2) + (soft_noise(n, n, 5, 693) - .5) * .2
    return picture(ramp(r, '020202', '0A0705', '2A170D'), np.clip((.95 - r) * 9, 0, 1))


# ------------------------------------------------------------------ Paramita: five pieces of ground, seen from above, as if painted on a folded sheet

def _sheet(c, seed, back=.0):
    """Creases of a sheet that was folded for a long time, a worn edge."""
    h, w = c.shape[:2]
    u, v = grid(w, h)
    for p, k in ((1 / 3, .8), (2 / 3, .8), (.5, .5)):
        for x in (u, v):
            c = mix(c, one('FFFFFF', (h, w)), np.exp(-((x - p) / .006) ** 2) * .4 * k)
            c = mix(c, one('000000', (h, w)), np.exp(-((x - p - .012) / .008) ** 2) * .3 * k)
    e = np.minimum(np.minimum(u, 1 - u), np.minimum(v, 1 - v)) + (soft_noise(w, h, 4, seed) - .5) * .03
    return picture(c, np.clip(e * 70, 0, 1))


def _spots(n, seed, count, paint, units=48):
    """paint(ink, x, y, rnd) so many times on a sheet: a mask."""
    ink, rnd = Ink(n, n, units=(units, units), big=4), np.random.RandomState(seed)
    for _ in range(count):
        paint(ink, 2 + rnd.rand() * (units - 4), 2 + rnd.rand() * (units - 4), rnd)
    return ink.mask


def _tuft_(ink, x, y, rnd):
    for k in range(4):
        a = -math.pi / 2 + (k - 1.5) * .45
        ink.line([(x, y), (x + math.cos(a) * 1.7, y + math.sin(a) * 1.7)], lambda t: .34 * (1 - t) + .08)


@plate
def fold_wilderness():
    n = 128
    z = soft_noise(n, n, 22, 701) * .6 + soft_noise(n, n, 6, 702) * .4
    c = ramp(np.clip(.55 + bumps(z, 3) + (z - .5) * .5, 0, 1), '8E8C86', 'BEBCB4', 'E2E0D8', 'FAFAF6')
    c = mix(c, one('4A4844', (n, n)), np.clip(_cracks(n, n, 703, 26, (48, 48), .32, 9), 0, 1) * .8)
    c = mix(c, one('6E6A5E', (n, n)), _spots(n, 704, 26, _tuft_))
    c = mix(c, one('3A3632', (n, n)), _spots(n, 705, 7, lambda i, x, y, r: i.line([(x, y), (x + 5 * math.cos(r.rand() * 6), y + 5 * math.sin(r.rand() * 6))], .34)))
    return _sheet(c, 706)


@plate
def fold_orchard():
    n = 128
    z = soft_noise(n, n, 18, 711) * .6 + soft_noise(n, n, 4, 712) * .4
    c = ramp(np.clip(.4 + bumps(z, 2.4) + (z - .5) * .7, 0, 1), '2A4A20', '4C7A32', '7FA84A', 'B8D070', 'E8EEA0')
    c = mix(c, one('6A4426', (n, n)), np.clip(_veins(n, n, 713, (48, 48), 3, True, .9, 4), 0, 1) * .75)
    c = mix(c, one('F6D8DC', (n, n)), _spots(n, 714, 90, lambda i, x, y, r: i.oval(x, y, .34, .3)))
    c = mix(c, one(EGGSHELL, (n, n)), _spots(n, 715, 9, lambda i, x, y, r: i.oval(x, y, .9, 1.2)))
    return _sheet(c, 716)


@plate
def fold_underworld():
    n = 128
    z = soft_noise(n, n, 14, 721) * .6 + soft_noise(n, n, 5, 722) * .4
    c = ramp(np.clip(.34 + bumps(z, 3) + (z - .5) * .4, 0, 1), '08070C', '1C1822', '3A3240', '625664')
    ink = Ink(n, n, units=(48, 48), big=4).curve([(0, 14), (10, 20), (17, 16), (26, 26), (32, 24), (40, 34), (48, 33)], lambda t: 2.0 + 1.0 * math.sin(t * 9))
    m = ink.mask
    c = mix(c, ramp(np.clip(blur(m, 2), 0, 1), '7A1E10', 'E8602A', 'FFD27A'), np.clip(m * 1.2 + blur(m, 4) * .5, 0, 1))
    c = mix(c, one('BFE8D6', (n, n)), _spots(n, 723, 26, lambda i, x, y, r: i.oval(x, y, .26)))
    return _sheet(mix(c, one('B8AC94', (n, n)), np.clip(_veins(n, n, 724, (48, 48), 4, False, .5, 4), 0, 1) * .6), 726)


@plate
def fold_black_lake():
    n = 128
    u, v = grid(n)
    c = ramp(np.clip(soft_noise(n, n, 26, 731) * .5, 0, 1), '04090B', '0E1C20', '1E3438')
    for x, y, k in ((.3, .36, 1), (.72, .7, .8), (.76, .2, .5)):
        r = np.hypot(u - x, (v - y)) / k
        c = mix(c, one('A8CCC8', (n, n)), np.clip(np.sin(r * 95) * 2 - 1.3, 0, 1) * smooth(.24, .02, r) * .75)
    c = mix(c, one('E8F2EA', (n, n)), np.exp(-((u - .5) / .05) ** 2) * np.clip(np.sin(v * 70 + soft_noise(n, n, 9, 732) * 8) * 1.6 - .5, 0, 1) * smooth(0, .3, v) * smooth(1, .7, v) * .85)
    c = mix(c, one('3E6A50', (n, n)), _spots(n, 733, 16, lambda i, x, y, r: i.oval(x, y, 1.1, .9)))
    return _sheet(mix(c, one('EAF4E4', (n, n)), _spots(n, 734, 7, lambda i, x, y, r: i.oval(x, y, .5))), 736)


@plate
def fold_eyrie():
    n = 128
    z = soft_noise(n, n, 20, 741) * .55 + soft_noise(n, n, 7, 742) * .45
    c = ramp(np.clip(.6 + bumps(z, 4) + (z - .5) * .6, 0, 1), '56657E', '96A8C2', 'D2DEEC', 'FFFFFF')
    rock = np.clip((soft_noise(n, n, 12, 743) - .62) * 8, 0, 1)
    c = mix(c, ramp(np.clip(.4 + bumps(z, 5), 0, 1), '2E3038', '5C606C', '9AA0AC'), rock)
    c = mix(c, one('8A5A34', (n, n)), _spots(n, 744, 6, lambda i, x, y, r: i.oval(x, y, 1.5, 1.2, .55)))
    return _sheet(c, 746)


@plate
def fold_back():
    """The back of the sheet: eggshell with the veins of a leaf."""
    n = 96
    c = ramp(np.clip(.6 + (soft_noise(n, n, 9, 751) - .5) * .5, 0, 1), 'A8946E', 'DCCDA8', 'F6EED8')
    return _sheet(mix(c, one(CHESTNUT, (n, n)), np.clip(_veins(n, n, 752, (48, 48), 5, True, .7, 4), 0, 1) * .5), 753)


# what stands at its edge

def _bank(name, seed, colors, ragged=.5, seethrough=1.0):
    """A bank of fog, 96 x 32: thick at the ground, torn above."""
    def fn():
        w, h = 144, 48
        u, v = grid(w, h)
        n = soft_noise(w, h, 18, seed, True) * .6 + soft_noise(w, h, 7, seed + 1, True) * .4
        a = np.clip((v - .12 - n * ragged * 1.1) * 2.6, 0, 1) * smooth(0, .06, u) * smooth(1, .94, u)
        return picture(ramp(np.clip(.3 + n * .6 + (1 - v) * .2, 0, 1), *colors), a * .9 * seethrough)
    fn.__name__ = name
    return plate(fn)


_bank('fog_wilderness', 761, ('8E8C88', 'C6C4BE', 'F4F4F0', 'FFFFFF'))
_bank('fog_orchard', 763, ('4C6A36', '8AA658', 'D2DE9A', 'F8FADC'), seethrough=.8)
_bank('fog_underworld', 765, ('0A080E', '1E1826', '3A3046', '6A5470'))
_bank('fog_black_lake', 767, ('0E1A1C', '2E4648', '6E8E8C', 'C2D8D2'))
_bank('fog_eyrie', 769, ('8496B2', 'C2D0E2', 'F2F7FC', 'FFFFFF'))


@plate
def leaf_mass():
    """A cushion of leaves seen from the side."""
    n = 80
    im = art.Image.new('RGBA', (n, n))
    rnd = np.random.RandomState(771)
    base = [_leaf(14, 20, 772 + i, c, rib='D6E9A0', ribs=.4, veins=3) for i, c in enumerate((('16301A', '2A5528', '3E6E30', '5C9242'), GREEN[1:], ('3E6A2C', '6A9A40', 'A6CC5A', 'E0F09A')))]
    spots = sorted(((rnd.rand() ** .6, rnd.rand() * TAU, rnd.rand()) for _ in range(150)), key=lambda s: -s[0])
    for r, a, k in spots:
        x, y = n / 2 + math.cos(a) * r * n * .4, n / 2 + math.sin(a) * r * n * .36
        lit = 0 if y > n * .62 else 2 if y < n * .4 and k > .35 else 1
        p = base[lit].rotate(rnd.rand() * 360, expand=True, resample=art.Image.BICUBIC)
        im.alpha_composite(p, (int(max(0, min(n - p.width, x - p.width / 2))), int(max(0, min(n - p.height, y - p.height / 2)))))
    return im


@plate
def reeds():
    """A row of reeds, 32 x 32 units."""
    w, h = 96, 96
    ink, dark, rnd = Ink(w, h, units=(32, 32), big=4), Ink(w, h, units=(32, 32), big=4), np.random.RandomState(775)
    for i in range(22):
        x, l, b = 1 + 30 * rnd.rand(), 14 + 16 * rnd.rand(), (rnd.rand() - .5) * 7
        ink.curve([(x, 32), (x + b * .3, 32 - l * .6), (x + b, 32 - l)], lambda t: .75 * (1 - t) + .16)
        if i % 3 == 0:
            dark.line([(x + b * .8, 32 - l * .84), (x + b * 1.05, 32 - l * 1.03)], 1.3)
    m, d = ink.mask, dark.mask
    u, v = grid(w, h)
    c = ramp(np.clip(.9 - v + (soft_noise(w, h, 3, 776) - .5) * .5, 0, 1), '141E1A', '34463A', '6E8468', 'B0BE98')
    return picture(mix(c, one('4A3020', (h, w)), d), np.maximum(m, d))


@plate
def lily():
    """A water lily's leaf from above."""
    n = 40
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r, a = np.hypot(x, y), np.arctan2(y, x)
    c = ramp(np.clip(.5 + .3 * np.cos(a * 9) - r * .2 + (soft_noise(n, n, 5, 777) - .5) * .3, 0, 1), '16302A', '2E5A48', '5C8A6A', '9ABE92')
    return picture(c, ((r < .94) & (np.abs(a - 1.4) > .16)).astype(float))


@plate
def raven_wing():
    """A black wing, 24 x 14, its shoulder at the left, long feathers below."""
    w, h = 96, 56
    ink = Ink(w, h, units=(24, 14), big=4)
    for i in range(9):
        x = 3 + i * 2.4
        ink.line([(x * .8, 3 + .1 * i), (x + 1.2 + i * .25, 13.4 - .75 * abs(i - 2.5))], lambda t: 2.4 - 1.0 * t)
    ink.poly([(0, 1.6), (9, .6), (20, 2.2), (22.6, 4.4), (10, 6.6), (0, 7)])
    m = ink.mask
    gy, gx = np.gradient(blur(m, 1.2))
    return picture(ramp(np.clip(.3 + (gx + gy) * 2 + (soft_noise(w, h, 3, 778) - .5) * .4, 0, 1), '060608', '14151B', '2E3340', '5E6A80'), (m > .4).astype(float))


@plate
def grass_blade():
    w, h = 10, 56
    u, v = grid(w, h)
    x, t = np.abs(u - .5) * 2, 1 - v
    return picture(ramp(np.clip(t * .7 + .2, 0, 1), '6A5A2E', 'B8A05A', 'F0E0A0'), (x < (1 - t) ** .6 * .9).astype(float))


@plate
def pool():
    """Black water: its edge runs out in fingers, rings of light in it."""
    n = 112
    u, v = grid(n)
    a, r = np.arctan2(v - .5, u - .5), np.hypot(u - .5, v - .5) * 2
    rim = .82 + .06 * np.sin(a * 5 + 1) + .05 * np.sin(a * 11) + (soft_noise(n, n, 7, 781) - .5) * .14
    c = ramp(np.clip(.2 + soft_noise(n, n, 14, 782) * .4, 0, 1), '020506', '0B1618', '1C3234')
    c = mix(c, one('9AC4BE', (n, n)), np.clip(np.sin(r * 40 + (soft_noise(n, n, 12, 783) - .5) * 3) * 2 - 1.4, 0, 1) * .7 * smooth(.95, .3, r))
    c = mix(c, one('C2DCD4', (n, n)), np.exp(-((r - rim + .02) / .03) ** 2) * .7)
    return picture(c, np.clip((rim - r) * 16, 0, 1) * .96)


@plate
def root_ash():
    """The bark of a tree that has been dead for a hundred years."""
    return _bark(48, 96, 791, ('55534E', '8E8C86', 'C2C0B8', 'E6E4DC', 'FFFFFF'), 5)


# ------------------------------------------------------------------ the Madame: oak and mistletoe, a grave, a skin that was shed

@plate
def leaf_oak():
    """An oak leaf, its tip above: round lobes."""
    def wide(t):
        return np.clip(np.sin(np.clip(t, 0, 1) ** .62 * math.pi) ** .6 * (.72 + .28 * np.cos(t * 5.0 * TAU)), 0, 1)
    return _leaf(32, 48, 801, ('1E3A1C', '3E6A2C', '6E9A3E', 'A6C860', 'E6F0A8'), wide=wide, rib='E8F0B0', ribs=.7)


@plate
def leaf_mistletoe():
    """A leaf of mistletoe, its tip above: a thick pale tongue."""
    return _leaf(16, 40, 802, ('5A6E22', '94A83E', 'C8D468', 'F2F8B8'), wide=lambda t: np.clip(np.sin(np.clip(t, 0, 1) ** .7 * math.pi) ** .55, 0, 1) * .9, rib='F2F8B8', ribs=.4, veins=2)


@plate
def dew_drop():
    """A drop of dew that hangs, 16 x 24. White: tint it."""
    w, h = 32, 48
    u, v = grid(w, h)
    x = (u - .5) * 2
    half = np.where(v > .62, np.sqrt(np.clip(1 - ((v - .66) / .3) ** 2, 0, 1)), np.clip(v / .62, 0, 1) ** 1.6 * .98) * .8
    k = np.abs(x) / np.maximum(half, 1e-3)
    lit = .55 + .35 * smooth(.6, 1, k) + 1.0 * np.exp(-(((x + .28) / .16) ** 2 + ((v - .6) / .09) ** 2)) + .4 * np.exp(-(((x - .3) / .2) ** 2 + ((v - .84) / .05) ** 2))
    return picture(white(h, w, lit), (k <= 1) * (.55 + .4 * smooth(.5, 1, k) + .4 * np.exp(-(((x + .28) / .16) ** 2 + ((v - .6) / .09) ** 2))))


@plate
def crown_splash():
    """The crown a drop throws up, u round it, v down it. White."""
    w, h = 96, 24
    u, v = grid(w, h)
    k = np.abs((u * 8) % 1 - .5) * 2
    top = .12 + .55 * k ** 1.6
    return picture(white(h, w, .8 + .2 * k), np.clip((v - top) * 6, 0, 1) * (.4 + .5 * smooth(.5, 0, v - top)) + np.exp(-((v - top) / .06) ** 2) * .8)


@plate
def headstone():
    """The face of an old gravestone, 16 x 22: the sign of the egg worn down, a line nobody can read, moss."""
    w, h = 96, 132
    c = _stone(w, h, .62, 805, 3, .34, (32, 44), False)
    ink = Ink(w, h, units=(16, 22), big=4).curve([(8, 4), (10.4, 6), (11, 8.6), (9.8, 10.6), (8, 11.2), (6.2, 10.6), (5, 8.6), (5.6, 6), (8, 4)], .5)
    for s in (-1, 1):
        ink.curve([(8, 13), (8 + s * 3, 12.4), (8 + s * 4.6, 10), (8 + s * 4, 7.6)], lambda t: .6 * (1 - t) + .14)
    rnd = np.random.RandomState(806)
    for y in (15.4, 17.2, 19):
        x = 3.4
        while x < 12.4:
            l = .5 + rnd.rand() * 1.3
            ink.line([(x, y), (x + l, y + (rnd.rand() - .5) * .5)], .44)
            x += l + .5
    m = ink.mask
    c = mix(c, one('2A2A26', (h, w)), np.clip(m, 0, 1) * .8)
    c = mix(c, one('F4F0E0', (h, w)), np.clip(np.roll(m, (2, 1), (0, 1)) - m, 0, 1) * .5)
    u, v = grid(w, h)
    x = np.abs(u - .5) * 2
    return picture(c, ((v > .16) | (np.hypot(x, (v - .16) / .16) < 1)).astype(float))


@plate
def shed_skin():
    """A skin somebody has left: thin as paper, creased, light through it. u round, v down."""
    w, h = 96, 128
    u, v = grid(w, h)
    y, x = np.mgrid[0:h, 0:w] + .5
    cell = np.abs(np.sin((x / 6 + np.floor(y / 6) % 2 * .5) * math.pi)) * .5 + (y % 6) / 12
    crease = np.exp(-((soft_noise(w, h, 9, 811, True) - .5) / .035) ** 2)
    c = ramp(np.clip(.45 + cell * .3 + crease * .3 + (soft_noise(w, h, 14, 812, True) - .5) * .3, 0, 1), '9A8468', 'D2BE98', 'F4E8CC', 'FFFFF8')
    hole = np.clip((soft_noise(w, h, 8, 813, True) - .74) * 14, 0, 1)
    return picture(c, np.clip(.62 + crease * .35 - hole, 0, 1))


# ------------------------------------------------------------------ the nine little gods

@plate
def face_sun():
    """A round golden face asleep, 24 x 24."""
    n = 96
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r = np.hypot(x, y)
    lit = .72 - r * .28 - x * .1 - y * .12 + .16 * np.exp(-(((np.abs(x) - .42) / .2) ** 2 + ((y - .2) / .18) ** 2)) + .2 * np.exp(-((x / .09) ** 2 + ((y - .02) / .3) ** 2))
    c = ramp(np.clip(lit, 0, 1), '8A4A0E', 'D8901E', 'FFD04A', 'FFF2B0', 'FFFFFF')
    ink = Ink(n, n, units=(24, 24), big=4)
    for s in (-1, 1):
        ink.curve([(12 + s * 2.4, 10.4), (12 + s * 4.8, 11.9), (12 + s * 7.4, 10.2)], .75)
        for k in range(3):
            ink.line([(12 + s * (3.6 + 1.5 * k), 11.4 + .3 * (k == 1)), (12 + s * (3.4 + 1.9 * k), 13.0)], .4)
        ink.curve([(12 + s * 2.2, 7.6), (12 + s * 5, 6.4), (12 + s * 7.6, 7.6)], .6)
    ink.curve([(9.4, 16.8), (12, 18.2), (14.6, 16.8)], .7).curve([(11, 14.2), (12, 14.8), (13, 14.2)], .5)
    return picture(mix(c, one('8A3E0C', (n, n)), np.clip(ink.mask, 0, 1) * .9), np.clip((.97 - r) * 20, 0, 1))


@plate
def ray_gold():
    w, h = 24, 64
    u, v = grid(w, h)
    x, t = (u - .5) * 2 - .3 * np.sin(v * 5) * (1 - v), 1 - v
    half = np.clip(1 - t, 0, 1) ** .8
    return picture(ramp(np.clip(1 - t * .6 - np.abs(x) * .3 + (x < 0) * .15, 0, 1), 'B8640E', 'F0A82A', 'FFE07A', 'FFFFE8'), (np.abs(x) < half * .92).astype(float))


@plate
def bolt():
    """A stroke of lightning, 16 x 48, thin at its foot."""
    w, h = 64, 192
    pts = [(10, 0), (5.2, 13), (9.6, 14.6), (4.8, 27), (8.4, 28.4), (5.6, 47.6), (11.8, 25.6), (8.4, 24.4), (13, 12.4), (9.4, 11.2), (14, 0)]
    m = Ink(w, h, units=(16, 48), big=4).poly(pts).mask
    c = mix(ramp(blur(m, 3), '5A8AE8', 'A8D8FF'), one('FFFFFF', (h, w)), np.clip(blur(m, 2.4) * 2.2 - 1.0, 0, 1))
    return picture(c, np.clip(m + blur(m, 3) * .5, 0, 1))


@plate
def flake():
    """A crystal of snow, 32 x 32."""
    n = 128
    ink = Ink(n, n, units=(32, 32), big=4)
    for i in range(6):
        a = i * TAU / 6 + TAU / 12
        c, s = math.cos(a), math.sin(a)
        p = lambda r, o=0.0: (16 + c * r - s * o, 16 + s * r + c * o)
        ink.line([p(0), p(15)], lambda t: 1.7 - .7 * t)
        for r, l in ((5, 3.2), (8.4, 4.4), (11.6, 2.8)):
            for e in (-1, 1):
                ink.line([p(r), p(r + l * .72, e * l * .72)], lambda t: 1.15 - .5 * t)
        ink.line([p(4.2), (16 + math.cos(a + TAU / 6) * 4.2, 16 + math.sin(a + TAU / 6) * 4.2)], 1.0)
    m = ink.mask
    gy, gx = np.gradient(blur(m, 1))
    return picture(ramp(np.clip(.62 + (gx + gy) * 2, 0, 1), *ICE), np.clip(m * 1.3, 0, 1))


@plate
def face_moon():
    """A sleeping face in profile that fits into the bow of a crescent, 24 x 32: seen as a whole crescent, its horns to the right."""
    w, h = 96, 128
    u, v = grid(w, h)
    X, Y = u * 24, v * 32
    big = np.hypot((X - 15) / 14.4, (Y - 16) / 15.4)
    small = np.hypot((X - 22.4) / 12.6, (Y - 15.6) / 12.4)
    nose = np.hypot((X - 11.6) / 2.6, (Y - 17.2) / 1.7) < 1
    lip = (np.hypot((X - 10.8) / 1.7, (Y - 20.6) / .9) < 1) | (np.hypot((X - 10.8) / 1.6, (Y - 22.3) / .85) < 1)
    m = ((big < 1) & (small > 1)) | (nose & (big < 1)) | (lip & (big < 1))
    lit = .8 - big * .32 + (soft_noise(w, h, 9, 821) - .5) * .2 + np.exp(-((small - 1.02) / .05) ** 2) * .25
    c = ramp(np.clip(lit, 0, 1), '3A3A78', '7A7AC0', 'BEBEEE', 'F0F0FF', 'FFFFFF')
    ink = Ink(w, h, units=(24, 32), big=4).curve([(4.8, 13.6), (7.0, 14.9), (9.4, 13.8)], .7)
    for k in range(3):
        ink.line([(5.6 + 1.5 * k, 14.4), (5.3 + 1.7 * k, 16.0)], .4)
    ink.curve([(4.2, 11.0), (6.4, 9.8), (9.0, 10.8)], .5).line([(8.6, 21.4), (10.6, 21.4)], .4)
    return picture(mix(c, one('2E2E66', (h, w)), np.clip(ink.mask, 0, 1) * .9), blur(m.astype(float), .5))


@plate
def face_skull():
    """The front of a small skull carved of bone, 16 x 18: green lights in its eyes, a flower cut into its brow."""
    w, h = 96, 108
    u, v = grid(w, h)
    m = Ink(w, h, units=(16, 18), big=4).blob([(8, .4), (13, 1.8), (15.4, 6), (14.6, 10), (12.2, 12.2), (11.8, 16.4), (8, 17.6), (4.2, 16.4), (3.8, 12.2), (1.4, 10), (.6, 6), (3, 1.8)]).mask
    x, y = u * 16 - 8, v * 18
    lit = .72 + bumps(blur(m, 5), 4) - .02 * np.abs(x) + (soft_noise(w, h, 7, 825) - .5) * .2
    c = ramp(np.clip(lit, 0, 1), '4E4636', '9A8E70', 'D8CCA8', 'FBF6E2')
    eye = np.clip(1.3 - np.hypot((np.abs(x) - 3.2) / 2.1, (y - 8.4) / 2.0) ** 2, 0, 1)
    c = mix(c, one('12100C', (h, w)), np.clip(eye * 3, 0, 1))
    c = mix(c, ramp(np.clip(eye, 0, 1), '2E6A2A', 'C8FF7A'), np.clip(1.3 - np.hypot((np.abs(x) - 3.2) / .8, (y - 8.5) / .8) ** 2, 0, 1))
    ink = Ink(w, h, units=(16, 18), big=4).poly([(8, 10.4), (9.2, 12.6), (6.8, 12.6)])
    for k in range(6):
        ink.line([(5.2 + 1.12 * k, 14.0), (5.2 + 1.12 * k, 16.4)], .34)
    ink.line([(4.6, 14.9), (11.4, 14.9)], .3)
    for k in range(5):
        a = k * TAU / 5
        ink.oval(8 + math.cos(a) * 1.3, 4.2 + math.sin(a) * 1.3, .7)
    return picture(mix(c, one('2A2418', (h, w)), np.clip(ink.mask, 0, 1) * .85), m)


@plate
def eye_mind():
    """A wide eye with a spiral for an iris, 32 x 24."""
    w, h = 128, 96
    u, v = grid(w, h)
    x, y = (u - .5) * 2, (v - .5) * 2 * 1.0
    lens = np.abs(y) / np.maximum(.92 * (1 - np.abs(x) ** 2.1) ** .85, 1e-3)
    r, a = np.hypot(x * 1.34, y), np.arctan2(y, x * 1.34)
    sp = np.clip(np.sin(a * 1 + r * 21) * 2.4, 0, 1)
    c = ramp(np.clip(1 - np.abs(x) * .35 - smooth(.2, -1, y) * .3, 0, 1), '8A80A8', 'DAD4EA', 'FFFFFF')
    iris = ramp(np.clip(.25 + sp * .7, 0, 1), '2E1A5A', '6E4AB8', 'C8A8FF')
    c = mix(c, iris, np.clip((.72 - r) * 12, 0, 1))
    c = mix(c, one('140A2A', (h, w)), np.clip((.09 - r) * 20, 0, 1))
    c = mix(c, one('FFFFFF', (h, w)), np.clip((1 - np.hypot((x + .2) / .09, (y + .3) / .12)) * 5, 0, 1))
    c = mix(c, one('3A2A60', (h, w)), smooth(.86, 1, lens))
    return picture(c, (lens <= 1).astype(float))


@plate
def night_door():
    """What is behind the little door: stars, a stair of light, 16 x 28."""
    w, h = 64, 112
    u, v = grid(w, h)
    c = _space(w, h, 831, 20, False, 1.2)
    c = mix(c, one('E8E4FF', (h, w)), np.clip(np.exp(-((np.abs(u - .5) - .06 - .3 * smooth(.55, 1, v)) / .03) ** 2) * (v > .5) + (v > .55) * (np.sin(v * 70) > .7) * (np.abs(u - .5) < .06 + .3 * smooth(.55, 1, v)), 0, 1) * .8)
    x = np.abs(u - .5) * 2
    return picture(c, ((v > .28) | (np.hypot(x, (v - .28) / .28) < 1)).astype(float))


@plate
def tear_mask():
    """A pale mask that weeps, 24 x 30: eyes shut, two streams of light down its cheeks."""
    w, h = 120, 150
    u, v = grid(w, h)
    m = Ink(w, h, units=(24, 30), big=4).blob([(12, .6), (19.4, 3), (22.8, 10), (21, 19), (16, 27), (12, 29.4), (8, 27), (3, 19), (1.2, 10), (4.6, 3)]).mask
    x, y = u * 24 - 12, v * 30
    lit = .78 + bumps(blur(m, 7), 6) + .16 * np.exp(-((x / 1.0) ** 2 + ((y - 14) / 4) ** 2)) - .12 * np.exp(-(((np.abs(x) - 5) / 3) ** 2 + ((y - 11.6) / 1.8) ** 2)) + (soft_noise(w, h, 9, 835) - .5) * .1
    c = ramp(np.clip(lit, 0, 1), '4A3E70', '8E84B8', 'D2CCE8', 'F8F6FF', 'FFFFFF')
    ink = Ink(w, h, units=(24, 30), big=4)
    for s in (-1, 1):
        ink.curve([(12 + s * 2.4, 11.8), (12 + s * 5.4, 13.6), (12 + s * 8.4, 11.2)], .75).curve([(12 + s * 2.2, 8.2), (12 + s * 5, 6.4), (12 + s * 8.4, 8.6)], .7)
        for k in range(4):
            ink.line([(12 + s * (3.4 + 1.4 * k), 12.7 + .4 * (k in (1, 2))), (12 + s * (3.4 + 1.6 * k), 14.4)], .36)
    ink.curve([(9, 23.4), (12, 21.8), (15, 23.4)], .8)
    c = mix(c, one('2E2250', (h, w)), np.clip(ink.mask, 0, 1) * .9)
    t = Ink(w, h, units=(24, 30), big=4)
    for s in (-1, 1):
        t.curve([(12 + s * 5.4, 13.8), (12 + s * 6.0, 19), (12 + s * 4.8, 27)], lambda k: .9 + 1.0 * k)
    c = mix(c, one('A8E0FF', (h, w)), np.clip(t.mask * 1.1, 0, 1) * .85)
    return picture(c, m)


@plate
def clock_face():
    """Rings of a wheel of fate, 48 x 48: spokes of light, twelve marks. White."""
    n = 160
    ink = Ink(n, n, units=(48, 48), big=4)
    for r, k in ((23, .6), (20.4, .3), (13, .5), (5, .6)):
        ink.oval(24, 24, r, r, width=k)
    for i in range(12):
        a = i * TAU / 12
        p = lambda r, o=0: (24 + math.cos(a + o) * r, 24 + math.sin(a + o) * r)
        ink.line([p(20.4), p(23)], 1.0 if i % 3 == 0 else .5).line([p(5), p(13)], .34)
        ink.poly([p(13.4), p(16, .07), p(19.6), p(16, -.07)])
        art.letter(ink, i, *p(17.4, TAU / 24), .28, .9, math.degrees(a) + 90)
    m = ink.mask
    return picture(white(n, n), np.clip(m * 1.1 + blur(m, 2) * .4, 0, 1))


@plate
def veil_night():
    """A curtain of night that falls from the sky, u round, v down: stars in it, ragged below."""
    w, h = 160, 96
    u, v = grid(w, h)
    c = _space(w, h, 841, 80, True, .9)
    fold = .5 + .5 * np.sin(u * 14 * TAU + (long_noise(w, h, 14, 844, 4) - .5) * 6)
    c = c * (.6 + .5 * fold)[..., None]
    return picture(c, np.clip((1.1 - v - .4 * soft_noise(w, h, 12, 845, True)) * 4, 0, 1) * smooth(-.02, .16, v) * .92)


@plate
def frost():
    """Frost on the ground: ferns of ice that grow outward from the middle, 64 x 64."""
    n = 160
    ink, rnd = Ink(n, n, units=(64, 64), big=4), np.random.RandomState(846)
    for i in range(14):
        a, l = i * TAU / 14 + rnd.rand() * .2, 20 + 10 * rnd.rand()
        pts = [(32 + math.cos(a + .02 * k * (i % 3 - 1)) * l * k / 6, 32 + math.sin(a + .02 * k * (i % 3 - 1)) * l * k / 6) for k in range(7)]
        ink.line(pts, lambda t: .8 * (1 - t) + .16)
        for k in range(1, 7):
            for s in (-1, 1):
                b = a + s * .8
                q = 4.4 * (1 - k / 8)
                ink.line([pts[k], (pts[k][0] + math.cos(b) * q, pts[k][1] + math.sin(b) * q)], .3)
    m = ink.mask
    u, v = grid(n)
    r = np.hypot(u - .5, v - .5) * 2
    return picture(ramp(np.clip(m + .4, 0, 1), *ICE[1:]), np.clip(m * 1.2 + smooth(1, .2, r) * .3 * soft_noise(n, n, 8, 847), 0, 1) * smooth(1, .9, r))


@moving(2, 8)
def sun_fire():
    """The fire of noon, its foot below: white within, gold, red where it ends."""
    w, h, out = 40, 60, []
    for p in range(8):
        c, a = _tongues(w, h, 851, p, 8, ('FFFFF0', 'FFF6BC', 'FFE07A', 'FFB83A', 'F0801E', 'B8400E'))
        out.append(np.asarray(picture(c, a * .95)))
    return art.Image.fromarray(np.concatenate(out), 'RGBA')


@plate
def corona():
    """Rays round a sun, seen from the front, empty in the middle, 96 x 96."""
    n = 256
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r, a = np.hypot(x, y), np.arctan2(y, x)
    long = .62 + .2 * np.cos(a * 12) ** 8 + .14 * np.cos(a * 24 + .4) ** 6
    lit = np.clip(1 - (r - .3) / np.maximum(long - .3, .05), 0, 1) ** 1.3 * smooth(.2, .32, r)
    beam = .55 + .45 * np.cos(a * 12) ** 4 + .25 * np.cos(a * 30) ** 8
    return picture(ramp(np.clip(lit * 1.1, 0, 1), *GOLD[1:], 'FFFFFF'), np.clip(lit * beam * 1.15, 0, 1))


@plate
def blade_war():
    """A broad blade, its point above, 14 x 72: letters of fire run up its groove."""
    w, h = 56, 288
    u, v = grid(w, h)
    x, t = (u - .5) * 2, 1 - v
    half = np.minimum(.9 - .12 * np.sin(np.clip(t / .85, 0, 1) * math.pi), np.clip((1 - t) / .13, 0, 1) ** .75 * .9)
    c = ramp(np.clip(.52 - np.sign(x) * .16 + (np.abs(x) > half - .2) * .3 + (long_noise(w, h, 5, 861, 8, False) - .5) * .25, 0, 1), '2E3238', '6A727C', 'B4BCC4', 'F6F8FA')
    ink = Ink(w, h, units=(14, 72), big=4)
    for i in range(9):
        art.letter(ink, i + 3, 7, 66 - i * 5.6, .8, .9, 0)
    m = ink.mask
    c = mix(c, one('5A1A0E', (h, w)), np.clip(np.exp(-(x / .3) ** 4) * (t < .86) * .75, 0, 1))
    c = mix(c, ramp(np.clip(blur(m, 1), 0, 1), 'F0601E', 'FFE08A', 'FFFFFF'), np.clip(m * 1.3, 0, 1))
    return picture(c, (np.abs(x) < half).astype(float))


@plate
def husk_face():
    """The front of a shed hood: folds that run together where a face was, 16 x 16."""
    n = 80
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r = np.hypot(x * 1.1, y)
    fold = np.sin(r * 16 + soft_noise(n, n, 12, 871) * 6 + np.arctan2(y, x) * 2)
    c = ramp(np.clip(.6 + .3 * fold - .5 * np.exp(-(r / .3) ** 2), 0, 1), '6E5A44', 'A88E6A', 'E6D4AE', 'FFFFF0')
    return picture(c, np.ones((n, n)) * .9)


@plate
def swaddle():
    """Straw and cloth wound round and round a small figure of twigs. u round, v down."""
    w, h = 64, 64
    u, v = grid(w, h)
    q = np.mod(v * 7 + u * 1.0 + (soft_noise(w, h, 9, 875, True) - .5) * .5, 1)
    c = ramp(np.clip(.35 + .5 * np.sin(q * math.pi) + (soft_noise(w, h, 3, 876, True) - .5) * .4, 0, 1), '4A2A18', '8E5E38', 'CFA874', 'F1E6CF')
    return picture(c, np.ones((h, w)))


@plate
def bolt_glow():
    """The glow along a stroke of lightning: v along it."""
    w, h = 48, 32
    u, v = grid(w, h)
    x = np.abs(u - .5) * 2
    k = np.exp(-(x / .34) ** 2)
    return picture(ramp(k, '4A78E8', '9ACBFF', 'FFFFFF'), k * .75 * smooth(1, .75, x))


@plate
def tear_run():
    """Light that runs down and gathers to a drop, 8 x 40."""
    w, h = 32, 160
    u, v = grid(w, h)
    x = np.abs(u - .5 + .06 * np.sin(v * 9)) * 2
    half = .22 + .16 * v + .5 * np.exp(-((v - .9) / .07) ** 2) + .12 * np.sin(v * 21) * (1 - v)
    k = x / half
    lit = .45 + .5 * np.exp(-((u - .42) / .06) ** 2) + .3 * smooth(.6, 1, k)
    return picture(ramp(np.clip(lit, 0, 1), '6E9AE0', 'A8E0FF', 'FFFFFF'), (k < 1) * (.6 + .35 * smooth(.5, 1, k)) * smooth(0, .15, v))


@plate
def grave_glow():
    """The light in an open grave: cold green, roots across it, 18 x 30."""
    w, h = 72, 120
    u, v = grid(w, h)
    r = np.hypot((u - .5) * 2, (v - .5) * 2)
    k = np.clip(1.15 - r, 0, 1) * (.75 + .5 * (soft_noise(w, h, 9, 881) - .5))
    ink = Ink(w, h, units=(18, 30), big=4)
    rnd = np.random.RandomState(882)
    for i in range(9):
        y = 2 + 3.2 * i
        ink.curve([(0, y), (5, y + rnd.rand() * 4 - 2), (12, y + rnd.rand() * 5 - 2.5), (18, y + rnd.rand() * 4 - 2)], .55)
    c = ramp(np.clip(k * 1.2, 0, 1), '050B08', '1C4A34', '5EB07A', 'D9EE7A', 'FFFFE4')
    return picture(mix(c, one('0A0F0A', (h, w)), np.clip(ink.mask, 0, 1) * .8), smooth(1.42, 1.0, r))


@plate
def smoke_whirl():
    """Black smoke that turns round a hollow, once round: slanting rags, holes between them, torn above and below."""
    w, h = 192, 96
    u, v = grid(w, h)
    y, x = np.mgrid[0:h, 0:w]
    long = long_noise(w, h, 11, 885, 3.2)
    slant = lambda a, k: a[y, (x + (y * k).astype(int)) % w]
    a, b = slant(long, 1.5), slant(long_noise(w, h, 5, 886, 4), 1.5)
    k = a * .7 + b * .3
    c = ramp(np.clip((k - .3) * 1.7, 0, 1), *SMOKE)
    return picture(c, np.clip((k - .43) * 7, 0, .93) * smooth(0, .2, v) * smooth(1, .9, v))


@plate
def petal_white():
    """A petal of light, its tip above. White: tint it."""
    w, h = 40, 72
    u, v = grid(w, h)
    x, t = np.abs(u - .5) * 2, 1 - v
    half = np.sin(np.clip(t * .94 + .05, 0, 1) ** .8 * math.pi) ** .8 * .92
    k = x / np.maximum(half, .02)
    return picture(white(h, w, .8 + .2 * k), np.clip((1 - k) * 12, 0, 1) * (.4 + .5 * smooth(.4, 1, k) + .25 * np.cos(x * 14) ** 6))


@plate
def tear_mask_in():
    """The inside of the mask: dark, hollow, the same outline."""
    a = np.asarray(kit_plate('tear_mask')).astype(float)
    h, w = a.shape[:2]
    return picture(ramp(np.clip(.4 + (soft_noise(w, h, 9, 891) - .5) * .5, 0, 1), '15131E', '35304A', '5E5678'), a[..., 3] / 255.)


@plate
def thunder():
    """The belly of a thunder cloud, round a ring, from its inner edge to its outer: swellings, light deep in it, torn at both edges."""
    w, h = 256, 72
    u, v = grid(w, h)
    k = soft_noise(w, h, 17, 895, True) * .55 + soft_noise(w, h, 7, 896, True) * .3 + soft_noise(w, h, 3, 897, True) * .15
    lit = .3 + (k - .5) * 1.1 + bumps(k, 5)
    c = ramp(np.clip(lit, 0, 1), '0E1018', '232836', '465068', '7C8AA8', 'C2CCDC')
    vein = np.exp(-((soft_noise(w, h, 13, 898, True) - .5) / .02) ** 2) * np.clip((soft_noise(w, h, 30, 899, True) - .5) * 6, 0, 1)
    c = mix(c, one('CFE4FF', (h, w)), np.clip(vein, 0, 1) * .9)
    return picture(c, np.clip((k - .5 + 2.4 * np.minimum(v, 1 - v) ** .7) * 5, 0, 1))
