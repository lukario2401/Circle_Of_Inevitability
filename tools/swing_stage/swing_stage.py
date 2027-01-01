"""A stage for swings: shows an attack animation in first and third person, with its trail, without Minecraft.

    python3 tools/swing_stage/swing_stage.py sheet out.png horizontal stab              pictures of these swings, one block each:
                                                                                         first person, then the player from the front, the side, behind
    python3 tools/swing_stage/swing_stage.py sheet out.png spirit_sword_1 --ticks 1,2,3,4,6 --views first,side --size 300
    python3 tools/swing_stage/swing_stage.py all out/                                    swings_<weapon>.png of every spirit weapon's chain
    python3 tools/swing_stage/swing_stage.py check spirit_spear_1                        where the blade is in every tick, and how far the other hand is off the shaft
    python3 tools/swing_stage/swing_stage.py aim first 0 .5 1  -1 0 0                    the itemRot(...) that lays the blade that way, its edge the other way
    python3 tools/swing_stage/swing_stage.py aim hold -40 30 -20  0 0 1  -1 0 0          the hold(...) for it, with arm(-40, 30) and body(-20)
    python3 tools/swing_stage/swing_stage.py aim thrust rapier -.1 .1 -.2  0 0  -1 -.5 0 a thrust: the itemRot(...) with which, from item(-.1, .1, -.2), the tip is seen
                                                                                         at 0, 0 (the crosshair; 1 = the edge of the screen)
    python3 tools/swing_stage/swing_stage.py aim off scythe -62 -16 4  60 0 -84  -14 -7  the off(...) that puts the other fist on the shaft 7 to 14 pixels below the
                                                                                         main one, with arm(-62, -16), body(4), hold(60, 0, -84)
    python3 tools/swing_stage/swing_stage.py offsets                                     prints how far from the fist each model is held at rest (FirstPersonSwing.restOffset)
    python3 tools/swing_stage/swing_stage.py count                                       how many slashes and particles every step sends
    python3 tools/swing_stage/swing_stage.py test                                        runs tools/tests/SpiritForgeSwingsTest.java

Options of sheet and all: --weapon sword (what is held; else guessed from the id), --plain (no trail), --asleep, --sequence 5, --left (left handed),
--temper "Red Priest" (its particles), --bare (no weapon in the hand), --look 20 (first person, looking so far down), and the views 'down' (first person, looking at
your feet) and 'high' (from above behind),
--alone (from rest; else a step of a chain starts where the step before it was interrupted), --close (third person from nearer), --stand-in.

The green frame is the impact. The real SwingAnimation classes are compiled and asked for their poses, and the real ChainTrails for its trails (with the
stand-ins of tools/fx_stage), so nothing here is a copy of the numbers. What is a copy is how the game places things: FirstPersonSwing.applyItemTransform,
ThirdPersonSwing.applyTransform, vanilla's ItemInHandLayer and item/handheld.json, SlashParticle.render; see render.py. Weapons are the mod's own models when
models/item/spirit_<weapon>.json exists, until then boxes of the planned size. Needs a JDK (javac), Python 3, numpy and Pillow. Works in /tmp/swing_stage.

Ways in 'aim': x = the player's right, y = up, z = forward.
"""
import glob
import json
import math
import os
import re
import shutil
import subprocess
import sys
from multiprocessing import Pool

import numpy as np
from PIL import Image, ImageDraw

import render as R

HERE = os.path.dirname(os.path.abspath(__file__))
JAVA = os.path.join(HERE, '../../src/main/java/')
MOD = 'net/lukario/circleofinevitability/'
WORK = os.environ.get('SWING_STAGE', '/tmp/swing_stage')                                           # (its own folder for each of several at once)
# the steps of each chain and the tick its blow lands (AttackChains), and how soon the next one can begin (20 / hits per second)
CHAINS = {'dagger': ([2] * 5, 7.1), 'sword': ([3, 3, 3, 4], 12.5), 'rapier': ([2] * 3, 9.1), 'katana': ([2, 3, 3, 3], 14.3), 'scythe': ([6] * 3, 22.2), 'spear': ([4, 4, 4, 5], 18.2)}
# the signature moves: the weapon, the tick that matters (green), from and until when it is in the hand (the thrown spear)
MOVES = {'spirit_move_dagger': ('dagger', 2, 0, 99), 'spirit_move_sword': ('sword', 5, 0, 99), 'spirit_move_rapier': ('rapier', 12, 0, 99), 'spirit_move_katana': ('katana', 5.5, 0, 99),
         'spirit_move_scythe': ('scythe', 14, 0, 99), 'spirit_move_spear': ('spear', 5, 0, 5), 'spirit_move_spear_catch': ('spear', 2, 2, 99)}
