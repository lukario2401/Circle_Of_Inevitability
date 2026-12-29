"""Shelf 'forms': the five Mythical Forms, Sequence 4 to 0: a body that comes apart into Worms of Star, the mantle of Doors, the layers of Doors round a
body of light, the nine planets, and the star-doors nested without end. Each is built in its true height; a form is worn round or instead of the player."""
import math

import numpy as np

from common import ground, keyhole, planet, worm
from kit import TAU, V, ball, frames, place, polar, pose, shelf, together, unit
from space import PLANETS

forms = shelf('forms')


def small_door(m, name, w, h, open_, look='starlight', frame='light_brass', behind='@way_light', leaf='@leaf_star', bar=.14, thick=None):
    """A thin Door that stands at (0, 0, 0), front to -Z: a frame, what is behind it, one leaf. Nine pieces."""
    b = max(.5, w * bar)
    top = h - w * .42
    m.outline(name + 'o', [(w / 2, 0, 0), (w / 2, top, 0), (0, h, 0), (-w / 2, top, 0), (-w / 2, 0, 0)], b, thick or b, frame, closed=True)
    m.panel(name + 'v', (0, top / 2, b * .3), (0, 1, 0), (0, 0, -1), w - b * .4, top, behind, behind)
    with m.hung((w / 2 - b * .3, 0, -b * .5), -open_):
        m.brick(name + 'l', (-w + b * .6, b * .4, -b * .22), (0, top * .98, b * .22), look, {'north': leaf, 'south': leaf})
        m.stud(name + 'k', (-w + b * 1.4, top * .46, -b * .5), max(.3, b * .36), 'brass_bright')


# ------------------------------------------------------------------ Sequence 4: three blocks

@forms
def form_4():
    """The Mythical Form of Sequence 4, three blocks high: a body of starlight in a coat of night; arms and chest come apart into Worms of Star,
    the light is bent into small doors round it. Frames 0 to 3 stir."""
    def build(m, f):
        sw = math.sin(f * TAU / 4)
        with m.turned(place((0, 1 + sw * .5, 0), size=1.45)):
            m.doll('d', pose('casts', hand_l=(8.6, 15 + sw, -5), hand_r=(-8.6, 15 - sw, -5), elbow_l=(8.4, 18, 0), elbow_r=(-8.4, 18, 0)), 'body_night', head='body_star', segs=7)
        # coat tails of night
        for i in range(9):
            a = .27 + i * .058
            m.ray(f'c{i}', polar(a, 6, 27), polar(a, 12 + 2 * math.sin(i + f * TAU / 4), 1.5), 6.4, 'robe', .7, polar(a, 1, .3), parts=3, power=.35)
        # worms that leave the arms and the chest
        for i in range(8):
            s = -1 if i % 2 else 1
            q = i // 2
            root = V([(s * 11, 26, -6), (s * 13, 22, -7), (s * 5, 30, -5), (s * 8, 34, 0)][q], float)
            pts = [root]
            for u in range(1, 7):
                t = u / 6
                pts.append(root + V((s * (4 + 9 * t) * t + math.sin(t * 6 + f * TAU / 4 + i) * 2.2, (8 - q * 7) * t + math.cos(t * 5 + f * TAU / 4 + i * 2) * 2, (-6 + q * 5) * t)))
            worm(m, f'w{i}', pts[::-1], 1.5 - .12 * q, 'body_star', n=8)
        for i in range(6):                                             # light bent like small doors
            a = i / 6 + .02 * sw * (-1) ** i
            with m.turned(place(tuple(polar(a, 21, 8 + (i * 11) % 30 + sw * (-1) ** i)), y=-a * 360)):
                small_door(m, f'o{i}', 6, 10, (10, 40, 70, 40)[(f + i) % 4], 'starlight_dim', 'light_brass')
        for i in range(10):
            m.star(f's{i}', polar(i * .38 + f * .02, 12 + (i * 5) % 9, 6 + (i * 9) % 40), 1.6, ('starlight', 'position_light')[i % 2], parts=2)
        m.star('h', (0, 46.6, 0), 4.2, 'light_brass', core='white_light')
    return frames('a body that comes apart into worms of light', 4, build)


# ------------------------------------------------------------------ Sequence 3: five blocks

MANTLE = tuple((ring, i) for ring, n in enumerate((5, 7, 9)) for i in range(n))


