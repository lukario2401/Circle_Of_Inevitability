"""What the models of keys 5 and 6 and of the Mythical Forms are painted with (higher.py), on top of textures.py and plates.py."""
import math

import numpy as np
from PIL import Image

from emblems import GATES, INDIGO, LILAC, NIGHT, VIOLET, VOICE, glyph, script
from emblems import mask as emblem_mask
from higher import moving, pieces
from kit import CELL, art, material, plate
from textures import U, V, Ink, Plate, _around, _polar, _rim, blur, brushed, grid, mix, noise, picture, ramp, soft_noise, solid

rgb = art.rgb
SMALL = 'everlasting/higher'


def on(c, color, mask):
    """A colour laid over a picture where the mask is."""
    return mix(c, np.broadcast_to(rgb(color), c.shape), np.clip(mask, 0, 1))


def veins(w, h, seed, scale=13.0, thin=.05):
    """The lines in marble: where a warped noise crosses its middle. 0..1."""
    n = soft_noise(w, h, scale, seed) * .6 + soft_noise(w, h, scale * .42, seed + 1) * .28 + soft_noise(w, h, scale * .18, seed + 2) * .12
    return np.clip(1 - np.abs(n - .5) / thin, 0, 1) ** 1.3 * (.35 + .65 * soft_noise(w, h, scale * 1.6, seed + 3))


# ------------------------------------------------------------------ materials

def _marble(seed, *colors, vein='6E6596', much=.75, rough=.28):
    n = noise(11, seed) * .7 + noise(3, seed + 5) * .3
    c = ramp(.52 + (n - .5) * rough * 2, *colors)
    return picture(on(c, vein, veins(CELL, CELL, seed + 9, 11) * much), np.ones((CELL, CELL)))


@material
def marble(seed):
    return _marble(seed, 'A9A3C2', 'DAD6E8', 'F2F0F8', 'FFFFFF')


@material
def marble_dim(seed):
    return _marble(seed, '6A6488', '938DB0', 'BDB8D2', 'D8D4E8', vein='3A3358')


@material
def marble_rough(seed):
    """As the chisel left it: slanting strokes."""
    s = .5 + .5 * np.sin((U * 5.2 + V * 7.4 + noise(6, seed) * 1.7) * math.tau)
    return solid(.24 + noise(5, seed + 1) * .42 + s * .3, '6A648C', 'A09ABC', 'CCC7DE', 'ECE9F5')


@material
def hot(seed):
    """Light that comes out of a crack."""
    return solid(.45 + noise(6, seed) * .6, 'FFD98A', VOICE, 'FFFFFF')


@material
def hot_violet(seed):
    return solid(.35 + noise(6, seed) * .7, '7B4DFF', 'B08BFF', 'F0E6FF')


@material
def wax(seed):
    return brushed(seed, '5A1220', '9C2434', 'CB4656', 'F7A3A4')


@material
def wax_violet(seed):
    return brushed(seed, '2A1B5C', '51399C', '7F64D2', 'CDBBFF')


@material
def velvet(seed):
    return solid(noise(8, seed) * .7 + (1 - V) * .15, '120F26', '1E193D', '362D6C')


@material
def black(seed):
    return solid(noise(7, seed), '020106', '06040F', '0C0919')


@material
def slime(seed):
    """Skin of a tentacle, wet."""
    t = .3 + (noise(8, seed) - .5) * .5 + np.exp(-((U - .3) / .1) ** 2) * .55
    return solid(t, '0B0717', '231741', '4B3B8F', 'BDA8FF')


@material
def sucker(seed):
    return solid(noise(5, seed) * .7 + .2, '6D59BC', 'A693E8', 'E3D8FF')


@material
def chalk(seed):
    return solid(noise(2, seed) * .7 + .3, 'D5D2DC', 'F5F3FA', 'FFFFFF')


@material
def pencil(seed):
    return solid(noise(2, seed) * .8 + .2, '8F89AC', 'C9C4E4', 'F4F1FF')


@material
def gray_iron(seed):
    return brushed(seed, '3C3E42', '6E7177', '9A9DA3', 'C9CBD0', contrast=1.7)


@material
def gray_dark(seed):
    return solid(noise(6, seed) * .8, '1F2023', '34363A', '4E5056')


@material
def fur(seed):
    """Of the moth."""
    return solid(noise(3, seed) * .5 + noise(1.4, seed + 1) * .5, 'B9899C', 'E8C9D2', 'FFF6F0')


@material
def larva_skin(seed):
    return solid(.25 + (1 - np.abs(V - .5) * 2) * .55 + (noise(6, seed) - .5) * .3, 'E08A1E', 'FFC94A', 'FFEFB0', 'FFFFFF')


@material
def larva_seam(seed):
    return solid(noise(5, seed) * .7, 'A85410', 'E08A1E', 'FFB63A')


@material
def shell(seed):
    """The beetle's back."""
    t = .34 + np.exp(-((U - .34) / .13) ** 2) * .5 + (noise(7, seed) - .5) * .34
    return solid(t, '3D0C10', '8E2A22', 'D4553F', 'FFD0A8')


# ------------------------------------------------------------------ marble bodies

@plate
def marble_skin():
    """Round a limb: soft shade on both sides, veins."""
    w, h = 64, 64
    u, v = grid(w, h)
    c = ramp(.56 + (soft_noise(w, h, 15, 3) - .5) * .45 + np.cos((u - .06) * math.tau) * .12, '9C95BC', 'D3CEE4', 'F1EFF8', 'FFFFFF')
    return picture(on(c, '6E6596', veins(w, h, 21, 17, .045) * .8), np.ones((h, w)))


@plate
def marble_torso():
    """Round the thinker's body, front in the middle of its edges: chest, ribs, belly and a back that was left rough."""
    w, h = 192, 96
    u, v = grid(w, h)
    x = ((u + .5) % 1 - .5) * 34                                        # units to the side of the front's middle, + = to its left as we see it
    y = v * 16
    z = np.zeros((h, w))
    hill = lambda cx, cy, rx, ry: np.clip(1 - ((x - cx) / rx) ** 2 - ((y - cy) / ry) ** 2, 0, 1) ** .5
    for s in (-1, 1):
        z += hill(s * 2.9, 5.2, 3.1, 2.3) * 2.2                         # chest
        for k in range(3):
            z += hill(s * 1.35, 9.2 + k * 1.75, 1.35, .95) * 1.1        # belly
            z += hill(s * (4.3 + k * .3), 8.4 + k * 1.3, 1.5, .55) * .7  # ribs
        z += hill(s * 1.7, 1.9, 2.6, .45) * .7                          # collar bones
    z -= np.exp(-(x / .35) ** 2) * (y > 3) * (y < 14) * .8
    z -= hill(0, 13.1, .42, .5) * 1.2
    back = np.clip((np.abs(x) - 10.5) / 2.5, 0, 1)
    z += back * (np.sin(x * 2.1 + y * 3.1 + soft_noise(w, h, 9, 4) * 7) * .7 + soft_noise(w, h, 7, 5) * 1.8)
    gy, gx = np.gradient(blur((z - z.min()) / np.ptp(z), 1.1) * np.ptp(z))
    c = ramp(.62 + gx * 1.3 + gy * 1.6 + (soft_noise(w, h, 15, 6) - .5) * .3 - back * .16, '8A84AA', 'C6C1D9', 'E9E6F3', 'FFFFFF')
    return picture(on(c, '6E6596', veins(w, h, 33, 19, .04) * .75), np.ones((h, w)))


