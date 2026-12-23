"""Figures that breathe and walk, for the Mythical Forms (forms_higher.py): seven frames, 0 stands, 1 stands and has breathed in,
2 to 6 are one round of its walk (2 the left foot is down in front, 3 it passes, 4 the right foot, 5 it passes, 6 = 2), so a loop
goes 0 1 0 1 or 2 3 4 5 6 and begins again (.frames(7).smooth(); SecondLawFxHigher.Worn plays them).

    for f in range(FRAMES): w = walk(f, stride=24, knee=34, bob=.5, sway=4, arms=12)      what every joint does in frame f
    tube(m, name, p, q, radii, look)             a round limb from p to q; radii from its top to its end
    swept(m, name, spine, radii, look)           a body along a bent spine
    lump(m, name, at, normal, r, look)           a swelling, open below
    with m.turned(place(joint, x=.., z=..)):     a limb hung in its joint; x > 0 swings what hangs forward, z > 0 to the right
"""
import math

import numpy as np

from kit import facing, lathe, lid, place, unit

FRAMES = 7


class Walk:
    """w.left, w.right: the legs; w.left_knee, w.right_knee; w.arm: the right arm (the left goes the other way); w.up; w.lean; w.breath 0..1;
    w.turn: the shoulders against the hips."""


def walk(f, stride=24.0, knee=34.0, bob=.5, sway=4.0, arms=12.0):
    w = Walk()
    w.moving = f >= 2
    if not w.moving:
        w.left = w.right = w.left_knee = w.right_knee = w.arm = w.lean = w.up = w.turn = 0.0
        w.breath = float(f)
        w.phase = 0.0
        return w
    a = math.tau * (f - 2) / 4
    w.phase = a
    w.left, w.right = stride * math.cos(a), -stride * math.cos(a)
    lifts = lambda s: max(0.0, s)
    w.left_knee, w.right_knee = -knee * lifts(-math.sin(a)) - 5, -knee * lifts(math.sin(a)) - 5
    w.left += .5 * knee * lifts(-math.sin(a))
    w.right += .5 * knee * lifts(math.sin(a))
    w.arm = arms * math.cos(a)                                          # with the left leg
    w.up, w.lean = -bob * math.cos(2 * a), sway * math.sin(a)
    w.breath, w.turn = .5, -.35 * arms * math.cos(a)
    return w


def tube(m, name, p, q, radii, look, segs=8, squash=1.0, dent=None, spin=0.0, ends=True, lap=1.05):
    """radii: numbers, or (where 0..1 from the top, radius). ends: closes both."""
    p, q = np.array(p, float), np.array(q, float)
    long = float(np.linalg.norm(p - q))
    rows = [(r if isinstance(r, tuple) else (i / (len(radii) - 1), r)) for i, r in enumerate(radii)]
    with m.turned(facing(q, p - q, spin)):
        lathe(m, name, [(r, long * (1 - t)) for t, r in rows], look, segs, dent=dent, squash=squash, lap=lap)
        if ends:
            top, low = (look, look) if not look.startswith('@') else ((look, .3, 0, .5, .12), (look, .3, .88, .5, 1))
            lid(m, name + '_a', (0, long, 0), rows[0][1], top, segs=segs)
            lid(m, name + '_z', (0, 0, 0), rows[-1][1], low, (0, -1, 0), segs)


def ring(at, forward, rx, rz, segs, across=(1, 0, 0), dent=lambda s: 1.0):
    """Points of one ring round 'at' whose axis is 'forward' (up the body); 0 = its front, running to its right as seen from outside."""
    ax, up = unit(across), unit(forward)
    back = unit(np.cross(ax, up))
    out = []
    for s in range(segs):
        a = math.tau * s / segs
        k = dent(s)
        out.append(np.array(at, float) - ax * rx * k * math.sin(a) - back * rz * k * math.cos(a))
    return out


def swept(m, name, spine, look, segs=12, dent=None, back=None, lap=1.05, wave=None, fit=1.0):
    """spine: rows of (point, rx, rz) from the top; dent(row, seg) scales a radius; wave(row, angle) too (folds)."""
    pts = [np.array(s[0], float) for s in spine]
    grid = []
    for i, (p, rx, rz) in enumerate(spine):
        up = pts[max(0, i - 1)] - pts[min(len(pts) - 1, i + 1)]
        grid.append(ring(p, up, rx, rz, segs, dent=lambda s, i=i: (dent(i, s) if dent else 1) * (wave(i, math.tau * s / segs) if wave else 1)))
    m.skin(name, grid, look, back=back, lap=lap, fit=fit)
    return grid


def lump(m, name, at, normal, r, look='@swollen_lump', segs=7, high=1.0, spin=0.0):
    with m.turned(facing(at, normal, spin)):
        lathe(m, name, [(r * .42, r * .92 * high), (r * .84, r * .56 * high), (r * 1.0, -.18 * r)], look, segs)
        lid(m, name + '_lid', (0, r * .92 * high - .01, 0), r * .44, (look, .3, 0, .5, .12) if look.startswith('@') else look, segs=segs)


def on_oval(at, rx, rz, deg, out=1.0):
    """A place on an upright oval (0 = front, 90 = right) and the way it looks."""
    a = math.radians(deg)
    p = np.array([at[0] + rx * out * math.sin(a), at[1], at[2] - rz * out * math.cos(a)])
    return p, unit((math.sin(a) / rx, 0, -math.cos(a) / rz))


__all__ = ['FRAMES', 'walk', 'tube', 'ring', 'swept', 'lump', 'on_oval', 'place', 'facing']
