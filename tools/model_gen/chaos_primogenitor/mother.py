"""Madame and Divine Mother of the Chaos Primogenitor: the oak branch wreathed in mistletoe and its dew, the grave that opens, the arms of light and
branches and what they hold, the nine little gods (god_NAME, and god_NAME_b: the part of each that moves by itself), what the world does when one
of them cries, the skin that is shed and the child that takes a blow. Shelf 'higher'. Pictures: higher_skins.py.
"""
import math

import numpy as np

import higher_skins  # noqa: F401
from banshee import higher
from kit import TAU, Thing, V, art, ball, ease, facing, frames, grown, lathe, lid, named, place, puff, through, unit

NATURES = ('sun', 'storm', 'winter', 'night', 'grave', 'war', 'stars', 'fate', 'mind')
FRONT = (0, 0, -1)


def _both(m, name, c, w, h, look, up=(0, 1, 0), thick=0.0, back=None):
    """A picture that looks to the front and to the back."""
    m.panel(name, V(c, float) + (0, 0, -thick / 2), up, FRONT, w, h, look, look if not thick else None) if not thick else (
        m.panel(name, V(c, float) + (0, 0, -thick / 2), up, FRONT, w, h, look),
        m.panel(name + '_r', V(c, float) + (0, 0, thick / 2), up, (0, 0, 1), w, h, back or look))


# ------------------------------------------------------------------ the oak branch and its dew

def _mistletoe(m, name, c, r, seed):
    """A ball of forked pale twigs, two thick leaves at every end, white berries in the forks."""
    rnd = np.random.RandomState(seed)
    c = V(c, float)
    n = 10
    for i in range(n):
        y = 1 - 2 * (i + .5) / n
        a = i * 2.4
        k = math.sqrt(1 - y * y)
        d = V((math.cos(a) * k, y, math.sin(a) * k))
        side = unit(np.cross(d, (.3, .9, .2)))
        m.root(f'{name}s{i}', [c, c + d * r * .32 + side * .3, c + d * r * .58], .3, .18, 'mistletoe', 4, ends=False)
        for e in (-1, 1):
            root = c + d * r * .56
            m.leaf(f'{name}l{i}{e}', root, root + unit(d + side * e * .85) * r * (.44 + .1 * rnd.rand()), r * .2, d + side * -e * .5, '@leaf_mistletoe', bend=.3, parts=1, fold=12)
        if i % 2 == 0:
            for e in (-1, 0, 1):
                p = c + d * r * .66 + side * e * r * .12
                m.brick(f'{name}b{i}{e}', p - r * .085, p + r * .085, 'berry')


@higher
def pomelo_branch():
    m = Thing('a branch of oak held by its thick end, wreathed in mistletoe, 46 long, its tip up and to the front, drops of dew hanging from it. The hand is at the pivot 8,8,8: shake it with .roll() and .pitch()')
    at = lambda x, y, z: V((x, y + 8, z), float)
    main = through([at(0, -2.5, 6), at(0, 0, 0), at(1.4, 5, -9), at(-1.2, 9, -20), at(1.6, 11, -30), at(0, 15, -39)], 10)
    m.root('main', main, 1.5, .4, '@bark_skin', 6)
    rnd = np.random.RandomState(5)
    ends = [(main[-1], unit(main[-1] - main[-2]))]
    for i in range(7):
        base = main[2 + i]
        s = 1 if i % 2 else -1
        way = unit(V((s * 1.0, .45 + .3 * rnd.rand(), -.75)))
        long = 11 - .7 * i
        tip = base + way * long + (0, 1.4, 0)
        m.root(f'twig{i}', [base, base + way * long * .5 + (0, -.5, 0), tip], .6, .2, '@bark_skin', 4, n=3)
        ends += [(tip, way), (base + way * long * .55, unit(way + (-s * .5, .6, 0)))]
    for i, (p, d) in enumerate(ends):                                                              # tufts of oak leaves
        side = unit(np.cross(d, (0, 1, .1)))
        for k in range(4):
            a = (k - 1.5) * .62
            way = unit(d * math.cos(a) + side * math.sin(a) + (0, .12 * (k % 2) - .1, 0))
            m.leaf(f'oak{i}{k}', p, p + way * (6.4 + 1.6 * rnd.rand()), 4.4, (0, 1, .1), '@leaf_oak', bend=.8, fold=14, tilt=rnd.rand() * 30 - 15)
        if i % 3 == 0:
            q = p + side * .8 + (0, -1.6, 0)
            m.slab(f'as{i}', p, q, .22, .22, (1, 0, 0), 'twig')
            lathe(m, f'acorn{i}', [(.9, q[1] - .3), (.8, q[1] - 2.0), (.15, q[1] - 2.9)], 'straw', 5, cx=q[0], cz=q[2])
            lathe(m, f'cup{i}', [(.2, q[1] + .3), (1.1, q[1] - .2), (1.1, q[1] - .9)], 'bark_dark', 5, cx=q[0], cz=q[2])
    for i, (k, off, r) in enumerate(((3, (2.4, -2.6, 0), 6.2), (5, (-2.6, -1.8, 0), 7.0), (8, (1.4, -1.8, -1), 5.4))):
        _mistletoe(m, f'mis{i}', main[k] + off, r, i)
    for i in range(6):                                                                             # a vine of it winds along the wood
        p = main[1 + i]
        a = i * 1.9
        m.leaf(f'vine{i}', p, p + V((math.cos(a) * 3.4, math.sin(a) * 3.0 + .6, -2.0)), 1.5, (0, 1, .3), '@leaf_mistletoe', bend=.5, parts=1)
    for i in range(9):                                                                             # and the dew
        p, _ = ends[(i * 2 + 1) % len(ends)]
        m.panel(f'drop{i}', p + (rnd.rand() - .5, -3.4 - rnd.rand(), rnd.rand() - .5), (0, 1, 0), (.7 * (-1) ** i, 0, -1), 1.5, 2.2, '@dew_drop', '@dew_drop')
    return m


@higher
def dew_drops():
    m = Thing('eleven drops of dew that fall together, 40 wide, 20 high. White: .tint(). Unshaded, .seeThrough(). Pivot 8,8,8')
    rnd = np.random.RandomState(8)
    for i in range(11):
        a, r = i * 2.4, 3 + 17 * math.sqrt(i / 11)
        c = (math.cos(a) * r, 8 + rnd.rand() * 20 - 10, math.sin(a) * r)
        s = .8 + .7 * rnd.rand()
        for k in range(2):
            m.panel(f'd{i}{k}', c, (0, 1, 0), (1, 0, .01) if k else (0.01, 0, -1), 1.7 * s, 2.7 * s, '@dew_drop', '@dew_drop')
    return m


