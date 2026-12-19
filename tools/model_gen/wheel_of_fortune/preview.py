"""A preview sheet of the Wheel of Fortune's die, without the game.

Row 1: the item model (inventory, dropped, item frame): plain, at 200 Luck (gold), at 200 Hex (dark violet), at 200 of
       both (dusky bronze); each from the inventory's angle.
Row 2: the die in a (Steve) right hand, third person: idle, tossed mid-roll, landed on a 6 with its pips flashing, at
       200 Luck, at 200 Hex.

Run from the repository root after compiling DieDump (its javac line is at its top):
    python tools/model_gen/wheel_of_fortune/preview.py /tmp/die-dump out.png
Needs numpy and Pillow; borrows the small renderer in tools/model_gen/hanged_man/render.py.
"""
import json
import subprocess
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent / 'hanged_man'))
import render  # noqa: E402

ROOT = HERE.parents[2]
ASSETS = ROOT / 'src/main/resources/assets/circle_of_inevitability'
BG = np.array([48, 52, 60])

# WheelOfFortuneLook, copied
IVORY, GOLD, VIOLET = 0xFFFFFF, 0xFFC94A, 0x7B4BB8
PIP_PLAIN, PIP_LUCK, PIP_HEX = 0x8A0A0A, 0xD4141E, 0x4E0410
GOLD_SHARE, VIOLET_SHARE, HEX_DARKEN = .45, .5, .25


def rgb(c):
    return np.array([c >> 16 & 255, c >> 8 & 255, c & 255], float)


def mix(a, b, t):
    return a + (b - a) * max(0, min(1, t))


def body(luck, hex_):
    l, h = luck / 200, hex_ / 200
    c = mix(rgb(IVORY), rgb(GOLD), GOLD_SHARE * l)
    c = mix(c, rgb(VIOLET), VIOLET_SHARE * h)
    return np.round(c * (1 - HEX_DARKEN * h))


def pips(luck, hex_):
    return np.round(mix(mix(rgb(PIP_PLAIN), rgb(PIP_LUCK), luck / 200), rgb(PIP_HEX), hex_ / 200))


def tinted(tex, colour):
    t = tex.copy()
    t[:, :, :3] *= colour / 255
    return t


def item_quads(luck, hex_):
    """The item model as two layers: the body, and the sockets and pips over it (drawn after, so the painter's sort
    never hides a pip under its own face)."""
    model = json.loads((ASSETS / 'models/item/wheel_of_fortune.json').read_text())
    tex = np.asarray(Image.open(ASSETS / 'textures/item/wheel_of_fortune_model.png').convert('RGBA')).astype(float)
    colours = {0: body(luck, hex_), 1: np.minimum(255, pips(luck, hex_) * 1.1), None: np.array([255, 255, 255.])}
    layers = [[], [], []]
    for el in model['elements']:
        tint = next(iter(el['faces'].values())).get('tintindex')
        layer = 0 if tint == 0 else 1 if tint is None else 2
        layers[layer] += render.quads({'elements': [el]}, {'#all': tinted(tex, colours[tint])}, steps=3 if layer == 0 else 1)
    return layers


def mesh_quads(faces, tex, alpha=1.0, bright=False, steps=3):
    """DieDump faces (arm pixels, y down) -> render.py quads (y up)."""
    out = []
    th, tw = tex.shape[:2]
    for face in faces:
        c = [np.array([p[0], -p[1], p[2]]) for p in face]
        uv = [np.array((p[3], p[4])) for p in face]
        n = -np.cross(c[1] - c[0], c[3] - c[0])
        if np.linalg.norm(n) < 1e-9:
            n = -np.cross(c[2] - c[0], c[1] - c[0])
        n = n / max(1e-6, np.linalg.norm(n))
        shade = 1.0 if bright else 0.55 + 0.45 * max(0, n[1]) + 0.25 * max(0, -n[0]) + 0.2 * max(0, -n[2])
        for i in range(steps):
            for j in range(steps):
                a, b, p, q = i / steps, (i + 1) / steps, j / steps, (j + 1) / steps

                def at(s, r, arr):
                    top = arr[0] + (arr[1] - arr[0]) * s
                    bot = arr[3] + (arr[2] - arr[3]) * s
                    return top + (bot - top) * r
                pts = [at(a, p, c), at(b, p, c), at(b, q, c), at(a, q, c)]
                mu = at((a + b) / 2, (p + q) / 2, uv)
                col = tex[min(th - 1, max(0, int(mu[1] * th))), min(tw - 1, max(0, int(mu[0] * tw)))].copy()
                col[:3] = np.minimum(255, col[:3] * min(1.0, shade))
                col[3] *= alpha
                out.append((pts, n, col))
    return out


