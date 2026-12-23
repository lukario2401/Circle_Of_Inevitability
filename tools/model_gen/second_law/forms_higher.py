"""The Mythical Forms of the Second Law pathway: the swollen body, the grown Left Hand, the giant of time, the God of Decay.

Each is drawn in units of its own (the credit says how tall it is); SecondLawFxHigher scales it to its blocks. Feet at 0, front
at -Z, seven frames of rig.py: 0 and 1 breathing, 2 to 6 one round of its walk. A form is several models with the same frames, so
they stay together: what is solid, what glows, what is see-through.

    python3 tools/model_gen/second_law/build_higher.py src/main/resources/assets/circle_of_inevitability
    python3 tools/model_gen/second_law/look_higher.py out_folder forms
"""
import math

import numpy as np

import textures_higher  # noqa: F401  (registers the pictures)
from kit import Sculpt, ball, blister, facing, lathe, lid, model, on_ground, place, unit
from rig import FRAMES, lump, on_oval, ring, swept, tube, walk

TAU = math.tau


def frames(build, credit, **how):
    """All seven frames of one part of a form: build(m, w, f)."""
    out, hints = [], {}
    for f in range(FRAMES):
        m = Sculpt(credit, hints)
        build(m, walk(f, **how), f)
        out.append(m)
    return out


def noise_of(seed, rows, segs, much):
    r = np.random.RandomState(seed).rand(rows + 1, segs)
    return lambda i, s: 1 - much / 2 + much * r[min(i, rows), s % segs]


# ------------------------------------------------------------------ the swollen body: 33 units tall

SWOLLEN_WALK = dict(stride=22, knee=30, bob=.55, sway=5, arms=15)
# height, half width, half depth, how far back: from the neck to the crotch
SWOLLEN = [(28.6, 2.8, 2.6, -2.4), (27.2, 6.6, 4.9, -.6), (25.2, 8.9, 6.5, .7), (22.3, 9.2, 7.3, .8), (18.9, 8.7, 7.8, -.6), (15.2, 9.6, 9.0, -1.9), (11.8, 9.0, 8.6, -2.1), (9.0, 6.6, 6.2, -1.0),
           (7.4, 3.4, 3.4, -.4)]
SEGS = 14


def torso_at(y, w=None):
    """The oval of the body at a height, breathing in frame 1."""
    ys = [r[0] for r in SWOLLEN][::-1]
    pick = lambda k: float(np.interp(y, ys, [r[k] for r in SWOLLEN][::-1]))
    fat = 1 + .045 * (w.breath if w else 0) * math.exp(-((y - 19) / 8) ** 2)
    return pick(1) * fat, pick(2) * fat, pick(3)


def on_torso(y, deg, w, out=1.0):
    rx, rz, cz = torso_at(y, w)
    p, n = on_oval((0, y, cz), rx, rz, deg, out)
    above, below = torso_at(y + 1.2, w), torso_at(y - 1.2, w)
    return p, unit(n + (0, (below[0] + below[1] - above[0] - above[1]) / 4.8, 0))


def hips(m, w):
    return m.turned(place((0, w.up, 0), z=w.lean * .5, y=-w.turn, about=(0, 9, 0)))


def chest(w):
    return place((0, w.up + .35 * w.breath, 0), z=w.lean, y=w.turn, about=(0, 9, 0))


def swollen_torso(m, w, f):
    d = noise_of(5, len(SWOLLEN), SEGS, .1)
    with m.turned(chest(w)):
        swept(m, 'body', [((0, y, torso_at(y, w)[2]), torso_at(y, w)[0], torso_at(y, w)[1]) for y, *_ in SWOLLEN], '@swollen_skin', SEGS, dent=d, lap=1.06)
        swept(m, 'inside', [((0, y, z), x * .8, d_ * .8) for y, x, d_, z in SWOLLEN[1:]], 'black', 8)          # so that no gap between two pieces shows the sky
        for i, (y, deg, r, high) in enumerate(((25.6, 152, 3.9, .8), (24.8, 205, 4.6, .75), (21.4, 178, 4.2, .7), (19.4, 232, 3.3, .8), (17.4, 134, 3.7, .75), (12.4, 196, 3.6, .7),
                                               (13.6, 32, 3.8, .62), (16.4, 332, 4.3, .6), (10.9, 350, 3.2, .7), (21.8, 64, 2.7, .8), (14.0, 284, 3.4, .75), (22.6, 296, 2.8, .8), (11.6, 88, 2.9, .75))):
            p, n = on_torso(y, deg, w, .93)
            lump(m, f'l{i}', p, n, r * (1 + .05 * w.breath * (1 if i % 2 else -1)), high=high, spin=i * 50)
        head(m, w)


def head(m, w):
    """Small, sunk between the shoulders, pushed forward; no neck to speak of."""
    with m.turned(place((0, 27.4, -4.6), x=6 - 5 * w.breath, z=-w.lean * .6)):
        ball(m, 'head', (0, 1.9, 0), 3.5, '@swollen_skin', 10, 5, .08, 4, tall=.98)
        lump(m, 'brow', (.4, 3.4, -2.4), (.1, .55, -1), 1.9, high=.65)
        for s in (-1, 1):
            lump(m, f'jowl{s}', (s * 2.4, .2, -1.6), (s * .8, -.35, -.8), 1.9 + .3 * s, high=.8, spin=60 * s)
        lump(m, 'boil', (-1.9, 4.2, .9), (-.5, 1, .3), 1.7)
        m.panel('mouth', (.1, .15, -3.55), (0, 1, -.1), (0, -.1, -1), 2.9, .75, 'black')                  # hangs open a little
        for i, x in enumerate((-.9, -.1, .8)):
            m.panel(f'tooth{i}', (x + .1, .35 - .1 * (i % 2), -3.62), (0, 1, 0), (0, 0, -1), .42, .5, 'swollen_nail')


