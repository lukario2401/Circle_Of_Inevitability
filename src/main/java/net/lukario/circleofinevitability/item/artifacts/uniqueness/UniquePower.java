package net.lukario.circleofinevitability.item.artifacts.uniqueness;

import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Casts;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * One ability a Uniqueness lends. Either a Pathway ability from the catalog (fromCatalog: cast as a free, unbound
 * copy, exactly as if its Pathway's Beyonder cast it) or one written for the uniqueness (of: any method that returns
 * whether it went off).
 *
 * A power that asks first (choosing: Abolish a Rule's list of rules) opens its own screen and calls done.run() once a
 * choice went off: only then does it count as cast (the price, the cooldown, the meter, the cast effects).
 *
 * ownCooldown: ticks this ability waits on top of the uniqueness's own cooldown (0 = none). A heal that could be
 * cast every 0.2 s would make its bearer unkillable, so it waits longer.
 */
public record UniquePower(String id, String name, String icon, int sequence, Caster caster, int ownCooldown,
                          String description, Chooser chooser) {

    @FunctionalInterface
    public interface Caster {
        /** Casts it now. Returns false if it found nothing to act on (no cooldown, no price). */
        boolean cast(ServerPlayer player, ServerLevel level);
    }

    @FunctionalInterface
    public interface Chooser {
        /** Opens the choice (a list, a ring...). Call done.run() when what was chosen went off. */
        void open(ServerPlayer player, ServerLevel level, Runnable done);
    }

    public static UniquePower fromCatalog(AbilityCatalog.Power power) {
        return new UniquePower(power.id(), power.name(), power.icon(), power.sequence(),
                (player, level) -> {
                    boolean went = Casts.recast(player, power.cast());
                    if (went) Casts.lent(player, power.cast());       // its echoes and other listeners (Casts.addLentListener)
                    return went;
                }, 0, "", null);
    }

    /** A wheel entry nobody may copy, cast for free; and, if it has a list of its own to choose from, that list. */
    public static java.util.List<UniquePower> fromEntry(net.lukario.circleofinevitability.menu.AbilityWheel wheel, net.lukario.circleofinevitability.menu.AbilityWheel.Entry entry) {
        String id = wheel.id() + "/" + entry.key(), name = wheel.pathway() + ": " + entry.name();
        UniquePower cast = new UniquePower(id, name, entry.icon(), entry.sequence(), (player, level) -> {
            var result = new net.lukario.circleofinevitability.menu.AbilityWheel.Result[]{net.lukario.circleofinevitability.menu.AbilityWheel.Result.REFUSED};
            net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder.castUnbound(player, 0f, () -> { result[0] = wheel.cast(player, entry, true); });
            return result[0] != net.lukario.circleofinevitability.menu.AbilityWheel.Result.REFUSED;
        }, 0, "", null);
        if (!entry.asksFirst()) return java.util.List.of(cast);
        return java.util.List.of(cast, new UniquePower(id + "/choose", name + " (choose)", entry.icon(), entry.sequence(), (player, level) -> {
            entry.asks(player);
            return true;
        }, 0, "Choose what it does.", null));
    }

    /** An ability written for a uniqueness: 'id' must be unique ("red_priest/storm_of_war"). */
    public static UniquePower of(String id, String name, String icon, int sequence, int ownCooldown, String description,
                                 Caster caster) {
        return new UniquePower(id, name, icon, sequence, caster, ownCooldown, description, null);
    }

    /**
     * An ability written for a uniqueness that asks first: 'chooser' opens the choice, and its done.run() makes it count
     * as cast. Closing the choice without picking costs nothing.
     */
    public static UniquePower choosing(String id, String name, String icon, int sequence, int ownCooldown, String description,
                                       Chooser chooser) {
        return new UniquePower(id, name, icon, sequence, (player, level) -> true, ownCooldown, description, chooser);
    }

    public boolean cast(ServerPlayer player, ServerLevel level) {
        return caster.cast(player, level);
    }
}
