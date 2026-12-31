"""Parts that more than one shelf needs:

    sign(m, 's', authority, c, r, state)         the sign of an authority: 'off', 'dark', 'on' or 'lit' (or look= any material)
    twisted(m, 'l', q, c, r0, r1, w, look)       the q-th of the nine twisted lines round the eye of the emblem
    emblem(m, 'e', c, r, state, t)               all of it; state: one word, or a function of the authority's number
    card(m, 'c', pic, c, up, normal, w)          a tarot card, bent if you like;  CARD = (width, height) of one in a hand
    dagger(...), bird(...), sheet(...), paper_person(...), confetti(...)       what is made of paper
    eye(m, 'e', c, w, open_, look, ...)          an eye with lids that open; small_eye(...) one of the five over a head
    worm(m, 'w', pts, r), wriggle(...)           a Worm of Spirit along a line, and a line for it
    tentacle(m, 't', pts, r0, r1), hem(...)      dark and wet
    seam(m, 's', pts, w, open_)                  a cut in the air that has been sewn;  knot(m, 'k', c, r, look, look2)
    rising(m, 't', root, high, w, look)          a thread that rises and thins out into nothing;  cross(m, 'x', c, k) the two sticks of a puppeteer
    velvet(m, 'v', r, h, n, ...)                 a curtain all round;  drape(...) a flat one;  lamp(m, 'l', c, k, lit)
    smooth_face(m, 'f', c, w, h)                 a face with nothing on it
    fire(m, 'f', c, r, h, t), smoke(...)         flames, and what goes up from them
    fog_skin(m, 'f', c, r, h)                    a bank of the fog of history
    outline_of_lie(m, 'l', pts, w, look)         the thin line round what isn't true
    and from the Darkness pathway: scatter, rays, shards, splash, drops, sketch_line
"""
import math

import numpy as np

import plates
from kit import AUTHORITIES, NAMES, TAU, V, ball, borrowed, ease, front_to, lathe, lerp, lid, place, polar, pose, through, unit  # noqa: F401

_dark = borrowed('darkness_pathway', 'common')
scatter, rays, shards, sketch_line = _dark.scatter, _dark.rays, _dark.shards, _dark.sketch_line
CARD = (10.0, 15.0)
SEVEN = tuple(name for name, _ in plates.LIGHTS)
CONFETTI = ('conf_red', 'conf_yellow', 'conf_teal', 'conf_white', 'conf_black', 'conf_violet')


def splash(m, name, c, r, h, t=.5, n=12, look='water', edge='foam', seed=0, w=None):
    _dark.splash(m, name, c, r, h, t, n, look, edge, seed, w)


def drops(m, name, count, box, c=(0, 0, 0), size=(.3, .8), look='water', edge='foam', seed=0, fall=0.0):
    _dark.drops(m, name, count, box, c, size, look, edge, seed, fall)


# ------------------------------------------------------------------ the nine signs and the emblem