@plate
def marble_face():
    """Round a head: a philosopher's face, eyes shut in thought. Front = both edges, 12 units high."""
    w, h = 144, 72
    p = Plate(24, 12, 6)
    for s in (-1, 1):
        at = lambda x: (s * x) % 24
        p.raise_(lambda i: i.curve([(at(.9 + k * .55) if s > 0 else 24 - (.9 + k * .55), 4.35 - .38 * math.sin(k * .9) + .05 * k) for k in range(5)], .75), 1.5, 1.0)     # brow
        side = (lambda x: x) if s > 0 else (lambda x: 24 - x)
        p.lower(lambda i: i.oval(side(1.75), 5.5, 1.25, .8), 1.4, 1.6)
        p.raise_(lambda i: i.oval(side(1.75), 5.6, .95, .5), 1.5, .9)
        p.lower(lambda i: i.curve([(side(.85), 5.7), (side(1.75), 6.1), (side(2.65), 5.7)], .26), 1.7, .3)
        p.raise_(lambda i: i.oval(side(2.3), 7.4, 1.2, 1.0), .9, 2.2)
        p.lower(lambda i: i.curve([(side(1.0), 7.3), (side(1.9), 8.4)], .3), .8, 1.0)
        p.lower(lambda i: i.line([(side(.4), 3.0), (side(2.2), 2.8)], .22).line([(side(.3), 2.2), (side(1.7), 2.0)], .2), .8, .5)
        p.raise_(lambda i: i.line([(side(0), 9.1), (side(.9), 9.2)], .5), 1.0, .5)
        p.lower(lambda i: i.line([(side(0), 9.0), (side(1.15), 8.95)], .24), 1.3, .3)
    p.raise_(lambda i: i.line([(.1, 4.6), (.1, 7.4)], .9).line([(23.9, 4.6), (23.9, 7.4)], .9), 1.4, 1.2)
    img = np.asarray(p.paint('8A84AA', 'C6C1D9', 'EDEAF5', 'FFFFFF', seed=4, rough=.16, power=.85)).astype(float)
    return picture(on(img[..., :3], '6E6596', veins(img.shape[1], img.shape[0], 41, 22, .035) * .55), img[..., 3] / 255)


@plate
def marble_drape():
    """Cloth cut in marble: hanging folds. Tiles sideways."""
    w, h = 160, 64
    u, v = grid(w, h)
    n = soft_noise(w, h, 22, 7, True)
    f = np.sin((u * 11 + n * .5 + v * .15) * math.tau)
    c = ramp(.52 + f * .33 + np.sin((u * 27 + n) * math.tau) * .08 + (.5 - v) * .1, '7C76A0', 'BAB5D0', 'E8E5F1', 'FFFFFF')
    return picture(on(c, '6E6596', veins(w, h, 51, 18, .035) * .5), np.ones((h, w)))


@plate
def mask_face():
    """The Stoic's face, from the front: 16 x 20 units, cut out."""
    p = Plate(16, 20, 5)
    shape = p.mask(lambda i: i.blob([(8, .6), (12.6, 1.6), (14.9, 5.6), (14.6, 10.4), (12.8, 15.4), (9.8, 18.8), (8, 19.4), (6.2, 18.8), (3.2, 15.4), (1.4, 10.4), (1.1, 5.6), (3.4, 1.6)]))
    p.shape = (shape > .5).astype(float)
    p.raise_(lambda i: i.blob([(8, 1.4), (12.6, 3.4), (13.6, 9), (11.4, 15.6), (8, 18.4), (4.6, 15.6), (2.4, 9), (3.4, 3.4)]), 2.4, 5)
    for s in (-1, 1):
        x = lambda d: 8 + s * d
        p.raise_(lambda i: i.curve([(x(1.3), 7.0), (x(3.2), 6.1), (x(5.6), 6.9)], .75), 1.6, 1.4)
        p.lower(lambda i: i.oval(x(3.4), 8.5, 1.9, 1.1), 1.4, 2.4)
        p.raise_(lambda i: i.oval(x(3.4), 8.7, 1.55, .85), 1.5, 1.3)
        p.lower(lambda i: i.curve([(x(1.8), 8.8), (x(3.4), 9.5), (x(5.0), 8.8)], .34), 1.8, .3)
        p.lower(lambda i: i.oval(x(.85), 12.2, .45, .3), 1.0, .4)
    p.raise_(lambda i: i.line([(8, 6.6), (8, 11.8)], lambda t: 1.0 + .9 * t), 2.2, 1.6)
    p.raise_(lambda i: i.blob([(5.4, 14.8), (7, 14.1), (8, 14.35), (9, 14.1), (10.6, 14.8), (9, 15.9), (8, 16.1), (7, 15.9)]), 1.5, .8)
    p.lower(lambda i: i.line([(5.5, 14.85), (10.5, 14.85)], .3), 1.6, .3)
    img = np.asarray(p.paint('8A84AA', 'C6C1D9', 'EDEAF5', 'FFFFFF', seed=9, rough=.14, power=.8)).astype(float)
    return picture(on(img[..., :3], '6E6596', veins(img.shape[1], img.shape[0], 61, 26, .035) * .5), img[..., 3] / 255)


@plate
def mask_inside():
    p = Plate(16, 20, 5)
    shape = p.mask(lambda i: i.blob([(8, .6), (12.6, 1.6), (14.9, 5.6), (14.6, 10.4), (12.8, 15.4), (9.8, 18.8), (8, 19.4), (6.2, 18.8), (3.2, 15.4), (1.4, 10.4), (1.1, 5.6), (3.4, 1.6)]))
    u, v = grid(p.W, p.H)
    return picture(ramp(.3 + np.hypot(u - .5, v - .5) + soft_noise(p.W, p.H, 9, 2) * .3, '4A4468', '8A84A8', 'C9C4DC'), (shape > .5).astype(float))


# ------------------------------------------------------------------ light and writing

@plate
def script_gold():
    """A strip of voice: gold-white writing running up it, thin at both ends. 16 x 64 units."""
    w, h = 64, 256
    i = script(Ink(h, w, units=(64, 16)), 0, 8, 64, 1.15, 131, 1.8)
    m = np.rot90(i.mask)
    u, v = grid(w, h)
    ends = np.clip(np.minimum(v, 1 - v) * 5, 0, 1)
    c = ramp(m, 'FFD98A', 'FFF1C9', 'FFFFFF')
    return picture(c, np.clip(m + blur(m, 3) * .75 + np.exp(-((u - .5) / .3) ** 2) * .07, 0, 1) * ends)


@moving(2)
@plate
@pieces(16)
def script_flow():
    """The same, but the writing climbs (16 pieces make a round). 16 x 32 units a piece."""
    w, h, n = 48, 96, 16
    long = Ink(h * 2, w, units=(64, 16))
    script(long, 0, 8, 64, 1.1, 133, 1.8)
    m = np.rot90(long.mask)                                             # 2 h high, w wide
    u, v = grid(w, h)
    out = np.zeros((h * n, w, 4), np.uint8)
    ends = np.clip(np.minimum(v * 2.4, (1 - v) * 7), 0, 1)
    for k in range(n):
        s = np.roll(m, -int(round(2 * h * k / n)), axis=0)[:h]
        a = np.clip(s + blur(s, 2.4) * .8, 0, 1) * ends
        out[k * h:(k + 1) * h] = np.asarray(picture(ramp(s * .8 + (1 - v) * .2, 'FFD98A', 'FFF1C9', 'FFFFFF'), a))
    return Image.fromarray(out, 'RGBA')


