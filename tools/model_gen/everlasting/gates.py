"""The seven gates and the Formless Door. Each is a frame (gate_ID), two leaves (gate_ID_left, _right: left as seen from the front,
that is the +X side, their hinge at x 0) and the light behind them (gate_ID_sky). HINGE says where the hinges stand in the frame;
EverlastingFx.hinge has the same numbers. The opening is 34 wide and 48 high (silver: round, 40 across), a gate about 3.3 blocks
wide and 4.3 high at scale 1.
"""
import math

import numpy as np

from emblems import GATES
from kit import Over, Thing, ball, facing, lathe, lid, model, oval, place, plate
from textures import art, flat, Ink, metal, picture, ramp, soft_noise, stack

HINGE = {g: 17 for g in GATES}
HINGE['silver'] = 20
ROUND = (0, 25.4, 20)                                                  # the round door of the moon: middle x, y, radius


# ------------------------------------------------------------------ pictures only gates use

def _emblem_plate(g):
    def made():
        from emblems import emblem
        return emblem(g, 32, outline=False)
    made.__name__ = 'emblem_' + g
    return plate(made)


for _g in GATES:
    _emblem_plate(_g)


@plate
def feather():
    """A steel feather, its tip above."""
    w, h = 24, 64
    i = Ink(w, h, units=(12, 32)).blob([(6, .4), (9.4, 6), (10.6, 16), (9, 26), (6.6, 31.6), (5.2, 31.6), (2.6, 26), (1.4, 16), (3, 6)])
    for y in (9, 15.4, 22):
        i.cut(i.new().poly([(12.4, y), (12.4, y + 1.1), (8, y + 3.6)]))
        i.cut(i.new().poly([(-.4, y + 2), (-.4, y + 3.1), (4, y + 5.4)]))
    barbs = np.asarray(Ink(w, h, units=(12, 32)).line([(6, 1), (6, 31.6)], .8).mask)
    u = (np.mgrid[0:h, 0:w][1] + .5) / w
    v = (np.mgrid[0:h, 0:w][0] + .5) / h
    fine = .5 + .5 * np.sin((v * 30 + np.abs(u - .5) * 14) * math.tau / 2)
    c = ramp(np.clip(.28 + fine * .22 + (1 - v) * .32 + (.5 - u) * .35, 0, 1), '4E7C8C', '9FD0E0', 'E3F7FD', 'FFFFFF')
    c = c * (1 - barbs[..., None] * .8) + art.rgb('5F909F') * barbs[..., None] * .8
    return picture(c, i.mask)


@plate
def fan_petal():
    """A pane of rose glass in Venus's window, its foot below."""
    w, h = 32, 48
    i = Ink(w, h, units=(16, 24)).blob([(8, .5), (13.4, 3.4), (15, 9), (11.6, 17), (8.6, 23.8), (7.4, 23.8), (4.4, 17), (1, 9), (2.6, 3.4)])
    inner = Ink(w, h, units=(16, 24)).blob([(8, 2.6), (12, 5), (13, 9.4), (10.2, 16.6), (8, 21.8), (5.8, 16.6), (3, 9.4), (4, 5)])
    v = (np.mgrid[0:h, 0:w][0] + .5) / h
    glass = ramp(v, 'FFF3F6', 'FFC6DA', 'E9A6BE')
    rim = ramp(1 - v * .8, 'A9627E', 'E9A6BE', 'FFF3F6')
    m = inner.mask[..., None]
    vein = Ink(w, h, units=(16, 24)).line([(8, 21), (8, 5)], .6).line([(8, 13), (4.8, 7.6)], .45).line([(8, 13), (11.2, 7.6)], .45).mask[..., None]
    c = rim * (1 - m) + glass * m
    c = c * (1 - vein * .7) + art.rgb('FFF3F6') * vein * .7
    return picture(c, i.mask * (1 - inner.mask * .3))


@plate
def tongue():
    """A tongue of the sun, its tip above."""
    w, h = 24, 64
    i = Ink(w, h, units=(12, 32))
    i.poly(art.smooth([(1.6, 32), (1.2, 24), (4.6, 17), (3, 9), (6.4, .4)]) + art.smooth([(6.4, .4), (8, 9), (7.4, 16), (10.8, 24), (10.4, 32)]))
    core = Ink(w, h, units=(12, 32)).curve([(6, 32), (6, 24), (6.4, 16), (5.6, 9), (6.3, 3)], lambda t: 2.6 - 2.1 * t)
    v = (np.mgrid[0:h, 0:w][0] + .5) / h
    c = ramp(1 - v * .75, 'D08C26', 'F2C14A', 'FFE58F', 'FFFBE0')
    m = core.mask[..., None] * .8
    return stack(picture(c * (1 - m) + art.rgb('FFF6CC') * m, i.mask))


# ------------------------------------------------------------------ parts

