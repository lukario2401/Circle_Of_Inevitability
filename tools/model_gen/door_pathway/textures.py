"""What the Door pathway's models are painted with. Materials (32 x 32, one shared picture, 2 texture pixels a model pixel) and plates (pictures
of their own). The Pathway's colours: night blue #12163A, starlight #DCE6FF, old brass #B98F45 (hinges, keys, frames); one colour for each of
the seven authorities (kit.AUTHORITIES), each as five materials: door, door_dark, door_light (light), door_thin (see-through light), door_off
(the same thing while it is dark). Pictures: the leaves of Doors, what lies behind them, skies, planets, pages, bills.

Over @material or @plate, @shining says that it is light: a model made mostly of light glows in the game by itself.
"""
import math

import numpy as np
from PIL import Image, ImageDraw

from kit import AUTHORITIES, BRASS, CELL, NIGHT, STAR, art, borrowed, material, moving, paints, plate, shining

brush = borrowed('black_emperor_pathway')                              # its brushes: cloth, paper, small print, pixel capitals
ramp, soft_noise, picture = art.ramp, art.soft_noise, art.picture
mix, smooth, solid, brushed, noise, grain, U, V = paints.mix, paints.smooth, paints.solid, paints.brushed, paints.noise, paints.grain, paints.U, paints.V
rgb, bumps, _soft, _cloth, _draw, _cut = brush.rgb, brush.bumps, brush._soft, brush._cloth, brush._draw, brush._cut
paper_sheet, ruled, lettering, text_width = brush.paper_sheet, brush.ruled, brush.lettering, brush.text_width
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


def clear(name, *colors, a=(.2, .4), scale=6, light=True):
    """A see-through one: a = how solid at least, and how much more in its thick places."""
    def paint(seed):
        t = noise(scale, seed)
        return solid(t, *colors, alpha=np.clip(a[0] + t * a[1], 0, 1))
    paint.__name__ = name
    material(paint)
    return shining(paint) if light else paint


# ------------------------------------------------------------------ materials: metal

@material
def brass(seed):
    return brushed(seed, '2E210D', '6B4E22', BRASS, 'DDB969', 'F8E7B0')


@material
def brass_dark(seed):
    return brushed(seed, '171008', '392812', '644A20', '92703A')


@material
def brass_bright(seed):
    return _soft(seed, 'A67C36', 'CFA654', 'EBCD86', 'FBEFC6', scale=5)


@material
def iron(seed):
    return brushed(seed, '15171C', '2E313B', '4D525F', '7B8292')


@material
def iron_dark(seed):
    return brushed(seed, '08090C', '16181E', '282B34', '444955')


@material
def rust(seed):
    z = noise(4, seed) * .6 + soft_noise(CELL, CELL, 1.3, seed + 1) * .4
    return solid(z, '1E100B', '46210F', '7A3B18', 'A85F2A', '6E5A4A')


@material
def rust_dark(seed):
    z = noise(5, seed) * .6 + soft_noise(CELL, CELL, 1.4, seed + 1) * .4
    return solid(z, '110B0A', '2A1712', '432416', '5F3A22')


@material
def silver(seed):
    return brushed(seed, '3B4152', '76809A', 'A9BBD6', 'DDE7F6', 'FFFFFF')


@material
def silver_dark(seed):
    return brushed(seed, '181B26', '353C4E', '5A667F', '8896B0')


@material
def gold(seed):
    return brushed(seed, '7A4E0C', 'C08A1E', 'EDBE3E', 'FFE48A', 'FFFAD8')


@material
def lead(seed):
    return _soft(seed, '1C1E26', '2E323D', '454A58', scale=5)


for _n, _c in {'tin_red': ('6E1A22', 'A62E34', 'CF4C48', 'F08C78'), 'tin_blue': ('1E3270', '3154A8', '5480D4', '96B8F0'), 'tin_yellow': ('9A6A14', 'D49A28', 'F0C24C', 'FFE69A'),
               'tin_green': ('1C4A30', '2F7448', '54A468', '98D49C'), 'tin_white': ('9C9A94', 'C4C2BA', 'E6E4DC', 'FFFFFF')}.items():
    def _tin(seed, c=_c):
        return brushed(seed, *c, contrast=.6)
    _tin.__name__ = _n
    material(_tin)


# ------------------------------------------------------------------ materials: wood and paint

@material
def wood(seed):
    return grain(seed, '4C3018', '6E4826', '926636', 'B68A50', rows=4)


@material
def wood_edge(seed):
    return grain(seed, '36210F', '50331A', '6E4826', '87602F', rows=3, across=True)


@material
def wood_dark(seed):
    return grain(seed, '1A100B', '2F1D12', '472D1B', '633F26', rows=4)


@material
def wood_night(seed):
    """Wood under night-blue lacquer."""
    return grain(seed, '070920', NIGHT, '1E2558', '2F3A80', rows=3)


@material
def wood_night_edge(seed):
    return grain(seed, '04050F', '0B0E26', '161B42', '232B62', rows=3, across=True)


@material
def wood_grey(seed):
    return grain(seed, '3A3833', '55524A', '757168', '969186', rows=4)


