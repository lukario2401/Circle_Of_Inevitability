"""The spear's swing effects, "the gale": lines of wind that end in curls, a screw, arrowheads, dust and bits of grass. See kit.py."""
import numpy as np

import kit


# The width of a stroke falls to nothing over its first and last bit (SlashParticle.profile), so what is drawn there is pinched: on arcs keep to x = 10..118 of 128, on
# lines (they have only 12 pieces) to 13..115.


class Sheet:
    """A picture of gray and alpha to draw lines of wind on; what is brighter stays on top."""

    def __init__(self, w, h):
        self.w, self.h, self.a = w, h, np.zeros((h, w, 2))

    def dot(self, x, y, gray, alpha):
        x, y = int(np.floor(x)), int(np.floor(y))
        if 0 <= x < self.w and 0 <= y < self.h and (self.a[y, x, 1] == 0 or gray >= self.a[y, x, 0]):
            self.a[y, x] = gray, max(alpha, self.a[y, x, 1])

    def line(self, points, thick, gray, alpha, gaps=None, rng=None):
        """Along many points close together; 'thick' rows high (a number or one for each), broken at random by gaps = (chance to begin one, shortest, longest)."""
        rest, seen = 0, None
        for i, (x, y) in enumerate(points):
            if gaps is not None and int(x) != seen:
                seen = int(x)
                rest = rest - 1 if rest > 0 else rng.randint(*gaps[1:]) if rng.rand() < gaps[0] else 0
            if rest > 0:
                continue
            high = thick[i] if np.ndim(thick) else thick
            for d in np.arange(-(high - 1) / 2, high / 2):
                self.dot(x, y + d, gray, alpha)

    def wave(self, x, y, r, slope):
        """A wave of wind that breaks towards the head: a long slope that rises from row y towards larger y into a crest, which rolls up into a curl round x."""
        big = 6
        yy, xx = np.mgrid[0:self.h * big, 0:self.w * big] / big
        u, v = (xx - x) * 1.15 / r, (yy - y) / r - 1.15                                             # (from the middle of the curl, 1 = its radius)
        far, turn = np.hypot(u, v), (np.arctan2(u, v) / (2 * np.pi)) % 1                            # turn: from the top on, towards the head and down
        curl = np.zeros_like(far, bool)
        for lap in (0, 1):                                                                          # a band that winds inwards and gets thinner
            t = turn + lap
            curl |= (np.abs(far - (.84 - .46 * t)) < .19 - .075 * t) & (t < 1.45)
        rise = np.clip(1 + u * r / slope, 0, 1)
        top = -1.15 + 2.2 * (.5 - .5 * np.cos(np.pi * rise)) ** 1.2
        slope_ = (u < .04) & (rise > 0) & (v < top) & (v > top - .22 - .2 * rise) & (v > -1.15)
        cover = (curl | slope_).reshape(self.h, big, self.w, big).mean((1, 3))
        for row, col in zip(*np.nonzero(cover > .45)):
            rim = row + 1 >= self.h or cover[row + 1, col] <= .45 or far[row * big + 3, col * big + 3] < .8
            self.dot(col, row, 1. if rim else .74, .95 if rim else .8)


def lance():
    """Seen from the side: a hard core, streaks that close in on the point, and the bow waves the point pushes before it. 128 x 32, the point right."""
    s, rng = Sheet(128, 32), np.random.RandomState(4)
    x = np.arange(13, 114, .5)
    t = (x - 13) / 101
    for side in (-1, 1):
        for start, far, gray, alpha, thick in ((29, 10.5, .45, .6, 1), (20, 7, .62, .7, 1), (13, 3.8, .8, .85, 1)):
            bulge = np.sin(np.pi * np.clip((x - start) / (111 - start), 0, 1) ** 1.7) ** .9
            s.line([(a, 15.5 + side * far * b) for a, b in zip(x, bulge) if a > start], thick, gray, alpha, (.03, 3, 7), rng)
        for back, wide, gray in ((0, 1., 1.), (15, .82, .86), (29, .62, .7)):                       # the bow waves, one behind the other
            for i in np.linspace(0, 1, 70):
                for thick in range(3 if i < .6 else 2):
                    s.dot(114 - back - 24 * i ** 1.6 - thick, 15.5 + side * 14.5 * wide * i ** .9, gray if thick < 2 else gray * .7, .95 - .25 * i)
    s.line(list(zip(x, np.full_like(x, 15.5))), np.where(t < .2, 1, np.where(t < .6, 2, 3)), 1., .95)
    return s.a


