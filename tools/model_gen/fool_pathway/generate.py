"""Writes the models of the Fool pathway: models/model_fx/fool_pathway/<shelf>/, their pictures in textures/model_fx/fool_pathway/ and
fool_pathway_models.txt. The building set is kit.py, the materials are textures.py, one script for each shelf, the parts that many of them need
common.py.

    python3 tools/model_gen/fool_pathway/generate.py src/main/resources/assets/circle_of_inevitability --list docs/pathways/fool_pathway/MODELS.md
    ... --models "cards lies/pit"        only some: a shelf, or shelf/beginning of a name (shelf/=name: only that one)
"""
import kit

if __name__ == '__main__':
    kit.main(__doc__)
