package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * Any boon, bound to one mode: every hook of 'inner' runs only while the uniqueness is in 'mode'; outside it the boon
 * is idle (inner.idle), as if it were taken off. Only turned() always reaches it, so it can mark the mode beginning.
 *   new InModeBoon(PROCESS, new WingsBoon("Wings of Redemption", 3, .9))
 */
public final class InModeBoon implements UniquenessBoon {
    private final int mode;
    private final UniquenessBoon inner;

    public InModeBoon(int mode, UniquenessBoon inner) {
        this.mode = mode;
        this.inner = inner;
    }

    public int mode() { return mode; }

    public UniquenessBoon inner() { return inner; }

    private boolean in(Wielder w) { return w.corruptionLevel() == mode; }

    @Override public int minLevel() { return inner.minLevel(); }
    @Override public Component describe() { return inner.describe(); }
    @Override public void second(Wielder w) { if (in(w)) inner.second(w); else inner.idle(w); }
    @Override public void idle(Wielder w) { inner.idle(w); }
    @Override public boolean interact(Wielder w, Entity target, InteractionHand hand) { return in(w) && inner.interact(w, target, hand); }
    @Override public boolean savesFromDeath(Wielder w, DamageSource source) { return in(w) && inner.savesFromDeath(w, source); }
    @Override public boolean refusesTarget(Wielder w, Mob mob) { return in(w) && inner.refusesTarget(w, mob); }
    @Override public boolean deflects(Wielder w, net.minecraft.world.entity.projectile.Projectile shot) { return in(w) && inner.deflects(w, shot); }
    @Override public void struck(Wielder w, LivingEntity victim) { if (in(w)) inner.struck(w, victim); }
    @Override public float dealt(Wielder w, LivingEntity victim, DamageSource source, float amount) { return in(w) ? inner.dealt(w, victim, source, amount) : amount; }
    @Override public float taken(Wielder w, DamageSource source, float amount) { return in(w) ? inner.taken(w, source, amount) : amount; }
    @Override public double visibility(Wielder w, @org.jspecify.annotations.Nullable Entity looker) { return in(w) ? inner.visibility(w, looker) : 1; }
    @Override public boolean landed(Wielder w, double distance) { return in(w) && inner.landed(w, distance); }
    @Override public void killed(Wielder w, LivingEntity victim) { if (in(w)) inner.killed(w, victim); }
    @Override public void turned(Wielder w, int from, int to) { inner.turned(w, from, to); }
    @Override public boolean worksFor(Wielder w) { return inner.worksFor(w); }
}
