"""Looks at single models of higher.py, each from two sides:  python3 tools/model_gen/everlasting/higher.py --look out.png name ...
The effects themselves, as the game shows them: scenes.py (its reel plays EverlastingFxHigherPreview too)."""
import glob
import os

from look import look

FOLDER = 'everlasting/higher'


def names(*starts):
    files = sorted(os.path.basename(f)[:-5] for f in glob.glob(os.path.join(look.ASSETS, 'models/model_fx', FOLDER, '*.json')))
    return [FOLDER + '/' + f for f in files if not starts or any(f.startswith(s) for s in starts)]


def models(path, *starts, views=((-30, 18), (150, 18)), columns=6, size=250):
    look.sheet(names(*starts), columns, size, views).save(path)
    print(path)


VIEWS = {'front': (2.2, 1.9, -5.4), 'side': (-5.6, 1.7, -.6), 'back': (-2.6, 2.4, 5.0), 'low': (1.0, .5, -4.4), 'near': (.9, 2.3, -2.4)}


def worn(path, parts, frames, size=(420, 520), views=('front', 'side', 'back'), k=1.0, high=1.15, back=(40, 44, 56), fov=34):
    """A Mythical Form, its parts together: parts = 'name' or (name, dict(at=, lit=, scale=...)); frames = [{name: frame}, ...]."""
    from look import grid, look as _look, scene
    pics = []
    for f in frames:
        for view in views:
            items = []
            for one in parts:
                name, how = one if isinstance(one, tuple) else (one, {})
                how = dict(how)
                how.setdefault('lit', False)
                how['scale'] = how.get('scale', 1.0) * k
                items.append(_look.Item(FOLDER + '/' + name, frame=f.get(name), **how, yaw=180))
            eye = VIEWS[view]
            target = (0, high if view != 'near' else 1.75, 0)
            pics.append(scene(items, tuple(v * (1 + .9 * (k - 1)) if i != 1 else v * k for i, v in enumerate(eye)), tuple(v * k for v in target), size, fov, back=back, ground=True))
    grid(pics, len(views)).save(path)
    print(path)


FORMS = {                                                              # what each Mythical Form is made of, and the frames it is looked at in: standing, and on its way
    '4': dict(parts=['thinker', ('thinker_light', dict(lit=True))], frames=[dict(thinker=0, thinker_light=0), dict(thinker=2, thinker_light=2)], high=1.35),
    '3': dict(parts=['envoy_robe', 'envoy_wings', ('envoy_head', dict(at=(0, 1.8, 0))), ('envoy_halo', dict(at=(0, 1.86, 0), lit=True, pivot=(8, 8, 3))), ('envoy_door', dict(at=(0, 1.86, 0), pivot=(8, 8, 3)))],
              frames=[dict(envoy_robe=0, envoy_wings=0, envoy_door=0), dict(envoy_robe=4, envoy_wings=1.5, envoy_door=1)]),
    '2': dict(parts=[('attendant_robe', dict(at=(0, .45, 0))), ('attendant_limbs', dict(at=(0, .45, 0))), ('attendant_hood', dict(at=(0, 2.25, 0)))], frames=[dict(attendant_robe=0, attendant_limbs=0), dict(attendant_robe=4, attendant_limbs=2)], high=1.25),
    '0': dict(parts=['ever_robe', ('ever_void', dict(lit=True)), ('ever_hood', dict(at=(0, 2.88, 0))), ('ever_face', dict(at=(0, 2.88, 0), lit=True)), ('ever_gates', dict(at=(0, 1.0, 0), pitch=14))],
              frames=[dict(ever_robe=0, ever_void=0), dict(ever_robe=4, ever_void=4)], high=1.25, k=1.6, fov=48),
}


def forms(folder, which='4320'):
    """higher_form_N.png in this folder: the Mythical Forms from the front, a side and behind, and close by."""
    for shape in which:
        worn(os.path.join(folder, f'higher_form_{shape}.png'), views=('front', 'side', 'back', 'near'), size=(420, 480), **FORMS[shape])
