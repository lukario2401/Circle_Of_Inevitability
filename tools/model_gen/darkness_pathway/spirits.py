"""Shelf 'spirits': key 4. The ten natural spirits, the teeth they live in, the bell, the Wild Hunt, the eight bloodlines, and the spirit that is called out."""
import math

import numpy as np

import textures  # noqa: F401  (first: the pictures need it)
from common import HORSE, WOLF, crescent, dark_cloth, drops, eye, ghost, horse, pool, rays, rider, scatter, shards, sign, splash
from creature_kit import beast_leg, body, skeleton, skull, strand, tail, tufts, wing, wolf_head, wolf_run
from kit import TAU, Thing, V, add, ball, ease, frames, front_to, lathe, lerp, lid, looks, place, polar, pose, shelf, states, through, unit  # noqa: F401

spirits = shelf('spirits')


# ------------------------------------------------------------------ the ten spirits (spirit_<id>): every one looks to the front and glides through 4 frames

@spirits
def spirit_severed_hands():
    """Severed Hands: two pale hands without arms, torn cloth and a little darkness at their wrists. They hover one block over the ground. Frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        for s in (-1, 1):
            c = V((s * (6 + .8 * math.sin(t)), 15 + 1.2 * math.sin(t + s), -1))
            way = unit(V((-s * .28, .12, -1)))
            m.fist(f'h{s}', c, way, (0, -1, 0), 8.0, 'skin_pale', .25 + .15 * math.sin(t + s), 1.4, s, 'nail')
            m.limb(f'w{s}', [c - way * 5, c - way * .4], 1.7, 1.9, 'skin_pale', 7, n=1)
            m.ring_of(f'c{s}', tuple(c - way * 5), 2.6, 1.0, 2.6, 'shroud', 10, tuple(way))
            for i in range(7):
                a = i / 7 * TAU
                side = V((math.cos(a), math.sin(a), 0))
                p = c - way * 6 + side * 2.2
                m.ray(f'r{s}{i}', p, p - way * (6 + 2.5 * math.sin(t + i * 2)) + side * 1.2 + V((0, -1, 0)), 1.9, 'shadow_thin' if i % 2 else 'shroud', .4, side, parts=2)
    return frames('Severed Hands', 4, build)


@spirits
def hands_hold():
    """The Severed Hands hold somebody, or something, shut: two great pale hands from both sides, fingers locked. Worn, frames grip. Larger for a door or a portal."""
    def build(m, f):
        k = (1, 1.03, 1, .98)[f]
        for s in (-1, 1):
            c = V((s * 12.5 * k, 17, 1.5))
            m.fist(f'h{s}', c, (-s, .05, -.12), (0, 0, -s * .0 - 1), 13.5, 'skin_pale', .62, .9, s, 'nail')
            m.limb(f'w{s}', [c + V((s * 6, -.6, .8)), c + V((s * .6, 0, 0))], 2.5, 2.9, 'skin_pale', 7, n=1)
            for i in range(6):
                a = i / 6 * TAU
                p = c + V((s * 6, math.cos(a) * 2.4, .8 + math.sin(a) * 2.4))
                m.ray(f'r{s}{i}', p, p + V((s * (5 + (i % 3)), math.cos(a) * 1.5 - 1, math.sin(a) * 1.5)), 2.4, 'shroud', .4, (0, math.cos(a), math.sin(a)), parts=2)
    return frames('two pale hands hold fast', 4, build)


@spirits
def spirit_mud_spirit():
    """Mud Spirit: a heavy heap of wet mud with sunken eyes and a mouth that runs, two arms that melt, half out of the ground. Frames ooze."""
    def build(m, f):
        t = f / 4 * TAU
        rows = []
        for y, r, w in ((26, 3.2, .3), (23, 5.4, .5), (18, 6.4, .6), (12, 7.6, .8), (6, 9.8, 1.1), (0, 13.5, 1.6)):
            rows.append([V((-math.sin(a) * (r + w * math.sin(3 * a + t + y)), y + .3 * math.sin(t + a), -math.cos(a) * (r * .86 + w * math.cos(2 * a - t + y)))) for a in (i / 14 * TAU for i in range(14))])
        m.skin('b', rows, 'mud', lap=1.07, lap_h=1.07)
        lid(m, 'l', (0, 26, 0), 3.3, 'mud', segs=10)
        for s in (-1, 1):
            m.stud(f'e{s}', (s * 2.2, 20.5, -5.6), 1.5, 'mud_wet')
            m.stud(f'i{s}', (s * 2.2, 20.5, -6.5), .75, 'lamp_thin')
            arm = [V((s * 6, 17, -1)), V((s * 11, 13 + math.sin(t), -3.5)), V((s * 12.5, 5 + math.sin(t + 1), -7))]
            m.limb(f'a{s}', arm, 3.0, 2.0, 'mud', 8, n=4)
            for i in range(3):
                p = arm[2] + V(((i - 1) * 1.3, 0, -.6))
                m.fang(f'f{s}{i}', p, ((i - 1) * .3, -.9, -.6), 3.6 + .4 * math.sin(t + i), 1.8, 'mud_wet')
        m.slab('m', (-2.6, 16.2, -6.1), (2.6, 16.0 + .4 * math.sin(t), -6.1), 2.2 + .5 * math.sin(t), .7, (0, 0, -1), 'maw')
        for i in range(8):
            a = i / 8 * TAU
            q = (f / 4 + i * .37) % 1
            m.stud(f'd{i}', (math.sin(a) * (6 + 5 * q), 18 - 16 * q, -math.cos(a) * (5.5 + 5 * q)), .8 * math.sin(math.pi * q) + .05, 'mud_wet')
        for i in range(5):
            m.fang(f'g{i}', tuple(polar(i / 5 + .07, 3.2, 24.5)), polar(i / 5 + .07, .5, 1), 4.5, .8, 'stem')
    return frames('a Mud Spirit', 4, build)


@spirits
def spirit_feather_spirit():
    """Feather Spirit: a small faceless body of pale feathers with four wings, light as breath. Frames beat its wings."""
    def build(m, f):
        t = f / 4 * TAU
        y = 20 + 1.5 * math.sin(t)
        body(m, 'b', [(0, y + 5, -2, 2.0, 2.2), (0, y + 2.5, -1, 3.0, 3.0), (0, y - 1.5, 0, 3.1, 3.0), (0, y - 6, 1.5, 2.0, 1.9), (0, y - 10, 4, .8, .8)], 'veil', 9)
        ball(m, 'h', (0, y + 8, -2.6), 3.0, 'letter_dim', 9, 5)
        m.fang('k', (0, y + 7.6, -5.2), (0, -.35, -1), 2.6, 1.3, 'lead')
        for i in range(16):
            a = i * 2.39996
            yy = y + 4 - i * .85
            d = V((math.sin(a), 0, -math.cos(a)))
            m.panel(f'f{i}', V((0, yy, .15 * (4 - i * .3))) + d * 2.8, unit(V((0, 1, 0)) - d * .5), d, 2.6, 6.2, '@feather_pale', '@feather_pale')
        for s in (-1, 1):
            wing(m, f'w{s}', (s * 1.8, y + 4, 1), s, 1.0, 23, '@feather_pale', 'veil', 24 + 26 * math.sin(t), 8)
            wing(m, f'v{s}', (s * 1.6, y - 1, 1.4), s, .8, 14, '@feather_pale', 'veil', -8 + 22 * math.sin(t - .9), 6)
    return frames('a Feather Spirit', 4, build)


@spirits
def spirit_wings():
    """The Feather Spirit carries you: its pale wings at your back. Worn, frames beat: 0 up, 2 down."""
    def build(m, f):
        t = f / 4 * TAU
        for s in (-1, 1):
            wing(m, f'w{s}', (s * 2, 21, 2.6), s, 1.0, 34, '@feather_pale', 'veil', 18 + 30 * math.cos(t), 10)
        ball(m, 'h', (0, 22, 3.4), 2.0, 'letter_dim', 7, 4)
    return frames('pale wings', 4, build)


@spirits
def spirit_shapeshifting_spirit():
    """Shapeshifting Spirit: a person of clear glass that can't decide on a face: three of them at once, one over the other. Frames shift."""
    def build(m, f):
        t = f / 4 * TAU
        for q in range(3):
            off = V((2.0 * math.sin(t + q * TAU / 3), .8 * math.cos(t + q * TAU / 3), 1.4 * math.cos(t + q * TAU / 3)))
            j = {n: p + off * (.5 + p[1] / 32) for n, p in pose(('floats', 'stands', 'hangs')[q]).items()}
            m.doll(f'd{q}', j, ('soul_faint', 'mist_pale', 'soul_faint')[q], 'soul_faint', None, 1.0, segs=6)
        m.panel('f', (0, 28.2, -5.8), (0, 1, 0), (0, 0, -1), 5.5, 7.0, '@mask_hollow')
        for i in range(6):
            m.stud(f's{i}', tuple(polar(i / 6 + f / 24, 9, 8 + i * 4)), .5, 'letter')
    return frames('a Shapeshifting Spirit', 4, build)


