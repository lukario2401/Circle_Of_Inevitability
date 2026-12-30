"""Shelf 'night': key 1. The Black Crescent, lights that go out, black hair, the jaws of the wolf, the Sword of Darkness, Nightfall, Eternal Rest,
the scythe, and the darkness that everything ends in."""
import math

import numpy as np

from common import WOLF, WOLF_RED, bone_sword, crescent, dark_cloth, drops, eye, phase, rays, scatter, scythe, shards, shore, sketch_line, splash
from creature_kit import strand, tufts, wolf_head
from kit import TAU, Thing, V, add, ball, ease, frames, front_to, lathe, lerp, lid, looks, place, polar, shelf, shining, states, through, unit

night = shelf('night')


# ------------------------------------------------------------------ the Black Crescent

@night
def black_crescent():
    """The Black Crescent as it flies: a thin black moon with a crimson edge that lies flat and has its back to the front, rags of dark behind it. 1 block wide; scale it by how deep the night is. Frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        crescent(m, 'c', (0, 8, 1.0), 6.2, 4.2, 'shadow', 'crimson_light', 1.1, normal=(0, 1, 0), up=(0, 0, -1), span=.56, n=16, edge_w=.15, inner='shadow_edge')
        for i in range(7):
            u = -1 + 2 * i / 6
            p = V((u * 5.2, 8, .5 + u * u * 2.8))
            k = 5.4 * (1 - .55 * abs(u)) * (1 + .22 * math.sin(t + i * 1.9))
            m.ray(f'r{i}', p, p + V((u * .8, .5 * math.sin(t + i), k)), 1.7, 'shadow_thin', .3, (0, 1, 0), parts=3)
        for i in range(3):
            u = (i - 1) * .62
            m.ray(f'q{i}', (u * 5, 8.1, 1.4), (u * 5.6, 8.1, 6.4 + math.sin(t + i * 2)), .5, 'crimson_thin', .25, (0, 1, 0), parts=2)
    return frames('a Black Crescent', 4, build)


@night
def crescent_rises():
    """Sequence 4: a Black Crescent rises out of a dark spot, behind somebody's shield if you like: it stands on its horn and swings over. Frames 0 to 6; at 3 it strikes."""
    def build(m, f):
        t = f / 6
        up = ease(0, .5, t)
        gone = ease(.65, 1, t)
        with m.turned(place((0, 2, 0), x=-70 + 100 * ease(.1, .8, t))):
            crescent(m, 'c', (0, 11 * up, 0), 10 * (.3 + .7 * up), 6 * (1 - gone) + .2, 'shadow', 'crimson_light', 1.4 * (1 - gone * .7), up=(0, 1, 0), span=.52, n=14)
        m.flat('p', '@puddle', 30 * (.35 + .65 * math.sin(math.pi * min(1, .15 + t * .8))), .12)
        for i in range(6):
            p = polar(i / 6, 7)
            m.ray(f'r{i}', p, p * 1.1 + V((0, 9 * math.sin(math.pi * min(1, .1 + t)), 0)), 2.4, 'shadow_thin', .4, polar(i / 6, 1), parts=2)
    return frames('a Black Crescent out of a shadow', 7, build)


@night
def crescent_cut():
    """Where a Black Crescent went through somebody: a black slash with a crimson heart across them. Frames 0 to 4, played at the breast."""
    def build(m, f):
        t = f / 4
        k = math.sin(math.pi * min(1, .3 + t * .75))
        crescent(m, 'a', (0, -7, 0), 13 + 3 * t, 3.2 * k + .1, 'shadow', 'crimson_light', .8 * k + .1, up=(.25, 1, 0), span=.36, n=10, edge_w=.24)
        for i in range(8):
            a = (i / 8 - .5) * 2
            m.ray(f'r{i}', (a * 9, 6 - a * a * 5, 0), (a * (13 + 8 * t), 8 - a * a * 6 + (4 if i % 2 else -4) * t, -3 * t), 1.3 * k + .05, 'crimson_glow' if i % 3 == 0 else 'shadow', .4, parts=2)
    return frames('the cut of a Black Crescent', 5, build)