def _sky_piece(w, h, t, seed=3, stars=70):
    """A piece of the void at time t (0..1, closes on itself): clouds that turn, stars that breathe."""
    u, v = grid(w, h)
    a = math.tau * t
    n = (soft_noise(w, h, w / 4.2, seed, True) * (1 + math.cos(a)) / 2 + soft_noise(w, h, w / 4.2, seed + 7, True) * (1 - math.cos(a)) / 2) * .62 + soft_noise(w, h, w / 11, seed + 2, True) * .38
    m = (soft_noise(w, h, w / 3.2, seed + 3, True) * (1 + math.sin(a)) + soft_noise(w, h, w / 3.2, seed + 9, True) * (1 - math.sin(a))) / 2
    c = ramp(np.clip((n - .42) * 2.0, 0, 1), '05040B', '0E0B22', '2B2160', '6C55C8')
    c = on(c, 'C77BC8', np.clip((m - .66) * 1.5, 0, 1) * np.clip((n - .45) * 3, 0, 1) * .8)
    rnd = np.random.RandomState(seed + 5)
    big = Ink(w, h, units=(w, h), big=4)
    lights = np.zeros((h, w))
    for k in range(stars):
        x, y, r, ph = rnd.rand() * w, rnd.rand() * h, .45 + rnd.rand() ** 3 * 1.0, rnd.rand() * math.tau
        i = int(y), int(x)
        s = .6 + .4 * math.sin(a * (1 + k % 2) + ph)
        lights[i] = max(lights[i], s * min(1, r))
        if r > .95:
            for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0)):
                j = (i[0] + dy) % h, (i[1] + dx) % w
                lights[j] = max(lights[j], s * .55)
    del big
    return on(c, 'FFF6DE', lights)


@moving(5)
@plate
@pieces(8)
def void_stars():
    """What is under the robe of Everlasting. Tiles sideways."""
    return Image.fromarray(np.vstack([np.asarray(picture(_sky_piece(96, 96, k / 8), np.ones((96, 96)))) for k in range(8)]), 'RGBA')


@plate
def void_pool():
    """The same spilled over the ground, gone at its rim."""
    n = 128
    r, a = _polar(n)
    c = _sky_piece(n, n, .2, 23, 110)
    edge_ = .86 + .07 * np.sin(a * 5 + 1) + .05 * np.sin(a * 11)
    rim = np.clip(1 - np.abs(r - edge_ + .05) / .045, 0, 1)
    return picture(on(c, 'CDBBFF', rim * .55), np.clip((edge_ - r) / .16, 0, 1) * .96)


@plate
def halo_rays():
    """Long thin rays round a middle, white: a halo."""
    n = 192
    r, a = _polar(n)
    k = np.abs(((a / math.tau * 28) % 1) * 2 - 1)
    long = .72 + .2 * (np.floor(a / math.tau * 28) % 2) + .08 * (np.floor(a / math.tau * 28) % 4 == 0)
    ray = np.clip(1 - (1 - k) * 3.4 * (.4 + r), 0, 1) * np.clip((long - r) / .3, 0, 1) * (r > .3)
    m = ray * .85 + _rim(r, .31, .018) + _rim(r, .36, .01) * .8 + np.clip(1 - r / .3, 0, 1) ** 1.5 * .35
    return picture(ramp(np.clip(1.2 - r, 0, 1), 'CDBBFF', 'FFF1C9', 'FFFFFF'), np.clip(m, 0, 1))


# ------------------------------------------------------------------ letters and pages

def _paper(w, h, seed, k=1.0):
    u, v = grid(w, h)
    n = soft_noise(w, h, 14, seed) * .6 + soft_noise(w, h, 2.5, seed + 1) * .4
    return ramp(.5 + (n - .5) * .5 * k + (.5 - v) * .12, 'B8A78C', 'E6DAC2', 'FBF5E6')


def _letter(seal, seed, writing=False):
    """12 x 8 units: the back of an envelope and its wax, or its front."""
    w, h = 48, 32
    c = _paper(w, h, seed)
    i = Ink(w, h, units=(12, 8))
    if writing:
        for n in range(3):
            script(i, 3.6, 3.2 + n * 1.45, 6.0 - n * .8, .125, seed + n, 1.9)
        c = on(c, '3A2F74', i.mask)
        stamp = Ink(w, h, units=(12, 8)).poly([(9.0, .9), (11.1, .9), (11.1, 3.0), (9.0, 3.0)])
        c = on(c, '6D59BC', stamp.mask * .85)
        door = Ink(w, h, units=(12, 8)).poly([(9.6, 2.7), (9.6, 1.7), (10.05, 1.25), (10.5, 1.7), (10.5, 2.7)])
        c = on(c, 'F4F0FF', door.mask)
    else:
        flap = Ink(w, h, units=(12, 8)).poly([(0, 0), (12, 0), (6, 5.0)])
        c = c * (1 - (blur(np.roll(flap.mask, 1, 0), 1.2) - flap.mask * .9).clip(0, 1)[..., None] * .5)
        c = c * (1 - flap.mask[..., None] * -.04)
        i.line([(0, 0), (6, 5.0), (12, 0)], .26).line([(0, 8), (4.7, 3.9)], .2).line([(12, 8), (7.3, 3.9)], .2)
        c = on(c, '8A7352', i.mask * .8)
    rim = Ink(w, h, units=(12, 8)).line([(0, 0), (12, 0), (12, 8), (0, 8), (0, 0)], .35)
    c = on(c, '9A8562', rim.mask * .6)
    if seal:
        x, y, r = 6, 4.5, 1.45
        dark, mid, light, shine = seal
        blob = Ink(w, h, units=(12, 8)).blob([(x + r * (1 + .1 * math.sin(a * 3 + seed)) * math.cos(a), y + r * (1 + .12 * math.cos(a * 4)) * math.sin(a)) for a in np.linspace(0, math.tau, 12)[:-1]])
        gy, gx = np.gradient(blur(blob.mask, 1.1))
        c = c * (1 - blur(np.roll(blob.mask, (1, 1), (0, 1)), 1)[..., None] * .35)
        c = mix(c, ramp(.5 + (gx + gy * 1.2) * 3, dark, mid, light, shine), blob.mask)
        mouth = Ink(w, h, units=(12, 8)).curve([(x - .85, y), (x, y - .22), (x + .85, y)], .3).curve([(x - .85, y), (x, y + .55), (x + .85, y)], .3)
        c = on(c, shine, mouth.mask * .75)
    return picture(c, np.ones((h, w)))


RED_WAX, VIOLET_WAX = ('4A0E1A', '9C2434', 'CB4656', 'FFC4BE'), ('241650', '51399C', '7F64D2', 'EDE6FF')


@plate
def letter_red():
    return _letter(RED_WAX, 201)


@plate
def letter_violet():
    return _letter(VIOLET_WAX, 205)


@plate
def letter_front():
    return _letter(None, 211, True)


