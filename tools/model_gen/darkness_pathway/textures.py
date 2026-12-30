"""What the Darkness pathway's models are painted with. Materials (32 x 32, one shared picture, 2 texture pixels a model pixel) and plates
(pictures of their own: pictures.py, moons.py, scenes.py). The colours: deep water #08080D, the crimson of the moon #E61D37, old silver #C9CEDB
for letters and bells, pencil grey #8B8E98 for what is concealed. No blue, no starlight: those belong to the Door.

Over @material or @plate, @shining says that it is light: a model made mostly of light glows in the game by itself.
"""
import math

import numpy as np
from PIL import Image, ImageDraw

from kit import AUTHORITIES, CELL, CRIMSON, PENCIL, SILVER, WATER, art, borrowed, material, moving, paints, plate, shining

brush = borrowed('black_emperor_pathway')                              # its brushes: cloth, paper, small print, pixel capitals
ramp, soft_noise, picture = art.ramp, art.soft_noise, art.picture
mix, smooth, solid, brushed, noise, grain, U, V = paints.mix, paints.smooth, paints.solid, paints.brushed, paints.noise, paints.grain, paints.U, paints.V
rgb, bumps, _soft, _cloth, _draw, _cut = brush.rgb, brush.bumps, brush._soft, brush._cloth, brush._draw, brush._cut
lettering = brush.lettering
TAU = math.tau


def tint(h, k):
    """A colour made darker (k < 0, down to black at -1) or lighter (k > 0, up to white at 1)."""
    c = np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], float)
    c = c * (1 + k) if k < 0 else c + (255 - c) * k
    return '%02X%02X%02X' % tuple(int(round(v)) for v in np.clip(c, 0, 255))


def simple(name, *colors, scale=6, light=False, k=.7):
    """A soft material of a few colours, in one line."""
    def paint(seed):
        return _soft(seed, *colors, scale=scale, k=k)
    paint.__name__ = name
    material(paint)
    return shining(paint) if light else paint


def clear(name, *colors, a=(.2, .4), scale=6, light=False):
    """A see-through one: a = how solid at least, and how much more in its thick places."""
    def paint(seed):
        t = noise(scale, seed)
        return solid(t, *colors, alpha=np.clip(a[0] + t * a[1], 0, 1))
    paint.__name__ = name
    material(paint)
    return shining(paint) if light else paint


def metal(name, *colors, **how):
    def paint(seed):
        return brushed(seed, *colors, **how)
    paint.__name__ = name
    return material(paint)


# ------------------------------------------------------------------ water, the dark

@material
def water(seed):
    """Deep black water: nearly nothing, but a wet gleam wanders over it."""
    w = noise(7, seed) * .5 + np.exp(-((noise(6, seed + 3) - .5) / .035) ** 2) * .55
    return solid(w * .9, '040408', WATER, '14131C', '3A3545')


@material
def water_wet(seed):
    """The same where light falls on it."""
    s = .5 + .5 * np.sin((V * 3 + noise(9, seed) * 1.6) * TAU)
    return solid(s ** 3 * .75 + noise(5, seed + 1) * .22, WATER, '15131D', '37303F', '8A7F92')


@material
def water_thin(seed):
    t = noise(6, seed)
    return solid(t * .8, '050509', '0C0B12', '1D1A25', alpha=np.clip(.55 + t * .35, 0, 1))


@material
def water_veil(seed):
    t = noise(5, seed)
    return solid(t * .8, '050509', '100E16', '241F2C', alpha=np.clip(.16 + t * .42, 0, 1))


@shining
@material
def water_edge(seed):
    """The crimson rim where the water ends."""
    return _soft(seed, '8E0F22', CRIMSON, 'FF5C6C', scale=4)


simple('water_rim', '2A060E', '5A0B1A', '94142A', scale=4)
simple('water_face', '15131B', '2B2733', '4B4555', '7C7488', scale=5)
clear('water_foam', '6E0F20', 'C81C34', 'FF7A86', a=(.1, .6), scale=3, light=True)
simple('void', '000001', '020203', '060509', scale=9)
simple('shadow', '030306', WATER, '131119', scale=9)
simple('shadow_edge', '16131C', '272230', '3C3546', scale=5)
clear('shadow_thin', '030306', '0B0A10', '17141E', a=(.5, .4), scale=7)
clear('shadow_veil', '030306', '0B0A10', '1A1722', a=(.18, .45), scale=6)
clear('shadow_faint', '030306', '0D0B12', '1D1925', a=(.05, .26), scale=5)
clear('mist', '0E0D13', '231F2B', '433C4E', a=(.1, .5), scale=5)
clear('mist_thick', '0A090E', '1B1822', '352F3F', a=(.42, .45), scale=5)
clear('mist_pale', '4A4652', '7B7684', 'B2ADBA', a=(.06, .36), scale=5)

