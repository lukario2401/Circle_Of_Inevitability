"""Draws The Last Hourglass (client/last_hourglass) without the game, the way the game would.

It runs HourglassDump.java for the shapes and draws them with a small software renderer that keeps the game's rules, so
that what looks right here looks right there: perspective, faces seen from behind left out, translucent faces sorted
far to near by their middle, every drawn pixel hides what comes after it behind it, texture spots fainter than a tenth
are skipped, two lights from above, no smoothing of the texture. The glow is drawn after everything else and may be
hidden by the glass in front of it.

  J=src/main/java/net/lukario/circleofinevitability/client
  javac -d /tmp/hourglass $J/uniqueness/QuadMesh.java $J/last_hourglass/Hourglass{Shape,Glass,Sand,Motion}.java \
      tools/model_gen/last_hourglass/HourglassDump.java
  python3 tools/model_gen/last_hourglass/preview.py /tmp/hourglass OUT_FOLDER [sealed unsealed in-hand icon] [check]

Writes sealed.png, unsealed.png, in-hand.png and icon.png there (all of them, or the ones named). 'check' instead prints
how much of the picture the sorting gets wrong from several sides: glass drawn before the sand behind it hides that sand,
which happens where glass and sand come too close for the size of their faces. Needs Pillow and numpy.
"""
import json
import math
import struct
import subprocess
import sys
from multiprocessing import Pool
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[3]
ASSETS = ROOT / 'src/main/resources/assets/circle_of_inevitability'
CLASSES = '/tmp/hourglass'
HOLES = None                                                    # set to a list, draw() adds a map of what the sorting lost ('check')
SMOOTH = 3                                                      # samples across each picture pixel

# the game's two lights over the world, and its shade without either
LIGHTS = [np.array(v) / np.linalg.norm(v) for v in ((.2, 1, -.7), (-.2, 1, .7))]
AMBIENT, POWER = .4, .6


def texture(name):
    return np.asarray(Image.open(ASSETS / 'textures' / (name + '.png')).convert('RGBA')).astype(np.float32) / 255


def dump(pictures):
    """[(lit, glow)] for HourglassDump's pictures; each is (faces, 4, 8)."""
    data = subprocess.run(['java', '-cp', CLASSES, 'HourglassDump', *pictures], stdout=subprocess.PIPE, stderr=subprocess.PIPE,
                          check=True).stdout
    out, at = [], 0
    for _ in pictures:
        lit, glow = struct.unpack_from('>ii', data, at)
        at += 8
        both = []
        for n in (lit, glow):
            both.append(np.frombuffer(data, '>f4', n * 32, at).reshape(n, 4, 8).astype(np.float64))
            at += n * 128
        out.append(tuple(both))
    return out


def placed(faces, turn, move=(0, 0, 0), scale=1 / 16):
    """Faces moved into the world (blocks, y up): turned, scaled, moved."""
    out = faces.copy()
    out[..., :3] = faces[..., :3] @ np.asarray(turn).T * scale + np.asarray(move)
    out[..., 5:8] = faces[..., 5:8] @ np.asarray(turn).T
    return out


def wound(faces):
    """Faces with their corners in the order the game expects (counter-clockwise seen from the side their normal points to)."""
    out = np.asarray(faces, float).reshape(-1, 4, 8).copy()
    if len(out):
        a, b, c, d = (out[:, i, :3] for i in range(4))
        wrong = np.einsum('ij,ij->i', np.cross(c - a, d - b), out[:, 0, 5:8]) < 0
        out[wrong] = out[wrong][:, ::-1]
    return out


def rot(axis, degrees):
    a = math.radians(degrees)
    c, s = math.cos(a), math.sin(a)
    return np.array({'x': [[1, 0, 0], [0, c, -s], [0, s, c]], 'y': [[c, 0, s], [0, 1, 0], [-s, 0, c]],
                     'z': [[c, -s, 0], [s, c, 0], [0, 0, 1]]}[axis])


