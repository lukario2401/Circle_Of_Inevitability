"""Shelf 'dreams': key 3. The oval lights of dreams, the limbs of a Nightmare, the soul that walks, the great dream and the way out of it.

A new dream: draw its picture in scenes.py (@dream), then dream_<name> is there as a model by itself."""
import math

import numpy as np

import textures  # noqa: F401  (first: the pictures need it)
from common import WOLF_RED, dark_cloth, eye, ghost, rays, scatter, scythe, shards, splash
from creature_kit import tufts
from kit import TAU, Thing, V, add, ball, ease, frames, front_to, lerp, looks, place, polar, pose, shelf, shining, states, through, unit  # noqa: F401
from scenes import DREAMS

dreams = shelf('dreams')


# ------------------------------------------------------------------ dreams that can be seen

def _oval(m, name, c, w, h, t, pic, look='mist_pale', n=18, thick=.7, wisps=7):
    """The oval light of a dream: its picture, a soft rim, wisps that leave it."""
    c = V(c, float)
    m.panel(name + 'p', tuple(c), (0, 1, 0), (0, 0, -1), w, h, pic, pic)
    pts = [c + V((-math.sin(a) * w * .485, math.cos(a) * h * .49, 0)) for a in (i / n * TAU for i in range(n))]
    for i in range(n):
        k = thick * (1 + .3 * math.sin(t + i * TAU / n * 3))
        m.slab(f'{name}r{i}', pts[i], pts[(i + 1) % n], k, k * 1.4, (0, 0, -1), look, ext=.2)
    for i in range(wisps):
        a = (i + .5) / wisps * TAU
        d = V((-math.sin(a), math.cos(a), 0))
        root = c + d * V((w, h, 0)) * .47
        m.ray(f'{name}w{i}', root, root + d * (2.4 + 1.2 * math.sin(t + i * 2)) * w / 12 + V((0, 1.6, .5 * math.sin(t + i))) * w / 12, .9 * w / 12, 'mist', .3, parts=2)


for _d, _says in DREAMS.items():
    def _dreamed(d=_d):
        return frames(f'a dream: {d}', 4, lambda m, f: _oval(m, 'o', (0, 10, 0), 15, 20, f / 4 * TAU, f'@dream_{d}' if not d.startswith('dream_') else f'@{d}'))
    _t = _d[6:] if _d.startswith('dream_') else _d
    add(dreams, 'dream_' + _t, _dreamed, f'What somebody dreams, as the oval light over them that a Nightmare sees: {_t.replace("_", " ")}. {_says} Turn it to whoever looks. Frames glide.')


@dreams
def dream_empty():
    """A sleeper whose dream nobody has looked into yet: a dim oval light. Frames glide."""
    return frames('a sleeper', 4, lambda m, f: _oval(m, 'o', (0, 6, 0), 9, 12, f / 4 * TAU, '@dream_oval', 'mist_thick', wisps=5))


@dreams
def dream_in_dream():
    """Never Woke Up: a dream in a dream in a dream, each a little further in. Frames 0 to 7 they come up one after the other."""
    def build(m, f):
        for i in range(4):
            k = ease(i * .16, i * .16 + .42, f / 7)
            s = 1 - i * .2
            _oval(m, f'o{i}', (0, 12, -i * 3.2 * k), (18 * s) * k + .3, (24 * s) * k + .4, f * .8 + i, '@dream_never_woke_up', wisps=3)
    return frames('a dream in a dream', 8, build)


@dreams
def dream_breaks():
    """A dream ends: its oval cracks and falls apart into splinters that fade like breath. Frames 0 to 6. Backward: It Was Only a Dream."""
    def build(m, f):
        t = f / 6
        rnd = np.random.RandomState(3)
        for i in range(6):
            for q in range(5):
                x, y = (q - 2) * 3.0, (i - 2.5) * 3.4
                if (x / 8) ** 2 + (y / 10.6) ** 2 > 1:
                    continue
                d = V((x * 1.6, y * 1.2 + 2, -9 * rnd.rand())) * ease(0, 1, t) + V((0, -9 * t * t, 0))
                k = 1 - .8 * t
                with m.turned(place(tuple(V((x, 10 + y, 0)) + d), x=40 * t * (rnd.rand() * 2 - 1), z=40 * t * (rnd.rand() * 2 - 1))):
                    u, v = 1 - (q + 1) / 5, 1 - (i + 1) / 6
                    m.panel(f's{i}{q}', (0, 0, 0), (0, 1, 0), (0, 0, -1), 3.05 * k, 3.45 * k, ('@dream_oval', u, v, u + .2, v + 1 / 6), ('@dream_oval', u + .2, v, u, v + 1 / 6), .25, 'mist_pale')
    return frames('a dream breaks', 7, build)


