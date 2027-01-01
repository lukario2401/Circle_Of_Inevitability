"""Paints what the forging minigames are drawn with (client/spirit_forge/station), and the icon of the billet.

    python3 tools/model_gen/spirit_forge/stations_fx.py            # writes the pictures into the mod's textures
    python3 tools/model_gen/spirit_forge/stations_fx.py --look /tmp/sheet.png      # the sheet, six times as large, on gray

It writes textures/entity/spirit_forge/stations.png, one sheet for all four stations (ForgePen.java has the places of its
pictures, and they are read out of that file: to move or add one, change it there), and textures/item/spirit_forge/billet_*.png.
White and gray pictures are coloured by the game. Needs Pillow and numpy. stations_preview.py draws the minigames themselves.
"""
import math
import re
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parents[3]
ASSETS = ROOT / 'src/main/resources/assets/circle_of_inevitability'
PEN = ROOT / 'src/main/java/net/lukario/circleofinevitability/client/spirit_forge/station/ForgePen.java'

RUNES = ['''
..#....#....#..
..##...#...##..
...##..#..##...
....##.#.##....
.....#####.....
......###......
.......#.......
.......#.......
.......#.......
.......#.......
.......#.......
.......#.......
......###......''', '''
.......#.......
......###......
.....##.##.....
....##...##....
...##.....##...
..##...#...##..
.##...###...##.
..##...#...##..
...##.....##...
....##...##....
.....##.##.....
......###......
.......#.......''', '''
.........##....
........##.....
.......##......
......##.......
.....##........
....########...
...########....
........##.....
.......##......
......##.......
.....##........
....##.........
...##..........''', '''
.##.........##.
.###.......###.
.#.##.....##.#.
.#..##...##..#.
.#...##.##...#.
.#....###....#.
.#....###....#.
.#....###....#.
.#...##.##...#.
.#..##...##..#.
.#.##.....##.#.
.###.......###.
.##.........##.''', '''
.......#.......
......###......
.....##.##.....
....##...##....
...##.....##...
...##.....##...
....##...##....
.....##.##.....
......###......
.....##.##.....
....##...##....
..###.....###..
.##.........##.''']


def rgb(c):
    return np.array([int(c[i:i + 2], 16) for i in (0, 2, 4)], float)


def ramp(stops, t):
    """Between the colours of [(0, 'RRGGBB'), ...] at t (an array)."""
    t = np.asarray(t, float)
    return np.stack([np.interp(t, [s for s, _ in stops], [rgb(c)[k] for _, c in stops]) for k in range(3)], -1)


def noise(w, h, seed, cell=3.0):
    """Soft noise that joins with itself on all sides, 0..1."""
    rng = np.random.default_rng(seed)
    nx, ny = max(2, round(w / cell)), max(2, round(h / cell))
    grid = rng.random((ny, nx))
    ys, xs = np.mgrid[0:h, 0:w]
    gx, gy = xs / w * nx, ys / h * ny
    x0, y0 = gx.astype(int), gy.astype(int)
    fx, fy = gx - x0, gy - y0
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    at = lambda y, x: grid[y % ny, x % nx]
    return (at(y0, x0) * (1 - fx) + at(y0, x0 + 1) * fx) * (1 - fy) + (at(y0 + 1, x0) * (1 - fx) + at(y0 + 1, x0 + 1) * fx) * fy


def gray(values, alpha=255):
    v = np.clip(np.asarray(values, float), 0, 255)
    return np.dstack([v, v, v, np.broadcast_to(np.asarray(alpha, float), v.shape)])


def white(w, h):
    return np.full((h, w, 4), 255.)


def cell(w, h):
    """The top of one cell of metal: hammered, its edge light at the upper left and dark at the lower right."""
    v = 232 + (noise(w, h, 3, 2) - .5) * 30
    v[0, :] = v[:, 0] = 255
    v[-1, :] = v[:, -1] = 176
    v[0, -1] = v[-1, 0] = 214
    v[1, 1:-1] = np.maximum(v[1, 1:-1], 242)
    v[2:4, 2:5] += 10
    return gray(v)


def side(w, h):
    v = np.repeat(np.linspace(240, 150, h)[:, None], w, 1) + (noise(w, h, 9, 2) - .5) * 26
    v[:, 0] += 8
    v[:, -1] -= 20
    return gray(v)


def brushed(w, h):
    rng = np.random.default_rng(4)
    v = 212 + np.repeat(rng.integers(-14, 15, h)[:, None], w, 1) + rng.integers(-6, 7, (h, w))
    v[0] = 250
    v[-1] = 150
    return gray(v)


