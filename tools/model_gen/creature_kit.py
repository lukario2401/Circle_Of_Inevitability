"""Beasts, for the models of any Pathway: fur, a wolf's head, legs, paws, tails, a horse, wings, long hair, bones. Nothing here knows a colour:
every function is told what its parts are painted with (names of your materials and plates), in one dict that you write once:

    from creature_kit import wolf_head, beast_leg, tufts, ...
    WOLF = dict(fur='fur', skin='nose', nail='nail', tooth='tooth', gum='gum', maw='maw', tongue='tongue', tufts=('@tuft', '@tuft_long'))

    tufts(m, 't', places, size, seed, pics)              locks of fur; round_places(rows, n) gives places in rings round a body
    body(m, 'b', spine, look, segs)                      a body along a bent line of (x, y, z, half width, half height)
    wolf_head(m, 'h', c, k, jaw=20, look=WOLF, ...)      a wolf's head whose skull is round c, looking to -Z; jaw: how far it is open (degrees)
    beast_leg(m, 'l', hip, paw, k, WOLF, fore=True)      a leg on its toes, with a paw and claws; hip and paw may be anywhere
    tail(m, 'q', pts, r, WOLF)                           a brush
    horse_head(m, ...), horse_leg(m, ...), mane(m, ...)  a horse
    wing(m, 'w', root, side, spread, long, feather)      a wing of feathers: spread 0 folded .. 1 open, lift: degrees up (+) or down (-)
    strand(m, 's', pts, r, look)                         one rope of hair, thick at its root, thin at its end
    skull(m, ...), ribs(m, ...)                          bones; skeleton(m, 's', pose('walks'), bone, dark) hangs them on a pose of pathway_kit

Everything keeps the same pieces for every pose, so it can be used in frames(...).
"""
import math

import numpy as np

from pathway_kit import TAU, V, ball, lathe, lerp, lid, place, through, unit


# ------------------------------------------------------------------ fur

def tufts(m, name, places, size, seed=0, pics=('@tuft', '@tuft_long'), lay=.3, down=(0, -1, 0), tall=1.35, wild=.25):
    """Locks of hair. places: [(where, away from the body)]. down: where the hair lies toward; lay: how far it stands off the body."""
    rnd = np.random.RandomState(seed)
    for i, (at, out) in enumerate(places):
        out = unit(out)
        way = unit(V(down, float) + out * (lay * (.6 + .8 * rnd.rand())) + (rnd.rand(3) - .5) * wild)
        w = size * (.8 + .4 * rnd.rand())
        h = w * tall * (.85 + .35 * rnd.rand())
        n = out - way * (out @ way)
        n = unit(n) if np.linalg.norm(n) > 1e-3 else unit(np.cross(way, (1, .2, .1)))
        pic = pics[i % len(pics)]
        m.panel(f'{name}{i}', V(at, float) + way * h * .42 + out * size * .04, -way, n, w, h, pic, pic)


def round_places(rows, n, start=0.0, a0=0.0, a1=1.0):
    """Places for tufts in rings round an upright body. rows: [(y, half width, half depth, x, z)]; a0..a1: only that part of the turn (0 = front)."""
    out = []
    for q, (y, rx, rz, x, z) in enumerate(rows):
        for i in range(n):
            a = (a0 + (a1 - a0) * (i + .5 * (q % 2) + start) / n) * TAU
            d = V((math.sin(a), 0, -math.cos(a)))
            out.append((V((x + d[0] * rx, y, z + d[2] * rz)), d))
    return out


def along_places(spine, n, rows=3, spread=1.0, first=.05, last=.95):
    """Places along a lying body (spine as for body(...)): 'rows' lines of n over its back and flanks."""
    s = V([p[:5] for p in spine], float)
    k = np.linspace(0, 1, len(s))
    at = lambda t: V([np.interp(t, k, s[:, j]) for j in range(5)])
    out = []
    for r in range(rows):
        a = 0 if rows == 1 else (r / (rows - 1) - .5) * 2 * spread
        for i in range(n):
            x, y, z, rx, ry = at(first + (last - first) * (i + .5 * (r % 2)) / n)
            d = V((math.sin(a * math.pi * .55), math.cos(a * math.pi * .55), 0))
            out.append((V((x + d[0] * rx, y + d[1] * ry, z)), d))
    return out


