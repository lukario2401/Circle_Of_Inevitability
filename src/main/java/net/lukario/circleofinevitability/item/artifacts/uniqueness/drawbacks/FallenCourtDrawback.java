package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.FallenCourtier;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.ShadowSoldier;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/**
 * The Fallen Court: corrupted courtiers climb out of the ground to demand tribute. Every everySeconds[level] a wave of
 * perWave[level] (never more than maxAlive[level] at once), their ranks drawn from ranks[level] (0 Barbarian, 1 Lawyer,
 * 2 Briber, 3 Earl). Each asks price[rank] coins within paySeconds; pay it (right-click it with money) and it bows and
 * goes; refuse, or strike it, and it turns on you (FallenCourtier).
 */
public final class FallenCourtDrawback implements UniquenessDrawback {
    private static final String CLOCK = "court_clock";

    private final int[] everySeconds, perWave, maxAlive, price;
    private final int[][] ranks;
    private final int paySeconds, lifetimeTicks;

    public FallenCourtDrawback(int[] everySeconds, int[] perWave, int[] maxAlive, int[][] ranks, int[] price, int paySeconds,
                               int lifetimeTicks) {
        this.everySeconds = everySeconds;
        this.perWave = perWave;
        this.maxAlive = maxAlive;
        this.ranks = ranks;
        this.price = price;
        this.paySeconds = paySeconds;
        this.lifetimeTicks = lifetimeTicks;
    }

    public int price(int rank) {
        return price[Math.clamp(rank, 0, price.length - 1)];
    }

    @Override
    public Component describe() {
        return Component.literal("The Fallen Court: Barbarians, Lawyers, Bribers and Earls rise to demand tribute. Pay them "
                + "in emeralds, gold or diamonds (right-click) within " + paySeconds + " s, or they turn on you; their blows ignore its protection.");
    }

    @Override
    public void second(Wielder w) {
        if (!UniquenessItem.active(this, w)) {
            w.state().putInt(CLOCK, 0);
            return;
        }
        int clock = w.state().getIntOr(CLOCK, 0) + 1;
        if (clock < w.at(everySeconds)) {
            w.state().putInt(CLOCK, clock);
            return;
        }
        w.state().putInt(CLOCK, 0);
        wave(w);
    }

    /** A wave rises now (as many as the level allows). Returns how many rose. */
    public int wave(Wielder w) {
        var player = w.player();
        int count = Math.min(w.at(perWave), w.at(maxAlive) - alive(w));
        int[] pool = ranks[Math.clamp(w.corruptionLevel(), 0, ranks.length - 1)];
        int risen = 0;
        for (int i = 0; i < count; i++) {
            Vec3 at = ShadowSoldier.spotNear(w.level(), player.position(), 3, 7, player.getRandom());
            if (at == null) continue;
            int rank = pool[player.getRandom().nextInt(pool.length)];
            FallenCourtier.rise(w.level(), at, rank, player, price(rank), paySeconds, lifetimeTicks);
            risen++;
        }
        if (risen > 0)
            player.sendSystemMessage(Component.literal(risen == 1 ? "A courtier of the Fallen Court rises, and holds out its hand."
                    : risen + " courtiers of the Fallen Court rise, and hold out their hands.").withStyle(ChatFormatting.GOLD));
        return risen;
    }

    /** The courtiers of this wielder still about. */
    public static int alive(Wielder w) {
        return w.level().getEntitiesOfClass(FallenCourtier.class, w.player().getBoundingBox().inflate(64),
                c -> c.isAlive() && !c.loyal() && w.player().getUUID().equals(c.owner())).size();
    }
}