UPRIGHT = rot('x', 180)                                         # model space (y down, front -z) facing the camera at +z


class Camera:
    def __init__(self, eye, target, fov):
        self.eye = np.asarray(eye, float)
        f = np.asarray(target, float) - self.eye
        f /= np.linalg.norm(f)
        r = np.cross(f, (0, 1, 0))
        r /= np.linalg.norm(r)
        self.axes = np.array([r, np.cross(r, f), -f])
        self.scale = 1 / math.tan(math.radians(fov) / 2)


def draw(img, camera, layers):
    """Draws the layers over img (h x w x 3, 0..1) in order, one depth for all. A layer: (faces, texture, tint, lit, brightness)."""
    h, w = img.shape[:2]
    depth = np.full((h, w), np.inf)
    holes = None if HOLES is None else (np.zeros((h, w), bool), np.full((h, w), np.inf))
    for faces, tex, tint, lit, bright in layers:
        if not len(faces):
            continue
        view = (faces[..., :3] - camera.eye) @ camera.axes.T
        n = faces[:, 0, 5:8]
        # each half of a face is left out by itself if it is seen from behind, as the game's graphics card does
        ahead = (view[..., 2] < -.02).all(1)
        order = np.nonzero(ahead)[0]
        middle = (faces[order, 0, :3] + faces[order, 2, :3]) / 2
        order = order[np.argsort(-np.linalg.norm(middle - camera.eye, axis=1), kind='stable')]
        th, tw = tex.shape[:2]
        for i in order:
            v = view[i]
            inv = -1 / v[:, 2]
            sx = (v[:, 0] * inv * camera.scale * h / 2) + w / 2
            sy = -(v[:, 1] * inv * camera.scale * h / 2) + h / 2
            shade = 1.0
            if lit:
                shade = min(1.0, sum(max(0.0, float(n[i] @ l)) for l in LIGHTS) * POWER + AMBIENT)
            colour = np.array([tint[0] * shade, tint[1] * shade, tint[2] * shade]) * bright
            for tri in ((0, 1, 2), (2, 3, 0)):
                a, b, c = tri
                if (sx[b] - sx[a]) * (sy[c] - sy[a]) - (sy[b] - sy[a]) * (sx[c] - sx[a]) >= 0:
                    continue
                fill(img, depth, sx, sy, inv, faces[i, :, 3], faces[i, :, 4], tri, tex, tw, th, colour, tint[3], holes)
    if holes:
        HOLES.append(holes[0])


