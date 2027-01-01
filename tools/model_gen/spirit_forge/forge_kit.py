"""What every Spirit Forge model is built with: gear_kit's Gear, plus colours the game paints on (tint), veins that move, and looks at the result
in the slot, in the hand (first and third person, the game's own transforms) and from all sides. See docs/SPIRIT_FORGE.md, "Models and looks".

A WEAPON stands upright: y up is the way to its tip, (0, 0, 0) is the middle of the fist, its flat sides face +z and -z, its cutting edge is -x
(that side leads in every swing) and its back +x. 1 unit is 1 pixel (1/16 block). It is made of layers, each a ForgeGear of its own:

    body     blade, guard, pommel. Gray metal marked tint=METAL is coloured iron, diamond or netherite by the game
    leather, bone, blaze     the grip, one of the three is shown
    asleep   the vein while it sleeps: dull, tint=VEIN
    awake    the vein while it is awake: shines, moves (frames), tint=VEIN or CORE, and whatever spirit grows out of the weapon

    w = Weapon('spirit_sword')
    blade = w.body.part('blade')
    blade.box((-1.5, 3, -.4), (1.5, 18, .4), STEEL.but(tint=METAL))
    w.paint(); w.save(); w.look('/tmp/folder')

A STATION is one ForgeGear with moving parts: (0, 0, 0) is the middle of the block's floor, front is -z, see Station.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..', 'gear'))
import gear_kit as gk                                                      # noqa: E402
from gear_kit import Gear, Mat, turned, rgb, mix, render, round_view, sheet, speckle, clouds, NS, ASSETS   # noqa: E402,F401

VEIN, CORE, METAL = 0, 1, 2                                                # colours in custom_model_data, in this order
HILTS = ('leather', 'bone', 'blaze')
WEAPONS = ('spirit_dagger', 'spirit_sword', 'spirit_rapier', 'spirit_katana', 'spirit_scythe', 'spirit_spear', 'spirit_shuriken')

# the vein of each Sequence, 9 to 0, and its brighter heart. The same table is in SpiritForgeLook.java: change both
VEINS = {9: '86A8D0', 8: '5FC9B4', 7: '58C95A', 6: '3FA2F0', 5: '5B66F2', 4: 'A04BF0', 3: 'E8388F', 2: 'F0452A', 1: 'FFB020', 0: 'FFF3D0'}
CORES = {9: 'E4EEF6', 8: 'C6FFF0', 7: 'D2FFB8', 6: 'C4ECFF', 5: 'CBD2FF', 4: 'EBCBFF', 3: 'FFC4E2', 2: 'FFD09A', 1: 'FFF2B0', 0: 'FFFFFF'}
# base metals: what the gray of the blade is multiplied by
METALS = {'iron': 'FFFFFF', 'diamond': 'A8EFE8', 'netherite': '77696F'}


def metal_of(sequence):
    return 'iron' if sequence >= 7 else 'diamond' if sequence >= 4 else 'netherite'


def colours(sequence, metal=None):
    """What the game paints tint 0, 1 and 2 with."""
    return [VEINS[sequence], CORES[sequence], METALS[metal or metal_of(sequence)]]


# ---- materials. Gray ones are meant for tint=METAL. Add your own with .but(...)

def _tint(mat, tint):
    return mat.but(tint=tint)


STEEL = _tint(Mat(['3E4248', '5A5F67', '787E87', '979DA6', 'B5BBC3', 'D0D5DB', 'E9EDF1', 'FFFFFF'], 'brushed', rough=.1, edge=.3, shade=.5, tone=.56, along='y'), METAL)
DARK_STEEL = _tint(Mat(['1E2126', '2D3138', '3E434B', '525861', '69707A', '858C96', 'A6ADB6'], 'cast', rough=.12, edge=.32, shade=.5, tone=.45), METAL)
IRON = Mat(['17181B', '232529', '32353A', '44484E', '5A5F66', '767C84', '989EA6'], 'cast', rough=.16, edge=.3, shade=.55, tone=.42)
BRASS = Mat(['3A2710', '5C3F17', '82601F', 'A9822C', 'CBA543', 'E5C96C', 'F8E8A6'], 'brushed', rough=.1, edge=.28, shade=.5, tone=.5)
LEATHER = Mat(['1F120B', '321D11', '4A2B18', '633B21', '7E4E2D', '99653D', 'B58054'], 'leather', rough=.16, edge=.22, shade=.5, tone=.45, along='y')
BONE = Mat(['5E5440', '857857', 'A89B76', 'C6BB97', 'DDD4B4', 'EEE8CF', 'FBF8E8'], 'cast', rough=.12, edge=.22, shade=.55, tone=.58)
BLAZE = Mat(['8A3A06', 'B85A0A', 'DE8412', 'F5AE22', 'FFD043', 'FFE97E', 'FFF9CC'], 'cast', rough=.3, edge=.2, shade=.3, tone=.5, glow=10)
WOOD = Mat(['22150C', '352114', '4B301D', '644229', '7E5636', '986C47', 'B38761'], 'wood', rough=.2, edge=.18, shade=.5, tone=.48)
STONE = Mat(['1D1D21', '2B2B31', '3B3B42', '4E4E56', '64646D', '7E7E87', '9B9BA3'], 'cast', rough=.24, edge=.18, shade=.55, tone=.45)
VEIN_ASLEEP = _tint(Mat(['3A3A3A', '4C4C4C', '616161', '787878', '909090', 'A8A8A8'], 'cast', rough=.25, edge=.1, shade=.4, tone=.5), VEIN)


class Flow(Mat):
    """A vein that is awake: light that runs along y toward the tip, full bright, in 'frames' pictures. 'wave': units from crest to crest,
    'low'/'high': the gray of the trough and the crest (the tint makes it a colour), 'alpha_low': how clear the trough is (255 solid)."""

    def __init__(self, tint=VEIN, wave=9.0, low=.52, high=1.0, frames=16, alpha_low=255, alpha_high=255, noise=.22, seed=5, glow=15, turns=1):
        super().__init__(['808080'], 'none', glow=glow, seed=seed)
        self.tint, self.wave, self.low, self.high, self.frames = tint, wave, low, high, frames
        self.alpha_low, self.alpha_high, self.noise, self.turns = alpha_low, alpha_high, noise, turns

    def paint(self, c, frame=0):
        p = c.world
        t = (p[..., 1] / self.wave - self.turns * frame / self.frames) * 2 * math.pi
        n = (clouds(p * np.array([1, .6, 1]), 1.1, self.seed) - .5) * 2
        k = .5 + .5 * np.sin(t + n * 1.3)
        k = np.clip(k ** 1.6 + n * self.noise, 0, 1)
        g = (self.low + (self.high - self.low) * k) * 255
        out = np.empty((c.h, c.w, 4), np.uint8)
        out[..., :3] = np.clip(g, 0, 255)[..., None]
        out[..., 3] = np.clip(self.alpha_low + (self.alpha_high - self.alpha_low) * k, 0, 255)
        return out


class ForgeGear(Gear):
    """A Gear whose materials may have a tint (see above), and whose Flow materials are painted in frames."""

    def __init__(self, name, density=2, seed=None):
        super().__init__(name, density, seed)
        self.frames = []

    def paint(self, rays=40, reach=3.0, size=None):
        self._alone = any(getattr(m, 'frames', 1) > 1 for b in self.boxes() for m in b.mats.values())
        super().paint(rays, reach, size)
        self.frames = [self.image]
        count = max([getattr(c.mat, 'frames', 1) for c in self.shown] or [1])
        for n in range(1, count):
            px = np.array(self.image)
            for c in self.shown:
                if getattr(c.mat, 'frames', 1) > 1:
                    x, y, w, h = c.box.spots[c.face]
                    c.px = c.mat.paint(c, n * c.mat.frames / count)
                    for fn in c.box.drawn.get(c.face, ()):
                        fn(c)
                    px[y:y + h, x:x + w] = c.px
            self.frames.append(Image.fromarray(px))
        return self

    def _pack(self, shown, size):
        if not self._alone:
            return super()._pack(shown, size)
        kept = [c.px for c in shown]                       # faces alike in the first picture may differ in the next: none share a spot
        for i, c in enumerate(shown):
            c.px = kept[i].copy()
            c.px[0, 0] = (i & 255, i >> 8 & 255, 7, 255)
        super()._pack(shown, size)
        px = np.array(self.image)
        for c, was in zip(shown, kept):
            x, y, w, h = c.box.spots[c.face]
            c.px = px[y:y + h, x:x + w] = was
        self.image = Image.fromarray(px)

    def tinted(self, frame=0, tints=None):
        """The texture as the game shows it, each face in its tint's colour."""
        px = np.array(self.frames[frame % len(self.frames)]).astype(float)
        out, done = px.copy(), set()
        for b in self.boxes():
            for f, mat in b.mats.items():
                t = getattr(mat, 'tint', None)
                if t is None or not tints or b.spots[f] in done:
                    continue
                done.add(b.spots[f])
                x, y, w, h = b.spots[f]
                out[y:y + h, x:x + w, :3] = px[y:y + h, x:x + w, :3] * np.array(rgb(tints[t])[:3]) / 255
        return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8))

    # ---- files

    def write_texture(self, path, frametime=2):
        """textures/<path>.png, its pictures one under the other with an .mcmeta when it moves."""
        full = os.path.join(ASSETS, 'textures', path + '.png')
        os.makedirs(os.path.dirname(full), exist_ok=True)
        w, h = self.image.size
        strip = Image.new('RGBA', (w, h * len(self.frames)))
        for i, f in enumerate(self.frames):
            strip.paste(f, (0, h * i))
        strip.save(full, optimize=True)
        meta = full + '.mcmeta'
        if len(self.frames) > 1:
            write_json(meta, {'animation': {'width': w, 'height': h, 'frametime': frametime, 'interpolate': True}})
        elif os.path.exists(meta):
            os.remove(meta)

    def elements(self, offset, scale=1.0, item_only=True):
        """The boxes as the game's model files have them, tints and light included."""
        w, h = self.image.size
        out = []
        for b in self.boxes(item_only=item_only):
            faces, glow = {}, 0
            for f, mat in b.mats.items():
                x, y, fw, fh = b.spots[f]
                faces[f] = {'uv': [round(v, 4) for v in (x * 16 / w, y * 16 / h, (x + fw) * 16 / w, (y + fh) * 16 / h)], 'texture': '#0'}
                if getattr(mat, 'tint', None) is not None:
                    faces[f]['tintindex'] = mat.tint
                glow = max(glow, mat.glow)
            if not faces:
                continue
            put = lambda p: [round(float(v * scale + o), 4) for v, o in zip(p, offset)]
            e = {'from': put(b.frm), 'to': put(b.to), 'faces': faces}
            if b.turn:
                e['rotation'] = {'x': round(b.turn[0], 4), 'y': round(b.turn[1], 4), 'z': round(b.turn[2], 4), 'origin': put(b.about)}
            if glow:
                e['light_emission'] = glow
            for k in ('from', 'to'):
                if min(e[k]) < -16 or max(e[k]) > 32:
                    raise ValueError(f'{self.name}: a box leaves -16..32: {e["from"]} {e["to"]}')
            out.append(e)
        return out

    def write_mesh(self, id):
        """gear/spirit_forge/<id>.mesh.json and its still texture, for client/gear/GearMesh. Parts with tinted faces get "lit_tint" and "glow_tint": the
        tint of each face, -1 for none, in the order of "lit" and "glow"."""
        path = f'textures/gear/spirit_forge/{id}.png'
        full = os.path.join(ASSETS, path)
        os.makedirs(os.path.dirname(full), exist_ok=True)
        self.image.save(full, optimize=True)
        count = self.save_mesh(folder='gear/spirit_forge', id=id, extra={'texture': f'{NS}:{path}'})
        mesh = os.path.join(ASSETS, 'gear', 'spirit_forge', f'{id}.mesh.json')
        with open(mesh) as f:
            data = json.load(f)
        for out in data['parts']:
            mats = [m for b in self.parts[out['name']].boxes for m in b.mats.values()]      # the order save_mesh writes them in
            tints = {k: [-1 if getattr(m, 'tint', None) is None else m.tint for m in mats if bool(m.glow) == (k == 'glow')] for k in ('lit', 'glow')}
            if any(t >= 0 for k in tints.values() for t in k):
                out.update({k + '_tint': v for k, v in tints.items()})
        write_json(mesh, data)
        return count


