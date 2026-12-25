"""What a Banshee calls and what serves a Madame: the devil, the evil spirit, the wraith, the star spawn, the black demons and the carriage they
draw, the Death Knight, what got up again. Each walks, floats or runs in its frames, and each has a door of its own to come through.
Shelf 'higher'. Pictures: higher_skins.py.
"""
import math

import numpy as np

import higher_skins  # noqa: F401
from banshee import higher
from kit import TAU, Thing, V, ball, ease, facing, frames, grown, lathe, lid, place, through, unit


def claws(m, name, at, way, normal, count, long, w, look='claw', fan=.42, curl=.35):
    """Fingers of a claw from 'at': count of them side by side, two joints each."""
    way, n = unit(way), unit(normal)
    side = np.cross(way, n)
    for i in range(count):
        a = (i - (count - 1) / 2) * fan
        d = unit(way * math.cos(a) + side * math.sin(a))
        j = V(at, float) + side * (i - (count - 1) / 2) * w * 1.15 + d * long * .5
        m.slab(f'{name}{i}a', j, V(at, float) + side * (i - (count - 1) / 2) * w * .9, w, w * .9, n, look, ext=.1)
        m.fang(f'{name}{i}b', j - d * .1, unit(d - n * curl), long * .75, w * .95, '@thorn_bone', -n * long * curl * .5, 2)


def curved(m, name, pts, r, look='@horn', n=8, segs=6):
    m.tube(name, through(pts, n), lambda t: r * (1 - t) ** .75 + .1, look, segs, up=(.3, .4, 1))


# ------------------------------------------------------------------ the devil

@higher
def devil():
    def build(m, f):
        q = f * TAU / 4
        bob = .5 * math.cos(2 * q)
        hips, chest, neck, head = V((0, 18.6 + bob, 1.6)), V((0, 28.0 + bob, -1.2)), V((0, 32.0 + bob, -3.4)), V((0, 34.8 + bob, -6.0))
        sway = 1.2 * math.sin(q)
        rows = [((0, 33.4, -2.6), 2.3, 2.1), ((0, 32.0, -1.8), 5.4, 3.0), ((0, 29.6, -1.4), 6.6, 4.1), ((0, 26.4, -.7), 5.7, 3.9), ((0, 22.6, .5), 4.0, 3.0), ((0, 19.4, 1.4), 4.3, 3.2), ((0, 17.0, 1.7), 3.4, 2.6)]
        grid = [[V((c[0] - math.sin(a) * rx + sway * .2, c[1] + bob, c[2] - math.cos(a) * rz)) for a in np.arange(12) * TAU / 12] for c, rx, rz in rows]
        m.skin('torso', grid, '@ember_hide')
        for i in range(6):                                                                         # a mane of coarse hair and fire down the spine
            t = i / 5
            at = V((0, 35.6 - 15 * t + bob, -2.4 + 5.6 * math.sin(t * 2.2) ** 1.0))
            m.panel(f'mane{i}', at + (0, .4, 1.4), (0, .8, -.45), (1, 0, 0), 5.0 - 2 * t, 5.4 - 1.8 * t, ('@tuft', 0, 1, 1, 0), ('@tuft', 1, 1, 0, 0))
            m.panel(f'burn{i}', at + (.4 * (-1) ** i, 1.6, 2.0), (0, .92, .4), (.9, 0, .3 * (-1) ** i), 5.2 - 1.8 * t, 8.6 - 3.2 * t, '@ember_lick', '@ember_lick')
            m.panel(f'burnx{i}', at + (0, 1.4, 1.8), (.1 * (-1) ** i, .92, .4), (.1, 0, 1), 4.4 - 1.6 * t, 7.2 - 2.8 * t, '@ember_lick', '@ember_lick')
        for s in (-1, 1):                                                                          # legs of a goat
            ph = q + (0 if s > 0 else math.pi)
            step, lift = 4.6 * math.sin(ph), 2.8 * max(0, math.cos(ph))
            hip = hips + (s * 2.5, -.6, 0)
            foot = V((s * 4.0, .8 + lift, .2 - step))
            hock = V((s * 4.3, 7.4 + lift * .9, 4.0 - step * .72))
            knee = (hip + hock) / 2 + (s * .9, 1.0, -4.0)
            m.tube(f'thigh{s}', through([hip + (0, 1.2, 0), (hip + knee) / 2 + (s * .3, .3, -.3), knee], 4), lambda t: 3.3 - 1.3 * t, 'fur_char', 7)
            m.tube(f'shin{s}', through([knee, (knee + hock) / 2, hock], 3), lambda t: 2.0 - .8 * t, 'fur_char', 6)
            m.tube(f'cannon{s}', [hock, foot + (0, 2.4, .2), foot + (0, 1.6, 0)], lambda t: 1.2 - .1 * t, '@ember_hide', 6)
            for i, (p, l, w) in enumerate(((hip + (s * 1.6, -1, .6), 7.0, 5.0), (knee + (s * .6, .4, 1.6), 6.2, 4.4), (hock + (0, .8, 1.0), 4.4, 3.2))):
                for k in (-1, 1):
                    m.panel(f'hair{s}{i}{k}', p + (0, -l * .42, 0), (0, 1, .1 * k), (.8 * k, 0, .6 + .3 * k), w, l, '@tuft', '@tuft')
            for k in (-1, 1):
                m.fang(f'hoof{s}{k}', foot + (k * .75, 1.8, .4), (k * .08, -1, -.55), 2.9, 1.9, '@thorn_hoof', (0, .5, -.5), 2)
        for i in range(7):                                                                         # a skirt of old leather
            a = (i - 3) * .52
            for back in (0, 1):
                d = V((math.sin(a), 0, -math.cos(a) * (1 - 2 * back)))
                p = V((0, 19.2 + bob, 1.4)) + d * (4.2, 0, 3.3)
                m.panel(f'skirt{i}{back}', p + (0, -3.4, 0) + d * .7, unit(V((0, 1, 0)) - d * .16), d, 2.7, 7.4 - (i % 2) * 1.2, ('@scorched', i / 7, 0, (i + 1) / 7, 1), ('@scorched', (i + 1) / 7, 0, i / 7, 1))
        lathe(m, 'belt', [(4.7, 20.4 + bob), (4.8, 18.9 + bob)], 'leather_black', 12, squash=.76, cz=1.4)
        for s in (-1, 1):                                                                          # arms too long for it
            ph = q + (math.pi if s > 0 else 0)
            sh = chest + V((s * 6.6, 1.8, -.2))
            el = sh + V((s * 3.4, -8.2, 1.2 - 2.0 * math.sin(ph)))
            ha = el + V((s * -.9, -6.6, -5.4 - 2.2 * math.sin(ph)))
            ball(m, f'shoulder{s}', sh + (s * .1, .3, 0), 2.7, '@ember_hide', 8, 4, .14, 3)
            m.tube(f'arm{s}', through([sh, (sh + el) / 2 + (s * .5, 0, .4), el], 4), lambda t: 2.2 - .7 * t, '@ember_hide', 7)
            ball(m, f'elbow{s}', el, 1.75, '@ember_hide', 7, 4, .1, 5)
            m.tube(f'fore{s}', through([el, (el + ha) / 2 + (s * .3, 0, -.2), ha], 4), lambda t: 1.6 + .75 * math.sin(t * math.pi), '@ember_hide', 7)
            m.thorns(f'spur{s}', [el + (0, 0, .8), (el + ha) / 2 + (s * .8, .6, .9)], 3.0, 1.2, 3, '@thorn_bone', seed=3, r=.8, lean=-.5)
            claws(m, f'claw{s}', ha, unit(ha - el) + V((-s * .1, -.35, -.2)), (s * .35, .3, -1) if False else (-s, .1, .2), 4, 3.8, .95)
            claws(m, f'thumb{s}', ha + (0, .2, -.6), unit(ha - el) + V((-s * .4, .2, -.9)), (-s, .4, .2), 1, 3.0, .95)
        with m.turned(place((sway * .3, bob, 0), x=6 + 3 * math.sin(2 * q), y=6 * math.sin(q), about=(0, 33.5, -4.5))):
            H = V((0, 35.6, -6.2))
            m.tube('neck', [(0, 31.6, -2.2), (0, 33.6, -3.8), (0, 35.0, -5.2)], 2.3, '@ember_hide', 8)
            skull = [((0, 39.6, -5.0), 1.6, 1.6), ((0, 38.8, -5.8), 3.2, 3.0), ((0, 36.8, -6.3), 3.7, 3.7), ((0, 34.8, -6.8), 3.2, 3.6), ((0, 32.8, -7.5), 2.2, 3.0), ((0, 30.9, -8.2), 1.1, 1.9)]
            m.skin('skull', [[c + V((-math.sin(a) * rx, 0, -math.cos(a) * rz)) for a in np.arange(10) * TAU / 10] for c, rx, rz in ((V(c), a, b) for c, a, b in skull)], '@ember_hide')
            lid(m, 'crown', (0, 39.6, -5.0), 1.7, 'char', segs=10)
            m.slab('nose', (0, 37.4, -9.9), (0, 34.4, -11.2), 1.3, 1.4, (0, .3, -1), '@ember_hide')
            m.fang('nosetip', (0, 34.8, -10.6), (0, -.8, -.5), 1.6, 1.5, '@thorn_char')
            for s in (-1, 1):
                m.slab(f'brow{s}', (s * .5, 37.1, -10.3), (s * 3.5, 38.9, -8.4), 1.5, 1.5, (0, .5, -1), 'char')
                u0, u1 = (0, 1) if s < 0 else (1, 0)
                m.panel(f'eye{s}', (s * 1.9, 36.7, -9.95), (0, 1, 0), (s * .35, 0, -1), 3.2, 1.9, ('@eye_ember', u0, 0, u1, 1))
                m.slab(f'cheek{s}', (s * 3.2, 35.8, -7.8), (s * 1.4, 32.6, -9.6), 1.2, 1.2, (s * .7, 0, -1), 'char')
                m.leaf(f'ear{s}', H + (s * 3.2, .8, .6), H + (s * 7.6, 2.2, 2.2), 2.4, (0, .4, -1), '@devil_ear', bend=.4, parts=2, fold=26)
                curved(m, f'horn{s}', [H + (s * 2.0, 2.6, -.8), H + (s * 4.4, 6.2, .2), H + (s * 7.4, 7.4, 2.4), H + (s * 9.2, 4.4, 3.2), H + (s * 8.8, 1.4, .6), H + (s * 7.4, 1.2, -2.4)], 1.75, n=11, segs=7)
                m.fang(f'tusk{s}', H + (s * 1.3, -2.9, -3.3), (s * .25, 1, -.3), 2.0, .7, '@thorn_bone', (0, 0, .3), 2)
                m.fang(f'tooth{s}', H + (s * .7, -2.3, -3.8), (0, -1, -.1), 1.5, .6, '@thorn_bone', parts=1)
            m.panel('mouth', (0, 32.7, -10.7), (0, 1, -.25), (0, .15, -1), 4.6, 2.2, '@maw_ember')
            m.panel('beard', (0, 29.6, -9.4), (0, 1, .1), (0, 0, -1), 2.6, 4.2, '@tuft', '@tuft')
            m.panel('beard2', (0, 29.8, -9.2), (0, 1, .1), (1, 0, 0), 2.2, 3.8, '@tuft', '@tuft')
        w = math.sin(q)
        tail = through([hips + (0, -.6, 2.0), hips + (1.0 * w, -5.6, 6.0), hips + (3.6 * w, -9.0, 9.6), hips + (5.4 * w, -5.4, 13.2), hips + (5.0 * w, -.6, 14.0)], 10)
        m.tube('tail', tail, lambda t: 1.35 * (1 - t) ** .8 + .3, '@ember_hide', 6)
        m.leaf('spade', tail[-1], tail[-1] + (0, 4.6, .4), 3.8, (0, 0, 1), '@spade', parts=2, fold=12)
    return frames('a devil, 46 high, 26 wide, its front to the north: goat legs, long arms, ram horns, charred hide that still glows, fire down its spine. 0 .. 4 it walks (4 is 0 again). .frames(5).smooth(). Pivot 8,0,8', 5, build)


