package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.OnlyInMode;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The Ledger of Sufferings: every wound the wielder takes is written down, with who dealt it. When a turning
 * uniqueness (Uniqueness.turns) turns into mode 'redeemMode', the ledger is redeemed: the wielder gets back
 * 'healShare' of everything written, and everyone who wrote in it (alive, within 'radius' blocks) is paid back
 * 'repayShare' of what they dealt. Then the ledger is clean.
 *
 * Other powers and downsides read the ledger with lastWound(w) / total(w) and wipe it with clear(w).
 */
public final class LedgerOfSufferingsBoon implements UniquenessBoon, OnlyInMode.Bound {
    public static final String LEDGER = "ledger", TOTAL = "ledger_total", LAST = "ledger_last";
    private static final int MAX_LINES = 64;

    private final int redeemMode;
    private final float healShare, repayShare;
    private final double radius;

    public LedgerOfSufferingsBoon(int redeemMode, float healShare, float repayShare, double radius) {
        this.redeemMode = redeemMode;
        this.healShare = healShare;
        this.repayShare = repayShare;
        this.radius = radius;
    }

    /** The mode it is redeemed as (for tooltips): its power belongs to that mode alone; writing is only bookkeeping. */
    public int redeemMode() { return redeemMode; }

    /** The mode its power belongs to (OnlyInMode.Bound): redeemMode. */
    @Override public int mode() { return redeemMode; }

    @Override
    public Component describe() {
        return Component.literal("The Ledger of Sufferings: every wound you take is written down. When the Circle turns to its End, "
                + "the ledger is redeemed: you get back " + Math.round(healShare * 100) + "% of it, and everyone who wrote in it (within "
                + (int) radius + " blocks) suffers " + Math.round(repayShare * 100) + "% of what they did.");
    }

    /** The last wound written (health points), 0 if none. */
    public static float lastWound(Wielder w) { return w.state().getFloatOr(LAST, 0f); }

    /** Everything written since the ledger was last clean. */
    public static float total(Wielder w) { return w.state().getFloatOr(TOTAL, 0f); }

    /** Wipes the ledger (a broken circle, death). */
    public static void clear(Wielder w) {
        w.state().remove(LEDGER);
        w.state().remove(TOTAL);
        w.state().remove(LAST);
    }

    @Override
    public float taken(Wielder w, DamageSource source, float amount) {
        if (amount <= 0 || source.is(w.uniqueness().damageType())) return amount;
        ListTag ledger = w.state().getListOrEmpty(LEDGER);
        CompoundTag line = new CompoundTag();
        line.putFloat("amount", amount);
        Entity by = source.getEntity();
        if (by instanceof LivingEntity && by != w.player()) line.putString("by", by.getUUID().toString());
        ledger.add(line);
        while (ledger.size() > MAX_LINES) ledger.removeFirst();
        w.state().put(LEDGER, ledger);
        w.state().putFloat(TOTAL, total(w) + amount);
        w.state().putFloat(LAST, amount);
        return amount;
    }

    @Override
    public void turned(Wielder w, int from, int to) {
        if (to == redeemMode) redeem(w);
    }

    /** Redeems the ledger now: heals the wielder and pays back the authors. Returns the total redeemed. */
    public float redeem(Wielder w) {
        float total = total(w);
        ListTag ledger = w.state().getListOrEmpty(LEDGER);
        clear(w);
        var player = w.player();
        var level = w.level();
        if (total <= 0) {
            player.sendSystemMessage(Component.literal("The ledger is clean. There is nothing to redeem.").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            return 0;
        }
        Healing.apply(player, total * healShare);                // a spell's healing: Made to Endure does not halve it
        Map<UUID, Float> owed = new LinkedHashMap<>();
        for (int i = 0; i < ledger.size(); i++) {
            CompoundTag line = ledger.getCompoundOrEmpty(i);
            String by = line.getStringOr("by", "");
            if (by.isEmpty()) continue;
            try {
                owed.merge(UUID.fromString(by), line.getFloatOr("amount", 0f), Float::sum);
            } catch (IllegalArgumentException ignored) {}
        }
        int repaid = 0;
        for (var entry : owed.entrySet()) {
            if (!(level.getEntity(entry.getKey()) instanceof LivingEntity author) || !author.isAlive()
                    || author.distanceToSqr(player) > radius * radius) continue;
            // Plain magic with no attacker: the repayment is exactly what was written, never boosted by the wielder's might.
            author.hurtServer(level, level.damageSources().magic(), entry.getValue() * repayShare);
            Vec3 a = player.position().add(0, 1.2, 0), b = author.position().add(0, author.getBbHeight() / 2, 0);
            for (int s = 0; s <= 12; s++) {
                Vec3 p = a.lerp(b, s / 12.0);
                level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
            repaid++;
        }
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1, player.getZ(), 30, .5, .8, .5, .2);
        w.hear(SoundEvents.BEACON_POWER_SELECT, .8f, 1.4f);
        player.sendSystemMessage(Component.literal("The ledger is redeemed: " + Math.round(total) / 2.0 + " hearts of suffering"
                + (repaid > 0 ? ", repaid to " + repaid + (repaid == 1 ? " author." : " authors.") : ".")).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        w.reveal(this);
        return total;
    }
}
