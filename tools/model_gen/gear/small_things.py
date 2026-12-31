"""The revolver bullet (a 3D item) and the pictures of the accessories panel in the inventory.

    python3 tools/model_gen/gear/small_things.py [--look DIR]

accessories/ring(.png, _hover, _open, _open_hover)  the gold ring button above the offhand slot
accessories/panel                                    the panel left of the inventory (nine-sliced; its right side is open: it lies over the inventory's border)
accessories/slot_back, slot_<name>                   the faint outline in an empty slot: add a drawing to OUTLINES for a new kind of slot
"""
import argparse
import json
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from gear_kit import ASSETS, Gear, Mat, rgb, round_view, sheet
from revolver import BRASS, COPPER, LEAD

GUI = os.path.join(ASSETS, 'textures/gui/sprites/accessories')


CASE = BRASS.but(along='y', rough=.10)


def cartridge(p, x, z, foot, turn, about, tip=LEAD, scale=1.0):
    """One upright cartridge: rim, case, the crimp, a round nose. 'turn' leans the whole of it."""
    s = scale
    n = len(p.boxes)
    BRASS = CASE
    p.prism('y', (x, z), 1.75 * s, foot, foot + .7 * s, BRASS, sides=8)
    p.prism('y', (x, z), 1.35 * s, foot + .7 * s, foot + 1.0 * s, BRASS.but(tone=.2), sides=8, caps=(False, False))
    p.prism('y', (x, z), 1.55 * s, foot + 1.0 * s, foot + 7.4 * s, BRASS, sides=8)
    p.prism('y', (x, z), 1.35 * s, foot + 7.3 * s, foot + 8.8 * s, tip, sides=8)
    p.prism('y', (x, z), 1.08 * s, foot + 8.75 * s, foot + 9.7 * s, tip.but(tone=.65), sides=8)
    p.prism('y', (x, z), .68 * s, foot + 9.65 * s, foot + 10.25 * s, tip.but(tone=.8), sides=8)
    p.box((x - .6 * s, foot - .04, z - .6 * s), (x + .6 * s, foot + .2, z + .6 * s), COPPER, only=('down',))
    if turn:
        from gear_kit import turned
        import numpy as np
        R, about = turned(0, 0, turn), np.array(about, float)
        for b in p.boxes[n:]:                       # the lean goes on top of the turn each side has: z after y is the game's own order
            b.about = R @ (b.about - about) + about if b.turn else b.about
            mid = (b.frm + b.to) / 2
            new = R @ (mid - about) + about
            t = b.turn or (0, 0, 0)
            b.frm, b.to, b.about = b.frm - mid + new, b.to - mid + new, new
            b.turn = (t[0], t[1], t[2] + turn)
            b.R = turned(*b.turn)
    return p


def bullet():
    g = Gear('revolver_bullet', 2)
    p = g.part('bullet')
    cartridge(p, -2.3, 1.2, -5.2, 12, (-2.3, -5.2, 1.2))
    cartridge(p, 2.3, 1.2, -5.2, -12, (2.3, -5.2, 1.2))
    cartridge(p, 0, -2.2, -5.9, 0, None)
    return g


BULLET_DISPLAY = {
    'gui': {'rotation': [18, 200, 0], 'translation': [0, 0, 0], 'scale': [1.12, 1.12, 1.12]},
    'ground': {'translation': [0, 2, 0], 'scale': [.4, .4, .4]},
    'fixed': {'rotation': [0, 180, 0], 'scale': [.8, .8, .8]},
    'thirdperson_righthand': {'rotation': [75, 0, 0], 'translation': [0, 2, 1], 'scale': [.3, .3, .3]},
    'thirdperson_lefthand': {'rotation': [75, 0, 0], 'translation': [0, 2, 1], 'scale': [.3, .3, .3]},
    'firstperson_righthand': {'rotation': [0, 200, 0], 'translation': [2, 3, 0], 'scale': [.4, .4, .4]},
    'firstperson_lefthand': {'rotation': [0, 200, 0], 'translation': [2, 3, 0], 'scale': [.4, .4, .4]},
}

# ---- the ring

