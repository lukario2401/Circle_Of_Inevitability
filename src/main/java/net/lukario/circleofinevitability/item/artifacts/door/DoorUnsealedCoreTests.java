package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Part 1 (core) of the unsealed Door: unsealing, the change of form, the leggings slot, the R list's form rules.
 * Registered in DoorUnsealedGameTests under "1 core". The 1.5 s is not waited out: DoorUnsealed.finishNow ends it.
 */
final class DoorUnsealedCoreTests {
    private DoorUnsealedCoreTests() {}

    private static ServerPlayer bearer(GameTestHelper h) {
        ServerPlayer p = DoorUnsealedGameTests.player(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, DoorUnsealedGameTests.key());
        h.addCleanup(ok -> DoorUniqueness.UNIQUENESS.reset(p));
        return p;
    }

    /** Unsealing into the key: 1.5 s of no blows, no shield and no casts, then the key, its look, harder prices, the stars' eye. */
    static void unsealKey(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        float before = DoorWatcher.attention(DoorUniqueness.UNIQUENESS.state(p));
        h.assertTrue(DoorUnsealed.change(p, DoorUnsealed.Form.KEY), "A sealed key can be unsealed");
        h.assertTrue(DoorUnsealed.swapping(p), "The key turns first");
        h.assertTrue(DoorUnsealed.form(p) == DoorUnsealed.Form.SEALED, "Still sealed while it turns");
        h.assertTrue(Root.has(p, RootRestriction.ATTACK) && Root.has(p, RootRestriction.USE_ITEMS), "No blows and no shield while it turns");
        h.assertTrue(DoorUnsealed.refusal(p, DoorUniqueness.OPEN_A_DOOR) != null, "No casts while it turns");
        h.assertTrue(!DoorUnsealed.change(p, DoorUnsealed.Form.PANTS), "No second change while the first runs");
        h.assertTrue(DoorUnsealed.finishNow(p), "The change ends");
        ItemStack key = p.getMainHandItem();
        h.assertTrue(DoorUnsealed.form(p) == DoorUnsealed.Form.KEY && DoorUnsealed.unsealed(p), "Now the unsealed key");
        h.assertTrue(!DoorUnsealed.swapping(p) && !Root.has(p, RootRestriction.ATTACK), "Free again");
        h.assertTrue(DoorUnsealed.downsideScale(p) == DoorUnsealed.DOWNSIDE_SCALE, "Its prices bite harder");
        h.assertTrue(key.has(DataComponents.CUSTOM_MODEL_DATA) && !key.has(DataComponents.EQUIPPABLE), "It looks unsealed and is not worn");
        h.assertTrue(DoorWatcher.attention(DoorUniqueness.UNIQUENESS.state(p)) >= before + DoorUnsealed.UNSEAL_ATTENTION - .01f,
                "Breaking the seal draws the stars' eye");
        h.assertTrue(!DoorUnsealed.change(p, DoorUnsealed.Form.PANTS), "A short gap before the next change");
        h.succeed();
    }

