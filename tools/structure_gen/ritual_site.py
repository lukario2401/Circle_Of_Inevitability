"""The Abandoned Ritual Site: python tools/structure_gen/ritual_site.py
Three places where somebody called on something and did not clean up. Each has a Ritual Table whose altar is broken: put back what is missing
(docs/RITUAL_TABLE.md) and it works. Above it floats the Characteristic of whoever failed."""
import math

from structure_kit import SIDES, Build, pick

OLD = {'stone_bricks': ['mossy_stone_bricks', 'cracked_stone_bricks', 'mossy_stone_bricks'], 'stone_brick_stairs': ['mossy_stone_brick_stairs'],
       'stone_brick_slab': ['mossy_stone_brick_slab'], 'stone_brick_wall': ['mossy_stone_brick_wall'], 'cobblestone': ['mossy_cobblestone'],
       'deepslate_tiles': ['cracked_deepslate_tiles'], 'deepslate_bricks': ['cracked_deepslate_bricks'], 'polished_deepslate': ['cobbled_deepslate']}


def altar(b, x, y, z, broken=()):
    """The table on its floor (y is the table's height) with the four pedestals; 'broken' ones are rubble."""
    b.box(x - 1, y - 1, z - 1, x + 1, y - 1, z + 1, 'polished_deepslate')
    b.set(x, y, z, 'circle_of_inevitability:ritual_table')
    for side, (dx, dz) in SIDES.items():
        px, pz = x + 2 * dx, z + 2 * dz
        b.set(px, y - 1, pz, 'deepslate_tiles')
        if side in broken:
            b.set(px, y, pz, b.rng.choice(['cobbled_deepslate_slab', 'deepslate_brick_wall', 'cobbled_deepslate_stairs[facing=east]']))
        else:
            b.set(px, y, pz, 'chiseled_deepslate')
            b.set(px, y + 1, pz, 'soul_lantern')
    b.spot('altar_characteristic', x, y + 1, z)


def candles(b, x, y, z, color='black', lit=False):
    b.set(x, y, z, f'{color}_candle[candles={b.rng.randint(1, 4)},lit={str(lit).lower()}]')


def bones(b, x, y, z, skull=True):
    b.set(x, y, z, f'skeleton_skull[rotation={b.rng.randint(0, 15)}]' if skull else 'bone_block[axis=x]')


