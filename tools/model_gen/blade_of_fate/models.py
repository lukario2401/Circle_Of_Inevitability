"""The box models of keys 1 to 4 of the Eternal Edict pathway (kit.py says how a model is made, pictures.py draws the plates).

    python3 tools/model_gen/blade_of_fate/generate.py src/main/resources/assets/circle_of_inevitability --only models
    python3 tools/model_gen/hanged_man/render.py src/main/resources/assets/circle_of_inevitability out.png \\
        blade_of_fate/violin blade_of_fate/strands_0,blade_of_fate/strands_8          (a look at them without the game)

To add one: a function under @model, named as the model; EternalEdictFx has a constant for each.
"""
import math
import sys

from kit import Model, model, write
import textures  # noqa: F401  (registers the materials)
import pictures  # noqa: F401  (registers the plates)
from pictures import SHARD, SIGNS, mirror_shards


# ------------------------------------------------------------------ the violin and its bow

@model
def violin():
    """Standing: scroll up, strings to the front."""
    m = Model('a violin with silver strings and a silver edge, 2.7 blocks long, standing on its lower end, strings to the front. Pivot '
              '8,-10,8 = where the chin rests; scale .35 is life-size and a little.')
    c = (8, -2.5, 8)
    m.extrude('top', 'violin_top', (8, c[1], 6.35), 17, .5, back='violin_back', side='maple_dark', open_back=True)
    m.extrude('ribs', 'violin_top', (8, c[1], 8), 17, 2.8, side='maple', inset=1, open_front=True, open_back=True)
    m.extrude('back', 'violin_top', (8, c[1], 9.65), 17, .5, back='violin_back', side='maple_dark', open_front=True)
    # what stands on it
    m.box('tail_low', [7.1, -14.4, 5.3], [8.9, -11.6, 6.0], 'ebony')
    m.box('tail_mid', [6.9, -11.6, 5.2], [9.1, -9.4, 6.0], 'ebony')
    m.box('tail_top', [6.6, -9.4, 5.1], [9.4, -7.9, 6.0], 'ebony')
    m.box('tail_edge', [6.5, -7.9, 5.0], [9.5, -7.5, 6.0], 'silver')
    m.mid('button', (8, -15.55, 8), (.9, .8, .9), 'silver')
    m.box('chin', [9.6, -14.6, 5.0], [13.2, -11.2, 5.9], 'ebony')
    m.box('chin_rim', [10.2, -15.2, 5.2], [12.6, -10.7, 5.8], 'ebony')
    m.box('bridge', [6.0, -4.9, 4.4], [10.0, -4.5, 6.1], 'maple')
    m.box('bridge_top', [6.4, -4.95, 4.0], [9.6, -4.45, 4.5], 'maple')
    # the neck
    m.box('board', [6.7, .6, 4.7], [9.3, 21.4, 5.4], 'ebony')
    m.box('board_edge', [6.8, .3, 4.9], [9.2, .6, 5.5], 'silver')
    m.box('neck', [6.95, 9.6, 5.4], [9.05, 21.2, 7.0], 'maple')
    m.box('neck_round', [7.4, 10.4, 7.0], [8.6, 21.2, 7.6], 'maple')
    m.box('heel', [7.0, 9.4, 7.0], [9.0, 11.6, 10.0], 'maple_dark')
    m.box('nut', [6.7, 21.4, 4.5], [9.3, 21.9, 5.6], 'silver')
    for i in range(4):
        x = 6.95 + i * .7
        m.seg(f'string_{i}', (x, -7.6, 5.0), (x, -4.7, 3.95), .16, 'light', ext=0)
        m.box(f'string_long_{i}', [x - .08, -4.7, 3.9], [x + .08, 21.6, 4.06], 'light')
    # the pegbox leans back; its scroll winds round a silver eye
    tilt = ('x', 22.5, [8, 21.8, 6.6])
    m.box('pegbox', [7.0, 21.6, 5.2], [9.0, 28.4, 7.4], 'maple', tilt)
    m.box('pegbox_slot', [7.45, 22.2, 5.1], [8.55, 27.4, 5.3], 'night', tilt)
    for i, y in enumerate((22.9, 24.2, 25.5, 26.8)):
        side = -1 if i % 2 else 1
        x0, x1 = (4.9, 7.2) if side < 0 else (8.8, 11.1)
        m.box(f'peg_{i}', [x0, y - .25, 6.0], [x1, y + .25, 6.5], 'ebony', tilt)
        h0, h1 = (4.1, 5.0) if side < 0 else (11.0, 11.9)
        m.box(f'peg_head_{i}', [h0, y - .7, 5.8], [h1, y + .7, 6.7], 'ebony', tilt)
        m.box(f'peg_pin_{i}', [h0 - .15, y - .2, 6.05], [h0, y + .2, 6.45] if side < 0 else [h1 + .15, y + .2, 6.45], 'silver', tilt) if side < 0 else \
            m.box(f'peg_pin_{i}', [h1, y - .2, 6.05], [h1 + .15, y + .2, 6.45], 'silver', tilt)
    eye = (8, 29.2, 8.4)
    m.ring('scroll', eye, 1.75, (-1.35, 1.35), .9, 'maple', axis='x', n=8)
    m.mid('scroll_in', eye, (2.0, 2.4, 2.4), 'maple_dark', ('x', 45.0))
    m.mid('scroll_eye', eye, (3.2, 1.1, 1.1), 'silver', ('x', 45.0))
    return m


