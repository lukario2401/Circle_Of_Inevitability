"""The effects of keys 4 and 5 and the Mythical Forms as they stand in the game: the poses here are the ones SecondLawFxHigher.java gives them.

    python3 tools/model_gen/second_law/look_higher.py out_folder             higher_form_<shape>.png, one large sheet each, then higher_scenes_<n>.png
    python3 tools/model_gen/second_law/look_higher.py out_folder forms       only the forms (or: scenes, or a word of a picture's name)
"""
import math
import os

import numpy as np

import look as ours
from look import Body, K, cow, grid
from look_higher import Item, scene

HEAD = 30.4 / 16                                                       # the top of a player's head
MID = (8, 8, 8)
G = dict(ground=True)
SWOLLEN, TIME, GOD = 1.82, 4.0, 12 * 16 / 36                           # SecondLawFxHigher.formSize
CLEAR = {'swollen_sores', 'grown_hand_skin', 'time_giant', 'time_giant_water', 'god_of_decay', 'time_floor', 'god_floor'}
LIT = {'swollen_sores', 'time_giant_water', 'time_floor'}


def form(shape, frame=0, at=(0, 0, 0), yaw=0):
    """All parts of a form: (its models, how large)."""
    parts, k = {'swollen': (('swollen', 'swollen_left', 'swollen_sores'), SWOLLEN), 'hand': (('swollen', 'grown_hand', 'grown_hand_skin', 'swollen_sores'), SWOLLEN),
                'time': (('time_giant', 'time_giant_water'), TIME), 'god': (('god_of_decay',), GOD)}[shape]
    out = [Item(p, at, yaw=yaw, scale=k, frame=frame, lit=p in LIT, thin=p in CLEAR) for p in parts]
    if shape == 'time':
        out.append(Item('time_floor', (at[0], .05, at[2]), scale=7, lit=True, thin=True))
    if shape == 'god':
        out.append(Item('god_floor', (at[0], .05, at[2]), scale=11, thin=True))
    return out


def round_it(yaw, away, high, target, fov=42, size=(620, 760)):
    a = math.radians(yaw)
    return dict(eye=(away * math.sin(a), high, away * math.cos(a)), target=target, fov=fov, size=size)


def form_sheet(shape):
    tall, beside_ = {'swollen': (3.9, 0), 'hand': (4.3, .15), 'time': (8, 0), 'god': (13.6, -.02)}[shape]
    beside = Body((-tall * .42 - .5, 0, .4), 0)                        # someone next to it, for the size
    look = lambda yaw, away=1.62, high=.62, mid=.5: round_it(yaw, tall * away, tall * high, (tall * (beside_ - .06), tall * mid, 0))
    yield 'from the front', scene([beside, *form(shape)], **look(-14), **G)
    yield 'from its left', scene([beside, *form(shape)], **look(52), **G)
    yield 'from behind', scene([beside, *form(shape)], **look(200), **G)
    yield 'as a player before it sees it', scene([beside, *form(shape, 1)], **round_it(-24, tall * 1.25, 1.62, (0, tall * .55, 0), 58), **G)
    yield 'walking, left foot down', scene([beside, *form(shape, 2)], **look(38), **G)
    yield 'walking, passing', scene([beside, *form(shape, 3)], **look(62), **G)
    yield 'walking, right foot down', scene([beside, *form(shape, 4)], **look(-38), **G)
    yield 'its face', scene(form(shape), **round_it(-12, tall * .62, tall * .86, (0, tall * .84, 0), 40), **G)


BIG = (460, 380)
PERSON = dict(eye=(1.5, 2.1, 3.4), target=(0, .95, 0), size=BIG, fov=44)
BEHIND = dict(eye=(-1.7, 2.0, -3.3), target=(0, .95, 0), size=BIG, fov=44)
OVER = dict(eye=(1.6, 2.7, 4.2), target=(0, 1.45, 0), size=BIG, fov=46)
BEAST = dict(eye=(2.2, 2.4, 2.8), target=(0, .7, 0), size=BIG, fov=46)


