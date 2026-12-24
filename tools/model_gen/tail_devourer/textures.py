"""What the Tail Devourer models are painted with. Materials (32 x 32, one shared picture, 2 texture pixels a model pixel) and plates (pictures
of their own). The Pathway's colours: wine red (its own), bone white (teeth), copper (the kitchen), near-black (the dark behind the teeth);
the Stomach is every colour at once, like oil on water: sheen(...). Its sign: the taotie of old bronzes, drawn with thunder(...).
"""
import math

import numpy as np

from kit import CELL, art, material, moving, plate, taper

Ink, blur, edge, flat, glow, metal, picture, ramp, soft_noise, stack = (
    getattr(art, n) for n in ('Ink', 'blur', 'edge', 'flat', 'glow', 'metal', 'picture', 'ramp', 'soft_noise', 'stack'))

WINE, BONE, COPPER, VOID = 'A8324A', 'F2EAD8', 'C77B43', '140B12'
OIL = ('140D1E', '2C1D52', '2A4F8C', '2B8F8E', '8FBF70', 'E6CF7C', 'C8724E', '8A2F62', '321A48', '140D1E')          # once round, dark to dark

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


def smooth(a, b, x):
    x = np.clip((x - a) / (b - a), 0, 1)
    return x * x * (3 - 2 * x)


def brushed(seed, *colors, across=False, contrast=1.0):
    """Metal with a soft shine and fine strokes."""
    a, b = (V, U) if across else (U, V)
    shine = np.exp(-((a - .32) / .16) ** 2) * .34 + np.exp(-((a - .82) / .07) ** 2) * .14
    return solid(.34 + shine + (noise(9, seed) - .5) * .4 * contrast + (soft_noise(CELL, CELL, 1.4, seed + 1) - .5) * .16 * contrast, *colors)


def grain(seed, *colors, rows=5, across=False):
    """Wood: bands along it, a knot here and there."""
    a, b = (V, U) if across else (U, V)
    bend = (noise(11, seed) - .5) * .22
    t = .5 + .5 * np.sin((a + bend) * math.tau * rows)
    plank = soft_noise(CELL, CELL, 6, seed + 5)
    return solid(t * .42 + plank * .4 + soft_noise(CELL, CELL, 1.2, seed + 2) * .2, *colors)


# ------------------------------------------------------------------ the dark, flesh and bone

@material
def void(seed):
    return solid(noise(7, seed), '0B060A', VOID, '241520')


@material
def pitch(seed):
    return solid(noise(9, seed) * .6, '050305', '0C070B')


@material
def wine(seed):
    return brushed(seed, '5A1626', '8A2439', WINE, 'D9677A')


@material
def wine_dark(seed):
    return solid(noise(6, seed) * .85, '1F0910', '3B1220', '5E1C2E')


@material
def flesh(seed):
    """Of the jaws: dark and wet, not raw."""
    t = noise(6, seed) * .55 + np.exp(-((U - .35) / .12) ** 2) * .35
    return solid(t, '1A0A12', '34131F', '5B2232', '96505E')


@material
def bone(seed):
    return solid(noise(8, seed) * .5 + soft_noise(CELL, CELL, 2, seed + 1) * .15 + (1 - V) * .3, 'B7A485', 'DCCDB0', BONE, 'FFFCF2')


@material
def bone_old(seed):
    return solid(noise(5, seed) * .8, '6E5A42', '9C8562', 'C8B48E')


@material
def eye_white(seed):
    return solid(noise(6, seed) * .4 + .5, 'D9C9A8', BONE, 'FFFFFF')


# ------------------------------------------------------------------ metals

@material
def copper(seed):
    return brushed(seed, '7A3F22', 'A85F34', COPPER, 'F6C795', contrast=1.3)


@material
def copper_dark(seed):
    return solid(noise(6, seed) * .8 + .1, '3A1C10', '6A3820', '94562F')


@material
def copper_in(seed):
    """The inside of a pan: tin, warm."""
    return solid(noise(7, seed) * .6 + np.exp(-((U - .4) / .2) ** 2) * .3, '8C6A55', 'BDA08A', 'E6D3C2', 'FFF4E8')


@material
def bronze(seed):
    t = .34 + np.exp(-((U - .32) / .18) ** 2) * .32 + (noise(8, seed) - .5) * .4
    green = np.clip((noise(5, seed + 3) - .58) * 4.5, 0, .85)
    return picture(mix(ramp(t, '4A2E14', '7D5426', 'A9783A', 'E9C27C'), ramp(noise(3, seed + 4), '2E5C50', '57927F', '8FC0A8'), green), np.ones_like(t))


@material
def bronze_dark(seed):
    t = noise(6, seed)
    return picture(mix(ramp(t, '22150B', '3F2912', '5E401D'), ramp(t, '1D3F38', '3B6B5E'), np.clip((noise(4, seed + 3) - .55) * 4, 0, .8)), np.ones_like(t))


@material
def verdigris(seed):
    return solid(noise(5, seed) * .8 + .1, '24493F', '437A6A', '74AA94', 'A9D2BC')


@material
def iron(seed):
    """Cast iron, blackened."""
    return solid(noise(5, seed) * .45 + soft_noise(CELL, CELL, 1.3, seed + 1) * .25 + (1 - V) * .22, '17161A', '2A292F', '3E3D45', '5C5B64')


@material
def iron_edge(seed):
    return solid(noise(5, seed) * .5 + .35, '34333A', '55545D', '83828C', 'B6B5BE')


@material
def rust(seed):
    return solid(noise(4, seed) * .9, '3B2018', '6A3521', '98532E')


@material
def steel(seed):
    return brushed(seed, '5C6069', '8F949E', 'C3C8CF', 'FFFFFF', contrast=1.2)


@material
def steel_dark(seed):
    return solid(noise(6, seed) * .7 + .1, '33353C', '565962', '7C808A')


@material
def silver(seed):
    return brushed(seed, '7F8190', 'B9BCC8', 'EBECF0', 'FFFFFF')


@material
def silver_deep(seed):
    return solid(noise(7, seed) * .7 + .1, '4B4C58', '747684', 'A3A6B3')


@material
def gold(seed):
    return brushed(seed, 'A06A1E', 'D19A35', 'F2CC70', 'FFF6D2')


# ------------------------------------------------------------------ the kitchen, the street

@material
def wood(seed):
    return grain(seed, '4B2E1B', '74492A', '9C6A3F', 'C6935F')


@material
def wood_dark(seed):
    return grain(seed, '24150D', '3C2416', '573621')


@material
def leather(seed):
    return solid(noise(4, seed) * .55 + soft_noise(CELL, CELL, 1.4, seed + 1) * .3, '33201A', '553629', '7A5240')


@material
def rag(seed):
    """Street cloth, worn thin."""
    weave = .5 + .25 * np.sin(U * CELL * math.pi) + .25 * np.sin(V * CELL * math.pi)
    return solid(noise(7, seed) * .6 + weave * .28, '4A4138', '6F6353', '968871', 'B8AB93')


@material
def linen(seed):
    weave = .5 + .25 * np.sin(U * CELL * math.pi) + .25 * np.sin(V * CELL * math.pi)
    return solid(noise(9, seed) * .5 + weave * .15 + .3, 'BDB6A8', 'E2DDD2', 'FBF9F3', 'FFFFFF')


@material
def porcelain(seed):
    return solid(noise(10, seed) * .3 + (1 - V) * .4 + .3, 'BFC4CC', 'E4E6EA', 'FAFAF8', 'FFFFFF')


@material
def porcelain_low(seed):
    return solid(noise(8, seed) * .5 + .1, '8F95A2', 'B4B9C3', 'D5D8DE')


@material
def brick(seed):
    row = np.floor(V * 5)
    joint = (np.abs((V * 5) % 1 - .5) > .40) | (np.abs((U * 2.5 + (row % 2) * .5) % 1 - .5) > .455)
    return picture(mix(ramp(noise(3, seed), '5C2E22', '86493A', 'A96650'), ramp(noise(3, seed + 1), '3A2A24', '564239'), joint.astype(float)), np.ones((CELL, CELL)))


