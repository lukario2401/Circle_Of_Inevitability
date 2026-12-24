"""Take a Body and what is left of Sequence 0 when it dies (EverlastingFxBodies). Made for a player (30 units high) and stretched in Java;
frames are for .smooth().

    thought         a mouth of light with ribbons of writing behind it: what pours into a body, and out of it. Flies to the front
    body_door       a door as large as a hand is wide, that opens in somebody
    eyes_held       two eyes of lilac fire, laid over the eyes of whoever is held
    thing_breath    writing on the four sides of a block and on its top
    robe_fallen     the empty robe, 0 as it stood, 4 on the ground
    spoken_body     a person made of lines of writing: 0 everywhere, 6 put together, from the feet up
"""
import math

import numpy as np

import textures_highest  # noqa: F401
from creatures import frames
from emblems import LILAC, VOICE, script
from highest import model
from kit import Thing, art, ball, facing, place, plate, unit
from models import _lips
from textures import Ink, grid, picture, ramp, soft_noise

V = np.array
TAU = math.tau


# ------------------------------------------------------------------ what they are painted with

@plate
def spoken_lines():
    """Ten lines of writing on nothing, gold-white with a lilac edge: 16 x 20 units, a line every 2."""
    w, h = 128, 160
    out, a = np.zeros((h, w, 3)), np.zeros((h, w))
    for k in range(10):
        i = script(Ink(w, h, units=(16, 20), big=4), .1, 1 + k * 2, 15.8, .185, 700 + k, 2.0).mask
        a = np.maximum(a, i)
    wide = np.clip(art.blur(a, 1.3) * 2.2, 0, 1)
    out[:] = ramp(np.clip(a * 1.2, 0, 1), '6A55B8', LILAC, VOICE)
    return picture(out, np.clip(a + wide * .4, 0, 1))


@plate
def breath_script():
    """What stands on the side of a block somebody is in: seven lines, a shut eye among them, thinner to the edges. 16 x 16 units."""
    n = 96
    i = Ink(n, n, units=(16, 16), big=4)
    for k in range(7):
        y = 1.6 + k * 2.13
        if k == 3:
            continue
        script(i, 1.2, y, 13.6, .15, 740 + k, 2.0)
    m = i.mask
    u, v = grid(n)
    x, y = (u - .5) * 16, (v - .5) * 16
    lid = np.clip(1 - np.abs(y - (1.35 * (1 - (x / 4.2) ** 2))) / .3, 0, 1) * (np.abs(x) < 4.2)                          # an eyelid, shut
    for q in np.linspace(-3, 3, 7):
        lid = np.maximum(lid, np.clip(1 - np.abs(x - q * (1 + .1 * (y - 1))) / .16, 0, 1) * (y > 1.35 * (1 - (q / 4.2) ** 2)) * (y < 1.35 * (1 - (q / 4.2) ** 2) + 1.0))
    m = np.maximum(m * (np.hypot(x, y * 2.2) > 3.4), lid)
    fades = np.clip(1.15 - (np.maximum(np.abs(x), np.abs(y)) / 8) ** 3, 0, 1)
    return picture(ramp(m, '8E7BD8', LILAC, 'FFFFFF'), np.clip(m, 0, 1) * fades)


@plate
def eye_held():
    """An eye full of light: 6 x 6 units, white in the middle, lilac round it."""
    n = 48
    u, v = grid(n)
    x, y = (u - .5) * 6, (v - .5) * 6
    d = np.abs(y) / (1.25 * np.clip(1 - (x / 2.5) ** 2, .001, 1))
    core = np.clip((1.05 - d) * 3, 0, 1) * (np.abs(x) < 2.5)
    glow = np.exp(-((x / 2.4) ** 2 + (y / 1.5) ** 2) * 1.1)
    return picture(ramp(np.clip(core * .75 + glow * .3, 0, 1), '7A5CE8', 'B79CFF', 'FFFFFF'), np.clip(core + glow * .55, 0, 1))