# ------------------------------------------------------------------ crimson, silver light

simple('crimson', 'A5122A', CRIMSON, 'F54A5C', scale=6)
simple('crimson_light', 'D8152E', 'F72F49', 'FF5266', 'FF8E98', scale=6, light=True)
simple('crimson_glow', '9E1024', 'C9182F', 'E8263F', scale=6, light=True)
simple('crimson_deep', '4A0814', '7E0F22', 'A81830', scale=6)
simple('crimson_dark', '16040A', '2C0711', '4A0C1B', scale=6)
clear('crimson_thin', CRIMSON, 'FF6070', 'FFB0B6', a=(.2, .4), light=True)
clear('crimson_halo', 'C81830', 'F03A50', 'FF8A94', a=(.05, .2), scale=8, light=True)
clear('crimson_smoke', '3A0812', '7E1226', 'C62038', a=(.08, .42), scale=5)
simple('letter', '9BA1B2', SILVER, 'F1F3F8', 'FFFFFF', light=True)
simple('letter_dim', '595D6B', '7F8494', 'A9AEBD', light=True)
clear('letter_thin', 'A9AFC0', 'DADDE8', 'FFFFFF', a=(.18, .4), light=True)
simple('white_light', 'F1EDF2', 'FBF9FB', 'FFFFFF', light=True)

for _a, _h in AUTHORITIES:                                             # five looks for each of the five
    simple(_a, tint(_h, -.3), _h, tint(_h, .25), scale=6)
    simple(_a + '_dark', tint(_h, -.78), tint(_h, -.6), tint(_h, -.42), scale=6)
    simple(_a + '_light', _h, tint(_h, .35), tint(_h, .6), tint(_h, .88), scale=6, light=True)
    clear(_a + '_thin', _h, tint(_h, .35), tint(_h, .75), a=(.2, .38), light=True)
    simple(_a + '_off', tint(_h, -.9), tint(_h, -.82), tint(_h, -.72), scale=6)

simple('misfortune_light', '8E3A5C', 'A84A6E', 'C0698A', 'D9A0B4', scale=6, light=True)   # duller than the others: bad luck has no glamour

# ------------------------------------------------------------------ metal, bone, stone, wood

metal('silver', '3C3F49', '7A7E8B', SILVER, 'E9ECF2', 'FFFFFF')
metal('silver_dark', '17181D', '34363F', '5C5F6B', '8C909D')
simple('silver_bright', 'A9AEBB', SILVER, 'F0F2F6', 'FFFFFF', scale=5)
clear('silver_thin', '8F94A3', SILVER, 'FFFFFF', a=(.24, .42), light=True)
metal('iron', '0A0A0D', '1D1C22', '35333D', '5A5763')
metal('iron_edge', '2B2A32', '4B4954', '747180', 'A6A3B1')
metal('armour', '050507', '0F0E13', '1F1D26', '3E3A48')
metal('armour_edge', '3A0A14', '6E1222', 'A81B31', 'E04455')
metal('rust', '1B0C08', '43200F', '78401C', 'A86A34')
metal('brass', '2E210D', '6B4E22', 'A8853F', 'DDB969', 'F8E7B0')
simple('bone', '8E836C', 'B9AE94', 'DCD3BC', 'F5EFDF', scale=5)
simple('bone_dark', '3B342A', '655B4A', '8E836C', scale=4)
simple('bone_black', '0D0B0D', '1D1A1E', '37323A', '5D5661', scale=4)
simple('tooth', 'B8AD93', 'DDD5C0', 'F6F2E6', 'FFFFFF', scale=8)
simple('tooth_root', '7C6A4E', 'A08C6B', 'C5B391', scale=5)


def _rock(seed, *colors, k=3, s=6):
    z = noise(s, seed) * .6 + soft_noise(CELL, CELL, 1.6, seed + 2) * .4
    return solid(.42 + bumps(z, k) + (z - .5) * .5, *colors)


@material
def stone(seed):
    return _rock(seed, '1C1B21', '34323B', '514E5A', '76727F')


@material
def stone_dark(seed):
    return _rock(seed, '0C0B0F', '1A181F', '2D2A34', '46424F')


@material
def stone_pale(seed):
    return _rock(seed, '56535C', '7C7983', 'A6A3AC', 'CFCCD3', k=2)