@plate
def letter_face():
    """The Envoy's face: a letter standing on its end, its seal where a mouth would be. 10 x 14 units."""
    w, h = 80, 112
    c = _paper(w, h, 221, .8)
    fold = Ink(w, h, units=(10, 14)).line([(0, 0), (5, 8.6), (10, 0)], .16).line([(0, 14), (4.1, 7.4)], .12).line([(10, 14), (5.9, 7.4)], .12)
    c = on(c, '8A7352', fold.mask * .75)
    flap = Ink(w, h, units=(10, 14)).poly([(0, 0), (10, 0), (5, 8.6)])
    c = c * (1 - (blur(np.roll(flap.mask, 2, 0), 2) - flap.mask).clip(0, 1)[..., None] * .55)
    i = Ink(w, h, units=(10, 14))
    script(i, 2.7, 3.4, 4.6, .17, 223, 1.8)
    c = on(c, '4B3B8F', i.mask * .85)
    x, y, r = 5, 8.7, 1.9
    blob = Ink(w, h, units=(10, 14)).blob([(x + r * (1 + .09 * math.sin(a * 5)) * math.cos(a), y + r * (1 + .1 * math.cos(a * 4 + 1)) * math.sin(a)) for a in np.linspace(0, math.tau, 14)[:-1]])
    gy, gx = np.gradient(blur(blob.mask, 1.8))
    c = c * (1 - blur(np.roll(blob.mask, (2, 1), (0, 1)), 1.6)[..., None] * .45)
    c = mix(c, ramp(.5 + (gx + gy * 1.2) * 4.6, *RED_WAX), blob.mask)
    lips = Ink(w, h, units=(10, 14)).curve([(x - 1.2, y), (x - .45, y - .42), (x, y - .25), (x + .45, y - .42), (x + 1.2, y)], .26).curve([(x - 1.2, y), (x, y + .75), (x + 1.2, y)], .26).line([(x - 1.0, y + .02), (x + 1.0, y + .02)], .16)
    c = on(c, 'FFC4BE', lips.mask * .85)
    return picture(c, np.ones((h, w)))


@plate
def page_feather():
    """A written page as long as a feather, torn at its tip (above). 8 x 28 units."""
    w, h = 40, 140
    u, v = grid(w, h)
    c = _paper(w, h, 231, .8)
    i = Ink(w, h, units=(8, 28))
    for n in range(15):
        script(i, 1.0, 3.9 + n * 1.62, 5.6 + .5 * math.sin(n * 2.1), .125, 240 + n, 1.9)
    c = on(c, '3A2F74', i.mask * .9)
    shade = np.exp(-((u - .5) / .035) ** 2) * .22 + np.clip((v - .75) * 1.4, 0, 1) * .25
    c = on(c, '6D59BC', shade)
    x = (u - .5) * 8
    y = v * 28
    tip = 1.0 + 3.2 * (np.abs(x) / 3.6) ** 2 + .55 * np.sign(np.sin(x * 5.3)) * (np.abs(x) < 3.4) * .6
    shape = (np.abs(x) < np.minimum(3.9, 1.2 + (28 - y) * .32)) & (y > tip)
    edge_ = shape & ~((np.abs(x) < np.minimum(3.9, 1.2 + (28 - y) * .32) - .32) & (y > tip + .4))
    return picture(on(c, '8E7BD0', edge_ * .75), shape.astype(float))


@plate
def robe_paper():
    """What lies under the Envoy's letters: indigo cloth with folds, a gold hem of writing. Tiles sideways."""
    w, h = 192, 96
    u, v = grid(w, h)
    n = soft_noise(w, h, 24, 7, True)
    f = np.sin((u * 13 + n * .5) * math.tau)
    c = ramp(.42 + f * .3 + (.5 - v) * .1, '100D24', '231C4C', '43357F', '7A67C8')
    i = script(Ink(w, h, units=(96, 48)), 0, 43.4, 96, .52, 251, 1.7)
    band = np.clip(1 - np.abs(v * 48 - 43.4) / 3.3, 0, 1) > 0
    c = on(c, 'C9A85A', band * .35)
    c = on(c, 'FFF1C9', np.clip(i.mask + (np.abs(np.abs(v * 48 - 43.4) - 3.1) < .3), 0, 1) * .95)
    return picture(c, np.ones((h, w)))


# ------------------------------------------------------------------ black robes

@plate
def robe_night():
    """The Attendant's robe: black, its folds a breath of violet; writing along its hem, torn. Tiles sideways."""
    w, h = 256, 160
    u, v = grid(w, h)
    n = soft_noise(w, h, 30, 7, True)
    f = np.sin((u * 14 + n * .6 + np.sin(v * 5) * .03) * math.tau)
    g = np.sin((u * 31 + n * 1.3) * math.tau)
    c = ramp(.3 + f * .24 + g * .08 + soft_noise(w, h, 5, 8, True) * .08, '05040C', '100D22', '29204F', '5545A0')
    i = script(Ink(w, h, units=(128, 80)), 0, 66.0, 128, .62, 261, 1.7)
    c = on(c, '8E7BD0', blur(i.mask, 2.2) * .6)
    c = on(c, 'CDBBFF', i.mask * .92)
    y = v * 80
    c = on(c, '6D59BC', ((np.abs(y - 61.8) < .32) | (np.abs(y - 70.2) < .32)) * .85)
    torn = 76.5 + 2.8 * soft_noise(w, h, 6, 12, True) * np.sign(np.sin(u * math.tau * 23)) - 5 * np.clip(soft_noise(w, h, 13, 14, True) - .55, 0, 1) * 2
    return picture(c, (y < torn).astype(float))


@plate
def stole():
    """A long band of indigo with the seven signs in their metals, one under the other. 8 x 48 units."""
    w, h = 32, 192
    u, v = grid(w, h)
    c = ramp(.45 + (soft_noise(w, h, 6, 3) - .5) * .5, '17132F', '2A2354', '4B3B8F')
    c = on(c, 'E8CD8C', (np.abs(u - .5) > .42) * .95)
    for n, g in enumerate(list(GATES)[:7]):
        size = 20
        m = emblem_mask(g, size)
        y, x = int(8 + n * 24.4), 6
        c[y:y + size, x:x + size] = on(c[y:y + size, x:x + size], GATES[g].light, np.clip(m * 1.2, 0, 1))
    c = on(c, 'E8CD8C', (v > .955) * 1.0)
    return picture(c, np.ones((h, w)))


@plate
def robe_ever():
    """The robe of Everlasting: midnight velvet, stars sewn into it, a broad hem: writing, and the seven signs in their metals. Tiles sideways."""
    w, h = 384, 224
    u, v = grid(w, h)
    n = soft_noise(w, h, 40, 7, True)
    f = np.sin((u * 13 + n * .6 + np.sin(v * 4) * .02) * math.tau)
    c = ramp(.36 + f * .27 + soft_noise(w, h, 5, 8, True) * .08 + (.45 - v) * .16, '07060F', '131029', '2A2359', '5B4AA3')
    rnd = np.random.RandomState(19)
    dots = Ink(w, h, units=(w, h), big=3)
    for _ in range(90):
        x, y = rnd.rand() * w, rnd.rand() ** .8 * h * .78
        dots.dot(x, y, .55 + rnd.rand() * .7)
        if rnd.rand() < .2:
            dots.line([(x - 3, y), (x + 3, y)], .7).line([(x, y - 3), (x, y + 3)], .7)
    c = on(c, 'E8DFFF', dots.mask * .8)
    y = v * 112                                                         # units; 192 round
    i = script(Ink(w, h, units=(192, 112)), 0, 105.4, 192, .56, 271, 1.8)
    script(i, 0, 85.6, 192, .42, 277, 1.8)
    hem = (y > 81.6)
    c = on(c, '17103A', hem * .6)
    for at, t in ((82.2, .5), (89.2, .3), (101.4, .3), (109.4, .5)):
        c = on(c, 'E8CD8C', (np.abs(y - at) < t) * 1.0)
    c = on(c, 'FFF1C9', np.clip(i.mask + blur(i.mask, 2) * .3, 0, 1) * .95)
    for k in range(14):
        g = list(GATES)[k % 7]
        size = 20
        m = emblem_mask(g, size)
        x0, y0 = int((k + .5) / 14 * w - size / 2), int(95.3 / 112 * h - size / 2)
        part = c[y0:y0 + size, x0:x0 + size]
        c[y0:y0 + size, x0:x0 + size] = on(on(part, GATES[g].deep, blur(m, 1.4) * .8), GATES[g].light, m)
    return picture(c, np.ones((h, w)))