@higher
def dew_splash():
    def build(m, f):
        t = (.15, .6, 1.0)[f]
        n = 8
        rows = [[V((math.cos(-(k + .5 * 0) * TAU / n) * (2 + 5 * t) * w, h * (1.2 + 3.2 * math.sin(math.pi * min(.92, t * .9 + .1))), math.sin(-k * TAU / n) * (2 + 5 * t) * w)) for k in range(n)] for w, h in ((1.18, 1.0), (1.0, .02))]
        m.skin('crown', rows, '@crown_splash', back='@crown_splash')
        for i in range(8):
            a = (i + .25) * TAU / 8
            m.panel(f'bead{i}', (math.cos(a) * (2.4 + 7 * t), 1.4 + 5.6 * math.sin(math.pi * (.15 + .75 * t)), math.sin(a) * (2.4 + 7 * t)), (0, 1, 0), (math.cos(a), 0, math.sin(a)), 1.0, 1.0, '@dew_drop', '@dew_drop')
    return frames('the crown a drop throws up where it falls, 16 wide. 0 just struck .. 2 wide. White: .tint(). Unshaded, .seeThrough(), .frames(3).smooth(). Pivot 8,0,8', 3, build)


# ------------------------------------------------------------------ the grave

def _headstone(m, name, foot, lean=0.0, yaw=0.0, size=1.0):
    with m.turned(place(tuple(foot), y=yaw, z=lean)):
        s = size
        m.panel(name + 'f', (0, 9.6 * s, -1.6 * s), (0, 1, 0), (0, 0, -1), 14 * s, 19.2 * s, '@headstone')
        m.panel(name + 'b', (0, 9.6 * s, 1.6 * s), (0, 1, 0), (0, 0, 1), 14 * s, 19.2 * s, '@headstone')
        pts = [V((x, y, 0)) * s for x, y in ((-7, 0), (-7, 8), (-7, 16.2), (-5.4, 18.4), (-2.6, 19.2), (0, 19.4), (2.6, 19.2), (5.4, 18.4), (7, 16.2), (7, 8), (7, 0))]
        for i in range(len(pts) - 1):
            d = unit(pts[i + 1] - pts[i])
            m.panel(f'{name}e{i}', (pts[i] + pts[i + 1]) / 2, d, (-d[1], d[0], 0), 3.2 * s, float(np.linalg.norm(pts[i + 1] - pts[i])) * 1.05, 'stone')
        m.brick(name + 'foot', (-8.4 * s, 0, -2.8 * s), (8.4 * s, 2.2 * s, 2.8 * s), 'stone_dark')


@higher
def headstone():
    m = Thing('an old gravestone out of the ground, moss at its foot, two white lilies, 24 high. It looks to the north. Pivot 8,0,8')
    _headstone(m, 'stone', (0, .6, 0), 3)
    for i in range(6):
        a = i * TAU / 6 + .3
        ball(m, f'soil{i}', (math.cos(a) * 7, .2, math.sin(a) * 3.8), 2.6, 'soil' if i % 2 else 'moss', 6, 3, .2, i, .6)
    for i, (x, h, l) in enumerate(((-6.6, 13, -2), (-4.4, 9, 1.6))):
        tip = V((x + l, h, -4.6))
        m.root(f'stalk{i}', [(x, 0, -4.0), (x - .6, h * .6, -4.2), tip], .4, .28, '@stem_skin', 4, n=4)
        m.petals(f'lily{i}', tip, (l * .2, .8, -.5), 4.6, 6, '@petal_pale', .72, cup=-.3, parts=2, seed=i, w=2.0)
        m.leaf(f'lf{i}', (x, .6, -4.2), (x - 3, h * .6, -5.4), 1.4, (0, 0, -1), '@grass_blade', bend=1.0)
    return m


@higher
def grave():
    def build(m, f):
        t = (0, .25, .7, 1.0)[f]
        _headstone(m, 'stone', (0, 0, 19), -2 + 4 * t)
        for i in range(16):                                                                        # a bank of earth round the hole
            a = i * TAU / 16
            ball(m, f'bank{i}', (math.sin(a) * 11.4, .2, math.cos(a) * 17), 3.4 + .5 * (i % 3), 'soil' if i % 3 else 'soil_wet', 6, 3, .25, i, .5)
        m.panel('hole', (0, .25, 0), (0, 0, -1), (0, 1, 0), 20, 32, 'ink')
        m.panel('glow', (0, .35, 0), (0, 0, -1), (0, 1, 0), 18 * (.15 + .85 * t), 30 * (.15 + .85 * t), '@grave_glow')
        for s in (-1, 1):                                                                          # the lid: two slabs that tip outward
            ang = math.radians(128 * ease(.1, 1, t))
            hinge = V((s * 10.6, 1.4, 0))
            inw = V((-s * math.cos(ang), math.sin(ang), 0))
            up = V((s * math.sin(ang), math.cos(ang), 0))
            for k in range(3):
                z = -10.6 + 10.6 * k
                skew = V((0, 0, (k - 1) * 1.2 * t))
                m.slab(f'lid{s}{k}', hinge + skew + (0, 0, z) + up * .8, hinge + skew + (0, 0, z) + inw * (10.3 - .5 * (k % 2)) + up * .8, 10.3, 1.9, up, 'stone' if (k + (s > 0)) % 2 else 'stone_light')
                ball(m, f'mossy{s}{k}', hinge + (0, 0, z) + inw * (3 + 2 * k) + up * 1.6, 1.7, 'moss', 6, 3, .2, k, .4)
        for i in range(7):                                                                         # hands of pale root over its edge
            a = i * TAU / 7 + .3
            foot = V((math.sin(a) * 5.6, -3, math.cos(a) * 11))
            edge = V((math.sin(a) * 9.2, 0, math.cos(a) * 14.4))
            pts = through([foot, foot * .5 + edge * .5 + (0, 7 + i % 3 * 2, 0), edge + (0, 4.4, 0)], 6)
            k_ = ease(.12 + .05 * (i % 3), .9, t)
            k_ = max(.05, k_)
            line = grown(pts, k_)
            m.root(f'arm{i}', line, .95, .65, '@root_pale', 5)
            tip = line[-1]
            out = unit(edge * (1, 0, 1))
            across = V((out[2], 0, -out[0]))
            for j in range(4):
                b = out + across * (j - 1.5) * .45
                m.root(f'f{i}{j}', [tip, tip + (b * 1.6 + (0, .8, 0)) * k_, tip + (b * 3.2 + (0, -1.9, 0)) * k_], .42, .14, '@root_pale', 4)
    return frames('a grave that opens, 30 wide, 44 long, its stone behind it: 0 shut, 1 a crack with light in it, 2 the lid tips, hands of root over the edge, 3 open. .frames(4).smooth(). Pivot 8,0,8', 4, build)


# ------------------------------------------------------------------ the arms and what they hold

