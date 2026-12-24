"""What the models of key 7 and of Sequence 0 are painted with (highest.py), on top of textures.py, plates.py and textures_higher.py.
The ten sigils and the six creeds are the pictures of the screens (pictures.py), pressed into wax, cut out of light or carved in stone."""
import math

import numpy as np
from PIL import Image

import textures_higher  # noqa: F401  (marble, wax, velvet, letters, pages)
from emblems import GATES, INDIGO, LILAC, NIGHT, VIOLET, VOICE, glyph, script
from emblems import mask as emblem_mask
from highest import moving
from kit import CELL, art, material, plate
from textures import DOOR_H, U, V, Ink, Plate, _around, _polar, _rim, blur, brushed, grid, mix, noise, picture, ramp, soft_noise, solid
from textures_higher import _paper, _sky_piece, on, veins

rgb = art.rgb
TAU = math.tau

# each Great Old One: wax from its shadow to its shine, and its light
OLD = {
    'circle': ('2C3650', '6C7A9C', 'B4C0DA', 'FFFFFF'), 'depravity': ('4A0A18', '94202E', 'D0444E', 'FFC0B4'), 'desire': ('4E1646', '9C3C8A', 'E07CC6', 'FFE0F4'),
    'mist': ('34383F', '72777F', 'B4BAC2', 'FFFFFF'), 'hunger': ('3E140C', '86341C', 'C8683A', 'FFD8A8'), 'supernova': ('6A3608', 'C47A18', 'F8BE48', 'FFFBE0'),
    'decay': ('2C2E0E', '62661F', '9EA440', 'EEF2A0'), 'overseer': ('123A4C', '327E98', '84CCE2', 'FFFFFF'), 'fate': ('5A4012', 'B08A30', 'E8CC78', 'FFFFF0'),
    'ravings': ('2A1B5C', '5A45A8', '9C86E4', 'F4EEFF')}


def sigil_art(id_):
    """64 x 64, RGBA 0..255."""
    from pictures import SIGIL
    return np.asarray(SIGIL[id_]()).astype(float)


def choice_art(id_):
    """32 x 32, RGBA 0..255."""
    from pictures import CHOICE
    return np.asarray(CHOICE[id_]()).astype(float)


def bright(a):
    return (a[..., 0] * .35 + a[..., 1] * .45 + a[..., 2] * .2) / 255 * (a[..., 3] / 255)


def big(a, k):
    return np.kron(a, np.ones((k, k)))


# ------------------------------------------------------------------ seals and halos

def _seal(id_):
    def made():
        a, n = sigil_art(id_), 128
        h = blur(big(bright(a), 2), 1.1)
        u, v = grid(n)
        x, y = u - .5, v - .5
        r, t = np.hypot(x, y) * 2, np.arctan2(y, x)
        rim = .93 + .035 * np.sin(t * 5 + len(id_)) + .02 * np.sin(t * 9 + 2)                  # wax runs out unevenly
        lip = np.clip(1 - np.abs(r - .86) / .1, 0, 1) ** .7
        z = h * 1.5 * (r < .8) + lip * 1.1 + soft_noise(n, n, 12, 5) * .35 - np.clip((r - .9) / .1, 0, 1) * 1.4
        gy, gx = np.gradient(blur(z, .8))
        c = ramp(.42 + (gx + 1.2 * gy) * 2.4 + (.5 - v) * .16 + h * .12, *OLD[id_])
        return picture(c, (r < rim).astype(float))
    made.__name__ = 'seal_' + id_
    return plate(made)


def _halo(id_):
    """Only what shines of a sigil: its ground is taken out, so the head stands in it and not behind a plate."""
    def made():
        a = sigil_art(id_)
        l = bright(a)
        u, v = grid(64)
        r = np.hypot(u - .5, v - .5) * 2
        keep = (l > (.4 if id_ in ('supernova', 'fate', 'circle') else .32)) | (r > .86)
        near = blur(keep.astype(float), 1.0) > .2
        c = np.clip(a[..., :3] * 1.12 + 10, 0, 255)
        return picture(c, (keep | (near & (l > .16) & (r < .86))) * (a[..., 3] > 60))
    made.__name__ = 'halo_' + id_
    return plate(made)


