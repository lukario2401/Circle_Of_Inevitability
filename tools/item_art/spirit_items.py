"""Models and textures of the spirituality potions and totems (item/spirit/SpiritBoost), the totem blocks' blockstates
and loot tables, and the two effect icons.

The number of tiers is read from SpiritBoost.java, so a new tier needs only its multiplier there and a run of this
script. A tier past the palette tables reuses the last palette. Requires Pillow; run from any directory."""
import json
import random
import re
from pathlib import Path
from PIL import Image, ImageDraw

MAIN = Path(__file__).resolve().parents[2] / 'src/main'
ASSETS = MAIN / 'resources/assets/circle_of_inevitability'
NS = 'circle_of_inevitability'
JAVA = (MAIN / 'java/net/lukario/circleofinevitability/item/spirit/SpiritBoost.java').read_text()


def tiers(name):
    body = re.search(r'\b' + name + r'\s*=\s*\{([^}]*)\}', JAVA).group(1)
    return len([x for x in body.split(',') if x.strip()])


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def mix(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


# Each material is a 16x16 tile of a 64x64 sheet.
TILES = ['body', 'glass', 'cork', 'metal', 'gem', 'wood', 'face', 'wing', 'dark', 'spark']


def origin(tile):
    i = TILES.index(tile)
    return (i % 4) * 16, (i // 4) * 16


def paint(img, tile, base, seed, grain=0.10, vertical=False):
    """A lit top left, shaded bottom right tile with a little noise (streaked along y if vertical)."""
    rnd = random.Random(seed)
    ox, oy = origin(tile)
    streak = [rnd.uniform(-grain, grain) for _ in range(16)]
    for y in range(16):
        for x in range(16):
            k = 0.16 - 0.32 * (x + y) / 30 + (streak[x] if vertical else rnd.uniform(-grain, grain))
            c = mix(base, (255, 255, 255), k) if k > 0 else mix(base, (0, 0, 0), -k)
            img.putpixel((ox + x, oy + y), c + (255,))


def box(tile, frm, to, rot=None):
    """A cuboid. Its faces take the part of the tile that matches where they are, so neighbours join up."""
    ox, oy = origin(tile)
    x0, y0, z0 = frm
    x1, y1, z1 = to

    def uv(a0, a1, b0, b1):
        a0, a1, b0, b1 = (min(16, max(0, v)) for v in (a0, a1, b0, b1))
        # model UVs are 0..16 over the whole 64px sheet, so one pixel is 0.25
        return [(ox + a0) / 4, (oy + b0) / 4, (ox + a1) / 4, (oy + b1) / 4]

    faces = {
        'north': uv(16 - x1, 16 - x0, 16 - y1, 16 - y0), 'south': uv(x0, x1, 16 - y1, 16 - y0),
        'west': uv(z0, z1, 16 - y1, 16 - y0), 'east': uv(16 - z1, 16 - z0, 16 - y1, 16 - y0),
        'up': uv(x0, x1, z0, z1), 'down': uv(x0, x1, 16 - z1, 16 - z0),
    }
    el = {'from': list(frm), 'to': list(to), 'faces': {k: {'uv': v, 'texture': '#0'} for k, v in faces.items()}}
    if rot:
        el['rotation'] = {'angle': rot[0], 'axis': rot[1], 'origin': list(rot[2])}
    return el


def pair(tile, frm, to, angle=0, pivot=None):
    """A box and its mirror image across x = 8."""
    rot = (angle, 'z', pivot) if angle else None
    mrot = (-angle, 'z', (16 - pivot[0], pivot[1], pivot[2])) if angle else None
    return [box(tile, frm, to, rot), box(tile, (16 - to[0], frm[1], frm[2]), (16 - frm[0], to[1], to[2]), mrot)]


# ---- potions ----------------------------------------------------------------------------------------------------

POTION_PALETTES = [  # liquid, metal, gem
    ('#6fd9cf', '#8d8f99', '#d8fff8'),
    ('#3fb4ef', '#b9a37a', '#cdeeff'),
    ('#4f6cf2', '#c9a24a', '#a9f4ff'),
    ('#9a52ea', '#e2bd55', '#ffc9f4'),
    ('#f2c94e', '#f1e6c4', '#7ff6ff'),
]


def potion_texture(tier, palettes=POTION_PALETTES, surface=9):
    """surface: the row (16 - y) of the liquid's surface."""
    liquid, metal, gem = (rgb(c) for c in palettes[min(tier, len(palettes)) - 1])
    img = Image.new('RGBA', (64, 64))
    d = ImageDraw.Draw(img)
    rnd = random.Random(tier)
    # the flask: empty glass above the liquid's surface, the liquid darkening to the bottom
    ox, oy = origin('body')
    for y in range(16):
        for x in range(16):
            if y < surface:
                c = mix((200, 228, 236), liquid, 0.18)
            elif y == surface:
                c = mix(liquid, (255, 255, 255), 0.6)
            else:
                c = mix(liquid, (10, 6, 40), (y - surface) / 11)
            c = mix(c, (255, 255, 255), 0.35) if x in (5, 6) and y > surface - 2 else c
            c = mix(c, (0, 0, 0), 0.18) if x in (11, 12) else c
            img.putpixel((ox + x, oy + y), c + (255,))
    for _ in range(3 + tier * 2):  # bubbles and motes
        img.putpixel((ox + rnd.randint(4, 11), oy + rnd.randint(surface + 1, 14)), mix(liquid, (255, 255, 255), 0.75) + (255,))
    paint(img, 'glass', (190, 222, 232), tier, 0.05)
    paint(img, 'cork', (156, 112, 70), tier, 0.16, True)
    paint(img, 'metal', metal, tier + 10, 0.07)
    paint(img, 'gem', gem, tier + 20, 0.22)
    paint(img, 'spark', mix(liquid, (255, 255, 255), 0.45), tier + 30, 0.25)
    paint(img, 'dark', mix(metal, (0, 0, 0), 0.45), tier + 40)
    return img


def potion_model(tier):
    # a round-bellied flask, a shoulder, a neck, a lip
    el = [box('body', (5, 1, 5), (11, 8, 11)), box('body', (4, 2, 6), (12, 7, 10)), box('body', (6, 2, 4), (10, 7, 12)),
          box('body', (6, 8, 6), (10, 9, 10)), box('glass', (7, 9, 7), (9, 12, 9)), box('glass', (6.5, 12, 6.5), (9.5, 13, 9.5))]
    if tier < 5:
        el.append(box('cork', (7.25, 13, 7.25), (8.75, 14.5, 8.75)))
    if tier >= 2:  # a collar
        el.append(box('metal', (6.5, 9.5, 6.5), (9.5, 10.5, 9.5)))
    if tier >= 3:  # a foot and a gem on each face of the belly
        el += [box('metal', (4.5, 0, 4.5), (11.5, 1.25, 11.5)),
               box('gem', (7, 3.5, 3.5), (9, 5.5, 4)), box('gem', (7, 3.5, 12), (9, 5.5, 12.5))]
    if tier >= 4:  # arms from the neck to the shoulders of the belly
        el += pair('metal', (3.5, 7, 7.5), (4.5, 10.5, 8.5)) + pair('metal', (4.5, 9.75, 7.5), (6.5, 10.5, 8.5))
        el += pair('gem', (3, 6, 7), (5, 7.5, 9))
    if tier >= 5:  # a crystal stopper and two shards floating beside it
        el += [box('metal', (6.75, 13, 6.75), (9.25, 13.75, 9.25)),
               box('gem', (7, 13.75, 7), (9, 16, 9), (45, 'y', (8, 15, 8)))]
        el += pair('spark', (1.5, 10, 7.5), (2.5, 13.5, 8.5), 22.5, (2, 12, 8))
        el += pair('gem', (3, 14, 7.5), (4, 15, 8.5))
    return el


MAX_POTION_PALETTES = [  # liquid, metal, gem
    ('#a5d86a', '#8d8f99', '#f0ffd0'),
    ('#4fcf6e', '#b08d6a', '#d6ffd9'),
    ('#12b48c', '#c9a24a', '#c4fff0'),
    ('#0c8f74', '#e2bd55', '#ffb0dc'),
    ('#ff6fae', '#f1e6c4', '#8dffcf'),
]


def max_potion_model(tier):
    # a wide jar, fuller and wider than the recovery flask, that grows with the tier: more room for spirituality
    top = 7 + min(tier, 5) * 0.5
    el = [box('body', (3.5, 1, 3.5), (12.5, top, 12.5)), box('body', (2.5, 2, 4.5), (13.5, top - 1, 11.5)),
          box('body', (4.5, 2, 2.5), (11.5, top - 1, 13.5)),
          box('glass', (5.5, top, 5.5), (10.5, top + 1, 10.5)), box('glass', (5, top + 1, 5), (11, top + 2, 11))]
    if tier < 5:
        el.append(box('cork', (6, top + 2, 6), (10, top + 3, 10)))
    if tier >= 2:  # a band round the neck
        el.append(box('metal', (5.25, top + 0.25, 5.25), (10.75, top + 0.9, 10.75)))
    if tier >= 3:  # a foot and a gem on the front and back
        el += [box('metal', (3, 0, 3), (13, 1.25, 13)),
               box('gem', (6.75, 3.5, 2), (9.25, 6, 2.5)), box('gem', (6.75, 3.5, 13.5), (9.25, 6, 14))]
    if tier >= 4:  # ring handles
        el += pair('metal', (1, 7, 7.25), (2.5, 7.75, 8.75)) + pair('metal', (1, 4, 7.25), (2.5, 4.75, 8.75))
        el += pair('metal', (0.5, 4, 7.25), (1.25, 7.75, 8.75))
    if tier >= 5:  # a lid with a crystal, and shards rising round it
        el += [box('metal', (4.75, top + 2, 4.75), (11.25, top + 2.75, 11.25)),
               box('gem', (6.75, top + 2.75, 6.75), (9.25, top + 5.5, 9.25), (45, 'y', (8, 14, 8)))]
        el += pair('spark', (2, 11, 7.5), (3, 14, 8.5), 22.5, (2.5, 12.5, 8)) + pair('gem', (3.75, 14.5, 7.5), (4.75, 15.5, 8.5))
    return el


# ---- totems -----------------------------------------------------------------------------------------------------

TOTEM_PALETTES = [  # wood, metal, gem, wing
    ('#8a5c36', '#9a9ca6', '#63e6e0', '#6f4a2c'),
    ('#4b4763', '#d0a84b', '#58b8ff', '#77719a'),
    ('#e8e0cc', '#e7b93f', '#b46bff', '#bfefff'),
]


def totem_texture(tier):
    wood, metal, gem, wing = (rgb(c) for c in TOTEM_PALETTES[min(tier, len(TOTEM_PALETTES)) - 1])
    img = Image.new('RGBA', (64, 64))
    d = ImageDraw.Draw(img)
    paint(img, 'wood', wood, tier, 0.14, True)
    paint(img, 'metal', metal, tier + 10, 0.08)
    paint(img, 'gem', gem, tier + 20, 0.22)
    paint(img, 'wing', wing, tier + 30, 0.10, True)
    paint(img, 'dark', mix(wood, (0, 0, 0), 0.45), tier + 40)
    paint(img, 'spark', mix(gem, (255, 255, 255), 0.5), tier + 50, 0.2)
    # the face tile covers the head box (x 5..11, y 9..14), which sits at u 5..11, v 2..7
    paint(img, 'face', wood, tier + 60, 0.08, True)
    ox, oy = origin('face')
    dark = mix(wood, (0, 0, 0), 0.6) + (255,)
    for x in (6, 9):
        d.rectangle((ox + x - 0, oy + 3, ox + x, oy + 4), fill=gem + (255,))
        d.point((ox + x, oy + 2), fill=dark)
    d.line((ox + 6, oy + 6, ox + 9, oy + 6), fill=dark)
    d.point((ox + 7, oy + 4), fill=dark)
    d.point((ox + 8, oy + 4), fill=dark)
    # carved rings on the body
    ox, oy = origin('wood')
    for row in (9, 12):
        d.line((ox, oy + row, ox + 15, oy + row), fill=mix(wood, (0, 0, 0), 0.4) + (255,))
    return img


def totem_model(tier):
    el = [box('dark', (4, 0, 4), (12, 1.5, 12)), box('wood', (5, 1.5, 5.5), (11, 3, 10.5)),
          box('wood', (6, 3, 6), (10, 9, 10)), box('face', (5, 9, 5.5), (11, 14, 10.5)),
          box('wood', (4.5, 12.5, 5), (11.5, 13.25, 5.5)),  # brow
          box('gem', (7.25, 5.5, 5.5), (8.75, 7.5, 6))]  # the heart
    el += pair('wood', (4.5, 4, 6.5), (6, 8.5, 9.5))  # arms
    if tier == 1:
        el += [box('wood', (7, 14, 7), (9, 15, 9))]
        el += pair('wood', (3, 10, 7), (5, 12, 9))  # ears
    if tier >= 2:  # bands, a crown, wings
        el += [box('metal', (4.75, 1.5, 5.25), (11.25, 2.25, 10.75)), box('metal', (5.75, 8.25, 5.75), (10.25, 9, 10.25)),
               box('metal', (4.75, 14, 5.25), (11.25, 14.75, 10.75)), box('gem', (7.25, 14.75, 7.25), (8.75, 16, 8.75))]
        el += pair('wing', (1.5, 8, 7.5), (5, 10, 8.5), -22.5, (5, 9, 8)) + pair('wing', (2, 6.5, 7.75), (5, 8, 8.25), -22.5, (5, 8, 8))
    if tier >= 3:  # a second pair of feathers, a halo and floating stones
        el += pair('wing', (0, 10.5, 7.5), (5, 12, 8.5), -22.5, (5, 11, 8)) + pair('metal', (4, 14.75, 7.5), (5, 17, 8.5))
        el += [box('metal', (4, 17, 7.5), (12, 18, 8.5)), box('gem', (7, 17.75, 7), (9, 19.5, 9), (45, 'y', (8, 18, 8)))]
        el += pair('spark', (1.5, 3, 7.5), (2.75, 4.75, 8.75)) + pair('spark', (13.5, 14.5, 7.5), (14.5, 16, 8.5))
    return el


# ---- files ------------------------------------------------------------------------------------------------------

def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, separators=(',', ':')) + '\n')


