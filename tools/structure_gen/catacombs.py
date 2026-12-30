"""The Catacombs of Trier: python tools/structure_gen/catacombs.py
Pieces of a maze (structure/MazeStructure puts them together). A cell is 11 x 8 x 11: floor at y 0, passages 3 wide in the middle of a side.
Which sides are open as drawn (the maze turns them):  dead_end north | straight north, south | corner north, east | tee north, east, west | cross all.
A new cell: a function here, a line in CELLS, and its name in data/.../worldgen/structure/catacombs_of_trier.json."""
import math

from structure_kit import BACK, SIDES, Build, pick

N, H, C = 11, 8, 5
OPEN = {'dead_end': ('north',), 'straight': ('north', 'south'), 'corner': ('north', 'east'), 'tee': ('north', 'east', 'west'), 'cross': ('north', 'east', 'south', 'west')}


def style(floor, rng):
    if floor == 'upper':                                                 # pale stone, old bones
        return dict(wall=pick(rng, tuff_bricks=6, polished_tuff=2, tuff=2, cobblestone=1, calcite=1), floor=pick(rng, packed_mud=3, tuff=3, gravel=1, coarse_dirt=1, polished_tuff=2),
                    trim='chiseled_tuff_bricks', stair='tuff_brick_stairs', slab='tuff_brick_slab', post='tuff_brick_wall', block='tuff_bricks', candle='white')
    return dict(wall=pick(rng, deepslate_bricks=6, cracked_deepslate_bricks=2, deepslate_tiles=2, cobbled_deepslate=1), floor=pick(rng, deepslate_tiles=4, cracked_deepslate_tiles=2, soul_soil=2, cobbled_deepslate=1),
                trim='chiseled_deepslate', stair='deepslate_brick_stairs', slab='deepslate_brick_slab', post='deepslate_brick_wall', block='deepslate_bricks', candle='black')


def blank(floor, opens, seed):
    """A solid cell with its passages cut, vaulted, and the marker that asks for a candle."""
    b = Build(N, H, N, seed)
    s = style(floor, b.rng)
    b.box(0, 0, 0, N - 1, H - 1, N - 1, s['wall']), b.box(4, 1, 4, 6, 5, 6, 'air')
    for side in opens:
        dx, dz = SIDES[side]
        for k in range(2, 6):
            for w in (-1, 0, 1):
                x, z = C + dx * k + (w if dz else 0), C + dz * k + (w if dx else 0)
                b.box(x, 1, z, x, 4, z, 'air')
                b.set(x, 0, z, s['floor'])
                if w == 0:
                    b.set(x, 5, z, 'air')
                else:                                                    # the spring of the vault
                    into = ('west' if w < 0 else 'east') if dz else ('north' if w < 0 else 'south')
                    b.set(x, 4, z, f"{s['stair']}[facing={into},half=top]")
        for w in (-2, 2):                                                # an arch where two cells meet
            x, z = C + dx * 5 + (w if dz else 0), C + dz * 5 + (w if dx else 0)
            b.set(x, 1, z, s['trim'])
        b.set(C + dx * 5, 5, C + dz * 5, s['trim'])
    b.box(4, 0, 4, 6, 0, 6, s['floor'])
    b.entity('marker', C + .5, 3.5, C + .5, Tags=['coi_zone.candle', 'coi_size.6', 'coi_height.5'])
    return b, s


def niches(b, s, axis, sides=(-1, 1), at=(1, 2, 8, 9), what='bones', chance=.75):
    """Burial niches in the walls of a passage along axis z or x."""
    r = b.rng
    for q in at:
        for side in sides:
            if r.random() > chance:
                continue
            x, z = (C + side * 2, q) if axis == 'z' else (q, C + side * 2)
            inward = ('east' if side < 0 else 'west') if axis == 'z' else ('south' if side < 0 else 'north')
            low = r.random() < .5
            for y in ((1, 2) if low else (2, 3)):
                b.set(x, y, z, 'air')
            y = 1 if low else 2
            rot = {'south': 0, 'west': 4, 'north': 8, 'east': 12}[inward]
            pickd = r.random()
            if what == 'coffin' or pickd < .2:
                b.set(x, y, z, f"{'dark_oak' if s['candle'] == 'black' else 'spruce'}_trapdoor[facing={BACK[inward]},half=bottom,open=false]")
            elif pickd < .65:
                b.set(x, y, z, f'skeleton_skull[rotation={(rot + 8 + r.randint(-1, 1)) % 16}]')
            elif pickd < .8:
                b.set(x, y, z, 'bone_block[axis=' + ('x' if axis == 'z' else 'z') + ']')
            elif pickd < .92:
                b.set(x, y, z, f"{s['candle']}_candle[candles={r.randint(1, 3)},lit=false]")
            else:
                b.set(x, y, z, 'cobweb')