for _id in OLD:
    _seal(_id)
    _halo(_id)

    def _rimmed(seed, colors=OLD[_id]):
        return brushed(seed, *colors)
    _rimmed.__name__ = 'rim_' + _id
    material(_rimmed)


@moving(2, 8)
def halo_flame():
    """A tongue of fire, white: the effect tints it. 12 x 20 units a piece."""
    w, h, n = 24, 40, 8
    u, v = grid(w, h)
    out = np.zeros((h * n, w, 4), np.uint8)
    for k in range(n):
        q = TAU * k / n
        x = u - .5 + .13 * np.sin(v * 7 + q) * (1 - v) + .06 * np.sin(v * 13 - q * 2) * (1 - v)
        wide = .34 * np.clip(v * 1.15, 0, 1) ** .8 * np.clip((1.02 - v) * 6, 0, 1) ** .3
        a = np.clip((wide - np.abs(x)) / .09, 0, 1) * np.clip((v - .04 - .07 * math.sin(q)) * 5, 0, 1)
        core = np.clip((wide * .55 - np.abs(x)) / .1, 0, 1)
        c = ramp(np.clip(core * .7 + v * .4, 0, 1), 'C8C4D4', 'F4F2FA', 'FFFFFF')
        out[k * h:(k + 1) * h] = np.asarray(picture(c, a * (.45 + .5 * core)))
    return Image.fromarray(out, 'RGBA')


# ------------------------------------------------------------------ the envelope

@plate
def sheet_person():
    """The page they turn into: a person made of nothing but lines of writing. 22 x 30 units."""
    w, h = 132, 180
    c = _paper(w, h, 301)
    i = Ink(w, h, units=(22, 30))
    for k in range(17):
        y = 3.2 + k * 1.48
        half = float(np.interp(y, (3, 5, 7.6, 8.4, 9.4, 11, 17, 18.6, 27.5), (1.2, 2.2, 1.9, 1.2, 4.4, 5.6, 5.0, 3.6, 3.3)))
        script(i, 11 - half, y, half * 2, .125, 310 + k, 1.9)
    c = on(c, '33276B', i.mask)
    for x in (22 / 3, 44 / 3):                                         # where it will be folded
        c = on(c, '9A8562', Ink(w, h, units=(22, 30)).line([(x, 0), (x, 30)], .12).mask * .5)
    for y in (10, 20):
        c = on(c, '9A8562', Ink(w, h, units=(22, 30)).line([(0, y), (22, y)], .12).mask * .5)
    rim = Ink(w, h, units=(22, 30)).line([(0, 0), (22, 0), (22, 30), (0, 30), (0, 0)], .4)
    return picture(on(c, '9A8562', rim.mask * .7), np.ones((h, w)))


def _envelope(flap):
    """16 x 11 units: its back. flap: with it, or how it lies open."""
    w, h = 96, 66
    c = _paper(w, h, 321)
    new = lambda: Ink(w, h, units=(16, 11))
    folds = new().line([(0, 11), (6.5, 5.4)], .22).line([(16, 11), (9.5, 5.4)], .22)
    c = on(c, '8A7352', folds.mask * .75)
    if flap:
        tri = new().poly([(0, 0), (16, 0), (8, 6.8)])
        c = c * (1 - (blur(np.roll(tri.mask, 2, 0), 2) - tri.mask).clip(0, 1)[..., None] * .55)
        c = on(c, '8A7352', new().line([(0, 0), (8, 6.8), (16, 0)], .26).mask * .85)
    else:
        inside = new().poly([(0, 0), (16, 0), (8, 6.4)])                # it stands open: the dark in there, and a lining of writing
        lining = script(new(), .6, 1.4, 14.8, .16, 330, 1.9)
        c = on(on(c, INDIGO, inside.mask), '8A76D8', np.minimum(lining.mask, inside.mask))
    rim = new().line([(0, 0), (16, 0), (16, 11), (0, 11), (0, 0)], .4)
    return picture(on(c, '9A8562', rim.mask * .65), np.ones((h, w)))