NAMES = ('item_x item_y item_z item_pitch item_yaw item_roll item_scale arm_pitch arm_yaw arm_roll body hold_pitch hold_yaw hold_roll off_pitch off_yaw off_roll weight').split()
VIEWS = {'front': ((2.3, 2.1, 6.2), (0, 1.02, .35)), 'side': ((-6.6, 1.7, .75), (0, 1.02, .75)), 'back': ((1.1, 2.4, -6.1), (0, 1.02, .5)),
         'high': ((3.4, 4.6, -4.2), (0, .7, .7))}


# ---------- asking the mod's own classes

def _put(name, text):
    path = os.path.join(WORK, 'src', name + '.java')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        f.write(text)


def _read(name):
    with open(os.path.join(JAVA, name + '.java')) as f:
        return f.read()


def _compile(files, out):
    done = subprocess.run(['javac', '-nowarn', '-d', f'{WORK}/{out}', '-sourcepath', f'{WORK}/none', *files], capture_output=True, text=True)
    if done.returncode:
        sys.exit(done.stderr)


def _ask(out, main, lines):
    done = subprocess.run(['java', '-cp', f'{WORK}/{out}', main], input='\n'.join(lines) + '\n', capture_output=True, text=True)
    if done.returncode:
        sys.exit(done.stdout + done.stderr)
    return [json.loads(line) for line in done.stdout.splitlines() if line.startswith('{')]


def build():
    shutil.rmtree(WORK, ignore_errors=True)
    os.makedirs(WORK)
    animation = MOD + 'client/animation/'
    package = animation[:-1].replace('/', '.')
    names = ['SwingAnimation', 'SwingAnimations'] + [os.path.basename(f)[:-5] for f in glob.glob(os.path.join(JAVA, animation, '*Swings.java'))]
    for name in names:
        _put(animation + name, _read(animation + name))
    _put(animation + 'SwingTuning', f'package {package};\npublic class SwingTuning {{\n    static SwingAnimation override(String id) {{ return null; }}\n'
         '    static java.util.Set<String> ids() { return java.util.Set.of(); }\n}\n')
    late = ' '.join(f'{n}.registerAll();' for n in names[2:])                                       # (also those not yet linked in SwingAnimations)
    _put(animation + 'StageDoor', f'package {package};\npublic class StageDoor {{ public static void open() {{ {late} }} }}\n')
    _put('stage/SwingDump', open(os.path.join(HERE, 'SwingDump.java')).read())
    _compile([os.path.join(d, f) for d, _, fs in os.walk(WORK + '/src') for f in fs], 'swings')


