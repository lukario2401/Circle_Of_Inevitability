"""Shelf 'lies': key 2, Fooling. The Smile and its bill, the image that laughs, everything somebody can paint into the world, what is hidden, Reveal, false thoughts,
and time, history and fate when they fall for it."""
import math

import numpy as np

import textures  # noqa: F401
from common import (CONFETTI, card, confetti, drape, eye, fire, fool_eye, lamp, outline_of_lie, rays, rising, scatter, shards, sheet, small_eye, smoke, twisted)
from creature_kit import beast_leg, body, tail, tufts, wolf_head
from kit import LOOKS, TAU, Thing, V, add, ball, ease, frames, front_to, lathe, lerp, lid, looks, place, polar, pose, shelf, states, through, unit  # noqa: F401

lies = shelf('lies')


# ------------------------------------------------------------------ the Smile

@lies
@looks('d')
def smile():
    """The Smile, worn over the mouth of somebody 32 high: red lips, all of its teeth, a little too wide. Frames: it opens and shuts a hair's breadth."""
    def build(m, f):
        k = 1 + .05 * math.sin(f / 6 * TAU)
        n = 8
        for i in range(n):                                             # bent round the face
            u0, u1 = i / n * 2 - 1, (i + 1) / n * 2 - 1
            p = lambda u: V((-u * 4.6, 26.4 + .5 * u * u, -4.5 + 1.5 * u * u))
            a, b = p(u0), p(u1)
            d = unit(b - a)
            m.panel(f's{i}', (a + b) / 2, (0, 1, 0), np.cross(d, (0, 1, 0)), np.linalg.norm(b - a) * 1.02, 4.1 * k, ('@smile', (u0 + 1) / 2, 0, (u1 + 1) / 2, 1))
    return frames('a smile that somebody does not mean', 6, build)


@lies
@looks('g')
def smile_shines():
    """Nothing hurts until the show is over: a circle of small lamps, as round the mirror of a dressing room, turns round the one who smiles. Worn. Frames glide."""
    def build(m, f):
        t = f / 6
        for y, r in ((2, 13), (32, 11)):
            m.ring_of(f'r{y}', (0, y, 0), r, .7, .7, 'gold_dark', 24)
        for i in range(14):
            for q, (y, r) in enumerate(((2, 13), (32, 11))):
                on = .55 + .45 * math.cos((i / 2 + t + q / 2) * TAU)
                m.stud(f'l{q}{i}', tuple(polar(i / 14 + (t / 14 if q else -t / 14), r + .4, y)), 1.1 + .25 * on, 'lamp')
    return frames('the show is on', 6, build)


@lies
@looks('g')
def smile_blow():
    """A blow meets the Smile and does nothing: where it landed a small red smile opens and laughs. Frames 0 to 6. The front looks at the striker."""
    def build(m, f):
        t = f / 6
        k = (.4 + 1.1 * ease(0, .5, t)) * (1.05 - ease(.6, 1, t))
        for i, (h0, h1, w, l) in enumerate(((.42, .98, 1.5, 'red_light'), (.3, .5, .8, 'white_light'))):
            pts = [V((math.cos(a) * 7, -math.sin(a) * 7 * h1 + 3, -.4 * i)) * k for a in np.linspace(.12, math.pi - .12, 11)]
            m.arch(f's{i}', pts, w * k * (1 + .3 * i), .6 * k, l)
        for s in (-1, 1):
            m.arch(f'e{s}', [V((s * 3.4 + math.cos(a) * 1.8, 5.4 + math.sin(a) * 1.6, 0)) * k for a in np.linspace(.2, math.pi - .2, 6)], .9 * k, .5 * k, 'red_light')
        confetti(m, 'c', 10, (0, 0, 0), 2, 12, t, 2, (.4, .7), 5)
    return frames('a blow that did nothing', 7, build)


@lies
def smile_bill():
    """The bill that waits behind the Smile: a strip of paper that hangs out of the air and grows with every blow. Frame n: n tenths of your health (0 to 10). Beside whoever smiles, 1 block out."""
    def build(m, f):
        n = 1 + f
        m.stud('p', (0, 30, 0), .8, 'brass')
        for i in range(n):
            y = 29.4 - i * 2.7
            z = .35 * math.sin(i * 1.3)
            m.panel(f's{i}', (0, y - 1.35, z), unit(V((0, 1, .12 * math.cos(i * 1.3)))), (0, .1, -1), 5.6, 2.75, ('@bill', 0, (.05 + i * .13) % .7, 1, (.05 + i * .13) % .7 + .13), 'paper_shade', .14, 'paper_edge')
        y = 29.4 - n * 2.7
        m.panel('e', (0, y - 1.2, 0), (0, 1, 0), (0, 0, -1), 5.6, 2.8, ('@bill', 0, .8, 1, 1), 'paper_shade', .14, 'paper_edge')
        if f >= 7:
            m.words('w', '!', (0, y - 4.6, -.4), 2.6, 'red_light', .6)
    return states('the bill for a smile', 11, build)


@lies
def bill_falls():
    """The show is over and the bill comes: the strip drops on the one who smiled, red lines cut through the air. Frames 0 to 8, the blow at frame 4. Worn."""
    def build(m, f):
        t = f / 8
        q = ease(.05, .5, t)
        for i in range(7):
            a = i / 7
            y = lerp(52 - i, 30 - i * 4, q) - 6 * ease(.5, 1, t)
            sheet(m, f's{i}', tuple(polar(a + .3 * q, 5.4, y)), unit(V((.2 * math.sin(i), 1, .1))), polar(a + .3 * q, 1), 5 * (1.05 - ease(.7, 1, t)), 9 * (1.05 - ease(.7, 1, t)), '@bill', 'paper_shade', .8, 2, .14)
        o = math.exp(-((f - 4.4) / 1.2) ** 2) + .02
        for i in range(8):
            a = i / 8 + .06
            m.ray(f'r{i}', polar(a, 18, 18 + 9 * math.sin(i * 2)), polar(a, 3, 16), 2.0 * o, 'red_light', .5 * o + .03, (0, 1, .1), parts=2)
    return frames('the bill has come', 9, build)


# ------------------------------------------------------------------ the image that laughs

@lies
def image():
    """The image that a somersault leaves behind, for whoever has no skin of their own to show: a clown in a gray coat, bent with laughter. The real one is drawn with the player's face; this is the shape of it. 2 blocks high. Frames laugh."""
    def build(m, f):
        s = abs(math.sin(f / 6 * TAU))
        j = pose('stands', chest=(0, 20.6, -1.4 - s), neck=(0, 23.4, -2.4 - 1.4 * s), head=(0, 27.2, -3.4 - 1.8 * s), shoulder_l=(4.6, 22.4, -1.6), shoulder_r=(-4.6, 22.4, -1.6), elbow_l=(6.6, 17, -2.6), hand_l=(2.4, 14.6, -5.4 - s),
                 elbow_r=(-7.4, 19.4, -4.4), hand_r=(-9.4, 22 + 1.4 * s, -10), foot_l=(3.2, .9, .4), knee_l=(3.0, 6.3, -1.0), foot_r=(-2.8, .9, .6))
        m.doll('d', j, 'cloak', 'suit', 'greasepaint', coat='cloak', hat=None)
        h = j['head']
        m.panel('f', h + V((0, 0, -3.45)), unit(V((0, 1, -.12))), (0, -.12, -1), 6.6, 7.4, '@clown')
        for i, l in enumerate(('red', 'yellow')):
            q = 1 - 2 * i
            m.limb(f'c{i}', [h + V((q * 1, 3.4, 0)), h + V((q * 3.6, 6.4, .8)), h + V((q * 6.2, 4.6 + s, 1.2))], 2.2, .5, l, 6, n=3)
            m.stud(f'b{i}', tuple(h + V((q * 6.4, 3.8 + s, 1.2))), .8, 'gold')
        m.ring_of('k', tuple(j['neck'] + V((0, .3, 0))), 3.4, .8, 2.0, 'paper', 12)
    return frames('an image that laughs', 6, build)


