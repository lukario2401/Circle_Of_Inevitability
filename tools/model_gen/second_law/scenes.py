"""The Second Law effects as they stand in the game, round bodies: the poses here are the ones SecondLawFx.java gives them.

    python3 tools/model_gen/second_law/look.py --scenes out_folder
"""
import math
import os

from look import Body, Item, K, cow, grid, scene, sleeper, swimmer

BIG = (460, 380)
GRASS = dict(ground=True)
A_PERSON = dict(eye=(1.5, 2.1, 3.4), target=(0, .95, 0), size=BIG, fov=44)
BEHIND = dict(eye=(-1.7, 2.0, -3.3), target=(0, .95, 0), size=BIG, fov=44)
FAR = dict(eye=(4.5, 4.4, 8.5), target=(0, .5, 0), size=BIG, fov=46)
ABOVE = dict(eye=(1.6, 2.7, 4.2), target=(0, 1.45, 0), size=BIG, fov=46)
HEAD = 30.4 / 16                                                       # the top of a player's head


def worn(name, frame=None, at=(0, 0, 0), yaw=0, **kw):
    """On a body, turning with it: the front of the model is where the body looks (yaw 0 = +Z)."""
    kw.setdefault('scale', K)
    return Item(name, at, yaw=yaw, frame=frame, **kw)


def fallen(t, size=1.5, high=2.2):
    """The great chart: t 0 it hangs, 1 it lies about. Item: +x is the picture's left, as the pose's 'right'."""
    rows = (high + 3.3 * size, high + 1.7 * size, high + .2 * size)
    out = [('chart_top', 0, rows[0], 0, 1.5 * size), ('chart_bar', 0, rows[0] - .75 * size, 0, (size, .62 * size, size)), ('chart_bar', 0, rows[1] + .58 * size, 90, (size, 3.6 * size, size))]
    for i in (-1, 0, 1):
        x = i * 1.8 * size
        out += [('chart_card', x, rows[1], 0, 1.35 * size), ('chart_bar', x, rows[1] - .55 * size, 0, (size, .4 * size, size)), ('chart_bar', x, rows[2] + .72 * size, 90, (size, size, size))]
        out += [('chart_card', x + s * .46 * size, rows[2] + .28 * size, 0, .95 * size) for s in (-1, 1)]
    if t:
        return [Item(n, (x * 1.25, .12, ((k * 7) % 5 - 2) * .4), pitch=90, roll=r + (k * 53) % 80 - 40, scale=s, pivot=(8, 8, 8)) for k, (n, x, y, r, s) in enumerate(out)]
    return [Item(n, (x, y, 0), roll=r, scale=s, pivot=(8, 8, 8)) for n, x, y, r, s in out]


