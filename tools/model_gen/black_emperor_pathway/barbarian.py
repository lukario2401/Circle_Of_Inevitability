"""Shelf 'barbarian': key 2. Fists and dust: what the law cannot solve, force will. The hand that does it is made of ruled stone: that, too, is one of the rules."""
import math

import numpy as np

import emblems  # noqa: F401
from common import clumps, ground_cracks, ground_ring, shards, slabs_up, stamp
from kit import TAU, V, Thing, ball, frames, lathe, lerp, lid, place, polar, shelf, states, unit

barbarian = shelf('barbarian')


def great_fist(m, name, wrist, way, palm, size, curl, spread=1.0, right=1, cuff=True, look='ruled_stone', nail='gold'):
    """The hand of the Barbarian: ruled black stone, gold on its nails and knuckles, a broad band round the wrist."""
    wrist, way = V(wrist, float), unit(way)
    m.fist(name, wrist, way, palm, size, look, curl, spread, right, nail)
    if cuff:
        m.limb(name + 'w', [wrist - way * size * .5, wrist - way * size * .1, wrist + way * size * .1], size * .24, size * .21, 'black_stone', 8, n=2)
        for i, (t, r) in enumerate(((-.08, .235), (-.42, .26))):
            m.ring_of(f'{name}c{i}', tuple(wrist + way * size * t), size * r, size * .07, size * .1, 'gold', 12, tuple(way))


@barbarian
def head_on():
    """Head-On: the wave of air and dust in front of somebody who simply runs straight ahead. Frames 0 1 2 roll. Put it on the runner."""
    def build(m, f):
        for i in range(7):                                               # lines of the world that bend round him
            y = 4 + i * 4.6
            sway = math.sin(f * TAU / 3 + i * 1.7)
            for s in (-1, 1):
                r = 10.5 + 1.8 * math.sin(math.pi * i / 6) + .6 * sway
                pts = [V((s * r * math.sin(t * 1.9) * (1 + .18 * t), y + (t * 2.2 - .6) * (i - 3) * .35, -r * 1.25 * math.cos(t * 1.9) + 9 * t * t)) for t in np.linspace(0, 1, 9)]
                for j in range(8):
                    m.slab(f'l{i}{s}{j}', pts[j], pts[j + 1], (1.5, .9)[i % 2] * (1 - .09 * j), .45, unit(V((pts[j][0], 0, pts[j][2]))), 'light_gold' if i % 2 else 'wind', ext=.1)
        for s in (-1, 1):                                                # plates of pressed air
            for i in range(3):
                for j in range(4):
                    a = s * (.035 + i * .075)
                    r = 9.4 + .5 * math.sin(f * 2.1 + i + j)
                    m.panel(f'a{s}{i}{j}', polar(a, r, 5.5 + j * 6.6), (0, 1, 0), polar(a, 1), 4.6, 6.4, 'dust_air', 'dust_air')
        rnd = np.random.RandomState(3)
        for i in range(12):                                              # what his feet tear up
            s = 1 if i % 2 else -1
            t = (i / 12 + f / 3) % 1
            c = V((s * (5 + 12 * t + 2 * rnd.rand()), 1.2 + 5 * t * (1 - t) * 3, -9 + 24 * t))
            ball(m, f'd{i}', tuple(c), 1.6 + 2.2 * math.sin(math.pi * t), 'dust', 6, 3, .2, i)
        shards(m, 's', [((s * 5, 2, -8 + i * 5), (s * (6 + i * 2), 5 + (i % 3) * 3, 6 + i * 2)) for i in range(5) for s in (-1, 1)], (f + 1) / 3, ('earth', 'rubble'), seed=4, size=(1, 2.2), thick=1.2, fall=3)
    return frames('the bow wave of somebody who runs straight ahead', 3, build)


@barbarian
def grip():
    """Thrown Out: a hand of ruled stone closes round somebody's middle. Frames 0 open, 1 closing, 2 holds. The one it holds stands at (8, 0, 8)."""
    def build(m, f):
        back = (9, 4, 1)[f]
        great_fist(m, 'h', (0, 13.5, 14 + back), (0, .02, -1), (1, .05, 0), 21, (.08, .4, .62)[f], .9)
        for i in range(8):                                               # the air gives way
            a = i / 8 * TAU
            d = V((math.sin(a), math.cos(a), 0))
            r = (12, 10, 8.6)[f]
            m.slab(f'r{i}', V((0, 14, -3)) + d * (r + 3.4), V((0, 14, -3)) + d * r, .8, .4, (0, 0, -1), 'light_gold')
    return frames('a hand of ruled stone takes hold', 3, build)


