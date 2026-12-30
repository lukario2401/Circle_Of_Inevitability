"""The Secret Gathering House: python tools/structure_gen/gathering_house.py
An ordinary house that nobody seems to live in. In its cellar a painting hides a passage, and behind that masked Beyonders trade.
Two houses (a timbered town house, a lodge in the woods) over the same kind of hall. DEEP layers of each file lie below the ground."""
import math

from structure_kit import SIDES, Build, pick

DEEP = 9                       # y of the house's floor: the layers under it are the cellar and the hall. site json: "sink" 10 (floor included)


def hall(b, x0, z0, wood, cloth, stone):
    """The gathering hall: 17 wide, 15 deep inside, its floor at y 1. Its door is in the north wall (z0), in the middle."""
    r = b.rng
    x1, z1, c = x0 + 18, z0 + 16, x0 + 9
    b.box(x0, 0, z0, x1, DEEP - 1, z1, stone)
    b.box(x0 + 1, 1, z0 + 1, x1 - 1, DEEP - 2, z1 - 1, 'air')
    b.box(x0 + 1, 0, z0 + 1, x1 - 1, 0, z1 - 1, lambda x, y, z: 'polished_blackstone' if (x + z) % 2 else 'polished_deepslate')
    # wainscot, pillars, a vault of beams
    b.walls(x0 + 1, 1, z0 + 1, x1 - 1, 1, z1 - 1, 'air')
    b.walls(x0, 1, z0, x1, 2, z1, f'{wood}_planks'), b.walls(x0, 3, z0, x1, 3, z1, f'stripped_{wood}_log[axis=x]')
    for x in (x0 + 1, x0 + 5, x1 - 5, x1 - 1):
        for z in (z0 + 1, z1 - 1):
            b.box(x, 1, z, x, DEEP - 2, z, f'{wood}_log[axis=y]')
    for z in (z0 + 5, z0 + 11):
        for x, face in ((x0 + 1, 'east'), (x1 - 1, 'west')):
            b.box(x, 1, z, x, DEEP - 2, z, f'{wood}_log[axis=y]')
        b.box(x0 + 1, DEEP - 2, z, x1 - 1, DEEP - 2, z, f'{wood}_log[axis=x]')
        b.set(x0 + 2, DEEP - 3, z, f'{wood}_stairs[facing=west,half=top]'), b.set(x1 - 2, DEEP - 3, z, f'{wood}_stairs[facing=east,half=top]')
        for x, lamp in ((c - 3, 'soul_lantern'), (c, 'lantern'), (c + 3, 'soul_lantern'), (x0 + 3, 'lantern'), (x1 - 3, 'lantern')):
            b.set(x, DEEP - 3, z, 'iron_chain[axis=y]'), b.set(x, DEEP - 4, z, f'{lamp}[hanging=true]')
    # the long table under a carpet, high chairs round it, candles and cards
    b.box(x0 + 2, 1, z0 + 2, x1 - 2, 1, z1 - 4, f'{cloth}_carpet')
    b.box(c - 1, 1, z0 + 4, c + 1, 1, z0 + 10, f'{wood}_slab[type=top]')
    for z in range(z0 + 4, z0 + 11):
        b.set(c, 2, z, 'black_carpet')
    for z in (z0 + 4, z0 + 6, z0 + 8, z0 + 10):
        b.set(c - 2, 1, z, f'{wood}_stairs[facing=west]'), b.set(c + 2, 1, z, f'{wood}_stairs[facing=east]')
    for i, z in enumerate((z0 + 5, z0 + 7, z0 + 9)):
        b.set(c - 1 + 2 * (i % 2), 2, z, f'white_candle[candles={3 - i % 2},lit=true]')
    b.set(c + 1, 2, z0 + 5, 'potted_wither_rose'), b.set(c - 1, 2, z0 + 7, 'player_head[rotation=4]'), b.set(c + 1, 2, z0 + 9, 'decorated_pot[facing=west]')
    # the host's dais at the far end: a throne-like chair before a banner wall
    b.box(c - 5, 1, z1 - 3, c + 5, 1, z1 - 1, 'polished_blackstone_bricks')
    b.box(c - 5, 1, z1 - 4, c + 5, 1, z1 - 4, 'polished_blackstone_brick_stairs[facing=south]')
    b.set(c, 2, z1 - 2, f'{wood}_stairs[facing=south]'), b.box(c, 2, z1 - 1, c, 4, z1 - 1, 'chiseled_polished_blackstone')
    for x in (c - 1, c + 1):
        b.set(x, 2, z1 - 2, 'polished_blackstone_brick_wall'), b.set(x, 3, z1 - 2, 'purple_candle[candles=2,lit=true]')
    eye = [{'pattern': f'minecraft:{p}', 'color': k} for p, k in (('gradient_up', 'purple'), ('circle', 'white'), ('rhombus', 'black'), ('border', 'yellow'))]
    for x in (c - 4, c - 2, c + 2, c + 4):
        b.set(x, 5, z1 - 1, 'black_wall_banner[facing=north]', nbt={'id': 'minecraft:banner', 'patterns': eye})
    # the arms dealer's corner (west) and the apothecary's (east)
    b.box(x0 + 1, 1, z0 + 6, x0 + 1, 1, z0 + 10, 'barrel[facing=east]'), b.box(x0 + 1, 2, z0 + 7, x0 + 1, 2, z0 + 9, f'{wood}_shelf[facing=east]')
    b.set(x0 + 3, 1, z0 + 7, 'smithing_table'), b.set(x0 + 3, 1, z0 + 9, 'grindstone[face=floor,facing=east]'), b.set(x0 + 1, 3, z0 + 8, 'tripwire_hook[facing=east]')
    b.box(x1 - 1, 1, z0 + 6, x1 - 1, 3, z0 + 10, 'bookshelf'), b.set(x1 - 1, 2, z0 + 8, 'chiseled_bookshelf[facing=west]')
    b.set(x1 - 3, 1, z0 + 7, 'brewing_stand'), b.set(x1 - 3, 1, z0 + 9, 'water_cauldron[level=2]'), b.set(x1 - 2, 1, z0 + 6, 'potted_blue_orchid')
    for x in (x0 + 1, x1 - 1):                                                   # lamps over the two dealers
        b.set(x + (1 if x < c else -1), DEEP - 2, z0 + 8, 'iron_chain[axis=y]'), b.set(x + (1 if x < c else -1), DEEP - 3, z0 + 8, 'lantern[hanging=true]')
    # a bar of casks by the door, the strongbox behind the dais
    for x in (x0 + 2, x0 + 3, x1 - 3, x1 - 2):
        b.set(x, 1, z0 + 1, 'barrel[facing=south]'), b.set(x, 2, z0 + 1, r.choice(['barrel[facing=south]', 'lantern', 'decorated_pot[facing=south]']))
    b.loot(x0 + 2, 1, z1 - 1, 'chests/gathering_house', 'chest[facing=north]'), b.loot(x1 - 2, 1, z1 - 1, 'chests/gathering_house', 'barrel[facing=up]')
    for x in (x0 + 2, x1 - 2):
        b.set(x, 1, z1 - 2, 'cobweb') if x == x0 + 2 and r.random() < .5 else None
    b.spot('masked_arms', x0 + 2, 1, z0 + 8, -90), b.spot('masked_apothecary', x1 - 2, 1, z0 + 8, 90)
    b.spot('masked_informant', c, 2, z1 - 3, 180), b.spot('masked_any:60%', c - 3, 1, z0 + 9, -90)