@plate
def envelope_back():
    return _envelope(True)


@plate
def envelope_open():
    return _envelope(False)


@plate
def envelope_flap():
    """The flap alone, its point down. 16 x 7 units; clear round it."""
    w, h = 96, 42
    c = _paper(w, h, 323)
    tri = Ink(w, h, units=(16, 7)).poly([(0, 0), (16, 0), (8, 6.8)])
    line = Ink(w, h, units=(16, 7)).line([(0, 0), (8, 6.8), (16, 0)], .3)
    return picture(on(c, '8A7352', line.mask * .85), (tri.mask > .4).astype(float))


@plate
def envelope_front():
    """Addressed, in a hand nobody can read, with the stamp of the one who carries it. 16 x 11 units."""
    w, h = 96, 66
    c = _paper(w, h, 325)
    new = lambda: Ink(w, h, units=(16, 11))
    lines = new()
    for n in range(3):
        script(lines, 4.4, 5.0 + n * 1.75, 8.2 - n * 1.1, .15, 340 + n, 1.9)
    c = on(c, '3A2F74', lines.mask)
    c = on(c, '6D59BC', new().poly([(12.4, .9), (15.1, .9), (15.1, 4.1), (12.4, 4.1)]).mask * .9)
    c = on(c, 'F4F0FF', new().poly([(13.1, 3.6), (13.1, 2.2), (13.75, 1.4), (14.4, 2.2), (14.4, 3.6)]).mask)
    mark = new().oval(11.6, 2.4, 1.7, width=.22).line([(8.2, 1.6), (12.6, 1.6)], .18).line([(8.2, 2.4), (12.6, 2.4)], .18).line([(8.2, 3.2), (12.6, 3.2)], .18)
    c = on(c, '4B3B8F', mark.mask * .6)
    rim = new().line([(0, 0), (16, 0), (16, 11), (0, 11), (0, 0)], .4)
    return picture(on(c, '9A8562', rim.mask * .65), np.ones((h, w)))


@plate
def letter_page():
    """What was in it: a page close with writing, one line of it red. 14 x 18 units."""
    w, h = 84, 108
    c = _paper(w, h, 327)
    for k in range(10):
        i = script(Ink(w, h, units=(14, 18)), 1.4, 2.2 + k * 1.5, 11.2 if k % 4 != 3 else 6.4, .125, 350 + k, 1.9)
        c = on(c, 'B52A34' if k == 6 else '33276B', i.mask)
    return picture(c, np.ones((h, w)))


@plate
def streamer():
    """A ribbon of writing with ragged ends, lilac on night. 5 x 24 units, running up."""
    w, h = 30, 144
    i = script(Ink(h, w, units=(24, 5)), 1, 2.5, 21, .3, 361, 1.8)
    m = np.rot90(i.mask)
    u, v = grid(w, h)
    body = np.clip((.42 + .04 * np.sin(v * 9) - np.abs(u - .5)) * 14, 0, 1) * (v < .97 - .12 * np.abs(((u * 3) % 1) * 2 - 1))
    c = on(on(ramp(.4 + soft_noise(w, h, 7, 4) * .5, '1A1636', '2B2160', '4B3B8F'), LILAC, m), 'F2C14A', np.clip(1 - np.abs(np.abs(u - .5) - .4) / .035, 0, 1) * .9)
    return picture(c, body)


# ------------------------------------------------------------------ what the ten send

