package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityGuide.Card;
import net.lukario.circleofinevitability.menu.AbilityGuide.Notes;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import static net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.PASSIVE;

/**
 * The cookbook: a tab of the /sequence guide with every dish there is, what it needs, what it does and whether you have eaten it.
 * It reads the lists (Signatures, Tastes, Dishes.SPICES, BeyonderDishes), so a new dish shows by itself.
 *
 *   Cookbook.cards(cards);          // into the guide's cards
 *   Cookbook.notes(player)          // what is true for one player: registered in TailDevourerChef.setUp
 */
public final class Cookbook {

    static final String SECTION = "Cookbook";
    private static final String FOR_GOOD = "\nIt lasts for good. Other Pathways can keep " + Dishes.OTHERS_KEEP + " such dishes, you have no limit, but each adds 1 Appetite.";

    private Cookbook() {}

    /** A guide of the cookbook alone. */
    public static AbilityGuide guide() {
        List<Card> cards = new ArrayList<>();
        cards(cards);
        return new AbilityGuide(TailDevourer.PATHWAY, cards);
    }

    static void cards(List<Card> cards) {
        for (Signatures.Signature signature : Signatures.all()) {
            Dishes.Dish dish = Dishes.signatureDish(signature);
            cards.add(card(dish.name(), "dish_" + signature.id, "Made of: " + signature.madeOf() + ".", Kitchen.about(dish) + FOR_GOOD));
        }
        for (Tastes.Taste taste : Tastes.all()) {
            Dishes.Dish dish = Dishes.fieldDish(taste.id(), List.of());
            cards.add(card(dish.name(), "taste_" + taste.id(), "Made of: a cut of " + creatures(taste) + ", and up to " + Dishes.SPICES_MOST + " seasonings.",
                    Kitchen.about(dish) + "\nIt lasts " + dish.ticks() / 1200 + " minutes."));
        }
        for (Dishes.Spice spice : Dishes.SPICES) cards.add(new Card(SECTION, "Seasoning: " + spice.name(), spice.icon(), spice.text(),
                spice.item() == null ? "From your Stomach (Sequence 5). Swallow it, then cook with it." : "A seasoning for a field dish.", TailDevourer.CHEF, 0, 0, PASSIVE, 0, 0));
        for (BeyonderDishes.Course course : BeyonderDishes.all()) {
            Dishes.Dish dish = Dishes.beyonderDish(course.pathway());
            cards.add(card(dish.name(), "dish_beyonder", "Made of: " + Signatures.oneOf(course.pathway()) + ", of any Sequence.", Kitchen.about(dish) + FOR_GOOD));
        }
    }

    private static Card card(String name, String icon, String summary, String details) {
        return new Card(SECTION, name, TailDevourerFx.SMALL + icon, summary, details, TailDevourer.CHEF, 0, 0, PASSIVE, 0, 0);
    }

    private static String creatures(Tastes.Taste taste) {
        return taste.creatures().stream().map(type -> type.getDescription().getString().toLowerCase(Locale.ROOT)).collect(Collectors.joining(", "));
    }

    /** What this player has eaten, and what is in their bag. */
    static Notes notes(ServerPlayer player) {
        Notes notes = new Notes();
        Set<String> eaten = Dishes.eaten(player);
        int signatures = 0, beyonder = 0;
        for (Signatures.Signature signature : Signatures.all()) if (mark(notes, eaten, Dishes.signatureDish(signature))) signatures++;
        for (BeyonderDishes.Course course : BeyonderDishes.all()) if (mark(notes, eaten, Dishes.beyonderDish(course.pathway()))) beyonder++;
        for (Tastes.Taste taste : Tastes.all()) {
            Dishes.Dish dish = Dishes.fieldDish(taste.id(), List.of());
            int cuts = Cuts.count(player, taste.id());
            notes.card(dish.name(), eaten.contains(dish.key()) ? "Yours for good" : cuts == 0 ? "No cut of it" : cuts == 1 ? "1 cut in your bag" : cuts + " cuts in your bag");
        }
        return notes.headline(SECTION, signatures + " of " + Signatures.all().size() + " signature dishes and " + beyonder + " of " + BeyonderDishes.all().size()
                + " Beyonder dishes eaten. Your Appetite: " + TailDevourerHunger.appetite(player) + ".");
    }

    private static boolean mark(Notes notes, Set<String> eaten, Dishes.Dish dish) {
        boolean has = eaten.contains(dish.key());
        if (has) notes.card(dish.name(), "Eaten");
        else notes.missing(dish.name(), "Not eaten yet");
        return has;
    }
}