@night
def hidden_wound():
    """Sequence 2: a wound that doesn't show, as only you see it: a thin crimson crescent under a closed line. Frame n: 0 hidden, 1 to 4 it opens with all the others."""
    def build(m, f):
        t = f / 4
        crescent(m, 'c', (0, 0, 0), 5, .5 + 2.2 * t, 'maw', 'crimson_light', .7, up=(.3, 1, 0), span=.4, n=10, edge_w=.3)
        rays(m, 'r', (0, 3.6, 0), 9, 1 + 2 * t, 1.4 + 9 * t, .2 + .8 * t * (1.2 - t), 'crimson_light', seed=4)
        for i in range(4):
            m.slab(f's{i}', (-3 + i * 2, 5.6 + .4 * (i % 2), -.4), (-3 + i * 2, 3.6 - .3 * (i % 2), -.4), .3 * (1.05 - t), .3, (0, 0, -1), 'pencil_black')
    return frames('a hidden wound', 5, build)


# ------------------------------------------------------------------ light

@night
def light_out():
    """A light goes out: the flame bends, shrinks to a crimson spark, and what is left is a thread of smoke and a ball of dark. Frames 0 to 8 over the wick."""
    def build(m, f):
        t = f / 8
        k = 1 - ease(0, .4, t)
        lean = 2.4 * ease(0, .35, t)
        for i, (look, w, h) in enumerate((('flame', 1.9, 6.2), ('lamp', 1.2, 4.2), ('white_light', .6, 2.4))):
            m.limb(f'f{i}', [(0, 0, -.1 * i), (lean * .3 * k, h * .3 * k + .1, -.1 * i), (lean * k, h * k + .3, -.1 * i)], w * k + .06, .1, look, 6, n=3)
        m.stud('s', (0, .3, 0), .7 * (1 - ease(.5, 1, t)) + .05, 'crimson_light')
        rise = ease(.25, 1, t)
        line = [V((math.sin(y * .5 + t * 6) * 1.1 * y / 12, y * rise * 1.2, math.cos(y * .4 + t * 5) * .8 * y / 12)) for y in np.linspace(.4, 15, 8)]
        m.limb('m', line, .5 * rise + .04, .9 * math.sin(math.pi * rise) + .04, 'mist_thick', 5, n=7, ends=False)
        d = math.sin(math.pi * ease(.2, 1, t))
        ball(m, 'd', (0, 1.5, 0), 6 * d + .1, 'shadow_veil', 10, 5)
        ball(m, 'e', (0, 1.5, 0), 3.6 * d + .06, 'shadow_thin', 8, 4)
    return frames('a light goes out', 9, build)


@night
def dark_patch():
    """Sequence 6: where a light was, a patch of pitch darkness stays: a ball of black that turns in itself, rags that reach out of it. 4 blocks wide, frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        ball(m, 'a', (0, 18, 0), 20, '@dark', 12, 6)
        ball(m, 'b', (0, 18, 0), 25 + .8 * math.sin(t), 'shadow_veil', 12, 6)
        for i in range(12):
            y = 1 - 2 * (i + .5) / 12
            a = i * 2.39996
            d = V((math.cos(a) * math.sqrt(1 - y * y), y, math.sin(a) * math.sqrt(1 - y * y)))
            side = unit(np.cross(d, (.2, 1, .1)))
            p = V((0, 18, 0)) + d * 18
            m.ray(f'r{i}', p, p + d * (11 + 2.4 * math.sin(t + i)) + side * 5 * math.sin(t + i * 1.7), 7, 'shadow_thin', .8, side, parts=3)
    return frames('a patch of pitch darkness', 4, build)


@night
@looks('gs')
def light_watch():
    """Sequence 5: the spirit that keeps watch over a light you put out: a small shut eye in a hood of dark that hovers there. Frames glide; frame 3 it looks (a light was lit)."""
    def build(m, f):
        t = f / 4 * TAU
        y = 5 + .4 * math.sin(t)
        dark_cloth(m, 'k', (0, y + 3.6, .6), 1.6, 9, 'shadow_thin', None, 8, t, seed=2, flare=1.5)
        ball(m, 'h', (0, y + 1.4, .6), 3.0, 'shadow', 8, 4)
        eye(m, 'e', (0, y + 1.4, -1.6), 5.2, (0, 0, 0, 1)[f], (0, 0), h=3.4, cols=6, lashes=5, brow=1.25, rim='crimson_light')
    return states('a spirit keeps watch', 4, build)


# ------------------------------------------------------------------ Ask the Night

@night
def night_answers():
    """Ask the Night: a wide black eye opens over you, looks once round and shuts. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        o = math.sin(math.pi * min(1, t * 1.05)) ** .6 if 0 < f < 9 else 0
        eye(m, 'e', (0, 8, 0), 20, o, (.9 * math.sin(t * TAU), 0), h=11, iris='@iris_red', size=.7, white='void', cols=12, lashes=9, rim='crimson_light', brow=1.3)
        rays(m, 'r', (0, 8, 2), 12, 12, 13 + 6 * o, 1.1 * o + .05, 'shadow', seed=3, spin=t * .5)
    return frames('the night answers', 10, build)


