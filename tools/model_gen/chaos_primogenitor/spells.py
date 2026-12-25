"""Key 3, the Heretic Spellmaster: chalk, candles, red thread and glass, black flame, a woman of stone.

    circle, circle_glow        the magic circle, 4 blocks wide, flat; what shines in it (white)
    candle, candle_flame       a stub of wax and roots; its flame
    thread_loops               red thread in loops round a body, 0 wide .. 2 drawn tight
    snare                      threads that hold a foot to the ground, 0 slack .. 1 taut
    soul                       a soul that drifts, 0 .. 4 over and over
    pale_flower                what blooms on the Undying Lands, 0 shut in the ground .. 2 open
    blood_figure, blood_double the thin red figure of glass and thread; the double of the caster. 0 .. 4 its step, over and over
    blood_knot                 blood standing up: a thread that winds out of the ground, 0 .. 3
    blood_drop, glass_shards   a bead of glass on a thread; a pane that flies apart, 0 .. 2
    blood_armour               a cuirass of red glass plates sewn together, 0 far off .. 2 closed
    wound                      an open wound: a tear with loose threads
    veins                      Life Burning: veins of light round a body
    flame_black, flame_life    a fire of one kind or the other, 0 .. 4 its sway, over and over
    glyph                      the evil word, standing; ink_ring: a round of ink, flat
    word_ID                    its five signs: racing_heart (0, 1 a beat), headache, blurred_eyes, nosebleed, spinning_head
    statue                     the stone woman, 0 her cloak shut .. 3 open; statue_light: what is in it; rubble: what is left of her
    thorn_crown                a ring of black thorns: what obeys
"""
import math

import numpy as np

import textures  # noqa: F401
from kit import TAU, Thing, V, around, ball, ease, facing, frames, lathe, lid, model, named, place, rib, through, unit


# ------------------------------------------------------------------ the circle

@model
def circle():
    m = Thing('the magic circle, 32 wide, flat: chalk, an egg held by roots in its middle. .seeThrough(). Pivot 8,0,8')
    m.panel('lines', (0, .1, 0), (0, 0, -1), (0, 1, 0), 32, 32, '@circle_lines')
    return m


@model
def circle_glow_():
    m = Thing('the light in its lines, 32 wide, flat, white. .unshaded().seeThrough(). Pivot 8,0,8')
    m.panel('light', (0, .3, 0), (0, 0, -1), (0, 1, 0), 32, 32, '@circle_glow')
    return m


@model
def candle():
    m = Thing('a candle stub held by roots, 10 high; its wick ends at 10.4. Pivot 8,0,8')
    rows = [(1.5, 8.6), (1.75, 8.0), (1.7, 5.0), (1.85, 2.0), (2.6, .5), (3.3, 0)]
    lathe(m, 'wax', rows, 'wax', 8, dent=lambda r, s: 1 + (.1 if r else .2) * math.sin(s * 2.3 + r * .7))
    lid(m, 'top', (0, 8.45, 0), 1.35, 'wax')
    m.panel('melt', (0, 8.5, 0), (0, 0, 1), (0, 1, 0), 1.2, 1.2, 'linen')
    m.slab('wick', (.15, 10.4, 0), (0, 8.3, 0), .3, .3, (0, 0, -1), 'pitch')
    for i, (a, l) in enumerate(((.4, 4.4), (1.7, 6.0), (3.0, 3.4), (4.4, 5.2), (5.4, 2.6))):       # what ran down
        x, z = math.cos(a) * 1.72, math.sin(a) * 1.72
        m.slab(f'drip{i}', (x, 8.3, z), (x * 1.08, 8.3 - l, z * 1.08), .75, .6, (math.cos(a), 0, math.sin(a)), 'wax')
        ball(m, f'bead{i}', (x * 1.12, 8.2 - l, z * 1.12), .5, 'wax', 5, 3)
    for i in range(4):
        a = i * TAU / 4 + .6
        d = V((math.cos(a), 0, math.sin(a)))
        m.root(f'root{i}', [d * 1.7 + (0, 4.6 - .5 * i, 0), d * 2.7 + (0, 2.6, 0), d * 3.4 + (0, .5, 0), d * 6.0 + (math.sin(a) * 1.4, -.2, math.cos(a) * 1.4)], .62, .16, '@root_skin', 4, n=4)
    return m


@model
def candle_flame():
    m = Thing('its flame, 5 high, standing on the wick (pivot 8,10,8). .unshaded().seeThrough()')
    for i in range(2):
        a = i * math.pi / 2 + .4
        m.stand(f'f{i}', '@candle_fire', (0, 12.4, 0), 2.8, 5.6, normal=(math.sin(a), 0, -math.cos(a)))
    return m


def _loop(r, y, tilt, turn_, wave, k, n=16):
    pts = []
    for i in range(n + 1):
        a = TAU * i / n
        p = V((r * math.sin(a), 0, -r * math.cos(a)))
        q = math.cos(a - turn_) * r * math.tan(tilt)
        pts.append(V((p[0], y + q + wave * math.sin(a * 3 + k), p[2])))
    return pts


@model
def thread_loops():
    def build(m, f):
        r = (15, 9.5, 6.6)[f]
        for i in range(5):
            m.thread(f'loop{i}', _loop(r * (1 + .12 * math.sin(i * 2.3)), 3.4 + i * 5.6, (.32, .2, .13)[f], i * 1.9, (1.6, .7, .15)[f], i), .42 + .06 * (i % 2), 'thread' if i % 2 else 'thread_dark')
        for i in range(4):                                                                      # loose ends with a bead of glass
            a = i * 1.7 + .5
            p = V((math.sin(a) * r, 7 + i * 5, -math.cos(a) * r))
            q = p * (1.18, 1, 1.18) - (0, 5.0, 0)
            m.thread(f'end{i}', through([p, p * (1.14, 1, 1.14) - (0, 1.6, 0), q], 3), .34, 'thread')
            ball(m, f'bead{i}', q - (0, .6, 0), .62, 'glass_red', 6, 3)
    return frames('red thread in five loops round a body, 30 high: 0 wide and slack (30 wide), 2 drawn tight (13 wide). .frames(3).smooth(). Pivot 8,0,8', 3, build)


