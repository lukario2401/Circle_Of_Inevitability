"""Procedural material cells for the Chaos Mist (Broker pathway) model atlases.

Every model texture is an atlas of 4-wide rows of cells, 32x32 pixels each (one cell = 16 model pixels, 2 texture pixels
per model pixel). A cube face samples the part of its material's cell that matches its size, so the texel density stays
even; a face listed in a cube's 'full' shows its whole cell, stretched.

The palette (docs/pathways/chaos_mist/CHAOS_MIST.md, "Looks and sounds"): pale gray fog, black and white that blur to gray where
they meet, worn dark wood (the table), dull brass and gray wax. No bright colours. Pathway color 0xA6A6A6.

To add a material: a function m_<name>(seed) returning a 32x32 RGBA image, then use '<name>' in a model's materials.
"""
import math
import random

from PIL import Image, ImageDraw

CELL = 32
GRID = 4


def rgba(hexstr, a=255):
    return int(hexstr[0:2], 16), int(hexstr[2:4], 16), int(hexstr[4:6], 16), a


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(4))


def noise(seed, scale):
    """Smooth value noise, 0..1, over the cell."""
    rnd = random.Random(seed)
    n = CELL // max(1, scale) + 3
    grid = [[rnd.random() for _ in range(n)] for _ in range(n)]

    def at(x, y):
        gx, gy = x / scale, y / scale
        x0, y0 = int(gx), int(gy)
        fx, fy = gx - x0, gy - y0
        fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
        a = grid[y0][x0] + (grid[y0][x0 + 1] - grid[y0][x0]) * fx
        b = grid[y0 + 1][x0] + (grid[y0 + 1][x0 + 1] - grid[y0 + 1][x0]) * fx
        return a + (b - a) * fy
    return at


def paint(fn):
    """fn(u, v, x, y) -> color, for every pixel (u, v run 0..1)."""
    img = Image.new('RGBA', (CELL, CELL), (0, 0, 0, 0))
    px = img.load()
    for y in range(CELL):
        for x in range(CELL):
            px[x, y] = fn((x + 0.5) / CELL, (y + 0.5) / CELL, x, y)
    return img


def mottled(dark, light, seed, scale=5, fine=0.25):
    big, rnd = noise(seed, scale), random.Random(seed * 7 + 1)
    return paint(lambda u, v, x, y: mix(dark, light, big(x, y) * (1 - fine) + rnd.random() * fine))


def rim(img, color, width=1, strength=1.0):
    px = img.load()
    for y in range(CELL):
        for x in range(CELL):
            if min(x, y, CELL - 1 - x, CELL - 1 - y) < width:
                px[x, y] = mix(px[x, y], color, strength)
    return img


# ------------------------------------------------------------------ cloth: folds run down, frayed threads

def cloth(dark, light, seed, folds=3):
    big, rnd = noise(seed, 6), random.Random(seed + 3)
    phase = rnd.random() * 6

    def at(u, v, x, y):
        fold = 0.5 + 0.5 * math.sin(u * math.tau * folds + phase + math.sin(v * 5 + phase) * 0.7)
        weave = 0.08 if (x + y) % 2 else 0
        return mix(dark, light, fold * 0.65 + big(x, y) * 0.3 + weave)
    return paint(at)


def m_robe(seed):
    """The stranger's gray robe."""
    return cloth(rgba('35363a'), rgba('83858b'), seed)


def m_robe_dark(seed):
    return cloth(rgba('141518'), rgba('3e4046'), seed)


def m_robe_pale(seed):
    return cloth(rgba('84868c'), rgba('d8d9dc'), seed)


def m_hem(seed):
    """The robe's torn hem: it frays away to nothing toward the bottom."""
    base, big, rnd = cloth(rgba('2b2c30'), rgba('74767c'), seed), noise(seed + 9, 3), random.Random(seed)
    edge = [0.45 + rnd.random() * 0.5 for _ in range(CELL)]
    px = base.load()
    return paint(lambda u, v, x, y: px[x, y] if v < edge[x] * 0.75 + big(x, y) * 0.25 else (0, 0, 0, 0))