@spirits
def spirit_terror_banshee():
    """Terror Banshee: a beautiful face, a rotten body and the wings of an eagle. Frames beat her wings."""
    def build(m, f):
        t = f / 4 * TAU
        y = 2 + 1.4 * math.sin(t)
        rows = [((0, 24 + y, 0), 1.8, 1.6), ((0, 22.6 + y, 0), 4.2, 2.5), ((0, 18 + y, -.4), 3.7, 2.7), ((0, 14 + y, 0), 2.6, 2.2), ((0, 9 + y, .6), 3.6, 2.6), ((0, 3 + y, 2.4), 2.4, 2.0), ((0, -1 + y, 4.4), 1.2, 1.1)]
        m.skin('b', [[V(c) + V((-math.sin(a) * rx, 0, -math.cos(a) * rz)) * (1 + .1 * math.sin(3 * a + q)) for a in (i / 10 * TAU for i in range(10))] for q, (c, rx, rz) in enumerate(rows)], 'rot', lap=1.06, lap_h=1.06)
        for i in range(5):                                             # her ribs show through
            for s in (-1, 1):
                m.tube(f'r{i}{s}', through([(0, 20 - i * 1.6 + y, -2.6), (s * 2.2, 20.4 - i * 1.6 + y, -2.7), (s * 3.9, 19.6 - i * 1.6 + y, -.6)], 3), .36, 'bone_dark', 4)
        m.limb('n', [(0, 23 + y, 0), (0, 26 + y, -.5)], 1.3, 1.15, 'skin_pale', 7, n=1)
        ball(m, 'h', (0, 29.4 + y, .1), 3.5, 'skin_pale', 9, 5, tall=1.12)
        m.panel('f', (0, 29.2 + y, -3.62), (0, 1, .06), (0, 0, -1), 5.6, 7.4, '@banshee_face')
        for i in range(13):                                            # long hair that floats
            a = .16 + .68 * i / 12
            p = polar(a, 3.4, 31.4 + y) + V((0, 1.4 * math.cos((a - .5) * TAU * .5), 0))
            q = p + polar(a, 3 + 1.4 * math.sin(t + i), -8) + V((0, 0, 3))
            r = q + polar(a, 2.6 + 2 * math.sin(t + i * 1.4), -6 - 3 * math.sin(i * 2)) + V((0, 0, 4))
            strand(m, f's{i}', [p, q, r], 1.15, 'hair_grey', 4, 4)
        for s in (-1, 1):
            wing(m, f'w{s}', (s * 2.4, 22 + y, 1.6), s, 1.0, 33, '@feather_eagle', 'rot_dark', 16 + 24 * math.sin(t), 10)
            el, ha = V((s * 7.2, 18 + y, -2)), V((s * 7.6, 13 + y + math.sin(t), -8))
            m.limb(f'a{s}', [(s * 4, 21.8 + y, -.4), el, ha], 1.4, .8, 'rot', 7, n=4)
            for i in range(4):
                m.fang(f'c{s}{i}', tuple(ha), (s * (i - 1.5) * .3, -.5, -1), 5, .9, 'nail')
            leg = [(s * 1.8, 6 + y, 1.5), (s * 2.2, .5 + y, 4), (s * 2.0, -3 + y, 1.5)]
            m.limb(f'l{s}', leg, 1.4, .7, 'rot_dark', 6, n=3)
            for i in range(3):
                m.fang(f't{s}{i}', leg[2], ((i - 1) * .5, -.6, -1), 4, .9, 'nail')
    return frames('a Terror Banshee', 4, build)


@spirits
def spirit_shadow():
    """Shadow: a person's shadow that has stood up from the ground, flat, with two dim lights in its head; its feet are still the shadow on the floor. Frames waver."""
    def build(m, f):
        t = f / 4 * TAU
        j = pose('stands', hand_l=(8 + math.sin(t), 11, -1), elbow_l=(7, 16.5, 0), hand_r=(-8 + math.sin(t), 12, -1), elbow_r=(-7, 17, 0))
        with m.turned(place((0, 1, 0), x=7, size=(1.15, 1.2, .32))):
            m.doll('d', j, 'shadow', 'shadow', None, 1.0, segs=6)
        for s in (-1, 1):
            m.stud(f'e{s}', (s * 1.5, 35.2, -6.2), .6, 'mist_pale')
        for i in range(9):
            a = i / 9
            m.ray(f'r{i}', polar(a, 3.4, .4), polar(a, 13 + 3 * math.sin(t + i * 2), .2), 4.4, 'shadow', .3, (0, 1, 0), parts=3)
        for i in range(6):
            y = 8 + i * 5
            s = -1 if i % 2 else 1
            m.ray(f'w{i}', (s * 4.4, y, -y * .12), (s * (9 + 2 * math.sin(t + i)), y + 5, -y * .12 + 1), 2.4, 'shadow_thin', .3, parts=2)
    return frames('a Shadow', 4, build)


@spirits
def shadow_lies():
    """The Shadow lies down over your own: a flat black figure on the ground, much too long, that moves although you don't. Worn at the feet, frames waver."""
    def build(m, f):
        t = f / 4 * TAU
        m.flat('g', '@dark_glow', 40, .08)
        with m.turned(place((0, .16, 0), x=90, size=(1.15, 1.25, .05))):
            m.doll('d', pose('stands', hand_l=(9 + 2 * math.sin(t), 20 + 3 * math.sin(t), 0), elbow_l=(8, 19, 0), hand_r=(-9, 12 + 2 * math.sin(t + 1), 0), elbow_r=(-7.5, 17, 0)), 'shadow', 'shadow', None, 1.0, segs=6)
    return frames('a second shadow', 4, build)


@spirits
def spirit_wraith():
    """Wraith: a torn grey shroud with nobody in it, a deep hood, long bone fingers. Frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        j = pose('floats', hand_l=(6.5, 18 + math.sin(t), -8), elbow_l=(7, 18.6, -2), hand_r=(-6.5, 20 - math.sin(t), -8), elbow_r=(-7, 19, -2))
        ghost(m, 'g', j, 'shroud', None, 'shadow_edge', 1.06, 1.15, .7 * math.sin(t), 5, hood='shroud', hands=False, ragged=11, wide=1.18, head='void')
        for s in (-1, 1):
            m.stud(f'e{s}', (s * 1.35, 30.0, -4.4), .62, 'soul_core')
            h = j['hand_l' if s > 0 else 'hand_r'] * 1.06
            for i in range(4):
                a = h + V((s * (i - 1.5) * .6, 0, 0))
                b = a + V((s * (i - 1.5) * .5, -.6, -3))
                m.limb(f'f{s}{i}', [a, b, b + V((0, -2.6, -1.2))], .42, .22, 'bone', 4, n=2)
            m.skin(f's{s}', [[h + V((math.cos(a) * r, -d + math.sin(a) * r * (1 + d * .12), 1.0 + d * .3)) for a in (i / 8 * TAU for i in range(8))] for r, d in ((1.4, 0), (2.3, 2.6), (2.8, 6))], 'shroud', back='shadow_edge')
    return frames('a Wraith', 4, build)


@spirits
def wraith_inside():
    """A Wraith is in somebody: its grey hood stands off round their head, its cold eyes in front of theirs, its fingers over their shoulders. Worn, frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        grid = []
        for y, r in ((35.4, 1.4), (34.2, 4.6), (30.6, 6.4), (26.6, 6.6), (23.8, 7.4 + .3 * math.sin(t))):
            grid.append([V((-math.sin(a) * r, y, -math.cos(a) * r)) for a in np.linspace(.85, TAU - .85, 12)])
        m.skin('q', grid, 'shadow_edge', closed=False, back='shadow_edge', lap=1.05)
        for s in (-1, 1):
            m.stud(f'e{s}', (s * 2.0, 28.4, -4.6), .85 + .12 * math.sin(t), 'soul_core')
            for i in range(4):
                a = V((s * (4 + i * .9), 25.0, 3))
                m.limb(f'f{s}{i}', [a, a + V((0, .8, -3)), a + V((0, -1.8, -6.2))], .5, .24, 'bone', 4, n=3)
    return frames('somebody else is in there', 4, build)


