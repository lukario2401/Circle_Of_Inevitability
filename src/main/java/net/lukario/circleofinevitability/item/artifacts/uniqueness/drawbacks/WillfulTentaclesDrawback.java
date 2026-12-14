package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.Tentacles;
import net.lukario.circleofinevitability.status.Concealment;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Comparator;

/**
 * Willful Tentacles: the tentacles have a mind of their own. Every 'minSeconds'..'maxSeconds' one of them lashes the
 * nearest living thing within 'range' that the wielder can see, friend or foe, villager or pet, for 'damage' of the
 * uniqueness's own damage; from mode 'playersFrom' players too. If the wielder was hidden (Concealment), the lash gives
 * them away.
 */
public final class WillfulTentaclesDrawback implements UniquenessDrawback {
    static final String NEXT = "willful_tentacles_next";

    private final int minSeconds, maxSeconds, playersFrom;
    private final float damage;
    private final double range;

    public WillfulTentaclesDrawback(int minSeconds, int maxSeconds, float damage, double range, int playersFrom) {
        this.minSeconds = minSeconds;
        this.maxSeconds = maxSeconds;
        this.damage = damage;
        this.range = range;
        this.playersFrom = playersFrom;
    }

    @Override
    public Component describe() {
        return Component.literal("Willful Tentacles: every so often a tentacle lashes whatever is nearest, friend or foe "
                + "(players too once it is Active). It gives you away if you were hidden.");
    }

    @Override
    public void second(Wielder w) {
        if (!w.suffering()) return;
        long now = w.level().getGameTime();
        long next = w.state().getLongOr(NEXT, 0L);
        if (next == 0L) {                                         // the first count starts now
            schedule(w, now);
            return;
        }
        if (now < next) return;
        schedule(w, now);
        if (!UniquenessItem.bites(this, w)) return;
        ServerPlayer player = w.player();
        boolean players = w.corruptionLevel() >= playersFrom;
        LivingEntity target = Spells.livingAround(player, w.level(), player.position(), range).stream()
                .filter(e -> players || !(e instanceof Player))
                .filter(player::hasLineOfSight)
                .min(Comparator.<LivingEntity>comparingDouble(player::distanceToSqr).thenComparingInt(Entity::getId))
                .orElse(null);
        if (target == null) return;
        if (Concealment.isHidden(player)) Concealment.reveal(player);
        Tentacles.lash(w, target, w.scaled(damage), player.getRandom().nextInt(4), false);
        player.sendOverlayMessage(Component.literal("A tentacle lashes out on its own.").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
        w.reveal(this);
    }

    private void schedule(Wielder w, long now) {
        int seconds = minSeconds + w.player().getRandom().nextInt(Math.max(1, maxSeconds - minSeconds + 1));
        w.state().putLong(NEXT, now + seconds * 20L);
    }
}