# ------------------------------------------------------------------ pulled into a dream

@dreams
def pull_thread():
    """Pull into a Dream: a thread of silver and dark that is wound from their brow to your hand, 1 block long to the front. Frames glide toward you."""
    def build(m, f):
        t = f / 5
        for s in range(2):
            pts = [V((math.sin(q * TAU / 8 + s * math.pi + t * TAU) * .55, math.cos(q * TAU / 8 + s * math.pi + t * TAU) * .55, -2 * q)) for q in range(9)]
            for q in range(8):
                m.slab(f't{s}{q}', pts[q + 1], pts[q], .3, .3, (0, 1, 0), 'letter' if s else 'shadow_edge', ext=.1)
        for i in range(3):
            z = -16 * (1 - (i + t) / 3)
            k = math.sin(math.pi * (i + t) / 3)
            m.stud(f'd{i}', (0, 0, z), .75 * k + .04, 'letter')
    return frames('a thread of sleep', 5, build)


@dreams
def eyelids():
    """Somebody falls into a dream: over their brow a great eye grows heavy and shuts. Frames 0 to 8. Backward they wake up."""
    def build(m, f):
        o = (1, .92, .6, .72, .45, .5, .2, .06, 0)[f]
        eye(m, 'e', (0, 7, 0), 13, o, (0, -.4 * (1 - o)), h=8, iris='@iris_sky', white='@eye_white', cols=12, lashes=9, rim='letter_dim', brow=1.2)
    return frames('the eyes fall shut', 9, build)


@dreams
def dream_mist():
    """Somebody who dreams with open eyes: a band of grey mist lies over their eyes and drifts off behind them. Worn, frames glide."""
    def build(m, f):
        t = f / 5 * TAU
        for i in range(14):
            a = (i / 14 - .5) * .9
            p = polar(a, 4.9, 28.4 + .25 * math.sin(t + i))
            m.panel(f'b{i}', p, (0, 1, 0), polar(a, 1), 2.4, 2.2 + .3 * math.sin(t + i * 1.3), 'mist_thick', 'mist_thick', .3, 'mist_pale')
        for i in range(6):
            s = -1 if i % 2 else 1
            q = (f / 5 + i / 6) % 1
            m.ray(f'w{i}', (s * 4.4, 28.4 + (i % 3) - 1, 1), (s * (5 + 3 * q), 29 + (i % 3) + 2.4 * q, 7 + 9 * q), 1.7 * math.sin(math.pi * q) + .05, 'mist', .3, (s, 0, 0), parts=2)
    return frames('somebody dreams', 5, build)


# ------------------------------------------------------------------ the limbs of a Nightmare

