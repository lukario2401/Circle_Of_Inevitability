"""Procedural material cells for the Pale Emperor (Death pathway) model atlases.

Same layout as tools/model_gen/observer/textures.py and ../star_dragon/textures.py: every model texture is an atlas of
4-wide rows of cells, 32x32 texture pixels each (one cell = 16 model pixels at 2 texture pixels per model pixel). A cube
face samples the part of its material's cell that matches its size, so the texel density stays even; a face listed in a
cube's 'full' (or given another material through faces={...}) shows its whole cell, stretched (a face, a feather, an
eye).

The palette (docs/pathways/pale_emperor/PALE_EMPEROR.md, "Theme"): bone ivory (E8E4D0), dark green scales (2F5D3A),
pale yellow oil (D9CF7A), black, and the pale-white flame (F2F6EE with a green rim). Pathway color C9D8C5. Spirits are
pale and see-through, the Underworld is black stone, bone and raw flesh, the Styx is black-green water.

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
# Spirits: ghost hands, the Illusory Eye, the pale girl, the lake's figures, the Spirit Body
# =====================================================================================================

def m_ghost_flesh(seed):
    """A spirit's hand or body: pale grey-white, see-through, brighter in the middle, a cold blue tinge."""
    img = new()
    big = value_noise(seed, 6)
    for y in range(CELL):
        for x in range(CELL):
            d = abs((x + 0.5) / CELL - 0.5) * 2
            n = big(x, y)
            c = mix(rgba('b8c8cc', 120), rgba('f4fbf8', 200), (1 - d) * 0.7 + n * 0.3)
            img.putpixel((x, y), c)
    streaks(img, rgba('ffffff', 150), seed, 5, 12)
    return img


def m_ghost_edge(seed):
    """A spirit's rim and nails: bright, nearly white with a pale-green cast."""
    img = new()
    vertical_glow(img, rgba('a8d8c0', 180), rgba('ffffff', 255), 0.3)
    return img


def m_eye_white(seed):
    """The Illusory Eye's ghastly-pale white: translucent, a net of grey-red veins creeping in from the edge."""
    img = new()
    big = value_noise(seed, 5)
    for y in range(CELL):
        for x in range(CELL):
            img.putpixel((x, y), mix(rgba('e8ece6', 150), rgba('fbfffb', 215), big(x, y)))
    rnd = random.Random(seed)
    d = ImageDraw.Draw(img)
    for _ in range(7):                                                       # veins
        x, y = rnd.choice([(0, rnd.uniform(0, CELL)), (CELL, rnd.uniform(0, CELL)), (rnd.uniform(0, CELL), 0),
                           (rnd.uniform(0, CELL), CELL)])
        a = math.atan2(16 - y, 16 - x) + rnd.uniform(-0.5, 0.5)
        for _ in range(5):
            nx, ny = x + math.cos(a) * 3, y + math.sin(a) * 3
            d.line([(x, y), (nx, ny)], fill=rgba('a86a6a', 150))
            x, y, a = nx, ny, a + rnd.uniform(-0.7, 0.7)
    return img


def m_eye_iris(seed):
    """The eye's iris seen whole: a grey-green ring, a pupil black as the Underworld, a cold glint."""
    img = new()
    noise_fill(img, rgba('dfe6e0', 170), rgba('f6fbf6', 210), seed, 5, 0.2)
    d = ImageDraw.Draw(img)
    d.ellipse([3, 3, 28, 28], fill=rgba('5a7066'))
    for k in range(24):                                                      # the iris' streaks
        a = math.tau * k / 24
        d.line([(15.5 + math.cos(a) * 6, 15.5 + math.sin(a) * 6), (15.5 + math.cos(a) * 12, 15.5 + math.sin(a) * 12)],
               fill=rgba('8aa898') if k % 2 else rgba('3a5048'))
    d.ellipse([3, 3, 28, 28], outline=rgba('1a2420'), width=1)
    d.ellipse([10, 10, 21, 21], fill=rgba('020404'))
    d.ellipse([11, 11, 14, 14], fill=rgba('f2f6ee'))
    return img