@higher
def light_arms():
    def build(m, f):
        grow, close = ((.06, .2), (1, 0), (1, 1))[f]
        for s in (-1, 1):
            sh = V((s * 8.4, 21.5, 2.0))
            elbow = V((s * (14.5 - 3.5 * close), 13.6 - .6 * close, -5.0 - 2 * close))
            wrist = V((s * (9.5 - 3.6 * close), 13.2 - .4 * close, -14.4 + .4 * close))
            line = grown(through([sh, (sh + elbow) / 2 + (s * 1.4, 1.0, .6), elbow, (elbow + wrist) / 2 + (s * .8, -.6, -.4), wrist], 9), grow)
            m.tube(f'arm{s}', line, lambda t: 1.5 - .5 * t, 'light', 6, up=(.1, 1, .2))
            for b in range(3):                                                                     # branches wind round it
                pts = []
                for k in range(10):
                    p = line[k]
                    way = unit(line[min(9, k + 1)] - line[max(0, k - 1)] + (1e-6, 0, 0))
                    x = unit(np.cross(way, (0, 1, .1)))
                    y = np.cross(x, way)
                    a = b * TAU / 3 + k * .75 * s
                    pts.append(p + (x * math.cos(a) + y * math.sin(a)) * (2.0 - .05 * k) * (.3 + .7 * grow))
                m.root(f'br{s}{b}', pts, .62, .3, '@root_pale' if b else '@root_skin', 4)
                for k in (3, 6, 8):
                    out = unit(pts[k] - line[k])
                    m.leaf(f'lf{s}{b}{k}', pts[k], pts[k] + out * 3.6 * grow + (0, .8 * grow, -1.4 * grow), 1.9 * grow + .05, (0, 1, .3), '@leaf_young' if (b + k) % 2 else '@leaf_rose', bend=.5, parts=1)
            tip = line[-1]
            inw = V((-s, 0, 0))
            for j in range(5):                                                                     # an open hand, its hollow above
                fan = (j - 2) * .42
                d = unit(V((-s * math.cos(fan) * (.55 + .55 * close), .1, -math.sin(fan) * 1.0 - .55 + .35 * close)))
                a, b = tip + d * 3.2 * grow + (0, .1, 0), tip + d * 6.2 * grow + (0, (1.4 + 1.6 * close) * grow, 0)
                m.root(f'fin{s}{j}', [tip, a, b], .7, .24, 'light', 5)
                m.root(f'knot{s}{j}', [tip + (0, -.5, 0), a + (0, -.7, 0), b + (0, -.5, 0)], .42, .14, '@root_pale', 4)
    return frames('two arms of light with branches wound round them, from the shoulders of a body 32 high to two open hands 14 in front of it at the height of the belly: 0 not yet grown, 1 open, waiting, '
                  '2 closed round what they hold (its middle: 8, 24, -7.5: 1 block up, a block ahead). .frames(3).smooth(). Pivot 8,0,8', 3, build)


@higher
def held_light():
    m = Thing('what the arms hold before it is anything: a small light curled up in itself, 14 across. White: .tint(). Unshaded. Pivot 8,8,8')
    ball(m, 'core', (0, 8, 0), 2.6, 'white', 8, 5)
    for i in range(9):
        a = i * TAU / 9 * (1 if i % 2 else 1)                                                      # it winds about itself like a bud
        o, q = V((math.cos(a), 0, math.sin(a))), V((math.cos(a + 1.5), 0, math.sin(a + 1.5)))
        m.leaf(f'w{i}', V((0, 2.4 - .5 * (i % 2), 0)) + o * 1.6, V((0, 14.4 + 1.6 * (i % 2), 0)) + q * 1.8, 3.8, o, '@petal_white', bend=3.4, parts=3, fold=16)
    return m


# ------------------------------------------------------------------ the nine little gods

def _ring(m, name, n, r, put, tilt=0.0):
    """n things on a circle round 0, 8, 0 that looks to the front: put(i, place, way out)."""
    for i in range(n):
        a = i * TAU / n + tilt
        d = V((math.sin(a), math.cos(a), 0))
        put(i, V((0, 8, 0)) + d * r, d)


@higher
def god_sun():
    m = Thing('the little Sun: a round golden face asleep, 13 across, the same from behind. Pivot 8,8,8')
    with m.turned(facing((0, 8, 0), (0, 0, -1))):
        lathe(m, 'rim', [(5.6, 1.2), (6.5, .5), (6.7, 0), (6.5, -.5), (5.6, -1.2)], 'sun_gold', 16)
    _both(m, 'face', (0, 8, 0), 13, 13, '@face_sun', thick=2.8)
    return m


@higher
def god_sun_b():
    m = Thing('its rays, sixteen, long and short, 28 across: turn them with .roll(). Pivot 8,8,8')

    def ray(i, p, d):
        long = 6.4 if i % 2 else 4.4
        m.panel(f'r{i}', p + d * long / 2, d, FRONT, 3.2 if i % 2 else 2.6, long, '@ray_gold', '@ray_gold')
    _ring(m, 'r', 16, 6.6, ray)
    return m


@higher
def god_storm():
    m = Thing('the little Storm: a dark cloud with a white crown, 18 wide, 11 high. Pivot 8,8,8')
    for i, (x, y, z, r, l) in enumerate(((0, 10, 0, 4.6, 'cloud'), (-4.6, 8.8, .4, 3.7, 'cloud'), (4.8, 9.2, -.2, 3.8, 'cloud'), (-2.2, 12.6, .6, 3.0, 'cloud'), (2.6, 12.4, -.6, 2.7, 'cloud'), (-7.6, 7.8, 0, 2.3, 'cloud_dark'), (7.8, 7.9, .2, 2.4, 'cloud_dark'),
                                         (0, 7.6, -1.4, 3.4, 'cloud_dark'), (-3.4, 7.2, -.8, 2.8, 'cloud_dark'), (3.6, 7.2, .6, 3.0, 'cloud_dark'), (0, 7.4, 2.2, 3.0, 'cloud_dark'), (2, 9.4, 3, 3.0, 'cloud'), (-2, 9.6, -3.2, 2.9, 'cloud'))):
        ball(m, f'c{i}', (x, y, z), r, l, 8, 5, .12, i, .86)
    return m


@higher
def god_storm_b():
    m = Thing('its lightning: three bolts under it, 12 long. Let them flicker. Unshaded, .seeThrough(). Pivot 8,8,8')
    for i, (x, z, h) in enumerate(((-4.4, .8, 10), (.4, -1.2, 13), (4.6, .4, 9))):
        for k in range(2):
            m.panel(f'b{i}{k}', (x, 6.4 - h / 2, z), (.12 * (i - 1), 1, 0), (1, 0, 0) if k else FRONT, 4.4, h, '@bolt', '@bolt')
    return m


@higher
def god_winter():
    m = Thing('the little Winter: a crystal of snow, 20 across, a heart of ice in it. Pivot 8,8,8')
    _both(m, 'flake', (0, 8, 0), 20, 20, '@flake', thick=.9)
    for s in (-1, 1):
        for i in range(6):
            a = i * TAU / 6
            m.fang(f'h{s}{i}', (0, 8, s * .4), (math.cos(a) * .8, math.sin(a) * .8, s * .55), 4.6, 1.9, '@thorn_ice', parts=1)
        m.fang(f'p{s}', (0, 8, s * .4), (0, 0, s), 4.2, 2.6, '@thorn_ice', parts=1)
    return m


@higher
def god_winter_b():
    m = Thing('splinters of ice that circle it, 28 across: turn them with .roll(). Pivot 8,8,8')

    def bit(i, p, d):
        t = V((d[1], -d[0], (-1) ** i * .3))
        m.fang(f'a{i}', p + (0, 0, (-1) ** i), t, 3.4 + i % 3, 1.2, '@thorn_ice', parts=1)
        m.fang(f'b{i}', p + (0, 0, (-1) ** i), -t, 1.8, 1.2, '@thorn_ice', parts=1)
    _ring(m, 'b', 9, 12, bit)
    return m