# ------------------------------------------------------------------ the evil spirit

@higher
def evil_spirit():
    def build(m, f):
        q = f * TAU / 4
        for layer, (rows, cols, wide, look) in enumerate(((9, 16, 1.0, '@smoke_rag'), (8, 14, .66, '@smoke_rag'))):
            grid = []
            for r in range(rows):
                t = r / (rows - 1)
                y = 38 - 33 * t + 2 * layer
                rad = np.interp(t, [0, .10, .28, .5, .75, 1], [1.4, 4.6, 7.2, 6.4, 5.0, 3.0]) * wide
                lean = V((2.4 * math.sin(q - t * 4.2) * t, 0, 1.0 + 5.4 * t * t + 1.6 * math.cos(q - t * 4) * t))
                line = []
                for c in range(cols):
                    a = c * TAU / cols
                    k = rad * (1 + .16 * math.sin(3 * a + q + t * 5 + layer) * t + .08 * math.sin(5 * a - t * 7))
                    line.append(V((-math.sin(a) * k, y + 3.4 * math.exp(-(t / .16) ** 2), -math.cos(a) * k * .82 - 3.4 * math.exp(-(t / .3) ** 2))) + lean)
                grid.append(line)
            m.skin(f'smoke{layer}', grid, look, back='smoke_dark' if layer else None)
        lid(m, 'top', (0, 41.2, -2.4), 1.6, 'smoke_dark', segs=8)
        for i in range(9):                                                                         # loose ends that trail behind
            a = i * TAU / 9 + .3
            root = V((-math.sin(a) * 4.8, 21 - 3 * (i % 3), -math.cos(a) * 4.0 + 2.6))
            wave = math.sin(q + i * 1.3)
            tip = root + V((-math.sin(a) * (4.4 + 1.6 * wave), -13 - 3 * (i % 2), -math.cos(a) * 3 + 6.0 + 1.4 * wave))
            m.leaf(f'end{i}', tip * .02 + root * .98, tip, 4.2, (-math.sin(a), .1, -math.cos(a)), '@smoke_end', bend=1.6 * wave, parts=3, fold=10)
        for s in (-1, 1):                                                                          # two arms of smoke that reach
            w = math.sin(q + (0 if s > 0 else 1.6))
            sh, el, ha = V((s * 5.6, 31, 1.0)), V((s * (10.4 + .6 * w), 26.5 + 1.2 * w, -3.0)), V((s * (8.6 + 1.2 * w), 27.0 + 2.2 * w, -11.5))
            pts = through([sh, el, ha], 6)
            grid = [[p + V((0, 1.5 + 1.0 * k / 6, 0)), p + V((s * .9, .0, 0)), p + V((0, -2.0 - 4.2 * math.sin(k / 6 * math.pi) - .6 * math.sin(q + k), .8))] for k, p in enumerate(pts)]
            m.flap(f'arm{s}', grid, '@smoke_sleeve', back='@smoke_sleeve', flip=s < 0)
            for i in range(4):
                d = unit(V((s * (.35 * (i - 1.5)) - s * .25, -.10 - .16 * i, -1)))
                m.leaf(f'fing{s}{i}', ha + (0, .6 - .7 * i, 0), ha + (0, .6 - .7 * i, 0) + d * (6.0 - .5 * i) + (0, -.8 * (1 + w) * .5, 0), 1.7, (s, .3, 0), '@smoke_end', bend=-.7, parts=2, fold=16)
        with m.turned(place((.5 * math.sin(q), .5 * math.cos(q), 0), x=4 * math.sin(q), z=5 * math.sin(q + 1), about=(0, 34, -4))):    # its face: one mask, worn before the smoke
            grid = []
            for r in range(6):
                v = r / 5
                grid.append([V((-(u - .5) * 10.4, 41.0 - 14.8 * v, -5.9 - 2.9 * math.cos((u - .5) * 2.7) - 1.1 * math.sin(v * math.pi))) for u in np.linspace(0, 1, 6)])
            m.flap('face', grid, '@mask_wail', back=lambda r, c: ('@mask_in', (c + 1) / 5, r / 5, c / 5, (r + 1) / 5))
            cowl = [[V((-math.sin(a) * rx, 34.6 + math.cos(a) * ry * 1.0, z + .5 * math.sin(3 * a + q))) for a in np.linspace(-2.75, 2.75, 15)] for rx, ry, z in ((3.6, 5.4, -1.6), (6.0, 8.0, -4.4), (6.6, 8.8, -7.6), (6.0, 8.2, -10.4))]
            m.flap('cowl', cowl, '@smoke_cowl', back='smoke_dark', flip=True)
        for i, (x, y, z, k, turn_) in enumerate(((-3.8, 24.0, -4.6, .42, 30), (3.8, 19.6, -3.6, .36, -30), (-1.0, 14.6, -3.4, .3, 4))):     # those it has already been, faint in the rags
            m.panel(f'old{i}', (x + .4 * math.sin(q + i), y + .8 * math.sin(q + i * 2), z), (.1 * math.sin(q + i), 1, 0), (math.sin(math.radians(-turn_)), 0, -1), 10.4 * k, 14.8 * k, '@mask_old')
    return frames('an evil spirit, 44 high: rags of violet smoke round nothing, a long arm at each side, a wailing mask of old porcelain for a face, fainter ones in its folds. 0 .. 4 it floats (4 is 0 again). '
                  '.frames(5).smooth().seeThrough(). Pivot 8,0,8', 5, build)


# ------------------------------------------------------------------ the wraith

@higher
def wraith():
    def build(m, f):
        q = f * TAU / 4
        rows, cols = 9, 20
        grid = []
        for r in range(rows):                                                                      # the shroud, open in front by a hand
            t = r / (rows - 1)
            y = 36.5 - 35.0 * t
            rad = np.interp(t, [0, .08, .2, .5, 1], [2.6, 5.8, 6.4, 6.0, 9.4])
            line = []
            for c in range(cols):
                k = c / (cols - 1)
                e = .02 + .05 * t
                a = TAU * (e + (1 - 2 * e) * k)
                fold = 1 + (.05 + .09 * t) * math.sin(k * 9 * TAU + .8 * math.sin(q) * t)
                line.append(V((-math.sin(a) * rad * fold, y + .7 * math.sin(k * 31) * t, -math.cos(a) * rad * .8 * fold + 3.6 * t * t + 1.6 * math.sin(q - t * 3) * t)))
            grid.append(line)
        m.flap('shroud', grid, '@shroud', back='shroud_dark')
        lathe(m, 'inner', [(2.4, 36), (4.6, 33), (4.0, 24), (4.6, 12), (5.6, 3)], '@shroud', 12, squash=.8)
        hood = []                                                                                  # a deep hood, nothing in it but two lights
        for r, (y, rad, z, open_) in enumerate(((48.4, .6, 1.2, .0), (47.4, 3.2, .4, .05), (45.0, 4.9, -.4, .15), (41.8, 5.4, -.8, .18), (38.4, 5.0, -.4, .15), (35.4, 6.4, .2, .08))):
            line = []
            for c in range(12):
                k = c / 11
                a = TAU * (open_ + (1 - 2 * open_) * k)
                line.append(V((-math.sin(a) * rad, y, -math.cos(a) * rad * 1.12 + z)))
            hood.append(line)
        m.flap('hood', hood, lambda r, c: ('@shroud', c / 11, .02 + r * .05, (c + 1) / 11, .07 + r * .05), back='shroud_dark')
        lid(m, 'hood_top', (0, 48.3, 1.2), .9, 'shroud_dark', segs=8)
        ball(m, 'dark', (0, 41.2, -.2), 3.7, 'pitch', 9, 5, tall=1.25)
        for s in (-1, 1):
            m.panel(f'eye{s}', (s * 1.45, 41.9 + .15 * math.sin(q), -4.3), (s * -.5, 1, 0), (s * .2, 0, -1), 1.7, .85, 'cold')
            w = math.sin(q + (0 if s > 0 else 2.0))                                                 # its hands hang out of long sleeves
            sh, el, ha = V((s * 5.0, 33.6, .2)), V((s * 8.2, 25.6 + .6 * w, -2.4)), V((s * (6.8 + .8 * w), 21.4 + 1.6 * w, -10.4))
            pts = through([sh, el, ha], 6)
            slv = []
            for k, p in enumerate(pts):
                t = k / 6
                r_ = 1.9 + 1.5 * t
                slv.append([p + V((math.cos(b) * r_ * .8, math.sin(b) * r_ - (3.8 * t * t if math.sin(b) < -.3 else 0), .5 * math.sin(b))) for b in np.arange(8) * TAU / 8])
            m.skin(f'sleeve{s}', slv, lambda r, c: ('@shroud', c / 8, .28 + r * .055, (c + 1) / 8, .335 + r * .055), back='shroud_dark')
            m.slab(f'wrist{s}', pts[-1] + unit(pts[-1] - pts[-2]) * 2.4, pts[-2], 1.0, .9, (0, 1, 0), 'bone')
            palm = pts[-1] + unit(pts[-1] - pts[-2]) * 2.6
            for i in range(5):
                a = (i - 2) * .3
                d = unit(V((s * math.sin(a) - s * .1, -.45 + .1 * math.cos(q + i), -math.cos(a))))
                j = palm + d * 3.0 + (s * (i - 2) * .3, 0, 0)
                m.slab(f'f{s}{i}', j, palm + (s * (i - 2) * .5, 0, 0), .6, .6, (0, 1, 0), 'bone')
                m.slab(f'g{s}{i}', j + unit(d + (0, -.9, 0)) * 2.7, j, .48, .48, (0, 0, 1), 'bone')
        chain = [V((math.sin(a) * 6.8, 19.6 + 1.4 * math.cos(a) + .3 * math.sin(q + a), -math.cos(a) * 5.6 + .8)) for a in np.linspace(-.5, TAU - 1.1, 17)]
        chain += [chain[-1] + V((0, -2.0 * i, -.3 * i * math.sin(q))) for i in range(1, 6)]                    # a chain, torn off
        for i in range(len(chain) - 1):
            m.slab(f'link{i}', chain[i], chain[i + 1], 1.25, .4, (1, 0, 0) if i % 2 else (.1, 1, 0), 'old_iron' if i % 2 else 'old_iron_dark', ext=.2)
        for i in range(8):                                                                         # strips that have come loose
            a = i * TAU / 8 + .35
            at = V((math.sin(a) * 6.4, 28 - 5 * (i % 3), -math.cos(a) * 5.2 + .6))
            wave = math.sin(q + i * 1.7)
            m.leaf(f'strip{i}', at, at + (math.sin(a) * (3 + wave), -13 + 2 * (i % 2), -math.cos(a) * 2 + 3.6 + wave), 2.6, (math.sin(a), .1, -math.cos(a)), '@strip_down', bend=1.2 * wave, parts=3, fold=8)
    return frames('a wraith, 48 high: a torn shroud, a deep hood with two cold lights in it, long hands of bone, a chain it has torn off. 0 .. 4 it drifts (4 is 0 again). .frames(5).smooth().seeThrough(). Pivot 8,0,8', 5, build)


