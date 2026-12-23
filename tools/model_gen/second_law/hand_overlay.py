"""The Left Hand as it is seen by someone it holds: two pictures as wide as the screen, textures/gui/second_law/left_hand.png (the
hand, before nothing) and left_hand_veins.png (its veins alone, lit; client/second_law/LeftHandOverlay lets them beat).

    python3 tools/model_gen/second_law/highest.py overlay

The hand is a landscape: every finger a row of round hills, the palm a few wide ones, melted into each other. From its slopes
come light and gloss, from its thickness how much shines through.
"""
import math
import os

import numpy as np
from PIL import Image

from kit import art

W, H, BIG = 768, 432, 2                                                # its size, and how much larger it is drawn
rgb, ramp, blur, soft_noise = art.rgb, art.ramp, art.blur, art.soft_noise

# in units of the picture's height, 0, 0 = its middle, y down. The palm looks at us: the thumb of a left hand is on our left
FINGERS = [[(-.245, -.02), (-.315, -.23), (-.375, -.43), (-.42, -.6)], [(-.08, -.09), (-.105, -.32), (-.125, -.54), (-.135, -.74)],
           [(.09, -.085), (.12, -.3), (.145, -.5), (.16, -.69)], [(.245, .0), (.315, -.17), (.375, -.33), (.42, -.47)]]
THICK = (.094, .101, .098, .085)
THUMB, THUMB_THICK = [(-.23, .33), (-.4, .2), (-.55, .06), (-.66, -.1)], .11
PALM = [((-.12, .07), .2), ((.1, .06), .2), ((.2, .16), .155), ((-.19, .17), .165), ((-.1, .33), .205), ((.11, .34), .2), ((0, .2), .24), ((0, .56), .21), ((0, .8), .22)]


def along(pts, n=46):
    pts = np.array(art.smooth(pts, 24))
    step = np.concatenate([[0], np.cumsum(np.hypot(*np.diff(pts, axis=0).T))])
    t = np.linspace(0, step[-1], n)
    return np.column_stack([np.interp(t, step, pts[:, i]) for i in (0, 1)])


def swollen(t, thick):
    """A finger's thickness along it: three sausages with tight joints, a round tip."""
    waist = .19 * (math.exp(-((t - .36) / .05) ** 2) + math.exp(-((t - .67) / .045) ** 2) + .7 * math.exp(-((t - .02) / .06) ** 2))
    return thick * (1.06 - waist - .12 * t) * math.sqrt(max(0, 1 - max(0, (t - .93) / .1) ** 2))


class Field:
    def __init__(self):
        self.w, self.h = W * BIG, H * BIG
        ys, xs = np.mgrid[0:self.h, 0:self.w]
        self.x, self.y = (xs + .5 - self.w / 2) / self.h, (ys + .5 - self.h / 2) / self.h
        self.r = np.random.RandomState(5)

    def hills(self, spots):
        z = np.full(self.x.shape, -1.0)
        for (cx, cy), r in spots:
            z = np.maximum(z, r * r - (self.x - cx) ** 2 - (self.y - cy) ** 2)
        return np.sqrt(np.clip(z, 0, None))

    def lines(self, paths):
        """paths: (points, width as a function of 0..1), all in the picture's own units."""
        ink = art.Ink(self.w, self.h, big=1)
        ink.kx = ink.ky = self.h
        for pts, width in paths:
            ink.line([(p[0] + W / H / 2, p[1] + .5) for p in pts], width)
        return np.asarray(ink.img, float) / 255


def soft(field, r):
    """Blurs any field of numbers, without the steps that a picture's 256 greys would leave in a slope."""
    pad = int(r * 4) + 2
    wide = np.pad(field, pad, 'edge')
    fy, fx = np.fft.fftfreq(wide.shape[0])[:, None], np.fft.rfftfreq(wide.shape[1])[None]
    out = np.fft.irfft2(np.fft.rfft2(wide) * np.exp(-2 * (math.pi * r) ** 2 * (fx ** 2 + fy ** 2)), wide.shape)
    return out[pad:-pad, pad:-pad]


