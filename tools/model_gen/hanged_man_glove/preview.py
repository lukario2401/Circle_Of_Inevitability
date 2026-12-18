"""A preview sheet of The Hanged Man's glove, without the game.

Row 1: the item model (inventory, dropped, item frame) from three sides, empty (dim) and full (33 souls, bright).
Row 2: the glove worn on a (Steve) right arm in third person, empty and full, and the first-person glove.

Run from the repository root after compiling GloveDump (its javac line is at its top):
    python tools/model_gen/hanged_man_glove/preview.py /tmp/glove-dump out.png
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
TINT_ZONES = [(16, 16), (32, 16), (16, 32)]           # eye, veins, veins_hand (GloveShape / glove.py ZONES)


def colour(souls):
    """HangedManGlow.colour, copied: ash teal (0) to soul cyan (33)."""
    t = max(0, min(33, souls)) / 33
    lo, hi = (0x5E, 0x7F, 0x7C), (0x7C, 0xFF, 0xEE)
    return tuple(lo[i] + (hi[i] - lo[i]) * t for i in range(3))


def texture(souls):
    img = np.asarray(Image.open(ASSETS / 'textures/item/hanged_man_model.png').convert('RGBA')).astype(float)
    tinted = img.copy()
    c = np.array(colour(souls)) / 255
    for x, y in TINT_ZONES:
        tinted[y:y + 16, x:x + 16, :3] *= c
    return tinted


def item_quads(souls):
    model = json.loads((ASSETS / 'models/item/hanged_man.json').read_text())
    return render.quads(model, {'#all': texture(souls)})


def mesh_quads(faces, tex, alpha=1.0, bright=False, steps=4):
    """GloveDump faces (arm pixels, y down) -> render.py quads (y up)."""
    out = []
    th, tw = tex.shape[:2]
    for face in faces:
        c = [np.array([p[0], -p[1], p[2]]) for p in face]
        uv = [(p[3], p[4]) for p in face]
        n = -np.cross(c[1] - c[0], c[3] - c[0])         # the y flip turned the winding over
        n = n / max(1e-6, np.linalg.norm(n))
        shade = 1.0 if bright else 0.55 + 0.45 * abs(n[1]) + 0.25 * max(0, -n[0]) + 0.15 * max(0, -n[2])
        for i in range(steps):
            for j in range(steps):
                a, b, p, q = i / steps, (i + 1) / steps, j / steps, (j + 1) / steps

                def at(s, r, arr):
                    top = arr[0] + (arr[1] - arr[0]) * s
                    bot = arr[3] + (arr[2] - arr[3]) * s
                    return top + (bot - top) * r
                pts = [at(a, p, c), at(b, p, c), at(b, q, c), at(a, q, c)]
                uvs = [np.array(x) for x in uv]
                mu = at((a + b) / 2, (p + q) / 2, uvs)
                px = min(tw - 1, max(0, int(mu[0] * tw)))
                py = min(th - 1, max(0, int(mu[1] * th)))
                col = tex[py, px].copy()
                col[:3] = np.minimum(255, col[:3] * min(1.0, shade))
                col[3] *= alpha
                out.append((pts, n, col))
    return out


def arm_quads():
    """A Steve arm: skin below, a teal sleeve above (y down, as GloveShape)."""
    def box(x0, y0, z0, x1, y1, z1, col):
        faces = [
            [(x1, y0, z0), (x0, y0, z0), (x0, y1, z0), (x1, y1, z0)],
            [(x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)],
            [(x0, y0, z0), (x0, y0, z1), (x0, y1, z1), (x0, y1, z0)],
            [(x1, y0, z1), (x1, y0, z0), (x1, y1, z0), (x1, y1, z1)],
        ]
        return [[(*p, .5, .5) for p in f] for f in faces], col
    out = []
    for (faces, col) in (box(-3, -2, -2, 1, 4.2, 2, (60, 170, 170, 255)),):
        tex = np.zeros((2, 2, 4))
        tex[:, :] = col
        out += mesh_quads(faces, tex)
    return out


def dump(classes, mode, sway):
    text = subprocess.run(['java', '-cp', classes, 'GloveDump', mode, str(sway)], capture_output=True, text=True,
                          check=True).stdout
    return json.loads(text)


def worn(classes, souls, mode, yaw, pitch, size, glove_only=False):
    data = dump(classes, mode, .5)
    tex = texture(souls)
    q = ([] if glove_only else arm_quads()) + mesh_quads(data['glove'], tex)
    level = souls / 33
    glow = mesh_quads(data['glow'], tex, alpha=.35 + .65 * level, bright=True)
    allp = np.array([p for pts, _, _ in q for p in pts])
    lo, hi = allp.min(0), allp.max(0)
    center = (lo + hi) / 2
    scale = size * .8 / np.linalg.norm(hi - lo)
    base = render.draw(q, yaw, pitch, center, scale, size)
    over = render.draw(glow, yaw, pitch, center, scale, size)
    # glow drawn over the lit glove where it is not hidden behind it (rough: the glow faces sit on the outside)
    arr, o = np.asarray(base).astype(float), np.asarray(over).astype(float)
    bg = np.array([48, 52, 60])
    mask = np.any(np.abs(o[:, :, :3] - bg) > 3, axis=2)
    arr[mask, :3] = np.minimum(255, arr[mask, :3] * .55 + o[mask, :3] * .75)
    return Image.fromarray(arr.astype(np.uint8))


def main():
    classes, out = sys.argv[1], sys.argv[2]
    cell = 240
    sheet = Image.new('RGBA', (cell * 6, cell * 2 + 40), (30, 30, 34, 255))
    d = ImageDraw.Draw(sheet)
    for si, souls in enumerate((0, 33)):
        q = item_quads(souls)
        allp = np.array([p for pts, _, _ in q for p in pts])
        lo, hi = allp.min(0), allp.max(0)
        center, scale = (lo + hi) / 2, cell * .8 / np.linalg.norm(hi - lo)
        for vi, (yaw, pitch) in enumerate(((150, 15), (210, 15), (-30, 15))):
            sheet.paste(render.draw(q, yaw, pitch, center, scale, cell), ((si * 3 + vi) * cell, 20))
        d.text((si * 3 * cell + 4, 4), f'item model, {souls} souls', fill=(220, 220, 220, 255))
    views = [(0, 'third', 70, 10, False, 'worn, 0 souls (outer side)'), (33, 'third', 70, 10, False, 'worn, 33 souls'),
             (33, 'third', 140, 10, False, 'worn, 33 souls (back)'), (33, 'third', -60, 10, False, 'worn, 33 souls (inner side)'),
             (16, 'first', 60, 25, True, 'first person, 16 souls'), (33, 'first', 110, -20, True, 'first person, 33 souls')]
    for i, (souls, mode, yaw, pitch, only, label) in enumerate(views):
        sheet.paste(worn(classes, souls, mode, yaw, pitch, cell, only), (i * cell, cell + 40))
        d.text((i * cell + 4, cell + 24), label, fill=(220, 220, 220, 255))
    sheet.save(out)
    print(out)


if __name__ == '__main__':
    main()
