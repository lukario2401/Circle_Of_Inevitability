package net.lukario.circleofinevitability.item.spirit_forge.station;

import net.lukario.circleofinevitability.item.spirit_forge.SmithHelp;

/**
 * The crucible's fire and the smelt: pump air in to keep the temperature inside a band that drifts. Plain numbers, one tick at a
 * time. The fire (air, temperature) goes on burning without a smelt; the score moves only while one runs and its smith is near. 'help'
 * is what the smith's pathway is worth (SmithHelp), 0 for none.
 */
public final class SmeltGame {

    public enum Event { NONE, DONE, SPARED, BURNED }

    public float temperature = ForgeTuning.COLD, air;
    public boolean running;
    /** Ticks of this smelt (the band drifts by it), and where its drift began. */
    public int age;
    public float phase;
    public int inside, outside;
    public float burn;
    /** How often the smith's pathway has saved it. */
    public int spared;

    public void pump() { air = Math.min(1, air + ForgeTuning.PUMP_AIR); }

    public void start(float phase) { start(phase, 0); }
    /**
     * @param phase any number: where in its drift the band starts
     * @param faults ticks outside the band from a smelt of the same ingot that was cut short; they count in this score
     */
    public void start(float phase, int faults) {
        running = true;
        this.phase = phase;
        age = inside = spared = 0;
        outside = Math.max(0, faults);
        burn = 0;
    }

    public void stop() { running = false; }

    public float bandCentre(int sequence, float help) {
        if (!running) return ForgeTuning.BAND_CENTRE;
        double turn = Math.PI * 2 * age;
        double drift = .6 * Math.sin(turn / ForgeTuning.DRIFT_SLOW + phase) + .4 * Math.sin(turn / ForgeTuning.DRIFT_FAST + phase * 2.7);
        return (float) (ForgeTuning.BAND_CENTRE + ForgeTuning.at(sequence, ForgeTuning.DRIFT_WEAK, ForgeTuning.DRIFT_STRONG) * SmithHelp.driftSlower(help) * drift);
    }
    public static float bandHalf(int sequence, float help) { return ForgeTuning.at(sequence, ForgeTuning.BAND_WEAK, ForgeTuning.BAND_STRONG) * SmithHelp.bandWider(help); }
    public static float needed(int sequence, float help) { return ForgeTuning.at(sequence, ForgeTuning.SMELT_WEAK, ForgeTuning.SMELT_STRONG) * SmithHelp.smeltShorter(help); }

    public float progress(int sequence, float help) { return running ? ForgeTuning.clamp(inside / needed(sequence, help)) : 0; }
    public float score() { return inside == 0 ? 0 : inside / (float) (inside + outside); }

    /** @param near its smith is there: otherwise the score and the burn stand still while the fire goes down */
    public Event tick(int sequence, boolean burning, boolean near, float help) {
        air = Math.max(0, air - ForgeTuning.AIR_FADES);
        float goal = burning ? ForgeTuning.FIRE_BASE + ForgeTuning.FIRE_AIR * air : ForgeTuning.COLD;
        temperature = Math.min(100, Math.max(0, temperature + (goal - temperature) * ForgeTuning.FOLLOWS));
        if (!running || !near) return Event.NONE;
        age++;
        float off = temperature - bandCentre(sequence, help), half = bandHalf(sequence, help);
        if (Math.abs(off) <= half) inside++;
        else if (inside > 0) outside++;
        burn = ForgeTuning.clamp(burn + (off > half + ForgeTuning.BURNS_ABOVE ? 1 : -2) / ForgeTuning.BURN_TIME);
        if (burn >= 1) {
            if (spared >= SmithHelp.extraMistakes(help)) return Event.BURNED;
            spared++;
            burn = 0;
            air = 0;
            temperature = ForgeTuning.SPARED_TEMPERATURE;
            return Event.SPARED;
        }
        return inside >= needed(sequence, help) ? Event.DONE : Event.NONE;
    }
}
