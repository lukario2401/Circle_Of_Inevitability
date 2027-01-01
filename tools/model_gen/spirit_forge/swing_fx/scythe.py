"""The scythe's swing effects, "the grave": a torn shroud hanging from a hard edge, souls, mist along the ground. See kit.py.

The shrouds and their edges share one layout (128 x 32, outer edge below), so that two strokes with the same radius and width lie exactly on each other. Nothing is drawn on the
first and last 10 pixels: there a stroke's width falls to nothing (SlashParticle.profile).
"""
import numpy as np

import kit

W, H = 128, 32


def steps(value, *levels):
    """The nearest of a few levels: no soft gradients."""
    levels = np.array(levels)
    return levels[np.abs(np.asarray(value)[..., None] - levels).argmin(-1)]


def shroud(seed, reach, wide=(7, 13), lean=.5, dark=1., hem=5):
    """Strips of torn cloth that hang from the outer edge inwards, each to its own length; reach(t) = how far of the height, t along the stroke. They go to night."""
    rng = np.random.RandomState(seed)
    out, x = np.zeros((H, W, 2)), -4
    while x < W + 8:
        broad = rng.randint(*wide)
        long = max(1., reach(np.clip((x + broad / 2) / W, 0, 1)) * (H - 2) * rng.choice([.6, .8, .95, 1., 1.]))
        sway, phase, tear = rng.uniform(.6, 2.2), rng.uniform(0, 6.3), rng.uniform(.3, .75) if rng.rand() < .55 else 9
        notch = rng.uniform(.25, .7)
        for d in range(H - 1):                                                                      # d: pixels in from the edge
            part = d / long
            if part > 1:
                break
            bound = 10 + W * .12 * (d / (H - 1)) ** .7                                                  # (the whole cloth comes to a point at both ends)
            left = x - lean * d + sway * np.sin(phase + d * .33) * part                             # (the cloth trails behind the blade)
            right = left + broad * (1 if d < hem else (1 - ((d - hem) / max(1., long - hem)) ** 2.1) * .9)
            if part > notch:
                right -= broad * .22                                                                # (a piece is missing)
            for i in range(max(0, round(left), round(bound)), min(W - round(bound), max(round(right), round(left) + (part < .9)))):
                k = (i - left) / max(1., right - left)
                if abs(part - tear) < .09 and .3 < k < .8:
                    continue
                fold = 1.3 if k < .3 else .62 if k > .7 else 1.                                     # one side of each strip catches the light
                light = steps(np.clip((1.1 - d / H * 1.75) * fold, 0, 1), .05, .14, .26, .4, .58, .78, 1.)
                alpha = steps(.98 - .6 * part, .4, .55, .7, .85, .95)
                if out[H - 1 - d, i, 1] < alpha:
                    out[H - 1 - d, i] = light * dark, alpha
        x += broad - rng.randint(0, 2)
    return out


def edge(seed, deep, chips=14):
    """The blade: a hard bright line on the outer edge, bevelled inwards 'deep' pixels where it is thickest, chipped here and there."""
    rng = np.random.RandomState(seed)
    t = (np.arange(W) + .5) / W
    body = deep * np.clip(np.sin(np.pi * np.clip(t * .97 + .03, 0, 1) ** 1.35), 0, 1) ** .7
    body *= np.clip((.93 - t) / .14, 0, 1) ** .6                                                     # (to a point at its head)
    for c in rng.randint(8, W - 8, chips):
        body[c:c + rng.randint(1, 4)] *= rng.uniform(.1, .6)
    out = np.zeros((H, W))
    for i in range(W):
        for d in range(int(body[i] + 1.5)):
            out[H - 2 - d, i] = 1. if d < 1 + body[i] * .22 else .62 if d < body[i] * .6 else .3
    out[H - 1] = out[H - 2]
    return out * np.where(t < .15, steps((t - .075) / .08, 0, .4, .7, 1.), steps((.925 - t) / .06, 0, .4, .7, 1.))


def humps(t, start, end, low):
    """Long at both sides, short where the stroke crosses the front: the one who swings looks through there."""
    ends = np.clip(min((t - .0) / .1, (1 - t) / .06), 0, 1)
    gap = np.exp(-((t - .5) / .15) ** 2)
    side = start if t < .5 else end
    return ends * (side * (1 - gap) + low * gap)


