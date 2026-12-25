"""The page of the Edicts as the game would draw it, without the game: the numbers come out of EdictScreen.java, the pictures are the real ones,
the letters a plain pixel font as wide as Minecraft's. It says so when two texts or boxes would touch or something leaves its place.

python3 tools/model_gen/fate_spindle/edict_screen.py [out.png [out_small.png]]        427 x 240 and 320 x 240, three times as large
"""
import math
import os
import re
import sys

from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', '..')
JAVA = os.path.join(ROOT, 'src/main/java/net/lukario/circleofinevitability')
GUI = os.path.join(ROOT, 'src/main/resources/assets/circle_of_inevitability/textures/gui')
CODE = open(os.path.join(JAVA, 'client/fate_spindle/EdictScreen.java'), encoding='utf-8').read()

N = {}
for line in re.findall(r'private static final (?:int|float) (?!\[)([^;]+);', CODE):
    for name, value in re.findall(r'([A-Z][A-Z_]*) = ([^,]+)', line):
        N[name] = int(value, 16) if value.startswith('0x') else eval(value, {}, N)
BAND = eval(re.search(r'BAND = \{([^}]+)\}', CODE)[1], {}, N)
ROWS = (1, 2, 2)
WHO, WHEN, THEN, LAWS = 0, 1, 2, 3

# ------------------------------------------------------------------ letters: 5 columns each, the lowest bit on top

GLYPHS = '''0000000000 00005F0000 0007000700 147F147F14 242A7F2A12 2313086462 3649562050 0008070300 001C224100 0041221C00 2A1C7F1C2A 08083E0808
0080703000 0808080808 0000606000 2010080402 3E5149453E 00427F4000 7249494946 2141494D33 1814127F10 2745454539 3C4A494931 4121110907
3649494936 464949291E 0000140000 0040340000 0008142241 1414141414 0041221408 0201590906 3E415D594E 7C1211127C 7F49494936 3E41414122
7F4141413E 7F49494941 7F09090901 3E41415173 7F0808087F 00417F4100 2040413F01 7F08142241 7F40404040 7F021C027F 7F0408107F 3E4141413E
7F09090906 3E4151215E 7F09192946 2649494932 03017F0103 3F4040403F 1F2040201F 3F4038403F 6314081463 0304780403 6159494D43'''.split()
LOWER = '''2054547840 7F28444438 3844444428 384444287F 3854545418 00087E0902 18A4A49C78 7F08040478 00447D4000 2040403D00 7F10284400 00417F4000 7C04780478
7C08040478 3844444438 FC18242418 18242418FC 7C08040408 4854545424 04043F4424 3C4040207C 1C2040201C 3C4030403C 4428102844 4C9090907C 4464544C44'''.split()
FONT = {chr(32 + i): [int(g[j:j + 2], 16) for j in range(0, 10, 2)] for i, g in enumerate(GLYPHS)}
FONT.update({chr(97 + i): [int(g[j:j + 2], 16) for j in range(0, 10, 2)] for i, g in enumerate(LOWER)})
FONT.update({'i': [0x7D], 'l': [0x3F, 0x40], 't': [4, 0x3F, 0x44], 'f': [8, 0x7E, 9, 9], 'k': [0x7F, 0x10, 0x28, 0x44], 'I': [0x41, 0x7F, 0x41], '.': [0x40], ',': [0xC0], ':': [0x44], ';': [0xC4],
             "'": [3], '!': [0x5F], '(': [0x1C, 0x22, 0x41], ')': [0x41, 0x22, 0x1C], '"': [3, 0, 3], ' ': [0, 0, 0]})


def width(text):
    return sum(len(FONT[c]) + 1 for c in text)


def split(text, room):
    lines = []
    for part in text.split('\n'):
        now = ''
        for word in part.split(' '):
            longer = (now + ' ' + word) if now else word
            if now and width(longer) > room:
                lines.append(now)
                now = word
            else:
                now = longer
        lines.append(now)
    return lines


