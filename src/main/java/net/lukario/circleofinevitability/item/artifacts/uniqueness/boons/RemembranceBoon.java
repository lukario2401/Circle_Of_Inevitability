package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.Rewind;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;

/**
 * The uniqueness remembers the wielder's last 'seconds' (combat/Rewind) so a power can undo them (the crown's
 * Annulment). It gives nothing by itself; its tooltip line says what remembers.
 */
public final class RemembranceBoon implements UniquenessBoon {
    private final int seconds;
    private final String line;

    public RemembranceBoon(int seconds, String line) {
        this.seconds = seconds;
        this.line = line;
    }

    public int seconds() { return seconds; }

    @Override
    public Component describe() {
        return Component.literal(line);
    }

    @Override
    public void second(Wielder w) {
        Rewind.remember(w.player(), seconds);
    }

    @Override
    public void idle(Wielder w) {
        Rewind.forget(w.player());
    }
}
