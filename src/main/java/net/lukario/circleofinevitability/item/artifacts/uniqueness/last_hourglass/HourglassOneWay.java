package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobFriends;
import net.lukario.circleofinevitability.combat.OneWay;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass.HourglassHolders.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * One Way (part 4), the enemies' side of it: near the holder a foe does not heal, is not cleansed and does not come back from
 * death. combat/OneWay does all of that; this is only the rule that says who is held. What it costs the holder is part 10's.
 *
 *  - Within ONE_WAY_RANGE blocks, half as far from the inventory. Only foes (HourglassFoes.isFoe): never the holder, their
 *    friends, tamed animals or servants.
 *  - The hourglass counts as Sequence ONE_WAY_RANK, or as its holder's own Sequence if that is stronger: only a power of a
 *    stronger one still (Sequence 0) cleanses a foe here. Nobody gets past a holder of Sequence 0. Plain healing never does.
 *
 * The rule is asked for everything that lives, every tick. So the holders are remembered (HourglassHolders), distance comes
 * before anything else, and whether something is a foe is known for FOE_FOR ticks. That memory also answers for a creature
 * that is dying, which is nobody's foe any more by then.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HourglassOneWay implements UniquenessBoon {

    static final HourglassOneWay BOON = new HourglassOneWay();

    /** How long a foe is known as one (ticks), and how long after its death. */
    private static final int FOE_FOR = 10, DYING_FOR = 40;

    private record Known(UUID holder, boolean foe, long at) {}

    private static final Map<UUID, Known> KNOWN = new HashMap<>();

    private HourglassOneWay() {}

    /** Once, from HourglassWiring. */
    static void connect() {
        OneWay.addRule(new OneWay.Rule() {
            @Override public boolean holds(LivingEntity entity) { return isHeld(entity); }
            @Override public boolean yields(LivingEntity entity, LivingEntity to) { return isOvercome(entity, to); }
            @Override public void refused(LivingEntity entity) { HourglassFx.oneWay(entity); }
        });
    }

    @Override
    public Component describe() {
        return Component.literal("One Way: enemies within " + (int) HourglassTuning.ONE_WAY_RANGE + " blocks can't heal, cleanse or come back from death.");
    }

    // =========================
    // Who is held
    // =========================

    /** Whether some hourglass near holds this one. Cheap: it is asked all the time. */
    static boolean isHeld(LivingEntity entity) {
        for (Holder holder : HourglassHolders.all()) if (holds(holder, entity)) return true;
        return false;
    }

    private static boolean holds(Holder holder, LivingEntity entity) {
        ServerPlayer player = holder.player();
        double reach = HourglassTuning.ONE_WAY_RANGE * holder.power();
        return player != entity && player.level() == entity.level() && player.distanceToSqr(entity) <= reach * reach
                && holder.isHere() && isFoe(player, entity);
    }

    private static boolean isFoe(ServerPlayer player, LivingEntity entity) {
        long now = entity.level().getGameTime();
        Known known = KNOWN.get(entity.getUUID());
        boolean alive = entity.isAlive();
        if (known != null && known.holder.equals(player.getUUID()) && now >= known.at && now - known.at < (alive ? FOE_FOR : DYING_FOR)) return known.foe;
        if (!alive) return Spells.isFoe(player, entity) && !Spells.isFriend(player, entity) && !MobFriends.isFriendMob(entity);
        boolean foe = HourglassFoes.isFoe(player, entity);
        KNOWN.put(entity.getUUID(), new Known(player.getUUID(), foe, now));
        return foe;
    }

    /** Whether this one is strong enough to turn 'entity' back in spite of every hourglass that holds it. */
    private static boolean isOvercome(LivingEntity entity, LivingEntity by) {
        int sequence = SequenceGap.sequenceOf(by);
        for (Holder holder : HourglassHolders.all())
            if (sequence >= Math.min(HourglassTuning.ONE_WAY_RANK, SequenceGap.sequenceOf(holder.player())) && holds(holder, entity)) return false;
        return true;
    }

    // =========================
    // Moments
    // =========================

    @SubscribeEvent
    public static void onHourglassOneWayTick(TickEvent.ServerTickEvent.Post event) {
        if (event.server().getTickCount() % 200 == 0) KNOWN.clear();                    // the dead and the gone
    }

    @SubscribeEvent
    public static void onHourglassOneWayStops(ServerStoppingEvent event) {
        KNOWN.clear();
    }
}
