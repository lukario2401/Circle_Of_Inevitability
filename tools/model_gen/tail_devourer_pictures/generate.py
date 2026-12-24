"""Remake every picture of the Tail Devourer pathway: wheel icons, the HUD icon, the small pictures and the items.

python3 tools/model_gen/tail_devourer_pictures/generate.py src/main/resources/assets/circle_of_inevitability
python3 tools/model_gen/tail_devourer_pictures/generate.py <assets> --only icons,items       just those parts
python3 tools/model_gen/tail_devourer_pictures/generate.py <assets> --preview /tmp/sheets    also contact sheets, enlarged and at real size

Parts: icons (icons.py: the wheels, the HUD icon), pictures (pictures.py: tastes, rules, concepts, dishes, spices, morsels, counters),
items (items.py: the cuts and the dishes in the hand). What they share, the colours and the shapes: brush.py. Pillow and numpy.
The models and effects of the Pathway: ../tail_devourer.
"""
import argparse
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
if HERE not in sys.path:
    sys.path.insert(0, HERE)

from PIL import Image, ImageDraw  # noqa: E402

PARTS = ('icons', 'pictures', 'items')


def wall(images, zoom, columns, back=(58, 60, 66, 255), gap=8, real=(1, 2)):
    """A contact sheet of (name, picture): each enlarged, and beside it at real size and at the sizes in 'real'."""
    side = max(i.size[0] for _, i in images)
    w, h = side * zoom + gap + side * max(real) + 6, side * zoom + gap + 12
    out = Image.new('RGBA', (columns * w + gap, -(-len(images) // columns) * h + gap), back)
    d = ImageDraw.Draw(out)
    for n, (name, im) in enumerate(images):
        x, y = n % columns * w + gap, n // columns * h + gap
        k = side * zoom // im.size[0]
        out.alpha_composite(im.resize((im.size[0] * k, im.size[1] * k), Image.NEAREST), (x, y))
        top = y
        for z in real:
            out.alpha_composite(im.resize((im.size[0] * z, im.size[1] * z), Image.NEAREST), (x + side * zoom + 4, top))
            top += im.size[1] * z + 4
        d.text((x, y + side * zoom), name, fill=(235, 228, 216, 255))
    return out


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('assets', help='src/main/resources/assets/circle_of_inevitability')
    parser.add_argument('--only', default=','.join(PARTS), help='comma-separated parts: ' + ', '.join(PARTS))
    parser.add_argument('--preview', default=None, help='a folder for the contact sheets')
    args = parser.parse_args()
    if args.preview:
        os.makedirs(args.preview, exist_ok=True)
    for part in args.only.split(','):
        print(f'{part}: {len(__import__(part.strip()).main(args.assets, args.preview))} files')
