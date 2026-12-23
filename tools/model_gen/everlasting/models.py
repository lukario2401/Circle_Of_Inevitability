"""The models of the Everlasting Pathway, keys 1 to 4 (the gates themselves: gates.py). Each function says what it is, how large and
where its pivot lies; EverlastingFx.java plays them. Things of metal are solid; things of light are see-through and bright at their rims.
White ones are tinted by the effect.
"""
import math

import numpy as np

import gates  # noqa: F401  (registers the gates)
import plates  # noqa: F401  (their pictures)
import textures  # noqa: F401
from emblems import GATES
from gates import _bloom, _wing, bell, chain, spear
from kit import Thing, art, ball, borrow, facing, lathe, lid, model, oval, place, unit

rig = borrow_rig = None


def _rig():
    """tube, swept... of ../second_law/rig.py."""
    global rig
    if rig is None:
        import importlib.util
        import os
        import sys
        spec = importlib.util.spec_from_file_location('second_law_rig', os.path.join(os.path.dirname(os.path.abspath(__file__)), '../second_law/rig.py'))
        rig = importlib.util.module_from_spec(spec)
        sys.modules['second_law_rig'] = rig
        spec.loader.exec_module(rig)
    return rig


def tube(*a, **kw):
    _rig().tube(*a, **kw)


def upright(m, name, pic, r, y0, y1, n=16, turns=1.0, gaps=(), start=0.0, inside=True, tilt=0.0):
    """A ribbon round the y axis: reads right from outside, mirrored from within."""
    for i in range(n):
        if i in gaps:
            continue
        a = math.tau * (i + .5) / n + start
        c = (r * math.sin(a), (y0 + y1) / 2, -r * math.cos(a))
        normal = (math.sin(a), tilt, -math.cos(a))
        u0 = (i * turns / n) % 1
        u0, u1 = 1 - u0 - turns / n, 1 - u0                             # seen from outside a runs to the left
        m.panel(f'{name}_{i}', c, (0, 1, 0), normal, 2 * r * math.tan(math.pi / n) * 1.01, abs(y1 - y0), (pic, u0, 0, u1, 1), (pic, u1, 0, u0, 1) if inside else None)


def framed(build, n):
    """n frames of one model: build(m, t, f), t 0..1."""
    out, hints = [], {}
    for f in range(n):
        m = Thing('', hints)
        build(m, f / max(1, n - 1), f)
        out.append(m)
    return out


# ------------------------------------------------------------------ rings of sound and writing: 1 block wide (circle_worship 3)

def _rings():
    for name in ('ring_sound', 'ring_script', 'ring_thin', 'ring_shock', 'ring_void'):
        def lying(name=name):
            m = Thing(f'{name}, lying: 1 block wide. Tint it.')
            m.flat('ring', '@' + name, 16, .3)
            return m

        def standing(name=name):
            m = Thing(f'{name}, standing, its face to the front: 1 block wide. Pivot 8,8,8. Tint it.')
            m.stand('ring', '@' + name, (0, 8, 0), 16, 16)
            return m
        lying.__name__, standing.__name__ = name + '_flat', name
        model(lying)
        model(standing)


_rings()


@model
def circle_worship():
    m = Thing('the ring they kneel in: 3 blocks wide, writing, seven marks, a ladder.')
    m.flat('circle', '@circle_worship', 48, .3)
    return m


@model
def halo_1():
    m = Thing('Listening: one thin ring round a head, broken in three. Pivot 8,0,8 = the middle of the ring. White, tint it.')
    upright(m, 'ring', '@line_soft', 7.6, -1.5, 1.5, 24, gaps=(6, 7, 14, 15, 22, 23))
    return m


@model
def halo_2():
    m = Thing('Moved: two rings, the second further down and turned. White, tint it.')
    upright(m, 'ring', '@line_soft', 7.2, .6, 3.6, 24, gaps=(10, 11, 22, 23))
    upright(m, 'low', '@line_soft', 8.2, -3.4, -.4, 24, gaps=(4, 5, 16, 17), start=.13)
    return m


@model
def halo_3():
    m = Thing('Convinced: three rings, close to the head. White, tint it.')
    upright(m, 'ring', '@line_soft', 6.4, 2.4, 5.4, 24)
    upright(m, 'mid', '@line_soft', 7.0, -1.2, 1.8, 24, gaps=(5, 11, 17, 23))
    upright(m, 'low', '@line_soft', 6.4, -4.8, -1.8, 24, start=.13)
    return m


@model
def halo_4():
    m = Thing('Enthralled: a halo of writing that stands still. White, tint it.')
    upright(m, 'script', '@band_script', 7.4, -1.6, 1.8, 24)
    upright(m, 'over', '@line_soft', 6.2, 2.6, 4.8, 24)
    return m


@model
def writing():
    m = Thing('three lines of quick handwriting round a body, 1.5 blocks wide. White, tint it.')
    upright(m, 'lines', '@band_hand', 12, -4.7, 4.7, 24)
    return m


@model
def crown_script():
    m = Thing('a crown of black writing, for a head 8 wide. Pivot 8,0,8 = the top of the head.')
    upright(m, 'crown', '@band_crown', 6.0, -2.4, 7.4, 16, tilt=-.22)
    return m


# ------------------------------------------------------------------ the ladder and who climbs it

@model
def ladder():
    m = Thing('the ladder of light: seven rungs, each of its gate\'s metal, a small empty frame at its end. 5.6 blocks high.')
    for s in (-1, 1):
        for k, (a, d) in enumerate((((0, 0, -1), 0), ((1, 0, 0), 0))):
            m.panel(f'rail{s}{k}', (s * 7, 38, 0), (0, 1, 0), a, 2.6, 76, '@rail', '@rail')
    for n, g in enumerate(list(GATES)[:7]):
        look = {'mixed': 'red'}.get(g, g)
        y = 6 + n * 9.6
        m.brick(f'rung{n}', (-6.6, y - .9, -.9), (6.6, y + .9, .9), look)
        for s in (-1, 1):
            m.brick(f'knot{n}{s}', (s * 7 - 1.4, y - 1.4, -1.4), (s * 7 + 1.4, y + 1.4, 1.4), look)
    pts = [(a, b, 0) for a, b in art.smooth([(4.6, 74), (4.6, 82), (3.4, 86.6), (0, 88.6), (-3.4, 86.6), (-4.6, 82), (-4.6, 74)], 3)]
    m.arch('door', pts, .9, .9, 'pale')
    return m