@model
def bow():
    """Standing: tip up, hair to the front."""
    m = Model('its bow, 2.9 blocks long, standing on its button, hair to the front. Pivot 8,8,8.1 = the middle of the hair.')
    lean = lambda y: 10.6 - 1.0 * math.sin((y + 12) / 41 * math.pi)       # the stick bends toward the hair
    ys = [-12, -5, 2, 9, 16, 23, 29]
    m.path('stick', [(8, y, lean(y)) for y in ys], lambda t: .95 - .3 * t, 'maple_dark')
    m.box('button', [7.55, -14.6, 10.15], [8.45, -13.2, 11.05], 'silver')
    m.box('stick_end', [7.5, -13.2, 10.1], [8.5, -11.8, 11.1], 'maple_dark')
    m.box('winding', [7.4, -8.2, 9.75], [8.6, -5.4, 10.95], 'silver')
    m.box('frog', [7.35, -12.6, 7.9], [8.65, -8.8, 10.2], 'ebony')
    m.box('frog_shoe', [7.3, -8.8, 7.8], [8.7, -8.0, 9.0], 'silver')
    m.box('frog_eye', [7.25, -11.2, 8.7], [8.75, -10.2, 9.7], 'light')
    m.box('hair', [7.45, -8.4, 7.95], [8.55, 28.6, 8.2], 'hair')
    m.box('tip', [7.6, 28.2, 7.9], [8.4, 29.6, 10.9], 'silver')
    m.mid('tip_point', (8, 29.9, 8.6), (.7, 1.6, 1.0), 'silver', ('x', -22.5))
    return m


# ------------------------------------------------------------------ rings of music and letters

@model
def stave_ring():
    m = Model('a ribbon of music waving once round, 2.8 blocks across and half a block high, seen from inside and outside. Pivot 8,8,8 = '
              'its middle. .glow().unshaded().seeThrough().spin(...)')
    m.band('ribbon', (8, 8, 8), 22, -4.3, 4.3, 'stave')
    for i in range(8):                                              # drops of silver hang between the bars
        a = math.tau * (i + .5) / 8
        x, z = 8 + 22.4 * math.sin(a), 8 + 22.4 * math.cos(a)
        m.mid(f'thread_{i}', (x, 1.9, z), (.14, 4.4, .14), 'light_soft')
        drop(m, f'drop_{i}', (x, -1.5, z), .8)
    return m


