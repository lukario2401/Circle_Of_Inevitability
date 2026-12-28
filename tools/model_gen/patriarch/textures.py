"""What the Patriarch models are painted with. Materials (32 x 32, one shared picture, 2 texture pixels a model pixel) and plates (pictures
of their own). The Pathway's colours: blossom rose #E98BB0 (its own), bark #6B4A3A, leaf green #6FA35B (hair and vines), old gold #D8B04A
(greed and lamplight), brown-green #5C6136 (the Leviathan). Desire pictures: pictures.py. Leaves, feathers and faces' eyes: here.
"""
import math

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

from kit import CELL, art, material, moving, paints, plate

ramp, soft_noise, picture = art.ramp, art.soft_noise, art.picture
mix, smooth, solid, brushed, noise, grain, U, V = paints.mix, paints.smooth, paints.solid, paints.brushed, paints.noise, paints.grain, paints.U, paints.V
TAU = math.tau

ROSE, BARK, LEAF, GOLD, DEEP = 'E98BB0', '6B4A3A', '6FA35B', 'D8B04A', '5C6136'


def bumps(z, k=1.0):
    """How a height field catches light from the upper left."""
    gy, gx = np.gradient(z)
    return (gx + gy * 1.3) * k


def _bark(seed, *colors, k=1.7):
    z = soft_noise(CELL * 4, CELL, 5, seed)[:, ::4] * .7 + soft_noise(CELL, CELL, 2.2, seed + 1) * .3
    return solid(.45 + bumps(z, k) + (z - .5) * .7, *colors)


def _soft(seed, *colors, scale=8, k=.7):
    return solid(noise(scale, seed) * k + soft_noise(CELL, CELL, 1.4, seed + 1) * (1 - k), *colors)


def _cloth(seed, *colors):
    fold = .5 + .5 * np.sin((U * 2.5 + (noise(10, seed) - .5) * .8) * TAU)
    weave = ((np.arange(CELL)[:, None] + np.arange(CELL)[None, :]) % 2) * .07
    return solid(fold * .6 + noise(5, seed + 1) * .25 + weave, *colors)


# ------------------------------------------------------------------ materials: wood

@material
def bark(seed):
    return _bark(seed, '22140E', '45291C', BARK, '8E6750', 'B08A6E')


@material
def bark_dark(seed):
    return _bark(seed, '120A07', '241610', '3E2A20', '5A4032')


@material
def bark_pale(seed):
    return _bark(seed, '6A625A', '9C948A', 'C4BEB2', 'E4E0D6', k=1.2)


@material
def bark_birch(seed):
    c = _soft(seed, 'B9B5A8', 'DEDBD0', 'F4F2EA')
    dash = (np.sin((V * 5 + noise(8, seed) * .5) * TAU) > .86) & (noise(3, seed + 3) > .5)
    a = np.asarray(c).copy()
    a[dash] = (52, 46, 40, 255)
    return Image.fromarray(a)


@material
def bark_red(seed):
    return _bark(seed, '2A0E10', '4E1A1C', '75302C', '9A4A3C', 'BE6E55')


@material
def bark_crimson(seed):
    return _bark(seed, '26040E', '52101F', '7E1B2E', 'A8303A', 'D25A50')


@material
def bark_warped(seed):
    return _bark(seed, '06201F', '103A39', '1D5A55', '2F8076', '55B0A0')


@material
def bark_chorus(seed):
    return _soft(seed, '2A1530', '4A2A52', '6B4375', '8E609A', 'B288BC')


@material
def wood_face(seed):
    return grain(seed, '6E4A34', '8E674B', 'AB8664', 'C6A580', rows=3)


@material
def face_wood(seed):
    """The pale heartwood a face is carved in."""
    return grain(seed, 'A88A6C', 'C2A584', 'D8BE9C', 'EAD6B6', rows=2)


@material
def face_shade(seed):
    return grain(seed, '6B4A36', '87624A', 'A17C5E', rows=3)