# ------------------------------------------------------------------ the star spawn

@higher
def star_spawn():
    def build(m, f):
        q = f * TAU / 4
        up = 1.4 * math.sin(q)
        pulse = 1 + .05 * math.cos(q)
        c0 = V((0, 27 + up, 0))
        rows = [(1.2, 11.6), (5.0, 10.6), (8.4, 7.6), (10.2, 3.2), (10.4, -1.2), (9.2, -4.4), (10.6, -6.4), (7.0, -6.0)]
        grid = [[c0 + V((-math.sin(a) * r * pulse * (1 + .05 * math.cos(8 * a) * (i > 3)), y / pulse - (.9 * math.cos(8 * a) if i >= 6 else 0), -math.cos(a) * r * pulse * (1 + .05 * math.cos(8 * a) * (i > 3)))) for a in np.arange(16) * TAU / 16] for i, (r, y) in enumerate(rows)]
        m.skin('bell', grid, '@cosmos', back='night_light')
        lid(m, 'crown', c0 + (0, 11.6 / pulse, 0), 1.3, 'night_light', segs=8)
        for i in range(7):                                                                         # a crown of cold spikes
            a = (i - 3) * .42
            d = unit(V((math.sin(a), 1.15 * math.cos(a), .15)))
            m.fang(f'spike{i}', c0 + d * (9.6, 10.0, 9.6), d, (3.4, 5.2, 4.2, 7.4, 4.2, 5.2, 3.4)[i], 1.8, '@thorn_night', (0, 0, .8), 2)
        blink = 1 - .2 * max(0, math.sin(q))
        for i, (x, y, s) in enumerate(((0, 1.4, 6.8), (-6.2, 1.9, 3.6), (6.2, 1.9, 3.6), (-3.6, 6.4, 2.2), (3.6, 6.4, 2.2))):
            out = unit(V((x * 1.1, y * .5, -9.6)))
            flat_ = V((out[0], 0, out[2]))
            r = float(np.interp(y, [-1.2, 3.2, 7.6, 10.6], [10.4, 10.2, 8.4, 5.0])) + .5
            at = c0 + unit(flat_) * r + (0, y, 0)
            m.panel(f'eye{i}', at, (0, 1, .16 * y / 6), unit(flat_ + (0, .12 * y / 2, 0)), s * .84, s * blink, '@eye_cosmos')
            if s > 3:
                for e in (-1, 1):
                    m.slab(f'lid{i}{e}', at + unit(flat_) * .1 + V((flat_[2] * -.5 * s, 0, flat_[0] * .5 * s)) * .5 + (0, e * s * .34, 0), at + unit(flat_) * .3 + (0, e * s * .54, 0), .9, .9, unit(flat_), 'night_light', ext=.4)
        for i in range(8):                                                                         # arms it goes on, a wave runs through them
            a = i * TAU / 8 + TAU / 16
            ph = q + i * TAU / 4
            d, t_ = V((math.sin(a), 0, -math.cos(a))), V((math.cos(a), 0, math.sin(a)))
            w, l = math.sin(ph), max(0, math.cos(ph))
            pts = [c0 + d * 5.6 + (0, -5.6, 0), c0 + d * 9.4 + (0, -12 + l, 0) + t_ * .8 * w, d * (10.5 + 1.0 * w) + t_ * 1.6 * w + (0, 8.0 + 2.2 * l, 0), d * (13.2 + 1.6 * w) + t_ * 2.0 * w + (0, 1.8 + 3 * l, 0), d * (17.0 + 1.4 * w) + t_ * 3.2 * w + (0, 1.0 + 3.6 * l, 0), d * (18.4 + w) + t_ * 5.0 * w + (0, 3.4 + 3 * l, 0)]
            m.tube(f'arm{i}', through(pts, 11), lambda t: 2.0 * (1 - t) ** .8 + .22, '@cosmos_arm', 6, up=(0, 1, 0))
        for s in (-1, 1):                                                                          # two that seize: long, a claw at the end
            w = math.sin(q + (0 if s > 0 else 1.4))
            hand = V((s * (13.5 + 1.2 * w), 25 + up + 2.0 * w, -12.5))
            pts = through([c0 + (s * 9.0, -2.0, -2.0), c0 + (s * 15.5, -4.6 + w, -2.6), c0 + (s * 17.6, .4 + w, -7.4), hand], 9)
            m.tube(f'long{s}', pts, lambda t: 1.9 - .7 * t, '@cosmos_arm', 6, up=(0, 1, 0))
            for k in (-1, 1):
                b = hand + V((s * k * 1.2, 0, -.4))
                j = b + V((s * k * (2.6 + .7 * w), .3, -3.2))
                m.slab(f'pinch{s}{k}', j, b, 2.0, 1.6, (0, 1, 0), 'night_light', ext=.3)
                m.fang(f'pinchtip{s}{k}', j + (0, 0, .3), unit(V((-s * k * .42, 0, -1))), 5.4, 2.3, '@thorn_night', (-s * k * 1.4, 0, 0), 2)
        for i in range(6):                                                                         # small dead worlds that go round it
            a = i * TAU / 6 + q / 6 * 1.0
            r = 15.5 + 1.2 * (i % 2)
            at = c0 + V((math.sin(a) * r, 5.0 + 3.4 * math.sin(a + .6), -math.cos(a) * r))
            ball(m, f'world{i}', at, (1.3, .7, 1.0, .8, 1.5, .6)[i], ('ash', 'eye_star', 'night_light', 'ash_dark', 'ash_dark', 'eye_star')[i], 6, 4, .15, i)
    return frames('a spawn of the stars, 44 high, 38 wide: a bell of night sky with a slit eye, spikes of cold light, eight arms it goes on and two that seize, small dead worlds round it. 0 .. 4 it goes (4 is 0 again, '
                  'its worlds one place on). .frames(5).smooth(). Pivot 8,0,8', 5, build)


# ------------------------------------------------------------------ the black demons, and what they draw