@night
def seen_mark():
    """Over somebody the night shows you: a small silver moon; crimson and pointed at you if they hunt you (frame 1)."""
    def build(m, f):
        look, edge = (('silver', 'letter'), ('crimson_glow', 'crimson_light'))[f]
        crescent(m, 'c', (0, 4, 0), 3.0, 1.9, look, edge, .9, up=(0, -1, 0), span=.58, n=10)
        m.ray('d', (0, 1.6, 0), (0, -2.8 if f else -.6, 0), 1.2, edge, .7, parts=2)
        if f:
            for s in (-1, 1):
                m.ray(f'h{s}', (s * 1.5, 3.4, 0), (s * 3.4, 8.6, 0), 1.0, 'crimson_light', .6, parts=2)
    return states('who stands in the dark', 2, build)


@night
def intent_line():
    """Sequence 4: a thin line from an enemy to the one it wants to strike next, 1 block long to the front. Frames glide."""
    def build(m, f):
        t = f / 4
        m.slab('l', (0, 0, -16), (0, 0, 0), .22, .22, (0, 1, 0), 'crimson_glow')
        for i in range(3):
            z = -16 * ((i / 3 + t / 3) % 1)
            k = math.sin(math.pi * -z / 16)
            m.ray(f'a{i}', (0, 0, z + 1.4 * k), (0, 0, z - 1.6 * k - .1), 1.4 * k + .05, 'crimson_light', .4, (0, 1, 0), parts=2)
    return frames('whom it wants to strike', 4, build)


# ------------------------------------------------------------------ Black Hair

def _hairs(m, f_grow, sway, seed, count=16, r=11.0, hold=0.0, look='hair', thick=1.5, high=34.0):
    """Hair out of the ground that winds round a person. f_grow: 0 .. 1 how far it has grown. hold: how tight it is."""
    rnd = np.random.RandomState(seed)
    for i in range(count):
        a, turns = i / count + rnd.rand() * .03, (.55 + .5 * rnd.rand()) * (1 if i % 2 else -1)
        top = high * (.55 + .5 * rnd.rand())
        pts = []
        for q in range(8):
            s = q / 7 * f_grow
            y = top * s
            rr = r * (1.25 - .25 * min(1, y / 6)) - hold * 4.2 * min(1, y / 10) * (1 - .12 * math.sin(y))
            b = a + turns * s * (.55 + hold * .6) + .02 * math.sin(sway + i + y * .2)
            pts.append(polar(b, rr * (1 if y < 24 else .82), y) * (1, 1, .84))
        strand(m, f'h{i}', pts, thick * (.7 + .6 * rnd.rand()), look, n=7, segs=4)


@night
def hair_grows():
    """Black Hair grows out of the dark around an enemy: hundreds of strands that climb and wind. Worn, frames 0 to 7; from 5 on it holds."""
    def build(m, f):
        t = f / 7
        _hairs(m, .08 + .92 * ease(0, .9, t), t * 5, 3, 18, hold=ease(.4, 1, t))
        for i in range(12):                                            # shorter hair at the root of it
            a = i / 12 + .04
            p = polar(a, 12.6)
            h = 11 * ease(0, .5, t) * (.7 + .5 * math.sin(i * 2)) + .3
            m.panel(f's{i}', p + V((0, h / 2, 0)), (0, 1, 0), polar(a, 1), 8, h, ('@hair_sheet', 0, 1, 1, .1), ('@hair_sheet', 1, 1, 0, .1))
        m.flat('p', '@dark_glow', 46, .1)
    return frames('black hair grows', 8, build)


