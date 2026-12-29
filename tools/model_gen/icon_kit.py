"""Draws wheel icons (32x32), Pathway icons (16x16) and small pictures for the screen as pixel art, for any Pathway. Each icon is one function;
the kit gives it light from the upper left and a dark rim in the colour of its family, so that a whole key reads as one set.

    from icon_kit import Icons, star, door, person ...

    icons = Icons('door_pathway', {'space': 'space colour RRGGBB', ...})

    @icons.icon('space')                      # the family: a name out of the dictionary, or 'RRGGBB'
    def blink(p):
        p.poly([(4, 28), (16, 4), (28, 28)], 'FFD080')
        star(p, 16, 12, 6, 'FFFFFF')

    icons.write()                             # textures/gui/ability_menus/door_pathway/blink.png, and so on
    icons.sheet('/tmp/icons.png')             # all of them on one page, to look at

Coordinates are those of the finished icon (0 to 32, y downwards); it is drawn eight times as large and scaled down.
door_pathway/icons.py is the one to copy. Colours: 'RRGGBB', 'RRGGBBAA' or tuples.
"""
import math
import pathlib

import numpy as np
from PIL import Image, ImageDraw, ImageFont

S = 8
GUI = pathlib.Path(__file__).resolve().parents[2] / 'src/main/resources/assets/circle_of_inevitability/textures/gui'
MODEL_FX = GUI.parent / 'model_fx'
INK, WHITE, NIGHT = '14121E', 'F6F8FF', '141A44'


def rgb(c):
    if isinstance(c, str):
        c = tuple(int(c[i:i + 2], 16) for i in range(0, len(c), 2))
    return tuple(c) if len(c) == 4 else (*c, 255)


def mix(a, b, t):
    a, b = rgb(a), rgb(b)
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