def _limb(m, name, shape, root, elbow, hand, s, hold=0.0, k=1.0, claw=1.0):
    """One limb out of a back. shape: 'flesh', 'wolf' or 'arm'. s: its side. hold: how far its hand is closed."""
    root, elbow, hand = V(root, float), V(elbow, float), V(hand, float)
    way = unit(hand - elbow)
    if shape == 'flesh':                                               # wet black flesh with bones that show in it
        wrist = hand - way * 5 * k
        m.limb(name + 'u', [root, lerp(root, elbow, .5) + V((s * .8, 1.2, .6)) * k, elbow], 2.3 * k, 1.35 * k, 'flesh_black', 7, n=4)
        ball(m, name + 'j', tuple(elbow), 1.75 * k, 'bone_dark', 7, 4)
        m.limb(name + 'd', [elbow, lerp(elbow, wrist, .4) + V((s * .7, .8, 0)) * k, wrist], 1.5 * k, .95 * k, 'flesh_black', 7, n=4)
        for i in range(4):
            p = lerp(root, elbow, .2 + i * .2)
            m.fang(f'{name}t{i}', p, unit(V((s * .5, 1, .5))), 2.6 * k, 1.1 * k, 'bone_dark', parts=1)
        for i in range(3):
            p = lerp(elbow, wrist, .2 + i * .25)
            m.fang(f'{name}v{i}', p, unit(V((s * .4, 1, .5))), 2.0 * k, .9 * k, 'bone_dark', parts=1)
        side = unit(np.cross(way, (0, 1, .15) if abs(way[1]) < .9 else (0, 0, 1)))
        up = np.cross(side, way)
        for i in range(4):                                             # long fingers that end in points
            q = (i - 1.5)
            a = wrist + side * q * .8 * k
            b = a + (way * (3.4 - hold * 1.2) + side * q * (1.0 - hold) + up * (1.0 - .8 * abs(q) * .4)) * k
            c = hand + (side * q * (1.5 - 1.4 * hold) - up * (1.4 + 2.4 * hold) + way * (2.6 - 3.2 * hold)) * k * claw
            m.limb(f'{name}f{i}', [a, b], .62 * k, .5 * k, 'flesh_black', 5, n=1)
            m.fang(f'{name}c{i}', b, c - b, float(np.linalg.norm(c - b)), 1.05 * k, 'nail', parts=2)
    elif shape == 'wolf':
        wrist = hand - way * 7 * k
        m.limb(name + 'u', [root, lerp(root, elbow, .45) + V((s * 1.4, 1.2, 0)) * k, elbow], 3.0 * k, 2.2 * k, 'fur', 8, n=4)
        ball(m, name + 'j', tuple(elbow), 2.4 * k, 'fur', 7, 4)
        m.limb(name + 'd', [elbow, lerp(elbow, wrist, .5) - V((0, 0, 1.2)) * k, wrist], 2.3 * k, 1.35 * k, 'fur', 8, n=4)
        spots = [(lerp(root, elbow, t), unit(V((s * .6, .9, .4)))) for t in (.1, .35, .6, .85)] + [(lerp(elbow, wrist, t), unit(V((s * .6, .4, .8)))) for t in (.05, .3, .55, .8)]
        tufts(m, name + 't', spots, 6.0 * k, 4, WOLF_RED['tufts'], .4, unit(hand - root))
        side = unit(np.cross(way, (0, 1, .15) if abs(way[1]) < .9 else (0, 0, 1)))
        up = np.cross(side, way)
        m.limb(name + 'p', [wrist, wrist + way * 3.4 * k], 1.7 * k, 2.5 * k, 'fur', 8, n=2)
        for i in range(4):
            q = i - 1.5
            a = wrist + (way * 3 + side * q * 1.15) * k
            b = a + (way * 2.6 + side * q * .35 - up * .3) * k
            m.limb(f'{name}f{i}', [a, b], .95 * k, .85 * k, 'fur', 5, n=1)
            m.fang(f'{name}c{i}', b, unit(way * 1.0 - up * (.5 + hold)), 2.9 * k * claw, .95 * k, 'nail', curl=tuple(-up * .7 * k))
    else:                                                              # an arm in short black fur
        wrist = hand - way * 1.5 * k
        m.limb(name + 'u', [root, lerp(root, elbow, .4) + V((s * .9, .8, 0)) * k, elbow], 2.7 * k, 1.75 * k, 'fur', 8, n=4)
        ball(m, name + 'j', tuple(elbow), 1.9 * k, 'fur', 7, 4)
        m.limb(name + 'd', [elbow, lerp(elbow, wrist, .35) + V((s * .5, -.5, 0)) * k, wrist], 2.1 * k, 1.2 * k, 'fur', 8, n=4)
        spots = [(lerp(root, elbow, t), unit(V((s, .5, .5)))) for t in (.25, .55, .85)] + [(lerp(elbow, wrist, t), unit(V((s, -.4, .6)))) for t in (.2, .5, .8)]
        tufts(m, name + 't', spots, 3.6 * k, 6, ('@tuft', '@tuft_red'), .3, unit(hand - root))
        side = unit(np.cross(way, (0, 1, .15) if abs(way[1]) < .9 else (0, 0, 1)))
        up = np.cross(side, way)
        m.fist(name + 'h', wrist, way, -up, 4.6 * k, 'fur', .25 + .75 * hold, 1.1, -s, 'nail')


# where they are: (root, elbow, hand) of the upper and the lower limb on the side +1, and what they do when they strike or carry
_PLACES = {
    'flesh': (((2.0, 21.5, 2.2), (12, 35, 6), (17, 22, -7)), ((2.2, 16.0, 2.2), (16, 22, 8), (21, 3, -3))),
    'wolf': (((2.2, 21.0, 2.6), (26, 50, -10), (46, 1, -34)), ((2.2, 16.0, 2.6), (28, 46, 22), (48, 1, 38))),
    'arm': (((2.2, 22.0, 2.4), (12, 27, 6), (13, 15, -7)), ((2.2, 16.5, 2.4), (12.5, 14, 7), (12, 4, -6))),
}
_REACH = {'flesh': ((7, 33, -26), (3, 18, -70)), 'wolf': ((10, 46, -44), (3, 16, -112)), 'arm': ((8, 27, -24), (3, 19, -58))}
_SIZE = {'flesh': 1.0, 'wolf': 1.5, 'arm': 1.15}


