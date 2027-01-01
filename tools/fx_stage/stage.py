"""A stage for looks: plays a class of looks (FateSpindleFx, ...) without Minecraft, tick by tick, says what every moment sends, and draws it.

    python3 tools/fx_stage/stage.py                              plays every moment of the preview class (/spindlefx) and says what each sent
    python3 tools/fx_stage/stage.py web tangled                  only these
    python3 tools/fx_stage/stage.py --draw out.png web@34 unsealed@18:front unsealed@18:own      draws a moment so many ticks after it began, seen from ...
    python3 tools/fx_stage/stage.py --tests                      runs the looks' own game tests on it
    python3 tools/fx_stage/stage.py --play spirit_moves ...      the same with another class of PLAYS

The real sources are compiled (the class, its preview, ModelFx, SlashFx, ParticleFx, ParticleShapes, SpellFx, Later, Showing...); around them stand the
few bits of Minecraft they touch, made of nothing (stand_ins.txt). So it finds what throws, what is sent and never taken away, a sound that is not
there, too many keys, what stands in the bearer's eyes; and draw.py shows how it looks with the real models and textures. It does not know
whether a call exists in the real game, how a client blends and sorts, or anything the looks do not touch themselves. It is flat ground with
one player, who looks to the south, and three zombies before them.

Needs a JDK (javac), Python 3 with numpy and Pillow. Works in /tmp/fx_stage. To play another class of looks, describe it in PLAYS. From
Python: board(play, [(moment, tick, camera), ...], columns, size) is a picture; see tools/model_gen/fate_spindle/scenes.py.
"""
import json
import os
import re
import shutil
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
JAVA = os.path.join(HERE, '../../src/main/java/')
MOD = 'net/lukario/circleofinevitability/'
WORK = '/tmp/fx_stage'

SPINDLE = MOD + 'item/artifacts/uniqueness/fate_spindle/'
EDICT = MOD + 'blasphemy_slate/beyonder_characteristics/eternal_edict/'
FORGE = MOD + 'item/spirit_forge/'
PLAYER = 'net.minecraft.world.entity.player.Player player'
LIVING = 'net.minecraft.world.entity.LivingEntity one'

# preview: the class with SHOWS. tests: its game tests. sources: compiled as they are, beside what every look needs. sounds: the group in ModSounds
# it plays from. others: groups whose names are not checked. named: classes that draw on the client: a call of them is only written down.
# values: classes of which only this is needed.
PLAYS = {
    'fate_spindle': {
        'preview': SPINDLE + 'FateSpindleFxPreview', 'looks': SPINDLE + 'FateSpindleFx', 'tests': SPINDLE + 'FateSpindleFxGameTests',
        'sources': [EDICT + 'EternalEdictFx', EDICT + 'EternalEdictFxHigher', EDICT + 'EternalEdictFxHighest', EDICT + 'EternalEdictLooks'],
        'sounds': 'FATE_SPINDLE', 'others': ['BLADE_OF_FATE'],
        'over': 'FateSpindleFx.ended(you); FateSpindleFx.onFateSpindleFxServerStops(null);',
        'named': {
            SPINDLE + 'SpindleLadies': ['stand()', 'leave()', 'leads(int a, int b)', 'works(int a, int b, int c)', 'roundTurns(int a)', 'clear()'],
            SPINDLE + 'SpindleRiver': ['begin(double a)', 'flow(net.minecraft.world.phys.Vec3 a)', f'takes({LIVING})', f'heals({LIVING})', 'end()'],
            SPINDLE + 'SpindleEdictWords': ['speak(int a, String b, double c, int d, boolean e)', f'struck({LIVING})', 'ends(int a)', 'binds()'],
            SPINDLE + 'SpindleBladeLook': ['inHand()', f'swings({LIVING})', 'away()'],
            SPINDLE + 'FateSpindleLook': ['mark()'],
        },
        'values': {
            SPINDLE + 'FateSpindle': 'public static boolean isSpindle(net.minecraft.world.item.ItemStack stack) { return false; }',
            SPINDLE + 'SpindleTuning': 'public static final int[] GRAND_MOVEMENTS = {40, 100, 160, 240};',
        },
    },
    'spirit_moves': {
        'preview': FORGE + 'SpiritMoveFxPreview', 'looks': FORGE + 'SpiritMoveFx', 'tests': None,
        'sources': [FORGE + c for c in ('ChainTrails', 'WeaponType', 'Hilt', 'IngotTier', 'SpiritForgeSounds')]
                   + [FORGE + 'swing/' + f[:-5] for f in sorted(os.listdir(JAVA + FORGE + 'swing'))],
        'sounds': 'SPIRIT_FORGE', 'others': [],
        'over': '', 'named': {},
        'values': {
            FORGE + 'SpiritWeapons': 'public static ForgedWeapon of(net.minecraft.world.item.ItemStack stack) { return new ForgedWeapon(WeaponType.SPEAR, 5, true); }',
            FORGE + 'ForgedWeapon': 'private final WeaponType type; private final int sequence; private final boolean awake;'
                                    ' public ForgedWeapon(WeaponType type, int sequence, boolean awake) { this.type = type; this.sequence = sequence; this.awake = awake; }'
                                    ' public ForgedWeapon(WeaponType type, int sequence, Object quality, Object temper, Hilt hilt, String maker, String name, boolean awake) { this(type, sequence, awake); }'
                                    ' public WeaponType type() { return type; } public int sequence() { return sequence; } public boolean awake() { return awake; }'
                                    ' public record Temper(String pathway, int sequence) {} public java.util.Optional<Temper> temper() { return java.util.Optional.empty(); }'
                                    ' public Hilt hilt() { return Hilt.LEATHER; } public IngotTier tier() { return IngotTier.of(sequence); }',
            FORGE + 'Quality': 'public static final Quality SOUND = new Quality();',
            FORGE + 'AttackChains': None,
        },
    },
}
ALWAYS = [MOD + f for f in ('particles/fx/ParticleShapes', 'combat/SpellFx', 'combat/Later', 'combat/Showing')]


