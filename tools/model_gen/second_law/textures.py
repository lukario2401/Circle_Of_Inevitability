"""The materials (32 x 32, shared by all, 2 texture pixels a model pixel) and the plates (pictures) of the Second Law models.
Sickly, never bloody: yellow-green, swollen blue-black, paper, red ink, rust, dust.
"""
import math

import numpy as np

from kit import CELL, art, material, plate, text

Ink, blur, edge, flat, glow, metal, picture, ramp, soft_noise, stack = (
    getattr(art, n) for n in ('Ink', 'blur', 'edge', 'flat', 'glow', 'metal', 'picture', 'ramp', 'soft_noise', 'stack'))

GREEN, GREEN_LIGHT, GREEN_DARK = 'B7C23A', 'E4EA8E', '6F7A22'
BRUISE, BRUISE_DARK, BRUISE_LIGHT = '2A3144', '171B28', '55607C'
PAPER, PAPER_LIGHT, PAPER_DARK, RED, RED_DARK = 'E9E0C8', 'F8F2E0', 'C6B892', 'A8322C', '742019'
DUST, DUST_LIGHT, DUST_DARK, RUST, RUST_LIGHT, RUST_DARK = '9A917F', 'C9C0AC', '5E574B', '9A5528', 'C98148', '5A2F18'
INK, SKIN = '2B2A33', 'B9B48E'

V, U = (np.mgrid[0:CELL, 0:CELL] + .5) / CELL


def grid(w, h=None):
    h = h or w
    v, u = np.mgrid[0:h, 0:w]
    return (u + .5) / w, (v + .5) / h


def noise(scale, seed):
    return soft_noise(CELL, CELL, scale, seed)


def solid(t, *colors, alpha=1.0):
    return picture(ramp(t, *colors), np.broadcast_to(alpha, t.shape).astype(float))


def mix(under, over, mask):
    return under * (1 - mask[..., None]) + over * mask[..., None]


def wood_grain(seed, *colors, across=False):
    a, b = (V, U) if across else (U, V)
    lines = .5 + .5 * np.sin((a * 7 + noise(11, seed) * 1.5 + b * .4) * math.tau)
    return solid(lines * .4 + noise(3, seed + 1) * .35 + .1, *colors)


# ------------------------------------------------------------------ materials

@material
def green(seed):
    return solid(noise(6, seed) * .8 + .1, GREEN_DARK, GREEN, GREEN_LIGHT)


@material
def green_dark(seed):
    return solid(noise(6, seed), '3F471A', GREEN_DARK, '8D992D')


@material
def slime(seed):
    """Wet and half clear."""
    shine = np.exp(-((U - .3) / .1) ** 2) * .5
    return solid(noise(7, seed) * .6 + shine + .15, GREEN_DARK, GREEN, 'F3F6C2', alpha=.82)


@material
def bruise(seed):
    return solid(noise(7, seed), BRUISE_DARK, BRUISE, BRUISE_LIGHT)


@material
def black(seed):
    return solid(noise(6, seed), '0B0D12', '15181F', '232834')


@material
def iron(seed):
    return solid(.4 + noise(8, seed) * .4 + (noise(2, seed) - .5) * .2, '2C2F36', '565B63', '8E949B')


@material
def rust(seed):
    return solid(noise(4, seed) * .7 + noise(1.5, seed) * .3, RUST_DARK, RUST, RUST_LIGHT)


@material
def lead(seed):
    return solid(noise(9, seed) * .7 + (1 - V) * .3, '34383F', '5B616B', '8A919C')


@material
def brass(seed):
    return solid(.35 + noise(8, seed) * .45 + (1 - V) * .15, '6E5522', 'A8863A', 'E0C376')


@material
def gold(seed):
    return solid(noise(7, seed), 'C79A2E', 'F0CE62', 'FFF3BE')


@material
def wood(seed):
    return wood_grain(seed, '3E2917', '6B4827', '94693C')


@material
def wood_dark(seed):
    return wood_grain(seed, '1F130C', '3B2517', '5A3B25')


@material
def wood_red(seed):
    """The stamp's turned handle, varnished."""
    shine = np.exp(-((U - .28) / .12) ** 2) * .45
    return solid(noise(6, seed) * .4 + shine + .15, '35130E', '6E2A1C', 'B55E3C')


@material
def rubber(seed):
    return solid(noise(5, seed), '5E1713', '8E2620', 'B8453B')


@material
def red_ink(seed):
    return solid(noise(5, seed), RED_DARK, RED, 'C9524A')


@material
def ink(seed):
    return solid(noise(5, seed), '1B1A22', INK, '45434F')


@material
def paper(seed):
    return solid(.5 + noise(7, seed) * .4 + (noise(2, seed) - .5) * .15, 'CBBE9C', PAPER, PAPER_LIGHT)


@material
def paper_edge(seed):
    return solid((V * 16 % 1 > .5) * .5 + noise(3, seed) * .5, 'B3A47E', 'DCD0B2')


@material
def manila(seed):
    return solid(.4 + noise(8, seed) * .5, 'A98F55', 'CDB277', 'E6D09C')


@material
def canvas(seed):
    y, x = np.mgrid[0:CELL, 0:CELL]
    return solid(((x + y) % 2) * .15 + noise(8, seed) * .6 + .1, '7D7657', 'AAA27C', 'CFC8A4')


@material
def pillow(seed):
    return solid(noise(8, seed) * .7 + (1 - V) * .3, 'A9A688', 'D8D5BD', 'F1EFDF')


@material
def blanket(seed):
    """Coarse grey-blue wool, a darker thread every so often."""
    y, x = np.mgrid[0:CELL, 0:CELL]
    return solid(((x + y) % 2) * .12 + noise(7, seed) * .6 + (x % 8 == 0) * -.15 + .15, '343C44', '566069', '7D8890')


@material
def glass(seed):
    streak = np.exp(-((U + V * .4 - .5) / .08) ** 2)
    return picture(ramp(streak, 'A9C6C2', 'F4FFFF'), .28 + streak * .55)


@material
def wet(seed):
    """Colourless drops: the effect tints them."""
    shine = np.exp(-((U - .3) / .1) ** 2) * .5
    return solid(noise(7, seed) * .5 + shine, '9AA0A4', 'DDE3E6', 'FFFFFF', alpha=.88)