@plate
def snake_scales():
    """Silver scales: across = round the body, down = along it. Tiles."""
    w, h = 96, 96
    u, v = grid(w, h)
    out = np.zeros((h, w))
    for row in range(9):
        for q in range(9):
            x, y = (q + (row % 2) / 2) / 8, row / 8
            d = np.hypot((u - x) * 8, (v - y) * 8 * .8)
            out = np.maximum(out, np.clip(1.05 - d * 1.3, 0, 1) * (.6 + .4 * np.clip(.5 - (v - y) * 6, 0, 1)))
    belly = np.exp(-((u - .5) / .13) ** 2)
    c = ramp(out * .9 + .1, '3E4866', '8C9ABC', 'DCE4F2', 'FFFFFF')
    return picture(mix(c, ramp(.5 + .5 * np.cos(v * TAU * 8), 'A8A08C', 'EDE6D4', 'FFFFFF'), belly * .0), np.ones((h, w)))


@plate
def bud_skin():
    """A red bud: a paler vein winds round it. 24 x 24 units."""
    n = 96
    u, v = grid(n)
    t = .35 + .3 * np.sin((u * 4 + v * 1.5) * TAU) * .5 + (soft_noise(n, n, 12, 7, True) - .5) * .4 + (1 - v) * .2
    c = ramp(t, '4A0814', '9A1C2E', 'D8484E', 'FF9C88')
    vein = np.clip(1 - np.abs(((u * 4 + v * 1.5) % 1) - .5) / .06, 0, 1)
    return picture(on(c, 'FFD2B8', vein * .7), np.ones((n, n)))


@plate
def bud_petal():
    """Its inside: the root below, the tip above. 8 x 16 units."""
    w, h = 40, 80
    u, v = grid(w, h)
    wide = .5 * np.sin(np.clip(v * .8 + .13, 0, 1) * math.pi) ** .62
    a = (np.abs(u - .5) < wide).astype(float)
    veins_ = np.clip(1 - np.abs(np.abs(u - .5) - .24 * (1 - (v - .5) ** 2)) / .035, 0, 1) + np.clip(1 - np.abs(u - .5) / .03, 0, 1)
    c = on(ramp(.2 + v * .55 + soft_noise(w, h, 7, 3) * .25, 'FFC4B0', 'F07A74', 'C02C40', '5A0C1C'), 'FFE2D0', veins_ * .4)
    return picture(c, a)


@material
def newborn(seed):
    """Skin that has never been outside."""
    return solid(.4 + (noise(7, seed) - .5) * .8 + (.5 - V) * .3, 'D09A94', 'F2CFC4', 'FFF1EA')


@material
def heart_gloss(seed):
    t = .32 + (noise(10, seed) - .5) * .24 + np.exp(-(((U - .3) / .13) ** 2 + ((V - .28) / .18) ** 2)) * .75
    return solid(t, '7E1450', 'D8428A', 'F884B8', 'FFFFFF')


@plate
def heart_skin():
    """Rose and glossy, a shine on its left shoulder. Round the whole heart: across = round it, down = from its front to its back."""
    w, h = 128, 64
    u, v = grid(w, h)
    t = .5 - v * .45 + (soft_noise(w, h, 14, 8, True) - .5) * .25
    shine = np.exp(-(((u - .84) / .05) ** 2 + ((v - .22) / .12) ** 2)) * .8
    return picture(ramp(t + shine, '6A0E44', 'C23078', 'F068A4', 'FFD0E6', 'FFFFFF'), np.ones((h, w)))


@plate
def fog_body():
    """Fog in the shape of somebody: thick above, nothing at the feet. Tiles sideways."""
    w, h = 64, 96
    u, v = grid(w, h)
    n = soft_noise(w, h, 9, 11, True) * .6 + soft_noise(w, h, 4, 12, True) * .4
    return picture(ramp(.35 + n * .7 - v * .15, '7C828C', 'C4CAD2', 'F6F8FA', 'FFFFFF'), np.clip(.78 - v * .72 + (n - .5) * .7, 0, .9))


@plate
def fog_puff():
    n = 64
    r, a = _polar(n)
    m = np.clip(1.05 - r + (soft_noise(n, n, 9, 14) - .5) * .9, 0, 1) * np.clip((1 - r) * 3, 0, 1)
    return picture(ramp(.5 + soft_noise(n, n, 8, 15) * .5, 'A8AEB8', 'DDE1E6', 'FFFFFF'), m ** 1.2 * .7)


