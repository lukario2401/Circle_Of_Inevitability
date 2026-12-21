"""The Chaos Mist's Mist Sphere (the Uniqueness of the Broker / Chaos Mist pathway): its textures and item models.

A clear glass sphere with pale white fog shifting inside it (luka, 2026-12-21: "Chaos Mist ... sealed artifact").

Writes
  textures/item/chaos_mist_model.png        64 x 64: the sphere drawn in the hand (client/chaos_mist/SphereShape); its
                                            zones must match SphereShape's: glass, glass_back, fog, core (row 0, 16 x
                                            16 each), highlight (0, 16) and the veil (16, 16, 32 x 16)
  textures/item/chaos_mist.png (+ .mcmeta)  the inventory icon: 16 x 16, 24 frames stacked, the fog turning inside
  textures/item/chaos_mist_glass.png        16 x 16 glass disc for the 3D model (dropped, item frames, mobs)
  textures/item/chaos_mist_fog.png (+ .mcmeta)  16 x 16 fog disc, 24 frames, for the 3D model's three inner planes
  textures/gui/chaos_mist/sphere.png        32 x 32, one frame of the icon: the Uniqueness's HUD and ability icon
  models/item/chaos_mist.json               the 3D model: a glass cube whose faces are discs and three crossed fog
                                            planes inside it, so from any side it reads as a glass orb full of mist
  models/item/chaos_mist_icon.json          the flat, animated icon (item/generated)
  items/chaos_mist.json                     the icon in the inventory and hotbar, the 3D model everywhere else; the fog
                                            planes take tint 0 from custom_model_data colour 0 (ChaosMistLook's fog
                                            colour: pale white, pearl gray the fuller the Gray bar)

In either hand the sphere is not this model at all: client/chaos_mist/ChaosMistSphere draws SphereShape there through
HandGear, so the fog really moves in 3D.

Run from any directory: python3 tools/model_gen/chaos_mist/sphere.py   (Pillow and numpy required)
"""
import json
import math
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[3]
ASSETS = ROOT / 'src/main/resources/assets/circle_of_inevitability'
NS = 'circle_of_inevitability:'
NAME = 'chaos_mist'
TEX = 64
FRAMES = 24
FRAME_TIME = 3

ZONES = {  # name: (x, y, w, h), as SphereShape's rects
    'glass': (0, 0, 16, 16), 'glass_back': (16, 0, 16, 16), 'fog': (32, 0, 16, 16), 'core': (48, 0, 16, 16),
    'highlight': (0, 16, 16, 16), 'veil': (16, 16, 32, 16),
}

GLASS = (214, 226, 238)
GLASS_EDGE = (120, 134, 152)
FOG = (244, 245, 249)
FOG_SHADOW = (196, 200, 212)


def periodic_noise(w, h, octaves, seed, period_x=True, period_y=False):
    """Smooth value noise in 0..1 that wraps across x (and y if asked), so a texture that goes round a sphere has no seam."""
    rng = np.random.default_rng(seed)
    out = np.zeros((h, w))
    amp, total = 1.0, 0.0
    for o in range(octaves):
        cells_x, cells_y = 2 ** (o + 1), 2 ** (o + 1)
        grid = rng.random((cells_y + 1, cells_x + 1))
        if period_x:
            grid[:, -1] = grid[:, 0]
        if period_y:
            grid[-1, :] = grid[0, :]
        ys = np.linspace(0, cells_y, h, endpoint=not period_y)
        xs = np.linspace(0, cells_x, w, endpoint=not period_x)
        yi, xi = np.floor(ys).astype(int).clip(0, cells_y - 1), np.floor(xs).astype(int).clip(0, cells_x - 1)
        fy, fx = ys - yi, xs - xi
        fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx)
        g00 = grid[yi][:, xi]
        g10 = grid[yi][:, xi + 1]
        g01 = grid[yi + 1][:, xi]
        g11 = grid[yi + 1][:, xi + 1]
        top = g00 + (g10 - g00) * fx[None, :]
        bottom = g01 + (g11 - g01) * fx[None, :]
        out += (top + (bottom - top) * fy[:, None]) * amp
        total += amp
        amp *= 0.5
    return out / total


