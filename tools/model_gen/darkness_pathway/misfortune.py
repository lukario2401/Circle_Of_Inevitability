"""Shelf 'misfortune': key 6. The black star, the hand that closes, ground where everything goes wrong, the black horse, and the disasters up to the falling moon."""
import math

import numpy as np

import textures  # noqa: F401  (first: the pictures need it)
from common import HORSE_RED, bone_sword, crescent, crooked_star, dark_cloth, drops, horse, pool, rays, rider, scatter, shards, splash, water_arm
from kit import TAU, Thing, V, add, ball, ease, frames, front_to, lathe, lerp, lid, looks, place, polar, pose, shelf, states, through, unit  # noqa: F401

misfortune = shelf('misfortune')


# ------------------------------------------------------------------ the black star

@misfortune
@looks('gs')
def black_star():
    """Curse of Misfortune: a small crooked black star over somebody's head, crimson along its edges, that turns a little and drips bad luck. Frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        crooked_star(m, 's', (0, 5, 0), 5.0, 'shadow', 1.4, spin=.05 * math.sin(t), rim='misfortune_dark', core='misfortune')
        for i in range(4):
            q = (f / 4 + i / 4) % 1
            x = (i - 1.5) * 1.9
            m.stud(f'd{i}', (x, 1.5 - 9 * q, 0), .55 * math.sin(math.pi * q) + .04, 'misfortune' if i % 2 else 'shadow')
        m.panel('g', (0, 5, .9), (0, 1, 0), (0, 0, -1), 17, 17, '@dark_glow', '@dark_glow')
    return frames('a black star', 4, build)


@misfortune
@looks('g')
def star_comes():
    """The black star appears: a hairline crack in the air, out of which it unfolds. Frames 0 to 5, then black_star."""
    def build(m, f):
        t = f / 5
        k = ease(.25, 1, t)
        crooked_star(m, 's', (0, 5, 0), 5.0 * k + .15, 'shadow', 1.4 * k + .05, spin=.4 * (1 - k), rim='misfortune_dark', core='misfortune')
        g = math.sin(math.pi * min(1, .15 + .85 * t))
        m.crack('c', [(1.6, 15, .4), (-1.2, 10.5, .4), (1.0, 6, .4), (-1.4, 1, .4), (.8, -5, .4)], 1.4 * g + .03, 'misfortune_light', .4)
    return frames('a black star appears', 6, build)


@misfortune
def star_catching():
    """Sequence 3: it is catching: small black stars jump off the great one to whoever comes near. Frames 0 to 5."""
    def build(m, f):
        t = f / 5
        for i in range(5):
            d = polar(i / 5 + .06, 1)
            p = d * (4 + 30 * t) + V((0, 5 + 13 * math.sin(math.pi * t) - 6 * t, 0))
            k = math.sin(math.pi * min(1, .2 + .7 * t))
            crooked_star(m, f's{i}', tuple(p), 2.6 * k + .1, 'shadow', .8, normal=unit(d + V((0, .2, 0))), spin=t * .1, rim='misfortune_dark')
            m.ray(f'r{i}', p, p - d * 9 * k - V((0, 6 * math.cos(math.pi * t) * k, 0)) + V((0, .01, 0)), 1.0 * k, 'misfortune_thin', .3, (0, 1, 0), parts=2)
    return frames('it is catching', 6, build)


# ------------------------------------------------------------------ Let It Happen

@misfortune
def star_falls():
    """Let It Happen: the black star falls on the head of whoever has it, grows on its way and breaks there. The pivot is their head. Frames 0 to 8; at 5 it strikes."""
    def build(m, f):
        t = f / 8
        fall = ease(0, .625, t) ** 2
        after = ease(.625, 1, t)
        y = 26 * (1 - fall)
        r = (5 + 5 * fall) * (1 - .96 * after)
        crooked_star(m, 's', (0, y + r * .5, 0), r + .1, 'shadow', 2.4 * (1 - .9 * after), spin=.12 * fall, rim='misfortune_dark', core='misfortune')
        m.ray('t', (0, y + r, 0), (0, y + r + 22 * math.sin(math.pi * min(1, .1 + fall * .9)) * (1 - after) + .3, 0), 5 * (1 - after) + .05, 'misfortune_thin', 1.5 * (1 - after) + .04, parts=3)
        shards(m, 'h', 18, (0, 1, 0), 1, 22, ('shadow', 'misfortune', 'misfortune_light'), after + .001, (.1 + 1.2 * min(1, 4 * after), .2 + 2.6 * min(1, 4 * after)), 4, up=.2)
        k = math.sin(math.pi * after)
        m.ring_of('r', (0, .5, 0), 3 + 17 * after, 1.2 * k + .03, 1.4 * k + .03, 'misfortune_light', 22)
    return frames('the black star falls', 9, build)


@misfortune
def hand_closes():
    """You close your hand, and it happens: a dark hand with a thread of fate in it that closes and pulls it through. Frames 0 to 5; at 3 the thread snaps."""
    def build(m, f):
        c = (0, .2, .6, 1, 1, .95)[f]
        t = ease(.5, 1, f / 5)
        m.fist('h', (0, 0, 2), (0, .85, -.55), (0, .5, .85), 8.5, 'shadow', c, 1.2 - .4 * c, 1, 'misfortune')
        m.limb('a', [(0, -8, 5), (0, -.4, 2.2)], 2.6, 2.1, 'shadow', 8, n=2)
        for s in (-1, 1):
            a = V((s * 2.0, 5.2, -1.4))
            pts = through([a, a + V((s * 6, 1.5 * math.sin(f) - 5 * t, -1)), a + V((s * (13 - 4 * t), 1 - 10 * t, -1.5))], 5)
            m.tube(f't{s}', pts, .32, 'misfortune_light', 4)
        k = math.sin(math.pi * ease(.45, 1, f / 5))
        rays(m, 'r', (0, 5.4, -1.6), 10, 1, 3 + 7 * k, .8 * k + .03, 'misfortune_light', seed=6)
    return frames('a hand closes', 6, build)


@misfortune
def thread_snaps():
    """The thread of somebody's luck snaps: two ends that whip back. Frames 0 to 5 over their head."""
    def build(m, f):
        t = f / 5
        for s in (-1, 1):
            a, b = V((s * 13, 2, 0)), V((s * .1, 2, 0))
            tip = lerp(b, a, .75 * ease(.2, .9, t)) + V((0, 6 * math.sin(math.pi * t) * s, 4 * math.sin(math.pi * t)))
            m.tube(f't{s}', through([a, lerp(a, tip, .5) + V((0, -2 * t, 0)), tip], 7), .36, 'misfortune_light', 5)
            m.stud(f'k{s}', tuple(tip), .3 + .9 * math.sin(math.pi * min(1, .1 + t)), 'letter')
        k = math.sin(math.pi * min(1, .2 + .8 * t))
        m.star('x', (0, 2, -.4), 6 * k, 'misfortune_light', 4, w=1.1 * k, thick=.3)
    return frames('the thread snaps', 6, build)


