package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLaw;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Likeness;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.StandBack;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.status.Decree;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * One Virus (sealed and unsealed): a killing blow finds nobody, and the holder stands up out of the nearest creature that is
 * sick with their Living Sand, in its place, with half their health (a quarter while the hourglass is only carried) and
 * cleansed. The creature dies of it; a boss or a player loses 20% of its health. Once every ONE_VIRUS_EVERY_SECONDS: the
 * wait is saved with the player and never shown.
 *
 * All or nothing: it is settled whom they step out of and where they will stand before anything is spent. A creature with no
 * safe ground near it is passed over for the next. Where they can't be moved they stand up where they fell, if that is safe.
 *
 * A return from death: refused by /kill, piercing blows, the hourglass's own prices, a Decree against Resurrection and
 * anybody's One Way (combat/OneWay, The Arrow too). It may catch a fall into the void. When it is asked: SavedByTheGlass.
 */
public final class OneVirus {
    /** Its line in the tooltip. The save itself is not a boon's: see SavedByTheGlass. */
    static final UniquenessBoon BOON = () -> Component.literal("One Virus: every " + HourglassTuning.ONE_VIRUS_EVERY_SECONDS / 60
            + " min, a killing blow makes you stand up out of the nearest creature sick with your sand, at half health. It dies of it.");

    /** In the Uniqueness's saved state of the player: kept through death, a relog and another hourglass. */
    private static final String READY = "one_virus_ready";
    /** So many of the nearest sick are tried for safe ground. */
    private static final int TRIED = 6;

    /** Whom they step out of, and where they will stand (null: where they fell). */
    private record Way(LivingEntity host, @Nullable Vec3 at) {}

    private static boolean steppingOut;

    private OneVirus() {}

    /** True while the host pays for it: a share of its health, and no blow of the holder's. */
    static boolean isSteppingOut() {
        return steppingOut;
    }

    /** True when it is not waiting. */
    public static boolean ready(ServerPlayer player) {
        return !timer(player).active(READY);
    }

    /** Ready again at once (tests). */
    static void refresh(ServerPlayer player) {
        timer(player).clear(READY);
    }

    private static Timers.Holder timer(ServerPlayer player) {
        return Timers.of(LastHourglass.UNIQUENESS.state(player), player.level().getGameTime());
    }

    /** They are dying of 'source': true, and they stand again. False: nothing was spent. */
    public static boolean save(ServerPlayer player, DamageSource source) {
        float power = LastHourglass.power(player);
        if (power <= 0 || !ready(player) || !(player.level() instanceof ServerLevel sl)) return false;
        DeathSaves.Check check = DeathSaves.check(player, source).price(LastHourglass.UNIQUENESS).voidToo().rules(Decree.Rule.RESURRECTION);
        if (!check.ok()) return false;
        Way way = wayOut(player, sl);
        if (way == null || !check.claim()) return false;

        LivingEntity host = way.host;
        String name = host.getDisplayName().getString();
        Vec3 fell = player.position();
        timer(player).start(READY, HourglassTuning.ONE_VIRUS_EVERY_SECONDS * 20);        // first: its death may hurt them again
        StandBack.up(player, HourglassTuning.ONE_VIRUS_HEALTH * power, StandBack.GRACE);
        HourglassFx.oneVirus(player, fell, host);
        DeathSaves.grace(player, DeathSaves.GRACE);                                      // the rest of the volley, true strikes too
        boolean stands;
        steppingOut = true;
        try {
            stands = SecondLaw.standUpOutOf(player, host, way.at)
                    || StandBack.safeHere(player) && SecondLaw.standUpOutOf(player, host, null);
        } finally {
            steppingOut = false;
        }
        if (!stands) {                                                                   // (wayOut asked: something new stopped it)
            refresh(player);
            DeathSaves.endGrace(player);
            player.setHealth(0);
            return false;
        }
        Spells.tell(player, Component.literal("You stand up out of " + name + "."));
        SavedByTheGlass.tell(player, SavedByTheGlass.By.ONE_VIRUS);
        return true;
    }

    private static @Nullable Way wayOut(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> sick = new ArrayList<>(LivingSand.sick(player, HourglassTuning.ONE_VIRUS_RANGE));
        sick.removeIf(one -> one == player || !one.isAlive() || one.isRemoved() || one.level() != sl || Likeness.bodyOf(one) != null);
        if (sick.isEmpty()) return null;
        sick.sort(Comparator.comparingDouble(player::distanceToSqr));
        if (!Teleport.isStopped(player)) for (LivingEntity one : sick.subList(0, Math.min(TRIED, sick.size()))) {
            Vec3 at = StandBack.spotNear(player, one.position());
            if (at != null) return new Way(one, at);
        }
        return StandBack.safeHere(player) ? new Way(sick.getFirst(), null) : null;
    }
}