def m_eye_lid(seed):
    """The eye's thin lids: grey, nearly see-through skin."""
    img = new()
    noise_fill(img, rgba('8a948e', 150), rgba('b8c4bc', 190), seed, 4, 0.3)
    return img


def m_girl_skin(seed):
    """The pale girl's skin: chalk white, a little blue in the shadows, faintly see-through."""
    img = new()
    noise_fill(img, rgba('d8e0e4', 200), rgba('f8fafa', 230), seed, 6, 0.15)
    return img


def m_girl_face(seed):
    """Her face (shows its whole cell): chalk white, long black hair framing it, hollow dark eyes, jet-black lips."""
    img = m_girl_skin(seed)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 31, 5], fill=rgba('060606', 240))                     # fringe
    d.rectangle([0, 0, 4, 31], fill=rgba('060606', 240))                     # hair at the sides
    d.rectangle([27, 0, 31, 31], fill=rgba('060606', 240))
    d.polygon([(4, 6), (10, 6), (4, 12)], fill=rgba('060606', 240))
    d.polygon([(27, 6), (21, 6), (27, 12)], fill=rgba('060606', 240))
    for x in (9, 18):                                                        # hollow eyes, a faint glint
        d.ellipse([x, 11, x + 5, 16], fill=rgba('161a1e'))
        d.point((x + 2, 13), fill=rgba('c8f0e0'))
    d.line([(9, 18), (13, 19)], fill=rgba('a8b0b8', 160))                    # shadows under the eyes
    d.line([(18, 19), (22, 18)], fill=rgba('a8b0b8', 160))
    d.rectangle([12, 24, 19, 26], fill=rgba('000000'))                       # jet-black lips
    d.point((15, 25), fill=rgba('202020'))
    return img


def m_girl_hair(seed):
    """Long jet-black hair falling straight, a dull grey sheen."""
    img = new()
    noise_fill(img, rgba('040404', 245), rgba('141414', 250), seed, 3, 0.2)
    streaks(img, rgba('3a3e44', 220), seed, 10, 14)
    return img


def m_girl_dress(seed):
    """A faded burial dress: grey-white, torn at the hem, thin enough to see through."""
    img = new()
    noise_fill(img, rgba('a8b0b0', 170), rgba('e0e6e4', 210), seed, 5, 0.2)
    streaks(img, rgba('8a9494', 160), seed, 6, 16)
    px = img.load()
    rnd = random.Random(seed)
    for x in range(CELL):                                                    # ragged hem
        for y in range(CELL - rnd.randint(0, 4), CELL):
            px[x, y] = (0, 0, 0, 0)
    return img


def m_lake_mist(seed):
    """The lake's figures: shimmering mist of pale blue light, bright threads running down."""
    img = new()
    vertical_glow(img, rgba('8ab8d8', 70), rgba('e8f8ff', 170), 0.25)
    streaks(img, rgba('ffffff', 200), seed, 7, 14)
    speckle(img, [rgba('ffffff', 230)], seed + 1, 10)
    return img


def m_lake_face(seed):
    """A lake figure's face (whole cell): a serene pale face, closed eyes, light hair."""
    img = m_lake_mist(seed)
    d = ImageDraw.Draw(img)
    d.ellipse([7, 4, 24, 28], fill=rgba('e8f6ff', 200))
    d.arc([10, 12, 15, 16], 20, 160, fill=rgba('5a7a9a', 220))               # closed eyes
    d.arc([17, 12, 22, 16], 20, 160, fill=rgba('5a7a9a', 220))
    d.line([(14, 22), (18, 22)], fill=rgba('8aa0c0', 200))
    d.rectangle([4, 0, 27, 4], fill=rgba('d8ecff', 200))
    return img


