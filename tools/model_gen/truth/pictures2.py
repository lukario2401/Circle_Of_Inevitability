"""The symbols the second third's icons and models share: an Overseer's Words of Order.

A word is fn(p), drawn on a Pen in a 16x16 square (pictures.py). Its small icon (icons2.py) and its solid model (models2.words)
both come from it. To add one: a function here and its line in WORDS.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from pictures import BLACK, PALE, WHITE  # noqa: E402


def word_halt(p):
    """Two posts and the bar that falls between them."""
    p.rect(3, 2, 5.4, 14, WHITE)
    p.rect(10.6, 2, 13, 14, WHITE)
    p.rect(1.4, 6.4, 14.6, 9.4, PALE)


def word_silence(p):
    """A mouth sewn shut."""
    p.poly([(1, 8), (4.6, 3.6), (8, 5), (11.4, 3.6), (15, 8), (11, 12.6), (5, 12.6)], PALE)
    p.poly([(1, 8), (4.6, 3.6), (8, 5), (11.4, 3.6), (15, 8)], WHITE)
    p.rect(3, 7.6, 13, 8.8, BLACK)
    for x in (4.4, 7.5, 10.6):
        p.rect(x, 5.6, x + 1.1, 11, BLACK)


def word_exile(p):
    """An open ring and what is thrown out of it."""
    p.arc(1.2, 3.6, 12, 14.4, 0, 270, PALE, 2)
    p.line([(6, 9.6), (12, 3.6)], WHITE, 2)
    p.poly([(8.4, 1.4), (14.6, 1.4), (14.6, 7.6)], WHITE)


def word_release(p):
    """A lock standing open."""
    p.arc(5.4, .8, 13.4, 9.4, 180, 360, WHITE, 1.8)
    p.rect(5.4, 5, 7.2, 8, WHITE)
    p.rect(2.4, 7.6, 10.6, 14.4, PALE)
    p.rect(5.6, 9.6, 7.4, 12.6, BLACK)


WORDS = {'word_halt': word_halt, 'word_silence': word_silence, 'word_exile': word_exile, 'word_release': word_release}