@model
def letter_ring():
    """0: far out and leaning, 1: closed."""
    frames, hints = [], {}
    for r, lift in ((21, 3.0), (10.4, 0.0)):
        m = Model('the letters of a Word in a ring, 2.7 blocks across in frame 0 and 1.3 in frame 1 (.frames(2).smooth()); the letters stay '
                  'one size. Pivot 8,8,8. .glow().unshaded().seeThrough()', hints)
        for i in range(16):
            theta = i * 22.5
            out = ('north', 'west', 'south', 'east')[round(theta / 90 - 1e-6) % 4]
            back = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}[out]
            u = i / 16
            faces = {out: ('@letters', u, 0, u + 1 / 16, 1), back: ('@letters', u + 1 / 16, 0, u, 1)}
            y = lift * (1 if i % 2 else -1)
            m.around(f'letter_{i}', (8, 8, 8), theta, r, (y - 2.7, y + 2.7), 4.05, .02, None, faces=faces, only=(out, back))
        frames.append(m)
    return frames


@model
def letter_():
    """One flying letter: 16 of them."""
    out = []
    for i in range(16):
        m = Model('one letter of a Word, 1 block high, standing. .frames(16) and pose().frame(n) picks it. Pivot 8,8,8.')
        m.sheet('letter', (8, 8, 8), 12, 16, 'letters', part=(i / 16, 0, (i + 1) / 16, 1))
        out.append(m)
    return out


@model
def word_seal():
    m = Model('the seal of a spoken Word, 1 block across, standing. Pivot 8,8,8. .glow().unshaded().seeThrough()')
    m.sheet('seal', (8, 8, 8), 16, 16, 'word_seal')
    return m


@model
def word_seal_ground():
    m = Model('the same lying on the ground, its top to the front. Pivot 8,0,8.')
    m.sheet('seal', (8, .1, 8), 16, 16, 'word_seal', 'ud')
    return m


@model
def stave_circle():
    m = Model('music written in a circle on the ground, 1 block across: scale it to the width you need. Pivot 8,0,8. '
              '.glow().unshaded().seeThrough()')
    m.sheet('circle', (8, .1, 8), 16, 16, 'stave_circle', 'ud')
    return m


@model
def stave_ribbon():
    m = Model('a straight ribbon of music 3 blocks long, standing on its beginning, two sheets crossed. Pivot 8,-16,8 = its beginning: '
              'modelAlong and .scale(width, length / 3, width).')
    m.sheet('a', (8, 8, 8), 7.5, 48, 'stave_long')
    m.sheet('b', (8, 8, 8), 7.5, 48, 'stave_long', 'ew')
    return m


# ------------------------------------------------------------------ notes, signs: small pictures made solid

@model
def note_():
    """0 an eighth, 1 a pair, 2 a clef."""
    out = []
    for pic in ('note_a', 'note_b', 'note_c'):
        m = Model('a silver note, 1 block: 0 an eighth, 1 a beamed pair, 2 a treble clef (.frames(3), pose().frame(n) picks it). Pivot 8,8,8.')
        m.flip = True
        m.extrude('note', pic, (8, 8, 8), 16, 1.6)
        out.append(m)
    return out


def _sign(name):
    def make():
        m = Model(f'the sign of "{name}", 1 block, solid, standing, read from the front. Pivot 8,8,8.')
        m.extrude('sign', 'sign_' + name, (8, 8, 8), 16, 1.6)
        return m
    make.__name__ = 'sign_' + name
    return make


for _name in SIGNS:
    model(_sign(_name))


@model
def timer():
    """A thin ring that runs out, for round a sign: 16 parts at 0, none but its drop at 8."""
    out = []
    for gone in range(9):
        m = Model('a thin silver ring, 1.4 blocks, that runs out: whole at frame 0, gone at 8 (.frames(9)). Standing. Pivot 8,8,8.')
        m.flip = True
        order = [(12 + i) % 16 for i in range(16)]                   # from the top, clockwise seen from the front
        c, r = (8, 8, 8), 10.6
        for i in range(16):
            theta = order[i] * 22.5
            m.around(f'part_{i}', c, theta, r, (-.25, .25), 4.25, .45 if i >= gone * 2 else .14, 'light' if i >= gone * 2 else 'silver_dark', 'z')
        a = math.radians(order[min(15, gone * 2)] * 22.5 - 11.25)
        m.mid('drop', (8 - (r + .1) * math.cos(a), 8 - (r + .1) * math.sin(a), 8), (1.5, 1.5, 1.2), 'silver', ('z', 45.0))
        out.append(m)
    return out