def foot(m, name, s):
    ball(m, name, (0, .2, -.9), 3.3, '@swollen_skin', 10, 4, .1, 3 + s, tall=.62)
    for i in range(3):
        ball(m, f'{name}t{i}', (-1.9 + i * 1.9, -.7, -3.6 + .35 * abs(i - 1)), 1.15, '@swollen_lump', 7, 3, tall=.85)
        m.panel(f'{name}n{i}', (-1.9 + i * 1.9, -.45, -4.75 + .35 * abs(i - 1)), (0, 1, .5), (0, .5, -1), 1.0, .9, 'swollen_nail')


def swollen_legs(m, w, f):
    d = noise_of(8, 6, 9, .12)
    with hips(m, w):
        for s, swing, knee in ((-1, w.left, w.left_knee), (1, w.right, w.right_knee)):
            with m.turned(place((s * 4.5, 9.6, -.6), x=swing, z=s * 4)):
                tube(m, f'thigh{s}', (0, 1.6, 0), (0, -4.2, 0), [3.4, 4.3, 3.9, 3.3], '@swollen_skin', 9, dent=d)
                lump(m, f'thighl{s}', (s * 2.6, -.6, -1.8), (s * 1, .1, -.7), 1.9, high=.75)
                with m.turned(place((0, -4.0, 0), x=knee)):
                    tube(m, f'shin{s}', (0, .8, 0), (0, -3.9, 0), [3.2, 3.5, 3.0], '@swollen_skin', 9, dent=d)
                    with m.turned(place((0, -3.9, 0), x=-(swing + knee) * .75)):
                        foot(m, f'foot{s}', s)


def elbow_of(s, w):
    """How an arm hangs: right (1) or left (-1)."""
    return w.arm * s, 15 + 2 * w.breath


def swollen_arm(m, w, s):
    d = noise_of(10 + s, 6, 9, .12)
    swing, out = elbow_of(s, w)
    with m.turned(chest(w)):
        lump(m, f'shoulder{s}', (s * 7.6, 24.6, .6), (s * .8, .8, 0), 4.3, high=.8)
        with m.turned(place((s * 8.6, 24.2, .4), x=swing, z=s * out)):
            tube(m, f'upper{s}', (0, .8, 0), (0, -7.4, 0), [2.9, 3.5, 3.0, 2.5], '@swollen_skin', 9, dent=d)
            lump(m, f'upperl{s}', (s * 2.3, -3.2, .5), (s, .1, .2), 1.8, high=.75)
            with m.turned(place((0, -7.2, 0), x=14 + abs(swing) * .3, z=-s * (out - 4))):
                tube(m, f'fore{s}', (0, .8, 0), (0, -7.0, 0), [2.6, 3.3, 3.4, 2.4], '@swollen_skin', 9, dent=d)
                lump(m, f'forel{s}', (s * 2.4, -4.4, -.8), (s, 0, -.3), 1.7, high=.8)
                with m.turned(place((0, -7.4, 0), x=8, y=-s * 60)):
                    ball(m, f'palm{s}', (0, -1.3, 0), 2.7, '@swollen_skin', 9, 4, .08, 7, tall=.95)
                    for i, (x, l) in enumerate(((-1.7, 3.0), (0, 3.6), (1.7, 3.1))):
                        with m.turned(place((x, -3.0, -.2), x=16, z=x * 5)):
                            tube(m, f'f{s}{i}', (0, .6, 0), (0, -l, 0), [1.15, 1.2, .8], '@swollen_lump', 7)
                            m.panel(f'fn{s}{i}', (0, -l + .35, -.95), (0, 1, .1), (0, .1, -1), .95, 1.3, 'swollen_nail')
                    with m.turned(place((s * 2.2, -1.2, -.6), x=10, z=s * 42)):
                        tube(m, f'th{s}', (0, .5, 0), (0, -2.8, 0), [1.2, 1.3, .9], '@swollen_lump', 7)


SWOLLEN_SAYS = 'swollen, blackish-blue body made of pathogens, 33 units tall. Frames as in rig.py (.frames(7).smooth()).'


@model
def swollen():
    def build(m, w, f):
        swollen_torso(m, w, f)
        swollen_legs(m, w, f)
        swollen_arm(m, w, 1)
    return frames(build, 'the Mythical Form of Sequence 4 and 3 without its left arm: a ' + SWOLLEN_SAYS, **SWOLLEN_WALK)


@model
def swollen_left():
    return frames(lambda m, w, f: swollen_arm(m, w, -1), 'the left arm of the ' + SWOLLEN_SAYS, **SWOLLEN_WALK)


# height, degrees round it, radius: the sores that glow
SORES = [(23.6, 24, 1.35), (20.4, 344, 1.9), (17.8, 12, .95), (15.0, 354, 2.3), (12.4, 334, 1.15), (12.0, 16, 1.5), (16.8, 54, 1.4), (18.4, 304, 1.2), (24.4, 322, .9),
         (22.8, 160, 1.8), (18.8, 202, 2.2), (14.8, 168, 1.5), (24.8, 226, 1.2), (12.0, 216, 1.3), (20.0, 120, 1.3), (13.4, 106, 1.6), (21.0, 256, 1.3), (14.6, 252, 1.7), (16.4, 188, .8),
         (21.9, 4, .7), (13.8, 24, .7), (17.0, 338, .75)]


def sore(m, name, at, normal, r, swell, seed=0):
    """A blister that glows, and its light on the skin round it."""
    n = unit(normal)
    side = np.cross(n, (0, 1, 0) if abs(n[1]) < .9 else (0, 0, 1))
    blister(m, name, np.array(at) - n * .1, n, r, swell, 'sore_hot', 7, seed)     # first, or its light would hide its rim
    m.panel(name + '_light', np.array(at) + n * min(.55, .25 * r * swell), np.cross(side, n), n, r * 4.2 + 1.2, r * 4.2 + 1.2, '@sore_light')


