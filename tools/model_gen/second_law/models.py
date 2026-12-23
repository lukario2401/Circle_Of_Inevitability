"""The box models of keys 1 to 3 of the Second Law pathway (kit.py says how one is made, textures.py draws the pictures).

    python3 tools/model_gen/second_law/build_models.py src/main/resources/assets/circle_of_inevitability
    python3 tools/model_gen/second_law/look.py                            a look at all of them without the game

To add one: a function under @model, named as the model; SecondLawFx has a constant for each. Every pivot is (8, 0, 8) unless
its credit says otherwise. "On a body" means in a player's own measure: 16 to the block, feet at 0, scale .9375 of the game's.
"""
import math

import numpy as np

from kit import Sculpt, ball, blister, card, facing, lathe, lid, model, on_ground, place, puff
import textures
from textures import SIGNS

TAU = math.tau


def polar(deg, r, y=0.0):
    """0 = front, 90 = right."""
    a = math.radians(deg)
    return np.array([r * math.sin(a), y, -r * math.cos(a)])


# ------------------------------------------------------------------ the disease on a body

# place, which way it stands, radius
ON_A_PERSON = [((2.0, 19.2, -2.2), (.15, .1, -1), 2.0), ((-1.6, 15.6, -2.2), (-.1, 0, -1), 1.5), ((.2, 17.9, -2.2), (0, 0, -1), .8), ((2.5, 13.2, -2.2), (.2, -.1, -1), 1.1),
               ((-2.9, 20.6, -2.2), (-.2, .3, -1), 1.0), ((-1.9, 19.0, 2.2), (-.1, .1, 1), 2.3), ((1.7, 14.8, 2.2), (.1, 0, 1), 1.5), ((1.6, 20.9, 2.2), (.1, .3, 1), 1.0),
               ((-.6, 12.4, 2.2), (0, 0, 1), .9), ((-5.9, 22.9, -.2), (-.35, 1, 0), 1.8), ((6.6, 22.8, .4), (.5, 1, 0), 1.1), ((7.7, 18.2, -.3), (1, .1, 0), 1.4)]
# on a body one block wide and one high (the effect stretches it): most on the back, some down its sides
ON_A_BEAST = [((1.6, 15.4, -3.4), (.1, 1, 0), 1.9), ((-2.4, 15.2, 1.8), (-.2, 1, 0), 2.4), ((2.6, 15.2, 4.8), (.2, 1, .1), 1.4), ((-.4, 15.6, -6.6), (0, 1, 0), 1.1), ((-1.0, 15.4, 6.8), (0, 1, .1), 1.2),
              ((6.4, 12.4, -2.2), (1, .3, 0), 1.7), ((6.5, 10.6, 3.6), (1, 0, 0), 1.2), ((-6.4, 12.0, -4.4), (-1, .2, 0), 1.3), ((-6.5, 10.8, 1.6), (-1, 0, 0), 1.9), ((-6.3, 13.2, 5.6), (-1, .4, 0), 1.0)]
SWELL = (.45, 1.0, 1.65, .16)


def sores_on(spots, credit):
    frames, hints = [], {}
    for f, swell in enumerate(SWELL):
        m = Sculpt(credit, hints)
        for i, (c, n, r) in enumerate(spots):
            k = swell * (1 + .16 * math.sin(i * 2.3)) if f < 3 else swell
            blister(m, f's{i}', c, n, r * (.8 if f == 0 else 1.12 if f == 2 else 1.2 if f == 3 else 1), k, seed=i)
        frames.append(m)
    return frames


@model
def sores():
    return sores_on(ON_A_PERSON, 'twelve blisters on a person\'s body: 0 rising, 1 full, 2 about to burst, 3 burst and flat (.frames(4).smooth()). On a body.')


@model
def sores_beast():
    return sores_on(ON_A_BEAST, 'the same on a beast: a body 1 block wide and 1 high, stretch it to the creature. .frames(4).smooth()')


@model
def sore_big():
    """The one that Open an Ulcer opens: on the collar bone, as big as a fist."""
    frames, hints = [], {}
    for f, swell in enumerate((.3, 1.0, 1.5, .1)):
        m = Sculpt('one big sore with small ones round it, on a skin that faces up: 0 to 2 it swells, 3 it is spent (.frames(4).smooth()), 1 block wide.', hints)
        blister(m, 'big', (0, 0, 0), (0, 1, 0), 5.2 * (.7, 1, 1.15, 1.3)[f], swell, segs=12)
        for i in range(6):
            blister(m, f's{i}', polar(i * 60 + 12 * (i % 2), 6.4 + .8 * (i % 2)), (polar(i * 60, .35) + (0, 1, 0)), 1.5 + .5 * (i % 3) * .6, min(1.2, swell + .1), segs=6, seed=i + 1)
        frames.append(m)
    return frames


@model
def spore_ring():
    """A low wave rolling outward."""
    frames, hints = [], {}
    rnd = np.random.RandomState(7).rand(24, 3)
    for f in range(4):
        m = Sculpt('a low rolling wave of spores, 1 block from its middle to its crest, .35 high; frames 0 to 3 roll it over once (.frames(4).smooth()). '
                   '.seeThrough(). Grow it by scale.', hints)
        for i in range(24):
            r = 2.5 + 1.2 * rnd[i, 0] if i % 2 else 1.8 + .8 * rnd[i, 0]
            a = i * 15
            with m.turned(place(polar(a, 13.4 + 1.6 * (rnd[i, 1] - .3), r * .72), y=-a)):
                with m.turned(place((0, 0, 0), x=-32 * f)):
                    ball(m, f'w{i}', (0, 0, 0), r, '@spore', 7, 4, .15, i)
        frames.append(m)
    return frames


@model
def aura():
    m = Sculpt('the edge of a sick place: mould on the floor out to a ragged rim 1 block from its middle, small blisters on it and a breath of haze standing over it. '
               '.seeThrough(). Its radius is its scale.')
    on_ground(m, 'floor', 'aura_edge', 32.4, .14)
    rnd = np.random.RandomState(3)
    for i in range(20):
        a = i * 18 + rnd.rand() * 9
        blister(m, f'b{i}', polar(a, 15.1 - rnd.rand() * 1.1, .1), (0, 1, 0), .38 + rnd.rand() * .34, 1.1, segs=6, seed=i)
    n = 24
    ring = lambda y: [np.array([-15.6 * math.sin(TAU * i / n), y, -15.6 * math.cos(TAU * i / n)]) for i in range(n)]
    wide = lambda r, c: ('@haze', c % 3 / 3, 0, c % 3 / 3 + 1 / 3, 1)
    m.skin('haze', [ring(4.4), ring(.1)], wide, back=wide, lap=1.0)
    return m


@model
def cloud():
    m = Sculpt('a puff of spores, 1 block wide. Pivot 8,8,8. .seeThrough()')
    puff(m, 'p', (0, 8, 0), 6.4, 3, 6)
    return m


@model
def cloud_dark():
    m = Sculpt('the same in blue-black. Pivot 8,8,8. .seeThrough()')
    puff(m, 'p', (0, 8, 0), 6.4, 5, 6, '@smoke_dark')
    return m


@model
def mote():
    """What the Strain looks like if you could see one."""
    m = Sculpt('one germ, half a block wide with its spikes. Pivot 8,8,8.')
    c = np.array([0, 8, 0.])
    ball(m, 'body', c, 2.5, 'green', 8, 4, .08)
    k = 0
    for y in (-.8, 0, .8):
        ring = 4 if y else 6
        for i in range(ring):
            a = TAU * (i + (.5 if y > 0 else 0)) / ring
            d = np.array([math.cos(a) * math.sqrt(1 - y * y), y, math.sin(a) * math.sqrt(1 - y * y)])
            m.slab(f'k{k}', c + d * 3.6, c + d * 2.2, .5, .5, (0, 0, -1) if abs(d[2]) < .7 else (1, 0, 0), 'green_dark')
            m.panel(f'tip{k}', c + d * 3.8, (0, 1, 0) if abs(d[1]) < .7 else (1, 0, 0), d, 1.0, 1.0, 'green', 'green', 1.0, 'green')
            k += 1
    return m


def fly(m, name, c, yaw, flap, k=1.0):
    with m.turned(place(c, y=yaw, size=k)):
        ball(m, name + '_end', (0, 0, .9), .75, 'fly_body', 6, 3, tall=.85)
        ball(m, name + '_mid', (0, .08, -.25), .6, 'fly_body', 6, 3)
        ball(m, name + '_head', (0, 0, -1.05), .48, 'eye_red', 6, 3)
        for s in (-1, 1):
            up = np.array([s * 1.0, .75 if flap else -.05, .75])
            m.panel(f'{name}_wing{s}', (s * 1.0, .55 + (.55 if flap else -.05), .75), up, np.cross(up, (0.0, 0, 1)) * s, 1.3, 2.5, '@fly_wing', '@fly_wing')


