package net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.dark_angel.DarkAngel;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Projection;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.BeyonderCharacteristicItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Real-server checks for part 3 of The Hanged Man: servants (release, recall, Attack/Guard, death loses the soul, a
 * servant gone without dying comes back in), R (a quick second press moves the slot) and the soul screen's buttons.
 * Run with -PonlyTests=hanged_man.
 */
public final class HangedManServantGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("hanged_man_servant_release_recall", () -> HangedManServantGameTests::releaseRecall);
        FUNCTIONS.register("hanged_man_servant_death", () -> HangedManServantGameTests::death);
        FUNCTIONS.register("hanged_man_servant_guard", () -> HangedManServantGameTests::guard);
        FUNCTIONS.register("hanged_man_servant_vanished", () -> HangedManServantGameTests::vanished);
        FUNCTIONS.register("hanged_man_r_double_tap", () -> HangedManServantGameTests::doubleTap);   // now: the sneak + R ability list
        FUNCTIONS.register("hanged_man_screen_buttons", () -> HangedManServantGameTests::screenButtons);
    }
    private HangedManServantGameTests() {}

    private static ServerPlayer bearer(GameTestHelper h) {
        HangedManWiring.connect();
        ServerPlayer p = UniquenessTestKit.bearer(h, HangedMan.UNIQUENESS, Hold.HAND, "hanged-servant-test");
        HangedManSouls.clear(p);
        return p;
    }

    /** One Dark Angel zombie soul at Sequence 'sequence' in the glove (its body is discarded). */
    private static HangedManSoul soul(GameTestHelper h, ServerPlayer p, int sequence) {
        Zombie mob = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 1));
        BeyonderMobs.make(mob, DarkAngel.PATHWAY, sequence);
        HangedManSoul soul = HangedManSouls.capture(p, mob);
        mob.discard();
        return soul;
    }

    private static Entity servantOf(ServerPlayer p, HangedManSoul soul) {
        HangedManSoul now = HangedManSouls.soul(p, soul.id());
        return now == null ? null : HangedManSouls.servant(p, now);
    }

    /** Out as a spectral copy of the same Beyonder, on its owner's side; back in with its soul kept. */
    private static void releaseRecall(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        HangedManSoul soul = soul(h, p, 7);
        h.assertTrue(soul != null, "A soul to let out");
        h.assertTrue(HangedManSouls.release(p, soul.id()), "It comes out");
        Entity servant = servantOf(p, soul);
        h.assertTrue(servant instanceof Zombie, "As a zombie again");
        LivingEntity body = (LivingEntity) servant;
        h.assertTrue(BeyonderMobs.isBeyonder(body) && DarkAngel.PATHWAY.equals(BeyonderMobs.pathway(body))
                && BeyonderMobs.sequence(body) == 7, "The same Beyonder: Pathway and Sequence");
        h.assertTrue(Projection.is(servant) && Marionette.isSummoned(servant) && Marionette.isMarionetteOf(servant, p),
                "See-through and on its owner's side");
        h.assertTrue(HangedManServants.isServant(servant) && soul.id().equals(HangedManServants.soulOf(servant)), "It knows its soul");
        h.assertTrue(HangedManSouls.soul(p, soul.id()).out(), "The soul reads Out");
        h.assertTrue(!HangedManSouls.release(p, soul.id()), "Not out twice");

        h.assertTrue(HangedManSouls.recall(p, soul.id()), "Recalled");
        h.assertTrue(servant.isRemoved(), "The servant is gone");
        h.assertTrue(HangedManSouls.soul(p, soul.id()) != null && HangedManSouls.soul(p, soul.id()).in(), "Its soul is back in, kept");
        h.succeed();
    }

    /** It dies: its soul is lost for good, and its characteristic drops then. */
    private static void death(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        HangedManSoul soul = soul(h, p, 6);
        h.assertTrue(soul != null && HangedManSouls.setSlot(p, 0, soul.id()) && HangedManSouls.release(p, soul.id()), "Slotted and out");
        Entity servant = servantOf(p, soul);
        h.assertTrue(servant instanceof LivingEntity, "A servant");
        ((LivingEntity) servant).kill(h.getLevel());
        h.runAfterDelay(2, () -> {
            h.assertTrue(HangedManSouls.soul(p, soul.id()) == null && HangedManSouls.count(p) == 0, "Its soul is lost");
            h.assertTrue(HangedManSouls.slot(p, 0) == null, "Its slot is empty");
            boolean dropped = !h.getLevel().getEntitiesOfClass(ItemEntity.class, servant.getBoundingBox().inflate(6),
                    item -> item.getItem().getItem() instanceof BeyonderCharacteristicItem).isEmpty();
            h.assertTrue(dropped, "A released soul drops its characteristic when killed");
            h.succeed();
        });
    }

    /** Guard keeps it by its owner; Attack frees it. Switching works while it is out. */
    private static void guard(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        HangedManSoul soul = soul(h, p, 8);
        h.assertTrue(soul != null && HangedManSouls.setGuard(p, soul.id(), true), "Set to Guard while in");
        h.assertTrue(HangedManSouls.release(p, soul.id()), "Out");
        Entity servant = servantOf(p, soul);
        h.assertTrue(Marionette.isGuarding(servant) && Marionette.guardRadius(servant) == HangedManServants.GUARD_RADIUS,
                "It comes out guarding");
        h.assertTrue(HangedManControls.act(p, HangedManControls.Action.GUARD, soul.id(), 0), "The screen's Attack button");
        h.assertTrue(!Marionette.isGuarding(servant) && !HangedManSouls.soul(p, soul.id()).guard(), "It attacks now");
        h.assertTrue(HangedManControls.act(p, HangedManControls.Action.GUARD, soul.id(), 1) && Marionette.isGuarding(servant), "Guard again");
        HangedManSouls.recallAll(p);
        h.succeed();
    }

    /** A servant gone without dying (its strings cut, discarded) counts back in, its soul kept. */
    private static void vanished(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        HangedManSoul soul = soul(h, p, 9);
        h.assertTrue(soul != null && HangedManSouls.release(p, soul.id()), "Out");
        Entity servant = servantOf(p, soul);
        servant.discard();
        h.assertTrue(HangedManServants.sweep(p) == 1, "The sweep finds it gone");
        h.assertTrue(HangedManSouls.soul(p, soul.id()) != null && HangedManSouls.soul(p, soul.id()).in(), "Back in, not lost");
        h.succeed();
    }

    /** Sneak + R lists every slotted soul's abilities; picking one makes R use that slot and cast that ability. */
    private static void doubleTap(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        HangedManSoul a = soul(h, p, 7), b = soul(h, p, 5);
        h.assertTrue(HangedManSouls.setSlot(p, 0, a.id()) && HangedManSouls.setSlot(p, 1, b.id()), "Two slots filled");
        HangedManSouls.select(p, 0);
        java.util.List<HangedManControls.Pick> picks = HangedManControls.picks(p);
        int fromA = HangedManPowers.abilitiesOf(HangedManPowers.toSoul(a, 0)).size();
        int fromB = HangedManPowers.abilitiesOf(HangedManPowers.toSoul(b, 1)).size();
        h.assertTrue(picks.size() == fromA + fromB && fromB > 0, "Every ability of both slotted souls is listed");
        HangedManControls.Pick first = null;
        for (HangedManControls.Pick pick : picks) if (pick.slot() == 1) { first = pick; break; }
        h.assertTrue(first != null && HangedManControls.pick(p, first), "Picked slot 2's first ability");
        h.assertTrue(HangedManSouls.selected(p) == 1, "R now uses slot 2");
        var chosen = HangedManPowers.abilityOf(HangedManPowers.toSoul(p, b, 1));
        h.assertTrue(chosen != null && chosen.name().equals(first.ability()), "R casts the picked ability, not the best one");
        h.assertTrue(HangedManSouls.selected(p) == 1, "R casts at once: no tap moves the slot");
        HangedManControls.pressR(p, h.getLevel());
        h.assertTrue(HangedManSouls.selected(p) == 1, "R never moves the slot");

        // one soul in all three slots, a different ability in each
        var all = HangedManPowers.abilitiesOf(HangedManPowers.toSoul(b, 0));
        h.assertTrue(all.size() >= 3, "A Sequence 5 soul has at least three abilities");
        for (int i = 0; i < 3; i++) {
            h.assertTrue(HangedManSouls.setSlot(p, i, b.id()), "The same soul into slot " + (i + 1));
            h.assertTrue(HangedManControls.pick(p, new HangedManControls.Pick(i, b.id(), all.get(i).name())), "Slot " + (i + 1) + " picks its own ability");
        }
        for (int i = 0; i < 3; i++) {
            var cast = HangedManPowers.abilityOf(HangedManPowers.toSoul(p, b, i));
            h.assertTrue(cast != null && cast.name().equals(all.get(i).name()), "Slot " + (i + 1) + " casts " + all.get(i).name());
        }
        HangedManSouls.select(p, 2);
        h.assertTrue(HangedManPowers.castingSlot(p, b) == 2, "R casts from the selected slot");
        h.assertTrue(HangedManSouls.slotted(p).size() == 1, "Its passives count once");
        h.succeed();
    }

    /** The soul screen's buttons do what they say, and only while the glove is carried. */
    private static void screenButtons(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        HangedManSoul a = soul(h, p, 7), b = soul(h, p, 5);
        h.assertTrue(HangedManControls.act(p, HangedManControls.Action.SLOT, a.id(), 0), "Slot 1");
        h.assertTrue(HangedManControls.act(p, HangedManControls.Action.SLOT, b.id(), 2), "Slot 3");
        h.assertTrue(HangedManControls.act(p, HangedManControls.Action.SELECT, null, 2) && HangedManSouls.selected(p) == 2, "R on slot 3");
        h.assertTrue(HangedManControls.act(p, HangedManControls.Action.RELEASE_SLOTTED, null, 0)
                && HangedManSouls.out(p).size() == 2, "Release slotted lets both out");
        h.assertTrue(HangedManControls.act(p, HangedManControls.Action.RECALL_ALL, null, 0)
                && HangedManSouls.out(p).isEmpty(), "Recall all brings them back");
        h.assertTrue(HangedManControls.act(p, HangedManControls.Action.CLEAR_SLOT, null, 0) && HangedManSouls.slot(p, 0) == null, "Clear slot 1");

        ServerPlayer none = UniquenessTestKit.bearer(h, HangedMan.UNIQUENESS, Hold.NONE, "hanged-servant-none");
        h.assertTrue(!HangedManControls.act(none, HangedManControls.Action.RECALL_ALL, null, 0), "No glove: no buttons");
        h.succeed();
    }
}
