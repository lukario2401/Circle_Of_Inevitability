"""Draws what stage.py saw (the snapshots of Stage.java): models, lines, particles, bodies, and for the bearer's own sight the pictures on the
screen. Models stand as particles/fx/ModelFxRenderer places them, lines as SlashFxParticle draws them. Used by stage.py.
"""
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '../model_gen/blade_of_fate'))
import look  # noqa: E402
from look import Body, move, rot  # noqa: E402

# the player stands at 0, 0 and looks to +z; the nearest zombie at .6, 5
CAMERAS = {
    'own': dict(eye=(0, 1.62, 0), target=(0, 1.62, 5), first=True, fov=70),
    'front': dict(eye=(3.2, 2.2, 6.0), target=(0, 1.3, 0)),
    'back': dict(eye=(1.8, 2.6, -4.5), target=(0, 1.5, 3)),
    'side': dict(eye=(9, 3, 3.5), target=(0, 1.4, 2.8)),
    'high': dict(eye=(8, 9, -8), target=(0, 1, 3)),
    'foe': dict(eye=(3.4, 2.3, 1.2), target=(.6, 1.3, 5)),
    'foe_far': dict(eye=(6.5, 4, -1.5), target=(.6, 1.6, 4.5)),
}
_pictures = {}


def particle(name):
    if name not in _pictures:
        im = Image.open(os.path.join(look.ASSETS, 'textures/particle', name.split(':')[1] + '.png')).convert('RGBA')
        if im.height > im.width and 'slash' not in name:                                           # one picture of a film
            im = im.crop((0, 0, im.width, im.width))
        _pictures[name] = np.asarray(im).astype(np.float32) / 255
    return _pictures[name]


def rgba(color):
    return np.array([(color >> s & 255) / 255 for s in (16, 8, 0, 24)], np.float32)


# Everything becomes faces: three corners, uv, texture, tint, whether light does nothing to it, whether it adds light

def model(m):
    p, yaw = m['pose'], m['yaw']
    at = move(*m['at'])
    if m['head']:
        at = at @ rot('y', 180 - m['turn']) @ rot('x', -m['nod']) @ rot('y', -yaw)
    else:
        at = at @ rot('y', 180 - yaw - (m['turn'] if m['turns'] else 0))
    at = at @ rot('x', -m['pitch']) @ rot('z', -m['roll']) @ move(p['right'], p['up'], -p['forward'])
    at = at @ rot('y', -p['yaw']) @ rot('x', -p['pitch']) @ rot('z', -p['roll']) @ rot('y', -(p['spin'] + m['spin']))
    k = p['scale'] if abs(p['scale']) >= .001 else .001
    at = at @ np.diag([*(s * k for s in m['scale']), 1]) @ move(*(-v / 16 for v in m['pivot']))
    name, frame = m['name'].split('model_fx/')[1], m['frame']
    if m['frames'] > 1:
        frame = min(max(frame, 0), m['frames'] - 1)
        if not m['smooth']:
            frame = round(frame)
        low = int(math.floor(frame))
        quads, part = look.quads(f'{name}_{low}'), frame - low
        if part > 1e-3:
            then = look.quads(f'{name}_{low + 1}')
            if len(then) == len(quads):
                quads = [(a[0] + (b[0] - a[0]) * part, a[1] + (b[1] - a[1]) * part, a[2], a[3]) for a, b in zip(quads, then)]
    else:
        quads = look.quads(name)
    tint = rgba(m['color'])
    shown = m['alpha'] * p['alpha']
    tint[3] *= shown
    if tint[3] >= .02:
        for corners, uv, texture, _ in quads:
            yield (at[:3, :3] @ corners.T).T + at[:3, 3], uv, look.texture(texture), tint, m['lit'], False
    aura = rgba(m.get('aura', 0))
    if aura[3] * shown > .004:                                                                     # ModelFxRenderer.drawAuras: each face grown and pushed out, light on light
        white, layers = np.ones((1, 1, 4), np.float32), m['aura_layers']
        for layer in range(1, layers + 1):
            strong = aura[3] * shown * (1 - (layer - 1) / layers) * .9 / layers
            grow = m['aura_size'] * layer / layers
            for corners, *_ in quads:
                c = (at[:3, :3] @ corners.T).T + at[:3, 3]
                a, b = c[1] - c[0], c[2] - c[0]
                la, lb = np.linalg.norm(a), np.linalg.norm(b)
                if la < 1e-6 or lb < 1e-6:
                    continue
                a, b = a / la * grow, b / lb * grow
                out = np.cross(b, a)
                out = out / max(1e-9, np.linalg.norm(out)) * grow
                yield np.array([c[0] - a - b, c[1] + a - b, c[2] - a + b]) + out, np.array([0, 0, 1, 1.]), white, np.array([*aura[:3], strong], np.float32), True, True


