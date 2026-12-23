"""Remake every Second Law asset.

python3 tools/model_gen/second_law/generate.py src/main/resources/assets/circle_of_inevitability
python3 tools/model_gen/second_law/generate.py <assets> --only icons,traits        just those parts
python3 tools/model_gen/second_law/generate.py <assets> --preview /tmp/second_law  also contact sheets of the pictures there

Parts: build_models (the models with their textures and particles: models.py, textures.py, kit.py, particles.py), icons (the
wheels, the HUD icon, the Colonies counter), traits (symptoms, samples, ways to travel, menu pictures) and sounds (needs
ffmpeg). Drawing for the pictures: art.py. Pillow and numpy. A new script needs its name in PARTS and a main(assets).
"""
import argparse
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

PARTS = ('build_models', 'icons', 'traits', 'sounds')
PICTURES = ('icons', 'traits')              # these can draw a contact sheet

if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('assets', help='src/main/resources/assets/circle_of_inevitability')
    parser.add_argument('--only', default=','.join(PARTS), help='comma-separated parts: ' + ', '.join(PARTS))
    parser.add_argument('--preview', default=None, help='a folder for the contact sheets')
    args = parser.parse_args()
    if args.preview:
        os.makedirs(args.preview, exist_ok=True)
    for part in args.only.split(','):
        part = part.strip()
        module = __import__(part)
        extra = [os.path.join(args.preview, part + '.png')] if part in PICTURES and args.preview else []
        print(f'{part}: {len(module.main(args.assets, *extra))} files')
