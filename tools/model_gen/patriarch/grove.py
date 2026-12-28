"""Shelf 'grove': key 5 (Fallen Tree Spirit) and the Desire Priest's page: the face on the Host Tree, vines, the branch arrow, the flower as
tall as a door, dreams, cues. The prayers, treants and the Wooden Castle: treants.py (same shelf).
"""
import math

import numpy as np

import textures  # noqa: F401
from kit import TAU, V, Thing, add, ball, facing, frames, lathe, lerp, lid, place, shelf, through, unit
from street import bloom

grove = shelf('grove')


@grove
def host_face():
    """The carved face of a Host Tree, to lay on the side of a log: its back is z 0, it looks to -Z, the middle of the block face at y 8.
    Frames 0 asleep, 1 eyes open (the tree is struck), 2 crying out."""
    def build(m, f):
        for i, x in enumerate((-6.6, -3.4, 0, 3.4, 6.6)):              # the bark parts round it
            m.limb(f'rim{i}', [(x, -.4, -.2), (x * 1.18, 3, -.5 - (i % 2) * .4)], .9, 1.5, 'bark_dark', 6)
            m.limb(f'top{i}', [(x, 16.4, -.2), (x * 1.16, 13.6, -.5 - (i % 2) * .4)], .9, 1.4, 'bark_dark', 6)
        for s in (-1, 1):
            m.limb(f'side{s}', [(s * 6.2, 1, -.3), (s * 7.9, 6, -.9), (s * 7.2, 11, -.7), (s * 6.0, 15.4, -.3)], 1.5, 1.2, 'bark', 7, n=6)
        m.face('f', (0, 8, -.2), 12.4, 14.4, 'wood_face', eyes=('closed', 'open', 'hollow')[f], mouth=('rest', 'rest', 'open')[f], deep=3.0, brows='bark_dark', lips='face_shade')
        for i in range(7):
            x = -6 + i * 2
            m.leaf(f'hair{i}', (x, 15.6, -1.4), (x * 1.3, 17.6 - abs(x) * .7 - (i % 2) * 2.2, -3.2), 3.2, (0, .4, -1), '@leaf_mother', bend=.6, fold=14, parts=1)
        for s in (-1, 1):
            m.thread(f'sap{s}', [(s * 2.6, 9.0, -3.3), (s * 2.9, 6.4 - f, -3.4)], .45 if f == 2 else .02, 'pollen')
    made = frames('the face that says a guest lives here', 3, build)
    made[0].flip = True                                                 # its eyes are other pieces in each: never .smooth()
    return made


def _vine(m, name, root, height, grown, turn_, lean, curl, seed=0):
    """One vine out of the ground: grown 0..1, its end curling inward by curl."""
    root = V(root, float)
    out = unit((root[0], 0, root[2])) if np.linalg.norm((root[0], root[2])) > .1 else V((0, 0, 1.0))
    side = np.cross(out, (0, 1, 0))
    pts = []
    n = 12
    for i in range(n + 1):
        t = i / n * grown
        wig = math.sin(t * 7 + seed) * 2.2 * t
        inward = -out * (lean * t * t + curl * max(0, t - .6) ** 2 * 40)
        y = height * t - curl * max(0, t - .65) ** 2 * height * 1.4
        pts.append(root + inward + side * wig + V((0, y, 0)))
    m.tube(name, pts, lambda t: (1.9 * (1 - t) + .35) * min(1, .35 + grown), 'vine', 6, up=(.2, .1, 1))
    for i, k in enumerate((3, 5, 7, 9, 11)):
        d = unit(side * (1 if i % 2 else -1) + out * .4 + (0, .5, 0))
        size = 5.4 * min(1, grown * 1.3) * (1 - i * .09)
        m.leaf(f'{name}l{i}', pts[k], pts[k] + d * max(.1, size), max(.1, size * .62), (0, 1, 0), '@leaf_mangrove', bend=.6, fold=12, parts=1)
    for i, k in enumerate((4, 8)):
        d = unit(-side * (1 if i else -1) - out * .3)
        m.fang(f'{name}t{i}', pts[k], d, 2.4 * grown + .05, 1.0, 'bark_red', thick=.6)