@higher
def god_night():
    m = Thing('the little Night: a crescent with a sleeping face in its bow, 14 wide, 19 high. Pivot 8,8,8')
    n = 14
    outer, inner = [], []
    for i in range(n + 1):                                                                         # the same bow as its picture: 24 x 32 units, 14.2 x 19
        a = math.radians(48 + 264 * i / n)
        outer.append(V(((15 + 14.4 * math.cos(a) - 12) * -.594, (16 - (16 - 15.4 * math.sin(a))) * .594 + 8, 0)))
    for i in range(n):
        d = unit(outer[i + 1] - outer[i])
        m.panel(f'e{i}', (outer[i] + outer[i + 1]) / 2 * (.995, 1, 1), d, (-d[1], d[0], 0) if False else unit((outer[i] + outer[i + 1]) / 2 - V((-1.8, 8, 0))), 1.8, float(np.linalg.norm(outer[i + 1] - outer[i])) * 1.06, 'silver', 'silver')
    m.panel('f', (0, 8, -.9), (0, 1, 0), FRONT, 14.25, 19, '@face_moon')
    m.panel('b', (0, 8, .9), (0, 1, 0), (0, 0, 1), 14.25, 19, ('@face_moon', 1, 0, 0, 1))
    return m


@higher
def god_night_b():
    m = Thing('a torn veil of night behind it, stars in it, 26 wide, 22 high. .seeThrough(). Pivot 8,8,8')
    half = np.radians(np.linspace(-104, 104, 11))
    grid = [[V((math.sin(a) * r, y, math.cos(a) * r)) for a in half] for r, y in ((8.6, 19), (10.4, 13), (12.0, 5), (13.4, -3))]
    m.flap('veil', grid, lambda r, q: ('@veil_night', q / 10, r / 3, (q + 1) / 10, (r + 1) / 3))
    m.flap('in', [[p * (.985, 1, .985) for p in row][::-1] for row in grid], lambda r, q: ('@veil_night', q / 10, r / 3, (q + 1) / 10, (r + 1) / 3))
    return m


@higher
def god_grave():
    m = Thing('the little Grave: a small skull carved of bone, a flower cut into its brow, green lights in its eyes, a wreath of leaves, 12 wide. Pivot 8,8,8')
    rows = [(1.6, 14.0), (3.9, 13.2), (5.2, 11.2), (5.2, 9.0), (4.3, 7.2), (3.6, 5.8), (3.3, 3.8), (2.6, 2.8)]
    lathe(m, 'skull', rows, 'bone', 10, squash=1.06)
    lid(m, 'top', (0, 14.0, 0), 1.6, 'bone')
    grid = [[V((math.sin(b) * r * 1.04, y, -math.cos(b) * r * 1.1)) for b in np.radians((62, 31, 0, -31, -62))] for r, y in ((3.0, 13.9), (5.2, 11.4), (5.35, 9.0), (4.6, 6.8), (3.9, 4.6), (3.0, 2.6))]
    m.flap('face', grid, '@face_skull')
    for i in range(18):
        a = i * TAU / 18
        s = 1 if math.sin(a) >= 0 else -1
        p = V((math.sin(a) * 5.7, 12.0 - .9 * math.cos(a), -math.cos(a) * 5.8))
        way = unit(V((-s * math.cos(a) * -1, .55, -s * math.sin(a) * -1 * -1)) + unit(p * (1, 0, 1)) * .5)
        m.leaf(f'l{i}', p, p + way * 4.4, 2.0, unit(p * (1, 0, 1)), '@leaf_rose' if i % 3 else '@leaf_dead', bend=.4, parts=1)
    return m


@higher
def god_grave_b():
    m = Thing('four white lilies that stand round it, heads bowed, 26 across: turn them slowly with .spin(). Pivot 8,8,8')
    for i in range(4):
        a = i * TAU / 4 + .5
        o = V((math.cos(a), 0, math.sin(a)))
        foot, tip = V((0, -2, 0)) + o * 6, V((0, 11.4, 0)) + o * 10.6
        m.root(f's{i}', [foot, foot + o * 4.4 + (0, 9.4, 0), tip + (0, 1.6, 0), tip + o * 1.4], .4, .26, '@stem_skin', 4, n=5)
        m.petals(f'p{i}', tip + o * 1.4, unit(o - (0, .8, 0)), 4.0, 6, '@petal_pale', .55, cup=-.4, parts=1, seed=i, w=1.9)
    return m


def _sword(m, name, foot, way, wide, long=1.0, blade='@blade_war'):
    """A sword from its pommel along 'way', flat to 'wide' x 'way'; 21 long."""
    foot, way = V(foot, float), unit(way)
    x = unit(V(wide, float) - way * (way @ V(wide, float)))
    n = np.cross(x, way)
    p = lambda k: foot + way * k * long
    ball(m, name + 'pom', p(.6), .8 * long, 'gold', 7, 4)
    m.tube(name + 'grip', [p(1.0), p(3.6)], .5 * long, 'leather', 6)
    m.tube(name + 'guard', [p(4.6) - x * 3.2 * long, p(3.9) - x * 1.6 * long, p(3.8), p(3.9) + x * 1.6 * long, p(4.6) + x * 3.2 * long], .55 * long, 'gold', 6, up=tuple(n))
    ball(m, name + 'gem', p(3.9) + n * .5 * long, .7 * long, 'glass_red', 6, 3)
    ball(m, name + 'gem2', p(3.9) - n * .5 * long, .7 * long, 'glass_red', 6, 3)
    m.panel(name + 'bl', p(12.4) + n * .22 * long, way, n, 3.2 * long, 16.6 * long, blade)
    m.panel(name + 'bl2', p(12.4) - n * .22 * long, way, -n, 3.2 * long, 16.6 * long, blade)


@higher
def god_war():
    m = Thing('the little War: two crossed swords, their points up, letters of fire in them, a red cloth tied where they cross, 18 wide, 20 high. Pivot 8,8,8')
    for s in (-1, 1):
        w = unit((s * .62, 1, 0))
        _sword(m, f's{s}', V((-s * 5.9, -1.6, s * .8)), w, (1, -s * .62, 0))
    ball(m, 'knot', (0, 7.6, -1.2), 1.5, 'cloth_red', 7, 4, .2, 1, .9)
    ball(m, 'knot2', (0, 7.6, 1.2), 1.5, 'cloth_red', 7, 4, .2, 2, .9)
    for i in range(4):
        a = (-1) ** i
        m.leaf(f'cl{i}', (0, 7.4, a * .8), (a * (3.4 + i), -.6 - 1.4 * i, a * (1.4 + .5 * i)), 2.6, (0, 0, -a), 'cloth_red', bend=1.2, parts=3, fold=8)
    return m


@higher
def god_war_b():
    m = Thing('the fire they burn in, 18 wide, 20 high. Unshaded, .seeThrough(). Pivot 8,8,8')
    for i in range(3):
        a = i * math.pi / 3
        m.panel(f'f{i}', (0, 9.6, 0), (0, 1, 0), (math.sin(a), 0, -math.cos(a)), 15, 22, '@sun_fire', '@sun_fire')
    return m