@plate
def eye_wisp():
    """Its light, blown back: 4 x 8 units, its foot below."""
    w, h = 32, 64
    u, v = grid(w, h)
    x = u - .5 + .13 * np.sin(v * 8) * (1 - v)
    a = np.clip((.36 * v ** .8 - np.abs(x)) / .16, 0, 1) * np.clip(v * 1.6, 0, 1)
    return picture(ramp(np.clip(v * 1.05 - np.abs(x), 0, 1), '4B3B8F', 'A78BFA', 'F4EEFF'), a * .85)


# ------------------------------------------------------------------ the thought

@model
def thought():
    def build(m, f):
        q = f * TAU / 4
        with m.turned(place((0, 8, -9))):
            _lips(m, 5.4, (1.3, 2.6, 1.0, 2.2, 1.3)[f], 0, .82, '@lips_sky', 12)
            m.panel('dark', (0, 0, 1.4), (0, 1, 0), (0, 0, -1), 9.4, (3.4, 5.8, 2.8, 5.0, 3.4)[f], '@mouth_dark')
        for k in range(9):                                                                  # ribbons, close together at the mouth, wide in the middle, a thread at the end
            a = TAU * k / 9 + .2
            long = 32 + 9 * ((k * 5) % 3)
            pts = []
            for t in np.linspace(0, 1, 7):
                r = 2.2 + 6.4 * math.sin(math.pi * min(1, t * 1.25 + .06)) * (1 - t * .55)
                b = a + 2.3 * t + .22 * math.sin(q + t * 5 + k)
                pts.append(V((r * math.cos(b), 8 + r * .82 * math.sin(b) + 1.1 * math.sin(q + t * 6 + k * 2) * t, -7.6 + long * t)))
            for j in range(6):
                p, n_ = (pts[j] + pts[j + 1]) / 2, None
                n_ = unit(V((p[0], p[1] - 8, 0)) + (0, .01, 0))
                w = (3.6, 3.8, 3.4, 2.8, 2.0, 1.2)[j]
                part = ('@streamer', 0, 1 - (j + 1) / 6, 1, 1 - j / 6)
                along = pts[j + 1] - pts[j]
                m.panel(f'rib{k}_{j}', p, along, n_ - unit(along) * (unit(along) @ n_), w, float(np.linalg.norm(along)) * 1.03, part, (part[0], part[3], part[2], part[1], part[4]))
        for k in range(8):                                                                  # single letters that ride along
            t = .12 + .1 * k
            b = k * 2.4 + .3 * math.sin(q + k)
            r = 6.2 + 1.4 * math.sin(k * 3)
            with m.turned(facing((r * math.cos(b), 8 + r * math.sin(b), -8 + 40 * t), (math.cos(b), math.sin(b), 0))):
                m.brick(f'bead{k}', (-.45, -.45, -.45), (.45, .45, .45), 'light_voice' if k % 2 else 'light_lilac')
    return frames('a thought that goes over from one head into another: a mouth of light, 11 units wide, and nine ribbons of writing behind it, 45 long, waving. Flies to the front. .frames(5).smooth(), 4 = 0. Pivot 8,8,8', 5, lambda m, f: build(m, f % 4))


# ------------------------------------------------------------------ the door in somebody