def chevrons():
    """Arrowheads that run along the shaft, each larger and further from the last. 128 x 32."""
    s = Sheet(128, 32)
    for tip, high, thick in ((24, 4, 3), (40, 6, 4), (60, 8.5, 5), (84, 11.5, 6), (114, 15, 7)):
        for side in (-1, 1):
            for i in np.linspace(0, 1, 60):
                x, y = tip - high * 1.25 * i, 15.5 + side * high * i
                for k in range(thick):
                    edge = k / thick
                    if i + edge * .5 < 1.1:
                        s.dot(x - k, y, 1. if edge < .4 else .7, .95 if edge < .4 else .7)
    return s.a


def screw(third):
    """A third of the screw's turn (and a bit over): a rolling stroke with a bright lip outside and a tail torn into threads, on a whole circle. 128 x 16."""
    s, long = Sheet(128, 16), 78
    for i in range(long):
        t = (i + .5) / long
        body = 12 * np.clip(t / .82, 0, 1) ** .8 * np.clip((1 - t) / .12, 0, 1) ** .6
        for d in range(int(body + 1)):                                                              # from the outer lip inwards
            part = d / max(1., body)
            if d > 2 and t < .7 and d % 4 == 3 or d > 2 and d % 4 == 0 and t < .45:                  # (between the threads)
                continue
            s.a[14 - d, (i + third * 43) % 128] = (1., .95) if d < 3 else (.66, .9) if part < .6 else (.42, .75)
    return s.a


