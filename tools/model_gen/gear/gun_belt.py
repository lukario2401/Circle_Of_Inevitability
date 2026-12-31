"""What a revolver in the belt slot hangs from: accessory/gun_belt.worn.json. The gun is the revolver's own mesh, held at the handle.

    python3 tools/model_gen/gear/gun_belt.py [--look DIR]

Measured on the body as in backpack.py (y = 0 the hips, z = 0 the back, the body at z -4 .. 0, x to the side of the gun).
Part 'belt': a narrow strap. Part 'clip': a short tab with a band round the handle; it swings about its pivot together with the gun.
client/gear/BeltGear has the same pivot (CLIP) and the distance to the band (DROP).
"""
import argparse
import os

from backpack import BRASS, STRAP
from gear_kit import Gear, sheet, round_view

X, Y, Z, DROP = 5.05, 1.0, -2.4, 2.4


def gun_belt():
    g = Gear('gun_belt', 3)
    b = g.part('belt', pivot=(0, 1, -2))
    b.box((-4.25, .5, -4.25), (4.25, 1.4, .25), STRAP, skip=('up', 'down'))
    b.box((-.6, .4, -4.45), (.6, 1.5, -4.2), BRASS)
    c = g.part('clip', pivot=(X, Y, Z))
    c.box((4.2, .55, Z - .35), (4.55, 1.35, Z + .35), BRASS)
    c.box((4.22, Y - DROP, Z - .3), (4.45, .8, Z + .3), STRAP)
    c.box((X - .8, Y - DROP - .3, Z - 1.0), (X + .8, Y - DROP + .3, Z + 1.0), STRAP.but(tone=.6), skip=('up', 'down'))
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