def rgba(rgb, alpha):
    return tuple(int(round(max(0, min(255, v)))) for v in rgb) + (int(round(max(0, min(255, alpha)))),)


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def paint_model():
    img = Image.new('RGBA', (TEX, TEX), (0, 0, 0, 0))
    px = img.load()

    def zone(name, fn):
        x0, y0, w, h = ZONES[name]
        for y in range(h):
            for x in range(w):
                px[x0 + x, y0 + y] = fn(x, y, w, h)

    streak = periodic_noise(16, 16, 3, 7)

    def glass(x, y, w, h):
        # clear glass: faint, a few soft streaks running round it, a little denser near the poles (the glass curves away)
        band = abs(math.sin((x * 0.9 + y * 0.45) * 0.55 + streak[y, x] * 2.5))
        pole = abs((y + 0.5) / h - 0.5) * 2
        a = 30 + 22 * pole + 22 * band ** 8 + 12 * streak[y, x]
        return rgba(mix(GLASS, (255, 255, 255), 0.25 * band ** 6), a)

    def glass_back(x, y, w, h):
        pole = abs((y + 0.5) / h - 0.5) * 2
        return rgba(mix(GLASS, GLASS_EDGE, 0.25), 22 + 14 * pole)

    fog_noise = periodic_noise(16, 16, 4, 11, True, True)

    def fog(x, y, w, h):
        n = fog_noise[y, x]
        return rgba(mix(FOG_SHADOW, FOG, 0.55 + 0.45 * n), 26 + 46 * n)

    def core(x, y, w, h):
        d = math.hypot(x - 7.5, y - 7.5) / 8
        return rgba((255, 255, 255), 34 + 40 * max(0.0, 1 - d))

    def highlight(x, y, w, h):
        # one soft spot over the whole patch (the patch is drawn from 3 x 2 pieces of this zone)
        d = math.hypot((x - 7.5) / 8, (y - 7.5) / 7)
        return rgba((255, 255, 255), 230 * max(0.0, 1 - d) ** 1.6)

    veil_noise = periodic_noise(32, 16, 5, 23)

    def veil(x, y, w, h):
        n = veil_noise[y, x]
        wisp = max(0.0, (n - 0.3) / 0.7) ** 1.1                 # patchy: clear gaps between the wisps
        pole = math.sin(math.pi * (y + 0.5) / h)                    # thinner at the poles, where it bunches up
        return rgba(mix(FOG_SHADOW, FOG, 0.4 + 0.6 * n), 210 * wisp * (0.45 + 0.55 * pole))

    zone('glass', glass)
    zone('glass_back', glass_back)
    zone('fog', fog)
    zone('core', core)
    zone('highlight', highlight)
    zone('veil', veil)
    return img


# ---- the flat icon: fog turning inside a glass circle, 24 frames

def fog_field(size, frame, frames, seed, lumps=5):
    """Fog density 0..1 over a size x size square: lumps drifting on closed paths, so the last frame runs into the first."""
    t = 2 * math.pi * frame / frames
    rng = np.random.default_rng(seed)
    ys, xs = np.mgrid[0:size, 0:size] + 0.5
    c = size / 2
    field = np.zeros((size, size))
    for i in range(lumps):
        r = rng.uniform(0.11, 0.2) * size
        orbit = rng.uniform(0.12, 0.28) * size
        phase = rng.uniform(0, 2 * math.pi)
        turns = rng.choice([1, -1, 2, -1])
        cx = c + orbit * math.cos(t * turns + phase)
        cy = c + orbit * 0.8 * math.sin(t * turns + phase * 1.3)
        d2 = ((xs - cx) ** 2 + (ys - cy) ** 2) / (r * r)
        field += np.exp(-d2 * 1.4) * rng.uniform(0.6, 1.0)
    return np.clip(field, 0, 1)