def body(m, name, spine, look, segs=10, ends=True, lap=1.06):
    """A body along a line. spine: [(x, y, z, half width, half height)], from the neck to the rump (or the other way)."""
    rows = []
    s = V([p[:5] for p in spine], float)
    for i in range(len(s)):
        way = unit(s[max(0, i - 1), :3] - s[min(len(s) - 1, i + 1), :3])
        side = np.cross((0, 1, 0), way)
        side = unit(side) if np.linalg.norm(side) > .05 else V((1.0, 0, 0))
        up = np.cross(way, side)
        rows.append([s[i, :3] + side * math.cos(a) * s[i, 3] + up * math.sin(a) * s[i, 4] for a in (TAU * q / segs for q in range(segs))])
    m.skin(name, rows, look, lap=lap, lap_h=1.06)
    if ends:
        for tag, i, j in (('a', 0, 1), ('z', -1, -2)):
            r = min(s[i, 3], s[i, 4])
            lid(m, name + tag, s[i, :3], r * 1.02, look, s[i, :3] - s[j, :3], segs - segs % 2)


# ------------------------------------------------------------------ a wolf

def teeth_row(m, name, a, b, n, long, w, look, down=True, out=(0, 0, 0)):
    """n teeth in a line from a to b, the first the longest."""
    a, b = V(a, float), V(b, float)
    for i in range(n):
        t = i / max(1, n - 1)
        k = 1.0 if i == 0 else .62 - .2 * t + (.12 if i % 2 else 0)
        m.fang(f'{name}{i}', tuple(lerp(a, b, t)), V((0, -1 if down else 1, 0), float) + V(out, float), long * k, w * (.7 + .3 * k), look, parts=2 if i == 0 else 1)


