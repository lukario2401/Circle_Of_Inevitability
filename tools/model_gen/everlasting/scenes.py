"""Films the Everlasting effects without the game. The real EverlastingFx classes are compiled and played against a pretend world
(film/java/Film.java, film/stubs); every model, slash and particle they send is written down, and drawn here where and how the client
would draw it. So what these pictures show is what the Java does, tick by tick, not a copy of its numbers.

    python3 tools/model_gen/everlasting/look.py --scenes out_folder            contact sheets scenes_*.png of every display of /everlastingfx
    python3 tools/model_gen/everlasting/look.py --scenes out_folder song_ gate_tin    only what begins so
    python3 tools/model_gen/everlasting/scenes.py out.png song_lead:12,52,166 word_mixed:3,6@you      some ticks of some of them; @you = in first person

Needs the classes of the mod's last build and its compile class path: COI_CLASSES (a folder; default /opt/coi/base, after a Gradle build
build/classes/java/main) and COI_CLASSPATH (a file with the class path on one line; default /opt/coi/classpath.txt). java and javac: JAVA_HOME.
SOURCES are compiled anew each time: add a class there when an effect needs one that is newer than the last build.

Not drawn: auras, blocks, additive glow (slashes are drawn as light paint), the shake of particles that touch the ground.
"""
import glob
import json
import math
import os
import subprocess
import sys
import tempfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import numpy as np  # noqa: E402
from PIL import Image  # noqa: E402

from look import Body, grid, look, rot, scene  # noqa: E402

HERE = os.path.dirname(os.path.abspath(__file__))
JAVA = os.path.join(HERE, '../../../src/main/java/net/lukario/circleofinevitability')
EVERLASTING = 'blasphemy_slate/beyonder_characteristics/everlasting/'
SOURCES = ['combat/SpellFx', EVERLASTING + 'Heaven', EVERLASTING + 'EverlastingFx', EVERLASTING + 'EverlastingFxSongs', EVERLASTING + 'EverlastingFxPreview',
           EVERLASTING + 'EverlastingFxHigher', EVERLASTING + 'EverlastingFxSecrets', EVERLASTING + 'EverlastingFxForms', EVERLASTING + 'EverlastingFxDoctrines', EVERLASTING + 'EverlastingFxHigherPreview',
           EVERLASTING + 'EverlastingFxHighest', EVERLASTING + 'EverlastingFxLetters', EVERLASTING + 'EverlastingFxBodies', EVERLASTING + 'EverlastingFxSky', EVERLASTING + 'EverlastingFxHearts', EVERLASTING + 'EverlastingFxCreeds', EVERLASTING + 'EverlastingFxHighestPreview']
REEL = 'net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.Reel'
SIZE = (360, 300)
BACK = (40, 44, 56)
HIGH = {'player': 1.8, 'pig': 1.4}                                     # where the top of a head is
FADE_START = .45                                                       # SlashParticle: when a slash begins to fade
FIRST_PERSON = dict(eye=(0, 1.62, 0), target=(0, 1.45, 5), who='you', fov=70)
SHEETS = {                                                             # scenes_NAME.png (higher_NAME.png): what begins with these, or name:ticks[@you]
    'resonance': ['voice_rings', 'ripple', 'reaches', 'resonance', 'mouthpiece'],
    'ravings': ['ravings_burst', 'irresistible'],
    'gates': ['gate_'],
    'ladder': ['worship', 'contemplation', 'insight', 'word_lead', 'word_tin', 'word_bronze', 'word_iron'],
    'words': ['word_mixed', 'word_silver', 'word_gold', 'word_formless'],
    'commentary': ['remark_runs', 'praise', 'critique', 'running', 'review', 'warned'],
    'intentions': ['intention_'],
    'oratory': ['address', 'lays', 'let_me', 'cut_off', 'eyes', 'doubt', 'hesitates', 'persuade'],
    'songs_1': ['song_lead', 'song_tin', 'song_bronze', 'song_iron'],
    'songs_2': ['song_mixed', 'song_silver', 'song_gold', 'song_formless', 'song_broken'],
    'first_person': ['voice_rings:4@you', 'critique_melee:8,18@you', 'address:15,95@you', 'let_me_finish:14@you', 'worship:12,24,45@you', 'gate_opens:45@you', 'ravings_burst:14@you', 'word_mixed:4@you', 'word_lead:8@you',
                     'word_bronze:5@you', 'remark_runs:8@you', 'song_lead:52,172@you', 'song_tin:176@you', 'song_bronze:165@you', 'song_iron:12@you', 'song_mixed:176@you', 'song_silver:176@you', 'song_gold:52@you', 'song_formless:180@you'],
    'higher_secrets': ['secret_'],
    'higher_wakes': ['wakes_'],
    'higher_question': ['question', 'there_', 'only_', 'never_'],
    'higher_doctrines': ['materialism', 'expelled', 'zeno', 'stoicism', 'nihilism', 'share', 'dangerous', 'open_secret'],
    'higher_forms': ['form_'],
    'higher_first_person': ['wakes_lead:4@you', 'wakes_silver:8@you', 'dangerous_knowledge:20,40@you', 'open_secret:14@you', 'share_knowledge:14@you', 'question:40@you', 'materialism:60@you', 'zeno:60@you', 'nihilism:14@you', 'there_trades:4@you',
                            'form_4:12,60@you', 'form_3:16,60@you', 'form_2:12,60@you', 'form_1:14@you', 'form_0:24,80@you'],
    'highest_letters': ['letter_'],
    'highest_aspects': ['aspect_'],
    'highest_bodies': ['body_', 'remains'],
    'highest_letters_first_person': [f'letter_{n}@you' for n in ('circle:24', 'desire:30', 'mist:50', 'fate:32')],
    'highest_creeds': ['creed_peace', 'creed_each:70', 'creed_devotion:70', 'creed_asceticism:70', 'creed_despair:70', 'creed_martyrdom:70', 'creed_despair:130@you'],
    'highest_hearts': ['name_', 'listens', 'heart_', 'name_ends:22,38@you', 'heart_voice:44@you'],
    'highest_sky': ['ravings:6,18,34,62,96,232,374,420,440:560x420', 'raving_takes', 'raving_ends_it'],
}
_pictures = {}


