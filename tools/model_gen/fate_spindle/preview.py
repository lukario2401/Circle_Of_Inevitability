"""Draws The Fate Spindle (client/fate_spindle) without the game, the way the game would.

It runs SpindleDump.java for the shapes and draws them with the software renderer of The Last Hourglass's preview
(tools/model_gen/last_hourglass/preview.py), which keeps the game's rules: translucent faces sorted far to near by their middle,
every drawn pixel hides what comes after it behind it, faint texture spots skipped, two lights from above, no smoothing.

  J=src/main/java/net/lukario/circleofinevitability/client
  javac -d /tmp/spindle $J/uniqueness/{QuadMesh,HandPlace}.java $J/fate_spindle/Spindle{Shape,Pen,Eye,Thread,Motion}.java \
      tools/model_gen/fate_spindle/SpindleDump.java
  python3 tools/model_gen/fate_spindle/preview.py /tmp/spindle OUT_FOLDER [sealed unsealed in-hand icon] [check]

Writes fate-spindle-sealed.png, -unsealed.png, -in-hand.png and -icon.png there (all of them, or the ones named); the last one shows
the item's pictures, the 3D item and the pictures of what R casts (spindle.py, icons.py). 'check' instead prints how much of the
picture the sorting gets wrong from several sides: something faint drawn before what is behind it hides that. One picture alone, to look
at closely:

  python3 tools/model_gen/fate_spindle/preview.py /tmp/spindle OUT.png one still,judge,60 [width height yaw pitch distance backdrop up]

Needs Pillow and numpy.
"""
import importlib.util
import math
import struct
import subprocess
import sys
from multiprocessing import Pool
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[3]
spec = importlib.util.spec_from_file_location('hourglass_preview', ROOT / 'tools/model_gen/last_hourglass/preview.py')
kit = importlib.util.module_from_spec(spec)
sys.modules[spec.name] = kit                                    # so that its functions can be handed to other processes
spec.loader.exec_module(kit)
SMOOTH, UPRIGHT, Camera = kit.SMOOTH, kit.UPRIGHT, kit.Camera
CLASSES = '/tmp/spindle'
NAME = 'fate_spindle'
MIDDLE = 1.32 / 16                                              # its own middle lies so far below the grip (blocks)


def dump(pictures):
    """[(lit, glow)] for SpindleDump's pictures; each is (faces, 4, 8)."""
    data = subprocess.run(['java', '-cp', CLASSES, 'SpindleDump', *pictures], stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=True).stdout
    out, at = [], 0
    for _ in pictures:
        counts = struct.unpack_from('>ii', data, at)
        at += 8
        both = []
        for n in counts:
            both.append(np.frombuffer(data, '>f4', n * 32, at).reshape(n, 4, 8).astype(np.float64))
            at += n * 128
        out.append(tuple(both))
    return out


GLOW = (1, 1, 1, .92)                                           # FateSpindleGear.glowColour at rest


def layers_of(shape, turn, move, bright):
    tex = kit.texture('item/%s_model' % NAME)
    lit, glow = (kit.placed(f, turn, move) for f in shape)
    return [(lit, tex, (1, 1, 1, 1), True, bright), (glow, tex, GLOW, False, 1.0)]


def portrait(job):
    """One spindle alone: (picture, width, height, yaw, pitch, distance, backdrop, brightness, how far up it looks (blocks))."""
    picture, w, h, yaw, pitch, distance, kind, bright, up = job
    shape = dump([picture])[0]
    img = kit.backdrop(w * SMOOTH, h * SMOOTH, kind)
    p, y = math.radians(pitch), math.radians(yaw)
    eye = np.array([math.sin(y) * math.cos(p), math.sin(p), math.cos(y) * math.cos(p)]) * distance
    target = np.array([0, up, 0])
    kit.draw(img, Camera(eye + target, target, 22), layers_of(shape, UPRIGHT, (0, MIDDLE, 0), bright))
    return kit.shrink(img)


kit.dump, kit.hourglass_layers = dump, layers_of                # its players hold this instead