@plate
def mantle_ever():
    """Over its shoulders: rows of pointed leaves of velvet edged with gold, writing in each. Tiles sideways."""
    w, h = 256, 64
    u, v = grid(w, h)
    c = ramp(.35 + soft_noise(w, h, 9, 5, True) * .3, '0E0B20', '231C4C', '4B3B8F')
    rim = np.zeros((h, w))
    for row, n in ((0, 16), (1, 16), (2, 16)):
        x = np.abs(((u * n + row * .5) % 1) * 2 - 1)
        low = (row + 1.0) / 3 - .33 * x ** 1.5 * .62
        rim = np.maximum(rim, np.clip(1 - np.abs(v - low) / .024, 0, 1) * (v > row / 3 - .02))
        c = c * (1 - (np.clip(1 - np.abs(v - low - .05) / .06, 0, 1) * .5)[..., None])
    c = on(c, 'F1D79A', rim)
    return picture(c, np.ones((h, w)))


@plate
def tentacle_skin():
    """Round a tentacle, from its root (above) to its tip: wet violet black, suckers along one side. Front = both edges."""
    w, h = 64, 192
    u, v = grid(w, h)
    n = soft_noise(w, h, 9, 3) * .6 + soft_noise(w, h, 3, 4) * .4
    x = (u + .5) % 1 - .5
    c = ramp(.24 + (n - .5) * .5 + np.exp(-((x - .2) / .045) ** 2) * .5 + np.exp(-((x + .27) / .03) ** 2) * .3 + v * .12, '07050F', '1B1233', '43327F', '8F76E0', 'E6DBFF')
    rows = 17
    y = v * rows
    d = np.hypot(((x + .5) % 1 - .5) * 9.0, (y % 1 - .5) * 2 * .8)
    side = np.abs(x) > .40
    belly = np.clip((np.abs(x) - .36) / .05, 0, 1)
    c = on(c, '5A3F8F', belly * .7)
    c = on(c, 'CDBBFF', np.clip(1 - np.abs(np.hypot((np.abs(x) - .5) * 11, (y % 1 - .5) * 2.4) - .72) / .3, 0, 1) * side)
    c = on(c, '120B26', np.clip(1.2 - np.hypot((np.abs(x) - .5) * 11, (y % 1 - .5) * 2.4) / .4, 0, 1) * side)
    del d
    return picture(c, np.ones((h, w)))


# ------------------------------------------------------------------ the philosophical world

@plate
def pool_dim():
    """Dim light on the floor where one stands and thinks: rings that are not quite round, a spiral of small writing."""
    n = 256
    r, a = _polar(n)
    wob = .012 * np.sin(a * 3 + 1) + .008 * np.sin(a * 7)
    c = ramp(np.clip(1.05 - r, 0, 1), '2A2160', '6D59BC', 'CDBBFF', 'FFF6DE')
    m = np.clip(1 - r, 0, 1) ** 1.25 * .62
    for k, at in enumerate((.3, .47, .66, .87)):
        m = m + _rim(r + wob * (1 + k * .4), at, .008) * (.8 - k * .12)
    i = _around(Ink(n, units=(32, 32)), 40, 12.4, .2, 51, nib=1.8)
    _around(i, 26, 8.9, .17, 53, nib=1.8)
    c = on(c, 'F4EEFF', i.mask)
    return picture(c, np.clip(m + i.mask * .8, 0, 1) * (r < .99))


@plate
def shadow_many():
    """One body's shadow and its shoulders; the heads are blades of their own. 16 x 20 units, its feet below."""
    w, h = 96, 120
    i = Ink(w, h, units=(16, 20))
    i.blob([(5.2, 20.4), (4.6, 14), (3.0, 9.6), (3.4, 5.6), (6.2, 3.8), (9.8, 3.8), (12.6, 5.6), (13.0, 9.6), (11.4, 14), (10.8, 20.4)])
    for s in (-1, 1):
        i.curve([(8 + s * 4, 6), (8 + s * 6.6, 9.4), (8 + s * 7.2, 13.4)], 1.5)
        for k in range(3):
            i.line([(8 + s * 7.2, 13.2), (8 + s * (6.4 + k * .8), 15.8 - .3 * k)], .5)
    m = blur(i.mask, 1.2)
    return picture(np.broadcast_to(rgb('05030C'), (h, w, 3)), np.clip(m * 1.25, 0, 1) * .93)


@plate
def shadow_head():
    """A head on its neck, black, a laughing mouth and eyes of light. 10 x 18 units, the neck below."""
    w, h = 60, 108
    i = Ink(w, h, units=(10, 18))
    i.blob([(5, .5), (8.6, 2), (9.4, 5.6), (7.6, 9.4), (5, 10.6), (2.4, 9.4), (.6, 5.6), (1.4, 2)])
    i.curve([(5, 9), (5.6, 13), (4.8, 18.4)], lambda t: 2.2 + .5 * t)
    lit = Ink(w, h, units=(10, 18))
    lit.poly([(1.9, 5.9), (8.1, 5.9), (7.5, 8.0), (6.2, 9.1), (3.8, 9.1), (2.5, 8.0)])
    teeth = Ink(w, h, units=(10, 18))
    for k in range(6):
        teeth.line([(2.3 + k * 1.05, 5.7), (2.3 + k * 1.05, 9.2)], .22)
    teeth.line([(1.9, 7.3), (8.1, 7.3)], .2)
    for s in (-1, 1):
        lit.curve([(5 + s * 2.9, 4.0), (5 + s * 1.9, 3.0), (5 + s * .9, 4.0)], .55)
    glow = np.clip(lit.mask - teeth.mask, 0, 1)
    c = on(np.broadcast_to(rgb('05030C'), (h, w, 3)).astype(float), 'FF5A68', blur(glow, 1.6) * .8)
    return picture(on(c, 'FFE9DC', glow), np.clip(blur(i.mask, .8) * 1.2, 0, 1) * .96)


@plate
def crack_glow():
    """A crack and the light in it, 32 x 32 units: white, tint it."""
    n = 128
    i = Ink(n, units=(32, 32))
    rnd = np.random.RandomState(5)

    def grow(x, y, a, long, wide):
        pts = [(x, y)]
        for _ in range(int(long / 2.2)):
            a += (rnd.rand() - .5) * 1.5
            x, y = x + 2.2 * math.cos(a), y + 2.2 * math.sin(a)
            pts.append((x, y))
        if len(pts) > 1:
            i.line(pts, lambda t: wide * (1 - .8 * t) + .12)
        for p in pts[2::2]:
            if wide > .35 and rnd.rand() < .75:
                grow(*p, a + (1 if rnd.rand() < .5 else -1) * (.6 + rnd.rand() * .5), long * .5, wide * .55)
    for k in range(6):
        grow(16, 16, k * math.tau / 6 + rnd.rand() * .6, 15, 1.15)
    return picture(np.full((n, n, 3), 255.), np.clip(i.mask + blur(i.mask, 2.4) * .8, 0, 1))


