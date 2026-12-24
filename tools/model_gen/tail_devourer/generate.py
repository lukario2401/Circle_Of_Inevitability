"""Remake the Tail Devourer models, textures and particles.

python3 tools/model_gen/tail_devourer/generate.py src/main/resources/assets/circle_of_inevitability
python3 tools/model_gen/tail_devourer/generate.py <assets> --only models,particles     just those parts
python3 tools/model_gen/tail_devourer/generate.py <assets> --only models --models "jaws stove"    just what begins so
python3 tools/model_gen/tail_devourer/generate.py <assets> --preview /tmp/tail         also contact sheets of the models and of every effect

Parts: models (maw.py: mouths and teeth; street.py: keys 1 to 3; kitchen.py: key 4; painted with textures.py, built with kit.py; shelf 'higher',
keys 5 and 6 and the Mythical Forms: beasts.py: heads and necks; forms.py: the forms; deep.py: maelstrom, fin; painted with skins.py; shelf
'highest', key 7 and Sequence 0: things.py: every rule and concept, carved with carve.py; feast.py: the sky that is a mouth, the box, the ring of teeth) and particles
(particles.py: sparks and lines). Pillow and numpy. How the effects look in the game, without the game: scenes.py.
"""
import argparse
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

PARTS = ('models', 'particles')
SCRIPTS = ('maw', 'street', 'kitchen', 'beasts', 'forms', 'deep', 'things', 'feast')


def models(assets, only=()):
    import kit
    for script in SCRIPTS:                                             # registers every model with the kit
        if os.path.exists(os.path.join(os.path.dirname(os.path.abspath(__file__)), script + '.py')):
            __import__(script)
    out = []
    for shelf in ('', 'higher', 'highest'):
        wanted = [o.partition('/')[2] if shelf else o for o in only if ('/' in o) == bool(shelf) and (not shelf or o.startswith(shelf + '/'))]
        if wanted or not only:                                         # --models "higher/head_ jaws": a shelf before its models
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
        made = models(args.assets, [n.lstrip('=') for n in args.models.split()]) if part == 'models' else __import__(part).main(args.assets)
        print(f'{part}: {len(made or [])} files')
    if args.preview:
        import look
        import scenes
        look.sheets(args.preview)
        scenes.main(args.preview)
