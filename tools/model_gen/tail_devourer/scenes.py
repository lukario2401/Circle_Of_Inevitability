"""Films the Tail Devourer effects without the game: the real Fx classes are compiled and played against a pretend world, and every model,
slash and particle they send is drawn where and how the client would draw it. The camera, the pretend world and the drawing are the
Everlasting's (../everlasting/scenes.py and film/); here are only this pathway's list of shots (film/java/Reel.java) and its sheets.

    python3 tools/model_gen/tail_devourer/look.py --scenes out_folder                contact sheets scenes_*.png of every display of /taildevourerfx
    python3 tools/model_gen/tail_devourer/look.py --scenes out_folder bite stove     only what begins so
    python3 tools/model_gen/tail_devourer/scenes.py out.png bite:2,4,5 flambe:5,9@you     some ticks of some of them; @you = in first person
    CAM="-7,4,-9,0,2,0,54" python3 .../scenes.py out.png hydra:60               from another side: camera x,y,z, looks at x,y,z, field of view

Needs what ../everlasting/scenes.py needs: COI_CLASSES, COI_CLASSPATH, JAVA_HOME (defaults: /opt/coi). For the Fx classes of the later
keys: add them (and their Preview) to SOURCES, play their SHOWS in Reel.java, name their sheets in SHEETS.
"""
import importlib.util
import os
import subprocess
import sys
import tempfile

from PIL import Image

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
SOURCES = ['combat/SpellFx', *[PATHWAY + 'TailDevourerFx' + s for s in ('', 'Preview', 'Higher', 'Forms', 'Heads', 'HigherPreview',
                                                                                 'Highest', 'Sky', 'Rules', 'Layer', 'HighestPreview')]]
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
    'higher_sea_monster': ['sea_monster:6,14,40,80,100,140:560x420'],
    'higher_hydra': ['hydra:10,22,60,100,140,180:560x420'],
    'higher_hydra_strikes': ['hydra_strikes:98,102,106,112,166,176:560x420'],
    'higher_angel': ['angel_of_devouring:6,12,30,60,100,140:560x420'],
    'higher_juices': ['chaos_gastric_juices:6,14,24,50,80,120:560x420'],
    'higher_tail_devourer': ['tail_devourer:10,20,60,122,130,160:560x420'],
    'higher_stomach': ['maw', 'swallowed', 'spit', 'digested', 'overeats'],
    'higher_deprive': ['deprive', 'ability_', 'eat_corruption'],
    'higher_sea': ['maelstrom', 'swallow_whole', 'spat_out', 'breach', 'seal_eaten', 'eats_characteristic'],
    'higher_heads': ['heads', 'head_', 'own_head_strikes', 'nine_strikes'],
    'highest_eaten_1': [f'eat_{n}:8,14,26,70,142' for n in ('light', 'fire', 'gravity', 'healing')],
    'highest_eaten_2': [f'eat_{n}:8,14,26,70,142' for n in ('edges', 'armour', 'shots', 'passage')],
    'highest_eaten_3': [f'eat_{n}:8,14,26,70,142' for n in ('emotions', 'memories', 'spirit', 'consciousness')],
    'highest_eaten_4': [f'eat_{n}:8,14,26,70,142' for n in ('day_night', 'good_evil', 'order', 'disaster')],
    'highest_served_1': [f'serve_{n}:9,18,24,34' for n in ('light', 'fire', 'gravity', 'healing', 'edges', 'armour', 'shots', 'passage')],
    'highest_served_2': [f'serve_{n}:9,18,24,34' for n in ('emotions', 'memories', 'spirit', 'consciousness', 'day_night', 'good_evil', 'order', 'disaster')] + ['serve_disaster:43,65,84,104'],
    'highest_missing': [f'eat_{n}:68:360x270@you' for n in 'light fire gravity healing edges armour shots passage emotions memories spirit consciousness day_night good_evil order disaster'.split()],
    'highest_alone': [f'take_{n}:3,7,30,84' for n in ('light', 'edges', 'memories', 'order')],
    'highest_vortex': ['vortex:6,20,60,122:560x420', 'vortex:30,90@you'],
    'highest_place': ['devour_the_place:8,18,30,38,43,48,54:560x420'],
    'highest_juices': ['juices:8,18,40,150,290:560x420', 'juices:20,120@you'],
    'highest_mind': ['own_mind:6,9,14,40,115'],
    'highest_convergence': ['convergence:6,14,40,120:560x420', 'convergence:30@you'],
    'highest_hunger': ['hunger_falls:8,16,40,102:560x420'],
    'highest_own_tail': ['own_tail:8,38,62,90,116,128,133,142,150:560x420', 'own_tail:30,70,135@you'],
    'highest_layer': ['the_third_layer:5,12,20,28,34:560x420', 'course_1:60,106:560x420'],
    'highest_layer_courses': [f'course_{n}:80,104,106,114,126:560x420' for n in range(1, 7)] + ['course_6:92,140:560x420'],
    'highest_layer_seen': [f'course_{n}:80,106,116@you' for n in range(1, 7)],
    'higher_small': ['dark_bolt', 'creeper_burst', 'ender_blink'],
    'higher_first_person': ['maw:12,30@you', 'maw_all_sides:20@you', 'swallowed:4@you', 'spit:3@you', 'deprive:10,40@you', 'ability_eaten:14@you', 'eat_corruption_own:10@you', 'maelstrom:60@you', 'swallow_whole:5@you', 'breach:20,40@you',
                            'eats_characteristic:5,60@you', 'heads:40@you', 'head_strikes:3,5@you', 'nine_strikes:26@you', 'sea_monster:10,60@you', 'hydra:20,80@you', 'angel_of_devouring:40,80@you', 'chaos_gastric_juices:20,80@you', 'tail_devourer:14,80,130@you'],
}
# what the pretend world must also answer for these looks
_WORLD = ''' @Override public net.minecraft.world.level.block.state.BlockState getBlockState(net.minecraft.core.BlockPos p) { return (p.getY() < 0 ? net.minecraft.world.level.block.Blocks.STONE : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(); }
        @Override public boolean isLoaded(net.minecraft.core.BlockPos p) { return true; }
        @Override public RandomSource getRandom()'''