@model
def soul():
    """Four frames of climbing, round and round: 0 the right hand is up, 2 the left."""
    def build(m, _, f):
        m.credit = 'a pale likeness that climbs, 1.9 blocks high, its hem gone. Feet at 8,0,8. Frames 0..3 make a round.'
        a = math.sin(math.tau * f / 4 + .8)
        sway = math.cos(math.tau * f / 4 + .8) * 1.2
        spine = [((0, 25.4, 0), 1.7, 1.7), ((0, 23.8, .1), 4.4, 2.5), ((0, 20, .2), 4.2, 2.6), ((0, 15.4, .3), 3.2, 2.3), ((sway * .3, 10, .8), 4.6, 3.4), ((sway * .7, 4.6, 1.5), 5.6, 4.4), ((sway, -1.4, 2.6), 6.2, 5.2)]
        _rig().swept(m, 'robe', spine, '@soul_cloth', 12, back=True)
        ball(m, 'head', (0, 28.8, 0), 3.5, 'soul', 10, 5, tall=1.12)
        m.skin('hood', [[(x * 1.0, y, z) for x, y, z in [(4.3 * math.sin(q) * r, h, .5 + 4.3 * r * -math.cos(q)) for q in np.linspace(math.radians(52), math.radians(308), 9)]][::1] for r, h in ((.25, 33.6), (.8, 32.4), (1.02, 29.4), (.95, 26), (1.15, 23.6))], 'soul', closed=False, back='lilac', flip=True)
        for s in (-1, 1):
            up = a * s
            hand = np.array([s * 5.2, 27.4 + up * 5, -5.4])
            elbow = np.array([s * 6.6, 21.4 + up * 2.6, -2.4])
            shoulder = np.array([s * 4.2, 23, 0])
            tube(m, f'arm{s}', shoulder, elbow, (1.7, 1.8), 'soul', 6, ends=False)
            tube(m, f'fore{s}', elbow, hand, (1.9, 2.5), 'soul', 6, ends=False)
            ball(m, f'hand{s}', hand, 1.5, 'voice', 6, 4)
    return framed(build, 4)


# ------------------------------------------------------------------ mouths and eyes

def _lips(m, wide, open_, z=0.0, fat=1.0, look='@lip', n=16):
    """wide: half its width. open_: how far it stands open (its half height inside). The rows run square to the lip, so nothing saws."""
    for s, name in ((1, 'upper'), (-1, 'lower')):
        rows = []
        for r in range(4):                                              # outer edge, crest, inner edge, inside
            pts = []
            for k in range(n + 1):
                q = math.pi * k / n
                b = math.sin(q)
                x, y = wide * math.cos(q), s * open_ * b
                normal = unit((open_ * math.cos(q) + .12 * wide * math.cos(q) ** 5, s * (wide * b + .02), 0))
                side = abs(math.cos(q))
                cupid = .8 * math.exp(-(side / .15) ** 2) - .25 * math.exp(-((side - .34) / .16) ** 2) if s > 0 else -.2 * math.exp(-(side / .5) ** 2)
                height = .3 + ((1.9 if s > 0 else 2.0) * b ** .9 - cupid) * fat
                out = (0, 1.4, .9, -1.1)[r] * fat * (.2 + .8 * b ** .7)
                p = np.array([x, y, 0]) + normal * height * (1, .6, .1, -.06)[r]
                pts.append((p[0], p[1], z - out + 1.5 * side ** 2 * fat))
            rows.append(pts)
        m.skin(name, rows, look, closed=False, lap=1.07, lap_h=1.16, flip=s < 0, fit=.8)


@model
def mouth():
    """0 shut, 1 a word, 2 open, 3 wide."""
    def build(m, t, f):
        m.credit = 'a mouth of light without a face, 1 block wide, looks to the front. Pivot 8,8,8 = its middle. Frames: shut to wide open.'
        o = (.02, 1.2, 2.5, 3.8)[f]
        with m.turned(place((0, 8, 0))):
            _lips(m, 7.8 - o * .34, o, 0, 1.2)
            m.stand('night', '@mouth_dark', (0, 0, 1.2), 13.6 - o * .6, max(.3, o * 2.5), both=False)
            m.stand('glow', '@halo_soft', (0, 0, 2.2), 24, 15 + o * 1.6, both=True)
    return framed(build, 4)


@model
def eye():
    """0 shut, 1 a slit, 2 half, 3 open."""
    def build(m, t, f):
        m.credit = 'an eye of light, 1 block wide, looks to the front; its pupil is a door. Pivot 8,8,8. Frames: shut to open.'
        o = (.02, .3, .68, 1.0)[f]
        w, n = 8.0, 12
        with m.turned(place((0, 8, 0))):
            for s, name in ((1, 'upper'), (-1, 'lower')):
                rows = []
                for r, k in enumerate((1.28, 1.0, .5)):
                    pts = []
                    for i in range(n + 1):
                        x = w * (1 - 2 * i / n)
                        b = max(0.0, 1 - (x / w) ** 2)
                        edge = (4.7 if s > 0 else 3.9) * b ** .75
                        if r == 0:
                            y, z = edge * 1.24 + .5, -.2
                        elif r == 1:
                            y, z = edge * (1.02 if o > .5 else .8), -1.7 * b
                        else:
                            y, z = edge * o * .93 + (.0 if s > 0 else 0), -2.6 * b - .1
                        pts.append((x * (1.1 if r == 0 else 1), s * y, z))
                    rows.append(pts)
                m.skin(name, rows, '@eyelid', closed=False, back='violet', lap=1.02, flip=s < 0, fit=.5)
            m.stand('iris', '@iris', (0, .2, -.5), 9.4, 9.4 * max(.03, min(1, o * 1.02)), both=False, part=(0, .5 - .5 * max(.03, min(1, o)), 1, .5 + .5 * max(.03, min(1, o))))
            m.stand('white', '@eye_white', (0, .2, -.2), 15.4, max(.2, 9.4 * o), both=False)
            xs = [w * 1.02 * (1 - 2 * i / n) for i in range(n + 1)]      # its back: a shut violet shell
            lens = [max(.25, 4.7 * max(0.0, 1 - (x / w) ** 2) ** .75 * max(o, .8)) for x in xs]
            m.skin('back', [[(x, y * k, 1.6 * (1 - abs(k)) * y / 4.7) for x, y in zip(xs, lens)] for k in (1.02, .5, 0, -.5, -.86)], '@eyelid', closed=False, back='violet', lap=1.02, flip=True, fit=.5)
            for k in range(7):                                          # lashes of the upper lid
                x = -6.6 + 2.2 * k
                b = max(0.0, 1 - (x / w) ** 2)
                y = 4.7 * b ** .75 * o * .93
                m.slab(f'lash{k}', (x * 1.22, y + 2.2 * (o * 2 - 1), -2.6 * b - 2.2), (x, y, -2.6 * b - .2), .55, .3, (0, 0, -1), 'voice')
    return framed(build, 4)


