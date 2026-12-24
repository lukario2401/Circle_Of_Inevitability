package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.StructureFinder;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Disarm;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/** Keys 1 to 3 of the Tail Devourer Pathway, its hungry mobs and combat/StructureFinder. */
public final class TailDevourerTeethGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("tail_devourer_tramp_tricks", () -> TailDevourerTeethGameTests::tricks);
        FUNCTIONS.register("tail_devourer_tramp_adapt", () -> TailDevourerTeethGameTests::adapt);
        FUNCTIONS.register("tail_devourer_tramp_scraps", () -> TailDevourerTeethGameTests::scraps);
        FUNCTIONS.register("tail_devourer_glutton_bite", () -> TailDevourerTeethGameTests::bite);
        FUNCTIONS.register("tail_devourer_glutton_crunch", () -> TailDevourerTeethGameTests::crunch);
        FUNCTIONS.register("tail_devourer_glutton_plate", () -> TailDevourerTeethGameTests::plate);
        FUNCTIONS.register("tail_devourer_glutton_belch", () -> TailDevourerTeethGameTests::bingeAndBelch);
        FUNCTIONS.register("tail_devourer_gourmet_season", () -> TailDevourerTeethGameTests::season);
        FUNCTIONS.register("tail_devourer_gourmet_pairing", () -> TailDevourerTeethGameTests::pairing);
        FUNCTIONS.register("tail_devourer_gourmet_back", () -> TailDevourerTeethGameTests::sendItBack);
        FUNCTIONS.register("tail_devourer_gourmet_memory", () -> TailDevourerTeethGameTests::memory);
        FUNCTIONS.register("tail_devourer_mob_lured", () -> TailDevourerTeethGameTests::lured);
    }

    private TailDevourerTeethGameTests() {}

    private static ServerPlayer eater(GameTestHelper h, int sequence) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.getAbilities().instabuild = false;
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 0.5));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, TailDevourer.PATHWAY);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        p.getFoodData().setFoodLevel(10);                       // Hungry: nothing special
        h.addCleanup(ok -> {
            TailDevourer.clearState(p);
            SoulCore.setPathway(p, "none");
            p.discard();
        });
        return p;
    }

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        return mob;
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 0.01;
    }

    /** How much one plain blow takes. */
    private static float blow(ServerPlayer p, LivingEntity victim, float amount) {
        float before = victim.getHealth();
        victim.invulnerableTime = 0;
        victim.hurtServer(p.level(), victim.damageSources().playerAttack(p), amount);
        return before - victim.getHealth();
    }

    /** Knee, sand, headbutt, and over again; and a hungry look makes everything after it hurt more. */
    private static void tricks(GameTestHelper h) {
        ServerPlayer p = eater(h, 9);
        ServerLevel sl = h.getLevel();
        LivingEntity husk = mob(h, EntityTypes.HUSK, 1.5, 2.5), other = mob(h, EntityTypes.HUSK, 0.5, 2.5);
        h.assertTrue(TailDevourerTramp.dirtyBlow(p, husk, sl) == 0 && husk.hasEffect(MobEffects.SLOWNESS), "First the knee");
        h.assertTrue(TailDevourerTramp.dirtyBlow(p, husk, sl) == 1 && Blind.isBlind(husk), "Then sand");
        h.assertTrue(TailDevourerTramp.dirtyBlow(p, husk, sl) == 2 && Root.has(husk, RootRestriction.MOVE), "Then the head");
        husk.setHealth(20);
        h.assertTrue(TailDevourerTramp.dirtyBlow(p, husk, sl) == 0, "And over again");
        float plain = blow(p, other, 5);
        TailDevourerTramp.hungryLook(p, other, sl);
        h.assertTrue(near(blow(p, other, 5), plain * 1.15), "15% more after the look");
        h.succeed();
    }

    /** One place at Sequence 9, two from 5, all from 3; the body carries what it knows. */
    private static void adapt(GameTestHelper h) {
        ServerPlayer p = eater(h, 9);
        double safe = p.getAttributeValue(Attributes.SAFE_FALL_DISTANCE);
        TailDevourerTramp.learn(p, TailDevourerTramp.Place.HEIGHTS);
        h.assertTrue(near(p.getAttributeValue(Attributes.SAFE_FALL_DISTANCE), safe + 4), "Falls hurt 4 blocks later");
        TailDevourerTramp.learn(p, TailDevourerTramp.Place.COLD);
        h.assertTrue(TailDevourerTramp.usedTo(p).equals(List.of(TailDevourerTramp.Place.COLD)) && near(p.getAttributeValue(Attributes.SAFE_FALL_DISTANCE), safe), "Only the newest");
        SoulCore.setSequence(p, 5);
        TailDevourerTramp.learn(p, TailDevourerTramp.Place.WATER);
        TailDevourerTramp.learn(p, TailDevourerTramp.Place.HEAT);
        h.assertTrue(TailDevourerTramp.usedTo(p).equals(List.of(TailDevourerTramp.Place.WATER, TailDevourerTramp.Place.HEAT)), "Two from Sequence 5");
        SoulCore.setSequence(p, 3);
        for (TailDevourerTramp.Place place : TailDevourerTramp.Place.values()) TailDevourerTramp.learn(p, place);
        h.assertTrue(TailDevourerTramp.usedTo(p).size() == 5 && p.hasEffect(MobEffects.NIGHT_VISION), "All from Sequence 3");
        h.succeed();
    }

    /** Each spot once a day, and an arm is worth 6 food and 2 hearts. */
    private static void scraps(GameTestHelper h) {
        ServerPlayer p = eater(h, 9);
        ServerLevel sl = h.getLevel();
        BlockPos spot = p.blockPosition();
        h.assertTrue(TailDevourerTramp.search(p, sl, spot), "Something lies here");
        h.assertFalse(TailDevourerTramp.search(p, sl, spot), "But only once a day");
        h.assertTrue(TailDevourerTramp.search(p, sl, spot.offset(4, 0, 0)), "Elsewhere there is more");
        p.setHealth(10);
        h.assertTrue(TailDevourerTramp.gnaw(p, sl) == AbilityWheel.Result.DONE && near(p.getHealth(), 6) && p.getFoodData().getFoodLevel() == 16, "Gnawed");
        p.setHealth(4);
        h.assertTrue(TailDevourerTramp.gnaw(p, sl) == AbilityWheel.Result.REFUSED && near(p.getHealth(), 4), "Never to death");
        h.succeed();
    }

    /** Half of what a bite takes comes back, with 3 food. Teeth that find nothing bring nothing. */
    private static void bite(GameTestHelper h) {
        ServerPlayer p = eater(h, 8);
        LivingEntity husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        p.setHealth(5);
        AbilityWheel wheel = TailDevourer.GLUTTON_KEY;
        Spells.faceNow(p, husk.getEyePosition());
        h.assertTrue(wheel.cast(p, wheel.entry("bite"), true) == AbilityWheel.Result.DONE, "It bites what it looks at");
        float taken = 20 - husk.getHealth();
        h.assertTrue(taken > 4 && near(p.getHealth(), 5 + taken / 2), "Half of it back: " + taken + ", " + p.getHealth());
        h.assertTrue(p.getFoodData().getFoodLevel() == 13, "3 food: " + p.getFoodData().getFoodLevel());
        husk.setInvulnerable(true);
        h.assertFalse(TailDevourerGlutton.bite(p, husk, h.getLevel()), "Nothing to bite on");
        h.assertTrue(p.getFoodData().getFoodLevel() == 13, "And nothing to eat");
        h.succeed();
    }

    /** It lets go, its armour is worth a third less and comes back. */
    private static void crunch(GameTestHelper h) {
        ServerPlayer p = eater(h, 8);
        LivingEntity husk = mob(h, EntityTypes.HUSK, 1.5, 2.5), bare = mob(h, EntityTypes.CHICKEN, 0.5, 2.5);
        husk.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        husk.getAttribute(Attributes.ARMOR).setBaseValue(12);
        h.assertTrue(TailDevourerGlutton.crunch(p, husk, h.getLevel()), "Crunched");
        h.assertTrue(husk.getMainHandItem().isEmpty() && Disarm.isDisarmed(husk), "It lets go");
        h.assertTrue(near(husk.getAttributeValue(Attributes.ARMOR), 8), "A third less: " + husk.getAttributeValue(Attributes.ARMOR));
        h.assertFalse(TailDevourerGlutton.crunch(p, bare, h.getLevel()), "A chicken has nothing to crunch");
        h.runAfterDelay(TailDevourerGlutton.CRUNCH_TICKS + 5, () -> {
            h.assertTrue(near(husk.getAttributeValue(Attributes.ARMOR), 12), "It comes back");
            h.succeed();
        });
    }

    /** Under a quarter, and not before; then the bar is full. */
    private static void plate(GameTestHelper h) {
        ServerPlayer p = eater(h, 8);
        LivingEntity husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        AbilityWheel wheel = TailDevourer.GLUTTON_KEY;
        Spells.faceNow(p, husk.getEyePosition());
        husk.setHealth(6);
        h.assertTrue(wheel.cast(p, wheel.entry("finish_the_plate"), true) == AbilityWheel.Result.REFUSED && husk.isAlive(), "Not done yet");
        husk.setHealth(4);
        h.assertTrue(wheel.cast(p, wheel.entry("finish_the_plate"), true) == AbilityWheel.Result.DONE && !husk.isAlive(), "Eaten");
        h.assertTrue(p.getFoodData().getFoodLevel() == 20, "Full");
        h.assertTrue(TailDevourerGlutton.shareOf(p) == 0.15f, "Players are done later");
        h.succeed();
    }

    /** What does not fit becomes hearts, 6 at most; what was foul comes back up. */
    private static void bingeAndBelch(GameTestHelper h) {
        ServerPlayer p = eater(h, 8);
        LivingEntity husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        p.getFoodData().setFoodLevel(18);
        p.getInventory().setItem(10, new ItemStack(Items.COOKED_BEEF, 2));
        p.getInventory().setItem(11, new ItemStack(Items.SPIDER_EYE, 1));
        TailDevourerGlutton.stuffDown(p, h.getLevel());
        h.assertTrue(p.getFoodData().getFoodLevel() == 20 && near(p.getAbsorptionAmount(), 6), "2 fit, 6 become hearts: " + p.getAbsorptionAmount());
        TailDevourerGlutton.stuffDown(p, h.getLevel());
        TailDevourerGlutton.stuffDown(p, h.getLevel());
        h.assertTrue(near(p.getAbsorptionAmount(), 12) && p.getInventory().getItem(11).isEmpty(), "Never more than 6 hearts");
        Spells.faceNow(p, husk.getEyePosition());
        husk.setHealth(20);
        h.assertTrue(TailDevourerGlutton.belchOut(p, h.getLevel()) == 1, "It is in front");
        float foul = 20 - husk.getHealth();
        husk.setHealth(20);
        h.assertTrue(TailDevourerGlutton.belchOut(p, h.getLevel()) == 1 && 20 - husk.getHealth() < foul - 1, "The second one has nothing foul in it");
        h.succeed();
    }

    /** The right spice for each, and what it does. */
    private static void season(GameTestHelper h) {
        ServerPlayer p = eater(h, 7);
        ServerLevel sl = h.getLevel();
        LivingEntity husk = mob(h, EntityTypes.HUSK, 1.5, 2.5), blaze = mob(h, EntityTypes.BLAZE, 0.5, 2.5), pig = mob(h, EntityTypes.PIG, 2.5, 2.5);
        h.assertTrue(TailDevourerGourmet.season(p, husk, sl).equals(TailDevourerGourmet.SALT) && NoHeal.isApplied(husk), "Salt on the undead");
        double speed = blaze.getAttributeValue(Attributes.MOVEMENT_SPEED);
        h.assertTrue(TailDevourerGourmet.season(p, blaze, sl).equals(TailDevourerGourmet.ICE) && near(blaze.getAttributeValue(Attributes.MOVEMENT_SPEED), speed * 0.8), "Ice on what burns");
        h.assertTrue(TailDevourerGourmet.spiceFor(pig).equals(TailDevourerGourmet.PEPPER), "Pepper on beasts");
        h.assertTrue(TailDevourerGourmet.isSeasoned(husk) && !TailDevourerGourmet.isSeasoned(pig), "Only the seasoned are");
        float before = pig.getHealth();
        pig.hurtServer(sl, new DamageSource(sl.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.FIREBALL), blaze), 3);
        h.assertTrue(near(pig.getHealth(), before), "Its fire does nothing");
        pig.setTicksFrozen(100);
        h.assertTrue(TailDevourerGourmet.season(p, pig, sl).equals(TailDevourerGourmet.CHILI), "Chili on the cold");
        h.runAfterDelay(45, () -> {
            h.assertTrue(near(pig.getHealth(), before - 4), "2 a second: " + pig.getHealth());
            h.succeed();
        });
    }

    /** Two harmful things react and are used up; one alone does not; a friend's good effects rise. */
    private static void pairing(GameTestHelper h) {
        ServerPlayer p = eater(h, 7);
        ServerLevel sl = h.getLevel();
        LivingEntity husk = mob(h, EntityTypes.HUSK, 1.5, 2.5), pig = mob(h, EntityTypes.PIG, 0.5, 1.5);
        husk.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 200));
        h.assertFalse(Pairings.pair(p, husk, sl), "One is not a pair");
        husk.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200));
        h.assertTrue(Pairings.pair(p, husk, sl) && Slumber.isAsleep(husk), "Slowed and weakened: asleep");
        h.assertFalse(husk.hasEffect(MobEffects.SLOWNESS) || husk.hasEffect(MobEffects.WEAKNESS), "Both are used up");
        husk.igniteForSeconds(10);
        husk.setTicksFrozen(100);
        h.assertTrue(Pairings.pair(p, husk, sl) && husk.getHealth() < 10 && !husk.isOnFire(), "Fire and cold: steam, " + husk.getHealth());
        pig.addEffect(new MobEffectInstance(MobEffects.SPEED, 600));
        h.assertFalse(Pairings.friend(p, pig, sl), "One good thing is not enough");
        pig.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 600));
        h.assertTrue(Pairings.friend(p, pig, sl) && pig.getEffect(MobEffects.SPEED).getAmplifier() == 1 && pig.getEffect(MobEffects.STRENGTH).getAmplifier() == 1, "Both rise");
        h.succeed();
    }

    private static void sendItBack(GameTestHelper h) {
        ServerPlayer p = eater(h, 7);
        ServerLevel sl = h.getLevel();
        LivingEntity pig = mob(h, EntityTypes.PIG, 1.5, 2.5);
        h.assertTrue(TailDevourerGourmet.sendBack(p, pig, sl) == 0, "Nothing to complain about");
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 1));
        p.addEffect(new MobEffectInstance(MobEffects.SPEED, 200));
        p.igniteForSeconds(5);
        h.assertTrue(TailDevourerGourmet.sendBack(p, pig, sl) == 2, "Poison and fire");
        h.assertTrue(!p.hasEffect(MobEffects.POISON) && !p.isOnFire() && p.hasEffect(MobEffects.SPEED), "Off the Gourmet, who keeps what is good");
        h.assertTrue(pig.isOnFire() && pig.hasEffect(MobEffects.POISON) && pig.getEffect(MobEffects.POISON).getAmplifier() == 1, "On the other");
        h.succeed();
    }

    /** A Beyonder is remembered whole, and a search for a structure answers without holding anyone up. */
    private static void memory(GameTestHelper h) {
        ServerPlayer p = eater(h, 7);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        h.assertTrue(Memories.of(p) == null, "Nothing on the tongue yet");
        BeyonderMobs.make(husk, "Sun", 8);
        TailDevourerGlutton.bitten(p, husk, sl);
        Memories.Memory memory = Memories.of(p);
        h.assertTrue(memory != null && memory.lines().getFirst().getString().contains("Sun"), "It remembers its Pathway");
        h.assertTrue(StructureFinder.direction(Vec3.ZERO, new Vec3(100, 0, -100)).equals("north-east") && StructureFinder.direction(Vec3.ZERO, new Vec3(0, 0, 9)).equals("south"), "The compass");
        AtomicBoolean answered = new AtomicBoolean();
        StructureFinder.nearest(sl, p.position(), List.of("#village", "stronghold"), found -> answered.set(sl.getServer().isSameThread()));
        h.succeedWhen(() -> h.assertTrue(answered.get(), "The answer comes on the server thread"));
    }

    /** Food on the ground is worth more than you are: it takes 2 seconds to eat, and does nothing else meanwhile. */
    private static void lured(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        BeyonderMobs.make(husk, TailDevourer.PATHWAY, 8);
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 1.5));
        ItemEntity steak = new ItemEntity(sl, at.x, at.y, at.z, new ItemStack(Items.COOKED_BEEF));
        steak.setDeltaMovement(Vec3.ZERO);
        steak.setNoGravity(true);
        sl.addFreshEntity(steak);
        h.runAfterDelay(15, () -> h.assertTrue(TailDevourerMobs.isLured(husk) && Root.has(husk, RootRestriction.ATTACK) && steak.isAlive(), "It is eating"));
        h.runAfterDelay(65, () -> {
            h.assertTrue(!steak.isAlive() && !TailDevourerMobs.isLured(husk) && !Root.has(husk, RootRestriction.ATTACK), "And then it remembers you");
            BeyonderMobs.make(husk, TailDevourer.PATHWAY, 4);
            h.assertFalse(TailDevourerMobs.isHungry(husk), "From Sequence 4 they are no longer fooled");
            h.succeed();
        });
    }
}