def _arch(m, name, w, h, r, look, z=0.0, segs=6):
    """A frame of a door with a round head: w, h between its middle lines, its foot at y 0."""
    pts = [V((-w / 2, 0, z)), V((-w / 2, (h - w / 2) / 2, z)), V((-w / 2, h - w / 2, z))]
    pts += [V((-math.cos(a) * w / 2, h - w / 2 + math.sin(a) * w / 2, z)) for a in np.linspace(0, math.pi, segs + 1)[1:-1]]
    pts += [V((w / 2, h - w / 2, z)), V((w / 2, (h - w / 2) / 2, z)), V((w / 2, 0, z))]
    m.tube(name, pts, r, look, 6, up=(0, 0, 1))
    return pts


def _door(m, f, w, h, r, stars=True):
    """A door with a round head and two leaves; f 0 shut .. 1 open toward the front."""
    _arch(m, 'frame', w, h, r, 'silver', 0)
    _arch(m, 'inner', w - r * 2.2, h - r * 1.1, r * .4, 'gold', -r * .5)
    m.brick('sill', (-w / 2 - r * 1.4, -r * .6, -r * 1.6), (w / 2 + r * 1.4, r * .6, r * 1.6), 'silver_dark')
    m.panel('night', (0, h / 2, r * .3), (0, 1, 0), FRONT, w, h, '@night_door')
    m.panel('nightb', (0, h / 2, r * .5), (0, 1, 0), (0, 0, 1), w, h, '@night_door')
    ang = math.radians(118 * f)
    for s in (-1, 1):
        hinge = V((s * w / 2 * .97, 0, -r * .5))
        d = V((-s * math.cos(ang), 0, -math.sin(ang)))
        n = V((-s * math.sin(ang) * -1 * -1, 0, -math.cos(ang)))
        n = np.cross((0, 1, 0), d) * (1 if s > 0 else -1)
        for k in range(3):                                                                         # three boards; the head follows the arch
            a, b = k / 3, (k + 1) / 3
            mid = (a + b) / 2
            x = 1 - mid
            top = h - w / 2 + math.sqrt(max(0, 1 - x * x)) * w / 2 * .97
            m.slab(f'leaf{s}{k}', hinge + d * w / 2 * mid + (0, r * .5, 0), hinge + d * w / 2 * mid + (0, top, 0), w / 6 * .98, r * .55, n, 'velvet_black' if False else ('night', 'night_light', 'night')[k])
        for q in (.28, .66):
            m.slab(f'band{s}{q}', hinge + d * .4 + (0, h * q, 0) + n * 0, hinge + d * w * .44 + (0, h * q, 0), r * .5, r * .75, (0, 1, 0), 'silver')
        ball(m, f'knob{s}', hinge + d * w * .42 + (0, h * .47, 0) + unit(n) * r * .5 * -1, r * .42, 'gold', 6, 3)
        ball(m, f'knobb{s}', hinge + d * w * .42 + (0, h * .47, 0) + unit(n) * r * .5, r * .42, 'gold', 6, 3)


@higher
def god_stars():
    m = Thing('the little Star God: a door of silver with a round head, ajar, stars and a stair behind it, 13 wide, 19 high. Pivot 8,8,8')
    with m.turned(place((0, -1.4, 0))):
        _door(m, .55, 11, 18.4, 1.1)
    m.panel('st', (0, 18.9, -.9), (0, 1, 0), FRONT, 4.4, 4.4, '@star', '@star')
    return m


@higher
def god_stars_b():
    m = Thing('stars that circle it, 28 across: turn them with .spin(). Unshaded, .seeThrough(). Pivot 8,8,8')
    for i in range(9):
        a = i * TAU / 9
        c = V((math.cos(a) * (11.5 + 2 * (i % 2)), 8 + 5 * math.sin(i * 2.3), math.sin(a) * (11.5 + 2 * (i % 2))))
        for k in range(2):
            m.panel(f's{i}{k}', c, (0, 1, 0), (1, 0, .01) if k else (.01, 0, -1), 2.2 + i % 3, 2.2 + i % 3, '@star', '@star')
    return m


@higher
def god_fate():
    m = Thing('the little Fate: a golden wheel with eight handles, an eye of red glass in its hub, 22 across. It looks to the front: turn it with .roll(). Pivot 8,8,8')
    c = V((0, 8, 0))
    n = 24
    at = lambda a, k: c + V((math.sin(a) * k, math.cos(a) * k, 0))
    for i in range(n):
        m.slab(f'rim{i}', at(i * TAU / n, 7.6), at((i + 1) * TAU / n, 7.6), 1.5, 1.7, FRONT, 'gold', ext=.15)
        m.slab(f'in{i}', at(i * TAU / n, 6.7), at((i + 1) * TAU / n, 6.7), .5, 2.1, FRONT, 'brass', ext=.05)
    for i in range(8):
        a = i * TAU / 8
        d = V((math.sin(a), math.cos(a), 0))
        m.tube(f'spoke{i}', [at(a, 1.6), at(a, 3.4), at(a, 5.0), at(a, 7.0)], lambda t: (.4, .75, .4, .45)[round(t * 3)], 'gold', 6)
        m.tube(f'hand{i}', [at(a, 8.2), at(a, 9.2), at(a, 10.4), at(a, 11.2)], lambda t: (.4, .85, .6, .3)[round(t * 3)], 'brass' if i % 2 else 'gold', 6)
    with m.turned(facing(c, (0, 0, -1))):
        lathe(m, 'hub', [(.9, 1.8), (2.0, 1.4), (2.4, .6), (2.4, -.6), (2.0, -1.4), (.9, -1.8)], 'gold', 10)
    for s in (-1, 1):
        ball(m, f'eye{s}', (0, 8, s * 1.6), 1.1, 'glass_red', 8, 4)
    return m


@higher
def god_fate_b():
    m = Thing('a red thread that runs over it and trails behind, 30 long. Pivot 8,8,8')
    pts = [V((math.sin(a) * 8.7, 8 + math.cos(a) * 8.7, .4 * math.sin(a * 3))) for a in np.linspace(-1.9, 2.4, 14)]
    pts += [V((10 - 3.2 * k, 1.2 - 2.0 * k + 1.2 * math.sin(k * 1.7), 1.0 + .5 * k)) for k in range(1, 5)]
    m.root('t', pts, .42, .3, 'thread', 4)
    pts2 = [V((-8.2, 5.2, .1)), V((-11, 2.4, 1)), V((-10, -1.4, 1.6)), V((-13, -4.4, 1.8))]
    m.root('t2', through(pts2, 6), .42, .2, 'thread', 4)
    return m


