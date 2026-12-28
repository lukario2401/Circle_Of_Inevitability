"""Remake the Patriarch models and textures.

python3 tools/model_gen/patriarch/generate.py src/main/resources/assets/circle_of_inevitability
python3 tools/model_gen/patriarch/generate.py <assets> --models "street/coin grove"     only those (a shelf, or a shelf/beginning; =name: just that one)

Shelves: street (desires, keys 1, 2, 4: street.py), stage (key 3's roles: stage.py), grove (keys 5, 6: grove.py, treants.py),
ends (how desires end: ends.py), heart (key 7: heart.py), forms (the five Mythical Forms: forms.py). Pillow and numpy.
Looks at them without the game: look.py; in the game: /patriarchfx.
The assets also get patriarch_models.txt (every model, its frames and size), which PatriarchModels.java reads.
"""
import argparse
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

SCRIPTS = ('street', 'stage', 'grove', 'treants', 'ends', 'heart', 'forms')
SHELVES = ('street', 'stage', 'grove', 'ends', 'heart', 'forms')


def models(assets, only=()):
    import kit
    import textures  # noqa: F401  its materials come first: their places on the shared picture stay the same
    import pictures  # noqa: F401
    for script in SCRIPTS:
        if os.path.exists(os.path.join(os.path.dirname(os.path.abspath(__file__)), script + '.py')):
            __import__(script)
    out = []
    for shelf in SHELVES:
        wanted = [o.partition('/')[2] for o in only if o.partition('/')[0] == shelf]
        if (wanted or not only) and kit.SHELVES.get(shelf):
            out += kit.write(assets, shelf, [w for w in wanted if w])
    return out


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('assets', help='src/main/resources/assets/circle_of_inevitability')
    parser.add_argument('--models', default='', help='only the shelves or models named')
    args = parser.parse_args()
    print(f'{len(models(args.assets, args.models.split()))} models')
