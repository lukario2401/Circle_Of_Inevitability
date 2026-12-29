"""Looks at the models of a Pathway without the game, placed as the game places them. Each Pathway's look.py is two lines that call main().

    python3 tools/model_gen/door_pathway/look.py out.png doors/ locks/sign_door        those whose name begins so (=name: only that one)
    options: --columns N  --cell N  --views="-28,14 62,10"  --frame N (-1: the last)  --all (every frame)  --lit (no shading)  --set NAME (a set)
             --card "Title"  (a sheet for people: names, what each model is, its frames side by side)
    picture(files, ...)      one picture of models played over each other        gallery(out, title, entries, ...)      the sheet for people
"""
import argparse
import glob
import json
import math
import multiprocessing
import os
import re
import sys

import numpy as np

from pathway_kit import SHELVES, SHOP, borrow, catalogue

look = borrow('look')


def _texture(ref, still=look.texture):
    """Of a picture that moves (a strip with a .mcmeta) the first piece."""
    if ref not in look._textures:
        path = os.path.join(look.ASSETS, 'textures', ref.split(':')[1] + '.png.mcmeta')
        if os.path.exists(path):
            with open(path) as f:
                high = json.load(f)['animation'].get('height')
            if high:
                look._textures[ref] = still(ref)[:high]
    return still(ref)


look.texture = _texture


def root():
    return os.path.join(look.ASSETS, 'models/model_fx', SHOP.folder)


def names(starts, frame=0, every_frame=False):
    """One name for each model: of a model of frames only the asked one (-1: the last)."""
    every = {}
    for path in sorted(glob.glob(os.path.join(root(), '*/*.json'))):
        name = os.path.relpath(path, root())[:-5]
        base = re.sub(r'_(\d+)$', '', name)
        numbered = base != name and os.path.exists(os.path.join(root(), base + '_0.json'))
        every.setdefault(base if numbered else name, []).append((int(name.rsplit('_', 1)[1]) if numbered else 0, name))
    out = []
    for s in starts or ['']:
        for base, got in every.items():
            if base == s[1:] if s.startswith('=') else base.startswith(s):
                got.sort()
                picked = got if every_frame else [got[frame if frame < len(got) else -1]]
                out += [SHOP.folder + '/' + n for _, n in picked if SHOP.folder + '/' + n not in out]
    return out


def of_set(name):
    """[(model, frame)] of a set in the catalogue, as names of files."""
    with open(os.path.join(look.ASSETS, SHOP.catalog)) as f:
        rows = [line.split() for line in f]
    shelves = {r[0]: r[1] for r in rows if r and r[0] not in ('#', 'set')}
    parts = next(r[3:] for r in rows if r[:2] == ['set', name])
    out = []
    for p in parts:
        model, frame = p.split(':')
        path = f'{SHOP.folder}/{shelves[model]}/{model}'
        out.append(path + (f'_{frame}' if os.path.exists(os.path.join(look.ASSETS, 'models/model_fx', path + '_0.json')) else ''))
    return out


def extent(files, yaw, pitch):
    """How wide and how high models are, seen from there."""
    pts = np.concatenate([np.concatenate([c, [c[1] + c[2] - c[0]]]) for n in files for c, _, _, _ in look.quads(n)])
    a, b = math.radians(yaw), math.radians(pitch)
    f = -V3(math.sin(a) * math.cos(b), math.sin(b), -math.cos(a) * math.cos(b))
    r = np.cross(f, (0, 1, 0)) if abs(f[1]) < .999 else V3(1, 0, 0)
    r /= np.linalg.norm(r)
    return max(1e-3, float(np.ptp(pts @ r))), max(1e-3, float(np.ptp(pts @ np.cross(r, f))))


def picture(files, yaw=-28.0, pitch=14.0, cell=(600, 600), zoom=1.0, lit=False, back=(52, 57, 66), smooth=2, up=0.0, fit=None):
    """Models over each other, fitted into one picture ('smooth' times larger first, for clean edges)."""
    pts = np.concatenate([np.concatenate([c, [c[1] + c[2] - c[0]]]) for n in fit or files for c, _, _, _ in look.quads(n)])
    a, b = math.radians(yaw), math.radians(pitch)
    f = -V3(math.sin(a) * math.cos(b), math.sin(b), -math.cos(a) * math.cos(b))
    r = np.cross(f, (0, 1, 0)) if abs(f[1]) < .999 else V3(1, 0, 0)
    r /= np.linalg.norm(r)
    u = np.cross(r, f)
    x, y = pts @ r, pts @ u
    mid = pts.mean(0)
    mid = mid + r * ((x.min() + x.max()) / 2 - mid @ r) + u * ((y.min() + y.max()) / 2 - mid @ u)
    w, h = cell
    high = max(y.max() - y.min(), (x.max() - x.min()) * h / w) * 1.08 / zoom
    far = float(np.abs(pts - mid).max()) * 3 + 6
    img = look.scene([look.Raw(n, lit) for n in files], mid - f * far + u * up, mid + u * up, (w * smooth, h * smooth), ortho=high, back=back)
    return img.resize(cell, 1) if smooth > 1 else img