@plate
def daylight_grid():
    """The floor of a world without wonder: grey squares that have been measured. 32 x 32 units, thin at its rim."""
    n = 256
    r, _ = _polar(n)
    u, v = grid(n)
    x, y = u * 32, v * 32
    line = np.maximum(np.clip(1 - np.abs((x + .5) % 2 - .5) / .09, 0, 1), np.clip(1 - np.abs((y + .5) % 2 - .5) / .09, 0, 1))
    big = np.maximum(np.clip(1 - np.abs((x + 1) % 8 - 1) / .16, 0, 1), np.clip(1 - np.abs((y + 1) % 8 - 1) / .16, 0, 1))
    c = ramp(.4 + soft_noise(n, n, 30, 3) * .5, '9A9DA3', 'C9CBD0', 'E6E7EA')
    c = on(c, '26282C', np.maximum(line * .85, big))
    return picture(c, np.clip((1 - r) * 5, 0, 1) * (.42 + np.maximum(line * .4, big * .55)))


@plate
def iron_plate():
    """A plain riveted plate, 16 x 16 units: the only thing there is."""
    p = Plate(16, 16, 4)
    p.raise_(lambda i: i.poly([(.5, .5), (15.5, .5), (15.5, 15.5), (.5, 15.5)]), 1.6, .8)
    p.lower(lambda i: i.poly([(3, 3), (13, 3), (13, 13), (3, 13)]), .7, .5)
    p.raise_(lambda i: [i.dot(x, y, .62) for x in (1.8, 8, 14.2) for y in (1.8, 8, 14.2) if (x, y) != (8, 8)], 1.6, .4)
    p.lower(lambda i: i.line([(4.4, 11.6), (11.6, 4.4)], .3), .5, .3)
    return p.paint('2E3034', '5C5F65', '8B8E94', 'B9BCC1', 'E4E5E8', seed=6, rough=.5, grime=('3A342C', '6A5B4A'))


@plate
def ruler():
    """A measuring tape: marks, the long ones at every half. 64 x 4 units; tiles sideways."""
    w, h = 512, 32
    u, v = grid(w, h)
    c = ramp(.55 + (soft_noise(w, h, 16, 3, True) - .5) * .3, 'C9B07A', 'F2DFAE', 'FFF9E6')
    i = Ink(w, h, units=(64, 4), big=4)
    for k in range(128):
        x = k * .5 + .25
        long = 2.7 if k % 16 == 0 else 1.9 if k % 8 == 0 else 1.3 if k % 4 == 0 else .75
        i.line([(x, 0), (x, long)], .13 if k % 8 else .2)
    c = on(c, '2A2354', i.mask)
    c = on(c, 'E0A93A', ((v < .05) | (v > .95)) * .9)
    return picture(c, np.full((h, w), .97))


@plate
def ash_veil():
    """Where colour was: a disc of ash grey, its rim still white. 32 x 32 units."""
    n = 192
    r, a = _polar(n)
    s = soft_noise(n, n, 16, 3) * .6 + soft_noise(n, n, 5, 4) * .4
    c = ramp(s, '55555A', '8E8E94', 'C4C4CA')
    rim = _rim(r + .02 * np.sin(a * 9), .93, .05)
    return picture(on(c, 'F4F4F6', rim), np.clip((.42 + .34 * np.clip(r, 0, 1) ** 2) * (.55 + .7 * s) * (r < .97) + rim * .8, 0, 1))


@plate
def hollow_mark():
    """A ring with nothing in it that has begun to crumble: white, tint it."""
    n = 128
    r, a = _polar(n)
    s = soft_noise(n, n, 6, 3)
    gap = np.clip((s - .32) * 6, 0, 1)
    return picture(np.full((n, n, 3), 255.), np.clip((_rim(r, .84, .06) * gap + _rim(r, .66, .018) * .6 * gap + np.exp(-((r - .8) / .12) ** 2) * .14), 0, 1) * (r < .99))


# ------------------------------------------------------------------ creatures

def _moth_wing(eye_open):
    """The right half of a face, spread over one pair of wings: 16 x 16 units, its body at the left edge (x 0). Tin and pale rose."""
    n = 128
    i = Ink(n, units=(16, 16))
    i.blob([(0, 6.4), (3, 2.6), (8, .6), (13.6, .5), (15.4, 2.6), (14.4, 6), (11.4, 8.6), (6, 9.2), (0, 8.8)])
    i.blob([(0, 7.6), (5, 8), (9.8, 8.6), (11.4, 11), (10.2, 14), (7.4, 15.6), (4.6, 14.6), (2.2, 11.6), (0, 10)])
    u, v = grid(n)
    x, y = u * 16, v * 16
    s = soft_noise(n, n, 10, 3) * .6 + soft_noise(n, n, 3, 4) * .4
    c = ramp(.55 + (s - .5) * .5 + np.exp(-(x / 3) ** 2) * .3, 'C98FA6', 'F0CBD6', 'FFF1EE', 'FFFFFF')
    m = i.mask
    inner = np.clip((blur(m, 5) - .5) * 2.2, 0, 1)
    c = on(c, 'A9627E', (1 - inner) * .7)
    ribs = i.new()
    for a, b in (((0, 7), (14.4, 1.6)), ((0, 7.4), (14, 5)), ((0, 7.8), (11, 8.2)), ((0, 8.6), (10, 13)), ((0, 9.2), (6, 15))):
        ribs.line([a, b], .2)
    c = on(c, 'E9A6BE', ribs.mask * .55)
    face = i.new()
    e = (6.6, 4.7)                                                      # an eye on each fore wing
    if eye_open:
        ball = i.new().oval(*e, 2.5, 1.7)
        c = on(c, '3D1A2C', blur(ball.mask, 2) * .9)
        c = on(c, 'FFF9E8', ball.mask)
        c = on(c, 'B4486E', i.new().oval(e[0] - .3, e[1], 1.35).mask * ball.mask)
        c = on(c, '1B0A14', i.new().oval(e[0] - .3, e[1], .7).mask)
        c = on(c, 'FFFFFF', i.new().oval(e[0] - .75, e[1] - .55, .3).mask)
        face.curve([(3.9, 5.1), (5.4, 3.2), (7.4, 2.9), (9.4, 4.4)], .5)
        for k in range(4):
            face.line([(5.4 + k * 1.1, 3.2 - .1 * k), (5.6 + k * 1.5, 1.7 + .12 * k)], .28)
    else:
        face.curve([(3.9, 4.6), (5.4, 5.7), (7.6, 5.8), (9.4, 4.5)], .55)
        for k in range(5):
            face.line([(4.7 + k * 1.05, 5.5 + .1 * math.sin(k)), (4.6 + k * 1.3, 7.0)], .28)
    face.curve([(3.2, 2.9), (5.8, 1.6), (9.2, 1.9)], .5)                 # brow
    face.curve([(.2, 5), (1.3, 8.4), (.1, 9.1)], .32)                    # half a nose
    c = on(c, '6B2C46', face.mask * .95)
    lips = i.new().blob([(0, 11.0), (1.4, 10.5), (3.7, 11.5), (2.2, 12.7), (0, 13.1)])
    c = on(c, 'C2486A', lips.mask * .95)
    c = on(c, '5E1F38', i.new().curve([(0, 11.8), (1.6, 11.6), (3.6, 11.5)], .28).mask)
    c = on(c, 'F28FA8', blur(i.new().oval(7.8, 9.6, 1.6, 1.0).mask, 3) * .8)
    spots = i.new().dot(12.9, 2.3, .55).dot(11.2, 1.9, .4).dot(9.2, 12.6, .6).dot(8.6, 14.2, .4)
    c = on(c, 'FFFFFF', spots.mask * .9)
    return picture(c, (m > .45).astype(float))