@lies
@looks('g')
def laugh():
    """What one sees of the laughter: ha, ha, ha, in yellow letters that hop out over a head and thin away. Frames 0 to 9, then again."""
    def build(m, f):
        t = f / 10
        for i in range(3):
            q = (t + i / 3) % 1
            k = math.sin(math.pi * q) ** .7
            with m.turned(place((lerp(2, 13, q) * (1 if i % 2 else -1), 4 + 11 * q + 2 * abs(math.sin(q * 9)), 0), z=(14 if i % 2 else -14))):
                m.words(f'w{i}', 'HA', (0, 0, 0), 4.6 * k + .1, 'yellow_light', .7 * k + .05)
    return states('ha, ha, ha', 10, build)


@lies
def image_bursts():
    """Somebody strikes the image, and it bursts: it was confetti. The outline of a person flashes yellow, the coloured paper goes into their eyes. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        rnd = np.random.RandomState(6)
        for i in range(52):
            y = rnd.rand() * 32
            half = 4 if y > 24 else (7.5 if y > 12 else 4)
            p0 = V(((rnd.rand() * 2 - 1) * half, y, (rnd.rand() - .5) * 4))
            d = unit(V((p0[0] * .6, (y - 14) * .3, p0[2] - 1.2)) + (rnd.rand(3) - .5) * 5)
            q = ease(0, 1, t) ** .7
            p = p0 + d * 20 * q - V((0, 14 * t * t, 0))
            a = rnd.rand() * TAU + t * 3
            w = V((math.cos(a), .4 * math.sin(a * 1.3), math.sin(a)))
            s = (.7 + .7 * rnd.rand()) * (1.06 - ease(.8, 1, t))
            m.slab(f'c{i}', p + w * s, p - w * s, s * 1.5, .1, unit(np.cross(w, (.1, 1, .2))), CONFETTI[i % 6])
        w = math.exp(-(t / .22) ** 2)
        rays(m, 'r', (0, 17, 0), 12, 4 + 9 * t, 9 + 18 * t, 1.6 * w + .03, 'yellow_light', seed=2)
    return frames('it was confetti', 10, build)


@lies
@looks('gs')
def somersault():
    """A somersault: the way you turned over in the air, as a wheel of thin coloured lines beside the body. Worn, seen from the side. Frames turn once round, 0 to 7."""
    def build(m, f):
        t = f / 8
        for i, l in enumerate(('red', 'yellow', 'paper', 'conf_teal')):
            r = 15 - i * 2.4
            n = 14
            for q in range(n):
                a, b = (t - q / n * .55) * TAU, (t - (q + 1) / n * .55) * TAU
                p = lambda v: V(((i - 1.5) * 2.4, 16 + math.cos(v) * r, -math.sin(v) * r))
                w = 1.5 * (1 - q / n) + .05
                m.slab(f's{i}{q}', p(a), p(b), w, .4 * (1 - q / n) + .04, unit(p(a) - V((0, 16, 0))), l, ext=.1)
    return states('a somersault', 8, build)


# ------------------------------------------------------------------ painting something into the world

def _brush(m, name, tip, way, k=1.0, wet='red'):
    way = unit(way)
    tip = V(tip, float)
    m.ray(name + 'h', tip + way * 4.6 * k, tip, 2.3 * k, wet, 1.6 * k, (0, .2, -1), parts=3)
    m.limb(name + 'b', [tip + way * 4.2 * k, tip + way * 7 * k], 1.1 * k, .8 * k, 'leather', 7, n=1)
    m.ring_of(name + 'r', tuple(tip + way * 7.2 * k), .95 * k, 1.6 * k, .3 * k, 'brass', 7, tuple(way))
    m.limb(name + 's', [tip + way * 7.6 * k, tip + way * 20 * k], .65 * k, .35 * k, 'wood_pale', 6, n=2)


@lies
@looks('gs')
def paint_comes():
    """Something is painted into the world: a brush runs up and down and leaves broad strokes of all colours, 3 blocks wide and high, and behind them the thing is there. Frames 0 to 9; it stands at frame 6."""
    def build(m, f):
        t = f / 9
        q = ease(0, .75, t)
        cols = ('conf_teal', 'conf_yellow', 'conf_red', 'conf_white', 'conf_violet', 'conf_teal', 'conf_yellow')
        n = 7
        for i in range(n):
            on = max(0, min(1, q * n - i))
            x = 21 - i * 7
            y0, y1 = (2, 46) if i % 2 == 0 else (46, 2)
            thin = 1.06 - ease(.35, 1, t - i * .04)
            for s in range(3):
                a = min(on, s / 3 + .001) if on * 3 > s else on
                b = min(on, (s + 1) / 3) if on * 3 > s else on + .01
                a, b = (s / 3, max(s / 3 + .02, min(on, (s + 1) / 3))) if on * 3 > s else (0, .02)
                w = (6.6 if on * 3 > s else .05) * thin
                m.slab(f's{i}{s}', (x + math.sin(s * 2 + i) * .8, lerp(y0, y1, a), .4 * math.sin(i)), (x + math.sin(s * 2 + 1 + i) * .8, lerp(y0, y1, b), .4 * math.sin(i)), max(.04, w), .3 * thin + .02, (0, 0, -1), cols[i])
        i = min(n - 1, int(q * n))
        on = q * n - i if q < 1 else 1
        y0, y1 = (2, 46) if i % 2 == 0 else (46, 2)
        _brush(m, 'b', (21 - i * 7, lerp(y0, y1, on), -1.4), (-.35, .8, -.5), 1.1 * (1.2 - ease(.75, 1, t)), 'conf_red')
    return frames('something is painted into the world', 10, build)


@lies
def brush():
    """The brush itself, for a hand: its tip to the front, wet with old yellow. 1.2 blocks long."""
    m = Thing('a brush')
    _brush(m, 'b', (0, 0, -9), (0, 0, 1), 1.0, 'yellow')
    return m


@lies
def paint_runs():
    """A Lie that nobody believed runs away like wet paint: drops of all its colours, 2 blocks wide. Frames 0 to 8."""
    def build(m, f):
        t = f / 8
        for i in range(17):
            x = (i - 8) * 1.95
            y0 = 32 - 34 * t - 5 * math.sin(i * 1.7)
            long = 7 + 5 * math.sin(i * 2.3 + 1)
            z = 1.06 - ease(.7, 1, t)
            m.slab(f'a{i}', (x, max(.6, y0 + long), 0), (x, max(.3, y0), 0), 1.7 * z, .5 * z, (0, 0, -1), CONFETTI[i % 6])
            m.stud(f'd{i}', (x, max(.3, y0 - .4), 0), 1.1 * z, CONFETTI[i % 6])
        for i in range(9):
            m.disc(f'p{i}', ((i - 4) * 3.8, .1 + .02 * i, 1.5 * math.sin(i * 2)), 2.6 * ease(.2, .8, t) * (1.05 - ease(.9, 1, t) * .5) + .06, CONFETTI[(i * 2) % 6], (0, 1, 0), 8)
    return frames('wet paint runs away', 9, build)


@lies
def paint_fire():
    """The painted Fire, 2 blocks wide: flames with the strokes of a brush in them, their outlines dark. While it is a Lie. Frames flicker; from about 3 blocks nobody sees the difference."""
    def build(m, f):
        t = f / 6
        for i in range(13):
            a, r = i * .618, 13 * math.sqrt((i + .5) / 13)
            p = polar(a, r)
            h = (17 - .7 * r) * (.8 + .3 * math.sin(i * 1.9)) * (1 + .13 * math.sin((t + i * .37) * TAU))
            lean = V((1.6 * math.sin((t + i * .21) * TAU), 0, 1.2 * math.cos((t + i * .3) * TAU)))
            n = unit(V((math.sin(i * 2.4), 0, -math.cos(i * 2.4))))
            m.ray(f'o{i}', p, p + lean + V((0, h * 1.1, 0)), 7.0, 'ember', .3, n, parts=3)
            m.ray(f'm{i}', p - n * -.24, p + lean * .8 + V((0, h * .86, 0)) - n * -.24, 5.2, 'flame', .5, n, parts=3)
            m.ray(f'c{i}', p - n * -.4, p + lean * .5 + V((0, h * .5, 0)) - n * -.4, 2.8, 'flame_core', .7, n, parts=2)
        for i in range(8):
            q = (t + i / 8) % 1
            m.stud(f's{i}', tuple(polar(i * .381, 9, 8 + 20 * q)), .7 * (1 - q) + .05, 'ember')
    return frames('a painted fire', 6, build)


@lies
def fire_burns():
    """The same once somebody believes it: it leaps at them. Flames that wind round a body, worn by whoever fell for it. Frames burn."""
    def build(m, f):
        t = f / 6
        for i in range(12):
            a = i / 12 + .02 * math.sin(t * TAU)
            y = 2 + (i * 7) % 22
            fire(m, f'f{i}', tuple(polar(a, 6.5 if y < 12 else 8, y)), 2.2, 9 + 2 * (i % 3), t + i * .27, 3, i, core=i % 2 == 0)
        m.ring_of('g', (0, .5, 0), 10 + .4 * math.sin(t * TAU), .4, 1.2, 'ember', 20)
    return frames('the painted fire burns', 6, build)


@lies
def paint_pit():
    """The painted Pit, 3 blocks wide: an edge of broken ground, walls that go down into the dark. While it is a Lie: enemies stop at its edge."""
    m = Thing('a painted pit')
    m.flat('d', '@pit_down', 46, .1)
    rnd = np.random.RandomState(4)
    for i in range(22):
        a = i / 22
        r = 22.6 + 1.6 * math.sin(i * 2.7)
        s = 2.2 + 2.2 * rnd.rand()
        ball(m, f'r{i}', tuple(polar(a, r, .3)), s, 'stone_dark' if i % 3 else 'earth', 6, 3, .25, i, tall=.5)
    for i in range(10):
        p = polar(i / 10 + .03, 25)
        m.crack(f'c{i}', [p + V((0, .14, 0)), polar(i / 10 + .045, 29, .14), polar(i / 10 + .02, 32 + 2 * (i % 2), .14)], 1.2, 'void', .1, (0, 1, 0))
    return m


@lies
def pit_falls():
    """It is true: the edge breaks away under them. Slabs that tip in all round, dust goes up. Frames 0 to 8, over paint_pit."""
    def build(m, f):
        t = f / 8
        for i in range(10):
            a = i / 10
            q = ease(i * .03, .7 + i * .03, t)
            d = polar(a, 1)
            p = d * (21 - 6 * q) - V((0, 14 * q * q, 0)) + V((0, .8, 0))
            tip = 1.3 * q
            u = V((d[0] * math.cos(tip), math.sin(tip), d[2] * math.cos(tip)))
            z = 1.05 - ease(.8, 1, t)
            m.slab(f's{i}', p + u * 4 * z, p - u * 4 * z, 9 * z, 2 * z, np.cross(u, (d[2], 0, -d[0])), 'stone_dark' if i % 2 else 'earth')
            ball(m, f'd{i}', tuple(polar(a + .05, 21 + 6 * t, 1 + 9 * t)), 2.8 * math.sin(math.pi * min(1, .1 + t * .9)) + .06, 'smoke_pale', 6, 4)
    return frames('the edge breaks away', 9, build)


@lies
def paint_wall():
    """The painted Wall, 5 blocks wide and 3 high: gray blocks, moss in the joints, its ends unfinished as if the brush had run dry. While it is a Lie. The front looks at the enemy."""
    m = Thing('a painted wall')
    rnd = np.random.RandomState(5)
    row = 0
    for y in range(0, 48, 8):
        x = -40 + (8 if row % 2 else 0) * 1.0 - 4 * rnd.rand()
        q = 0
        while x < 40:
            w = 11 + 6 * rnd.rand()
            x1 = min(40 + 3 * rnd.rand(), x + w)
            dz = (rnd.rand() - .5) * 1.0
            m.brick(f'b{row}_{q}', (x + .2, y + .2, -3 + dz), (x1 - .2, y + 7.9, 3 + dz), ('stone', 'stone_pale', 'stone', 'stone_dark')[rnd.randint(4)])
            x, q = x1, q + 1
        row += 1
    m.brick('m', (-38, 0, -2.4), (38, 47.6, 2.4), 'stone_dark')
    for i in range(15):
        y = 8 * (i * 5 % 6) + .4
        m.slab(f'g{i}', (-37 + i * 5, y, -3.5), (-33.4 + i * 5 + 2 * rnd.rand(), y, -3.5), 1.3, .5, (0, 0, -1), 'leaf')
        m.stud(f'h{i}', (-35 + i * 5, y - .8, -3.5), .7, 'leaf')
    for s in (-1, 1):
        for i in range(8):
            y = 3 + i * 5.7
            m.ray(f'e{s}{i}', (s * 38, y, 0), (s * (44 + 4 * rnd.rand()), y + 1.5, 0), 5.0, 'stone' if i % 2 else 'stone_pale', 3.4, parts=2)
    return m


@lies
@looks('g')
def wall_stops():
    """It is true: what runs into the painted wall, or is shot at it, stops there. A red line runs outward from the place, dust and splinters come off. Frames 0 to 7. The front looks at the enemy."""
    def build(m, f):
        t = f / 7
        for i in range(2):
            m.loop(f'r{i}', (0, 0, -.6), 2 + (13 + 5 * i) * ease(0, 1, t), 1.1 * (1.05 - t), 'believed' if i == 0 else 'lie', deep=.4, segs=20)
        shards(m, 's', 14, (0, 0, -1), 1, 11, ('stone', 'stone_pale', 'stone_dark'), t, (.5, 1.4), 5, .5, -6)
        for i in range(7):
            a = i / 7 * TAU
            d = V((math.sin(a), math.cos(a), 0))
            m.crack(f'c{i}', [d * .5, d * (3 + 3 * t) + V((.6, .4, 0)), d * (5 + 8 * t)], 1.2 * (1.1 - t), 'void', .3)
    return frames('the painted wall holds', 8, build)


BEAST = dict(fur='fur_dark', skin='leather', nail='bone_dark', tooth='tooth', gum='flesh', maw='void', tongue='flesh', tufts=())


def _beast(m, t, jaw=14.0, rear=0.0, lunge=0.0, swing=0.0):
    """The painted Beast, a little larger than a Ravager: bull's shoulders, a boar's tusks, the horns of nothing that ever lived."""
    s = math.sin(t * TAU)
    z = -lunge
    spine = [(0, 22, 18 + z * .2, 5.2, 5.6), (0, 24 + rear * .2, 10 + z * .4, 7.6, 7.4), (0, 27 + rear * .6 + .4 * s, z * .7, 9.4, 9.4), (0, 29 + rear + .4 * s, -9 + z, 10.6, 10.8), (0, 27 + rear, -16 + z, 8.0, 8.4)]
    body(m, 'b', spine, 'fur_dark', 10)
    for i in range(22):                                                # a crest of brush strokes along its back
        q = i / 21
        k = min(3, int(q * 4))
        u = q * 4 - k
        p = V([lerp(spine[k][v], spine[k + 1][v], u) for v in range(5)])
        m.ray(f'c{i}', (0, p[1] + p[4] * .85, p[2]), (1.4 * math.sin(i * 2), p[1] + p[4] + 7 * math.sin(math.pi * (.15 + q * .75)), p[2] + 5), 3.4, 'fur_dark' if i % 3 else 'red_dark', .6, (1, 0, .1 * math.sin(i)), parts=2)
    for q, (x, z0) in enumerate(((8, -9), (6.5, 13))):
        for e in (-1, 1):
            step = 2.2 * math.sin((t + (.5 if e > 0 else 0) + q * .25) * TAU) if not lunge else 0
            beast_leg(m, f'l{q}{e}', (e * x, 24 + (rear if q == 0 else 0), z0 + z * (.8 if q == 0 else .3)), (e * (x + 1), 0 + (rear * 1.1 if q == 0 and e == swing else 0), z0 - 3 + step + z * (1.1 if q == 0 else .2) - (9 if q == 0 and e == swing else 0)), 1.35, BEAST, fore=q == 0, r=1.5)
    c = V((0, 27 + rear + .5 * s, -24 + z))
    ball(m, 'h', tuple(c), 7.0, 'fur_dark', 9, 6)
    m.limb('n', [c + V((0, -.5, -3)), c + V((0, -1.6, -11))], 5.0, 3.8, 'fur_dark', 8, n=2)
    j = math.radians(jaw)
    e_ = c + V((0, -4 - math.sin(j) * 9, -2 - math.cos(j) * 8))
    m.limb('j', [c + V((0, -3.6, -1)), e_], 4.2, 2.6, 'fur_dark', 7, n=2)
    m.slab('g', c + V((0, -3.4, -2)), (c + V((0, -4.6, -11)) + e_) / 2, 5.5, 1.0, (0, 1, 0), 'flesh')
    m.stud('o', tuple(c + V((0, .8, -12.4))), 2.6, 'leather')
    m.ring_of('i', tuple(c + V((0, -1.4, -13.2))), 2.0, .5, .5, 'brass', 10, (0, .3, 1))
    for e in (-1, 1):
        m.stud(f'y{e}', tuple(c + V((e * 4.4, 3.0, -4.6))), 1.5, 'yellow_light')
        m.stud(f'p{e}', tuple(c + V((e * 4.7, 3.0, -5.9))), .6, 'ink')
        line = through([c + V((e * 4, 5, 0)), c + V((e * 11, 8, 1)), c + V((e * 15.5, 15, -3)), c + V((e * 13, 22, -8))], 7)
        m.tube(f'q{e}', line, lambda v: 2.4 * (1 - v) + .2, 'bone_dark', 6)
        m.fang(f't{e}', tuple(e_ + V((e * 2.6, 1.0, 1.2))), (e * .35, 1, -.35), 8, 2.2, 'tooth')
        for i in range(3):
            m.fang(f'v{e}{i}', tuple(c + V((e * 2.6, -3.6, -10 + i * 2.6))), (0, -1, 0), 3.2 - i * .5, 1.3, 'tooth')
    m.tube('w', through([(0, 23, 20 + z * .2), (2 * s, 22, 27), (4 * s, 14, 31)], 5), lambda v: 1.4 - .8 * v, 'fur_dark', 5)
    m.ray('x', (4 * s, 15, 31), (5 * s, 5, 32), 4.0, 'red_dark', 1.4, (1, 0, 0), parts=2)


@lies
def paint_beast():
    """The painted Beast, 2.5 blocks high, 4 long: shoulders like a bull, tusks, horns of nothing that ever lived. While it is a Lie it only stands there, breathes and looks. Frames breathe."""
    return frames('a painted beast', 6, lambda m, f: _beast(m, f / 6, 8 + 5 * math.sin(f / 6 * TAU)))


@lies
def beast_walks():
    """The same as it comes nearer. Frames walk."""
    return frames('the painted beast comes nearer', 8, lambda m, f: _beast(m, f / 8, 12, rear=.6 * abs(math.sin(f / 8 * TAU))))


@lies
def beast_strikes():
    """Somebody believed in it, and it strikes back: it rears, its jaws open, and it throws itself 1 block forward. Frames 0 to 7, the blow at frame 4."""
    def build(m, f):
        t = f / 7
        up = math.sin(math.pi * ease(0, .6, t))
        _beast(m, 0, 8 + 42 * math.sin(math.pi * ease(.05, .75, t)), rear=9 * up, lunge=15 * ease(.35, .6, t) * (1 - ease(.75, 1, t)), swing=1)
    return frames('the painted beast strikes', 8, build)


@lies
def paint_thunder():
    """The painted Thunder, 3 blocks over the ground: a cloud of broad gray strokes, a yellow zigzag in it as children draw it. While it is a Lie they only look where it came from. Frames grumble."""
    def build(m, f):
        t = f / 6
        for i, (x, y, z, r) in enumerate(((0, 54, 0, 10), (-11, 52, 2, 8), (11, 52.5, -1, 8.4), (-5, 58, 3, 7.6), (6, 58, 1, 7.4), (18, 50.5, 2, 5.6), (-18, 50, 0, 5.4))):
            ball(m, f'c{i}', (x + .5 * math.sin((t + i / 7) * TAU), y, z), r, 'fog_dark' if i % 3 else 'black_edge', 8, 5, .12, i, tall=.78)
        for i in range(7):
            m.arch(f'a{i}', [V((math.cos(a) * (6 + i % 3) + (i - 3) * 5.6, 50 + math.sin(a) * 5 + 2 * (i % 2), -9.4 + (i % 2))) for a in np.linspace(.3, 2.8, 6)], 1.0, .6, 'fog')
        on = (1, .55, .9, .2, .7, .4)[f]
        pts = [(4, 46, -2), (-3, 37, -2), (2.4, 36, -2), (-5, 24, -2), (1, 23.4, -2), (-3.4, 12, -2)]
        for i, (a, b) in enumerate(zip(pts, pts[1:])):
            m.slab(f'b{i}', a, b, (4 - .55 * i) * on, 1.2 * on, (0, 0, -1), 'yellow_light', ext=.5 * on)
    return frames('a painted thunderstorm', 6, build)


@lies
@looks('gs')
def thunder_deafens():
    """It was real: rings of pressed air burst out of somebody's ears, small stars dance. Worn over the head. Frames 0 to 8."""
    def build(m, f):
        t = f / 8
        for s in (-1, 1):
            for i in range(3):
                q = max(.02, min(1, t * 1.5 - i * .2))
                m.loop(f'r{s}{i}', (s * (5 + 14 * q), 28, 0), 1.5 + 6 * q, 1.1 * math.sin(math.pi * q) + .05, 'white_thin' if i else 'yellow_light', normal=(1, 0, 0), deep=.5, segs=14)
        for i in range(5):
            a = i / 5 + t * .8
            m.star(f's{i}', tuple(polar(a, 7.5, 35 + 1.2 * math.sin(i * 2 + t * 6))), 1.8 * math.sin(math.pi * min(1, .1 + t * .9)) + .05, 'yellow_light', 5, w=.8, thick=.5, normal=tuple(polar(a, 1)))
    return frames('deaf and dazed', 9, build)