@material
def milk(seed):
    return solid(noise(7, seed) * .6 + (1 - V) * .4, 'C6D3D8', 'EEF4F4', 'FFFFFF')


@material
def phantom(seed):
    """Where a body was a moment ago."""
    return solid(noise(6, seed), '4A5478', '7C88B4', 'C3CBEA', alpha=.5)


@material
def cork(seed):
    return solid(noise(2, seed), '6E5434', '9B7A4F', 'BE9C6C')


@material
def skin_sick(seed):
    return solid(noise(8, seed) * .7 + .1, '7F7C5C', SKIN, 'D8D4AF')


@material
def mask(seed):
    """A face with nobody in it: pale wax."""
    return solid(noise(9, seed) * .6 + .3, 'A79F86', 'D9D2B8', 'F3EEDB')


@material
def mask_in(seed):
    return solid(noise(7, seed), '4A4438', '6B6452', '8A826C')


@material
def hollow(seed):
    """Nothing at all."""
    return solid(noise(7, seed), '050508', '0B0C12', '141722')


@material
def husk(seed):
    crack = (np.abs(noise(6, seed) - .5) < .04) * -.6
    return solid(noise(3, seed) * .5 + noise(9, seed + 1) * .5 + crack, DUST_DARK, DUST, DUST_LIGHT)


@material
def dust(seed):
    return solid(noise(3, seed), '6F6858', DUST, 'B5AB97')


@material
def bone(seed):
    return solid(noise(6, seed), 'A39B82', 'D2CBB2', 'EFE9D6')


@material
def stone(seed):
    return solid(noise(3, seed) * .6 + noise(9, seed) * .4, '55585A', '7E8183', 'A3A6A6')


@material
def leaf_dead(seed):
    return solid(noise(5, seed), '4C3A1E', '7C6231', 'A98C4C')


@material
def fly_body(seed):
    return solid(noise(6, seed) * .5 + np.exp(-((U - .35) / .1) ** 2) * .5, '0D1013', '1E2A2A', '4D7A62')


@material
def eye_red(seed):
    return solid(noise(4, seed), '9C3A2E', 'C96A50', 'E6A184')


# ------------------------------------------------------------------ plates: the disease

@plate
def blister():
    """From its top (yellow-green, tight and wet) down to the swollen blue-black skin round it, whose edge thins out."""
    w, h = 48, 24
    u, v = grid(w, h)
    n = soft_noise(w, h, 5, 4, True) - .5
    t = v + n * .16
    c = ramp(np.clip(t * 1.05, 0, 1), 'F7F8CF', 'DDE47A', GREEN, '8E9430', '5A5A4E', BRUISE, '232A3C')
    wet = np.exp(-(((u - .16) / .07) ** 2 + ((v - .3) / .14) ** 2)) + .5 * np.exp(-(((u - .27) / .03) ** 2 + ((v - .22) / .08) ** 2))
    c = mix(c, art.rgb('FFFFF0'), np.clip(wet, 0, 1) * .85)
    veins = (np.abs(soft_noise(w, h, 4, 9, True) - .5) < .035) * (v > .5) * .5
    c = mix(c, art.rgb('6B3A4A'), veins)
    return picture(c, np.where(v > .8, np.clip((1.06 - v) / .2 + n * .8, 0, 1), 1.0))


@plate
def fold():
    """Swollen skin, stretched: pale on top, bruised in the crease."""
    w, h = 32, 16
    u, v = grid(w, h)
    n = soft_noise(w, h, 5, 14, True) - .5
    shine = np.exp(-(((u - .2) / .08) ** 2 + ((v - .3) / .15) ** 2)) * .7
    c = mix(ramp(v + n * .2, 'E4DFBE', 'CFC79E', 'AFA678', '7C7560', BRUISE_LIGHT), art.rgb('FFFFF0'), shine)
    return picture(c, np.clip((1.06 - v) / .16, 0, 1))


@plate
def spore():
    """One lump of a cloud of spores: lit from above, thin at the poles, with darker grains in it."""
    w, h = 32, 24
    u, v = grid(w, h)
    n, g = soft_noise(w, h, 7, 21, True), np.random.RandomState(5).rand(h, w)
    c = ramp(1 - v * .9 + (n - .5) * .5, '4F571C', '8A9430', GREEN, 'DCE27C')
    c = mix(c, art.rgb('2F3518'), (g > .93) * .8)
    c = mix(c, art.rgb('F6F8C8'), (g < .05) * .7)
    return picture(c, .5 + n * .3)


@plate
def smoke_dark():
    """The same, blue-black."""
    w, h = 32, 24
    u, v = grid(w, h)
    n, g = soft_noise(w, h, 7, 33, True), np.random.RandomState(6).rand(h, w)
    c = ramp(1 - v * .9 + (n - .5) * .5, BRUISE_DARK, BRUISE, BRUISE_LIGHT, '8D9AB4')
    return picture(mix(c, art.rgb(GREEN), (g > .95) * .7), .5 + n * .3)


@plate
def rolling():
    """Round the low wave of spores: its crest bright, its foot dark and thin. The same on all of its six sides."""
    w, h = 32, 16
    u, v = grid(w, h)
    n, g = soft_noise(w, h, 6, 41, True), np.random.RandomState(8).rand(h, w)
    c = ramp(.25 + n * .85, '4F571C', '8A9430', GREEN, 'E2E88A')
    return picture(mix(c, art.rgb('2F3518'), (g > .92) * .8), .58 + n * .4)


def ring_field(size):
    u, v = grid(size)
    x, y = u * 2 - 1, v * 2 - 1
    return np.hypot(x, y), np.arctan2(y, x)


@plate
def aura_edge():
    """Mould creeping on the floor up to a clear, ragged edge at the very rim."""
    size = 256
    r, a = ring_field(size)
    n = soft_noise(size, size, 9, 51)
    fine = soft_noise(size, size, 3, 52)
    ragged = .955 + .03 * np.sin(a * 23 + 2 * np.sin(a * 5)) + (n - .5) * .03
    rim = np.exp(-((r - ragged) / .014) ** 2)
    creep = np.clip((r - .52) / .44, 0, 1) ** 2.2 * (r < ragged)
    spots = (n > .62) * (fine > .45) * np.clip((r - .3) / .5, 0, 1) * (r < ragged - .02)
    c = ramp(rim * .9 + fine * .3, GREEN_DARK, GREEN, 'EEF29E')
    c = mix(c, art.rgb(BRUISE), (spots > .1) * .75)
    return picture(c, np.maximum(rim * .95, np.maximum(creep * (.18 + .3 * n), spots * .75)))