def sign(m, name, which, c=(0, 0, 0), r=4.0, state='on', thick=.9, normal=(0, 0, -1), look=None):
    """The sign of an authority, r = half its height. state: 'off' and 'dark' before its key opens, 'on' its colour, 'lit' of light; or look= any material."""
    look = look or which + {'off': '_off', 'on': '', 'lit': '_light', 'dark': '_dark'}[state]
    w = r * .2
    with m.turned(front_to(c, normal)):
        if which == 'destiny':                                         # an anchor
            m.loop(name + 'o', (0, r * .78, 0), r * .2, w * .7, look, deep=thick, segs=10)
            m.slab(name + 's', (0, r * .58, 0), (0, -r * .86, 0), w, thick, (0, 0, -1), look)
            m.slab(name + 'b', (-r * .44, r * .32, 0), (r * .44, r * .32, 0), w * .85, thick, (0, 0, -1), look)
            for s in (-1, 1):
                line = through([(0, -r * .92, 0), (s * r * .42, -r * .74, 0), (s * r * .72, -r * .2, 0)], 5)
                m.arch(f'{name}a{s}', line, w, thick, look, ext=r * .02)
                m.ray(f'{name}f{s}', (s * r * .6, -r * .3, 0), (s * r * .82, r * .12, 0), r * .42, look, thick, parts=2)
        elif which == 'spirit_world':                                  # a drop of colour, its sides painted over each other
            line = [V((0, 1, 0))] + [V((-math.sin(a) * .62, -.36 - math.cos(a) * .6, 0)) for a in np.linspace(math.pi * .68, -math.pi * .68, 11)]
            m.arch(name + 'o', [p * r for p in line + line[:1]], w * .8, thick, look, ext=r * .02)
            tones = ('light_red', 'light_yellow', 'light_green', 'light_violet') if state == 'lit' and look.endswith('_light') else (look,) * 4
            for i, l in enumerate(tones):
                y = -.78 + i * .23
                half = .5 * math.sqrt(max(.05, 1 - ((y + .36) / .62) ** 2)) * .86
                lean = .1 * (1 if i % 2 else -1)
                m.slab(f'{name}c{i}', (-half * r, (y - lean) * r, 0), (half * r, (y + lean) * r, 0), r * .15, thick * .7, (0, 0, -1), l)
        elif which == 'fooling':                                       # a smile
            up = [V((math.cos(a) * .98, -math.sin(a) * .42 + .26, 0)) * r for a in np.linspace(0, math.pi, 10)]
            low = [V((math.cos(a) * .98, -math.sin(a) * .98 + .26, 0)) * r for a in np.linspace(0, math.pi, 12)]
            m.arch(name + 'u', up, w * .7, thick, look, ext=r * .02)
            m.arch(name + 'l', low, w * .95, thick, look, ext=r * .03)
            for i in range(5):
                x = (i - 2) * .32
                a = math.acos(max(-1, min(1, x / .98)))
                m.slab(f'{name}t{i}', (x * r, (-math.sin(a) * .44 + .26) * r, 0), (x * r, (-math.sin(a) * .94 + .26) * r, 0), w * .4, thick * .8, (0, 0, -1), look)
            for s in (-1, 1):
                m.slab(f'{name}c{s}', (s * r * 1.1, r * .5, 0), (s * r * .82, r * .16, 0), w * .8, thick, (0, 0, -1), look)
        elif which == 'grafting':                                      # two ends in a knot
            knot(m, name, (0, 0, 0), r * .82, look, look, w * .95, flat=True)
        elif which == 'shapeshifting':                                 # an empty face, its chin running like wax
            line = [V((math.sin(a) * .76, math.cos(a) * (.92 if math.cos(a) > 0 else .74) + .1, 0)) * r for a in np.linspace(0, TAU, 17)]
            m.arch(name + 'o', line, w, thick, look, ext=r * .03)
            m.disc(name + 'f', (0, r * .16, thick * .2), r * .74, which + '_dark' if state in ('on', 'lit') else look, segs=10)
            for i, (x, long) in enumerate(((-.2, .3), (.06, .46), (.3, .22))):
                y = -.6 + .1 * abs(x) * 2
                m.slab(f'{name}d{i}', (x * r, y * r, 0), (x * r, (y - long) * r, 0), w * .7, thick, (0, 0, -1), look)
        elif which == 'puppetry':                                      # two crossed sticks, threads under them
            for i, (p, q) in enumerate((((-.86, .28), (.86, .8)), ((.86, .28), (-.86, .8)))):
                m.slab(f'{name}s{i}', V((*p, i * .02)) * r, V((*q, i * .02)) * r, w * 1.1, thick * (1 + .2 * i), (0, 0, -1), look)
            for i, (x, y0, y1) in enumerate(((-.78, .3, -.72), (-.28, .5, -.94), (.28, .5, -.94), (.78, .3, -.72))):
                m.slab(f'{name}t{i}', (x * r, y0 * r, 0), (x * r, y1 * r, 0), w * .34, thick * .5, (0, 0, -1), look)
                m.stud(f'{name}k{i}', (x * r, y1 * r, 0), w * .42, look)
        elif which == 'mysteries':                                     # a curtain, drawn a little aside
            m.slab(name + 'r', (-r * .96, r * .84, 0), (r * .96, r * .84, 0), w * .8, thick * 1.2, (0, 0, -1), look)
            for s in (-1, 1):
                for i in range(4):
                    x0, x1 = .86 - i * .23, .9 - i * .13 - (.1 if i == 3 else 0)
                    line = through([(s * x0 * r, r * .78, 0), (s * lerp(x0, x1, .2) * r, r * .1, 0), (s * x1 * r, -r * .34, 0), (s * (x1 + .03 * (1 - i)) * r, -r * .94, 0)], 5)
                    m.arch(f'{name}f{s}{i}', line, w * .8, thick * (1 + .2 * (i % 2)), look, ext=r * .01)
                m.slab(f'{name}b{s}', (s * r * .98, -r * .28, -.1), (s * r * .42, -r * .42, -.1), w * .7, thick * 1.5, (0, 0, -1), look)
        elif which == 'miracles':                                      # a star with eight points
            m.star(name, (0, 0, 0), r * 1.08, look, 8, w=r * .36, thick=thick, short=.6, core=look)
        else:                                                          # history: a clock without hands
            m.loop(name + 'o', (0, 0, 0), r * .92, w * .95, look, deep=thick, segs=20)
            for i in range(12):
                a = i / 12 * TAU
                d = V((math.sin(a), math.cos(a), 0)) * r
                m.slab(f'{name}k{i}', d * .8, d * (.56 if i % 3 == 0 else .68), w * (.7 if i % 3 == 0 else .42), thick * .8, (0, 0, -1), look)


def twisted(m, name, q, c=(0, 0, 0), r0=5.0, r1=14.0, w=.8, look='fog', end=None, turn=0.0, n=9, thick=None):
    """The q-th of the nine twisted lines, from near the eye out to its sign. Seen from the front they go to the right. end: the look of its outer half."""
    pts = [V((-x, y, 0)) + V(c, float) for x, y in plates.twisted(q, turn, r0, r1, n)]
    for i in range(n):
        t = i / n
        m.slab(f'{name}{i}', pts[i], pts[i + 1], w * (1 - .45 * t), (thick or w) * (1 - .4 * t), (0, 0, -1), end if end and t > .5 else look, ext=w * .16)
    return pts[-1]


def fool_eye(m, name, c=(0, 0, 0), w=9.0, open_=1.0, glance=(0, 0), **how):
    """The eye in the emblem: open, gray, without a pupil."""
    eye(m, name, c, w, open_, glance, **{**dict(iris='@iris_blank', size=.78, h=w * .6, lid_look='fog', rim='fog_dark', lashes=0, brow=1.3, cols=10), **how})