@material
def coal(seed):
    return solid(noise(3, seed), '0E0B0C', '1E1A1B', '353031')


@material
def ember(seed):
    t = noise(4, seed)
    return solid(t, '6A1E0C', 'C2451A', 'FF8E2E', 'FFD98A')


@material
def steak(seed):
    t = noise(5, seed) * .5 + soft_noise(CELL, CELL, 1.4, seed + 1) * .3
    return solid(t, '35180E', '5E2E1A', '8A4C2B', 'B4774A')


@material
def steak_in(seed):
    """Cut through: pink, well rested, nothing runs."""
    return solid(noise(6, seed) * .7 + .1, '9A4A3E', 'C2705E', 'DD9A86')


@material
def fat(seed):
    return solid(noise(6, seed) * .5 + .3, 'C9A873', 'EBD3A4', 'FFF1CF')


@material
def crust(seed):
    return solid(noise(5, seed) * .7 + (1 - V) * .3, '7C4A1E', 'B0702F', 'D99C52', 'F2C987')


@material
def crumb(seed):
    return solid(noise(2.5, seed) * .8 + .1, 'D9BE8C', 'F0DDB4', 'FFF6DE')


@material
def herb(seed):
    return solid(noise(4, seed) * .7 + U * .25, '1F4A24', '3B7A36', '74B04E', 'B4DC7C')


@material
def cheese(seed):
    return solid(noise(7, seed) * .5 + .3, 'C98A1E', 'EDB740', 'FBDD84')


@material
def apple(seed):
    return solid(noise(7, seed) * .5 + np.exp(-((U - .3) / .1) ** 2) * .5 + .1, '6E1420', 'A82432', 'D8514B', 'FFC2A8')


@material
def chili(seed):
    return solid(noise(6, seed) * .4 + np.exp(-((U - .35) / .1) ** 2) * .6 + .1, '7A0E0A', 'C01E14', 'EC4630', 'FFC4A0')


@material
def salt(seed):
    return solid(noise(2.4, seed) * .7 + .25, 'BFC8D6', 'E8EDF4', 'FFFFFF')


@material
def pepper(seed):
    return solid(noise(1.6, seed), '17110E', '3A2C22', '6A5440', 'A58C6C')


@material
def ice(seed):
    e = np.maximum(np.exp(-U * CELL / 2.2), np.exp(-V * CELL / 2.2) * .8)
    return solid(e * .7 + noise(8, seed) * .45, '6FB4DC', 'B4E0F4', 'FFFFFF', alpha=np.clip(.62 + e * .4, 0, 1))


@material
def glass(seed):
    e = np.maximum(np.exp(-U * CELL / 2.0), np.exp(-(1 - U) * CELL / 1.4) * .7)
    return solid(e * .8 + noise(10, seed) * .2, 'A9C4C8', 'E2F1F2', 'FFFFFF', alpha=np.clip(.2 + e * .75, 0, 1))


@material
def dirt(seed):
    return solid(noise(4, seed) * .7 + soft_noise(CELL, CELL, 1.3, seed + 1) * .3, '3A291C', '5E4630', '87694A')


@material
def white(seed):
    """For what the code tints."""
    return solid(noise(9, seed) * .3 + (1 - V) * .3 + .4, 'BDBDC2', 'EEEEF0', 'FFFFFF')


# ------------------------------------------------------------------ teeth

def _tooth(w, h, seed, *colors, cracks=0, stain=.55, root='4B2230'):
    """One face of a tooth: its tip above. The outline is kit.taper; darker to its right and its root, a wet line of light at its left."""
    u, v = grid(w, h)
    half = .5 * np.vectorize(taper)(1 - v)
    x = (u - .5) / np.maximum(half, 1e-3)                              # -1..1 across the tooth
    long = soft_noise(w, h * 4, 3.2, seed)[::4]
    t = .56 - x * .16 + np.exp(-((x + .45) / .22) ** 2) * .28 + (long - .5) * .3 - smooth(.55, 1, v) * .26 + smooth(.4, 0, v) * .12
    c = ramp(t, *colors)
    c = mix(c, ramp(soft_noise(w, h, 3, seed + 1), root, '7A4648'), smooth(1 - .3 * stain, 1.02, v) * .85)
    ink = Ink(w, h, units=(w, h))
    rnd = np.random.RandomState(seed)
    for k in range(cracks):
        y = h * (.35 + .5 * rnd.rand())
        x0 = w * (.3 + .4 * rnd.rand())
        ink.line([(x0, y), (x0 + rnd.rand() * 3 - 1, y + 2 + rnd.rand() * 3), (x0 + rnd.rand() * 4 - 2, y + 6)], .7)
    c = mix(c, np.broadcast_to(art.rgb('5E4A36'), c.shape), ink.mask * .7)
    return picture(c, (np.abs(u - .5) <= half + .62 / w).astype(float))


@plate
def fang():
    return _tooth(16, 40, 3, '8E7A5C', 'CBB998', BONE, 'FFFDF6', 'FFFFFF', cracks=1)


@plate
def fang_old():
    return _tooth(16, 40, 9, '6B563C', 'A28A62', 'D2BF98', 'F3E8CC', cracks=3, stain=.9)


@plate
def fang_shadow():
    """A tooth made of light alone, for the great ghostly jaws: white, the code tints it."""
    w, h = 16, 40
    u, v = grid(w, h)
    half = .5 * np.vectorize(taper)(1 - v)
    x = np.abs(u - .5) / np.maximum(half, 1e-3)
    a = np.clip(.28 + smooth(.35, 1, x) * .7, 0, 1) * smooth(1.04, .55, v)
    return picture(ramp(smooth(.2, 1, x), 'B8AFA6', 'FFFFFF'), a * (np.abs(u - .5) <= half + .62 / w))


# ------------------------------------------------------------------ what the jaws are made of

def thunder(ink, x, y, k=1.0, turns=2, left=False, width=.8):
    """A leiwen: the squared spiral of old bronzes, its middle at (x, y), k units a step."""
    pts, r, s = [], .5, -1 if left else 1
    for i in range(turns * 4 + 1):
        a = i % 4
        pts.append((x + s * k * r * (1, 1, -1, -1)[a], y + k * r * (-1, 1, 1, -1)[a]))
        if a in (0, 2):
            r += .5
    ink.line(pts, width)
    return ink


@plate
def lip():
    """Round a lip (u) and along it (v): wet and dark, a line of light on top, folds across."""
    w, h = 48, 128
    u, v = grid(w, h)
    folds = soft_noise(w, h, 4, 21)
    lines = .5 + .5 * np.sin((v * 22 + (soft_noise(w, h, 14, 5) - .5) * 1.6) * math.tau)
    t = .3 + folds * .3 - lines ** 4 * .24 + np.exp(-((u - .28) / .07) ** 2) * .42 + np.exp(-((u - .8) / .1) ** 2) * .12
    return picture(ramp(t, '0C060A', '1F0E15', '3E1622', '6E2F3C', 'C08A86'), np.ones((h, w)))


@plate
def hide():
    """The outside of the jaws, laid open: u from its right corner round the front to the left one, v from its crest down to the lip.
    Near-black, thunder lines of old copper in it; it goes up in smoke toward its crest and its corners."""
    w, h = 192, 96
    u, v = grid(w, h)
    ink = Ink(w, h, units=(48, 24), big=4)
    for side in (-1, 1):                                               # two bands of spirals, the great one over the corner of the mouth
        for k, (x, y, s, n) in enumerate(((4.6, 17.4, 1.3, 2), (11.0, 18.0, 1.1, 2), (16.8, 18.2, .95, 2), (8.6, 9.6, 1.1, 2), (19.6, 11.0, .8, 2))):
            thunder(ink, 24 + side * (24 - x), y, s, n, left=side > 0, width=.44)
        ink.curve([(24 + side * a, b) for a, b in ((22, 21.6), (16, 21.9), (9, 21.6), (2.2, 21.0))], .5)
        ink.curve([(24 + side * a, b) for a, b in ((20, 14.0), (13, 14.8), (6, 14.6), (1.2, 13.2))], .36)
    m = ink.mask
    skin = ramp(soft_noise(w, h, 5, 31) * .55 + soft_noise(w, h, 1.7, 32) * .25 + (1 - np.abs(u - .5) * 2) * .12, '0A0509', VOID, '2C1822', '4A2A36')
    worn = np.clip(soft_noise(w, h, 7, 33) * 1.5 - .15, 0, 1)
    c = mix(skin, ramp(soft_noise(w, h, 4, 34), '6E3A20', 'B26B38', 'F0B277'), np.clip(m * 1.2, 0, 1) * (.12 + .78 * worn))
    away = smooth(.0, .62, v) * smooth(0, .22, np.minimum(u, 1 - u))
    wisps = soft_noise(w, h, 9, 35) * .55 + soft_noise(w, h, 3.5, 36) * .45
    a = np.clip((away * 1.55 - wisps * .85) * 2.2, 0, 1)
    return picture(c, a)