def m_spirit_outline(seed):
    """The Spirit Body: nothing in the middle, a bright pale-green line round the edge, flickering a little."""
    img = new()
    px = img.load()
    rnd = random.Random(seed)
    for y in range(CELL):
        for x in range(CELL):
            e = min(x, y, CELL - 1 - x, CELL - 1 - y)
            if e < 2:
                px[x, y] = rgba('e8fff0', 240 if e == 0 else 150)
            elif rnd.random() < 0.05:
                px[x, y] = rgba('c9d8c5', 60)
            else:
                px[x, y] = rgba('c9d8c5', 18)
    return img


# =====================================================================================================
# Stone hands (Earth Spirit), the Ferryman's two hands
# =====================================================================================================

def m_stone(seed):
    """Weathered grey stone with lichen and cracks."""
    img = new()
    noise_fill(img, rgba('5a5a54'), rgba('9a988c'), seed, 4, 0.3)
    cracks(img, rgba('2e2c28'), seed, 3, 14)
    speckle(img, [rgba('7a8a4a'), rgba('a8b06a')], seed + 2, 10)
    return img


def m_stone_dark(seed):
    """The stone's knuckles and fingertips: worn darker and smoother."""
    img = new()
    noise_fill(img, rgba('3a3a36'), rgba('6a6a62'), seed, 3, 0.2)
    return img


def m_mud(seed):
    """Wet swamp mud dripping off the hands."""
    img = new()
    noise_fill(img, rgba('2a2416'), rgba('5a4a2a'), seed, 4, 0.3)
    speckle(img, [rgba('8a7a4a'), rgba('1a160c')], seed, 16)
    return img


def m_death_hand(seed):
    """The Ferryman's left hand: grey-black dead skin drawn tight over bone, darkest at the fingertips."""
    img = new()
    noise_fill(img, rgba('1e2220'), rgba('4a524c'), seed, 4, 0.25)
    streaks(img, rgba('8a9a90', 120), seed, 5, 10)
    return img


def m_death_nail(seed):
    """Its nails and knuckle bones: pale bone with a green rim."""
    img = new()
    vertical_glow(img, rgba('7a9a80'), rgba('e8e4d0'), 0.3)
    return img


def m_life_hand(seed):
    """The Ferryman's right hand: warm ivory light, bright in the palm."""
    img = new()
    vertical_glow(img, rgba('d8d0a8', 210), rgba('fffcf0', 240), 0.2)
    speckle(img, [rgba('ffffff')], seed, 10)
    return img


def m_life_nail(seed):
    """Its fingertips: pale gold light."""
    img = new()
    radial(img, rgba('ffffff'), rgba('e8d888'), 0.8)
    return img


# =====================================================================================================
# Frost Shadow: the frost spirit, its armor of ice, its scythe
# =====================================================================================================

def m_ice(seed):
    """Pale blue ice, see-through, white cracks."""
    img = new()
    noise_fill(img, rgba('8ac0e0', 170), rgba('d8f0ff', 210), seed, 5, 0.2)
    cracks(img, rgba('ffffff', 230), seed, 4, 12)
    soft_rim(img, rgba('ffffff', 230), 2)
    return img


def m_ice_deep(seed):
    """Deep ice at the heart of the armor and the scythe: darker blue, still glassy."""
    img = new()
    noise_fill(img, rgba('2a5a8a', 210), rgba('5a9ac8', 230), seed, 4, 0.2)
    cracks(img, rgba('a8d8ff', 220), seed, 3, 10)
    return img


def m_rime(seed):
    """White rime, feathery frost."""
    img = new()
    noise_fill(img, rgba('d0e4f0'), rgba('ffffff'), seed, 3, 0.4)
    speckle(img, [rgba('a8c8e0')], seed, 20)
    return img


