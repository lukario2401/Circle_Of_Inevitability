"""Remake the models and textures of the Door pathway (docs/pathways/door_pathway/MODELS.md).

    python3 tools/model_gen/door_pathway/generate.py src/main/resources/assets/circle_of_inevitability --list docs/pathways/door_pathway/MODELS.md
    python3 tools/model_gen/door_pathway/generate.py <assets> --models "locks doors/standing"        only those

One script for each shelf (kit.py has their names); pictures and colours: textures.py; parts that several shelves share: common.py.
Pillow and numpy. Icons: icons.py. Sounds: sounds.py.
"""
import kit

if __name__ == '__main__':
    kit.main(__doc__)
