"""The gun belt a player wears with a revolver in the belt slot: accessory/holster.worn.json. The gun in it is the revolver's own mesh.

    python3 tools/model_gen/gear/holster.py [--look DIR]

Part 'belt' is measured on the body as in backpack.py (y = 0 the hips, z = 0 the back, the body at z -4 .. 0). Parts 'holster' and 'strap' are measured
on the leg that has the gun: x = 2 its outer side, y = 0 its top, z = 0 its back. Drawn by client/gear/BeltGear, which hangs the gun at x 3.5, z -2.
"""
import argparse
import os

from backpack import BRASS, STRAP, stitched
from gear_kit import Gear, sheet, round_view

SEAM = 'b98650'


def holster():
    g = Gear('holster', 3)
    b = g.part('belt', pivot=(0, 1, -2))
    b.box((-4.3, .2, -4.3), (4.3, 1.7, .3), STRAP, skip=('up', 'down')).draw(('south', 'east', 'west', 'north'), stitched(SEAM, 0, sides='tb'))
    b.box((-.95, .05, -4.6), (.95, 1.85, -4.25), BRASS)
    b.box((-.5, .5, -4.68), (.5, 1.4, -4.55), STRAP.but(tone=.25))
    for i in range(6):                                                         # spare bullets across the back
        x = -3.1 + i * 1.24
        b.box((x - .3, .35, .25), (x + .3, 2.0, .75), BRASS)
        b.box((x - .42, .65, .25), (x + .42, 1.2, .85), STRAP.but(tone=.62))
    s = g.part('strap', pivot=(0, -6, -2))
    s.box((-2.2, -6.7, -4.2), (2.25, -5.9, .2), STRAP, skip=('up', 'down'))
    h = g.part('holster', pivot=(2, 0, -2))
    h.box((2.1, -3.6, -2.9), (2.5, 1.0, -1.1), STRAP).draw('east', stitched(SEAM, 0, sides='lr'))
    h.box((2.2, -9.0, -3.5), (4.8, -3.2, -.6), STRAP.but(tone=.56)).draw(('east', 'north', 'south'), stitched(SEAM))
    h.box((2.35, -9.9, -3.0), (4.65, -8.9, -1.1), STRAP)
    h.box((2.1, -4.3, -3.65), (4.95, -3.5, -.45), STRAP.but(tone=.38))
    h.box((4.9, -4.15, -2.35), (5.1, -3.65, -1.75), BRASS)
    return g


if __name__ == '__main__':
    p = argparse.ArgumentParser()
    p.add_argument('--look')
    a = p.parse_args()
    g = holster().paint()
    if a.look:
        os.makedirs(a.look, exist_ok=True)
        sheet([round_view(g.quads(), g.image, yaw, 12, (360, 360)) for yaw in (30, 120, 210, 300)], 4).save(os.path.join(a.look, 'holster.png'))
    else:
        g.save_texture()
        print(g.save_mesh(folder='accessory', name='worn'), 'faces')
