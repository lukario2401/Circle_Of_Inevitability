"""Procedural material cells for the Eternal Aeon (Circle of Inevitability) model atlases.

Same layout as ../pale_emperor/textures.py: every model texture is an atlas of 4-wide rows of cells, 32x32 texture
pixels each (one cell = 16 model pixels at 2 texture pixels per model pixel). A cube face samples the part of its
material's cell that matches its size; a face listed in a cube's 'full' (or given another material through
faces={...}) shows its whole cell, stretched (a face, a page, a symbol).

The palette (docs/pathways/angel_of_redemption/ANGEL_OF_REDEMPTION.md, "In code"): slate ash 8C93A8 (the pathway color), thorn
black 1A161F, gray amber A8916B, and tulip crimson C2324B for every Destined Fate. The black thorn sigil is the
recurring picture. The Mythical Creature Form is silvery-black.

To add a material: a function m_<name>(seed) returning a 32x32 RGBA image, then use '<name>' in a model's material list.
"""
import math
import random

from PIL import Image, ImageDraw

CELL = 32
GRID = 4
SIZE = CELL * GRID


def rgba(hexstr, a=255):
    hexstr = hexstr.lstrip('#')
    return (int(hexstr[0:2], 16), int(hexstr[2:4], 16), int(hexstr[4:6], 16), a)


def mix(c1, c2, t):
    t = max(0.0, min(1.0, t))
    return tuple(int(round(c1[i] + (c2[i] - c1[i]) * t)) for i in range(4))


def value_noise(seed, scale):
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


def noise_fill(img, dark, light, seed, scale=4, fine=0.25):
    big = value_noise(seed, scale)
    rnd = random.Random(seed * 7 + 1)
    for y in range(CELL):
        for x in range(CELL):
            t = big(x, y) * (1 - fine) + rnd.random() * fine
            img.putpixel((x, y), mix(dark, light, t))


def new():
    return Image.new('RGBA', (CELL, CELL), (0, 0, 0, 0))


def vertical_glow(img, dark, light, core_width=0.25):
    """Brightest along the middle column, darker toward both sides."""
    for y in range(CELL):
        for x in range(CELL):
            d = abs((x + 0.5) / CELL - 0.5) * 2
            t = max(0.0, 1 - d / (1 - core_width)) if d > core_width else 1.0
            img.putpixel((x, y), mix(dark, light, t))


def radial(img, inner, outer, power=1.0):
    for y in range(CELL):
        for x in range(CELL):
            d = math.hypot((x + 0.5) / CELL - 0.5, (y + 0.5) / CELL - 0.5) / 0.7071
            img.putpixel((x, y), mix(inner, outer, d ** power))


def soft_rim(img, color, width=3):
    px = img.load()
    for y in range(CELL):
        for x in range(CELL):
            e = min(x, y, CELL - 1 - x, CELL - 1 - y)
            if e < width:
                px[x, y] = mix(px[x, y], color, (1 - e / width) * 0.8)


def speckle(img, colors, seed, count):
    rnd = random.Random(seed)
    px = img.load()
    for _ in range(count):
        px[rnd.randrange(CELL), rnd.randrange(CELL)] = colors[rnd.randrange(len(colors))]


def cracks(img, color, seed, count=4, length=12):
    """Thin branching cracks."""
    rnd = random.Random(seed)
    d = ImageDraw.Draw(img)
    for _ in range(count):
        x, y = rnd.uniform(0, CELL), rnd.uniform(0, CELL)
        a = rnd.uniform(0, math.tau)
        for _ in range(4):
            nx, ny = x + math.cos(a) * length / 4, y + math.sin(a) * length / 4
            d.line([(x, y), (nx, ny)], fill=color)
            x, y, a = nx, ny, a + rnd.uniform(-0.8, 0.8)


def streaks(img, color, seed, count=8, length=10, vertical=True):
    rnd = random.Random(seed)
    d = ImageDraw.Draw(img)
    for _ in range(count):
        x, y = rnd.uniform(0, CELL), rnd.uniform(-4, CELL)
        if vertical:
            d.line([(x, y), (x + rnd.uniform(-1, 1), y + length * rnd.uniform(0.5, 1.2))], fill=color)
        else:
            d.line([(x, y), (x + length * rnd.uniform(0.5, 1.2), y + rnd.uniform(-1, 1))], fill=color)


