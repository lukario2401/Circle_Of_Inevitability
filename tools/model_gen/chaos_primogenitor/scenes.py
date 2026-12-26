"""Films the Chaos Primogenitor effects without the game: the real Fx classes are compiled and played against a pretend world, and every model,
slash and particle they send is drawn where and how the client would draw it. The camera, the pretend world and the drawing are the
Everlasting's and the Tail Devourer's (../everlasting/scenes.py, ../tail_devourer/scenes.py); here are only this pathway's list of shots
(film/java/Reel.java) and its sheets.

    python3 tools/model_gen/chaos_primogenitor/look.py --scenes out_folder                   contact sheets scenes_*.png of every display of /chaosprimogenitorfx
    python3 tools/model_gen/chaos_primogenitor/look.py --scenes out_folder hedge word_       only what begins so
    python3 tools/model_gen/chaos_primogenitor/scenes.py out.png mow:3,6,9 hedge:20,60@you   some ticks of some of them; @you = in first person
    CAM="-7,4,-9,0,2,0,54" python3 .../scenes.py out.png hedge:60                            from another side: camera x,y,z, looks at x,y,z, field of view
    PIG=1 ... the target is a pig; SELF=1 ... the target is you; STAND=1 ... creatures stand (else those with a step walk on the spot)

Needs what ../everlasting/scenes.py needs: COI_CLASSES, COI_CLASSPATH, JAVA_HOME (defaults: /opt/coi). For the Fx classes of the later keys:
add them (and their Preview) to SOURCES, play their SHOWS in Reel.java, name their sheets in SHEETS. No blocks are drawn, but the trunk that
the ears, the door and the eye in the bark need (TRUNK).
"""
import math
import os
import re
import subprocess
import sys
import tempfile

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import kit  # noqa: E402
import look as _mine  # noqa: E402,F401  (theirs draws with our folder and our textures that move)

theirs = kit.tail('scenes', kit)
film, THEIRS = theirs.film, theirs.THEIRS