RAMPS = {
    'ring': ['6e4713', '94651d', 'b98628', 'd9a93a', 'f0ca5c', 'fdeb9d'],
    'ring_hover': ['8a5b18', 'b57d25', 'dba434', 'f3c750', 'fde07c', 'fffbd8'],
}


def ring(name):
    open_, hover = 'open' in name, 'hover' in name
    ramp = RAMPS['ring_hover' if hover or open_ else 'ring']
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    cx, cy, n = 7.5, 7.5, 7
    band = {}
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - cx, (y - cy) * 1.0)
            if 3.55 < r < 6.35:
                a = math.atan2(-(y - cy), x - cx)
                light = .5 + .42 * math.cos(a - math.radians(130))            # lit from the upper left...
                if r < 4.55:
                    light = .5 - .42 * math.cos(a - math.radians(130))        # ...so the inside of the band is lit at the lower right
                band[x, y] = light
                img.putpixel((x, y), rgb(ramp[max(0, min(5, int(light * 6)))]))
    if open_:                                                                  # light in the ring while the panel shows
        for y in range(16):
            for x in range(16):
                r = math.hypot(x - cx, y - cy)
                if r <= 3.55:
                    img.putpixel((x, y), (*rgb('fff3b0' if r < 1.6 else 'fbd766')[:3], 235 if r < 1.6 else 150 if r < 2.6 else 90))
    dark = rgb('3a2408')
    for y in range(16):                                                        # a dark line round the band, outside
        for x in range(16):
            if (x, y) not in band and math.hypot(x - cx, y - cy) > 5 and any((x + dx, y + dy) in band for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                img.putpixel((x, y), dark)
            elif (x, y) not in band and not open_ and math.hypot(x - cx, y - cy) < 4 and any((x + dx, y + dy) in band for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                img.putpixel((x, y), (*dark[:3], 150))
    if hover:
        for dx, dy, c in ((0, 0, 'ffffff'), (1, 0, 'fff6c8'), (-1, 0, 'fff6c8'), (0, 1, 'fff6c8'), (0, -1, 'fff6c8'), (0, -2, 'fdeb9d'), (2, 0, 'fdeb9d')):
            if 0 <= 12 + dx < 16 and 0 <= 3 + dy < 16:
                img.putpixel((12 + dx, 3 + dy), rgb(c))
    return img


def panel():
    """A vanilla-looking panel, open on its right: draw it 28 pixels left of the inventory so that its last 4 lie over the inventory's border."""
    img = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    grey, white, dark, black = rgb('c6c6c6'), rgb('ffffff'), rgb('555555'), rgb('000000')
    for y in range(32):
        for x in range(32):
            c = grey
            if y in (1, 2):
                c = white
            if y in (29, 30):
                c = dark
            if x in (1, 2) and y < 29:
                c = white
            if y in (0, 31) or x == 0:
                c = black
            img.putpixel((x, y), c)
    for x, y, c in ((0, 0, None), (1, 0, None), (0, 1, None), (1, 1, black), (3, 3, white), (0, 31, None), (1, 31, None), (2, 31, None), (0, 30, None), (0, 29, None), (1, 30, None),
                    (1, 29, black), (2, 30, black), (2, 29, grey), (1, 28, white), (3, 29, dark)):
        img.putpixel((x, y), c or (0, 0, 0, 0))
    for x in (29, 30, 31):                                                     # the inventory's own border goes on over and under it
        img.putpixel((x, 0), (0, 0, 0, 0))
        img.putpixel((x, 31), (0, 0, 0, 0))
        for y in (29, 30):
            img.putpixel((x, y), white if x < 31 else grey)
    img.putpixel((31, 1), grey)
    img.putpixel((31, 2), grey)
    return img


OUTLINES = {
    'back': ['................',
             '......####......',
             '.....#....#.....',
             '....########....',
             '...#........#...',
             '..#..........#..',
             '..#..........#..',
             '..############..',
             '..#...#..#...#..',
             '..#..........#..',
             '..#..######..#..',
             '..#..#....#..#..',
             '..#..#....#..#..',
             '..#..######..#..',
             '...##########...',
             '................'],
    'belt': ['................',
             '................',
             '................',
             '.....######.....',
             '######....######',
             '#....#.##.#....#',
             '#....#.##.#....#',
             '######....######',
             '.....######.#..#',
             '............#..#',
             '............#..#',
             '............#..#',
             '............#..#',
             '.............##.',
             '................',
             '................'],
}


# the buttons that show and hide what is worn, 18 x 11: who, and an open or a shut eye
LOOK_SELF = ['..##..', '.####.', '.####.', '..##..', '.####.', '######', '######']
LOOK_OTHERS = ['.#...#.', '###.###', '.#...#.', '###.###', '###.###', '###.###', '#.#.#.#']
EYE_OPEN = ['........', '..####..', '.#oggo#.', '#ooggoo#', '.#oggo#.', '..####..', '........']
EYE_SHUT = ['......r.', '..###r..', '.#..r.#.', '#..r...#', '.#r...#.', '..r###..', '.r......']


def look(who, shut):
    img = Image.new('RGBA', (18, 11), rgb('8b8b8b' if shut else 'a9a9a9'))
    for x in range(18):
        for y in range(11):
            if y == 0 or x == 0:
                img.putpixel((x, y), rgb('373737' if shut else 'e8e8e8'))
            elif y == 10 or x == 17:
                img.putpixel((x, y), rgb('e8e8e8' if shut else '555555'))
    for rows, left in ((who, 1 if len(who[0]) == 7 else 2), (EYE_SHUT if shut else EYE_OPEN, 9)):
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch != '.' and left + x < 17:
                    img.putpixel((left + x, 2 + y), rgb({'#': '5a5a5a' if shut else '2b2b2b', 'o': 'ffffff', 'g': 'b98628', 'r': 'b02a2a'}[ch]))
    return img


def outline(rows):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch == '#':
                img.putpixel((x, y), rgb('555555'))
    return img


def main():
    p = argparse.ArgumentParser()
    p.add_argument('--look')
    a = p.parse_args()
    g = bullet().paint()
    pictures = {name: ring(name) for name in ('ring', 'ring_hover', 'ring_open', 'ring_open_hover')}
    pictures['panel'] = panel()
    pictures.update({f'slot_{name}': outline(rows) for name, rows in OUTLINES.items()})
    for who, rows in (('self', LOOK_SELF), ('others', LOOK_OTHERS)):
        pictures[f'look_{who}'], pictures[f'look_{who}_off'] = look(rows, False), look(rows, True)
    if a.look:
        q = g.quads()
        sheet([round_view(q, g.image, yaw, pitch, (300, 300)) for yaw, pitch in ((20, 18), (90, 10), (180, 40), (20, -30))], 4).save(os.path.join(a.look, 'bullet.png'))
        inv = Image.open('/tmp/vanilla/assets/minecraft/textures/gui/container/inventory.png').convert('RGBA').crop((0, 0, 176, 166))
        shots = []
        for name in ('ring', 'ring_hover', 'ring_open'):
            s = Image.new('RGBA', (220, 170), (90, 110, 80, 255))
            s.alpha_composite(inv, (34, 2))
            if 'open' in name:
                s.alpha_composite(pictures['panel'], (34 - 28, 2 + 18))
                s.alpha_composite(inv.crop((7, 7, 25, 25)), (34 - 22, 2 + 25))
                s.alpha_composite(pictures['slot_back'], (34 - 21, 2 + 26))
            s.alpha_composite(pictures[name], (34 + 77, 2 + 44))
            shots.append(s.crop((0, 0, 130, 100)).resize((650, 500), 0).convert('RGB'))
        sheet(shots, 3).save(os.path.join(a.look, 'panel.png'))
        return
    g.save_texture()
    g.save_item(BULLET_DISPLAY, offset=(8, 8, 8))
    os.makedirs(GUI, exist_ok=True)
    for name, img in pictures.items():
        img.save(os.path.join(GUI, name + '.png'))
    with open(os.path.join(GUI, 'panel.png.mcmeta'), 'w') as f:
        json.dump({'gui': {'scaling': {'type': 'nine_slice', 'width': 32, 'height': 32, 'border': {'left': 5, 'right': 5, 'top': 5, 'bottom': 5}}}}, f, indent=2)
        f.write('\n')


if __name__ == '__main__':
    main()