@plate
def palate():
    """The roof (or the floor) of the mouth, seen from below: u as in hide, v from its middle to the gum. Ridges; black in its middle."""
    w, h = 128, 64
    u, v = grid(w, h)
    ridge = .5 + .5 * np.sin((v * 5.2 + (soft_noise(w, h, 20, 8) - .5) * .5) * math.tau)
    t = v * .5 + ridge * .28 * v + soft_noise(w, h, 5, 9) * .2 - .08
    a = np.clip(smooth(.0, .5, v) * 1.5 - soft_noise(w, h, 8, 10) * .5, 0, 1) * smooth(0, .12, np.minimum(u, 1 - u))
    return picture(ramp(t, '050304', '14080D', '32111C', '5C2430'), a)


@plate
def cheek():
    """The skin between two jaws, stretched until it tears: its top at the upper one."""
    w, h = 32, 48
    u, v = grid(w, h)
    holes = soft_noise(w, h * 1, 5, 41) * .6 + soft_noise(w, h, 2.6, 42) * .4
    strand = .5 + .5 * np.sin(u * 5 * math.tau + (soft_noise(w, h, 9, 43) - .5) * 5)
    thin = np.sin(np.clip(v, 0, 1) * math.pi) ** .7
    a = np.clip((strand * .75 + .55 - thin * (.55 + holes * .55)) * 5, 0, 1)
    t = strand * .4 + holes * .2 + (1 - thin) * .25
    return picture(ramp(t, '060305', '1A0A11', '3C1521', '6A2F3A'), a)


@plate
def slit():
    """An eye in the dark: old bone with a slit, burning at its rim. 12 x 6 units, seen from the front (its inner corner at its right)."""
    w, h = 48, 24
    u, v = grid(w, h)
    x, y = (u - .5) * 2, (v - .5) * 2
    up, low = .78 * (1 - np.abs(x) ** 1.7) - .22 * x, .55 * (1 - np.abs(x) ** 2.2) + .12 * x
    d = np.where(y < 0, -y / np.maximum(up, 1e-3), y / np.maximum(low, 1e-3))
    pupil = np.exp(-((x + .05) / .105) ** 2) * (d < .92)
    t = smooth(1.0, .1, d) * .8 + .25 - np.hypot(x, y) * .18
    c = mix(ramp(t, '5E1020', 'C8402A', 'FF9A3C', 'FFE9A8'), np.broadcast_to(art.rgb('0A0406'), (h, w, 3)), np.clip(pupil * 1.3, 0, 1))
    return picture(c, np.clip((1.02 - d) * 5, 0, 1) * (np.abs(x) < .98))


def _swirl(n, phase, teeth=True):
    """The dark behind the teeth: it turns inward, and far down there are more teeth."""
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r, a = np.hypot(x, y), np.arctan2(y, x)
    arms = .5 + .5 * np.sin(a * 3 + 7 * np.log(np.maximum(r, .03)) + phase * math.tau)
    fine = .5 + .5 * np.sin(a * 7 - 11 * np.log(np.maximum(r, .03)) - phase * math.tau)
    t = (arms ** 3 * .5 + fine ** 5 * .2) * smooth(.05, .95, r) + smooth(.72, 1.0, r) * .22
    c = ramp(t, '050204', '120810', '3A1322', WINE, 'E0808E')
    if teeth:
        for ring, (at, size, count, bright) in enumerate(((.60, .17, 17, .62), (.36, .11, 13, .36), (.2, .07, 9, .2))):
            b = (a + (phase if ring % 2 else -phase) * math.tau / count) / math.tau * count
            k = np.abs(b - np.round(b)) * 2
            wild = .72 + .28 * np.sin(np.round(b) * 5.1 + ring)
            inside = np.clip((at - r) / (size * wild), -.02, 1.02)
            on = ((k < (1 - inside) * .86) & (r < at) & (r > at - size * wild)).astype(float)
            c = mix(c, ramp(1 - inside * .4 - k * .4, '3E3038', 'A8967E', BONE), on * bright)
    return c, r


@moving(3, 8)
def maw_dark():
    """A round hole of darkness, its rim torn to wisps."""
    n, out = 64, []
    for p in range(8):
        c, r = _swirl(n, p / 8)
        u, v = grid(n)
        ang = np.arctan2(v - .5, u - .5)
        torn = .07 * np.sin(ang * 9 + p / 8 * math.tau) + .05 * np.sin(ang * 17 - p / 8 * math.tau * 2)
        out.append(np.asarray(picture(c, np.clip((.9 + torn - r) * 7, 0, 1))))
    return art.Image.fromarray(np.concatenate(out), 'RGBA')


# ------------------------------------------------------------------ oil on water

def oil(t):
    """0..1 once round every colour, h x w x 3."""
    return ramp(np.mod(t, 1.0), *OIL)


def sheen(w, h, phase, seed=0, bright=1.0):
    """Every colour at once in slow bands on something dark; it closes sideways, and phase 1 is phase 0 again."""
    u, v = grid(w, h)
    q = phase * math.tau
    a = soft_noise(w, h, w / 3.2, seed, True) + .15 * np.sin(u * math.tau + q) + .12 * np.sin(v * 9 - q + 1.7 + np.sin(u * math.tau)) + .08 * np.sin(u * math.tau * 2 + v * 8 + 2 * q)
    b = soft_noise(w, h, w / 7, seed + 1, True)
    t = a * 1.15 + b * .42 + .06 * math.sin(q)
    c = oil(t)
    deep = .5 + .5 * smooth(.2, .8, soft_noise(w, h, w / 4, seed + 2, True) + .15 * np.sin(v * 6 + q))
    line = np.exp(-((np.mod(t * 2, 1) - .5) / .08) ** 2) * deep
    return np.clip(c * bright * deep[..., None] + line[..., None] * np.array([70, 80, 84]) * bright, 0, 255)


@moving(4, 8)
def sheen_skin():
    """For balls, puddles, spoons: the film itself, no holes in it."""
    return art.Image.fromarray(np.concatenate([np.asarray(picture(sheen(48, 48, p / 8, 3, bright=1.08), np.ones((48, 48)))) for p in range(8)]), 'RGBA')


@moving(4, 8)
def sheen_ring():
    """The same as a flat ring whose rim runs out in drops."""
    n, out = 96, []
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r, a = np.hypot(x, y), np.arctan2(y, x)
    for p in range(8):
        q = p / 8 * math.tau
        wave = .035 * np.sin(a * 5 + q) + .025 * np.sin(a * 11 - 2 * q)
        m = smooth(.98, .9, r + wave) * smooth(.55, .82, r - wave)
        out.append(np.asarray(picture(sheen(n, n, p / 8, 5, bright=1.15), m * .92)))
    return art.Image.fromarray(np.concatenate(out), 'RGBA')


# ------------------------------------------------------------------ the mask, the dark on the ground, light

