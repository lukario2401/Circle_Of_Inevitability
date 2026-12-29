"""Shelf 'doors': every Door that stands in the world, the Keyhole and the Slam (key 1, and what all the other keys leave behind).

A standing Door is a line in STANDING: which look, which shape, what is over it. Its frames 0 (shut) to 4 (wide open) glide.
"""
import math
import os

import numpy as np
from PIL import Image

from common import chain_ring, door, foot_of, ground, key, keyhole, keyhole_line, keyhole_ring, outline_of, rays, scatter, sign, spark_star, top_of, worm
from kit import TAU, V, Thing, add, ball, ease, frames, lathe, lerp, lid, look_assets, looks, place, plate, polar, shelf, shining, states, through, together, unit

doors = shelf('doors')
SWING = (0, 26, 58, 88, 108)                                           # the angle of a leaf in frames 0 to 4


# ------------------------------------------------------------------ what stands round a Door: the looks get richer with the Sequence

def shoulder(shape, w, h):
    """How high the posts are, where the top begins."""
    return {'arch': h - w / 2, 'pointed': h - w * .575, 'low': h - w * .21}.get(shape, h)


def nails(m, w, h, bar, shape):
    """Sequence 7: iron nails in the frame, iron over its corners."""
    y = shoulder(shape, w, h)
    for s in (-1, 1):
        for i in range(5):
            m.stud(f'nn{s}{i}', (s * (w / 2 + bar / 2), 3 + i * (y - 6) / 4, -2.6), .8, 'iron')
        m.brick(f'nc{s}', (s * (w / 2 + bar / 2) - bar * .7, y - 1, -2.8), (s * (w / 2 + bar / 2) + bar * .7, y + bar * .9, 2.8), 'iron_dark')


def finial(m, w, h, bar, shape):
    """Sequence 5: brass at the corners and a star over the middle."""
    y = h + bar
    m.star('ft', (0, y + 2.6, -1.2), 3.4, 'brass_bright', thick=1.0, core='starlight')
    for s in (-1, 1):
        x = s * (w / 2 + bar / 2)
        q = shoulder(shape, w, h)
        m.stud(f'fk{s}', (x, q + bar * .6, -2.4) if q < h else (x, y + .8, 0), 1.3, 'brass')
        for i, yy in enumerate((q * .12, q * .5, q * .9)):
            m.brick(f'fb{s}{i}', (x - bar * .62, yy - .8, -2.75), (x + bar * .62, yy + .8, 2.75), 'brass')


def golems(m, w, h, bar, shape):
    """Sequence 4: two stone golems wound round the frame, one looks at whoever comes."""
    for s in (-1, 1):
        x = s * (w / 2 + bar / 2 + .2)
        pts = []
        for i in range(15):                                            # a long body that winds up the post
            t = i / 14
            a = t * TAU * 1.65 + (.35 if s < 0 else .15) * TAU
            pts.append((x + math.sin(a) * bar * .95 * s, 1.6 + t * (h - 2.4), -math.cos(a) * bar * 1.06))
        m.tube(f'gb{s}', pts, lambda t: 1.15 + 1.25 * math.sin(math.pi * min(1, .18 + t * .72)), 'stone', 7)
        for i in range(2, 13, 2):                                      # ridges of stone along its back
            out = unit(V(pts[i]) - V((x, pts[i][1], 0)))
            m.panel(f'gr{s}{i}', V(pts[i]) + out * 2.0, (0, 1, 0), out, 1.7, 1.9, 'stone_pale', None, 1.0, 'stone_pale')
        head = V((x - s * .6, h + bar * .55, -3.2))
        with m.turned(place(tuple(head), y=s * 14, x=-8)):
            m.brick(f'gh{s}', (-2.6, -2.2, -2.2), (2.6, 2.4, 2.6), 'stone')
            m.brick(f'gj{s}', (-2.0, -3.0, -2.9), (2.0, -1.2, .8), 'stone_pale')
            m.brick(f'gw{s}', (-2.9, .5, -2.9), (2.9, 1.7, -1.6), 'stone_pale')
            m.brick(f'gn{s}', (-.6, -1.0, -3.2), (.6, .8, -2.0), 'stone_pale')
            for e in (-1, 1):
                m.brick(f'ge{s}{e}', (e * 1.35 - .55, -.5, -2.5), (e * 1.35 + .55, .45, -2.1), 'starlight')
                m.brick(f'gx{s}{e}', (e * 2.3 - .5, 1.4, -.9), (e * 2.3 + .5, 3.8, .7), 'stone_dark')
        hand = V((s * w * .2, h + bar * 1.0, -2.6))                    # an arm along the lintel, a leg on the ground
        m.limb(f'ga{s}', [head + (-s * 1.8, -1.6, 1.8), head + (-s * 4.6, .8, 1.0), hand], 1.6, 1.3, 'stone', 6, n=4)
        for i in range(3):
            m.brick(f'gf{s}{i}', (hand[0] - s * (.2 + i * 1.1) - .45, hand[1] - 2.8, -4.4), (hand[0] - s * (.2 + i * 1.1) + .45, hand[1] + .5, -3.3), 'stone_pale')
        m.brick(f'gt{s}', (x - 2.8, 0, -5.4), (x + 2.8, 2.2, -1.2), 'stone')
        for i in range(3):
            m.brick(f'gu{s}{i}', (x - 2.4 + i * 1.7, 0, -6.6), (x - 1.0 + i * 1.7, 1.5, -5.2), 'stone_pale')