_VEIL = '''    /** Fog over one player's view (combat/FogVeil). */
    public static void veil(ServerPlayer viewer, int rgb, float near, float far, int ticks) { if (out != null) out.println("{\\"t\\":" + now + ",\\"kind\\":\\"veil\\",\\"viewer\\":\\"" + viewer + "\\",\\"rgb\\":" + rgb + ",\\"near\\":" + near + ",\\"far\\":" + far + ",\\"life\\":" + ticks + "}"); }
    static String v(Vec3 a)'''


# the packet of a model holds 64 keys: whatever comes later is lost in the game, but not in this film
_KEYS = '''if (p instanceof ModelFx m) {
            try { var keys = ModelFx.class.getDeclaredField("keys"); keys.setAccessible(true); int many = ((java.util.List<?>) keys.get(m)).size(); if (many > 64) System.out.println("TOO MANY KEYS: " + many + " at tick " + now); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }'''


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
        world = f.read().replace(' @Override public RandomSource getRandom()', _WORLD, 1).replace('    static String v(Vec3 a)', _VEIL, 1).replace('if (p instanceof ModelFx m) {', _KEYS, 1)
    with open(os.path.join(pretend, 'Film.java'), 'w') as f:
        f.write(world)
    stub = 'net/lukario/circleofinevitability/combat/'
    files = [os.path.join(pretend, 'Film.java'), os.path.join(THEIRS, 'film/stubs', stub + 'Later.java'), *[os.path.join(HERE, 'film/stubs', stub + n + '.java') for n in ('Spells', 'FogVeil')], os.path.join(HERE, 'film/java/Reel.java'),
             os.path.join(THEIRS, 'film/stubs', stub.replace('combat', 'status') + 'HiddenBody.java'), os.path.join(HERE, 'film/stubs', stub.replace('combat', 'status') + 'GiantForm.java'),
             *[os.path.join(HERE, 'film/stubs/net/lukario/circleofinevitability', PATHWAY + n + '.java') for n in ('TailDevourerHydra', 'TailDevourerForms')],
             *[os.path.join(film.JAVA, s + '.java') for s in SOURCES]]
    for command in ([tool + 'javac', '-nowarn', '-proc:none', '-encoding', 'UTF-8', '-cp', path, '-d', out, *files],
                    [tool + 'java', '--enable-native-access=ALL-UNNAMED', '-cp', out + os.pathsep + path, REEL, folder, *names]):
        done = subprocess.run(command, env=env, cwd=folder, capture_output=True, text=True)
        print('\n'.join(s for s in done.stdout.splitlines() if 'WARN' not in s))
        if done.returncode:
            raise SystemExit(done.stderr)


