"""The eight living Secrets (EverlastingFxHigher.secretLives) and what else their waking needs. Each is about 12 units long and stands
round 0, its front at -Z; Java makes them small (living), larger (ripe) or huge (woken). What clings to a chest (moth, beetle, larva)
has its belly at +Z and its head up, so that it needs no turning. Frames are for .smooth(); the credit of each says what they do.
"""
import math

import numpy as np

import textures  # noqa: F401
import textures_higher  # noqa: F401
from higher import model
from kit import Thing, art, ball, facing, lathe, lid, place, unit
from models import _rig, tube

V = np.array


def frames(says, n, build):
    """n steps of one shape: build(m, f)."""
    out, hints = [], {}
    for f in range(n):
        m = Thing(says, hints)
        build(m, f)
        out.append(m)
    return out


def limb(m, name, pts, r, look):
    """A bent leg: thinner to its end."""
    m.thread(name, pts, lambda t: r * (1 - .45 * t), look)


# ------------------------------------------------------------------ lead: the toad

@model
def toad():
    def build(m, f):
        throat, gape, low = (0, 1, .25)[f], (0, 0, 1)[f], (0, .35, -.5)[f]
        wob = np.random.RandomState(3).rand(8, 10)
        rows = [(1.6, 6.6 + low), (3.9, 6.0 + low), (5.5, 4.5 + low * .6), (6.2, 2.7), (5.7, 1.0), (4.0, .1)]
        lathe(m, 'body', rows, 'lead', 10, dent=lambda i, s: .96 + .1 * wob[i, s], cz=1.0, squash=1.08)
        lid(m, 'top', (0, 6.6 + low, 1.0), 1.7, 'lead', segs=10)
        for i, (a, y, r) in enumerate(((150, 5.6, .85), (205, 5.2, 1.0), (175, 3.9, .8), (120, 4.0, .75), (240, 3.7, .8), (182, 6.5, .7), (98, 5.0, .6), (264, 5.2, .6))):
            q = math.radians(a)
            rx = 5.9 * math.sqrt(max(.1, 1 - ((y - 2.4) / 4.6) ** 2))
            ball(m, f'wart{i}', (math.sin(q) * rx, y + low * .6, 1 - math.cos(q) * rx * 1.05), r, 'lead_dark', 6, 3)
        with m.turned(place((0, 4.4 + low * .5, -2.6), x=20 * gape)):                     # the head: broad, flat, sunk into the body
            lathe(m, 'skull', [(1.5, 2.5), (3.6, 2.0), (4.9, .9), (5.2, -.1)], 'lead', 10, squash=.82, cz=-.6)
            lid(m, 'skull_top', (0, 2.5, -.6), 1.6, 'lead', segs=10)
            m.panel('gum', (0, -.15, -.6), (0, 0, -1), (0, -1, 0), 8.2, 6.6, 'lead_dark')
            for s in (-1, 1):
                ball(m, f'eye{s}', (s * 3.0, 2.2, -1.9), 1.75, 'lead', 8, 4)
                ball(m, f'ball{s}', (s * 3.3, 2.35, -2.55), 1.35, 'gold', 7, 4)
                m.panel(f'pupil{s}', (s * 3.65, 2.35, -3.78), (0, 1, 0), (s * .28, 0, -1), 1.5, .5, 'ink')
                m.panel(f'lid{s}', (s * 3.25, 3.1, -2.95), (0, .8, 1), (s * .15, 1, -.8), 2.9, 1.5, 'lead_dark', 'lead_dark', .3, 'lead_dark')
                m.panel(f'nose{s}', (s * .7, 1.15, -4.55), (0, 1, .6), (0, .5, -1), .4, .4, 'ink')
        with m.turned(place((0, 4.15 + low * .5, -2.4), x=-24 * gape)):                    # the jaw under it
            lathe(m, 'jaw', [(5.0, .0), (4.5, -1.1), (2.8, -1.7)], 'silver_deep', 10, squash=.82, cz=-.8)
            lid(m, 'jaw_low', (0, -1.7, -.8), 3.0, 'silver_deep', (0, -1, 0), 10)
            m.panel('tongue', (0, .05, -1.4), (0, 0, -1), (0, 1, 0), 7.6, 5.4, 'red_dark')
        ball(m, 'throat', (0, 1.9 - .9 * gape, -3.6 - 1.2 * throat + 1.4 * gape), 2.6 + 1.3 * throat - .6 * gape, 'silver_deep', 8, 4)
        for s in (-1, 1):
            tube(m, f'arm{s}', (s * 4.2, 3.0, -2.2), (s * 5.4, .5, -3.6), [1.5, 1.35, 1.0], 'lead', 7)
            tube(m, f'thigh{s}', (s * 4.4, 3.7, 3.6), (s * 7.0, 2.2, .4), [2.2, 2.5, 1.8], 'lead', 8)
            tube(m, f'shin{s}', (s * 6.9, 2.0, .6), (s * 6.8, .7, 4.2), [1.4, 1.2, .9], 'lead', 7)
            for k in (-1, 0, 1):
                m.slab(f'toe{s}{k}', (s * 5.4, .45, -3.5), (s * (5.5 + k * 1.1), .3, -5.8 + abs(k) * .6), .8, .5, (0, 1, 0), 'lead_dark')
                m.slab(f'paw{s}{k}', (s * 6.8, .45, 3.9), (s * (7.8 + k * 1.2), .3, 1.6 + abs(k) * .5), .95, .5, (0, 1, 0), 'lead_dark')
        pts = [(math.cos(a) * 1.5, 7.9 + low + math.sin(a) * 1.5, 1.4) for a in np.linspace(-.5, math.pi + .5, 8)]      # a weight's eye on its back
        m.arch('eye', pts, .75, .75, 'steel')
    return frames('The Weight: a toad of lead, 13 units wide, 9.5 high, the eye of a weight on its back. 0 rests, 1 its throat full, 2 its mouth open. .frames(3).smooth()', 3, build)


