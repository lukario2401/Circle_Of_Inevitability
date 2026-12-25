"""Key 1, the Villain: a tall hat, black gloves, a coat, and eyes that do not blink.

    villain                    the shadow that stands up behind them, 0 wrapped in its cloak .. 3 its claws spread
    long_shadow                the same thrown over the ground before them: flat, its feet at the pivot, 16 long
    cowed_eyes                 two eyes that keep looking at you, 0 shut .. 2 wide
    fist, hand                 a black glove, clenched; and opening, 0 flat .. 3 clenched (hand_pale: Surgery's, eggshell)
    grip                       the clenched hand with a collar in it
    purse, coin                what Shakedown turns upside down
    coat                       an empty coat and its hat, 0 standing .. 3 a heap; coat_tail: what one still sees of them, 0 .. 2
    blow, cracks               the star of a blow (white, standing), what it leaves in the ground (flat)
"""
import math

import numpy as np

import textures  # noqa: F401
from kit import TAU, Thing, V, ball, ease, frames, lathe, lid, model, named, place, through, unit


# ------------------------------------------------------------------ hands

def hand(m, name='hand', curl=0.0, skin='leather_black', cuff='leather', trim='cloth_red', spread=1.0, thumb=None, ring=True, nails=None):
    """A right hand from its wrist (0, 0, 0) up, its palm to the front, about 14 high when it is flat. curl 0 flat .. 1 a fist."""
    lathe(m, name + '_cuff', [(3.0, .6), (3.3, -1.2), (4.3, -4.6)], cuff, 9, squash=.72)
    lathe(m, name + '_hem', [(4.45, -4.1), (4.6, -5.3)], trim, 9, squash=.74)
    lid(m, name + '_in', (0, -4.9, 0), 3.3, 'pitch' if skin != 'linen' else trim, (0, -1, 0), 9)          # nobody in it: the dark, or light
    m.slab(name + '_wrist', (0, 1.8, 0), (0, -.4, 0), 4.4, 2.8, (0, 0, -1), skin)
    m.slab(name + '_palm', (0, 6.4, 0), (0, 1.0, 0), 6.4, 2.7, (0, 0, -1), skin)
    m.slab(name + '_back', (0, 6.0, 1.35), (0, 2.0, 1.2), 5.2, .9, (0, 0, -1), skin)
    for i in range(3):                                                                          # seams on the back of the glove
        m.slab(f'{name}_seam{i}', (1.7 - i * 1.7, 5.6, 1.9), (1.4 - i * 1.4, 2.6, 1.75), .3, .25, (0, 0, 1), trim)
    for i, (x, l) in enumerate(((2.45, 2.5), (.85, 2.85), (-.8, 2.7), (-2.35, 2.15))):
        a = math.radians(8 + 84 * curl)
        side = -x * .035 * spread * (1 - curl)
        p = V((x, 6.2 - .09 * x * x * curl * .6, .15 - .4 * curl + .05 * x * x * curl))
        for j, (k, w, turn) in enumerate(((1.0, 1.5, 1.0), (.78, 1.36, 1.12), (.6, 1.18, .92))):
            if j:
                a += math.radians(4 + 88 * curl) * turn
            d = unit(V((-side * (1 + j * .3) * 2.2, math.cos(a), -math.sin(a))))
            q = p + d * l * k
            n = V((0, -math.sin(a), -math.cos(a)))
            m.slab(f'{name}_f{i}{j}', q, p, w, w * .96, n, skin, ext=.22)
            if j == 2 and nails:
                m.panel(f'{name}_n{i}', q - n * w * .5 - d * .3, d, -n, w * .66, 1.0, nails)
            p = q
    t = curl if thumb is None else thumb
    p, a = V((3.0, 2.4, -.5)), math.radians(38 - 30 * t)
    for j, (l, w) in enumerate(((3.0, 1.95), (2.2, 1.6))):
        out = a - j * math.radians(20 + 46 * t)
        d = unit(V((math.sin(out), math.cos(out) * (1 - .25 * t), -.25 - .75 * t - .3 * j * t)))
        q = p + d * l
        m.slab(f'{name}_t{j}', q, p, w, w, (0, 0, -1), skin, ext=.25)
        p = q
    if ring:
        q = V((-.8, 7.4 - 1.0 * curl, -.0 - 1.9 * curl))
        m.slab(name + '_ring', q + (0, .4, 0), q - (0, .4, 0), 1.95, 1.95, (0, 0, -1), 'gold')
        m.panel(name + '_stone', q + V((0, .3 * curl, 1.0 - .2 * curl)), (0, 1, 0), (0, .9 * curl, 1), 1.0, 1.1, 'rose_deep', None, .5, 'rose_deep')