def _chest(m, open_, glad=1.0, teeth=0.0, k=1.0):
    """A chest 1 block wide. open_: degrees."""
    m.brick('b', (-8 * k, 0, -5.5 * k), (8 * k, 9 * k, 5.5 * k), 'wood', skip=('up',))
    m.brick('i', (-7 * k, .8 * k, -4.6 * k), (7 * k, 1.4 * k, 4.6 * k), 'wood_dark')
    for x in (-7.4, 0, 7.4):
        m.brick(f'v{x}', ((x - .9) * k, 0, -5.9 * k), ((x + .9) * k, 9.2 * k, -5.3 * k), 'brass')
    for tag, z in (('f', -5.6), ('g', 5.6)):
        m.brick(f'r{tag}', (-8.3 * k, 8.2 * k, (z - .5) * k), (8.3 * k, 9.4 * k, (z + .5) * k), 'brass')
    if glad:
        rnd = np.random.RandomState(4)
        for i in range(17):
            m.disc(f'c{i}', tuple(V(((rnd.rand() * 2 - 1) * 6, 6 + 3.4 * rnd.rand(), (rnd.rand() * 2 - 1) * 3.6)) * k), 1.5 * k, 'gold', unit(rnd.rand(3) * V((1, 1.6, 1)) + V((-.5, .3, -.9))), 8)
        for i, l in enumerate(('light_red', 'light_green', 'light_blue')):
            m.stud(f'j{i}', tuple(V(((i - 1) * 3.7, 9.2 - abs(i - 1), -1.8 + i)) * k), 1.2 * k, l)
    with m.turned(place((0, 0, 0), x=open_, about=(0, 9 * k, 5.5 * k))):
        rows = [[V((x * 8.2, 9.2 + 5 * math.sin(a), -5.8 * math.cos(a))) * k for a in np.linspace(0, math.pi, 7)] for x in (1, .5, 0, -.5, -1)]
        m.skin('l', rows, 'wood', closed=False, back='wood_dark')
        for x in (-7.4, 0, 7.4):
            m.arch(f'w{x}', [V((x, 9.2 + 5.3 * math.sin(a), -6.1 * math.cos(a))) * k for a in np.linspace(0, math.pi, 7)], 1.8 * k, .6 * k, 'brass', normal=(1, 0, 0)) if False else m.stud(f'w{x}', tuple(V((x, 14.2, 0)) * k), .9 * k, 'brass')
        m.brick('k', (-1.4 * k, 7.6 * k, -7 * k), (1.4 * k, 11 * k, -5.7 * k), 'gold')
        if teeth:
            for i in range(9):
                m.fang(f't{i}', tuple(V(((i - 4) * 1.8, 9.4, -5.6)) * k), (0, -1, .05), 3.0 * teeth * k, 1.5 * k, 'tooth')
    if teeth:
        for i in range(8):
            m.fang(f'u{i}', tuple(V(((i - 3.5) * 1.8, 8.6, -5.7)) * k), (0, 1, .05), 2.8 * teeth * k, 1.5 * k, 'tooth')