@model
def snare():
    def build(m, f):
        for i in range(2):
            m.thread(f'loop{i}', _loop((7.5, 5.6)[f], 3.2 + i * 2.6, (.3, .14)[f], i * 2, (.6, .1)[f], i, 12), .55, 'thread')
        for i in range(6):                                                                      # to pegs in the ground
            a = i * TAU / 6 + .3
            d = V((math.sin(a), 0, -math.cos(a)))
            p, q = d * (7.5, 5.6)[f] + (0, 3.2 + 2.6 * (i % 2), 0), d * 18 + (0, .8, 0)
            sag = (0, (-1.8, .1)[f], 0)
            m.thread(f'line{i}', through([p, (p + q) / 2 + sag, q], 4), .42, 'thread' if i % 2 else 'thread_dark')
            m.slab(f'peg{i}', q + d * .6 + (0, 1.8, 0), q - d * .4 - (0, 1.6, 0), .95, .95, (0, 0, -1), 'bark')
    return frames('red threads that hold a foot to six pegs, 38 wide. 0 slack, 1 taut. .frames(2).smooth(). Pivot 8,0,8', 2, build)


# ------------------------------------------------------------------ souls, and what blooms for them

@model
def soul_():
    def build(m, f):
        q = f * TAU / 4
        for k, (z, w, at) in enumerate(((0, 1.0, 0), (1.6, .86, .7))):                             # two veils, one behind the other
            rows, cols = 7, 5
            grid = []
            for r in range(rows):
                t = r / (rows - 1)
                line = []
                for c in range(cols):
                    s = (c / (cols - 1) - .5) * 2
                    sway = 2.8 * t ** 1.4 * math.sin(t * 4.2 - q + at)
                    line.append(V((-s * 8 * w + sway, 31 - 31 * t * (1 - .06 * k), z + 2.4 * s * s * (1 - t) + 1.8 * t * math.sin(t * 3.5 - q + 1.2 + at) + 3.5 * t * t)))
                grid.append(line)
            m.flap(f'veil{k}', grid, '@soul', back=lambda r, c: ('@soul', (c + 1) / 4, r / 6, c / 4, (r + 1) / 6))
    return frames('a soul, 32 high, its face to the front: two veils that sway, 0 .. 4 over and over (4 is 0 again). White: tint it. .frames(5).smooth().unshaded().seeThrough(). Pivot 8,16,8', 5, build)


@model
def pale_flower():
    def build(m, f):
        g = (.05, .6, 1.0)[f]
        for k, (x, z, h, r) in enumerate(((0, 0, 13, 4.2), (3.6, 1.6, 9.5, 3.4), (-2.8, 2.4, 8, 3.0))):
            top = V((x * 1.3, h * g + .1, z * 1.3))
            pts = through([(x * .5, -.4, z * .5), (x * .9 + .7, h * .5 * g, z), top], 3)
            m.tube(f'stalk{k}', pts, .22 + .06 * g, 'stem_old', 4)
            o = ease(.45, 1, g)
            way = unit((.25 * math.copysign(1, x + .1), 1, -.35))
            m.petals(f'out{k}', top, way, r * (.1 + .9 * ease(.2, 1, g)), 6, '@petal_pale', .1 + .95 * o, cup=.35 - .7 * o, seed=k, parts=2, fold=20)
            for i in range(3):                                                                  # threads of light in it
                a = i * 2.1 + k
                d = unit(way + V((math.cos(a), 0, math.sin(a))) * .5)
                m.slab(f'stamen{k}{i}', top + d * r * .7 * (.1 + .9 * o), top, .22, .22, (0, 0, -1), 'light')
                m.panel(f'dot{k}{i}', top + d * r * .74 * (.1 + .9 * o), (0, 1, 0), (0, 0, -1), .7, .7, 'light_core', 'light_core')
        for i in range(4):
            a = i * TAU / 4 + .5
            d = V((math.cos(a), .9, math.sin(a)))
            m.leaf(f'blade{i}', d * .3 * (1, 0, 1), d * 5.5 * (.1 + .9 * g), 1.0, (-math.cos(a), .4, -math.sin(a)), 'stem_old', bend=-.8 * g, parts=2)
    return frames('flowers of the dead, eggshell with a brown line in every petal, 15 high. 0 in the ground, 1 a bud, 2 open. .frames(3).smooth(). Pivot 8,0,8', 3, build)


# ------------------------------------------------------------------ blood: thread and glass

def _limb(m, name, pts, w0, w1, glass='glass_red', core='thread_dark', segs=4):
    m.tube(name + '_g', pts, lambda t: w0 + (w1 - w0) * t, glass, segs, up=(.3, .2, 1))
    m.thread(name + '_t', pts, max(.35, w0 * .42), core)