@plate
def haze():
    """An upright breath of haze: thick at the floor, gone at its top. It goes on sideways without a seam."""
    w, h = 64, 32
    u, v = grid(w, h)
    n = soft_noise(w, h, 10, 61, True)
    lift = np.clip(v * 1.25 - .25 + (n - .5) * .7, 0, 1)
    return picture(ramp(n * .7 + v * .2, GREEN_DARK, GREEN, GREEN_LIGHT), lift ** 1.6 * .5)


@plate
def stain():
    """Something spilt here and it is not water: a dark rim, a paler, wet middle and small bubbles."""
    size = 96
    r, a = ring_field(size)
    n = soft_noise(size, size, 12, 71)
    shape = .72 + .1 * np.sin(a * 3 + 1) + .07 * np.sin(a * 7) + (n - .5) * .22
    inside = r < shape
    rim = np.exp(-((r - shape + .05) / .05) ** 2)
    c = ramp(.75 - r * .6 + (n - .5) * .5 - rim * .5, '3F471A', GREEN_DARK, GREEN, 'D9DF78')
    ink_ = Ink(size, units=(96, 96), big=4)
    rnd = np.random.RandomState(4)
    for _ in range(16):
        t, d = rnd.rand() * math.tau, rnd.rand() ** .6 * 30
        ink_.oval(48 + d * math.cos(t), 48 + d * math.sin(t), 1.2 + rnd.rand() * 2.2, width=.9)
    for _ in range(12):                                               # drops flung round it
        t, d = rnd.rand() * math.tau, 38 + rnd.rand() * 8
        ink_.dot(48 + d * math.cos(t), 48 + d * math.sin(t), .8 + rnd.rand() * 1.4)
    b = ink_.mask
    c = mix(c, art.rgb('EDF1A8'), b * inside)
    return picture(c, np.maximum(inside * (.82 + rim * .15), b * .9))


@plate
def splat():
    """A gob that has burst on something: arms flung out, thick and wet in the middle."""
    size = 64
    i = Ink(size, units=(64, 64))
    i.oval(32, 32, 12)
    rnd = np.random.RandomState(12)
    for k in range(11):
        t = math.tau * k / 11 + rnd.rand() * .3
        long = 16 + rnd.rand() * 13
        end = (32 + long * math.cos(t), 32 + long * math.sin(t))
        i.line([(32, 32), end], lambda q: 8 - 6 * q)
        i.dot(*end, 1.6 + rnd.rand() * 1.8)
    return stack(edge(i.mask, '3F471A', .9), metal(i.mask, '5F691F', '98A433', 'C9D24E', 'F8FAD0', r=2.5))


@plate
def fly_wing():
    i = Ink(16, 16)
    i.blob([(8, 15), (2.5, 9), (3, 3), (8, .8), (13, 3), (13.5, 9)])
    veins = Ink(16, 16).line([(8, 15), (5, 4)], .7).line([(8, 15), (8, 2)], .7).line([(8, 15), (11, 4)], .7)
    return stack(flat(i.mask, 'CFDDD6', .5), flat(veins.mask * i.mask, '4B5A58', .8))


@plate
def blanket_top():
    """The blanket from above: wool, a stripe at each end, and what the sick have left on it."""
    w, h = 40, 64
    u, v = grid(w, h)
    y, x = np.mgrid[0:h, 0:w]
    c = ramp(((x + y) % 2) * .1 + soft_noise(w, h, 7, 81) * .6 + .15, '343C44', '566069', '7D8890')
    stripe = ((np.abs(v - .12) < .03) | (np.abs(v - .2) < .012) | (np.abs(v - .9) < .03)).astype(float)
    c = mix(c, art.rgb('A39B72'), stripe * .85)
    for cx, cy, r, s in ((.34, .4, .2, 1), (.68, .62, .15, 2), (.52, .25, .1, 3), (.25, .78, .11, 4)):
        d = np.hypot((u - cx) * w / 40, (v - cy) * h / 40) + (soft_noise(w, h, 5, 80 + s) - .5) * .12
        c = mix(c, art.rgb(GREEN_DARK), np.clip((r - d) / .05, 0, 1) * .55)
        c = mix(c, art.rgb('C3C74E'), np.exp(-((d - r) / .025) ** 2) * .85)
    return picture(c, np.ones((h, w)))


@plate
def heat():
    """Air over something feverish: three wavering ribbons, thinning upward."""
    w, h = 48, 48
    u, v = grid(w, h)
    out = np.zeros((h, w))
    for k, x in enumerate((.22, .5, .78)):
        mid = x + .07 * np.sin(v * 11 + k * 2)
        out = np.maximum(out, np.exp(-((u - mid) / (.035 + .02 * v)) ** 2) * np.clip((v - .04 * k) * 1.6, 0, 1) * np.clip((1 - v) * 9, 0, 1))
    return stack(glow(out, 2, 'E08A3C', .5), picture(ramp(out, 'C9622E', 'F0A050', 'FFF0C0'), out))


@plate
def flush():
    """A hot cheek."""
    r, _ = ring_field(16)
    return picture(np.broadcast_to(art.rgb('C8503C'), (16, 16, 3)), np.clip(1 - r, 0, 1) ** .8 * .75)


@plate
def bubble():
    """A thin bubble with a bright rim: hung on three crossed sheets."""
    size = 32
    r, a = ring_field(size)
    rim = np.exp(-((r - .86) / .09) ** 2)
    wet = np.exp(-(((r - .6) / .14) ** 2 + ((a + 2.2) / .45) ** 2))
    return picture(ramp(rim * .5 + wet, 'A9C4B4', 'DDEBC0', 'FFFFFF'), (r < .95) * (.18 + rim * .7 + wet * .8))


