"""The flying and clinging models of the forged weapons' signature moves (item/spirit_forge/SpiritMoveFx), written to models/model_fx/spirit_forge/ and
textures/model_fx/spirit_forge/.

    python3 tools/model_gen/spirit_forge_moves/models.py                       all of them
    python3 tools/model_gen/spirit_forge_moves/models.py --look /tmp/out.png   and a picture of each, from two sides

    crescent_edge, crescent_body, crescent_wake     the flying slash, 2.6 blocks from horn to horn, flat, its front (-z) flies first. Pivot 8, 8, 8
    lance_body_<metal>, lance_grip_<hilt>, lance_vein, lance_core, lance_spirit      the thrown spear, its tip up. Pivot 8, 8, 8 = the middle of its length
    lance_helix                                     two threads round the way it flew: two blocks of it, half a turn, so pieces join. Pivot 8, 8, 8
    shadow_0 .. shadow_4                            somebody crouching with a dagger (front -z), whole .. torn to strips. Pivot 8, 0, 8
    reap_hook                                       a spectral sickle that hooks in from behind; its shank (front, -z) is pulled. Pivot 8, 8, 8

Gray where a tint goes on (ModelFx.color: the vein of the Sequence). The lance is the real spear when its model is in the assets
(models/item/spirit_forge/spirit_spear_*.json, tools/model_gen/spirit_forge): RUN THIS AGAIN WHEN THAT ONE CHANGES. Until then it is built here after its
picture. Needs numpy and Pillow.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [os.path.join(HERE, '..', 'spirit_forge'), os.path.join(HERE, '..', 'gear')]
import forge_kit as fk  # noqa: E402
from forge_kit import ASSETS, NS, METAL, VEIN, CORE, METALS, HILTS, Mat, ForgeGear, rgb, clouds, speckle  # noqa: E402

FOLDER = 'spirit_forge/'
FACES = ('north', 'south', 'west', 'east', 'up', 'down')


def write(name, elements, size, texture=None):
    texture = f'{NS}:model_fx/{FOLDER}{texture or name}'
    path = os.path.join(ASSETS, 'models/model_fx', FOLDER + name + '.json')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    for e in elements:
        for k in ('from', 'to'):
            if min(e[k]) < -16 or max(e[k]) > 32:
                raise ValueError(f'{name}: a box leaves -16..32: {e["from"]} {e["to"]}')
    with open(path, 'w') as f:
        json.dump({'credit': 'Circle Of Inevitability, made by tools/model_gen/spirit_forge_moves', 'texture_size': list(size),
                   'textures': {'0': texture, 'particle': texture}, 'elements': elements}, f, separators=(',', ':'))
        f.write('\n')
    return len(elements)


def write_picture(name, im):
    path = os.path.join(ASSETS, 'textures/model_fx', FOLDER + name + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    im.save(path, optimize=True)


class Light:
    """A model made of light: boxes that show parts of one picture painted by functions of u, v (0..1)."""

    def __init__(self, width, height):
        self.px, self.zones, self.elements = np.zeros((height, width, 4)), {}, []
        self.w, self.h = width, height

    def zone(self, name, x, y, w, h, painter):
        v, u = np.mgrid[0:h, 0:w]
        out = painter((u + .5) / w, (v + .5) / h)
        self.px[y:y + h, x:x + w] = np.clip(np.stack(np.broadcast_arrays(*out), -1), 0, 1)
        self.zones[name] = (x, y, w, h)

    def uv(self, zone, u0=0., v0=0., u1=1., v1=1.):
        x, y, w, h = self.zones[zone]
        return [round(v, 4) for v in ((x + u0 * w) * 16 / self.w, (y + v0 * h) * 16 / self.h, (x + u1 * w) * 16 / self.w, (y + v1 * h) * 16 / self.h)]

    def box(self, low, high, faces, turn=None, about=None):
        """faces: {side: uv}. turn: about x, then y, then z, as the game does it. 0, 0, 0 is the pivot."""
        put = lambda p: [round(float(v) + 8, 4) for v in p]
        e = {'from': put(low), 'to': put(high), 'faces': {f: {'uv': uv, 'texture': '#0'} for f, uv in faces.items()}}
        if turn and any(abs(t) > 1e-4 for t in turn):
            e['rotation'] = {'x': round(turn[0], 4), 'y': round(turn[1], 4), 'z': round(turn[2], 4), 'origin': put(about if about is not None else (np.array(low) + high) / 2)}
        self.elements.append(e)
        return e

    def picture(self):
        return Image.fromarray((self.px * 255).round().astype('uint8'))

    def save(self, name, texture=None):
        if texture is None:
            write_picture(name, self.picture())
        write(name, self.elements, (self.w, self.h), texture)


def smooth(x):
    x = np.clip(x, 0, 1)
    return x * x * (3 - 2 * x)


def grain(u, v, cells_u, cells_v, seed):
    """Random values 0..1, smooth between the cells."""
    p = np.stack([u * cells_u, v * cells_v, np.zeros_like(u)], -1)
    return clouds(p, 1, seed)


# ------------------------------------------------------------------ the crescent

def arc(a, wide=20.8, deep=17.0, tip=-9.0):
    """A spot of the crescent's front line, a from -1 (left horn) to 1: x, z."""
    t = a * math.radians(82)
    return wide * math.sin(t) / math.sin(math.radians(82)), tip + deep * (1 - math.cos(t)) / (1 - math.cos(math.radians(82)))