def build_trails():
    forge = MOD + 'item/spirit_forge/'
    if not os.path.exists(os.path.join(JAVA, forge + 'ChainTrails.java')):
        return False
    shutil.rmtree(WORK + '/src', ignore_errors=True)
    with open(os.path.join(HERE, '../fx_stage/stand_ins.txt')) as f:
        for part in f.read().split('\n== ')[1:]:
            name, text = part.split('\n', 1)
            if not re.search(r'TestKit|EternalEdict|ModSounds|GameTest', name):
                _put(name.replace('.', '/'), f'package {name.rsplit(".", 1)[0]};\n{text}')
    for name in ('ModelFx', 'SlashFx', 'ParticleFx'):                                               # (all but how they are sent)
        text = _read(MOD + 'particles/fx/' + name)
        text = text[:text.index('// ---------- saving / networking')] + '}\n'
        _put(MOD + 'particles/fx/' + name, re.sub(r'import (com\.mojang|net\.minecraft\.network)[^\n]*\n', '', text))
    for name in (MOD + 'particles/fx/ParticleShapes', forge + 'WeaponType', forge + 'TemperColours', forge + 'ChainTrails', *(forge + 'swing/' + os.path.basename(f)[:-5] for f in glob.glob(os.path.join(JAVA, forge, 'swing/*.java')))):
        _put(name, _read(name))
    _put(forge + 'AttackChains', f'package {forge[:-1].replace("/", ".")};\npublic class AttackChains {{ public static final java.util.Map<WeaponType, java.util.List<Integer>> CHAINS = java.util.Map.of('
         + ', '.join(f'WeaponType.{w.upper()}, java.util.List.of({", ".join(map(str, c[0]))})' for w, c in CHAINS.items()) + '); }\n')
    _put(forge + 'ForgedWeapon', f'package {forge[:-1].replace("/", ".")};\npublic record ForgedWeapon(WeaponType type, int sequence, java.util.Optional<Temper> temper, boolean awake) {{\n    public record Temper(String pathway, int sequence) {{}}\n}}\n')
    _put('stage/Stage', '''package stage;
import net.minecraft.world.phys.Vec3;
public class Stage {
    public static int errors;
    public static void particle(Object level, Object viewer, Object what, Vec3 at, Vec3 speed) { TrailDump.sent(what, at, speed); }
    public static void sound(Object level, String name) {}
    public static void packet(Object to, Object packet) {}
    public static java.util.List<net.minecraft.world.entity.LivingEntity> foes = new java.util.ArrayList<>();
    public static void screen(Object p, String name, String picture, int ticks) {}
}
''')
    _put(MOD + 'combat/Later', f'package {(MOD + "combat").replace("/", ".")};\npublic class Later {{\n'
         '    public static void run(Object level, int ticks, Runnable then) { int t = Math.max(0, ticks); stage.TrailDump.later += t; then.run(); stage.TrailDump.later -= t; }\n}\n')
    _put('stage/TrailDump', open(os.path.join(HERE, 'TrailDump.java')).read())
    _compile([os.path.join(d, f) for d, _, fs in os.walk(WORK + '/src') for f in fs], 'trails')
    return True


def globals_():
    text = _read(MOD + 'client/animation/SwingAnimations')
    return [float(re.search(rf'float FIRST_PERSON_{n} = (-?[\d.]+)f', text).group(1)) for n in ('OFFSET_X', 'OFFSET_Y', 'OFFSET_Z', 'SCALE')]


def pose(values):
    p = dict(zip(NAMES, values))
    get = lambda name: [p[f'{name}_{k}'] for k in ('pitch', 'yaw', 'roll')]
    return dict(item=[p['item_x'], p['item_y'], p['item_z']], rot=get('item'), scale=p['item_scale'], arm=get('arm'), body=p['body'], hold=get('hold'), off=get('off'), weight=p['weight'])


def chain_of(name):
    """(weapon, step from 0) of a swing of a chain, or None."""
    found = re.fullmatch(r'spirit_([a-z]+)_(\d)', name)
    return (found.group(1), int(found.group(2)) - 1) if found and found.group(1) in CHAINS else None


def poses(wants, alone=False):
    """[(swing id, [ticks])] -> [{ticks, poses}], a step of a chain blended out of the step before it."""
    lines = []
    for name, ticks in wants:
        line, chain = f'{name};' + ','.join(f'{t:g}' for t in ticks), chain_of(name)
        if chain and chain[1] and not alone:
            line += f';spirit_{chain[0]}_{chain[1]};{CHAINS[chain[0]][1]}'
        lines.append(line)
    spot = globals_()
    answers = _ask('swings', 'stage.SwingDump', lines)
    for a in answers:
        if 'error' in a:
            sys.exit(a['error'])
        a['poses'] = [dict(pose(v), **{'global': spot}) for v in a['poses']]
    return answers