def rubble(b, s, n, names=('cobbled_deepslate_slab', 'cobweb')):
    r = b.rng
    for _ in range(n):
        x, z = r.randint(1, 9), r.randint(1, 9)
        if b.get(x, 1, z) == 'air' and b.solid(x, 0, z) and (x, z) != (C, C):
            b.set(x, 1, z, r.choice(names))


def finish(b, name, guard=.0):
    if guard:
        b.spot(f'catacomb_guard:{round(guard * 100)}%', C, 1, C)
    b.save('catacombs_of_trier/' + name)


def room(b, s, y1=5, r0=1, r1=9):
    b.box(r0, 1, r0, r1, y1, r1, 'air'), b.box(r0, 0, r0, r1, 0, r1, s['floor'])


# ------------------------------------------------------------------ the cells

def straight_niches(f, seed):
    b, s = blank(f, OPEN['straight'], seed)
    niches(b, s, 'z', at=(1, 2, 4, 5, 6, 8, 9)), rubble(b, s, 2)
    return b, .10


def straight_coffins(f, seed):
    b, s = blank(f, OPEN['straight'], seed)
    for side in (-1, 1):                                                 # bays with stone coffins, one of them open
        x0, x1 = (1, 3) if side < 0 else (7, 9)
        b.box(x0, 1, 3, x1, 4, 7, 'air'), b.box(x0, 0, 3, x1, 0, 7, s['floor'])
        b.set(x0 if side < 0 else x1, 4, 3, s['block']), b.set(x0 if side < 0 else x1, 4, 7, s['block'])
        for z in (3, 7):
            b.box(3 if side < 0 else 7, 1, z, 3 if side < 0 else 7, 4, z, s['post'])
        x = 2 if side < 0 else 8
        b.box(x, 1, 4, x, 1, 6, 'polished_deepslate' if f == 'upper' else 'polished_blackstone')
        for z in (4, 5, 6):
            if side < 0 or z != 5:
                b.set(x, 2, z, s['slab'] + '[type=bottom]')
        if side > 0:
            b.set(x, 1, 5, 'air'), b.set(x, 1, 5, 'skeleton_skull[rotation=6]')

    rubble(b, s, 3)
    return b, .30


def straight_arches(f, seed):
    b, s = blank(f, OPEN['straight'], seed)
    for z in (2, 5, 8):
        for x in (3, 7):
            b.box(x, 1, z, x, 4, z, 'bone_block[axis=y]'), b.set(x, 3, z, s['trim'])
        b.set(4, 4, z, s['stair'] + '[facing=west,half=top]'), b.set(6, 4, z, s['stair'] + '[facing=east,half=top]'), b.set(5, 5, z, 'bone_block[axis=x]')
    niches(b, s, 'z', at=(1, 3, 4, 6, 7, 9), chance=.6), rubble(b, s, 3)
    b.set(5, 4, 5, 'iron_chain[axis=y]')
    return b, .10


def corner_ossuary(f, seed):
    b, s = blank(f, OPEN['corner'], seed)
    niches(b, s, 'z', at=(1, 2)), niches(b, s, 'x', at=(8, 9))
    for i, z in enumerate((4, 5, 6)):                                    # the outer walls are stacked bones
        for y in (1, 2, 3):
            b.set(3, y, z, 'bone_block[axis=x]' if (y + z) % 2 else 'bone_block[axis=z]')
            b.set(4 + i, y, 7, 'bone_block[axis=z]' if (y + i) % 2 else 'bone_block[axis=x]')
    b.set(3, 2, 5, 'air'), b.set(3, 2, 5, 'skeleton_skull[rotation=4]'), b.set(5, 2, 7, 'skeleton_skull[rotation=8]')
    rubble(b, s, 2)
    return b, .12