@barbarian
def impact():
    """Where somebody thrown comes down, or a fist strikes the ground: 4 blocks wide. Frames 0 strikes, 1 bursts, 2 lies there."""
    def build(m, f):
        k = (.45, 1.0, .82)[f]
        ground_cracks(m, 'c', 9, 32 * (.6, 1, 1)[f], 2.6, 'black_stone', 6)
        ground_cracks(m, 'g', 9, 24 * (.6, 1, 1)[f], 1.2, 'gold', 6, y=.42, depth=.3)
        slabs_up(m, 'a', 9, 9 + 2 * k, 9, (18, 46, 34)[f], 'earth', 'rubble', 2, 2.2, y=.6 + 1.6 * k)
        slabs_up(m, 'b', 11, 17 + 3 * k, 8.5, (8, 28, 20)[f], 'earth', 'rubble', 5, 1.8, y=.2 + 1.0 * k)
        lid(m, 'pit', (0, .5, 0), 8, 'black_rough', segs=12)
        places = [(polar(i / 16 + .02, 7 + i % 4 * 3, 2), polar(i / 16 + .02, 7 + (i * 5) % 9, (11, 17, 8, 14)[i % 4])) for i in range(16)]
        shards(m, 's', places, (.25, 1.0, 1.15)[f], ('rubble', 'earth', 'dust'), seed=8, size=(1.4, 3.4), thick=1.8, fall=(0, 4, 15)[f])
        clumps(m, 'd', [(polar(i / 10, (9, 19, 25)[f], 2.5 + (i % 3)), (2, 3.6, 2.0)[f] * (1 + .3 * (i % 2))) for i in range(10)], 'dust_air', 3)
    return frames('the ground where somebody came down', 3, build)


@barbarian
def fist():
    """Break It Down: one blow. A fist of ruled stone as big as a door. It strikes to the front."""
    m = Thing('a fist that no wall was made for')
    great_fist(m, 'f', (0, 15, 9), (0, 0, -1), (0, -1, 0), 27, 1.0)
    for i in range(4):                                                   # brass on its knuckles
        x = (i - 1.5) * 3.9
        with m.turned(place((x, 18.4, -5.5), x=-35)):
            m.brick(f'k{i}', (-1.7, -.6, -2.4), (1.7, 1.2, 2.4), 'gold')
            m.stud(f'kk{i}', (0, 1.4, 0), 1.2, 'gold_bright')
    for i in range(7):                                                   # it is fast
        a = i / 7
        p = V((math.sin(a * TAU) * 12, 15 + math.cos(a * TAU) * 11, 4))
        m.ray(f's{i}', p, p + (0, 0, 15 + (i * 5) % 9), 1.3, 'light_gold', .5, unit(p - (0, 15, 4)), parts=3)
    return m