def _figure(m, f, own):
    q = f * TAU / 4
    step, lift = math.sin(q), math.cos(q)
    wide = 1.0 if own else .72
    hip, neck = 12.4 if own else 14.0, 24 if own else 27.5
    y0, wrists = .35 * abs(lift), {}
    for s in (-1, 1):
        k = step * s
        hipp = V((s * 2.0 * wide, hip + y0, 0))
        knee = V((s * 2.3 * wide, hip * .53 + .5 * max(0, k), -1.0 - 2.4 * k))
        foot = V((s * 2.4 * wide, .5 + 1.4 * max(0, -k * lift), -3.6 * k + .5))
        _limb(m, f'thigh{s}', [hipp, (hipp + knee) / 2 + (0, 0, -.4), knee], 1.45 * wide, 1.0 * wide)
        _limb(m, f'shin{s}', [knee, (foot + knee) / 2 + (0, 0, .4), foot], 1.05 * wide, .55 * wide)
        m.fang(f'toe{s}', foot + (0, .2, .3), (0, -.18, -1), 3.4 * (1 if own else 1.2), 1.0 * wide, '@blood_blade', (0, -.2, 0), 1)
        sh = V((s * 3.9 * wide, neck - 1.4 + y0, 0))
        long = 1.0 if own else 1.24
        elbow = sh + V((s * 1.3, -5.0 * long, .7 + 2.0 * k))
        handp = elbow + V((s * .3, -4.6 * long, -2.2 + 2.6 * k))
        wrists[s] = handp
        _limb(m, f'upper{s}', [sh, (sh + elbow) / 2 + (s * .3, 0, 0), elbow], 1.15 * wide + .1, .85 * wide)
        _limb(m, f'fore{s}', [elbow, (handp + elbow) / 2, handp], .9 * wide, .55 * wide)
        for i in range(3):                                                                      # fingers of splinters
            m.fang(f'finger{s}{i}', handp, (s * .12 * (i - 1), -1, -.35 + .22 * (i - 1)), (3.2 if own else 5.2) - .5 * abs(i - 1), .7, '@blood_blade', (0, 0, -.5), 1)
        ball(m, f'joint{s}', elbow, .95 * wide, 'glass_deep', 5, 3)
        ball(m, f'knee{s}', knee, 1.15 * wide, 'glass_deep', 5, 3)
    rows = [(1.0, neck + .4), (3.6 * wide, neck - 1.0), (3.9 * wide, neck - 3.4), (2.7 * wide, neck - 7.6), (2.9 * wide, hip + .2), (1.4 * wide, hip - 1.4)]
    lathe(m, 'trunk', [(r, y + y0) for r, y in rows], 'glass_red', 7, squash=.62, dent=lambda r, s: 1 + .1 * math.sin(s * 2.7 + r * 1.9))
    m.thread('spine', through([(0, hip - 1 + y0, .3), (.4, hip + 5 + y0, .8), (-.2, neck - 3 + y0, .4), (0, neck + 1.5 + y0, 0)], 5), 1.1, 'thread_dark')
    m.helix('wound', lambda t: 4.1 * wide * (1.05 - .28 * math.sin(t * math.pi)), hip + y0, neck - 1 + y0, 3.2, .36, 'thread', steps=8, squash=.7)
    head = neck + (3.8 if own else 4.4) + y0                                                    # a drop with facets, nothing in it but two sparks
    tall = 1.12 if own else 1.4
    ball(m, 'head', (0, head, -.2), 2.75 if own else 2.4, 'glass_red', 7, 5, .06, 3, tall)
    ball(m, 'heart_of_head', (0, head, 0), 1.35, 'thread_dark', 6, 4, .1, 1, tall)
    end = head + (12.5 if own else 11)                                                          # it hangs from something: taut strings from the crown and the wrists, up to nothing
    for i, (p, top) in enumerate([(V((0, head + 2.4 * tall, 0)), V((.3 * math.sin(q), end, .6))), *[(h, V((s * 1.9 * wide, end - 1.5, .6))) for s, h in wrists.items()]]):
        m.thread(f'string{i}', [p + (top - p) * (k / 4) for k in range(5)], lambda t: .26 - .2 * t, 'thread' if i else 'thread_dark')
    z = -(2.75 if own else 2.4) * 1.02 - .2                                                     # no face: light falls through a crack
    m.thread('crack', [(.5, head + 1.9 * tall, z * .7), (-.25, head + 1.0 * tall, z * .93), (.35, head + .2, z), (-.3, head - .8, z * .97), (.15, head - 1.9, z * .8)], lambda t: .42 - .22 * t, 'light_core')
    m.thread('crack_b', [(.35, head + .2, z), (1.1, head + .5, z * .94), (1.5, head + .1, z * .84)], .22, 'light_core')
    chest = V((0, neck - 4.0 + y0, -2.2 * wide))                                                  # a knot where the heart would be
    ball(m, 'knot', chest, 1.05, 'thread', 6, 4, .2, 5)
    for i in range(3):
        a = 2.2 + i * .9
        m.thread(f'loose{i}', through([chest, chest + (math.cos(a) * 1.8, math.sin(a) * 1.0 - .6, -1.0), chest + (math.cos(a) * 2.4, -4.2 - i, -1.0 - .7 * math.sin(q + i))], 3), .28, 'thread')
    if own:                                                                                    # the double wears its owner's coat, as threads
        for i in range(9):
            a = math.radians(70 + i * 27.5)
            p = V((math.sin(a) * 3.6, neck - 1.2 + y0, -math.cos(a) * 2.4))
            u = V((math.sin(a) * (5.6 + .6 * math.sin(q + i)), 3.0 + 1.5 * (i % 2), -math.cos(a) * 4.8 + 1.2 * math.sin(q + i * .8)))
            m.thread(f'coat{i}', through([p, (p + u) / 2 + V((math.sin(a), 0, -math.cos(a))) * .4, u], 4), .5, 'thread' if i % 2 else 'thread_dark')


@model
def blood_figure():
    return frames('blood that got up: a thin figure of red glass on red thread, 36 high, long splinters for fingers. 0 .. 4 its step, over and over (4 is 0 again). .frames(5).smooth().seeThrough(). Pivot 8,0,8',
                  5, lambda m, f: _figure(m, f, False))


@model
def blood_double():
    return frames("the caster's own blood: as tall and broad as they are (32), a coat of threads on it. 0 .. 4 its step, over and over (4 is 0 again). .frames(5).smooth().seeThrough(). Pivot 8,0,8",
                  5, lambda m, f: _figure(m, f, True))


@model
def blood_knot():
    def build(m, f):
        g = (.08, .4, .75, 1.0)[f]
        for i in range(3):
            pts = []
            for j in range(13):
                t = j / 12
                a = i * TAU / 3 + t * (3.0 + 4.0 * g)
                r = 8.5 * (1 - t) ** 1.6 * (1.25 - .5 * g) + 1.7 * math.sin(math.pi * t) * g + .3
                pts.append(V((r * math.cos(a), 30 * t ** 1.25 * g + .3, r * math.sin(a))))
            m.thread(f'strand{i}', pts, lambda t: .95 - .4 * t, 'thread' if i else 'thread_dark')
            top = pts[-1]
            m.fang(f'tip{i}', top, (math.cos(i * 2.1) * .4, 1, math.sin(i * 2.1) * .4), 3.6 * g + .2, .9, '@blood_blade', parts=1)
        for i in range(7):                                                                      # splinters stand up with it
            a = i * TAU / 7
            r = 7.2 - 3.0 * g
            m.fang(f'glass{i}', (r * math.cos(a), .1, r * math.sin(a)), (math.cos(a) * (.75 - .3 * g), 1, math.sin(a) * (.75 - .3 * g)), (5 + 9 * (i % 3) / 2) * g + .4, 1.7, '@blood_blade', parts=1)
    return frames('blood that stands up: threads wind out of the ground and take splinters of glass with them, 34 high. 0 flat .. 3 up. .frames(4).smooth().seeThrough(). Pivot 8,0,8', 4, build)


