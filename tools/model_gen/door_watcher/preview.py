"""Render the Watcher rig with its real textures, without launching Minecraft.

    python tools/model_gen/door_watcher/preview.py [out.png] [--pose watch|act|closed|blink] [--size 360] [--yaw 0,35,90,180]

Reads door/door_watcher.rig.json and textures/entity/door/watcher(_emissive).png and draws several views, following
Minecraft's ModelPart maths and the living-entity flip (as the Death servant's preview does). POSES holds rough copies
of DoorWatcherModel's poses (radians, added to the rig's own rotations); 'hide' lists bones the pose hides.
"""
import json
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ASSETS = Path(__file__).resolve().parents[3] / 'src/main/resources/assets/circle_of_inevitability'

WATCH = {'leaf_l': (0, 1.0, 0), 'leaf_r': (0, -1.0, 0), 'hide': ('lids',)}
POSES = {
    'watch': WATCH,
    'act': WATCH | {'leaf_l': (0, 1.6, 0), 'leaf_r': (0, -1.6, 0)},
    'closed': {'hide': ('lids',)},
    'blink': WATCH | {'hide': ()},
}


def rot(rx, ry, rz):
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    X = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    Y = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    Z = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return Z @ Y @ X


def faces(rig, pose, sealed=False):
    """Every face as (4 model-space vertices, 4 uvs in layout units)."""
    tw, th = rig['texture_size']
    mats, out = {}, []
    for bone in rig['bones']:
        name = bone['name']
        if name in pose.get('hide', ()):
            continue
        if bone['parent'] and bone['parent'] not in mats:
            continue
        r = [math.radians(v) for v in bone['rotation']]
        extra = pose.get(name, (0, 0, 0)) if name != 'hide' else (0, 0, 0)
        m = np.eye(4)
        m[:3, :3] = rot(r[0] + extra[0], r[1] + extra[1], r[2] + extra[2])
        m[:3, 3] = bone['pivot']
        if bone['parent']:
            m = mats[bone['parent']] @ m
        mats[name] = m
        for c in bone['cubes']:
            (x0, y0, z0), (w, h, d), (u, v) = c['origin'], c['size'], c['uv']
            x1, y1, z1 = x0 + w, y0 + h, z0 + d
            P = [(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0),
                 (x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)]
            P = [(m @ np.array([*p, 1]))[:3] for p in P]
            f4, f5, f6, f7, f8, f9 = u, u + d, u + d + w, u + d + w + w, u + d + w + d, u + d + w + d + w
            f10, f11, f12 = v, v + d, v + d + h
            # (vertex ids, u0, v0, u1, v1, light) exactly as ModelPart.Cube builds its polygons
            for ids, uv, light in (((5, 4, 0, 1), (f5, f10, f6, f11), .5),      # model y- (the top)
                                   ((2, 3, 7, 6), (f6, f11, f7, f10), .5),      # model y+ (the bottom)
                                   ((0, 4, 7, 3), (f4, f11, f5, f12), .6),
                                   ((1, 0, 3, 2), (f5, f11, f6, f12), .8),
                                   ((5, 1, 2, 6), (f6, f11, f8, f12), .6),
                                   ((4, 5, 6, 7), (f8, f11, f9, f12), .8)):
                ua, va, ub, vb = uv
                uvs = [(ub / tw, va / th), (ua / tw, va / th), (ua / tw, vb / th), (ub / tw, vb / th)]
                out.append(([P[i] for i in ids], uvs, light))
    return out