def front(radius, part):
    """The front of Release when 'part' of its way is done."""
    size = min(3.0, max(.8, radius / 9))
    count = max(10, min(36, int(math.tau * radius / (1.7 * size))))
    far, big = 1 - (1 - part) ** 2, .35 + .65 * min(1, part * 1.4)
    return [Item('bank', (0, .03, 0), yaw=i * 360 / count, scale=size * (.85 + .3 * (i * 7 % 5) / 5), frame=(0, 1.5, 3, 1.5)[i % 4], thin=True, pose=dict(forward=radius * (.08 + .86 * far), scale=big)) for i in range(count)]


def lances(name, k=1.0, out=.9, n=18, death=True, spread=1.0):
    made = []
    for i in range(n):
        y = -.25 + 1.1 * i / n if death else .1 + .85 * i / n
        a, flat = i * 2.399963, math.sqrt(max(0, 1 - y * y))
        d = np.array([math.cos(a) * flat, y, math.sin(a) * flat])
        yaw, pitch = math.degrees(math.atan2(-d[0], d[2])), 90 - math.degrees(math.asin(d[1]))
        made.append(Item(name, (0, 1, 0), yaw=yaw, pitch=pitch, scale=(2.2 * k, .95 * k, 2.2 * k), pivot=MID, lit=True, thin=True, pose=dict(up=out)))
    return made