def bell(m, name, at, r, look='lead', dark='lead_dark', segs=10):
    """A bell hanging from 'at' (its crown), r = the radius of its mouth, about 2.1 r high."""
    x, y, z = at
    rows = [(.16, 0), (.46, -.08), (.58, -.3), (.62, -.9), (.72, -1.4), (.93, -1.75), (1.0, -1.95), (.96, -2.05)]
    lathe(m, name, [(a * r, y + b * r) for a, b in rows], look, segs, cx=x, cz=z)
    lathe(m, name + '_in', [(.93 * r, y - 2.04 * r), (.55 * r, y - 1.2 * r)], dark, segs, cx=x, cz=z)
    m.thread(name + '_ear', [(x, y - .05 * r, z), (x, y + .35 * r, z)], .22 * r, dark)
    ball(m, name + '_clapper', (x, y - 2.1 * r, z), .24 * r, dark, 6, 4)


def chain(m, name, p, q, link=2.0, w=1.5, look='lead_dark', sag=0.0):
    """Links from p to q, every second one turned."""
    p, q = np.array(p, float), np.array(q, float)
    n = max(2, round(float(np.linalg.norm(q - p)) / link))
    pts = [p + (q - p) * t - np.array([0, sag * 4 * t * (1 - t), 0]) for t in np.linspace(0, 1, n + 1)]
    side = np.cross(q - p, (0, 0, 1))
    side = side / max(1e-6, np.linalg.norm(side))
    for i in range(n):
        a, b = pts[i], pts[i + 1]
        way = (b - a) / np.linalg.norm(b - a)
        across = side if i % 2 else np.array([0, 0, 1.])
        across = across - way * (way @ across)
        across /= max(1e-6, np.linalg.norm(across))
        normal = np.cross(way, across)
        for s in (-1, 1):
            m.slab(f'{name}_{i}_{s}', a - way * .35 + across * s * w * .34, b + way * .35 + across * s * w * .34, w * .3, w * .3, normal, look)


def emblem_on(m, g, c, w, thick=2.0):
    m.relief('emblem', '@emblem_' + g, c, w, thick)


def sky(g, w=34, h=48, y=0):
    m = Thing(f'what is behind the gate of {g}, {w} x {h} pixels.')
    m.stand('sky', '@sky_' + g, (0, y + h / 2, 0), w, h)
    return m


def leaves(g, build):
    """Registers gate_ID_left and _right. build(m, x0, x1, side): the leaf between x0 and x1 of the shut gate."""
    for side, name in ((1, 'left'), (-1, 'right')):
        def made(side=side, name=name):
            m = Thing(f'the {name} leaf of the gate of {g}, as seen from the front. Pivot 8,0,8 = its hinge.')
            with m.turned(place((-side * HINGE[g], 0, 0))):
                build(m, *((0, HINGE[g]) if side > 0 else (-HINGE[g], 0)), side)
            return m
        made.__name__ = f'gate_{g}_{name}'
        model(made)


# ------------------------------------------------------------------ lead: a tomb with bells

@model
def gate_lead():
    m = Thing('the Gate of Lead: heavy blocks, bells in chains, Saturn above. The frame only.')
    for s in (-1, 1):
        x0, x1 = sorted((s * 17, s * 27))
        m.brick(f'foot{s}', (min(s * 16, s * 29), 0, -7), (max(s * 16, s * 29), 4, 7), 'lead_dark')
        m.brick(f'pillar{s}', (x0, 4, -5), (x1, 49, 5), 'lead', {'north': Over('@pillar_lead', x0, x1, -1, 49), 'south': Over('@pillar_lead', x0, x1, -1, 49)})
        m.brick(f'arm{s}', (min(s * 27, s * 34), 51, -2), (max(s * 27, s * 34), 54, 2), 'lead_dark')
        chain(m, f'chain{s}', (s * 32, 51, 0), (s * 32, 42.4, 0), 2.2, 1.6)
        bell(m, f'bell{s}', (s * 32, 41, 0), 4.6)
    m.brick('lintel', (-28, 48.5, -6.5), (28, 58, 6.5), 'lead', {'north': Over('@lintel_lead', -28, 28, 48.5, 58), 'south': Over('@lintel_lead', -28, 28, 48.5, 58)})
    m.brick('cap', (-30, 58, -7.5), (30, 60.4, 7.5), 'lead_dark')
    m.brick('cap2', (-20, 60.4, -5.5), (20, 63.2, 5.5), 'lead')
    m.brick('cap3', (-11, 63.2, -4), (11, 65.4, 4), 'lead_dark')
    emblem_on(m, 'lead', (0, 73.4, 0), 15, 2.6)
    with m.turned(place((0, 73.6, 0), x=16, z=-14)):                     # Saturn's ring
        for r0, r1, look in ((9.2, 11, 'silver_deep'), (11.6, 13, 'lead')):
            grid = [[(r * math.sin(math.tau * k / 20), y, -r * math.cos(math.tau * k / 20)) for k in range(20)] for r, y in ((r1, .2), (r0, .25))]
            m.skin(f'ring_{r0}', grid, look, back=look, flip=True)
        m.arch('ring_edge', [(13 * math.sin(math.tau * k / 20), .2, -13 * math.cos(math.tau * k / 20)) for k in range(21)], .9, .9, 'silver_deep', normal=(0, 1, 0))
    m.brick('sill', (-17, 0, -5), (17, .8, 5), 'lead_dark')
    return m


