"""Sealed Letter and Borrowed Thought (EverlastingFxLetters): the sheet that folds up, the envelope with wings of pages, ten seals, what each of
the ten Great Old Ones sends, and the sigil that burns behind a head. 16 units = 1 block; what stands round a body is made for a player (29
units high, 10 broad) and stretched in Java. Frames are for .smooth() unless it says otherwise.
"""
import math

import numpy as np

import textures_highest  # noqa: F401
from creatures import frames
from highest import model, named
from kit import PLATES, Thing, art, ball, facing, lathe, lid, place, puff, unit
from models import _rig, tube
from textures_highest import OLD

V = np.array
TAU = math.tau


# ------------------------------------------------------------------ a picture made solid

def coin(m, name, pic, c, w, thick, cells=32, cut=.3, inset=0.0, side=None):
    """A picture standing in the front plane, its left at +X, made solid: every cell of a coarse grid that has something in it, merged into
    as few boxes as it takes. The picture itself keeps all its pixels. side: a material for what shows between front and back."""
    img = np.asarray(PLATES[pic[1:]]())[..., 3] / 255
    n = img.shape[1]
    k = n // cells
    rows = img.shape[0] // k
    a = img[:rows * k, :cells * k].reshape(rows, k, cells, k).max((1, 3)) > cut
    size = w / cells
    x0, y1 = c[0] + w / 2, c[1] + rows * size / 2
    free, count = a.copy(), 0
    for r in range(rows):
        for q in range(cells):
            if not free[r, q]:
                continue
            q1 = q
            while q1 < cells and free[r, q1]:
                q1 += 1
            r1 = r + 1
            while r1 < rows and free[r1, q:q1].all():
                r1 += 1
            free[r:r1, q:q1] = False
            part = (pic, q / cells, r / rows, q1 / cells, r1 / rows)
            faces = {'north': part, 'south': (pic, part[3], part[2], part[1], part[4])}
            skip = [s for s, hidden in (('east', q > 0 and a[r:r1, q - 1].all()), ('west', q1 < cells and a[r:r1, q1].all()), ('up', r > 0 and a[r - 1, q:q1].all()), ('down', r1 < rows and a[r1, q:q1].all())) if hidden or side is None]
            m.brick(f'{name}_{count}', (x0 - q1 * size, y1 - r1 * size, c[2] - thick / 2), (x0 - q * size, y1 - r * size, c[2] + thick / 2), side or pic, faces, skip)
            count += 1


# ------------------------------------------------------------------ folding, flying, opening

@model
def letter_fold():
    """A sheet of 3 x 3 fields, folded along its lines: up from below, down from above, in from both sides. Four steps to a fold."""
    w, h = 22 / 3, 10.0

    def build(m, f):
        fold = [max(0.0, min(1.0, (f - 4 * i) / 4)) * 178 for i in range(4)]               # below, above, left, right
        for col in (-1, 0, 1):
            with m.turned(place((0, 15, 0))):
                side = place()
                if col:                                                                     # the outer columns turn round the line beside the middle one
                    a = fold[2 if col < 0 else 3]
                    side = place((col * w / 2, 0, 0)) @ place((0, 0, -.5 if col > 0 else -.25), y=col * a) @ place((col * w / 2, 0, 0))
                with m.turned(side):
                    for row in (1, 0, -1):
                        cell = place()
                        if row:
                            a = fold[0 if row < 0 else 1]
                            cell = place((0, row * h / 2, 0)) @ place((0, 0, -.12 if row > 0 else -.06), x=-row * a) @ place((0, row * h / 2, 0))
                        with m.turned(cell):
                            u, v = (1 - col) / 3, (1 - row) / 3
                            m.panel(f'c{col}{row}', (0, 0, 0), (0, 1, 0), (0, 0, -1), w * 1.005, h * 1.005, ('@sheet_person', u, v, u + 1 / 3, v + 1 / 3), 'paper', .12, 'paper_edge')
    return frames('the page they turn into, 22 x 30 units, that folds itself up until a packet of 7 x 10 is left. Frames 0 to 16, four to a fold. .frames(17).smooth()', 17, build)


def envelope(m, front='@envelope_front', back='@envelope_back', thick=1.1):
    """16 x 11, standing in the front plane round (0, 0, 0): its seal to the front."""
    m.panel('letter', (0, 0, 0), (0, 1, 0), (0, 0, -1), 16, 11, back, front, thick, 'paper_edge')


@model
def letter_winged():
    """It flies to the front, its seal up and to the back, so that whoever is left behind sees who writes."""
    def build(m, f):
        lift = (58, 12, -34, -6)[f]
        with m.turned(place((0, 0, 0), x=62)):                                              # the seal's side looks up and a little back
            with m.turned(place(y=180)):
                envelope(m)
        for s in (-1, 1):
            root = V((s * 7.4, .3, 1.0))
            for k in range(6):                                                              # pages for feathers, the longest in front
                back = 2 + k * 17
                long = 19.5 - k * 2.0
                a, b = math.radians(lift - k * 3), math.radians(back)
                out = V((s * math.cos(a) * math.cos(b), math.sin(a) * math.cos(b), math.sin(b)))
                up = unit(np.cross(np.cross(out, (0, 1, 0)), out))
                m.blade(f'wing{s}{k}', root + (0, -.12 * k, .55 * k), root + out * long, 6.6 - .4 * k, up, '@page_feather', bend=1.2 + 1.4 * math.sin(math.radians(lift)), parts=3)
            tube(m, f'root{s}', (s * 6.6, .3, .2), (s * 8.4, .3, 3.4), [1.0, 1.0, .8], 'paper', 6)
        for k, (x, long) in enumerate(((-3.6, 15), (0, 20), (3.6, 14))):                    # ribbons behind it
            p = V((x, -2.0, 4.4))
            wave = math.sin(f * TAU / 4 + k * 2)
            m.blade(f'tail{k}', p, p + (1.6 * wave * (1 if k else -1), -1.5 + 1.6 * wave, long), 3.4, (0, 1, 0), '@streamer', bend=1.3 * wave, parts=4)
    return frames('an envelope on wings of pages, flying to the front (north): 16 units wide, 54 with its wings. 0 wings up, 1 level, 2 down, 3 on their way up; 4 = 0. The seal belongs at its middle, turned as in letter_winged_seal. .frames(5).smooth(). Pivot 8,0,8', 5, lambda m, f: build(m, f % 4))