@plate
def fog_hole():
    n = 32
    r, a = _polar(n)
    return picture(ramp(np.clip(r, 0, 1), '0A0B10', '1C1F28', '4A4E58'), np.clip((1 - r) * 2.2, 0, .85))


@material
def ivory(seed):
    return solid(.25 + (1 - V) * .7 + (noise(5, seed) - .5) * .3, '8A6A48', 'DCC79A', 'FFF6DE', 'FFFFFF')


@material
def gum(seed):
    t = .3 + (noise(8, seed) - .5) * .5 + np.exp(-((U - .3) / .12) ** 2) * .4
    return solid(t, '3A0C0C', '8A2C22', 'D07A4A', 'FFD0A0')


@plate
def throat():
    """Rings of small teeth all the way down. 2 blocks wide, lying."""
    n = 128
    r, a = _polar(n)
    c = ramp(np.clip(r, 0, 1), '020101', '1C0506', '4A1212', '7A2A1E')
    for k, (at, count) in enumerate(((.84, 26), (.6, 20), (.38, 14))):
        saw = np.abs(((a / TAU * count + k * .5) % 1) * 2 - 1)
        c = on(c, 'F4E6C4', ((r < at) & (r > at - .17 * saw * (1 - k * .15))).astype(float) * (1 - .22 * k))
    return picture(c, (r < .985).astype(float))


@moving(3, 6)
def star_face():
    """The face of a star, white-hot in its cells, orange between them. Tiles sideways."""
    w, h, n = 64, 48, 6
    out = []
    for k in range(n):
        a = TAU * k / n
        m = soft_noise(w, h, 9, 21, True) * (1 + math.cos(a)) / 2 + soft_noise(w, h, 9, 24, True) * (1 - math.cos(a)) / 2
        m = m * .7 + (soft_noise(w, h, 4, 22, True) * (1 + math.sin(a)) + soft_noise(w, h, 4, 26, True) * (1 - math.sin(a))) / 2 * .3
        out.append(np.asarray(picture(ramp(np.clip((m - .28) * 2.1, 0, 1), 'E0641A', 'FFA838', 'FFE690', 'FFFFFF'), np.ones((h, w)))))
    return Image.fromarray(np.vstack(out), 'RGBA')


@plate
def star_swirl():
    """What falls into it: gas on a spiral, violet outside, gold inside. Lying."""
    n = 160
    r, a = _polar(n)
    arms = .5 + .5 * np.cos(a * 3 + np.log(np.maximum(r, .02)) * 6.5)
    m = arms ** 1.6 * np.clip((1 - r) * 2.6, 0, 1) * np.clip((r - .1) * 6, 0, 1) * (.55 + .6 * soft_noise(n, n, 8, 31))
    return picture(ramp(np.clip(1.12 - r * 1.1, 0, 1), '5A2AA8', 'C060D8', 'FF9A3A', 'FFE890', 'FFFFFF'), np.clip(m * 1.3, 0, 1))


@plate
def rot_skin():
    """What a hand looks like when it has been dead for years: olive, blotched, open here and there. Across = round, down = toward the wrist."""
    w, h = 96, 96
    n, k = soft_noise(w, h, 15, 41, True), soft_noise(w, h, 5, 42, True)
    c = ramp(.25 + n * .45 + (k - .5) * .3, '34361A', '666A36', '92965A', 'C6C88C')
    c = on(c, '6A4452', np.clip((soft_noise(w, h, 17, 43, True) - .55) * 3, 0, .5))
    hole = np.clip((soft_noise(w, h, 9, 44, True) - .83) * 12, 0, 1)
    rim = np.clip(blur(hole, 2.2) * 2.4, 0, 1)
    c = on(on(c, '1A1008', rim * .85), 'D8D0AC', np.clip(hole * 1.5 - .35, 0, 1))
    return picture(c, np.ones((h, w)))


