"""Draws the Door's models with their real textures, without launching Minecraft.

    python tools/model_gen/door/preview.py [out.png] [--size 320]

One sheet, a row per model: the sealed key, the unsealed key (each front, three-quarter, side and the inventory view)
and the Leggings of the Threshold worn on a grey figure (front, three-quarter, side, back). Item models follow the
block-model rules (element from/to, per-face uv, one rotation about an origin, faces culled by nothing); the worn
leggings follow ModelPart's box UVs as WornJsonModel builds them. Lighting is Minecraft's flat face shading; elements
with light_emission (or regions that glow) are drawn unshaded. Good enough to judge shapes and colours quickly.
"""
import json
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[3]
ASSETS = ROOT / 'src/main/resources/assets/circle_of_inevitability'
NS = 'circle_of_inevitability:'
BG = np.array([34, 38, 48])

# Minecraft's face shading
SHADE = {'up': 1.0, 'down': .5, 'north': .8, 'south': .8, 'east': .6, 'west': .6}


def load_tex(ident):
    ns, path = ident.split(':') if ':' in ident else ('minecraft', ident)
    img = Image.open(ASSETS / f'textures/{path}.png').convert('RGBA')
    w, h = img.size
    if h > w:                                     # an animated texture: its first frame
        img = img.crop((0, 0, w, w))
    return np.array(img).astype(float)


def rot_axis(axis, deg):
    a = math.radians(deg)
    c, s = math.cos(a), math.sin(a)
    if axis == 'x':
        return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
    if axis == 'y':
        return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


