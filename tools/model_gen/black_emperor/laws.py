"""Pictures for the Black Emperor's own powers: Abolish a Rule and Write the Law.

python3 tools/model_gen/black_emperor/laws.py [preview.png]      (Pillow required; run from anywhere)

  models/model_fx/black_emperor/rule_<id>.json    a rule of the world, cracked in two (Abolish a Rule), standing, white
  models/model_fx/black_emperor/law_<id>.json     a law, its subject in a forbidding ring under a crown, standing, white
  models/model_fx/black_emperor/law_tablet.json   a black stone tablet of the law, gold script, standing
  models/model_fx/black_emperor/broken_law.json   the ground of an abolition: a ring of script, broken, flat, white
  textures/gui/black_emperor/*.png                32x32 icons in the pathway's gold frame: the two powers, and every
                                                  rule and law (the rows of their lists)

ADDING A RULE OR A LAW: draw its subject below (a function of (d, p, w, color): p(x, y) turns 0..1 into pixels, w(t)
a 0..1 width into pixels), add it to RULES or LAWS, run this, and give its id to combat/Abolish.Rule or
status/Decree.Rule (their icon and model names follow from the id).
"""
import math
import os
import random
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent / 'prince_of_abolition'))
import icons as pi                       # noqa: E402  the pathway's icon frame and colors
import models as pm                      # noqa: E402  the pathway's picture models

from PIL import Image, ImageDraw         # noqa: E402

ROOT = HERE.parents[2]
ASSETS = ROOT / 'src/main/resources/assets/circle_of_inevitability'
FOLDER = 'black_emperor'
WHITE, SOFT, CLEAR = (255, 255, 255, 255), (255, 255, 255, 150), (0, 0, 0, 0)


# ------------------------------------------------------------------ subjects (unit square, y down)

def gravity(d, p, w, c):
    d.line([p(.5, .12), p(.5, .62)], fill=c, width=w(.1))
    d.polygon([p(.3, .55), p(.7, .55), p(.5, .78)], fill=c)
    d.line([p(.18, .86), p(.82, .86)], fill=c, width=w(.07))


def knockback(d, p, w, c):
    for x in (.18, .42):
        d.line([p(x, .28), p(x + .2, .5), p(x, .72)], fill=c, width=w(.09))
    d.line([p(.8, .2), p(.8, .8)], fill=c, width=w(.1))


def fire(d, p, w, c):
    pts = []
    for k in range(40):
        t = math.tau * k / 40
        r = .3 + .05 * math.sin(t * 3)
        x, y = .5 + math.sin(t) * r * .85, .6 + math.cos(t) * r * .8
        if math.cos(t) < 0:                                   # the top tapers into a tongue
            y -= (-math.cos(t)) ** 2 * .35
            x = .5 + (x - .5) * (1 - (-math.cos(t)) ** 3 * .8)
        pts.append(p(x, y))
    d.polygon(pts, fill=c)
    d.polygon([p(.5, .48), p(.6, .7), p(.5, .82), p(.4, .7)], fill=CLEAR)


def healing(d, p, w, c):
    d.polygon([p(.5, .84), p(.14, .48), p(.18, .26), p(.33, .2), p(.5, .32), p(.67, .2), p(.82, .26), p(.86, .48)],
              fill=c)


def projectiles(d, p, w, c):
    d.line([p(.2, .8), p(.74, .26)], fill=c, width=w(.07))
    d.polygon([p(.84, .16), p(.62, .24), p(.76, .38)], fill=c)
    for k in (0, .08):
        d.line([p(.2 + k, .8 - k), p(.1 + k, .74 - k)], fill=c, width=w(.05))
        d.line([p(.2 + k, .8 - k), p(.26 + k, .9 - k)], fill=c, width=w(.05))


def effects(d, p, w, c):
    d.ellipse([p(.24, .38), p(.76, .88)], fill=c)
    d.rectangle([p(.42, .14), p(.58, .42)], fill=c)
    d.rectangle([p(.38, .1), p(.62, .16)], fill=c)
    d.ellipse([p(.34, .56), p(.48, .7)], fill=CLEAR)


def flying(d, p, w, c):
    for k in range(4):
        y = .3 + k * .13
        d.chord([p(.16 + k * .06, y - .14), p(.9 - k * .04, y + .14)], 180, 360, fill=c)
    d.line([p(.14, .28), p(.3, .8)], fill=c, width=w(.08))


