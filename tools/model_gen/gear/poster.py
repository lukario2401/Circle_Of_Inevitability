"""One picture of every tier of both, for people: python3 tools/model_gen/gear/poster.py out.png"""
import os
import sys

from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import backpack
import revolver
from gear_kit import round_view


def main(out):
    w, h, gap, head = 760, 520, 16, 64
    img = Image.new('RGB', (3 * w + 4 * gap, 2 * (h + head) + 3 * gap), (22, 23, 28))
    d = ImageDraw.Draw(img)
    big, small = ImageFont.load_default(28), ImageFont.load_default(20)
    says = {('r', 1): 'blued steel, walnut, brass', ('r', 2): 'black and silver, crimson moon', ('r', 3): 'grave iron, a spine for a grip, a bell',
            ('b', 1): 'plain hide, two buckles', ('b', 2): 'oiled leather, bedroll, lantern, maps', ('b', 3): 'midnight leather, gold, the sky inside'}
    for row, (kind, title, make) in enumerate((('r', 'Revolver', revolver.revolver), ('b', 'Backpack', lambda t: backpack.TIERS[t]()))):
        for tier in (1, 2, 3):
            g = make(tier).paint()
            x, y = gap + (tier - 1) * (w + gap), gap + row * (h + head + gap)
            if kind == 'r':
                pic = round_view(g.quads(parts=[n for n, p in g.parts.items() if p.item]), g.image, 62, 16, (w, h), back=(50, 54, 64))
                other = round_view(g.quads(parts=[n for n, p in g.parts.items() if p.item]), g.image, 205, 24, (200, 170), back=(50, 54, 64))
                spot = (w - 206, h - 176)
            else:
                pic = round_view(g.quads(parts=[n for n in g.parts if n != 'straps']), g.image, 148, 20, (w, h), back=(50, 54, 64))
                other = round_view(g.quads(parts=[n for n in g.parts if n != 'slings']), g.image, 25, 15, (190, 210), back=(50, 54, 64))
                spot = (w - 196, h - 216)
            img.paste(pic, (x, y + head))
            img.paste(other, (x + spot[0], y + head + spot[1]))
            d.rectangle([x, y, x + w - 1, y + head - 1], fill=(36, 38, 47))
            d.text((x + 16, y + 14), f'{title} {tier}', font=big, fill=(232, 204, 130))
            d.text((x + 210, y + 21), says[kind, tier], font=small, fill=(200, 202, 212))
    img.save(out)


if __name__ == '__main__':
    main(sys.argv[1])