@model
def flies():
    frames = []
    hints = {}
    for f in range(2):
        m = Sculpt('four fat flies going round, 1 block across; frame 1 has the wings up (.frames(2)): give it a .spin(). Pivot 8,8,8.', hints)
        for i, (a, r, y, k) in enumerate(((10, 7, 9.5, 1.0), (118, 5.4, 12.4, .85), (205, 7.6, 6.2, 1.1), (300, 6.2, 8.6, .9))):
            fly(m, f'f{i}', polar(a, r, y), 180 - a + 90, (f + i) % 2, k)
        frames.append(m)
    return frames


@model
def splash():
    """Milk thrown over the sick: a low wave that stands up into a crown."""
    frames, hints = [], {}
    for f, (up, wide) in enumerate(((.25, .55), (1.0, .85), (.7, 1.05), (.12, 1.2))):
        m = Sculpt('a crown of milk round a body, 1 block across: 0 it lands, 1 it stands up, 2 it opens, 3 it is down (.frames(4).smooth()).', hints)
        n = 16
        rows = []
        for r, y in ((1.0, 1.0), (.94, .62), (.84, .25), (.88, 0)):
            rows.append([np.array([-7.4 * wide * r * math.sin(TAU * i / n), y * up * (7 if i % 2 == 0 or y < 1 else 3.6) + .1, -7.4 * wide * r * math.cos(TAU * i / n)]) for i in range(n)])
        m.skin('crown', rows, 'milk', back='milk', lap=1.06)
        for i in range(0, n, 2):
            a = i * 360 / n
            ball(m, f'd{i}', polar(-a, 7.5 * wide * (1 + .06 * f), up * 7.4 + .5 + f * .9), .75 - .08 * (i % 3), 'milk', 6, 3)
        frames.append(m)
    return frames


@model
def vial():
    """A sample, taken."""
    m = Sculpt('a glass vial with something green in it, half a block tall, corked and labelled. Pivot 8,8,8. .seeThrough()')
    lathe(m, 'in', [(1.0, 8.6), (1.55, 8.4), (1.55, 5.2), (1.0, 4.6), (.1, 4.5)], 'slime', 8)
    m.panel('in_top', (0, 8.6, 0), (0, 0, -1), (0, 1, 0), 2.2, 2.2, 'green')
    lathe(m, 'glass', [(1.2, 12.0), (1.2, 10.8), (2.0, 10.0), (2.0, 4.9), (1.4, 4.1), (.1, 4.0)], 'glass', 8)
    lathe(m, 'rim', [(1.5, 12.3), (1.5, 11.7)], 'brass', 8)
    lathe(m, 'cork', [(.1, 14.0), (1.25, 13.9), (1.05, 12.0)], 'cork', 8)
    card(m, 'label', (0, 7.2, -2.0), 2.6, 2.2, 'paper', thick=.15)
    m.panel('mark', (0, 7.2, -2.12), (0, 1, 0), (0, 0, -1), 1.2, 1.2, 'red_ink')
    ball(m, 'g', (.3, 7.4, .2), .6, 'green', 6, 3)
    return m


# ------------------------------------------------------------------ key 1: Patient

@model
def glob():
    """What a Patient spits: it wobbles, and it trails a string."""
    frames, hints = [], {}
    for f in range(2):
        s = 1 if f else -1
        m = Sculpt('a gob of spit flying upward (its top is its front), 2.3 blocks long with the string behind it; two wobbles (.frames(2).smooth()). Pivot 8,0,8 = its middle. .seeThrough()', hints)
        rows = [(.1, 4.6 + .4 * s), (2.3, 3.8), (3.5 - .3 * s, 1.6), (3.6 + .3 * s, -.6), (2.5, -3.0), (1.3, -5.0), (.75, -7.0)]
        rnd = np.random.RandomState(4).rand(9, 9)
        lathe(m, 'gob', rows, 'slime', 8, dent=lambda i, q: 1 - .16 * rnd[i, q])
        lathe(m, 'core', [(.1, 3.0), (1.9, 1.9), (2.1, -.4), (1.2, -2.4), (.1, -3.6)], 'green', 6)
        for i, (x, y, z, r) in enumerate(((3.0, 1.2, -1.4, 1.0), (-2.4, -.8, -2.2, 1.2), (.6, .4, 3.2, 1.1), (-2.6, 2.0, 1.6, .8))):
            ball(m, f'b{i}', (x + .3 * s, y, z), r, 'slime', 6, 3)
        pts = [(math.sin(i * 1.1 + f * 1.6) * .22 * i, -6.4 - i * 3.5, math.cos(i * .9 + f * 1.6) * .18 * i) for i in range(7)]
        m.thread('string', pts, lambda t: .8 - .55 * t, 'slime')
        for i, (k, r) in enumerate(((2, .95), (4, .7), (6, .8))):
            ball(m, f'drop{i}', pts[k], r, 'slime', 6, 3, tall=1.4)
        frames.append(m)
    return frames


@model
def splat():
    m = Sculpt('a gob burst on something flat, 1.2 blocks across, facing up: pitch it to stick it on a wall or a body. .seeThrough()')
    on_ground(m, 'flat', 'splat', 19.5, .1)
    for i, (a, d, r) in enumerate(((0, 0, 3.0), (70, 2.9, 1.7), (190, 2.7, 1.9), (300, 3.0, 1.5))):
        c = polar(a, d)
        ball(m, f'l{i}', (c[0], .1, c[2]), r, 'slime', 8, 4, .1, i, tall=.5)
    return m


@model
def coat():
    """The film on a hand and what it holds; as many drops hang from it as it has blows left."""
    frames = []
    for left in range(6):
        m = Sculpt('a wet film round something held out to the front, 1 block long, with a drop hanging from it for each blow left (.frames(6), frame(hits)). Pivot 8,8,8 = the fist. .seeThrough()')
        m.flip = True
        rnd = np.random.RandomState(6).rand(12, 8)
        rows = [(.1, 13.4), (1.0, 12.4), (1.35, 9), (1.3, 5.4), (1.7, 3.4), (2.3, 1.6), (2.5, -.6), (1.7, -2.2)]
        with m.turned(place((0, 8, 0), x=-90)):
            lathe(m, 'film', rows, 'slime', 8, dent=lambda i, s: 1 - .3 * rnd[i, s])
            for i in range(5):
                ball(m, f'l{i}', polar(i * 80, 1.4 + .3 * (i % 2), 11.5 - i * 2.6), .8, 'slime', 6, 3)
        for i in range(left):
            z, long = -10.6 + i * 2.7, 1.8 + (i * 7 % 5) * .55
            m.slab(f't{i}', (0, 7, z), (0, 7 - long, z), .34, .34, (0, 0, -1), 'slime')
            ball(m, f'd{i}', (0, 6.6 - long, z), .85, 'green', 6, 4, tall=1.35)
        frames.append(m)
    return frames


@model
def taint():
    m = Sculpt('a stain creeping over something, 1 block across, bubbling. .seeThrough()')
    on_ground(m, 'flat', 'stain', 17, .1)
    for i, (a, d, r) in enumerate(((20, 1.2, 1.7), (130, 3.6, 1.2), (215, 3.0, 1.45), (290, 4.6, .9), (75, 4.8, .8), (340, 5.0, .7))):
        blister(m, f'b{i}', polar(a, d, .1), (0, 1, 0), r, 1.15, seed=i)
    return m