@material
def paint_blue(seed):
    return _soft(seed, '141A48', '1E2766', '2C3888', scale=9)


@material
def paint_ivory(seed):
    return _soft(seed, 'C6BA9A', 'DDD3B6', 'F0E8D2', scale=9)


# ------------------------------------------------------------------ materials: stone and ground

def _rock(seed, *colors, k=3, s=6):
    z = noise(s, seed) * .6 + soft_noise(CELL, CELL, 1.6, seed + 2) * .4
    return solid(.42 + bumps(z, k) + (z - .5) * .5, *colors)


@material
def stone(seed):
    return _rock(seed, '34363F', '545761', '7A7E8A', 'A2A7B4')


@material
def stone_dark(seed):
    return _rock(seed, '17181F', '2A2C36', '42454F', '5F6370')


@material
def stone_pale(seed):
    return _rock(seed, '7C7F8B', 'A1A5B1', 'C5C9D3', 'E6E9F0', k=2)


@material
def night_stone(seed):
    c = np.asarray(_rock(seed, '05060F', '0C0F26', '171C44', '2B3370')).copy()
    rnd = np.random.RandomState(seed)
    for _ in range(9):                                                 # specks of starlight in it
        x, y = rnd.randint(0, CELL, 2)
        c[y, x, :3] = rgb(STAR)[:3] if rnd.rand() > .5 else rgb('7E8FD0')[:3]
    return Image.fromarray(c)


@material
def night_edge(seed):
    return _soft(seed, '1B2150', '2B3474', '4552A2', '6F7FCC', scale=5)


@material
def moss(seed):
    return _soft(seed, '22301C', '37502B', '55743E', '7C9A58', scale=3)


@material
def earth(seed):
    return _soft(seed, '221710', '3A2819', '563D27', '74573A', scale=4)


@material
def grass(seed):
    return _soft(seed, '2A4A1E', '427030', '60964A', '8CC06C', scale=3)


@material
def sand(seed):
    return _soft(seed, '9A8252', 'BDA470', 'DCC690', 'F2E3BA', scale=3)


@material
def gravel(seed):
    return _rock(seed, '3C3A3A', '5E5B5A', '85817F', 'AAA6A3', k=4, s=3)


# ------------------------------------------------------------------ materials: night, void, light

@material
def night(seed):
    return _soft(seed, '070920', '0D1130', NIGHT, '1B2152', scale=9)


@material
def night_deep(seed):
    return _soft(seed, '020208', '05060F', '0A0C1E', scale=9)


@material
def void(seed):
    return _soft(seed, '000002', '030307', '08070F', scale=9)


@material
def shadow(seed):
    return solid(noise(9, seed) * .8, '030208', '0A0914', '141226')


@material
def shadow_edge(seed):
    return _soft(seed, '1A1834', '2C2A52', '474478', scale=5)


clear('shadow_thin', '05040C', '0D0B1A', '1A1730', a=(.5, .4), scale=7, light=False)
clear('shadow_veil', '05040C', '0D0B1A', '1A1730', a=(.2, .45), scale=6, light=False)
simple('starlight', 'A9B8F0', STAR, 'F2F6FF', 'FFFFFF', light=True)
simple('starlight_dim', '5D6BB0', '8494D8', 'B3C0F4', light=True)
simple('starlight_deep', '2A3478', '4150A6', '6677CE', light=True)
clear('light_thin', '8DA0F0', 'C2CFFF', 'FFFFFF', a=(.22, .4))
clear('halo', '7B8EE8', 'B4C2FF', 'E8EEFF', a=(.07, .22), scale=8)
simple('light_brass', 'D09A3C', 'F0C468', 'FFE6A6', 'FFF8E0', light=True)
clear('light_brass_thin', 'E0A848', 'FFD88C', 'FFF6D8', a=(.16, .36))
simple('white_light', 'E8EEFF', 'FAFCFF', 'FFFFFF', light=True)

for _a, _h in AUTHORITIES:                                             # five looks for each of the seven
    deep = -.55 if _a != 'concealment' else -.35
    lift = .55 if _a != 'concealment' else .42
    simple(_a, tint(_h, -.3), _h, tint(_h, .25), scale=6)
    simple(_a + '_dark', tint(_h, deep - .2), tint(_h, deep), tint(_h, deep + .2), scale=6)
    simple(_a + '_light', _h, tint(_h, lift * .6), tint(_h, lift), tint(_h, .85), scale=6, light=True)
    clear(_a + '_thin', _h, tint(_h, .35), tint(_h, .75), a=(.2, .38))
    simple(_a + '_off', tint(_h, -.88), tint(_h, -.78), tint(_h, -.66), scale=6)


# ------------------------------------------------------------------ materials: the rift

@material
def rift_flesh(seed):
    """The inside of torn space: violet folds."""
    s = .5 + .5 * np.sin((V * 5 + noise(8, seed) * 2.2) * TAU)
    return solid(s * .7 + noise(5, seed + 1) * .3, '120826', '2A1558', '5432A8', '8E6BFF', 'D8C8FF')


# ------------------------------------------------------------------ materials: paper, ink, leather