@model
def lid_moon():
    m = Thing('a shut eye by itself, 2 blocks wide, standing. Pivot 8,8,8. White-blue, see-through.')
    for k in range(6):                                                  # bent a little, like a real lid
        a, b = -16 + k * 32 / 6, -16 + (k + 1) * 32 / 6
        za, zb = (a / 16) ** 2 * 4, (b / 16) ** 2 * 4
        n = unit((zb - za, 0, -(b - a)))
        u0, u1 = 1 - (b + 16) / 32, 1 - (a + 16) / 32
        m.panel(f'lid{k}', ((a + b) / 2, 8, (za + zb) / 2), (0, 1, 0), n, math.hypot(b - a, zb - za) * 1.005, 16, ('@lid_moon', u0, 0, u1, 1), ('@lid_moon', u1, 0, u0, 1))
    return m


# ------------------------------------------------------------------ the Words

@model
def lead_weight():
    m = Thing('a lead weight with Saturn on it, 1 block wide, 1.1 high without its ring. Pivot 8,0,8 = its foot.')
    rows = [(5.2, 15.4), (6.4, 14.6), (8.6, 2.6), (8.6, .6), (7.6, 0)]
    grid = [[(x * w * .98, y, z * w * .82) for x, z in ((-1, -1), (1, -1), (1, 1), (-1, 1))][::-1] for w, y in rows]
    m.skin('body', grid, 'lead', lap=1.0, lap_h=1.02, fit=1)
    m.brick('top', (-5.1, 15, -4.2), (5.1, 15.6, 4.2), 'lead')
    m.brick('foot', (-8.9, -.3, -7.4), (8.9, 2.4, 7.4), 'lead_dark')
    m.brick('neck', (-2.4, 15.4, -2.2), (2.4, 17.4, 2.2), 'lead_dark')
    m.arch('ring', oval(3.4, 3.4, -90, 270, 12, 0, 20.4), 1.5, 1.7, 'lead_dark')
    for s, n in ((-1, 'front'), (1, 'back')):
        with m.turned(place((0, 8.4, s * 6.1), x=s * 8.5, y=0 if s < 0 else 180)):
            m.relief(n, '@emblem_lead', (0, 0, 0), 9.6, 1.4)
    return m


@model
def lead_chains():
    m = Thing('chains from a weight on the head down over the shoulders, round the chest and to a shackle: for a body 2 blocks high, 1 wide.')
    for s in (-1, 1):
        chain(m, f'front{s}', (s * 5, 32, -5.2), (-s * 6.6, 13, -4.4), 2.6, 2.0, 'lead')
        chain(m, f'back{s}', (s * 5, 32, 5.2), (-s * 6.6, 13, 4.4), 2.6, 2.0, 'lead_dark')
        chain(m, f'side{s}', (s * 6.6, 13, -4.4), (s * 6.6, 13, 4.4), 2.6, 2.0, 'lead')
    m.arch('waist', [(8.6 * math.sin(a), 12.6, -6 * math.cos(a)) for a in np.linspace(0, math.tau, 13)], 2.4, .9, 'lead_dark', normal=(0, 1, 0))
    return m


@model
def lead_chain():
    m = Thing('a taut chain standing up, 2.9 blocks long, each link turned. Pivot 8,0,8 = its lower end.')
    chain(m, 'chain', (0, 0, 0), (0, 46, 0), 3.3, 2.5, 'lead')
    return m


@model
def lead_tear():
    m = Thing('a drop of molten lead, half a block long, its tip up. Pivot 8,8,8.')
    lathe(m, 'drop', [(.15, 12.6), (.8, 9.8), (1.9, 7.2), (2.5, 5.4), (2.0, 4), (.7, 3.3)], 'lead', 8)
    return m


@model
def blossom():
    """0 a bud, 3 wide open."""
    def build(m, t, f):
        m.credit = 'a flower of Venus that opens, 1.2 blocks wide, looks up. Pivot 8,0,8. Frames: bud to bloom.'
        o = (.08, .4, .78, 1.0)[f]
        for layer, (n, long, wide, lift, low) in enumerate(((5, 9.6, 8.2, 16, 0), (5, 6.8, 6.4, 34, .8), (5, 4, 4, 58, 1.4))):
            for k in range(n):
                a = math.tau * (k + layer * .5) / n
                e = math.radians(86 - o * (86 - lift))                  # how steep it stands
                way = np.array([math.sin(a) * math.cos(e), math.sin(e), -math.cos(a) * math.cos(e)])
                up = np.array([-math.sin(a) * math.sin(e), math.cos(e), math.cos(a) * math.sin(e)])
                root = np.array([math.sin(a), 0, -math.cos(a)]) * .7 + (0, low, 0)
                m.blade(f'p{layer}{k}', root, root + way * long, wide * (.62 + .38 * o), up, '@petal_tin', -.09 * long, 3)
        ball(m, 'heart', (0, 2.3, 0), 1.7, 'gold', 8, 4, tall=.8)
        for k in range(5):
            a = math.tau * k / 5 + .3
            m.slab(f'thread{k}', (math.sin(a) * (1.4 + o), 5.2, -math.cos(a) * (1.4 + o)), (math.sin(a) * .7, 2.4, -math.cos(a) * .7), .4, .4, (0, 0, -1), 'gold')
    return framed(build, 4)