@higher
def god_mind():
    m = Thing('the little Mind: a wide open eye, a spiral in it, lids of pale silver, lashes, 18 wide, 13 high, the same from behind. Pivot 8,8,8')
    c = V((0, 8, 0))
    for s in (-1, 1):
        grid = [[c + V((x * 8, y * 4.4 * (1 - abs(x) ** 2.1) ** .85 if abs(x) < 1 else 0, s * (.5 + 3.0 * math.sqrt(max(0, 1 - x * x * .98)) * math.sqrt(max(0, 1 - (y * .8) ** 2))))) for x in np.linspace(-s, s, 9)] for y in (1, .5, 0, -.5, -1)]
        m.flap(f'ball{s}', grid, lambda r, q: ('@eye_mind', q / 8, r / 4, (q + 1) / 8, (r + 1) / 4), back='silver_dark')
        for e in (-1, 1):                                                                          # lids
            line = [c + V((x * 8.4, e * (4.7 * (1 - min(1, abs(x)) ** 2.1) ** .85 + .1), s * (.4 + 2.0 * math.sqrt(max(0, 1 - x * x * .98))))) for x in np.linspace(-1, 1, 9)]
            m.tube(f'lid{s}{e}', line, lambda t, e=e: (.4 + .55 * math.sin(math.pi * t)) * (1.25 if e > 0 else .8), 'silver', 6)
            for k in range(1, 8):
                p = line[k]
                d = unit(V(((k - 4) * .28, e * 1.0, s * .55)))
                m.fang(f'lash{s}{e}{k}', p, d, 2.8 if e > 0 else 1.6, .5, '@thorn_night', parts=1)
    return m


@higher
def god_mind_b():
    m = Thing('three tears that hang under it and a thread of thought that winds round it, 24 wide. Pivot 8,8,8')
    for i, (x, y) in enumerate(((-3.4, .4), (.4, -2.2), (3.8, .0))):
        for k in range(2):
            m.panel(f't{i}{k}', (x, y, -1.6), (0, 1, 0), (1, 0, .01) if k else (.01, 0, -1), 2.3, 3.6, '@dew_drop', '@dew_drop')
    pts = [V((math.cos(a) * (9.6 + 1.6 * math.sin(3 * a)), 8 + math.sin(a * 2) * 2.6, math.sin(a) * (9.6 + 1.6 * math.sin(3 * a)))) for a in np.linspace(0, TAU, 22)]
    m.tube('th', pts, .28, 'mauve', 4)
    return m


# ------------------------------------------------------------------ what the world does

@higher
def noon():
    m = Thing('the corona of the noon sun, 96 across, looks to the front and to the back. Unshaded, .seeThrough(). Pivot 8,8,8')
    m.panel('c', (0, 8, .4), (0, 1, 0), FRONT, 96, 96, '@corona', '@corona')
    m.panel('d', (0, 8, .9), (.38, .92, 0), FRONT, 74, 74, '@corona', '@corona')
    return m


@higher
def sun_flames():
    m = Thing('a ring of the fire of noon round a body, 26 wide, 22 high. Unshaded, .seeThrough(). Pivot 8,0,8')
    for i in range(7):
        a = i * TAU / 7
        h = 18 + 6 * (i % 2)
        m.panel(f'f{i}', (math.sin(a) * 9.4, h / 2 - .8, -math.cos(a) * 9.4), (math.sin(a) * -.16, 1, math.cos(a) * .16), (math.sin(a), 0, -math.cos(a)), 11, h, '@sun_fire', '@sun_fire')
    return m


@higher
def storm_ring():
    m = Thing('a ring of thunder clouds, 112 across, open in the middle, seen from below: turn it with .spin(). .seeThrough(). Pivot 8,8,8')
    rnd = np.random.RandomState(77)
    n = 24
    at = lambda i, r, y: V((math.sin(-TAU * i / n) * r, y, -math.cos(-TAU * i / n) * r))
    rows = []
    for j, (r, y) in enumerate(((21, 11), (24, 6), (31, 1.5), (40, 0), (49, 3), (55, 9))):         # its belly
        rows.append([at(i, r + 2.6 * math.sin(i * 2.1 + j), y + 1.8 * math.sin(i * 1.7 + j * 1.3)) for i in range(n)])
    look = lambda r, q: ('@thunder', q / n, r / 5, (q + 1) / n, (r + 1) / 5)
    m.skin('belly', rows, look)
    m.skin('in', rows, look, flip=True)
    for i in range(16):                                                                            # and its white heads above
        a = i * TAU / 16
        s = 8.5 + 3 * rnd.rand()
        ball(m, f'd{i}', (math.cos(a) * (36 + 8 * (i % 2)), 10 + 5 * math.sin(i * 2.3), math.sin(a) * (36 + 8 * (i % 2))), s, 'cloud_dark' if i % 3 else 'cloud', 8, 5, .1, i, .75)
    return m


@higher
def sky_bolt():
    m = Thing('a stroke of lightning, 160 long, its foot at the pivot 8,0,8, two side strokes. Unshaded, .seeThrough()')
    rnd = np.random.RandomState(12)

    def stroke(name, a, b, n, r, wild):
        pts = [V(a, float) + (V(b, float) - V(a, float)) * k / n for k in range(n + 1)]
        for k in range(1, n):
            pts[k] = pts[k] + V((rnd.rand() - .5, (rnd.rand() - .5) * .3, rnd.rand() - .5)) * wild
        for k in range(n):
            w = r * (1.15 - .5 * k / n)
            m.slab(f'{name}{k}', pts[k], pts[k + 1], w, w, (.6, .1, .8), 'white', ext=w * .3)
            for q in range(2):
                m.panel(f'{name}g{k}{q}', (pts[k] + pts[k + 1]) / 2, pts[k + 1] - pts[k], (1, 0, .02) if q else (.02, 0, -1), w * 5, float(np.linalg.norm(pts[k + 1] - pts[k])) * 1.1, '@bolt_glow', '@bolt_glow')
        return pts
    main = stroke('m', (5, 160, -3), (0, 0, 0), 11, 2.4, 17)
    stroke('a', main[4], main[4] + (26, -34, 10), 4, 1.1, 8)
    stroke('b', main[7], main[7] + (-20, -26, -12), 4, .9, 7)
    return m


@higher
def ice_spikes():
    def build(m, f):
        t = (.05, .7, 1.0)[f]
        rnd = np.random.RandomState(31)
        for i in range(9):
            a = i * 2.4
            r = 2 + 8 * math.sqrt(i / 9)
            o = V((math.cos(a), 0, math.sin(a)))
            h = (30 - 1.9 * r) * (.75 + .5 * rnd.rand())
            m.fang(f's{i}', o * r + (0, -1.5, 0), unit(o * (.16 + .03 * r) + (0, 1, 0)), h * t + 1.6, (4.2 - .12 * r), '@thorn_ice', parts=2, spin=i * 30)
        m.panel('frost', (0, .15, 0), (0, 0, -1), (0, 1, 0), 40 * (.3 + .7 * t), 40 * (.3 + .7 * t), '@frost')
    return frames('spikes of ice break out of the ground, frost round them, 40 wide, 34 high. 0 .. 2. .seeThrough(), .frames(3).smooth(). Pivot 8,0,8', 3, build)


