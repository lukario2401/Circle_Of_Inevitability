"""Remake every Blade Of Fate (Goddess of Fate pathway) asset.

python3 tools/model_gen/blade_of_fate/generate.py src/main/resources/assets/circle_of_inevitability
python3 tools/model_gen/blade_of_fate/generate.py <assets> --only models,icons     just those parts
python3 tools/model_gen/blade_of_fate/generate.py <assets> --preview /tmp/bof       also an icon contact sheet there

Parts: models and models2 (with their plates from pictures.py and pictures2.py, materials from textures.py), icons, icons2 and sounds
(sounds.py, needs ffmpeg). Drawing: art.py; building: kit.py (boxes) and sculpt.py (figures, cloth). Pillow and numpy. A script for later keys (models3.py...) needs
its name in PARTS and a main(assets).
"""
import argparse
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

PARTS = ('models', 'models2', 'models3', 'icons', 'icons2', 'icons3', 'sounds')

if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('assets', help='src/main/resources/assets/circle_of_inevitability')
    parser.add_argument('--only', default=','.join(PARTS), help='comma-separated parts: ' + ', '.join(PARTS))
    parser.add_argument('--preview', default=None, help='a folder for the icon contact sheet')
    args = parser.parse_args()
    if args.preview:
        os.makedirs(args.preview, exist_ok=True)
    for part in args.only.split(','):
        part = part.strip()
        module = __import__(part)
        extra = [os.path.join(args.preview, part + '.png')] if part.startswith('icons') and args.preview else []
        print(f'{part}: {len(module.main(args.assets, *extra))} files')