@model
def bed():
    """An iron sickbed, low, so that whoever lies on the ground lies in it."""
    m = Sculpt('a narrow iron sickbed 2.2 blocks long, its head to the back (+Z), with a stained blanket over whoever lies in it and a chart at its foot. Pivot 8,0,8 = its middle, on the ground; '
               'its legs go on 6 below that for a sleeper who lies higher.')
    post = lambda n, x, z, top: (m.slab(n, (x, top, z), (x, -6, z), .9, .9, (0, 0, -1), 'iron'), ball(m, n + '_knob', (x, top + .5, z), .85, 'brass', 6, 4))
    for s in (-1, 1):
        post(f'head{s}', s * 7.4, 17.4, 11.6)
        post(f'foot{s}', s * 7.4, -17.4, 7.6)
        m.slab(f'rail{s}', (s * 7.4, 1.6, 17), (s * 7.4, 1.6, -17), 1.0, 1.3, (1, 0, 0), 'iron')
    for z, top, low in ((17.4, 10.4, 3.2), (-17.4, 6.4, 2.4)):
        for y in (top, low):
            m.slab(f'bar{z}{y}', (-7.4, y, z), (7.4, y, z), .8, .8, (0, 0, -1), 'iron')
        for i in range(5):
            x = -4.8 + i * 2.4
            m.slab(f'rod{z}{i}', (x, top, z), (x, low, z), .5, .5, (0, 0, -1), 'iron')
    # what lies on it
    m.panel('sheet', (0, .5, 0), (0, 0, 1), (0, 1, 0), 14.2, 33.6, 'canvas', None, 1.6, 'canvas')
    rows = [[np.array([x, 1.1 + .9 * (1 - (x / 6.2) ** 4) * (1 - ((z - 12.6) / 3.6) ** 4), z]) for x in np.linspace(6.2, -6.2, 6)] for z in np.linspace(9, 16.2, 5)]
    m.skin('pillow', rows[::-1], 'pillow', closed=False, flip=False)
    m.slab('pillow_side', (6.2, 1.2, 9), (-6.2, 1.2, 9), 1.0, .4, (0, 0, -1), 'pillow')
    # the blanket, over a body, hanging a little over the rails
    zs, xs = np.linspace(7.6, -16.6, 11), np.linspace(8.1, -8.1, 11)
    def over(x, z):
        body = 3.0 if z > -4 else 2.6
        lump = body * math.exp(-((abs(x) / 4.6) ** 4)) + (.5 * math.cos(x * 1.9 + z * .7) + .25 * math.sin(z * 1.3 + x)) * .55
        if z < -13.5:
            lump += 1.4 * math.exp(-((abs(x) - 1.6) / 1.4) ** 2)                 # toes
        return max(1.9, 1.9 + lump) if abs(x) < 7.4 else .2 - .3 * math.sin(z * .9)
    m.skin('blanket', [[np.array([x, over(x, z), z]) for x in xs] for z in zs], '@blanket_top', closed=False, back='blanket')
    m.slab('blanket_fold', (6.8, 3.6, 7.9), (-6.8, 3.6, 7.9), 1.6, .7, (0, 1, -.2), 'canvas')
    m.slab('blanket_foot', (7, 1.8, -16.8), (-7, 1.8, -16.8), 2.6, .4, (0, 0, -1), 'blanket')
    with m.turned(place((0, 4.0, -18.3), x=-8)):
        card(m, 'chart', (0, 0, 0), 5.0, 6.6, 'sheet_filed', 'paper', .4)
        m.panel('clip', (0, 3.2, -.35), (0, 1, 0), (0, 0, -1), 1.8, .8, 'iron', None, .4, 'iron')
    return m


# ------------------------------------------------------------------ the symptoms

@model
def heat():
    m = Sculpt('hot air wavering over a head, 1 block wide. .unshaded().seeThrough()')
    m.sheet('a', (0, 7, 0), 13, 13, 'heat', rot=('y', 45.0))
    m.sheet('b', (0, 7, 0), 13, 13, 'heat', rot=('y', -45.0))
    return m


@model
def cheeks():
    m = Sculpt('two hot cheeks and a brow, worn on the head: 0 is the top of a person\'s head. .seeThrough()')
    for s in (-1, 1):
        m.panel(f'c{s}', (s * 2.3, -5.4, -4.55), (0, 1, 0), (0, 0, -1), 3.0, 2.8, '@flush')
        m.panel(f'side{s}', (s * 4.55, -4.4, -1), (0, 1, 0), (s, 0, 0), 5, 4.4, '@flush')
    m.panel('brow', (0, -1.6, -4.55), (0, 1, 0), (0, 0, -1), 6.4, 2.6, '@flush')
    return m


@model
def drips():
    """Runs down a body: sweat, tar. Colourless."""
    frames, hints = [], {}
    runs = [(-20, 4.2, 20, 7), (24, 4.0, 17, 9), (75, 7.6, 21, 8), (128, 4.0, 19.6, 10), (175, 3.4, 21.6, 7), (214, 4.2, 18, 9), (282, 7.6, 20.5, 9), (340, 3.6, 14, 6)]
    for f in range(3):
        t = (.12, .6, 1.0)[f]
        m = Sculpt('eight drops running down a person, each with its trail: 0 at the top, 2 all the way (.frames(3).smooth()). White: tint it. .seeThrough(). On a body.', hints)
        for i, (a, r, y, long) in enumerate(runs):
            p = polar(a, r)
            p[2] = math.copysign(min(abs(p[2]), 2.6), p[2])
            q = p + (0, y - long * t, 0)
            m.slab(f'run{i}', p + (0, y, 0), q, .55, .3, (p[0], 0, p[2]), 'wet')
            ball(m, f'd{i}', q, .8, 'wet', 6, 4, tall=1.35)
        frames.append(m)
    return frames


@model
def dots():
    out = []
    for n in range(1, 4):
        m = Sculpt('three dots of someone who cannot be bothered to finish (.frames(3): one, two, three of them), 1 block wide. Pivot 8,8,8.')
        m.flip = True
        for i in range(n):
            ball(m, f'd{i}', ((1 - i) * 4.8, 8, 0), 1.75, 'bone', 8, 5)
        out.append(m)
    return out


@model
def folds():
    """Swollen flesh round the waist, a chin, two cheeks."""
    frames, hints = [], {}
    for f, swell in enumerate((.35, .8, 1.15)):
        m = Sculpt('rolls of swollen flesh round a person: 0 flat, 2 huge (.frames(3).smooth()). On a body.', hints)
        for i, (a, y, r, d) in enumerate(((0, 14.4, 4.0, 1.6), (62, 14.0, 3.4, 3.2), (-62, 14.0, 3.4, 3.2), (118, 14.4, 3.2, 3.2), (-118, 14.4, 3.2, 3.2), (180, 14.6, 3.8, 1.6),
                                          (28, 18.6, 2.6, 2.4), (-28, 18.6, 2.6, 2.4), (150, 19, 2.5, 2.4), (-150, 19, 2.5, 2.4))):
            blister(m, f'f{i}', polar(a, d, y), polar(a, 1), r, swell * .8, 'fold', seed=i)
        frames.append(m)
    return frames


def hand(m, close, look='skin_sick', nail='green_dark', k=1.0):
    """Reaching up, its palm to the front. close 0..1."""
    m.panel('palm', (0, 3.4 * k, 0), (0, 1, 0), (0, 0, -1), 5.2 * k, 5 * k, look, look, 1.7 * k, look)
    m.slab('wrist', (0, 1.2 * k, .1), (0, -3 * k, .3), 2.9 * k, 1.6 * k, (0, 0, -1), look)
    for i in range(5):
        thumb = i == 4
        p = np.array([(-3.0, 3.2, 0.)[j] for j in range(3)]) if thumb else np.array([1.95 - i * 1.3, 5.7 + (.3 if i in (1, 2) else 0), 0])
        aim = np.array([-.75, .65, 0]) if thumb else np.array([(1.5 - i) * .13, 1, 0])
        for j, long in enumerate((2.6, 2.1, 1.5) if not thumb else (2.2, 1.7)):
            bend = math.radians((8 + 62 * close) * (j + .4))
            d = aim / np.linalg.norm(aim) * math.cos(bend) + np.array([.25 * close if thumb else 0, 0, -1]) * math.sin(bend)
            q = p + d * long
            m.slab(f'f{i}_{j}', q * k, p * k, (1.1 - .1 * j) * k, (1.1 - .1 * j) * k, (0, 0, -1), nail if j == (1 if thumb else 2) else look, ext=.12 * k)
            p = q


@model
def grab():
    frames, hints = [], {}
    for close in (0, .5, 1.0):
        m = Sculpt('a sick hand that closes on a coin, its palm to the front: 0 open, 2 a fist (.frames(3).smooth()), 1 block tall. Pivot 8,3,8.', hints)
        with m.turned(place((0, 3, 0))):
            hand(m, close)
            with m.turned(facing((0, 7.4 - 1.2 * close, -3.2 + .6 * close), (0, 0, -1), 22)):          # what it closes on: a coin
                lathe(m, 'coin', [(.1, .45), (1.5, .45), (1.7, .3), (2.2, .45), (2.2, -.4), (.1, -.4)], 'brass', 10)
        frames.append(m)
    return frames