@night
def hair_holds():
    """The hair while it holds somebody: it breathes and pulls tighter. Worn, frames glide in a ring."""
    def build(m, f):
        t = f / 4 * TAU
        _hairs(m, 1, 5 + .7 * math.sin(t), 3, 18, hold=1 + .06 * math.sin(t))
        for i in range(12):
            a = i / 12 + .04
            h = 11 * (.7 + .5 * math.sin(i * 2)) + .5 * math.sin(t + i)
            m.panel(f's{i}', polar(a, 12.6) + V((0, h / 2, 0)), (0, 1, 0), polar(a, 1), 8, h, ('@hair_sheet', 0, 1, 1, .1), ('@hair_sheet', 1, 1, 0, .1))
        for i in range(3):                                             # bands that lie tight over arms, breast and throat
            y, rx, rz = ((13, 8.6, 5.4), (20, 8.8, 5.4), (25, 5.6, 5.0))[i]
            k = 1 + .02 * math.sin(t + i)
            pts = [V((math.sin(b) * rx * k, y + 1.4 * math.sin(b * 2 + i), -math.cos(b) * rz * k)) for b in (q / 12 * TAU for q in range(12))]
            for q in range(12):
                m.slab(f'b{i}{q}', pts[q], pts[(q + 1) % 12], 1.9, .7, unit(pts[q] * (1, 0, 1)), 'hair', ext=.2)
        m.flat('p', '@dark_glow', 46, .1)
    return frames('black hair holds somebody', 4, build)