def wax_disc(m, id_, apart=0.0, r=3.4, thick=1.3, cells=4):
    """Round (0, 0, 0), its face to the front. apart: broken into its fields, and how far they have flown."""
    pic, rnd = '@seal_' + id_, np.random.RandomState(7)
    for i in range(cells):
        for j in range(cells):
            x, y = (i + .5) / cells * 2 - 1, (j + .5) / cells * 2 - 1
            far = 1 + apart * (1.6 + rnd.rand() * 1.4)
            turn_ = apart * V((rnd.rand() - .5, rnd.rand() - .5, rnd.rand() - .5)) * 220
            at = V((x * r * far, y * r * far - apart * apart * 2.6 * rnd.rand(), -apart * (4 + 7 * rnd.rand())))
            u, v = (cells - 1 - i) / cells, (cells - 1 - j) / cells
            part = (pic, u, v, u + 1 / cells, v + 1 / cells)
            border = max(abs(x), abs(y)) > .5
            with m.turned(place(at, *turn_)):
                s = r / cells * (1.004 if apart else 1.01)
                m.brick(f'w{i}{j}', (-s, -s, -thick / 2), (s, s, thick / 2), 'rim_' + id_, {'north': part, 'south': (pic, part[3], part[2], part[1], part[4])}, ('east', 'west', 'up', 'down') if border else ())
    for k in range(12):                                                                     # its rim
        a, b = TAU * k / 12, TAU * (k + 1) / 12
        far = 1 + apart * (1.8 + rnd.rand() * 1.4)
        p, q = (V((math.cos(c) * r * .9, math.sin(c) * r * .9, 0)) for c in (a, b))
        with m.turned(place((p + q) / 2 * far + (0, -apart * apart * 2.4 * rnd.rand(), -apart * 9 * rnd.rand()), z=apart * 300 * (rnd.rand() - .5))):
            m.slab(f'rim{k}', (p - q) / 2, (q - p) / 2, .5, thick * .92, (0, 0, -1), 'rim_' + id_, ext=.1)


def _seals():
    for id_ in OLD:
        def whole(id_=id_):
            return frames(f'the seal of {id_}, 7 units wide, its face to the front. 0 whole, 1 cracked, 2 in pieces. .frames(3).smooth(). Pivot 8,0,8 = its middle', 3, lambda m, f: wax_disc(m, id_, (0, .07, 1)[f]))
        named('seal_' + id_, whole)

        def on_letter(id_=id_):
            m = Thing(f'the seal of {id_} where it sits on letter_winged: put it in the same place, turned the same way. Pivot 8,0,8')
            with m.turned(place(x=62)), m.turned(place(y=180)), m.turned(place((0, -.4, -1.0))):
                wax_disc(m, id_, r=3.7)
            return m
        named('letter_seal_' + id_, on_letter)

        def halo(id_=id_):
            m = Thing(f'the sigil of {id_}, burning: 26 units wide, open round a head, its face to the front and the back. Pivot 8,8,8 = its middle')
            with m.turned(place((0, 8, 0))):
                coin(m, 'sign', '@halo_' + id_, (0, 0, 0), 26, 1.1, side='rim_' + id_)
                n = 28
                pts = [(13.1 * math.cos(TAU * k / n), 13.1 * math.sin(TAU * k / n), 0) for k in range(n + 1)]
                m.arch('ring', pts, 1.3, 2.0, 'rim_' + id_)
                for k in range(8):                                                          # eight studs, like the hours
                    a = TAU * (k + .5) / 8
                    with m.turned(place((13.1 * math.cos(a), 13.1 * math.sin(a), 0), z=math.degrees(a) + 45)):
                        m.brick(f'stud{k}', (-1.1, -1.1, -1.5), (1.1, 1.1, 1.5), 'rim_' + id_)
            return m
        named('halo_' + id_, halo)


_seals()


@model
def halo_fire():
    m = Thing('sixteen tongues of white fire round a circle 26 units wide, standing: tint it. Unshaded, see-through. Pivot 8,8,8')
    with m.turned(place((0, 8, 0))):
        for k in range(16):
            a = TAU * k / 16
            big_ = 9.6 if k % 2 == 0 else 6.6
            out = V((math.cos(a), math.sin(a), 0))
            m.panel(f'fire{k}', out * (12.6 + big_ / 2), out, (0, 0, -1), big_ * .62, big_, '@halo_flame', ('@halo_flame', 1, 0, 0, 1))
    return m