# ------------------------------------------------------------------ tin: the moth

def _moth(pic, says):
    def build(m, f):
        fold = (4, 34, 66)[f]
        rows = [(.5, 8.8), (1.15, 7.8), (1.25, 6.2), (.95, 5.0), (1.2, 3.6), (1.05, 1.6), (.45, -.6)]
        lathe(m, 'body', rows, 'fur', 7, cz=-.35)
        ball(m, 'head', (0, 9.4, -.5), 1.15, 'fur', 7, 4)
        for s in (-1, 1):
            ball(m, f'eye{s}', (s * .8, 9.6, -1.1), .5, 'ink', 6, 3)
            pts = [(s * .4, 10.2, -.7), (s * 1.5, 12.0, -1.3), (s * 3.2, 13.0, -1.5)]
            m.thread(f'horn{s}', pts, .28, 'tin_deep')
            for k in range(4):
                p = V(pts[0]) + (V(pts[2]) - V(pts[0])) * (.4 + k * .18) + (0, .5 - .1 * k, 0)
                m.slab(f'comb{s}{k}', p + (-s * .45, .8, 0), p + (s * .35, -.7, 0), .2, .1, (0, 0, -1), 'tin')
            with m.turned(place((s * .5, 6.0, .1), y=s * fold)):
                part = (pic, 1, 0, 0, 1) if s > 0 else (pic, 0, 0, 1, 1)
                back = (pic, 0, 0, 1, 1) if s > 0 else (pic, 1, 0, 0, 1)
                m.panel(f'wing{s}', (s * 6.6, -.6, 0), (0, 1, 0), (0, 0, -1), 13.2, 13.2, part, back)
            for k in range(3):
                m.slab(f'leg{s}{k}', (s * .8, 7.2 - k * 1.1, -.2), (s * 2.6, 7.8 - k * 2.0, .9), .25, .25, (0, 0, -1), 'tin_deep')
    return frames(says + ' 14 units high, 27 wide; the wings are its back and look to the front. 0 open, 1 and 2 raised. .frames(3).smooth(). Pivot 8,6,8.', 3, build)