@plate
def moth_wing():
    return _moth_wing(False)


@plate
def moth_wing_awake():
    return _moth_wing(True)


@plate
def owl_feathers():
    """Round the owl: rows of small bronze feathers. Tiles sideways."""
    w, h = 128, 96
    u, v = grid(w, h)
    c = ramp(.4 + (soft_noise(w, h, 12, 3, True) - .5) * .5, '5A3517', '9A6B38', 'D9A763')
    for row in range(9):
        n = 12
        x = np.abs(((u * n + (row % 2) * .5) % 1) * 2 - 1)
        top, low = row / 9 - .02, (row + 1) / 9 + .03 - .09 * x ** 2
        inside = (v > top) & (v < low)
        depth = np.clip((low - v) / .11, 0, 1)
        shade = ramp(.95 - depth * .75 + (x < .12) * .18, '5A3517', 'A8743A', 'E7BB78', 'FFE9BE')
        c = mix(c, shade, inside.astype(float))
    return picture(c, np.ones((h, w)))


@plate
def owl_face():
    """Its two dishes and the lids' shade, 16 x 14 units."""
    w, h = 96, 84
    u, v = grid(w, h)
    x, y = u * 16 - 8, v * 14 - 6.4
    c = ramp(.4 + soft_noise(w, h, 5, 3) * .3, '7E5327', 'C08A4A', 'E7BB78')
    a = np.zeros((h, w))
    for s in (-1, 1):
        r = np.hypot(x - s * 3.5, y)
        t = np.arctan2(y, x - s * 3.5)
        dish = r < 4.3
        c = mix(c, ramp(.9 - r / 7 + .12 * np.sin(t * 22), '6A3F1C', 'C08A4A', 'FFE9BE'), dish.astype(float))
        c = on(c, '3E2413', np.clip(1 - np.abs(r - 4.2) / .35, 0, 1))
        c = on(c, '2A170B', np.clip(1.2 - np.abs(r - 2.3) / .4, 0, 1) * .8)
        a = np.maximum(a, dish)
    a = np.maximum(a, (np.abs(x) < 3.6) & (y < 2) & (y > -5.5))
    return picture(c, a.astype(float))


@plate
def fish_scales():
    """Round the silver fish, its back above in the middle... front = its belly. Tiles sideways."""
    w, h = 96, 128
    u, v = grid(w, h)
    c = ramp(.45 + np.cos((u - .5) * math.tau) * .1, '5F6E90', 'B4C2DC', 'F3F8FF')
    for row in range(16):
        n = 9
        x = np.abs(((u * n + (row % 2) * .5) % 1) * 2 - 1)
        top, low = row / 16, (row + 1.25) / 16 - .03 * x ** 2 * 1.2
        inside = (v > top) & (v < low)
        c = mix(c, ramp(1.0 - np.clip((low - v) * 11, 0, 1) * .8, '6F7EA0', 'C4D0E6', 'FFFFFF'), inside.astype(float))
    c = on(c, '39435E', np.clip(np.cos((u - .5) * math.tau) - .55, 0, 1) * 1.0)       # a dark back
    return picture(c, np.ones((h, w)))


@plate
def fin():
    """A veil of a fin, its root below: rays and stars. 16 x 16 units."""
    n = 96
    u, v = grid(n)
    x, y = (u - .5) * 2, 1 - v
    a = np.arctan2(x, y + .12)
    r = np.hypot(x, y + .12)
    edge_ = .95 + .06 * np.sin(a * 17) - .24 * np.exp(-(a / .16) ** 2)
    inside = (np.abs(a) < .82) & (r < edge_)
    ray = .5 + .5 * np.cos(a * 34)
    c = ramp(.35 + ray * .5 + (1 - r) * .3, '8C9AB6', 'DCE6F5', 'FFFFFF')
    stars = Ink(n, units=(16, 16)).dot(5, 5, .4).dot(10.6, 4, .5).dot(8, 7.6, .35).dot(12, 6.6, .3).dot(3.8, 6.6, .3)
    return picture(on(c, 'FFFFFF', stars.mask), inside * np.clip(.92 - r * .35 + ray * .15, 0, 1))


@plate
def moon_mark():
    """A sickle, 8 x 8 units, white-blue."""
    n = 32
    i = Ink(n, units=(8, 8)).oval(4, 4, 3.2)
    i.cut(i.new().oval(5.4, 3.4, 2.7))
    return picture(np.broadcast_to(rgb('FFFFFF'), (n, n, 3)), i.mask)


@plate
def pie_wing():
    """The magpie's wing or a feather of its tail, its tip above: black that shines blue-green, a white window. 8 x 20 units."""
    w, h = 40, 100
    u, v = grid(w, h)
    x, y = (u - .5) * 8, v * 20
    inside = (np.abs(x) < np.minimum(3.4, .9 + (y - .3) * 1.1)) & (np.abs(x) < 3.4 - (y > 15) * (y - 15) * .3) & (y > .3)
    c = ramp(.3 + np.exp(-((x + 1.2) / .7) ** 2) * .5 + soft_noise(w, h, 9, 3) * .3 - (np.abs(((y * .8 + np.abs(x) * .7) % 1) - .5) < .12) * .15, '05080E', '123040', '2F7384', 'A9F0F4')
    white = (np.abs(x) < 2.1) & (y > 6.5) & (y < 14)
    c = mix(c, ramp(.7 - (np.abs(((y * .8 + np.abs(x) * .7) % 1) - .5) < .14) * .3, '9FD0E0', 'E3F7FD', 'FFFFFF'), white.astype(float))
    c = on(c, '0B1218', (np.abs(x) < .22) * .7)
    return picture(c, inside.astype(float))


@plate
def door_night():
    """The leaf of the tiny door: nearly black wood of nothing, a pale rim, a shut mouth for a lock. 10 x 18 units."""
    w, h = 50, 90
    u, v = grid(w, h)
    c = ramp(soft_noise(w, h, 8, 3) * .7 + soft_noise(w, h, 2.4, 4) * .3, '0B0914', '1A1636', '3B3070')
    rim = Ink(w, h, units=(10, 18)).line([(.7, 17.4), (.7, .7), (9.3, .7), (9.3, 17.4), (.7, 17.4)], .55).line([(2.2, 8.2), (2.2, 2.2), (7.8, 2.2), (7.8, 8.2), (2.2, 8.2)], .3).line([(2.2, 15.8), (2.2, 10.2), (7.8, 10.2), (7.8, 15.8), (2.2, 15.8)], .3)
    c = on(c, 'CDBBFF', rim.mask * .9)
    i = Ink(w, h, units=(10, 18))
    glyph(i, 14, 5, 5.2, .42, 1.8)
    glyph(i, 9, 5, 13, .42, 1.8)
    c = on(on(c, '8E7BD0', blur(i.mask, 1.8) * .8), 'FFF1C9', i.mask)
    return picture(c, np.ones((h, w)))