def _lead(m, x0, x1, s):
    over = Over('@door_lead', -17, 17, .4, 48.5)
    m.brick('leaf', (x0, .8, -1.8), (x1, 48.5, 1.8), over, {'up': 'lead_dark', 'down': 'lead_dark', 'east': 'lead_dark', 'west': 'lead_dark'})
    for y in (6, 40):
        m.brick(f'strap{y}', (min(s * 5, s * 17), y, -2.6), (max(s * 5, s * 17), y + 2.4, 2.6), 'lead_dark')


# ------------------------------------------------------------------ tin: a bower

def _bloom(m, name, c, r, normal=(0, 0, -1), petals=5, look='@petal_tin', bend=.22, spin=0.0, layers=2):
    with m.turned(facing(c, normal, spin)):
        for k in range(layers):
            for n in range(petals):
                a = math.tau * (n + k * .5) / petals
                long, up = r * (1 - k * .34), .1 * r + k * r * .12
                root, tip = (0, up * .4, 0), (long * math.sin(a), up + long * (.12 + .3 * k), -long * math.cos(a))
                m.blade(f'{name}_{k}_{n}', root, tip, long * .92, (-math.sin(a) * .3, 1, math.cos(a) * .3), look, -bend * long, 2)
        ball(m, name + '_eye', (0, r * .24, 0), r * .2, 'gold', 6, 4, tall=.7)


@plate
def petal_tin():
    """A petal, its tip above, notched."""
    n = 32
    i = Ink(n, units=(16, 16)).blob([(8, 2.2), (11, .6), (14.6, 3.6), (14, 9), (9.6, 15.6), (6.4, 15.6), (2, 9), (1.4, 3.6), (5, .6)])
    v = (np.mgrid[0:n, 0:n][0] + .5) / n
    vein = Ink(n, units=(16, 16)).line([(8, 15), (8, 5)], .6).line([(8, 12), (4.6, 6)], .5).line([(8, 12), (11.4, 6)], .5)
    c = ramp(1 - v + (soft_noise(n, n, 8, 3) - .5) * .2, 'C26488', 'F1A9C1', 'FFDCE7', 'FFF8FB')
    m = vein.mask[..., None] * .55
    return picture(c * (1 - m) + art.rgb('D67F9E') * m, i.mask)


@plate
def leaf_green():
    n = 24
    i = Ink(n, units=(12, 12)).blob([(6, .4), (9.6, 4), (9.4, 8.4), (6.6, 11.8), (5.4, 11.8), (2.6, 8.4), (2.4, 4)])
    u = (np.mgrid[0:n, 0:n][1] + .5) / n
    c = ramp(.75 - np.abs(u - .4) * 1.2, '4A6B58', '7FA585', 'C4DDB8')
    m = Ink(n, units=(12, 12)).line([(6, 11), (6, 2)], .6).mask[..., None] * .7
    return picture(c * (1 - m) + art.rgb('E3F0D8') * m, i.mask)