def _hands(name, says, **looks):
    def made():
        def build(m, f):
            hand(m, curl=(0, .34, .68, 1.0)[f], spread=1.6, **looks)
        return frames(says + ', 20 high, its palm to the front, fingers up, from its wrist (the pivot 8,0,8). 0 flat .. 3 clenched. .frames(4).smooth()', 4, build)
    named(name, made)


_hands('hand', 'a black glove')
_hands('hand_pale', 'a glove of eggshell linen, for steady work', skin='linen', cuff='eggshell', trim='thread_light', ring=False)


@model
def fist():
    m = Thing('a clenched black glove with a ring, knuckles up, 14 high. Pivot 8,8,8 = between its knuckles')
    with m.turned(place((0, 1.2, 1.4))):
        hand(m, curl=1.0)
    return m


@model
def grip():
    m = Thing('a black glove that has somebody by the collar: the fist, and the cloth bunched in it. Its knuckles to the back. Pivot 8,4,8')
    with m.turned(place((0, 0, 0))):
        hand(m, curl=.92, thumb=1.0)
    rnd = np.random.RandomState(3)
    for i in range(9):                                                                          # folds that run out of the fist
        a = math.radians(-78 + i * 19.5)
        tip = V((math.sin(a) * 6.6, 4.6 + math.cos(a) * (3.6 + rnd.rand()), -3.4 - 1.6 * rnd.rand()))
        m.leaf(f'fold{i}', (math.sin(a) * 1.2, 4.4 + math.cos(a) * .8, -2.6), tip, 3.0, (math.sin(a) * .3, .2, -1), 'cloth_black' if i % 2 else 'cloth_red', bend=.8, fold=30, parts=2)
    return m


# ------------------------------------------------------------------ the shadow

