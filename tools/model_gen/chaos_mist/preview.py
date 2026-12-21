"""Draws a preview sheet of the Mist Sphere (client/chaos_mist/SphereShape) without the game.

It runs SphereDump.java (compiled with javac, see its header) for several moments and Gray levels, then draws every
face with its texture (textures/item/chaos_mist_model.png), lit faces shaded from the upper left and glow faces full
bright, translucent faces blended back to front, as the game's translucent render type does.

  python3 tools/model_gen/chaos_mist/preview.py /tmp/sphere-dump out.png

Rows: an empty Gray bar, half full, full, and the Vortex woven (fog racing); columns: the same sphere a little later
each time, so the fog can be seen drifting.
"""
import json
import subprocess
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[3]
TEXTURE = ROOT / 'src/main/resources/assets/circle_of_inevitability/textures/item/chaos_mist_model.png'

TILE = 300
SCALE = 50.0          # image pixels per model pixel
YAW, PITCH = 20.0, -18.0
LIGHT = np.array([-0.5, -0.7, -0.5])
LIGHT = LIGHT / np.linalg.norm(LIGHT)
GLOW = {0.0: (236, 240, 250, 150), 0.5: (240, 243, 252, 190), 1.0: (246, 248, 255, 235)}


def dump(classes, age, gray, swirl, radius=2.4):
    out = subprocess.run(['java', '-cp', classes, 'SphereDump', str(age), str(gray), str(swirl), str(radius)],
                         capture_output=True, text=True, check=True).stdout
    return json.loads(out)


def turn():
    y, p = np.radians(YAW), np.radians(PITCH)
    ry = np.array([[np.cos(y), 0, np.sin(y)], [0, 1, 0], [-np.sin(y), 0, np.cos(y)]])
    rx = np.array([[1, 0, 0], [0, np.cos(p), -np.sin(p)], [0, np.sin(p), np.cos(p)]])
    return rx @ ry


def draw(img, faces, tex, glow_rgba=None):
    """Faces as [[x,y,z,u,v,nx,ny,nz]*4]; img is an HxWx4 float array (premultiplied not needed: straight alpha)."""
    m = turn()
    h, w = img.shape[:2]
    th, tw = tex.shape[:2]
    prepared = []
    for f in faces:
        q = np.array(f, dtype=float)
        p = q[:, :3] @ m.T
        n = q[0, 5:8] @ m.T
        if n[2] > 0.02:                      # faces looking away (the camera looks along +z) are culled
            continue
        prepared.append((p[:, 2].mean(), p, q[:, 3:5], n))
    prepared.sort(key=lambda t: -t[0])       # far first
    for _, p, uv, n in prepared:
        sx = p[:, 0] * SCALE + w / 2
        sy = p[:, 1] * SCALE + h / 2
        if glow_rgba is None:
            shade = 0.5 + 0.5 * max(0.0, float(-(n @ LIGHT)))
            tint = np.array([shade, shade, shade, 1.0])
        else:
            tint = np.array(glow_rgba) / 255.0
        for tri in ((0, 1, 2), (0, 2, 3)):
            xs, ys = sx[list(tri)], sy[list(tri)]
            x0, x1 = int(max(0, np.floor(xs.min()))), int(min(w - 1, np.ceil(xs.max())))
            y0, y1 = int(max(0, np.floor(ys.min()))), int(min(h - 1, np.ceil(ys.max())))
            if x0 > x1 or y0 > y1:
                continue
            gx, gy = np.meshgrid(np.arange(x0, x1 + 1) + 0.5, np.arange(y0, y1 + 1) + 0.5)
            (ax, bx, cx), (ay, by, cy) = xs, ys
            den = (by - cy) * (ax - cx) + (cx - bx) * (ay - cy)
            if abs(den) < 1e-9:
                continue
            l1 = ((by - cy) * (gx - cx) + (cx - bx) * (gy - cy)) / den
            l2 = ((cy - ay) * (gx - cx) + (ax - cx) * (gy - cy)) / den
            l3 = 1 - l1 - l2
            inside = (l1 >= -1e-6) & (l2 >= -1e-6) & (l3 >= -1e-6)
            if not inside.any():
                continue
            u = l1 * uv[tri[0], 0] + l2 * uv[tri[1], 0] + l3 * uv[tri[2], 0]
            v = l1 * uv[tri[0], 1] + l2 * uv[tri[1], 1] + l3 * uv[tri[2], 1]
            tu = np.clip((u * tw).astype(int), 0, tw - 1)
            tv = np.clip((v * th).astype(int), 0, th - 1)
            src = tex[tv, tu] * tint
            a = src[..., 3] * inside
            region = img[y0:y1 + 1, x0:x1 + 1]
            region[..., :3] = region[..., :3] * (1 - a[..., None]) + src[..., :3] * a[..., None]
            region[..., 3] = np.maximum(region[..., 3], a)


def background(size, light=False):
    yy = np.linspace(0, 1, size)[:, None]
    if light:
        top, bottom = np.array([0.62, 0.66, 0.72]), np.array([0.42, 0.46, 0.52])
    else:
        top, bottom = np.array([0.16, 0.17, 0.22]), np.array([0.07, 0.07, 0.1])
    rgb = top + (bottom - top) * yy
    img = np.ones((size, size, 4))
    img[..., :3] = np.broadcast_to(rgb[:, None, :], (size, size, 3))
    return img


def tile(classes, tex, age, gray, swirl, light=False):
    data = dump(classes, age, gray, swirl)
    img = background(TILE, light)
    draw(img, data['lit'], tex)
    g = GLOW[min(GLOW, key=lambda k: abs(k - gray))]
    draw(img, data['glow'], tex, g)
    return Image.fromarray((np.clip(img, 0, 1) * 255).astype(np.uint8), 'RGBA')


def main(classes, out):
    tex = np.asarray(Image.open(TEXTURE).convert('RGBA')).astype(float) / 255.0
    rows = [('Gray 0', 0.0, 1.0, False), ('Gray 50', 0.5, 1.0, False), ('Gray 100', 1.0, 1.0, False),
            ('Vortex woven (fog racing)', 1.0, 4.0, False), ('Daylight', 0.5, 1.0, True)]
    ages = [0, 45, 90, 135]
    label_h = 22
    sheet = Image.new('RGBA', (TILE * len(ages), (TILE + label_h) * len(rows) + 30), (14, 14, 18, 255))
    d = ImageDraw.Draw(sheet)
    d.text((8, 8), 'Chaos Mist: the Mist Sphere (client/chaos_mist/SphereShape), the fog drifting over 6 seconds',
           fill=(230, 232, 240, 255))
    for r, (name, gray, swirl, light) in enumerate(rows):
        y = 30 + r * (TILE + label_h)
        d.text((8, y + 4), name, fill=(200, 204, 214, 255))
        for c, age in enumerate(ages):
            sheet.paste(tile(classes, tex, age, gray, swirl, light), (c * TILE, y + label_h))
    sheet.save(out)
    print('wrote', out)


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