@spirits
def spirit_lamplighter():
    """Lamplighter: a tall thin figure in a long coat and a high hat, a pole with a lamp over its shoulder, the lights it collected in a cage on its back. Frames walk."""
    def build(m, f):
        t = f / 4 * TAU
        s = math.sin(t)
        j = pose('walks', knee_l=(2, 6.8, -3.4 * s), foot_l=(2, 1.4 + max(0, math.cos(t)), -4.8 * s), knee_r=(-2, 6.8, 3.4 * s), foot_r=(-2, 1.4 + max(0, -math.cos(t)), 4.8 * s), hand_r=(-4.6, 21, -5.4), elbow_r=(-6.6, 18.6, -1), hand_l=(6, 13.4, 2.6 * s), elbow_l=(6, 17.8, 1.6 * s))
        m.doll('d', j, 'gown', 'shadow', 'void', 1.18, coat='gown_in', hat='gown', segs=7)
        for e in (-1, 1):
            m.stud(f'e{e}', (e * 1.5, 33.2, -4.4), .55, 'lamp')
        m.limb('p', [(-4.0, 13, -1), (-5.2, 27, -7), (-6.4, 44, -14)], .5, .42, 'wood_dark', 5, n=2)
        with m.turned(place((-6.4, 43, -14.6), z=5 * s)):
            m.brick('c', (-1.9, -1.2, -1.9), (1.9, -.4, 1.9), 'iron')
            m.brick('b', (-1.9, -6.6, -1.9), (1.9, -6.0, 1.9), 'iron')
            for q in range(4):
                a = polar(q / 4 + .125, 2.2)
                m.brick(f'v{q}', (a[0] - .22, -6.2, a[2] - .22), (a[0] + .22, -.8, a[2] + .22), 'iron')
            ball(m, 'l', (0, -3.6, 0), 1.35, 'lamp', 6, 4)
            m.panel('g', (0, -3.6, .1), (0, 1, 0), (0, 0, -1), 15, 15, '@lamp_glow', '@lamp_glow')
        for q in range(4):
            y = 17 + q * 4.4
            m.ring_of(f'k{q}', (0, y, 6.6), 3.9, .35, .45, 'iron', 8)
        for q in range(7):
            a = q * 2.4 + t * .25
            m.stud(f's{q}', (2.0 * math.sin(a), 18.4 + (q * 1.9), 6.6 + 2.0 * math.cos(a)), .95, 'lamp')
    return frames('a Lamplighter', 4, build)


@spirits
def lights_thrown():
    """All the lights the Lamplighter collected, thrown at once: a cluster of small flames that flies to the front with tails. Frames flicker."""
    def build(m, f):
        t = f / 4 * TAU
        for i in range(12):
            a = i * 2.39996
            r = 1.2 + 4.6 * math.sqrt(i / 12)
            p = V((r * math.cos(a), r * math.sin(a), 3 * math.sin(i * 1.7)))
            m.stud(f's{i}', tuple(p), .9 + .2 * math.sin(t + i), 'lamp')
            m.ray(f'r{i}', p, p + V((0, 0, 9 + 3 * math.sin(t + i * 2))), 1.3, 'lamp_thin', .4, (0, 1, 0), parts=2)
    return frames('all the lights at once', 4, build)


@spirits
def spirit_evil_spirit():
    """Evil Spirit: horns of black bone, a chest that burns crimson from inside, arms to the ground. It serves you as long as it is dark. Larger than a person. Frames breathe."""
    def build(m, f):
        t = f / 4 * TAU
        y = .7 * math.sin(t)
        with m.turned(place((0, 0, 0), size=1.22)):
            rows = [((0, 27 + y, -3), 2.2, 2.0), ((0, 25 + y, -2.4), 7.2, 3.8), ((0, 20 + y, -1.4), 6.6, 4.4), ((0, 14.5, 0), 4.0, 3.2), ((0, 11, .8), 4.6, 3.4), ((0, 5, 3), 3.6, 3.0), ((0, 0, 6), 1.8, 1.6)]
            m.skin('b', [[V(c) + V((-math.sin(a) * rx, 0, -math.cos(a) * rz)) for a in (i / 12 * TAU for i in range(12))] for c, rx, rz in rows], 'shadow', lap=1.06, lap_h=1.06)
            for i in range(5):
                for s in (-1, 1):
                    m.crack(f'c{i}{s}', [(s * .4, 23 - i * 2 + y, -6.2), (s * 3.0, 23.8 - i * 2 + y, -5.7), (s * 5.4, 22.6 - i * 2 + y, -3.8)], 1.3, 'ember' if i % 2 else 'crimson_light', .5)
            wolfish = V((0, 29.5 + y, -6))
            skull(m, 'k', tuple(wolfish), 1.12, 'bone_black', 'void', 14 + 5 * math.sin(t), 'crimson_light')
            for s in (-1, 1):
                m.tube(f'h{s}', through([wolfish + V((s * 2.6, 3.4, 1)), wolfish + V((s * 6.5, 6.5, 2)), wolfish + V((s * 7.2, 12, -1)), wolfish + V((s * 4.2, 15.5, -4))], 6), lambda q: 1.35 * (1 - q) + .15, 'bone_black', 6)
                el, ha = V((s * 11.5, 15 + y, 1)), V((s * 11, 4 + y * .5, -5))
                m.limb(f'a{s}', [(s * 6.4, 24.4 + y, -2.2), el], 2.8, 2.0, 'shadow', 8, n=3)
                m.limb(f'e{s}', [el, ha], 2.1, 1.5, 'shadow', 8, n=3)
                for i in range(4):
                    m.fang(f'n{s}{i}', tuple(ha), (s * (i - 1.2) * .3, -.75, -.8), 6.4, 1.5, 'bone_black')
                for i in range(3):
                    m.fang(f's{s}{i}', (s * (6 + i * 1.6), 26 + y - i * 1.6, -1 + i), (s * .7, 1, .4), 4.5 - i * .6, 1.5, 'bone_black')
            for i in range(9):
                a = i / 9
                m.ray(f'w{i}', polar(a, 3.4, 7) + V((0, 0, 3)), polar(a, 8 + 2 * math.sin(t + i), -1) + V((0, 0, 5)), 4.2, 'shadow_thin', .5, polar(a, 1), parts=2)
    return frames('an Evil Spirit', 4, build)


@spirits
def spirit_intangible_spirit():
    """Intangible Spirit: something of clear ice that is only edges, many arms round an empty middle, cold light where a face would be. Large. Frames turn slowly."""
    def build(m, f):
        t = f / 4 * TAU
        for i in range(9):
            a = i * 2.39996
            y = 6 + i * 4.4
            r = 6.5 * math.sin(math.pi * (i + 1) / 10) + 1.5
            c = V((math.cos(a + t / 9) * r * .5, y, math.sin(a + t / 9) * r * .5))
            d = unit(V((math.cos(a), .5 * math.sin(i * 2), math.sin(a))))
            m.fang(f's{i}', tuple(c - d * 3), d, 12 + 2 * math.sin(i), 6.5 - .3 * i, 'ice_thin', curl=(0, 3, 0))
            m.crack(f'e{i}', [c - d * 3, c + d * 3 + V((0, .4, 0)), c + d * (9 + 2 * math.sin(i)) + V((0, 2.4, 0))], .45, 'frost', .4)
        for i in range(6):                                             # its arms
            a = i / 6 + .03 * math.sin(t + i)
            pts = through([polar(a, 4, 30 - i), polar(a + .06, 14, 33 + 3 * math.sin(t + i)), polar(a + .12, 21, 22 + 2 * math.sin(t + i * 2)), polar(a + .15, 19, 12)], 7)
            m.tube(f'a{i}', pts, lambda q: 1.7 * (1 - q) + .3, 'ice_thin', 6)
            for k in range(3):
                m.fang(f'c{i}{k}', pts[-1], polar(a + (k - 1) * .12, .7, -1), 5, .9, 'ice_solid')
        for q in range(3):
            m.ring_of(f'r{q}', (0, 44 + 1.2 * math.sin(t), -3), 5.6 - q * 1.7, .5, .6, 'frost', 14, (.1 * math.sin(t + q), .12, 1))
        m.stud('h', (0, 44 + 1.2 * math.sin(t), -3), 1.3, 'letter')
    return frames('an Intangible Spirit', 4, build)