@model
def glass_shards():
    rnd = np.random.RandomState(12).rand(40, 6)

    def build(m, f):
        t = (0, .5, 1.0)[f]
        for i in range(24):
            a, b = i * 2.4, math.asin(2 * (i + .5) / 24 - 1)
            d = V((math.cos(a) * math.cos(b), math.sin(b), math.sin(a) * math.cos(b)))
            q = rnd[i]
            at = V((0, 8, 0)) + d * (3.4 + 13 * t * (.6 + .6 * q[0])) - V((0, 4.5 * t * t, 0))
            way = unit(d * .6 + V((q[1] - .5, q[2] - .5, q[3] - .5)) * (.6 + 2.2 * t))
            m.fang(f's{i}', at, way, 3.0 + 2.4 * q[4], 1.7 + q[5], '@blood_blade', parts=1, thick=.5)
    return frames('a body of red glass that flies apart, 7 wide at 0, 40 wide at 2. .frames(3).smooth().seeThrough(). Pivot 8,8,8', 3, build)


@model
def blood_drop():
    m = Thing('a bead of red glass on a torn thread, 12 long, hanging from its pivot 8,14,8')
    m.thread('thread', through([(0, 14, 0), (.5, 11, .2), (-.3, 7.5, 0), (0, 4.6, 0)], 5), .5, 'thread')
    lathe(m, 'bead', [(.3, 5.0), (.9, 3.9), (1.45, 2.4), (1.1, 1.2), (.4, .7)], 'glass_deep', 7)
    m.panel('shine', (-.5, 3.0, -1.35), (0, 1, 0), (-.3, .2, -1), .5, .9, 'eggshell')
    return m


@model
def wound():
    m = Thing('an open wound: a tear like in cloth, 10 high, threads hanging out of it, a bead of glass on each. Its face to the front. Pivot 8,8,8')
    m.panel('tear', (0, 8, 0), (.16, 1, 0), (0, 0, -1), 7, 10.5, '@tear', '@tear')
    for i, (x, y, l) in enumerate(((.5, 7.6, 7.5), (-.6, 6.2, 5.0), (.2, 5.2, 8.6))):
        pts = through([(x, y, -.2), (x * 1.6, y - .6, -1.7), (x * 1.8 + .3 * math.sin(i * 2), y - l * .6, -1.6), (x * 1.5, y - l, -1.2)], 4)
        m.thread(f'thread{i}', pts, .4, 'thread')
        ball(m, f'bead{i}', pts[-1] - (0, .5, 0), .7, 'glass_deep', 6, 3, tall=1.25)
        m.panel(f'shine{i}', pts[-1] + V((-.25, -.3, -.7)), (0, 1, 0), (0, 0, -1), .28, .5, 'eggshell')
    return m


@model
def blood_armour():
    def build(m, f):
        t = (1.0, .35, 0)[f]                                                                     # how far off its plates still are

        def plate_(name, pts, n, look='glass_red', cols=None):
            """pts: a grid of points of a bent plate; the whole of it is moved out along n while it is not closed yet."""
            off = V(n, float) * (13 * t) + V((0, 3.5 * t, 0))
            m.flap(name, [[p + off for p in row] for row in pts], look, back='glass_deep')
        body = lambda a, y, rx, rz: V((-math.sin(a) * rx, y, -math.cos(a) * rz))
        for s in (-1, 1):                                                                       # the chest plate in two halves, sewn in the middle
            grid = [[body(a if s < 0 else a - 1.32, y, rx, rz) for a in np.linspace(.04, 1.28, 4)] for y, rx, rz in ((23.2, 3.7, 2.4), (20.6, 4.8, 3.4), (17.2, 4.5, 2.9), (13.6, 4.3, 2.7))]
            plate_(f'front{s}', grid, (s * .5 * (1 if s > 0 else 1), 0, -1))
            grid = [[body(math.pi + (a if s > 0 else a - 1.32) , y, rx, rz) for a in np.linspace(.04, 1.28, 4)] for y, rx, rz in ((23.4, 3.8, 2.5), (20.4, 4.7, 3.0), (17.0, 4.5, 2.8), (13.4, 4.3, 2.7))]
            plate_(f'back{s}', grid, (s * .5, 0, 1))
            for k in range(3):                                                                  # shoulders of three plates, one under the other
                grid = []
                for b in np.linspace(-.75 + .5 * k, .55 + .5 * k, 3):
                    r = 3.5 - .22 * k
                    grid.append([V((s * (5.2 + (r + .5) * math.sin(b)), 21.6 + r * math.cos(b) * 1.05 - .5 * abs(z_) / 3 - .35 * k, z_ * (1 - .1 * k))) for z_ in np.linspace(-3.2, 3.2, 5)])
                plate_(f'shoulder{s}{k}', grid if s < 0 else [row[::-1] for row in grid], (s, .5, 0), 'glass_red' if k % 2 == 0 else 'glass_deep')
            m.fang(f'spike{s}', V((s * 7.4, 23.9, 0)) + V((s, .5, 0)) * 13 * t, (s * .9, .75, .1), 3.0, 1.4, '@blood_blade', (0, .8, 0), 2)
            for k in range(3):                                                                  # a skirt of splinters
                a = (.35 + .62 * k)
                q = V((-math.sin(a) * 4.7 * s, 13.6, -math.cos(a) * 3.3))
                n = unit((-math.sin(a) * s, 0, -math.cos(a)))
                m.fang(f'tasset{s}{k}', q + n * 13 * t + (0, 1.0, 0), n * .22 + (0, -1, 0), 8.0 - .7 * k, 3.6, '@blood_blade', n * .5, 2, thick=.22, spin=0)
        for i in range(6):                                                                      # the seam down its front
            y = 22.4 - i * 1.45
            for s in (-1, 1):
                m.slab(f'stitch{i}{s}', V((s * .95, y + .5, -3.55)) + V((0, 3.5 * t, -13 * t)), V((-s * .95, y - .5, -3.6)) + V((0, 3.5 * t, -13 * t)), .38, .3, (0, 0, -1), 'thread')
        ball(m, 'knot', V((0, 13.2, -3.4)) + V((0, 3.5 * t, -13 * t)), 1.0, 'thread', 6, 4, .2, 3)
        m.thread('knot_end', [V(p) + V((0, 3.5 * t, -13 * t)) for p in ((.2, 13.0, -3.9), (.9, 11.2, -4.4), (.6, 9.0, -4.4))], .36, 'thread')
        m.helix('gorget', 3.2, 23.0, 24.6, 1.5, .55, 'thread', steps=10, squash=.8)
    return frames('armour of red glass plates sewn together, for a body 32 high: its front, back, shoulders and a skirt of splinters. 0 its plates still a block away .. 2 closed. '
                  '.frames(3).smooth().seeThrough(). Pivot 8,0,8', 3, build)


# ------------------------------------------------------------------ fire