def sprite(text, colours):
    rows = [r for r in text.strip('\n').split('\n')]
    out = np.zeros((len(rows), len(rows[0]), 4))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c in colours:
                hexa = colours[c]
                out[y, x] = [*rgb(hexa[:6]), int(hexa[6:] or 'FF', 16)]
    return out


def flame(w, h):
    return sprite('''
...o....
...oo...
.o.ooo..
.ooooo.o
oowwooo.
oowwwoo.
.owwwoo.
..oooo..''', {'o': 'D8D8D8', 'w': 'FFFFFF'})


def lamp(w, h):
    return sprite('''
..aaaa..
.abbbba.
abwwbbba
abwbbbba
abbbbbca
abbbbcca
.abbcca.
..aaaa..''', {'a': '5A5A5A', 'b': 'D0D0D0', 'w': 'FFFFFF', 'c': '9A9A9A'})


def dot(w, h):
    return sprite('''
........
..aaaa..
.awwbba.
.awbbca.
.abbbca.
.abccca.
..aaaa..
........''', {'a': '6A6A6A', 'w': 'FFFFFF', 'b': 'E0E0E0', 'c': 'A8A8A8'})


def notch(w, h):
    """A cut in the anvil's edge, cracked."""
    return sprite('''
...#....
...##...
..##....
.###.#..
...###..
..##....
...##...
....#...''', {'#': 'FFFFFF'})


def melt(w, h):
    n = noise(w, h, 21, 4) * .65 + noise(w, h, 22, 2) * .35
    v = np.where(n > .62, 255, np.where(n > .46, 226, np.where(n > .33, 190, 150)))
    return gray(v)


def water(w, h):
    n = noise(w, h, 31, 4)
    line = np.abs(n - .5) < .055
    return gray(np.where(line, 255, 196 + n * 26), np.where(line, 255, 205))


def glow(w, h):
    ys, xs = np.mgrid[0:h, 0:w]
    r = np.hypot((xs + .5) / w * 2 - 1, (ys + .5) / h * 2 - 1)
    a = np.clip(1 - r, 0, 1) ** 2
    return gray(np.full((h, w), 255), np.round(a * 255 / 6) * 6)


def ring(w, h):
    ys, xs = np.mgrid[0:h, 0:w]
    r = np.hypot(xs + .5 - w / 2, ys + .5 - h / 2)
    a = np.where(np.abs(r - w / 2 + 2) < 1.05, 255, np.where(np.abs(r - w / 2 + 4) < 1.05, 70, 0))
    return gray(np.full((h, w), 255), a)


def puff(seed):
    def draw(w, h):
        rng = np.random.default_rng(seed)
        ys, xs = np.mgrid[0:h, 0:w]
        field, light = np.zeros((h, w)), np.zeros((h, w))
        for _ in range(6):
            a, d, r = rng.random() * 6.28, rng.random() * 3.4, 2.2 + rng.random() * 2
            x, y = w / 2 + math.cos(a) * d, h / 2 + math.sin(a) * d
            b = np.clip(1.25 - np.hypot(xs + .5 - x, ys + .5 - y) / r, 0, 1)
            field = np.maximum(field, b)
            light = np.maximum(light, np.clip(1.1 - np.hypot(xs + 1.3 - x, ys + 1.5 - y) / r, 0, 1))
        alpha = np.select([field > .62, field > .36, field > .14], [225, 160, 85], 0)
        return gray(np.where(light > .5, 255, np.where(light > .25, 236, 214)), alpha)
    return draw


def rune_mask(i):
    rows = RUNES[i].strip('\n').split('\n')
    mask = np.zeros((16, 16), bool)
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            mask[y + 1, x] |= c == '#'
    return mask


def rune(i):
    def draw(w, h):
        mask = rune_mask(i)
        wide = np.zeros_like(mask)
        for dy in (-1, 0, 1):
            for dx in (-1, 0, 1):
                wide |= np.roll(np.roll(mask, dy, 0), dx, 1)
        up = np.roll(mask, 1, 0) | np.roll(mask, 1, 1)
        out = np.zeros((h, w, 4))
        out[wide] = [26, 22, 34, 168]
        out[mask] = [222, 222, 222, 255]
        out[mask & ~up] = [255, 255, 255, 255]
        return out
    return draw