@spirits
def mirror_opens():
    """The Intangible Spirit carries you off: an upright sheet of clear ice that opens in cracks, black behind. Frames 0 to 6; 3 blocks high."""
    def build(m, f):
        t = f / 6
        o = ease(.1, .9, t)
        n = 14
        for i in range(n):
            a = i / n * TAU
            b = (i + 1) / n * TAU
            u = lambda q, k: V((-math.sin(q) * 13 * k, 24 + math.cos(q) * 22 * k, 0))
            d = unit(u((a + b) / 2, 1) - V((0, 24, 0)))
            off = d * 7 * o + V((0, 0, -4 * o * (1 if i % 2 else .4)))
            m.slab(f'g{i}', u(a, .56) + off, u(b, .56) + off, 9 * (1 - .4 * o), .7, (0, 0, -1), 'ice' if i % 2 else 'ice_thin', ext=.6)
            m.fang(f'f{i}', tuple(u(a, .98) + off), d, 3 + 4 * (i % 3), 2, 'frost', parts=1)
        for i in range(7):
            v = -1 + 2 * (i + .5) / 7
            w = 12 * math.sqrt(1 - v * v) * (.12 + .88 * o)
            m.slab(f'b{i}', (-w, 24 + v * 20 * (.12 + .88 * o), .9), (w, 24 + v * 20 * (.12 + .88 * o), .9), 5.9 * (.12 + .88 * o), .3, (0, 0, -1), 'void')
    return frames('a way into the Mirror World', 7, build)


@spirits
def spirit_shade():
    """A shade: what rides along when a tooth is empty, and the nameless spirits that wander at night: a small veil with one light in it. Frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        ghost(m, 'g', pose('floats'), 'soul_faint', 'soul_core', 'soul_faint', .8, .9, .9 * math.sin(t), 4, arms=False, ragged=7)
        m.stud('e', (0, 22.4, -3), .7, 'soul_core')
    return frames('a shade', 4, build)


@spirits
def spirit_mud_wrap():
    """The Mud Spirit round you while you move through the ground: a collar of wet mud that carries you along. Worn, frames ooze."""
    def build(m, f):
        t = f / 4 * TAU
        rows = []
        for y, r in ((13, 7.2), (9, 8.6), (4, 11), (0, 15.5)):
            rows.append([V((-math.sin(a) * (r + .8 * math.sin(3 * a + t)), y + 1.6 * math.sin(2 * a + t) * (y > 10), -math.cos(a) * (r * .82 + .8 * math.cos(2 * a - t)))) for a in (i / 14 * TAU for i in range(14))])
        m.skin('b', rows, 'mud', back='mud_wet', lap=1.07, lap_h=1.07)
        for s in (-1, 1):
            m.stud(f'e{s}', (s * 3, 8.4, -7.8), 1.4, 'mud_wet')
            m.stud(f'i{s}', (s * 3, 8.4, -8.8), .7, 'lamp_thin')
        for i in range(10):
            q = (f / 4 + i * .37) % 1
            m.stud(f'd{i}', tuple(polar(i / 10, 8 + 9 * q, 13 * (1 - q) + 7 * math.sin(math.pi * q))), 1.1 * math.sin(math.pi * q) + .05, 'mud_wet')
    return frames('wrapped in mud', 4, build)


# ------------------------------------------------------------------ Requiem

@spirits
def requiem_point():
    """Requiem: a point of light in front of your hand is put out: it burns, bends, is gone, and a ring of stillness runs from it. Frames 0 to 6; 3 it goes out."""
    def build(m, f):
        t = f / 6
        k = 1 - ease(.25, .55, t)
        m.stud('s', (0, 0, 0), 1.5 * k + .05, 'letter')
        m.star('x', (0, 0, -.2), 5.5 * k + .1, 'letter_dim', 4, w=.9 * k + .05, thick=.3)
        q = ease(.4, 1, t)
        w = math.sin(math.pi * q) + .02
        for i in range(2):
            m.loop(f'r{i}', (0, 0, 0), 2 + (12 + 6 * i) * q, 1.2 * w, 'shadow_thin' if i else 'letter_dim', deep=.4 * w + .03, segs=24)
        ball(m, 'b', (0, 0, 0), 2.6 * w + .1, 'shadow_thin', 8, 4)
    return frames('a point of light goes out', 7, build)


@spirits
def requiem_rest():
    """Somebody laid to rest by a Requiem: five candles whose flames are dark stand round their feet, a grey veil hangs from above. Worn, frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        for i in range(5):
            p = polar(i / 5 + .1, 12)
            h = 4 + 1.6 * math.sin(i * 2.1)
            m.limb(f'c{i}', [p, p + V((0, h, 0))], 1.1, 1.0, 'bone', 6, n=1)
            m.limb(f'f{i}', [p + V((0, h, 0)), p + V((.3 * math.sin(t + i), h + 1.6, 0)), p + V((.5 * math.sin(t + i), h + 3.6, 0))], .75, .1, 'shadow', 5, n=3)
            m.stud(f's{i}', tuple(p + V((0, h + .8, 0))), .4, 'letter')
        for i in range(10):
            a = i / 10
            p = polar(a, 7.4, 33)
            m.ray(f'v{i}', p, polar(a, 10 + math.sin(t + i), 12 + 2 * math.sin(i * 2)), 4.0, 'mist', .3, polar(a, 1), parts=3)
        m.ring_of('r', (0, 33.4, 0), 7.4, .4, .6, 'letter_dim', 18)
    return frames('at rest', 4, build)


@spirits
def requiem_ball():
    """Sequence 4: a ball of the deepest darkness in which voices recite: black, with mouths that open in it. 4 blocks wide, scale it up to its 16. Frames glide."""
    def build(m, f):
        t = f / 6 * TAU
        ball(m, 'a', (0, 0, 0), 30, 'void', 18, 9)
        for i in range(18):                                            # threads of dark that come off it (no second shell round it: the game would cut holes into the ball behind it)
            m.ray(f't{i}', polar(i / 18 + f / 6 / 18, 29, 3 * math.sin(i * 2.4)), polar(i / 18 + f / 6 / 18 + .06, 38 + 2 * math.sin(t + i), 9 * math.sin(i * 2.4)), 1.6, 'shadow', .4, parts=2)
        for i in range(12):                                            # pale mouths that say the words
            y = 1 - 2 * (i + .5) / 12
            a = i * 2.39996
            d = V((math.cos(a) * math.sqrt(1 - y * y), y, math.sin(a) * math.sqrt(1 - y * y)))
            o = .35 + .65 * abs(math.sin(t / 2 + i * 1.3))
            with m.turned(front_to(tuple(d * 31), d)):
                m.slab(f'u{i}', (-3.6, 1.0 * o + .3, 0), (3.6, 1.0 * o + .3, 0), .8, .8, (0, 0, -1), 'letter_dim')
                m.slab(f'l{i}', (-3.0, -1.0 * o - .3, 0), (3.0, -1.0 * o - .3, 0), .9, .8, (0, 0, -1), 'letter_dim')
                m.slab(f'i{i}', (-3.0, 0, .1), (3.0, 0, .1), 2.0 * o + .1, .4, (0, 0, -1), 'maw')
        m.ring_of('r', (0, 0, 0), 35, .5, .5, 'letter_dim', 30, (.2, 1, .1))
    return frames('a ball of the deepest darkness', 6, build)


@spirits
def hum():
    """You hum: soft dark rings that open from your breast to the front. Frames glide."""
    def build(m, f):
        for i in range(4):
            q = (i + f / 4) / 4
            k = math.sin(math.pi * q)
            m.loop(f'r{i}', (0, 0, -3 - 20 * q), 2 + 9 * q, .8 * k + .05, 'mist_thick' if i % 2 else 'mist_pale', (0, 0, -1), .4 * k + .05, 18)
    return frames('a requiem', 4, build)


# ------------------------------------------------------------------ Knell

@spirits
def knell_bell():
    """Knell: a bell that nobody can see: black, cracked, a crescent for its crown, swinging once beside its victim. 2 blocks high, hung at the pivot. Frames 0 to 8; at 4 it strikes."""
    def build(m, f):
        a = (0, -14, -26, -10, 24, 14, -6, 3, 0)[f]
        c = (0, -4, -12, -16, 18, 4, -8, 4, 0)[f]
        with m.turned(place((0, 0, 0), z=a)):
            m.ring_of('o', (0, -1.6, 0), 2.0, .8, .9, 'iron', 10, (0, 0, 1))
            lathe(m, 'b', [(2.2, -4), (5.0, -5.2), (6.2, -8.4), (7.0, -14), (8.2, -20), (11.0, -25), (11.6, -27)], 'bone_black', 16, back='void')
            lid(m, 't', (0, -4, 0), 2.4, 'bone_black', segs=10)
            for y, r in ((-6.4, 5.9), (-19.6, 8.4), (-26.4, 11.8)):
                m.ring_of(f'r{int(-y)}', (0, y, 0), r, .5, .7, 'crimson_glow' if y < -20 else 'silver_dark', 20)
            crescent(m, 'm', (0, -13.4, -7.4), 3.2, 1.7, 'crimson_glow', 'crimson_light', .6, up=(-1, .2, 0), span=.56, n=9)
            m.crack('c', [(4.6, -27, -10.6), (5.4, -23, -8.6), (3.8, -20, -7.8), (5.2, -16.5, -6.0)], .9, 'void', .6)
            with m.turned(place((0, -7, 0), z=c)):
                m.limb('s', [(0, 0, 0), (0, -17, 0)], .5, .6, 'iron', 5, n=1)
                ball(m, 'k', (0, -18.6, 0), 2.1, 'silver_dark', 7, 4)
    return frames('a bell that nobody sees', 9, build)


