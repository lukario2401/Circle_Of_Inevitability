package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawRagnarok;
import net.lukario.circleofinevitability.combat.HealthDrop;
import net.lukario.circleofinevitability.combat.Likeness;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifactItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.network.CConcealPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.status.Rot;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Small and Great Ragnarok of The Last Hourglass (part 8). When a blow takes its holder below RAGNAROK_BELOW of their
 * health with RAGNAROK_FOES enemies within RAGNAROK_CALL_RANGE (or the last of those comes near while they are still that
 * low), every enemy round them rots faster and faster. Then whoever has RAGNAROK_ROT dies, a boss loses health and never
 * its last point, and the others keep what they have rotted.
 *
 *   small    SMALL_SECONDS, SMALL_RADIUS blocks, about 30 Rot in all
 *   great    in its place while unsealed at Midnight: GREAT_SECONDS, GREAT_RADIUS blocks, about 60 Rot in all
 *
 * It goes where the holder goes, so standing up out of a sick creature (One Virus) does not break it. It ends for nothing
 * if they die, log out, change dimension or put the hourglass away, the great one also if it is sealed again. Never at
 * once with the Second Law Pathway's own Ragnarok, whichever came first. Once in RAGNAROK_EVERY_SECONDS, saved.
 *
 *   HourglassRagnarok.running(player)          // one of theirs is running
 *   HourglassRagnarok.isGreat(player)          // ... and it is the great one
 *   HourglassRagnarok.progress(player)         // how far it is, 0 to 1 (0: none). For looks
 *   HourglassRagnarok.begin(player, great)     // now, whatever their health and the wait
 *   HourglassRagnarok.stop(player)             // for nothing
 *
 * Nothing on screen counts it down: the horn (beginning, middle, end), the sky and ash that falls ever thicker tell the time.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HourglassRagnarok {

    /** When it may come again (game time), in the hourglass's saved state: it outlives a relog and a death. */
    private static final String READY = "ragnarok_ready";
    private static final String NAME = "Ragnar\u00f6k";

    /**
     * What the other parts say, for this one and for Certain Death: the Hour, who is an enemy, how Rot is given. The tests
     * put their own in its place, for one player at a time.
     */
    static class Links {
        boolean midnight(ServerPlayer player) {
            return LastHourglass.unsealed(player) && Hours.atLeast(player, Hours.Hour.MIDNIGHT);
        }

        List<LivingEntity> foes(ServerPlayer player, double radius) {
            return HourglassFoes.near(player, radius);
        }

        boolean isFoe(ServerPlayer player, LivingEntity one) {
            return HourglassFoes.isFoe(player, one);
        }

        void rot(ServerPlayer player, LivingEntity foe, float amount) {
            HourglassRot.give(player, foe, amount);                 // times power, less for the strong and for bosses
        }
    }

    private static final Links REAL = new Links();
    /** For the tests: whose links are not the real ones. */
    static final Map<UUID, Links> TEST_LINKS = new HashMap<>();

    static Links links(Player player) {
        return TEST_LINKS.isEmpty() ? REAL : TEST_LINKS.getOrDefault(player.getUUID(), REAL);
    }

    private static final class Twilight {
        final ServerPlayer player;
        final ServerLevel sl;
        final boolean great;
        final long began;
        int seconds;                                            // how many have passed

        Twilight(ServerPlayer player, ServerLevel sl, boolean great) {
            this.player = player;
            this.sl = sl;
            this.great = great;
            this.began = sl.getGameTime();
        }

        int length() {
            return seconds(great);
        }

        double radius() {
            return HourglassRagnarok.radius(great);
        }
    }

    private static final Map<UUID, Twilight> RUNNING = new HashMap<>();
    private static boolean connected;

    private HourglassRagnarok() {}

    /** Joins it to the rest (HourglassWiring). Safe to call more than once. */
    static synchronized void connect() {
        if (connected) return;
        connected = true;
        HealthDrop.below(HourglassTuning.RAGNAROK_BELOW, (victim, source, attacker) -> {
            if (victim instanceof ServerPlayer player) tryNow(player);
        });
        LastHourglass.onEnd((player, why) -> {
            if (why != LastHourglass.End.SEALED || isGreat(player)) stop(player);
        });
        SecondLawRagnarok.addRival(caster -> caster instanceof Player player && running(player));
    }

    // =========================
    // Asking
    // =========================

    /** One of theirs is running now. */
    public static boolean running(@Nullable Player player) {
        return player != null && RUNNING.containsKey(player.getUUID());
    }

    /** The great one is running round them. */
    public static boolean isGreat(@Nullable Player player) {
        Twilight twilight = player == null ? null : RUNNING.get(player.getUUID());
        return twilight != null && twilight.great;
    }

    /** How much of it has passed, 0 to 1 (0 when none runs). */
    public static float progress(@Nullable Player player) {
        Twilight twilight = player == null ? null : RUNNING.get(player.getUUID());
        return twilight == null ? 0f : Math.min(1f, (float) twilight.seconds / twilight.length());
    }

    static int seconds(boolean great) {
        return Math.max(1, great ? HourglassTuning.GREAT_SECONDS : HourglassTuning.SMALL_SECONDS);
    }

    static double radius(boolean great) {
        return great ? HourglassTuning.GREAT_RADIUS : HourglassTuning.SMALL_RADIUS;
    }

    /** The Rot each enemy gains in this second (0 is the first), before the hourglass's power and what the enemy is. */
    static float rotIn(int second, boolean great) {
        return rising(HourglassTuning.RAGNAROK_ROT_FIRST, HourglassTuning.RAGNAROK_ROT_LAST, second, great);
    }

    private static float rising(float first, float last, int second, boolean great) {
        int steps = seconds(great) - 1;
        return steps <= 0 ? last : first + (last - first) * second / steps;
    }

    // =========================
    // When it comes
    // =========================

    /** Ticks until it may come again (0: it may). */
    static int waitLeft(ServerPlayer player) {
        long left = state(player).getLongOr(READY, 0L) - player.level().getGameTime();
        return left <= 0 || left > HourglassTuning.RAGNAROK_EVERY_SECONDS * 20L ? 0 : (int) left;    // more: another world's clock
    }

    /** It may come again now. For the tests. */
    static void forgetWait(ServerPlayer player) {
        state(player).remove(READY);
    }

    private static CompoundTag state(ServerPlayer player) {
        return SealedArtifactItem.state(player, LastHourglass.ID);
    }

    /** Begins one if everything it takes is there: low enough, enough enemies near, the hourglass on them, the wait over. */
    static boolean tryNow(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.getHealth() >= player.getMaxHealth() * HourglassTuning.RAGNAROK_BELOW) return false;
        if (LastHourglass.power(player) <= 0 || running(player) || waitLeft(player) > 0) return false;
        Links links = links(player);
        if (links.foes(player, HourglassTuning.RAGNAROK_CALL_RANGE).size() < HourglassTuning.RAGNAROK_FOES) return false;
        if (!begin(player, links.midnight(player))) return false;
        state(player).putLong(READY, player.level().getGameTime() + HourglassTuning.RAGNAROK_EVERY_SECONDS * 20L);
        return true;
    }

    /**
     * Begins one round them, whatever their health. False if one runs already (this or the Second Law Pathway's), if the
     * hourglass is not on them, or if it is to be the great one and the glass is whole. The wait between two is tryNow's.
     */
    public static boolean begin(ServerPlayer player, boolean great) {
        if (running(player) || SecondLawRagnarok.isRunning(player) || !player.isAlive() || !(player.level() instanceof ServerLevel sl)) return false;
        if (LastHourglass.power(player) <= 0 || great && !LastHourglass.unsealed(player)) return false;
        Twilight twilight = new Twilight(player, sl, great);
        RUNNING.put(player.getUUID(), twilight);
        HourglassFx.ragnarokBegins(player, twilight.radius(), twilight.length() * 20, great);       // the first horn with it
        ashFalls(twilight);
        tellInside(twilight);
        return true;
    }

    /** It ends for nothing. */
    public static void stop(@Nullable Player player) {
        Twilight twilight = player == null ? null : RUNNING.remove(player.getUUID());
        if (twilight != null) HourglassFx.ragnarokStops(twilight.player, twilight.radius());
    }

    /** One line over the hotbar of everyone inside, once. */
    private static void tellInside(Twilight twilight) {
        String name = twilight.great ? "The Great " + NAME : NAME, end = Math.round(HourglassTuning.RAGNAROK_ROT) + " Rot";
        for (ServerPlayer one : List.copyOf(twilight.sl.players())) {
            if (one.distanceToSqr(twilight.player) > twilight.radius() * twilight.radius()) continue;
            one.sendOverlayMessage(Component.literal(Spells.isFriend(twilight.player, one)
                    ? name + ". At the last horn every enemy with " + end + " ends."
                    : name + ". At the last horn whoever has " + end + " ends. Get away from " + twilight.player.getDisplayName().getString() + ", or kill them."));
        }
    }

    // =========================
    // While it runs
    // =========================

    static void tick() {
        for (Twilight twilight : List.copyOf(RUNNING.values())) {
            if (!isHeld(twilight)) stop(twilight.player);
            else if (twilight.sl.getGameTime() - twilight.began >= (twilight.seconds + 1) * 20L) second(twilight);
        }
    }

    /** They are alive and here, and it is still on them (and still broken, for the great one). */
    private static boolean isHeld(Twilight twilight) {
        return Spells.casterStillHere(twilight.player, twilight.sl) && LastHourglass.power(twilight.player) > 0
                && (!twilight.great || LastHourglass.unsealed(twilight.player));
    }

    private static void second(Twilight twilight) {
        float rot = rotIn(twilight.seconds, twilight.great);
        for (LivingEntity one : foes(twilight)) if (one.isAlive()) links(twilight.player).rot(twilight.player, one, rot);
        if (RUNNING.get(twilight.player.getUUID()) != twilight) return;                             // it cost them their own life
        twilight.seconds++;
        if (twilight.seconds >= twilight.length()) {
            lastHorn(twilight);
            return;
        }
        ashFalls(twilight);
        if (twilight.seconds == twilight.length() / 2) HourglassFx.ragnarokHorn(twilight.player, 1);
    }

    /** For the tests: so many seconds of it now. */
    static void pass(ServerPlayer player, int seconds) {
        for (int i = 0; i < seconds; i++) {
            Twilight twilight = RUNNING.get(player.getUUID());
            if (twilight != null) second(twilight);
        }
    }

    /** Whoever is round them now, without the faces that an Avatar only wears. */
    private static List<LivingEntity> foes(Twilight twilight) {
        List<LivingEntity> foes = new ArrayList<>(links(twilight.player).foes(twilight.player, twilight.radius()));
        foes.removeIf(one -> Likeness.bodyOf(one) != null);
        return foes;
    }

    /** Thicker each second. */
    private static void ashFalls(Twilight twilight) {
        int each = Math.round(rising(HourglassTuning.RAGNAROK_ASH_FIRST, HourglassTuning.RAGNAROK_ASH_LAST, twilight.seconds, twilight.great));
        SecondLawRagnarok.ashFalls(twilight.sl, twilight.player.position(), twilight.radius(), each);
    }

    // =========================
    // The end
    // =========================

    private static void lastHorn(Twilight twilight) {
        ServerPlayer player = twilight.player;
        RUNNING.remove(player.getUUID());
        float power = LastHourglass.power(player);
        HourglassFx.ragnarokEnds(player, twilight.radius(), twilight.great);                        // the last horn with it
        for (LivingEntity one : foes(twilight)) if (one.isAlive()) judge(player, one, power);
    }

    /** Dead at RAGNAROK_ROT. A boss loses half its Rot in percent of its health, times the hourglass's power. The others: nothing. */
    private static void judge(ServerPlayer player, LivingEntity one, float power) {
        float rot = Rot.of(one);
        if (rot <= 0) return;
        if (HourglassFoes.isBoss(one)) {
            HourglassFx.ragnarokTakes(one, true);
            SecondLawRagnarok.bossLoses(player, one, HourglassTuning.RAGNAROK_BOSS_SHARE * power);
        } else if (rot >= HourglassTuning.RAGNAROK_ROT) {
            HourglassFx.ragnarokTakes(one, false);
            Spells.execute(player, one);
            if (one.isAlive()) PacketHandler.sendToAllClients(new CConcealPacket(one.getId(), 0, true));   // something saved them: seen again
        }
    }

    // =========================
    // Its lines and moments
    // =========================

    /** The line in the tooltip, and the look once a second at whether the last enemy it takes has come near by now. */
    public static final class SmallRagnarok implements UniquenessBoon {
        @Override
        public Component describe() {
            return Component.literal("Small " + NAME + ": below " + percent(HourglassTuning.RAGNAROK_BELOW) + " health with " + HourglassTuning.RAGNAROK_FOES
                    + " enemies near, every enemy within " + Math.round(HourglassTuning.SMALL_RADIUS) + " blocks rots faster and faster for " + HourglassTuning.SMALL_SECONDS
                    + " s. Then all at " + Math.round(HourglassTuning.RAGNAROK_ROT) + " Rot die; bosses only lose health. Every "
                    + HourglassTuning.RAGNAROK_EVERY_SECONDS / 60 + " min.");
        }

        @Override
        public void second(Wielder wielder) {
            tryNow(wielder.player());
        }
    }

    /** The line in the tooltip: tryNow brings the great one by itself. */
    public static final class GreatRagnarok implements UniquenessBoon {
        @Override
        public int minLevel() { return LastHourglass.UNSEALED; }

        @Override
        public Component describe() {
            return Component.literal("Great " + NAME + " (Midnight): what would bring the small one brings the great one: " + HourglassTuning.GREAT_SECONDS
                    + " s, " + Math.round(HourglassTuning.GREAT_RADIUS) + " blocks around you. If you die in it, it ends for nothing.");
        }
    }

    static String percent(float share) {
        return Math.round(share * 100) + "%";
    }

    @SubscribeEvent
    public static void onHourglassRagnarokTick(TickEvent.ServerTickEvent.Post event) {
        if (!RUNNING.isEmpty()) tick();
    }

    @SubscribeEvent
    public static void onHourglassRagnarokStopping(ServerStoppingEvent event) {
        RUNNING.clear();
    }
}
