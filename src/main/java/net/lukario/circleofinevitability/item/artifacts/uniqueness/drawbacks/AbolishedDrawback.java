package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionFx;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.ShadowSoldier;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.Exile;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Abolished from the world: from minLevel, about once every oneInSeconds seconds the wielder slips out of reality on
 * their own (status/Exile) for 'ticks': they cannot act, nothing can touch them, and they come back up to 'drift'
 * blocks from where they left.
 */
public final class AbolishedDrawback implements UniquenessDrawback {
    private final int minLevel, oneInSeconds, ticks;
    private final double drift;
    private final String levelName;

    public AbolishedDrawback(int minLevel, String levelName, int oneInSeconds, int ticks, double drift) {
        this.minLevel = minLevel;
        this.levelName = levelName;
        this.oneInSeconds = oneInSeconds;
        this.ticks = ticks;
        this.drift = drift;
    }

    @Override public int minLevel() { return minLevel; }

    @Override
    public Component describe() {
        return Component.literal("Abolished: at " + levelName + " you sometimes slip out of the world on your own for "
                + ticks / 20 + " s, and come back somewhere near.");
    }

    @Override
    public void second(Wielder w) {
        if (!UniquenessItem.active(this, w) || Exile.isExiled(w.player())) return;
        if (w.player().getRandom().nextInt(Math.max(1, oneInSeconds)) == 0) abolish(w);
    }

    /** Out of the world now. False if it could not be (creative, already out). */
    public boolean abolish(Wielder w) {
        ServerPlayer player = w.player();
        Vec3 back = ShadowSoldier.spotNear(w.level(), player.position(), 2, drift, player.getRandom());
        if (!Exile.banish(player, ticks, back, (who, level) -> PrinceOfAbolitionFx.exileReturn(level, who))) return false;
        PrinceOfAbolitionFx.exile(w.level(), player);
        player.sendSystemMessage(Component.literal("The world forgets you for a moment.").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        return true;
    }
}