@model
def letter_opens():
    """0 shut; 1 to 3 the flap swings up; 4 the page climbs out; 5 all of it is out."""
    def build(m, f):
        turn_ = (0, 60, 120, 176, 184, 184)[f]
        hinge = (-.7, -.7, -.3, .5, .6, .6)[f]                                              # open, it lies behind the page, not before it
        up = (0, 0, 0, .06, .62, 1)[f]
        shut = f == 0
        m.panel('page', (0, 1.0 + 11.5 * up, .25), (0, 1, 0), (0, 0, -1), 15.2, 3 + 14 * max(.45, up), ('@letter_page', 0, 0, 1, max(.45, up)), ('@letter_page', 1, 0, 0, max(.45, up)), .15, 'paper_edge')
        m.panel('more', (0, .6, .4), (0, 1, 0), (0, 0, -1), 15.4, 9.4, 'paper', None)                  # another page under it: it is never empty
        m.panel('front', (0, 0, .75), (0, 1, 0), (0, 0, 1), 16, 11, '@envelope_front', '@envelope_open', .2, 'paper_edge')
        for s in (-1, 1):                                                                   # the pocket: two folds from the sides, one from below
            m.blade(f'fold{s}', (s * 8, 0, -.3), (0, -.6, -.55), 11, (0, 0, -1), ('@envelope_flap', 0, 0, 1, .97), parts=1)
        m.panel('pocket', (0, -2.6, -.55), (0, 1, 0), (0, 0, -1), 16, 5.8, ('@envelope_back', 0, .48, 1, 1), 'paper')
        with m.turned(place((0, 5.5, hinge), x=turn_)):
            m.panel('flap', (0, -3.4, 0), (0, 1, 0), (0, 0, -1), 16, 6.9, '@envelope_flap', ('@envelope_flap', 1, 0, 0, 1))
        del shut
    return frames('an envelope that opens, 16 x 11 units, its back to the front; the page in it climbs out. 0 shut to 5 all out. .frames(6).smooth(). Pivot 8,0,8 = its middle', 6, build)


# ------------------------------------------------------------------ 1 Circle of Inevitability

@model
def snake_ring():
    """Head and tail meet at the front."""
    m = Thing('a silver snake that bites its own tail, lying round a body: 34 units wide, gold marks of a clock on its inside. Pivot 8,8,8 = the middle of the ring')
    rig = _rig()
    with m.turned(place((0, 8, 0))):
        n, R = 34, 14.6
        spine = []
        for k in range(n + 1):
            t = k / n
            a = math.radians(-166 + 338 * t)                                                # from the neck round to the tail's tip
            r = float(np.interp(t, (0, .06, .3, .75, 1), (2.0, 2.5, 2.9, 2.0, .55)))
            spine.append((V((R * math.sin(a), .5 * math.sin(a * 2), R * math.cos(a))), r, r * .86))
        rig.swept(m, 'body', spine, lambda r, c: ('@snake_scales', c / 9 * .999, (r % 4) / 4, (c + 1) / 9 * .999, (r % 4 + 1) / 4), 9)
        head = place((-2.4, .5, -R + .1), y=90, size=1.3)                                   # looks to +X, to where the tail comes
        with m.turned(head):
            rows = [((0, .2, 4.4), 2.1, 1.7), ((0, .4, 2.4), 3.1, 2.0), ((0, .3, .2), 3.3, 1.9), ((0, 0, -2.4), 2.3, 1.4), ((0, -.2, -4.2), 1.2, .8)]
            rig.swept(m, 'skull', rows[::-1], ('silver'), 9)
            m.panel('snout', (0, -.2, -4.5), (0, 1, 0), (0, 0, -1), 1.8, 1.2, 'silver')
            m.panel('jaw', (0, -1.5, -1.4), (0, .16, -1), (0, 1, .1), 3.2, 6.0, 'gum', 'silver_deep', .7, 'silver_deep')
            for s in (-1, 1):
                ball(m, f'eye{s}', (s * 2.1, 1.3, -1.5), .72, 'red', 6, 3)
                m.panel(f'slit{s}', (s * 2.75, 1.45, -1.7), (0, 1, 0), (s, .3, -.4), .24, 1.0, 'ink')
                m.blade(f'fang{s}', (s * 1.0, -.5, -3.3), (s * .9, -2.4, -3.0), .6, (0, 0, -1), 'ivory', parts=1, thick=.4, edge='ivory')
                m.blade(f'brow{s}', (s * 1.6, 2.0, -2.6), (s * 3.2, 1.9, 1.6), 1.0, (0, 1, 0), 'silver_deep', parts=1, thick=.5, edge='silver_deep')
        for k in range(12):
            a = TAU * k / 12
            with m.turned(place((0, 0, 0), y=-math.degrees(a))):
                long = 2.6 if k % 3 == 0 else 1.5
                m.brick(f'hour{k}', (-.35 if k % 3 else -.6, -.35, -11.2), (.35 if k % 3 else .6, .35, -11.2 + long), 'gold')
    return m


@model
def time_hands():
    m = Thing('two hands of a clock, gold, lying, 13 and 9 units long. Pivot 8,8,8 = what they turn round')
    with m.turned(place((0, 8, 0))):
        ball(m, 'hub', (0, 0, 0), 1.1, 'gold', 8, 3)
        for name, a, long, w in (('long', 0, 12.4, 1.0), ('short', 118, 8.0, 1.4)):
            with m.turned(place(y=a)):
                m.slab(name, (0, 0, -long * .7), (0, 0, 2.6), w * .6, .5, (0, 1, 0), 'gold')
                m.blade(name + '_tip', (0, 0, -long * .62), (0, 0, -long), w * 2.0, (0, 1, 0), 'gold', parts=2, thick=.45, edge='gold_deep')
                pts = [(math.cos(q) * w * 1.1, 0, -long * .55 + math.sin(q) * w * 1.1) for q in np.linspace(0, TAU, 9)]
                m.arch(name + '_eye', pts, .5, .5, 'gold', (0, 1, 0))
    return m


# ------------------------------------------------------------------ 2 Mother Goddess of Depravity