@model
def tumour():
    frames, hints = [], {}
    for f, k in enumerate((.72, 1.0, 1.3)):
        m = Sculpt('a growth with veins on it, standing on a skin that faces up, 1 block wide at frame 1; 0 small, 2 about to burst (.frames(3).smooth()).', hints)
        blister(m, 'a', (0, 0, 0), (0, 1, 0), 5.0 * k, 1.05, 'fold', 10)
        for i in range(7):
            a = i * 51.4
            n = polar(a, .8) + (0, .9 - .3 * (i % 2), 0)
            blister(m, f'b{i}', polar(a, 3.6 * k, (3.0 - 1.4 * (i % 2)) * k), n, (1.9 - .3 * (i % 3)) * k, 1.1, 'blister' if i % 3 == 0 else 'fold', 6, i)
        m.panel('v', (0, 5.1 * k, 0), (0, 0, -1), (0, 1, 0), 6 * k, 6 * k, '@veins')
        frames.append(m)
    return frames


@model
def vessels():
    m = Sculpt('vessels standing out on a chest and a back. .seeThrough(). On a body.')
    for s in (-1, 1):
        m.panel(f'v{s}', (.6 * s, 17.2, s * 2.75), (.3, 1, 0), (0, 0, s), 9.4, 9.4, '@veins')
    m.panel('arm', (7.75, 18.4, 0), (0, 1, .2), (1, 0, 0), 5.4, 5.4, '@veins')
    m.panel('arm2', (-7.75, 16.4, 0), (0, 1, -.4), (-1, 0, 0), 5.4, 5.4, '@veins')
    return m


@model
def hourglass():
    m = Sculpt('an hourglass whose sand is green and nearly gone, 1 block tall. Pivot 8,8,8. .seeThrough()')
    for y in (.9, 14.1):
        lathe(m, f'disc{y}', [(.1, y + .75), (4.3, y + .7), (4.5, y - .6), (.1, y - .7)], 'wood_dark', 8)
        lathe(m, f'rim{y}', [(4.75, y + .3), (4.75, y - .3)], 'brass', 8, back='brass')
    for i in range(3):
        p = polar(i * 120 + 30, 3.9)
        m.slab(f'post{i}', p + (0, 13.5, 0), p + (0, 1.5, 0), .55, .55, (0, 0, -1), 'brass')
    lathe(m, 'top', [(.3, 9.6), (1.0, 9.3), (.35, 7.7)], 'green', 8)
    lathe(m, 'heap', [(.1, 5.4), (1.6, 3.6), (2.9, 2.1), (2.9, 1.6)], 'green', 8)
    m.slab('fall', (0, 7.8, 0), (0, 5, 0), .3, .3, (0, 0, -1), 'green')
    lathe(m, 'glass', [(3.1, 13.4), (3.3, 11.6), (2.0, 9.3), (.6, 7.5), (2.0, 5.7), (3.3, 3.4), (3.1, 1.6)], 'glass', 8)
    return m


@model
def flower():
    """It grows old while you look."""
    frames, hints = [], {}
    for f in range(4):
        t = f / 3
        m = Sculpt('a flower that droops and lets its petals go: 0 upright, 3 dead (.frames(4).smooth()), 1 block tall.', hints)
        pts, a, p = [], 0.0, np.array([0, 0, 0.])
        for i in range(8):
            pts.append(p.copy())
            a = math.radians(4 + (t * 148) * max(0, (i - 2) / 5) ** 1.2)
            p = p + np.array([math.sin(a), math.cos(a), 0]) * 1.65
        m.thread('stem', pts, .5, 'green_dark')
        for s, i in ((-1, 2), (1, 3)):
            q = pts[i]
            m.panel(f'leaf{s}', q + (s * 1.5, .5 - 1.6 * t, 0), (s, .5 - 1.5 * t, 0), (0, .4, -1), 1.5, 3.2, 'green_dark', 'leaf_dead')
        head = pts[-1]
        ahead = np.array([math.sin(a), math.cos(a), 0])
        ball(m, 'heart', head, 1.35, 'leaf_dead', 6, 4)
        side = np.array([0, 0, 1.])
        other = np.cross(ahead, side)
        for i in range(7):
            w = TAU * i / 7
            out = side * math.cos(w) + other * math.sin(w)
            gone = np.clip(t * 3 - .5 - (i * 3 % 7) * .28, 0, 1) if i != 1 else 0
            c = head + out * (2.4 - .5 * t) + ahead * (.5 + .6 * t)
            fall = np.array([c[0] + .9 * math.sin(i * 2), .15 + .06 * i, c[2] * 1.5])
            c = c * (1 - gone) + fall * gone
            n = unit_mix(ahead, (0, 1, 0), gone)
            m.panel(f'p{i}', c, out + ahead * .5 * t, n, 1.7 - .4 * t, 3.0 - .6 * t, 'bone' if i % 2 else 'pillow', 'bone')
        frames.append(m)
    return frames


def unit_mix(a, b, t):
    v = np.array(a, float) * (1 - t) + np.array(b, float) * t
    return v / max(1e-6, np.linalg.norm(v))


@model
def eye():
    frames, hints = [], {}
    for f, shut in enumerate((0, 27)):
        m = Sculpt('an eye that cannot close, 1 block wide, looking to the front; frame 1 its lids try to (.frames(2).smooth()). Pivot 8,8,8.', hints)
        c = np.array([0, 8, 0.])
        with m.turned(place(c, x=-90)):                                # what is up in it looks to the front
            rows = [(math.sin(math.radians(a)) * 4.7, math.cos(math.radians(a)) * 4.7 + (.35 if a < 40 else 0)) for a in (15, 32, 55, 82, 112, 142)]
            lathe(m, 'ball', rows, '@eyeball', 12)
            lid(m, 'pupil', (0, rows[0][1], 0), rows[0][0], 'black', segs=12)
            lid(m, 'behind', (0, rows[-1][1], 0), rows[-1][0], 'eye_red', (0, -1, 0), 12)
        for s in (-1, 1):
            rows = []
            for k in range(3):                                         # a lid: a strip of a wider ball
                up = math.radians(106 - shut - k * 25)
                rows.append([c + np.array([5.35 * math.cos(up) * math.sin(w), s * 5.35 * math.sin(up), -5.35 * math.cos(up) * math.cos(w)]) if up < 1.57 else
                             c + np.array([5.35 * -math.cos(up) * math.sin(w), s * 5.35 * math.sin(up), -5.35 * math.cos(up)]) for w in np.linspace(1.45, -1.45, 9)])
            m.skin('lid_up' if s > 0 else 'lid_low', rows if s > 0 else rows[::-1], 'bruise', closed=False, back='bruise')
        for i in range(5):
            w, up = -.9 + i * .45, math.radians(56 - shut)
            p = c + np.array([5.4 * math.cos(up) * math.sin(w), 5.4 * math.sin(up), -5.4 * math.cos(up) * math.cos(w)])
            m.slab(f'lash{i}', p + (w * 1.2, 1.5, -1.3), p, .4, .4, (0, 0, -1), 'ink')
        frames.append(m)
    return frames


@model
def pebbles():
    m = Sculpt('nine bits of the ground that do not weigh anything any more, 1 block across.')
    for i in range(9):
        p = polar(i * 40 + i * i * 7, 3.5 + (i * 5 % 4) * 1.3, 1 + (i * 3 % 5) * 1.6)
        with m.turned(place(p, x=i * 40, y=i * 65)):
            s = .8 + (i * 7 % 4) * .32
            m.panel(f'p{i}', (0, 0, 0), (0, 1, 0), (0, 0, -1), s, s, 'stone', 'stone', s, 'stone')
    return m


@model
def afterimage():
    frames, hints = [], {}
    for f, push in enumerate((0, 1, -1.3)):
        m = Sculpt('a person\'s shape cut across into slices that slip sideways: 0 whole, 1 and 2 slipped either way (.frames(3)). .unshaded().seeThrough(). On a body.', hints)
        parts = [(0, 6, 7.6, 3.8, 1), (6, 11.6, 7.6, 3.8, -1), (11.6, 17, 15, 3.8, 1), (17, 23, 15, 3.8, -1), (23, 30.6, 7.8, 7.8, 1)]
        for i, (y0, y1, w, d, s) in enumerate(parts):
            x = push * s * (2.0 + .9 * (i % 3))
            m.panel(f's{i}', (x, (y0 + y1) / 2, 0), (0, 1, 0), (0, 0, -1), w, y1 - y0 - .3, 'phantom', 'phantom', d, 'phantom')
        frames.append(m)
    return frames


