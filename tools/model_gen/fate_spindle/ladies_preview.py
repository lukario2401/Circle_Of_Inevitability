"""Draws what stands and hangs round the bearer of the unsealed Fate Spindle without the game, the way the game would.

LadiesDump.java runs the game's own classes (LadiesPlaces, LadiesFigure, RiverCourse, EdictWordsSewn, BladeBound), so every place,
fold and letter in these pictures is where the game puts it. This file only plays the graphics card, with the game's rules:
faces seen from behind are left out; 'solid' faces are sorted far to near, blended, lit by the game's two lights by each corner's
normal, spots fainter than a tenth are holes, and every drawn pixel hides what comes after it behind it; 'soft' faces are blended and
'glow' faces added, both hide nothing; no smoothing of the texture.

  J=src/main/java/net/lukario/circleofinevitability
  javac -d /tmp/ladies $J/particles/fx/LiveMesh.java $(grep -L "net.minecraft" $J/client/fate_spindle/{Ladies,River,EdictWords,Blade}*.java) \\
      tools/model_gen/fate_spindle/LadiesDump.java
  python3 tools/model_gen/fate_spindle/ladies_preview.py /tmp/ladies OUT_FOLDER [women river edict-words blade ...]

Needs Pillow and numpy.
"""
import math
import os
import re
import struct
import subprocess
import sys
from multiprocessing import Pool
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[3]
ASSETS = ROOT / 'src/main/resources/assets/circle_of_inevitability'
CLASSES = '/tmp/ladies'
SMOOTH = 2                                                      # samples across each picture pixel
GATHERER, WEAVER, JUDGE = 0, 1, 2

LIGHTS = [np.array(v) / np.linalg.norm(v) for v in ((.2, 1, -.7), (-.2, 1, .7))]
AMBIENT, POWER = .4, .6

# sky above and at the horizon, ground, how bright the world is, its colour
WORLDS = {'day': ((.45, .62, .93), (.72, .82, .96), (.36, .47, .27), 1.0, (1, 1, 1)),
          'dark': ((.034, .042, .075), (.105, .120, .170), (.095, .118, .105), .34, (.82, .90, 1.1)),
          'cave': ((.05, .05, .055), (.03, .03, .034), (.13, .13, .135), .5, (1, .95, .86))}


def texture():
    return np.asarray(Image.open(ASSETS / 'textures/entity/fate_spindle/ladies.png').convert('RGBA')).astype(np.float64) / 255


WHITE = np.ones((1, 1, 4))


def dump(lines):
    """The three meshes the game's classes make: each (corners n x 4 x 8, colours n x 4 x 4, light n x 4)."""
    env = {k: v for k, v in os.environ.items() if k != 'JAVA_TOOL_OPTIONS'}
    data = subprocess.run(['java', '-cp', CLASSES, 'net.lukario.circleofinevitability.client.fate_spindle.LadiesDump'], input='\n'.join([*lines, 'draw']).encode(),
                          stdout=subprocess.PIPE, check=True, env=env).stdout
    out, at = [], 0
    kind = np.dtype([('p', '>f4', 8), ('c', '>u4'), ('l', '>u4')])
    for _ in range(3):
        n = struct.unpack_from('>i', data, at)[0]
        raw = np.frombuffer(data, kind, n * 4, at + 4).reshape(n, 4)
        at += 4 + n * 160
        colour = np.stack([(raw['c'] >> s & 255) / 255 for s in (16, 8, 0, 24)], -1)
        light = np.maximum((raw['l'] >> 4 & 15) / 15, 0)
        out.append((raw['p'].astype(np.float64), colour, light))
    return out


class Camera:
    def __init__(self, eye, target, fov=70, yaw=None, pitch=None):
        self.eye = np.asarray(eye, float)
        if yaw is not None:
            a, b = math.radians(yaw), math.radians(pitch or 0)
            target = self.eye + (-math.sin(a) * math.cos(b), -math.sin(b), math.cos(a) * math.cos(b))
        f = np.asarray(target, float) - self.eye
        f /= np.linalg.norm(f)
        r = np.cross(f, (0, 1, 0))
        r /= np.linalg.norm(r)
        self.axes = np.array([r, np.cross(r, f), -f])
        self.scale = 1 / math.tan(math.radians(fov) / 2)