@material
def paper(seed):
    return _soft(seed, 'CDC2A2', 'DED4B6', 'F0E8D0', 'FAF5E6', scale=12, k=.75)


@material
def paper_edge(seed):
    line = np.broadcast_to((np.arange(CELL)[:, None] % 3 == 0) * .35, (CELL, CELL))
    return solid(noise(9, seed) * .4 + .45 - line, '82765A', 'AFA382', 'D4C9AA', 'EFE7CE')


for _n, _c in {'page_white': ('D6D2C6', 'EAE7DE', 'FAF8F2', 'FFFFFF'), 'page_yellow': ('B98F2E', 'DDB64C', 'F2D479', 'FFEDB4'), 'page_brown': ('4A2E18', '6E4726', '946640', 'B98C60'),
               'page_black': ('050509', '101019', '1E1D2C', '34324A')}.items():
    simple(_n, *_c, scale=9)

simple('ink', '05050C', '0D0E1C', '1A1C34', '2C3056', scale=8)
simple('leather', '181334', '241D4C', '352C68', '4A3F86', scale=4)
simple('leather_brown', '22130A', '3C2413', '5A381F', '7C5230', scale=4)
simple('feather', 'B9C4E4', 'DCE6FF', 'FFFFFF', scale=4)
simple('wax', '4C3FA0', '6D58D8', '9C87FF', 'D0C4FF', scale=5)
simple('ribbon', '3A2C86', '5240B4', '7C68DC', scale=6)


# ------------------------------------------------------------------ materials: cloth and skin

@material
def curtain(seed):
    return _cloth(seed, '04040E', '0A0B1E', '14173A', '242A60', '39418A', folds=2)


@material
def curtain_red(seed):
    return _cloth(seed, '250710', '4E0F1E', '7E1C30', 'B03648', 'D86C74', folds=2)


@material
def fringe(seed):
    s = .5 + .5 * np.sin(U * TAU * 10 + noise(8, seed) * 3)
    return solid(s * .7 + noise(6, seed + 1) * .25, '4A3614', '8A6A2E', 'C9A254', 'F2DB9A')


@material
def robe(seed):
    return _cloth(seed, '060818', '0D1130', '182050', '29347A')


@material
def robe_in(seed):
    return _cloth(seed, '1D1746', '32276E', '4C3E9C')


simple('felt', '08080F', '12121E', '20202F', '343449', scale=5)
simple('glove', 'B9BCC9', 'DADDE6', 'F4F5F9', 'FFFFFF', scale=9)
simple('skin', '9C7A66', 'C49C82', 'E0BC9E', 'F3D8BE', scale=7)
simple('skin_star', '8FA0E6', 'B9C6F8', 'E2E9FF', 'FFFFFF', scale=6, light=True)
clear('body_star', '4A5CC4', '8C9EF0', 'D4DDFF', a=(.34, .4), scale=5)
clear('body_night', '0A0D2A', '161C4C', '2B3684', a=(.6, .35), scale=6, light=False)
clear('ghost', 'C9C2A8', 'EBE3C8', 'FFFBEE', a=(.34, .4), scale=7)
clear('ghost_dim', 'A9A48E', 'CFC8AE', 'EDE6CF', a=(.2, .34), scale=7)
clear('yesterday', '9C7A3C', 'D4B070', 'F6E2B4', a=(.3, .4))
clear('tomorrow', '3CA0C4', '86DCF4', 'E2FAFF', a=(.3, .4))


# ------------------------------------------------------------------ materials: what a magician uses

@material
def ice(seed):
    shine = np.exp(-((U + V - .8) / .08) ** 2) * .5
    return solid(noise(5, seed) * .55 + shine + bumps(noise(6, seed + 2), 1.4), '4C93C8', '86C4EA', 'C4E8FB', 'FFFFFF', alpha=np.clip(.72 + shine * .4 + noise(5, seed) * .16, 0, 1))


@material
def ice_deep(seed):
    return _soft(seed, '1E4F8C', '3676B4', '64A6DA', 'A4D6F4', scale=5)


simple('frost', 'B4DCF2', 'DDF2FC', 'FFFFFF', scale=4)
simple('snow', 'C4D2EA', 'E4ECF8', 'FFFFFF', scale=5)
simple('water_deep', '14345E', '215A8E', '3E88BE', scale=6)


@material
def water(seed):
    w = .5 + .5 * np.sin((V * 3 + np.sin(U * TAU) * .3 + noise(8, seed) * .6) * TAU)
    return solid(w * .7 + noise(6, seed) * .3, '2E6A9A', '5CA0CC', '9CD2EC', 'F0FBFF', alpha=.8)


@shining
@material
def flame(seed):
    return solid((1 - V) * .25 + noise(6, seed) * .65, 'C8480E', 'EE8A20', 'FFC648', 'FFF6CC')


@shining
@material
def flame_deep(seed):
    return solid((1 - V) * .3 + noise(6, seed) * .6, '6E1408', 'B0320E', 'E6681C', 'FFA83C')


