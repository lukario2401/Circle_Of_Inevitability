"""Builds structure files (.nbt) in Python: the same files a structure block saves, so /place template and world generation read them.

    from structure_kit import Build, pick
    b = Build(9, 6, 9)                                  # width (x), height (y), depth (z)
    b.box(0, 0, 0, 8, 0, 8, 'stone_bricks')             # a filled box, both corners included
    b.walls(0, 1, 0, 8, 4, 8, 'oak_planks')             # only its four sides
    b.set(4, 1, 4, 'barrel[facing=up]', loot='chests/ritual_site')
    b.spot('ritual_guard', 4, 1, 6)                     # a spot marker: who or what appears there (structure/Spots.java)
    b.save('ritual_site/stone_circle')                  # data/circle_of_inevitability/structure/ritual_site/stone_circle.nbt

A cell that is never set stays empty in the file: whatever is in the world there is kept. 'air' clears it.
Block names may leave out "minecraft:". A block can also be a function (x, y, z) -> name, or a list to pick from (see pick).
Fences, panes, walls and stair corners connect by themselves when the structure is placed.
"""
import gzip
import math
import random
import struct
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
DATA = ROOT / 'src/main/resources/data/circle_of_inevitability'
MOD = 'circle_of_inevitability'
DATA_VERSION = 4903                      # Minecraft 26.2 (SharedConstants.WORLD_VERSION)
SIDES = {'north': (0, -1), 'south': (0, 1), 'west': (-1, 0), 'east': (1, 0)}
TURNED = {'north': 'east', 'east': 'south', 'south': 'west', 'west': 'north'}
BACK = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}


def pick(rng, **odds):
    """A block chosen at random each time: pick(rng, stone_bricks=6, mossy_stone_bricks=3, cracked_stone_bricks=1)."""
    names, weights = list(odds), list(odds.values())
    return lambda x, y, z: rng.choices(names, weights)[0]