def _limbs(m, shape, f, with_scythe=False):
    """Frames 0 to 3 they breathe; 4 and 5, 6 and 7, 8 and 9, 10 and 11: the first, second, third, fourth draws back and strikes; 12 to 14 they grow; 15 two of them carry something."""
    t = f / 4 * TAU if f < 4 else 0
    for i in range(4):                                                 # 0 upper right, 1 upper left, 2 lower right, 3 lower left
        s, low = (-1 if i % 2 == 0 else 1), i // 2
        root, elbow, hand = (V(p, float) for p in _PLACES[shape][low])
        still = shape == 'wolf'
        elbow = elbow + V((.5 * math.sin(t + i), .9 * math.sin(t + i * 1.4), 0))
        hand = hand + (V((0, 0, 0)) if still else V((.8 * math.sin(t + i * 1.7), 1.0 * math.cos(t + i), .8 * math.sin(t + i))))
        hold, k = .25, _SIZE[shape]
        if 4 <= f < 12 and (f - 4) // 2 == i:
            e, h = (V(p, float) for p in _REACH[shape])
            if f % 2:                                                  # it strikes
                elbow, hand, hold = e - V((0, 7 * low, 0)), h - V((0, 5 * low, 0)), .0
            else:                                                      # it draws back
                elbow, hand, hold = lerp(elbow, V((14, 40, 12)) * (1.4 if still else 1, 1, 1), .8), lerp(hand, V((12, 44, -6)) * (1.6 if still else 1, 1.1, 1), .85), .5
        elif 12 <= f < 15:
            g = (.06, .4, .75)[f - 12]
            elbow, hand, k = lerp(root, elbow, g), lerp(root, hand, g) + V((.3, .4, -.3)), k * (.3 + .7 * g)
        elif f == 15 and low == 0:
            elbow, hand, hold = V((13, 30, -10)), V((6, 22, -25)), .7
        flip = V((s, 1, 1))
        if with_scythe and i == 0:
            hold = 1.0
        _limb(m, f'l{i}', shape, root * flip, elbow * flip, hand * flip, s, hold, k)
        if with_scythe and i == 0:
            m_way = unit(V((-.1, 1, -.25))) if not (f == 5) else unit(V((-1, .35, -.2)))
            scythe(m, 'y', tuple(hand * flip + V((0, 0, -2.4))), way=tuple(m_way), k=.95 if f < 12 or f == 15 else (.1, .4, .75)[f - 12], long=74, reach=32)


for _shape, _says in (('flesh', 'From Sequence 7: four black limbs of your own flesh and blood grow out of your back.'),
                      ('wolf', 'From Sequence 4: they are the legs of a wolf, four blocks to each side, and carry you.'),
                      ('arm', 'From Sequence 2: four arms in short black fur, their fists shut round weapons.')):
    def _grown(shape=_shape):
        return frames(f'nightmare limbs: {shape}', 16, lambda m, f: _limbs(m, shape, f))
    add(dreams, 'limbs_' + _shape, _grown, _says + ' Worn. ' + _limbs.__doc__)


@dreams
def limbs_scythe():
    """Sequence 0: the four arms, and one of them holds the night scythe. Worn. The same frames as the other limbs."""
    return frames('nightmare limbs with the scythe', 16, lambda m, f: _limbs(m, 'arm', f, True))


def _reach(shape):
    def build(m, f):
        t = f / 4 * TAU
        k = {'flesh': .17, 'wolf': .19, 'arm': .19}[shape]
        with m.turned(place((0, 0, 0), size=1)):
            _limb(m, 'l', shape, (0, 0, 0), (0, 3.4 + .2 * math.sin(t), -6.4), (0, .1 * math.cos(t), -16), 1, .3 if shape != 'arm' else .9, k * 1.5)
    return build


for _shape in ('flesh', 'wolf', 'arm'):
    add(dreams, 'limb_' + _shape, lambda shape=_shape: frames(f'one limb: {shape}', 4, _reach(shape)),
        f'One of the limbs ({_shape}) as a line, 1 block long to the front: from your back to whatever it holds or strikes, in any direction. Frames glide.')


@dreams
def limb_blow():
    """Where a limb strikes: four black claws rake across, crimson in their tracks. Frames 0 to 4 at the breast."""
    def build(m, f):
        t = f / 4
        for i in range(4):
            q = max(0, min(1, t * 1.4 - i * .08))
            x = (i - 1.5) * 3.4
            a, b = V((x + 4, 9, -1.4)), V((x - 4, -9, -1.4))
            k = math.sin(math.pi * min(1, .12 + q * .88))
            m.ray(f'a{i}', lerp(a, b, .45), lerp(a, b, min(1, .5 + q * .7)), 1.9 * k + .04, 'shadow', .5, parts=3)
            m.ray(f'b{i}', lerp(a, b, .45), lerp(a, b, max(0, .4 - q * .5)), 1.9 * k + .04, 'shadow', .5, parts=3)
            m.slab(f'c{i}', lerp(a, b, .15) + V((0, 0, .5)), lerp(a, b, .15 + .75 * q + .02) + V((0, 0, .5)), .7 * k + .04, .3, (0, 0, -1), 'crimson_light')
    return frames('claws of a nightmare', 5, build)


