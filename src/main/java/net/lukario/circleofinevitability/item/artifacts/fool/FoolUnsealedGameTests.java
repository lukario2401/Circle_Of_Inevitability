package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Real-server checks for the unsealed Fool's Mask (FoolUnsealed). Named fool_unsealed_*, so -PfoolTests runs them.
 */
public final class FoolUnsealedGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("fool_unsealed_switch", () -> FoolUnsealedGameTests::switching);
        FUNCTIONS.register("fool_unsealed_prices", () -> FoolUnsealedGameTests::prices);
        FUNCTIONS.register("fool_unsealed_grafted", () -> FoolUnsealedGameTests::grafted);
        FUNCTIONS.register("fool_unsealed_echo", () -> FoolUnsealedGameTests::echo);
        FUNCTIONS.register("fool_unsealed_swap", () -> FoolUnsealedGameTests::swap);
    }

    private FoolUnsealedGameTests() {}

    private static final Uniqueness U = Fool.UNIQUENESS;

    private static Wielder w(ServerPlayer p) {
        return UniquenessTestKit.wielder(p, U);
    }

    private static boolean looksUnsealed(ItemStack stack) {
        Equippable e = stack.get(DataComponents.EQUIPPABLE);
        return e != null && e.assetId().isPresent() && e.assetId().get().equals(FoolUnsealed.UNSEALED_ASSET);
    }

    /** Sneak-switch unseals it (and its look); sealing again waits for SEAL_CALM_SECONDS out of a fight. */
    private static void switching(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = UniquenessTestKit.bearer(h, U, UniquenessTestKit.Hold.HAND, "fool-unseal");
        h.addCleanup(ok -> U.reset(p));
        ItemStack mask = p.getMainHandItem();
        UniquenessItem item = (UniquenessItem) U.item();
        h.assertTrue(U.levels().size() == 2 && U.mode(mask) == FoolUnsealed.SEALED && !looksUnsealed(mask), "It starts sealed");
        h.assertTrue(item.switchMode(sl, p, mask, 1) && U.mode(mask) == FoolUnsealed.UNSEALED, "Unsealed");
        h.assertTrue(looksUnsealed(mask) && mask.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE) == null, "Cracked look, no glint");
        U.state(p).putLong(FoolUnsealed.LAST_FIGHT, sl.getGameTime());          // a blow given or taken just now
        U.state(p).putLong("mode_ready", 0);
        h.assertTrue(!item.switchMode(sl, p, mask, 1) && U.mode(mask) == FoolUnsealed.UNSEALED, "In a fight it will not seal");
        U.state(p).putLong(FoolUnsealed.LAST_FIGHT, sl.getGameTime() - (FoolUnsealed.SEAL_CALM_SECONDS + 1) * 20L);
        h.assertTrue(item.switchMode(sl, p, mask, 1) && U.mode(mask) == FoolUnsealed.SEALED && !looksUnsealed(mask),
                "Out of the fight long enough: sealed again");
        h.succeed();
    }

    /** Unsealed: 8 marionettes at 2 stacks, a 2.5 minute fuse (the time gone keeps its share), 3 hearts less. */
    private static void prices(GameTestHelper h) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, UniquenessTestKit.Hold.WORN, "fool-prices");
        h.addCleanup(ok -> U.reset(p));
        ItemStack mask = p.getItemBySlot(U.wornSlot());
        FoolDownsides.LosingControl control = UniquenessTestKit.drawback(U, FoolDownsides.LosingControl.class);
        h.assertTrue(FoolMarionettes.max(p) == FoolMarionettes.MAX && FoolMarionettes.spreadAt(p) == FoolMarionettes.SPREAD_AT, "Sealed numbers");
        for (int i = 0; i < 60; i++) control.second(w(p));
        h.assertTrue(control.clock().left(w(p)) == FoolDownsides.CONTROL_SECONDS - 60, "A minute gone of five");
        U.setMode(mask, FoolUnsealed.UNSEALED);
        control.modeSwitched(w(p), FoolUnsealed.UNSEALED);
        h.assertTrue(FoolUnsealed.unsealed(p), "Worn and unsealed");
        h.assertTrue(control.clock().seconds(w(p)) == FoolDownsides.CONTROL_SECONDS_UNSEALED, "Two and a half minutes unsealed");
        h.assertTrue(control.clock().left(w(p)) == FoolDownsides.CONTROL_SECONDS_UNSEALED - 30,
                "A fifth gone stays a fifth gone, got " + control.clock().left(w(p)));
        h.assertTrue(FoolMarionettes.max(p) == FoolUnsealed.MAX_UNSEALED && FoolMarionettes.spreadAt(p) == FoolUnsealed.SPREAD_AT_UNSEALED,
                "Unsealed: more marionettes, taken sooner");
        float before = p.getMaxHealth();
        FoolUnsealed.thinBlood(p);
        h.assertTrue(TestKit.near(p.getMaxHealth(), before - FoolUnsealed.THIN_BLOOD), "Three hearts less, got " + p.getMaxHealth());
        U.setMode(mask, FoolUnsealed.SEALED);
        FoolUnsealed.thinBlood(p);
        h.assertTrue(TestKit.near(p.getMaxHealth(), before), "Sealed: the hearts come back");
        h.succeed();
    }

    /** Two foes grafted together share every wound; a marionette's wound is partly grafted onto a foe. */
    private static void grafted(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        Mob a = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(0, 1, 0), 40, 40);
        Mob b = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(2, 1, 2), 40, 40);
        Mob c = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(0, 1, 2), 40, 40);
        FoolUnsealed.link(sl, a, b);
        h.assertTrue(FoolUnsealed.partner(a) == b && FoolUnsealed.partner(b) == a && FoolUnsealed.partner(c) == null, "Linked");
        a.hurtServer(sl, sl.damageSources().magic(), 6);
        h.assertTrue(TestKit.near(a.getHealth(), 34) && TestKit.near(b.getHealth(), 34),
                "Both took the wound once: " + a.getHealth() + ", " + b.getHealth());
        h.succeed();
    }

    /** An echo goes off once, weaker, and never echoes itself. */
    private static void echo(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = UniquenessTestKit.bearer(h, U, UniquenessTestKit.Hold.WORN, FoolUnsealed.UNSEALED, "fool-echo");
        h.addCleanup(ok -> U.reset(p));
        int[] runs = {0};
        float[] strength = {1};
        Runnable[] again = new Runnable[1];
        again[0] = () -> {
            runs[0]++;
            strength[0] = net.lukario.circleofinevitability.combat.Echo.strength(p);
            FoolUnsealed.echo(p, sl, again[0]);
        };
        FoolUnsealed.echo(p, sl, again[0]);
        h.runAfterDelay(FoolUnsealed.ECHO_DELAY * 4, () -> {
            h.assertTrue(runs[0] == 1, "The echo ran once, got " + runs[0]);
            h.assertTrue(TestKit.near(strength[0], FoolUnsealed.ECHO_STRENGTH), "At half strength, got " + strength[0]);
            h.succeed();
        });
    }

    /** A heavy blow is swapped onto the nearest marionette: they trade places and it takes the hit. */
    private static void swap(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = UniquenessTestKit.bearer(h, U, UniquenessTestKit.Hold.WORN, FoolUnsealed.UNSEALED, "fool-swap");
        p.setPos(h.absoluteVec(new Vec3(.5, 1, .5)));
        Husk puppet = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(2, 1, 2), 40, 40);
        Husk brute = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(0, 1, 2));
        h.addCleanup(ok -> {
            FoolMarionettes.GROUP.releaseAll(p);
            U.reset(p);
        });
        h.assertTrue(FoolMarionettes.GROUP.take(puppet, p, 20 * 60), "A marionette");
        Vec3 mine = p.position(), theirs = puppet.position();
        FoolUnsealed.Powers powers = UniquenessTestKit.boon(U, FoolUnsealed.Powers.class);
        float left = powers.taken(w(p), sl.damageSources().mobAttack(brute), p.getMaxHealth() * .5f);
        h.assertTrue(left == 0, "The blow is not theirs, got " + left);
        h.assertTrue(p.position().distanceTo(theirs) < .01 && puppet.position().distanceTo(mine) < .01, "They traded places");
        h.assertTrue(powers.taken(w(p), sl.damageSources().mobAttack(brute), p.getMaxHealth() * .5f) > 0, "Then it rests");
        h.runAfterDelay(3, () -> {
            h.assertTrue(puppet.getHealth() < 40, "The marionette took the hit");
            h.succeed();
        });
    }
}