@barbarian
def broken_shield():
    """The shield that was in the way: it cracks across and falls in five pieces. Frames 0 whole, 1 cracked, 2 apart, 3 gone."""
    def build(m, f):
        k = (0, .12, .55, 1.0)[f]
        pieces = (((-6, -4), (11, 22), (-9, 5, -6, -12)), ((-4, 3), (13, 22), (1, 10, -9, 6)), ((3, 6), (9, 22), (10, 4, -5, 14)), ((-6, 0), (0, 11), (-7, -6, -8, -9)), ((0, 6), (0, 9), (6, -9, -7, 10)))
        for i, ((x0, x1), (y0, y1), (dx, dy, dz, r)) in enumerate(pieces):
            c = V(((x0 + x1) / 2, (y0 + y1) / 2 + 3, 0))
            w, h = (x1 - x0) / 2, (y1 - y0) / 2
            with m.turned(place(tuple(c + V((dx, dy * k, dz)) * k * .8), x=r * 6 * k, y=r * 5 * k, z=r * 4 * k)):
                m.brick(f'w{i}', (-w, -h, -.6), (w, h, .6), 'wood_light')
                m.brick(f'e{i}', (-w * .92, -.8, -1.0), (w * .92, .8, -.5), 'iron')
                for s in (-1, 1):
                    if (s < 0 and x0 == -6) or (s > 0 and x1 == 6):
                        m.brick(f'r{i}{s}', (s * w - .7, -h, -1.0), (s * w + .7, h, 1.0), 'iron')
                    m.brick(f'j{i}{s}', (s * w * .55 - .5, s * h - .9, -.75), (s * w * .55 + .5, s * h + .7, .5), 'wood')
        rnd = np.random.RandomState(2)
        shards(m, 's', [((0, 14, 0), ((rnd.rand() - .5) * 22, (rnd.rand() - .4) * 20, -5 - rnd.rand() * 8)) for _ in range(14)], k, ('wood_light', 'wood', 'iron'), seed=3, size=(.6, 1.6), thick=.5)
        for i in range(8):
            a = i / 8 * TAU + .2
            d = V((math.sin(a), math.cos(a), 0))
            b = (.05, .5, 1, .3)[f]
            m.ray(f'z{i}', V((0, 14, -1.6)) + d * 3 * b, V((0, 14, -1.6)) + d * 13 * b, 2.0 * b + .1, 'light_gold', .4)
    return frames('a shield that was in the way', 4, build)


@barbarian
def wall_breach():
    """The hole he leaves in a wall, a dome or a locked door: 3 blocks high. Frames 0 struck, 1 bulges, 2 bursts, 3 stands open. He came from the front."""
    def build(m, f):
        rnd = np.random.RandomState(14)
        k = (0, .16, .7, 1.0)[f]
        n = 0
        for j in range(8):                                               # courses of stone round a jagged hole
            y = j * 6
            for i in range(9):
                x = (i - 4) * 8 + (4 if j % 2 else 0) - 2
                u, v = x / 25, (y - 20) / 23
                d = u * u + v * v + (rnd.rand() - .5) * .16
                look = ('rubble', 'black_stone', 'rubble', 'black_edge')[rnd.randint(4)]
                r = rnd.rand(4) - .5
                if d < .62:                                              # these fly
                    out = V((x * .7 + r[0] * 10, (y - 20) * .6 + 5, 26 + 20 * rnd.rand())) * k
                    at = V((x, y + 3, 0)) + out - V((0, 10 * k * k, 0))
                    at[1] = max(2.2, at[1])
                    with m.turned(place(tuple(at), x=r[1] * 260 * k, y=r[2] * 220 * k, z=r[3] * 200 * k)):
                        m.brick(f'b{n}', (-3.8, -2.85, -2.6), (3.8, 2.85, 2.6), look)
                elif d < 1.5:
                    lean = max(0, 1.5 - d) * 16 * (0, .4, 1, 1)[f]
                    with m.turned(place((x, y + 3, 0), x=-lean * r[1], y=lean * r[2], z=lean * r[3])):
                        m.brick(f'b{n}', (-3.85, -2.9, -3), (3.85, 2.9, 3), look)
                n += 1
        for i in range(10):
            a = i / 10 * TAU + .3
            d = V((math.sin(a) * 1.0, math.cos(a) * .95, 0))
            r0, r1 = (2, 8, 17, 19)[f], (12, 20, 27, 26)[f]
            m.ray(f'c{i}', V((0, 21, -3.2)) + d * r0, V((0, 21, -3.2)) + d * r1, (1.6, 2.6, 2.2, 1.2)[f], 'gold', .5)
        clumps(m, 'd', [(((i - 3.5) * 5, 3 + (i * 7) % 24, 6 + 16 * k), .6 + 5 * k * (1 - k * .55)) for i in range(8)], 'dust_air', 5)
    return frames('a wall with a hole the size of a fist and then some', 4, build)


