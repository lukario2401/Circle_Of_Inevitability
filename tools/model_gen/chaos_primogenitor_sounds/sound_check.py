"""Looks at the finished sounds, since nobody here can hear: the Tail Devourer's sound_check.py, for this Pathway.

python3 tools/model_gen/chaos_primogenitor_sounds/sound_check.py src/main/resources/assets/circle_of_inevitability out_folder [--quiet] [--big born,form_2]
    -> out_folder/sounds_1.png ... and a table; what is wrong is marked with !!. What it looks for: ../tail_devourer_sounds/sound_check.py
"""
import importlib.util
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

import sounds  # noqa: E402,F401  (this Pathway's; the other sound_check finds it already there)

_where = importlib.util.spec_from_file_location('tail_devourer_sound_check', os.path.join(HERE, '..', 'tail_devourer_sounds', 'sound_check.py'))
check = importlib.util.module_from_spec(_where)
_where.loader.exec_module(check)
check.SHRILL_OK = sounds.SHRILL_OK

if __name__ == '__main__':
    args = sys.argv[1:]
    chosen = args[args.index('--big') + 1].split(',') if '--big' in args else None
    check.main(args[0], args[1], '--quiet' in args, chosen)