@grove
def vines():
    """Vines: five come out of the ground round a spot and close. Frames 0 just breaking out, 1 half, 2 reaching, 3 curled in."""
    def build(m, f):
        grown, curl, lean = ((.12, 0, 0), (.55, .1, 1), (1.0, .12, 2), (1.0, .7, 9))[f]
        for i in range(5):
            a = TAU * i / 5 + .5
            _vine(m, f'v{i}', (math.sin(a) * 13, 0, -math.cos(a) * 13), 30 + (i % 3) * 4, grown, a, lean, curl, i * 1.7)
        for i in range(9):
            a = i * 2.39996
            at = V((math.sin(a) * (10 + i % 3 * 4), .4, -math.cos(a) * (10 + i % 3 * 4)))
            m.fang(f'clod{i}', at, (math.sin(a) * .5, 1, -math.cos(a) * .5), 2.0 + (i % 2) * 2, 3.4, 'bark_dark', thick=.8)
    return frames('vines', 4, build)


@grove
def vine_grip():
    """Vines wound round a held body (feet at y 0). Frames 0 loose, 1 drawn tight. Also what Drink Deep drinks through."""
    def build(m, f):
        k = (1.35, 1.0)[f]
        for v in range(3):
            pts = []
            for i in range(25):
                t = i / 24
                a = t * TAU * 2.2 + v * TAU / 3
                r = (7.2 + math.sin(i * 1.3 + v) * .5) * (k if i > 2 else 1.6)
                pts.append(V((math.sin(a) * r, t * (24 - v * 3), -math.cos(a) * r)))
            m.tube(f'v{v}', pts, lambda t: 1.3 * (1 - t) + .3, 'vine', 5, up=(.2, 1, .1))
            for i in (6, 12, 18):
                out = unit((pts[i][0], .4, pts[i][2]))
                m.leaf(f'l{v}{i}', pts[i], pts[i] + out * 4.2, 2.8, (0, 1, 0), '@leaf_mangrove', fold=10, parts=1)
            bloom(m, f'b{v}', pts[-1], (pts[-1][0], 4, pts[-1][2]), 2.2, open_=.5 + .4 * f, leaves=False, seed=v)
    return frames('held', 2, build)


@grove
def vine_length():
    """A length of vine one block long, standing from y 0 to 16: stretch it for the swing."""
    m = Thing('a length of vine')
    pts = [V((math.sin(i / 8 * TAU) * .9, i * 2, math.cos(i / 8 * TAU) * .9)) for i in range(9)]
    m.tube('v', pts, 1.0, 'vine', 6, up=(1, 0, .1), ends=False)
    for i in (2, 6):
        s = 1 if i == 2 else -1
        m.leaf(f'l{i}', pts[i], pts[i] + (s * 4.4, 2.0, s * 1.4), 2.8, (0, 1, 0), '@leaf_mangrove', fold=10, parts=1)
    return m


@grove
def drink():
    """Drink Deep: beads of strength running along a root toward -Z, one block long. Frames 0 1 2 they move on (loop them)."""
    def build(m, f):
        m.limb('root', [(0, 0, 8), (.6, .3, 3), (-.6, .2, -3), (0, 0, -8)], 1.1, 1.1, 'bark', 6, n=6, ends=False)
        for i in range(4):
            z = 8 - ((i * 4 + f * 4 / 3) % 16)
            ball(m, f'b{i}', (math.sin(z / 8 * math.pi) * .5, 1.4, z), .9, 'light_rose', 7, 4)
            ball(m, f'c{i}', (math.sin(z / 8 * math.pi) * .5, 1.4, z), 1.4, 'mist_perfume', 7, 4)
    return frames('drinking', 3, build)