def face_rect(img, x0, y0, x1, y1, fill):
    ImageDraw.Draw(img).rectangle([x0, y0, x1, y1], fill=fill)


# =====================================================================================================


def thorn_strokes(img, color, seed, count=5):
    """Short black thorns: little hooked spikes scattered over a cell."""
    rnd = random.Random(seed)
    d = ImageDraw.Draw(img)
    for _ in range(count):
        x, y = rnd.uniform(3, CELL - 3), rnd.uniform(3, CELL - 3)
        a = rnd.uniform(0, math.tau)
        d.line([(x, y), (x + math.cos(a) * 4, y + math.sin(a) * 4)], fill=color, width=1)
        d.line([(x + math.cos(a) * 4, y + math.sin(a) * 4), (x + math.cos(a + 0.7) * 5.5, y + math.sin(a + 0.7) * 5.5)],
               fill=color)


def glyph_rows(img, color, seed, rows=6, margin=3):
    """Rows of small angular letters: the Mystical Language of Fate (the enchanting table's look)."""
    rnd = random.Random(seed)
    px = img.load()
    for r in range(rows):
        y = margin + r * (CELL - 2 * margin) // rows
        x = margin
        while x < CELL - margin - 2:
            w = rnd.choice((2, 3))
            shape = rnd.randrange(6)
            for i in range(w):
                for j in range(3):
                    if (shape + i * 3 + j) % 3 != 1 and rnd.random() < 0.75:
                        px[x + i, y + j] = color
            x += w + 1
            if rnd.random() < 0.15:
                x += 2


# =====================================================================================================
# The thorn sigil, the Circle and the Destined Fate
# =====================================================================================================

def m_thorn(seed):
    """Black thorn wood: near-black with a violet cast, fine lighter grain along its length."""
    img = new()
    noise_fill(img, rgba('120e16'), rgba('2c2433'), seed, 3, 0.3)
    streaks(img, rgba('3e3448'), seed, 6, 14)
    return img


def m_thorn_tip(seed):
    """A thorn's point: black running to a dull crimson."""
    img = new()
    for y in range(CELL):
        for x in range(CELL):
            img.putpixel((x, y), mix(rgba('1a161f'), rgba('7a1a2c'), y / CELL))
    return img


def m_crimson(seed):
    """Tulip crimson, glowing a little: every Destined Fate wears it."""
    img = new()
    big = value_noise(seed, 5)
    for y in range(CELL):
        for x in range(CELL):
            img.putpixel((x, y), mix(rgba('8a1830'), rgba('ff5a74'), big(x, y) * 0.6 + (1 - y / CELL) * 0.3))
    return img


def m_slate(seed):
    """Slate ash: the pathway's grey-blue, soft and dusty."""
    img = new()
    noise_fill(img, rgba('6c7288'), rgba('a8aec0'), seed, 4, 0.3)
    return img


def m_slate_glow(seed):
    """Slate light: the Circle's pale glow, see-through at its edges."""
    img = new()
    vertical_glow(img, rgba('8c93a8', 110), rgba('eef0ff', 230), 0.25)
    return img


def m_amber(seed):
    """Gray amber: cloudy resin, grey-gold, a darker fleck caught in it."""
    img = new()
    radial(img, rgba('d8c49a', 235), rgba('6e5e40', 235), 1.3)
    speckle(img, [rgba('3a3024'), rgba('f2e6c4')], seed, 18)
    return img


# =====================================================================================================
# Ritual things: tulips, twine, hides, the contract book and the ledger
# =====================================================================================================

def m_tulip(seed):
    """A tulip's petals: crimson, darker at the base, pale streaks up the middle."""
    img = new()
    for y in range(CELL):
        for x in range(CELL):
            d = abs((x + 0.5) / CELL - 0.5) * 2
            img.putpixel((x, y), mix(rgba('ff6a80'), rgba('6a0e1e'), y / CELL * 0.7 + d * 0.3))
    streaks(img, rgba('ffb0bc', 160), seed, 4, 14)
    return img