def ranged(d, p, w, c):
    d.arc([p(.1, .12), p(.62, .88)], 270, 90, fill=c, width=w(.08))
    d.line([p(.36, .14), p(.36, .86)], fill=c, width=w(.03))
    d.line([p(.3, .5), p(.86, .5)], fill=c, width=w(.06))
    d.polygon([p(.92, .5), p(.78, .4), p(.78, .6)], fill=c)


def running(d, p, w, c):
    d.polygon([p(.4, .18), p(.6, .18), p(.6, .58), p(.86, .66), p(.86, .82), p(.36, .82)], fill=c)
    for k, y in enumerate((.34, .5, .66)):
        d.line([p(.08 + k * .04, y), p(.3, y)], fill=c, width=w(.05))


def leaving(d, p, w, c):
    d.rectangle([p(.16, .14), p(.56, .86)], outline=c, width=w(.07))
    d.line([p(.42, .5), p(.86, .5)], fill=c, width=w(.08))
    d.polygon([p(.92, .5), p(.76, .36), p(.76, .64)], fill=c)


def raised_hand(d, p, w, c):
    pi.crown(d, *p(.5, .3), w(.5), w(.24), c)
    d.line([p(.5, .44), p(.5, .9)], fill=c, width=w(.08))
    d.line([p(.34, .72), p(.66, .72)], fill=c, width=w(.07))
    d.polygon([p(.44, .48), p(.56, .48), p(.5, .38)], fill=c)


def abilities(d, p, w, c):
    pts = []
    for k in range(10):
        a = math.tau * k / 10 - math.pi / 2
        r = .42 if k % 2 == 0 else .17
        pts.append(p(.5 + math.cos(a) * r, .52 + math.sin(a) * r))
    d.polygon(pts, fill=c)


def concealment(d, p, w, c):
    d.chord([p(.08, .28), p(.92, .78)], 180, 360, fill=c)
    d.chord([p(.08, .3), p(.92, .76)], 0, 180, fill=c)
    d.ellipse([p(.36, .36), p(.64, .64)], fill=CLEAR)
    d.ellipse([p(.44, .44), p(.56, .56)], fill=c)


def resurrection(d, p, w, c):
    d.ellipse([p(.34, .08), p(.66, .4)], outline=c, width=w(.08))
    d.line([p(.5, .38), p(.5, .92)], fill=c, width=w(.1))
    d.line([p(.22, .5), p(.78, .5)], fill=c, width=w(.1))


RULES = {'gravity': gravity, 'knockback': knockback, 'fire': fire, 'healing': healing, 'projectiles': projectiles,
         'effects': effects}
# the ids are status/Decree.Rule names, lower case
LAWS = {'passage': flying, 'projectiles': ranged, 'healing': healing, 'running': running, 'fleeing': leaving,
        'defiance': raised_hand, 'abilities': abilities, 'concealment': concealment, 'resurrection': resurrection}
RULE_COLORS = {'gravity': pi.ASH_LIGHT, 'knockback': pi.ASH_LIGHT, 'fire': (255, 150, 60, 255),
               'healing': pi.ROSE, 'projectiles': pi.FOG, 'effects': pi.VIOLET_LIGHT}


def unit(size, inset=0.0):
    span = size * (1 - 2 * inset)
    return (lambda x, y: (size * inset + x * span, size * inset + y * span)), (lambda t: max(1, round(t * span)))


# ------------------------------------------------------------------ the fx pictures

