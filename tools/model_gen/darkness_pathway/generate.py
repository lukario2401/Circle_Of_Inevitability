"""Writes the models of the Darkness pathway: models/model_fx/darkness_pathway/<shelf>/, their pictures in textures/model_fx/darkness_pathway/ and
darkness_pathway_models.txt. The building set is kit.py, the materials are textures.py, one script for each shelf, the parts that many of them need
common.py.

    python3 tools/model_gen/darkness_pathway/generate.py src/main/resources/assets/circle_of_inevitability --list docs/pathways/darkness_pathway/MODELS.md
    ... --models "night water/tide_"        only some: a shelf, or shelf/beginning of a name (shelf/=name: only that one)
"""
import kit

if __name__ == '__main__':
    kit.main(__doc__)
