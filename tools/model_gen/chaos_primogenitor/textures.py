"""What the Chaos Primogenitor models are painted with. Materials (32 x 32, one shared picture, 2 texture pixels a model pixel) and plates
(pictures of their own). The Pathway's colours: chestnut (its own: wood, roots, nests), eggshell, spring light (whatever is being born), ink
black with a green edge (black flame, curses), old red (blood: thread and glass). The later keys add theirs in a file of their own.
"""
import math

import numpy as np

from kit import CELL, art, material, moving, paints, plate

Ink, blur, edge, flat, glow, metal, picture, ramp, soft_noise, stack = (
    getattr(art, n) for n in ('Ink', 'blur', 'edge', 'flat', 'glow', 'metal', 'picture', 'ramp', 'soft_noise', 'stack'))
grid, mix, smooth, solid, brushed, noise, U, V = paints.grid, paints.mix, paints.smooth, paints.solid, paints.brushed, paints.noise, paints.U, paints.V

CHESTNUT, EGGSHELL, SPRING, INK, RED = 'A5673F', 'F1E6CF', 'D9EE7A', '12180F', '8E1B2B'
WOOD = ('2E1A0E', '5E371E', '8A5230', CHESTNUT, 'CF9264', 'EBC096')    # from its shadow to its light
SHELL = ('9C8767', 'CDB992', EGGSHELL, 'FFFBEF')
LIGHT = ('5E7A1E', '9DBB3A', SPRING, 'F6FFC8', 'FFFFFF')
DARK = ('050705', INK, '20301A', '4C7A2C', '9CD24A')
BLOOD = ('2A060C', '5A0F1B', RED, 'C8394A', 'FF9A9A')
GREEN = ('16301A', '2A5528', '4C8238', '7FB24C', 'BEDD7A')
STONE = ('3E3E3A', '66665E', '918F84', 'B9B6A8', 'DEDACB')
TAU = math.tau


def one(c, shape):
    return np.broadcast_to(art.rgb(c), shape + (3,)).astype(float)


def bumps(z, k=1.0):
    """How a height field catches light from the upper left: about -1 .. 1."""
    gy, gx = np.gradient(z)
    return (gx + gy * 1.3) * k


# ------------------------------------------------------------------ materials: wood and soil

@material
def wood(seed):
    return paints.grain(seed, '4A2A16', '7A4828', CHESTNUT, 'CF9264')


@material
def wood_dark(seed):
    return paints.grain(seed, '24140B', '3F2414', '62391F')


@material
def wood_worn(seed):
    """Where hands have held it for years."""
    return solid(noise(9, seed) * .45 + np.exp(-((U - .35) / .16) ** 2) * .3 + soft_noise(CELL, CELL * 2, 2, seed)[::2] * .2, '6A3E22', CHESTNUT, 'D6A273', 'F0CFA6')


@material
def bark(seed):
    z = soft_noise(CELL, CELL * 3, 4.5, seed)[::3] * .7 + soft_noise(CELL, CELL, 2, seed + 1) * .3
    return solid(.45 + bumps(z, 1.6) + (z - .5) * .6, *WOOD[:5])


@material
def bark_dark(seed):
    z = soft_noise(CELL, CELL * 3, 4.5, seed)[::3]
    return solid(.4 + bumps(z, 1.4) + (z - .5) * .6, '140B06', '2C190D', '4A2B17', '6E4425')


@material
def pitch(seed):
    return solid(noise(9, seed) * .6, '050403', '0E0A07')


@material
def twig(seed):
    z = soft_noise(CELL, CELL * 2, 3, seed)[::2]
    return solid(z * .7 + .15, '4E301B', '8A5C36', 'B98A58', 'DDBB88')


@material
def straw(seed):
    z = soft_noise(CELL * 3, CELL, 4, seed)[:, ::3]
    return solid(z * .7 + .2, '9A7A3E', 'CDAF64', 'EBD697', 'FFF4C8')


@material
def soil(seed):
    return solid(noise(3.4, seed) * .75 + soft_noise(CELL, CELL, 1.3, seed + 1) * .25, '1C110A', '3B2616', '5A3C24', '7E5A3A')


@material
def soil_wet(seed):
    return solid(noise(3, seed) * .8, '120A06', '2A1A10', '432B1B')


@material
def moss(seed):
    return solid(noise(2.6, seed) * .7 + soft_noise(CELL, CELL, 1.2, seed + 1) * .3, '1E3418', '3C5E26', '66893A', '9DBB5A')


# ------------------------------------------------------------------ materials: green, eggshell, light

@material
def stem(seed):
    return solid(np.exp(-((U - .33) / .2) ** 2) * .5 + soft_noise(CELL, CELL * 2, 3, seed)[::2] * .4 + .05, *GREEN)


@material
def stem_old(seed):
    return solid(np.exp(-((U - .33) / .2) ** 2) * .4 + soft_noise(CELL, CELL * 2, 3, seed)[::2] * .45, '2A2A14', '4E5226', '747A3A', 'A2A45C')


@material
def leaf(seed):
    return solid(noise(4, seed) * .7 + U * .25, *GREEN)


@material
def eggshell(seed):
    speck = np.clip((soft_noise(CELL, CELL, 1.6, seed + 3) - .8) * 6, 0, .4)
    c = ramp(noise(9, seed) * .35 + (1 - V) * .25 + .38, *SHELL)
    return picture(mix(c, one('A5835A', (CELL, CELL)), speck), np.ones((CELL, CELL)))


@material
def eggshell_in(seed):
    return solid(noise(8, seed) * .5 + .1, 'A8895F', 'D8BE8E', 'F0DDB2')


@material
def light(seed):
    """What is being born: spring light. For .unshaded() models."""
    return solid(noise(7, seed) * .4 + .5, *LIGHT[1:])


@material
def light_core(seed):
    return solid(noise(7, seed) * .4 + .5, SPRING, 'FBFFE4', 'FFFFFF')


@material
def poppy(seed):
    return solid(noise(5, seed) * .7 + (1 - V) * .3, '7A0E12', 'B4201E', 'DE4632', 'FF9068')


@material
def mauve(seed):
    return solid(noise(4, seed) * .8 + .1, '7A5470', 'B088A6', 'DCBCD2', 'FBEAF4')


@material
def rose_deep(seed):
    t = .5 + .5 * np.sin((V * 2.2 + U * 1.1 + noise(9, seed) * .3) * TAU)
    return solid(t * .55 + .1, '3A0812', '6E1424', 'A82A3C', 'D8606A')


# ------------------------------------------------------------------ materials: ink, blood, glass

@material
def ink(seed):
    return solid(noise(6, seed) * .8, '050705', INK, '1E2A18')


@material
def ink_edge(seed):
    return solid(noise(4, seed) * .8 + .1, '1E3014', '4C7A2C', '9CD24A', 'DCFF9A')


@material
def shadow(seed):
    return solid(noise(8, seed) * .9, '060506', '100D0E', '1D181A')


@material
def shadow_edge(seed):
    return solid(noise(5, seed) * .8 + .1, '1A1516', '352A2A', '574644')


@material
def thread(seed):
    """Red thread: twisted."""
    t = .5 + .5 * np.sin((U * 3 + V * 7) * TAU)
    return solid(t * .6 + .12, '4A0A14', RED, 'C8394A', 'F07A80')


@material
def thread_dark(seed):
    t = .5 + .5 * np.sin((U * 3 + V * 7) * TAU)
    return solid(t * .5, '22050A', '4E0D18', '7E1826')


@material
def thread_light(seed):
    t = .5 + .5 * np.sin((U * 3 + V * 7) * TAU)
    return solid(t * .5 + .4, '9DBB3A', SPRING, 'FAFFE0')


@material
def glass_red(seed):
    """Blood as glass: clear within, bright where it breaks."""
    e = np.maximum(np.exp(-U * CELL / 2.6), np.exp(-(1 - U) * CELL / 1.8) * .8)
    e = np.maximum(e, np.exp(-V * CELL / 2.2) * .7)
    streak = np.exp(-((U - V * .5 - .22) / .06) ** 2) * .4
    return solid(e * .6 + streak + noise(9, seed) * .25, '4C0914', '8E1B2B', 'B93246', 'F08C8C', alpha=np.clip(.62 + e * .36 + streak, 0, 1))


@material
def glass_deep(seed):
    return solid(noise(7, seed) * .6 + np.exp(-((U - .3) / .12) ** 2) * .4, '26050B', '560C18', '8E1B2B', alpha=.9)


@material
def glass(seed):
    e = np.maximum(np.exp(-U * CELL / 2.2), np.exp(-(1 - U) * CELL / 1.6) * .8)
    return solid(e * .7 + noise(10, seed) * .25 + .1, 'A8BCAE', 'E2EDE2', 'FFFFFF', alpha=np.clip(.24 + e * .7, 0, 1))


@material
def white(seed):
    """For what the code tints."""
    return solid(noise(9, seed) * .3 + (1 - V) * .3 + .4, 'BDBDC2', 'EEEEF0', 'FFFFFF')


# ------------------------------------------------------------------ materials: stone, metal, cloth

@material
def stone(seed):
    speck = soft_noise(CELL, CELL, 1.2, seed + 2)
    return solid(noise(7, seed) * .5 + noise(3, seed + 1) * .2 + (speck - .5) * .25 + .2, *STONE)


@material
def stone_dark(seed):
    return solid(noise(5, seed) * .6 + soft_noise(CELL, CELL, 1.3, seed + 1) * .2, '1E1E1C', '3A3A36', '5C5B53')


@material
def stone_light(seed):
    return solid(noise(6, seed) * .5 + .35, *STONE[1:])


@material
def steel(seed):
    return brushed(seed, '565B60', '8D9396', 'C6CAC8', 'FFFFFF', contrast=1.3)


@material
def steel_dark(seed):
    return solid(noise(5, seed) * .7 + soft_noise(CELL, CELL, 1.4, seed + 1) * .2, '26282A', '45494B', '6C7170', '949A96')


@material
def rust(seed):
    return solid(noise(4, seed) * .9, '3B2018', '6A3521', '98532E', 'B9713F')


@material
def brass(seed):
    return brushed(seed, '6B4A1A', 'A37A30', 'D9B45E', 'FFF0B4', contrast=1.2)


@material
def gold(seed):
    return brushed(seed, '9A6A1C', 'D19A35', 'F4D074', 'FFF8D8')