def ring():
    """A ring of pressed air: one bright broken line and short rays thrown out of it. 128 x 16."""
    s, rng = Sheet(128, 16), np.random.RandomState(2)
    for x in range(128):
        if (x // 3 * 7) % 11 < 9:
            s.dot(x, 5, 1., .95)
            s.dot(x, 4, .75, .7)
            s.dot(x, 6, .9, .85)
    for x in range(2, 128, 5):
        long = rng.randint(3, 9)
        for d in range(long):
            s.dot(x + d * .5, 7 + d, .95 - .05 * d, .9 - .06 * d)
            if d < long - 2:
                s.dot(x + 1 + d * .5, 7 + d, .7, .7)
    return s.a


def wedge():
    """Arrows of pressed ground that point ahead, the middle one the longest; they close in towards the front. 96 x 32."""
    s = Sheet(96, 32)
    for side, start, end, far, gray, thick in ((0, 10, 87, 0, 1., 3), (-1, 14, 71, 7, .82, 2), (1, 14, 71, 7, .82, 2), (-1, 22, 52, 13.5, .6, 2), (1, 22, 52, 13.5, .6, 2)):
        x = np.arange(start, end, .5)
        part = (x - start) / (end - start)
        y = 15.5 + side * far * (1.08 - .3 * part)
        s.line(list(zip(x, y)), np.where(part < .3, 1, thick), gray, .9)
        for i in np.arange(0, 6 if side else 8, .5):                                                # its head
            for w in (-1, 1):
                s.dot(end - 1 - i * 1.5, y[-1] + w * i * .62, gray, .95)
                s.dot(end - 2 - i * 1.5, y[-1] + w * i * .62, gray, .95)
        for gap in (.18, .34):                                                                      # torn where it begins
            s.a[int(y[0]) - 2:int(y[0]) + 3, int(start + gap * (end - start)):int(start + gap * (end - start)) + 3] = 0
    return s.a


def gale():
    """A wall of wind: long broken lines, thick at both sides, only threads where they cross the front (the one who swings looks through there).
    128 x 32, outer edge below; the rim goes on it."""
    s, rng = Sheet(128, 32), np.random.RandomState(3)
    for row, start, end, gray, thick in ((1, 76, 112, .5, 1), (3, 10, 46, .5, 2), (5, 82, 118, .6, 2), (7, 20, 50, .6, 1), (8, 70, 116, .66, 1), (10, 10, 118, .72, 2),
                                         (13, 78, 118, .8, 3), (14, 12, 48, .75, 2), (17, 10, 118, .9, 2), (21, 64, 118, 1., 2), (23, 12, 44, .8, 1)):
        x = np.arange(start, end, .5)
        front = np.exp(-((x / 128 - .5) / .13) ** 2)
        s.line(list(zip(x, row + .9 * np.sin(x * .09 + row))), np.maximum(1, np.round(thick * (1 - .8 * front))), gray, .5 + .42 * gray, (.04, 3, 8), rng)
    return s.a


def rim():
    """The gale's bright outer edge, a few threads torn off it. Same layout as the gale."""
    s, rng = Sheet(128, 32), np.random.RandomState(7)
    x = np.arange(10, 118, .5)
    wide = 1 + np.round(2.4 * np.clip((x - 10) / 30, 0, 1) - 1.6 * np.exp(-((x / 128 - .5) / .1) ** 2))
    s.line(list(zip(x, 27 + .8 * np.sin(x * .11))), wide, 1., .95, (.015, 2, 4), rng)
    for start, end, row in ((10, 30, 29.5), (30, 52, 25), (70, 96, 30), (84, 118, 24.5)):
        x = np.arange(start, end, .5)
        s.line(list(zip(x, row + 1.2 * np.sin(x * .09 + row))), 1, .85, .8)
    return s.a


def crest():
    """The waves that break on the outer edge of the gale once it is past the front, each larger than the last. 128 x 32, for half as long an arc."""
    s, x = Sheet(128, 32), np.arange(10, 118, .5)
    s.line(list(zip(x, np.full_like(x, 3.5))), np.where(x < 26, 2, 3), 1., .95, (.02, 2, 4), np.random.RandomState(5))
    for at, r, slope in ((24, 5.5, 14), (47, 7.3, 17), (74, 9.4, 20), (105, 12, 24)):
        s.wave(at, 4, r, slope)
    return s.a


def gust():
    """A ring of wind that runs out over the ground: a line from which strokes fly off forwards and outwards, and a thread before it. 128 x 16."""
    s, rng = Sheet(128, 16), np.random.RandomState(12)
    x = np.arange(0, 128, .5)
    s.line(list(zip(x, np.full_like(x, 3.5))), 2, 1., .95, (.04, 2, 5), rng)
    s.line(list(zip(x, np.full_like(x, 1.))), 1, .6, .7, (.1, 3, 9), rng)
    for at in range(2, 124, 12):
        long, high = rng.randint(11, 18), rng.uniform(6, 11)
        u = np.linspace(0, 1, 50)
        s.line(list(zip(at + long * u, 4 + high * u ** 1.8)), np.where(u < .55, 3, np.where(u < .85, 2, 1)), .9, .9)
    return s.a


INK = {'#': (1., .95), '+': (.8, .85), '-': (.58, .7), '.': (0, 0)}


def drawn(text):
    return np.array([[INK[c] for c in row] for row in text.split()])


def swirl(turn):
    s = Sheet(16, 16)
    a = np.linspace(.3, 3.1 * np.pi, 160)
    for q in a:
        r = .6 + 6.2 * q / a[-1]
        s.dot(8 + np.cos(q + turn) * r, 8 + np.sin(q + turn) * r, 1. if q > a[-1] * .5 else .75, .95 if q > a[-1] * .3 else .7)
    return s.a


def puff(seed, r, holes):
    """A cloud of dust, 16 x 16, lit from above."""
    rng, out = np.random.RandomState(seed), np.zeros((16, 16, 2))
    balls = [(8 + rng.uniform(-3, 3), 9 + rng.uniform(-2, 2), r * rng.uniform(.6, 1)) for _ in range(5)]
    for y in range(16):
        for x in range(16):
            d = min(((x - bx) ** 2 + (y - by) ** 2) ** .5 / br for bx, by, br in balls)
            if d < 1 and rng.rand() >= holes:
                top = min(y - by + br for bx, by, br in balls if abs(x - bx) <= br)
                out[y, x] = (1., .72) if top < r * .6 else (.8, .62) if top < r * 1.2 else (.58, .5)
    return out


# ---------- strokes
kit.save_slash('spear_lance', lance())
kit.save_slash('spear_chevrons', chevrons())
for i in range(3):
    kit.save_slash(f'spear_screw_{i}', screw(i))
kit.save_slash('spear_ring', ring())
kit.save_slash('spear_wedge', wedge())
kit.save_slash('spear_gale', gale())
kit.save_slash('spear_rim', rim())
kit.save_slash('spear_crest', crest())
kit.save_slash('spear_gust', gust())

# ---------- particles
for i in range(2):
    kit.save_fx(f'spear_swirl_{i}', swirl(i * 2.2))
for i, (r, holes) in enumerate(((3., 0), (4., .06), (4.6, .35))):
    kit.save_fx(f'spear_dust_{i}', puff(i + 1, r, holes))
kit.save_fx('spear_grit', drawn('........ ..##.... .####+.. .###++.. ..++-... ........ .....+.. ........'))
kit.save_fx('spear_grass_0', drawn('........ ......#. .....#+. ....#+.. ...##... ..#+.... .#-..... ........'))
kit.save_fx('spear_grass_1', drawn('........ ..##.... ....##.. ..+++#+. .++##+.. ..---... ........ ........'))

kit.done()