@material
def bricks(seed):
    """Old blocks in courses."""
    row = np.floor(V * 4)
    x = (U * 2 + (row % 2) * .5) % 1
    y = (V * 4) % 1
    gap = (np.minimum(x, 1 - x) < .035) | (np.minimum(y, 1 - y) < .08)
    t = noise(5, seed) * .4 + soft_noise(CELL, CELL, 1.6, seed + 1) * .25 + (np.sin(row * 7 + np.floor(U * 2 + (row % 2) * .5) * 3) * .5 + .5) * .25
    return solid(np.where(gap, .02, .15 + t), '09080C', '211F27', '3A3742', '5B5764')


@material
def roof(seed):
    y = (V * 5) % 1
    x = (U * 5 + (np.floor(V * 5) % 2) * .5) % 1
    return solid(.2 + y * .45 + noise(4, seed) * .25 - (np.minimum(x, 1 - x) < .08) * .3, '07060A', '16141B', '2A2631', '433D4C')


metal('lead', '15151A', '26252D', '3C3A45')


def _named(name, fn):
    fn.__name__ = name
    return material(fn)


_named('wood', lambda seed: grain(seed, '0D0A0B', '1E1719', '342A2C', '51444A', rows=4))
_named('wood_dark', lambda seed: grain(seed, '080607', '151012', '251D20', '3A3035', rows=4))
_named('wood_grey', lambda seed: grain(seed, '2C2A2D', '464347', '656166', '888489', rows=4))
_named('bark', lambda seed: grain(seed, '0B090A', '1C181A', '342E31', '544C50', rows=5))
simple('moss', '1B1E16', '2E3323', '474E35', scale=3)
simple('earth', '120E0C', '241C18', '3A2F28', '54463C', scale=4)
simple('earth_dark', '080607', '140F0E', '241C19', scale=4)
simple('grass_grey', '3B3B3A', '5C5C59', '83837E', 'A9A9A2', scale=3)
simple('ash', '2A2829', '4A4748', '6E6A6B', '979293', scale=4)
simple('sand', '7C6A48', 'A8936A', 'CDBA92', scale=3)

# ------------------------------------------------------------------ fur, hair, skin


def strokes(seed, *colors, rows=7, lean=.0, fine=.5):
    """Short hair that lies downward: rows of small strokes, each with a lighter tip."""
    rnd = np.random.RandomState(seed)
    y, x = np.mgrid[0:CELL, 0:CELL].astype(float)
    t = np.zeros((CELL, CELL))
    for q in range(2):
        shift = rnd.rand(CELL) * CELL
        col = ((x + y * lean).astype(int)) % CELL
        p = ((y + shift[col] + q * 3) / CELL * rows) % 1
        t = np.maximum(t, (p ** 2.2) * (.55 + .45 * rnd.rand(CELL)[col]))
    return solid(t * (1 - fine * .4) + noise(6, seed) * fine * .4, *colors)


_named('fur', lambda seed: strokes(seed, '030305', '0A090D', '16141B', '332E3B', rows=5))
_named('fur_light', lambda seed: strokes(seed, '08070B', '17151C', '2C2833', '564E60', rows=5))
_named('fur_red', lambda seed: strokes(seed, '08050A', '1D0A11', '460E1C', '9E1A30', rows=4))
_named('hair', lambda seed: solid((.5 + .5 * np.sin((U * 7 + noise(12, seed) * .9) * TAU)) * .7 + noise(4, seed + 1) * .2, '020203', '09080C', '1B1821', '4A4353'))
_named('hair_grey', lambda seed: solid((.5 + .5 * np.sin((U * 6 + noise(12, seed) * .9) * TAU)) * .7 + noise(4, seed + 1) * .2, '4A4850', '77747E', 'A9A6B0', 'D8D5DD'))
simple('nail', '0B090C', '1F1A20', '3E353F', '6E606E', scale=5)
simple('nose', '060507', '121014', '29242C', scale=4)
simple('gum', '2A070E', '520D1A', '7E1828', scale=5)
simple('maw', '060203', '12040A', '270811', scale=6)
simple('tongue', '4A0D18', '741826', 'A02C3A', scale=5)
simple('flesh', '1E080C', '400D16', '6E1824', '9C2C38', scale=4)
simple('flesh_black', '050405', '0E090C', '1C0E13', '3A141E', scale=4)
simple('skin_dead', '55505A', '7F7883', 'A8A0AC', 'CBC4CF', scale=6)
simple('skin_pale', 'A79FA6', 'CDC5CB', 'E9E2E6', 'FAF6F8', scale=7)
simple('skin_shade', '5E5058', '86767E', 'A999A1', scale=6)
simple('face_line', '1B1418', '2A1E23', '3A2A30', scale=4)                    # lids and mouths of sculpted faces (m.face wants this name)
simple('face_shade', '5E5058', '7C6C74', '948389', scale=6)
simple('rot', '23261F', '40443A', '656858', '8C8C76', scale=4)
simple('rot_dark', '0F100D', '20221C', '363930', scale=4)
simple('mud', '15100D', '2A201A', '43352B', '66544A', scale=4)
simple('mud_wet', '0E0A08', '1E1713', '3A2D25', '8A7768', scale=3)
simple('lips', '5E1522', '8E2234', 'B83C4C', scale=6)

