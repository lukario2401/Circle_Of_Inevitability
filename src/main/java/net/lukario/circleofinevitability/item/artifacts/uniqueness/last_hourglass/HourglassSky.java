package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.FogVeil;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The sky and the air of an unsealed Last Hourglass (part 9): the light changes with each Hour, and at Ragnarok ash falls and the
 * wind blows. HourglassFx starts and ends it; nobody else needs this class.
 *
 *   Morning    the sky as it is
 *   Noon       a white, dry haze
 *   Dusk       rust
 *   Midnight   dark as ash, the last light behind dunes and broken towers all round the horizon, a little ash in the air
 *   Ragnarok   darker still, falling ash and embers, wind
 *
 * The holder sees it and whoever is within RANGE blocks of them (at Ragnarok: within its circle, if that is wider); under two skies the darker one counts. It is
 * all sent again before it runs out (the haze is combat/FogVeil, the horizon a model that goes with its viewer), so it lifts by
 * itself within two seconds when nothing renews it: the end of a fight, sealing, a death, a logout, another world, walking away.
 * No bar and no countdown anywhere.
 *
 *   HourglassSky.Hooks.UNSEALED = LastHourglass::unsealed;      // HourglassWiring: a sky whose glass is whole again goes within a second
 *   LastHourglass.onEnd((player, why) -> HourglassFx.ended(player));      // ... and at once with this
 *   HourglassSky.hourOver(player)   HourglassSky.ragnarokOver(player)   HourglassSky.shownTo(viewer)
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HourglassSky {

    /** What the looks ask the other parts. The default never ends a sky by itself. */
    public static final class Hooks {
        /** False: this player's glass is whole (or put away), their sky goes. Asked once a second. */
        public static Predicate<Player> UNSEALED = player -> true;

        private Hooks() {}
    }

    /** One look of the sky: the colour of the haze, how far one sees clearly and at all (blocks). */
    public record Look(String name, int rgb, float near, float far) {}

    public static final Look NOON = new Look("noon", 0xEDE6D3, 30, 170), DUSK = new Look("dusk", 0xB5683F, 24, 140), MIDNIGHT = new Look("midnight", 0x3A302B, 20, 120),
            RAGNAROK_SMALL = new Look("ragnarok_small", 0x4A3A33, 18, 110), RAGNAROK_GREAT = new Look("ragnarok_great", 0x241C1A, 14, 90);

    /** How far from the holder others see it (blocks). */
    public static final double RANGE = 48;
    /** Ticks between renewals, and how long each haze lasts without another. */
    private static final int RENEW = 20, LASTS = 40;
    /** The horizon is drawn anew this often, each time for a little longer; how long it takes to come up and go. */
    private static final int HORIZON_EVERY = 180, HORIZON_FADE = 24;
    /** The horizon's size: its light stands 52 blocks away (the model's own radius is 2.75). */
    private static final float HORIZON_WIDE = 19f, HORIZON_HIGH = 9f;
    /** The wind's sound joins with itself after 6 seconds (sounds.py: LOOP); it is sent a breath earlier. */
    private static final int WIND_TICKS = 118;
    /** Ash is let fall this often; so many flakes each time for each viewer (small, great, a quiet Midnight). */
    private static final int ASH_EVERY = 5, ASH_SMALL = 3, ASH_GREAT = 6;
    /** One in so many of them still burns; a large flake (a model) every so many ticks. */
    private static final int EMBER_IN = 9, LARGE_EVERY = 30;

    private static final String HORIZON_TAG = "last_hourglass_horizon";

    static final ParticleFx FALLING_ASH = ParticleFx.of("fx/decay_ash", "fx/ash", "fx/second_law/flake")
            .color(0xF08C8A84).endColor(0x004A4843).size(0.09f).endSize(0.07f).sizeRandom(0.6f)
            .lifetime(76, 30).gravity(0.035f).friction(0.96f).spin(5f).randomRotation();
    static final ParticleFx FALLING_EMBER = ParticleFx.of("fx/spark")
            .color(0xFFFFB260).endColor(0x00C8552B).size(0.045f).endSize(0.02f).sizeRandom(0.5f)
            .lifetime(50, 24).gravity(0.02f).friction(0.96f).glow().randomRotation();
    private static final ModelFx HORIZON = ModelFx.of("last_hourglass/ember_horizon").scale(HORIZON_WIDE, HORIZON_HIGH, HORIZON_WIDE).glow().unshaded().seeThrough().tag(HORIZON_TAG);
    private static final ModelFx LARGE_FLAKE = ModelFx.of("last_hourglass/ash_flake").pivot(8, 8, 8).frames(3).glow();

    /** One holder's sky. */
    private static final class Sky {
        final ServerPlayer holder;
        final ServerLevel level;
        int hour;
        long ragnarokUntil;
        double radius;
        boolean great;

        Sky(ServerPlayer holder, ServerLevel level) {
            this.holder = holder;
            this.level = level;
        }

        boolean ragnarok() { return level.getGameTime() < ragnarokUntil; }
        double range() { return ragnarok() ? Math.max(RANGE, radius) : RANGE; }

        @Nullable Look look() {
            if (ragnarok()) return great ? RAGNAROK_GREAT : hour >= 3 ? MIDNIGHT : RAGNAROK_SMALL;
            return switch (hour) {
                case 1 -> NOON;
                case 2 -> DUSK;
                case 3 -> MIDNIGHT;
                default -> null;
            };
        }

        /** Of two skies the later one counts. */
        int weight() { return ragnarok() ? great ? 5 : 4 : hour; }
    }

    /** What one viewer sees now. */
    private static final class Shown {
        final ServerPlayer viewer;
        final ServerLevel level;
        Look look;
        long horizonUntil, windUntil;

        Shown(ServerPlayer viewer, ServerLevel level) {
            this.viewer = viewer;
            this.level = level;
        }
    }

    private static final Map<UUID, Sky> SKIES = new HashMap<>();
    private static final Map<UUID, Shown> SHOWN = new HashMap<>();
    /** Game tests only: what the hook is to answer for these players, who hold no hourglass. */
    static final Map<UUID, Boolean> TESTED = new HashMap<>();

    private HourglassSky() {}

    // =========================
    // Called by HourglassFx
    // =========================

    /** This player's Hour is this one now (0 Morning .. 3 Midnight). */
    static void hour(Player player, int hour) {
        Sky sky = skyOf(player);
        if (sky == null) return;
        sky.hour = Math.max(0, Math.min(3, hour));
        renew(sky.level);
    }

    /** Ragnarok round this player for so long. Without an Hour (sealed) it comes and goes by itself. */
    static void ragnarok(Player player, double radius, int ticks, boolean great) {
        Sky sky = skyOf(player);
        if (sky == null || ticks <= 0) return;
        sky.radius = Math.max(0, radius);
        sky.great = great;
        sky.ragnarokUntil = sky.level.getGameTime() + ticks;
        renew(sky.level);
    }

    /** Ragnarok is over: the Hour's own sky again. */
    static void ragnarokEnds(Player player) {
        Sky sky = player == null ? null : SKIES.get(player.getUUID());
        if (sky == null) return;
        sky.ragnarokUntil = 0;
        if (sky.hour == 0) SKIES.remove(player.getUUID());
        renew(sky.level);
    }

    /** All of it is over: the sky as it was. Safe for everyone, always. */
    static void ends(Player player) {
        Sky sky = player == null ? null : SKIES.remove(player.getUUID());
        if (sky != null) renew(sky.level);
    }

    private static @Nullable Sky skyOf(Player player) {
        if (!(player instanceof ServerPlayer holder) || !(player.level() instanceof ServerLevel level) || !player.isAlive()) return null;
        Sky sky = SKIES.get(player.getUUID());
        if (sky == null || sky.level != level || sky.holder != holder) SKIES.put(player.getUUID(), sky = new Sky(holder, level));
        return sky;
    }

    // =========================
    // Asking
    // =========================

    /** True while this player's own hourglass holds up a sky (not one they only stand under). */
    public static boolean isUp(Player player) {
        return player != null && SKIES.containsKey(player.getUUID());
    }

    /** The Hour whose sky is over this holder (0 also when there is none). */
    public static int hourOver(Player player) {
        Sky sky = player == null ? null : SKIES.get(player.getUUID());
        return sky == null ? 0 : sky.hour;
    }

    public static boolean ragnarokOver(Player player) {
        Sky sky = player == null ? null : SKIES.get(player.getUUID());
        return sky != null && sky.ragnarok();
    }

    /** What this player sees over them now, or null: the sky as it is. */
    public static @Nullable Look shownTo(Player viewer) {
        Shown shown = viewer == null ? null : SHOWN.get(viewer.getUUID());
        return shown == null ? null : shown.look;
    }

    // =========================
    // Showing it
    // =========================

    @SubscribeEvent
    public static void onHourglassSkyLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (SKIES.isEmpty() && SHOWN.isEmpty() || !(event.level() instanceof ServerLevel sl)) return;
        long time = sl.getGameTime();
        if (time % RENEW == 0) renew(sl);
        if (time % ASH_EVERY == 0) for (Shown shown : SHOWN.values()) if (shown.level == sl && here(shown.viewer, sl)) air(shown, time);
    }

    private static boolean here(ServerPlayer player, ServerLevel sl) {
        return player.isAlive() && !player.isRemoved() && !player.hasDisconnected() && player.level() == sl;
    }

    /** Whoever stands under a sky in this world gets it (again); whoever does not any more is let go. */
    private static void renew(ServerLevel sl) {
        for (Iterator<Sky> it = SKIES.values().iterator(); it.hasNext(); ) {
            Sky sky = it.next();
            if (sky.level != sl) continue;
            if (!here(sky.holder, sl) || !sky.ragnarok() && (sky.hour == 0 || !unsealed(sky.holder))) it.remove();
        }
        for (ServerPlayer viewer : sl.players()) {
            if (!here(viewer, sl)) continue;
            Sky over = null;
            for (Sky sky : SKIES.values()) {
                if (sky.level != sl || sky.look() == null || viewer.distanceToSqr(sky.holder) > sky.range() * sky.range()) continue;
                if (over == null || sky.weight() > over.weight()) over = sky;
            }
            if (over != null) show(sl, viewer, over);
            else clear(viewer);
        }
        for (Shown shown : List.copyOf(SHOWN.values())) if (shown.level == sl && !here(shown.viewer, sl)) clear(shown.viewer);
    }

    private static boolean unsealed(ServerPlayer holder) {
        Boolean tested = TESTED.get(holder.getUUID());
        if (tested != null) return tested;
        try {
            return Hooks.UNSEALED.test(holder);
        } catch (RuntimeException e) {
            return false;                                                                         // a broken part never leaves a sky behind
        }
    }

    private static void show(ServerLevel sl, ServerPlayer viewer, Sky sky) {
        Shown shown = SHOWN.get(viewer.getUUID());
        if (shown == null || shown.level != sl || shown.viewer != viewer) SHOWN.put(viewer.getUUID(), shown = new Shown(viewer, sl));
        Look look = sky.look();
        shown.look = look;
        FogVeil.show(viewer, look.rgb, look.near, look.far, LASTS);
        long now = sl.getGameTime();
        if (look == MIDNIGHT || look == RAGNAROK_GREAT) {
            if (now >= shown.horizonUntil) {
                boolean first = shown.horizonUntil == 0;
                shown.horizonUntil = now + HORIZON_EVERY;
                ParticleShapes.modelOnFor(viewer, HORIZON.lifetime(HORIZON_EVERY + HORIZON_FADE).fade(first ? HORIZON_FADE * 2 : HORIZON_FADE, HORIZON_FADE), viewer, Vec3.ZERO, 0f, 0f, 0f);
            }
        } else if (shown.horizonUntil != 0) horizonGoes(shown);
        if (!sky.ragnarok()) shown.windUntil = 0;
        else if (now >= shown.windUntil) {
            shown.windUntil = now + WIND_TICKS;
            HourglassFx.soundFor(viewer, viewer.getEyePosition(), "ragnarok_wind", sky.great ? 0.9f : 0.6f, 1f);
        }
    }

    private static void clear(ServerPlayer viewer) {
        Shown shown = SHOWN.remove(viewer.getUUID());
        if (shown == null || viewer.hasDisconnected()) return;
        FogVeil.lift(viewer);
        horizonGoes(shown);
    }

    private static void horizonGoes(Shown shown) {
        shown.horizonUntil = 0;
        if (shown.viewer.level() instanceof ServerLevel sl) {
            Vec3 at = shown.viewer.position();
            sl.sendParticles(shown.viewer, ModelFx.clearing(shown.viewer, HORIZON_TAG), true, true, at.x, at.y, at.z, 0, 0.0, 0.0, 0.0, 1.0);
        }
    }

    /** Ash in the air round this viewer, for them alone. At most ASH_GREAT particles every ASH_EVERY ticks, and a large flake now and then. */
    private static void air(Shown shown, long time) {
        boolean great = shown.look == RAGNAROK_GREAT, small = shown.windUntil != 0 && !great;
        int flakes = great ? ASH_GREAT : small ? ASH_SMALL : shown.look == MIDNIGHT ? 1 : 0;
        if (flakes == 0) return;
        RandomSource random = shown.viewer.getRandom();
        for (int i = 0; i < flakes; i++) {
            boolean burns = random.nextInt(EMBER_IN) == 0;
            ParticleShapes.spawnFor(shown.viewer, burns ? FALLING_EMBER : FALLING_ASH, round(shown.viewer, random, 11), wind().add(SpellFx.jitter(0.02)));
        }
        if (time % LARGE_EVERY == 0 && (great || small)) {
            int kind = random.nextInt(3);
            ParticleShapes.modelFor(shown.viewer, LARGE_FLAKE.scale(0.9f + random.nextFloat()).lifetime(80).fade(8, 16).during(0, 0, ModelFx.pose().frame(kind))
                    .key(0, ModelFx.pose().up(0).forward(0)).key(80, ModelFx.pose().up(-7f).forward(3f)).during(0, 80, ModelFx.pose().yaw(300).pitch(kind * 120 + 200)), round(shown.viewer, random, 7), random.nextFloat() * 360, 0f, 0f);
        }
    }

    /** The end blows one way. */
    private static Vec3 wind() {
        return new Vec3(0.05, -0.05, 0.03);
    }

    private static Vec3 round(ServerPlayer viewer, RandomSource random, double far) {
        return viewer.position().add(Vec3.directionFromRotation(0, random.nextFloat() * 360).scale(1.5 + random.nextDouble() * far)).add(0, 2.5 + random.nextDouble() * 5, 0);
    }

    // =========================
    // What ends it. A death is seen by renew, within a second: by then it is known whether something saved them.
    // =========================

    @SubscribeEvent
    public static void onHourglassSkyDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) gone(player);
    }

    @SubscribeEvent
    public static void onHourglassSkyLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SHOWN.remove(event.getEntity().getUUID());
        ends(event.getEntity());
    }

    /** Their own sky ends for everyone, and what they saw is lifted. */
    private static void gone(ServerPlayer player) {
        ends(player);
        clear(player);
    }

    @SubscribeEvent
    public static void onHourglassSkyServerStops(ServerStoppingEvent event) {
        SKIES.clear();
        SHOWN.clear();
    }
}
