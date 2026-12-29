"""Remake the models and textures of the new Black Emperor pathway.

python3 tools/model_gen/black_emperor_pathway/generate.py src/main/resources/assets/circle_of_inevitability
python3 tools/model_gen/black_emperor_pathway/generate.py <assets> --models "lawyer/gavel signs"     only those (a shelf, or a shelf/beginning; =name: just that one)

Shelves: signs (meters and marks over a head: signs.py), one for each key: lawyer, barbarian, briber, baron, mentor, earl, then entropy (key 7,
Sequence 2 and 1), emperor (key 7, Sequence 0) and forms (the Mythical Forms). Pillow and numpy.
Looks at them without the game: look.py; in the game: /blackemperorfx.
The assets also get black_emperor_models.txt (every model, its frames and size, and the sets), which BlackEmperorModels.java reads.
"""
import argparse
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)


def models(assets, only=()):
    import kit
    import textures  # noqa: F401  its materials come first: their places on the shared picture stay the same
    import emblems  # noqa: F401
    for script in kit.SHELF_ORDER:
        if os.path.exists(os.path.join(HERE, script + '.py')):
            __import__(script)
    out = []
    for shelf in kit.SHELF_ORDER:
        wanted = [o.partition('/')[2] for o in only if o.partition('/')[0] == shelf]
        if (wanted or not only) and kit.SHELVES.get(shelf):
            out += kit.write(assets, shelf, [w for w in wanted if w])
    return out


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('assets', help='src/main/resources/assets/circle_of_inevitability')
    parser.add_argument('--models', default='', help='only the shelves or models named')
    args = parser.parse_args()
    print(f'{len(models(args.assets, args.models.split()))} files')