@night
def hair_rope():
    """A plait of hair one block long to the front: it pulls you to a wall, or an enemy to the hair. Frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        for i in range(3):
            pts = [V((math.sin(z * .8 + i * TAU / 3 + t) * .9, math.cos(z * .8 + i * TAU / 3 + t) * .9, -z)) for z in np.linspace(0, 16, 9)]
            m.tube(f'h{i}', pts, .8, 'hair', 5, ends=False)
        for i in range(5):
            z = 1.5 + i * 3.2
            m.ray(f'l{i}', (0, 0, -z), (2.6 * math.cos(i * 2 + t * .3), 2.4 * math.sin(i * 2 + t * .3), -z + 3), .6, 'hair', .3, parts=2)
    return frames('a plait of black hair', 4, build)


# ------------------------------------------------------------------ Wolf's Jaws

def _jaws(m, open_, up, shake=0.0, k=3.7):
    """The head of the demonic wolf, straight up out of the ground, whoever stands there between its jaws. open_: degrees. up: how far out of the ground it is. Its eyes look back at whoever sent it."""
    with m.turned(place((shake, 1 - 54 * (1 - up), 1.5), x=90 + open_ * .5)):
        wolf_head(m, 'h', (0, 0, 0), k, WOLF_RED, open_, 1.05, 'slit', .1, ruff=True, teeth=7, seed=2)


@night
def wolf_jaws():
    """The jaws of the demonic wolf come up out of the dark under an enemy and shut. Frames 0 a dark spot, 3 wide open round them, 5 shut (that is the bite), 7 they hold. 4 blocks wide."""
    def build(m, f):
        up = (.05, .5, .9, 1, 1, 1.05, 1, 1)[f]
        _jaws(m, (62, 84, 100, 104, 70, 24, 27, 25)[f], up, (0, 0, 0, 0, 0, 0, 1.2, -.8)[f])
        m.flat('p', '@puddle', (34, 62, 78, 84, 80, 76, 74, 74)[f], .12)
        splash(m, 's', (0, 0, 0), 25, 12, min(1, f / 6), 14, seed=11)
    return frames("the wolf's jaws", 8, build)


@night
def wolf_jaws_eat():
    """They have eaten, or let go: the jaws sink back into the dark. Frames 0 to 5."""
    def build(m, f):
        t = f / 5
        _jaws(m, 25 + 22 * math.sin(math.pi * t) - 14 * t, 1 - 1.12 * ease(0, 1, t), math.sin(f * 2.2) * .8)
        m.flat('p', '@puddle', 74 * (1 - .7 * t), .12)
    return frames('the jaws sink', 6, build)


@night
def wolf_howl():
    """The howl out of the jaws: rings of dark and crimson that run upward and outward. Frames 0 to 6, played at the bite."""
    def build(m, f):
        t = f / 6
        for i in range(4):
            q = max(0, min(1, t * 1.3 - i * .1))
            k = math.sin(math.pi * q)
            m.ring_of(f'r{i}', (0, 10 + 34 * q, 0), 6 + 40 * q, .5 + 1.8 * k, .5 + 1.4 * k, 'crimson_glow' if i % 2 else 'shadow', 24, (.1 * i, 1, .06))
        for i in range(10):
            d = polar(i / 10, 1)
            m.ray(f'a{i}', d * (8 + 30 * t) + V((0, 14 + 20 * t, 0)), d * (16 + 46 * t) + V((0, 20 + 30 * t, 0)), 2.8 * math.sin(math.pi * min(1, .1 + t * .9)) + .05, 'shadow_thin', .6, (0, 1, 0), parts=2)
    return frames('the howl of the wolf', 7, build)


# ------------------------------------------------------------------ the Sword of Darkness

@night
def sword():
    """The Sword of Darkness: bone, with strange patterns that light up one after the other. It stands with its point up, the middle of its grip at the pivot, its flat to the front."""
    m = Thing('the Sword of Darkness')
    bone_sword(m, 's', (0, 0, 0))
    return m


@night
def sword_drawn():
    """It is drawn from the depths of the darkness: a black pool opens in the air, the hilt comes out of it, then the whole blade. Frames 0 to 9 (1 second); the grip ends at the pivot."""
    def build(m, f):
        t = f / 9
        out = ease(.1, .95, t)
        o = math.sin(math.pi * min(1, .1 + t * .86))
        c = V((0, 48, 0))
        with m.turned(place((0, 0, 0), y=0)):
            bone_sword(m, 's', (0, 49 * (1 - out), 0), dark=.4 + .6 * out)
        r = 13 * o + .3
        n = 20
        for q, (rr, look, w) in enumerate(((1.0, 'water', 5.0), (1.24, 'water_edge', .8), (.62, 'void', 6.4))):
            for i in range(n):
                a, b = i / n, (i + 1) / n
                p0, p1 = c + polar(a, r * rr, .3 * q), c + polar(b, r * rr, .3 * q)
                m.slab(f'p{q}{i}', p0, p1, w * o + .04, .5, (0, 1, 0), look, ext=.4 * o)
        for i in range(10):
            d = polar(i / 10, 1)
            m.ray(f'd{i}', c + d * r * .9, c + d * r * (1.0 + .3 * o) - V((0, 5 + 9 * o * (.6 + .5 * math.sin(i * 2)), 0)), 3 * o + .05, 'water', .7, d, parts=2)
    return frames('the Sword of Darkness is drawn', 10, build)


@night
def sword_swing():
    """The swing itself: a wide black arc in front of you with crimson along its edge. Frames 0 to 4; the wave (water/sword_wave) starts at 2."""
    def build(m, f):
        t = f / 4
        k = math.sin(math.pi * min(1, .2 + t * .8))
        with m.turned(place((0, 20, 0), z=-14, y=(-46, -20, 8, 30, 44)[f])):
            crescent(m, 'a', (0, 0, 6), 36, 9 * k + .3, 'shadow', 'crimson_light', 1.2 * k + .2, normal=(0, 1, 0), up=(0, 0, -1), span=.42, n=18, edge_w=.12, inner='water_edge')
            crescent(m, 'b', (0, -2.4, 10), 33, 5 * k + .2, 'shadow_thin', None, .8 * k + .1, normal=(0, 1, 0), up=(0, 0, -1), span=.36, n=12)
    return frames('a swing of the Sword of Darkness', 5, build)


MEANINGS = {'rest': 'Eternal Rest: whoever is in the wave sleeps', 'despair': 'Despair: every good effect ends', 'destruction': 'Destruction: wards break'}


for _i, (_n, _s) in enumerate(MEANINGS.items()):
    def _meaning(i=_i, n=_n, s=_s):
        def build(m, f):
            t = f / 6
            k = math.sin(math.pi * min(1, .12 + t * .88)) ** .7
            if n == 'rest':                                            # a lily that lies down under a low moon
                phase(m, 'm', (0, 9, 1), 6.4 * k + .1, .18, 'crimson_glow', 'shadow', 1.0, rows=12)
                m.limb('s', [(0, -8, 0), (.6 + 2 * t, -2, 0), (2 + 6 * t, 3 - 5 * t, -1)], .5, .35, 'stem', 5, n=4)
                m.petals('p', (2 + 6 * t, 3 - 5 * t, -1), (.4 + t, .9 - t, -.5), 5.4 * k, 6, '@lily_petal', .62, cup=.3)
            elif n == 'despair':                                       # a crown of light that is let fall and goes dark
                m.ring_of('r', (0, 8 - 14 * ease(.2, 1, t), 0), 6, 1.6, .7, 'letter_dim', 14, (.25 * t, 1, .1))
                for i_ in range(7):
                    p = polar(i_ / 7, 6, 8 - 14 * ease(.2, 1, t))
                    m.ray(f'c{i_}', p, p * (1.12, 1, 1.12) + V((0, 5.5 * (1 - .7 * t), 0)), 1.9, 'letter_dim' if i_ % 2 else 'shadow_edge', .5, polar(i_ / 7, 1), parts=2)
                for i_ in range(9):
                    m.slab(f'd{i_}', polar(i_ / 9 + .03, 5, 6 - 18 * t * (.6 + .05 * i_)), polar(i_ / 9 + .03, 5, 3 - 18 * t * (.6 + .05 * i_)), .6, .4, polar(i_ / 9, 1), 'water')
            else:                                                      # a ward that breaks into splinters
                shards(m, 'h', 22, (0, 2, 0), 5, 17, ('shadow', 'crimson_light', 'crimson_glow'), ease(0, 1, t), (1.4, 4), 6)
                rays(m, 'y', (0, 2, 0), 12, 2, 4 + 16 * t, 1.6 * k, 'crimson_light', seed=3)
        return frames(s, 7, build)
    add(night, 'sword_' + _n, _meaning, f'Sequence 1, one of the three meanings of a swing. {_s}. Frames 0 to 6, played over whoever is struck.')


# ------------------------------------------------------------------ Nightfall

@night
def nightfall():
    """Nightfall: the crimson moon goes up over you while the sky folds down round it like two black wings. Frames 0 to 9, 9 blocks high."""
    def build(m, f):
        t = f / 9
        y = 24 + 84 * ease(0, .85, t)
        r = 6 + 15 * ease(0, .8, t)
        ball(m, 'm', (0, y, 0), r, '@moon_skin', 16, 8)
        m.panel('g', (0, y, 1), (0, 1, 0), (0, 0, -1), r * 5, r * 5, '@moon_glow', '@moon_glow')
        for s in (-1, 1):
            for i in range(6):                                         # curtains of night that fall to both sides
                a = s * (i + .5) / 12
                h = 96 * ease(.1 + i * .04, .75 + i * .04, t) + 1
                p = polar(a, 58, y + 20)
                m.panel(f'c{s}{i}', p - V((0, h / 2, 0)), (0, 1, 0), polar(a, 1), 31.4, h, ('@night_wall', i / 6, 1, i / 6 + .5, 0), ('@night_wall', i / 6 + .5, 1, i / 6, 0))
    return frames('night falls', 10, build)


@night
def night_moon():
    """The crimson moon that stands over a place where night has fallen, 6 blocks wide, its light round it. Hang it high, front down or to whoever looks."""
    m = Thing('the crimson moon')
    ball(m, 'm', (0, 0, 0), 46, '@moon_skin', 20, 10)
    for i in range(2):
        m.panel(f'g{i}', (0, 0, 2 + i), (0, 1, 0), (0, 0, -1), 190 + i * 60, 190 + i * 60, '@moon_glow', '@moon_glow')
    return m


@night
@looks('g')
def lamp_spark():
    """What a lamp is while night has fallen: a crimson spark in a cage of shadow. Frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        m.stud('s', (0, 1.4 + .2 * math.sin(t), 0), .8 + .15 * math.cos(t), 'crimson_light')
        for i in range(6):
            p = polar(i / 6, 2.6)
            m.limb(f'c{i}', [p, p * 1.25 + V((0, 2.4, 0)), V((0, 5.2, 0))], .34, .2, 'shadow', 4, n=3)
    return frames('a lamp burned down to a spark', 4, build)


