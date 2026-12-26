package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityGuide.Card;
import net.lukario.circleofinevitability.menu.AbilityWheel;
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

/** The guide (/sequence) of the Chaos Primogenitor Pathway. Run: ./gradlew runGameTestServer -PonlyTests=chaos_primogenitor_guide* */
public final class PrimogenitorGuideGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("chaos_primogenitor_guide_cards", () -> PrimogenitorGuideGameTests::cards);
        FUNCTIONS.register("chaos_primogenitor_guide_entries", () -> PrimogenitorGuideGameTests::entries);
        FUNCTIONS.register("chaos_primogenitor_guide_notes", () -> PrimogenitorGuideGameTests::notes);
    }

    /** A name fits its card, a summary its tooltip, and details can be read in one go. */
    private static final int NAME = 32, SUMMARY = 380, DETAILS = 520;

    private PrimogenitorGuideGameTests() {}

    private static List<Card> all() { return AbilityGuide.PATHWAYS.get(ChaosPrimogenitor.PATHWAY).get().cards(); }

    /** Every card can be shown: no name twice, a picture that exists, texts that are there and fit. */
    private static void cards(GameTestHelper h) {
        Set<String> names = new HashSet<>();
        List<String> wrong = new ArrayList<>();
        for (Card card : all()) {
            if (!names.add(card.section() + "/" + card.name())) wrong.add("twice: " + card.name());
            if (PrimogenitorGuide.class.getResource("/assets/circle_of_inevitability/textures/gui/" + card.icon() + ".png") == null) wrong.add("no icon: " + card.icon());
            fits(wrong, card, "name", card.name(), NAME);
            fits(wrong, card, "summary", card.summary(), SUMMARY);
            fits(wrong, card, "details", card.details(), DETAILS);
            if (card.summary().contains("Costs 0 Life")) wrong.add(card.name() + ": a price for nobody");
        }
        h.assertTrue(wrong.isEmpty(), "Guide: " + wrong);
        h.succeed();
    }

    private static void fits(List<String> wrong, Card card, String what, String text, int most) {
        if (text == null || text.isBlank()) wrong.add(card.name() + " has no " + what);
        else if (text.length() > most) wrong.add(card.name() + ": " + what + " is " + text.length() + " long");
        else if (text.contains("\u2014") || text.contains("null") || text.contains("  ")) wrong.add(card.name() + ": " + what + " reads badly");
    }

    /** Every entry of every wheel says how it works besides its hover text, and everything in the lists has a card. */
    private static void entries(GameTestHelper h) {
        Set<String> names = all().stream().map(Card::name).collect(Collectors.toSet()), icons = all().stream().map(Card::icon).collect(Collectors.toSet());
        List<String> wrong = new ArrayList<>();
        for (AbilityWheel wheel : ChaosPrimogenitor.WHEELS) for (var entry : wheel.entries()) {
            if (!names.contains(entry.name())) wrong.add("no card: " + entry.name());
            if (PrimogenitorGuide.details(entry.key()).isBlank()) wrong.add("no details: " + entry.key());
        }
        for (PrimogenitorCurses.Word word : PrimogenitorCurses.WORDS) if (!icons.contains(PrimogenitorFx.SMALL + "word_" + word.id())) wrong.add("no card for the word " + word.id());
        for (PrimogenitorWorld.Law law : PrimogenitorWorld.LAWS) if (!icons.contains(PrimogenitorFx.SMALL + "world_" + law.id())) wrong.add("no card for the law " + law.id());
        h.assertTrue(wrong.isEmpty(), "Guide: " + wrong);
        h.succeed();
    }

    /** What the guide says about this very player, and that each note belongs to a card. */
    private static void notes(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h).namePrefix("guide-").spawn();
        SoulCore.setPathway(p, ChaosPrimogenitor.PATHWAY);
        SoulCore.setSequence(p, ChaosPrimogenitor.SOWER);
        PrimogenitorLife.give(p, 30);
        AbilityGuide.Notes notes = PrimogenitorGuide.notes(p);
        String headline = notes.headlines().getOrDefault(PrimogenitorGuide.HOW, "");
        h.assertTrue(headline.contains("30 of " + PrimogenitorLife.cap(p)), "It says how much Life they have: " + notes.headlines());
        h.assertTrue(notes.cards().get(PrimogenitorGuide.GROUND).missing(), "They stand on foreign ground");
        h.assertTrue(notes.cards().get(PrimogenitorGuide.CHILDREN).text().equals("0 of " + PrimogenitorChildren.room(p)), "No child yet: " + notes.cards());
        Set<String> names = all().stream().map(Card::name).collect(Collectors.toSet());
        List<String> lost = notes.cards().keySet().stream().filter(name -> !names.contains(name)).toList();
        h.assertTrue(lost.isEmpty(), "Notes for no card: " + lost);
        SoulCore.setSequence(p, ChaosPrimogenitor.VILLAIN);
        h.assertTrue(PrimogenitorGuide.notes(p).cards().isEmpty(), "A Villain has no Life to speak of yet");
        h.succeed();
    }
}
