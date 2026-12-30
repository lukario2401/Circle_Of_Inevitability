"""Draws the revolver in the hand as RevolverMotion moves it, frame by frame, without the game.

    python3 tools/model_gen/gear/film.py out.png 3 0,1,2,3,5,8 0:fire                   tier 3, these ticks, a shot at tick 0
    python3 tools/model_gen/gear/film.py out.png 1 0,6,12,16,20,30,40 rounds=1 0:reload
"""
import math
import os
import subprocess
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import revolver
from gear_kit import ROOT, render, sheet, turned

# the same numbers as client/revolver/RevolverClient (IN_VIEW and GRIP)
GRIP, FINGER = np.array([0, -5.2, 5.0]), np.array([0, -5.0, 1.2])
RIGHT, UP, NEAR, SCALE, YAW, PITCH, ROLL = .43, -.37, -.66, .68, -4, 2.5, 0


def frames(tier, last, events, step=.25, timing=()):
    out = '/tmp/gear_film'
    os.makedirs(out, exist_ok=True)
    java = os.path.join(ROOT, 'src/main/java/net/lukario/circleofinevitability/client/revolver/RevolverMotion.java')
    subprocess.run(['javac', '-d', out, java, os.path.join(HERE, 'MotionDump.java')], check=True)
    text = subprocess.run(['java', *timing, '-cp', out, 'MotionDump', str(tier), str(last), str(step), *events], check=True, capture_output=True, text=True).stdout
    return {round(float(r[0]), 2): [float(v) for v in r] for r in (line.split() for line in text.splitlines())}


def poses(v, hang=0.0):
    """The parts of this frame, as Gear.quads takes them, and the parts to leave out."""
    drum, hammer, trigger, crane, ejector = v[7:12]
    p = {'drum': (turned(0, 0, drum), (0, 0, 0)), 'hammer': (turned(hammer, 0, 0), (0, 0, 0)), 'trigger': (turned(trigger, 0, 0), (0, 0, 0)),
         'crane': (turned(0, 0, crane), (0, 0, 0)), 'ejector': (np.eye(3), (0, 0, ejector)), 'charm': (turned(v[13] - hang, 0, v[14]), (0, 0, 0))}
    out = set()
    for i in range(6):
        shown, nose, slide = v[20 + i * 3:23 + i * 3]
        p[f'round_{i}'] = (np.eye(3), (0, 0, slide))
        if not shown:
            out |= {f'round_{i}', f'tip_{i}'}
        if not nose:
            out.add(f'tip_{i}')
    look = int(v[16]) % 2
    out.add(f'flash_{1 - look}')
    if v[15] <= 0:
        out.add(f'flash_{look}')
    else:
        p[f'flash_{look}'] = (turned(0, 0, 77 * v[16]) * (.55 + .45 * v[15]), (0, 0, 0))
    return p, out


def in_view(g, v, size=(480, 300), **more):
    pitch, yaw, roll, right, up, back = v[1:7]
    turn = turned(0, -(YAW + yaw), 0) @ turned(PITCH + pitch, 0, 0) @ turned(0, 0, -(ROLL + roll))
    twirl = turned(v[12], 0, 0)
    p, out = poses(v, hang=PITCH + pitch)
    q = []
    for c, spot, n, glow in g.quads(p, [k for k in g.parts if k not in out]):
        c = (c - FINGER) @ twirl.T + FINGER
        q.append(((c - GRIP) @ turn.T * SCALE / 16 + (RIGHT + right, UP + up, NEAR + back), spot, turn @ twirl @ n, glow))
    return render([(q, g.image)], (0, 0, 0), (0, 0, -1), size, fov=70, back=(120, 150, 190), **more)


def main():
    out, tier, ticks, events = sys.argv[1], int(sys.argv[2]), [float(t) for t in sys.argv[3].split(',')], sys.argv[4:]
    g = revolver.revolver(tier).paint(rays=16)
    f = frames(tier, max(ticks), events)
    sheet([in_view(g, f[round(t, 2)]) for t in ticks], 4).save(out)


if __name__ == '__main__':
    main()