def read(name):
    with open(os.path.join(JAVA, name + '.java')) as f:
        return f.read()


def put(name, text):
    path = os.path.join(WORK, 'src', name + '.java')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        f.write(text)


def package(name):
    return os.path.dirname(name).replace('/', '.')


def build(play, tests=False):
    """Puts the sources and what stands in for the rest into WORK and compiles them."""
    what = PLAYS[play]
    shutil.rmtree(WORK, ignore_errors=True)
    os.makedirs(WORK + '/shots')
    with open(os.path.join(HERE, 'stand_ins.txt')) as f:
        for part in f.read().split('\n== ')[1:]:
            name, text = part.split('\n', 1)
            put(name.replace('.', '/'), f'package {name.rsplit(".", 1)[0]};\n{text}')
    for name in ('ModelFx', 'SlashFx', 'ParticleFx'):                                              # (all but how they are sent)
        text = read(MOD + 'particles/fx/' + name)
        text = text[:text.index('// ---------- saving / networking')] + '}\n'
        put(MOD + 'particles/fx/' + name, re.sub(r'import (com\.mojang|net\.minecraft\.network)[^\n]*\n', '', text))
    for name in ALWAYS + what['sources'] + [what['looks']] + ([what['tests']] if tests else []):
        put(name, read(name))
    for name, calls in what['named'].items():
        short = os.path.basename(name)
        body = ''.join('    public static void {}({}{}) {{ stage.Stage.call("{}.{}"); }}\n'.format(c.split('(')[0], PLAYER, ', ' + c.split('(', 1)[1][:-1] if not c.endswith('()') else '', short, c.split('(')[0]) for c in calls)
        put(name, f'package {package(name)};\npublic class {short} {{\n{body}}}\n')
    for name, body in what['values'].items():
        if body is None:                                                                            # the table of the chains, without what swings them
            text = read(name)
            body = text[text.index('    public record Step('):text.index('        SpiritWeapons.chainsLeadSwings')] + '    }'
            put(name, f'package {package(name)};\nimport java.util.*;\npublic class {os.path.basename(name)} {{ {body} }}\n')
            continue
        put(name, f'package {package(name)};\npublic class {os.path.basename(name)} {{ {body} }}\n')

    # the shows of the preview class, without its command
    text = read(what['preview'])
    shows = text[text.index('    @FunctionalInterface'):text.index('    private static List<String> names()')]
    shows = re.sub(r'private (interface Play|record Show|static final List<Show> SHOWS)', r'public \1', shows)
    shows = re.sub(r'new ArrayList<>\(you\.level\(\)\.getEntitiesOfClass.*?\)\);', 'new ArrayList<>(Stage.foes);', shows)
    imports = [line for line in re.findall(r'^import [^\n]+;', text, re.M) if not re.search(r'brigadier|commands|\.chat\.|minecraftforge|SpindleTuning', line)]
    put('stage/Shows', 'package stage;\n' + '\n'.join(imports) + f'\nimport {package(what["looks"])}.*;\npublic final class Shows {{\n{shows}\n    static void over(ServerPlayer you) {{ {what["over"]} }}\n}}\n')

    # the sounds that are registered: another name is reported
    text = read(MOD + 'sounds/ModSounds')
    whole = re.search(rf'{what["sounds"]} = allOf\("(\w+)"\)', text)
    if whole:
        with open(os.path.join(HERE, '../../src/main/resources/assets/circle_of_inevitability/sounds.json')) as f:
            names = [key.split('.', 1)[1] for key in json.load(f) if key.startswith(whole.group(1) + '.')]
    else:
        at = text.index(f'{what["sounds"]} = group("')
        names = re.findall(r'"([a-z_0-9]+)"', text[at:text.index(');', at)])[1:]
    put(MOD + 'sounds/ModSounds', f'''package {package(MOD + "sounds/ModSounds")};
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.RegistryObject;
import java.util.*;
public class ModSounds {{
    static class Group extends HashMap<String, RegistryObject<SoundEvent>> {{
        private final boolean any;
        Group(boolean any, String... names) {{ this.any = any; for (String n : names) put(n, new RegistryObject<>(new SoundEvent(n))); }}
        public RegistryObject<SoundEvent> get(Object name) {{
            if (!any && !containsKey(name)) System.out.println("NO SUCH SOUND " + name);
            return any ? new RegistryObject<>(new SoundEvent("" + name)) : super.get(name);
        }}
    }}
    public static final Map<String, RegistryObject<SoundEvent>> {what["sounds"]} = new Group(false, {", ".join(f'"{n}"' for n in names)});
    {"public static final Map<String, RegistryObject<SoundEvent>> " + ", ".join(o + " = new Group(true)" for o in what["others"]) + ";" if what["others"] else ""}
}}
''')
    for name in ('Stage', 'Run') + (('Tests',) if tests else ()):
        shutil.copy(os.path.join(HERE, name + '.java'), WORK + '/src/stage/')
    files = [os.path.join(d, f) for d, _, all_ in os.walk(WORK + '/src') for f in all_]
    done = subprocess.run(['javac', '-nowarn', '-d', WORK + '/classes', *files], capture_output=True, text=True)
    if done.returncode:
        sys.exit(done.stderr)


