package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.combat.BigHits;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.StandardMeter;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;

/**
 * Damage Transfer (Fool pathway, Sequence 7; part 4 of /mnt/project-files/fool/CONTRACT.md). Passive: nothing to cast.
 *
 * A big hit (at least BIG_HIT_FLOOR and at least BIG_HIT_SHARE of your maximum health; combat/BigHits) is sometimes
 * cut in half: the other half passes into the ground under you, which cracks and sprays its dust, with a dull thud.
 * Chance TRANSFER_CHANCE (times Wielder.strength()), then it rests TRANSFER_COOLDOWN_TICKS. Never: /kill and the void,
 * or the mask's own price (Uniquenesses never hands that to a boon's taken hook).
 *
 * It runs in the boon's taken hook (LivingHurtEvent, after the uniqueness's protection), so a blow that Danger
 * Intuition already dodged never reaches it. Part 1 registers it with .boon(FoolDamageTransfer.BOON).
 */
public final class FoolDamageTransfer implements UniquenessBoon {
    public static final FoolDamageTransfer BOON = new FoolDamageTransfer();

    /** Its place in the Fool pathway: the corruption level it needs is the one an ability of this Sequence needs. */
    public static final int SEQUENCE = 7;

    /** A hit is big from this much damage, and from this share of maximum health (both must hold). */
    public static final float BIG_HIT_FLOOR = 5f, BIG_HIT_SHARE = .25f;
    /** Chance a big hit is transferred (times Wielder.strength()). */
    public static final float TRANSFER_CHANCE = .35f;
    /** The share of the hit that passes into the ground. */
    public static final float TRANSFERRED_SHARE = .5f;
    /** Rest after a transfer (ticks). */
    public static final int TRANSFER_COOLDOWN_TICKS = 20 * 8;
    /** Dust bits the ground throws up. */
    public static final int GROUND_DUST = 30;

    // ---- saved per player (Wielder.state)
    static final String TRANSFER_READY = "fool_transfer_ready";

    private FoolDamageTransfer() {}

    @Override
    public int minLevel() {
        return StandardMeter.gate(SEQUENCE);
    }

    @Override
    public boolean worksFor(Wielder w) {
        return UniquenessBoon.super.worksFor(w) && w.corruptionLevel() >= w.uniqueness().requiredLevel(SEQUENCE);
    }

    @Override
    public Component describe() {
        return Component.literal("Damage Transfer: a big hit is sometimes cut in half, the other half passing into the ground under you.");
    }

    @Override
    public float taken(Wielder w, DamageSource source, float amount) {
        return transfer(w, source, amount, w.player().getRandom().nextFloat());
    }

    /** The damage left after a transfer roll of 'roll' (0..1, lower transfers): 'amount' itself when nothing passes on. */
    float transfer(Wielder w, DamageSource source, float amount, float roll) {
        ServerPlayer player = w.player();
        if (amount <= 0 || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return amount;
        if (!BigHits.is(player, amount, BIG_HIT_FLOOR, BIG_HIT_SHARE)) return amount;
        if (!w.isReady(TRANSFER_READY) || roll >= TRANSFER_CHANCE * w.strength()) return amount;
        w.cooldown(TRANSFER_READY, TRANSFER_COOLDOWN_TICKS);
        fx(w);
        return amount * (1 - TRANSFERRED_SHARE);
    }

    private static void fx(Wielder w) {
        ServerPlayer player = w.player();
        BigHits.intoGround(w.level(), player, GROUND_DUST);
        w.level().sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 1, player.getZ(), 10, .25, .5, .25, .05);
        Spells.sound(w.level(), player.position(), SoundEvents.ANVIL_LAND, .35f, .6f);
        player.sendOverlayMessage(Component.literal("Damage Transfer: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("half the blow passes into the ground.")
                        .withStyle(style -> style.withColor(FoolDangerIntuition.WARNING_RGB).withItalic(true))));
    }
}