@model
def body_door():
    def build(m, f):
        W, H, S = 4.6, 13.0, 8.6

        def top(x):
            return S + (H - S) * (1 - min(1, abs(x) / W) ** 1.8)
        with m.turned(place((0, 1.4, 0))):
            pts = [V((s * x, y, 0)) for s, x, y in [(1, W + .8, 0), (1, W + .8, S * .5), (1, W + .8, S)]]
            pts += [V((x, S + (H + .9 - S) * (1 - (abs(x) / (W + .8)) ** 1.8), 0)) for x in (4.6, 3.4, 1.8, 0, -1.8, -3.4, -4.6)]
            pts += [V((-(W + .8), y, 0)) for y in (S, S * .5, 0)]
            m.arch('frame', pts, 1.7, 2.2, 'door_stone')
            m.arch('bead', [p * (1.13, 1.05, 1) + (0, 0, -.5) for p in pts], .7, 1.9, 'gold')
            m.brick('sill', (-W - 2.2, -1.4, -1.8), (W + 2.2, .2, 1.4), 'door_stone', {'down': 'door_stone_dark'})
            for k in range(7):                                                              # what is behind it: the light of a mind
                x0, x1 = -W + 2 * W * k / 7, -W + 2 * W * (k + 1) / 7
                m.panel(f'light{k}', ((x0 + x1) / 2, top((x0 + x1) / 2) / 2, .7), (0, 1, 0), (0, 0, -1), x1 - x0, top((x0 + x1) / 2), ('@void_stars', k / 7, 0, (k + 1) / 7, 1), 'indigo')
            for k in range(7):                                                              # rays that fall out when it stands open
                q = math.radians(-66 + 22 * k)
                d = V((math.sin(q), math.cos(q), -.3))
                long = (3.0 + (6.4 if k % 2 else 9.0) * f / 2)
                for j, (t0, t1, w) in enumerate(((.15, .5, 1.0), (.5, .8, .6), (.8, 1.0, .28))):
                    m.slab(f'ray{k}_{j}', V((0, 6.2, -.3)) + d * long * t1, V((0, 6.2, -.3)) + d * long * t0, w * (.3 + .35 * f), .14, (0, 0, -1), 'light_voice' if k % 2 else 'light_lilac')
            for s in (-1, 1):
                with m.turned(place((s * W, 0, -.7), y=-s * 64 * f)):
                    with m.turned(place((-s * W, 0, 0))):
                        for k in range(3):
                            x0, x1 = s * W * k / 3, s * W * (k + 1) / 3
                            h = top((x0 + x1) / 2)
                            m.brick(f'leaf{s}{k}', (min(x0, x1), .1, -.35), (max(x0, x1), h, .35), 'indigo' if k != 1 else 'violet', {'south': 'light_lilac', 'up': 'gold_deep', 'east': 'gold_deep', 'west': 'gold_deep'})
                        ball(m, f'knob{s}', (s * .9, 5.8, -.8), .62, 'gold', 6, 3)
                        m.brick(f'band{s}', (min(0, s * W), 9.0, -.55), (max(0, s * W), 9.6, -.3), 'gold_deep')
                        m.brick(f'band2{s}', (min(0, s * W), 2.0, -.55), (max(0, s * W), 2.6, -.3), 'gold_deep')
    return frames('a small door of pale stone, night and gold, 14 units wide, 17 high, that opens where a body has none. 0 shut, 2 wide open to the front. .frames(3).smooth(). Pivot 8,8,8', 3, build)


# ------------------------------------------------------------------ while it is held

@model
def eyes_held():
    def build(m, f):
        for s in (-1, 1):
            with m.turned(place((s * 2.0, 8, 0), z=-s * 9)):
                m.panel(f'eye{s}', (0, 0, 0), (0, 1, 0), (0, 0, -1), 5.2, 5.2, '@eye_held')
                m.brick(f'core{s}', (-1.0, -.45, -.16), (1.0, .5, .1), 'light_voice')
            for k in range(3):                                                              # their light trails up and to the side
                x, up = s * (2.4 + 1.1 * k), 5.6 - k * 1.1
                sway_ = .7 * math.sin(f * TAU / 3 + k * 2)
                m.panel(f'wisp{s}{k}', (x + s * .6 * k + sway_ * .5, 8.4 + up * .42, .15 + .35 * k), (s * (.35 + .3 * k) + sway_ * .2, 1, .16), (0, 0, -1), 2.6 - .4 * k, up, '@eye_wisp', ('@eye_wisp', 1, 0, 0, 1))
    return frames('the eyes of whoever is held: two lilac lights, 4 units apart from middle to middle, their fire blown up and out. .frames(4).smooth(), 3 = 0. Unshaded, see-through. Pivot 8,8,8 = between them', 4, lambda m, f: build(m, f % 3))


