package net.lukario.circleofinevitability.item.artifacts.demands;

/**
 * One task given to a player (Demands.give): an order ("Jump 3 times", "Stand still for 4 seconds") or a ban ("Do not
 * jump"), with the seconds they have. An order is kept when it is done 'count' times in time; a ban is kept when the
 * time runs out without it once (for STILL: without standing still for more than 1.5 s).
 *
 * New ones are one line each:  Demand.order(Kind.JUMP, 3, 8, "Jump three times.")  /  Demand.ban(Kind.ATTACK, 15, "Strike nothing.")
 */
public record Demand(Kind kind, boolean ban, int count, int seconds, String text) {
    /** What the player must (or must not) do. Each is told apart on the server (Demands listens for all of them). */
    public enum Kind {
        /** a jump */
        JUMP,
        /** pressing sneak */
        CROUCH,
        /** a blow: at a mob, at a block or at the air */
        ATTACK,
        /** a right-click: with an item, on a block or a mob, or at the air */
        USE,
        /** not moving at all: for an order, 'count' seconds in a row */
        STILL
    }

    /** Do it 'count' times (STILL: stand still 'count' seconds in a row) within 'seconds'. */
    public static Demand order(Kind kind, int count, int seconds, String text) {
        return new Demand(kind, false, Math.max(1, count), seconds, text);
    }

    /** Do not do it for 'seconds' (STILL: never stand still longer than 1.5 s). */
    public static Demand ban(Kind kind, int seconds, String text) {
        return new Demand(kind, true, 0, seconds, text);
    }

    /** The same demand with its time scaled (harder modes give less time, longer bans). */
    public Demand withSeconds(int newSeconds) {
        return new Demand(kind, ban, count, Math.max(1, newSeconds), text);
    }
}