def stone_circle():
    b = Build(25, 11, 25, seed=7)
    r, c = b.rng, 12
    dirt = pick(r, coarse_dirt=5, gravel=2, podzol=2, mossy_cobblestone=1, rooted_dirt=1)
    # the ground: worn earth, ragged at its edge, with the circle inlaid
    for z in range(25):
        for x in range(25):
            q = math.hypot(x - c, z - c)
            if q < 9.4 + 1.8 * r.random():
                b.set(x, 0, z, dirt)
                b.box(x, 1, z, x, 9 if q < 9 else 4, z, 'air')
    b.disc(c, 0, c, 7.4, 'polished_blackstone_bricks', inner=6.4)
    b.disc(c, 0, c, 3.6, pick(r, deepslate_tiles=4, cracked_deepslate_tiles=2))
    for k in range(7):                                                     # a seven-pointed star between ring and altar
        a, e = (2 * math.pi * k / 7 for k in (k, k + 3))
        x0, z0, x1, z1 = c + 6.4 * math.sin(a), c - 6.4 * math.cos(a), c + 6.4 * math.sin(e), c - 6.4 * math.cos(e)
        for t in range(41):
            x, z = round(x0 + (x1 - x0) * t / 40), round(z0 + (z1 - z0) * t / 40)
            if math.hypot(x - c, z - c) > 3.6:
                b.set(x, 0, z, 'red_nether_bricks')
        candles(b, round(c + 7 * math.sin(a)), 1, round(c - 7 * math.cos(a)), r.choice(['black', 'purple', 'red']))
    altar(b, c, 1, c, broken=('south', 'east'))
    # nine standing stones; some broke, one fell inward
    for k in range(9):
        a = 2 * math.pi * (k + .5) / 9
        x, z = c + 9.6 * math.sin(a), c - 9.6 * math.cos(a)
        x, z, tall = round(x), round(z), [7, 6, 3, 7, 0, 6, 7, 2, 6][k]
        side = (1, 0) if abs(math.cos(a)) > .7 else (0, 1)
        for w in (0, 1):
            h = tall - (w * r.randint(0, 2) if tall > 3 else w)
            for y in range(0, h + 1):
                b.set(x + side[0] * w, y, z + side[1] * w, pick(r, stone_bricks=3, cobbled_deepslate=1, andesite=1, stone=4))
        if tall >= 6:
            b.set(x, 3, z, 'chiseled_stone_bricks')
        if tall == 0:                                                       # the fallen one points at the altar
            for i in range(6):
                fx, fz = c + (9.3 - i) * math.sin(a), c - (9.3 - i) * math.cos(a)
                b.set(round(fx), 1, round(fz), 'chiseled_stone_bricks' if i == 3 else pick(r, stone=3, mossy_cobblestone=2))
    for k in (0, 5):                                                        # two pairs still carry their lintel
        a, e = 2 * math.pi * (k + .5) / 9, 2 * math.pi * (k + 1.5) / 9
        x0, z0, x1, z1 = c + 9.6 * math.sin(a), c - 9.6 * math.cos(a), c + 9.6 * math.sin(e), c - 9.6 * math.cos(e)
        for t in range(13):
            x, z = round(x0 + (x1 - x0) * t / 12), round(z0 + (z1 - z0) * t / 12)
            b.set(x, 8 if k == 0 else 7, z, pick(r, stone=3, stone_bricks=2, mossy_stone_bricks=1))
    # what they left: a lean-to, a fire, their provisions
    b.box(17, 1, 6, 19, 1, 6, 'dark_oak_log[axis=x]')
    for i in range(3):
        b.set(17 + i, 2, 6, 'brown_wool'), b.set(17 + i, 1, 7, 'air')
    b.loot(18, 1, 7, 'chests/ritual_site')
    b.set(16, 1, 8, 'campfire[lit=false,facing=north]')
    b.loot(6, 1, 16, 'chests/ritual_site', 'barrel[facing=north]')
    b.set(7, 1, 17, 'cauldron'), b.set(5, 1, 17, 'decorated_pot[facing=east]')
    bones(b, 9, 1, 15), bones(b, 14, 1, 8), bones(b, 10, 1, 16, skull=False)
    b.spot('ritual_guard:60%', 12, 1, 17)
    for _ in range(26):
        x, z = r.randint(1, 23), r.randint(1, 23)
        if b.get(x, 1, z) == 'air' and b.get(x, 0, z) in ('coarse_dirt', 'podzol', 'rooted_dirt'):
            b.set(x, 1, z, r.choice(['dead_bush', 'short_grass', 'fern', 'short_dry_grass', 'brown_mushroom']))
    b.weather(OLD, .35, 3)
    b.drop_loose()
    b.save('ritual_site/stone_circle')