def emblem(m, name, c=(0, 0, 0), r=16.0, state='lit', t=0.0, signs=True, open_=1.0, thick=1.0):
    """The emblem of the Fool: an eye without a pupil, nine twisted lines, each ending in its sign. t: 0..1, the lines sway and come back."""
    look = state if callable(state) else lambda q: state
    fool_eye(m, name + 'e', c, r * .56, open_)
    for q, which in enumerate(NAMES):
        s = look(q)
        l, end = {'off': ('fog_dark', 'black_edge'), 'dark': ('fog_dark', 'fog'), 'on': ('fog', 'yellow'), 'lit': ('fog_light', 'yellow_light')}[s]
        turn = .008 * math.sin((t + q / 9) * TAU)
        at = twisted(m, f'{name}l{q}', q, c, r * .36, r * .78, r * .055, l, end, turn, thick=thick * r * .05)
        if signs:
            d = unit(at - V(c, float))
            sign(m, f'{name}s{q}', which, tuple(at + d * r * .15), r * .115, s, thick=thick * r * .035)


# ------------------------------------------------------------------ paper

def card(m, name, pic, c, up=(0, 1, 0), normal=(0, 0, -1), w=CARD[0], h=None, back='@card_back', bend=0.0, strips=1, thick=None, edge='paper_edge'):
    """A card: its picture toward 'normal', its top toward 'up'. bend: its middle stands back by so much (needs strips > 1)."""
    h, thick = h or w * 1.5, w * .025 if thick is None else thick
    c, up = V(c, float), unit(up)
    n = unit(V(normal, float) - up * (V(normal, float) @ up))
    if strips < 2:
        m.panel(name, c, up, n, w, h, pic, back, thick, edge)
        return
    for i in range(strips):                                            # strips from its top to its foot
        a, b = i / strips, (i + 1) / strips
        z = lambda t: -bend * math.sin(math.pi * t)
        p, q = c + up * h * (.5 - a) + n * z(a), c + up * h * (.5 - b) + n * z(b)
        u = unit(p - q)
        m.panel(f'{name}{i}', (p + q) / 2, u, unit(n - u * (n @ u)), w, np.linalg.norm(p - q) * 1.01, (pic, 0, a, 1, b), (back, 0, a, 1, b), thick, edge)


def dagger(m, name, at, way=(0, 0, -1), flat=(0, 1, 0), k=1.0, look='paper', fold='paper_shade', grip='paper_old', line='ink'):
    """A dagger folded out of a sheet of paper, hard as steel. at: the middle of its guard; way: where its point is. 15 k long."""
    with m.turned(front_to(at, flat, way) @ place((0, 0, 0), size=k)):
        for s in (-1, 1):                                              # two halves, folded along the middle
            pts = [(0, 11.5, 0), (s * 1.5, 7.2, .5), (s * 1.7, 0, .55)]
            m.slab(f'{name}b{s}', (s * .74, 8.2, .22), (s * .86, 0, .3), 1.75, .22, (s * .3, 0, -1), look if s > 0 else fold)
            m.ray(f'{name}t{s}', (s * .62, 7.6, .2), (0, 12, 0), 1.6, look if s > 0 else fold, .24, (s * .3, 0, -1), parts=2)
            m.slab(f'{name}e{s}', V(pts[0]) + V((s * .1, -.4, 0)), V(pts[1]), .16, .3, (0, 0, -1), 'paper_edge')
            m.ray(f'{name}g{s}', (s * .2, -.3, 0), (s * 3.4, .9, 0), 1.5, fold if s > 0 else look, .5, parts=2)
        m.slab(name + 'm', (0, 8, -.06), (0, .2, -.06), .14, .2, (0, 0, -1), line)
        m.slab(name + 'h', (0, 0, 0), (0, -3.4, 0), 1.0, .8, (0, 0, -1), grip)
        for i in range(3):
            m.slab(f'{name}w{i}', (-.62, -.7 - i, 0), (.62, -1.1 - i, 0), .34, 1.0, (0, 0, -1), 'red' if i == 1 else 'paper_edge')
        m.ray(name + 'p', (0, -3.2, 0), (0, -4.8, 0), 1.7, look, .5, parts=2)


def bird(m, name, c, k=1.0, flap=0.0, way=(0, 0, -1), up=(0, 1, 0), look='paper', shade='paper_shade'):
    """A bird of folded paper that looks along 'way'. flap: -1 its wings down .. 1 up."""
    with m.turned(front_to(c, way, up) @ place((0, 0, 0), size=k)):
        a = flap * .75
        for s in (-1, 1):
            out = V((s * math.cos(a), math.sin(a), 0))
            nn = unit(np.cross(out, (0, 0, 1))) * (1 if s < 0 else -1)
            m.ray(f'{name}w{s}', (s * .3, .4, -.6), V((s * .3, .4, 1.4)) + out * 7.2, 4.2, look if s > 0 else shade, .16, nn, parts=3, end=.3)
            m.slab(f'{name}v{s}', V((s * .4, .5, .6)) + out * 3.4, (s * .4, .5, .6), .16, .3, nn, 'paper_edge')
            m.slab(f'{name}b{s}', (s * .36, -.1, -2.0), (s * .36, .2, 2.6), 1.5, .16, (s, .5, 0), shade if s > 0 else look)
        m.slab(name + 'n', (0, .4, -1.8), (0, 2.8, -4.0), .8, .3, (1, 0, 0), look)
        m.ray(name + 'h', (0, 3.0, -3.5), (0, 1.9, -6.4), 1.0, shade, .3, (1, 0, 0), parts=2)
        m.ray(name + 't', (0, .3, 2.2), (0, 3.4, 6.4), 2.0, look, .2, (1, 0, 0), parts=2)
        m.stud(name + 'e', (0, 2.7, -4.3), .22, 'ink')


