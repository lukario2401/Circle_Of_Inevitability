"""What key 4 sows: seeds, what comes of them, children, nests.

    seed                       a winged seed of chestnut with a spark in it, 8 wide: it tumbles
    leaf_ear                   one young leaf behind an ear
    mantle                     roots over the shoulders of a host, its bud; for a body 16 wide, the pivot is its nape. bud: the bud alone, 0 .. 1
    fruit                      a ripe fruit, closed, in a nest of roots: 0 .. 2 something moves in it
    fruit_open                 the same, 0 closed .. 3 its husks laid back; fruit_light: what is in it
    sprig, sprig_grown         two leaves on the head of a child, 0, 1 they stir; when it is grown: a blossom between them
    thornling                  a quick thing of roots and thorns on six legs, 0 .. 4 its run, over and over
    heart_pod                  the second heart: a pod in a wreath of leaves, 0 at rest, 1 beat; heart_young: before it is ripe
    husks                      two halves of a shell of leaves that close round a body, 0 open .. 2 shut
    ear                        an ear that a tree has grown, 0 at rest .. 2 pricked up
    nest                       a nest that weaves itself out of roots, 0 .. 3; nest_light
    torn_root                  a sprout pulled out, its roots pale
    claw                       a bunch of roots that breaks out of the ground and bends over to the front, 0 .. 2
"""
import math

import numpy as np

from textures import EAR
from kit import TAU, Thing, V, ball, ease, facing, frames, grown, lathe, lid, model, place, through, unit


@model
def seed():
    m = Thing('a winged seed, 14 long: a chestnut with a crack and a spark in it, two wings of leaf. Pivot 8,8,8 = the seed')
    ball(m, 'nut', (0, 8, 0), 2.3, 'wood_worn', 8, 5, .06, 2, 1.25)
    m.thread('crack', [(.5, 10.6, -1.0), (-.3, 9.2, -2.2), (.5, 8.0, -2.45), (-.2, 6.8, -2.0)], .42, 'light_core')
    m.thread('crack_b', [(-.4, 10.4, 1.0), (.4, 8.8, 2.25), (-.4, 7.2, 2.1)], .36, 'light_core')
    lathe(m, 'cup', [(1.2, 11.0), (2.0, 10.4), (2.1, 9.6)], 'bark', 8)
    for s in (-1, 1):
        m.leaf(f'wing{s}', (s * .6, 10.8, 0), (s * 8.4, 14.2, .8 * s), 4.0, (0, .3, -1), '@leaf_young', bend=1.2, parts=3)
        m.root(f'hair{s}', through([(s * .5, 6.0, 0), (s * 1.0, 4.6, .4), (s * .4, 3.0, .2), (s * 1.2, 1.4, 0)], 4), .28, .1, '@root_pale', 4)
    return m


@model
def leaf_ear():
    m = Thing('one young leaf on a short stalk, 7 long, its foot at the pivot 8,0,8, leaning to the back')
    pts = through([(0, 0, 0), (.3, 1.6, .5), (.1, 2.8, 1.4)], 3)
    m.root('stalk', pts, .34, .22, 'stem', 4)
    m.leaf('leaf', pts[-1], (-.4, 7.0, 4.4), 3.6, (.75, .1, -.55), '@leaf_young', bend=.7, parts=3)
    m.leaf('small', pts[1], (1.6, 3.4, .2), 1.4, (.2, .3, -1), '@leaf_young', bend=.2, parts=1)
    for i in range(3):
        a = i * 2.1
        m.root(f'hold{i}', [(0, .2, 0), (math.cos(a) * .9, .1, math.sin(a) * .9), (math.cos(a) * 1.5, -.7, math.sin(a) * 1.5)], .26, .1, '@root_skin', 4)
    return m