@plate
def eye_small():
    """An eye that looks out through a crack: white, a slit. 12 x 12 units."""
    n = 60
    r, a = _polar(n)
    c = ramp(np.clip(1.1 - r, 0, 1), '7B4DFF', 'CDBBFF', 'FFF6DE', 'FFFFFF')
    c = on(c, '4B3B8F', _rim(r, .62, .08))
    c = on(c, '05030C', Ink(n, units=(12, 12)).oval(6, 6, .9, 3.6).mask)
    return picture(c, (r < .98).astype(float))


@plate
def tortoise_shell():
    """From above, 16 x 16 units."""
    n = 64
    p = Plate(16, 16, 4)
    for x, y in ((8, 8), (8, 3.4), (8, 12.6), (4, 5.6), (12, 5.6), (4, 10.4), (12, 10.4)):
        p.raise_(lambda i: i.poly([(x + 2.4 * math.cos(a), y + 2.4 * math.sin(a)) for a in np.linspace(0, math.tau, 7)[:-1] + .52]), 1.5, 1.0)
    del n
    return p.paint('3E2413', '7E5327', 'C08A4A', 'E7BB78', seed=8, rough=.4, grime=('2F5A50', '5E9A86'))


@material
def pie_black(seed):
    """The magpie's black: it shines green and blue like oil."""
    t = .22 + np.exp(-((U - .3) / .1) ** 2) * .5 + (noise(5, seed) - .5) * .3
    return solid(t, '05080E', '102A3A', '2F7384', 'A9F0F4')


@material
def pie_white(seed):
    return brushed(seed, '7FA9B8', 'CDE9F2', 'F2FCFF', 'FFFFFF')


@plate
def stolen_word():
    """One gold-white letter and its glow, 10 x 10 units."""
    n = 60
    i = Ink(n, units=(10, 10))
    glyph(i, 9, 5, 5, .72, 1.9)
    return picture(ramp(np.clip(i.mask * .8 + .2, 0, 1), 'FFD98A', 'FFF1C9', 'FFFFFF'), np.clip(i.mask * 1.2 + blur(i.mask, 3) * .8, 0, 1))


@plate
def halo_small():
    """A thin ring of light with short rays, gold."""
    n = 96
    r, a = _polar(n)
    k = np.abs(((a / math.tau * 16) % 1) * 2 - 1)
    m = _rim(r, .62, .05) + np.clip(1 - (1 - k) * 4 * r, 0, 1) * np.clip((.98 - r) / .3, 0, 1) * (r > .62) * .8 + np.exp(-((r - .5) / .3) ** 2) * .12
    return picture(ramp(np.clip(1.3 - r, 0, 1), 'FFB63A', 'FFE08A', 'FFFFFF'), np.clip(m, 0, 1) * (r < .99))


@plate
def book_cover():
    """Black leather with corners of dark gold; a shut eye over a shut mouth. 10 x 14 units."""
    p = Plate(10, 14, 6)
    p.raise_(lambda i: i.poly([(.3, .3), (9.7, .3), (9.7, 13.7), (.3, 13.7)]), 1.2, .8)
    p.lower(lambda i: i.line([(1.4, 1.4), (8.6, 1.4), (8.6, 12.6), (1.4, 12.6), (1.4, 1.4)], .3), 1.0, .4)
    p.raise_(lambda i: i.curve([(2.6, 5.2), (5, 6.9), (7.4, 5.2)], .55).line([(3.4, 6.2), (3.0, 7.2)], .3).line([(5, 6.8), (5, 8.0)], .3).line([(6.6, 6.2), (7.0, 7.2)], .3), 1.6, .5)
    p.raise_(lambda i: i.blob([(3.2, 10.2), (4.4, 9.6), (5, 9.9), (5.6, 9.6), (6.8, 10.2), (5, 11.1)]), 1.4, .5)
    img = np.asarray(p.paint('050309', '110D20', '2A2148', '6D59BC', seed=5, rough=.4)).astype(float)
    w, h = p.W, p.H
    i = Ink(w, h, units=(10, 14))
    for x, y, a, b in ((0, 0, 1, 1), (10, 0, -1, 1), (0, 14, 1, -1), (10, 14, -1, -1)):
        i.poly([(x, y), (x + a * 2.0, y), (x, y + b * 2.0)])
    marks = Ink(w, h, units=(10, 14)).curve([(2.6, 5.2), (5, 6.9), (7.4, 5.2)], .4).blob([(3.4, 10.2), (4.4, 9.8), (5, 10.0), (5.6, 9.8), (6.6, 10.2), (5, 10.9)])
    c = on(img[..., :3], 'A5803C', i.mask * .85)
    return picture(on(c, 'C23A48', marks.mask * .9), np.ones((h, w)))


@plate
def black_page():
    """A page of it: night-black writing round a red word, words crowd at its edges. 10 x 14 units."""
    w, h = 80, 112
    c = ramp(.5 + (soft_noise(w, h, 14, 5) - .5) * .7, 'B09A78', 'DCCBA6', 'F3E8CC')
    i = Ink(w, h, units=(10, 14))
    for n in range(9):
        script(i, 1.1, 1.8 + n * 1.35, 7.8, .15, 300 + n, 2.0)
    c = on(c, '0B0914', i.mask * .95)
    r = Ink(w, h, units=(10, 14))
    glyph(r, 9, 5, 7.2, .46, 2.3)
    c = on(on(c, 'DCCBA6', blur(r.mask, 5) * 2.2), 'B52A34', np.clip(r.mask + blur(r.mask, 2) * .5, 0, 1))
    u, v = grid(w, h)
    return picture(on(c, '4A2A20', np.clip(np.maximum(np.abs(u - .5), np.abs(v - .5)) * 2 - .82, 0, 1) * 2.2), np.ones((h, w)))


@plate
def eye_red():
    """The eye between the pages: 12 x 12 units, its lids drawn in black."""
    n = 72
    u, v = grid(n)
    x, y = (u - .5) * 12, (v - .5) * 12
    lids = 1 - (x / 5.8) ** 2
    inside = (np.abs(y) < 3.7 * np.clip(lids, 0, 1) ** .8) & (lids > 0)
    r = np.hypot(x, y)
    c = ramp(.8 - r / 12, 'B09A78', 'FFF6DE', 'FFFFFF')
    c = on(c, 'B52A34', (r < 2.7) * 1.0)
    c = on(c, 'FF8A70', np.clip(1 - np.abs(r - 1.9) / .35, 0, 1) * .9)
    c = on(c, '05030C', (r < 1.25) * 1.0)
    c = on(c, 'FFFFFF', (np.hypot(x + .8, y + .9) < .5) * 1.0)
    edge_ = blur(inside.astype(float), 1.4)
    return picture(on(c, '0B0914', np.clip(1.5 - edge_ * 1.6, 0, 1)), np.clip(blur(inside.astype(float), 1.0) * 2.2, 0, 1))


@plate
def far_light():
    """A light at the end of a very long way: rings that go into the dark."""
    n = 96
    r, a = _polar(n)
    m = np.exp(-(r / .1) ** 2) * 1.2 + np.exp(-(r / .28) ** 2) * .5 + _rim(r, .42, .03) * .55 + _rim(r, .64, .025) * .35 + _rim(r, .86, .02) * .22
    return picture(ramp(np.clip(1.15 - r, 0, 1), '7B4DFF', 'CDBBFF', 'FFF1C9', 'FFFFFF'), np.clip(m, 0, 1) * (r < .97))
