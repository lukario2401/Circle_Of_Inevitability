package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.combat.FiledDamage;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Cases;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.status.Rot;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

/**
 * Entropy (part 4): every blow an enemy lands, on anyone, and every ability it uses near the holder costs it a little of itself.
 *
 *  - Within ENTROPY_RANGE blocks it gains ENTROPY_ROT. From the inventory the reach is the same and the Rot half.
 *  - A cast and the blow it lands, or the many hits of one ability, are one act: at most one every ENTROPY_ONCE_IN ticks.
 *  - Of several holders the nearest one's hourglass counts.
 *  - A disease or whatever else works in a body, thorns, and the slow end of someone at 100 Rot are no blows.
 *
 * The Entropy of the Second Law Pathway itself (Sequence 0, SecondLawPassives) is another thing: 1 Rot for each act within 64
 * blocks. It is not touched, and the two add up: 3 within 24 blocks, 1 further off.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HourglassEntropy implements UniquenessBoon {

    static final HourglassEntropy BOON = new HourglassEntropy();

    private static final String JUST_ACTED = "last_hourglass_entropy";

    private HourglassEntropy() {}

    /** Hears every cast (once, from HourglassWiring); blows come by the event below. */
    static void connect() {
        Casts.addAnyCasterListener((caster, sl, cast) -> {
            if (caster instanceof LivingEntity living) acted(living);
        });
    }

    @Override
    public Component describe() {
        return Component.literal("Entropy: each blow or ability an enemy uses within " + (int) HourglassTuning.ENTROPY_RANGE + " blocks gives it "
                + (int) HourglassTuning.ENTROPY_ROT + " Rot.");
    }

    /** This one has struck or cast something. Returns the Rot it got for it. */
    static float acted(LivingEntity actor) {
        if (!actor.isAlive() || Timers.active(actor, JUST_ACTED)) return 0f;
        ServerPlayer holder = holderNear(actor);
        if (holder == null) return 0f;
        Timers.start(actor, JUST_ACTED, HourglassTuning.ENTROPY_ONCE_IN);
        float got = HourglassRot.give(holder, actor, HourglassTuning.ENTROPY_ROT);
        if (got > 0f) HourglassFx.entropy(actor);
        return got;
    }

    /** The nearest holder it is a foe of, or null. */
    private static @Nullable ServerPlayer holderNear(LivingEntity actor) {
        ServerPlayer nearest = null;
        double best = HourglassTuning.ENTROPY_RANGE * HourglassTuning.ENTROPY_RANGE;
        for (HourglassHolders.Holder holder : HourglassHolders.all()) {
            ServerPlayer player = holder.player();
            if (player == actor || player.level() != actor.level()) continue;
            double away = player.distanceToSqr(actor);
            if (away > best || !holder.isHere() || !HourglassFoes.isFoe(player, actor)) continue;
            best = away;
            nearest = player;
        }
        return nearest;
    }

    @SubscribeEvent
    public static void onHourglassEntropyBlow(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (!victim.level().isClientSide() && event.getSource().getEntity() instanceof LivingEntity striker && striker != victim
                && isBlow(victim, event.getSource())) acted(striker);
    }

    /** Something it does now, and not what it did long ago or what somebody else brought on themselves. */
    private static boolean isBlow(LivingEntity victim, DamageSource source) {
        if (FiledDamage.isLanding()) return false;                                               // judged when it struck (FiledHits.filed)
        if (Cases.isOfADisease(source) || source.getDirectEntity() == victim || source.is(DamageTypes.THORNS)) return false;
        return !(Spells.isPiercing(victim) && Rot.atLeast(victim, Rot.Stage.ENDED));             // Rot's own, once a second
    }
}