@material
def face_line(seed):
    return _soft(seed, '1E0F0A', '33190F', '472416')


@material
def face_pale(seed):
    """The woman's face, and porcelain masks."""
    return _soft(seed, 'C9B9AC', 'E2D5C8', 'F2E9DD', 'FCF7EE', scale=10, k=.85)


@material
def lip_rose(seed):
    return _soft(seed, '7A3A4E', '9E5066', 'BE6A80', 'D8899A')


@material
def bow_wood(seed):
    return grain(seed, '3A2014', '6A3C22', '96602F', 'C08A4A', rows=4)


@material
def yew(seed):
    return grain(seed, '8A5A30', 'B07E44', 'D2A763', 'EBCB8C', rows=3)


@material
def scale_bark(seed):
    y = V * 5
    x = U * 5 + (np.floor(y) % 2) * .5
    fx, fy = x % 1 - .5, y % 1
    lip = np.clip(1 - np.abs(np.hypot(fx * 1.15, fy - .1) - .72) * 6, 0, 1)
    return solid(fy * .45 + lip * .4 + noise(9, seed) * .2, '11160B', '232C16', '3A4422', DEEP, '878B52')


@material
def scale_dark(seed):
    y = V * 4
    x = U * 4 + (np.floor(y) % 2) * .5
    fx, fy = x % 1 - .5, y % 1
    lip = np.clip(1 - np.abs(np.hypot(fx * 1.1, fy - .1) - .72) * 6, 0, 1)
    return solid(fy * .35 + lip * .45 + noise(9, seed) * .2, '05080A', '0E161A', '1B2B2C', '2F4A44', '58786A')


@material
def belly(seed):
    ridge = .5 + .5 * np.sin(V * 6 * TAU)
    return solid(ridge * .4 + noise(9, seed) * .45, '34381C', '4E542C', '6E7240', '949458', 'B8B47A')


@material
def growth(seed):
    """Brown-green growths."""
    return _soft(seed, '1F2410', '39401C', DEEP, '7E7A40', 'A39A5A', scale=3, k=.8)


@material
def slime(seed):
    c = solid(noise(5, seed) * .8, '6E9A5A', '9CC27A', 'CDE8A8', alpha=.62)
    a = np.asarray(c).copy()
    spark = noise(2, seed + 2) > .78
    a[spark] = (240, 252, 215, 205)
    return Image.fromarray(a)


# ------------------------------------------------------------------ materials: green and blossom

@material
def leaf_green(seed):
    return _soft(seed, '254018', '3F6A2E', LEAF, '8FC274', scale=4)


@material
def leaf_dark(seed):
    return _soft(seed, '10200C', '1D3615', '2F5222', '467434', scale=3)


@material
def vine(seed):
    return solid(np.exp(-((U - .33) / .2) ** 2) * .5 + soft_noise(CELL, CELL * 2, 3, seed)[::2] * .42 + .05, '17300F', '2E5222', '4C7A36', LEAF, '9CC877')


@material
def hair_green(seed):
    z = soft_noise(CELL * 5, CELL, 4, seed)[:, ::5]
    return solid(z * .8 + .12, '1C3A18', '386230', '5A8E48', LEAF, 'B4D890')


@material
def blossom(seed):
    return solid(noise(6, seed) * .5 + (1 - V) * .45, 'A8486E', 'D26D94', ROSE, 'F6B8CF', 'FFE0EA')


@material
def blossom_deep(seed):
    return _soft(seed, '4C1230', '7A244A', 'B0446C', 'D86C94')


@material
def blossom_pale(seed):
    return solid(noise(7, seed) * .4 + (1 - V) * .5, 'D99CB2', 'F2C4D4', 'FCE2EA', 'FFF6F8')


@material
def pollen(seed):
    return _soft(seed, 'A8761C', GOLD, 'F6D77A', 'FFF2BC', scale=2)


