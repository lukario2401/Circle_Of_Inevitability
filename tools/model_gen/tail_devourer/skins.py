"""What the beasts and forms of keys 5 and 6 are painted with (shelf 'higher'): scales with thunder lines hidden in them, shark skin, black fur,
pale skin where eyes should be, liquid. Colours and helpers: textures.py.

A head is laid open like this: u from its left lip (0, +X) over the crown (.5) to its right one (1), v from the neck (0) to the snout (1).
A neck, a tail: u once round it (0 = under it, .5 = its back), v along it.
"""
import math

import numpy as np

from kit import art, material, moving, plate
from textures import BONE, COPPER, VOID, WINE, Ink, blur, grid, mix, oil, picture, ramp, sheen, smooth, soft_noise, solid, noise, thunder, V, U


def both(ink, draw, middle):
    """draw(x) with x -> the place on either side of the middle line."""
    for side in (-1, 1):
        draw(lambda x, s=side: middle + s * x, side)
    return ink


# ------------------------------------------------------------------ patterns

def scaled(w, h, size, seed=0, tall=1.25, sharp=1.0):
    """Overlapping scales, their tips down (+v): (light 0..1, height of each, a number of its own for each). Closes sideways when w / size is even."""
    y, x = np.mgrid[0:h, 0:w] + .5
    row_h = size * tall / 2
    best, own = np.full((h, w), -9.0), np.zeros((h, w))
    rnd = np.random.RandomState(seed).rand(97)
    base = np.floor(y / row_h)
    for k in (1, 0, -1):                                               # the row above lies over the one below it
        row = base - k
        shift = np.where(row % 2 == 0, 0, .5)
        col = np.floor(x / size + shift)
        cx, cy = (col - shift + .5) * size, row * row_h
        dx, dy = (x - cx) / (size * .56), (y - cy) / (size * tall)
        d = np.abs(dx) ** (2.0 / sharp) + np.clip(dy, 0, 9) ** 2.2
        inside = (d < 1) & (dy > -.02)
        light = .5 + .32 * dy - .22 * dx + .25 * np.exp(-((dx + .3) / .2) ** 2) * (1 - dy) - .5 * smooth(.72, 1, d)
        many = max(2, round(w / size))
        n = rnd[(np.mod(col, many) * 13 + row * 7).astype(int) % 97]
        take = inside & (best < k)                                     # upper rows win
        best = np.where(inside & (k > best), k, best)
        own = np.where(take, n, own)
        if k == 1:
            out = np.where(inside, light, 0.0)
            done = inside
        else:
            out = np.where(inside & ~done, light - .06, out)
            done = done | inside
    return np.clip(out, 0, 1), done, own


def lines(w, h, units, spots, width=.4):
    """Thunder lines at (x, y, k, turns, left) as a mask."""
    ink = Ink(w, h, units=units, big=4)
    for x, y, k, n, left in spots:
        thunder(ink, x, y, k, n, left=left, width=width)
    return ink


def worn_metal(w, h, m, seed, *colors):
    z = blur(m, .7)
    gy, gx = np.gradient(z)
    return ramp(.5 + (gx + gy) * 1.6 + (soft_noise(w, h, 5, seed) - .5) * .5, *(colors or ('5A2E18', 'A86434', 'E0A062', 'FFE2B0')))


def creases(w, h, seed, scale=5, k=1.0):
    n = soft_noise(w, h, scale, seed)
    return np.exp(-((n - .5) / .045) ** 2) * k


# ------------------------------------------------------------------ scales: necks, tails, serpents

def scale_skin(w, h, size, seed, dark, light, belly=None, lines_=None, metal_=None, tall=1.25, shown=1.0):
    """shown: how much one sees of the thunder lines. dark, light: ramps of the lower and upper scales; belly: ramp of the broad plates where u is near 0 or 1."""
    lit, there, own = scaled(w, h, size, seed, tall)
    u, v = grid(w, h)
    c = ramp(lit * .8 + own * .18 + (soft_noise(w, h, 14, seed + 1) - .5) * .35, *dark)
    c = mix(c, ramp(lit * .85 + own * .15, *light), np.clip((soft_noise(w, h, 18, seed + 2, True) - .45) * 2.2, 0, .8))
    if lines_ is not None:
        m = lines_.mask
        c = mix(c, worn_metal(w, h, m, seed + 5, *(metal_ or ())), np.clip(m * 1.3, 0, 1) * (.35 + .5 * lit) * shown)
    if belly is not None:
        n = np.minimum(u, 1 - u)
        rows = (v * h / (size * 1.15)) % 1
        plate_ = .35 + .5 * (1 - rows) + .1 * np.sin(n * 40) - .5 * smooth(.86, 1, rows)
        k = smooth(.17, .135, n + .012 * np.sin(v * h / (size * 1.15) * math.tau))
        c = mix(c, ramp(plate_, *belly), k)
        c = c * (1 - .45 * np.exp(-((n - .155) / .014) ** 2))[..., None]
    return c


HYDRA_DARK, HYDRA_LIGHT, BELLY = ('0B0609', '1D0F19', '3A1D2C', '6C3A48'), ('120A14', '2C1626', '5A2A3E', 'A05E64'), ('4A3230', '8C6A58', 'C9AE90', 'F2E4CC')


def _neck_lines(w, h, units=(24, 64)):
    ink = Ink(w, h, units=units, big=4)
    for k in range(8):                                                 # a chain of thunder lines down the back, small ones beside it
        y = 4 + k * 8
        thunder(ink, 12, y, 1.05, 2, left=bool(k % 2), width=.55)
        for s in (-1, 1):
            thunder(ink, 12 + s * 5.0, y + 4, .62, 2, left=s > 0, width=.42)
            ink.curve([(12 + s * 1.9, y + 2.4), (12 + s * 3.0, y + 3.0), (12 + s * 3.4, y + 4.0)], .36)
    return ink


@plate
def neck_scales():
    """Once round a neck: belly plates below (u 0 and 1), scales, a chain of thunder lines along its back that one only sees close by."""
    w, h = 96, 256
    return picture(scale_skin(w, h, 6, 401, HYDRA_DARK, HYDRA_LIGHT, BELLY, _neck_lines(w, h), shown=.62), np.ones((h, w)))


@plate
def neck_pattern():
    """Only the thunder lines, as light: the pattern comes to the surface. White."""
    w, h = 96, 256
    m = _neck_lines(w, h).mask
    halo = blur(m, 2.2)
    return picture(np.full((h, w, 3), 255.), np.clip(m * .95 + halo * .55, 0, 1))


@plate
def scale_dark():
    w = h = 48
    return picture(scale_skin(w, h, 6, 405, HYDRA_DARK, HYDRA_LIGHT), np.ones((h, w)))