def crescent():
    n = 26
    at = [-1 + 2 * i / n for i in range(n + 1)]
    full = lambda a: max(0., 1 - abs(a) ** 2.2)                                                     # how thick it is there

    # the edge: solid, nearly white, a fin that is high in the middle
    edge = Light(32, 16)
    edge.zone('hot', 0, 0, 32, 8, lambda u, v: (.94 + .06 * u, .94 + .06 * u, .94 + .06 * u, 1 + 0 * u))
    edge.zone('side', 0, 8, 32, 8, lambda u, v: (1 - .35 * np.abs(v - .5) * 2, 1 - .35 * np.abs(v - .5) * 2, 1 - .35 * np.abs(v - .5) * 2, 1 + 0 * u))
    for a, b in zip(at, at[1:]):
        (x0, z0), (x1, z1) = arc(a), arc(b)
        m = (a + b) / 2
        long, turn = math.hypot(x1 - x0, z1 - z0), -math.degrees(math.atan2(z1 - z0, x1 - x0))
        high, deep = .18 + .8 * full(m), .4 + 2.1 * full(m)
        mid = np.array([(x0 + x1) / 2, 0, (z0 + z1) / 2])
        inward = np.array([math.sin(math.radians(turn)), 0, math.cos(math.radians(turn))])
        for k, (h, d) in enumerate(((high, deep), (high * 2.1, deep * .45))):                        # a flat blade, and a thin keel on its very front
            c = mid + inward * d / 2 + np.array([0, 0, 0]) - inward * (.12 if k else 0)
            edge.box(c - (long / 2 + .06, h / 2, d / 2), c + (long / 2 + .06, h / 2, d / 2),
                     {'up': edge.uv('hot'), 'down': edge.uv('hot'), 'north': edge.uv('side'), 'south': edge.uv('side')}, (0, turn, 0), c)
    edge.save('crescent_edge')

    # the body behind it: three skins, the middle one wide, the others rolled a little, so it is never only a line
    body = Light(128, 64)

    def skin(seed, strong):
        def paint(u, v):                                                                            # u along the horns, v from the edge inwards
            lines = smooth((grain(u, v, 6, 26, seed) - .36) * 2.6)
            fine = smooth((grain(u, v, 14, 40, seed + 1) - .5) * 3)
            a = (1 - v) ** .95 * strong * (.56 + .4 * lines + .2 * fine)
            a = np.where(v < .1, np.maximum(a, strong * .95), a)
            g = .62 + .38 * (1 - v) ** 2.2 + .22 * lines * (1 - v)
            return g, g, g, a * smooth(np.minimum(u, 1 - u) * 7)
        return paint
    body.zone('0', 0, 0, 128, 32, skin(3, .92))
    body.zone('1', 0, 32, 128, 16, skin(11, .6))
    body.zone('2', 0, 48, 128, 16, skin(23, .6))
    for k, (roll, lift, share) in enumerate(((0, 0, 1.), (21, .35, .8), (-21, -.35, .8))):
        for a, b in zip(at, at[1:]):
            (x0, z0), (x1, z1) = arc(a), arc(b)
            m = (a + b) / 2
            long, turn = math.hypot(x1 - x0, z1 - z0), -math.degrees(math.atan2(z1 - z0, x1 - x0))
            deep = (1.2 + 13.4 * full(m) ** .8) * share
            inward = np.array([math.sin(math.radians(turn)), 0, math.cos(math.radians(turn))])
            c = np.array([(x0 + x1) / 2, lift * 0, (z0 + z1) / 2]) + inward * (deep / 2 + .5)
            uv = (a + 1) / 2, (b + 1) / 2
            wide = long / 2 + .05 + .17 * deep * abs(math.sin(math.radians(82 / n)))                  # (neighbours meet; inside the curve they lie over each other a little)
            r = math.radians(roll)
            c = np.array([c[0], c[2] * 0 + (c[2] + 9) * math.sin(r), c[2]])                          # tipped about the front: the back of this skin is higher or lower
            body.box(c - (wide, .02, deep / 2), c + (wide, .02, deep / 2), {'up': body.uv(str(k), uv[0], 0, uv[1], 1), 'down': body.uv(str(k), uv[0], 1, uv[1], 0)},
                     (-roll * math.cos(math.radians(turn)), turn, 0), c)
    body.save('crescent_body')

    # what streams off it
    wake = Light(64, 64)

    def stream(seed):
        def paint(u, v):
            a = np.exp(-((u - .5) / .2) ** 2) * (1 - v) ** 1.5 * (.55 + .45 * smooth((grain(u, v, 3, 9, seed) - .3) * 2.5))
            g = .7 + .3 * (1 - v)
            return g, g, g, a * .8
        return paint
    for i in range(4):
        wake.zone(str(i), i * 16, 0, 16, 64, stream(31 + i))
    dice = np.random.default_rng(4)
    for i, a in enumerate(np.linspace(-.96, .96, 13)):
        x, z = arc(a)
        z0 = z + 1 + 9 * full(a)
        long = min(31.9 - 8 - z0, (8 + 10 * dice.random()) * (1.15 if abs(a) > .8 else 1))
        wide, y = (1.1 if abs(a) > .9 else 1.5 + 1.6 * dice.random()), dice.uniform(-2.6, 2.6) * full(a)
        zone = str(i % 4)
        for axis in (0, 1):                                                                          # crossed: seen from above, from the side and from behind
            low, high = ((x - wide, y - .01, z0), (x + wide, y + .01, z0 + long)) if axis == 0 else ((x - .01, y - wide * .55, z0), (x + .01, y + wide * .55, z0 + long))
            if axis == 0:
                wake.box(low, high, {'up': wake.uv(zone), 'down': wake.uv(zone, 0, 1, 1, 0)})
            else:                                                                                   # the picture's v has to run along z: a quarter turn
                e = wake.box(low, high, {'west': wake.uv(zone), 'east': wake.uv(zone)})
                e['faces']['west']['rotation'], e['faces']['east']['rotation'] = 90, 270
    wake.save('crescent_wake')