def _demon(m, q, high=1.0, seed=0, harness=True):
    """A black horse that is none: a skull with horns, a mane of black flame, claws before and hooves behind. Its breast at z -12, its tail behind at 16."""
    rnd = np.random.RandomState(70 + seed)
    bob = .7 * math.cos(2 * q)
    up = lambda p: V((p[0], p[1] + bob, p[2]))
    spine = [((0, 25.6, 13.6), 2.4, 3.0), ((0, 26.6, 11.2), 4.4, 5.0), ((0, 26.4, 7.0), 4.9, 5.6), ((0, 25.6, 1.8), 4.4, 4.8), ((0, 26.2, -3.6), 4.8, 6.0), ((0, 27.6, -8.4), 5.0, 6.8), ((0, 29.6, -12.0), 3.8, 5.6)]
    grid = [[up(V(c) + (-math.sin(a) * rx, -math.cos(a) * ry * (1.0 if math.cos(a) > 0 else .86), 0)) for a in np.arange(10) * TAU / 10] for c, rx, ry in spine]
    m.skin('barrel', grid, '@demon_hide', flip=True)
    lid(m, 'rump', up((0, 25.6, 13.6)), 2.6, 'hide', (0, 0, 1), 10)
    nod = 1.2 * math.sin(2 * q)
    neck = through([up((0, 29.4, -10.4)), up((0, 35.0, -14.6)), up((0, 39.4 + nod * .4, -17.2)), up((0, 40.4 + nod, -20.0))], 6)
    m.tube('neck', neck, lambda t: 4.9 - 2.5 * t, '@demon_hide', 9, up=(0, .2, 1), squash=1.15)
    with m.turned(place(up((0, 40.6 + nod, -20.4)), x=-(26 + 3 * math.sin(2 * q)))):                                   # its head, seen as if it looked level: snout to -z
        rows = [((0, .6, 2.4), 2.4, 2.8), ((0, 1.0, 0), 3.2, 3.5), ((0, .5, -3.0), 3.0, 3.2), ((0, -.2, -6.2), 2.2, 2.3), ((0, -.5, -9.2), 2.0, 1.9), ((0, -.6, -11.2), 1.4, 1.4)]
        m.skin('skull', [[V(c) + (-math.sin(a) * rx, -math.cos(a) * ry, 0) for a in np.arange(9) * TAU / 9] for c, rx, ry in rows], '@demon_hide', flip=True)
        lid(m, 'snout', (0, -.6, -11.25), 1.6, 'hide_light', (0, 0, -1), 9)
        m.tube('jaw', [(0, -3.4, -.6), (0, -4.2 - .5 * math.cos(q), -4.6), (0, -3.6 - .9 * math.cos(q), -10.0)], lambda t: 1.7 - .8 * t, 'hide', 6, squash=.7)
        for s in (-1, 1):
            m.slab(f'brow{s}', (s * 1.0, 3.0, -4.2), (s * 3.5, 3.5, .2), 1.4, 1.5, (0, 1, -.3), 'hide_light')
            u0, u1 = (0, 1) if s < 0 else (1, 0)
            m.panel(f'eye{s}', (s * 3.15, 1.5, -1.9), (0, 1, 0), (s, .05, -.5), 3.8, 2.4, ('@eye_blood', u0, 0, u1, 1))
            m.panel(f'nostril{s}', (s * 1.5, .2, -10.2), (0, 1, 0), (s, .2, -.5), 1.0, .8, 'ember')
            curved(m, f'horn{s}', [(s * 1.9, 3.4, .6), (s * 3.2, 7.4, 1.4), (s * 4.6, 10.6, 5.0), (s * 5.2, 11.2, 10.0), (s * 4.6, 13.6, 13.6)], 1.55, n=9, segs=6)
            m.leaf(f'ear{s}', (s * 2.6, 2.6, 2.0), (s * 5.8, 4.6, 4.2), 1.9, (0, .3, -1), '@demon_ear', parts=1, fold=30)
            for i in range(4):
                m.fang(f'top{s}{i}', (s * (1.9 - .22 * i), -1.7 + .1 * i, -5.0 - 1.7 * i), (s * .1, -1, -.05), 1.9 + .5 * (i == 3), .75, '@thorn_bone', parts=1)
                m.fang(f'low{s}{i}', (s * (1.4 - .2 * i), -3.2 - .3 * math.cos(q), -4.4 - 1.7 * i), (s * .1, 1, -.05), 1.5, .65, '@thorn_bone', parts=1)
    for i in range(9):                                                                             # mane and tail: black flame
        t = i / 8
        k = t * 5.6
        a, b = neck[min(6, int(k))], neck[min(6, int(k) + 1)]
        at = a + (b - a) * (k - int(k)) + V((0, 2.8 - 1.0 * t, 3.4 - 1.4 * t))
        w = .5 * math.sin(q * 1 + i * 1.1)
        way = unit(V((.25 * w, .75, .9)))
        m.panel(f'mane{i}', at + way * 3.2, way, (1, 0, .2 * (-1) ** i), 6.0 - 1.4 * t, 10.5 - 2.6 * t, '@ink_fire', '@ink_fire')
        m.panel(f'manex{i}', at + way * 2.6, way, (.5, .6, -.7), 5.0 - 1.4 * t, 8.0 - 2.4 * t, '@ink_fire', '@ink_fire')
    tail = through([up((0, 29.4, 13.2)), up((1.0 * math.sin(q), 30.6, 17.0)), up((2.4 * math.sin(q), 25.0, 21.4)), up((3.6 * math.sin(q - .6), 17.4, 23.4))], 6)
    m.tube('tail', tail, lambda t: 1.5 - .9 * t, 'hide', 5)
    for i in range(4):
        d = unit(V((.35 * (i - 1.5), -1, .5)))
        m.panel(f'brush{i}', tail[3 + (i > 1)] + d * 4.2, -d, (1 if i % 2 else .3, 0, 1 if i % 2 == 0 else -.3), 5.6, 11, ('@ink_fire', 0, 0, 1, 1), '@ink_fire')
    for s in (-1, 1):
        for front in (0, 1):                                                                       # it trots: legs in diagonal pairs
            ph = q + (0 if (s > 0) == bool(front) else math.pi)
            step, lift = 6.2 * math.sin(ph), max(0, math.cos(ph))
            if front:
                hip = up((s * 3.9, 26.0, -8.6))
                knee = V((s * 4.5, 14.4 + 3.4 * lift, -10.6 - step * .55 - 2.6 * lift))
                foot = V((s * 4.5, 2.0 + 5.0 * lift, -8.8 - step + 2.4 * lift))
                m.tube(f'fore{s}', through([hip + (0, 1.6, .6), (hip + knee) / 2 + (s * .5, 0, .2), knee], 4), lambda t: 3.2 - 1.6 * t, '@demon_hide', 7)
                ball(m, f'knee{s}', knee, 1.75, 'hide_light', 7, 4)
                m.tube(f'shin{s}', [knee, (knee + foot) / 2 + (0, 0, .5), foot], lambda t: 1.5 - .3 * t, '@demon_hide', 6)
                claws(m, f'paw{s}', foot + (0, -.6, -.2), (0, -.55 + .3 * lift, -1), (0, 1, -.3), 3, 3.4, 1.15, 'hide', .36, .5)
                m.fang(f'spur{s}', foot + (0, .4, 1.0), (0, -.2, 1), 2.2, .9, '@thorn_bone', parts=1)
            else:
                hip = up((s * 3.6, 25.6, 9.4))
                knee = V((s * 5.0, 17.4 + 1.6 * lift, 6.8 - step * .4 - 1.4 * lift))
                hock = V((s * 4.6, 10.0 + 3.2 * lift, 13.0 - step * .75 + .8 * lift))
                foot = V((s * 4.5, 1.8 + 4.2 * lift, 10.4 - step + 2.6 * lift))
                m.tube(f'thigh{s}', through([hip + (0, 1.6, 0), (hip + knee) / 2 + (s * .9, 0, -.4), knee], 4), lambda t: 4.0 - 1.9 * t, '@demon_hide', 7)
                m.tube(f'shank{s}', through([knee, (knee + hock) / 2, hock], 3), lambda t: 2.1 - .9 * t, '@demon_hide', 6)
                m.tube(f'cannon{s}', [hock, (hock + foot) / 2, foot], lambda t: 1.25 + .1 * t, '@demon_hide', 6)
                for k in (-1, 1):
                    m.fang(f'hoof{s}{k}', foot + (k * .7, .3, .7), (k * .06, -1, -.55 + .4 * lift), 2.9, 1.8, '@thorn_hoof', (0, .4, -.4), 2)
                for k in (-1, 1):
                    m.panel(f'fetlock{s}{k}', foot + (0, 1.4, 1.4), (0, 1, .2), (.8 * k, 0, .6), 2.8, 4.6, ('@ink_fire', 0, .12, 1, 0), ('@ink_fire', 0, .12, 1, 0))
    if harness:                                                                                    # chestnut leather, brass, a collar of iron
        ring = [up(V((-math.sin(a) * 6.0, 28.6 + math.cos(a) * 7.2, -10.4 - 1.8 * math.cos(a)))) for a in np.linspace(0, TAU, 15)]
        m.tube('collar', ring, 1.15, 'old_iron_dark', 6, ends=False)
        for i in range(7):
            p = ring[2 * i]
            m.fang(f'stud{i}', p, unit(p - up((0, 28.6, -9))), 2.6, 1.0, '@thorn_iron', parts=1)
        for j, (z, ry, rx) in enumerate(((-3.2, 6.7, 5.4), (6.0, 6.2, 5.4))):
            belt = [up(V((-math.sin(a) * rx, 26.0 + math.cos(a) * ry * (.96 if math.cos(a) < 0 else .9), z))) for a in np.arange(12) * TAU / 12]
            belt2 = [p + (0, 0, 1.7) for p in belt]
            m.skin(f'belt{j}', [belt, belt2], 'leather', flip=False, back='leather')
        for s in (-1, 1):
            m.slab(f'trace{s}', up((s * 6.0, 26.4, -9.6)), up((s * 5.8, 25.0, 17.6)), 1.3, .5, (s, 0, 0), 'leather')
            ball(m, f'boss{s}', up((s * 6.0, 26.6, -2.4)), 1.0, 'brass', 6, 3)


@higher
def demon():
    def build(m, f):
        _demon(m, f * TAU / 4)
    return frames('one of the pair of black demons, 58 high to its horns, 46 long, its front to the north: a horse that is none, with a horned skull, a mane of black flame, claws before and hooves behind, in harness. '
                  '0 .. 4 it trots (4 is 0 again). .frames(5).smooth(). Pivot 8,0,8', 5, build)


# the carriage: where the four sit (the middle of each seat, in pixels: 16 are a block; the front is -Z, +X its own left)
SEATS = [(x, 19.0, z) for z in (-4.0, 13.0) for x in (6.4, -6.4)]
AXLES = {'front': (15.4, 9.0, -17.0), 'back': (16.6, 13.0, 15.0)}                                     # x, height, z; the height is the radius of the wheel


def _wheel(m, r, spokes):
    """Lies round x at 8, 8, 8: it turns with .pitch()."""
    c = V((0, 8, 0))
    at = lambda a, k, x=0.0: c + V((x, math.cos(a) * k, math.sin(a) * k))
    n = 18
    for i in range(n):
        a, b = i * TAU / n, (i + 1) * TAU / n
        m.slab(f'rim{i}', at(a, r - .9), at(b, r - .9), 1.7, 1.8, (1, 0, 0), 'lacquer', ext=.18)
        m.slab(f'tyre{i}', at(a, r - .06), at(b, r - .06), 1.9, .5, unit(at((a + b) / 2, 1) - c), 'old_iron', ext=.12)
    for i in range(spokes):
        a = i * TAU / spokes
        m.slab(f'spoke{i}', at(a, r - 1.4), at(a, 1.4), 1.0, .9, (1, 0, 0), 'lacquer')
        m.slab(f'ring{i}', at(a, r * .62 + .5), at(a, r * .62 - .5), 1.4, 1.3, (1, 0, 0), 'brass')
    with m.turned(place((0, 0, 0), z=90, about=(0, 8, 0))):
        lathe(m, 'hub', [(1.0, 10.8), (2.0, 10.2), (2.2, 8.8), (2.7, 8.0), (2.2, 7.2), (2.0, 5.8), (1.0, 5.2)], 'brass', 9)
        lid(m, 'cap', (0, 10.8, 0), 1.0, 'gold', segs=8)
        lid(m, 'cap2', (0, 5.2, 0), 1.0, 'gold', (0, -1, 0), 8)