@higher
def ice_shut():
    def build(m, f):
        t = (.05, .65, 1.0)[f]
        for i in range(10):                                                                        # crystals grow up round a body and lean together
            a = i * TAU / 10
            o = V((math.cos(a), 0, math.sin(a)))
            h = 25 + 7 * ((i * 3) % 4) / 3
            m.fang(f's{i}', o * 9.4 + (0, -1, 0), unit(o * -.16 + (0, 1, 0)), h * t + 1.5, 6.4, '@thorn_ice', parts=2, spin=i * 36)
        for i in range(7):
            a = i * TAU / 7 + .3
            o = V((math.cos(a), 0, math.sin(a)))
            m.fang(f'o{i}', o * 11.5 + (0, -1, 0), unit(o * .75 + (0, 1, 0)), 10 * t + 1.5, 3.4, '@thorn_ice', parts=1, spin=i * 20)
        m.panel('frost', (0, .15, 0), (0, 0, -1), (0, 1, 0), 40 * (.3 + .7 * t), 40 * (.3 + .7 * t), '@frost')
    return frames('ice shuts round a body 32 high: 0 .. 2, 28 wide. .seeThrough(), .frames(3).smooth(). Pivot 8,0,8', 3, build)


@higher
def night_veil():
    m = Thing('a curtain of night, a ring 96 across, 48 high, torn below, stars in it, seen from both sides: let it down with .scale(). .seeThrough(). Pivot 8,0,8')
    n = 20
    rows = [[V((math.sin(TAU * -k / n) * r, y, -math.cos(TAU * -k / n) * r)) for k in range(n)] for r, y in ((45, 48), (47, 32), (48, 16), (46.5, 0))]
    m.skin('v', rows, lambda r, s: ('@veil_night', (s % 10) / 10, r / 3, (s % 10 + 1) / 10, (r + 1) / 3))
    m.skin('w', [[p * (.985, 1, .985) for p in row] for row in rows], lambda r, s: ('@veil_night', (s % 10) / 10, r / 3, (s % 10 + 1) / 10, (r + 1) / 3), flip=True)
    return m


@higher
def war_sword():
    m = Thing('a great sword that comes down point first, 60 long, letters of fire in its blade, a torn red cloth at its guard; its point at the pivot 8,0,8, its flat to the front')
    _sword(m, 's', (0, 59, 0), (0, -1, 0), (1, 0, 0), 2.83)
    for i in range(3):
        m.leaf(f'c{i}', ((-1) ** i * 5, 47, 0), ((-1) ** i * (9 + 2 * i), 33 - 3 * i, 5 + 2 * i), 4.4, (0, 0, -1), 'cloth_red', bend=2.4, parts=3, fold=8)
    return m


@higher
def star_door():
    def build(m, f):
        _door(m, (0, .45, 1)[f], 26, 46, 2.2)
        m.panel('st', (0, 49.5, -1.8), (0, 1, 0), FRONT, 10, 10, '@star', '@star')
        for i in range(8):                                                                         # stars let into its frame
            a = math.pi * (i + .5) / 8
            m.panel(f's{i}', (-math.cos(a) * 13, 33 + math.sin(a) * 13, -2.6), (0, 1, 0), FRONT, 2.6, 2.6, '@star', '@star')
    return frames('a door of silver with a round head, the night behind it, 32 wide, 54 high, its front to the north: 0 shut, 1 ajar, 2 open. Lay it on the ground with .pitch(90). .frames(3).smooth(). Pivot 8,0,8', 3, build)


@higher
def fate_ring():
    m = Thing('the marks of the wheel of fate, 96 across, lying: turn it back with .spin(). White: .tint(). Unshaded, .seeThrough(). Pivot 8,0,8')
    m.panel('r', (0, .3, 0), (0, 0, -1), (0, 1, 0), 96, 96, '@clock_face', '@clock_face')
    return m


@higher
def fate_thread():
    m = Thing('a red thread wound three times round a body 32 high: turn it back with .spin(), 24 wide. Pivot 8,0,8')
    n = 34
    pts = [V((math.sin(k / n * 3 * TAU) * (11.4 - 2.4 * k / n), 1.5 + 32 * k / n, -math.cos(k / n * 3 * TAU) * (11.4 - 2.4 * k / n))) for k in range(n + 1)]
    m.root('t', pts, .42, .34, 'thread', 4)
    for i in range(5):
        p = pts[3 + 7 * i]
        ball(m, f'k{i}', p, .95, 'gold', 6, 3)
    return m


@higher
def weeping_mask():
    m = Thing('a pale mask that weeps, 24 wide, 30 high, 6 deep: its eyes are shut, light runs down its cheeks. It looks to the front. Pivot 8,8,8')
    xs = (11.9, 8.4, 5.0, 2.0, 0, -2.0, -5.0, -8.4, -11.9)
    bow = lambda x, y: 2.6 - 6.4 * math.sqrt(max(0, 1 - (x / 12.6) ** 2)) * math.sqrt(max(0, 1 - (y / 16.6) ** 2))
    deep = lambda x, y: bow(x, y) - (1.7 * math.exp(-(x / 1.5) ** 2) if -2.5 < y < 6 else 0) + (.9 * math.exp(-((abs(x) - 5.2) / 2.6) ** 2) if 1 < y < 6 else 0)
    ys = (14.9, 11, 7.4, 4.0, .4, -3.4, -7.4, -11, -14.9)
    grid = [[V((x, 8 + y, deep(x, y))) for x in xs] for y in ys]
    m.flap('face', grid, lambda r, q: ('@tear_mask', .5 - xs[q] / 24, .5 - ys[r] / 30, .5 - xs[q + 1] / 24, .5 - ys[r + 1] / 30), back=None)
    m.flap('in', [[p + (0, 0, .5) for p in row][::-1] for row in grid], lambda r, q: ('@tear_mask_in', .5 - xs[q] / 24, .5 - ys[r] / 30, .5 - xs[q + 1] / 24, .5 - ys[r + 1] / 30))
    for s in (-1, 1):
        m.panel(f'str{s}', (s * 4.9, -10.0, -1.2), (0, 1, 0), FRONT, 2.6, 18, '@tear_run', '@tear_run')
    return m


# ------------------------------------------------------------------ passives, and a door of smoke

