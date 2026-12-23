"""Looks at ModelFx models without the game, with their whole textures, frames, keys and a player to wear them.

    python3 tools/model_gen/blade_of_fate/look.py out.png blade_of_fate/violin blade_of_fate/strands_3 ...      a sheet, each from two sides
    python3 tools/model_gen/blade_of_fate/look.py --columns 6 out.png ...

From Python: scene([Item(...), ...], eye, target, size, fov) draws Items placed as ModelFx places them (the same matrices as
particles/fx/ModelFxRenderer), so a pose can be tried here before it goes into EternalEdictFx.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../../src/main/resources/assets/circle_of_inevitability')
_models, _textures = {}, {}


def rot(axis, deg):
    a, i, m = math.radians(deg), 'xyz'.index(axis), np.eye(4)
    j, k = (i + 1) % 3, (i + 2) % 3
    m[j, j], m[j, k], m[k, j], m[k, k] = math.cos(a), -math.sin(a), math.sin(a), math.cos(a)
    return m


def move(x, y, z):
    m = np.eye(4)
    m[:3, 3] = x, y, z
    return m


def texture(ref):
    if ref not in _textures:
        img = Image.open(os.path.join(ASSETS, 'textures', ref.split(':')[1] + '.png')).convert('RGBA')
        _textures[ref] = np.asarray(img).astype(np.float32) / 255
    return _textures[ref]


def corners(f, t, face):
    (x0, y0, z0), (x1, y1, z1) = f, t
    return {'north': [(x1, y1, z0), (x0, y1, z0), (x1, y0, z0)], 'south': [(x0, y1, z1), (x1, y1, z1), (x0, y0, z1)],
            'east': [(x1, y1, z1), (x1, y1, z0), (x1, y0, z1)], 'west': [(x0, y1, z0), (x0, y1, z1), (x0, y0, z0)],
            'up': [(x0, y1, z0), (x1, y1, z0), (x0, y1, z1)], 'down': [(x0, y0, z1), (x1, y0, z1), (x0, y0, z0)]}[face]


def quads(name):
    """[(top left, top right, bottom left) in blocks, uv, texture, side]"""
    if name not in _models:
        with open(os.path.join(ASSETS, 'models/model_fx', name + '.json')) as f:
            model = json.load(f)
        out = []
        for e in model['elements']:
            r, o = np.eye(4), np.zeros(3)
            if 'rotation' in e:
                q = e['rotation']
                r = rot(q['axis'], q['angle']) if 'axis' in q else rot('z', q['z']) @ rot('y', q['y']) @ rot('x', q['x'])
                o = np.array(q['origin'], float)
            for face, d in e['faces'].items():
                c = np.array([r[:3, :3] @ (np.array(p, float) - o) + o for p in corners(e['from'], e['to'], face)]) / 16
                c = 0.5 + (c - 0.5) * model.get('enlarge', 1)
                out.append((c, np.array(d['uv'], float) / 16, model['textures'][d['texture'][1:]], face))
        _models[name] = out
    return _models[name]


class Item:
    """One ModelFx: its options, where it stands, and the pose it is in (the values a key names)."""

    def __init__(self, name, at=(0, 0, 0), yaw=0, pitch=0, roll=0, scale=1.0, pivot=(8, 0, 8), color=0xFFFFFFFF, lit=True, frame=None, turn=0,
                 head=None, pose=None):
        self.name, self.color, self.lit, self.frame = name, color, lit, frame
        p = dict(right=0, up=0, forward=0, yaw=0, pitch=0, roll=0, spin=0, scale=1, alpha=1)
        p.update(pose or {})
        s = (scale,) * 3 if not isinstance(scale, tuple) else scale
        m = move(*at)
        if head is None:
            m = m @ rot('y', 180 - yaw - turn)
        else:                                                       # head = (above the neck, looks down by)
            m = m @ rot('y', 180 - turn) @ move(0, -head[0], 0) @ rot('x', -head[1]) @ move(0, head[0], 0) @ rot('y', -yaw)
        m = m @ rot('x', -pitch) @ rot('z', -roll) @ move(p['right'], p['up'], -p['forward']) @ rot('y', -p['yaw']) @ rot('x', -p['pitch'])
        m = m @ rot('z', -p['roll']) @ rot('y', -p['spin']) @ np.diag([s[0] * p['scale'], s[1] * p['scale'], s[2] * p['scale'], 1])
        self.m, self.alpha = m @ move(*(-v / 16 for v in pivot)), p['alpha']

    def faces(self):
        if self.frame is None:
            made = quads(self.name)
        else:
            lo = min(int(self.frame), self.frame.__ceil__())
            t = self.frame - lo
            made = quads(f'{self.name}_{lo}')
            if t > 0:
                made = [(a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2], a[3]) for a, b in zip(made, quads(f'{self.name}_{lo + 1}'))]
        tint = np.array([(self.color >> s & 255) / 255 for s in (16, 8, 0, 24)], np.float32)
        tint[3] *= self.alpha
        for c, uv, tex, side in made:
            yield (self.m[:3, :3] @ c.T).T + self.m[:3, 3], uv, texture(tex), tint, self.lit


class Body:
    """A plain player to hang things on: at = the feet, facing yaw."""

    def __init__(self, at=(0, 0, 0), yaw=0, look=None, color=(.42, .45, .52)):
        self.at, self.yaw, self.look, self.color = at, yaw, yaw if look is None else look, color

    def faces(self):
        k = .9375 / 16
        tex = np.ones((1, 1, 4), np.float32)
        for a, b, y, c in (((-4, 24, -4), (4, 32, 4), self.look, (.8, .66, .55)), ((-4, 12, -2), (4, 24, 2), self.yaw, self.color),
                           ((-8, 12, -2), (-4, 24, 2), self.yaw, self.color), ((4, 12, -2), (8, 24, 2), self.yaw, self.color),
                           ((-4, 0, -2), (4, 12, 2), self.yaw, (.25, .27, .33))):
            m = move(*self.at) @ rot('y', 180 - y)
            for side in ('north', 'south', 'east', 'west', 'up', 'down'):
                p = np.array(corners([v * k for v in a], [v * k for v in b], side), float)
                yield (m[:3, :3] @ p.T).T + m[:3, 3], np.array([0, 0, 1, 1.]), tex, np.array([*c, 1], np.float32), False


def scene(items, eye, target, size=(480, 360), fov=50, back=(52, 57, 66), ortho=None, ground=False):
    """A picture from 'eye' toward 'target' (blocks). ortho = how many blocks high, for a picture without depth."""
    w, h = size
    eye, target = np.array(eye, float), np.array(target, float)
    f = (target - eye) / np.linalg.norm(target - eye)
    up = np.array([0, 1, 0.]) if abs(f[1]) < .999 else np.array([0, 0, -1.])
    r = np.cross(f, up)
    r /= np.linalg.norm(r)
    u = np.cross(r, f)
    ys, xs = np.mgrid[0:h, 0:w]
    sx, sy = (xs + .5 - w / 2) / (h / 2), -(ys + .5 - h / 2) / (h / 2)
    if ortho:
        dirs, origin = np.broadcast_to(f, (h, w, 3)), eye + (sx[..., None] * r + sy[..., None] * u) * ortho / 2
    else:
        wide = math.tan(math.radians(fov / 2))
        dirs, origin = f + (sx[..., None] * r + sy[..., None] * u) * wide, np.broadcast_to(eye, (h, w, 3))
    out, depth = np.empty((h, w, 3), np.float32), np.full((h, w), 1e9)
    out[:] = np.array(back) / 255
    if ground:
        with np.errstate(all='ignore'):
            t = -origin[..., 1] / dirs[..., 1]
        hit = origin + dirs * t[..., None]
        ok = (t > 0) & np.isfinite(t)
        check = (np.floor(hit[..., 0]) + np.floor(hit[..., 2])) % 2
        out[ok] = (np.array([.29, .33, .27]) + check[..., None] * .02)[ok]
        depth[ok] = t[ok]
    todo = []
    sun, moon = (np.array(v) / np.linalg.norm(v) for v in ([.2, 1, -.7], [-.2, 1, .7]))
    for item in items:
        for c, uv, tex, tint, lit in item.faces():
            mid = (c[1] + c[2]) / 2
            todo.append((-np.linalg.norm(mid - eye) if not ortho else -(mid - eye) @ f, c, uv, tex, tint, lit))
    todo.sort(key=lambda x: x[0])
    for _, (p0, p1, p2), uv, tex, tint, lit in todo:
        a, b = p1 - p0, p2 - p0
        n = np.cross(b, a)
        area = n @ n
        if area < 1e-14:
            continue
        box = [p0, p1, p2, p1 + b]
        if ortho:
            pts = [((q - eye) @ r / (ortho / 2), (q - eye) @ u / (ortho / 2)) for q in box]
        else:
            zs = [(q - eye) @ f for q in box]
            if max(zs) < .05:
                continue
            pts = [((q - eye) @ r / max(z, .05) / wide, (q - eye) @ u / max(z, .05) / wide) for q, z in zip(box, zs)] if min(zs) > .05 else [(-9, -9), (9, 9)]
        px = [int(np.clip(x * h / 2 + w / 2, 0, w)) for x, _ in pts]
        py = [int(np.clip(h / 2 - y * h / 2, 0, h)) for _, y in pts]
        x0, x1, y0, y1 = max(0, min(px) - 1), min(w, max(px) + 2), max(0, min(py) - 1), min(h, max(py) + 2)
        if x0 >= x1 or y0 >= y1:
            continue
        d, o = dirs[y0:y1, x0:x1], origin[y0:y1, x0:x1]
        nd = d @ n
        with np.errstate(all='ignore'):
            far = ((p0 - o) @ n) / nd
        hit = o + d * far[..., None] - p0
        aa, bb, ab = a @ a, b @ b, a @ b
        det = aa * bb - ab * ab
        ha, hb = hit @ a, hit @ b
        s, v = (ha * bb - hb * ab) / det, (hb * aa - ha * ab) / det
        ok = (nd < 0) & (far > .05) & (far < depth[y0:y1, x0:x1]) & (s >= 0) & (s < 1) & (v >= 0) & (v < 1)
        if not ok.any():
            continue
        th, tw = tex.shape[:2]
        tu = np.clip(((uv[0] + (uv[2] - uv[0]) * s[ok]) * tw).astype(int), 0, tw - 1)
        tv = np.clip(((uv[1] + (uv[3] - uv[1]) * v[ok]) * th).astype(int), 0, th - 1)
        col = tex[tv, tu] * tint
        n = n / math.sqrt(area)                                     # the game's two lamps
        shade = 1.0 if lit else min(1, .4 + .6 * (max(0, n @ sun) + max(0, n @ moon)))
        alpha = col[:, 3:]
        part = out[y0:y1, x0:x1]
        part[ok] = part[ok] * (1 - alpha) + col[:, :3] * shade * alpha
        dep = depth[y0:y1, x0:x1]
        solid = np.zeros_like(ok)
        solid[ok] = alpha[:, 0] > .1
        dep[solid] = far[solid]
    return Image.fromarray((np.clip(out, 0, 1) * 255).astype('uint8'))


def sheet(names, columns=5, cell=300, views=((-28, 18),), lit=False):
    """names: model names, or 'name:label'. Each fitted into its cell."""
    names = [n for n in names]
    rows = math.ceil(len(names) * len(views) / columns)
    out = Image.new('RGB', (columns * cell, rows * (cell + 14)), (30, 30, 34))
    d = ImageDraw.Draw(out)
    i = 0
    for name in names:
        pts = np.concatenate([np.concatenate([c, [c[1] + c[2] - c[0]]]) for c, _, _, _ in quads(name)])
        lo, hi = pts.min(0), pts.max(0)
        mid, big = (lo + hi) / 2, float(np.linalg.norm(hi - lo))
        for yaw, pitch in views:
            a, b = math.radians(yaw), math.radians(pitch)
            eye = mid + np.array([math.sin(a) * math.cos(b), math.sin(b), -math.cos(a) * math.cos(b)]) * 6
            # placed as it is in its file: front = north
            pic = scene([Raw(name, lit)], eye, mid, (cell, cell), ortho=max(big * .86, (hi - lo)[1] * 1.1))
            x, y = i % columns * cell, i // columns * (cell + 14)
            out.paste(pic, (x, y + 14))
            d.text((x + 4, y + 1), name.split('/')[-1], fill=(220, 220, 225))
            i += 1
    return out


class Raw(Item):
    def __init__(self, name, lit=False):
        self.name, self.color, self.lit, self.frame, self.m, self.alpha = name, 0xFFFFFFFF, lit, None, np.eye(4), 1


if __name__ == '__main__':
    args, columns = sys.argv[1:], 5
    if args[0] == '--columns':
        columns, args = int(args[1]), args[2:]
    sheet(args[1:], columns, views=((-30, 18), (150, 18))).save(args[0])
