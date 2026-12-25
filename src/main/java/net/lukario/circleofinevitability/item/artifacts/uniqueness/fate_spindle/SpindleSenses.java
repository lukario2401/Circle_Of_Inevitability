package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictPassives;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.HitForecast;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The spindle's two senses (part 2, sealed and unsealed), fed by one look at what is coming (combat/HitForecast) every SENSES_EVERY ticks.
 *
 *  - FATE SENSATION: a sound and a shiver about a second before a BIG hit, one that would take SENSATION_BIG of the health they have
 *    left. Dormant, half a second before. Not again of the same one for SENSATION_SAME ticks (whoever draws a bow and the arrow that
 *    follows are one), and at least SENSATION_ANY between two. Of several the hardest is told first.
 *  - DANGER PREMONITION: what is aimed at them glows for them alone: whoever draws a bow at them, a burning creeper, a shot on its way
 *    to them, a mob that winds up a power at them. Dormant, half as far. Whoever only runs at them with bare hands does not glow, and
 *    whoever cannot be read does not either.
 *
 * ONE DANGER, ONE WARNING, for a Fate Pryer of the Pathway (Sequence 7 and stronger), who has a Danger Premonition already
 * (EternalEdictPassives): theirs twitches, sounds and speaks as ever. The spindle's adds the bare glow to it, without a look or sound of its
 * own. Fate Sensation speaks only of a big hit that theirs has not announced, theirs comes first when both feel one in the same
 * moment, and what Fate Sensation has told, theirs keeps quiet about.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SpindleSenses {

    /** A glow is given again when it has this little left (ticks). */
    private static final int GLOW_LEFT = 4;

    /** What each bearer has been told of and what they have been shown, each until when. */
    private static final class Felt {
        private final Map<UUID, Long> told = new HashMap<>(), shown = new HashMap<>();
        private long quietUntil;

        private void clean(long now) {
            told.values().removeIf(until -> until <= now);
            shown.values().removeIf(until -> until <= now);
        }
    }

    private static final PlayerMap<Felt> FELT = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);

    private SpindleSenses() {}

    // =========================
    // Looking
    // =========================

    /** One look for both. */
    static void look(ServerPlayer player, ServerLevel sl) {
        float power = FateSpindle.power(player);
        if (power <= 0) return;
        List<HitForecast.Blow> coming = HitForecast.coming(player, sl, SpindleTuning.SENSES_RANGE, SpindleTuning.PREMONITION_AHEAD);
        if (coming.isEmpty()) return;
        warn(player, coming, power);
        glow(player, coming, power);
    }

    private static Felt felt(ServerPlayer player) {
        Felt felt = FELT.computeIfAbsent(player.getUUID(), id -> new Felt());
        felt.clean(player.level().getGameTime());
        return felt;
    }

    // =========================
    // Fate Sensation
    // =========================

    /** Tells them of the hardest big hit that is new to them. Returns it, or null when there is none. */
    static HitForecast.@Nullable Blow warn(ServerPlayer player, List<HitForecast.Blow> coming, float power) {
        long now = player.level().getGameTime();
        Felt felt = felt(player);
        if (now < felt.quietUntil) return null;
        int ahead = Math.round(SpindleTuning.SENSATION_AHEAD * power);
        boolean theirOwn = EternalEdictPassives.hasPremonition(player);
        HitForecast.Blow worst = null;
        for (HitForecast.Blow blow : coming) {
            if (blow.ticks() > ahead || blow.share(player) < SpindleTuning.SENSATION_BIG || worst != null && blow.damage() <= worst.damage()) continue;
            if (!felt.told.containsKey(whose(blow).getUUID()) && !(theirOwn && hasTheirsFelt(player, blow))) worst = blow;
        }
        if (worst == null) return null;
        felt.told.put(whose(worst).getUUID(), now + SpindleTuning.SENSATION_SAME);
        felt.quietUntil = now + SpindleTuning.SENSATION_ANY;
        if (theirOwn) EternalEdictPassives.toldOf(player, whose(worst));
        FateSpindleFx.sensation(player, worst.from(), Math.clamp(worst.share(player), 0f, 1f));
        return worst;
    }

    /** Whose danger it is: a shot is its shooter's, so an archer and the arrow are one. */
    private static Entity whose(HitForecast.Blow blow) {
        LivingEntity by = blow.by();
        return by != null ? by : blow.source();
    }

    private static boolean hasTheirsFelt(ServerPlayer player, HitForecast.Blow blow) {
        return EternalEdictPassives.hasFelt(player, blow.source()) || EternalEdictPassives.hasFelt(player, whose(blow));
    }

    // =========================
    // Danger Premonition
    // =========================

    /** Lets what is aimed at them glow. Returns what was lit anew. */
    static List<Entity> glow(ServerPlayer player, List<HitForecast.Blow> coming, float power) {
        long now = player.level().getGameTime();
        Felt felt = felt(player);
        double range = SpindleTuning.SENSES_RANGE * Math.min(1, power);
        boolean theirOwn = EternalEdictPassives.hasPremonition(player);
        int shown = SpindleTuning.PREMONITION_SHOWN;
        List<Entity> lit = new ArrayList<>();
        for (HitForecast.Blow blow : coming) {
            Entity source = blow.source();
            if (blow.kind() == HitForecast.Kind.STRIKE || source.distanceToSqr(player) > range * range) continue;
            if (!(source instanceof Projectile) && Information.blocked(player, source)) continue;
            Long until = felt.shown.get(source.getUUID());
            if (until != null && until - now > GLOW_LEFT) continue;
            felt.shown.put(source.getUUID(), now + shown);
            EntitySight.extend(player, source, shown);
            if (!theirOwn) FateSpindleFx.premonition(player, source, shown);
            lit.add(source);
        }
        return lit;
    }

    // =========================
    // Time
    // =========================

    // LOW: after the Pathway's own premonition (EternalEdict's tick), which speaks first
    @SubscribeEvent(priority = Priority.LOW)
    public static void onSpindleSensesTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || player.tickCount % SpindleTuning.SENSES_EVERY != 0 || !player.isAlive()
                || player.isSpectator() || player.isCreative() || EternalLife.isAway(player) || !(player.level() instanceof ServerLevel sl)) return;     // (out of the world nothing reaches them)
        look(player, sl);
    }

    /** It left them. What glows goes out by itself within a second. */
    static void ended(ServerPlayer player) {
        FELT.remove(player);
    }

    // =========================
    // Tooltip
    // =========================

    static final class FateSensation implements UniquenessBoon {
        @Override
        public Component describe() {
            return Component.literal("Fate Sensation: a sound and a shiver about a second before a hit that would take "
                    + Math.round(SpindleTuning.SENSATION_BIG * 100) + "% or more of the health you have left. Half as early from the inventory.");
        }
    }

    static final class DangerPremonition implements UniquenessBoon {
        @Override
        public Component describe() {
            return Component.literal("Danger Premonition: whoever draws a bow at you, burning creepers, shots on their way to you and mobs that prepare a power against you glow, for you alone, within "
                    + Math.round(SpindleTuning.SENSES_RANGE) + " blocks. Half as far from the inventory.");
        }
    }
}
