package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.Difficulty;

/**
 * Real-server checks for the unsealed Door's PANTS form, part 5: its stats (DoorPantsStats), Slipped Through
 * (DoorSlipped) and Steady Spirit (DoorSteadySpirit). Registered in DoorUnsealedGameTests (door_unsealed_pants_*,
 * door_unsealed_slipped_*, door_unsealed_steady_*).
 *
 * Most tests stand the player in the PANTS form with DoorPantsStats.TEST_PANTS, so they don't wait on the leggings;
 * door_unsealed_pants_stats wears a real key in the leggings form through DoorUnsealed.form.
 */
final class DoorPantsTests {
    private DoorPantsTests() {}

    /** A test player who counts as wearing PANTS (or not), with every hook and note cleared when the test ends. */
    private static ServerPlayer player(GameTestHelper h, boolean pants) {
        ServerPlayer p = DoorUnsealedGameTests.player(h);
        if (pants) DoorPantsStats.TEST_PANTS.add(p.getUUID());
        h.addCleanup(ok -> {
            DoorPantsStats.TEST_PANTS.remove(p.getUUID());
            DoorPantsStats.TEST_SWAPPING.remove(p.getUUID());
            DoorSlipped.TEST_ROLL.remove(p.getUUID());
            DoorSteadySpirit.reset(p);
            DoorPantsStats.clear(p);
            p.getPersistentData().remove(DoorPantsStats.RELOG_HEALTH);
        });
        return p;
    }

    private static boolean allOn(ServerPlayer p) {
        return Physique.has(p, Attributes.ARMOR, DoorPantsStats.ARMOR_ID)
                && Physique.has(p, Attributes.ARMOR_TOUGHNESS, DoorPantsStats.TOUGHNESS_ID)
                && Physique.has(p, Attributes.KNOCKBACK_RESISTANCE, DoorPantsStats.KNOCKBACK_ID)
                && Physique.has(p, Attributes.MAX_HEALTH, DoorPantsStats.HEALTH_ID);
    }

    private static boolean noneOn(ServerPlayer p) {
        return !Physique.has(p, Attributes.ARMOR, DoorPantsStats.ARMOR_ID)
                && !Physique.has(p, Attributes.ARMOR_TOUGHNESS, DoorPantsStats.TOUGHNESS_ID)
                && !Physique.has(p, Attributes.KNOCKBACK_RESISTANCE, DoorPantsStats.KNOCKBACK_ID)
                && !Physique.has(p, Attributes.MAX_HEALTH, DoorPantsStats.HEALTH_ID);
    }

    // =========================
    // The stats
    // =========================

    /**
     * A real key in the leggings form, worn: every stat is on, with the contract's numbers. Taken off the legs, the
     * form is gone and the stats come off the same tick (no wait for the once-a-second check), health clamped, alive.
     */
    static void stats(GameTestHelper h) {
        ServerPlayer p = player(h, false);
        double armor = p.getAttributeValue(Attributes.ARMOR), tough = p.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        double knock = p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), top = p.getMaxHealth();

        ItemStack legs = DoorUnsealedGameTests.key();
        CompoundTag tag = new CompoundTag();
        tag.putInt(DoorUnsealed.FORM_TAG, DoorUnsealed.Form.PANTS.ordinal());
        legs.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        p.setItemSlot(EquipmentSlot.LEGS, legs);
        h.assertTrue(DoorUnsealed.form(p) == DoorUnsealed.Form.PANTS, "Worn on the legs in the leggings form: PANTS");
        h.assertTrue(DoorPantsStats.wearing(p), "Counts as wearing PANTS");