# ------------------------------------------------------------------ the lance

def aimed(d):
    """The turn (x, y, z) that lays a box's own y along d."""
    d = np.array(d, float) / np.linalg.norm(d)
    return math.degrees(math.asin(d[2])), 0, math.degrees(math.atan2(-d[0], d[1]))


RED_WOOD = Mat(['1C0808', '2E0F0E', '451A16', '5C2620', '74342B', '8C4639', 'A65C4A'], 'wood', rough=.2, edge=.18, shade=.5, tone=.46, along='y')
SOCKET = Mat(['101216', '1A1D22', '262A31', '343942', '474D58', '5F6672', '808894'], 'cast', rough=.14, edge=.34, shade=.5, tone=.42)
TASSEL = Mat(['4A463C', '6B6658', '8D8775', 'AAA491', 'C4BFAC', 'DBD7C7', 'EEEBDF'], 'cloth', rough=.16, edge=.2, shade=.5, tone=.55, along='y')
BRASS, STEEL = fk.BRASS.but(along='y'), fk.STEEL


def half_width(y):
    """The leaf of the blade: from its root at 15.6 to the tip at 30."""
    t = (y - 15.6) / 14.4
    return 0 if not 0 <= t <= 1 else 2.75 * (math.sin(math.pi * min(1, t / .27) / 2) ** .8 if t < .27 else (1 - ((t - .27) / .73) ** 1.55))