def m_stem(seed):
    img = new()
    vertical_glow(img, rgba('2e5a26'), rgba('6aa04a'), 0.2)
    return img


def m_twine(seed):
    img = new()
    noise_fill(img, rgba('6e5634'), rgba('b0915e'), seed, 2, 0.5)
    for y in range(0, CELL, 4):
        ImageDraw.Draw(img).line([(0, y), (CELL, y + 3)], fill=rgba('4a3a22'))
    return img


def m_hide(seed):
    """A tanned hide: patchy brown leather, a pale stitched edge."""
    img = new()
    noise_fill(img, rgba('6a4428'), rgba('a8774a'), seed, 5, 0.25)
    soft_rim(img, rgba('d8c09a'), 2)
    return img


def m_leather(seed):
    """The contract book's cover: dark slate leather with the thorn sigil pressed in."""
    img = new()
    noise_fill(img, rgba('22202c'), rgba('3c3a4c'), seed, 4, 0.3)
    soft_rim(img, rgba('8c93a8'), 2)
    d = ImageDraw.Draw(img)
    d.ellipse([9, 9, 23, 23], outline=rgba('a8916b'), width=1)
    d.line([(16, 8), (16, 24)], fill=rgba('a8916b'))
    for k in range(6):
        a = math.tau * k / 6
        d.line([(16 + math.cos(a) * 3, 16 + math.sin(a) * 3), (16 + math.cos(a + 0.5) * 7, 16 + math.sin(a + 0.5) * 7)],
               fill=rgba('a8916b'))
    return img


def m_page(seed):
    """A contract's page: old paper with the Mystical Language of Fate in slate ink."""
    img = new()
    noise_fill(img, rgba('d8ccb0'), rgba('f2ead6'), seed, 6, 0.15)
    glyph_rows(img, rgba('4a4e66'), seed)
    return img


def m_page_blood(seed):
    """A page of the Sufferings ledger: paper written in dried red, a stain in the corner."""
    img = new()
    noise_fill(img, rgba('d4c4a8'), rgba('eee2ca'), seed, 6, 0.15)
    glyph_rows(img, rgba('7a1a22'), seed + 3)
    ImageDraw.Draw(img).ellipse([20, 22, 30, 31], fill=rgba('8a2a28', 120))
    return img


def m_ledger_cover(seed):
    """The ledger's cover: oxblood leather, black clasp corners."""
    img = new()
    noise_fill(img, rgba('3a1016'), rgba('5e1c24'), seed, 4, 0.3)
    soft_rim(img, rgba('1a161f'), 3)
    return img


def m_gold(seed):
    img = new()
    vertical_glow(img, rgba('8a6a2a'), rgba('f8e08a'), 0.2)
    return img


def m_quill(seed):
    """A quill's vane: off-white, a dark rachis down the middle."""
    img = new()
    vertical_glow(img, rgba('c8c4bc'), rgba('ffffff'), 0.5)
    ImageDraw.Draw(img).line([(16, 0), (16, CELL)], fill=rgba('3a3440'), width=2)
    return img


def m_bronze(seed):
    """A bell's bronze: dull gold, green at the edges."""
    img = new()
    noise_fill(img, rgba('6a5428'), rgba('c8a45a'), seed, 4, 0.3)
    soft_rim(img, rgba('4e7a5e'), 3)
    return img


# =====================================================================================================
# Spirits, past selves and light
# =====================================================================================================

def m_spirit(seed):
    """A danced spirit: see-through slate-blue mist, brighter in the middle."""
    img = new()
    big = value_noise(seed, 6)
    for y in range(CELL):
        for x in range(CELL):
            d = abs((x + 0.5) / CELL - 0.5) * 2
            img.putpixel((x, y), mix(rgba('5a6488', 90), rgba('dce2ff', 200), (1 - d) * 0.6 + big(x, y) * 0.4))
    streaks(img, rgba('ffffff', 120), seed, 4, 12)
    return img


def m_spirit_face(seed):
    """A spirit's face: two pale eye-slits and an open mouth in the mist."""
    img = m_spirit(seed)
    d = ImageDraw.Draw(img)
    d.rectangle([8, 12, 12, 14], fill=rgba('ffffff', 240))
    d.rectangle([20, 12, 24, 14], fill=rgba('ffffff', 240))
    d.ellipse([13, 20, 19, 27], fill=rgba('1a161f', 200))
    return img


