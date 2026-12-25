"""Remake every picture of the Chaos Primogenitor pathway: wheel icons, the HUD icon, the small pictures and the items.

python3 tools/model_gen/chaos_primogenitor_pictures/generate.py src/main/resources/assets/circle_of_inevitability
python3 tools/model_gen/chaos_primogenitor_pictures/generate.py <assets> --only icons,items       just those parts
python3 tools/model_gen/chaos_primogenitor_pictures/generate.py <assets> --preview /tmp/sheets    also contact sheets: enlarged, and at the
                                                                                                  sizes the game shows, on dark and on light

Parts: icons (icons.py: the wheels, the HUD icon), pictures (pictures.py: Life, children, seeds, herbs, bottles, words, summons, kinds of
Paramita, natures, restrictions of the world, sins, orders, marks), items (items.py: herbs, bottles, nest and egg in the hand). What they
share, the colours and the shapes: brush.py. Pillow and numpy. The models and effects of the Pathway: ../chaos_primogenitor.
"""
import argparse
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
if HERE not in sys.path:
    sys.path.insert(0, HERE)

from PIL import Image, ImageDraw  # noqa: E402

PARTS = ('icons', 'pictures', 'items')


def wall(images, zoom, columns, sizes=(32, 54), back=(52, 54, 60, 255), light=(200, 196, 186, 255), gap=8):
    """A contact sheet of (name, picture): each enlarged, and beside it at the sizes (in pixels of the screen) the game shows it, on dark and light."""
    big = max(i.size[0] for _, i in images) * zoom
    side = 2 * max(sizes) + 14
    w, h = big + side + gap, max(big, sum(sizes) + 4 * len(sizes) + 4) + 20
    out = Image.new('RGBA', (columns * w + gap, -(-len(images) // columns) * h + gap), back)
    d = ImageDraw.Draw(out)
    for n, (name, im) in enumerate(images):
        x, y = n % columns * w + gap, n // columns * h + gap
        k = big // im.size[0]
        out.alpha_composite(im.resize((im.size[0] * k, im.size[1] * k), Image.NEAREST), (x, y))
        d.rectangle((x + big + 6 + max(sizes) + 4, y, x + big + side - 2, y + sum(sizes) + 4 * len(sizes)), fill=light)
        top = y + 2
        for z in sizes:
            small = im.resize((z, z), Image.NEAREST)
            out.alpha_composite(small, (x + big + 6, top))
            out.alpha_composite(small, (x + big + max(sizes) + 12, top))
            top += z + 4
        d.text((x, y + max(big, sum(sizes) + 8) + 2), name, fill=(235, 228, 216, 255))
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