# height, degrees round it, radius: germs that sit on its skin
PATHOGENS = [(26.4, 40, .8), (22.4, 332, .95), (18.6, 40, .8), (14.0, 312, .9), (26.6, 190, 1.0), (16.6, 214, .9), (20.8, 92, .8), (24.6, 278, .8), (10.6, 30, .8)]


def pathogen(m, name, at, normal, r, spin):
    """A round body with stalks and knobs all over, as on a germ."""
    with m.turned(facing(at, normal, spin)):
        ball(m, name, (0, 0, 0), r, '@sore_hot', 7, 4)
        for i in range(8):
            a, up = math.tau * i / 8, (.75, .1)[i % 2]
            d = unit((math.cos(a), up, math.sin(a)))
            m.slab(f'{name}s{i}', d * r * 1.75, d * r * .8, r * .2, r * .2, (0, 1, 0) if up < .5 else (0, .2, 1), 'green_dark', edge=False)
            m.panel(f'{name}k{i}', d * r * 1.85, (0, 1, .01), unit((d[0], .001, d[2])), r * .5, r * .5, 'green', 'green', r * .45, 'green')


@model
def swollen_sores():
    def build(m, w, f):
        beat = lambda i: 1.0 + (.28 if f % 2 == i % 2 else -.05)
        with m.turned(chest(w)):
            for i, (y, deg, r) in enumerate(SORES):
                p, n = on_torso(y, deg, w, .99)
                sore(m, f's{i}', p, n, r, beat(i), i)
            with m.turned(place((0, 27.4, -4.6), x=6 - 5 * w.breath, z=-w.lean * .6)):
                for s in (-1, 1):                                       # two swollen eyes, not the same
                    sore(m, f'eye{s}', (s * 1.6 - .1, 1.75 + .2 * s, -3.6), (s * .22, .05, -1), .82 + .16 * s, .75, 3)
                sore(m, 'neck', (1.4, 4.9, 1.0), (.3, 1, .3), 1.0, beat(1))
            for i, (y, deg, r) in enumerate(PATHOGENS):                 # some of what it is made of, too large to hide, crawls about on it
                p, n = on_torso(y + .5 * math.sin(f * 1.7 + i), deg + 5 * math.sin(f * 1.3 + i * 2), w, 1.0)
                pathogen(m, f'p{i}', p + n * r * .75, n, r, f * 20 + i * 50)
            swing, out = elbow_of(1, w)
            with m.turned(place((8.6, 24.2, .4), x=swing, z=out)):
                sore(m, 'arm', (1.6, -4.8, -2.3), (.5, 0, -1), 1.4, beat(0))
                with m.turned(place((0, -7.2, 0), x=14 + abs(swing) * .3, z=-(out - 4))):
                    sore(m, 'fore', (-.4, -3.6, -3.2), (-.1, 0, -1), 1.6, beat(1), 2)
                    sore(m, 'fore2', (2.0, -2.2, 2.2), (.7, 0, .8), 1.2, beat(0), 4)
        with hips(m, w):
            for s, swing in ((-1, w.left), (1, w.right)):
                with m.turned(place((s * 4.5, 9.6, -.6), x=swing, z=s * 4)):
                    sore(m, f'leg{s}', (s * .6, -1.6 - .5 * s, -3.9), (s * .15, 0, -1), 1.3 + .2 * s, beat(1 + s))
    return frames(build, 'the glowing sores of the swollen body (swollen), beating. .unshaded().seeThrough()', **SWOLLEN_WALK)


# ------------------------------------------------------------------ the Left Hand, grown

def grown_arm(m, w):
    """The place of the wrist: the hand hangs beside the body with its fingertips near the ground, its back to the front."""
    return place((-15.6, 19.4 + .4 * w.breath, -1.2), x=-w.arm * .45 + 2, z=-3 + w.lean * .3, y=14)


def left_hand(m, w, skin=True):
    """Hanging: the wrist at 0, the fingers down, its back to the front; 19 units long, 13 wide. skin False: only what is inside."""
    curl = 4 * w.breath + (5 if w.moving else 0)
    if skin:
        rows = [(1.6, 3.1, 2.9, 0), (-.8, 3.9, 3.2, 0), (-3.4, 5.3, 3.5, .1), (-6.2, 6.1, 3.3, .1), (-8.6, 6.0, 2.7, 0), (-10.0, 4.9, 1.9, 0)]
        swept(m, 'palm', [((0, y, z), rx * (1 + .02 * w.breath), rz) for y, rx, rz, z in rows], '@hand_skin', 14, dent=noise_of(14, 7, 14, .07))
    else:
        for i, x in enumerate((-4.1, -1.4, 1.4, 4.1)):
            m.slab(f'meta{i}', (x * .35, -1.0, 0), (x * .95, -8.6, 0), .9, .8, (0, 0, -1), 'hand_bone')
        m.slab('wrist', (0, 2.0, 0), (0, -1.2, 0), 2.6, 1.5, (0, 0, -1), 'hand_bone')
    for i, (x, lengths, r, bend) in enumerate(((-4.5, (3.2, 2.5, 1.9), 1.55, 6), (-1.55, (3.9, 3.0, 2.2), 1.75, 5), (1.5, (3.7, 2.9, 2.1), 1.72, 5), (4.35, (2.7, 2.2, 1.7), 1.45, 7))):
        at = place((x, -8.7, 0), x=-(bend + curl * .5), z=x * 1.7)
        finger(m, f'finger{i}', at, lengths, r, bend + curl, skin)
    at = place((4.9, -2.6, -.6), x=8, z=50, y=-24)
    finger(m, 'thumb', at, (3.6, 2.8, 2.0), 1.9, 7 + curl, skin, z=-17)