# ------------------------------------------------------------------ the words of the laws, out of the Java too

def words():
    here = os.path.join(JAVA, 'item/artifacts/uniqueness/fate_spindle')
    whens, thens = open(os.path.join(here, 'EdictWhens.java'), encoding='utf-8').read(), open(os.path.join(here, 'EdictThens.java'), encoding='utf-8').read()
    when = [(d.lower(), they, i) for d, they, i in re.findall(r'add\(Deeds\.(\w+), "([^"]+)", "([^"]+)"', whens)]
    then = [(i, say, kind == 'harm') for kind, i, say in re.findall(r'(harm|blessing)\("(\w+)", "([^"]+)"', thens)]
    return when, then


WHENS, THENS = words()
WHOS = ['enemies', 'everyone', 'friends', 'me']


def sentence(who, when, then):
    they, i = next((a, b) for d, a, b in WHENS if d == when)
    say = next(s for d, s, _ in THENS if d == then).replace('{their}', 'my' if who == 'me' else 'their').replace('{do}', i).replace('{seconds}', 'ten seconds')
    return {'enemies': f'Whoever of my enemies {they} shall {say}.', 'friends': f'Whoever of my friends {they} shall {say}.', 'everyone': f'Whoever {they}, myself included, shall {say}.',
            'me': f'When I {i}, I shall {say}.'}[who]


# ------------------------------------------------------------------ drawing

class Page:
    def __init__(self, w, h, k=3):
        self.w, self.h, self.k = w, h, k
        self.img = Image.new('RGBA', (w * k, h * k), (58, 74, 52, 255))
        self.taken, self.trouble = [], []

    def fill(self, x0, y0, x1, y1, color, color2=None):
        k = self.k
        if x1 <= x0 or y1 <= y0:
            return
        layer = Image.new('RGBA', (round((x1 - x0) * k), round((y1 - y0) * k)))
        for row in range(layer.height):
            t = row / max(1, layer.height - 1)
            a, b = color, color2 if color2 is not None else color
            c = tuple(round(((a >> s) & 255) + (((b >> s) & 255) - ((a >> s) & 255)) * t) for s in (16, 8, 0, 24))
            layer.paste(c, (0, row, layer.width, row + 1))
        self.img.alpha_composite(layer, (max(0, round(x0 * k)), max(0, round(y0 * k))))

    def outline(self, x, y, w, h, c):
        for box in ((x, y, x + w, y + 1), (x, y + h - 1, x + w, y + h), (x, y + 1, x + 1, y + h - 1), (x + w - 1, y + 1, x + w, y + h - 1)):
            self.fill(*box, c)

    def text(self, text, x, y, color, size=1.0, inside=None):
        self.claim(text, x, y, x + (width(text) - 1) * size, y + 8 * size, inside)
        for shadow in (1, 0):
            c = ((color & 0xFCFCFC) >> 2 | 0xFF000000) if shadow else color
            at = x + shadow * size
            for ch in text:
                for col, bits in enumerate(FONT[ch]):
                    for row in range(8):
                        if bits >> row & 1:
                            self.fill(at + col * size, y + (row + shadow) * size, at + (col + 1) * size, y + (row + 1 + shadow) * size, c)
                at += (len(FONT[ch]) + 1) * size

    def claim(self, what, x0, y0, x1, y1, inside=None):
        a, b, c, d = inside or (0, 0, self.w, self.h)
        if x0 < a or y0 < b or x1 > c or y1 > d:
            self.trouble.append(f'{what!r} leaves its place: {x0:.1f},{y0:.1f} to {x1:.1f},{y1:.1f}, not in {a},{b} to {c},{d}')
        for other, p, q, r, s in self.taken:
            if x0 < r and p < x1 and y0 < s and q < y1:
                self.trouble.append(f'{what!r} touches {other!r}')
        self.taken.append((what, x0, y0, x1, y1))

    def picture(self, name, x, y, tint=0xFFFFFFFF, crop=None, claim=True):
        img = Image.open(os.path.join(GUI, 'fate_spindle', name + '.png')).convert('RGBA')
        if crop:
            img = img.crop(crop)
        if claim:
            self.claim(name, x, y, x + img.width, y + img.height)
        r, g, b, a = ((tint >> s & 255) / 255 for s in (16, 8, 0, 24))
        img = Image.merge('RGBA', [band.point(lambda v, f=f: round(v * f)) for band, f in zip(img.split(), (r, g, b, a))])
        self.img.alpha_composite(img.resize((img.width * self.k, img.height * self.k), Image.NEAREST), (x * self.k, y * self.k))


