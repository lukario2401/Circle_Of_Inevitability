package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Digestion;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.Asked;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Prayers (Sequence 3): whoever writes the three lines of the honorific name in the chat is heard, in one message or in three within half a minute. A friend only has
 * to write the name of the one they mean. You see where they are and answer with a thing, a card, or yourself. The lines: LINES. One more answer: a line in ANSWERS.
 */
final class Prayers {

    static final List<String> LINES = List.of(
            "The Fool that doesn't belong to this era",
            "The mysterious ruler above the gray fog",
            "The King of Yellow and Black who wields good luck");
    static final int WITHIN = 600, WAITS = 1200, AGAIN = 200, YOURSELF = 8000;
    static final double CARD = 24;

    record Answer(String icon, String name, String price, boolean forAll, BiConsumer<ServerPlayer, ServerPlayer> does) {}
    static final List<Answer> ANSWERS = List.of(
            new Answer("sleight_of_hand", "The thing in your hand", "Free", false, Prayers::thing),
            new Answer("throw_a_card", "Your next card, for whoever is nearest to them", "Free", true, Prayers::card),
            new Answer("prayers", "Yourself", YOURSELF + "", false, Prayers::comes));

    private record Said(int lines, long until) {}
    private static final Map<UUID, Said> SAID = new HashMap<>();
    private static final Map<UUID, Map<UUID, Long>> PRAYING = new HashMap<>();

    private Prayers() {}

    static void init() { Digestion.addListener((player, sequence) -> { if (sequence == 3 && FoolPathway.isFool(player, 3)) tells(player); }); }

    /** What others have to say. */
    static void tells(ServerPlayer player) { player.sendSystemMessage(Component.literal("Whoever writes these three lines in the chat is heard by you:\n" + String.join("\n", LINES) + "\nFriends only need to write your name.")); }

    private static String plain(String text) { return text.toLowerCase(java.util.Locale.ROOT).replaceAll("['\u2019]", "").replaceAll("[^a-z0-9_]+", " ").trim(); }

    static void says(ServerPlayer who, String text) {
        String said = " " + plain(text) + " ", wish = said;
        long now = who.level().getServer().overworld().getGameTime();
        Said before = SAID.get(who.getUUID());
        int lines = before != null && before.until > now ? before.lines : 0, first = lines;
        for (int i = 0; i < LINES.size(); i++) {
            String line = " " + plain(LINES.get(i)) + " ";
            if (!said.contains(line)) continue;
            lines |= 1 << i;
            wish = wish.replace(line, " ");
        }
        boolean whole = lines == (1 << LINES.size()) - 1;
        if (whole) SAID.remove(who.getUUID());
        else if (lines != first) SAID.put(who.getUUID(), new Said(lines, now + WITHIN));
        for (ServerPlayer you : who.level().getServer().getPlayerList().getPlayers()) {
            if (you == who || !FoolPathway.isFool(you, 3) || FoolPathway.sequenceOf(you) > 2 && you.level() != who.level()) continue;
            if (whole || Spells.isFriend(you, who) && said.contains(" " + plain(you.getGameProfile().name()) + " ")) heard(you, who, now, whole ? wish.trim() : text);
        }
    }

    static List<ServerPlayer> praying(ServerPlayer you) {
        long now = you.level().getServer().overworld().getGameTime();
        List<ServerPlayer> all = new ArrayList<>();
        Map<UUID, Long> mine = PRAYING.getOrDefault(you.getUUID(), Map.of());
        for (ServerPlayer one : you.level().getServer().getPlayerList().getPlayers()) if (mine.getOrDefault(one.getUUID(), 0L) > now && one.isAlive()) all.add(one);
        return all;
    }

    private static void heard(ServerPlayer you, ServerPlayer who, long now, String wish) {
        Map<UUID, Long> mine = PRAYING.computeIfAbsent(you.getUUID(), id -> new HashMap<>());
        if (mine.getOrDefault(who.getUUID(), 0L) - WAITS + AGAIN > now) return;
        mine.put(who.getUUID(), now + WAITS);
        String name = who.getGameProfile().name();
        int sequence = FoolPathway.sequenceOf(you);
        FormsFx.prays(Eyes.only(you), who, you);
        who.sendOverlayMessage(Component.literal("Somebody above the gray fog has heard you."));
        Asked asked = Asked.of("fool_prayer_" + name, WAITS);
        for (Answer one : ANSWERS) asked.option(FoolPathway.icon(one.icon), one.name, one.price, god -> { if (who.isAlive()) one.does.accept(god, who); });
        if (sequence == 0 && praying(you).size() > 1) for (Answer one : ANSWERS) if (one.forAll) asked.option(FoolPathway.icon(one.icon), one.name + ", for all of them", one.price, god -> praying(god).forEach(each -> one.does.accept(god, each)));
        asked.ask(you, Component.literal(name + " prays to you, at " + who.blockPosition().toShortString() + (who.level() == you.level() ? "." : " in another world.") + (sequence <= 2 && !wish.isBlank() ? " \"" + wish + "\"" : "")));
    }

    /** What you hold lies in their hand. */
    static void thing(ServerPlayer you, ServerPlayer who) {
        ItemStack held = you.getMainHandItem();
        if (held.isEmpty() || SleightOfHand.isLent(held)) {
            FoolPathway.refuse(you, "There is nothing in your hand that you could send");
            return;
        }
        answered(you, who);
        ItemStack gift = held.copyAndClear();
        who.sendSystemMessage(Component.literal("Out of the gray fog comes ").append(gift.getHoverName()).append("."));
        if (!who.getInventory().add(gift)) who.drop(gift, false);
        FormsFx.prays(Eyes.all(who.level()), who, who);
    }

    /** The next card of your deck comes true for whoever threatens them. */
    static void card(ServerPlayer you, ServerPlayer who) {
        ServerLevel sl = who.level();
        LivingEntity target = who.getLastHurtByMob() instanceof LivingEntity by && by.isAlive() && by.level() == sl && by.distanceTo(who) <= CARD && by != you ? by : Spells.nearest(FoolPathway.foes(who, sl, who.position(), CARD), who.position());
        if (target == null || target == you || Spells.isFriend(you, target)) {
            FoolPathway.refuse(you, "Nobody there threatens " + who.getGameProfile().name());
            return;
        }
        answered(you, who);
        CardsFx.Card card = Deck.first(you);
        Deck.next(you);
        CardsFx.arrives(Eyes.all(sl), card, you, target);
        Deck.hits(you, target, sl, card, 1, target.getEyePosition().add(0, 6, 0));
    }

    static void comes(ServerPlayer you, ServerPlayer who) {
        if (!who.isAlive() || !you.isAlive()) return;
        Vec3 there = Teleport.standNear(you, who.level(), who.position().add(Spells.flatLook(who).scale(2)), 4);
        if (there == null || Teleport.isStopped(you)) {
            FoolPathway.refuse(you, "Nothing leads there");
            return;
        }
        if (!Spells.paySpirituality(you, YOURSELF)) return;
        answered(you, who);
        ServerLevel sl = who.level();
        if (sl == you.level() ? Teleport.of(you).fallGuard(60).go(sl, there) : Teleport.of(you).fallGuard(60).goTo(sl, there)) FormsFx.returns(Eyes.all(sl), you.position(), you.getYRot(), 1);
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