@material
def leather(seed):
    return solid(noise(4, seed) * .55 + soft_noise(CELL, CELL, 1.4, seed + 1) * .3 + (1 - V) * .1, '2E1B10', '573620', '7E5334', 'A87850')


@material
def leather_black(seed):
    return solid(noise(4, seed) * .5 + soft_noise(CELL, CELL, 1.4, seed + 1) * .22 + np.exp(-((U - .3) / .12) ** 2) * .3 + (1 - V) * .12 + .06, '100E0E', '262120', '453C38', '85766C')


@material
def cloth_black(seed):
    weave = .5 + .25 * np.sin(U * CELL * math.pi) + .25 * np.sin(V * CELL * math.pi)
    return solid(noise(7, seed) * .55 + weave * .2 + .02, '0A0909', '1A1717', '2E2928', '4A4341')


@material
def cloth_red(seed):
    weave = .5 + .25 * np.sin(U * CELL * math.pi) + .25 * np.sin(V * CELL * math.pi)
    return solid(noise(7, seed) * .6 + weave * .2, '3A0912', '6A1422', RED, 'B63A48')


@material
def linen(seed):
    weave = .5 + .25 * np.sin(U * CELL * math.pi) + .25 * np.sin(V * CELL * math.pi)
    return solid(noise(9, seed) * .5 + weave * .15 + .3, 'B3A486', 'DED2B6', 'F6EFDC', 'FFFFFF')


@material
def wax(seed):
    return solid(noise(7, seed) * .45 + np.exp(-((U - .35) / .18) ** 2) * .3 + (1 - V) * .2, 'B49A6C', 'E2CFA2', 'FAF0D4', 'FFFFFF')


@material
def fur(seed):
    z = soft_noise(CELL * 2, CELL, 3, seed)[:, ::2] * .6 + soft_noise(CELL * 3, CELL, 1.4, seed + 1)[:, ::3] * .4
    return solid(z * .8, '1C1512', '3A2D25', '5C4A3C', '86705C')


@material
def fur_pale(seed):
    return solid(noise(4, seed) * .6 + .2, '7A5E50', 'AE8E7C', 'D9BEAC')


@material
def cap(seed):
    """Of a toadstool nobody should eat."""
    spot = np.clip((soft_noise(CELL, CELL, 5, seed + 1) - .62) * 9, 0, 1)
    c = ramp(noise(8, seed) * .5 + (1 - V) * .4, '3E3420', '6E6238', 'A79A5C')
    return picture(mix(c, one('E6E2BC', (CELL, CELL)), spot * .8), np.ones((CELL, CELL)))


@material
def gill(seed):
    t = .5 + .5 * np.sin(U * 9 * TAU)
    return solid(t * .6 + .2, '6E6044', 'B4A67C', 'E8DEBA')


# ------------------------------------------------------------------ leaves and petals: the tip above, the rib in the middle

def _leaf(w, h, seed, colors, wide=lambda t: np.sin(np.clip(t, 0, 1) ** .75 * math.pi) ** .85, teeth=0, deep=.12, veins=6, slope=.5, rib='D6E9A0', ribs=.8, back=False, spots=None, stalk=.09, rim=None):
    """wide(t): half its width, t 0 at its stalk .. 1 at its tip."""
    u, v = grid(w, h)
    x, t = (u - .5) * 2, 1 - v
    q = (t - stalk) / (1 - stalk)
    half = np.where(q > 0, wide(np.clip(q, 0, 1)), 0) * .97
    if teeth:
        saw = np.mod(t * teeth + .15 * np.sin(t * 40), 1)
        half = half * (1 - deep + deep * saw * (q < .97))
    half = np.maximum(half, np.where(t < stalk * 1.6, .07, 0))
    across = np.abs(x) / np.maximum(half, 1e-3)
    phase = np.mod((t - np.abs(x) * slope) * veins, 1)
    vein = np.exp(-((phase - .5) / .09) ** 2) * smooth(1.0, .55, across) * (np.abs(x) > .05)
    puff = np.sin(phase * math.pi) * .16
    n = soft_noise(w, h, 6, seed) * .3 + soft_noise(w, h, 2.2, seed + 1) * .12
    light = .42 - puff * (-1 if not back else 1) * .8 + n - .2 + np.where(x < 0, .1, -.06) - smooth(.72, 1, across) * .22 + t * .1
    c = ramp(np.clip(light, 0, 1), *colors)
    line = np.exp(-(x / (.05 + .05 * (1 - t))) ** 2)
    c = mix(c, one(rib, x.shape), np.clip(line * ribs + vein * ribs * .55, 0, 1))
    if rim:
        c = mix(c, one(rim, x.shape), smooth(.7, .98, across) * .8)
    if spots:
        c = mix(c, one(spots, x.shape), np.clip((soft_noise(w, h, 4, seed + 7) - .6) * 6, 0, .9))
    return picture(c, ((across <= 1.0) & (half > 0)).astype(float))


@plate
def leaf_rose():
    return _leaf(28, 40, 11, GREEN, teeth=9, deep=.16, veins=6, rib='A9CC74')


@plate
def leaf_young():
    """Of whatever is newly born: sprig, sprout, leaf behind the ear."""
    return _leaf(28, 44, 12, ('3E6A22', '6FA034', 'A9CF4E', SPRING, 'FBFFD8'), wide=lambda t: np.sin(np.clip(t, 0, 1) ** .62 * math.pi) ** .8, veins=5, rib='F4FFC0')


@plate
def leaf_mother():
    """Motherwort's: cut into three long lobes."""
    def wide(t):
        return np.maximum(np.sin(np.clip(t, 0, 1) ** .9 * math.pi) ** 1.1 * .5, .98 * np.exp(-((t - .5) / .1) ** 2) + .6 * np.exp(-((t - .25) / .07) ** 2))
    return _leaf(32, 44, 13, ('1C3A20', '31603A', '558A50', '8CB874', 'C8E0A0'), wide=wide, teeth=11, deep=.14, veins=7, slope=.9, rib='B8D8A0')


@plate
def leaf_iron():
    """Ironbark's: narrow, a blue-grey sickle with a copper rim."""
    return _leaf(20, 48, 14, ('26383A', '45605E', '6E8E86', 'A3BEAE', 'DDE9D4'), wide=lambda t: np.sin(np.clip(t, 0, 1) ** .7 * math.pi) ** .7 * .82, veins=9, slope=.8, rib='D9C49A', rim='B0713F')


@plate
def leaf_poppy():
    def wide(t):
        return (.35 + .65 * np.abs(np.sin(t * 4.5 * math.pi)) ** .6) * np.sin(np.clip(t, 0, 1) ** .8 * math.pi) ** .6
    return _leaf(32, 48, 15, ('223A24', '3C6238', '66904E', '9CC078', 'D2E6AA'), wide=wide, veins=4.5, slope=.2, rib='C2DCA0')


@plate
def leaf_scorpion():
    """Scorpionwort's: dark, spotted, red at its edge."""
    return _leaf(24, 44, 16, ('1A2A1A', '2E4424', '52642E', '8A8E44', 'C6BE74'), wide=lambda t: np.sin(np.clip(t, 0, 1) ** .55 * math.pi) ** 1.0 * .9, veins=5, rib='C9A05A', rim='7A2430', spots='2A1420')


@plate
def leaf_dead():
    return _leaf(28, 40, 17, ('24160C', '4A2E18', '7A5230', 'A87E4E', 'D2B07C'), teeth=7, deep=.3, veins=6, rib='D8B888', spots='2A1A0E')


@plate
def leaf_ivy():
    def wide(t):
        return np.clip(1.0 * np.exp(-((t - .28) / .16) ** 2) + .52 * np.sin(np.clip(t, 0, 1) ** .7 * math.pi) ** .9, 0, 1)
    return _leaf(32, 36, 18, ('12281A', '224A2C', '3E6E3E', '6C9A58', 'B0CC90'), wide=wide, veins=5, slope=.75, rib='C8DCA8')


def _petal(w, h, seed, colors, notch=.08, narrow=.22, veins=9, base=None, line=None, ruffle=.05):
    """Broad above, narrow at its root; fine lines run up it."""
    u, v = grid(w, h)
    x, t = (u - .5) * 2, 1 - v
    half = narrow + (1 - narrow) * np.sin(np.clip(t * .78, 0, 1) * math.pi / 2 * 1.27) ** 1.2
    top = .97 - notch * np.exp(-(x / .22) ** 2) - .3 * np.abs(x) ** 3.2 + ruffle * np.sin(x * 9 + seed) * np.abs(x)
    across = np.abs(x) / np.maximum(half, 1e-3)
    fine = .5 + .5 * np.sin(np.arctan2(x, t + .35) * veins * 5)
    n = soft_noise(w, h, 6, seed)
    c = ramp(np.clip(.32 + t * .3 + (n - .5) * .35 - fine * .1 + np.where(x < 0, .08, -.06) + smooth(top - .13, top, t) * .26 - smooth(.75, 1, across) * .1, 0, 1), *colors)
    if base:
        c = mix(c, one(base, x.shape), smooth(.42, .12, t + np.abs(x) * .2))
    if line:
        c = mix(c, one(line, x.shape), np.exp(-(x / .07) ** 2) * .8 * smooth(1, .7, t))
    return picture(c, ((across <= 1) & (t < top)).astype(float))


@plate
def petal_rose():
    return _petal(28, 32, 21, ('3E0812', '74131F', 'A82A3A', 'D25A62', 'F4A09C'), base='2E060E')


@plate
def petal_poppy():
    return _petal(36, 36, 22, ('7E0F10', 'BC2218', 'E4472C', 'FF7A4C', 'FFC09A'), narrow=.3, base='160A0C', ruffle=.12)


@plate
def petal_pale():
    """Eggshell: blossoms, the flowers of the Undying Lands."""
    return _petal(24, 36, 23, ('B39C76', 'DCCBA4', EGGSHELL, 'FFFDF4', 'FFFFFF'), narrow=.2, line='9A6A48', notch=.0, ruffle=.02)


@plate
def petal_spring():
    return _petal(24, 32, 24, ('8CAC34', 'BFDB56', SPRING, 'F6FFC8', 'FFFFFF'), narrow=.22, base='FFFFE8')


@plate
def petal_mauve():
    return _petal(20, 24, 25, ('8A5A7C', 'BC8AAC', 'E2BCD6', 'FCEAF6', 'FFFFFF'), narrow=.3, notch=.2)