@model
def villain():
    def build(m, f):
        t = (0, .4, .8, 1.0)[f]
        e, rows, cols = .055 + .1 * t, 7, 14
        claw = lambda s: V((s * (5.0 + 12.5 * t), 25 + 13 * t, -5.5 - 1.5 * t))
        grid = []
        for r in range(rows):
            q = r / (rows - 1)
            line = []
            for c in range(cols):
                k = c / (cols - 1)
                a = TAU * (e + (1 - 2 * e) * k)
                swing = 1 + .12 * math.sin(k * 17) * q
                p = V((-math.sin(a) * (4.4 + 4.6 * q) * swing, 34 - 33 * q, -math.cos(a) * (2.7 + 4.4 * q) * swing))
                w = max(0, 1 - min(k, 1 - k) / .34) ** 1.4 * t
                s = -1 if k < .5 else 1
                p = p * (1 - w) + (claw(s) + (s * -2.5 * q, -27 * q, 3 * q)) * w                      # its edges hang from its hands
                line.append(p)
            grid.append(line)
        m.flap('cloak', grid, '@shade_cloth', back=lambda r, c: 'cloth_red' if r < rows - 2 else None)
        lathe(m, 'body', [(2.8, 34.5), (3.3, 30), (2.6, 23), (4.2, 12), (6.2, 0)], '@shade_cloth', 10, squash=.8)
        for s in (-1, 1):
            m.flap(f'collar{s}', [[V((s * 1.0, 40.6, -3.7)), V((s * 4.5, 41.6, -2.2)), V((s * 4.6, 40.4, 2.4))], [V((s * .6, 33.6, -3.0)), V((s * 3.4, 33.8, -1.8)), V((s * 3.6, 33.8, 2.0))]], 'shadow_edge', back='cloth_red', flip=s > 0)
            h = claw(s)
            arm = through([(s * 3.8, 32.6, 0), (s * (5.5 + 5 * t), 28 + 1.5 * t, -2), h], 4)
            m.tube(f'arm{s}', arm, lambda q: 1.9 - .8 * q, 'shadow', 6)
            for i in range(5):                                                                  # fingers like twigs
                a = (i - 2) * .34 * (.4 + .6 * t)
                d = unit(V((s * (.25 + math.sin(a)), math.cos(a) * (.4 + .6 * t) - .5 * (1 - t), -.5 - .5 * (1 - t))))
                j = h + d * (3.4 + .5 * (i % 2))
                m.slab(f'fing{s}{i}', j, h, .8, .7, (0, 0, -1), 'shadow')
                m.slab(f'tip{s}{i}', j + unit(d + (0, -.3, -.75)) * 3.2, j, .5, .42, (0, 0, -1), 'shadow_edge')
        ball(m, 'head', (0, 37.4, -.2), 3.1, 'pitch', 10, 6, tall=1.2)
        lathe(m, 'brim', [(5.3, 41.4), (5.6, 40.9), (3.0, 40.6)], 'shadow_edge', 12)
        lid(m, 'brim_top', (0, 41.4, 0), 4.8, 'shadow', segs=12)
        lathe(m, 'hat', [(3.5, 49.8), (3.1, 46), (3.25, 41.2)], 'shadow', 10)
        lathe(m, 'band', [(3.32, 43.2), (3.36, 41.6)], 'cloth_red', 10)
        lid(m, 'crown', (0, 49.8, 0), 3.15, 'shadow_edge', segs=10)
        for s in (-1, 1):
            u0, u1 = (0, 1) if s < 0 else (1, 0)                                                 # the inner corner of the picture is at its right
            m.panel(f'eye{s}', (s * 1.7, 38.2, -3.75), unit((-s * .22, 1, 0)), (s * .2, 0, -1), 4.2, 2.2 * (.35 + .65 * t), ('@stare', u0, 0, u1, 1))
    return frames('the shadow of a villain, 50 high, 40 wide: a tall hat, a cloak with a red lining, claws; its front to the north. 0 wrapped up .. 3 its claws spread. '
                  '.frames(4).smooth().unshaded().seeThrough()', 4, build)


@model
def long_shadow_():
    m = Thing('a long shadow on the ground, 16 long and wide, its feet at the pivot, falling to the front. .unshaded().seeThrough(). Pivot 8,0,8')
    n = 4
    for i in range(n):
        m.panel(f's{i}', (0, .1, -8 * (2 * i + 1) / n), (0, 0, -1), (0, 1, 0), 16, 16 / n, ('@long_shadow', 0, 1 - (i + 1) / n, 1, 1 - i / n))
    return m