@model
def bell_tin():
    m = Thing('a small tin bell with a bow, 0.6 blocks high. Pivot 8,12,8 = where it hangs.')
    bell(m, 'bell', (0, 9.6, 0), 4.2, 'tin', 'tin_deep', 12)
    for s in (-1, 1):
        m.arch(f'bow{s}', [(0, 11, -.6), (s * 2.6, 13.2, -.9), (s * 5, 12.2, -.9), (s * 4, 10.2, -.9), (0, 11, -.6)], 1.3, .5, 'violet')
        m.arch(f'tail{s}', [(0, 11, -.8), (s * 1.8, 8.4, -2), (s * 3.2, 6.8, -3)], lambda t: 1.4 - .5 * t, .4, 'violet')
    return m


@model
def bell_lead():
    m = Thing('the bell of the Dirge, 1.4 blocks high, writing round it. Pivot 8,24,8 = where it hangs.')
    r, y = 10, 21
    rows = [(.12, 0), (.42, -.07), (.56, -.26), (.6, -.6), (.66, -1.0), (.76, -1.36), (.92, -1.66), (1.02, -1.86), (.98, -1.96)]
    lathe(m, 'bell', [(a * r, y + b * r) for a, b in rows], '@bell_wrap', 16)
    lathe(m, 'inside', [(.94 * r, y - 1.95 * r), (.62 * r, y - 1.2 * r), (.5 * r, y - .4 * r)], 'lead_dark', 16, back='lead_dark')
    m.arch('ear', oval(2.6, 2.6, -90, 270, 10, 0, 23), 1.3, 1.6, 'lead_dark')
    tube(m, 'rod', (0, y - .5 * r, 0), (0, y - 1.9 * r, 0), (.8, 1), 'lead_dark', 6, ends=False)
    ball(m, 'clapper', (0, y - 2.02 * r, 0), 2.1, 'lead_dark', 8, 4)
    return m


@model
def winged_ring():
    m = Thing('a ring of quicksilver with two wings, 1 block wide without them, standing. Pivot 8,8,8.')
    with m.turned(place((0, 8, 0))):
        m.arch('ring', [(7 * math.sin(math.tau * k / 16), 7 * math.cos(math.tau * k / 16), 0) for k in range(17)], lambda t: 1.5 + .4 * math.sin(t * math.tau * 3), 1.5, 'quicksilver')
        for s in (-1, 1):
            for i in range(4):
                a = math.radians(40 + i * 20)
                long = 13 - i * 2.2
                root = (s * (7 - i * .1), 2.6 - i * 1.7, .3 * i)
                m.blade(f'w{s}{i}', root, (root[0] + s * long * math.sin(a), root[1] + long * math.cos(a), 1.4), 4.4 - i * .3, (-s * .2, 0, -1), '@feather', .07 * long, 2, .3, 'iron')
    return m


def _word(letters, seed):
    from emblems import glyph
    from kit import plate
    from textures import Ink, edge, metal, stack

    def pic():
        n = 14 * len(letters)
        i = Ink(n, 16, units=(n, 16))
        for k, w in enumerate(letters):
            glyph(i, w, 7 + 14 * k, 8, 1.32, 1.7, (seed * 7 + k * 5) % 9 - 4)
        m = (i.mask > .45).astype(float)
        return stack(edge(m, '15112B', 1, 1), metal(m, 'A8A8A8', 'DADADA', 'F6F6F6', 'FFFFFF', r=.9))
    pic.__name__ = f'word_{seed}'
    plate(pic)

    def made():
        m = Thing(f'a word of {len(letters)} letters in metal, {len(letters) * .8:.1f} blocks wide, standing. Pivot 8,8,8. White: tint it with the metal of its gate.')
        m.relief('word', f'@word_{seed}', (0, 8, 0), 12.6 * len(letters), 2.2)
        return m
    made.__name__ = f'word_{seed}'
    model(made)


_word((1, 14, 4), 0)
_word((13, 5, 15), 1)
_word((9, 2, 10, 7), 2)


@model
def silver_finger():
    m = Thing('a silver hand with one finger raised to a mouth, 1 block high; its back to the front. Pivot 8,8,8 = the finger where the lips are.')
    with m.turned(place((0, 8, 0))):
        tube(m, 'finger1', (0, 2.6, .1), (0, -2.2, 0), (1.05, 1.2), 'silver', 8)
        tube(m, 'finger2', (0, 6.3, .5), (0, 2.4, .1), (.72, 1.04), 'silver', 8)
        m.stand('nail', 'silver', (0, 5.5, -.56), 1.0, 1.5)
        ball(m, 'knuckle', (0, -2.6, -.4), 1.5, 'silver', 8, 4)
        tube(m, 'palm', (-1.7, -2.6, .4), (-1.4, -9.4, 1.0), (2.9, 3.4, 2.4), 'silver', 10, squash=.55)
        for k, x in enumerate((-2.2, -4.2, -5.9)):                       # three bent away
            y = -2.9 - k * .75
            ball(m, f'k{k}', (x, y, -.5), 1.35 - k * .1, 'silver', 7, 4)
            tube(m, f'b{k}', (x, y, -.6), (x + .3, y - 3.1, -1.9), (1.15 - k * .08, 1.05 - k * .08), 'silver', 7)
            tube(m, f'c{k}', (x + .3, y - 3.1, -1.9), (x + .5, y - 3.9, .8), (1.0 - k * .08, .8), 'silver', 7)
        tube(m, 'thumb1', (1.2, -7.0, .2), (2.7, -4.6, -.9), (1.4, 1.1), 'silver', 7)
        tube(m, 'thumb2', (2.7, -4.6, -.9), (.9, -3.0, -1.9), (1.1, .8), 'silver', 7)
        with m.turned(place((0, 0, .9))):                               # the lips it shuts
            _lips(m, 5.2, 0, 0, .95, 'silver', 10)
        lathe(m, 'cuff', [(3.0, -9), (3.5, -10), (3.3, -12)], 'silver_deep', 10, cx=-1.3, cz=1.0, squash=.7)
        for k in range(2):
            m.arch(f'band{k}', [(-1.3 + (3.4 + .1 * k) * math.sin(a), -9.6 - k * 1.8, 1 - 2.45 * math.cos(a)) for a in np.linspace(0, math.tau, 11)], .6, .5, 'gold', normal=(0, 1, 0))
    return m