def passage(b, x, z0, z1, stone):
    """A low corridor north to south, 1 wide, with its floor at y 1."""
    b.box(x - 1, 0, z0, x + 1, 4, z1, stone), b.box(x, 1, z0, x, 3, z1, 'air')
    for z in range(z0 + 2, z1, 4):
        b.set(x, 3, z, 'soul_lantern[hanging=true]')


def cellar(b, x0, z0, x1, z1, door_x, wood, stone):
    """The wine cellar under the house, its floor at y 1; the painting hangs over the passage in its south wall at door_x."""
    b.box(x0, 0, z0, x1, 5, z1, stone), b.box(x0 + 1, 1, z0 + 1, x1 - 1, 4, z1 - 1, 'air')
    b.box(x0 + 1, 0, z0 + 1, x1 - 1, 0, z1 - 1, pick(b.rng, packed_mud=3, coarse_dirt=2, cobblestone=2))
    for x in range(x0 + 1, x1):
        if abs(x - door_x) > 1:
            for y in (1, 2, 3):
                b.set(x, y, z1 - 1, 'barrel[facing=north]' if (x + y) % 3 else 'barrel[facing=north,open=true]')
    b.box(door_x, 1, z1, door_x, 2, z1, 'air')                                   # the opening, and what the painting holds on to
    b.set(door_x, 1, z1, f'{wood}_wall_sign[facing=north]'), b.set(door_x, 2, z1, f'{wood}_wall_sign[facing=north]')
    b.box(door_x, 1, z1 + 1, door_x, 2, z1 + 1, 'air')
    b.painting(door_x, 1, z1 - 1, 'north', 'graham')
    b.set(door_x + 1, 3, z1 - 1, 'wall_torch[facing=north]')
    b.set(x0 + 1, 1, z0 + 1, 'cobweb'), b.set(x1 - 1, 4, z0 + 1, 'cobweb')
    b.set(x1 - 1, 1, z0 + 2, 'decorated_pot[facing=west]')


