"""The spirit shuriken: the one in the hand (layers, like every forged weapon) and the one in the air (models/model_fx/spirit_forge/shuriken_flight).

    python3 shuriken.py                writes both
    python3 shuriken.py --look <dir>   draws the one in the hand
"""
import argparse
import math
import os

from PIL import Image

from blades import (Weapon, leather, bone, blaze, strut, path, FLAT, RAIL, GUARD, BRIGHT, LIT, HEART, DULL, DENSITY, turned)
from forge_kit import NS, ASSETS, write_json

C = 3.4          # the star's middle, above the fist
REACH = 5.4      # from the middle to a point


def at(angle, r):
    a = math.radians(angle)
    return (r * math.sin(a), C + r * math.cos(a))


def shuriken():
    w = Weapon('spirit_shuriken', density=DENSITY, hand_scale=.62)
    b = w.body.part('body')
    for i in range(4):
        a = 90 * i + 45                                                     # the points stand on the diagonals, one points down past the fist
        tip = at(a, REACH)
        left, right = at(a - 48, 1.9), at(a + 48, 1.9)
        strut(b, left, tip, 1.0, .34 + .004 * i, FLAT, over=(0, .1))
        strut(b, right, tip, 1.0, .38 + .004 * i, FLAT, over=(0, .1))
        strut(b, at(a, 1.0), at(a, REACH - .9), 1.3, .30 - .004 * i, FLAT)
        path(b, [at(a, 1.4), at(a, REACH - .4)], (.3, .1), .52 + .004 * i, RAIL)
    for i in range(8):                                                      # the ring round the eye
        strut(b, at(45 * i, 1.55), at(45 * i + 45, 1.55), .62, .70 + .005 * (i % 2), GUARD, over=.24)
        strut(b, at(45 * i, 1.28), at(45 * i + 45, 1.28), .22, .84 + .005 * (i % 2), BRIGHT, over=.08)

    # the grip: a short knotted cord that hangs from the ring into the hand
    leather(w.hilts['leather'], -1.9, 1.5, .52, 3, tail=False)
    bone(w.hilts['bone'], -1.9, 1.5, .52, 3)
    blaze(w.hilts['blaze'], -1.9, 1.5, .56, twist=130)

    for awake, g in ((False, w.asleep), (True, w.awake)):
        p = g.part('vein')
        mat = LIT if awake else DULL
        wide = 1.25 if awake else 1.0
        for i in range(4):
            a = 90 * i + 45
            path(p, [at(a, 1.5), at(a, REACH - 1.1)], (.34 * wide, .16 * wide), .60 + .004 * i, mat)
        core = HEART if awake else DULL
        p.box((-.5, C - .5, -.46), (.5, C + .5, .46), core, turn=(0, 0, 45))
    return w


def flight():
    """The one in the air: in x, y. Flying, its up (y) is the way and z the sky (ParticleShapes.modelAlong), so it lies flat; it turns by rolling about z."""
    size = 16
    px = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    for x in range(size):
        for y in range(size):
            shade = (214, 220, 228, 255) if x + y < 14 else (150, 158, 170, 255) if x + y < 20 else (104, 112, 124, 255)
            px.putpixel((x, y), shade)
    full = os.path.join(ASSETS, 'textures', 'model_fx', 'spirit_forge', 'shuriken.png')
    os.makedirs(os.path.dirname(full), exist_ok=True)
    px.save(full, optimize=True)

    def box(frm, to, turn=0, uv=(0, 0, 8, 8)):
        e = {'from': frm, 'to': to, 'faces': {f: {'uv': list(uv), 'texture': '#0'} for f in ('north', 'south', 'east', 'west', 'up', 'down')}}
        if turn:
            e['rotation'] = {'angle': turn, 'axis': 'z', 'origin': [8, 8, 8]}
        return e

    boxes = []
    for dx, dy, k in ((1, 0, 0), (0, 1, 1), (-1, 0, 2), (0, -1, 3)):
        for r0, r1, half, h in ((1.0, 3.6, 1.35, .40), (3.6, 5.8, .85, .36), (5.8, 7.6, .35, .32)):
            xs = sorted((8 + dx * r0 - abs(dy) * half, 8 + dx * r1 + abs(dy) * half))
            ys = sorted((8 + dy * r0 - abs(dx) * half, 8 + dy * r1 + abs(dx) * half))
            boxes.append(box([xs[0], ys[0], 8 - h], [xs[1], ys[1], 8 + h], uv=(k, k, k + 7, k + 7)))
    boxes.append(box([6, 6, 7.4], [10, 10, 8.6], 45, uv=(8, 8, 16, 16)))
    ref = f'{NS}:model_fx/spirit_forge/shuriken'
    write_json('models/model_fx/spirit_forge/shuriken_flight.json', {'texture_size': [16, 16], 'textures': {'0': ref, 'particle': ref}, 'elements': boxes})


def main():
    a = argparse.ArgumentParser()
    a.add_argument('--look', metavar='DIR')
    o = a.parse_args()
    w = shuriken().paint()
    for layer, g in w.layers().items():
        print(f'{w.id} {layer}: {len(g.boxes())} boxes, {g.image.size}, {len(g.frames)} frames, clashes {len(g.clashes())}')
    if o.look:
        w.look(o.look)
    else:
        w.save()
        flight()


if __name__ == '__main__':
    main()