@model
def sun():
    m = Thing('a sun, 0.8 blocks wide, its light round it seen from the front, side and above. Pivot 8,8,8.')
    ball(m, 'sun', (0, 8, 0), 5.2, '@sun_skin', 12, 7)
    return m


@model
def corona():
    m = Thing('the light round a sun, 2.4 blocks wide, a sheet that looks to the front. Pivot 8,8,8.')
    m.stand('light', '@corona', (0, 8, 0), 38, 38)
    m.stand('soft', '@halo_soft', (0, 8, .3), 46, 46)
    return m


def _emblems():
    for g in GATES:
        def made(g=g):
            m = Thing(f'the emblem of the gate of {g} in its metal, 1 block wide. Pivot 8,8,8.')
            m.relief('emblem', '@emblem_' + g, (0, 8, 0), 16, 2.4)
            return m
        made.__name__ = 'emblem_' + g
        model(made)


_emblems()


# ------------------------------------------------------------------ signs, cards, stars

def _signs():
    for name in plates.SIGNS:
        def made(name=name):
            m = Thing(f'a small sign ({name}), 1 block wide, standing. Pivot 8,8,8. White, tint it.')
            m.relief('sign', '@sign_' + name, (0, 8, 0), 16, 2)
            return m
        made.__name__ = 'sign_' + name
        model(made)
    for kind in plates.KINDS:
        def small(kind=kind):
            m = Thing(f'a card on which a blow ({kind}) is struck out, 0.6 blocks high. Pivot 8,8,8.')
            m.stand('front', '@card_' + kind, (0, 8, -.16), 7.5, 10, both=False)
            m.panel('back', (0, 8, .16), (0, 1, 0), (0, 0, 1), 7.5, 10, '@card_back')
            m.brick('edge', (-3.7, 3.05, -.14), (3.7, 12.95, .14), 'paper_edge', skip=('north', 'south'))
            return m

        def drawn(kind=kind):
            m = Thing(f'a blow ({kind}) drawn in the air, 1 block wide, standing. Pivot 8,8,8.')
            m.stand('lines', '@sketch_' + kind, (0, 8, 0), 16, 16)
            return m
        small.__name__, drawn.__name__ = 'card_' + kind, 'sketch_' + kind
        model(small)
        model(drawn)


_signs()


@model
def red_stroke():
    out = []
    for f in range(5):
        m = Thing('a stroke of red ink being drawn, 1.1 blocks wide, standing. Pivot 8,8,8. Frames 0..4, not smooth.')
        m.stand('ink', f'@red_{f}', (0, 8, 0), 18, 18)
        m.flip = True
        out.append(m)
    return out


@model
def arrow_warn():
    m = Thing('a barbed arrow, half a block, its point up, standing. Pivot 8,8,8. White, tint it.')
    m.relief('arrow', '@arrow_warn', (0, 8, 0), 8, 1)
    return m


@model
def star_on():
    m = Thing('a lit star, half a block. Pivot 8,8,8.')
    m.relief('star', '@star_on', (0, 8, 0), 9, 1.8)
    return m


@model
def star_off():
    m = Thing('a star that was not given, half a block. Pivot 8,8,8.')
    m.relief('star', '@star_off', (0, 8, 0), 9, 1.4)
    return m


@model
def quill():
    m = Thing('a quill, 1.9 blocks long, its point down. Pivot 8,0,8 = its point.')
    m.blade('feather', (0, 9, 0), (0, 30, 0), 9.4, (0, 0, -1), '@quill_feather', 2.4, 5, back=True)
    m.blade('feather_b', (0, 9.4, .2), (0, 29, .2), 5.4, (1, 0, 0), '@quill_feather', 0, 5, back=True)
    m.thread('shaft', [(0, 2.8, 0), (0, 7, -.4), (0, 11, -.9)], .8, 'voice')
    lathe(m, 'nib', [(.75, 4.2), (.95, 3), (.6, 1.4), (.08, 0)], 'gold', 6)
    m.brick('band', (-.7, 4, -.9), (.7, 4.9, .5), 'violet')
    return m


@model
def verdict_stamp():
    m = Thing('the stamp of a verdict: a violet head with a gold ring, a shut mouth on its handle\'s crown, 1.4 blocks high. Pivot 8,0,8 = the print.')
    lathe(m, 'pad', [(7.4, 1.1), (7.4, 0)], 'red_dark', 16)
    lathe(m, 'head', [(4.6, 6), (7.2, 5.2), (8, 3.8), (8, 1)], 'violet', 16)
    lathe(m, 'head_top', [(1.2, 6.2), (4.7, 6)], 'violet', 16)
    lathe(m, 'gold', [(8.3, 3.2), (8.3, 2)], 'gold', 16)
    lathe(m, 'grip', [(2.6, 19.6), (3.4, 18), (3.2, 15.6), (2, 12.6), (1.6, 9.8), (2.2, 7.4), (3.6, 6)], 'indigo', 12)
    lathe(m, 'ring', [(1.9, 11.8), (2.6, 11.1), (1.9, 10.4)], 'gold', 12)
    lathe(m, 'crown', [(.2, 22.2), (2.2, 21.6), (3.2, 20.4), (2.6, 19.4)], 'gold', 12)
    return m


@model
def verdict_print():
    m = Thing('what the stamp leaves: a shut mouth in a ring of writing, 1 block wide, lying. White, tint it.')
    m.flat('print', '@verdict', 16, .3)
    return m


@model
def verdict_seal():
    m = Thing('the same, standing. Pivot 8,8,8.')
    m.stand('print', '@verdict', (0, 8, 0), 16, 16)
    return m


