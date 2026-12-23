"""Looks at the models of second_law/higher without the game (look.py, ../blade_of_fate/look.py).

    python3 tools/model_gen/second_law/look_higher.py out.png swollen_0 grown_      those whose name begins so, each from two sides
    python3 tools/model_gen/second_law/look_higher.py out_folder [words]            the effects as SecondLawFxHigher places them (scenes_higher.py)
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import look as ours  # noqa: E402
from look import look  # noqa: E402

plain = look.texture


def still(ref):
    """An animated picture shows its first frame."""
    path = os.path.join(look.ASSETS, 'textures', ref.split(':')[1] + '.png')
    tex = plain(ref)
    return tex[:64] if os.path.exists(path + '.mcmeta') and tex.shape[0] > tex.shape[1] * 2 else tex


look.texture = still


def in_passes():
    """The game draws everything solid first and what is .seeThrough() after it; look.scene sorts it all together. The same function, with that order."""
    import inspect
    source = inspect.getsource(look.scene)
    old = 'todo.append((-np.linalg.norm(mid - eye) if not ortho else -(mid - eye) @ f,'
    if old not in source:
        return look.scene
    exec(source.replace(old, 'todo.append(((1e6 if getattr(item, "thin", False) else 0) - np.linalg.norm(mid - eye) if not ortho else -(mid - eye) @ f,'), look.__dict__, space := {})
    return space['scene']


scene = in_passes()


def Item(name, *a, thin=False, **kw):
    """One of this folder's models. thin: it is .seeThrough()."""
    item = ours.Item('higher/' + name, *a, **kw)
    item.thin = thin
    return item


def names(*starts):
    import glob
    files = sorted(os.path.basename(f)[:-5] for f in glob.glob(os.path.join(look.ASSETS, 'models/model_fx/second_law/higher/*.json')))
    return ['second_law/higher/' + f for f in files if not starts or any(f.startswith(s) for s in starts)]


if __name__ == '__main__':
    args = sys.argv[1:]
    if args[0].endswith('.png'):
        look.sheet(names(*args[1:]), 6, 300, ((-30, 14), (150, 14))).save(args[0])
    else:
        import scenes_higher
        scenes_higher.main(args[0], *args[1:])