@model
def moth():
    return _moth('@moth_wing', 'The Beloved: a pale moth, on its wings a sleeping face.')


@model
def moth_awake():
    return _moth('@moth_wing_awake', 'The Beloved, awake: the face on its wings looks at you.')


# ------------------------------------------------------------------ bronze: the owl and its scales

def scales(m, tip, beam_y, half, drop, r, thick=.5, look='bronze', dark='bronze_dark'):
    """A beam that tips by so many degrees, two pans on threads."""
    with m.turned(place((0, beam_y, 0), z=tip)):
        m.slab('beam', (-half, 0, 0), (half, 0, 0), thick * 1.5, thick, (0, 0, -1), look, ext=thick)
        ball(m, 'hub', (0, 0, 0), thick * 1.7, 'gold', 7, 3)
    a = math.radians(tip)
    for s in (-1, 1):
        x, y = s * half * math.cos(a), beam_y + s * half * math.sin(a)
        ball(m, f'end{s}', (x, y, 0), thick * 1.05, 'gold', 6, 3)
        for k in range(3):
            q = math.tau * k / 3 + .5
            m.slab(f'thread{s}{k}', (x, y, 0), (x + math.sin(q) * r, y - drop, math.cos(q) * r), thick * .42, thick * .42, (0, 0, -1), dark)
        lathe(m, f'pan{s}', [(r * 1.08, y - drop + .1), (r * .95, y - drop - r * .28), (r * .5, y - drop - r * .5)], look, 8, back='gold', cx=x)
        lid(m, f'pan_low{s}', (x, y - drop - r * .5, 0), r * .55, look, (0, -1, 0))
        lid(m, f'pan_in{s}', (x, y - drop - r * .44, 0), r * .55, 'gold')


@model
def owl():
    def build(m, f):
        tip, look, spread = (9, -11, 0)[f], (-14, 24, 0)[f], (0, .06, 1)[f]
        scales(m, tip, 3.0, 6.6, 4.4, 1.9)
        with m.turned(place((0, 3.6, 0))):
            rows = [(1.9, 8.2), (3.0, 7.0), (3.45, 5.0), (3.1, 2.6), (2.0, .7), (.9, .1)]
            lathe(m, 'body', rows, '@owl_feathers', 10, squash=.92)
            for s in (-1, 1):
                for k in range(3):
                    m.slab(f'claw{s}{k}', (s * 1.3 + (k - 1) * .55, .5, -.6), (s * 1.3 + (k - 1) * .7, -.8, -1.0), .4, .4, (0, 0, -1), 'gold_deep')
                root = V((s * 2.9, 7.0, .5))
                for k in range(5):                                                        # the wing's feathers: folded along its side, or fanned out
                    a = math.radians(168 - k * 4 + (62 - k * 23 - 168 + k * 4 + 22) * spread)
                    long = 6.4 - k * .35 + (3.6 - k * .5) * spread
                    tip_ = root + (s * math.sin(a) * long, math.cos(a) * long, (1.2 + .35 * k) * (1 - spread) + .4 * k * spread)
                    m.blade(f'wing{s}{k}', root + (0, -.3 * k * spread, .18 * k), tip_, 2.5, (s * .9 * (1 - spread), 0, -.25 - spread), 'bronze' if k % 2 else 'copper', bend=.4 * spread, parts=2, thick=.3, edge='bronze_dark')
            m.blade('tail', (0, 1.2, 2.2), (0, -3.6, 3.6), 3.0, (0, .3, 1), 'copper', parts=2, thick=.35, edge='bronze_dark')
            with m.turned(place((0, 9.7, -.2), y=look, z=look * .25)):
                ball(m, 'head', (0, 0, 0), 3.2, '@owl_feathers', 10, 5, tall=.86)
                m.panel('face', (0, -.15, -2.95), (0, 1, 0), (0, 0, -1), 6.4, 5.6, '@owl_face')
                m.panel('bill', (0, -.7, -3.6), (0, 1, .35), (0, .3, -1), .9, 1.7, 'gold', 'gold', .7, 'gold_deep')
                for s in (-1, 1):
                    ball(m, f'eye{s}', (s * 1.4, .0, -2.95), .88, 'gold', 7, 4)
                    m.panel(f'pupil{s}', (s * 1.4, .02, -3.82), (0, 1, 0), (0, 0, -1), .78, .78, 'ink')
                    m.panel(f'brow{s}', (s * 1.5, 1.25, -3.3), (0, .5, -1), (0, 1, .5), 2.3, 1.0, 'bronze_dark', 'bronze_dark', .3, 'bronze_dark')
                    m.blade(f'ear{s}', (s * 1.9, 2.0, -.8), (s * 3.0, 4.7, -.4), 1.3, (0, .2, -1), 'copper', parts=2, thick=.4, edge='bronze_dark')
    return frames('The Judge: an owl of bronze sitting on the beam of its scales, 16 units high, 17 wide. 0 and 1 the scales tip and it turns its head, 2 its wings spread. .frames(3).smooth(). Pivot 8,8,8.', 3, build)