def rune_halo(i):
    def draw(w, h):
        m = Image.fromarray((rune_mask(i) * 255).astype(np.uint8))
        soft = np.asarray(m.filter(ImageFilter.GaussianBlur(1.5)), float) * 1.5 + np.asarray(m.filter(ImageFilter.GaussianBlur(.6)), float) * .5
        ys, xs = np.mgrid[0:h, 0:w]
        edge = np.minimum(np.minimum(xs + 1, w - xs), np.minimum(ys + 1, h - ys))
        return gray(np.full((h, w), 255), np.clip(soft, 0, 255) * np.clip(edge / 3, 0, 1))
    return draw


def beam(w, h):
    """Light in a line: it runs along u, v goes across."""
    across = np.clip(1 - np.abs((np.arange(h) + .5) / h * 2 - 1), 0, 1)[:, None] ** 1.6
    n = noise(w, h, 41, 3)
    return gray(np.full((h, w), 255), np.clip(across * (.72 + .5 * n) * 255, 0, 255))


def spark(w, h):
    ys, xs = np.mgrid[0:h, 0:w]
    x, y = np.abs(xs + .5 - w / 2), np.abs(ys + .5 - h / 2)
    a = np.clip(1 - x / (w / 2), 0, 1) ** 2 * np.clip(1.4 - y, 0, 1) + np.clip(1 - y / (h / 2), 0, 1) ** 2 * np.clip(1.4 - x, 0, 1) + np.clip(1 - np.hypot(x, y) / 4, 0, 1)
    return gray(np.full((h, w), 255), np.clip(a, 0, 1) * 255)


def corners(w, h):
    """The mark round the cell that is aimed at: four corners."""
    a = np.zeros((h, w))
    for y in range(h):
        for x in range(w):
            ex, ey = min(x, w - 1 - x), min(y, h - 1 - y)
            if min(ex, ey) < 2 and max(ex, ey) < 6:
                a[y, x] = 255
            elif min(ex, ey) == 0:
                a[y, x] = 90
    return gray(np.full((h, w), 255), a)


def needle(w, h):
    """Points to the right; its tip is the last column."""
    return sprite('''
.kkkkkkkk.......
kwwwwwwwwkk.....
kwsssssssswkk...
kssssssssssswkk.
kssssssssssssswk
kdddddddddddkk..
kddddddddkk.....
.kkkkkkkk.......''', {'k': '15141A', 'w': 'FFFFFF', 's': 'DADADA', 'd': '9C9C9C'})


def crack(seed):
    def draw(w, h):
        rng = np.random.default_rng(seed)
        big = Image.new('L', (w, h))
        d = ImageDraw.Draw(big)
        y, points = h / 2, []
        for x in range(0, w + 1, 3):
            points.append((x, round(y)))
            y = float(np.clip(y + rng.choice([-2, -1, 1, 2]), 1, h - 2))
        d.line(points, fill=255)
        for x, y in points[2:-2:3]:
            d.line([(x, y), (x + int(rng.integers(1, 4)), y + int(rng.choice([-3, 3])))], fill=170)
        return gray(np.full((h, w), 255), np.asarray(big, float))
    return draw


SCALE = [(0, '24090C'), (.18, '45100F'), (.36, '8E1A10'), (.5, 'D23A14'), (.62, 'F46E1E'), (.74, 'FFA436'), (.86, 'FFD982'), (1, 'FFFDF0')]


