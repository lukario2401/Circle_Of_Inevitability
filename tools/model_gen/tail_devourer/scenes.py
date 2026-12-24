"""Films the Tail Devourer effects without the game: the real Fx classes are compiled and played against a pretend world, and every model,
slash and particle they send is drawn where and how the client would draw it. The camera, the pretend world and the drawing are the
Everlasting's (../everlasting/scenes.py and film/); here are only this pathway's list of shots (film/java/Reel.java) and its sheets.

    python3 tools/model_gen/tail_devourer/look.py --scenes out_folder                contact sheets scenes_*.png of every display of /taildevourerfx
    python3 tools/model_gen/tail_devourer/look.py --scenes out_folder bite stove     only what begins so
    python3 tools/model_gen/tail_devourer/scenes.py out.png bite:2,4,5 flambe:5,9@you     some ticks of some of them; @you = in first person

Needs what ../everlasting/scenes.py needs: COI_CLASSES, COI_CLASSPATH, JAVA_HOME (defaults: /opt/coi). For the Fx classes of the later
keys: add them (and their Preview) to SOURCES, play their SHOWS in Reel.java, name their sheets in SHEETS.
"""
import importlib.util
import os
import subprocess
import sys
import tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import look as _mine  # noqa: E402,F401  (theirs draws with our textures that move)

THEIRS = os.path.join(HERE, '../everlasting')
_spec = importlib.util.spec_from_file_location('everlasting_scenes', os.path.join(THEIRS, 'scenes.py'))
film = importlib.util.module_from_spec(_spec)
_path, _own = list(sys.path), {k: sys.modules.pop(k) for k in ('kit', 'textures') if k in sys.modules}
_spec.loader.exec_module(film)                                         # it does 'from look import ...' and gets ours
sys.path[:] = _path
sys.modules.update(_own)

PATHWAY = 'blasphemy_slate/beyonder_characteristics/tail_devourer/'
SOURCES = ['combat/SpellFx', PATHWAY + 'TailDevourerFx', PATHWAY + 'TailDevourerFxPreview']
REEL = 'net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.Reel'
SHEETS = {                                                             # scenes_NAME.png: what begins with these, or name:ticks[@you]
    'hunger': ['hunger_', 'starving', 'loses', 'taste'],
    'tramp': ['dirty_blow', 'hungry_look', 'adapt_', 'scrounge', 'gnaw'],
    'glutton': ['bite', 'crunch', 'finish', 'binge', 'belch'],
    'gourmet': ['read', 'memory', 'season_', 'send'],
    'pairings': ['pairing_'],
    'chef': ['stove', 'carve', 'flambe'],
    'chef_table': ['dish_eaten', 'serve', 'cocktail', 'bait'],
    'shared': ['shared_'],
    'first_person': ['hunger_ravenous:10,24@you', 'hunger_starving:10,25@you', 'starving_bite:3,5@you', 'loses_itself_you:12,14@you', 'dirty_blow_kick:3,5@you', 'dirty_blow_sand:3,8@you', 'hungry_look:12@you', 'adapt_heat:30,65@you', 'gnaw:4,7@you',
                     'bite:3,5,8@you', 'crunch:3,5@you', 'crunch_block:3,5@you', 'finish_the_plate:3,5,8,26@you', 'binge:4,7@you', 'belch_foul:4,10@you', 'read_the_menu:20,40@you', 'memory_leads:12,24@you', 'season_chili:4,18@you', 'pairing_steam:8,16@you',
                     'send_it_back:6,16@you', 'stove:40,92@you', 'carve:4,10,28@you', 'flambe:5,9@you', 'dish_eaten:8,18@you', 'cocktail:4,11@you', 'bait:40@you'],
}
# what the pretend world must also answer for these looks
_WORLD = ''' @Override public net.minecraft.world.level.block.state.BlockState getBlockState(net.minecraft.core.BlockPos p) { return net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(); }
        @Override public boolean isLoaded(net.minecraft.core.BlockPos p) { return true; }
        @Override public RandomSource getRandom()'''


def play(folder, *names):
    """Compiles the looks and films them into folder/NAME.jsonl. Prints how much each of them sends (for two who watch)."""
    classes = os.environ.get('COI_CLASSES', '/opt/coi/base')
    with open(os.environ.get('COI_CLASSPATH', '/opt/coi/classpath.txt')) as f:
        path = classes + os.pathsep + f.read().strip()
    home = os.environ.get('JAVA_HOME', '')
    if os.path.exists('/opt/coi/javahome.txt'):
        home = open('/opt/coi/javahome.txt').read().strip()
    tool = os.path.join(home, 'bin') + os.sep if home else ''
    env = {k: v for k, v in os.environ.items() if k not in ('JAVA_TOOL_OPTIONS', '_JAVA_OPTIONS')}
    out, pretend = os.path.join(folder, 'classes'), os.path.join(folder, 'pretend')
    os.makedirs(out, exist_ok=True)
    os.makedirs(pretend, exist_ok=True)
    with open(os.path.join(THEIRS, 'film/java/Film.java')) as f:
        world = f.read().replace(' @Override public RandomSource getRandom()', _WORLD, 1)
    with open(os.path.join(pretend, 'Film.java'), 'w') as f:
        f.write(world)
    stub = 'net/lukario/circleofinevitability/combat/'
    files = [os.path.join(pretend, 'Film.java'), os.path.join(THEIRS, 'film/stubs', stub + 'Later.java'), os.path.join(HERE, 'film/stubs', stub + 'Spells.java'), os.path.join(HERE, 'film/java/Reel.java'),
             *[os.path.join(film.JAVA, s + '.java') for s in SOURCES]]
    for command in ([tool + 'javac', '-nowarn', '-proc:none', '-encoding', 'UTF-8', '-cp', path, '-d', out, *files],
                    [tool + 'java', '--enable-native-access=ALL-UNNAMED', '-cp', out + os.pathsep + path, REEL, folder, *names]):
        done = subprocess.run(command, env=env, cwd=folder, capture_output=True, text=True)
        print('\n'.join(s for s in done.stdout.splitlines() if 'WARN' not in s))
        if done.returncode:
            raise SystemExit(done.stderr)


film.play, film.SHEETS = play, SHEETS
main = film.main

if __name__ == '__main__':
    with tempfile.TemporaryDirectory() as here:
        play(here, *[n.partition(':')[0].partition('@')[0] for n in sys.argv[2:]])
        film.sheet(here, sys.argv[1], sys.argv[2:])