@spirits
def knell_toll():
    """The toll itself: rings of dark and crimson that run through everything, from the bell outward. Frames 0 to 7, 5 blocks at the end."""
    def build(m, f):
        t = f / 7
        for i in range(5):
            q = max(0.0, min(1.0, t * 1.35 - i * .09))
            k = math.sin(math.pi * q) + .02
            tilt = (.22 * math.sin(i * 2.1), 1, .22 * math.cos(i * 1.7))
            m.ring_of(f'r{i}', (0, 0, 0), 3 + 38 * q, 1.0 * k, (2.2 if i % 2 else 1.0) * k, 'shadow_edge' if i % 2 else 'crimson_glow', 28, tilt)
        ball(m, 'b', (0, 0, 0), 2 + 16 * ease(0, .6, t), 'shadow_veil', 12, 6)
    return frames('the toll of a bell', 8, build)


@spirits
def soul_struck():
    """Where the Knell strikes a soul: a pale copy of the one it hits is knocked half out of the body and snaps back. Worn, frames 0 to 6; at 2 it is furthest."""
    def build(m, f):
        k = (0, .7, 1, .75, .4, .15, 0)[f]
        with m.turned(place((3.0 * k, .5, 9 * k), y=9 * k, x=16 * k, about=(0, 0, 0))):
            m.doll('d', pose('hangs', elbow_l=(6 + 2 * k, 18.6 + k, -2 * k), hand_l=(6.5 + 4 * k, 14 + 6 * k, -5 * k), elbow_r=(-6 - 2 * k, 18.6 + k, -2 * k), hand_r=(-6.5 - 4 * k, 14 + 6 * k, -5 * k)), 'soul_dim', 'soul_faint', None, 1.0, segs=6)
            m.stud('s', (0, 20, -3), 1.0 + .6 * k, 'soul_core')
        rays(m, 'r', (0, 20, -4), 10, 1.5, 4 + 9 * k, 1.1 * k + .03, 'letter', seed=5)
    return frames('a soul is struck', 7, build)


@spirits
@looks('g')
def soul_light_out():
    """Sequence 4: the Knell puts out a light in the soul: a small lamp over the breast goes dark, its strongest good effect ends. Frames 0 to 5."""
    def build(m, f):
        t = f / 5
        k = 1 - ease(.1, .7, t)
        m.ring_of('a', (0, 0, 0), 3.4, .5, .5, 'silver_dark', 14, (0, 0, 1))
        m.ring_of('b', (0, 0, 0), 3.4, .5, .5, 'silver_dark', 14, (1, 0, 0))
        ball(m, 'l', (0, 0, 0), 2.0 * k + .15, 'letter', 7, 4)
        ball(m, 'd', (0, 0, 0), 2.6 * (1 - k) + .1, 'shadow', 7, 4)
        for i in range(8):
            d = V((math.cos(i / 8 * TAU), math.sin(i / 8 * TAU), 0))
            m.ray(f'r{i}', d * 4.4, d * (4.6 + 3.4 * k), .9 * k + .04, 'letter_dim', .3, parts=2)
    return frames('a light in the soul goes out', 6, build)


# ------------------------------------------------------------------ teeth

def _tooth(m, name, full, k=1.0, glow='crimson_light', crack=False):
    """A back tooth with a sign cut into it. full: 0 .. 1, how much of a spirit is in it."""
    with m.turned(place((0, 0, 0), size=k)):
        m.skin(name + 'c', [[V((-math.sin(a) * rx * (1 + .1 * math.cos(4 * a)), y, -math.cos(a) * rz * (1 + .1 * math.cos(4 * a)))) for a in (i / 12 * TAU for i in range(12))] for y, rx, rz in ((9.2, 2.9, 2.5), (8.4, 3.7, 3.2), (5.6, 4.0, 3.4), (2.6, 3.4, 2.8), (1.4, 3.1, 2.4))], 'tooth', lap=1.05, lap_h=1.05)
        lid(m, name + 't', (0, 9.1, 0), 3.0, 'tooth', segs=10)
        for s in (-1, 1):
            for q in (-1, 1):
                m.fang(f'{name}u{s}{q}', (s * 2.0, 8.4, q * 1.6), (s * .25, 1, q * .2), 2.2, 2.6, 'tooth', parts=1)
            m.fang(f'{name}r{s}', (s * 1.6, 2.6, 0), (s * .22, -1, 0), 8.0, 3.0, 'tooth_root', curl=(-s * .8, 0, 0))
        crescent(m, name + 'm', (0, 5.2, -3.7), 1.5 + .3 * full, 1.0, glow if full > .5 else 'bone_dark', None, .5, up=(-1, .2, 0), span=.56, n=8)
        if crack:
            m.crack(name + 'k', [(-1.4, 9, -3.2), (-.3, 6.8, -3.8), (-1.6, 4.4, -3.8), (-.6, 1.6, -3.0)], .7, 'void', .6)


@spirits
def tooth():
    """One of your teeth with room for a spirit. Frames: 0 empty, 1 to 4 a spirit moves in it (its sign glows and a small light goes round it)."""
    def build(m, f):
        _tooth(m, 't', 0 if f == 0 else 1)
        t = f / 4 * TAU
        k = 0.02 if f == 0 else 1
        m.stud('s', (5.6 * math.sin(t), 5.5 + 2 * math.cos(t), -5.6 * math.cos(t)), .8 * k, 'soul_core')
        m.ring_of('r', (0, 5.2, 0), 5.8, .3 * k, .4 * k, 'soul_dim', 18, (.2, 1, .1))
    return states('a tooth', 5, build)


@spirits
def teeth_row():
    """A row of your teeth in the air before you while you choose: eight of them in a bow. Turn it to yourself."""
    m = Thing('your teeth')
    for i in range(8):
        a = (i - 3.5) * .062
        p = polar(a, 34) + V((0, 0, 34))
        with m.turned(place((p[0], -.02 * p[0] ** 2, p[2]), y=-a * 360 * .8, z=(i - 3.5) * -3.5)):
            _tooth(m, f't{i}', 1 if i % 3 != 2 else 0, .74)
    m.tube('g', through([polar((i - 4) * .062, 34.4, 10.4) + V((0, -.02 * polar((i - 4) * .062, 34)[0] ** 2, 34)) for i in range(9)], 12), 1.7, 'gum', 7)
    return m


@spirits
def tooth_tap():
    """A tap on a tooth: a ring runs out of it, the spirit in it answers with a light that shoots out to the front. Frames 0 to 5."""
    def build(m, f):
        t = f / 5
        _tooth(m, 't', 1)
        k = math.sin(math.pi * min(1, .15 + .85 * t))
        m.loop('a', (0, 5, -4), 2 + 11 * t, .9 * k, 'letter_dim', deep=.4 * k + .04, segs=20)
        z = -5 - 24 * ease(.2, 1, t)
        m.stud('s', (0, 5, z), 1.8 * k, 'soul_core')
        m.ray('y', (0, 5, z), (0, 5, min(-4, z + 13)), 2.4 * k, 'soul_dim', 1.2 * k, (0, 1, 0), parts=3)
    return frames('a tap on a tooth', 6, build)