@dreams
def limb_torn():
    """One of your limbs is torn off: it lies there, twitches, and runs out into black water. Frames 0 to 7."""
    def build(m, f):
        t = f / 7
        k = 1 - .6 * ease(.5, 1, t)
        curl = 2.2 * math.sin(f * 2.1) * (1 - t)
        with m.turned(place((0, .9, 4), size=(k, k * (1 - .7 * ease(.5, 1, t)) + .02, k))):
            _limb(m, 'l', 'flesh', (0, .6, 6), (3, 2.4 + curl, -3), (-2, .8 + curl, -14), 1, .4 + .3 * math.sin(f * 1.7) * (1 - t), .9)
        m.flat('p', '@puddle', 14 + 20 * t, .1)
    return frames('a limb is torn off', 8, build)


# ------------------------------------------------------------------ Shape the Dream

@dreams
def chaser():
    """The Chase, and what follows somebody out of their dream: a tall crooked shadow with arms that are far too long, running. 3 blocks high, frames run in a ring."""
    def build(m, f):
        t = f / 6 * TAU
        s1, s2 = math.sin(t), math.cos(t)
        hip, chest = V((0, 24, 4)), V((0, 38 + s2, -4))
        head = V((1.5 * s1, 45 + s2, -10))
        m.limb('b', [hip, lerp(hip, chest, .5) + V((0, 1, 2)), chest], 3.0, 4.2, 'shadow', 8, n=4)
        m.limb('n', [chest, head - V((0, 1, 0))], 1.8, 1.4, 'shadow', 6, n=2)
        ball(m, 'h', tuple(head), 3.6, 'shadow', 9, 5, tall=1.3)
        for s in (-1, 1):
            m.stud(f'e{s}', tuple(head + V((s * 1.3, .8, -3.4))), .55, 'crimson_light')
            k = s1 * s
            knee = V((s * 3.4, 14 + 3 * max(0, k), -6 * k + 1))
            foot = V((s * 3.2, 1 + 7 * max(0, -s2 * s), -13 * k + 6 * max(0, -s2 * s)))
            m.limb(f'l{s}', [hip + V((s * 2, 0, 0)), knee], 2.4, 1.5, 'shadow', 7, n=2)
            m.limb(f'k{s}', [knee, foot], 1.6, .9, 'shadow', 7, n=2)
            m.fang(f'f{s}', tuple(foot), (0, -.12, -1), 6, 2.6, 'shadow', thick=.6)
            el = chest + V((s * 8, -11, 5 * k))
            ha = el + V((s * 1.5, -15 + 3 * k, -9 - 5 * k))
            m.limb(f'u{s}', [chest + V((s * 3.6, 1, 0)), el], 1.8, 1.2, 'shadow', 7, n=2)
            m.limb(f'a{s}', [el, ha], 1.3, .8, 'shadow', 7, n=2)
            for i in range(4):
                m.fang(f'c{s}{i}', tuple(ha), (s * (i - 1.5) * .28, -.8, -.7), 7.5, 1.1, 'nail')
        for i in range(8):
            y = 12 + 4.2 * i
            p = V((2.6 * math.sin(i * 2.1), y, 3.6 - y * .14))
            m.ray(f'r{i}', p, p + V((1.5 * math.sin(t + i), 1.5 - 1.5 * math.sin(t + i * 2), 10 + 3 * math.sin(t + i))), 3.4, 'shadow_thin', .5, (0, 1, 0), parts=3)
        m.slab('m', tuple(head + V((-1.6, -1.8, -3.3))), tuple(head + V((1.6, -1.6, -3.3))), .8, .5, (0, 0, -1), 'maw')
    return frames('something runs after them', 6, build)


@dreams
def the_fall():
    """The Fall: whoever dreams it falls: lines and rings of grey air rush up past them. Worn, frames glide without end."""
    def build(m, f):
        rnd = np.random.RandomState(7)
        for i in range(22):
            q = (f / 5 + rnd.rand()) % 1
            a, r = rnd.rand(), 8 + 7 * rnd.rand()
            y = -8 + 48 * q
            h = 9 * math.sin(math.pi * q) + .1
            m.slab(f'l{i}', polar(a, r, y - h / 2), polar(a, r, y + h / 2), .4, .3, polar(a, 1), 'mist_pale' if i % 3 else 'letter_dim')
        for i in range(3):
            q = (f / 5 + i / 3) % 1
            m.ring_of(f'r{i}', (0, -6 + 44 * q, 0), 11 + 2 * q, .5, .8 * math.sin(math.pi * q) + .05, 'mist', 20)
    return frames('a fall without a ground', 5, build)