@material
def petal_white(seed):
    return solid(noise(7, seed) * .4 + (1 - V) * .5, 'C9C6D4', 'E6E4EC', 'F8F7FA', 'FFFFFF')


@material
def petal_blue(seed):
    return solid(noise(6, seed) * .5 + (1 - V) * .4, '7A8AB8', 'A8BBDD', 'D2E0F4', 'F2F7FF')


@material
def petal_violet(seed):
    return solid(noise(6, seed) * .6 + (1 - V) * .3, '4E2A72', '7A48A8', 'A873D4', 'D4A8F0')


@material
def petal_sun(seed):
    return solid(noise(6, seed) * .5 + (1 - V) * .4, 'B4700E', 'E4A01E', 'F8C93C', 'FFEA8A')


# ------------------------------------------------------------------ materials: metals and things

@material
def gold(seed):
    return brushed(seed, '5A3A0E', '9A6E1E', GOLD, 'F6D98A', 'FFF6CE')


@material
def gold_dark(seed):
    return brushed(seed, '2E1C08', '5E4012', '8E6A22', 'BC9438')


@material
def gold_bright(seed):
    return _soft(seed, 'E0AE38', 'F8D870', 'FFF0B0', 'FFFCE8', scale=5)


@material
def silver(seed):
    return brushed(seed, '4A4E5A', '848A9A', 'C0C6D4', 'EEF1F8', 'FFFFFF')


@material
def iron(seed):
    return brushed(seed, '15161A', '2C2E36', '494D58', '6E737F')


@material
def iron_edge(seed):
    return brushed(seed, '3C3E46', '686C76', '9AA0AC', 'C8CDD6')


@material
def leather(seed):
    return _soft(seed, '2E170C', '4E2A16', '6E3E22', '8C5630', scale=4)


@material
def leather_dark(seed):
    return _soft(seed, '150B07', '271509', '3C2212', scale=4)


@material
def crust(seed):
    return _soft(seed, '4E2A0E', '7E4A18', 'A86E28', 'C99344', 'E2B66A', scale=3, k=.75)


@material
def crumb(seed):
    holes = noise(2.2, seed + 4) > .74
    c = np.asarray(_soft(seed, 'B9955C', 'D8BA80', 'EBD4A0', scale=4)).copy()
    c[holes] = (150, 116, 66, 255)
    return Image.fromarray(c)


@material
def paper(seed):
    return _soft(seed, 'D6C49A', 'E8DAB2', 'F4EACB', 'FBF5DF', scale=12, k=.75)


@material
def paper_old(seed):
    return _soft(seed, '8E7648', 'B49C68', 'D2BC88', scale=6)


@material
def string(seed):
    t = .5 + .5 * np.sin((U * 3 + V * 7) * TAU)
    return solid(t * .6 + .2, '5A4630', '8A7050', 'B89C74', 'DCC49C')


@material
def ribbon(seed):
    return solid(np.exp(-((U - .35) / .22) ** 2) * .5 + noise(8, seed) * .35, '6E1030', 'A82348', 'D8466C', ROSE, 'FFC4D8')


@material
def velvet_red(seed):
    fold = .5 + .5 * np.sin((U * 3 + (noise(10, seed) - .5) * .7) * TAU)
    return solid(fold * .72 + noise(3, seed + 1) * .2, '22040A', '4A0A16', '7E1424', 'AE2434', 'D84A50')


@material
def rose_glass(seed):
    """A stolen heart: rose glass, clear inside, bright at its rim."""
    e = np.maximum(np.exp(-U * CELL / 3), np.exp(-(1 - U) * CELL / 2.4) * .7)
    e = np.maximum(e, np.exp(-V * CELL / 2.6) * .8)
    spot = np.exp(-(((U - .28) / .12) ** 2 + ((V - .26) / .1) ** 2))
    t = np.clip(.3 + noise(8, seed) * .25 + e * .35 + spot, 0, 1)
    return solid(t, '8E1E4C', 'C83E72', ROSE, 'FFC2D8', 'FFFFFF', alpha=np.clip(.66 + e * .3 + spot, 0, 1))