@plate
def thorn():
    """A thorn, its tip above: chestnut, red toward the tip."""
    w, h = 12, 20
    u, v = grid(w, h)
    t = 1 - v
    x = (u - .5) * 2 - .5 * t * t
    half = .82 * (1 - t) ** .8 + .05
    c = ramp(np.clip(.5 - x / np.maximum(half, .05) * .28 + (soft_noise(w, h, 3, 31) - .5) * .2, 0, 1), '3A1D10', '7A4426', 'C28A5A', 'F0CBA0')
    c = mix(c, ramp(np.clip(.6 - x, 0, 1), '4A0D14', 'A02A34', 'E87A74'), smooth(.35, .85, t))
    return picture(c, (np.abs(x) < half).astype(float))


@plate
def thorn_ink():
    w, h = 12, 20
    u, v = grid(w, h)
    t = 1 - v
    x = (u - .5) * 2 - .5 * t * t
    half = .82 * (1 - t) ** .8 + .05
    c = ramp(np.clip(np.abs(x) / np.maximum(half, .05) * .8 + t * .3, 0, 1), '050705', INK, '2C4A1E', '9CD24A')
    return picture(c, (np.abs(x) < half).astype(float))


# ------------------------------------------------------------------ roots, bark, skins that go round (u) and along (v)

def _bark(w, h, seed, colors, groove=5, rings=0, lamp=.3, moss_=0.0, rough=1.0):
    u, v = grid(w, h)
    bend = (soft_noise(w, h, 18, seed, True) - .5) * 1.4
    z = .5 + .5 * np.sin((u * groove + bend) * TAU)
    z = z * .5 + soft_noise(w, h, 5, seed + 1, True) * .35 + soft_noise(w, h, 2, seed + 2, True) * .15
    if rings:
        z = z - .3 * np.exp(-((np.mod(v * rings + (soft_noise(w, h, 9, seed + 3, True) - .5) * .5, 1) - .5) / .07) ** 2)
    lit = .3 + z * .34 * rough + bumps(z, 1.2 * rough) + .24 * np.cos((u - lamp) * TAU)
    c = ramp(np.clip(lit, 0, 1), *colors)
    if moss_:
        m = np.clip((soft_noise(w, h, 9, seed + 5, True) - 1 + moss_) * 5, 0, .9)
        c = mix(c, ramp(soft_noise(w, h, 2.4, seed + 6, True), '2A4420', '5C7E34', '9DBB5A'), m)
    return picture(c, np.ones((h, w)))


@plate
def root_skin():
    return _bark(32, 96, 41, WOOD, groove=3, rings=9)


@plate
def root_dark():
    return _bark(32, 96, 42, ('120A05', '2A180C', '4A2B17', '6E4425', '9A6A42'), groove=3, rings=8)


@plate
def root_pale():
    """Of a young root, pulled out of the ground."""
    return _bark(32, 96, 43, ('6E4C30', 'A37A50', 'D2AE7E', 'EFDCB4', 'FFFAE8'), groove=2, rings=12, rough=.7)


@plate
def bark_skin():
    return _bark(64, 96, 44, WOOD, groove=7, moss_=.32)


@plate
def bark_iron():
    """Of ironbark: dark plates with rust in the furrows."""
    w, h = 48, 96
    u, v = grid(w, h)
    q = np.mod(u * 5 + .5 * np.floor(v * 7) + (soft_noise(w, h, 10, 45, True) - .5) * .7, 1)
    p = np.mod(v * 7 + (soft_noise(w, h, 8, 46, True) - .5) * .8, 1)
    crack = np.maximum(np.exp(-((q - .5) / .1) ** 2), np.exp(-((p - .5) / .08) ** 2))
    lit = .5 + .25 * np.cos((u - .3) * TAU) + (soft_noise(w, h, 3, 47, True) - .5) * .4 - crack * .3
    c = mix(ramp(np.clip(lit, 0, 1), '1C1E20', '3A3F42', '666C6C', '9AA19C'), ramp(soft_noise(w, h, 3, 48, True), '3A1A10', '8E4A26', 'C97A44'), np.clip(crack * 1.1, 0, 1))
    return picture(c, np.ones((h, w)))


@plate
def stem_skin():
    w, h = 24, 96
    u, v = grid(w, h)
    lit = .36 + .26 * np.cos((u - .3) * TAU) + (soft_noise(w, h * 1, 4, 49, True) - .5) * .3
    c = ramp(np.clip(lit, 0, 1), *GREEN)
    c = mix(c, one('8A3A34', (h, w)), np.clip((soft_noise(w, h, 12, 50, True) - .5) * 2, 0, .6))
    return picture(c, np.ones((h, w)))


@plate
def tail_skin():
    """Scorpionwort's stalk: ringed like a scorpion's tail."""
    w, h = 32, 96
    u, v = grid(w, h)
    p = np.mod(v * 7, 1)
    lit = .32 + .28 * np.cos((u - .3) * TAU) + np.sin(p * math.pi) * .25 - np.exp(-(np.minimum(p, 1 - p) / .07) ** 2) * .5 + (soft_noise(w, h, 3, 51, True) - .5) * .2
    return picture(ramp(np.clip(lit, 0, 1), '22120E', '54301C', '96602E', 'D2A04C', 'F6DE96'), np.ones((h, w)))


# ------------------------------------------------------------------ the fruit

def _veins(w, h, seed, units=(24, 24), stems=5, up=True, wide=.55, twigs=4):
    """Veins that branch as they rise."""
    ink, rnd = Ink(w, h, units=units, big=4), np.random.RandomState(seed)
    W, H = units

    def grow(x, y, a, l, k, depth):
        pts = [(x, y)]
        for _ in range(5):
            a += (rnd.rand() - .5) * .5
            x, y = x + math.cos(a) * l / 5, y + math.sin(a) * l / 5
            pts.append((x, y))
        ink.curve(pts, lambda t: k * (1 - .5 * t))
        if depth:
            for s in (-1, 1):
                p = pts[2 + rnd.randint(3)]
                grow(p[0], p[1], a + s * (.5 + rnd.rand() * .5), l * .68, k * .6, depth - 1)
    for i in range(stems):
        grow(W * (i + .5) / stems, H if up else 0, -math.pi / 2 if up else math.pi / 2, H * .5, wide, twigs - 1)
    return ink.mask


@plate
def fruit_skin():
    """Once round a closed fruit, its stalk above: chestnut skin in five folds, spring light in the veins under it."""
    w, h = 96, 64
    u, v = grid(w, h)
    fold = np.abs(np.sin(u * 5 * math.pi))
    m = _veins(w, h, 61, (36, 24), 7, True, .7, 4)
    lit = .22 + fold ** .5 * .34 + (soft_noise(w, h, 6, 62, True) - .5) * .3 + smooth(.8, .1, v) * .12
    c = ramp(np.clip(lit, 0, 1), '3A1D10', '6E3E22', CHESTNUT, 'D8A070', 'F4D8AC')
    c = mix(c, ramp(np.clip(1.1 - v * .3, 0, 1), '9DBB3A', SPRING, 'FBFFE0'), np.clip(m * 1.1, 0, 1) * smooth(.02, .3, v) * .95)
    seam = np.exp(-(fold / .14) ** 2)
    c = mix(c, one('2A140A', (h, w)), seam * .8)
    return picture(c, np.ones((h, w)))


@plate
def husk():
    """A fifth of the opened fruit, from outside; its tip above."""
    w, h = 32, 48
    u, v = grid(w, h)
    x, t = (u - .5) * 2, 1 - v
    half = np.sin(np.clip(t, 0, 1) ** .72 * math.pi * .97 + .06) ** .75 * .98
    across = np.abs(x) / np.maximum(half, 1e-3)
    m = _veins(w, h, 63, (16, 24), 2, True, .6, 4)
    c = ramp(np.clip(.62 - across * .3 + (soft_noise(w, h, 5, 64) - .5) * .35 - x * .1, 0, 1), '3A1D10', '6E3E22', CHESTNUT, 'D8A070', 'F4D8AC')
    c = mix(c, one(SPRING, (h, w)), np.clip(m, 0, 1) * .85)
    return picture(c, (across <= 1).astype(float))


@plate
def husk_in():
    """The same from inside: pale, silky, lit from where the seed lay."""
    w, h = 32, 48
    u, v = grid(w, h)
    x, t = (u - .5) * 2, 1 - v
    half = np.sin(np.clip(t, 0, 1) ** .72 * math.pi * .97 + .06) ** .75 * .98
    across = np.abs(x) / np.maximum(half, 1e-3)
    fine = .5 + .5 * np.sin(np.arctan2(x, t + .3) * 40)
    c = ramp(np.clip(1.05 - t * .55 - across * .3 + fine * .08, 0, 1), 'A8804E', 'E2C48A', 'F6F0B0', SPRING, 'FFFFFF')
    return picture(c, (across <= 1).astype(float))


@plate
def rays():
    """Light out of a crack: white, for .unshaded(). The code tints it."""
    n = 96
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r, a = np.hypot(x, y), np.arctan2(y, x)
    k = (np.abs(np.sin(a * 3.5 + .4)) ** 6 * .8 + np.abs(np.sin(a * 5 + 1.3)) ** 9 * .7 + np.abs(np.sin(a * 8.5)) ** 12 * .4)
    return picture(np.full((n, n, 3), 255.), np.clip(k * smooth(1.0, .1, r) * .8 + np.exp(-(r / .2) ** 2), 0, 1) * smooth(1, .8, r))


@plate
def halo():
    """A soft round light. White."""
    n = 64
    u, v = grid(n)
    r = np.hypot(u - .5, v - .5) * 2
    return picture(np.full((n, n, 3), 255.), np.exp(-(r / .42) ** 2) * smooth(1, .7, r))


@plate
def star():
    """The small star in the crack of the egg: four long points, four short. White."""
    n = 48
    u, v = grid(n)
    x, y = np.abs(u - .5) * 2, np.abs(v - .5) * 2
    p, q = (x + y) / math.sqrt(2), np.abs(x - y) / math.sqrt(2)
    a = np.exp(-(x / (.085 * np.clip(1.02 - y, 0, 1) + .004)) ** 1.6) * (y < 1) + np.exp(-(y / (.085 * np.clip(1.02 - x, 0, 1) + .004)) ** 1.6) * (x < 1)
    a = a + np.exp(-(q / (.05 * np.clip(.62 - p, 0, 1) + .003)) ** 1.6) * (p < .6) + np.exp(-(np.hypot(x, y) / .22) ** 2)
    return picture(np.full((n, n, 3), 255.), np.clip(a, 0, 1))