def sheet(m, name, c, up=(0, 1, 0), normal=(0, 0, -1), w=8.0, h=11.0, look='@paper_written', back='paper', bend=0.0, strips=4, thick=.12):
    """A sheet of paper in the wind."""
    card(m, name, look if look.startswith('@') else (look), c, up, normal, w, h, back, bend, strips, thick) if look.startswith('@') and back.startswith('@') else _plain(m, name, c, up, normal, w, h, look, back, bend, strips, thick)


def _plain(m, name, c, up, normal, w, h, look, back, bend, strips, thick):
    c, up = V(c, float), unit(up)
    n = unit(V(normal, float) - up * (V(normal, float) @ up))
    for i in range(strips):
        a, b = i / strips, (i + 1) / strips
        z = lambda t: -bend * math.sin(math.pi * t * 1.3)
        p, q = c + up * h * (.5 - a) + n * z(a), c + up * h * (.5 - b) + n * z(b)
        u = unit(p - q)
        front = (look, 0, a, 1, b) if look.startswith('@') else look
        m.panel(f'{name}{i}', (p + q) / 2, u, unit(n - u * (n @ u)), w, np.linalg.norm(p - q) * 1.02, front, back, thick, 'paper_edge')


def paper_person(m, name, c=(0, 0, 0), k=1.0, open_=1.0, arms=.35, legs=.22, look='paper', shade='paper_shade', face=True, normal=(0, 0, -1), up=(0, 1, 0), wave=0.0, char=None):
    """A figure cut out of paper, 16 k high, its feet at c. open_: 0 folded together down its middle .. 1 flat. char: how much of it has burned from below (0..1)."""
    with m.turned(front_to(c, normal, up) @ place((0, 0, 0), size=k)):
        lean = (1 - open_) * 1.45
        tone = lambda y, l: l if char is None or y > char * 16 + 1.2 else 'paper_burnt'
        for s in (-1, 1):
            side = lambda x, y, z=0.0: V((s * x * math.cos(lean), y, x * math.sin(lean) + z))
            nn = (s * math.sin(lean) * .9, 0, -1)
            l = look if s > 0 else shade
            m.slab(f'{name}h{s}', side(1.15, 15.4), side(1.15, 11.4), 2.3, .22, nn, tone(13, l))
            m.slab(f'{name}i{s}', side(2.5, 14.7), side(2.5, 12.1), .6, .22, nn, tone(13, l))
            m.slab(f'{name}b{s}', side(1.1, 11.4), side(1.4, 5.2), 2.5, .22, nn, tone(8, l), ext=.05)
            a = arms + wave * (s > 0)
            m.slab(f'{name}a{s}', side(1.8, 10.6), side(1.8 + 5.4 * math.cos(a), 10.6 + 5.4 * math.sin(a) - 1.8), 1.7, .22, nn, tone(10, l))
            m.stud(f'{name}q{s}', tuple(side(1.8 + 6.0 * math.cos(a), 10.6 + 6.0 * math.sin(a) - 1.8)), .85, tone(10, l))
            m.slab(f'{name}l{s}', side(1.1, 5.6), side(1.2 + 5.2 * math.sin(legs), .3), 1.9, .22, nn, tone(2, l))
            m.slab(f'{name}f{s}', side(1.2 + 5.2 * math.sin(legs) + 1.2, .3), side(.9 + 5.2 * math.sin(legs), .3), .9, .24, nn, tone(0, l))
        m.slab(name + 'c', (0, 15.4, -.1), (0, 5.2, -.1), .12, .24, (0, 0, -1), 'paper_edge')
        if face:
            w = 4.3 * math.cos(lean)
            m.panel(name + 'z', (0, 13.4, -.16 - .4 * math.sin(lean)), (0, 1, 0), (0, 0, -1), max(.1, w), 4.1, '@face_of_paper')


def confetti(m, name, count, c, r0, r1, t=1.0, seed=0, size=(.5, 1.1), fall=0.0, looks=CONFETTI, up=0.0, flat=.9):
    """Bits of coloured paper that fly apart from c (t 0 together .. 1), turn and sink. Each turns less than 45 degrees from step to step."""
    rnd = np.random.RandomState(seed)
    c = V(c, float)
    for i in range(count):
        d = unit(rnd.rand(3) * 2 - 1) * V((1, flat, 1))
        p = c + d * lerp(r0, r1 * (.45 + .6 * rnd.rand()), t) + V((0, up * math.sin(math.pi * min(1, t * 1.1)) - fall * t * t * (.7 + .5 * rnd.rand()), 0))
        s = lerp(size[0], size[1], rnd.rand())
        a, b = rnd.rand() * TAU + t * 3.4, rnd.rand() * TAU + t * 2.2
        way = V((math.cos(a) * math.cos(b), math.sin(b) * .8, math.sin(a) * math.cos(b)))
        side = unit(np.cross(way, (.2, 1, .3)))
        m.slab(f'{name}{i}', p + way * s, p - way * s, s * 1.5, .1, side, looks[i % len(looks)])


