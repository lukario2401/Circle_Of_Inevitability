package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import io.netty.buffer.Unpooled;
import net.lukario.circleofinevitability.combat.Remarks;
import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityGuide.Card;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.network.COpenGuidePacket;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** The guide (/sequence) of the Everlasting Pathway. Run: ./gradlew runGameTestServer -PonlyTests=everlasting_guide* */
public final class EverlastingGuideGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("everlasting_guide_cards", () -> EverlastingGuideGameTests::cards);
        FUNCTIONS.register("everlasting_guide_entries", () -> EverlastingGuideGameTests::entries);
        FUNCTIONS.register("everlasting_guide_notes", () -> EverlastingGuideGameTests::notes);
    }

    /** A name fits its card, a summary its tooltip, and details can be read in one go. */
    private static final int NAME = 32, SUMMARY = 380, DETAILS = 520;

    private EverlastingGuideGameTests() {}

    private static List<Card> all() { return AbilityGuide.PATHWAYS.get(Everlasting.PATHWAY).get().cards(); }

    /** Every card can be shown: no name twice, a picture that exists, texts that are there and fit. */
    private static void cards(GameTestHelper h) {
        Set<String> names = new HashSet<>();
        List<String> wrong = new ArrayList<>();
        for (Card card : all()) {
            if (!names.add(card.section() + "/" + card.name())) wrong.add("twice: " + card.name());
            if (EverlastingGuide.class.getResource("/assets/circle_of_inevitability/textures/gui/" + card.icon() + ".png") == null) wrong.add("no icon: " + card.icon());
            fits(wrong, card, "name", card.name(), NAME);
            fits(wrong, card, "summary", card.summary(), SUMMARY);
            fits(wrong, card, "details", card.details(), DETAILS);
        }
        h.assertTrue(wrong.isEmpty(), "Guide: " + wrong);
        h.succeed();
    }

    private static void fits(List<String> wrong, Card card, String what, String text, int most) {
        if (text == null || text.isBlank()) wrong.add(card.name() + " has no " + what);
        else if (text.length() > most) wrong.add(card.name() + ": " + what + " is " + text.length() + " long");
        else if (text.contains("\u2014") || text.contains("null") || text.contains("  ")) wrong.add(card.name() + ": " + what + " reads badly");
    }

    /** Every entry of every wheel has its card with how it works; so have the gates, the remarks, the favours, the creeds and the Great Old Ones. */
    private static void entries(GameTestHelper h) {
        Set<String> names = all().stream().map(card -> card.section() + "/" + card.name()).collect(Collectors.toSet());
        List<String> wrong = new ArrayList<>();
        for (AbilityWheel wheel : Everlasting.WHEELS) {
            if (wheel.entries().size() > AbilityWheel.LIST_ABOVE && !wheel.showsAsList()) wrong.add("not a list: " + wheel.title());
            for (var entry : wheel.entries()) {
                String details = EverlastingGuide.details(entry.key());
                if (names.stream().noneMatch(name -> name.endsWith("/" + entry.name()))) wrong.add("no card: " + entry.name());
                if (details.isBlank()) wrong.add("no details: " + entry.key());
                if (details.equals(entry.description(null))) wrong.add("only its hover text again: " + entry.key());
            }
        }
        for (Heaven heaven : Heaven.all()) if (!names.contains(EverlastingGuide.GATES + "/" + heaven.name)) wrong.add("no card: " + heaven.name);
        for (GreatOldOne one : GreatOldOnes.all()) if (!names.contains(EverlastingGuide.OLD_ONES + "/" + one.name())) wrong.add("no card: " + one.name());
        for (var plea : EverlastingOratory.Plea.values()) if (names.stream().noneMatch(name -> name.equalsIgnoreCase("Oratory/Persuade: " + plea.title))) wrong.add("no card: " + plea);
        for (var faith : EverlastingCreeds.all()) if (!names.contains("The Voice/Creed: " + faith.name())) wrong.add("no card: " + faith.id());
        String unknown = EverlastingGuide.remarkDoes("").what();
        for (var remark : Remarks.TAUNTS.all()) {
            var does = EverlastingGuide.remarkDoes(remark.id());
            if (does.what().equals(unknown) || !names.contains("Commentary/" + does.when())) wrong.add("no card: remark " + remark.id());
        }
        h.assertTrue(wrong.isEmpty(), "Guide: " + wrong);
        h.succeed();
    }

    /** What the guide says about this very player: which gates are open, and what waits behind the closed ones. */
    private static void notes(GameTestHelper h) {
        ServerPlayer p = EverlastingInitiationGameTests.player(h, Everlasting.SINGER, 1.5, 1.5);
        int room = Gates.room(Everlasting.SINGER);
        AbilityGuide.Notes none = AbilityGuide.notes(Everlasting.PATHWAY, p);
        h.assertTrue(none.headlines().get(EverlastingGuide.GATES).startsWith("0 of " + room + " gates open"), "Nothing open yet: " + none.headlines());
        for (Heaven heaven : Heaven.all()) h.assertTrue(none.cards().get(heaven.name).missing(), heaven.name + " is closed");
        h.assertTrue(none.cards().get(Heaven.GOLD.word()).missing() && none.cards().get(Heaven.GOLD.melody()).missing(), "And so is what waits behind it");

        Gates.open(p, Heaven.GOLD);
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        COpenGuidePacket.of(p, Everlasting.PATHWAY).encode(buffer);
        AbilityGuide.Notes one = new COpenGuidePacket(buffer).notes();
        h.assertTrue(one.headlines().get(EverlastingGuide.GATES).startsWith("1 of " + room + " gates open"), "One open: " + one.headlines());
        h.assertTrue(!one.cards().get(Heaven.GOLD.name).missing() && one.cards().get(Heaven.LEAD.name).missing(), "And only that one");
        h.assertTrue(!one.cards().containsKey(Heaven.GOLD.word()) && !one.cards().containsKey(Heaven.GOLD.melody()), "Its Word and melody are theirs");

        // names in the notes must be names of cards, or nobody would ever see them
        Set<String> names = all().stream().map(Card::name).collect(Collectors.toSet());
        List<String> lost = none.cards().keySet().stream().filter(name -> !names.contains(name)).toList();
        h.assertTrue(lost.isEmpty(), "Notes for no card: " + lost);
        h.assertTrue(AbilityGuide.notes("Demoness", p).cards().isEmpty(), "Other guides stay as they were");
        h.succeed();
    }
}
