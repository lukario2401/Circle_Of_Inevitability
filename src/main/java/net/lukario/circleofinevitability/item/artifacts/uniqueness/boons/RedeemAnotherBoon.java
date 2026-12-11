package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Redeem Another: sneak + right-click a hurt player, villager or tamed animal with an empty main hand, and the wielder
 * takes its wounds on themselves. It is healed of up to 'maxHearts' hearts; the whole of it is written into the
 * wielder's ledger (LedgerOfSufferingsBoon, so the End redeems it for them too), and 'selfShare' of it is felt by the
 * wielder at once (it never drops them under half a heart). Once every 'cooldownSeconds'.
 */
public final class RedeemAnotherBoon implements UniquenessBoon {
    static final String READY_AT = "redeem_another_ready";

    private final LedgerOfSufferingsBoon ledger;
    private final int cooldownSeconds;
    private final float maxHearts, selfShare;

    public RedeemAnotherBoon(LedgerOfSufferingsBoon ledger, int cooldownSeconds, float maxHearts, float selfShare) {
        this.ledger = ledger;
        this.cooldownSeconds = cooldownSeconds;
        this.maxHearts = maxHearts;
        this.selfShare = selfShare;
    }

    @Override
    public Component describe() {
        return Component.literal("Redeem Another: sneak + right-click a hurt player, villager or tamed animal with an empty hand to take its wounds "
                + "(up to " + (int) maxHearts + " hearts) into your ledger and heal it. You feel " + Math.round(selfShare * 100)
                + "% of them at once. Once every " + cooldownSeconds + " s.");
    }

    /** Who can be redeemed: players, villagers and tamed animals. */
    public static boolean redeemable(Entity target) {
        return target instanceof Player || target instanceof AbstractVillager
                || target instanceof TamableAnimal pet && pet.isTame();
    }

    @Override
    public boolean interact(Wielder w, Entity target, InteractionHand hand) {
        var player = w.player();
        if (hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()
                || !(target instanceof LivingEntity other) || !other.isAlive() || !redeemable(other)) return false;
        float wounds = Math.min(maxHearts * 2, other.getMaxHealth() - other.getHealth());
        if (wounds <= 0) {
            player.sendOverlayMessage(Component.literal("It does not suffer. There is nothing to redeem.").withStyle(ChatFormatting.GRAY));
            return true;
        }
        long now = w.level().getGameTime();
        long readyAt = w.state().getLongOr(READY_AT, 0L);
        if (now < readyAt) {
            player.sendOverlayMessage(Component.literal("The Circle has not turned enough. " + (readyAt - now + 19) / 20 + " s.")
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            return true;
        }
        float healed = Healing.apply(player, other, wounds);
        if (healed <= 0) return true;
        w.state().putLong(READY_AT, now + cooldownSeconds * 20L);
        ledger.taken(w, w.level().damageSources().magic(), healed);       // written down, redeemed at the End
        float felt = Math.min(healed * selfShare, player.getHealth() - 1);
        if (felt > 0) {
            player.invulnerableTime = 0;
            player.hurtServer(w.level(), w.uniqueness().damage(w.level()), felt);
        }
        Vec3 a = other.position().add(0, other.getBbHeight() / 2, 0), b = player.position().add(0, 1.2, 0);
        for (int s = 0; s <= 12; s++) {
            Vec3 p = a.lerp(b, s / 12.0);
            w.level().sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        w.level().sendParticles(ParticleTypes.HEART, other.getX(), other.getY() + other.getBbHeight() + .3, other.getZ(), 6, .3, .2, .3, 0);
        w.hear(SoundEvents.AMETHYST_BLOCK_RESONATE, .8f, 1.3f);
        player.sendOverlayMessage(Component.literal("You take " + Math.round(healed) / 2.0 + " hearts of its suffering. They are yours now.")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        if (other instanceof Player redeemed)
            redeemed.sendSystemMessage(Component.literal(player.getName().getString() + " has taken your wounds on themselves.")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        w.reveal(this);
        return true;
    }
}
