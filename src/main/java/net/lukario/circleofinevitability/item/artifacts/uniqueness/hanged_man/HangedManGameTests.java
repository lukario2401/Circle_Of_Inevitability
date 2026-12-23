package net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man.HangedManPathway;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobRules;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Real-server checks for The Hanged Man's core (part 1): registration, Beyonder-only souls, the 33 cap, slots, a lost
 * soul, saving, and who takes a kill's soul. Run with -PonlyTests=hanged_man (every part's hanged_man_* tests).
 */
public final class HangedManGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("hanged_man_registered", () -> HangedManGameTests::registered);
        FUNCTIONS.register("hanged_man_beyonder_only", () -> HangedManGameTests::beyonderOnly);
        FUNCTIONS.register("hanged_man_cap_33", () -> HangedManGameTests::cap33);
        FUNCTIONS.register("hanged_man_slots", () -> HangedManGameTests::slots);
        FUNCTIONS.register("hanged_man_lose", () -> HangedManGameTests::lose);
        FUNCTIONS.register("hanged_man_save_load", () -> HangedManGameTests::saveLoad);
        FUNCTIONS.register("hanged_man_awake", () -> HangedManGameTests::awake);
        FUNCTIONS.register("hanged_man_joined", () -> HangedManGameTests::joined);
        FUNCTIONS.register("hanged_man_kill_takes_soul", () -> HangedManGameTests::killTakesSoul);
    }
    private HangedManGameTests() {}

    private static final Uniqueness U = HangedMan.UNIQUENESS;

    private static ServerPlayer bearer(GameTestHelper h, Hold hold) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, hold, "hanged-man-test");
        HangedManSouls.clear(p);
        return p;
    }

    /** A Hanged Man Beyonder zombie (no AI) at Sequence 'sequence'. */
    private static Zombie beyonder(GameTestHelper h, int sequence) {
        Zombie mob = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 1));
        BeyonderMobs.make(mob, HangedManPathway.PATHWAY, sequence);
        return mob;
    }

    /** The item, its shape as a Uniqueness, its drop and the core boon first. */
    private static void registered(GameTestHelper h) {
        h.assertTrue(U.is(new ItemStack(ModItems.HANGED_MAN.get())), "ModItems.HANGED_MAN is the glove");
        h.assertTrue(HangedMan.ID.equals(U.id()), "Its id is 'hanged_man' (the model and glow find it by that)");
        h.assertTrue(HangedMan.ID.equals(HangedManGlow.ITEM_ID), "Part 2's glow uses the same id");
        h.assertTrue(U.hasNoMeter(), "No meter");
        h.assertTrue(U.answersKeyFromInventory(), "R reaches it from anywhere on you");
        h.assertTrue(U.picker() != null, "Sneak + R opens its own screen (Hooks.openScreen)");
        h.assertTrue(U.ownPowers().size() == 1 && U.ownPowers().getFirst() == HangedMan.SOULS_GIFT, "One power on R: Soul's Gift");
        h.assertTrue(!U.boons().isEmpty() && U.boons().getFirst() == HangedMan.CORE, "HangedManCore is its first boon");
        var drop = BeyonderMobRules.UNIQUENESSES.get(HangedManPathway.PATHWAY);
        h.assertTrue(drop != null && drop.get() == ModItems.HANGED_MAN.get(), "Dark Angel bosses drop it");
        h.assertTrue(U.tooltip() != null, "It has its tooltip");
        h.assertTrue(U.keyOnly(), "A plain right-click does nothing: only R casts it");
        h.succeed();
    }

    /** Only Beyonder mobs have a soul to give; the soul remembers its Pathway and Sequence. */
    private static void beyonderOnly(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        Zombie plain = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 1));
        h.assertTrue(!HangedManSouls.capturable(plain), "A normal zombie has no soul to give");
        h.assertTrue(HangedManSouls.capture(p, plain) == null && HangedManSouls.count(p) == 0, "Nothing stored for it");
        h.assertTrue(!HangedManSouls.capturable(p), "A player is never taken");

        Zombie mob = beyonder(h, 7);
        h.assertTrue(HangedManSouls.capturable(mob), "A Beyonder zombie can give its soul");
        HangedManSoul soul = HangedManCapture.take(h.getLevel(), p, mob);
        h.assertTrue(soul != null && HangedManSouls.count(p) == 1, "Its soul is in the glove");
        h.assertTrue(HangedManPathway.PATHWAY.equals(soul.pathway()) && soul.sequence() == 7, "The soul keeps Pathway and Sequence");
        h.assertTrue("minecraft:zombie".equals(soul.type()) && soul.in(), "It knows its mob type and starts inside the glove");
        h.assertTrue(!soul.body().contains("UUID") && !soul.body().contains("Pos"), "The saved body forgets where it died");
        h.succeed();
    }

    /** Characteristics lying around 'mob' (within 6 blocks). */
    private static long characteristicsNear(GameTestHelper h, net.minecraft.world.entity.Entity mob) {
        return h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, mob.getBoundingBox().inflate(6),
                item -> item.getItem().getItem() instanceof net.lukario.circleofinevitability.item.BeyonderCharacteristicItem).size();
    }

    /**
     * A real kill with the glove in hand: the soul goes in and no characteristic drops (the drop used to run first and
     * left nothing to take). With a full glove the characteristic drops as usual.
     */
    private static void killTakesSoul(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        Zombie mob = beyonder(h, 7);
        mob.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(p), 1000f);
        h.assertTrue(!mob.isAlive(), "The mob died");
        h.assertTrue(HangedManSouls.count(p) == 1, "Its soul went into the glove");
        h.assertTrue(characteristicsNear(h, mob) == 0, "No characteristic dropped");

        Zombie mob2 = beyonder(h, 8);
        for (int i = HangedManSouls.count(p); i < HangedManSouls.MAX_SOULS; i++) HangedManSouls.capture(p, mob2);
        h.assertTrue(HangedManSouls.full(p), "Glove full");
        mob2.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(p), 1000f);
        h.assertTrue(!mob2.isAlive() && characteristicsNear(h, mob2) == 1, "A full glove lets the characteristic drop");
        h.succeed();
    }

    /** 33 souls and no more. */
    private static void cap33(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        Zombie mob = beyonder(h, 8);
        for (int i = 0; i < HangedManSouls.MAX_SOULS; i++)
            h.assertTrue(HangedManSouls.capture(p, mob) != null, "Soul " + (i + 1) + " fits");
        h.assertTrue(HangedManSouls.full(p) && HangedManSouls.count(p) == 33, "33 souls: full");
        h.assertTrue(HangedManCapture.take(h.getLevel(), p, mob) == null, "The 34th is refused");
        h.assertTrue(HangedManSouls.count(p) == 33, "Still 33");
        h.succeed();
    }

    /** Three slots, one soul may fill several, R's selection wraps round. */
    private static void slots(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        Zombie mob = beyonder(h, 6);
        HangedManSoul a = HangedManSouls.capture(p, mob), b = HangedManSouls.capture(p, mob);
        h.assertTrue(a != null && b != null, "Two souls");
        h.assertTrue(HangedManSouls.setSlot(p, 0, a.id()), "First soul into slot 1");
        h.assertTrue(HangedManSouls.setSlot(p, 2, b.id()), "Second soul into slot 3");
        h.assertTrue(HangedManSouls.isSlotted(p, a.id()) && HangedManSouls.slot(p, 1) == null, "Slot 2 empty");
        h.assertTrue(HangedManSouls.setSlot(p, 1, a.id()), "The first soul into slot 2 as well");
        h.assertTrue(HangedManSouls.slot(p, 0) != null && HangedManSouls.slot(p, 0).id().equals(a.id())
                && HangedManSouls.slot(p, 1) != null && HangedManSouls.slot(p, 1).id().equals(a.id()), "One soul fills two slots");
        h.assertTrue(HangedManSouls.clearSlot(p, 0) && HangedManSouls.slot(p, 1) != null, "Emptying one leaves the other");
        h.assertTrue(!HangedManSouls.setSlot(p, 3, a.id()) && !HangedManSouls.setSlot(p, 0, UUID.randomUUID()),
                "No fourth slot, no unknown soul");
        List<HangedManSoul> slotted = HangedManSouls.slotted(p);
        h.assertTrue(slotted.size() == 1, "Two zombie souls slotted count as one kind (no stacking)");
        HangedManSouls.select(p, 2);
        h.assertTrue(HangedManSouls.selectNext(p) == 0 && HangedManSouls.selected(p) == 0, "Next slot wraps round to 1");
        h.assertTrue(HangedManSouls.clearSlot(p, 1) && HangedManSouls.slot(p, 1) == null, "A slot can be emptied");
        h.succeed();
    }

    /** A lost soul is gone and leaves its slot. */
    private static void lose(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        Zombie mob = beyonder(h, 5);
        HangedManSoul soul = HangedManSouls.capture(p, mob);
        h.assertTrue(soul != null && HangedManSouls.setSlot(p, 0, soul.id()), "A slotted soul");
        HangedManSoul lost = HangedManSouls.lose(p, soul.id());
        h.assertTrue(lost != null && lost.state() == HangedManSoul.State.LOST, "lose returns the lost copy");
        h.assertTrue(HangedManSouls.count(p) == 0 && HangedManSouls.soul(p, soul.id()) == null, "It is gone from the glove");
        h.assertTrue(HangedManSouls.slot(p, 0) == null, "Its slot is empty");
        h.assertTrue(!HangedManSouls.release(p, soul.id()), "A lost soul can't be let out");
        h.succeed();
    }

    /** A soul saves and loads whole; a lost one does not load. */
    private static void saveLoad(GameTestHelper h) {
        CompoundTag body = new CompoundTag();
        body.putString("marker", "kept");
        HangedManSoul soul = new HangedManSoul(UUID.randomUUID(), "minecraft:husk", "Husk", 30f, true, HangedManPathway.PATHWAY,
                4, HangedManSoul.State.IN, null, true, 1234L, body);
        HangedManSoul back = HangedManSoul.load(soul.save());
        h.assertTrue(back != null && back.id().equals(soul.id()) && back.type().equals(soul.type()), "Id and type");
        h.assertTrue(back.baby() && back.guard() && back.sequence() == 4 && back.maxHealth() == 30f, "Its details");
        h.assertTrue(HangedManPathway.PATHWAY.equals(back.pathway()) && back.caught() == 1234L, "Pathway and when it was taken");
        h.assertTrue("kept".equals(back.body().getStringOr("marker", "")), "Its body");
        h.assertTrue(HangedManSoul.load(soul.lost().save()) == null, "A lost soul does not come back");
        h.assertTrue(HangedManSoul.load(new CompoundTag()) == null, "An empty tag is no soul");
        h.succeed();
    }

    /** Awake in either hand; elsewhere on you it takes no souls but still counts as carried. */
    private static void awake(GameTestHelper h) {
        ServerPlayer main = bearer(h, Hold.HAND);
        h.assertTrue(HangedMan.awake(main) && HangedMan.power(main) == HangedMan.AWAKE_POWER, "Main hand: awake, full strength");
        h.assertTrue(HangedManCapture.taker(h.getLevel(), main) == main, "Its kills give souls");

        ServerPlayer off = UniquenessTestKit.bearer(h, U, Hold.OFF_HAND, "hanged-man-off");
        h.assertTrue(HangedMan.awake(off), "Off hand: awake");

        ServerPlayer pocket = UniquenessTestKit.bearer(h, U, Hold.INVENTORY, "hanged-man-pocket");
        h.assertTrue(!HangedMan.awake(pocket) && HangedMan.carries(pocket), "In the inventory: carried, not awake");
        h.assertTrue(HangedMan.power(pocket) == HangedMan.ASLEEP_POWER, "Half strength there");
        h.assertTrue(HangedManCapture.taker(h.getLevel(), pocket) == null, "Its kills give no souls");

        ServerPlayer none = UniquenessTestKit.bearer(h, U, Hold.NONE, "hanged-man-none");
        h.assertTrue(!HangedMan.carries(none) && HangedManCapture.taker(h.getLevel(), none) == null, "Without it: nothing");
        h.succeed();
    }

    /** Every part is joined: a released soul comes out as a servant, goes back in, and a dead servant loses its soul. */
    private static void joined(GameTestHelper h) {
        h.assertTrue(HangedManWiring.connected(), "HangedManWiring ran when the glove registered");
        ServerPlayer p = bearer(h, Hold.HAND);
        TestKit.room(h);
        HangedManSoul soul = HangedManSouls.capture(p, beyonder(h, 7));
        h.assertTrue(soul != null, "A soul to let out");
        h.assertTrue(HangedManSouls.release(p, soul.id()), "Hooks.summon (part 3) brings it out");
        HangedManSoul out = HangedManSouls.soul(p, soul.id());
        var servant = out == null ? null : HangedManSouls.servant(p, out);
        h.assertTrue(out != null && out.out() && servant != null, "It is out, with a servant in the world");
        h.assertTrue(HangedManSouls.isServant(servant) && HangedManServants.isServant(servant), "Both sides know the servant");
        h.assertTrue(!HangedManSouls.capturable((net.minecraft.world.entity.LivingEntity) servant), "A servant gives no soul");
        h.assertTrue(HangedManSouls.recall(p, soul.id()) && HangedManSouls.soul(p, soul.id()).in(), "Hooks.dismiss sends it back in");
        h.assertTrue(HangedManSouls.release(p, soul.id()), "Out again");
        var again = HangedManSouls.servant(p, HangedManSouls.soul(p, soul.id()));
        h.assertTrue(again instanceof net.minecraft.world.entity.LivingEntity, "A living servant");
        ((net.minecraft.world.entity.LivingEntity) again).kill(h.getLevel());
        h.runAfterDelay(2, () -> {
            h.assertTrue(HangedManSouls.soul(p, soul.id()) == null && HangedManSouls.count(p) == 0, "Its death lost the soul");
            h.succeed();
        });
    }
}