@spirits
def tooth_breaks():
    """Break a Tooth: it cracks and bursts. Frames 0 to 6."""
    def build(m, f):
        t = f / 6
        o = ease(.15, 1, t)
        k = 1 - .75 * o
        for i, (x, y, z, w, h) in enumerate(((-2, 7, -1, 2.0, 2.4), (2, 7.4, 1, 2.1, 2.0), (-1.8, 3.6, 1.4, 2.0, 2.0), (1.9, 3.4, -1.2, 1.9, 2.2), (0, 9, 0, 1.6, 1.0), (-1.7, -1.6, 0, 1.0, 3.2), (1.7, -1.4, 0, 1.0, 3.2), (0, 5.4, -2.2, 1.4, 1.8))):
            d = unit(V((x, y - 4.6, z + .3)))
            with m.turned(place(tuple(V((x, y, z)) + d * 17 * o), x=44 * o * math.sin(i * 2.2), z=44 * o * math.cos(i * 1.3), size=k)):
                m.brick(f's{i}', (-w, -h, -w * .8), (w, h, w * .8), 'tooth' if i < 5 or i > 6 else 'tooth_root')
        g = math.sin(math.pi * min(1, .1 + t))
        ball(m, 'g', (0, 5, 0), 1 + 11 * o, 'soul_faint', 10, 5)
        rays(m, 'r', (0, 5, 0), 12, 2, 5 + 16 * o, 1.6 * g + .04, 'crimson_light', seed=7)
    return frames('a tooth breaks', 7, build)


@spirits
def spirit_bursts():
    """The spirit bursts where it stands: a dark ball that throws off rags of soul and light. Frames 0 to 7, 6 blocks wide at the end; the game plays it larger."""
    def build(m, f):
        t = f / 7
        k = math.sin(math.pi * min(1, .12 + .88 * t))
        r = 4 + 38 * ease(0, .8, t)
        ball(m, 'a', (0, 0, 0), r, 'soul_faint', 14, 7)
        ball(m, 'b', (0, 0, 0), r * .62 * (1 - .8 * t) + .5, 'shadow', 12, 6)
        rnd = np.random.RandomState(3)
        for i in range(22):
            d = unit(rnd.rand(3) * 2 - 1)
            side = unit(np.cross(d, (.3, 1, .2)))
            m.ray(f'r{i}', d * r * .5, d * r * (.95 + .4 * rnd.rand()) + side * 5 * t, 5.5 * k * (.5 + .7 * rnd.rand()) + .05, ('soul_dim', 'shadow_edge', 'crimson_glow')[i % 3], .8 * k + .03, side, parts=3)
    return frames('a spirit bursts', 8, build)


@spirits
def seal_spirit():
    """Seal a Spirit: a spirit is drawn out into a spiral that runs into your mouth: 1 block long to the front, from you to it. Frames glide toward you."""
    def build(m, f):
        t = f / 6 * TAU
        for s in range(3):
            pts = [V((math.cos(z * 3.1 + s * TAU / 3 + t) * (3.6 * z ** 1.4 + .15), math.sin(z * 3.1 + s * TAU / 3 + t) * (3.6 * z ** 1.4 + .15), -16 * z)) for z in np.linspace(0, 1, 10)]
            m.tube(f't{s}', pts, lambda q: .2 + .8 * q, 'soul_dim' if s else 'soul', 5, ends=False)
        for i in range(5):
            q = 1 - ((i + f / 6) / 5)
            a = q * 3.1 + i * 2 + t
            r = 3.6 * q ** 1.4
            m.stud(f's{i}', (math.cos(a) * r, math.sin(a) * r, -16 * q), .25 + .5 * q, 'soul_core')
    return frames('a spirit is drawn in', 6, build)


# ------------------------------------------------------------------ the Wild Hunt

@spirits
def hunt_rider():
    """The Wild Hunt: a rider without a face on a black horse, a spear in its hand, its cloak a piece of the night. Life size, looking to the front. Frames gallop in a ring."""
    def build(m, f):
        t = f / 6
        horse(m, 'h', t, k=1.0, seed=2)
        a = t * TAU
        up = 1.4 * math.sin(a)
        with m.turned(place((0, up, 0))):
            hand = rider(m, 'r', a, 'shadow', 'shadow_edge', cloak='gown', head='void', raise_=.55)
            for s in (-1, 1):
                m.stud(f'e{s}', (s * 1.4, 43.2, -5.4), .6, 'soul_core')
                m.fang(f'k{s}', (s * 2.6, 46, -1.6), (s * .5, 1, .1), 8, 1.4, 'bone_black', curl=(-s * 1.6, 0, -1))
            m.limb('p', [hand + V((0, -5, 14)), hand, hand + V((0, 4, -22))], .5, .45, 'bone_black', 5, n=2)
            m.fang('t', tuple(hand + V((0, 4, -22))), (0, .17, -1), 8, 2.4, 'silver_dark', thick=.4)
    return frames('a rider of the Wild Hunt', 6, build)


@spirits
def hunt_hound():
    """A hound of the Wild Hunt: lean, black, all ribs and teeth, running to the front. Frames run in a ring."""
    def build(m, f):
        t = f / 6
        a = t * TAU
        y = 13.5 + 1.2 * math.sin(a)
        body(m, 'b', [(0, y + 1.6, -9, 2.4, 3.2), (0, y, -5, 3.4, 4.4), (0, y, 0, 2.7, 3.4), (0, y + .8, 5, 2.3, 2.6), (0, y + .6, 9, 2.6, 3.0)], 'fur', 9)
        for i in range(5):
            for s in (-1, 1):
                m.tube(f'r{i}{s}', through([(s * .6, y + 4.2, -7 + i * 1.9), (s * 3.6, y + 1, -6.6 + i * 1.9), (s * 2.0, y - 3.4, -7 + i * 1.9)], 3), .35, 'bone_dark', 4)
        m.limb('n', [(0, y + 2, -8), (0, y + 5.2, -13)], 2.9, 2.4, 'fur', 8, n=2)
        wolf_head(m, 'h', (0, y + 6.4, -15.4), .78, WOLF, 24 + 8 * math.sin(a), 1.1, 'slit', .35, (4, 0, 0), ruff=False, seed=4)
        for i, (z, h) in enumerate(wolf_run(t, 4)):
            fore, s = i < 2, -1 if i % 2 == 0 else 1
            hip = (s * 2.5, y + .5, -6.5 if fore else 8.0)
            beast_leg(m, f'l{i}', hip, (s * 2.7, h * 6, hip[2] - z * 8.5), .72, WOLF, fore, .9, 30 * h)
        tail(m, 'q', [(0, y + 2, 9.5), (0, y + 3.6, 14), (0, y + 2 + math.sin(a), 20)], 1.5, WOLF, 5, 3, 8)
    return frames('a hound of the Wild Hunt', 6, build)


@spirits
def hunt_wind():
    """The cold wind that rides ahead: torn strips of dark and mist in a lane, 5 blocks wide and 3 long, blowing to the front. Frames glide."""
    def build(m, f):
        rnd = np.random.RandomState(14)
        for i in range(34):
            q = (rnd.rand() + f / 6) % 1
            x, y = (rnd.rand() - .5) * 78, 2 + 40 * rnd.rand() ** 1.4
            z = 26 - 60 * q
            k = math.sin(math.pi * q)
            long = 10 + 18 * rnd.rand()
            w = 1.2 + 3 * rnd.rand()
            m.ray(f'r{i}', (x, y, z), (x + 3 * math.sin(i), y + 2.5 * math.sin(i * 2), z + long), w * k + .05, ('shadow_thin', 'mist', 'shadow_edge', 'soul_faint')[i % 4], .4, (0, 1, 0) if i % 2 else (1, 0, 0), parts=2)
    return frames('a cold wind', 6, build)


@spirits
def hunt_horn():
    """The horn of the Wild Hunt, and the call that opens out of it to the front. Frames 0 to 6."""
    def build(m, f):
        t = f / 6
        line = through([(0, 0, 3), (0, -3.4, .5), (0, -3.6, -4), (0, .4, -8), (0, 5, -10)], 9)
        m.tube('h', line, lambda q: .6 + 2.8 * q ** 1.6, 'bone_black', 8, ends=False)
        for i in (2, 5, 8):
            m.ring_of(f'b{i}', tuple(line[i]), .8 + 2.9 * (i / 9) ** 1.6, .4, .9, 'silver_dark', 10, tuple(unit(line[min(9, i + 1)] - line[i - 1])))
        way = unit(V((0, .72, -.6)))
        for i in range(4):
            q = max(0.0, min(1.0, 1.3 * t - i * .1))
            k = math.sin(math.pi * q) + .02
            m.ring_of(f'r{i}', tuple(line[-1] + way * 22 * q), 3.2 + 10 * q, .6 * k, .9 * k, 'mist_pale' if i % 2 else 'crimson_glow', 20, tuple(way))
    return frames('the horn of the hunt', 7, build)


# ------------------------------------------------------------------ the eight bloodlines

