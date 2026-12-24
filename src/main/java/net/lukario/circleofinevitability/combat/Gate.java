package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.status.Exile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Gate: a door on the ground that pulls enemies in, takes whoever reaches it behind it for a while (status/Exile) and
 * spits them back out with a toll paid, or keeps the weak for good. The Death Pathway's Door to the Underworld; a boat
 * that arrives, a door that carries someone back.
 *
 *   Gate.at(ground, 10)
 *           .opensAfter(14).lasts(80)              // the pull starts 14 ticks after open(...), and lasts 4 s
 *           .pulls(0.9)                            // blocks a tick at most (Spells.pull), every other tick
 *           .takesWithin(1.6)                      // this close to its middle: taken behind it
 *           .behind(60)                            // 3 s behind the Gate (Exile)
 *           .toll(0.35f).bossToll(0.10f)           // back out with this share of max health gone (Spells.strikeThrough)
 *           .keeps(60f)                            // a mob (not a player, not a boss) with this max health or less dies there
 *           .drinksClouds()                        // potion clouds within its radius are gone
 *           .onPulse(ticksLeft -> MyFx.pull(...))  // every 10 ticks while it pulls
 *           .onTaken(victim -> ...).onBack(victim -> ...).onKept(victim -> ...).onEnd(() -> ...)
 *           .open(player, sl);
 *
 * Each enemy is taken once a Gate. Nothing is saved: a restart ends it (Exile itself still brings them back).
 */
public final class Gate {

    private final Vec3 ground;
    private final double radius;
    private int opensAfter = 0;
    private int lasts = 80;
    private double pull = 0.6;
    private double takesWithin = 1.6;
    private int behind = 60;
    private float toll = 0f;
    private float bossToll = 0f;
    private float keeps = 0f;
    private boolean drinksClouds;
    private java.util.function.IntConsumer onPulse = left -> {};
    private Consumer<LivingEntity> onTaken = victim -> {};
    private Consumer<LivingEntity> onBack = victim -> {};
    private Consumer<LivingEntity> onKept = victim -> {};
    private Runnable onEnd = () -> {};

    private Gate(Vec3 ground, double radius) {
        this.ground = ground;
        this.radius = radius;
    }

    public static Gate at(Vec3 ground, double radius) {
        return new Gate(ground, radius);
    }

    public Gate opensAfter(int ticks) { this.opensAfter = Math.max(0, ticks); return this; }
    public Gate lasts(int ticks) { this.lasts = Math.max(1, ticks); return this; }
    public Gate pulls(double speed) { this.pull = speed; return this; }
    public Gate takesWithin(double blocks) { this.takesWithin = blocks; return this; }
    public Gate behind(int ticks) { this.behind = Math.max(1, ticks); return this; }
    public Gate toll(float share) { this.toll = share; return this; }
    public Gate bossToll(float share) { this.bossToll = share; return this; }
    public Gate keeps(float maxHealth) { this.keeps = maxHealth; return this; }
    public Gate drinksClouds() { this.drinksClouds = true; return this; }
    public Gate onPulse(java.util.function.IntConsumer action) { this.onPulse = action; return this; }
    public Gate onTaken(Consumer<LivingEntity> action) { this.onTaken = action; return this; }
    public Gate onBack(Consumer<LivingEntity> action) { this.onBack = action; return this; }
    public Gate onKept(Consumer<LivingEntity> action) { this.onKept = action; return this; }
    public Gate onEnd(Runnable action) { this.onEnd = action; return this; }

    /** True if this Gate would keep 'one' for good (a weak mob), with what it was built with. */
    public boolean wouldKeep(LivingEntity one) {
        return !(one instanceof Player) && !Spells.isBoss(one) && one.getMaxHealth() <= keeps;
    }

    /** Opens it for 'owner'. Their enemies are pulled; if the owner dies, leaves or changes dimension it shuts. */
    public void open(LivingEntity owner, ServerLevel sl) {
        Set<UUID> taken = new HashSet<>();
        Later.run(sl, opensAfter, () -> Later.repeat(sl, 2, lasts, tick -> beat(owner, sl, taken, tick), () -> onEnd.run()));
    }

    /** One beat of the open gate, every 2 ticks; false once the owner is gone. */
    private boolean beat(LivingEntity owner, ServerLevel sl, Set<UUID> taken, int tick) {
        if (!Spells.casterStillHere(owner, sl) || Teleport.isStopped(owner)) return false;
        for (LivingEntity enemy : Spells.enemiesAround(owner, sl, ground, radius)) {
            if (taken.contains(enemy.getUUID()) || Exile.isExiled(enemy)) continue;
            if (enemy.position().distanceToSqr(ground) <= takesWithin * takesWithin) {
                taken.add(enemy.getUUID());
                take(owner, sl, enemy);
            } else {
                Spells.pull(enemy, ground, pull, 0.05);
            }
        }
        if (tick % 10 == 0) {
            onPulse.accept(lasts - tick);
            if (drinksClouds) {
                for (AreaEffectCloud cloud : sl.getEntitiesOfClass(AreaEffectCloud.class, new AABB(ground, ground).inflate(radius, 4, radius))) {
                    cloud.discard();
                }
            }
        }
        return true;
    }

    private void take(LivingEntity owner, ServerLevel sl, LivingEntity victim) {
        boolean kept = wouldKeep(victim);
        Vec3 out = victim.position();
        if (!Exile.banish(victim, behind, out, (who, level) -> back(owner, level, who, kept))) return;
        onTaken.accept(victim);
    }

    private void back(LivingEntity owner, ServerLevel sl, LivingEntity victim, boolean kept) {
        if (!victim.isAlive()) return;
        if (kept) {
            onKept.accept(victim);
            Spells.strikeThrough(owner, victim, victim.getMaxHealth() * 4f + 100f);
            if (victim.isAlive()) victim.kill(sl);
            return;
        }
        float share = Spells.isBoss(victim) ? bossToll : toll;
        onBack.accept(victim);
        if (share > 0) Spells.strikeThrough(owner, victim, victim.getMaxHealth() * share);
    }
}