def finger(m, name, at, lengths, r, bend, skin, z=0.0):
    with m.turned(at):
        for k, long in enumerate(lengths):
            a, b = r * (1 - .1 * k), r * (.92 - .1 * k)
            if skin:                                                    # sausages, tight at every joint
                tube(m, f'{name}_{k}', (0, .7, 0), (0, -long - .2, 0), [a * .78, a * 1.12, a * 1.08, b * (.8 if k < 2 else .6)], '@hand_skin', 8)
            else:
                m.slab(f'{name}_{k}', (0, .1, 0), (0, -long + .3, 0), .75, .7, (0, 0, -1), 'hand_bone')
                m.panel(f'{name}_{k}j', (0, 0, 0), (0, 1, 0), (0, 0, -1), 1.25, 1.0, 'hand_bone', None, 1.0, 'hand_bone')
            if k == len(lengths) - 1:
                if not skin:
                    m.panel(name + '_nail', (0, -long + .75, -r * .74), (0, 1, .2), (0, .2, -1), r * 1.0, 1.7, 'hand_nail', None, .3, 'hand_nail')
                break
            step = m.now
            m.now = m.now @ place((0, -long, 0), x=-bend, z=z)
        # m.turned() puts the place back when it ends


def upper_arm_to(m, w, look_, bone):
    """From the shoulder of the swollen body to the wrist of the hand: it swells and turns blue on the way."""
    body, wrist = chest(w), grown_arm(m, w)
    shoulder = (body @ np.array([-8.4, 24.0, .4, 1]))[:3]
    hold = (wrist @ np.array([0, 1.4, 0, 1]))[:3]
    elbow = (shoulder + hold) / 2 + np.array([-2.2, -1.4, 1.8])
    return shoulder, elbow, hold


@model
def grown_hand():
    def build(m, w, f):
        shoulder, elbow, hold = upper_arm_to(m, w, None, None)
        d = noise_of(18, 6, 10, .1)
        with m.turned(chest(w)):
            lump(m, 'shoulder', (-7.6, 24.6, .6), (-.8, .8, 0), 4.6, high=.85)
        tube(m, 'upper', shoulder, elbow, [3.0, 3.8, 3.3], '@swollen_skin', 10, dent=d)
        tube(m, 'fore', elbow + (0, .6, 0), hold, [3.2, 3.9, 3.3], '@swollen_skin', 10, dent=d)
        with m.turned(grown_arm(m, w)):
            left_hand(m, w, False)
            for i, (deg, y, r) in enumerate(((-16, 2.0, 1.3), (30, 1.4, 1.0), (-70, 1.6, 1.2), (80, 2.0, 1.1), (150, 1.8, 1.3), (215, 1.4, 1.1))):
                p, n = on_oval((0, y, 0), 2.9, 2.7, deg)
                lump(m, f'cuff{i}', p, n, r + .3)
    return frames(build, 'the grown Left Hand on its arm: what is solid (arm, bones, nails); grown_hand_skin goes over it. In the place of the left arm of the swollen body.', **SWOLLEN_WALK)


@model
def grown_hand_skin():
    def build(m, w, f):
        with m.turned(grown_arm(m, w)):
            left_hand(m, w)
            for i, pts in enumerate((((-.6, .6), (-2.2, -2.4), (-2.0, -5.2), (-3.9, -8.4)), ((.8, .4), (1.6, -2.8), (.4, -5.4), (1.0, -8.6)), ((-2.2, -2.4), (-4.4, -4.6), (-4.9, -7.2)), ((1.6, -2.8), (3.6, -5.0), (4.0, -8.0)))):
                deep = lambda x, y: -(3.35 if y > -7 else 2.9) * math.sqrt(max(.1, 1 - (x / 6.6) ** 2)) - .1
                m.thread(f'vein{i}', [(x, y, deep(x, y)) for x, y in pts], lambda t: .5 - .22 * t, 'hand_bone', (0, 0, -1))
            for i, (x, y, r) in enumerate(((2.9, -3.4, 1.3), (-3.6, -6.4, 1.0), (.2, -7.2, .8))):
                sore(m, f's{i}', (x, y, -3.1), (x * .12, 0, -1), r, 1.0 + (.25 if (f + i) % 2 else 0), i)
    return frames(build, 'the Left Hand\'s own skin, blue and half clear, as large as a door, with its veins and a few sores. Goes with grown_hand. .seeThrough()', **SWOLLEN_WALK)


# ------------------------------------------------------------------ the giant of time: 32 units tall

TIME_WALK = dict(stride=17, knee=26, bob=.3, sway=2, arms=15)
# height, half width, half depth, how far back. The waist is as narrow as the neck of an hourglass
TIME = [(27.0, 1.5, 1.4, -.3), (26.0, 2.6, 1.9, -.1), (25.0, 5.4, 2.6, 0), (23.2, 5.7, 3.1, 0), (20.8, 4.7, 2.9, 0), (18.4, 2.4, 1.8, 0), (17.0, 1.55, 1.35, 0), (15.6, 2.4, 1.9, 0), (13.8, 4.2, 2.8, 0), (12.0, 4.4, 2.9, 0)]


def time_body(w):
    return place((0, w.up + .22 * w.breath, 0), z=w.lean, y=w.turn, about=(0, 13, 0))


