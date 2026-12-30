"""The Darkness pathway's building set: ../pathway_kit.py (read its first lines) with this folder's names. What more than one shelf needs is in
common.py (water, moons, eyes, crescents, souls, signs) and in ../creature_kit.py (fur, wolves, claws, hair: for any Pathway)."""
import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))

from pathway_kit import *  # noqa: E402,F401,F403
from pathway_kit import _kit  # noqa: E402,F401
from pathway_kit import setup  # noqa: E402

setup('darkness_pathway', 'Darkness pathway', {
    'signs': 'Everywhere: the five signs, the emblem, the marks',
    'water': 'The Tide: black water on a body, on the ground, in waves',
    'night': 'Key 1: Night',
    'poems': 'Key 2: Midnight Poems',
    'dreams': 'Key 3: Dreams',
    'spirits': 'Key 4: Spirits',
    'concealment': 'Key 5: Concealment',
    'misfortune': 'Key 6: Misfortune',
    'horror': 'Key 7: Horror',
    'fears': 'Key 7: what steps out of the dark',
    'forms': 'The Mythical Forms',
}, dim=True)

# the five authorities: (name, colour), in the order of the keys. The game's copy is Authority.java.
AUTHORITIES = (('darkness', 'E61D37'), ('spirit', 'E4DCEB'), ('concealment', '8B8E98'), ('misfortune', '8E3A5C'), ('horror', 'FF6B5E'))
NAMES = tuple(name for name, _ in AUTHORITIES)
WATER, CRIMSON, SILVER, PENCIL = '08080D', 'E61D37', 'C9CEDB', '8B8E98'