@model
def veins():
    m = Thing('burning veins on all four sides of a body, 12 wide, 32 high, 8 deep: stretch it to who burns. .unshaded().seeThrough(). Pivot 8,0,8')
    for i, (n, w, d) in enumerate((((0, 0, -1), 12.4, 4.3), ((0, 0, 1), 12.4, 4.3), ((1, 0, 0), 8.6, 6.2), ((-1, 0, 0), 8.6, 6.2))):
        u0, u1 = (0, 1) if i % 2 == 0 else (1, 0)
        m.panel(f'v{i}', V(n) * d + (0, 16, 0), (0, 1, 0), n, w, 32, ('@fire_veins', u0, 0, u1, 1), ('@fire_veins', u1, 0, u0, 1))
    return m


def _fire(name, sheet, lick, says):
    def made():
        def build(m, f):
            q = f * TAU / 4
            def sheet_(name, line, side, w, pic, rows):
                """A sheet of flame along a line from its foot up; side(t): which way it is broad there."""
                pts = through(line, rows)[::-1]
                grid = [[p - V(side(1 - r / rows)) * w / 2, p + V(side(1 - r / rows)) * w / 2] for r, p in enumerate(pts)]
                m.flap(name, grid, pic, back=lambda r, c: (pic, 1, r / rows, 0, (r + 1) / rows))
            for i in range(3):                                                                  # its middle: broad sheets, crossed
                a = i * math.pi / 3 + .2
                sway = V((math.cos(q), 0, math.sin(q))) * 1.1
                sheet_(f's{i}', [(0, -.2, 0), V((0, 8.4, 0)) + sway * .4, V((0, 17, 0)) + sway], lambda t, a=a: (math.cos(a), 0, math.sin(a)), 12.5, sheet, 3)
            for i in range(7):                                                                  # round it tongues that lean out and curl back in
                a = i * TAU / 7 + .5
                tall = (13.5, 9.5, 15, 11, 12.5, 9, 11.5)[i]
                d, across = V((math.cos(a), 0, math.sin(a))), V((-math.sin(a), 0, math.cos(a)))
                sway = V((math.cos(q + i * 1.3), 0, math.sin(q + i * 1.7))) * 1.2
                line = [d * 3.2, d * 5.2 + (0, tall * .34, 0) + sway * .3, d * 5.2 + (0, tall * .68, 0) + sway, d * 3.4 + (0, tall, 0) + sway * 1.8]
                sheet_(f't{i}a', line, lambda t: across, 7.0, lick, 6)
                foot, tip = d * 4.3, d * 4.3 + (0, tall * .97, 0) + sway * 1.6                    # straight: a sheet bent in its own plane gapes at every bend
                sheet_(f't{i}b', [foot, (foot + tip) / 2, tip], lambda t: d, 5.6, lick, 2)
        return frames(says + ' 0 .. 4 its sway, over and over (4 is 0 again). .frames(5).smooth().unshaded().seeThrough(). Pivot 8,0,8', 5, build)
    named(name, made)


_fire('flame_black', '@black_fire', '@black_lick', 'black flame with a green edge, 17 high, 13 wide.')
_fire('flame_life', '@spring_fire', '@spring_lick', 'a flame like the spring sun, 17 high, 13 wide.')


# ------------------------------------------------------------------ the evil word

@model
def glyph_():
    m = Thing('the evil word: one letter of ink with a green edge, 16 wide, standing. .unshaded().seeThrough(). Pivot 8,8,8')
    m.stand('glyph', '@glyph', (0, 8, 0), 16, 16)
    return m


@model
def ink_ring():
    m = Thing('a round of ink with a torn green rim, 16 wide, flat. .unshaded().seeThrough(). Pivot 8,0,8')
    m.panel('ink', (0, .1, 0), (0, 0, -1), (0, 1, 0), 16, 16, '@ink_pool', ('@ink_pool', 0, 1, 1, 0))
    return m


@model
def word_racing_heart():
    def build(m, f):
        k = (1.0, 1.24)[f]
        with m.turned(place((0, 8, 0), size=k)):
            for s in (-1, 1):                                                                   # a pincushion heart, tied with thread
                rows = [(s * 1.9, 3.6, 1.7), (s * 2.4, 2.2, 3.0), (s * 2.1, -.2, 3.4), (s * 1.1, -2.8, 2.6), (0, -5.2, 1.0)]
                grid = [[V((x + r * math.cos(b) * (1.0 if math.cos(b) * s > 0 else .7), y, -r * .78 * math.sin(b))) for b in np.linspace(0, TAU, 9)[:-1]] for x, y, r in rows]
                m.skin(f'half{s}', grid, 'cloth_red', flip=True)
                lid(m, f'top{s}', (s * 1.9, 3.7, 0), 1.6, 'cloth_red')
            lid(m, 'low', (0, -5.2, 0), .9, 'cloth_red', (0, -1, 0))
            m.thread('tie_a', [(4.9, 2.6, -1.8), (2.4, 1.0, -3.0), (0, -.4, -2.7), (-2.4, -2.0, -2.7), (-3.6, -2.8, -1.0)], .5, 'thread_light')
            m.thread('tie_b', [(-4.9, 2.6, -1.8), (-2.4, 1.0, -3.0), (0, -.4, -2.8), (2.4, -2.0, -2.7), (3.6, -2.8, -1.0)], .5, 'thread_light')
            for i, (x, y, z) in enumerate(((2.6, 2.4, -2.6), (-1.0, 1.4, -2.7), (.8, -2.8, -2.2))):   # pins in it
                d = unit((x * .4, y * .2 + .5, -1.6))
                m.slab(f'pin{i}', V((x, y, z)) + d * 3.4, (x, y, z), .32, .32, (0, 1, 0), 'steel')
                ball(m, f'pinhead{i}', V((x, y, z)) + d * 3.6, .62, 'ink_edge', 6, 3)
    return frames('a racing heart: a pincushion, tied with thread, pins in it, 12 high. 0, 1 a beat. .frames(2).smooth(). Pivot 8,8,8', 2, build)