def wolf_head(m, name, c, k, look, jaw=6.0, muzzle=1.0, eyes='slit', ears=1.0, turn_=(0, 0, 0), ruff=True, teeth=7, tongue_=None, seed=0, eye_look='@iris_slit', scars=0):
    """A wolf's head looking to -Z. c: the middle of its skull, k: its size (1: about 15 units from neck to nose). jaw: degrees open.
    eyes: 'slit' (eye_look on dark sockets), 'none' (only a shadow lies there), 'glint' (eye_look is a picture of both). ears: 1 up .. 0 laid back."""
    fur, skin = look['fur'], look.get('skin', look['fur'])
    with m.turned(place(tuple(c), x=turn_[0], y=turn_[1], z=turn_[2], size=k)):
        ball(m, name + 'k', (0, .6, .6), 5.2, fur, 10, 5, tall=.92)
        L = 8.6 * muzzle
        rows = [((0, .9, -2.6), 4.5, 3.6), ((0, .1, -4.6), 3.5, 2.7), ((0, -.6, -4.8 - L * .45), 2.45, 1.95), ((0, -1.0, -4.8 - L * .9), 2.05, 1.6), ((0, -1.1, -4.8 - L), 1.5, 1.1)]
        grid = [[V((x - math.sin(a) * rx, y + math.cos(a) * ry, z)) for a in (s / 10 * TAU for s in range(10))] for (x, y, z), rx, ry in rows]
        m.skin(name + 'm', grid[::-1], fur, lap=1.06, lap_h=1.06)
        lid(m, name + 'me', (0, -1.1, -4.8 - L), 1.35, fur, (0, 0, -1), 8)
        m.brick(name + 'n', (-1.25, -1.1, -5.3 - L), (1.25, .5, -4.1 - L), skin)
        for s in (-1, 1):
            m.brick(f'{name}ns{s}', (s * .62 - .3, -.7, -5.42 - L), (s * .62 + .3, -.2, -5.2 - L), look['maw'])
            m.slab(f'{name}lp{s}', (s * 1.7, -2.2, -4.6 - L * .92), (s * 2.9, -1.9, -4.0), .7, .8, (s, 0, 0), skin)                                    # its lips, drawn back
            teeth_row(m, f'{name}u{s}', (s * 1.45, -1.9, -4.5 - L * .88), (s * 2.3, -1.7, -5.6), teeth, 3.3, 1.05, look['tooth'], True, (s * .06, 0, 0))
            m.slab(f'{name}br{s}', (s * 1.1, 3.0, -3.9), (s * 4.3, 3.7, -1.6), 1.7, 1.5, (0, 1, -.6), fur)                                         # its brow
        teeth_row(m, name + 'i', (-.85, -1.9, -4.7 - L), (.85, -1.9, -4.7 - L), 4, 1.3, .6, look['tooth'])
        m.panel(name + 'pal', (0, -1.75, -4.6 - L * .45), (0, 0, -1), (0, -1, 0), 3.6, L * .95, look['gum'])
        with m.turned(place((0, -2.1, -2.0), x=-jaw)):                    # the lower jaw turns down and back
            for i in range(4):
                z0, z1 = .2 - (L + 2.0) * i / 4, .2 - (L + 2.0) * (i + 1) / 4
                w = 2.9 - i * .42
                m.brick(f'{name}j{i}', (-w, -1.75 + i * .22, z1), (w, -.2, z0), fur)
            m.panel(name + 'gm', (0, -.15, -L * .55), (0, 0, -1), (0, 1, 0), 3.4, L * .95, look['gum'])
            for s in (-1, 1):
                teeth_row(m, f'{name}l{s}', (s * 1.2, -.25, -L - 1.0), (s * 2.2, -.2, -3.0), teeth - 1, 2.7, .95, look['tooth'], False, (s * .05, 0, 0))
            t = tongue_ if tongue_ is not None else min(1, jaw / 30)
            pts = [(0, .1, -1.5), (0, .4 + t * .5, -L * .45), (.15, .2 + t * .3, -L * .85), (.3, -.6 - t * 1.6, -L * .95 - t * 1.8)]
            for i in range(3):
                m.slab(f'{name}to{i}', pts[i + 1], pts[i], 2.0 - i * .25, .5, (0, 1, -.2), look['tongue'])
        m.panel(name + 'thr', (0, -1.9, -2.4), (0, 1, 0), (0, 0, -1), 4.6, 3.6 + jaw * .05, look['maw'])
        for s in (-1, 1):
            if eyes == 'slit':
                m.panel(f'{name}so{s}', (s * 2.75, 1.9, -3.95), (0, 1, .35), (s * .55, .1, -1), 2.9, 1.9, look['maw'])
                m.panel(f'{name}ey{s}', (s * 2.8, 1.88, -4.2), (0, 1, .35), (s * .55, .1, -1), 1.75, 1.6, eye_look)
            elif eyes == 'none':
                m.panel(f'{name}so{s}', (s * 2.7, 2.0, -4.1), (0, 1, .35), (s * .55, .1, -1), 4.2, 3.0, eye_look if eye_look != '@iris_slit' else look['maw'])
            with m.turned(place((s * 3.1, 4.1, 1.6), x=(1 - ears) * 62 - 6, z=s * (14 + 10 * (1 - ears)), y=s * -12)):
                for i in range(3):                                       # an ear: a leaning blade that is hollow in front
                    w = 1.75 * (1 - i / 3) + .22
                    m.brick(f'{name}e{s}{i}', (-w, i * 1.75, -.35), (w, i * 1.75 + 1.85, .55), fur)
                    m.brick(f'{name}f{s}{i}', (-w * .55, i * 1.6 + .3, -.48), (w * .55, i * 1.6 + 1.75, -.32), look['maw'])
        if eyes == 'glint':
            m.panel(name + 'gl', (0, 1.8, -4.9), (0, 1, .2), (0, 0, -1), 8.6, 4.3, eye_look)
        if ruff:
            spots = [((math.sin(a) * 4.9, .8 + math.cos(a) * 4.6, 2.2 + .5 * (i % 2)), (math.sin(a), math.cos(a), .15)) for i, a in enumerate(np.linspace(-2.5, 2.5, 13))]
            tufts(m, name + 'r', spots, 4.4, seed + 3, look['tufts'], .55, (0, -.12, 1))


