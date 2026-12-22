"""Remake every Truth (Chaos Mist / Broker pathway) asset.

python3 tools/model_gen/truth/generate.py src/main/resources/assets/circle_of_inevitability
python3 tools/model_gen/truth/generate.py <assets> --only models,icons     just those parts
python3 tools/model_gen/truth/generate.py <assets> --preview /tmp/truth     also an icon contact sheet there

Parts: models (box models, models.py), pictures (flat picture models, pictures.py), icons (wheel, status and pathway
icons, icons.py), and the same for Sequence 6 to 3 (models2.py) and 2 to 0 (models3.py) with their icons (icons2.py). They need Pillow, the second and third models also numpy.
"""
import argparse
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

PARTS = ('models', 'pictures', 'icons', 'models2', 'models3', 'icons2')

if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('assets', help='src/main/resources/assets/circle_of_inevitability')
    parser.add_argument('--only', default=','.join(PARTS), help='comma-separated parts: ' + ', '.join(PARTS))
    parser.add_argument('--preview', default=None, help='a folder for the icon contact sheet')
    args = parser.parse_args()
    if args.preview:
        os.makedirs(args.preview, exist_ok=True)
    for part in args.only.split(','):
        module = __import__(part.strip())
        extra = [os.path.join(args.preview, part.strip() + '.png')] if part.strip().startswith('icons') and args.preview else []
        print(f'{part}: {len(module.main(args.assets, *extra))} files')