def broken_chain(m, name, start, way, links, r, k, seed, look='iron', end='ember'):
    """A chain that was torn: its links swing apart by k."""
    rnd = np.random.RandomState(seed)
    way = unit(way)
    for i in range(links):
        t = rnd.rand(3) - .5
        at = V(start, float) + way * r * 1.75 * i + V((way[0] * 3 + t[0] * 5, -1.5 * i * k, way[2] * 3 + t[1] * 5)) * k * (i + 1) / links * 1.6
        with m.turned(place(tuple(at), x=t[0] * 160 * k, y=(90 if i % 2 else 0) + t[1] * 160 * k, z=t[2] * 160 * k)):
            with m.turned(place((0, 0, 0), z=math.degrees(math.atan2(-way[0], way[1])) if abs(way[2]) < .7 else 0, x=90 if abs(way[2]) > .7 else 0)):
                m.ring_of(f'{name}{i}', (0, 0, 0), r, r * .45, r * .5, look if i < links - 1 else end, 8, (0, 0, 1))


@barbarian
def contempt():
    """Contempt: everything that was meant to hold him lies in pieces round his feet, and a ring of pressed air stands round him. Frames 0 snaps, 1 flies, 2 falls."""
    def build(m, f):
        k = (.15, .75, 1.3)[f]
        for i in range(6):
            a = i / 6 + .04
            d = polar(a, 1)
            broken_chain(m, f'c{i}', tuple(d * (6 + 2 * k) + (0, (21, 14, 7)[i % 3] * (1 - .3 * k), 0)), tuple(d + (0, .15, 0)), 4, 2.7, k, i)
        for j, (y, r, look) in enumerate(((2, 13, 'gold'), (15, 11, 'light_gold'), (27, 9, 'light_gold'))):
            for i in range(20):
                p, q = (polar((i + t) / 20 + j * .02 + f * .015, r + 2.2 * k + .9 * math.sin((i + t) * TAU / 5 + f), y + .7 * math.sin((i + t) * TAU / 4 + j)) for t in (0, .82))
                m.slab(f'r{j}{i}', p, q, (1.5, .8, .6)[j], .5, unit(V((p[0], 0, p[2]))), look)
        ground_cracks(m, 'g', 7, 17, 1.6, 'black_stone', 9)
    return frames('nothing holds him', 3, build)