def vessels(f):
    """They come up out of the wrist and fork into the fingers."""
    out, rnd = [], f.r

    def run(pts, width, side=True):
        way = along(pts, 40)
        way = way + np.column_stack([np.convolve(rnd.randn(40), np.ones(7) / 7, 'same') * .012 for _ in (0, 1)])
        out.append((way, lambda t, w=width: w * (1 - .55 * t)))
        if not side:
            return
        for k in range(4, 36, 5):                                      # twigs
            d = way[min(39, k + 2)] - way[k]
            a = math.atan2(d[1], d[0]) + (1 if (k // 5) % 2 else -1) * (.6 + .5 * rnd.rand())
            long = .035 + .06 * rnd.rand()
            p = [way[k] + np.array([math.cos(a + .5 * s), math.sin(a + .5 * s)]) * long * s for s in np.linspace(0, 1, 8)]
            out.append((p, lambda t, w=width: w * .5 * (1 - .8 * t)))
    for i, pts in enumerate(FINGERS):
        foot = np.array(pts[0])
        start = np.array([foot[0] * .35 + .015 * i, .5])
        run([start, (start + foot) / 2 + (foot[0] * .18, .05), foot, *[np.array(p) + (.012 * (-1) ** j, 0) for j, p in enumerate(pts[1:])]], .0125)
        run([start + (.03, .02), (start + foot) / 2 + (.05, .02), foot + (.035, -.02), np.array(pts[1]) + (.03, .02), np.array(pts[2]) + (.022, 0)], .007)
    run([(-.08, .52), (-.2, .42), (-.33, .27), *[np.array(p) for p in THUMB[2:]]], .012)
    for i in range(7):
        a = rnd.rand() * 6.28
        c = np.array([(rnd.rand() - .5) * .45, .12 + rnd.rand() * .3])
        run([c, c + np.array([math.cos(a), math.sin(a)]) * .08, c + np.array([math.cos(a + .6), math.sin(a + .6)]) * .16], .0055, i % 2 == 0)
    return out


def main(assets):
    f = Field()
    parts = [f.hills([(p, swollen(i / 45, k)) for i, p in enumerate(along(pts))]) for pts, k in zip(FINGERS, THICK)]
    parts.append(f.hills([(p, swollen(i / 45, THUMB_THICK) * (1 + .35 * max(0, .35 - i / 45))) for i, p in enumerate(along(THUMB))]))
    palm = f.hills(PALM) * .72
    z = (sum(p ** 7 for p in parts) + palm ** 7) ** (1 / 7)
    mask = blur((z > .004).astype(float), 1.2)
    # everything that slopes is softened with soft(), what is only colour with blur()
    # sores: small tight hills on it
    sores = [((-.2, .24), .034), ((.19, .1), .028), ((.06, .36), .04), ((-.06, .02), .02), ((.27, .27), .024), ((-.43, .17), .024), ((-.115, -.4), .019), ((.34, -.24), .017), ((-.02, .22), .017), ((.13, .24), .016), ((.135, -.17), .015)]
    sore = np.zeros_like(z)
    for (cx, cy), r in sores:
        d = np.hypot(f.x - cx, f.y - cy) / r
        sore = np.maximum(sore, np.clip(1.15 - d, 0, 1) * (d < 1.15))
        z = z + r * .75 * np.sqrt(np.clip(1 - d ** 2, 0, None)) + r * .22 * np.exp(-((d - 1.1) / .4) ** 2) * (z > 0)
    # what lies over it and in it
    creases = []
    for pts, k in list(zip(FINGERS, THICK)) + [(THUMB, THUMB_THICK)]:
        way = along(pts, 100)
        for at in (35, 38, 66, 69, 3) if pts is not THUMB else (40, 43, 70):
            d = way[min(99, at + 2)] - way[max(0, at - 2)]
            n = np.array([-d[1], d[0]]) / np.hypot(*d)
            arc = [way[at] + n * k * s * .84 + d / np.hypot(*d) * k * .12 * (1 - s * s) for s in np.linspace(-1, 1, 14)]
            creases.append((arc, lambda t: .0052 * math.sin(math.pi * min(1, max(.02, t))) + .001))
    lines = [([(-.3, .06), (-.17, .045), (0, .075), (.16, .055), (.29, -.01)], .011), ([(-.29, .13), (-.14, .17), (.03, .17), (.2, .22)], .010), ([(-.2, .06), (-.09, .17), (-.05, .32), (-.09, .47)], .012), ([(.05, .1), (.035, .28), (.055, .45)], .006),
             ([(-.17, .5), (0, .475), (.17, .5)], .008), ([(-.16, .485), (0, .457), (.16, .485)], .005)]
    creases += [(along(p, 40), lambda t, w=w: w * (.35 + .65 * math.sin(math.pi * min(1, max(.02, t))))) for p, w in lines]
    cut = blur(f.lines(creases), 1.6)
    z = z - .011 * soft(cut, 2.5) * mask
    vein = f.lines(vessels(f))
    z = z + .006 * soft(vein, 2.5) * mask
    skin = soft_noise(f.w, f.h, 9, 31) * .5 + soft_noise(f.w, f.h, 22, 32) * .5
    z = soft(z, 2.0) + .0022 * skin * mask
    gy, gx = np.gradient(z * f.h)
    n = np.dstack([-gx, -gy, np.full_like(z, 1.15)])
    n /= np.linalg.norm(n, axis=2, keepdims=True)
    light, eye = np.array([-.45, -.62, .64]), np.array([0, 0, 1.])
    lit = np.clip(n @ (light / np.linalg.norm(light)), 0, 1)
    half = light / np.linalg.norm(light) + eye
    gloss = np.clip(n @ (half / np.linalg.norm(half)), 0, 1)
    thick = np.clip(soft(z, 5) / .17, 0, 1)
    rim = np.clip(1 - n[..., 2], 0, 1)

    big = soft_noise(f.w, f.h, 150, 33)
    t = .16 + lit * .5 + rim ** 2 * .3 - thick * .12 + (big - .5) * .2 + (skin - .5) * .1
    c = ramp(t, '0E1328', '232E5C', '3C5196', '5F7CC4', '92ADE6', 'CFE0FF')
    patch = np.clip((soft_noise(f.w, f.h, 120, 35) - .52) * 5, 0, 1)
    c = c * (1 - .42 * patch[..., None]) + np.array([106, 72, 140]) * (lit * .8 + .35)[..., None] * .42 * patch[..., None]
    # bones, deep in it
    bones = []
    for pts, k in list(zip(FINGERS, THICK)) + [(THUMB, THUMB_THICK)]:
        way = along(pts, 100)
        for a, b in ((4, 34), (39, 65), (70, 95)):
            bones.append((way[a:b], lambda q, k=k: k * (.42 + .3 * abs(2 * q - 1) ** 3)))
        foot = np.array(pts[0])
        if pts is not THUMB:
            bones.append(([foot + (np.array([foot[0] * .35, .42]) - foot) * s for s in np.linspace(.06, 1, 12)], lambda q, k=k: k * (.4 + .3 * abs(2 * q - 1) ** 3)))
    for i, (x, y) in enumerate(((-.1, .47), (-.03, .455), (.05, .46), (.12, .48), (-.06, .52), (.03, .52), (.1, .54))):
        bones.append(([(x, y), (x + .02, y + .006)], lambda q: .058))
    bone = blur(f.lines(bones), 7)
    deep = .66 * bone * (.55 + .45 * thick)
    c = c * (1 - deep[..., None]) + np.array([16, 20, 44]) * deep[..., None]
    side = np.clip(blur(f.lines(bones), 9) - blur(f.lines(bones), 4), 0, 1)
    c += side[..., None] * np.array([84, 110, 175]) * .8
    low = np.clip(blur(vein, 5) * .75 + blur(vein, 1.6) * .75, 0, 1) * mask
    c = c * (1 - .68 * low[..., None]) + np.array([38, 22, 74]) * .68 * low[..., None]
    c = c * (1 - .72 * np.clip(cut * 1.1, 0, 1)[..., None]) + np.array([10, 12, 30]) * .72 * np.clip(cut * 1.1, 0, 1)[..., None]
    s = np.clip(sore * 1.4, 0, 1)
    c = c * (1 - s[..., None]) + ramp(np.clip(sore * .8 + lit * .35 - .1, 0, 1), '4A4A50', '6F7A22', 'B7C23A', 'E4EA8E', 'FBFBD8') * s[..., None]
    shine = gloss ** 80 * .85 + gloss ** 14 * .13
    shine *= .5 + .7 * np.clip((soft(soft_noise(f.w, f.h, 13, 37), 3) - .3) * 3, 0, 1)
    c = c + np.clip(shine, 0, 1)[..., None] * (np.array([238, 246, 255]) - c * .6)
    glow = rim ** 3.2 * mask
    c = c + glow[..., None] * np.array([70, 100, 180])
    # behind it: nothing, and rings in the nothing
    q = np.hypot(f.x * .82, f.y + .06) + (soft_noise(f.w, f.h, 190, 41) - .5) * .12
    rings = sum(np.exp(-((q - r) / w) ** 2) * p for r, w, p in ((.42, .008, .5), (.56, .016, .55), (.71, .010, .45), (.88, .02, .3)))
    back = ramp(np.clip(1.0 - q * 1.05 + (soft_noise(f.w, f.h, 90, 42) - .5) * .3, 0, 1), '04050B', '0A0E20', '1C2650')
    back = back + rings[..., None] * np.array([62, 84, 158])
    shade = np.clip(blur(mask, 40) * 1.2, 0, 1)[..., None]              # it stands before it
    back = back * (1 - .72 * shade) + np.array([3, 4, 10]) * .72 * shade
    halo = np.clip(blur(mask, 10) - mask, 0, 1)[..., None]
    back = back + halo * np.array([48, 66, 128])
    c = back * (1 - mask[..., None]) + c * mask[..., None]
    c = c * (1 - .55 * np.clip((np.hypot(f.x * .62, f.y) - .38) / .5, 0, 1)[..., None] ** 1.5)
    alpha = np.clip(.95 + .05 * mask, 0, 1)

    small = lambda a: a.reshape(H, BIG, W, BIG, -1).mean((1, 3))
    folder = os.path.join(assets, 'textures/gui/second_law')
    a = np.dstack([small(np.clip(c, 0, 255)), small(alpha) * 255]).round().astype('uint8')
    paths = [os.path.join(folder, n) for n in ('left_hand.png', 'left_hand_veins.png')]
    Image.fromarray(a, 'RGBA').save(paths[0])
    v = np.clip(blur(vein, 1.2) * .8 + blur(vein, 7) * .7, 0, 1) * mask
    v = small(v)[..., 0]
    Image.fromarray(np.dstack([ramp(v, '4A3AA0', '6F8CF0', 'B9CCFF'), v * 235]).round().astype('uint8'), 'RGBA').save(paths[1])
    return paths