def corner_flooded(f, seed):
    b, s = blank(f, OPEN['corner'], seed)
    niches(b, s, 'z', at=(1, 2)), niches(b, s, 'x', at=(8, 9))
    b.box(2, 1, 6, 5, 4, 8, 'air'), b.box(2, 0, 6, 5, 0, 8, s['block'])
    b.box(3, 0, 7, 4, 0, 7, 'soul_sand' if f == 'lower' else 'mud'), b.set(2, 1, 8, 'decorated_pot[facing=east]'), b.set(3, 1, 8, 'decorated_pot[facing=north]', loot='chests/catacombs_pot', nbt={'id': 'minecraft:decorated_pot'})
    b.set(2, 4, 6, 'cobweb'), b.set(5, 1, 8, 'skeleton_skull[rotation=9]')
    return b, .20


def tee_statue(f, seed):
    b, s = blank(f, OPEN['tee'], seed)
    niches(b, s, 'x', sides=(-1,), at=(1, 2, 8, 9)), niches(b, s, 'z', at=(1, 2))
    b.box(4, 1, 7, 6, 4, 8, 'air')                                       # a hooded stone figure in an alcove
    b.set(5, 1, 8, 'polished_blackstone'), b.set(5, 2, 8, 'polished_blackstone_brick_wall'), b.set(5, 3, 8, 'chiseled_polished_blackstone'), b.set(5, 4, 8, 'wither_skeleton_skull[rotation=8]') if f == 'lower' else b.set(5, 4, 8, 'skeleton_skull[rotation=8]')
    for x in (4, 6):
        b.set(x, 1, 8, f"{s['candle']}_candle[candles=3,lit=false]")
    return b, .10


def tee_plain(f, seed):
    b, s = blank(f, OPEN['tee'], seed)
    niches(b, s, 'x', at=(1, 2, 8, 9)), niches(b, s, 'x', sides=(1,), at=(4, 5, 6), chance=1), niches(b, s, 'z', at=(1, 2)), rubble(b, s, 3)
    return b, .15


def cross_rotunda(f, seed):
    b, s = blank(f, OPEN['cross'], seed)
    for z in range(1, 10):
        for x in range(1, 10):
            q = math.hypot(x - C, z - C)
            if q <= 4.3:
                b.box(x, 1, z, x, 5, z, 'air'), b.set(x, 0, z, s['floor'])
                b.set(x, 6, z, 'air' if q < 2.5 else s['stair'] + f"[facing={'west' if x < C else 'east'},half=top]" if abs(x - C) > abs(z - C) else s['stair'] + f"[facing={'north' if z < C else 'south'},half=top]")
    for x, z in ((3, 3), (3, 7), (7, 3), (7, 7)):
        b.box(x, 1, z, x, 5, z, 'bone_block[axis=y]'), b.set(x, 3, z, s['trim'])
    b.set(C, 1, C, s['trim']), b.set(C, 2, C, 'skeleton_skull[rotation=2]') if f == 'upper' else b.set(C, 2, C, 'soul_lantern')
    b.box(C, 5, C, C, 6, C, 'iron_chain[axis=y]')

    b.spot('catacomb_guard:20%', 3, 1, 5)
    return b, 0


def cross_plain(f, seed):
    b, s = blank(f, OPEN['cross'], seed)
    niches(b, s, 'z', at=(1, 2, 8, 9)), niches(b, s, 'x', at=(1, 2, 8, 9))
    for x, z in ((3, 3), (3, 7), (7, 3), (7, 7)):
        b.box(x, 1, z, x, 4, z, s['post'])
    rubble(b, s, 3)
    return b, .12


def end_ossuary(f, seed):
    """A room walled with bones; the chest is in the middle of them."""
    b, s = blank(f, OPEN['dead_end'], seed)
    b.box(2, 1, 3, 8, 5, 8, 'air'), b.box(2, 0, 3, 8, 0, 8, s['floor'])
    for y in range(1, 5):
        for q in range(3, 9):
            for x in (2, 8):
                b.set(x, y, q, 'bone_block[axis=x]' if (y + q) % 3 else 'air')
                if (y + q) % 3 == 0:
                    b.set(x, y, q, f"skeleton_skull[rotation={4 if x == 2 else 12}]" if b.rng.random() < .8 else f"{s['candle']}_candle[candles=1,lit=false]") if b.solid(x, y - 1, q) else b.set(x, y, q, 'bone_block[axis=y]')
        for x in range(3, 8):
            b.set(x, y, 8, 'bone_block[axis=z]' if (x + y) % 2 else 'bone_block[axis=x]')
    b.set(5, 2, 8, 'air'), b.set(5, 2, 8, 'wither_skeleton_skull[rotation=8]')
    b.loot(5, 1, 7, f'chests/catacombs_{f}', 'chest[facing=north]')
    b.spot('catacomb_guard:45%', 5, 1, 5)
    return b, 0