# whoever wears one of these is larger (SHAPES in TailDevourerForms.java): so high are their eyes
EYES = {'hydra': 3.24, 'angel': 2.43, 'tail_devourer': 2.59}
_strip, _view = film.strip, dict(film.FIRST_PERSON)


# the colour of a player's fog lies over all that they see
_frame, _back = film.frame, film.BACK


def frame(sent, now, eye, target, size, fov, who, bodies):
    veils = [e for e in sent if e['kind'] == 'veil' and e['viewer'] == who and e['t'] <= now]
    if veils and not veils[-1]['life']:                                # FogVeil.lift: what lay there goes now
        lifted = veils.pop()['t']
        while veils and not veils[-1]['life']:
            lifted = veils.pop()['t']
        veils = [{**veils[-1], 'life': lifted - veils[-1]['t']}] if veils else []
    last = veils[-1] if veils else None
    k = 0 if not last else max(0, min(1, (now - last['t'] + (4 if len(veils) > 1 else 0)) / 4, (last['t'] + last['life'] + 6 - now) / 6))
    rgb = [(last['rgb'] >> b & 255) for b in (16, 8, 0)] if last else (0, 0, 0)
    film.BACK = tuple(round(a + (b - a) * k) for a, b in zip(_back, rgb))
    try:
        pic = _frame(sent, now, eye, target, size, fov, who, bodies)
    finally:
        film.BACK = _back
    if k and last['far'] < 70:                                         # a fog this near lies over everything (how thick: guessed for what is 25 blocks away)
        thick = k * max(0, min(1, (25 - last['near']) / (last['far'] - last['near'])))
        pic = Image.blend(pic.convert('RGB'), Image.new('RGB', pic.size, tuple(rgb)), thick)
    return pic


film.frame = frame


def strip(folder, name, *more, **even):
    eye = next((high for form, high in EYES.items() if name.startswith(form)), 1.62)
    film.FIRST_PERSON.update(eye=(0, eye, 0), target=(0, eye - .17, 5))
    try:
        return _strip(folder, name, *more, **even)
    finally:
        film.FIRST_PERSON.update(_view)


film.play, film.SHEETS, film.strip = play, SHEETS, strip


def main(out, *names):
    """All sheets, or with names only what begins so (names 'highest_' and the like: the sheets that begin so)."""
    os.makedirs(out, exist_ok=True)
    wanted = {k: v for k, v in SHEETS.items() if any(k.startswith(n) for n in names)} if names else SHEETS
    with tempfile.TemporaryDirectory() as folder:
        play(folder, *([] if not names else names if not wanted else {one.partition('@')[0].partition(':')[0] for v in wanted.values() for one in v}))
        if names and not wanted:
            film.sheet(folder, os.path.join(out, 'scenes_some.png'), names)
        for name, some in wanted.items():
            film.sheet(folder, os.path.join(out, name + '.png' if name.startswith('high') else f'scenes_{name}.png'), some)


if __name__ == '__main__':
    with tempfile.TemporaryDirectory() as here:
        play(here, *[n.partition(':')[0].partition('@')[0] for n in sys.argv[2:]])
        film.sheet(here, sys.argv[1], sys.argv[2:])