PATHWAY = 'blasphemy_slate/beyonder_characteristics/chaos_primogenitor/'
SOURCES = ['combat/SpellFx', PATHWAY + 'PrimogenitorFx', PATHWAY + 'PrimogenitorFxPreview']
SOURCES += [PATHWAY + 'PrimogenitorFxForms', PATHWAY + 'PrimogenitorFxFormsPreview']
SOURCES += [PATHWAY + 'PrimogenitorFxHigher', PATHWAY + 'PrimogenitorFxHigherPreview']
SOURCES += [PATHWAY + 'PrimogenitorFx' + n for n in ('Highest', 'Giants', 'Universe', 'HighestPreview')]
REEL = 'net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.Reel'
SHEETS = {                                                             # scenes_NAME.png: what begins with these, or name:ticks[@you]
    'life': ['life_drawn', 'blood_pays', 'open_wound'],
    'villain': ['intimidate', 'cowed', 'merciless', 'shield', 'shakedown', 'exit'],
    'gardener': ['prune', 'mow', 'bed_'],
    'bottles': ['concoct_healing', 'concoct_scorpion', 'drunk_', 'breaks_'],
    'hedge': ['breath_stops', 'hedge'],
    'circle': ['circle', 'lands', 'soul_'],
    'blood': ['blood_rises', 'blood_figure', 'blood_double', 'corpse_rises', 'armour', 'life_burning', 'burns_itself'],
    'words': ['evil_word', 'word_', 'black_flame', 'new_life', 'command'],
    'sower': ['seed_', 'carries_', 'born', 'sprig', 'grown_up', 'child_falls', 'thornling'],
    'heart': ['second_heart', 'heart_takes', 'tree_listens', 'nest', 'harvest', 'torn_out'],
    'given': ['bestow', 'blooms', 'surgery', 'stands_on', 'merge', 'teem'],
    'shared': ['shared_'],
    'first_person_1': ['life_drawn:3,6:480x270@you', 'blood_pays:4,10@you', 'intimidate:6,30@you', 'cowed_you:14@you', 'merciless:2,4,6@you', 'merciless_hard:3,5@you', 'shield:10,36@you', 'shakedown:14@you', 'exit:4@you', 'prune:4,7,12@you', 'mow:3,5,7,9@you'],
    'first_person_2': ['bed_red_poppy:60:480x270@you', 'concoct_healing_agent:12,28@you', 'drunk_healing_agent:8,20@you', 'drunk_berserk_agent:20@you', 'breaks_healing_agent:8@you', 'breath_stops_you:12,30@you', 'hedge:50@you', 'circle:10,150@you', 'lands:10,40,90@you',
                       'soul_gone:4,10@you', 'soul_comes:4,10@you', 'blood_rises:14@you'],
    'first_person_3': ['armour:6,40,84:480x270@you', 'life_burning_you:20@you', 'burns_itself:6,60@you', 'evil_word:4,9,18@you', 'word_you:20@you', 'black_flame:3,20@you', 'black_flame_leaps:4,30@you', 'new_life:14,30,50,60@you', 'command:6,30@you'],
    'first_person_4': ['seed_flies:4:480x270@you', 'carries_you:12@you', 'heart_takes_you:8,28@you', 'nest:120@you', 'harvest:10,24@you', 'bestow_yourself:12,30@you', 'blooms:30@you', 'surgery_friend:14,30@you', 'surgery_foe:42,54@you', 'stands_on_you:30@you',
                       'merge:8,40,86@you', 'teem:30,60@you'],
}
SHEETS.update({f'higher_{k}': v for k, v in {                          # keys 5 and 6 (B7)
    'shriek': ['shriek', 'everywhere_shriek', 'deadly_shriek', 'cracks_of'], 'curse_wings': ['curse', 'wings', 'feathers'], 'summons_1': ['summon_devil', 'summon_evil_spirit', 'summon_wraith'],
    'summons_2': ['summon_star_spawn', 'summon_demons', 'possessed', 'star_lifts'], 'egg': ['egg_'], 'paramita_1': ['paramita_wilderness', 'paramita_orchard', 'paramita_underworld'], 'paramita_2': ['paramita_black_lake', 'paramita_eyrie'],
    'paramita_3': ['pulled_in', 'dead_rise', 'death_knight', 'orchard_egg', 'underworld_takes', 'dragged', 'eyrie_feather'], 'madame': ['carriage', 'pomelo', 'graves_open', 'revenant', 'friend_rises'],
    'mother': ['conceives', 'goes_out', 'god_'], 'cries_1': ['cry_sun', 'cry_storm', 'cry_winter', 'cry_night', 'cry_grave'], 'cries_2': ['cry_war', 'cry_stars', 'cry_fate', 'cry_mind'], 'passives': ['shed', 'carried_on'],
    'first_person_1': ['shriek:12,32,36,42:480x270@you', 'everywhere_shriek:4@you', 'curse:12@you', 'wings:6,10,30@you', 'feathers:4,10@you', 'summon_devil:30@you', 'possessed_you:12@you', 'egg_hatches:246@you'],
    'first_person_2': ['paramita_wilderness:8,18,30,44,110,254:480x270@you', 'paramita_orchard:110@you', 'paramita_underworld:110@you', 'paramita_black_lake:110@you', 'paramita_eyrie:110@you', 'carriage:14@you', 'pomelo:10,16,60@you'],
    'first_person_3': ['conceives:30,54:480x270@you', 'god_sun:30@you', 'god_mind:30@you', 'cry_sun:22,48@you', 'cry_storm:48@you', 'cry_winter:48@you', 'cry_night:48@you', 'cry_grave:48@you', 'cry_war:48@you', 'cry_stars:62@you', 'cry_fate:48@you', 'cry_mind:62@you', 'shed:14@you', 'carried_on:14@you']}.items()})
SHEETS.update({f'highest_{k}': v for k, v in {                         # key 7 (C4)
    'pillar': ['pillar:6,14,20,23,26,32,60,150,275,290,300,330:480x400'], 'reality': ['only_real', 'spirit_wakes', 'armour_closes'], 'weapons': ['arms_itself', 'weapon_learns'],
    'giants_1': ['giant_stone', 'giant_earth', 'giant_metal'], 'giants_2': ['giant_ice', 'giant_wood'], 'laws': ['law_'], 'life_1': ['proliferates', 'twin', 'overgrows'], 'life_2': ['revokes', 'revoked_partly', 'truly_rises', 'another_self', 'self_sleeps'],
    'sin_1': ['attacks_live', 'sword_bites', 'original_sin'], 'sin_2': ['sins', 'sin_takes_'], 'creatures': ['creature_'], 'unborn': ['unborn', 'unborn_breaks'],
    'universe': ['universe:5,40,100,160,220,262,284,292,300,312,330:480x400', 'universe_hurt:52,55'], 'universe_born': ['universe_born:62,66,69,72,78,90,96,102,110,130,170,250:480x400', 'newborn'],
    'first_person_1': ['pillar:14,23,60:480x270@you', 'spirit_wakes:20@you', 'giant_stone:40@you', 'arms_itself:26,40@you', 'weapon_learns:43,70@you', 'proliferates:14,30@you', 'attacks_live:20,46,60@you', 'original_sin:10,60@you'],
    'first_person_2': ['universe:40,200:480x270@you', 'universe_born:65,72,90,100,112,150,250@you']}.items()})