def m_frost_veil(seed):
    """The frost spirit's veil: misty pale blue cloth, see-through, threads of rime hanging down."""
    img = new()
    vertical_glow(img, rgba('8ab0d0', 80), rgba('e0f0ff', 160), 0.3)
    streaks(img, rgba('ffffff', 170), seed, 8, 16)
    px = img.load()
    rnd = random.Random(seed)
    for x in range(CELL):
        for y in range(CELL - rnd.randint(0, 6), CELL):
            px[x, y] = (0, 0, 0, 0)
    return img


def m_frost_face(seed):
    """The frost spirit's face (whole cell): a hood of mist round a dark hollow with two cold blue eyes."""
    img = m_frost_veil(seed)
    d = ImageDraw.Draw(img)
    d.ellipse([6, 6, 25, 28], fill=rgba('0c1a2a', 220))
    d.ellipse([10, 13, 14, 16], fill=rgba('d8f8ff'))
    d.ellipse([17, 13, 21, 16], fill=rgba('d8f8ff'))
    d.line([(12, 23), (19, 23)], fill=rgba('5a8ab0', 200))
    return img


def m_haft(seed):
    """The scythe's haft: frozen black wood wound with rime."""
    img = new()
    noise_fill(img, rgba('1a1e26'), rgba('3a4250'), seed, 4, 0.2)
    d = ImageDraw.Draw(img)
    for y in range(0, CELL, 6):
        d.line([(0, y), (CELL, y + 3)], fill=rgba('c8e0f0', 200))
    return img


# =====================================================================================================
# The Door to the Underworld, the toothy tentacles and the vines with baby faces
# =====================================================================================================

def m_basalt(seed):
    """Black basalt of the Door's frame: rough, a faint green sheen."""
    img = new()
    noise_fill(img, rgba('1a1c1a'), rgba('3e443e'), seed, 4, 0.3)
    speckle(img, [rgba('4a5e4c'), rgba('0a0a0a')], seed, 20)
    return img


def m_door_bone(seed):
    """Bone inlay on the Door's frame: rows of small skulls and finger bones carved in ivory."""
    img = new()
    noise_fill(img, rgba('b8b29c'), rgba('e8e4d0'), seed, 4, 0.2)
    d = ImageDraw.Draw(img)
    for x in range(2, CELL, 10):                                             # little skulls
        d.ellipse([x, 4, x + 7, 11], fill=rgba('d8d4c0'))
        d.point((x + 2, 7), fill=rgba('1a1a16'))
        d.point((x + 5, 7), fill=rgba('1a1a16'))
        d.line([(x + 2, 10), (x + 5, 10)], fill=rgba('5a5648'))
    for x in range(1, CELL, 4):                                              # finger bones
        d.line([(x, 16), (x, 28)], fill=rgba('8a8674'))
        d.point((x, 22), fill=rgba('f8f4e0'))
    d.line([(0, 0), (CELL, 0)], fill=rgba('3a3a30'), width=2)
    d.line([(0, CELL - 1), (CELL, CELL - 1)], fill=rgba('3a3a30'), width=2)
    return img


def m_door_leaf(seed):
    """A leaf of the Door: black bronze, a pale-green mark of the Door glowing in the middle (a gate in a circle)."""
    img = new()
    noise_fill(img, rgba('22241a'), rgba('4a4a36'), seed, 4, 0.25)
    d = ImageDraw.Draw(img)
    d.rectangle([1, 1, 30, 30], outline=rgba('8a8460'))
    d.ellipse([5, 5, 26, 26], outline=rgba('b8f0c8'), width=2)
    d.rectangle([11, 11, 20, 23], outline=rgba('e8fff0'), width=2)
    d.arc([11, 7, 20, 16], 180, 360, fill=rgba('e8fff0'), width=2)
    d.line([(15.5, 4), (15.5, 7)], fill=rgba('b8e8c0'))
    d.line([(15.5, 24), (15.5, 27)], fill=rgba('b8e8c0'))
    for x, y in ((4, 4), (27, 4), (4, 27), (27, 27)):
        d.ellipse([x - 1, y - 1, x + 1, y + 1], fill=rgba('8a8a6a'))
    return img