# ------------------------------------------------------------------ the villain

@plate
def stare():
    """A narrowed eye, 12 x 6 units, seen from the front, its inner corner at its right: heavy lid, chestnut iris, a slit."""
    w, h = 72, 36
    u, v = grid(w, h)
    x, y = (u - .5) * 2, (v - .5) * 2
    lid_ = .1 - .42 * (1 - np.abs(x) ** 2) + .34 * x                    # the upper lid falls toward the nose: it is angry
    low = .72 * (1 - np.abs(x) ** 2.2) + .12 * x
    inside = (y > lid_) & (y < low) & (np.abs(x) < .97)
    r = np.hypot((x - .02) * 1.55, (y - .16) * .82)
    ray = .5 + .5 * np.sin(np.arctan2(y - .16, (x - .02) * 1.9) * 15)
    white_ = ramp(np.clip(.95 - np.abs(x) * .45 - smooth(.35, 0, y - lid_) * .55 + (soft_noise(w, h, 6, 71) - .5) * .15, 0, 1), '6E5A42', 'C4AE86', EGGSHELL, 'FFFDF2')
    iris = ramp(np.clip(1.15 - r * 1.5 + ray * .25 - smooth(.3, 0, y - lid_) * .4, 0, 1), '2E150A', '6E3A1C', 'C77A38', 'FFD27A')
    c = mix(white_, iris, np.clip((.56 - r) * 12, 0, 1))
    c = mix(c, one('060403', (h, w)), np.clip((1 - np.hypot((x - .02) / .075, (y - .16) / .62)) * 7, 0, 1))
    c = mix(c, one('FFFFFF', (h, w)), np.clip((1 - np.hypot((x + .16) / .07, (y - .02) / .11)) * 5, 0, 1))
    rim = np.maximum(np.exp(-((y - lid_) / .1) ** 2) * (y > lid_ - .3), np.exp(-((y - low) / .055) ** 2) * .8) * (np.abs(x) < .99)
    c = mix(c, one('120B08', (h, w)), np.clip(rim * 1.3, 0, 1))
    brow = np.exp(-((y - lid_ + .24) / (.12 * (1 - .4 * x))) ** 2) * (np.abs(x) < .95)
    c = np.where(inside[..., None] | (rim > .25)[..., None], c, one('17100D', (h, w)))
    return picture(c, np.clip(np.maximum(np.maximum(inside.astype(float), rim * 1.3), brow * .9), 0, 1))


@plate
def shade_cloth():
    """The villain's shadow as cloth: near-black folds, below it goes up in smoke. u round it, v down it."""
    w, h = 96, 96
    u, v = grid(w, h)
    z = .5 + .5 * np.sin((u * 9 + (soft_noise(w, h, 22, 72, True) - .5) * 1.2) * TAU)
    c = ramp(np.clip(.15 + z * .4 + (soft_noise(w, h, 6, 73, True) - .5) * .3, 0, 1), '050405', '0F0C0D', '1E1819', '3A2E2C')
    n = soft_noise(w, h, 10, 74, True) * .6 + soft_noise(w, h, 4, 75, True) * .4
    return picture(c, np.clip((1.16 - v - n * .42) * 5, 0, 1) * .96)


@plate
def long_shadow():
    """A shadow thrown over the ground, 128 x 128, its feet below in the middle: a tall hat, a cloak, two arms whose fingers spread over a cone."""
    n = 192
    u, v = grid(n)
    ink = Ink(n, n, units=(48, 48), big=4)
    ink.poly([(22.6, 48), (25.4, 48), (27.2, 38), (30.4, 24), (27.6, 17), (25.6, 15.4), (25.4, 12.6), (28.2, 12.2), (28.2, 11.2), (25.8, 10.8), (25.6, 3.4), (22.4, 3.4), (22.2, 10.8), (19.8, 11.2), (19.8, 12.2), (22.6, 12.6), (22.4, 15.4), (20.4, 17), (17.6, 24), (20.8, 38)])
    for s in (-1, 1):
        q = lambda x, y: (24 + s * x, y)
        ink.curve([q(2.6, 19), q(7.4, 20.6), q(11.4, 17.4), q(14.2, 13.0)], lambda t: 3.0 - 1.4 * t)
        for k, (a, b, l) in enumerate(((-.25, 0, 7.6), (.12, .3, 9.4), (.42, .1, 9.8), (.74, 0, 8.6), (1.5, -.6, 5.2))):       # long fingers with a crook in them
            x0, y0 = 14.2 + .5 * k * .5, 13.0 + k * .3
            dx, dy = math.sin(a + .1), -math.cos(a + .1)
            ink.curve([q(x0, y0), q(x0 + dx * l * .5 + .5, y0 + dy * l * .5), q(x0 + dx * l + b, y0 + dy * l)], lambda t: 1.25 * (1 - t) + .22)
    m = np.maximum(blur(ink.mask, 1.0), blur(ink.mask, 3.5) * .55)
    m = np.clip(m * (1.05 - .25 * soft_noise(n, n, 8, 76)), 0, 1)
    return picture(ramp(soft_noise(n, n, 9, 77), '050404', '0E0A0B'), m * smooth(-.05, .25, v) * .84 * smooth(1.02, .9, np.abs(u - .5) * 2))


@plate
def fist_print():
    """Cracks in the ground from a hard blow."""
    n = 96
    u, v = grid(n)
    ink, rnd = Ink(n, n, units=(24, 24), big=4), np.random.RandomState(78)
    for i in range(9):
        a, x, y, l = i * TAU / 9 + rnd.rand() * .4, 12, 12, 7 + rnd.rand() * 4.4
        pts = [(x, y)]
        for _ in range(5):
            a += (rnd.rand() - .5) * .9
            x, y = x + math.cos(a) * l / 5, y + math.sin(a) * l / 5
            pts.append((x, y))
        ink.line(pts, lambda t: .9 * (1 - t) + .16)
        p = pts[3]
        ink.line([p, (p[0] + math.cos(a + 1) * 2, p[1] + math.sin(a + 1) * 2)], .3)
    r = np.hypot(u - .5, v - .5) * 2
    m = ink.mask
    c = mix(one('0D0806', (n, n)), one('6E5A46', (n, n)), np.clip(np.roll(m, 1, 0) - m, 0, 1))
    return picture(c, np.clip(m + np.roll(m, 1, 0) * .4 + smooth(.5, 0, r) * .35, 0, 1) * smooth(1, .75, r) * .9)


# ------------------------------------------------------------------ the garden

@plate
def shear_blade():
    """One blade of the shears, its tip above: old steel, a bright ground edge at its left, a leaf etched in it."""
    w, h = 32, 96
    u, v = grid(w, h)
    c = ramp(np.clip(.36 + (soft_noise(w, h * 3, 4, 81)[::3] - .5) * .3 + (soft_noise(w, h, 9, 82) - .5) * .3 + np.exp(-((u - .6) / .1) ** 2) * .2, 0, 1), '3A3E40', '6A7070', 'A4AAA6', 'E8EAE4')
    c = mix(c, ramp(soft_noise(w, h, 3, 83), '5A2E1A', '9A5A34'), np.clip((soft_noise(w, h, 8, 84) - .66) * 5, 0, .75) * smooth(.12, .4, u))
    edge_ = smooth(.24, .14, u)
    c = mix(c, ramp(np.clip(.7 + (soft_noise(w * 1, h * 4, 5, 85)[::4] - .5), 0, 1), 'C6CCC8', 'FFFFFF'), edge_)
    ink = Ink(w, h, units=(8, 24), big=4)
    ink.curve([(4.9, 22), (4.6, 17), (5.1, 12), (4.4, 7)], .22)
    for k, y in enumerate((19, 15.6, 12.4, 9.4)):
        s = -1 if k % 2 else 1
        ink.curve([(4.8, y), (4.8 + s * .9, y - 1.6), (4.8 + s * 1.5, y - 1.7)], .2).curve([(4.8, y), (4.8 + s * 1.3, y - .6), (4.8 + s * 1.5, y - 1.7)], .2)
    m = ink.mask * smooth(.3, .4, u)
    c = mix(c, one('22262A', (h, w)), m * .8)
    c = mix(c, one('F4F6F0', (h, w)), np.roll(m, (1, 1), (0, 1)) * (1 - m) * .5)
    return picture(c, np.ones((h, w)))


@plate
def scythe_blade():
    """Along the blade of the scythe: its point at the left, its edge below."""
    w, h = 128, 24
    u, v = grid(w, h)
    c = ramp(np.clip(.32 + (soft_noise(w * 2, h, 5, 86)[:, ::2] - .5) * .3 + np.exp(-((v - .3) / .12) ** 2) * .24, 0, 1), '303436', '5E6464', '9AA09C', 'E4E6E0')
    dents = np.exp(-(((np.mod(u * 14, 1) - .5) / .3) ** 2 + ((v - .5) / .16) ** 2))
    c = mix(c, one('4A5050', (h, w)), dents * .45)
    c = mix(c, ramp(soft_noise(w, h, 3, 87), '4A2616', '8E5230'), np.clip((soft_noise(w, h, 9, 88) - .64) * 5, 0, .7) * smooth(.8, .6, v))
    c = mix(c, ramp(np.clip(.75 + (soft_noise(w, h, 4, 89) - .5), 0, 1), 'C8CEC8', 'FFFFFF'), smooth(.7, .82, v))
    c = mix(c, one('4C7A2C', (h, w)), smooth(.8, .95, v) * np.clip((soft_noise(w, h, 5, 90) - .5) * 3, 0, .6))                   # sap
    return picture(c, np.ones((h, w)))


@plate
def grass_tuft():
    """Cut grass and stalks, their ears above."""
    w, h = 40, 56
    ink, rnd = Ink(w, h, units=(20, 28), big=4), np.random.RandomState(91)
    ears = Ink(w, h, units=(20, 28), big=4)
    for i in range(11):
        x = 3 + i * 1.4 + rnd.rand() * .6
        a, l = (x - 10) * .5 + rnd.rand() - .5, 15 + rnd.rand() * 10
        ink.curve([(10 + (x - 10) * .5, 27.6), (x + a * .3, 27 - l * .5), (x + a, 27.4 - l)], lambda t: .95 - .55 * t)
        if i % 2:
            for k in range(5):
                q = 26.6 - l + k * 1.15
                for s in (-1, 1):
                    ears.line([(x + a, q + .8), (x + a + s * .85 * (1 - .1 * k), q - .5)], .8)
    m, e = ink.mask, ears.mask
    u, v = grid(w, h)
    c = ramp(np.clip(.3 + (1 - v) * .5 + (soft_noise(w, h, 2.5, 92) - .5) * .6, 0, 1), '3C5A22', '7A9A3A', 'C0C860', 'F0E8A0')
    c = mix(c, ramp(np.clip(.5 + bumps(blur(e, .8), 1.2), 0, 1), '8A5E24', 'D0A048', 'FFE8A0'), np.clip(e * 1.3, 0, 1))
    return picture(c, np.clip(np.maximum(m, e) * 1.4, 0, 1))