# ------------------------------------------------------------------ what has no body

clear('soul', 'A9A3B2', 'DAD5E0', 'FFFFFF', a=(.3, .42), scale=6, light=True)
clear('soul_dim', '7C7785', 'ABA5B4', 'DAD5E0', a=(.14, .36), scale=6, light=True)
clear('soul_dark', '1F1C24', '3A3542', '625B6C', a=(.4, .42), scale=5)
clear('soul_faint', '9A94A3', 'CBC6D2', 'F4F1F7', a=(.05, .24), scale=6, light=True)
simple('soul_core', 'CFC9D6', 'EFEBF2', 'FFFFFF', scale=6, light=True)
clear('ice', '8E98A2', 'C3CCD4', 'FFFFFF', a=(.5, .4), scale=5)
clear('ice_thin', '9FA9B2', 'D4DCE2', 'FFFFFF', a=(.18, .4), scale=5, light=True)
simple('ice_solid', '7F8A95', 'AEB8C1', 'DCE3E8', 'FFFFFF', scale=4)
simple('frost', 'B9C1C8', 'DDE2E6', 'FFFFFF', scale=3)


@shining
@material
def glass(seed):
    e = np.maximum(np.exp(-U * CELL / 3), np.exp(-(1 - U) * CELL / 3))
    e = np.maximum(e, np.maximum(np.exp(-V * CELL / 3), np.exp(-(1 - V) * CELL / 3)))
    shine = np.exp(-((U + V - .7) / .07) ** 2) * .6 + np.exp(-((U + V - .95) / .03) ** 2) * .4
    return solid(np.clip(.4 + e * .4 + shine, 0, 1), '8C8898', 'CBC7D3', 'FFFFFF', alpha=np.clip(.12 + e * .3 + shine * .7, 0, 1))


# ------------------------------------------------------------------ the pencil

@material
def pencil(seed):
    """Strokes of a soft pencil, with the paper showing between them."""
    s = .5 + .5 * np.sin((U * 5 + V * 5 + noise(9, seed) * .8) * TAU)
    g = soft_noise(CELL, CELL, 1.2, seed + 1)
    return solid(s * .5 + g * .5, '4C4E57', '6E717B', PENCIL, 'B4B6BE', alpha=np.clip((s * .7 + g * .8 - .34) * 1.6, .14, 1))


@material
def pencil_black(seed):
    """Pressed hard."""
    g = soft_noise(CELL, CELL, 1.2, seed)
    return solid(g * .8 + noise(6, seed + 1) * .2, '0D0D11', '1C1C22', '34353D', '6A6C76', alpha=np.clip(.72 + g * .5, 0, 1))


@material
def pencil_grey(seed):
    g = soft_noise(CELL, CELL, 1.2, seed)
    return solid(g * .7 + noise(6, seed + 1) * .3, '5C5F69', PENCIL, 'B7B9C1', alpha=np.clip(.5 + g * .6, 0, 1))


@material
def pencil_soft(seed):
    """What the eraser left."""
    g = soft_noise(CELL, CELL, 1.4, seed)
    s = .5 + .5 * np.sin((U * 4 - V * 3 + noise(9, seed) * 1.2) * TAU)
    return solid(g, '9A9CA5', 'BFC1C8', 'E3E4E8', alpha=np.clip(s * .3 + g * .28 - .08, .03, 1))


simple('sketch_paper', 'CFCDC8', 'E3E1DC', 'F5F3EF', scale=9)
simple('eraser', 'A88A8C', 'C9ABAC', 'E4CDCC', scale=8)
simple('eraser_worn', '5E5558', '8A7B7E', 'B49C9E', scale=4)
simple('crumb', '6C666A', '968E92', 'C2BABD', scale=3)
simple('lead_core', '16161B', '2B2B33', '50515C', scale=5)
simple('paper', 'B6B0A6', 'D0CBC1', 'E8E4DB', 'F7F4EC', scale=11)
simple('ink', '060507', '100E13', '221E28', scale=8)