@misfortune
def mishap():
    """A mishap for somebody: three small black strokes and a crooked line jump up over them like in a drawing. States 0 to 3."""
    def build(m, f):
        rnd = np.random.RandomState(11 + f)
        pts = [V((-7 + 2.8 * i, 3 + (2.6 if i % 2 else -2.2) + rnd.rand(), 0)) for i in range(6)]
        for i in range(5):
            m.slab(f'z{i}', pts[i], pts[i + 1], 1.1, .8, (0, 0, -1), 'misfortune' if f % 2 else 'misfortune_light', ext=.4)
        for i in range(3):
            x = (i - 1) * 4.4 + rnd.rand()
            m.fang(f's{i}', (x, 8 + rnd.rand(), 0), (x * .06, 1, 0), 5 + 2 * rnd.rand(), 1.4, 'shadow', parts=2)
    return states('a mishap', 4, build)


# ------------------------------------------------------------------ Ill-Fated Ground

@misfortune
def ill_ground():
    """Ill-Fated Ground: a dull stain with a crooked star in its middle and cracks that go nowhere, 8 blocks wide. The game plays it larger. It lies flat."""
    m = Thing('ground where everything goes wrong')
    m.flat('g', '@ill_ground', 128, .1)
    return m


@misfortune
def ill_star():
    """The crooked star over the middle of the Ill-Fated Ground: it stands on one point, turns the wrong way and leans. 2 blocks, frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        with m.turned(place((0, 0, 0), z=9 * math.sin(t), y=20 * math.cos(t))):
            crooked_star(m, 's', (0, 17, 0), 14, 'shadow', 2.4, rim='misfortune_dark', core='misfortune', uneven=.42)
        for i in range(6):
            q = (f / 4 + i / 6) % 1
            p = polar(i / 6, 6 + 14 * q, .6 + 5 * math.sin(math.pi * q))
            m.ray(f'r{i}', p, polar(i / 6 + .05, 10 + 14 * q, .4), 2.2 * math.sin(math.pi * q) + .05, 'misfortune_thin', .4, (0, 1, 0), parts=2)
    return frames('a crooked star', 4, build)


@misfortune
def goes_wrong():
    """What goes wrong over that ground: frame 0 an arrow that bends away, 1 a potion that has run out, 2 a pearl with a crack, 3 a rung that breaks. States."""
    def build(m, f):
        if f == 0:
            pts = through([(0, 0, 9), (0, .4, 3), (1.2, .8, -3), (5, 2.6, -7)], 7)
            for i in range(7):
                m.slab(f's{i}', pts[i], pts[i + 1], .8, .8, (0, 1, 0), 'wood', ext=.1)
            m.fang('p', tuple(pts[-1]), unit(pts[-1] - pts[-2]), 3, 1.8, 'iron', parts=1)
            for s in (-1, 1):
                m.slab(f'f{s}', (0, s * .5, 9), (0, s * 1.8, 11), .2, 2.6, (1, 0, 0), 'veil')
        elif f == 1:
            lathe(m, 'b', [(1.0, 9), (1.0, 6.4), (3.4, 4.6), (3.8, 2), (3.0, 0)], 'glass', 10)
            lid(m, 'c', (0, 0, 0), 3.0, 'glass', (0, -1, 0), 10)
            m.limb('k', [(0, 8.6, 0), (0, 10.4, 0)], 1.1, .9, 'wood', 6, n=1)
            m.flat('w', '@puddle', 12, .1)
            m.crack('x', [(1, 5.4, -2.9), (-.4, 3.6, -3.8), (.9, 1.2, -3.6)], .6, 'misfortune_light', .4)
        elif f == 2:
            ball(m, 'p', (0, 4, 0), 3.8, 'green_dark', 9, 5)
            m.crack('x', [(-1.8, 7.2, -2.0), (.3, 5, -3.7), (-.9, 3.2, -3.8), (1.4, .9, -2.4)], .8, 'misfortune_light', .5)
        else:
            for s in (-1, 1):
                m.brick(f'l{s}', (s * 6 - .8, 0, -.8), (s * 6 + .8, 14, .8), 'wood')
                with m.turned(place((s * 6, 7, 0), z=s * 28)):
                    m.slab(f'r{s}', (0, 0, 0), (-s * 5.6, 0, 0), 1.4, 1.2, (0, 0, -1), 'wood', ext=0)
                    m.fang(f'q{s}', (-s * 5.4, 0, 0), (-s, -.1, 0), 2.4, 1.2, 'wood', parts=1)
            m.brick('u', (-6, 11.4, -.6), (6, 12.6, .6), 'wood')
    return states('everything goes wrong', 4, build)


# ------------------------------------------------------------------ the Knight of Misfortune

@misfortune
def black_horse():
    """The horse of darkness without its rider, black with crimson in its mane, galloping to the front. Life size. Frames run in a ring."""
    return frames('a horse of darkness', 6, lambda m, f: horse(m, 'h', f / 6, HORSE_RED, seed=6))


def _knight(m, f, raise_):
    a = f / 6 * TAU
    horse(m, 'h', f / 6, HORSE_RED, seed=6, bridle='armour_edge')
    up = 1.4 * math.sin(a)
    with m.turned(place((0, up, 0))):
        hand = rider(m, 'r', a, 'armour', 'armour_edge', cloak='gown', head='armour', raise_=raise_, cloak_long=1.25)
        m.panel('v', (0, 42.6, -5.4), (0, 1, 0), (0, 0, -1), 4.6, 1.2, 'crimson_light')
        for s in (-1, 1):
            m.fang(f'k{s}', (s * 2.8, 45, -1.4), (s * .55, 1, .35), 7.5, 1.7, 'armour_edge', curl=(s * .5, 0, 1.5))
            m.fang(f'p{s}', (s * 5.4, 39.4, -.4), (s, .9, .2), 5.5, 2.4, 'armour_edge')
        bone_sword(m, 's', tuple(hand), way=unit(V((0, .25 + .7 * raise_, -1))), flat=(1, 0, 0), k=.92)


@misfortune
def knight():
    """The Knight of Misfortune on it, in black armour, the sword of bone in one hand. Life size, to the front. Frames gallop in a ring."""
    return frames('a Knight of Misfortune', 6, lambda m, f: _knight(m, f, .35))


@misfortune
def charge_trail():
    """What stays in the lane of a Black Charge: torn smoke with crimson in it, low over the ground, 4 blocks long to the back. Frames 0 to 6 it thins out."""
    def build(m, f):
        t = f / 6
        rnd = np.random.RandomState(9)
        for i in range(30):
            z = 64 * rnd.rand()
            x = (rnd.rand() - .5) * 26 * (1 + .6 * t)
            y = 2 + 26 * rnd.rand() * (.6 + .6 * t)
            w = (3 + 4 * rnd.rand()) * (1 - .92 * t)
            m.ray(f'r{i}', (x, y, z - 8), (x * 1.2, y + 3 * t, z + 6 + 9 * rnd.rand()), w, ('shadow_thin', 'shadow', 'misfortune_thin')[i % 3], .6 * (1 - .9 * t), (0, 1, 0) if i % 2 else (1, 0, 0), parts=2)
    return frames('where a Knight rode', 7, build)


@misfortune
def trembles():
    """The ground trembles before a Knight rides: rings of dust and pebbles that hop. Frames glide."""
    def build(m, f):
        for i in range(24):
            a, r = i * 2.39996, 6 + 34 * ((i * 11) % 24) / 24
            h = 3.4 * abs(math.sin(f / 4 * math.pi + i * 1.3))
            s = .7 + .5 * math.sin(i * 2.1)
            p = V((r * math.cos(a), h + s, r * math.sin(a)))
            m.brick(f'p{i}', p - s, p + s, 'stone_dark' if i % 3 else 'earth')
        for q in range(3):
            k = (q + f / 4) / 3
            m.ring_of(f'r{q}', (0, .5, 0), 6 + 36 * k, 2.2 * math.sin(math.pi * k) + .05, .4, 'shadow_thin', 26)
    return frames('the ground trembles', 4, build)


@misfortune
def hoof_marks():
    """Two hoof prints that smoulder crimson, flat on the ground, 1 block long to the front."""
    m = Thing('hoof prints')
    for s in (-1, 1):
        m.panel(f'p{s}', (s * 2.9, .12, s * 3.6), (0, 0, -1), (0, 1, 0), 6, 6, '@hoof_print', None)
    return m


@misfortune
def ridden_down():
    """Somebody is ridden down: black hooves over them, a blow from above. Frames 0 to 5."""
    def build(m, f):
        t = f / 5
        for i in range(4):
            q = max(0.0, min(1.0, 1.5 * t - .14 * i))
            y = 24 * (1 - ease(0, .6, q)) + 1
            k = 1 - ease(.7, 1, q) * .95
            x, z = (-3.4, 3.2, -3.0, 3.6)[i], (3, -1, -6, -10)[i]
            m.limb(f'l{i}', [(x, y + 15 * k, z + 6), (x, y + 6 * k, z + 1), (x, y + 2 * k, z)], 2.2 * k, 1.4 * k, 'shadow', 6, n=2)
            m.brick(f'h{i}', (x - 1.9 * k, y, z - 2.3 * k), (x + 1.9 * k, y + 2.2 * k, z + 1.7 * k), 'iron')
            g = math.sin(math.pi * ease(.45, 1, q))
            m.ring_of(f'r{i}', (x, .6, z), 1 + 9 * ease(.4, 1, q), 1.1 * g + .03, .6 * g + .03, 'misfortune_light', 14)
    return frames('ridden down', 6, build)


@misfortune
def steps_out():
    """Your Misfortune Is Me: a tear in the dark beside somebody, out of which half of a black knight leans and strikes with a sword of bone. Frames 0 to 7; at 4 the blow, then the tear shuts."""
    def build(m, f):
        o = (.1, .6, 1, 1, 1, .8, .35, .04)[f]
        out = (0, .15, .55, .8, 1, .7, .2, 0)[f]
        swing = (0, 0, 0, .1, 1, 1, .8, .6)[f]
        n = 9
        for i in range(n):                                             # the tear: a tall slit of nothing with torn lips
            v = (i + .5) / n * 2 - 1
            w = 11 * o * (1 - v * v) ** .7 + .1
            m.slab(f'v{i}', (-w, 18 + v * 21, 4), (w, 18 + v * 21, 4), 42 / n * 1.04, .4, (0, 0, -1), 'void')
            for s in (-1, 1):
                m.fang(f'l{i}{s}', (s * w, 18 + v * 21, 3.8), (s, .3 * math.sin(i * 2), -.2), 3 + 3.5 * o * abs(math.sin(i * 1.7 + s)), 3.0 * o + .1, 'misfortune' if i % 3 == 0 else 'shadow_edge', parts=1)
        z = 7 - 13 * out
        k = .25 + .75 * min(1, out * 1.6)
        hand = lerp(V((-9, 33, z - 1)), V((3, 13, z - 13)), swing)
        with m.turned(place((0, 0, 0), x=0)):
            m.limb('b', [(0, 10, z + 7), (0, 21, z + 1), (0, 25, z - 1)], 4.2 * k, 4.4 * k, 'armour', 9, n=3)
            ball(m, 'h', (0, 30 * k + 25 * (1 - k), z - 3.5), 3.8 * k, 'armour', 9, 5, tall=1.1)
            m.panel('e', (0, 30.2 * k + 25 * (1 - k), z - 3.5 - 3.9 * k), (0, 1, 0), (0, 0, -1), 4.6 * k, 1.1 * k, 'crimson_light')
            for s in (-1, 1):
                m.fang(f'k{s}', (s * 2.6 * k, 32.5 * k + 25 * (1 - k), z - 2.5), (s * .6, 1, .3), 7 * k, 1.6 * k, 'armour_edge')
                ball(m, f'p{s}', (s * 5.6 * k, 24.6, z), 2.9 * k, 'armour_edge', 7, 4)
            el = lerp(V((-6, 24, z)), hand, .5) + V((-3, 0, 2))
            m.limb('a', [(-5.4, 24, z), tuple(el), tuple(hand)], 1.9 * k, 1.4 * k, 'armour', 7, n=4)
            m.limb('q', [(5.4, 24, z), (8 * k, 17, z - 2), (6 * k, 14, z - 8 * k)], 1.9 * k, 1.4 * k, 'armour', 7, n=4)
        way = unit(lerp(V((-.25, 1, .55)), V((.55, -.55, -.8)), swing))
        bone_sword(m, 's', tuple(hand), way=tuple(way), flat=tuple(unit(np.cross(way, (1, .1, .2)))), k=.8 * k, trail=False)
    return frames('your misfortune is me', 8, build)


# ------------------------------------------------------------------ the disasters

@misfortune
def grey_sky():
    """A Nation's Misfortune: a lid of grey cloud with a dull stain where the sun was, 12 blocks wide; hang it high and large. Flat, its light side down. Frames drift."""
    def build(m, f):
        t = f / 4 * TAU
        m.panel('s', (0, 6, 0), (0, 0, -1), (0, -1, 0), 190, 190, '@grey_sky', '@grey_sky')
        for i in range(18):
            a, r = i * 2.39996, 14 + 76 * math.sqrt(i / 18)
            c = V((r * math.cos(a) + 2 * math.sin(t + i), 1 + 2 * math.sin(i * 2), r * math.sin(a) + 2 * math.cos(t + i)))
            w = 24 + 14 * math.sin(i * 1.9)
            m.panel(f'c{i}', tuple(c), polar(i * .381, 1), (.1 * math.sin(i), -1, .1 * math.cos(i)), w, w * .8, '@dark_glow' if i % 2 else '@soft_glow', '@dark_glow' if i % 2 else '@soft_glow')
    return frames('a grey sky', 4, build)


