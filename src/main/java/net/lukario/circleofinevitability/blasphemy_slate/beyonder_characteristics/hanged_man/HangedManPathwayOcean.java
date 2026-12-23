package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Key 6, Ocean of Darkness: a sea of darkness that swallows what is shot into it and dulls who stands in it, the
 * Drowning Dark that drags them under, and Return the Swallowed.
 */
final class HangedManPathwayOcean {

    private HangedManPathwayOcean() {}

    static final String SEA = "dark_angel_sea_of_darkness";
    static final String SWALLOWED = "dark_angel_swallowed";             // how many shots the sea holds
    static final int SWALLOWED_MOST = 30;
    static final String SEA_AT = "dark_angel_sea_at";

    // Sea of Darkness (Profane Presbyter 2)
    static final int SEA_SEQUENCE = HangedManPathway.PROFANE_PRESBYTER;
    static final int SEA_COST = 20000;
    static final int SEA_COOLDOWN = 600;
    static final int SEA_TICKS = 300;
    static final double SEA_RANGE = 24.0;
    static final double SEA_RADIUS = 12.0;
    static final double SEA_HEIGHT = 8.0;

    // Drowning Dark (Dark Angel 1)
    static final int DROWN_SEQUENCE = HangedManPathway.DARK_ANGEL;
    static final int DROWN_COST = 15000;
    static final int DROWN_COOLDOWN = 300;
    static final int DROWN_SECONDS = 5;
    static final float DROWN_DAMAGE = 8f;

    // Return the Swallowed (Dark Angel 1)
    static final int RETURN_SEQUENCE = HangedManPathway.DARK_ANGEL;
    static final int RETURN_COST = 5000;
    static final int RETURN_COOLDOWN = 200;
    static final float RETURN_DAMAGE = 7f;                              // each swallowed shot
    static final double RETURN_RANGE = 24.0;

    static AbilityWheel.Result seaOfDarkness(ServerPlayer player, ServerLevel sl) {
        Vec3 ground = Spells.aimGround(player, sl, SEA_RANGE);
        Zone.close(player, SEA);
        player.getPersistentData().putString(SEA_AT, ground.x + "," + ground.y + "," + ground.z);
        Zone.at(ground, SEA_RADIUS).height(SEA_HEIGHT)
                .lasts(SEA_TICKS)
                .every(10)
                .affects(one -> Spells.isEnemy(player, one))
                .onInside((enemy, inside) -> {
                    Spells.keepEffect(enemy, MobEffects.DARKNESS, 0, 40);
                    Spells.keepEffect(enemy, MobEffects.SLOWNESS, 1, 20);
                    Spells.keepEffect(enemy, MobEffects.WEAKNESS, 0, 20);
                    if (enemy instanceof Mob mob && sl.getRandom().nextFloat() < 0.3f) mob.setTarget(null);
                })
                .onPulse(tick -> {
                    swallow(player, sl, ground);
                    HangedManPathwayFx.seaPulse(sl, ground, SEA_RADIUS, tick);
                })
                .open(player, sl, SEA);
        HangedManPathwayFx.seaOfDarkness(sl, ground, SEA_RADIUS, SEA_TICKS);
        return AbilityWheel.Result.DONE;
    }

    /** Every shot an enemy fired into the sea sinks into it and is kept. */
    private static void swallow(ServerPlayer player, ServerLevel sl, Vec3 ground) {
        List<Projectile> shots = Spells.hostileShotsAround(player, sl, ground.add(0, SEA_HEIGHT / 2, 0), SEA_RADIUS);
        for (Projectile shot : shots) {
            HangedManPathwayFx.swallowed(sl, shot.position());
            shot.discard();
            int held = Math.min(SWALLOWED_MOST, player.getPersistentData().getIntOr(SWALLOWED, 0) + 1);
            player.getPersistentData().putInt(SWALLOWED, held);
        }
    }

    static AbilityWheel.Result drowningDark(ServerPlayer player, ServerLevel sl) {
        if (!Zone.isOpen(player, SEA)) {
            Spells.tell(player, Component.literal("Raise the Sea of Darkness first."));
            return AbilityWheel.Result.REFUSED;
        }
        Vec3 center = seaCenter(player);
        float damage = DROWN_DAMAGE * HangedManPathway.growth(player, DROWN_SEQUENCE);
        for (int second = 0; second < DROWN_SECONDS; second++) {
            Later.run(sl, second * 20, () -> {
                if (!Spells.casterStillHere(player, sl) || !Zone.isOpen(player, SEA)) return;
                for (LivingEntity enemy : Spells.enemiesAround(player, sl, center, SEA_RADIUS)) {
                    Root.apply(enemy, 22, RootRestriction.JUMP);
                    enemy.setDeltaMovement(enemy.getDeltaMovement().multiply(0.3, 1, 0.3).add(0, -0.4, 0));
                    enemy.hurtMarked = true;
                    HangedManPathway.hit(player, enemy, damage);
                    HangedManPathwayFx.drowning(sl, enemy);
                }
            });
        }
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result returnTheSwallowed(ServerPlayer player, ServerLevel sl) {
        int held = player.getPersistentData().getIntOr(SWALLOWED, 0);
        List<LivingEntity> enemies = Spells.enemiesAround(player, sl, player.position(), RETURN_RANGE);
        if (held <= 0 || enemies.isEmpty()) {
            Spells.tell(player, Component.literal(held <= 0 ? "The sea has swallowed nothing yet." : "There is no one to return it to."));
            return AbilityWheel.Result.REFUSED;
        }
        player.getPersistentData().remove(SWALLOWED);
        enemies.sort((a, b) -> Double.compare(a.distanceTo(player), b.distanceTo(player)));
        float damage = RETURN_DAMAGE * HangedManPathway.growth(player, RETURN_SEQUENCE);
        Vec3 from = Zone.isOpen(player, SEA) ? seaCenter(player).add(0, 1, 0) : player.getEyePosition();
        for (int i = 0; i < held; i++) {
            LivingEntity target = enemies.get(i % enemies.size());
            Later.run(sl, i * 2, () -> {
                if (!target.isAlive()) return;
                HangedManPathwayFx.returned(sl, from, target);
                HangedManPathway.hit(player, target, damage);
            });
        }
        return AbilityWheel.Result.DONE;
    }

    static Vec3 seaCenter(Player player) {
        String[] at = player.getPersistentData().getStringOr(SEA_AT, "").split(",");
        if (at.length != 3) return player.position();
        return new Vec3(Double.parseDouble(at[0]), Double.parseDouble(at[1]), Double.parseDouble(at[2]));
    }

    static int swallowed(Player player) {
        return player.getPersistentData().getIntOr(SWALLOWED, 0);
    }

    static void clearState(Player player) {
        player.getPersistentData().remove(SWALLOWED);
        player.getPersistentData().remove(SEA_AT);
        Zone.close(player, SEA);
    }
}