@plate
def bed_top():
    """The dug ground of a bed, 24 x 24 units: rows, crumbs, a few pebbles."""
    n = 72
    u, v = grid(n)
    rows_ = .5 + .5 * np.sin((u * 4 + (soft_noise(n, n, 18, 93) - .5) * .4) * TAU)
    z = rows_ * .6 + soft_noise(n, n, 4, 94) * .3 + soft_noise(n, n, 1.6, 95) * .2
    c = ramp(np.clip(.12 + z * .5 + bumps(z, 1.0), 0, 1), '160D07', '2E1D12', '4E3320', '7A5638')
    peb = np.clip((soft_noise(n, n, 4, 96) - .86) * 9, 0, 1)
    c = mix(c, one('9A8E78', (n, n)), peb * .8)
    return picture(c, np.ones((n, n)))


@plate
def label_():
    """A paper label on a bottle: an egg held by roots. 8 x 8 units."""
    n = 40
    u, v = grid(n)
    c = ramp(soft_noise(n, n, 8, 97) * .5 + .35, 'C4AE80', 'E8D8B0', 'FAF2DC')
    ink = Ink(n, n, units=(10, 10), big=4)
    ink.oval(5, 4.2, 1.7, 2.3, .4)
    ink.line([(5.2, 2.2), (4.6, 3.4), (5.5, 4.2), (4.9, 5.2)], .28)
    for s in (-1, 1):
        ink.curve([(5 + s * 2.4, 3.0), (5 + s * 2.2, 5.6), (5 + s * .4, 7.0), (5 + s * .3, 9)], .34)
        ink.curve([(5 + s * 1.5, 6.4), (5 + s * 2.4, 7.6), (5 + s * 3.4, 8)], .26)
    c = mix(c, one('4A2A16', (n, n)), np.clip(ink.mask * 1.3, 0, 1))
    b = np.maximum(np.abs(u - .5), np.abs(v - .5)) * 2
    c = mix(c, one(RED, (n, n)), ((b > .84) & (b < .92)).astype(float) * .8)
    return picture(c, (b < .98 - .05 * soft_noise(n, n, 4, 98)).astype(float))


@plate
def liquid():
    """What is in a bottle: white, the code tints it. A line of light on its surface, bubbles."""
    w, h = 48, 32
    u, v = grid(w, h)
    t = .5 + .25 * np.cos((u - .3) * TAU) + (soft_noise(w, h, 7, 99, True) - .5) * .35 + smooth(.14, .0, v) * .5
    bub = np.clip((soft_noise(w, h, 2.4, 100, True) - .82) * 9, 0, 1)
    return picture(mix(ramp(np.clip(t, 0, 1), '7E7E86', 'C8C8CE', 'FFFFFF'), one('FFFFFF', (h, w)), bub), np.full((h, w), .95))


# ------------------------------------------------------------------ fire: black with a green edge, and the spring sun

def _tongues(w, h, seed, p, n, colors, lean=.25, sharp=6.0, licks=3, hollow=0.0):
    """One of n pictures of a fire that burns up (its foot below); the last runs into the first."""
    u, v = grid(w, h)
    up, q = 1 - v, p / n
    rise = np.zeros((h, w))
    for k, (s, m, amount) in enumerate(((12, 1, .6), (5.5, 2, .4))):
        tall = soft_noise(w, h * 2, s, seed + k)
        a, b = np.roll(tall, -int(q * h * m), 0)[:h], np.roll(tall, h - int(q * h * m), 0)[:h]
        rise += (a * (1 - q) + b * q) * amount
    sway = lean * np.sin(up * 5 - q * TAU) * up
    x = (u - .5) * 2 + sway
    half = np.sin(np.clip(up * .84 + .1, 0, 1) * math.pi) ** .8 * smooth(1.05, .8, np.abs((u - .5) * 2))
    lick = .5 + .5 * np.cos(x * licks * math.pi + 1.5 * np.sin(up * 4 + q * TAU))
    d = half * (.55 + .45 * lick) - np.abs(x) * .75 - up * .55 + (rise - .45) * .95 * (.35 + up)
    a = np.clip(d * sharp, 0, 1) * smooth(0, .1, up)
    t = np.clip(d * 2.2, 0, 1)
    if hollow:
        a = a * (1 - hollow * smooth(.25, .7, d))
    return ramp(1 - t, *colors), a


@moving(2, 8)
def black_fire():
    """Black flame, 24 x 36 units: ink within, a line of green where it ends."""
    w, h, out = 40, 60, []
    for p in range(8):
        c, a = _tongues(w, h, 111, p, 8, ('040604', '0A100A', INK, '1E3A18', '5FA02E', 'D2FF8A'))
        out.append(np.asarray(picture(c, a * .97)))
    return art.Image.fromarray(np.concatenate(out), 'RGBA')


@moving(2, 8)
def spring_fire():
    """The spring sun as a flame: white within, green-gold at its edge."""
    w, h, out = 40, 60, []
    for p in range(8):
        c, a = _tongues(w, h, 121, p, 8, ('FFFFDC', 'F8FDAE', 'EAF78E', 'CFE862', '9CC234', '5E8A1E'))
        out.append(np.asarray(picture(c, a * .92)))
    return art.Image.fromarray(np.concatenate(out), 'RGBA')


def _lick(seed, colors, n=8, w=30, h=54):
    """n pictures of one tongue of fire that winds up and lets a small one go; the last runs into the first."""
    out = []
    u, v = grid(w, h)
    up = 1 - v
    for p in range(n):
        q = p / n * TAU
        wave = .34 * np.sin(up * 5.2 - q + seed) * up ** 1.1
        x = (u - .5) * 2 + wave
        half = .62 * np.sin(np.clip(up * .93 + .07, 0, 1) ** .55 * math.pi) ** 1.15
        d = (half - np.abs(x)) * 1.5
        for side, at in ((1, 0), (-1, .5)):                                                     # small licks: they leave its side and go out above
            t_ = (p / n + at) % 1
            y0 = .2 + .62 * t_
            size = .3 * math.sin(math.pi * min(1, t_ * 1.05)) ** .7
            lx = (u - .5) * 2 - side * (.42 + .22 * math.sin(t_ * 4)) - .2 * side * (up - y0)
            ly = (up - y0) / .2
            bump = size * np.clip(1 - np.abs(ly) ** 1.6, 0, 1) * (1 - .35 * ly) * .8 - np.abs(lx)
            d = np.maximum(d, bump * 1.7)
        a = np.clip(d * 9, 0, 1) * smooth(0, .06, up)
        out.append(np.asarray(picture(ramp(1 - np.clip(d * 2.6, 0, 1), *colors), a)))
    return art.Image.fromarray(np.concatenate(out), 'RGBA')


@moving(2, 8)
def black_lick():
    """One tongue of black flame, 15 x 27 units."""
    return _lick(0, ('030503', '070C07', INK, '1E3A18', '5FA02E', 'DCFF92'))


@moving(2, 8)
def spring_lick():
    """One tongue of the spring sun."""
    return _lick(2, ('FFFFD2', 'F6FCA2', 'E6F584', 'CBE45C', '9CC234', '5E8A1E'))


@moving(2, 6)
def candle_fire():
    w, h, out = 14, 28, []
    u, v = grid(w, h)
    for p in range(6):
        q = p / 6 * TAU
        up = 1 - v
        x = (u - .5) * 2 + .28 * np.sin(up * 4 - q) * up
        half = np.sin(np.clip(up * .9 + .08, 0, 1) ** .8 * math.pi) ** 1.1 * .62
        d = 1 - np.abs(x) / np.maximum(half, .02)
        out.append(np.asarray(picture(ramp(np.clip(d * .9 + .1 - np.abs(up - .4) * .35, 0, 1), '7EA428', SPRING, 'FFFFD8', 'FFFFFF'), np.clip(d * 3, 0, 1))))
    return art.Image.fromarray(np.concatenate(out), 'RGBA')


@plate
def fire_veins():
    """Veins that burn, on nothing: 24 x 36 units, from the heart (a third from above) into every limb."""
    w, h = 72, 108
    ink, rnd = Ink(w, h, units=(24, 36), big=4), np.random.RandomState(131)

    def grow(x, y, a, l, k, depth):
        pts = [(x, y)]
        for _ in range(5):
            a += (rnd.rand() - .5) * .6
            x, y = x + math.cos(a) * l / 5, y + math.sin(a) * l / 5
            pts.append((x, y))
        ink.curve(pts, lambda t: k * (1 - .45 * t))
        if depth:
            for s in (-1, 1):
                q = pts[2 + rnd.randint(4)]
                grow(q[0], q[1], a + s * (.35 + rnd.rand() * .5), l * .66, k * .66, depth - 1)
    for a, l in ((-2.6, 10), (-1.6, 9), (-.55, 10), (.25, 10), (1.1, 15), (1.6, 17), (2.1, 15), (2.9, 10)):
        grow(12, 12, a, l, 1.05, 3)
    ink.dot(12, 12, 1.5)
    m = ink.mask
    soft = blur(m, 2.2)
    return picture(ramp(np.clip(m * .8 + soft * .5, 0, 1), '8AB02E', SPRING, 'FFFFD0', 'FFFFFF'), np.clip(m * 1.2 + soft * .75, 0, 1))


# ------------------------------------------------------------------ the circle, the souls

