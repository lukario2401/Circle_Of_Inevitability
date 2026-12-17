package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.combat.Graft;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.StandardMeter;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/**
 * Grafting (the Fool, Sequence 1, Attendant of Mysteries): the target of an attack is quietly swapped. Sometimes a shot
 * aimed at you turns round in the air and flies back at whoever loosed it (SHOT_CHANCE, Graft.projectileBack), and
 * sometimes a hand-to-hand blow lands on the one who struck instead of on you (BLOW_CHANCE, Graft.blowBack: they take
 * it, you take nothing). A thin thread of light shows the swap. After a graft, GAP_TICKS pass before the next.
 * Friends' attacks, shots already sent back once and hits that were themselves sent back are never grafted.
 */
public final class FoolGrafting implements UniquenessBoon {
    /** Attendant of Mysteries. */
    public static final int SEQUENCE = 1;
    /** Chance (at full strength) that a shot aimed at you is sent back. */
    public static final float SHOT_CHANCE = .3f;
    /** Chance (at full strength) that a hand-to-hand blow lands on the one who struck. */
    public static final float BLOW_CHANCE = .2f;
    /** Ticks after a graft before the next one can happen. */
    public static final int GAP_TICKS = 30;
    /** Motes per block along the thread of light. */
    public static final double THREAD_DENSITY = 3;

    /** Wielder.state key of the gap between grafts. */
    public static final String GAP = "fool_graft_gap";

    public static final FoolGrafting BOON = new FoolGrafting();

    private FoolGrafting() {}

    @Override
    public int minLevel() {
        return StandardMeter.gate(SEQUENCE);
    }

    @Override
    public boolean worksFor(Wielder w) {
        return w.empowered() && w.corruptionLevel() >= w.uniqueness().requiredLevel(SEQUENCE) && w.uniqueness().inForm(this, w);
    }

    @Override
    public Component describe() {
        return Component.literal("Grafting (Sequence " + SEQUENCE + "): sometimes a shot aimed at you flies back at whoever "
                + "loosed it, and a blow meant for you lands on the one who struck.");
    }

    /** True when 'sender' may have its attack grafted back onto it by this wielder. */
    static boolean graftable(Wielder w, Entity sender) {
        ServerPlayer player = w.player();
        return sender instanceof LivingEntity living && living != player && living.isAlive()
                && !Spells.isFriend(player, living);
    }

    @Override
    public boolean deflects(Wielder w, Projectile shot) {
        Entity sender = shot.getOwner();
        if (Graft.grafted(shot) || !graftable(w, sender)) return false;
        if (!w.isReady(GAP) || !w.roll(SHOT_CHANCE)) return false;
        Vec3 met = shot.position();
        if (!Graft.projectileBack(shot, sender, w.player())) return false;
        w.cooldown(GAP, GAP_TICKS);
        thread(w.level(), met, Graft.aimAt(sender));
        w.reveal(this);
        return true;
    }

    @Override
    public float taken(Wielder w, DamageSource source, float amount) {
        ServerPlayer player = w.player();
        if (amount <= 0 || !Spells.isMelee(source, player)) return amount;
        LivingEntity attacker = Graft.attackerOf(source);
        if (attacker == null || !graftable(w, attacker)) return amount;
        if (!w.isReady(GAP) || !w.roll(BLOW_CHANCE)) return amount;
        if (!Graft.blowBack(player, attacker, amount)) return amount;
        w.cooldown(GAP, GAP_TICKS);
        thread(w.level(), Graft.aimAt(player), Graft.aimAt(attacker));
        w.reveal(this);
        return 0f;
    }

    /** A thin thread of light from where the attack met you to the one it now lands on. */
    static void thread(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 span = to.subtract(from);
        int motes = Math.max(2, (int) Math.ceil(span.length() * THREAD_DENSITY));
        for (int i = 0; i <= motes; i++) {
            Vec3 at = from.add(span.scale(i / (double) motes));
            level.sendParticles(ParticleTypes.ENCHANTED_HIT, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
        Spells.sound(level, from, SoundEvents.AMETHYST_BLOCK_RESONATE, .6f, 1.8f);
    }
}