# ------------------------------------------------------------------ eyes

def eye(m, name, c, w, open_=1.0, look=(0.0, 0.0), h=None, iris='@iris_gray', size=.64, white='@eye_white', lid_look='fog_dark', rim='black_edge', lashes=7, **how):
    """darkness_pathway/common.eye in the colours of the fog. open_: 0 shut .. 1; look: where it looks (-1 .. 1)."""
    _dark.eye(m, name, c, w, open_, look, h, iris, size, white, lid_look, rim, lashes, **how)


def small_eye(m, name, c, w=3.0, open_=1.0, glance=0.0, normal=(0, 0, -1), dark=False):
    """One of the five over a head, cheap: a ball, an iris, two lids. The same pieces open or shut."""
    h = w * .62
    with m.turned(front_to(c, normal)):
        lift = lambda s: s * h * (.08 + .42 * open_)
        ball_ = 'bone' if not dark else 'fog_dark'
        m.brick(name + 'w', (-w * .42, -h * .4 * open_ - .02, -.1), (w * .42, h * .4 * open_ + .02, .3), ball_)
        for i, x in ((0, -1), (1, 1)):
            m.brick(f'{name}k{i}', (x * w * .47 - w * .06, -h * .2 * open_ - .02, 0), (x * w * .47 + w * .06, h * .2 * open_ + .02, .3), ball_)
        c_ = 1 - open_                                                 # the lid that comes down: gray skin, bulging over the ball
        for i, (x, k) in enumerate(((-.32, .62), (0, 1.0), (.32, .62))):
            m.brick(f'{name}u{i}', ((x - .17) * w, h * (.44 * k - .5 * k * c_) - .01, -.26 - .1 * k), ((x + .17) * w, h * .46 * k, .2), 'fog')
        r = h * .4
        ro = max(.02, min(r, h * .46 * open_))
        m.brick(name + 'i', (glance * w * .16 - r, -ro, -.22), (glance * w * .16 + r, ro, 0), 'yellow_light' if not dark else 'fog_dark')
        m.brick(name + 'p', (glance * w * .16 - r * .42, -ro * .8, -.34), (glance * w * .16 + r * .42, ro * .8, -.1), 'ink')
        for s in (-1, 1):
            y = lift(s) if s > 0 else -h * (.02 + .46 * open_) + h * -.06
            m.slab(f'{name}l{s}', (-w * .3, y, -.3), (w * .3, y, -.3), h * .14, .6, (0, 0, -1), 'black')
            for x in (-1, 1):
                m.slab(f'{name}e{s}{x}', (x * w * .28, y, -.16), (x * w * .56, y * .16 - (1 - open_) * h * .04, 0), h * .15, .45, (0, 0, -1), 'black')
        for i in range(3):                                             # its lashes: up when it is open, down when it is shut
            x = (i - 1) * w * .3
            y = lift(1) if open_ > .3 else -h * .08
            d = V(((i - 1) * .25, 1 if open_ > .3 else -1, -.25)) * h * .3
            m.slab(f'{name}h{i}', V((x, y, -.2)), V((x, y, -.2)) + d, h * .1, .2, (0, 0, -1), 'black')


# ------------------------------------------------------------------ worms, tentacles

def wriggle(c, way, long, amp=1.0, phase=0.0, n=7, side=None, turns=1.2, rise=0.0):
    """Points of a worm that lies round c along 'way': phase 0..1 comes back to where it began."""
    c, way = V(c, float), unit(way)
    side = unit(np.cross(way, (0, 1, .02))) if side is None else unit(side)
    up = np.cross(side, way)
    out = []
    for i in range(n + 1):
        t = i / n
        s = math.sin((t * turns + phase) * TAU) * amp * (.35 + .65 * t)
        out.append(c + way * long * (.5 - t) + side * s + up * (rise * math.sin(math.pi * t) + .25 * amp * math.sin((t * turns * 1.3 + phase) * TAU + 1)))
    return out