@plate
def bronze_face():
    """The ground of the mask, 24 x 14 units: thunder lines all over it, green in its depths, its outline cut ragged and old."""
    w, h = 144, 84
    u, v = grid(w, h)
    ink = Ink(w, h, units=(24, 14), big=4)
    for side in (-1, 1):
        for x, y, k, n in ((2.6, 2.2, .62, 2), (5.6, 1.9, .5, 2), (8.6, 2.2, .5, 2), (10.6, 5.2, .5, 2), (10.4, 9.2, .55, 2), (7.4, 10.4, .5, 2), (4.6, 10.8, .5, 2), (2.2, 10.2, .45, 2), (2.0, 5.4, .45, 2)):
            thunder(ink, 12 + side * x, y, k, n, left=side > 0, width=.24)
    m = ink.mask
    z = blur(m, .8)
    gy, gx = np.gradient(z)
    c = patina(w, h, .46 + (gx + gy) * 1.5 - z * .2, 61, .38)
    x, y = np.abs(u - .5) * 2, v
    a = (x < .97 - .16 * smooth(.62, 1, y) - .05 * soft_noise(w, h, 10, 65)) & (y < .93 + .06 * soft_noise(w, h, 8, 66)) & (y > .03)
    return picture(c, a.astype(float))


def patina(w, h, light, seed, green=.45):
    """Old cast bronze: warm where hands and weather have rubbed it, green in its hollows. light 0..1, h x w."""
    c = ramp(light + (soft_noise(w, h, 7, seed) - .5) * .3 + (soft_noise(w, h, 1.5, seed + 1) - .5) * .12, '2C1A0C', '5F3E1C', '9A6C34', 'CB9C56', 'F4DCA2')
    g = np.clip((soft_noise(w, h, 9, seed + 2) * .6 + soft_noise(w, h, 3, seed + 3) * .4 - .62 + green * .5 + (.5 - light) * .55) * 2.6, 0, .8)
    return mix(c, ramp(soft_noise(w, h, 3, seed + 4) * .6 + light * .4, '1D3F36', '3D7060', '7DB39A'), g)


@plate
def bronze_tube():
    """A bronze bar: u round it, v along it, a groove of thunder lines on it."""
    w, h = 48, 128
    u, v = grid(w, h)
    light = .34 + .34 * np.exp(-((u - .28) / .14) ** 2) + .1 * np.exp(-((u - .75) / .1) ** 2)
    ink = Ink(w, h, units=(12, 32), big=4)
    for k in range(9):
        thunder(ink, 3.4 if k % 2 else 9.2, 2 + k * 3.5, .62, 2, left=bool(k % 2), width=.3)
    m = ink.mask
    return picture(patina(w, h, light - m * .22 + np.roll(m, 1, 0) * .16, 71, .3), np.ones((h, w)))


@plate
def bronze_leaf():
    w, h = 16, 40
    base = np.asarray(_tooth(w, h, 77, '3A230F', '7A5426', 'B78746', 'F0CF90', stain=0))
    u, v = grid(w, h)
    return picture(patina(w, h, base[..., :3].mean(-1) / 255 * .9, 78, .35), base[..., 3] / 255)


@plate
def iris():
    """Of the mask: it looks at whoever looks at it."""
    n = 32
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r = np.hypot(x, y)
    ray = .5 + .5 * np.sin(np.arctan2(y, x) * 13)
    c = ramp(np.clip(1.05 - r + ray * .18, 0, 1), '5A1020', WINE, 'E0662E', 'FFD07A')
    c = mix(c, np.broadcast_to(art.rgb('0A0406'), c.shape), np.clip((1 - np.hypot(x / .24, y / .8)) * 6, 0, 1))
    c = mix(c, np.full(c.shape, 255.), np.clip((1 - np.hypot((x + .3) / .16, (y + .34) / .16)) * 5, 0, 1))
    return picture(c, np.clip((1 - r) * 8, 0, 1))


@plate
def shade():
    """The ground goes dark round it."""
    n = 64
    u, v = grid(n)
    r = np.hypot(u - .5, v - .5) * 2
    a = np.arctan2(v - .5, u - .5)
    torn = .08 * np.sin(a * 7) + .05 * np.sin(a * 13 + 2)
    return picture(np.broadcast_to(art.rgb('0C0609'), (n, n, 3)), smooth(1.0, .45, r + torn) * .78)


@plate
def glimmer():
    u, v = grid(16, 16)
    return picture(np.full((16, 16, 3), 255.), np.clip(.95 - v * .35, 0, 1))


@plate
def tail_light():
    """A tail of light, its head up."""
    w, h = 24, 96
    u, v = grid(w, h)
    x = u - .5 + .07 * np.sin(v * 10) * v
    a = np.exp(-(x / (.05 + .17 * (1 - v))) ** 2) * (1 - v) ** 1.1 * smooth(0, .06, v)
    core = np.exp(-(x / .05) ** 2) * (1 - v) ** 2
    return picture(np.full((h, w, 3), 255.), np.clip(a * .9 + core * .5, 0, 1))


# ------------------------------------------------------------------ street and table (street.py)

