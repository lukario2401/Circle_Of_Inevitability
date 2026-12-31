"""The Fool pathway's building set: ../pathway_kit.py (read its first lines) with this folder's names. What more than one shelf needs is in common.py
(cards, eyes, paper people, worms, curtains, seams, signs) and in ../creature_kit.py (beasts, for any Pathway)."""
import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))

from pathway_kit import *  # noqa: E402,F401,F403
from pathway_kit import _kit  # noqa: E402,F401
from pathway_kit import setup  # noqa: E402

setup('fool_pathway', 'Fool pathway', {
    'signs': 'Everywhere: the nine signs, the emblem, the five eyes, the lines round a Lie',
    'cards': 'Key 1: the tarot deck, and how each card comes true',
    'fate': 'Key 1: Destiny and the Spirit World',
    'paper': 'Key 2: daggers, figurines, confetti',
    'lies': 'Key 2: Fooling, everything you can paint, thoughts, Reveal',
    'graft': 'Key 3: Grafting, the Air Bullet, flames, ideas',
    'star': 'Key 3: the Star',
    'faces': 'Key 4: Shapeshifting, and what a place can become',
    'threads': 'Key 5: Puppetry',
    'miracles': 'Key 6: worms, wishes, and what the least likely thing looks like',
    'kingdom': 'Key 6: the Curtain and the palace behind it',
    'history': 'Key 7: History, the fog and the scenes',
    'forms': 'The Mythical Forms',
}, dim=True)

# the nine authorities: (name, colour), in the order of the keys. The game's copy is Authority.java.
AUTHORITIES = (('destiny', 'C9A227'), ('spirit_world', '4FB9C4'), ('fooling', 'C9343A'), ('grafting', 'C08A5A'), ('shapeshifting', 'E3BFA0'),
               ('puppetry', '7D7592'), ('mysteries', '6C4B8E'), ('miracles', 'F4EFE0'), ('history', 'B9BCC4'))
NAMES = tuple(name for name, _ in AUTHORITIES)
FOG, BLACK, YELLOW, PAPER, RED = 'B9BCC4', '15131A', 'C9A227', 'EFE6D2', 'B3272D'

# the 22 cards of the Major Arcana: (name, roman number, the title on it), in their own order. The game's copy is CardsFx.Card.
ARCANA = (('the_fool', '0', 'THE FOOL'), ('the_magician', 'I', 'THE MAGICIAN'), ('the_high_priestess', 'II', 'HIGH PRIESTESS'), ('the_empress', 'III', 'THE EMPRESS'),
          ('the_emperor', 'IV', 'THE EMPEROR'), ('the_hierophant', 'V', 'HIEROPHANT'), ('the_lovers', 'VI', 'THE LOVERS'), ('the_chariot', 'VII', 'THE CHARIOT'),
          ('strength', 'VIII', 'STRENGTH'), ('the_hermit', 'IX', 'THE HERMIT'), ('wheel_of_fortune', 'X', 'FORTUNE'), ('justice', 'XI', 'JUSTICE'),
          ('the_hanged_man', 'XII', 'HANGED MAN'), ('death', 'XIII', 'DEATH'), ('temperance', 'XIV', 'TEMPERANCE'), ('the_devil', 'XV', 'THE DEVIL'),
          ('the_tower', 'XVI', 'THE TOWER'), ('the_star', 'XVII', 'THE STAR'), ('the_moon', 'XVIII', 'THE MOON'), ('the_sun', 'XIX', 'THE SUN'),
          ('judgement', 'XX', 'JUDGEMENT'), ('the_world', 'XXI', 'THE WORLD'))