simple('flame_white', 'FFD86A', 'FFF0B4', 'FFFFFF', light=True)
simple('spark', '6FA8FF', 'BFE0FF', 'FFFFFF', light=True, scale=4)
simple('ember', '7A1E08', 'C8480E', 'FF9A3C', 'FFE0A0', light=True, scale=4)
simple('char', '0C0A0A', '1C1817', '312A28', scale=4)
clear('fog', '8E98B4', 'BAC2D8', 'E6EAF4', a=(.12, .5), scale=5, light=False)
clear('fog_thick', '7C86A4', 'A9B2CA', 'DCE1EE', a=(.36, .5), scale=5, light=False)
clear('smoke', '1A1B28', '333548', '55586E', a=(.18, .5), scale=5, light=False)
clear('gas', '4E7A1E', '86B438', 'C4E070', a=(.14, .46), scale=5, light=False)
clear('air', 'B4D4F0', 'E0F0FF', 'FFFFFF', a=(.1, .34), scale=5)
clear('dust_air', '8C7C62', 'BDAA88', 'E4D6B8', a=(.12, .5), scale=5, light=False)


@material
def grease(seed):
    shine = np.exp(-((noise(6, seed) - .5) / .06) ** 2)
    return solid(noise(7, seed) * .5 + shine * .5, '17140C', '3A3218', '6E6230', 'D8CC84', alpha=.93)


@shining
@material
def wind(seed):
    s = .5 + .5 * np.sin((V * 4 + noise(10, seed) * .8) * TAU)
    return solid(s, 'B4C0E0', 'DCE6FF', 'FFFFFF', alpha=np.clip(s ** 2 * .5 + .12, 0, 1))


@shining
@material
def glass(seed):
    e = np.maximum(np.exp(-U * CELL / 3), np.exp(-(1 - U) * CELL / 3))
    e = np.maximum(e, np.maximum(np.exp(-V * CELL / 3), np.exp(-(1 - V) * CELL / 3)))
    shine = np.exp(-((U + V - .7) / .07) ** 2) * .6 + np.exp(-((U + V - .95) / .03) ** 2) * .4
    return solid(np.clip(.4 + e * .4 + shine, 0, 1), '8FA6D8', 'C4D6F8', 'FFFFFF', alpha=np.clip(.13 + e * .3 + shine * .7, 0, 1))


@material
def dark_glass(seed):
    shine = np.exp(-((U + V - .7) / .07) ** 2) * .5 + np.exp(-((U + V - .98) / .03) ** 2) * .3
    return solid(np.clip(noise(8, seed) * .3 + shine, 0, 1), '05050E', '12123A', '2C2E72', '9CA4F0', alpha=np.clip(.7 + shine * .3, 0, 1))


@material
def crystal(seed):
    shine = np.exp(-((U + V - .7) / .12) ** 2)
    return solid(noise(6, seed) * .5 + shine * .5, '2A3C8C', '5C78D4', 'A8C0FF', 'F4F8FF')


@material
def pine(seed):
    return _soft(seed, '142C1C', '20452A', '33633C', '528A54', scale=3)


@material
def rope(seed):
    t = .5 + .5 * np.sin((U * 3 + V * 7) * TAU)
    return solid(t * .6 + .2, '4A3C28', '776244', 'A68C64', 'CDB68A')


# creatures of the brown pages, the nether, the end
for _n, _c in {'blaze': ('8A4A08', 'D08A14', 'F8C840', 'FFF2A8'), 'ender': ('050308', '0E0A16', '1C1628'), 'golem': ('8E8A80', 'B4AFA4', 'D8D3C8', 'F0ECE2'), 'shulker': ('5E3E5E', '86608A', 'AE88B0', 'D0B0D0'),
               'warden': ('0A2A34', '0F3F4C', '1B6070', '2FA0A8'), 'spider': ('1A1412', '2E2420', '47382F', '64523F'), 'phantom': ('26335E', '3A4C86', '5870AE', '86A0D4'), 'guardian': ('3E6E62', '5E9484', '8CBCA8', 'C4DECC'),
               'netherrack': ('3C0E0E', '5E1A18', '85302A', 'A84C40'), 'endstone': ('A8A66E', 'C8C68C', 'E2E0AC', 'F4F2CC'), 'soul': ('2C1E16', '443026', '604638', '7A5C4A'), 'bone': ('B4A888', 'D2C8AA', 'EAE2C8', 'FCF8E8')}.items():
    simple(_n, *_c, scale=4)
simple('lava', 'C83A08', 'F07818', 'FFB83C', 'FFEE9C', scale=6, light=True)
simple('soul_fire', '1C7A90', '3CC4D8', 'A4F4FA', 'F0FFFF', scale=5, light=True)
simple('portal', '3C1478', '6E2CC8', 'A860F8', 'E0C0FF', scale=4, light=True)


# ------------------------------------------------------------------ plates: skies