@model
def lead_weights():
    m = Sculpt('two lead balls chained to a person\'s ankles. On a body.')
    for s in (-1, 1):
        x = s * 2.2
        lathe(m, f'cuff{s}', [(2.7, 3.2), (2.7, 1.7)], 'iron', 8, back='iron', cx=x)
        c = np.array([s * 6.4, 2.9, -4.4])
        ball(m, f'ball{s}', c, 3.0, 'lead', 10, 6)
        lathe(m, f'eye{s}', [(.9, 6.6), (.9, 5.6)], 'iron', 6, back='iron', cx=c[0], cz=c[2])
        a, b = np.array([s * 4.4, 2.2, -1.6]), c + (-s * .3, 3.2, .4)
        for i in range(3):
            p = a + (b - a) * (i + .5) / 3
            m.slab(f'link{s}{i}', p + (b - a) / 5.2, p - (b - a) / 5.2, 1.1 if i % 2 else .45, .45 if i % 2 else 1.1, (0, 1, 0), 'iron')
    return m


@model
def sun():
    m = Sculpt('a small, merciless sun, 1 block across, the same from every side. Pivot 8,8,8. .unshaded()')
    c = np.array([0, 8, 0.])
    ball(m, 'core', c, 3.4, 'gold', 8, 5)
    ways = [(0, 1, 0), (0, -1, 0)] + [(math.sin(a), 0, math.cos(a)) for a in np.arange(8) * TAU / 8] + [(math.sin(a) * .75, s * .75, math.cos(a) * .75) for s in (-1, 1) for a in (np.arange(4) + .5) * TAU / 4]
    for i, d in enumerate(ways):
        d = np.array(d) / np.linalg.norm(d)
        long = 8 if i % 2 == 0 else 6.6
        n = (0, 0, 1) if abs(d[2]) < .7 else (0, 1, 0)
        m.slab(f'r{i}', c + d * (long - 1.8), c + d * 3.9, 1.5, 1.5, n, 'gold')
        m.slab(f't{i}', c + d * long, c + d * (long - 1.9), .8, .8, n, 'gold')
    return m


@model
def bubble():
    m = Sculpt('the bubble at a sleeper\'s nose, 1 block wide. Pivot 8,8,8. .unshaded().seeThrough()')
    for a in (0.0, 45.0, -45.0):
        m.sheet(f'b{a}', (0, 8, 0), 15, 15, 'bubble', rot=('y', a))
    m.sheet('side', (0, 8, 0), 15, 15, 'bubble', 'ew')
    return m


@model
def gravestone():
    m = Sculpt('a leaning gravestone on a mound with a dead hand coming out before it, 1.2 blocks tall.')
    ball(m, 'mound', (0, -.4, -1), 7.2, 'wood_dark', 10, 6, .12, 2, tall=.34)
    with m.turned(place((0, .5, 3), x=8, z=-7)):
        m.panel('stone', (0, 6, 0), (0, 1, 0), (0, 0, -1), 8.4, 11, 'stone', 'stone', 2, 'stone')
        m.panel('stone_b', (0, 12.2, 0), (0, 1, 0), (0, 0, -1), 6.6, 1.5, 'stone', 'stone', 2, 'stone')
        m.panel('stone_c', (0, 13.4, 0), (0, 1, 0), (0, 0, -1), 4.0, 1.1, 'stone', 'stone', 2, 'stone')
        for i, (x, y, w, h) in enumerate(((0, 9.6, 1.0, 4.6), (0, 10.4, 3.4, 1.0), (0, 5.4, 4.6, .6), (.4, 4, 3.6, .6))):
            m.panel(f'cut{i}', (x, y, -1.05), (0, 1, 0), (0, 0, -1), w, h, 'ink')
    with m.turned(place((1.6, 2.2, -4), x=-14, z=16, size=.62)):
        hand(m, .3, 'bone', 'bone')
    return m


@model
def dice():
    m = Sculpt('two dice and both show one, whichever side you look at. 1 block across. Pivot 8,8,8.')
    for i, (c, turn_, s) in enumerate((((-3.2, 9.6, 0), dict(x=20, y=28, z=14), 5.0), ((3.4, 6.0, -1), dict(x=-25, y=-35, z=-20), 5.0))):
        with m.turned(place(c, **turn_)):
            m.panel(f'd{i}', (0, 0, 0), (0, 1, 0), (0, 0, -1), s, s, 'bone', 'bone', s, 'bone')
            for j, n in enumerate(((0, 0, -1), (0, 0, 1), (1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0))):
                up = (0, 1, 0) if n[1] == 0 else (0, 0, 1)
                m.panel(f'pip{i}{j}', np.array(n) * (s / 2 + .06), up, n, 1.5, 1.5, 'ink')
    return m


@model
def storm():
    m = Sculpt('a thundercloud no bigger than a chest, 1 block wide. Pivot 8,8,8. .seeThrough()')
    puff(m, 'c', (0, 9.6, 0), 5.6, 9, 6, '@smoke_dark')
    m.extrude('bolt', 'bolt', (0, 3.6, -1), 4.2, .8)
    m.extrude('bolt2', 'bolt', (-3.4, 4.8, 1.6), 2.6, .6)
    return m


def shifted(m, build):
    """extrude() counts from the corner like the older kit; here everything is round 0."""
    n = len(m.elements)
    build()
    for i in range(n, len(m.elements)):
        name, frm, to, faces, rot = m.elements[i]
        m.elements[i] = (name, [frm[0] + 8, frm[1], frm[2] + 8], [to[0] + 8, to[1], to[2] + 8], faces, rot)


_extrude = Sculpt.extrude


def extrude(self, *a, **kw):
    shifted(self, lambda: _extrude(self, *a, **kw))


Sculpt.extrude = extrude


@model
def vigour():
    m = Sculpt('strength on its way out of a body: a drop of gold with a tail; its top is its front. 1 block long.')
    lathe(m, 'g', [(.1, 5), (1.5, 4.2), (2.1, 2.6), (1.7, .6), (.9, -2.4), (.35, -6), (.05, -10)], 'gold', 8)
    lathe(m, 'halo', [(2.7, 4.2), (3.1, 2.4), (2.4, .2)], 'glass', 8)
    return m


def solid_sign(name, picture):
    size = 14.0

    def build():
        m = Sculpt(f'a solid sign: {picture.__doc__ or name} 1 block across. Pivot 8,8,8.')
        img = picture()
        wide = size * min(1, img.width / img.height)
        m.extrude('sign', name, (0, 8, 0), wide, 1.7)
        return m
    build.__name__ = 'sign_' + name
    model(build)


for _name, _picture in SIGNS.items():
    solid_sign(_name, _picture)


# ------------------------------------------------------------------ Rot

@model
def apple():
    out = []
    for f in range(4):
        m = Sculpt('an apple at the four stages of Rot: 0 spotted, 1 brown and sunken, 2 black and mouldy, 3 a dry shell fallen in on itself (.frames(4)). 1 block tall.')
        m.flip = True
        dent = [.03, .1, .22, .2][f]
        rnd = np.random.RandomState(20 + f).rand(12, 12)
        rows = [[(.5, 11.2), (2.6, 12.4), (5.0, 11.2), (6.1, 8.6), (5.7, 5.4), (4.2, 2.2), (2.2, .6), (.3, .9)],
                [(.5, 10.2), (2.6, 11.4), (5.0, 10.2), (6.2, 7.6), (5.9, 4.8), (4.6, 1.9), (2.4, .4), (.3, .7)],
                [(.5, 7.8), (2.4, 8.8), (4.6, 8.0), (5.6, 5.8), (5.7, 3.6), (4.8, 1.4), (2.6, .2), (.3, .3)],
                [(.6, 1.8), (2.6, 2.6), (4.6, 2.4), (5.8, 1.9), (6.4, 1.2), (6.6, .6), (4.8, .15), (.3, .1)]][f]
        lathe(m, 'skin', rows, f'@apple_{f}', 12, dent=lambda i, s: 1 - dent * rnd[i % 12, s], back='husk' if f == 3 else None)
        top = rows[0][1]
        lean = (0.6, 1.0, 1.8, 3.4)[f]
        m.thread('stem', [(0, top - .6, 0), (.3 * lean, top + 1.4, 0), (lean, top + 2.8 - .5 * f, -.3)], .7, 'wood_dark')
        if f < 2:
            m.panel('leaf', (lean + 1.7, top + 2.2 - f, -.3), (1, .3 - f, 0), (0, 1, -.4), 2.0, 4.0, 'green' if f == 0 else 'leaf_dead', 'green_dark' if f == 0 else 'leaf_dead')
        if f == 3:
            ball(m, 'dust', (0, 0, 0), 7.4, 'dust', 12, 6, .3, 3, tall=.14)
            for i in range(7):
                p = polar(i * 51, 7.0 + i % 3, .4)
                m.panel(f'c{i}', p, (0, 0, -1), (.3, 1, .2), 1.4, 1.1, 'husk', 'husk', .4, 'husk')
        out.append(m)
    return out