def arm_quads():
    """A Steve right arm: skin at the hand, a teal sleeve above (y down, as the dump)."""
    out = []
    for (y0, y1, col) in ((-2, 4.2, (60, 170, 170, 255)), (4.2, 10, (200, 150, 120, 255))):
        x0, x1, z0, z1 = -3, 1, -2, 2
        faces = [
            [(x1, y0, z0), (x0, y0, z0), (x0, y1, z0), (x1, y1, z0)],
            [(x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)],
            [(x0, y0, z0), (x0, y0, z1), (x0, y1, z1), (x0, y1, z0)],
            [(x1, y0, z1), (x1, y0, z0), (x1, y1, z0), (x1, y1, z1)],
            [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)],
        ]
        tex = np.zeros((2, 2, 4))
        tex[:, :] = col
        out += mesh_quads([[(*p, .5, .5) for p in f] for f in faces], tex)
    return out


def dump(classes, face, age, start, seed):
    text = subprocess.run(['java', '-cp', classes, 'DieDump', str(face), str(age), str(start), str(seed)],
                          capture_output=True, text=True, check=True).stdout
    return json.loads(text)


def in_hand(classes, luck, hex_, face, age, start, size):
    data = dump(classes, face, age, start, 3)
    tex = np.asarray(Image.open(ASSETS / 'textures/item/wheel_of_fortune_model.png').convert('RGBA')).astype(float)
    lit = mesh_quads(data['lit'], tinted(tex, body(luck, hex_)))
    strength = max(luck, hex_) / 200
    flash = data['flash']
    pip = pips(luck, hex_)
    pip = pip + (255 - pip) * .55 * flash
    glow = mesh_quads(data['glow'], tinted(tex, pip), alpha=min(1, .6 + .35 * strength + .4 * flash), bright=True)
    scene = arm_quads() + lit + glow
    centre = np.array([-1, -10.5, -2.5])
    yaw, pitch = 140, 15
    img = render.draw(scene, yaw, pitch, centre, size / 17, size)
    return img


def over(base, top):
    arr, o = np.asarray(base).astype(float), np.asarray(top).astype(float)
    mask = np.any(np.abs(o[:, :, :3] - BG) > 3, axis=2)
    arr[mask] = o[mask]
    return Image.fromarray(arr.astype(np.uint8))


def item(luck, hex_, size):
    layers = item_quads(luck, hex_)
    allp = np.array([p for pts, _, _ in layers[0] for p in pts])
    lo, hi = allp.min(0), allp.max(0)
    centre, scale = (lo + hi) / 2, size * .8 / np.linalg.norm(hi - lo)
    img = render.draw(layers[0], 180 + 38, -28, centre, scale, size)
    for layer in layers[1:]:
        img = over(img, render.draw(layer, 180 + 38, -28, centre, scale, size))
    return img


def main():
    classes, out = sys.argv[1], sys.argv[2]
    cell = 260
    sheet = Image.new('RGBA', (cell * 5, cell * 2 + 48), (30, 30, 34, 255))
    d = ImageDraw.Draw(sheet)
    for i, (luck, hex_, label) in enumerate(((0, 0, 'item: plain'), (200, 0, 'item: 200 Luck'), (0, 200, 'item: 200 Hex'),
                                              (200, 200, 'item: 200 Luck + 200 Hex'))):
        sheet.paste(item(luck, hex_, cell), (i * cell, 20))
        d.text((i * cell + 4, 4), label, fill=(220, 220, 220, 255))
    views = [(0, 0, 1, 300, -1, 'in hand, idle (1 on top)'),
             (60, 0, 6, 112, 100, 'tossed, mid-roll'),
             (60, 0, 6, 125, 100, 'landed on 6, pips flash'),
             (200, 0, 5, 300, -1, 'in hand, 200 Luck'),
             (0, 200, 2, 300, -1, 'in hand, 200 Hex')]
    for i, (luck, hex_, face, age, start, label) in enumerate(views):
        sheet.paste(in_hand(classes, luck, hex_, face, age, start, cell), (i * cell, cell + 48))
        d.text((i * cell + 4, cell + 30), label, fill=(220, 220, 220, 255))
    sheet.save(out)
    print('wrote', out)


if __name__ == '__main__':
    main()