def tiles_of(pool, jobs, names, x, y, columns, gap=12):
    """Portraits in rows: [(x, y, image, label)]."""
    out = []
    for i, (im, name) in enumerate(zip(pool.map(portrait, jobs), names)):
        out.append((x + (i % columns) * (jobs[0][1] + gap), y + (i // columns) * (jobs[0][2] + gap), im, name))
    return out


def sealed(pool, folder):
    hero = ('still,sealed,60', 620, 1010, -16, 9, 3.62, 'dark', 1.0, 0)
    tiles = tiles_of(pool, [hero], ['sealed'], 12, 42, 1)
    jobs = [('still,sealed,%d' % (60 + 40 * i), 330, 499, yaw, pitch, 3.7, kind, bright, 0)
            for i, (yaw, pitch, kind, bright) in enumerate(((22, 6, 'day', 1), (100, 18, 'day', 1), (195, 5, 'dark', .8), (-60, -14, 'ash', 1)))]
    tiles += tiles_of(pool, jobs, ('front, daylight', 'side, from above', 'back, dim light', 'from below'), 644, 42, 2)
    jobs = [('still,sealed,60', 499, 330, -10, 6, 1.05, 'dark', 1.0, .42), ('still,sealed,60', 499, 330, 24, 18, 1.55, 'day', 1.0, -.20),
            ('still,playing_sealed,64', 499, 330, 18, 10, 2.6, 'ash', 1.0, -.02)]
    tiles += tiles_of(pool, jobs, ('sewn shut with its own thread', 'every strand of it', 'a fate is played on it'), 1328, 42, 1)
    kit.sheet(tiles, folder / 'fate-spindle-sealed.png', 'The Fate Spindle, sealed: the eye sewn shut, the thread wound tight', 1839)


def unsealed(pool, folder):
    w, h = 470, 600
    jobs = [('still,unsealed,73', w, h, -14, 8, 3.75, 'dark', 1, 0), ('still,gatherer,73', w, h, -14, 8, 3.75, 'day', 1, 0),
            ('still,weaver,95', w, h, -10, 8, 3.75, 'dark', 1, 0), ('still,judge,73', w, h, -14, 6, 3.75, 'ash', .95, -.05),
            ('still,playing,64', w, h, 14, 10, 3.75, 'dark', 1, 0), ('still,sealing,146', w, h, -14, 8, 3.75, 'ash', 1, 0),
            ('still,unsealed,205', w, h, 28, 24, 3.75, 'day', 1, 0), ('still,unsealed,310', w, h, 165, 12, 3.75, 'dark', .85, 0)]
    names = ('unsealed: the eye is open, the threads drift', 'the Gatherer leads: water runs down them', 'the Weaver leads: a cloth grows',
             'the Judge leads: a black thread, a blade', 'a fate is played: every thread a string', 'being sealed: the thread winds back on', 'from above, by day', 'from behind, dim light')
    tiles = tiles_of(pool, jobs, names, 12, 42, 4)
    steps = (7, 11, 15, 24, 42, 100)
    jobs = [('still,unsealed,%d,steps=%d' % (60 + n, n), 309, 470, -14, 8, 3.75, 'dark', 1, 0) for n in steps]
    names = ('unsealing: the stitches hold...', '...tear...', '...the lids part...', '...a little too wide...', '...the thread comes off, end first...', '...and floats')
    tiles += tiles_of(pool, jobs, names, 12, 1266, 6)
    jobs = [('still,%s,73' % s, 470, 300, -12, 4, 1.05, kind, 1, .42) for s, kind in (('unsealed', 'dark'), ('gatherer', 'dark'), ('weaver', 'dark'), ('judge', 'dark'))]
    tiles += tiles_of(pool, jobs, ('nobody leads', "the Gatherer's look", "the Weaver's: blind", "the Judge's"), 12, 1748, 4)
    kit.sheet(tiles, folder / 'fate-spindle-unsealed.png', 'The Fate Spindle, unsealed', 1940)


def in_hand(pool, folder):
    tall = [('sealed,60', 'unsealed,73', False, 600, 640, (-.75, 1.55, -2.6), (0, .93, 0), 36, 'day', 1.0),
            ('judge,73', None, True, 430, 640, (1.5, 1.35, -1.9), (.16, .93, 0), 30, 'night', .75),
            (None, 'gatherer,95', False, 430, 640, (-2.1, 1.7, 1.3), (-.15, .93, -.1), 32, 'dusk', .95),
            ('sealed,60', 'unsealed,73', False, 436, 640, (-1.2, 1.62, -6), (0, 1, 0), 45.2, 'day', 1.0)]
    wide = [('sealed,60', None, False, 960, 540, 'day', 1.0, 0), ('unsealed,73', None, False, 960, 540, 'dusk', .95, 0),
            ('judge,73', 'weaver,95', False, 960, 540, 'night', .7, 0), ('gatherer,73', None, True, 960, 540, 'day', 1.0, .35)]
    a, b = pool.map_async(kit.third, tall), pool.map_async(kit.first, wide)
    a, b = a.get(), b.get()
    tiles, x = [], 12
    for im, name in zip(a, ('both hands: sealed right, unsealed left', 'slim arms, the Judge leads', 'left hand, from the side', 'six blocks off, as on a 1080p screen')):
        tiles.append((x, 42, im, name))
        x += im.width + 12
    for i, (im, name) in enumerate(zip(b, ('your view, sealed', 'your view, unsealed', 'your view, the Judge in the right hand, the Weaver in the left', 'your view, mid-swing (slim arms)'))):
        tiles.append((12 + (i % 2) * 972, 694 + (i // 2) * 552, im, name))
    kit.sheet(tiles, folder / 'fate-spindle-in-hand.png', 'The Fate Spindle in the hand', 1956)


def icon(pool, folder):
    """The item's pictures, each in a slot at several sizes and as it moves; the 3D item; the sixteen of the list of R."""
    n, tiles = 32, []
    kinds = (('', 'sealed'), ('_unsealed', 'unsealed'), ('_gatherer', 'the Gatherer leads'), ('_weaver', 'the Weaver leads'), ('_judge', 'the Judge leads'))
    grey = (139, 139, 139)

    def shown(im, size, ground=grey):
        out = Image.new('RGBA', (size, size), ground + (255,))
        out.alpha_composite(im.resize((size, size), Image.NEAREST))
        return out.convert('RGB')
    for i, (suffix, name) in enumerate(kinds):
        strip = Image.open(kit.ASSETS / 'textures/item' / (NAME + suffix + '.png')).convert('RGBA')
        frames = [strip.crop((0, n * k, n, n * k + n)) for k in range(strip.height // n)]
        x = 12 + i * 376
        tiles.append((x, 42, shown(frames[0], 256), name))
        for size, y in ((64, 42), (48, 112), (32, 166)):        # a slot on screens of scale 4, 3 and 2
            tiles.append((x + 264, y, shown(frames[0], size), ''))
        row = Image.new('RGB', (9 * 40 - 4, 36), grey)
        for k, at in enumerate((0, 3, 6, 9, 12, 13, 15, 18, 21)):
            small = frames[at]
            row.paste(small, (k * 40 + 2, 2), small)
        tiles.append((x, 306, row, ''))
    jobs = [(NAME + s, 370, 440, yaw, pitch, 1, kind, 1) for s, yaw, pitch, kind in
            (('', 196, 10, 'dark'), ('_unsealed', 196, 10, 'dark'), ('', 130, 24, 'day'), ('_unsealed', 118, 18, 'day'), ('_unsealed', 20, -16, 'ash'))]
    names = ('the 3D item: dropped, in a frame, held by a mob', 'its eye open', '', '', 'from behind and below')
    for i, (im, name) in enumerate(zip(pool.map(kit.item, jobs), names)):
        tiles.append((12 + i * 376, 354, im, name))
    spec = importlib.util.spec_from_file_location('spindle_icons', Path(__file__).with_name('icons.py'))
    powers = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(powers)
    sheet = powers.contact(kit.ASSETS / 'textures/gui' / NAME, 8, 7)
    tiles.append((12, 834, sheet, ''))
    menu = Image.open(kit.ASSETS / 'textures/gui' / NAME / 'spindle.png').convert('RGBA')
    for size, y in ((224, 834), (64, 1068), (36, 1068)):
        tiles.append((1904 + (0 if size > 200 else 74 if size == 36 else 0), y, shown(menu, size, (37, 33, 43)), 'in menus' if size > 200 else ''))
    kit.sheet(tiles, folder / 'fate-spindle-icon.png', 'The Fate Spindle: its pictures in the inventory (24 frames each), the 3D item, and what R casts', 2140)


def lost(job):
    """The share (percent) of a picture where the sorting lost something solid behind something faint."""
    kit.HOLES = []
    portrait(job)
    share = float(kit.HOLES[0].mean()) * 100
    kit.HOLES = None
    return share


def check(pool, folder):
    jobs = [('still,%s,%d' % (state, age), 400, 500, yaw, pitch, distance, 'day', 1, 0) for state, age in (('sealed', 60), ('unsealed', 73), ('gatherer', 200), ('weaver', 95), ('judge', 310), ('playing', 64))
            for yaw, pitch in ((0, 5), (40, 20), (100, -10), (200, 35)) for distance in (3.7, 8)]
    for job, share in zip(jobs, pool.map(lost, jobs)):
        print('%-22s yaw %4d pitch %4d distance %.1f: %.2f%% lost' % (job[0], job[3], job[4], job[5], share))


SHEETS = {'sealed': sealed, 'unsealed': unsealed, 'in-hand': in_hand, 'icon': icon}


def main():
    global CLASSES
    CLASSES = sys.argv[1]
    if len(sys.argv) > 3 and sys.argv[3] == 'one':
        a = sys.argv[5:]
        got = [int(a[0]) if a else 700, int(a[1]) if len(a) > 1 else 1000] + [float(v) for v in a[2:5]]
        got += [0, 4, 3.6][len(got) - 2:]
        portrait((sys.argv[4], *got, a[5] if len(a) > 5 else 'dark', 1.0, float(a[6]) if len(a) > 6 else 0)).save(sys.argv[2])
        return
    folder = Path(sys.argv[2])
    folder.mkdir(parents=True, exist_ok=True)
    with Pool(4) as pool:
        for name in sys.argv[3:] or list(SHEETS):
            (check if name == 'check' else SHEETS[name])(pool, folder)


if __name__ == '__main__':
    main()