def constellated(m, w, h, bar, shape):
    """Sequence 2: a hoop of brass over it, stars that hang round the frame."""
    y = h + bar * .8
    m.loop('co', (0, y, 0), w * .52, .9, 'brass_bright', deep=.9, segs=18, a0=-.27, a1=.27)
    for i in range(7):
        a = (-.24 + .48 * i / 6) * TAU
        m.star(f'cs{i}', (math.sin(a) * w * .52, y + math.cos(a) * w * .52, -.6), 2.6 if i == 3 else 1.6, 'starlight', thick=.7)
    rnd = np.random.RandomState(5)
    for i in range(10):
        s = -1 if i % 2 else 1
        m.star(f'cf{i}', (s * (w / 2 + bar + 1.4 + rnd.rand() * 4), rnd.rand() * h, (rnd.rand() - .5) * 9), .8 + rnd.rand() * .9, 'starlight', thick=.35, parts=1)


def endless(m, w, h, bar, shape):
    """Sequence 0: Door in Door in Door behind the first, each a little turned, light at their end; two more stand before it."""
    for i in range(1, 6):
        k = .84 ** i
        with m.turned(place((0, h * (1 - k) * .5, 2.2 * i + 2.0), z=(3, -4, 4, -5, 4)[i - 1], about=(0, h * k * .5, 0))):
            m.arch(f'e{i}', outline_of('square', w * k, h * k, 1.0 * k), 1.9 * k, 1.0, ('brass_bright', 'starlight')[i % 2])
            m.stud(f'ek{i}', (0, h * k + 1.4 * k, -.6), .8 * k, 'light_brass')
    m.panel('ez', (0, h * .5, 14.6), (0, 1, 0), (0, 0, -1), w * .6, h * .6, '@way_light', '@way_light')
    for i, k in enumerate((1.22, 1.42)):
        with m.turned(place((0, 0, -1.4 - i * 1.6))):
            m.arch(f'o{i}', outline_of('square', w * k, h * (1 + (k - 1) * .6), 0), .8 - i * .2, .6, ('light_brass', 'starlight')[i])
    m.star('et', (0, h + 9.0, -2.4), 4.4, 'starlight', thick=1.0, core='white_light')


LOOK_WITH = {'plain': None, 'nail': nails, 'pattern': finial, 'golem': golems, 'star': constellated, 'nested': endless}
BEHIND = {'plain': '@way_light', 'nail': '@way_light', 'pattern': '@way_light', 'golem': '@sky', 'star': '@sky', 'nested': None}
SEQUENCE_OF = {'plain': 9, 'nail': 7, 'pattern': 5, 'golem': 4, 'star': 2, 'nested': 0}
SAYS = {'plain': 'plain wood', 'nail': 'dark wood, iron bands and nails', 'pattern': 'lacquer with a star chart in brass', 'golem': 'two stone golems wound round the frame',
        'star': 'a piece of the sky in brass', 'nested': 'Doors nested without end'}

# The standing Doors: no two look alike. (name, look, shape, width, height, two leaves). One more line is one more Door.
STANDING = (
    ('door_plain_1', 'plain', 'square', 16, 32, False), ('door_plain_2', 'plain', 'low', 18, 31, False), ('door_plain_3', 'plain', 'arch', 15, 34, False),
    ('door_nail_1', 'nail', 'square', 17, 33, False), ('door_nail_2', 'nail', 'arch', 17, 35, False), ('door_nail_3', 'nail', 'square', 24, 33, True),
    ('door_pattern_1', 'pattern', 'square', 17, 35, False), ('door_pattern_2', 'pattern', 'pointed', 18, 38, False), ('door_pattern_3', 'pattern', 'arch', 26, 38, True),
    ('door_golem_1', 'golem', 'square', 19, 37, False), ('door_golem_2', 'golem', 'square', 27, 38, True), ('door_golem_3', 'golem', 'low', 20, 39, False),
    ('door_star_1', 'star', 'square', 18, 38, False), ('door_star_2', 'star', 'arch', 19, 40, False), ('door_star_3', 'star', 'pointed', 26, 42, True),
    ('door_nested_1', 'nested', 'square', 19, 40, False), ('door_nested_2', 'nested', 'square', 27, 42, True), ('door_nested_3', 'nested', 'tall', 18, 46, False),
)


def _standing(name, look, shape, w, h, double):
    def made():
        def build(m, f):
            door(m, 'd', look, shape, w, h, SWING[f], double, BEHIND[look])
            if LOOK_WITH[look]:
                from common import LOOKS_OF_DOORS
                LOOK_WITH[look](m, w, h, LOOKS_OF_DOORS[look]['bar'], shape)
        return frames(f'a standing Door, {SAYS[look]}', 5, build)
    seq = SEQUENCE_OF[look]
    add(doors, name, made, f'A standing Door from Sequence {seq}{" on" if seq else ""}: {SAYS[look]}{", two leaves" if double else ""}. Frames 0 shut to 4 wide open.')


for _row in STANDING:
    _standing(*_row)


@doors
def door_drawn():
    """A Door before it is there: starlight draws its outline, from the ground up and over. Frames 0 to 4."""
    def build(m, f):
        t = (.12, .4, .7, 1, 1)[f]
        for s in (-1, 1):
            seg = [V((s * 9.4, 34 * i / 11, 0)) if i <= 11 else V((s * 9.4 * (14 - i) / 3, 34, 0)) for i in range(15)]
            far = t * 14
            for i in range(14):
                k = max(0.0, min(1.0, far - i))
                a, b = seg[i], lerp(seg[i], seg[i + 1], max(k, .001))
                m.slab(f'l{s}{i}', b, a, (.9 if f < 4 else 1.5) if k else .03, .9 if k else .03, (0, 0, -1), 'starlight', ext=.05 if k else 0)
            at = lerp(seg[min(13, int(far))], seg[min(14, int(far) + 1)], far % 1 if far < 14 else 1)
            m.star(f'h{s}', at + (0, 0, -.6), 3.6 if f < 4 else 5.0, 'white_light', thick=.8)
        keyhole(m, 'k', (-6, 15, -.4), (.3, .3, 2, 3.6, 4.6)[f], 'light_brass', .6)
    return frames('the outline of a Door, drawn in starlight', 5, build)