@material
def robe(seed):
    return _cloth(seed, 'B9AE9E', 'D6CDBE', 'ECE5D8', 'F8F4EA', 'FFFFFF')


@material
def robe_shade(seed):
    return _cloth(seed, '7E7268', '9C9084', 'B8AC9E')


@material
def cloth_rose(seed):
    return _cloth(seed, '7E2E50', 'AA466E', 'D0668E', ROSE)


@material
def cloth_black(seed):
    return _cloth(seed, '08060A', '140F18', '231C2A', '342A3C')


@material
def cloth_green(seed):
    return _cloth(seed, '122414', '22422A', '37603C', '4E7E4E')


@material
def cloth_blue(seed):
    return _cloth(seed, '101A34', '1E2E58', '31487E', '4C66A4')


@material
def fur_grey(seed):
    z = soft_noise(CELL * 2, CELL, 2.6, seed)[:, ::2]
    return solid(z * .8 + .12, '2A2C32', '4A4E58', '70757F', '9A9FA8', 'C6C9CE')


@material
def fur_cream(seed):
    z = soft_noise(CELL * 2, CELL, 2.6, seed)[:, ::2]
    return solid(z * .7 + .2, '8A7A62', 'B4A488', 'D8CAAC', 'F2E8D0')


@material
def fur_black(seed):
    z = soft_noise(CELL * 2, CELL, 2.6, seed)[:, ::2]
    return solid(z * .7 + .12, '0A080C', '18141C', '2A2430', '463E4E')


@material
def horn(seed):
    ring = .5 + .5 * np.sin(V * 7 * TAU)
    return solid(ring * .35 + noise(8, seed) * .45 + .1, '33271A', '5E4A30', '8C7248', 'BBA070', 'DECA9A')


@material
def dolphin(seed):
    return _soft(seed, '2E4A5E', '4E7088', '7A9EB4', 'A8C6D8', scale=12, k=.85)


@material
def snake(seed):
    y = V * 6
    x = U * 6 + (np.floor(y) % 2) * .5
    d = np.abs(x % 1 - .5) + np.abs(y % 1 - .5)
    return solid(np.clip(1 - d, 0, 1) * .6 + noise(10, seed) * .35, '12240E', '2A4A1C', '4A7030', '7A9A44', 'BCC66A')


@material
def night(seed):
    return _soft(seed, '04030A', '0A0814', '151026', scale=10)


@material
def shadow(seed):
    return solid(noise(9, seed) * .8, '030205', '0A080E', '120E18', alpha=.82)


@material
def ash(seed):
    return _soft(seed, '6C6670', '948E98', 'BAB4BE', 'DAD6DE')


# ------------------------------------------------------------------ materials: light and air (for .unshaded() models)

@material
def light(seed):
    return _soft(seed, 'F6D98A', 'FFEFC0', 'FFFBEA', 'FFFFFF', scale=6)


@material
def light_rose(seed):
    return _soft(seed, ROSE, 'F8B4CC', 'FFDCE8', 'FFF6FA', scale=6)


@material
def light_green(seed):
    return _soft(seed, '7AB84E', 'A8DC74', 'D8F6A8', 'F6FFE4', scale=6)


@material
def light_soul(seed):
    return solid(noise(6, seed) * .8 + .1, '8894B0', 'B6C2DA', 'E2EAF8', alpha=.5)


def _mist(seed, a, b, c, alpha=.42):
    t = noise(5, seed) * .7 + soft_noise(CELL, CELL, 2, seed + 1) * .3
    return solid(t, a, b, c, alpha=np.clip(alpha * (.45 + t), 0, 1))


@material
def mist_sleep(seed):
    return _mist(seed, '8496C4', 'B0C2E8', 'DCE8FF')


@material
def mist_salts(seed):
    return _mist(seed, '5E3A86', '8E60BC', 'C29AE8')