def mire(seed):
    """The hem of a black cloak on the ground: a spiral with its rags outwards, a pale line of mist along its inner side."""
    rag = shroud(seed, lambda t: .98 - .4 * np.sin(t * 19) ** 2, wide=(8, 15), lean=1.1, hem=6)[::-1].copy()
    fold = rag[..., 0] / np.maximum(rag[..., 0].max(1, keepdims=True), .01)                          # (the shading of the strips without its fall)
    down = np.array([.95, .95, .5, .26, .14] + [.07] * 8 + [.12] * 7 + [.2] * 12)[:, None]
    rag[..., 0] = down * np.where(fold > .8, 1.25, .8)
    rag[:2, np.random.RandomState(seed).rand(W) < .25] = 0                                          # (the line is broken)
    return rag


def rip(seed):
    """The ground torn open along the blade's path: black inside, its lips bright and jagged, cracks running off."""
    rng, mid = np.random.RandomState(seed), H // 2
    out = np.zeros((H, W, 2))
    low = high = 0.
    for x in range(W):
        t = (x + .5) / W
        body = np.sin(np.pi * t ** 1.15) ** .7 * H * .31
        if x % 3 == 0:
            low, high = rng.uniform(.55, 1.1), rng.uniform(.6, 1.12)
        y0, y1 = mid - body * low, mid + body * high * .8
        for y in range(H):
            if y0 <= y <= y1:
                near = min(y - y0, y1 - y)
                out[y, x] = (1., .95) if near < 1.1 else (.5, .9) if near < 2.1 else (.03, .9)
    for _ in range(13):                                                                            # cracks
        x, way = rng.randint(14, W - 14), rng.choice([-1, 1])
        y, run = mid + way * 4, rng.randint(7, 13)
        for i in range(run):
            if 0 <= int(y) < H and 0 <= x < W and out[int(y), x, 1] == 0:
                out[int(y), x] = (.75, .8) if i < run * .5 else (.4, .55)
            y += way * rng.choice([1, 1, 0])
            x = min(W - 1, max(0, x + rng.choice([-1, -1, 0, 1])))
    return out


def gash():
    """A wound: a slit of night between two bright lips, 48 x 12."""
    out = np.zeros((12, 48, 2))
    for x in range(48):
        t = (x + .5) / 48
        body = 4.6 * np.sin(np.pi * t ** 1.25) ** 1.2 + .6
        for y in range(12):
            far = abs(y - 5.5 + .8 * np.sin(x * .33)) / body
            if far < 1:
                out[y, x] = (1., .95) if far > .66 or body < 1.4 else (.35, .9) if far > .48 else (.03, .9)
    return out


# ---------- pictures drawn by hand: '#' bright, '+' less, '-' faint, '.' nothing; 'o' hollow (dark), ':' half dark
INK = {'#': (1., .95), '+': (.82, .8), '-': (.62, .5), 'o': (.03, .95), ':': (.3, .7), '.': (0, 0)}


def drawn(text):
    return np.array([[INK[c] for c in row.ljust(16, '.')] for row in text.split()])


SOULS = ["""
................
......-+-.......
.....+###+......
....+#####+.....
....#oo#oo#.....
....#oo##o#-....
....+######-....
.....#+oo#+.....
.....+#oo#......
......###+......
...-..+##-......
...+-..##+......
....+-.-##......
.......-+#-.....
........-+......
.........-......
""", """
................
......-+-.......
.....+###+......
....+#####+.....
....#oo#oo#.....
...-#o##oo#.....
...-######+.....
....+#oo+#......
.....#oo#+......
.....+###..-....
.....-##+.-+....
.....+##..+.....
.....##-.-......
....-#+.........
.....+-.........
.....-..........
""", """
......-+-.......
.....+###+......
....+#####-.....
....#oo#oo#.....
....#oo#oo#.....
....+#####+.....
....-#ooo#......
.....#ooo#-.....
.....+#o##......
......###+......
......+##..-....
...-...##+......
....-..+#+......
........##-.....
........-+......
.........-......
""", """
.....-.+........
....-+##-.......
....+##+#+......
....#oo+oo......
....+o+#oo-.....
.....#+##+......
....-+ooo-......
......ooo+......
......+o#.......
.......#+.......
.....-.+-.......
........+-......
.......-........
........-.......
................
................
""", """
......-.........
...-...+-.......
.....+...-......
.....:.-:.......
....-....+......
......+.........
.......:-.......
.....-..........
.......+........
......-.........
........-.......
................
.......-........
................
................
................
"""]