def end_shrine(f, seed):
    """Somebody still tends this one: burning candles, and spare ones to take."""
    b, s = blank(f, OPEN['dead_end'], seed)
    b.box(2, 1, 3, 8, 5, 8, 'air'), b.box(2, 0, 3, 8, 0, 8, s['block'])
    b.box(4, 0, 2, 6, 0, 7, 'polished_blackstone_bricks')
    b.box(4, 1, 8, 6, 1, 8, 'smooth_stone'), b.box(4, 2, 9, 6, 4, 9, 'chiseled_polished_blackstone'), b.set(5, 5, 8, s['trim'])
    for x in (4, 6):
        b.set(x, 2, 8, f"{s['candle']}_candle[candles=4,lit=true]")
    b.set(5, 2, 8, 'skeleton_skull[rotation=8]')
    for x, z in ((2, 4), (8, 4), (2, 7), (8, 7)):
        b.set(x, 1, z, s['trim']), b.set(x, 2, z, f"white_candle[candles={b.rng.randint(1, 4)},lit=true]")
    b.loot(3, 1, 8, 'chests/catacombs_candles')
    return b, 0


def end_crypt(f, seed):
    """One great coffin. Its owner may object."""
    b, s = blank(f, OPEN['dead_end'], seed)
    b.box(2, 1, 3, 8, 5, 8, 'air'), b.box(2, 0, 3, 8, 0, 8, s['floor'])
    for x in (2, 8):
        for z in (3, 8):
            b.box(x, 1, z, x, 5, z, s['post'])
    b.box(4, 1, 5, 6, 1, 7, s['block']), b.box(4, 1, 4, 6, 1, 4, s['stair'] + '[facing=south]')
    b.box(4, 2, 5, 6, 2, 7, 'polished_blackstone_slab[type=bottom]'), b.set(5, 2, 6, 'polished_blackstone'), b.set(5, 3, 6, 'wither_skeleton_skull[rotation=8]')
    b.loot(5, 1, 6, f'chests/catacombs_{f}', 'barrel[facing=north]'), b.set(5, 1, 5, 'air'), b.set(5, 2, 5, 'air')
    b.set(3, 1, 8, f"{s['candle']}_candle[candles=3,lit=false]"), b.set(7, 1, 8, 'decorated_pot[facing=north]', loot='chests/catacombs_pot', nbt={'id': 'minecraft:decorated_pot'})
    b.spot('catacomb_guard:85%', 3, 1, 6)
    return b, 0


def end_fallen(f, seed):
    """The roof came down here, on somebody who had almost dug through."""
    b, s = blank(f, OPEN['dead_end'], seed)
    r = b.rng
    b.box(3, 1, 3, 7, 5, 8, 'air')
    for x in range(3, 8):
        for z in range(3, 9):
            for y in range(1, max(0, min(5, z - 4 + r.randint(-1, 1))) + 1):
                b.set(x, y, z, r.choice(['gravel', 'cobbled_deepslate' if f == 'lower' else 'cobblestone', 'gravel', 'tuff']))
    b.set(4, 1, 4, 'air'), b.set(4, 1, 4, 'skeleton_skull[rotation=13]'), b.set(6, 1, 4, 'barrel[facing=up]', loot='chests/catacombs_candles'), b.set(6, 2, 4, 'air')
    return b, .15


CELLS = dict(dead_end=(end_ossuary, end_shrine, end_crypt, end_fallen), straight=(straight_niches, straight_coffins, straight_arches),
             corner=(corner_ossuary, corner_flooded), tee=(tee_statue, tee_plain), cross=(cross_rotunda, cross_plain))


# ------------------------------------------------------------------ stairs