@doors
def door_glows():
    """The Door you are going to come out of: a double line of light round it, stars run up its sides. Lay it over a standing Door. Frames 0 1 2 breathe."""
    def build(m, f):
        k = (0, .8, 1.8)[f]
        for i, (more, w, look) in enumerate(((3.4 + k, 1.0, 'starlight'), (5.4 + k * 1.6, .5, 'position_light'))):
            m.arch(f'o{i}', outline_of('square', 17, 34, more), w, .7, look)
        for s in (-1, 1):
            for i in range(5):
                y = (i * 8 + f * 2.7) % 40
                m.star(f's{s}{i}', (s * (12.4 + k), y, -1), 1.3 + .8 * math.sin(math.pi * y / 40), 'white_light', thick=.4, parts=1)
        m.star('t', (0, 41 + k * 1.4, -1), 4.2 + k * .8, 'white_light', thick=.8)
    return frames('the light round the Door you will come out of', 3, build)


def _breaks(look):
    from common import LOOKS_OF_DOORS
    k = LOOKS_OF_DOORS[look]

    def build(m, f):
        t = (0, .12, .4, .75, 1.15)[f]
        rnd = np.random.RandomState(12)
        for i in range(3):
            for j in range(5):
                x0, y0 = -8 + i * 5.33, j * 6.6
                c = V((x0 + 2.67, y0 + 3.3, -.8))
                way = unit(c - (0, 14, 6)) * (9 + rnd.rand() * 12) + (0, 5, 0)
                p = c + way * t - V((0, 17 * t * t, 0))
                p[1] = max(.8, p[1])
                spin = (rnd.rand(3) - .5) * 260 * t
                with m.turned(place(tuple(p), *spin)):
                    u1, v1 = 1 - i / 3, 1 - j / 5
                    pic = (k['leaf'], u1 - 1 / 3, v1 - .2, u1, v1)
                    m.brick(f'p{i}{j}', (-2.62, -3.25, -.8), (2.62, 3.25, .8), k['edge'], {'north': pic, 'south': (pic[0], pic[3], pic[2], pic[1], pic[4])})
        for i, (a, b) in enumerate((((9.4, 0, 0), (9.4, 17, 0)), ((9.4, 17, 0), (9.4, 34, 0)), ((9.4, 34.5, 0), (0, 34.5, 0)), ((0, 34.5, 0), (-9.4, 34.5, 0)), ((-9.4, 34, 0), (-9.4, 17, 0)), ((-9.4, 17, 0), (-9.4, 0, 0)))):
            a, b = V(a, float), V(b, float)
            c = (a + b) / 2
            p = c + unit(c - (0, 14, 0)) * 13 * t - V((0, 12 * t * t, 0))
            with m.turned(place(tuple(p), z=(rnd.rand() - .5) * 170 * t, x=(rnd.rand() - .5) * 150 * t)):
                m.slab(f'f{i}', (b - a) / 2, (a - b) / 2, k['bar'], 4, (0, 0, -1), k['frame'], ext=.6 * (1 - min(1, t)))
        size = max(.02, (1, 1.1, .8, .4, .02)[f])
        m.panel('y', (0, 16, 1.6), (0, 1, 0), (0, 0, -1), 15.6 * size, 32 * size, '@way_light', '@way_light')
        for i in range(8):
            a = i / 8 * TAU
            d = V((math.sin(a), math.cos(a), -.5))
            m.ray(f'r{i}', V((0, 16, 0)) + d * (3 + t * 6), V((0, 16, 0)) + d * (3.4 + 17 * min(1, t * 2.4) * (1.2 - t if t < 1.1 else .05)), 2.2 * size, 'starlight', .5, (0, 0, -1), parts=2)
    return frames('a standing Door that breaks', 5, build)


for _look in dict.fromkeys(row[1] for row in STANDING):                # one for each look of a standing Door
    add(doors, 'door_breaks_' + _look, lambda look=_look: _breaks(look), f'A standing Door ({SAYS[_look].split(":")[0].split(",")[0]}) is broken: it cracks, comes apart in pieces of itself and light, and the light goes out. Frames 0 to 4.')


@doors
def passage():
    """A passage that stays: a frame without a leaf, thin light along its edge, for walls that lie open (Sequence 2)."""
    m = Thing('a frame of light round an open way')
    m.arch('f', outline_of('square', 17, 34, .6), 1.2, 1.6, 'starlight')
    m.arch('g', [V(p) + (0, 0, -1) for p in outline_of('square', 17, 34, 1.7)], .6, .6, 'light_brass')
    for s in (-1, 1):
        m.star(f's{s}', (s * 10, 35.6, -1), 2.4, 'white_light')
        for i in range(4):
            m.stud(f'k{s}{i}', (s * 10.2, 4 + i * 8, -1), .6, 'light_brass')
    m.brick('b', (-9.6, 0, -1.2), (9.6, .4, 1.2), 'starlight')
    return m


@doors
def opened_wall():
    """A wall opens where you walk (Sequence 0): thin Doors swing away from the middle, two and two. Frames 0 to 3."""
    def build(m, f):
        a = (0, 40, 80, 112)[f]
        for i in range(3):
            door(m, f'd{i}', 'thin', 'square', 17 + i * 5, 34 + i * 4, a * (1 - i * .16), True, None, frame=i == 2, step=False, c=(0, 0, i * 3 - 3), handle=False, hinges=1)
        for i in range(6):
            m.star(f's{i}', (math.sin(i * 2.4) * (9 + f * 3), 5 + i * 5.6, -4 - f * 2.4), 1.4, 'white_light', parts=1)
    return frames('a wall that opens like Doors', 4, build)


# ------------------------------------------------------------------ the 22 at Sequence 0, one for each Pathway