@misfortune
def storm_cloud():
    """The Storm: a heavy black cloud with crimson light in its belly, 8 blocks wide. Frames roll; at 3 it is lit from inside."""
    def build(m, f):
        t = f / 4 * TAU
        for i in range(20):
            a, r = i * 2.39996, 44 * math.sqrt(i / 20)
            k = 15 * (1 - .5 * i / 20) + 2 * math.sin(t + i)
            c = V((r * math.cos(a), 5 * math.sin(i * 1.7) + 6 * (1 - i / 20), r * math.sin(a) * .8))
            ball(m, f'b{i}', tuple(c), k, 'cloud' if i % 3 else 'cloud_grey', 9, 5, .1, i, .62)
        for i in range(5):
            a = i * 1.4
            g = 1 if f == 3 else .35 + .2 * math.sin(t + i)
            m.panel(f'g{i}', (22 * math.cos(a) * (i > 0), -9.6, 18 * math.sin(a) * (i > 0)), (0, 0, -1), (0, -1, 0), 34 * g, 34 * g, '@moon_glow', '@moon_glow')
    return frames('a storm', 4, build)


@misfortune
def storm_bolt():
    """Crimson lightning out of the sky, 16 blocks high; it ends at the pivot, on whoever has the most Misfortune. States: 4 pictures that jump."""
    def build(m, f):
        rnd = np.random.RandomState(40 + f)
        n = 13
        pts = [V((0, 0, 0))]
        for i in range(1, n + 1):
            pts.append(V((pts[-1][0] * .6 + (rnd.rand() - .5) * 26 * (i / n) ** .4, 256 * i / n, pts[-1][2] * .6 + (rnd.rand() - .5) * 26 * (i / n) ** .4)))
        for i in range(n):
            m.slab(f'c{i}', pts[i], pts[i + 1], 1.7, 1.7, (0, 0, -1), 'bolt', ext=.4)
            m.slab(f'g{i}', pts[i], pts[i + 1], 4.6, 4.6, (0, 0, -1), 'bolt_thin', ext=.4)
        for i in (3, 5, 7, 9, 10):
            d = V((rnd.rand() - .5, -.45, rnd.rand() - .5))
            e = pts[i] + unit(d) * (26 + 22 * rnd.rand())
            q = lerp(pts[i], e, .5) + (rnd.rand(3) - .5) * 10
            m.slab(f'a{i}', pts[i], q, 1.3, 1.3, (0, 0, -1), 'bolt', ext=.2)
            m.ray(f'b{i}', q, e, 1.3, 'bolt', 1.0, (0, 0, 1), parts=2)
        rays(m, 'r', (0, 1.4, 0), 12, 2, 18 + 5 * rnd.rand(), 3, 'bolt', normal=(0, 1, 0), seed=f, spin=rnd.rand())
    return states('lightning', 4, build)