def spiral(b, ox, oy, oz, s, floor=False):
    """One turn of the stair, 8 high, in a 5 x 5 well whose corner is at ox, oz; it starts in the east. floor: its lowest layer is a floor."""
    for z in range(5):
        for x in range(5):
            b.box(ox + x, oy + (1 if floor else 0), oz + z, ox + x, oy + 7, oz + z, 'air')
            if x == z == 2:
                b.box(ox + x, oy, oz + z, ox + x, oy + 7, oz + z, s['block'])
                continue
            turn = (math.atan2(z - 2, x - 2) % (2 * math.pi)) / (2 * math.pi)
            h = math.floor(turn * 16 + .01) / 2
            for top in (1 + h, h - 7):                                    # this turn's step, and the one below that ends in this layer
                y = math.floor(top)
                if top <= 0 or top > 8 or top - y == .5 and y > 7:
                    continue
                if top - y == .5:
                    b.set(ox + x, oy + y, oz + z, s['slab'] + '[type=bottom]') if not (floor and y == 0) else None
                    if y > 1:
                        b.set(ox + x, oy + y - 1, oz + z, s['block'])
                elif y - 1 > 0 or not floor:
                    b.set(ox + x, oy + y - 1, oz + z, s['block'])
    b.set(ox + 2, oy + 4, oz + 2, s['trim'])


def hub():
    """Where the stair from above ends: four ways out, a warden's desk, the first candles."""
    b, s = blank('upper', OPEN['cross'], 77)
    room(b, s)
    b.walls(0, 1, 0, 10, 6, 10, s['wall'])
    for side in OPEN['cross']:
        dx, dz = SIDES[side]
        for w in (-1, 0, 1):
            x, z = C + 5 * dx + (w if dz else 0), C + 5 * dz + (w if dx else 0)
            b.box(x, 1, z, x, 4 if w else 5, z, 'air')
    b.box(1, 6, 1, 9, 7, 9, s['wall'])
    spiral(b, 3, 0, 3, s, floor=True)
    for x, z in ((1, 1), (9, 1), (1, 9), (9, 9)):
        b.box(x, 1, z, x, 5, z, 'bone_block[axis=y]')
    b.set(2, 1, 9, 'spruce_slab[type=top]'), b.set(3, 1, 9, 'spruce_slab[type=top]'), b.set(2, 2, 9, 'white_candle[candles=4,lit=true]')
    b.loot(3, 2, 9, 'chests/catacombs_entrance')
    b.sign(8, 2, 1, ['STOP', 'Beyond here is', 'the empire', 'of the dead'], 'spruce_wall_sign[facing=south]')
    b.set(1, 1, 8, 'lantern'), b.set(9, 1, 2, 'soul_lantern'), b.set(8, 1, 9, 'skeleton_skull[rotation=10]')
    b.entities = []                                                          # no candle is asked for at the foot of the stair
    b.save('catacombs_of_trier/hub')


def shaft():
    b = Build(7, 8, 7, 78)
    s = style('upper', b.rng)
    b.box(0, 0, 0, 6, 7, 6, s['wall']), spiral(b, 1, 0, 1, s)
    b.set(0, 4, 3, 'soul_lantern')
    b.save('catacombs_of_trier/shaft')


def stairs():
    """From the upper maze (open north at y 8) into the lower one (open on all sides at y 0)."""
    b, s = blank('lower', OPEN['cross'], 79)
    b.h = 16
    room(b, s), b.walls(0, 1, 0, 10, 7, 10, s['wall'])
    for side in OPEN['cross']:
        dx, dz = SIDES[side]
        for w in (-1, 0, 1):
            x, z = C + 5 * dx + (w if dz else 0), C + 5 * dz + (w if dx else 0)
            b.box(x, 1, z, x, 4 if w else 5, z, 'air')
    b.box(1, 6, 1, 9, 7, 9, s['wall'])
    top, u = blank('upper', OPEN['dead_end'], 80)
    top.box(2, 1, 2, 8, 5, 8, 'air'), top.box(2, 0, 2, 8, 0, 8, u['block'])
    for x in (2, 8):
        for z in (2, 8):
            top.box(x, 1, z, x, 5, z, 'bone_block[axis=y]')
    for q in range(3, 8):
        for x, z in ((2, q), (q, 8), (8, q)):
            if (x, z) != (8, 5):
                top.set(x, 1, z, u['post'])
    top.box(3, 0, 3, 7, 0, 7, 'air')
    b.paste(top, 0, 8, 0)
    spiral(b, 3, 0, 3, s, floor=True)
    for z in range(5):                                                        # its last steps reach the upper floor
        for x in range(5):
            turn = (math.atan2(z - 2, x - 2) % (2 * math.pi)) / (2 * math.pi)
            if (x, z) == (2, 2):
                b.box(5, 8, 5, 5, 9, 5, u['block']), b.set(5, 10, 5, 'soul_lantern')
            elif turn < .03:
                b.set(3 + x, 8, 3 + z, u['block'])
            elif math.floor(turn * 16 + .01) / 2 == 7.5:
                b.set(3 + x, 8, 3 + z, u['slab'] + '[type=bottom]')
    b.sign(5, 11, 9, ['', 'Deeper lie', 'the nameless', ''], 'spruce_wall_sign[facing=north]') if b.get(5, 11, 9) == 'air' else None
    for x, z in ((1, 1), (9, 1), (1, 9), (9, 9)):
        b.box(x, 1, z, x, 5, z, 'polished_blackstone_bricks'), b.set(x, 3, z, 'chiseled_polished_blackstone')
    b.set(1, 1, 8, 'wither_skeleton_skull[rotation=3]'), b.set(9, 1, 2, 'cobweb')
    b.save('catacombs_of_trier/stairs')