@lies
def paint_treasure():
    """The painted Treasure, 1 block wide: an open chest full of gold and three stones that are too bright. While it is a Lie they only come closer to look. Frames gleam."""
    def build(m, f):
        _chest(m, 74 + 1.5 * math.sin(f / 6 * TAU))
        for i in range(5):
            q = (f / 6 + i / 5) % 1
            m.star(f's{i}', ((i - 2) * 3.2, 9 + 7 * q, -3 + 1.5 * (i % 2)), 1.7 * math.sin(math.pi * q) + .05, 'yellow_light', 4, thick=.4)
    return frames('a painted treasure', 6, build)


@lies
def treasure_shuts():
    """The lid shuts over their hand, and it had teeth. Frames 0 to 6; hold frame 6 while it holds them. Over paint_treasure's place."""
    def build(m, f):
        t = f / 6
        q = ease(0, .55, t) ** 2
        _chest(m, lerp(74, 9 + 3 * math.sin(t * 9) * (1 - t), q), 1.0, .4 + .6 * min(1, t * 3))
        for i in range(8):
            a = i / 8 * TAU
            z = math.sin(math.pi * ease(.4, 1, t)) + .03
            p = V((math.sin(a) * (9 + 5 * t), 10 + math.cos(a) * 2, -5 + math.cos(a) * 4))
            m.slab(f'd{i}', p, p + unit(p - V((0, 9, 0))) * 3.4 * z, .8 * z, .5 * z, (0, 1, .1), 'yellow_light')
    return frames('the lid shuts', 7, build)