def display(first_scale=0.4):
    hand = {'rotation': [0, 180, 0], 'translation': [0, 3, 1], 'scale': [0.5, 0.5, 0.5]}
    first = {'rotation': [0, 205, 0], 'translation': [1.5, 3.5, 0], 'scale': [first_scale] * 3}
    return {
        'gui': {'rotation': [20, 200, 0], 'translation': [0, -0.25, 0], 'scale': [0.9, 0.9, 0.9]},
        'ground': {'translation': [0, 3, 0], 'scale': [0.4, 0.4, 0.4]},
        'fixed': {'scale': [0.85, 0.85, 0.85]},
        'head': {'translation': [0, 13, 0]},
        'thirdperson_righthand': hand, 'thirdperson_lefthand': hand,
        'firstperson_righthand': first, 'firstperson_lefthand': first,
    }


def model(kind, name, elements, first_scale=0.4):
    return {'gui_light': 'front', 'textures': {'0': f'{NS}:{kind}/{name}', 'particle': f'{NS}:{kind}/{name}'},
            'elements': elements, 'display': display(first_scale)}


def save(kind, name, texture):
    path = ASSETS / f'textures/{kind}/{name}.png'
    path.parent.mkdir(parents=True, exist_ok=True)
    texture.save(path)


def item_definition(name, model_name):
    write(ASSETS / f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': f'{NS}:{model_name}'}})


def potion(tier):
    name = f'spirit_potion_{tier}'
    save('item', name, potion_texture(tier))
    write(ASSETS / f'models/item/{name}.json', model('item', name, potion_model(tier)))
    item_definition(name, f'item/{name}')


def max_potion(tier):
    name = f'max_spirit_potion_{tier}'
    save('item', name, potion_texture(tier, MAX_POTION_PALETTES, 8))
    write(ASSETS / f'models/item/{name}.json', model('item', name, max_potion_model(tier), 0.27))
    item_definition(name, f'item/{name}')


def totem(tier):
    """A block: its item shows the block model."""
    name = f'spirit_totem_{tier}'
    save('block', name, totem_texture(tier))
    write(ASSETS / f'models/block/{name}.json', model('block', name, totem_model(tier)))
    item_definition(name, f'block/{name}')
    write(ASSETS / f'blockstates/{name}.json', {'variants': {
        f'facing={facing}': {'model': f'{NS}:block/{name}', **({'y': y} if y else {})}
        for facing, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})
    write(MAIN / f'resources/data/{NS}/loot_table/blocks/{name}.json', {
        'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{NS}:{name}'}],
                                               'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})


def effect_icon(name, outline, fill, core):
    img = Image.new('RGBA', (18, 18))
    d = ImageDraw.Draw(img)
    d.polygon([(9, 1), (14, 10), (13, 14), (9, 16), (5, 14), (4, 10)], fill=fill, outline=outline)
    d.polygon([(9, 5), (11, 11), (9, 13), (7, 11)], fill=core)
    d.line((14, 3, 14, 7), fill='#ffffff')
    d.line((12, 5, 16, 5), fill='#ffffff')
    d.point((3, 5), fill='#ffffff')
    save('mob_effect', name, img)


if __name__ == '__main__':
    for t in range(1, tiers('POTION_MULTIPLIERS') + 1):
        potion(t)
    for t in range(1, tiers('MAX_POTION_MULTIPLIERS') + 1):
        max_potion(t)
    for t in range(1, tiers('TOTEM_MULTIPLIERS') + 1):
        totem(t)
    effect_icon('spiritual_surge', '#0f3f66', '#2f9fd0', '#8ef0f6')
    effect_icon('spiritual_vessel', '#0b4a30', '#25a866', '#ffc0dd')
    effect_icon('totem_blessing', '#5e3d0c', '#d49a2a', '#ffe9a0')