def trails(weapon, step, sequence, awake, impact, left, temper=None, what='trail'):
    """What a step sends ('trail'), or what it does where it lands ('impact'; counted from the same beginning)."""
    return _ask('trails', 'stage.TrailDump', [f'{weapon};{step};{sequence};{str(awake).lower()};{impact};{str(left).lower()};{what};{temper or "-"}'])[0]


def count(temper=None):
    """How much each step of each chain sends: slashes and particles of the swing, then of the blow, awake and asleep."""
    build_trails()
    print('step               awake: slashes particles + where it lands    asleep: the same')
    for weapon, (impacts, _) in CHAINS.items():
        for step, impact in enumerate(impacts):
            row = []
            for awake in (True, False):
                a, b = (trails(weapon, step, 5, awake, impact, False, temper, what) for what in ('trail', 'impact'))
                row.append('%7d %6d  + %3d %3d' % (len(a['slashes']), len(a['particles']), len(b['slashes']), len(b['particles'])))
            print(f'{weapon + " " + str(step + 1):12}', *row, sep='      ')


# ---------- pictures

def _dummy(picture, z):
    m = R.move(0, 0, z) @ R.size(1 / 16)
    for low, high, c in (((-4, 0, -2), (4, 12, 2), (.33, .30, .42)), ((-4, 12, -2), (4, 24, 2), (.30, .44, .44)), ((-8, 12, -2), (-4, 24, 2), (.38, .52, .38)),
                         ((4, 12, -2), (8, 24, 2), (.38, .52, .38)), ((-4, 24, -4), (4, 32, 4), (.40, .55, .40))):
        picture.box(m, low, high, c)


def cell(job):
    view, p, weapon, stand_in, (trail, blow), t, reach, width, left, close, held, look = job
    thing = R.Weapon(weapon, stand_in)
    if view in ('first', 'down'):
        down = math.radians({'down': 42}.get(view, look))
        picture = R.Picture(width, round(width * 9 / 16), (0, 1.62, 0), (0, 1.62 - math.sin(down), math.cos(down)), 70)
        picture.ground()
        _dummy(picture, reach * .72)
        R.effects(picture, [trail, blow], t)
        picture.clear_depth()                                                                       # (the hand is drawn over the world)
        if held:
            thing.draw(picture, R.first_person(p, thing, left))
        im = picture.image()
        pen, x, y = ImageDraw.Draw(im), im.width // 2, im.height // 2
        pen.line((x - 4, y, x + 4, y), fill=(255, 255, 255))
        pen.line((x, y - 4, x, y + 4), fill=(255, 255, 255))
        return im
    eye, target = VIEWS[view]
    picture = R.Picture(width, round(width * .8), eye, target, 21 if close else 20 + 3.4 * reach)
    picture.ground()
    if view == 'side' and not close:
        _dummy(picture, reach * .72)
    stance = R.Stance(p, left)
    stance.draw(picture)
    if held:
        thing.draw(picture, stance.item @ thing.place('thirdperson_righthand', left))
    R.effects(picture, [trail, blow] if view == 'side' and not close else [trail], t)
    return picture.image()


def moments(ticks, impact):
    """Ten moments of a swing that say the most."""
    after = (ticks - impact - 2)
    times = [0, impact * .5, impact - .5, impact, impact + .5, impact + 1, impact + 2, impact + 2 + after * .35, impact + 2 + after * .6, impact + 2 + after * .8]
    if impact > 3:
        times[1:3] = [impact * .45, impact * .7, impact - .5]
        times.pop()
    return times


