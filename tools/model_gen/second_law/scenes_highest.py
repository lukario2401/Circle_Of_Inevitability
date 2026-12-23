"""The effects of keys 6 and 7 as they stand in the game: the poses here are the ones SecondLawFxHighest.java gives them.

    python3 tools/model_gen/second_law/highest.py scenes out_folder [only these]
"""
import math
import os

import numpy as np

from look import Body, Item as Any, K, cow, grid, scene

BIG = (460, 380)
G = dict(ground=True)
P = dict(eye=(1.5, 2.1, 3.4), target=(0, .95, 0), size=BIG, fov=46)
HEAD = 30.4 / 16
MID = (8, 8, 8)


def Item(name, *a, **kw):
    return Any('highest/' + name, *a, **kw)


def lit(name, *a, **kw):
    return Item(name, *a, lit=True, **kw)


def along(name, a, b, w, piece, light=True, spin=0, **kw):
    """Pieces 'piece' blocks long at scale 1 set end to end from a to b, their top the way it goes."""
    a, b = np.array(a, float), np.array(b, float)
    d = b - a
    long = float(np.linalg.norm(d))
    d /= long
    yaw, pitch = math.degrees(math.atan2(-d[0], d[2])), 90 - math.degrees(math.asin(d[1]))
    n = max(1, round(long / (piece * 2)))
    return [Item(name, a + d * long * i / n, yaw=yaw, pitch=pitch, scale=(w, long / n / piece, w), lit=light, pose=dict(spin=spin), **kw) for i in range(n)]


def hand(at=(0, 0, 0), yaw=0, k=1.0, frame=2, size=1.0, arm=1, shift=(0, 0)):
    """shift: how much further out and up the shoulder is than a person's, in the body's own measure."""
    u = K * k / 16
    wrist = dict(right=(-9.4 + shift[0]) * u, up=(33 + shift[1]) * u, forward=1.4 * u)
    return [Item('left_arm', at, yaw=yaw, scale=K * k, frame=arm, pose=dict(right=shift[0] * u, up=shift[1] * u)), Item('left_hand', at, yaw=yaw, scale=size, frame=frame, pose=wrist),
            lit('hand_halo', at, yaw=yaw, scale=3.0 * size, pivot=MID, pose=dict(right=wrist['right'], up=wrist['up'] + .62 * size, forward=-.35 * size))]


def ring(name, r, high, piece=8, most=40):
    """Pieces 'piece' blocks wide side by side round a circle, their fronts looking in."""
    n = min(most, max(8, round(math.tau * r / piece / 1.2)))
    k = 2 * r * math.tan(math.pi / n) / piece
    return [lit(name, (r * math.sin(a), 0, r * math.cos(a)), yaw=180 - math.degrees(a), scale=(k, high, k)) for a in np.arange(n) * math.tau / n]