@plate
def veins():
    """Vessels standing out under the skin, forking; bruise-blue, a rupture bright in the middle."""
    i = Ink(48, units=(48, 48))
    rnd = np.random.RandomState(9)

    def grow(x, y, a, width, left):
        pts = [(x, y)]
        for _ in range(4):
            a += (rnd.rand() - .5) * .9
            x, y = x + math.cos(a) * left / 4, y + math.sin(a) * left / 4
            pts.append((x, y))
        i.line(pts, lambda t: width * (1 - .45 * t))
        if left > 6:
            for s in (-1, 1):
                grow(x, y, a + s * (.4 + rnd.rand() * .4), width * .62, left * .62)
    for k in range(5):
        grow(24, 24, math.tau * k / 5 + .3, 4, 11)
    r, _ = ring_field(48)
    return stack(edge(i.mask, BRUISE_DARK, .8), picture(ramp(1.15 - r * 1.2, '4A5484', '6A5C96', 'B4688C', 'FFE0C8'), np.clip(i.mask * 1.4, 0, 1)))


@plate
def glare():
    """Hard daylight: a white disc with short, pointed rays."""
    size = 64
    i = Ink(size, units=(64, 64))
    for k in range(12):
        t, long = math.tau * k / 12, 30 if k % 2 == 0 else 22
        s = .13
        i.poly([(32 + 14 * math.cos(t - s * 1.4), 32 + 14 * math.sin(t - s * 1.4)), (32 + long * math.cos(t), 32 + long * math.sin(t)),
                (32 + 14 * math.cos(t + s * 1.4), 32 + 14 * math.sin(t + s * 1.4))])
    i.oval(32, 32, 11.5)
    r, _ = ring_field(size)
    return stack(glow(i.mask, 4, 'FFD870', .5), picture(ramp(1.25 - r * 1.3, 'E8A030', 'FFD860', 'FFFFFF'), i.mask))


# ------------------------------------------------------------------ plates: Rot

def apple_skin(stage):
    w, h = 64, 32
    u, v = grid(w, h)
    n, f = soft_noise(w, h, 7, 91 + stage, True), soft_noise(w, h, 3, 92, True)
    fresh = ramp(.2 + v * .4 + n * .4, 'D8B24A', 'B5392B', '8C2A20')
    if stage == 0:                                                     # one brown spot with a paler ring
        c, spots = fresh, ((.15, .45, .13), (.62, .6, .07))
    elif stage == 1:
        c, spots = mix(fresh, ramp(n, '6A4A22', '8F7034'), np.full((h, w), .55)), ((.15, .45, .22), (.45, .3, .13), (.7, .6, .18), (.92, .3, .1))
    elif stage == 2:
        c, spots = ramp(n, '3A2A18', '5B4424', '7C6438'), ((.2, .4, .2), (.55, .55, .25), (.85, .35, .16))
    else:
        c, spots = ramp(f * .6 + n * .4, '3B372F', '6F6858', '9A917F'), ()
    for x, y, r in spots:
        du = np.minimum(np.abs(u - x), 1 - np.abs(u - x)) * 2
        d = np.hypot(du, v - y) + (f - .5) * .08
        c = mix(c, ramp(f, '3A2514', '5E3E1E'), np.clip((r - d) / .04, 0, 1))
        c = mix(c, art.rgb('C9C8A0' if stage == 2 else 'A98A4A'), np.exp(-((d - r) / .025) ** 2) * .7)
        if stage == 2:
            c = mix(c, art.rgb('DDE0C4'), (d < r * .7) * (f > .5) * .85)      # mould on it
    holes = np.ones((h, w))
    if stage == 3:
        holes = 1.0 * (n > .3)
    return picture(c, holes)


for _stage in range(4):
    plate(lambda s=_stage: apple_skin(s))
    from kit import PLATES
    PLATES[f'apple_{_stage}'] = PLATES.pop('<lambda>')


@plate
def crust():
    """A patch of what used to be skin: grey, cracked into plates whose edges curl and flake."""
    size = 48
    r, a = ring_field(size)
    n, f = soft_noise(size, size, 8, 101), soft_noise(size, size, 4, 102)
    shape = .8 + .08 * np.sin(a * 5) + .06 * np.sin(a * 9 + 1) + (n - .5) * .25
    cells = np.random.RandomState(3).rand(16, 2) * 2 - 1
    x, y = r * np.cos(a), r * np.sin(a)
    d = np.sort(np.array([np.hypot(x - p, y - q) for p, q in cells]), 0)
    crack = np.clip(1 - (d[1] - d[0]) / .07, 0, 1)
    lit = np.clip((d[1] - d[0]) * 2.2, 0, 1)
    c = ramp(lit * .6 + f * .4, DUST_DARK, '8D8271', DUST_LIGHT, 'E4DCC8')
    c = mix(c, art.rgb('2E241C'), crack)
    c = mix(c, art.rgb(RUST), np.clip((r - shape + .22) / .2, 0, 1) * .75)
    return picture(c, np.clip((shape - r) / .05, 0, 1))


# ------------------------------------------------------------------ plates: the Office

def sheet_of_paper(w, h, seed=0, worn=.5):
    u, v = grid(w, h)
    n = soft_noise(w, h, 9, 111 + seed)
    rim = np.minimum(np.minimum(u, 1 - u) * w, np.minimum(v, 1 - v) * h)
    c = ramp(.45 + n * .5 - np.exp(-rim / 2) * worn, 'BBAA80', PAPER, PAPER_LIGHT)
    return picture(c, np.ones((h, w)))


def written(ink_, x0, x1, y0, lines, gap=3.0, width=1.0, seed=1):
    """Handwriting too small to read: dashes of words."""
    rnd = np.random.RandomState(seed)
    for k in range(lines):
        x, y, end = x0, y0 + k * gap, x1 - (rnd.rand() * (x1 - x0) * .5 if k == lines - 1 else rnd.rand() * 2)
        while x < end:
            long = min(end - x, 1.6 + rnd.rand() * 5)
            ink_.line([(x, y), (x + long, y)], width)
            x += long + 1.8
    return ink_