@model
def bud_born():
    """0 a small shut bud; 1 swollen; 2 open, somebody curled up in it; 3 somebody has stood up in it."""
    def build(m, f):
        swell, open_, rise = (.4, 1.15, 1.0, .9)[f], (0, .04, .78, 1.0)[f], (0, .25, .5, 1)[f]
        r, h = 6.2 * swell, 15 * swell
        for k in range(5):                                                                  # roots that hold on
            a = TAU * k / 5 + .3
            out = V((math.sin(a), 0, -math.cos(a)))
            pts = [V((0, .6, 0)), out * (3 + 3 * swell) + (0, 1.4, 0), out * (6 + 5 * swell) + (0, .1, 0), out * (7.4 + 7 * swell) + (math.cos(a) * 2, .3, math.sin(a) * 2)]
            m.thread(f'root{k}', art.smooth(pts, 2), lambda t: 1.3 - .9 * t, 'stem')
        lathe(m, 'cup', [(r * .62, h * .24), (r * .78, h * .12), (r * .42, 0)], 'stem', 8)
        for k in range(8):                                                                  # its shell: eight petals that lean out
            inner = k % 2
            a = TAU * k / 8
            lean = open_ * (78 if not inner else 52)
            with m.turned(place((0, h * .1, 0), y=-math.degrees(a)) @ place((0, 0, -r * .3), x=-lean * 1.0)):
                bend = r * .62 * (1 - .55 * open_)
                m.blade(f'petal{k}', (0, 0, 0), (0, h * (.98 if inner else 1.06), r * .3 * (1 - open_)), r * (1.0 if inner else 1.15), (0, 0, -1), '@bud_petal', bend=bend, parts=4)
                m.blade(f'skin{k}', (0, 0, -.3), (0, h * (.94 if inner else 1.02), r * .3 * (1 - open_) - .3), r * (.96 if inner else 1.1), (0, 0, -1), '@bud_petal', bend=bend, parts=4, back=False)
        y = h * .16
        curl = 1 - rise
        with m.turned(place((0, y, 0))):                                                    # the one in it: pale, too many arms, no face
            s = (.04, .3, .85, 1)[f]
            spine = [((0, (1.2 + 13.4 * rise) * s, (-3.6 * curl) * s), 1.5 * s, 1.4 * s), ((0, (2.6 + 9.4 * rise) * s, (-.8 * curl) * s), 2.4 * s, 1.9 * s), ((0, (2.4 + 5.0 * rise) * s, (1.4 * curl) * s), 2.0 * s, 1.7 * s), ((0, .9 * s, .8 * s), 1.8 * s, 1.8 * s)]
            _rig().swept(m, 'back', spine, 'newborn', 8)
            ball(m, 'head', V((0, 1.6 + 16.2 * rise, -5.2 * curl - .8)) * s, 2.7 * s, 'newborn', 9, 5, tall=1.12)
            m.panel('mouth', V((0, 1.0 + 16.0 * rise, -5.2 * curl - 3.55)) * s, (0, 1, 0), (0, 0, -1), .5 * s, 1.5 * s, 'black')
            for q in (-1, 1):
                for k in range(3):
                    root = V((q * 1.9, 2.4 + (9.0 - k * 2.0) * rise, -.6)) * s
                    out = V((q * (3.6 + 2.2 * rise), (1.0 - k * 1.3) * (.4 + 2.2 * rise), -2.6 - k * .4)) * s
                    tip = V((q * (1.6 + 6.6 * rise), (-1.6 + (4.4 - k * 3.4) * rise), -4.4 + 1.6 * rise)) * s
                    m.thread(f'arm{q}{k}', [root, root + out * .8, root + tip], lambda t: (1.1 - .5 * t) * s, 'newborn')
    return frames('something is born: a red bud, 15 units high when it is ripe, that opens; a pale one with six arms gets up in it. 0 to 3. .frames(4).smooth()', 4, build)


# ------------------------------------------------------------------ 3 Mother Tree of Desire

def heart_outline(n, k):
    """Points of a heart round its middle, k = half its width. Runs to the right as seen from the front, from the notch on."""
    out = []
    for i in range(n):
        t = TAU * i / n
        x, y = 16 * math.sin(t) ** 3, 13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t)
        out.append((-x / 16 * k, (y + 2.5) / 16 * k))
    return out


def heart(m, name, c, k, deep, look, n=20, rows=6, squeeze=1.0):
    """A full, round heart: half its width k, half its depth 'deep'."""
    line = heart_outline(n, k)
    grid = []
    for r in range(rows + 1):
        q = math.pi * (.09 + .82 * r / rows)
        s = math.sin(q) ** .62
        grid.append([V((c[0] + x * s * squeeze, c[1] + y * s, c[2] - deep * math.cos(q))) for x, y in line])
    m.skin(name, grid, look, lap=1.08, lap_h=1.12, flip=True)
    for s, z in ((-1, 'front'), (1, 'back')):
        part = (look, .7, .02, .95, .14) if look.startswith('@') else look
        m.panel(f'{name}_{z}', (c[0], c[1] + k * .12, c[2] + s * deep * math.cos(math.pi * .09)), (0, 1, 0), (0, 0, s), k * .9, k * .8, part)
        m.panel(f'{name}_{z}2', (c[0], c[1] - k * .28, c[2] + s * (deep * math.cos(math.pi * .09) - .02)), (1, 1, 0), (0, 0, s), k * .5, k * .5, part)