def sheet(names, weapon=None, ticks=None, views=('first', 'front', 'side', 'back'), width=230, plain=False, awake=True, sequence=5, left=False, alone=False, close=False,
          stand_in=False, title=None, temper=None, bare=False, look=0):
    lengths = {a['id']: a for a in poses([(n, [0]) for n in names], True)}
    wants = []
    for name in names:
        chain = chain_of(name)
        impact = CHAINS[chain[0]][0][chain[1]] if chain else MOVES[name][1] if name in MOVES else lengths[name]['keys'][2]
        wants.append((name, ticks or moments(lengths[name]['ticks'], impact), impact, chain))
    answers = poses([w[:2] for w in wants], alone)
    with_trails = not plain and any(w[3] for w in wants) and build_trails()
    jobs, rows = [], []
    for (name, times, impact, chain), answer in zip(wants, answers):
        held = weapon or (chain[0] if chain else MOVES[name][0] if name in MOVES else 'vanilla sword')
        since, until = MOVES[name][2:] if name in MOVES else (0, 99)
        reach = {'dagger': 2, 'rapier': 3.5, 'scythe': 3.5, 'spear': 4.5}.get(held, 3)
        shown = [trails(chain[0], chain[1], sequence, awake, impact, left, temper, what) for what in ('trail', 'impact')] if with_trails and chain else [None, None]
        for view in views:
            rows.append((name, view, times, impact, answer['ticks'], len(jobs)))
            jobs += [(view, p, held, stand_in, shown, t, reach, width, left, close, since <= t <= until and not bare, look) for t, p in zip(times, answer['poses'])]
    with Pool() as pool:
        pictures = pool.map(cell, jobs, chunksize=2)
    columns = max(len(r[2]) for r in rows)
    high = sum(pictures[r[5]].height + 2 + (18 if r[1] == views[0] else 0) for r in rows) + (22 if title else 0)
    out = Image.new('RGB', (columns * (width + 2), high), (24, 25, 29))
    pen, y = ImageDraw.Draw(out), 0
    if title:
        pen.text((6, 5), title, fill=(255, 255, 255))
        y = 22
    for name, view, times, impact, length, first in rows:
        if view == views[0]:
            for i, t in enumerate(times):
                here = abs(t - impact) < 1e-3
                pen.text((i * (width + 2) + 5, y + 4), (f'{name}  ({length} ticks)   ' if i == 0 else '') + (f'IMPACT, tick {t:g}' if here else f'tick {t:.3g}'),
                         fill=(130, 255, 150) if here else (205, 208, 215))
            y += 18
        for i, t in enumerate(times):
            im = pictures[first + i]
            out.paste(im, (i * (width + 2), y))
            if abs(t - impact) < 1e-3:
                pen.rectangle((i * (width + 2), y, i * (width + 2) + width - 1, y + im.height - 1), outline=(90, 255, 120), width=2)
        y += pictures[first].height + 2
    return out


# ---------- numbers

def blade(p, weapon):
    """First person: fist, tip and the edge's way in camera space (x right, y up, z towards you); third person: the same in the player's (x right, y up, z ahead)."""
    thing = R.Weapon(weapon, True)
    flip = np.array([-1, 1, -1]), np.array([-1, 1, 1])
    out = []
    for m, f, eye in ((R.first_person(p, thing), flip[0], (0, 1.62, 0)), (R.Stance(p).item @ thing.place('thirdperson_righthand'), flip[1], (0, 0, 0))):
        fist, tip, edge = R.at(m, 0, 0, 0) - eye, thing.tip(m) - eye, R.at(m, -1, 0, 0) - R.at(m, 0, 0, 0)
        out.append((fist * f, tip * f, edge / np.linalg.norm(edge) * f))
    return out


def off_hand(p, weapon):
    """How far the other fist is from the line of the shaft, in blocks, and where along it (pixels from the main fist)."""
    stance, thing = R.Stance(p), R.Weapon(weapon, True)
    m = stance.item @ thing.place('thirdperson_righthand')
    a, b = R.at(m, 0, 0, 0), R.at(m, 0, 1, 0)
    hand, along = stance.fist(False), (b - a) / np.linalg.norm(b - a)
    k = (hand - a) @ along
    return np.linalg.norm(hand - a - along * k), k / np.linalg.norm(b - a)