# ------------------------------------------------------------------ playing the Java

def play(folder, *names):
    """Compiles the looks and films them into folder/NAME.jsonl. Prints how much each of them sends (for two who watch)."""
    classes = os.environ.get('COI_CLASSES', '/opt/coi/base')
    with open(os.environ.get('COI_CLASSPATH', '/opt/coi/classpath.txt')) as f:
        path = classes + os.pathsep + f.read().strip()
    home = os.environ.get('JAVA_HOME', '')
    if os.path.exists('/opt/coi/javahome.txt'):
        home = open('/opt/coi/javahome.txt').read().strip()
    env = {k: v for k, v in os.environ.items() if k not in ('JAVA_TOOL_OPTIONS', '_JAVA_OPTIONS')}
    out = os.path.join(folder, 'classes')
    os.makedirs(out, exist_ok=True)
    files = glob.glob(os.path.join(HERE, 'film/**/*.java'), recursive=True) + [os.path.join(JAVA, s + '.java') for s in SOURCES]
    tool = os.path.join(home, 'bin') + os.sep if home else ''
    done = subprocess.run([tool + 'javac', '-nowarn', '-proc:none', '-encoding', 'UTF-8', '-cp', path, '-d', out, *files], env=env, capture_output=True, text=True)
    if done.returncode:
        raise SystemExit(done.stderr)
    done = subprocess.run([tool + 'java', '--enable-native-access=ALL-UNNAMED', '-cp', out + os.pathsep + path, REEL, folder, *names], env=env, cwd=folder, capture_output=True, text=True)
    print('\n'.join(s for s in done.stdout.splitlines() if 'WARN' not in s))
    if done.returncode:
        raise SystemExit(done.stderr)


# ------------------------------------------------------------------ drawing what it sent

def _picture(path):
    if path not in _pictures:
        _pictures[path] = np.asarray(Image.open(os.path.join(look.ASSETS, 'textures/particle', path + '.png')).convert('RGBA')).astype(np.float32) / 255
    return _pictures[path]


def _rgba(c):
    return np.array([(c >> s & 255) / 255 for s in (16, 8, 0, 24)], np.float32)