@model
def gate_tin():
    m = Thing('the Gate of Tin: a pointed arch grown out of two stems, a rose window, Venus in a flower. The frame only.')
    side = lambda s: [(s * 20.4, 0, 0), (s * 19.4, 14, 0), (s * 20.4, 30, 0), (s * 19.6, 44, 0), (s * 17.4, 54, 0), (s * 11, 62.4, 0), (s * 4, 67.4, 0), (0, 71, 0)]
    for s in (-1, 1):
        pts = [np.array([*p, 0.0]) for p in art.smooth([q[:2] for q in side(s)], 3)]
        m.arch(f'arch{s}', pts, 4.6, 5, 'tin')
        twist = [p + np.array([math.cos(k * .72) * 2.9, 0, math.sin(k * .72) * 3.4]) for k, p in enumerate(pts)]
        m.thread(f'vine{s}', twist, 1.5, 'stem', ext=.3)
        m.brick(f'foot{s}', (min(s * 16.6, s * 24), 0, -4.4), (max(s * 16.6, s * 24), 3.2, 4.4), 'tin_deep')
        for k, (x, y, a, r) in enumerate(((24, 12, 55, 6), (23.6, 24, 30, 5), (24.4, 38, 60, 6), (20.8, 53, 40, 5.4), (15, 60.4, 20, 5))):
            q = math.radians(a)
            m.blade(f'leaf{s}{k}', (s * (x - 3), y - 1, -1.6), (s * (x - 3 + r * math.sin(q)), y - 1 + r * math.cos(q), -2.8), r * .62, (0, .2, -1), '@leaf_green', .1 * r, 2)
        _bloom(m, f'bud{s}', (s * 22.6, 44.6, -3.2), 4.6, (s * .5, .15, -1), spin=20)
        _bloom(m, f'low{s}', (s * 21.4, 6.8, -3.4), 3.8, (s * .4, .3, -1), spin=50, layers=1)
    m.brick('lintel', (-17.6, 48, -2.6), (17.6, 53, 2.6), 'tin', {'north': Over('@lintel_tin', -17.6, 17.6, 48, 53), 'south': Over('@lintel_tin', -17.6, 17.6, 48, 53)})
    for n in range(5):                                                 # the rose window between lintel and arch
        a = math.radians(-60 + 30 * n)
        long = (11.6, 13.6, 14.8, 13.6, 11.6)[n]
        m.stand(f'pane{n}', '@fan_petal', (math.sin(a) * long * .53, 53 + math.cos(a) * long * .53, 0), long * .52, long, up=(math.sin(a), math.cos(a), 0))
    _bloom(m, 'crown', (0, 72, -1.6), 10.5, layers=2)
    with m.turned(facing((0, 72, -4.4), (0, 0, -1))):
        lathe(m, 'mirror', [(4.6, 1.2), (6, .8), (6.4, -.8)], 'tin_deep', 14)
        lid(m, 'mirror_face', (0, 1.2, 0), 4.6, 'tin_deep', segs=14)
    emblem_on(m, 'tin', (0, 72, -6.2), 10, 1.8)
    m.brick('sill', (-17, 0, -3), (17, .8, 3), 'tin_deep')
    return m


def _tin(m, x0, x1, s):
    m.brick('leaf', (x0, .8, -1.3), (x1, 48, 1.3), Over('@door_tin', -17, 17, .8, 48), {k: 'tin_deep' for k in ('up', 'down', 'east', 'west')})
    m.thread('handle', [(s * 2, 20, -1.4), (s * 3, 21.4, -2.8), (s * 3, 26, -2.8), (s * 2, 27.4, -1.4)], .9, 'gold')


# ------------------------------------------------------------------ bronze: a temple front