def _branch(m, name, pts, r0, seed=0, leaves=5):
    pts = [V(p, float) for p in pts]
    m.limb(name, pts, r0, .12, 'bark', 6, n=max(5, len(pts)))
    rnd = np.random.RandomState(seed)
    line = through(pts, 12)
    for i in range(leaves):
        k = 3 + int(i * 8 / max(1, leaves))
        d = unit(rnd.rand(3) * 2 - 1 + (0, .6, .9))
        m.leaf(f'{name}l{i}', line[k], line[k] + d * 4.2, 2.6, (0, 1, 0), '@leaf_oak', bend=.4, fold=14, parts=1)


@grove
def branch_arrow():
    """Branch Arrow: a sharpened branch that flies to -Z, its middle at the pivot."""
    m = Thing('a branch for an arrow')
    _branch(m, 'b', [(0, 0, -12), (.4, .3, -4), (-.3, -.2, 3), (.2, .2, 12)], 1.25, 1, 4)
    m.fang('tip', (0, 0, -11.6), (0, 0, -1), 6.0, 2.6, 'face_pale', thick=.9)
    for i, d in enumerate(((1, .4, 0), (-.8, .9, 0), (0, -1, 0))):
        m.leaf(f'f{i}', (0, 0, 8), V((0, 0, 14)) + unit(d) * 3.6, 3.4, np.cross(unit(d), (0, 0, 1)), '@leaf_birch', fold=6, parts=1)
    bloom(m, 'bud', (0, 1.6, -2), (0, 1, -.3), 1.7, open_=.5, leaves=False)
    return m


@grove
def branch_knot():
    """The third arrow: the three grow together through a body and root it to the ground (round a body, feet at y 0). Frames 0 three, 1 grown."""
    def build(m, f):
        for i in range(3):
            a = TAU * i / 3 + .4
            d = V((math.sin(a), 0, -math.cos(a)))
            mid = V((0, 16 + (i - 1) * 3, 0))
            out = mid + d * 14 + (0, 3 - i * 2, 0)
            _branch(m, f'a{i}', [out, mid + d * 6, mid - d * 5, mid - d * 10], 1.4, i, 4)
            end = V((math.sin(a) * 13, .4, -math.cos(a) * 13))
            grow = (.02, 1.0)[f]
            start = out.copy()
            pts = [start, lerp(start, start + d * 4 - (0, 7, 0), grow), lerp(start, end, grow), lerp(start, end * 1.25, grow)]
            _branch(m, f'r{i}', pts, (.2, 1.3)[f], i + 7, 2)
        for i in range(3):
            pts = [V((math.sin(TAU * j / 10 + i * 2) * 6.4, 13 + i * 3 + math.sin(j) * .8, -math.cos(TAU * j / 10 + i * 2) * 6.4)) for j in range(int(10 * (.15, 1)[f]) + 1)]
            pts = [pts[min(j, len(pts) - 1)] + (0, j * .01, 0) for j in range(11)]
            m.tube(f'k{i}', pts, (.15, .9)[f], 'bark', 5)
    return frames('grown together', 2, build)