@model
def word_headache():
    m = Thing('a headache: an egg with a plain face, a wedge of iron driven into it, cracks, 14 high. Pivot 8,8,8')
    rows = [(1.3, 13.2), (2.9, 12.0), (3.9, 9.8), (4.2, 7.4), (3.8, 5.0), (2.6, 3.0), (1.0, 2.2)]
    lathe(m, 'egg', rows, 'eggshell', 9)
    lid(m, 'egg_low', (0, 2.2, 0), .9, 'eggshell', (0, -1, 0), 9)
    m.slab('wedge', (.4, 17.4, 0), (.2, 11.0, 0), 2.6, 1.5, (0, 0, -1), 'steel_dark', 'steel')
    m.slab('wedge_top', (.4, 18.0, 0), (.4, 17.0, 0), 3.4, 2.3, (0, 0, -1), 'steel_dark', 'rust')
    for i, pts in enumerate((((0, 12.6, -2.8), (-.9, 11.0, -3.6), (.2, 9.8, -4.1), (-.7, 8.2, -4.4)), ((1.0, 12.4, -2.7), (2.2, 10.8, -3.3), (2.0, 9.2, -3.9), (3.2, 7.8, -3.4)), ((-1.0, 12.4, -2.4), (-2.6, 11.2, -2.8), (-3.0, 9.6, -3.0)))):
        m.thread(f'crack{i}', pts, lambda t: .55 - .3 * t, 'pitch')
    for s in (-1, 1):                                                                           # it squeezes its eyes shut
        m.slab(f'eye_a{s}', (s * 2.2, 7.5, -3.95), (s * .9, 6.8, -4.35), .42, .3, (0, 0, -1), 'pitch')
        m.slab(f'eye_b{s}', (s * 2.2, 6.2, -3.95), (s * .9, 6.8, -4.35), .42, .3, (0, 0, -1), 'pitch')
    m.thread('mouth', [(1.4, 4.4, -3.7), (.5, 4.9, -3.95), (-.5, 4.3, -3.95), (-1.4, 4.8, -3.7)], .36, 'pitch')
    for i in range(3):
        m.panel(f'bit{i}', (1.6 - 1.7 * i, 13.8 + .7 * (i % 2), -1.8), (.4, 1, 0), (.2 * i, .2, -1), 1.3, 1.0, 'eggshell', 'eggshell_in')
    return m


@model
def word_blurred_eyes():
    m = Thing('blurred eyes: an eye bound with linen, ink running from under it, 16 wide. Pivot 8,8,8')
    ball(m, 'ball', (0, 8, 0), 4.4, 'eggshell', 10, 6)
    m.panel('iris', (0, 7.9, -5.5), (.1, 1, 0), (0, 0, -1), 9.6, 4.8, '@stare')
    for i, (tilt, y, w) in enumerate(((.2, 10.9, 2.2), (-.16, 4.9, 2.2), (.62, 8.0, 1.5))):
        pts = _loop(5.0, y, tilt, .6 + i, .1, i, 12)
        for j in range(12):
            p, q = pts[j], pts[j + 1]
            c = (p + q) / 2
            m.panel(f'band{i}{j}', c, (0, 1, 0), (c[0], 0, c[2]), float(np.linalg.norm(q - p)) * 1.08, w, 'linen', 'linen')
    m.leaf('end_a', (4.6, 9.4, 1.2), (9.6, 7.6, 2.6), 2.2, (0, .3, -1), 'linen', bend=.7, fold=6)
    m.leaf('end_b', (4.6, 8.8, 1.4), (8.6, 4.8, 3.0), 2.0, (0, .3, -1), 'linen', bend=-.6, fold=6)
    for i, (x, l) in enumerate(((-1.6, 5.2), (.4, 7.0), (1.9, 3.8))):
        m.slab(f'run{i}', (x, 6.6, -5.7), (x + .1, 6.4 - l, -5.5), .6, .3, (0, 0, -1), 'ink')
        ball(m, f'drop{i}', (x + .1, 6.2 - l, -5.5), .6, 'ink', 5, 3)
    return m


@model
def word_nosebleed():
    m = Thing('a nosebleed: a mask of eggshell with a red thread running out of its nose, 14 high. Pivot 8,8,8')
    grid = []
    for r in range(6):
        t = r / 5
        y = 14 - 12 * t
        w = 4.8 * math.sin(math.pi * (.2 + .68 * t)) ** .7
        grid.append([V((-w * math.sin(a), y, -3.6 * math.cos(a) * (.75 + .25 * math.sin(math.pi * t)))) for a in np.linspace(-1.35, 1.35, 7)])
    m.flap('mask', grid, 'eggshell', back='eggshell_in')
    for s in (-1, 1):
        m.panel(f'eye{s}', (s * 1.75, 9.4, -3.6), (s * -.2, 1, 0), (s * .45, 0, -1), 1.9, .95, 'pitch')
        m.slab(f'brow{s}', (s * .8, 10.9, -3.75), (s * 2.8, 11.3, -3.2), .4, .3, (0, 0, -1), 'bark_dark')
    m.panel('nose', (0, 7.9, -4.3), (0, 1, .32), (0, .3, -1), 1.3, 3.0, 'eggshell')
    for s in (-1, 1):
        m.panel(f'nose_side{s}', (s * .55, 7.8, -4.0), (0, 1, .32), (s, 0, -.4), 1.3, 2.9, 'eggshell_in')
    m.panel('mouth', (0, 4.6, -3.55), (0, 1, 0), (0, -.1, -1), 1.8, .5, 'pitch')
    a = through([(.35, 6.5, -4.3), (.5, 5.4, -4.7), (.8, 3.4, -4.3), (.5, -.6, -4.4), (.9, -3.0, -4.4)], 7)
    m.thread('thread_a', a, .5, 'thread')
    b = through([(-.35, 6.5, -4.3), (-.6, 5.2, -4.6), (-.5, 2.6, -4.2), (-.9, .8, -4.3)], 5)
    m.thread('thread_b', b, .42, 'thread')
    for i, p in enumerate((a[-1], b[-1])):
        lathe(m, f'bead{i}', [(.25, p[1] + .4), (.8, p[1] - .6), (.95, p[1] - 1.4), (.4, p[1] - 2.2)], 'glass_deep', 7, cx=p[0], cz=p[2])
        m.panel(f'shine{i}', V(p) + (-.3, -1.0, -.95), (0, 1, 0), (0, 0, -1), .35, .6, 'eggshell')
    m.thread('band_l', [(4.6, 9.6, -.9), (6.2, 10.4, 1.4), (6.6, 9.0, 3.4)], .35, 'thread_dark')
    m.thread('band_r', [(-4.6, 9.6, -.9), (-6.0, 9.0, 1.6), (-6.8, 10.2, 3.2)], .35, 'thread_dark')
    return m