def stars(w, h, seed=0, count=90, dust=.5, base=('03040C', '090C24', '141A46', '232C6C'), glow_=((.3, .3, 'glow'),), wrap=True, big=5, t=0.0, colors=(STAR, 'FFFFFF', 'BFCBFF', 'FFE7B8')):
    """A night sky: soft clouds of light, small stars, a few with four points. t: 0..1, where they are in their twinkling."""
    n = soft_noise(w, h, 18, seed, wrap=wrap) * .6 + soft_noise(w, h, 6, seed + 1, wrap=wrap) * .4
    band = np.exp(-((np.linspace(0, 1, h)[:, None] - .5 + .25 * np.sin(np.linspace(0, TAU, w))[None, :]) / .2) ** 2)
    pic = ramp(np.clip(n * .55 + band * dust * n * 1.2, 0, 1), *base).astype(float)
    rnd = np.random.RandomState(seed + 7)
    y, x = np.mgrid[0:h, 0:w]
    for i in range(count):
        sx, sy, c, phase = rnd.rand() * w, rnd.rand() * h, colors[rnd.randint(len(colors))], rnd.rand()
        tw = .55 + .45 * math.sin((t + phase) * TAU)
        bright = (.35 + .65 * rnd.rand()) * tw
        px, py = int(sx) % w, int(sy) % h
        pic[py, px] = pic[py, px] * (1 - bright) + np.array(rgb(c)[:3]) * bright
        if i < big:                                                    # one with four points
            r = 2 + int(rnd.rand() * 2.5)
            for q in range(1, r + 1):
                k = bright * (1 - q / (r + 1)) ** 1.2
                for ax, ay in ((q, 0), (-q, 0), (0, q), (0, -q)):
                    a, b = (px + ax) % w, (py + ay) % h
                    pic[b, a] = pic[b, a] * (1 - k) + np.array(rgb(c)[:3]) * k
            pic[py, px] = 255
    return pic


def _strip(w, h, n, **how):
    return picture(np.concatenate([stars(w, h, t=i / n, **how) for i in range(n)]), np.ones((h * n, w)))


@shining
@moving(6, 6)
def sky():
    """The stars behind a Door: they twinkle."""
    return _strip(48, 96, 6, seed=3, count=130, big=9)


@shining
@moving(8, 4)
def sky_wide():
    return _strip(128, 64, 4, seed=11, count=230, big=14)


@shining
@plate
def sky_ground():
    """A round sky: a circle of stars that lies on the ground or hangs overhead."""
    w = 128
    pic = stars(w, w, seed=21, count=260, big=18, wrap=False)
    y, x = np.mgrid[0:w, 0:w] + .5
    r = np.hypot(x - w / 2, y - w / 2) / (w / 2)
    rim = np.exp(-((r - .955) / .02) ** 2) + np.exp(-((r - .9) / .008) ** 2) * .6
    pic = pic * (1 - rim[..., None]) + np.array(rgb(STAR)[:3]) * rim[..., None]
    return picture(pic, (r < .985).astype(float))


@shining
@plate
def galaxy():
    """A spiral of stars, seen from above."""
    w = 96
    y, x = (np.mgrid[0:w, 0:w] + .5 - w / 2) / (w / 2)
    r, a = np.hypot(x, y), np.arctan2(y, x)
    arm = (.5 + .5 * np.cos(2 * a - 7.5 * np.log(r + .08))) ** 2
    t = arm * np.exp(-(r / .55) ** 2) + np.exp(-(r / .14) ** 2) * 1.2 + (soft_noise(w, w, 3, 5) - .5) * .25 * np.exp(-(r / .6) ** 2)
    rnd = np.random.RandomState(4)
    c = ramp(np.clip(t, 0, 1), '1A1F58', '4A56B8', '9AA8F6', 'E6ECFF', 'FFFFFF').astype(float)
    alpha = np.clip(t * 1.5, 0, 1)
    for _ in range(150):
        q, b = abs(rnd.randn()) * .4, rnd.rand() * TAU
        px, py = int((math.cos(b) * q + 1) * w / 2), int((math.sin(b) * q + 1) * w / 2)
        if 0 <= px < w and 0 <= py < w:
            c[py, px], alpha[py, px] = 255, max(alpha[py, px], .9)
    return picture(c, np.where(r < 1, alpha, 0))


# ------------------------------------------------------------------ plates: the leaves of Doors (left of the picture = its hinge side)

LEAF = (48, 96)


def _wood_sheet(w, h, seed, colors, planks=4, across=False):
    """Planks side by side, the grain along them, a dark gap between them."""
    y, x = np.mgrid[0:h, 0:w].astype(float)
    if across:
        x, y, w2, h2 = y, x, h, w
    else:
        w2, h2 = w, h
    plank = np.floor(x / w2 * planks)
    rnd = np.random.RandomState(seed)
    shift = rnd.rand(planks + 1)
    bend = soft_noise(w, h, 13, seed) * 2.4
    t = .5 + .5 * np.sin((x / w2 * planks * 2.6 + bend + shift[plank.astype(int)] * 7) * TAU * .8)
    t = t * .36 + soft_noise(w, h, 2.2, seed + 1) * .3 + shift[plank.astype(int)] * .28
    inside = (x / w2 * planks) % 1
    gap = np.minimum(inside, 1 - inside) * w2 / planks
    t = np.where(gap < .8, .02, np.where(gap < 1.9, t * .72 + (inside < .5) * .12, t))
    return ramp(np.clip(t, 0, 1), *colors).astype(float)


