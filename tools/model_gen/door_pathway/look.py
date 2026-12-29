"""Looks at the Door pathway's models without the game: see ../pathway_look.py for what it can do.

    python3 tools/model_gen/door_pathway/look.py out.png doors/ locks/sign_door --card "Doors"
"""
import kit  # noqa: F401
import pathway_look

if __name__ == '__main__':
    pathway_look.main()