@barbarian
def contempt_count():
    """How much stronger his next blow has become: a fist, and one gold tile lit for each blow he took. Frame n = n blows (0 to 4)."""
    def build(m, f):
        great_fist(m, 'f', (0, 3.4, 0), (0, 1, 0), (0, 0, -1), 9.5, 1.0, cuff=False)
        lathe(m, 'w', [(2.2, 4.2), (2.4, 1)], 'black_stone', 8)
        for i in range(4):
            s = -1 if i % 2 else 1
            y = 5 + (i // 2) * 5
            x = s * 8.2
            on = i < f
            with m.turned(place((x, y, 0), z=45)):
                m.brick(f'q{i}', (-1.7, -1.7, -.5), (1.7, 1.7, .5), 'gold_bright' if on else 'black_edge')
                m.brick(f'e{i}', (-2.1, -2.1, -.1), (2.1, 2.1, .4), 'gold' if on else 'iron')
            if on:
                for j in range(3):
                    m.ray(f'l{i}{j}', (x + s * 2.6, y + (j - 1) * 1.2, 0), (x + s * (5 + (j == 1)), y + (j - 1) * 2.6, 0), .8, 'light_gold', .4)
    return states('what he has taken makes the next blow stronger', 5, build)


@barbarian
def trial_ring():
    """Trial by Combat: a ring 12 blocks wide rises round two people: black posts, three ropes of gold, ruled lines on the ground. Frames 0 lies flat to 3 stands."""
    def build(m, f):
        k = (.02, .35, .75, 1.0)[f]
        n, r = 16, 96
        tall = 26
        ground_ring(m, 'o', r, 3.2, 'black_edge', 48, .4, .8)
        ground_ring(m, 'g', r, 1.0, 'light_gold', 48, .9, .4)
        ground_ring(m, 'i', r - 5, .8, 'gold', 48, .3, .4, .35)
        for i in range(n):
            a = i / n
            p = polar(a, r)
            big = i % 4 == 0
            h, w = tall * k * (1.35 if big else 1), 3.4 if big else 2.2
            with m.turned(place(tuple(p), y=-a * 360)):
                m.brick(f'p{i}', (-w, 0, -w), (w, h, w), 'black_stone')
                m.brick(f'f{i}', (-w * 1.4, 0, -w * 1.4), (w * 1.4, 2.4 * min(1, k * 2), w * 1.4), 'black_edge')
                m.brick(f'h{i}', (-w * 1.3, h - 1.2, -w * 1.3), (w * 1.3, h + .8, w * 1.3), 'gold')
                m.stud(f's{i}', (0, h + 2.4 * k + .4, 0), 2.2 if big else 1.4, 'gold')
                for s in (-1, 1):
                    m.brick(f'l{i}{s}', (-w * .35, h * .2, s * w - .3), (w * .35, h * .8, s * w + .3), 'gold_dark')
            for j, y in enumerate((.32, .6, .88)):
                q = polar((i + 1) / n, r)
                mid = (p + q) / 2 * .985 - V((0, 1.4 * k, 0))
                u = V((0, tall * k * y, 0))
                for t, (x, z) in enumerate(((p, mid), (mid, q))):
                    m.slab(f'r{i}{j}{t}', x + u, z + u, 1.2, 1.2, (0, 1, 0), 'rope' if j == 1 else 'gold')
    return frames('the ring of a trial by combat', 4, build)


@barbarian
def trial_scales():
    """The scales of the trial: whoever does more damage weighs more, and was right. Frames 0 left far ahead, 2 even, 4 right far ahead. After the Duke's verdict mark."""
    def build(m, f):
        tip = (-20, -10, 0, 10, 20)[f]
        lathe(m, 'foot', [(2.2, 1.6), (4.6, 1.2), (5.2, 0)], 'black_stone', 12)
        lid(m, 'footl', (0, 0, 0), 5.2, 'black_stone', (0, -1, 0), 12)
        m.ring_of('footr', (0, 1.2, 0), 4.8, .5, .5, 'gold', 16)
        m.limb('post', [(0, 1.2, 0), (0, 14, 0)], 1.1, .8, 'gold', 8, n=2)
        for y in (4, 9):
            m.ring_of(f'pr{y}', (0, y, 0), 1.3, .5, .7, 'gold_dark', 10)
        m.fist('hand', (0, 13.4, 0), (0, 1, 0), (0, 0, -1), 5.0, 'ruled_stone', .92, nail='gold')
        a = math.radians(tip)
        arm = V((math.cos(a), math.sin(a), 0))
        c = V((0, 16.2, -1.2))
        for s in (-1, 1):
            end = c + arm * s * 10.5
            m.slab(f'b{s}', end, c, 1.1, 1.0, (0, 0, -1), 'gold')
            m.slab(f'bb{s}', c + arm * s * 5, c, 1.7, 1.2, (0, 0, -1), 'gold_dark')
            m.stud(f'e{s}', tuple(end), 1.0, 'gold_bright')
            pan = end - V((0, 8.4, 0))
            for i in range(3):
                m.thread(f't{s}{i}', [end, pan + polar(i / 3 + .08, 4.0, .6)], .28, 'silver_dark')
            with m.turned(place(tuple(pan))):
                lathe(m, f'p{s}', [(4.3, .8), (3.6, -.4), (1.6, -1.2)], 'gold', 12)
                lid(m, f'pi{s}', (0, .1, 0), 3.9, 'gold_dark', segs=12)
                lid(m, f'pu{s}', (0, -1.2, 0), 1.6, 'gold', (0, -1, 0), 12)
                side = 'light_gold' if s > 0 else 'ember'                # yours on the left as you read it, theirs on the right
                ball(m, f'w{s}', (0, 1.9, 0), 2.2, side, 8, 4, .12, 2)
                for i in range(5):
                    d = polar(i / 5, 1.2, 0)
                    m.ray(f'f{s}{i}', tuple(d + (0, 2.8, 0)), tuple(d * 1.4 + (0, 6 + (i % 2) * 1.4, 0)), 1.5, side, .5, unit(d))
    return frames('the scales of a trial by combat', 5, build)


@barbarian
def trial_right():
    """The verdict over whoever did more damage."""
    m = Thing('whoever did more damage was right')
    stamp(m, 'IN THE RIGHT', 'gold', 4.6, 6)
    return m


@barbarian
def trial_wrong():
    """The verdict over the other one."""
    m = Thing('and the other one was not')
    stamp(m, 'IN THE WRONG', 'ink_red', 4.6, -6)
    return m
