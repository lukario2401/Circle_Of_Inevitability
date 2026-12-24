package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import java.util.List;
import net.lukario.circleofinevitability.combat.Friends;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.Leaning;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.ritual.RitualDeity;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/** The Mythical Forms, passives and higher mobs of the Tail Devourer Pathway, and combat/Leaning. */
public final class TailDevourerFormsGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("tail_devourer_form_shapes", () -> TailDevourerFormsGameTests::shapes);
        FUNCTIONS.register("tail_devourer_form_sea_monster", () -> TailDevourerFormsGameTests::seaMonster);
        FUNCTIONS.register("tail_devourer_form_angel", () -> TailDevourerFormsGameTests::angel);
        FUNCTIONS.register("tail_devourer_form_juices", () -> TailDevourerFormsGameTests::juices);
        FUNCTIONS.register("tail_devourer_form_ring", () -> TailDevourerFormsGameTests::ring);
        FUNCTIONS.register("tail_devourer_form_friends", () -> TailDevourerFormsGameTests::friends);
        FUNCTIONS.register("tail_devourer_passive_teeth", () -> TailDevourerFormsGameTests::teeth);
        FUNCTIONS.register("tail_devourer_passive_knife", () -> TailDevourerFormsGameTests::knife);
        FUNCTIONS.register("tail_devourer_passive_crumbs", () -> TailDevourerFormsGameTests::crumbs);
        FUNCTIONS.register("tail_devourer_passive_cleanser", () -> TailDevourerFormsGameTests::cleanser);
        FUNCTIONS.register("tail_devourer_passive_nothing_left", () -> TailDevourerFormsGameTests::nothingLeft);
        FUNCTIONS.register("tail_devourer_passive_leaning", () -> TailDevourerFormsGameTests::leaning);
        FUNCTIONS.register("tail_devourer_passive_prayer", () -> TailDevourerFormsGameTests::prayer);
        FUNCTIONS.register("tail_devourer_mob_mouth", () -> TailDevourerFormsGameTests::mouth);
        FUNCTIONS.register("tail_devourer_mob_fin", () -> TailDevourerFormsGameTests::fin);
        FUNCTIONS.register("tail_devourer_mob_vortex", () -> TailDevourerFormsGameTests::vortex);
        FUNCTIONS.register("tail_devourer_mob_courses", () -> TailDevourerFormsGameTests::courses);
    }

    private TailDevourerFormsGameTests() {}

    private static ServerPlayer player(GameTestHelper h, String pathway, int sequence, double x, double z) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.getAbilities().instabuild = false;
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(x, 1, z));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, pathway);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        p.setHealth(100);
        p.getFoodData().setFoodLevel(10);
        h.addCleanup(ok -> {
            TailDevourer.clearState(p);
            SoulCore.setPathway(p, "none");
            p.discard();
        });
        return p;
    }

    /** The great form eats everyone near it, but not a friend. */
    private static void friends(GameTestHelper h) {
        ServerPlayer p = eater(h, 2), friend = player(h, "Sun", 5, 1.5, 2);
        LivingEntity husk = mob(h, EntityTypes.HUSK, 0.5, 2);
        Friends.add(p, friend.getUUID(), "friend", true);
        List<LivingEntity> foes = TailDevourerForms.foes(p, h.getLevel(), 5);
        h.assertTrue(foes.contains(husk) && !foes.contains(friend), "Only the husk: " + foes);
        h.succeed();
    }

    private static ServerPlayer eater(GameTestHelper h, int sequence) {
        return player(h, TailDevourer.PATHWAY, sequence, 1.5, 0.5);
    }

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        return mob;
    }

    private static Mob devourer(GameTestHelper h, int sequence, double x, double z) {
        Mob mob = mob(h, EntityTypes.HUSK, x, z);
        BeyonderMobs.make(mob, TailDevourer.PATHWAY, sequence);
        mob.setHealth(mob.getMaxHealth());
        return mob;
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 0.05;
    }

    /** How much of one blow of a fist arrives. */
    private static float blow(LivingEntity by, LivingEntity victim, float amount) {
        float before = victim.getHealth();
        victim.invulnerableTime = 0;
        victim.hurtServer((ServerLevel) victim.level(), victim.damageSources().mobAttack(by), amount);
        return before - victim.getHealth();
    }

    private static float shot(GameTestHelper h, LivingEntity by, LivingEntity victim, float amount) {
        Arrow arrow = new Arrow(h.getLevel(), by, new ItemStack(Items.ARROW), null);
        arrow.setPos(by.getEyePosition());
        float before = victim.getHealth();
        victim.invulnerableTime = 0;
        victim.hurtServer(h.getLevel(), victim.damageSources().arrow(arrow, by), amount);
        arrow.discard();
        return before - victim.getHealth();
    }

    /** Each Sequence has a shape of its own, on a player and on a mob; picking it again ends it for nothing. */
    private static void shapes(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = eater(h, 4);
        for (int sequence = 4; sequence >= 0; sequence--) {
            SoulCore.setSequence(p, sequence);
            h.assertTrue(TailDevourerForms.mythicalForm(p, sl) == AbilityWheel.Result.DONE && TailDevourerForms.shapeOf(p) == sequence, "Shape of Sequence " + sequence);
            h.assertTrue(GiantForm.isGiant(p) && HiddenBody.isHidden(p) && Flight.has(p) == (sequence == 2), "Its body, and only the Angel flies: " + sequence);
            h.assertTrue(TailDevourerForms.mythicalForm(p, sl) == AbilityWheel.Result.FREE && !TailDevourerForms.isIn(p) && !GiantForm.isGiant(p) && !Flight.has(p), "And itself again");
            h.assertTrue(TailDevourerForms.description(p).contains(TailDevourerForms.SHAPES[sequence].name()), "It says so");
        }
        Mob husk = devourer(h, 3, 1.5, 2.5);
        h.assertTrue(TailDevourerForms.take(husk, sl) && TailDevourerForms.shapeOf(husk) == 3, "Mobs too");
        TailDevourerForms.end(husk);
        h.assertFalse(TailDevourerForms.isIn(husk), "And it ends");
        h.succeed();
    }

    /** Blows do half, whatever it passes is bitten, and the bar is empty after it. */
    private static void seaMonster(GameTestHelper h) {
        ServerPlayer p = eater(h, 4);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2);
        float plain = blow(husk, p, 20);
        h.assertTrue(TailDevourerForms.take(p, sl), "Taken");
        h.assertTrue(near(blow(husk, p, 20), plain / 2), "Half of " + plain);
        h.runAfterDelay(12, () -> {
            h.assertTrue(husk.getHealth() < 14 && p.getFoodData().getFoodLevel() > 10, "Bitten in passing: " + husk.getHealth());
            float health = p.getHealth();
            TailDevourerForms.end(p);
            h.assertTrue(p.getFoodData().getFoodLevel() == 0 && near(p.getHealth(), health), "Nothing left in it, and no flesh paid");
            h.succeed();
        });
    }

    /** Shots never arrive, fists do, and everyone near is drawn in. */
    private static void angel(GameTestHelper h) {
        ServerPlayer p = eater(h, 2);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        h.assertTrue(TailDevourerForms.take(p, sl), "Taken");
        h.assertTrue(near(shot(h, husk, p, 40), 0) && blow(husk, p, 40) > 0, "A shot does nothing, a fist does");
        h.succeed();
    }

    /** What no power stands behind sinks in. */
    private static void juices(GameTestHelper h) {
        ServerPlayer p = eater(h, 1);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        h.assertTrue(TailDevourerForms.take(p, sl), "Taken");
        h.assertTrue(near(blow(husk, p, 40), 0) && near(shot(h, husk, p, 40), 0), "Fists and arrows sink in");
        h.assertTrue(p.getFoodData().getFoodLevel() == 11, "And are food, once a second: " + p.getFoodData().getFoodLevel());
        p.invulnerableTime = 0;
        Spells.strike(husk, p, 40);
        h.assertTrue(p.getHealth() < 100, "An ability hurts");
        h.succeed();
    }

    /** It eats a twentieth, gives back a fifth, and takes a twentieth of everyone near. */
    private static void ring(GameTestHelper h) {
        ServerPlayer p = eater(h, 0);
        ServerLevel sl = h.getLevel();
        TailDevourerPassives.keepBody(p);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        husk.setHealth(100);
        p.setHealth(50);
        float whole = p.getMaxHealth();
        TailDevourerForms.ringCloses(p, sl);
        h.assertTrue(near(p.getHealth(), 50 + whole * 0.15), "Better than before: " + p.getHealth());
        h.assertTrue(near(husk.getHealth(), 95), "Part of the meal: " + husk.getHealth());
        p.setHealth(1);
        TailDevourerForms.ringCloses(p, sl);
        h.assertTrue(p.isAlive() && p.getHealth() > 1, "It never kills itself");
        h.succeed();
    }

    /** Bones, metals and coal, a minute each; and the hearts of its Sequence. */
    private static void teeth(GameTestHelper h) {
        ServerPlayer p = eater(h, 9);
        ServerLevel sl = h.getLevel();
        ItemStack bones = new ItemStack(Items.BONE, 2);
        h.assertFalse(TailDevourerPassives.biteHard(p, sl, bones), "Sequence 9 has no such teeth");
        TailDevourerPassives.keepBody(p);
        h.assertTrue(near(p.getMaxHealth(), 100), "And no more hearts");
        SoulCore.setSequence(p, 8);
        TailDevourerPassives.keepBody(p);
        h.assertTrue(near(p.getMaxHealth(), 104), "Two hearts");
        h.assertTrue(TailDevourerPassives.biteHard(p, sl, bones) && bones.getCount() == 1 && near(p.getMaxHealth(), 106), "A bone is a heart");
        h.assertFalse(TailDevourerPassives.biteHard(p, sl, new ItemStack(Items.DIAMOND)), "It is still chewing");
        h.runAfterDelay(15, () -> {
            float armour = p.getArmorValue(), extra = p.getAbsorptionAmount();
            h.assertTrue(TailDevourerPassives.biteHard(p, sl, new ItemStack(Items.DIAMOND)) && p.getArmorValue() == armour + 4, "4 armour");
            h.runAfterDelay(15, () -> {
                h.assertTrue(TailDevourerPassives.biteHard(p, sl, new ItemStack(Items.GOLD_INGOT)) && near(p.getAbsorptionAmount(), extra + 4), "2 extra hearts");
                h.assertFalse(TailDevourerPassives.biteHard(p, sl, new ItemStack(Items.STONE)), "Stone is stone");
                SoulCore.setSequence(p, 4);
                TailDevourerPassives.keepBody(p);
                h.assertTrue(near(p.getMaxHealth(), 114), "Four more hearts: " + p.getMaxHealth());
                h.succeed();
            });
        });
    }

    /** A fifth of the armour does not count, and food is worth a quarter more. */
    private static void knife(GameTestHelper h) {
        ServerPlayer p = eater(h, 7);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        husk.getAttribute(Attributes.ARMOR).setBaseValue(20);
        husk.setHealth(100);
        float before = blow(p, husk, 20);
        SoulCore.setSequence(p, 6);
        float after = blow(p, husk, 20);
        h.assertTrue(after > before * 1.1, "Past the armour: " + before + ", then " + after);
        TailDevourerPassives.savour(p, new ItemStack(Items.COOKED_BEEF));
        h.assertTrue(p.getFoodData().getFoodLevel() == 12, "8 points are worth 2 more");
        SoulCore.setSequence(p, 4);
        TailDevourerPassives.savour(p, new ItemStack(Items.COOKED_BEEF));
        h.assertTrue(p.getFoodData().getFoodLevel() == 12, "But not from Sequence 4");
        h.succeed();
    }

    /** Small shots are food, big ones are not. */
    private static void crumbs(GameTestHelper h) {
        ServerPlayer p = eater(h, 3);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        h.assertTrue(shot(h, husk, p, 10) > 0, "Not at Sequence 3");
        SoulCore.setSequence(p, 2);
        h.assertTrue(near(shot(h, husk, p, 10), 0) && p.getFoodData().getFoodLevel() == 11, "A crumb: " + p.getFoodData().getFoodLevel());
        h.assertTrue(shot(h, husk, p, 40) > 0 && blow(husk, p, 10) > 0, "A mouthful, and a fist");
        h.succeed();
    }

    /** Corruption, curses, poison: gone in one go. */
    private static void cleanser(GameTestHelper h) {
        ServerPlayer p = eater(h, 1);
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 600));
        SoulCore.setCorruption(p, 20);
        TailDevourerPassives.cleanser(p);
        h.assertTrue(!p.hasEffect(MobEffects.POISON) && SoulCore.getCorruption(p) == 0 && !Foulness.isFoul(p), "Clean");
        h.succeed();
    }

    /** No totem helps against a Sequence 1, and no body is left. */
    private static void nothingLeft(GameTestHelper h) {
        ServerPlayer p = eater(h, 2);
        ServerLevel sl = h.getLevel();
        Mob lucky = mob(h, EntityTypes.HUSK, 0.5, 2.5), gone = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        for (Mob one : new Mob[]{lucky, gone}) one.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        blow(p, lucky, 500);
        h.assertTrue(lucky.isAlive(), "A totem still saves from a Sequence 2");
        SoulCore.setSequence(p, 1);
        blow(p, gone, 500);
        h.runAfterDelay(3, () -> {
            h.assertFalse(gone.isAlive(), "Nothing brings it back");
            h.assertTrue(Fallen.near(sl, gone.position(), 4, 40).stream().noneMatch(body -> body.id().equals(gone.getUUID())), "Nothing is left");
            h.succeed();
        });
    }

    /** What is between them and an enemy is rolled twice. */
    private static void leaning(GameTestHelper h) {
        ServerPlayer p = eater(h, 0), other = player(h, "Sun", 5, 1.5, 2.5);
        h.assertTrue(near(Leaning.odds(0.5, p, other), 0.75) && near(Leaning.odds(0.5, other, p), 0.25) && near(Leaning.odds(0.5, other, other), 0.5), "Three quarters, a quarter, a half");
        int good = 0, bad = 0;
        for (int i = 0; i < 4000; i++) {
            if (Leaning.comes(h.getLevel().getRandom(), 0.5, p, other)) good++;
            if (Leaning.comes(h.getLevel().getRandom(), 0.5, other, p)) bad++;
        }
        h.assertTrue(good > 2800 && good < 3200 && bad > 800 && bad < 1200, "Rolled so: " + good + ", " + bad);
        SoulCore.setSequence(p, 1);
        h.assertTrue(near(Leaning.odds(0.5, p, other), 0.5), "Not at Sequence 1");
        h.succeed();
    }

    /** The Primordial Hunger can be prayed to, and a Hydra answers. */
    private static void prayer(GameTestHelper h) {
        ServerPlayer hydra = eater(h, 3), worshipper = player(h, "Sun", 9, 1.5, 2.5);
        RitualDeity hunger = h.getLevel().registryAccess().lookupOrThrow(RitualDeity.REGISTRY)
                .getValueOrThrow(ResourceKey.create(RitualDeity.REGISTRY, Identifier.fromNamespaceAndPath("circle_of_inevitability", "the_primordial_hunger")));
        h.assertTrue(hunger.rotation().size() == 4 && hunger.name().equals("The Primordial Hunger"), "It has its altar");
        worshipper.giveExperienceLevels(8);
        worshipper.addEffect(new MobEffectInstance(MobEffects.POISON, 600));
        h.assertTrue(TailDevourerPassives.answerPrayer(hydra, worshipper), "Answered");
        h.assertTrue(worshipper.experienceLevel == 3 && hydra.experienceLevel == 5 && hydra.getFoodData().getFoodLevel() == 16, "Its price");
        h.assertTrue(worshipper.getFoodData().getFoodLevel() == 20 && !worshipper.hasEffect(MobEffects.POISON), "Fed and clean");
        h.succeed();
    }

    /** What flies into an open mouth comes back; a fist lands. */
    private static void mouth(GameTestHelper h) {
        ServerPlayer p = player(h, "Sun", 9, 1.5, 0.5);
        ServerLevel sl = h.getLevel();
        Mob husk = devourer(h, 5, 1.5, 2.8);
        h.assertTrue(TailDevourerHigherMobs.openMouth(husk, p, sl), "It opens");
        float whole = husk.getHealth();
        shot(h, p, husk, 20);
        h.assertTrue(near(husk.getHealth(), whole), "Swallowed");
        h.runAfterDelay(4, () -> h.assertTrue(blow(p, husk, 5) > 0, "A fist is no morsel"));
        h.runAfterDelay(50, () -> {
            h.assertTrue(p.getHealth() < 100, "Spat back");
            h.succeed();
        });
    }

    /** A fin, a ring of teeth, then the mouth. */
    private static void fin(GameTestHelper h) {
        ServerPlayer p = player(h, "Sun", 9, 1.5, 1.5);
        ServerLevel sl = h.getLevel();
        Mob husk = devourer(h, 4, 1.5, 0.5);
        husk.setLastHurtByMob(p);                               // a mock player counts as creative: only a fight makes it an enemy
        TailDevourerHigherMobs.circle(husk, p, sl);
        h.runAfterDelay(40, () -> h.assertTrue(HiddenBody.isHidden(husk) && near(p.getHealth(), 100), "Only a fin"));
        h.runAfterDelay(TailDevourerHigherMobs.CIRCLES + TailDevourerHigherMobs.BUBBLES + 5, () -> {
            h.assertTrue(!HiddenBody.isHidden(husk) && !husk.noPhysics && p.getHealth() < 100, "Then it bites: " + p.getHealth());
            h.succeed();
        });
    }

    /** At its mouth the ordinary are gone at once, players lose a share. */
    private static void vortex(GameTestHelper h) {
        ServerPlayer p = player(h, "Sun", 9, 1.5, 1.5);
        Mob husk = devourer(h, 2, 1.5, 0.5), prey = mob(h, EntityTypes.CHICKEN, 0.5, 1.5);
        TailDevourerHigherMobs.digests(husk, prey);
        h.assertFalse(prey.isAlive(), "Gone");
        TailDevourerHigherMobs.digests(husk, p);
        h.assertTrue(p.isAlive() && p.getHealth() < 100 && p.getHealth() >= 91.9, "A share: " + p.getHealth());
        h.succeed();
    }

    /** Six courses, and each costs it a tenth too. */
    private static void courses(GameTestHelper h) {
        ServerPlayer p = player(h, "Sun", 0, 1.5, 1.5);
        ServerLevel sl = h.getLevel();
        Mob husk = devourer(h, 0, 1.5, 0.5);
        husk.setLastHurtByMob(p);
        p.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 600));
        float whole = husk.getHealth();
        TailDevourerHigherMobs.serve(husk, sl, husk.position(), 1);
        h.assertTrue(!p.hasEffect(MobEffects.STRENGTH) && near(whole - husk.getHealth(), husk.getMaxHealth() * 0.1), "The blessings, and a tenth of its own");
        TailDevourerHigherMobs.serve(husk, sl, husk.position(), 2);
        h.assertTrue(SoulCore.getSpirituality(p) < 1, "The spirit");
        TailDevourerHigherMobs.serve(husk, sl, husk.position(), 3);
        h.assertTrue(p.getHealth() < 100 && p.isAlive(), "The flesh");
        h.succeed();
    }
}