class Pen:
    """What an icon function gets. Everything is filled with 'fill'; edge: a darker line round it (None: no line)."""

    def __init__(self, size=32, tint='FFFFFF'):
        self.size, self.tint = size, tint
        self.image = Image.new('RGBA', (size * S, size * S), (0, 0, 0, 0))
        self.d = ImageDraw.Draw(self.image)

    def poly(self, points, fill, edge=None, width=1.0):
        pts = [(x * S, y * S) for x, y in points]
        self.d.polygon(pts, fill=rgb(fill))
        if edge:
            self.d.line(pts + pts[:2], fill=rgb(edge), width=round(width * S), joint='curve')

    def box(self, x0, y0, x1, y1, fill, edge=None, width=1.0):
        self.poly([(x0, y0), (x1, y0), (x1, y1), (x0, y1)], fill, edge, width)

    def oval(self, x, y, rx, ry=None, fill=WHITE, edge=None, width=1.0):
        ry = rx if ry is None else ry
        self.d.ellipse([(x - rx) * S, (y - ry) * S, (x + rx) * S, (y + ry) * S], fill=rgb(fill) if fill else None, outline=rgb(edge) if edge else None, width=round(width * S))

    def line(self, points, fill, width=2.0):
        self.d.line([(x * S, y * S) for x, y in points], fill=rgb(fill), width=max(1, round(width * S)), joint='curve')
        for x, y in points:                                            # round ends and joints
            r = width / 2 * .98
            self.d.ellipse([(x - r) * S, (y - r) * S, (x + r) * S, (y + r) * S], fill=rgb(fill))

    def arc(self, x, y, r, a0, a1, fill, width=2.0, ry=None, n=40):
        """Part of a ring; angles as on a clock face: 0 up, 0.25 right."""
        ry = r if ry is None else ry
        pts = [(x + math.sin(math.tau * (a0 + (a1 - a0) * i / n)) * r, y - math.cos(math.tau * (a0 + (a1 - a0) * i / n)) * ry) for i in range(n + 1)]
        self.line(pts, fill, width)

    def picture(self, img, points):
        """A picture (an Image, or a file under textures/model_fx) within an outline."""
        if isinstance(img, str):
            img = Image.open(MODEL_FX / (img + '.png'))
        img = img.convert('RGBA')
        img = img.crop((0, 0, img.width, min(img.height, img.width * 3)))
        xs, ys = [x for x, _ in points], [y for _, y in points]
        x0, y0, x1, y1 = min(xs), min(ys), max(xs), max(ys)
        w, h = round((x1 - x0) * S), round((y1 - y0) * S)
        # fill the box without stretching
        k = max(w / img.width, h / img.height)
        img = img.resize((max(1, round(img.width * k)), max(1, round(img.height * k))), Image.LANCZOS if k < 1 else Image.NEAREST)
        img = img.crop(((img.width - w) // 2, (img.height - h) // 2, (img.width - w) // 2 + w, (img.height - h) // 2 + h))
        mask = Image.new('L', self.image.size, 0)
        ImageDraw.Draw(mask).polygon([(x * S, y * S) for x, y in points], fill=255)
        layer = Image.new('RGBA', self.image.size, (0, 0, 0, 0))
        layer.paste(img, (round(x0 * S), round(y0 * S)))
        layer.putalpha(Image.fromarray((np.asarray(layer.getchannel('A'), float) * (np.asarray(mask) / 255)).astype('uint8')))
        self.image.alpha_composite(layer)
        self.d = ImageDraw.Draw(self.image)

    def text(self, words, x, y, fill, size=8):
        self.d.text((x * S, y * S), words, fill=rgb(fill), font=ImageFont.load_default(size * S), anchor='mm')


def finish(pen, rim=True, light=.16):
    """Down to its true size: hard pixels, light from the upper left, a dark rim in the family's colour."""
    n = pen.size
    img = np.asarray(pen.image.resize((n, n), Image.LANCZOS), float)
    solid = img[..., 3] >= 118
    out = img[..., :3].copy()
    pad = np.pad(solid, 1)
    around = [pad[1 + dy:n + 1 + dy, 1 + dx:n + 1 + dx] for dx, dy in ((-1, 0), (0, -1), (1, 0), (0, 1))]
    lit = solid & (~around[0] | ~around[1])
    dim = solid & (~around[2] | ~around[3]) & ~lit
    y, x = np.mgrid[0:n, 0:n] / n
    out *= (1 + light * (.5 - (x + y) / 2) * 1.2)[..., None]
    out[lit] += (255 - out[lit]) * light
    out[dim] *= 1 - light * 1.3
    alpha = np.where(solid, 255, 0)
    if rim:
        edge = ~solid & (around[0] | around[1] | around[2] | around[3])
        out[edge] = np.array(mix(pen.tint, '06060E', .78)[:3])
        alpha[edge] = 255
    return Image.fromarray(np.dstack([np.clip(out, 0, 255), alpha]).astype('uint8'), 'RGBA')


class Icons:
    def __init__(self, folder, families=None, home='ability_menus'):
        self.folder, self.families, self.home = folder, families or {}, home
        self.drawn = {}

    def tint(self, family):
        return self.families.get(family, family)

    def icon(self, family, name=None, size=32, home=None, rim=True):
        """home: another folder under textures/gui than ability_menus/<folder>."""
        def keep(draw):
            self.drawn[name or draw.__name__.strip('_')] = (draw, self.tint(family), size, home, rim)
            return draw
        return keep

    def image(self, name):
        draw, tint, size, _, rim = self.drawn[name]
        pen = Pen(size, tint)
        draw(pen)
        return finish(pen, rim)

    def write(self):
        kept = set()
        for name, (_, _, _, home, _) in self.drawn.items():
            path = GUI / (home or f'{self.home}/{self.folder}') / f'{name}.png'
            path.parent.mkdir(parents=True, exist_ok=True)
            self.image(name).save(path)
            kept.add(path)
        for old in (GUI / self.home / self.folder).glob('*.png'):      # an icon that is no longer drawn
            if old not in kept:
                old.unlink()
        return len(kept)

    def sheet(self, out, columns=12, zoom=3, title=''):
        cell = 32 * zoom
        names = list(self.drawn)
        rows = (len(names) + columns - 1) // columns
        page = Image.new('RGB', (columns * (cell + 26) + 20, rows * (cell + 34) + 60), (38, 38, 46))
        d = ImageDraw.Draw(page)
        d.text((16, 12), title or self.folder, font=ImageFont.load_default(24), fill=(240, 230, 200))
        for i, name in enumerate(names):
            x, y = 16 + i % columns * (cell + 26), 54 + i // columns * (cell + 34)
            d.rectangle([x - 3, y - 3, x + cell + 2, y + cell + 2], fill=(58, 58, 68))
            img = self.image(name)
            k = cell // img.width
            img = img.resize((img.width * k, img.height * k), Image.NEAREST)
            page.paste(img, (x, y), img)
            d.text((x + cell / 2, y + cell + 12), name.replace('_', ' ')[:20], font=ImageFont.load_default(11), fill=(200, 200, 210), anchor='mm')
        page.save(out)


# ------------------------------------------------------------------ things many icons need

def star(p, x, y, r, fill, points=4, thin=.3, spin=0.0, core=None):
    pts = []
    for i in range(points * 2):
        a = math.tau * (i / (points * 2) + spin)
        k = r if i % 2 == 0 else r * thin
        pts.append((x + math.sin(a) * k, y - math.cos(a) * k))
    p.poly(pts, fill)
    if core:
        star(p, x, y, r * .5, core, points, .42, spin)


def rays(p, x, y, r0, r1, n, fill, width=1.6, spin=0.0):
    for i in range(n):
        a = math.tau * (i / n + spin)
        p.line([(x + math.sin(a) * r0, y - math.cos(a) * r0), (x + math.sin(a) * r1, y - math.cos(a) * r1)], fill, width)


def ring(p, x, y, r, fill, width=2.0, ry=None):
    p.arc(x, y, r, 0, 1, fill, width, ry)


def arrow(p, points, fill, width=2.4, head=5.0):
    (x0, y0), (x1, y1) = points[-2], points[-1]
    far = math.hypot(x1 - x0, y1 - y0) or 1
    dx, dy = (x1 - x0) / far, (y1 - y0) / far
    p.line(points[:-1] + [(x1 - dx * head * .8, y1 - dy * head * .8)], fill, width)
    p.poly([(x1, y1), (x1 - dx * head - dy * head * .62, y1 - dy * head + dx * head * .62), (x1 - dx * head + dy * head * .62, y1 - dy * head - dx * head * .62)], fill)


def person(p, x, y, h, fill, face=None, arms='down', legs=True):
    """A small standing person, its feet at (x, y). arms: down, up, out, one."""
    r = h * .16
    top = y - h
    p.oval(x, top + r, r, fill=face or fill)
    hip = y - (h * .36 if legs else 0)
    p.poly([(x - h * .16, top + r * 2.25), (x + h * .16, top + r * 2.25), (x + h * .14, hip), (x - h * .14, hip)], fill)
    if legs:
        for s in (-1, 1):
            p.line([(x + s * h * .075, hip - 1), (x + s * h * .09, y - h * .04)], fill, h * .12)
    for s in (-1, 1):
        up = arms == 'up' or (arms == 'one' and s > 0)
        end = (x + s * h * .32, top + r * .6) if up else (x + s * h * .4, top + r * 2.8) if arms == 'out' else (x + s * h * .24, hip - h * .02)
        p.line([(x + s * h * .17, top + r * 2.6), end], fill, h * .1)


def eye(p, x, y, r, iris, white='F4F2E8', pupil=INK, lid=None):
    pts = [(x + math.cos(math.pi * i / 12) * r, y - math.sin(math.pi * i / 12) * r * .62) for i in range(13)]
    pts += [(x - math.cos(math.pi * i / 12) * r, y + math.sin(math.pi * i / 12) * r * .62) for i in range(1, 12)]
    p.poly(pts, white, lid, r * .16)
    p.oval(x, y, r * .5, fill=iris)
    p.oval(x, y, r * .22, fill=pupil)


def keyhole(p, x, y, h, fill):
    """Its middle at (x, y), h high."""
    p.oval(x, y - h * .2, h * .3, fill=fill)
    p.poly([(x - h * .12, y - h * .1), (x + h * .12, y - h * .1), (x + h * .27, y + h * .5), (x - h * .27, y + h * .5)], fill)


def key(p, x0, y0, x1, y1, fill, gem=None, k=1.0):
    """From its ring at (x0, y0) to its tip at (x1, y1)."""
    far = math.hypot(x1 - x0, y1 - y0)
    dx, dy = (x1 - x0) / far, (y1 - y0) / far
    r = 4.4 * k
    p.line([(x0 + dx * r, y0 + dy * r), (x1, y1)], fill, 2.4 * k)
    p.arc(x0, y0, r, 0, 1, fill, 2.2 * k)
    if gem:
        p.oval(x0, y0, 1.7 * k, fill=gem)
    for t, l in ((1, 4.6), (.8, 3.4)):
        x, y = x0 + (x1 - x0) * t - dx * k, y0 + (y1 - y0) * t - dy * k
        p.line([(x, y), (x - dy * l * k, y + dx * l * k)], fill, 2.2 * k)


def arch(x0, y0, x1, y1, n=10):
    """The outline of an arched opening."""
    r = (x1 - x0) / 2
    c = (x0 + x1) / 2
    return [(x0, y1), (x0, y0 + r)] + [(c - math.cos(math.pi * i / n) * r, y0 + r - math.sin(math.pi * i / n) * r) for i in range(1, n)] + [(x1, y0 + r), (x1, y1)]


def gable(x0, y0, x1, y1):
    return [(x0, y1), (x0, y0 + (x1 - x0) * .42), ((x0 + x1) / 2, y0), (x1, y0 + (x1 - x0) * .42), (x1, y1)]


def square(x0, y0, x1, y1):
    return [(x0, y1), (x0, y0), (x1, y0), (x1, y1)]


def door(p, x0, y0, x1, y1, frame, inside, leaf=None, open_=0.0, shape=arch, bar=2.0, knob='FFE6A0', star_=None):
    """A Door within the box. inside: a colour or a picture ('door_pathway/way_end'). open_: 0 shut .. 1 wide open, its leaf swings to the left."""
    p.poly(shape(x0, y0, x1, y1), frame)
    hole = shape(x0 + bar, y0 + bar, x1 - bar, y1)
    if '/' in inside:
        p.picture(inside, hole)
    else:
        p.poly(hole, inside)
    if leaf:
        w = (x1 - x0 - bar * 2)
        if open_ <= 0:
            p.poly(hole, leaf)
            p.line([((x0 + x1) / 2, y0 + bar + 2), ((x0 + x1) / 2, y1 - 1)], mix(leaf, INK, .4), .8)
            p.oval(x1 - bar - 2.2, (y0 + y1) / 2 + 1.4, 1.1, fill=knob)
            if star_:
                star(p, (x0 + x1) / 2, (y0 + y1) / 2 - 2, w * .36, star_)
        else:
            out = w * (.25 + .55 * open_)
            top = y0 + bar + w * .3
            p.poly([(x0 + bar, top), (x0 + bar - out, top + 2.6), (x0 + bar - out, y1 + 2.2), (x0 + bar, y1)], leaf, mix(leaf, INK, .45), .7)
            p.oval(x0 + bar - out + 1.7, (top + y1) / 2 + 1.6, 1.0, fill=knob)


def padlock(p, x, y, w, body, bow='DDE4F4', open_=False, hole=INK):
    """Its body's middle at (x, y), w wide."""
    lift = w * (.34 if open_ else 0)
    p.arc(x + (w * .1 if open_ else 0), y - w * .32 - lift, w * .3, -.25, .25, bow, w * .16)
    p.line([(x - w * .3 + (w * .1 if open_ else 0), y - w * .32 - lift), (x - w * .3 + (w * .1 if open_ else 0), y - w * .2)], bow, w * .16)
    if not open_:
        p.line([(x + w * .3, y - w * .32), (x + w * .3, y - w * .2)], bow, w * .16)
    p.box(x - w * .5, y - w * .3, x + w * .5, y + w * .5, body)
    keyhole(p, x, y + w * .1, w * .5, hole)


def chain(p, points, fill, r=2.0, width=1.3):
    """Links along a line of points."""
    done = 0
    for (x0, y0), (x1, y1) in zip(points, points[1:]):
        n = max(1, round(math.hypot(x1 - x0, y1 - y0) / (r * 1.7)))
        a = math.atan2(y1 - y0, x1 - x0)
        for i in range(n):
            t = (i + .5) / n
            cx, cy = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t
            if done % 2:
                p.line([(cx - math.cos(a) * r, cy - math.sin(a) * r), (cx + math.cos(a) * r, cy + math.sin(a) * r)], fill, width)
            else:
                pts = [(cx + math.cos(a) * math.cos(b) * r * 1.2 - math.sin(a) * math.sin(b) * r * .75, cy + math.sin(a) * math.cos(b) * r * 1.2 + math.cos(a) * math.sin(b) * r * .75) for b in np.linspace(0, math.tau, 14)]
                p.line(pts, fill, width)
            done += 1


def flame(p, x, y, h, outer='F07020', inner='FFD860'):
    """Its foot at (x, y)."""
    for k, c in ((1, outer), (.55, inner)):
        g = h * k
        p.poly([(x - g * .32, y - g * .12), (x - g * .36, y - g * .42), (x - g * .14, y - g * .66), (x - g * .02, y - g), (x + g * .16, y - g * .7), (x + g * .2, y - g * .52),
                (x + g * .3, y - g * .62), (x + g * .37, y - g * .32), (x + g * .28, y - g * .08), (x, y)], c)


def cloud(p, x, y, r, fill, under=None):
    for dx, dy, k in ((-.8, .18, .52), (.82, .2, .5), (-.32, -.22, .62), (.38, -.16, .58), (0, .26, .6)):
        p.oval(x + dx * r, y + dy * r + (.12 * r if under else 0), r * k, r * k * .82, fill=under or fill)
    if under:
        cloud(p, x, y, r * .93, fill)


def snowflake(p, x, y, r, fill, width=1.5):
    for i in range(6):
        a = math.tau * i / 6
        tip = (x + math.sin(a) * r, y - math.cos(a) * r)
        p.line([(x, y), tip], fill, width)
        m = (x + math.sin(a) * r * .6, y - math.cos(a) * r * .6)
        for s in (-1, 1):
            b = a + s * .8
            p.line([m, (m[0] + math.sin(b) * r * .32, m[1] - math.cos(b) * r * .32)], fill, width * .8)


def bolt(p, x, y, h, fill):
    p.poly([(x + h * .12, y - h * .5), (x - h * .28, y + h * .08), (x - h * .02, y + h * .06), (x - h * .14, y + h * .5), (x + h * .3, y - h * .12), (x + h * .04, y - h * .08), (x + h * .3, y - h * .5)], fill)


def book(p, x, y, w, cover, page='F4ECD4', ink='6A5A8A', lines=True):
    """An open book, its middle at (x, y)."""
    h = w * .66
    p.poly([(x - w * .54, y - h * .42), (x, y - h * .3), (x + w * .54, y - h * .42), (x + w * .54, y + h * .5), (x, y + h * .62), (x - w * .54, y + h * .5)], cover)
    for s in (-1, 1):
        p.poly([(x + s * w * .03, y - h * .36), (x + s * w * .26, y - h * .54), (x + s * w * .47, y - h * .5), (x + s * w * .47, y + h * .36), (x + s * w * .26, y + h * .34), (x + s * w * .03, y + h * .48)], page)
        if lines:
            for i in range(3):
                yy = y - h * .26 + i * h * .22
                p.line([(x + s * w * .12, yy + h * .05), (x + s * w * .38, yy - h * .02)], ink, w * .035)


def page(p, x, y, w, h, fill='F4ECD4', ink='6A5A8A', lean=0.0, lines=3):
    pts = [(-w / 2, -h / 2), (w / 2, -h / 2), (w / 2, h / 2), (-w / 2, h / 2)]
    c, s = math.cos(lean), math.sin(lean)
    at = lambda q: (x + q[0] * c - q[1] * s, y + q[0] * s + q[1] * c)
    p.poly([at(q) for q in pts], fill)
    for i in range(lines):
        yy = -h * .28 + i * h * .56 / max(1, lines - 1)
        p.line([at((-w * .32, yy)), at((w * (.32 if i % 2 == 0 else .12), yy))], ink, max(.7, h * .06))


def hand(p, x, y, r, fill, fingers=4, fist=False, turn=0.0):
    """An open hand seen from its palm, fingers up; fist: closed."""
    c, s = math.cos(turn), math.sin(turn)
    at = lambda a, b: (x + a * r * c - b * r * s, y + a * r * s + b * r * c)
    if fist:
        p.poly([at(-.8, -.35), at(.75, -.4), at(.85, .3), at(.45, .8), at(-.5, .8), at(-.8, .3)], fill)
        for i in range(4):
            p.line([at(-.6 + i * .42, -.5), at(-.6 + i * .42, .05)], mix(fill, WHITE, .12), r * .36)
            p.line([at(-.39 + i * .42, -.5), at(-.39 + i * .42, .05)], mix(fill, INK, .45), r * .07)
        p.line([at(-.7, .3), at(.1, .38)], mix(fill, WHITE, .2), r * .34)
        return
    p.poly([at(-.55, -.1), at(.55, -.15), at(.5, .6), at(.25, .95), at(-.3, .95), at(-.55, .5)], fill)
    for i in range(fingers):
        t = -.42 + i * .28
        p.line([at(t, 0), at(t * 1.35, (-.86, -1.02, -.98, -.76)[i % 4])], fill, r * .25)
    p.line([at(-.45, .45), at(-.98, -.08)], fill, r * .26)