class Build:
    def __init__(self, w, h, d, seed=1):
        self.w, self.h, self.d = w, h, d
        self.cells = {}                  # (x, y, z) -> (state, nbt)
        self.entities = []               # ((x, y, z), nbt)
        self.rng = random.Random(seed)

    # ---- blocks
    def inside(self, x, y, z):
        return 0 <= x < self.w and 0 <= y < self.h and 0 <= z < self.d

    def set(self, x, y, z, block, nbt=None, loot=None, only_empty=False):
        if not self.inside(x, y, z) or only_empty and self.solid(x, y, z):
            return
        if callable(block):
            block = block(x, y, z)
        if isinstance(block, (list, tuple)):
            block = self.rng.choice(block)
        if block is None:
            self.cells.pop((x, y, z), None)
            return
        if loot:
            nbt = dict(nbt or {}, LootTable=f'{MOD}:{loot}')
            nbt.setdefault('id', 'minecraft:' + block.split('[')[0].split(':')[-1])
        self.cells[x, y, z] = (block if ':' in block.split('[')[0] else 'minecraft:' + block, nbt)

    def get(self, x, y, z):
        cell = self.cells.get((x, y, z))
        return cell[0].split('[')[0].split(':')[1] if cell else None

    def solid(self, x, y, z):
        return self.get(x, y, z) not in (None, 'air')

    def clear(self, x, y, z):
        self.cells.pop((x, y, z), None)

    def box(self, x0, y0, z0, x1, y1, z1, block, **more):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                for x in range(min(x0, x1), max(x0, x1) + 1):
                    self.set(x, y, z, block, **more)

    def walls(self, x0, y0, z0, x1, y1, z1, block):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.set(x, y, z0, block), self.set(x, y, z1, block)
            for z in range(z0 + 1, z1):
                self.set(x0, y, z, block), self.set(x1, y, z, block)

    def disc(self, cx, y, cz, r, block, inner=-1.0, **more):
        for z in range(self.d):
            for x in range(self.w):
                if inner < math.hypot(x - cx, z - cz) <= r:
                    self.set(x, y, z, block, **more)

    def loot(self, x, y, z, table, block='barrel[facing=up]'):
        self.set(x, y, z, block, loot=table)

    def door(self, x, y, z, facing, kind='spruce_door', hinge='left', open_=False):
        for i, half in enumerate(('lower', 'upper')):
            self.set(x, y + i, z, f'{kind}[facing={facing},half={half},hinge={hinge},open={str(open_).lower()}]')

    def bed(self, x, y, z, facing, color='red'):
        dx, dz = SIDES[facing]
        self.set(x, y, z, f'{color}_bed[facing={facing},part=foot]', nbt={'id': 'minecraft:bed'})
        self.set(x + dx, y, z + dz, f'{color}_bed[facing={facing},part=head]', nbt={'id': 'minecraft:bed'})

    def sign(self, x, y, z, lines, state):
        text = [''] * 4
        text[:len(lines)] = lines
        self.set(x, y, z, state, nbt={'id': 'minecraft:sign', 'front_text': {'messages': text, 'color': 'black', 'has_glowing_text': Byte(0)},
                                      'is_waxed': Byte(1)})

    def lectern(self, x, y, z, facing, title, author, pages):
        book = {'id': 'minecraft:written_book', 'count': 1, 'components': {'minecraft:written_book_content': {
            'title': {'raw': title}, 'author': author, 'pages': [{'raw': page} for page in pages], 'resolved': Byte(1)}}}
        self.set(x, y, z, f'lectern[facing={facing},has_book=true]', nbt={'id': 'minecraft:lectern', 'Book': book, 'Page': 0})

    # ---- who and what appears
    def entity(self, kind, x, y, z, **nbt):
        self.entities.append(((float(x), float(y), float(z)), dict(nbt, id=kind if ':' in kind else 'minecraft:' + kind)))

    def spot(self, role, x, y, z, yaw=0.0):
        """A spot marker on the floor of that cell. The roles are in Spots.java; add ':50%' for a chance."""
        self.entity('marker', x + .5, y, z + .5, Tags=['coi_spot.' + role], Rotation=Floats([yaw, 0.0]))

    def painting(self, x, y, z, facing, variant):
        self.entity('painting', x + .5, y + .5, z + .5, variant='minecraft:' + variant, facing=Byte({'south': 0, 'west': 1, 'north': 2, 'east': 3}[facing]),
                    block_pos=Ints([x, y, z]))

    # ---- ageing
    def weather(self, swaps, chance, seed=0):
        """swaps: {'stone_bricks': ['mossy_stone_bricks', 'cracked_stone_bricks']}: this share of them turns old."""
        rng = random.Random(seed)
        for at in sorted(self.cells):
            state, nbt = self.cells[at]
            name = state.split('[')[0].split(':')[1]
            if name in swaps and rng.random() < chance:
                self.set(*at, rng.choice(swaps[name]) + ('[' + state.split('[')[1] if '[' in state else ''), nbt=nbt)

    def erode(self, chance, keep=lambda x, y, z: False, seed=0):
        """Lets blocks fall out: chance(x, y, z) -> 0..1. What stands on nothing afterwards goes too."""
        rng = random.Random(seed)
        for at in sorted(self.cells, key=lambda c: (c[1], c[0], c[2])):
            if not keep(*at) and self.solid(*at) and rng.random() < chance(*at):
                self.set(*at, 'air')

    def drop_loose(self, floor=1):
        """Takes away blocks that no longer hang on anything connected to the layers up to 'floor'."""
        solid = {at for at in self.cells if self.solid(*at)}
        todo = [at for at in solid if at[1] <= floor]
        held = set(todo)
        while todo:
            x, y, z = todo.pop()
            for n in ((x + 1, y, z), (x - 1, y, z), (x, y + 1, z), (x, y - 1, z), (x, y, z + 1), (x, y, z - 1)):
                if n in solid and n not in held:
                    held.add(n), todo.append(n)
        for at in solid - held:
            self.set(*at, 'air')

    def paste(self, other, dx, dy, dz, turns=0):
        """Puts another build in here, turned clockwise 'turns' times."""
        for (x, y, z), (state, nbt) in other.cells.items():
            w, d = other.w, other.d
            for _ in range(turns % 4):
                x, z, state, w, d = d - 1 - z, x, turn(state), d, w
            if self.inside(x + dx, y + dy, z + dz):
                self.cells[x + dx, y + dy, z + dz] = (state, nbt)
        for (x, y, z), nbt in other.entities:
            w, d = other.w, other.d
            for _ in range(turns % 4):
                x, z, w, d = d - z, x, d, w
            self.entities.append(((x + dx, y + dy, z + dz), dict(nbt)))

    # ---- the file
    def save(self, name):
        palette, index, blocks = [], {}, []
        for (x, y, z), (state, nbt) in sorted(self.cells.items(), key=lambda c: (c[0][1], c[0][2], c[0][0])):
            if state not in index:
                index[state] = len(palette)
                kind, _, rest = state.partition('[')
                entry = {'Name': kind}
                if rest:
                    entry['Properties'] = dict(p.split('=') for p in rest[:-1].split(','))
                palette.append(entry)
            block = {'pos': [x, y, z], 'state': index[state]}
            if nbt:
                block['nbt'] = nbt
            blocks.append(block)
        entities = [{'pos': Doubles(at), 'blockPos': [math.floor(v) for v in at], 'nbt': dict(nbt, Pos=Doubles(at))} for at, nbt in self.entities]
        path = DATA / 'structure' / (name + '.nbt')
        path.parent.mkdir(parents=True, exist_ok=True)
        raw = b'\x0a\x00\x00' + payload({'size': [self.w, self.h, self.d], 'palette': palette, 'blocks': blocks, 'entities': entities, 'DataVersion': DATA_VERSION})
        path.write_bytes(gzip.compress(raw, mtime=0))
        print(f'{name}: {self.w}x{self.h}x{self.d}, {len(blocks)} blocks, {len(entities)} entities')
        return self


