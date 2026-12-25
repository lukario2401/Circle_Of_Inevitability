"""The preview of the spindle's looks: every model of fx.py, and under them how the moments of FateSpindleFx look in the world, played by
tools/fx_stage without the game. The three women, the river, the words of an Edict and the blade in the hand are not in it: each client draws those
itself (client/fate_spindle).

    python3 tools/model_gen/fate_spindle/fx.py --sheet out.png       writes the models, then this picture (half a minute)
"""
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path += [os.path.join(HERE, '../blade_of_fate'), os.path.join(HERE, '../../fx_stage')]
import look  # noqa: E402
import stage  # noqa: E402

GRAND = dict(eye=(6, 3.6, -6), target=(0, 1.4, .5))
UNDER = dict(eye=(4, 1.4, -9), target=(.5, 8.4, 5), fov=80)
WIDE = dict(eye=(7, 4.5, -2.5), target=(0, 1.2, 4))
FALLS = dict(eye=(6, 2.8, 0), target=(0, 1.2, 4))
SCENES = [
    # the spindle itself, threads and sight
    ('unsealed', 18, 'front'), ('unsealed', 18, 'own'), ('sealing', 30, 'front'), ('premonition', 30, 'own'), ('prying', 60, 'own'), ('read_ahead', 6, dict(eye=(3.4, 2.2, 3.4), target=(0, 1.2, .8))),
    ('fated_meeting', 10, dict(eye=(5, 2.6, -1), target=(0, 1.2, 5))),
    # weaving
    ('weaving', 16, 'foe_far'), ('sky_falls', 19, UNDER), ('sky_falls', 24, 'foe_far'), ('catches_fire', 14, 'foe'), ('lightning', 3, 'foe_far'), ('web', 34, WIDE), ('tangled', 45, 'foe'),
    ('scar', 92, dict(eye=(-1.8, 2.2, 8.6), target=(.5, 1.1, 4.6))), ('blow_sews', 5, 'foe'),
    # edicts and deaths
    ('edict_spoken', 27, 'front'), ('edict_broken', 40, 'foe'), ('edict_broken', 96, dict(eye=(6, 3.4, -1), target=(.6, 2.4, 5))), ('false_death', 9, 'front'), ('prepared_death', 14, FALLS), ('fork', 60, 'front'), ('fork', 106, FALLS),
    ('anchor', 18, dict(eye=(2.8, 2.2, .2), target=(0, .9, 3))), ('eternal_life', 16, dict(eye=(4, 2.6, .6), target=(0, 1.2, 4))), ('eternal_life', 120, dict(eye=(3.2, 2.4, 8), target=(0, 1.4, 3))),
    # music and bending
    ('symphony', 45, 'front'), ('symphony', 72, 'foe_far'), ('grand_symphony', 70, GRAND), ('grand_symphony', 200, 'own'), ('grand_symphony', 250, GRAND), ('grand_symphony', 294, dict(eye=(4.5, 3.2, 5.5), target=(0, 1.5, 0))),
    ('word_of_fate', 34, 'foe'), ('silenced', 20, 'own'), ('fates_swapped', 6, 'side'), ('new_fate', 74, 'front'),
    # judgement
    ('blade_of_fate', 6, 'side'), ('blade_of_fate', 13, 'foe'), ('judged_end', 11, 'foe'), ('last_edict_dies', 12, 'foe'), ('last_edict_dies', 112, 'foe_far'), ('last_edict_leaves', 108, 'foe'),
    ('last_edict_serves', 118, 'foe_far'), ('last_edict_forgiven', 112, 'foe'),
    # prices
    ('debt', 24, 'own'), ('debt_collected', 150, dict(eye=(10, 3, 8), target=(0, 4.6, 0))), ('debt_collected', 276, dict(eye=(7, 3, 6), target=(0, 1.8, 0))), ('heart_torn', 14, 'own'), ('dreamless', 33, 'own'),
    ('eyeless', 20, 'own'), ('backlash', 28, 'own'), ('hunter', 18, 'foe'), ('hunter', 114, 'foe'), ('turning', 256, 'front'),
]


def sheet(names, columns=6, size=(400, 300)):
    """names: the models, as fx.py wrote them."""
    models = look.sheet(names, 15, columns * size[0] // 15)
    world = stage.board('fate_spindle', SCENES, columns, size)
    out = Image.new('RGB', (max(models.width, world.width), models.height + 10 + world.height), (30, 30, 34))
    out.paste(models, (0, 0))
    out.paste(world, (0, models.height + 10))
    return out
