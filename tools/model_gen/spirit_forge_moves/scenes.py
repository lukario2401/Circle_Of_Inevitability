"""Pictures of the signature moves as they are in the game: the swing (tools/swing_stage) and the look (tools/fx_stage) together, tick by tick.

    python3 tools/model_gen/spirit_forge_moves/scenes.py out.png                            every move: through your own eyes, and seen by others
    python3 tools/model_gen/spirit_forge_moves/scenes.py out.png crescent reaping --size 420 --ticks 5,6,8 --rows own,side --night

Three zombies stand where tools/fx_stage puts them. Needs a JDK, Python 3, numpy and Pillow.
"""
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [os.path.join(HERE, '../../fx_stage'), os.path.join(HERE, '../../swing_stage')]
import draw  # noqa: E402
import render as R  # noqa: E402
import stage  # noqa: E402
import swing_stage as S  # noqa: E402

BEHIND = (.732, 6.1)                                                       # where the preview's Shadow Step comes out (beyond the zombie at .6, 5)
SIDE = dict(eye=(-9.5, 3.1, 1.2), target=(0, 1.3, 3.4), fov=46)
# move: weapon, swing, the ticks worth a picture, a camera for others, where the player is in each tick (x, z, yaw)
MOVES = {
    'shadow_step': ('dagger', 'spirit_move_dagger', (1, 2, 3, 4, 5, 7, 9, 12), dict(eye=(-6.5, 3.0, 2.2), target=(.4, .9, 3.4), fov=50), lambda t: (0, 0, 0) if t < 2 else (*BEHIND, 173)),
    'crescent': ('sword', 'spirit_move_sword', (3, 4, 5, 6, 8, 11, 15, 17), dict(eye=(-7.2, 3.6, 1.6), target=(.2, 1.1, 4.4), fov=54), None),
    'thousand_points': ('rapier', 'spirit_move_rapier', (3, 4, 5, 7, 9, 12, 13, 15), dict(eye=(-4.6, 2.5, 1.6), target=(.3, 1.2, 4.2), fov=50), None),
    'severing_line': ('katana', 'spirit_move_katana', (3, 5, 6, 7, 9, 11, 12, 14), dict(eye=(-9.5, 3.4, 1.6), target=(0, .9, 4.4), fov=54), lambda t: (0, min(8, max(0, (t - 4) * 8 / 3)), 0)),
    'reaping': ('scythe', 'spirit_move_scythe', (2, 4, 7, 10, 13, 14, 15, 17), dict(eye=(-7.5, 5.4, -4.5), target=(0, .6, 1.6), fov=56), None),
    'returning_lance': ('spear', 'spirit_move_spear', (4, 5, 6, 7, 9, 13, 18, 22), dict(eye=(-10.5, 3.8, 1.0), target=(0, 1.3, 5.2), fov=58), None),
}
CAMERAS = {'side': SIDE, 'front': dict(eye=(2.6, 2.0, 8.5), target=(0, 1.2, 1), fov=46), 'high': dict(eye=(-3, 9.5, -3), target=(0, .5, 2.4), fov=56), 'near': dict(eye=(-3.6, 2.2, 3.4), target=(0, 1.1, .6), fov=46)}


class Faces:
    """Stands in for swing_stage's Picture: keeps the boxes as faces for fx_stage's painter."""

    def __init__(self, x=0., z=0., yaw=0.):
        self.faces, self.place = [], R.move(x, 0, z) @ R.turn('y', -yaw)
        self.white = np.ones((1, 1, 4), np.float32)

    def box(self, m, low, high, tint, shade=True):
        m = self.place @ m
        p = [R.at(m, x, y, z) for x in (low[0], high[0]) for y in (low[1], high[1]) for z in (low[2], high[2])]
        middle = sum(p) / 8
        for a, b, c in ((0, 1, 2), (4, 5, 6), (0, 1, 4), (2, 3, 6), (0, 2, 4), (1, 3, 5)):
            p0, p1, p2 = p[a], p[b], p[c]
            if np.cross(p2 - p0, p1 - p0) @ (p0 - middle) < 0:
                p1, p2 = p2, p1
            self.faces.append((np.array([p0, p1, p2]), np.array([0, 0, 1, 1.]), self.white, np.array([*(min(1, c) for c in tint), 1], np.float32), False, False))

    def polygon(self, points, tint, attributes=None, texture=None, **_):
        p = [R.at(self.place, *q) for q in points]
        uv = np.array([*attributes[0], *attributes[2]])
        for flip in (False, True):
            self.faces.append((np.array([p[0], p[3], p[1]] if not flip else [p[3], p[0], p[2]]), uv if not flip else uv[[2, 1, 0, 3]], texture.astype(np.float32), np.array([1, 1, 1, 1], np.float32), False, False))

    eye = np.array([0., 50, 0])

    def light(self, n):
        return 1


