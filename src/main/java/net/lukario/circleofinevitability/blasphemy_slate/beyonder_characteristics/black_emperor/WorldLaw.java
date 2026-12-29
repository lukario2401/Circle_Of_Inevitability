package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

/**
 * The laws of the world a Black Emperor finds a loophole in, each with its Sequence and its switch in the config (Config makes one for every
 * constant here). What a loophole does is in WorldLoopholes: ask WorldLoopholes.finds(player, WorldLaw.X) wherever the game asks the law.
 */
public enum WorldLaw {
    TOO_EXPENSIVE(9, "An anvil never refuses a Black Emperor and never asks for more than 30 levels."),
    RIGHT_TOOL(8, "The fist of a Black Emperor of Sequence 8 mines like an iron tool, from Sequence 5 like a diamond one."),
    SOLD_OUT(7, "A trader always has one more for a Black Emperor of Sequence 7, for one emerald more each time."),
    EXCLUSIVE(6, "On the anvil of a Black Emperor of Sequence 6 enchantments do not exclude each other."),
    BEDTIME(5, "A Black Emperor of Sequence 5 sleeps whenever and wherever they like."),
    FALLING(4, "A Black Emperor of Sequence 4 takes no damage from falls."),
    TOTEM_IN_HAND(3, "A Totem of Undying works from any pocket of a Black Emperor of Sequence 3."),
    DEATH_TAKES(2, "A Black Emperor of Sequence 2 keeps their things and half of their levels when they die."),
    ELEMENTS(1, "Whoever is a Black Emperor of Sequence 1 falls out of the world at the bottom and in at the top. Fire, water, cold and hunger do not hurt them."),
    FOR_EVERYONE(0, "No zone or enclosure of an enemy holds for a Black Emperor of Sequence 0. Between two of Sequence 0 a coin decides.");

    public final int sequence;
    public final String comment;
    /** Its switch, as the config says. */
    public volatile boolean on = true;

    WorldLaw(int sequence, String comment) {
        this.sequence = sequence;
        this.comment = comment;
    }

    /** blackEmperorLoopholeTooExpensive... */
    public String configName() {
        StringBuilder name = new StringBuilder("blackEmperorLoophole");
        for (String part : name().split("_")) name.append(part.charAt(0)).append(part.substring(1).toLowerCase(java.util.Locale.ROOT));
        return name.toString();
    }
}
