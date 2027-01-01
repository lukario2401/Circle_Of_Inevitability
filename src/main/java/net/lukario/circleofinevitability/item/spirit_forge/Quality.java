package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.item.spirit_forge.station.ForgeTuning;

/**
 * How well a weapon was made: changes only the spirit bonus of its hits. Spirit Forge, part 4 owns the scoring (of).
 */
public enum Quality {
    CRUDE("crude", .75f), SOUND("sound", 1f), FINE("fine", 1.15f), MASTERWORK("masterwork", 1.3f);

    private final String id;
    private final float spirit;
    Quality(String id, float spirit) { this.id = id; this.spirit = spirit; }
    public String id() { return id; }
    /** What the spirit damage of each hit is multiplied by. */
    public float spirit() { return spirit; }

    /** From the scores of the four steps, 0 to 100 each: their average. The lines between them are in ForgeTuning. */
    public static Quality of(int... scores) {
        if (scores.length == 0) return SOUND;
        int sum = 0;
        for (int score : scores) sum += score;
        int average = sum / scores.length;
        return average >= Math.round(ForgeTuning.MASTERWORK * 100) ? MASTERWORK : average >= Math.round(ForgeTuning.FINE * 100) ? FINE : average >= Math.round(ForgeTuning.SOUND * 100) ? SOUND : CRUDE;
    }
    public static Quality byId(String id) {
        for (Quality quality : values()) if (quality.id.equals(id)) return quality;
        return SOUND;
    }
}
