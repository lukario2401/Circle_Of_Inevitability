"""Looks at the Second Law models without the game (../blade_of_fate/look.py draws them, as the game places them).

    python3 tools/model_gen/second_law/look.py out_folder            contact sheets of every model, each from two sides
    python3 tools/model_gen/second_law/look.py out.png bed stamp_    those whose name begins so
    python3 tools/model_gen/second_law/look.py --scenes out_folder   the effects as they stand round a body in the game
"""
import glob
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import numpy as np  # noqa: E402
from PIL import Image, ImageDraw  # noqa: E402

from kit import borrow  # noqa: E402

look = borrow('look')
Body, scene, rot, move = look.Body, look.scene, look.rot, look.move
K = .9375                                                              # a player's model is this much smaller than 16 to the block


def Item(name, *a, **kw):
    kw.setdefault('lit', False)                                        # nearly all of them are .glow(): shaded, though they glow
    return look.Item('second_law/' + name, *a, **kw)


def names(*starts):
    files = sorted(os.path.basename(f)[:-5] for f in glob.glob(os.path.join(look.ASSETS, 'models/model_fx/second_law/*.json')))
    return ['second_law/' + f for f in files if not starts or any(f.startswith(s) for s in starts)]


class Box:
    """A plain box of a body part: for lying players and beasts."""

    def __init__(self, parts, m):
        self.parts, self.m = parts, m

    def faces(self):
        tex = np.ones((1, 1, 4), np.float32)
        for a, b, c in self.parts:
            for side in ('north', 'south', 'east', 'west', 'up', 'down'):
                p = np.array(look.corners(a, b, side), float) / 16
                yield (self.m[:3, :3] @ p.T).T + self.m[:3, 3], np.array([0, 0, 1, 1.]), tex, np.array([*c, 1], np.float32), False


SHIRT, FLESH, TROUSERS = (.42, .45, .52), (.8, .66, .55), (.25, .27, .33)
PERSON = [((-4, 24, -4), (4, 32, 4), FLESH), ((-4, 12, -2), (4, 24, 2), SHIRT), ((-8, 12, -2), (-4, 24, 2), SHIRT), ((4, 12, -2), (8, 24, 2), SHIRT), ((-4, 0, -2), (4, 12, 2), TROUSERS)]


def sleeper(at=(0, 0, 0), yaw=0.0):
    """A player asleep with no bed under them, as LivingEntityRenderer lays them: the feet are where they stand."""
    m = move(*at) @ rot('y', yaw) @ rot('z', 90) @ rot('y', 270) @ np.diag([K, K, K, 1])
    return Box([(a, b, c) for a, b, c in PERSON], m)


def swimmer(at=(0, 0, 0), yaw=0.0):
    """A player lying on the belly (Pose.SWIMMING), as AvatarRenderer lays them: the head is where they look."""
    m = move(*at) @ rot('y', 180 - yaw) @ rot('x', -90) @ move(0, -1, .3) @ np.diag([K, K, K, 1])
    return Box([(a, b, c) for a, b, c in PERSON], m)


def cow(at=(0, 0, 0), yaw=0.0):
    parts = [((-6, 12, -9), (6, 22, 9), (.36, .27, .2)), ((-4, 16, -15), (4, 24, -9), (.4, .3, .22))]
    parts += [((x, 0, z), (x + 4, 12, z + 4), (.3, .22, .17)) for x in (-6, 2) for z in (-8, 4)]
    return Box(parts, move(*at) @ rot('y', 180 - yaw))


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


if __name__ == '__main__':
    args = sys.argv[1:]
    if args[0] == '--scenes':
        import scenes
        scenes.main(*args[1:])
    elif args[0].endswith('.png'):
        look.sheet(names(*args[1:]), 6, 250, ((-30, 18), (150, 18))).save(args[0])
    else:
        os.makedirs(args[0], exist_ok=True)
        every = names()
        for i in range(0, len(every), 21):
            path = os.path.join(args[0], f'models_{i // 21 + 1}.png')
            look.sheet(every[i:i + 21], 6, 250, ((-30, 18), (150, 18))).save(path)
            print(path)