def chapel():
    """A small chapel of nobody's god, half its roof gone. The door is to the south (+z)."""
    W, D = 17, 27
    b = Build(W, 17, D, seed=11)
    r, c = b.rng, 8
    floor = pick(r, stone_bricks=6, cracked_stone_bricks=2, mossy_stone_bricks=2, gravel=1)
    b.box(2, 0, 2, 14, 0, 24, floor)
    b.box(7, 0, 5, 9, 0, 25, pick(r, deepslate_tiles=4, cracked_deepslate_tiles=2, polished_deepslate=1))
    b.box(3, 1, 3, 13, 14, 23, 'air')
    b.walls(2, 1, 2, 14, 7, 24, 'stone_bricks')
    b.walls(2, 1, 2, 14, 1, 24, 'cobblestone')
    # buttresses and tall windows
    for z in (5, 9, 13, 17, 21):
        for x, out, face in ((2, 1, 'east'), (14, 15, 'west')):
            b.box(out, 0, z, out, 4, z, 'stone_bricks'), b.set(out, 5, z, f'stone_brick_stairs[facing={face}]')
            b.box(x, 1, z, x, 7, z, 'polished_andesite')
    for i, z in enumerate((7, 11, 15, 19)):
        for x in (2, 14):
            for y in range(3, 7):
                glass = r.choice([f'{k}_stained_glass_pane' for k in ('purple', 'blue', 'gray', 'red')])
                b.set(x, y, z, glass if r.random() < .55 else 'air')
            b.set(x, 7, z, 'chiseled_stone_bricks')
    # gables, the roof between them
    for i in range(7):
        for z in (2, 24):
            b.box(2 + i, 8 + i, z, 14 - i, 8 + i, z, 'stone_bricks')
        for z in range(2, 25):
            if i < 6:
                b.set(1 + i, 7 + i, z, 'deepslate_tile_stairs[facing=east]'), b.set(15 - i, 7 + i, z, 'deepslate_tile_stairs[facing=west]')
                b.set(2 + i, 7 + i, z, 'deepslate_tiles', only_empty=True), b.set(14 - i, 7 + i, z, 'deepslate_tiles', only_empty=True)
            else:
                b.box(7, 13, z, 9, 13, z, 'deepslate_tile_slab[type=bottom]')
    b.disc(8, 0, 0, 0, 'air')
    for y, half in ((9, 1), (10, 2), (11, 1)):                              # a round window over the door, one over the altar
        b.box(c - half, y, 24, c + half, y, 24, 'gray_stained_glass_pane'), b.box(c - half, y, 2, c + half, y, 2, 'purple_stained_glass_pane')
    for z in (9, 17):                                                       # beams
        b.box(3, 8, z, 13, 8, z, 'dark_oak_log[axis=x]')
        b.set(c, 7, z, 'iron_chain[axis=y]'), b.set(c, 6, z, 'lantern[hanging=true]' if z == 9 else 'soul_lantern[hanging=true]')
    # the door: a pointed arch, one leaf left
    b.box(7, 1, 24, 9, 4, 24, 'air'), b.box(7, 0, 25, 9, 0, 25, 'stone_brick_slab')
    b.set(7, 4, 24, 'stone_brick_stairs[facing=west,half=top]'), b.set(9, 4, 24, 'stone_brick_stairs[facing=east,half=top]')
    b.door(7, 1, 24, 'north', 'dark_oak_door', open_=True)
    for z in range(11, 22, 2):                                              # pews, some thrown over
        for x0, x1 in ((4, 6), (10, 12)):
            if r.random() < .75:
                for x in range(x0, x1 + 1):
                    b.set(x, 1, z, 'spruce_stairs[facing=south]' if r.random() < .8 else 'spruce_slab')
    b.box(3, 0, 3, 13, 1, 7, 'air'), b.box(3, 0, 3, 13, 0, 8, 'stone_bricks')
    b.box(3, 1, 3, 13, 1, 7, 'polished_deepslate'), b.box(3, 1, 8, 13, 1, 8, 'deepslate_brick_stairs[facing=north]')
    altar(b, c, 2, 5, broken=('west', 'south'))
    b.box(6, 2, 3, 10, 5, 3, 'polished_blackstone_bricks'), b.box(7, 3, 3, 9, 6, 3, 'chiseled_polished_blackstone')
    b.set(c, 7, 3, 'wither_skeleton_skull[rotation=0]')
    for x in (4, 5, 11, 12):
        candles(b, x, 2, 3, 'white' if x % 2 else 'purple')
    b.loot(3, 2, 4, 'chests/ritual_site', 'chest[facing=east]'), b.loot(13, 1, 22, 'chests/ritual_site')
    b.lectern(12, 2, 7, 'south', 'Last Page', 'an unknown hand', [
        'We had the ingredients. We had the characteristic. We said the honorific name three times, as the letter told us.',
        'Something did answer.\n\nIt was not the one we prayed to.'])
    bones(b, 5, 1, 10), bones(b, 11, 1, 20), b.set(9, 1, 14, 'redstone_wire'), b.set(8, 1, 12, 'redstone_wire'), b.set(8, 1, 13, 'redstone_wire'), b.set(9, 1, 11, 'redstone_wire')
    b.spot('ritual_guard:70%', 8, 1, 13)
    # time: a corner has come down, ivy and moss came in
    hole = lambda x, y, z: max(0.0, 1.35 - math.dist((x, y, z), (14, 13, 21)) / 7.5) + max(0.0, .9 - math.dist((x, y, z), (2, 12, 10)) / 5.5) + (.04 if y > 6 else 0)
    b.erode(hole, keep=lambda x, y, z: y < 3 or 6 <= x <= 10 and z == 3, seed=5)
    b.drop_loose()
    for _ in range(46):
        x, z = r.randint(8, 15), r.randint(15, 25)
        if b.get(x, 1, z) in ('air', None) and b.solid(x, 0, z):
            b.set(x, 1, z, r.choice(['cobblestone', 'stone_brick_slab', 'cobblestone_slab', 'mossy_cobblestone', 'stone_brick_stairs[facing=west]', 'moss_carpet']))
    for z in range(3, 24):
        for x, face in ((3, 'west'), (13, 'east')):
            if r.random() < .3:
                for y in range(r.randint(4, 7), r.randint(1, 3), -1):
                    if b.get(x, y, z) == 'air' and b.solid(2 if x == 3 else 14, y, z) and 'pane' not in b.get(2 if x == 3 else 14, y, z):
                        b.set(x, y, z, f'vine[{face}=true]')
    b.weather(OLD, .4, 6)
    b.set(8, 14, 2, 'air')
    b.save('ritual_site/ruined_chapel')


