package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Digestion;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A step up: the emblem opens behind them. And when somebody becomes the Fool, the whole world forgets for one second what it was doing: every creature
 * stops, every hand is empty, and in the chat stands something nobody wanted to write.
 */
final class FoolAscension {

    static final double AROUND = 96;
    /** One of them, from whoever the world picks to whoever stands there. One line more, and it can be that one. %s is a name. */
    static final List<String> TELEGRAMS = List.of("MY DEAREST STOP I THINK OF YOU EVERY DAY STOP PLEASE COME HOME STOP YOURS %s",
            "I HAVE NEVER TOLD ANYBODY STOP IT IS YOU STOP IT WAS ALWAYS YOU STOP %s", "THE MOON IS RED TONIGHT AND I MISS YOU STOP DO NOT TELL MY MOTHER STOP %s");
    private static final Until EMPTY = new Until();
    /** Whom it can happen to: everybody. A test narrows it to its own room, or it stops all the tests beside it. */
    static java.util.function.Predicate<LivingEntity> reaches = one -> true;

    private FoolAscension() {}

    static void init() {
        Digestion.addListener((player, sequence) -> {
            if (!FoolPathway.PATHWAY.equals(FoolPathway.pathwayOf(player))) return;
            FormsFx.advance(Eyes.all(player.level()), player, null);
            if (sequence == 0) becomes(player);
        });
    }

    static boolean handsAreEmpty(LivingEntity who) { return EMPTY.is(who); }

    static void becomes(ServerPlayer you) {
        for (ServerLevel sl : you.level().getServer().getAllLevels()) forgets(you, sl);
        ServerPlayer writer = null;
        List<ServerPlayer> others = you.level().getServer().getPlayerList().getPlayers().stream().filter(one -> one != you).toList();
        if (!others.isEmpty()) writer = others.get(you.getRandom().nextInt(others.size()));
        String name = writer == null ? "SOMEBODY" : writer.getGameProfile().name().toUpperCase(java.util.Locale.ROOT);
        LivingEntity over = writer == null ? you : writer;
        Later.run(you.level(), FormsFx.FORGOTTEN, () -> {
            you.level().getServer().getPlayerList().broadcastSystemMessage(Component.literal("§6§oTELEGRAM §r§e" + TELEGRAMS.get(you.getRandom().nextInt(TELEGRAMS.size())).formatted(name)), false);
            you.level().getServer().getPlayerList().broadcastSystemMessage(Component.literal("§7What was that? For a moment nobody knew what they were doing. Somewhere somebody has become the Fool."), false);
            FormsFx.telegram(Eyes.all((ServerLevel) over.level()), over);
        });
    }

    private static void forgets(ServerPlayer you, ServerLevel sl) {
        Map<java.util.UUID, LivingEntity> all = new java.util.LinkedHashMap<>();
        for (ServerPlayer player : sl.players()) for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(AROUND), one -> one.isAlive() && one != you && !one.isSpectator() && reaches.test(one))) all.put(one.getUUID(), one);
        if (all.isEmpty()) return;
        FormsFx.worldForgets(Eyes.all(sl), all.values());
        for (LivingEntity one : all.values()) {
            if (one instanceof Mob mob) {
                if (mob.getTarget() != null) LoseTrack.forget(mob, mob.getTarget());
                mob.getNavigation().stop();
            }
            one.stopUsingItem();
            EMPTY.set(one, FormsFx.FORGOTTEN);
            Root.applyOwned(one, "fool_world_forgets", FormsFx.FORGOTTEN, one instanceof Player ? Set.of(RootRestriction.ATTACK, RootRestriction.ABILITIES) : Set.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK, RootRestriction.ABILITIES));
        }
    }

    static void stops() { EMPTY.clear(); }
}
