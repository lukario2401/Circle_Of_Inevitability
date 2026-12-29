"""Parts that more than one shelf needs. The most important one is door(...): every Door of the Pathway is one call of it.

    door(m, 'd', open_=80, look='golem', shape='arch', behind='@way_light')          a Door: its frame, one leaf (or two), what is behind it
    LOOKS_OF_DOORS                          the looks: plain, nail, pattern, golem, star, nested (Sequence 9, 7, 5, 4, 2, 0), thin, rust, ...
                                            a new look is one line there (and a picture for its leaf in textures.py)
    SHAPES                                  square, arch, pointed, round, low, tall: how the top of the opening runs
    keyhole(m, 'k', c, h, look)             a keyhole as a solid sign           keyhole_ring: the hole's rim, open in its middle
    key(m, 'k', long, look, head='star')    a key along -Z ... its bow at the pivot's height, its bit in front
    sign(m, 's', authority, c, r, state)    the sign of an authority: 'off', 'on' or 'lit', about r big
    worm(m, 'w', pts, r)                    a Worm of Star: bent light, rings like small doors
    chain_ring, spark_star, trail, hinge, sky_card ...
"""
import math

import numpy as np

from kit import front_to, NAMES, TAU, V, ball, ease, lathe, lerp, lid, place, polar, through, unit

# ------------------------------------------------------------------ Doors

LOOKS_OF_DOORS = {                                                     # frame, trim, leaf picture, its edge, handle; how thick the frame is
    'plain': dict(frame='wood', trim='wood_edge', leaf='@leaf_plain', edge='wood_edge', metal='iron', bar=2.4),
    'nail': dict(frame='wood_dark', trim='iron', leaf='@leaf_nail', edge='wood_dark', metal='iron', bar=2.8),
    'pattern': dict(frame='wood_night', trim='brass', leaf='@leaf_pattern', edge='wood_night_edge', metal='brass', bar=3.0),
    'golem': dict(frame='stone_dark', trim='stone', leaf='@leaf_golem', edge='night', metal='silver', bar=3.4),
    'star': dict(frame='night_stone', trim='brass', leaf='@leaf_star', edge='starlight_deep', metal='brass_bright', bar=3.0),
    'nested': dict(frame='starlight_dim', trim='brass_bright', leaf='@leaf_nested', edge='starlight', metal='light_brass', bar=2.4),
    'thin': dict(frame='starlight', trim='starlight_dim', leaf='@leaf_thin', edge='starlight_dim', metal='starlight', bar=1.1),
    'rust': dict(frame='rust_dark', trim='rust', leaf='@leaf_rust', edge='rust_dark', metal='rust', bar=4.6),
}

SHAPES = ('square', 'arch', 'pointed', 'round', 'low', 'tall')


def top_of(shape, w, h):
    """The height of the opening over the ground at x (-w/2 .. w/2)."""
    r = w / 2
    if shape == 'arch':
        return lambda x: h - r + math.sqrt(max(0, r * r - x * x))
    if shape == 'pointed':
        return lambda x: h - (abs(x) / r) ** 1.5 * r * 1.15
    if shape == 'round':
        return lambda x: h / 2 + (h / 2) * math.sqrt(max(0, 1 - (x / r) ** 2))
    if shape == 'low':
        return lambda x: h - r * .42 + math.sqrt(max(0, 1 - (x / r) ** 2)) * r * .42
    return lambda x: h


def foot_of(shape, w, h):
    if shape == 'round':
        return lambda x: h / 2 - (h / 2) * math.sqrt(max(0, 1 - (x / (w / 2)) ** 2))
    return lambda x: 0