@material
def mist_truth(seed):
    return _mist(seed, 'AFC4A4', 'DCEAD0', 'FFFFFF')


@material
def mist_perfume(seed):
    return _mist(seed, 'B44E7C', ROSE, 'FFD2E2')


@material
def mist_nectar(seed):
    return _mist(seed, 'C4861A', 'ECB83C', 'FFE68C')


@material
def water(seed):
    wave = .5 + .5 * np.sin((V * 3 + np.sin(U * TAU) * .25 + (noise(8, seed) - .5) * .5) * TAU)
    return solid(wave ** 3 * .8 + noise(6, seed) * .2, '04161C', '0A2A30', '1C4A4A', '4E8478', alpha=.66)


# ------------------------------------------------------------------ plates: eyes

def _draw(w, h, paint, big=4):
    """paint(d, k) draws on a picture 'big' times as large; k = pixels of the small picture."""
    img = Image.new('RGBA', (w * big, h * big), (0, 0, 0, 0))
    paint(ImageDraw.Draw(img), big)
    return img.resize((w, h), Image.LANCZOS)


def _cut(img, at=100):
    """Hard edges: a pixel is there or it is not (see-through edges sort badly in the game)."""
    a = np.asarray(img).copy()
    a[..., 3] = np.where(a[..., 3] > at, 255, 0)
    return Image.fromarray(a)


@plate
def eye_bright():
    def paint(d, k):
        d.polygon([(x * k, y * k) for x, y in ((0, 8), (5, 3), (11, 2), (18, 4), (23, 8), (17, 12), (10, 13), (4, 11))], fill=(246, 240, 226, 255))
        d.ellipse([7 * k, 2.5 * k, 17 * k, 12.5 * k], fill=(214, 92, 140, 255))
        d.ellipse([10 * k, 5.5 * k, 14 * k, 9.5 * k], fill=(36, 10, 22, 255))
        d.ellipse([9 * k, 4 * k, 11.4 * k, 6.4 * k], fill=(255, 255, 255, 255))
    return _cut(_draw(24, 16, paint))


@plate
def hollow():
    def paint(d, k):
        d.ellipse([1 * k, 2 * k, 23 * k, 14 * k], fill=(20, 8, 10, 255))
        d.ellipse([9 * k, 6 * k, 15 * k, 10 * k], fill=(255, 196, 214, 255))
    return _cut(_draw(24, 16, paint))


@plate
def eye_envy():
    def paint(d, k):
        d.polygon([(x * k, y * k) for x, y in ((0, 12), (8, 4), (16, 2), (24, 4), (32, 12), (24, 20), (16, 22), (8, 20))], fill=(14, 40, 18, 255))
        d.polygon([(x * k, y * k) for x, y in ((3, 12), (9, 6), (16, 4.5), (23, 6), (29, 12), (23, 18), (16, 19.5), (9, 18))], fill=(222, 240, 196, 255))
        d.ellipse([9 * k, 5 * k, 23 * k, 19 * k], fill=(72, 160, 58, 255))
        d.ellipse([11 * k, 7 * k, 21 * k, 17 * k], fill=(150, 214, 70, 255))
        d.ellipse([14.6 * k, 6 * k, 17.4 * k, 18 * k], fill=(8, 18, 6, 255))
        d.ellipse([11 * k, 7 * k, 13.6 * k, 9.6 * k], fill=(255, 255, 240, 255))
    return _cut(_draw(32, 24, paint))


# ------------------------------------------------------------------ plates: leaves

def _leaf_shape(cx, cy, a, long, wide, kind):
    """The outline of one leaf from its stalk at (cx, cy) toward angle a."""
    pts = []
    for i in range(13):
        t = i / 12
        r = math.sin(math.pi * t) ** .8 * wide
        if kind == 'oak':
            r *= 1 + .34 * math.sin(t * 3 * TAU)
        if kind == 'jungle':
            r *= 1.1 - .3 * t
        pts.append((t * long, r))
    both = pts + [(x, -y) for x, y in reversed(pts)]
    ca, sa = math.cos(a), math.sin(a)
    return [(cx + x * ca - y * sa, cy + x * sa + y * ca) for x, y in both]