def check(names, alone=False):
    for name in names:
        length = poses([(name, [0])], True)[0]['ticks']
        times = [t * .5 for t in range(length * 2 + 1)]
        answer = poses([(name, times)], alone)[0]
        chain = chain_of(name)
        weapon = chain[0] if chain else MOVES[name][0] if name in MOVES else 'vanilla sword'
        print(f'{name}: {length} ticks, keys at {answer["keys"]}')
        print('  tick | first: fist x y, tip x y (1 = edge of the screen, 16:9), tip depth, flat seen | third: blade right up ahead, edge right up ahead | other hand off, along')
        for t, p in zip(times, answer['poses']):
            (f0, t0, e0), (f1, t1, e1) = blade(p, weapon)
            k = math.tan(math.radians(35))
            on = lambda v: (v[0] / -v[2] / k / (16 / 9), v[1] / -v[2] / k) if v[2] < -.05 else (9, 9)
            middle, way = (f0 + t0) / 2, (t0 - f0) / np.linalg.norm(t0 - f0)
            seen = abs(np.cross(way, e0) @ middle) / np.linalg.norm(middle)
            b = (t1 - f1) / np.linalg.norm(t1 - f1)
            gap, along = off_hand(p, weapon)
            print('  %4.1f | %5.2f %5.2f  %5.2f %5.2f  %5.2f  %4.2f | %5.2f %5.2f %5.2f   %5.2f %5.2f %5.2f | %s' % (
                t, *on(f0), *on(t0), -t0[2], seen, *b, *e1, f'{gap:.2f} {along:.0f}' if any(p['off']) else '-'))


def _angles(way, edge, kind):
    """The three angles (outermost first: about z, y, x) that turn an upright blade (+y, edge -z at rest in both hands) that way."""
    way, edge = np.array(way, float), np.array(edge, float)
    way /= np.linalg.norm(way)
    edge -= way * (edge @ way)
    edge /= np.linalg.norm(edge)
    lean = 20 if kind == 'first' else -10                                                           # how item/handheld leans the blade: towards you / away
    to, start = np.column_stack([np.cross(way, -edge), way, -edge]), R.turn('x', lean)[:3, :3]
    m = to @ start.T
    yaw = math.degrees(math.asin(max(-1, min(1, -m[2, 0]))))
    roll, pitch = math.degrees(math.atan2(m[1, 0], m[0, 0])), math.degrees(math.atan2(m[2, 1], m[2, 2]))
    wrap = lambda a: (a + 180) % 360 - 180
    one, two = (pitch, yaw, roll), (wrap(pitch + 180), wrap(180 - yaw), wrap(roll + 180))
    return [one, two]


def aim_first(way, edge):
    return [tuple(round(v, 1) for v in a) for a in _angles((way[0], way[1], -way[2]), (edge[0], edge[1], -edge[2]), 'first')]


def aim_hold(arm_pitch, arm_yaw, body, way, edge):
    p = dict(arm=[arm_pitch, arm_yaw, 0], body=body, hold=[0, 0, 0], off=[0, 0, 0])
    m = R.Stance(p).main @ R.turn('x', -90) @ R.turn('y', 180)
    back = np.linalg.inv(m[:3, :3] / .9375 * 1.)
    turned = [back @ np.array([-v[0], v[1], v[2]], float) for v in (way, edge)]
    return [(round(-a, 1), round(b, 1), round(c, 1)) for a, b, c in _angles(*turned, 'hold')]


def aim_thrust(weapon, item, tip, edge, scale=1.):
    spot = globals_()
    hand = np.array([.56 + spot[0], -.52 + spot[1], -.72 + spot[2]]) + item
    long = R.TIP[weapon] * R.HANDHELD['firstperson_righthand'][2] / 16 * spot[3] * scale
    k = math.tan(math.radians(35))
    ray = np.array([tip[0] * k * 16 / 9, tip[1] * k, -1])
    ray /= np.linalg.norm(ray)
    far = (ray @ hand) ** 2 - hand @ hand + long * long
    if far < 0:
        print('(the blade is too short to be seen there from that hand: the nearest it gets)')
    way = ray * (ray @ hand + math.sqrt(max(0, far))) - hand
    return aim_first((way[0], way[1], -way[2]), edge)