def entrance():
    """The gate house above ground. The stair starts in its middle; the way in is from the south (+z). One layer lies in the ground."""
    W = 17
    b = Build(W, 17, 19, 81)
    r, c = b.rng, 8
    s = style('upper', r)
    stone = pick(r, stone_bricks=5, cracked_stone_bricks=1, mossy_stone_bricks=2, andesite=1)
    b.box(2, 0, 2, 14, 0, 14, stone), b.box(5, 0, 15, 11, 0, 17, pick(r, stone_bricks=2, gravel=2, cobblestone=2, coarse_dirt=1))
    b.box(3, 1, 3, 13, 9, 13, 'air')
    b.walls(3, 1, 3, 13, 6, 13, stone), b.walls(3, 1, 3, 13, 1, 13, 'polished_andesite')
    for x in (3, 13):                                                          # corner piers with stone urns
        for z in (3, 13):
            b.box(x + (-1 if x == 3 else 0), 1, z + (-1 if z == 3 else 0), x + (0 if x == 3 else 1), 7, z + (0 if z == 3 else 1), 'stone_bricks')
            b.set(x + (-1 if x == 3 else 1), 8, z + (-1 if z == 3 else 1), 'stone_brick_wall'), b.set(x + (-1 if x == 3 else 1), 9, z + (-1 if z == 3 else 1), 'soul_lantern')
    b.walls(2, 7, 2, 14, 7, 14, 'chiseled_stone_bricks')
    for i in range(6):                                                         # a stepped roof, open at its top to the sky
        a, e = 2 + i, 14 - i
        for q in range(a, e + 1):
            b.set(q, 8 + i, a, 'deepslate_tile_stairs[facing=south]', only_empty=True), b.set(q, 8 + i, e, 'deepslate_tile_stairs[facing=north]', only_empty=True)
            b.set(a, 8 + i, q, 'deepslate_tile_stairs[facing=east]', only_empty=True), b.set(e, 8 + i, q, 'deepslate_tile_stairs[facing=west]', only_empty=True)
        if i < 5:
            b.box(a + 1, 8 + i, a + 1, e - 1, 8 + i, e - 1, 'air')
    b.set(c, 14, c, 'chiseled_deepslate'), b.set(c, 15, c, 'deepslate_tile_wall'), b.set(c, 16, c, 'lightning_rod[facing=up]')
    b.set(c, 13, c, 'iron_chain[axis=y]'), b.set(c, 12, c, 'iron_chain[axis=y]'), b.set(c, 11, c, 'soul_lantern[hanging=true]')
    for w in (-2, -1, 0, 1, 2):                                                # the gate: a tall arch, two skulls, an inscription
        b.box(c + w, 1, 13, c + w, 5 if abs(w) < 2 else 4, 13, 'air'), b.set(c + w, 1, 14, 'air')
    b.set(c - 2, 5, 13, 'stone_brick_stairs[facing=west,half=top]'), b.set(c + 2, 5, 13, 'stone_brick_stairs[facing=east,half=top]')
    for x in (c - 3, c + 3):
        b.box(x, 1, 14, x, 5, 14, 'polished_andesite'), b.set(x, 6, 14, 'skeleton_skull[rotation=0]')
    b.sign(c - 4, 3, 14, ['CATACOMBS', 'OF TRIER', 'Light your', 'candle'], 'dark_oak_wall_sign[facing=south]')
    b.box(c - 1, 6, 13, c + 1, 6, 13, 'chiseled_stone_bricks')
    for x, z in ((3, 6), (3, 10), (13, 6), (13, 10), (6, 3), (10, 3)):         # barred windows
        b.box(x, 3, z, x, 5, z, 'iron_bars')
    b.box(4, 0, 4, 12, 0, 12, lambda x, y, z: 'polished_tuff' if (x + z) % 2 else 'polished_deepslate')
    b.box(6, 0, 6, 10, 0, 10, 'air')                                           # the well
    for z in range(5):
        for x in range(5):
            t = (math.atan2(z - 2, x - 2) % (2 * math.pi)) / (2 * math.pi)
            if (x, z) == (2, 2):
                b.box(8, 0, 8, 8, 1, 8, s['block']), b.set(8, 2, 8, 'white_candle[candles=4,lit=true]')
            elif t < .03:
                b.set(6 + x, 0, 6 + z, s['block'])
            elif math.floor(t * 16 + .01) / 2 == 7.5:
                b.set(6 + x, 0, 6 + z, s['slab'] + '[type=bottom]')
    for q in range(5, 12):
        for x, z in ((5, q), (11, q), (q, 5), (q, 11)):
            if (x, z) not in ((11, 8), (11, 7), (11, 9)):
                b.set(x, 1, z, 'iron_bars')
    b.lectern(4, 1, 12, 'east', 'To All Visitors', 'the Catacomb Wardens', [
        'One lit candle to each visitor, held in the hand, at all times below.\n\nCandles are in the barrel. Take two.',
        'A candle burns for eight minutes. Water puts it out. So does the wind: when the flame shivers, stand still or crouch until it is calm.',
        'If your light goes out, light it again at once.\n\nIf you cannot, do not run toward the footsteps.\n\nWe do not search for those who lose their light. We find that we no longer recall their names.'])
    b.loot(4, 1, 10, 'chests/catacombs_entrance'), b.set(4, 1, 9, 'barrel[facing=up]'), b.set(4, 2, 9, 'white_candle[candles=3,lit=true]')
    b.set(12, 1, 12, 'spruce_stairs[facing=east]'), b.set(12, 1, 4, 'decorated_pot[facing=south]'), b.set(4, 1, 4, 'cobweb')
    for x, z in ((3, 17), (13, 16), (5, 18), (12, 18), (2, 16)):               # a few graves outside
        b.set(x, 0, z, 'podzol'), b.set(x, 1, z, r.choice(['stone_brick_wall', 'mossy_cobblestone_wall', 'chiseled_stone_bricks', 'cobblestone_wall']))
    b.box(6, 1, 15, 10, 5, 18, 'air')
    b.weather({'stone_bricks': ['mossy_stone_bricks', 'cracked_stone_bricks']}, .2, 6)
    b.save('catacombs_of_trier/entrance')


