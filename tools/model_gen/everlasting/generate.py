"""Remake the Everlasting models, textures, particles and pictures.

python3 tools/model_gen/everlasting/generate.py src/main/resources/assets/circle_of_inevitability
python3 tools/model_gen/everlasting/generate.py <assets> --only models,particles     just those parts
python3 tools/model_gen/everlasting/generate.py <assets> --preview /tmp/everlasting  also contact sheets of the models and of every effect

Parts: models (models.py and gates.py, with what they are painted with: textures.py, plates.py, kit.py), particles (particles.py: sparks and
the lines of writing), higher and particles_higher (keys 5 and 6 and the Mythical Forms, in a folder of their own), highest (key 7), overlay (the red writing at the edge of the screen), pictures and icons (the pictures of the screens, the wheels and the
HUD). The emblems, the letters and the colours everything shares: emblems.py. Pillow and numpy. A new script needs its name in PARTS and a
main(assets) that returns what it wrote. To see how the effects look in the game without the game: scenes.py.
"""
import argparse
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

PARTS = ('models', 'higher', 'highest', 'particles', 'particles_higher', 'overlay', 'pictures', 'icons')


def models(assets):
    import kit
    import models as _all  # noqa: F401  (registers every model with the kit)
    return kit.write(assets)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('assets', help='src/main/resources/assets/circle_of_inevitability')
    parser.add_argument('--only', default=','.join(PARTS), help='comma-separated parts: ' + ', '.join(PARTS))
    parser.add_argument('--preview', default=None, help='a folder for the contact sheets')
    args = parser.parse_args()
    for part in args.only.split(','):
        part = part.strip()
        made = models(args.assets) if part == 'models' else __import__(part).main(args.assets)
        print(f'{part}: {len(made or [])} files')
    if args.preview:
        import look
        import scenes
        look.sheets(args.preview)
        scenes.main(args.preview)