def shade(part, gone=0., seed=4):
    """One of the dead in its shroud, 32 x 32: 'part' of it is out of the ground, 'gone' of it blown away."""
    rng = np.random.RandomState(seed)
    out = np.zeros((32, 32, 2))
    sink = round((1 - part) * 30)
    for y in range(32):
        d = y - sink                                                                                # from the top of its hood
        if d < 1:
            continue
        half = 2.2 + 1.9 * min(d, 5) ** .7 * .62 if d < 11 else 5.2 + (d - 11) * .22 + .9 * np.sin(d * .9)   # hood, shoulders, robe
        half = half if d != 11 else 6.4
        lean = .9 * np.sin(d * .22 + 1)
        for x in range(32):
            k = (x - 15.5 - lean) / half
            if abs(k) > 1:
                continue
            light, alpha = (1., .9) if k < -.68 else (.8, .85) if k < -.2 else (.6, .8) if k < .5 else (.36, .8)
            if 4 <= d <= 10 and abs(k) < .62 - .05 * abs(d - 7):                                    # the hollow under the hood, two eyes in it
                light, alpha = (1., 1.) if d == 7 and .18 < abs(k) < .46 else (.03, .95)
            elif d > 12 and (x + int(d * .4)) % 5 == 0:
                light *= .5                                                                         # folds
            alpha *= np.clip(1.25 - d / 30, .45, 1)
            if rng.rand() < gone * 1.25 - .25 * (1 - d / 31) or d > 22 and rng.rand() < .22:
                continue
            out[y, x] = light, steps(alpha, .4, .55, .7, .85, .95)
    return out


def puff(seed, spread, high):
    """A low bank of mist, 16 x 16, lit on its upper edge."""
    rng = np.random.RandomState(seed)
    out = np.zeros((16, 16, 2))
    for cx in np.linspace(8 - spread, 8 + spread, 4):
        r, cy = rng.uniform(2.2, 3.6), 11 - rng.uniform(0, high)
        for y in range(16):
            for x in range(16):
                d = np.hypot((x - cx) / 1.25, y - cy) / r
                if d < 1 and y < 14:
                    new = (.95, .5) if y - cy < -r * .45 else (.6, .46) if y - cy < r * .2 else (.3, .38)
                    if out[y, x, 1] == 0 or new[0] > out[y, x, 0]:
                        out[y, x] = new
    return out


# ---------- strokes
kit.save_slash('scythe_shroud', shroud(3, lambda t: humps(t, .95, .9, .34)))
kit.save_slash('scythe_pall', shroud(23, lambda t: humps(t, 1., 1., .22), wide=(9, 17), lean=.85, dark=.4, hem=8))
kit.save_slash('scythe_edge', edge(5, 4.6))
kit.save_slash('scythe_mire', mire(2))
kit.save_slash('scythe_rip', rip(8))
kit.save_slash('scythe_gash', gash())

# ---------- particles
for i, soul in enumerate(SOULS):
    kit.save_fx(f'scythe_soul_{i}', drawn(soul))
for i, (part, gone) in enumerate(((.3, 0), (.62, 0), (.88, 0), (1., 0), (1., .1), (1., .5), (1., .85))):
    kit.save_fx(f'scythe_shade_{i}', shade(part, gone))
for i, (spread, high) in enumerate(((2.5, 2), (3.6, 3), (4.4, 1))):
    kit.save_fx(f'scythe_mist_{i}', puff(i + 3, spread, high))
kit.save_fx('scythe_ash', np.array([[(.9 if c == '#' else .5, .9) if c != '.' else (0, 0) for c in row] for row in ('........', '..##....', '.####+..', '..###++.', '...++++.', '..++.+..', '........', '........')]))

kit.done()