def time_limbs(w):
    """name, place of the joint above it, from, to, radii: arms and legs, the same for the skin and for the water in them."""
    body, low = time_body(w), place((0, w.up, 0), z=w.lean * .4, y=-w.turn, about=(0, 13, 0))
    for s, swing in ((-1, -w.arm), (1, w.arm)):
        up = body @ place((s * 5.6, 24.4, 0), x=swing, z=s * (9 + 1.5 * w.breath))
        yield f'upper{s}', up, (0, 1.5, 0), (0, -7.0, 0), ((0, .55), (.1, 1.35), (.25, 1.6), (.6, 1.3), (1, 1.0))
        fore = up @ place((0, -6.8, 0), x=12 + abs(swing) * .4, z=-s * 5)
        yield f'fore{s}', fore, (0, .5, 0), (0, -7.2, 0), (1.05, 1.2, 1.0, .75)
        palm = fore @ place((0, -7.2, 0), x=6, y=-s * 50)
        yield f'palm{s}', palm, (0, .3, 0), (0, -2.0, 0), (.8, 1.2, 1.1)
        for i, (x, l) in enumerate(((-.95, 2.5), (-.32, 3.0), (.32, 2.9), (.95, 2.3))):
            yield f'fing{s}{i}', palm @ place((x, -1.9, 0), x=8 + 3 * i, z=x * 7), (0, .3, 0), (0, -l, 0), (.36, .36, .16)
        yield f'thumb{s}', palm @ place((s * 1.1, -.6, -.2), x=10, z=s * 34), (0, .2, 0), (0, -2.1, 0), (.42, .4, .2)
    for s, swing, knee in ((-1, w.left, w.left_knee), (1, w.right, w.right_knee)):
        hip = low @ place((s * 2.3, 13.0, 0), x=swing, z=s * 2.5)
        yield f'thigh{s}', hip, (0, .8, 0), (0, -6.6, 0), (1.9, 2.35, 1.9, 1.45)
        shin = hip @ place((0, -6.4, 0), x=knee)
        yield f'shin{s}', shin, (0, .4, 0), (0, -6.0, 0), (1.5, 1.75, 1.35, 1.0)
        yield f'foot{s}', shin @ place((0, -6.0, 0), x=-(swing + knee) * .75 + 76), (0, 1.3, 0), (0, -3.2, 0), (1.0, 1.15, 1.0, .4)


def time_head(w):
    return time_body(w) @ place((0, 27.0, -.3), x=8 - 3 * w.breath, z=-w.lean)


@model
def time_giant():
    """What one sees first: the skin of water colour. Only its outside is drawn, so the water in it and the world behind show through once."""
    def build(m, w, f):
        with m.turned(time_body(w)):
            swept(m, 'body', [((0, y, z), x * (1 + .03 * w.breath * (y > 19)), d) for y, x, d, z in TIME], '@wash', 14, lap=1.0)
        with m.turned(time_head(w)):
            lathe(m, 'head', [(.7, 5.75), (1.7, 5.2), (2.25, 3.9), (2.2, 2.4), (1.65, .8), (.9, -.1)], '@wash_face', 12, lap=1.0, squash=1.12)
            m.panel('crown', (0, 5.72, 0), (0, 0, -1), (0, 1, 0), 1.5, 1.6, 'water_light')
            for i, (deg, wide, long) in enumerate(((180, 3.4, 12.5), (138, 2.8, 10.5), (222, 2.8, 10.5), (104, 1.9, 7.5), (256, 1.9, 7.5))):    # hair, a thin fall of water
                p, n = on_oval((0, 5.0, 0), 1.6, 1.8, deg)
                top, low = p, on_oval((0, 2.6, 0), 2.35, 2.6, deg)[0]
                end = low + (0, 2.6 - long, .5 + (1.2 if w.moving else 0) + (.4 if f % 2 else 0)) - (n[0] * .5, 0, 0)
                for k, (a, b) in enumerate(((top, low), (low, end))):
                    m.panel(f'hair{i}{k}', (a + b) / 2, a - b, n, wide * (.95 if k == 0 else .85), float(np.linalg.norm(a - b)) + .1, ('@wash_edge', 0, 0, 1, .3) if k == 0 else ('@wash_edge', 0, .3, 1, 1),
                            ('@wash_edge', 1, 0, 0, .3) if k == 0 else ('@wash_edge', 1, .3, 0, 1))
        for name, at, p, q, radii in time_limbs(w):
            with m.turned(at):
                tube(m, name, p, q, radii, '@wash', 8 if name[:4] not in ('fing', 'thum') else 5, ends=False, lap=1.0)
        # hair and mantle: thin washes that run down its back and off its shoulders and drip away
        with m.turned(time_body(w)):
            for i, (x, y, z, wide, long, yaw) in enumerate(((-3.4, 25.6, 2.2, 5.0, 11, 16), (0, 26.4, 2.7, 5.2, 14, 0), (3.4, 25.6, 2.2, 5.0, 11, -16), (-6.0, 25.2, .8, 3.6, 8, 58), (6.0, 25.2, .8, 3.6, 8, -58))):
                sway = (3 if f % 2 else -2) + (7 if w.moving else 0)
                with m.turned(place((x, y, z), x=-(5 + sway), y=yaw)):
                    m.panel(f'mantle{i}', (0, -long / 2, 0), (0, 1, 0), (0, 0, 1), wide, long, '@wash_edge', ('@wash_edge', 1, 0, 0, 1))
        for i in range(8):                                              # a skirt of the same round the hips
            p, n = on_oval((0, 13.0, 0), 4.5, 3.0, i * 45 + 22)
            with m.turned(place((0, w.up, 0), y=-w.turn, z=w.lean * .4, about=(0, 13, 0))):
                down = np.array([n[0] * .32, -1, n[2] * .32 + (.25 if w.moving else 0)])
                m.panel(f'skirt{i}', p - (0, 0, 0) + unit(down) * 3.4, -down, n, 4.0, 7.4, '@wash_edge', ('@wash_edge', 1, 0, 0, 1))
    return frames(build, 'the giant of time, its skin of half clear water colour, 32 units tall, seen from outside only. Frames as in rig.py (.frames(7).smooth()). .seeThrough()', **TIME_WALK)