@plate
def circle_lines():
    """The magic circle, 4 blocks wide: chalk on the ground, three rings, writing between them, in its middle an egg held by roots."""
    n = 256
    u, v = grid(n)
    ink = Ink(n, n, units=(64, 64), big=3)
    c = 32
    for r, w in ((30.6, .7), (28.2, .3), (22.4, .3), (21.4, .6), (12.6, .4)):
        ink.oval(c, c, r, None, w)
    for i in range(26):                                                # letters nobody reads twice
        a = i / 26 * TAU
        art.letter(ink, (i * 5 + 3) % 14, c + 25.3 * math.sin(a), c - 25.3 * math.cos(a), .42, 1.5, math.degrees(a))
    for i in range(6):                                                 # places of the candles, joined to a star
        a, b = i / 6 * TAU, (i + 2) / 6 * TAU
        ink.line([(c + 21.4 * math.sin(a), c - 21.4 * math.cos(a)), (c + 21.4 * math.sin(b), c - 21.4 * math.cos(b))], .42)
        ink.oval(c + 21.4 * math.sin(a), c - 21.4 * math.cos(a), 2.6, None, .5)
    ink.oval(c, c - 1.4, 5.0, 6.9, .8)
    ink.line([(c + .8, c - 8.2), (c - .7, c - 5.0), (c + 1.2, c - 2.6), (c - .5, c + .4)], .55)
    for s in (-1, 1):
        ink.curve([(c + s * 7.6, c - 5.4), (c + s * 6.8, c + 2.2), (c + s * 2.4, c + 6.4), (c + s * 1.0, c + 11.8)], lambda t: 1.0 - .4 * t)
        ink.curve([(c + s * 5.0, c + 4.4), (c + s * 7.6, c + 7.2), (c + s * 10.2, c + 6.8)], lambda t: .8 - .4 * t)
        ink.curve([(c + s * 3.0, c + 6.0), (c + s * 5.0, c + 9.6), (c + s * 7.0, c + 10.4)], lambda t: .7 - .4 * t)
    m = ink.mask
    rub = .55 + .6 * soft_noise(n, n, 6, 141) - .25 * (soft_noise(n, n, 1.5, 142) > .72)
    dust = blur(m, 3.0) * .4
    r = np.hypot(u - .5, v - .5) * 2
    dark = smooth(.97, .9, r) * .34
    a = np.clip(m * rub * 1.25 + dust, 0, 1)
    c_ = mix(one('0E0B08', (n, n)), ramp(np.clip(rub, 0, 1), 'B8A884', EGGSHELL, 'FFFFFF'), np.clip(a * 1.1, 0, 1))
    return picture(c_, np.clip(np.maximum(a, dark), 0, 1))


@plate
def circle_glow():
    """The same place awake: spring light in the grooves, for .unshaded(). White."""
    n = 192
    u, v = grid(n)
    ink = Ink(n, n, units=(64, 64), big=3)
    for r, w in ((30.6, .9), (21.4, .8), (12.6, .7)):
        ink.oval(32, 32, r, None, w)
    for i in range(6):
        a, b = i / 6 * TAU, (i + 2) / 6 * TAU
        ink.line([(32 + 21.4 * math.sin(a), 32 - 21.4 * math.cos(a)), (32 + 21.4 * math.sin(b), 32 - 21.4 * math.cos(b))], .6)
    ink.oval(32, 30.6, 5.0, 6.9, 1.0)
    m = ink.mask
    return picture(np.full((n, n, 3), 255.), np.clip(m * .9 + blur(m, 3.5) * 1.1 + blur(m, 9) * .5, 0, 1))


@plate
def soul():
    """A soul, 16 x 32 units: a long pale veil that hangs over a bowed head; where a face would be two hollows look down. It ends in threads.
    White, the code tints it."""
    w, h = 48, 96
    u, v = grid(w, h)
    x = (u - .5) * 2 + .1 * np.sin(v * 7 + 1) * smooth(.45, 1, v)
    half = np.where(v < .06, 0, .40 * np.sqrt(np.clip(1 - ((.2 - np.clip(v, 0, .2)) / .15) ** 2, 0, 1)) + .30 * smooth(.2, .46, v) - .5 * smooth(.5, 1.05, v))
    n = soft_noise(w, h * 1, 9, 151) * .5 + soft_noise(w * 2, h, 3.4, 152)[:, ::2] * .5
    hang = .5 + .5 * np.sin((x / np.maximum(half, .15) * 2.6 + (n - .5) * .9) * math.pi)
    d = np.where(half > .02, 1 - np.abs(x) / np.maximum(half, .02), 0)
    threads = smooth(.95, .35, v + (hang - .5) * .5 + (n - .5) * .5)                         # below it frays
    a = np.clip(d * 3.2, 0, 1) * threads
    t = .3 + hang * .42 + smooth(.4, 0, v) * .22 + np.clip(.35 - d, 0, 1) * .5
    hollow = np.zeros((h, w))
    for s in (-1, 1):
        ex, ey = x - s * .16, (v - .205 - s * (x - s * .16) * .06) * 3
        hollow = np.maximum(hollow, np.clip((1.2 - np.hypot(ex / .1, ey / (.075 + .05 * (ey > 0)))) * 1.8, 0, 1))
    shade = np.exp(-((x / .3) ** 2 + ((v - .24) / .09) ** 2)) * .4
    c = mix(ramp(np.clip(t - shade, 0, 1), '74868A', 'C2D2CC', 'FFFFFF'), one('0E140E', (h, w)), hollow * .85)
    return picture(c, np.clip(a * (.5 + .32 * hang), 0, 1))


# ------------------------------------------------------------------ stone

def _cracks(w, h, seed, count, units, wide=.35, length=9):
    ink, rnd = Ink(w, h, units=units, big=4), np.random.RandomState(seed)
    for _ in range(count):
        x, y, a = rnd.rand() * units[0], rnd.rand() * units[1], rnd.rand() * TAU
        pts = [(x, y)]
        for _ in range(7):
            a += (rnd.rand() - .5) * 1.3
            x, y = x + math.cos(a) * length / 7, y + math.sin(a) * length / 7
            pts.append((x, y))
        ink.line(pts, lambda t: wide * (1.1 - t))
    return ink.mask


def _stone(w, h, light, seed, cracks=5, green=.3, units=(48, 32), wrap=True):
    lit = light + (soft_noise(w, h, 9, seed, wrap) - .5) * .3 + (soft_noise(w, h, 2, seed + 1, wrap) - .5) * .16
    c = ramp(np.clip(lit, 0, 1), '2A2A27', '56564F', '86847A', 'B4B1A3', 'E2DECE')
    c = mix(c, ramp(soft_noise(w, h, 3, seed + 2), '2C3A20', '5A6E3A', '94A062'), np.clip((soft_noise(w, h, 10, seed + 3, wrap) - 1 + green + (.45 - light) * .4) * 3.5, 0, .8))
    m = _cracks(w, h, seed + 4, cracks, units)
    c = mix(c, one('F0ECDC', (h, w)), np.clip(np.roll(m, (1, 1), (0, 1)) - m, 0, 1) * .5)
    return mix(c, one('14130F', (h, w)), np.clip(m * 1.2, 0, 1))


@plate
def stone_folds():
    """Her cloak from outside, u from its left hem round the back to its right one, v down: long folds, deeper below; cracks, moss at its hem."""
    w, h = 192, 96
    u, v = grid(w, h)
    p = (u * 15 + .25 * np.sin(v * 3 + u * 9)) * TAU
    fold = .5 + .5 * np.sin(p)
    deep = .25 + .75 * smooth(0, .6, v)
    light = .54 + (fold - .5) * .44 * deep + .08 * np.cos(p) - .1 * v
    return picture(_stone(w, h, light, 161, 9, .24 + .0, (96, 48)) * (1 - .25 * smooth(.85, 1, v))[..., None], np.ones((h, w)))


@plate
def stone_veil():
    """The veil over her head, u from its right hem round the back to the left one: thin cloth in a few soft folds, a border along its hem."""
    w, h = 128, 80
    u, v = grid(w, h)
    p = (u * 5 + .5 * v) * TAU
    light = .6 + .14 * np.sin(p) * smooth(.1, .8, v) + .05 * np.sin(p * 2.3) - .06 * v
    b = np.minimum(np.minimum(u, 1 - u) * 5, (1 - v) * 2.4)
    light = light + .2 * np.exp(-((b - .16) / .05) ** 2) - .22 * np.exp(-((b - .27) / .04) ** 2)
    return picture(_stone(w, h, light, 165, 4, .16, (64, 40), False), np.ones((h, w)))


@plate
def stone_lining():
    """The inside of it: smooth, dark, small stars cut into it."""
    w, h = 128, 64
    u, v = grid(w, h)
    p = u * 15 * TAU
    c = _stone(w, h, .26 + .1 * np.sin(p) - .08 * v, 171, 5, .1, (64, 32))
    rnd = np.random.RandomState(172)
    ink = Ink(w, h, units=(64, 32), big=4)
    for _ in range(34):
        x, y, k = rnd.rand() * 64, 2 + rnd.rand() * 28, .5 + rnd.rand() * .8
        ink.line([(x - k, y), (x + k, y)], .3).line([(x, y - k * 1.4), (x, y + k * 1.4)], .3)
    return picture(mix(c, one(SPRING, (h, w)), np.clip(ink.mask * 1.2, 0, 1) * .8), np.ones((h, w)))


@plate
def stone_gown():
    """Her gown once round: narrow folds, a girdle of cord above."""
    w, h = 96, 96
    u, v = grid(w, h)
    p = (u * 11 + .15 * np.sin(v * 5)) * TAU
    light = .56 + .26 * np.sin(p) * smooth(.12, .4, v) + .08 * np.cos(p)
    cord = np.exp(-((v - .2) / .025) ** 2)
    light = light + cord * (.3 * np.sin(u * 40 * TAU) + .1) - np.exp(-((v - .25) / .02) ** 2) * .25
    return picture(_stone(w, h, light, 181, 6, .2, (48, 48)), np.ones((h, w)))