def spear():
    """{layer: ForgeGear}, after the picture of the real one: the tip at +30, the butt at -18, the blade's flat sides towards +-z."""
    body = ForgeGear('lance_body', 3)
    p = body.part('all')
    ring = lambda y0, y1, r, mat=BRASS: p.prism('y', (0, 0), r, y0, y1, mat, sides=8, first=22.5)
    # the butt
    for y0, y1, r in ((-18, -16.9, .35), (-16.9, -15.9, .7), (-15.9, -15.0, 1.05), (-15.0, -14.1, 1.4)):
        ring(y0, y1, r, STEEL)
    ring(-14.1, -13.5, 1.6)
    # the shaft and its bands
    p.prism('y', (0, 0), .8, -13.5, 12.2, RED_WOOD, sides=8, first=22.5)
    for y in (-10.1, -6.6, -3.1, 4.8):
        ring(y, y + .45, 1.12)
    # strips of cloth under the head, standing out a little as it flies
    for i in range(6):
        a = math.radians(i * 60 + 15)
        x, z = math.sin(a), math.cos(a)
        long = (3.6, 4.6, 3.2, 4.9, 3.9, 4.3)[i]
        p.box((-.62, 10.9 - long, 1.02), (.62, 10.9, 1.24), TASSEL, turn=(-13, i * 60 + 15, 0), about=(0, 10.9, 0))
    ring(10.7, 11.5, 1.35)
    ring(11.5, 12.3, 1.12, Mat(['3A0E0E', '5A1716', '7C2321', '9C3330'], 'cloth', tone=.5))
    # the socket with its stone
    ring(12.3, 15.9, 1.3, SOCKET)
    ring(12.9, 13.3, 1.5, SOCKET)
    ring(15.3, 15.9, 1.62)
    p.box((-1.9, 13.6, -.75), (1.9, 15.2, .75), SOCKET)
    p.box((-1.15, 13.25, -1.55), (1.15, 15.55, 1.55), BRASS, turn=(0, 0, 45), about=(0, 14.4, 0))
    # two horns that grow out of it
    path = [(1.9, 14.3), (3.4, 14.0), (4.8, 14.9), (5.5, 16.4), (5.7, 18.1), (5.35, 19.9), (4.95, 21.4)]
    for i, ((x0, y0), (x1, y1)) in enumerate(zip(path, path[1:])):
        long, thick = math.hypot(x1 - x0, y1 - y0), 1.25 - .16 * i
        m = ((x0 + x1) / 2, (y0 + y1) / 2)
        p.pair((m[0] - thick / 2, m[1] - long / 2 - .1, -thick * .42), (m[0] + thick / 2, m[1] + long / 2 + .1, thick * .42), STEEL, turn=(0, 0, -math.degrees(math.atan2(x1 - x0, y1 - y0))))
    p.pair((1.7, 13.7, -.95), (2.5, 15.1, .95), BRASS)
    # the blade: a thick middle, then thinner to its edges
    steps = np.linspace(15.6, 30, 19)
    for y0, y1 in zip(steps, steps[1:]):
        w = half_width((y0 + y1) / 2)
        if w < .1:
            continue
        for part, thick in ((1., .22), (.74, .42), (.34, .66)):
            p.box((-w * part, y0, -thick), (w * part, y1, thick), STEEL, skip=('up', 'down') if part < 1 else ())

    vein = ForgeGear('lance_vein', 3)
    glow = Mat(['6E6E6E', '8A8A8A', 'A8A8A8', 'C8C8C8', 'E4E4E4', 'FFFFFF'], 'cast', rough=.3, edge=.1, shade=0, tone=.62, glow=15)
    v = vein.part('all')
    dice = np.random.default_rng(9)
    for side in (-1, 1):                                                                            # veins that branch over both flats of the blade
        for branch in range(9):
            y, s = 16.9 + branch * 1.25, (-1) ** branch
            x, reach = .45 * s, half_width(y + 1.4) - .25
            while abs(x) < reach:
                nx, ny = x + s * dice.uniform(.35, .7), y + dice.uniform(.35, .8)
                long = math.hypot(nx - x, ny - y)
                deep = .68 if abs(x + nx) / 2 < .34 * half_width(y) else .44 if abs(x + nx) / 2 < .74 * half_width(y) else .25
                v.box(((x + nx) / 2 - .13, (y + ny) / 2 - long / 2 - .05, side * deep - .03), ((x + nx) / 2 + .13, (y + ny) / 2 + long / 2 + .05, side * deep + .03), glow,
                      turn=(0, 0, -math.degrees(math.atan2(nx - x, ny - y))), only=('south' if side > 0 else 'north', 'west', 'east'))
                x, y = nx, ny
    for i in range(7):                                                                              # and one that winds down the shaft
        a = i * 52
        v.box((-.16, 3.6 + i * 1.0, .74), (.16, 5.0 + i * 1.0, .9), glow, turn=(0, a, 28), about=(0, 4.3 + i, 0))

    core = ForgeGear('lance_core', 3)
    c = core.part('all')
    white = Mat(['E8E8E8', 'F4F4F4', 'FFFFFF'], 'none', glow=15, tone=.7)
    c.box((-.2, 17, -.74), (.2, 27.6, .74), white)
    c.box((-.11, 27.6, -.5), (.11, 29.6, .5), white)
    c.box((-.62, 13.78, -1.66), (.62, 15.02, 1.66), white, turn=(0, 0, 45), about=(0, 14.4, 0))

    spirit = ForgeGear('lance_spirit', 3)
    g = spirit.part('all')
    veil = Mat(['7A7A7A', 'A0A0A0', 'C8C8C8', 'F2F2F2'], 'cast', rough=.3, edge=.1, shade=0, tone=.45, glow=15, alpha=84)
    rim = Mat(['C8C8C8', 'E8E8E8', 'FFFFFF'], 'none', glow=15, tone=.7, alpha=225)
    steps = np.linspace(15.2, 31.6, 22)
    wide = lambda y: 1.3 * half_width(15.6 + (y - 15.2) * 14.4 / 16.4) + .3
    for y0, y1 in zip(steps, steps[1:]):
        w0, w1 = wide(y0 + .01), wide(y1 - .01)
        w = (w0 + w1) / 2
        g.box((-w, y0, -.02), (w, y1, .02), veil, only=('north', 'south')).ghost = True
        for s in (-1, 1):                                                                           # its bright outline
            long = math.hypot(w1 - w0, y1 - y0)
            m = (s * w, (y0 + y1) / 2)
            g.box((m[0] - .13, m[1] - long / 2 - .04, -.16), (m[0] + .13, m[1] + long / 2 + .04, .16), rim, turn=(0, 0, -math.degrees(math.atan2(s * (w1 - w0), y1 - y0))), skip=('up', 'down')).ghost = True
    for x, y, k in ((6.3, 20.5, 1.1), (-6.3, 20.5, 1.1), (4.6, 25.4, .8), (-4.6, 25.4, .8)):           # splinters that fly along
        for part, h in ((1, 1.1), (.55, 2.3), (.25, 3.4)):
            g.box((x - .5 * part * k, y - h * k * .8, -.5 * part * k), (x + .5 * part * k, y + h * k, .5 * part * k), rim if part < 1 else veil, turn=(0, 45, 0)).ghost = True

    grips = {}
    for hilt, mat in zip(HILTS, (fk.LEATHER, fk.BONE, fk.BLAZE)):
        grip = grips[hilt] = ForgeGear(f'lance_grip_{hilt}', 3)
        q = grip.part('all')
        for low, high in ((-2.65, 4.8), (-9.65, -6.6)):
            if hilt == 'leather':
                q.prism('y', (0, 0), .98, low, high, mat, sides=8, first=22.5)
                for i in range(int((high - low) / 1.25)):
                    q.box((-1.13, low + .25 + i * 1.25, -1.13), (1.13, low + .75 + i * 1.25, 1.13), mat.but(tone=.6), turn=(0, 20, 9))
            elif hilt == 'bone':
                for i in range(int((high - low) / 1.5)):
                    y = low + .05 + i * 1.5
                    q.box((-1.05, y, -1.05), (1.05, y + 1.1, 1.05), mat, turn=(0, 8 * (-1) ** i, 0))
                    q.box((-1.5, y + .3, -.4), (-1, y + .8, .4), mat)
                    q.box((-.7, y + 1.1, -.7), (.7, y + 1.5, .7), mat.but(tone=.3))
            else:
                q.prism('y', (0, 0), 1.0, low, high, mat, sides=8, first=22.5)
                for i in range(int((high - low) / 1.9)):
                    q.prism('y', (0, 0), 1.16, low + .6 + i * 1.9, low + 1.2 + i * 1.9, fk.IRON, sides=8, first=22.5)
    return {'body': body, 'vein': vein, 'core': core, 'spirit': spirit, **{f'grip_{h}': g for h, g in grips.items()}}


