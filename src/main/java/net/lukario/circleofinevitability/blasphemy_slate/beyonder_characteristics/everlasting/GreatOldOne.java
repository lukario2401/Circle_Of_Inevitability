package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

/**
 * One of the Great Old Ones a Messenger of God can carry a letter for, and whose thought an Attendant can borrow. The list and what
 * each does are in GreatOldOnes; 'icon' is its sigil under textures/gui.
 */
record GreatOldOne(String id, String name, int rgb, String letter, String thought) {
    String icon() { return EverlastingFx.SMALL + "sigil_" + id; }
}