@model
def cowed_eyes():
    def build(m, f):
        t = (.05, .6, 1.0)[f]
        m.stand('gloom', '@gloom', (0, 8.4, .8), 30, 16)
        for s in (-1, 1):
            u0, u1 = (0, 1) if s < 0 else (1, 0)
            back = ('@stare', u1, 0, u0, 1)
            m.panel(f'eye{s}', (s * 6.0, 8, -.4), unit((-s * .16, 1, 0)), (s * .06, -.05, -1), 9.6, 4.8 * t, ('@stare', u0, 0, u1, 1), back)
            for i in range(3):                                                                  # the brow is a stroke of shadow
                m.slab(f'brow{s}{i}', (s * (1.2 + i * 3.1), 7.9 + i * 1.15 + .7 * t, -.7), (s * (4.6 + i * 3.1), 9.2 + i * .95 + .7 * t, -.6), 1.5 - .3 * i, .5, (0, 0, -1), 'shadow_edge', ext=.2)
    return frames('two eyes that do not let go of you, 22 wide, looking to the front. 0 shut .. 2 wide open. .frames(3).smooth().unshaded().seeThrough(). Pivot 8,8,8', 3, build)


# ------------------------------------------------------------------ a purse, a coat

@model
def purse():
    m = Thing('a fat leather purse, 12 high, its mouth up and open, its string undone. Pivot 8,8,8')
    rows = [(3.0, 14.2), (1.9, 12.4), (3.6, 10.4), (4.9, 7.6), (4.7, 4.8), (3.1, 3.0), (1.0, 2.5)]
    lathe(m, 'bag', rows, 'leather', 10, dent=lambda r, s: 1 + (.12 if r == 0 else .05) * math.sin(s * 2.6 + r))
    m.skin('mouth', [[V((r * math.sin(TAU * s / 10), y, -r * math.cos(TAU * s / 10))) for s in range(10)] for r, y in ((2.95, 14.1), (1.75, 12.4))], 'pitch')
    lid(m, 'dark', (0, 12.9, 0), 2.1, 'pitch', segs=10)
    ring = [(2.15 * math.sin(a), 12.4, -2.15 * math.cos(a)) for a in np.linspace(0, TAU, 11)]
    m.tube('string', ring, .34, 'thread', 4, ends=False)
    m.tube('end_a', through([(.6, 12.4, -2.1), (2.0, 11.2, -3.4), (2.4, 8.6, -5.0), (1.6, 6.8, -5.3)], 4), .26, 'thread', 4)
    m.tube('end_b', through([(-.6, 12.4, -2.1), (-1.6, 11.8, -3.6), (-3.0, 9.8, -4.6)], 3), .26, 'thread', 4)
    ball(m, 'bead', (1.6, 6.4, -5.3), .55, 'gold', 6, 3)
    m.panel('patch', (0, 7.0, -4.95), (0, 1, -.05), (0, .1, -1), 3.4, 3.4, '@coin')
    return m


@model
def coin_():
    m = Thing('a gold coin standing on its edge, 5 wide, its face to the front. Pivot 8,8,8')
    with m.turned(place((0, 8, 0), x=-90)):
        lathe(m, 'rim', [(2.5, .4), (2.5, -.4)], 'gold', 10)
        m.panel('face', (0, .42, 0), (0, 0, 1), (0, 1, 0), 5.1, 5.1, '@coin')
        m.panel('tail', (0, -.42, 0), (0, 0, 1), (0, -1, 0), 5.1, 5.1, '@coin')
    return m