def fill(img, depth, sx, sy, inv, us, vs, tri, tex, tw, th, colour, alpha, holes):
    a, b, c = tri
    h, w = depth.shape
    ax, bx, cx, ay, by, cy = sx[a], sx[b], sx[c], sy[a], sy[b], sy[c]
    x0, x1 = max(0, math.ceil(min(ax, bx, cx) - .5)), min(w - 1, math.floor(max(ax, bx, cx) - .5))
    y0, y1 = max(0, math.ceil(min(ay, by, cy) - .5)), min(h - 1, math.floor(max(ay, by, cy) - .5))
    if x0 > x1 or y0 > y1:
        return
    den = (by - cy) * (ax - cx) + (cx - bx) * (ay - cy)
    if abs(den) < 1e-9:
        return
    gx = np.arange(x0, x1 + 1) + .5
    gy = (np.arange(y0, y1 + 1) + .5)[:, None]
    la = ((by - cy) * (gx - cx) + (cx - bx) * (gy - cy)) / den
    lb = ((cy - ay) * (gx - cx) + (ax - cx) * (gy - cy)) / den
    lc = 1 - la - lb
    inside = (la >= 0) & (lb >= 0) & (lc >= 0)
    if not inside.any():
        return
    iw = la * inv[a] + lb * inv[b] + lc * inv[c]
    iw = np.where(inside, iw, 1)
    z = 1 / iw
    zone = depth[y0:y1 + 1, x0:x1 + 1]
    behind = inside & (z > zone + 1e-7)
    inside &= z <= zone + 1e-7
    if not inside.any() and not holes:
        return
    u = (la * us[a] * inv[a] + lb * us[b] * inv[b] + lc * us[c] * inv[c]) * z
    v = (la * vs[a] * inv[a] + lb * vs[b] * inv[b] + lc * vs[c] * inv[c]) * z
    # a hair inside the face's own window, as the game's edge pixels land
    iu = np.clip((u * tw).astype(int), 0, tw - 1)
    iv = np.clip((v * th).astype(int), 0, th - 1)
    spot = tex[iv, iu]
    if holes:                                                   # something solid came too late: glass in front was drawn first
        lost, solid = holes[0][y0:y1 + 1, x0:x1 + 1], holes[1][y0:y1 + 1, x0:x1 + 1]
        opaque = spot[..., 3] > .97
        lost |= behind & opaque & (z < solid - 1e-6)
        drawn = inside & opaque & (z <= solid)
        solid[drawn] = z[drawn]
        lost &= ~drawn
    inside &= spot[..., 3] >= .1
    if not inside.any():
        return
    al = (spot[..., 3] * alpha)[inside][:, None]
    region = img[y0:y1 + 1, x0:x1 + 1]
    region[inside] = region[inside] * (1 - al) + np.minimum(1, spot[..., :3][inside] * colour) * al
    zone[inside] = z[inside]


# ---- pictures

def backdrop(w, h, kind):
    y = np.linspace(0, 1, h)[:, None, None]
    top, bottom = {'dark': ((.135, .14, .17), (.05, .05, .065)), 'day': ((.50, .66, .93), (.74, .83, .95)),
                   'ash': ((.36, .345, .33), (.17, .16, .155)), 'end': ((.20, .10, .08), (.05, .035, .035))}[kind]
    return np.broadcast_to(np.array(top) + (np.array(bottom) - np.array(top)) * y, (h, w, 3)).copy()


def shrink(img):
    h, w = img.shape[0] // SMOOTH, img.shape[1] // SMOOTH
    small = img[:h * SMOOTH, :w * SMOOTH].reshape(h, SMOOTH, w, SMOOTH, 3).mean((1, 3))
    return Image.fromarray((np.clip(small, 0, 1) * 255 + .5).astype(np.uint8), 'RGB')


GLOW = (1, 1, 1, .92)                                           # LastHourglassGear.glowColour at rest


def hourglass_layers(shape, turn, move, bright):
    tex = texture('item/last_hourglass_model')
    lit, glow = (placed(f, turn, move) for f in shape)
    return [(lit, tex, (1, 1, 1, 1), True, bright), (glow, tex, GLOW, False, 1.0)]


def portrait(job):
    """One hourglass alone: (picture, width, height, yaw, pitch, distance, backdrop, brightness)."""
    picture, w, h, yaw, pitch, distance, kind, bright = job
    shape = dump([picture])[0]
    img = backdrop(w * SMOOTH, h * SMOOTH, kind)
    p, y = math.radians(pitch), math.radians(yaw)
    eye = np.array([math.sin(y) * math.cos(p), math.sin(p), math.cos(y) * math.cos(p)]) * distance
    draw(img, Camera(eye, (0, 0, 0), 22), hourglass_layers(shape, UPRIGHT, (0, 0, 0), bright))
    return shrink(img)


def font(size):
    try:
        return ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', size)
    except OSError:
        return ImageFont.load_default()


def sheet(tiles, path, title, width):
    """tiles: [(x, y, image, label)]; writes them under a title."""
    bottom = max(y + im.height for _, y, im, _ in tiles) + 12
    out = Image.new('RGB', (width, bottom), (16, 16, 19))
    d = ImageDraw.Draw(out)
    d.text((14, 11), title, fill=(224, 222, 214), font=font(17))
    for x, y, im, label in tiles:
        out.paste(im, (x, y))
        if label:
            d.text((x + 9, y + 7), label, fill=(0, 0, 0), font=font(14))
            d.text((x + 8, y + 6), label, fill=(236, 234, 226), font=font(14))
    out.save(path)
    print('wrote', path)


