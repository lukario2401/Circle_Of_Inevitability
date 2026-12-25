"""Draws The Fate Spindle (client/fate_spindle) without the game, the way the game would.

It runs SpindleDump.java for the shapes and draws them with the software renderer of The Last Hourglass's preview
(tools/model_gen/last_hourglass/preview.py), which keeps the game's rules: translucent faces sorted far to near by their middle,
every drawn pixel hides what comes after it behind it, faint texture spots skipped, two lights from above, no smoothing.

  J=src/main/java/net/lukario/circleofinevitability/client
  javac -d /tmp/spindle $J/uniqueness/{QuadMesh,HandPlace}.java $J/fate_spindle/Spindle{Shape,Pen,Eye,Thread,Motion}.java \
      tools/model_gen/fate_spindle/SpindleDump.java
  python3 tools/model_gen/fate_spindle/preview.py /tmp/spindle OUT_FOLDER [sealed unsealed in-hand icon]

Writes fate-spindle-sealed.png, -unsealed.png, -in-hand.png and -icon.png there (all of them, or the ones named). One picture alone, to
look at closely:

  python3 tools/model_gen/fate_spindle/preview.py /tmp/spindle OUT.png one still,judge,60 [width height yaw pitch distance backdrop up]

Needs Pillow and numpy.
"""
import importlib.util
import math
import struct
import subprocess
import sys
from multiprocessing import Pool
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[3]
spec = importlib.util.spec_from_file_location('hourglass_preview', ROOT / 'tools/model_gen/last_hourglass/preview.py')
kit = importlib.util.module_from_spec(spec)
spec.loader.exec_module(kit)
SMOOTH, UPRIGHT, Camera = kit.SMOOTH, kit.UPRIGHT, kit.Camera
CLASSES = '/tmp/spindle'
NAME = 'fate_spindle'
MIDDLE = 1.32 / 16                                              # its own middle lies so far below the grip (blocks)


def dump(pictures):
    """[(lit, glow)] for SpindleDump's pictures; each is (faces, 4, 8)."""
    data = subprocess.run(['java', '-cp', CLASSES, 'SpindleDump', *pictures], stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=True).stdout
    out, at = [], 0
    for _ in pictures:
        counts = struct.unpack_from('>ii', data, at)
        at += 8
        both = []
        for n in counts:
            both.append(np.frombuffer(data, '>f4', n * 32, at).reshape(n, 4, 8).astype(np.float64))
            at += n * 128
        out.append(tuple(both))
    return out


GLOW = (1, 1, 1, .92)                                           # FateSpindleGear.glowColour at rest


def layers_of(shape, turn, move, bright):
    tex = kit.texture('item/%s_model' % NAME)
    lit, glow = (kit.placed(f, turn, move) for f in shape)
    return [(lit, tex, (1, 1, 1, 1), True, bright), (glow, tex, GLOW, False, 1.0)]


def portrait(job):
    """One spindle alone: (picture, width, height, yaw, pitch, distance, backdrop, brightness, how far up it looks (blocks))."""
    picture, w, h, yaw, pitch, distance, kind, bright, up = job
    shape = dump([picture])[0]
    img = kit.backdrop(w * SMOOTH, h * SMOOTH, kind)
    p, y = math.radians(pitch), math.radians(yaw)
    eye = np.array([math.sin(y) * math.cos(p), math.sin(p), math.cos(y) * math.cos(p)]) * distance
    target = np.array([0, up, 0])
    kit.draw(img, Camera(eye + target, target, 22), layers_of(shape, UPRIGHT, (0, MIDDLE, 0), bright))
    return kit.shrink(img)


def main():
    global CLASSES
    CLASSES = sys.argv[1]
    if len(sys.argv) > 3 and sys.argv[3] == 'one':
        a = sys.argv[5:]
        got = [int(a[0]) if a else 700, int(a[1]) if len(a) > 1 else 1000] + [float(v) for v in a[2:5]]
        got += [0, 4, 3.6][len(got) - 2:]
        portrait((sys.argv[4], *got, a[5] if len(a) > 5 else 'dark', 1.0, float(a[6]) if len(a) > 6 else 0)).save(sys.argv[2])
        return


if __name__ == '__main__':
    main()
