package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.blade_of_fate;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.AimCreature;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Threats;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.item.artifacts.door.DoorHidden;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraftforge.event.VanillaGameEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What a Blade Of Fate Beyonder is without casting anything.
 *
 *   9 Dreamless            no power of sleep and dreams takes them (status/Slumber), phantoms leave them alone, and the
 *                          threads they hold of whoever they look at show
 *   8 Musician             they hear hidden and invisible creatures within 12 blocks
 *   7 Danger Premonition   a thread twitches about a second before a blow, a shot or a blast lands
 *   6 Mute                 their steps and swings make no vibration: sculk sensors and wardens do not hear them
 *
 * Dreamless and Mute hold for Beyonder mobs of the Pathway too. The effects are in SequencePassives.
 */
public final class BladeOfFatePassives {

    static final double LOOK_RANGE = 48, LOOK_ANGLE = 6;
    static final int LOOK_EVERY = 10;

    static final double HEARING = 12;
    static final int HEARD_SHOWN = 30;
    static final int HEARD_SAID_EVERY = 200;                    // "something unseen is near" at most this often

    static final double DANGER_RANGE = 24;
    static final int DANGER_AHEAD = 20, DANGER_EVERY = 4;
    static final int DANGER_SAME = 60;                          // the same danger is felt again only after this
    static final int DANGER_ANY = 15;                           // and two different ones are at least this far apart

    private static final String THREADS = "blade_of_fate_threads", HEARD = "blade_of_fate_heard", FELT = "blade_of_fate_felt";

    /** Whose threads show on the player's screen, and what they were told last. */
    private record Shown(LivingEntity target, int count, int most) {}