def icon_frame(frame, s=16):
    img = Image.new('RGBA', (s, s), (0, 0, 0, 0))
    px = img.load()
    field = fog_field(s, frame, FRAMES, 5)
    k = s / 16
    c, r = (s - 1) / 2, 6.6 * k
    for y in range(s):
        for x in range(s):
            d = math.hypot(x - c, y - c)
            if d > r + 0.5:
                continue
            edge = d > r - 0.9 * k
            inside = 1 - d / r
            n = field[y, x]
            if edge:
                # the glass rim: darker and bluer at the lower right, where the glass curves away from the light
                shade = 0.5 + 0.5 * ((x - c) + (y - c)) / (2 * r)
                px[x, y] = rgba(mix((176, 192, 210), GLASS_EDGE, shade), 235)
                continue
            light = 0.5 - 0.5 * ((x - c) + (y - c)) / (2 * r)           # lit from the upper left
            glass = mix((84, 98, 122), (150, 166, 190), light * 0.7 + inside * 0.3)
            wisp = max(0.0, min(1.0, (n - 0.15) / 0.75)) ** 1.1        # clear glass between the wisps
            colour = mix(glass, mix(FOG_SHADOW, FOG, 0.5 + 0.5 * n), wisp)
            px[x, y] = rgba(colour, 120 + 125 * wisp)
    # highlight, top left; a faint rim light bottom right
    for (x, y, a) in ((4, 4, 255), (5, 4, 210), (4, 5, 210), (5, 3, 120), (3, 5, 120), (10, 12, 110), (11, 11, 110)):
        x, y = int(x * k), int(y * k)
        base = px[x, y]
        px[x, y] = rgba(mix(base[:3], (255, 255, 255), a / 255), max(base[3], a))
    return img


def disc_frame(frame, glass_only):
    s = 16
    img = Image.new('RGBA', (s, s), (0, 0, 0, 0))
    px = img.load()
    field = None if glass_only else fog_field(s, frame, FRAMES, 9 + frame % 1)
    c, r = 7.5, 7.6
    for y in range(s):
        for x in range(s):
            d = math.hypot(x - c, y - c)
            if d > r:
                continue
            if glass_only:
                rim = max(0.0, (d - (r - 1.6)) / 1.6)
                a = 40 + 120 * rim ** 1.5
                px[x, y] = rgba(mix(GLASS, GLASS_EDGE, rim * 0.5), a)
            else:
                n = field[y, x] * max(0.0, 1 - (d / r) ** 3)
                px[x, y] = rgba(mix(FOG_SHADOW, FOG, 0.4 + 0.6 * n), 175 * n)
    if glass_only:
        for (x, y, a) in ((4, 4, 230), (5, 4, 170), (4, 5, 170)):
            px[x, y] = rgba((255, 255, 255), a)
    return img


def strip(make):
    frames = [make(i) for i in range(FRAMES)]
    out = Image.new('RGBA', (16, 16 * FRAMES), (0, 0, 0, 0))
    for i, f in enumerate(frames):
        out.paste(f, (0, 16 * i))
    return out


def mcmeta():
    return {'animation': {'frametime': FRAME_TIME, 'interpolate': True}}


