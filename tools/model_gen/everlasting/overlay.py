"""The red writing that creeps in over the edge of the screen while the Ravings are loud: textures/gui/everlasting/ravings_edge_1..3.png
(EverlastingFx.ravingsLoud shows them; 1 from 85, 2 from 91, 3 from 96). Stretched over the whole screen, so nothing in them has a shape
that must stay round. The middle stays clear: 1 reaches a tenth of the way in, 3 not quite a quarter.

    python3 tools/model_gen/everlasting/overlay.py src/main/resources/assets/circle_of_inevitability [preview.png]
"""
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import emblems  # noqa: E402
from textures import Ink, blur, soft_noise  # noqa: E402

W, H = 480, 270
FOLDER = 'textures/gui/everlasting'
REACH = {1: 46, 2: 74, 3: 108}                                         # pixels the longest line runs in from the side
ROW = 13                                                               # from one line of writing to the next
BRIGHT, RED, DARK = (255, 122, 112), (194, 58, 72), (34, 6, 16)


def _lines(reach, seed):
    """Lines of writing run in from the left and the right like something written in a hurry, and hang from above and below."""
    ink = Ink(W, H, units=(W, H), big=2)
    rnd = np.random.RandomState(seed)
    for side in (0, 1):
        for n in range(H // ROW + 1):
            y = n * ROW + 5 + rnd.rand() * 4
            middle = abs(y / H - .5) * 2                               # it comes further in at the corners
            long = reach * (.35 + .4 * middle ** 1.5 + .45 * rnd.rand() ** 1.6)
            letters = max(1, int(long / 9))
            slope = (rnd.rand() - .5) * .16
            for i, w in enumerate(emblems.words(seed * 100 + side * 50 + n, letters + 1)[:letters]):
                x = 3 + i * 9
                k = 1.0 - .35 * i / letters                            # smaller toward its end
                if w >= 0:
                    emblems.glyph(ink, w, x if side == 0 else W - x, y + slope * x, k, 1.7, (rnd.rand() - .5) * 26)
    for side in (0, 1):
        for n in range(W // 11 + 1):
            x = n * 11 + 4 + rnd.rand() * 4
            middle = abs(x / W - .5) * 2
            long = reach * .62 * (.2 + .4 * middle ** 1.5 + .5 * rnd.rand() ** 2)
            letters = max(1, int(long / 10))
            for i, w in enumerate(emblems.words(seed * 100 + 200 + side * 60 + n, letters + 1)[:letters]):
                y = 4 + i * 10.5
                if w >= 0:
                    emblems.glyph(ink, w, x + math.sin(i * 1.3 + n) * 1.6, y if side == 0 else H - y, 1.0 - .35 * i / letters, 1.7, (rnd.rand() - .5) * 24)
    return ink.mask


def edge(level):
    reach = REACH[level]
    y, x = np.mgrid[0:H, 0:W] + .5
    inset = np.minimum(np.minimum(x, W - x), np.minimum(y, H - y) * 1.3) + (soft_noise(W, H, 5, 6 + level, False) - .5) * reach * .5
    near = np.clip(1 - inset / (reach * 1.05), 0, 1)                   # 1 at the edge of the screen
    ink = _lines(reach, 7 + level)
    halo = np.clip(blur(ink, 2.2) * 1.5, 0, 1)
    out = np.zeros((H, W, 4))
    dark = np.clip(near ** 1.6 * (.42 + .12 * level) + halo * .42, 0, .8)
    letters = np.clip(ink, 0, 1) * np.clip(.35 + near * 1.3, 0, 1)
    hot = np.clip(near * 1.1, 0, 1)[..., None]
    red = np.array(RED) * (1 - hot * .45) + np.array(BRIGHT) * hot * .45
    a = letters + dark * (1 - letters)
    out[..., :3] = (red * letters[..., None] + np.array(DARK) * (dark * (1 - letters))[..., None]) / np.maximum(a, 1e-6)[..., None]
    out[..., 3] = a * 255
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), 'RGBA')


def main(assets, preview=None):
    folder = os.path.join(assets, FOLDER)
    os.makedirs(folder, exist_ok=True)
    made = []
    for level in REACH:
        path = os.path.join(folder, f'ravings_edge_{level}.png')
        edge(level).save(path, optimize=True)
        made.append(path)
    if preview:
        sheet = Image.new('RGB', (W, H * len(made)))
        for n, path in enumerate(made):
            ground = Image.new('RGB', (W, H), (110, 140, 120))
            ground.paste((60, 84, 52), (0, H // 2, W, H))
            top = Image.open(path)
            ground.paste(top, (0, 0), top)
            sheet.paste(ground, (0, n * H))
        sheet.save(preview)
    return made


if __name__ == '__main__':
    print('\n'.join(main(*sys.argv[1:3])))
