package net.lukario.circleofinevitability.item.artifacts.uniqueness;

import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifacts;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Game-test shortcuts for any uniqueness, so its test file needs none of its own.
 *
 *   ServerPlayer p = UniquenessTestKit.bearer(h, U, Hold.HAND, "red-priest-test");
 *   Wielder w = UniquenessTestKit.wielder(p, U);
 *   UniquenessTestKit.seconds(p, U, 30);                         // 30 of its own seconds
 *   TributeDrawback tribute = UniquenessTestKit.drawback(U, TributeDrawback.class);
 *
 * The test player itself comes from combat/TestKit.
 */
public final class UniquenessTestKit {

    private UniquenessTestKit() {}

    /** Where bearer(...) puts the uniqueness. INVENTORY: in the bag, never in a hotbar slot, which could be the hand's own. */
    public enum Hold { NONE, HAND, OFF_HAND, WORN, INVENTORY }

    /** The usual test player (TestKit.player) holding a new stack of 'u' as 'hold' says, in mode 'mode'. */
    public static ServerPlayer bearer(GameTestHelper h, Uniqueness u, Hold hold, int mode, String name) {
        ServerPlayer p = TestKit.player(h, name);
        give(p, u, hold, mode);
        return p;
    }

    /** As bearer(h, u, hold, 0, name). */
    public static ServerPlayer bearer(GameTestHelper h, Uniqueness u, Hold hold, String name) {
        return bearer(h, u, hold, 0, name);
    }

    /** Gives p a new stack of 'u' in mode 'mode', held, worn or carried as 'hold' says. Returns the stack (EMPTY for NONE). */
    public static ItemStack give(ServerPlayer p, Uniqueness u, Hold hold, int mode) {
        if (hold == Hold.NONE) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(u.item());
        if (mode != 0) u.setMode(stack, mode);
        switch (hold) {
            case HAND -> p.setItemInHand(InteractionHand.MAIN_HAND, stack);
            case OFF_HAND -> p.setItemInHand(InteractionHand.OFF_HAND, stack);
            case WORN -> p.setItemSlot(u.wornSlot(), stack);
            case INVENTORY -> p.getInventory().setItem(bagSlot(p), stack);
            default -> { }
        }
        return stack;
    }

    /** The first free slot behind the hotbar (Inventory.add would take the first of all: the main hand of a new player). */
    private static int bagSlot(ServerPlayer p) {
        for (int slot = Inventory.getSelectionSize(); slot < Inventory.INVENTORY_SIZE; slot++) if (p.getInventory().getItem(slot).isEmpty()) return slot;
        return Inventory.INVENTORY_SIZE - 1;
    }

    /** The stack of 'u' that p carries now (EMPTY if none). */
    public static ItemStack carried(ServerPlayer p, Uniqueness u) {
        return SealedArtifacts.carried(p, u.id());
    }

    /** The Wielder its boons and downsides would see for p now. */
    public static Wielder wielder(ServerPlayer p, Uniqueness u) {
        return u.wielder(p.level(), p, carried(p, u));
    }

    /** 'n' of u's own seconds (its second hook alone, as its carrying tick runs it). */
    public static void seconds(ServerPlayer p, Uniqueness u, int n) {
        for (int i = 0; i < n; i++) u.second(p.level(), p, carried(p, u));
    }

    /** One carrying tick for every sealed artifact p carries (what runs once a second in play). */
    public static void tick(ServerPlayer p) {
        SealedArtifacts.tickCarried(p.level(), p);
    }

    /** u's first downside of this class. Throws if it has none. */
    public static <T> T drawback(Uniqueness u, Class<T> type) {
        return u.drawbacks().stream().filter(type::isInstance).map(type::cast).findFirst().orElseThrow();
    }

    /** u's first boon of this class. Throws if it has none. */
    public static <T> T boon(Uniqueness u, Class<T> type) {
        return u.boons().stream().filter(type::isInstance).map(type::cast).findFirst().orElseThrow();
    }
}