# ------------------------------------------------------------------ threads

def drop(m, name, c, k=1.0, planes=2):
    """A silver drop round c, 4 high at k 1, its tip up: its picture on crossed sheets."""
    m.sheet(f'{name}_a', c, 2.5 * k, 4 * k, 'bead')
    m.sheet(f'{name}_b', c, 2.5 * k, 4 * k, 'bead', 'ew')
    if planes > 2:
        m.sheet(f'{name}_c', c, 2.5 * k, 4 * k, 'bead', rot=('y', 45.0))
        m.sheet(f'{name}_d', c, 2.5 * k, 4 * k, 'bead', 'ew', rot=('y', 45.0))


@model
def bead():
    m = Model('a drop of silver, tip up, 1 block at scale 1. Pivot 8,8,8. modelAlong or .glow().seeThrough()')
    drop(m, 'drop', (8, 8, 8), 4, 4)
    return m


@model
def strands():
    """1 to 9 threads hanging over a head: frame n shows n + 1."""
    out = []
    for n in range(1, 10):
        m = Model('1 to 9 threads hanging side by side from nothing, a drop at the end of each (.frames(9), frame(held - 1)), 1.7 blocks wide '
                  'with nine. Pivot 8,0,8 = under the longest. .glow().seeThrough()')
        m.flip = True
        for i in range(n):
            off = i - (n - 1) / 2
            x, y = 8 + off * 3.1, 1.6 + abs(off) * 1.35
            m.box(f'thread_{i}', [x - .13, y + 2, 7.87], [x + .13, y + 9, 8.13], 'light')
            m.box(f'thread_top_{i}', [x - .1, y + 9, 7.9], [x + .1, y + 13.5, 8.1], 'light_soft')
            m.box(f'thread_end_{i}', [x - .08, y + 13.5, 7.92], [x + .08, y + 17, 8.08], 'light_faint')
            drop(m, f'drop_{i}', (x, y, 8), 1.1)
        out.append(m)
    return out


@model
def strings():
    """0 still, 1 sounding its note, 2 the octave."""
    frames = []
    spots = [(0, 1.5), (-6.4, -3.2), (6.6, -2.4), (-3.4, 6.4), (4.2, 6.6), (-7.2, 2.6), (1.4, -7.0)]
    for tone in range(3):
        m = Model('seven violin strings standing out of the ground, 3 blocks tall, 1 block across; frame 0 still, 1 and 2 sounding (.frames(3)). '
                  'Pivot 8,-16,8. .glow().unshaded().seeThrough()')
        m.flip = True
        for i, (x, z) in enumerate(spots):
            top = 32 - (i * 5) % 12
            m.mid(f'foot_{i}', (8 + x, -15.7, 8 + z), (1.5, .5, 1.5), 'silver', ('y', 45.0))
            if tone == 0:
                for k, (a, b, mat) in enumerate(((0, .55, 'light'), (.55, .85, 'light_soft'), (.85, 1, 'light_faint'))):
                    y0, y1, half = -16 + a * (top + 16), -16 + b * (top + 16), .16 - .03 * k
                    m.box(f's{i}_{k}', [8 + x - half, y0, 8 + z - half], [8 + x + half, y1, 8 + z + half], mat)
            else:
                half = ((i + tone) % 2) / 2
                c = (8 + x, (top - 16) / 2, 8 + z)
                for side in ('ns', 'ew'):
                    m.sheet(f's{i}_{side}', c, 3.4, top + 16, 'humming', side, part=(half, 0, half + .5, 1))
        frames.append(m)
    return frames