# ------------------------------------------------------------------ cloth


def _woven(name, *colors, folds=2.5):
    return _named(name, lambda seed: _cloth(seed, *colors, folds=folds))


_woven('gown', '040406', '0A090D', '16131B', '2C2734', folds=3)


@material
def gown_stars(seed):
    """The gown of Darkness: folds of black, stars like dust on them, a few of them crimson."""
    g = np.array(_cloth(seed, '040406', '0A090D', '16131B', '2C2734', folds=3))
    rnd = np.random.RandomState(seed + 40)
    for i in range(26):
        y, x = rnd.randint(0, CELL, 2)
        k = rnd.rand()
        g[y, x, :3] = (230, 29, 55) if k < .2 else (201, 196, 214) if k < .6 else (96, 90, 108)
    return Image.fromarray(g)


_woven('gown_in', '26060D', '4C0B18', '7E1427', 'B42439')
_woven('robe', '08070A', '141218', '26222C', '3F3948')
_woven('robe_grey', '25232A', '3D3A44', '5B5763', '7C7786')
_woven('shroud', '4A4750', '736F7A', '9D99A4', 'C6C2CB')
clear('veil', '070609', '15121A', '2C2734', a=(.34, .4), scale=4)
simple('leather', '0C090A', '1D1617', '332729', '4D3D40', scale=4)
clear('veil_thin', '070609', '15121A', '2C2734', a=(.2, .24), scale=4)
simple('stardust', '08070B', '17141C', '3A3542', 'D9D4DE', scale=2, k=.3)
simple('lily', 'B9B3BE', 'DDD8E1', 'F8F5F9', scale=6)
simple('petal', '7E0F22', 'BE1A31', 'EC4357', scale=6)
simple('petal_dead', '1D1214', '3B2629', '5C4145', scale=4)
simple('stem', '14160F', '272B1D', '40452F', scale=5)

# ------------------------------------------------------------------ light of other gods, disasters

simple('sun_light', 'F0B94A', 'FFDC82', 'FFF5CF', 'FFFFFF', light=True)
clear('sun_thin', 'F0B94A', 'FFDC82', 'FFF5CF', a=(.16, .4), light=True)
simple('dusk', 'B4532E', 'DE8645', 'F5BC72', 'FFE3AE', light=True)
clear('dusk_thin', 'C8683A', 'EFA05A', 'FFD696', a=(.16, .38), light=True)
simple('storm_light', 'B9BECC', 'E3E6EE', 'FFFFFF', light=True)
simple('bolt', 'E61D37', 'FF6A78', 'FFD0D3', 'FFFFFF', light=True)
clear('bolt_thin', 'C81830', 'F55A6A', 'FFC4C8', a=(.16, .4), light=True)
simple('lamp', 'E89A3C', 'FFC668', 'FFE9AE', 'FFFFFF', light=True)
clear('lamp_thin', 'E89A3C', 'FFC668', 'FFE9AE', a=(.12, .4), light=True)
simple('ember', '4A0C08', '9C2410', 'F0642A', 'FFC07A', light=True, scale=4)
simple('flame', 'C8480E', 'EE8A20', 'FFC648', 'FFF6CC', light=True)
simple('green_dark', '16210F', '28391A', '435A2B', '64803F', scale=4)
simple('cat', '1A1613', '322A25', '5A4A3F', scale=3)
simple('armadillo', '4A3531', '755650', 'A07F76', 'C6A89D', scale=4)
simple('piglin', '6B4A3E', '9A6E5C', 'C49584', scale=5)
simple('zombie', '26351F', '43583A', '6A8259', '93A97F', scale=5)
simple('sea', '0B1416', '18282B', '304A4C', '6E8E8E', scale=5)
clear('sea_thin', '0F1C1E', '29403F', '7E9C9A', a=(.6, .32), scale=5)
simple('warden', '06090B', '0E1518', '1C2A2E', '36494D', scale=4)
clear('cloud', '0F0E13', '29262F', '4C4755', a=(.45, .5), scale=5)
clear('cloud_grey', '55535B', '7D7A84', 'A8A5AE', a=(.3, .5), scale=5)

import moons  # noqa: E402,F401  the moon, eyes, water, the sky
import pictures  # noqa: E402,F401  verses, signs, scribbles, floors
import scenes  # noqa: E402,F401  what is dreamed, the monastery
