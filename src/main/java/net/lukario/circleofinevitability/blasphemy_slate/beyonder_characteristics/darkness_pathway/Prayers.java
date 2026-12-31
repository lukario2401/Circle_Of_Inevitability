package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Digestion;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.NightSlept;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.Asked;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Prayers (Sequence 3): whoever writes the three lines of the honorific name in the chat is heard, in one message or in three within half a minute. A friend
 * only has to write the name of the one they mean. You see where they are and answer with Calm, a dream, or yourself. The lines: LINES.
 */
final class Prayers {

    static final List<String> LINES = List.of(
            "The Darkness that was there before the first light",
            "The quiet hand that closes every eye",
            "The Mother of concealment and the last night of the world");
    static final int WITHIN = 600, WAITS = 1200, AGAIN = 200, YOURSELF = 8000, CALM = 200, DREAM = 200;

    private record Said(int lines, long until) {}
    private static final Map<UUID, Said> SAID = new HashMap<>();
    /** Who prays to whom, until when: at Sequence 0 all are answered at once. */
    private static final Map<UUID, Map<UUID, Long>> PRAYING = new HashMap<>();

    private Prayers() {}

    static void init() { Digestion.addListener((player, sequence) -> { if (sequence == 3 && DarknessPathway.isDarkness(player, 3)) tells(player); }); }

    /** What others have to say. */
    static void tells(ServerPlayer player) { player.sendSystemMessage(Component.literal("Whoever writes these three lines in the chat is heard by you:\n" + String.join("\n", LINES) + "\nFriends only need to write your name.")); }

    private static String plain(String text) { return text.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_]+", " ").trim(); }

    static void says(ServerPlayer who, String text) {
        String said = " " + plain(text) + " ";
        long now = who.level().getServer().overworld().getGameTime();
        Said before = SAID.get(who.getUUID());
        int lines = before != null && before.until > now ? before.lines : 0, first = lines;
        for (int i = 0; i < LINES.size(); i++) if (said.contains(" " + plain(LINES.get(i)) + " ")) lines |= 1 << i;
        boolean whole = lines == (1 << LINES.size()) - 1;
        if (whole) SAID.remove(who.getUUID());
        else if (lines != first) SAID.put(who.getUUID(), new Said(lines, now + WITHIN));
        for (ServerPlayer you : who.level().getServer().getPlayerList().getPlayers()) {
            if (you == who || !DarknessPathway.isDarkness(you, 3) || DarknessPathway.sequenceOf(you) > 2 && you.level() != who.level()) continue;
            if (whole || Spells.isFriend(you, who) && said.contains(" " + plain(you.getGameProfile().name()) + " ")) heard(you, who, now);
        }
    }

    static List<ServerPlayer> praying(ServerPlayer you) {
        long now = you.level().getServer().overworld().getGameTime();
        List<ServerPlayer> all = new ArrayList<>();
        Map<UUID, Long> mine = PRAYING.getOrDefault(you.getUUID(), Map.of());
        for (ServerPlayer one : you.level().getServer().getPlayerList().getPlayers()) if (mine.getOrDefault(one.getUUID(), 0L) > now && one.isAlive()) all.add(one);
        return all;
    }

    private static void heard(ServerPlayer you, ServerPlayer who, long now) {
        Map<UUID, Long> mine = PRAYING.computeIfAbsent(you.getUUID(), id -> new HashMap<>());
        if (mine.getOrDefault(who.getUUID(), 0L) - WAITS + AGAIN > now) return;
        mine.put(who.getUUID(), now + WAITS);
        String name = who.getGameProfile().name();
        FormsFx.prayer(Eyes.only(you), you, who.level() == you.level() ? who.position() : you.position().add(0, 8, 0));
        who.sendOverlayMessage(Component.literal("Something in the dark has heard you."));
        Asked asked = Asked.of("prayer_" + name, WAITS)
                .option(DarknessPathway.icon("requiem"), "Calm", "Free", one -> { if (who.isAlive()) calm(one, who); })
                .option(DarknessPathway.icon("pull_into_a_dream"), "A dream", "Free", one -> { if (who.isAlive()) dream(one, who); })
                .option(DarknessPathway.icon("passive_prayers"), "Yourself", YOURSELF + "", one -> comes(one, who));
        if (DarknessPathway.sequenceOf(you) == 0 && praying(you).size() > 1) asked
                .option(DarknessPathway.icon("requiem"), "Calm, for all of them", "Free", one -> praying(one).forEach(each -> calm(one, each)))
                .option(DarknessPathway.icon("pull_into_a_dream"), "A dream, for all of them", "Free", one -> praying(one).forEach(each -> dream(one, each)));
        asked.ask(you, Component.literal(name + " prays to you, at " + who.blockPosition().toShortString() + (who.level() == you.level() ? "." : " in another world.")));
    }

    static void calm(ServerPlayer you, ServerPlayer who) {
        answered(you, who);
        if (Spells.isEnemy(you, who)) Moods.calm(you, who, CALM);
        else Requiem.soothes(you, who.level(), who);
    }

    /** Whoever is not against you rests without falling asleep: it heals, and counts as a night. */
    static void dream(ServerPlayer you, ServerPlayer who) {
        answered(you, who);
        if (Spells.isEnemy(you, who)) {
            Dreaming.falls(you, List.of(who), DREAM);
            return;
        }
        NightSlept.slept(who);
        who.addEffect(new MobEffectInstance(MobEffects.REGENERATION, DREAM, 1));
        Healing.apply(you, who, 4);
        who.sendOverlayMessage(Component.literal("For a moment you dream that everything is good."));
    }

    static void comes(ServerPlayer you, ServerPlayer who) {
        if (!who.isAlive() || !you.isAlive()) return;
        Vec3 there = Teleport.standNear(you, who.level(), who.position().add(Spells.flatLook(who).scale(2)), 4);
        if (there == null || Teleport.isStopped(you)) {
            DarknessPathway.refuse(you, "Nothing leads there.");
            return;
        }
        if (!Spells.paySpirituality(you, (int) (YOURSELF * DarknessPathway.cheaper(you)))) return;
        answered(you, who);
        TideFx.splash(Eyes.all(you.level()), you.position(), 1.5f);
        ServerLevel sl = who.level();
        if (sl == you.level() ? Teleport.of(you).fallGuard(60).go(sl, there) : Teleport.of(you).fallGuard(60).goTo(sl, there)) FormsFx.emblem(Eyes.all(sl), you, 50);
    }

    private static void answered(ServerPlayer you, ServerPlayer who) { if (PRAYING.containsKey(you.getUUID())) PRAYING.get(you.getUUID()).remove(who.getUUID()); }

    static void forget(UUID who) {
        SAID.remove(who);
        PRAYING.remove(who);
        PRAYING.values().forEach(all -> all.remove(who));
    }

    static void stops() {
        SAID.clear();
        PRAYING.clear();
    }
}
