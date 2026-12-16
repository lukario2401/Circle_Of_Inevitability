package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Wild Door (a downside of the Door Uniqueness): the Door does not stay shut. Every so often it opens by itself and
 * one of the abilities its bearer has seen (DoorSeen.seen) comes through, weaker than when they call it with R.
 *
 * How it goes, once per second from DRAWBACK.second (all of it in tick()):
 *   1. Wait. Between two wild casts there are GAP_MIN..GAP_MAX seconds (longer when the Door is only in the inventory),
 *      plus a rest after a strong one (REST_SECONDS: nothing after a Sequence 9 ability, five minutes after a Sequence 0).
 *   2. Pick. One seen ability, weighted by its Sequence (WEIGHTS: a Sequence 9 is 200 times as likely as a Sequence 0).
 *      Sequence 0-2 abilities can come through only once every ANGEL_LOCK seconds, 3-4 once every SAINT_LOCK.
 *      Where it will point is decided now too: the nearest enemy, the nearest living thing whoever it is, a random way,
 *      or the bearer themself.
 *   3. Warn. The Door creaks open: particles gather around the bearer (more and darker the stronger the ability),
 *      everyone near hears it, and the bearer reads a countdown. Weak abilities are named; strong ones are only "something
 *      vast". The wind-up is WINDUP_SECONDS long: 1 s for Sequence 9, 8 s for Sequence 0.
 *   4. Cast. The bearer is turned toward the chosen aim on the server for the cast alone (their own view never moves),
 *      DoorSeen.cast runs at STRENGTH (x the Wielder's strength), and their facing is put back.
 *
 * Never in the spirit world: while DoorHidden.isHidden, nothing is picked and a wind-up already running holds, then
 * finishes 2 s after they step out (so they always see it coming). Nor below the world, asleep or dead.
 *
 * Safety: for SAFE_TICKS after a wild cast, a blow the bearer deals themself, or that has no attacker (a fall, a blast,
 * fire, the void), cannot take them below one heart; and if the cast sends them below the world, they are pulled back
 * to where they stood. A wild cast can hurt them, never kill them outright.
 *
 * DoorUniqueness.exempt (Unshadowed helmet, creative...) turns it all off and drops a wind-up in progress.
 *
 * Unsealed (DoorUnsealed), it opens a bit more often: the gap between two wild casts is divided by rate(scale), which
 * takes only UNSEALED_SHARE of DoorWatcher.unsealedScale (a scale of 1.5 makes the gaps 1.3 times shorter). The rest
 * after a strong ability, the angel and saint locks, the warnings and the strength of the cast do not change. A gap
 * already counting down when the Door is unsealed runs out as it was; the next one is shorter.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DoorWildCasting {
    private DoorWildCasting() {}

    // ---------- numbers (index = Sequence, 0 strongest .. 9 weakest)

    /** How likely each seen ability is to be picked, by its Sequence. */
    static final float[] WEIGHTS = {0.5f, 1.5f, 3.5f, 7f, 13f, 22f, 34f, 50f, 70f, 100f};
    /** Seconds of warning before it goes off. */
    static final int[] WINDUP_SECONDS = {8, 6, 5, 4, 3, 3, 2, 2, 1, 1};
    /** Extra seconds of quiet after it went off, on top of the gap. */
    static final int[] REST_SECONDS = {300, 180, 120, 75, 45, 30, 15, 10, 5, 0};
    /** How strong it comes through (1 = cast from R), before the Wielder's own strength. */
    static final float[] STRENGTH = {.35f, .4f, .4f, .45f, .5f, .5f, .55f, .55f, .6f, .6f};

    static final int GAP_MIN = 35, GAP_MAX = 75;
    /** Seconds before another Sequence 0-2 (angel) or 3-4 (saint) ability may come through wild. */
    static final int ANGEL_LOCK = 900, SAINT_LOCK = 300;
    /** Seconds before it tries again when nothing could be cast (nothing seen yet, or the cast would not go off). */
    static final int RETRY = 20;
    /** Seconds a wind-up waits after the bearer leaves the spirit world, or after anything else held it. */
    static final int HOLD = 2;
    static final double RANGE = 16;
    private static final double DEGREES = 180.0 / Math.PI;
    static final int SAFE_TICKS = 100;
    /** How much of the unsealed scale reaches the gaps ("a bit more often", not the full scale). */
    static final float UNSEALED_SHARE = .6f;

    /** Where a wild cast points. */
    enum Aim { ENEMY, ANYONE, RANDOM, SELF }

    // ---------- saved state (in the Uniqueness's per-player state, Wielder.state)

    static final String NEXT = "door_wild_next", PENDING = "door_wild_pending",
            ANGEL_AT = "door_wild_angel_at", SAINT_AT = "door_wild_saint_at";

    // ---------- seams for the game tests (DoorGameTests swaps these and puts them back)

    @FunctionalInterface
    interface Caster { boolean cast(ServerPlayer player, DoorSeen.Seen seen, float strength); }

    static Function<Player, List<DoorSeen.Seen>> seenSource = DoorSeen::seen;
    static Caster caster = DoorSeen::cast;
    static Predicate<Entity> hidden = DoorHidden::isHidden;

    // ---------- live, unsaved: the wind-ups to draw and the safety windows

    record Tell(long start, long at, int sequence) {}
    record Guard(long until, Vec3 from, String dimension) {}

    private static final Map<UUID, Tell> TELLS = new HashMap<>();
    private static final Map<UUID, Guard> GUARDS = new HashMap<>();

    // ---------- the downside

    public static final UniquenessDrawback DRAWBACK = new WildDoorDrawback();

    /** Named so its tooltip line has an id of its own (MeterTooltip keys hidden lines by the class's simple name). */
    public static final class WildDoorDrawback implements UniquenessDrawback {
        private WildDoorDrawback() {}

        @Override
        public Component describe() {
            return Component.literal("Wild Door: now and then the Door opens by itself and a power you have seen comes "
                    + "through, weaker, at whatever is near, a random way, or you. Stronger powers come rarely and creak "
                    + "open slowly, so you see them coming. Never while you walk the spirit world. "
                    + "Unsealed, it opens a bit more often.");
        }

        @Override
        public void second(Wielder w) {
            ServerPlayer player = w.player();
            if (!w.suffering() || !UniquenessItem.bites(this, w)) {
                cancel(player, w.state());
                return;
            }
            if (tick(player, w.state(), w.strength(), w.level().getGameTime())) w.reveal(this);
        }

        @Override
        public void died(Wielder w) {
            cancel(w.player(), w.state());
            w.state().remove(NEXT);
        }
    }

    // ---------- the schedule

    /**
     * One second of the Wild Door for 'player' at game time 'now'. 'strength' is the Wielder's (1 held, less from the
     * inventory). True when a wild cast went off this second.
     */
    static boolean tick(ServerPlayer player, CompoundTag state, float strength, long now) {
        if (exempt(player)) {
            cancel(player, state);
            return false;
        }
        strength = Math.max(.25f, strength);
        CompoundTag pending = state.getCompoundOrEmpty(PENDING);
        if (!pending.isEmpty()) return windUp(player, state, pending, strength, now);

        long next = state.getLongOr(NEXT, 0L);
        long longest = (long) ((GAP_MAX / strength) + REST_SECONDS[0]) * 20L;
        if (next == 0L || next > now + longest) {                // first carry, or a clock that jumped back
            schedule(player, state, strength, now, 0);
            return false;
        }
        if (now < next) return false;
        if (held(player)) {                                       // never picks in the spirit world or below the world
            state.putLong(NEXT, now + HOLD * 20L);
            return false;
        }
        List<DoorSeen.Seen> choices = allowed(state, safeSeen(player), now);
        if (choices.isEmpty()) {
            state.putLong(NEXT, now + RETRY * 20L);
            return false;
        }
        DoorSeen.Seen seen = pick(choices, player.getRandom());
        Aim aim = aim(player.getRandom());
        int sequence = sequence(seen);
        CompoundTag tag = new CompoundTag();
        tag.putString("ability", seen.abilityId());
        tag.putString("pathway", seen.pathwayId());
        tag.putInt("sequence", sequence);
        tag.putString("aim", aim.name());
        tag.putString("name", seen.name().getString());
        tag.putLong("start", now);
        tag.putLong("at", now + WINDUP_SECONDS[sequence] * 20L);
        state.put(PENDING, tag);
        state.remove(NEXT);
        TELLS.put(player.getUUID(), new Tell(now, tag.getLongOr("at", now), sequence));
        warn(player, tag, now, true);
        return false;
    }

    /** A wind-up in progress: hold it, count down, or let it through. */
    private static boolean windUp(ServerPlayer player, CompoundTag state, CompoundTag pending, float strength, long now) {
        int sequence = Mth.clamp(pending.getIntOr("sequence", 9), 0, 9);
        long at = pending.getLongOr("at", now);
        long start = pending.getLongOr("start", now);
        if (held(player)) {
            at = Math.max(at, now + HOLD * 20L);
            pending.putLong("at", at);
            state.put(PENDING, pending);
            TELLS.put(player.getUUID(), new Tell(start, at, sequence));
            return false;
        }
        TELLS.putIfAbsent(player.getUUID(), new Tell(start, at, sequence));    // after a relog
        if (now < at) {
            warn(player, pending, now, false);
            return false;
        }
        state.remove(PENDING);
        TELLS.remove(player.getUUID());
        DoorSeen.Seen seen = find(player, pending);
        Aim aim = parseAim(pending.getStringOr("aim", Aim.RANDOM.name()));
        boolean went = seen != null && fire(player, seen, aim, STRENGTH[sequence] * strength);
        if (!went) {
            player.sendOverlayMessage(Component.literal("The Door shudders and closes again.")
                    .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
            state.putLong(NEXT, now + RETRY * 20L);
            return false;
        }
        if (sequence <= 2) state.putLong(ANGEL_AT, now);
        else if (sequence <= 4) state.putLong(SAINT_AT, now);
        schedule(player, state, strength, now, REST_SECONDS[sequence]);
        return true;
    }

    private static void schedule(ServerPlayer player, CompoundTag state, float strength, long now, int rest) {
        int gap = GAP_MIN + player.getRandom().nextInt(GAP_MAX - GAP_MIN + 1);
        gap = Math.round(gap / strength / rate(DoorWatcher.unsealedScale(player)));   // rarer from the inventory, sooner unsealed
        state.putLong(NEXT, now + (gap + rest) * 20L);
    }

    /** How many times sooner wild casts come for an unsealed 'scale' (1 sealed; 1.3 at a scale of 1.5). */
    static float rate(float scale) {
        return scale > 1f ? 1f + (scale - 1f) * UNSEALED_SHARE : 1f;
    }

    /** Drops a wind-up in progress (put away, exempt, died). The schedule itself is kept. */
    static void cancel(ServerPlayer player, CompoundTag state) {
        state.remove(PENDING);
        TELLS.remove(player.getUUID());
    }

    // ---------- choosing

    static int sequence(DoorSeen.Seen seen) {
        return Mth.clamp(seen.sequence(), 0, 9);
    }

    /** The seen abilities that may come through now (angel and saint ones wait out their lock). */
    static List<DoorSeen.Seen> allowed(CompoundTag state, List<DoorSeen.Seen> seen, long now) {
        long angel = state.getLongOr(ANGEL_AT, Long.MIN_VALUE / 2), saint = state.getLongOr(SAINT_AT, Long.MIN_VALUE / 2);
        boolean angelsOk = now - angel >= ANGEL_LOCK * 20L, saintsOk = now - saint >= SAINT_LOCK * 20L;
        List<DoorSeen.Seen> result = new ArrayList<>();
        for (DoorSeen.Seen s : seen) {
            int q = sequence(s);
            if (q <= 2 && !angelsOk) continue;
            if (q >= 3 && q <= 4 && !saintsOk) continue;
            result.add(s);
        }
        return result;
    }

    /** One of 'seen', weighted by Sequence (WEIGHTS). Null for an empty list. */
    static DoorSeen.Seen pick(List<DoorSeen.Seen> seen, RandomSource random) {
        if (seen.isEmpty()) return null;
        double total = 0;
        for (DoorSeen.Seen s : seen) total += WEIGHTS[sequence(s)];
        double roll = random.nextDouble() * total;
        for (DoorSeen.Seen s : seen) {
            roll -= WEIGHTS[sequence(s)];
            if (roll < 0) return s;
        }
        return seen.get(seen.size() - 1);
    }

    /** 45% the nearest enemy, 15% the nearest living thing whoever it is, 25% a random way, 15% the bearer. */
    static Aim aim(RandomSource random) {
        int roll = random.nextInt(100);
        if (roll < 45) return Aim.ENEMY;
        if (roll < 60) return Aim.ANYONE;
        if (roll < 85) return Aim.RANDOM;
        return Aim.SELF;
    }

    private static Aim parseAim(String name) {
        for (Aim a : Aim.values()) if (a.name().equals(name)) return a;
        return Aim.RANDOM;
    }

    private static List<DoorSeen.Seen> safeSeen(ServerPlayer player) {
        try {
            List<DoorSeen.Seen> seen = seenSource.apply(player);
            return seen == null ? List.of() : seen;
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.error("Door: could not read what {} has seen", player.getName().getString(), e);
            return List.of();
        }
    }

    /** The saved pick, looked up again among what they have seen (it may have been forgotten since). */
    private static DoorSeen.Seen find(ServerPlayer player, CompoundTag pending) {
        String ability = pending.getStringOr("ability", ""), pathway = pending.getStringOr("pathway", "");
        for (DoorSeen.Seen s : safeSeen(player)) {
            if (s.abilityId().equals(ability) && s.pathwayId().equals(pathway)) return s;
        }
        return null;
    }

    // ---------- when it may not happen

    static boolean exempt(Player player) {
        return player.isCreative() || player.isSpectator() || DoorUniqueness.exempt(player);
    }

    /** It waits: in the spirit world, below the world (where the stillness drop leaves them), asleep, dead. */
    static boolean held(ServerPlayer player) {
        return hidden.test(player) || !player.isAlive() || player.isSleeping() || player.isDeadOrDying()
                || player.getY() < player.level().getMinY() + 1;
    }

    // ---------- the cast

    /** Turns the bearer toward 'aim' for the cast, casts 'seen' at 'strength', turns them back. True when it went off. */
    static boolean fire(ServerPlayer player, DoorSeen.Seen seen, Aim aim, float strength) {
        ServerLevel level = (ServerLevel) player.level();
        float yRot = player.getYRot(), xRot = player.getXRot(), head = player.getYHeadRot(), body = player.yBodyRot;
        LivingEntity target = switch (aim) {
            case ENEMY -> nearest(player, level, true);
            case ANYONE -> nearest(player, level, false);
            default -> null;
        };
        if (target == null && aim == Aim.ENEMY) target = nearest(player, level, false);
        float[] facing = facing(player, aim, target);
        GUARDS.put(player.getUUID(), new Guard(level.getGameTime() + SAFE_TICKS, player.position(),
                level.dimension().identifier().toString()));
        boolean went;
        try {
            turn(player, facing[0], facing[1], facing[0]);
            went = caster.cast(player, seen, Mth.clamp(strength, .1f, .99f));   // below 1: DoorSeen treats it as wild (silent, no recovery)
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.error("Door: wild cast of {} failed", seen.abilityId(), e);
            went = false;
        } finally {
            turn(player, yRot, xRot, head);
            player.yBodyRot = body;
        }
        if (!went) {
            GUARDS.remove(player.getUUID());
            return false;
        }
        burst(level, player, sequence(seen));
        String where = switch (aim) {
            case SELF -> " It came through at you.";
            case RANDOM -> " It went off wherever the Door faced.";
            default -> target != null ? " It went for " + target.getDisplayName().getString() + "." : " It went off wherever the Door faced.";
        };
        player.sendOverlayMessage(Component.literal("The Door opened by itself: " + seen.name().getString() + "." + where)
                .withStyle(colour(sequence(seen)), ChatFormatting.ITALIC));
        return true;
    }

    /** The nearest living thing within RANGE that the bearer can see (enemies only if 'enemies'), never one in the spirit world. */
    private static LivingEntity nearest(ServerPlayer player, ServerLevel level, boolean enemies) {
        return Spells.livingAround(player, level, player.position(), RANGE).stream()
                .filter(e -> !hidden.test(e))
                .filter(e -> !enemies || Spells.isEnemy(player, e))
                .filter(player::hasLineOfSight)
                .min(Comparator.<LivingEntity>comparingDouble(player::distanceToSqr).thenComparingInt(Entity::getId))
                .orElse(null);
    }

    /** {yaw, pitch} for the cast. */
    static float[] facing(ServerPlayer player, Aim aim, LivingEntity target) {
        if (aim == Aim.SELF) return new float[]{player.getYRot(), 90f};          // straight down, at their own feet
        if (target == null) {
            RandomSource r = player.getRandom();
            return new float[]{r.nextFloat() * 360f - 180f, -15f + r.nextFloat() * 40f};
        }
        Vec3 eye = player.getEyePosition();
        Vec3 to = target.getBoundingBox().getCenter().subtract(eye);
        double flat = Math.sqrt(to.x * to.x + to.z * to.z);
        float yaw = Mth.wrapDegrees((float) (Mth.atan2(to.z, to.x) * DEGREES) - 90f);
        float pitch = Mth.clamp((float) (-(Mth.atan2(to.y, flat) * DEGREES)), -90f, 90f);
        return new float[]{yaw, pitch};
    }

    private static void turn(ServerPlayer player, float yaw, float pitch, float head) {
        player.setYRot(yaw);
        player.setXRot(pitch);
        player.setYHeadRot(head);
        player.yRotO = yaw;
        player.xRotO = pitch;
    }

    // ---------- the warning

    private static ChatFormatting colour(int sequence) {
        return sequence <= 2 ? ChatFormatting.DARK_RED : sequence <= 4 ? ChatFormatting.DARK_PURPLE : ChatFormatting.LIGHT_PURPLE;
    }

    /** The bearer's countdown and what everyone near hears, once a second while it winds up. */
    private static void warn(ServerPlayer player, CompoundTag pending, long now, boolean first) {
        ServerLevel level = (ServerLevel) player.level();
        int sequence = Mth.clamp(pending.getIntOr("sequence", 9), 0, 9);
        long left = Math.max(0, (pending.getLongOr("at", now) - now + 19) / 20);
        boolean strong = sequence <= 4;
        Aim aim = parseAim(pending.getStringOr("aim", Aim.RANDOM.name()));
        String what = strong ? "Something vast presses against the Door" : pending.getStringOr("name", "A power") + " is coming through the Door";
        String toward = aim == Aim.SELF ? ", and it is turned toward you" : "";
        String text = first ? what + toward + "." : what + toward + "... " + left;
        player.sendOverlayMessage(Component.literal(text).withStyle(colour(sequence), ChatFormatting.ITALIC));
        Vec3 at = player.position();
        float rise = 1f - (float) left / Math.max(1, WINDUP_SECONDS[sequence]);
        if (first) {
            Spells.sound(level, at, SoundEvents.WOODEN_DOOR_OPEN, strong ? 1.2f : .8f, strong ? .45f : .8f);
            if (strong) Spells.sound(level, at, SoundEvents.BEACON_DEACTIVATE, .9f, .5f);
        } else {
            Spells.sound(level, at, SoundEvents.BEACON_POWER_SELECT, strong ? .7f : .4f, .5f + rise * (strong ? .6f : 1.2f));
        }
    }

    /** The door flung open: what everyone near sees and hears as it goes off. */
    private static void burst(ServerLevel level, ServerPlayer player, int sequence) {
        boolean strong = sequence <= 4;
        Vec3 at = player.position().add(0, 1, 0);
        Spells.sound(level, at, SoundEvents.WOODEN_DOOR_CLOSE, 1f, strong ? .5f : 1f);
        Spells.sound(level, at, SoundEvents.BEACON_ACTIVATE, strong ? 1f : .5f, strong ? .6f : 1.4f);
        level.sendParticles(strong ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.PORTAL, at.x, at.y, at.z,
                strong ? 80 : 30, .5, .9, .5, .4);
        if (sequence <= 2) level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 24, .3, .6, .3, .15);
    }

    /** Particles gathering into a door-shaped outline behind the bearer while it winds up. */
    private static void drawTell(ServerLevel level, ServerPlayer player, Tell tell, long now) {
        float progress = Mth.clamp((float) (now - tell.start()) / Math.max(1, tell.at() - tell.start()), 0f, 1f);
        boolean strong = tell.sequence() <= 4;
        ParticleOptions dust = strong ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.PORTAL;
        Vec3 back = Vec3.directionFromRotation(0, player.getYRot()).scale(-.9);
        Vec3 side = new Vec3(-back.z, 0, back.x).normalize();
        Vec3 base = player.position().add(back);
        double width = .55, height = 2.1;
        int points = strong ? 10 : 5;
        for (int i = 0; i < points; i++) {
            // walk the frame (left post, lintel, right post) up to how far the door has opened
            double t = level.getRandom().nextDouble() * (.35 + .65 * progress);
            Vec3 p;
            if (t < .4) p = base.add(side.scale(-width)).add(0, height * (t / .4), 0);
            else if (t < .6) p = base.add(side.scale(-width + 2 * width * ((t - .4) / .2))).add(0, height, 0);
            else p = base.add(side.scale(width)).add(0, height * (1 - (t - .6) / .4), 0);
            level.sendParticles(dust, p.x, p.y, p.z, 1, .02, .02, .02, 0);
        }
        if (tell.sequence() <= 2 && progress > .5) {
            Vec3 c = base.add(0, height / 2, 0);
            level.sendParticles(ParticleTypes.SCULK_SOUL, c.x, c.y, c.z, 1, width * .6, height * .3, .05, .01);
        }
    }

    // ---------- events

    @SubscribeEvent
    public static void onWildTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || (TELLS.isEmpty() && GUARDS.isEmpty())) return;
        ServerLevel level = (ServerLevel) player.level();
        long now = level.getGameTime();
        Tell tell = TELLS.get(player.getUUID());
        if (tell != null && now % 3 == 0 && !hidden.test(player)) drawTell(level, player, tell, now);
        guard(player, now);
    }

    /** Within the safety window: a wild cast that dropped them below the world puts them back where they stood. */
    static void guard(ServerPlayer player, long now) {
        Guard guard = GUARDS.get(player.getUUID());
        if (guard == null) return;
        if (now > guard.until()) {
            GUARDS.remove(player.getUUID());
            return;
        }
        ServerLevel level = (ServerLevel) player.level();
        if (player.getY() >= level.getMinY() - 4 || !guard.dimension().equals(level.dimension().identifier().toString())) return;
        if (guard.from().y < level.getMinY() + 1) return;                // they were already down there (the stillness drop)
        if (DoorStillness.isLost(player)) return;                         // the stillness drop put them there on purpose
        if (Teleport.of(player).ignoringTeleportRoots().fallGuard(60).go(level, guard.from())) {
            player.sendOverlayMessage(Component.literal("The Door pulls you back before the void can.")
                    .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
        }
    }

    /** True while a wild cast's safety window is open for them. */
    static boolean guarded(Player player, long now) {
        Guard guard = GUARDS.get(player.getUUID());
        return guard != null && now <= guard.until();
    }

    /** Opens the safety window by hand (game tests). */
    static void openGuard(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        GUARDS.put(player.getUUID(), new Guard(level.getGameTime() + SAFE_TICKS, player.position(), level.dimension().identifier().toString()));
    }

    /** A wild cast never kills its bearer outright: their own blows and blows with no attacker leave them one heart. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onWildDamage(LivingDamageEvent event) {
        if (GUARDS.isEmpty() || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (!guarded(player, player.level().getGameTime())) return;
        Entity attacker = event.getSource().getEntity();
        if (attacker != null && attacker != player) return;
        float most = Math.max(0f, player.getHealth() - 2f);
        if (event.getAmount() > most) event.setAmount(most);
    }

    @SubscribeEvent
    public static void onWildLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TELLS.remove(event.getEntity().getUUID());
        GUARDS.remove(event.getEntity().getUUID());
    }

    /** What is winding up for them right now (null: nothing), for tests and the HUD. */
    static Tell tell(Player player) {
        return TELLS.get(player.getUUID());
    }
}