@model
def time_giant_water():
    """What runs inside it, slowly: from the head through the narrow waist into the legs, down the arms and off the fingers."""
    def build(m, w, f):
        fall = lambda k: ('@falling', 0, 0, 1, 1)
        with m.turned(time_head(w)):
            for a in (0, 90):
                with m.turned(place(y=a + 20)):
                    m.panel(f'head{a}', (0, 2.6, 0), (0, 1, 0), (0, 0, -1), 2.5, 5.4, fall(0), fall(0))
        with m.turned(time_body(w)):
            for i, (y0, y1, wide) in enumerate(((25.4, 21.8, 5.0), (22.0, 17.2, 3.4), (17.4, 11.6, 3.6))):
                for a in (0, 60, 120):
                    with m.turned(place(y=a)):
                        m.panel(f'fall{i}{a}', (0, (y0 + y1) / 2, 0), (0, 1, 0), (0, 0, -1), wide * (1 if a == 0 else .7), y0 - y1, fall(i), fall(i))
            # the upper glass, half run out, and what has come down into the lower one
            lathe(m, 'upper', [(4.3, 21.6), (3.7, 20.0), (2.0, 18.3), (1.1, 17.0)], 'water_deep', 12, squash=.62, lap=1.0)
            lathe(m, 'surface', [(.2, 21.72), (4.2, 21.6)], 'water_light', 12, squash=.62, lap=1.0)
            lathe(m, 'lower', [(.25, 15.4), (1.5, 14.0), (3.4, 12.7), (3.7, 11.9)], 'water_deep', 12, squash=.66, lap=1.0)
        for name, at, p, q, radii in time_limbs(w):
            if name[:4] in ('palm', 'foot', 'thum') or name[:4] == 'fing' and name[-1] != '1':
                continue
            with m.turned(at):
                long, r = p[1] - q[1], max(x[1] if isinstance(x, tuple) else x for x in radii)
                if name[:4] == 'fing':                                  # drops on their way down from the fingertips
                    for k in range(3):
                        y = q[1] - 1.2 - k * 2.6 - (f % 2) * 1.0
                        ball(m, f'{name}d{k}', (0, y, 0), .3 - .06 * k, 'water_light', 5, 3, tall=1.7)
                    continue
                for a in (0, 90):
                    with m.turned(place(y=a)):
                        m.panel(f'{name}{a}', (0, (p[1] + q[1]) / 2, 0), (0, 1, 0), (0, 0, -1), r * 1.25, long, fall(3), fall(3))
    return frames(build, 'the water that falls slowly inside the giant of time (time_giant): the picture moves by itself. .unshaded().seeThrough()', **TIME_WALK)


@model
def time_floor():
    m = Sculpt('a stain of water colour on the floor, dried in rings, 1 block wide. .unshaded().seeThrough()')
    on_ground(m, 'flat', 'wash_floor', 16, .1)
    return m


# ------------------------------------------------------------------ the God of Decay: 36 units tall to the top of its hump

GOD_WALK = dict(stride=9, knee=10, bob=.35, sway=3, arms=7)
GOD_SEGS = 18
# along its bent back: the point, half width, half depth
GOD = [((0, 32.2, -8.0), 2.6, 2.4), ((0, 34.0, -5.0), 5.2, 4.0), ((0, 34.0, -1.2), 7.4, 5.4), ((0, 31.6, 2.4), 8.4, 6.6), ((0, 27.4, 4.2), 8.6, 7.2), ((0, 22.4, 4.0), 8.4, 7.4), ((0, 17.0, 2.8), 8.6, 7.8),
       ((0, 11.0, 1.6), 9.4, 8.6), ((0, 5.4, .9), 10.4, 9.6), ((0, .5, .6), 11.6, 10.6)]


def god_body(w):
    return place((0, w.up + .3 * w.breath, 0), z=w.lean * .8, x=1.2 * w.breath, y=w.turn, about=(0, 6, 0))


def god_spine(w):
    """The upper half goes with the body, the hem stays on the ground and swings after it."""
    m, out = god_body(w), []
    for i, (p, rx, rz) in enumerate(GOD):
        k = min(1.0, p[1] / 17)
        at = (m @ np.array([*p, 1]))[:3] * k + np.array(p) * (1 - k)
        if i >= 7:
            at = at + np.array([math.sin(w.phase - .8) * (i - 6) * .28 if w.moving else 0, 0, (i - 6) * .35 if w.moving else 0])
        out.append((at, rx * (1 + .02 * w.breath), rz * (1 + .02 * w.breath)))
    return out


@model
def god_of_decay():
    def build(m, w, f):
        folds = lambda i, a: 1 + (.012 * i) * math.sin(a * 9 + i * .5) + .01 * i * math.sin(a * 4 + 1)
        swept(m, 'robe', god_spine(w), '@robe', GOD_SEGS, wave=folds, back=lambda r, c: ('@robe', c / GOD_SEGS, r / 9, (c + 1) / GOD_SEGS, (r + 1) / 9) if r >= 6 else None, lap=1.05)
        swept(m, 'inside', [(p, x * .82, z * .82) for p, x, z in god_spine(w)[4:]], 'black', 10)
        with m.turned(god_body(w)):
            d = noise_of(31, 8, GOD_SEGS, .07)
            swept(m, 'shawl', [(p, rx * 1.09 + .3, rz * 1.09 + .3) for p, rx, rz in GOD[1:6]], '@shawl', GOD_SEGS, dent=d, lap=1.06)
            swept(m, 'collar', [((0, 31.9, -8.9), 2.7, 2.5), ((0, 33.0, -7.6), 3.7, 3.2), ((0, 34.0, -5.6), 5.2, 3.9)], '@shawl', 12, back='bark')
            overgrown(m)
            god_head(m, w)
            for s in (-1, 1):
                god_arm(m, w, s)
        for s, swing in ((-1, w.left), (1, w.right)):                    # two bare old feet come out under the hem
            with m.turned(place((s * 4.4, .9, -7.6 - swing * .28), x=0, y=-s * 8)):
                lift = max(0.0, -s * math.sin(w.phase)) * 1.1 if w.moving else 0
                with m.turned(place((0, lift, 0), x=lift * 9)):
                    tube(m, f'foot{s}', (0, .5, 3.4), (0, 0, -2.6), [1.3, 1.6, 1.5], '@old_skin', 8, squash=.75)
                    for i in range(4):
                        tube(m, f'toe{s}{i}', ((i - 1.5) * .8, .1, -2.2), ((i - 1.5) * .95, -.35, -4.1 + .3 * abs(i - 1)), [.5, .52, .4], '@old_skin', 6)
    return frames(build, 'the God of Decay: an ancient, hunched, friendly figure in a rotting robe and shawl, 36 units tall. Frames as in rig.py (.frames(7).smooth()). .seeThrough() (holes, hair and cobwebs)', **GOD_WALK)