PATHWAY_ICONS = ('attendant_of_mysteries', 'worm', 'key_of_stars', 'author', 'white_angel', 'thunder_god', 'omniscient_eye', 'dark_angel', 'pale_emperor', 'hand_of_god', 'second_law',
                 'black_emperor', 'knight_of_misfortune', 'wanderer_star', 'illuminator', 'knowledge_emperor', 'patriarch', 'nature_walker', 'filthy_monarch', 'everlasting',
                 'truth', 'chaos_primogenitor', 'star_dragon', 'tail_devourer', 'god_of_decay', 'beauty_goddess', 'eternal_aeon', 'blade_of_fate', 'hand_of_order',
                 'prince_of_abolition', 'observer', 'abomination')


def _emblem(pathway):
    path = os.path.join(look_assets(), 'textures/gui/pathway_icons', pathway + '.png')
    if not os.path.exists(path):
        return

    def pic():
        """The Pathway's own icon in brass and starlight."""
        img = np.asarray(Image.open(path).convert('RGBA').crop((0, 0, 16, 16))).astype(float)
        from textures import picture, ramp
        t = img[..., :3].max(-1) / 255 * .75 + img[..., :3].mean(-1) / 255 * .35
        return picture(ramp(np.clip(t, 0, 1), '6B4E22', 'B98F45', 'F0C468', 'FFF6D8'), (img[..., 3] > 110).astype(float))
    pic.__name__ = 'emblem_' + pathway
    plate(shining(pic))

    def made():
        m = Thing(f'the sign of a Pathway over a Door: {pathway}')
        m.loop('r', (0, 52, -2.4), 8.4, .8, 'brass_bright', deep=1.0, segs=16)
        m.loop('q', (0, 52, -2.4), 9.6, .35, 'starlight', deep=.6, segs=16)
        m.badge('b', '@emblem_' + pathway, (0, 52, -2.6), 13, 1.4)
        for s in (-1, 1):
            m.star(f's{s}', (s * 12.4, 52, -2.4), 2.0, 'starlight', parts=1)
        return m
    add(doors, 'emblem_' + pathway, made, f'Over a standing Door of Sequence 0: the sign of the Pathway whose Door it is ({pathway}).')


for _p in PATHWAY_ICONS:
    _emblem(_p)


# ------------------------------------------------------------------ the Keyhole

@doors
def keyhole_opens():
    """The Keyhole in the air: a point of light, then a hole with a brass rim, wards turning round it. Frames 0 to 4."""
    def build(m, f):
        k = (.12, .5, .9, 1.06, 1)[f]
        c = (0, 8, 0)
        with m.turned(place(c, size=k)):
            keyhole(m, 'h', (0, 0, .3), 9.4, 'white_light', .5)
            keyhole_ring(m, 'r', (0, 0, 0), 9.4, 1.0, 'brass_bright', 1.5, more=.6)
            keyhole_ring(m, 'q', (0, 0, .3), 9.4, .4, 'light_brass', .7, more=2.0)
            for i in range(3):                                         # broken rings that turn like the wards of a lock
                r, spin = 8.0 + i * 1.7, (f * (.07, -.05, .035)[i])
                m.loop(f'w{i}', (0, .4, .5 + i * .2), r, (.8, .5, .35)[i], ('brass', 'light_brass', 'starlight')[i], segs=(9, 12, 10)[i], a0=spin, a1=spin + (.62, .8, .5)[i])
            for i in range(4):
                a = i / 4 * TAU + TAU / 8 - f * .12
                m.star(f's{i}', (math.sin(a) * 11.4, .4 + math.cos(a) * 11.4, .4), 1.7, 'starlight', parts=1)
    return frames('a keyhole of starlight in the air', 5, build)


@doors
def keyhole_ray():
    """The ray that comes through it, one block long, pointing to the front: stretch it over the way (scale its depth). It is thin and straight."""
    m = Thing('a thin straight ray of starlight, one block of it')
    for i, (r, look) in enumerate(((.34, 'white_light'), (.62, 'light_brass_thin'), (1.05, 'halo'))):
        with m.turned(place((0, 0, 0), z=45 * i)):
            m.brick(f'r{i}', (-r, -r, -16), (r, r, 0), look, skip=('north', 'south'))
    return m


@doors
def keyhole_hit():
    """Where the ray strikes: a small keyhole is left in the air for a moment, light springs out of it. Frames 0 to 3."""
    def build(m, f):
        k = (.5, 1, 1.15, 1.2)[f]
        far = (3, 8, 12, 14)[f]
        keyhole(m, 'k', (0, 0, -.4), 5.4 * k, ('white_light', 'white_light', 'light_brass', 'light_brass')[f], (1, 1, .6, .1)[f])
        for i in range(9):
            a = i / 9 * TAU + .2
            d = V((math.sin(a), math.cos(a), -.25 * (i % 2)))
            m.ray(f'r{i}', d * (2.4 + far * .35 * (f > 1)), d * (far * (1 if i % 2 else .72)), (1.4, 1.6, 1.0, .25)[f], 'light_brass', .4, (0, 0, -1), parts=2)
        m.loop('o', (0, 0, 0), 3 + far * .55, (.9, .7, .45, .12)[f], 'starlight', segs=14)
    return frames('a ray of the Keyhole strikes', 4, build)


@doors
@looks('gu')
def keyhole_mark():
    """The Door lock is open: a keyhole that stays on the body where the ray went in."""
    m = Thing('a small lit keyhole on a body')
    keyhole(m, 'k', (0, 0, 0), 4.4, 'light_brass', .5)
    keyhole_ring(m, 'r', (0, 0, 0), 4.4, .4, 'brass', .8, more=.4)
    return m


@doors
def starlight_key():
    """The key your hand seems to hold when it turns: brass, a star in its bow. It points to the front, its bit is in front."""
    m = Thing('a key of brass with a star in its bow')
    key(m, 'k', 17)
    return m


