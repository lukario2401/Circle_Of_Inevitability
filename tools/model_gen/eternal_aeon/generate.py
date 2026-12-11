"""Remake every Angel Of Redemption (ex Eternal Aeon, Circle of Inevitability pathway) asset: box models, pictures, icons,
particles and sounds.

python3 tools/model_gen/eternal_aeon/generate.py src/main/resources/assets/circle_of_inevitability
python3 tools/model_gen/eternal_aeon/generate.py <assets> --only models,icons     just those parts
python3 tools/model_gen/eternal_aeon/generate.py <assets> --preview /tmp/aeon     also icon and particle contact sheets there

Parts: models (box models, models.py, with their atlases from textures.py; the Mythical Creature Form rigs are the
giant_* models in it), pictures (flat picture models, pictures.py), icons (wheel, Fate Fragment and pathway icons,
icons.py), particles (textures/particle/fx/eternal_aeon/, particles.py) and sounds (sounds/eternal_aeon/ with their
sounds.json events and subtitles, sounds.py + sounds_fate.py). Each part only writes its own files. All need Pillow and
numpy; sounds also need scipy and ffmpeg (with libvorbis). The asset folders keep the old name eternal_aeon.
"""
import argparse
import os
import sys
import time

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

PARTS = ('models', 'pictures', 'icons', 'particles', 'sounds')


def run(assets, only=PARTS, preview=None):
    written = []
    for part in only:
        start = time.time()
        module = __import__(part)
        if part == 'icons':
            out = module.main(assets, os.path.join(preview, 'icons.png') if preview else None)
        elif part == 'particles':
            out = module.main(assets, os.path.join(preview, 'particles.png') if preview else None)
        elif part == 'sounds':
            out = [name for name in module.main(assets) if name.startswith('eternal_aeon.')]
        else:
            out = module.main(assets)
        out = list(out or [])
        written += out
        print(f'{part}: {len(out)} files ({time.time() - start:.1f} s)')
    return written


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('assets', help='the mod assets folder (src/main/resources/assets/circle_of_inevitability)')
    parser.add_argument('--only', default=','.join(PARTS), help='comma-separated parts: ' + ', '.join(PARTS))
    parser.add_argument('--preview', default=None, help='a folder for preview pictures')
    args = parser.parse_args()
    parts = [p.strip() for p in args.only.split(',') if p.strip()]
    for p in parts:
        if p not in PARTS:
            parser.error(f'unknown part {p}; the parts are {", ".join(PARTS)}')
    if args.preview:
        os.makedirs(args.preview, exist_ok=True)
    run(args.assets, parts, args.preview)