def m_sepia(seed):
    """A past self: faded sepia, see-through, the grain of an old photograph."""
    img = new()
    noise_fill(img, rgba('6e5640', 120), rgba('d8c0a0', 190), seed, 3, 0.5)
    return img


def m_sepia_face(seed):
    img = m_sepia(seed)
    d = ImageDraw.Draw(img)
    d.rectangle([8, 12, 12, 15], fill=rgba('3a2a1c', 220))
    d.rectangle([20, 12, 24, 15], fill=rgba('3a2a1c', 220))
    d.line([(12, 23), (20, 23)], fill=rgba('3a2a1c', 200), width=2)
    return img


def m_holy(seed):
    """Holy light: white-gold, brightest in the middle, nearly gone at the sides."""
    img = new()
    vertical_glow(img, rgba('f8e8b0', 40), rgba('fffbea', 230), 0.15)
    return img


def m_river(seed):
    """The River of Fate: a ribbon of flowing pale light, slate and crimson threads in it."""
    img = new()
    for y in range(CELL):
        for x in range(CELL):
            w = math.sin((x + y * 0.4) / CELL * math.tau * 2) * 0.5 + 0.5
            img.putpixel((x, y), mix(rgba('8c93a8', 120), rgba('f0f2ff', 220), w))
    d = ImageDraw.Draw(img)
    for k in range(3):
        y0 = 6 + k * 10
        d.line([(x, y0 + math.sin(x / 4 + k) * 2) for x in range(CELL)], fill=rgba('c2324b', 200))
    return img


# =====================================================================================================
# Fate Fragments: one crystal colour per kind
# =====================================================================================================

def _crystal(seed, dark, light):
    img = new()
    for y in range(CELL):
        for x in range(CELL):
            t = 1 - abs((x + 0.5) / CELL - 0.5) * 2
            img.putpixel((x, y), mix(rgba(dark, 220), rgba(light, 240), t * 0.8 + (1 - y / CELL) * 0.2))
    d = ImageDraw.Draw(img)
    d.line([(6, 0), (14, CELL)], fill=rgba('ffffff', 150))
    d.line([(22, 0), (26, CELL)], fill=rgba('ffffff', 90))
    return img


def m_frag_fortune(seed):
    return _crystal(seed, '8a6a1a', 'ffe68a')


def m_frag_misfortune(seed):
    img = _crystal(seed, '3a1a1a', 'a85a50')
    cracks(img, rgba('120808'), seed, 3, 14)
    return img


def m_frag_youth(seed):
    return _crystal(seed, '2a6a3a', 'b8f0a0')


def m_frag_flight(seed):
    return _crystal(seed, '6a88b0', 'f4faff')


def m_frag_vigor(seed):
    return _crystal(seed, '6a0e1a', 'ff7a6a')


def m_frag_death(seed):
    img = _crystal(seed, '08060a', '4a4054')
    thorn_strokes(img, rgba('c2324b'), seed, 3)
    return img


# =====================================================================================================
# The Mythical Creature Form: silvery-black skin, its faces
# =====================================================================================================

def m_aeon_skin(seed):
    """Silvery-black skin: black with a cold silver sheen in bands."""
    img = new()
    big = value_noise(seed, 5)
    for y in range(CELL):
        for x in range(CELL):
            sheen = math.sin((x * 0.6 + y) / CELL * math.tau) * 0.5 + 0.5
            img.putpixel((x, y), mix(rgba('121218'), rgba('9aa0b4'), sheen * 0.45 + big(x, y) * 0.25))
    return img


def m_aeon_silver(seed):
    """The bright silver of the giant's edges and knuckles."""
    img = new()
    vertical_glow(img, rgba('5a6070'), rgba('e8ecf6'), 0.3)
    return img


def m_aeon_unfinished(seed):
    """The incomplete form's smoking outline: silver-black breaking into see-through smoke."""
    img = new()
    big = value_noise(seed, 4)
    for y in range(CELL):
        for x in range(CELL):
            n = big(x, y)
            a = int(255 * max(0.0, min(1.0, (n - 0.3) * 2.2)))
            img.putpixel((x, y), mix(rgba('1a1a22', a), rgba('aab0c4', a), n))
    return img


