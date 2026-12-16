package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Real-server checks for the unsealed Door (door-unsealed/CONTRACT.md). Run with -PdoorUnsealedTests (every name starts
 * with door_unsealed_, so -PdoorTests runs them too). Registered by CircleOfInevitability; register nowhere else.
 *
 * Shared by the ten parts of the unsealed Door: each part adds its own lines in the static block (one
 * FUNCTIONS.register each, under its part's comment), its own test methods (here or in a class of its own), and a
 * test_instance JSON named door_unsealed_*.json. Only add lines; never change another part's.
 */
public final class DoorUnsealedGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        // 1 core (DoorUnsealed)
        FUNCTIONS.register("door_unsealed_starts_sealed", () -> DoorUnsealedGameTests::startsSealed);
        FUNCTIONS.register("door_unsealed_core_unseal_key", () -> DoorUnsealedCoreTests::unsealKey);
        FUNCTIONS.register("door_unsealed_core_leggings", () -> DoorUnsealedCoreTests::leggings);
        FUNCTIONS.register("door_unsealed_core_seal_again", () -> DoorUnsealedCoreTests::sealAgain);
        FUNCTIONS.register("door_unsealed_core_form_rules", () -> DoorUnsealedCoreTests::formRules);
        FUNCTIONS.register("door_unsealed_core_exempt_at_once", () -> DoorUnsealedCoreTests::exemptAtOnce);
        // 2 key stats + Door Thrust
        FUNCTIONS.register("door_unsealed_key_stats_only_in_key_form", () -> DoorKeyTests::statsOnlyInKeyForm);
        FUNCTIONS.register("door_unsealed_key_swap_pauses", () -> DoorKeyTests::swapPauses);
        FUNCTIONS.register("door_unsealed_key_armor_math", () -> DoorKeyTests::armorMath);
        FUNCTIONS.register("door_unsealed_key_armor_pierce", () -> DoorKeyTests::armorPierceInGame);
        FUNCTIONS.register("door_unsealed_key_only_swings", () -> DoorKeyTests::onlySwings);
        FUNCTIONS.register("door_unsealed_key_crit_rules", () -> DoorKeyTests::critRules);
        FUNCTIONS.register("door_unsealed_thrust_every_third", () -> DoorKeyTests::thrustEveryThird);
        FUNCTIONS.register("door_unsealed_thrust_misses", () -> DoorKeyTests::thrustMisses);
        // 3 Ambush Door, Sharpened Memory, Swap Places
        // 4 Revolving Door (its tests live in DoorRevolvingTests)
        FUNCTIONS.register("door_unsealed_revolving_targets", () -> DoorRevolvingTests::targets);
        FUNCTIONS.register("door_unsealed_revolving_strikes", () -> DoorRevolvingTests::strikes);
        FUNCTIONS.register("door_unsealed_revolving_timing", () -> DoorRevolvingTests::timing);
        FUNCTIONS.register("door_unsealed_revolving_damage", () -> DoorRevolvingTests::damage);
        FUNCTIONS.register("door_unsealed_revolving_refuses", () -> DoorRevolvingTests::refuses);
        FUNCTIONS.register("door_unsealed_revolving_rest", () -> DoorRevolvingTests::rest);
        FUNCTIONS.register("door_unsealed_revolving_casts", () -> DoorRevolvingTests::casts);
        // 5 pants stats, Slipped Through, Steady Spirit
        FUNCTIONS.register("door_unsealed_pants_stats", () -> DoorPantsTests::stats);
        FUNCTIONS.register("door_unsealed_pants_no_free_heal", () -> DoorPantsTests::noFreeHeal);
        FUNCTIONS.register("door_unsealed_pants_relog", () -> DoorPantsTests::relog);
        FUNCTIONS.register("door_unsealed_slipped_melee_only", () -> DoorPantsTests::slippedMeleeOnly);
        FUNCTIONS.register("door_unsealed_slipped_misses", () -> DoorPantsTests::slippedMisses);
        FUNCTIONS.register("door_unsealed_slipped_rate", () -> DoorPantsTests::slippedRate);
        FUNCTIONS.register("door_unsealed_steady_heal_and_burst", () -> DoorPantsTests::steadyHealAndBurst);
        FUNCTIONS.register("door_unsealed_steady_rules", () -> DoorPantsTests::steadyRules);
        // 6 Returned to Sender, Last Exit
        FUNCTIONS.register("door_unsealed_return_arrow", () -> DoorReturnAndExitTests::returnArrow);
        FUNCTIONS.register("door_unsealed_return_kinds", () -> DoorReturnAndExitTests::returnKinds);
        FUNCTIONS.register("door_unsealed_return_never_twice", () -> DoorReturnAndExitTests::returnNeverTwice);
        FUNCTIONS.register("door_unsealed_return_friends_and_cap", () -> DoorReturnAndExitTests::returnFriendsAndCap);
        FUNCTIONS.register("door_unsealed_return_no_sender", () -> DoorReturnAndExitTests::returnNoSender);
        FUNCTIONS.register("door_unsealed_last_exit_saves", () -> DoorReturnAndExitTests::lastExitSaves);
        FUNCTIONS.register("door_unsealed_last_exit_refuses", () -> DoorReturnAndExitTests::lastExitRefuses);
        FUNCTIONS.register("door_unsealed_last_exit_avoids_lava", () -> DoorReturnAndExitTests::lastExitAvoidsLava);
        FUNCTIONS.register("door_unsealed_last_exit_void", () -> DoorReturnAndExitTests::lastExitVoid);
        // 7 Threshold Wall
        FUNCTIONS.register("door_unsealed_fracture_shapes", () -> DoorFractureTests::shapes);
        FUNCTIONS.register("door_unsealed_fracture_blocks_hits", () -> DoorFractureTests::blocksHits);
        FUNCTIONS.register("door_unsealed_fracture_stops_projectiles", () -> DoorFractureTests::stopsProjectiles);
        FUNCTIONS.register("door_unsealed_fracture_holds_bodies", () -> DoorFractureTests::holdsBodies);
        FUNCTIONS.register("door_unsealed_fracture_shatters", () -> DoorFractureTests::shatters);
        FUNCTIONS.register("door_unsealed_fracture_cast_seal_rest", () -> DoorFractureTests::castSealRest);
        FUNCTIONS.register("door_unsealed_fracture_refuses_and_leash", () -> DoorFractureTests::refusesAndLeash);
        // 8 sealing mobs
        FUNCTIONS.register("door_unsealed_seal_and_release", () -> DoorSealTests::sealAndRelease);
        FUNCTIONS.register("door_unsealed_seal_key_bites", () -> DoorSealTests::keyBites);
        FUNCTIONS.register("door_unsealed_seal_key_kills", () -> DoorSealTests::keyKills);
        FUNCTIONS.register("door_unsealed_seal_pants_resistance", () -> DoorSealTests::pantsResistance);
        FUNCTIONS.register("door_unsealed_seal_bosses", () -> DoorSealTests::bosses);
        FUNCTIONS.register("door_unsealed_seal_time_runs_out", () -> DoorSealTests::timeRunsOut);
        FUNCTIONS.register("door_unsealed_seal_let_go", () -> DoorSealTests::letGo);
        FUNCTIONS.register("door_unsealed_seal_refuses", () -> DoorSealTests::refuses);
        // 9 random debuffs, Lost Footing
        FUNCTIONS.register("door_unsealed_debuff_pool", () -> DoorDebuffsTests::pool);
        FUNCTIONS.register("door_unsealed_debuff_effects", () -> DoorDebuffsTests::effects);
        FUNCTIONS.register("door_unsealed_debuff_rules", () -> DoorDebuffsTests::rules);
        FUNCTIONS.register("door_unsealed_debuff_hits", () -> DoorDebuffsTests::hits);
        FUNCTIONS.register("door_unsealed_lost_footing_safe", () -> DoorDebuffsTests::lostFootingSafe);
        FUNCTIONS.register("door_unsealed_lost_footing_nowhere", () -> DoorDebuffsTests::lostFootingNowhere);
        FUNCTIONS.register("door_unsealed_lost_footing_later", () -> DoorDebuffsTests::lostFootingLater);
        // 10 downside scaling
        FUNCTIONS.register("door_unsealed_downside_scale", () -> DoorUnsealedDownsideTests::scale);
        FUNCTIONS.register("door_unsealed_downside_watch_faster", () -> DoorUnsealedDownsideTests::watchFaster);
        FUNCTIONS.register("door_unsealed_downside_lost_more", () -> DoorUnsealedDownsideTests::lostMore);
        FUNCTIONS.register("door_unsealed_downside_wild_sooner", () -> DoorUnsealedDownsideTests::wildSooner);
        FUNCTIONS.register("door_unsealed_downside_still_sooner", () -> DoorUnsealedDownsideTests::stillSooner);
        FUNCTIONS.register("door_unsealed_downside_still_no_jump", () -> DoorUnsealedDownsideTests::stillNoJump);
    }

    private DoorUnsealedGameTests() {}

    /** A real survival player on the test's level, standing still in the air (DoorGameTests.player). */
    public static ServerPlayer player(GameTestHelper h) {
        return DoorGameTests.player(h);
    }

    /** A fresh key, sealed. */
    public static ItemStack key() {
        return DoorGameTests.key();
    }

    // ---------- 1 core

    /** A new key is sealed, nothing is changing, and the downsides keep their sealed strength. */
    private static void startsSealed(GameTestHelper h) {
        ServerPlayer p = player(h);
        h.assertTrue(DoorUnsealed.form(p) == DoorUnsealed.Form.SEALED && !DoorUnsealed.unsealed(p), "No key: sealed");
        p.getInventory().add(key());
        h.assertTrue(DoorUnsealed.form(p) == DoorUnsealed.Form.SEALED, "A new key is sealed");
        h.assertTrue(!DoorUnsealed.swapping(p), "Nothing is changing");
        h.assertTrue(DoorUnsealed.downsideScale(p) == 1f, "Sealed, the downsides are as they were");
        h.succeed();
    }
}
