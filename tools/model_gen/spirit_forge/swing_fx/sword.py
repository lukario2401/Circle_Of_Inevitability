"""The sword's swing effects: a knight's light (item/spirit_forge/swing/SwordLook). How to run it: kit.py.

A cut is a wing: a hard bright edge on the outside (the lower rows), from which two rows of feathers hang inward and back. '_lit' holds only the edge and
the quills, to be laid over it as light. On the ground a circle of heraldic signs, drawn by thirds.
"""
import numpy as np

import kit


def feather(body, lit, x0, y0, back, long, half, shade):
    """One feather from its root (x0, y0) inward by 'long' rows and back by 'back' columns, round at its end, outlined dark where it lies over the next one."""
    h, w = lit.shape
    rows, columns = np.mgrid[0:h, 0:w] + .5
    k = (y0 - rows) / long                                                                          # 0 at the root .. 1 at the end
    bent = np.clip(k, 0, 1) ** 1.2
    d = columns - (x0 - back * bent)
    wide = half * np.sqrt(np.clip(1 - np.clip((k - .6) / .4, 0, 1) ** 2, .02, 1))
    on = (k >= 0) & (k <= 1) & (np.abs(d) <= wide)
    pad = np.pad(on, 1)
    rim = on & ~(pad[1:-1, :-2] & pad[:-2, 1:-1])                                                   # its side toward the tail, and its end
    quill = on & (np.abs(d - .5) < .6) & (k < .8)
    body[on] = np.stack([np.where(d > 0, shade, shade * .84), np.where(k < .55, .95, .85)], -1)[on]
    body[quill] = (1, 1)
    body[rim] = (.5, .95)
    lit[on] = 0
    lit[quill & (k < .7)] = .5


def wing(name, wide, high, long, every, half, coverts, edge=3):
    body, lit = np.zeros((high, wide, 2)), np.zeros((high, wide))
    root = high - edge
    for x in range(wide + 48, -6, -every):                                                          # the long ones, each over the one nearer the head
        feather(body, lit, x, root, long * 1.05, long, half, .92)
    for x in range(wide + 16, -4, -coverts):                                                        # the short ones over them
        feather(body, lit, x, root, coverts, coverts * 1.05, coverts * .55, 1)
    body[root:] = (1, 1)
    lit[root:] = 1
    kit.save_slash(name, body)
    kit.save_slash(name + '_lit', lit)


wing('sword_wing', 128, 30, 26, 13, 5.2, 8)


def drawn(*rows, **tones):
    """A small picture from rows of characters, each with its (gray, alpha)."""
    wide = max(map(len, rows))
    return np.array([[tones.get(c, (0, 0)) for c in row.ljust(wide)] for row in rows], float)


# ---------- the signs on the ground, a third of the circle: two rails, between them cross, crown, shield, star, lily, tower; they stand with their feet inward
SIGNS = (('...#...', '...#...', '.#####.', '...#...', '...#...', '...#...', '..###..'),
         ('#..#..#', '##.#.##', '##.#.##', '#######', '#.#.#.#', '#######', '.......'),
         ('#######', '#..#..#', '#..#..#', '#######', '#..#..#', '.#.#.#.', '..###..'),
         ('...#...', '...#...', '..###..', '#######', '..###..', '...#...', '...#...'),
         ('...#...', '..###..', '#..#..#', '##.#.##', '.#####.', '...#...', '..###..'),
         ('#.#.#.#', '#######', '.#...#.', '.#.#.#.', '.#.#.#.', '.#####.', '#######'))
W, H = 96, 16
signs = np.zeros((H, W, 2))
signs[2:13, :] = (.3, .45)                                                                         # (a darker band, so that the signs are seen on grass as on stone)
signs[1, :] = (.8, .9)
signs[13:15, :] = (1, 1)
for n, sign in enumerate(SIGNS):
    x = 5 + n * 16
    for j, row in enumerate(sign):
        for i, c in enumerate(row):
            if c == '#':
                signs[11 - j, x + i] = (1, 1)
    if n:
        for j, i in ((7, x - 5), (8, x - 5), (9, x - 5), (8, x - 6), (8, x - 4)):                   # a stud between two signs
            signs[j, i] = (.8, .9)
    signs[15, x + 1:x + 6] = (1, 1)                                                                 # and a merlon over each, on the outer rail