@model
def coat():
    rnd = np.random.RandomState(8).rand(200, 3)

    def build(m, f):
        t = (0, .3, .7, 1.0)[f]

        def falls(p, i=0):
            """As it stands .. as it lies there."""
            x, y, z = p
            low = 1 - .9 * t * (1 if y > 3 else .5)
            j = rnd[i % 200] - .5
            return V((x * (1 + .55 * t) + j[0] * 4 * t, y * low + max(0, y - 4) * 0 + j[1] * 1.6 * t, z * (1 + .8 * t) + j[2] * 4 * t - y * .09 * t))
        rows = ((4.1, 28.6), (4.8, 26.4), (4.3, 21), (3.9, 17), (4.9, 11), (5.9, 5.2), (6.3, 1.0))
        e = .035
        grid = [[falls((-math.sin(TAU * (e + (1 - 2 * e) * c / 12)) * r, y, -math.cos(TAU * (e + (1 - 2 * e) * c / 12)) * r * .68), i * 13 + c) for c in range(13)] for i, (r, y) in enumerate(rows)]
        m.flap('coat', grid, 'cloth_black', back='cloth_red')
        for s in (-1, 1):
            m.tube(f'sleeve{s}', [falls((s * x, y, z), 100 + i + (s > 0) * 7) for i, (x, y, z) in enumerate(((4.3, 27, 0), (6.4, 24, .2), (7.2, 18.6, -.4), (7.5, 14, -1.6)))], lambda q: 1.95 - .25 * q, 'cloth_black', 7, up=(0, 0, 1), ends=False)
            m.flap(f'lapel{s}', [[falls((s * .8, 29.6, -3.4), 120), falls((s * 3.6, 30.4, -1.8), 121), falls((s * 3.9, 30.0, 1.6), 122)], [falls((s * .9, 24, -3.5), 123), falls((s * 2.9, 26.2, -3.4), 124), falls((s * 4.1, 27.8, 1.2), 125)]], 'cloth_red', back='cloth_black', flip=s > 0)
        for i in range(4):
            c = falls((.9, 22 - i * 4, -3.2 - .3 * i), 130 + i)
            m.panel(f'button{i}', c + (0, 0, -.5), (0, 1, 0), (0, .2 + t, -1), .95, .95, 'gold', None, .4, 'brass')
        y = 33.6 - 29 * t                                                                       # the hat comes down last
        with m.turned(place((3.5 * t, y, -2 * t), x=-22 * t, z=16 * t)):
            lathe(m, 'brim', [(5.6, .5), (5.9, 0), (3.0, -.2)], 'leather_black', 12)
            lid(m, 'brim_top', (0, .5, 0), 5.05, 'cloth_black', segs=12)
            lathe(m, 'hat', [(3.5, 8.0), (3.1, 4), (3.2, .2)], 'cloth_black', 10)
            lathe(m, 'band', [(3.3, 1.9), (3.34, .5)], 'cloth_red', 10)
            lid(m, 'crown', (0, 8.0, 0), 3.15, 'leather_black', segs=10)
            lid(m, 'hollow', (0, -.1, 0), 3.1, 'pitch', (0, -1, 0), 10)
    return frames('an empty coat with its hat over it, 42 high, its front to the north. 0 as if somebody stood in it .. 3 a heap. .frames(4).smooth()', 4, build)


@model
def coat_tail():
    def build(m, f):
        q = f * TAU / 3
        grid = [[V(((c / 4 - .5) * (7 + 7 * r / 6), 14 - 13.5 * r / 6 + 2.2 * (r / 6) ** 2, 1.5 + 11 * (r / 6) ** 1.5 + 1.7 * math.sin(r * 1.3 - q + c * .9) * r / 6)) for c in range(4, -1, -1)] for r in range(7)]
        m.flap('tail', grid, 'cloth_black', back='cloth_red')
        for s in (-1, 1):
            for r in range(6):
                k = 0 if s > 0 else 4
                m.slab(f'hem{s}{r}', grid[r][k], grid[r + 1][k], .5, .5, (0, .3, 1), 'thread_dark')
    return frames('a coat-tail that whips to the back, 14 wide, hanging from the pivot height 8,14,8. 0 .. 2, over and over. .frames(3).smooth()', 3, build)


@model
def blow_():
    m = Thing('the star of a blow, 1 block, standing. White: tint it. .unshaded().seeThrough(). Pivot 8,8,8')
    m.stand('star', '@blow', (0, 8, 0), 16, 16)
    return m


@model
def cracks():
    m = Thing('cracks in the ground, 16 wide, flat. .seeThrough(). Pivot 8,0,8')
    m.panel('cracks', (0, .1, 0), (0, 0, -1), (0, 1, 0), 16, 16, '@fist_print')
    return m