@model
def scales_great():
    def build(m, f):
        tip = (0, 16, -16)[f]
        scales(m, tip, 26, 15, 15, 5.2, 1.0)
        m.slab('post', (0, 33, 0), (0, 26, 0), 1.0, 1.0, (0, 0, -1), 'bronze')
        pts = [(math.cos(a) * 1.7, 34.4 + math.sin(a) * 1.7, 0) for a in np.linspace(-.7, math.pi + .7, 8)]
        m.arch('ring', pts, .9, .9, 'gold')
        m.slab('needle', (0, 24.4, -.8), (0, 19.4, -.8), .7, .4, (0, 0, -1), 'gold')
    return frames('great scales hanging in the air, 2 blocks high and wide. 0 level, 1 and 2 tipped. .frames(3).smooth()', 3, build)


# ------------------------------------------------------------------ iron: the magpie

@model
def magpie():
    def build(m, f):
        lift = (1, .12, -.72)[f]
        rig = _rig()
        spine = [((0, 1.4, -5.2), .5, .5), ((0, 1.3, -4.4), 1.35, 1.3), ((0, .9, -2.8), 1.75, 1.75), ((0, .3, -.4), 2.1, 2.0), ((0, .4, 2.2), 1.6, 1.5), ((0, .9, 4.2), .8, .7)]
        rig.swept(m, 'body', spine, lambda r, c: 'pie_white' if r == 2 and c in (3, 4, 5) or r == 3 and c in (0, 1, 2, 6, 7, 8) else 'pie_black', 9)
        ball(m, 'head', (0, 1.9, -4.9), 1.55, 'pie_black', 8, 4)
        m.panel('bill_up', (0, 1.75, -7.0), (0, .1, -1), (0, 1, 0), .9, 2.6, 'steel', 'steel', .5, 'steel')
        m.panel('bill_low', (0, 1.2, -6.8), (0, -.1, -1), (0, 1, 0), .7, 2.1, 'ink', 'ink', .4, 'ink')
        for s in (-1, 1):
            ball(m, f'eye{s}', (s * 1.15, 2.3, -5.6), .5, 'light_voice', 6, 3)
            m.panel(f'pupil{s}', (s * 1.6, 2.32, -5.85), (0, 1, 0), (s, 0, -.5), .42, .42, 'ink')
            for k in range(5):                                                            # fingers of the wing, fanned back
                a = math.radians(20 + k * 22)
                out = V((s * math.cos(a), 0, math.sin(a) - .35))
                long = 10.4 - k * 1.1
                rise = lift * (.8 - .08 * k)
                tip = V((s * 1.4, 1.5, -1.6 + k * .7)) + out * long * math.sqrt(1 - rise * rise * .7) + (0, long * rise * .8, 0)
                m.blade(f'wing{s}{k}', (s * 1.4, 1.5 - .06 * k, -1.6 + k * .7), tip, 3.0, unit((-s * rise, 1, 0)), '@pie_wing', bend=.5 * lift, parts=2)
        for k in range(3):
            m.blade(f'tail{k}', (0, 1.0 + .08 * k, 3.6), ((k - 1) * 2.2, .6 + lift * .8, 12.6 - abs(k - 1) * 1.6), 2.5, (0, 1, .1), '@pie_wing', parts=2)
        m.panel('word', (.2, .6, -8.3), (0, 1, 0), (0, 0, -1), 3.0, 3.0, '@stolen_word', '@stolen_word')                  # what it stole
        for s in (-1, 1):
            m.slab(f'leg{s}', (s * .7, -1.2, 1.0), (s * .8, -1.9, 3.2), .35, .35, (0, 1, 0), 'steel')
    return frames('The Thief of Words: a magpie of quicksilver flying to the front, a word in its bill. 20 units long, 24 wide. 0 wings up, 1 level, 2 down. .frames(3).smooth(). Pivot 8,1,8.', 3, build)


