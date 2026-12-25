package net.lukario.circleofinevitability.combat;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What a save from death does once it has decided to save: the player stands back up. Shared by every
 * UniquenessBoon.savesFromDeath (and anything else that cheats a killing blow), so each one only decides WHETHER it
 * saves (part 5's DeathSaves.allowed, its own price) and leaves the HOW here.
 *
 *   if (!DeathSaves.allowed(player, source, false)) return false;                 // the rules every save shares
 *   StandBack.up(player, .5f, StandBack.GRACE);                                   // half health, two seconds of grace
 *   Vec3 back = StandBack.spotNear(player, player.position());                    // where it is safe to come back
 *   if (back != null) StandBack.place(player, back);
 *   Vec3 there = StandBack.spotNear(player, nether, anchor);                      // the same in another level (then Teleport.goTo)
 *
 * up(...) heals to a share of the maximum (never below 1, never down from more), takes off every harmful effect and the
 * fire (Spells.cleanse), resets the fall, refills the air, gives Resistance V for the grace, and every mob near that
 * was hunting the player forgets them (lose(...)), so the blow that came next does not land too. It never moves them.
 */
public final class StandBack {
    /** Ticks of Resistance V after standing up (2 s): the rest of a volley does not kill them a second time. */
    public static final int GRACE = 40;
    /** Mobs this close (blocks) that were hunting the player forget them when they stand up. */
    public static final double FORGET_RADIUS = 24;
    /** How far (blocks each way) spotNear looks for a safe place when the spot itself is not safe. */
    public static final int SEARCH = 8;

    private StandBack() {}

    /**
     * Stands the player back up: health to 'healthShare' of the maximum (0..1, at least 1 health, never lowered), every
     * harmful effect and the fire taken off, the fall forgotten, full air, Resistance V for 'graceTicks' (0: none), and
     * nearby mobs lose them as a target. Call it from inside a save (the death has not happened yet).
     */
    public static void up(ServerPlayer player, float healthShare, int graceTicks) {
        float health = Math.max(1f, player.getMaxHealth() * Math.clamp(healthShare, 0f, 1f));
        if (player.getHealth() < health) player.setHealth(health);
        Spells.cleanse(player);
        player.resetFallDistance();
        player.setAirSupply(player.getMaxAirSupply());
        if (graceTicks > 0) player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, graceTicks, 4, true, false));
        if (player.level() instanceof ServerLevel level) lose(level, player, FORGET_RADIUS);
    }

    /** Every mob within 'radius' that targets the player stops (it may find them again later, as usual). Returns how many. */
    public static int lose(ServerLevel level, ServerPlayer player, double radius) {
        int lost = 0;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(radius), m -> m.getTarget() == player)) {
            mob.setTarget(null);
            lost++;
        }
        return lost;
    }

    /**
     * A safe place to come back at, as near 'wanted' as can be: 'wanted' itself when the player fits there and stands
     * on something (not lava, fire or the void: SafeSpots.landing), else the nearest such spot within SEARCH blocks.
     * Below the world (they fell out of it) it looks just above the bottom of the world instead, straight above where
     * they fell. Null when there is none (the caller should not save then, or save in place).
     */
    public static @Nullable Vec3 spotNear(ServerPlayer player, Vec3 wanted) {
        return player.level() instanceof ServerLevel level ? spotNear(player, level, wanted) : null;
    }

    /** The same in any level, theirs or not: an anchor in the Nether, a bed at home. Loads the chunk at 'wanted' first. */
    public static @Nullable Vec3 spotNear(ServerPlayer player, ServerLevel level, Vec3 wanted) {
        Vec3 at = wanted;
        SafeSpots.load(level, at);
        if (at.y < level.getMinY() + 1) {                                       // the void: come up where there is ground
            Vec3 ground = SafeSpots.groundUnder(level, new Vec3(at.x, level.getMaxY() - 2, at.z), level.getMaxY() - level.getMinY());
            at = ground != null ? ground : new Vec3(at.x, level.getMinY() + 1, at.z);
        }
        Vec3 spot = SafeSpots.landing(player, level, at, SEARCH, true);
        return spot != null && SafeSpots.landingSafe(level, spot) ? spot : null;
    }

    /**
     * Puts the player at 'spot' (feet) in their own level through Teleport (a root or a Decree against passage still
     * holds them: false, and they stay), with a short fall guard, and stops their speed. True if they went.
     */
    public static boolean place(ServerPlayer player, Vec3 spot) {
        if (!(player.level() instanceof ServerLevel level)) return false;
        player.stopRiding();
        if (!Teleport.of(player).fallGuard(GRACE).go(level, spot)) return false;
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
        return true;
    }

    /** True when the player stands somewhere safe right now (in no lava or fire, over no void). */
    public static boolean safeHere(ServerPlayer player) {
        return player.level() instanceof ServerLevel level && player.getY() >= level.getMinY() + 1
                && level.hasChunkAt(BlockPos.containing(player.position())) && SafeSpots.landingSafe(level, player.position());
    }
}