# ------------------------------------------------------------------ Eternal Rest

@night
def rest_bed():
    """Eternal Rest: somebody lies down on a black bier among pale lilies that open round them. 2.6 blocks long to the front, frames 0 to 6 the flowers grow, then it stays."""
    def build(m, f):
        t = ease(0, 1, f / 6)
        rnd = np.random.RandomState(6)
        h = 5.4 * ease(0, .5, f / 6) + .2
        m.brick('a', (-9.5, 0, -21), (9.5, h * .3, 21), 'stone_dark')
        m.brick('b', (-8, h * .3, -19.4), (8, h * .72, 19.4), 'stone')
        m.brick('c', (-9, h * .72, -20.4), (9, h, 20.4), 'stone_dark')
        m.brick('v', (-7.6, h, -19), (7.6, h + .35, 19), 'gown')
        for s in (-1, 1):
            m.slab(f'e{s}', (s * 8.4, h + .1, -19.6), (s * 8.4, h + .1, 19.6), .5, .5, (0, 1, 0), 'silver')
            m.slab(f'g{s}', (-8.4, h + .1, s * 19.6), (8.4, h + .1, s * 19.6), .5, .5, (0, 1, 0), 'silver')
        for i in range(22):
            a = i / 22
            p = polar(a, 1) * (12.4 + 3 * rnd.rand(), 0, 23.6 + 3 * rnd.rand())
            k = ease(rnd.rand() * .4, .6 + rnd.rand() * .4, t)
            top = p * (1 - .08) + V((0, (6 + 5 * rnd.rand()) * k + .3, 0))
            m.limb(f's{i}', [p, lerp(p, top, .6) + polar(a, .8), top], .32, .24, 'stem', 4, n=2)
            m.petals(f'p{i}', top, unit(polar(a, .8) + V((0, .8, 0))), 3.6 * k + .1, 5, '@lily_petal', .5 + .25 * rnd.rand(), cup=.25, parts=1, seed=i)
    return frames('a bier among lilies', 7, build)