@grove
def mirage_flower():
    """Mirage and Dream: a flower as tall as a door, that closes on whoever arrives. Frames 0 wide open, 1 half, 2 shut."""
    def build(m, f):
        openness = (1.05, .6, .06)[f]
        m.petals('floor', (0, 1.0, 0), (0, 1, 0), 17, 8, '@leaf_mother', 1.0, w=11, cup=.05, parts=2, spin=.4)
        for ring, (n, long, o, lift, spin) in enumerate(((7, 34, 1.0, 1.4, 0), (6, 30, .72, 2.4, .45), (5, 24, .46, 3.4, .9))):
            for i in range(n):
                a = TAU * i / n + spin
                out = V((math.sin(a), 0, -math.cos(a)))
                root = V((0, lift, 0)) + out * (5.5 - ring * 1.2)
                q = math.radians(78 * openness * o - 8 * (1 - openness))
                belly = root + out * (math.sin(q) * long * .5 + 5 * (1 - openness)) + (0, math.cos(q) * long * .55, 0)
                tip = root + out * (math.sin(q) * long - (1 - openness) * 4) + (0, math.cos(q) * long * (.94 if openness < .5 else 1), 0)
                pts = [root, lerp(root, belly, .55) + out * 2 * (1 - openness), belly + out * 1.5, tip]
                widths = (long * .2, long * .42, long * .5, long * .34)
                side = np.cross(out, (0, 1, 0))
                grid = [[p - side * w / 2, p, p + side * w / 2] for p, w in zip(pts, widths)]
                grid[1][1] = grid[1][1] + out * 1.4
                grid[2][1] = grid[2][1] + out * 1.8
                look = ('blossom', 'blossom', 'blossom_pale')[ring]
                m.skin(f'p{ring}{i}', grid[::-1], look, closed=False, back=('blossom_deep', 'blossom', 'blossom')[ring], lap=1.12, lap_h=1.05, fit=.8)
        for i in range(8):                                             # its stamens
            a = TAU * i / 8
            tip = V((math.sin(a) * 5 * openness, 16 + (i % 3) * 2, -math.cos(a) * 5 * openness))
            m.thread(f's{i}', [(0, 3, 0), lerp(V((0, 3, 0)), tip, .5) + (math.sin(a), 0, -math.cos(a)), tip], .55, 'vine')
            ball(m, f'a{i}', tuple(tip), 1.1, 'pollen', 6, 3)
    return frames('a flower as tall as a door', 3, build)


def _bubble(m, f, ring):
    for i, r in enumerate((9.0, 10.2)):
        ball(m, f'bub{i}', (0, 11, 0), r + (f * .4 if i else 0), 'light_soul', 12, 7)
    m.ring_of('o', (0, 11, 0), 11.2, .5, .5, ring, 28, tilt=(0, .2, 1))
    for i in range(3):
        ball(m, f'small{i}', (-6.4 - i * 2.6 - f * .5, 2.6 - i * 2.4, 0), 1.9 - i * .45, 'light_soul', 7, 4)


@grove
def dream_true():
    """The wish comes true: a dream with a present in it. Frames 0 1 it breathes."""
    def build(m, f):
        _bubble(m, f, 'gold_bright')
        y = 10 + f * .8
        m.brick('box', (-3.6, y - 3.4, -3.6), (3.6, y + 2, 3.6), 'blossom')
        m.brick('lid', (-4.1, y + 2, -4.1), (4.1, y + 3.8, 4.1), 'blossom_pale')
        m.brick('band_a', (-.9, y - 3.5, -4.3), (.9, y + 3.95, 4.3), 'gold')
        m.brick('band_b', (-4.3, y - 3.5, -.9), (4.3, y + 3.95, .9), 'gold')
        for s in (-1, 1):
            m.thread(f'bow{s}', [(0, y + 3.9, 0), (s * 3, y + 6.4, 0), (s * 3.4, y + 4.4, 0), (0, y + 3.9, 0)], .8, 'gold_bright')
    return frames('the wish comes true', 2, build)


@grove
def dream_denied():
    """The wish is denied: the same, broken and dark. Frames 0 1."""
    def build(m, f):
        _bubble(m, f, 'velvet_red')
        rnd = np.random.RandomState(4)
        for i in range(12):
            d = unit(rnd.rand(3) * 2 - 1)
            at = V((0, 10, 0)) + d * (3.0 + f * 1.2)
            with m.turned(place(tuple(at), x=i * 61, y=i * 37, z=i * 83)):
                m.fang(f'sh{i}', (0, -1.6, 0), (.2, 1, 0), 3.8, 3.0, ('blossom_deep', 'night', 'gold_dark')[i % 3], parts=1, thick=.2)
        m.thread('crack', [(3, 20, -8), (-1, 15, -10.2), (2, 11, -10.6), (-2, 7, -10), (0, 2.6, -8)], .55, 'night')
    return frames('the wish is denied', 2, build)