@plate
def stone_face():
    """A calm face with its eyes shut, 8 x 10 units, worn by rain; a crack runs from the brow through one eye like a tear."""
    w, h = 64, 80
    u, v = grid(w, h)
    x, y = (u - .5) * 8, v * 10
    light = .72 - (x / 4.2) ** 2 * .3 - x * .035
    light -= np.exp(-(((np.abs(x) - 1.45) / 1.0) ** 2 + ((y - 4.1) / .62) ** 2)) * .24            # sockets
    light += np.exp(-(((np.abs(x) - 1.45) / .85) ** 2 + ((y - 4.45) / .42) ** 2)) * .2            # the lids
    light -= np.exp(-((x - .55) / .3) ** 2) * smooth(3.6, 4.2, y) * smooth(6.4, 5.8, y) * .2       # beside the nose
    light -= np.exp(-((x / .8) ** 2 + ((y - 6.35) / .2) ** 2)) * .22
    light += np.exp(-((x / .75) ** 2 + ((y - 7.75) / .3) ** 2)) * .1
    ink = Ink(w, h, units=(8, 10), big=8)
    for s in (-1, 1):
        ink.curve([(4 + s * .65, 4.7), (4 + s * 1.4, 5.02), (4 + s * 2.3, 4.6)], .2)                # the shut eyes
        ink.curve([(4 + s * .6, 3.35), (4 + s * 1.5, 3.0), (4 + s * 2.5, 3.45)], .12)
        for k in range(4):
            ink.line([(4 + s * (1.0 + k * .35), 4.95 - .05 * k), (4 + s * (1.05 + k * .4), 5.25 - .06 * k)], .09)
    ink.curve([(3.2, 7.22), (3.7, 7.1), (4, 7.2), (4.3, 7.1), (4.8, 7.22)], .17)
    m = ink.mask
    c = _stone(w, h, light, 191, 0, .12, (8, 10), False)
    c = mix(c, one('2A2823', (h, w)), np.clip(m * 1.1, 0, 1) * .85)
    crack = Ink(w, h, units=(8, 10), big=8).line([(5.0, 0), (5.4, 1.2), (4.9, 2.2), (5.6, 3.3), (5.4, 4.8), (5.9, 6.0), (5.6, 7.4), (6.2, 8.6)], lambda t: .26 * (1.1 - t)).line([(4.9, 2.2), (4.1, 2.7)], .12).line([(5.9, 6.0), (6.8, 6.4)], .12).mask
    c = mix(c, one('F0ECDC', (h, w)), np.clip(np.roll(crack, 1, 1) - crack, 0, 1) * .6)
    return picture(mix(c, one('0E0D0A', (h, w)), np.clip(crack * 1.2, 0, 1)), np.ones((h, w)))


@plate
def stone_plinth():
    w, h = 128, 32
    u, v = grid(w, h)
    ink = Ink(w, h, units=(64, 16), big=4)
    for i in range(8):                                                 # an egg between two roots, eight times
        x = 4 + i * 8
        ink.oval(x, 7.6, 1.5, 2.1, .36)
        for s in (-1, 1):
            ink.curve([(x + s * 2.4, 5.4), (x + s * 2.2, 9), (x + s * .7, 10.8), (x + s * .5, 12.4)], .34)
    m = ink.mask
    line = np.exp(-((v - .12) / .04) ** 2) + np.exp(-((v - .9) / .04) ** 2)
    light = .52 - m * .3 + np.roll(m, (1, 1), (0, 1)) * .22 - line * .2
    return picture(_stone(w, h, light, 201, 5, .42, (64, 16)), np.ones((h, w)))


# ------------------------------------------------------------------ curses, wood, mould, small lights

@plate
def glyph():
    """The evil word itself: one letter of ink, green at its edge, 16 x 16 units."""
    n = 64
    ink = Ink(n, n, units=(16, 16), big=6)
    ink.curve([(8, 1.4), (4.4, 4.6), (8.2, 7.4), (11.8, 4.8), (8, 1.4)], lambda t: 1.0 + .8 * math.sin(t * 9) ** 2)
    ink.curve([(8.2, 7.2), (7.6, 11), (8.4, 15)], lambda t: 1.7 - 1.3 * t)
    ink.curve([(2.2, 9.6), (5, 8.8), (8, 10), (11.2, 8.8), (13.8, 10.2)], lambda t: 1.2 * math.sin(math.pi * min(.97, t + .05)) + .3)
    ink.curve([(3.4, 13.4), (5.4, 12), (7.8, 12.6)], .7).curve([(12.8, 13.2), (10.8, 12.2), (8.2, 12.6)], .7)
    ink.dot(8.1, 4.6, .8).dot(2.6, 6.6, .55).dot(13.2, 6.6, .55)
    m = ink.mask
    g = np.clip(blur(m, 1.6) * 1.7, 0, 1)
    c = mix(ramp(g, '3E6A22', '9CD24A', 'DCFF9A'), one('060A06', (n, n)), np.clip(m * 1.4 - .25, 0, 1))
    return picture(c, np.clip(m * 1.3 + g * .7, 0, 1))


@plate
def ink_pool():
    """Ink on the air: a round of it with a torn rim, green where it is thin."""
    n = 64
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r, a = np.hypot(x, y), np.arctan2(y, x)
    torn = .09 * np.sin(a * 5 + 1) + .07 * np.sin(a * 11) + .05 * np.sin(a * 17 + 2) + (soft_noise(n, n, 7, 211) - .5) * .3
    d = .8 - r + torn
    return picture(ramp(np.clip(1 - d * 4, 0, 1), '060906', INK, '3E6A22', 'A8DC5A'), np.clip(d * 6, 0, 1) * .9)


@plate
def rings():
    """Year rings of a trunk, open in the middle: for looking out of wood."""
    n = 96
    u, v = grid(n)
    x, y = (u - .52) * 2, (v - .47) * 2
    r = np.hypot(x, y) + (soft_noise(n, n, 22, 221) - .5) * .22
    t = .5 + .5 * np.sin(r * 13 * TAU * .5 + soft_noise(n, n, 9, 222) * 2)
    crack = np.exp(-((np.arctan2(y, x) - .7) / .05) ** 2) * smooth(.1, .5, r)
    c = ramp(np.clip(t * .5 + .3 + (soft_noise(n, n, 3, 223) - .5) * .2 - crack * .4, 0, 1), *WOOD[1:])
    out = np.hypot((u - .5) * 2, (v - .5) * 2) + (soft_noise(n, n, 12, 224) - .5) * .16
    return picture(c, smooth(.42, .8, out) * smooth(1.02, .96, out) * (.35 + .65 * t))


@plate
def ripple():
    """Rings that run through wood when somebody goes into it. White."""
    n = 64
    u, v = grid(n)
    r = np.hypot((u - .5) * 2, (v - .5) * 2) + (soft_noise(n, n, 16, 225) - .5) * .12
    a = np.clip(np.sin(r * 5 * TAU) * 1.6 - .5, 0, 1) * smooth(1, .5, r) * smooth(.04, .16, r)
    return picture(np.full((n, n, 3), 255.), a)


@plate
def mould():
    """Mould on the ground: grey-green felt in rings, white at its rim, spots of old red."""
    n = 128
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    rnd = np.random.RandomState(231)
    a, c = np.zeros((n, n)), np.zeros((n, n, 3))
    f = soft_noise(n, n, 3, 232) * .5 + soft_noise(n, n, 1.4, 233) * .5
    for i in range(34):
        q, d = i * 2.4 + rnd.rand(), (i / 34) ** .55 * .78
        s = .1 + .22 * (1 - d) * rnd.rand() + .06
        r = np.hypot(x - d * math.cos(q), y - d * math.sin(q)) / s + (f - .5) * .5
        m = np.clip((1 - r) * 5, 0, 1)
        look = ramp(np.clip(r + (f - .5) * .3, 0, 1), *(('3A4630', '6A7A52', 'A6B08A', 'EEF0DC'), ('2E3A2E', '55685A', '90A490', 'E4ECD8'), ('4A2A22', '7A4A34', 'A88A5C', 'E8DEBC'))[i % 3])
        c, a = mix(c, look, m), np.maximum(a, m)
    return picture(np.clip(c, 0, 255), a * (.6 + .4 * f) * .95)


@plate
def seam():
    """A wound closed with thread, 8 x 16 units: a line and five crosses over it. White."""
    w, h = 32, 64
    ink = Ink(w, h, units=(8, 16), big=6)
    ink.curve([(4.2, .6), (3.6, 5), (4.4, 10), (3.9, 15.4)], .42)
    for k in range(5):                                                                          # crosses, sewn by hand
        y, s = 2.1 + k * 2.95, 1.35 + .2 * math.sin(k * 5)
        ink.line([(4 - s, y - s * .75), (4 + s, y + s * .75)], .5)
        ink.line([(4 + s * 1.05, y - s * .7), (4 - s * .95, y + s * .8)], .5)
    m = ink.mask
    return picture(ramp(m, 'C8C8CC', 'FFFFFF'), np.clip(m * 1.2 + blur(m, 1.6) * .4, 0, 1))


@plate
def tear():
    """An open wound, shown as a crack in red glass that had been sewn: a jagged line across, splinters along it, stitches that have snapped. 14 x 21 units."""
    w, h = 56, 84
    ink, light, sewn = (Ink(w, h, units=(14, 21), big=5) for _ in range(3))
    line = [(10.6, 1.4), (7.4, 5.4), (9.2, 7.6), (5.2, 11.6), (7.4, 13.6), (3.2, 19.6)]
    left, right = [(x - k, y) for (x, y), k in zip(line, (0, 1.0, 1.3, 1.5, 1.0, 0))], [(x + k, y + .3) for (x, y), k in zip(line, (0, 1.1, 1.5, 1.2, 1.1, 0))]
    ink.poly(left + right[::-1])
    for a, b in ((1, (3.0, 4.2)), (2, (12.6, 8.4)), (3, (1.6, 12.2)), (4, (11.0, 15.0))):         # cracks that branch off
        light.line([line[a], b], lambda t: .7 - .5 * t)
    for k, (x, y) in enumerate(((8.6, 3.6), (8.2, 6.6), (7.2, 9.6), (6.2, 12.6), (5.4, 16.4))):    # stitches, torn in the middle
        for s in (-1, 1):
            sewn.curve([(x + s * 1.5, y + s * .3), (x + s * 2.6, y + s * .6 - .5), (x + s * 3.5, y + s * .4 + .3 * math.sin(k * 3))], .62)
    m, e = ink.mask, np.clip(ink.mask - blur(ink.mask, 1.4), 0, 1) * 2.4
    c = ramp(np.clip(.08 + e * .8, 0, 1), '1E0408', '5A0E1A', 'B32A3E', 'FFB0A8')
    c = mix(c, one('E87A80', (h, w)), light.mask * (1 - m))
    c = mix(c, one('C8364A', (h, w)), sewn.mask * (1 - m * .6))
    return picture(c, np.clip(m * 1.3 + light.mask + sewn.mask * 1.2, 0, 1))


@plate
def coin():
    """The face of a coin: an egg held by roots."""
    n = 32
    u, v = grid(n)
    r = np.hypot(u - .5, v - .5) * 2
    ink = Ink(n, n, units=(10, 10), big=6)
    ink.oval(5, 4.4, 1.3, 1.8, .5)
    for s in (-1, 1):
        ink.curve([(5 + s * 2.2, 3.4), (5 + s * 1.9, 6), (5 + s * .4, 7.0), (5, 8.2)], .5)
    m = np.maximum(ink.mask, np.exp(-((r - .84) / .06) ** 2))
    lit = .5 + bumps(blur(m, .8), 1.6) + (soft_noise(n, n, 5, 251) - .5) * .3 - (u + v - 1) * .2
    return picture(ramp(np.clip(lit, 0, 1), '6A4412', 'B8832A', 'F0C860', 'FFF6CC'), (r <= 1).astype(float))