def pictures():
    me = Body()
    other = Body((0, 0, 7), 180, color=(.5, .36, .33))
    yield 'certain death: it gathers', scene([me, Item('death_seed', (-.36, .95, .5), pivot=MID, scale=1.0, frame=1), *along('death_line', (0, 1.45, .6), (0, 1.45, 60), .5, 4),
                                              *[lit('death_floor', (0, .03, z), yaw=0, scale=(.8, 1, 1)) for z in range(1, 60, 4)]], (3.2, 3.4, -3.5), (0, 1, 5), BIG, 56, **G)
    yield 'the warning, seen by the victim', scene([me, Item('death_seed', (-.36, .95, .5), pivot=MID, scale=1.0, frame=1.5), *along('death_line', (0, 1.45, .6), (0, 1.45, 60), .5, 4),
                                                    *[lit('death_floor', (0, .03, z), yaw=0, scale=(.8, 1, 1)) for z in range(1, 60, 4)]], (.5, 1.75, 14), (0, 1.1, 0), BIG, 62, **G)
    beam = lambda b, w=1.5: along('death_beam', (0, 1.4, .7), b, w, 4, False)
    yield 'certain death', scene([me, other, *beam((0, 1.4, 60)), *[Item('death_ring', (0, 1.4, z), pitch=90, scale=1.1) for z in (2, 9, 20)]], (6.5, 3.6, -1.5), (0, 1.3, 6), BIG, 58, **G)
    yield 'certain death from the front', scene([me, *beam((0, 1.4, 60)), *[Item('death_ring', (0, 1.4, z), pitch=90, scale=1.1) for z in (2, 9)]], (3.6, 2.6, 13), (0, 1.3, 2), BIG, 56, **G)
    yield 'dead on the spot', scene([Any('husk', scale=K, frame=1.2, color=0xFF3A5A48), Item('death_spikes', scale=1.1, frame=1), Item('death_star', (0, .02, 0), scale=1.9)], (2.4, 2.4, 4.2), (0, .9, 0), BIG, 50, **G)
    yield 'dying', scene([me, Item('dying_veins', scale=K), Item('dying_candle', (0, HEAD + .2, 0), scale=.62, frame=.3)], (1.6, 2.4, 4), (0, 1.4, 0), BIG, 46, **G)
    path = [(0, 1.4, .5), (0, 1.8, 6), (5, 1.8, 8), (5, 1.2, 14)]
    sure = [i for a, b in zip(path, path[1:]) for i in along('sure_beam', a, b, .55, 2)] + [lit('sure_joint', p, pivot=MID, scale=.7) for p in path[1:-1]]
    yield 'sure hit: round two corners', scene([me, Body((5, 0, 14.4), 180, color=(.5, .36, .33)), *sure, lit('sure_head', path[-1], pivot=MID, pitch=90, scale=.8), lit('sure_star', (5, 1.2, 14), pivot=MID, scale=2.2, yaw=0)],
                                               (9.5, 7.5, -1), (2.5, .8, 7), BIG, 60, **G)
    yield 'sure hit, close', scene([me, *along('sure_beam', path[0], path[1], .55, 2)], (2.6, 2.2, -.6), (0, 1.4, 3), BIG, 50, **G)
    yield 'sure hit: the arm', scene([me, lit('sure_arm', scale=K)], (2.2, 1.9, 2.6), (.2, 1.05, 0), BIG, 42, **G)
    whip = [(.35 + 2.4 * math.sin(t * math.pi) * (1 - t), 1.1 + 1.5 * math.sin(t * math.pi), 9 * t) for t in np.linspace(0, 1, 9)]
    yield 'sure hit: the whip', scene([me, Body((0, 0, 9.3), 180, color=(.5, .36, .33)), *[i for k, (a, b) in enumerate(zip(whip, whip[1:])) for i in along('sure_beam', a, b, .42 - .03 * k, 2)],
                                       lit('sure_star', (0, 1.2, 8.9), pivot=MID, scale=1.7)], (7, 4, 0), (0, 1.3, 4.5), BIG, 58, **G)
    yield 'the left hand: closed', scene([me, *hand(frame=.2, arm=.3)], (.6, 2.2, 5.4), (-.3, 1.6, 0), BIG, 48, **G)
    yield 'the left hand', scene([me, *hand()], (.6, 2.2, 5.4), (-.3, 1.6, 0), BIG, 48, **G)
    yield 'the left hand from behind', scene([me, *hand(frame=2.6)], (-2.4, 2.4, -4.6), (-.3, 1.6, 0), BIG, 48, **G)
    yield 'grown, as large as a door', scene([me, *hand(size=1.9, frame=2.5)], (1.4, 2.4, 8), (-.4, 2.3, 0), BIG, 48, **G)
    form = [Any('higher/' + n, scale=1.82, frame=0) for n in ('swollen', 'swollen_sores')]
    yield 'grown, on the swollen body', scene([*form, *hand(size=2.2, k=1.82 / K, shift=(-3.4, 2.6), frame=2.5)], (2.4, 3.4, 9), (-.6, 3.1, 0), BIG, 52, **G)
    yield 'the hand of the time giant', scene([*[Any('higher/' + n, scale=4, frame=0) for n in ('time_giant', 'time_giant_water')], *hand(size=3.8, k=4 / K, shift=(-1.5, 0), frame=2.5)], (4, 5, 19), (-1, 5.6, 0), BIG, 56, **G)
    yield 'the hand of the god of decay', scene([Any('higher/god_of_decay', scale=5.3, frame=0), *hand(size=4.4, k=5.3 / K, shift=(-2.4, 7.4), frame=2.5)], (5, 6, 28), (-1.5, 8, 0), BIG, 56, **G)
    yield 'it holds someone', scene([me, lit('hand_print', (0, 1.62, .42), pivot=MID, scale=.95)], (1.4, 2.2, 3.2), (0, 1.35, 0), BIG, 42, **G)
    yield 'withering palm', scene([me, Item('wither_palm', (0, .1, 1.35), scale=1.75, frame=1), lit('palm_swirl', (0, 1.35, 1.1), pivot=MID, scale=2.9)], (2.4, 2.2, 5), (0, 1.2, .6), BIG, 48, **G)
    yield 'withering palm: against an arrow', scene([me, Item('wither_palm', (0, .1, 1.35), scale=1.75, frame=2), lit('palm_swirl', (0, 1.35, 1.1), pivot=MID, scale=2.9), Item('rot_burst', (.3, 1.6, 1.9), pivot=MID, scale=1.1)], (-3.4, 2, 3.4), (0, 1.2, .8), BIG, 48, **G)
    yield 'grave dirt: ripped up', scene([me, Item('grave_hole', (0, .02, 1.3), scale=1.1), Item('grave_clod', (-.2, 1.2, .9), pivot=MID, scale=.75)], (2.6, 2.4, 3.8), (0, .8, .6), BIG, 48, **G)
    shots = [((math.sin(k * 5) * 1.2, 1.2 + math.cos(k * 3) * .5, 2 + k * .9), (math.sin(k * 5) * .08, .02, 1)) for k in range(12)]
    yield 'grave dirt: it flies', scene([me, *[Item('grave_shot', p, pivot=MID, yaw=math.degrees(math.atan2(-d[0], d[2])), pitch=90, scale=.7) for p, d in shots]], (6, 2.6, 4), (0, 1, 5), BIG, 60, **G)
    rim = [Item('decline_rim', (14 * math.sin(a), 0, 14 * math.cos(a)), yaw=180 - math.degrees(a), frame=i % 2) for i, a in enumerate(np.arange(-3, 4) * .57)]
    yield 'decline: its edge', scene([Body((0, 0, 9), 0), *rim], (3, 2.2, 5), (0, 1.2, 14), BIG, 64, **G)
    yield 'decline: near the caster', scene([me, *[Item('rust_ground', (x, .02, z), scale=s, yaw=y) for x, z, s, y in ((0, 0, 1.2, 0), (4.6, 1.5, .8, 60), (-4, 3, .9, 20), (2, -4.8, .8, 120), (-3.6, -3.6, .7, 200))],
                                             *[Item('drift', (x, y, z), pivot=MID, scale=1.2, yaw=70) for x, y, z in ((2, 1.4, 1.5), (-2.6, .9, 2), (.5, 2.1, -2.2), (-4, 1.6, -1))]], (5.5, 4, 8), (0, .8, 0), BIG, 52, **G)
    r = 24
    dial = [lit('dial', (0, .04, 0), scale=14), Item('dial_hand_long', (0, .1, 0), yaw=30, scale=(14, 4, 14)), Item('dial_hand_short', (0, .16, 0), yaw=140, scale=(14, 4, 14))]
    drops = [Item('time_drop', (x, y, z), pivot=MID, scale=s) for x, y, z, s in ((4, 2.2, 3, .55), (-5, 3.2, 1, .7), (2, 4, -5, .5), (-3, 1.4, 5.6, .5), (7, 3, -2, .6))]
    yield 'the pace of time', scene([me, *dial, *drops, *ring('rim_water', r, 1)], (8, 6.5, 14), (0, .6, 0), BIG, 56, **G)
    yield 'the pace, from its edge', scene([Body((0, 0, 19), 180), *dial, *drops, *ring('rim_water', r, 1)], (3, 3.4, 30), (0, 1.2, 0), BIG, 60, **G)

    def moments(cut=None, t=0):
        y = HEAD + .75
        out = []
        for i, n in enumerate(('moment_begin', 'moment_course', 'moment_end')):
            x = (i - 1) * .74
            gone = i == cut
            out.append(Item(n, (x, y - (.5 * t if gone else 0), .05), pivot=MID, scale=.6, color=0xFF808890 if gone and t else 0xFFFFFFFF, pose=dict(roll=-50 * t if gone else 0)))
        for i in (0, 1):
            if cut is None or not t or (i != cut and i + 1 != cut):
                out.append(Item('moment_link', ((i - .5) * .74, y, 0), pivot=MID, scale=(.42, .6, .6)))
        if cut is not None and not t:
            out.append(lit('moment_blade', ((cut - 1) * .74, y, .2), pivot=MID, scale=.95, roll=24))
        return out
    A = dict(eye=(.9, 2.7, 4.6), target=(0, 1.75, 0), size=BIG, fov=44)
    yield 'cut the moment', scene([me, *moments(1)], **A, **G)
    yield 'no outcome', scene([me, *moments(2, 1)], **A, **G)
    yield 'old age', scene([me, Item('cobwebs', scale=K, frame=2.4), lit('dial', (0, .04, 0), scale=3), Item('dial_hand_long', (0, .07, 0), yaw=30, scale=3), Item('dial_hand_short', (0, .09, 0), yaw=200, scale=3)], (1.8, 2.4, 3.8), (0, .95, 0), BIG, 48, **G)
    yield 'old age, from the side', scene([me, Item('cobwebs', scale=K, frame=3)], (-3, 1.9, 1.6), (0, .95, 0), BIG, 46, **G)
    yield 'the years fall', scene([me, Item('old_sun', (0, 0, 0), pivot=(8, -48, 8), scale=3.4, yaw=90, roll=0, pose=dict(pitch=0, roll=-35), lit=True), Item('moon', (0, 0, 0), pivot=(8, -56, 8), scale=3, yaw=90, pose=dict(roll=50)),
                                   lit('dial', (0, .04, 0), scale=12), *[Item('drift', (x, y, z), pivot=MID, scale=1.2, yaw=70) for x, y, z in ((3, 1.4, 1.5), (-4.6, .9, 2), (.5, 2.1, -4.2))]], (2, 3, 22), (0, 6, 0), BIG, 62, **G)
    for t in (0, 1, 1.5, 2):
        yield f'obsolete {t}', scene([Item('old_gear', (0, .75, 0), pivot=MID, scale=1.5, frame=t)], (1.4, 1.8, 3.2), (0, .6, 0), BIG, 46, **G)
    yield 'the arrow', scene([me, Item('the_arrow', (0, 0, 3), scale=1.5, roll=8), lit('dial', (0, .04, 3), scale=7), *[lit('arrow_mark', (0, .1, 3), yaw=y, scale=.9, pivot=(8 - 80, 0, 8)) for y in range(0, 360, 45)]], (7, 4.5, 11), (0, 2, 2), BIG, 56, **G)
    yield 'equilibrium', scene([me, Item('level', (0, 2.5, 0), scale=2.2, frame=0), *[lit('warmth', p, pivot=MID, scale=.7, yaw=60, pitch=90) for p in ((2, 1.2, 1), (3, 1.3, .4), (-2.6, 1, 2))]], (3, 3, 12), (0, 3.6, 0), BIG, 56, **G)
    yield 'equilibrium: level', scene([me, Item('level', (0, 2.5, 0), scale=2.2, frame=1)], (3, 3, 12), (0, 3.6, 0), BIG, 56, **G)
    yield 'one virus', scene([Any('husk', scale=K, frame=2.4), Item('one_virus', (0, 1.6, 0), pivot=MID, scale=1.0)], (1.4, 2.0, 3.4), (0, 1, 0), BIG, 46, **G)
    sky = lit('sky', (0, -4, 0), scale=(192, 150, 192))
    disc = lit('eclipse', (0, 62, 0), scale=34)

    def count(n, at=(0, 26, 0), eye=(10, 1.7, 46), size=11.0):
        yaw = math.degrees(math.atan2(-(eye[0] - at[0]), eye[2] - at[2]))
        a = str(n)
        return [lit('number', at, yaw=yaw, scale=size, pivot=MID, frame=int(c), pose=dict(right=((len(a) - 1) / 2 - i) * size * .76)) for i, c in enumerate(a)]
    hem = ring('rim_sky', 88, 3.0)
    yield 'ragnarok: the sky', scene([me, sky, disc, *hem, *count(47)], (10, 1.7, 46), (0, 22, 0), BIG, 78, back=(110, 150, 220), **G)
    yield 'ragnarok: looking up', scene([sky, disc], (16, 1.7, 30), (0, 60, -4), BIG, 88, back=(110, 150, 220), **G)
    yield 'ragnarok: the horn', scene([me, sky, *hem, Item('great_horn', (0, 7.2, 0), pivot=MID, scale=3.4, yaw=20, pitch=-14)], (9, 2.6, 15), (0, 5.6, 0), BIG, 60, back=(110, 150, 220), **G)
    yield 'ragnarok: from outside', scene([sky, *hem], (60, 14, 170), (0, 12, 60), BIG, 60, back=(110, 150, 220), **G)
    yield 'the sky falls', scene([me, sky, Item('cracked_sky', (0, 26, 0), scale=9, frame=1.35)], (6, 1.7, 26), (0, 14, 0), BIG, 78, back=(110, 150, 220), **G)

    # what the caster themselves sees: the camera at the eyes, looking ahead
    eye = 1.62
    I = dict(eye=(0, eye, 0), target=(0, eye, 5), size=BIG, fov=70)
    top = 1.8
    yield 'first person: the left hand', scene([Item('left_hand', (0, top - .92, 0), scale=.42, frame=2.5, pose=dict(forward=.95, right=-.62))], **I, **G)
    yield 'first person: the left hand, grown', scene([Item('left_hand', (0, top - .92, 0), scale=.55, frame=2.5, pose=dict(forward=.95, right=-.62))], **I, **G)
    yield 'first person: the palm', scene([Item('wither_palm', (0, top - .86, 0), scale=.4, frame=1, pose=dict(forward=.95, right=.42)), lit('palm_swirl', (0, top - .25, 0), scale=1.9, pivot=MID, color=0x60FFFFFF, pose=dict(forward=1.5))], **I, **G)
    palm, join = (-.34, eye - .42, .65), (0, eye, 5)
    yield 'first person: certain death gathers', scene([*along('death_line', palm, join, .35, 4), *along('death_line', join, (0, eye, 64), .55, 4), *[lit('death_floor', (0, .04, .8 + 4 * i), scale=(.8, 1, 1)) for i in range(15)],
                                                        Item('death_seed', (0, eye - .42, 0), pivot=MID, scale=.85, frame=1.4, pose=dict(forward=.62, right=.36))], **I, **G)
    yield 'first person: certain death', scene([*along('death_beam', palm, join, .75, 4, False), *along('death_beam', join, (0, eye, 64), 1.55, 4, False)], **I, **G)
    yield 'first person: ragnarok', scene([sky, disc, *hem, *[lit('number', (0, eye + 18, 38), yaw=180, scale=7.5, pivot=MID, frame=int(c), pose=dict(right=(.5 - i) * 7.5 * .76)) for i, c in enumerate('47')]], (0, eye, 0), (0, eye + 12, 30), BIG, 70, back=(110, 150, 220), **G)


def main(folder, *only):
    os.makedirs(folder, exist_ok=True)
    made = [(n, p) for n, p in pictures() if not only or any(o in n for o in only)]
    for i in range(0, len(made), 12):
        part = made[i:i + 12]
        path = os.path.join(folder, f'highest_scenes_{i // 12 + 1}.png')
        grid([p for _, p in part], 4, [n for n, _ in part]).save(path)
        print(path)