@grove
def dream_remembered():
    """The wish is remembered: a dream with a folded note in it. Frames 0 1."""
    def build(m, f):
        _bubble(m, f, 'light_green')
        with m.turned(place((0, 10.6 + f * .8, 0), y=12, z=-8)):
            m.panel('note', (0, 0, 0), (0, 1, 0), (0, 0, -1), 9, 10.5, '@writing', '@writing')
            m.slab('seal', (0, -2.2, -.3), (0, -4.6, -.3), 2.4, .6, (0, 0, -1), 'ribbon')
            ball(m, 'wax', (0, -3.2, -.8), 1.5, 'velvet_red', 8, 4, 0, 0, 1)
    return frames('the wish is remembered', 2, build)


@grove
def cue_seed():
    """A Cue planted: a little knot of thread with something small and shiny hanging from it, over the head. Frames 0 1 it swings."""
    def build(m, f):
        sway = (-.22, .22)[f]
        m.limb('twig', [(-8, 15, 0), (-2, 16.4, 0), (3, 15.6, 0), (8, 16.6, 0)], 1.2, .5, 'bark', 6, n=6)
        for i, x in enumerate((-5, 2, 6.4)):
            m.leaf(f'l{i}', (x, 16, 0), (x + 2.6, 19 - (i % 2) * 1.6, 1.2), 2.8, (0, 0, -1), '@leaf_mother', bend=.4, parts=1)
        top = V((-.4, 15.8, 0))
        end = top + (math.sin(sway) * 9, -math.cos(sway) * 9, 0)
        m.thread('string', [top, end], .35, 'string')
        m.ring_of('loop', tuple(end + (0, -.8, 0)), 1.0, .4, .4, 'gold_dark', 10, tilt=(0, 0, 1))
        with m.turned(place(tuple(end), z=math.degrees(sway), about=(0, 0, 0))):
            lathe(m, 'bell', [(.9, -1.6), (2.4, -3.2), (2.6, -5.0), (3.6, -6.4)], 'gold', 10)
            lid(m, 'top', (0, -1.6, 0), .95, 'gold', segs=10)
            ball(m, 'clap', (0, -6.8, 0), 1.1, 'light_rose', 7, 4)
    return frames('a sentence waiting for its moment', 2, build)


@grove
def cue_wakes():
    """A Cue that goes off: a ring of rose light and seeds bursting round a head. Frames 0 1 2."""
    def build(m, f):
        r = (3, 9, 13)[f]
        m.ring_of('a', (0, 8, 0), r, (1.6, .9, .3)[f], .5, 'light_rose', 26, tilt=(0, 0, 1))
        m.ring_of('b', (0, 8, 0), r * .62, (1.0, .7, .25)[f], .5, 'light', 20, tilt=(0, 0, 1))
        for i in range(10):
            a = TAU * i / 10
            at = V((math.sin(a) * r * 1.15, 8 + math.cos(a) * r * 1.15, 0))
            d = V((math.sin(a), math.cos(a), 0))
            m.leaf(f's{i}', at, at + d * (3.6, 3.4, 1.6)[f], (1.8, 1.7, .8)[f], (0, 0, -1), '@petal', bend=.3, parts=1)
    return frames('now', 3, build)