@misfortune
def quake():
    """The Quake: the ground breaks open in a long crack, slabs of earth and stone lift at its lips, crimson far below. 6 blocks long. Frames 0 to 6; at 3 it is open."""
    def build(m, f):
        t = f / 6
        o = ease(0, .5, t)
        rnd = np.random.RandomState(17)
        pts = [V((5 * math.sin(i * 1.9), .3, -46 + i * 11.5)) for i in range(9)]
        for i in range(8):
            c, d = (pts[i] + pts[i + 1]) / 2, pts[i + 1] - pts[i]
            w = 11 * o * math.sin(math.pi * (i + .6) / 8.4) + .2
            m.slab(f'v{i}', pts[i], pts[i + 1], w, .3, (0, 1, 0), 'void', ext=.5)
            m.slab(f'g{i}', lerp(pts[i], pts[i + 1], .1) + V((0, .25, 0)), lerp(pts[i], pts[i + 1], .9) + V((0, .25, 0)), w * .3, .2, (0, 1, 0), 'crimson_glow')
            for s in (-1, 1):
                k = 5 + 3 * rnd.rand()
                up = (26 + 14 * rnd.rand()) * o
                side = unit(np.cross(d, (0, 1, 0))) * s
                yaw = math.degrees(math.atan2(-d[0], -d[2]))
                at = c + side * (w / 2)
                with m.turned(place(tuple(at + V((0, -1.6 + 1.6 * o, 0))), y=yaw + 7 * math.sin(i * 3))):
                    e = 1 if (np.cross(unit(d * -1), (0, 1, 0)) @ side) > 0 else -1
                    with m.turned(place((0, 0, 0), z=up * e)):
                        m.brick(f's{i}{s}', (min(0, e * k * 1.7), -2.4, -5.4), (max(0, e * k * 1.7), .2, 5.4), ('stone', 'earth_dark', 'stone_dark')[(i + s) % 3])
                        m.brick(f't{i}{s}', (min(0, e * k * 1.7), .2, -5.4), (max(0, e * k * 1.7), .9, 5.4), 'grass_grey')
        for i in range(14):
            q = max(0.0, min(1.0, 1.2 * t - .2 * rnd.rand()))
            p = V((14 * (rnd.rand() - .5) + 20 * (rnd.rand() - .5) * q, 24 * math.sin(math.pi * q) * (.5 + rnd.rand() * .6) + .4, 80 * (rnd.rand() - .5)))
            s = (.8 + 1.4 * rnd.rand())
            m.brick(f'd{i}', p - s, p + s, 'stone' if i % 2 else 'earth')
    return frames('the ground breaks', 7, build)