def m_door_void(seed):
    """The open Door: black-green depth with pale eyes far down in it."""
    img = new()
    radial(img, rgba('000000'), rgba('0e2216'), 1.4)
    d = ImageDraw.Draw(img)
    rnd = random.Random(seed)
    for _ in range(5):
        x, y = rnd.uniform(5, 26), rnd.uniform(5, 26)
        d.line([(x - 1, y), (x + 1, y)], fill=rgba('c8f0d0', 200))
    return img


def m_raw_flesh(seed):
    """Bloody skinless flesh: dark red muscle in strands, wet highlights, pale sinew."""
    img = new()
    big = value_noise(seed, 4)
    for y in range(CELL):
        for x in range(CELL):
            strand = 0.5 + 0.5 * math.sin(x * 1.3 + big(x, y) * 4)
            img.putpixel((x, y), mix(rgba('3a0606'), rgba('9a1e1a'), strand * 0.7 + big(x, y) * 0.3))
    streaks(img, rgba('e8b0a0', 200), seed, 4, 12)
    speckle(img, [rgba('f0d0c0')], seed, 8)
    return img


def m_teeth(seed):
    """Rows of teeth: yellowed ivory points on red gums."""
    img = new()
    noise_fill(img, rgba('4a0a0a'), rgba('7a1a14'), seed, 4, 0.2)
    d = ImageDraw.Draw(img)
    for row in (0, 16):
        for x in range(0, CELL, 4):
            d.polygon([(x, row + 1), (x + 3.5, row + 1), (x + 1.75, row + 13)], fill=rgba('e8dcb0'))
            d.line([(x + 1.75, row + 1), (x + 1.75, row + 9)], fill=rgba('fff8e0'))
    return img


def m_vine(seed):
    """A vine of the Underworld: black-green bark, wet, with pale thorns."""
    img = new()
    noise_fill(img, rgba('0e1a10'), rgba('2a4a2a'), seed, 4, 0.25)
    streaks(img, rgba('4a6a40'), seed, 6, 12)
    speckle(img, [rgba('d8d4b8')], seed + 3, 6)
    return img


def m_baby_face(seed):
    """A baby's face on the vine (whole cell): grey-pale, eyes shut, mouth open in a wail. Wrong, and quiet."""
    img = new()
    noise_fill(img, rgba('2a4a2a'), rgba('3a5a34'), seed, 4, 0.2)
    d = ImageDraw.Draw(img)
    d.ellipse([3, 3, 28, 29], fill=rgba('c8c8b8'))
    d.ellipse([5, 5, 26, 27], fill=rgba('dcdccc'))
    d.arc([8, 11, 14, 16], 200, 340, fill=rgba('4a4a40'), width=1)          # shut eyes
    d.arc([17, 11, 23, 16], 200, 340, fill=rgba('4a4a40'), width=1)
    d.ellipse([13, 19, 18, 25], fill=rgba('2a0a0a'))                         # wailing mouth
    d.point((15, 16), fill=rgba('9a9a88'))
    return img


# =====================================================================================================
# The Death Knight and the Styx Servant
# =====================================================================================================

def m_knight_armor(seed):
    """Blackened iron plates with verdigris and a bone-white rim."""
    img = new()
    noise_fill(img, rgba('22282a'), rgba('4a5450'), seed, 4, 0.25)
    speckle(img, [rgba('4a8a72'), rgba('3a6a5a')], seed, 18)
    d = ImageDraw.Draw(img)
    d.line([(0, 0), (CELL, 0)], fill=rgba('b8b29c'))
    d.line([(0, 15), (CELL, 15)], fill=rgba('0a0a0a'))
    for x in (4, 27):
        for y in (5, 24):
            d.point((x, y), fill=rgba('8a8a7a'))
    return img