@higher
def carriage_wheel_back():
    m = Thing('a hind wheel of the black carriage, 26 across, standing, its axle along x: it rolls with .pitch(). Pivot 8,8,8')
    _wheel(m, 13.0, 12)
    return m


@higher
def carriage_wheel_front():
    m = Thing('a front wheel of the black carriage, 18 across, standing, its axle along x: it rolls with .pitch(). Pivot 8,8,8')
    _wheel(m, 9.0, 10)
    return m


def _bench(m, name, z):
    m.brick(name + '_box', (-12.6, 12.6, z - 4.6), (12.6, 16.6, z + 4.8), 'lacquer', skip=('down',))
    for i in range(6):                                                                             # buttoned cushions
        x = -10.5 + 4.2 * i
        m.brick(f'{name}_c{i}', (x - 2.05, 16.4, z - 5.2), (x + 2.05, 19.0, z + 4.4), 'velvet')
        for r in range(2):
            m.slab(f'{name}_b{i}{r}', (x, 28.6 - 4.8 * r, z + 7.2 - .5 * r), (x, 23.9 - 4.8 * r, z + 6.4 - .5 * r), 4.1, 2.0, (0, .1, -1), 'velvet')
            ball(m, f'{name}_k{i}{r}', (x + 2.1, 26 - 4.8 * r, z + 5.6 - .4 * r), .5, 'brass', 5, 3)
    m.tube(name + '_rail', [(-13.4, 28.4, z + 7.6), (-7, 29.4, z + 7.8), (0, 30.4, z + 7.9), (7, 29.4, z + 7.8), (13.4, 28.4, z + 7.6)], .85, 'lacquer', 6)
    m.panel(name + '_back', (0, 23.4, z + 8.3), (0, 1, .1), (0, 0, 1), 26, 11.6, ('@coach_door', 0, .3, 1, .7))


@higher
def carriage():
    def build(m, f):
        q = f * TAU / 2
        # the tub: low sides that swing up to the back and the front, so that everybody sees out over them
        side = [(-24.5, 30.0), (-21.0, 23.4), (-14.0, 20.4), (-2.0, 20.0), (8.0, 21.0), (17.0, 24.8), (24.0, 31.6)]
        for s in (-1, 1):
            top, mid, low = [], [], []
            for z, y in side:
                t = (z + 24.5) / 48.5
                b = math.sin(t * math.pi)
                top.append(V((s * (13.0 + 1.0 * b), y, z)))
                mid.append(V((s * (13.8 + 1.6 * b), (y + 11) / 2, z * .97)))
                low.append(V((s * (11.6 + .8 * b), 13.4 - 3.6 * b, z * .88)))
            grid = [top, mid, low]
            m.skin(f'side{s}', grid, 'lacquer', closed=False, back='velvet_black', flip=s > 0, lap=1.05)
            m.tube(f'edge{s}', through(top, 9), .8, 'brass', 5, ends=True)
            m.panel(f'arms{s}', (s * 15.8, 16.0, 1.4), (0, 1, 0), (s, -.02, 0), 14.6, 8.8, '@coach_door')          # its arms on the door
            m.slab(f'handle{s}', (s * 16.4, 17.4, 9.4), (s * 16.4, 17.0, 11.6), .7, .6, (s, 0, 0), 'gold')
            m.slab(f'step{s}', (s * 15.4, 8.2, 1.4), (s * 18.6, 8.2, 1.4), 7.0, .7, (0, 1, 0), 'old_iron_dark')
            for z in (-1.4, 4.2):
                m.slab(f'stepbar{s}{z}', (s * 14.2, 12, z), (s * 17.8, 8.2, z), .7, .7, (0, 0, 1), 'old_iron_dark')
        m.brick('floor', (-12.4, 11.6, -21), (12.4, 12.8, 21), 'lacquer')
        m.brick('floor_in', (-12.2, 12.7, -20.6), (12.2, 13.0, 20.6), 'velvet_black')
        m.panel('front', (0, 21.0, -23.4), (0, 1, -.34), (0, .1, -1), 26.4, 18.0, '@coach_door', 'velvet_black')
        m.panel('rear', (0, 22.0, 23.0), (0, 1, .3), (0, .1, 1), 26.4, 20.0, '@coach_door', 'velvet_black')
        for e, z in ((-1, -23.9), (1, 23.7)):
            m.tube(f'lip{e}', [(-13.4, 30.2 + (e > 0) * 1.6, z), (0, 31.4 + (e > 0) * 1.6, z + e * .6), (13.4, 30.2 + (e > 0) * 1.6, z)], .85, 'brass', 5)
        _bench(m, 'one', -4.0)
        _bench(m, 'two', 13.0)
        # four thin posts, a roof like a hearse, curtains tied to the posts: the riders look out between them
        for s in (-1, 1):
            for e, z in ((-1, -21.6), (1, 21.8)):
                y0 = 24.0 if e < 0 else 28.0
                lathe(m, f'post{s}{e}', [(.75, 52), (.7, 44), (1.15, 42.6), (.7, 41.4), (.7, 34), (1.2, 32.4), (.8, 31), (.95, y0)], 'lacquer', 6, cx=s * 13.0, cz=z)
                ball(m, f'knob{s}{e}', (s * 13.0, 42.6, z), 1.2, 'gold', 6, 3, tall=.6)
                sway = .5 * math.sin(q + s + e)
                c0, c1 = V((s * 13.2, 50.6, z - e * .4)), V((s * 13.2, 26.6, z - e * .4))              # one along the side, one across
                g = [[V((s * (13.6 + (.8 * math.sin(k * 3) + sway) * t), 50.6 - 23.4 * t, z - e * (k * 5.2))) for k in (0, .5, 1)] for t in (0, .33, .58, .8, 1)]
                m.flap(f'curt{s}{e}', g, '@curtain_left', back='@curtain_left' if False else (lambda r, c: ('@curtain_left', c / 2, r / 4, (c + 1) / 2, (r + 1) / 4)), flip=(s * e) > 0)
                g = [[V((s * (12.8 - k * 4.6), 50.6 - 23.4 * t, z + e * .3 * math.sin(k * 5) + sway * .6 * t)) for k in (0, .5, 1)] for t in (0, .33, .58, .8, 1)]
                m.flap(f'curx{s}{e}', g, '@curtain_left', back=lambda r, c: ('@curtain_left', c / 2, r / 4, (c + 1) / 2, (r + 1) / 4), flip=(s * e) < 0)
                m.fang(f'plume{s}{e}', (s * 14.2, 55.4, z + e * .6), (s * .3, 1, e * .3), 5.8, 1.7, '@thorn_iron', (-s * .8, 0, -e * .8), 3)
        roof = [[V((-math.sin(a) * rx * (1 if abs(math.sin(a)) < .72 else .96), y, -math.cos(a) * rz)) for a in np.arange(16) * TAU / 16 + TAU / 32] for rx, rz, y in ()] or None
        rows = ((2.2, 4.0, 62.2), (8.0, 15.5, 60.8), (13.4, 22.6, 56.8), (15.4, 25.0, 53.2), (15.6, 25.2, 51.4))
        ring = []
        for rx, rz, y in rows:                                                                     # a rounded box, twelve points round it
            k = .82 if y < 61 else .7
            pts = [(-k, 1), (-1, k), (-1, 0), (-1, -k), (-k, -1), (0, -1.0), (k, -1), (1, -k), (1, 0), (1, k), (k, 1), (0, 1.0)]
            pts = pts[4:] + pts[:4]                                                                # begins before, on its right...
            ring.append([V((x * rx, y, z * rz)) for x, z in pts][::-1])
        m.skin('roof', ring, lambda r, c: '@coach_trim' if r == 3 else 'lacquer', back='velvet_black')
        m.panel('ceiling', (0, 53.0, 0), (0, 0, -1), (0, -1, 0), 29, 48, 'velvet_black')
        lathe(m, 'urn', [(.4, 72.4), (1.0, 71.2), (2.4, 69.2), (3.0, 66.6), (2.3, 64.4), (1.2, 63.2), (3.2, 61.6)], 'brass', 9)                       # an egg in a nest of iron on top
        _egg(m, (0, 67.0, 0))
        for i in range(14):
            a = i * TAU / 14
            z, x = -math.cos(a) * 24.6, math.sin(a) * 15.0
            if abs(x) > 13 or abs(z) > 22:
                m.fang(f'crest{i}', (x, 53.4, z), (x * .02, 1, z * .012), 3.2, 1.4, '@thorn_iron', parts=1)
        for s in (-1, 1):                                                                          # the drape under the roof
            for e in (0, 1):
                z0 = -24.0 + 24.0 * e
                m.panel(f'pel{s}{e}', (s * 15.2, 49.0, z0 + 12), (0, 1, 0), (s, 0, 0), 24, 5.0, '@pelmet', '@pelmet')
        for e in (-1, 1):
            m.panel(f'pelx{e}', (0, 49.0, e * 24.8), (0, 1, 0), (0, 0, e), 29, 5.0, '@pelmet', '@pelmet')
        # what carries it
        for s in (-1, 1):
            m.tube(f'spring{s}', through([(s * 10.5, 8.8, -17.0), (s * 11.4, 6.4, -9), (s * 11.6, 6.8, 2), (s * 11.0, 9.4, 15.0), (s * 9.8, 15.6, 24.6), (s * 9.0, 20.5, 25.0)], 12), .85, 'old_iron_dark', 5)
        for k, (x, y, z) in AXLES.items():
            m.slab(f'axle_{k}', (-x, y, z), (x, y, z), 1.9, 1.9, (0, 1, 0), 'old_iron_dark')
        m.root('pole', [(0, 9.4, -15), (0, 10.4, -26), (0, 15.0, -36), (0, 21.0, -50), (0, 25.0, -61)], 1.15, .9, 'lacquer', 6)
        m.slab('bar', (-15.0, 17.6, -34.4), (15.0, 17.6, -34.4), 1.3, 1.3, (0, 1, 0), 'lacquer')
        m.fang('tip', (0, 24.8, -60.6), (0, .7, -1), 4.0, 1.6, '@thorn_gold', parts=2)
        for s in (-1, 1):
            for k in (-1, 1):
                m.slab(f'trace{s}{k}', (s * 11.4 + k * 5.2, 17.6, -34.6), (s * 11.4 + k * 5.2, 23.6, -30.4 - 4), .7, .5, (0, 1, 0), 'leather')
            m.tube(f'rein{s}', through([(s * 2.4, 31.6, -23.6), (s * 4.6, 32.6, -36), (s * 9.0, 38.5, -52)], 5), .22, 'leather', 4, ends=False)
            # lamps on long arms, before the front posts
            m.tube(f'lamparm{s}', through([(s * 13.6, 33, -22.0), (s * 16.8, 32.4, -24.0), (s * 17.4, 36.0, -25.0)], 4), .45, 'brass', 5)
            lathe(m, f'lamp{s}', [(.3, 46.4), (1.0, 45.0), (2.6, 43.4), (2.7, 42.8)], 'brass', 6, cx=s * 17.4, cz=-25.0)
            lathe(m, f'glass{s}', [(2.1, 42.8), (2.2, 40.0), (1.6, 37.6)], 'lamp', 6, cx=s * 17.4, cz=-25.0)
            lathe(m, f'lampfoot{s}', [(1.9, 37.7), (1.8, 36.8), (.5, 35.4)], 'brass', 6, cx=s * 17.4, cz=-25.0)
            for i in range(3):
                a = i * TAU / 3
                m.slab(f'cage{s}{i}', (s * 17.4 + math.sin(a) * 2.5, 42.9, -25 - math.cos(a) * 2.5), (s * 17.4 + math.sin(a) * 1.9, 37.4, -25 - math.cos(a) * 1.9), .4, .4, (math.sin(a), 0, -math.cos(a)), 'brass')
    return frames('the black carriage of the Madame without its wheels and its demons, 52 long, 34 wide, 72 high, its pole to z -61: low sides, two benches of red velvet that both look ahead, a roof on four posts with '
                  'curtains tied to them, lamps. 0 .. 2: its curtains sway (2 is 0 again). .frames(3).smooth(). Pivot 8,0,8. Wheels: AXLES, demons: 11.4 to each side, 44 ahead, seats: SEATS', 3, build)