def form(extra=None, seed=0):
    """A form: a heading in red, fields, lines. In units of 48 x 64."""
    w, h = 96, 128
    new = lambda: Ink(w, h, (48, 64), 4)
    red = new().line([(6, 7), (30, 7)], 2.6).line([(6, 11), (22, 11)], 1.2)
    lines = written(new(), 6, 42, 17, 4, seed=seed + 1)
    boxes = new()
    for y in (31, 38):
        boxes.line([(6, y), (42, y), (42, y + 5), (6, y + 5), (6, y)], .8)
    lines = written(lines, 8, 34, 33.5, 1, seed=seed + 5)
    lines = written(lines, 8, 30, 40.5, 1, seed=seed + 6)
    lines.curve([(26, 57), (29, 53), (31, 58), (34, 54), (37, 57), (42, 55)], .9)
    lines.line([(25, 59), (43, 59)], .7)
    seal = new().oval(12, 54, 6, width=1.3).oval(12, 54, 3)
    return stack(sheet_of_paper(w, h, seed), flat(boxes.mask, '7A6F58', .8), flat(lines.mask, INK, .85), flat(red.mask, RED), flat(seal.mask, RED, .8), *(extra(new) if extra else ()))


@plate
def sheet_filed():
    """Its lower half is left free for the clock."""
    w, h = 96, 128
    new = lambda: Ink(w, h, (48, 64), 4)
    head = text(new(), 'FILED', 24, 8.5, 1.3)
    line = new().line([(5, 15.5), (43, 15.5)], 1).line([(5, 60), (43, 60)], .8)
    body = written(new(), 6, 42, 20, 2, seed=3)
    return stack(sheet_of_paper(w, h, 1), flat(head.mask, INK), flat(line.mask, RED), flat(body.mask, INK, .8))


def stamped(word, color, light, k, angle):
    def extra(new):
        frame, c, s = new(), math.cos(math.radians(angle)), math.sin(math.radians(angle))
        wide, high = len(word) * 6 * k / 2 + 1.4, 5.6 * k
        box = [(24 + x * c - y * s, 31 + x * s + y * c) for x, y in ((-wide, -high), (wide, -high), (wide, high), (-wide, high), (-wide, -high))]
        back = new().poly(box[:4])
        frame.line(box, 1.9)
        text(frame, word, 24, 31, k, angle, 1.08)
        rough = soft_noise(96, 128, 3, 7) * .5 + soft_noise(96, 128, 12, 8) * .5
        return [flat(back.mask, PAPER_LIGHT, .72), flat(frame.mask * (rough > .27), color)]
    return form(extra, 2)


@plate
def sheet_denied():
    return stamped('DENIED', 'B22A22', 'E07A70', 1.22, -24)


@plate
def sheet_approved():
    return stamped('APPROVED', '24414E', '6F8FA0', .92, -24)


@plate
def clock():
    size = 32
    new = lambda: Ink(size, units=(32, 32))
    face, rim, ticks = new().oval(16, 16, 14.5), new().oval(16, 16, 14, width=2.6), new()
    for k in range(12):
        t = math.tau * k / 12
        a, b = 11.4, 8.4 if k % 3 == 0 else 9.8
        ticks.line([(16 + a * math.cos(t), 16 + a * math.sin(t)), (16 + b * math.cos(t), 16 + b * math.sin(t))], 1.8 if k % 3 == 0 else .9)
    return stack(flat(face.mask, 'FBF7EA'), flat(ticks.mask, INK), metal(rim.mask, '4A3A18', '8C6E30', 'C9A558', 'F4E2A8', r=.8))


@plate
def folder():
    """The cover of a file."""
    w, h = 48, 60
    new = lambda: Ink(w, h, (48, 60), 6)
    u, v = grid(w, h)
    c = ramp(.4 + soft_noise(w, h, 9, 121) * .5 - v * .15, 'A98F55', 'CDB277', 'E6D09C')
    fold = new().line([(3, 0), (3, 60)], 1)
    return stack(picture(c, np.ones((h, w))), flat(fold.mask, '8A733F', .6))


@plate
def label():
    w, h = 60, 30
    new = lambda: Ink(w, h, (60, 30), 6)
    rim = new().line([(1.4, 1.4), (58.6, 1.4), (58.6, 28.6), (1.4, 28.6), (1.4, 1.4)], 2)
    lines = written(text(new(), 'PENDING', 30, 11.5, 1.25, bold=1.1), 7, 53, 22.5, 1, width=1.6, seed=4)
    return stack(sheet_of_paper(w, h, 12, .2), flat(rim.mask, RED), flat(lines.mask, INK))


@plate
def name_plate():
    """What stands on a secretary's desk."""
    w, h = 80, 22
    new = lambda: Ink(w, h, (80, 22), 6)
    u, v = grid(w, h)
    c = ramp(.35 + soft_noise(w, h, 10, 131) * .3 + (1 - v) * .3 + np.exp(-((u * 3 + v * .6 - 1.1) / .16) ** 2) * .4, '6E5522', 'A8863A', 'D9BA6A', 'FFF0BC')
    rim = new().line([(2.4, 2.4), (77.6, 2.4), (77.6, 19.6), (2.4, 19.6), (2.4, 2.4)], 1)
    words = text(new(), 'SECRETARY', 40, 11, 1.32, bold=1.12)
    return stack(picture(c, np.ones((h, w))), flat(rim.mask, '4A3812', .8), flat(words.mask, '241808'))


@plate
def seal():
    """The stamp's print: a double ring of marks round a pen that crosses a louse. In red ink, worn."""
    size = 128
    new = lambda: Ink(size, units=(128, 128), big=4)
    i = new().oval(64, 64, 60, width=5).oval(64, 64, 41, width=2.4)
    words = 'SECRETARY ' * 2
    for k, letter in enumerate(words):
        t = 360 * k / len(words)
        a = math.radians(t - 90)
        text(i, letter, 64 + 50.5 * math.cos(a), 64 + 50.5 * math.sin(a), 1.9, t, 1.15)
    body = new().oval(64, 66, 13, 18).oval(64, 45, 8, 7)              # a louse, six legs
    for s in (-1, 1):
        for y, dy in ((56, -8), (66, 1), (76, 10)):
            body.line([(64 + s * 12, y), (64 + s * 21, y + dy * .5), (64 + s * 26, y + dy + 6)], 3)
        body.curve([(64 + s * 4, 39), (64 + s * 9, 33), (64 + s * 15, 32)], 2)
    cut = new()
    for y in (58, 66, 74):
        cut.line([(53, y), (75, y)], 1.8)
    m = np.clip(i.mask + np.clip(body.mask - cut.mask, 0, 1), 0, 1)
    rough = soft_noise(size, size, 3, 7) * .45 + soft_noise(size, size, 14, 9) * .55
    return flat(m * np.clip((rough - .1) * 7, 0, 1), RED, .95)