def overgrown(m):
    """What has grown on it: moss, toadstools, a dead sapling, cobwebs."""
    at = lambda i, t, deg, out=1.0: on_bend(i, t, deg, 1.12 * out)
    for i, (row, t, deg, r) in enumerate(((1, .6, 200, 1.9), (2, .5, 150, 2.6), (3, .3, 230, 2.2), (3, .8, 130, 1.8), (2, .2, 60, 1.6), (4, .5, 190, 2.0), (2, .9, 285, 1.7))):
        p, n = at(row, t, deg)
        lump(m, f'moss{i}', p - n * .4, n, r, 'moss', 7, .45, i * 40)
    for i, (row, t, deg, h, r) in enumerate(((2, .3, 118, 3.0, 1.6), (2, .55, 104, 2.0, 1.1), (2, .15, 100, 1.6, .9), (3, .2, 248, 2.6, 1.5), (3, .45, 262, 1.7, 1.0), (1, .8, 236, 1.8, 1.0))):
        p, n = at(row, t, deg)
        up = unit(n + (0, 1.6, 0))
        tube(m, f'stem{i}', p + up * h, p - up * .4, [.32 * r, .3 * r, .45 * r], 'shroom', 6, ends=False)
        with m.turned(facing(p + up * h, up, i * 70)):
            lathe(m, f'cap{i}', [(.35 * r, .62 * r), (.85 * r, .3 * r), (1.1 * r, -.25 * r)], 'shroom_cap', 7, back='shroom')
            lid(m, f'cap{i}_top', (0, .61 * r, 0), .38 * r, 'shroom_cap', segs=7)
    p, n = at(2, .8, 176)
    root = p - n * .3
    trunk = [root, root + (.5, 2.2, .4), root + (.1, 4.4, .9), root + (.9, 6.4, 1.0)]
    m.thread('tree', trunk, lambda t: 1.0 - .6 * t, 'bark')
    for i, (a, b) in enumerate(((1, (2.6, 1.8, .4)), (2, (-2.3, 1.7, .6)), (2, (1.2, 1.6, 1.8)), (3, (-1.0, 1.6, -.4)), (3, (1.6, 1.2, .2)))):
        end = trunk[a] + np.array(b)
        m.thread(f'twig{i}', [trunk[a], (trunk[a] + end) / 2 + (0, .3, 0), end], lambda t: .45 - .25 * t, 'bark')
        m.panel(f'leaf{i}', end + (0, -.5, 0), (.3, 1, 0), (0, .2, -1), .9, 1.3, 'leaf_dead', 'leaf_dead')
    for i, (x, y, z, size, side) in enumerate(((-8.3, 27.6, -3.2, 5.0, 1), (8.4, 28.0, -2.8, 4.4, -1))):    # from the arms to the shawl
        u0, u1 = (0, 1) if side > 0 else (1, 0)
        m.panel(f'web{i}', (x, y, z), (0, 1, 0), (-side * .4, 0, -1), size, size, ('@web', u0, 0, u1, 1), ('@web', u1, 0, u0, 1))


def on_bend(i, t, deg, out):
    """A place on the skin between two rings of its back."""
    (p, rx, rz), (q, sx, sz) = GOD[i], GOD[i + 1]
    p, q = np.array(p), np.array(q)
    at, up = p + (q - p) * t, p - q
    a = math.radians(deg)
    ax, u = np.array([1, 0, 0.]), unit(up)
    back = unit(np.cross(ax, u))
    d = ax * (rx + (sx - rx) * t) * math.sin(a) - back * (rz + (sz - rz) * t) * math.cos(a)
    return at + d * out, unit(d)


def god_head(m, w):
    with m.turned(place((0, 31.0, -10.6), x=-10 - 4 * w.breath, z=-w.lean * .9 + 3)):
        lathe(m, 'neck', [(1.9, 1.6), (2.1, -1.6)], '@old_skin', 8)
        rows = [(.9, 7.1), (2.3, 6.5), (3.05, 5.1), (3.15, 3.5), (2.95, 1.8), (2.45, .2), (1.6, -1.0)]
        lathe(m, 'head', rows, '@old_face', 14, squash=1.1, lap=1.03)
        m.panel('crown', (0, 7.08, 0), (0, 0, -1), (0, 1, 0), 1.9, 2.0, '@old_skin')
        m.slab('nose', (0, 3.9, -3.35), (0, 1.5, -4.35), 1.0, 1.1, (0, .3, -1), '@old_skin')
        m.panel('nosetip', (0, 1.45, -4.3), (0, 1, 0), (0, 0, -1), 1.35, 1.05, '@old_skin', None, 1.1, '@old_skin')
        for s in (-1, 1):
            m.slab(f'ear{s}', (s * 3.25, 4.6, .3), (s * 3.05, 1.5, .1), 1.5, .5, (s, 0, -.4), '@old_skin')
            for k in range(4):                                          # brows like old thatch
                m.panel(f'brow{s}{k}', (s * (.75 + k * .62), 4.45 - .1 * k * k, -3.75 + .12 * k), (s * (.1 + .25 * k), 1, -.35), (s * .12 * k, .25, -1), .75, 1.0 + .22 * k, 'brow_hair', 'brow_hair', .35, 'brow_hair')
            m.panel(f'side{s}', (s * 3.2, .2, .9), (s * .12, 1, 0), (s, 0, -.1), 4.4, 9.4, '@hair_thin', '@hair_thin')
            for k in range(3):                                          # moustache
                m.panel(f'lip{s}{k}', (s * (.85 + k * .5), -.55 - k * .45, -3.85 + k * .12), (-s * (.95 - .2 * k), 1, 0), (s * .15, 0, -1), 1.5, 4.0 - .3 * k, ('@beard', .2, 0, .8, .8), ('@beard', .2, 0, .8, .8))
        m.panel('back', (0, 1.0, 3.35), (0, 1, -.1), (0, 0, 1), 5.6, 10.5, '@hair_thin', '@hair_thin')
        # its beard hangs straight down whatever the head does
        with m.turned(place((0, -.2, -2.4), x=12 + 4 * w.breath + (2 if f_even(w) else -2))):
            for k, (x, z, wide, long, yaw) in enumerate(((0, -.5, 5.4, 17.5, 0), (-1.5, .1, 4.6, 14.5, 24), (1.5, .1, 4.6, 15.5, -24), (0, .7, 4.4, 12, 0), (-.7, -.75, 2.6, 13, 8), (.9, -.8, 2.4, 11, -10))):
                with m.turned(place((x, .8, z), y=yaw, x=1.5 * k - 3)):
                    m.panel(f'beard{k}', (0, -long / 2, 0), (0, 1, 0), (0, 0, -1), wide, long, '@beard', '@beard')
        m.panel('chin', (0, -.3, -2.75), (0, 1, -.2), (0, -.2, -1), 4.2, 2.0, 'brow_hair', None, 1.2, 'brow_hair')