@misfortune
def buried():
    """Catastrophe, the Quake: somebody is buried up to the neck: broken slabs that lean on them from all sides. Worn. Frames 0 to 3 they close, then stay."""
    def build(m, f):
        k = ease(0, 1, f / 3)
        for i in range(9):
            a = i / 9
            with m.turned(front_to(tuple(polar(a, 22 - 9 * k)), polar(a, 1))):
                with m.turned(place((0, -8 + 8 * k, 0), x=34 - 4 * math.sin(i * 2))):
                    h = 20 + 5 * math.sin(i * 2.7)
                    m.brick(f's{i}', (-6, -4, -2), (6, h, 2), ('stone', 'stone_dark', 'earth_dark')[i % 3])
                    m.brick(f'g{i}', (-6.2, h - .4, -2.2), (6.2, h + 1.0, 2.2), 'grass_grey' if i % 3 else 'earth')
        for i in range(10):
            a, r = i * 2.4, 8 + 12 * ((i * 7) % 10) / 10
            s = 1.6 + math.sin(i * 1.7)
            p = V((r * math.cos(a), s * .6 + (22 - r) * .7 * k, r * math.sin(a)))
            m.brick(f'r{i}', p - s, p + s, 'stone_pale' if i % 2 else 'earth_dark')
    return frames('buried up to the neck', 4, build)


