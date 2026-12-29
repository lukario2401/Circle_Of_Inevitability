"""The Door pathway's building set: ../pathway_kit.py (read its first lines) with this folder's names. What only Doors need is in common.py:
door(...), keyhole(...), key(...), sign(...), worm(...), hinge(...)."""
import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))

from pathway_kit import *  # noqa: E402,F401,F403
from pathway_kit import _kit  # noqa: E402,F401
from pathway_kit import setup  # noqa: E402

setup('door_pathway', 'Door pathway', {
    'doors': 'Key 1 and everywhere: Doors, the Keyhole, the Slam',
    'locks': 'The seven locks over an enemy and the seven authorities',
    'tricks': 'Key 2: the Magician\'s tricks and Acts',
    'position': 'Key 3: Position',
    'replication': 'Key 4: Replication',
    'space': 'Key 5: Space',
    'concealment': 'Key 6: Concealment and Conceptualization',
    'seals': 'Key 7: Seals',
    'forms': 'The Mythical Forms',
})

# the seven authorities: (name, colour, how it is called), in the order of the keys. The game's copy is Authority.java.
AUTHORITIES = (('door', 'D9A441'), ('position', '4FD1E8'), ('replication', 'F3E6C4'), ('space', '8E6BFF'), ('concealment', '4A4CA8'),
               ('conceptualization', 'F08FC0'), ('seals', 'A9BBD6'))
NAMES = tuple(name for name, _ in AUTHORITIES)
NIGHT, STAR, BRASS = '12163A', 'DCE6FF', 'B98F45'