def paw(m, name, at, k, look, way=(0, 0, -1), lift=0.0, toes=4, claw=1.0):
    """A paw whose sole's middle is at 'at'. way: where its toes point. lift: the toes hang down (degrees) while it is in the air."""
    way = unit(V(way, float) * (1, 0, 1))
    a = math.degrees(math.atan2(-way[0], -way[2]))
    with m.turned(place(tuple(at), y=a, x=-lift, size=k)):
        m.brick(name + 'p', (-1.9, 0, -1.6), (1.9, 2.0, 2.1), look['fur'])
        for i in range(toes):
            x = (i - (toes - 1) / 2) * 1.12
            z = -1.2 - (.7 if 0 < i < toes - 1 else .15)
            m.brick(f'{name}t{i}', (x - .55, 0, z - 1.5), (x + .55, 1.45, z + .5), look['fur'])
            m.fang(f'{name}n{i}', (x, .75, z - 1.3), (x * .08, -.35, -1), 1.75 * claw, .62, look['nail'], parts=1)


def beast_leg(m, name, hip, at, k, look, fore=True, r=1.0, lift=0.0, way=(0, 0, -1), knee=None, out=0.0, segs=7):
    """The leg of a beast that walks on its toes, from its hip (or shoulder) to the paw at 'at'. fore: bends like a foreleg. r: how strong it is.
    out: how far its knee stands off to the side; knee: how far it is bent (-1 .. 1, None: by how long the leg has to be)."""
    hip, at = V(hip, float), V(at, float)
    long = float(np.linalg.norm(hip - at))
    fwd = unit(V(way, float) * (1, 0, 1))
    bend = .2 if knee is None else knee
    side = V((1.0 if hip[0] >= 0 else -1.0, 0, 0)) * out
    wrist = at + V((0, 1.9 * k, 0)) + (-fwd * long * (.05 if fore else .13)) + V((0, long * (.17 if fore else .24), 0)) + side * .3
    if fore:
        joint = lerp(hip, wrist, .47) - fwd * long * bend * .8 + side
    else:
        joint = lerp(hip, wrist, .5) + fwd * long * (bend + .06) + side
    fur = look['fur']
    ball(m, name + 'o', tuple(hip), 2.9 * k * r, fur, 7, 4, tall=1.2)
    m.limb(name + 'u', [hip, lerp(hip, joint, .5) - fwd * k * (.5 if fore else -.6), joint], 2.8 * k * r, 1.75 * k * r, fur, segs, n=3)
    m.limb(name + 'd', [joint, lerp(joint, wrist, .5), wrist], 1.75 * k * r, 1.15 * k * r, fur, segs, n=2)
    ball(m, name + 'j', tuple(joint), 1.75 * k * r, fur, 6, 3)
    m.limb(name + 'f', [wrist, at + V((0, 1.2 * k, 0)) - fwd * .3 * k], 1.2 * k * r, 1.35 * k * r, fur, segs, n=1)
    ball(m, name + 'w', tuple(wrist), 1.28 * k * r, fur, 6, 3)
    paw(m, name + 'p', at, k * .92, look, way, lift)


def tail(m, name, pts, r, look, n=6, seed=0, locks=14):
    """A brush: thickest in its middle."""
    line = through([V(p, float) for p in pts], n)
    m.tube(name, line, lambda t: r * (.45 + .62 * math.sin(math.pi * min(1, .12 + t * .9))), look['fur'], 7)
    rnd = np.random.RandomState(seed)
    spots = []
    for i in range(locks):
        t = .2 + .8 * i / locks
        q = min(n - 1, int(t * n))
        a = rnd.rand() * TAU
        spots.append((lerp(line[q], line[q + 1], t * n - q), (math.sin(a), math.cos(a), 0)))
    way = unit(line[-1] - line[0])
    tufts(m, name + 't', spots, r * 2.2, seed + 1, look['tufts'], .35, way)


def wolf_run(phase, legs=8):
    """Where the feet of a running beast are: for each leg (left and right in turn, from the front) how far to the front (-1 .. 1) and how high (0 .. 1)."""
    out = []
    for i in range(legs):
        pair, s = i // 2, i % 2
        t = (phase + pair * (.5 if legs == 4 else .27) + s * .12) % 1
        out.append((math.cos(t * TAU), max(0.0, math.sin(t * TAU))))
    return out


# ------------------------------------------------------------------ a horse

