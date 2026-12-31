package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Friends;
import net.lukario.circleofinevitability.combat.KeptPlaces;
import net.lukario.circleofinevitability.combat.Seclusion;
import net.lukario.circleofinevitability.combat.SightLimit;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Wounds;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Tempo;
import net.lukario.circleofinevitability.combat.TestKit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolKeysGameTests.*;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolShapesGameTests.strikes;

/** Key 7, History. */
public final class FoolHistoryGameTests {

    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);

    static {
        test("yesterday", FoolHistoryGameTests::yesterday);
        test("yesterday_day", FoolHistoryGameTests::yesterdayDay);
        test("yesterday_friend", FoolHistoryGameTests::yesterdayFriend);
        test("yesterday_free", FoolHistoryGameTests::yesterdayFree);
        test("tomorrow", FoolHistoryGameTests::tomorrow);
        test("wounds", FoolHistoryGameTests::wounds);
        test("wounds_most", FoolHistoryGameTests::woundsMost);
        test("wounds_remember", FoolHistoryGameTests::woundsRemember);
        test("wounds_given", FoolHistoryGameTests::woundsGiven);
        test("wounds_healed", FoolHistoryGameTests::woundsHealed);
        test("fog", FoolHistoryGameTests::fog);
        test("fog_ends", FoolHistoryGameTests::fogEnds);
        test("fog_teleport", FoolHistoryGameTests::fogTeleport);
        test("fog_dead", FoolHistoryGameTests::fogDead);
        test("hide", FoolHistoryGameTests::hide);
        test("hide_followed", FoolHistoryGameTests::hideFollowed);
        test("hide_falls_out", FoolHistoryGameTests::hideFallsOut);
        test("hide_elsewhere", FoolHistoryGameTests::hideElsewhere);
        test("hide_leaves", FoolHistoryGameTests::hideLeaves);
        test("call_creature", FoolHistoryGameTests::callCreature);
        test("call_goes_back", FoolHistoryGameTests::callGoesBack);
        test("call_thing", FoolHistoryGameTests::callThing);
        test("call_friend", FoolHistoryGameTests::callFriend);
        test("call_yourself", FoolHistoryGameTests::callYourself);
        test("call_stronger", FoolHistoryGameTests::callStronger);
        test("call_most", FoolHistoryGameTests::callMost);
        test("call_puppet", FoolHistoryGameTests::callPuppet);
        test("call_question", FoolHistoryGameTests::callQuestion);
        test("call_stays", FoolHistoryGameTests::callStays);
        test("hall", FoolHistoryGameTests::hall);
        test("battlefield", FoolHistoryGameTests::battlefield);
        test("sea", FoolHistoryGameTests::sea);
        test("silver", FoolHistoryGameTests::silver);
        test("harbour", FoolHistoryGameTests::harbour);
        test("own", FoolHistoryGameTests::own);
        test("two_scenes", FoolHistoryGameTests::twoScenes);
        test("mob", FoolHistoryGameTests::mobCasts);
        test("mob_bosses", FoolHistoryGameTests::mobBosses);
    }

    private static void test(String name, Consumer<GameTestHelper> what) {
        FUNCTIONS.register("fool_pathway_history_" + name, () -> h -> {
            FogAndFrost.radius = FogAndFrost.village = 8;
            Scenes.radius = 7;
            what.accept(h);
        });
    }

    private FoolHistoryGameTests() {}

    private static ServerPlayer scholar(GameTestHelper h, int sequence) {
        ServerPlayer p = player(h, sequence);
        h.addCleanup(ok -> {
            HideInTheFog.forget(p);
            FogAndFrost.forget(p);
            Scenes.forget(p);
            CallItUp.forget(p);
            Yesterday.forget(p);
        });
        return p;
    }

    /** Somebody a player knows, chosen as the next one to call. */
    private static Acquaintances.Known knows(GameTestHelper h, ServerPlayer p, Mob mob) {
        Acquaintances.Known known = Acquaintances.slain(p, mob);
        h.assertTrue(known != null, "it is remembered");
        CallItUp.next(p, known);
        mob.discard();
        return known;
    }

    // ---------- Borrow from Yesterday ----------

    private static void yesterday(GameTestHelper h) {
        ServerPlayer p = scholar(h, 3);
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 400));
        float before = Yesterday.strikes(p);
        done(h, p, "borrow_from_yesterday");
        h.runAfterDelay(20, () -> {
            near(h, p.getAbsorptionAmount(), p.getMaxHealth(), "their full health on top of yours");
            near(h, Yesterday.strikes(p) / before, 1.3, "30% more");
            p.addEffect(new MobEffectInstance(MobEffects.WITHER, 400));
            h.assertTrue(!p.hasEffect(MobEffects.POISON) && !p.hasEffect(MobEffects.WITHER), "nothing bad sticks to you");
            p.addEffect(new MobEffectInstance(MobEffects.SPEED, 40));
            h.assertTrue(p.hasEffect(MobEffects.SPEED), "what is good does");
        });
        h.runAfterDelay(16 + 600 + 20, () -> {
            h.assertTrue(!Yesterday.is(p) && p.getAbsorptionAmount() <= 0, "and it is given back: " + p.getAbsorptionAmount());
            h.succeed();
        });
    }

    private static void yesterdayDay(GameTestHelper h) {
        ServerPlayer p = scholar(h, 3);
        for (int i = 0; i < 10; i++) done(h, p, "borrow_from_yesterday");
        h.assertTrue(cast(p, "borrow_from_yesterday") == AbilityWheel.Result.REFUSED, "ten times a day");
        SoulCore.setSequence(p, 2);
        h.assertTrue(Yesterday.left(p) == 2, "and twelve at Sequence 2");
        h.succeed();
    }

    private static void yesterdayFriend(GameTestHelper h) {
        ServerPlayer p = scholar(h, 2), friend = someone(h, 1.5, 6.5);
        Friends.add(p, friend.getUUID(), "friend", true);
        done(h, p, "borrow_from_yesterday");
        h.runAfterDelay(20, () -> {
            near(h, friend.getAbsorptionAmount(), 100, "they borrow from their own");
            h.assertTrue(!Yesterday.is(p), "and not you");
            Yesterday.forget(friend);
            h.succeed();
        });
    }

    private static void yesterdayFree(GameTestHelper h) {
        ServerPlayer p = scholar(h, 1);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 6.5, 1000);
        done(h, p, "old_wounds");
        done(h, p, "borrow_from_yesterday");
        var key = FoolPathway.HISTORY_KEY;
        h.assertTrue(key.entry("old_wounds").costFor(p, 1) == 0, "what you have already used today is free");
        h.assertTrue(key.entry("fog_and_frost").costFor(p, 1) > 0, "anything else is not");
        done(h, p, "old_wounds");
        h.assertTrue(key.entry("old_wounds").costFor(p, 1) == 18000, "once: " + key.entry("old_wounds").costFor(p, 1));
        h.assertTrue(mob.isAlive(), "it stands there");
        h.succeed();
    }

    private static void tomorrow(GameTestHelper h) {
        ServerPlayer p = scholar(h, 0);
        Kept.choose(p, "borrow_from_yesterday", "tomorrow");
        done(h, p, "borrow_from_yesterday");
        h.runAfterDelay(20, () -> {
            near(h, p.getAbsorptionAmount(), p.getMaxHealth() * 2, "twice as much");
            near(h, Yesterday.strikes(p), 1.6, "of everything");
            h.assertTrue(!Yesterday.isLess(p), "today you have all you had");
            var kept = Kept.of(p);
            kept.putLong("fool_less_on", kept.getLongOr("fool_less_on", 0) - 1);
            float had = p.getMaxHealth();
            h.runAfterDelay(25, () -> {
                near(h, p.getMaxHealth(), had * .9, "and tomorrow a tenth less");
                h.succeed();
            });
        });
    }

    // ---------- Old Wounds ----------

    private static void wounds(GameTestHelper h) {
        ServerPlayer p = scholar(h, 3);
        Mob mob = mob(h, 1.5, 6.5), other = mob(h, 4.5, 6.5);
        strikes(other, mob, 40);
        near(h, lost(mob), 40, "somebody else has struck it");
        near(h, Wounds.suffered(mob, 400), 40, "and that is remembered");
        done(h, p, "old_wounds");
        h.runAfterDelay(20, () -> {
            near(h, lost(mob), 40 + 45 + 12, "45 and 30% of what it has suffered");
            h.assertTrue(lost(other) == 0, "only this one: " + lost(other));
            h.succeed();
        });
    }

    private static void woundsMost(GameTestHelper h) {
        ServerPlayer p = scholar(h, 3);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 6.5, 1000);
        strikes(p, mob, 600);
        near(h, OldWounds.opensFor(mob, 3), 90, "never more than twice the first number");
        mob.setHealth(1000);
        near(h, OldWounds.opensFor(mob, 3), 0, "what has healed does not open");
        h.succeed();
    }

    private static void woundsRemember(GameTestHelper h) {
        ServerPlayer p = scholar(h, 2);
        Mob mob = mob(h, 1.5, 6.5);
        mob.hurtServer(p.level(), p.level().damageSources().fall(), 3);
        mob.invulnerableTime = 0;
        mob.hurtServer(p.level(), p.level().damageSources().onFire(), 3);
        h.assertTrue(Wounds.kinds(mob, 100).containsAll(List.of(Wounds.Kind.FALL, Wounds.Kind.BURN)), "a fall and a fire: " + Wounds.kinds(mob, 100));
        done(h, p, "old_wounds");
        h.runAfterDelay(18, () -> {
            h.assertTrue(mob.isOnFire(), "it burns again");
            h.assertTrue(Tempo.of(mob) < .5, "and the leg is broken again");
            h.succeed();
        });
    }

    private static void woundsGiven(GameTestHelper h) {
        ServerPlayer p = scholar(h, 1);
        Mob mob = mob(h, 1.5, 6.5), other = mob(h, 4.5, 6.5);
        strikes(p, other, 100);
        done(h, p, "old_wounds");
        h.runAfterDelay(20, () -> {
            near(h, lost(mob), 83 + 44, "the wounds of the other one open on it");
            h.succeed();
        });
    }

    private static void woundsHealed(GameTestHelper h) {
        ServerPlayer p = scholar(h, 0);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 6.5, 1000);
        strikes(p, mob, 100);
        mob.setHealth(1000);
        near(h, OldWounds.opensFor(mob, 0), 55, "what has healed opens too");
        h.succeed();
    }

    // ---------- Fog and Frost ----------

    private static void fog(GameTestHelper h) {
        ServerPlayer p = scholar(h, 3), other = someone(h, 3.5, 4.5);
        Mob mob = mob(h, 1.5, 6.5), out = mob(h, 1.5, 17.5);
        FiveEyes.shut(p, mob, 2);
        done(h, p, "fog_and_frost");
        h.runAfterDelay(150, () -> {
            h.assertTrue(lost(mob) >= 15 && lost(mob) <= 24, "3 health a second: " + lost(mob));
            near(h, Tempo.of(mob), .67, "a third slower");
            h.assertTrue(lost(out) == 0, "not out there");
            h.assertTrue(FiveEyes.of(mob) >= 2, "no eye opens: " + FiveEyes.of(mob));
            h.assertTrue(SightLimit.of(other) <= 3 && SightLimit.of(p) > 100, "nobody but you sees");
            Lies.Lie lie = Lies.of(p, p.level(), at(h, 3.5, 6.5), "test").put();
            h.runAfterDelay(15, () -> {
                h.assertTrue(lie.isTrueFor(mob), "every Lie is believed on sight");
                h.succeed();
            });
        });
    }

    private static void fogEnds(GameTestHelper h) {
        ServerPlayer p = scholar(h, 3);
        done(h, p, "fog_and_frost");
        h.runAfterDelay(20, () -> h.assertTrue(FogAndFrost.stands(p), "it lies there"));
        h.runAfterDelay(600 + 30, () -> {
            h.assertTrue(!FogAndFrost.stands(p), "for 30 seconds");
            h.succeed();
        });
    }

    private static void fogTeleport(GameTestHelper h) {
        ServerPlayer p = scholar(h, 1);
        Mob mob = mob(h, 1.5, 6.5);
        done(h, p, "fog_and_frost");
        h.runAfterDelay(30, () -> {
            Teleport.of(mob).go(p.level(), at(h, 1.5, 18.5));
            h.assertTrue(mob.distanceTo(p) <= 9.5, "whoever teleports out of the fog comes out in it: " + mob.distanceTo(p));
            Vec3 there = FogAndFrost.blinks(mob, at(h, 1.5, 18.5));
            h.assertTrue(there != null && there.distanceTo(p.position()) <= 9.5, "an Enderman too");
            h.assertTrue(FogAndFrost.blinks(p, at(h, 1.5, 18.5)) == null, "you go where you like");
            h.succeed();
        });
    }

    private static void fogDead(GameTestHelper h) {
        ServerPlayer p = scholar(h, 0);
        Mob mob = mob(h, EntityTypes.HUSK, 1.5, 6.5, 20);
        done(h, p, "fog_and_frost");
        h.runAfterDelay(30, () -> {
            mob.setHealth(1);
            mob.kill(p.level());
            done(h, p, "call_it_up");
            h.runAfterDelay(25, () -> {
                h.assertTrue(CallItUp.of(p).size() == 1 && CallItUp.of(p).getFirst().getType() == EntityTypes.HUSK, "whoever dies in it can be called up at once");
                h.succeed();
            });
        });
    }

    // ---------- Hide in the Fog ----------

    private static void hide(GameTestHelper h) {
        ServerPlayer p = scholar(h, 2);
        Mob mob = mob(h, 1.5, 4.5);
        Vec3 at = p.position();
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 4000));
        done(h, p, "hide_in_the_fog");
        h.runAfterDelay(20, () -> {
            h.assertTrue(HideInTheFog.is(p) && Seclusion.isApart(mob, p), "nobody sees you");
            strikes(mob, p, 10);
            p.hurtServer(p.level(), p.level().damageSources().lava(), 10);
            h.assertTrue(lost(p) == 0, "and nobody reaches you: " + lost(p));
            h.assertTrue(!p.hasEffect(MobEffects.WEAKNESS), "curses lose you in there");
            h.assertTrue(cast(p, "old_wounds") == AbilityWheel.Result.REFUSED, "you cannot strike from there");
            float had = SoulCore.getSpirituality(p);
            h.runAfterDelay(45, () -> {
                h.assertTrue(had - SoulCore.getSpirituality(p) >= 900, "it costs every second: " + (had - SoulCore.getSpirituality(p)));
                h.assertTrue(cast(p, "hide_in_the_fog") == AbilityWheel.Result.FREE && !HideInTheFog.is(p), "one more press");
                h.assertTrue(p.position().distanceTo(at) < .1 && !Seclusion.isApart(mob, p), "and you stand where you went in");
                h.succeed();
            });
        });
    }

    private static void hideFollowed(GameTestHelper h) {
        ServerPlayer p = scholar(h, 3), other = someone(h, 3.5, 4.5);
        SoulCore.setPathway(other, FoolPathway.PATHWAY);
        SoulCore.setSequence(other, 3);
        done(h, p, "hide_in_the_fog");
        h.runAfterDelay(20, () -> {
            h.assertTrue(!HideInTheFog.unreachable(other, p) && !Seclusion.isApart(other, p), "another Scholar of Yore can follow you");
            SoulCore.setSequence(other, 4);
            h.assertTrue(HideInTheFog.unreachable(other, p), "nobody else can");
            SoulCore.setSequence(other, 3);
            cast(p, "hide_in_the_fog");
            Kept.choose(p, "hide_in_the_fog", HistoryFx.Depth.OLDEST_HOUSE.id);
            done(h, p, "hide_in_the_fog");
            h.runAfterDelay(20, () -> {
                h.assertTrue(HideInTheFog.unreachable(other, p), "they do not know this piece of history");
                h.succeed();
            });
        });
    }

    private static void hideFallsOut(GameTestHelper h) {
        ServerPlayer p = scholar(h, 3);
        done(h, p, "hide_in_the_fog");
        h.runAfterDelay(15, () -> SoulCore.setSpirituality(p, 10));
        h.runAfterDelay(45, () -> {
            h.assertTrue(!HideInTheFog.is(p), "it lets go of you");
            h.assertTrue(p.getHealth() <= p.getMaxHealth() / 2 + 1, "with half of your health: " + p.getHealth());
            h.succeed();
        });
    }

    private static void hideElsewhere(GameTestHelper h) {
        ServerPlayer p = scholar(h, 1);
        Vec3 at = p.position();
        done(h, p, "hide_in_the_fog");
        h.runAfterDelay(20, () -> {
            look(p, 0, 12);
            cast(p, "hide_in_the_fog");
            h.assertTrue(p.position().distanceTo(at) > 4, "where you look: " + p.position().distanceTo(at));
            h.succeed();
        });
    }

    private static void hideLeaves(GameTestHelper h) {
        ServerPlayer p = scholar(h, 0);
        Mob mob = mob(h, 1.5, 6.5);
        Kept.choose(p, "hide_in_the_fog", HideInTheFog.LEAVE);
        done(h, p, "hide_in_the_fog");
        h.runAfterDelay(25, () -> h.assertTrue(Exile.isExiled(mob) && !HideInTheFog.is(p), "it is in there, and you are not"));
        h.runAfterDelay(16 + 200 + 15, () -> {
            h.assertTrue(!Exile.isExiled(mob) && mob.isAlive(), "ten seconds");
            h.succeed();
        });
    }

    // ---------- Call It Up ----------

    private static void callCreature(GameTestHelper h) {
        ServerPlayer p = scholar(h, 3);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 6.5, 77), enemy = mob(h, 1.5, 9.5);
        mob.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
        BeyonderMobs.make(mob, "Fool", 7);
        TestKit.health(mob, 30, 30);
        float health = mob.getMaxHealth();
        mob.setHealth(1);
        strikes(p, mob, 100);
        h.assertTrue(!Acquaintances.of(p, CallItUp.What.CREATURE).isEmpty(), "whom you have killed you know");
        CallItUp.next(p, Acquaintances.of(p, CallItUp.What.CREATURE).getFirst());
        done(h, p, "call_it_up");
        h.runAfterDelay(25, () -> {
            h.assertTrue(CallItUp.of(p).size() == 1, "it is here");
            Mob here = CallItUp.of(p).getFirst();
            near(h, here.getMaxHealth(), health, "as strong as it was then");
            h.assertTrue(here.getMainHandItem().is(Items.IRON_AXE) && FoolPathway.isFool(here, 7), "with what it had: " + here.getMainHandItem());
            h.assertTrue(Marionette.isMarionetteOf(here, p) && Lies.is(here) != null, "on your side, and a Lie");
            for (ItemEntity one : p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(16))) one.discard();                          // what the real one left
            strikes(enemy, here, 1);
            h.assertTrue(Lies.is(here).isTrueFor(enemy), "believed when it is struck");
            for (int i = 0; i < 20 && here.isAlive(); i++) strikes(enemy, here, 500);
            h.runAfterDelay(3, () -> {
                h.assertTrue(CallItUp.of(p).isEmpty(), "gone");
                h.assertTrue(p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(12), one -> one.getItem().is(Items.IRON_AXE)).isEmpty(), "and it leaves nothing");
                h.succeed();
            });
        });
    }

    private static void callGoesBack(GameTestHelper h) {
        ServerPlayer p = scholar(h, 3);
        Acquaintances.Known known = knows(h, p, mob(h, EntityTypes.HUSK, 1.5, 6.5, 20));
        int time = CallItUp.time(p, known);
        for (int i = 0; i < 100; i++) Acquaintances.meets(p, "minecraft:husk");
        h.assertTrue(CallItUp.time(p, known) == time * 2 || CallItUp.time(p, known) == 4800, "the better you know it: " + time + ", " + CallItUp.time(p, known));
        CallItUp.calls(p, p.level(), known, at(h, 1.5, 6.5), 60);
        h.runAfterDelay(25, () -> h.assertTrue(CallItUp.of(p).size() == 1, "here"));
        h.runAfterDelay(20 + 60 + 15, () -> {
            h.assertTrue(CallItUp.of(p).isEmpty() && p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(12), CallItUp::is).isEmpty(), "and back in the fog");
            h.succeed();
        });
    }

    private static void callThing(GameTestHelper h) {
        ServerPlayer p = scholar(h, 3);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(p.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), 5);
        sword.setDamageValue(100);
        p.setItemInHand(InteractionHand.MAIN_HAND, sword);
        Acquaintances.held(p);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
        Acquaintances.held(p);
        p.getInventory().clearContent();
        List<Acquaintances.Known> all = Acquaintances.of(p, CallItUp.What.THING);
        h.assertTrue(all.size() == 1, "a sword, and no bread: " + all.size());
        CallItUp.next(p, all.getFirst());
        done(h, p, "call_it_up");
        h.runAfterDelay(25, () -> {
            ItemStack back = p.getInventory().getNonEquipmentItems().stream().filter(one -> one.is(Items.DIAMOND_SWORD)).findFirst().orElse(ItemStack.EMPTY);
            h.assertTrue(back.isEnchanted() && SleightOfHand.isLent(back) && !back.isDamaged(), "with all its enchantments, for five minutes: " + back);
            h.assertTrue(!Acquaintances.canComeBack(new ItemStack(net.lukario.circleofinevitability.item.ModItems.FOOL.get())), "nothing of a uniqueness");
            h.succeed();
        });
    }

    private static void callFriend(GameTestHelper h) {
        ServerPlayer p = scholar(h, 3), friend = someone(h, 4.5, 4.5);
        Friends.add(p, friend.getUUID(), "friend", true);
        SoulCore.setPathway(friend, "Darkness");
        SoulCore.setSequence(friend, 5);
        Acquaintances.Known known = Acquaintances.person(CallItUp.What.FRIEND, friend, friend.getStringUUID());
        Acquaintances.remember(p, known);
        CallItUp.next(p, known);
        done(h, p, "call_it_up");
        h.runAfterDelay(25, () -> {
            Mob here = CallItUp.of(p).getFirst();
            near(h, here.getMaxHealth(), 100, "as strong as when you last saw them");
            h.assertTrue("Darkness".equals(BeyonderMobs.pathway(here)) && BeyonderMobs.sequence(here) == 5, "with their abilities");
            h.assertTrue(net.lukario.circleofinevitability.combat.Guise.of(here) != null, "and their face");
            h.succeed();
        });
    }

    private static void callYourself(GameTestHelper h) {
        ServerPlayer p = scholar(h, 3);
        Kept.choose(p, "call_it_up", "yourself:");
        done(h, p, "call_it_up");
        Mob enemy = mob(h, 1.5, 9.5);
        h.runAfterDelay(25, () -> {
            Mob here = CallItUp.of(p).getFirst();
            h.assertTrue(FoolPathway.isFool(here, 3), "it has the abilities you had");
            for (int i = 0; i < 20 && here.isAlive(); i++) strikes(enemy, here, i < 3 ? 1 : 1000);                       // (it knows a few ways not to be hit)
            h.assertTrue(!here.isAlive(), "it can be killed");
            h.assertTrue(Kept.of(p).getIntOr(CallItUp.SELF_KILLED, 0) == 1, "somebody who believed it has killed it");
            h.succeed();
        });
    }

    private static void callStronger(GameTestHelper h) {
        ServerPlayer p = scholar(h, 3);
        Mob boss = mob(h, EntityTypes.RAVAGER, 1.5, 7.5, 600);
        boss.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(600);
        strikes(p, boss, 1);
        List<Acquaintances.Known> all = Acquaintances.of(p, CallItUp.What.STRONGER);
        h.assertTrue(all.size() == 1 && all.getFirst().isBoss(), "whom you have fought and who is stronger: " + all.size());
        boss.discard();
        CallItUp.next(p, all.getFirst());
        done(h, p, "call_it_up");
        h.runAfterDelay(25, () -> {
            Mob here = CallItUp.of(p).getFirst();
            near(h, here.getMaxHealth(), 200, "a third of their strength");
            near(h, CallItUp.strikes(here), 1 / 3., "in their blows too");
            h.assertTrue(cast(p, "call_it_up") == AbilityWheel.Result.REFUSED, "one of the strong ones at a time");
            h.succeed();
        });
    }

    private static void callMost(GameTestHelper h) {
        ServerPlayer p = scholar(h, 3);
        knows(h, p, mob(h, EntityTypes.HUSK, 1.5, 6.5, 20));
        for (int i = 0; i < 3; i++) h.runAfterDelay(1 + i * 24, () -> done(h, p, "call_it_up"));
        h.runAfterDelay(80, () -> {
            h.assertTrue(CallItUp.of(p).size() == 3, "three: " + CallItUp.of(p).size());
            h.assertTrue(cast(p, "call_it_up") == AbilityWheel.Result.REFUSED, "and no more");
            SoulCore.setSequence(p, 2);
            done(h, p, "call_it_up");
            h.succeed();
        });
    }

    private static void callPuppet(GameTestHelper h) {
        ServerPlayer p = scholar(h, 3);
        knows(h, p, mob(h, EntityTypes.HUSK, 1.5, 6.5, 20));
        done(h, p, "call_it_up");
        h.runAfterDelay(25, () -> {
            Mob here = CallItUp.of(p).getFirst();
            h.assertTrue(Puppets.takes(p, here) && Puppets.isOf(here, p), "it can become your puppet");
            h.runAfterDelay(10, () -> {
                h.assertTrue(here.isAlive() && !here.isRemoved() && CallItUp.of(p).isEmpty() && Lies.is(here) == null, "and then it stays");
                Puppets.letsGo(here);
                h.succeed();
            });
        });
    }

    private static void callQuestion(GameTestHelper h) {
        ServerPlayer p = scholar(h, 1);
        knows(h, p, mob(h, EntityTypes.HUSK, 1.5, 6.5, 20));
        done(h, p, "call_it_up");
        h.runAfterDelay(25, () -> {
            Mob here = CallItUp.of(p).getFirst();
            h.assertTrue(CallItUp.touches(p, here), "it answers");
            for (var question : CallItUp.QUESTIONS.values()) h.assertTrue(!question.says(p, here, p.level()).isBlank(), "every question");
            h.assertTrue(CallItUp.answers(p, here, CallItUp.QUESTIONS.keySet().iterator().next()) && !CallItUp.touches(p, here), "once");
            h.succeed();
        });
    }

    private static void callStays(GameTestHelper h) {
        ServerPlayer p = scholar(h, 0);
        Wolf dog = h.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(1.5, 1, 6.5));
        dog.tame(p);
        dog.setCustomName(Component.literal("Rex"));
        dog.kill(p.level());
        List<Acquaintances.Known> all = Acquaintances.of(p, CallItUp.What.CREATURE);
        h.assertTrue(all.size() == 1 && all.getFirst().name().equals("Rex"), "a dog that you have lost: " + all.size());
        CallItUp.next(p, all.getFirst());
        look(p, 0, 30);
        done(h, p, "call_it_up");
        h.runAfterDelay(25, () -> {
            Mob here = CallItUp.of(p).getFirst();
            here.setPos(at(h, 1.5, 4.5));
            here.setNoAi(true);
            net.lukario.circleofinevitability.combat.Spells.faceNow(p, here.getEyePosition());
            SoulCore.setSpirituality(p, 1000000);
            float had = SoulCore.getSpirituality(p);
            h.assertTrue(cast(p, "call_it_up") == AbilityWheel.Result.FREE, "look at it, and once more");
            h.assertTrue(had - SoulCore.getSpirituality(p) >= 50000, "for 60000: " + (had - SoulCore.getSpirituality(p)));
            h.runAfterDelay(10, () -> {
                h.assertTrue(here.isAlive() && !here.isRemoved() && !CallItUp.is(here) && !Marionette.isMarionette(here), "it has come home");
                h.assertTrue(here instanceof Wolf wolf && wolf.isTame() && wolf.isOwnedBy(p), "and it is yours");
                here.discard();
                h.succeed();
            });
        });
    }

    // ---------- A Scene from the Past ----------

    private static void comes(GameTestHelper h, ServerPlayer p, HistoryFx.Scene scene) {
        Kept.choose(p, "a_scene_from_the_past", scene.id);
        done(h, p, "a_scene_from_the_past");
    }

    private static void hall(GameTestHelper h) {
        ServerPlayer p = scholar(h, 2), enemy = someone(h, 1.5, 4.5);
        SoulCore.setPathway(enemy, FoolPathway.PATHWAY);
        SoulCore.setSequence(enemy, 7);
        SoulCore.setSpirituality(enemy, 100000);
        Mob beside = mob(h, 3.5, 4.5);
        comes(h, p, HistoryFx.Scene.CONSULS);
        h.runAfterDelay(45, () -> {
            for (int i = 0; i < 4; i++) cast(enemy, "air_bullet");
            near(h, lost(beside), 60, "every second one goes wrong and hits one of its own side");
            h.succeed();
        });
    }

    private static void battlefield(GameTestHelper h) {
        ServerPlayer p = scholar(h, 2), friend = someone(h, -1.5, 3.5);
        Friends.add(p, friend.getUUID(), "friend", true);
        Mob mob = mob(h, 1.5, 5.5);
        comes(h, p, HistoryFx.Scene.BATTLEFIELD);
        h.runAfterDelay(34 + 85, () -> {
            h.assertTrue(lost(mob) == 30 || lost(mob) == 40, "10 a second: " + lost(mob));
            h.assertTrue(lost(friend) == 0 && lost(p) == 0, "but not you and your friends");
        });
        h.runAfterDelay(34 + 800 + 10, () -> {
            h.assertTrue(Scenes.of(p).isEmpty(), "40 seconds");
            h.succeed();
        });
    }

    private static void sea(GameTestHelper h) {
        ServerPlayer p = scholar(h, 2);
        for (int x = -3; x <= 6; x++) for (int z = -3; z <= 6; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        comes(h, p, HistoryFx.Scene.SEA);
        h.runAfterDelay(50, () -> {
            h.assertTrue(h.getBlockState(new BlockPos(3, 0, 3)).is(Blocks.WATER), "the sea is back");
            h.assertTrue(p.hasEffect(MobEffects.WATER_BREATHING), "and you breathe it");
            Scenes.forget(p);
        });
        h.runAfterDelay(80, () -> {
            h.assertTrue(h.getBlockState(new BlockPos(3, 0, 3)).is(Blocks.STONE), "and then the land");
            h.succeed();
        });
    }

    private static void silver(GameTestHelper h) {
        ServerPlayer p = scholar(h, 2);
        Mob mob = mob(h, 1.5, 5.5);
        h.setBlock(new BlockPos(2, 1, 5), Blocks.TORCH);
        comes(h, p, HistoryFx.Scene.SILVER);
        h.runAfterDelay(34 + 90, () -> {
            h.assertTrue(!h.getBlockState(new BlockPos(2, 1, 5)).is(Blocks.TORCH), "every light goes out");
            near(h, lost(mob), 40, "and what lives in the dark finds it");
            h.succeed();
        });
    }

    private static void harbour(GameTestHelper h) {
        ServerPlayer p = scholar(h, 2);
        Mob mob = mob(h, 1.5, 5.5), dry = mob(h, 4.5, 5.5);
        for (int x = 0; x <= 2; x++) for (int z = 4; z <= 6; z++) h.setBlock(new BlockPos(x, 9, z), Blocks.AIR);
        comes(h, p, HistoryFx.Scene.HARBOUR);
        h.runAfterDelay(34 + 115, () -> {
            h.assertTrue(lost(mob) == 50 || lost(mob) == 75, "25 every two seconds: " + lost(mob));
            h.assertTrue(lost(dry) == 0, "a roof helps");
            h.succeed();
        });
    }

    private static void own(GameTestHelper h) {
        ServerPlayer p = scholar(h, 2);
        h.assertTrue(cast(p, "a_scene_from_the_past") == AbilityWheel.Result.DONE, "another scene");
        Scenes.forget(p);
        KeptPlaces.forget(p.level().getServer(), "fool_scene/" + p.getStringUUID());
        Kept.choose(p, "a_scene_from_the_past", HistoryFx.Scene.OWN.id);
        h.assertTrue(cast(p, "a_scene_from_the_past") == AbilityWheel.Result.REFUSED, "nothing is recorded yet");
        BlockPos there = new BlockPos(3, 2, 3);
        h.setBlock(there, Blocks.GOLD_BLOCK);
        Scenes.records(p, p.level());
        h.setBlock(there, Blocks.AIR);
        done(h, p, "a_scene_from_the_past");
        h.runAfterDelay(50, () -> {
            h.assertTrue(h.getBlockState(there).is(Blocks.GOLD_BLOCK), "it stands there as it was");
            Scenes.forget(p);
            h.runAfterDelay(20, () -> {
                h.assertTrue(h.getBlockState(there).isAir(), "for a while");
                KeptPlaces.forget(p.level().getServer(), "fool_scene/" + p.getStringUUID());
                h.succeed();
            });
        });
    }

    private static void twoScenes(GameTestHelper h) {
        ServerPlayer p = scholar(h, 0);
        comes(h, p, HistoryFx.Scene.CONSULS);
        comes(h, p, HistoryFx.Scene.BATTLEFIELD);
        h.assertTrue(Scenes.of(p).size() == 2, "two at the same time");
        comes(h, p, HistoryFx.Scene.HARBOUR);
        h.assertTrue(Scenes.of(p).equals(List.of(HistoryFx.Scene.BATTLEFIELD, HistoryFx.Scene.HARBOUR)), "and no more: " + Scenes.of(p));
        h.runAfterDelay(34 + 25, () -> {
            int people = p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(12), one -> Marionette.isMarionetteOf(one, p)).size();
            h.assertTrue(people >= 4, "the people of that time are there too: " + people);
            h.succeed();
        });
    }

    // ---------- creatures ----------

    private static void mobCasts(GameTestHelper h) {
        ServerPlayer p = scholar(h, 4);
        p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        p.setHealth(1000);
        Mob mob = mob(h, 1.5, 5.5);
        BeyonderMobs.make(mob, FoolPathway.PATHWAY, 2);
        OldWounds.opens(mob, p.level(), p);
        FogAndFrost.pours(mob, p.level(), mob.position());
        Scenes.comes(mob, p.level(), HistoryFx.Scene.BATTLEFIELD, mob.position());
        Yesterday.borrows(mob, mob, p.level(), false);
        h.runAfterDelay(80, () -> {
            h.assertTrue(lost(p) > 20, "it hurts: " + lost(p));
            h.assertTrue(mob.getAbsorptionAmount() > 100, "and it has another life: " + mob.getAbsorptionAmount());
            mob.kill(p.level());
            h.runAfterDelay(5, () -> {
                h.assertTrue(!FogAndFrost.stands(mob) && Scenes.of(mob).isEmpty(), "all of it goes with it");
                h.succeed();
            });
        });
    }

    private static void mobBosses(GameTestHelper h) {
        ServerPlayer p = scholar(h, 9);
        p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        p.setHealth(1000);
        Mob mob = mob(h, 1.5, 8.5), boss = mob(h, EntityTypes.RAVAGER, 3.5, 5.5, 200);
        BeyonderMobs.make(mob, FoolPathway.PATHWAY, 3);
        h.assertTrue(!CallItUp.against(mob, p, p.level()), "you have killed nobody yet");
        boss.setHealth(1);
        strikes(p, boss, 100);
        h.assertTrue(!boss.isAlive() && Acquaintances.bosses(p).size() == 1, "a boss");
        h.assertTrue(CallItUp.against(mob, p, p.level()), "it comes back");
        h.runAfterDelay(30, () -> {
            h.assertTrue(CallItUp.of(mob).size() == 1 && CallItUp.of(mob).getFirst().getType() == EntityTypes.RAVAGER, "all gray");
            LivingEntity gray = CallItUp.of(mob).getFirst();
            h.assertTrue(CallItUp.strikes(gray) < .4, "with a third of its strength");
            CallItUp.forget(mob);
            h.succeed();
        });
    }
}