@misfortune
def flood():
    """The Flood of a grey nation: a brown and grey wave, two blocks high, with branches and planks in it, 6 blocks wide, coming to the front. Frames roll."""
    def build(m, f):
        t = f / 4 * TAU
        for i in range(12):
            x0, x1 = -48 + i * 8, -40 + i * 8
            rows = [(26, 8), (30, 0), (29, -6), (22, -9), (12, -6), (0, -10)]
            grid = []
            for y, z in rows:
                grid.append([V((x, y * (1 + .1 * math.sin(t + x * .16)), z + 2.4 * math.sin(t + x * .2 + y * .1))) for x in (x0, x1)])
            for q in range(5):
                a, b, c, d = grid[q][0], grid[q][1], grid[q + 1][0], grid[q + 1][1]
                mid, up = (a + b + c + d) / 4, unit((a + b) / 2 - (c + d) / 2)
                n = unit(np.cross(up, V((1, 0, 0)))) * -1
                n = n if n[2] < 0 or q == 0 else -n
                m.panel(f'w{i}{q}', tuple(mid), up, n, 8.3, float(np.linalg.norm((a + b) / 2 - (c + d) / 2)) * 1.1, 'sea' if q > 1 else 'sea_thin', 'sea')
            m.panel(f't{i}', ((x0 + x1) / 2, 25, 26), (0, 0, -1), (0, 1, 0), 8.2, 38, 'sea', None)
            m.stud(f'f{i}', ((x0 + x1) / 2, 30 + 2 * math.sin(t + i * 1.3), -4), 2.6, 'mist_pale')
        for i in range(5):
            x = -38 + 19 * i
            with m.turned(place((x, 24 + 2 * math.sin(t + i), -6), z=30 * math.sin(i * 2), y=40 * math.cos(i * 3))):
                m.limb(f'b{i}', [(-9, 0, 0), (0, 1, 0), (9, -1, 1)], 1.1, .6, 'bark', 5, n=2)
    return frames('a flood', 4, build)


@misfortune
def drought():
    """The Drought: ground that has torn into plates, a dead bush, air that shimmers. 6 blocks wide, frames shimmer."""
    def build(m, f):
        t = f / 4 * TAU
        m.flat('g', '@dry_ground', 96, .12)
        for i in range(10):
            a, r = i * 2.39996, 8 + 32 * math.sqrt(i / 10)
            x, z = r * math.cos(a), r * math.sin(a)
            for q in range(3):
                y0 = 2 + 10 * q
                m.slab(f'h{i}{q}', (x + 1.2 * math.sin(t + y0 * .4 + i), y0, z), (x + 1.2 * math.sin(t + (y0 + 9) * .4 + i), y0 + 9, z), 1.8, .3, (0, 0, -1), 'sun_thin')
        for i in range(7):
            d = polar(i / 7, 1, 1.4 + .5 * math.sin(i * 2))
            m.limb(f'b{i}', [(20, 0, 14), tuple(V((20, 0, 14)) + d * 4 + V((0, 1, 0))), tuple(V((20, 0, 14)) + d * 8)], .6, .15, 'bark', 4, n=3)
    return frames('a drought', 4, build)


@misfortune
def winter():
    """The long winter: whoever stands still freezes: ferns of frost round their feet, spikes of ice that climb. Worn. Frames 0 to 5 it grows; 5 stays."""
    def build(m, f):
        t = ease(0, 1, f / 5)
        m.flat('g', '@frost_fern', 14 + 40 * t, .12)
        for i in range(16):
            a = i * .3819
            r = 7 + 9 * ((i * 5) % 16) / 16
            h = (9 + 13 * ((i * 7) % 16) / 16) * ease(((i * 3) % 16) / 40, .6 + ((i * 3) % 16) / 40, t) + .2
            m.fang(f's{i}', tuple(polar(a, r)), unit(polar(a, -.16 + .4 * (i % 3 == 0), 1)), h, 3.4 * min(1, h / 8) + .1, 'ice_solid' if i % 3 else 'frost', parts=2)
        for i in range(8):
            a = i / 8
            m.crack(f'c{i}', [polar(a, 6.2, 1) * (1, 1, .8), polar(a + .02, 6.0, 1 + 10 * t) * (1, 1, .8), polar(a - .02, 6.2, 1 + 19 * t) * (1, 1, .8)], 1.5, 'frost', .6, normal=polar(a, 1))
    return frames('the long winter', 6, build)


@misfortune
def snow_wind():
    """The long winter, the wind: snow in long rags across 4 blocks. Frames glide."""
    def build(m, f):
        rnd = np.random.RandomState(21)
        for i in range(26):
            q = (rnd.rand() + f / 5) % 1
            y, z = 40 * rnd.rand(), 60 * (rnd.rand() - .5)
            x = 40 - 80 * q
            k = math.sin(math.pi * q)
            if i % 2:
                m.stud(f's{i}', (x, y + 4 * math.sin(q * 6 + i), z), .8 * k + .05, 'letter')
            else:
                m.ray(f'r{i}', (x, y, z), (x + 14 + 9 * rnd.rand(), y + 2, z), 1.5 * k + .05, 'mist_pale', .3, (0, 1, 0), parts=2)
    return frames('a wind with snow', 5, build)