def horse_head(m, name, c, k, look, neck=None, open_=0.0, eye='@iris_red', bridle=None, nod=0.0):
    """A horse's head looking to -Z and down. c: where its skull meets the neck. neck: a point where the neck begins (its withers)."""
    c = V(c, float)
    if neck is not None:
        neck = V(neck, float)
        d = c - neck
        side = V((1.0, 0, 0))
        rows = []
        for t, rx, ry in ((0, 3.5, 6.2), (.35, 3.0, 5.0), (.7, 2.5, 4.0), (1, 2.3, 3.3)):
            p = neck + d * t + V((0, math.sin(math.pi * t) * 1.6, 0)) * k
            up = unit(np.cross(d, side))
            rows.append([p + (side * math.cos(a) * rx + up * math.sin(a) * ry) * k for a in (TAU * q / 8 for q in range(8))])
        m.skin(name + 'k', rows[::-1], look['fur'], lap=1.06, lap_h=1.06)
    with m.turned(place(tuple(c), x=nod - 38, size=k)):
        rows = [((0, 0, 2.2), 2.4, 3.2), ((0, .1, -1.6), 2.5, 3.1), ((0, -.4, -6.4), 1.9, 2.3), ((0, -.9, -10.6), 1.6, 1.75), ((0, -1.1, -12.6), 1.45, 1.4)]
        grid = [[V((x - math.sin(a) * rx, y + math.cos(a) * ry, z)) for a in (s / 8 * TAU for s in range(8))] for (x, y, z), rx, ry in rows]
        m.skin(name + 'h', grid[::-1], look['fur'], lap=1.06, lap_h=1.06)
        lid(m, name + 'e', (0, -1.1, -12.6), 1.5, look['skin'], (0, 0, -1), 8)
        lid(m, name + 'g', (0, 0, 2.2), 2.6, look['fur'], (0, 0, 1), 8)
        with m.turned(place((0, -1.9, -3.6), x=-open_)):
            m.brick(name + 'j', (-1.35, -1.5, -8.4), (1.35, .1, .6), look['fur'])
            m.brick(name + 'jt', (-1.1, .05, -8.2), (1.1, .5, -5.6), look['tooth'])
        for s in (-1, 1):
            m.panel(f'{name}y{s}', (s * 2.45, .9, -3.2), (0, 1, 0), (s, 0, -.25), 2.0, 1.7, look['maw'])
            m.panel(f'{name}z{s}', (s * 2.62, .9, -3.25), (0, 1, 0), (s, 0, -.25), 1.4, 1.4, eye)
            m.brick(f'{name}n{s}', (s * .9 - .35, -1.0, -12.9), (s * .9 + .35, -.3, -12.5), look['maw'])
            m.fang(f'{name}a{s}', (s * 1.3, 2.5, .9), (s * .25, 1, .15), 3.4, 1.6, look['fur'], parts=2)
            if bridle:
                m.slab(f'{name}ba{s}', (s * 2.2, 1.4, -.6), (s * 1.75, -1.4, -10), .5, .4, (s, 0, 0), bridle)
        if bridle:
            m.loop(name + 'bl', (0, -.8, -9.2), 2.1, .55, bridle, (0, 0, -1), .6, 10)
            m.loop(name + 'bm', (0, .1, -1.2), 2.95, .55, bridle, (0, 0, -1), .6, 10)


def horse_leg(m, name, hip, at, k, look, fore=True, r=1.0, hoof='iron', fetlock=None):
    """From the shoulder or haunch to a hoof at 'at' (the middle of its sole)."""
    hip, at = V(hip, float), V(at, float)
    long = float(np.linalg.norm(hip - at))
    fet = at + V((0, 2.6, .9)) * k
    knee = lerp(hip, fet, .52) + V((0, 0, -.13 if fore else .1)) * long
    m.limb(name + 'u', [hip, lerp(hip, knee, .5) + V((0, 0, .06 if fore else -.09)) * long, knee], 3.2 * k * r, 1.45 * k, look['fur'], 7, n=3)
    ball(m, name + 'k', tuple(knee), 1.45 * k, look['fur'], 6, 3)
    m.limb(name + 'd', [knee, fet], 1.25 * k, 1.0 * k, look['fur'], 7, n=2)
    m.limb(name + 'f', [fet, at + V((0, 1.2, 0)) * k], 1.1 * k, 1.35 * k, look['fur'], 7, n=1)
    m.brick(name + 'h', tuple(at + V((-1.6, 0, -1.9)) * k), tuple(at + V((1.6, 1.7, 1.5)) * k), hoof)
    if fetlock:
        tufts(m, name + 't', [(fet + V((math.sin(a), 0, math.cos(a))) * k, (math.sin(a), 0, math.cos(a))) for a in np.linspace(-1.6, 1.6, 4)], 2.8 * k, 5, fetlock, .3)


