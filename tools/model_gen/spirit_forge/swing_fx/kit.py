"""Saves the pictures of the spirit weapons' swing effects, for the scripts beside it (one for each weapon).

    python3 tools/model_gen/spirit_forge/swing_fx/<weapon>.py            writes its pictures
    python3 tools/model_gen/spirit_forge/swing_fx/<weapon>.py look.png   ...and a sheet of them, enlarged, to look at

Slash pictures (save_slash): x runs along the stroke from where it begins to its head, y from its inner to its outer edge. Particle pictures
(save_fx): square, up is up. Both white and gray with alpha: the game colours them. Anything with alpha under 26 is not drawn by the game.
"""
import os
import sys

import numpy as np
from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '../../../../src/main/resources/assets/circle_of_inevitability/textures/particle'))
_made = []


def _save(path, picture):
    """picture: an Image, or an array of height x width with 0..1 (white with that alpha) or height x width x 2 (gray, alpha)."""
    if not isinstance(picture, Image.Image):
        a = np.clip(np.asarray(picture, float), 0, 1)
        gray, alpha = (np.ones_like(a), a) if a.ndim == 2 else (a[..., 0], a[..., 1])
        picture = Image.fromarray((np.stack([gray, gray, gray, alpha], -1) * 255 + .5).astype('uint8'), 'RGBA')
    path = os.path.join(ROOT, path + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    picture.convert('RGBA').save(path, optimize=True)
    _made.append(path)


def save_slash(name, picture):
    """In code: SlashFx.arc("slash/forge/<name>")."""
    _save('slash/forge/' + name, picture)


def save_fx(name, picture):
    """In code: ParticleFx.of("fx/forge/<name>")."""
    _save('fx/forge/' + name, picture)


def done():
    """Call it last: the sheet, if one was asked for."""
    if len(sys.argv) < 2:
        return
    big = [im.resize((im.width * k, im.height * k), Image.NEAREST) for im in map(Image.open, _made) for k in [max(1, 384 // im.width if im.width > 32 else 96 // im.width)]]
    sheet, x, y, high = Image.new('RGB', (1200, 1600), (44, 56, 52)), 0, 0, 0
    for im in big:
        if x + im.width > 1200:
            x, y, high = 0, y + high + 8, 0
        sheet.paste(im, (x, y), im)
        x, high = x + im.width + 8, max(high, im.height)
    sheet.crop((0, 0, 1200, y + high)).save(sys.argv[1])
