"""Screen overlays for the Door Uniqueness downsides (Pillow required). Run: python tools/model_gen/door_watcher/screens.py

textures/gui/door/watched_1..3.png   Someone Is Watching: the edge of the screen darkens to the starry sky, and (from the
                                     second stage) eyes open in it, more and nearer as the attention grows.
textures/gui/door/lost_stars.png     Lost Coordinates: stars wheeling round the edge of sight after a door goes astray.
All 256x144 (16:9), stretched over the whole screen, transparent in the middle so play stays visible.
"""
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parents[3] / 'src/main/resources/assets/circle_of_inevitability/textures/gui/door'
W, H = 256, 144
INDIGO, VIOLET, STAR, GOLD = (8, 8, 30), (40, 20, 80), (236, 242, 255), (255, 222, 140)
SCLERA, IRIS, PUPIL = (196, 206, 240), (214, 160, 60), (4, 4, 12)


def edge(x, y):
    """0 in the middle of the screen, 1 at its edge (an oval vignette)."""
    return min(1.0, math.hypot((x - W / 2) / (W / 2), (y - H / 2) / (H / 2)))


def vignette(strength, start):
    im = Image.new('RGBA', (W, H))
    px = im.load()
    rnd = random.Random(int(strength * 100))
    for y in range(H):
        for x in range(W):
            e = edge(x, y)
            t = max(0.0, (e - start) / (1 - start)) ** 1.6
            cloud = .5 + .5 * math.sin(x * .07 + y * .11) * math.sin(y * .05 - x * .03)
            c = tuple(int(INDIGO[i] + (VIOLET[i] - INDIGO[i]) * cloud * .6) for i in range(3))
            a = int(255 * strength * t)
            if a > 30 and rnd.random() < .02 * t:
                c, a = (STAR if rnd.random() < .8 else GOLD), min(255, a + 80)
            px[x, y] = c + (a,)
    return im


def eye(draw, cx, cy, w, look):
    h = w * .45
    pts = [(cx - w / 2 + w * i / 20, cy - h / 2 * (1 - (2 * i / 20 - 1) ** 2)) for i in range(21)]
    pts += [(cx + w / 2 - w * i / 20, cy + h / 2 * (1 - (1 - 2 * i / 20) ** 2)) for i in range(21)]
    draw.polygon(pts, fill=SCLERA + (230,))
    r = h * .42
    ix, iy = cx + look[0] * w * .12, cy + look[1] * h * .1
    draw.ellipse((ix - r, iy - r, ix + r, iy + r), fill=IRIS + (240,))
    draw.ellipse((ix - r * .25, iy - r * .85, ix + r * .25, iy + r * .85), fill=PUPIL + (255,))
    draw.line(pts[:21], fill=(10, 8, 26, 255), width=1)


def watched(stage):
    strength, start = ((.45, .72), (.65, .6), (.85, .48))[stage - 1]
    im = vignette(strength, start)
    if stage >= 2:
        d = ImageDraw.Draw(im)
        rnd = random.Random(stage * 7)
        count = (0, 0, 4, 9)[stage]
        for k in range(count):
            a = k / count * math.tau + rnd.uniform(-.2, .2)
            rx, ry = W / 2 * (.86 + rnd.uniform(-.04, .05)), H / 2 * (.84 + rnd.uniform(-.04, .05))
            cx, cy = W / 2 + math.cos(a) * rx, H / 2 + math.sin(a) * ry
            size = rnd.uniform(10, 16) * (1.25 if stage == 3 else 1)
            look = (-math.cos(a), -math.sin(a))                    # every eye looks in, at the bearer
            eye(d, cx, cy, size, look)
    return im


def lost_stars():
    im = Image.new('RGBA', (W, H))
    d = ImageDraw.Draw(im)
    rnd = random.Random(3)
    for arm in range(5):
        for k in range(70):
            t = k / 70
            a = arm / 5 * math.tau + t * 4.2
            r = .45 + .55 * t
            x, y = W / 2 + math.cos(a) * r * W * .55, H / 2 + math.sin(a) * r * H * .55
            alpha = int(60 + 170 * t)
            s = 1 + (rnd.random() < .25)
            c = STAR if rnd.random() < .75 else GOLD
            d.rectangle((x, y, x + s, y + s), fill=c + (alpha,))
    blur = vignette(.35, .7)
    return Image.alpha_composite(blur, im)


if __name__ == '__main__':
    OUT.mkdir(parents=True, exist_ok=True)
    for stage in (1, 2, 3):
        watched(stage).save(OUT / f'watched_{stage}.png', optimize=True)
    lost_stars().save(OUT / 'lost_stars.png', optimize=True)
    print(sorted(p.name for p in OUT.iterdir()))