@plate
def seal_mirrored():
    """The rubber's own face."""
    from PIL import ImageOps
    back = picture(ramp(soft_noise(128, 128, 9, 3), '5E1713', '7E201A'), np.ones((128, 128)))
    return stack(back, ImageOps.mirror(flat(np.asarray(seal())[..., 3] / 255.0, 'D8645A', .9)))


def person(new, x, y, k, i=None):
    i = i or new()
    i.oval(x, y - 3.4 * k, 2.7 * k)
    return i.blob([(x - 5 * k, y + 5 * k), (x - 4.4 * k, y + 1.4 * k), (x, y - .2 * k), (x + 4.4 * k, y + 1.4 * k), (x + 5 * k, y + 5 * k), (x, y + 5 * k)])


def chart_picture(top):
    """One box of an organisation chart: someone's outline and two lines about them."""
    w, h = 48, 32
    new = lambda: Ink(w, h, (48, 32), 6)
    rim = new().line([(1.2, 1.2), (46.8, 1.2), (46.8, 30.8), (1.2, 30.8), (1.2, 1.2)], 2)
    who = person(new, 12, 17, 1.75)
    lines = written(new(), 24, 43, 9, 3, 6, 1.8, 7 if top else 3)
    extra = [flat(new().oval(36, 22, 6.5, width=1.8).oval(36, 22, 3).mask, RED, .9)] if top else []
    return stack(sheet_of_paper(w, h, 3 + top, .3), flat(rim.mask, RED if top else INK), flat(who.mask, RED_DARK if top else BRUISE), flat(lines.mask, INK, .85), *extra)


@plate
def chart_card():
    return chart_picture(False)


@plate
def chart_top():
    return chart_picture(True)


HOLE = [(0, -21), (5.5, -19), (7, -14), (11, -9), (10, -2), (12.5, 5), (10, 12), (11.5, 18), (6, 23), (0, 22), (-6, 24.5), (-11, 18), (-9.5, 11), (-12.5, 4), (-9.5, -4),
        (-11, -10), (-6, -15), (-5, -20)]


@plate
def page_torn():
    """A page of rules with a hole torn through it, big enough for a person: pale fibres round the tear."""
    w, h = 96, 144                                                    # 32 x 48 model pixels
    new = lambda: Ink(w, h, (32, 48), 4)
    jag = np.random.RandomState(2)
    pts = [(16 + x * .82 + (jag.rand() - .5) * .9, 25.5 + y * .82) for x, y in art.smooth(HOLE, 4, True)]
    hole = new().poly(pts).mask
    white = blur(hole, 2.2) > .12
    head = new().line([(4, 2.6), (20, 2.6)], 1.3).line([(4, 4.8), (13, 4.8)], .5)
    lines = written(new(), 2.6, 29.6, 7.4, 26, 1.5, .42, 5)
    marks = new()
    for y in (9.5, 21.5, 35):
        marks.oval(1.6, y, .45)
    page = stack(sheet_of_paper(w, h, 6), flat(lines.mask, INK, .8), flat(marks.mask, RED), flat(head.mask, RED), flat(white.astype(float), 'FFFBEE', .95))
    a = np.asarray(page).astype(float).copy()
    a[..., 3] *= hole < .5
    return picture(a[..., :3], a[..., 3] / 255)


@plate
def scrap():
    """What was torn out."""
    a = np.asarray(form()).astype(float)[8:72, 8:72].copy()
    r, t = ring_field(64)
    a[..., 3] *= r < .78 + .12 * np.sin(t * 5) + .08 * np.sin(t * 11)
    return picture(a[..., :3], a[..., 3] / 255)


@plate
def dossier_left():
    """The left page of a file: a portrait, clipped on, ringed in red."""
    w, h = 40, 52
    new = lambda: Ink(w, h, (40, 52), 6)
    photo = new().poly([(9, 7), (31, 7), (31, 33), (9, 33)])
    who = person(new, 20, 21, 2.3)
    crown = new().poly([(14, 11.5), (14, 7.6), (17, 9.8), (20, 6.4), (23, 9.8), (26, 7.6), (26, 11.5)])
    ring = new().curve([(20, 3), (33, 9), (35, 23), (27, 36), (13, 36), (5, 24), (7, 9), (17, 3.6), (28, 5)], 1.7)
    lines = written(new(), 6, 34, 41, 3, 3.4, 1.1, 8)
    return stack(sheet_of_paper(w, h, 8), flat(photo.mask, '8F8871'), flat(who.mask * photo.mask, INK), flat(crown.mask, 'D9BA6A'), flat(lines.mask, INK, .85), flat(ring.mask, RED))


@plate
def dossier_right():
    """The right page: whom it commands, as a small chart."""
    w, h = 40, 52
    new = lambda: Ink(w, h, (40, 52), 6)
    lines = new().line([(20, 12), (20, 19), (8, 19), (8, 25)], 1.2).line([(20, 19), (20, 25)], 1.2).line([(20, 19), (32, 19), (32, 25)], 1.2)
    box = new().poly([(14, 5), (26, 5), (26, 12), (14, 12)])
    low = new()
    for x in (8, 20, 32):
        low.poly([(x - 4.4, 25), (x + 4.4, 25), (x + 4.4, 31), (x - 4.4, 31)])
    words = written(new(), 5, 35, 37, 4, 3.4, 1.1, 11)
    arrow = new().line([(32, 33), (32, 47)], 1.8).line([(28.5, 43), (32, 47.6), (35.5, 43)], 1.8)
    return stack(sheet_of_paper(w, h, 9), flat(lines.mask, INK), flat(box.mask, RED), flat(low.mask, BRUISE), flat(words.mask, INK, .8), flat(arrow.mask, RED))