@higher
def shed_skin():
    def build(m, f):
        t = (0, .3, .72, 1.0)[f]
        n = 12
        rnd = np.random.RandomState(3)
        sag = lambda y: y * (1 - .93 * ease(.1, 1.0, t) * (1 if y < 30 else 1))
        rows = [(1.2, 33.4), (3.9, 32.2), (4.7, 28.6), (3.6, 25.0), (7.4, 23.0), (8.3, 19.0), (7.6, 13.0), (7.8, 7.0), (8.8, .4)]
        ring = []
        for j, (r, y) in enumerate(rows):
            spread = 1 + t * (.25 + .9 * (1 - j / 8)) + .08 * t * math.sin(j * 2.1)
            off = V((math.sin(j * 1.3) * 3.4, 0, -5.4 * (1 - j / 8) * 1.7)) * t                    # it sinks to the front
            row = []
            for s in range(n + 1):                                                                 # open down its back
                gap = .10 + .42 * min(1, t * 1.6)
                a = math.pi + gap + (TAU - 2 * gap) * s / n
                k = 1 + .13 * math.sin(s * 2.6 + j * 1.7) * (.5 + t)
                row.append(off + V((math.sin(-a) * r * spread * k * 1.05, sag(y) + .9 * t * (math.sin(s * 1.9 + j) + 1), -math.cos(a) * r * spread * k * .78)))
            ring.append(row)
        m.flap('skin', ring, '@shed_skin', back='@shed_skin')
        face = lambda x, y: ring[2][n // 2] * (1 - y) + ring[1][n // 2] * y
        c = (ring[1][n // 2] + ring[3][n // 2]) / 2
        up = ring[1][n // 2] - ring[3][n // 2]
        out = unit(np.cross(ring[2][n // 2 + 1] - ring[2][n // 2 - 1], up))
        out = out if out @ V((0, .4 * t, -1)) > 0 else -out
        m.panel('hood', c + out * (1.3 * (1 - .6 * t)), up, out, 5.6, 6.0 * (1 - .2 * t), '@husk_face', '@husk_face')
        for s in (-1, 1):                                                                          # sleeves
            root = ring[4][n // 2 - s * 3 if False else (n // 4 if s < 0 else 3 * n // 4)]
            a = V((-1 if root[0] < 0 else 1, 0, 0))
            line = [root + a * 1.4 * k * (1 + 1.6 * t) + (0, max(.8 - root[1], -4.8 * k * (1 - .6 * t)), -k * 2.4 * t) for k in range(5)]
            m.tube(f'sl{s}', line, lambda q: 1.9 + .5 * q, '@shed_skin', 6, ends=False, squash=1 - .55 * t)
    return frames('a skin like paper, the shape of a hooded coat, split down its back: 0 it still stands, 1 it comes loose, 2 it sinks, 3 it lies in folds, 32 high, then 4. .seeThrough(), .frames(4).smooth(). Pivot 8,0,8', 4, build)


@higher
def twig_child():
    def build(m, f):
        t = (0, .5, 1.0)[f]
        fall = lambda p, d, drop=1.0: V(p, float) * (1, 1 - .9 * t * drop, 1) + V(d, float) * t
        lathe(m, 'body', [(1.6 + 2 * t, 12.6 * (1 - .8 * t)), (2.8 + 1.6 * t, 10.4 * (1 - .8 * t)), (3.2 + 2 * t, 6.6 * (1 - .8 * t)), (2.2 + 3 * t, 2.8 * (1 - .8 * t))], '@swaddle', 8)
        lid(m, 'neck', (0, 12.6 * (1 - .8 * t), 0), 1.6 + 2 * t, 'straw')
        head = fall((0, 16, 0), (3, 1.8, -5))
        ball(m, 'head', head, 3.1, 'straw', 8, 5, .1, 1)
        for e in (-1, 1):                                                                          # two seeds for eyes
            m.panel(f'eye{e}', head + (e * 1.15, .3, -3.1), (0, 1, 0), (e * .25, 0, -1), .9, 1.3, 'ink')
        for i in range(9):
            a = i * TAU / 9
            p = fall((0, 16, 0), (3, 1.8, -5)) + (math.cos(a) * 1.0, 2.7, math.sin(a) * 1.0)
            m.leaf(f'hair{i}', p, p + (math.cos(a) * 3.8, 2.2 - 2.6 * (i % 2), math.sin(a) * 3.8), 1.9, (0, 1, 0), '@leaf_rose' if i % 2 else '@leaf_young', bend=.7, parts=1)
        for i, (p, q, d) in enumerate((((2.4, 11.4, 0), (7.6, 14.4, -2.2), (5, 0, 2)), ((-2.4, 11.4, 0), (-7.0, 7.6, -2.6), (-6, 0, -1)), ((1.4, 3.2, 0), (2.4, 0, -.8), (3, .4, 5)), ((-1.4, 3.2, 0), (-2.6, 0, .6), (-3, .4, 4)))):
            a, b = fall(p, d), fall(q, d)
            m.root(f'limb{i}', [a, (a + b) / 2 + (0, .5, .3), b], .75, .5, '@root_skin', 5)
            for k in range(3):
                w = unit(b - a + (1e-4, 0, 0))
                m.root(f'tw{i}{k}', [b, b + w * 1.9 + ((k - 1) * 1.0, .3 * k, (k - 1) * .6)], .32, .12, '@root_skin', 4)
        for i in range(3):
            y = 11.8 - 3.4 * i
            a = i * 2.0
            p = fall((math.cos(a) * 3.2, y, math.sin(a) * 3.2), (math.cos(a) * 5, .4, math.sin(a) * 5))
            m.leaf(f'cov{i}', p, p + (math.cos(a) * 1.8, -4.4 * (1 - .8 * t), math.sin(a) * 1.8), 3.0, (math.cos(a), .2, math.sin(a)), '@leaf_oak', bend=.5, parts=1)
        m.panel('heart', fall((0, 9.4, -3.5), (0, .8, -1.4)), (0, 1, .1 + 4 * t), (0, .1 + 3 * t, -1), 3.0, 3.0, '@star', '@star')
    return frames('a small figure of twigs and straw with leaves for hair, a star on its breast: what is left of the child that took the blow. 0 it stands, 22 high, 1, 2 it has come apart. .frames(3).smooth(). Pivot 8,0,8', 3, build)


@higher
def door_smoke():
    m = Thing('a whirl of black smoke with torn rags in it, narrow at its foot, 40 high, 34 wide above, cold eyes in it that open for a moment: turn it with .spin(). .seeThrough(). Pivot 8,0,8')
    n = 14
    for tag, k, high in (('a', 1.0, 40), ('b', .62, 46)):
        rows = [[V((math.sin(TAU * -s / n + (.2 if k < 1 else 0)) * r * k, y * high / 40, -math.cos(TAU * -s / n + (.2 if k < 1 else 0)) * r * k)) for s in range(n)]
                for r, y in ((17, 40), (13.6, 33), (10.4, 25), (7.8, 17), (6.4, 9), (8.4, 1))]
        for side in (0, 1):
            m.skin(f'{tag}{side}', [[p * (1 - .012 * side, 1, 1 - .012 * side) for p in row] for row in rows], lambda r, s: ('@smoke_whirl', s / n, r / 5, (s + 1) / n, (r + 1) / 5), flip=bool(side))
    for i, (x, y, z) in enumerate(((3.4, 22, -7.6), (-2.8, 21.4, -7.8), (6.8, 29, 6.0), (2.2, 28.2, 8.6), (-8.4, 32, 2.8), (-8.6, 31.4, -3.0))):
        m.panel(f'eye{i}', (x, y, z), (0, 1, 0), (x, 0, z), 3.2, 1.7, '@eye_cold', '@eye_cold')
    for i in range(8):
        a = i * 2.4
        r = 4 + 1.4 * i
        c = V((math.cos(a) * r, 5 + 4.0 * i, math.sin(a) * r))
        m.leaf(f'r{i}', c, c + V((math.cos(a + 1.3) * 9, 5, math.sin(a + 1.3) * 9)), 5.0, (math.cos(a), .2, math.sin(a)), '@smoke_wisp', bend=1.5, parts=2, fold=4)
    return m
