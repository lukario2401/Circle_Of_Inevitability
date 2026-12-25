"""Looks at the Chaos Primogenitor models without the game (../tail_devourer/look.py draws them, with this pathway's folder).

    python3 tools/model_gen/chaos_primogenitor/look.py out_folder             contact sheets of every model, each from two sides
    python3 tools/model_gen/chaos_primogenitor/look.py out.png hedge fruit    those whose name begins so (=nest: only that one)
    python3 tools/model_gen/chaos_primogenitor/look.py --big out.png statue   the same, each from the front, the side and behind, large
    python3 tools/model_gen/chaos_primogenitor/look.py --in out.png statue_3  as it looks from its middle: to the front, right, back, left
    python3 tools/model_gen/chaos_primogenitor/look.py --scenes out_folder [name ...]   the effects as they stand in the game (scenes.py)
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import kit  # noqa: E402

theirs = kit.tail('look', kit)
look, Body, scene, rot, move, Item, names, grid = (getattr(theirs, n) for n in ('look', 'Body', 'scene', 'rot', 'move', 'Item', 'names', 'grid'))


def sheets(folder):
    os.makedirs(folder, exist_ok=True)
    every = names()
    for i in range(0, len(every), 21):
        path = os.path.join(folder, f'models_{i // 21 + 1}.png')
        look.sheet(every[i:i + 21], 6, 250, ((-30, 18), (150, 18))).save(path)
        print(path)


def inside(path, *starts):
    pics, labels = [], []
    for name in names(*starts):
        for way, at in (('front', (0, -.1, -1)), ('right', (-1, -.1, 0)), ('back', (0, -.1, 1)), ('left', (1, -.1, 0))):
            eye = (.5, 1.0, .5)
            pics.append(scene([look.Raw(name)], eye, [e + a for e, a in zip(eye, at)], (360, 300), 80))
            labels.append(f'{name.split("/", 1)[1]} inside, {way}')
    grid(pics, 4, labels).save(path)


if __name__ == '__main__':
    args = sys.argv[1:]
    if args[0] == '--scenes':
        import scenes
        scenes.main(*args[1:])
    elif args[0] == '--big':
        look.sheet(names(*args[2:]), 3, 420, ((-28, 14), (62, 10), (180, 40))).save(args[1])
    elif args[0] == '--in':
        inside(*args[1:])
    elif args[0].endswith('.png'):
        look.sheet(names(*args[1:]), 6, 250, ((-30, 18), (150, 18))).save(args[0])
    else:
        sheets(args[0])