def _mantle(m, open_one=-1, f=0, opened=0.0):
    for q, (ring, i) in enumerate(MANTLE):
        n = (5, 7, 9)[ring]
        a = .5 + ((i + .5) / n - .5) * .74                             # a half round behind the shoulders
        r, y, w, h, lean = ((13, 46, 9.4, 19, -10), (19, 27, 11, 22, -14), (25, 5, 12, 24, -18))[ring]
        breath = 1.2 * math.sin(f * TAU / 4 + i * .8 + ring)
        with m.turned(place(tuple(polar(a, r + breath, y)), y=-a * 360) @ place((0, 0, 0), x=lean)):
            small_door(m, f'm{q}', w, h, opened if q == open_one else 3 + 4 * ((i + ring + f) % 2), 'night_edge', ('silver', 'light_brass', 'brass')[ring],
                       '@way_light' if q == open_one else '@tear_inside', ('@leaf_star', '@leaf_nested', '@leaf_pattern')[ring], .1)


@forms
def form_3():
    """The Mythical Form of Sequence 3, five blocks high: a tall body of night and stars in a mantle of twenty-one thin Doors, a brass star for a face.
    Frames 0 to 3 stir."""
    def build(m, f):
        sw = math.sin(f * TAU / 4)
        with m.turned(place((0, 2 + sw * .8, 0), size=2.25)):
            m.doll('d', pose('stands', hand_l=(8.4, 13, -3.4), hand_r=(-8.4, 13, -3.4)), 'body_night', head='night', segs=8, coat='robe')
        _mantle(m, -1, f)
        m.star('f', (0, 64.4 + sw * .8, -10), 6.4, 'brass_bright', thick=1.2, core='white_light')
        m.loop('h', (0, 66 + sw * .8, 5), 13, 1.2, 'light_brass', segs=26)
        for i in range(7):
            t = (i / 7) * TAU
            keyhole(m, f'k{i}', V((math.sin(t) * 13, 66 + sw * .8 + math.cos(t) * 13, 4.4)), 5, 'light_brass', .9)
        for i in range(4):
            s = -1 if i % 2 else 1
            root = V((s * 18, 31 + sw, -9))
            worm(m, f'w{i}', [root + V((s * u * 1.4, 2 * math.sin(u * 1.1 + f * TAU / 4 + i), -u * 1.8 - (i // 2) * u * .6)) for u in range(8)][::-1], 1.5, 'body_star', n=8)
    return frames('a mantle of Doors', 4, build)


@forms
def form_3_door():
    """Every four seconds one Door of the mantle opens and sends a Keyhole: that Door alone, wide open and shining. Lay it over the form (it stands beside
    the left shoulder). Frames 0 shut, 1 2 open, 3 shuts."""
    def build(m, f):
        a = .5 + ((0 + .5) / 5 - .5) * .74
        with m.turned(place(tuple(polar(a, 14, 47)), y=-a * 360) @ place((0, 0, 0), x=-10)):
            small_door(m, 'm', 11, 22, (4, 80, 104, 30)[f], 'night_edge', 'white_light', '@way_light', '@leaf_star', .11)
            for i in range(7):
                k = (.02, .7, 1, .1)[f]
                m.ray(f'r{i}', ((i - 3) * 1.3, 10, -1), ((i - 3) * 4, 10 + (i - 3) % 2 * 5, -2 - 16 * k), 3 * k + .05, 'light_brass_thin', .4, (0, 1, 0), parts=2)
    return frames('a Door of the mantle opens', 4, build)


# ------------------------------------------------------------------ Sequence 2: eight blocks

@forms
def form_2():
    """The Mythical Form of Sequence 2, eight blocks high: a body of light within three layers of Doors, true ones of wood and brass and thin ones of light.
    Frames 0 to 4 turn; the last is the first again, so it can turn without end."""
    def build(m, f):
        sw = math.sin(f * TAU / 4)
        with m.turned(place((0, 18 + sw * 1.4, 0), size=2.9)):
            m.doll('d', pose('floats'), 'white_light', head='white_light', segs=7)
        # every layer goes on by so many Doors that the last frame is the first again: (radius, Doors, wide, high, up, kind, Doors it goes on by)
        layers = ((34, 6, 22, 42, 6, 'plain', 3), (46, 8, 20, 38, 58, 'thin', -4), (30, 6, 18, 34, 92, 'star', 2))
        for q, (r, n, w, h, y, kind, on) in enumerate(layers):
            for i in range(n):
                a = (i + on * f / 4) / n
                with m.turned(place(tuple(polar(a, r, y + 2 * math.sin(a * TAU * 2 + f * TAU / 4))), y=-a * 360)):
                    true = kind == 'plain' or (kind == 'star' and i % 2 == 0)
                    small_door(m, f'l{q}{i}', w, h, 27 + 21 * math.sin(a * TAU * 2 - f * TAU / 4), 'wood_edge' if true else 'starlight_dim',
                               'brass' if true else 'light_brass' if q == 2 else 'starlight', '@way_astral' if i % abs(on) == 0 else '@way_light',
                               ('@leaf_plain', '@leaf_thin', '@leaf_star')[q], .12, 2.6 if true else 1.2)
        for i in range(12):
            a = i / 12
            m.ray(f'r{i}', polar(a, 8, 62), polar(a, 26, 62 + 18 * math.sin(i * 1.7)), 4, 'light_thin', .5, polar(a, 1, .5), parts=2)
        m.star('h', (0, 112 + sw * 1.4, 0), 13, 'white_light', w=5, thick=2, core='light_brass')
        m.star('i', (0, 112 + sw * 1.4, 0), 13, 'white_light', w=5, thick=2, normal=(1, 0, 0), core='light_brass')
        ground(m, 'g', '@ring_gate', 96, .2)
    return frames('layers of Doors round a body of light', 5, build)


# ------------------------------------------------------------------ Sequence 1: twelve blocks

@forms
def form_1():
    """The Mythical Form of Sequence 1, twelve blocks high: a giant of night whose robe is a sky, a Door of light in its breast, a crown of stars. Its nine
    planets are a model of their own (form_1_planets). Frames 0 to 3 stir."""
    def build(m, f):
        sw = math.sin(f * TAU / 4)
        n = 18
        rows = [(8, 146), (13, 138), (30, 128), (27, 104), (24, 84), (34, 44), (47, 10), (52, 1)]
        grid = []
        for i, (r, y) in enumerate(rows):
            wave = max(0, i - 3) * .9
            grid.append([polar(-q / n, r + wave * math.sin(q * 2.09 + f * TAU / 4 + i * .5) + (.06 * r if q % 2 else 0) * (i > 3), y) for q in range(n)])
        for i in range(len(rows) - 1):
            for q in range(n):
                a, b, c, d = grid[i][q], grid[i][(q + 1) % n], grid[i + 1][q], grid[i + 1][(q + 1) % n]
                mid = (a + b + c + d) / 4
                up = unit((a + b) - (c + d))
                out = unit(np.cross((b + d) - (a + c), up)) * -1
                if out @ V((mid[0], 0, mid[2])) < 0:
                    out = -out
                u, v = (q % 8) / 8, (i % 4) / 4
                uv = ('@sky_wide', u, v, u + .125, v + .25)
                m.panel(f'r{i}{q}', mid, up, out, max(np.linalg.norm(a - b), np.linalg.norm(c - d)) * 1.06, np.linalg.norm((a + b) - (c + d)) / 2 * 1.06, uv, 'night_deep')
        for i, r, look in ((2, 31, 'brass_bright'), (4, 25, 'brass'), (7, 53, 'light_brass')):
            m.loop(f'b{i}', (0, rows[i][1], 0), r, 2.2, look, (0, 1, 0), segs=26)
        ball(m, 'h', (0, 157 + sw, 0), 13, 'body_night', 10, 6, tall=1.2)
        for i in range(9):
            m.star(f'c{i}', V((0, 172 + sw, 0)) + V((math.sin((i - 4) * .33) * 24, math.cos((i - 4) * .33) * 15 - 8, 2)), 7.4 - abs(i - 4) * .7, 'light_brass', thick=1.6, core='white_light')
        m.star('f', (0, 157 + sw, -13.6), 8, 'starlight', thick=1.6, core='white_light')
        with m.turned(place((0, 92, -29))):
            small_door(m, 'd', 17, 34, (20, 45, 70, 45)[f], 'night_edge', 'light_brass', '@way_cosmos', '@leaf_nested', .13)
        for s in (-1, 1):                                              # sleeves of night, hands of light
            pts = [(s * 28, 126, 0), (s * 48, 108 + 2 * sw, -10), (s * 52, 88 + 3 * sw * s, -30)]
            m.limb(f's{s}', pts, 8, 11, 'robe', 9, n=6)
            m.ring_of(f'sr{s}', pts[2], 11.4, 2, 2, 'brass_bright', 12, unit(V(pts[2]) - V(pts[1])))
            m.fist(f'hd{s}', V(pts[2], float), unit(V((s * -.1, -.2, -1))), (0, 1, 0), 24, 'body_star', .2, 1.1, s, None)
            m.star(f'hs{s}', V(pts[2]) + (0, 16, -18), 8, 'white_light', thick=1.4)
        ground(m, 'g', '@ring_kingdom', 150, .2)
    return frames('a giant of night with a sky for a robe', 4, build)


@forms
def form_1_planets():
    """The nine small planets that circle the form of Sequence 1, twelve blocks across: one wears a ring, that is the real you. The ring stays with its
    planet: keep them all in one model and turn it. Frames 0 to 2 turn a ninth of the way round."""
    def build(m, f):
        for i, p in enumerate(PLANETS):
            a = (i + f / 3) / 9
            planet(m, f'p{i}', polar(a, 84 + 8 * math.sin(i * 2.2), 100 + 26 * math.sin(i * 1.7)), 8 + (i * 5) % 4, p, ring=p == 'gold', tilt=16, segs=8)
        for q, (tx, tz) in enumerate(((13, 5), (-9, 12))):
            with m.turned(place((0, 100, 0), x=tx, z=tz)):
                m.loop(f'o{q}', (0, 0, 0), 86 - q * 5, .8, ('starlight', 'light_brass')[q], (0, 1, 0), segs=48)
    return frames('nine planets that circle', 3, build)


@forms
def form_1_planets_plain():
    """The same nine planets for the images: none of them wears a ring. That is how the real one can be told. Frames 0 to 2."""
    def build(m, f):
        for i, p in enumerate(PLANETS):
            a = (i + f / 3) / 9
            planet(m, f'p{i}', polar(a, 84 + 8 * math.sin(i * 2.2), 100 + 26 * math.sin(i * 1.7)), 8 + (i * 5) % 4, p, segs=8)
        for q, (tx, tz) in enumerate(((13, 5), (-9, 12))):
            with m.turned(place((0, 100, 0), x=tx, z=tz)):
                m.loop(f'o{q}', (0, 0, 0), 86 - q * 5, .8, ('starlight', 'light_brass')[q], (0, 1, 0), segs=48)
    return frames('nine planets that circle, no ring', 3, build)


# ------------------------------------------------------------------ Sequence 0: twenty blocks

@forms
def form_0():
    """The Mythical Form of the Door, twenty blocks high: Doors of stars stand one within the other without end, each a little further back. Frames 0 to 3:
    the inner ones turn a little and come nearer."""
    def build(m, f):
        for q in range(9):
            k = .9 ** (q * 1.9 + f * .25 * 1.9) if q else 1
            w, h = 172 * k, 316 * k
            y = 2 + (316 - h) * .32
            lean = 5 * math.sin(q * 1.3 + f * TAU / 4 * .5) * (q > 0)
            with m.turned(place((0, y + h / 2, q * 9.0 + (f * 2.2 if q else 0)), z=lean)):
                b = max(1.6, 13 * k)
                pts = V([(w / 2, -h / 2, 0), (w / 2, h * .22, 0), (w * .32, h * .4, 0), (0, h / 2, 0), (-w * .32, h * .4, 0), (-w / 2, h * .22, 0), (-w / 2, -h / 2, 0)])
                m.outline(f'o{q}', pts, b, b * 1.1, ('night_stone', 'starlight_deep', 'light_brass')[q % 3] if q else 'night_stone')
                m.outline(f'i{q}', pts * (.93, .96, 1) + (0, 0, -b * .6), b * .16, b * .3, ('light_brass', 'white_light', 'starlight')[q % 3])
                for i, p in enumerate(pts):
                    m.star(f's{q}{i}', p + (0, 0, -b * .8), b * 1.0, ('white_light', 'light_brass')[(i + q) % 2], thick=b * .22, core='starlight')
                if q in (0, 2, 4):                                     # its two leaves stand wide open
                    for s in (-1, 1):
                        with m.hung((s * w * .47, -h / 2, -b * .4), -s * (102 + 6 * math.sin(f * TAU / 4 + q))):
                            m.brick(f'l{q}{s}', (min(0, -s * w * .44), 0, -b * .16), (max(0, -s * w * .44), h * .7, b * .16), 'night_edge',
                                    {'north': ('@leaf_nested', 0 if s > 0 else .5, 0, .5 if s > 0 else 1, 1), 'south': ('@leaf_star', 0 if s > 0 else .5, 0, .5 if s > 0 else 1, 1)})
        m.panel('v', (0, 140, 84), (0, 1, 0), (0, 0, -1), 52, 96, '@way_light', '@way_light')
        for i in range(5):
            m.brick(f'st{i}', (-96 + i * 7, 0, -34 + i * 7), (96 - i * 7, 2 + i * 2.4, 14), 'night_stone', {'up': 'night_edge'})
    return frames('Doors within Doors', 4, build)


@forms
def form_0_steps_out():
    """A figure steps out of the innermost Door, like a key out of a lock: a body of light with a bit of brass at its heels, six blocks high. Lay it over
    form_0. Frames 0 far within and small, 1 2 it comes, 3 it stands on the steps."""
    def build(m, f):
        k, z, y = (1.2, 2.2, 3.1, 3.6)[f], (70, 36, 2, -24)[f], (108, 70, 34, 9)[f]
        with m.turned(place((0, y, z), size=k)):
            m.doll('d', pose(('stands', 'walks', 'walks', 'stands')[f]), 'white_light', head='white_light', segs=7)
            for i in range(3):                                         # the bit of the key it was
                m.brick(f'b{i}', (-1.0, 2 + i * 3.6, 2.4), (1.0, 4 + i * 3.6, 6.6 - (i % 2) * 1.8), 'light_brass')
            m.loop('h', (0, 28, 1), 7.4, 1.3, 'light_brass', segs=18)
            m.star('s', (0, 28, 1.6), 9.4, 'light_brass', w=2.6, thick=.8)
        for i in range(10):
            a = i / 10 * TAU
            d = V((math.sin(a), math.cos(a), 0))
            m.ray(f'r{i}', V((0, y + 18 * k, z + 5)) + d * 12 * k, V((0, y + 18 * k, z + 5)) + d * (22 + 9 * (i % 2)) * k, 4 * k, 'light_thin', 1, parts=2)
    return frames('a figure like a key out of a lock', 4, build)


@forms
def ascension():
    """Whoever becomes the Door: every door stands open, a stair of small Doors winds up to a star, ten blocks high. Frames 0 to 3 it builds itself."""
    def build(m, f):
        k = (.15, .5, .85, 1)[f]
        for i in range(24):
            on = min(1, max(.02, (k * 26 - i) / 2))
            a = i / 9
            with m.turned(place(tuple(polar(a, 30 - i * .6, i * 5.6 * (.4 + .6 * on))), y=-a * 360, size=on)):
                small_door(m, f'd{i}', 10, 19, 20 + 80 * on, 'night_edge', ('brass_bright', 'light_brass', 'silver')[i % 3], '@way_light', ('@leaf_star', '@leaf_nested', '@leaf_pattern')[i % 3], .13)
        for q in (0, 1):
            m.star(f's{q}', (0, 150 * k + 4, 0), 26 * k, 'white_light', w=9 * k, thick=3 * k, normal=(q, 0, q - 1), core='light_brass')
        for i in range(8):
            m.ray(f'r{i}', polar(i / 8, 3, 150 * k), polar(i / 8 + .05, 34 * k, 0), 5, 'light_thin', .6, polar(i / 8, 1), parts=2)
        ground(m, 'g', '@ring_gate', 92 * k, .2)
    return frames('a stair of Doors', 4, build)


@forms
def world_is_door():
    """The Night of a Thousand Doors and the ascension: the sign of the Door in the sky, a keyhole of light with rays, eight blocks high. Frames 0 1 2 shine."""
    def build(m, f):
        keyhole(m, 'k', (0, 0, 0), 84, 'light_brass', 3)
        keyhole(m, 'i', (0, -1, -2.4), 62, 'white_light', 2)
        for i in range(24):
            a = i / 24 * TAU + f * .05
            d = V((math.sin(a), math.cos(a), 0))
            l = (24, 14, 18)[(i + f) % 3]
            m.ray(f'r{i}', d * 50, d * (54 + l), 5, ('light_brass', 'starlight')[i % 2], 1.4, parts=2)
        m.loop('o', (0, 0, 1), 47, 2.2, 'light_brass', segs=40)
    return frames('the Door in the sky', 3, build)


together('forms', *('form_' + str(i) for i in (4, 3, 2, 1, 0)))
together('form_1_whole', 'form_1', 'form_1_planets')
together('form_0_whole', 'form_0', 'form_0_steps_out')