def _over(base, layer):
    img = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8)).convert('RGBA') if isinstance(base, np.ndarray) else base
    img.alpha_composite(layer)
    return img


def _studs(d, k, spots, r=1.5, color='8C93A4', dark='1B1D25', light='DDE3EE'):
    for x, y in spots:
        d.ellipse([(x - r - .5) * k, (y - r - .2) * k, (x + r + .6) * k, (y + r + 1) * k], fill=rgb(dark))
        d.ellipse([(x - r) * k, (y - r) * k, (x + r) * k, (y + r) * k], fill=rgb(color))
        d.ellipse([(x - r * .6) * k, (y - r * .7) * k, (x + r * .1) * k, (y) * k], fill=rgb(light))


def _hole(d, k, x, y, s=1.0, color='05060F', rim=BRASS):
    """A keyhole with its brass plate."""
    if rim:
        d.rounded_rectangle([(x - 3 * s) * k, (y - 4.6 * s) * k, (x + 3 * s) * k, (y + 5.6 * s) * k], 2 * k, fill=rgb(tint(rim, -.35)))
        d.rounded_rectangle([(x - 2.5 * s) * k, (y - 4.1 * s) * k, (x + 2.5 * s) * k, (y + 5.0 * s) * k], 1.6 * k, fill=rgb(rim))
    d.ellipse([(x - 1.5 * s) * k, (y - 2.6 * s) * k, (x + 1.5 * s) * k, (y + .4 * s) * k], fill=rgb(color))
    d.polygon([((x - .7 * s) * k, (y - .4 * s) * k), ((x + .7 * s) * k, (y - .4 * s) * k), ((x + 1.3 * s) * k, (y + 3.6 * s) * k), ((x - 1.3 * s) * k, (y + 3.6 * s) * k)], fill=rgb(color))


@plate
def leaf_plain():
    """Sequence 9: planks, two cross-pieces, nothing else."""
    w, h = LEAF
    base = _wood_sheet(w, h, 5, ('2E1B0C', '5C3B1C', '87602F', 'AE8248', 'CDA468'), 4)
    rail = _wood_sheet(w, h, 6, ('3A230F', '68441F', '946A36', 'BA8E52', 'D6B074'), 12, across=True)
    for y0, y1 in ((9, 20), (70, 81)):
        base[y0:y1] = rail[y0:y1]
        base[y0] = base[y0] * .5 + 120
        base[y1 - 1:y1 + 1] *= .45

    def paint(d, k):
        for y in (14.5, 75.5):
            _studs(d, k, [(6 + 12 * i, y) for i in range(4)], 1.0, '6E5130', '2A190B', 'B08A54')
    return _over(base, _draw(w, h, paint))


@plate
def leaf_nail():
    """Sequence 7: dark planks held by iron bands and nails."""
    w, h = LEAF
    base = _wood_sheet(w, h, 15, ('150C07', '2C1A10', '452B1A', '624026', '7E5836'), 5)

    def paint(d, k):
        for y in (12, 47, 82):
            d.rectangle([0, (y - 5) * k, w * k, (y + 5) * k], fill=rgb('22252D'))
            d.rectangle([0, (y - 4.4) * k, w * k, (y + 4.2) * k], fill=rgb('3A3F4B'))
            d.rectangle([0, (y - 4.4) * k, w * k, (y - 3.2) * k], fill=rgb('6E7686'))
            _studs(d, k, [(5 + 9.5 * i, y) for i in range(5)], 1.9)
        _studs(d, k, [(x, y) for y in (25, 35, 60, 70) for x in (5, 14.5, 24, 33.5, 43)], 1.0)
    return _over(base, _draw(w, h, paint))


def _constellation(d, k, pts, links, color, r=1.2, w=.6):
    for a, b in links:
        d.line([(pts[a][0] * k, pts[a][1] * k), (pts[b][0] * k, pts[b][1] * k)], fill=rgb(color), width=max(1, int(w * k)))
    for i, (x, y) in enumerate(pts):
        q = r * (1.5 if i % 3 == 0 else 1)
        d.polygon([(x * k, (y - q * 1.7) * k), ((x + q * .45) * k, (y - q * .45) * k), ((x + q * 1.7) * k, y * k), ((x + q * .45) * k, (y + q * .45) * k),
                   (x * k, (y + q * 1.7) * k), ((x - q * .45) * k, (y + q * .45) * k), ((x - q * 1.7) * k, y * k), ((x - q * .45) * k, (y - q * .45) * k)], fill=rgb(color))


def _lacquer(w, h, seed, colors=('070A22', '101542', '1B2260', '2B3584')):
    t = soft_noise(w, h, 14, seed) * .5 + soft_noise(w, h, 2, seed + 1) * .18 + .14
    return ramp(np.clip(t, 0, 1), *colors).astype(float)