def write_json(path, data):
    path = path if os.path.isabs(path) else os.path.join(ASSETS, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(data, f, separators=(',', ':'))
        f.write('\n')


# ---- weapons

# how the game holds a flat handheld item (item/handheld): every swing of the mod is made for that, so a weapon is held exactly so
HAND = {'thirdperson': ((0, -90, 55), (0, 4, .5), .85), 'firstperson': ((0, -90, 25), (1.13, 3.2, 1.13), .68)}
FIST = -4.5                                                                # where that flat picture is gripped, from its middle


class Weapon:
    """hold: grips it this much higher up (units). hand_scale: larger or smaller in the hand."""

    def __init__(self, id, density=2, hold=0.0, hand_scale=1.0):
        self.id, self.hold, self.hand_scale = id, hold, hand_scale
        short = id.replace('spirit_', '')
        self.body = ForgeGear(id, density)
        self.hilts = {h: ForgeGear(f'{id}_{h}', density) for h in HILTS}
        self.asleep, self.awake = ForgeGear(f'{id}_asleep', density), ForgeGear(f'{id}_awake', density)
        self.short = short

    def layers(self):
        return {'body': self.body, **self.hilts, 'asleep': self.asleep, 'awake': self.awake}

    def paint(self, **more):
        for g in self.layers().values():
            g.paint(**more)
        return self

    def reach(self):
        p = np.concatenate([b.corners(f) for g in self.layers().values() for b in g.boxes() for f in b.mats] or [np.zeros((1, 3))])
        return p.min(0), p.max(0)

    def fit(self):
        """(scale, offset) that bring every corner into the -16..32 a model file may use."""
        boxes = [b for g in self.layers().values() for b in g.boxes()]
        low = np.minimum.reduce([b.frm for b in boxes])
        high = np.maximum.reduce([b.to for b in boxes])
        s = min(1.0, 47.5 / float(max(high - low)))
        return s, [round(float(8 - (a + b) / 2 * s), 3) for a, b in zip(low, high)]

    def display(self):
        s, off = self.fit()
        out = {}
        from_middle = np.array(off) - 8                                    # where the fist is, from the model's middle
        for who, (turn, move, size) in HAND.items():
            size *= self.hand_scale
            R0 = _xyz(*turn)
            R = R0 @ _xyz(0, 0, -45)
            fist = np.array(move) + R0 @ np.array([FIST, FIST, 0]) * HAND[who][2]
            k = size / s
            t = fist - R @ (from_middle + np.array([0, self.hold * s, 0])) * k
            out[f'{who}_righthand'] = {'rotation': [turn[0], turn[1], turn[2] - 45], 'translation': [round(float(v), 3) for v in t], 'scale': [round(k, 4)] * 3}
        low, high = self.reach()
        long = float(max(high - low))
        mid = ((low + high) / 2) * s + from_middle
        for who, turn, want, up in (('ground', (0, 0, -45), 15, 3), ('fixed', (0, 180, -45), 21, 0), ('gui', (0, 0, -45), 20, 0), ('head', (0, 0, -45), 24, 12)):
            k = want / long / s
            t = -(_xyz(*turn) @ mid) * k + np.array([0, up, 0])
            out[who] = {'rotation': list(turn), 'translation': [round(float(v), 3) for v in t], 'scale': [round(k, 4)] * 3}
        return out

    def save(self):
        """Every model and texture, the meshes, and items/<id>.json that puts the layers together."""
        s, off = self.fit()
        show = self.display()
        for who in HAND:                                                   # the game turns a left hand's entry about: so its edge leads too
            r = show[f'{who}_righthand']
            x, y, z = r['rotation']
            show[f'{who}_lefthand'] = {**r, 'rotation': [x, -y, -z]}
        for name, g in self.layers().items():
            g.write_texture(f'item/spirit_forge/{self.id}_{name}')
            ref = f'{NS}:item/spirit_forge/{self.id}_{name}'
            write_json(f'models/item/spirit_forge/{self.id}_{name}.json',
                       {'credit': 'Circle Of Inevitability, made by tools/model_gen/spirit_forge', 'texture_size': list(g.image.size), 'gui_light': 'front',
                        'textures': {'0': ref, 'particle': ref}, 'display': show, 'elements': g.elements(off, s)})
            g.write_mesh(f'{self.id}_{name}')
        write_item(self.id)
        return self

    # ---- looks

    def shown(self, sequence=6, awake=True, hilt='leather', metal=None, frame=0):
        """[(quads, picture)] as the game would put it together."""
        tints = colours(sequence, metal)
        return [(g.quads(), g.tinted(frame, tints)) for g in (self.body, self.hilts[hilt], self.awake if awake else self.asleep) if g.boxes()]

    def round(self, yaw, pitch, size=(480, 640), zoom=1.0, **how):
        return view(self.shown(**how), yaw, pitch, size, zoom)

    def third(self, yaw=35, pitch=12, size=(480, 560), **how):
        """Held by a player, as others see them."""
        items = [(moved(q, *self._third()), im) for q, im in self.shown(**how)]
        return view(items + [(PLAYER(), _skin())], yaw, pitch, size, 1.0)

    def first(self, size=(854, 480), **how):
        """In your own view, at rest."""
        R, t = place(self.display()['firstperson_righthand'], *self._model())
        move = np.array([.56, -.52, -.72]) * 16
        items = [(moved(q, R, t + move), im) for q, im in self.shown(**how)]
        return render(items, (0, 0, 0), (0, 0, -1), size, fov=70, back=(118, 150, 120))

    def _model(self):
        return self.fit()

    def _third(self):
        R, t = place(self.display()['thirdperson_righthand'], *self._model())
        # ItemInHandLayer: on the arm, turned -90 about x and 180 about y, then (1/16, 1/8, -10/16); the arm is raised 18 degrees
        L = _xyz(-90, 0, 0) @ _xyz(0, 180, 0)
        t = L @ (t + np.array([1, 2, -10]))
        R = L @ R
        A = _xyz(-18, 0, 0)
        R, t = A @ R, A @ t + np.array([-5, 2, 0])
        flip = np.diag([-1.0, -1.0, 1.0])                                  # the body's space is y down and turned about
        return flip @ R, flip @ t + np.array([0, 24, 0])

    def look(self, folder, sequence=6):
        """A sheet of everything worth seeing: all round, asleep and awake, hilts, tiers, in both hands' views, and in a slot."""
        os.makedirs(folder, exist_ok=True)
        rows = [self.round(y, p, (360, 560), sequence=sequence, awake=True) for y, p in ((0, 8), (35, 15), (90, 5), (215, 20))]
        rows += [self.round(20, 10, (360, 560), sequence=q, awake=a, hilt=h) for q, a, h in ((9, False, 'leather'), (5, True, 'bone'), (3, True, 'blaze'), (0, True, 'leather'))]
        sheet(rows, 4).save(os.path.join(folder, f'{self.id}_round.png'))
        hands = [self.third(y, 10, (430, 480), sequence=sequence) for y in (-40, 35, 90)]
        sheet(hands, 3).save(os.path.join(folder, f'{self.id}_third.png'))
        sheet([self.first(sequence=sequence), self.first(sequence=8, awake=False)], 2).save(os.path.join(folder, f'{self.id}_first.png'))
        return folder


def write_item(id):
    """items/<id>.json: in a slot the drawn icon, elsewhere body + grip + vein. custom_model_data (SpiritForgeLook): flag 0 awake, string 0 the hilt,
    colours 0 vein, 1 its heart, 2 the metal."""
    tint = [{'type': 'minecraft:custom_model_data', 'index': i, 'default': int(c, 16)} for i, c in enumerate(colours(9))]
    part = lambda n: {'type': 'minecraft:model', 'model': f'{NS}:item/spirit_forge/{id}_{n}', 'tints': tint}
    awake = lambda yes, no: {'type': 'minecraft:condition', 'property': 'minecraft:custom_model_data', 'index': 0, 'on_true': yes, 'on_false': no}
    hilt = lambda f: {'type': 'minecraft:select', 'property': 'minecraft:custom_model_data', 'index': 0,
                      'cases': [{'when': h, 'model': f(h)} for h in HILTS[1:]], 'fallback': f(HILTS[0])}
    solid = {'type': 'minecraft:composite', 'models': [part('body'), hilt(part), awake(part('awake'), part('asleep'))]}
    icon = lambda n: part(n + '_icon')
    flat = {'type': 'minecraft:composite', 'models': [hilt(lambda h: icon(h)), awake(icon('awake'), icon('asleep'))]}
    write_json(f'items/{id}.json', {'model': {'type': 'minecraft:select', 'property': 'minecraft:display_context',
                                              'cases': [{'when': ['gui'], 'model': flat}], 'fallback': solid}})


def _xyz(x, y, z):
    """A display's turn: z first, then y, then x (the other way round than a model element's)."""
    return turned(x, 0, 0) @ turned(0, y, 0) @ turned(0, 0, z)


def place(display, scale, offset):
    """(turn, move) from the weapon's own units to the hand's pixels, through its model file."""
    R = _xyz(*display['rotation']) * display['scale'][0]
    return R * scale, R @ (np.array(offset) - 8) + np.array(display['translation'])


def moved(quads, R, t):
    """Quads somewhere else (R may scale)."""
    k = abs(np.linalg.det(R)) ** (1 / 3)
    return [(c @ R.T + t, spot, R @ n / k, glow) for c, spot, n, glow in quads]


def view(items, yaw, pitch, size=(480, 560), zoom=1.0, back=(52, 57, 66)):
    """Several (quads, picture) seen from yaw and pitch, fitted into the picture. yaw 0 looks at the front (-z side)."""
    pts = np.concatenate([q[0] for quads, _ in items for q in quads])
    a, b = math.radians(yaw), math.radians(pitch)
    f = -np.array([math.sin(a) * math.cos(b), math.sin(b), -math.cos(a) * math.cos(b)])
    r = np.cross(f, (0, 1, 0))
    r /= np.linalg.norm(r)
    u = np.cross(r, f)
    x, y = pts @ r, pts @ u
    mid = r * (x.min() + x.max()) / 2 + u * (y.min() + y.max()) / 2 + f * float((pts @ f).mean())
    high = max(np.ptp(y), np.ptp(x) * size[1] / size[0]) * 1.08 / zoom
    return render(items, mid - f * 100, mid, size, ortho=high, back=back)


_player = None


def _figure():
    global _player
    if _player is None:
        g = Gear('player', 1)
        skin, shirt, legs = (Mat([c], 'none') for c in ('C69C7B', '4F7A8C', '3B4262'))
        p = g.part('all')
        p.box((-4, 24, -4), (4, 32, 4), skin)
        p.box((-4, 12, -2), (4, 24, 2), shirt)
        p.box((-4, 0, -2), (0, 12, 2), legs)
        p.box((0, 0, -2), (4, 12, 2), legs.but(ramp=['343A57']))
        p.box((-8, 12, -2), (-4, 24, 2), skin.but(ramp=['B98F6F']))
        p.box((4, 12, -2), (8, 24, 2), skin, turn=(18, 0, 0), about=(5, 22, 0))
        g.paint(rays=8)
        _player = g
    return _player


def PLAYER():
    return _figure().quads()


def _skin():
    return _figure().image


# ---- stations

class Station(ForgeGear):
    """A block with moving parts. Parts named 'base' and those with still=True are its block model (always there); the others are drawn by
    client/spirit_forge/station/ForgeStationParts, which moves them. (0, 0, 0): the middle of its floor, front -z, 16 units a block."""

    def __init__(self, id, density=2):
        super().__init__(id, density)
        self.still = set()

    def part(self, name, pivot=(0, 0, 0), parent=None, item=True, still=False):
        p = super().part(name, pivot, parent, item)
        if still or name == 'base':
            self.still.add(name)
        return p

    def save(self, particle_face=None):
        for g, where in ((self, f'block/spirit_forge/{self.name}'),):
            g.write_texture(where)
        ref = f'{NS}:block/spirit_forge/{self.name}'
        kept = self.parts
        head = {'credit': 'Circle Of Inevitability, made by tools/model_gen/spirit_forge', 'texture_size': list(self.image.size),
                'textures': {'0': ref, 'particle': ref}, 'parent': 'minecraft:block/block'}
        self.parts = {n: p for n, p in kept.items() if n in self.still}
        write_json(f'models/block/spirit_forge/{self.name}.json', {**head, 'elements': self.elements((8, 0, 8), item_only=False)})
        self.parts = {n: p for n, p in kept.items() if n not in self.still}
        self.write_mesh(self.name)
        self.parts = kept
        write_json(f'models/item/spirit_forge/{self.name}.json', {**head, 'elements': self.elements((8, 0, 8))})
        write_json(f'items/{self.name}.json', {'model': {'type': 'minecraft:model', 'model': f'{NS}:item/spirit_forge/{self.name}'}})
        write_json(f'blockstates/{self.name}.json', {'variants': {f'facing={d}': {'model': ref, **({'y': y} if y else {})}
                                                                  for d, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})
        return self


def slot(image, k=6, back=(139, 139, 139)):
    """An icon as a slot shows it: its size in the slot and k times as large."""
    out = Image.new('RGB', (image.width * k + 8 + image.width, image.height * k), back)
    out.paste(image.resize((image.width * k, image.height * k), Image.NEAREST), (0, 0), image.resize((image.width * k, image.height * k), Image.NEAREST))
    out.paste(image, (image.width * k + 4, 4), image)
    return out