@model
def laurel():
    m = Thing('a laurel of light for a head 8 wide, open in front. Pivot 8,0,8 = the top of the head.')
    for s in (-1, 1):
        ring = lambda a, r=5.5: np.array([s * r * math.sin(a), -2.2 + 1.5 * math.cos(a) * 1.0, r * -math.cos(a)])
        m.thread(f'twig{s}', [ring(a) for a in np.linspace(math.radians(24), math.radians(178), 10)], .5, 'gold', ext=.1)
        for k in range(8):
            a = math.radians(30 + k * 19.5)
            at, ahead = ring(a), unit(ring(a - .1) - ring(a))
            out = unit(np.array([s * math.sin(a), 0, -math.cos(a)]))
            for side in (-1, 1):
                tip = at + ahead * 3 + np.array([0, side * 1.7, 0]) + out * .9
                m.blade(f'leaf{s}{k}{side}', at, tip, 1.9, out + np.array([0, side * .35, 0]), '@leaf_gold', .4, 2)
            if k % 3 == 1:
                ball(m, f'berry{s}{k}', at + out * .9, .55, 'voice', 6, 4)
    return m


def _leaf_gold():
    from kit import plate
    from textures import Ink, picture, ramp

    @plate
    def leaf_gold():
        n = 16
        i = Ink(n, units=(12, 12), big=12).blob([(6, .2), (9.6, 4), (9.4, 8.4), (6.6, 11.9), (5.4, 11.9), (2.6, 8.4), (2.4, 4)])
        u = (np.mgrid[0:n, 0:n][1] + .5) / n
        return picture(ramp(.95 - np.abs(u - .4) * 1.5, 'C48D2A', 'FFDD7A', 'FFFBE0'), (i.mask > .4).astype(float))


_leaf_gold()


# ------------------------------------------------------------------ Oratory

@model
def lectern():
    m = Thing('a lectern of light with an open book, 1.3 blocks high; the speaker stands behind it (at +Z). Pivot 8,0,8.')
    lathe(m, 'foot', [(3.2, 1.8), (5.4, 1.4), (6, 0)], 'light_lilac', 8)
    lathe(m, 'shaft', [(2.3, 14.6), (1.3, 12.6), (1.2, 5), (1.7, 3), (3, 1.6)], 'light_lilac', 8)
    for y in (4.6, 12.4):
        lathe(m, f'ring{y}', [(1.7, y + .7), (2.3, y), (1.7, y - .7)], 'gold', 8)
    with m.turned(place((0, 16.6, 0), x=28)):
        m.brick('desk', (-8.4, -1, -5.6), (8.4, .2, 5.6), 'light_lilac')
        m.brick('ledge', (-8.4, .2, 4.8), (8.4, 1.3, 5.8), 'gold')
        m.brick('trim', (-8.8, -1.3, -6), (8.8, -.9, 6), 'gold')
        for s in (-1, 1):
            xs = (0, 1.4, 3.4, 5.6, 7.4)
            page = [[(s * x, (1.0, 2.0, 2.0, 1.5, 1.0)[k], z) for k, x in enumerate(xs)] for z in (-4.4, 4.4)]
            m.skin(f'page{s}', page, lambda r, c, s=s: ('@book_page', 1 - xs[c] / 7.4, 0, 1 - xs[c + 1] / 7.4, 1) if s < 0 else ('@book_page', xs[c] / 7.4, 0, xs[c + 1] / 7.4, 1), closed=False, flip=s < 0, lap=1.02)
            m.brick(f'block{s}', (min(0, s * 7.2), .2, -4.3), (max(0, s * 7.2), .95, 4.3), 'paper_edge')
        m.stand('plaque', '@lintel_gold', (0, -.6, -6.1), 12, 1.6, both=False)
    with m.turned(place((0, 9.4, -2.2))):                                # a shut mouth on its front
        _lips(m, 3.6, .1, 0, .8, n=8)
    return m


@model
def banner():
    """0 rolled up, 3 all the way down."""
    def build(m, t, f):
        m.credit = 'a banner of script that unrolls from a rod, 0.9 blocks wide, 2.6 long. Pivot 8,0,8 = under the rod\'s middle, the rod is 44 up. Frames: rolled to open.'
        top, rows, full = 44, 8, 39.0
        down = (.06, .4, .74, 1.0)[f] * full
        m.brick('rod', (-8, top - .7, -.7), (8, top + .7, .7), 'gold')
        for s in (-1, 1):
            ball(m, f'knob{s}', (s * 8.4, top, 0), 1.3, 'gold', 6, 4)
        wave = lambda y: .9 * math.sin(y * .3 + f * 1.1) * (y / full) * (1 if f == 3 else .5)
        for r in range(rows):
            y0, y1 = down * r / rows, down * (r + 1) / rows
            a, b = np.array([0, top - y0, wave(y0)]), np.array([0, top - y1, wave(y1)])
            v0, v1 = r / rows, (r + 1) / rows
            look = ('@banner_script', 0, v0, 1, v1)
            m.panel(f'cloth{r}', (a + b) / 2, a - b, (0, 0, -1), 12, float(np.linalg.norm(a - b)) * 1.02, look, ('@banner_script', 1, v0, 0, v1))
        roll = 2.6 * (1 - down / full) + .02
        lathe(m, 'roll', [(roll, 0), (roll, -12)], 'violet', 8) if False else None
        with m.turned(place((6, top - down, wave(down)), z=90)):
            lathe(m, 'roll', [(roll, 12), (roll, 0)], 'violet', 8)
    return framed(build, 4)