def m_knight_bone(seed):
    """Charcoal bone of a withered skeleton: near black with ash-grey ridges."""
    img = new()
    noise_fill(img, rgba('121212'), rgba('3a3a38'), seed, 3, 0.3)
    streaks(img, rgba('5a5a56'), seed, 6, 8)
    return img


def m_knight_cloth(seed):
    """A tattered dark-green tabard, torn at the hem."""
    img = new()
    noise_fill(img, rgba('0e1e14'), rgba('254030'), seed, 5, 0.2)
    streaks(img, rgba('0a120c'), seed, 8, 16)
    px = img.load()
    rnd = random.Random(seed)
    for x in range(CELL):
        for y in range(CELL - rnd.randint(0, 7), CELL):
            px[x, y] = (0, 0, 0, 0)
    return img


def m_knight_face(seed):
    """The Death Knight's face (whole cell): a dark skull behind a slit visor, pale-green fire in the sockets."""
    img = new()
    noise_fill(img, rgba('121614'), rgba('2a322e'), seed, 4, 0.2)
    d = ImageDraw.Draw(img)
    d.rectangle([4, 10, 27, 18], fill=rgba('050505'))                        # the visor slit
    d.ellipse([7, 11, 13, 17], fill=rgba('7aff9a'))                          # eye fires
    d.ellipse([18, 11, 24, 17], fill=rgba('7aff9a'))
    d.ellipse([9, 12, 11, 15], fill=rgba('f2fff4'))
    d.ellipse([20, 12, 22, 15], fill=rgba('f2fff4'))
    d.line([(15.5, 2), (15.5, 9)], fill=rgba('b8b29c'), width=2)            # a bone crest down the brow
    for x in range(8, 25, 3):                                                # the breathing holes
        d.point((x, 23), fill=rgba('050505'))
        d.point((x, 26), fill=rgba('050505'))
    return img


def m_soul_fire(seed):
    """Pale-green soul fire: the eyes, the sword's runes, the lanterns."""
    img = new()
    radial(img, rgba('f2fff4'), rgba('4ad06a'), 0.9)
    return img


def m_dark_steel(seed):
    """The greatsword: dark steel, a pale bright edge, a groove with green runes."""
    img = new()
    vertical_glow(img, rgba('1a1e1e'), rgba('5a6260'), 0.2)
    d = ImageDraw.Draw(img)
    d.line([(0, 0), (0, CELL)], fill=rgba('e8f0ec'), width=2)
    d.line([(CELL - 1, 0), (CELL - 1, CELL)], fill=rgba('e8f0ec'), width=2)
    for y in range(3, CELL, 7):
        d.line([(14, y), (17, y + 3)], fill=rgba('7aff9a'))
    return img


def m_styx_robe(seed):
    """The Styx Servant's robe: soaked grey-green rags, darker where the river still drips off them."""
    img = new()
    noise_fill(img, rgba('1e2a26'), rgba('4a5a50'), seed, 5, 0.25)
    streaks(img, rgba('0a1210', 230), seed, 10, 16)
    streaks(img, rgba('8aa898', 150), seed + 1, 4, 10)
    px = img.load()
    rnd = random.Random(seed)
    for x in range(CELL):
        for y in range(CELL - rnd.randint(0, 9), CELL):
            px[x, y] = (0, 0, 0, 0)
    return img


def m_drowned(seed):
    """Drowned skin: grey-blue, swollen, pale at the knuckles."""
    img = new()
    noise_fill(img, rgba('5a6a70'), rgba('8a9aa0'), seed, 4, 0.3)
    speckle(img, [rgba('3a4a50'), rgba('a8b8b8')], seed, 14)
    return img