BLOOD = {
    'evernight': ('Evernight', 'crimson_glow', 'crimson_light'),
    'death': ('Death', 'bone', 'soul_core'),
    'eternal_blazing_sun': ('the Eternal Blazing Sun', 'sun_light', 'sun_light'),
    'lord_of_storms': ('the Lord of Storms', 'storm_light', 'bolt'),
    'god_of_knowledge': ('the God of Knowledge', 'brass', 'letter'),
    'god_of_steam': ('the God of Steam', 'brass', 'iron_edge'),
    'earth_mother': ('the Earth Mother', 'green_dark', 'dusk'),
    'god_of_combat': ('the God of Combat', 'dusk', 'silver_bright'),
}


def blood_sign(m, name, god, r=6.0, thick=1.0):
    """The sign of a god's blood, r = half its height, facing the front."""
    _, a, b = BLOOD[god]
    d = lambda ang, k=1.0: V((math.sin(ang) * r * k, math.cos(ang) * r * k, 0))
    if god == 'evernight':
        crescent(m, name + 'c', (0, 0, 0), r * .7, r * .5, a, b, thick, up=(-1, .15, 0), span=.62, n=12)
        for i in range(3):
            m.stud(f'{name}s{i}', (-r * (.05 + .3 * i), r * (.35 - .35 * i), 0), r * .1, b)
    elif god == 'death':
        skull(m, name + 'k', (0, 0, 0), r / 5.2, a, 'void', 8, b)
        for s in (-1, 1):
            m.leaf(f'{name}f{s}', (s * r * .5, r * .3, r * .3), (s * r * 1.2, r * 1.0, r * .3), r * .4, (0, 0, -1), '@feather_pale', bend=.2)
    elif god == 'eternal_blazing_sun':
        m.disc(name + 'd', (0, 0, 0), r * .5, a, segs=12)
        for i in range(12):
            m.ray(f'{name}r{i}', d(i / 12 * TAU, .58), d(i / 12 * TAU, 1.0 if i % 2 else .82), r * .22, a, thick * .6, parts=2)
    elif god == 'lord_of_storms':
        m.outline(name + 'b', [(r * .15, r, 0), (-r * .3, r * .1, 0), (r * .1, r * .1, 0), (-r * .2, -r, 0)], r * .2, thick, b)
        for s in (-1, 1):
            m.loop(f'{name}w{s}', (s * r * .42, -r * .3, .2), r * .42, r * .13, a, deep=thick * .7, segs=12, a0=.0, a1=.7)
    elif god == 'god_of_knowledge':
        eye(m, name + 'e', (0, r * .3, 0), r * 1.5, .9, h=r * .8, iris='@iris_sky', cols=8, lashes=0, brow=.6, rim=a)
        for s in (-1, 1):
            m.slab(f'{name}p{s}', (0, -r * .75, 0), (s * r * .85, -r * .45, 0), r * .6, thick * .6, (0, 0, -1), 'paper')
            m.slab(f'{name}q{s}', (0, -r * 1.05, 0), (s * r * .88, -r * .76, 0), r * .12, thick, (0, 0, -1), a)
    elif god == 'god_of_steam':
        m.loop(name + 'g', (0, 0, 0), r * .62, r * .26, a, deep=thick, segs=16)
        for i in range(8):
            p = d(i / 8 * TAU, .84)
            m.slab(f'{name}t{i}', p * .92, p * 1.16, r * .24, thick, (0, 0, -1), a)
        for i in range(3):
            m.slab(f'{name}s{i}', d(i / 3 * TAU, .06), d(i / 3 * TAU, .58), r * .16, thick * .8, (0, 0, -1), b)
    elif god == 'earth_mother':
        m.limb(name + 's', [(0, -r, 0), (0, r * .5, 0)], r * .09, r * .06, a, 5, n=2)
        for i in range(4):
            for s in (-1, 1):
                p = V((0, -r * .1 + i * r * .25, 0))
                m.leaf(f'{name}l{i}{s}', p, p + V((s * r * .42, r * .36, -.2)), r * .24, (0, 0, -1), b, bend=.2)
        m.fang(name + 't', (0, r * .5, 0), (0, 1, 0), r * .5, r * .26, b)
        for s in (-1, 1):
            m.leaf(f'{name}g{s}', (0, -r * .8, 0), (s * r * .7, -r * .3, 0), r * .3, (0, 0, -1), a, bend=.3)
    else:
        for i in range(6):
            v = (i + .5) / 6
            w = r * .8 * math.sqrt(1 - v * v)
            m.slab(f'{name}h{i}', (-w, r * .8 * v - r * .1, .4), (w, r * .8 * v - r * .1, .4), r * .15, thick * .5, (0, 0, -1), a)
        m.slab(name + 'b', (0, r, 0), (0, -r * .6, 0), r * .22, thick, (0, 0, -1), b)
        m.fang(name + 'p', (0, -r * .6, 0), (0, -1, 0), r * .4, r * .3, b, thick=.5)
        m.slab(name + 'g', (-r * .45, r * .45, 0), (r * .45, r * .45, 0), r * .14, thick * 1.2, (0, 0, -1), 'brass')


for _g, (_n, _a, _b) in BLOOD.items():
    def _blood(g=_g):
        m = Thing(f'the blood of {g}')
        blood_sign(m, 's', g)
        return m
    add(spirits, 'blood_' + _g, _blood, f'The sign of the blood of {_n}, over your hand when you use your Bloodline. Let it turn or face whoever looks.')


