"""Looks at the Patriarch models without the game (../blade_of_fate/look.py draws them, as the game places them).

    python3 tools/model_gen/patriarch/look.py out.png street/coin forms/        those whose name begins so (=name: only that one)
    options: --columns N  --cell N  --views "-28,14 62,10"  --lit (no shading)  --last (the last frame of each instead of the first)
"""
import argparse
import glob
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from kit import FOLDER, borrow  # noqa: E402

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
ROOT = os.path.join(look.ASSETS, 'models/model_fx', FOLDER)


def names(starts, frame=0):
    """One name for each model: of a model of frames only the asked one (-1: the last)."""
    every = {}
    for path in sorted(glob.glob(os.path.join(ROOT, '**/*.json'), recursive=True)):
        name = os.path.relpath(path, ROOT)[:-5]
        base = re.sub(r'_(\d+)$', '', name)
        numbered = base != name and os.path.exists(os.path.join(ROOT, base + '_0.json'))
        every.setdefault(base if numbered else name, []).append((int(name.rsplit('_', 1)[1]) if numbered else 0, name))
    out = []
    for base, got in every.items():
        if starts and not any(base == s[1:] if s.startswith('=') else base.startswith(s) for s in starts):
            continue
        got.sort()
        out.append(FOLDER + '/' + got[frame if frame < len(got) else -1][1])
    return out


if __name__ == '__main__':
    p = argparse.ArgumentParser()
    p.add_argument('out')
    p.add_argument('starts', nargs='*')
    p.add_argument('--columns', type=int, default=6)
    p.add_argument('--cell', type=int, default=240)
    p.add_argument('--views', default='-28,14 62,10')
    p.add_argument('--frame', type=int, default=0)
    p.add_argument('--lit', action='store_true')
    a = p.parse_args()
    views = tuple(tuple(float(v) for v in s.split(',')) for s in a.views.split())
    look.sheet(names(a.starts, a.frame), a.columns, a.cell, views, a.lit).save(a.out)