class Canvas:
    def __init__(self, camera, size, world, ground=0.0):
        self.camera, (self.w, self.h) = camera, (size[0] * SMOOTH, size[1] * SMOOTH)
        top, low, grass, self.bright, self.cast = WORLDS[world]
        self.cast = np.array(self.cast)
        w, h = self.w, self.h
        ys, xs = np.mgrid[0:h, 0:w]
        dirs = np.stack([(xs + .5 - w / 2) / (h / 2) / camera.scale, -(ys + .5 - h / 2) / (h / 2) / camera.scale, -np.ones((h, w))], -1) @ camera.axes
        flat = dirs / np.linalg.norm(dirs, axis=-1, keepdims=True)
        self.img = np.array(low) + (np.array(top) - np.array(low)) * np.clip(flat[..., 1:2] * 1.6, 0, 1)
        self.depth = np.full((h, w), np.inf)
        if ground is not None:
            with np.errstate(all='ignore'):
                t = (ground - camera.eye[1]) / dirs[..., 1]
            hit = (t > 0) & np.isfinite(t) & (t < 90)
            at = camera.eye + dirs * np.where(hit, t, 0)[..., None]
            cx, cz = np.floor(at[..., 0]).astype(int), np.floor(at[..., 2]).astype(int)
            px, pz = np.floor(at[..., 0] * 16).astype(int), np.floor(at[..., 2] * 16).astype(int)
            grain = ((px * 73856093 ^ pz * 19349663) >> 7) % 97 / 97
            edge = (np.minimum(at[..., 0] - cx, at[..., 2] - cz) < 1 / 16) * .06
            shade = (.86 + .20 * grain - edge + ((cx + cz) % 2) * .03)[..., None]
            far = np.clip(t / 90, 0, 1)[..., None] ** 1.5
            col = np.array(grass) * shade * (1 - far) + np.array(low) * far
            self.img = np.where(hit[..., None], col, self.img)
            self.depth[hit] = t[hit]                            # the length along the view axis: dirs has -1 there

    def lightmap(self, light):
        """How bright a thing with this block light is here (full bright: 1)."""
        return np.maximum(light ** 1.4, self.bright)

    def faces(self, mesh, tex, way):
        p, colour, light = mesh
        if not len(p):
            return
        cam = self.camera
        view = p[..., :3] @ cam.axes.T
        ahead = (view[..., 2] < -.03).all(1)
        middle = (p[:, 0, :3] + p[:, 2, :3]) / 2
        order = np.nonzero(ahead)[0]
        order = order[np.argsort(-np.linalg.norm(middle[order], axis=1), kind='stable')]
        if way == 'solid':
            n = p[..., 5:8]
            shade = np.minimum(1, sum(np.maximum(0, n @ l) for l in LIGHTS) * POWER + AMBIENT)
            lm = self.lightmap(light)[..., None]
            cast = self.cast * (1 - light[..., None]) + light[..., None]
            rgb = colour[..., :3] * (shade[..., None] * lm * cast)
        else:
            rgb = colour[..., :3]
        rgba = np.concatenate([rgb, colour[..., 3:]], -1)
        w, h = self.w, self.h
        inv = np.zeros(view.shape[:2])
        inv[order] = -1 / view[order][..., 2]
        sx = view[..., 0] * inv * cam.scale * h / 2 + w / 2
        sy = -view[..., 1] * inv * cam.scale * h / 2 + h / 2
        for i in order:
            for tri in ((0, 1, 2), (2, 3, 0)):
                self.fill(sx[i, tri], sy[i, tri], inv[i, tri], p[i, tri, 3], p[i, tri, 4], rgba[i, tri], tex, way)

    def fill(self, x, y, inv, us, vs, rgba, tex, way):
        (ax, bx, cx), (ay, by, cy) = x, y
        den = (by - cy) * (ax - cx) + (cx - bx) * (ay - cy)
        if (bx - ax) * (cy - ay) - (by - ay) * (cx - ax) >= 0 or abs(den) < 1e-9:       # seen from behind
            return
        x0, x1 = max(0, math.ceil(min(ax, bx, cx) - .5)), min(self.w - 1, math.floor(max(ax, bx, cx) - .5))
        y0, y1 = max(0, math.ceil(min(ay, by, cy) - .5)), min(self.h - 1, math.floor(max(ay, by, cy) - .5))
        if x0 > x1 or y0 > y1:
            return
        gx, gy = np.arange(x0, x1 + 1) + .5, (np.arange(y0, y1 + 1) + .5)[:, None]
        la = ((by - cy) * (gx - cx) + (cx - bx) * (gy - cy)) / den
        lb = ((cy - ay) * (gx - cx) + (ax - cx) * (gy - cy)) / den
        lc = 1 - la - lb
        ok = (la >= 0) & (lb >= 0) & (lc >= 0)
        if not ok.any():
            return
        la, lb, lc = la[ok], lb[ok], lc[ok]
        zone = self.depth[y0:y1 + 1, x0:x1 + 1]
        z = 1 / (la * inv[0] + lb * inv[1] + lc * inv[2])
        near = z <= zone[ok] + 1e-6
        if not near.any():
            return
        la, lb, lc, z = la[near] * inv[0] * z[near], lb[near] * inv[1] * z[near], lc[near] * inv[2] * z[near], z[near]
        idx = np.nonzero(ok)
        idx = idx[0][near], idx[1][near]
        th, tw = tex.shape[:2]
        spot = tex[np.clip(((la * vs[0] + lb * vs[1] + lc * vs[2]) * th).astype(int), 0, th - 1), np.clip(((la * us[0] + lb * us[1] + lc * us[2]) * tw).astype(int), 0, tw - 1)]
        if way == 'solid':
            keep = spot[:, 3] >= .1
            if not keep.any():
                return
            la, lb, lc, z, spot, idx = la[keep], lb[keep], lc[keep], z[keep], spot[keep], (idx[0][keep], idx[1][keep])
        col = spot * (la[:, None] * rgba[0] + lb[:, None] * rgba[1] + lc[:, None] * rgba[2])
        a = col[:, 3:]
        region = self.img[y0:y1 + 1, x0:x1 + 1]
        if way == 'glow':
            region[idx] = region[idx] + col[:, :3] * a
        else:
            region[idx] = region[idx] * (1 - a) + col[:, :3] * a
        if way == 'solid':
            zone[idx] = z

    def picture(self):
        s = SMOOTH
        small = np.clip(self.img, 0, 1).reshape(self.h // s, s, self.w // s, s, 3).mean((1, 3))
        return Image.fromarray((small * 255 + .5).astype(np.uint8), 'RGB')


# ---- someone to stand behind

def box(out, a, b, colour, turn, at, pivot=(0, 0, 0), tilt=None):
    """A box in player pixels (16 to a block, y up, front +z), turned round its pivot, then placed."""
    a, b = np.array(a, float), np.array(b, float)
    k = .9375 / 16
    for n, u, v in (((0, 0, 1), (1, 0, 0), (0, 1, 0)), ((0, 0, -1), (-1, 0, 0), (0, 1, 0)), ((1, 0, 0), (0, 0, -1), (0, 1, 0)), ((-1, 0, 0), (0, 0, 1), (0, 1, 0)),
                    ((0, 1, 0), (1, 0, 0), (0, 0, -1)), ((0, -1, 0), (1, 0, 0), (0, 0, 1))):
        n, u, v = (np.array(q, float) for q in (n, u, v))
        mid, half = (a + b) / 2, (b - a) / 2
        c = [mid + n * half + u * half * su + v * half * sv for su, sv in ((-1, 1), (-1, -1), (1, -1), (1, 1))]
        if tilt is not None:
            c = [(tilt @ (q - pivot)) + pivot for q in c]
            n = tilt @ n
        out.append((np.array([turn @ (q * k) + at for q in c]), turn @ n, colour))


def rot(axis, degrees):
    a = math.radians(degrees)
    c, s = math.cos(a), math.sin(a)
    return np.array({'x': [[1, 0, 0], [0, c, -s], [0, s, c]], 'y': [[c, 0, s], [0, 1, 0], [-s, 0, c]], 'z': [[c, -s, 0], [s, c, 0], [0, 0, 1]]}[axis])


def bearer(camera, at=(0, 0, 0), yaw=0, right_arm=0, left_arm=0, skin=((.80, .62, .50), (.26, .20, .17), (.24, .28, .38), (.20, .21, .27))):
    """A plain player as a solid mesh. right_arm: how far it is lifted ahead, degrees."""
    face, hair, coat, legs = skin
    turn, out, at = rot('y', -yaw), [], np.asarray(at, float)
    box(out, (-4, 24, -4), (4, 30, 4), face, turn, at)
    box(out, (-4.2, 29, -4.2), (4.2, 32.4, 4.2), hair, turn, at)
    box(out, (-4.2, 25, -4.3), (4.2, 30, -1), hair, turn, at)
    for x in (-2.4, 1.2):
        box(out, (x, 27, 4), (x + 1.2, 28, 4.05), (.18, .20, .28), turn, at)
    box(out, (-4, 12, -2), (4, 24, 2), coat, turn, at)
    box(out, (-4.1, 12, -2.1), (4.1, 13.4, 2.1), (.36, .30, .24), turn, at)
    for side, lift in ((-1, right_arm), (1, left_arm)):
        tilt = rot('x', -lift)
        box(out, (side * 6 - 2, 14.5, -2), (side * 6 + 2, 24, 2), tuple(c * .92 for c in coat), turn, at, np.array([side * 6, 22, 0]), tilt)
        box(out, (side * 6 - 2, 12, -2), (side * 6 + 2, 14.5, 2), face, turn, at, np.array([side * 6, 22, 0]), tilt)
        box(out, (side * 2 - 2, 0, -2), (side * 2 + 2, 12, 2), legs if side < 0 else tuple(c * .94 for c in legs), turn, at)
    n = len(out)
    p, c = np.zeros((n, 4, 8)), np.ones((n, 4, 4))
    for i, (corners, normal, colour) in enumerate(out):
        p[i, :, :3], p[i, :, 5:8], c[i, :, :3] = corners - camera.eye, normal, colour
    return p, c, np.zeros((n, 4))


def matrix(m):
    return ' '.join(f'{v:.6f}' for v in np.asarray(m)[:3].reshape(-1))


def part(camera, right, lift, at=(0, 0, 0), yaw=0):
    """The arm part's own place (blocks, y down, front -z), camera-relative, as the game stands a player's arm."""
    m = np.eye(4)
    m[:3, 3] = np.asarray(at, float) - camera.eye
    turn, flip, down, arm, tilt = (np.eye(4) for _ in range(5))
    turn[:3, :3] = rot('y', 180 - yaw)
    flip[:3, :3] = np.diag([-1, -1, 1]) * .9375
    down[1, 3] = -1.501
    arm[:3, 3] = (-5 / 16 if right else 5 / 16), 2 / 16, 0
    tilt[:3, :3] = rot('x', -lift)
    return m @ turn @ flip @ down @ arm @ tilt


def constant(name, java):
    """A number (or several) out of one of the game's classes."""
    text = (ROOT / 'src/main/java/net/lukario/circleofinevitability/client/fate_spindle' / f'{java}.java').read_text()
    return float(re.search(name + r' = (-?[\d.]+)f', text)[1])


def scene(lines, camera, size=(420, 560), world='dark', bodies=(), ground=0.0):
    """bodies: keyword sets for bearer(...). lines: what LadiesDump draws."""
    canvas = Canvas(camera, size, world, ground)
    tex = texture()
    for body in bodies:
        canvas.faces(bearer(camera, **body), WHITE, 'solid')
    e = camera.eye
    solid, soft, glow = dump([f'camera {e[0]} {e[1]} {e[2]}', *lines])
    canvas.faces(solid, tex, 'solid')
    canvas.faces(soft, tex, 'soft')
    canvas.faces(glow, tex, 'glow')
    return canvas.picture()


# ---- pictures

def font(size):
    try:
        return ImageFont.truetype('DejaVuSans.ttf', size)
    except OSError:
        return ImageFont.load_default()


def run(job):
    label, kw = job
    picture = scene(**kw)
    d = ImageDraw.Draw(picture)
    d.text((8, 7), label, fill=(0, 0, 0), font=font(13))
    d.text((7, 6), label, fill=(236, 240, 246), font=font(13))
    return picture


def panel(jobs, columns, target, head=None):
    with Pool() as pool:
        pictures = pool.map(run, jobs, chunksize=1)
    w, h = pictures[0].size
    top = 30 if head else 0
    rows = math.ceil(len(pictures) / columns)
    out = Image.new('RGB', (columns * w, rows * h + top), (18, 19, 24))
    if head:
        ImageDraw.Draw(out).text((10, 7), head, fill=(224, 230, 240), font=font(15))
    for i, p in enumerate(pictures):
        out.paste(p, (i % columns * w, i // columns * h + top))
    out.save(target)
    print('wrote', target)


def three(lead, world='dark', x=0, z=0, yaw=0, round_=0, done=0, of=9, pulse=0, own=0, speed=0, since=140, turned=0, before=None):
    light = WORLDS[world][3]
    return f'three {x} {z} {yaw} {lead} {round_} {done} {of} {pulse} {max(light, .35)} {own} {speed} {since} {turned}' + (f' {before}' if before is not None else '')


def around(yaw, distance, high, target=(0, 1.25, 0), fov=50):
    """A camera at this many degrees round the bearer: 0 is before them, 180 behind."""
    a = math.radians(yaw)
    return Camera((math.sin(a) * distance, high, math.cos(a) * distance), target, fov)


def women(out):
    names = {-1: 'none leads', WEAVER: 'the weaver leads', GATHERER: 'the gatherer leads', JUDGE: 'the judge leads'}
    done, of = {-1: 0, WEAVER: 3, GATHERER: 6, JUDGE: 2}, {-1: 1, WEAVER: 5, GATHERER: 9, JUDGE: 3}
    size, one = (400, 540), dict(bodies=[dict()])
    front, side, back = around(8, 5.0, 1.8, (0, 1.62, -.5)), around(72, 5.6, 1.9, (0, 1.62, -.75)), around(195, 6.6, 2.2, (0, 1.55, -.4))
    jobs = []
    for i, (lead, name) in enumerate(names.items()):
        what = lambda world, **kw: [three(lead, world, done=done[lead], of=of[lead], **kw)]
        for label, cam, world in ((name + ', from before', front, 'dark'), ('from the side', side, 'dark'), ('from behind', back, 'dark'), ('by day', front, 'day')):
            jobs.append((label, dict(lines=what(world), camera=cam, world=world, size=size, **one)))
        jobs.append(('10 blocks away', dict(lines=what('dark'), camera=around(25, 10, 1.7, (0, 1.6, -.5), 40), world='dark', size=size, **one)))
    before, own = {-1: WEAVER, WEAVER: GATHERER}, Camera((0, 1.62 + .7, -4), None, 70, yaw=0, pitch=10)
    jobs += [('the weaver gives way to the gatherer', dict(lines=[three(GATHERER, 'dark', since=7, before=WEAVER, done=0, of=9)], camera=front, size=size, **one)),
             ('... half a second later', dict(lines=[three(GATHERER, 'dark', since=17, before=WEAVER, done=0, of=9)], camera=front, size=size, **one)),
             ('the bearer runs', dict(lines=[three(JUDGE, 'dark', done=2, of=3, speed=.28)], camera=side, size=size, bodies=[dict(right_arm=35, left_arm=-35)])),
             ('fifth round, a judgement done', dict(lines=[three(JUDGE, 'dark', round_=5, done=3, of=3, pulse=1)], camera=front, size=size, **one)),
             ("the bearer's own camera behind them", dict(lines=[three(GATHERER, 'dark', done=6, of=9, own=1)], camera=own, size=size, **one))]
    panel(jobs, 5, Path(out) / 'fate-spindle-women.png')


PICTURES = dict(women=women)

if __name__ == '__main__':
    CLASSES = sys.argv[1]
    wanted = sys.argv[3:] or list(PICTURES)
    Path(sys.argv[2]).mkdir(parents=True, exist_ok=True)
    for name in wanted:
        PICTURES[name](sys.argv[2])
