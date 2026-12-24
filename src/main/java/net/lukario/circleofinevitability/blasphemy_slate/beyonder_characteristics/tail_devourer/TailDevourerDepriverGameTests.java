package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Devoured;
import net.lukario.circleofinevitability.combat.Maw;
import net.lukario.circleofinevitability.combat.MobTricks;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Stomach;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/** Key 5: what a mouth takes, what is spat, and abilities eaten from creatures, Beyonders and players. Run: ./gradlew runGameTestServer -PonlyTests=tail_devourer_* */
public final class TailDevourerDepriverGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("tail_devourer_swallow", () -> TailDevourerDepriverGameTests::swallow);
        FUNCTIONS.register("tail_devourer_swallow_trident", () -> TailDevourerDepriverGameTests::swallowTrident);
        FUNCTIONS.register("tail_devourer_knife_splits", () -> TailDevourerDepriverGameTests::knifeSplits);
        FUNCTIONS.register("tail_devourer_swallow_ability", () -> TailDevourerDepriverGameTests::swallowAbility);
        FUNCTIONS.register("tail_devourer_overeats", () -> TailDevourerDepriverGameTests::overeats);
        FUNCTIONS.register("tail_devourer_corruption", () -> TailDevourerDepriverGameTests::corruption);
        FUNCTIONS.register("tail_devourer_eats_a_trick", () -> TailDevourerDepriverGameTests::eatsATrick);
        FUNCTIONS.register("tail_devourer_eats_a_beyonder", () -> TailDevourerDepriverGameTests::eatsABeyonder);
        FUNCTIONS.register("tail_devourer_borrows", () -> TailDevourerDepriverGameTests::borrows);
    }

    private TailDevourerDepriverGameTests() {}

    private static ServerPlayer player(GameTestHelper h, String pathway, int sequence, double z) {
        ServerPlayer p = TestKit.player(h).namePrefix("depriver-").at(1.5, 1, z).spawn();
        p.getAbilities().instabuild = false;
        SoulCore.setPathway(p, pathway);
        SoulCore.setSequence(p, sequence);
        TailDevourer.clearState(p);
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(10);
        p.setYRot(0);
        p.setXRot(0);
        h.addCleanup(ok -> {
            Maw.close(p);
            Stomach.empty(p);
            for (Devoured.Kept kept : Devoured.of(p)) Devoured.forget(p, kept.id());
            TailDevourerHunger.addAppetite(p, -100);
            TailDevourer.clearState(p);
            SoulCore.setPathway(p, "none");
        });
        return p;
    }

    private static ServerPlayer eater(GameTestHelper h, int sequence) {
        return player(h, TailDevourer.PATHWAY, sequence, 0.5);
    }

    private static Mob mob(GameTestHelper h, EntityType<? extends Mob> type, double z) {
        Mob mob = h.spawnWithNoFreeWill(type, new Vec3(1.5, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        for (InteractionHand hand : InteractionHand.values()) mob.setItemInHand(hand, ItemStack.EMPTY);
        TestKit.health(mob, 100, 100);
        mob.setNoGravity(true);
        h.addCleanup(ok -> mob.discard());
        return mob;
    }

    private static void swallow(GameTestHelper h) {
        ServerPlayer p = eater(h, 5);
        ServerPlayer near = player(h, "none", 9, 2.2), far = player(h, "none", 9, 8);      // players: in a peaceful world a mob's blow on one is nothing
        TailDevourerDepriver.swallow((LivingEntity) p, h.getLevel());
        float health = p.getHealth();
        Spells.strike(far, p, 10);
        Spells.strike(far, p, 10);
        h.assertTrue(TestKit.near(p.getHealth(), health), "An ability from afar does nothing");
        h.assertTrue(Stomach.of(p).size() == 1 && Stomach.newest(p).kind == Morsels.ENERGY && TestKit.near(Stomach.newest(p).power, 20, 0.1), "Two hits of one attack are one morsel: " + Stomach.newest(p).power);
        p.invulnerableTime = 0;
        p.hurt(p.damageSources().playerAttack(near), 2);
        h.assertTrue(p.getHealth() < health, "A fist cannot be swallowed");
        p.setHealth(health);
        p.setYRot(180);
        p.setYHeadRot(180);
        Spells.strike(far, p, 4);
        h.assertTrue(p.getHealth() < health, "Nor what comes from behind, at Sequence 5");
        p.setHealth(health);
        SoulCore.setSequence(p, 3);
        Maw.close(p);
        TailDevourerDepriver.swallow((LivingEntity) p, h.getLevel());
        Spells.strike(far, p, 4);
        h.assertTrue(TestKit.near(p.getHealth(), health), "From every side from Sequence 3");
        p.setYRot(0);
        Vec3 aside = h.absoluteVec(new Vec3(1.5, 1, 6));
        near.setPos(aside.x, aside.y, aside.z);
        Arrow arrow = new Arrow(h.getLevel(), far, new ItemStack(Items.ARROW), null);
        Vec3 at = h.absoluteVec(new Vec3(1.5, 2, 2.6));
        arrow.setPos(at.x, at.y, at.z);
        Vec3 way = p.getEyePosition().subtract(at);
        arrow.shoot(way.x, way.y, way.z, 0.8f, 0);
        h.getLevel().addFreshEntity(arrow);
        h.runAfterDelay(6, () -> {
            h.assertTrue(arrow.isRemoved() && Stomach.newest(p).kind == Morsels.SHOT && TestKit.near(p.getHealth(), health), "The arrow went down: " + Stomach.of(p).stream().map(one -> one.name).toList());
            Mob target = mob(h, EntityTypes.HUSK, 2.2);
            h.assertTrue(TailDevourerDepriver.spit(p, Stomach.newest(p), target, target.getBoundingBox().getCenter(), h.getLevel()), "And comes out again");
            h.runAfterDelay(6, () -> {
                h.assertTrue(target.getHealth() < 100, "At somebody else");
                h.succeed();
            });
        });
    }

    /** From Sequence 5 the knife goes through whatever some Pathway throws from afar, but not through a blow. */
    private static void knifeSplits(GameTestHelper h) {
        ServerPlayer p = eater(h, 5), near = player(h, "none", 9, 2.2), far = player(h, "none", 9, 8);
        TailDevourerChef.carve(p, null, h.getLevel());
        float health = p.getHealth();
        Spells.strike(far, p, 10);
        h.assertTrue(TestKit.near(p.getHealth(), health), "Split in the air");
        Spells.strike(near, p, 4);
        h.assertTrue(p.getHealth() < health, "A blow lands");
        h.succeed();
    }

    /** A thrown trident is somebody's weapon: it falls to the ground, and the one that is spat is only a shot. */
    private static void swallowTrident(GameTestHelper h) {
        ServerPlayer p = eater(h, 5), far = player(h, "none", 9, 2.6);
        ThrownTrident trident = new ThrownTrident(h.getLevel(), far, new ItemStack(Items.TRIDENT));
        trident.pickup = AbstractArrow.Pickup.ALLOWED;
        trident.setPos(far.getEyePosition());
        h.getLevel().addFreshEntity(trident);
        Stomach.swallow(p, Morsels.of(Maw.recognise(trident)));
        Maw.takeOut(trident);
        List<ItemEntity> fallen = h.getLevel().getEntitiesOfClass(ItemEntity.class, far.getBoundingBox().inflate(2), one -> one.getItem().is(Items.TRIDENT));
        h.assertTrue(trident.isRemoved() && fallen.size() == 1, "It fell where it was swallowed");
        h.assertTrue(TailDevourerDepriver.spit(p, Stomach.newest(p), null, p.getEyePosition().add(0, 6, 0), h.getLevel()), "Spat");
        List<ThrownTrident> spat = h.getLevel().getEntitiesOfClass(ThrownTrident.class, p.getBoundingBox().inflate(3));
        h.assertTrue(spat.size() == 1 && spat.getFirst().pickup == AbstractArrow.Pickup.DISALLOWED, "And nobody picks that one up");
        Maw.takeOut(spat.getFirst());
        h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, far.getBoundingBox().inflate(4), one -> one.getItem().is(Items.TRIDENT)).size() == 1, "There is still only one");
        fallen.getFirst().discard();
        h.succeed();
    }

    private static void swallowAbility(GameTestHelper h) {
        ServerPlayer p = eater(h, 5);
        Mob far = mob(h, EntityTypes.HUSK, 8);
        AbilityCatalog.Power power = AbilityCatalog.soulPowers("Sun", 5).getFirst();
        Casts.Cast its = power.cast();
        Casts.mobCast(far, h.getLevel(), new Casts.Cast(far.getUUID(), "Husk", its.pathway(), its.key(), its.sneak(), its.wheel(), its.entry(), its.ability(),
                h.getLevel().dimension().toString(), far.position(), h.getLevel().getGameTime()));
        TailDevourerDepriver.swallow((LivingEntity) p, h.getLevel());
        Spells.strike(far, p, 10);
        Stomach.Morsel morsel = Stomach.newest(p);
        h.assertTrue(morsel != null && morsel.kind == Morsels.ABILITY && morsel.thing instanceof Casts.Cast cast && AbilityCatalog.id(cast).equals(power.id()), "It knows whose hit it was: " + (morsel == null ? "nothing" : morsel.name));
        h.assertTrue(Maw.elementOf("Sunlight Ray").equals("light") && Maw.elementOf("Chain Lightning").equals("lightning") && Maw.elementOf("Voice of Justice").isEmpty(), "Elements are read from the names");
        float spirit = SoulCore.getSpirituality(p);
        int food = p.getFoodData().getFoodLevel();
        SoulCore.setSpirituality(p, 0);
        h.assertTrue(TailDevourerDepriver.digest(p, h.getLevel()) == AbilityWheel.Result.DONE && Stomach.of(p).isEmpty(), "Digested");
        h.assertTrue(p.getFoodData().getFoodLevel() == food + 3 && SoulCore.getSpirituality(p) > 0, "3 food and some spirituality, before " + spirit);
        h.succeed();
    }

    private static void overeats(GameTestHelper h) {
        ServerPlayer p = eater(h, 5);
        float health = p.getHealth();
        for (int i = 0; i < 4; i++) Stomach.swallow(p, Stomach.morsel(Morsels.ENERGY).power(4));
        h.assertTrue(Stomach.of(p).size() == 3 && TestKit.near(p.getHealth(), health - 2), "The oldest goes off inside at half strength: " + p.getHealth());
        Mob target = mob(h, EntityTypes.HUSK, 2.2);
        TailDevourerDepriver.spit(p, Stomach.newest(p), target, target.position(), h.getLevel());
        h.assertTrue(TestKit.near(target.getHealth(), 94, 0.8), "Half again as strong: " + target.getHealth());
        h.succeed();
    }

    private static void corruption(GameTestHelper h) {
        ServerPlayer p = eater(h, 5);
        Mob cow = mob(h, EntityTypes.COW, 2.2);
        h.assertFalse(TailDevourerDepriver.eatCorruption(p, p, h.getLevel()), "Nothing foul on them");
        p.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 1));
        p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 200, 0));
        h.assertTrue(TailDevourerDepriver.eatCorruption(p, p, h.getLevel()) && !p.hasEffect(MobEffects.WITHER) && !p.hasEffect(MobEffects.SLOWNESS), "All of it goes down");
        h.assertTrue(Stomach.of(p).size() == 1 && Dishes.seasoningOf(Stomach.newest(p)).equals("corruption"), "As one morsel that the kitchen knows");
        TailDevourerDepriver.spit(p, Stomach.newest(p), cow, cow.position(), h.getLevel());
        h.assertTrue(cow.hasEffect(MobEffects.WITHER) && cow.hasEffect(MobEffects.SLOWNESS), "And lands on one enemy");
        h.succeed();
    }

    private static void eatsATrick(GameTestHelper h) {
        ServerPlayer p = eater(h, 5);
        Mob creeper = mob(h, EntityTypes.CREEPER, 2.2);
        AbilityCatalog.Power trick = TailDevourerDepriver.mostDangerous(creeper);
        h.assertTrue(trick != null && trick.id().equals("creature/minecraft:creeper"), "A creeper's trick is its blast");
        h.assertTrue(TailDevourerDepriver.mostDangerous(mob(h, EntityTypes.COW, 1.8)) == null, "A cow has none");
        int appetite = TailDevourerHunger.appetite(p);
        h.assertTrue(TailDevourerDepriver.deprive(p, creeper, h.getLevel()) == 1 && MobTricks.isTaken(creeper) && !Devoured.has(p, trick.id()), "Stripped, not eaten");
        TailDevourerGlutton.bitten(p, creeper, h.getLevel());
        h.assertTrue(Devoured.has(p, trick.id()) && TailDevourerHunger.appetite(p) == appetite + 1, "The bite seals it, for 1 Appetite");
        h.assertTrue(TailDevourerDepriver.mostDangerous(creeper) == null, "It has nothing left to take");
        List<AbilityWheel.Entry> guests = TailDevourer.DEPRIVER_KEY.guestsOf(p);
        h.assertTrue(guests.size() == 1 && TailDevourer.DEPRIVER_KEY.entriesFor(p).size() == 7 && TailDevourer.DEPRIVER_KEY.entries().size() == 6, "It stands on key 5, for this player alone");
        TailDevourer.DEPRIVER_KEY.select(p, guests.getFirst());
        h.assertTrue(TailDevourer.DEPRIVER_KEY.lastPick(p) != null && TailDevourer.DEPRIVER_KEY.lastPick(p).key().equals(guests.getFirst().key()), "And can be the selected one");
        SoulCore.setSpirituality(p, 1000);
        float health = creeper.getHealth();
        h.assertTrue(TailDevourer.DEPRIVER_KEY.cast(p, guests.getFirst()) == AbilityWheel.Result.FREE && creeper.getHealth() < health && SoulCore.getSpirituality(p) < 1000, "It works, and costs what it costs");
        Devoured.forget(p, trick.id());
        h.assertTrue(TailDevourer.DEPRIVER_KEY.lastPick(p) == null, "Gone from the wheel with it");
        h.succeed();
    }

    private static void eatsABeyonder(GameTestHelper h) {
        ServerPlayer p = eater(h, 5);
        Mob husk = mob(h, EntityTypes.HUSK, 2.2);
        BeyonderMobs.make(husk, "Sun", 4);
        h.assertFalse(TailDevourerDepriver.mayReach(p, husk), "Nobody stronger at Sequence 5");
        SoulCore.setSequence(p, 4);
        h.assertTrue(TailDevourerDepriver.mayReach(p, husk) && TailDevourerDepriver.strips(p) == 2, "But at 4");
        BeyonderMobs.make(husk, "Sun", 5);
        SoulCore.setSequence(p, 5);
        AbilityCatalog.Power worst = TailDevourerDepriver.mostDangerous(husk);
        h.assertTrue(worst != null && worst.cast().pathway().equals("Sun") && worst.sequence() >= 5, "Its own: " + (worst == null ? "none" : worst.name()));
        TailDevourerDepriver.deprive(p, husk, h.getLevel());
        TailDevourerGlutton.bitten(p, husk, h.getLevel());
        h.assertTrue(Devoured.has(p, worst.id()) && Devoured.isGone(husk, worst), "Eaten, and gone from it");
        h.assertTrue(MobCasting.whyNot(husk, MobAbilities.forCast(worst.cast())) != MobCasting.Refusal.NONE, "It cannot cast it any more");
        int key = Devoured.keyOf(worst);
        h.assertTrue(TailDevourer.WHEELS.get(key - 1).guestsOf(p).size() == 1, "On the key with the same number: " + key);
        AbilityCatalog.Power next = TailDevourerDepriver.mostDangerous(husk);
        h.assertTrue(next == null || !next.id().equals(worst.id()), "Now something else is its worst");
        h.succeed();
    }

    private static void borrows(GameTestHelper h) {
        ServerPlayer p = eater(h, 5), victim = player(h, "Sun", 5, 2.2);
        AbilityCatalog.Power power = AbilityCatalog.soulPowers("Sun", 5).getLast();
        int appetite = TailDevourerHunger.appetite(p);
        TailDevourerDepriver.eats(p, victim, h.getLevel(), List.of(power), power);
        h.assertTrue(Devoured.has(p, power.id()) && Devoured.of(p).getFirst().isBorrowed() && Devoured.isGone(victim, power), "Borrowed from a player");
        h.assertTrue(TailDevourerHunger.appetite(p) == appetite, "Without Appetite");
        SoulCore.setSequence(victim, 4);
        Devoured.settle(victim);
        h.assertFalse(Devoured.has(p, power.id()), "Whoever advances has it back: " + Devoured.of(p));
        h.runAfterDelay(3, () -> {
            h.assertFalse(Devoured.isGone(victim, power), "And it works again");
            TailDevourerDepriver.eats(p, victim, h.getLevel(), List.of(power), power);
            h.assertTrue(Devoured.isGone(victim, power), "Eaten once more");
            p.setHealth(0);
            p.die(p.damageSources().playerAttack(victim));
            h.runAfterDelay(3, () -> {
                h.assertFalse(Devoured.isGone(victim, power) || Devoured.has(p, power.id()), "Kill it, and you get back what it took");
                h.succeed();
            });
        });
    }
}