def _face(seed, mouth, brow, eyes_col='e8ecf6'):
    img = m_aeon_skin(seed)
    d = ImageDraw.Draw(img)
    ec = rgba(eyes_col)
    if brow == 'rage':
        d.line([(6, 9), (13, 13)], fill=rgba('e8ecf6'), width=2)
        d.line([(26, 9), (19, 13)], fill=rgba('e8ecf6'), width=2)
    elif brow == 'sad':
        d.line([(6, 13), (13, 9)], fill=rgba('e8ecf6'), width=2)
        d.line([(26, 13), (19, 9)], fill=rgba('e8ecf6'), width=2)
    elif brow == 'calm':
        d.arc([6, 8, 14, 14], 200, 340, fill=rgba('e8ecf6'))
        d.arc([18, 8, 26, 14], 200, 340, fill=rgba('e8ecf6'))
    if brow != 'blank':
        d.rectangle([8, 14, 12, 16], fill=ec)
        d.rectangle([20, 14, 24, 16], fill=ec)
    if mouth == 'snarl':
        d.rectangle([9, 22, 23, 26], fill=rgba('08080a'))
        for x in range(10, 23, 3):
            d.polygon([(x, 22), (x + 2, 22), (x + 1, 25)], fill=rgba('e8ecf6'))
    elif mouth == 'flat':
        d.line([(10, 24), (22, 24)], fill=rgba('e8ecf6'), width=1)
    elif mouth == 'smile':
        d.arc([10, 18, 22, 26], 20, 160, fill=rgba('e8ecf6'), width=1)
    return img


def m_face_malice(seed):
    """The Past head: malice and rage, teeth bared, crimson eyes."""
    return _face(seed, 'snarl', 'rage', 'c2324b')


def m_face_sorrow(seed):
    """The Present head: sorrowful numbness."""
    return _face(seed, 'flat', 'sad')


def m_face_serene(seed):
    """The Future head: compassionate serenity, gold eyes."""
    return _face(seed, 'smile', 'calm', 'f8e08a')


def m_face_blank(seed):
    """The unfinished face of the incomplete form: smooth, no features but a faint seam."""
    img = m_aeon_skin(seed)
    ImageDraw.Draw(img).line([(16, 4), (16, 28)], fill=rgba('5a6070'))
    return img


def m_face_many_eyes(seed):
    """A strange head: many small silver eyes in rows, no mouth."""
    img = m_aeon_skin(seed)
    d = ImageDraw.Draw(img)
    for (x, y) in ((8, 8), (16, 6), (24, 8), (6, 15), (13, 14), (20, 14), (27, 15), (10, 22), (18, 22), (25, 21)):
        d.ellipse([x - 2, y - 1, x + 2, y + 1], fill=rgba('e8ecf6'))
        d.point((x, y), fill=rgba('1a161f'))
    return img


def m_face_beast(seed):
    """A strange head: a long jaw with a vertical mouth, one crimson eye."""
    img = m_aeon_skin(seed)
    d = ImageDraw.Draw(img)
    d.ellipse([12, 6, 20, 13], fill=rgba('c2324b'))
    d.rectangle([14, 16, 18, 30], fill=rgba('08080a'))
    for y in range(17, 30, 3):
        d.line([(13, y), (19, y)], fill=rgba('e8ecf6'))
    return img


MATERIALS = {name[2:]: fn for name, fn in list(globals().items()) if name.startswith('m_') and callable(fn)}


def atlas(names, seed=1):
    """An atlas with the named materials, in order, one per cell. Returns (image, {name: (cx, cy)})."""
    if len(names) > GRID * GRID:
        raise ValueError('too many materials')
    rows = (len(names) + GRID - 1) // GRID
    img = Image.new('RGBA', (SIZE, CELL * rows), (0, 0, 0, 0))
    cells = {}
    for i, name in enumerate(names):
        cx, cy = i % GRID, i // GRID
        img.paste(MATERIALS[name](seed * 31 + i), (cx * CELL, cy * CELL))
        cells[name] = (cx, cy)
    return img, cells