@model
def word_spinning_head():
    m = Thing('a spinning head: a wooden top, painted, 14 high: spin it. Pivot 8,8,8')
    rows = [(.75, 14.4), (.75, 11.6), (1.4, 11.2), (4.2, 10.0), (5.0, 8.6), (4.4, 6.8), (2.6, 4.4), (.9, 2.6), (.3, 1.2)]
    looks = ['wood', 'wood_dark', 'eggshell', 'cloth_red', 'eggshell', 'ink', 'wood', 'steel_dark']
    grid = [[around(s / 12, r, r, y) for s in range(12)] for r, y in rows]
    m.skin('top', grid, lambda r, c: ('ink' if c % 4 == 0 else 'eggshell') if r == 2 else ('ink' if (c + 1) % 3 == 0 else 'cloth_red') if r == 3 else looks[r])
    lid(m, 'cap', (0, 14.4, 0), .7, 'brass')
    ball(m, 'knob', (0, 14.9, 0), 1.0, 'brass', 7, 4)
    for s in range(2):                                                                          # thread flies off it
        pts = [V(((5.2 + 1.1 * t) * math.sin(math.pi * s + t * 1.5), 8.6 - .8 * t, -(5.2 + 1.1 * t) * math.cos(math.pi * s + t * 1.5))) for t in np.linspace(0, 1.6, 7)]
        m.thread(f'whip{s}', pts, .4, 'thread')
    return m


# ------------------------------------------------------------------ the woman of stone