def cloud(seed, *colors, dense=.8):
    """Four soft puffs on one picture, each lit from above, torn at its edge."""
    n, out = 48, np.zeros((96, 96, 4))
    for k in range(4):
        u, v = grid(n)
        x, y = (u - .5) * 2, (v - .5) * 2
        big, small = soft_noise(n, n, 13, seed + k * 3), soft_noise(n, n, 4.5, seed + k * 3 + 1)
        r = np.hypot(x, y) + (big - .5) * .55 + (small - .5) * .3
        a = np.clip((.82 - r) * 3.2, 0, 1) * dense * (.72 + .28 * small)
        t = .55 - y * .3 - x * .1 + (small - .5) * .5 + (big - .5) * .3
        out[k // 2 * n:(k // 2 + 1) * n, k % 2 * n:(k % 2 + 1) * n] = np.asarray(picture(ramp(t, *colors), a))
    return art.Image.fromarray(out.astype('uint8'), 'RGBA')


@moving(2, 10)
def curl():
    """Steam going up in a winding line, its foot below. White."""
    w, h, out = 36, 96, []
    u, v = grid(w, h)
    puffs = soft_noise(w, h, 9, 87, True)
    for p in range(10):
        q = p / 10 * math.tau
        up = 1 - v
        x = u - .5 + .22 * np.sin(up * 9.5 - q) * up ** .7
        wide = .05 + .13 * up
        a = np.exp(-(x / wide) ** 2) * smooth(0, .12, up) * smooth(1, .55, up) + .5 * np.exp(-((x + .1 * np.sin(up * 7 - q)) / (wide * 1.9)) ** 2) * smooth(.1, .4, up) * smooth(1, .6, up)
        fold = np.minimum(v, up) * 2
        noise = puffs * fold + np.roll(puffs, h // 2, 0) * (1 - fold)
        noise = np.roll(noise, -p * h // 10, 0)
        out.append(np.asarray(picture(np.full((h, w, 3), 255.), np.clip(a * (.45 + .75 * noise), 0, 1) * .85)))
    return art.Image.fromarray(np.concatenate(out), 'RGBA')


@plate
def burst():
    """A blow: a torn star. White."""
    n = 64
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r, a = np.hypot(x, y), np.arctan2(y, x)
    spikes = .42 + .5 * (np.abs(np.sin(a * 4.5 + .3)) ** 3) * (.7 + .3 * np.sin(a * 3 + 1)) + .06 * np.sin(a * 23)
    m = np.clip((spikes - r) * 9, 0, 1)
    hole = np.clip((r - .2 - .08 * np.sin(a * 6)) * 6, 0, 1)
    return picture(np.full((n, n, 3), 255.), m * (.25 + .75 * hole * smooth(-.1, .5, r)))


@plate
def gloom():
    """A darkness with a shape in it: behind the hungry eyes."""
    w, h = 96, 64
    u, v = grid(w, h)
    x, y = (u - .5) * 2, (v - .5) * 2
    n = soft_noise(w, h, 9, 91) * .6 + soft_noise(w, h, 4, 92) * .4
    a = np.clip((1.02 - np.hypot(x, y * 1.05) - n * .42) * 2.6, 0, 1)
    return picture(ramp(n, '050305', VOID, '2C1822'), a * .86)


@plate
def menu_page():
    """A page of the menu, 10 x 14 units: lines, a price list, a beast cut up by dotted lines."""
    w, h = 80, 112
    u, v = grid(w, h)
    c = ramp(soft_noise(w, h, 12, 95) * .6 + soft_noise(w, h, 2, 96) * .15 + .2, 'BFA67E', 'E6D3AC', 'F8ECCF')
    ink = Ink(w, h, units=(10, 14), big=4)
    beast = Ink(w, h, units=(10, 14), big=4)                                                       # a boar, and where to cut it
    beast.blob([(1.5, 5.7), (2.4, 5.0), (3.0, 4.0), (4.6, 3.6), (6.6, 3.7), (8.1, 4.3), (8.5, 5.5), (7.8, 6.5), (6.2, 6.7), (4.4, 6.8), (3.2, 6.5), (2.2, 6.4)])
    for x in (3.5, 4.4, 7.0, 7.8):
        beast.line([(x, 6.2), (x - .1, 7.8)], .5)
    beast.poly([(2.7, 4.4), (2.9, 3.1), (3.6, 3.9)]).curve([(8.3, 4.6), (9.0, 4.2), (8.8, 3.6)], .22)
    beast.cut(beast.new().dot(2.5, 5.0, .2))
    for x in (3.9, 5.3, 6.7):
        for k in range(5):
            beast.cut(beast.new().dot(x + .12 * math.sin(k), 3.6 + k * .72, .16))
    c = mix(c, np.broadcast_to(art.rgb('7A4A32'), c.shape), beast.mask * .85)
    rnd = np.random.RandomState(4)
    for k in range(6):
        y = 8.9 + k * .75
        x = 1.2
        while x < 6.6:
            q = .4 + rnd.rand() * 1.1
            ink.line([(x, y), (min(6.8, x + q), y)], .2)
            x += q + .3
        ink.line([(7.8, y), (8.7, y)], .26)
    red = Ink(w, h, units=(10, 14), big=4)
    red.line([(2, 1.6), (8, 1.6)], .5).line([(3, 2.5), (7, 2.5)], .22)
    red.line([(.5, .5), (9.5, .5), (9.5, 13.5), (.5, 13.5), (.5, .5)], .14)
    c = mix(mix(c, np.broadcast_to(art.rgb('3B2519'), c.shape), ink.mask * .9), np.broadcast_to(art.rgb('8E2438'), c.shape), red.mask * .95)
    return picture(c, np.ones((h, w)))


@plate
def menu_cover():
    """Its cover: wine-red leather, copper corners, the sign on it."""
    w, h = 80, 112
    u, v = grid(w, h)
    base = ramp(soft_noise(w, h, 9, 97) * .5 + soft_noise(w, h, 1.7, 98) * .2 + (1 - v) * .2, '3C0F1C', '6A1D2E', '95324A')
    ink = Ink(w, h, units=(10, 14), big=4)
    for a in (1, -1):
        for b in (1, -1):
            ink.poly([(5 + a * 5, 7 + b * 7), (5 + a * 2.9, 7 + b * 7), (5 + a * 5, 7 + b * 4.9)])
        ink.curve([(5 + a * .3, 5.2), (5 + a * 1.6, 4.0), (5 + a * 3.0, 4.6), (5 + a * 2.6, 5.9), (5 + a * 1.9, 5.3)], .42)
        ink.oval(5 + a * 1.5, 6.9, .8, .5)
        ink.curve([(5, 8.6), (5 + a * 1.7, 8.3), (5 + a * 2.9, 8.9), (5 + a * 2.6, 9.8)], .4)
        for q in (.55, 1.4, 2.1):
            ink.poly([(5 + a * (q - .33), 8.6), (5 + a * (q + .33), 8.6), (5 + a * q, 10.6 if q == 1.4 else 9.6)])
    ink.line([(5, 4.6), (5, 8.2)], .5)
    m = ink.mask
    lit = metal(m, '6A3820', 'A85F34', 'D98C52', 'FFD9A6')
    out = picture(base, np.ones((h, w)))
    out.alpha_composite(lit)
    return out


# the emblems of Adapt, sewn onto patches: 16 x 16 units
def _patch(seed, colors, draw, ink_colors):
    w = 48
    u, v = grid(w)
    weave = .5 + .22 * np.sin(u * w * math.pi / 2) + .22 * np.sin(v * w * math.pi / 2)
    c = ramp(soft_noise(w, w, 9, seed) * .6 + weave * .35, *colors)
    ink = Ink(w, units=(16, 16))
    draw(ink)
    img = stack(picture(c, np.ones((w, w))), edge(ink.mask, colors[0], .75), metal(ink.mask, *ink_colors))
    e = np.minimum(np.minimum(u, 1 - u), np.minimum(v, 1 - v)) * 16
    fray = .5 + soft_noise(w, w, 2.2, seed + 3) * 1.1
    a = np.asarray(img).copy()
    a[..., 3] = (np.clip((e - fray) * 2.5, 0, 1) * 255).astype('uint8')
    return art.Image.fromarray(a, 'RGBA')


@plate
def patch_water():
    return _patch(101, ('24394A', '3D5E76', '5F87A0'), lambda i: i.drop(8, 2.6, 2.1).curve([(3, 13), (5.4, 11.8), (8, 13), (10.6, 11.8), (13, 13)], .9), ('3F87B4', '7FC4E4', 'CDEFFA', 'FFFFFF'))


@plate
def patch_cold():
    def draw(i):
        for k in range(6):
            a = k * math.pi / 3
            i.line([(8, 8), (8 + 5.4 * math.sin(a), 8 - 5.4 * math.cos(a))], .95)
            for e in (-.55, .55):
                i.line([(8 + 3.3 * math.sin(a), 8 - 3.3 * math.cos(a)), (8 + 3.3 * math.sin(a) + 1.8 * math.sin(a + e * 1.6), 8 - 3.3 * math.cos(a) - 1.8 * math.cos(a + e * 1.6))], .75)
    return _patch(103, ('5C6C78', '8698A4', 'B4C3CC'), draw, ('A9CBE0', 'DCEFF8', 'FFFFFF', 'FFFFFF'))


@plate
def patch_heat():
    return _patch(105, ('3A1C14', '63301F', '8E4C30'), lambda i: i.blob([(8.4, 1.8), (11, 5.4), (12.4, 9.4), (10.6, 13), (7.6, 14), (4.6, 12.4), (3.6, 9), (5.4, 6.4), (6.2, 8), (7.2, 5)]).cut(i.new().blob([(8.2, 8), (9.8, 10.6), (8, 13), (6.4, 11)])),
                  ('C2451A', 'FF8E2E', 'FFD070', 'FFF4C8'))


@plate
def patch_dark():
    def draw(i):
        i.curve([(2.6, 8), (5.2, 5.2), (8, 4.3), (10.8, 5.2), (13.4, 8), (10.8, 10.8), (8, 11.7), (5.2, 10.8)], .95, closed=True).oval(8, 8, 1.5, 3.0)
    return _patch(107, ('100C18', '221B30', '3A3050'), draw, ('8A6A2A', 'E0B84E', 'FFE79A', 'FFFFFF'))


@plate
def patch_heights():
    def draw(i):
        i.curve([(4.2, 13.4), (6.4, 9.6), (9, 5.6), (12.6, 2.4)], .8)
        i.blob([(12.8, 2.0), (12.4, 6.4), (9.4, 10.2), (6.0, 11.6), (6.2, 8.0), (8.4, 4.4)])
        for t in (.3, .55, .8):
            i.cut(i.new().line([(5.6 + 6 * t, 11.6 - 8 * t), (8.4 + 6 * t, 11.4 - 7 * t)], .45))
    return _patch(109, ('4F5A52', '78877A', 'A5B3A2'), draw, ('B9C2B4', 'E9EEE4', 'FFFFFF', 'FFFFFF'))


@plate
def ribbon():
    """Along a ribbon of light (v) and across it (u): a strong edge, thin inside. White."""
    w, h = 24, 64
    u, v = grid(w, h)
    a = np.exp(-((u - .16) / .1) ** 2) + np.exp(-((u - .84) / .1) ** 2) * .7 + .4 + (soft_noise(w, h, 6, 111) - .5) * .4
    return picture(np.full((h, w, 3), 255.), np.clip(a, 0, 1) * smooth(0, .03, np.minimum(v, 1 - v) + .04))


@plate
def comma():
    """One half of a round of two, 16 units: tadpole-shaped, its hole for the other's eye. White."""
    n = 96
    u, v = grid(n)
    x, y = (u - .5) * 16, (v - .5) * 16
    r = np.hypot(x, y)
    m = ((x > 0) & (r < 7.6)) | (np.hypot(x, y + 3.8) < 3.8)
    m &= ~(np.hypot(x, y - 3.8) < 3.8)
    m &= np.hypot(x, y + 3.8) > 1.3
    swirl = .72 + .28 * np.sin(r * 2.4 + np.arctan2(y, x) * 2)
    f = blur(m.astype(float), 1.0)
    rim = np.clip(f * (1 - blur(m.astype(float), 3)) * 5, 0, 1)
    return picture(np.full((n, n, 3), 255.), np.clip(f * swirl * .72 + rim * .5, 0, 1))


@plate
def spiral():
    """Which way is up? White."""
    ink = Ink(48, units=(16, 16))
    pts = [(8 + (.5 + 6.6 * t) * math.cos(t * 15), 8 + (.5 + 6.6 * t) * math.sin(t * 15)) for t in np.linspace(0, 1, 60)]
    ink.line(pts, lambda t: .7 + 1.0 * math.sin(math.pi * min(1, t * .9 + .1)))
    return picture(np.full((48, 48, 3), 255.), np.clip(ink.mask + blur(ink.mask, 2) * .3, 0, 1))


@plate
def label():
    """On a jar or a bottle: paper, a few lines."""
    w, h = 32, 24
    ink = Ink(w, h, units=(8, 6))
    ink.line([(1.4, 1.5), (6.6, 1.5)], .55).line([(2, 3), (6, 3)], .35).line([(2, 4.2), (5, 4.2)], .35)
    c = ramp(soft_noise(w, h, 7, 113) * .5 + .4, 'C9B48C', 'EDDDB8', 'FFF7E2')
    return picture(mix(c, np.broadcast_to(art.rgb('6A1D2E'), c.shape), ink.mask * .9), np.ones((h, w)))


@moving(5, 8)
def sheen_soup():
    """In a spoon or a pot: round."""
    n, out = 48, []
    u, v = grid(n)
    r = np.hypot(u - .5, v - .5) * 2
    for p in range(8):
        out.append(np.asarray(picture(sheen(n, n, p / 8, 9, bright=1.25), np.clip((.98 - r) * 14, 0, 1))))
    return art.Image.fromarray(np.concatenate(out), 'RGBA')


@plate
def vinegar():
    w, h = 48, 24
    u, v = grid(w, h)
    return picture(ramp(soft_noise(w, h, 8, 121) * .4 + (1 - v) * .5 + np.exp(-((u - .3) / .05) ** 2) * .4, '5A2A0E', '9C5418', 'D98F33', 'FFD98E'), np.full((h, w), .92))


@plate
def dome():
    """A polished cover: the room is in it, bent. u round it, v down it."""
    w, h = 128, 48
    u, v = grid(w, h)
    bend = v + .05 * np.sin(u * math.tau * 2)
    t = .46 + .3 * np.exp(-((bend - .22) / .07) ** 2) - .34 * smooth(.45, .62, bend) * smooth(.95, .72, bend) + .5 * np.exp(-(((u - .17) / .035) ** 2 + ((v - .4) / .28) ** 2)) + .2 * np.exp(-(((u - .62) / .02) ** 2 + ((v - .45) / .3) ** 2))
    t += (soft_noise(w, h, 5, 123, True) - .5) * .16
    return picture(ramp(t, '43444F', '8B8D9B', 'C9CBD4', 'F6F6F8', 'FFFFFF'), np.ones((h, w)))


@plate
def cheese_side():
    w, h = 48, 24
    u, v = grid(w, h)
    c = ramp(soft_noise(w, h, 8, 161) * .5 + (1 - v) * .3 + .1, 'C4821A', 'E8B03A', 'FBDD84', 'FFF1BC')
    for x, y, r in ((9, 14, 4.6), (22, 7, 3.0), (30, 17, 3.6), (40, 9, 2.4), (17, 20, 1.8), (36, 20, 1.5), (3, 5, 1.8)):
        px, py = u * w - x, v * h - y
        d = np.hypot(px, py) / r
        c = mix(c, ramp(np.clip(.5 + (py - px * .4) / r * .4, 0, 1), '7A4A10', 'B87820', 'F0C050'), np.clip((1 - d) * 4, 0, 1))
    return picture(c, np.ones((h, w)))


@plate
def cheese_top():
    """A triangle, its point up."""
    w, h = 40, 48
    u, v = grid(w, h)
    c = ramp(soft_noise(w, h, 9, 163) * .5 + .4, 'D9A038', 'F4CD6A', 'FFEDB4')
    return picture(c, (np.abs(u - .5) < v * .5 + .01).astype(float))


@plate
def tray_floor():
    n = 64
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r, a = np.hypot(x, y), np.arctan2(y, x)
    t = .6 + .2 * np.sin(a * 2 + 1) * r + (soft_noise(n, n, 9, 165) - .5) * .2 - .2 * np.exp(-((r - .86) / .03) ** 2) + .16 * np.exp(-((r - .9) / .02) ** 2)
    ink = Ink(n, units=(16, 16))
    for k in range(12):
        q = k * math.pi / 6
        ink.curve([(8 + 5.6 * math.cos(q), 8 + 5.6 * math.sin(q)), (8 + 6.4 * math.cos(q + .22), 8 + 6.4 * math.sin(q + .22)), (8 + 5.6 * math.cos(q + .44), 8 + 5.6 * math.sin(q + .44))], .3)
    return picture(ramp(t - ink.mask * .25, '6E707E', 'A9ACB9', 'DADCE3', 'FFFFFF'), np.clip((1 - r) * 20, 0, 1))


# ------------------------------------------------------------------ the kitchen (kitchen.py)

@plate
def china_floor():
    """The inside of a white plate: a thin wine-red ring, a hair of a crack."""
    n = 64
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r = np.hypot(x, y)
    c = ramp(.62 + (soft_noise(n, n, 12, 167) - .5) * .3 - r * .16 - y * .06, 'B4B9C3', 'E4E6EA', 'FBFAF7', 'FFFFFF')
    c = mix(c, np.broadcast_to(art.rgb('8E2438'), c.shape), np.exp(-((r - .88) / .025) ** 2) * .85)
    ink = Ink(n, units=(16, 16)).line([(10.6, 1.2), (10.2, 3.4), (11.2, 4.8), (10.8, 6.2)], .16)
    c = mix(c, np.broadcast_to(art.rgb('6E6A66'), c.shape), ink.mask * .7)
    return picture(c, np.clip((1 - r) * 20, 0, 1))


def _fire(w, h, seed, p, n):
    """Fire standing on its foot, piece p of n: its lower edge the hottest."""
    u, v = grid(w, h)
    rows = np.mod(np.arange(h) + p * h // n, h)
    a, b = soft_noise(w, h, w / 5, seed, True), soft_noise(w, h, w / 10, seed + 1, True)
    fold = np.minimum(np.arange(h), h - np.arange(h)) / (h / 2)                                 # so that the noise comes round without a seam
    a, b = a * fold[:, None] + np.roll(a, h // 2, 0) * (1 - fold[:, None]), b * fold[:, None] + np.roll(b, h // 2, 0) * (1 - fold[:, None])
    return v * 1.35 - .5 + (a[rows] - .5) * .9 + (b[rows] - .5) * .4


@moving(2, 8)
def fire_wall():
    """Behind the teeth of the stove."""
    w, h, out = 48, 32, []
    for p in range(8):
        t = _fire(w, h, 171, p, 8)
        out.append(np.asarray(picture(ramp(np.clip(t + .35, 0, 1), '1C0806', '8E1F10', 'F0641E', 'FFC04A', 'FFF6CC'), np.ones((h, w)))))
    return art.Image.fromarray(np.concatenate(out), 'RGBA')


@moving(2, 8)
def fire_lick():
    """A tongue of fire, its root below: 1 x 3."""
    w, h, out = 32, 96, []
    u, v = grid(w, h)
    for p in range(8):
        q = p / 8 * math.tau
        x = (u - .5) * 2 + .30 * np.sin(v * 8.5 + q) * (1 - v) + .10 * np.sin(v * 19 + 2 * q)
        half = np.clip(1.12 * np.sin(np.clip(v * .92 + .06, 0, 1) * math.pi) ** .75 * (.35 + .75 * v), .02, 1)
        torn = soft_noise(w, h * 2, 6, 173, True)
        k = torn[(np.arange(h) + p * h // 8) % h]
        d = np.abs(x) / half + (k - .5) * .95 * (1.25 - v)
        a = np.clip((1.0 - d) * 4, 0, 1) * smooth(0, .05, v)
        t = np.clip(1.15 - d * .85, 0, 1) * (.42 + .72 * v)
        out.append(np.asarray(picture(ramp(np.clip(t, 0, 1), '5E0F18', 'C23A18', 'FF8A26', 'FFD55E', 'FFFBE0'), a * .95)))
    return art.Image.fromarray(np.concatenate(out), 'RGBA')


@moving(3, 8)
def stew():
    """In the great pot: brown, thick, it bubbles; now and then something in it looks like an eye."""
    n, out = 48, []
    u, v = grid(n)
    r = np.hypot(u - .5, v - .5) * 2
    rnd = np.random.RandomState(5)
    dots = [(rnd.rand() * .72 + .14, rnd.rand() * .72 + .14, rnd.rand() * 8, .045 + rnd.rand() * .05) for _ in range(13)]
    for p in range(8):
        base = soft_noise(n, n, 9, 175) * .5 + .12 * np.sin(u * 9 + p / 8 * math.tau) + .1 * np.sin(v * 11 - p / 8 * math.tau) + .2
        c = ramp(base, '4A1E0E', '7E3A18', 'B3642A', 'E2A050')
        for x, y, at, size in dots:
            age = ((p - at) % 8) / 8
            d = np.hypot(u - x, v - y) / (size * (.35 + age * .9))
            if age < .8:
                c = mix(c, ramp(np.clip(1.1 - d, 0, 1), 'C27A3A', 'F4CE8C'), np.clip((1 - d) * 3, 0, 1) * .8)
                c = mix(c, np.broadcast_to(art.rgb('FFF3D0'), c.shape), np.exp(-(((u - x + size * .3) / .02) ** 2 + ((v - y + size * .3) / .02) ** 2)))
        c = mix(c, np.broadcast_to(art.rgb('3E7A36'), c.shape), np.clip((soft_noise(n, n, 2.4, 177) - .78) * 9, 0, .9))
        out.append(np.asarray(picture(c, np.clip((.98 - r) * 14, 0, 1))))
    return art.Image.fromarray(np.concatenate(out), 'RGBA')


@plate
def pot_side():
    """Hammered copper: u round it, v down it, black where the fire licks it."""
    w, h = 96, 40
    u, v = grid(w, h)
    dents = np.zeros((h, w))
    rnd = np.random.RandomState(7)
    for _ in range(150):
        x, y = rnd.rand(), rnd.rand()
        d = np.hypot((np.mod(u - x + .5, 1) - .5) * w / 4.2, (v - y) * h / 4.2)
        dents = np.maximum(dents, np.clip(1 - d, 0, 1) * (.6 + .4 * rnd.rand()))
    gy, gx = np.gradient(blur(dents, .8))
    t = .48 + (gx + gy) * 1.5 + .34 * np.exp(-((u - .2) / .05) ** 2) + .16 * np.exp(-((u - .7) / .04) ** 2) + (soft_noise(w, h, 9, 179, True) - .5) * .3
    c = ramp(t, '6A3018', 'A2562C', 'D28A50', 'FFD6A8')
    c = mix(c, ramp(soft_noise(w, h, 5, 181, True), '120C0B', '2A1C18'), smooth(.62, 1.0, v + (soft_noise(w, h, 7, 183, True) - .5) * .3) * .85)
    return picture(c, np.ones((h, w)))


@plate
def stove_front():
    """Cast iron with the sign in it: thunder lines round where the eyes and the mouth will be. 24 x 12 units."""
    w, h = 144, 72
    u, v = grid(w, h)
    ink = Ink(w, h, units=(24, 12), big=4)
    for side in (-1, 1):
        for x, y, k in ((10.4, 1.8, .55), (10.4, 5.0, .5), (10.4, 8.0, .5), (10.2, 10.6, .45), (1.3, 1.5, .4)):
            thunder(ink, 12 + side * x, y, k, 2, left=side > 0, width=.26)
        ink.curve([(12 + side * a, b) for a, b in ((.6, 3.2), (2.2, 1.0), (5.4, .7), (8.0, 1.8), (8.4, 4.2))], .42)
    m = ink.mask
    z = blur(m, .7)
    gy, gx = np.gradient(z)
    t = .36 + (soft_noise(w, h, 4, 185) - .5) * .3 + (soft_noise(w, h, 1.4, 186) - .5) * .16 - (gx + gy) * 1.6 + z * .14
    c = ramp(t, '121114', '2A292F', '45444C', '7C7B85')
    rusty = np.clip((soft_noise(w, h, 8, 187) - .62) * 4, 0, .7)
    return picture(mix(c, ramp(soft_noise(w, h, 3, 188), '4A2616', '7A4024'), rusty), np.ones((h, w)))


@plate
def blade_side():
    """The side of the cleaver, 9 x 13 units, its edge at the left: ground bright along it, the sign cut into the steel, the hole in its corner."""
    w, h = 72, 104
    u, v = grid(w, h)
    x, y = u * 9, v * 13
    ink = Ink(w, h, units=(9, 13), big=4)
    for a in (1, -1):
        ink.curve([(5 + a * .3, 5.0), (5 + a * 1.2, 3.9), (5 + a * 2.3, 4.2), (5 + a * 2.2, 5.3), (5 + a * 1.6, 5.0)], .3)
        ink.oval(5 + a * 1.15, 6.6, .62, .36)
        ink.curve([(5, 8.2), (5 + a * 1.3, 7.9), (5 + a * 2.3, 8.4), (5 + a * 2.1, 9.1)], .3)
        for q in (.45, 1.15, 1.75):
            ink.poly([(5 + a * (q - .25), 8.1), (5 + a * (q + .25), 8.1), (5 + a * q, 9.8 if q == 1.15 else 9.0)])
    ink.line([(5, 4.6), (5, 7.7)], .34)
    m = blur(ink.mask, .5)
    gy, gx = np.gradient(m)
    strokes = soft_noise(w, h * 5, 3, 191)[::5]
    edge = x - (.12 + 1.15 * np.abs((v - .5) * 2) ** 3.2)                                       # how far it is from the edge, a belly
    t = .62 + (strokes - .5) * .26 + (soft_noise(w, h, 18, 192) - .5) * .3 - (gx + gy) * 1.7 - m * .34 + .3 * np.exp(-((x * .8 + y * .6 - 6.0) / .7) ** 2)
    c = ramp(t, '43464F', '868C98', 'C3C8D0', 'FFFFFF')
    c = mix(c, ramp(soft_noise(w, h, 3, 193), '4A2A1C', '7A4C30'), np.clip((soft_noise(w, h, 7, 194) - .78) * 4, 0, .35) * (edge > 2.2))
    c = mix(c, ramp(.7 + (strokes - .5) * .5, 'BFC5CE', 'EEF1F4', 'FFFFFF'), smooth(1.95, 1.75, edge))
    c = mix(c, np.broadcast_to(art.rgb('6A6F7A'), c.shape), np.exp(-((edge - 2.0) / .14) ** 2) * .7)
    hole = np.hypot(x - 7.2, y - 1.9)
    c = mix(c, np.broadcast_to(art.rgb('565B66'), c.shape), np.exp(-((hole - .95) / .2) ** 2) * .8)
    return picture(c, np.clip((hole - .8) * 8, 0, 1) * (edge > 0))


@plate
def splash_drop():
    """One finger of a splash, its root below. White, brightest at its edge."""
    w, h = 24, 48
    u, v = grid(w, h)
    x = np.abs(u - .5) * 2
    half = np.where(v < .3, np.sqrt(np.clip(1 - ((v - .2) / .1) ** 2, 0, 1)) * .3, .08 + .92 * smooth(.28, 1, v) ** 1.5)
    d = x / np.maximum(half, 1e-3)
    a = np.clip((1 - d) * 6, 0, 1) * (half > .05)
    return picture(np.full((h, w, 3), 255.), a * (.42 + .5 * smooth(.45, .95, d) + .25 * (v < .3)))


@plate
def pot_lid():
    w, h = 96, 24
    u, v = grid(w, h)
    t = .5 + .34 * np.exp(-((u - .2) / .05) ** 2) + .18 * np.exp(-((u - .66) / .04) ** 2) - .2 * np.exp(-((v - .7) / .05) ** 2) + (soft_noise(w, h, 5, 195, True) - .5) * .35
    return picture(ramp(t, '6A3018', 'A2562C', 'D28A50', 'FFD6A8'), np.ones((h, w)))


@plate
def pan_floor():
    """Tin, brown in its middle from many suppers, a film of fat."""
    n = 48
    u, v = grid(n)
    r = np.hypot(u - .5, v - .5) * 2
    c = ramp(.45 + (soft_noise(n, n, 8, 197) - .5) * .4 - r * .1, '6E5444', 'A68872', 'DCC6B2', 'FFF4E4')
    c = mix(c, ramp(soft_noise(n, n, 5, 198), '3A1C0E', '6E3A1C'), smooth(.75, .1, r + (soft_noise(n, n, 6, 199) - .5) * .5) * .7)
    c = mix(c, np.broadcast_to(art.rgb('F2C060'), c.shape), np.clip((soft_noise(n, n, 6, 200) - .6) * 5, 0, .7))
    return picture(c, np.clip((1 - r) * 20, 0, 1))


@plate
def roast_cut():
    """A slice from the side: a dark crust, rosy inside."""
    w, h = 32, 24
    u, v = grid(w, h)
    e = np.minimum(np.minimum(u, 1 - u) * w, np.minimum(v, 1 - v) * h)
    c = mix(ramp(soft_noise(w, h, 5, 201) * .6 + .2, '8E4038', 'C06E5E', 'E2A08E'), ramp(soft_noise(w, h, 3, 202), '3A1C10', '7E4626'), smooth(4.2, 1.2, e + soft_noise(w, h, 4, 203) * 1.5))
    fat_ = np.clip((soft_noise(w, h, 4, 204) - .7) * 5, 0, .8)
    return picture(mix(c, np.broadcast_to(art.rgb('F0D8B8'), c.shape), fat_), np.ones((h, w)))


def _steak_shape(u, v):
    a = np.arctan2((v - .5) * 9, (u - .5) * 12)
    r = np.hypot((v - .5) * 9, (u - .5) * 12)
    return r - (4.7 + .75 * np.cos(2 * a) + .35 * np.sin(3 * a + .6))


@plate
def steak_top():
    """12 x 9 units: grill marks crossed over a crust, a rim of fat."""
    w, h = 96, 72
    u, v = grid(w, h)
    d = _steak_shape(u, v)
    c = ramp(soft_noise(w, h, 6, 205) * .5 + soft_noise(w, h, 1.8, 206) * .3 + .05, '3E1C10', '6E3820', 'A2623A', 'CE9058')
    x, y = (u - .5) * 12, (v - .5) * 9
    for s in (1, -1):
        bars = np.exp(-(((np.mod((x + s * y) * .5, 1.0) - .5)) / .13) ** 2)
        c = mix(c, np.broadcast_to(art.rgb('190C08'), c.shape), bars * (.8 if s > 0 else .5))
    c = mix(c, ramp(soft_noise(w, h, 4, 207), 'C99A5E', 'F2D6A0'), smooth(-1.0, -.55, d) * (x < 1.5) * .9)
    shine = np.exp(-(((x + 2.4) / 1.6) ** 2 + ((y + 1.6) / .7) ** 2)) * .4
    return picture(c + shine[..., None] * 120, (d < 0).astype(float))


@plate
def steak_edge():
    w, h = 24, 16
    u, v = grid(w, h)
    c = ramp(soft_noise(w, h, 5, 208) * .5 + .15 + .25 * np.exp(-((v - .55) / .2) ** 2), '3A1A10', '7E4030', 'BE7A62')
    return picture(c, np.ones((h, w)))


@plate
def melted():
    n = 40
    u, v = grid(n)
    a = np.arctan2(v - .5, u - .5)
    r = np.hypot(u - .5, v - .5) * 2 + .14 * np.sin(a * 5) + .1 * np.sin(a * 3 + 1)
    return picture(ramp(1 - r + (soft_noise(n, n, 5, 209) - .5) * .4, 'D8A040', 'F6D27E', 'FFF6CC'), np.clip((.8 - r) * 5, 0, 1) * .72)


@plate
def sauce_pool():
    """White: the code tints it."""
    n = 48
    u, v = grid(n)
    a = np.arctan2(v - .5, u - .5)
    r = np.hypot(u - .5, v - .5) * 2 + .07 * np.sin(a * 5) + .05 * np.sin(a * 9 + 1)
    t = .62 + .5 * np.exp(-((r - .74) / .07) ** 2) - r * .18 + .25 * np.exp(-(((u - .36) / .1) ** 2 + ((v - .34) / .05) ** 2))
    return picture(ramp(t, '8E8E94', 'D4D4D8', 'FFFFFF'), np.clip((.88 - r) * 7, 0, 1) * .9)


@plate
def drink():
    """White: the code tints it. u round it, v down it; it darkens to its foot, bubbles rise in it."""
    w, h = 64, 24
    u, v = grid(w, h)
    t = .95 - v * .55 + .3 * np.exp(-((u - .2) / .04) ** 2)
    ink = Ink(w, h, units=(w, h))
    rnd = np.random.RandomState(3)
    for _ in range(16):
        ink.dot(rnd.rand() * w, rnd.rand() * h, .5 + rnd.rand() * .7)
    return picture(ramp(t + ink.mask * .5, '6A6A72', 'C4C4CA', 'FFFFFF'), np.full((h, w), .88))


@plate
def drink_top():
    n = 40
    u, v = grid(n)
    a = np.arctan2(v - .5, u - .5)
    r = np.hypot(u - .5, v - .5) * 2
    t = .7 + .3 * np.exp(-((r - .9) / .06) ** 2) + .16 * np.sin(a * 2 + r * 6)
    return picture(ramp(t, '9A9AA2', 'E0E0E6', 'FFFFFF'), np.clip((1 - r) * 16, 0, 1) * .92)


@plate
def lemon():
    n = 32
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r, a = np.hypot(x, y), np.arctan2(y, x)
    seg = np.abs(np.sin(a * 4)) ** .3
    c = mix(np.broadcast_to(art.rgb('FFF6C8'), (n, n, 3)).astype(float), ramp(soft_noise(n, n, 4, 211), 'F0C030', 'FFE66A'), np.clip(seg * 1.3 - .3, 0, 1) * smooth(.8, .72, r) * smooth(.08, .16, r))
    c = mix(c, np.broadcast_to(art.rgb('E8B020'), c.shape), smooth(.86, .92, r))
    return picture(c, np.clip((1 - r) * 14, 0, 1))


@plate
def shard():
    w, h = 16, 28
    ink = Ink(w, h, units=(8, 14)).poly([(3.4, .4), (7.2, 5.2), (5.4, 13.4), (1.0, 8.2)])
    u, v = grid(w, h)
    m = ink.mask
    rim = np.clip(m - blur(m, 1.4) * .9, 0, 1) * 3
    return picture(ramp(rim + (1 - v) * .4, 'BFE0E4', 'EEF9FA', 'FFFFFF'), np.clip(m * .45 + rim, 0, 1) * (m > .3))