@model
def thing_breath():
    m = Thing('writing on the four sides of a block and on its top, seen from outside only. Unshaded, see-through. Pivot 8,8,8 = the middle of the block')
    r = 8.16
    for k in range(4):
        a = math.pi / 2 * k
        n_ = (math.sin(a), 0, -math.cos(a))
        m.panel(f'side{k}', (n_[0] * r, 8, n_[2] * r), (0, 1, 0), n_, 16, 16, '@breath_script')
    m.panel('top', (0, 8 + r, 0), (0, 0, 1), (0, 1, 0), 16, 16, '@breath_script')
    return m


# ------------------------------------------------------------------ what remains

@model
def robe_fallen():
    """Rows of cloth from the neck to the hem, open in front; when nobody is in it any more the upper rows come down on the lower ones."""
    rows = [(23.0, 3.4, 3.0), (21.2, 7.4, 4.8), (16.6, 7.0, 5.0), (11.6, 8.0, 6.4), (6.4, 9.6, 8.2), (.5, 11.6, 10.4)]

    def build(m, f):
        down = (0, .24, .56, .88, 1)[f]
        n, segs = len(rows) - 1, 16
        rnd = np.random.RandomState(31)
        crumple = [[rnd.rand() - .5 for _ in range(segs + 1)] for _ in rows]
        grid_ = []
        for r, (y, rx, rz) in enumerate(rows):
            t = r / n
            low = (n - r) * .62 + .3                                                        # how high this row lies in the heap
            y1 = y * (1 - down) + low * down
            wide = 1 + down * (.95 * (1 - t) + .32 * t) + .18 * math.sin(math.pi * down) * (1 - t)
            ahead = -5.0 * down * (1 - t) ** 1.4                                            # it sinks forward
            ring = []
            for c in range(segs + 1):
                a = .3 + .18 * down + (TAU - .6 - .36 * down) * c / segs
                k = 1 + .07 * math.sin(7 * a + r) * (.5 + t) + crumple[r][c] * .34 * down
                ring.append(V((-rx * wide * k * math.sin(a), max(.12, y1 + crumple[r][c] * (2.3 * down * (1 - .5 * t))), ahead - rz * wide * k * math.cos(a))))
            grid_.append(ring)
        m.skin('robe', grid_, lambda r, c: ('@robe_ever', c / segs, r / n, (c + 1) / segs, (r + 1) / n), closed=False, back=lambda r, c: ('@void_stars', c / segs, r / n, (c + 1) / segs, (r + 1) / n), lap=1.1, lap_h=1.08)
        for e, c in ((1, 0), (-1, -1)):
            m.thread(f'edge{e}', [grid_[r][c] + (0, .25, -.15) for r in range(n + 1)], .9, 'gold')
        m.thread('hem', grid_[-1], .8, 'gold')
        with m.turned(place(V((0, 23.4, .3)) * (1 - down) + V((1.2, 2.2, -11.5)) * down, x=-(0, 26, 62, 92, 100)[f], y=(0, 4, 10, 16, 18)[f])):      # its hood: nobody in it
            flat = 1 - .55 * down
            hr = [(.5, 8.6), (3.3, 7.8), (4.6, 5.4), (4.8, 2.8), (4.2, .4), (3.0, -1.0)]
            g = [[V((-r * (1 + .25 * down) * math.sin(a), y, -r * flat * math.cos(a))) for a in np.linspace(math.radians(48), TAU - math.radians(48), 11)] for r, y in hr]
            m.skin('hood', g, lambda r, c: ('@mantle_ever', c / 10, r / 5, (c + 1) / 10, (r + 1) / 5), closed=False, back=lambda r, c: ('@void_stars', c / 10, r / 5, (c + 1) / 10, (r + 1) / 5), lap=1.08)
            m.thread('hood_edge', [g[r][0] for r in range(6)], .7, 'gold')
            m.thread('hood_edge2', [g[r][-1] for r in range(6)], .7, 'gold')
        for s in (-1, 1):                                                                   # empty sleeves
            p = V((s * 7.4, 20.4, 0)) * (1 - down) + V((s * 11.4, 2.2, -4.6)) * down
            q = V((s * 9.8, 14.2, -1.4)) * (1 - down) + V((s * 16.4, 1.5, -6.6)) * down
            w = V((s * 11.0, 8.6, -2.2)) * (1 - down) + V((s * 19.4, 1.0, -11.6)) * down
            for k, (a_, b_, wa) in enumerate(((p, q, 4.6), (q, w, 5.6))):
                thin = 1 - .72 * down
                m.slab(f'sleeve{s}{k}', b_, a_, wa, wa * .8 * thin, (0, down + .02, -1 + down), ('@robe_ever', .5 * k, .1 + .4 * k, .5 + .5 * k, .5 + .4 * k), 'night', ext=.3)
            m.slab(f'cuff{s}', w + unit(w - q) * .5, w - unit(w - q) * .3, 6.0, 5.0 * (1 - .72 * down), (0, down + .02, -1 + down), 'gold', ext=.1)
    return frames('the empty robe of Everlasting: night cloth, gold hems, stars for a lining. 0 as somebody wore it, 32 units high, 4 a heap on the ground, 40 wide. .frames(5).smooth()', 5, build)