@model
def heart_hook():
    m = Thing('a heart on a golden hook, 13 units wide, the line it hangs on going up out of sight: 60 units high. Pivot 8,8,8 = the middle of the heart')
    with m.turned(place((0, 8, 0))):
        heart(m, 'heart', (0, 0, 0), 6.8, 4.2, '@heart_skin')
        for s in (-1, 1):                                                                   # what it was torn from
            m.thread(f'vein{s}', [V((s * 1.6, 4.6, .6)), V((s * 2.6, 7.6, .8)), V((s * 4.4, 8.8, .2))], lambda t: 1.6 - .5 * t, 'heart_gloss')
        way = art.smooth([(0, 14.5, .2), (0, 8.6, .2), (0, 4.4, -1.6), (0, -.6, -5.6), (.3, -4.8, -5.6), (1.4, -6.4, -3.0), (2.2, -4.8, .6), (2.4, -2.0, 3.2), (2.5, .2, 5.4)], 3)
        m.arch('hook', way, 1.3, 1.3, 'gold')
        m.blade('barb', (2.4, -.6, 4.5), (2.4, -2.6, 6.8), 1.2, (1, 0, 0), 'gold', parts=1, thick=.7, edge='gold_deep')
        m.blade('point', (2.5, -.2, 5.0), (2.5, 2.4, 6.9), 1.5, (1, 0, 0), 'gold', parts=1, thick=.8, edge='gold_deep')
        pts = [(math.cos(a) * 1.6, 16 + math.sin(a) * 1.6, .2) for a in np.linspace(0, TAU, 9)]
        m.arch('eye', pts, .7, .7, 'gold')
        for k in range(5):                                                                  # the line, twisted
            m.slab(f'line{k}', (.4 * math.sin(k), 17.4 + k * 7, .2), (.4 * math.sin(k + 1), 24.4 + k * 7, .2), .45, .45, (0, 0, -1), 'lilac' if k % 2 else 'tin')
    return m


@model
def roots_pink():
    """Black roots with a rose shine that come out of the ground and hold ankles."""
    def build(m, f):
        t = (.05, .55, 1)[f]
        for k in range(6):
            a = TAU * k / 6 + .2
            pts = []
            for i in range(8):
                q = i / 7 * t
                r = 15 * (1 - q) ** 1.3 + 4.6
                b = a + 2.2 * q
                pts.append(V((r * math.sin(b), 1.0 + 4.0 * math.sin(math.pi * min(1, q * 1.7)) * (1 - q) + 9.5 * max(0, q - .4) + (.6 if k % 2 else 0), -r * math.cos(b))))
            m.thread(f'root{k}', pts, lambda s: 1.9 - 1.3 * s, 'violet' if k % 2 else 'tin_deep')
            m.panel(f'leaf{k}', pts[-1] + (0, .8, 0), (0, 1, 0), (math.sin(a), 0, -math.cos(a)), 2.6 * t + .02, 2.6 * t + .02, '@petal_tin', '@petal_tin')
    return frames('six roots that creep out of the ground and round a pair of legs, 40 units wide. 0 to 2. .frames(3).smooth()', 3, build)


# ------------------------------------------------------------------ 4 Uncertain Mist

@model
def nobody():
    """Which one it is: 0 stands, 1 reaches out, 2 has turned its head away. Each is a picture of its own."""
    def build(m, f):
        rows = [(1.0, 25.4), (4.6, 23.8), (4.9, 20), (4.0, 15.6), (4.6, 10), (5.4, 5), (6.6, .6)]
        lathe(m, 'coat', rows, '@fog_body', 12, back='@fog_body', squash=.62, dent=lambda i, s: 1 + .05 * i * math.sin(s * 2.6 + f))
        with m.turned(place((0, 25.0, -.2), y=(0, 14, 78)[f], x=(0, 10, -12)[f])):
            rows = [(.6, 8.4), (3.2, 7.4), (4.2, 5.2), (4.3, 3.0), (3.6, .8), (2.2, -.4)]
            grid = [[V((-r * math.sin(a), y, -r * .98 * math.cos(a))) for a in np.linspace(math.radians(46), TAU - math.radians(46), 11)] for r, y in rows]
            m.skin('hood', grid, '@fog_body', closed=False, back='@fog_body')
            for k in range(3):                                                              # there is nobody in there
                m.panel(f'hole{k}', (0, 4.0, -1.4 + k * 1.2), (0, 1, 0), (0, 0, -1), 5.6 - k * .6, 7.0 - k * .6, '@fog_hole')
        for s in (-1, 1):
            up = (0, 1, .35)[f] if s > 0 else (0, .55, 0)[f]
            p, q = V((s * 4.8, 22.4, 0)), V((s * (7.0 + up), 10.4 + 10 * up, -1.0 - 9.5 * up))
            tube(m, f'arm{s}', p, q, [1.7, 1.9, 2.4], '@fog_body', 8, ends=False)
    return frames('nobody: fog in the shape of an empty coat, 33 units high. Frame n is another one of them; NOT smooth. Unshaded, see-through', 3, build)


@model
def fog_ring():
    m = Thing('a bank of fog round a place, 46 units wide, 9 high. Unshaded, see-through. .spin(...) lets it drift. Pivot 8,0,8')
    rnd = np.random.RandomState(12)
    for k in range(18):
        a, r = TAU * k / 18 + rnd.rand() * .2, 11 + 9 * rnd.rand()
        s = 13 + rnd.rand() * 7
        q = rnd.rand() * TAU
        at = (r * math.sin(a), 3.4 + 3.4 * rnd.rand(), r * math.cos(a))
        m.panel(f'puff{k}', at, (math.sin(q) * .3, 1, 0), (math.sin(a) + (rnd.rand() - .5), .25, math.cos(a) + (rnd.rand() - .5)), s, s * .7, '@fog_puff', '@fog_puff')
    for k in range(5):
        a = TAU * k / 5
        m.panel(f'low{k}', (9 * math.sin(a), .6 + .3 * k, 9 * math.cos(a)), (math.sin(a * 2), 0, math.cos(a * 2)), (0, 1, 0), 26, 26, '@fog_puff', '@fog_puff')
    return m


# ------------------------------------------------------------------ 5 Primordial Hunger