def high(lines, size):
    return (len(lines) * 10 - 2) * size


def written(text, room):
    size = next((s for s in (2, 1.75, 1.5, 1.25) if high(split(text, int(room / s)), s) <= N['WORDS_H'] - 4), 1)
    wide = int(room / size)
    lines = split(text, wide)
    for less in range(wide - 4, wide // 2, -4):
        closer = split(text, less)
        if len(lines) == 1 or len(closer) > len(lines):
            break
        lines = closer
    return size, lines


def clamp(v, a, b):
    return max(a, min(b, v))


def draw(width_, height, picked, laws, wait=0, notices=(), over=None, most=3):
    """laws: (slot, (who, when, then), ticks left, breaches); over: (band, number) of the choice under the mouse."""
    p = Page(width_, height)
    W = max(N['LEAST_W'], min(N['MOST_W'], width_ - 4))
    left, top = max(0, (width_ - W) // 2), max(0, (height - N['H']) // 2)
    laws_w = clamp(W // 5, 62, 84)
    desk_x, desk_y, desk_w, laws_x = left + 4, top + N['HEAD'], W - 12 - laws_w, left + W - 4 - laws_w
    words_y = desk_y + N['DESK_H'] + 2
    foot_y = words_y + N['WORDS_H'] + 3
    button_x = left + W - 4 - N['BUTTON_W']
    CELL_H, LABEL_H, CARD_H, DESK_H, WORDS_H = (N[n] for n in ('CELL_H', 'LABEL_H', 'CARD_H', 'DESK_H', 'WORDS_H'))
    TEXT, DIM, LOCKED, SILVER, RIVER, CUT, GOLD = (N[n] for n in ('TEXT', 'DIM', 'LOCKED', 'SILVER', 'RIVER', 'CUT', 'GOLD'))
    harms = {t: h for t, _, h in THENS}
    bands = [[(w, 'who_' + w, DIM) for w in WHOS], [(d, 'when_' + d, DIM) for d, _, _ in WHENS], [(t, 'then_' + t, N['HARMS'] if h else N['BLESSES']) for t, _, h in THENS]]
    open_ = lambda who, then: not (who == 'me' and harms[then])
    whole = open_(picked[0], picked[2])
    if top + N['H'] > height or foot_y + N['BUTTON_H'] > top + N['H'] - 2 or BAND[THEN] + 2 * CELL_H > DESK_H:
        p.trouble.append('the parts do not fit into the height')

    columns = lambda b: len(bands[b]) if b == WHO else N['COLUMNS'] if len(bands[b]) <= N['COLUMNS'] * ROWS[b] else max(N['COLUMNS'], desk_w // N['CELL_LEAST'])
    own = lambda b: 1 if b == WHO else 0
    cell_w = lambda b: desk_w // (columns(b) + own(b))
    cell_x = lambda b, i: desk_x + (desk_w - (columns(b) + own(b)) * cell_w(b)) // 2 + (i % columns(b) + own(b)) * cell_w(b)
    cell_y = lambda b, i: desk_y + BAND[b] + i // columns(b) * CELL_H
    drop_x = lambda b, i: cell_x(b, i) + (cell_w(b) - 26) // 2
    at = lambda b: [c[0] for c in bands[b]].index(picked[b])

    p.fill(0, 0, width_, height, 0x88060810, 0xB0060810)
    p.fill(left, top, left + W, top + N['H'], N['EDGE'])
    p.fill(left + 1, top + 1, left + W - 1, top + N['H'] - 1, N['PANEL'])
    p.text('The Edicts', left + 6, top + 4, TEXT)
    holds = 'A law holds for 60 s, 48 blocks round you'
    p.text(holds, left + W - 6 - width(holds), top + 4, DIM)

    p.fill(desk_x, desk_y, desk_x + desk_w, desk_y + DESK_H, N['DEEP'], N['COLUMN'])
    for x, u in ((desk_x, 0), (desk_x + desk_w - 16, 16)):
        p.picture('edict_corners', x, desk_y, 0xB0FFFFFF, (u, 0, u + 16, 16), False)
    titles = ('Who', 'When', 'Then')
    for b in range(3):
        beam = desk_y + 1 if b == WHO else desk_y + BAND[b] - 5
        rows = -(-len(bands[b]) // columns(b))
        p.fill(cell_x(WHO, 0) if b == WHO else desk_x + 7 + width(titles[b]), beam, desk_x + desk_w - 3, beam + 1, 0x608FB4D8)
        for i in range(min(columns(b), len(bands[b]))):
            t = drop_x(b, i) + 4
            p.fill(t, beam + 1, t + 1, desk_y + BAND[b] + (CELL_H if rows > 1 else 0), 0x30D8E2EE)
    way = [(drop_x(b, at(b)) + 4, cell_y(b, at(b)) + 9) for b in range(3)] + [(desk_x + desk_w // 2, words_y)]
    done = 0
    for a, b in zip(way, way[1:]):
        far = max(1, math.hypot(b[0] - a[0], b[1] - a[1]))
        for s in range(math.ceil(far)):
            x, y = round(a[0] + (b[0] - a[0]) * s / far), round(a[1] + (b[1] - a[1]) * s / far)
            light = whole and (done + s - 10 + 2400) % 24 < 4
            p.fill(x, y, x + 1, y + (2 if light else 1), 0xE0FFFFFF if light else 0xA0A8BCD4 if whole else 0xB08A4450)
        done += far
    for b in range(3):
        ty = desk_y + BAND[WHO] + 9 if b == WHO else desk_y + BAND[b] - LABEL_H
        if b != WHO:
            p.fill(desk_x + 3, ty, desk_x + 5 + width(titles[b]), ty + 8, N['DEEP'])
        p.text(titles[b], desk_x + 4, ty, RIVER)
        for i, (name, icon, color) in enumerate(bands[b]):
            x, y, w, dx = cell_x(b, i), cell_y(b, i), cell_w(b), drop_x(b, i)
            lit, is_open, hover = i == at(b), b != THEN or open_(picked[0], name), over == (b, i)
            if lit:
                p.fill(x + 1, y, x + w - 1, y + CELL_H, 0x608FB4D8 if is_open else 0x40D06070)
                p.fill(x + 1, y, x + w - 1, y + 1, 0xC0D8E2EE if is_open else 0xA0D06070)
                p.fill(x + 1, y + CELL_H - 1, x + w - 1, y + CELL_H, 0xC0D8E2EE if is_open else 0xA0D06070)
            elif hover:
                p.fill(x + 1, y, x + w - 1, y + CELL_H, 0x388FB4D8)
            tint = 0xFFFFFFFF if is_open else 0xFF50545E
            p.picture('edict_drop_lit' if lit and is_open else 'edict_drop', dx, y, tint)
            p.picture(icon, dx + 10, y + 1, tint)
            label = name.replace('_', ' ')
            if width(label) - 1 > w - 1:
                p.trouble.append(f'{label!r} is cut')
            p.text(label, x + (w - width(label) + 1) // 2, y + 18, LOCKED if not is_open else 0xFFFFFFFF if lit else TEXT if hover else color, inside=(x, y, x + w, y + CELL_H))

    p.fill(laws_x, desk_y, laws_x + laws_w, desk_y + DESK_H, N['COLUMN'])
    p.text('Laws', laws_x + 3, desk_y + 2, RIVER)
    same = any(law[1] == picked for law in laws)
    count = f'{len(laws)}/{most}'
    p.text(count, laws_x + laws_w - 3 - width(count), desk_y + 2, CUT if len(laws) >= most and not same else DIM)
    for place in range(min(most, (DESK_H - 12) // CARD_H)):
        y = desk_y + 12 + place * CARD_H
        law = next((one for one in laws if one[0] == place), None)
        if law is None:
            p.outline(laws_x + 2, y, laws_w - 4, CARD_H - 2, 0x30D8E2EE)
            p.picture('edict_drop', laws_x + laws_w // 2 - 5, y + 14, 0x50FFFFFF)
            continue
        _, key, ticks, broken = law
        harm, room, box = harms[key[2]], laws_w - 6, (laws_x + 2, y, laws_x + laws_w - 1, y + CARD_H - 1)
        p.fill(laws_x + 1, y, laws_x + laws_w - 1, y + CARD_H - 1, N['BUTTON'])
        p.fill(laws_x + 1, y, laws_x + 2, y + CARD_H - 1, 0xFFB03A4A if harm else N['BLESSES'])
        if key == picked:
            p.outline(laws_x + 1, y, laws_w - 2, CARD_H - 1, 0x90D8E2EE)
        apart = (laws_w - 13 - 48) // 2
        if apart > 1:
            p.fill(laws_x + 3, y + 9, laws_x + 3 + 48 + 2 * apart, y + 10, 0x80D8E2EE)
        for b, kind in enumerate(('who_', 'when_', 'then_')):
            p.picture(kind + key[b], laws_x + 3 + b * (16 + apart), y + 1)
        p.text(key[1].replace('_', ' '), laws_x + 4, y + 18, TEXT, inside=box)
        p.text(key[2].replace('_', ' '), laws_x + 4, y + 27, N['HARMS'] if harm else N['BLESSES'], inside=box)
        p.text('x', laws_x + laws_w - 8, y + 1, CUT, inside=box)
        seconds = (ticks + 19) // 20
        clock = f'{seconds // 60}:{seconds % 60:02d}'
        p.text(clock, laws_x + 4, y + 36, GOLD if ticks <= 200 else DIM, inside=box)
        if broken:
            say = f'broken {broken}'
            if width(say) + width(clock) + 6 > room:
                say = f'{broken}x'
            p.text(say, laws_x + laws_w - 4 - width(say), y + 36, CUT, inside=box)
        p.fill(laws_x + 3, y + CARD_H - 3, laws_x + 3 + room, y + CARD_H - 2, N['DEEP'])
        p.fill(laws_x + 3, y + CARD_H - 3, laws_x + 3 + room * ticks // 1200, y + CARD_H - 2, GOLD if ticks <= 200 else RIVER)

    w = W - 8
    p.fill(desk_x, words_y, desk_x + w, words_y + WORDS_H, N['COLUMN'])
    p.fill(desk_x, words_y, desk_x + w, words_y + 1, 0x808FB4D8)
    shown = list(picked)
    if over:
        shown[over[0]] = bands[over[0]][over[1]][0]
    size, lines = written(sentence(*shown), w - 12)
    for i, one in enumerate(lines[:3]):
        p.text(one, desk_x + w / 2 + (-(width(one) // 2)) * size, words_y + 1 + (WORDS_H - high(lines, size)) / 2 + i * 10 * size, RIVER if over else 0xFFFFFFFF if whole else CUT, size,
               (desk_x, words_y + 1, desk_x + w, words_y + WORDS_H))

    line = 0
    for text, color in notices:
        lines = split(text, W - 14 - N['BUTTON_W'])
        if line + len(lines) > 2 and line > 0:
            continue
        for one in lines[:2]:
            p.text(one, desk_x + 2, foot_y + 1 + 10 * line, N[color], inside=(desk_x, foot_y, button_x, top + N['H'] - 1))
            line += 1
        if line >= 2:
            break
    ready = whole and wait == 0 and (len(laws) < most or same)
    bw, bh = N['BUTTON_W'], N['BUTTON_H']
    p.fill(button_x, foot_y, button_x + bw, foot_y + bh, SILVER if ready else N['EDGE'])
    p.fill(button_x + 1, foot_y + 1, button_x + bw - 1, foot_y + bh - 1, N['BUTTON'])
    if wait:
        p.fill(button_x + 1, foot_y + 1, button_x + 1 + (bw - 2) - (bw - 2) * wait // 400, foot_y + bh - 1, 0xFF343E54)
    p.picture('edict_quill', button_x + 4, foot_y + 2, 0xFFFFFFFF if ready else 0xFF606470)
    say = f'Again in {(wait + 19) // 20} s' if wait else 'Speak it'
    p.text(say, button_x + 58 - width(say) // 2, foot_y + 6, 0xFFFFFFFF if ready else DIM if wait else LOCKED, inside=(button_x, foot_y, button_x + bw, foot_y + bh))
    return p


BINDS, JUDGE, BLESSING = ('Binds you too, and a third stronger.', 'GOLD'), ("Broken three times: the Judge's blade.", 'DIM'), ('A blessing. Nobody can break it.', 'DIM')
SCENES = {
    'plain': (('enemies', 'jumps', 'lightning'), [], 0, [JUDGE]),
    'everyone': (('everyone', 'draws', 'thread'), [(0, ('enemies', 'jumps', 'lightning'), 860, 3), (1, ('friends', 'strikes', 'healed'), 170, 0)], 270, [BINDS, JUDGE]),
    'full': (('friends', 'consumes', 'good_luck'), [(0, ('enemies', 'consumes', 'not_again'), 1100, 12), (1, ('me', 'blocks', 'healed'), 600, 0), (2, ('everyone', 'ability', 'silenced'), 90, 128)], 0,
             [('3 laws stand already. Take one back, or wait until one ends.', 'CUT'), BLESSING]),
    'me': (('me', 'still', 'thrown'), [(1, ('enemies', 'runs', 'slowed'), 700, 1)], 0, [('A law for yourself alone can only bless you.', 'CUT')]),
}


def main(out='/tmp/edict_screen.png', small='/tmp/edict_screen_small.png'):
    fine = True
    for path, w in ((out, 427), (small, 320)):
        pages = [draw(w, 240, *scene) for scene in SCENES.values()]
        sheet = Image.new('RGB', (2 * w * 3 + 6, 2 * 720 + 6))
        for i, page in enumerate(pages):
            sheet.paste(page.img.convert('RGB'), (i % 2 * (w * 3 + 6), i // 2 * 726))
            for trouble in page.trouble:
                fine = False
                print(w, list(SCENES)[i], trouble)
        sheet.save(path)
    for w in (427, 400, 380, 360, 340, 320, 640):                    # every sentence there can be, at every width
        for who in WHOS:
            for d, _, _ in WHENS:
                for t, _, _ in THENS:
                    size, lines = written(sentence(who, d, t), max(N['LEAST_W'], min(N['MOST_W'], w - 4)) - 20)
                    if high(lines, size) > N['WORDS_H'] - 4:
                        fine = False
                        print(w, 'too long:', sentence(who, d, t))
    print('nothing touches, nothing is cut' if fine else 'SEE ABOVE')


if __name__ == '__main__':
    main(*sys.argv[1:])