def pictures():
    me = Body()
    yield 'sores: rising', scene([me, worn('sores', 0)], **A_PERSON, **GRASS)
    yield 'sores: full', scene([me, worn('sores', 1)], **A_PERSON, **GRASS)
    yield 'sores: about to burst', scene([me, worn('sores', 2)], **A_PERSON, **GRASS)
    yield 'sores from behind', scene([me, worn('sores', 1)], **BEHIND, **GRASS)
    yield 'sores on a beast', scene([cow(), Item('sores_beast', scale=(.9, 1.35, 1.25), frame=1)], (2.2, 2.4, 2.8), (0, .7, 0), BIG, 46, **GRASS)
    yield 'ulcer: the wave', scene([me, worn('sores', 3), Item('spore_ring', (0, .05, 0), scale=(2.6, 1.4, 2.6), frame=1.5), Item('aura', (0, .05, 0), scale=(2, 1.7, 2))], **FAR, **GRASS)
    yield 'ulcer: the aura that stays', scene([me, Item('aura', (0, .05, 0), scale=(2, 1.7, 2)), Item('flies', (0, 1.4, 0), pivot=(8, 8, 8), frame=1)], **FAR, **GRASS)
    yield 'wave at 4 blocks', scene([me, Item('spore_ring', (0, .05, 0), scale=(4, 1.8, 4), frame=2.2)], (6, 5.5, 10), (0, .3, 0), BIG, 50, **GRASS)
    yield 'crisis: 4 blocks', scene([me, worn('sores', 2), Item('aura', (0, .05, 0), scale=(4, 2.4, 4)), Item('flies', (0, 1.5, 0), pivot=(8, 8, 8), frame=1)], (6, 5.5, 10), (0, .3, 0), BIG, 50, **GRASS)
    yield 'spit', scene([Item('glob', (0, 1.4, 0), yaw=90, pitch=80, scale=.8, frame=0)], (.4, 2, 3), (0, 1.4, 0), BIG, 40, **GRASS)
    yield 'spit on a face', scene([me, Item('splat', (0, 1.62, .27), pitch=90, scale=.75)], **A_PERSON, **GRASS)
    hand = dict(pivot=(8, 8, 8), scale=.62)
    yield 'coated hand, 5 left', scene([me, Item('coat', (-.36, .78, .12), frame=5, pitch=8, **hand)], (-2.4, 1.5, 1.8), (-.2, 1, .3), BIG, 40, **GRASS)
    yield 'taint', scene([Item('taint', (0, .02, 0), scale=1.1)], (1, 1.8, 2.4), (0, .1, 0), BIG, 40, **GRASS)
    yield 'sickbed', scene([sleeper((0, .02, 0), -90), Item('bed', (0, 0, -.85), yaw=0)], (2.4, 2.4, 1.8), (0, .3, -.9), BIG, 44, **GRASS)
    yield 'sickbed from its head', scene([sleeper((0, .02, 0), -90), Item('bed', (0, 0, -.85), yaw=0)], (-1.8, 2.3, -3.7), (0, .3, -.9), BIG, 44, **GRASS)
    yield 'sickbed, a player', scene([swimmer((0, 0, 0), 0), Item('bed', (0, .19, -.1), yaw=180)], (2.4, 1.4, -1.8), (0, .3, 0), BIG, 40, **GRASS)
    yield 'sickbed, a player, from the head', scene([swimmer((0, 0, 0), 0), Item('bed', (0, .19, -.1), yaw=180)], (1.4, 1.6, 2.6), (0, .3, 0), BIG, 40, **GRASS)
    yield 'fever', scene([me, worn('cheeks', at=(0, HEAD, 0)), Item('heat', (0, HEAD + .02, 0), scale=.75)], **A_PERSON, **GRASS)
    yield 'cough', scene([me, Item('cloud', (0, 1.6, .75), pivot=(8, 8, 8), scale=.62), Item('cloud', (0.02, 1.55, .42), pivot=(8, 8, 8), scale=.36)], (2.4, 2, 2.4), (0, 1.1, .3), BIG, 44, **GRASS)
    yield 'fatigue', scene([me, worn('drips', 1.4, color=0xFFBFE4F0)], **A_PERSON, **GRASS)
    yield 'black blood', scene([me, worn('drips', 1.6, color=0xFF1C1F26)], **A_PERSON, **GRASS)
    over = lambda n, s=.6, y=.55, **k: Item(n, (0, HEAD + y, 0), pivot=(8, 8, 8), scale=s, **k)
    yield 'delirium', scene([me, over('sign_spiral', .75)], **ABOVE, **GRASS)
    yield 'laziness', scene([me, over('dots', .6, frame=2)], **ABOVE, **GRASS)
    yield 'obesity', scene([me, worn('folds', 1)], **A_PERSON, **GRASS)
    yield 'degeneracy', scene([me, Item('grab', (0, HEAD + .25, 0), scale=.8, frame=1, pivot=(8, 3, 8))], **ABOVE, **GRASS)
    yield 'necrosis', scene([me, over('sign_cross_rotten')], **ABOVE, **GRASS)
    yield 'tumours', scene([me, Item('tumour', (0, 1.12, -.12), pitch=-80, scale=.75, frame=1)], **BEHIND, **GRASS)
    yield 'brittle blood', scene([me, worn('vessels')], **A_PERSON, **GRASS)
    yield 'failing mind', scene([me, over('sign_question')], **ABOVE, **GRASS)
    yield 'short course', scene([me, over('hourglass', .6)], **ABOVE, **GRASS)
    yield 'senescence', scene([me, Item('flower', (0, HEAD + .12, 0), scale=.7, frame=2)], **ABOVE, **GRASS)
    yield 'deafness', scene([me, over('sign_ear')], **ABOVE, **GRASS)
    yield 'sleeplessness', scene([me, over('eye', frame=0)], **ABOVE, **GRASS)
    yield 'weightlessness', scene([Body((0, .8, 0)), Item('pebbles', (0, .3, 0), scale=2)], (1.8, 2.3, 4), (0, 1.1, 0), BIG, 44, **GRASS)
    yield 'displacement', scene([me, worn('afterimage', 1, at=(-.9, 0, 0))], **A_PERSON, **GRASS)
    yield 'lead limbs', scene([me, worn('lead_weights')], **A_PERSON, **GRASS)
    yield 'photophobia', scene([me, over('sun', .7)], **ABOVE, **GRASS)
    yield 'sleeping sickness', scene([me, Item('bubble', (.03, 1.6, .42), pivot=(8, 8, 8), scale=.36)], **A_PERSON, **GRASS)
    yield 'burning blood', scene([me, worn('vessels', color=0xFFFFA050)], **A_PERSON, **GRASS)
    yield 'relapse', scene([me, over('sign_turning_back')], **ABOVE, **GRASS)
    yield 'grave call', scene([Item('gravestone', scale=1)], (1, 1.8, 2.6), (0, .5, 0), BIG, 40, **GRASS)
    yield 'ill luck', scene([me, over('dice', .6)], **ABOVE, **GRASS)
    yield 'storm in the lungs', scene([me, Item('storm', (0, HEAD + .7, 0), pivot=(8, 8, 8), scale=.85)], **ABOVE, **GRASS)
    yield 'cured', scene([me, Item('splash', scale=1.2, frame=1.2)], **A_PERSON, **GRASS)
    for f, name in enumerate(('spoiled', 'declining', 'failing', 'ended')):
        yield 'Rot: ' + name, scene([me, worn('crust', f), Item('apple', (0, HEAD + .25, 0), scale=.6, frame=f)], **ABOVE, **GRASS)
    yield 'Rot on a beast', scene([cow(), Item('crust_beast', scale=(.95, 1.4, 1.25), frame=2)], (2.2, 2.4, 2.8), (0, .7, 0), BIG, 46, **GRASS)
    yield 'take office', scene([me, Item('name_plate', (0, HEAD + .3, 0), scale=.75), Item('seal', (0, .03, 0), scale=2.1)], (1.8, 3, 4), (0, 1.1, 0), BIG, 46, **GRASS)
    yield 'take office: the stamp', scene([me, Item('stamp', (0, HEAD + .12, 0), scale=1.5), Item('seal', (0, .03, 0), scale=2.1)], (2.8, 3.4, 5.6), (0, 1.8, 0), BIG, 46, **GRASS)
    yield 'pending approval', scene([me, Item('file', (0, 1.42, .17), pivot=(8, 8, 8), scale=.62)], **A_PERSON, **GRASS)
    sheet = dict(pivot=(8, 8, 8), scale=.85)
    yield 'filed', scene([me, Item('sheet_filed', (0, HEAD + .65, 0), **sheet), Item('clock_hand', (0, HEAD + .65 - 2.6 / 16 * .85, 0), pivot=(8, 5.4, 8), scale=.85, roll=200)], (1.6, 2.4, 4), (0, 1.5, 0), BIG, 46, **GRASS)
    yield 'approved', scene([me, Item('sheet_approved', (0, HEAD + .65, 0), **sheet)], (1.6, 2.4, 4), (0, 1.5, 0), BIG, 46, **GRASS)
    yield 'denied', scene([me, Item('denied_left', (0, HEAD + .65, 0), pose=dict(right=.18, roll=16), **sheet), Item('denied_right', (0, HEAD + .65, 0), pose=dict(right=-.18, roll=-14, up=-.1), **sheet)], (1.6, 2.4, 4), (0, 1.5, 0), BIG, 46, **GRASS)
    yield 'pass it down', scene([me, Item('chart', (0, HEAD + .2, 0), scale=.75)], (1.6, 2.4, 4), (0, 1.5, 0), BIG, 46, **GRASS)
    yield 'loophole', scene([me, Item('page', (0, -.35, .25), scale=1.0)], (2.2, 1.9, 4), (0, 1.1, 0), BIG, 46, **GRASS)
    yield 'loophole used', scene([me, worn('tape', 1.3)], **A_PERSON, **GRASS)
    yield 'read the superior', scene([me, Item('dossier', (0, HEAD + .7, 0), pivot=(8, 8, 8), scale=.8)], (1.6, 2.4, 4), (0, 1.5, 0), BIG, 46, **GRASS)
    yield 'corrupt', scene([me, Item('scales', (0, HEAD + .1, 0), scale=.7, frame=2)], **ABOVE, **GRASS)
    close = dict(eye=(.9, 2.2, 2.3), target=(0, 1.62, 0), size=BIG, fov=42)
    yield 'hollowed', scene([me, Item('hollow_face', (0, HEAD, 0), scale=K, frame=2.2)], **close, **GRASS)
    yield 'hollow mark (viewer only)', scene([me, over('sign_mask_hollow', .42, .42)], **ABOVE, **GRASS)
    yield 'counterpart', scene([me, Item('peel', (0, HEAD, 0), scale=K, frame=2.2)], **close, **GRASS)
    yield 'counterpart mark (viewer only)', scene([me, over('sign_mask_double', .5, .45)], **ABOVE, **GRASS)
    for t in (0, 1.5, 3, 4):
        yield f'hollow death {t}', scene([worn('husk', t), Item('dust_heap', scale=1.1)] if t > 3 else [worn('husk', t)], **A_PERSON, **GRASS)
    yield 'collapse: hangs', scene([me, *fallen(0)], (0, 4, 17), (0, 4, 0), BIG, 50, **GRASS)
    yield 'collapse: from the side', scene([me, *fallen(0)], (9, 4, 13), (0, 4, 0), BIG, 50, **GRASS)
    yield 'collapse: on the ground', scene([Body((0, 0, 3)), *fallen(1)], (4, 5, 12), (0, 1, 0), BIG, 50, **GRASS)
    yield 'filed three times', scene([me] + [i for x in (0, .78, -.78) for i in (Item('sheet_filed', (x, HEAD + .92, 0), pivot=(8, 8, 8), scale=.95), Item('clock_hand', (x, HEAD + .92 - 2.6 / 16 * .95, 0), pivot=(8, 5.4, 8), scale=.95, roll=90 + 90 * x))], (0, 2.6, 4.6), (0, 1.7, 0), BIG, 46, **GRASS)
    yield 'three signs', scene([me, over('hourglass', .62, .8), Item('dice', (.62, HEAD + .75, 0), pivot=(8, 8, 8), scale=.7), Item('sign_spiral', (-.62, HEAD + .85, 0), pivot=(8, 8, 8), scale=.75)], (0, 2.6, 4.6), (0, 1.7, 0), BIG, 46, **GRASS)
    yield 'panic', scene([me, Item('panic', (0, HEAD + .1, 0), scale=.8), over('sign_exclaim', .5, .5)], **ABOVE, **GRASS)
    yield 'a mote, a fly', scene([Item('mote', (0, 1.4, 0), pivot=(8, 8, 8), scale=.5), Item('flies', (.7, 1.2, 0), pivot=(8, 8, 8), scale=1, frame=0)], (.4, 1.6, 2), (.3, 1.3, 0), BIG, 40, **GRASS)


def main(folder, only=''):
    os.makedirs(folder, exist_ok=True)
    made = [(n, p) for n, p in pictures() if only in n]
    for i in range(0, len(made), 16):
        part = made[i:i + 16]
        path = os.path.join(folder, f'scenes_{i // 16 + 1}.png')
        grid([p for _, p in part], 4, [n for n, _ in part]).save(path)
        print(path)