def scale(w, h):
    """The colours of heat, cold at the bottom, in steps of two pixels with a seam of dither between them."""
    t = 1 - (np.arange(h)[:, None] // 2 * 2 + 1) / h
    t = np.repeat(t, w, 1)
    out = ramp(SCALE, np.clip(t, 0, 1))
    shade = np.ones((h, w))
    shade[:, 0], shade[:, -1] = .62, .78
    shade[:, 1] = .9
    shade[:, 2] = 1.08
    for y in range(h):
        if y % 2 == 1:
            shade[y, (y // 2) % 2 + 3:-1:2] *= .965
    return np.dstack([np.clip(out * shade[..., None], 0, 255), np.full((h, w), 255.)])


def gauge(w, h):
    """The frame of the heat gauge, tempered steel: straw where it was hottest, then purple, then blue. ForgePen's numbers, y from the top here."""
    ys, xs = np.mgrid[0:h, 0:w]
    out = np.zeros((h, w, 4))
    body = np.ones((h, w), bool)
    for y in range(h):                                     # the shape: shouldered at both ends
        for x in range(w):
            ex, ey = min(x, w - 1 - x), min(y, h - 1 - y)
            if ey < 14 and ex < 5:
                body[y, x] = ey > 13 or False
            if ey < 5:
                body[y, x] = ex >= 5 + (5 - ey)
    grain = np.random.default_rng(8).integers(-5, 6, (h, 1)) + np.random.default_rng(9).integers(-4, 5, (h, w))
    temper = ramp([(0, 'C29A4C'), (.16, 'A9753F'), (.3, '85506A'), (.46, '5A4D86'), (.62, '43609A'), (1, '3A5276')], ys / h)
    steel = ramp([(0, '6E737C'), (1, '474C56')], ys / h)
    base = steel * .68 + temper * .32 + grain[..., None]
    out[..., :3], out[..., 3] = base, 255
    inside = lambda m: m & np.roll(m, 1, 0) & np.roll(m, -1, 0) & np.roll(m, 1, 1) & np.roll(m, -1, 1)
    padded = np.pad(body, 2)
    one = inside(padded)[2:-2, 2:-2]
    two = inside(inside(padded))[2:-2, 2:-2]
    rim = body & ~one
    bevel = one & ~two
    lightside = bevel & (np.roll(rim, 1, 0) | np.roll(rim, 1, 1))
    out[bevel, :3] = temper[bevel] * .8
    out[lightside, :3] = np.clip(temper[lightside] * 1.5 + 34, 0, 255)
    out[rim, :3] = [20, 20, 26]
    out[~body] = 0

    def slot(x0, y0, x1, y1, fill='0E0D12'):
        out[y0 - 1:y1 + 1, x0 - 1:x1 + 1, :3] = [30, 29, 36]
        out[y1, x0 - 1:x1 + 1, :3] = np.clip(temper[y1, x0 - 1:x1 + 1] * 1.35 + 20, 0, 255)
        out[y0 - 1:y1 + 1, x1, :3] = np.clip(temper[y0 - 1:y1 + 1, x1] * 1.1, 0, 255)
        out[y0:y1, x0:x1, :3] = rgb(fill)
    slot(10, 16, 18, 72)                                   # the scale
    slot(22, 16, 24, 72)                                   # what is done
    for k in range(11):                                    # a mark for every ten
        y = 71 - round(k * 5.6) if k else 71
        long = k % 5 == 0
        x0 = 4 if long else 6
        y = max(16, min(71, y))
        out[y, x0:9, :3] = [226, 214, 186] if long else [150, 142, 130]
    for cy in (7, h - 8):                                  # the seats of the lamp and the flame
        r = np.hypot(xs + .5 - w / 2, ys + .5 - (cy + .5))
        out[r < 5.6, :3] = [24, 23, 29]
        out[(r >= 4.9) & (r < 5.9), :3] = np.clip(temper[(r >= 4.9) & (r < 5.9)] * 1.15 + 14, 0, 255)
        out[r < 4.9, :3] = [14, 13, 18]
    return out


PICTURES = {'WHITE': white, 'CELL': cell, 'SIDE': side, 'BAR': brushed, 'FLAME': flame, 'LAMP': lamp, 'DOT': dot, 'NOTCH': notch, 'MELT': melt, 'WATER': water,
            'GLOW': glow, 'RING': ring, 'BEAM': beam, 'SPARK': spark, 'CORNERS': corners, 'NEEDLE': needle, 'GAUGE': gauge, 'SCALE': scale,
            **{f'PUFF_{i}': puff(50 + i) for i in range(4)}, **{f'RUNE_{i}': rune(i) for i in range(5)}, **{f'HALO_{i}': rune_halo(i) for i in range(5)},
            **{f'CRACK_{i}': crack(70 + i * 3) for i in range(3)}}


def places():
    """Where ForgePen has each picture: {name: (x, y, width, height)}, and the sheet's size."""
    text = PEN.read_text()
    size = tuple(int(re.search(name + r' = (\d+)', text)[1]) for name in ('WIDE', 'HIGH'))
    found = {m[1]: tuple(int(v) for v in m.groups()[1:]) for m in re.finditer(r'(\w+) = spot\((\d+), (\d+), (\d+), (\d+)\)', text)}
    for m in re.finditer(r'(\w+)S = row\((\d+), (\d+), (\d+), (\d+), (\d+), (\d+), (\d+)\)', text):       # how many, x, y, w, h, step x, step y
        n, x, y, w, h, dx, dy = (int(v) for v in m.groups()[1:])
        found.update({f'{m[1]}_{i}': (x + dx * i, y + dy * i, w, h) for i in range(n)})
    return size, found


def stations_sheet():
    (w, h), spots = places()
    assert set(spots) == set(PICTURES), set(spots) ^ set(PICTURES)
    out, taken = np.zeros((h, w, 4)), np.zeros((h, w), bool)
    for name, (x, y, pw, ph) in spots.items():
        assert x + pw <= w and y + ph <= h and not taken[y:y + ph, x:x + pw].any(), name + ' has no room'
        taken[y:y + ph, x:x + pw] = True
        px = PICTURES[name](pw, ph)
        assert px.shape == (ph, pw, 4), (name, px.shape)
        out[y:y + ph, x:x + pw] = px
    return Image.fromarray(np.clip(out + .5, 0, 255).astype(np.uint8))


# ---- the billet in the hand: a rough slab, a vein of spirit in it, four heats

# dark line, then from its shaded side to its light edge; the vein; the light round it
BILLETS = {'dark': (['15151A', '2C2D34', '42444C', '5A5D66', '787C86', 'A3A8B2'], '8FC3DC', None),
           'red': (['1E0A0A', '5A120E', '8C1C10', 'B82A14', 'DC4A22', 'F27C46'], 'FFB48C', 'C8281436'),
           'orange': (['3A1206', 'A83A0E', 'D65A14', 'F57E22', 'FFA640', 'FFD07A'], 'FFF0C4', 'FF7A1E50'),
           'white': (['6A3208', 'F09A3A', 'FFC25E', 'FFE094', 'FFF2C8', 'FFFFFF'], 'FFFFFF', 'FFC46A6A')}


def grown(mask):
    """One pixel larger on all four sides."""
    m = np.pad(mask, 1)
    return m[1:-1, 1:-1] | m[:-2, 1:-1] | m[2:, 1:-1] | m[1:-1, :-2] | m[1:-1, 2:]


def billet(heat):
    shades, vein, light = BILLETS[heat]
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    tone = lambda i: tuple(int(v) for v in rgb(shades[i])) + (255,)
    for y in range(16):                                    # the slab lies from the lower left to the upper right: its top, then its front
        for x in range(16):
            u, v = (x + .5 - (y + .5)) / 2, (x + .5 + y + .5) / 2        # along (to the upper right) and across (to the lower right)
            along, across = u, v - 8
            if -4.7 < along < 4.6 and -2.1 < across < .55:
                px[x, y] = tone(4 if across > -1.2 else 5)
            elif -4.7 < along < 4.6 and .55 <= across < 2.2:
                px[x, y] = tone(2 if across > 1.35 else 3)
    a = np.array(img)
    rng = np.random.default_rng(12)
    solid = a[..., 3] > 0
    for y, x in zip(*np.nonzero(solid)):                   # hammer marks
        if rng.random() < .22:
            k = [i for i in range(6) if tuple(a[y, x, :3]) == tone(i)[:3]]
            if k:
                a[y, x] = tone(max(1, min(5, k[0] + int(rng.choice([-1, 1])))))
    for x, y in ((4, 10), (5, 9), (6, 9), (7, 7), (8, 7), (9, 6), (10, 5)):
        if solid[y, x]:
            a[y, x] = (*rgb(vein).astype(int), 255)
    edge = grown(solid) & ~solid
    a[edge] = tone(0)
    if light:
        a[grown(solid | edge) & ~solid & ~edge] = [*rgb(light[:6]).astype(int), int(light[6:], 16)]
    return Image.fromarray(a)


def main():
    if '--look' in sys.argv:
        sheet = stations_sheet()
        k, target = 6, sys.argv[sys.argv.index('--look') + 1]
        big = sheet.resize((sheet.width * k, sheet.height * k), Image.NEAREST)
        back = Image.new('RGBA', (big.width + 420, big.height), (92, 96, 104, 255))
        back.alpha_composite(big)
        for i, heat in enumerate(BILLETS):
            icon = billet(heat)
            back.alpha_composite(icon.resize((160, 160), Image.NEAREST), (big.width + 20, 20 + i * 180))
            back.alpha_composite(icon.resize((32, 32), Image.NEAREST), (big.width + 220, 84 + i * 180))
        back.convert('RGB').save(target)
        return
    for path, image in {'entity/spirit_forge/stations': stations_sheet(), **{f'item/spirit_forge/billet_{h}': billet(h) for h in BILLETS}}.items():
        target = ASSETS / f'textures/{path}.png'
        target.parent.mkdir(parents=True, exist_ok=True)
        image.save(target)
        print('wrote', target)


if __name__ == '__main__':
    main()