# ------------------------------------------------------------------ mixed: the beetle

def jaw(m, name, s, root, long, wide, open_, look='red', edge='gold', teeth=3):
    """One mandible: a sickle with teeth on its inside, turned outward by 'open_'."""
    with m.turned(place(root, z=-s * open_)):
        pts = [V((s * long * .46 * math.sin(math.pi * (t * .92 + .04)), long * t, -long * .06 * math.sin(math.pi * t))) for t in np.linspace(0, 1, 7)]
        m.arch(name, pts, lambda t: wide * (1.05 - .8 * t), wide * .55, look, (0, 0, -1), edge)
        for k in range(teeth):
            p = pts[2 + k]
            m.blade(f'{name}t{k}', p + (-s * wide * .2, 0, 0), p + (-s * wide * 1.0, wide * .35, 0), wide * .55, (0, 0, -1), edge, parts=1, thick=wide * .3, edge=edge)


@model
def beetle():
    def build(m, f):
        bite, step = (1, 0, .45)[f], (0, 1, -1)[f]
        with m.turned(place(z=-74, about=(0, 4, 0))):
            for s in (-1, 1):                                                             # the two halves of its back
                grid = []
                for y, w, h in ((6.4, 2.6, 1.6), (5.2, 3.6, 2.6), (3.0, 4.1, 3.0), (.8, 3.7, 2.7), (-1.4, 2.4, 1.9), (-2.8, .7, .8)):
                    grid.append([V((s * w * math.sin(a), y, -h * math.cos(a) - .2)) for a in np.linspace(.03, 1.65, 5)])
                m.skin(f'wing{s}', grid, lambda r, c: ('gold' if c == 0 and r % 2 == 0 else 'shell') if (r, c) != (1, 2) else 'red_dark', closed=False, back='red_dark', flip=s < 0, lap=1.08)
            m.slab('seam', (0, 6.4, -2.4), (0, -2.4, -2.3), .4, .5, (0, 0, -1), 'gold_deep')
            for k, (y, w) in enumerate(((5.0, 5.0), (2.6, 7.4), (.2, 6.6), (-1.8, 3.4))):
                m.panel(f'belly{k}', (0, y, .3 + .1 * k), (0, 1, 0), (0, -.1, 1), w, 2.6, 'red' if k % 2 else 'red_dark')
            lathe(m, 'neck', [(2.2, 8.0), (2.9, 7.2), (2.8, 6.2)], 'red_dark', 8, squash=.7, cz=-.4)
            ball(m, 'head', (0, 8.6, -.6), 2.0, 'shell', 8, 4, tall=.9)
            m.blade('horn', (0, 9.4, -2.0), (0, 12.2, -4.2), 1.1, (0, 1, 1), 'gold', bend=.5, parts=3, thick=.7, edge='gold_deep')
            for s in (-1, 1):
                ball(m, f'eye{s}', (s * 1.6, 9.0, -1.4), .6, 'light_voice', 6, 3)
                jaw(m, f'jaw{s}', s, (s * 1.0, 9.6, -.5), 5.6, 1.35, 2 + 44 * bite)
                for k in range(3):
                    swing = step * (1 if (k + (s > 0)) % 2 else -1) * .9
                    y = 6.0 - k * 2.9
                    limb(m, f'leg{s}{k}', [(s * 2.6, y, -.6), (s * 5.2, y + 1.0 - k * .8 + swing, -1.9), (s * 7.4, y + 1.6 - k * 1.9 + swing, .3)], .9, 'red_dark')
                    m.slab(f'spur{s}{k}', (s * 5.2, y + 1.0 - k * .8 + swing, -1.9), (s * 5.9, y + 2.0 - k * .8 + swing, -2.9), .4, .4, (0, 0, -1), 'gold')
    return frames('The Butcher: a beetle of red metal, its back to the front, on its way to the right. 16 units long, 15 broad. 0 jaws open, 1 shut, 2 between: its legs go with it. .frames(3).smooth(). Pivot 8,4,8.', 3, build)


