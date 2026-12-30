"""The Wrecked Pirate Ship: python tools/structure_gen/pirate_ship.py
One hull, broken in two ways: thrown on a reef out at sea, and run up on a beach. The bow points north (-z), the captain's cabin is aft."""
import math

from structure_kit import Build, pick

L, HALF, KEEL = 41, 6, 0            # length, half beam; the hull's own layers: keel 0, waterline 4, deck 8, cabin floor 9, poop deck 13


def half_width(z, y):
    """How wide the hull is there (from its middle), or -1 outside of it. z 0 is the bow."""
    if y < 0 or z < 0 or z >= L:
        return -1
    bow = min(1.0, max(0.0, (z + 1 - max(0, 5 - y) * .7) / 14)) ** .55
    stern = 1.0 if z < L - 9 else 1 - .28 * ((z - L + 9) / 9) ** 1.5 * (1.7 if y < 5 else .7)
    belly = min(1.0, .34 + y * .17)
    return HALF * bow * stern * belly


def ship(b, ox, oy, z0=0, z1=L, tilt=0.0):
    """Draws the hull from z0 to z1 with its middle at ox and its keel at height oy."""
    r = b.rng
    wood = lambda y: pick(r, dark_oak_planks=6, spruce_planks=1) if y not in (6, 7) else pick(r, spruce_planks=6, dark_oak_planks=1)
    lift = lambda z: round((z - z0) * tilt)
    S = lambda x, y, z, block, **more: b.set(ox + x, oy + y + lift(z), z, block, **more)
    rail = lambda z: 9 if z < L - 12 else 14                                   # the top of the hull: bulwark amidships, higher aft
    for z in range(z0, z1):
        for y in range(0, rail(z) + 1):
            w = half_width(z, min(y, 8))
            if w < 0:
                continue
            for x in range(-HALF, HALF + 1):
                if abs(x) > w + .3:
                    continue
                edge = abs(x) + 1 > w + .3 or half_width(z, y - 1) < abs(x) - .3 or half_width(z - 1, min(y, 8)) < abs(x) - .3 or z == L - 1
                if edge:
                    S(x, y, z, 'dark_oak_log[axis=z]' if y in (5, 9) else wood(y))
                elif y == 8 or y == 0:
                    S(x, y, z, pick(r, spruce_planks=5, stripped_spruce_wood=1))
                elif y > 4:                                                     # what lies deeper is left to the sea
                    S(x, y, z, 'air')
        if 14 < z < L - 12:                                                     # gun ports and their guns
            if z % 4 == 0:
                for s in (-1, 1):
                    w = int(half_width(z, 6) + .3)
                    S(s * w, 6, z, f'spruce_trapdoor[facing={"west" if s < 0 else "east"},half=top,open=true]')
                    S(s * (w - 1), 6, z, f'blackstone_wall'), S(s * (w - 2), 6, z, 'polished_blackstone'), S(s * (w - 1), 5, z, 'dark_oak_slab[type=bottom]')
        if z < L - 12 and z > 2 and z % 3 == 0:                                 # rail posts
            for s in (-1, 1):
                w = int(half_width(z, 8) + .3)
                S(s * w, 10, z, 'dark_oak_fence')
    # inside the hold: ribs, a lower deck forward
    for z in range(max(z0, 8), min(z1, L - 2)):
        if z % 5 == 0:
            for x in range(-HALF, HALF + 1):
                if b.get(ox + x, oy + 7 + lift(z), z) == 'air':
                    S(x, 7, z, 'dark_oak_log[axis=x]')
    if z1 == L:
        aft(b, S)
    if z0 == 0:                                                                 # bowsprit and figurehead
        for i in range(6):
            b.set(ox, oy + 9 + i // 2 + lift(z0), 5 - i, 'dark_oak_log[axis=z]') if 5 - i >= 0 else None
        S(0, 8, 3, 'bone_block[axis=y]'), S(0, 9, 3, 'wither_skeleton_skull[rotation=0]')
    return S


def aft(b, S):
    """The cabin and everything on the last twelve blocks of the ship."""
    r = b.rng
    front, back = L - 12, L - 1
    for z in range(front, back + 1):                                            # the cabin's floor, its roof (the poop deck)
        w = int(half_width(z, 8) + .3)
        for x in range(-w, w + 1):
            S(x, 9, z, 'dark_oak_planks') if abs(x) < w else None
            S(x, 13, z, pick(r, spruce_planks=4, stripped_spruce_wood=1)) if abs(x) < w else None
    w = int(half_width(front, 8) + .3)
    for x in range(-w, w + 1):                                                  # its front wall, with a door and two lamps
        for y in range(9, 14):
            S(x, y, front, 'dark_oak_log[axis=y]' if x in (-3, 3) else 'spruce_planks')
    for y, half in ((10, 'lower'), (11, 'upper')):
        S(0, y, front, f'dark_oak_door[facing=south,half={half},hinge=left,open=false]')
    S(0, 9, front - 1, 'dark_oak_stairs[facing=south]'), S(-1, 9, front - 1, 'dark_oak_stairs[facing=south]'), S(1, 9, front - 1, 'dark_oak_stairs[facing=south]')
    S(-2, 11, front, 'yellow_stained_glass_pane'), S(2, 11, front, 'yellow_stained_glass_pane')
    for x in (-3, 3):
        S(x, 12, front - 1, 'dark_oak_fence'), S(x, 11, front - 1, 'lantern[hanging=true]')
    for x in (-3, -2, 0, 2, 3):                                                 # stern windows, golden scrolls
        S(x, 11, back, 'yellow_stained_glass_pane'), S(x, 12, back, 'yellow_stained_glass_pane')
    for x in (-1, 1):
        S(x, 12, back, 'gold_block' if x == 1 else 'raw_gold_block')
    for z in (front + 3, front + 6):
        w = int(half_width(z, 8) + .3)
        S(-w, 11, z, 'yellow_stained_glass_pane'), S(w, 11, z, 'yellow_stained_glass_pane')
    # the captain's things
    for z in range(front + 2, back - 1):
        for x in (-1, 0, 1):
            S(x, 10, z, 'red_carpet')
    S(0, 10, back - 3, 'dark_oak_slab[type=top]'), S(-1, 10, back - 3, 'dark_oak_slab[type=top]'), S(1, 10, back - 3, 'dark_oak_slab[type=top]')
    S(0, 11, back - 3, 'candle[candles=3,lit=true]'), S(1, 11, back - 3, 'skeleton_skull[rotation=8]'), S(0, 10, back - 2, 'dark_oak_stairs[facing=south]')
    S(-1, 11, back - 3, 'flower_pot')
    S(-3, 10, back - 2, 'chest[facing=east]', loot='chests/pirate_captain'), S(3, 10, back - 2, 'barrel[facing=up]', loot='chests/pirate_ship')
    S(3, 10, front + 2, 'cartography_table'), S(-3, 10, front + 3, 'red_bed[facing=south,part=foot]', nbt={'id': 'minecraft:bed'})
    S(-3, 10, front + 4, 'red_bed[facing=south,part=head]', nbt={'id': 'minecraft:bed'}), S(3, 10, front + 5, 'bookshelf'), S(3, 11, front + 5, 'bookshelf')
    S(0, 12, front + 5, 'lantern[hanging=true]')
    # the wheel on the deck above, rails, two stern lamps
    S(0, 14, front + 3, 'dark_oak_fence'), S(0, 15, front + 3, 'spruce_trapdoor[facing=south,half=bottom,open=true]')
    for x in (-3, 0, 3):
        S(x, 15, back, 'dark_oak_fence'), S(x, 16, back, 'lantern' if x else 'soul_lantern')
    w = int(half_width(front, 8) + .3)
    for x in range(-w + 1, w):
        S(x, 14, front, 'dark_oak_fence') if x not in (-3, -2) else None
    for i in range(5):                                                          # steps from the main deck up to it
        S(-w + 1, 9 + i, front - 5 + i, 'spruce_stairs[facing=south]')
        for y in range(9, 9 + i):
            S(-w + 1, y, front - 5 + i, 'spruce_planks')
    for y in (10, 11, 12):
        S(-w + 1, y, front, 'spruce_planks')


def mast(S, z, foot, height, broken, r, sail='black'):
    for y in range(foot, foot + height):
        S(0, y, z, 'stripped_dark_oak_log[axis=y]' if y > foot + 1 else 'dark_oak_log[axis=y]')
    if broken:
        S(0, foot + height, z, 'dark_oak_fence')
        return
    for q, (y, wide) in enumerate(((foot + height - 8, 7), (foot + height - 2, 5))):  # two yards, their sails in rags
        for x in range(-wide, wide + 1):
            S(x, y, z, 'stripped_spruce_log[axis=x]') if x else None
            drop = 5 if q == 0 else 4
            for d in range(1, drop + 1):
                if x and r.random() > .12 + .2 * d - .02 * abs(x):
                    S(x, y - d, z, f'{sail}_wool' if r.random() < .85 else 'gray_wool')
    S(0, foot + height - 9, z, 'spruce_fence')


def goods(S, z_from, z_to, r, floor):
    """Casks, powder and the gold in the hold."""
    for z in range(z_from, z_to):
        for x in (-3, -2, 2, 3):
            if r.random() < .4 and half_width(z, floor) > abs(x) + 1:
                S(x, floor, z, r.choice(['barrel[facing=up]', 'barrel[facing=east]', 'spruce_planks', 'decorated_pot[facing=south]', 'hay_block[axis=y]']))


FLAG = [{'pattern': 'minecraft:skull', 'color': 'white'}, {'pattern': 'minecraft:cross', 'color': 'red'}, {'pattern': 'minecraft:skull', 'color': 'white'}]


def reef():
    """Out at sea: the back is broken, the stern sits high on the rocks and the bow hangs down into the water. Sea level is y 26."""
    W, D, sea = 31, 47, 26
    b = Build(W, 50, D, seed=5)
    r, ox = b.rng, 15
    # the reef: a rough cone, down to where the sea floor will be
    rock = pick(r, stone=4, andesite=3, cobblestone=2, tuff=2, mossy_cobblestone=1, gravel=1)
    for y in range(0, sea + 4):
        size = 15 - (y / (sea + 4)) * 8.5
        for z in range(D):
            for x in range(W):
                q = math.hypot((x - ox) / 1.0, (z - 30) / 1.25) + 1.3 * math.sin(x * .9 + y * .35) + 1.1 * math.cos(z * .7 - y * .3)
                if q < size:
                    b.set(x, y, z, rock)
    for z in range(D):                                                            # weed, coral and one or two spikes that broke the keel
        for x in range(W):
            for y in range(sea + 5, sea - 8, -1):
                if b.solid(x, y, z) and not b.solid(x, y + 1, z):
                    if y >= sea and r.random() < .25:
                        b.set(x, y + 1, z, r.choice(['moss_carpet', 'cobblestone_slab']))
                    break
    for x, z, h in ((ox - 8, 24, 7), (ox + 9, 33, 9), (ox + 7, 19, 5), (ox - 9, 38, 5)):
        for y in range(sea - 6, sea + h):
            k = 2.6 * (1 - (y - sea + 6) / (h + 7))
            for dx in range(-3, 4):
                for dz in range(-3, 4):
                    if math.hypot(dx, dz) <= k + .3:
                        b.set(x + dx, y, z + dz, rock)
    z0 = 3
    hull = Build(W, 50, D, seed=6)
    stern = ship(hull, ox, sea - 1, 19, L)
    mast(stern, 24, 8, 17, False, r)
    stern(1, 23, 24, 'black_wall_banner[facing=east]', nbt={'id': 'minecraft:banner', 'patterns': FLAG})
    goods(stern, 21, L - 3, r, 5)
    for z, x in ((L - 6, 0), (L - 7, 1), (L - 8, -1)):
        stern(x, 5, z, r.choice(['raw_gold_block', 'gold_block']) if x < 1 else 'decorated_pot[facing=north]')
    stern(1, 5, L - 6, 'chest[facing=north]', loot='chests/pirate_treasure'), stern(-2, 5, L - 9, 'barrel[facing=up]', loot='chests/pirate_ship')
    for y in range(5, 8):
        stern(3, y, L - 13, 'ladder[facing=north]')
    stern(3, 8, L - 13, 'spruce_trapdoor[facing=north,half=top,open=false]'), stern(3, 7, L - 12, 'dark_oak_planks'), stern(3, 6, L - 12, 'dark_oak_planks'), stern(3, 5, L - 12, 'dark_oak_planks')
    hull.spot('pirate_captain:75%', ox, sea - 1 + 10, L - 7, 180), hull.spot('pirate_crew', ox + 2, sea - 1 + 9, L - 15), hull.spot('pirate_crew:60%', ox - 2, sea - 1 + 14, L - 6)
    hull.erode(lambda x, y, z: max(0, 1.5 - (z - 18.5 + .35 * abs(x - ox)) * .38) * (.8 + .2 * math.sin(x * 2 + y)) + (.05 if y > sea + 14 else 0) if z < 24 else (.05 if y > sea + 14 else .015), seed=4)
    hull.drop_loose(sea + 2)
    b.paste(hull, 0, 0, z0)
    bow = Build(W, 50, D, seed=9)                                                 # the bow, sunk to its deck and turned a little
    part = ship(bow, ox - 4, sea - 7, 0, 18, tilt=.16)
    mast(part, 13, 8, 6, True, r), goods(part, 6, 17, r, 5)
    part(-1, 5, 11, 'barrel[facing=up]', loot='chests/pirate_ship')
    bow.erode(lambda x, y, z: max(0, 1.3 - (18 - z) * .4), seed=8), bow.drop_loose(sea)
    for at in list(bow.cells):                                                    # what is under water is wet inside
        if bow.get(*at) == 'air' and at[1] <= sea:
            bow.clear(*at)
    b.paste(bow, 0, 0, 0)
    for at in [a for a in b.cells if b.get(*a) == 'air' and a[1] < sea - 0 and a[2] < 21]:
        b.clear(*at)
    for _ in range(26):                                                           # wreckage
        x, z = r.randint(1, W - 2), r.randint(1, 24)
        if (x, sea + 1, z) not in b.cells and (x, sea, z) not in b.cells:
            b.set(x, sea + 1, z, r.choice(['spruce_slab[type=bottom]', 'dark_oak_slab[type=bottom]', 'spruce_trapdoor[facing=north,half=bottom,open=false]', 'oak_slab'])) if r.random() < .5 else None
    b.weather({'dark_oak_planks': ["spruce_planks"]}, .1, 2)
    b.save('pirate_ship/on_the_reef')


def beached():
    """Run up on the sand, sunk into it to the waterline; the middle is stove in and the main mast lies over the side. The sand is y 4."""
    W, D, sand = 29, 45, 4
    b = Build(W, 32, D, seed=15)
    r, ox = b.rng, 12
    S = ship(b, ox, 0, 0, L)
    mast(S, 13, 8, 14, False, r, 'white'), mast(S, 24, 8, 3, True, r)
    S(1, 20, 13, 'black_wall_banner[facing=east]', nbt={'id': 'minecraft:banner', 'patterns': FLAG})
    for z in range(1, L - 1):                                                     # sand has come in
        for y in range(1, 6):
            for x in range(-HALF, HALF + 1):
                at = (ox + x, y, z)
                if abs(x) < half_width(z, y) - .7 and (y < 5 or r.random() < .35 and z < L - 12):
                    b.set(*at, 'sand')
    goods(S, 8, L - 4, r, 5)
    for x, z in ((0, L - 6), (-1, L - 7)):
        S(x, 5, z, 'raw_gold_block' if x else 'gold_block')
    S(1, 5, L - 6, 'chest[facing=north]', loot='chests/pirate_treasure'), S(-2, 5, L - 9, 'barrel[facing=up]', loot='chests/pirate_ship'), S(2, 5, 12, 'barrel[facing=up]', loot='chests/pirate_ship')
    b.spot('pirate_captain:75%', ox, 10, L - 7, 180), b.spot('pirate_crew', ox + 2, 9, 18), b.spot('pirate_crew:60%', ox - 2, 14, L - 6)
    b.erode(lambda x, y, z: max(0, 1.5 - math.dist((x * 1.0, y * .9, z), (ox + 6, 6, 21)) / 4.6) + (.05 if y > 15 else .012), keep=lambda x, y, z: y < 4, seed=3)
    b.drop_loose(4)
    for i in range(12):                                                           # the main mast, fallen to the east
        b.set(ox + 4 + i, 9 - min(4, i // 2) if i < 10 else 5, 24 - i // 5, 'stripped_dark_oak_log[axis=x]')
    for i in range(4, 11):
        for dz in range(-3, 4):
            if r.random() < .6 and abs(dz) <= 3:
                b.set(ox + 4 + i, 5, 23 + dz, 'white_wool' if r.random() < .8 else 'light_gray_carpet', only_empty=True)
    for x, z, block in ((ox + 9, 18, 'campfire[lit=false,facing=north]'), (ox + 11, 17, 'barrel[facing=up]'), (ox + 8, 28, 'spruce_planks'), (ox + 12, 30, 'decorated_pot[facing=west]'),
                        (ox + 10, 13, 'skeleton_skull[rotation=5]'), (ox + 13, 26, 'spruce_slab')):
        b.set(x, 4, z, 'sand'), b.set(x, 5, z, block)
    b.weather({'dark_oak_planks': ['spruce_planks']}, .1, 2)
    b.save('pirate_ship/beached')


if __name__ == '__main__':
    reef(), beached()
