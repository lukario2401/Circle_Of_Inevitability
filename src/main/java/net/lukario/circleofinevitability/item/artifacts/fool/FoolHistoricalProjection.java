package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.combat.Fleeing;
import net.lukario.circleofinevitability.combat.KillMemory;
import net.lukario.circleofinevitability.combat.Projection;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The Fool's Historical Projection (Sequence 3): now and then in a fight, a gray, fading copy of a monster the wearer
 * killed earlier steps out of the fog beside them and fights for them for 20 s.
 *
 * Built on combat/KillMemory (the kills, kept through death and restarts) and combat/Projection (the see-through
 * copy, a Marionette summon underneath). No kills remembered yet: nothing comes. Wired on the mask in Fool (part 8's lines).
 */
public final class FoolHistoricalProjection implements UniquenessBoon {

    /** The Sequence this power belongs to (Fool.gate: Odd and up). */
    public static final int SEQUENCE = 3;
    /** How long a projection fights (ticks): 20 s. */
    public static final int LASTS_TICKS = 20 * 20;
    /** At most this many of the wearer's projections at once. */
    public static final int AT_ONCE = 2;
    /** The chance each second in a fight (worn; less from the inventory). */
    public static final float CHANCE = .08f;
    /** The shortest wait between two (ticks): 30 s. */
    public static final int COOLDOWN_TICKS = 20 * 30;
    /** A fight is a blow either way this recently (ticks), with a foe still near. */
    public static final int FIGHT_TICKS = 100;
    /** How far a foe may be and still make it a fight. */
    public static final double FOE_RANGE = 16;
    /** How far from the wearer, toward the foe, it steps out. */
    public static final double STEP_OUT = 2.5;

    static final String READY = "fool_projection_ready";

    public static final FoolHistoricalProjection BOON = new FoolHistoricalProjection();

    private FoolHistoricalProjection() {}

    @Override
    public Component describe() {
        return Component.literal("Historical Projection: sometimes in a fight, a gray, fading copy of a monster you killed "
                + "steps out of the fog and fights for you for " + LASTS_TICKS / 20 + " s.");
    }

    @Override
    public int minLevel() {
        return Fool.gate(SEQUENCE);
    }

    @Override
    public void second(Wielder w) {
        ServerPlayer player = w.player();
        if (!w.isReady(READY) || !Fleeing.inFight(player, FIGHT_TICKS)) return;
        if (Projection.of(player).size() >= AT_ONCE) return;
        List<LivingEntity> foes = Spells.foesAround(player, w.level(), player.position(), FOE_RANGE);
        if (foes.isEmpty() || !w.roll(CHANCE)) return;
        if (project(player, Spells.nearest(foes, player)) != null) w.cooldown(READY, COOLDOWN_TICKS);
    }

    /**
     * Calls one projection of a remembered kill out beside 'player', toward 'foe' (null: any side). Null when they
     * remember no kill worth calling or there is no room. Public for tests.
     */
    public static Mob project(ServerPlayer player, LivingEntity foe) {
        if (!(player.level() instanceof ServerLevel sl)) return null;
        KillMemory.Kill kill = KillMemory.pick(player, player.getRandom(), KillMemory::fights);
        if (kill == null) return null;
        Vec3 toward = foe == null ? Spells.flatLook(player) : foe.position().subtract(player.position()).multiply(1, 0, 1);
        if (toward.lengthSqr() < 1.0E-4) toward = Spells.flatLook(player);
        toward = toward.normalize();
        Vec3 feet = SafeSpots.nearest(player, sl, player.position().add(toward.scale(STEP_OUT)), 3, true);
        if (feet == null) feet = SafeSpots.randomStandSpot(sl, player.position(), 1.5, 4, player.getRandom());
        if (feet == null) return null;
        Vec3 facing = foe == null ? toward : foe.position().subtract(feet);
        return Projection.summon(sl, player, kill, feet, Spells.yawOf(facing), LASTS_TICKS);
    }
}