FLAKES_PERSON = [((-1.8, 19.4, -2.45), (-.1, .1, -1), 5.4, 0), ((2.2, 14.4, 2.45), (0, 0, 1), 4.6, 0), ((1.9, 14.6, -2.45), (.1, 0, -1), 5.2, 1), ((-7.8, 19, 0), (-1, 0, 0), 4.0, 1), ((-1.6, 19.8, 2.45), (0, .1, 1), 6.0, 1),
                 ((2.4, 20.4, -2.5), (.1, .1, -1), 4.4, 2), ((7.8, 17, .3), (1, 0, 0), 4.2, 2), ((-2.2, 9.6, -2.45), (0, 0, -1), 4.2, 2), ((2.4, 7, 2.45), (0, 0, 1), 4.6, 2), ((-1.8, 14.2, -2.5), (0, 0, -1), 5.4, 3),
                 ((2.0, 7.2, -2.5), (0, 0, -1), 4.6, 3), ((-2.0, 14.6, 2.5), (0, 0, 1), 5.4, 3), ((-1.8, 3.4, -2.45), (0, 0, -1), 4.2, 3), ((5.8, 23.3, 0), (.1, 1, 0), 4.4, 3), ((-5.8, 23.3, 0), (-.1, 1, 0), 4.4, 3)]
FLAKES_BEAST = [((1.6, 15.9, -3), (0, 1, 0), 5.6, 0), ((-6.8, 11, 2), (-1, 0, 0), 5.0, 0), ((6.8, 11.4, -2), (1, 0, 0), 5.4, 1), ((-2, 15.9, 3.6), (0, 1, 0), 5.8, 1), ((3, 15.95, 5.6), (0, 1, 0), 4.6, 2), ((-6.8, 12, -4), (-1, 0, 0), 4.8, 2),
                ((6.8, 10.4, 4), (1, 0, 0), 5.2, 2), ((-3, 15.95, -6), (0, 1, 0), 5.2, 3), ((6.8, 8, .6), (1, 0, 0), 4.6, 3), ((-6.8, 7.6, 0), (-1, 0, 0), 4.6, 3), ((0, 15.95, 0), (0, 1, 0), 6, 3)]


def crust_on(spots, credit):
    out = []
    for f in range(4):
        m = Sculpt(credit)
        m.flip = True
        for i, (c, n, size, since) in enumerate(spots):
            if since > f:
                continue
            with m.turned(facing(c, n, i * 73)):
                w = size * (1 + .1 * (f - since))
                m.panel(f'p{i}', (0, .05, 0), (0, 0, -1), (0, 1, 0), w, w, '@crust')
                for j in range(3):                                     # bits of it that stand up already
                    a = i * 40 + j * 120
                    m.panel(f'f{i}{j}', polar(a, w * .3, .35), polar(a, 1) + (0, .5, 0), polar(a, -.55) + (0, 1, 0), w * .26, w * .3, 'rust' if j == 0 else 'husk', 'husk', .15, 'husk')
        out.append(m)
    return out


@model
def crust():
    return crust_on(FLAKES_PERSON, 'grey, cracked, flaking patches on a person, more at every stage of Rot (.frames(4)). .seeThrough(). On a body.')


@model
def crust_beast():
    return crust_on(FLAKES_BEAST, 'the same on a beast 1 block wide and 1 high (.frames(4)). .seeThrough()')


# ------------------------------------------------------------------ key 2: Office

@model
def stamp():
    m = Sculpt('a rubber stamp, 1.4 blocks tall, 1 block wide, standing on its rubber. Pivot 8,0,8 = the print.')
    lathe(m, 'rubber', [(7.7, .9), (7.7, 0)], 'rubber', 16)
    m.panel('face', (0, .02, 0), (0, 0, -1), (0, -1, 0), 13.6, 13.6, '@seal_mirrored')
    lathe(m, 'block', [(5.4, 3.7), (7.6, 3.3), (8.0, 2.4), (8.0, .8)], 'wood_dark', 16)
    lathe(m, 'block_top', [(.1, 3.8), (5.6, 3.7)], 'wood_dark', 16)
    lathe(m, 'band', [(8.25, 2.1), (8.25, 1.4)], 'brass', 16)
    lathe(m, 'grip', [(.1, 21.4), (2.0, 21.2), (3.5, 20.0), (4.1, 18.0), (3.7, 15.8), (2.4, 13.6), (1.7, 11.0), (1.7, 8.0), (2.3, 6.0), (3.6, 4.6), (4.2, 3.6)], 'wood_red', 12)
    lathe(m, 'ring', [(2.1, 13.3), (2.7, 12.8), (2.1, 12.3)], 'brass', 12)
    return m


@model
def seal():
    m = Sculpt('the print of the stamp on the floor in red ink, 1 block from its middle to its rim. .seeThrough()')
    on_ground(m, 'print', 'seal', 32, .13)
    return m


@model
def seal_standing():
    m = Sculpt('the print standing in the air, to be read from the front, 1 block across. Pivot 8,8,8. .seeThrough()')
    m.sheet('print', (0, 8, 0), 16, 16, 'seal')
    return m


@model
def name_plate():
    m = Sculpt('the plate of a secretary\'s desk, 1.7 blocks wide, read from both sides. .4 tall.')
    for s, n in ((-1, 'front'), (1, 'back')):
        m.panel(n, (0, 3.5, s * 1.9), (0, 1, -s * .42), (0, .42, s), 25, 6.9, '@name_plate', None, .5, 'brass')
    m.panel('base', (0, .4, 0), (0, 0, -1), (0, 1, 0), 28, 8.6, 'wood_dark', 'wood_dark', .9, 'wood_dark')
    m.slab('ridge', (13, 6.8, 0), (-13, 6.8, 0), 1.2, .8, (0, 0, -1), 'wood')
    for s in (-1, 1):
        for i, (y, w) in enumerate(((1.7, 4.6), (3.4, 3.2), (5.1, 1.9))):
            m.panel(f'end{s}{i}', (s * 12.7, y, 0), (0, 1, 0), (s, 0, 0), w, 1.8, 'wood_dark', None, .5, 'wood_dark')
    return m


@model
def file():
    m = Sculpt('a file with loose papers in it, tied with red tape, a pin through its top. .9 blocks tall, its front to the front. Pivot 8,8,8 = the point of the pin.')
    with m.turned(place((0, 8, 0), z=-6)):
        card(m, 'back', (0, -5.4, .75), 11.6, 14.4, 'manila', 'manila', .3, 'manila')
        card(m, 'tab', (3.2, 2.2, .75), 4.4, 1.6, 'manila', 'manila', .3, 'manila')
        for i, (x, y, a) in enumerate(((.7, -4.9, 3), (-.5, -5.7, -4), (.2, -5.3, 1))):
            with m.turned(place((x, y, .35 - i * .3), z=a)):
                card(m, f'p{i}', (0, 0, 0), 11.2, 13.6, 'paper', 'paper', .16)
        card(m, 'cover', (0, -5.6, -.7), 11.6, 14.2, 'folder', 'manila', .3, 'manila')
        for z in (-.98, 1.05):
            m.slab(f'tape_a{z}', (0, 1.6, z), (0, -12.8, z), 1.0, .14, (0, 0, -1), 'red_ink')
            m.slab(f'tape_b{z}', (5.9, -9.0, z), (-5.9, -9.0, z), 1.0, .14, (0, 0, -1), 'red_ink')
        ball(m, 'knot', (0, -9.0, -1.2), .95, 'red_ink', 6, 4)
        m.panel('label', (0, -4.7, -1.12), (0, 1, 0), (0, 0, -1), 9, 4.5, '@label', None, .1, 'paper')
        for s in (-1, 1):
            m.slab(f'bow{s}', (s * .4, -9.0, -1.3), (s * 2.3, -10.6 + (s > 0) * .5, -1.5), .8, .2, (0, 0, -1), 'red_ink')
        with m.turned(place((0, .1, -.9), x=-90)):                          # the pin comes in from the front
            m.slab('needle', (0, 2.6, 0), (0, -3, 0), .3, .3, (0, 0, -1), 'iron')
            lathe(m, 'pin', [(.1, 4.7), (1.5, 4.5), (1.5, 4.0), (.75, 3.6), (.9, 2.6), (1.6, 2.2), (.2, 2.0)], 'red_ink', 8)
    return m


CLOCK_Y = 8 - 2.6


def clock_on(m):
    for s in (-1, 1):
        m.panel(f'clock{s}', (0, CLOCK_Y, s * .75), (0, 1, 0), (0, 0, s), 8.6, 8.6, '@clock')
        with m.turned(place((0, CLOCK_Y, 0), x=-90 if s < 0 else 90)):
            lathe(m, f'rim{s}', [(4.35, .95), (4.35, .1)], 'brass', 12, back='brass')