    /** Into the leggings: the key goes into the leggings slot, the old leggings take its place; taken off, they sleep. */
    static void leggings(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        h.assertTrue(DoorUnsealed.change(p, DoorUnsealed.Form.PANTS) && DoorUnsealed.finishNow(p), "Changed into the leggings");
        ItemStack legs = p.getItemBySlot(EquipmentSlot.LEGS);
        h.assertTrue(DoorUniqueness.isKey(legs) && legs.has(DataComponents.EQUIPPABLE), "Worn in the leggings slot");
        h.assertTrue(p.getMainHandItem().is(Items.IRON_LEGGINGS), "The old leggings took the key's place");
        h.assertTrue(DoorUnsealed.form(p) == DoorUnsealed.Form.PANTS, "The leggings form");
        // taken off: they sleep
        p.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
        p.getInventory().add(legs);
        h.assertTrue(DoorUnsealed.form(p) == DoorUnsealed.Form.SEALED && DoorUnsealed.downsideScale(p) == 1f, "Taken off, they sleep");
        h.assertTrue(DoorUnsealed.form(DoorUnsealed.keyStack(p)) == DoorUnsealed.Form.PANTS, "But they are still the leggings");
        // back into the key: out of the leggings slot into the hand (worn again first)
        ItemStack worn = ItemStack.EMPTY;
        var inventory = p.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++)
            if (DoorUniqueness.isKey(inventory.getItem(i))) {
                worn = inventory.getItem(i).copy();
                inventory.setItem(i, ItemStack.EMPTY);
            }
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.setItemSlot(EquipmentSlot.LEGS, worn);
        h.assertTrue(DoorUnsealed.form(p) == DoorUnsealed.Form.PANTS, "Worn again, awake again");
        DoorUnsealed.ready(p);
        h.assertTrue(DoorUnsealed.change(p, DoorUnsealed.Form.KEY) && DoorUnsealed.finishNow(p), "Changed back into the key");
        h.assertTrue(p.getItemBySlot(EquipmentSlot.LEGS).isEmpty() && DoorUniqueness.isKey(p.getMainHandItem()), "Into the empty hand");
        h.assertTrue(!p.getMainHandItem().has(DataComponents.EQUIPPABLE), "No longer wearable");
        h.succeed();
    }

    /** Sealing it again puts everything back: no look, no harder prices. */
    static void sealAgain(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        DoorUnsealed.change(p, DoorUnsealed.Form.KEY);
        DoorUnsealed.finishNow(p);
        DoorUnsealed.ready(p);
        h.assertTrue(DoorUnsealed.change(p, DoorUnsealed.Form.SEALED) && DoorUnsealed.finishNow(p), "Sealed again");
        ItemStack key = p.getMainHandItem();
        h.assertTrue(DoorUnsealed.form(p) == DoorUnsealed.Form.SEALED && DoorUnsealed.downsideScale(p) == 1f, "Sealed: prices as before");
        h.assertTrue(!key.has(DataComponents.CUSTOM_MODEL_DATA) && !key.has(DataComponents.ITEM_NAME), "Sealed: looks as before");
        h.succeed();
    }

    /** Each R entry answers in its forms only; the old ones answer everywhere. */
    static void formRules(GameTestHelper h) {
        var key = DoorUnsealed.Form.KEY;
        var pants = DoorUnsealed.Form.PANTS;
        var sealed = DoorUnsealed.Form.SEALED;
        h.assertTrue(DoorUnsealed.answersIn(DoorUniqueness.OPEN_A_DOOR, sealed) && DoorUnsealed.answersIn(DoorUniqueness.OPEN_A_DOOR, pants),
                "Open a Door answers in every form");
        for (var power : new net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower[]{
                DoorUnsealed.AMBUSH_DOOR, DoorUnsealed.SWAP_PLACES, DoorRevolving.POWER})
            h.assertTrue(DoorUnsealed.answersIn(power, key) && !DoorUnsealed.answersIn(power, pants) && !DoorUnsealed.answersIn(power, sealed),
                    power.name() + " answers in the key form only");
        h.assertTrue(DoorUnsealed.answersIn(DoorUnsealed.SEAL_AWAY, key) && DoorUnsealed.answersIn(DoorUnsealed.SEAL_AWAY, pants)
                && !DoorUnsealed.answersIn(DoorUnsealed.SEAL_AWAY, sealed), "Seal Away answers unsealed only");
        var own = DoorUniqueness.UNIQUENESS.ownPowers();
        h.assertTrue(own.contains(DoorUnsealed.SEAL_AWAY) && own.contains(DoorUnsealed.AMBUSH_DOOR) && own.contains(DoorUnsealed.SWAP_PLACES)
                && own.contains(DoorRevolving.POWER), "All of them are in the key's list");
        h.assertTrue(DoorUnsealed.answersIn(DoorFracture.POWER, pants) && !DoorUnsealed.answersIn(DoorFracture.POWER, key)
                && !DoorUnsealed.answersIn(DoorFracture.POWER, sealed) && own.contains(DoorFracture.POWER),
                "Threshold Wall answers in the leggings form only");
        h.succeed();
    }

    /** Whoever the price spares changes at once, and draws no eye. */
    static void exemptAtOnce(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        h.assertTrue(DoorUnsealed.change(p, DoorUnsealed.Form.KEY), "Changed");
        h.assertTrue(!DoorUnsealed.swapping(p) && DoorUnsealed.form(p) == DoorUnsealed.Form.KEY, "At once");
        h.assertTrue(DoorWatcher.attention(DoorUniqueness.UNIQUENESS.state(p)) == 0f, "No eye drawn");
        h.succeed();
    }
}