@model
def jaw_great():
    m = Thing('one great mandible standing up, its teeth toward -X: 2 blocks high. Pivot 8,0,8 = its root. .mirrored() for the other.')
    jaw(m, 'jaw', 1, (0, 0, 0), 32, 6.4, 0, 'shell', 'gold', 4)
    ball(m, 'root', (0, 0, 0), 4.2, 'red_dark', 8, 4)
    return m


# ------------------------------------------------------------------ silver: the fish

@model
def fish():
    def build(m, f):
        a = math.tau * f / 4
        bend = lambda z: math.sin(a - z * .34) * (.25 + max(0, z + 4) * .17)              # a wave that runs to its tail
        at = lambda z, y=0.0: V((bend(z), y, z))
        rig = _rig()
        spine = [(at(-6.6, .1), .7, .6), (at(-5.6, .2), 1.5, 1.35), (at(-3.6, .3), 2.6, 1.8), (at(-1.0, .2), 3.0, 1.9), (at(1.8, .1), 2.3, 1.45), (at(4.4, 0), 1.2, .8), (at(5.8, 0), .8, .45)]
        spine = [(p, w, h) for p, h, w in spine]                                          # taller than wide
        rig.swept(m, 'body', spine, '@fish_scales', 10)
        m.panel('lips', at(-6.75, .1), (0, 1, 0), (0, 0, -1), 1.0, .9, 'tin_deep')
        for s in (-1, 1):
            ball(m, f'eye{s}', at(-4.6, .9) + (s * 1.45, 0, 0), .95, 'light_voice', 7, 4)
            m.panel(f'pupil{s}', at(-4.7, .9) + (s * 2.38, 0, 0), (0, 1, 0), (s, 0, -.25), .85, .95, 'ink')
            m.blade(f'fin{s}', at(-1.8, -.7) + (s * 1.5, 0, 0), at(1.8, -2.4) + (s * (4.2 + math.sin(a + 1) * .9), 0, 0), 4.0, (0, 1, .3), '@fin', bend=.4, parts=2)
        m.panel('brow', at(-5.3, 2.4), (0, .6, 1), (0, 1, -.7), 2.0, 2.0, '@moon_mark')
        for k in range(4):
            z = -2.4 + k * 1.7
            m.blade(f'back{k}', at(z, 2.6 - k * .28), at(z + 2.6, 6.0 - k * .5), 3.0, (1, 0, 0), '@fin', parts=2)
        for k, up in enumerate((1.5, 0, -1.5)):                                           # a veil of a tail
            m.blade(f'tail{k}', at(5.2, .2 * up), at(12.4 - abs(up), up * 3.0) + (bend(9) * .6, 0, 0), 5.2, (1, 0, 0), '@fin', bend=math.sin(a + 2.4 + k * .4) * .8, parts=3)
        m.blade('low', at(1.2, -1.6), at(4.2, -4.6), 2.6, (1, 0, 0), '@fin', parts=2)
    return frames('The Dreamer: a fish of silver with a veil of a tail, swimming to the front, a moon on its brow. 20 units long. 0 to 4 are one stroke, 4 = 0. .frames(5).smooth(). Pivot 8,0,8.', 5, build)


# ------------------------------------------------------------------ gold: the larva