def m_styx_face(seed):
    """The Styx Servant's face (whole cell): a drowned skull under a dripping hood, two great pale eyes that wither."""
    img = new()
    noise_fill(img, rgba('060a08'), rgba('1a2420'), seed, 4, 0.2)
    d = ImageDraw.Draw(img)
    d.ellipse([5, 5, 26, 30], fill=rgba('7a8a88'))
    d.ellipse([7, 10, 15, 18], fill=rgba('e8fff0'))
    d.ellipse([16, 10, 24, 18], fill=rgba('e8fff0'))
    d.ellipse([10, 13, 12, 15], fill=rgba('2a4a3a'))
    d.ellipse([19, 13, 21, 15], fill=rgba('2a4a3a'))
    d.rectangle([11, 22, 20, 25], fill=rgba('0a0e0c'))
    for x in range(12, 20, 2):
        d.line([(x, 22), (x, 24)], fill=rgba('c8c4b0'))
    for x in (6, 25):                                                        # water running down
        d.line([(x, 18), (x, 31)], fill=rgba('2a4a44'))
    return img


def m_river_weed(seed):
    """River weed hanging off the servant: dark green strands."""
    img = new()
    px = img.load()
    rnd = random.Random(seed)
    for x in range(CELL):
        length = rnd.randint(16, CELL)
        c = mix(rgba('0e2a1a'), rgba('3a6a40'), rnd.random())
        for y in range(length):
            if (x + y // 6) % 3 != 0:
                px[x, y] = c
    return img


def m_styx_water(seed):
    """Black-green water of the Styx, a pale glint."""
    img = new()
    noise_fill(img, rgba('020806'), rgba('0e2a1e'), seed, 4, 0.2)
    streaks(img, rgba('8ad0b0', 140), seed, 4, 8, vertical=False)
    return img


# =====================================================================================================
# The Zombie's guise
# =====================================================================================================

def m_rag(seed):
    """A grave rag: grey-brown linen with holes in it."""
    img = new()
    noise_fill(img, rgba('3a3428'), rgba('6a6050'), seed, 4, 0.3)
    streaks(img, rgba('2a2418'), seed, 8, 14)
    px = img.load()
    rnd = random.Random(seed)
    for _ in range(5):
        cx, cy, r = rnd.uniform(0, CELL), rnd.uniform(0, CELL), rnd.uniform(1.5, 3.5)
        for y in range(CELL):
            for x in range(CELL):
                if math.hypot(x - cx, y - cy) < r:
                    px[x, y] = (0, 0, 0, 0)
    return img


def m_rot(seed):
    """Grey-green dead skin, a darker bruise and stitches."""
    img = new()
    noise_fill(img, rgba('5a6a4a'), rgba('8a9a74'), seed, 4, 0.3)
    d = ImageDraw.Draw(img)
    d.line([(4, 16), (28, 16)], fill=rgba('1a1a10'))
    for x in range(6, 28, 4):
        d.line([(x, 14), (x, 18)], fill=rgba('1a1a10'))
    return img


# =====================================================================================================
# The Feathered Serpent: dark green scales, white feathers stained with pale oil, bare bone, pale flames
# =====================================================================================================

def m_serpent_scale(seed):
    """Dark green scales in overlapping rows, each with a lighter rim and an oily sheen."""
    img = new()
    noise_fill(img, rgba('163020'), rgba('2f5d3a'), seed, 4, 0.2)
    d = ImageDraw.Draw(img)
    for row in range(0, CELL + 4, 4):
        off = 2 if (row // 4) % 2 else 0
        for x in range(-4 + off, CELL + 4, 4):
            d.arc([x, row - 3, x + 4, row + 3], 0, 180, fill=rgba('5a8a5a'))
    speckle(img, [rgba('d9cf7a', 200)], seed, 8)                             # pale oil glints
    return img


def m_serpent_belly(seed):
    """Belly plates: wide bone-ivory bands, yellowed by the oil."""
    img = new()
    noise_fill(img, rgba('c8c09a'), rgba('e8e4d0'), seed, 4, 0.2)
    d = ImageDraw.Draw(img)
    for y in range(0, CELL, 5):
        d.line([(0, y), (CELL, y)], fill=rgba('8a8466'))
    return img


def m_serpent_feather(seed):
    """A feather (whole cell): white, stained toward the tip with pale yellow oil, a dark shaft, clear round it."""
    img = new()
    px = img.load()
    for y in range(CELL):
        for x in range(CELL):
            u, v = (x + 0.5) / CELL - 0.5, (y + 0.5) / CELL
            half = 0.44 * math.sin(math.pi * min(1.0, v * 1.04)) ** 0.7
            if abs(u) > half:
                continue
            c = mix(rgba('fbfaf2'), rgba('d9cf7a'), (1 - v) ** 1.6)
            barb = 0.08 if ((x + y) // 2) % 3 == 0 else 0.0
            px[x, y] = mix(c, rgba('b8b090'), barb)
    d = ImageDraw.Draw(img)
    d.line([(15.5, 0), (15.5, CELL)], fill=rgba('6a6450'))
    return img


def m_serpent_bone(seed):
    """Bare bone where the half-formed serpent has no flesh yet: ivory, darker in the hollows."""
    img = new()
    noise_fill(img, rgba('a8a08a'), rgba('ece8d6'), seed, 4, 0.25)
    cracks(img, rgba('6a6450'), seed, 2, 8)
    return img


def m_serpent_eye(seed):
    """An empty eye socket burning with pale-white flame, a green rim round the fire."""
    img = new()
    radial(img, rgba('f2f6ee'), rgba('0a140c'), 0.7)
    d = ImageDraw.Draw(img)
    d.ellipse([6, 6, 25, 25], outline=rgba('7ad08a'), width=2)
    return img


def m_serpent_mouth(seed):
    """The inside of the jaws: black-red, a pale tongue."""
    img = new()
    noise_fill(img, rgba('120404'), rgba('3a0e0a'), seed, 4, 0.2)
    ImageDraw.Draw(img).line([(15.5, 0), (15.5, 31)], fill=rgba('b8a898'), width=2)
    return img


def m_serpent_fang(seed):
    """Fangs and the bony crest: polished ivory."""
    img = new()
    vertical_glow(img, rgba('c8c0a0'), rgba('fffcf0'), 0.3)
    return img


# =====================================================================================================
# The Styx boat
# =====================================================================================================

def m_boat_wood(seed):
    """Bleached planks, grey-white, the grain running along the boat."""
    img = new()
    big = value_noise(seed, 8)
    for y in range(CELL):
        for x in range(CELL):
            grain = 0.5 + 0.5 * math.sin(y * 0.9 + big(x // 4, y) * 3)
            img.putpixel((x, y), mix(rgba('8a8678'), rgba('d8d4c4'), grain * 0.6 + big(x, y) * 0.4))
    d = ImageDraw.Draw(img)
    for y in (0, 8, 16, 24):
        d.line([(0, y), (CELL, y)], fill=rgba('4a463a'))
    return img


def m_boat_tar(seed):
    """The hull under the waterline: black tar, wet."""
    img = new()
    noise_fill(img, rgba('050606'), rgba('1a1e1c'), seed, 4, 0.2)
    streaks(img, rgba('3a4a44', 160), seed, 4, 10, vertical=False)
    return img


def m_boat_bone(seed):
    """The ribs and prow of the boat: long bones lashed with cord."""
    img = new()
    vertical_glow(img, rgba('9a947c'), rgba('ece8d6'), 0.3)
    d = ImageDraw.Draw(img)
    for y in (6, 22):
        d.line([(0, y), (CELL, y + 2)], fill=rgba('3a3020'), width=2)
    return img


def m_lantern(seed):
    """The lantern's pale flame behind green glass."""
    img = new()
    radial(img, rgba('ffffff'), rgba('5ad07a'), 0.8)
    ImageDraw.Draw(img).rectangle([0, 0, 31, 31], outline=rgba('1a1e1a'), width=2)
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