def m_void(seed):
    """Where a face should be: nothing."""
    return mottled(rgba('030304'), rgba('0c0c10'), seed, 8, 0.1)


# ------------------------------------------------------------------ wood, metal, stone

def planks(dark, light, line, seed, boards=2):
    grain, rnd = noise(seed, 7), random.Random(seed)
    off = [rnd.random() * 20 for _ in range(boards)]

    def at(u, v, x, y):
        board = min(boards - 1, int(v * boards))
        inside = v * boards - board
        if inside < 0.07:
            return line
        ring = 0.5 + 0.5 * math.sin((inside * 9 + grain(x, y) * 5 + off[board]) * 1.7 + u * 1.5)
        return mix(dark, light, ring * 0.6 + grain(y, x) * 0.4)
    return paint(at)


def m_table(seed):
    """Old dark table wood."""
    return planks(rgba('2a1f17'), rgba('6a4f38'), rgba('15100c'), seed)


def m_table_edge(seed):
    """The table's worn rim: rubbed pale by a great many hands."""
    return rim(planks(rgba('4a3625'), rgba('9a7a58'), rgba('241a12'), seed, 1), rgba('1c140e'))


def m_oak(seed):
    return rim(planks(rgba('54422f'), rgba('9b8161'), rgba('2c2218'), seed, 2), rgba('2c2218'), 1, 0.7)


def m_brass(seed):
    big = noise(seed, 6)
    img = paint(lambda u, v, x, y: mix(rgba('5e5032'), rgba('c8b585'), 0.25 + big(x, y) * 0.4 + 0.35 * (1 - abs(u - 0.35) * 2)))
    return rim(img, rgba('3c3220'), 1, 0.6)


def m_iron(seed):
    return rim(mottled(rgba('2c2e33'), rgba('6b6f78'), seed, 4), rgba('17181b'), 1, 0.7)


def m_stone(seed):
    img = mottled(rgba('54565a'), rgba('97999d'), seed, 5, 0.35)
    d, rnd = ImageDraw.Draw(img), random.Random(seed + 1)
    for _ in range(3):
        x, y, pts = rnd.randint(0, 31), 0, []
        while y < 32:
            pts.append((x, y))
            x += rnd.randint(-4, 4)
            y += rnd.randint(3, 6)
        d.line(pts, fill=rgba('3a3b3f'))
    return img


def m_soil(seed):
    return mottled(rgba('201a16'), rgba('4f433a'), seed, 3, 0.5)


def m_rope(seed):
    """Twisted cord."""
    return paint(lambda u, v, x, y: mix(rgba('5c5140'), rgba('c0b190'), 0.5 + 0.5 * math.sin((x + y) * 0.9)))


# ------------------------------------------------------------------ paper, wax, coins

def m_parchment(seed):
    return rim(mottled(rgba('b9b3a4'), rgba('e6e1d4'), seed, 7, 0.2), rgba('8a8474'), 1, 0.6)


def m_writing(seed):
    """A page of small neat writing, one line of it blurred to gray (the clause you did not notice)."""
    img, rnd = m_parchment(seed), random.Random(seed + 4)
    d = ImageDraw.Draw(img)
    d.line([(9, 4), (22, 4)], fill=rgba('24242a'), width=1)
    for i, y in enumerate(range(8, 25, 3)):
        color = rgba('a8a498') if i == 3 else rgba('45454c')
        x = 4
        while x < 27:
            w = rnd.randint(2, 5)
            d.line([(x, y), (min(27, x + w), y)], fill=color)
            x += w + 2
    d.line([(17, 28), (26, 27)], fill=rgba('24242a'))
    return img


def m_paper_gray(seed):
    """Wrapping paper with creases."""
    img, rnd = mottled(rgba('77787c'), rgba('a3a4a8'), seed, 8, 0.15), random.Random(seed)
    d = ImageDraw.Draw(img)
    for _ in range(5):
        a, b = (rnd.randint(0, 31), rnd.randint(0, 31)), (rnd.randint(0, 31), rnd.randint(0, 31))
        d.line([a, b], fill=rgba('b8b9bd'))
        d.line([(a[0], a[1] + 1), (b[0], b[1] + 1)], fill=rgba('67686c'))
    return img