@model
def maw_teeth():
    """A mouth without a face: it opens in the ground under somebody. 0 shut in the ground, 1 its teeth come out, 2 wide open, 3 closing, 4 shut."""
    def build(m, f):
        out, lean = (.05, .5, 1, 1, .94)[f], (30, 40, 24, -14, -37)[f]                       # degrees outward
        R = (9, 14, 16, 15, 13.4)[f]
        m.panel('throat', (0, .35, 0), (0, 0, -1), (0, 1, 0), R * 1.94, R * 1.94, '@throat')
        n = 20
        ring = lambda r, y: [V((r * math.sin(TAU * k / n) * (1 + .05 * math.sin(k * 2.1)), y + .5 * math.sin(k * 1.7), -r * math.cos(TAU * k / n) * (1 + .05 * math.sin(k * 2.1)))) for k in range(n + 1)]
        m.arch('lip', ring(R, 1.2), 3.6, 2.6, 'gum', (0, 1, 0))
        m.arch('lip_in', ring(R - 1.9, .9), 1.8, 1.8, 'red_dark', (0, 1, 0))
        for row, (count, long, r, w) in enumerate(((13, 27, R - .4, 5.0), (11, 15.5, R - 3.0, 3.6))):
            for k in range(count):
                a = TAU * (k + .5 * row) / count
                d = V((math.sin(a), 0, -math.cos(a)))
                h = long * out * (1 + .13 * math.sin(k * 2.4 + row))
                q = math.radians(lean + (8 if row else 0))
                root = d * r + (0, .4, 0)
                tip = root + (d * math.sin(q) + V((0, math.cos(q), 0))) * h
                mid_out = d * h * .17
                pts = [root, root * .66 + tip * .34 + mid_out * .9, root * .36 + tip * .64 + mid_out, root * .13 + tip * .87 + mid_out * .55, tip]
                for i in range(4):
                    wide = w * (.45 + .55 * out) * (1, .8, .52, .2)[i]
                    m.slab(f't{row}{k}_{i}', pts[i + 1], pts[i], wide, wide * .6, d, 'ivory', ext=.12)
    return frames('a mouth without a face, all teeth, that opens in the ground round somebody: 32 units wide, 27 high. 0 shut below, 1 coming, 2 wide open, 3 closing, 4 shut over them. .frames(5).smooth()', 5, build)


# ------------------------------------------------------------------ 6 Supernova Dominator

@model
def star_ball():
    m = Thing('a star, 1 block wide: white cells on orange. Unshaded. Pivot 8,8,8')
    ball(m, 'star', (0, 8, 0), 8, '@star_face', 12, 7)
    return m


@model
def star_disc():
    m = Thing('what falls into a star, on a spiral, 2 blocks wide, lying. Unshaded, see-through. Pivot 8,8,8')
    m.panel('swirl', (0, 8, 0), (0, 0, -1), (0, 1, 0), 32, 32, '@star_swirl', ('@star_swirl', 0, 1, 1, 0))
    m.panel('swirl2', (0, 8.4, 0), (1, 0, 0), (.12, 1, 0), 24, 24, '@star_swirl', ('@star_swirl', 0, 1, 1, 0))
    return m


@model
def star_spikes():
    """A star at the moment it goes off."""
    m = Thing('light that breaks out of a star on every side: 14 long needles and 18 short ones, 48 units from tip to tip. Unshaded. Pivot 8,8,8')
    n = 32
    with m.turned(place((0, 8, 0))):
        for k in range(n):
            y = 1 - 2 * (k + .5) / n
            a = k * 2.39996
            d = V((math.sqrt(1 - y * y) * math.cos(a), y, math.sqrt(1 - y * y) * math.sin(a)))
            long, w = (24, 2.8) if k % 5 in (0, 2) else (14, 2.2)
            side = unit(np.cross(d, (0.2, 1, .1)))
            for j, (t0, t1, k0) in enumerate(((.1, .45, 1), (.45, .75, .62), (.75, 1, .28))):
                m.slab(f'ray{k}_{j}', d * long * t1, d * long * t0, w * k0, w * k0, side, ('hot', 'larva_skin', 'larva_seam')[j] if k % 5 not in (0, 2) else ('hot', 'hot', 'larva_skin')[j])
        ball(m, 'core', (0, 0, 0), 5.2, 'hot', 10, 5)
    return m


@model
def star_shards():
    m = Thing('what is left of its shell: 28 violet and gold pieces on a ring 40 units wide, a little out of the plane. Pivot 8,8,8')
    rnd = np.random.RandomState(9)
    with m.turned(place((0, 8, 0))):
        for k in range(28):
            a, r = TAU * k / 28, 15 + 5 * rnd.rand()
            with m.turned(place((r * math.sin(a), (rnd.rand() - .5) * 7, r * math.cos(a)), x=rnd.rand() * 90, y=math.degrees(a), z=rnd.rand() * 90)):
                s = .5 + rnd.rand() * .7
                m.brick(f'piece{k}', (-s, -s * .5, -s * .8), (s, s * .5, s * .8), 'hot_violet' if k % 2 else 'larva_skin')
    return m


# ------------------------------------------------------------------ 7 Monarch of Decay