def _roots(m, name, count, seed, reach=1.0, thick=1.0, drop=11.0, pic='@root_skin'):
    """From the nape over both shoulders, down before and behind. A body is 16 wide and 8 deep, its shoulders at 0."""
    rnd = np.random.RandomState(seed)
    for i in range(count):
        s = -1 if i % 2 else 1
        k = (i // 2) / max(1, count // 2 - 1)                                                    # 0 along the neck .. 1 over the outer end of the shoulder
        x = 2.6 + 4.6 * k
        front = i % 4 < 2
        z = -1 if front else 1
        l = drop * (.75 + .5 * rnd.rand()) * reach
        w = rnd.rand() * 2 - 1
        line = [(s * .8, .6, 3.4), (s * x * .55, 1.7, 2.4 * (1 if front else 1.1)), (s * x, .9 + .4 * w, .2 if front else 2.6), (s * (x + .3), -1.0, z * 4.4), (s * (x - .8 + w), -1.0 - l * .5, z * 4.8), (s * (x - 1.8 * w), -1.0 - l, z * 4.6)]
        pts = through(line, 8)
        r0 = (1.05 - .3 * k) * thick
        m.root(f'{name}{i}', pts, r0, .2, pic, 5)
        for j in range(2):                                                                      # it splits
            at, e = pts[5 + j], (1 if j else -1)
            m.root(f'{name}{i}b{j}', through([at, at + (e * 1.4, -1.0, z * .3), at + (e * 2.1, -3.0 - rnd.rand() * 1.4, z * .1)], 3), .42 * thick, .12, pic, 4)


@model
def mantle():
    m = Thing('roots over the shoulders of a host, down before and behind, for a body 16 wide and 8 deep. Pivot 8,0,8 = between its shoulders, front to the north')
    _roots(m, 'root', 10, 7)
    for i, (x, z, a) in enumerate(((3.6, -2.6, .6), (-4.4, -2.2, 2.4), (5.6, 2.4, -.4), (-2.6, 3.6, 3.6))):
        p = V((x, 1.6, z))
        m.leaf(f'leaf{i}', p, p + (math.cos(a) * 2.6, 1.9, math.sin(a) * 2.6), 2.2, (0, 1, 0), '@leaf_young', bend=.5, parts=1)
    ball(m, 'knot', (0, .4, 3.6), 1.9, 'bark', 7, 4, .15, 3, .8)
    return m


@model
def bud():
    def build(m, f):
        k = (1.0, 1.14)[f]
        stem = through([(0, 0, 0), (.6, 2.4, .7), (.2, 4.6, .6)], 4)
        m.tube('stalk', stem, .55, '@stem_skin', 5)
        c = V(stem[-1])
        ball(m, 'heart', c + (0, 2.0, 0), 1.35 * k, 'light', 6, 4, tall=1.3)
        m.petals('husk', c, (0, 1, .05), 5.2 * k, 5, '@husk_in', .2 * k, w=3.4 * k, cup=.85, seed=2, fold=24, parts=3, back='@husk')
        m.petals('leaf', c - (0, .3, 0), (0, 1, 0), 3.6, 4, '@leaf_young', .75, w=1.7, cup=.3, seed=5, parts=1)
    return frames('a bud on its stalk, 12 high. 0, 1 it swells. .frames(2).smooth(). Pivot 8,0,8', 2, build)


def _nest_of_roots(m, r=5.2, high=6.0, count=7):
    """Roots that hold a fruit from below, like fingers."""
    for i in range(count):
        a = i * TAU / count + .2
        d = V((math.cos(a), 0, math.sin(a)))
        side = V((-math.sin(a), 0, math.cos(a)))
        m.root(f'hold{i}', through([d * 6.6 + (0, -1.2, 0), d * 3.4 + (0, .4, 0), d * r + (0, high * .42, 0) + side, d * (r - .2) + (0, high * .85, 0) + side * 1.7, d * (r - 1.6) + (0, high * 1.15, 0) + side * 2.6], 6), .85, .16, '@root_skin', 5)


@model
def fruit():
    def build(m, f):
        push = ((0, 0), (.95, .4), (.2, 1.0))[f]                                                 # where something presses from inside
        rows = [(.9, 14.6), (2.5, 13.7), (4.1, 11.6), (4.9, 8.8), (4.7, 5.8), (3.4, 3.2), (1.6, 1.8)]
        n = 10

        def dent(r, s):
            a = TAU * s / n
            low = math.exp(-((r - 3.6) / 1.2) ** 2)
            return 1 + (.05 if s % 2 else -.04) + low * (.2 * push[0] * math.exp(-((a - 1.0) / .7) ** 2) + .22 * push[1] * math.exp(-((a - 4.4) / .7) ** 2))
        with m.turned(place((0, 0, 0), z=(0, 5, -4)[f], x=(0, -2, 3)[f])):
            lathe(m, 'skin', rows, '@fruit_skin', n, dent=dent)
            lid(m, 'low', (0, 1.8, 0), 1.5, 'wood_dark', (0, -1, 0))
            lathe(m, 'crown', [(1.0, 15.6), (1.5, 14.7), (2.5, 14.0)], 'bark', 8)
            m.root('stalk', through([(0, 15.2, 0), (.5, 17.0, .4), (-.3, 18.8, 1.2)], 3), .7, .4, '@root_skin', 5)
            for i in range(4):
                a = i * TAU / 4 + .5
                m.leaf(f'calyx{i}', (math.cos(a) * .9, 15.0, math.sin(a) * .9), (math.cos(a) * 4.6, 13.8 - .5 * (i % 2), math.sin(a) * 4.6), 2.5, (0, 1, 0), '@leaf_young', bend=.9, parts=2)
        _nest_of_roots(m)
    return frames('a ripe fruit, closed, 19 high, held by roots like fingers; light in its veins. 0 still, 1 and 2 something moves in it. .frames(3).smooth(). Pivot 8,0,8', 3, build)


@model
def fruit_open():
    def build(m, f):
        t = (0, .3, .72, 1.0)[f]
        m.petals('husk', (0, 1.6, 0), (0, 1, 0), 13.6, 5, '@husk_in', .1 + .9 * t, w=6.6 + .8 * t, cup=.62 - .7 * t, seed=1, fold=26 - 10 * t, parts=5, back='@husk', base=.1)
        m.petals('inner', (0, 2.1, 0), (0, 1, 0), 9.0, 5, '@petal_spring', .06 + .56 * ease(.2, 1, t), w=4.4, cup=.6 - .3 * t, seed=4, fold=18, parts=3, spin=.63)
        ball(m, 'floor', (0, 1.8, 0), 2.1, 'eggshell_in', 8, 4, .05, 1, .6)
        _nest_of_roots(m, r=5.2 + 2.2 * t, high=6.0 - 2.4 * t)
        for i in range(8):                                                                      # silk that tears
            a = i * TAU / 8 + .3
            d = V((math.cos(a), 0, math.sin(a)))
            m.thread(f'silk{i}', [d * 1.4 + (0, 2.4, 0), d * (2.6 + 2 * t) + (0, 5.0 - .4 * t, 0), d * (2.2 + 4.6 * t) + (0, 8.2 - 3.6 * t - (i % 3) * t, 0)], .24, 'eggshell')
    return frames('the fruit opens: five husks fold back, petals of light within. 0 closed (15 high) .. 3 laid open (30 wide). .frames(4).smooth(). Pivot 8,0,8', 4, build)


@model
def fruit_light():
    m = Thing('the light in it: a star in a round of rays, 40 wide, standing; white: tint it. .unshaded().seeThrough(). Pivot 8,8,8')
    m.stand('rays', '@rays', (0, 8, .2), 40, 40)
    m.stand('halo', '@halo', (0, 8, 0), 30, 30)
    m.stand('star', '@star', (0, 8, -.2), 14, 14)
    return m


def _sprig(m, f, flower):
    k = (0, 1)[f]
    pts = through([(0, -.6, 0), (.2, 1.4, .1), (-.1, 2.8, 0)], 3)
    m.root('stalk', pts, .42, .3, '@stem_skin', 4)
    top = V(pts[-1])
    for s in (-1, 1):
        m.leaf(f'leaf{s}', top, top + (s * (4.6 - .3 * k), 2.5 + .9 * k * s * .6 + .4 * k, -.5 * s), 3.2, (-s * .35, 1, -.15), '@leaf_young', bend=.8 + .3 * k, parts=3)
    for i in range(3):
        a = i * 2.1 + .4
        m.root(f'hold{i}', [(0, .1, 0), (math.cos(a) * 1.3, .15, math.sin(a) * 1.3), (math.cos(a) * 2.4, -.6, math.sin(a) * 2.4)], .32, .1, '@root_skin', 4)
    if flower:
        m.petals('flower', top + V((0, .3, 0)), (0, 1, -.25), 2.5, 5, '@petal_pale', .72 + .06 * k, cup=.3, seed=3, parts=2)
        ball(m, 'heart', top + V((0, .8, -.2)), .6, 'light_core', 6, 3)


@model
def sprig():
    return frames('two young leaves on a stalk, 10 wide, 6 high: whose head it is on is a child. 0, 1 they stir. .frames(2).smooth(). Pivot 8,0,8', 2, lambda m, f: _sprig(m, f, False))


@model
def sprig_grown():
    return frames('the same with a blossom between the leaves: it is grown up. .frames(2).smooth(). Pivot 8,0,8', 2, lambda m, f: _sprig(m, f, True))


@model
def thornling():
    def build(m, f):
        q = f * TAU / 4
        bob = .4 * math.sin(2 * q)
        core = V((0, 6.6 + bob, 0))
        for i in range(5):                                                                      # a knot of roots for a body
            a = i * TAU / 5
            line = [core + (math.cos(a) * .8, -1.6, 3.8), core + (math.cos(a) * 2.5, math.sin(a) * 2.0 + .2, 1.6), core + (math.cos(a + 1.2) * 2.6, math.sin(a + 1.2) * 2.1, -1.4), core + (math.cos(a + 2.2) * 1.1, math.sin(a + 2.2) * .9 + .4, -4.2)]
            m.root(f'body{i}', through(line, 5), 1.05, .55, '@root_skin', 5)
        ball(m, 'kernel', core, 1.9, 'bark_dark', 7, 4, .2, 1)
        head = core + V((0, 1.1 + .25 * math.sin(q), -5.0))
        ball(m, 'head', head, 1.9, 'bark', 7, 4, .16, 4, .9)
        for s in (-1, 1):
            m.panel(f'eye{s}', head + V((s * .95, .45, -1.75)), (s * .35, 1, 0), (s * .45, 0, -1), 1.15, .75, 'light_core')
            snap = .35 + .3 * (f % 2)
            m.fang(f'jaw{s}', head + V((s * 1.1, -.7, -1.2)), unit((s * snap, -.25, -1)), 3.0, .9, '@thorn', (-s * 1.3, 0, 0), 2)
            m.fang(f'horn{s}', head + V((s * 1.0, 1.4, 0)), (s * .5, 1, .5), 2.6, .85, '@thorn', (0, .3, .8), 2)
        for i in range(6):                                                                      # legs, three and three
            s = -1 if i < 3 else 1
            j = i % 3
            ph = q + (math.pi if (j + (s > 0)) % 2 else 0)
            z = -2.6 + j * 2.7
            swing, lift = 1.9 * math.sin(ph), 1.8 * max(0, math.cos(ph))
            hip = core + V((s * 1.7, -.3, z * .8))
            knee = V((s * 5.6, 8.0 + bob * .5 + lift * .6, z * 1.25 + swing * .5))
            foot = V((s * 8.2, .1 + lift, z * 1.7 + swing))
            m.root(f'leg{i}', [hip, (hip + knee) / 2 + (0, .8, 0), knee], .75, .55, '@root_skin', 5)
            m.root(f'shin{i}', [knee, (knee + foot) / 2 + (s * .7, .2, 0), foot], .55, .14, '@root_dark', 4)
            m.panel_thorn(f'spur{i}', knee, unit((s * .4, 1, .2)), 1.7, .8, '@thorn')
        back = [core + V((0, 1.9, 3.4)), core + V((.4, 2.9, .8)), core + V((-.2, 2.6, -2.0))]
        m.thorns('ridge', back, 2.6, 1.0, 6, seed=2, r=0, lean=-.5, start=0, stop=1)
        m.root('tail', through([core + (0, -.4, 3.4), core + (.9 * math.sin(q), .8, 6.2), core + (1.6 * math.sin(q), 2.6, 8.2)], 4), .7, .12, '@root_skin', 4)
        for s in (-1, 1):
            m.leaf(f'leaf{s}', core + V((s * .2, 3.0, 1.8)), core + V((s * 2.9, 5.0, 2.8 + .4 * math.sin(q))), 1.7, (0, 1, 0), '@leaf_young', bend=.4, parts=1)
    return frames('a thornling: roots and thorns on six legs, 18 wide, 12 high, its front to the north, two sparks for eyes. 0 .. 4 its run, over and over (4 is 0 again). .frames(5).smooth(). Pivot 8,0,8', 5, build)


def _pod(m, k, leaves):
    c = V((0, 8, 0))
    with m.turned(place((0, 0, 0), about=(0, 8, 0), size=k)):
        ball(m, 'core', c + (0, -.2, 0), 2.1, 'light_core', 7, 5, tall=1.15)
        for s in (-1, 1):                                                                       # two valves, open by a crack: a pod like a heart
            grid = []
            for y, r, x in ((12.0, .5, 1.6), (11.4, 2.0, 1.8), (9.6, 3.0, 1.6), (7.2, 2.9, 1.0), (5.0, 1.9, .5), (3.2, .5, .1)):
                grid.append([V((s * (.35 + x * .55 + r * math.sin(b)), y, -r * .92 * math.cos(b))) for b in np.linspace(.12, math.pi - .12, 5)])
            m.flap(f'valve{s}', grid, '@husk', back='eggshell_in', flip=s > 0)
    for i in range(leaves):
        a = i * TAU / leaves + .3
        d = V((math.cos(a), math.sin(a), 0))
        m.leaf(f'leaf{i}', c + d * 2.8 + (0, 0, .9), c + d * (6.4 + .3 * (i % 2)) + (0, 0, -.4 + .7 * (i % 2)), 2.7, (0, 0, -1), '@leaf_young' if i % 2 else '@leaf_rose', bend=.5, parts=2)
    for s in (-1, 1):                                                                           # what holds it: from the pod outward
        k = .62 if k < .8 else 1.0
        m.root(f'vein{s}', through([c + (s * .6, 3.8 * k, .5), c + (s * 2.6, 6.0 * k, .9), c + (s * 6.0 * k, 6.8 * k, 1.6)], 4), .55, .14, '@root_skin', 4)
        m.root(f'vein_low{s}', through([c + (s * .4, -4.4 * k, .5), c + (s * 2.0, -6.6, .9), c + (s * 1.4, -9.4, 1.4)], 4), .5, .12, '@root_skin', 4)


@model
def heart_pod():
    return frames('the second heart, ripe: a pod like a heart, light in its crack, in a wreath of leaves, 14 wide, its face to the front. 0 at rest, 1 a beat. .frames(2).smooth(). Pivot 8,8,8', 2, lambda m, f: _pod(m, (1.0, 1.2)[f], 8))


@model
def heart_young():
    return frames('the second heart while it grows: smaller, two leaves. 0 at rest, 1 a beat. .frames(2).smooth(). Pivot 8,8,8', 2, lambda m, f: _pod(m, (.62, .76)[f], 2))


@model
def husks():
    def build(m, f):
        t = (1.0, .45, 0)[f]
        for s in (-1, 1):
            for r in range(5):                                                                  # rows of great leaves like scales
                y = 2 + r * 6.4
                for i in range(4):
                    a = math.radians(-66 + i * 44 + (22 if r % 2 else 0)) * .92
                    d = V((s * math.cos(a), 0, math.sin(a)))
                    rad = (9.6 - .32 * (r - 1.6) ** 2)
                    p = d * rad + (s * 13 * t, y, 0)
                    m.leaf(f'scale{s}{r}{i}', p, p + d * (-1.2 * (r / 4) + 1.0) * 1.0 + (0, 9.2, 0), 8.6, d + (0, .15, 0), '@leaf_young' if (r + i) % 3 else '@leaf_rose', bend=1.0, fold=12, parts=2)
    return frames('a shell of great leaves round a body, 36 high, 22 wide, in two halves. 0 apart .. 2 closed. .frames(3).smooth(). Pivot 8,0,8', 3, build)


@model
def ear():
    def build(m, f):
        t = (0, .5, 1.0)[f]                                                                     # it stands out of the bark, and opens
        lean = math.radians(18 + 34 * t)
        out = lambda x, y, z=0.0: V((x * math.cos(lean) - z * math.sin(lean) - 3.0, 8 + y, -x * math.sin(lean) - z * math.cos(lean) - .5))
        rim = through([out(x, y) for x, y in EAR[:-1]], 16)
        m.root('rim', rim, 1.0, .72, '@bark_skin', 7)
        up, way = out(0, 1) - out(0, 0), out(0, 0, 1) - out(0, 0)
        m.panel('bowl', out(3.5, -.25, -.45), up, way, 9, 15.5, ('@ear_bowl', 1, 0, 0, 1), ('@ear_back', 0, 0, 1, 1))
        fold = [(5.2, 4.2), (5.5, 2.4), (5.0, .4), (4.0, -1.6), (2.9, -3.2), (1.8, -4.0)]             # the fold inside, in two arms above
        m.root('fold', through([out(x, y, .1) for x, y in fold], 7), .7, .4, 'wood_worn', 6)
        m.root('fold_b', through([out(5.0, 1.6, .1), out(3.9, 3.0, .15), out(2.3, 3.7, .1)], 4), .5, .28, 'wood_worn', 6)
        ball(m, 'tragus', out(.25, -.7, .35), .95, 'bark', 7, 4, .06, 2)
        ball(m, 'lobe', out(.9, -6.7, .1), 1.35, 'bark', 8, 5, .06, 5)
        for i, (x, y) in enumerate(((-.6, 4.0), (-1.0, 0), (-.8, -4.0))):                         # grown out of the trunk
            m.root(f'grown{i}', [out(x + 1.4, y), V((-4.6, 8 + y * 1.2, .2)), V((-7.0 + i * .6, 8 + y * 1.5, .8))], 1.1, .3, '@bark_skin', 5)
        m.leaf('leaf', V((-3.6, 14.2, -.4)), V((-1.4, 17.2, -2.0)), 2.2, (.2, .3, -1), '@leaf_ivy', bend=.4, parts=1)
        m.thread('ring', [out(1.2, -7.6, -.2), out(1.7, -8.6, .2), out(.9, -9.4, .2), out(.2, -8.6, .1), out(.7, -7.6, .1)], .34, 'thread')
    return frames('an ear a tree has grown, 16 high, its back at the bark (z 8), listening to the front and to the left. 0 at rest .. 2 pricked up. .frames(3).smooth(). Pivot 8,8,8', 3, build)


@model
def nest():
    def build(m, f):
        t = (.12, .45, .8, 1.0)[f]
        rnd = np.random.RandomState(17)
        for i in range(7):                                                                      # roots break out of the ground and bend to a bowl
            a = i * TAU / 7 + .2
            d, side = V((math.cos(a), 0, math.sin(a))), V((-math.sin(a), 0, math.cos(a)))
            line = [d * 9.4 + (0, -.8, 0), d * 6.6 + (0, .6, 0), d * 6.4 + (0, 3.4, 0) + side * 1.8, d * 5.6 + (0, 5.6, 0) + side * 4.2]
            m.root(f'root{i}', grown(through(line, 5), max(.08, t * 1.2 if t < .84 else 1)), .95 * (.4 + .6 * t), .25, '@root_skin', 5)
        for i in range(44):                                                                     # twigs, laid in from below
            k = i / 44
            a = i * 2.4 + rnd.rand() * .4
            y = .7 + 4.8 * k
            r = 4.2 + 2.3 * math.sin(min(1, k * 1.25) * math.pi / 2)
            come = ease(k * .62, k * .62 + .36, t)
            d = V((math.cos(a), 0, math.sin(a)))
            c = d * r + (0, y, 0)
            c = c + (d * 5.5 + V((0, -y - 2.0, 0))) * (1 - come)
            along = unit(V((-math.sin(a), (rnd.rand() - .5) * .5, math.cos(a))) + d * (rnd.rand() - .4) * .7)
            l = 2.3 + rnd.rand() * 1.5
            m.slab(f'twig{i}', c + along * l, c - along * l, .55 + .2 * rnd.rand(), .5, (0, 1, 0), ('twig', 'bark', 'straw', 'twig', 'wood_dark')[i % 5], ext=.05)
        lid(m, 'bed', (0, .3 + 1.4 * t, 0), 4.4, 'twig', segs=12)
        for i in range(16):                                                                     # straw over it
            a, r = i * 2.4, 3.6 * math.sqrt((i + .5) / 16)
            c, d = V((r * math.cos(a), .45 + 1.6 * t + .1 * (i % 3), r * math.sin(a))), V((math.cos(a * 1.7 + 1), 0, math.sin(a * 1.7 + 1)))
            m.slab(f'straw{i}', c + d * 1.9, c - d * 1.9, .7, .2, (0, 1, 0), 'straw' if i % 3 else 'gold', ext=0)
        for i in range(5):
            a = i * TAU / 5
            k = ease(.6, 1, t)
            p = V((math.cos(a) * 3.0, .4 + 2.0 * t, math.sin(a) * 3.0))
            m.leaf(f'down{i}', p, p + V((-math.sin(a) * 3.0, .7, math.cos(a) * 3.0)) * (.1 + .9 * k), 2.2 * (.1 + .9 * k), (0, 1, 0), '@petal_pale', bend=.3, parts=1)
        for i in range(3):
            a = i * 2.2 + .9
            k = ease(.5, 1, t)
            p = V((math.cos(a) * 6.6, 5.4 * t, math.sin(a) * 6.6))
            m.leaf(f'leaf{i}', p, p + V((math.cos(a) * 2.8, 2.6, math.sin(a) * 2.8)) * (.1 + .9 * k), 2.2 * (.1 + .9 * k), (0, 1, 0), '@leaf_young', bend=.4, parts=2)
    return frames('a nest that weaves itself out of roots and twigs, 20 wide, 8 high. 0 roots only .. 3 done, down in it. .frames(4).smooth(). Pivot 8,0,8', 4, build)


@model
def nest_light():
    m = Thing('what lies in the nest: a small star in a soft light, 12 wide, standing over it; white: tint it. .unshaded().seeThrough(). Pivot 8,8,8')
    m.stand('halo', '@halo', (0, 8, 0), 16, 16)
    m.stand('star', '@star', (0, 8, -.2), 8, 8)
    return m


@model
def torn_root():
    m = Thing('a sprout pulled out by its roots, 20 high: two leaves above, pale roots below, crumbs of soil in them. Pivot 8,8,8')
    pts = through([(0, 8, 0), (.5, 11, .2), (-.2, 13.6, 0)], 3)
    m.root('stem', pts, .8, .5, '@stem_skin', 5)
    top = V(pts[-1])
    for s in (-1, 1):
        m.leaf(f'leaf{s}', top, top + (s * 4.4, 2.2, .3 * s), 3.0, (-s * .3, 1, -.3), '@leaf_young', bend=.8, parts=2)
    ball(m, 'nut', (0, 7.4, 0), 1.9, 'wood_worn', 7, 4, .08, 1, 1.1)
    rnd = np.random.RandomState(4)
    for i in range(9):
        a, r = i * 2.4, 1.6 + 2.8 * rnd.rand()
        l = 5 + rnd.rand() * 5
        w = V((math.cos(a + 1.2), 0, math.sin(a + 1.2)))
        m.root(f'root{i}', through([(math.cos(a) * .9, 6.4, math.sin(a) * .9), V((math.cos(a) * r, 6.4 - l * .4, math.sin(a) * r)) + w, V((math.cos(a) * r * .8, 6.4 - l * .8, math.sin(a) * r * .8)) - w, (math.cos(a) * r * 1.3, 6.4 - l, math.sin(a) * r * 1.3)], 5), .5, .1, '@root_pale', 4)
        if i % 2:
            ball(m, f'soil{i}', (math.cos(a) * r, 6.2 - l * .5, math.sin(a) * r), .75, 'soil', 5, 3, .3, i)
    return m


@model
def claw():
    def build(m, f):
        g = (.06, .62, 1.0)[f]
        rnd = np.random.RandomState(8)
        for i in range(5):
            a = (i - 2) * .62
            d = V((math.sin(a), 0, -math.cos(a)))
            side = V((-d[2], 0, d[0])) * (rnd.rand() - .5) * 2.4
            h, out = 9 + 5 * rnd.rand() - abs(i - 2), 6 + 2.5 * rnd.rand()
            line = through([d * .8 + (0, -1.0, 0), d * 1.6 + side + (0, h * .55, 0), d * out * .55 + side * .6 + (0, h, 0), d * out + (0, h * .82, 0), d * (out + 1.6) + (0, h * .52, 0)], 7)
            pts = grown(line, .1 + .9 * g)
            m.root(f'root{i}', pts, 1.15 * (.45 + .55 * g), .14, '@root_skin' if i % 2 else '@root_dark', 5)
            p = V(pts[4])
            k = .12 + .88 * ease(.4, 1, g)
            if i % 2 == 0:
                m.leaf(f'leaf{i}', p, p + (d * 1.6 + side * .5 + (0, 3.0, 0)) * k, 2.2 * k, (0, 1, .3), '@leaf_young', bend=.4 * k, parts=2)
        for i in range(6):                                                                      # clods it threw up
            a, r = i * TAU / 6, 2.6 + rnd.rand() * 1.6
            ball(m, f'clod{i}', (math.cos(a) * r, .3, math.sin(a) * r), .9 + .5 * rnd.rand(), 'soil', 5, 3, .3, i)
    return frames('a bunch of roots that breaks out of the ground, 14 high, and bends over to the front. 0 .. 2. .frames(3).smooth(). Pivot 8,0,8', 3, build)
