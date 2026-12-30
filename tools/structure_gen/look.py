"""Draws a structure without the game, block colours only: python look.py <textures> out.png build[:from_y[:to_y]] ...
<textures> is the folder assets/minecraft/textures/block of an unpacked Minecraft jar."""
import gzip, io, struct, sys
from pathlib import Path
from PIL import Image, ImageDraw
from structure_kit import DATA

def read(path):
    f = io.BytesIO(gzip.decompress(Path(path).read_bytes()))
    u = lambda fmt: struct.unpack('>' + fmt, f.read(struct.calcsize('>' + fmt)))
    s = lambda: f.read(u('H')[0]).decode()
    def p(t):
        if t in (1, 2, 3, 4, 5, 6): return u(' bhilfd'[t] if t != 4 else 'q')[0]
        if t == 8: return s()
        if t == 9:
            k, n = u('bi'); return [p(k) for _ in range(n)]
        if t == 10:
            out = {}
            while (k := u('b')[0]): name = s(); out[name] = p(k)
            return out
        if t == 11: return [u('i')[0] for _ in range(u('i')[0])]
    f.read(1); s(); return p(10)

COLORS, FIX = {}, {'grass_block': 'grass_block_top', 'water': None, 'chest': 'oak_planks', 'lantern': 'glowstone', 'soul_lantern': 'soul_lantern', 'redstone_wire': 'redstone_block', 'snow': 'snow', 'vine': 'moss_block'}
def color(name, folder):
    if name in COLORS: return COLORS[name]
    stem = FIX.get(name, name)
    tries = [stem, stem + '_top', stem + '_side', stem + '_front', stem + '_side1'] if stem else []
    for cut in ('_stairs', '_slab', '_wall', '_fence_gate', '_fence', '_button', '_pressure_plate', '_carpet', '_trapdoor', '_door', '_wood', '_wall_banner', '_banner', '_bed', '_sign'):
        if stem and stem.endswith(cut):
            base = stem[:-len(cut)]
            tries += [base, base + 's', base + '_planks', base + '_log', base + '_wool', base + '_top', base + '_side']
    c = (64, 110, 190) if name == 'water' else (200, 60, 200)
    for t in tries:
        q = Path(folder) / (t + '.png')
        if q.exists():
            im = Image.open(q).convert('RGBA'); im = im.crop((0, 0, im.width, im.width))
            px = [x for x in im.getdata() if x[3] > 60]
            if px: c = tuple(sum(x[i] for x in px) // len(px) for i in range(3)); break
    COLORS[name] = c
    return c

def draw(name, folder, y0=0, y1=999, s=9, flip=False):
    t = read(DATA / 'structure' / (name + '.nbt')); w, h, d = t['size']
    names = [p['Name'].split(':')[1] for p in t['palette']]; props = [p.get('Properties', {}) for p in t['palette']]
    cells = {tuple(b['pos']): b['state'] for b in t['blocks'] if names[b['state']] not in ('air', 'light') and y0 <= b['pos'][1] <= y1}
    if flip: cells = {(w - 1 - x, y, d - 1 - z): v for (x, y, z), v in cells.items()}
    top = min(h, y1 + 1)
    img = Image.new('RGB', ((w + d) * s + 20, int((w + d) * s / 2 + (top - y0) * s * 1.15) + 30), (206, 218, 230)); dr = ImageDraw.Draw(img)
    X = lambda x, y, z: 10 + d * s + (x - z) * s
    Y = lambda x, y, z: 15 + (top - y) * s * 1.15 + (x + z) * s / 2
    small = ('carpet', 'candle', 'wire', 'button', 'rail', 'plate', 'snow', 'lily', 'pointed', 'lantern', 'chain', 'fence', 'wall', 'bars', 'pane', 'skull', 'head', 'banner', 'sign', 'torch', 'rod', 'vine', 'flower', 'pot', 'cobweb', 'ladder', 'fern', 'short', 'dead_bush', 'roots', 'mushroom')
    for (x, y, z), i in sorted(cells.items(), key=lambda c: (c[0][0] + c[0][2], c[0][1])):
        n, c = names[i], color(names[i], folder); lo, hi, m = 0, 1, 0
        if n.endswith('_slab'): lo, hi = {'top': (.5, 1), 'double': (0, 1)}.get(props[i].get('type'), (0, .5))
        elif n.endswith('_stairs'): hi = .8
        elif any(k in n for k in small): m = .3; hi = .15 if any(k in n for k in ('carpet', 'wire', 'plate', 'snow')) else .9
        a, b, e, g = x + m, x + 1 - m, z + m, z + 1 - m; lo += y; hi += y
        P = lambda px, py, pz: (X(px, py, pz), Y(px, py, pz))
        sh = lambda k: tuple(min(255, int(v * k)) for v in c)
        dr.polygon([P(a, hi, g), P(b, hi, g), P(b, lo, g), P(a, lo, g)], fill=sh(.8))
        dr.polygon([P(b, hi, e), P(b, hi, g), P(b, lo, g), P(b, lo, e)], fill=sh(.62))
        dr.polygon([P(a, hi, e), P(b, hi, e), P(b, hi, g), P(a, hi, g)], fill=sh(1.08))
    return img

if __name__ == '__main__':
    pics = []
    for arg in sys.argv[3:]:
        q = arg.split(':'); pics.append(draw(q[0], sys.argv[1], int(q[1]) if len(q) > 1 and q[1] else 0, int(q[2]) if len(q) > 2 and q[2] else 999, flip=len(q) > 3))
    out = Image.new('RGB', (sum(p.width for p in pics), max(p.height for p in pics)), (206, 218, 230)); x = 0
    for p in pics: out.paste(p, (x, out.height - p.height)); x += p.width
    out.save(sys.argv[2])