@material
def bone(seed):
    return solid(.4 + (1 - V) * .3 + (noise(6, seed) - .5) * .5, '7A7048', 'C9C196', 'F0EAC8', 'FFFFF0')


@material
def nail(seed):
    return solid(.2 + np.exp(-((U - .35) / .12) ** 2) * .7, '14120A', '34301C', '6E6840')


@material
def cap(seed):
    return solid(.35 + (noise(5, seed) - .5) * .7 + (1 - V) * .3, '4A1E30', '8E485E', 'C88496', 'FFE0DC')


@material
def slime_green(seed):
    return solid(.3 + np.exp(-((U - .32) / .12) ** 2) * .6 + (noise(6, seed) - .5) * .3, '46520F', '86921F', 'C4CE4A', 'F8FFB8')


@material
def glass_blue(seed):
    from textures import lit_glass
    return lit_glass(seed, '1E5A72', '4AA0BC', 'BCEEFA', .92)


def _drawing(draw, w, h, seed):
    """White lines on the blue of a plan: somebody who has been measured, from the front."""
    S = 5
    W, H = w * S, h * S
    u, v = grid(W, H)
    new = lambda: Ink(W, H, units=(w, h))
    c = ramp(.45 + (soft_noise(W, H, 16, seed) - .5) * .5 - np.hypot(u - .5, v - .5) * .4, '071826', '0E3448', '17546E')
    net = new()
    for k in range(0, w + 1, 2):
        net.line([(k, 0), (k, h)], .06)
    for k in range(0, h + 1, 2):
        net.line([(0, k), (w, k)], .06)
    c = on(c, '4AA0BC', net.mask * .55)
    body, lines, marks = new(), new(), new()
    draw(body, lines, marks)
    c = on(on(c, '2E7E98', body.mask * .7), 'E8FBFF', np.clip(lines.mask + blur(lines.mask, 2) * .4, 0, 1))
    return picture(on(c, 'FFD860', marks.mask), np.ones((H, W)))


@plate
def picture_person():
    """20 x 32 units."""
    def draw(body, lines, marks):
        shapes = [[(7, 3.5), (13, 3.5), (13, 9.5), (7, 9.5)], [(6.6, 10), (13.4, 10), (13.4, 19.6), (6.6, 19.6)], [(3.4, 10), (6.2, 10), (6.2, 19.4), (3.4, 19.4)], [(13.8, 10), (16.6, 10), (16.6, 19.4), (13.8, 19.4)],
                  [(6.8, 20), (9.8, 20), (9.8, 29.4), (6.8, 29.4)], [(10.2, 20), (13.2, 20), (13.2, 29.4), (10.2, 29.4)]]
        for s in shapes:
            body.poly(s)
            lines.line(s + s[:1], .32)
        lines.line([(8.2, 6.4), (9.4, 6.4)], .5).line([(10.6, 6.4), (11.8, 6.4)], .5).line([(8.6, 8.6), (11.4, 8.6)], .3).line([(6.6, 10), (13.4, 19.6)], .1).line([(13.4, 10), (6.6, 19.6)], .1)
        marks.line([(18.4, 3.5), (18.4, 29.4)], .22).line([(17.6, 3.5), (19.2, 3.5)], .22).line([(17.6, 29.4), (19.2, 29.4)], .22).line([(3.4, 31), (16.6, 31)], .22).line([(3.4, 30.4), (3.4, 31.6)], .22).line([(16.6, 30.4), (16.6, 31.6)], .22)
    return _drawing(draw, 20, 32, 51)