LEAVES = {  # kind: (shape, how many, long, wide, colours from dark to light, blossoms: colour or None)
    'oak': ('oak', 20, 14, 4.6, ('2C521C', '44782A', '63983A', '86B852'), None),
    'birch': ('oval', 26, 10, 3.8, ('4E7A28', '6E9C36', '92BC4A', 'BCDA6A'), None),
    'spruce': ('needle', 46, 13, 1.1, ('12301F', '1E4A30', '2E6442', '4A8056'), None),
    'jungle': ('jungle', 16, 17, 6.0, ('1E5214', '2E761C', '469A26', '6CBE38'), None),
    'acacia': ('oval', 44, 7, 2.2, ('4A6A18', '6A8A22', '8CAA30', 'B2C84A'), None),
    'dark_oak': ('oak', 24, 13, 5.0, ('0E2408', '183A0E', '285416', '3C7020'), None),
    'mangrove': ('oval', 24, 15, 3.6, ('28501E', '3A702A', '509236', '74B04C'), None),
    'cherry': ('oval', 14, 10, 4.0, ('A85674', 'CC7894', 'E89CB6', 'FAC6D6'), 'FFDCE8'),
    'pale_oak': ('oak', 22, 13, 4.4, ('6C726A', '8E948A', 'AEB4A8', 'D0D4C8'), None),
    'azalea': ('oval', 26, 10, 3.6, ('28481C', '3C6428', '567E34', '769E48'), 'D464C0'),
    'crimson': ('round', 18, 8, 6.0, ('52040E', '7C0A18', 'A81824', 'D23A34'), 'FF8A4A'),
    'warped': ('round', 18, 8, 6.0, ('08383A', '0E5A58', '188078', '34AC9C'), '8AF0D0'),
    'chorus': ('round', 16, 8, 5.4, ('3A1E46', '5C3470', '80509A', 'AA7AC0'), 'F0DCF8'),
    'mother': ('oval', 18, 13, 4.8, ('33581F', '4E7E32', '6FA35B', '98C878'), 'F6A8C4'),
}


def _spray(kind):
    shape, many, long, wide, colors, bloom = LEAVES[kind]
    rnd = np.random.RandomState(sum(map(ord, kind)))

    def paint(d, k):
        for i in range(many):
            t = (i + rnd.rand()) / many
            a = i * 2.39996 + rnd.rand()
            r = 15 * t ** .5
            x, y = 32 + math.cos(a) * r * 1.15, 32 + math.sin(a) * r * 1.15
            out = a + (rnd.rand() - .5) * 1.4
            c = colors[min(3, int((1 - y / 64) * 3.4 + rnd.rand() * 1.4))]
            c = tuple(int(c[j:j + 2], 16) for j in (0, 2, 4)) + (255,)
            l = long * (.8 + .4 * rnd.rand())
            if shape == 'round':
                d.ellipse([(x - wide) * k, (y - wide * .8) * k, (x + wide) * k, (y + wide * .8) * k], fill=c)
                d.ellipse([(x - wide * .35) * k, (y - wide * .5) * k, (x + wide * .1) * k, (y - wide * .1) * k], fill=tuple(min(255, v + 45) for v in c[:3]) + (255,))
            elif shape == 'needle':
                d.line([(x * k, y * k), ((x + math.cos(out) * l) * k, (y + math.sin(out) * l) * k)], fill=c, width=int(wide * 2 * k))
            else:
                d.polygon([(px * k, py * k) for px, py in _leaf_shape(x, y, out, l, wide, shape)], fill=c)
                d.line([(x * k, y * k), ((x + math.cos(out) * l * .8) * k, (y + math.sin(out) * l * .8) * k)], fill=tuple(int(v * .6) for v in c[:3]) + (255,), width=k)
        if bloom:
            col = tuple(int(bloom[j:j + 2], 16) for j in (0, 2, 4)) + (255,)
            for i in range(7):
                a, r = i * 2.39996 + .7, 17 * ((i + .5) / 7) ** .5
                x, y = 32 + math.cos(a) * r, 32 + math.sin(a) * r
                for p in range(5):
                    q = a + p * TAU / 5
                    d.ellipse([(x + math.cos(q) * 2.8 - 2.6) * k, (y + math.sin(q) * 2.8 - 2.6) * k, (x + math.cos(q) * 2.8 + 2.6) * k, (y + math.sin(q) * 2.8 + 2.6) * k], fill=col)
                d.ellipse([(x - 1.6) * k, (y - 1.6) * k, (x + 1.6) * k, (y + 1.6) * k], fill=(246, 208, 90, 255))
    return _cut(_draw(64, 64, paint))