class Slash:
    """A SlashFx at an age: drawn in, faded and wiped away as SlashParticle does it."""

    def __init__(self, sent, age, eye):
        self.sent, self.age, self.eye = sent, age, np.array(eye, float)

    def faces(self):
        e, life = self.sent, self.sent['life']
        sweep = min(e['sweep'], life * .5)
        head, tail = min(1, self.age / sweep), min(1, max(0, (self.age - (life - sweep)) / sweep))
        if head - tail < .01:
            return
        x = max(0, (self.age / life - FADE_START) / (1 - FADE_START))
        fade = 1 - x * x * (3 - 2 * x)
        pts, up = np.array(e['points'], float), np.array(e['up'], float)
        if e.get('spin'):                                              # an arc turns round its middle, from its front to its right
            a = -math.radians(e['spin'] * self.age)
            pts = pts * math.cos(a) + np.cross(up, pts) * math.sin(a) + np.outer(pts @ up, up) * (1 - math.cos(a))
        pts = pts + np.array(e['at'], float)
        n, along = len(pts) - 1, np.transpose(_picture(e['pic']), (1, 0, 2))
        for color, part in ((e['color'], 1), (e['core'], .3)):
            tint = _rgba(color)
            tint[3] *= fade
            if tint[3] == 0:
                continue
            for i in range(n):
                a, b = i / n, (i + 1) / n
                if b <= tail or a >= head:
                    continue
                m = (a + b) / 2
                wide = {'CRESCENT': math.sin(math.pi * m) ** .8, 'COMET': (m / .85) ** 1.3 if m < .85 else 1 - (m - .85) / .15, 'UNIFORM': min(1, min(m, 1 - m) / .06)}[e['taper']]
                p, q = pts[i], pts[i + 1]
                across = np.cross(q - p, up if e['flat'] else (p + q) / 2 - self.eye)
                size = np.linalg.norm(across)
                if size < 1e-9:
                    continue
                across = across / size * e['width'] * part * wide / 2
                yield np.array([p - across, p + across, q - across]), np.array([0, a, 1, b]), along, tint, True
                yield np.array([p + across, p - across, q + across]), np.array([1, a, 0, b]), along, tint, True


class Spark:
    """A ParticleFx at an age."""

    def __init__(self, sent, age, eye):
        self.sent, self.age, self.eye = sent, age, np.array(eye, float)

    def faces(self):
        e = self.sent
        at, speed = np.array(e['at'], float), np.array(e['speed'], float)
        for _ in range(int(self.age)):
            speed[1] -= .04 * e['gravity']
            at, speed = at + speed, speed * e['friction']
        k = self.age / max(1, e['life'])
        size = e['size'] + (e['endSize'] - e['size']) * k
        front = self.eye - at
        front /= np.linalg.norm(front)
        right = np.cross((0, 1, 0), front)
        right /= np.linalg.norm(right)
        up = np.cross(front, right)
        yield np.array([at + (up - right) * size, at + (up + right) * size, at - (up + right) * size]), np.array([0, 0, 1, 1.]), _picture(e['pic']), _rgba(e['color']) * (1 - k) + _rgba(e['end']) * k, True


class Model(look.Item):
    """A ModelFx at an age, on the body it is stuck to."""

    def __init__(self, sent, age, bodies):
        e, poses = sent, sent['poses']
        q = [a + (b - a) * (age % 1) for a, b in zip(poses[min(int(age), len(poses) - 1)], poses[min(int(age) + 1, len(poses) - 1)])]
        pose = dict(zip(('forward', 'up', 'right', 'yaw', 'pitch', 'roll', 'spin', 'scale', 'alpha'), q))
        pose['spin'] += e['spin'] * age
        at, turn = e['at'], 0
        if e['follow'] >= 0:
            on = bodies[e['follow']]
            at = [on['at'][i] + e['offset'][i] + (HIGH[on['kind']] if e['head'] and i == 1 else 0) for i in range(3)]
            turn = on['yaw'] if e['turns'] else 0
        frame = None if e['frames'] == 1 else min(q[9], e['frames'] - 1) if e['smooth'] else int(q[9])
        super().__init__(e['model'].replace('model_fx/', ''), tuple(at), *e['turn'], tuple(e['scale']), tuple(e['pivot']), e['color'], e['unshaded'], frame, turn, None, pose)


class Pig(Body):
    PARTS = (((-5, 6, -8), (5, 14, 8), .75), ((-4, 8, -14), (4, 16, -6), .8), ((-5, 0, -7), (-1, 6, -3), .7), ((1, 0, -7), (5, 6, -3), .7), ((-5, 0, 5), (-1, 6, 8), .7), ((1, 0, 5), (5, 6, 8), .7))

    def faces(self):
        m = look.move(*self.at) @ rot('y', 180 - self.yaw)
        for a, b, light in self.PARTS:
            for side in ('north', 'south', 'east', 'west', 'up', 'down'):
                p = np.array(look.corners([v / 16 for v in a], [v / 16 for v in b], side), float)
                yield (m[:3, :3] @ p.T).T + m[:3, 3], np.array([0, 0, 1, 1.]), np.ones((1, 1, 4), np.float32), np.array([light, light * .74, light * .74, 1], np.float32), False