INVITATION = ['To whom it concerns,\n\nthe evening takes place as arranged. Keep your face to yourself and we will keep ours.',
              'Go down to the wine. The gentleman in the painting has seen worse than you; walk straight at him.\n\nNo questions about Pathways. No blood on the carpet.']


def townhouse():
    W, D = 21, 41
    b = Build(W, DEEP + 20, D, seed=31)
    r, F = b.rng, DEEP
    stone = pick(r, deepslate_bricks=6, cracked_deepslate_bricks=1, deepslate_tiles=2)
    # under the ground
    hall(b, 1, 24, 'dark_oak', 'red', stone)
    passage(b, 10, 13, 24, stone)
    b.box(9, 1, 24, 11, 3, 24, 'dark_oak_planks'), b.box(10, 1, 24, 10, 2, 24, 'air')
    cellar(b, 4, 2, 16, 12, 10, 'dark_oak', pick(r, cobblestone=4, mossy_cobblestone=1, stone_bricks=2))
    # the house: 13 x 13, brick below, timber above
    x0, z0, x1, z1 = 4, 1, 16, 13
    b.box(x0, F, z0, x1, F, z1, 'cobblestone'), b.box(x0 + 1, F, z0 + 1, x1 - 1, F, z1 - 1, 'spruce_planks')
    b.box(x0 + 1, F + 1, z0 + 1, x1 - 1, F + 14, z1 - 1, 'air')
    b.walls(x0, F + 1, z0, x1, F + 4, z1, 'bricks')
    b.walls(x0, F + 1, z0, x1, F + 1, z1, 'stone_bricks')
    b.box(x0 - 1, F + 5, z0 - 1, x1 + 1, F + 5, z1 + 1, 'spruce_planks')
    b.walls(x0 - 1, F + 5, z0 - 1, x1 + 1, F + 5, z1 + 1, lambda x, y, z: 'dark_oak_log[axis=x]' if z in (z0 - 1, z1 + 1) else 'dark_oak_log[axis=z]')
    b.walls(x0 - 1, F + 6, z0 - 1, x1 + 1, F + 9, z1 + 1, 'white_terracotta')
    b.box(x0, F + 6, z0, x1, F + 9, z1, 'air')
    for x in (x0, x1):
        for z in (z0, z1):
            b.box(x, F, z, x, F + 4, z, 'stone_bricks')
    for x in range(x0 - 1, x1 + 2):
        for z in range(z0 - 1, z1 + 2):
            edge_x, edge_z = x in (x0 - 1, x1 + 1), z in (z0 - 1, z1 + 1)
            if edge_x and (z - z0 + 1) % 7 == 0 or edge_z and (x - x0 + 1) % 7 == 0:
                b.box(x, F + 6, z, x, F + 9, z, 'dark_oak_log[axis=y]')
            elif edge_x or edge_z:
                b.set(x, F + 9, z, 'dark_oak_log[axis=' + ('z' if edge_x else 'x') + ']')
    # braces and jetty brackets
    for x in (x0 + 2, x0 + 6, x1 - 2):
        b.set(x, F + 4, z1 + 1, 'dark_oak_stairs[facing=north,half=top]'), b.set(x, F + 4, z0 - 1, 'dark_oak_stairs[facing=south,half=top]')
    # the roof: steep, dark, its ridge along x; gables east and west
    top = F + 10
    for i in range(8):
        y = top + i
        for x in range(x0 - 2, x1 + 3):
            b.set(x, y, z0 - 2 + i, 'deepslate_tile_stairs[facing=south]'), b.set(x, y, z1 + 2 - i, 'deepslate_tile_stairs[facing=north]')
        for x in (x0 - 1, x1 + 1):
            for z in range(z0 - 1 + i, z1 + 2 - i):
                b.set(x, y, z, 'dark_oak_log[axis=y]' if z == 7 else 'white_terracotta')
        for x in range(x0, x1 + 1):
            for z in range(z0 - 1 + i, z1 + 2 - i):
                b.set(x, y, z, 'air')
    b.box(x0 - 2, top + 8, 7, x1 + 2, top + 8, 7, 'deepslate_tile_slab[type=bottom]'), b.box(x0 - 2, top + 7, 7, x1 + 2, top + 7, 7, 'deepslate_tiles')
    b.box(x0, top, z0, x1, top, z1, 'spruce_planks')                                    # the attic's floor
    for x in (x0 - 1, x1 + 1):
        b.box(x, top + 2, 6, x, top + 3, 8, 'gray_stained_glass_pane')
    # windows: boarded below, curtained above
    boards = lambda f: r.choice([f'spruce_trapdoor[facing={f},half=bottom,open=true]', f'spruce_trapdoor[facing={f},half=top,open=true]'])
    for x in (x0 + 2, x0 + 3, x1 - 3, x1 - 2):
        for z, f in ((z0, 'north'), (z1, 'south')):
            dz = SIDES[f][1]
            b.box(x, F + 2, z, x, F + 3, z, 'glass_pane')
            for y in (2, 3):
                if r.random() < .8:
                    b.set(x, F + y, z + dz, boards(f))
    for z in (4, 5, 9, 10):
        for x, f in ((x0, 'west'), (x1, 'east')):
            b.box(x, F + 2, z, x, F + 3, z, 'glass_pane')
            for y in (2, 3):
                if r.random() < .7:
                    b.set(x + SIDES[f][0], F + y, z, boards(f))
        for x in (x0 - 1, x1 + 1):
            b.box(x, F + 7, z, x, F + 8, z, 'gray_stained_glass_pane')
    for x in (x0 + 2, x0 + 3, x1 - 3, x1 - 2):
        for z in (z0 - 1, z1 + 1):
            b.box(x, F + 7, z, x, F + 8, z, 'gray_stained_glass_pane')
    # the front door, under a dead lantern; a porch step
    b.door(10, F + 1, z1, 'north', 'dark_oak_door')
    b.box(9, F, z1 + 1, 11, F, z1 + 2, 'stone_brick_slab[type=top]'), b.set(12, F + 3, z1 + 1, 'soul_lantern[hanging=true]'), b.set(12, F + 4, z1 + 1, 'dark_oak_fence')
    b.sign(8, F + 2, z1 + 1, ['', 'TO LET', 'enquire below'], 'dark_oak_wall_sign[facing=south]')
    # inside, below: a parlour under dust sheets, a kitchen, the stairs up and down
    b.box(x0 + 1, F + 1, 7, 8, F + 4, 7, 'spruce_planks'), b.box(12, F + 1, 7, x1 - 1, F + 4, 7, 'spruce_planks')
    b.set(14, F + 1, 7, 'air'), b.set(14, F + 2, 7, 'air'), b.door(14, F + 1, 7, 'north', 'spruce_door', open_=True)
    b.box(6, F + 1, 9, 8, F + 1, 11, 'gray_carpet'), b.set(5, F + 1, 9, 'spruce_stairs[facing=west]'), b.set(5, F + 1, 10, 'spruce_stairs[facing=west]')
    b.set(7, F + 1, 10, 'spruce_fence'), b.set(7, F + 2, 10, 'white_carpet'), b.set(5, F + 1, 12, 'potted_dead_bush')
    b.lectern(12, F + 1, 12, 'west', 'An Invitation', 'the Host', INVITATION)
    b.box(15, F + 1, 9, 15, F + 3, 11, 'bookshelf'), b.set(15, F + 2, 10, 'cobweb'), b.set(13, F + 1, 9, 'dark_oak_stairs[facing=north]')
    b.box(x1 - 1, F + 1, 2, x1 - 1, F + 1, 4, 'smooth_stone'), b.set(x1 - 1, F + 1, 5, 'furnace[facing=west,lit=false]'), b.set(x1 - 1, F + 1, 2, 'cauldron')
    b.set(13, F + 1, 4, 'spruce_fence'), b.set(13, F + 2, 4, 'spruce_pressure_plate'), b.loot(12, F + 1, 2, 'chests/gathering_house_parlour')
    # the chimney, still warm
    b.box(4, F + 1, 9, 4, top + 8, 11, 'bricks'), b.box(3, F + 1, 9, 3, top + 9, 11, 'bricks'), b.set(3, top + 9, 10, 'campfire[lit=true,facing=north,signal_fire=false]')
    b.set(4, F + 1, 10, 'campfire[lit=false,facing=east]'), b.set(4, F + 2, 10, 'air')
    for z in (9, 11):
        b.set(3, top + 9, z, 'brick_wall')
    # the stair well by the north wall: up to the bedrooms, down (under a trapdoor) to the wine
    for i in range(5):
        b.set(5 + i, F + 1 + i, 2, 'spruce_stairs[facing=east]')
        for k in range(1, i + 1):
            b.set(5 + i, F + k, 2, 'spruce_planks')
    b.box(6, F + 5, 2, 9, F + 5, 2, 'air'), b.box(5, F + 5, 2, 5, F + 5, 2, 'air')
    b.box(6, F + 6, 3, 9, F + 6, 3, 'spruce_fence')
    b.box(7, 1, 5, 7, F, 5, 'ladder[facing=north]'), b.box(7, 1, 6, 7, F - 1, 6, 'cobblestone')
    b.set(7, F, 5, 'spruce_trapdoor[facing=north,half=top,open=false]')
    for y in range(5, F):
        b.box(6, y, 4, 8, y, 6, 'cobblestone', only_empty=True), b.set(7, y, 5, 'ladder[facing=north]')
    b.set(7, 5, 5, 'ladder[facing=north]'), b.set(6, F + 1, 5, 'barrel[facing=up]'), b.set(6, F + 2, 5, 'candle[candles=1,lit=false]')
    # upstairs: two bedrooms nobody sleeps in, a mask on the wall of one
    b.box(10, F + 6, z0, 10, F + 9, z1, 'spruce_planks'), b.box(10, F + 6, 6, 10, F + 7, 6, 'air'), b.door(10, F + 6, 6, 'west', 'spruce_door', open_=True)
    b.bed(6, F + 6, 12, 'south', 'gray'), b.bed(15, F + 6, 12, 'south', 'black'), b.set(7, F + 6, 13, 'barrel[facing=up]'), b.set(14, F + 6, 13, 'spruce_planks')
    b.set(14, F + 7, 13, 'candle[candles=2,lit=false]'), b.box(4, F + 6, 8, 6, F + 6, 10, 'brown_carpet'), b.box(12, F + 6, 8, 14, F + 6, 10, 'purple_carpet')
    b.loot(16, F + 6, 2, 'chests/gathering_house_parlour', 'chest[facing=west]'), b.set(12, F + 6, 1, 'dark_oak_stairs[facing=north]')
    b.set(16, F + 8, 12, 'cobweb'), b.set(4, F + 9, 13, 'cobweb'), b.painting(13, F + 7, 1, 'south', 'match')
    b.weather({'bricks': ['bricks', 'bricks', 'granite'], 'cobblestone': ['mossy_cobblestone']}, .2, 4)
    b.save('gathering_house/townhouse')