# ------------------------------------------------------------------ spoken back into the world

@model
def spoken_body():
    parts = [('leg-', (-2, 0), 4.0, 4.0, 0, 6), ('leg+', (2, 0), 4.0, 4.0, 0, 6), ('arm-', (-6, 0), 4.0, 4.0, 6, 12), ('arm+', (6, 0), 4.0, 4.0, 6, 12),
             ('body', (0, 0), 8.0, 4.0, 6, 12), ('head', (0, 0), 8.0, 8.0, 12, 16)]              # middle x z, breadth, depth, first and last line (2 units each)

    def build(m, f):
        k_ = .9375                                                                          # a player is drawn a little smaller than 16 to the block
        rnd = np.random.RandomState(77)
        for n, (name, (cx, cz), wide, deep, first, last) in enumerate(parts):
            for line in range(first, last):
                here = max(0.0, min(1.0, (f - line * .19) / 2.7))                           # from the feet up, one after another
                away = (1 - here) ** 1.5
                a = rnd.rand() * TAU
                far, up = 13 + 12 * rnd.rand(), (rnd.rand() - .35) * 13
                size = 1 - .25 * away
                y = (line * 2 + 1.0) * k_ + .15
                pos = V((cx * k_ * 1.03 + far * away * math.sin(a), y + up * away, cz + far * away * math.cos(a)))
                with m.turned(place(pos, y=(118 if (n + line) % 2 else -118) * (1 - here), size=k_ * size)):
                    for s in range(4):
                        b = math.pi / 2 * s
                        n_ = V((math.sin(b), 0, -math.cos(b)))
                        w, d = (wide, deep / 2) if s % 2 == 0 else (deep, wide / 2)
                        row = (line * 3 + n * 2 + s) % 10
                        u0 = ((line * 5 + s * 3 + n) % 8) / 16
                        part = ('@spoken_lines', u0, row / 10, u0 + w / 16, (row + 1) / 10)
                        m.panel(f'{name}{line}_{s}', n_ * (d + .28), (0, 1, 0), n_, w + .5, 2.0, part, (part[0], part[3], part[2], part[1], part[4]))
    return frames('somebody made of lines of writing, as large as a player. 0 the lines are everywhere, 6 it stands. .frames(7).smooth(). Unshaded, see-through', 7, build)