def model():
    lo, hi = 4.0, 12.0
    glass = {f: {'uv': [0, 0, 16, 16], 'texture': '#glass'} for f in ('north', 'south', 'east', 'west', 'up', 'down')}
    m, a, b = 8.0, 4.6, 11.4
    fog = lambda faces: {f: {'uv': [0, 0, 16, 16], 'texture': '#fog', 'tintindex': 0} for f in faces}
    elements = [
        {'from': [a, a, m], 'to': [b, b, m], 'faces': fog(('north', 'south'))},
        {'from': [m, a, a], 'to': [m, b, b], 'faces': fog(('east', 'west'))},
        {'from': [a, m, a], 'to': [b, m, b], 'faces': fog(('up', 'down'))},
        {'from': [lo, lo, lo], 'to': [hi, hi, hi], 'faces': glass},
    ]
    return {
        'credit': 'Generated by tools/model_gen/chaos_mist/sphere.py',
        'textures': {'glass': NS + 'item/' + NAME + '_glass', 'fog': NS + 'item/' + NAME + '_fog',
                     'particle': NS + 'item/' + NAME + '_glass'},
        'elements': elements,
        'display': {
            'gui': {'rotation': [25, 35, 0], 'scale': [1.1, 1.1, 1.1]},
            'ground': {'translation': [0, 2, 0], 'scale': [.4, .4, .4]},
            'fixed': {'rotation': [0, 180, 0], 'scale': [.9, .9, .9]},
            'thirdperson_righthand': {'rotation': [0, 35, 0], 'translation': [0, 2.5, 1.5], 'scale': [.42, .42, .42]},
            'thirdperson_lefthand': {'rotation': [0, 35, 0], 'translation': [0, 2.5, 1.5], 'scale': [.42, .42, .42]},
            'firstperson_righthand': {'rotation': [0, 35, 0], 'translation': [1, 3, 0], 'scale': [.48, .48, .48]},
            'firstperson_lefthand': {'rotation': [0, 35, 0], 'translation': [1, 3, 0], 'scale': [.48, .48, .48]},
            'head': {'translation': [0, 13, 0], 'scale': [.7, .7, .7]},
        },
    }


def icon_model():
    return {'credit': 'Generated by tools/model_gen/chaos_mist/sphere.py', 'parent': 'minecraft:item/generated',
            'textures': {'layer0': NS + 'item/' + NAME}}


def items_json():
    three_d = {'type': 'minecraft:model', 'model': NS + 'item/' + NAME,
               # ChaosMistLook.FOG_PLAIN when the sphere was never painted
               'tints': [{'type': 'minecraft:custom_model_data', 'index': 0, 'default': 0xF4F5F9}]}
    icon = {'type': 'minecraft:model', 'model': NS + 'item/' + NAME + '_icon'}
    return {'model': {'type': 'minecraft:select', 'property': 'minecraft:display_context',
                      'cases': [{'when': ['gui'], 'model': icon}],
                      'fallback': three_d}}


def main():
    tex = ASSETS / 'textures/item'
    tex.mkdir(parents=True, exist_ok=True)
    paint_model().save(tex / (NAME + '_model.png'))
    strip(icon_frame).save(tex / (NAME + '.png'))
    (tex / (NAME + '.png.mcmeta')).write_text(json.dumps(mcmeta(), indent=2) + '\n')
    disc_frame(0, True).save(tex / (NAME + '_glass.png'))
    gui = ASSETS / 'textures/gui/chaos_mist'
    gui.mkdir(parents=True, exist_ok=True)
    icon_frame(0, 32).save(gui / 'sphere.png')
    strip(lambda f: disc_frame(f, False)).save(tex / (NAME + '_fog.png'))
    (tex / (NAME + '_fog.png.mcmeta')).write_text(json.dumps(mcmeta(), indent=2) + '\n')
    (ASSETS / 'models/item' / (NAME + '.json')).write_text(json.dumps(model(), indent=2) + '\n')
    (ASSETS / 'models/item' / (NAME + '_icon.json')).write_text(json.dumps(icon_model(), indent=2) + '\n')
    (ASSETS / 'items' / (NAME + '.json')).write_text(json.dumps(items_json(), indent=2) + '\n')
    print('wrote textures/item/' + NAME + '{_model,,_glass,_fog}.png, models/item/' + NAME + '{,_icon}.json, items/'
          + NAME + '.json')


if __name__ == '__main__':
    main()