@dreams
def confession():
    """Confession: pale lips in the air before a dreamer, that whisper what they hide: silver words run out of them. Frames glide."""
    def build(m, f):
        t = f / 6
        o = (.2, 1.0, .5, 1.2, .3, .8)[f]
        n = 10
        for e, y in ((1, 1), (-1, -1)):
            for i in range(n):
                a, b = i / n * 2 - 1, (i + 1) / n * 2 - 1
                bow = lambda u: (1 - u * u) * (1.5 if e > 0 else 1.9) - (.55 * math.exp(-(u / .16) ** 2) if e > 0 else 0)
                p, q = V((a * 5, 8 + e * (bow(a) * .55 + o * (1 - a * a)), 0)), V((b * 5, 8 + e * (bow(b) * .55 + o * (1 - b * b)), 0))
                m.slab(f'l{e}{i}', p, q, .35 + bow((a + b) / 2) * .75, 1.2, (0, 0, -1), 'lips', ext=.12)
        m.slab('i', (-4.2, 8, .5), (4.2, 8, .5), .3 + 1.7 * o, .3, (0, 0, -1), 'maw')
        for i in range(9):
            q = ((i + 6 * t) / 9) % 1
            k = math.sin(math.pi * q)
            m.words(f'w{i}', 'ISHALLTELL'[i], (-1 + 9 * q * (1 if i % 2 else -1), 8.4 + 5 * q * math.sin(i * 1.3), -2 - 8 * q), 1.9 * k + .1, 'letter', .3)
    return frames('a confession', 6, build)


@dreams
def home():
    """Home: a very small house with a lit window over a sleeper, smoke out of its chimney. Frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        m.brick('w', (-4, 1, -3), (4, 6, 3), 'wood')
        for i in range(4):
            w = 5.2 - i * 1.3
            m.brick(f'r{i}', (-w, 6 + i * 1.15, -3.8), (w, 7.25 + i * 1.15, 3.8), 'roof')
        m.brick('c', (1.8, 8, .4), (3.2, 12, 1.8), 'bricks')
        m.brick('d', (-3.0, 1, -3.15), (-1.2, 4.2, -2.9), 'wood_dark')
        m.brick('l', (.6, 2.6, -3.15), (2.6, 4.6, -2.9), 'lamp')
        m.slab('x', (1.6, 2.5, -3.2), (1.6, 4.7, -3.2), .25, .15, (0, 0, -1), 'wood_dark')
        m.slab('y', (.5, 3.6, -3.2), (2.7, 3.6, -3.2), .25, .15, (0, 0, -1), 'wood_dark')
        for i in range(3):
            q = (f / 4 + i) / 3
            m.stud(f's{i}', (2.5 + math.sin(t + i) * .5 + q, 12.4 + 5.5 * q, 1.1), .5 + .9 * math.sin(math.pi * q), 'mist_pale')
        m.panel('g', (0, 5, .6), (0, 1, 0), (0, 0, -1), 24, 20, '@lamp_glow', '@lamp_glow')
    return frames('home', 4, build)


@dreams
def old_friend():
    """An Old Friend: a smiling face held up on a stick before a hollow one. Over somebody who trusts you, frames sway."""
    def build(m, f):
        a = 9 * math.sin(f / 4 * TAU)
        m.panel('b', (0, 8, 1.4), (0, 1, 0), (0, 0, -1), 9, 12, '@mask_hollow', '@mask_hollow', .4, 'shadow')
        with m.turned(place((3.0, 0, -1.2), z=a, y=8 * math.sin(f / 4 * TAU + 1))):
            m.limb('s', [(0, -3, 0), (0, 5, 0)], .4, .4, 'wood_dark', 5, n=1)
            m.face('f', (-2.4, 8.4, 0), 7.6, 9.8, 'skin_pale', 'closed', 'smile', deep=2.4)
    return frames('somebody they trust', 4, build)


@dreams
def lantern_moon():
    """Sleepwalk: the small moon that goes ahead of a sleepwalker, where you look. Frames bob."""
    def build(m, f):
        t = f / 4 * TAU
        y = 6 + .8 * math.sin(t)
        ball(m, 'm', (0, y, 0), 2.6, '@moon_skin', 9, 5)
        m.panel('g', (0, y, .4), (0, 1, 0), (0, 0, -1), 17, 17, '@soft_glow', '@soft_glow')
        m.ring_of('r', (0, y, 0), 4.4, .35, .5, 'letter', 18, (.3 * math.sin(t), 1, .3 * math.cos(t)))
        m.flat('f', '@footprint_wet', 7, .1)
    return frames('a moon to follow', 4, build)


@dreams
def own_death():
    """Their Own Death: somebody sees themselves fall: a grey likeness steps out of them, sinks on its knees and lies down. As big as a person, frames 0 to 8."""
    def build(m, f):
        t = f / 8
        fall, knees = ease(.45, .95, t), ease(.1, .5, t)
        j = pose('hangs', knee_l=(2, lerp(6.4, 1.4, knees), lerp(0, -1.5, knees)), knee_r=(-2, lerp(6.4, 1.4, knees), lerp(0, -1.5, knees)),
                 foot_l=(2, 1.2, lerp(.6, 6, knees)), foot_r=(-2, 1.2, lerp(.6, 6, knees)))
        for q in j:                                                    # the upper body sinks with it
            if not q.startswith(('knee', 'foot')):
                j[q] = j[q] - V((0, 5.4 * knees, 0))
        with m.turned(place((0, 0, -5 - 5 * knees), x=-82 * fall, about=(0, 0, 0))):
            m.doll('d', j, 'soul_dim', 'soul_dark', None, 1.0, segs=6)
        m.stud('s', (0, 18 - 5 * knees + 26 * ease(.6, 1, t), -6), 1.2 * (1 - .9 * ease(.8, 1, t)), 'soul_core')
    return frames('their own death', 9, build)


@dreams
def no_morning():
    """No Morning: a sun that can't come up: black hair and a crimson thread hold it down behind the edge of the world. Over a sleeper, frames strain."""
    def build(m, f):
        t = f / 4 * TAU
        lift = .7 * math.sin(t)
        for i in range(7):
            v = (i + .5) / 7
            w = 6.4 * math.sqrt(1 - v * v)
            m.slab(f's{i}', (-w, 3 + lift + 6.4 * v, 0), (w, 3 + lift + 6.4 * v, 0), .95, .6, (0, 0, -1), 'dusk')
        m.slab('h', (-10, 2.6, -.3), (10, 2.6, -.3), 1.1, 1.0, (0, 0, -1), 'shadow')
        for i in range(5):
            a = (i / 4 - .5) * 2
            pts = through([(a * 9, 2.4, -1), (a * 7, 7 + lift, -1.1), (a * 2.4, 9.8 + lift - abs(a), -1), (-a * 1.5, 6 + lift, -1), (-a * 5, 2.4, -1)], 7)
            m.tube(f't{i}', pts, .42, 'hair' if i % 2 == 0 else 'crimson_glow', 5, ends=False)
    return frames('a night without a morning', 4, build)