@misfortune
def withered():
    """Fields wither: grey dead grass where something grew, 1 block. It stands on the ground."""
    m = Thing('withered grass')
    rnd = np.random.RandomState(8)
    for i in range(24):
        a, r = i * 2.39996, 6.5 * math.sqrt((i + .5) / 24)
        p = V((r * math.cos(a), 0, r * math.sin(a)))
        lean = V((math.cos(a * 1.7), 0, math.sin(a * 1.7))) * (2 + 4 * rnd.rand())
        h = 5 + 8 * rnd.rand()
        m.ray(f'g{i}', p, p + lean * .4 + V((0, h * .75, 0)), 1.0, ('grass_grey', 'ash', 'petal_dead')[i % 3], .4, unit(lean), parts=1, end=.7)
        m.ray(f'h{i}', p + lean * .4 + V((0, h * .74, 0)), p + lean * 1.3 + V((0, h * (.95 - .5 * (i % 4 == 0)), 0)), .8, ('grass_grey', 'ash', 'petal_dead')[i % 3], .3, unit(lean + V((0, -1, 0))), parts=2)
    return m


# ------------------------------------------------------------------ Catastrophe

@misfortune
def catastrophe():
    """Catastrophe: all their Misfortune is taken from them and adds up over you: many small black stars run together into one huge crooked one, crimson cracks through the sky behind it. 6 blocks wide. Frames 0 to 9."""
    def build(m, f):
        t = f / 9
        g = ease(.35, .95, t)
        crooked_star(m, 's', (0, 0, 0), 6 + 38 * g, 'shadow', 2 + 5 * g, spin=.1 * t, rim='misfortune_dark', core='misfortune', uneven=.36)
        for i in range(14):
            a = i / 14 * TAU + t * 1.2
            q = max(0.0, min(1.0, t * 1.6 - .05 * i))
            r = 78 * (1 - ease(0, 1, q)) + 2
            k = (3.6 + 2 * math.sin(i * 2)) * (1 - .92 * ease(.8, 1, q))
            crooked_star(m, f'q{i}', (math.cos(a) * r, math.sin(a) * r * .8, -3 - i * .3), k, 'shadow', .8, spin=i * .13, rim='misfortune_dark')
        for i in range(7):
            a = (i + .3) / 7 * TAU
            d = V((math.cos(a), math.sin(a), 0))
            side = V((-d[1], d[0], 0))
            pts = [d * 20 * g + V((0, 0, 4)), d * (20 + 14 * g) + side * 5 * math.sin(i * 2) + V((0, 0, 4)), d * (22 + 30 * g) - side * 4 * math.cos(i) + V((0, 0, 4)), d * (24 + 48 * g) + side * 3 + V((0, 0, 4))]
            m.crack(f'c{i}', pts, 3.4 * g + .05, 'crimson_light', .8)
    return frames('all their misfortune at once', 10, build)


@misfortune
def ground_maw():
    """Catastrophe, the Quake: the ground swallows somebody: a round mouth of stone teeth that opens under them and shuts. 5 blocks wide. Frames 0 to 7; at 5 it is shut."""
    def build(m, f):
        o = (.1, .5, .9, 1, .5, .04, .06, .04)[f]
        m.flat('v', '@dark', 60 * o + 6, .2)
        for ring in range(2):
            n = 14 - 4 * ring
            for i in range(n):
                a = (i + .5 * ring) / n
                r = (12 + 22 * o) * (1 - .3 * ring)
                h = (17 + 6 * math.sin(i * 2.3)) * (1 - .25 * ring)
                lean = -70 + 78 * o
                with m.turned(front_to(tuple(polar(a, r, -2 - 3 * ring)), polar(a, 1))):
                    m.fang(f't{ring}{i}', (0, 0, 0), (0, math.cos(math.radians(lean)), -math.sin(math.radians(lean))), h, 8.5 - 2 * ring, ('stone', 'stone_dark', 'stone_pale')[(i + ring) % 3], parts=2)
        for i in range(12):
            p = polar(i / 12 + .03, 26 + 14 * o + 3 * math.sin(i * 2), 0)
            s = 2.4 + math.sin(i * 1.3)
            m.brick(f'e{i}', p - V((s, 1, s)), p + V((s, s * .8 + 1.5 * o, s)), 'earth_dark' if i % 2 else 'grass_grey')
    return frames('the ground swallows somebody', 8, build)