@model
def statue():
    def build(m, f):
        t = (0, .34, .72, 1.0)[f]
        lathe(m, 'plinth', [(11.4, 4.6), (12.4, 4.2), (12.4, 3.6), (11.5, 3.1), (11.3, .9), (13.2, .5), (13.4, -.6)], '@stone_plinth', 12)
        lid(m, 'plinth_top', (0, 4.55, 0), 10.8, 'stone', segs=12)
        # her gown: narrow folds from the girdle down
        n = 14
        rows = [(3.0, 38.6), (4.4, 36.4), (4.3, 32.6), (3.5, 28.8), (4.4, 24.0), (5.4, 16.0), (6.6, 8.0), (7.6, 4.4)]
        lathe(m, 'gown', rows, '@stone_gown', n, squash=.8, dent=lambda r, s: 1 + (.02 + .055 * min(1, r / 5)) * (-1) ** s)
        for s in (-1, 1):
            m.slab(f'cord{s}', (s * .7, 28.6, -3.3), (s * (1.1 + .3 * t), 17.6, -4.9), .7, .6, (0, 0, -1), 'stone_light')
            ball(m, f'tassel{s}', (s * (1.1 + .3 * t), 16.8, -5.0), .95, 'stone_light', 6, 3, tall=1.5)
            m.slab(f'shoe{s}', (s * 1.9, 5.0, -5.6), (s * 2.0, 5.0, -8.4), 2.0, 1.2, (0, 1, 0), 'stone')
        # her head: bowed, a veil round it
        with m.turned(place((0, 0, 0), x=-9, about=(0, 40, 0))):
            lathe(m, 'neck', [(1.7, 41.0), (2.0, 38.4)], 'stone', 8)
            hr = [(1.4, 49.6), (3.0, 48.5), (3.9, 46.6), (4.05, 44.4), (3.6, 42.4), (2.7, 41.0), (1.5, 40.3)]
            grid = [[around(s / 12, r * .92, r, y) for s in range(12)] for r, y in hr]

            def face(r, c):
                """The six columns before are her face, laid over them from ear to ear."""
                k = (c + 6) % 12
                if not 3 <= k <= 8:
                    return 'stone'
                top = (49.6 - hr[r][1]) / 9.3, (49.6 - hr[r + 1][1]) / 9.3
                return ('@stone_face', (k - 3) / 6, top[0], (k - 2) / 6, top[1])
            m.skin('head', grid, face)
            m.slab('nose', (0, 45.6, -4.15), (0, 43.7, -4.85), .95, .9, (0, .2, -1), 'stone_light')
            m.panel('chin', (0, 40.9, -2.5), (0, 0, -1), (0, -1, -.2), 2.6, 2.6, 'stone')
            veil = []
            for r, (rad, y, dz) in enumerate(((1.6, 51.0, .2), (4.0, 50.2, .1), (5.1, 48.2, .2), (5.5, 45.4, .5), (5.6, 42.6, .8), (6.2, 39.8, .8), (7.4, 36.6, .6))):
                e = (.12, .12, .155, .175, .17, .15, .1)[r]
                veil.append([V((-math.sin(TAU * (e + (1 - 2 * e) * c / 11)) * rad, y - .5 * math.cos(c * 1.9) * (r > 4), -math.cos(TAU * (e + (1 - 2 * e) * c / 11)) * rad * .98 + dz)) for c in range(12)])
            m.flap('veil', veil, '@stone_veil', back='stone_dark')
            lid(m, 'veil_top', (0, 51.0, .4), 1.6, 'stone')
            # behind it a ring of stone twigs, like a nest
            for i in range(16):
                a = i * TAU / 16 + .15
                r = 7.6 + .5 * math.sin(i * 2.7)
                c = V((math.cos(a) * r, 46.4 + math.sin(a) * r, 3.6 + .5 * (-1) ** i))
                d = V((-math.sin(a), math.cos(a), 0))
                out = V((math.cos(a), math.sin(a), 0))
                m.slab(f'twig{i}', c + d * 2.4 + out * .5, c - d * 2.4 - out * .4, .85, .7, (0, 0, -1), 'stone_light' if i % 3 else 'stone_dark', ext=.2)
                if i % 2 == 0:
                    m.slab(f'ray{i}', c + out * (2.6, 4.4, 1.6, 3.4, 5.2, 1.2, 3.9, 2.2)[i // 2] + d * (.9 * math.sin(i * 1.9)), c, .6, .5, (0, 0, -1), 'stone')
        # her arms: folded before her, then spread; they carry the cloak
        hands = {}
        for s in (-1, 1):
            sh = V((s * 4.0, 35.6, -.2))
            el = V((s * (5.2 + 4.0 * t), 29.6 + 1.8 * t, -2.6 + .8 * t))
            ha = V((s * (1.0 + 14.4 * t), 32.4 - 1.2 * t, -5.2 + 1.4 * t))
            m.tube(f'sleeve{s}', [sh, (sh + el) / 2 + (s * .5, 0, 0), el, (el + ha) / 2 + (0, -.4, 0), ha - unit(ha - el) * 1.2], lambda q: 1.7 + 1.0 * max(0, q - .35) * 1.2, 'stone', 8, up=(0, .3, 1))
            m.panel(f'sleeve_in{s}', ha - unit(ha - el) * 1.1, (0, 1, 0), unit(ha - el), 3.2, 3.2, 'stone_dark')
            way = unit((1 - t) * V((-s * .25, 1, -.2)) + t * V((s * .9, .25, -.35)))
            pn = unit((1 - t) * V((-s, .1, 0)) + t * V((0, .35, -1)))
            m.slab(f'palm{s}', ha + way * 2.4, ha - way * .4, 2.1, .95, pn, 'stone_light')
            for i in range(4):
                side = np.cross(way, pn) * (i - 1.5) * .52
                m.slab(f'finger{s}{i}', ha + way * (4.7 - .35 * abs(i - 1.4)) + side * 1.1, ha + way * 2.2 + side, .5, .55, pn, 'stone_light')
            m.slab(f'thumb{s}', ha + way * 2.6 + np.cross(way, pn) * -1.9 * s, ha + way * .8 + np.cross(way, pn) * -.8 * s, .6, .6, pn, 'stone_light')
            hands[s] = ha
        # her cloak: long folds from the shoulders to the ground; her hands open it
        rows_, cols = 8, 22
        grid = []
        for r in range(rows_):
            q = r / (rows_ - 1)
            y = 37.4 - 33.0 * q
            line = []
            for c in range(cols):
                k = c / (cols - 1)
                e = .02 + .02 * t
                a = TAU * (e + (1 - 2 * e) * k)
                rad = 5.4 + 4.6 * q ** 1.2 + 1.8 * t * q
                wave = 1 + (.03 + .09 * q) * math.cos(k * 15 * TAU)
                p = V((-math.sin(a) * rad * wave * 1.08, y, -math.cos(a) * (rad * .86 + .6) * wave + .5))
                s = -1 if k < .5 else 1
                w = max(0, 1 - min(k, 1 - k) / .32) ** 1.25 * ease(0, 1, t)
                hang = hands[s] + V((s * (1.2 - 1.6 * q), -1.0 - 26.0 * q, .8 + (1.8 + .9 * math.cos(k * 15 * TAU)) * q))       # from her hand straight down
                line.append(p * (1 - w) + hang * w)
            grid.append(line)
        m.flap('cloak', grid, '@stone_folds', back=lambda r, c: ('@stone_lining', 1 - (c + 0) / (cols - 1), r / (rows_ - 1), 1 - (c + 1) / (cols - 1), (r + 1) / (rows_ - 1)))
        for i in range(7):                                                                      # ivy at her feet
            a = i * .9 + 2.0
            p = V((math.sin(a) * 11.8, 1 + (i % 3) * 1.4, -math.cos(a) * 11.8))
            m.leaf(f'ivy{i}', p, p + (math.sin(a) * 1.2, 2.8 - (i % 2) * 5.0, -math.cos(a) * 1.2), 3.0, (math.sin(a), .2, -math.cos(a)), '@leaf_ivy', bend=.4, parts=1)
    return frames('a woman of old stone on a plinth, 56 high: a veil over her bowed head, a gown, a cloak that falls to the ground, a ring of stone twigs behind her; cracked, mossy. '
                  '0 her cloak shut, 3 her arms spread and it open (36 wide), stars in its lining. .frames(4).smooth(). Pivot 8,0,8', 4, build)


@model
def statue_light():
    m = Thing('the light in her open cloak, 28 high, before her gown: play it with the statue, same pivot. White: tint it. .unshaded().seeThrough()')
    m.stand('glow', '@halo', (0, 20, -7.6), 30, 44)
    m.stand('rays', '@rays', (0, 21, -8.2), 22, 30)
    m.stand('star', '@star', (0, 26, -9.0), 8, 8)
    return m


@model
def rubble():
    m = Thing('what is left of her: broken stone, half of her face among it, 28 wide, 9 high. Pivot 8,0,8')
    rnd = np.random.RandomState(31)
    for i in range(17):
        a, d = i * 2.4, 2 + 10 * (i / 17) ** .7
        c = V((math.cos(a) * d, 1.2 + 3.6 * (1 - d / 13) * rnd.rand() * 1.6, math.sin(a) * d))
        s = 1.6 + 2.2 * rnd.rand() * (1.2 - d / 16)
        ball(m, f'stone{i}', c, s, ('stone', 'stone_light', 'stone_dark', 'stone')[i % 4], 6, 4, .45, i, .8)
    for i in range(6):                                                                          # pieces of folds
        a = i * 1.05 + .4
        p = V((math.cos(a) * 6, 1.4, math.sin(a) * 6))
        m.slab(f'fold{i}', p + (math.cos(a + 1) * 3.6, 1.6 + rnd.rand() * 2, math.sin(a + 1) * 3.6), p, 3.4, 1.0, (math.cos(a) * .4, 1, math.sin(a) * .4), ('@stone_folds', i / 6, .1, i / 6 + .12, .6), 'stone_dark')
    with m.turned(place((-1.0, 5.6, -4.4), x=-34, z=24)):
        m.panel('face', (0, 0, 0), (0, 1, 0), (0, 0, -1), 5.4, 5.2, ('@stone_face', 0, .02, 1, .62), 'stone_dark', .9, 'stone_dark')
        m.slab('nose', (0, .2, -.6), (0, -1.7, -1.1), .8, .7, (0, .2, -1), 'stone_light')
    return m


# ------------------------------------------------------------------ what obeys

@model
def thorn_crown():
    m = Thing('a ring of black thorns, 14 wide, 5 high: round a neck or over a head. Pivot 8,0,8')
    for i in range(3):
        pts = [V(((6.0 + .7 * math.sin(3 * a + i * 2.1)) * math.sin(a), 1.8 + 1.1 * math.cos(3 * a + i * 2.1), -(6.0 + .7 * math.sin(3 * a + i * 2.1)) * math.cos(a))) for a in np.linspace(0, TAU, 19)]
        m.tube(f'vine{i}', pts, .55 - .08 * i, 'ink' if i < 2 else 'ink_edge', 4, ends=False)
        if i < 2:
            m.thorns(f'thorn{i}', pts, 2.9, 1.1, 13, '@thorn_ink', seed=i, r=.4, start=0, stop=1, lean=.2)
    for i in range(3):
        a = i * TAU / 3
        c = V((6.2 * math.sin(a), 1.9, -6.2 * math.cos(a)))
        m.petals(f'rose{i}', c, unit(c + (0, 3, 0)), 1.6, 4, '@leaf_dead', .7, seed=i, parts=1)
    return m
