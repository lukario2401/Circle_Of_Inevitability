package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.error.ErrorPathway;
import net.lukario.circleofinevitability.combat.AirSwings;
import net.lukario.circleofinevitability.combat.TestKit;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Spirit Forge, part 3: the attack chains (AttackChains). Run with -PonlyTests=spirit_forge_chain_*. A test player has no player tick
 * of its own, so its vanilla attack ticker stands still: each test swings at the air first, and from then on the chain's own clock
 * says how charged a click is. Somebody "hit" by the arc is checked with AttackChains.lastStruck, the one aimed at by their health.
 */
public final class SpiritForgeChainGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("spirit_forge_chain_table_sane", () -> SpiritForgeChainGameTests::tableSane);
        FUNCTIONS.register("spirit_forge_chain_lands_later", () -> SpiritForgeChainGameTests::landsLater);
        FUNCTIONS.register("spirit_forge_chain_steps", () -> SpiritForgeChainGameTests::steps);
        FUNCTIONS.register("spirit_forge_chain_scythe_arc", () -> SpiritForgeChainGameTests::scytheArc);
        FUNCTIONS.register("spirit_forge_chain_arc_unaimed", () -> SpiritForgeChainGameTests::arcUnaimed);
        FUNCTIONS.register("spirit_forge_chain_rapier_one", () -> SpiritForgeChainGameTests::rapierOne);
        FUNCTIONS.register("spirit_forge_chain_spear_close", () -> SpiritForgeChainGameTests::spearClose);
        FUNCTIONS.register("spirit_forge_chain_charge", () -> SpiritForgeChainGameTests::charge);
        FUNCTIONS.register("spirit_forge_chain_dagger_fast", () -> SpiritForgeChainGameTests::daggerFast);
        FUNCTIONS.register("spirit_forge_chain_pathway_combo", () -> SpiritForgeChainGameTests::pathwayCombo);
        FUNCTIONS.register("spirit_forge_chain_swap_drops", () -> SpiritForgeChainGameTests::swapDrops);
        FUNCTIONS.register("spirit_forge_chain_early_click", () -> SpiritForgeChainGameTests::earlyClick);
    }

    private SpiritForgeChainGameTests() {}

    /** Long enough after a swing that the next click is charged, whatever the weapon. */
    private static final int CHARGED = 30;

    /** Somebody at the middle of the test, looking along +z, with this weapon asleep in hand; they have swung at the air just now. */
    private static ServerPlayer smith(GameTestHelper h, WeaponType type) {
        ServerPlayer p = TestKit.player(h, "forge-chain", new Vec3(1.5, 1, 1.5));
        TestKit.room(h);
        look(p, 0);
        p.setItemInHand(InteractionHand.MAIN_HAND, SpiritWeapons.make(type, 9, Quality.SOUND, null, Hilt.LEATHER, ""));
        AirSwings.swung(p);
        return p;
    }

    private static void look(ServerPlayer p, float yaw) {
        p.setYRot(yaw);
        p.setYHeadRot(yaw);
        p.setXRot(0);
    }

    /** A husk that stands still, 'x' to the side and 'z' ahead of the smith. */
    private static Mob husk(GameTestHelper h, double x, double z) {
        Mob husk = h.spawn(EntityTypes.HUSK, new net.minecraft.core.BlockPos(1, 1, 1));
        husk.setNoAi(true);
        husk.setNoGravity(true);
        h.addCleanup(ok -> husk.discard());
        Vec3 at = h.absoluteVec(new Vec3(1.5 + x, 1, 1.5 + z));
        husk.setPos(at.x, at.y, at.z);
        TestKit.health(husk, 200, 200);
        h.runAfterDelay(10, () -> husk.setHealth(200));                     // the smith's first swing may have grazed them
        return husk;
    }

    private static boolean hurt(Mob one) { return one.getHealth() < one.getMaxHealth(); }

    private static void tableSane(GameTestHelper h) {
        Set<String> swings = new HashSet<>();
        for (WeaponType type : WeaponType.values()) {
            List<AttackChains.Step> chain = AttackChains.CHAINS.get(type);
            h.assertTrue(chain != null && !chain.isEmpty(), type + " has a chain");
            for (AttackChains.Step step : chain) {
                h.assertTrue(swings.add(step.swing()), step.swing() + " is used once");
                h.assertTrue(step.impact() >= 1 && step.impact() < step.ticks(), step.swing() + " lands within its swing");
                h.assertTrue(step.ticks() < AttackChains.RESET, step.swing() + " is over before the chain starts again");
                h.assertTrue(step.arc() >= 0 && step.arc() <= 360 && step.share() > 0 && step.others() >= 0, step.swing() + " has sane shares");
                h.assertTrue(step.arc() > 0 == step.others() > 0, step.swing() + ": an arc and a share for those in it go together");
                h.assertTrue(20 / type.hitsPerSecond() > step.impact(), step.swing() + " lands before the next charged click");
            }
        }
        h.succeed();
    }

    private static void landsLater(GameTestHelper h) {
        ServerPlayer p = smith(h, WeaponType.SWORD);
        Mob husk = husk(h, 0, 2);
        int impact = AttackChains.CHAINS.get(WeaponType.SWORD).get(1).impact();
        h.runAfterDelay(CHARGED, () -> {
            p.attack(husk);
            h.assertTrue(!hurt(husk) && AttackChains.pending(p), "The click itself does nothing yet");
        });
        h.runAfterDelay(CHARGED + impact - 1, () -> h.assertTrue(!hurt(husk), "Not before the blade is there"));
        h.runAfterDelay(CHARGED + impact + 2, () -> {
            h.assertTrue(hurt(husk) && !AttackChains.pending(p), "It lands: " + husk.getHealth());
            h.assertTrue(AttackChains.ticksSinceSwing(p) >= CHARGED - 1 && AttackChains.ticksSinceSwing(p) <= CHARGED + 1,
                    "Ticks since the swing before: " + AttackChains.ticksSinceSwing(p));
            h.assertTrue(!AttackChains.landing(p), "The landing is over");
            h.assertTrue(!net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique.has(p, Attributes.ATTACK_SPEED,
                    net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique.id("spirit_forge_charge")), "The attack speed is as it was");
            h.succeed();
        });
    }

    private static void steps(GameTestHelper h) {
        ServerPlayer p = smith(h, WeaponType.RAPIER);                       // three steps
        h.assertTrue(AttackChains.step(p) == 0, "The first swing is the first step");
        for (int i = 1; i <= 3; i++) {
            int expected = i % 3;
            h.runAfterDelay(i * 10, () -> {
                AirSwings.swung(p);
                h.assertTrue(AttackChains.step(p) == expected, "Step " + expected + ", not " + AttackChains.step(p));
            });
        }
        h.runAfterDelay(40, () -> {
            AirSwings.swung(p);
            h.assertTrue(AttackChains.step(p) == 1, "On it goes: " + AttackChains.step(p));
        });
        h.runAfterDelay(40 + AttackChains.RESET + 3, () -> {
            AirSwings.swung(p);
            h.assertTrue(AttackChains.step(p) == 0, "After a pause it starts over: " + AttackChains.step(p));
            p.setItemInHand(InteractionHand.MAIN_HAND, SpiritWeapons.make(WeaponType.SWORD, 9, Quality.SOUND, null, Hilt.LEATHER, ""));
        });
        h.runAfterDelay(40 + AttackChains.RESET + 8, () -> {
            AirSwings.swung(p);
            h.assertTrue(AttackChains.step(p) == 0, "Another weapon begins its own chain");
            h.succeed();
        });
    }

    private static void scytheArc(GameTestHelper h) {
        ServerPlayer p = smith(h, WeaponType.SCYTHE);
        Mob ahead = husk(h, 0, 2), left = husk(h, 2, .8), right = husk(h, -2, .8), behind = husk(h, 0, -1.5), far = husk(h, 1, 7);
        h.runAfterDelay(CHARGED, () -> p.attack(ahead));
        h.runAfterDelay(CHARGED + 9, () -> {
            var struck = AttackChains.lastStruck(p);
            h.assertTrue(!struck.isEmpty() && struck.get(0) == ahead && hurt(ahead), "The one aimed at first");
            h.assertTrue(struck.contains(left) && struck.contains(right), "And everyone beside them");
            h.assertTrue(!struck.contains(behind) && !struck.contains(far), "Nobody behind, nobody out of reach");
            AirSwings.swung(p);                                             // at nobody: the arc is the same
        });
        h.runAfterDelay(CHARGED + 9 + CHARGED, () -> {
            look(p, 180);
            AirSwings.swung(p);
        });
        h.runAfterDelay(CHARGED + 9 + CHARGED + 9, () -> {
            var struck = AttackChains.lastStruck(p);
            h.assertTrue(struck.contains(behind) && !struck.contains(ahead) && !struck.contains(left), "Turned round, it is the other way round");
            h.succeed();
        });
    }

    /** Nobody on the crosshair: the nearest in the arc takes the attack, the others are swept along. */
    private static void arcUnaimed(GameTestHelper h) {
        ServerPlayer p = smith(h, WeaponType.SWORD);
        Mob far = husk(h, -1.6, 1.5), near = husk(h, 1.2, 1.2), behind = husk(h, 0, -1.5);
        h.runAfterDelay(CHARGED, () -> AirSwings.swung(p));
        h.runAfterDelay(CHARGED + 6, () -> {
            var struck = AttackChains.lastStruck(p);
            h.assertTrue(struck.size() == 2 && struck.get(0) == near && struck.contains(far), "The nearest first, then the other: " + struck);
            h.assertTrue(hurt(near) && hurt(far) && !hurt(behind), "Both in the arc are hurt, nobody behind");
            h.succeed();
        });
    }

    private static void rapierOne(GameTestHelper h) {
        ServerPlayer p = smith(h, WeaponType.RAPIER);
        Mob ahead = husk(h, 0, 2), beside = husk(h, .9, 2), after = husk(h, 0, 3);
        h.runAfterDelay(CHARGED, () -> AirSwings.swung(p));                  // who the crosshair is on when it lands
        h.runAfterDelay(CHARGED + 5, () -> {
            h.assertTrue(hurt(ahead) && !hurt(beside) && !hurt(after), "Only the first one on the point");
            h.assertTrue(AttackChains.lastStruck(p).size() == 1, "One: " + AttackChains.lastStruck(p).size());
            h.succeed();
        });
    }

    private static void spearClose(GameTestHelper h) {
        ServerPlayer p = smith(h, WeaponType.SPEAR);
        Mob husk = husk(h, 0, 1);
        h.runAfterDelay(CHARGED, () -> p.attack(husk));
        h.runAfterDelay(CHARGED + 7, () -> {
            h.assertTrue(!hurt(husk) && AttackChains.lastStruck(p).isEmpty(), "Point blank it does nothing");
            Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 1.5 + 3.5));
            husk.setPos(at.x, at.y, at.z);
        });
        h.runAfterDelay(CHARGED * 2 + 7, () -> p.attack(husk));
        h.runAfterDelay(CHARGED * 2 + 14, () -> {
            h.assertTrue(hurt(husk), "At the length of the shaft it does");
            h.succeed();
        });
    }

    private static void charge(GameTestHelper h) {
        ServerPlayer p = smith(h, WeaponType.SWORD);
        p.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(p.getAttribute(Attributes.ATTACK_SPEED).getBaseValue() / 3);    // a slow arm, so that five ticks are far from a full swing
        Mob first = husk(h, 0, 2), second = husk(h, 0, 2);
        Vec3 away = h.absoluteVec(new Vec3(1.5, 1, 9));
        Vec3 near = second.position();
        second.setPos(away.x, away.y, away.z);
        float[] full = new float[1];
        h.runAfterDelay(CHARGED * 2, () -> p.attack(first));
        h.runAfterDelay(CHARGED * 2 + 5, () -> {
            full[0] = 200 - first.getHealth();
            h.assertTrue(full[0] > 0 && TestKit.near(AttackChains.charge(p), 1), "A full blow: " + full[0] + " at " + AttackChains.charge(p));
            first.discard();
            second.setPos(near.x, near.y, near.z);
            p.attack(second);
        });
        h.runAfterDelay(CHARGED * 2 + 10, () -> {
            float weak = 200 - second.getHealth();
            h.assertTrue(AttackChains.charge(p) < .7f, "A hasty click: " + AttackChains.charge(p));
            h.assertTrue(weak > 0 && weak < full[0] * .8f, "Hits for less: " + weak + " of " + full[0]);
            h.succeed();
        });
    }

    private static void daggerFast(GameTestHelper h) {
        ServerPlayer p = smith(h, WeaponType.DAGGER);
        Mob husk = husk(h, 0, 1.2);
        float[] once = new float[1];
        h.runAfterDelay(CHARGED, () -> p.attack(husk));
        h.runAfterDelay(CHARGED + 5, () -> {
            once[0] = husk.getHealth();
            h.assertTrue(hurt(husk), "The first stab");
        });
        h.runAfterDelay(CHARGED + 7, () -> p.attack(husk));                  // 2.8 a second: inside the half second vanilla protects it
        h.runAfterDelay(CHARGED + 12, () -> {
            h.assertTrue(husk.getHealth() < once[0], "The second lands too: " + husk.getHealth());
            h.succeed();
        });
    }

    private static void pathwayCombo(GameTestHelper h) {
        ServerPlayer p = smith(h, WeaponType.SWORD);
        SoulCore.setPathway(p, "Error");
        Mob husk = husk(h, 0, 2);
        h.assertTrue(ErrorPathway.MELEE_COMBO.nextStep(p) == 0, "Nothing yet");
        h.runAfterDelay(CHARGED, () -> {
            p.attack(husk);
            h.assertTrue(ErrorPathway.MELEE_COMBO.nextStep(p) == 0, "Not at the click");
        });
        h.runAfterDelay(CHARGED + 6, () -> {
            h.assertTrue(hurt(husk) && ErrorPathway.MELEE_COMBO.nextStep(p) == 1, "The Pathway's own combo goes on at the landing: " + ErrorPathway.MELEE_COMBO.nextStep(p));
            h.succeed();
        });
    }

    private static void swapDrops(GameTestHelper h) {
        ServerPlayer p = smith(h, WeaponType.SCYTHE);
        Mob husk = husk(h, 0, 2);
        h.runAfterDelay(CHARGED, () -> p.attack(husk));
        h.runAfterDelay(CHARGED + 2, () -> p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
        h.runAfterDelay(CHARGED + 10, () -> {
            h.assertTrue(!hurt(husk), "Put away, it hits nobody");
            h.succeed();
        });
    }

    /** A click long before the blade arrives is dropped; one just before makes it land at once. */
    private static void earlyClick(GameTestHelper h) {
        ServerPlayer p = smith(h, WeaponType.SCYTHE);                        // lands after 6
        Mob husk = husk(h, 0, 2);
        h.runAfterDelay(CHARGED, () -> p.attack(husk));
        h.runAfterDelay(CHARGED + 2, () -> {
            p.attack(husk);
            h.assertTrue(AttackChains.step(p) == 1 && !hurt(husk), "Too early: still the same step");
        });
        h.runAfterDelay(CHARGED + 5, () -> {
            p.attack(husk);
            h.assertTrue(hurt(husk) && AttackChains.step(p) == 2, "It lands at once and the next step begins: " + AttackChains.step(p));
            h.succeed();
        });
    }
}