def outline_of(shape, w, h, more=0.0, n=8):
    """The opening's edge from the lower +X corner over the top to the lower -X corner, 'more' wider all round."""
    r = w / 2 + more
    if shape == 'round':
        return [(math.cos(a) * r, h / 2 + math.sin(a) * (h / 2 + more), 0) for a in np.linspace(-math.pi / 2 + .02, 1.5 * math.pi - .02, n * 2 + 1)]
    if shape == 'square' or shape == 'tall':
        return [(r, 0, 0), (r, h + more, 0), (-r, h + more, 0), (-r, 0, 0)]
    top = top_of(shape, w + more * 2, h + more)
    xs = np.cos(np.linspace(0, math.pi, n + 1)) * r
    return [(r, 0, 0)] + [(x, top(x * .9999), 0) for x in xs] + [(-r, 0, 0)]


def door(m, name, look='plain', shape='square', w=16.0, h=32.0, open_=0.0, double=False, behind='@way_light', frame=True, step=True, deep=3.0, leaf_deep=1.6,
         c=(0, 0, 0), handle=True, strips=6, leaf=None, inset=2.6, lamp=None, hinges=2, bar=None, **changes):
    """A Door that stands at c, its front (where its leaf swings to) at -Z. open_: degrees. behind: what is seen through it (None: nothing at all).
    look: a name of LOOKS_OF_DOORS or such a dict; changes: single entries of it. The same pieces at every angle, so its frames glide."""
    k = {**(LOOKS_OF_DOORS[look] if isinstance(look, str) else look), **changes}
    if leaf:
        k['leaf'] = leaf
    bar = bar or k['bar']
    r, top, foot = w / 2, top_of(shape, w, h), foot_of(shape, w, h)
    with m.turned(place(tuple(c))):
        if behind:
            n = strips if shape != 'square' and shape != 'tall' else 1
            for i in range(n):                                         # the picture, cut to the opening
                x0, x1 = -r + w * i / n, -r + w * (i + 1) / n
                y0, y1 = foot((x0 + x1) / 2), top((x0 + x1) / 2)
                if behind.startswith('@'):
                    part = (behind, (r - x1) / w, 1 - y1 / h, (r - x0) / w, 1 - y0 / h)
                    back = (behind, part[3], part[2], part[1], part[4])
                else:
                    part = back = behind
                m.panel(f'{name}y{i}', ((x0 + x1) / 2, (y0 + y1) / 2, inset - .4), (0, 1, 0), (0, 0, -1), (x1 - x0) + .04, y1 - y0, part, back)
        if frame:
            line = outline_of(shape, w, h, bar / 2)
            m.arch(name + 'f', line, bar, deep * 1.6, k['frame'])
            m.arch(name + 'g', [V(p) + (0, 0, -deep * .82) for p in outline_of(shape, w, h, bar * .28)], bar * .42, .8, k['trim'])
            if step and shape != 'round':
                m.brick(name + 's', (-r - bar * 1.3, 0, -deep), (r + bar * 1.3, 1.1, deep), k['trim'])
        halves = ((-1, r, r), (1, -r, r)) if double else ((1, -r, w),)
        for q, (side, hx, wide) in enumerate(halves):                  # side: to which side the leaf lies from its hinge
            n = max(2, strips // len(halves)) if shape not in ('square', 'tall') else 1
            with m.hinged((hx, 0, -deep * .3), side * open_):
                for i in range(n):
                    x0, x1 = hx + side * wide * i / n, hx + side * wide * (i + 1) / n
                    mid = (x0 + x1) / 2
                    y0, y1 = foot(mid) + .15, top(mid) - .15
                    u0, u1 = sorted((i / n, (i + 1) / n))
                    lo, hi = min(x0, x1), max(x0, x1)
                    pic = k['leaf']
                    if pic.startswith('@'):                            # the picture's left is the hinge; seen from the front -X lies right
                        front = (pic, u1, 1 - y1 / h, u0, 1 - y0 / h) if side > 0 else (pic, u0, 1 - y1 / h, u1, 1 - y0 / h)
                        rear = (pic, front[3], front[2], front[1], front[4])
                    else:
                        front = rear = pic
                    skip = [s for s, no in (('west', (i > 0) if side > 0 else (i < n - 1)), ('east', (i < n - 1) if side > 0 else (i > 0))) if no and shape in ('square', 'tall')]
                    m.brick(f'{name}l{q}{i}', (lo, y0, -deep * .3 - leaf_deep / 2), (hi, y1, -deep * .3 + leaf_deep / 2), k['edge'], {'north': front, 'south': rear}, skip)
                z = -deep * .3
                for i in range(hinges):
                    y = h * (.18 + .58 * i / max(1, hinges - 1))
                    a, b = hx + side * .2, hx + side * wide * .34
                    m.brick(f'{name}i{q}{i}', (min(a, b), y - .55, z - leaf_deep * .5 - .35), (max(a, b), y + .55, z - leaf_deep * .5), k['metal'])
                    m.brick(f'{name}j{q}{i}', (hx - .7, y - 1.1, z - leaf_deep * .5 - .55), (hx + .7, y + 1.1, z - leaf_deep * .5 + .5), k['metal'])
                if handle:
                    x, y = hx + side * wide * .86, h * .47
                    for e in (-1, 1):
                        zz = z + e * leaf_deep / 2
                        m.brick(f'{name}p{q}{e}', (x - .9, y - 2.2, min(zz, zz + e * .3)), (x + .9, y + 2.2, max(zz, zz + e * .3)), k['metal'])
                        m.stud(f'{name}k{q}{e}', (x, y + .5, zz + e * 1.2), .95, k['metal'])
        if lamp:
            m.star(name + 'x', (0, h + bar * 1.5, -deep * .9), 2.6, lamp, thick=.7)


# ------------------------------------------------------------------ keyholes and keys

def keyhole(m, name, c, h, look, thick=.8, normal=(0, 0, -1)):
    """A solid keyhole, h high: a round head on a foot that widens."""
    k = h / 10
    with m.turned(front_to(c, normal)):
        r = 2.95 * k
        for i in range(4):                                             # the round head: four bars across each other
            with m.turned(place((0, 2.1 * k, 0), z=45 * i)):
                m.brick(f'{name}a{i}', (-r * .414, -r, -thick / 2 - i * .012), (r * .414, r, thick / 2 + i * .012), look)
        for i in range(4):
            w = (1.0 + i * .42) * k
            m.brick(f'{name}b{i}', (-w, (-5 + (3 - i) * 1.45) * k, -thick / 2), (w, (-5 + (4 - i) * 1.45) * k + .02, thick / 2), look)


def keyhole_line(h, more=0.0, n=14):
    """The outline of a keyhole, h high, 'more' wider all round."""
    k = h / 10
    r, y0 = 2.9 * k + more, 2.1 * k
    a0 = math.asin(min(.95, (1.0 * k + more) / r))
    pts = [(math.sin(a) * r, y0 - math.cos(a) * r, 0) for a in np.linspace(a0, TAU - a0, n)]
    return [(2.3 * k + more, -5 * k - more, 0)] + pts + [(-2.3 * k - more, -5 * k - more, 0)]


def keyhole_ring(m, name, c, h, w, look, depth=1.0, normal=(0, 0, -1), more=0.0):
    with m.turned(front_to(c, normal)):
        m.outline(name, keyhole_line(h, more), w, depth, look, closed=True)


def key(m, name, long, look='brass', trim='brass_bright', gem='starlight', bow='star', thick=1.0):
    """A key that lies along -Z (its bit in front), round x = y = 0, from z +long*.36 (its bow) to -long*.64."""
    k = long / 20 * thick
    z0, z1 = long * .16, -long * .62
    m.limb(name + 's', [(0, 0, z0), (0, 0, z1)], .82 * k, .72 * k, look, 8, n=2)
    for i, z in enumerate((z0 - .4 * k, z0 - 2.4 * k, z1 + 1.0 * k)):
        m.ring_of(f'{name}r{i}', (0, 0, z), 1.05 * k, .8 * k, .5 * k, trim, 8, (0, 0, 1))
    for i, (dz, d) in enumerate(((1.0, 3.6), (2.6, 2.4), (4.2, 3.8))):           # the bit: teeth that hang down
        z = z1 + dz * k
        m.brick(f'{name}t{i}', (-.45 * k, -d * k, z - .6 * k), (.45 * k, 0, z + .6 * k), look)
        m.brick(f'{name}u{i}', (-.55 * k, -d * k, z - .7 * k), (.55 * k, -d * k + .7 * k, z + .7 * k), trim)
    c, r = (0, 0, z0 + 3.4 * k), 3.3 * k
    if bow == 'star':
        with m.turned(place(c, y=90)):
            m.loop(name + 'l', (0, 0, 0), r, .85 * k, look, deep=.95 * k, segs=16)
            m.star(name + 'w', (0, 0, 0), r * .92, gem, thick=.7 * k)
        for i in range(4):
            a = i / 4 * TAU + TAU / 8
            m.stud(f'{name}d{i}', (0, math.sin(a) * (r + .5 * k), c[2] + math.cos(a) * (r + .5 * k)), .62 * k, trim)
    else:                                                              # an old one: three rings
        with m.turned(place(c, y=90)):
            for i, a in enumerate((0, 1 / 3, 2 / 3)):
                m.loop(f'{name}l{i}', (math.sin(a * TAU) * r * .62, math.cos(a * TAU) * r * .62, 0), r * .52, .7 * k, look, deep=.9 * k, segs=10)


# ------------------------------------------------------------------ the seven signs

def chain_ring(m, name, c, r, look, links=8, w=None, normal=(0, 0, -1), a0=0.0, a1=1.0, trim=None):
    """A ring of chain links that faces 'normal'."""
    w = w or r * .17
    long = TAU * r / links * abs(a1 - a0) * .74
    with m.turned(front_to(c, normal)):
        for i in range(links):
            a = (a0 + (a1 - a0) * (i + .5) / links) * TAU
            d = V((math.sin(a), math.cos(a), 0))
            t = V((math.cos(a), -math.sin(a), 0))
            if i % 2 == 0:                                             # lies flat: a long ring
                for s in (-1, 1):
                    m.slab(f'{name}{i}l{s}', d * (r + s * w * .95) - t * long * .5, d * (r + s * w * .95) + t * long * .5, w * .75, w * .9, (0, 0, -1), look)
                    m.slab(f'{name}{i}e{s}', d * (r - w * 1.3) + t * s * long * .56, d * (r + w * 1.3) + t * s * long * .56, w * .75, w * .9, (0, 0, -1), look)
            else:                                                      # stands on edge: a bar
                m.slab(f'{name}{i}b', d * r - t * long * .82, d * r + t * long * .82, w * .8, w * 2.6, (0, 0, -1), trim or look)


def sign(m, name, which, c=(0, 0, 0), r=4.0, state='on', thick=.9, normal=(0, 0, -1), look=None, spread=1.0):
    """The sign of an authority, r = half its height. state: 'off' dark, 'on' its colour, 'lit' of light, or look= any material.
    spread: how far its parts have come apart (1 = as it should be)."""
    look = look or which + {'off': '_off', 'on': '', 'lit': '_light', 'dark': '_dark'}[state]
    with m.turned(front_to(c, normal)):
        if which == 'door':
            keyhole(m, name, (0, 0, 0), r * 2, look, thick)
        elif which == 'position':
            m.star(name, (0, 0, 0), r * 1.12, look, w=r * .5, thick=thick)
        elif which == 'replication':                                   # an open book, seen from the front
            for s in (-1, 1):
                for i in range(3):
                    x0, x1 = s * r * (.06 + i * .34), s * r * (.06 + (i + 1) * .34)
                    y = (.0, .12, .02)[i] * r
                    m.slab(f'{name}p{s}{i}', ((x0 + x1) / 2, r * .62 + y, 0), ((x0 + x1) / 2, -r * .5 + y, 0), abs(x1 - x0) * 1.02, thick, (0, 0, -1), look)
                m.slab(f'{name}c{s}', (s * r * .02, -r * .66, 0), (s * r * 1.12, -r * .56, 0), r * .16, thick * 1.2, (0, 0, -1), look)
            m.brick(name + 's', (-r * .07, -r * .74, -thick * .6), (r * .07, r * .6, thick * .6), look)
        elif which == 'space':                                         # a torn line
            pts = [(r * .34, r * 1.05), (-r * .18, r * .46), (r * .3, r * .2), (-r * .34, -r * .26), (r * .16, -r * .46), (-r * .3, -r * 1.05)]
            m.crack(name, [(x, y, 0) for x, y in pts], r * .56, look, thick, power=.45)
        elif which == 'concealment':                                   # a closed eye
            lidline = [(math.cos(a) * r * 1.05, math.sin(a) * r * .5 + r * .22, 0) for a in np.linspace(math.pi * 1.04, math.pi * 1.96, 9)]
            m.arch(name + 'l', lidline, r * .24, thick, look)
            for i in range(5):
                a = math.pi * (1.14 + .18 * i)
                p = V((math.cos(a) * r * 1.02, math.sin(a) * r * .5 + r * .22, 0))
                d = unit(V((math.cos(a) * .8, math.sin(a) * 1.4, 0)))
                m.slab(f'{name}h{i}', p + d * r * .52, p, r * .17, thick * .8, (0, 0, -1), look)
        elif which == 'conceptualization':                             # a small constellation
            pts = V([(-.88, .3), (-.28, .78), (.28, .2), (.9, .58), (.5, -.62), (-.42, -.7)]) * r * spread
            for i, (a, b) in enumerate(((0, 1), (1, 2), (2, 3), (2, 4), (4, 5), (5, 0))):
                p, q = V((*pts[a], 0)), V((*pts[b], 0))
                m.slab(f'{name}n{i}', lerp(p, q, .1), lerp(p, q, .9), r * .09, thick * .5, (0, 0, -1), look)
            for i, p in enumerate(pts):
                m.star(f'{name}s{i}', (*p, 0), r * (.36 if i % 2 else .27), look, w=r * .19, thick=thick)
        else:
            chain_ring(m, name, (0, 0, 0), r * .8, look, 8, r * .15)


# ------------------------------------------------------------------ light and stars

def spark_star(m, name, c, r, look='starlight', count=3, seed=0, size=(.5, 1.2)):
    """A few small stars round c."""
    rnd = np.random.RandomState(seed)
    for i in range(count):
        d = unit(rnd.rand(3) - .5)
        s = lerp(size[0], size[1], rnd.rand())
        m.star(f'{name}{i}', V(c, float) + d * r * (.6 + .5 * rnd.rand()), s, look, thick=s * .3, parts=1)


def scatter(m, name, count, box, look, size=(.5, 1.3), seed=0, c=(0, 0, 0), thick=.3):
    """Small four-pointed stars strewn through a box (half its width, height, depth)."""
    rnd = np.random.RandomState(seed)
    for i in range(count):
        p = V(c, float) + (rnd.rand(3) * 2 - 1) * V(box, float)
        s = lerp(size[0], size[1], rnd.rand() ** 2)
        m.star(f'{name}{i}', p, s, look[i % len(look)] if isinstance(look, (tuple, list)) else look, thick=s * thick, parts=1, spin=rnd.rand() * .4)


def rays(m, name, c, count, r0, r1, w, look, normal=(0, 0, -1), thick=.4, seed=0, uneven=.35, spin=0.0):
    """Flat rays round a point."""
    rnd = np.random.RandomState(seed)
    with m.turned(front_to(c, normal)):
        for i in range(count):
            a = i / count * TAU + spin
            d = V((math.sin(a), math.cos(a), 0))
            m.ray(f'{name}{i}', d * r0, d * (r0 + (r1 - r0) * (1 - uneven * rnd.rand())), w, look, thick, (0, 0, -1), parts=2)


def worm(m, name, pts, r=1.0, look='starlight', ring='light_brass', n=7, eye='white_light', segs=6):
    """A Worm of Star: a bent body of light in rings, each like a small door; thinner to both ends."""
    line = through([V(p, float) for p in pts], n)
    for i in range(n):
        t = (i + .5) / n
        w = r * (.45 + .75 * math.sin(math.pi * min(1, .12 + t * .86)))
        m.limb(f'{name}b{i}', [lerp(line[i], line[i + 1], .06), lerp(line[i], line[i + 1], .94)], w * .94, w * .9, look, segs, n=1)
        way = unit(line[i + 1] - line[i])
        if i:
            m.ring_of(f'{name}r{i}', tuple(line[i]), w * 1.04, r * .24, r * .26, ring, segs, way)
    way = unit(line[0] - line[1])
    ball(m, name + 'h', tuple(line[0]), r * .7, eye, 6, 3)
    for s in (-1, 1):                                                  # feelers of light
        side = unit(np.cross(way, (.1, 1, .2)))
        m.ray(f'{name}f{s}', line[0], line[0] + (way + side * s * .8) * r * 2, r * .34, ring, r * .16, np.cross(way, side), parts=1)


def ground(m, name, pic, size, y=.12):
    """A picture on the ground, seen from above and below."""
    m.flat(name, pic, size, y)


def planet(m, name, c, r, which, ring=False, tilt=18, segs=10):
    """One of the nine planets (ways.PLANETS), r its radius."""
    with m.turned(place(tuple(c), z=tilt)):
        ball(m, name, (0, 0, 0), r, '@planet_' + which, segs, 6)
        for s in (-1, 1):
            lid(m, f'{name}p{s}', (0, r * .955 * s, 0), r * .3, 'pole_' + which, (0, s, 0), segs)
        if ring:
            m.panel(name + 'r', (0, 0, 0), (0, 0, -1), (.0, 1, .0), r * 4.6, r * 4.6, '@planet_ring', '@planet_ring')


def flat_person(m, name, look, k=1.0, lift=(0, 0)):
    """A person as a flat shape of light, front and back alike, standing at the pivot: seven panels where a doll needs two hundred.
    lift: how far the left and the right arm are raised (0 hangs, 1 straight up)."""
    m.panel(name + 'b', (0, 17 * k, 0), (0, 1, 0), (0, 0, -1), 8.6 * k, 12 * k, look, look)
    m.disc(name + 'h', (0, 27.4 * k, 0), 4.0 * k, look, segs=8)
    for i, s in enumerate((-1, 1)):
        m.panel(f'{name}l{s}', (s * 2.3 * k, 5.4 * k, 0), (0, 1, 0), (0, 0, -1), 3.7 * k, 10.8 * k, look, look)
        a = math.radians(-172 * lift[i] + 6)
        d = V((s * math.sin(-a), -math.cos(a), 0)) if lift[i] else V((s * .12, -.99, 0))
        root = V((s * 5.6 * k, 22 * k, 0))
        m.panel(f'{name}a{s}', root + d * 5.6 * k, -d, (0, 0, -1), 2.6 * k, 11.6 * k, look, look)


def slit(m, name, line, half, pic, lip, lip_w, z=0.0, depth=.9, cols=None):
    """An opening in the air whose middle runs along 'line' [(x, y)] and which is 2 * half(t) high: upright strips of one picture, one lip above
    and one below that run without a gap. line goes from +X to -X."""
    n = len(line) - 1
    for i in range(n):
        (x0, y0), (x1, y1) = line[i], line[i + 1]
        h0, h1 = half(i / n), half((i + 1) / n)
        uv = (pic, i / n, 0, (i + 1) / n, 1)
        m.panel(f'{name}v{i}', ((x0 + x1) / 2, (y0 + y1) / 2, z + .2), (0, 1, 0), (0, 0, -1), abs(x1 - x0) * 1.02, h0 + h1, uv, uv)
        for s in (-1, 1):
            m.slab(f'{name}l{i}{s}', (x1, y1 + s * h1, z), (x0, y0 + s * h0, z), lip_w, depth, (0, 0, -1), lip, ext=.12)
