package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.StandBack;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.SequenceGate;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Function;

/**
 * Marionette Interchange (Fool, Sequence 4, passive). When a killing blow comes and no paper figurine is ready
 * (FoolFigurine.ready is false), the wearer trades places with their nearest marionette: they go where it stood,
 * it goes where they stood and takes the blow (hurt by the same source and amount; a strong one may live through it,
 * and its death is an ordinary marionette death). The wearer is put back at the health they had before the blow.
 *
 * Unlike the figurine it also catches a fall out of the world (the swap lifts them out to the marionette). It never
 * catches /kill, a strike made to pierce wards or the Fool's own price (DeathSaves), and is refused where a Decree
 * forbids stand-ins or freezes marionettes, or where the wearer may not be moved (a Teleport root).
 *
 * Which marionettes are theirs comes through marionettesOf: by default every live marionette of theirs
 * (status/Marionette.of); part 1 may point it at FoolMarionettes::of. Part 1 registers BOON after FoolFigurine.BOON.
 */
public final class FoolInterchange implements UniquenessBoon {
    /** Sequence it opens at (wiki: Bizarro Sorcerer). */
    public static final int SEQUENCE = 4;
    /** How far (blocks) a marionette may be and still trade places. */
    public static final double RANGE = 48.0;
    /** How far (blocks) to look for a safe place next to the marionette when its own spot is not safe. */
    public static final int SEARCH = 3;
    /** Ticks no attack lands on the wearer after the swap. */
    public static final int GRACE = 20;

    public static final FoolInterchange BOON = new FoolInterchange();

    /** The wearer's marionettes, any order (the nearest in range is picked here). Swap in FoolMarionettes::of. */
    public static Function<ServerPlayer, List<Mob>> marionettesOf = Marionette::of;

    private FoolInterchange() {}

    @Override
    public int minLevel() {
        return SequenceGate.level(this, SEQUENCE);
    }

    @Override
    public Component describe() {
        return Component.literal("Marionette Interchange: when no paper figurine is ready, a killing blow makes you trade "
                + "places with your nearest marionette, and it takes the blow").withStyle(ChatFormatting.GRAY);
    }

    @Override
    public boolean savesFromDeath(Wielder w, DamageSource source) {
        ServerPlayer player = w.player();
        ServerLevel sl = w.level();
        if (FoolFigurine.ready(w)) return false;                            // the figurine's turn (it refused for a reason)
        DeathSaves.Check save = DeathSaves.check(player, source).price(w.uniqueness()).voidToo()
                .rules(Decree.Rule.STAND_INS, Decree.Rule.MARIONETTES);
        if (!save.ok() || !Teleport.canGo(player)) return false;
        Mob puppet = nearest(player, sl);
        if (puppet == null) return false;
        Vec3 there = landingBy(player, sl, puppet.position());
        if (there == null) return false;
        if (!save.claim()) return false;

        Vec3 was = player.position();
        float amount = Math.max(1f, DeathSaves.lethalAmount(player));
        DeathSaves.undoBlow(player);
        player.clearFire();
        player.resetFallDistance();
        DeathSaves.grace(player, GRACE);

        if (!StandBack.place(player, there)) return false;                 // should not happen: canGo was asked
        puppet.teleportTo(was.x, Math.max(was.y, sl.getMinY() + 1), was.z);
        puppet.invulnerableTime = 0;
        puppet.hurtServer(sl, source, amount);                             // it takes the blow meant for the wearer
        StandBack.lose(sl, player, StandBack.FORGET_RADIUS);
        FoolFigurineFx.interchange(sl, was, there);
        player.sendOverlayMessage(Component.literal("A marionette took your place").withStyle(ChatFormatting.GRAY));
        return true;
    }

    /** The nearest marionette of theirs in this level within RANGE that is not frozen, or null. */
    static @Nullable Mob nearest(ServerPlayer player, ServerLevel sl) {
        Mob best = null;
        double bestDistance = RANGE * RANGE;
        for (Mob puppet : marionettesOf.apply(player)) {
            if (puppet == null || !puppet.isAlive() || puppet.level() != sl || Marionette.isTurned(puppet)) continue;
            if (Decree.forbids(puppet, Decree.Rule.MARIONETTES)) continue;
            double distance = puppet.distanceToSqr(player);
            if (distance <= bestDistance) {
                bestDistance = distance;
                best = puppet;
            }
        }
        return best;
    }

    /** Where the wearer lands at the marionette: its own spot if safe, else the nearest safe spot by it, or null. */
    static @Nullable Vec3 landingBy(ServerPlayer player, ServerLevel sl, Vec3 at) {
        if (Teleport.fits(player, sl, at) && SafeSpots.landingSafe(sl, at)) return at;
        Vec3 spot = SafeSpots.landing(player, sl, at, SEARCH, true);
        return spot != null && SafeSpots.landingSafe(sl, spot) ? spot : null;
    }
}