@model
def hand_light():
    m = Thing('a raised hand of light, 1.8 blocks high, its palm to the front. Pivot 8,0,8 = its wrist.')
    look = '@hand_glow'
    tube(m, 'wrist', (0, 4.6, .3), (0, -3, .6), (3.2, 3.0, 3.6), look, 10, squash=.62)
    tube(m, 'palm', (0, 14.4, 0), (0, 3.4, .3), ((0, 4.9), (.3, 5.5), (.75, 4.9), (1, 3.2)), look, 12, squash=.4)
    for k, (x, a, long, w) in enumerate(((3.9, 7, 9.2, 1.3), (1.4, 2, 10.8, 1.42), (-1.2, -3, 10.2, 1.36), (-3.8, -10, 7.8, 1.16))):   # first finger first (+X side)
        q = math.radians(a)
        way = np.array([math.sin(q), math.cos(q), 0])
        base = np.array([x, 13.4 - abs(x) * .22, 0])
        j1, j2, tip = base + way * long * .45, base + way * long * .76 - (0, 0, .25), base + way * long - (0, 0, .7)
        tube(m, f'f{k}a', j1, base, (w * .97, w), look, 7, ends=False)
        tube(m, f'f{k}b', j2, j1, (w * .88, w * .98), look, 7, ends=False)
        tube(m, f'f{k}c', tip, j2, ((0, w * .45), (.3, w * .78), (1, w * .9)), look, 7)
    tube(m, 't1', (7.7, 10, -1), (3.4, 5, -.2), (1.45, 2.0), look, 7, ends=False)
    tube(m, 't2', (9.4, 13.4, -1.6), (7.6, 9.8, -1), ((0, .7), (.35, 1.2), (1, 1.45)), look, 7)
    m.stand('palm_ring', '@ring_sound', (0, 9.4, -2.7), 8.6, 8.6)
    m.stand('palm_sign', '@halo_soft', (0, 9.4, -2.5), 7, 7)
    m.stand('glow', '@halo_soft', (0, 13, 2.4), 34, 42)
    return m


# ------------------------------------------------------------------ songs

@model
def standard_bronze():
    """Its cloth goes 0 1 2 3 and begins again."""
    def build(m, t, f):
        m.credit = 'a standard of bronze: a fluted column 1.9 blocks high with a cloth of Jupiter before it. Pivot 8,0,8. Frames 0..3 make a round.'
        lathe(m, 'foot', [(3, 3.2), (4.2, 2.6), (5, 1.2), (5, 0)], 'bronze', 10)
        lathe(m, 'column', [(2.1, 32), (2.4, 16), (2.6, 3)], '@pillar_bronze', 10)
        lathe(m, 'head', [(3.7, 34.4), (3.4, 33.4), (2.2, 32), (2.6, 31.2)], 'bronze', 10)
        m.brick('plate', (-3.8, 34.4, -3.8), (3.8, 35.4, 3.8), 'bronze_dark')
        m.relief('bolt', '@bolt_solid', (0, 40, 0), 8.6, 1.8)
        m.brick('yard', (-6.8, 29.6, -4.2), (6.8, 30.8, -3), 'bronze_dark')
        m.brick('hook', (-.8, 29.8, -3.4), (.8, 30.6, 0), 'bronze_dark')
        rows, full = 6, 20.0
        z = lambda y: -3.6 - (.7 + 1.1 * math.sin(math.tau * (f / 4 - y / 22))) * (y / full) ** 1.1 * 1.6
        for r in range(rows):
            y0, y1 = full * r / rows, full * (r + 1) / rows
            a, b = np.array([0, 30 - y0, z(y0)]), np.array([0, 30 - y1, z(y1)])
            m.panel(f'cloth{r}', (a + b) / 2, a - b, (0, 0, -1), 11, float(np.linalg.norm(a - b)) * 1.03, ('@banner_bronze', 0, r / rows, 1, (r + 1) / rows), ('@banner_bronze', 1, r / rows, 0, (r + 1) / rows))
    return framed(build, 4)


@model
def note_one():
    m = Thing('a note of quicksilver, half a block. Pivot 8,8,8.')
    ball(m, 'head', (1.2, 4.6, 0), 2.1, 'quicksilver', 8, 5, tall=.76)
    m.slab('stem', (-.6, 13, 0), (-.6, 5, 0), .7, .7, (0, 0, -1), 'iron')
    m.arch('flag', [(-.6, 13, 0), (-2, 11.2, 0), (-3.6, 9.8, 0), (-3.1, 7.6, 0)], lambda t: 1.7 - 1.3 * t, .6, 'quicksilver')
    return m


@model
def note_two():
    m = Thing('two notes under one beam, 0.7 blocks. Pivot 8,8,8.')
    for s in (-1, 1):
        y = 4.4 + (s > 0) * -.8
        ball(m, f'head{s}', (s * 3.4 + 1.2, y, 0), 2.0, 'quicksilver', 8, 5, tall=.76)
        m.slab(f'stem{s}', (s * 3.4 - .5, 12.4 - s * .6, 0), (s * 3.4 - .5, y + .4, 0), .7, .7, (0, 0, -1), 'iron')
    m.slab('beam', (3.2, 12, 0), (-4.2, 13.2, 0), 1.7, .8, (0, 0, -1), 'quicksilver')
    return m


@model
def drum():
    m = Thing('a war drum, 1 block wide, 0.7 high. Pivot 8,0,8.')
    lathe(m, 'shell', [(7.2, 10.4), (7.9, 6), (7.2, 1)], '@drum_wrap', 16)
    lathe(m, 'hoop_a', [(7.4, 11.4), (8.2, 11), (8.2, 9.6), (7.4, 9.2)], 'bronze', 16)
    lathe(m, 'hoop_b', [(7.4, 2.2), (8.2, 1.8), (8.2, .4), (7.4, 0)], 'bronze', 16)
    lid(m, 'skin', (0, 11, 0), 7.6, 'skin_drum', segs=16)
    for k in range(8):
        a = math.tau * k / 8
        m.brick(f'peg{k}', (8.3 * math.sin(a) - .5, 8.8, -8.3 * math.cos(a) - .5), (8.3 * math.sin(a) + .5, 11.8, -8.3 * math.cos(a) + .5), 'steel')
    return m


@model
def drumstick():
    m = Thing('a drumstick, 0.8 blocks long, its head up. Pivot 8,0,8 = its grip.')
    tube(m, 'stick', (0, 11, 0), (0, 0, 0), (.55, .8), 'red_dark', 6)
    ball(m, 'head', (0, 12, 0), 1.7, 'rope', 8, 5)
    return m