def _egg(m, at):
    lathe(m, 'egg', [(r * .34 * 1.0, at[1] + (y - 14) * .34) for r, y in ((1.2, 25.4), (5.6, 21.8), (7.6, 14.2), (6.0, 6.8), (1.6, 3.4))], 'eggshell', 8, cx=at[0], cz=at[2])


@higher
def lamp_light():
    m = Thing('the light of a lamp, 24 wide, to every side. White: tint it. .unshaded().seeThrough(). Pivot 8,8,8')
    for i, n in enumerate(((0, 0, -1), (1, 0, 0), (.02, 1, .02))):
        m.panel(f'h{i}', (0, 8, 0), (0, 1, 0) if i < 2 else (0, 0, 1), n, 24, 24, '@halo', '@halo')
    m.stand('s', '@star', (0, 8, 0), 15, 15)
    return m


@higher
def wheel_track():
    m = Thing('a burnt track of a wheel, 16 long, 3 wide, lying to the front. .seeThrough(). Pivot 8,0,8')
    m.panel('t', (0, .12, -8), (1, 0, 0), (0, 1, 0), 16, 4, '@track_fire')
    return m


# ------------------------------------------------------------------ the Death Knight

@higher
def death_knight():
    def build(m, f):
        q = f * TAU / 4
        bob = .45 * math.cos(2 * q)
        up = lambda p: V((p[0], p[1] + bob, p[2]))
        body = [((0, 36.0, .2), 3.2, 2.6), ((0, 34.8, 0), 6.0, 3.8), ((0, 31.4, -.6), 6.8, 4.9), ((0, 27.2, -.4), 5.9, 4.4), ((0, 23.8, .1), 4.6, 3.5)]
        m.skin('cuirass', [[up(V(c) + (-math.sin(a) * rx, 0, -math.cos(a) * rz)) for a in np.arange(12) * TAU / 12] for c, rx, rz in body], '@old_plate')
        for i, (y, rx) in enumerate(((23.6, 5.0), (21.6, 5.7), (19.6, 6.3))):                      # hoops of a skirt
            lathe(m, f'hoop{i}', [(rx - .3, y + 1.5 + bob), (rx + .3, y - .9 + bob)], '@old_plate', 12, squash=.76)
        for i in range(5):                                                                         # an old wound in the plate a root has grown through
            a = -.5 + .32 * i
            m.root(f'grow{i}', [up((-3.0 + .3 * i, 31.6 - .7 * i, -4.6)), up((-3.6 - .6 * i, 33 - 2.0 * i, -6.0)), up((-5.4 - .4 * i, 30.4 - 2.6 * i, -4.6 + .5 * i))], .5, .14, '@root_pale', 4)
        cape = []                                                                                  # a cloak that was white once
        for r in range(8):
            t = r / 7
            cape.append([up(V((-math.sin(a) * (6.4 + 3.4 * t) * (1 + .07 * math.sin(a * 9 + q) * t), 36.0 - 32.0 * t, -math.cos(a) * (3.8 + 2.6 * t) + 1.0 + 3.4 * t * t + 1.2 * math.sin(q - t * 3) * t))) for a in np.linspace(1.35, TAU - 1.35, 13)])
        m.flap('cape', cape, '@pale_cloak', back=lambda r, c: ('@pale_cloak', 1 - c / 12, r / 7, 1 - (c + 1) / 12, (r + 1) / 7))
        for s in (-1, 1):
            for i in range(3):
                with m.turned(place(up((s * (6.2 + .9 * i), 35.0 - 1.5 * i, 0)), z=s * (-22 - 16 * i))):
                    lathe(m, f'paul{s}{i}', [(1.2, 2.2), (3.2, 1.5), (4.2 - .3 * i, -.7)], '@old_plate', 9)
            m.fang(f'spike{s}', up((s * 7.4, 36.6, 0)), (s * .6, 1, .1), 4.4, 1.5, '@thorn_iron', (s * -.6, 0, 0), 2)
            m.fang(f'spikeb{s}', up((s * 8.8, 35.2, .4)), (s * 1, .6, .2), 3.0, 1.2, '@thorn_iron', parts=1)
            ph = q + (0 if s > 0 else math.pi)
            step, lift = 4.4 * math.sin(ph), 2.0 * max(0, math.cos(ph))
            hip, foot = up((s * 2.8, 20.4, .2)), V((s * 3.4, 1.6 + lift, .6 - step))
            knee = (hip + foot) / 2 + (s * .5, .6, -2.6 - .3 * lift)
            m.tube(f'thigh{s}', [hip, (hip + knee) / 2, knee], lambda t: 2.8 - .7 * t, '@old_plate', 7)
            lathe(m, f'poleyn{s}', [(.8, knee[1] + 2.2), (2.3, knee[1] + 1.0), (2.4, knee[1] - .8), (1.7, knee[1] - 1.9)], '@old_plate', 7, cx=knee[0], cz=knee[2] - .5)
            m.fang(f'kneespike{s}', knee + (0, .4, -2.4), (0, .7, -1), 2.2, 1.1, '@thorn_iron', parts=1)
            m.tube(f'greave{s}', [knee, (knee + foot) / 2, foot + (0, .6, 0)], lambda t: 2.0 + .35 * math.sin(t * math.pi), '@old_plate', 7)
            for i in range(3):
                m.brick(f'sabaton{s}{i}', foot + (-1.6 + .2 * i, -1.6, -1.6 - 1.7 * i), foot + (1.6 - .2 * i, 1.4 - .75 * i, 1.4 - 1.7 * i), 'old_iron')
        ph = math.sin(q)
        # its left arm swings, its right hand drags the sword
        sh, el, ha = up((7.4, 33.6, 0)), up((9.8, 26.6, 1.2 + 1.6 * ph)), up((8.8, 20.0, -2.6 + 3.0 * ph))
        sr, er, hr = up((-7.4, 33.6, 0)), up((-10.0, 26.8, -.8 - .5 * ph)), up((-9.4, 21.6, -5.2 - .6 * ph))
        for tag, a, b, c in (('l', sh, el, ha), ('r', sr, er, hr)):
            m.tube(f'arm{tag}', [a, (a + b) / 2, b], lambda t: 2.0 - .3 * t, 'old_iron_dark', 7)
            ball(m, f'elbow{tag}', b, 1.95, 'old_iron', 7, 4)
            m.tube(f'vam{tag}', [b, (b + c) / 2, c], lambda t: 1.7 + .55 * math.sin(t * 2.6), '@old_plate', 7)
            lathe(m, f'cuff{tag}', [(2.7, c[1] + 2.0), (1.6, c[1] - .4)], '@old_plate', 7, cx=c[0], cz=c[2])
            way = unit(c - b)
            for i in range(4):
                d = V((0, 0, 1)) * (i - 1.5) * .8 if tag == 'l' else V((1, 0, 0)) * (i - 1.5) * .8
                m.slab(f'fin{tag}{i}', c + way * 3.0 + d, c + d * .9, .72, .8, (1, 0, 0), 'old_iron')
        way = unit(V((-.12, -.46, .88)))                                                           # behind it, its point in the ground
        grip = hr + unit(hr - er) * 1.8
        m.slab('hilt', grip - way * 4.6, grip + way * 3.0, 1.0, 1.0, (1, 0, 0), 'leather')
        ball(m, 'pommel', grip - way * 5.2, 1.2, 'old_iron', 7, 3)
        side = unit(np.cross(way, (0, 1, .4)))
        cross = grip + way * 3.4
        for s in (-1, 1):
            m.slab(f'guard{s}', cross, cross + side * s * 4.6 + way * 1.2, 1.2, 1.3, np.cross(way, side), 'old_iron')
            ball(m, f'guardknob{s}', cross + side * s * 5.0 + way * 1.3, .95, 'old_iron', 6, 3)
        for i, n in enumerate((np.cross(way, side), -np.cross(way, side))):
            m.panel(f'blade{i}', cross + way * 13.6 + n * .28, way, n, 4.4, 27, '@old_sword')
        # its head: a helm with a slit, the cold light in it, a crown somebody broke, a plume of black fire
        with m.turned(place((0, bob, 0), y=8 * math.sin(q * 1), x=3, about=(0, 37, 0))):
            m.tube('neck', [(0, 35, 0), (0, 38, 0)], 2.2, 'old_iron_dark', 7)
            helm = [(1.0, 47.6), (3.2, 46.6), (4.3, 44.0), (4.5, 41.4), (4.3, 38.8), (3.4, 36.8)]
            m.skin('helm', [[V((-math.sin(a) * r * .92, y, -math.cos(a) * r * 1.06 - (.9 if abs(math.sin(a)) < .3 and math.cos(a) > 0 else 0))) for a in np.arange(12) * TAU / 12] for r, y in helm], '@old_plate')
            lid(m, 'top', (0, 47.6, 0), 1.1, 'old_iron')
            m.panel('slit', (0, 42.3, -5.32), (0, 1, 0), (0, 0, -1), 3.4, 1.5, 'pitch')
            for s in (-1, 1):
                m.panel(f'slit{s}', (s * 2.9, 42.3, -4.52), (0, 1, 0), (s * .55, 0, -1), 3.4, 1.5, 'pitch')
                u0, u1 = (0, 1) if s < 0 else (1, 0)
                m.panel(f'eye{s}', (s * 1.9, 42.35, -5.2), (0, 1, 0), (s * .3, 0, -1), 2.6, 1.4, ('@eye_cold', u0, 0, u1, 1))
                m.slab(f'cheek{s}', (s * 1.0, 41.2, -5.5), (s * 2.6, 37.0, -4.6), 1.3, .7, (s * .4, 0, -1), 'old_iron')
            m.slab('nasal', (0, 45.4, -4.9), (0, 38.0, -5.9), 1.0, .9, (0, .1, -1), 'old_iron')
            for i in range(9):
                a = i * TAU / 9 + .1
                if i != 3:
                    m.fang(f'crown{i}', (math.sin(a) * 4.0, 44.8, -math.cos(a) * 4.4), (math.sin(a) * .25, 1, -math.cos(a) * .25), (3.6, 5.0, 2.0, 1, 4.4, 3.4, 5.2, 2.6, 4.6)[i], 1.35, '@thorn_gold', parts=1)
            for i in range(5):
                t = i / 4
                way = unit(V((0, .8 - .5 * t, .7 + .4 * t)))
                at = V((0, 47.4 - 5.0 * t * t, 1.0 + 4.4 * t))
                m.panel(f'plume{i}', at + way * 3.6, way, (1, 0, .2 * (-1) ** i), 5.4, 10 - 2.4 * t, '@ink_fire', '@ink_fire')
    return frames('the Death Knight of the old battle, 50 high, its front to the north: rusted plate roots have grown through, a crown with a tooth missing, a cloak that was white once, a great sword it drags behind. '
                  '0 .. 4 it walks (4 is 0 again). .frames(5).smooth(). Pivot 8,0,8', 5, build)