def aim_off(weapon, arm, body, hold, low, high):
    """Tries around for the other arm's pitch and yaw that bring its fist nearest to that length of the shaft."""
    thing = R.Weapon(weapon, True)

    def gap(x):
        stance = R.Stance(dict(arm=[*arm, 0], body=body, hold=hold, off=[x[0], x[1], 1e-3]))
        m = stance.item @ thing.place('thirdperson_righthand')
        a, step = R.at(m, 0, 0, 0), R.at(m, 0, 1, 0) - R.at(m, 0, 0, 0)
        to = stance.fist(False) - a
        return np.linalg.norm(to - step * min(high, max(low, to @ step / (step @ step))))
    best = None
    for start in ((-60, -30), (-90, -40), (-40, 10), (-80, 20), (-30, -60), (-120, -30)):
        x, step = np.array(start, float), 16.
        while step > .4:
            near = min((x + np.array(d) * step for d in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (1, -1), (-1, 1), (-1, -1))), key=gap)
            if gap(near) < gap(x) - 1e-6:
                x = near
            else:
                step /= 2
        if best is None or gap(x) < gap(best) - .02:
            best = x
    return tuple(round(v) for v in best), round(gap(best), 2)


def main(args):
    def option(name, default=None):
        if name not in args:
            return default
        i = args.index(name)
        args.pop(i)
        return args.pop(i) if default is not False else True
    if not args:
        sys.exit(__doc__)
    if args[0] == 'aim' and args[1] in ('thrust', 'off'):
        v = [float(a) for a in args[3:]]
        if args[1] == 'thrust':
            print('pitch, yaw, roll (two ways to say the same):', *aim_thrust(args[2], v[:3], v[3:5], v[5:]))
        else:
            print('pitch, yaw: %s, the fist is then %s blocks from the shaft' % aim_off(args[2], v[:2], v[2], v[3:6], *v[6:]))
        return
    if args[0] == 'aim':
        v = [float(a) for a in args[2:]]
        print('pitch, yaw, roll (two ways to say the same):', *(aim_first(v[:3], v[3:]) if args[1] == 'first' else aim_hold(*v[:3], v[3:6], v[6:])))
        return
    ticks, views = option('--ticks'), option('--views', 'first,front,side,back')
    o = dict(weapon=option('--weapon'), width=int(option('--size', 230)), plain=option('--plain', False), awake=not option('--asleep', False), sequence=int(option('--sequence', 5)),
             left=option('--left', False), alone=option('--alone', False), close=option('--close', False), stand_in=option('--stand-in', False), temper=option('--temper'), bare=option('--bare', False), look=float(option('--look', 0)), views=views.split(','),
             ticks=[float(t) for t in ticks.split(',')] if ticks else None)
    if args[0] == 'count':
        return count(o['temper'])
    build()
    if args[0] == 'offsets':
        for name in R.STAND_INS:
            print(name, *('%.2f' % v for v in R.Weapon(name).rest_offset()))
        return
    if args[0] == 'test':
        os.makedirs(WORK + '/test')
        done = subprocess.run(['javac', '-nowarn', '-cp', WORK + '/swings', '-d', WORK + '/test', os.path.join(HERE, '../tests/SpiritForgeSwingsTest.java')], capture_output=True, text=True)
        if done.returncode:
            sys.exit(done.stderr)
        sys.exit(subprocess.run(['java', '-cp', WORK + '/swings:' + WORK + '/test', MOD.replace('/', '.') + 'client.animation.SpiritForgeSwingsTest'], cwd=os.path.join(HERE, '../..')).returncode)
    elif args[0] == 'check':
        check(args[1:], o['alone'])
    elif args[0] == 'all':
        os.makedirs(args[1], exist_ok=True)
        for weapon in args[2:] or CHAINS:
            steps, _ = CHAINS[weapon]
            sheet([f'spirit_{weapon}_{i + 1}' for i in range(len(steps))], **o,
                  title=f'spirit {weapon}: its chain, one step after the other. Rows: first person, from the front, from the side, from behind. Green: the impact').save(os.path.join(args[1], f'swings_{weapon}.png'))
    elif args[0] == 'sheet':
        sheet(args[2:], **o).save(args[1])
    else:
        sys.exit(__doc__)


if __name__ == '__main__':
    main(sys.argv[1:])