def frame(sent, now, eye, target, size, fov, who, bodies):
    """The picture 'who' has at a tick: only what was sent to them, without what they do not see on their own body."""
    own, items = who == 'you', []
    cleared = [(i, e) for i, e in enumerate(sent) if e['kind'] == 'clear' and e['t'] <= now and e['viewer'] in (None, who)]
    moved = {}                                                         # where the server has taken what does not hang on a body (ParticleShapes.moveModel)
    for i, e in enumerate(sent):
        if e['kind'] == 'move' and e['t'] <= now:
            moved.setdefault(e['tag'], []).append((i, e))
    for i, e in enumerate(sent):
        if e['kind'] not in ('model', 'slash', 'particle') or e['t'] > now or e['viewer'] not in (None, who):
            continue
        age = now - e['t'] - e.get('delay', 0)
        if not 0 <= age < e['life']:
            continue
        if e['kind'] == 'slash':
            items.append(Slash(e, age, eye))
        elif e['kind'] == 'particle':
            items.append(Spark(e, age, eye))
        else:
            mine = own and e['follow'] == 1
            if e['follow'] >= 0 and e['follow'] not in bodies:
                continue
            if mine and e['misses'] and not e['only'] or e['only'] and not mine or any(k > i and c['tag'] == e['tag'] and c['follow'] == e['follow'] for k, c in cleared):
                continue
            ways = [m for k, m in moved.get(e['tag'], ()) if k > i] if e['follow'] < 0 else []
            items.append(Model({**e, 'at': ways[-1]['at'], 'turn': ways[-1]['turn']} if ways else e, age, bodies))
    for i, b in bodies.items():
        if b.get('hidden') or any(e['kind'] == 'hide' and e['who'] == i and e['t'] <= now < e['t'] + e['life'] for e in sent):
            continue
        if b['kind'] == 'pig':
            items.append(Pig(b['at'], b['yaw']))
        elif not (own and i == 1):
            items.append(Body(b['at'], b['yaw'], color=(.42, .45, .52) if i == 1 else (.36, .42, .36)))
    return scene(items, eye, target, size, fov, back=BACK, ground=True)


def strip(folder, name, ticks=None, size=SIZE, first_person=False):
    """[pictures], [labels] of one filmed display. ticks: Reel's own if left out."""
    with open(os.path.join(folder, name + '.jsonl')) as f:
        head, *sent = [json.loads(line) for line in f]
    who, eye, target, fov = head['camera']
    view = FIRST_PERSON if first_person else dict(eye=eye, target=target, who=who, fov=fov)
    bodies = {1: dict(at=(0, 0, 0), yaw=0, kind='player'), 2: dict(at=(0, 0, head['far']), yaw=180, kind='pig' if head['pig'] else 'player')}
    if head['bodies'] not in ('both', 'form'):
        del bodies[2]
    if head['bodies'] == 'none':
        del bodies[1]
    if head['bodies'] in ('form', 'worn'):                             # their own body is not drawn, only what is worn on it
        bodies[1]['hidden'] = True
    ticks = ticks or head['shots']
    return [frame(sent, head['start'] + t, size=size, bodies=bodies, **view) for t in ticks], [f'{name}  {t / 20:.2f} s' + ('  first person' if first_person else '') for t in ticks]


def sheet(folder, path, wanted, columns=4):
    """wanted: 'name', 'beginning_' or 'name:ticks[:WIDTHxHEIGHT][@you]' (one size for a whole sheet: the first that is named)."""
    sizes = [tuple(int(v) for v in one.partition('@')[0].split(':')[2].split('x')) for one in wanted if one.count(':') > 1]
    size = sizes[0] if sizes else SIZE
    columns = 3 if size[0] > 500 else columns
    pics, labels = [], []
    every = sorted(glob.glob(os.path.join(folder, '*.jsonl')), key=os.path.getmtime)
    for one in wanted:
        one, _, who = one.partition('@')
        name, _, ticks = one.partition(':')
        ticks = ticks.partition(':')[0]
        for file in every:
            found = os.path.basename(file)[:-6]
            if found == name if ticks else found.startswith(name):
                a, b = strip(folder, found, [float(t) for t in ticks.split(',')] if ticks else None, size, who == 'you')
                pics += a
                labels += b
    if pics:
        grid(pics, columns, labels).save(path)
        print(path)


def main(out, *names):
    os.makedirs(out, exist_ok=True)
    with tempfile.TemporaryDirectory() as folder:
        play(folder, *names)
        if names:
            sheet(folder, os.path.join(out, 'scenes_some.png'), names)
            return
        for name, wanted in SHEETS.items():
            sheet(folder, os.path.join(out, name + '.png' if name.startswith('higher') else f'scenes_{name}.png'), wanted)


if __name__ == '__main__':
    with tempfile.TemporaryDirectory() as here:
        play(here, *[n.partition(':')[0].partition('@')[0] for n in sys.argv[2:]])
        sheet(here, sys.argv[1], sys.argv[2:])