@model
def gate_bronze():
    m = Thing('the Gate of Bronze: fluted columns, a gable, Jupiter in it and two thunderbolts on its corners. The frame only.')
    m.brick('step1', (-31, 0, -9), (31, 1.6, 9), 'bronze_dark')
    m.brick('step2', (-28, 1.6, -7), (28, 3, 7), 'bronze')
    for s in (-1, 1):
        for k, (x, z, r) in enumerate(((22.4, -1.5, 4.3),)):
            lathe(m, f'column{s}{k}', [(r * .84, 46), (r * .95, 30), (r, 16), (r * 1.03, 6)], '@pillar_bronze', 12, cx=s * x, cz=z)
            lathe(m, f'base{s}{k}', [(r * 1.1, 6), (r * 1.3, 5.2), (r * 1.25, 4.2), (r * 1.45, 3)], 'bronze', 12, cx=s * x, cz=z)
            lathe(m, f'cap{s}{k}', [(r * 1.42, 48.6), (r * 1.3, 47.6), (r * .9, 46), (r * 1.0, 45.2)], 'bronze', 12, cx=s * x, cz=z)
            m.brick(f'abacus{s}{k}', (s * x - r * 1.5, 48.6, z - r * 1.5), (s * x + r * 1.5, 50, z + r * 1.5), 'bronze_dark')
        m.brick(f'jamb{s}', (min(s * 17, s * 19.4), 3, -2), (max(s * 17, s * 19.4), 50, 4), 'bronze_dark')
    m.brick('lintel', (-29, 50, -7.4), (29, 56, 6), 'bronze', {'north': Over('@lintel_bronze', -29, 29, 50, 56), 'south': Over('@lintel_bronze', -29, 29, 50, 56)})
    for k in range(15):
        x = -28 + k * 4
        m.brick(f'tooth{k}', (x - 1, 56, -8), (x + 1, 57.4, -6), 'bronze')
    m.brick('shelf', (-31, 57.4, -8.6), (31, 59, 6.6), 'bronze_dark')
    m.leaf('gable', 'bronze_dark', -27, 27, lambda x: 59 + 14.4 * (1 - abs(x) / 31), 59, -3.6, 3.6, 'bronze_dark', strips=18)
    for s in (-1, 1):
        m.slab(f'rake{s}', (0, 75, -.6), (s * 31.6, 59.6, -.6), 3.2, 13, (0, 0, -1), 'bronze', ext=1.2)
    bolt = [(0, 0), (-3, 6), (.6, 6), (-1.4, 12), (4.6, 4.6), (1, 4.6), (3, 0)]
    for s in (-1, 1):
        for k in range(len(bolt) // 2):
            pass
        m.relief(f'bolt{s}', '@bolt_solid', (s * 28.6, 66.6, 0), 9, 2)
    m.relief('bolt_top', '@bolt_solid', (0, 82.4, 0), 10, 2.2)
    emblem_on(m, 'bronze', (0, 65.2, -4.6), 10.4, 1.8)
    return m


@plate
def bolt_solid():
    """A thunderbolt standing on its point."""
    n = 20
    i = Ink(n, units=(20, 20)).poly([(12, .6), (5, 10.6), (9.2, 10.6), (6.4, 19.4), (15, 8), (10.8, 8), (14.6, .6)])
    m = (i.mask > .45).astype(float)
    return metal(m, '7E5327', 'C08A4A', 'F6CE8C', 'FFF6E0', r=.8)


def _bronze(m, x0, x1, s):
    m.brick('leaf', (x0, 3, -1.6), (x1, 50, 1.6), Over('@door_bronze', -17, 17, 3, 50), {k: 'bronze_dark' for k in ('up', 'down', 'east', 'west')})
    pts = [(s * (3.4 + 2.2 * math.cos(a)), 25 + 2.2 * math.sin(a), -2.6) for a in np.linspace(0, math.tau, 9)]
    m.thread('knocker', pts, .8, 'gold', ext=.15)
    ball(m, 'boss', (s * 3.4, 27.6, -1.8), 1.3, 'bronze', 6, 4)


# ------------------------------------------------------------------ iron: two needles with wings

def _wing(m, name, at, s, k=1.0, n=5, look='@feather'):
    """Feathers fanned from 'at' to the side s, the longest above."""
    for i in range(n):
        a = math.radians(24 + i * 16)
        long = (21 - i * 2.6) * k
        root = (at[0] + s * i * .5 * k, at[1] - i * 1.9 * k, at[2] + i * .35)
        tip = (root[0] + s * long * math.sin(a), root[1] + long * math.cos(a), at[2] + 1.6 + i * .3)
        m.blade(f'{name}_{i}', root, tip, (6.6 - i * .5) * k, (-s * .25, 0, -1), look, .06 * long, 3, .5, 'iron')
    m.thread(f'{name}_arm', [(at[0] - s * .8, at[1] - 7 * k, at[2] - .5), (at[0], at[1] - 2 * k, at[2] - .7), (at[0] + s * 2.4 * k, at[1] + 3.6 * k, at[2] - .5)], lambda t: (2.6 - t) * k, 'quicksilver', ext=.4)


@model
def gate_iron():
    m = Thing('the Gate of Iron: two needles, a wing on each, quicksilver between them and winged Mercury above. The frame only.')
    for s in (-1, 1):
        m.brick(f'foot{s}', (min(s * 16.6, s * 25), 0, -4.6), (max(s * 16.6, s * 25), 2.4, 4.6), 'iron_deep')
        for k, (y0, y1, a, b) in enumerate(((2.4, 20, 7, 6.2), (20, 38, 6.2, 5.4), (38, 54, 5.4, 4.6), (54, 63, 4.6, 1.4))):
            with m.turned(place((s * 20.6, 0, 0))):
                grid = [[(-w / 2, y, -w / 2), (w / 2, y, -w / 2), (w / 2, y, w / 2), (-w / 2, y, w / 2)][::-1] for w, y in ((b, y1), (a, y0))]
                m.skin(f'needle{s}{k}', grid, 'iron' if k % 2 else 'quicksilver', lap=1.01, lap_h=1.0, fit=.5)
            if k:
                m.brick(f'collar{s}{k}', (s * 20.6 - a / 2 - .5, y0 - .8, -a / 2 - .5), (s * 20.6 + a / 2 + .5, y0 + .8, a / 2 + .5), 'iron_deep')
        ball(m, f'bead{s}', (s * 20.6, 65.4, 0), 2.6, 'quicksilver', 8, 5)
        _wing(m, f'wing{s}', (s * 23.6, 42, 0), s, 1.05)
    m.brick('lintel', (-21, 48, -2.6), (21, 53, 2.6), 'iron', {'north': Over('@lintel_iron', -21, 21, 48, 53), 'south': Over('@lintel_iron', -21, 21, 48, 53)})
    m.arch('bow', oval(17.6, 11, 0, 180, 12, 0, 53), 1.6, 2, 'quicksilver')
    for n in range(5):
        a = math.radians(30 + 30 * n)
        m.slab(f'spoke{n}', (17 * math.cos(a), 53 + 10.6 * math.sin(a), 0), (5 * math.cos(a), 53 + 4 * math.sin(a), 0), .7, .7, (0, 0, -1), 'iron_deep')
    emblem_on(m, 'iron', (0, 70.8, 0), 15, 2.2)
    m.brick('sill', (-17, 0, -3), (17, .8, 3), 'iron_deep')
    return m


def _iron(m, x0, x1, s):
    m.brick('leaf', (x0, .8, -1.1), (x1, 48, 1.1), Over('@door_iron', -17, 17, .8, 48), {k: 'iron_deep' for k in ('up', 'down', 'east', 'west')})


# ------------------------------------------------------------------ mixed metal: spears, plates, swords

def spear(m, name, foot, top, look='steel', shaft='red_dark', w=1.5, head=7.0):
    foot, top = np.array(foot, float), np.array(top, float)
    way = (top - foot) / np.linalg.norm(top - foot)
    neck = top - way * head
    m.slab(name + '_shaft', neck, foot, w, w, (0, 0, -1), shaft)
    m.slab(name + '_sock', neck + way * 1.2, neck - way * 1.4, w * 1.6, w * 1.6, (0, 0, -1), 'bronze')
    side = np.cross(way, (0, 0, 1))
    for s in (-1, 1):                                                  # two halves of a leaf blade
        m.slab(f'{name}_edge{s}', top, neck + side * s * w * 1.35 + way * head * .3, w * .9, .5, (0, 0, -1), look)
        m.slab(f'{name}_low{s}', neck + side * s * w * 1.35 + way * head * .34, neck, w * .9, .5, (0, 0, -1), look)
    m.slab(name + '_mid', top - way * .6, neck, w * 1.5, .8, (0, 0, -1), look)


@model
def gate_mixed():
    m = Thing('the Gate of Mixed Metal: bound spears, plates of every metal, two swords behind the shield of Mars. The frame only.')
    for s in (-1, 1):
        x0, x1 = sorted((s * 17, s * 26))
        m.brick(f'foot{s}', (min(s * 16.4, s * 28), 0, -6), (max(s * 16.4, s * 28), 3.4, 6), 'red_dark')
        m.brick(f'pillar{s}', (x0, 3, -4), (x1, 50, 4), 'steel', {'north': Over('@pillar_mixed', x0, x1, 1, 51), 'south': Over('@pillar_mixed', x0, x1, 1, 51), 'east' if s > 0 else 'west': 'copper'})
        for k, (x, y, look) in enumerate(((18.8, 66, 'steel'), (21.8, 73, 'red'), (24.8, 64, 'copper'))):
            spear(m, f'spear{s}{k}', (s * x, 48, 0), (s * (x + k * 1.6), y, 0), look)
        for k in range(3):                                              # broken points in its sides
            y = 14 + k * 12
            look = 'steel' if k % 2 else 'red'
            m.arch(f'thorn{s}{k}', [(s * 25.4, y, 0), (s * (28.4 + k * .6), y + 1.8 - k * .8, 0), (s * (31 + k), y + 4.6 - k * 2, 0), (s * (33 + k), y + 7.4 - k * 2.6, 0)], lambda t: 2.7 - 2.2 * t, 1.7, look)
    with m.turned(place((0, 51.5, 0), z=-1.6)):
        m.brick('lintel', (-26, 48 - 51.5, -4.8), (26, 55 - 51.5, 4.8), 'steel', {'north': Over('@lintel_mixed', -26, 26, -3.5, 3.5), 'south': Over('@lintel_mixed', -26, 26, -3.5, 3.5)})
    for s in (-1, 1):                                                  # the swords
        a = np.array([s * 14.5, 82, -.4 * s])
        b = np.array([-s * 9, 55.6, -.4 * s])
        way = (a - b) / np.linalg.norm(a - b)
        m.slab(f'sword{s}', a, b, 3, 1, (0, 0, -1), 'steel')
        m.slab(f'fuller{s}', a - way * 4, b, 1, 1.3, (0, 0, -1), 'red')
        side = np.cross(way, (0, 0, 1))
        m.slab(f'guard{s}', a * .0 + b + way * 3 + side * 4, b + way * 3 - side * 4, 1.6, 1.8, (0, 0, -1), 'bronze')
        m.slab(f'tip{s}', a + way * 2.4, a - way * .4, 1.6, .8, (0, 0, -1), 'steel')
    with m.turned(facing((0, 67.6, -1.4), (0, 0, -1))):
        lathe(m, 'shield', [(2, 2.6), (6, 2), (9, .8), (9.8, 0), (9.6, -.8)], 'red', 14)
        lathe(m, 'rim', [(8.8, 1.1), (10.1, .8), (10.2, -.6)], 'bronze', 14)
        lid(m, 'boss', (0, 2.6, 0), 2.1, 'red', segs=14)
    emblem_on(m, 'mixed', (0, 67.6, -4.6), 12, 1.6)
    m.brick('sill', (-17, 0, -3), (17, .8, 3), 'red_dark')
    return m


def _mixed(m, x0, x1, s):
    m.brick('leaf', (x0, .8, -1.5), (x1, 48, 1.5), Over('@door_mixed', -17, 17, .8, 48), {k: 'steel' for k in ('up', 'down', 'east', 'west')})
    for k, (y, look) in enumerate(((5, 'steel'), (43, 'copper'))):
        m.brick(f'bar{k}', (min(s * 4, s * 17), y - 1.3, -2.2), (max(s * 4, s * 17), y + 1.3, 2.2), look)


# ------------------------------------------------------------------ silver: a moon gate

def star(m, name, c, r, look='silver'):
    m.relief(name, '@star_small', c, r * 2, r * .35)


@plate
def star_small():
    n = 12
    i = Ink(n, units=(12, 12)).poly([(6, .2), (7.2, 4.8), (11.8, 6), (7.2, 7.2), (6, 11.8), (4.8, 7.2), (.2, 6), (4.8, 4.8)])
    return metal((i.mask > .4).astype(float), 'B4C2DC', 'E6EEFA', 'FFFFFF', r=.7)


@model
def gate_silver():
    x, y, r = ROUND
    m = Thing('the Gate of Silver: a round door in a ring of silver, stars on threads and the sleeping moon above. The frame only.')
    n = 28
    ring = lambda q: [(x + q * math.sin(math.tau * k / n), y + q * math.cos(math.tau * k / n), 0) for k in range(n + 1)]
    m.arch('ring', ring(r + 2.4), 4.4, 9, 'silver')
    m.arch('ring_lip', ring(r + 5.2), 1.5, 5, 'silver_deep')
    m.arch('ring_in', ring(r + .5), 1.2, 10.4, 'silver_deep')
    m.brick('foot1', (-25, 0, -7), (25, 1.4, 7), 'silver_deep')
    m.brick('foot2', (-18, 1.4, -6), (18, 5.4, 6), 'silver', {'north': Over('@lintel_silver', -16, 16, .9, 5.9), 'south': Over('@lintel_silver', -16, 16, .9, 5.9)})
    for s in (-1, 1):
        m.slab(f'stay{s}', (s * 17.6, 11, 0), (s * 23, 1, 0), 4, 6, (0, 0, -1), 'silver_deep')
    for s in (-1, 1):
        for k, (a, long) in enumerate(((58, 9), (74, 15), (90, 21))):
            q = math.radians(a)
            px, py = s * (r + 5.6) * math.sin(q), y + (r + 5.6) * math.cos(q)
            px = s * (abs(px) + 1.5 + k * 1.2)
            m.thread(f'thread{s}{k}', [(px, py, 0), (px, py - long * .62, 0)], .28, 'silver')
            star(m, f'star{s}{k}', (px, py - long * .62 - 1.6, 0), 2.1 + .3 * k)
        m.arch(f'horn{s}', [(s * a, y + r + b, 0) for a, b in art.smooth([(2, 5.4), (8, 6.4), (14, 4.4), (19, 6.4), (21.6, 11)], 3)], lambda t: 2.4 - 1.7 * t, 2.6, 'silver')
    emblem_on(m, 'silver', (.8, y + r + 14.4, 0), 19, 2.6)
    return m


def _silver(m, x0, x1, s):
    x, y, r = ROUND
    half = lambda q: math.sqrt(max(0, r * r - q * q))
    m.leaf('leaf', Over('@door_silver', -r, r, y - r, y + r), x0, x1, lambda q: y + half(q), lambda q: y - half(q), -1.3, 1.3, 'silver_deep', strips=9)
    m.thread('handle', [(s * 1.6, y + 9.6, -1.4), (s * 2.3, y + 8.8, -2.5), (s * 2.3, y + 6, -2.5), (s * 1.6, y + 5.2, -1.4)], .7, 'silver')


# ------------------------------------------------------------------ gold: the sun in its door

@model
def gate_gold():
    m = Thing('the Gate of Gold: pillars of flame, over the lintel a sun that rises. The frame only.')
    for s in (-1, 1):
        x0, x1 = sorted((s * 17, s * 24))
        m.brick(f'foot{s}', (min(s * 16.4, s * 26), 0, -5), (max(s * 16.4, s * 26), 3, 5), 'gold_deep')
        m.brick(f'pillar{s}', (x0, 3, -3.5), (x1, 48, 3.5), 'gold', {'north': Over('@pillar_gold', x0, x1, 2, 49), 'south': Over('@pillar_gold', x0, x1, 2, 49)})
        m.brick(f'cap{s}', (min(s * 16.4, s * 25.4), 46, -4.4), (max(s * 16.4, s * 25.4), 48.6, 4.4), 'gold_deep')
        for k in range(3):                                              # flames on the shoulders
            m.blade(f'flame{s}{k}', (s * (19.6 + k * 1.8), 54, k - 1), (s * (22 + k * 4.6), 63 - k * 3.4, k - 1), 4, (0, 0, -1), '@tongue', .5, 3, .5, 'gold')
    m.brick('lintel', (-24, 48.4, -4.4), (24, 54.4, 4.4), 'gold', {'north': Over('@lintel_gold', -24, 24, 48.4, 54.4), 'south': Over('@lintel_gold', -24, 24, 48.4, 54.4)})
    for n in range(13):
        a = math.radians(-108 + 18 * n)
        long = 25 if n % 2 == 0 else 18.6
        m.blade(f'ray{n}', (8 * math.sin(a), 64 + 8 * math.cos(a), .6), (long * math.sin(a), 64 + long * math.cos(a), .6), 5 if n % 2 == 0 else 3.8, (0, 0, -1), '@tongue', .3, 3, .7, 'gold')
    with m.turned(facing((0, 64, -.6), (0, 0, -1))):
        lathe(m, 'sun', [(3, 3.4), (7, 2.6), (9.6, 1), (10.4, -.6)], 'gold', 16)
        lathe(m, 'sun_rim', [(9.4, 1.6), (11.4, .9), (11.2, -.8)], 'gold_deep', 16)
        lid(m, 'sun_face', (0, 3.4, 0), 3.1, 'gold', segs=12)
    emblem_on(m, 'gold', (0, 64, -4.6), 12.4, 1.6)
    m.brick('sill', (-17, 0, -3), (17, .8, 3), 'gold_deep')
    return m


def _gold(m, x0, x1, s):
    m.brick('leaf', (x0, .8, -1.4), (x1, 48.4, 1.4), Over('@door_gold', -17, 17, .8, 48.4), {k: 'gold_deep' for k in ('up', 'down', 'east', 'west')})


# ------------------------------------------------------------------ the Formless Door

@model
def gate_formless():
    m = Thing('the Formless Door: a frame round nothing. It was never finished, or never begun.')
    way = [(17.6, 0), (17.2, 20), (17.6, 40), (15.8, 52), (10, 60.6), (0, 64)]
    for s in (-1, 1):
        pts = [(s * a, b, 0) for a, b in art.smooth(way, 4)]
        m.arch(f'frame{s}', pts, lambda t: 2.4 - .6 * math.sin(t * math.pi), 2.6, 'pale')
        far = [(s * (a + 3.4 + .5 * math.sin(k * .9)), b + (1.6 if b > 45 else 0), .4) for k, (a, b) in enumerate(art.smooth(way[:-1] + [(0.6, 66.6)], 4))]
        for k in range(len(far) - 1):                                   # a second line that is not everywhere
            if k % 5 not in (3,):
                m.slab(f'far{s}{k}', far[k], far[k + 1], .7, .7, (0, 0, -1), 'pale', ext=.1)
        for k, (x, y, w, h, q) in enumerate(((21.8, 7, 1.6, 4.6, 12), (24.4, 13, 1, 3, -20), (20.6, 30.6, 1.2, 3.4, 30), (25, 41, .9, 2.6, 8), (14, 66.6, 1.1, 3.6, 58), (22.4, 56, 1, 3, 40))):
            with m.turned(place((s * x, y, .6), z=-s * q, y=20 * k)):
                m.brick(f'bit{s}{k}', (-w / 2, -h / 2, -w / 2), (w / 2, h / 2, w / 2), 'pale')
        m.brick(f'sill{s}', (min(s * 14.4, s * 21), 0, -2.6), (max(s * 14.4, s * 21), 1.4, 2.6), 'pale')
    return m


for _g, _build in (('lead', _lead), ('tin', _tin), ('bronze', _bronze), ('iron', _iron), ('mixed', _mixed), ('silver', _silver), ('gold', _gold)):
    leaves(_g, _build)


def _register_skies():
    for g in GATES:
        if g == 'formless':
            continue
        def made(g=g):
            return sky(g, 40, 40, ROUND[1] - 20) if g == 'silver' else sky(g, 34, 47, 3 if g == 'bronze' else .8)
        made.__name__ = f'gate_{g}_sky'
        model(made)


_register_skies()


@model
def gate_formless_void():
    """Only when it is opened on purpose (the Unspoken Word): what is behind it, cut to its arch."""
    m = Thing('what is behind the Formless Door.')
    top = lambda x: 64 - 1.5 - (abs(x) / 17) ** 2.6 * 15
    m.leaf('void', Over('@void', -17, 17, 0, 64), -17, 17, top, 0, -.1, .1, 'night', strips=17)
    m.elements = [(n, a, b, {s: l for s, l in f.items() if s in ('north', 'south')}, r) for n, a, b, f, r in m.elements]
    return m


@model
def gate_light():
    """Falls out of an open gate: front = where it falls. White: tint it."""
    m = Thing('light falling out of a door, 34 wide at the door (z 0) and 80 long. White, tint it.')
    m.panel('floor', (0, .25, -40), (0, 0, 1), (0, 1, 0), 78, 80, '@floor_light')
    for n, (x, dx, y, long) in enumerate(((-10, -9, 40, 62), (-2.5, -2, 47, 76), (5, 3, 43, 70), (12, 11, 37, 56))):
        a, b = np.array([x, y, 1]), np.array([x + dx, 5, -long * .8])
        look, back = ('@ray', 0, 1, 1, 0), ('@ray', 1, 1, 0, 0)
        m.panel(f'beam{n}', (a + b) / 2, a - b, (0, 1, .6), 13, float(np.linalg.norm(b - a)), look, back)
    return m
