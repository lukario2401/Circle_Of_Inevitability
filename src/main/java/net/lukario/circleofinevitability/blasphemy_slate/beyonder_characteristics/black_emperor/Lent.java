package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.BlackEmperor;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniquenesses;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * The crown (item/artifacts/BlackEmperor, the Uniqueness of this Pathway) lends its powers to whoever carries it. What such a power
 * leaves behind once it was cast (a mausoleum, a law, a definition, a shape) asks here instead of BlackEmperorPathway.isBlackEmperor,
 * so that it goes on working for somebody of another Pathway. What a Black Emperor simply is (the passives) is not lent.
 */
public final class Lent {

    private Lent() {}

    /** The crown is on them. */
    public static boolean to(LivingEntity one) { return one instanceof Player player && Uniquenesses.lends(player, BlackEmperorPathway.PATHWAY); }

    /** A Black Emperor of this Sequence, or somebody who carries the crown. */
    static boolean rules(LivingEntity one, int sequence) { return BlackEmperorPathway.isBlackEmperor(one, sequence) || to(one); }

    /** As BlackEmperorPathway.sequenceOf, and 0 with the crown. */
    static int sequenceOf(LivingEntity one) {
        int own = BlackEmperorPathway.sequenceOf(one);
        return own > 0 && to(one) ? 0 : own;
    }

    /** Their Order: what stands because of the crown lasts longer. */
    static int lasts(LivingEntity one, int ticks) { return one instanceof Player player ? Math.round(ticks * BlackEmperor.theirOrder(player)) : ticks; }

    /** A price that is paid after a choice: the crown asks for no spirituality. */
    static boolean pays(ServerPlayer you, int cost) { return to(you) || Spells.paySpirituality(you, cost); }

    // ---------- the crown's price ----------

    /** Entropy: his mausoleums grow so many ticks less this second. */
    public static void wears(ServerPlayer owner, float ticks) { Mausoleums.wears(owner, ticks); }

    /** Would a mausoleum give them back now? */
    public static boolean wouldRise(ServerPlayer owner) { return !Resurrection.ready(owner).isEmpty(); }

    /** The next killing blow, now, is one that no mausoleum answers. */
    public static void doesNotRise(ServerPlayer owner) { Resurrection.fails(owner); }

    /** A mausoleum closes over somebody: it stands after 'rises' ticks. */
    public static void entombs(ServerLevel sl, LivingEntity who, int rises, int ticks, String tag) {
        var stone = BlackEmperorModels.of("mausoleum").scale(.45f).lifetime(ticks).fade(2, 10).tag(tag);
        for (int k = 0; k < 6; k++) stone = stone.key(rises * k / 5, net.lukario.circleofinevitability.particles.fx.ModelFx.pose().frame(k));
        BlackEmperorFx.at(sl, stone, who.position().add(0, -.1, 0), who.getYRot() + 180);
        BlackEmperorSounds.play(sl, who.position(), BlackEmperorSounds.STONE, 2f, .5f);
    }
}