@model
def twitch():
    """One thread at the edge of the eye: still, then plucked one way and the other."""
    frames = []
    for kick in (0, 1, -1):
        m = Model('one upright thread 2.8 blocks long with a red middle, plucked: 0 still, 1 and 2 kinked to either side (.frames(3).smooth()). '
                  'Pivot 8,8,8. .glow().unshaded().seeThrough()')
        c, sn, x, y = math.cos(math.radians(22.5)), math.sin(math.radians(22.5)), 8.0, -14.0
        for j, (long, lean) in enumerate(((14, 0), (8.0, -1), (8.0, 1), (14, 0))):
            a = lean * kick
            long = long if a or not lean else 8 * c
            nx, ny = x - long * sn * a, y + long * (c if a else 1)
            m.mid(f't{j}', ((x + nx) / 2, (y + ny) / 2, 8), (.3, long + .1, .3), 'cut' if j in (1, 2) else 'light', ('z', 22.5 * a))
            x, y = nx, ny
        m.mid('knot', (8 + 8 * sn * kick, 8, 8), 1.1, 'silver', ('z', 45.0))
        frames.append(m)
    return frames


@model
def drop_ring():
    m = Model('a thin ring 1.4 blocks across with eight drops hanging from it, lying level. Pivot 8,8,8 = its middle. .glow().seeThrough()')
    m.ring('ring', (8, 8, 8), 11, (-.16, .16), .32, 'light')
    for i in range(8):
        a = math.tau * i / 8
        x, z, long = 8 + 11 * math.sin(a), 8 + 11 * math.cos(a), 2.4 + (i % 2) * 2.2
        m.mid(f'thread_{i}', (x, 8 - long / 2, z), (.16, long, .16), 'light_soft')
        drop(m, f'd{i}', (x, 8 - long - 1.2, z), .85)
    return m


@model
def thread_wall():
    """Two nets of thread, one behind the other, sliding against each other."""
    frames, hints = [], {}
    for shift in (0.0, .25):
        m = Model('a curved wall of threads, a quarter turn wide and 2.4 blocks high, before whoever stands at its pivot 8,-16,8 (1.3 blocks from '
                  'it at scale 1). .frames(2).smooth(): the two nets slide. .glow().unshaded().seeThrough()', hints)
        for layer, (r, way) in enumerate(((21, 1), (18.6, -1))):
            width = 2 * r * math.tan(math.pi / 16) * 1.0
            for i in (14, 15, 0, 1, 2):
                out = ('north', 'west', 'south', 'east')[round(i * 22.5 / 90 - 1e-6) % 4]
                back = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}[out]
                k = ((i + 2) % 16) / 5
                u0 = .02 + k * .7 + (shift if way > 0 else .25 - shift)
                u1 = u0 + .14
                faces = {out: ('@weave', u0, 0, u1, 1), back: ('@weave', u1, 0, u0, 1)}
                m.around(f'net_{layer}_{i}', (8, -16, 8), i * 22.5, r, (.2 + layer, 38 - layer * 2), width, .02, None, faces=faces, only=(out, back))
        frames.append(m)
    return frames


# ------------------------------------------------------------------ writing