def mane(m, name, line, size, pics, blow=(0, -.4, 1), n=9, seed=0):
    """Long hair along a line of points, blown toward 'blow'."""
    pts = through([V(p, float) for p in line], n)
    tufts(m, name, [(p, (.35 if i % 2 else -.35, .2, .2)) for i, p in enumerate(pts)], size, seed, pics, .25, blow, 2.1, .5)


# ------------------------------------------------------------------ wings and hair

def wing(m, name, root, side, spread=1.0, long=24.0, feather='@feather_black', arm='fur', lift=20.0, n=9, back=.35, w=None, bend=0.0):
    """A wing at 'root' on the side +1 (left) or -1. spread: 0 folded along the back .. 1 open. lift: degrees its arm points up. back: how far it leans back."""
    root = V(root, float)
    a = math.radians(lift)
    out = lambda b, k: V((side * math.cos(b) * k, math.sin(b) * k, back * k))
    s = .22 + .78 * spread
    elbow = root + out(a + .55, long * .34) * V((s, 1, 1))
    wrist = elbow + out(a - .12 - bend, long * .42) * V((s, 1, 1 + (1 - spread) * 1.2))
    tip = wrist + out(a - .5 - bend * 1.6, long * .36) * V((s, 1, 1 + (1 - spread) * 2))
    m.limb(name + 'a', [root, elbow], long * .055, long * .042, arm, 6, n=1)
    m.limb(name + 'b', [elbow, wrist], long * .042, long * .032, arm, 6, n=1)
    m.limb(name + 'c', [wrist, tip], long * .032, long * .014, arm, 6, n=1)
    line = [root, elbow, wrist, tip]
    normal = unit(np.cross(tip - root, V((0, 1.0, 0))) * side + V((0, .12, 0)))
    w = w or long * .19
    for row, (count, size, off) in enumerate(((n, 1.0, 0.0), (n - 1, .62, .35), (n - 2, .36, .6))):   # the long ones, and two rows that cover their roots
        for i in range(count):
            t = (i + .3) / count
            q = t * 3
            j = min(2, int(q))
            p = lerp(line[j], line[j + 1], q - j)
            fan = math.radians(-96 + 78 * t ** 1.4 * (.35 + .65 * spread)) + a * .4
            d = unit(V((side * math.cos(fan), math.sin(fan), back * .5)))
            h = long * (.42 + .34 * t) * size
            m.panel(f'{name}f{row}{i}', p + d * h * .46 - normal * (.12 + .16 * row) * long * .05, d, normal, w * (1 - .15 * row), h, feather, feather)


def strand(m, name, pts, r, look, n=6, segs=5, end=.08, power=.8):
    """A rope of hair: r thick at its root, thin at its end."""
    line = through([V(p, float) for p in pts], n)
    m.tube(name, line, lambda t: max(end * r, r * (1 - t) ** power), look, segs, ends=False, lap=1.1)


# ------------------------------------------------------------------ bones

