package net.lukario.circleofinevitability.item.artifacts.uniqueness;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.BlackEmperor;
import net.lukario.circleofinevitability.item.artifacts.RedPriest;
import net.lukario.circleofinevitability.item.artifacts.door.DoorUniqueness;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/**
 * Real-server checks for UniquenessKey: with more than one Uniqueness on you, sneak + R picks which one R uses.
 * Named artifact_uniqueness_key_*, so -PartifactTests runs them.
 */
public final class UniquenessKeyGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("artifact_uniqueness_key_single", () -> UniquenessKeyGameTests::single);
        FUNCTIONS.register("artifact_uniqueness_key_choose", () -> UniquenessKeyGameTests::choose);
        FUNCTIONS.register("artifact_uniqueness_key_alt_pick", () -> UniquenessKeyGameTests::altPick);
        FUNCTIONS.register("artifact_uniqueness_key_fallback", () -> UniquenessKeyGameTests::fallback);
        FUNCTIONS.register("artifact_uniqueness_key_copies", () -> UniquenessKeyGameTests::copies);
        FUNCTIONS.register("artifact_uniqueness_key_casts_chosen", () -> UniquenessKeyGameTests::castsChosen);
    }
    private UniquenessKeyGameTests() {}

    private static final Uniqueness CROWN = BlackEmperor.UNIQUENESS, PRIEST = RedPriest.UNIQUENESS, DOOR = DoorUniqueness.UNIQUENESS;

    private static String listId(ServerPlayer p) {
        AbilityList open = AbilityList.openFor(p);
        return open == null ? null : open.id();
    }

    private static String targetId(ServerPlayer p) {
        UniquenessKey.Candidate c = UniquenessKey.target(p);
        return c == null ? null : c.uniqueness().id();
    }

    private static void cleanUp(ServerPlayer p) {
        AbilityList open = AbilityList.openFor(p);
        if (open != null) AbilityList.handleChoice(p, open.id(), List.of());
        CROWN.reset(p);
        PRIEST.reset(p);
        DOOR.reset(p);
    }

    /** One Uniqueness: R and sneak + R do what they always did (sneak + R opens its own list, not the chooser). */
    private static void single(GameTestHelper h) {
        ServerPlayer p = UniquenessTestKit.bearer(h, PRIEST, UniquenessTestKit.Hold.HAND, "key-single-test");
        h.assertTrue(UniquenessKey.candidates(p).size() == 1, "One Uniqueness in hand is one the key reaches");
        h.assertTrue(PRIEST.id().equals(targetId(p)), "R uses it");
        UniquenessItem.castFromKey(p.level(), p, true);
        h.assertTrue((PRIEST.id() + "_select").equals(listId(p)), "Sneak + R opens its own ability list (" + listId(p) + ")");
        cleanUp(p);
        h.succeed();
    }

    /** Three on you: sneak + R opens the chooser; a click makes R use that one and opens its own list. */
    private static void choose(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "key-choose-test");
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(CROWN.item()));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PRIEST.item()));
        p.getInventory().add(new ItemStack(DOOR.item()));
        List<UniquenessKey.Candidate> all = UniquenessKey.candidates(p);
        h.assertTrue(all.size() == 3, "The crown, the held one and the key from the bag all count (" + all.size() + ")");
        h.assertTrue(all.get(0).uniqueness() == CROWN && all.get(1).uniqueness() == PRIEST && all.get(2).uniqueness() == DOOR,
                "In the order R used to look: head, hands, then anywhere on you");
        h.assertTrue(CROWN.id().equals(targetId(p)), "Before any choice R uses the first one, as before");

        UniquenessItem.castFromKey(p.level(), p, true);
        AbilityList chooser = AbilityList.openFor(p);
        h.assertTrue(chooser != null && UniquenessKey.LIST_ID.equals(chooser.id()), "Sneak + R opens the chooser");
        h.assertTrue(chooser.rows().size() == 3, "One row per Uniqueness");
        h.assertTrue(chooser.rows().get(0).marked() && !chooser.rows().get(1).marked(), "The one R uses now is marked");

        h.assertTrue(AbilityList.handleChoice(p, UniquenessKey.LIST_ID, List.of(1)), "The pick goes through");
        h.assertTrue(PRIEST.id().equals(UniquenessKey.chosen(p)), "The choice is kept for the player");
        h.assertTrue(PRIEST.id().equals(targetId(p)), "R now uses the held one, though the crown is worn");
        h.assertTrue((PRIEST.id() + "_select").equals(listId(p)), "Its own list opens straight after (" + listId(p) + ")");
        AbilityList.handleChoice(p, PRIEST.id() + "_select", List.of());

        UniquenessItem.castFromKey(p.level(), p, true);
        chooser = AbilityList.openFor(p);
        h.assertTrue(chooser != null && UniquenessKey.LIST_ID.equals(chooser.id()) && chooser.rows().get(1).marked()
                && !chooser.rows().get(0).marked(), "Next time the chooser marks the chosen one");
        cleanUp(p);
        h.succeed();
    }

    /** Right-click a row: R uses it, and nothing else opens. */
    private static void altPick(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "key-alt-test");
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(CROWN.item()));
        p.getInventory().add(new ItemStack(DOOR.item()));
        UniquenessItem.castFromKey(p.level(), p, true);
        h.assertTrue(UniquenessKey.LIST_ID.equals(listId(p)), "Two on you: sneak + R opens the chooser");
        h.assertTrue(AbilityList.handleChoice(p, UniquenessKey.LIST_ID, List.of(AbilityList.ALT_PICK, 1)), "A right-click goes through");
        h.assertTrue(DOOR.id().equals(targetId(p)), "R now uses the key from the bag");
        h.assertTrue(AbilityList.openFor(p) == null, "Nothing else opens");
        cleanUp(p);
        h.succeed();
    }

    /** The chosen one is gone: R uses the first one found; it comes back when the chosen one does. */
    private static void fallback(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "key-fallback-test");
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(CROWN.item()));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PRIEST.item()));
        UniquenessKey.choose(p, PRIEST.id());
        h.assertTrue(PRIEST.id().equals(targetId(p)), "R uses the chosen one");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.assertTrue(CROWN.id().equals(targetId(p)), "Put away, R falls back to the crown");
        h.assertTrue(UniquenessKey.candidates(p).size() == 1, "With one left there is nothing to choose");
        UniquenessItem.castFromKey(p.level(), p, true);
        h.assertTrue((CROWN.id() + "_select").equals(listId(p)), "So sneak + R opens the crown's own list (" + listId(p) + ")");
        AbilityList.handleChoice(p, CROWN.id() + "_select", List.of());
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PRIEST.item()));
        h.assertTrue(PRIEST.id().equals(targetId(p)), "Back in hand, R uses the chosen one again");
        cleanUp(p);
        h.succeed();
    }

    /** Two copies of one Uniqueness count once: no chooser for them. */
    private static void copies(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "key-copies-test");
        ItemStack main = new ItemStack(PRIEST.item());
        p.setItemInHand(InteractionHand.MAIN_HAND, main);
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(PRIEST.item()));
        List<UniquenessKey.Candidate> all = UniquenessKey.candidates(p);
        h.assertTrue(all.size() == 1 && all.getFirst().stack() == p.getMainHandItem(), "Two copies count once, the main hand's");
        UniquenessItem.castFromKey(p.level(), p, true);
        h.assertTrue((PRIEST.id() + "_select").equals(listId(p)), "Sneak + R opens its own list, not the chooser");
        cleanUp(p);
        h.succeed();
    }

    /** R casts with the chosen one: Iron Blood from the held Red Priest heals, though the crown is worn on the head. */
    private static void castsChosen(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "key-cast-test");
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(CROWN.item()));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PRIEST.item()));
        PRIEST.setCorruption(p, 30);
        PRIEST.select(p, PRIEST.power("red_priest/iron_blood"));
        h.assertTrue(PRIEST.requiredLevel(PRIEST.power("red_priest/iron_blood").sequence()) <= PRIEST.levelAt(30),
                "Iron Blood is in reach at this corruption");
        UniquenessKey.choose(p, PRIEST.id());
        p.setHealth(6);
        UniquenessItem.castFromKey(p.level(), p, false);
        h.assertTrue(p.getHealth() > 6.5f, "R cast Iron Blood from the chosen Red Priest (health " + p.getHealth() + ")");
        cleanUp(p);
        h.succeed();
    }
}