@model
def sheet_filed():
    m = Sculpt('a filed sheet with a clock on it, on both sides, 1 block tall. Pivot 8,8,8; the clock\'s middle is 8,5.4,8 (play clock_hand with it).')
    card(m, 'page', (0, 8, 0), 12, 16, 'sheet_filed', thick=.4)
    clock_on(m)
    return m


@model
def clock_hand():
    m = Sculpt('the hand of that clock, on both sides, pointing up. Pivot 8,5.4,8: turn it by roll.')
    for s in (-1, 1):
        m.slab(f'h{s}', (0, CLOCK_Y + 3.3, s * .95), (0, CLOCK_Y - .9, s * .95), .75, .2, (0, 0, s), 'red_ink')
        m.panel(f'k{s}', (0, CLOCK_Y, s * 1.05), (0, 1, 0), (0, 0, s), 1.2, 1.2, 'ink', None, .2, 'ink')
    return m


@model
def sheet_approved():
    m = Sculpt('the sheet, APPROVED. 1 block tall. Pivot 8,8,8.')
    card(m, 'page', (0, 8, 0), 12, 16, 'sheet_approved', thick=.4)
    return m


@model
def sheet_denied():
    m = Sculpt('the sheet, DENIED. 1 block tall. Pivot 8,8,8.')
    card(m, 'page', (0, 8, 0), 12, 16, 'sheet_denied', thick=.4)
    return m


TEAR = (.44, .52, .47, .58, .5, .6, .53, .62, .52, .55)


def torn(left):
    m = Sculpt(f'its {"left" if left else "right"} half, torn off. Pivot 8,8,8 = the middle of the whole sheet.')
    n = len(TEAR)
    for i, cut in enumerate(TEAR):
        u0, u1 = (0, cut) if left else (cut, 1)
        x = 6 - 12 * (u0 + u1) / 2                                      # the picture's left is +X seen from the front
        v0, v1 = i / n, (i + 1) / n
        m.panel(f's{i}', (x, 8 + 8 - 16 * (v0 + v1) / 2, 0), (0, 1, 0), (0, 0, -1), 12 * (u1 - u0), 16 / n + .02, ('@sheet_denied', u0, v0, u1, v1), ('@sheet_denied', u1, v0, u0, v1), .4, 'paper_edge')
        m.panel(f'e{i}', (6 - 12 * cut + (.25 if left else -.25), 16 - 16 * (v0 + v1) / 2, -.22), (0, 1, 0), (0, 0, -1), .7, 16 / n, 'pillow')
    return m


@model
def denied_left():
    return torn(True)


@model
def denied_right():
    return torn(False)


@model
def chart_card():
    m = Sculpt('one box of an organisation chart, .8 blocks wide, both sides. Pivot 8,8,8.')
    card(m, 'c', (0, 8, 0), 13, 8.7, 'chart_card', thick=.7)
    return m


@model
def chart_top():
    m = Sculpt('the box at the top of it, in red. Pivot 8,8,8.')
    card(m, 'c', (0, 8, 0), 15, 10, 'chart_top', thick=.8)
    return m


@model
def chart_bar():
    m = Sculpt('a line of the chart, 1 block long, standing. Pivot 8,8,8.')
    m.slab('b', (0, 16, 0), (0, 0, 0), .8, .5, (0, 0, -1), 'red_ink')
    return m


@model
def chart():
    m = Sculpt('a whole small chart: one box in red over three, joined. 1.9 blocks wide, 1.3 tall, both sides. .6 up from its pivot are the lower boxes.')
    card(m, 'top', (0, 17.4, 0), 12.6, 8.4, 'chart_top', thick=.7)
    m.slab('down', (0, 13.4, 0), (0, 10.4, 0), .7, .45, (0, 0, -1), 'red_ink')
    m.slab('across', (10.35, 10.4, 0), (-10.35, 10.4, 0), .7, .45, (0, 0, -1), 'red_ink')
    for i, x in enumerate((-10, 0, 10)):
        m.slab(f'l{i}', (x, 10.4, 0), (x, 8, 0), .7, .45, (0, 0, -1), 'red_ink')
        card(m, f'c{i}', (x, 4.9, 0), 9, 6, 'chart_card', thick=.6)
    return m


@model
def page():
    m = Sculpt('a page of rules as tall as a door, a hole torn through it that a person can step through: 2 blocks wide, 3 tall, both sides. .seeThrough()')
    m.panel('page', (0, 24, 0), (0, 1, 0), (0, 0, -1), 32, 48, '@page_torn', ('@page_torn', 1, 0, 0, 1))
    pts = textures.HOLE
    for i in range(0, len(pts)):
        x, y = pts[i][0] * .82 * 1.02, pts[i][1] * .82
        c = np.array([-x, 48 - (25.5 + y), 0.])
        out = np.array([-x, -y, 0]) / max(1e-6, math.hypot(x, y))
        s = 1 if i % 2 else -1                                          # torn tongues that hang out on either side
        long = 2.2 + (i * 5 % 4) * .7
        tip = c + out * .4 + np.array([0, 0, s * long * .8]) - out * long * .35
        n = np.cross(tip - c, np.cross(out, (0, 0, 1)))
        m.panel(f't{i}', (c + tip) / 2, c - tip, n, 3.0, float(np.linalg.norm(c - tip)), 'paper', 'pillow')
    return m


@model
def scrap():
    m = Sculpt('what was torn out of a page, .5 blocks. Pivot 8,8,8. .seeThrough()')
    m.panel('s', (0, 8, 0), (0, 1, 0), (0, 0, -1), 8, 8, '@scrap', '@scrap')
    return m


@model
def tape():
    """Red tape round a body that comes apart."""
    frames, hints = [], {}
    for f in range(3):
        m = Sculpt('three bands of red tape round a person: 0 tight, 1 tearing, 2 flung off (.frames(3).smooth()). On a body.', hints)
        for b, (y, lean) in enumerate(((8, 14), (15, -12), (20.5, 9))):
            n = 12
            for i in range(n):
                a0, a1 = 360 * i / n, 360 * (i + 1) / n
                off = (0, 1.4, 5.5)[f] * (1 + .5 * math.sin(i * 1.7 + b))
                at = lambda a: polar(a, 1) * np.array([9.2 + off, 0, 5.2 + off]) + np.array([0, y + lean * .12 * math.sin(math.radians(a)) + (0, .5, 2.4)[f] * math.sin(i * 2.1 + b), 0])
                p, q = at(a0), at(a1)
                mid = (p + q) / 2
                twist = (0, 14, 70)[f] * (1 if i % 2 else -1)
                normal = np.array([mid[0], 0, mid[2]]) / np.linalg.norm([mid[0], mid[2]]) * math.cos(math.radians(twist)) + np.array([0, math.sin(math.radians(twist)), 0])
                k = (1.0, .92, .6)[f]
                c = (p + q) / 2
                m.slab(f'b{b}_{i}', c + (p - q) / 2 * k, c - (p - q) / 2 * k, 1.8, .2, normal, 'red_ink', ext=.1)
        frames.append(m)
    return frames


@model
def dossier():
    m = Sculpt('an open file on someone: a portrait ringed in red, and whom it commands. 1.7 blocks wide, open to the front. Pivot 8,8,8.')
    for s, pic in ((1, 'dossier_left'), (-1, 'dossier_right')):
        with m.turned(place((0, 8, .8), y=-s * 16)):
            card(m, f'cover{s}', (s * 6.4, 0, .5), 13, 16, 'manila', 'folder' if s < 0 else 'manila', .5, 'manila')
            for i in range(2):
                card(m, f'leaf{s}{i}', (s * (6.1 - .2 * i), -.1 * i, .1 - i * .2), 11.8, 14.8, 'paper', 'paper', .16)
            card(m, f'page{s}', (s * 6.0, 0, -.35), 11.6, 14.6, pic, 'paper', .16)
    m.slab('spine', (0, 16, 1.5), (0, 0, 1.5), 1.2, .6, (0, 0, -1), 'manila')
    m.panel('clip', (6.4, 15.2, -1.6), (0, 1, 0), (.3, 0, -1), 1.2, 2.6, 'iron', None, .3, 'iron')
    return m


@model
def ring_ink():
    m = Sculpt('a ring drawn round someone in red ink, 1 block across, both sides. Pivot 8,8,8. .seeThrough()')
    m.sheet('r', (0, 8, 0), 16, 16, 'ring_ink')
    return m


