"""The models of keys 5 and 6 and of the Mythical Forms (EverlastingFxHigher: EverlastingFxSecrets, EverlastingFxDoctrines,
EverlastingFxForms), in a folder of their own: models/model_fx/everlasting/higher and textures/model_fx/everlasting/higher. Drawn with the kit of the others (kit.py).

    python3 tools/model_gen/everlasting/higher.py src/main/resources/assets/circle_of_inevitability [name ...]    all, or what begins so
    python3 tools/model_gen/everlasting/higher.py --look out.png name ...                                         each from two sides
    python3 tools/model_gen/everlasting/higher.py --forms folder [4320]                                           the Mythical Forms put together

creatures.py: the eight living Secrets and what they turn into; doctrines.py: the philosophical world; forms.py: the Mythical Forms;
textures_higher.py: what they are painted with. A plate that .moves (moving) is a strip of pictures: the game shows them one after another.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import kit  # noqa: E402

FOLDER = 'everlasting/higher'
MINE, MOVES = {}, {}


def model(fn):
    """Like kit.model, but it goes into this folder."""
    MINE[('higher', fn.__name__.rstrip('_'))] = fn
    return fn


def moving(ticks, smooth=True):
    """Over @plate: the picture is a strip of square or equal pieces, one under the other, each shown for so many ticks."""
    def mark(fn):
        MOVES[fn.__name__] = (ticks, smooth, fn.pieces)
        return fn
    return mark


def pieces(n):
    def mark(fn):
        fn.pieces = n
        return fn
    return mark


def write(assets, only=()):
    import creatures  # noqa: F401
    import doctrines  # noqa: F401
    import forms  # noqa: F401
    others, folder, own = dict(kit.MODELS), kit.FOLDER, kit.OWN
    kit.MODELS.clear()
    kit.MODELS.update(MINE)
    kit.FOLDER, kit.OWN = FOLDER, 'written_higher.txt'
    try:
        made = kit.write(assets, only)
    finally:
        kit.MODELS.clear()
        kit.MODELS.update(others)
        kit.FOLDER, kit.OWN = folder, own
    for path in list(made):
        name = os.path.basename(path)[:-4]
        if path.endswith('.png') and name in MOVES:
            from PIL import Image
            ticks, smooth, n = MOVES[name]
            w, h = Image.open(path).size
            with open(path + '.mcmeta', 'w') as f:
                json.dump({'animation': {'frametime': ticks, 'interpolate': smooth, 'width': w, 'height': h // n}}, f)
            made.append(path + '.mcmeta')
    return made


def main(assets, *only):
    return write(assets, only)


if __name__ == '__main__':
    args = sys.argv[1:]
    sys.modules['higher'] = sys.modules['__main__']                    # the others import it by its name
    if args[0] == '--look':
        import scenes_higher
        scenes_higher.models(args[1], *args[2:])
    elif args[0] == '--forms':
        import scenes_higher
        scenes_higher.forms(*args[1:])
    else:
        print(len(main(*args)), 'files')