# ------------------------------------------------------------------ on a body: what got up again; what has slipped into one

@higher
def revenant():
    m = Thing('what is seen on somebody who got up again, for a body 32 high, its front to the north: roots over one shoulder and an arm, cushions of pale moss, bark over one side of the face, one glowing eye. Pivot 8,0,8')
    rnd = np.random.RandomState(9)
    for i in range(7):                                                                             # roots from the shoulder down across the breast and the back
        x0 = 7.4 - 1.0 * i
        front = i % 2 == 0
        z = -2.9 if front else 2.9
        pts = [(x0 * .9, 24.6, z * .3), (x0 * .8, 24.0, z), (x0 - 2.4 - rnd.rand() * 2, 18 - rnd.rand() * 2, z * 1.05), (x0 - 4.6 - rnd.rand() * 2, 12.6, z), (x0 - 4.6, 8 - rnd.rand() * 3, z * 1.05)]
        m.root(f'root{i}', pts, 1.0 - .08 * i, .2, '@root_pale' if i % 3 else '@root_skin', 5, n=6)
    for i in range(3):                                                                             # round its left arm
        a0 = i * 2.1
        m.root(f'arm{i}', [V((6.2 + 2.5 * math.sin(a0 + k * 1.1), 23.5 - 2.4 * k, -2.5 * math.cos(a0 + k * 1.1))) for k in range(6)], .7, .2, '@root_pale', 4, n=8)
    for i, (x, y, z, r) in enumerate(((5.6, 24.4, 0, 3.2), (2.6, 21.4, -2.4, 2.4), (-3.0, 15.4, -2.4, 2.2), (5.0, 19.0, 2.6, 2.8), (-1.6, 22.6, 2.4, 2.6), (3.2, 32.0, 1.2, 2.8), (-2.6, 6.8, -2.3, 1.9), (2.4, 9.6, 2.3, 2.0))):
        out = unit(V((x * .2, .5 if y > 23.5 else .1, z if abs(z) > 1 else 0)) + (0, .6 if y > 23.5 else 0, 0))
        ball(m, f'moss{i}', V((x, y, z)) - out * r * .35, r * .8, '@pale_moss', 7, 4, .2, i, .8)
        for k in range(3):
            m.leaf(f'tuft{i}{k}', V((x, y, z)) + out * r * .3, V((x, y, z)) + out * r * 1.0 + ((k - 1) * 1.2, -1.2 - rnd.rand(), 0), 1.2, out, '@pale_moss', parts=1)
    grid = [[V((x, y, -4.35 - .5 * math.sin((x + .6) / 5.4 * math.pi) - (.4 if 27 < y < 29 else 0))) for x in (-.6, 1.4, 3.2, 4.55)] for y in (32.4, 30.2, 28.0, 25.8, 24.2)]
    m.flap('bark', [r[::-1] for r in grid], '@bark_plate', back='bark_dark')
    m.panel('socket', (2.1, 28.2, -5.35), (0, 1, 0), (.1, 0, -1), 4.4, 4.0, '@socket')
    m.panel('eye', (2.1, 28.2, -5.6), (0, 1, 0), (.1, 0, -1), 3.0, 2.7, '@glow_eye')
    m.root('antler', [(3.4, 31.4, -.4), (5.4, 35.0, .2), (5.0, 38.4, .8), (6.8, 41.6, .4)], .95, .2, '@root_pale', 5, n=6)
    m.root('antler2', [(5.3, 36.0, .3), (7.6, 37.4, .2), (9.0, 40.0, -.4)], .6, .15, '@root_pale', 4)
    m.root('antler3', [(5.1, 38.6, .8), (3.4, 40.8, 1.0), (3.6, 43.0, 1.2)], .5, .12, '@root_pale', 4)
    m.leaf('last', (6.8, 41.4, .4), (8.6, 40.0, .2), 1.7, (0, 1, -.4), '@leaf_dead', parts=1)
    for i in range(4):
        m.root(f'foot{i}', [(-2 + i * 1.3, 6 - i, -2.4 + (i % 2) * 4.8), (-2.6 + i * 1.6, 3, -3.0 + (i % 2) * 6), (-4 + i * 2.6, .2, -4.4 + (i % 2) * 8.6)], .6, .15, '@root_pale', 4)
    return m


@higher
def possession():
    def build(m, f):
        q = f * TAU / 4
        w = math.sin(q)
        grid = []                                                                                  # smoke pours out of its back, a face looks over its shoulder
        for r in range(6):
            t = r / 5
            grid.append([V((-math.sin(a) * (3.4 + 3.0 * math.sin(t * 2.6)) + 1.4 * w * (1 - t), 43 - 26 * t, 6.4 - 2.2 * t - math.cos(a) * (2.2 + .8 * t))) for a in np.arange(12) * TAU / 12])
        m.skin('smoke', grid, '@smoke_rag')
        with m.turned(place((1.2 * w, .6 * math.cos(q), 0), z=-10 + 4 * w, y=-6, about=(0, 38, 2))):
            g = []
            for r in range(5):
                v = r / 4
                g.append([V((-(u - .5) * 9.0 - 2.6, 46.0 - 12.6 * v, 1.9 - 2.4 * math.cos((u - .5) * 2.7) - .9 * math.sin(v * math.pi))) for u in np.linspace(0, 1, 5)])
            m.flap('face', g, '@mask_wail', back=lambda r, c: ('@mask_in', (c + 1) / 4, r / 4, c / 4, (r + 1) / 4))
        for s in (-1, 1):                                                                          # its hands lie on the shoulders, thin as strings of a puppet
            pts = through([(s * 3.4, 30, 5.6), (s * 7.6, 30.4 + .5 * w, 4.4), (s * 7.2, 26.8, -.2)], 5)
            g = [[p + V((0, 1.1, 0)), p + V((s * .7, 0, 0)), p + V((0, -1.6 - 2.6 * math.sin(k / 5 * math.pi), .8))] for k, p in enumerate(pts)]
            m.flap(f'arm{s}', g, '@smoke_sleeve', back='@smoke_sleeve', flip=s < 0)
            for i in range(4):
                a = V((s * (7.4 - 1.5 * i), 25.4, -.4))
                m.leaf(f'fing{s}{i}', a, a + (s * -.4, -4.6 - (i % 2) + .5 * w, -2.8), 1.7, (0, .3, -1), '@smoke_end', bend=1.4, parts=2, fold=14)
        for i in range(5):
            a = (i - 2) * .5
            root = V((math.sin(a) * 4, 22, 5.0))
            m.leaf(f'end{i}', root, root + (math.sin(a) * 6 + 1.4 * math.sin(q + i), -12 - 2 * (i % 2), 4 + math.cos(q + i)), 3.4, (math.sin(a), 0, 1), '@smoke_end', bend=1.2 * math.sin(q + i), parts=2, fold=10)
    return frames('the evil spirit in somebody, for a body 32 high: smoke out of the back, a wailing mask over the head, hands of smoke on both shoulders. 0 .. 4 it sways (4 is 0 again). .frames(5).smooth().seeThrough(). Pivot 8,0,8', 5, build)


# ------------------------------------------------------------------ their doors

