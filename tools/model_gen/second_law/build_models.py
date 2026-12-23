"""Remakes every model of the Second Law keys 1 to 3, with its textures.

    python3 tools/model_gen/second_law/build_models.py src/main/resources/assets/circle_of_inevitability
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import kit  # noqa: E402
import particles  # noqa: E402
import models  # noqa: E402,F401  (registers them)


def main(assets):
    return kit.write(assets) + particles.main(assets)


if __name__ == '__main__':
    print(f'models: {len(main(sys.argv[1]))} files')
