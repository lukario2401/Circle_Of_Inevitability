package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.combat.SequenceGap;
import net.minecraft.world.entity.LivingEntity;

/**
 * Weight: how much more somebody is than somebody else. 1 for each Sequence above them and 1 for each 5 on one's own Disorder meter,
 * 4 at most. Whoever has defined "I am above" (Definitions) has all 4. An ordinary creature counts as weaker than any Beyonder.
 */
public final class Standing {

    public static final int MOST = 4;

    private Standing() {}

    public static int weight(LivingEntity you, LivingEntity them) {
        if (Definitions.isAbove(you)) return MOST;
        return Math.clamp(Rank.more(you) + (Lent.to(you) ? 1 : 0) + Math.max(0, SequenceGap.of(you, them)) + Exploits.counts(you) / 5, 0, MOST);
    }
}
