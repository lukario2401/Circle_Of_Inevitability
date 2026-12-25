package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * What others than the Eternal Edict Pathway may borrow of it: the one door into this package for an item that works with the
 * same fates (The Fate Spindle). Each method is a thin way in to the Pathway's own code; the Pathway itself never calls this,
 * and nothing here changes how it behaves.
 *
 *   List<EternalEdictBorrowed.Future> three = EternalEdictBorrowed.futures(player);        // drawn once, the same until one is taken
 *   EternalEdictBorrowed.Lived mine = EternalEdictBorrowed.live(player, three.get(0).id(), 2400, () -> itIsOver());
 *   EternalEdictBorrowed.end(mine);                         // only this one: a fate that came later from elsewhere goes on
 *   EternalEdictBorrowed.sign(sl, foe, "wound");            // the small sign of a latent fate over a creature
 *
 * One more way in: one more method here, never a copy of what is inside.
 */
public final class EternalEdictBorrowed {

    /** One of the twelve futures of A New Fate. icon: under textures/gui/. */
    public record Future(String id, String name, String gift, String price, String icon) {}

    /** A new fate that somebody lives, or has lived. */
    public static final class Lived {
        private final EternalEdictPast.Living living;

        private Lived(EternalEdictPast.Living living) {
            this.living = living;
        }

        public String id() { return living.fate.id; }
        public String name() { return living.fate.name; }

        /** It has not ended, and no other took its place. */
        public boolean goesOn() { return EternalEdictPast.isLived(living); }
    }

    private EternalEdictBorrowed() {}

    // =========================
    // A New Fate
    // =========================

    /**
     * Three futures drawn for this player: the same three until one is taken (or three minutes went by), never the one they live.
     * They are the ones the Pathway's own A New Fate would show.
     */
    public static List<Future> futures(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel sl)) return List.of();
        List<Future> all = new ArrayList<>();
        for (EternalEdictPast.NewFate fate : EternalEdictPast.draw(player, player, sl)) all.add(future(fate));
        return all;
    }

    /** What the player lives now, or null: their own fate. Whoever gave it. */
    public static @Nullable Future livesNow(LivingEntity who) {
        String id = EternalEdictPast.lives(who);
        return id == null ? null : future(EternalEdictPast.fateNamed(id));
    }

    /**
     * From now on they live this future, for so long, in place of any other. Shown on their screen (its name and the time), but
     * without the Pathway's cards: that look is the caller's. over: told once when it ends, however that came about.
     * Null, and nothing happened: no such future, or they are dead. The next three are drawn anew.
     */
    public static @Nullable Lived live(ServerPlayer player, String future, int ticks, @Nullable Runnable over) {
        EternalEdictPast.Living living = EternalEdictPast.take(player, future, ticks, false, over);
        if (living == null) return null;
        EternalEdictPast.taken(player, player.getUUID());
        return new Lived(living);
    }

    /** This one is over, if it still goes on. A fate that has taken its place is left alone. */
    public static void end(@Nullable Lived lived) {
        if (lived != null) EternalEdictPast.endOnly(lived.living);
    }

    private static Future future(EternalEdictPast.NewFate fate) {
        return new Future(fate.id, fate.name, fate.gift, fate.price, EternalEdictFx.SMALL + "fate_" + fate.id);
    }

    // =========================
    // Looks
    // =========================

    /** A latent fate happens (combat/LatentFates' id, "wound"): its small sign over the creature. */
    public static void sign(ServerLevel sl, LivingEntity target, String latentFate) {
        EternalEdictFx.fateMagnified(sl, target, latentFate);
    }

    /** A few notes that run from the player to the creature and cut. */
    public static void phrase(ServerLevel sl, LivingEntity player, LivingEntity target) {
        EternalEdictFx.phrase(sl, player, target);
    }
}