@spirits
def blood_beam():
    """Blood of the Eternal Blazing Sun: one beam of clean light, 1 block long to the front. Frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        for i, (r, look) in enumerate(((1.0, 'white_light'), (1.9 + .15 * math.sin(t), 'sun_light'), (3.1 + .25 * math.cos(t), 'sun_thin'))):
            m.tube(f'b{i}', [(0, 0, 0), (0, 0, -8), (0, 0, -16)], r, look, 8, ends=False)
        for i in range(4):
            a = i / 4 * TAU + t / 4
            m.slab(f's{i}', (math.cos(a) * 3.4, math.sin(a) * 3.4, 0), (math.cos(a + 1) * 3.4, math.sin(a + 1) * 3.4, -16), .4, .4, (math.cos(a), math.sin(a), 0), 'sun_light')
    return frames('a beam of clean light', 4, build)


@spirits
def blood_bolt():
    """Blood of the Lord of Storms: lightning that only strikes what has no body, 1 block long to the front. States: 4 pictures that jump."""
    def build(m, f):
        rnd = np.random.RandomState(30 + f)
        pts = [V((0, 0, 0))] + [V(((rnd.rand() - .5) * 4.6, (rnd.rand() - .5) * 4.6, -16 * q / 6)) for q in range(1, 6)] + [V((0, 0, -16))]
        for q in range(6):
            m.slab(f'c{q}', pts[q], pts[q + 1], .7, .7, (0, 1, 0), 'bolt', ext=.1)
            m.slab(f'g{q}', pts[q], pts[q + 1], 1.7, 1.7, (0, 1, 0), 'bolt_thin', ext=.1)
        for q in (1, 3, 4):
            e = pts[q] + V(((rnd.rand() - .5) * 9, (rnd.rand() - .5) * 9, -3))
            m.ray(f'b{q}', pts[q], e, .9, 'bolt', .5, (0, 1, 0), parts=2)
    return states('lightning for spirits', 4, build)


@spirits
def blood_name():
    """Blood of the God of Knowledge: the name of a spirit is read: a strip of parchment that unrolls over it, an open eye above. Frames 0 to 6, then it stays."""
    def build(m, f):
        t = ease(0, 1, f / 6)
        w = 1.2 + 11 * t
        m.slab('p', (-w, 4, 0), (w, 4, 0), 4.6, .4, (0, 0, -1), 'paper')
        for s in (-1, 1):
            m.limb(f'r{s}', [(s * w, 1.2, -.2), (s * w, 6.8, -.2)], 1.0, 1.0, 'paper', 7, n=1)
            m.stud(f'k{s}', (s * w, 7.4, -.2), .7, 'brass')
        for i in range(9):
            x = (4 - i) * 2.3
            on = ease(i * .08, i * .08 + .3, t)
            m.slab(f'l{i}', (x - .7, 4 + .8 * math.sin(i * 2.1), -.45), (x + .7, 4 + 1.1 * math.cos(i * 1.7), -.45), .5 * on + .03, .2, (0, 0, -1), 'ink')
            m.slab(f'q{i}', (x, 4 - 1.4 * on - .05, -.45), (x + .3 * math.sin(i), 4 + 1.4 * on + .05, -.45), .4 * on + .03, .2, (0, 0, -1), 'ink')
        eye(m, 'e', (0, 10.4, 0), 7, .05 + .9 * ease(.4, 1, t), h=3.8, iris='@iris_sky', cols=8, lashes=5, brow=.8, rim='brass')
    return frames('a name is read', 7, build)


@spirits
def blood_nail():
    """Blood of the God of Steam: an iron nail with a spirit in it is driven into the thing in your hand. Frames 0 to 5; at 2 the blow."""
    def build(m, f):
        y = (6, 5, 0, .2, 0, 0)[f]
        k = (0.02, .02, 1, .7, .35, .1)[f]
        m.limb('n', [(0, y + 8, 0), (0, y - 3, 0)], .8, .2, 'iron_edge', 5, n=2)
        m.brick('h', (-1.7, y + 7.6, -1.7), (1.7, y + 8.8, 1.7), 'iron_edge')
        m.helix('s', 1.3, y - 1, y + 7, 2.5, .5, 'soul_core', 12, start=f / 6)
        for i in range(10):
            d = polar(i / 10, 1, .5 + .3 * math.sin(i * 2))
            m.ray(f'r{i}', d * 1.5, d * (3 + 8 * (1 - k * .4)), 1.1 * k + .02, 'ember' if i % 2 else 'lamp', .3, polar(i / 10 + .25, 1), parts=2)
        m.loop('c', (0, -.4, 0), 2 + 8 * (1 - k), .8 * k + .02, 'storm_light', (0, 1, 0), .3, 16)
    return frames('a spirit is nailed in', 6, build)


@spirits
def blood_roots():
    """Blood of the Earth Mother: roots hold something that has no body. Worn, frames 0 to 5 they grow, 5 to 8 they hold and breathe."""
    def build(m, f):
        t = ease(0, 1, f / 5)
        sway = math.sin((f - 5) / 4 * TAU) * .25 if f > 5 else 0
        for i in range(8):
            a = i / 8
            e = 1 if i % 2 else -1
            top = 14 + 13 * ((i * 5 % 8) / 8)
            pts = []
            for q in range(7):
                s = q / 6 * (.06 + .94 * t)
                r = 13 * (1 - s) ** 1.6 + 5.6 + sway
                pts.append(polar(a + e * s * .75, r, top * s))
            m.tube(f'r{i}', through(pts, 9), lambda q: 1.5 * (1 - q) + .25, 'bark', 6)
            for q in (3, 5):
                m.leaf(f'l{i}{q}', pts[q], pts[q] + polar(a + e * .1, 3.2 * t + .1, 1.6 * t), 1.6 * t + .05, (0, 1, .2), 'green_dark', bend=.4)
    return frames('roots for what has no body', 9, build)


@spirits
def blood_hand():
    """Blood of the God of Combat: dusk light round your fist and your weapon: they strike spirits as if they were flesh. At the hand, frames flicker."""
    def build(m, f):
        t = f / 4 * TAU
        for i in range(10):
            a = i / 10 * TAU
            d = V((math.cos(a), math.sin(a), 0))
            m.ray(f'r{i}', d * 2.6 + V((0, 0, 3)), d * (3.6 + .8 * math.sin(t + i * 2)) + V((0, 0, -7 - 3 * math.sin(t + i))), 1.8, 'dusk_thin' if i % 2 else 'dusk', .4, d, parts=3)
        for q in range(2):
            m.ring_of(f'o{q}', (0, 0, 3 - q * 4), 3.2 + .2 * math.sin(t + q), .4, .8, 'dusk', 14, (0, 0, 1))
    return frames('a hand of the dusk', 4, build)


@spirits
def blood_collar():
    """Blood of Death: a spirit serves you: a collar of small bones with one cold light, round its neck. Worn, frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        for i in range(14):
            a = i / 14
            p = polar(a, 5.6, 24.4 - .9 * math.cos(a * TAU))
            m.slab(f'b{i}', p - V((0, 1.2, 0)), p + V((0, 1.2, 0)), .9, .7, polar(a, 1), 'bone')
            m.stud(f'k{i}', tuple(p + V((0, 1.3, 0))), .6, 'bone')
        m.stud('l', (0, 21.6, -6.2), 1.1 + .15 * math.sin(t), 'soul_core')
        m.fang('f', (0, 21, -6), (0, -1, -.1), 3.4, 1.2, 'bone_black')
    return frames('it serves Death', 4, build)


# ------------------------------------------------------------------ Commander of Spirits

@spirits
def commander():
    """Commander of Spirits: a ring of eyes round you that are shut, and open all together. Frames 0 to 8; at 4 they open. 6 blocks wide."""
    def build(m, f):
        o = (0, 0, 0, .15, .8, 1, 1, 1, 1)[f]
        k = (.3, .55, .8, .95, 1, 1, 1, 1, 1)[f]
        for i in range(10):
            a = i / 10 + f * .006
            p = polar(a, 46 * k, 26 + 6 * math.sin(i * 2.6))
            eye(m, f'e{i}', tuple(p), 13 if i % 2 else 9, o, (.4 * math.sin(i + f), 0), iris='@iris_slit', cols=8, lashes=5, brow=1.0, normal=polar(a, 1), rim='crimson_light')
        m.ring_of('r', (0, .6, 0), 46 * k, 1.2, .4, 'crimson_glow', 40)
    return frames('they open their eyes', 9, build)


@spirits
def commanded():
    """Over a spirit that is yours: a small crown of shadow with an open eye in it. Frame 0 it sleeps, 1 to 4 it is awake and yours."""
    def build(m, f):
        t = f / 4 * TAU
        for i in range(9):
            a = i / 9
            p = polar(a, 5)
            m.fang(f'c{i}', tuple(p), polar(a, .3, 1), 5.4 if i % 3 == 0 else 3.4, 2.2, 'shadow', parts=2)
        m.ring_of('r', (0, 0, 0), 5, 1.0, 1.2, 'crimson_glow' if f else 'shadow_edge', 16)
        eye(m, 'e', (0, 2.6, -5.2), 5.6, 0 if f == 0 else .9 + .1 * math.sin(t), h=3.2, iris='@iris_slit', cols=8, lashes=0, brow=.9, rim='crimson_light')
    return states('a spirit that is yours', 5, build)


# ------------------------------------------------------------------ Call the Spirit Out

@spirits
def spirit_out():
    """Call the Spirit Out: the Spirit Body of an enemy is pulled out of it, to the front. As big as a person; frames 0 to 8, at 8 it stands a block and a half beside its body."""
    def build(m, f):
        t = ease(0, 1, f / 8)
        z = -24 * t
        lean = 24 * math.sin(math.pi * t)
        with m.turned(place((0, 1.5 * t, z), x=-lean)):
            ghost(m, 'g', pose('hangs', head=(0, 27.2, -2.6)), 'soul', 'soul_core', 'soul_dim', 1.0, 1.0, .5 * math.sin(f), 6, face='@fear_mirror')
        for i in range(9):                                             # the threads by which it still hangs
            y = 6 + i * 2.8
            x = 3.4 * math.sin(i * 2.2)
            m.slab(f't{i}', (x, y, -2), (x * .8, y + 1.5 * t - .4 * lean * .1, z + 1 - .05), .45 * (1 - .7 * t) + .05, .3, (0, 1, 0), 'letter_dim')
    return frames('a spirit is called out', 9, build)


@spirits
def spirit_alone():
    """The Spirit Body beside its own body: it can do nothing, it only looks. Frames tremble."""
    def build(m, f):
        ghost(m, 'g', pose('hangs', head=(.4 * math.sin(f * 2), 27.4, -1.8)), 'soul', 'soul_core', 'soul_dim', 1.0, 1.0, .4 * math.sin(f / 4 * TAU), 6, face='@fear_mirror')
    return frames('a spirit without its body', 4, build)


@spirits
def empty_body():
    """A body with nobody in it: a black hollow in its breast from which grey threads run out, its head hangs. Worn, frames glide."""
    def build(m, f):
        t = f / 4 * TAU
        m.disc('h', (0, 19.5, -3.0), 3.4, 'void', segs=12)
        m.loop('r', (0, 19.5, -3.1), 3.6, .7, 'letter_dim', deep=.6, segs=14)
        for i in range(7):
            a = i / 7 * TAU
            p = V((math.cos(a) * 3.4, 19.5 + math.sin(a) * 3.4, -3.2))
            m.ray(f't{i}', p, p + V((math.cos(a) * 3 + math.sin(t + i), math.sin(a) * 2 - 5, -5 - 2 * math.sin(t + i))), .8, 'mist_pale', .3, parts=3)
        for s in (-1, 1):
            m.stud(f'e{s}', (s * 2, 28.4, -4.3), .95, 'void')
    return frames('a body with nobody in it', 4, build)
