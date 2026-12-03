package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionFx;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntToDoubleFunction;

/**
 * Distorted intent: chance[level] of each cast is twisted. Usually another ability it lends (one the corruption
 * reaches) goes off instead; from backfireFrom half of the twisted casts turn on the wielder: nothing goes off and
 * they take backfire(sequence) damage (never softened).
 */
public final class DistortedIntentDrawback implements UniquenessDrawback {
    private final float[] chance;
    private final int backfireFrom;
    private final IntToDoubleFunction backfire;
    private final String backfireName;

    public DistortedIntentDrawback(float[] chance, int backfireFrom, String backfireName, IntToDoubleFunction backfire) {
        this.chance = chance;
        this.backfireFrom = backfireFrom;
        this.backfire = backfire;
        this.backfireName = backfireName;
    }

    @Override
    public Component describe() {
        return Component.literal("Distorted intent: some casts are twisted into a different ability (" + Math.round(chance[0] * 100)
                + "% rising to " + Math.round(chance[chance.length - 1] * 100) + "%); at " + backfireName + " half of those land on you.");
    }

    @Override
    public UniquePower distort(Wielder w, UniquePower power) {
        ServerPlayer player = w.player();
        if (player.getRandom().nextFloat() >= w.at(chance)) return power;
        if (w.corruptionLevel() >= backfireFrom && player.getRandom().nextBoolean()) {
            PrinceOfAbolitionFx.disorder(w.level(), player, player, 20, w.key("backfire"));
            player.invulnerableTime = 0;
            player.hurtServer(w.level(), w.uniqueness().damage(w.level()), (float) backfire.applyAsDouble(power.sequence()));
            player.sendOverlayMessage(Component.literal(power.name() + " is distorted, and turns on you.").withStyle(ChatFormatting.DARK_PURPLE));
            return null;
        }
        List<UniquePower> reachable = new ArrayList<>();
        for (UniquePower other : w.uniqueness().powers())
            if (other != power && w.uniqueness().requiredLevel(other.sequence()) <= w.corruptionLevel()) reachable.add(other);
        if (reachable.isEmpty()) return power;
        UniquePower twisted = reachable.get(player.getRandom().nextInt(reachable.size()));
        player.sendOverlayMessage(Component.literal("You meant " + power.name() + ". " + twisted.name() + " comes out.").withStyle(ChatFormatting.LIGHT_PURPLE));
        return twisted;
    }
}
