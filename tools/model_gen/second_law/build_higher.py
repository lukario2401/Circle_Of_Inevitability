"""Remakes the models of the Second Law keys 4 and 5 and of the Mythical Forms, in a folder of their own (second_law/higher), so no
other script of this folder writes over them or they over it.

    python3 tools/model_gen/second_law/build_higher.py src/main/resources/assets/circle_of_inevitability
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import kit  # noqa: E402

kit.FOLDER = 'second_law/higher'

import forms_higher  # noqa: E402,F401  (registers them)
import textures_higher  # noqa: E402
try:
    import models_higher  # noqa: E402,F401
except ModuleNotFoundError as e:
    if e.name != 'models_higher':
        raise


def smaller(path):
    """The forms have many pieces and seven frames: their names and the last decimals are left out of the files."""
    with open(path) as f:
        m = json.load(f)
    for e in m['elements']:
        e.pop('name', None)
        for part, key in ((e, 'from'), (e, 'to'), (e.get('rotation', {}), 'origin')):
            if key in part:
                part[key] = [round(v, 3) for v in part[key]]
        for face in e['faces'].values():
            face['uv'] = [round(v, 3) for v in face['uv']]
    with open(path, 'w') as f:
        json.dump(m, f, separators=(',', ':'))


def main(assets):
    folder = os.path.join(assets, 'textures/model_fx', kit.FOLDER)
    if os.path.isdir(folder):
        for name in os.listdir(folder):
            if name.endswith('.mcmeta'):
                os.remove(os.path.join(folder, name))
    out = kit.write(assets)
    for path in out:
        if path.endswith('.json'):
            smaller(path)
    for name, ticks in textures_higher.MOVES.items():
        if os.path.exists(os.path.join(folder, name + '.png')):
            out.append(os.path.join(folder, name + '.png.mcmeta'))
            with open(out[-1], 'w') as f:
                json.dump({'animation': {'width': 32, 'height': 64, 'frametime': ticks}}, f)
    return out


if __name__ == '__main__':
    print(f'models: {len(main(sys.argv[1]))} files')