def worm(m, name, pts, r=1.0, look='worm', marks='worm_dark', core=None, segs=5, feelers=0, head=True, rings=None):
    """A Worm of Spirit along the points, its head first: see-through, dark patterns round it, a thin line inside. feelers: how many at its mouth."""
    pts = [V(p, float) for p in pts]
    n = len(pts) - 1
    m.tube(name, pts, lambda t: r * (.62 + .5 * math.sin(math.pi * min(1, t * 1.15 + .12)) - .55 * max(0, t - .7) / .3), look, segs)
    if core:
        m.thread(name + 'c', pts, r * .28, core)
    for i in range(1, n, 1 if rings is None else max(1, n // max(1, rings))):
        w = r * (.7 + .46 * math.sin(math.pi * min(1, i / n * 1.15 + .12)) - .5 * max(0, i / n - .7) / .3)
        m.ring_of(f'{name}r{i}', tuple(pts[i]), w * 1.03, r * .16, r * .24, marks, 6, tuple(unit(pts[min(n, i + 1)] - pts[i - 1])))
    d = unit(pts[0] - pts[1])
    if head:
        m.stud(name + 'h', tuple(pts[0] + d * r * .2), r * .62, 'worm_solid')
        m.stud(name + 'm', tuple(pts[0] + d * r * .7), r * .3, 'black')
    side = unit(np.cross(d, (0, 1, .1)))
    up = np.cross(side, d)
    for i in range(feelers):
        a = i / feelers * TAU
        q = side * math.cos(a) + up * math.sin(a)
        m.slab(f'{name}f{i}', pts[0] + d * r * .5 + q * r * .3, pts[0] + d * r * 1.7 + q * r * 1.1, r * .16, r * .16, (0, 0, -1), marks)


def tentacle(m, name, pts, r0, r1=.3, n=9, look='@tentacle', segs=6, power=.8, tip='black_edge'):
    """Dark and wet: thick at its root, thin at its end."""
    line = through([V(p, float) for p in pts], n)
    m.tube(name, line, lambda t: r1 + (r0 - r1) * (1 - t) ** power, look, segs)
    m.stud(name + 'p', tuple(line[-1]), r1 * 1.1, tip)
    return line


# ------------------------------------------------------------------ seams, knots, threads

def seam(m, name, pts, w=2.0, open_=0.0, normal=(0, 0, -1), n=8, twine='twine', dark='void', lip='leather', behind=None, seed=0):
    """A cut along the points, sewn with thick twine. open_: 0 closed .. 1 the stitches have come out and it gapes 'w' wide. behind: what shows in the gap."""
    line = through([V(p, float) for p in pts], n * 2)
    normal = unit(normal)
    e = min(w, 4.5)                                                    # the stitches do not grow with a wide gap
    for i in range(n * 2):
        t = (i + .5) / (n * 2)
        d = unit(line[i + 1] - line[i])
        across = np.cross(normal, d)
        half = w * open_ * .5 * math.sin(math.pi * t) + w * .05
        m.slab(f'{name}g{i}', line[i], line[i + 1], half * 2, .1, normal, behind or dark, ext=.06)
        for s in (-1, 1):
            m.slab(f'{name}l{i}{s}', line[i] + across * s * half + normal * .1, line[i + 1] + across * s * half + normal * .1, e * .13, e * .14, normal, lip, ext=.05)
    for i in range(n):
        t = (i + .5) / n
        p = line[i * 2 + 1]
        d = unit(line[min(2 * n, i * 2 + 2)] - line[i * 2])
        across = np.cross(normal, d)
        half = w * open_ * .5 * math.sin(math.pi * t) + w * .05
        lean = d * e * .14 * (1 if i % 2 else -1)
        if open_ < .35:
            m.slab(f'{name}s{i}', p + across * (half + e * .36) + lean + normal * .16, p - across * (half + e * .36) - lean + normal * .16, e * .15, e * .15, normal, twine)
            m.slab(f'{name}q{i}', p + across * .02, p, .03, .03, normal, twine)
        else:                                                          # torn: two ends that hang
            m.slab(f'{name}s{i}', p + across * (half + e * .36) + lean + normal * .16, p + across * (half - e * .14) + normal * e * .34, e * .15, e * .15, normal, twine)
            m.slab(f'{name}q{i}', p - across * (half + e * .36) - lean + normal * .16, p - across * (half - e * .14) + normal * e * .24 - V((0, e * .3, 0)), e * .15, e * .15, normal, twine)


def knot(m, name, c, r, look='twine', look2=None, w=None, tight=1.0, flat=False, normal=(0, 0, -1), ends=1.0):
    """Two ropes tied together: each a loop that goes through the other's. tight: 0 loose (the loops wide apart) .. 1 pulled tight."""
    w, look2 = w or r * .2, look2 or look
    z = .55 * w * (1 if flat else 1.5)
    with m.turned(front_to(c, normal)):
        for s, l in ((-1, look), (1, look2)):
            gap = r * .3 * (1 - tight)
            line = [(s * (1.2 * r * ends + gap), .5 * r, 0), (s * (.62 * r + gap), .4 * r, -z * s), (s * -.12 * r + s * gap, .5 * r, z * s), (s * -.56 * r + s * gap, 0, 0), (s * -.12 * r + s * gap, -.5 * r, -z * s), (s * (.62 * r + gap), -.4 * r, z * s),
                    (s * (1.2 * r * ends + gap), -.5 * r, 0)]
            m.limb(f'{name}k{s}', through([V(p, float) for p in line], 12), w * .55, w * .55, l, 6)


def rising(m, name, root, high=20.0, w=.24, look='thread', n=5, sway=1.0, phase=0.0, lean=(0, 0), out=.06, end='thread_seen'):
    """A thread thinner than hair, that rises and is lost in nothing."""
    root = V(root, float)
    pts = []
    for i in range(n + 1):
        t = i / n
        pts.append(root + V((lean[0] * t + sway * math.sin((t * .9 + phase) * TAU) * t * (1.2 - t), high * t, lean[1] * t + sway * .7 * math.cos((t * .8 + phase) * TAU) * t * (1.2 - t))))
    for i in range(n):
        t = (i + .5) / n
        k = max(out, 1 - t ** 1.6)
        m.slab(f'{name}{i}', pts[i], pts[i + 1], w * k, w * k, (.3, 0, -1), look if t < .55 else end, ext=.03)
    return pts


def cross(m, name, c, k=1.0, normal=(0, 1, 0), up=(0, 0, -1), look='wood', tip='gold_dark'):
    """The two crossed sticks a puppet hangs on, 14 k long. Gives back where its threads begin."""
    ends = []
    with m.turned(front_to(c, normal, up) @ place((0, 0, 0), size=k)):
        for i, a in enumerate((.0, .5)):
            d = V((math.cos(a * math.pi), math.sin(a * math.pi), 0))
            long = 7 if i == 0 else 8.4
            m.slab(f'{name}s{i}', d * long + V((0, 0, .3 * i)), d * -long + V((0, 0, .3 * i)), 1.5, 1.1, (0, 0, -1), look)
            for s in (-1, 1):
                m.slab(f'{name}t{i}{s}', d * s * (long + .3) + V((0, 0, .3 * i)), d * s * (long - 1.2) + V((0, 0, .3 * i)), 1.8, 1.4, (0, 0, -1), tip)
                ends.append(d * s * (long - 2) * k)
        m.stud(name + 'n', (0, 0, -.8), 1.0, tip)
    t = front_to(c, normal, up)
    return [t[:3, :3] @ e + t[:3, 3] for e in ends] if hasattr(t, 'shape') and t.shape == (4, 4) else ends


# ------------------------------------------------------------------ velvet, lamps

def velvet(m, name, r, h, n=24, look='@curtain', fall=1.0, wave=.06, phase=0.0, folds=8, y=0.0, open_=0.0, hem='mysteries', rows=3, back=True, wide=1.0):
    """A curtain all round, r wide and h high. fall: 0 still up .. 1 down to the ground. open_: how much of the circle at the front is left open (turns)."""
    a0, a1 = open_ / 2, 1 - open_ / 2
    closed = open_ <= 0
    cols = n if closed else n + 1
    grid = []
    for q in range(rows + 1):
        t = q / rows
        row = []
        for i in range(cols):
            a = (a0 + (a1 - a0) * i / n) * TAU
            k = r * (1 + wave * (.4 + .6 * t) * math.sin(a * folds + phase * TAU + t * .8)) * lerp(1, wide, t)
            row.append(V((-math.sin(a) * k, y + h - h * fall * t, -math.cos(a) * k)))
        grid.append(row)
    m.skin(name, grid, look, closed=closed, back=look if back else None, lap=1.03, lap_h=1.02)
    if hem:
        last = grid[-1]
        for i in range(n):
            m.slab(f'{name}h{i}', last[i], last[(i + 1) % len(last)], h * .02 + .2, .3, V((last[i][0], 0, last[i][2])), hem, ext=.05)


def drape(m, name, x0, x1, y0, y1, z=0.0, folds=5, deep=1.0, look='@curtain', cols=12, rows=4, gather=0.0, phase=0.0, hem='mysteries', back=True):
    """A flat curtain from x0 to x1. gather: pulled together toward x0 at its foot by so much (0..1)."""
    grid = []
    for q in range(rows + 1):
        t = q / rows
        row = []
        for i in range(cols + 1):
            u = i / cols
            x = lerp(x0, x1, u * (1 - gather * math.sin(t * math.pi * .62) * .85))
            row.append(V((x, lerp(y1, y0, t), z + deep * math.sin((u * folds + phase + .06 * math.sin(t * 5)) * TAU) * (.5 + .5 * t))))
        grid.append(row)
    if x1 > x0:
        grid = [row[::-1] for row in grid]
    m.skin(name, grid, look, closed=False, back=look if back else None, lap=1.03, lap_h=1.02, flip=False)
    if hem:
        last = grid[-1]
        for i in range(cols):
            m.slab(f'{name}h{i}', last[i], last[i + 1], .7, .35, (0, 0, -1), hem, ext=.05)
    return grid


def lamp(m, name, c, k=1.0, lit=1.0, look='brass'):
    """An old lamp with a handle, 11 k high. lit: 0 out .. 1 bright (the size of its flame and of the light round it)."""
    with m.turned(place(tuple(V(c, float)), size=k)):
        lathe(m, name + 'f', [(2.6, 1.2), (3.2, 0)], look, 8)
        lid(m, name + 'fl', (0, 1.2, 0), 2.6, look, segs=8)
        for i in range(4):
            p = polar(i / 4 + .125, 2.2)
            m.slab(f'{name}p{i}', p + V((0, 7, 0)), p + V((0, 1.2, 0)), .45, .45, p, look)
        lathe(m, name + 'g', [(1.9, 6.8), (2.3, 4), (1.9, 1.3)], 'glass', 8)
        lathe(m, name + 't', [(.7, 9.4), (2.9, 7.0)], look, 8)
        lid(m, name + 'tl', (0, 9.4, 0), .7, look, segs=8)
        m.loop(name + 'r', (0, 10.6, 0), 1.2, .4, look, segs=10)
        s = .06 + lit
        m.slab(name + 'w', (0, 2.1, 0), (0, 1.2, 0), .4, .4, (0, 0, -1), 'coal')
        ball(m, name + 'l', (0, 2.2 + 1.5 * s, 0), 1.0 * s, 'lamp', 6, 4, tall=1.5)
        ball(m, name + 'h', (0, 3.8, 0), 3.7 * s, 'lamp_thin', 8, 5)


# ------------------------------------------------------------------ faces, fire, fog

def smooth_face(m, name, c, w=7.0, h=9.0, look='smooth', shade='smooth_shade', deep=.34, cols=10, rows=9, brow=.0, normal=(0, 0, -1), melt=0.0, back=None):
    """A face with nothing on it: no eyes, no nose, no mouth. Where they would be the skin is a little hollow. melt: 0 .. 1 it runs down like wax."""
    with m.turned(front_to(c, normal)):
        grid = []
        for q in range(rows + 1):
            v = q / rows * 2 - 1                                       # -1 its crown .. 1 its chin
            half = w / 2 * (max(0, 1 - abs(v) ** (2.4 if v < 0 else 2.0)) ** .5 * (1 - .16 * max(0, v)) + .02)
            row = []
            for i in range(cols + 1):
                u = i / cols * 2 - 1
                z = -w * deep * math.sqrt(max(0, 1 - u * u * .96)) * math.sqrt(max(0, 1 - (v * .92) ** 2))
                for s in (-1, 1):
                    z += w * .035 * math.exp(-(((u - s * .42) / .26) ** 2 + ((v + .12) / .16) ** 2))
                z -= w * .03 * math.exp(-((u / .13) ** 2 + ((v - .08) / .3) ** 2)) + w * brow * math.exp(-(((abs(u) - .4) / .4) ** 2 + ((v + .36) / .1) ** 2))
                sag = melt * h * (.1 + .24 * (.5 + .5 * math.sin(u * 7 + 1))) * max(0, v * .5 + .5) ** 1.6
                row.append(V((-u * half, -v * h / 2 - sag, z)))
            grid.append(row)
        m.skin(name, grid, look, closed=False, back=back or shade, lap=1.04, lap_h=1.04)
    return grid


def fire(m, name, c, r=4.0, h=10.0, t=0.0, n=9, seed=0, looks=('flame', 'flame_core', 'flame_thin'), core=True):
    """Flames round c that flicker (t 0..1 comes back to where it began)."""
    rnd = np.random.RandomState(seed)
    c = V(c, float)
    for i in range(n):
        a, d, k = i / n * TAU, .35 + .65 * rnd.rand(), .55 + .6 * rnd.rand()
        s = math.sin((t + rnd.rand()) * TAU)
        root = c + V((math.sin(a) * r * d, 0, math.cos(a) * r * d))
        tip = c + V((math.sin(a) * r * d * .5 + s * r * .22, h * k * (1 + .16 * math.sin((t * 2 + rnd.rand()) * TAU)), math.cos(a) * r * d * .5 - s * r * .15))
        mid = lerp(root, tip, .45) + V((math.sin(a), 0, math.cos(a))) * r * .16 * (1 + .5 * s)
        w = r * .62
        f = V((math.sin(a), 0, math.cos(a)))
        m.slab(f'{name}{i}a', mid, root, w, w * .5, f, looks[0], ext=.1)
        m.ray(f'{name}{i}b', mid, tip, w * .96, looks[0] if i % 3 else looks[2], w * .4, f, parts=3)
        if core:
            m.ray(f'{name}{i}c', root + V((0, .2, 0)) - f * r * .1, lerp(root, tip, .55) - f * r * .1, w * .6, looks[1], w * .5, f, parts=2)


def smoke(m, name, pts, r0, r1, t=0.0, look='smoke', n=6, seed=0, dent=.1):
    """Balls of smoke along a line, each rising to the next place as t goes 0..1."""
    line = through([V(p, float) for p in pts], n)
    for i in range(n):
        q = (i + t) / n
        a = min(n - 1, int(q * n))
        p = lerp(line[a], line[a + 1], q * n - a)
        s = math.sin(math.pi * min(1, .1 + q * .9)) ** .5
        ball(m, f'{name}{i}', tuple(p), max(.05, lerp(r0, r1, q) * s), look, 7, 4, dent, seed + i)


def fog_skin(m, name, c, r, h, look='@fog_lights', segs=16, wave=.08, phase=0.0, seed=0, top='fog_veil', back=None, cap=True):
    """A bank of the gray fog: round, its edge moving. look goes once round it."""
    c = V(c, float)
    grid = []
    for q, (t, k) in enumerate(((1.0, .72), (.86, .92), (.5, 1.0), (.16, 1.03), (0, 1.0))):
        row = []
        for i in range(segs):
            a = i / segs * TAU
            j = 1 + wave * math.sin(3 * a + phase * TAU + q + seed) + wave * .7 * math.sin(5 * a - phase * TAU + q * 1.6)
            row.append(c + V((-math.sin(a) * r * k * j, h * t * (1 + (wave * math.sin(4 * a + phase * TAU) if q < 2 else 0)), -math.cos(a) * r * k * j)))
        grid.append(row)
    m.skin(name, grid, look, lap=1.05, lap_h=1.04, back=back or look)
    if cap:
        lid(m, name + 'l', tuple(c + V((0, h * .98, 0))), r * .74, top, segs=segs)


def outline_of_lie(m, name, pts, w=.3, look='lie', closed=True, normal=(0, 0, -1)):
    """The thin line round what isn't true."""
    m.outline(name, [V(p, float) for p in pts], w, w, look, closed=closed, normal=normal)


def ground_disc(m, pic, blocks, y=.12):
    """A picture on the ground, so many blocks wide."""
    m.flat('f', pic, blocks * 16, y)