@model
def hand_rot():
    """A left hand, huge, that comes out of the ground behind somebody, its palm to the front. 0 spread, 1 closing, 2 it holds, 3 it holds hard."""
    def build(m, f):
        curl = (0, .5, .92, 1.0)[f]
        rig = _rig()
        skin = '@rot_skin'
        rig.swept(m, 'arm', [((0, 13, 9.4), 6.6, 3.0), ((0, 9, 10.0), 6.2, 3.4), ((.4, 4, 10.6), 4.6, 3.4), ((.3, -1, 10.8), 4.2, 3.4)], skin, 11)
        rig.swept(m, 'palm', [((0, 24.5, 8.4), 7.4, 2.2), ((0, 20, 8.6), 7.6, 2.7), ((0, 14, 9.2), 7.0, 3.0), ((0, 11, 9.8), 6.0, 3.0)], skin, 11)
        for k, y in enumerate((-2.6, -.4)):                                                 # what is left of the arm: two bones and rags
            m.slab(f'ulna{k}', (-1.7 + 3.4 * k, 3, 10.6), (-1.5 + 3.0 * k, -6, 11), 1.6, 1.6, (0, 0, -1), 'bone')
        for k, (x, long, w) in enumerate(((-5.9, 11.0, 1.55), (-2.1, 14.0, 1.8), (1.9, 15.0, 1.85), (5.7, 13.4, 1.8))):   # little finger ... first finger
            p, d, n_ = V((x, 23.6 - abs(x) * .12, 8.4)), 0.0, V((0, 0, -1))
            side = math.radians(-x * 1.5 * (1 - curl))
            for j, (part, turn_, open_) in enumerate(((.42, 62, -9), (.33, 66, 6), (.25, 44, 10))):
                d += turn_ * curl + open_ * (1 - curl)
                q = math.radians(d)
                way = V((-math.sin(side) * math.cos(q), math.cos(side) * math.cos(q), -math.sin(q)))
                e = p + way * long * part * 1.15
                bare = j == 2 and k in (1, 3)
                tube(m, f'f{k}{j}', p, e, [w * (1.02 - .12 * j), w * (.94 - .12 * j), w * (.84 - .14 * j)] if not bare else [w * .55, w * .4, w * .5], 'bone' if bare else skin, 6, ends=False)
                ball(m, f'k{k}{j}', p, w * (1.12 - .12 * j), skin if not (bare or j == 2 and k == 0) else 'bone', 7, 3)
                if j == 2:
                    m.blade(f'nail{k}', e - way * .8, e + way * 2.4, w * 1.0, np.cross(way, (1, 0, 0)), 'nail', parts=2, thick=.35, edge='nail')
                p = e
        p, d = V((7.0, 15.4, 8.0)), 0.0                                                     # the thumb of a left hand
        for j, (long, w) in enumerate(((6.4, 2.3), (5.4, 1.9), (4.6, 1.6))):
            a = math.radians((28, 40, 52)[j] * (1 - curl) + (6, -28, -62)[j] * curl)
            z = -(.18 + .3 * j) * (.3 + .7 * curl)
            way = unit((math.sin(a), .75 - .35 * curl - .1 * j, z * 2.4))
            e = p + way * long
            tube(m, f'th{j}', p, e, [w, w * .94, w * .84], skin, 7, ends=False)
            ball(m, f'thk{j}', p, w * 1.1, skin, 7, 3)
            if j == 2:
                m.blade('thnail', e - way, e + way * 2.4, 1.8, np.cross(way, (0, 1, .4)), 'nail', parts=2, thick=.35, edge='nail')
            p = e
        for k, (x, y, z, s) in enumerate(((-5.6, 17, 12.0, 1.2), (3.4, 21.6, 11.0, .9), (5.4, 10, 12.4, 1.0), (-3.0, 9.4, 13.0, .8))):   # what grows on it
            with m.turned(facing((x, y, z), (x * .1, .5, 1))):
                tube(m, f'stalk{k}', (0, 2.4 * s, 0), (0, -.6, 0), [.6 * s, .8 * s], 'ivory', 6)
                lathe(m, f'cap{k}', [(.4 * s, 4.0 * s), (1.7 * s, 3.4 * s), (2.3 * s, 2.3 * s)], 'cap', 8, back='newborn')
                lid(m, f'cap_top{k}', (0, 4.0 * s, 0), .5 * s, 'cap')
        for k, (x, y, z, long) in enumerate(((-4.6, 12.4, 6.6, 5.0), (.8, 11.6, 6.6, 7.2), (4.4, 12.6, 6.8, 4.0))):
            m.slab(f'drip{k}', (x, y, z), (x, y - long, z - .3), 1.0, .8, (0, 0, -1), 'slime_green')
            ball(m, f'drop{k}', (x, y - long, z - .3), .85, 'slime_green', 6, 3)
    return frames('a rotting left hand that takes somebody from behind: 38 units high. 0 spread to 3 shut. .frames(4).smooth()', 4, build)


# ------------------------------------------------------------------ 8 High-Dimensional Overseer

@model
def box_folds():
    """A box in a box, both of glass: 0 as they are, 1 and 2 folding, 3 flat: only a frame is left."""
    def build(m, f):
        deep = (1, .62, .2, .0)[f]
        turn_ = (18, 10, 3, 0)[f]
        with m.turned(place((0, 16, 0), y=turn_)):
            for name, w, h, d, t in (('big', 12.0, 18.0, 12.0 * deep + .4, 1.3), ('small', 12.0 - 5.0 * deep, 18.0 - 6.5 * deep, 6.0 * deep + .3, .9)):
                c = [V((x * w, y * h, z * d)) for x in (-1, 1) for y in (-1, 1) for z in (-1, 1)]
                for a in range(8):
                    for bit in (1, 2, 4):
                        b = a ^ bit
                        if b > a:
                            m.slab(f'{name}{a}{b}', c[a], c[b], t, t, (0, 0, -1) if bit != 1 else (0, 1, 0), 'glass_blue', ext=t / 2)
                for a in range(8):
                    ball(m, f'{name}n{a}', c[a], t * 1.25, 'light_voice' if name == 'small' else 'iron', 6, 3)
                if name == 'big':
                    outer = c
                else:
                    for a in range(8):
                        m.slab(f'tie{a}', outer[a], c[a], .55, .55, (0, 0, -1), 'glass_blue')
    return frames('a box in a box, of glass, round a body: 24 x 36 units. 0 deep, 3 flat, a frame. .frames(4).smooth(), see-through', 4, build)