def tomb():
    """The end of the maze: a sunken hall, 25 x 25. Its door is in the north wall at y 6 (the maze's floor); the hall's own floor is y 0."""
    W, up = 25, 6
    b = Build(W, 14, W, 82)
    r, c = b.rng, 12
    s = style('lower', r)
    b.box(0, 0, 0, W - 1, 13, W - 1, s['wall']), b.box(2, 1, 2, W - 3, 11, W - 3, 'air')
    b.box(2, 0, 2, W - 3, 0, W - 3, lambda x, y, z: 'polished_blackstone' if (x // 2 + z // 2) % 2 else 'deepslate_tiles')
    for x in range(2, W - 2):                                                    # a coffered ceiling
        for z in range(2, W - 2):
            if (x - 2) % 5 == 0 or (z - 2) % 5 == 0:
                b.set(x, 11, z, 'polished_blackstone_bricks')
    b.box(c - 1, up + 1, 0, c + 1, up + 4, 1, 'air'), b.box(c - 1, up, 0, c + 1, up, 1, s['floor'])
    b.box(3, up, 2, W - 4, up, 3, s['block']), b.box(2, 1, 2, W - 3, up - 1, 2, s['wall'])       # the gallery and two stairs down along the walls
    for x in range(4, W - 4):
        b.set(x, up + 1, 3, s['post']) if (x % 3 or abs(x - c) < 2) else b.set(x, up + 1, 3, s['trim'])
    for i in range(up):
        for x in (2, 3, W - 4, W - 3):
            b.set(x, up - i, 4 + i, s['stair'] + '[facing=north]')
            b.box(x, 1, 4 + i, x, up - i - 1, 4 + i, s['block']) if up - i > 1 else None
    b.box(2, up, 2, 3, up, 3, s['block']), b.box(W - 4, up, 2, W - 3, up, 3, s['block'])
    for x in (6, 18):                                                            # eight pillars of bone
        for z in (6, 11, 16, 21):
            b.box(x, 1, z, x, 10, z, 'bone_block[axis=y]'), b.set(x, 1, z, 'polished_blackstone'), b.set(x, 10, z, 'polished_blackstone'), b.set(x, 5, z, 'chiseled_polished_blackstone')
            for face, (dx, dz) in SIDES.items():
                b.set(x + dx, 10, z + dz, f'polished_blackstone_brick_stairs[facing={BACK[face]},half=top]')
            b.set(x + (1 if x == 6 else -1), 5, z, f"wither_skeleton_wall_skull[facing={'east' if x == 6 else 'west'}]")
    b.box(c - 1, 0, 6, c + 1, 0, 14, 'red_nether_bricks')
    for q, y in ((5, 1), (4, 2), (3, 3)):                                         # the mound and the coffin on it
        b.box(c - q, y, 18 - q, c + q, y, 18 + min(q, 4), 'polished_blackstone_bricks')
        b.box(c - q, y, 18 - q, c + q, y, 18 - q, 'polished_blackstone_brick_stairs[facing=south]')
    b.box(c - 1, 4, 17, c + 1, 4, 20, 'polished_deepslate'), b.box(c - 1, 5, 17, c + 1, 5, 20, 'polished_deepslate_slab[type=bottom]'), b.box(c, 5, 18, c, 5, 19, 'gilded_blackstone')
    b.set(c, 6, 19, 'wither_skeleton_skull[rotation=8]')
    b.loot(c, 4, 21, 'chests/catacombs_tomb', 'chest[facing=south]')
    for x, z in ((c - 3, 16), (c + 3, 16), (c - 3, 20), (c + 3, 20)):
        b.set(x, 4, z, 'soul_campfire[lit=true,facing=north,signal_fire=false]') if z == 16 else b.set(x, 4, z, 'black_candle[candles=4,lit=true]')
    for x in (3, W - 4):
        b.loot(x, 1, W - 4, 'chests/catacombs_lower', 'chest[facing=north]')
        for z in (12, 14, 16, 18):
            b.set(x - (1 if x == 3 else -1), 2, z, 'air'), b.set(x, 1, z, 'polished_blackstone_slab[type=double]' if z % 4 else 'polished_blackstone_slab[type=bottom]')
            b.set(x, 2 if z % 4 else 1, z, 'skeleton_skull[rotation=' + ('4' if x == 3 else '12') + ']') if z % 4 else None
    for x in (9, 15):
        for z in (8, 13):
            b.box(x, 9, z, x, 11, z, 'iron_chain[axis=y]'), b.set(x, 8, z, 'soul_lantern[hanging=true]')
    for x, z in ((8, 10), (16, 10), (7, 13), (17, 13)):
        b.set(x, 1, z, r.choice(['cobweb', 'skeleton_skull[rotation=7]', 'decorated_pot[facing=north]']))
    b.entity('marker', c + .5, 6, c + .5, Tags=['coi_zone.candle', 'coi_size.13', 'coi_height.9'])
    b.spot('catacomb_keeper', c, 1, 11, 180), b.spot('catacomb_guard', 8, 1, 14), b.spot('catacomb_guard:60%', 16, 1, 14)
    b.save('catacombs_of_trier/tomb')


if __name__ == '__main__':
    seed = 100
    for floor in ('upper', 'lower'):
        for shape, makers in CELLS.items():
            for maker in makers:
                seed += 1
                cell, guard = maker(floor, seed)
                finish(cell, f"{floor}/{maker.__name__.replace('end_', 'dead_end_') if shape == 'dead_end' else maker.__name__}", guard)
    hub(), shaft(), stairs(), entrance(), tomb()
