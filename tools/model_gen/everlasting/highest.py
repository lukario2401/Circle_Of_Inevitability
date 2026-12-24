"""The models of key 7 and of Sequence 0 (EverlastingFxHighest: EverlastingFxLetters, EverlastingFxHearts, EverlastingFxCreeds, EverlastingFxSky),
in a folder of their own: models/model_fx/everlasting/highest and textures/model_fx/everlasting/highest. Drawn with the kit of the others (kit.py).

    python3 tools/model_gen/everlasting/highest.py src/main/resources/assets/circle_of_inevitability [name ...]    all, or what begins so
    python3 tools/model_gen/everlasting/highest.py --look out.png name ...                                         each from two sides

letters.py: envelopes, seals, what each of the ten Great Old Ones sends and the halo of a borrowed thought; doors.py: the Formless Door;
bodies.py: a taken body, and what remains of Sequence 0; hearts.py: the True Name, the ear, hearts; creeds.py: tablets and signs. textures_highest.py: what they are painted with.
A plate that .moves (moving) is a strip of pictures: the game shows them one after another.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import kit  # noqa: E402

FOLDER, OWN = 'everlasting/highest', 'written_highest.txt'
SCRIPTS = ('letters', 'bodies', 'doors', 'hearts', 'creeds')
MINE, MOVES = {}, {}


def model(fn):
    """Like kit.model, but it goes into this folder."""
    MINE[('highest', fn.__name__.rstrip('_'))] = fn
    return fn


def named(name, fn):
    """The same for one of a series, made in a loop."""
    fn.__name__ = name
    return model(fn)


def moving(ticks, pieces, smooth=True):
    """Over a function under @plate: its picture is a strip of so many equal pieces, one under the other, each shown for so many ticks."""
    def mark(fn):
        MOVES[fn.__name__] = (ticks, smooth, pieces)
        return kit.plate(fn)
    return mark


def write(assets, only=()):
    for script in SCRIPTS:
        if os.path.exists(os.path.join(os.path.dirname(os.path.abspath(__file__)), script + '.py')):
            __import__(script)
    others, folder, own = dict(kit.MODELS), kit.FOLDER, kit.OWN
    kit.MODELS.clear()
    kit.MODELS.update(MINE)
    kit.FOLDER, kit.OWN = FOLDER, OWN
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
    sys.modules['highest'] = sys.modules['__main__']                   # the others import it by its name
    if args[0] == '--look':
        from look import look
        import glob
        files = sorted(os.path.basename(f)[:-5] for f in glob.glob(os.path.join(look.ASSETS, 'models/model_fx', FOLDER, '*.json')))
        wanted = [FOLDER + '/' + f for one in args[2:] for f in files if (f == one[1:] if one.startswith('=') else f.startswith(one))]
        look.sheet(wanted or [FOLDER + '/' + f for f in files], 8, 240, ((-30, 18), (150, 18))).save(args[1])
    else:
        print(len(main(*args)), 'files')
