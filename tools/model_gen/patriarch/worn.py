"""Looks at the roles and the other worn pieces on a plain player.  python3 tools/model_gen/patriarch/worn.py out.png"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from PIL import Image, ImageDraw  # noqa: E402

from look import look, names  # noqa: E402

K = .9375


def role(name, yaw_views=(35, 145)):
    items = [look.Body()]
    for part, at in (('head', (0, 2 * K, 0)), ('body', (0, 0, 0))):
        got = names([f'=stage/role_{name}_{part}'])
        if got:
            items.append(look.Item(got[0], at=at, scale=K, lit=False))
    pics = []
    for yaw in yaw_views:
        import math
        a = math.radians(yaw)
        eye = (math.sin(a) * 4.2, 2.0, math.cos(a) * 4.2)
        pics.append(look.scene(items, eye, (0, 1.2, 0), (240, 320), 40))
    return pics


if __name__ == '__main__':
    roles = ('serpent', 'wolf', 'cat', 'goat', 'spider', 'dolphin', 'soldier', 'doctor', 'merchant', 'nobody', 'someone', 'dead')
    out = Image.new('RGB', (4 * 480, 3 * 334), (30, 30, 34))
    d = ImageDraw.Draw(out)
    for i, r in enumerate(roles):
        x, y = i % 4 * 480, i // 4 * 334
        for j, p in enumerate(role(r)):
            out.paste(p, (x + j * 240, y + 14))
        d.text((x + 4, y + 1), r, fill=(230, 230, 230))
    out.save(sys.argv[1])