PEOPLE = (('a gentleman with a top hat', dict(look='suit', dark='suit', head='skin', coat='suit', hat='suit')), ('a lady in an old dress', dict(look='dress', dark='dress', head='skin', coat='dress')),
          ('a worker in a brown coat', dict(look='coat_brown', dark='coat_blue', head='skin', coat='coat_brown')), ('a policeman in blue', dict(look='coat_blue', dark='suit', head='skin', coat='coat_blue')),
          ('somebody under a gray hood', dict(look='cloak', dark='cloak_dark', head='smooth', coat='cloak', hood='cloak')))


def _stranger(m, i, j):
    look = PEOPLE[i][1]
    m.doll('d', j, **look)
    h, neck = j['head'], j['neck']
    if i == 0:
        m.slab('c', neck + V((0, -1, -2.7)), neck + V((0, -8, -3.1)), 1.6, .3, (0, 0, -1), 'shirt')
        m.slab('t', neck + V((-1.4, -.6, -3.0)), neck + V((1.4, -.6, -3.0)), .9, .4, (0, 0, -1), 'red')
    elif i == 1:
        ball(m, 'k', tuple(h + V((0, 1.4, 1.6))), 3.6, 'fur', 8, 5)
        ball(m, 'b', tuple(h + V((0, 4.6, 2.4))), 1.9, 'fur', 7, 4)
        m.ring_of('q', tuple(neck + V((0, .3, 0))), 1.9, .7, .5, 'paper', 9)
    elif i == 2:
        ball(m, 'k', tuple(h + V((0, 2.4, .2))), 3.6, 'coat_brown', 8, 4, tall=.5)
        m.slab('v', h + V((-2.4, 2.2, -3.8)), h + V((2.4, 2.2, -3.8)), 2.2, .5, (0, 1, .3), 'coat_brown')
    elif i == 3:
        ball(m, 'k', tuple(h + V((0, 2.4, 0))), 3.8, 'coat_blue', 9, 5, tall=1.15)
        m.stud('v', tuple(h + V((0, 3.6, -3.9))), 1.0, 'silver')
        for q in range(4):
            m.stud(f'n{q}', tuple(lerp(neck, j['hip'], .15 + q * .22) + V((0, 0, -2.9))), .4, 'silver')
    for s in (-1, 1):
        if i != 4:
            m.stud(f'e{s}', tuple(h + V((s * 1.2, .5, -3.2))), .38, 'ink')


@lies
def paint_stranger():
    """One of the ten strangers of a painted Crowd, 2 blocks high. Frame n is one of five: 0 a gentleman, 1 a lady, 2 a worker, 3 a policeman, 4 somebody under a hood. They stand and look at you."""
    return states('a stranger in the crowd', 5, lambda m, f: _stranger(m, f, pose('stands', elbow_l=(5.8, 17.6, -.4 + f * .3), hand_l=(5.2, 13, -2.6 + f * .6))))


@lies
def stranger_strikes():
    """Somebody believed in them: each of the ten strikes once. The same five, arm out. Frame n as in paint_stranger."""
    return states('a stranger strikes', 5, lambda m, f: _stranger(m, f, pose('strikes')))


@lies
def falling_sky():
    """The End of the World: the sky comes down. A cracked pane of sky with painted clouds, 6 blocks wide, light in its cracks. Lay it high over them and let it sink. Frames: it breaks further (0 to 7)."""
    def build(m, f):
        t = f / 7
        rnd = np.random.RandomState(9)
        n = 5
        for i in range(n):
            for q in range(n):
                x, z = (i - 2) * 19.2, (q - 2) * 19.2
                r = math.hypot(x, z) / 54
                d = V((x, 0, z)) * (.06 + .1 * t) + V((0, -13 * t * (1 - r) - 2 * rnd.rand() * t * 6 * .5, 0))
                a = (rnd.rand() - .5) * .75 * t
                nn = unit(V((a, -1, (rnd.rand() - .5) * .7 * t)))
                l = ('silver_sky', 'fog_dark', 'silver_sky', 'dusk_dark')[(i * 3 + q) % 4]
                m.panel(f's{i}{q}', V((x, 0, z)) + d, (0, 0, -1), nn, 18.8, 18.8, l, 'void', 1.6, 'yellow_light')
        for i in range(9):
            a = i / 9
            p = polar(a, 20 + 9 * (i % 3), -2.4 - 9 * t)
            for s in range(3):
                ball(m, f'c{i}{s}', tuple(p + V(((s - 1) * 6, .4 * s, 2 * math.sin(i + s)))), 4.4 - abs(s - 1), 'fog', 7, 4, tall=.35)
        for i in range(11):
            pts = [polar(i / 11 + .02 * k * (1 if (i + k) % 2 else -1), 4 + k * 10, -1.4 - 13 * t * (1 - k / 5)) for k in range(5)]
            m.crack(f'k{i}', pts, 2.4 * t + .3, 'yellow_light', .5, (0, -1, 0))
    return frames('the sky comes down', 8, build)