for _kind in LEAVES:
    def _made(kind=_kind):
        return _spray(kind)
    _made.__name__ = 'leaf_' + _kind
    plate(_made)


@plate
def petal():
    """A single petal, its tip above."""
    y, x = np.mgrid[0:48, 0:32].astype(float)
    u, v = (x + .5) / 32 * 2 - 1, (y + .5) / 48
    half = np.sin(np.clip(v * .93 + .03, 0, 1) * math.pi) ** .55 * np.clip(.45 + (1 - v) * .75, 0, 1)
    alpha = (np.abs(u) < half) & ~((v < .1) & (np.abs(u) < .12 - v))
    vein = np.abs(np.sin((u / (half + .01)) * 9)) < .25
    t = .25 + (1 - v) * .6 + vein * .1 - (np.abs(u) / (half + .01)) * .12
    return picture(ramp(np.clip(t, 0, 1), 'A8386A', 'D4628E', ROSE, 'F8BCD2', 'FFEAF0'), alpha.astype(float))


@plate
def feather():
    y, x = np.mgrid[0:64, 0:24].astype(float)
    u, v = (x + .5) / 24 * 2 - 1, (y + .5) / 64
    half = np.clip(np.sin(np.clip(v * .9 + .06, 0, 1) * math.pi) ** .45, 0, 1) * .95
    notch = ((np.sin(v * 31 + np.sign(u) * 2) > .93) & (np.abs(u) > half * .45))
    alpha = (np.abs(u) < half) & ~notch
    barbs = np.sin((v * 26 - np.abs(u) * 5) * math.pi) * .1
    t = .72 + barbs - np.abs(u) * .2 + (np.abs(u) < .09) * -.3 + v * .12
    return picture(ramp(np.clip(t, 0, 1), '8E8AA0', 'C8C4D4', 'EEEBF4', 'FFFFFF'), alpha.astype(float))


@plate
def fin():
    """A sail of thin wood and membrane: spines and the skin between them."""
    y, x = np.mgrid[0:48, 0:64].astype(float)
    u, v = (x + .5) / 64, (y + .5) / 48
    top = .08 + .34 * np.abs(np.sin(u * 4.5 * math.pi)) ** .6
    alpha = v > top
    spine = np.abs(((u * 4.5) % 1) - .5) < .07
    t = .25 + (1 - v) * .35 + spine * .4
    return picture(ramp(np.clip(t, 0, 1), '141A0C', '2E3A1A', '4E5A2A', '8A8A4C', 'BEB878'), alpha.astype(float))


@plate
def flame_rose():
    y, x = np.mgrid[0:48, 0:32].astype(float)
    u, v = (x + .5) / 32 * 2 - 1, (y + .5) / 48
    bend = np.sin(v * 5.5) * .28 * (1 - v)
    half = np.sin(np.clip(v, 0, 1) ** 1.6 * math.pi * .92) * .8 + .02
    d = np.abs(u - bend) / half
    alpha = d < 1
    t = np.clip(1 - d * .7 - (1 - v) * .25, 0, 1)
    return picture(ramp(t, '8E1E4C', 'D24478', ROSE, 'FFC8DA', 'FFFFFF'), alpha.astype(float))


