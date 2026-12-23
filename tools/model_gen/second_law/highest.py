"""Makes and shows the models of keys 6 and 7 of the Second Law pathway (models_highest.py), in a folder of their own, so that the
builds of the other keys never touch them:

    python3 tools/model_gen/second_law/highest.py build                       models and textures into model_fx/second_law/highest
    python3 tools/model_gen/second_law/highest.py look out_folder [name..]    contact sheets (highest_models_*) and the effects
                                                                              as they stand in the game (highest_scenes_*)
    python3 tools/model_gen/second_law/highest.py overlay                     the pictures of the Left Hand before one's eyes
"""
import glob
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
ASSETS = os.path.join(HERE, '../../../src/main/resources/assets/circle_of_inevitability')


def build():
    import kit
    import models_highest  # noqa: F401
    kit.FOLDER = 'second_law/highest'
    made = kit.write(ASSETS)
    print(f'{len(made)} files')


def show(out, *only):
    import look
    os.makedirs(out, exist_ok=True)
    every = sorted(os.path.basename(f)[:-5] for f in glob.glob(os.path.join(ASSETS, 'models/model_fx/second_law/highest/*.json')))
    every = ['second_law/highest/' + n for n in every if not only or any(n.startswith(o) for o in only)]
    for i in range(0, len(every), 24):
        path = os.path.join(out, f'highest_models_{i // 24 + 1}.png')
        look.look.sheet(every[i:i + 24], 6, 250, ((-30, 18), (150, 18))).save(path)
        print(path)


if __name__ == '__main__':
    what, rest = sys.argv[1], sys.argv[2:]
    if what == 'build':
        build()
    elif what == 'look':
        show(*rest)
        if len(rest) == 1:
            import scenes_highest
            scenes_highest.main(rest[0])
    elif what == 'scenes':
        import scenes_highest
        scenes_highest.main(*rest)
    elif what == 'overlay':
        import hand_overlay
        print(hand_overlay.main(ASSETS))