    private static final PlayerMap<Shown> SHOWN = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT);
    /** The dangers each player has felt already: whose, and until when it is not said again. */
    private static final PlayerMap<Map<UUID, Long>> DANGERS = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);

    private BladeOfFatePassives() {}

    // =========================
    // 9: Dreamless
    // =========================

    /** They sleep without dreams: nothing that works through sleep or dreams takes hold. */
    static boolean isDreamless(LivingEntity one) {
        return BladeOfFate.isBladeOfFate(one, BladeOfFate.DREAMLESS);
    }

    /** SequencePassives, once a second: no phantom comes for them, however long they stay awake. */
    public static void dreamless(Player who) {
        if (!(who instanceof ServerPlayer player)) return;
        player.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
        for (Mob mob : LoseTrack.chasing(player, 64)) if (mob instanceof Phantom) mob.setTarget(null);
    }

    // =========================
    // 9: the threads they hold
    // =========================

    static void showThreads(ServerPlayer player, ServerLevel sl) {
        Shown before = SHOWN.get(player);
        LivingEntity target = isDreamless(player) && !FateThreads.of(player).isEmpty() ? AimCreature.pick(player, sl, LOOK_RANGE, LOOK_ANGLE) : null;
        int count = target == null ? 0 : FateThreads.count(player, target);
        if (count <= 0) {
            hideThreads(player, before);
            return;
        }
        int most = FateThreads.cap(player);
        if (before != null && before.target != target) BladeOfFateFx.strands(player, before.target, 0, before.most);
        if (before == null || before.count != count || before.most != most)
            HudCounter.show(player, THREADS, BladeOfFateFx.SMALL + "thread", "Threads", count, most, BladeOfFateFx.SILVER & 0xFFFFFF);
        BladeOfFateFx.strands(player, target, count, most);
        SHOWN.put(player, new Shown(target, count, most));
    }

    private static void hideThreads(ServerPlayer player, @Nullable Shown before) {
        if (before == null) return;
        SHOWN.remove(player);
        HudCounter.hide(player, THREADS);
        BladeOfFateFx.strands(player, before.target, 0, before.most);
    }

    /** How many threads the player's screen shows now (0: the counter is hidden). */
    static int threadsShown(Player player) {
        Shown shown = SHOWN.get(player);
        return shown == null ? 0 : shown.count;
    }

    // =========================
    // 8: hearing what hides
    // =========================

    /** SequencePassives, once a second: whoever hides within HEARING blocks is outlined for them. */
    public static void hearHidden(Player who) {
        if (who instanceof ServerPlayer player && player.level() instanceof ServerLevel sl) hidden(player, sl);
    }

    static List<LivingEntity> hidden(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> heard = Spells.livingAround(player, sl, player.position(), HEARING);
        heard.removeIf(e -> !(e.isInvisible() || Concealment.isHidden(e) || Unnoticed.isUnnoticed(e))
                || DoorHidden.isHidden(e) || Information.blocked(player, e));       // the Spirit World makes no sound here
        LivingEntity nearest = null;
        for (LivingEntity one : heard) {
            EntitySight.show(player, one, HEARD_SHOWN);
            if (!Spells.isFriend(player, one) && (nearest == null || one.distanceToSqr(player) < nearest.distanceToSqr(player))) nearest = one;
        }
        if (nearest != null && !Timers.active(player, HEARD)) {
            Timers.start(player, HEARD, HEARD_SAID_EVERY);
            player.sendOverlayMessage(Component.literal("You hear something unseen ").append(Threats.side(player, nearest.position()))
                    .append(".").withStyle(ChatFormatting.AQUA));
        }
        return heard;
    }

    // =========================
    // 7: Danger Premonition
    // =========================

    /** Feels the first danger that has not been felt yet. True when one was. */
    static boolean premonition(ServerPlayer player, ServerLevel sl) {
        if (Timers.active(player, FELT)) return false;
        List<Threats.Threat> coming = Threats.incoming(player, sl, DANGER_RANGE, DANGER_AHEAD);
        long now = sl.getGameTime();
        Map<UUID, Long> felt = DANGERS.get(player);
        if (felt != null) felt.values().removeIf(until -> until <= now);
        for (Threats.Threat threat : coming) {
            if (felt != null && felt.containsKey(threat.source().getUUID())) continue;
            if (felt == null) DANGERS.put(player, felt = new HashMap<>());
            felt.put(threat.source().getUUID(), now + DANGER_SAME);
            Timers.start(player, FELT, DANGER_ANY);
            BladeOfFateFx.premonition(player, threat.from());
            if (!Threats.inView(player, threat.from()))
                player.sendOverlayMessage(Component.literal("Danger ").append(Threats.side(player, threat.from())).append(".").withStyle(ChatFormatting.RED));
            return true;
        }
        return false;
    }

    // =========================
    // 6: Mute
    // =========================

    /** What a body gives away by moving, fighting and using things. Blocks it breaks and doors it opens are still heard. */
    private static final List<Holder<GameEvent>> SOUNDS = List.of(GameEvent.STEP, GameEvent.HIT_GROUND, GameEvent.SWIM, GameEvent.SPLASH,
            GameEvent.FLAP, GameEvent.ELYTRA_GLIDE, GameEvent.BOUNCE, GameEvent.TELEPORT, GameEvent.ENTITY_ACTION, GameEvent.ENTITY_DAMAGE,
            GameEvent.EQUIP, GameEvent.UNEQUIP, GameEvent.EAT, GameEvent.DRINK, GameEvent.ITEM_INTERACT_START,
            GameEvent.ITEM_INTERACT_FINISH, GameEvent.PROJECTILE_SHOOT);

    /** True: nobody hears it. */
    static boolean isMuted(@Nullable Entity cause, GameEvent event) {
        if (!(cause instanceof LivingEntity one) || !BladeOfFate.isBladeOfFate(one, BladeOfFate.MUTE)) return false;
        for (Holder<GameEvent> sound : SOUNDS) if (sound.value() == event) return true;       // by identity: two events of one radius are equal
        return false;
    }

    // =========================
    // Events
    // =========================

    static void tick(ServerPlayer player, ServerLevel sl) {
        EntitySight.tick(player);                               // the outlines of Feel the Flow and of hearing run out
        if (player.tickCount % LOOK_EVERY == 0) showThreads(player, sl);
        if (player.tickCount % DANGER_EVERY == 0 && !player.isSpectator() && !player.isCreative()
                && BladeOfFate.isBladeOfFate(player, BladeOfFate.FATE_PRYER)) premonition(player, sl);
    }

    /** True stops the blow. */
    static boolean attacked(LivingAttackEvent event) {
        return false;
    }

    static void hurt(LivingHurtEvent event) {}

    static void clearState(Player player) {
        DANGERS.remove(player);
        Timers.clear(player, HEARD);
        Timers.clear(player, FELT);
        EntitySight.clear(player);
        if (player instanceof ServerPlayer one) hideThreads(one, SHOWN.get(one));
    }

    /** What only the passives listen to. */
    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class PassiveEvents {

        static {
            Slumber.addImmunity(BladeOfFatePassives::isDreamless);
        }

        private PassiveEvents() {}

        /** Phantoms are what sleepless dreams send: they never pick a Dreamless. */
        @SubscribeEvent
        public static boolean onDreamlessPhantomTarget(LivingChangeTargetEvent event) {
            return event.getEntity() instanceof Phantom && event.getNewTarget() != null && isDreamless(event.getNewTarget());
        }

        /** A shot leaves someone's hand (Foretell waits for it), and what a Mute does is not heard. */
        @SubscribeEvent
        public static boolean onMuteVibration(VanillaGameEvent event) {
            Entity cause = event.getCause();
            if (cause == null || event.getLevel().isClientSide()) return false;
            if (event.getVanillaEvent() == GameEvent.PROJECTILE_SHOOT.value()) BladeOfFatePrying.usedPower(cause);
            return isMuted(cause, event.getVanillaEvent());
        }
    }
}
