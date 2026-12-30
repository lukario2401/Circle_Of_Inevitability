"""Paints what a shot leaves in the air: python3 tools/model_gen/gear/fx.py [--look out.png]

Particles (textures/particle/fx/gear/, white and grey: ParticleFx.color tints them):
  powder_0..5     a puff of gun smoke that opens, tears and is gone
  soul_0..3       a small ghost flame with two eyes (tier 3)
  toll            a thin broken circle, the tier 3 bell seen in the air
Models (models/model_fx/gear/, textures/model_fx/gear/, in their own colours):
  tracer_1..3     the line of a shot: two crossed strips, 1 block high, their TOP is the front end (ParticleShapes.modelAlong)
  hole_1..3       what a bullet leaves in a block: a flat plate, its front looks away from the wall (ParticleShapes.modelFacing)
client/revolver/RevolverFx plays them. A new tier: add its colours to TIERS here and in RevolverFx.LOOKS.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from gear_kit import ROOT

ASSETS = os.path.join(ROOT, 'src/main/resources/assets/circle_of_inevitability')
#        the core of the line, its edge; the hole's rim (hot), its cracks
TIERS = {1: ('fff6cf', 'ffb14a', '9a7a58', '2a2420'), 2: ('ffffff', 'e0485c', '8a7f92', '1c1a22'), 3: ('f2fff8', '6fe3b6', '6fbf9f', '12201c')}


def rgb(code):
    return np.array([int(code[i:i + 2], 16) for i in (0, 2, 4)], float)


def noise(size, cells, rng):
    """Smooth value noise, 0..1, that does not repeat."""
    grid = rng.random((cells + 2, cells + 2))
    at = np.linspace(0, cells, size, endpoint=False)
    i = at.astype(int)
    f = at - i
    f = f * f * (3 - 2 * f)
    top = grid[i][:, i] * (1 - f)[None] + grid[i][:, i + 1] * f[None]
    low = grid[i + 1][:, i] * (1 - f)[None] + grid[i + 1][:, i + 1] * f[None]
    return top * (1 - f)[:, None] + low * f[:, None]


def grid(size):
    y, x = np.mgrid[0:size, 0:size]
    return (x + .5 - size / 2) / (size / 2), (y + .5 - size / 2) / (size / 2)


def powder(size=16, steps=6):
    rng = np.random.default_rng(7)
    lumps = [(math.cos(i * 2.4) * r, math.sin(i * 2.4) * r * .85, rng.uniform(.30, .46)) for i, r in enumerate((0, .30, .42, .46, .50, .44, .52, .40, .48))]
    n1, n2 = noise(size, 4, rng), noise(size, 7, rng)
    x, y = grid(size)
    out = []
    for s in range(steps):
        t = s / (steps - 1)
        grow = .92 + .22 * t
        body, light = np.zeros((size, size)), np.zeros((size, size))
        for lx, ly, r in lumps:
            dx, dy = (x - lx * (.72 + .5 * t)) / (r * grow), (y - ly * (.72 + .5 * t)) / (r * grow)
            d2 = dx * dx + dy * dy
            in_it = np.clip(1 - d2, 0, 1)
            body = np.maximum(body, in_it)
            light = np.maximum(light, in_it * (.62 - .42 * dy - .16 * dx))
        tear = np.clip((n1 * .6 + n2 * .4 - (t * .80 - .22)) * 4.2, 0, 1)              # it is eaten away by holes
        alpha = np.clip(body * 2.6, 0, 1) * tear * (1 - .45 * t)
        tone = np.clip(.52 + light * .62 + (n2 - .5) * .16, 0, 1)
        tone, alpha = np.round(tone * 7) / 7, np.round(alpha * 6) / 6                    # few steps: it is pixel art
        out.append(picture(np.repeat((tone * 255)[..., None], 3, 2), alpha))
    return out


def soul(size=16, steps=4):
    out = []
    x, y = grid(size)
    for s in range(steps):
        sway = math.sin(s / steps * math.tau) * .22
        up = (y + 1) / 2                                                                  # 0 at the tip, 1 at the head
        middle = sway * (1 - up) ** 1.2 * 1.6 + .10 * np.sin(up * 7 + s * math.tau / steps) * (1 - up)
        half = np.where(up < .62, .06 + .60 * (up / .62) ** 1.5, .66 * np.sqrt(np.clip(1 - ((up - .62) / .36) ** 2, 0, 1)))
        d = np.abs(x - middle) / np.maximum(half, .02)
        inside = np.clip((1.05 - d) * 3, 0, 1) * (half > .03)
        tone = np.where(d < .55, 1, .78)
        alpha = inside * np.clip(.35 + up * 1.1, 0, 1)
        for ex in (-.26, .26):
            eye = ((x - middle - ex) / .15) ** 2 + ((up - .66) / .10) ** 2 < 1
            tone, alpha = np.where(eye, .12, tone), np.where(eye, np.maximum(alpha, .85), alpha)
        alpha = np.round(alpha * 5) / 5
        out.append(picture(np.repeat((tone * 255)[..., None], 3, 2), alpha))
    return out


def toll(size=32):
    x, y = grid(size)
    r, a = np.hypot(x, y), np.arctan2(y, x)
    ring = np.exp(-((r - .86) / .055) ** 2) + .45 * np.exp(-((r - .70) / .035) ** 2) * (np.sin(a * 12) > -.2)
    ticks = (np.abs(r - .78) < .05) * (np.cos(a * 24) > .86) * .8
    alpha = np.clip(ring + ticks, 0, 1)
    return picture(np.full((size, size, 3), 255.0), np.round(alpha * 6) / 6)


def picture(colour, alpha):
    data = np.concatenate([np.clip(colour, 0, 255), (np.clip(alpha, 0, 1) * 255)[..., None]], 2)
    return Image.fromarray(data.round().astype(np.uint8), 'RGBA')


def tracer(core, edge):
    """16 wide, 32 high: the front end (top) is bright and pointed, the tail thins out and breaks up."""
    rng = np.random.default_rng(3)
    w, h = 16, 32
    y, x = np.mgrid[0:h, 0:w]
    across, along = np.abs(x + .5 - w / 2) / (w / 2), (y + .5) / h                       # along: 0 the front end, 1 the tail
    half = np.where(along < .08, along / .08, 1 - (along - .08) * .72)
    d = across / np.maximum(half, .05)
    a = np.clip(1.15 - d, 0, 1) * np.clip(1.1 - along, 0, 1) ** .8
    a *= np.where((along > .45) & (rng.random((h, w)) < (along - .45) * .9), .35, 1)
    mix = np.clip(1.25 - d * 1.9, 0, 1)[..., None]
    return picture(rgb(core) * mix + rgb(edge) * (1 - mix), np.round(a * 8) / 8)


def hole(rim, crack, tier):
    size = 16
    rng = np.random.default_rng(20 + tier)
    img = np.zeros((size, size, 4))
    x, y = grid(size)
    r = np.hypot(x, y) * (1 + .22 * (noise(size, 5, rng) - .5))
    soot = np.clip(.95 - r, 0, 1) ** 1.5 * .55
    img[..., :3], img[..., 3] = rgb(crack), np.round(soot * 5) / 5
    for i in range(5 + tier):                                                            # cracks run out from it
        angle, at = i / (5 + tier) * math.tau + rng.uniform(-.3, .3), np.array([0.0, 0.0])
        for step in range(int(rng.integers(5, 8))):
            angle += rng.uniform(-.5, .5)
            at += (math.cos(angle), math.sin(angle))
            px, py = int(at[0] + 8), int(at[1] + 8)
            if 0 <= px < size and 0 <= py < size:
                img[py, px] = (*rgb(crack), .85 - step * .09)
    lip = (r > .20) & (r < .36)
    img[lip] = np.concatenate([np.repeat((rgb(rim) * (.75 + .5 * (y[lip] < 0)[:, None]))[:, :], 1, 0), np.full((lip.sum(), 1), 1.0)], 1)
    img[r <= .20] = (8, 7, 9, 1)
    return picture(img[..., :3], img[..., 3])


def model(name, elements):
    path = os.path.join(ASSETS, 'models/model_fx/gear', name + '.json')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump({'textures': {'0': 'circle_of_inevitability:model_fx/gear/' + name, 'particle': 'circle_of_inevitability:model_fx/gear/' + name},
                   'elements': elements}, f, separators=(',', ':'))


def flat(a, b, sides, uv=(0, 0, 16, 16)):
    return {'from': a, 'to': b, 'faces': {s: {'uv': list(uv), 'texture': '#0'} for s in sides}}


def save(img, kind, name):
    path = os.path.join(ASSETS, 'textures', kind, name + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)
    return img


def main():
    made = [save(p, 'particle/fx/gear', f'powder_{i}') for i, p in enumerate(powder())]
    made += [save(p, 'particle/fx/gear', f'soul_{i}') for i, p in enumerate(soul())]
    made.append(save(toll(), 'particle/fx/gear', 'toll'))
    for tier, (core, edge, rim, crack) in TIERS.items():
        made.append(save(tracer(core, edge), 'model_fx/gear', f'tracer_{tier}'))
        # 16 px wide in the file: RevolverFx scales the width down and the height up to the length of the line
        model(f'tracer_{tier}', [flat([0, 0, 8], [16, 16, 8], ('north', 'south')), flat([8, 0, 0], [8, 16, 16], ('east', 'west'))])
        made.append(save(hole(rim, crack, tier), 'model_fx/gear', f'hole_{tier}'))
        model(f'hole_{tier}', [flat([0, 0, 8], [16, 16, 8], ('north',))])
    if '--look' in sys.argv:
        sheet = Image.new('RGB', (len(made) * 136, 136), (86, 100, 120))
        for i, p in enumerate(made):
            big = p.resize((p.width * 128 // p.height, 128), 0)
            sheet.paste(big, (i * 136 + 4, 4), big)
        sheet.save(sys.argv[sys.argv.index('--look') + 1])


if __name__ == '__main__':
    main()
