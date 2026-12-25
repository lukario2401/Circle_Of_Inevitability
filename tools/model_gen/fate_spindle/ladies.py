"""The picture that all of what stands and hangs round the bearer of the unsealed Fate Spindle is drawn with: the three women, the
small river, the edict words and the Judge's blade (client/fate_spindle/Ladies*, River*, EdictWords*, Blade*).

Writes textures/entity/fate_spindle/ladies.png. There are no model files: the shapes are built by the game every frame. Where each
piece of the picture stands is read out of LadiesAtlas.java, so the two can't drift apart.

  GOWN        linen from the neck to the hem, coming apart into its warp near the ground
  SLEEVE      the same for sleeves, shoulders and collar, frayed at the wrist
  HAIR_*      hair like ink with moonlight on it; hair like a river
  FACE_*      a face grown over where its eyes were; a face asleep
  MOON, SOFT, GLINT     light (drawn as light on top)
  STRAND      a thread of two twisted strands, joins with itself left to right
  VEIL        loose weaving: warp, weft and the holes between
  DROP, WATER a drop of the River of Fate, and its skin
  SILVER, BLACK, NIGHT, WIRE, WHITE, SKIN     small plates for knife, grip, collar and hands
  BLADE       the Judge's blade: silver edge, night back with the river in it
  FRAY        threads running lengthwise, more and more of them ending

Run from any directory:  python3 tools/model_gen/fate_spindle/ladies.py [--sheet out.png]
Needs Pillow and numpy. Pictures of it all in use: ladies_preview.py.
"""
import math
import re
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[3]
JAVA = ROOT / 'src/main/java/net/lukario/circleofinevitability/client/fate_spindle'
ASSETS = ROOT / 'src/main/resources/assets/circle_of_inevitability'

LINEN, MOONLIT, RIVER, INK, RED, GOLD, WOOD = ((242, 240, 234), (216, 226, 238), (143, 180, 216), (26, 28, 38), (176, 58, 74), (224, 192, 112), (122, 74, 42))


def cells():
    """{name: (x, y, wide, high)} as LadiesAtlas.java has them, and the picture's size."""
    text = (JAVA / 'LadiesAtlas.java').read_text()
    size = int(re.search(r'int SIZE = (\d+)', text)[1])
    return {m[1]: tuple(int(v) for v in m[2].split(',')) for m in re.finditer(r'Cell (\w+) = cell\(([\d, ]+)\)', text)}, size


CELLS, SIZE = cells()


def noise(h, w, seed, cells_y, cells_x):
    """Soft noise 0..1, joins with itself left to right."""
    rnd = np.random.RandomState(seed).rand(cells_y + 1, cells_x)
    y, x = np.arange(h) * cells_y / h, np.arange(w) * cells_x / w
    a, b = y.astype(int), x.astype(int)
    f, g = y % 1, x % 1
    f, g = (f * f * (3 - 2 * f))[:, None], g * g * (3 - 2 * g)
    c = (b + 1) % cells_x
    top, low = rnd[a][:, b] * (1 - g) + rnd[a][:, c] * g, rnd[a + 1][:, b] * (1 - g) + rnd[a + 1][:, c] * g
    return top * (1 - f) + low * f


def mix(a, b, t):
    t = np.clip(np.asarray(t, float), 0, 1)[..., None]
    return np.asarray(a, float) * (1 - t) + np.asarray(b, float) * t


