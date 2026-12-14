package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.VeilBoon;
import net.lukario.circleofinevitability.status.Concealment;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;

/**
 * Found Always: the dark does not shield its wielder from what already knows where they are. When something attacks
 * them while they are hidden (status/Concealment), the concealment breaks before the blow and it lands; they glow for
 * 'ticks', the Veil (VeilBoon) will not hide them again for as long, and every hostile mob within 'radius' turns on
 * them. Uniquenesses.onUniquenessAttacked calls attacked() before Concealment can cancel the blow.
 */
public final class FoundAlwaysDrawback implements UniquenessDrawback {
    private final int ticks;
    private final double radius;

    public FoundAlwaysDrawback(int ticks, double radius) {
        this.ticks = ticks;
        this.radius = radius;
    }

    @Override
    public Component describe() {
        return Component.literal("Found Always: a blow aimed at you while you are hidden finds you. You are revealed, glow for "
                + ticks / 20 + " s, can't vanish again for as long, and every hostile mob near you turns on you.");
    }

    @Override
    public void attacked(Wielder w, DamageSource source) {
        ServerPlayer player = w.player();
        Entity attacker = source.getEntity();
        if (!Concealment.isHidden(player) || attacker == null || attacker == player
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Concealment.reveal(player);
        long now = w.level().getGameTime();
        player.addEffect(new MobEffectInstance(MobEffects.GLOWING, ticks, 0, false, false));
        w.state().putLong(VeilBoon.BARRED_UNTIL, now + ticks);
        for (Mob mob : w.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(radius),
                m -> m.isAlive() && m instanceof Enemy && Spells.isEnemy(player, m) && m.distanceToSqr(player) <= radius * radius)) {
            mob.setTarget(player);
        }
        player.sendOverlayMessage(Component.literal("The dark lets go of you. You are found.").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
        w.hear(SoundEvents.WARDEN_HEARTBEAT, 1f, 1.4f);
        w.reveal(this);
    }
}