def V3(*v):
    return np.array(v, float)


def gallery(out, title, entries, columns=3, card=(640, 400), views=None):
    """A sheet for people: a card for each model with its name, what it is (its docstring) and its frames side by side.
    entries: 'shelf/name', or ('shelf/name', dict(frames=(0, 2), yaw=, pitch=, zoom=, says=, name=, set='...'))."""
    from PIL import Image, ImageDraw, ImageFont
    big, small = ImageFont.load_default(25), ImageFont.load_default(18)
    head, foot, gap = 74, 92, 14
    rows = math.ceil(len(entries) / columns)
    w, h = card
    img = Image.new('RGB', (columns * (w + gap) + gap, head + rows * (h + foot + gap) + gap), (24, 23, 29))
    d = ImageDraw.Draw(img)
    d.text((gap + 6, 20), title, font=ImageFont.load_default(34), fill=(233, 224, 200))
    jobs, spots = [], []
    looks = {name: line[-1] for name, line in catalogue(look.ASSETS).items()}
    for i, e in enumerate(entries):
        path, o = (e, {}) if isinstance(e, str) else e
        shelf, name = path.split('/')
        fn = SHELVES[shelf][name]
        every = [n for n in names([f'={shelf}/{name}'], every_frame=True)]
        shown = [every[k] for k in o.get('frames', range(len(every)) if len(every) <= 4 else (0, len(every) // 3, 2 * len(every) // 3, len(every) - 1))]
        groups = [[n] for n in shown]
        if 'set' in o:
            groups = [of_set(s) for s in ([o['set']] if isinstance(o['set'], str) else o['set'])]
        x, y = gap + i % columns * (w + gap), head + i // columns * (h + foot + gap)
        fit = [n for g in groups for n in g]
        yaw, pitch, n = o.get('yaw', -28), o.get('pitch', 14), len(groups)
        across, high = extent(fit, yaw, pitch)
        best = max(range(1, n + 1), key=lambda c: (min(w / c / across, h / math.ceil(n / c) / high), c))      # the layout that shows them largest
        each, tall = w // best, h // math.ceil(n / best)
        d.rectangle([x, y, x + w - 1, y + h - 1], fill=(50, 52, 62))
        for k, g in enumerate(groups):
            jobs.append((g, yaw, pitch, (each, tall), o.get('zoom', 1.0), o.get('lit', 'u' in looks.get(name, '-')), (50, 52, 62), 2, 0.0, fit))
            spots.append((x + k % best * each + ((best - n % best) * each // 2 if n % best and k >= n - n % best else 0), y + k // best * tall))
        d.rectangle([x, y + h, x + w - 1, y + h + foot - 1], fill=(36, 34, 43))
        label = o.get('name') or (o['set'] if isinstance(o.get('set'), str) else name)
        d.text((x + 14, y + h + 8), label + (f'   ({len(every)} frames)' if len(every) > 1 and label == name else ''), font=big, fill=(222, 190, 110))
        says = o.get('says') or ' '.join((fn.__doc__ or '').split()).split(' Frames ')[0].split(' Frame n')[0]
        line, lines = '', []
        for word in says.split():
            if d.textlength(line + ' ' + word, font=small) > w - 30:
                lines.append(line)
                line = word
            else:
                line = (line + ' ' + word).strip()
        lines.append(line)
        for k, text in enumerate(lines[:2]):
            d.text((x + 14, y + h + 40 + k * 23), text + (' ...' if k == 1 and len(lines) > 2 else ''), font=small, fill=(205, 202, 210))
    with multiprocessing.get_context('fork').Pool() as pool:               # one picture on each core
        for pic, at in zip(pool.starmap(picture, jobs, chunksize=1), spots):
            img.paste(pic, at)
    img.save(out)
    return img.size


def main():
    p = argparse.ArgumentParser()
    p.add_argument('out')
    p.add_argument('starts', nargs='*')
    p.add_argument('--columns', type=int, default=6)
    p.add_argument('--cell', type=int, default=240)
    p.add_argument('--views', default='-28,14 62,10')
    p.add_argument('--frame', type=int, default=0)
    p.add_argument('--all', action='store_true')
    p.add_argument('--lit', action='store_true')
    p.add_argument('--set')
    p.add_argument('--card')
    a = p.parse_args()
    views = tuple(tuple(float(v) for v in s.split(',')) for s in a.views.split())
    if a.card:
        from pathway_kit import scripts
        scripts()
        found = [n for n in names(a.starts)]
        entries = [re.sub(r'_\d+$', '', n) if re.sub(r'_\d+$', '', n).split('/')[-1] in SHELVES[n.split('/')[1]] else n for n in found]
        gallery(a.out, a.card, [e.split('/', 1)[1] for e in entries], a.columns if a.columns != 6 else 3)
    elif a.set:
        picture(of_set(a.set), *views[0], cell=(a.cell, a.cell), lit=a.lit).save(a.out)
    else:
        look.sheet(names(a.starts, a.frame, a.all), a.columns, a.cell, views, a.lit).save(a.out)