@model
def pointer():
    m = Sculpt('a red arrow pointing down, 1 block tall. Pivot 8,0,8 = its point.')
    m.slab('shaft', (0, 15, 0), (0, 6, 0), 2.6, 2.0, (0, 0, -1), 'red_ink')
    for i, (y, w) in enumerate(((5.6, 8.4), (4.2, 6.4), (2.8, 4.4), (1.4, 2.4), (.4, 1.0))):
        m.panel(f'h{i}', (0, y, 0), (0, 1, 0), (0, 0, -1), w, 1.5, 'red_ink', 'red_ink', 2.0, 'red_ink')
    return m


# ------------------------------------------------------------------ key 3: Corruption

@model
def scales():
    """Someone's principles, weighed and found cheap."""
    frames, hints = [], {}
    for f, tip in enumerate((0, 9, 24)):
        m = Sculpt('a small brass balance: 0 level, 2 fallen to the side with the black weight (.frames(3).smooth()). 1 block tall.', hints)
        lathe(m, 'foot', [(.1, 1.4), (1.4, 1.3), (3.4, .7), (3.6, 0)], 'brass', 8)
        m.slab('post', (0, 13.4, 0), (0, 1, 0), .8, .8, (0, 0, -1), 'brass')
        ball(m, 'knob', (0, 14.2, 0), .95, 'brass', 6, 4)
        a = math.radians(tip)
        for s in (-1, 1):
            end = np.array([s * 6.2 * math.cos(a), 12.8 + s * 6.2 * math.sin(a), 0])
            m.slab(f'beam{s}', (0, 12.8, 0), end, .7, .7, (0, 0, -1), 'brass')
            low = end + (0, -5.6, 0)
            for k in range(3):
                p = polar(k * 120, 2.3)
                m.slab(f'c{s}{k}', end, low + p, .2, .2, (0, 0, -1), 'iron')
            lathe(m, f'pan{s}', [(2.8, low[1] + .3), (2.3, low[1] - .5), (.2, low[1] - .9)], 'brass', 8, back='brass', cx=low[0])
            if s < 0:
                ball(m, 'weight', low + (0, .9, 0), 1.7, 'black', 8, 5, .1)
            else:
                m.panel('feather', low + (0, .5, 0), (.5, .3, 1), (0, 1, 0), 1.4, 4.2, 'pillow', 'pillow')
        frames.append(m)
    return frames


HEAD = 4.15                                                            # half as wide as a head, and a little


@model
def hollow_face():
    """A face that opens like a cupboard, and nobody is in."""
    frames, hints = [], {}
    for f, open_ in enumerate((0, 42, 84, 122)):
        m = Sculpt('a face that opens down the middle like two doors, and there is only dark behind it: 0 shut, 3 wide open (.frames(4).smooth()). Worn on the head: 0 is its top. .seeThrough()', hints)
        z = -HEAD - .15
        m.panel('dark', (0, -HEAD, z), (0, 1, 0), (0, 0, -1), HEAD * 1.84, HEAD * 1.84, 'hollow')
        for s in (-1, 1):
            m.panel(f'eye{s}', (s * 1.6, -3.4, z - .1), (0, 1, 0), (0, 0, -1), .5, .5, 'green')
            with m.turned(place((s * HEAD, -HEAD, z - .25), y=s * open_)):
                u0, u1 = (0, .5) if s > 0 else (.5, 1)
                m.panel(f'door{s}', (-s * HEAD / 2, 0, 0), (0, 1, 0), (0, 0, -1), HEAD, HEAD * 2, ('@face_worn', u0, 0, u1, 1), 'mask_in', .3, 'mask_in')
        frames.append(m)
    return frames


@model
def peel():
    """The face comes off from the top, and another one was under it."""
    frames, hints = [], {}
    strips = 8
    for f in range(5):
        t = f / 4
        m = Sculpt('a face that peels off from the brow down and shows the one behind it: 0 on, 4 hanging from the chin (.frames(5).smooth()). Worn on the head: 0 is its top. .seeThrough()', hints)
        z = -HEAD - .1
        m.panel('under', (0, -HEAD, z), (0, 1, 0), (0, 0, -1), HEAD * 2.02, HEAD * 2.02, '@face_under')
        h = HEAD * 2 / strips
        p, a = np.array([0, -HEAD * 2 - .05, z - .16]), 0.0
        for i in range(strips):                                        # from the chin up; the loose part curls over to the front
            k = strips - 1 - i
            loose = np.clip(t * 9.5 - k, 0, 1)
            a += math.radians(34 if i > 1 else 20) * loose
            d = np.array([0, math.cos(a), -math.sin(a)])
            q = p + d * h
            m.panel(f's{i}', (p + q) / 2, d, np.array([0, -math.sin(a), -math.cos(a)]), HEAD * 2.06, h * 1.04, ('@face_worn', 0, k / strips, 1, (k + 1) / strips),
                    ('@back_of_face', 0, k / strips, 1, (k + 1) / strips), .14, 'mask_in')
            p = q
        frames.append(m)
    return frames


@model
def husk():
    """A body with nothing in it falls in on itself."""
    frames, hints = [], {}
    rnd = np.random.RandomState(11).rand(400, 3) - .5
    for f, t in enumerate((0, .22, .5, .8, 1.0)):
        m = Sculpt('the dry shell of a person: 0 standing, 4 a heap of rags and dust (.frames(5).smooth()). On a body.', hints)
        count = [0]

        def sink(p, soft=1.0):
            p, r = np.array(p, float), rnd[count[0] % 400]
            count[0] += 1
            y = p[1] / 30
            fall = t ** 1.25
            low = p[1] * (1 - fall) + (1.1 + 3.4 * y * (1 - .55 * abs(p[0]) / 8) + r[1] * 1.6) * fall
            lean = math.sin(t * math.pi) * y * y * 6
            wide = 1 + .75 * fall * (1 - .35 * y)
            return np.array([p[0] * wide + r[0] * 5 * fall, max(.05, low), p[2] * wide * (1 + .7 * fall) - lean + r[2] * 5 * fall - 2.0 * fall * y])

        def tube(name, rows, segs, squash=1.0):
            grid = [[sink((cx - rx * math.sin(TAU * s / segs), y, cz - rz * math.cos(TAU * s / segs))) for s in range(segs)] for cx, y, cz, rx, rz in rows]
            n = len(rows) - 1
            m.skin(name, grid, lambda r, c: ('@husk_skin', c / segs, r / n, (c + 1) / segs, (r + 1) / n), back='mask_in', lap=1.05)
        tube('head', [(0, 30.4, 0, 2.2, 2.2), (0, 29.4, 0, 3.8, 3.8), (0, 26.2, 0, 4.1, 4.1), (0, 23.4, 0, 3.3, 3.3), (0, 22.4, 0, 1.8, 1.8)], 8)
        tube('body', [(0, 22.7, 0, 2.6, 1.6), (0, 22, 0, 4.4, 2.3), (0, 18.4, 0, 4.2, 2.4), (0, 15, 0, 3.8, 2.1), (0, 11.4, 0, 3.9, 2.2)], 10)
        for s in (-1, 1):
            tube(f'arm{s}', [(s * 5.4, 22.4, 0, 1.6, 1.9), (s * 5.9, 19, 0, 1.7, 1.8), (s * 6.0, 15.4, -.3, 1.4, 1.5), (s * 6.0, 11.6, -.6, 1.2, 1.3)], 6)
            tube(f'leg{s}', [(s * 2.0, 11.8, 0, 1.9, 2.1), (s * 2.1, 8, 0, 1.8, 1.9), (s * 2.1, 4, .2, 1.5, 1.7), (s * 2.1, .1, 0, 1.6, 2.0)], 6)
        frames.append(m)
    return frames


@model
def dust_heap():
    m = Sculpt('what stays of a husk: a low heap of dust, 1 block across.')
    ball(m, 'heap', (0, -.3, 0), 6.6, 'dust', 10, 6, .25, 5, tall=.36)
    for i in range(6):
        p = polar(i * 60 + 20, 4.5 + i % 3, 1.0)
        m.panel(f'c{i}', p, (0, .3, -1), (math.sin(i), 1.4, .3), 2.2, 1.6, 'husk', 'husk', .3, 'husk')
    return m


@model
def panic():
    m = Sculpt('jagged strokes of fright standing out round a head, 1.2 blocks across. Pivot 8,0,8 = over the head. .unshaded().seeThrough()')
    for i in range(4):
        a = i * 90 + 45
        with m.turned(place(polar(a, 5.6, 0), x=0, y=-a)):
            with m.turned(place((0, 0, 0), x=-32)):
                m.panel('j%d' % i, (0, 3.6, 0), (0, 1, 0), (0, 0, -1), 8.4, 6.4, '@zigzag', '@zigzag')
    return m
