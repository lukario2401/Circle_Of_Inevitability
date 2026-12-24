package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.combat.Creed;
import net.lukario.circleofinevitability.combat.Creed.Belief;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingInitiationGameTests.loses;

/**
 * combat/Creed, the six creeds, the Inextinguishable Ravings, and the mobs that send letters and call the door. All but two hold their
 * creeds over a few blocks only; everlasting_creed_choice and everlasting_creed_ravings reach far and have an environment of their own.
 * Run: ./gradlew runGameTestServer -PonlyTests=everlasting_creed*
 */
public final class EverlastingCreedGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    /** Small enough for one test. What strikes the player here is magic: a quarter of plain blows pass through a Voice of the Heart. */
    private static final double HERE = 8;

    static {
        FUNCTIONS.register("everlasting_creed_helper", () -> EverlastingCreedGameTests::helper);
        FUNCTIONS.register("everlasting_creed_choice", () -> EverlastingCreedGameTests::choice);
        FUNCTIONS.register("everlasting_creed_peace", () -> EverlastingCreedGameTests::peace);
        FUNCTIONS.register("everlasting_creed_each", () -> EverlastingCreedGameTests::eachForHimself);
        FUNCTIONS.register("everlasting_creed_devotion", () -> EverlastingCreedGameTests::devotion);
        FUNCTIONS.register("everlasting_creed_asceticism", () -> EverlastingCreedGameTests::asceticism);
        FUNCTIONS.register("everlasting_creed_despair", () -> EverlastingCreedGameTests::despair);
        FUNCTIONS.register("everlasting_creed_martyrdom", () -> EverlastingCreedGameTests::martyrdom);
        FUNCTIONS.register("everlasting_creed_ravings", () -> EverlastingCreedGameTests::ravings);
        FUNCTIONS.register("everlasting_creed_mobs", () -> EverlastingCreedGameTests::mobs);
    }

    private EverlastingCreedGameTests() {}

    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = EverlastingOratoryGameTests.player(h, Everlasting.EVERLASTING);
        p.getAbilities().instabuild = false;
        p.getAbilities().invulnerable = false;
        h.addCleanup(ok -> {
            if (Creed.of(p) != null) Creed.of(p).end();
        });
        return p;
    }

    private static Mob vindicator(GameTestHelper h, double x, double z, float health) {
        return EverlastingOratoryGameTests.mob(h, EntityTypes.VINDICATOR, x, z, health);
    }

    private static Belief preach(ServerPlayer p, String id) {
        return EverlastingCreeds.byId(id).creed().proclaim(p, p.level(), p.position(), HERE, 200);
    }

    /** What 'to' loses by a plain blow of this one. */
    private static float blow(LivingEntity by, LivingEntity to, float damage) {
        return loses(to, () -> to.hurt(by.damageSources().mobAttack(by), damage));
    }

    /** Who is in it, for how long, once for each, and that everything is over when it is over. */
    private static void helper(GameTestHelper h) {
        ServerPlayer p = player(h);
        ServerLevel sl = h.getLevel();
        Mob one = vindicator(h, 0.5, 2.5, 100), two = vindicator(h, 2.5, 2.5, 100);
        List<String> log = new ArrayList<>();
        Creed half = Creed.create("everlasting_test_half").weighs((belief, by, to) -> by == one ? 0.5f : 1)
                .onEnter((belief, who) -> log.add(who == one ? "in" : "")).onLeave((belief, who) -> log.add(who == one ? "out" : ""))
                .onEnd((belief, why) -> log.add(why.name()));
        Creed none = Creed.create("everlasting_test_none").onEnd((belief, why) -> log.add(why.name()));
        Belief now = half.proclaim(p, sl, p.position(), HERE, 45);
        h.assertTrue(Creed.of(p) == now && now.isFoe(one) && now.isFriend(p) && now.inside().contains(two) && log.contains("in"), "It holds: " + log);
        h.assertTrue(now.first(one) && !now.first(one) && now.first(two), "Once for each");
        h.assertTrue(TestKit.near(blow(one, two, 10), 5, 0.1) && TestKit.near(blow(two, one, 10), 10, 0.1), "Half from one, all from the other");
        one.setPos(one.getX(), one.getY() + 20, one.getZ());
        h.assertTrue(!now.holds(one) && Creed.holding(two).size() == 1 && Creed.holding(one).isEmpty(), "Asked where it stands");
        h.runAfterDelay(25, () -> h.assertTrue(log.contains("out") && !now.isOver(), "It has left: " + log));
        h.runAfterDelay(50, () -> {
            h.assertTrue(now.isOver() && Creed.of(p) == null && log.getLast().equals("OVER"), "Its time is up: " + log);
            half.proclaim(p, sl, p.position(), HERE, 200);
            Belief other = none.proclaim(p, sl, p.position(), HERE, 200);
            h.assertTrue(log.getLast().equals("REPLACED") && Creed.of(p) == other, "One at a time: " + log);
            other.end();
            h.assertTrue(log.getLast().equals("ENDED") && Creed.holding(p).isEmpty(), "Taken back: " + log);
            h.succeed();
        });
    }

    /** Paid when it is chosen, one at a time, taken back for nothing, gone when they go. In an environment of its own: 96 blocks. */
    private static void choice(GameTestHelper h) {
        ServerPlayer p = player(h);
        ServerLevel sl = h.getLevel();
        h.assertTrue(EverlastingCreeds.all().size() >= 6 && EverlastingCreeds.creed(p, sl) == AbilityWheel.Result.FREE, "Six to choose from, and looking is free");
        float full = SoulCore.getSpirituality(p);
        EverlastingCreeds.Faith despair = EverlastingCreeds.byId("despair"), peace = EverlastingCreeds.byId("peace");
        h.assertTrue(EverlastingCreeds.choose(p, despair) && EverlastingCreeds.held(p) == despair, "Preached");
        h.assertTrue(TestKit.near(full - SoulCore.getSpirituality(p), EverlastingCreeds.CREED_COST, 1), "Paid: " + (full - SoulCore.getSpirituality(p)));
        h.assertTrue(Creed.of(p).radius() == EverlastingCreeds.RADIUS && Creed.of(p).ticksLeft() == EverlastingCreeds.TICKS, "Far, for a minute");
        h.assertFalse(EverlastingCreeds.choose(p, peace) || EverlastingCreeds.held(p) != despair, "Another one has its price");
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        h.assertTrue(EverlastingCreeds.choose(p, peace) && EverlastingCreeds.held(p) == peace, "And takes the place of the first");
        float before = SoulCore.getSpirituality(p);
        h.assertTrue(EverlastingCreeds.choose(p, peace) && EverlastingCreeds.held(p) == null && SoulCore.getSpirituality(p) == before, "The same again: over, for nothing");
        EverlastingCreeds.preach(p, sl, peace);
        Everlasting.clearState(p);
        h.assertTrue(Creed.of(p) == null, "Nobody believes in who is gone");
        h.succeed();
    }

    /** Whoever strikes is struck; their own side only does nothing. */
    private static void peace(GameTestHelper h) {
        ServerPlayer p = player(h);
        Mob one = vindicator(h, 0.5, 2.5, 100), two = vindicator(h, 2.5, 2.5, 100);
        Belief peace = preach(p, "peace");
        float[] back = {0};
        float lost = loses(two, () -> back[0] = loses(one, () -> two.hurt(one.damageSources().mobAttack(one), 10)));
        h.assertTrue(lost == 0 && TestKit.near(back[0], 10, 0.1), "It hits itself: " + lost + ", " + back[0]);
        one.invulnerableTime = 0;
        float mine = loses(p, () -> back[0] = loses(one, () -> p.hurt(one.damageSources().indirectMagic(one, one), 10)));
        h.assertTrue(mine == 0 && TestKit.near(back[0], 10, 0.1), "Also for them: " + mine + ", " + back[0]);
        float health = p.getHealth();
        h.assertTrue(loses(one, () -> Spells.strike(p, one, 10)) == 0 && p.getHealth() == health, "Their own blow comes to nothing");
        peace.end();
        h.assertTrue(blow(one, two, 10) > 9, "And then it is war again");
        h.succeed();
    }

    /** No sides, no servants, everybody for himself; and with the creed all of it goes. */
    private static void eachForHimself(GameTestHelper h) {
        ServerPlayer p = player(h);
        Mob one = vindicator(h, 0.5, 2.5, 100), two = vindicator(h, 2.5, 2.5, 100), servant = EverlastingOratoryGameTests.mob(h, EntityTypes.COW, 1.5, 2.5, 100);
        h.assertTrue(Spells.isFriend(one, two) && Marionette.control(servant, one, 600), "They stand together");
        Belief each = preach(p, "each");
        h.assertFalse(Spells.isFriend(one, two) || Spells.isFriend(two, one), "They have no friends");
        h.assertFalse(Marionette.isMarionette(servant), "Nor servants");
        h.assertTrue(Taunt.targetOf(one) == two && Taunt.targetOf(two) == one, "They go for each other");
        h.assertFalse(Taunt.isTaunted(servant), "The cow was never part of it");
        each.end();
        h.assertTrue(Spells.isFriend(one, two) && !Taunt.isTaunted(one) && !Taunt.isTaunted(two), "Forgiven");
        h.succeed();
    }

    /** The nearest one takes the blow, whoever is Moved does not strike, and serves. */
    private static void devotion(GameTestHelper h) {
        ServerPlayer p = player(h);
        Mob one = vindicator(h, 0.5, 2.5, 100), two = vindicator(h, 2.5, 2.5, 100), moved = vindicator(h, 1.5, 0.5, 100);
        Resonance.set(p, moved, 60);
        p.setPos(two.getX(), two.getY(), two.getZ());
        Belief devotion = preach(p, "devotion");
        float[] taken = {0};
        float mine = loses(p, () -> taken[0] = loses(two, () -> p.hurt(one.damageSources().indirectMagic(one, one), 10)));
        h.assertTrue(mine == 0 && TestKit.near(taken[0], 10, 0.1), "Another one steps in front: " + mine + ", " + taken[0]);
        p.invulnerableTime = 0;
        float all = one.getHealth() + two.getHealth() + moved.getHealth() + p.getHealth();
        p.hurt(moved.damageSources().indirectMagic(moved, moved), 10);
        h.assertTrue(TestKit.near(all, one.getHealth() + two.getHealth() + moved.getHealth() + p.getHealth(), 0.1), "Whoever is Moved cannot hurt them");
        LivingEntity foe = Taunt.targetOf(moved);
        h.assertTrue(foe == one || foe == two, "It fights for them: " + foe);
        h.assertFalse(Taunt.isTaunted(one), "The others do not");
        devotion.end();
        h.assertFalse(Taunt.isTaunted(moved), "Free again");
        h.succeed();
    }

    /** Armour, enchantments and blessings are nothing while it is believed. */
    private static void asceticism(GameTestHelper h) {
        ServerPlayer p = player(h);
        Mob one = vindicator(h, 0.5, 2.5, 100), two = vindicator(h, 2.5, 2.5, 100);
        ItemStack plate = new ItemStack(Items.DIAMOND_CHESTPLATE), axe = new ItemStack(Items.IRON_AXE);
        plate.enchant(enchantment(h, Enchantments.PROTECTION), 4);
        axe.enchant(enchantment(h, Enchantments.SHARPNESS), 5);
        one.setItemSlot(EquipmentSlot.CHEST, plate);
        h.runAfterDelay(3, () -> {
            double armour = one.getAttributeValue(Attributes.ARMOR);
            float before = blow(two, one, 20);
            h.assertTrue(armour >= 8 && before < 16.5, "Well armoured: " + armour + ", " + before);
            one.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 600, 2));
            one.setAbsorptionAmount(0);
            Belief asceticism = preach(p, "asceticism");
            h.assertTrue(Creed.isBare(one) && !Creed.isBare(p) && one.getAttributeValue(Attributes.ARMOR) == 0 && !one.hasEffect(MobEffects.RESISTANCE), "Bare");
            float bare = blow(two, one, 20);
            h.assertTrue(TestKit.near(bare, 20, 0.2), "All of it: " + bare);
            two.setItemSlot(EquipmentSlot.MAINHAND, axe);
            float dull = blow(two, one, 23);                                         // 3 of it are the sharpness
            h.assertTrue(TestKit.near(dull, 20, 0.2), "And its axe is only an axe: " + dull);
            asceticism.end();
            two.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            h.assertTrue(one.getAttributeValue(Attributes.ARMOR) == armour && TestKit.near(blow(two, one, 20), before, 0.2), "It counts again");
            h.succeed();
        });
    }

    private static Holder<Enchantment> enchantment(GameTestHelper h, ResourceKey<Enchantment> key) {
        return h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    /** Weaker, slower, and every three seconds a second of nothing. */
    private static void despair(GameTestHelper h) {
        ServerPlayer p = player(h);
        Mob one = vindicator(h, 0.5, 2.5, 100), two = vindicator(h, 2.5, 2.5, 100);
        Belief despair = preach(p, "despair");
        h.assertTrue(TestKit.near(blow(one, two, 10), 10 * EverlastingCreeds.DESPAIR, 0.1) && one.hasEffect(MobEffects.SLOWNESS), "What for");
        h.assertTrue(loses(one, () -> one.hurt(p.damageSources().playerAttack(p), 10)) >= 10, "They do not despair themselves");
        h.runAfterDelay(EverlastingCreeds.STOPS_EVERY - 5, () -> h.assertFalse(Root.has(one, RootRestriction.ATTACK), "It still goes on"));
        h.runAfterDelay(EverlastingCreeds.STOPS_EVERY + 5, () -> {
            h.assertTrue(Root.has(one, RootRestriction.ATTACK) && Root.has(one, RootRestriction.MOVE) && !Root.has(p, RootRestriction.ATTACK), "It stops");
            despair.end();
        });
        h.runAfterDelay(EverlastingCreeds.STOPS_EVERY + EverlastingCreeds.STOPS + 5, () -> {                 // the last second of nothing runs out by itself
            h.assertTrue(!Root.has(one, RootRestriction.ATTACK) && TestKit.near(blow(one, two, 10), 10, 0.1), "There is a point again");
            h.succeed();
        });
    }

    /** Each friend falls once, and the others rise by it. */
    private static void martyrdom(GameTestHelper h) {
        ServerPlayer p = player(h);
        Mob foe = vindicator(h, 0.5, 2.5, 100);
        Wolf first = EverlastingOratoryGameTests.wolf(h, p, 1.5, 2.5), second = EverlastingOratoryGameTests.wolf(h, p, 2.5, 2.5);
        second.setHealth(1);
        p.setHealth(1);
        preach(p, "martyrdom");
        Spells.strike(foe, first, 1000);
        h.assertTrue(first.isAlive() && TestKit.near(first.getHealth(), first.getMaxHealth() * EverlastingCreeds.RISES, 0.5), "It stands again: " + first.getHealth());
        h.assertTrue(second.getHealth() >= 1 + second.getMaxHealth() * EverlastingCreeds.HEALS - 0.5 && p.getHealth() >= 1 + p.getMaxHealth() * EverlastingCreeds.HEALS - 0.5,
                "And the others are better for it: " + second.getHealth() + ", " + p.getHealth());
        h.runAfterDelay(Creed.SAVED_GRACE + 2, () -> {
            Spells.strike(foe, first, 1000);
            h.assertFalse(first.isAlive(), "Once, not twice");
            Spells.strike(foe, second, 1000);
            h.assertTrue(second.isAlive(), "The other one rises too");
            preach(p, "martyrdom");
            Spells.strike(p, foe, 10000);
            h.assertFalse(foe.isAlive(), "Not for the others");
        });
        h.runAfterDelay(2 * (Creed.SAVED_GRACE + 2), () -> {
            Spells.strike(p, second, 1000);
            second.hurtServer(h.getLevel(), h.getLevel().damageSources().generic(), 1000);
            h.assertFalse(second.isAlive(), "Preached anew, it does not rise again so soon");
            h.succeed();
        });
    }

    /** What a sentence does, whom the end takes, and that only one door stands open. In an environment of its own: 64 blocks. */
    private static void ravings(GameTestHelper h) {
        ServerPlayer p = player(h);
        ServerLevel sl = h.getLevel();
        Mob one = vindicator(h, 0.5, 2.5, 140), boss = vindicator(h, 2.5, 2.5, 1000), rest = vindicator(h, 2.5, 0.5, 1000);
        Mob cow = EverlastingOratoryGameTests.mob(h, EntityTypes.COW, 1.5, 2.5, 100);
        h.assertTrue(EverlastingRaving.RAVINGS_COST <= Spells.maxSpiritualityOf(p), "They can pay for it");
        h.assertTrue(Everlasting.THE_VOICE.cast(p, Everlasting.THE_VOICE.entry("the_inextinguishable_ravings")) == AbilityWheel.Result.DONE && EverlastingRaving.sentencesLeft(p) == EverlastingRaving.SENTENCES, "The door");
        h.assertTrue(EverlastingRaving.theInextinguishableRavings(p, sl) == AbilityWheel.Result.REFUSED && EverlastingRaving.ticks(EverlastingRaving.SENTENCES) == 400, "One door, 20 seconds");
        Everlasting.clearState(p);
        h.assertFalse(EverlastingRaving.isSpeaking(p), "Shut");
        h.assertTrue(EverlastingRaving.speak(p, sl, 2, HERE, 0), "Two sentences");
        h.runAfterDelay(EverlastingRaving.OPENS - 5, () -> h.assertTrue(one.getHealth() == 140, "It has only opened"));
        h.runAfterDelay(EverlastingRaving.OPENS + 3, () -> {
            h.assertTrue(TestKit.near(140 - one.getHealth(), 40 * 1.5, 1), "The first sentence, with all their Ravings: " + (140 - one.getHealth()));
            h.assertTrue(Resonance.of(p, one) >= 24 && EverlastingSecrets.in(one, p).size() == 1, "And what it leaves: " + Resonance.of(p, one));
            h.assertTrue(cow.getHealth() == 100, "It does not talk to cows");
            one.setHealth(140);                                                     // or its two Secrets may be the end of it before the last word
        });
        int end = EverlastingRaving.ticks(2);
        float[] before = {0, 0};
        h.runAfterDelay(end - 3, () -> {
            h.assertTrue(EverlastingRaving.isSpeaking(p) && EverlastingRaving.sentencesLeft(p) == 0 && EverlastingSecrets.in(boss, p).size() == 2, "Two are said");
            for (Mob mob : List.of(one, boss)) {
                mob.setHealth(mob.getMaxHealth() * 0.3f);
                Resonance.set(p, mob, 100);
            }
            Resonance.set(p, rest, 0);
            before[0] = boss.getHealth();
            before[1] = rest.getHealth();
        });
        h.runAfterDelay(end + 3, () -> {
            h.assertFalse(one.isAlive() || EverlastingRaving.isSpeaking(p), "It ends: " + one.getHealth() + ", Resonance " + Resonance.of(p, one));
            float boss10 = before[0] - boss.getHealth(), all = before[1] - rest.getHealth();
            h.assertTrue(boss.isAlive() && boss10 >= 99 && boss10 < 150, "A boss a tenth: " + boss10);
            h.assertTrue(all >= 150 * 1.5 - 1 && all < 300, "The rest all of it: " + all);
            h.succeed();
        });
    }

    /** A mob posts itself to you; and a mob that calls the door loses the thread when it is hit hard. */
    private static void mobs(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        Mob target = EverlastingOratoryGameTests.mob(h, EntityTypes.COW, 2.5, 2.5, 140);
        Mob mob = EverlastingOratoryGameTests.beyonder(h, Everlasting.EVERLASTING, target);
        h.addCleanup(ok -> EverlastingRaving.clear(mob));
        MobAbility letter = ability("sealed_letter"), ravings = ability("the_inextinguishable_ravings");
        mob.setHealth(mob.getMaxHealth());
        h.assertFalse(ravings.when().test(mob, target, sl), "Not while it is well");
        mob.setHealth(mob.getMaxHealth() * 0.6f);
        h.assertTrue(ravings.when().test(mob, target, sl) && ravings.cast().run(mob, target, sl), "It asks whether you hear the door");
        h.assertFalse(EverlastingRaving.isSpeaking(mob), "Three seconds");
        h.runAfterDelay(EverlastingHigherMobs.CALLS + 2, () -> {
            h.assertTrue(EverlastingRaving.sentencesLeft(mob) == EverlastingHigherMobs.RAVES && target.getHealth() == 140, "The door is open");
            int left = EverlastingHigherMobs.RAVES;
            for (int i = 0; i < 100 && EverlastingRaving.isSpeaking(mob); i++) {
                mob.setHealth(mob.getMaxHealth());
                Spells.strike(target, mob, mob.getMaxHealth() * 0.11f);
                h.assertTrue(EverlastingRaving.sentencesLeft(mob) >= left - 1, "One at a time");
                left = EverlastingRaving.sentencesLeft(mob);
            }
            h.assertFalse(EverlastingRaving.isSpeaking(mob), "It has lost the thread");
            h.assertTrue(letter.cast().run(mob, target, sl), "Then it writes");
        });
        h.runAfterDelay(EverlastingHigherMobs.CALLS + 2 + EverlastingHigherMobs.POSTS + 30, () -> {
            h.assertTrue(target.getHealth() <= 100 && !EverlastingLetters.isMail(mob) && mob.isAlive(), "Delivered: " + target.getHealth());
            h.succeed();
        });
    }

    private static MobAbility ability(String entry) {
        return MobAbilities.of(Everlasting.PATHWAY).stream().filter(one -> one.entry().equals(entry)).findFirst().orElseThrow();
    }
}