# the Mythical Forms (NAME_flies, NAME_walks: they go, on the spot, from tick 90 on)
SHEETS.update({f'forms_{k}': v for k, v in {
    '4': ['form_4:8,20,32,44,120,206,214,224:640x640', 'form_4_flies:80,98,104,109,114'], '3': ['form_3:8,20,32,44,120,206,214,224:640x640', 'form_3_flies:80,98,104,109,114'],
    '2': ['form_2:6,20,32,46,58,120:640x640', 'form_2_walks:104,112,120', 'form_2:206,216,226'], '1': ['form_1:8,28,42,56,72,130,208,220,240:640x640'],
    '0': ['form_0:6,18,28,46,110,150,216,228,238,256,308,318:640x640'], 'seed_falls': ['seed_falls:65,68,72,76,79,84:640x420'],
    'first_person': ['form_4:30,120:640x360@you', 'form_4_flies:104,109@you', 'form_3:120@you', 'form_2:30,120@you', 'form_1:60,120@you', 'form_0:20,120,230@you', 'seed_falls:66,72@you']}.items()})
# whoever wears one is as large as it is (SHAPES in PrimogenitorForms.java)
TALL = {'form_4': 8, 'form_3': 8, 'form_2': 12, 'form_1': 9, 'form_0': 12, 'seed_falls': 8}
theirs.EYES.update({name: high * .9 for name, high in TALL.items()})
# creatures that have a step walk on the spot
_STEPS = ' @Override public Vec3 getDeltaMovement() { return System.getenv("STAND") != null ? Vec3.ZERO : new Vec3(0, 0, .1); }'
_HELD = ' @Override public net.minecraft.world.item.ItemStack getMainHandItem() { return net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.Reel.sword(); }'
_STEPS += _HELD                                                        # and all hold a sword (key 7 takes it from them: LooseItem in film/stubs)
TRUNK = ('merge', 'tree_')                                             # these play on a trunk: a post of bark, 3 blocks high, 2 blocks ahead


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
        world = f.read().replace(' @Override public RandomSource getRandom()', theirs._WORLD, 1).replace('    static String v(Vec3 a)', theirs._VEIL, 1).replace('if (p instanceof ModelFx m) {', theirs._KEYS, 1)
    world = world.replace('scalable(0.9f, 1.4f)', 'scalable(0.9f, 0.9f)', 1).replace('"eyeHeight", 1.3f', '"eyeHeight", 0.77f', 1)   # a pig as the game has it
    for made in ('Who() { super(null, null, null, null); }', 'Beast() { super(null, null); }'):
        world = world.replace(made, made + _STEPS, 1)
    with open(os.path.join(pretend, 'Film.java'), 'w') as f:
        f.write(world)
    stub, tails = 'net/lukario/circleofinevitability/combat/', os.path.join(HERE, '../tail_devourer/film/stubs')
    files = [os.path.join(pretend, 'Film.java'), os.path.join(THEIRS, 'film/stubs', stub + 'Later.java'), *[os.path.join(tails, stub + n + '.java') for n in ('Spells', 'FogVeil')],
             os.path.join(THEIRS, 'film/stubs', stub.replace('combat', 'status') + 'HiddenBody.java'), os.path.join(tails, stub.replace('combat', 'status') + 'GiantForm.java'), os.path.join(HERE, 'film/java/Reel.java'), *[os.path.join(film.JAVA, s + '.java') for s in SOURCES]]
    files = [f for f in files if not f.endswith('FogVeil.java')] + [os.path.join(HERE, 'film/stubs', stub + n + '.java') for n in ('FogVeil', 'LooseItem')]
    for command in ([tool + 'javac', '-nowarn', '-proc:none', '-encoding', 'UTF-8', '-cp', path, '-d', out, *files],
                    [tool + 'java', '--enable-native-access=ALL-UNNAMED', '-cp', out + os.pathsep + path, REEL, folder, *names]):
        done = subprocess.run(command, env=env, cwd=folder, capture_output=True, text=True)
        print('\n'.join(s for s in done.stdout.splitlines() if 'WARN' not in s))
        if done.returncode:
            raise SystemExit(done.stderr)