@lies
def sky_lands():
    """It lands and was only paint: panes of sky break on the ground all round, 4 blocks wide. Whoever is under it kneels. Frames 0 to 8."""
    def build(m, f):
        t = f / 8
        rnd = np.random.RandomState(3)
        for i in range(20):
            a, r = i * .618, 7 + 24 * rnd.rand()
            q = ease(0, 1, t)
            tip = (.4 + rnd.rand()) * (1 - .6 * q)
            p = polar(a, r * (.6 + .5 * q), 1 + 11 * math.sin(math.pi * min(1, q * .92)) * rnd.rand())
            u = unit(polar(a, math.cos(tip), math.sin(tip)))
            s = (2 + 4 * rnd.rand()) * (1.06 - ease(.8, 1, t))
            m.slab(f's{i}', p + u * s, p - u * s, s * 1.5, .5, np.cross(u, polar(a + .25, 1)), ('silver_sky', 'dusk_dark', 'fog_dark', 'conf_yellow')[i % 4], edge='yellow_light')
        for i in range(2):
            m.ring_of(f'r{i}', (0, .8, 0), 6 + (26 + 8 * i) * ease(0, 1, t), .5, 2.4 * (1.04 - t), 'fog_veil' if i else 'yellow_light', 28)
    return frames('the sky lands', 9, build)


@lies
def made_up():
    """Somebody you made up: a person is drawn in lines, coloured, given a face, and lives. Frame 0 to 9: lines, then colour from the feet up. Hold frame 9, or let the real one step out of it."""
    def build(m, f):
        t = f / 9
        j = pose('stands', elbow_r=(-6.4, 19.6, -2), hand_r=(-7.6, 23.4, -5))
        q = ease(.3, .95, t)
        for tag, a, b, r in (('b', 'hip', 'neck', 3.6), ('l1', 'leg_l', 'knee_l', 1.8), ('l2', 'knee_l', 'foot_l', 1.4), ('r1', 'leg_r', 'knee_r', 1.8), ('r2', 'knee_r', 'foot_r', 1.4), ('u1', 'shoulder_l', 'elbow_l', 1.5), ('u2', 'elbow_l', 'hand_l', 1.1),
                             ('v1', 'shoulder_r', 'elbow_r', 1.5), ('v2', 'elbow_r', 'hand_r', 1.1)):
            A, B = j[a], j[b]
            on = min(1, .15 + t * 3)
            for s in (-1, 1):
                m.slab(f'{tag}o{s}', A + V((s * r, 0, 0)), lerp(A, B, on) + V((s * r * .9, 0, 0)), .35, .35, (0, 0, -1), 'ink')
            y = (A[1] + B[1]) / 2 / 32
            k = max(.14, min(1, (q * 1.25 - y) * 5))
            m.limb(tag + 'f', [A, B], r * k, r * .9 * k, 'coat_blue' if tag[0] in 'buv' else 'suit', 7, n=2)
        h = j['head']
        k = max(.05, min(1, (q * 1.25 - .86) * 6))
        m.loop('ho', tuple(h), 3.6, .35, 'ink', deep=.35, segs=14)
        ball(m, 'h', tuple(h), 3.35 * k, 'skin', 8, 5, tall=1.1)
        ball(m, 'hk', tuple(h + V((0, 1.7, .9))), 3.3 * k, 'coat_brown', 8, 4, tall=.8)
        for s in (-1, 1):
            m.stud(f'e{s}', tuple(h + V((s * 1.3, .4, -3.3))), .15 + .35 * k, 'ink')
        m.arch('m', [h + V((math.cos(a) * 1.5, -1.2 - math.sin(a) * .8, -3.3)) for a in np.linspace(.2, math.pi - .2, 6)], .2 + .2 * k, .3, 'red')
        _brush(m, 'p', (9 - 14 * ((t * 3) % 1), 30 * q + 1, -7), (.5, .7, -.5), 1.0 * (1.2 - ease(.85, 1, t)), 'conf_teal')
    return frames('somebody you made up', 10, build)


# ------------------------------------------------------------------ hidden things

