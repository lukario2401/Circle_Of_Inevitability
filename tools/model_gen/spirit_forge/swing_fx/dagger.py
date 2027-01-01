"""The dagger's swing effects: claws in the dark (item/spirit_forge/swing/DaggerLook). How to run it: kit.py.

A claw rip is a tear: nearly black inside, its ragged rim in the weapon's colour. The '_lit' pictures hold only the brightest pieces of the same shape,
to be laid over it as light. The lit side is the outer one (the lower rows).
"""
import numpy as np

import kit

DARK, HALF, RIM = .1, .6, 1.


class Tear:
    """Collects torn shapes: body (gray, alpha) and lit (alpha)."""

    def __init__(self, wide, high, seed):
        self.w, self.h = wide, high
        self.body, self.lit = np.zeros((high, wide, 2)), np.zeros((high, wide))
        self.random = np.random.RandomState(seed)

    def teeth(self, long, deep):
        """A torn edge: each tooth rises slowly and breaks off at once; lengths and depths uneven."""
        out, x = np.zeros(self.w), 0
        while x < self.w:
            n, d = self.random.randint(long - 2, long + 4), deep * self.random.uniform(.35, 1.1)
            for i in range(min(n, self.w - x)):
                out[x + i] = d * i / n
            x += n
        return out

    def rip(self, x0, x1, y, thick, slant=0., deep=1.6, tooth=6):
        """From column x0 to x1, its middle at y and 'slant' further out at its end, 'thick' about half as high as it is."""
        u = (np.arange(self.w) - x0) / (x1 - x0)
        v = np.clip(u, 0, 1)
        full = np.minimum(1, np.minimum((v / .3) ** .75, ((1 - v) / .42) ** .9))
        middle = y + slant * u + .5 * np.sin(u * 9 + self.random.uniform(0, 6))
        out = middle + (thick + self.teeth(tooth, deep)) * full
        into = middle - (thick * .8 + self.teeth(tooth + 2, deep * .8)) * full
        rows, on = np.arange(self.h)[:, None] + .5, (u >= 0) & (u <= 1)
        inside = (rows > into) & (rows < out) & on
        for i in np.where(on)[0]:                                                                    # (never thinner than a pixel)
            if not inside[:, i].any():
                inside[min(self.h - 1, max(0, int(middle[i]))), i] = True
        self.put(inside)

    def put(self, inside):
        pad = np.pad(inside, 2)
        at = lambda dy, dx: pad[2 + dy:self.h + 2 + dy, 2 + dx:self.w + 2 + dx]
        rim = inside & ~(at(-1, 0) & at(1, 0) & at(0, 1) & at(0, -1))
        outer = inside & ~at(1, 0)
        self.body[inside] = (DARK, .92)
        self.body[inside & ~at(2, 0)] = (HALF, 1)
        self.body[rim] = (HALF, 1)
        self.body[outer] = (RIM, 1)
        self.lit[inside] = 0
        self.lit[outer] = 1
        self.lit[rim & ~outer & ~at(0, 1)] = .6

    def flake(self, x, y, long, way):
        """A splinter that has come off: a slanted line of pixels."""
        for i in range(long):
            a, b = int(x + i), int(round(y + way * i))
            if 0 <= a < self.w and 0 <= b < self.h:
                self.body[b, a] = (RIM if i > long // 3 else HALF, 1)
                self.lit[b, a] = .8

    def save(self, name):
        kit.save_slash(name, self.body)
        kit.save_slash(name + '_lit', self.lit)


def drawn(*rows, **tones):
    """A small picture from rows of characters, each with its (gray, alpha)."""
    wide = max(map(len, rows))
    return np.array([[tones.get(c, (0, 0)) for c in row.ljust(wide)] for row in rows], float)


# ---------- three claws: the middle one longest, the others begin and end elsewhere
t = Tear(80, 32, 5)
t.rip(7, 71, 5.5, 1.9, 2, 2.2, 7)
t.rip(0, 79, 16.5, 3, -1.5, 3, 8)
t.rip(17, 66, 26.5, 2, -2, 2.2, 6)
for f in ((1, 9, 6, -.4), (69, 3, 7, .4), (5, 22, 7, .45), (64, 22, 9, -.3), (8, 29.5, 6, -.5), (33, 10.5, 5, .2), (46, 22, 5, -.3)):
    t.flake(*f)
t.save('dagger_claws')

# ---------- two claws, further apart, torn off at the end
t = Tear(80, 32, 12)
t.rip(1, 78, 8.5, 2.9, -2, 3, 8)
t.rip(12, 70, 23.5, 2.5, 2, 2.6, 7)
for f in ((0, 14, 8, .35), (66, 13, 11, -.35), (66, 29, 9, -.35), (4, 27, 7, -.5), (26, 17, 6, .2), (48, 16, 6, -.3)):
    t.flake(*f)
t.save('dagger_claws_two')

# ---------- a single short one, for where a blow lands
t = Tear(44, 12, 7)
t.rip(4, 39, 6, 2.4, -.6, 1.9, 6)
kit.save_slash('dagger_rip', t.body)

# ---------- the fang of a stab: a curved tooth, its point to the right, barbs that point back
W, H = 48, 20                                                                                       # (a line is drawn askew in its first and last twelfth: nothing there)
fang, lit = np.zeros((H, W, 2)), np.zeros((H, W))
u = np.clip((np.arange(W) - 4.) / 38, -.01, 1.01)
half = np.where(u < .5, .6 + 3.4 * (np.clip(u, 0, 1) / .5) ** 1.3, 4 * np.clip((1 - u) / .5, 0, 1) ** .75)
middle = 11.5 - 3.4 * np.sin(np.pi * (u * .9 + .05))
tooth = (np.abs(np.arange(H)[:, None] + .5 - middle) <= np.maximum(.5, half)) & (u >= 0) & (u <= 1)
for tip, side, long in ((13, -1, 9), (21, 1, 10), (5, 1, 8)):                                          # from its tip on the left, back to the tooth
    for k in range(long):
        a = tip + k
        b = middle[a] + side * (half[a] + 2.6 * (1 - k / long))
        for j in range(H):
            if (j + .5 - middle[a]) * side > 0 and abs(j + .5 - b) < .5 + k * .22:
                tooth[j, a] = True
for i in range(W):
    rows = np.where(tooth[:, i])[0]
    for n, j in enumerate(rows):
        share = (j + .5 - middle[i]) / max(1, half[i])
        fang[j, i] = (RIM if share < .3 or j == rows[-1] else HALF, 1)
        lit[j, i] = 1 if u[i] > .2 and -.75 < share < -.1 else .5 if n == 0 else 0
kit.save_slash('dagger_fang', fang)
kit.save_slash('dagger_fang_lit', lit)

# ---------- what it tears out of the dark: two ragged shells with the fang's way open between them
t = Tear(64, 32, 8)
rags = np.zeros((32, 64))
for y, side, x0, x1 in ((7, -1, 6, 60), (25, 1, 0, 52)):
    a, b = t.teeth(7, 6.), t.teeth(5, 2.)
    for i in range(x0, x1):
        v = (i - x0) / (x1 - x0)
        full = min(1, v / .5, (1 - v) / .16)
        for j in range(32):
            d = (j + .5 - y + side * 2 * v) * side
            if -(1 + b[i]) * full - .4 < d < (1.6 + a[i]) * full:
                rags[j, i] = .95 if d < (1.6 + a[i]) * full - 1.2 else .6
kit.save_slash('dagger_rags', rags)

# ---------- on the ground: a skid, two grooves with crumbs beside them
t = Tear(48, 16, 4)
t.rip(3, 47, 4, 1.5, .5, 1.3, 6)
t.rip(0, 40, 11.5, 1.2, -.8, 1.4, 5)
for f in ((40, 9, 4, -.3), (8, 1, 3, .4), (20, 14, 4, .2)):
    t.flake(*f)
kit.save_slash('dagger_skid', t.body)

# ---------- the pool of shadow (all round, the inside is the upper rows): solid near the feet, then ragged tongues with a lit rim
W, H = 128, 24
t = Tear(W, H, 21)
long = t.teeth(9, 9.) + t.teeth(5, 3.)
long = np.maximum(long, long[::-1] * .8)
pool = np.zeros((H, W), bool)
for i in range(W):
    pool[:int(10 + long[i]), i] = True
t.put(pool)
t.body[:1] = (DARK, .92)
kit.save_slash('dagger_pool', t.body)
t.lit[:3] = 0
kit.save_slash('dagger_pool_lit', t.lit)

# ---------- behind the heels: a thin crescent, broken up like an image that does not last
W, H = 48, 8
heel, r = np.zeros((H, W)), np.random.RandomState(2)
for i in range(W):
    for j in range(H):
        on = j >= 5 or (j >= 2 and (i // 3 + j) % 3) or (i + j * 5) % 7 == 0
        heel[j, i] = (1 if j >= 5 else .75 if j >= 3 else .5) if on and not (j < 6 and i % 11 == 4) else 0
kit.save_slash('dagger_heel', heel)

# ---------- beside the legs: a low streak of shadow, torn into lines
W, H = 64, 12
streak = np.zeros((H, W))
for j, (x0, x1, a) in enumerate(((20, 48, .5), (8, 40, .8), (28, 60, .9), (2, 62, 1), (0, 64, 1), (14, 58, 1), (4, 44, .9), (30, 54, .8), (12, 32, .6), (40, 50, .5), (0, 0, 0), (0, 0, 0))):
    streak[j + 1 if j < 10 else 0, x0:x1] = a
streak[6, 22:26] = streak[4, 36:39] = 0
kit.save_slash('dagger_streak', streak)

# ---------- particles
S = dict(o=(DARK, .95), x=(HALF, 1), W=(RIM, 1))
kit.save_fx('dagger_shred_0', drawn('......W.', '....WooW', '..Woooox', '.Wooox..', 'Woox....', '.xo.....', '..x.....', '........', **S))
kit.save_fx('dagger_shred_1', drawn('W.......', '.Wx.....', '.WooW...', '..xooW..', '...xooW.', '....xooW', '.....xx.', '......x.', **S))
kit.save_fx('dagger_shred_2', drawn('...W....', '..WoW...', '.WooW...', 'WoooW...', '.xxooW..', '....xoW.', '.....xW.', '.......W', **S))
kit.save_fx('dagger_shred_3', drawn('........', '.....WW.', '...WooW.', '.WooxW..', 'Wxoox...', '..xx....', '...x....', '........', **S))
M = dict(a=(1, .95), b=(1, .7), c=(1, .4))
kit.save_fx('dagger_wisp_0', drawn('...c....', '..bb....', '.bab..c.', '..aab...', '.c.baab.', '....bb..', '..c.b...', '........', **M))
kit.save_fx('dagger_wisp_1', drawn('..b.....', '.bab....', '.baab...', '..baab..', '.c.baab.', '..bbab..', '....b...', '........', **M))
kit.save_fx('dagger_wisp_2', drawn('.c......', '.bb..c..', '..bb....', '...bb...', '.c..bb..', '..b..b..', '...bb...', '......c.', **M))
kit.save_fx('dagger_sliver', drawn('.......b', '......a.', '.....a..', '....aa..', '...aa...', '..a.....', '.b......', 'c.......', **M))

kit.done()