@higher
def door_devil():
    def build(m, f):
        t = (0, .55, 1.0)[f]
        m.panel('pit', (0, .1, 0), (0, 0, -1), (0, 1, 0), 34 * max(.05, t), 34 * max(.05, t), '@ember_pit')
        rnd = np.random.RandomState(4)
        for i in range(13):                                                                        # slabs of ground that stand up round it
            a = i * TAU / 13 + rnd.rand() * .2
            d = V((math.cos(a), 0, math.sin(a)))
            r = 14 + 1.6 * rnd.rand()
            tilt = math.radians((62 + 22 * rnd.rand()) * t)
            way = d * math.cos(tilt) + V((0, 1, 0)) * math.sin(tilt)
            long = 5.4 + 3.6 * rnd.rand()
            side = np.cross((0, 1, 0), d)
            c = d * r + way * long / 2
            m.panel(f'slab{i}', c + (0, -1.2 * (1 - t), 0), way, unit(np.cross(way, side)), 5.6 + 1.8 * rnd.rand(), long, 'char', 'char', 1.7, 'ember' if i % 3 else 'char')
        for i in range(9):
            a = i * TAU / 9
            r = 8.5 + 2.5 * (i % 2)
            m.panel(f'fire{i}', (math.cos(a) * r, 7.0 * t - .5, math.sin(a) * r), (0, 1, 0), (math.cos(a + .5), 0, math.sin(a + .5)), 7.5 * max(.05, t), (17 - 4 * (i % 3)) * max(.05, t), '@ember_lick', '@ember_lick')
    return frames('the ground breaks open over fire, 38 wide: slabs stand up round a pit. 0 whole .. 2 open. .frames(3).smooth(). Pivot 8,0,8', 3, build)


@higher
def door_gate():
    def build(m, f):
        t = (0, .5, 1.0)[f]
        for s in (-1, 1):
            m.tube(f'post{s}', [(s * 17.2, 0, 0), (s * 17.2, 20, 0), (s * 17.2, 40, 0)], 1.7, 'old_iron_dark', 6)
            lathe(m, f'cap{s}', [(.3, 47), (1.6, 44.6), (2.5, 41.6), (2.0, 39.6)], 'old_iron_dark', 7, cx=s * 17.2)
            curved(m, f'horn{s}', [(s * 17.2, 44, 0), (s * 21, 49, 0), (s * 19, 55, .5), (s * 14, 57, .5)], 1.4, n=7)
            a = math.radians(108 * t)
            way = V((-s * math.cos(a), 0, math.sin(a)))
            nrm = V((math.sin(a) * -s, 0, -math.cos(a)))
            for k in range(2):
                part = (.5 * k, .5 * k + .5)
                c = V((s * 16.0, 20.5, 0)) + way * (4 + 8 * k)
                u = part if s < 0 else (1 - part[0], 1 - part[1])
                look = ('@iron_leaf', part[0], 0, part[1], 1)
                m.panel(f'leaf{s}{k}', c, (0, 1, 0), nrm, 8.05, 40, look if s > 0 else ('@iron_leaf', part[1], 0, part[0], 1), ('@iron_leaf', part[1], 0, part[0], 1) if s > 0 else look)
        for i in range(6):
            m.panel(f'fire{i}', ((i - 2.5) * 5.6, 5.4, .8 * (-1) ** i), (0, 1, 0), (.2 * (-1) ** i, 0, 1), 8, 14 + 3 * (i % 2), '@ink_fire', '@ink_fire')
        m.tube('lintel', [(-17.2, 40.4, 0), (-9, 44.4, 0), (0, 46, 0), (9, 44.4, 0), (17.2, 40.4, 0)], 1.3, 'old_iron_dark', 6)
    return frames('an iron gate with horns on its posts, 40 wide, 57 high, black flame along its foot; it swings open to the back (south). 0 shut .. 2 open. .frames(3).smooth(). Pivot 8,0,8', 3, build)


@higher
def door_shroud():
    def build(m, f):
        t = (0, .35, .75, 1.0)[f]
        rows = []
        for r in range(8):                                                                         # a cloth on the ground that something lifts in its middle
            k = r / 7
            rad0, rad1 = 1.0 + 15 * k, (1.6, 3.6, 5.0, 5.4, 5.6, 6.0, 7.2, 9.0)[r]
            y0, y1 = .3 + .5 * math.sin(k * 9), 44 * (1 - k) ** 1.0
            rows.append([V((-math.sin(a) * (rad0 + (rad1 - rad0) * t) * (1 + .10 * math.sin(5 * a + r) * k), y0 + (y1 - y0) * t * (1 - .15 * k), -math.cos(a) * (rad0 + (rad1 - rad0) * t) * (1 + .10 * math.cos(4 * a + r) * k))) for a in np.arange(14) * TAU / 14])
        m.skin('cloth', rows, '@shroud', back='shroud_dark', lap=1.05)
        lid(m, 'top', rows[0][0] * 0 + (0, rows[0][0][1], 0), 1.0 + .6 * t, 'shroud_dark')
    return frames('a shroud lies on the ground, 32 wide; something in its middle gets up, to 44 high. 0 flat .. 3 it stands. .frames(4).smooth().seeThrough(). Pivot 8,0,8', 4, build)


@higher
def door_sky():
    def build(m, f):
        t = (.05, .6, 1.0)[f]
        m.panel('sky', (0, 8, 0), (0, 0, -1), (0, -1, 0), 44 * t, 44 * t, '@night_sky', '@night_sky')
        rnd = np.random.RandomState(5)
        for i in range(15):                                                                        # the edge of the sky, turned back like a torn paper
            a = i * TAU / 15 + rnd.rand() * .2
            d = V((math.cos(a), 0, math.sin(a)))
            root = V((0, 8, 0)) + d * 18.6 * t
            tip = root + d * (3.6 + 2.4 * rnd.rand()) * t + (0, -(2.6 + 4 * rnd.rand()) * t, 0)
            m.leaf(f'rim{i}', root, tip, 7.6 * t, (0, 1, 0) if i % 2 else (.1, 1, .1), '@sliver_night', bend=1.0 * t, parts=2, fold=8)
        for i in range(7):
            a = i * 2.4
            r = (3 + 1.9 * i) * t
            m.panel(f'fall{i}', (math.cos(a) * r, 8 - (7 + 2.4 * (i % 3)) * t, math.sin(a) * r), (0, 1, 0), (math.cos(a), 0, math.sin(a)), 1.5 * t, 14 * t, '@star_fall', '@star_fall')
    return frames('the sky is torn open, 48 wide, seen from below: the night behind it, stars run out of it. 0 a slit .. 2 open. .frames(3).smooth().unshaded().seeThrough(). Pivot 8,8,8', 3, build)


@higher
def star_ring():
    m = Thing('a ring of small stars round somebody, 28 wide, one part higher than the other; turn it with .spin(). White: tint it. .unshaded().seeThrough(). Pivot 8,8,8')
    n = 18
    for k, (r, tilt, y) in enumerate(((13.5, 1, 0), (10.5, -1, 2.0))):
        rows = []
        for v in (0, 1):
            rows.append([V((-math.sin(a) * r, 8 + y + 2.6 * tilt * math.sin(a + k) + (1.9 - 3.8 * v), -math.cos(a) * r)) for a in np.arange(n) * TAU / n])
        m.skin(f'ring{k}', rows, lambda r_, c: ('@star_dust', c / n, 0, (c + 1) / n, 1), back=True)
    return m


@higher
def star_arm():
    def build(m, f):
        t = (.05, .55, 1.0)[f]
        rise = grown(through([(0, -1, 0), (1.6, 9, .6), (-1.0, 19, -.4), (2.4, 28, -1.0), (7.6, 32, -2.0), (9.6, 28.4, -2.4), (7.2, 26.6, -2.0)], 14), t)
        m.tube('arm', rise, lambda q: 2.4 * (1 - q) ** .7 + .25, '@cosmos_arm', 7, up=(0, 0, 1))
    return frames('one arm of night that comes out of the ground and bends over to its left (+x), 32 high. 0 .. 2 grown. .frames(3).smooth(). Pivot 8,0,8', 3, build)


@higher
def old_field():
    def build(m, f):
        t = (0, .6, 1.0)[f]
        y = lambda v: v * t - 3 * (1 - t)
        for i, (x, z, lean, turn_) in enumerate(((6.4, 2.2, 14, 20), (-7.0, 1.0, -20, -30))):       # what lay there with them comes up too
            with m.turned(place((x, -24 * (1 - t), z), z=lean, y=turn_)):
                m.panel(f'sword{i}', (0, 8.4, .2), (0, -1, 0), (0, 0, -1), 4.0, 19, '@old_sword', '@old_sword')
                m.slab(f'hilt{i}', (0, 23, .2), (0, 18, .2), .9, .9, (0, 0, -1), 'leather')
                m.slab(f'guard{i}', (-4, 18.2, .2), (4, 18.2, .2), 1.1, 1.2, (0, 1, 0), 'old_iron')
        with m.turned(place((0, -30 * (1 - t), 6), z=-7)):
            m.slab('pole', (0, 40, 0), (0, 0, 0), .9, .9, (0, 0, -1), 'twig')
            m.fang('point', (0, 39.6, 0), (0, 1, 0), 4.6, 1.8, '@thorn_iron', parts=2)
            m.slab('bar', (-6.6, 37, -.5), (6.6, 37, -.5), .7, .7, (0, 0, -1), 'twig')
            g = [[V((x, 36.8 - 19 * v, -.9 + 1.2 * math.sin(v * 5 + x * .3) * v)) for x in (6, 2, -2, -6)] for v in np.linspace(0, 1, 5)]
            m.flap('flag', g, '@old_banner', back='@old_banner' if False else (lambda r, c: ('@old_banner', (c + 1) / 3, r / 4, c / 3, (r + 1) / 4)))
        with m.turned(place((3.4, 5.0 * t - 5, -5.4), x=-58, y=24)):
            lathe(m, 'shield', [(.4, 1.9), (2.6, 1.6), (5.2, .7), (5.8, 0)], '@old_plate', 10)
        with m.turned(place((-5.0, 3.0 * t - 5, -4.6), z=34, y=30)):
            lathe(m, 'helm', [(.8, 5.2), (2.8, 4.2), (3.4, 2.0), (3.3, -.6)], '@old_plate', 9)
            m.panel('dark', (0, 1.4, -3.55), (0, 1, 0), (0, 0, -1), 3.6, 1.0, 'pitch')
        for i in range(10):
            a = i * TAU / 10
            m.panel(f'clod{i}', (math.cos(a) * 9.6, y(1.2), math.sin(a) * 9.0), unit((-math.cos(a), .9, -math.sin(a))), (math.cos(a), .7, math.sin(a)), 4.4, 4.6, 'ash_dark', 'ash_dark', 1.2, 'ash')
    return frames('what lay in the field with the dead comes up: two swords, a torn banner, a shield, a helm; 28 wide, 44 high. 0 under the ground .. 2 it stands. .frames(3).smooth(). Pivot 8,0,8', 3, build)