@lies
def hide_cloth():
    """Hide a Thing: a cloth of fog is drawn over it (1 block large), lies there for a moment in its shape, and there is nothing under it. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        down = ease(0, .35, t)
        flat = ease(.5, .85, t)
        grid = []
        n = 9
        for q in range(n):
            row = []
            for i in range(n):
                u, v = i / (n - 1) * 2 - 1, q / (n - 1) * 2 - 1
                e = max(abs(u), abs(v))
                top = 17.4 * (1 - flat) + .4
                y = lerp(30 + 3 * math.sin(u * 3 + v * 2), top if e < .62 else top * max(0, (1 - e) / .38) + .25, down)
                w = lerp(14, 9.4 if e < .62 else 8.9 + 6 * max(0, e - .62) * (1 + flat), down)
                k = w * (1 if e < .62 else 1)
                x, z = (u / max(.62, e) * k * min(1, e / .62), v / max(.62, e) * k * min(1, e / .62)) if e > 0 else (0, 0)
                y += .5 * math.sin(u * 9 + v * 7) * (1 - flat)
                row.append(V((-x, y, z)))
            grid.append(row)
        z = ease(.88, 1, t)
        grid = [[p * V((1 - z * .9, 1, 1 - z * .9)) for p in row] for row in grid]
        m.skin('c', grid, 'silk', closed=False, back='fog', lap=1.05, lap_h=1.05)
    return frames('a cloth is drawn over it', 10, build)


@lies
@looks('gs')
def hidden_line():
    """Only for whoever hid it: dashes of light round a thing that nobody else sees, 1 block large. Frames run round."""
    def build(m, f):
        g = 8.2
        t = f / 4
        c = [V((x, y, z)) for y in (.2, 2 * g) for x, z in ((-g, -g), (g, -g), (g, g), (-g, g))]
        for i in range(4):
            for tag, a, b in (('a', c[i], c[(i + 1) % 4]), ('b', c[4 + i], c[4 + (i + 1) % 4]), ('c', c[i], c[i + 4])):
                for q in range(3):
                    s = (q + t) / 3
                    k = math.sin(math.pi * s) ** .4 + .05
                    m.slab(f'{tag}{i}{q}', lerp(a, b, max(0, s - .1)), lerp(a, b, min(1, s + .1)), .35 * k, .35 * k, (.3, .4, -1), 'lie')
    return frames('hidden from everybody but you', 4, build)


# ------------------------------------------------------------------ Reveal

@lies
@looks('gs')
def reveal_light():
    """You take a bow: a cone of light falls on you from above, dust in it, a round spot on the ground. 5 blocks high. Frames glide."""
    def build(m, f):
        t = f / 6
        lathe(m, 'c', [(3, 78), (17, .4)], 'white_halo', 16)
        lathe(m, 'd', [(1.6, 78), (11, .4)], 'lamp_thin', 14)
        m.disc('s', (0, .15, 0), 17, 'white_thin', (0, 1, 0), 18)
        m.ring_of('r', (0, .3, 0), 17, .3, .6, 'white_light', 28)
        for i in range(14):
            q = (t + i * .618) % 1
            m.stud(f'p{i}', tuple(polar(i * .381 + q * .1, 3 + 9 * ((i * .37) % 1), 6 + 54 * q)), .5 * math.sin(math.pi * q) + .03, 'white_light')
    return frames('you take a bow', 6, build)


@lies
@looks('g')
def reveal_snap():
    """And snap your fingers: a white glove, thumb and middle finger part, a spark and two small lines of sound. At the hand. Frames 0 to 6, the snap at frame 3."""
    def build(m, f):
        t = f / 6
        m.fist('g', (0, -4, 0), (0, 1, 0), (0, 0, -1), 7.0, 'shirt', lerp(.55, .8, ease(.3, .55, t)), .8, 1, None)
        m.ring_of('c', (0, -5.4, 0), 2.6, 1.8, .6, 'suit', 10)
        o = math.exp(-((f - 3.4) / .9) ** 2) + .02
        rays(m, 'r', (0, 4.5, -3), 10, 1 + 4 * t, 3 + 9 * t, 1.3 * o, 'yellow_light', seed=5)
        m.star('s', (0, 4.5, -3), 4.6 * o + .05, 'white_light', 8, w=1.2 * o + .04, thick=.6 * o + .03, short=.5)
    return frames('a snap of the fingers', 7, build)


@lies
@looks('g')
def reveal_hits():
    """It sees through everything at once. Frame count is for all: five eyes round its head spring open, a red curtain is torn away before it, white light strikes in. Worn, front to you. Frames 0 to 9, the blow at frame 3."""
    def build(m, f):
        t = f / 9
        o = ease(.12, .35, t)
        k = 1.06 - ease(.8, 1, t)
        for i in range(5):
            a = (i - 2) * .52
            r = lerp(13, 17, ease(.2, 1, t))
            c = V((math.sin(a) * r, 26 + math.cos(a) * r * .8, -2))
            small_eye(m, f'e{i}', tuple(c), 6.2 * k * (1 + .25 * math.sin(math.pi * o)), o)
        for s in (-1, 1):
            q = ease(.1, .55, t)
            for i in range(4):
                x = s * lerp(1.4 + i * 2.8, 13 + i * 2.6, q)
                m.panel(f'c{s}{i}', (x, 15, -7 - 1.4 * (i % 2)), unit(V((s * .25 * q, 1, 0))), (0, 0, -1), 3.0 * k, 32 * k * (1 - .25 * q), 'velvet_red', 'velvet_red', .4, 'red_dark')
        w = math.exp(-((f - 3.4) / 1.5) ** 2)
        rays(m, 'r', (0, 18, -5), 16, 3 + 8 * t, 8 + 26 * t, 2.3 * w + .03, 'white_light', seed=3)
        m.stud('w', (0, 18, -5), 7 * w + .05, 'white_light')
    return frames('it sees through everything', 10, build)


@lies
@looks('d')
def applause():
    """Applause: six pairs of white gloves without anybody in them clap in the air round the place, 2 blocks wide. Frames clap."""
    def build(m, f):
        for i in range(6):
            a = i / 6 + .04
            phase = (f / 4 + i * .3) % 1
            gap = 2.2 + 4.2 * abs(math.sin(phase * math.pi))
            c = polar(a, 19, 22 + 4 * math.sin(i * 2.1))
            inward = unit(V((-c[0], 6, -c[2])))
            side = unit(np.cross((0, 1, 0), inward))
            for s in (-1, 1):
                w = c + side * s * gap - inward * 4
                m.fist(f'g{i}{s}', w, unit(inward + V((0, .8, 0)) - side * s * .1), side * -s, 5.2, 'shirt', .06, .5, s, None)
                m.ring_of(f'c{i}{s}', tuple(w - unit(inward + V((0, .8, 0))) * .8), 1.9, 1.3, .5, 'suit', 8, tuple(unit(inward + V((0, .8, 0)))))
    return frames('applause', 4, build)


# ------------------------------------------------------------------ false thoughts

THOUGHTS = {'already_dead': ('He is already dead', 'a gravestone with your hat on it'), 'traitor': ('My friend is a traitor', 'a smiling mask with a dagger behind it'), 'behind_me': ('There is somebody behind me', 'a tall shadow with a hand on a shoulder'),
            'empty_hands': ('My hands are empty', 'two open hands'), 'save_myself': ('I should save myself', 'somebody who runs'), 'have_won': ('I have won', 'a cup with confetti')}


def _thought(which, m, f):
    t = f / 6
    s = math.sin(t * TAU)
    for i in range(12):                                                # the cloud of a thought, open to the front
        a = i / 12 * TAU
        ball(m, f'o{i}', (math.sin(a) * 9.6, 10 + math.cos(a) * 7.6, .5), 2.3 + .3 * math.sin(t * TAU + i * 2), 'fog', 7, 4)
    m.disc('b', (0, 10, 1.4), 9.6, 'fog_deep', segs=14)
    m.loop('y', (0, 10, -1.6), 11.6, .3, 'lie', deep=.3, segs=26)
    for i in range(2):
        ball(m, f'p{i}', (2.4 - i * 1.6, -.6 - i * 2.6, 0), 1.3 - .4 * i, 'fog', 6, 4)
    c = V((0, 10, -.6))
    if which == 'already_dead':
        m.brick('g', (-3, 5.4, -1.4), (3, 11.6, .2), 'stone')
        m.disc('t', (0, 11.6, -.6), 3.0, 'stone', segs=12)
        m.brick('t2', (-2.6, 11, -1.3), (2.6, 12.4, .1), 'stone')
        for i, (x, y) in enumerate(((0, 11.6), (0, 9.8))):
            m.slab(f'x{i}', (-1.3 if i == 0 else 0, y if i == 0 else 13, -1.7), (1.3 if i == 0 else 0, y if i == 0 else 8.8, -1.7), .6, .4, (0, 0, -1), 'black')
        m.disc('q', (0, 14.6 + .2 * s, -.6), 3.6, 'suit', (0, 1, .1), 10)
        m.limb('h', [(0, 14.6 + .2 * s, -.6), (0, 17.6 + .2 * s, -.6)], 2.2, 2.4, 'suit', 8, n=1)
    elif which == 'traitor':
        with m.turned(place((-.6, 0, 0), z=6 * s, about=(0, 10, 0))):
            m.disc('f', (0, 10, -.8), 4.2, 'greasepaint', segs=14)
            for q in (-1, 1):
                m.arch(f'e{q}', [V((q * 1.7 + math.cos(a) * 1.0, 11 + math.sin(a) * .9, -1.2)) for a in np.linspace(.1, math.pi - .1, 5)], .5, .3, 'ink')
            m.arch('m', [V((math.cos(a) * 2.4, 9.4 - math.sin(a) * 1.9, -1.2)) for a in np.linspace(.1, math.pi - .1, 7)], .7, .3, 'red')
        m.slab('d1', (5.4, 14, .4), (7, 17.4, .4), .9, .6, (0, 0, -1), 'leather')
        m.ray('d2', (5.4, 14, .4), (2.6, 5.4, .4), 2.0, 'steel', .5, parts=3)
        m.slab('d3', (3.8, 14.8, .4), (7.2, 13.4, .4), .7, .8, (0, 0, -1), 'gold')
    elif which == 'behind_me':
        m.doll('n', pose('stands'), 'conf_white', 'fog', 'skin', k=.24) if False else None
        ball(m, 'h1', (1.6, 9.6, -1.6), 1.5, 'fog_pale', 7, 5)
        m.limb('b1', [(1.6, 8.2, -1.6), (1.6, 4.6, -1.6)], 1.4, 1.6, 'fog_pale', 7, n=1)
        ball(m, 'h2', (-2.4 + .3 * s, 14, .2), 2.0, 'black', 7, 5)
        m.limb('b2', [(-2.4 + .3 * s, 12.6, .2), (-2.6, 4.4, .2)], 2.2, 3.0, 'black', 8, n=2)
        m.limb('a2', [(-1.4, 11.6, -.4), (.2, 10, -1.6), (1.5, 8.2, -2.9)], .8, .45, 'black', 6, n=2)
        for q in (-1, 1):
            m.stud(f'y{q}', (-2.4 + .3 * s + q * .8, 14.2, -1.7), .4, 'red_light')
    elif which == 'empty_hands':
        for q in (-1, 1):
            m.fist(f'h{q}', (q * 3.4, 6 + .3 * s * q, -.8), (q * .12, 1, 0), (0, 0, -1), 6.4, 'skin', .04, 1.1, q, 'nail')
    elif which == 'save_myself':
        m.doll('r', {k_: v * V((1, 1, 1)) for k_, v in pose('runs').items()}, 'red', 'red_dark', 'skin', k=.34) if False else None
        with m.turned(place((0, 4.4, -.8), y=70, size=.36)):
            m.doll('r', pose('runs'), 'red', 'red_dark', 'skin')
        for i in range(3):
            q = (t + i / 3) % 1
            m.slab(f'l{i}', (3 + 5 * q, 6 + i * 3, -.8), (5 + 5 * q, 6 + i * 3, -.8), .5 * (1 - q) + .04, .3, (0, 0, -1), 'white_light')
    else:
        lathe(m, 'c', [(3.4, 14), (3.2, 12), (1.6, 9.4), (.6, 8.4), (.6, 6.6), (2.2, 5.6), (2.4, 5)], 'gold', 10, back='gold_dark')
        for q in (-1, 1):
            m.loop(f'h{q}', (q * 3.7, 11.8, -.2), 1.5, .5, 'gold', segs=10)
        for i in range(10):
            q = (t + i / 10) % 1
            a = i * 2.4 + q * 4
            p = V((math.sin(i * 1.9) * 6, 16.4 - 11 * q, -1.4 + math.cos(i) * .8))
            w = V((math.cos(a), .4, math.sin(a))) * .5
            m.slab(f'f{i}', p + w, p - w, .8 * math.sin(math.pi * q) + .05, .1, unit(np.cross(w, (.1, 1, .3))), CONFETTI[i % 6])


for _k, (_s, _d) in THOUGHTS.items():
    def _one(which=_k):
        return frames('a false thought: ' + THOUGHTS[which][0], 6, lambda m, f: _thought(which, m, f))
    add(lies, 'thought_' + _k, _one, f'A false thought over somebody\'s head: "{_s}". In a gray cloud with a yellow line round it {_d}. Frames glide.')


@lies
@looks('gs')
def thought_in():
    """A thought is laid into somebody's head: a small yellow thread winds down out of the air and slips in at the temple. Worn. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        n = 14
        line = lambda q: V((-(4.2 + 9 * (1 - q)) * math.cos(q * 7), 28 + 13 * (1 - q), -(4.2 + 9 * (1 - q)) * math.sin(q * 7) * .8))
        head = ease(0, 1, t) * 1.35
        for i in range(n):
            a, b = max(0, min(.995, head - (i + 1) * .028)), max(.004, min(1, head - i * .028))
            on = 1 if .004 < b and a < .99 else .05
            m.slab(f'w{i}', line(a), line(max(a + .004, b)), .85 * on * (1 - .5 * i / n), .7 * on * (1 - .5 * i / n), (0, 1, .1), 'yellow_light' if i % 3 else 'white_light', ext=.05)
        m.loop('r', (-4.2, 28, -.2), .6 + 4.4 * ease(.7, 1, t), .7 * math.sin(math.pi * ease(.65, 1, t)) + .03, 'lie', normal=(1, 0, 0), segs=14)
    return frames('a thought slips into a head', 10, build)