def sealed(pool, folder):
    hero = ('still,0,sealed,60', 760, 1010, -14, 16, 2.35, 'dark', 1.0)
    jobs = [hero] + [('still,0,sealed,%d' % (60 + 30 * i), 380, 500, yaw, pitch, 2.35, kind, bright)
                     for i, (yaw, pitch, kind, bright) in enumerate(((20, 8, 'day', 1), (110, 24, 'day', 1), (200, 5, 'dark', .8), (-60, -14, 'ash', 1)))]
    done = pool.map(portrait, jobs)
    tiles = [(12, 42, done[0], 'sealed')]
    for i, name in enumerate(('front, daylight', 'side, from above', 'back, dim light', 'from below')):
        tiles.append((784 + (i % 2) * 392, 42 + (i // 2) * 510, done[1 + i], name))
    sheet(tiles, folder / 'sealed.png', 'The Last Hourglass, sealed: whole though cracked', 1568)


def unsealed(pool, folder):
    names = ('Morning', 'Noon', 'Dusk', 'Midnight')
    jobs = [('still,%d,unsealed,%d' % (i, (20, 95, 60, 60)[i]), 470, 620, -14, (10, 10, 16, 10)[i], 2.55, ('day', 'day', 'ash', 'dark')[i],
             (1, 1, .95, .75)[i]) for i in range(4)]
    jobs += [('still,3,running,200', 470, 620, 12, 6, 2.55, 'end', .7), ('still,1,running,411', 470, 620, -30, 24, 2.55, 'end', .7),
             ('still,0,sealing,120', 470, 620, -14, 10, 2.55, 'dark', 1), ('still,2,unsealed,300', 470, 620, 140, 26, 2.55, 'dark', 1)]
    jobs += [('still,0,unsealed,%d,%.2f' % (60 + i, burst), 470, 560, -14, 10, 2.35, 'ash', 1) for i, burst in enumerate((.05, .3, .75, 1.22))]
    done = pool.map(portrait, jobs)
    tiles = [(12 + 482 * i, 42, done[i], 'unsealed, ' + names[i]) for i in range(4)]
    for i, name in enumerate(('Ragnarok at Midnight', 'Ragnarok at Noon', 'being sealed again', 'Dusk, from behind and above')):
        tiles.append((12 + 482 * i, 674, done[4 + i], name))
    for i, name in enumerate(('unsealing: it cracks open...', '...flies apart...', '...along those very cracks...', '...a little too far, then swings back')):
        tiles.append((12 + 482 * i, 1306, done[8 + i], name))
    sheet(tiles, folder / 'unsealed.png', 'The Last Hourglass, unsealed: the glass is broken and the sand holds it', 1940)


# ---- in the hand

def grain(colour, seed, spread=.12, size=16):
    """A plain 16 x 16 texture with a little noise, as blocks and skins have."""
    n = np.random.default_rng(seed).random((size, size, 1)) * 2 * spread - spread
    out = np.ones((size, size, 4), np.float32)
    out[..., :3] = np.clip(np.array(colour) * (1 + n), 0, 1)
    return out


def box(x0, y0, z0, x1, y1, z1):
    """A box's six faces (y down, as model cubes)."""
    p = {(i, j, k): ((x0, x1)[i], (y0, y1)[j], (z0, z1)[k]) for i in (0, 1) for j in (0, 1) for k in (0, 1)}
    faces = []
    for corners, n in ((((1, 0, 0), (0, 0, 0), (0, 1, 0), (1, 1, 0)), (0, 0, -1)), (((0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1)), (0, 0, 1)),
                       (((0, 0, 0), (0, 0, 1), (0, 1, 1), (0, 1, 0)), (-1, 0, 0)), (((1, 0, 1), (1, 0, 0), (1, 1, 0), (1, 1, 1)), (1, 0, 0)),
                       (((0, 0, 1), (1, 0, 1), (1, 0, 0), (0, 0, 0)), (0, -1, 0)), (((0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)), (0, 1, 0))):
        faces.append([(*p[c], u, v, *n) for c, (u, v) in zip(corners, ((0, 0), (1, 0), (1, 1), (0, 1)))])
    return wound(faces)


def body(slim, bright):
    """A player holding something in both hands: [(faces in the world, texture)] and where each arm's pixels go."""
    skin, shirt, trousers, hair = (.72, .53, .42), (.20, .42, .44), (.22, .22, .36), (.24, .16, .11)
    world = np.diag([-1, -1, 1]) * .9375                        # the game's own flip of a model, and a player's size
    up = np.array([0, 1.407, 0])
    parts = [(box(-4, -8, -4, 4, 0, 4), skin, 1), (box(-4.2, -8.3, -4.2, 4.2, -5.4, 4.2), hair, 2), (box(-4.2, -5.4, -1, 4.2, -2, 4.2), hair, 3),
             (box(-3, -4, -4.05, -1, -3, -4), (.9, .9, .95), 4), (box(1, -4, -4.05, 3, -3, -4), (.9, .9, .95), 4),
             (box(-2, -4, -4.08, -1, -3, -4), (.25, .22, .5), 5), (box(1, -4, -4.08, 2, -3, -4), (.25, .22, .5), 5),
             (box(-4, 0, -2, 4, 12, 2), shirt, 6), (box(-3.9, 12, -2, .1, 24, 2), trousers, 7), (box(-.1, 12, -2, 3.9, 24, 2), trousers, 8)]
    layers = [(placed(f, world, up), grain(c, n), (1, 1, 1, 1), True, bright) for f, c, n in parts]
    arms = {}
    for right in (True, False):
        turn, wide = rot('x', -18), 3 if slim else 4
        x0 = 1 - wide if right else -1
        pivot = np.array([-5 if right else 5, 2.5 if slim else 2, 0])
        for f, c, n in ((box(x0, -2, -2, x0 + wide, 4, 2), shirt, 9), (box(x0, 4, -2, x0 + wide, 10, 2), skin, 10)):
            layers.append((placed(f, world @ turn, up + world @ pivot / 16), grain(c, n), (1, 1, 1, 1), True, bright))
        arms[right] = (world @ turn, up + world @ pivot / 16)
    return layers, arms


def land(w, h, camera, kind):
    """Sky, and a flat of grass or ash under it."""
    img = backdrop(w, h, {'day': 'day', 'dusk': 'ash', 'night': 'dark'}[kind])
    ys, xs = np.mgrid[0:h, 0:w]
    ray = np.stack([(xs + .5 - w / 2) / (h / 2) / camera.scale, -(ys + .5 - h / 2) / (h / 2) / camera.scale, -np.ones((h, w))], -1) @ camera.axes
    t = np.where(ray[..., 1] < -1e-3, -camera.eye[1] / np.minimum(ray[..., 1], -1e-3), 0)
    x, z = camera.eye[0] + ray[..., 0] * t, camera.eye[2] + ray[..., 2] * t
    spots = np.random.default_rng(4).random((97, 89))
    v = spots[np.floor(x * 16).astype(int) % 97, np.floor(z * 16).astype(int) % 89] * .22 + .84
    v *= .95 + .1 * spots[np.floor(x).astype(int) % 97, np.floor(z).astype(int) % 89]
    base = {'day': (.42, .60, .29), 'dusk': (.40, .385, .36), 'night': (.13, .13, .14)}[kind]
    haze = np.clip(t / 40, 0, 1)[..., None]
    ground = np.array(base) * v[..., None] * (1 - haze) + img[h // 2] * haze
    return np.where((t > 0)[..., None], ground, img)


def third(job):
    """Both hands: (right's picture, left's picture, slim, width, height, eye, target, fov, land, brightness)."""
    one, two, slim, w, h, eye, target, fov, kind, bright = job
    layers, arms = body(slim, bright)
    who = 'slim' if slim else 'wide'
    held = [(True, one), (False, two)]
    shapes = dump(['hand:%s:%s:third,%s' % ('right' if r else 'left', who, p) for r, p in held if p])
    camera = Camera(eye, target, fov)
    late = []
    for (right, _), shape in zip([a for a in held if a[1]], shapes):
        lit, glow = hourglass_layers(shape, *arms[right], bright)
        layers.append(lit)
        late.append(glow)
    img = land(w * SMOOTH, h * SMOOTH, camera, kind)
    draw(img, camera, layers + late)
    return shrink(img)


def arm_transform(right, slim, equip=0.0, swing=0.0):
    """HandGear's first-person arm (armTransform, then the arm part's own pose), step by step: a 4 x 4."""
    f = 1 if right else -1
    m = np.eye(4)

    def move(x, y, z):
        t = np.eye(4)
        t[:3, 3] = x, y, z
        m[:] = m @ t

    def turn(axis, degrees):
        t = np.eye(4)
        t[:3, :3] = rot(axis, degrees)
        m[:] = m @ t
    root = math.sqrt(swing)
    move(f * (-.3 * math.sin(root * math.pi) + .64000005), .4 * math.sin(root * math.pi * 2) - .6 + equip * -.6,
         -.4 * math.sin(swing * math.pi) - .71999997)
    turn('y', f * 45)
    turn('y', f * math.sin(root * math.pi) * 70)
    turn('z', f * math.sin(swing * swing * math.pi) * -20)
    move(f * -1, 3.6, 3.5)
    turn('z', f * 120)
    turn('x', 200)
    turn('y', f * -135)
    move(f * 5.6, 0, 0)
    move((-5 if right else 5) / 16, (2.5 if slim else 2) / 16, 0)
    turn('z', math.degrees(.1 if right else -.1))
    return m


def first(job):
    """Your own view: (right's picture, left's picture, slim, width, height, land, brightness, swing)."""
    one, two, slim, w, h, kind, bright, swing = job
    who = 'slim' if slim else 'wide'
    held = [(r, p) for r, p in ((True, one), (False, two)) if p]
    shapes = dump(['hand:%s:%s:first,%s' % ('right' if r else 'left', who, p) for r, p in held])
    world = Camera((0, 1.62, 0), (0, 1.62, -1), 70)
    img = land(w * SMOOTH, h * SMOOTH, world, kind)
    layers, late = [], []
    for (right, _), shape in zip(held, shapes):
        m = arm_transform(right, slim, 0, swing if right else 0)
        lit, glow = hourglass_layers(shape, m[:3, :3], m[:3, 3], bright)
        layers.append(lit)
        late.append(glow)
    draw(img, Camera((0, 0, 0), (0, 0, -1), 70), layers + late)
    out = shrink(img)
    d = ImageDraw.Draw(out)
    d.line((w // 2 - 7, h // 2, w // 2 + 7, h // 2), fill=(235, 235, 235))
    d.line((w // 2, h // 2 - 7, w // 2, h // 2 + 7), fill=(235, 235, 235))
    return out


def in_hand(pool, folder):
    tall = [('0,sealed,60', '1,unsealed,150', False, 600, 640, (-.75, 1.55, -2.6), (0, .93, 0), 36, 'day', 1.0),
            ('3,unsealed,400', None, True, 430, 640, (1.5, 1.35, -1.9), (.16, .93, 0), 30, 'night', .75),
            (None, '1,unsealed,95', False, 430, 640, (-2.1, 1.7, 1.3), (-.15, .93, -.1), 32, 'dusk', .95),
            ('0,sealed,60', '3,unsealed,60', False, 436, 640, (-1.2, 1.62, -6), (0, 1, 0), 45.2, 'day', 1.0)]
    wide = [('0,sealed,60', None, False, 960, 540, 'day', 1.0, 0), ('2,unsealed,260', '0,sealed,200', False, 960, 540, 'dusk', .95, 0),
            ('3,running,420', None, False, 960, 540, 'night', .7, 0), ('0,sealed,60', None, True, 960, 540, 'day', 1.0, .35)]
    a, b = pool.map_async(third, tall), pool.map_async(first, wide)
    a, b = a.get(), b.get()
    tiles, x = [], 12
    for im, name in zip(a, ('both hands: sealed right, unsealed left (Noon)', 'slim arms, unsealed, Midnight', 'left hand, from the side', 'six blocks off, as on a 1080p screen')):
        tiles.append((x, 42, im, name))
        x += im.width + 12
    for i, (im, name) in enumerate(zip(b, ('your view, sealed', 'your view, Dusk in the right hand, sealed in the left', 'your view, Ragnarok', 'your view, mid-swing (slim arms)'))):
        tiles.append((12 + (i % 2) * 972, 694 + (i // 2) * 552, im, name))
    sheet(tiles, folder / 'in-hand.png', 'The Last Hourglass in the hand', 1956)


# ---- the inventory icons and the 3D item model

def item_faces(name):
    """The faces of models/item/<name>.json in blocks round the middle of the model, and its texture."""
    model = json.loads((ASSETS / 'models/item' / (name + '.json')).read_text())
    tex = texture(model['textures']['all'].split(':')[1])
    corners = {'north': ((1, 1, 0), (0, 1, 0), (0, 0, 0), (1, 0, 0)), 'south': ((0, 1, 1), (1, 1, 1), (1, 0, 1), (0, 0, 1)),
               'west': ((0, 1, 0), (0, 1, 1), (0, 0, 1), (0, 0, 0)), 'east': ((1, 1, 1), (1, 1, 0), (1, 0, 0), (1, 0, 1)),
               'up': ((0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)), 'down': ((0, 0, 1), (1, 0, 1), (1, 0, 0), (0, 0, 0))}
    normals = {'north': (0, 0, -1), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0), 'up': (0, 1, 0), 'down': (0, -1, 0)}
    lit, glowing = [], []
    for element in model['elements']:
        lo, hi = element['from'], element['to']
        turn, origin = np.eye(3), np.array([8, 8, 8.])
        if 'rotation' in element:
            turn, origin = rot(element['rotation']['axis'], element['rotation']['angle']), np.array(element['rotation']['origin'], float)
        for side, face in element['faces'].items():
            u0, v0, u1, v1 = (c / 16 for c in face['uv'])
            n = turn @ np.array(normals[side], float)
            out = []
            for (i, j, k), (u, v) in zip(corners[side], ((u0, v0), (u1, v0), (u1, v1), (u0, v1))):
                at = turn @ (np.array([(lo, hi)[i][0], (lo, hi)[j][1], (lo, hi)[k][2]]) - origin) + origin
                out.append([*((at - 8) / 16), u, v, *n])
            (glowing if element.get('light_emission') else lit).append(out)
    return wound(lit), wound(glowing), tex


def item(job):
    """The 3D item model alone: (name, width, height, yaw, pitch, scale, backdrop, brightness)."""
    name, w, h, yaw, pitch, scale, kind, bright = job
    lit, glowing, tex = item_faces(name)
    img = backdrop(w * SMOOTH, h * SMOOTH, kind)
    p, y = math.radians(pitch), math.radians(yaw)
    eye = np.array([math.sin(y) * math.cos(p), math.sin(p), math.cos(y) * math.cos(p)]) * 4 / scale
    draw(img, Camera(eye, (0, 0, 0), 20), [(lit, tex, (1, 1, 1, 1), True, bright), (glowing, tex, (1, 1, 1, 1), False, 1.0)])
    return shrink(img)


def slot(icon, zoom):
    """An icon in an inventory slot, 'zoom' screen pixels to one of its own."""
    size = 18 * zoom
    out = Image.new('RGBA', (size, size), (139, 139, 139, 255))
    d = ImageDraw.Draw(out)
    d.rectangle((0, 0, size - 1, zoom - 1), fill=(55, 55, 55))
    d.rectangle((0, 0, zoom - 1, size - 1), fill=(55, 55, 55))
    d.rectangle((0, size - zoom, size - 1, size - 1), fill=(255, 255, 255))
    d.rectangle((size - zoom, 0, size - 1, size - 1), fill=(255, 255, 255))
    out.alpha_composite(icon.resize((16 * zoom, 16 * zoom), Image.NEAREST), (zoom, zoom))
    return out.convert('RGB')


def icon(pool, folder):
    tiles, x = [], 12
    strips = [Image.open(ASSETS / 'textures/item' / ('last_hourglass%s.png' % s)).convert('RGBA') for s in ('', '_unsealed', '_burning')]
    frames = [[s.crop((0, 16 * i, 16, 16 * i + 16)) for i in range(s.height // 16)] for s in strips]
    for one, name in zip(frames, ('sealed', 'unsealed', 'burning')):
        tiles.append((x, 42, slot(one[0], 16), ''))
        tiles.append((x + 296, 42, slot(one[6], 4), ''))
        tiles.append((x + 296, 122, slot(one[12], 3), ''))
        tiles.append((x + 296, 184, slot(one[18], 2), ''))
        tiles.append((x + 296, 226, slot(one[0], 1), ''))
        x += 392
    y = 342
    for one in frames:
        line = Image.new('RGB', (24 * 48, 50), (139, 139, 139))
        for i, f in enumerate(one):
            big = f.resize((48, 48), Image.NEAREST)
            line.paste(big, (i * 48, 1), big)
        tiles.append((12, y, line, ''))
        y += 58
    jobs = [('last_hourglass', 380, 470, 20 + 180, 14, 1, 'dark', 1), ('last_hourglass_unsealed', 380, 470, 20 + 180, 14, 1, 'day', 1),
            ('last_hourglass_burning', 380, 470, 20 + 180, 14, 1, 'dark', .8)]
    for i, (im, name) in enumerate(zip(pool.map(item, jobs), ('the 3D model: dropped, item frames, mobs', 'unsealed', 'Midnight'))):
        tiles.append((12 + i * 392, y + 6, im, name))
    sheet(tiles, folder / 'icon.png', 'The Last Hourglass: icons (24 frames each) and the 3D item model', 1186)


def lost(job):
    """The share (percent) of a picture where the sorting lost something solid behind glass."""
    global HOLES
    HOLES = []
    portrait(job)
    share = float(HOLES[0].mean()) * 100
    HOLES = None
    return share


def check(pool, folder):
    jobs = [('still,%s,60' % state, 400, 500, yaw, pitch, distance, 'day', 1) for state in ('0,sealed', '1,unsealed', '3,unsealed', '3,running')
            for yaw, pitch in ((0, 5), (40, 20), (100, -10), (200, 35)) for distance in (2.35, 6)]
    for job, share in zip(jobs, pool.map(lost, jobs)):
        print('%-22s yaw %4d pitch %4d distance %.2f: %.2f%% lost' % (job[0], job[3], job[4], job[5], share))


SHEETS = {'sealed': sealed, 'unsealed': unsealed, 'in-hand': in_hand, 'icon': icon}


def main():
    global CLASSES
    CLASSES = sys.argv[1]
    folder = Path(sys.argv[2])
    folder.mkdir(parents=True, exist_ok=True)
    wanted = sys.argv[3:] or list(SHEETS)
    with Pool(4) as pool:
        for name in wanted:
            (check if name == 'check' else SHEETS[name])(pool, folder)


if __name__ == '__main__':
    main()
