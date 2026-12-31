package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Deeds;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Paces;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Blind;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Night Looks Back: the sky opens one eye. Whoever does anything while it looks is struck: every step, blow and cast (combat/Deeds, combat/Paces). Whoever
 * keeps still sinks. A player who crouches has their eyes closed: they see nothing, but it does not see their steps either, and no water rises.
 */
final class NightLooksBack {

    static final double WIDE = 96, STEP = .15;
    static final int LOOKS = 100, EVERY = 5, REST = 10, SECOND = 20;
    static final float STRIKES = 60;
    static final double DROWNS = 2;

    private static final class Sky {
        final LivingEntity you;
        final ServerLevel sl;
        final Vec3 at;
        final double wide;
        final long opens, shuts;
        final Paces paces = new Paces();
        /** When they were struck last, and when they last did anything. */
        final Map<UUID, Long> struck = new HashMap<>(), did = new HashMap<>();

        Sky(LivingEntity you, ServerLevel sl, Vec3 at, double wide) {
            this.you = you;
            this.sl = sl;
            this.at = at;
            this.wide = wide;
            opens = sl.getGameTime() + HorrorFx.EYE_OPEN;
            shuts = opens + LOOKS;
        }

        boolean looks() { return sl.getGameTime() >= opens && sl.getGameTime() < shuts; }

        boolean sees(LivingEntity one) { return one.level() == sl && one.position().distanceTo(at) <= wide && Spells.isEnemy(you, one) && !DarknessPathway.onlyLivesHere(you, one); }
    }

    private static final Map<UUID, Sky> ALL = new HashMap<>();

    static { Deeds.addListener(() -> !ALL.isEmpty(), (who, deed, other, sl) -> did(who, deed)); }

    private NightLooksBack() {}

    static void init() {}

    static boolean isOpen(LivingEntity you) { return ALL.containsKey(you.getUUID()); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (isOpen(player)) return DarknessPathway.refuse(player, "The eye is open already.");
        opens(player, sl, player.position(), WIDE);
        return AbilityWheel.Result.DONE;
    }

    static void opens(LivingEntity you, ServerLevel sl, Vec3 at, double wide) {
        Sky sky = new Sky(you, sl, at, wide);
        ALL.put(you.getUUID(), sky);
        HorrorFx.skyLooks(Eyes.all(sl), sky.at, wide, HorrorFx.EYE_OPEN + LOOKS + HorrorFx.EYE_SHUTS, tag(sky));
        for (ServerPlayer one : sl.players()) if (sky.sees(one)) one.sendOverlayMessage(Component.literal("Do not move. Crouch to close your eyes."));
    }

    private static String tag(Sky sky) { return DarknessPathway.tag("sky", sky.you); }

    static boolean closesEyes(LivingEntity one) { return one instanceof ServerPlayer player && player.isShiftKeyDown() || Blind.isBlind(one); }

    private static void did(LivingEntity who, String deed) {
        // what heals them or that they stand there is nothing they do
        if (deed.equals(Deeds.STILL) || deed.equals(Deeds.HEALS) || deed.equals(Deeds.RUNS) || deed.equals(Deeds.JUMPS) && closesEyes(who)) return;
        for (Sky sky : List.copyOf(ALL.values())) if (sky.looks() && sky.sees(who)) gazes(sky, who);
    }

    /** It has seen it: twice a second at most. */
    private static void gazes(Sky sky, LivingEntity one) {
        long now = sky.sl.getGameTime();
        sky.did.put(one.getUUID(), now);
        if (now - sky.struck.getOrDefault(one.getUUID(), now - REST) < REST) return;
        sky.struck.put(one.getUUID(), now);
        HorrorFx.gaze(Eyes.all(sky.sl), one);
        // a tick later: they may be in the middle of a blow or a cast
        Later.run(sky.sl, 1, () -> { if (one.isAlive() && one.level() == sky.sl) Deeds.quietly(() -> DarknessPathway.strikeFlat(sky.you, one, STRIKES, DarknessPathway.How.PLAIN)); });
    }

    static void tick() {
        if (ALL.isEmpty()) return;
        for (Sky sky : List.copyOf(ALL.values())) {
            long now = sky.sl.getGameTime(), age = now - sky.opens;
            if (now >= sky.shuts || !sky.you.isAlive() || sky.you.isRemoved()) {
                ALL.remove(sky.you.getUUID(), sky);
                if (now < sky.shuts) Eyes.all(sky.sl).clear(sky.at.add(0, 46, 0), tag(sky));
                continue;
            }
            if (now % EVERY != 0) continue;
            boolean second = age >= SECOND && age / EVERY % (SECOND / EVERY) == 0;
            for (LivingEntity one : Spells.enemiesAround(sky.you, sky.sl, sky.at, sky.wide)) {
                if (!sky.sees(one)) continue;
                boolean walks = sky.paces.walked(one) > STEP;
                if (age < 0) continue;
                boolean closed = closesEyes(one);
                if (closed && one instanceof ServerPlayer player) DarknessHud.unseeing(player, EVERY * 3);
                if (closed) continue;
                if (walks) gazes(sky, one);
                else if (second && now - sky.did.getOrDefault(one.getUUID(), sky.opens - SECOND) >= SECOND) {
                    HorrorFx.keepsStill(Eyes.all(sky.sl), one, SECOND + 5, DarknessPathway.tag("still", one));
                    Tide.raise(sky.you, one, DROWNS);
                }
            }
        }
    }

    static void forget(LivingEntity who) {
        Sky sky = ALL.remove(who.getUUID());
        if (sky != null) Eyes.all(sky.sl).clear(sky.at.add(0, 46, 0), tag(sky));
    }

    static void stops() { ALL.clear(); }
}