def real_spear():
    """{layer: (elements, picture)} out of the weapon's own item models, or None when they are not there (yet)."""
    at = lambda layer: os.path.join(ASSETS, f'models/item/spirit_forge/spirit_spear_{layer}.json')
    if not all(os.path.exists(at(x)) for x in ('body', 'awake', *HILTS)):
        return None
    out = {}
    for layer in ('body', 'awake', *HILTS):
        with open(at(layer)) as f:
            model = json.load(f)
        im = Image.open(os.path.join(ASSETS, 'textures', model['textures']['0'].split(':')[1] + '.png')).convert('RGBA')
        w, h = model['texture_size']
        px = np.array(im.crop((0, 0, im.width, im.width * h // w)))                                 # (the first picture when it moves)
        out[layer] = model['elements'], px, model['display']
    # the fist is where the display puts it: the lance turns round the middle of its length, as all of these do
    low = min(min(e['from'][1], e['to'][1]) for x in out.values() for e in x[0])
    high = max(max(e['from'][1], e['to'][1]) for x in out.values() for e in x[0])
    return out, 8 - (low + high) / 2


def lance():
    real = real_spear()
    if real:
        layers, up = real
        sorts = {'body': [], 'vein': [], 'core': [], 'spirit': []}

        def moved(e, faces):
            e = {**e, 'from': [e['from'][0], round(e['from'][1] + up, 4), e['from'][2]], 'to': [e['to'][0], round(e['to'][1] + up, 4), e['to'][2]], 'faces': faces}
            e.pop('light_emission', None)
            if 'rotation' in e:
                o = e['rotation']['origin']
                e['rotation'] = {**e['rotation'], 'origin': [o[0], round(o[1] + up, 4), o[2]]}
            return e
        plain = lambda faces: {f: {k: v for k, v in d.items() if k != 'tintindex'} for f, d in faces.items()}
        bodies = {}
        elements, px, _ = layers['body']
        for metal, colour in METALS.items():
            bodies[metal] = px.astype(float).copy()
        h, w = px.shape[:2]
        for e in elements:
            for f, d in e['faces'].items():
                if d.get('tintindex') == METAL:
                    x0, x1 = sorted((d['uv'][0], d['uv'][2]))
                    y0, y1 = sorted((d['uv'][1], d['uv'][3]))
                    box = np.s_[round(y0 * h / 16):max(round(y0 * h / 16) + 1, round(y1 * h / 16)), round(x0 * w / 16):max(round(x0 * w / 16) + 1, round(x1 * w / 16)), :3]
                    for metal, colour in METALS.items():
                        bodies[metal][box] = px[box] * np.array(rgb(colour)[:3]) / 255
        for metal, im in bodies.items():
            write_picture(f'lance_body_{metal}', Image.fromarray(im.round().astype('uint8')))
            write(f'lance_body_{metal}', [moved(e, plain(e['faces'])) for e in elements], (w, h))
        for hilt in HILTS:
            elements, px, _ = layers[hilt]
            write_picture(f'lance_grip_{hilt}', Image.fromarray(px))
            write(f'lance_grip_{hilt}', [moved(e, plain(e['faces'])) for e in elements], (px.shape[1], px.shape[0]))
        elements, px, _ = layers['awake']
        h, w = px.shape[:2]
        for e in elements:
            for kind in ('vein', 'core', 'spirit'):
                faces = {}
                for f, d in e['faces'].items():
                    x0, x1 = sorted((d['uv'][0], d['uv'][2]))
                    y0, y1 = sorted((d['uv'][1], d['uv'][3]))
                    clear = px[int(y0 * h / 16):math.ceil(y1 * h / 16), int(x0 * w / 16):math.ceil(x1 * w / 16), 3].min() < 250
                    if kind == ('spirit' if clear else 'core' if d.get('tintindex') == CORE else 'vein'):
                        faces[f] = d
                if faces:
                    sorts[kind].append(moved(e, plain(faces)))
        for kind in ('vein', 'core', 'spirit'):
            write_picture(f'lance_{kind}', Image.fromarray(px))
            write(f'lance_{kind}', sorts[kind], (w, h))
        print('the lance is the real spear')
        return
    shift = (8, 2, 8)                                                                               # -18..30 becomes -16..32
    for name, g in spear().items():
        g.paint(rays=24)
        size = g.image.size
        if name == 'body':
            for metal, colour in METALS.items():
                im = np.array(g.tinted(0, {METAL: colour, VEIN: 'FFFFFF', CORE: 'FFFFFF'}))
                write_picture(f'lance_body_{metal}', Image.fromarray(im))
                write(f'lance_body_{metal}', plain_elements(g, shift), size)
        else:
            write_picture(f'lance_{name}', g.image)
            write(f'lance_{name}', plain_elements(g, shift), size)
    print('the lance is built here (no spirit_spear model in the assets yet)')


def plain_elements(g, shift):
    out = g.elements(shift) if max(b.to[1] for b in g.boxes()) + shift[1] <= 32 else g.elements((8, 32 - max(b.to[1] for b in g.boxes()), 8))
    for e in out:
        e.pop('light_emission', None)
        for d in e['faces'].values():
            d.pop('tintindex', None)
    return out


# ------------------------------------------------------------------ the helix it leaves behind

def helix():
    m = Light(16, 32)
    m.zone('thread', 0, 0, 8, 32, lambda u, v: (.75 + .25 * np.exp(-((u - .5) / .25) ** 2),) * 3 + (np.exp(-((u - .5) / .3) ** 2),))
    m.zone('side', 8, 0, 8, 32, lambda u, v: (.9 + 0 * u,) * 3 + (.55 + 0 * u,))
    n, r = 14, 8.2
    for strand in (0, math.pi):
        spot = lambda q: np.array([r * math.cos(strand + q * math.pi), -16 + 32 * q, r * math.sin(strand + q * math.pi)])
        for i in range(n):
            a, b = spot(i / n), spot((i + 1) / n)
            c, long = (a + b) / 2, np.linalg.norm(b - a)
            faces = {f: m.uv('thread') for f in ('north', 'south', 'east', 'west')}
            m.box(c - (.5, long / 2 + .12, .5), c + (.5, long / 2 + .12, .5), faces, aimed(b - a), c)
    m.save('lance_helix')


# ------------------------------------------------------------------ the shadow

# slices of a crouching body from the ground up, 1.5 units each: boxes (x0, x1, z0, z1), front -z, their right hand at +x (the model looks at you: theirs is your left)
SHADOW = [[(-5, -1.6, -6.5, -1), (2, 5.4, .5, 6)], [(-4.8, -1.8, -4.5, -1), (2.2, 5.2, 2.5, 6)], [(-4.8, -1.8, -5, -1.4), (2, 5, 2, 5.6)], [(-4.8, -1.8, -6, -2.2), (2, 5.2, .5, 4.6)],
          [(-4.8, -1.6, -6.4, -.5), (1.8, 5.2, -2, 3.6)], [(-4.8, -1, -5.6, 3), (1, 5, -2.6, 3.6)], [(-4.4, 4.6, -3.4, 3.8)], [(-4.2, 4.4, -3, 3.2)], [(-4.2, 4.4, -3.8, 2.2), (4.4, 7.2, -4, -1)],
          [(-4.4, 4.6, -4.6, 1.4), (4.4, 7.4, -6.6, -2), (-2, 5, -8.4, -5.6)], [(-4.8, 5, -5.4, .6), (4.6, 7.6, -5.6, -1.6), (-3.6, 2, -8.6, -6)], [(-7, 7.4, -5.8, -.2)], [(-7.2, 7.4, -6, -1)],
          [(-6.4, 6.6, -6, -1.6)], [(-3.6, 3.6, -9, -2.2)], [(-4, 4, -10, -2)], [(-4, 4, -10.2, -2.2)], [(-4, 4, -10.2, -2.2)], [(-4, 4, -10, -2)], [(-3.6, 3.6, -9.4, -2.6)]]
DAGGER = [((-3.2, 12.6, -9.9), (-2.4, 20.5, -9.3)), ((-4.2, 12.2, -10.2), (-1.4, 12.9, -9.0))]         # held turned back: the blade stands up along the arm


GROUND = np.array([0, 8, 0])                                                                     # (boxes are measured from the middle of the block, this from its floor)


def shadow():
    def night(u, v):
        n = grain(u, v, 7, 5, 2)
        streak = smooth((grain(u, v, 3, 22, 8) - .62) * 5)
        g = .05 + .05 * n + .2 * streak
        return g, g, g, .9 + .08 * n
    for f in range(5):
        m = Light(64, 64)
        m.zone('night', 0, 0, 64, 40, night)
        m.zone('glow', 0, 40, 64, 24, lambda u, v: (.85 + 0 * u,) * 3 + (1 + 0 * u,))
        q = f / 4
        dice = np.random.default_rng(12)
        for i, boxes in enumerate(SHADOW):
            slip = math.sin(i * 2.4 + .6) * 5.5 * q ** 1.3 * (.6 + .5 * dice.random())
            back = 3.5 * q * dice.uniform(-.4, 1.2)
            lift = 7.5 * q ** 1.6 * (i / len(SHADOW)) + 1.4 * q * dice.random()
            for x0, x1, z0, z1 in boxes:
                k = 1 - .62 * q
                cx, cz = (x0 + x1) / 2, (z0 + z1) / 2
                hx, hz = (x1 - x0) / 2 * (1 + .35 * q), (z1 - z0) / 2 * k
                y0 = i * 1.5 + .75 - .76 * (1 - .8 * q) + lift
                y1 = i * 1.5 + .75 + .76 * (1 - .8 * q) + lift
                u, v = dice.random() * .5, dice.random() * .8
                uv = m.uv('night', u, v, u + .5, v + .2)
                low, high = np.array([cx - hx + slip, y0, cz - hz + back]) * .8 - GROUND, np.array([cx + hx + slip, y1, cz + hz + back]) * .8 - GROUND
                m.box(low, high, {s: uv for s in FACES})
        for low, high in DAGGER:
            s = 4.0 * q ** 1.3
            m.box(np.array([low[0] + s, low[1] + 5 * q, low[2]]) * .8 - GROUND, np.array([high[0] + s, high[1] + 5 * q, high[2]]) * .8 - GROUND, {s_: m.uv('glow') for s_ in FACES})
        for x in (-2.6, 1.1):                                                                       # two eyes that stay last
            m.box(np.array([x + .3 * q, 24.6 + 2 * q, -10.4]) * .8 - GROUND, np.array([x + 1.5 - .3 * q, 25.5 + 1.7 * q, -10.1]) * .8 - GROUND, {'north': m.uv('glow')})
        m.save(f'shadow_{f}', None if f == 0 else 'shadow_0')


# ------------------------------------------------------------------ the hook

def hook():
    m = Light(64, 32)

    def iron(u, v):
        n = grain(u, v, 9, 6, 5)
        g = .13 + .14 * n + .12 * smooth((grain(u, v, 20, 3, 6) - .6) * 5)
        return g, g, g, 1 + 0 * u
    m.zone('iron', 0, 0, 64, 20, iron)
    m.zone('edge', 0, 20, 64, 12, lambda u, v: (1 - .3 * np.abs(v - .5) * 2,) * 3 + (1 + 0 * u,))
    # a sickle that comes over the top and bites back towards -z
    n = 13
    spot = lambda q: np.array([0, 7.5 * math.sin(math.radians(200 * q - 20)) + 1, 1.5 + 6.5 * math.cos(math.radians(200 * q - 20)) * (1 - .25 * q)])
    for i in range(n):
        a, b = spot(i / n), spot((i + 1) / n)
        c, long, thick = (a + b) / 2, np.linalg.norm(b - a), 1.5 * (1 - (i / n) ** 1.6) + .2
        u = i / n
        turn = aimed(b - a)
        m.box(c - (thick * .55, long / 2 + .15, thick), c + (thick * .55, long / 2 + .15, thick), {s: m.uv('iron', u * .8, 0, u * .8 + .2, 1) for s in FACES}, turn, c)
        inner = np.array([0, 1, 1.5]) - c
        inner = inner / np.linalg.norm(inner)
        e = c + inner * thick * .95
        m.box(e - (thick * .22, long / 2 + .18, thick * .28), e + (thick * .22, long / 2 + .18, thick * .28), {s: m.uv('edge') for s in FACES}, turn, e)
    # the shank and the ring the chain goes through
    a = spot(0)
    m.box((-.6, a[1] - .6, -6), (.6, a[1] + .6, a[2]), {s: m.uv('iron', .2, 0, .8, .4) for s in FACES})
    for y0, y1, z0, z1 in ((a[1] - 2, a[1] - 1.1, -9.5, -6), (a[1] + 1.1, a[1] + 2, -9.5, -6), (a[1] - 1.2, a[1] + 1.2, -6.9, -6), (a[1] - 1.2, a[1] + 1.2, -9.5, -8.6)):
        m.box((-.5, y0, z0), (.5, y1, z1), {s: m.uv('iron', 0, 0, .3, .5) for s in FACES})
    m.save('reap_hook')


def look(out):
    sys.path.insert(0, os.path.join(HERE, '../blade_of_fate'))
    import look as L
    vein, light = 0xFF5F62FF, 0xFFBFC0FF
    cres = [('crescent_body', vein), ('crescent_wake', vein), ('crescent_edge', light)]
    lnc = [('lance_body_diamond', -1), ('lance_grip_leather', -1), ('lance_vein', vein), ('lance_core', light), ('lance_spirit', vein)]
    item = lambda n, c, **k: L.Item('spirit_forge/' + n, color=c & 0xFFFFFFFF, pivot=(8, 8, 8), lit=not ('body' in n and 'lance' in n or 'grip' in n), **k)
    shots = [L.scene([item(n, c) for n, c in cres], eye, (0, 0, .3), (560, 380), 40) for eye in ((0, 4.6, .35), (2.6, 1.4, -3.4), (.3, .8, 4.4), (4.4, .3, .4))]
    shots += [L.scene([item(n, c) for n, c in lnc], eye, (0, .1, 0), (560, 380), 42) for eye in ((0, 0, -4.2), (2.6, 1.6, -2.6))]
    shots += [L.scene([item(n, c) for n, c in lnc], (.9, 1.6, -1.6), (0, .85, 0), (560, 380), 36), L.scene([item('lance_helix', vein)], (3, 1, -3), (0, 0, 0), (560, 380), 40)]
    shots += [L.scene([item(f'shadow_{f}', vein)], (1.9, .7, -2.9), (0, .3, -.1), (560, 380), 42) for f in range(5)]
    shots += [L.scene([item('reap_hook', vein)], (1.8, .8, -1.2), (0, 0, 0), (560, 380), 42)]
    fk.sheet(shots, 4).save(out)


if __name__ == '__main__':
    crescent()
    lance()
    helix()
    shadow()
    hook()
    if '--look' in sys.argv:
        look(sys.argv[sys.argv.index('--look') + 1])