@plate
def leaf_pattern():
    """Sequence 5: night-blue lacquer with a star chart inlaid in brass."""
    w, h = LEAF

    def paint(d, k):
        for m, c, t in ((2, '6B4E22', 1), (3.4, 'DDB969', .9), (6, '92703A', .5)):
            d.rectangle([m * k, m * k, (w - m) * k, (h - m) * k], outline=rgb(c), width=max(1, int(t * k)))
        for r, t in ((16, .9), (13.6, .4), (9, .5)):
            d.ellipse([(24 - r) * k, (31 - r) * k, (24 + r) * k, (31 + r) * k], outline=rgb('C99F52'), width=max(1, int(t * k)))
        for i in range(24):
            a = i / 24 * TAU
            r0 = 13.6 if i % 6 else 9
            d.line([((24 + math.sin(a) * r0) * k, (31 - math.cos(a) * r0) * k), ((24 + math.sin(a) * 16) * k, (31 - math.cos(a) * 16) * k)], fill=rgb('C99F52'), width=max(1, int(.4 * k)))
        for i in range(8):                                             # the rose of a compass
            a, r = i / 8 * TAU, 12.4 if i % 2 == 0 else 7
            p = lambda q, b: ((24 + math.sin(a + b) * q) * k, (31 - math.cos(a + b) * q) * k)
            d.polygon([p(r, 0), p(3, .5), p(0, 0)], fill=rgb('F1D695'))
            d.polygon([p(r, 0), p(3, -.5), p(0, 0)], fill=rgb('92703A'))
        _constellation(d, k, [(10, 56), (19, 60), (27, 55), (38, 60), (34, 70), (24, 74), (13, 71)], [(0, 1), (1, 2), (2, 3), (3, 4), (4, 5), (5, 6), (6, 1)], 'DCE6FF')
        for i in range(5):                                             # scrolls at its foot
            x = 9 + i * 7.5
            d.arc([(x - 3.6) * k, 79 * k, (x + 3.6) * k, 87 * k], 180, 400, fill=rgb('C99F52'), width=max(1, int(.8 * k)))
    return _over(_lacquer(w, h, 25), _draw(w, h, paint))


@plate
def leaf_golem():
    """Sequence 4: dark metal plates, the phases of the moon, a hand of stars."""
    w, h = LEAF
    base = _lacquer(w, h, 35, ('06071A', '0D1030', '181D4A', '272E6A'))

    def paint(d, k):
        for x0, y0, x1, y1 in ((4, 4, 44, 30), (4, 34, 22.6, 92), (25.4, 34, 44, 92)):
            d.rectangle([x0 * k, y0 * k, x1 * k, y1 * k], outline=rgb('8896B0'), width=int(1.1 * k))
            d.rectangle([(x0 + 2.4) * k, (y0 + 2.4) * k, (x1 - 2.4) * k, (y1 - 2.4) * k], outline=rgb('353C4E'), width=max(1, int(.7 * k)))
        for i in range(5):                                             # moons over the top
            x, q = 10 + i * 7, abs(i - 2)
            d.ellipse([(x - 2.7) * k, 14.3 * k, (x + 2.7) * k, 19.7 * k], fill=rgb('DCE6FF'))
            if q:
                s = 1 if i < 2 else -1
                d.ellipse([(x - 2.7 + s * (4.4 - q * 1.4)) * k, 14.3 * k, (x + 2.7 + s * (4.4 - q * 1.4)) * k, 19.7 * k], fill=rgb('0D1030'))
        for cx, flip in ((13.3, 1), (34.7, -1)):
            pts = [(cx - 5 * flip, 42), (cx + 3 * flip, 47), (cx - 2 * flip, 55), (cx + 5 * flip, 62), (cx - 4 * flip, 69), (cx + 2 * flip, 77), (cx - 3 * flip, 85)]
            _constellation(d, k, pts, [(i, i + 1) for i in range(6)], 'A9BBF0', 1.0, .5)
    return _over(base, _draw(w, h, paint))


@shining
@plate
def leaf_star():
    """Sequence 2: the leaf is a piece of the sky, held by thin brass."""
    w, h = LEAF
    base = stars(w, h, seed=45, count=120, big=8, wrap=False, base=('05071C', '10164A', '2A3690', '5A6CD8'))

    def paint(d, k):
        d.rectangle([1 * k, 1 * k, (w - 1) * k, (h - 1) * k], outline=rgb('F0D08A'), width=int(1.2 * k))
        d.ellipse([10 * k, 22 * k, 38 * k, 50 * k], outline=rgb('F0D08A'), width=int(.9 * k))
        d.line([(24 * k, 2 * k), (24 * k, 22 * k)], fill=rgb('F0D08A'), width=int(.8 * k))
        d.line([(24 * k, 50 * k), (24 * k, 94 * k)], fill=rgb('F0D08A'), width=int(.8 * k))
        _constellation(d, k, [(24, 36)], [], 'FFFFFF', 4.4)
    return _over(base, _draw(w, h, paint))