@model
def larva():
    def build(m, f):
        hump = (.15, 1, .55)[f]
        pts = []
        for i in range(9):                                                                # a caterpillar's step: its middle arches away from what it sits on
            t = i / 8
            pts.append(V((math.sin(t * 5 + f) * .3, 10.6 - t * (10.4 - 1.8 * hump) - 1.2 * hump * (1 - t), -1.5 - 2.6 * hump * math.sin(math.pi * t) ** 1.5)))
        for i, p in enumerate(pts):
            r = (1.75, 1.95, 2.1, 2.15, 2.1, 1.95, 1.7, 1.4, .95)[i]
            ball(m, f'ring{i}', p, r, 'larva_skin', 8, 4, tall=.72)
            if i < 8:
                q = (p + pts[i + 1]) / 2
                ball(m, f'seam{i}', q, r * .84, 'larva_seam', 8, 3, tall=.6)
            if 1 <= i < 8:
                for s in (-1, 1):
                    m.slab(f'foot{i}{s}', p + (s * r * .7, -.1, .5), p + (s * r * .85, -.5, 1.7), .55, .55, (0, 1, 0), 'larva_seam')
                    m.slab(f'ray{i}{s}', p + (s * r * .5, .2, -r * .7), p + (s * r * .95, .9, -r * 1.35), .3, .3, (0, 1, 0), 'light_voice')
            m.panel(f'spot{i}', p + (0, .05, -r * .97), (0, 1, 0), (0, 0, -1), r * .62, r * .62, 'light_voice')
        head = pts[0] + (0, 1.7, -.3)
        ball(m, 'head', head, 1.75, 'larva_seam', 8, 4)
        for s in (-1, 1):
            ball(m, f'eye{s}', head + (s * .85, .35, -1.15), .62, 'ink', 6, 3)
            m.panel(f'glint{s}', head + (s * .95, .6, -1.72), (0, 1, 0), (0, 0, -1), .3, .3, 'light_voice')
            m.thread(f'horn{s}', [head + (s * .7, 1.2, -.4), head + (s * 1.5, 2.8, -.9), head + (s * 1.6, 3.6, -1.7)], .32, 'gold')
        m.panel('ring', pts[0] + (0, 1.9, .9), (0, 1, 0), (0, 0, -1), 9.6, 9.6, '@halo_small', '@halo_small')
    return frames('The Second Sun: a larva of light climbing up, its back to the front, a small halo behind its head. 15 units high. 0 stretched, 1 arched, 2 between. .frames(3).smooth(). Pivot 8,6,8.', 3, build)


# ------------------------------------------------------------------ formless: the tiny door