def turn(state):
    """A block state turned a quarter clockwise."""
    kind, _, rest = state.partition('[')
    if not rest:
        return state
    props = dict(p.split('=') for p in rest[:-1].split(','))
    if props.get('facing') in TURNED:
        props['facing'] = TURNED[props['facing']]
    if props.get('axis') in ('x', 'z'):
        props['axis'] = 'z' if props['axis'] == 'x' else 'x'
    if 'rotation' in props:
        props['rotation'] = str((int(props['rotation']) + 4) % 16)
    sides = {TURNED[s]: props.pop(s) for s in SIDES if s in props}
    props.update(sides)
    return kind + '[' + ','.join(f'{k}={v}' for k, v in props.items()) + ']'


# ------------------------------------------------------------------ NBT, only what structure files need

class Byte(int): pass
class Doubles(list): pass
class Floats(list): pass
class Ints(list): pass


def tag_of(v):
    if isinstance(v, Byte) or isinstance(v, bool): return 1
    if isinstance(v, int): return 3
    if isinstance(v, float): return 6
    if isinstance(v, str): return 8
    if isinstance(v, Ints): return 11
    if isinstance(v, (list, tuple)): return 9
    if isinstance(v, dict): return 10
    raise TypeError(type(v))


def text(s):
    raw = s.encode('utf-8')
    return struct.pack('>H', len(raw)) + raw


def payload(v):
    tag = tag_of(v)
    if tag == 1: return struct.pack('>b', v)
    if tag == 3: return struct.pack('>i', v)
    if tag == 6: return struct.pack('>d', v)
    if tag == 8: return text(v)
    if tag == 11: return struct.pack('>i', len(v)) + b''.join(struct.pack('>i', i) for i in v)
    if tag == 10: return b''.join(bytes([tag_of(x)]) + text(k) + payload(x) for k, x in v.items()) + b'\x00'
    if isinstance(v, Doubles): return b'\x06' + struct.pack('>i', len(v)) + b''.join(struct.pack('>d', x) for x in v)
    if isinstance(v, Floats): return b'\x05' + struct.pack('>i', len(v)) + b''.join(struct.pack('>f', x) for x in v)
    kind = tag_of(v[0]) if v else 0
    return bytes([kind]) + struct.pack('>i', len(v)) + b''.join(payload(x) for x in v)