@shining
@plate
def leaf_nested():
    """Sequence 0: on the leaf a Door, and on that a Door."""
    w, h = LEAF
    base = stars(w, h, seed=55, count=60, big=3, wrap=False, base=('070A2A', '1A2468', '4456C0', '9CACF8'))

    def paint(d, k):
        x0, y0, x1, y1 = 1.0, 1.0, w - 1.0, h - 1.0
        for i in range(7):
            d.rounded_rectangle([x0 * k, y0 * k, x1 * k, y1 * k], 1.5 * k, outline=rgb(('FFF6DC', 'F0D08A')[i % 2]), width=max(1, int((1.3 - i * .13) * k)))
            _studs(d, k, [(x1 - 2.6 + i * .2, (y0 + y1) / 2)], .8 - i * .06, 'FFF0C0', '92703A', 'FFFFFF')
            sx, sy = (x1 - x0) * .13, (y1 - y0) * .1
            x0, x1, y0, y1 = x0 + sx, x1 - sx, y0 + sy * 1.3, y1 - sy * .5
        d.rectangle([x0 * k, y0 * k, x1 * k, y1 * k], fill=rgb('FFFFFF'))
    return _over(base, _draw(w, h, paint))


@shining
@plate
def leaf_thin():
    """A Door made of nothing but light: the thin ones of a mantle, the ones that stand between you and a blow."""
    w, h = LEAF
    base = stars(w, h, seed=65, count=40, big=4, wrap=False, base=('2A3478', '4C5CBC', '8294EC', 'C2CEFF'))

    def paint(d, k):
        for m, c, t in ((1, 'FFFFFF', 1.2), (4, 'DCE6FF', .6)):
            d.rectangle([m * k, m * k, (w - m) * k, (h - m) * k], outline=rgb(c), width=int(t * k))
        for y0, y1 in ((8, 40), (46, 88)):
            d.rectangle([9 * k, y0 * k, (w - 9) * k, y1 * k], outline=rgb('F2F6FF'), width=int(.8 * k))
        _hole(d, k, w - 6, 48, .7, '1A2468', None)
    img = _over(base, _draw(w, h, paint))
    a = np.asarray(img).copy()
    a[..., 3] = np.where(a[..., :3].min(-1) > 200, 250, 190)
    return Image.fromarray(a)


@plate
def leaf_rust():
    """A ban on teleporting, as this Pathway sees it: a rusty, heavy door."""
    w, h = LEAF
    t = soft_noise(w, h, 9, 75) * .5 + soft_noise(w, h, 2, 76) * .5
    base = ramp(np.clip(t, 0, 1), '1A0E0A', '3E1E10', '6E3718', '9A5A2A', '6A5A50').astype(float)

    def paint(d, k):
        for x0, y0, x1, y1 in ((3, 3, 45, 30), (3, 33, 45, 62), (3, 65, 45, 93)):
            d.rectangle([x0 * k, y0 * k, x1 * k, y1 * k], outline=rgb('24130C'), width=int(1.2 * k))
            d.line([((x0 + 1) * k, (y0 + 1.4) * k), ((x1 - 1) * k, (y0 + 1.4) * k)], fill=rgb('B77A40', 160), width=int(.6 * k))
            _studs(d, k, [(x, y) for x in (6.5, 41.5) for y in (y0 + 3.5, y1 - 3.5)], 1.5, '7A5236', '1A0E0A', 'C79460')
        rnd = np.random.RandomState(7)
        for _ in range(14):                                            # it has run down
            x, y = 4 + rnd.rand() * 40, 5 + rnd.rand() * 60
            d.line([(x * k, y * k), (x * k, (y + 6 + rnd.rand() * 22) * k)], fill=rgb('2A140C', 120), width=int((.6 + rnd.rand()) * k))
    return _over(base, _draw(w, h, paint))


@plate
def leaf_slam():
    """A wing of the Slam: night-blue iron, tall, without a handle; its edge (right) meets the other wing's."""
    w, h = 48, 128
    base = _lacquer(w, h, 85, ('04050F', '0B0E2C', '151B48', '232B6C'))

    def paint(d, k):
        d.rectangle([1.4 * k, 1.4 * k, (w - 1.4) * k, (h - 1.4) * k], outline=rgb(BRASS), width=int(1.4 * k))
        for i, (y0, y1) in enumerate(((7, 34), (40, 88), (94, 121))):
            d.rectangle([7 * k, y0 * k, (w - 6) * k, y1 * k], outline=rgb('92703A'), width=int(1.1 * k))
            d.rectangle([10 * k, (y0 + 3) * k, (w - 9) * k, (y1 - 3) * k], outline=rgb('2F3A80'), width=int(.8 * k))
        for i in range(6):                                             # rays that run to the gap between the wings
            y = 46 + i * 7.2
            d.line([((w - 10) * k, 64 * k), (13 * k, y * k)], fill=rgb('DDB969'), width=max(1, int(.7 * k)))
        _constellation(d, k, [(24, 21), (15, 26), (33, 15), (24, 107), (15, 113), (33, 101)], [(0, 1), (0, 2), (3, 4), (3, 5)], 'DCE6FF', 1.4, .6)
        _studs(d, k, [(4.2, y) for y in range(8, 126, 10)], 1.2, 'C99F52', '1A1206', 'FFF0C0')
    return _over(base, _draw(w, h, paint))


import ways  # noqa: E402,F401  what lies behind Doors, planets
import pages  # noqa: E402,F401  books, bills, marks, rings on the ground