@plate
def spine():
    """A dorsal spine: dark at its root, bone at its tip; the outline of a tooth."""
    from textures import _tooth
    return _tooth(16, 40, 411, '1A0D14', '3E2028', '8A5A50', 'E6CDAE', stain=1.0, root='140B12')


# ------------------------------------------------------------------ heads

def _face(w, h):
    u, v = grid(w, h)
    return u, v, np.minimum(u, 1 - u) * 2                              # 0 at the lip .. 1 on the crown


@plate
def serpent_hide():
    w, h = 112, 112
    u, v, n = _face(w, h)
    ink = Ink(w, h, units=(28, 28), big=4)
    for s in (-1, 1):                                                   # the mask in its crown, as spectacles a cobra wears
        thunder(ink, 14 + s * 4.0, 9.0, 1.15, 2, left=s > 0, width=.5)
        ink.curve([(14 + s * 1.2, 2), (14 + s * 1.7, 6), (14 + s * 1.2, 12), (14 + s * 2.0, 17), (14 + s * .8, 22)], .42)
        thunder(ink, 14 + s * 7.2, 4.0, .7, 2, left=s < 0, width=.4)
    c = scale_skin(w, h, 7, 421, ('0A070B', '181018', '38202E', '6E4450'), ('140C14', '2E1A28', '64384A', 'B0767A'), lines_=ink)
    rows = (v * 13) % 1                                                # broad pale scales along the lip
    lip_ = ramp(.45 + .4 * np.sin(rows * math.pi) - .55 * smooth(.88, 1, rows) + n * 1.2, '3A1822', '7A4246', 'C09A86', 'F0DCC4')
    c = mix(c, lip_, smooth(.155, .13, n))
    c = c * (1 - .6 * np.exp(-((n - .15) / .018) ** 2))[..., None]
    for x, y, r in ((.32, .60, .034), (.42, .925, .026)):               # the pit that feels warmth, the nostril
        d = np.hypot((n - x) * 1.4, v - y) / r
        c = mix(c, np.zeros_like(c) + (8, 4, 6), smooth(1.15, .7, d))
        c = mix(c, np.zeros_like(c) + (150, 92, 88), np.exp(-((d - 1.3) / .22) ** 2) * .5)
    return picture(c, np.ones((h, w)))


@plate
def serpent_under():
    w, h = 80, 96
    u, v, n = _face(w, h)
    lit, _, own = scaled(w, h, 8, 431)
    c = ramp(lit * .7 + .25 + own * .15, *BELLY)
    c = mix(ramp(lit, '2A141E', '5A2E3A', '9A6660'), c, smooth(.1, .42, n))
    return picture(c * (1 - .5 * np.exp(-((n - .99) / .05) ** 2))[..., None], np.ones((h, w)))


@plate
def hood():
    """One side of a cobra's hood, u from the neck out to its edge, v downwards: an eye of thunder lines in it."""
    w, h = 64, 96
    u, v = grid(w, h)
    ink = Ink(w, h, units=(16, 24), big=4)
    thunder(ink, 8.0, 9.5, 1.5, 2, width=.8)
    ink.curve([(2, 4), (6, 3.4), (12, 5.4), (14, 10), (12, 16), (7, 20), (2, 21.6)], .7)
    c = scale_skin(w, h, 7, 441, HYDRA_DARK, HYDRA_LIGHT, lines_=ink)
    rib_ = .5 + .5 * np.sin(v * 44 + u * 2)
    return picture(c * (.8 + .25 * rib_)[..., None], (u < .5 + .5 * np.sqrt(np.clip(np.sin(np.clip(v * 1.02, 0, 1) * math.pi), 0, 1))).astype(float))


@plate
def hood_in():
    w, h = 64, 96
    u, v = grid(w, h)
    rib_ = (v * 15) % 1
    c = ramp(.35 + .45 * np.sin(rib_ * math.pi) - .3 * u, *BELLY)
    c = mix(c, np.zeros_like(c) + (60, 24, 34), smooth(.5, 1, u) * .7)
    return picture(c, (u > .5 - .5 * np.sqrt(np.clip(np.sin(np.clip(v * 1.02, 0, 1) * math.pi), 0, 1))).astype(float))


@plate
def eye_slit():
    """An eye for the code to tint: white hot in its middle, a slit for a pupil. Seen from the front, its inner corner at its right."""
    w, h = 40, 24
    u, v = grid(w, h)
    x, y = (u - .5) * 2, (v - .5) * 2
    d = np.where(y < 0, -y / np.maximum(.86 * (1 - np.abs(x) ** 1.8) - .2 * x, 1e-3), y / np.maximum(.66 * (1 - np.abs(x) ** 2.2) + .1 * x, 1e-3))
    c = ramp(smooth(1, .15, d) * .85 + .2, '6A6A6A', 'C8C8C8', 'FFFFFF', 'FFFFFF')
    c = mix(c, np.zeros_like(c) + 6, np.clip(np.exp(-(x / .12) ** 2) * 1.35 * (d < .95), 0, 1))
    return picture(c, np.clip((1.02 - d) * 5, 0, 1))


@plate
def eye_round():
    """A round dead eye with a ring of light in it. White."""
    n = 24
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r = np.hypot(x, y)
    c = ramp(np.exp(-((r - .66) / .2) ** 2) * 1.0, '101010', '707070', 'FFFFFF')
    c = mix(c, np.full(c.shape, 255.), smooth(1.1, .5, np.hypot((x + .28) / .2, (y + .3) / .2)))
    return picture(c, np.clip((1 - r) * 7, 0, 1))


@plate
def eye_shine():
    """The light an eye throws round itself. White."""
    n = 24
    u, v = grid(n)
    r = np.hypot((u - .5) * 2, (v - .5) * 2)
    return picture(np.full((n, n, 3), 255.), np.clip((1 - r), 0, 1) ** 2 * .75)


# --- shark

SHARK = ('10151E', '263342', '43566A', '76899A')