@model
def spear_red():
    m = Thing('a spear of war, 2.8 blocks long, its point DOWN. Pivot 8,0,8 = its point.')
    spear(m, 'spear', (0, 44, 0), (0, 0, 0), 'red', 'red_dark', 1.7, 10)
    for s in (-1, 1):
        m.arch(f'ribbon{s}', [(0, 14, -.6), (s * 2.6, 16.4, -1), (s * 3.4, 20, -.4), (s * 5.6, 23, -.8)], lambda t: 1.7 - .9 * t, .3, 'red')
    return m


@model
def sword_mixed():
    m = Thing('a broad sword of mixed metal, 2.6 blocks long, its point DOWN. Pivot 8,0,8 = its point.')
    m.arch('tip', [(0, 0, 0), (0, 3.4, 0), (0, 6, 0)], lambda t: 1 + 4 * t, .9, 'steel')
    m.brick('blade', (-2.7, 5.6, -.5), (2.7, 30, .5), 'steel')
    m.brick('fuller', (-.8, 7, -.75), (.8, 30, .75), 'red')
    m.arch('guard', [(-7, 32.4, 0), (-4, 30.8, 0), (4, 30.8, 0), (7, 32.4, 0)], 1.9, 2.2, 'bronze')
    tube(m, 'grip', (0, 39.4, 0), (0, 31, 0), (1, 1.2, 1), 'red_dark', 8)
    ball(m, 'pommel', (0, 40.6, 0), 1.7, 'bronze', 8, 5)
    return m


@model
def moon():
    m = Thing('a sickle of a moon, 1 block high, asleep in its own arm. Pivot 8,8,8.')
    n = 14
    pts, w = [], []
    for k in range(n + 1):
        a = math.radians(62 + 236 * k / n)
        pts.append(np.array([6 * math.cos(a), 8 + 6.4 * math.sin(a), 0]))
        w.append(max(.25, 4.2 * math.sin(math.pi * k / n) ** .8))
    grid = []
    for q in range(8):
        t = math.tau * q / 8
        grid.append([p + np.array([math.cos(math.radians(62 + 236 * k / n)) * math.cos(t), math.sin(math.radians(62 + 236 * k / n)) * math.cos(t), math.sin(t) * .8]) * w[k] / 2 for k, p in enumerate(pts)])
    grid.append(grid[0])
    m.skin('moon', grid, '@moon_skin', closed=False, lap=1.05, lap_h=1.06, flip=True)
    m.arch('lid', [(-1.2, 8.6, -1.4), (.6, 7.4, -1.9), (2.6, 7.1, -1.9), (4.8, 8.2, -1.4)], .7, .5, 'silver_deep')
    for k, (x, y) in enumerate(((0, 7.7), (1.7, 7.2), (3.5, 7.4))):
        m.slab(f'lash{k}', (x, y, -1.8), (x + (k - 1) * .5, y - 1.7, -2.2), .45, .35, (0, 0, -1), 'silver_deep')
    return m


# ------------------------------------------------------------------ Ravings

@model
def mouth_door():
    m = Thing('the mouth that is a black door: a white rim round nothing, 0.6 blocks wide, looks to the front. Pivot 8,8,8.')
    way = [(4.4, -6), (4.4, 1), (3.4, 4.8), (0, 6.6), (-3.4, 4.8), (-4.4, 1), (-4.4, -6)]
    pts = [(a, 8 + b, 0) for a, b in art.smooth(way, 3)]
    m.arch('rim', pts, 1.1, 1.6, 'pale')
    m.brick('sill', (-5, 1.4, -.8), (5, 2.5, .8), 'pale')
    top = lambda x: 14.4 - (abs(x) / 4.4) ** 2.4 * 5
    from kit import Over
    m.leaf('dark', Over('@void', -4.4, 4.4, 2, 15), -4.4, 4.4, top, 2.2, -.1, .1, 'night', strips=8)
    return m


@model
def pouring():
    """0 inside the mouth, 3 all of it is out."""
    def build(m, t, f):
        m.credit = 'black writing that pours out of a mouth, to the front, and falls: 2.4 blocks far. Pivot 8,8,8 = the mouth. Frames: none to all.'
        out = (.1, .42, .78, 1.0)[f]
        for r, (side, lift, long, w, low) in enumerate(((-9, 2, 30, 6.4, 24), (2, 5, 38, 7.4, 22), (11, 0, 26, 5.8, 25), (-3, -2, 20, 5.6, 26))):
            n, pts = 9, []
            for k in range(n + 1):
                q = k / n * out
                x = side * q ** 1.1 + 2.2 * math.sin(q * 7 + r * 2 + f * .7) * q
                pts.append(np.array([x, 8 + lift * math.sin(math.pi * min(1, q * 1.3)) - low * q ** 2.2 + 1.2 * math.sin(q * 9 + r), -long * q]))
            for k in range(n):
                a, b = pts[k], pts[k + 1]
                across = unit(np.cross(b - a, (0, 1, 0)))
                normal = np.cross(across, unit(b - a))
                v0, v1 = 1 - (k + 1) / n * out, 1 - k / n * out
                look = ('@script_black', 0, v0, 1, v1)
                m.panel(f'r{r}_{k}', (a + b) / 2, b - a, normal, w * (.35 + .65 * min(1, (k + 1) / 4)), float(np.linalg.norm(b - a)) * 1.03, look, ('@script_black', 1, v0, 0, v1))
    return framed(build, 4)


@model
def question_smoke():
    m = Thing('a question mark of smoke, 1 block high, standing. Pivot 8,8,8.')
    pts = art.smooth([(-3.6, 11.4), (-2.8, 14.2), (0, 15.4), (3, 14), (3.2, 11.2), (.8, 9), (.2, 6)], 2)
    for k, (x, y) in enumerate(pts):
        s = 4.6 - .06 * k
        for q in range(2):
            a = k * 1.3 + q * 1.57
            m.panel(f'puff{k}_{q}', (-x + .3 * math.sin(k * 2.1), y, .7 * math.cos(k * 1.7) + q * .3), (math.sin(a), math.cos(a), 0), (.35 * (1 if q else -1), .1, -1), s, s, '@smoke', '@smoke')
    for q in range(3):
        m.panel(f'dot{q}', (-.1, 1.8, q * .5 - .5), (math.sin(q), math.cos(q), 0), (.3 * (q - 1), 0, -1), 4, 4, '@smoke', '@smoke')
    return m