@grove
def will_to_live():
    """Will to Live: a shoot that comes up again, in a ring of green light (over a friend's heart or head). Frames 0 shoot, 1 unfolded."""
    def build(m, f):
        k = (.45, 1.0)[f]
        m.thread('stem', [(0, 1, 0), (.8 * k, 1 + 5 * k, 0), (-.2, 1 + 10 * k, 0)], 1.0, 'vine')
        top = V((-.2, 1 + 10 * k, 0))
        for s in (-1, 1):
            d = V((s * 1.0, .75 - f * .25, 0))
            m.leaf(f'l{s}', top - (0, 1.2 * k, 0), top + unit(d) * 8 * k, 4.6 * k, (0, 0, -1), '@leaf_azalea', bend=1.0 * k, parts=2)
        bloom(m, 'b', tuple(top + (0, 2.4 * k, 0)), (0, 1, -.6), 2.6 * k + .4, look='blossom', open_=.3 + .6 * f, leaves=False)
        m.ring_of('o', (0, 7, .5), 4 + 6 * k, .55, .4, 'light_green', 28, tilt=(0, 0, 1))
        for i in range(8):
            a = TAU * i / 8 + .3
            d = V((math.sin(a), math.cos(a), 0))
            m.thread(f'r{i}', [V((0, 7, .5)) + d * (5 + 6 * k), V((0, 7, .5)) + d * (6.4 + 8 * k)], .5, 'light_green')
    return frames('it wants to live', 2, build)


@grove
def falling_leaves():
    """A Host Tree that loses its leaves: leaves drifting down, 3 blocks wide. Frames 0 1 2 loop."""
    def build(m, f):
        rnd = np.random.RandomState(9)
        for i in range(34):
            x, z = (rnd.rand() - .5) * 44, (rnd.rand() - .5) * 44
            y = 30 - ((rnd.rand() * 30 + f * 10) % 30)
            a = rnd.rand(3) * 360 + f * 80
            with m.turned(place((x + math.sin(f * 2 + i) * 2, y, z), x=a[0] % 120 - 60, y=a[1], z=a[2] % 120 - 60)):
                m.leaf(f'l{i}', (0, -1.8, 0), (0, 1.8, 0), 2.6, (0, 0, -1), ('@leaf_oak', '@leaf_mother', '@leaf_birch')[i % 3], parts=1)
    return frames('the tree loses its leaves', 3, build)


@grove
def page_of_light():
    """Page of Light: something nobody should read, open in the air, 3 blocks wide. Frames 0 1 2 its leaves turn."""
    def build(m, f):
        for s in (-1, 1):
            grid = []
            for i in range(2):
                y = 34 - i * 28
                row = [V((s * x, y + math.sin(x / 19 * math.pi) * 2.2 - x * .1, -math.sin(x / 19 * math.pi) * 4 + x * .28)) for x in (0, 6, 12, 19)]
                grid.append(row)
            m.skin(f'page{s}', [r[::-1] if s > 0 else r for r in grid] if False else [r if s < 0 else r[::-1] for r in grid], '@writing', closed=False, back='paper', lap=1.04)
        a = (.25, .5, .75)[f] * math.pi
        grid = [[V((math.cos(a) * x, (34 - i * 28) + math.sin(x / 18 * math.pi) * 3, -math.sin(a) * x - 1)) for x in (0, 6, 12, 18)] for i in range(2)]
        m.skin('turning', grid, '@writing', closed=False, back='@writing', lap=1.04)
        m.limb('spine', [(0, 4.6, .6), (0, 34.6, .6)], 1.4, 1.4, 'gold_dark', 8)
        for i in range(18):
            a2 = TAU * i / 18 + f * .12
            d = V((math.cos(a2), math.sin(a2), 0))
            m.thread(f'ray{i}', [V((0, 20, 3)) + d * 22, V((0, 20, 3)) + d * (28 + (i % 3) * 4 + f)], .8 if i % 2 else .45, 'light')
        for i in range(8):
            a3 = i * 2.4 + f * .7
            at = V((math.sin(a3) * (8 + i), 40 + (i * 3 + f * 4) % 12, -3 - math.cos(a3) * 3))
            with m.turned(place(tuple(at), z=i * 47 + f * 30, y=i * 71)):
                m.panel(f'sc{i}', (0, 0, 0), (0, 1, 0), (0, 0, -1), 3.0, 3.8, '@writing', '@writing')
    return frames('a page of light', 3, build)
