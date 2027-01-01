"""The picture side of swing_stage.py: a small z-buffered painter, the boxy player, the weapons and the trails, all placed as the game places them.

World: the player stands at 0, 0, 0 and looks to +z (yaw 0), so their right is -x. Matrices are 4x4, points are columns.
What is copied from vanilla is marked VANILLA; what mirrors the mod's own code says which class.
"""
import json
import math
import os

import numpy as np
from PIL import Image

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/assets/circle_of_inevitability/')


# ---------- matrices

def move(x, y, z):
    m = np.eye(4)
    m[:3, 3] = x, y, z
    return m


def size(x, y=None, z=None):
    return np.diag([x, x if y is None else y, x if z is None else z, 1.])


def turn(axis, degrees):
    """Axis.XP / YP / ZP.rotationDegrees: counter-clockwise when you look at the origin from the + end of the axis."""
    a = math.radians(degrees)
    c, s = math.cos(a), math.sin(a)
    m = np.eye(4)
    i, j = {'x': (1, 2), 'y': (2, 0), 'z': (0, 1)}[axis]
    m[i, i] = m[j, j] = c
    m[i, j], m[j, i] = -s, s
    return m


def at(m, *p):
    return (m @ np.array([*p, 1.]))[:3]


# ---------- the painter

class Picture:
    def __init__(self, width, height, eye, target, fov, up=(0, 1, 0), smooth=2, sky=(.55, .63, .74)):
        self.w, self.h, self.smooth = width * smooth, height * smooth, smooth
        self.eye = np.array(eye, float)
        f = np.array(target, float) - self.eye
        self.f = f / np.linalg.norm(f)
        r = np.cross(self.f, np.array(up, float))
        self.r = r / np.linalg.norm(r)
        self.u = np.cross(self.r, self.f)
        self.focal = self.h / 2 / math.tan(math.radians(fov / 2))
        self.color = np.empty((self.h, self.w, 3))
        self.color[:] = sky
        self.depth = np.full((self.h, self.w), np.inf)
        ys, xs = np.mgrid[0:self.h, 0:self.w]
        self.rays = self.f + ((xs + .5 - self.w / 2) / self.focal)[..., None] * self.r - ((ys + .5 - self.h / 2) / self.focal)[..., None] * self.u

    def ground(self):
        with np.errstate(all='ignore'):
            t = -self.eye[1] / self.rays[..., 1]
        ok = (t > 0) & (t < 60)
        hit = self.eye + self.rays * np.where(ok, t, 0)[..., None]
        check = (np.floor(hit[..., 0]) + np.floor(hit[..., 2])) % 2
        self.color[ok] = (np.array([.36, .43, .33]) + check[..., None] * .035)[ok]
        self.depth[ok] = t[ok]

    def near(self, p):
        """World -> right, up, depth before the eye."""
        d = p - self.eye
        return np.array([d @ self.r, d @ self.u, d @ self.f])

    def clear_depth(self):
        self.depth[:] = np.inf

    def polygon(self, points, tint, attributes=None, texture=None, add=False, solid=True, tints=None):
        """points: world corners in order. tint: rgb(a). attributes: u, v of each corner. tints: rgba of each corner instead of tint."""
        corners = [(self.near(np.asarray(p, float)), np.concatenate([attributes[i] if attributes is not None else (0, 0), tints[i] if tints is not None else (1, 1, 1, 1)]))
                   for i, p in enumerate(points)]
        cut = []                                                                                    # what is behind the near plane goes
        for (p, a), (q, b) in zip(corners, corners[1:] + corners[:1]):
            if p[2] >= .05:
                cut.append((p, a))
            if (p[2] >= .05) != (q[2] >= .05):
                k = (.05 - p[2]) / (q[2] - p[2])
                cut.append((p + (q - p) * k, a + (b - a) * k))
        if len(cut) < 3:
            return
        xy = np.array([(self.w / 2 + p[0] / p[2] * self.focal, self.h / 2 - p[1] / p[2] * self.focal) for p, _ in cut])
        iz = np.array([1 / p[2] for p, _ in cut])
        extra = np.array([a for _, a in cut])
        tint = np.array([*tint, 1.] if len(tint) == 3 else tint, float)
        for i in range(1, len(cut) - 1):
            self._triangle(xy[[0, i, i + 1]], iz[[0, i, i + 1]], extra[[0, i, i + 1]], tint, texture, add, solid)

    def _triangle(self, xy, iz, extra, tint, texture, add, solid):
        x0, y0 = np.floor(xy.min(0)).astype(int)
        x1, y1 = np.ceil(xy.max(0)).astype(int) + 1
        x0, y0, x1, y1 = max(x0, 0), max(y0, 0), min(x1, self.w), min(y1, self.h)
        if x0 >= x1 or y0 >= y1:
            return
        (ax, ay), (bx, by), (cx, cy) = xy
        det = (bx - ax) * (cy - ay) - (cx - ax) * (by - ay)
        if abs(det) < 1e-9:
            return
        px, py = np.arange(x0, x1)[None, :] + .5, np.arange(y0, y1)[:, None] + .5
        k1 = ((px - ax) * (cy - ay) - (cx - ax) * (py - ay)) / det
        k2 = ((bx - ax) * (py - ay) - (px - ax) * (by - ay)) / det
        k0 = 1 - k1 - k2
        inverse = k0 * iz[0] + k1 * iz[1] + k2 * iz[2]
        with np.errstate(all='ignore'):
            far = 1 / inverse
        box = self.depth[y0:y1, x0:x1]
        ok = (k0 >= 0) & (k1 >= 0) & (k2 >= 0) & (far < box)
        if not ok.any():
            return
        k = np.stack([k0[ok] * iz[0], k1[ok] * iz[1], k2[ok] * iz[2]], -1) * far[ok][:, None]
        a = k @ extra
        color = a[:, 2:] * tint
        if texture is not None:
            th, tw = texture.shape[:2]
            color = color * texture[np.clip((a[:, 1] * th).astype(int), 0, th - 1), np.clip((a[:, 0] * tw).astype(int), 0, tw - 1)]
        alpha = np.clip(color[:, 3:], 0, 1)
        if not solid:
            alpha = np.where(alpha < .1, 0, alpha)                                                  # VANILLA core/particle.fsh throws these away
        part = self.color[y0:y1, x0:x1]
        part[ok] = part[ok] + color[:, :3] * alpha if add else part[ok] * (1 - alpha) + color[:, :3] * alpha
        if solid:
            keep = np.zeros_like(ok)
            keep[ok] = alpha[:, 0] > .4
            box[keep] = far[keep]

    def box(self, m, low, high, tint, shade=True):
        """A box of a model, turned by m."""
        x0, y0, z0 = low
        x1, y1, z1 = high
        p = [at(m, x, y, z) for x in (x0, x1) for y in (y0, y1) for z in (z0, z1)]
        middle = sum(p) / 8
        for face in ((0, 1, 3, 2), (4, 5, 7, 6), (0, 1, 5, 4), (2, 3, 7, 6), (0, 2, 6, 4), (1, 3, 7, 5)):
            corners = [p[i] for i in face]
            self.face(corners, middle, tint, shade)

    def face(self, corners, middle, tint, shade=True, attributes=None, texture=None):
        n = np.cross(corners[1] - corners[0], corners[2] - corners[0])
        long = np.linalg.norm(n)
        if long < 1e-12:
            return
        n /= long
        if n @ (corners[0] - middle) < 0:
            n = -n
        if n @ (self.eye - corners[0]) <= 0:
            return
        k = self.light(n) if shade else 1
        self.polygon(corners, [c * k for c in tint], attributes, texture)

    def light(self, n):
        sun, moon = self.r * .25 + self.u * .9 - self.f * .55, -self.r * .6 + self.u * .1 - self.f * .7
        return min(1.05, .42 + .5 * max(0, n @ sun / np.linalg.norm(sun)) + .28 * max(0, n @ moon / np.linalg.norm(moon)))

    def image(self):
        im = Image.fromarray((np.clip(self.color, 0, 1) * 255).astype('uint8'))
        return im.resize((self.w // self.smooth, self.h // self.smooth), Image.BOX)


# ---------- the weapons, in their own space: +y to the tip, 0, 0, 0 in the middle of the fist, flat sides +-z, CUTTING EDGE -x, 1 = 1 pixel

STEEL, EDGE, BACK, GOLD, GRIP, WOOD = (.66, .71, .78), (.97, 1., 1.), (.40, .44, .52), (.78, .62, .30), (.34, .24, .18), (.36, .27, .22)


def _blade(y0, y1, x0, x1, thick=.45, lean=0.):
    """A length of blade with a bright edge (-x) and a dark back (+x)."""
    return [((x0, y0, -thick * .5), (x0 + .7, y1, thick * .5), EDGE), ((x0 + .7, y0, -thick), (x1 - .5, y1, thick), STEEL), ((x1 - .5, y0, -thick), (x1, y1, thick), BACK)]


def _scythe():
    parts = [((-.7, -16, -.7), (.7, 22, .7), WOOD), ((-1.1, 18, -1.1), (1.1, 22.6, 1.1), GOLD), ((-.9, -16.8, -.9), (.9, -15, .9), GOLD)]
    for i in range(9):                                                                              # the blade bends down from the head of the shaft
        x0, x1 = -1 - i * 1.9, -1 - (i + 1) * 1.9
        top, deep = 22 - .11 * i * i * .8, 4.2 * (1 - i / 9.6)
        parts += [((x1, top - deep, -.4), (x0, top - .7, .4), STEEL), ((x1, top - deep - .6, -.2), (x0, top - deep, .2), EDGE), ((x1, top - .7, -.5), (x0, top, .5), BACK)]
    return parts


STAND_INS = {
    'dagger': _blade(2, 10.5, -1.2, 1.2) + _blade(10.5, 12, -.8, .7) + [((-2.5, 1.2, -.7), (2.5, 2, .7), GOLD), ((-.6, -3, -.6), (.6, 1.2, .6), GRIP), ((-.9, -4, -.9), (.9, -3, .9), GOLD)],
    'sword': _blade(3.5, 19, -1.5, 1.5) + _blade(19, 21, -.9, .9) + [((-3.6, 2.6, -.8), (3.6, 3.6, .8), GOLD), ((-.65, -5, -.65), (.65, 2.6, .65), GRIP), ((-1.1, -6.4, -1.1), (1.1, -5, 1.1), GOLD)],
    'rapier': _blade(3, 25, -.55, .55, .3) + [((-2, 1.8, -2), (2, 2.6, 2), GOLD), ((-3.2, 1.3, -.4), (3.2, 1.9, .4), GOLD), ((-.55, -4, -.55), (.55, 1.8, .55), GRIP), ((-.9, -5.2, -.9), (.9, -4, .9), GOLD)],
    'katana': _blade(2.8, 10, -1.1, 1) + _blade(10, 17, -.8, 1.3) + _blade(17, 23, -.3, 1.7) + _blade(23, 25, .5, 2) + [((-1.9, 2, -1.9), (1.9, 2.8, 1.9), GOLD), ((-.7, -8, -.6), (.7, 2, .6), GRIP)],
    'scythe': _scythe(),
    'spear': _blade(23, 28, -1.6, 1.6) + _blade(28, 30.5, -.8, .8) + [((-.65, -18, -.65), (.65, 23, .65), WOOD), ((-1.1, 21, -1.1), (1.1, 23.4, 1.1), GOLD), ((-.9, -19, -.9), (.9, -17, .9), GOLD)],
}
STAND_INS['vanilla sword'] = STAND_INS['sword']
TIP = {'dagger': 12, 'sword': 21, 'rapier': 25, 'katana': 25, 'scythe': 22, 'spear': 30.5, 'vanilla sword': 18.5}
# VANILLA item/handheld.json, for a model that stands upright instead of lying across its picture; the fist holds a sword 7.16 px below its middle
MIDDLE = 7.16
HANDHELD = {'thirdperson_righthand': ((0, 4, .5), 10, .85), 'firstperson_righthand': ((1.13, 3.2, 1.13), -20, .68)}


class Weapon:
    """Draws itself: the model in the mod's assets if there is one (models/item/spirit_<name>.json or what items/ names), else the stand-in."""

    def __init__(self, name, stand_in=False):
        self.name, self.quads, self.display = name, None, None
        path = None if stand_in else _model_path(name)
        layers = [] if stand_in else _layers(name)
        if layers:                                                                                  # body, hilt and vein lie over each other (items/spirit_<name>.json)
            self.quads = []
            for layer in layers:
                quads, self.display = _load(layer, TINTS)
                self.quads += quads
            high = max(c[1] for q in self.quads for c in q[0])
            top = [c for q in self.quads for c in q[0] if c[1] > high - .05]
            self.tip_at = tuple(sum(c[i] for c in top) / len(top) for i in range(3))
        elif path:
            self.quads, self.display = _load(path)
        self.real = self.quads is not None

    def place(self, which, left=False):
        """The item's own display transform, down to the weapon's own space (pixels, 0 = the fist). VANILLA ItemTransform.apply."""
        side = -1 if left else 1                                                                    # (mirrored for the left hand)
        if self.real:
            d = self.display.get(which, {})
            (x, y, z), r, s = d.get('translation', (0, 0, 0)), d.get('rotation', (0, 0, 0)), d.get('scale', (1, 1, 1))
            return move(side * x / 16, y / 16, z / 16) @ turn('x', r[0]) @ turn('y', side * r[1]) @ turn('z', side * r[2]) @ size(*s) @ move(-.5, -.5, -.5) @ size(1 / 16)
        (x, y, z), lean, s = HANDHELD[which]
        return move(side * x / 16, y / 16, z / 16) @ turn('y', -90 * side) @ turn('z', lean * side) @ size(s / 16) @ move(0, -MIDDLE, 0)

    def rest_offset(self):
        """How far from the fist the real model is held in first person at rest, in pixels (FirstPersonSwing.restOffset)."""
        if not self.real or self.name not in STAND_INS:
            return 0, 0, 0
        fist, held = 'thirdperson_righthand', 'firstperson_righthand'
        plain = Weapon(self.name, True)
        grip = np.linalg.inv(self.place(fist)) @ np.array([*at(plain.place(fist), 0, 0, 0), 1])
        return tuple((at(self.place(held), *grip[:3]) - at(plain.place(held), 0, 0, 0)) * 16)

    def draw(self, picture, m, lit=True):
        if self.real:
            for corners, uv, texture, tint in self.quads:
                p = [at(m, *c) for c in corners]
                n = np.cross(p[1] - p[0], p[2] - p[0])
                picture.polygon(p, [c * picture.light(_toward(n, picture.eye - p[0])) for c in tint], uv, texture)
        else:
            for low, high, tint in STAND_INS[self.name]:
                picture.box(m, low, high, tint)

    def tip(self, m):
        return at(m, *(getattr(self, 'tip_at', None) or (0, TIP[self.name], 0)))


def _toward(n, way):
    n = n / max(1e-12, np.linalg.norm(n))
    return n if n @ way >= 0 else -n


def _read(kind, name):
    space, path = name.split(':') if ':' in name else ('minecraft', name)
    if space == 'minecraft':
        return None
    path = os.path.join(ASSETS, 'models', path + '.json') if kind == 'model' else os.path.join(ASSETS, kind, path)
    return path if os.path.exists(path) else None


def _model_path(name):
    for path in (f'models/item/spirit_{name}.json', f'models/item/spirit_forge/{name}.json', f'models/item/spirit_forge/spirit_{name}.json', f'models/item/spirit_{name}_asleep.json'):
        if os.path.exists(os.path.join(ASSETS, path)):
            return os.path.join(ASSETS, path)
    return None


# the colours of an awake Sequence 5 weapon of diamond (item/spirit_forge/SpiritForgeLook): vein, its heart, the metal
TINTS = ((.36, .40, .95), (.86, .88, 1.), (.72, .84, .86))


def _layers(name):
    """The model files a forged weapon is drawn with, one over the other: awake, with a leather hilt."""
    paths = [os.path.join(ASSETS, f'models/item/spirit_forge/spirit_{name}_{layer}.json') for layer in ('body', 'leather', 'awake')]
    return paths if all(os.path.exists(p) for p in paths) else []


def _load(path, tints=()):
    """A block/item model file with its parents -> quads (corners, uv, texture, tint) in pixels, and its display transforms."""
    elements, textures, display = None, {}, {}
    while path:
        with open(path) as f:
            model = json.load(f)
        elements = elements or model.get('elements')
        textures = {**model.get('textures', {}), **textures}
        display = {**model.get('display', {}), **display}
        path = _read('model', model['parent']) if 'parent' in model else None
    if not elements:
        return None, None
    pictures, quads = {}, []

    def picture(ref):
        while ref.startswith('#'):
            ref = textures.get(ref[1:], '')
        ref = ref if isinstance(ref, str) else ref.get('sprite', '')
        if ref not in pictures:
            path = _read('textures', ref + '.png') if ref else None
            pictures[ref] = np.asarray(Image.open(path).convert('RGBA')).astype(float) / 255 if path else np.ones((1, 1, 4))
            if pictures[ref].shape[0] > pictures[ref].shape[1]:
                pictures[ref] = pictures[ref][:pictures[ref].shape[1]]
        return pictures[ref]

    for e in elements:
        (x0, y0, z0), (x1, y1, z1) = e['from'], e['to']
        spin = np.eye(4)
        if 'rotation' in e:
            r = e['rotation']
            o = r.get('origin', (8, 8, 8))
            if 'axis' in r:
                spin = move(*o) @ turn(r['axis'], r['angle']) @ move(*(-v for v in o))
            else:
                spin = move(*o) @ turn('z', r.get('z', 0)) @ turn('y', r.get('y', 0)) @ turn('x', r.get('x', 0)) @ move(*(-v for v in o))
        corners = {'north': ((x1, y1, z0), (x1, y0, z0), (x0, y0, z0), (x0, y1, z0)), 'south': ((x0, y1, z1), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1)),
                   'west': ((x0, y1, z0), (x0, y0, z0), (x0, y0, z1), (x0, y1, z1)), 'east': ((x1, y1, z1), (x1, y0, z1), (x1, y0, z0), (x1, y1, z0)),
                   'up': ((x0, y1, z0), (x0, y1, z1), (x1, y1, z1), (x1, y1, z0)), 'down': ((x0, y0, z1), (x0, y0, z0), (x1, y0, z0), (x1, y0, z1))}
        for side, face in e.get('faces', {}).items():
            u0, v0, u1, v1 = (v / 16 for v in face.get('uv', (0, 0, 16, 16)))
            uv = [(u0, v0), (u0, v1), (u1, v1), (u1, v0)]
            k = face.get('rotation', 0) // 90
            quads.append(([at(spin, *c) for c in corners[side]], uv[k:] + uv[:k], picture(face['texture']), tints[face['tintindex']] if face.get('tintindex', -1) in range(len(tints)) else (1, 1, 1)))
    return quads, display


# ---------- the player

GRIP_Y, GRIP_Z = -2 / 16, 1.5 / 16      # the middle of the fist as ItemInHandLayer's matrix sees it: Pose.hold turns the item around this point
SKIN, SHIRT, TROUSERS, HAIR = (.80, .64, .53), (.27, .36, .47), (.24, .24, .31), (.30, .22, .17)


class Stance:
    """The player's model in a pose of ours: ThirdPersonSwing.applyTransform for both arms, the body and the thing in the hand."""

    def __init__(self, p, left=False):
        side = -1 if left else 1                                                                    # (left handed: everything mirrored)
        b = math.radians(p['body'] * side)
        # VANILLA LivingEntityRenderer: turned to the entity's yaw, flipped, the player's own size, feet on the ground
        root = turn('y', 180) @ size(-1, -1, 1) @ size(.9375) @ move(0, -1.501, 0)
        self.root = root
        sx, sz = math.cos(b) * 5 / 16, math.sin(b) * 5 / 16                                         # (the shoulders go with the chest)
        right, other = [root @ move(-sx, 2 / 16, sz)], [root @ move(sx, 2 / 16, -sz)]
        main = turn('z', p['arm'][2] * side) @ turn('y', p['arm'][1] * side + math.degrees(b)) @ turn('x', p['arm'][0])
        off = (turn('z', -p['off'][2] * side) @ turn('y', -p['off'][1] * side + math.degrees(b)) @ turn('x', p['off'][0])) if any(p['off']) else np.eye(4)
        r, l = (right, other) if not left else (other, right)
        self.main, self.off = r[0] @ main, l[0] @ off
        self.body = root @ turn('y', math.degrees(b))
        self.left = left
        # VANILLA ItemInHandLayer
        hand = self.main @ turn('x', -90) @ turn('y', 180) @ move(side / 16, .125, -.625)
        hold = p['hold']
        self.item = hand @ move(0, GRIP_Y, GRIP_Z) @ turn('z', hold[2] * side) @ turn('y', hold[1] * side) @ turn('x', -hold[0]) @ move(0, -GRIP_Y, -GRIP_Z)

    def fist(self, main=True):
        """The middle of that hand, in the world."""
        inward = (-1 if self.left == (not main) else 1)
        return at(self.main if main else self.off, inward * 1 / 16, 8.5 / 16, 0)

    def shoulder(self, main=True):
        return at(self.main if main else self.off, 0, 0, 0)

    def draw(self, picture):
        px = size(1 / 16)
        picture.box(self.root @ px, (-4, -8, -4), (4, 0, 4), SKIN)
        picture.box(self.root @ px, (-4.3, -8.4, -3.3), (4.3, -5, 4.4), HAIR)
        for x in (-2, 1):
            picture.box(self.root @ px, (x, -4.6, -4.15), (x + 1, -3.8, -3.9), (.16, .18, .30))
        for x in (-1.9, 1.9):
            picture.box(self.root @ move(x / 16, 12 / 16, 0) @ px, (-2, 0, -2), (2, 12, 2), TROUSERS if x < 0 else tuple(c * .88 for c in TROUSERS))
        picture.box(self.body @ px, (-4, 0, -2), (4, 12, 2), SHIRT)
        picture.box(self.body @ px, (-1.2, .2, -2.12), (1.2, 11, -1.9), tuple(c * 1.25 for c in SHIRT))
        for m, main in ((self.main, True), (self.off, False)):
            x = -3 if main != self.left else -1
            picture.box(m @ px, (x, -2, -2), (x + 4, 6.5, 2), tuple(c * (1.1 if main else .92) for c in SHIRT))
            picture.box(m @ px, (x, 6.5, -2), (x + 4, 10, 2), SKIN)


def first_person(p, weapon, left=False):
    """FirstPersonSwing.applyItemTransform, in the world: the eye at 0, 1.62, 0 and looking to +z."""
    side = -1 if left else 1
    w = min(1, max(0, p['weight']))
    m = move(0, 1.62, 0) @ size(-1, 1, -1)                                                          # (camera: x right, y up, z toward you)
    m = m @ move(side * .56, -.52, -.72) @ move(side * p['global'][0] * w, p['global'][1] * w, p['global'][2] * w)
    m = m @ move(side * p['item'][0], p['item'][1], p['item'][2]) @ turn('z', side * p['rot'][2]) @ turn('y', side * p['rot'][1]) @ turn('x', p['rot'][0])
    dx, dy, dz = (-v * w / 16 for v in weapon.rest_offset())                                         # FirstPersonSwing.toGrip
    return m @ size(p['scale'] * (1 + (p['global'][3] - 1) * w)) @ move(side * dx, dy, dz) @ weapon.place('firstperson_righthand', left)


# ---------- trails: SlashParticle.render, number for number (only its random streaks are others)

_slash_pictures = {}


def _slash_picture(name):
    if name not in _slash_pictures:
        _slash_pictures[name] = np.asarray(Image.open(os.path.join(ASSETS, 'textures/particle', name + '.png')).convert('RGBA')).astype(float) / 255
    return _slash_pictures[name]


def _argb(c):
    return np.array([(c >> s & 255) / 255 for s in (16, 8, 0, 24)])


def trail(picture, s, ticks, seed=5):
    t = ticks - s['delay']
    life, sweep = s['life'], min(s['sweep'], s['life'] * .5)
    if t < 0 or t >= life + 1:
        return
    clamp = lambda x: min(1., max(0., x))
    if s['center']:
        head, tail = .5 + .5 * clamp(t / sweep), .5 - .5 * clamp(t / sweep)
    else:
        head, tail = clamp(t / sweep), clamp((t - (life - sweep)) / sweep)
    x = clamp((t / life - .45) / .55)
    fade = 1 - x * x * (3 - 2 * x)
    if head - tail < .002 or fade <= .01:
        return
    f, r, u, centre = (np.array(s[k]) for k in ('f', 'r', 'u', 'at'))
    spin = math.radians(s['spin'] * t)
    line_right, line_up = r * math.cos(spin) + u * math.sin(spin), u * math.cos(spin) - r * math.sin(spin)
    picture_, random = _slash_picture(s['texture']), np.random.RandomState(seed)

    def radial(q):
        a = math.radians(-s['arc'] / 2 + q * s['arc']) + spin
        return r * math.sin(a) + f * math.cos(a)

    def path(q):
        return centre + (line_right * (q * 2 - 1) * s['radius'] if s['line'] else radial(q) * (s['radius'] + (s['end'] - s['radius']) * q))

    def profile(q):
        q = clamp(q)
        if s['taper'] == 'CRESCENT':
            return math.sin(math.pi * q) ** .8 if 0 < q < 1 else 0
        if s['taper'] == 'COMET':
            return (q / .85) ** 1.3 if q < .85 else 1 - (q - .85) / .15
        return min(1, min(q, 1 - q) / .06)

    def color_at(q):
        if q < .5:
            k = clamp((q - .25) / .25)
            return _argb(s['tail']) * (1 - k) + _argb(s['color']) * k
        k = clamp((q - .6) / .3)
        return _argb(s['color']) * (1 - k) + _argb(s['head']) * k

    n = 12 if s['line'] else max(8, min(128, int(abs(s['arc']) / 6)))
    for i in range(s['layers']):
        offset, start, long, wide, strong = 0, 0, 1, 1, 1
        if i:
            offset = (-1 if i % 2 else 1) * ((i + 1) // 2) * s['spread'] * (.75 + random.rand() * .5)
            long = .55 + random.rand() * .35
            start = random.rand() * (1 - long)
            wide, strong = .4 + random.rand() * .35, .5 + random.rand() * .4
        for fixed, scale in ((None, 1), (s['core'], .3)):
            if fixed is not None and not fixed >> 24:
                continue
            t0, t1 = max(tail, start), min(head, start + long)
            if t1 - t0 < .002:
                continue
            marks = [t0] + [k / n for k in range(math.ceil(t0 * n), math.floor(t1 * n) + 1)] + [t1]
            before = None
            for q in marks:
                local = (q - start) / long
                half = s['width'] * wide * scale * profile(local) / 2
                p = path(q)
                across = plane = line_up if s['line'] else radial(q)
                if not s['flat']:
                    facing = np.cross(path(q + .002) - path(q - .002), p - picture.eye)
                    size_ = np.linalg.norm(facing)
                    if size_ > 1e-6:
                        across = facing / size_ * (-1 if facing @ plane < 0 else 1)
                p = p + across * offset
                soft = clamp(min((q - t0) / .05 if t0 > start + 1e-4 else 1, (t1 - q) / .05 if t1 < start + long - 1e-4 else 1))
                color = color_at(q) if fixed is None else _argb(fixed)
                color = np.array([*color[:3], color[3] * fade * strong * soft])
                now = (p - across * half, p + across * half, .02 + local * .96, color)
                if before is not None:
                    picture.polygon([before[0], before[1], now[1], now[0]], (1, 1, 1), [(before[2], .03), (before[2], .97), (now[2], .97), (now[2], .03)],
                                    picture_, add=s['add'], solid=False, tints=[before[3], before[3], now[3], now[3]])
                before = now


# ---------- particles: ParticleFxParticle and VANILLA Particle.tick

def _particle(picture, p, ticks, i):
    t = ticks - p['delay']
    random = np.random.RandomState(1000 + i)
    life = p['life'] + random.randint(0, p['lifeRandom'] + 1)
    grown, start = 1 + (random.rand() * 2 - 1) * p['sizeRandom'], random.rand() * 360 if p['turned'] else 0
    if t < 0 or t >= life:
        return None
    place, speed = np.array(p['at']), np.array(p['speed'])
    before = place
    for _ in range(int(t) + 1):
        before = place
        speed = speed - (0, .04 * p['gravity'], 0)
        place = place + speed
        speed = speed * p['friction']
    on, k = before + (place - before) * (t - int(t)), min(1, int(t) / life)                         # (colours change once a tick)
    grow = min(1, t / life)
    color = _argb(p['color']) * (1 - k) + _argb(p['end']) * k
    if not p['glow']:
        color[:3] *= .92
    half, a = (p['size'] + (p['endSize'] - p['size']) * grow) * grown, math.radians(start + p['spin'] * t)
    x, y = (picture.r * math.cos(a) + picture.u * math.sin(a)) * half, (picture.u * math.cos(a) - picture.r * math.sin(a)) * half
    frames = p['textures']
    return (on - picture.eye) @ picture.f, [on - x + y, on - x - y, on + x - y, on + x + y], color, _slash_picture(frames[min(len(frames) - 1, int(k * len(frames)))])


def effects(picture, what, ticks):
    """All that was sent: [{slashes, particles}]."""
    seen = []
    for part in what:
        for i, p in enumerate(part['particles'] if part else ()):
            one = _particle(picture, p, ticks, i)
            if one:
                seen.append(one)
    for _, corners, color, texture in sorted(seen, key=lambda s: -s[0]):
        picture.polygon(corners, color, [(0, 0), (0, 1), (1, 1), (1, 0)], texture, solid=False)
    for part in what:
        for s in part['slashes'] if part else ():
            trail(picture, s, ticks)