@model
def picture_flat():
    m = Thing('somebody as a picture: a card of 20 x 32 units, blue, standing. Unshaded. Pivot 8,0,8')
    m.panel('card', (0, 16, 0), (0, 1, 0), (0, 0, -1), 20, 32, '@picture_person', ('@picture_person', 1, 0, 0, 1), .3, 'glass_blue')
    return m


@model
def picture_flat_beast():
    m = Thing('the same of whatever goes on four legs: 24 x 20 units. Pivot 8,0,8')
    m.panel('card', (0, 10, 0), (0, 1, 0), (0, 0, -1), 24, 20, '@picture_beast', ('@picture_beast', 1, 0, 0, 1), .3, 'glass_blue')
    return m


@model
def eye_glass():
    """What looks at it: an eye in a square of glass."""
    m = Thing('an eye of glass in a square, 12 units wide, looks to the front and to the back. Pivot 8,8,8')
    with m.turned(place((0, 8, 0))):
        for k, (r, t) in enumerate(((6, 1.0), (4.2, .6))):
            c = [V((x * r, y * r, 0)) for x, y in ((-1, -1), (1, -1), (1, 1), (-1, 1))]
            for i in range(4):
                m.slab(f's{k}{i}', c[i], c[(i + 1) % 4], t, t, (0, 0, -1), 'glass_blue', ext=t / 2)
        for s in (-1, 1):
            pts = [V((4.6 * (1 - 2 * i / 8), s * 2.5 * (1 - (1 - 2 * i / 8) ** 2), 0)) for i in range(9)]
            m.arch(f'lid{s}', pts, .7, 1.2, 'light_voice')
        ball(m, 'iris', (0, 0, 0), 1.9, 'gold', 9, 5)
        for z in (-1, 1):
            m.panel(f'pupil{z}', (0, 0, z * 1.98), (0, 1, 0), (0, 0, z), .9, 2.0, 'ink')
    return m


# ------------------------------------------------------------------ 9 Goddess of Fate

@model
def wheel_fate():
    """Half of it gold, half of it silver. 0 whole, 1 a crack runs through it, 2 broken, its halves hang askew."""
    def build(m, f):
        apart, tip = (0, .5, 3.6)[f], (0, 2, 17)[f]
        for s, look, dark in ((1, 'gold', 'gold_deep'), (-1, 'silver', 'silver_deep')):
            with m.turned(place((0, 8, 0)) @ place((s * apart, -s * apart * .5, 0), z=-s * tip)):
                n = 14
                pts = [V((s * 11 * math.sin(math.pi * k / n), 11 * math.cos(math.pi * k / n), 0)) for k in range(n + 1)]
                m.arch(f'rim{s}', pts, 2.5, 2.4, look, edge=dark)
                m.arch(f'rim_in{s}', [p * .82 for p in pts], .7, 1.4, dark)
                for k in range(4):
                    a = math.pi * (k + .5) / 4
                    d = V((s * math.sin(a), math.cos(a), 0))
                    broken = f == 2 and (k == 1 if s > 0 else k == 2)
                    m.slab(f'spoke{s}{k}', d * (5.4 if broken else 10.2), d * 2.2, 1.5, 1.3, (0, 0, -1), look)
                    m.slab(f'peg{s}{k}', d * 15.4, d * 12, 1.3, 1.3, (0, 0, -1), look)
                    ball(m, f'knob{s}{k}', d * 15.8, 1.25, look, 7, 4)
                lathe_pts = [V((s * 3.0 * math.sin(math.pi * k / 6), 3.0 * math.cos(math.pi * k / 6), 0)) for k in range(7)]
                m.arch(f'hub{s}', lathe_pts, 2.0, 3.0, look, edge=dark)
                for k, y in enumerate((9.6, 5.0, -4.6, -9.8)):                              # splinters where it broke
                    m.blade(f'splint{s}{k}', (0, y, 0), (-s * (.3 + apart * .8), y + (1 if k % 2 else -1) * .8, 0), 1.6, (0, 0, -1), dark, parts=1, thick=1.0, edge=dark)
    return frames('a wheel, half gold, half silver, 33 units wide, standing. 0 whole, 1 cracked, 2 broken. .frames(3).smooth(). Pivot 8,8,8', 3, build)


@model
def thread_wound():
    def build(m, f):
        tight = (1.35, 1.0)[f]
        pts = []
        for i in range(34):
            t = i / 33
            a = TAU * 3.2 * t
            pts.append(V(((6.6 + 1.4 * math.sin(t * 9)) * tight * math.sin(a), 3 + 22 * t, -(5.2 + 1.2 * math.cos(t * 7)) * tight * math.cos(a))))
        m.thread('thread', pts, .7, 'red')
        ball(m, 'bead', pts[0], 1.3, 'red', 8, 4)
        m.thread('loose', [pts[-1], pts[-1] + (2, 5, 1), pts[-1] + (1, 11, -1), pts[-1] + (3, 17, 0)], .6, 'red')
    return frames('a red thread wound round somebody, 32 units high with its loose end. 0 loose, 1 tight. .frames(2).smooth()', 2, build)


@model
def loop_golden():
    m = Thing('the eye of a needle, gold, 12 units long, its point down; for a borrowed fate. Pivot 8,8,8')
    with m.turned(place((0, 8, 0))):
        pts = [V((1.3 * math.cos(a), 4 + 2.4 * math.sin(a), 0)) for a in np.linspace(-1.2, math.pi + 1.2, 9)]
        m.arch('eye', pts, .7, .8, 'gold')
        m.blade('needle', (0, 2.0, 0), (0, -6, 0), 1.5, (0, 0, -1), 'gold', parts=3, thick=.9, edge='gold_deep')
    return m


# ------------------------------------------------------------------ 10: the Formless Door itself (doors.py)
puff  # noqa: B018