        DoorPantsStats.tick(p, 1);                                    // not a recheck tick: the change itself is seen
        h.assertTrue(allOn(p), "All four stats on");
        h.assertTrue(Math.abs(p.getAttributeValue(Attributes.ARMOR) - armor - DoorPantsStats.ARMOR) < 1e-6
                        || p.getAttributeValue(Attributes.ARMOR) >= 30 - 1e-6,              // the game caps armour at 30
                "+16 armour, got " + (p.getAttributeValue(Attributes.ARMOR) - armor));
        h.assertTrue(Math.abs(p.getAttributeValue(Attributes.ARMOR_TOUGHNESS) - tough - DoorPantsStats.TOUGHNESS) < 1e-6,
                "+10 toughness");
        h.assertTrue(Math.abs(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) - Math.min(1.0, knock + 0.8)) < 1e-6,
                "80% knockback resistance");
        h.assertTrue(Math.abs(p.getMaxHealth() - top - 16) < 1e-4, "+8 hearts, got top " + p.getMaxHealth());

        p.setHealth(p.getMaxHealth() - 2);                           // 34 of 36
        p.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
        p.getInventory().add(legs);
        h.assertTrue(DoorUnsealed.form(p) != DoorUnsealed.Form.PANTS, "Taken off: no longer PANTS");
        DoorPantsStats.tick(p, 2);
        h.assertTrue(noneOn(p), "Every stat off the same tick");
        h.assertTrue(Math.abs(p.getMaxHealth() - top) < 1e-4, "Top back to " + top);
        h.assertTrue(p.isAlive() && p.getHealth() == p.getMaxHealth(), "Health clamped to the new top, alive: " + p.getHealth());
        h.succeed();
    }

    /** The extra hearts start empty: putting the form on never heals, so swapping back and forth gains nothing. */
    static void noFreeHeal(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        p.setHealth(10);
        DoorPantsStats.tick(p, 1);
        h.assertTrue(allOn(p) && p.getHealth() == 10, "On: health still 10, got " + p.getHealth());
        DoorPantsStats.TEST_PANTS.remove(p.getUUID());
        DoorPantsStats.tick(p, 2);
        h.assertTrue(noneOn(p) && p.getHealth() == 10, "Off: health 10 (below the top, not touched)");
        DoorPantsStats.TEST_PANTS.add(p.getUUID());
        DoorPantsStats.tick(p, 3);
        h.assertTrue(allOn(p) && p.getHealth() == 10, "On again: still 10");

        // low health never kills when the hearts come off
        p.setHealth(0.5f);
        DoorPantsStats.TEST_PANTS.remove(p.getUUID());
        DoorPantsStats.tick(p, 4);
        h.assertTrue(p.isAlive() && p.getHealth() == 0.5f, "Half a heart stays half a heart");
        h.succeed();
    }

    /** Health above 20 survives a relog (given back once, the first tick after login), and the note is never reused. */
    static void relog(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        DoorPantsStats.tick(p, 1);
        p.setHealth(30);
        DoorPantsStats.rememberHealth(p);                            // logout
        h.assertTrue(p.getPersistentData().contains(DoorPantsStats.RELOG_HEALTH), "30 of 36 written down at logout");
        DoorPantsStats.clear(p);                                     // the transient hearts don't come back with them
        h.assertTrue(p.getHealth() == 20, "Without the hearts the game clamps to 20");

        DoorPantsStats.markLoggedIn(p);
        DoorPantsStats.tick(p, 2);
        h.assertTrue(allOn(p) && p.getHealth() == 30, "First tick after login: hearts back and 30 given back, got " + p.getHealth());
        h.assertTrue(!p.getPersistentData().contains(DoorPantsStats.RELOG_HEALTH), "The note is gone");
        p.setHealth(20);
        DoorPantsStats.tick(p, 3);
        h.assertTrue(p.getHealth() == 20, "Never given back twice");

        // logged back in not wearing PANTS: the note is dropped and heals nobody later
        DoorPantsStats.tick(p, 4);
        p.setHealth(30);
        DoorPantsStats.rememberHealth(p);
        DoorPantsStats.clear(p);
        DoorPantsStats.TEST_PANTS.remove(p.getUUID());
        DoorPantsStats.markLoggedIn(p);
        DoorPantsStats.tick(p, 5);
        h.assertTrue(!p.getPersistentData().contains(DoorPantsStats.RELOG_HEALTH) && p.getHealth() == 20,
                "Not wearing PANTS at login: note dropped, nothing healed");
        DoorPantsStats.TEST_PANTS.add(p.getUUID());
        DoorPantsStats.tick(p, 6);
        h.assertTrue(p.getHealth() == 20, "Putting PANTS on later gives nothing back");
        h.succeed();
    }

    // =========================
    // Slipped Through
    // =========================

    /** Only swings count: a mob's or a player's blow; never a fall, magic, the void or someone hitting themselves. */
    static void slippedMeleeOnly(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        ServerLevel sl = h.getLevel();
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(1.5, 1, 2.5));
        ServerPlayer other = DoorUnsealedGameTests.player(h);
        h.assertTrue(DoorSlipped.isMelee(sl.damageSources().mobAttack(husk), p), "A mob's blow is melee");
        h.assertTrue(DoorSlipped.isMelee(sl.damageSources().playerAttack(other), p), "A player's blow is melee");
        h.assertTrue(!DoorSlipped.isMelee(sl.damageSources().fall(), p), "A fall is not");
        h.assertTrue(!DoorSlipped.isMelee(sl.damageSources().magic(), p), "Magic is not");
        h.assertTrue(!DoorSlipped.isMelee(sl.damageSources().fellOutOfWorld(), p), "The void is not");
        h.assertTrue(!DoorSlipped.isMelee(sl.damageSources().playerAttack(p), p), "Hitting yourself is not");
        h.assertTrue(!DoorSlipped.isMelee(sl.damageSources().thorns(husk), p), "Thorns are not");

        DamageSource blow = sl.damageSources().mobAttack(husk);
        p.invulnerableTime = 0;
        h.assertTrue(DoorSlipped.canSlip(p, blow), "Wearing PANTS, a blow can slip");
        DoorPantsStats.TEST_SWAPPING.add(p.getUUID());
        h.assertTrue(!DoorSlipped.canSlip(p, blow), "Not while the form swaps");
        DoorPantsStats.TEST_SWAPPING.remove(p.getUUID());
        p.invulnerableTime = 20;
        h.assertTrue(!DoorSlipped.canSlip(p, blow), "Not rolled in hurt time");
        p.invulnerableTime = 0;
        DoorPantsStats.TEST_PANTS.remove(p.getUUID());
        h.assertTrue(!DoorSlipped.canSlip(p, blow), "Not without the PANTS form");
        h.succeed();
    }

    /** A blow that slips does nothing at all; one that doesn't lands as usual. */
    static void slippedMisses(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        ServerLevel sl = h.getLevel();
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(1.5, 1, 2.5));
        DamageSource blow = sl.damageSources().mobAttack(husk);
        float before = p.getHealth();

        // the roll the listener makes: a slip cancels the blow, no slip lets it through
        DoorSlipped.TEST_ROLL.put(p.getUUID(), true);
        p.invulnerableTime = 0;
        h.assertTrue(DoorSlipped.trySlip(p, blow), "A slip cancels the blow");
        DoorSlipped.TEST_ROLL.put(p.getUUID(), false);
        h.assertTrue(!DoorSlipped.trySlip(p, blow), "No slip: the blow goes on");
        DoorSlipped.TEST_ROLL.put(p.getUUID(), true);
        h.assertTrue(!DoorSlipped.trySlip(p, sl.damageSources().magic()),
                "Magic never slips, even on a roll that would");

        // the whole way through the game's damage (a mob's blow does nothing on Peaceful, so only checked off it)
        if (sl.getDifficulty() != Difficulty.PEACEFUL) {
            p.invulnerableTime = 0;
            boolean hurt = p.hurtServer(sl, blow, 4f);
            h.assertTrue(!hurt && p.getHealth() == before, "Slipped through: no damage, got " + p.getHealth());
            DoorSlipped.TEST_ROLL.put(p.getUUID(), false);
            p.invulnerableTime = 0;
            p.hurtServer(sl, blow, 4f);
            h.assertTrue(p.getHealth() < before, "Not slipped: the blow lands");
        }
        h.succeed();
    }

    /** Left to chance, about a quarter of blows slip. */
    static void slippedRate(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        int slips = 0, rolls = 4000;
        for (int i = 0; i < rolls; i++) if (DoorSlipped.roll(p)) slips++;
        double share = slips / (double) rolls;
        h.assertTrue(share > 0.21 && share < 0.29, "About 25% slip, got " + share);
        h.succeed();
    }

    // =========================
    // Steady Spirit
    // =========================

    /** In the Spirit World: half a heart every 2 s. Out after a while: Resistance II for 5 s; again too soon: none. */
    static void steadyHealAndBurst(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        DoorPantsStats.tick(p, 1);
        p.setHealth(10);
        long t0 = 1000;
        int heals = 0;
        h.assertTrue(DoorSteadySpirit.step(p, true, t0) == DoorSteadySpirit.Outcome.INSIDE, "In");
        for (long t = t0 + 1; t <= t0 + 200; t++) if (DoorSteadySpirit.step(p, true, t) == DoorSteadySpirit.Outcome.HEALED) heals++;
        h.assertTrue(heals == 200 / DoorSteadySpirit.HEAL_EVERY, "One heal every " + DoorSteadySpirit.HEAL_EVERY + " ticks, got " + heals);
        h.assertTrue(Math.abs(p.getHealth() - (10 + heals * DoorSteadySpirit.HEAL_AMOUNT)) < 1e-4, "Healed slowly: " + p.getHealth());

        h.assertTrue(DoorSteadySpirit.step(p, false, t0 + 201) == DoorSteadySpirit.Outcome.BURST, "Out: a burst");
        MobEffectInstance resist = p.getEffect(MobEffects.RESISTANCE);
        h.assertTrue(resist != null && resist.getAmplifier() == DoorSteadySpirit.BURST_AMPLIFIER
                && resist.getDuration() <= DoorSteadySpirit.BURST_TICKS, "Resistance II, short");
        h.assertTrue(DoorSteadySpirit.step(p, false, t0 + 202) == DoorSteadySpirit.Outcome.NOTHING, "Only once per way out");

        p.removeEffect(MobEffects.RESISTANCE);
        for (long t = t0 + 210; t <= t0 + 260; t++) DoorSteadySpirit.step(p, true, t);
        h.assertTrue(DoorSteadySpirit.step(p, false, t0 + 261) == DoorSteadySpirit.Outcome.LEFT_NO_BURST, "Too soon again: none");
        h.assertTrue(!p.hasEffect(MobEffects.RESISTANCE), "No Resistance the second time");

        for (long t = t0 + 700; t <= t0 + 730; t++) DoorSteadySpirit.step(p, true, t);
        h.assertTrue(DoorSteadySpirit.step(p, false, t0 + 731) == DoorSteadySpirit.Outcome.BURST, "After the cooldown: again");
        h.succeed();
    }

    /** No heal at full health, while swapping or out of PANTS; no burst for a blink in and out, or out of PANTS. */
    static void steadyRules(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        DoorPantsStats.tick(p, 1);
        p.setHealth(p.getMaxHealth());
        long t = 5000;
        for (long i = 0; i <= DoorSteadySpirit.HEAL_EVERY; i++)
            h.assertTrue(DoorSteadySpirit.step(p, true, t + i) != DoorSteadySpirit.Outcome.HEALED, "Full: no heal");
        h.assertTrue(DoorSteadySpirit.step(p, false, t + 50) == DoorSteadySpirit.Outcome.BURST, "Stayed over a second: a burst");

        DoorSteadySpirit.reset(p);
        p.removeEffect(MobEffects.RESISTANCE);
        t = 9000;
        DoorSteadySpirit.step(p, true, t);
        h.assertTrue(DoorSteadySpirit.step(p, false, t + DoorSteadySpirit.MIN_INSIDE - 1) == DoorSteadySpirit.Outcome.LEFT_NO_BURST,
                "A blink in and out: no burst");

        DoorSteadySpirit.reset(p);
        p.setHealth(10);
        DoorPantsStats.TEST_SWAPPING.add(p.getUUID());
        t = 12000;
        for (long i = 0; i <= DoorSteadySpirit.HEAL_EVERY; i++)
            h.assertTrue(DoorSteadySpirit.step(p, true, t + i) != DoorSteadySpirit.Outcome.HEALED, "Swapping: no heal");
        h.assertTrue(DoorSteadySpirit.step(p, false, t + 60) == DoorSteadySpirit.Outcome.LEFT_NO_BURST, "Swapping: no burst");
        DoorPantsStats.TEST_SWAPPING.remove(p.getUUID());

        DoorSteadySpirit.reset(p);
        DoorPantsStats.TEST_PANTS.remove(p.getUUID());
        t = 15000;
        for (long i = 0; i <= DoorSteadySpirit.HEAL_EVERY; i++)
            h.assertTrue(DoorSteadySpirit.step(p, true, t + i) != DoorSteadySpirit.Outcome.HEALED, "Not PANTS: no heal");
        h.assertTrue(DoorSteadySpirit.step(p, false, t + 60) == DoorSteadySpirit.Outcome.LEFT_NO_BURST, "Not PANTS: no burst");
        h.assertTrue(p.getHealth() == 10 && !p.hasEffect(MobEffects.RESISTANCE), "Nothing given");
        h.succeed();
    }
}