kit.save_slash('sword_signs', signs)

# ---------- studs in a row: what runs ahead of a wing
W, H = 96, 8
studs = np.zeros((H, W))
for x in range(4, W, 8):
    for j, i in ((2, 0), (3, -1), (3, 0), (3, 1), (4, -2), (4, -1), (4, 0), (4, 1), (4, 2), (5, -1), (5, 0), (5, 1), (6, 0)):
        if 0 <= x + i < W:
            studs[j, x + i] = 1
studs[4, :] = np.maximum(studs[4, :], .45)
kit.save_slash('sword_studs', studs)

# ---------- the ring that runs out along the ground: a hard line with a long and a short ray by turns. Drawn narrow, for it is stretched round the whole circle
W, H = 128, 16
halo = np.zeros((H, W, 2))
halo[3, :] = (.8, .6)
halo[7:10, :] = (1, 1)
for x in range(W):
    if x % 6 < 2:
        halo[10:16 if x % 12 < 2 else 13, x] = (1, .95)
    elif x % 6 == 4:
        halo[4:7, x] = (.8, .7)
kit.save_slash('sword_halo', halo)

# ---------- a ray that stands on the ground, from its foot (left) to its end. (A line is drawn askew in its first and last twelfth: nothing there, here and below)
W, H = 48, 10
ray = np.zeros((H, W))
for i in range(W):
    u = (i - .1 * W) / (W * .78)
    for j in range(H):
        d = abs(j + .5 - 5)
        ray[j, i] = 0 if u < 0 or u > 1 else 1 if d < 1 else .7 if d < 2 and .03 < u < .7 else .45 if d < 3 and .08 < u < .42 else .3 if d < 4 and .13 < u < .24 else 0
kit.save_slash('sword_ray', ray)

# ---------- one arm of the cross where a blow lands, drawn from the middle: widest there, pointed at both ends
W, H = 64, 12
arm = np.zeros((H, W))
for i in range(W):
    u = abs(i + .5 - W / 2) / (W * .39)
    half = 5.4 * max(0, 1 - u) ** 2.4 + .6
    for j in range(H):
        d = abs(j + .5 - H / 2)
        arm[j, i] = 0 if u > 1 else 1 if d < half * .55 + .1 or u > .5 and d < 1 else .6 if d < half else 0
kit.save_slash('sword_cross', arm)

# ---------- particles
S = dict(W=(1, 1), a=(1, .75), b=(1, .4), o=(.6, .9))
kit.save_fx('sword_star_0', drawn('....a....', '....W....', '....W....', '...aWa...', 'aWWWWWWWa', '...aWa...', '....W....', '....W....', '....a....', **S))
kit.save_fx('sword_star_1', drawn('.........', '....b....', '....a....', '....W....', '.baWWWab.', '....W....', '....a....', '....b....', '.........', **S))
ray = np.zeros((16, 16))
for j in range(16):
    u = abs(j - 7.5) / 8
    ray[j, 7:9] = 1 if u < .6 else .65 if u < .8 else .35
    if u < .35:
        ray[j, 6] = ray[j, 9] = .4
kit.save_fx('sword_light', ray)
kit.save_fx('sword_feather_0', drawn('.........WW.', '.......WWaW.', '......WWaWW.', '.....WWaWWa.', '....WWaWWW..', '...WWaWWWa..', '...WaWWWa...', '..WWaWWb....', '..WaWab.....', '..aWb.......', '.W..........', 'W...........', **S))
kit.save_fx('sword_feather_1', drawn('............', '..WWW.......', '.WWaWWWW....', '.WWWaaWWWW..', '..WWWWaaWWa.', '...aWWWWaWa.', '.....abWWaWa', '........baWb', '..........W.', '...........W', '............', '............', **S))

kit.done()