@night
def rest_moon():
    """Over whoever rests for good: a crescent that hangs like a lamp, very still, threads of silver under it. Frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        crescent(m, 'c', (0, 6, 0), 6.0, 3.4, 'silver', 'letter', 1.2, up=(0, -1, 0), span=.56, n=14)
        for i in range(5):
            x = (i - 2) * 2.3
            y = 1.0 + abs(i - 2) * 1.1
            m.slab(f't{i}', (x, y, 0), (x, y - 4.6 + abs(i - 2) * 1.2, 0), .16, .16, (0, 0, -1), 'letter_dim')
            m.stud(f'd{i}', (x, y - 5 + abs(i - 2) * 1.2 + .15 * math.sin(t + i), 0), .5, 'letter')
    return frames('the moon over a sleeper', 4, build)


# ------------------------------------------------------------------ Reap

@night
def night_scythe():
    """The black scythe, the Uniqueness of the Pathway, upright; a hand holds it at the pivot. Its rags move: frames glide."""
    def build(m, f):
        scythe(m, 's', (0, 0, 0), sway=f / 4 * TAU)
    return frames('the night scythe', 4, build)


@night
def reap_windup():
    """The scythe is lifted for a second and the light goes into it: thin crimson and pale lines run to its edge from everywhere. Frames 0 to 7, over your head."""
    def build(m, f):
        t = f / 7
        with m.turned(place((0, 26, 4), z=-18 - 34 * ease(0, .8, t), x=16 * ease(0, .8, t))):
            scythe(m, 's', (0, 0, 0), k=1.15, sway=t * 5)
        rnd = np.random.RandomState(4)
        for i in range(18):
            d = unit(rnd.rand(3) * 2 - 1)
            q = (t * 1.6 + rnd.rand()) % 1
            p = V((-14, 66, 4)) + d * 54 * (1 - q)
            m.ray(f'l{i}', p, p + d * 14 * (1 - q) + d * .2, 1.0 * math.sin(math.pi * q) + .03, 'crimson_light' if i % 3 else 'letter', .3, np.cross(d, (.3, 1, .2)), parts=2)
    return frames('the scythe is lifted', 8, build)


@night
def reap():
    """Reap: the scythe goes once round, a half circle of night. A flat black blade 3 blocks from the middle that sweeps to the front; the game plays it larger (up to 48 blocks). Frames 0 to 6; at 3 it is in front."""
    def build(m, f):
        a = (-78, -58, -30, 2, 34, 60, 78)[f]
        k = (.5, .85, 1, 1, .95, .7, .3)[f]
        with m.turned(place((0, 12, 0), y=-a)):
            crescent(m, 'a', (0, 0, 0), 40, 15 * k, 'shadow', 'crimson_light', 1.6 * k + .1, normal=(0, 1, 0), up=(0, 0, -1), span=.36, n=22, edge_w=.07, inner='shadow_edge')
            crescent(m, 'b', (5 * k, -.4, 3), 33, 10 * k, 'shadow_thin', None, 1.0, normal=(0, 1, 0), up=(-.35, 0, -1), span=.32, n=14)
            crescent(m, 'd', (0, .8, 0), 45, 1.0 * k + .05, 'crimson_glow', None, .7, normal=(0, 1, 0), up=(0, 0, -1), span=.3, n=14)
            for i in range(7):
                b = (i - 3) * .045
                p = polar(b, 47)
                m.ray(f'r{i}', p, p * 1.16 + V((0, 2 * math.sin(i * 2), 0)), 2.6 * k, 'shadow_thin', .5, (0, 1, 0), parts=2)
    return frames('one swing of the night scythe', 7, build)


@night
def reaped():
    """On somebody who was reaped: the crimson line stands across them a moment longer, then the upper half slides off as shadow. As big as a person, frames 0 to 5."""
    def build(m, f):
        t = f / 5
        k = math.sin(math.pi * min(1, .35 + t * .65))
        m.slab('l', (-13 - 9 * t, 19 - 3 * t, -1), (13 + 9 * t, 16 + 3 * t, -1), .9 * k + .05, .9 * k + .05, (0, 0, -1), 'crimson_light')
        with m.turned(place((5 * t, -4 * t, 0), z=-26 * t, about=(0, 18, 0))):
            m.brick('b', (-4.4, 18.4, -2.4), (4.4, 24.4, 2.4), 'shadow_thin')
            m.brick('h', (-4.4, 24.4, -4.4), (4.4, 32.4, 4.4), 'shadow_thin')
            for s in (-1, 1):
                m.brick(f'a{s}', (s * 6.4 - 2.2, 15, -2.4), (s * 6.4 + 2.2, 24.4, 2.4), 'shadow_thin')
        for i in range(10):
            m.stud(f'd{i}', ((i - 4.5) * 2.4 + 3 * t, 18 - 14 * t * t * (.6 + .08 * i), -2), .7 * (1 - .6 * t), 'crimson_glow' if i % 2 else 'shadow')
    return frames('reaped', 6, build)


# ------------------------------------------------------------------ the Destination of All Things

@night
def destination():
    """The darkness that everything ends in: a ball with nothing in it, a thin crimson light round its edge as round a moon that covers the sun, lines that fall into it. 8 blocks wide; let it grow from 4 to 24. Frames glide."""
    def build(m, f):
        t = f / 6
        ball(m, 'b', (0, 0, 0), 62, 'void', 20, 10)
        for i in range(3):                                             # rings of what falls in
            q = (i / 3 + t / 3) % 1
            r = 66 + 34 * (1 - q)
            m.ring_of(f'r{i}', (0, 0, 0), r, .5 + 1.6 * q, 1.2, 'crimson_glow' if i else 'crimson_light', 36, (.32, 1, .18 - .1 * i))
        rnd = np.random.RandomState(8)
        for i in range(26):
            d = unit(rnd.rand(3) * 2 - 1)
            q = (rnd.rand() + t) % 1
            side = unit(np.cross(d, (.2, 1, .3)))
            p0, p1 = d * (108 - 46 * q) + side * 26 * (1 - q), d * (90 - 30 * q) + side * 8 * (1 - q)
            m.ray(f'l{i}', p1, p0, 3.4 * math.sin(math.pi * q) + .05, 'shadow_edge' if i % 3 else 'crimson_glow', 1, side, parts=2)
    return frames('the destination of all things', 6, build)


@night
def destination_eats():
    """Something vanishes into it: a light, a shot, a ward: it is drawn out into a thread and gone. Frames 0 to 5, toward the front."""
    def build(m, f):
        t = f / 5
        z = -26 * ease(0, 1, t)
        m.ray('a', (0, 0, z * .5), (0, 0, z - 6 - 14 * math.sin(math.pi * t)), 4.6 * (1 - t) + .05, 'letter', 3 * (1 - t) + .05, (0, 1, 0), parts=4)
        m.ray('b', (0, 0, z * .5), (0, 0, z * .5 + 5 * (1 - t) + .1), 4.6 * (1 - t) + .05, 'letter', 3 * (1 - t) + .05, (0, 1, 0), parts=2)
        for i in range(8):
            p = polar(i / 8, 5 * (1 - t) + .2)
            p = V((p[0], p[2], z * (.4 + .07 * i)))
            m.ray(f'c{i}', p, p * (.5, .5, 1) + V((0, 0, -7)), 1.2 * (1 - t) + .03, 'shadow_edge', .3, parts=2)
    return frames('something is swallowed', 6, build)