# ------------------------------------------------------------------ Walk in Dreams

@dreams
def soul_walker():
    """Your soul on its way through dreams, as only you and other Nightmares see it: a pale swimmer, its veil behind it, looking to the front. Frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        with m.turned(place((0, 8, 4), x=-58)):
            j = pose('floats', hand_l=(7.5 + math.sin(t), 22, -7), elbow_l=(7.4, 21, -2.5), hand_r=(-7.5 - math.sin(t), 22, -7), elbow_r=(-7.4, 21, -2.5), head=(0, 27.6, -2.4))
            ghost(m, 'g', j, 'soul_dim', 'soul_core', 'soul_faint', 1.0, 1.15, .5 * math.sin(t), 11, hood='veil')
    return frames('a soul on its way', 4, build)


@dreams
def soul_cord():
    """The silver cord from your soul to your body, 1 block long to the front. Frames glide."""
    def build(m, f):
        t = f / 4
        for i in range(8):
            z0, z1 = -2 * i, -2 * (i + 1)
            y = lambda z: .5 * math.sin(z / 16 * TAU + t * TAU)
            m.slab(f'c{i}', (0, y(z1), z1), (0, y(z0), z0), .32, .32, (0, 1, 0), 'letter', ext=.1)
            m.stud(f's{i}', (0, y(z0), z0), .5 if (i - f * 2) % 8 == 0 else .3, 'soul_core')
    return frames('a silver cord', 4, build)


@dreams
def body_left():
    """The body of one who walks in dreams: a ring of low mist and a sleeping moon on the ground round it, 2.5 blocks wide. Frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        for i in range(18):
            a = i / 18
            p = polar(a, 1) * (15, 0, 21)
            h = 3.4 + 1.2 * math.sin(t + i * 1.9)
            m.panel(f'm{i}', p + V((0, h / 2, 0)), unit(V((0, 1, 0)) + polar(a, .35)), polar(a, 1), 7.6, h, 'mist', 'mist')
        m.flat('g', '@soft_glow', 46, .1)
        for i in range(5):
            q = (f / 4 + i) / 5
            m.stud(f's{i}', tuple(polar(.1 + i * .37, 8, 3 + 13 * q)), .6 * math.sin(math.pi * q) + .04, 'soul_core')
    return frames('a body without its soul', 4, build)


# ------------------------------------------------------------------ Nightmare World