@misfortune
def black_flood():
    """Catastrophe, the Flood: black water ten blocks high with a crimson lip and hands in it, 8 blocks wide, rolling to the front. Frames roll."""
    def build(m, f):
        t = f / 4 * TAU
        w = 128
        n = 12
        for i in range(n):
            x0, x1 = (i / n - .5) * w, ((i + 1) / n - .5) * w
            rows = [(96, 40), (128, 18), (140, -10), (132, -34), (112, -42), (84, -26), (48, -14), (0, -30)]
            lift = lambda x: 1 + .08 * math.sin(t + x * .06) + .05 * math.sin(x * .13)
            grid = [[V((x, y * lift(x), z + 5 * math.sin(t + x * .07 + y * .03))) for x in (x0, x1)] for y, z in rows]
            for q in range(len(rows) - 1):
                a, b = (grid[q][0] + grid[q][1]) / 2, (grid[q + 1][0] + grid[q + 1][1]) / 2
                up = unit(a - b)
                nn = unit(np.cross(up, (1, 0, 0)))
                nn = -nn if (q >= 3 and nn[2] > 0) or (q < 3 and nn[1] < 0) else nn
                pic = ('@fall', i / n, q / 7, (i + 1) / n, (q + 1) / 7)
                m.panel(f'w{i}{q}', tuple((a + b) / 2), up, nn, w / n * 1.03, float(np.linalg.norm(a - b)) * 1.06, 'water_wet' if q < 3 else pic, 'water')
                if q >= 3:
                    m.panel(f'k{i}{q}', tuple((a + b) / 2 - nn * 2.5), up, nn, w / n * 1.03, float(np.linalg.norm(a - b)) * 1.1, 'water', 'water')
            e = (grid[3][0] + grid[3][1]) / 2
            m.slab(f'l{i}', grid[3][0] + V((0, -1, -2)), grid[3][1] + V((0, -1, -2)), 4.2, 3, (0, 0, -1), 'water_edge', ext=.4)
            m.ray(f'f{i}', e, e + V((3 * math.sin(i * 2), -16 - 8 * math.sin(t + i * 1.7), -9)), 5, 'water', 1.6, (0, 0, 1), parts=2)
        for i in range(6):
            x = (i - 2.5) * 21
            y = 60 + 26 * math.sin(i * 2.2)
            water_arm(m, f'a{i}', [(x, y, -14), (x + 3 * math.sin(t + i), y + 5, -30), (x + 5 * math.sin(t + i), y - 2 + 3 * math.cos(t + i), -46)], 4.4, 2.6, hand=8, curl=.35)
    return frames('the black flood', 4, build)


@misfortune
def falling_moon():
    """Catastrophe, the Falling Moon: the crimson moon itself on its way down, cracked, burning at its lower side, a tail of dark and embers above. 10 blocks wide; its lowest point is at the pivot. Frames flicker."""
    def build(m, f):
        t = f / 4 * TAU
        r = 74
        ball(m, 'm', (0, r, 0), r, '@moon_skin_cracked', 24, 12)
        for i in range(26):                                            # flames that lick up its lower side
            a = i / 26
            k = 1 + .25 * math.sin(t + i * 2.1)
            p = polar(a, r * .62, r * .2)
            m.ray(f'f{i}', p, polar(a + .012 * math.sin(t + i), r * 1.12, r * (.55 + .45 * k)), 15, ('crimson_glow', 'crimson_thin', 'ember')[i % 3], 2, polar(a, 1), parts=3)
        for i in range(14):                                            # its tail
            a = i / 14 + .02
            p = polar(a, r * .62, r * 1.86)
            m.ray(f's{i}', p, polar(a, r * (.5 + .12 * math.sin(t + i)), r * (3.0 + .35 * math.sin(t + i * 1.7))), 24, 'shadow_thin' if i % 2 else 'crimson_smoke', 3, polar(a, 1), parts=3)
        m.panel('g', (0, r, 0), (0, 1, 0), (0, 0, -1), r * 4.4, r * 4.4, '@moon_glow', '@moon_glow')
        for i in range(12):
            q = (f / 4 + i * .29) % 1
            m.stud(f'e{i}', tuple(polar(i * .381, r * (.9 + .4 * q), r * (.6 + 2 * q))), 4 * math.sin(math.pi * q) + .1, 'ember')
    return frames('the moon falls', 4, build)


@misfortune
def moon_impact():
    """Where the moon came down: a ring of crimson light and lifted ground that runs outward, pieces of the moon thrown up. 10 blocks wide at its end, the game plays it larger. Frames 0 to 8."""
    def build(m, f):
        t = f / 8
        k = math.sin(math.pi * min(1, .12 + .88 * t))
        r = 16 + 66 * ease(0, .9, t)
        for q, (dr, h, look) in enumerate(((0, 26, 'crimson_thin'), (-7, 17, 'crimson_glow'), (-15, 9, 'crimson_light'))):
            for i in range(28):
                a = (i + .5) / 28
                hh = h * k * (1 + .3 * math.sin(i * 2.7 + q)) + .3
                rr = max(4, r + dr)
                m.panel(f'w{q}{i}', polar(a, rr, hh / 2), unit(V((0, 1, 0)) + polar(a, .4)), polar(a, 1), TAU * rr / 28 * 1.04, hh, look, look)
        for i in range(18):
            a = i / 18
            p = polar(a, r * .8, 0)
            with m.turned(front_to(tuple(p), polar(a, 1))):
                with m.turned(place((0, -4 + 5 * k, 0), x=38 * k)):
                    m.brick(f'e{i}', (-6, -3, -3), (6, 9 + 4 * math.sin(i * 2), 3), 'stone_dark' if i % 2 else 'earth_dark')
        rnd = np.random.RandomState(6)
        for i in range(20):
            a = rnd.rand()
            d = polar(a, (14 + 70 * t) * (.3 + .8 * rnd.rand()), 6 + 76 * math.sin(math.pi * min(1, .08 + t * .9)) * (.3 + .8 * rnd.rand()))
            s = (2 + 5 * rnd.rand()) * (1 - .5 * t)
            with m.turned(place(tuple(d), x=44 * t * (rnd.rand() * 2 - 1), z=44 * t * (rnd.rand() * 2 - 1))):
                m.brick(f'c{i}', (-s, -s * .7, -s), (s, s * .7, s * .8), ('crimson_deep', 'crimson_dark', 'crimson_glow')[i % 3])
        ball(m, 'b', (0, 8, 0), 8 + 46 * ease(0, .5, t) * (1 - ease(.5, 1, t)) + .1, 'crimson_halo', 14, 7)
    return frames('the moon has fallen', 9, build)