@plate
def writing():
    """A page: lines of a script nobody should read."""
    rnd = np.random.RandomState(7)

    def paint(d, k):
        d.rectangle([0, 0, 64 * k, 80 * k], fill=(244, 234, 203, 255))
        d.rectangle([2 * k, 2 * k, 62 * k, 78 * k], outline=(150, 122, 70, 255), width=k)
        for row in range(9):
            x, y = 7.0, 8 + row * 7.6
            while x < 55:
                w = 2 + rnd.rand() * 4
                pts = [((x + rnd.rand() * w) * k, (y + rnd.rand() * 4.4 - 2.2) * k) for _ in range(5)]
                d.line(pts, fill=(92, 30, 58, 255), width=int(.9 * k), joint='curve')
                x += w + 1.6
        d.ellipse([24 * k, 30 * k, 40 * k, 46 * k], outline=(214, 92, 140, 255), width=k)
    return _cut(_draw(64, 80, paint))


@plate
def silhouette():
    """A person, flat and black: somebody's shadow."""
    def paint(d, k):
        c = (6, 4, 10, 215)
        d.ellipse([11 * k, 1 * k, 21 * k, 13 * k], fill=c)
        d.polygon([(x * k, y * k) for x, y in ((9, 13), (23, 13), (29, 36), (25, 37), (21, 22), (21, 38), (24, 63), (18, 63), (16, 42), (14, 63), (8, 63), (11, 38), (11, 22), (7, 37), (3, 36))], fill=c)
    return _cut(_draw(32, 64, paint))


# ------------------------------------------------------------------ plates: the hides of the giants

def _noise(w, h, scale, seed):
    return art.soft_noise(w, h, scale, seed, wrap=True)


def _hide(w, h, seed, colors, long=6, scales=0.0, moss=0.0):
    """Furrowed bark, its grain running down; scales: how much of it lies in rows of scales."""
    y, x = np.mgrid[0:h, 0:w].astype(float)
    warp = (_noise(w, h, 18, seed + 1) - .5) * 9
    ridge = art.soft_noise(w * long, h, 4, seed, wrap=True)[:, ::long]
    furrow = np.abs(np.sin((x + warp) / w * 13 * math.pi + ridge * 4))
    z = furrow ** .5 * .65 + ridge * .25 + _noise(w, h, 2, seed + 2) * .18
    if scales:
        row = (y + warp) / 13.0
        col = (x + warp) / 14.0 + (np.floor(row) % 2) * .5
        fx, fy = col % 1 - .5, row % 1
        plate_ = np.clip(1 - np.hypot(fx * 1.15, fy - .35) * 1.35, 0, 1) * .6 + fy * .45
        z = z * (1 - scales) + plate_ * scales
    t = .34 + bumps(z, 2.4) + (z - .55) * .75
    c = ramp(np.clip(t, 0, 1), *colors)
    if moss:
        m = np.clip((_noise(w, h, 9, seed + 7) - (1 - moss)) * 5, 0, 1)
        green = ramp(np.clip(.4 + bumps(_noise(w, h, 2, seed + 8), 3), 0, 1), '24401A', '3C6428', LEAF)
        c = mix(c, green, m)
    return picture(c, np.ones((h, w)))


@plate
def giant_bark():
    return _hide(128, 256, 31, ('160C08', '2E1C13', '4E3426', BARK, '8E6A52', 'AE8A6C'), scales=.45, moss=.22)


@plate
def giant_limb():
    return _hide(128, 128, 47, ('1C100B', '38231A', '5A3D2E', '775544', '9C7A60'), long=5, scales=.3, moss=.12)


@plate
def sea_hide():
    return _hide(128, 256, 53, ('070B0A', '121E18', '25331F', '3E4A28', DEEP, '8A8C54'), scales=.82, moss=.16)