def shark_skin(w, h, seed, pale=None):
    """Slate above, bone below ('pale' 0..1), rough as sandpaper, old scars in it."""
    u, v = grid(w, h)
    rough = soft_noise(w, h, 1.2, seed) * .28 + soft_noise(w, h, 4, seed + 1) * .3 + soft_noise(w, h, 15, seed + 2, True) * .45
    c = ramp(rough, *SHARK)
    ink = Ink(w, h, units=(w, h), big=4)
    rnd = np.random.RandomState(seed)
    for _ in range(max(3, w * h // 1500)):
        x, y, a, l = rnd.rand() * w, rnd.rand() * h, rnd.rand() * 1.2 + .9, 3 + rnd.rand() * 9
        for k in range(rnd.randint(1, 4)):
            ink.line([(x + k * 2.2, y), (x + k * 2.2 + l * math.cos(a), y + l * math.sin(a))], .7)
    c = mix(c, np.zeros_like(c) + (168, 172, 176), ink.mask * .55)
    if pale is not None:
        c = mix(c, ramp(rough * .7 + .2, '8E8A80', 'C6C0B0', BONE), pale)
    return c


@plate
def shark_hide():
    """The head: v .0 to .42 are its gills."""
    w, h = 112, 144
    u, v, n = _face(w, h)
    edge = .30 + .07 * soft_noise(w, h, 9, 451) + .05 * np.sin(v * 17)
    c = shark_skin(w, h, 452, smooth(edge + .05, edge - .04, n))
    for k in range(5):                                                 # five gill slits, wine red within
        at = .05 + k * .066
        d = (v - at - .035 * np.sin(n * 3.0 + .3)) / .011
        on = smooth(.12, .2, n) * smooth(.74 - k * .03, .64 - k * .03, n)
        c = mix(c, np.zeros_like(c) + (26, 6, 14), np.exp(-d ** 2) * on)
        c = mix(c, np.zeros_like(c) + (150, 48, 66), np.exp(-((d - 1.35) / .6) ** 2) * on * .75)
    d = np.hypot((n - .5) * 1.1, v - .9) / .02
    c = mix(c, np.zeros_like(c) + (8, 8, 12), smooth(1.2, .7, d))
    dots = (soft_noise(w, h, 2.0, 455) > .7) * smooth(.7, .95, v) * smooth(.3, .45, n)     # what feels for a heart beating
    return picture(mix(c, np.zeros_like(c) + (14, 16, 22), dots * .6), np.ones((h, w)))


@plate
def shark_under():
    w, h = 80, 112
    u, v, n = _face(w, h)
    return picture(shark_skin(w, h, 456, .55 + .45 * smooth(.0, .3, n)), np.ones((h, w)))


@plate
def shark_palate():
    """Under the snout pale skin, then the mouth: dark, ridged."""
    w, h = 96, 128
    u, v, n = _face(w, h)
    ridge = .5 + .5 * np.sin(v * 70 + (soft_noise(w, h, 16, 457) - .5) * 3)
    c = ramp(ridge * .3 + soft_noise(w, h, 5, 458) * .3 + v * .3, '080406', '1E0B12', '4C1C28', '7A3A42')
    return picture(mix(c, shark_skin(w, h, 459, np.ones((h, w))), smooth(.70, .74, v)), np.ones((h, w)))


@plate
def shark_fin():
    """A fin, its tip up, its front at the left (u 0), ragged behind."""
    w, h = 64, 64
    u, v = grid(w, h)
    y = 1 - v
    front, back = .04 + .56 * y ** 1.25, .98 - .30 * y ** .55 - .07 * np.abs(np.sin(y * 9)) * smooth(0, .3, y) + .22 * smooth(.35, 0, y) * 0
    rays = .5 + .5 * np.sin((u - y * .5) * 46)
    c = shark_skin(w, h, 461) * (.78 + .28 * rays)[..., None]
    c = mix(c, np.zeros_like(c) + (20, 24, 34), smooth(.6, 1, y) * .5)
    c = mix(c, np.zeros_like(c) + (150, 160, 170), np.exp(-((u - front) / .03) ** 2) * .4)
    return picture(c, ((u > front) & (u < back)).astype(float) * (y < .97))


@plate
def shark_tooth():
    """A triangle with a saw's edge."""
    w, h = 24, 32
    u, v = grid(w, h)
    y = 1 - v
    half = .5 * (1 - y) ** .9
    saw = .03 * (np.floor(v * 32) % 2)
    x = (u - .5) / np.maximum(half, 1e-3)
    t = .6 - x * .18 + np.exp(-((x + .3) / .2) ** 2) * .25 - smooth(.7, 1, v) * .3
    c = mix(ramp(t, '7E725E', 'C8BCA4', BONE, 'FFFFFF'), np.zeros_like(ramp(t, BONE, BONE)) + (110, 50, 60), smooth(.86, 1.02, v) * .8)
    return picture(c, (np.abs(u - .5) <= half + .02 - saw).astype(float))


# --- wolf

FUR = ('050508', '14151C', '2B2D3A', '5A6074')


def fur(w, h, seed, flow=None, *colors):
    """Hair combed toward +v; flow: how far each spot is combed sideways."""
    u, v = grid(w, h)
    x = u + (flow if flow is not None else 0)
    long = np.zeros((h, w))
    for k, (s, a) in enumerate(((150, .45), (70, .35), (28, .3))):
        t = soft_noise(w * 2, h, max(1.2, w / s * 1.6), seed + k)
        idx = np.clip((np.mod(x + .06 * np.sin(v * 9 + k), 1) * (w * 2 - 1)).astype(int), 0, w * 2 - 1)
        smear = blur(t[np.arange(h)[:, None] // 7 * 7 % h, idx], .5)
        long += a * smear
    tips = .5 + .5 * np.sin(v * h / 7 * math.tau + soft_noise(w, h, 3, seed + 9) * 9)
    return ramp(long * .85 + tips * .18 - .08, *(colors or FUR))


@plate
def wolf_hide():
    w, h = 112, 112
    u, v, n = _face(w, h)
    c = fur(w, h, 471, (n - .5) * .3 * np.sign(u - .5))
    c = mix(c, fur(w, h, 475, None, '1C1E28', '3C4152', '6E768C', 'A8B0C4'), np.clip(np.exp(-((n - .28) / .12) ** 2) * smooth(.8, .3, v) + np.exp(-((n - 1) / .10) ** 2) * smooth(.35, .8, v) * .7, 0, 1) * .55)
    c = mix(c, np.zeros_like(c) + (4, 4, 7), smooth(.1, .04, n) * .9)        # black lips
    c = mix(c, np.zeros_like(c) + (6, 6, 10), np.exp(-(((n - .55) / .13) ** 2 + ((v - .47) / .1) ** 2)) * .8)
    wrinkle = np.exp(-((np.mod(v * 16, 1) - .5) / .16) ** 2) * np.exp(-((v - .72) / .1) ** 2) * smooth(.3, .6, n)
    return picture(c * (1 - .45 * wrinkle)[..., None], np.ones((h, w)))


@plate
def wolf_under():
    w, h = 80, 96
    u, v, n = _face(w, h)
    c = fur(w, h, 481)
    return picture(mix(c, np.zeros_like(c) + (4, 4, 7), smooth(.16, .05, n) * .9), np.ones((h, w)))


@plate
def fur_tuft():
    """A tuft of black fur, its tip up, split into three points."""
    w, h = 32, 48
    u, v = grid(w, h)
    y = 1 - v
    a = np.zeros((h, w))
    for x0, x1, top in ((.5, .56, 1.0), (.3, .14, .74), (.72, .9, .8), (.42, .34, .88)):
        mid = x0 + (x1 - x0) * (y / top) ** 1.5
        a = np.maximum(a, (np.abs(u - mid) < .2 * np.clip(1 - y / top, 0, 1) ** .8 + .004) * (y < top))
    a = np.maximum(a, (y < .28) * (np.abs(u - .5) < .5 - .1 * y))
    c = fur(w, h, 485)
    return picture(mix(c, ramp(soft_noise(w, h, 2, 487), '3A3F50', '8088A0'), smooth(.45, 1, y) * .5), a)


@plate
def wolf_ear():
    w, h = 32, 48
    u, v = grid(w, h)
    half = .5 * (1 - (1 - v)) ** .62
    x = np.abs(u - .5) / np.maximum(half, 1e-3)
    c = mix(fur(w, h, 491), ramp(soft_noise(w, h, 5, 493) + .1, '1A0C12', '3E1E28', '6A3A42'), smooth(.7, .45, x) * smooth(.1, .3, v))
    return picture(c, (np.abs(u - .5) <= half).astype(float))


# --- dragon

DRAGON = ('1A060C', '4A1220', '8C2A3C', 'D8706A')


@plate
def dragon_hide():
    w, h = 112, 128
    u, v, n = _face(w, h)
    ink = Ink(w, h, units=(28, 32), big=4)
    for s in (-1, 1):
        thunder(ink, 14 + s * 3.4, 6, 1.0, 2, left=s > 0, width=.55)
        thunder(ink, 14 + s * 8.4, 9, .9, 2, left=s < 0, width=.5)
        ink.curve([(14 + s * 1.0, 11), (14 + s * 3.0, 14), (14 + s * 2.2, 19), (14 + s * 3.4, 24), (14 + s * 1.4, 29)], .6)
        ink.curve([(14 + s * 10.8, 14), (14 + s * 9.6, 19), (14 + s * 10.6, 24), (14 + s * 8.4, 28)], .5)
    c = scale_skin(w, h, 8, 501, DRAGON, ('2A0A12', '6E1E2C', 'B4483C', 'FFB070'), lines_=ink, metal_=('8A4A1E', 'D08A3C', 'FFC868', 'FFF2C0'))
    c = mix(c, ramp(.5 + .4 * np.sin(v * 80) - n, '2A0A12', '8A3A34', 'D89A6A'), smooth(.11, .08, n))
    d = np.hypot((n - .52) * 1.0, v - .945) / .03
    c = mix(c, np.zeros_like(c) + (14, 4, 8), smooth(1.2, .8, d))
    return picture(c, np.ones((h, w)))


@plate
def dragon_under():
    w, h = 80, 96
    u, v, n = _face(w, h)
    rows = (v * 12) % 1
    c = ramp(.3 + .5 * np.sin(rows * math.pi) - .4 * smooth(.85, 1, rows), '5A2A1C', 'A86A3C', 'E0B070', 'FFECC0')
    lit, _, _ = scaled(w, h, 8, 505)
    return picture(mix(ramp(lit, *DRAGON), c, smooth(.3, .5, n)), np.ones((h, w)))


@plate
def antler():
    """Round it (u) and along it (v)."""
    w, h = 32, 64
    u, v = grid(w, h)
    t = .45 + .3 * np.cos((u - .3) * math.tau) + (soft_noise(w, h, 3, 507) - .5) * .4 - .2 * np.exp(-((np.mod(v * 7, 1) - .5) / .12) ** 2)
    return picture(ramp(t, '4A2A16', '8E5A2E', 'CFA064', 'FFEBC0'), np.ones((h, w)))


@plate
def mane():
    """A lock of the dragon's mane, its tip up: wine at the root, ember at its tip."""
    w, h = 32, 64
    u, v = grid(w, h)
    y = 1 - v
    bend = .5 + .16 * np.sin(y * 4.4)
    half = .36 * np.sin(np.clip(.2 + y * .84, 0, 1) * math.pi) ** .9 * (1 - y * .35)
    hair = .5 + .5 * np.sin((u - bend) * 60 + soft_noise(w, h, 6, 509) * 5)
    c = ramp(y * .75 + hair * .3 - .05, '2A0810', '7A1E2C', 'C8502E', 'FFB45A', 'FFF0B8')
    return picture(c, (np.abs(u - bend) < half).astype(float))


# --- the ninth head

@plate
def pale_skin():
    """A face with nothing on it: u once round (0 the back, .5 the front), v from the crown (0) to the lip (1). Hollows where eyes were never there."""
    w, h = 144, 80
    u, v = grid(w, h)
    x = (u - .5)
    t = .74 + (soft_noise(w, h, 12, 511, True) - .5) * .3 + (soft_noise(w, h, 2, 512) - .5) * .1 - .1 * v - .55 * np.abs(x) ** 2
    for s in (-1, 1):
        t = t - .5 * np.exp(-(((x - s * .094) / .045) ** 2 + ((v - .7) / .11) ** 2)) + .14 * np.exp(-(((x - s * .09) / .07) ** 2 + ((v - .54) / .06) ** 2))
    t = t + .12 * np.exp(-((x / .018) ** 2)) * smooth(.6, .8, v)
    c = ramp(t, '4E3236', '9A7A70', 'D8C2AC', 'F2EAD8', 'FFFDF4')
    ink = Ink(w, h, units=(w, h), big=4)
    rnd = np.random.RandomState(9)
    for _ in range(12):                                                # veins
        a, b = rnd.rand() * w, rnd.rand() * h * .5
        pts = [(a, b)]
        for _ in range(4):
            pts.append((pts[-1][0] + (rnd.rand() - .5) * 11, pts[-1][1] + 3 + rnd.rand() * 6))
        ink.curve(pts, .7)
    c = mix(c, np.zeros_like(c) + (120, 60, 84), ink.mask * .38)
    c = mix(c, np.zeros_like(c) + (92, 26, 42), smooth(.9, 1.0, v) * smooth(.48, .3, np.abs(x)) * .85)      # the skin at the lip is torn too wide
    return picture(c, np.ones((h, w)))


@plate
def pale_jaw():
    w, h = 144, 48
    u, v = grid(w, h)
    x = np.abs(u - .5)
    t = .62 + (soft_noise(w, h, 10, 515, True) - .5) * .3 - .3 * v - .4 * x ** 2 + .12 * np.exp(-((x / .06) ** 2 + ((v - .5) / .25) ** 2))
    c = ramp(t, '4E3236', '9A7A70', 'D8C2AC', 'F2EAD8', 'FFFDF4')
    return picture(mix(c, np.zeros_like(c) + (92, 26, 42), smooth(.16, .0, v) * smooth(.48, .3, x) * .85), np.ones((h, w)))


@plate
def incisor():
    """A tooth like ours, its edge up."""
    w, h = 16, 24
    u, v = grid(w, h)
    y = 1 - v
    half = .47 - .10 * smooth(.5, 0, y) - .16 * smooth(.86, 1.02, y)
    t = .7 - np.abs(u - .4) * .5 + soft_noise(w, h, 5, 517) * .15 - smooth(.25, 0, y) * .5
    return picture(ramp(t, '6A4038', 'BFA888', BONE, 'FFFFFF'), (np.abs(u - .5) < half).astype(float))


@plate
def socket():
    """The dark an eye lies in, soft at its rim."""
    n = 24
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    d = np.abs(x) ** 2.4 + np.abs(y) ** 2.2
    return picture(np.zeros((n, n, 3)) + (7, 4, 8), np.clip((1 - d) * 3.2, 0, 1))


@plate
def tongue():
    """u across it (or once round), v along it to its tip: wet, a groove down its middle."""
    w, h = 32, 96
    u, v = grid(w, h)
    bumps = soft_noise(w, h, 1.6, 521)
    t = .5 + (soft_noise(w, h, 7, 522) - .5) * .4 + (bumps - .5) * .3 - .4 * np.exp(-((u - .5) / .05) ** 2) + .3 * np.exp(-((u - .32) / .08) ** 2) + .1 * v
    return picture(ramp(t, '2A0812', '6E1C30', 'A8324A', 'E08088', 'FFC8BC'), np.ones((h, w)))


@plate
def scale_wine():
    w = h = 48
    return picture(scale_skin(w, h, 8, 523, DRAGON, ('2A0A12', '6E1E2C', 'B4483C', 'FFB070')), np.ones((h, w)))


# ------------------------------------------------------------------ the Sea Monster

def _sea_lines(w, h, units, spots, width):
    ink = Ink(w, h, units=units, big=3)
    for x, y, k, n, left in spots:
        thunder(ink, x, y, k, n, left=left, width=width)
    return ink


@plate
def sea_hide():
    """The head: v 0 to .4 its gills. Shark skin with scars; thunder lines like old tattoos on the snout."""
    w, h = 176, 224
    u, v, n = _face(w, h)
    edge = .20 + .06 * soft_noise(w, h, 12, 601) + .04 * np.sin(v * 21)
    c = shark_skin(w, h, 602, smooth(edge + .04, edge - .04, n))
    c = c * np.array([.86, .84, .92]) + np.array([10, 0, 4])
    spots = []
    for s in (-1, 1):
        spots += [(22 + s * 4.6, 30, 1.25, 2, s > 0), (22 + s * 5.4, 38, 1.05, 2, s < 0), (22 + s * 4.6, 45.6, .9, 2, s > 0), (22 + s * 10.4, 34, .95, 2, s < 0), (22 + s * 10.8, 41.6, .8, 2, s > 0)]
    ink = _sea_lines(w, h, (44, 56), spots, .5)
    for s in (-1, 1):
        ink.curve([(22 + s * 1.0, 24), (22 + s * 2.0, 32), (22 + s * 1.4, 42), (22 + s * 2.4, 52)], .42)
    m = ink.mask
    c = mix(c, worn_metal(w, h, m, 603, '3E2A2C', '7A4C40', 'B87C54', 'E8B888'), np.clip(m * 1.2, 0, 1) * (.3 + .6 * soft_noise(w, h, 9, 604)))
    for k in range(6):                                                 # gills like slashes, the dark red within
        at = .045 + k * .062
        d = (v - at - .05 * np.sin(n * 3.0 + .3)) / .0105
        on = smooth(.12, .2, n) * smooth(.80 - k * .03, .70 - k * .03, n)
        c = mix(c, np.zeros_like(c) + (18, 4, 10), np.exp(-d ** 2) * on)
        c = mix(c, np.zeros_like(c) + (168, 50, 74), np.exp(-((d - 1.4) / .7) ** 2) * on * .85)
        c = mix(c, np.zeros_like(c) + (150, 160, 172), np.exp(-((d + 1.5) / .5) ** 2) * on * .35)
    d = np.hypot((n - .62) * 1.0, v - .955) / .016
    c = mix(c, np.zeros_like(c) + (8, 6, 12), smooth(1.3, .7, d))
    return picture(c, np.ones((h, w)))


@plate
def sea_under():
    """The pouch of its lower jaw: pale, pleated along its length as a whale's throat."""
    w, h = 160, 160
    u, v, n = _face(w, h)
    pleat = (u * 22) % 1
    c = ramp(.5 + .3 * np.sin(pleat * math.pi) - .5 * smooth(.8, 1, pleat) + (soft_noise(w, h, 14, 611) - .5) * .4 + (soft_noise(w, h, 2, 612) - .5) * .12, '4C3C44', '8E7C7C', 'C8BAAC', 'F0E6D6')
    c = mix(c, shark_skin(w, h, 613), smooth(.2, .1, n) * .9)
    return picture(c, np.ones((h, w)))


@plate
def sea_mouth():
    """The roof and the floor of its mouth: ridged flesh in the dark, nearly black far back."""
    w, h = 112, 160
    u, v, n = _face(w, h)
    ridge = .5 + .5 * np.sin(v * 95 + np.abs(u - .5) * 9 + (soft_noise(w, h, 18, 615) - .5) * 4)
    t = v * .62 + ridge * .26 * (v + .25) + soft_noise(w, h, 5, 616) * .2 - .12
    return picture(ramp(t, '050304', '1A080F', '4A1626', '8A3446', 'C8707A'), np.ones((h, w)))


@plate
def sea_skin():
    """Once round its body (u 0 and 1 = the belly), one segment long (v): it repeats."""
    w, h = 144, 48
    u, v = grid(w, h)
    n = np.minimum(u, 1 - u) * 2
    c = shark_skin(w, h, 621, smooth(.33, .24, n + .03 * np.sin(v * math.tau)))
    c = c * np.array([.86, .84, .92]) + np.array([10, 0, 4])
    ink = Ink(w, h, units=(36, 12), big=4)
    for s in (-1, 1):
        thunder(ink, 18 + s * 4.6, 6, 1.0, 2, left=s > 0, width=.5)
        ink.line([(18 + s * 8.6, 0), (18 + s * 8.6, 3.4), (18 + s * 9.8, 6), (18 + s * 8.6, 8.6), (18 + s * 8.6, 12)], .4)
    m = ink.mask
    c = mix(c, worn_metal(w, h, m, 622, '3E2A2C', '7A4C40', 'B87C54', 'E8B888'), np.clip(m * 1.2, 0, 1) * .55)
    folds = np.exp(-((v - .04) / .05) ** 2) + np.exp(-((v - .97) / .05) ** 2)
    return picture(c * (1 - .3 * folds)[..., None], np.ones((h, w)))


@plate
def sea_fin():
    """A great fin: spines with skin between them, torn at its edge. Its tip up, its front at the left."""
    w, h = 96, 96
    u, v = grid(w, h)
    y = 1 - v
    front = .02 + .5 * y ** 1.3
    back = 1.0 - .30 * y ** .7
    rays = np.abs(((u - front) / np.maximum(back - front, .02)) * 6 % 1 - .5) * 2
    torn = .05 * np.abs(np.sin(y * 15)) * smooth(.05, .3, y) + .06 * (soft_noise(w, h, 5, 631) > .62)
    c = shark_skin(w, h, 632) * (.8 + .6 * smooth(.3, .95, rays))[..., None] + np.array([14, 2, 8])
    c = mix(c, np.zeros_like(c) + (96, 34, 52), smooth(.75, .2, rays) * smooth(.2, .9, y) * .5)
    c = mix(c, np.zeros_like(c) + (188, 194, 200), np.exp(-((u - front - .02) / .02) ** 2) * .55)
    return picture(c, ((u > front) & (u < back - torn) & (y < .985)).astype(float))


# ------------------------------------------------------------------ the Angel of Devouring

def _arms(w, h, p, seed, arms=5, twist=1.6):
    """A dark skin that whirls: u once round, v from the rim (0) to the far end (1); it turns with p."""
    u, v = grid(w, h)
    a = soft_noise(w, h, 12, seed, True)
    wave = np.sin((u * arms + v * twist + p) * math.tau + (a - .5) * 2.4)
    fine = np.sin((u * arms * 3 + v * twist * 2.2 + p * 2) * math.tau + a * 6)
    return u, v, .5 + .5 * wave, .5 + .5 * fine, a


@moving(2, 8)
def vortex():
    """Dark that whirls round and round, torn between its arms: wine red deep in it. It closes sideways."""
    w, h, out = 160, 64, []
    for p in range(8):
        u, v, arm, fine, a = _arms(w, h, p / 8, 701)
        t = arm * .42 + fine * .18 + (a - .5) * .3 - v * .12
        c = ramp(t, '020103', '0B060C', '241020', '5A1E34', 'B84A60')
        thick = np.clip((arm * .9 + fine * .35 + .42 - v * .55 - a * .25) * 2.4, 0, 1)
        out.append(np.asarray(picture(c, thick * smooth(1.0, .86, v) * .97)))
    return art.Image.fromarray(np.concatenate(out), 'RGBA')


@moving(2, 8)
def vortex_in():
    """The funnel of its mouth, u once round, v from the rim down into it: nearly black, threads of wine running inward."""
    w, h, out = 128, 48, []
    for p in range(8):
        u, v, arm, fine, a = _arms(w, h, -p / 8, 705, 4, -1.4)
        c = ramp(arm * .3 * (1 - v) + fine ** 3 * .35 * (1 - v * .7) + .02, '010001', '09040A', '2A0E1C', '7C2A42', 'E07A8C')
        out.append(np.asarray(picture(c, np.ones((h, w)))))
    return art.Image.fromarray(np.concatenate(out), 'RGBA')


@plate
def shadow_skin():
    """A tendril of shadow: u round it, v from its root to its tip, where it thins into smoke; pale cups along one side."""
    w, h = 48, 160
    u, v = grid(w, h)
    n = soft_noise(w, h, 7, 711, True)
    t = .22 + (n - .5) * .5 + .28 * np.exp(-((u - .3) / .1) ** 2) + .16 * np.exp(-((u - .68) / .06) ** 2)
    c = ramp(t, '030104', '100812', '2A1626', '5C2C44')
    cup = np.exp(-(((np.mod(v * 18, 1) - .5) / .3) ** 2 + ((u - .02 - .96 * (u > .5)) / .07) ** 2))
    c = mix(c, np.zeros_like(c) + (168, 128, 120), np.clip(cup * 1.2, 0, 1) * .75 * smooth(.95, .6, v))
    fray = soft_noise(w, h, 5, 713, True) * .6 + soft_noise(w, h, 2.5, 714, True) * .4
    return picture(c, np.clip((1.25 - v * 1.05 - fray * smooth(.45, 1, v) * .7) * 4, 0, 1) * (1 - .25 * v))


@plate
def fang_white():
    """Gleaming white, for the teeth in the dark."""
    from textures import _tooth
    return _tooth(16, 40, 715, 'A8A4A8', 'E4E0DE', 'FFFFFF', 'FFFFFF', 'FFFFFF', stain=.25, root='2A1420')


# ------------------------------------------------------------------ Chaos Gastric Juices

def _juice(w, h, phase, seed, bright):
    c = sheen(w, h, phase, seed, bright=bright)
    u, v = grid(w, h)
    q = phase * math.tau
    run = soft_noise(w, h, 9, seed + 7, True) * .6 + .4 * soft_noise(w, h, 4, seed + 8, True)
    streak_ = np.sin((u * 14 + (run - .5) * 1.6 + .25 * np.sin(v * 9 - q)) * math.tau)
    shine = np.exp(-((streak_ - .9) / .16) ** 2) * (.35 + .65 * (.5 + .5 * np.sin(v * 13 - 2 * q + u * 12.56)))
    return np.clip(c + shine[..., None] * np.array([120, 126, 130]) * bright, 0, 255), run


@moving(3, 10)
def juice_skin():
    """The living liquid: every colour at once, running down in slow bands, wet lines of light on it. It closes sideways."""
    w, h, out = 128, 96, []
    for p in range(10):
        c, run = _juice(w, h, p / 10, 721, 1.18)
        c = 255 * (c / 255) ** .84
        out.append(np.asarray(picture(c, np.full((h, w), .86) + .14 * (run > .55))))
    return art.Image.fromarray(np.concatenate(out), 'RGBA')


@moving(3, 10)
def juice_pool():
    """What it stands in: a pool with an uneven rim that comes and goes."""
    n, out = 112, []
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r, a = np.hypot(x, y), np.arctan2(y, x)
    for p in range(10):
        q = p / 10 * math.tau
        c, _ = _juice(n, n, p / 10, 731, 1.05)
        rim = .84 + .05 * np.sin(a * 5 + q) + .04 * np.sin(a * 9 - q) + .03 * np.sin(a * 14 + 2 * q)
        ring_ = np.exp(-((r - rim + .05) / .03) ** 2) + .6 * np.exp(-((np.mod(r * 3 - p / 10, 1) - .5) / .07) ** 2) * smooth(.2, .5, r)
        c = np.clip(c * (.55 + .5 * r)[..., None] + ring_[..., None] * np.array([90, 96, 100]), 0, 255)
        out.append(np.asarray(picture(c, np.clip((rim - r) * 14, 0, 1) * .94)))
    return art.Image.fromarray(np.concatenate(out), 'RGBA')


@plate
def juice_tooth():
    """A tooth of glass in the liquid."""
    from textures import _tooth
    a = np.asarray(_tooth(16, 40, 741, '8FB0B8', 'D8ECE4', 'FFFFFF', 'FFFFFF', 'FFFFFF', stain=.4, root='5A3A6A')).copy()
    a[..., 3] = (a[..., 3] * .92).astype('uint8')
    return art.Image.fromarray(a, 'RGBA')


# ------------------------------------------------------------------ Sequence 0: Tail Devourer

RING_DARK, RING_LIGHT = ('14050A', '3E0E1A', '7C2434', 'C4585A'), ('220810', '5A1824', 'A83A40', 'F09070')


def _ring_lines(w, h):
    ink = Ink(w, h, units=(36, 48), big=4)
    for k in range(4):
        y = 6 + k * 12
        thunder(ink, 18, y, 1.55, 2, left=bool(k % 2), width=.7)
        for s in (-1, 1):
            thunder(ink, 18 + s * 7.0, y + 6, 1.0, 2, left=s > 0, width=.6)
            ink.curve([(18 + s * 3.2, y + 3.2), (18 + s * 5.0, y + 3.4), (18 + s * 5.2, y + 6)], .5)
            ink.line([(18 + s * 10.4, y - 6), (18 + s * 10.4, y - 2), (18 + s * 11.6, y), (18 + s * 10.4, y + 2), (18 + s * 10.4, y + 6)], .45)
    return ink


@plate
def ring_scales():
    """The great ring: wine-red scales, thunder lines of old gold on its back, belly plates like a dragon's. It repeats along v."""
    w, h = 144, 192
    c = scale_skin(w, h, 9, 751, RING_DARK, RING_LIGHT, ('5A2A1C', 'A86A3C', 'E0B070', 'FFECC0'), _ring_lines(w, h), ('6E3E18', 'C08038', 'FFD070', 'FFF6D0'), shown=1.15)
    return picture(c, np.ones((h, w)))


@plate
def ring_light():
    """Only its thunder lines, as light. White."""
    w, h = 144, 192
    m = _ring_lines(w, h).mask
    return picture(np.full((h, w, 3), 255.), np.clip(m * .95 + blur(m, 2.6) * .6, 0, 1))


@plate
def shroud():
    """Cloth of darkness, ragged below: u once round, v down."""
    w, h = 128, 96
    u, v = grid(w, h)
    folds = .5 + .5 * np.sin(u * 14 * math.tau + (soft_noise(w, h, 20, 761, True) - .5) * 3)
    t = folds * .4 + soft_noise(w, h, 6, 762, True) * .3 - v * .1
    ink = Ink(w, h, units=(32, 24), big=4)
    for k in range(8):
        thunder(ink, 2 + k * 4, 4.4, .7, 2, left=bool(k % 2), width=.4)
    ink.line([(0, 1.6), (32, 1.6)], .4).line([(0, 7.2), (32, 7.2)], .3)
    c = mix(ramp(t, '040205', '140B12', '331523', '7A2A40'), worn_metal(w, h, ink.mask, 763, '6E3E18', 'C08038', 'FFD070', 'FFF6D0'), np.clip(ink.mask * 1.2, 0, 1) * (.35 + .5 * folds))
    torn = soft_noise(w, h, 7, 764, True) * .5 + soft_noise(w, h, 3, 765, True) * .25 + folds * .25
    return picture(c, np.clip((1.42 - v - torn * smooth(.3, 1, v) * .95) * 5, 0, 1))


@plate
def lips():
    """Round a mouth: u along the lip, v from the skin to the teeth."""
    w, h = 96, 32
    u, v = grid(w, h)
    folds = np.abs(np.sin(u * 40 * math.pi + soft_noise(w, h, 8, 771) * 4))
    c = mix(ramp(.6 + soft_noise(w, h, 6, 772) * .3 - folds * .2, '9A7A70', 'D8C2AC', BONE), ramp(.3 + .4 * folds + .3 * np.sin(v * math.pi), '2A0812', '6E1C30', WINE, 'E08088'), smooth(.12, .55, v))
    return picture(c, np.ones((h, w)))


@plate
def bald():
    """The back and the crown of the face that is all mouth: pale, veins, thunder lines cut into the bone and filled with gold."""
    w, h = 128, 96
    u, v = grid(w, h)
    t = .74 + (soft_noise(w, h, 11, 775, True) - .5) * .32 + (soft_noise(w, h, 2, 776) - .5) * .1
    c = ramp(t, '4E3236', '9A7A70', 'D8C2AC', 'F2EAD8', 'FFFDF4')
    ink = Ink(w, h, units=(32, 24), big=4)
    for k in range(8):
        thunder(ink, 2 + k * 4, 7.0, .95, 2, left=bool(k % 2), width=.42)
        thunder(ink, 4 + k * 4, 13.0, .7, 2, left=not k % 2, width=.36)
    ink.line([(0, 10.2), (32, 10.2)], .3).line([(0, 3.6), (32, 3.6)], .3)
    m = ink.mask
    c = c * (1 - .5 * blur(m, 1.0))[..., None]
    c = mix(c, worn_metal(w, h, m, 777, '4A2A12', '9A6428', 'E8B458', 'FFF0C0'), np.clip(m * 1.25, 0, 1) * .92)
    veins = creases(w, h, 778, 9, .35)
    return picture(mix(c, np.zeros_like(c) + (128, 62, 88), veins), np.ones((h, w)))


@plate
def shadow_lick():
    """A tongue of darkness, its tip up."""
    w, h = 24, 48
    u, v = grid(w, h)
    y = 1 - v
    bend = .5 + .12 * np.sin(y * 5)
    half = .46 * (1 - y) ** .8
    n = soft_noise(w, h, 5, 781)
    a = np.clip((half - np.abs(u - bend) + (n - .5) * .16) * 14, 0, 1) * smooth(1, .7, y)
    return picture(ramp(n * .7 + y * .2, '030104', '120910', '3A1626', '7A2C44'), a * .95)


@plate
def juice_drip():
    """A drop about to fall, its tip up (the model hangs it upside down)."""
    w, h = 16, 40
    u, v = grid(w, h)
    y = 1 - v
    half = .16 + .26 * np.exp(-((y - .78) / .15) ** 2) + .3 * smooth(.3, 0, y)
    c = sheen(w, h, .3, 783, bright=1.4)
    return picture(np.clip(c + 40 * np.exp(-((u - .35) / .1) ** 2)[..., None], 0, 255), (np.abs(u - .5) < half * (y < .97)).astype(float) * .92)


@moving(3, 8)
def juice_hole():
    """A mouth in the liquid: dark down there, colours running inward at its rim."""
    n, out = 48, []
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r, a = np.hypot(x, y), np.arctan2(y, x)
    for p in range(8):
        arms = .5 + .5 * np.sin(a * 3 + 6 * r + p / 8 * math.tau)
        c = mix(ramp(arms * .5 * r, '040208', '140A20', '341A4C'), sheen(n, n, p / 8, 785, bright=1.2), smooth(.62, .9, r))
        out.append(np.asarray(picture(c, np.clip((1 - r + .04 * np.sin(a * 6 + p / 8 * math.tau)) * 9, 0, 1))))
    return art.Image.fromarray(np.concatenate(out), 'RGBA')


@plate
def shark_fin_dark():
    return picture(shark_skin(32, 64, 791) * .8, np.ones((64, 32)))


# ------------------------------------------------------------------ under the ground (deep.py)

@plate
def swell():
    """Ground or water thrown up, in greys: v 0 = its foot, 1 = its crest, that breaks up."""
    w, h = 96, 48
    u, v = grid(w, h)
    n = soft_noise(w, h, 6, 801) * .6 + soft_noise(w, h, 2.4, 802) * .4
    t = .30 + .32 * v + (n - .5) * .7 + .14 * np.sin((v * 5 + u * 2 + n) * math.tau)
    c = ramp(t, '4A4A50', '8A8A90', 'C4C4C8', 'FFFFFF')
    return picture(c, np.clip((1.2 - v * .75 - n * .75 * smooth(.35, 1, v)) * 5, 0, 1) * smooth(0, .06, u) * smooth(1, .7, u))


@plate
def whirl():
    """The turning of the maelstrom, u once round, v from its rim (0) to its middle (1). Greys, darker the deeper."""
    w, h = 256, 160
    u, v = grid(w, h)
    n = soft_noise(w, h, 9, 811, True) * .6 + soft_noise(w, h, 3.5, 812, True) * .4
    arms = np.sin((u * 6 + v * 2.2 + (n - .5) * .5) * math.tau)
    fine = np.sin((u * 18 + v * 5.4 + n * .8) * math.tau)
    t = .50 + .20 * arms + .12 * fine + (n - .5) * .5 - .10 * v
    c = ramp(t, '202024', '56565C', '9A9AA0', 'D8D8DC', 'FFFFFF') * (1 - .72 * v ** 1.1)[..., None]
    rag = smooth(0, .10, v - (n - .5) * .16)
    return picture(c, rag)


@plate
def foam():
    """Spirals of foam seen from above, torn into flecks; empty in the middle."""
    n = 256
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r, a = np.hypot(x, y), np.arctan2(y, x)
    s = soft_noise(n, n, 5, 821) * .55 + soft_noise(n, n, 2, 822) * .45
    arms = .5 + .5 * np.cos(a * 5 + 9.5 * np.log(r + .12) + (soft_noise(n, n, 14, 823) - .5) * 2.4)
    m = np.clip((arms ** 11 * 1.2 - .30 + (s - .5) * 1.7) * 1.9, 0, 1) * smooth(.98, .78, r) * smooth(.22, .4, r)
    return picture(np.full((n, n, 3), 255.), m * .85)


@plate
def jet():
    """A tongue of thrown-up ground or water, its tip up, in greys."""
    w, h = 24, 64
    u, v = grid(w, h)
    y = 1 - v
    n = soft_noise(w, h, 4, 831) * .5 + soft_noise(w, h, 1.6, 832) * .5
    half = .46 * (1 - y) ** .55
    a = np.clip((half - np.abs(u - .5) + (n - .5) * .34 * (.3 + y)) * 9, 0, 1)
    c = ramp(.35 + .4 * y + (n - .5) * .7 + .12 * np.sin(u * 26), '4A4A50', '8A8A90', 'C8C8CC', 'FFFFFF')
    return picture(c, a)


@plate
def scrap():
    """A rag of light with thunder lines in it, torn all round."""
    w, h = 48, 64
    u, v = grid(w, h)
    ink = Ink(w, h, units=(24, 32), big=4)
    thunder(ink, 12, 9, 1.35, 2, width=.8)
    thunder(ink, 12, 22, 1.35, 2, left=True, width=.8)
    n = soft_noise(w, h, 6, 841) * .6 + soft_noise(w, h, 2.4, 842) * .4
    edge = np.minimum(np.minimum(u, 1 - u) * .75, np.minimum(v, 1 - v)) * 2
    a = np.clip((edge - n * .38 + .06) * 9, 0, 1)
    rim = np.exp(-((edge - n * .38 + .02) / .07) ** 2)
    c = 120 + 90 * n + 150 * rim + 220 * np.clip(ink.mask, 0, 1)
    return picture(np.repeat(np.clip(c, 0, 255)[..., None], 3, 2), a * np.clip(.42 + .5 * rim + .6 * ink.mask, 0, 1))


@moving(2, 8)
def whirl_arm():
    """Half the disc of darkness round the mouth of the Angel, unrolled: u along it (it closes), v 0 = its rim. Torn arms that lean, lit wine red at their edges."""
    w, h, out = 160, 64, []
    u, v = grid(w, h)
    y = 1 - v
    n = soft_noise(w, h, 9, 851, True) * .6 + soft_noise(w, h, 3.5, 852, True) * .4
    for p in range(8):
        lean = np.mod(u * 5 + y * 1.5 + (n - .5) * .5 + p / 8, 1)
        arm = np.sin(lean * math.pi) ** 1.4
        body = np.clip((arm * 1.25 - .28 - y * .75 + (n - .5) * .5) * 3.2, 0, 1)
        edge = np.exp(-((lean - .82) / .07) ** 2) * (1 - y)
        c = ramp(arm * .25 + edge * .75 + (n - .5) * .25, '020103', '10080E', '3E1426', 'A8324A', 'F0A0AC')
        out.append(np.asarray(picture(c, body * smooth(1.0, .7, y) * smooth(0, .12, y))))
    return art.Image.fromarray(np.concatenate(out), 'RGBA')