def hand(im, pose, weapon):
    """What is in the hand, over a picture through one's own eyes."""
    picture = R.Picture(im.width, im.height, (0, 1.62, 0), (0, 1.62, 1), 70)
    thing = R.Weapon(weapon)
    thing.draw(picture, R.first_person(pose, thing))
    mask = Image.fromarray((np.isfinite(picture.depth) * 255).astype('uint8')).resize(im.size, Image.BOX)
    im.paste(picture.image(), (0, 0), mask)
    return im


def board(names, size=(330, 216), ticks=None, rows=('own', 'others'), night=False, sequence=5):
    S.build()
    wants = [(n, ticks or MOVES[n][2]) for n in names]
    poses = {n: dict(zip(t, a['poses'])) for (n, t), a in zip(wants, S.poses([(MOVES[n][1], [min(x, 99) for x in t]) for n, t in wants]))}
    stage.build('spirit_moves')
    shots = iter(stage.shots([(n, t) for n, ts in wants for t in ts]))
    columns = max(len(t) for _, t in wants)
    out = Image.new('RGB', (columns * (size[0] + 2), len(wants) * (len(rows) * (size[1] + 2) + 18)), (24, 25, 29))
    pen, y = ImageDraw.Draw(out), 0
    for name, ts in wants:
        weapon, swing, _, others, where = MOVES[name]
        for i, t in enumerate(ts):
            pen.text((i * (size[0] + 2) + 5, y + 3), (f'{name}   ' if i == 0 else '') + f'tick {t}', fill=(215, 218, 225))
        y += 18
        seen = [next(shots) for _ in ts]
        for row in rows:
            for i, (t, shot) in enumerate(zip(ts, seen)):
                x, z, yaw = where(t) if where else (0, 0, 0)
                _, since, until = S.MOVES[swing][1:]
                held = since <= t <= until
                pose = poses[name][t]
                for m in shot['models']:                                                            # (the preview does not move you, the move does)
                    if m['on'] == shot['me']:
                        m['at'] = [x, 0, z]
                if swing == 'spirit_move_spear' and t >= 22:                                        # caught: the other swing, two ticks in
                    pose, held = S.poses([('spirit_move_spear_catch', [t - 20])])[0]['poses'][0], True
                if row == 'own':
                    a = math.radians(yaw)
                    im = draw.scene(shot, (x, 1.62, z), (x - math.sin(a) * 5, 1.62 - (.25 if name == 'shadow_step' else 0), z + math.cos(a) * 5), size=size, fov=70, first=True, night=night)
                    if held:
                        im = hand(im, pose, weapon)
                    p = ImageDraw.Draw(im)
                    cx, cy = im.width // 2, im.height // 2
                    p.line((cx - 4, cy, cx + 4, cy), fill=(255, 255, 255))
                    p.line((cx, cy - 4, cx, cy + 4), fill=(255, 255, 255))
                else:
                    faces = Faces(x, z, yaw)
                    stance = R.Stance(pose)
                    stance.draw(faces)
                    if held:
                        thing = R.Weapon(weapon)
                        thing.draw(faces, stance.item @ thing.place('thirdperson_righthand'))
                    im = draw.scene(shot, size=size, night=night, player=faces.faces, **(others if row == 'others' else CAMERAS[row]))
                out.paste(im, (i * (size[0] + 2), y))
            y += size[1] + 2
    return out


if __name__ == '__main__':
    args = sys.argv[1:]

    def option(name, default=None):
        if name not in args:
            return default
        i = args.index(name)
        args.pop(i)
        return args.pop(i) if default is not False else True
    wide, ticks, rows, night = int(option('--size', 330)), option('--ticks'), option('--rows', 'own,others'), option('--night', False)
    board(args[1:] or list(MOVES), (wide, round(wide * 9 / 16) + 30), [int(t) for t in ticks.split(',')] if ticks else None, rows.split(','), night).save(args[0])