@plate
def ring_ink():
    """A name ringed in red, by hand, twice round."""
    i = Ink(64, units=(64, 64))
    pts = [(32 + (25 + 1.6 * math.sin(t * 1.7)) * math.cos(t) * (1 + .04 * math.cos(t * .9)), 32 + (25 + 2 * math.cos(t * 1.3)) * math.sin(t)) for t in np.linspace(-2, 9.6, 90)]
    i.line(pts, lambda t: 3.2 - 1.4 * abs(t - .4))
    return flat(i.mask * (soft_noise(64, 64, 3, 5) > .2), RED)


# ------------------------------------------------------------------ plates: Corruption

def face(new, grin=0.0, dead=False):
    """Eyes, brows and mouth of a face on a 32 x 32 sheet; grin 0..1 pulls the mouth too wide."""
    eyes, line = new(), new()
    for s in (-1, 1):
        eyes.oval(16 + s * 6, 13, 3 + grin * .6, 2 + grin * 1.6)
        line.curve([(16 + s * 2.6, 9 - grin * 2), (16 + s * 6, 7.4 + grin), (16 + s * 10, 9.4 - grin * 3)], 1.2)
    line.line([(16, 13), (15, 19), (17, 19.4)], .9)
    if grin:
        line.curve([(16 - 8 - 3 * grin, 20 - 2 * grin), (10, 25 + grin), (16, 26.4 + grin), (22, 25 + grin), (24 + 3 * grin, 20 - 2 * grin)], 1.6)
        for x in range(9, 25, 3):
            line.line([(x, 24), (x, 27)], .7)
    else:
        line.line([(12, 24.6), (20, 24.6)], 1.4)
    return eyes, line


@plate
def face_worn():
    """The face it had: calm, a little sad. Thin as a sheet."""
    new = lambda: Ink(32, 32, (32, 32))
    eyes, line = face(new)
    skin = picture(ramp(.35 + soft_noise(32, 32, 8, 141) * .6, 'A08F72', 'CDBB9A', 'E8DBBE'), np.ones((32, 32)))
    whites = flat(eyes.mask, 'F3EEDD')
    pupils = flat(new().oval(10, 13.2, 1.3).oval(22, 13.2, 1.3).mask, '2A2A33')
    return stack(skin, whites, pupils, flat(line.mask, '5B4A38'))


@plate
def face_under():
    """The one behind it: grey-green, eyes empty, a grin too wide."""
    new = lambda: Ink(32, 32, (32, 32))
    eyes, line = face(new, 1.0)
    skin = picture(ramp(.2 + soft_noise(32, 32, 6, 142) * .8, '4C5540', '7C8660', 'A9B27E'), np.ones((32, 32)))
    return stack(skin, flat(blur(eyes.mask, 1.2), BRUISE_DARK, .9), flat(eyes.mask, '050508'), flat(new().dot(10.4, 13.4, .7).dot(21.6, 13.4, .7).mask, 'DCE27C'), flat(line.mask, '10131C'))


@plate
def back_of_face():
    """The inside of a peeled face."""
    n = soft_noise(32, 32, 6, 143)
    return picture(ramp(n, '6B5A48', '8F7D64', 'AD9C80'), np.ones((32, 32)))


@plate
def husk_skin():
    """What is left when nothing holds it up: grey, cracked, holes in it."""
    w, h = 64, 64
    n, f = soft_noise(w, h, 9, 151, True), soft_noise(w, h, 3, 152, True)
    crack = np.abs(n - .5) < .03
    c = ramp(f * .5 + n * .5, DUST_DARK, DUST, DUST_LIGHT)
    return picture(mix(c, art.rgb('2A2620'), crack * .8), 1.0 * (n > .2))


@plate
def zigzag():
    """A fright: three jagged strokes standing up."""
    i = Ink(32, 24, (32, 24))
    for x, h in ((6, 13), (16, 21), (26, 13)):
        y0 = 23
        i.line([(x, y0), (x + 2.4, y0 - h * .35), (x - 1.6, y0 - h * .6), (x + 1, y0 - h)], lambda t: 3 - 1.8 * t)
    return stack(edge(i.mask, BRUISE_DARK), flat(i.mask, 'EDE7B4'))


# ------------------------------------------------------------------ signs, made solid with extrude()

SIGNS = {}


def sign(fn):
    SIGNS[fn.__name__] = fn
    plate(fn)
    return fn


def small(w=20, h=None):
    h = h or w
    return lambda: Ink(w, h, (w, h))


def finish(mask, *colors, line=BRUISE_DARK, r=.8):
    """A shape with a dark outline, lit from the upper left."""
    pad = mask
    return stack(edge(pad, line), metal(pad, *colors, r=r))


@sign
def spiral():
    new = small(24)
    i = new()
    pts = [(12 + (1 + t * .95) * math.cos(t), 12 + (1 + t * .95) * math.sin(t)) for t in np.linspace(0, 10, 70)]
    return finish(i.line(pts, 1.9).mask, '6A5A86', '9A84B8', 'CDBDE0', 'F2EAFB')


@sign
def ear():
    new = small(28)
    i = new().blob([(7, 9), (10, 3.6), (17, 2.6), (22, 7), (21.4, 13), (17.6, 17), (16, 22), (12, 25.4), (8.4, 23.4), (8.8, 18), (7, 14)])
    inner = new().curve([(10.4, 10.6), (12.4, 6.6), (17, 6), (18.8, 9.4), (17, 13), (13.6, 13.6), (13.4, 17), (12, 20)], 2.1)
    bar = new().line([(3.4, 24.6), (24.6, 3.4)], 2.4)
    line = np.maximum(i.mask, bar.mask)
    return stack(finish(line, 'A08E68', 'D2C39A', 'EEE4C4', 'FFFBE8', r=1.2), flat(inner.mask, '5B4C36'), edge(bar.mask, 'F3EEDC', .9), flat(bar.mask, RED))