def f_even(w):
    return w.breath < .4 or (w.moving and math.sin(w.phase) > .5)


def god_arm(m, w, s):
    """The right one leans on a stick, the left one hangs, its hand open."""
    d = noise_of(36 + s, 6, 9, .1)
    if s > 0:
        shoulder, elbow, hand = np.array([7.4, 29.2, -3.0]), np.array([11.4, 21.4, -4.6]), np.array([10.6, 18.0, -11.4])
        step = np.array([0, .5 * abs(math.sin(w.phase)), -w.arm * .22]) if w.moving else np.zeros(3)
        hand, elbow = hand + step, elbow + step * .5
    else:
        shoulder, elbow, hand = np.array([-7.4, 29.0, -3.2]), np.array([-10.6, 20.4, -3.4]), np.array([-9.8, 12.8, -7.4])
        hand = hand + np.array([0, 0, w.arm * .3])
    tube(m, f'sleeve{s}', shoulder + (-s * .6, 1.6, 0), elbow, [3.3, 3.5, 3.7, 3.9], '@sleeve', 10, dent=d, ends=False)
    mid = elbow + (hand - elbow) * .66
    tube(m, f'cuff{s}', elbow + (0, 1.2, 0), mid, [3.4, 3.6, 4.3], ('@robe'), 10, dent=d, ends=False)
    tube(m, f'cuffin{s}', elbow + (0, .6, 0), mid, [2.0, 2.8, 3.5], 'black', 8, ends=False)
    way = unit(mid - elbow)
    lid(m, f'dark{s}', mid - way * .7, 3.3, 'black', way)
    tube(m, f'wrist{s}', elbow + (hand - elbow) * .5, hand, [1.0, .95, 1.05], '@old_skin', 8)
    if s > 0:
        ball(m, 'fist', hand + (0, -.2, -.6), 1.7, '@old_skin', 8, 4, .06, 6)
        for i in range(4):
            y = 1.1 - i * .75
            tube(m, f'grip{i}', hand + (.9, y, -1.0), hand + (-1.1, y - .15, -2.0), [.46, .52, .42], '@old_skin', 6)
        foot = np.array([hand[0] + .2, 0.1, hand[2] - .9])
        if w.moving:
            foot[1] += max(0.0, math.sin(w.phase)) * .9
        stick = [foot, foot + (.3, 6, .1), foot + (-.4, 12, -.2), hand + (.1, 0, -.9), hand + (.7, 6.0, -1.0), hand + (-.2, 11.0, -.6), hand + (1.0, 14.6, -.4), hand + (3.0, 15.8, .1), hand + (4.0, 14.2, .3), hand + (3.1, 12.8, .3)]
        m.thread('stick', stick, lambda t: 1.0 + .35 * math.sin(t * 9), 'bark', ext=.18)
        for i, k in enumerate((2, 5)):
            ball(m, f'knot{i}', stick[k], .95, 'bark', 6, 3)
        hook = stick[-1]                                                # an old lamp hangs from its crook; it has long gone out
        m.thread('chain', [hook, hook + (0, -1.6, 0)], .22, 'rust')
        tube(m, 'lamp', hook + (0, -1.5, 0), hook + (0, -4.3, 0), [.5, 1.1, 1.1, .9], 'rust', 6)
        m.panel('moth', hook + (.2, -1.0, -1.3), (.2, 1, 0), (0, .3, -1), 1.6, 1.0, 'dust', 'dust')
    else:
        with m.turned(facing(hand, elbow - hand)):
            ball(m, 'palm', (0, -1.0, 0), 1.55, '@old_skin', 8, 4, .06, 9, tall=1.1)
            for i, (x, l) in enumerate(((-1.15, 2.6), (-.4, 3.2), (.4, 3.1), (1.15, 2.4))):
                with m.turned(place((x, -2.2, 0), z=x * 9, x=10 + i * 3)):
                    tube(m, f'fing{i}', (0, .3, 0), (0, -l * .55, 0), [.42, .46, .5], '@old_skin', 6)
                    with m.turned(place((0, -l * .55, 0), x=18)):
                        tube(m, f'fingb{i}', (0, .1, 0), (0, -l * .55, 0), [.5, .4, .3], '@old_skin', 6)
            with m.turned(place((1.3, -.8, -.4), z=46, x=14)):
                tube(m, 'thumb', (0, .3, 0), (0, -2.2, 0), [.5, .52, .34], '@old_skin', 6)


@model
def god_floor():
    m = Sculpt('grey, cracked, withered ground, 1 block wide, thin toward its rim. .seeThrough()')
    on_ground(m, 'flat', 'old_ground', 16, .1)
    return m
