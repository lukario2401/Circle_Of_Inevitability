"""Writes the Fool's Illusion double: a figure of gray fog in a hooded cape with the blank white mask (ModelFx).

python3 tools/model_gen/fool/illusion.py src/main/resources/assets/circle_of_inevitability

What the Fool looks like while the mask is worn is only the mask and the cape (and the gray fog), so the copy that
Illusion leaves behind for mobs to chase is just that: a hooded cape that hangs empty and a white mask in the hood.
Front = north. Pivot 8,0,8 (its feet); about 1.9 blocks tall.

Written here:
  models/model_fx/fool/illusion_double.json
  textures/model_fx/fool/illusion_double.png   (64x64)
FoolFightFx.DOUBLE plays it (.unshaded().seeThrough(), tinted a little see-through). Needs Pillow.
"""
import math
import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..'))
from modelkit import Texture, Model, ramp  # noqa: E402

CREDIT = "the Fool's Illusion: an empty hooded cape with the blank white mask (ModelFx). Front = north. Pivot 8,0,8 (feet)."

CLOAK = [(0.0, (58, 60, 68, 255)), (0.55, (40, 42, 50, 255)), (1.0, (24, 25, 31, 255))]
HOOD_IN = (12, 12, 16, 255)
MASK = (238, 236, 230, 255)
MASK_EDGE = (196, 194, 190, 255)
EYE = (30, 30, 36, 255)


def noise(x, y, seed=7):
    v = math.sin(x * 12.9898 + y * 78.233 + seed) * 43758.5453
    return v - math.floor(v)


def cloak(tx, ty, x, y, f):
    # vertical folds, darker toward the hem, a faint fog grain
    fold = 0.5 + 0.5 * math.sin(tx * math.pi * 5)
    c = ramp(CLOAK, ty * 0.85 + fold * 0.15)
    g = (noise(x, y) - 0.5) * 10
    hem = 1.0 if ty < 0.94 else 0.75
    return tuple(max(0, min(255, int((c[i] + g) * hem))) for i in range(3)) + (255,)


def hood(tx, ty, x, y, f):
    c = ramp(CLOAK, 0.3 + ty * 0.5)
    g = (noise(x, y, 3) - 0.5) * 8
    return tuple(max(0, min(255, int(c[i] + g))) for i in range(3)) + (255,)


def hood_inside(tx, ty, x, y, f):
    return HOOD_IN


def mask(tx, ty, x, y, f):
    # a blank oval: white, a soft edge, two narrow dark eye slits and nothing else
    dx, dy = (tx - 0.5) / 0.5, (ty - 0.5) / 0.5
    r = dx * dx * 0.9 + dy * dy
    if r > 1.0:
        return HOOD_IN
    for ex in (0.3, 0.7):
        if abs(tx - ex) < 0.11 and abs(ty - 0.42) < 0.05:
            return EYE
    shade = 1.0 - 0.12 * r
    c = MASK if r < 0.8 else MASK_EDGE
    return tuple(int(c[i] * shade) for i in range(3)) + (255,)


def main(assets):
    tex = Texture("fool/illusion_double", 64, 64, seed=11)
    tex.zone("cloak", 0, 0, 8, 12, cloak)
    tex.zone("cape", 8, 0, 16, 12, cloak)
    tex.zone("hood", 0, 12, 6, 16, hood)
    tex.zone("hood_in", 6, 12, 8, 16, hood_inside)
    tex.zone("mask", 8, 12, 12, 16, mask)

    m = Model("fool/illusion_double", tex, CREDIT)
    # the cape, widening to the hem
    m.cube("hem", (2.5, 0, 4.5), (13.5, 7, 11.5), "cloak")
    m.cube("body", (3, 7, 5), (13, 15, 11), "cloak")
    m.cube("shoulders", (3.5, 15, 5.5), (12.5, 22, 10.5), "cloak")
    # the back of the cape, hanging a little away (it sways in the fog)
    m.cube("cape_back", (3, 1, 11), (13, 22, 12), "cape", rot=(-11.25, "x", (8, 22, 12)))
    # the hood: open at the front, dark inside, the mask a little behind its rim
    m.cube("hood", (4.5, 22, 5), (11.5, 30, 11.5), "hood", faces={"north": "hood_in"})
    m.cube("hood_rim", (4.5, 29, 4.2), (11.5, 30.5, 5), "hood")
    m.cube("mask", (5.5, 22.8, 4.5), (10.5, 28.8, 4.9), "mask", skip=("south",))
    m.save(assets)
    tex.save(assets)
    print("wrote fool/illusion_double")


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "src/main/resources/assets/circle_of_inevitability")