def lodge():
    W, D = 21, 40
    b = Build(W, DEEP + 15, D, seed=37)
    r, F = b.rng, DEEP
    stone = pick(r, tuff_bricks=5, polished_tuff=2, chiseled_tuff_bricks=1)
    hall(b, 1, 23, 'spruce', 'purple', stone)
    passage(b, 10, 12, 23, stone)
    b.box(9, 1, 23, 11, 3, 23, 'spruce_planks'), b.box(10, 1, 23, 10, 2, 23, 'air')
    cellar(b, 5, 2, 15, 11, 10, 'spruce', pick(r, cobblestone=3, mossy_cobblestone=2, tuff=2))
    # log walls on a stone foot, one tall room with a loft
    x0, z0, x1, z1 = 2, 1, 18, 12
    b.box(x0, F, z0, x1, F, z1, 'cobblestone'), b.box(x0 + 1, F, z0 + 1, x1 - 1, F, z1 - 1, 'oak_planks')
    b.box(x0 + 1, F + 1, z0 + 1, x1 - 1, F + 12, z1 - 1, 'air')
    b.walls(x0, F + 1, z0, x1, F + 5, z1, lambda x, y, z: 'spruce_log[axis=x]' if z in (z0, z1) else 'spruce_log[axis=z]')
    b.walls(x0, F + 1, z0, x1, F + 1, z1, pick(r, cobblestone=3, mossy_cobblestone=2, stone=1))
    for x in (x0, 7, 13, x1):
        for z in (z0, z1):
            b.box(x, F + 1, z, x, F + 5, z, 'stripped_spruce_log[axis=y]')
    for i in range(8):                                                             # the roof, ridge along x, deep eaves
        y = F + 5 + i
        for x in range(x0 - 1, x1 + 2):
            a, e = z0 - 1 + i, z1 + 1 - i
            if a < e:
                b.set(x, y, a, 'dark_oak_stairs[facing=south]'), b.set(x, y, e, 'dark_oak_stairs[facing=north]')
        for x in (x0, x1):
            for z in range(z0 + i, z1 + 1 - i):
                b.set(x, y, z, 'spruce_planks')
    b.box(x0 - 1, F + 12, 6, x1 + 1, F + 12, 7, 'dark_oak_slab[type=bottom]')
    for x in (x0, x1):
        b.box(x, F + 7, 6, x, F + 8, 7, 'brown_stained_glass_pane')
    for x in (4, 5, 15, 16):
        b.box(x, F + 2, z1, x, F + 3, z1, 'brown_stained_glass_pane')
        for dx, f in ((-1, 'south'), ):
            b.set(x, F + 2, z1 + 1, 'spruce_trapdoor[facing=south,half=bottom,open=true]') if r.random() < .5 else None
    for z in (4, 8):
        b.box(x0, F + 2, z, x0, F + 3, z + 1, 'brown_stained_glass_pane'), b.box(x1, F + 2, z, x1, F + 3, z + 1, 'brown_stained_glass_pane')
    # a porch along the front
    b.box(7, F, z1 + 1, 13, F, z1 + 3, 'spruce_planks'), b.box(6, F, z1 + 4, 14, F, z1 + 4, 'air')
    b.box(9, F, z1 + 4, 11, F, z1 + 4, 'spruce_stairs[facing=north]')
    for x in (7, 13):
        b.box(x, F + 1, z1 + 3, x, F + 3, z1 + 3, 'spruce_fence'), b.set(x, F + 4, z1 + 3, 'spruce_planks')
    b.box(6, F + 4, z1 + 1, 14, F + 4, z1 + 4, 'dark_oak_slab[type=top]'), b.set(11, F + 3, z1 + 2, 'lantern[hanging=true]')
    b.set(8, F + 1, z1 + 2, 'spruce_stairs[facing=west]'), b.box(12, F + 1, z1 + 1, 13, F + 1, z1 + 1, 'spruce_log[axis=x]')
    b.door(10, F + 1, z1, 'north', 'spruce_door')
    # the hearth, a bear of a carpet, trophies
    b.box(x0 + 1, F + 1, 5, x0 + 1, F + 12, 8, 'cobblestone'), b.box(x0 + 1, F + 1, 6, x0 + 1, F + 2, 7, 'air'), b.box(x0, F + 1, 5, x0, F + 12, 8, 'cobblestone')
    b.box(x0 + 1, F + 1, 6, x0 + 1, F + 1, 7, 'campfire[lit=true,facing=east]'), b.box(x0, F + 12, 5, x0 + 1, F + 13, 8, pick(r, cobblestone=2, mossy_cobblestone=1))
    b.box(x0 + 2, F, 5, x0 + 2, F, 8, 'stone_bricks'), b.box(5, F + 1, 5, 8, F + 1, 8, 'white_carpet'), b.box(6, F + 1, 6, 8, F + 1, 7, 'gray_carpet')
    b.set(6, F + 1, 4, 'spruce_stairs[facing=north]'), b.set(7, F + 1, 4, 'spruce_stairs[facing=north]'), b.set(7, F + 1, 9, 'spruce_stairs[facing=south]')
    b.lectern(12, F + 1, 11, 'north', 'An Invitation', 'the Host', INVITATION)
    b.box(14, F + 1, 9, 16, F + 1, 9, 'spruce_slab[type=top]'), b.set(15, F + 2, 9, 'candle[candles=3,lit=false]'), b.set(15, F + 1, 8, 'spruce_stairs[facing=north]'), b.set(15, F + 1, 10, 'spruce_stairs[facing=south]')
    b.set(x1 - 1, F + 1, 2, 'furnace[facing=south,lit=false]'), b.set(x1 - 2, F + 1, 2, 'crafting_table'), b.loot(x1 - 3, F + 1, 2, 'chests/gathering_house_parlour')
    b.set(x0 + 2, F + 4, 6, 'skeleton_wall_skull[facing=east]')
    # the loft over the east side, a ladder up to it; the way down behind the ladder, under a rug-coloured hatch
    b.box(12, F + 5, 2, x1 - 1, F + 5, 11, 'spruce_planks'), b.box(12, F + 6, 2, 12, F + 6, 11, 'spruce_fence'), b.set(12, F + 6, 6, 'air')
    b.box(11, F + 1, 6, 11, F + 5, 6, 'ladder[facing=west]'), b.box(12, F + 1, 6, 12, F + 4, 6, 'spruce_log[axis=y]')
    b.bed(16, F + 6, 6, 'east', 'brown'), b.loot(16, F + 6, 8, 'chests/gathering_house_parlour', 'chest[facing=west]'), b.set(15, F + 6, 4, 'barrel[facing=up]'), b.set(15, F + 7, 4, 'lantern')
    for y in range(5, F + 1):
        b.box(9, y, 3, 11, y, 5, 'cobblestone', only_empty=True)
    b.box(10, 1, 4, 10, F, 4, 'ladder[facing=south]'), b.box(10, 1, 3, 10, F - 1, 3, 'cobblestone')
    b.set(10, F, 4, 'spruce_trapdoor[facing=south,half=top,open=false]')
    b.set(9, F + 1, 3, 'barrel[facing=up]'), b.set(11, F + 1, 3, 'barrel[facing=up]'), b.set(9, F + 2, 3, 'lantern')
    b.weather({'cobblestone': ['mossy_cobblestone']}, .25, 4)
    b.save('gathering_house/lodge')


if __name__ == '__main__':
    townhouse(), lodge()