def halves(u, v, wobble=0.0):
    """-1 (black) .. 1 (white) with the soft S of a taijitu between them; about 0 is the gray in between."""
    x, y = u * 2 - 1, v * 2 - 1
    return max(-1.0, min(1.0, (x + 0.38 * math.sin(y * math.pi) + wobble) * 6))


def m_coin(seed):
    """The Broker's coin: half black, half white, gray where they meet, a struck rim."""
    big = noise(seed, 3)

    def at(u, v, x, y):
        r = math.hypot(u - 0.5, v - 0.5) * 2
        if r > 0.98:
            return 0, 0, 0, 0
        t = 0.5 + 0.5 * halves(u, v, (big(x, y) - 0.5) * 0.3)
        c = mix(rgba('16161a'), rgba('f0f0f2'), t)
        if 0.76 < r < 0.84:
            c = mix(c, rgba('808084'), 0.75)
        elif r >= 0.84:
            c = mix(c, rgba('a0a0a4'), 0.35)
        return c
    return paint(at)


def m_coin_edge(seed):
    return paint(lambda u, v, x, y: rgba('5c5d62') if x % 3 == 0 else rgba('b4b5ba'))


def m_wax(seed):
    """Gray sealing wax with the pathway's mark pressed in: two halves of a circle that do not quite meet."""
    big = noise(seed, 4)

    def at(u, v, x, y):
        r, a = math.hypot(u - 0.5, v - 0.5) * 2, math.atan2(v - 0.5, u - 0.5)
        if r > 0.86 + 0.1 * math.sin(a * 5 + seed):
            return 0, 0, 0, 0
        c = mix(rgba('4a4a50'), rgba('9a9aa2'), big(x, y) * 0.5 + 0.5 * (1 - v))
        if 0.42 < r < 0.58 and abs(math.sin(a)) > 0.3:
            c = rgba('2a2a2f')
        if abs(u - 0.5) < 0.04 and r < 0.35:
            c = rgba('d8d8de')
        return c
    return paint(at)


def m_white(seed):
    return rim(mottled(rgba('d2d3d6'), rgba('fbfbfc'), seed, 6, 0.15), rgba('a6a7ab'), 1, 0.6)


def m_black(seed):
    return rim(mottled(rgba('0b0b0e'), rgba('26262c'), seed, 6, 0.15), rgba('3c3c44'), 1, 0.6)


# ------------------------------------------------------------------ fog, shadow, ghosts, light

def m_fog(seed):
    """Gray fog, denser in the middle, gone at the edges (for whole faces)."""
    big, small = noise(seed, 8), noise(seed + 5, 3)

    def at(u, v, x, y):
        d = math.hypot(u - 0.5, v - 0.5) * 2
        a = max(0.0, 1 - d) * (0.45 + 0.75 * (big(x, y) * 0.7 + small(x, y) * 0.3))
        return mix(rgba('7e8086', 0), rgba('dcdde0', 0), big(x, y))[:3] + (int(min(1, a) * 230),)
    return paint(at)


def m_shadow(seed):
    """A body of shadow: almost black, a little see-through."""
    big = noise(seed, 5)
    return paint(lambda u, v, x, y: mix(rgba('060608', 235), rgba('24242c', 215), big(x, y)))