@model
def score():
    """A sheet that writes itself: two frames a row, its beginning and its end. A silver needle writes, a thread trails it."""
    frames, hints = [], {}
    top = 18.0
    for f in range(9):
        m = Model('a sheet of music, 1 block wide and 1.25 high, that a silver needle writes (.frames(9).smooth(); frames 2n to 2n + 1 write row n, '
                  'frame 8 the needle is gone). Standing, read from the front. Pivot 8,8,8.', hints)
        m.box('curl_top', [0, top - 3.02, 7.9], [16, top + .3, 8.2], 'paper', ('x', 22.5, [8, top - 3, 8.05]))
        m.box('roll_top', [-.4, top + .2, 8.6], [16.4, top + 1.6, 10.0], 'paper')
        m.mid('rod', (8, top + .9, 9.3), (18.4, .6, .6), 'silver')
        m.box('curl_low', [0, top - 20, 7.9], [16, top - 16.98, 8.2], 'paper', ('x', -22.5, [8, top - 17, 8.05]))
        for row in range(4):                                        # paper, staves and notes a row at a time: the game sorts by middles
            v0, v1 = (18 + row * 21) / 120, (39 + row * 21) / 120
            p0, p1 = (5 + row * 27) / 120, (32 + row * 27) / 120
            y0, y1 = top - 20 * v1, top - 20 * v0
            m.box(f'sheet_{row}', [0, y0, 7.9], [16, y1, 8.2], 'paper')
            m.box(f'staves_{row}', [0, y0, 7.8], [16, y1, 7.82], None, only=('north',), faces={'north': ('@score_page', 0, p0, 1, p1)})
            done = 1.0 if f >= row * 2 + 1 else 0.0
            x0 = 16 - .02 - 15.96 * done
            m.box(f'row_{row}', [x0, y0, 7.68], [16, y1, 7.7], None, only=('north',), faces={'north': ('@score_notes', 0, p0, .02 + .98 * done, p1)})
        row, end = min(3, f // 2), f % 2
        x, y = (14.6 - 13.4 * end, top - 20 * (29 + row * 21) / 120) if f < 8 else (-1.4, top - 6)
        m.box('needle', [x - .22, y, 7.0], [x + .22, y + 7.6, 7.44], 'silver', ('z', -22.5, [x, y, 7.2]))
        m.box('needle_point', [x - .12, y - .9, 7.1], [x + .12, y, 7.34], 'light', ('z', -22.5, [x, y, 7.2]))
        m.box('needle_thread', [x - .09, y + 7.4, 7.1], [x + .09, y + 12.5, 7.28], 'light_soft', ('z', -45.0, [x, y + 7.2, 7.2]))
        frames.append(m)
    return frames


@model
def script_line():
    """0 nothing yet, 1 the whole line."""
    frames = []
    for done in (0.0, 1.0):
        m = Model('one line of silver handwriting 2.8 blocks long that writes itself on a taut thread (.frames(2).smooth()). Standing, read from the '
                  'front. Pivot 8,8,8. .glow().unshaded().seeThrough()')
        x0, x1 = 30, 30 - .02 - 43.9 * done
        m.box('line', [x1, 5.8, 7.99], [x0, 10.2, 8.01], None, only=('north', 'south'),
              faces={'north': ('@script', 0, 0, .001 + .999 * done, 1), 'south': ('@script', .001 + .999 * done, 0, 0, 1)})
        m.box('thread', [x1 - .1, 6.9, 7.95], [x0 + 1.6, 7.0, 8.05], 'light_soft')
        m.mid('bead', (x1, 7.0, 8), .9, 'silver', ('z', 45.0))
        frames.append(m)
    return frames


# ------------------------------------------------------------------ worn: the cloth, the lips, the double

@model
def eye_cloth():
    """On the head: 8,0,8 is the top of it. The two ends stream."""
    frames, hints = [], {}
    for sway in (0.0, 1.0):
        m = Model('a white linen cloth over the eyes, knotted behind, its two ends streaming (.frames(2).smooth()). Worn with modelOnHead(..., 0, ...), '
                  '.scale(.9375). Pivot 8,-1.28,8 = the top of a player\'s box.', hints)
        lo, hi, y0, y1 = 3.62, 12.38, -5.75, -3.15
        m.box('front', [lo, y0, 3.35], [hi, y1, 3.75], 'linen')
        m.box('fold_a', [lo - .05, -5.0, 3.2], [hi + .05, -4.4, 3.4], 'linen', skip=('up',))
        m.box('fold_b', [lo + .6, -3.95, 3.24], [hi - .3, -3.5, 3.4], 'linen', skip=('up',))
        m.box('left', [3.3, y0, 3.35], [3.7, y1, 12.6], 'linen')
        m.box('right', [12.3, y0, 3.35], [12.7, y1, 12.6], 'linen')
        m.box('behind', [lo, y0, 12.25], [hi, y1, 12.65], 'linen')
        m.mid('knot', (8, -4.4, 13.1), (1.9, 1.7, 1.2), 'linen', ('z', 22.5))
        m.mid('knot_b', (8, -4.4, 13.0), (2.8, .9, 1.0), 'linen', ('z', -22.5))
        for s, (x, steps) in enumerate(((6.9, ((45.0, 22.5), (22.5, 45.0), (45.0, 22.5))), (9.1, ((22.5, 45.0), (45.0, 22.5), (22.5, 45.0))))):
            y, z = -4.6, 13.4
            for j, pair in enumerate(steps):                       # each piece hangs from the end of the one before
                a, long = pair[int(sway)], 3.3 - .4 * s
                ny, nz = y - long * math.cos(math.radians(a)), z + long * math.sin(math.radians(a))
                m.mid(f'end_{s}_{j}', (x + (s * 2 - 1) * .3 * j, (y + ny) / 2, (z + nz) / 2), (1.7 - .15 * j, long + .25, .22),
                      'linen_end' if j == 2 else 'linen', ('x', -a))
                y, z = ny, nz
        frames.append(m)
    return frames


@model
def sewn_lips():
    """The Vow: a thread sews the lips shut, stitch by stitch."""
    frames = []
    n = 6
    for f in range(n + 1):
        m = Model('silver lips being sewn shut, 1 block wide (.frames(7).smooth(): 0 open thread, 6 shut and tied). Standing. Pivot 8,8,8.')
        m.extrude('lips', 'lips', (8, 8, 8), 16, 1.0)
        for i in range(n):
            x = 14.0 - i * 2.4
            done = 1.0 if f > i else 0.0
            half = .1 + (2.9 - .35 * abs(i - 2.5)) * done
            m.box(f'stitch_{i}', [x - .2, 8 - half, 7.0], [x + .2, 8 + half, 7.45], 'light', ('z', 22.5 if i % 2 else -22.5, [x, 8, 7.2]))
            m.mid(f'hole_a_{i}', (x + (.42 if i % 2 else -.42) * half * -1, 8 + half * .92, 7.3), .5 * done + .02, 'silver_dark')
            m.mid(f'hole_b_{i}', (x + (.42 if i % 2 else -.42) * half, 8 - half * .92, 7.3), .5 * done + .02, 'silver_dark')
        x = 15.4 - 2.4 * f
        m.box('end', [x - .13, 7.8, 6.9], [x + .13, 7.8 + 7.5 - f * .5, 7.1], 'light_soft', ('z', 45.0, [x, 7.8, 7]))
        frames.append(m)
    return frames


@model
def double():
    m = Model('a player made of their own outline, 2 blocks tall. Pivot 8,0,8 = the feet; .scale(.94) worn on a player. .glow().unshaded().seeThrough()')
    for name, a, b in (('head', (4, 24, 4), (12, 32, 12)), ('body', (4, 12, 6), (12, 24, 10)), ('arm_l', (12.1, 12, 6), (16, 24, 10)),
                       ('arm_r', (0, 12, 6), (3.9, 24, 10)), ('leg_l', (8.05, 0, 6), (12, 11.9, 10)), ('leg_r', (4, 0, 6), (7.95, 11.9, 10))):
        m.box(name, a, b, '@ghost_face')
    return m


# ------------------------------------------------------------------ the Words

@model
def fallen():
    m = Model('the outline of someone lying dead on the ground, 2 blocks long, its head to the front; three thin layers of light. Pivot 8,0,8. '
              '.glow().unshaded().seeThrough()')
    m.sheet('dark', (8, .08, 8), 16, 32, 'fallen_fill', 'ud', both=False)
    m.sheet('edge_a', (8, .2, 8), 16, 32, 'fallen_edge', 'ud', both=False)
    m.sheet('edge_b', (8, .9, 8), 16.2, 32.4, 'fallen_edge', 'ud', both=False)
    return m


@model
def mirror():
    """0 whole, 1 cracked, 2 burst."""
    frames = []
    w, h = 15.2, 29.4
    for f in range(3):
        m = Model('a tall mirror in a frame of silver drops that shows the worst moment, 2 blocks high: 0 whole, 1 cracked, 2 burst toward the front '
                  '(.frames(3).smooth()). Pivot 8,8,8. .glow().seeThrough()')
        m.extrude('frame', 'mirror_frame', (8, 8.9, 8), 17.6, 1.5)
        for i, pts in enumerate(mirror_shards()):
            xs, ys = [min(1, max(0, p[0])) for p in pts], [min(1, max(0, p[1])) for p in pts]
            a, b, c, d = min(xs), min(ys), max(xs), max(ys)
            cx, cy = sum(xs) / len(xs) - .42, sum(ys) / len(ys) - .4
            out = (0, .035, .5)[f]
            dx, dy, dz = -cx * w * out * 1.6, -cy * h * out * .5, (0, -.25, -5 - (i * 5) % 7)[f]
            x1, y1 = 8 + w / 2 - a * w + dx, 8.0 + h / 2 - b * h + dy
            lo = [x1 - (c - a) * w, y1 - (d - b) * h, 7.95 + i * .03 + dz]
            hi = [x1, y1, 7.97 + i * .03 + dz]
            u, v = i // 2 / 7, i % 2 / 2
            part = ('@mirror_glass', u + a / 7, v + b / 2, u + c / 7, v + d / 2)
            mirror = ('@mirror_glass', u + c / 7, v + b / 2, u + a / 7, v + d / 2)
            mid = [(lo[n] + hi[n]) / 2 for n in range(3)]
            angle = (0.0, 0.0, 45.0 if i % 3 == 0 else -22.5 if i % 3 == 1 else 22.5)[f]
            m.box(f'shard_{i}', lo, hi, None, ('y' if i % 2 else 'x', angle, mid), only=('north', 'south'), faces={'north': part, 'south': mirror})
        frames.append(m)
    return frames


@model
def heart_hold():
    m = Model('You Will Live: a heart held before the chest by threads that come down from a halo of drops, 2.6 blocks. Pivot 8,-13,8 = the '
              'feet. Worn with modelOnTurning. .glow().seeThrough()')
    hx, hy, hz = 8, 6.2, 2.0
    m.extrude('heart', 'heart', (hx, hy, hz), 6.6, 2.2)
    m.ring('hold', (hx, hy, hz), 4.4, (-.13, .13), .26, 'light', axis='z')
    m.ring('hold_b', (hx, hy, hz), 3.5, (-.1, .1), .2, 'light_soft', axis='y')
    m.ring('halo', (8, 25, 8), 8.2, (-.22, .22), .5, 'light')
    m.ring('halo_in', (8, 25, 8), 6.8, (-.1, .1), .2, 'light_soft')
    for i in range(8):
        a = math.tau * (i + .5) / 8
        drop(m, f'd{i}', (8 + 8.2 * math.sin(a), 23.3, 8 + 8.2 * math.cos(a)), .8)
    m.sheet('fingers', (hx, 15.35, hz - 1.5), 14.6, 19.5, 'heart_threads')
    return m


@model
def river_pool():
    m = Model('dark water with rings running out of its middle, 1 block across, on the ground. Pivot 8,0,8. .glow().unshaded().seeThrough()')
    m.sheet('pool', (8, .1, 8), 16, 16, 'river_pool', 'ud', both=False)
    return m


@model
def ripple():
    m = Model('one wave of dark water with a silver crest, 1 block across, on the ground. Pivot 8,0,8. .glow().unshaded().seeThrough()')
    m.sheet('wave', (8, .1, 8), 16, 16, 'ripple', 'ud')
    return m


def main(assets):
    return write(assets, __name__)


if __name__ == '__main__':
    print('\n'.join(main(sys.argv[1])))