@plate
def blow():
    """The star of a blow: torn, white."""
    n = 64
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r, a = np.hypot(x, y), np.arctan2(y, x)
    spikes = .36 + .56 * (np.abs(np.sin(a * 3.5 + .5)) ** 4) * (.65 + .35 * np.sin(a * 2 + 1)) + .05 * np.sin(a * 19)
    m = np.clip((spikes - r) * 9, 0, 1)
    return picture(np.full((n, n, 3), 255.), m * (.2 + .8 * np.clip((r - .14 - .07 * np.sin(a * 5)) * 6, 0, 1) * smooth(-.1, .5, r)))


@plate
def gloom():
    """A darkness that something looks out of."""
    w, h = 80, 48
    u, v = grid(w, h)
    x, y = (u - .5) * 2, (v - .5) * 2
    n = soft_noise(w, h, 9, 255) * .6 + soft_noise(w, h, 4, 256) * .4
    a = np.clip((1.0 - np.hypot(x, y * 1.05) - n * .45) * 2.4, 0, 1)
    return picture(ramp(n, '050404', '100C0D', '241C1C'), a * .85)


@plate
def glass_wall():
    """Once round a glass bottle: clear, with a tall window's light in it."""
    w, h = 64, 48
    u, v = grid(w, h)
    shine = np.exp(-((u - .42) / .035) ** 2) * smooth(.05, .2, v) * smooth(.9, .6, v) + .5 * np.exp(-((u - .52) / .015) ** 2) * smooth(.1, .3, v) * smooth(.7, .5, v) + .45 * np.exp(-((u - .86) / .05) ** 2)
    rim = np.exp(-(v / .05) ** 2) + np.exp(-((1 - v) / .06) ** 2)
    return picture(ramp(np.clip(.35 + shine + rim * .4 + (soft_noise(w, h, 9, 261, True) - .5) * .2, 0, 1), '9DB4A6', 'DCEBDD', 'FFFFFF'), np.clip(.17 + shine * .75 + rim * .4, 0, 1))


@plate
def blood_blade():
    """A splinter of red glass, its tip above: bright edges, a clear middle."""
    w, h = 16, 40
    u, v = grid(w, h)
    x, t = (u - .5) * 2, 1 - v
    half = np.where(t < .28, .5 + 1.7 * t, .976 * (1 - (t - .28) / .72) ** .9)
    d = np.abs(x + .1 * np.sin(t * 5)) / np.maximum(half, .02)
    facet = (x > .12 * np.sin(t * 7)).astype(float)
    edge_ = smooth(.6, 1.0, d)
    lit = .3 + facet * .2 + edge_ * .5 + np.exp(-((x + .3 * (1 - t)) / .09) ** 2) * .35
    return picture(ramp(np.clip(lit, 0, 1), '3C0610', '7C1524', 'B02C40', 'E0707A', 'FFD6D0'), (d <= 1) * np.clip(.62 + edge_ * .4 + (1 - facet) * .1, 0, 1))


# ------------------------------------------------------------------ plates: what is given

@plate
def petal_pink():
    """The dog rose: pale rose, nearly white at its root."""
    return _petal(28, 28, 26, ('B0505E', 'D98A8E', 'F2C0BC', 'FFE6DE', 'FFFFFF'), narrow=.34, notch=.1, base='FFF6E0')


@plate
def down():
    """One seed of a dandelion: a stalk and a round of hairs. Its tip above."""
    w, h = 24, 36
    ink = Ink(w, h, units=(8, 12), big=6)
    ink.line([(4, 12), (4, 4.6)], .5)
    for k in range(9):
        a = math.radians(-80 + 20 * k)
        ink.line([(4, 4.8), (4 + 3.6 * math.sin(a), 4.8 - 4.2 * math.cos(a))], .34)
    m = ink.mask
    return picture(ramp(m, 'D8CFB8', 'FFFFFF'), np.clip(m * 1.3, 0, 1))


def _broken(a, ways, far):
    """How far the rim of a splinter is at the angles a: straight edges, one square to each of 'ways', 'far' from the middle."""
    edges = [np.where(np.cos(a - w) > .05, f / np.maximum(np.cos(a - w), .05), 9) for w, f in zip(ways, far)]
    return np.minimum(np.min(edges, 0), 1)


@plate
def shell_plate():
    """A piece of a shell with a broken rim, cracks in it, light behind them."""
    n = 40
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    a = np.arctan2(y, x)
    r = np.hypot(x, y)
    rim = _broken(a, (.2, 1.0, 2.25, 3.0, 4.2, 5.3), (.84, .8, .9, .78, .88, .8))
    crack = np.zeros((n, n))
    for k in range(4):
        d = np.abs(np.sin(a - k * 1.7 - .5 + .35 * np.sin(r * 7 + k)))
        crack = np.maximum(crack, np.exp(-(d * r / .05) ** 2) * (np.cos(a - k * 1.7 - .5) > 0))
    c = ramp(np.clip(.66 - y * .16 - x * .1 + (soft_noise(n, n, 6, 271) - .5) * .3 - smooth(.8, 1, r / rim) * .3, 0, 1), '9A7A52', 'CDB48A', EGGSHELL, 'FFFFFF')
    c = mix(c, one(SPRING, (n, n)), crack * .85)
    return picture(c, (r < rim).astype(float))


@plate
def bark_plate():
    """The same of bark."""
    n = 40
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    a, r = np.arctan2(y, x), np.hypot(x, y)
    rim = _broken(a, (.5, 1.5, 2.4, 3.7, 4.6, 5.7), (.8, .9, .78, .86, .8, .9))
    furrow = .5 + .5 * np.sin((u * 6 + (soft_noise(n, n, 8, 273) - .5) * 1.6) * TAU)
    c = ramp(np.clip(.2 + furrow * .5 + (soft_noise(n, n, 4, 274) - .5) * .35 - smooth(.8, 1, r / rim) * .2, 0, 1), *WOOD)
    return picture(c, (r < rim).astype(float))


@plate
def ribbon():
    """A ribbon of light, seen as one length of it: bright at one edge, threads in it. White."""
    w, h = 32, 32
    u, v = grid(w, h)
    x = u
    lines = sum(np.exp(-((x - c) / s) ** 2) * k for c, s, k in ((.16, .05, 1), (.34, .04, .5), (.55, .05, .7), (.8, .03, .35)))
    a = np.clip(lines + smooth(0, .2, x) * smooth(1, .3, x) * .3, 0, 1)
    return picture(np.full((h, w, 3), 255.), a)


@plate
def gloom_light():
    """Light that stands in an opening: broad in its middle, no rim. White."""
    w, h = 32, 64
    u, v = grid(w, h)
    x, y = (u - .5) * 2, (v - .5) * 2
    d = np.hypot(x / np.maximum(.08, np.sqrt(np.clip(1 - y * y, 0, 1))), 0)
    fine = .5 + .5 * np.sin(u * 40 + soft_noise(w, h, 9, 281) * 6)
    return picture(np.full((h, w, 3), 255.), np.clip(np.exp(-(d / .62) ** 2) * (.75 + .25 * fine), 0, 1) * smooth(1, .8, np.abs(y)))


EAR = ((0, 4.6), (1.2, 6.0), (2.6, 6.6), (4.4, 6.5), (5.8, 5.6), (6.8, 4.1), (7.0, 2.2), (6.7, .2), (6.0, -1.6), (4.9, -3.5), (3.7, -5.0), (2.5, -6.3), (1.2, -6.9), (.1, -6.2), (-.4, -4.4), (-.5, 0))   # its rim, in pixels


def _ear(w, h):
    """x, y in the ear's own pixels, how deep inside its rim a place is (below 0: outside)."""
    u, v = grid(w, h)
    x, y = -1 + u * 9, 7.5 - v * 15.5
    p = np.array(EAR, float)
    far, inside = np.full((h, w), 99.0), np.zeros((h, w), bool)
    for a, b in zip(p, np.roll(p, -1, 0)):
        d = b - a
        t = np.clip(((x - a[0]) * d[0] + (y - a[1]) * d[1]) / (d @ d), 0, 1)
        far = np.minimum(far, np.hypot(x - a[0] - t * d[0], y - a[1] - t * d[1]))
        cross = (a[1] > y) != (b[1] > y)
        inside ^= cross & (x < d[0] * (y - a[1]) / (d[1] if d[1] else 1e-9) + a[0])
    return x, y, np.where(inside, far, -far)


@plate
def ear_bowl():
    """The hollow of an ear of wood, 9 x 15.5 pixels: rings of the wood run round it and down into a hole."""
    w, h = 54, 93
    x, y, deep = _ear(w, h)
    hole = np.hypot((x - 1.5) / 1.0, (y + .5) / 1.5)                                            # where it hears
    rings = .5 + .5 * np.sin((deep * 1.5 + (soft_noise(w, h, 9, 311) - .5) * 1.2) * TAU * .75)
    ridge = np.exp(-((deep - 1.9) / .45) ** 2) * smooth(-4.5, -2, y)                             # the fold inside the rim
    t = .34 + .26 * rings + .34 * ridge - .3 * np.exp(-(hole / 2.6) ** 2) - .16 * smooth(0, .7, .7 - deep) + (soft_noise(w, h, 4, 312) - .5) * .16
    c = ramp(np.clip(t, 0, 1), '2A170B', '75482A', 'B47E50', 'DBAE7E', 'F4DCB4')
    c = mix(c, one('060302', (h, w)), smooth(1.25, .8, hole))
    return picture(c, (deep > -.25).astype(float))


@plate
def ear_back():
    """The same from behind: bark."""
    w, h = 54, 93
    x, y, deep = _ear(w, h)
    t = .3 + .5 * soft_noise(w, h, 5, 313) + .12 * np.sin((x * .9 + soft_noise(w, h, 12, 314)) * TAU) + .05 * deep
    c = mix(ramp(np.clip(t, 0, 1), *WOOD), one('5E8A2E', (h, w)), .7 * smooth(.6, .72, soft_noise(w, h, 9, 315)))
    return picture(c, (deep > -.25).astype(float))