def crack(img, size, seed):
    """A jagged gap from top right to bottom left: the rule is broken in two."""
    rnd = random.Random(seed)
    d = ImageDraw.Draw(img)
    pts, x, y = [], size * .78, size * .08
    while y < size * .92:
        pts.append((x, y))
        x -= size * rnd.uniform(.04, .11)
        y += size * rnd.uniform(.08, .14)
    pts.append((size * .2, size * .94))
    d.line(pts, fill=CLEAR, width=max(2, size // 20))
    return pts


def rule_picture(fn, seed):
    size = 128
    img = Image.new('RGBA', (size, size), CLEAR)
    d = ImageDraw.Draw(img)
    p, w = unit(size, .16)
    fn(d, p, w, WHITE)
    pts = crack(img, size, seed)
    d.ellipse([6, 6, size - 7, size - 7], outline=SOFT, width=3)
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):                      # the ring is cut where the crack runs
        if min(y0, y1) < 14 or max(y0, y1) > size - 14:
            d.line([(x0, y0), (x1, y1)], fill=CLEAR, width=10)
    return img


def law_picture(fn):
    size = 128
    img = Image.new('RGBA', (size, size), CLEAR)
    d = ImageDraw.Draw(img)
    p, w = unit(size, .24)
    fn(d, p, w, SOFT)
    d.ellipse([10, 18, size - 11, size - 3], outline=WHITE, width=7)
    d.line([(30, 40), (size - 30, size - 24)], fill=WHITE, width=8)        # forbidden
    pm._crown(d, size / 2, 22, 40, 22, WHITE)
    return img


def tablet_picture():
    size = 128
    img = Image.new('RGBA', (size, size), CLEAR)
    d = ImageDraw.Draw(img)
    stone, edge, gold = (26, 22, 36, 255), (60, 50, 80, 255), (224, 176, 74, 255)
    d.rounded_rectangle([22, 18, 106, 124], radius=6, fill=stone)
    d.pieslice([22, 2, 106, 70], 180, 360, fill=stone)
    d.arc([24, 4, 104, 68], 180, 360, fill=edge, width=3)
    d.line([(24, 36), (24, 122), (104, 122), (104, 36)], fill=edge, width=3)
    pm._crown(d, 64, 34, 30, 18, gold)
    rnd = random.Random(3)
    for row in range(8):
        y = 46 + row * 9
        x = 34
        while x < 92:
            length = rnd.randint(4, 12)
            d.line([(x, y), (min(94, x + length), y)], fill=gold if row % 3 else (255, 230, 150, 255), width=2)
            x += length + rnd.randint(3, 6)
        if row % 3 == 2:
            pm._section(d, 30, y, 2.2, gold)
    d.rectangle([14, 118, 114, 126], fill=edge)
    return img


def broken_law_picture():
    size = 192
    img = Image.new('RGBA', (size, size), CLEAR)
    d = ImageDraw.Draw(img)
    c = size / 2
    d.ellipse([3, 3, size - 4, size - 4], outline=WHITE, width=3)
    pm._script(d, c, 80, 30, SOFT, 11, 4)
    d.ellipse([26, 26, size - 27, size - 27], outline=SOFT, width=2)
    rnd = random.Random(19)
    for k in range(7):                                                 # cracks across the ring...
        a = math.tau * k / 7 + rnd.uniform(-.2, .2)
        pts, r = [], 98
        while r > 40:
            pts.append((c + math.cos(a) * r, c + math.sin(a) * r))
            a += rnd.uniform(-.09, .09)
            r -= rnd.uniform(8, 14)
        d.line(pts, fill=CLEAR, width=5)
    for k in range(5):                                                 # ...and links of a broken chain inside
        a = math.tau * k / 5 + .3
        x, y = c + math.cos(a) * 46, c + math.sin(a) * 46
        d.ellipse([x - 7, y - 4, x + 7, y + 4], outline=WHITE, width=2)
        d.line([(x - 2, y - 5), (x + 2, y + 5)], fill=CLEAR, width=3)
    return img


def smooth(draw_fn, size, scale=2):
    """Draws at 'scale' times the size and shrinks it, for clean thin lines on big ground pictures."""
    big = Image.new('RGBA', (size * scale, size * scale), CLEAR)
    draw_fn(ImageDraw.Draw(big), size * scale)
    return big.resize((size, size), Image.LANCZOS)


def law_ring_picture():
    """The ground of a written law: double rings, a band of fine legal script, nine court seals, four rays to the
    tablets at the edge, and the crown in the middle."""
    def f(d, n):
        c = n / 2
        rnd = random.Random(23)
        w = max(2, n // 256)
        for r, width in ((c - 6, 3 * w), (c - 22, w), (c * .72, 2 * w), (c * .70, w), (c * .3, 2 * w)):
            d.ellipse([c - r, c - r, c + r, c + r], outline=WHITE if width > w else SOFT, width=width)
        # a band of script between the outer rings: small strokes, a section sign now and then
        k, count = 0, 96
        while k < count:
            a = math.tau * k / count
            x, y = c + math.cos(a) * (c - 14), c + math.sin(a) * (c - 14)
            sz = n / 90
            if k % 12 == 0:
                pm._section(d, x, y, sz * .9, WHITE, w)
            else:
                ang = a + math.pi / 2 + rnd.uniform(-.6, .6)
                dx, dy = math.cos(ang) * sz, math.sin(ang) * sz
                d.line([(x - dx, y - dy), (x + dx, y + dy)], fill=WHITE, width=2 * w)
                if rnd.random() < .5:
                    d.line([(x - dy * .6, y + dx * .6), (x + dy * .6, y - dx * .6)], fill=WHITE, width=2 * w)
            k += 1
        # nine court seals on the middle ring
        for i in range(9):
            a = math.tau * i / 9 - math.pi / 2
            x, y = c + math.cos(a) * c * .52, c + math.sin(a) * c * .52
            r = n / 40
            d.ellipse([x - r, y - r, x + r, y + r], outline=WHITE, width=2 * w)
            pm._section(d, x, y, r * .45, WHITE, w)
        # four rays to the tablets
        for i in range(4):
            a = math.tau * i / 4
            d.line([(c + math.cos(a) * c * .3, c + math.sin(a) * c * .3), (c + math.cos(a) * (c - 22), c + math.sin(a) * (c - 22))],
                   fill=WHITE, width=2 * w)
            x, y = c + math.cos(a) * c * .72, c + math.sin(a) * c * .72
            r = n / 60
            d.polygon([(x + math.cos(a) * r * 2, y + math.sin(a) * r * 2), (x + math.cos(a + 1.57) * r, y + math.sin(a + 1.57) * r),
                       (x - math.cos(a) * r * 2, y - math.sin(a) * r * 2), (x + math.cos(a - 1.57) * r, y + math.sin(a - 1.57) * r)],
                      fill=WHITE)
        pm._crown(d, c, c + n * .05, n * .2, n * .14, WHITE)
        d.rectangle([c - n * .1, c + n * .06, c + n * .1, c + n * .075], fill=WHITE)
    return smooth(f, 512)


def broken_law_smooth_picture():
    def f(d, n):
        c = n / 2
        w = max(2, n // 256)
        d.ellipse([6, 6, n - 7, n - 7], outline=WHITE, width=3 * w)
        d.ellipse([c * .3, c * .3, n - c * .3, n - c * .3], outline=SOFT, width=2 * w)
        rnd = random.Random(11)
        for k in range(120):                                               # torn script
            a = math.tau * k / 120
            x, y = c + math.cos(a) * (c * .85), c + math.sin(a) * (c * .85)
            sz = n / 110
            ang = a + rnd.uniform(-1, 1)
            d.line([(x - math.cos(ang) * sz, y - math.sin(ang) * sz), (x + math.cos(ang) * sz, y + math.sin(ang) * sz)],
                   fill=SOFT, width=w)
        rnd = random.Random(19)
        for k in range(7):                                                 # cracks across it
            a = math.tau * k / 7 + rnd.uniform(-.2, .2)
            pts, r = [], c
            while r > c * .25:
                pts.append((c + math.cos(a) * r, c + math.sin(a) * r))
                a += rnd.uniform(-.08, .08)
                r -= rnd.uniform(n / 60, n / 35)
            d.line(pts, fill=CLEAR, width=5 * w)
            d.line(pts, fill=(255, 255, 255, 60), width=w)
        for k in range(6):                                                 # links of a broken chain
            a = math.tau * k / 6 + .3
            x, y = c + math.cos(a) * c * .5, c + math.sin(a) * c * .5
            r = n / 34
            d.ellipse([x - r, y - r * .6, x + r, y + r * .6], outline=WHITE, width=2 * w)
            if k % 2:
                d.line([(x - r * .3, y - r * .8), (x + r * .3, y + r * .8)], fill=CLEAR, width=3 * w)
    return smooth(f, 512)


def write_fx():
    pm.FOLDER = FOLDER
    pm.CREDIT = 'Circle Of Inevitability - Black Emperor '
    pm.MADE_BY = ' Generated by tools/model_gen/black_emperor/laws.py.'
    out = []
    for k, (name, fn) in enumerate(RULES.items()):
        out.append(pm.write_picture_model(str(ASSETS), 'rule_' + name,
                   f'Abolish a Rule, {name}: the rule\'s picture cracked in two inside a cut ring; 1 block wide, '
                   'standing (north and south). White: tint it. Pivot 8,8,8. .glow().unshaded().seeThrough()',
                   pm.OVERHEAD, rule_picture(fn, k + 7)))
    for name, fn in LAWS.items():
        out.append(pm.write_picture_model(str(ASSETS), 'law_' + name,
                   f'Write the Law, no {name}: its picture under a crown, in a forbidding ring; 1 block wide, '
                   'standing (north and south). White: tint it gold. Pivot 8,8,8. .glow().unshaded().seeThrough()',
                   pm.OVERHEAD, law_picture(fn)))
    out.append(pm.write_picture_model(str(ASSETS), 'law_tablet',
               'Write the Law: a tablet of black stone with a gold crown and gold script; 1 block wide, standing, '
               'its own colors (two faces a pixel apart, for a little depth). Pivot 8,0,8 = the middle of its foot.',
               [('front', [0, 0, 7.5], [16, 16, 7.5], ['north', 'south']),
                ('back', [0, 0, 8.5], [16, 16, 8.5], ['north', 'south'])], tablet_picture()))
    out.append(pm.write_picture_model(str(ASSETS), 'broken_law',
               'Abolish a Rule: a ring of legal script cracked in seven places round links of a broken chain; 1 block '
               'wide, white: tint it. Lies flat. Pivot 8,0,8. .glow().unshaded().seeThrough()',
               pm.FLAT, broken_law_smooth_picture()))
    out.append(pm.write_picture_model(str(ASSETS), 'law_ring',
               'Write the Law: its ground, double rings with a band of fine legal script, nine court seals, four rays '
               'to the tablets and the crown in the middle; 1 block wide, white: tint it gold. Lies flat. Pivot 8,0,8. '
               '.glow().unshaded().seeThrough()', pm.FLAT, law_ring_picture()))
    return out


# ------------------------------------------------------------------ the 32x32 icons

ABOLISH_INSIDE = dict(inside=(30, 26, 40, 255), edge=(70, 64, 86, 255))        # fog grey
LAW_INSIDE = pi.SOVEREIGN_INSIDE


def icon(inside, fn, color, broken=False, forbidden=False):
    def f(img, d):
        p, w = unit(32, .2)
        fn(d, p, w, color)
        if broken:
            d.line([(22, 6), (17, 13), (19, 17), (12, 26)], fill=CLEAR, width=2)
        if forbidden:
            d.line([(8, 8), (24, 24)], fill=pi.RED, width=2)
    return pi.draw(inside, f)


def abolish_icon(img, d):
    d.polygon([(8, 8), (24, 8), (24, 25), (8, 25)], fill=pi.FOG)
    d.line([(10, 12), (22, 12)], fill=pi.JET, width=1)
    d.line([(10, 16), (22, 16)], fill=pi.JET, width=1)
    d.line([(10, 20), (18, 20)], fill=pi.JET, width=1)
    d.line([(20, 4), (15, 13), (18, 18), (11, 28)], fill=CLEAR, width=2)


def write_law_icon(img, d):
    d.rounded_rectangle([9, 9, 23, 27], radius=2, fill=pi.JET_LIGHT)
    d.pieslice([9, 4, 23, 16], 180, 360, fill=pi.JET_LIGHT)
    pi.crown(d, 16, 13, 8, 5, pi.GOLD_LIGHT)
    for y in (16, 19, 22, 25):
        d.line([(12, y), (20, y)], fill=pi.GOLD, width=1)


def write_icons():
    gui = ASSETS / 'textures/gui' / FOLDER
    gui.mkdir(parents=True, exist_ok=True)
    out = []
    pictures = {'abolish_rule': pi.draw(ABOLISH_INSIDE, abolish_icon), 'write_law': pi.draw(LAW_INSIDE, write_law_icon)}
    for name, fn in RULES.items():
        pictures['rule_' + name] = icon(ABOLISH_INSIDE, fn, RULE_COLORS[name], broken=True)
    for name, fn in LAWS.items():
        pictures['law_' + name] = icon(LAW_INSIDE, fn, pi.GOLD_LIGHT, forbidden=True)
    for name, im in pictures.items():
        im.save(gui / (name + '.png'))
        out.append(gui / (name + '.png'))
    return out


def main(preview=None):
    fx = write_fx()
    out = write_icons()
    for name in fx:
        print('model', name)
    if preview:
        pics = [Image.open(p).convert('RGBA').resize((96, 96), Image.NEAREST) for p in out]
        tex = ASSETS / 'textures/model_fx' / FOLDER
        pics += [Image.open(tex / (n.split('/')[-1] + '.png')).convert('RGBA').resize((96, 96)) for n in fx]
        sheet = Image.new('RGBA', (100 * 8, 100 * ((len(pics) + 7) // 8)), (40, 40, 48, 255))
        for i, im in enumerate(pics):
            sheet.alpha_composite(im, ((i % 8) * 100 + 2, (i // 8) * 100 + 2))
        sheet.save(preview)


if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else None)