def smooth(a, b, v):
    t = np.clip((np.asarray(v, float) - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def plate(rgb, alpha):
    h, w = np.asarray(alpha).shape
    out = np.empty((h, w, 4))
    out[..., :3] = rgb
    out[..., 3] = np.clip(alpha, 0, 1) * 255
    return out


def grid(w, h):
    """x and y of every pixel's middle, 0..1."""
    y, x = np.mgrid[0:h, 0:w]
    return (x + .5) / w, (y + .5) / h


def ends(w, seed, first, last):
    """For each column how far down its thread goes."""
    r = np.random.RandomState(seed)
    out = first + (last - first) * r.rand(w) ** .8
    return out


# ------------------------------------------------------------------ cloth

def gown(w, h):
    x, y = grid(w, h)
    warp = np.random.RandomState(3).rand(w)[None, :]
    weft = np.random.RandomState(4).rand(h)[:, None]
    soft = noise(h, w, 5, 5, 9)
    light = .955 + .045 * soft + .035 * (warp - .5) + .02 * (weft - .5)
    light = light * np.where((np.arange(w)[None, :] % 16 == 5) & (y > .3), .965, 1)
    rgb = np.array([255, 255, 255]) * light[..., None]
    rgb = mix(rgb, (206, 219, 240), .35 * smooth(.45, 1, y) + .12 * (1 - soft))
    # a hem of drawn threads, silver: the Eternal Edict's own work, one narrow band under the breast and one over the hem
    for at, wide in ((.305, .008), (.80, .006)):
        rgb[np.abs(y - at) < wide] = np.array([176, 192, 216])
    # it comes apart: first the weft is gone, then thread after thread ends
    stop = ends(w, 11, .86, 1.04)
    n = np.arange(w)
    stop[n % 2 == 1] = .80 + .055 * np.random.RandomState(12).rand((n % 2 == 1).sum())
    stop[n % 8 == 3] = 1.0
    stop = stop[None, :]
    alpha = np.ones((h, w))
    alpha = alpha * (1 - smooth(-.03, .015, y - stop))
    return plate(rgb, alpha)


def sleeve(w, h):
    x, y = grid(w, h)
    warp = np.random.RandomState(6).rand(w)[None, :]
    light = .96 + .04 * noise(h, w, 7, 5, 6) + .03 * (warp - .5)
    rgb = mix(np.array([255, 255, 255]) * light[..., None], (210, 222, 240), .25 * smooth(.4, 1, y))
    rgb[np.abs(y - .90) < .012] = np.array([178, 194, 218])
    stop = ends(w, 13, .93, 1.1)[None, :]
    return plate(rgb, 1 - smooth(-.02, .02, y - stop))


def veil(w, h):
    x, y = grid(w, h)
    px, py = np.arange(w)[None, :], np.arange(h)[:, None]
    warp, weft = (px % 4 == 0) | (px % 4 == 1), py % 3 == 0
    alpha = np.where(warp, .85, 0) + np.where(weft, .60, 0)
    alpha = np.where(alpha == 0, .16, np.minimum(alpha, 1))
    rgb = mix((190, 208, 230), (255, 255, 255), np.where(warp, .9, .4) * np.ones((h, w)))
    # a drop where they cross, here and there; the pathway's drop pattern
    at = ((px // 4 + py // 3 * 3) % 7 == 0) & warp & weft
    rgb[np.broadcast_to(at, (h, w))] = (255, 255, 255)
    return plate(rgb, alpha * (1 - .5 * smooth(.85, 1, y)))


# ------------------------------------------------------------------ hair

def hair_night(w, h):
    x, y = grid(w, h)
    r = np.random.RandomState(21)
    strand = np.repeat(r.rand(w // 2 + 1), 2)[:w][None, :] * .55 + r.rand(w)[None, :] * .45
    shine = np.exp(-((y - .13 - .02 * np.sin(x * 19)) / .045) ** 2) * .7 + np.exp(-((y - .47 - .03 * np.sin(x * 13)) / .08) ** 2) * .42
    rgb = mix((17, 19, 28), (58, 68, 94), strand ** 2 * .75 + noise(h, w, 22, 10, 8) * .12)
    rgb = mix(rgb, (150, 170, 208), shine * (.25 + .75 * strand))
    stop = ends(w, 23, .74, 1.06)[None, :]
    alpha = 1 - smooth(-.05, .01, y - stop)
    gaps = (r.rand(w)[None, :] > .90) & (y > .55)
    return plate(rgb, np.where(gaps, .0, alpha))


def hair_river(w, h):
    x, y = grid(w, h)
    r = np.random.RandomState(31)
    strand = np.repeat(r.rand(w // 2 + 1), 2)[:w][None, :] * .6 + r.rand(w)[None, :] * .4
    lines = noise(h, w, 32, 9, 32)
    rgb = mix((74, 112, 158), (150, 188, 224), strand * .8 + lines * .3)
    rgb = mix(rgb, (232, 241, 250), np.where(strand > .74, .75, 0) * (.55 + .45 * lines) * (1 - .45 * smooth(.5, .85, y)))
    rgb = mix(rgb, (240, 246, 252), .55 * np.exp(-((y - .10 - .015 * np.sin(x * 17)) / .03) ** 2))
    # further down it is water: broken light, and gaps one sees through
    wet = smooth(.42, .72, y)
    glints = (noise(h, w, 33, 11, 32) > .76) * wet
    rgb = mix(rgb, (206, 226, 244), glints * .62)
    alpha = 1 - wet * (.22 + .78 * smooth(.50, .62, noise(h, w, 34, 6, 32))) * (strand < .74)
    alpha = np.where(y > .86, alpha * (1 - smooth(.90, 1.02, y) * .8), alpha)
    return plate(rgb, alpha)


# ------------------------------------------------------------------ faces: 0..1 across is ear to ear, down is crown to chin

def blob(x, y, cx, cy, rx, ry, soft=1.0):
    return np.exp(-(((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2) * soft)


def face(w, h):
    x, y = grid(w, h)
    side = np.abs(x - .5)
    rgb = np.empty((h, w, 3))
    rgb[:] = (250, 247, 246)
    rgb = mix(rgb, (196, 205, 222), .55 * smooth(.24, .47, side) + .18 * smooth(.86, 1, y))       # it turns away into cold shadow
    rgb = mix(rgb, (236, 214, 214), .22 * (blob(x, y, .27, .63, .09, .07) + blob(x, y, .73, .63, .09, .07)))
    rgb = mix(rgb, (205, 208, 220), .5 * (blob(x, y, .455, .56, .018, .10) + blob(x, y, .545, .56, .018, .10)))     # beside the nose
    rgb = mix(rgb, (168, 170, 186), .7 * blob(x, y, .5, .672, .05, .014))
    return x, y, rgb


def mouth(rgb, x, y, colour, k):
    curve = y - .79 - .010 * np.cos((x - .5) * 40)
    rgb = mix(rgb, colour, k * np.exp(-(curve / .022) ** 2) * smooth(.105, .06, np.abs(x - .5)))
    return mix(rgb, (110, 76, 88), k * .9 * np.exp(-(curve / .008) ** 2) * smooth(.095, .07, np.abs(x - .5)))


def face_weaver(w, h):
    x, y, rgb = face(w, h)
    for cx in (.307, .693):                                         # hollows, grown over: smooth, deepest under the brow, nothing in them
        deep = blob(x, y, cx, .468, .105, .070)
        rgb = mix(rgb, (92, 100, 126), .98 * np.clip(deep * 1.25, 0, 1))
        rgb = mix(rgb, (46, 50, 70), .85 * np.clip(blob(x, y, cx, .448, .072, .036) * 1.15, 0, 1))
        # one silver thread sewn down out of each
        line = np.abs(x - cx - .012 * np.sin(y * 26)) < .5 / w
        rgb[line & (y > .50) & (y < .93)] = np.array([176, 194, 224])
    rgb = mouth(rgb, x, y, (196, 158, 166), .65)
    return plate(rgb, np.ones((h, w)))


def face_gatherer(w, h):
    x, y, rgb = face(w, h)
    for cx in (.307, .693):
        rgb = mix(rgb, (168, 186, 216), .55 * blob(x, y, cx, .452, .085, .040))                  # lids
        lash = y - .485 - .030 * (1 - ((x - cx) / .085) ** 2)
        rgb = mix(rgb, (44, 58, 88), .95 * np.exp(-(lash / .013) ** 2) * (np.abs(x - cx) < .088))
        brow = y - .375 + .022 * (1 - ((x - cx) / .10) ** 2)
        rgb = mix(rgb, (110, 142, 184), .8 * np.exp(-(brow / .011) ** 2) * (np.abs(x - cx) < .10))
    rgb = mix(rgb, (150, 188, 226), .95 * (np.abs(x - .32) < .5 / w) * smooth(.52, .54, y) * smooth(.74, .70, y))      # what runs down is the river
    rgb = mouth(rgb, x, y, (206, 158, 168), .9)
    return plate(rgb, np.ones((h, w)))


# ------------------------------------------------------------------ small plates

def skin(w, h):
    return plate(mix((243, 240, 241), (255, 253, 252), noise(h, w, 41, 4, 4)), np.ones((h, w)))


def silver(w, h):
    """Across: from the ridge to the edge, brightest at the edge."""
    x, y = grid(w, h)
    rgb = mix((150, 164, 188), (226, 235, 246), x * .9 + .12 * noise(h, w, 42, 6, 4))
    rgb[:, -2:] = (255, 255, 255)
    return plate(rgb, np.ones((h, w)))


def black(w, h):
    x, y = grid(w, h)
    rgb = mix((13, 14, 21), (34, 38, 54), noise(h, w, 43, 5, 4) * .8 + .25 * (1 - x))
    rgb[:, -1:] = (84, 96, 126)
    return plate(rgb, np.ones((h, w)))


def night(w, h):
    rgb = mix((15, 16, 24), (32, 36, 50), noise(h, w, 44, 4, 4))
    return plate(rgb, np.ones((h, w)))


def white(w, h):
    return plate(np.full((h, w, 3), 255.0), np.ones((h, w)))


def wire(w, h):
    y, x = np.mgrid[0:h, 0:w]
    turn = (x + y * 2) % 8
    rgb = np.where((turn < 2)[..., None], (196, 208, 228), np.where((turn < 3)[..., None], (110, 122, 148), (20, 21, 30)))
    return plate(rgb.astype(float), np.ones((h, w)))


def moon(w, h):
    x, y = grid(w, h)
    d = np.hypot(x - .5, y - .5) * 2
    a = np.clip(1 - d, 0, 1) ** 2.1 + .10 * np.exp(-((d - .52) / .05) ** 2)
    a = a * (.90 + .10 * noise(h, w, 45, 5, 5)) * smooth(1, .9, d)
    return plate(np.full((h, w, 3), 255.0), a)


def glint(w, h):
    x, y = grid(w, h)
    dx, dy = np.abs(x - .5) * 2, np.abs(y - .5) * 2
    a = np.exp(-(dx * 9) ** 2) * (1 - dy) ** 2 + np.exp(-(dy * 9) ** 2) * (1 - dx) ** 2 + np.exp(-(np.hypot(dx, dy) * 4) ** 2)
    return plate(np.full((h, w, 3), 255.0), a)


def drop(w, h):
    """A drop, its point up."""
    x, y = grid(w, h)
    t = np.clip((y - .06) / .88, 0, 1)
    wide = np.where(t < .62, .34 * (t / .62) ** 1.25, .34 * np.sqrt(np.clip(1 - ((t - .62) / .38) ** 2, 0, 1)))
    inside = wide - np.abs(x - .5)
    a = smooth(-.03, .035, inside)
    rgb = mix((92, 134, 182), (178, 208, 236), smooth(0, .20, inside) * .7 + .3 * y)
    rgb = mix(rgb, (255, 255, 255), .95 * blob(x, y, .42, .56, .07, .12) + .6 * blob(x, y, .60, .80, .10, .05))
    return plate(rgb, a * np.where(inside > .06, .86, 1))


def strand(w, h):
    x, y = np.mgrid[0:h, 0:w][::-1]
    turn = (x + y * 1.0) % 8
    v = (y + .5) / h * 2 - 1
    light = np.clip(1.06 - .45 * np.abs(v) - .30 * (turn < 1.5), 0, 1)
    rgb = np.array([255, 255, 255]) * light[..., None]
    rgb = mix(rgb, (150, 172, 208), .5 * (turn < 1.5))
    return plate(rgb, np.where(np.abs(v) > .8, .55, 1.0))


def soft(w, h):
    x, y = grid(w, h)
    v = (y - .5) * 2
    return plate(np.full((h, w, 3), 255.0), np.exp(-(v * 2.1) ** 2) * smooth(1, .82, np.abs(v)))


def water(w, h):
    """Joins with itself top to bottom: it runs down the river piece by piece."""
    x, y = grid(w, h)
    t = 2 * math.pi
    lines = np.sin((x * 5 + .30 * np.sin(y * t) + .16 * np.sin(y * t * 2 + x * 9)) * t)
    fine = noise(w, h, 51, 14, 9).T
    a = .20 + .40 * smooth(.55, 1, lines) + .34 * smooth(.70, .92, fine)
    return plate(mix((96, 140, 192), (240, 246, 253), smooth(.4, 1, lines) * .85 + smooth(.7, .9, fine)), a)


def blade(w, h):
    """Its point is up, the silver edge to the right; the river of fate runs in the black."""
    x, y = grid(w, h)
    stars = np.random.RandomState(61)
    rgb = mix((9, 10, 17), (24, 30, 48), noise(h, w, 62, 12, 6))
    stream = np.abs(x - .30 - .07 * np.sin(y * 21) - .03 * np.sin(y * 47))
    rgb = mix(rgb, (70, 112, 164), .85 * np.exp(-(stream / .045) ** 2))
    rgb = mix(rgb, (214, 230, 248), (stars.rand(h, w) > .955) * (.35 + .6 * np.exp(-(stream / .10) ** 2)))
    bright = smooth(.52, .60, x)
    edge = mix((138, 152, 178), (232, 240, 250), smooth(.58, .95, x) + .10 * noise(h, w, 63, 14, 4) - .05)
    rgb = rgb * (1 - bright[..., None]) + edge * bright[..., None]
    rgb[np.abs(x - .55) < .5 / w] = (188, 202, 226)
    rgb[:, -1] = (255, 255, 255)
    rgb[:, 0] = (72, 84, 112)
    return plate(rgb, np.ones((h, w)))


def fray(w, h):
    """Threads lengthwise (down); at the top all of them, toward the foot fewer and fewer."""
    x, y = grid(w, h)
    r = np.random.RandomState(71)
    tone = r.rand(w)[None, :]
    rgb = mix((168, 186, 214), (255, 255, 255), tone)
    rgb = mix(rgb, RED, np.where((np.arange(w) == w // 3)[None, :], .9, 0) * np.ones((h, w)))
    stop = ends(w, 72, .10, 1.02)[None, :]
    a = np.where(np.arange(w)[None, :] % 2 == 0, 1.0, .35) * (1 - smooth(-.06, .02, y - stop))
    return plate(rgb, a)


PAINT = dict(GOWN=gown, SLEEVE=sleeve, HAIR_NIGHT=hair_night, MOON=moon, HAIR_RIVER=hair_river, FACE_WEAVER=face_weaver, FACE_GATHERER=face_gatherer, SKIN=skin,
             SILVER=silver, BLACK=black, NIGHT=night, WHITE=white, WIRE=wire, DROP=drop, GLINT=glint, VEIL=veil, STRAND=strand, SOFT=soft, WATER=water, BLADE=blade, FRAY=fray)


def paint():
    missing = set(CELLS) ^ set(PAINT)
    if missing:
        raise SystemExit(f'LadiesAtlas.java and ladies.py do not name the same pieces: {sorted(missing)}')
    out, taken = np.zeros((SIZE, SIZE, 4)), np.zeros((SIZE, SIZE), bool)
    for name, (x, y, w, h) in CELLS.items():
        if x + w > SIZE or y + h > SIZE or taken[y:y + h, x:x + w].any():
            raise SystemExit(f'{name} lies over another piece or past the edge')
        taken[y:y + h, x:x + w] = True
        out[y:y + h, x:x + w] = PAINT[name](w, h)
    # a hole keeps the colour round it, or its edge would shine black through a smoothed picture
    out[..., :3][out[..., 3] < 1] = MOONLIT
    return Image.fromarray(np.clip(out + .5, 0, 255).astype(np.uint8), 'RGBA')


if __name__ == '__main__':
    picture = paint()
    target = ASSETS / 'textures/entity/fate_spindle/ladies.png'
    target.parent.mkdir(parents=True, exist_ok=True)
    picture.save(target, optimize=True)
    print('wrote', target.relative_to(ROOT))
    if '--sheet' in sys.argv:
        back = Image.new('RGBA', (SIZE, SIZE), (60, 66, 78, 255))
        back.alpha_composite(picture)
        back.convert('RGB').resize((SIZE * 5, SIZE * 5), Image.NEAREST).save(sys.argv[sys.argv.index('--sheet') + 1])