@plate
def picture_beast():
    """Anything that goes on four legs, from the side. 24 x 20 units."""
    def draw(body, lines, marks):
        shapes = [[(6.4, 6), (19, 6), (19, 13), (6.4, 13)], [(1.8, 3.4), (7.6, 3.4), (7.6, 9.4), (1.8, 9.4)], [(7, 13), (9.6, 13), (9.6, 17.6), (7, 17.6)], [(15.8, 13), (18.4, 13), (18.4, 17.6), (15.8, 17.6)], [(10.2, 13), (12, 13), (12, 17), (10.2, 17)], [(13.4, 13), (15.2, 13), (15.2, 17), (13.4, 17)]]
        for s in shapes:
            body.poly(s)
            lines.line(s + s[:1], .3)
        lines.line([(3.2, 5.8), (4.4, 5.8)], .5).line([(19, 7), (21.4, 5.4)], .3).line([(1.8, 8), (3.6, 8)], .3)
        marks.line([(1.8, 18.9), (19, 18.9)], .22).line([(1.8, 18.3), (1.8, 19.5)], .22).line([(19, 18.3), (19, 19.5)], .22).line([(22.4, 6), (22.4, 17.6)], .22).line([(21.8, 6), (23, 6)], .22).line([(21.8, 17.6), (23, 17.6)], .22)
    return _drawing(draw, 24, 20, 53)


# ------------------------------------------------------------------ the Formless Door, vast

@material
def door_stone(seed):
    """Nearly white and very old."""
    n = noise(11, seed) * .6 + noise(3, seed + 5) * .4
    c = ramp(.5 + (n - .5) * .8, '8C84AE', 'C4BEDC', 'EDE9F8', 'FFFFFF')
    return picture(on(c, '564C80', veins(CELL, CELL, seed + 9, 14, .035) * .7), np.ones((CELL, CELL)))


@material
def door_stone_dark(seed):
    return solid(.3 + noise(8, seed) * .6, '3A3262', '6A6098', 'A49CC8')


@plate
def jamb_script():
    """The side of the frame: writing cut deep into pale stone, night in its lines. 6 x 48 units, running up."""
    p = Plate(48, 6, 5)
    p.raise_(lambda i: i.poly([(0, .3), (48, .3), (48, 1), (0, 1)]).poly([(0, 5), (48, 5), (48, 5.7), (0, 5.7)]), 1.4, .8)
    m = p.mask(lambda i: script(i, .6, 3, 46.8, .36, 401, 1.8))
    p.z -= 1.6 * blur(m, .7)
    p.light(m, '2B2160', .95)
    pic = p.paint('7A729C', 'BDB6D6', 'EDE9F8', 'FFFFFF', seed=5, rough=.34)
    return pic.transpose(Image.ROTATE_90)


@plate
def leaves_sky():
    """Both leaves in one: 34 x 52 units of night, seven gates in seven small fields, and across them a mouth that is still shut."""
    p = Plate(34, 52, 5)
    for s in (0, 17):
        p.raise_(lambda i: i.poly([(s + .5, .6), (s + 16.5, .6), (s + 16.5, 51.4), (s + .5, 51.4)]), 1.0, 1.2)
        p.lower(lambda i: i.poly([(s + 1.8, 2), (s + 15.2, 2), (s + 15.2, 50), (s + 1.8, 50)]), 1.7, 1.0)
    gold = p.mask(lambda i: [i.line([(s + 2.5, 2.7), (s + 14.5, 2.7), (s + 14.5, 49.3), (s + 2.5, 49.3), (s + 2.5, 2.7)], .5) for s in (0, 17)])
    p.z += gold * 1.0
    p.color(gold, '6B4512', 'C89030', 'FFE08A', 'FFFBE0')
    text = p.mask(lambda i: [script(i, s + 3.6, y, 9.8, .24, 410 + k * 3 + s, 1.9) for s in (0, 17) for k, y in enumerate((38.4, 41.2, 44.0, 46.8))])
    p.light(blur(text, 2), 'A78BFA', .35)
    p.light(text, 'CDBBFF', .95)
    lips = p.mask(lambda i: i.curve([(3.4, 26), (9, 21.6), (13.6, 19.8), (17, 21.4), (20.4, 19.8), (25, 21.6), (30.6, 26)], 1.5).curve([(3.4, 26), (10, 31.4), (17, 33.2), (24, 31.4), (30.6, 26)], 1.7).curve([(4.6, 26), (11, 25.2), (17, 26.4), (23, 25.2), (29.4, 26)], .7))
    full = p.mask(lambda i: i.poly(art.smooth([(3.4, 26), (9, 21.6), (13.6, 19.8), (17, 21.4), (20.4, 19.8), (25, 21.6), (30.6, 26)]) + art.smooth([(30.6, 26), (24, 31.4), (17, 33.2), (10, 31.4), (3.4, 26)])))
    p.z += blur(full, 7) * 5 + lips * .6
    p.color(full, '3B2A78', '6D59BC', 'A78BFA', 'EDE6FF')
    p.light(lips, 'FFF1C9', .75)
    for k, g in enumerate(list(GATES)[:7]):
        x, y = ((5.4, 7.6), (9.0, 13.6), (12.6, 7.6), (17, 13.9), (21.4, 7.6), (25, 13.6), (28.6, 7.6))[k]
        ring = p.mask(lambda i: i.oval(x, y, 2.5, width=.45))
        p.z += ring
        p.color(ring, GATES[g].dark, GATES[g].mid, GATES[g].shine)
        size = int(3.4 * 5)
        m = np.zeros((p.H, p.W))
        a, b = int(y * 5 - size / 2), int(x * 5 - size / 2)
        m[a:a + size, b:b + size] = emblem_mask(g, size)
        p.light(blur(m, 1.4), GATES[g].glow, .5)
        p.light(m, GATES[g].light, .95)
    p.lower(lambda i: i.line([(17, 0), (17, 52)], .5), 3, .5)
    return p.paint('0B0820', '1C1544', '35297A', '7664C8', seed=8, rough=.3, power=.7)


