"""Looks at the Everlasting models without the game (../blade_of_fate/look.py draws them, as the game places them).

    python3 tools/model_gen/everlasting/look.py out_folder            contact sheets of every model, each from two sides
    python3 tools/model_gen/everlasting/look.py out.png gate_ word    those whose name begins so
    python3 tools/model_gen/everlasting/look.py --scenes out_folder [name ...]   the effects as they stand in the game (scenes.py)
"""
import glob
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import numpy as np  # noqa: E402
from PIL import Image, ImageDraw  # noqa: E402

from kit import borrow  # noqa: E402

look = borrow('look')
Body, scene, rot, move = look.Body, look.scene, look.rot, look.move
FOLDER = 'everlasting'


def _texture(ref, still=look.texture):
    """Of a picture that moves (a strip with a .mcmeta) the first piece."""
    if ref not in look._textures:
        path = os.path.join(look.ASSETS, 'textures', ref.split(':')[1] + '.png.mcmeta')
        if os.path.exists(path):
            with open(path) as f:
                high = json.load(f)['animation'].get('height')
            if high:
                look._textures[ref] = still(ref)[:high]
    return still(ref)


look.texture = _texture
K = .9375                                                              # a player's model is this much smaller than 16 to the block


def Item(name, *a, **kw):
    """lit: .unshaded() in the game. Default False = .glow() only."""
    kw.setdefault('lit', False)
    return look.Item(FOLDER + '/' + name, *a, **kw)


def names(*starts):
    files = sorted(os.path.basename(f)[:-5] for f in glob.glob(os.path.join(look.ASSETS, 'models/model_fx', FOLDER, '*.json')))
    return [FOLDER + '/' + f for f in files if not starts or any(f.startswith(s) for s in starts)]


class Line:
    """A SlashFx line or arc (particle slash): points, width in blocks, colour, and a picture along it. Turned to the eye unless flat."""

    def __init__(self, pts, width, color, pic=None, eye=None, flat=False):
        self.pts, self.width, self.color, self.eye, self.flat = [np.array(p, float) for p in pts], width, color, eye, flat
        self.tex = np.ones((8, 8, 4), np.float32) if pic is None else np.asarray(Image.open(os.path.join(look.ASSETS, 'textures/particle', pic + '.png')).convert('RGBA')).astype(np.float32) / 255

    def faces(self):
        c = np.array([(self.color >> s & 255) / 255 for s in (16, 8, 0, 24)], np.float32)
        n = len(self.pts) - 1
        for i in range(n):
            a, b = self.pts[i], self.pts[i + 1]
            across = np.cross(b - a, (0, 1, 0) if self.flat else (a + b) / 2 - np.array(self.eye, float))
            across = across / max(1e-6, np.linalg.norm(across)) * self.width / 2
            for s in (1, -1):
                uv = np.array([0, i / n, 1, (i + 1) / n])
                yield np.array([a - across * s, a + across * s, b - across * s]), uv, _turned(self.tex, s), c, True


def _turned(tex, s):
    t = np.transpose(tex, (1, 0, 2))                                   # runs along v
    return t if s > 0 else t[:, ::-1]


def grid(pics, columns, labels=None):
    w, h = pics[0].size
    out = Image.new('RGB', (columns * w, -(-len(pics) // columns) * (h + 14)), (30, 30, 34))
    d = ImageDraw.Draw(out)
    for i, p in enumerate(pics):
        x, y = i % columns * w, i // columns * (h + 14)
        out.paste(p, (x, y + 14))
        if labels:
            d.text((x + 4, y + 1), labels[i], fill=(220, 220, 225))
    return out


def sheets(folder):
    """models_1.png ...: every model from two sides, 21 to a sheet."""
    os.makedirs(folder, exist_ok=True)
    every = names()
    for i in range(0, len(every), 21):
        path = os.path.join(folder, f'models_{i // 21 + 1}.png')
        look.sheet(every[i:i + 21], 6, 250, ((-30, 18), (150, 18))).save(path)
        print(path)


if __name__ == '__main__':
    args = sys.argv[1:]
    if args[0] == '--scenes':
        import scenes
        scenes.main(*args[1:])
    elif args[0].endswith('.png'):
        look.sheet(names(*args[1:]), 6, 250, ((-30, 18), (150, 18))).save(args[0])
    else:
        sheets(args[0])