@dreams
@looks('gs')
def wrong_sun():
    """The Nightmare World looks like the world, only the light is wrong: a black sun with a thin pale rim, light that runs into it. 7 blocks wide, frames glide."""
    def build(m, f):
        t = f / 4
        ball(m, 'b', (0, 0, 0), 34, 'void', 18, 9)
        m.panel('g', (0, 0, 1), (0, 1, 0), (0, 0, -1), 128, 128, '@grey_light', '@grey_light')
        for i in range(24):
            a = i / 24 * TAU
            d = V((math.cos(a), math.sin(a), 0))
            q = (i * .37 + t) % 1
            m.ray(f'r{i}', d * (62 - 24 * q), d * (74 - 10 * q), 2.6 * math.sin(math.pi * q) + .06, 'mist_pale', .8, parts=2)
        m.loop('l', (0, 0, -1), 35.4, 1.1, 'letter', (0, 0, -1), 1.4, 36)
    return frames('a sun that is wrong', 4, build)


@dreams
def world_folds():
    """Everybody falls into the great dream: the ground round you lifts like a sheet, grey, and closes overhead. 5 blocks wide, the game plays it larger. Frames 0 to 8."""
    def build(m, f):
        t = f / 8
        n = 20
        for q in range(4):
            for i in range(n):
                a = (i + .5) / n
                e0, e1 = q / 4, (q + 1) / 4                            # how far up the bowl
                ang0, ang1 = e0 * math.pi * .5 * (.05 + 1.0 * t), e1 * math.pi * .5 * (.05 + 1.0 * t)
                r = 40
                at = lambda g, e: (r * (1 - e) + r * e * math.cos(g), r * math.sin(g))
                (r0, y0), (r1, y1) = at(ang0, .6 + .4 * t), at(ang1, .6 + .4 * t)
                p, u = polar(a, (r0 + r1) / 2, (y0 + y1) / 2), polar(a, r1 - r0 - .01, y1 - y0 + .01)
                w = TAU * max(r0, r1) / n * 1.05
                h = float(np.linalg.norm(u)) + .3
                normal = unit(np.cross(u, polar(a + .25, 1)))
                m.panel(f'p{q}{i}', p, unit(u), normal, w, h, 'mist_thick', 'mist')
                if i % 2 == 0:
                    m.slab(f'l{q}{i}', polar(i / n, r0, y0), polar(i / n, r1 - .01, y1 + .01), .5, .5, unit(normal), 'mist_pale')
    return frames('the world folds', 9, build)


@dreams
def nightmare_edge():
    """Where the great dream ends: a wall of grey cloth that hangs from nothing, 1 block wide and 4 high, front inward. Frames wave."""
    def build(m, f):
        t = f / 4 * TAU
        for i in range(4):
            x = -6 + i * 4
            z = 1.0 * math.sin(t + i * 1.6)
            m.panel(f'c{i}', (x, 32, z), (0, 1, 0), unit(V((.35 * math.cos(t + i * 1.6), 0, -1))), 4.3, 64, ('@night_wall', i / 4, 0, (i + 1) / 4, 1), ('@night_wall', (i + 1) / 4, 0, i / 4, 1))
            m.slab(f'l{i}', (x - 1.9, .4, z - .3), (x - 1.9, 40 + 9 * math.sin(i * 2 + t), z - .3), .25, .25, (0, 0, -1), 'mist_pale')
    return frames('the edge of the dream', 4, build)


@dreams
def unreal_door():
    """The price of dreams: something that isn't there. A door that stands by itself and opens a hand's breadth. Frames 0 to 5, then it is gone."""
    def build(m, f):
        t = f / 5
        k = math.sin(math.pi * min(1, .15 + t * .85))
        m.brick('l', (-9.5, 0, -1.5), (-7.6, 33, 1.5), 'wood_grey')
        m.brick('r', (7.6, 0, -1.5), (9.5, 33, 1.5), 'wood_grey')
        m.brick('t', (-9.5, 32, -1.5), (9.5, 34.4, 1.5), 'wood_grey')
        m.panel('v', (0, 16, 1.0), (0, 1, 0), (0, 0, -1), 15.2, 32, 'void', 'void')
        with m.turned(place((-7.6, 0, 0), y=-34 * k)):
            m.panel('d', (7.6, 16, -.4), (0, 1, 0), (0, 0, -1), 15.2, 32, '@door_monastery', '@door_monastery', 1.2, 'wood_dark')
            m.stud('k', (13.4, 15, -1.4), .7, 'brass')
        for i in range(4):
            m.fang(f'f{i}', (5.6, 13 + i * 2.1, .4), (1, -.1, -1.2 * k), 4.2 * k + .1, 1.0, 'skin_dead', parts=2)
    return frames('a door that is not there', 6, build)