@plate
def leaves_back():
    """The same from behind: planks of night, iron bands. 34 x 52 units."""
    p = Plate(34, 52, 4)
    for k in range(9):
        p.lower(lambda i: i.line([(k * 4.25, 0), (k * 4.25, 52)], .4), 1.4, .6)
    for y in (6, 26, 46):
        band = p.raise_(lambda i: i.line([(.8, y), (33.2, y)], 2.6), 1.6, .8)
        p.color(np.clip(band, 0, 1), '3A3262', '8A7ED0', 'E3D8FF')
        p.raise_(lambda i: [i.dot(x, y, .6) for x in range(3, 34, 4)], 1.2, .5)
    return p.paint('08061A', '15103A', '2B2160', '4B3B8F', seed=9)


@moving(4, 8)
def door_night():
    """What is behind it: 34 x 52 units of the void, and it turns."""
    w, h = 68, 104
    u, v = grid(w, h)
    out = []
    for k in range(8):
        c = np.asarray(_sky_piece(w, h, k / 8, 61, 60))
        far = np.exp(-(((u - .5) / .3) ** 2 + ((v - .52) / .24) ** 2))
        out.append(np.asarray(picture(on(c, 'FFF1C9', far * (.42 + .06 * math.sin(TAU * k / 8))), np.ones((h, w)))))
    return Image.fromarray(np.vstack(out), 'RGBA')


@plate
def lips_sky():
    """The lips of the mouth in the door: down = from their outer edge over the crest to the inside; lit by what they say."""
    w, h = 96, 24
    u, v = grid(w, h)
    crease = .5 + .5 * np.cos(TAU * (u * 23 + .35 * np.sin(u * 40)))
    crown = np.exp(-((v - .42) / .2) ** 2) * (.62 + .38 * (1 - np.abs(u - .5) * 2))
    c = ramp(.16 + crown * .74 - crease * .16 * np.clip(1.2 - np.abs(v - .45) * 2, 0, 1) + (soft_noise(w, h, 9, 71) - .5) * .16, '2B1C66', '6D55C4', 'A78BFA', 'D9C8FF', 'FFF4DC')
    c = on(c, 'FFF1C9', np.exp(-((v - .73) / .07) ** 2) * .9)
    return picture(on(c, '1A1240', np.clip((v - .82) * 8, 0, 1) * .9), np.ones((h, w)))
