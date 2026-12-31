package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Friends;
import net.lukario.circleofinevitability.combat.Offspring;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Key 6: Pomelo Sago, Resurrection, Divine Conception, First Cry and the nine natures.
 * Run: ./gradlew runGameTestServer -PonlyTests=chaos_primogenitor_*
 */
public final class PrimogenitorMotherGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("chaos_primogenitor_food", () -> PrimogenitorMotherGameTests::food);
        FUNCTIONS.register("chaos_primogenitor_conception", () -> PrimogenitorMotherGameTests::conception);
        FUNCTIONS.register("chaos_primogenitor_starves", () -> PrimogenitorMotherGameTests::starves);
        FUNCTIONS.register("chaos_primogenitor_life_grows", () -> PrimogenitorMotherGameTests::lifeGrows);
        FUNCTIONS.register("chaos_primogenitor_conception_lasts", () -> PrimogenitorMotherGameTests::conceptionLasts);
        FUNCTIONS.register("chaos_primogenitor_natures", () -> PrimogenitorMotherGameTests::natures);
        FUNCTIONS.register("chaos_primogenitor_cries", () -> PrimogenitorMotherGameTests::cries);
        FUNCTIONS.register("chaos_primogenitor_fate_cry", () -> PrimogenitorMotherGameTests::fateCry);
        FUNCTIONS.register("chaos_primogenitor_pomelo", () -> PrimogenitorMotherGameTests::pomelo);
        FUNCTIONS.register("chaos_primogenitor_resurrection", () -> PrimogenitorMotherGameTests::resurrection);
        FUNCTIONS.register("chaos_primogenitor_pet_back", () -> PrimogenitorMotherGameTests::petBack);
        FUNCTIONS.register("chaos_primogenitor_friend_back", () -> PrimogenitorMotherGameTests::friendBack);
    }

    private PrimogenitorMotherGameTests() {}

    // =========================
    // Who is in them
    // =========================

    private static ServerPlayer player(GameTestHelper h, String pathway, int sequence, double x, double z) {
        ServerPlayer p = TestKit.player(h).namePrefix("mother-").at(x, 1, z).spawn();
        p.getAbilities().instabuild = false;
        SoulCore.setPathway(p, pathway);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        p.setHealth(p.getMaxHealth());
        h.addCleanup(ok -> {
            Offspring.leave(p);
            ChaosPrimogenitor.clearState(p);
            SoulCore.setPathway(p, "none");
        });
        return p;
    }

    private static ServerPlayer mother(GameTestHelper h) { return player(h, ChaosPrimogenitor.PATHWAY, ChaosPrimogenitor.MOTHER, 0.5, 0.5); }

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z, float health) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        TestKit.health(mob, health, health);
        mob.setNoGravity(true);
        h.addCleanup(ok -> {
            mob.discard();
            PrimogenitorConception.age(mob, 100000);
        });
        return mob;
    }

    private static void hurt(LivingEntity target, DamageSource source, float amount) {
        target.invulnerableTime = 0;
        target.hurt(source, amount);
    }

    private static boolean has(LivingEntity one, float health) { return TestKit.near(one.getHealth(), health, 0.1); }

    // =========================
    // Divine Conception
    // =========================

    /** Every row of the table: by Pathway first, then by the damage, and what nothing knows is for the Stars. */
    private static void food(GameTestHelper h) {
        ServerPlayer by = player(h, "none", 5, 0.5, 0.5);
        Mob one = mob(h, EntityTypes.COW, 2.5, 2.5, 100);
        Map<String, List<String>> table = Map.of(
                "sun", List.of("Sun"), "storm", List.of("Tyrant"), "night", List.of("Darkness", "Servant Of Concealment", "Moon", "Demoness", "Hanged Man"),
                "grave", List.of("Death", "Second Law", "Chained"), "war", List.of("Red Priest", "Twilight Giant", "Paragon"),
                "stars", List.of("Door", "Planeswalker", "Condenser", "Sublunary Eye", "none", "Mother"), "fate", List.of("Wheel Of Fortune", "Eternal Edict", "Eternal Aeon", "Error"),
                "mind", List.of("Visionary", "Everlasting", "Fool", "Miracle Invoker", "Abyss"));
        table.forEach((nature, pathways) -> pathways.forEach(pathway -> {
            SoulCore.setPathway(by, pathway);
            is(h, one, by.damageSources().indirectMagic(by, by), nature, pathway);
        }));
        SoulCore.setPathway(by, "none");
        var harm = one.damageSources();
        is(h, one, harm.onFire(), "sun", "Fire");
        is(h, one, harm.lightningBolt(), "storm", "Lightning");
        is(h, one, harm.freeze(), "winter", "Frost");
        is(h, one, harm.wither(), "grave", "Wither");
        is(h, one, harm.explosion(by, by), "war", "A blast");
        is(h, one, harm.sonicBoom(by), "mind", "A voice");
        for (DamageSource none : List.of(harm.fall(), harm.drown(), harm.starve(), harm.cactus(), harm.playerAttack(by), harm.fellOutOfWorld()))
            h.assertTrue(PrimogenitorNatures.foodOf(none, one) == null, none.getMsgId() + " is no food");
        h.succeed();
    }

    private static void is(GameTestHelper h, LivingEntity one, DamageSource source, String nature, String what) {
        PrimogenitorNatures.Nature food = PrimogenitorNatures.foodOf(source, one);
        h.assertTrue(food != null && food.id.equals(nature), what + " feeds " + nature + ", but fed " + (food == null ? "nothing" : food.id));
    }

    /** 60% of an ability is eaten, nothing of a fist, and at 80 it is the god of what fed it most. */
    private static void conception(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer by = player(h, "Sun", 5, 0.5, 0.5);
        Mob mother = mob(h, EntityTypes.COW, 2.5, 2.5, 140);
        h.assertTrue(PrimogenitorConception.conceive(mother, sl) && !PrimogenitorConception.conceive(mother, sl), "Once");
        h.assertFalse(PrimogenitorConception.cry(mother, sl), "A light does not cry");
        hurt(mother, by.damageSources().playerAttack(by), 10);
        h.assertTrue(has(mother, 130) && PrimogenitorConception.eaten(mother) == 0, "A fist hurts as always, has " + mother.getHealth());
        hurt(mother, mother.damageSources().lightningBolt(), 20);
        h.assertTrue(has(mother, 122) && TestKit.near(PrimogenitorConception.eaten(mother), 12, 0.1), "Lightning feeds it 12, has " + PrimogenitorConception.eaten(mother));
        Spells.strike(by, mother, 50);
        h.assertTrue(has(mother, 102) && PrimogenitorConception.nature(mother).isEmpty(), "An ability feeds it 30, has " + mother.getHealth());
        Spells.strike(by, mother, 50);
        Spells.strike(by, mother, 50);
        h.assertTrue(PrimogenitorConception.nature(mother).equals("sun"), "Sun fed it most, is '" + PrimogenitorConception.nature(mother) + "'");
        float before = mother.getHealth();
        hurt(mother, mother.damageSources().onFire(), 10);
        h.assertTrue(mother.getHealth() == before, "The Sun does not burn");
        hurt(mother, mother.damageSources().magic(), 10);
        h.assertTrue(has(mother, before - 10), "And eats no more");
        h.assertTrue(PrimogenitorConception.cry(mother, sl) && PrimogenitorConception.nature(mother).isEmpty(), "It cries once");
        h.succeed();
    }

    /** Nothing fed it: it goes out, and half its Life comes back. */
    private static void starves(GameTestHelper h) {
        ServerPlayer p = mother(h);
        ServerLevel sl = h.getLevel();
        h.assertTrue(PrimogenitorConception.firstCry(p, sl) == AbilityWheel.Result.REFUSED, "Nothing to cry");
        h.assertTrue(PrimogenitorConception.divineConception(p, sl) == AbilityWheel.Result.DONE, "It waits");
        int before = PrimogenitorLife.amount(p);
        PrimogenitorConception.age(p, PrimogenitorConception.waits(p));
        h.runAfterDelay(3, () -> {
            h.assertFalse(PrimogenitorConception.isWaiting(p), "It has gone out");
            h.assertTrue(PrimogenitorLife.amount(p) - before == 30, "Half of 60 Life is back, got " + (PrimogenitorLife.amount(p) - before));
            h.succeed();
        });
    }

    /** At Sequence 5 a full pool leaks out of a fight. From Sequence 4 on it never does, and it fills by itself, the faster the higher they are. */
    private static void lifeGrows(GameTestHelper h) {
        ServerPlayer leaks = player(h, ChaosPrimogenitor.PATHWAY, ChaosPrimogenitor.BANSHEE, 0.5, 0.5), full = mother(h);
        ServerPlayer slow = player(h, ChaosPrimogenitor.PATHWAY, ChaosPrimogenitor.MADAME, 1.5, 0.5), fast = player(h, ChaosPrimogenitor.PATHWAY, ChaosPrimogenitor.PRIMOGENITOR, 2.5, 0.5);
        for (ServerPlayer one : List.of(leaks, full)) PrimogenitorLife.give(one, PrimogenitorLife.cap(one));
        for (ServerPlayer one : List.of(slow, fast)) PrimogenitorLife.feed(one, PrimogenitorLife.amount(one));
        for (int sequence = 0; sequence < 7; sequence++)
            h.assertTrue(PrimogenitorLife.growthAt(sequence) >= PrimogenitorLife.growthAt(sequence + 1), "Never slower at a higher Sequence");
        for (int i = 0; i < 10; i++) for (ServerPlayer one : List.of(leaks, full, slow, fast)) PrimogenitorLife.second(one);
        h.assertTrue(PrimogenitorLife.amount(leaks) == 110, "Sequence 5 leaks, got " + PrimogenitorLife.amount(leaks) + " of 120");
        h.assertTrue(PrimogenitorLife.amount(full) == PrimogenitorLife.cap(full), "Sequence 3 stays full");
        h.assertTrue(PrimogenitorLife.amount(slow) == 5 && PrimogenitorLife.amount(fast) == 40, "Ten seconds: 5 at Sequence 4 and 40 at 0, got " + PrimogenitorLife.amount(slow) + " and " + PrimogenitorLife.amount(fast));
        h.succeed();
    }

    /** Longer at every higher Sequence, and it is still there after what a mob's would have lasted. */
    private static void conceptionLasts(GameTestHelper h) {
        ServerPlayer p = mother(h);
        ServerLevel sl = h.getLevel();
        for (int sequence = 0; sequence < 3; sequence++)
            h.assertTrue(PrimogenitorConception.waitsAt(sequence) > PrimogenitorConception.waitsAt(sequence + 1)
                    && PrimogenitorConception.carriedAt(sequence) > PrimogenitorConception.carriedAt(sequence + 1), "Longer at Sequence " + sequence);
        PrimogenitorConception.divineConception(p, sl);
        PrimogenitorConception.age(p, PrimogenitorConception.MOB_WAITS + 20);
        h.runAfterDelay(3, () -> {
            h.assertTrue(PrimogenitorConception.isWaiting(p), "Still waiting after 41 seconds");
            PrimogenitorConception.carry(p, "sun", sl);
            PrimogenitorConception.age(p, PrimogenitorConception.MOB_CARRIED + 20);
            h.runAfterDelay(3, () -> {
                h.assertTrue(PrimogenitorConception.has(p, "sun"), "Still carried after two minutes");
                PrimogenitorConception.age(p, PrimogenitorConception.carried(p));
                h.runAfterDelay(3, () -> {
                    h.assertFalse(PrimogenitorConception.has(p, "sun"), "And gone in the end");
                    h.succeed();
                });
            });
        });
    }

    /** What they give: War's quarter, Grave's tenth, Winter's ice, Mind's peace. */
    private static void natures(GameTestHelper h) {
        ServerPlayer p = mother(h);
        ServerLevel sl = h.getLevel();
        Mob zombie = mob(h, EntityTypes.ZOMBIE, 2.5, 2.5, 140);
        PrimogenitorConception.carry(p, "war", sl);
        hurt(zombie, p.damageSources().indirectMagic(p, p), 40);
        h.assertTrue(has(zombie, 90), "A quarter more, has " + zombie.getHealth());
        PrimogenitorConception.carry(p, "grave", sl);
        p.setHealth(4);
        hurt(zombie, p.damageSources().indirectMagic(p, p), 40);
        h.assertTrue(has(zombie, 50) && has(p, 8), "A tenth heals, has " + p.getHealth());
        Mob cow = mob(h, EntityTypes.COW, 0.5, 2.5, 100);
        PrimogenitorConception.carry(cow, "winter", sl);
        hurt(cow, zombie.damageSources().mobAttack(zombie), 10);
        h.assertTrue(has(cow, 90) && Freeze.isFrozen(zombie), "Whoever strikes it is frozen");
        Freeze.thaw(zombie);
        PrimogenitorConception.carry(p, "mind", sl);
        Silence.apply(p, 200);
        Fear.apply(p, zombie, 200);
        Slumber.put(p, 200, Slumber.Kind.DEEP);
        h.runAfterDelay(3, () -> {
            h.assertTrue(!Silence.isSilenced(p) && !Fear.isAfraid(p) && !Slumber.isAsleep(p), "Nothing holds a Mind");
            h.succeed();
        });
    }

    // =========================
    // First Cry
    // =========================

    /** Winter strikes for 40 and freezes, War takes the weapon, Grave ends the weak, Night puts to sleep. Never a friend, never a cow. */
    private static void cries(GameTestHelper h) {
        ServerPlayer p = mother(h);
        ServerLevel sl = h.getLevel();
        Mob skeleton = mob(h, EntityTypes.SKELETON, 2.5, 2.5, 140), cow = mob(h, EntityTypes.COW, 0.5, 2.5, 100);
        skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        PrimogenitorConception.carry(p, "winter", sl);
        PrimogenitorConception.cry(p, sl);
        h.assertTrue(has(skeleton, 100) && Freeze.isFrozen(skeleton) && has(cow, 100), "Winter, has " + skeleton.getHealth());
        Freeze.thaw(skeleton);
        PrimogenitorConception.carry(p, "war", sl);
        PrimogenitorConception.cry(p, sl);
        h.assertTrue(has(skeleton, 55) && skeleton.getMainHandItem().isEmpty(), "War, has " + skeleton.getHealth());
        PrimogenitorConception.carry(p, "night", sl);
        PrimogenitorConception.cry(p, sl);
        h.assertTrue(Slumber.isAsleep(skeleton) && has(skeleton, 55), "Night");
        Slumber.wake(skeleton);
        PrimogenitorConception.carry(p, "grave", sl);
        PrimogenitorConception.cry(p, sl);
        h.assertTrue(has(skeleton, 27), "Grave takes a fifth, has " + skeleton.getHealth());
        h.runAfterDelay(PrimogenitorNatures.WEAPON_GONE + 5, () -> {
            h.assertTrue(skeleton.getMainHandItem().is(Items.BOW), "Its bow is back");
            PrimogenitorConception.carry(p, "grave", sl);
            PrimogenitorConception.cry(p, sl);
            h.assertFalse(skeleton.isAlive(), "And ends whoever has less than 30%");
            h.succeed();
        });
    }

    /** They and their friends are where and how they were, and the pet that died since stands there too. */
    private static void fateCry(GameTestHelper h) {
        ServerPlayer p = mother(h);
        ServerLevel sl = h.getLevel();
        Wolf pet = mob(h, EntityTypes.WOLF, 2.5, 2.5, 30), other = mob(h, EntityTypes.WOLF, 0.5, 2.5, 30);
        pet.tame(p);
        other.tame(p);
        TestKit.health(pet, 30, 30);
        TestKit.health(other, 30, 30);
        PrimogenitorConception.carry(p, "fate", sl);
        Vec3 stood = p.position();
        float health = p.getHealth();
        h.runAfterDelay(25, () -> {
            p.setPos(stood.add(2, 0, 0));
            p.setHealth(5);
            pet.setHealth(3);
            hurt(other, other.damageSources().magic(), 1000);
            h.assertTrue(other.isDeadOrDying() && PrimogenitorConception.cry(p, sl), "It cries");
            h.assertTrue(p.position().distanceTo(stood) < 0.1 && has(p, health) && has(pet, 30), "Where and how they were, have " + p.getHealth() + " and " + pet.getHealth());
            var back = sl.getEntitiesOfClass(Wolf.class, p.getBoundingBox().inflate(4), one -> one.isAlive() && one != pet && one.isOwnedBy(p));
            h.assertTrue(back.size() == 1 && has(back.getFirst(), 30), "The dead one too, are " + back.size());
            back.forEach(Mob::discard);
            h.succeed();
        });
    }

    // =========================
    // Madame
    // =========================

    /** Friends are healed and washed and get spirituality back, and nobody else. */
    private static void pomelo(GameTestHelper h) {
        ServerPlayer p = mother(h);
        ServerLevel sl = h.getLevel();
        SoulCore.setSpiritualityQuietly(p, 0);
        Wolf pet = mob(h, EntityTypes.WOLF, 2.5, 2.5, 60);
        pet.tame(p);
        TestKit.health(pet, 60, 10);
        pet.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 1000));
        Mob zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, new net.minecraft.core.BlockPos(0, 1, 2), 60, 10);
        h.assertTrue(PrimogenitorMadame.pomeloSago(p, sl) == AbilityWheel.Result.DONE, "It is shaken");
        h.assertTrue(has(pet, 10 + PrimogenitorMadame.DEW_HEAL * 1.15f) && !pet.hasEffect(MobEffects.WEAKNESS), "Healed and washed, has " + pet.getHealth());
        h.assertTrue(has(zombie, 10), "Not an enemy");
        float whole = Spells.maxSpiritualityOf(p), one = whole * PrimogenitorMadame.DEW_SPIRITUALITY / 8;
        h.assertTrue(Math.abs(Spells.spiritualityOf(p) - one) < whole * 0.01, "An eighth of 30% with each beat, has " + Spells.spiritualityOf(p));
        h.succeed();
    }

    /** Whatever died there gets up and serves, once, and it is there again after its master has left and come back. */
    private static void resurrection(GameTestHelper h) {
        ServerPlayer p = mother(h);
        ServerLevel sl = h.getLevel();
        Mob cow = mob(h, EntityTypes.COW, 2.5, 2.5, 10);
        Vec3 at = cow.position();
        hurt(cow, cow.damageSources().magic(), 1000);
        LivingEntity servant = PrimogenitorMadame.raise(p, sl, at);
        h.assertTrue(servant != null && servant.getType() == EntityTypes.COW && PrimogenitorMadame.isServant(servant), "It gets up");
        h.assertTrue(has(servant, PrimogenitorMadame.LEAST_HEALTH * 1.15f) && Spells.isFriend(p, servant), "Part monster, has " + servant.getHealth());
        h.assertTrue(!PrimogenitorChildren.isChild(servant) && PrimogenitorChildren.taken(p) == 0, "No child, and no place taken");
        Offspring.Child its = Offspring.get(servant);
        h.assertTrue(its.isKept() && !its.isGrown(), "For seven days");
        Offspring.leave(p);
        h.assertTrue(servant.isRemoved(), "It leaves with them");
        Offspring.load(p);
        Offspring.second(p);
        var again = Offspring.of(p, its.kind());
        h.assertTrue(again.size() == 1 && again.getFirst().body() != null, "And comes back with them");
        Offspring.growUp(again.getFirst());
        h.assertTrue(Offspring.of(p, its.kind()).isEmpty(), "Its time is over");
        h.succeed();
    }

    /** A pet is itself again, with half its health, and serves nobody. */
    private static void petBack(GameTestHelper h) {
        ServerPlayer p = mother(h);
        ServerLevel sl = h.getLevel();
        Wolf pet = mob(h, EntityTypes.WOLF, 2.5, 2.5, 40);
        pet.tame(p);
        TestKit.health(pet, 40, 40);
        Vec3 at = pet.position();
        hurt(pet, pet.damageSources().magic(), 1000);
        LivingEntity back = PrimogenitorMadame.raise(p, sl, at);
        h.assertTrue(back instanceof Wolf wolf && wolf.isAlive() && wolf.isOwnedBy(p) && has(back, 20), "Half its health, has " + (back == null ? "no body" : back.getHealth()));
        h.assertFalse(PrimogenitorMadame.isServant(back), "It is itself");
        LivingEntity second = PrimogenitorMadame.raise(p, sl, at);
        h.assertTrue(second == null, "Only once");
        back.discard();
        h.succeed();
    }

    /** A dead player stands again where they fell. */
    private static void friendBack(GameTestHelper h) {
        ServerPlayer p = mother(h), friend = player(h, "none", 9, 2.5, 2.5);
        ServerLevel sl = h.getLevel();
        Friends.add(p, friend.getUUID(), friend.getName().getString(), true);
        Vec3 fell = friend.position();
        hurt(friend, friend.damageSources().magic(), 1000);
        h.assertTrue(friend.isDeadOrDying(), "They are dead");
        LivingEntity back = PrimogenitorMadame.raise(p, sl, fell);
        h.assertTrue(back instanceof ServerPlayer, "A friend stands again");
        h.addCleanup(ok -> back.discard());
        h.assertTrue(back.getUUID().equals(friend.getUUID()) && back.isAlive() && back.position().distanceTo(fell) < 3.5, "Where they fell");
        h.assertTrue(has(back, back.getMaxHealth() / 2), "Half their health, has " + back.getHealth());
        h.succeed();
    }
}
