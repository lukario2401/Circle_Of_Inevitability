"""The katana's pictures: ink on paper and still water. Brush strokes that start in a blot and split into dry bristles, ripples, petals that turn over.

    python3 tools/model_gen/spirit_forge/swing_fx/katana.py [look.png]
"""
import numpy as np

from kit import done, save_fx, save_slash

# ---------- brush strokes: x = the way of the blade; the lowest rows = its cutting edge (the outer side of the arc; the very last row is not drawn)

def smooth(a, b, v):
    t = np.clip((v - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def brush(seed, press, dry, w=128, h=32, torn=.45):
    """
    One stroke of a loaded brush. Gray = how much of the vein's colour is in it: ink at its back, colour toward the cutting edge. 'press' is how wide the brush lies,
    [(where along the stroke, part of the height)]: full in the blot where it begins, thin where it passes the front. From 'dry' on it splits into bundles of
    bristles, which have gaps and end one by one; 'torn' is the part of them that is lifted off early.
    """
    r = np.random.RandomState(seed)
    gray, alpha, x = np.zeros((h, w)), np.zeros((h, w)), (np.arange(w) + .5) / w
    reach = np.zeros(w)
    for (x0, y0), (x1, y1) in zip(press, press[1:]):
        on = (x >= x0) & (x <= x1)
        reach[on] = y0 + (y1 - y0) * smooth(x0, x1, x[on])
    y = 0
    while y < h:
        n = r.randint(1, 4)
        rows, inward, tone = slice(y, min(h, y + n)), 1 - (y + n / 2) / h, r.rand()                 # inward: 0 at the cutting edge
        begin, end, open_from = .008 + r.rand() * .025, 1 - r.rand() ** 2 * (.06 + .22 * inward), dry + r.rand() * .16
        lifted = r.rand() < torn and inward > .12
        for i in range(w):
            if not begin < x[i] < end or inward > reach[i] + r.normal(0, .014):
                continue
            left = np.clip((x[i] - open_from) / (end - open_from + .02), 0, 1)
            if lifted and .05 < left < .55 or left > .12 and r.rand() < left * .3:                  # the paper shows through
                continue
            part = inward / max(.3, reach[i])                                                       # 0 at the edge, 1 at the stroke's back
            light = 1.05 - 1.5 * part + .22 * (tone - .5) + .3 * left * (tone > .5)
            gray[rows, i] = np.clip(round(light * 7) / 7, .1, 1)
            alpha[rows, i] = np.clip(.9 - .25 * left - (.12 if tone < .35 else 0), .3, 1)
        y += n
    edge_ = slice(h - 4, h)
    gray[edge_, 3:w - 2], alpha[edge_, 3:w - 2] = np.maximum(gray[edge_, 3:w - 2], .85), np.maximum(alpha[edge_, 3:w - 2], .7)
    for _ in range(10):                                                                             # blots thrown off where the brush was set down
        n, cx, cy = r.choice([1, 1, 2]), r.randint(0, int(w * .3)), r.randint(0, int(h * .5))
        gray[cy:cy + n, cx:cx + n], alpha[cy:cy + n, cx:cx + n] = .12, .9
    return np.stack([gray, alpha], -1)


def edge(w=128, h=32):
    """The razor line: only the outermost rows of the same ribbon, so that it lies on the stroke's cutting edge from everywhere."""
    a = np.zeros((h, w))
    a[h - 2, 4:w - 2] = 1
    a[h - 3, 22:w - 14] = 1
    a[h - 4, 40:96] = .4
    return a


def hairline(w=128, h=32):
    """What stays in the air afterwards."""
    a = np.zeros((h, w))
    a[h - 2, 3:w - 3] = 1
    for x in (19, 20, 47, 88, 89, 90, 113):
        a[h - 2, x] = 0
    return a


def draw_stroke(w=128, h=16):
    """The draw cut: one thin line of ink through the whole width of the world; a small press at the start, two or three bristles at the end."""
    r = np.random.RandomState(4)
    gray, alpha = np.zeros((h, w)), np.zeros((h, w))
    for i in range(2, w - 1):
        x = i / w
        n = 10 if x < .05 else 11 if x < .09 else max(4, round(11 - 22 * (x - .09))) if x < .45 else 4 if x < .62 else 4 + int((x - .62) * 18)
        for k in range(1, n):
            if x > .68 and k in (4, 7) or x > .8 and (k % 3 == 2 or r.rand() < .2) or k > 4 and x > .93:
                continue
            gray[h - 1 - k, i], alpha[h - 1 - k, i] = (.9, .9) if k < 3 else (.1 + .3 * (k == 5) + .25 * (x > .8), .9 - .15 * x)
    for x, y in ((3, 2), (7, 1), (8, 1), (13, 3), (18, 2), (23, 4)):
        gray[y, x], alpha[y, x] = .12, .9
    return np.stack([gray, alpha], -1)


def cut_mark(w=64, h=8):
    """Across the body of the one who is hit: a short stroke, set down on one side and running dry on the other."""
    r = np.random.RandomState(8)
    gray, alpha = np.zeros((h, w)), np.zeros((h, w))
    for i in range(w):
        x = (i + .5) / w
        half = 3.5 * min(1, x / .1) ** .5 * (1 - .75 * smooth(.15, .7, x))
        for y in range(h):
            if abs(y - 3.5) <= half and not (x > .55 and r.rand() < .25):
                gray[y, i], alpha[y, i] = .12 + .5 * (y in (3, 4)), .92 - .2 * x
    return np.stack([gray, alpha], -1)


def split(w=128, h=8):
    """Where the last cut goes into the ground: a white line in ink, for a flat ribbon (so in its very middle, and not at its ends)."""
    r = np.random.RandomState(6)
    gray, alpha = np.zeros((h, w)), np.zeros((h, w))
    for i in range(13, w - 13):
        half = 3 if i < w * .3 else 2 if i < w * .75 else 1
        for y in range(4 - half, 4 + half):
            if y in (3, 4) or r.rand() < 1.15 - i / w * .7:
                gray[y, i], alpha[y, i] = (1, 1) if y in (3, 4) else (.14, .85)
    return np.stack([gray, alpha], -1)


# ---------- water

def ripple(seed, w=128, h=8, thick=2):
    """A ring on still water: a line that swells and thins, with a paler one just inside it, both broken where the light slips off."""
    r, t = np.random.RandomState(seed), np.arange(128) / 128 * 2 * np.pi
    a, swell = np.zeros((h, w)), np.sin(t * 3 + r.rand() * 6) + .6 * np.sin(t * 7 + r.rand() * 6)
    for i in range(w):
        a[5, i] = .95 if swell[i] > -1.15 else 0
        if thick > 1 and swell[i] > .1:
            a[6, i] = .8
        if swell[i] < .35:
            a[2, i] = .5
    return a


WAVE = ("                                ",
        "              ####              ",
        "            ##ooo+##            ",
        "           #oo.   .+#           ",
        "          #oo.  #+  #           ",
        "         #oo.   .##.#           ",
        "        #oo.      .+            ",
        "      ##ooo.                    ",
        "    ##oo.oo..                   ",
        "####oo..ooo...        ..########",
        "oooo..oooo....  ......oooooooooo",
        "..oooooo. ....ooooooo.....oooo..",
        " ...      ..              ...   ")


def curl(w=96, h=16):
    """Water round the ankles: low waves that roll over into a curl, as in a print. Row 0 is the inner side, which is the lower one for an arc seen from outside."""
    one = np.array([[{'#': (1, 1), '+': (.9, .8), 'o': (.6, .6), '.': (.5, .35), ' ': (1, 0)}[c] for c in row] for row in WAVE], float)
    a = np.zeros((h, w, 2))
    for k, x in enumerate(range(0, w, 32)):
        a[h - 2 - len(one):h - 2, x:x + 32] = one
    return a


# ---------- particles

def picture(rows):
    """Characters to gray: # white, + light, o middle, . dark, space nothing."""
    tone = {'#': 1, '+': .84, 'o': .62, '.': .4, ' ': 0}
    g = np.array([[tone[c] for c in row.ljust(8)] for row in rows])
    return np.stack([g, (g > 0) * 1.], -1)


PETAL = [picture(p) for p in (
    ("        ", "  ## ## ", " #######", " ######+", "  #####+", "  ####+ ", "   ##+  ", "    o   "),         # its face, with the notch
    ("        ", "   # ## ", "  #####+", "  #####+", "  ####+ ", "   ##+  ", "   #+   ", "        "),         # turning
    ("        ", "     #  ", "    ##  ", "    #+  ", "   ##   ", "   #+   ", "   +    ", "        "),         # on edge
    ("        ", "  ++ ++ ", " +ooooo ", " oooooo ", "  ooo.. ", "  oo..  ", "   o.   ", "        "))]         # its back, in shadow
DROPS = [picture(p) for p in (
    ("        ", "   ##   ", "  ####  ", "  ####  ", "  ####  ", "   ##   ", "        ", "        "),
    ("       #", "        ", "  ##    ", " ####   ", " #####  ", "  ####  ", "   ##   ", " #      "))]


save_slash('katana_brush_fall', brush(3, [(0, .3), (.06, .86), (.17, .95), (.32, .7), (.5, .34), (.66, .28), (.84, .8), (1, .8)], .62))
save_slash('katana_brush_rise', brush(12, [(0, .25), (.05, .8), (.13, .84), (.37, .28), (.6, .62), (.84, .98), (1, 1)], .5))
save_slash('katana_brush_great', brush(21, [(0, .3), (.06, .92), (.2, 1), (.36, .8), (.56, .36), (.72, .28), (.88, .95), (1, 1)], .68))
save_slash('katana_draw', draw_stroke())
save_slash('katana_edge', edge())
save_slash('katana_hair', hairline())
save_slash('katana_cut', cut_mark())
save_slash('katana_split', split())
save_slash('katana_ripple', ripple(2))
save_slash('katana_curl', curl())
for i, p in enumerate(PETAL):
    save_fx(f'katana_petal_{i}', p)
for i, p in enumerate(DROPS):
    save_fx(f'katana_drop_{i}', p)
done()