def skull(m, name, c, k, bone, dark, jaw=6.0, eyes=None, turn_=(0, 0, 0)):
    """A person's skull, about 8 k high, looking to -Z. eyes: what shines in its sockets."""
    with m.turned(place(tuple(c), x=turn_[0], y=turn_[1], z=turn_[2], size=k)):
        ball(m, name + 'c', (0, 1.4, .5), 3.5, bone, 8, 5, tall=.98)
        m.brick(name + 'f', (-2.3, -1.9, -3.0), (2.3, 1.2, .4), bone)
        m.brick(name + 'b', (-2.8, .9, -3.2), (2.8, 1.8, -1.6), bone)
        for s in (-1, 1):
            m.brick(f'{name}e{s}', (s * 1.25 - .8, -.6, -3.1), (s * 1.25 + .8, .9, -2.6), dark)
            m.brick(f'{name}z{s}', (s * 2.2 - .5, -1.2, -2.8), (s * 2.2 + .5, -.4, -.8), bone)
            if eyes:
                m.stud(f'{name}y{s}', (s * 1.25, .15, -3.0), .5, eyes)
        m.brick(name + 'n', (-.45, -1.4, -3.12), (.45, -.5, -2.7), dark)
        for i in range(5):
            m.brick(f'{name}t{i}', (-1.6 + i * .66, -2.7, -2.95), (-1.6 + i * .66 + .5, -1.8, -2.5), bone)
        with m.turned(place((0, -1.8, -.4), x=jaw)):
            m.brick(name + 'j', (-1.9, -2.3, -2.5), (1.9, -1.35, .3), bone)
            for i in range(5):
                m.brick(f'{name}u{i}', (-1.5 + i * .62, -1.4, -2.45), (-1.5 + i * .62 + .46, -.75, -2.05), bone)


def ribs(m, name, top, low, w, deep, bone, n=5, r=.5):
    """A rib cage between two points of the spine, w half wide."""
    top, low = V(top, float), V(low, float)
    m.limb(name + 's', [top, low], r * 1.5, r * 1.3, bone, 5, n=3)
    for i in range(n):
        c = lerp(top, low, (i + .3) / n)
        k = 1 - abs(i - n * .4) / n * .55
        for s in (-1, 1):
            pts = [c, c + V((s * w * k * .8, .3, deep * .1)), c + V((s * w * k, -1.0, -deep * .6)), c + V((s * w * k * .25, -1.8, -deep * 1.15))]
            m.tube(f'{name}{i}{s}', through(pts, 4), r * .75, bone, 4)
    m.slab(name + 'b', lerp(top, low, .1) + V((0, -1.2, -deep * 1.2)), lerp(top, low, .75) + V((0, -1.2, -deep * 1.2)), r * 2.4, r, (0, 0, -1), bone)


def skeleton(m, name, joints, bone, dark, k=1.0, eyes=None, jaw=6.0, hand=True):
    """Bones on the joints of a pose (pathway_kit.pose)."""
    j = {q: p * k for q, p in joints.items()}
    for s in 'lr':
        for a, b, r in (('leg_', 'knee_', .85), ('knee_', 'foot_', .7), ('shoulder_', 'elbow_', .7), ('elbow_', 'hand_', .6)):
            m.limb(f'{name}{a[0]}{b[0]}{s}', [j[a + s], j[b + s]], r * k, r * .85 * k, bone, 5, n=1)
            m.stud(f'{name}{a[0]}k{s}', tuple(j[b + s]), r * 1.25 * k, bone)
        f = j['foot_' + s]
        m.slab(f'{name}ft{s}', f + V((0, -.2, -2.6)) * k, f + V((0, 0, .9)) * k, 1.7 * k, .8 * k, (0, 1, 0), bone)
        if hand:
            h, way = j['hand_' + s], unit(j['hand_' + s] - j['elbow_' + s])
            side = unit(np.cross(way, (0, 1, .1) if abs(way[1]) < .9 else (0, 0, 1)))
            for i in range(4):
                m.slab(f'{name}hd{s}{i}', h + (way * 2.8 + side * (i - 1.5) * .75) * k, h + side * (i - 1.5) * .3 * k, .4 * k, .4 * k, np.cross(way, side), bone)
    m.slab(name + 'hp', j['leg_l'] + V((.9, .5, 0)) * k, j['leg_r'] + V((-.9, .5, 0)) * k, 2.2 * k, 2.0 * k, (0, 0, -1), bone)
    m.slab(name + 'sh', j['shoulder_l'], j['shoulder_r'], 1.1 * k, 1.1 * k, (0, 0, -1), bone)
    m.limb(name + 'sp', [j['neck'], j['chest'], j['hip']], .8 * k, .9 * k, bone, 5, n=4)
    ribs(m, name + 'rb', lerp(j['chest'], j['neck'], .75), lerp(j['hip'], j['chest'], .35), 3.7 * k, 2.6 * k, bone, 5, .5 * k)
    skull(m, name + 'sk', tuple(j['head']), .92 * k, bone, dark, jaw, eyes)
