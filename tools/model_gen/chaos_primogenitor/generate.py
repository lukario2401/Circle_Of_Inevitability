"""Remake the Chaos Primogenitor models, textures and particles.

python3 tools/model_gen/chaos_primogenitor/generate.py src/main/resources/assets/circle_of_inevitability
python3 tools/model_gen/chaos_primogenitor/generate.py <assets> --only models,particles     just those parts
python3 tools/model_gen/chaos_primogenitor/generate.py <assets> --only models --models "hedge =nest"    just what begins so (=: only that one)
python3 tools/model_gen/chaos_primogenitor/generate.py <assets> --preview /tmp/chaos        also contact sheets of the models and of every effect

Parts: models (villainy.py: key 1; garden.py: key 2; spells.py: key 3; seeds.py: seeds, children, nests; giving.py: the Life group of key 4;
painted with textures.py, built with kit.py) and particles (particles.py: sparks and lines). Later keys: their own script in SCRIPTS and their
own shelf ('higher', 'highest'). Pillow and numpy. How the effects look in the game, without the game: scenes.py.
"""
import argparse
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

PARTS = ('models', 'particles')
SCRIPTS = ('villainy', 'garden', 'spells', 'seeds', 'giving', 'banshee', 'summons', 'wilderness', 'mother', 'forms', 'reality', 'endless', 'sins', 'universe')
SHELVES = ('', 'higher', 'highest', 'forms')


def models(assets, only=()):
    import kit
    import textures  # noqa: F401  its materials come first: their places on the shared picture stay the same
    for script in SCRIPTS:                                             # registers every model with the kit
        if os.path.exists(os.path.join(os.path.dirname(os.path.abspath(__file__)), script + '.py')):
            __import__(script)
    out = []
    for shelf in SHELVES:
        wanted = [o.partition('/')[2] if shelf else o for o in only if ('/' in o) == bool(shelf) and (not shelf or o.startswith(shelf + '/'))]
        if (wanted or not only) and kit.SHELVES.get(shelf):            # --models "higher/wing hedge": a shelf before its models
            out += kit.write(assets, shelf, wanted)
    return out


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('assets', help='src/main/resources/assets/circle_of_inevitability')
    parser.add_argument('--only', default=','.join(PARTS), help='comma-separated parts: ' + ', '.join(PARTS))
    parser.add_argument('--models', default='', help='only the models whose names begin so')
    parser.add_argument('--preview', default=None, help='a folder for the contact sheets')
    args = parser.parse_args()
    for part in args.only.split(','):
        part = part.strip()
        made = models(args.assets, args.models.split()) if part == 'models' else __import__(part).main(args.assets)
        print(f'{part}: {len(made or [])} files')
    if args.preview:
        import look
        import scenes
        look.sheets(args.preview)
        scenes.main(args.preview)