# ------------------------------------------------------------------ time, history and fate fall for it

@lies
@looks('gs')
def blind_stupidity():
    """Blind Stupidity: every eye in sight closes at once. A great eye without a pupil over you opens, looks round, and shuts, and a gray ring goes out from it. 4 blocks wide. Frames 0 to 11, it shuts at frame 7."""
    def build(m, f):
        t = f / 11
        o = ease(0, .25, t) * (1 - ease(.55, .7, t))
        k = 1.04 - ease(.9, 1, t)
        fool_eye(m, 'e', (0, 52, 0), 40 * k, o, (.8 * math.sin(t * 9) * (t < .6), 0))
        for q in range(9):
            twisted(m, f'l{q}', q, (0, 52, 1), 23 * k, (24 + 14 * ease(.05, .4, t)) * k, 2.0 * k, 'fog_light', 'yellow_light', .01 * math.sin(t * 8 + q), thick=1.4 * k)
        for i in range(3):
            q = ease(.58 + i * .05, 1, t)
            m.ring_of(f'r{i}', (0, 40 - 34 * q, 0), 6 + (52 + 8 * i) * q, 1.0, 3.6 * math.sin(math.pi * min(1, q * .96)) + .04, 'fog_thin' if i else 'white_thin', 32)
    return frames('every eye closes', 12, build)


@lies
@looks('g')
def fool_time():
    """Fool Time: time isn't sure what comes first. A clock without hands behind you whose marks run out of order, a few fall off. 2 blocks wide, upright. Frames jump."""
    def build(m, f):
        t = f / 8
        rnd = np.random.RandomState(f)
        m.panel('c', (0, 17, .3), (math.sin(.12 * math.sin(t * TAU)), 1, 0), (0, 0, -1), 30, 30, '@clock_blank', '@clock_blank')
        m.loop('o', (0, 17, 0), 15.6, 1.6, 'brass', deep=2.0, segs=28)
        order = rnd.permutation(12)
        for i in range(12):
            a = order[i] / 12 * TAU + (rnd.rand() - .5) * .2
            off = 1 if i < 9 else 1.25 + .3 * rnd.rand()
            c = V((-math.sin(a) * 11.4 * off, 17 + math.cos(a) * 11.4 * off - (4 * rnd.rand() if i >= 9 else 0), -1.4))
            m.words(f'n{i}', ('I', 'II', 'III', 'IV', 'V', 'VI', 'VII', 'VIII', 'IX', 'X', 'XI', 'XII')[i], tuple(c), 2.6, 'yellow_light' if i % 3 == f % 3 else 'ink', .6)
        for i in range(3):
            a = (rnd.rand() + i / 3) * TAU
            m.slab(f'g{i}', (0, 17, -1.2), (-math.sin(a) * (6 + 3 * i), 17 + math.cos(a) * (6 + 3 * i), -1.2), .5, .3, (0, 0, -1), 'white_thin')
    return states('time is not sure what comes first', 8, build)


@lies
@looks('gs')
def fool_history():
    """Fool History: you and the you of a moment ago change places. Two gray figures of fog walk into each other and out on the other side, a golden eight between them. Frames 0 to 9, the change at frame 5. Worn; the other one stands 1 block to the front."""
    def build(m, f):
        t = f / 9
        q = ease(.1, .9, t)
        a = q * math.pi
        z = math.sin(math.pi * min(1, .1 + t * .92)) ** .5
        for s in (-1, 1):
            c = V((s * math.sin(a) * 7, 0, -8 + s * math.cos(a) * 8))
            with m.turned(place(tuple(c), y=30 * s)):
                m.doll(f'd{s}', pose('walks' if s > 0 else 'stands'), 'fog_thin' if s > 0 else 'white_thin', k=1.0 * (.2 + .8 * z))
        n = 20
        for i in range(n):
            p = lambda v: V((math.sin(v * TAU * 2) * 6, 1.0, -8 + math.cos(v * TAU) * 13))
            on = math.exp(-((((i / n) - t * 1.4) % 1) / .4) ** 2) * z + .05
            m.slab(f'l{i}', p(i / n), p((i + 1) / n), .9 * on, .7 * on, (0, 1, 0), 'yellow_light', ext=.05)
    return frames('you change places with a moment ago', 10, build)


@lies
@looks('gs')
def fool_fate():
    """Fool Fate: fate takes somebody else for you. A golden anchor that hung over your head swings over on its chain and catches in them. Over their head. Frames 0 to 8; hold frame 8 while it lasts."""
    def build(m, f):
        from common import sign
        t = f / 8
        a = lerp(-1.7, 0, ease(0, .8, t)) + .18 * math.sin(t * 14) * (1 - t)
        top = V((0, 66, 0))
        d = V((math.sin(a), -math.cos(a), 0))
        c = top + d * 24
        m.chain('k', [tuple(top), tuple(top + d * 9), tuple(top + d * 17.4)], 1.3, .45, 'gold', 9)
        with m.turned(place(tuple(c), z=math.degrees(a) * 1.0)):
            sign(m, 's', 'destiny', (0, 0, 0), 7, look='yellow_light', thick=1.8)
        m.loop('r', (0, 34, 0), 7 + 2 * math.sin(t * 9) * (1 - t), .4, 'yellow_light', normal=(0, 1, 0), segs=22)
        m.panel('g', c + V((0, 0, 1.4)), (0, 1, 0), (0, 0, -1), 24, 24, '@glow_gold', '@glow_gold')
    return frames('fate takes it for you', 9, build)


@lies
@looks('g')
def fate_strikes():
    """What would have hit you happens to them: a golden thread snaps tight between you, 1 block long to the front, and a blow runs along it. Frames 0 to 5."""
    def build(m, f):
        t = f / 5
        for i in range(10):
            q0, q1 = i / 10, (i + 1) / 10
            on = math.exp(-((q0 - t) / .16) ** 2)
            p = lambda q: V((.8 * math.sin(q * TAU * 2) * (1 - t), 0, -16 * q))
            m.slab(f't{i}', p(q0), p(q1), .3 + 1.5 * on, .3 + 1.2 * on, (0, 1, 0), 'yellow_light' if on < .5 else 'red_light', ext=.05)
    return frames('it happens to them', 6, build)
