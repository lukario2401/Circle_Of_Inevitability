package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityGuide.Card;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.TestKit;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** The guide (/sequence) of the Tail Devourer Pathway. Run: ./gradlew runGameTestServer -PonlyTests=tail_devourer_guide* */
public final class TailDevourerGuideGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("tail_devourer_guide_cards", () -> TailDevourerGuideGameTests::cards);
        FUNCTIONS.register("tail_devourer_guide_entries", () -> TailDevourerGuideGameTests::entries);
        FUNCTIONS.register("tail_devourer_guide_notes", () -> TailDevourerGuideGameTests::notes);
    }

    /** A name fits its card, a summary its tooltip, and details can be read in one go. */
    private static final int NAME = 32, SUMMARY = 380, DETAILS = 520;

    private TailDevourerGuideGameTests() {}

    private static List<Card> all() { return AbilityGuide.PATHWAYS.get(TailDevourer.PATHWAY).get().cards(); }

    /** Every card can be shown: no name twice, a picture that exists, texts that are there and fit. */
    private static void cards(GameTestHelper h) {
        Set<String> names = new HashSet<>();
        List<String> wrong = new ArrayList<>();
        for (Card card : all()) {
            if (!names.add(card.section() + "/" + card.name())) wrong.add("twice: " + card.name());
            if (TailDevourerGuide.class.getResource("/assets/circle_of_inevitability/textures/gui/" + card.icon() + ".png") == null) wrong.add("no icon: " + card.icon());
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

    /** Every entry of every wheel says how it works besides its hover text, and every sample for the creative tab is a real stack. */
    private static void entries(GameTestHelper h) {
        Set<String> names = all().stream().map(Card::name).collect(Collectors.toSet());
        List<String> wrong = new ArrayList<>();
        for (AbilityWheel wheel : TailDevourer.WHEELS) for (var entry : wheel.entries()) {
            String details = TailDevourerGuide.details(entry.key());
            if (!names.contains(entry.name())) wrong.add("no card: " + entry.name());
            if (details.isBlank() || details.matches("Also \\d+ food\\. ")) wrong.add("no details: " + entry.key());
        }
        if (TailDevourerGuide.samples().stream().anyMatch(stack -> stack.isEmpty())) wrong.add("an empty sample");
        h.assertTrue(wrong.isEmpty(), "Guide: " + wrong);
        h.succeed();
    }

    /** What the guide says about this very player, and that each note belongs to a card. */
    private static void notes(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h).namePrefix("guide-").spawn();
        SoulCore.setPathway(p, TailDevourer.PATHWAY);
        SoulCore.setSequence(p, TailDevourer.DEPRIVER);
        p.getFoodData().setFoodLevel(3);
        AbilityGuide.Notes notes = AbilityGuide.notes(TailDevourer.PATHWAY, p);
        String headline = notes.headlines().getOrDefault(TailDevourerGuide.HOW, "");
        h.assertTrue(headline.contains("Ravenous") && headline.contains("3 of 20"), "Three points of food are Ravenous: " + notes.headlines());
        h.assertTrue(notes.cards().get("Used to the water").missing(), "Not used to the water yet");
        TailDevourerTramp.learn(p, TailDevourerTramp.Place.WATER);
        h.assertTrue(!AbilityGuide.notes(TailDevourer.PATHWAY, p).cards().get("Used to the water").missing(), "And now they are");
        Set<String> names = all().stream().map(Card::name).collect(Collectors.toSet());
        List<String> lost = notes.cards().keySet().stream().filter(name -> !names.contains(name)).toList();
        h.assertTrue(lost.isEmpty(), "Notes for no card: " + lost);
        h.succeed();
    }
}