def m_shadow_tatter(seed):
    """Shadow that trails off downward."""
    big, rnd = noise(seed, 4), random.Random(seed)
    edge = [0.35 + 0.6 * rnd.random() for _ in range(CELL)]

    def at(u, v, x, y):
        a = 1 - v / (edge[x // 2 * 2] * 0.7 + edge[(x // 2 * 2 + 7) % CELL] * 0.3 + 0.05)
        return mix(rgba('060608'), rgba('24242c'), big(x, y))[:3] + (int(max(0.0, min(1.0, a * 2.2)) * 230),)
    return paint(at)


def m_ghost(seed):
    """A victim: pale, thin, see-through."""
    big = noise(seed, 5)
    return paint(lambda u, v, x, y: mix(rgba('9aa0a8', 120), rgba('eef1f4', 190), big(x, y) * 0.7 + 0.3 * (1 - v)))


def m_ghost_tatter(seed):
    big, rnd = noise(seed, 4), random.Random(seed)
    edge = [0.4 + 0.6 * rnd.random() for _ in range(CELL)]

    def at(u, v, x, y):
        a = max(0.0, min(1.0, (1 - v / edge[x // 3 * 3]) * 2))
        return mix(rgba('9aa0a8'), rgba('eef1f4'), big(x, y))[:3] + (int(a * 175),)
    return paint(at)


def m_ghost_face(seed):
    """Hollow eyes and an open mouth: it has something to say at last."""
    img = m_ghost(seed)
    d = ImageDraw.Draw(img)
    d.ellipse([5, 9, 13, 18], fill=rgba('1a1c22', 240))
    d.ellipse([18, 9, 26, 18], fill=rgba('1a1c22', 240))
    d.ellipse([12, 20, 19, 30], fill=rgba('1a1c22', 240))
    d.point([(9, 13), (22, 13)], fill=rgba('ffffff'))
    return img


def m_mirror(seed):
    """Gray glass: half of it answers light, half answers dark."""
    big = noise(seed, 7)

    def at(u, v, x, y):
        t = 0.5 + 0.35 * halves(u, v) + (big(x, y) - 0.5) * 0.3
        streak = 0.35 if 0 < (u + v * 0.6 - 0.62) < 0.07 or 0 < (u + v * 0.6 - 0.9) < 0.03 else 0
        return mix(rgba('4a4c54', 150), rgba('eef0f4', 190), t + streak)
    return paint(at)


def m_eye(seed):
    return mottled(rgba('e4e4e8'), rgba('ffffff'), seed, 4, 0.1)


def m_glass_red(seed):
    big = noise(seed, 4)
    return paint(lambda u, v, x, y: mix(rgba('3a0a10', 235), rgba('a02a34', 235), big(x, y) * 0.6 + (0.4 if 0.2 < u < 0.35 else 0)))


def m_glass_gray(seed):
    big = noise(seed, 4)
    return paint(lambda u, v, x, y: mix(rgba('101014', 240), rgba('8e9098', 240), big(x, y) * 0.5 + (0.5 if 0.2 < u < 0.35 else 0)))


# ------------------------------------------------------------------ thirds 2 and 3: dark iron, pale glass, threads, gloves

def m_dark_iron(seed):
    """Black iron with worn pale edges and a few scratches."""
    img, rnd = mottled(rgba('17181c'), rgba('454850'), seed, 4, 0.3), random.Random(seed + 2)
    d = ImageDraw.Draw(img)
    for _ in range(4):
        x, y, n = rnd.randint(0, 28), rnd.randint(0, 28), rnd.randint(2, 5)
        d.line([(x, y), (x + n, y - n)], fill=rgba('70747e'))
    return rim(img, rgba('767a84'), 1, 0.45)


def m_glass_pale(seed):
    """Pale smoky glass: brighter toward its rim, a slanting streak of light."""
    big = noise(seed, 7)

    def at(u, v, x, y):
        edge = max(abs(u - .5), abs(v - .5)) * 2
        streak = .4 if 0 < (u + v * .7 - .55) < .1 or 0 < (u + v * .7 - 1.05) < .05 else 0
        c = mix(rgba('8d9099'), rgba('f4f5f8'), big(x, y) * .5 + edge ** 4 * .4 + streak)
        return c[:3] + (int(135 + 95 * edge ** 3 + streak * 70),)
    return paint(at)


def twisted(dark, light, seed):
    big = noise(seed, 5)
    return paint(lambda u, v, x, y: mix(dark, light, .5 + .4 * math.sin((x + y) * 1.05) + (big(x, y) - .5) * .4))


def m_thread_black(seed):
    return twisted(rgba('050507'), rgba('34343c'), seed)


def m_thread_white(seed):
    return twisted(rgba('b9bac0'), rgba('ffffff'), seed)


def m_thread_gray(seed):
    """Where a black thread and a white one cross: neither."""
    return twisted(rgba('66686f'), rgba('b4b5bb'), seed)


def m_glove(seed):
    """Fine gray leather."""
    return mottled(rgba('6b6d74'), rgba('9b9da4'), seed, 5, .25)


def m_glove_seam(seed):
    return paint(lambda u, v, x, y: rgba('d3d4d9') if (x + y) % 4 < 2 else rgba('4a4b52'))


def m_leather(seed):
    img, rnd = mottled(rgba('33271f'), rgba('6f5642'), seed, 6, .3), random.Random(seed)
    d = ImageDraw.Draw(img)
    for _ in range(6):
        x, y = rnd.randint(0, 31), rnd.randint(0, 31)
        d.line([(x, y), (x + rnd.randint(-3, 3), y + rnd.randint(3, 8))], fill=rgba('241a14'))
    return img


def m_gold(seed):
    """Money, the only gold there is."""
    big = noise(seed, 5)
    return rim(paint(lambda u, v, x, y: mix(rgba('8a6420'), rgba('ecc868'), .3 + big(x, y) * .3 + .5 * (1 - abs(u - .35) * 2))), rgba('6a4a14'), 1, .5)


def m_stone_pale(seed):
    """Smooth pale stone with fine veins."""
    img, rnd = mottled(rgba('a3a5ab'), rgba('dddee2'), seed, 6, .18), random.Random(seed + 1)
    d = ImageDraw.Draw(img)
    for _ in range(3):
        x, y, pts = rnd.randint(0, 31), 0, []
        while y < 34:
            pts.append((x, y))
            x += rnd.randint(-3, 3)
            y += rnd.randint(2, 5)
        d.line(pts, fill=rgba('8a8c93'))
    return rim(img, rgba('74767d'), 1, .5)


def m_stone_smooth(seed):
    """Dressed gray stone without a joint in it."""
    return mottled(rgba('94969d'), rgba('bfc0c6'), seed, 8, .12)


def m_stone_dark(seed):
    return rim(mottled(rgba('2c2d33'), rgba('55575f'), seed, 5, .3), rgba('17181c'), 1, .6)


def m_dark_wood(seed):
    """The table where the light no longer reaches it."""
    return planks(rgba('08080a'), rgba('1c1916'), rgba('030304'), seed)


def m_streak(seed):
    """Speed: gray lines that start sharp at the top and fade away downward."""
    rnd = random.Random(seed)
    lines = [(rnd.random() * .5 + .5, rnd.random()) if rnd.random() < .6 else (0, 0) for _ in range(CELL)]
    return paint(lambda u, v, x, y: mix(rgba('70727a'), rgba('e6e7ea'), lines[x][1])[:3]
                 + (int(max(0., 1 - v / max(.05, lines[x][0])) * min(1., v * 8 + .3) * 225),))


def m_streak_r(seed):
    """The same the other way up (for the undersides)."""
    return m_streak(seed).transpose(Image.Transpose.FLIP_TOP_BOTTOM)


def m_fog_rise(seed):
    """Fog that stands on its lower edge and frays away upward."""
    big, rnd = noise(seed, 5), random.Random(seed)
    top = [rnd.random() for _ in range(CELL // 4 + 2)]

    def at(u, v, x, y):
        i, f = int(x / 4), x / 4 % 1
        t = top[i] + (top[i + 1] - top[i]) * f * f * (3 - 2 * f)
        a = max(0., min(1., (v - t * .7) * 1.8)) * min(1., (1 - abs(u - .5) * 2) * 3) * (.45 + big(x, y) * .6) * min(1., (1 - v) * 5)
        return mix(rgba('85878e'), rgba('e4e5e8'), big(x, y))[:3] + (int(min(1., a) * 215),)
    return paint(at)


MATERIALS = {name[2:]: fn for name, fn in list(globals().items()) if name.startswith('m_') and callable(fn)}


def atlas(names, seed=1):
    """An atlas with the named materials, in order, one per cell: (image, {name: (cx, cy)})."""
    rows = max(1, (len(names) + GRID - 1) // GRID)
    img = Image.new('RGBA', (CELL * GRID, CELL * rows), (0, 0, 0, 0))
    cells = {}
    for i, name in enumerate(names):
        cells[name] = (i % GRID, i // GRID)
        img.paste(MATERIALS[name](seed * 31 + i), (i % GRID * CELL, i // GRID * CELL))
    return img, cells