def sunken():
    """A round pit with a stair along its wall; the altar stands at the bottom, open to the sky."""
    b = Build(23, 15, 23, seed=23)
    r, c, deep = b.rng, 11, 9                                                 # 'deep' layers of it lie in the ground
    wall = pick(r, deepslate_bricks=5, cracked_deepslate_bricks=2, cobbled_deepslate=2, mossy_cobblestone=2, tuff_bricks=2)
    for y in range(0, deep + 1):
        b.disc(c, y, c, 10.4, wall, inner=8.4)
        b.disc(c, y, c, 8.4, 'air' if y else pick(r, deepslate_tiles=5, cracked_deepslate_tiles=2, moss_block=1, mud=1))
    for y in range(deep + 1, 14):
        b.disc(c, y, c, 9.4, 'air')
    for k in range(64):                                                       # the stair: one turn, two wide
        a = 2 * math.pi * (k / 64 * .92) + math.pi / 2
        h = deep - k * (deep - 1) / 63
        for q in (8.0, 7.2, 6.5):
            x, z = round(c + q * math.cos(a)), round(c + q * math.sin(a))
            y = math.floor(h)
            if b.get(x, y, z) == 'air':
                b.set(x, y, z, 'deepslate_brick_slab[type=bottom]' if h - y < .5 else 'deepslate_bricks')
                for d in range(1, 3):
                    b.set(x, y - d, z, 'cobbled_deepslate' if y - d > 0 else None if y - d < 0 else 'deepslate_tiles', only_empty=True)
                for up in range(1, 4):
                    if y + up > deep or b.get(x, y + up, z) not in ('air', None) and up > 1:
                        continue
    b.disc(c, 0, c, 5.4, 'polished_blackstone_bricks', inner=4.4), b.disc(c, 0, c, 4.4, 'red_nether_bricks', inner=3.5)
    b.box(c - 1, 0, c - 1, c + 1, 0, c + 1, 'polished_deepslate')
    altar(b, c, 1, c, broken=('north',))
    for k in range(8):
        a = 2 * math.pi * (k + .5) / 8
        candles(b, round(c + 4.9 * math.sin(a)), 1, round(c - 4.9 * math.cos(a)), r.choice(['black', 'red']), lit=k % 3 == 0)
    # the rim: a broken ring of pillars and arches
    for k in range(10):
        a = 2 * math.pi * k / 10
        x, z, tall = round(c + 9.8 * math.cos(a)), round(c + 9.8 * math.sin(a)), [4, 2, 4, 4, 1, 3, 4, 4, 0, 4][k]
        if k == 0:
            continue                                                           # the way in
        for y in range(deep, deep + tall + 1):
            b.set(x, y, z, 'polished_deepslate' if y in (deep, deep + 4) else 'deepslate_brick_wall')
        if tall == 4:
            b.set(x, deep + 5, z, r.choice(['deepslate_brick_slab', 'soul_lantern', 'deepslate_brick_slab']))
    b.loot(5, 1, 8, 'chests/ritual_site', 'chest[facing=east]'), b.loot(15, 1, 15, 'chests/ritual_site')
    bones(b, 8, 1, 14), bones(b, 14, 1, 7), bones(b, 7, 1, 13, skull=False)
    b.spot('ritual_guard:80%', c, 1, c + 3)
    for y in range(3, deep + 1):                                               # roots and vines hang in
        for k in range(40):
            a = 2 * math.pi * k / 40
            x, z = round(c + 8 * math.cos(a)), round(c + 8 * math.sin(a))
            if b.get(x, y, z) == 'air' and r.random() < .16:
                for face, (dx, dz) in SIDES.items():
                    if b.solid(x + dx, y, z + dz) and b.get(x + dx, y, z + dz) not in ('vine', 'deepslate_brick_slab'):
                        b.set(x, y, z, f'vine[{face}=true]')
                        break
    for _ in range(16):
        x, z = r.randint(4, 18), r.randint(4, 18)
        if b.get(x, 1, z) == 'air' and b.solid(x, 0, z):
            b.set(x, 1, z, r.choice(['moss_carpet', 'brown_mushroom', 'moss_carpet', 'cobbled_deepslate_slab']))
    b.weather(OLD, .25, 9)
    b.save('ritual_site/sunken_altar')


if __name__ == '__main__':
    stone_circle(), chapel(), sunken()
