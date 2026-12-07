"""Icons for the Black Emperor crown's edicts (item/artifacts/BlackEmperorEdicts): its cast powers beyond Abolish a
Rule and Write the Law.

python3 tools/model_gen/black_emperor/edicts.py [preview.png]      (Pillow required; run from anywhere)

  textures/gui/black_emperor/<id>.png     32x32 icons in the pathway's gold frame

ADDING AN EDICT: write a function (img, d) that draws inside the 32x32 frame, add it to EDICTS with the frame colour
to draw in, run this, and give the same id to its UniquePower in BlackEmperorEdicts ("black_emperor/<id>").
"""
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent / 'prince_of_abolition'))
import icons as pi                       # noqa: E402  the pathway's icon frame and colors

from PIL import Image                    # noqa: E402

ROOT = HERE.parents[2]
GUI = ROOT / 'src/main/resources/assets/circle_of_inevitability/textures/gui/black_emperor'
CLEAR = (0, 0, 0, 0)


def bribe_death(img, d):
    """A skull with a coin on its brow."""
    d.ellipse([9, 8, 23, 21], fill=pi.FOG)
    d.rectangle([12, 20, 20, 25], fill=pi.FOG)
    d.ellipse([11, 13, 15, 17], fill=pi.BLACK)
    d.ellipse([17, 13, 21, 17], fill=pi.BLACK)
    for x in (13, 16, 19):
        d.line([(x, 22), (x, 25)], fill=pi.JET, width=1)
    pi.coin(d, 16, 9, 4)


def annulment(img, d):
    """A clock running backwards, its face crossed out."""
    d.ellipse([7, 7, 25, 25], fill=pi.FOG)
    pi.clock(d, 16, 16, 9, pi.ASH, hands=pi.JET)
    d.arc([5, 5, 27, 27], 200, 330, fill=pi.GOLD_LIGHT, width=2)
    d.polygon([(6, 12), (4, 17), (10, 15)], fill=pi.GOLD_LIGHT)


def loyal_court(img, d):
    """Three bowed hooded heads under a gold crown."""
    pi.crown(d, 16, 10, 10, 5, pi.GOLD_LIGHT)
    for cx, top in ((8, 17), (16, 14), (24, 17)):
        d.ellipse([cx - 3, top, cx + 3, top + 6], fill=pi.VIOLET_LIGHT)
        d.polygon([(cx - 4, top + 13), (cx - 3, top + 5), (cx + 3, top + 5), (cx + 4, top + 13)], fill=pi.VIOLET)
        d.point((cx, top + 3), fill=pi.GOLD)


def usurp(img, d):
    """A crown pulled along a gold thread from one head to another."""
    d.ellipse([4, 18, 12, 26], fill=pi.ASH_LIGHT)
    d.ellipse([20, 19, 28, 27], fill=pi.VIOLET_LIGHT)
    d.arc([8, 8, 24, 26], 200, 340, fill=pi.GOLD, width=1)
    d.polygon([(22, 10), (26, 14), (21, 15)], fill=pi.GOLD)
    pi.crown(d, 24, 17, 8, 5, pi.GOLD_LIGHT)


def redefine(img, d):
    """A name tag, its old word struck out and a new one written over it."""
    d.rounded_rectangle([5, 9, 27, 24], radius=2, fill=pi.FOG)
    d.line([(8, 14), (24, 14)], fill=pi.JET, width=2)
    d.line([(7, 11), (25, 17)], fill=pi.RED, width=2)
    d.line([(8, 20), (20, 20)], fill=pi.GOLD_DARK, width=2)
    d.polygon([(21, 22), (27, 16), (28, 17), (22, 23)], fill=pi.GOLD_LIGHT)


def pour_out_disorder(img, d):
    """A cracked crown pouring violet out in every direction."""
    for x0, y0, x1, y1 in ((16, 16, 4, 6), (16, 16, 28, 6), (16, 16, 3, 24), (16, 16, 29, 24), (16, 16, 16, 29)):
        d.line([(x0, y0), (x1, y1)], fill=pi.VIOLET_LIGHT, width=2)
    d.ellipse([10, 10, 22, 22], fill=pi.VIOLET)
    pi.crown(d, 16, 18, 10, 6, pi.GOLD_LIGHT)
    d.line([(17, 11), (15, 15), (17, 18)], fill=CLEAR, width=1)


EDICTS = {
    'bribe_death': (pi.BRIBE_INSIDE, bribe_death),
    'annulment': (dict(inside=(30, 26, 40, 255), edge=(70, 64, 86, 255)), annulment),
    'loyal_court': (pi.FALLEN_INSIDE, loyal_court),
    'usurp': (pi.SOVEREIGN_INSIDE, usurp),
    'redefine': (pi.SOVEREIGN_INSIDE, redefine),
    'pour_out_disorder': (pi.FALLEN_INSIDE, pour_out_disorder),
}


def main(preview=None):
    GUI.mkdir(parents=True, exist_ok=True)
    out = []
    for name, (inside, fn) in EDICTS.items():
        path = GUI / (name + '.png')
        pi.draw(inside, fn).save(path)
        out.append(path)
        print('icon', path.name)
    if preview:
        pics = [Image.open(p).convert('RGBA').resize((128, 128), Image.NEAREST) for p in out]
        sheet = Image.new('RGBA', (132 * len(pics), 132), (40, 40, 48, 255))
        for i, im in enumerate(pics):
            sheet.alpha_composite(im, (i * 132 + 2, 2))
        sheet.save(preview)


if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else None)