@doors
def great_key():
    """A cage, a dome or a ward is opened: a key as long as an arm turns in a lock of starlight. Frames 0 goes in, 1 to 3 turns, 4 the lock springs open."""
    def build(m, f):
        turn_ = (0, 0, 50, 100, 100)[f]
        z = (-9, 0, 0, 0, -1)[f]
        with m.turned(place((0, 0, z), y=0)):
            with m.turned(place((0, 0, -13), y=180, z=turn_)):
                key(m, 'k', 26)
        for i in range(2):
            r, open_ = 9.5 + i * 3, (0, 0, .02, .05, .2)[f] * (1 - i * .4)
            for s in (0, 1):
                m.loop(f'r{i}{s}', (0, 0, 1.2 + i), r * (1 + open_ * 1.6), 1.3 - i * .5, ('brass', 'starlight')[i], deep=1.2, segs=8, a0=s * .5 + open_ * .5 + .01, a1=s * .5 + .5 - open_ * .5 - .01)
        m.disc('h', (0, 0, 2.6), (6, 6.5, 7, 7.6, 9)[f], 'light_thin', segs=12)
        for i in range(8):
            a = i / 8 * TAU + f * .08
            d = V((math.sin(a), math.cos(a), 0))
            m.ray(f'l{i}', d * 13.6, d * (13.8 + (0, .5, 1.5, 4, 11)[f]), (.1, .5, .9, 1.4, 2)[f], 'light_brass', .4, (0, 0, -1), parts=1)
    return frames('a great key turns in a lock of starlight', 5, build)


# ------------------------------------------------------------------ the Slam

SLAM_W, SLAM_H = 34.0, 62.0


def _slam_frame(m, w=SLAM_W, h=SLAM_H):
    m.arch('f', outline_of('pointed', w, h, 2.2), 4.4, 6.0, 'night_stone')
    m.arch('g', [V(p) + (0, 0, -3.2) for p in outline_of('pointed', w, h, .9)], 1.2, 1.0, 'brass')
    m.arch('q', [V(p) + (0, 0, -2.8) for p in outline_of('pointed', w, h, 3.6)], .7, 1.0, 'brass_dark')
    m.star('t', (0, h + 7.4, -3.4), 6.6, 'brass_bright', thick=1.4, core='white_light')
    for s in (-1, 1):
        x = s * (w / 2 + 2.2)
        for i in range(6):
            m.stud(f'n{s}{i}', (x, 5 + i * 8.2, -3.4), 1.0, 'brass')
        m.brick(f'b{s}', (x - 3.6, 0, -4.4), (x + 3.6, 4.2, 4.4), 'night_edge')
        m.brick(f'c{s}', (x - 3.0, 4.2, -3.8), (x + 3.0, 5.6, 3.8), 'brass')


def _wing(m, name, s, angle, w=SLAM_W, h=SLAM_H, strips=5):
    """One wing: s = 1 hangs on the -X side. Its edge is iron, thick, and has the teeth of a lock."""
    top = top_of('pointed', w, h)
    with m.hinged((-s * w / 2, 0, 0), s * angle):
        for i in range(strips):
            x0, x1 = -s * w / 2 + s * w / 2 * i / strips, -s * w / 2 + s * w / 2 * (i + 1) / strips
            y1 = top((x0 + x1) / 2) - .2
            u0, u1 = i / strips, (i + 1) / strips
            v0 = 1 - y1 / h
            front = ('@leaf_slam', u1, v0, u0, 1) if s > 0 else ('@leaf_slam', u0, v0, u1, 1)
            rear = ('@leaf_slam', front[3], v0, front[1], 1)
            m.brick(f'{name}l{i}', (min(x0, x1), .3, -1.4), (max(x0, x1), y1, 1.4), 'night_edge', {'north': front, 'south': rear})
        m.brick(f'{name}e', (-.6 if s > 0 else 0, .3, -1.9), (0 if s > 0 else .6, h - .6, 1.9), 'iron')
        for i in range(3):
            y = (.2, .5, .74)[i] * h
            m.brick(f'{name}h{i}', (min(-s * w / 2, -s * w * .22), y - 1.2, -2.1), (max(-s * w / 2, -s * w * .22), y + 1.2, -1.3), 'brass')
            m.stud(f'{name}k{i}', (-s * w * .2, y, -2.0), 1.3, 'brass_bright')


@doors
def slam():
    """Slam the Door: it stands exactly where the enemy is, both wings wide, and shuts. Frames 0 wide open, 1 the hinge gives, 2 3 4 on their way, 5 shut.
    The enemy stands in the middle of it: the wings come from the front."""
    def build(m, f):
        _slam_frame(m)
        for s in (-1, 1):
            _wing(m, f'w{s}', s, (104, 92, 66, 34, 10, 0)[f])
    return frames('the tall Door of the Slam', 6, build)


@doors
def slam_warning():
    """What one sees before it stands: its frame drawn on the air and on the ground, two blocks wide. Frames 0 1 2 grow."""
    def build(m, f):
        k = (.5, .85, 1)[f]
        for i, (more, w) in enumerate(((0, .9), (2.4, .4))):
            m.arch(f'o{i}', [(x * k, y * k, 0) for x, y, _ in outline_of('pointed', SLAM_W, SLAM_H, more)], w, .6, ('light_brass', 'starlight')[i])
        for i in range(2):
            r = (SLAM_W / 2 + 1 + i * 3) * k
            for s in range(4):
                a, b = s * TAU / 4 + TAU / 8, (s + 1) * TAU / 4 + TAU / 8
                m.slab(f'g{i}{s}', (math.sin(a) * r * 1.2, .3, math.cos(a) * r * .8), (math.sin(b) * r * 1.2, .3, math.cos(b) * r * .8), .8 - i * .3, .3, (0, 1, 0), ('light_brass', 'starlight')[i], ext=.3)
        keyhole(m, 'k', (0, SLAM_H * .47 * k, 0), 7 * k, 'light_brass', .5)
    return frames('the outline of the Slam', 3, build)


