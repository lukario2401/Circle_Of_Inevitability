"""Looks at the Tail Devourer models without the game (../blade_of_fate/look.py draws them, as the game places them).

    python3 tools/model_gen/tail_devourer/look.py out_folder            contact sheets of every model, each from two sides
    python3 tools/model_gen/tail_devourer/look.py out.png jaws stove    those whose name begins so (=stove: only that one)
    python3 tools/model_gen/tail_devourer/look.py --big out.png stove   the same, each from three sides, large
    python3 tools/model_gen/tail_devourer/look.py --scenes out_folder [name ...]   the effects as they stand in the game (scenes.py)
"""
import glob
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import numpy as np  # noqa: E402
from PIL import Image, ImageDraw  # noqa: E402

from kit import FOLDER, borrow  # noqa: E402

look = borrow('look')
Body, scene, rot, move = look.Body, look.scene, look.rot, look.move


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


def _faces(self, faces=look.Item.faces):
    """A .mirrored() model shows its faces from outside too, as ModelFxRenderer draws it."""
    turned = np.linalg.det(self.m[:3, :3]) < 0
    for c, uv, tex, tint, lit in faces(self):
        yield (np.array([c[1], c[0], c[1] + c[2] - c[0]]), uv[[2, 1, 0, 3]], tex, tint, lit) if turned else (c, uv, tex, tint, lit)


look.Item.faces = _faces


def Item(name, *a, **kw):
    """lit: .unshaded() in the game. Default False = .glow() only."""
    kw.setdefault('lit', False)
    return look.Item(FOLDER + '/' + name, *a, **kw)


def names(*starts):
    files = sorted(os.path.relpath(f, os.path.join(look.ASSETS, 'models/model_fx', FOLDER))[:-5]
                   for f in glob.glob(os.path.join(look.ASSETS, 'models/model_fx', FOLDER, '**/*.json'), recursive=True))
    fits = lambda f, s: f == s[1:] if s.startswith('=') else f.startswith(s)
    return [FOLDER + '/' + f for f in files if not starts or any(fits(f, s) for s in starts)]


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
    elif args[0] == '--big':
        look.sheet(names(*args[2:]), 3, 420, ((-28, 14), (62, 10), (180, 40))).save(args[1])
    elif args[0].endswith('.png'):
        look.sheet(names(*args[1:]), 6, 250, ((-30, 18), (150, 18))).save(args[0])
    else:
        sheets(args[0])