def pictures():
    me = Body()
    other = Body((2.6, 0, 0), color=(.5, .36, .33))
    yield 'release: 12 blocks, on its way', scene([me, *front(12, .45)], (9, 8, 17), (0, .3, 0), BIG, 54, **G)
    yield 'release: seen by who stands in it', scene([me, *front(12, .7)], (2.5, 1.62, 15.5), (0, 1.3, 0), BIG, 66, **G)
    yield 'release, close', scene([Item('bank', scale=1.33, frame=0, thin=True), Item('bank', (1.9, 0, .2), scale=1.2, frame=1.5, thin=True)], (1.5, 2.2, 4.2), (.8, .4, 0), BIG, 48, **G)
    yield 'let it sleep: the eye', scene([me, ours.Item('eye', (0, HEAD + .55, 0), pivot=MID, scale=.62, frame=.4)], **OVER, **G)
    for f in (0, 1):
        yield f'let it sleep: they sink in {f}', scene([me, Item('sinking', scale=.9, frame=f)], (2.2, 2.4, 4.6), (0, .95, 0), BIG, 46, **G)
    yield 'outbreak: the hand', scene([me, Item('corona', (-.42, 2.0, .25), pivot=MID, scale=.55, frame=1)], **OVER, **G)
    yield 'outbreak: everyone', scene([me, Item('corona', (0, 1.12, 0), pivot=MID, scale=.95, frame=1)], (2, 2.4, 4), (0, 1, 0), BIG, 46, **G)
    yield 'outbreak: flung away', scene([me, Item('corona', (0, 1.12, 0), pivot=MID, scale=1.1, frame=1.7)], (2, 2.4, 4), (0, 1, 0), BIG, 46, **G)
    for f in (0, 1, 2):
        yield f'mutate {f}', scene([me, Item('helix', scale=.95, frame=f)], (1.8, 2.2, 4.2), (0, 1, 0), BIG, 46, **G)
    yield 'Patient Zero', scene([me, Item('zero', (0, HEAD + .75, 0), pivot=MID, scale=.62, thin=True, frame=0), *[ours.Item('cloud_dark', (.1 * i, HEAD + .9 + 1.7 * i, -.24 * i), pivot=MID, scale=.4 + .22 * i, color=0xFFFFFFFF - (0x25 * i << 24)) for i in range(1, 5)]],
                                (2.4, 2.8, 7.4), (0, 2.6, 0), BIG, 50, **G)
    yield 'Patient Zero, close', scene([me, Item('zero', (0, HEAD + .75, 0), pivot=MID, scale=.62, thin=True, frame=1)], **OVER, **G)
    yield 'call it back', scene([me, other, *[Item('ailment', (2.6 - .75 * i, 1.1 + .35 * math.sin(i), .1 * i), yaw=90, pitch=90, pivot=MID, scale=.7) for i in range(3)]], (1.6, 2.2, 4.4), (1.3, .95, 0), BIG, 46, **G)
    for f in range(5):
        yield f'rot away {f}', scene([me, Item('rot_film', scale=K, frame=f, thin=True), Item('rot_growth', scale=K, frame=min(3, f * .85), thin=True)], **PERSON, **G)
    yield 'rot away, from behind', scene([me, Item('rot_film', scale=K, frame=4, thin=True), Item('rot_growth', scale=K, frame=3, thin=True)], **BEHIND, **G)
    yield 'rot away: a beast', scene([cow(), Item('rot_film_beast', scale=(.9, 1.35, 1.25), frame=3, thin=True), Item('rot_growth_beast', scale=(.9, 1.35, 1.25), frame=3, thin=True)], **BEAST, **G)
    for f in range(4):
        yield f'the body bursts {f}', scene([Item('bloat', scale=.95, frame=f, thin=True)], (2, 2.6, 4.4), (0, .8, 0), BIG, 50, **G)
    for f in (0, 1, 2, 3):
        yield f'dissolve {f}', scene([Item('swarm', scale=.95, frame=f, thin=True)], (2, 2.3, 4.6), (0, .95, 0), BIG, 46, **G)
    for f in range(5):
        yield f'divide {f}', scene([Item('growing', scale=.95, frame=f)], (1.6, 1.9, 3.4), (0, .8 if f > 1 else .3, 0), BIG, 46, **G)
    yield 'my body (its owner only)', scene([me, Item('sign_body', (0, HEAD + .55, 0), pivot=MID, scale=.42)], **OVER, **G)
    yield 'my reservoir (its owner only)', scene([cow(), Item('sign_pod', (0, 1.9, 0), pivot=MID, scale=.46, thin=True)], (1.6, 2.5, 3.6), (0, 1.2, 0), BIG, 46, **G)
    yield 'reservoir: the pod', scene([me, Item('pod', (.9, 1.5, .5), pivot=MID, scale=.7, thin=True, frame=1)], **PERSON, **G)
    for f in range(5):
        yield f'grows out of it {f}', scene([*([Body()] if f > 2 else []), Item('cocoon', scale=1.05, frame=f, thin=True)], (2, 2.7, 4.8), (0, 1, 0), BIG, 50, **G)
    yield 'embodiment', scene([me, Item('hole', scale=K, frame=1)], **PERSON, **G)
    yield 'embodiment, from behind', scene([me, Item('hole', scale=K, frame=1)], **BEHIND, **G)
    yield 'burst: Certain Death', scene(lances('lance_black', out=2.2), (5, 4.4, 9), (0, 1.2, 0), BIG, 54, **G)
    yield 'burst: Sure Hit', scene(lances('lance_yellow', out=2.2, death=False), (5, 4.4, 9), (0, 1.2, 0), BIG, 54, **G)
    yield 'burst, close', scene([Item('lance_black', (-.7, 1.6, 0), pivot=MID, roll=35, lit=True, thin=True), Item('lance_yellow', (.7, 1.6, 0), pivot=MID, roll=35, lit=True, thin=True)], (0, 1.9, 5), (0, 1.5, 0), BIG, 46, **G)


def main(folder, only=''):
    os.makedirs(folder, exist_ok=True)
    for shape in ('swollen', 'hand', 'time', 'god'):
        if only and only != 'forms' and only != shape:
            continue
        made = list(form_sheet(shape))
        path = os.path.join(folder, f'higher_form_{shape}.png')
        grid([p for _, p in made], 4, [n for n, _ in made]).save(path)
        print(path)
    if only in ('forms', 'swollen', 'hand', 'time', 'god'):
        return
    made = [(n, p) for n, p in pictures() if only in ('', 'scenes') or only in n]
    for i in range(0, len(made), 16):
        part = made[i:i + 16]
        path = os.path.join(folder, f'higher_scenes_{i // 16 + 1}.png')
        grid([p for _, p in part], 4, [n for n, _ in part]).save(path)
        print(path)