def render(rig, tex, glow, pose, sealed, yaw, size=360, pitch=12):
    img = np.zeros((size, size, 3)) + np.array([30, 34, 40])
    zbuf = np.full((size, size), np.inf)
    th, tw = tex.shape[:2]
    a, b = math.radians(yaw), math.radians(pitch)
    k = size / 58
    for verts, uvs, light in faces(rig, pose, sealed):
        pts = []
        for x, y, z in verts:
            wx, wy, wz = x, -y + 24, -z                       # the living-entity flip: the model faces +z
            rx, rz = wx * math.cos(a) + wz * math.sin(a), -wx * math.sin(a) + wz * math.cos(a)
            ry, rz = wy * math.cos(b) - rz * math.sin(b), wy * math.sin(b) + rz * math.cos(b)
            pts.append((size / 2 + rx * k, size * .97 - ry * k, -rz))
        for tri in ((0, 1, 2), (0, 2, 3)):
            p = np.array([pts[i] for i in tri])
            t = np.array([uvs[i] for i in tri])
            xmin, xmax = max(0, int(p[:, 0].min())), min(size - 1, int(p[:, 0].max()) + 1)
            ymin, ymax = max(0, int(p[:, 1].min())), min(size - 1, int(p[:, 1].max()) + 1)
            if xmin > xmax or ymin > ymax:
                continue
            area = (p[1, 0] - p[0, 0]) * (p[2, 1] - p[0, 1]) - (p[2, 0] - p[0, 0]) * (p[1, 1] - p[0, 1])
            if abs(area) < 1e-9:
                continue
            X, Y = np.meshgrid(np.arange(xmin, xmax + 1) + .5, np.arange(ymin, ymax + 1) + .5)
            w0 = ((p[1, 0] - X) * (p[2, 1] - Y) - (p[2, 0] - X) * (p[1, 1] - Y)) / area
            w1 = ((p[2, 0] - X) * (p[0, 1] - Y) - (p[0, 0] - X) * (p[2, 1] - Y)) / area
            w2 = 1 - w0 - w1
            inside = (w0 >= -1e-6) & (w1 >= -1e-6) & (w2 >= -1e-6)
            if not inside.any():
                continue
            z = w0 * p[0, 2] + w1 * p[1, 2] + w2 * p[2, 2]
            u = np.clip(w0 * t[0, 0] + w1 * t[1, 0] + w2 * t[2, 0], 0, .99999)
            v = np.clip(w0 * t[0, 1] + w1 * t[1, 1] + w2 * t[2, 1], 0, .99999)
            tx, ty = (u * tw).astype(int), (v * th).astype(int)
            col = tex[ty, tx]
            g = glow[ty, tx]
            sub = zbuf[ymin:ymax + 1, xmin:xmax + 1]
            ok = inside & (col[..., 3] > 25) & (z < sub)
            shade = .45 + .55 * light / .8
            rgb = col[..., :3] * shade + g[..., :3] * (g[..., 3:4] / 255)
            region = img[ymin:ymax + 1, xmin:xmax + 1]
            region[ok] = np.minimum(255, rgb[ok])
            sub[ok] = z[ok]
    return Image.fromarray(img.astype(np.uint8))


def main():
    args = sys.argv[1:]
    out = next((x for x in args if x.endswith('.png')), '/tmp/door_watcher_preview.png')
    pose = POSES[args[args.index('--pose') + 1]] if '--pose' in args else WATCH
    rig = json.loads((ASSETS / 'door/door_watcher.rig.json').read_text())
    tex = np.array(Image.open(ASSETS / 'textures/entity/door/watcher.png').convert('RGBA')).astype(float)
    glow = np.array(Image.open(ASSETS / 'textures/entity/door/watcher_emissive.png').convert('RGBA')).astype(float)
    size = int(args[args.index('--size') + 1]) if '--size' in args else 360
    yaws = [float(y) for y in args[args.index('--yaw') + 1].split(',')] if '--yaw' in args else (0, 35, 90, 180)
    views = [render(rig, tex, glow, pose, False, yaw, size) for yaw in yaws]
    sheet = Image.new('RGB', (size * len(views), size))
    for i, v in enumerate(views):
        sheet.paste(v, (size * i, 0))
    sheet.save(out)
    print(out)


if __name__ == '__main__':
    main()