def slash(s, eye):
    """SlashParticle.render in pieces: its colours along the way, its streaks beside it (their chance is another), from one end or from the middle."""
    t, life = s['t'], s['life']
    sweep = min(s['sweep'], life * .5)
    clamp = lambda v: min(1., max(0., v))
    if s['center']:
        head, tail = .5 + .5 * clamp(t / sweep), .5 - .5 * clamp(t / sweep)
    else:
        head, tail = clamp(t / sweep), clamp((t - (life - sweep)) / sweep)
    x = clamp((t / life - .45) / .55)
    fade = 1 - x * x * (3 - 2 * x)
    if head - tail < .002 or fade < .01:
        return
    f, r, u, at = (np.array(s[k]) for k in ('f', 'r', 'u', 'at'))
    spin = math.radians(s['spin'] * t)
    along, across_line = r * math.cos(spin) + u * math.sin(spin), u * math.cos(spin) - r * math.sin(spin)

    def path(q):
        if s['line']:
            return at + along * (q * 2 - 1) * s['radius']
        a = math.radians(-s['arc'] / 2 + q * s['arc']) + spin
        return at + (r * math.sin(a) + f * math.cos(a)) * (s['radius'] + (s['end'] - s['radius']) * q)

    def thick(q):
        if s['taper'] == 'CRESCENT':
            return math.sin(math.pi * q) ** .8 if 0 < q < 1 else 0
        if s['taper'] == 'COMET':
            return (q / .85) ** 1.3 if q < .85 else 1 - (q - .85) / .15
        return min(1, min(q, 1 - q) / .06)

    tails, middles, heads, core = (rgba(s[k]) for k in ('tail', 'color', 'head', 'core'))

    def color_at(q):
        k = clamp((q - .25) / .25) if q < .5 else clamp((q - .6) / .3)
        return tails * (1 - k) + middles * k if q < .5 else middles * (1 - k) + heads * k

    n = 10 if s['line'] else max(8, min(60, int(abs(s['arc']) / 8)))
    dice = np.random.RandomState(5)
    for layer in range(s['layers']):
        offset, start, long, wide, strong = 0, 0, 1, 1, 1
        if layer:
            offset = (-1 if layer % 2 else 1) * ((layer + 1) // 2) * s['spread'] * (.75 + dice.rand() * .5)
            long = .55 + dice.rand() * .35
            start = dice.rand() * (1 - long)
            wide, strong = .4 + dice.rand() * .35, .5 + dice.rand() * .4
        for fixed, k in ((None, 1), (core, .3)):
            if fixed is not None and fixed[3] <= 0:
                continue
            for i in range(n):
                a, b = max(tail, start, i / n), min(head, start + long, (i + 1) / n)
                if b - a < 1e-4:
                    continue
                tint = (color_at((a + b) / 2) if fixed is None else fixed).copy()
                tint[3] *= fade * strong
                if tint[3] < .004:
                    continue
                p, q = path(a), path(b)
                middle = (p + q) / 2
                across = np.cross(q - p, middle - eye)
                plane = across_line if s['line'] else middle - at
                if s['flat']:
                    across = plane
                size = np.linalg.norm(across)
                across = across_line if size < 1e-9 else across / size * (-1 if across @ plane < 0 else 1)
                p, q = p + across * offset, q + across * offset
                w = max(.006, s['width'] * wide * k * thick(((a + b) / 2 - start) / long)) / 2
                p0, p1, p2 = p + across * w, q + across * w, p - across * w
                if np.cross(p2 - p0, p1 - p0) @ (middle - eye) > 0:                                    # seen from both sides
                    p0, p1, p2 = q + across * w, p + across * w, q - across * w
                yield np.array([p0, p1, p2]), np.array([.02 + a * .96, .03, .02 + b * .96, .97]), particle(s['tex']), tint, True, s['add']


def bit(b, right, up):
    c0, c1 = rgba(b['c0']), rgba(b['c1'])
    a = math.radians(b['rot'])
    r, u = right * math.cos(a) + up * math.sin(a), up * math.cos(a) - right * math.sin(a)
    at, size = np.array(b['at']), b['size']
    yield np.array([at - r * size + u * size, at + r * size + u * size, at - r * size - u * size]), np.array([0, 0, 1, 1.]), particle(b['tex']), c0 + (c1 - c0) * b['t'], True, False


class Someone(Body):
    def __init__(self, b):
        self.at, self.yaw, self.look = b['at'], b['yaw'], b['yaw']
        self.color, self.skin = ((.42, .45, .52), (.8, .66, .55)) if b['player'] else ((.3, .42, .32), (.42, .55, .36))

    def faces(self):
        for f in Body.faces(self):
            color = f[3]
            if abs(color[0] - .8) < .01 and abs(color[1] - .66) < .01:
                color = np.array([*self.skin, 1], np.float32)
            yield f[0], f[1], f[2], color, f[4], False


def scene(shot, eye, target, size=(480, 360), fov=55, first=False, night=False, player=None):
    """One picture of what there was to see. first: through the bearer's own eyes (what only they see, not what they do not, the screen's pictures).
    player: faces to draw in place of the plain player (one in the middle of a swing: tools/model_gen/spirit_forge_moves/scenes.py)."""
    w, h = size
    eye, target = np.array(eye, float), np.array(target, float)
    f = (target - eye) / np.linalg.norm(target - eye)
    r = np.cross(f, [0, 1, 0.] if abs(f[1]) < .999 else [0, 0, -1.])
    r /= np.linalg.norm(r)
    u = np.cross(r, f)
    ys, xs = np.mgrid[0:h, 0:w]
    wide = math.tan(math.radians(fov / 2))
    dirs = f + (((xs + .5 - w / 2) / (h / 2))[..., None] * r - ((ys + .5 - h / 2) / (h / 2))[..., None] * u) * wide
    dim = .42 if night else 1
    out, depth = np.empty((h, w, 3), np.float32), np.full((h, w), 1e9)
    out[:] = (.06, .07, .13) if night else (.47, .55, .67)
    with np.errstate(all='ignore'):
        t = -eye[1] / dirs[..., 1]
    ok = (t > 0) & np.isfinite(t) & (t < 70)                                                       # flat ground, in blocks
    hit = eye + dirs * np.where(ok, t, 0)[..., None]
    check = (np.floor(hit[..., 0]) + np.floor(hit[..., 2])) % 2
    out[ok] = ((np.array([.27, .32, .25]) + check[..., None] * .02) * dim)[ok]
    depth[ok] = t[ok]

    faces = []

    def push(some, dark):
        for face in some:
            c = face[0]
            faces.append((-np.linalg.norm((c[1] + c[2]) / 2 - eye), face, dark))
    for b in shot['bodies']:
        if not (b['player'] and first):
            push(player if b['player'] and player is not None else Someone(b).faces(), True)
    for m in shot['models']:
        if not (m['wearer'] == 2 and not first or m['wearer'] == 1 and first and m['on'] == shot['me']):
            push(model(m), not m['glow'])
    for s in shot['slashes']:
        push(slash(s, eye), False)
    for b in shot['bits']:
        push(bit(b, r, u), False)
    faces.sort(key=lambda x: x[0])
    sun, moon = (np.array(v) / np.linalg.norm(v) for v in ([.2, 1, -.7], [-.2, 1, .7]))
    for _, ((p0, p1, p2), uv, texture, tint, lit, add), dark in faces:
        a, b = p1 - p0, p2 - p0
        n = np.cross(b, a)
        if n @ n < 1e-14:
            continue
        box = [p0, p1, p2, p1 + b]
        zs = [(q - eye) @ f for q in box]
        if max(zs) < .05:
            continue
        points = [((q - eye) @ r / z / wide, (q - eye) @ u / z / wide) for q, z in zip(box, zs)] if min(zs) > .05 else [(-9, -9), (9, 9)]
        px, py = [x * h / 2 + w / 2 for x, _ in points], [h / 2 - y * h / 2 for _, y in points]
        x0, x1 = int(np.clip(min(px) - 1, 0, w)), int(np.clip(max(px) + 2, 0, w))
        y0, y1 = int(np.clip(min(py) - 1, 0, h)), int(np.clip(max(py) + 2, 0, h))
        if x0 >= x1 or y0 >= y1:
            continue
        d = dirs[y0:y1, x0:x1]
        nd = d @ n
        aa, bb, ab = a @ a, b @ b, a @ b
        det = aa * bb - ab * ab
        if det <= 0:
            continue
        with np.errstate(all='ignore'):
            far = ((p0 - eye) @ n) / nd
            on = eye + d * far[..., None] - p0
            ha, hb = on @ a, on @ b
            s, v = (ha * bb - hb * ab) / det, (hb * aa - ha * ab) / det
            ok = (nd < 0) & (far > .05) & (far < depth[y0:y1, x0:x1]) & (s >= 0) & (s < 1) & (v >= 0) & (v < 1)
        if not ok.any():
            continue
        th, tw = texture.shape[:2]
        tu = np.clip(((uv[0] + (uv[2] - uv[0]) * s[ok]) * tw).astype(int), 0, tw - 1)
        tv = np.clip(((uv[1] + (uv[3] - uv[1]) * v[ok]) * th).astype(int), 0, th - 1)
        color = texture[tv, tu] * tint
        n = n / math.sqrt(n @ n)
        shade = 1. if lit else min(1, .4 + .6 * (max(0, n @ sun) + max(0, n @ moon)))
        if dark:
            shade *= dim
        alpha, part = color[:, 3:], out[y0:y1, x0:x1]
        part[ok] = part[ok] + color[:, :3] * alpha if add else part[ok] * (1 - alpha) + color[:, :3] * shade * alpha
        solid = np.zeros_like(ok)
        solid[ok] = (alpha[:, 0] > .5) & (not add)
        depth[y0:y1, x0:x1][solid] = far[solid]
    im = Image.fromarray((np.clip(out, 0, 1) * 255).astype('uint8'))
    if first:
        for one in shot['screens']:
            since, rest = one.split(':', 1)
            picture, ticks = rest.split('=', 1)[1].rsplit(':', 1)
            age = shot['now'] - int(since)
            if picture == 'null' or age >= int(ticks):
                continue
            over = Image.open(os.path.join(look.ASSETS, 'textures/gui', picture + '.png')).convert('RGBA').resize(size, Image.NEAREST)
            over.putalpha(over.getchannel('A').point(lambda v, k=min(1, (age + 1) / 5): int(v * k)))
            im = im.convert('RGBA')
            im.alpha_composite(over)
            im = im.convert('RGB')
    return im


def sheet(pictures, names, columns):
    w, h = pictures[0].size
    out = Image.new('RGB', (columns * w, math.ceil(len(pictures) / columns) * (h + 16)), (30, 30, 34))
    pen = ImageDraw.Draw(out)
    for i, (im, name) in enumerate(zip(pictures, names)):
        x, y = i % columns * w, i // columns * (h + 16)
        out.paste(im, (x, y + 16))
        pen.text((x + 5, y + 3), name, fill=(230, 230, 235))
    return out