@sign
def cross_rotten():
    """A healing cross, one half already black."""
    new = small(20)
    i = new().poly([(7.6, 2), (12.4, 2), (12.4, 7.6), (18, 7.6), (18, 12.4), (12.4, 12.4), (12.4, 18), (7.6, 18), (7.6, 12.4), (2, 12.4), (2, 7.6), (7.6, 7.6)])
    good = np.asarray(finish(i.mask, '4E7A3A', '7FB45A', 'B4DC88', 'EAFBD0'), float)
    bad = np.asarray(finish(i.mask, '1B1E2A', '333B52', '5A6586', '96A2C0'), float)
    u, v = grid(20)
    side = (u + v * .35 + (soft_noise(20, 20, 3, 5) - .5) * .35 > .62)[..., None]
    line = np.abs(u + v * .35 + (soft_noise(20, 20, 3, 5) - .5) * .35 - .62) < .035
    c = np.where(side, bad, good)
    c[..., :3] = mix(c[..., :3], art.rgb(GREEN), line * .9)
    return picture(c[..., :3], c[..., 3] / 255)


@sign
def question():
    new = small(16, 20)
    i = new().curve([(3.6, 6), (5, 2.8), (8.4, 2.2), (12, 4), (12, 7.6), (8.6, 10), (8, 13)], 2.8).dot(8, 17, 1.7)
    return finish(i.mask, '8B8674', 'B9B49E', 'DDD9C6', 'FBFAF0')


@sign
def exclaim():
    new = small(12, 20)
    i = new().poly([(3.4, 1.6), (8.6, 1.6), (7.4, 12.4), (4.6, 12.4)]).dot(6, 16.4, 2)
    return finish(i.mask, '8E8A34', 'C9C64A', 'ECE88A', 'FFFFE0')


@sign
def turning_back():
    """An arrow that comes round again."""
    new = small(24)
    i = new().arc(12, 12, 8, 8, -30, 235, 2.7).poly([(15.2, 1.6), (23, 5.6), (14.8, 10.4)])
    return finish(i.mask, GREEN_DARK, '98A433', GREEN, GREEN_LIGHT)


@sign
def bolt():
    new = small(16, 24)
    i = new().poly([(9.6, 1), (3, 12.4), (7.2, 12.4), (4.8, 23), (13, 9.4), (8.8, 9.4), (12.6, 1)])
    return finish(i.mask, 'C9B030', 'F2E25A', 'FFF7B0', 'FFFFFF', line='3C4460')


@sign
def mask_hollow():
    """A face with nothing behind it."""
    new = small(22, 26)
    i = new().blob([(11, 1.6), (18, 3.4), (20, 10), (18.4, 17.4), (14, 23), (11, 24.4), (8, 23), (3.6, 17.4), (2, 10), (4, 3.4)])
    holes = new().blob([(4.6, 10.4), (7, 8.4), (9.6, 11), (7.4, 13)]).blob([(17.4, 10.4), (15, 8.4), (12.4, 11), (14.6, 13)]).oval(11, 19, 2.4, 3)
    m = np.clip(i.mask - holes.mask, 0, 1)
    crack = new().line([(13, 1.4), (12, 4.4), (14.4, 6.4), (13.4, 8.4)], .8).line([(5, 15), (6.6, 17), (5.8, 20)], .8)
    dark = flat(blur(holes.mask, .9) * i.mask, '1A1C24', .9)
    face_ = stack(metal(m, 'A0977C', 'CFC7AB', 'EDE6D0', 'FFFFFF', r=1.4), dark, flat(crack.mask * m, '2A2620', .9))
    a = np.asarray(face_).astype(float).copy()
    a[..., 3] = np.where(holes.mask > .5, 0, a[..., 3])
    return stack(edge(m, '2A2620'), picture(a[..., :3], a[..., 3] / 255))


@sign
def mask_double():
    """Two faces in one: the right half is still the old one, the left is what wears it."""
    new = small(24, 26)
    shape = new().blob([(12, 1.6), (19.6, 3.4), (22, 10), (20.4, 17.4), (15.4, 23), (12, 24.4), (8.6, 23), (3.6, 17.4), (2, 10), (4.4, 3.4)]).mask
    u, v = grid(24, 26)
    seam = u + .05 * np.sin(v * 17) < .5
    c = np.where(seam[..., None], ramp(.2 + soft_noise(24, 26, 5, 3) * .7, '4C5540', '7C8660', 'A9B27E'), ramp(.3 + soft_noise(24, 26, 6, 4) * .7, 'B09E7E', 'D8C7A4', 'F2E6C9'))
    left, right = new().oval(7.4, 10.4, 3, 3.2), new().oval(16.6, 10.6, 2.4, 1.6)
    grin = new().curve([(3.8, 16), (7, 20.4), (12, 21.4)], 1.7).line([(7, 18), (7, 21)], .8).line([(9.6, 19), (9.6, 22)], .8)
    calm = new().line([(12.6, 19), (17, 19)], 1.3)
    line = np.abs(u + .05 * np.sin(v * 17) - .5) < .03
    return stack(edge(shape, '1B1E28'), picture(c, shape), flat(left.mask, '050508'), flat(right.mask, 'FBF7EA'), flat(new().dot(16.6, 10.8, 1).dot(7.4, 10.4, .01).mask, '2A2A33'),
                 flat(new().dot(7.6, 10.4, 1).mask, 'DCE27C'), flat(grin.mask, '10131C'), flat(calm.mask, '5B4A38'), flat(line * shape, '1B1E28', .9))


@plate
def eyeball():
    """Round an eye that looks up: pupil, iris, a white full of small red vessels, skin."""
    w, h = 96, 48
    u, v = grid(w, h)
    c = ramp(np.clip((v - .3) * 1.6, 0, 1), 'FFFDF2', 'EFE2CC', 'C79A80')
    i = Ink(w, h, (96, 48))
    rnd = np.random.RandomState(3)
    for k in range(13):
        x = 96 * (k + rnd.rand() * .6) / 13
        i.line([(x, 46), (x + 3, 36), (x - 1, 28 - rnd.rand() * 5)], lambda q: 2.4 - 1.8 * q).line([(x + 3, 36), (x + 6, 30)], 1)
    c = mix(c, art.rgb('B03A2E'), i.mask * .85)
    iris = ramp(np.clip((v - .12) / .2, 0, 1) + .12 * np.sin(u * math.tau * 14), GREEN_LIGHT, GREEN, GREEN_DARK, '20260C')
    c = np.where((v < .33)[..., None], iris, c)
    c = np.where((v < .16)[..., None], art.rgb('080A08'), c)
    return picture(c, np.ones((h, w)))
