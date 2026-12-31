"""What a revolver in the belt slot hangs from: accessory/gun_belt.worn.json. The gun is the revolver's own mesh, held at the handle.

    python3 tools/model_gen/gear/gun_belt.py [--look DIR]

Measured on the body as in backpack.py (y = 0 the hips, z = 0 the back, the body at z -4 .. 0, x to the side of the gun).
Part 'belt': the strap with its buckle and spare bullets. Part 'clip': a short tab with a band round the handle, right at the belt; it swings
about its pivot together with the gun. client/gear/BeltGear has the same pivot (CLIP).
"""
import argparse
import os

from backpack import BRASS, STRAP, stitched
from gear_kit import Gear, sheet, round_view

SEAM = 'b98650'
X, Y, Z = 5.3, .95, .95


def gun_belt():
    g = Gear('gun_belt', 3)
    b = g.part('belt', pivot=(0, 1, -2))
    b.box((-4.3, .2, -4.3), (4.3, 1.7, .3), STRAP, skip=('up', 'down')).draw(('south', 'east', 'west', 'north'), stitched(SEAM, 0, sides='tb'))
    b.box((-.95, .05, -4.6), (.95, 1.85, -4.25), BRASS)
    b.box((-.5, .5, -4.68), (.5, 1.4, -4.55), STRAP.but(tone=.25))
    for i in range(6):                                                         # spare bullets across the back
        x = -3.1 + i * 1.24
        b.box((x - .3, .35, .25), (x + .3, 2.0, .75), BRASS)
        b.box((x - .42, .65, .25), (x + .42, 1.2, .85), STRAP.but(tone=.62))
    c = g.part('clip', pivot=(X, Y, Z))
    c.box((4.25, .6, -.9), (4.55, 1.3, 1.1), STRAP.but(tone=.6))
    c.box((X - .8, Y - 1.05, Z - .3), (X + .8, Y + 1.05, Z + .3), STRAP.but(tone=.6), turn=(-34, 0, 0), about=(X, Y, Z), skip=('south', 'north'))
    return g


if __name__ == '__main__':
    p = argparse.ArgumentParser()
    p.add_argument('--look')
    a = p.parse_args()
    g = gun_belt().paint()
    if a.look:
        os.makedirs(a.look, exist_ok=True)
        sheet([round_view(g.quads(), g.image, yaw, 12, (360, 360)) for yaw in (30, 120, 210, 300)], 4).save(os.path.join(a.look, 'gun_belt.png'))
    else:
        g.save_texture()
        print(g.save_mesh(folder='accessory', name='worn'), 'faces')