def item_quads(model):
    """(4 vertices in model pixels, 4 uvs 0..1, texture key, shade, emissive) for every face of a block model."""
    out = []
    for el in model['elements']:
        (x0, y0, z0), (x1, y1, z1) = el['from'], el['to']
        corners = {
            'north': [(x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)],
            'south': [(x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)],
            'east': [(x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)],
            'west': [(x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)],
            'up': [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)],
            'down': [(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)],
        }
        r = el.get('rotation')
        M, O = np.eye(3), np.zeros(3)
        if r:
            M, O = rot_axis(r['axis'], r['angle']), np.array(r['origin'], float)
        emissive = el.get('light_emission', 0) >= 8 or el.get('shade') is False
        for face, f in el['faces'].items():
            u0, v0, u1, v1 = f['uv']
            uvs = [(u0, v0), (u1, v0), (u1, v1), (u0, v1)]
            for _ in range(f.get('rotation', 0) // 90):
                uvs = uvs[-1:] + uvs[:-1]
            uvs = [(u / 16, v / 16) for u, v in uvs]
            verts = [M @ (np.array(p, float) - O) + O for p in corners[face]]
            out.append((verts, uvs, f['texture'].lstrip('#'), SHADE[face], emissive))
    return out


def worn_quads(worn, glow_regions=()):
    """The worn JSON's cubes on the body (body pixels, y down), as ModelPart builds box UVs."""
    tw, th = worn.get('texture_size', [128, 64])
    shift = {'body': (0, 0, 0), 'right_leg': (-1.9, 12, 0), 'left_leg': (1.9, 12, 0),
             'head': (0, 0, 0), 'right_arm': (-5, 2, 0), 'left_arm': (5, 2, 0)}
    out = []
    for part, cubes in worn['parts'].items():
        dx, dy, dz = shift[part]
        for c in cubes:
            (x0, y0, z0), (w, h, d) = c['origin'], c['size']
            u, v = worn['regions'][c['region']]
            x0, y0, z0 = x0 + dx, y0 + dy, z0 + dz
            x1, y1, z1 = x0 + w, y0 + h, z0 + d
            P = [(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0),
                 (x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)]
            # model space -> world: y up, the figure faces +z (toward the viewer at yaw 0)
            P = [np.array((-x, 24 - y, -z), float) for x, y, z in P]
            W, H, D = w, h, d                              # ModelPart lays box UVs out with the real sizes
            f4, f5, f6, f7, f8, f9 = u, u + D, u + D + W, u + D + W + W, u + D + W + D, u + D + W + D + W
            f10, f11, f12 = v, v + D, v + D + H
            em = c['region'] in glow_regions
            for ids, uv, light in (((5, 4, 0, 1), (f5, f10, f6, f11), 1.0), ((2, 3, 7, 6), (f6, f11, f7, f10), .5),
                                   ((0, 4, 7, 3), (f4, f11, f5, f12), .6), ((1, 0, 3, 2), (f5, f11, f6, f12), .8),
                                   ((5, 1, 2, 6), (f6, f11, f8, f12), .6), ((4, 5, 6, 7), (f8, f11, f9, f12), .8)):
                ua, va, ub, vb = uv
                uvs = [(ub / tw, va / th), (ua / tw, va / th), (ua / tw, vb / th), (ub / tw, vb / th)]
                out.append(([P[i] for i in ids], uvs, 'atlas', light, em))
    return out


def figure_quads():
    """A plain grey player (body pixels) to wear the leggings, as box quads with a flat colour."""
    boxes = [((-4, -8, -4), (8, 8, 8)), ((-4, 0, -2), (8, 12, 4)), ((-8, 0, -2), (4, 12, 4)), ((4, 0, -2), (4, 12, 4)),
             ((-4, 12, -2), (4, 12, 4)), ((0, 12, -2), (4, 12, 4))]
    out = []
    for (x0, y0, z0), (w, h, d) in boxes:
        x1, y1, z1 = x0 + w, y0 + h, z0 + d
        P = [np.array((-x, 24 - y, -z), float) for x, y, z in
             [(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)]]
        for ids, light in (((5, 4, 0, 1), 1.0), ((2, 3, 7, 6), .5), ((0, 4, 7, 3), .6), ((1, 0, 3, 2), .8),
                           ((5, 1, 2, 6), .6), ((4, 5, 6, 7), .8)):
            out.append(([P[i] for i in ids], [(0, 0)] * 4, 'grey', light, False))
    return out


class View:
    def __init__(self, size, yaw, pitch, center, scale):
        self.size, self.center, self.k = size, np.array(center, float), scale
        a, b = math.radians(yaw), math.radians(pitch)
        Ry = np.array([[math.cos(a), 0, math.sin(a)], [0, 1, 0], [-math.sin(a), 0, math.cos(a)]])
        Rx = np.array([[1, 0, 0], [0, math.cos(b), -math.sin(b)], [0, math.sin(b), math.cos(b)]])
        self.R = Rx @ Ry

    def project(self, p):
        q = self.R @ (p - self.center)
        return self.size / 2 + q[0] * self.k, self.size / 2 - q[1] * self.k, -q[2]


def render(quads, textures, view, bg=BG):
    size = view.size
    img = np.zeros((size, size, 3)) + bg
    zbuf = np.full((size, size), np.inf)
    for verts, uvs, tkey, light, emissive in quads:
        pts = [view.project(v) for v in verts]
        tex = textures.get(tkey)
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
            if tex is None:
                col = np.zeros(X.shape + (4,)) + np.array([128, 128, 132, 255])
            else:
                th, tw = tex.shape[:2]
                u = np.clip(w0 * t[0, 0] + w1 * t[1, 0] + w2 * t[2, 0], 0, .99999)
                v = np.clip(w0 * t[0, 1] + w1 * t[1, 1] + w2 * t[2, 1], 0, .99999)
                col = tex[(v * th).astype(int), (u * tw).astype(int)]
            sub = zbuf[ymin:ymax + 1, xmin:xmax + 1]
            ok = inside & (col[..., 3] > 25) & (z < sub)
            shade = 1.0 if emissive else light
            region = img[ymin:ymax + 1, xmin:xmax + 1]
            a = col[..., 3:4] / 255
            rgb = col[..., :3] * shade * a + region * (1 - a)       # translucent pixels blend (cutout in game)
            region[ok] = np.minimum(255, rgb[ok])
            sub[ok] = z[ok]
    return Image.fromarray(img.astype(np.uint8))


def label(img, text):
    ImageDraw.Draw(img).text((6, 4), text, fill=(200, 205, 220))
    return img


def item_row(name, size, title):
    model = json.loads((ASSETS / f'models/item/{name}.json').read_text())
    textures = {k: load_tex(v) for k, v in model['textures'].items() if k != 'particle'}
    quads = item_quads(model)
    pts = np.array([v for q in quads for v in q[0]])
    lo, hi = pts.min(0), pts.max(0)
    center = (lo + hi) / 2
    scale = size * .86 / max(hi - lo)
    views = [render(quads, textures, View(size, yaw, pitch, center, scale)) for yaw, pitch in
             ((0, 0), (35, 15), (90, 0), (180, 0))]
    # the inventory: the gui display transform (translation, then rotation, then scale about the block's middle),
    # seen face on in a 16 x 16 slot
    g = model.get('display', {}).get('gui', {})
    rx, ry, rz = g.get('rotation', [0, 0, 0])
    tr = np.array(g.get('translation', [0, 0, 0]), float)
    sc = np.array(g.get('scale', [1, 1, 1]), float)
    R = rot_axis('x', rx) @ rot_axis('y', ry) @ rot_axis('z', rz)
    mid = np.array([8, 8, 8], float)
    rq = []
    for verts, uvs, t, l, e in quads:
        rq.append(([R @ ((v - mid) * sc) + tr + mid for v in verts], uvs, t, l, e))
    gsize = size // 2
    gui = render(rq, textures, View(gsize, 0, 0, (8, 8, 8), gsize / 16), bg=np.array([139, 139, 139]))
    inv = Image.new('RGB', (size, size), tuple(BG))
    inv.paste(gui, ((size - gsize) // 2, (size - gsize) // 2))
    ImageDraw.Draw(inv).rectangle([(size - gsize) // 2, (size - gsize) // 2, (size + gsize) // 2, (size + gsize) // 2],
                                  outline=(55, 55, 55))
    row = Image.new('RGB', (size * 5, size))
    for i, v in enumerate(views + [inv]):
        row.paste(v, (size * i, 0))
    return label(row, title + '  (front, 3/4, side, back, inventory slot)')


def worn_row(path, tex_path, size, title, glow_regions):
    worn = json.loads((ASSETS / path).read_text())
    textures = {'atlas': load_tex(tex_path)}
    quads = figure_quads() + worn_quads(worn, tuple(glow_regions) + tuple(worn.get('glow_regions', ())))
    views = [render(quads, textures, View(size, yaw, pitch, (0, 8, 0), size / 30)) for yaw, pitch in
             ((0, 5), (35, 12), (90, 5), (180, 5), (-35, 30))]
    row = Image.new('RGB', (size * 5, size))
    for i, v in enumerate(views):
        row.paste(v, (size * i, 0))
    return label(row, title + '  (front, 3/4, side, back, from above)')


def main():
    args = sys.argv[1:]
    out = next((x for x in args if x.endswith('.png')), '/tmp/door_models_preview.png')
    size = int(args[args.index('--size') + 1]) if '--size' in args else 320
    rows = [item_row('door_uniqueness', size, 'The Key With No Door (sealed)'),
            item_row('door_uniqueness_unsealed', size, 'The key, unsealed'),
            worn_row('door_unsealed/leggings.worn.json', NS + 'entity/equipment/humanoid_leggings/door_leggings', size,
                     'Leggings of the Threshold, worn', ('gap', 'keyhole', 'seam', 'mote', 'glow'))]
    leg_item = ASSETS / 'models/item/door_uniqueness_leggings.json'
    if leg_item.exists():
        rows.append(item_row('door_uniqueness_leggings', size, 'Leggings of the Threshold, as an item'))
    sheet = Image.new('RGB', (size * 5, size * len(rows)))
    for i, r in enumerate(rows):
        sheet.paste(r, (0, size * i))
    sheet.save(out)
    print(out)


if __name__ == '__main__':
    main()