class Trunk:
    """What the ears and the door are on."""

    def faces(self):
        bark = np.asarray(Image.open(os.path.join(film.JAVA, '../../../../resources/assets/circle_of_inevitability/textures/model_fx/chaos_primogenitor/bark_skin.png')).convert('RGBA')).astype(np.float32) / 255
        x0, x1, z0, z1 = -1, 0, 2, 3
        for (ax, az), (bx, bz), light in (((x0, z0), (x1, z0), .8), ((x1, z1), (x0, z1), .7), ((x1, z0), (x1, z1), .6), ((x0, z1), (x0, z0), .66)):
            for y in range(3):
                yield np.array([(ax, y + 1, az), (bx, y + 1, bz), (ax, y, az)], float), np.array([0, 0, 1, 1.]), bark, np.array([light] * 3 + [1], np.float32), False


_strip, _scene = film.strip, film.scene
_frame = film.frame


def frame(sent, now, eye, target, size, fov, who, bodies):
    """What hangs on a loose item (LooseItem in film/stubs) goes where that item is; a sky hangs round whoever looks (the camera is body 9)."""
    ways, seen = {}, []
    for e in sent:
        if e['kind'] == 'move' and e['tag'].startswith('loose_') and e['t'] <= now:
            ways[int(e['tag'][6:])] = e['at']
    for e in sent:
        on = e.get('follow', -1)
        if e['kind'] == 'model' and (on in ways or on == 9):
            at = ways[on] if on in ways else [eye[0], eye[1] - 1.62, eye[2]]
            e = {**e, 'follow': -1, 'at': [a + b for a, b in zip(at, e['offset'])]}
        elif e['kind'] == 'clear' and (on in ways or on == 9):
            e = {**e, 'follow': -1}
        seen.append(e)
    return _frame(seen, now, eye, target, size, fov, who, bodies)


film.frame = frame
film.HIGH['pig'] = .9                                                  # a pig as the game has it (theirs is 1.4 high)


def strip(folder, name, *more, **even):
    def scene(items, *a, **k):
        if 'LOOK' in os.environ and a[0][0] == a[0][2] == 0:           # LOOK=60: one's own eyes look up by so many degrees
            a = (a[0], (0, a[0][1] + 5 * math.tan(math.radians(float(os.environ['LOOK']))), 5), *a[2:])
        return _scene([Trunk(), *items] if name.startswith(TRUNK) else items, *a, **k)
    film.scene = scene
    high = film.HIGH['player']
    film.HIGH['player'] = next((t for n, t in TALL.items() if name.startswith(n)), high)
    try:
        return _strip(folder, name, *more, **even)
    finally:
        film.scene = _scene
        film.HIGH['player'] = high


film.play, film.SHEETS, film.strip = play, SHEETS, strip


def main(out, *names):
    """All sheets, or with names only what begins so (sheets that begin so, or displays)."""
    os.makedirs(out, exist_ok=True)
    wanted = {k: v for k, v in SHEETS.items() if any(k == n or k.startswith(n + "_") for n in names)} if names else SHEETS
    with tempfile.TemporaryDirectory() as folder:
        play(folder, *([] if not names else names if not wanted else {re.split('[:@]', one)[0] for v in wanted.values() for one in v}))
        if names and not wanted:
            film.sheet(folder, os.path.join(out, 'scenes_some.png'), names)
        for name, some in wanted.items():
            film.sheet(folder, os.path.join(out, f'scenes_{name}.png'), some)


if __name__ == '__main__':
    with tempfile.TemporaryDirectory() as here:
        play(here, *[re.split('[:@]', n)[0] for n in sys.argv[2:]])
        film.sheet(here, sys.argv[1], sys.argv[2:])