@model
def door_small():
    def build(m, f):
        ajar, near = (14, 38, 66)[f], (.2, .75, 1)[f]
        w, h = 5.0, 11.0
        pts = [(-w, 0, 0), (-w, h, 0)] + [(-w * math.cos(a), h + w * .95 * math.sin(a), 0) for a in np.linspace(0, math.pi, 8)][1:-1] + [(w, h, 0), (w, 0, 0)]
        m.arch('frame', pts, 1.5, 2.2, 'pale')
        m.brick('sill', (-w - 1.2, -1.0, -1.5), (w + 1.2, 0, 1.5), 'pale')
        for i, y in enumerate((2.6, 6.4, 10.2, 13.6)):                                    # the night behind it: strips, as broad as the arch leaves
            half = w - .4 if y < h else math.sqrt(max(0, 1 - ((y + 1 - h) / (w * .95)) ** 2)) * w - .2
            m.panel(f'night{i}', (0, y - .7, .6), (0, 1, 0), (0, 0, -1), max(1.5, half * 2), 3.8, 'night', 'night')
        for i, (x, y, s) in enumerate(((-2.6, 10.6, .5), (1.8, 12.4, .4), (2.9, 3.0, .45), (-1.4, 2.2, .35), (.6, 9.8, .35))):
            m.panel(f'star{i}', (x, y, .45), (0, 1, 0), (0, 0, -1), s, s, 'light_voice')
        m.panel('eye', (-.9 - .6 * near, 9.0, .5 - .8 * near), (0, 1, 0), (0, 0, -1), 3.4 + 1.6 * near, 3.4 + 1.6 * near, '@eye_small')
        with m.turned(place((w - .7, 0, -.6), y=-ajar)):                                  # its leaf, hung on its right: it opens to the front
            leaf = 2 * w - 1.4
            m.panel('leaf', (-leaf / 2, h / 2 + .8, 0), (0, 1, 0), (0, 0, -1), leaf, h + 1.6, '@door_night', ('@door_night', 1, 0, 0, 1), .7, 'indigo')
            for i, (k, y) in enumerate(((.88, 1.0), (.66, 2.0), (.36, 2.8))):                 # its round top, in steps
                m.panel(f'leaf_top{i}', (-leaf / 2, h + 1.2 + y, 0), (0, 1, 0), (0, 0, -1), leaf * k, 1.0, 'indigo', 'indigo', .7, 'lilac')
            ball(m, 'knob', (-leaf + 1.1, h * .52, -.7), .7, 'gold', 6, 3)
            m.panel('light', (-leaf - .05, h / 2 + .8, .1), (0, 1, 0), (-1, 0, 0), .8, h + 1.4, 'light_lilac')
        for i in range(7):
            a = math.pi * i / 6
            d = V((-math.cos(a), math.sin(a), 0))
            m.slab(f'ray{i}', V((0, h, 0)) + d * V((w + 2.0, w * .95 + 2.0, 0)), V((0, h, 0)) + d * V((w + 3.4 + i % 2, w * .95 + 3.4 + i % 2, 0)), .5, .4, (0, 0, -1), 'pale')
    return frames('The Door: a tiny door, and something that looks out. 19 units high, 13 wide. 0 a crack, 1 ajar, 2 half open. .frames(3).smooth()', 3, build)


# ------------------------------------------------------------------ the black book

@model
def book_black():
    def build(m, f):
        open_ = (0, .3, .62, .88, 1)[f]
        a = math.radians(86 * open_)                                                      # each cover from the middle
        for s in (-1, 1):
            with m.turned(place((s * .55 * open_, 0, .4), y=s * (90 - math.degrees(a)))):
                m.panel(f'cover{s}', (s * 5.2, 0, .45), (0, 1, 0), (0, 0, 1), 10.6, 14.6, '@book_cover' if s < 0 else ('@book_cover', 1, 0, 0, 1), None, .5, 'black')
                m.panel(f'inner{s}', (s * 5.2, 0, .18), (0, 1, 0), (0, 0, -1), 10.4, 14.4, 'wax')
                m.brick(f'block{s}', (0 if s > 0 else -9.8, -6.7, -.95), (9.8 if s > 0 else 0, 6.7, .15), 'paper_edge', {'north': ('@black_page', 0, 0, 1, 1) if s > 0 else ('@black_page', 1, 0, 0, 1)}, ('south',))
        m.slab('spine', (0, 7.3, 1.0), (0, -7.3, 1.0), 1.6, .7, (0, 0, -1), 'black', 'wax')
        for i, (t, up) in enumerate(((.03, 0), (.58, .0), (.97, 0))):                      # a few leaves on their way over
            q = math.radians(-78 * open_ + 156 * open_ * t)
            tip = V((math.sin(q) * 9.4, 0, -math.cos(q) * 9.4 + .2))
            m.blade(f'leaf{i}', (0, 0, -.6), tip, 13.0, unit(np.cross((0, 1, 0), tip)), 'paper', bend=1.1 * open_, parts=3)
        s = 2.6 * open_ + .02
        m.panel('eye', (0, .5, -1.6 - 1.3 * open_), (0, 1, 0), (0, 0, -1), s * 1.6, s * 1.6, '@eye_red', '@eye_red')
    return frames('a black book standing in the air, its pages to the front: 14.6 units high, 21 wide when open. 0 shut (its fore edge to the front) to 4 wide open, an eye in the fold. .frames(5).smooth(). Pivot 8,0,8 = its middle.', 5, build)