@doors
def slam_bang():
    """The bang: light bursts out of the gap between the wings, a ring runs over the ground, splinters of light fly. Frames 0 to 3."""
    def build(m, f):
        t = (.15, .5, .85, 1.2)[f]
        k = (1, .8, .45, .08)[f]
        m.brick('g', (-1.0 * k, .5, -2.6), (1.0 * k, SLAM_H * .97, -2.2), 'white_light')
        for i in range(14):                                            # out of the gap to both sides
            s, y = (-1 if i % 2 else 1), 4 + (i // 2) * 8.4
            d = V((s, (y - SLAM_H * .45) * .012, -.42 - .1 * (i % 3)))
            m.ray(f'r{i}', V((0, y, -3)) + d * 30 * t * (f > 1) * .6, V((0, y, -3)) + d * (10 + 34 * t), 3.4 * k, ('light_brass', 'starlight')[i % 3 == 0], .6, (0, 0, -1), parts=2)
        for i in range(20):
            a, b = i / 20, (i + .72) / 20
            r = 10 + 38 * t
            m.slab(f'o{i}', polar(a, r, .6), polar(b, r, .6), 3.0 * k, .8, (0, 1, 0), 'starlight')
        rnd = np.random.RandomState(3)
        for i in range(12):
            d = unit((rnd.rand() - .5, rnd.rand() * .8, -rnd.rand()))
            p = V((0, SLAM_H * .4, -2)) + d * (6 + 46 * t) - V((0, 12 * t * t, 0))
            with m.turned(place(tuple(p), x=200 * t * rnd.rand(), y=160 * t, z=220 * t * rnd.rand())):
                m.brick(f'p{i}', (-1.1 * k - .1, -.5 * k - .1, -.3), (1.1 * k + .1, .5 * k + .1, .3), 'brass_bright')
    return frames('the bang of the Slam', 4, build)


@doors
def slam_stays():
    """From Sequence 5 the Slam stays as a standing Door: its frame with starlight between, both wings ajar."""
    m = Thing('the Door of the Slam that stays')
    _slam_frame(m)
    for s in (-1, 1):
        _wing(m, f'w{s}', s, 34)
    top = top_of('pointed', SLAM_W, SLAM_H)
    for i in range(8):
        x0, x1 = -SLAM_W / 2 + SLAM_W * i / 8, -SLAM_W / 2 + SLAM_W * (i + 1) / 8
        y1 = top((x0 + x1) / 2)
        part = ('@sky', 1 - (i + 1) / 8, 1 - y1 / SLAM_H, 1 - i / 8, 1)
        m.panel(f'y{i}', ((x0 + x1) / 2, y1 / 2, 2.2), (0, 1, 0), (0, 0, -1), x1 - x0 + .04, y1, part, (part[0], part[3], part[2], part[1], part[4]))
    return m


# ------------------------------------------------------------------ Peephole, Wooden Door, the ban, the open body

@doors
def peephole():
    """The Peephole: a tiny round Door in a wall, a lens behind it. Frames 0 shut to 3 open. It is built to lie on a wall, its front to -Z."""
    def build(m, f):
        a = (0, 40, 85, 115)[f]
        m.loop('r', (0, 0, 0), 4.5, 1.5, 'brass', deep=1.8, segs=16)
        m.loop('q', (0, 0, -.7), 5.5, .5, 'brass_dark', deep=.8, segs=16)
        for i in range(8):
            t = i / 8 * TAU
            m.stud(f'n{i}', (math.sin(t) * 4.6, math.cos(t) * 4.6, -1.1), .42, 'brass_bright')
        m.panel('v', (0, 0, .5), (0, 1, 0), (0, 0, -1), 7.9, 7.9, '@sky_ground', '@sky_ground')
        m.disc('l', (0, 0, -.1), 3.7, 'glass', segs=12)
        with m.hinged((-3.9, 0, -1.0), a):
            m.disc('d', (0, 0, -1.35), 3.7, 'wood_night', segs=12)
            m.disc('e', (0, 0, -.95), 3.7, 'wood_night', segs=12)
            m.loop('c', (0, 0, -1.15), 3.5, .7, 'brass', deep=.8, segs=12)
            keyhole(m, 'k', (0, 0, -1.6), 3.4, 'brass_bright', .4)
            m.brick('h', (-4.6, -.8, -1.6), (-2.6, .8, -.9), 'brass')
    return frames('a tiny round Door in a wall', 4, build)


@doors
def peephole_hand():
    """From Sequence 3 a hand fits through the Peephole: it reaches out of the light, opens and grips. Frames 0 1 2."""
    def build(m, f):
        z = (-3, -9, -11)[f]
        m.loop('r', (0, 0, 0), 4.5, 1.2, 'brass', deep=1.8, segs=16)
        m.panel('v', (0, 0, .3), (0, 1, 0), (0, 0, -1), 6.2, 6.2, '@way_light', '@way_light')
        m.limb('a', [(0, 0, .3), (0, .4, z * .5), (0, 0, z)], 2.4, 1.7, 'robe', 8, n=3)
        m.limb('c', [(0, 0, z + .8), (0, 0, z - .4)], 2.1, 2.0, 'brass', 8, n=1)
        m.fist('h', (0, 0, z - .4), (0, .05, -1), (0, -1, 0), 6.4, 'glove', (.25, .05, .8)[f], 1.0, 1, None)
    return frames('a hand through the Peephole', 3, build)


@doors
def wooden_door():
    """The Wooden Door: a real one, made of three Worms of Star. They lie in its wood and glimmer, behind it stand the stars. Frames 0 shut to 4 open."""
    def build(m, f):
        w, h = 18.0, 36.0
        door(m, 'd', 'plain', 'arch', w, h, SWING[f], False, '@sky', leaf_deep=2.0, bar=3.4, frame=True, metal='brass')
        with m.hinged((-w / 2, 0, -.9), SWING[f]):
            for i, pts in enumerate((((-5, 5, 0), (-1, 9, 0), (-5, 13, 0), (0, 17, 0)), ((5, 26, 0), (1, 22, 0), (4, 18, 0), (0, 13.6, 0)), ((-5, 27, 0), (-1, 24, 0), (-4, 20.6, 0)))):
                worm(m, f'w{i}', [(x, y, -1.5) for x, y, _ in pts], .95, 'starlight', 'light_brass', 6, segs=5)
        for s in (-1, 1):
            x = s * (w / 2 + 1.7)
            for i in range(3):
                m.star(f'c{s}{i}', (x, 6 + i * 9, -2.8), 1.7, 'light_brass', parts=1)
        m.star('t', (0, h + 4.6, -2.2), 3.4, 'brass_bright', core='starlight')
        m.brick('s', (-14, 0, -6.4), (14, .9, -2.4), 'wood_edge')
    return frames('a real door with stars behind it', 5, build)


@doors
def ban_door():
    """A ban on teleporting, as this Pathway sees it: a rusty, heavy door in chains. Frames 0 shut, 1 the chains burst, 2 to 4 it grinds open."""
    def build(m, f):
        w, h = 26.0, 40.0
        door(m, 'd', 'rust', 'square', w, h, (0, 0, 24, 58, 92)[f], False, '@way_light', deep=4.4, leaf_deep=3.4, handle=False, hinges=3)
        for s in (-1, 1):
            x = s * (w / 2 + 2.3)
            for i in range(5):
                m.stud(f'n{s}{i}', (x, 4 + i * 8.4, -3.8), 1.3, 'rust')
        fall = (0, .35, 1, 1, 1)[f]
        for q, (a, b) in enumerate((((13.6, 34, 0), (-13.6, 8, 0)), ((-13.6, 34, 0), (13.6, 8, 0)))):
            a, b = V(a, float), V(b, float)
            pts = []
            for i in range(9):
                p = lerp(a, b, i / 8)
                far = abs(i / 8 - .5) * 2                              # what hung in the middle falls first
                drop = fall * (1 - far * .3)
                pts.append((p[0] * (1 + .12 * drop), max(.9, p[1] * (1 - drop)), -5.6 - q * .9 - drop * (3 + q * 2 + i % 3)))
            m.chain(f'c{q}', pts, 2.4, .75, 'iron', 14)
        y, k = lerp(21, 1.6, fall), 1 if f < 2 else .9
        with m.turned(place((0, y, -7.6 - fall * 3), x=80 * fall, z=20 * fall, size=k)):
            m.brick('lb', (-4, -4, -1.6), (4, 3, 1.6), 'rust')
            m.brick('lt', (-3, -3, -2.0), (3, 2, -1.5), 'rust_dark')
            m.arch('la', [(3, 3, 0), (3, 5.4, 0), (1.8, 7, 0), (-1.8, 7, 0), (-3, 5.4, 0), (-3, 3 + fall * 2, 0)], 1.3, 1.3, 'iron')
            keyhole(m, 'lk', (0, -.6, -2.2), 3.4, 'iron_dark' if f == 0 else 'light_brass', .4)
    return frames('a rusty, heavy door: a ban', 5, build)


@doors
def body_door():
    """Open Yourself: a small Door in the chest and one in the back, stars between them. What flies in on one side leaves on the other.
    Its middle is the middle of the chest. Frames 0 shut to 3 open."""
    def build(m, f):
        a = (0, 40, 85, 120)[f]
        w, h = 7.0, 10.0
        for q in (0, 1):
            with m.turned(place((0, 0, 0), y=180 * q)):
                with m.turned(place((0, -h / 2, -2.5))):
                    m.arch(f'f{q}', outline_of('arch', w, h, .5), 1.1, 1.0, 'brass_bright')
                    m.panel(f'y{q}', (0, h * .46, .5), (0, 1, 0), (0, 0, -1), w * .98, h * .9, '@sky')
                    top = top_of('arch', w, h)
                    with m.hinged((-w / 2, 0, -.3), a):
                        for i in range(4):
                            x0, x1 = -w / 2 + w * i / 4, -w / 2 + w * (i + 1) / 4
                            y1 = top((x0 + x1) / 2)
                            m.brick(f'l{q}{i}', (x0, .1, -.65), (x1, y1, 0), 'starlight_deep', {'north': ('@leaf_star', (i + 1) / 4, 1 - y1 / h, i / 4, 1), 'south': ('@leaf_star', i / 4, 1 - y1 / h, (i + 1) / 4, 1)})
                        m.stud(f'k{q}', (w * .32, h * .45, -.9), .55, 'light_brass')
        for i in range(6):
            t = i / 6 * TAU
            m.star(f's{i}', (math.sin(t) * (5.4 + f), math.cos(t) * (6.4 + f), -3), .8 + .3 * f, 'starlight', parts=1)
    return frames('a Door in a body', 4, build)


# ------------------------------------------------------------------ what you shut, what you open

def _padlock(m, name, c, k, open_=0.0, body='seals', trim='brass_bright', hole='night_deep', shackle='silver'):
    """A padlock with a star on it. open_: how far its shackle is out."""
    with m.turned(place(tuple(c), size=k)):
        m.brick(name + 'b', (-3.6, -3.4, -1.5), (3.6, 2.4, 1.5), body)
        m.brick(name + 't', (-4.0, 1.9, -1.8), (4.0, 2.9, 1.8), trim)
        m.brick(name + 'u', (-4.0, -4.0, -1.8), (4.0, -3.0, 1.8), trim)
        with m.hinged((2.4, 0, 0), open_ * 50):
            up = open_ * 2.6
            m.arch(name + 'a', [(2.4, 2.4 + up, 0), (2.4, 5 + up, 0), (1.5, 6.6 + up, 0), (-1.5, 6.6 + up, 0), (-2.4, 5 + up, 0), (-2.4, 2.6 + up, 0)], 1.2, 1.2, shackle)
        keyhole(m, name + 'k', (0, -.6, -1.7), 3.6, hole, .4)
        keyhole(m, name + 'j', (0, -.6, 1.7), 3.6, hole, .4)


@doors
def shut_block():
    """What you shut stays shut: chains of starlight round a chest or a lid (one block), a padlock in front. Frames 0 falls into place, 1 2 it locks."""
    def build(m, f):
        k = (1.35, 1.06, 1)[f]
        e = 8.5 * k
        for q in range(2):                                             # two rounds of chain, over the top and round the sides
            pts = [(-e, 8, -e), (-e, 8, e), (e, 8, e), (e, 8, -e), (-e, 8, -e)] if q == 0 else [(0, 8 - e, -e), (0, 8 - e, e), (0, 8 + e, e), (0, 8 + e, -e), (0, 8 - e, -e)]
            for i in range(4):
                a, b = V(pts[i], float), V(pts[i + 1], float)
                m.chain(f'c{q}{i}', [a, b], 2.0, .6, 'silver', 6)
        _padlock(m, 'l', (0, 7.4 + (8, 1, 0)[f], -e - 1.6), .92, (1, .5, 0)[f], 'seals', hole=('night_deep', 'night_deep', 'light_brass')[f])
    return frames('a block in chains of starlight', 3, build)


@doors
def shut_door():
    """The same for a door of two blocks: chains crossed over it from both sides, a padlock where they meet. Frames 0 1 2."""
    def build(m, f):
        k = (1.3, 1.05, 1)[f]
        for q, z in ((0, -3.4), (1, 3.4)):
            for s in (-1, 1):
                m.chain(f'c{q}{s}', [(s * 8 * k, 30 * k, z * k), (0, 16, z * k * 1.15), (-s * 8 * k, 2 / k, z * k)], 2.0, .6, 'silver', 12)
        _padlock(m, 'l', (0, 15 + (9, 1, 0)[f], -5.4 * k), .95, (1, .5, 0)[f], 'seals', hole=('night_deep', 'night_deep', 'light_brass')[f])
    return frames('a door in chains of starlight', 3, build)


@doors
def springs_open():
    """Something opens that was shut: the padlock's shackle jumps, the chain flies off in links. Frames 0 1 2."""
    def build(m, f):
        t = (0, .45, 1)[f]
        _padlock(m, 'l', (0, 8 - 5 * t * t, -2 - 3 * t), 1.0, min(1, t * 1.6), 'seals', hole='light_brass')
        rnd = np.random.RandomState(8)
        for i in range(12):
            a = i / 12 * TAU
            d = V((math.sin(a), math.cos(a) * .9 + .3, -.6 * rnd.rand()))
            p = V((0, 8, 0)) + d * (6 + 13 * t) - V((0, 7 * t * t, 0))
            with m.turned(place(tuple(p), x=300 * t * rnd.rand(), z=math.degrees(-a) + 200 * t * (rnd.rand() - .5), size=1 - .35 * t)):
                m.loop(f'c{i}', (0, 0, 0), 1.3, .55, 'silver', segs=6, normal=(0, 0, -1) if i % 2 else (1, 0, 0))
        rays(m, 'r', (0, 8, 0), 8, 2 + 7 * t, 3 + 13 * t, 1.6 * (1.05 - t), 'light_brass')
    return frames('a lock that springs open', 3, build)


# ------------------------------------------------------------------ Open or Close Everything

@doors
def world_opens():
    """Open Everything: over your head a wheel of twenty-four Doors swings open at once round a great keyhole of light. 14 blocks wide. Frames 0 to 4."""
    def build(m, f):
        a = SWING[f]
        keyhole(m, 'k', (0, 0, 0), 26 + f * 3, 'white_light', 1.6)
        keyhole_ring(m, 'r', (0, 0, 0), 26 + f * 3, 3.0, 'brass_bright', 3.4, more=2.4)
        for q, (n, r, w, h, looks) in enumerate(((10, 38, 13, 26, ('pattern', 'star')), (14, 74, 17, 34, ('plain', 'nail', 'golem', 'star', 'thin')))):
            m.loop(f'o{q}', (0, 0, 2), r - 5, 1.2, 'light_brass', segs=30)
            for i in range(n):
                with m.turned(place((0, 0, 0), z=-360 * i / n)):
                    door(m, f'd{q}{i}', looks[i % len(looks)], 'square', w, h, a, False, '@way_light', step=False, c=(0, r, 0), handle=False, hinges=1)
        rays(m, 's', (0, 0, 3), 12, 24, 32 + f * 22, 5, 'light_brass_thin', uneven=.2)
    return frames('twenty-four Doors that open at once', 5, build)


@doors
def world_shuts():
    """Close Everything: one single lock. It hangs over the world, seven blocks high, and its shackle falls shut in a ring of chain. Frames 0 open to 3 shut."""
    def build(m, f):
        open_ = (1, .55, .12, 0)[f]
        with m.turned(place((0, 0, 0), size=9)):
            _padlock(m, 'l', (0, 0, 0), 1.0, open_, 'night_stone', 'brass', ('night_deep', 'night_deep', 'light_brass', 'white_light')[f], 'silver')
            m.star('s', (0, -1, -2.4), 1.0, 'starlight', thick=.2)
        r = (86, 80, 74, 70)[f]
        chain_ring(m, 'c', (0, 0, 0), r, 'silver', 32, 3.6, a0=f * .01, a1=1 + f * .01, trim='silver_dark')
        for i in range(12):
            t = i / 12 * TAU
            d = V((math.sin(t), math.cos(t), 0))
            m.ray(f'r{i}', d * (r - 6), d * (r - 6 - (0, 2, 8, 22)[f]), (.2, 1, 2, 3)[f], 'light_brass', .8, (0, 0, -1), parts=1)
    return frames('one lock for the whole world', 4, build)