def run(main, *args):
    done = subprocess.run(['java', '-cp', WORK + '/classes', main, *args], capture_output=True, text=True)
    if done.returncode:
        sys.exit(done.stdout + done.stderr)
    return done.stdout


def shots(wants):
    """[(moment, tick), ...] -> what there is to see at each, for draw.scene. (build first)"""
    ticks = {}
    for name, tick in wants:
        ticks.setdefault(name, set()).add(tick)
    out = run('stage.Run', WORK + '/shots', *(f'{name}@{",".join(map(str, sorted(t)))}' for name, t in ticks.items()))
    if 'ERROR' in out or 'NO SUCH' in out:
        print(out)
    seen = []
    for name, tick in wants:
        path = f'{WORK}/shots/{name}_{tick}.json'
        if not os.path.exists(path):
            sys.exit(f'{name} has no tick {tick}, or there is no such moment')
        with open(path) as f:
            seen.append(json.load(f))
    return seen


def board(play, wants, columns=4, size=(480, 360)):
    """A picture of many: wants is [(moment, tick, camera), ...], a camera one of draw.CAMERAS or its own dict(eye=, target=, ...)."""
    import draw
    build(play)
    pictures = [draw.scene(shot, size=size, **(draw.CAMERAS[camera] if isinstance(camera, str) else camera)) for shot, (_, _, camera) in zip(shots([w[:2] for w in wants]), wants)]
    return draw.sheet(pictures, [f'{name}, tick {tick}' for name, tick, _ in wants], columns)


def main(args):
    play = 'fate_spindle'
    if '--play' in args:
        at = args.index('--play')
        play = args[at + 1]
        args = args[:at] + args[at + 2:]
    if '--tests' in args:
        build(play, tests=True)
        print(run('stage.Tests', PLAYS[play]['tests'].replace('/', '.')))
    elif '--draw' in args:
        at = args.index('--draw')
        wants = []
        for one in args[at + 2:]:
            name, tick, camera = re.fullmatch(r'(\w+)@(\d+)(?::(\w+))?', one).groups()
            wants.append((name, int(tick), camera or 'side'))
        board(play, wants, min(4, len(wants))).save(args[at + 1])
    else:
        build(play)
        print(run('stage.Run', WORK + '/shots', *args))


if __name__ == '__main__':
    main(sys.argv[1:])
