package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Guise;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Parasite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolKeysGameTests.*;

/** Key 4, Shapeshifting. */
public final class FoolShapesGameTests {

    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);

    static {
        test("learns", FoolShapesGameTests::learns);
        test("face", FoolShapesGameTests::face);
        test("limits", FoolShapesGameTests::limits);
        test("somebody", FoolShapesGameTests::somebody);
        test("no_face", FoolShapesGameTests::noFace);
        test("wiped", FoolShapesGameTests::wiped);
        test("hands", FoolShapesGameTests::hands);
        test("gives", FoolShapesGameTests::gives);
        test("becomes", FoolShapesGameTests::becomes);
        test("bookmark", FoolShapesGameTests::bookmark);
        test("in_the_book", FoolShapesGameTests::inTheBook);
        test("spirit", FoolShapesGameTests::spirit);
        test("spirit_hand", FoolShapesGameTests::spiritHand);
        test("library", FoolShapesGameTests::library);
        test("sea", FoolShapesGameTests::sea);
        test("stage", FoolShapesGameTests::stage);
        test("places", FoolShapesGameTests::places);
    }

    private static void test(String name, Consumer<GameTestHelper> what) { FUNCTIONS.register("fool_pathway_shapes_" + name, () -> what); }

    private FoolShapesGameTests() {}

    static float strikes(LivingEntity by, LivingEntity whom, float amount) {
        whom.invulnerableTime = 0;
        float before = whom.getHealth();
        whom.hurtServer((ServerLevel) whom.level(), by instanceof ServerPlayer p ? by.damageSources().playerAttack(p) : by.damageSources().mobAttack(by), amount);
        return before - whom.getHealth();
    }

    private static Guise.Look looksLike(Mob one) { return Guise.Look.of(one); }

    private static void learns(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Mob mob = mob(h, EntityTypes.ZOMBIE, 1.5, 5.5, 200);
        look(p, 0, 0);
        h.runAfterDelay(30, () -> h.assertTrue(TakeAFace.faces(p).isEmpty(), "three seconds, not one and a half"));
        h.runAfterDelay(90, () -> {
            h.assertTrue(TakeAFace.faces(p).size() == 1, "you remember them for good: " + TakeAFace.faces(p).size());
            h.assertTrue(TakeAFace.faces(p).getFirst().type() == EntityTypes.ZOMBIE, "and who it was");
            h.succeed();
        });
    }

    private static void wears(ServerPlayer p, Guise.Look look) { Kept.of(p).put("fool_face", look.save()); }

    private static void face(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        Mob zombie = mob(h, EntityTypes.ZOMBIE, 1.5, 9.5, 200), skeleton = mob(h, EntityTypes.SKELETON, 4.5, 9.5, 60);
        wears(p, looksLike(zombie));
        done(h, p, "take_a_face");
        h.runAfterDelay(20, () -> {
            h.assertTrue(TakeAFace.wears(p) && Guise.of(p).type() == EntityTypes.ZOMBIE, "you are a Zombie");
            skeleton.setTarget(null);                                                                     // it may have seen you before you had it
            skeleton.setTarget(p);
            h.assertTrue(skeleton.getTarget() == null, "monsters walk past you");
            strikes(p, skeleton, 5);
            skeleton.setTarget(p);
            h.assertTrue(skeleton.getTarget() == p, "until you strike one");
            h.assertTrue(cast(p, "take_a_face") == AbilityWheel.Result.FREE && !TakeAFace.wears(p), "the same key takes it off");
            h.succeed();
        });
    }

    private static void limits(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Guise.Look wolf = looksLike(mob(h, EntityTypes.WOLF, 3.5, 9.5, 40)), ghast = looksLike(mob(h, EntityTypes.SPIDER, 5.5, 9.5, 40)), door = Guise.Look.of(Blocks.OAK_DOOR.defaultBlockState()), zombie = looksLike(mob(h, EntityTypes.ZOMBIE, 6.5, 9.5, 40));
        h.assertTrue(TakeAFace.can(p, zombie) && !TakeAFace.can(p, wolf) && !TakeAFace.can(p, door), "at 6 only what walks like you");
        net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore.setSequence(p, 3);
        h.assertTrue(TakeAFace.can(p, ghast) && !TakeAFace.can(p, door), "at 3 any creature");
        net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore.setSequence(p, 1);
        h.assertTrue(TakeAFace.can(p, door), "at 1 a door");
        h.succeed();
    }

    /** Somebody who does not exist: whoever hunts you has lost you. */
    private static void somebody(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Mob mob = mob(h, 1.5, 7.5);
        mob.setTarget(p);
        wears(p, Guise.Look.nobody("Ada"));
        done(h, p, "take_a_face");
        h.runAfterDelay(20, () -> {
            h.assertTrue(TakeAFace.wears(p) && mob.getTarget() == null, "it has lost you");
            Lies.Lie lie = Lies.is(p);
            h.assertTrue(lie != null && Lies.of(p).isEmpty(), "your face is a Lie, and takes no place among the others");
            h.succeed();
        });
    }

    private static void noFace(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        done(h, p, "no_face");
        p.setHealth(20);
        h.runAfterDelay(45, () -> {
            h.assertTrue(NoFace.is(p) && p.getHealth() > 35, "a tenth of your health every second: " + p.getHealth());
            h.assertTrue(p.getBbHeight() < 1.6, "and no bones: " + p.getBbHeight());
            h.assertTrue(!net.lukario.circleofinevitability.combat.Flank.behind(p, p.position().add(0, 0, -3)), "nobody gets behind you");
            NoFace.ends(p);
            h.runAfterDelay(12, () -> {
                h.assertTrue(p.getBbHeight() > 1.7, "and then you are as tall as before: " + p.getBbHeight());
                h.succeed();
            });
        });
    }

    private static void wiped(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Mob mob = mob(h, 1.5, 7.5);
        done(h, p, "wipe_the_face");
        h.runAfterDelay(12, () -> {
            near(h, lost(mob), 15, "the first Sequence it opens at");
            h.assertTrue(Blind.isBlind(mob) && FiveEyes.of(mob) == 1, "no eyes, and one shut");
            h.succeed();
        });
    }

    private static void hands(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 300), other = mob(h, EntityTypes.HUSK, 4.5, 7.5, 300);
        done(h, p, "wipe_the_face");
        h.runAfterDelay(12, () -> {
            near(h, lost(mob), 66, "at 1");
            h.assertTrue(lost(other) > 60, "and the one beside it");
            h.assertTrue(WipeTheFace.noHands(mob), "no hands");
            p.setHealth(p.getMaxHealth());
            float hit = strikes(mob, p, 10);
            h.assertTrue(hit <= 5.1f, "half as hard: " + hit);
            h.succeed();
        });
    }

    private static void gives(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Mob mob = mob(h, 1.5, 7.5), friend = mob(h, 3.5, 8.5);
        Kept.of(p).put("fool_gives", Guise.Look.nobody("Ada").save());
        done(h, p, "give_a_face");
        h.runAfterDelay(25, () -> {
            h.assertTrue(Guise.of(mob) != null && Guise.of(mob).isNobody(), "an enemy looks like somebody else");
            h.assertTrue(friend.getTarget() == mob, "and its friends strike at it: " + friend.getTarget());
            h.succeed();
        });
    }

    private static void becomes(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, EntityTypes.HUSK, 1.5, 7.5, 60), cow = mob(h, EntityTypes.COW, 6.5, 12.5, 10);
        GiveAFace.turns(mob, looksLike(cow), p.level());
        h.runAfterDelay(2, () -> {
            h.assertTrue(mob.isRemoved(), "it is no husk any more");
            h.assertTrue(p.level().getEntitiesOfClass(net.minecraft.world.entity.animal.cow.Cow.class, new net.minecraft.world.phys.AABB(at(h, 1.5, 7.5), at(h, 1.5, 7.5)).inflate(2)).size() == 1, "it is a cow");
            p.level().getEntitiesOfClass(net.minecraft.world.entity.animal.cow.Cow.class, new net.minecraft.world.phys.AABB(at(h, 1.5, 7.5), at(h, 1.5, 7.5)).inflate(2)).forEach(net.minecraft.world.entity.Entity::discard);
            h.succeed();
        });
    }

    private static void bookmark(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob mob = mob(h, 1.5, 9.5), cow = mob(h, EntityTypes.COW, 4.5, 3.5, 20);
        done(h, p, "small_as_a_bookmark");
        h.runAfterDelay(25, () -> {
            h.assertTrue(Bookmark.is(p) && p.getBbHeight() < .4, "no larger than a bookmark: " + p.getBbHeight());
            h.assertTrue(Bookmark.pocket(p, cow) && Parasite.hostOf(p) == cow, "into a pocket");
            h.runAfterDelay(5, () -> {
                cast(p, "small_as_a_bookmark");
                h.assertTrue(!Bookmark.is(p) && !Parasite.isInside(p), "and out again");
                float hit = strikes(p, mob, 10);
                h.assertTrue(hit > 19 && hit < 25, "twice as much: " + hit);
                h.runAfterDelay(3, () -> {
                    h.assertTrue(p.getBbHeight() > 1.7, "as large as before: " + p.getBbHeight());
                    h.succeed();
                });
            });
        });
    }

    private static void inTheBook(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, 1.5, 7.5);
        Vec3 was = mob.position();
        done(h, p, "small_as_a_bookmark");
        h.runAfterDelay(40, () -> h.assertTrue(mob.isRemoved() || mob.position().distanceTo(was) > 20 || net.lukario.circleofinevitability.status.Exile.isExiled(mob), "between the pages"));
        h.runAfterDelay(170, () -> {
            h.assertTrue(p.level().getEntity(mob.getUUID()) instanceof Mob back && back.position().distanceTo(was) < 4, "and back again");
            h.succeed();
        });
    }

    private static void spirit(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob mob = mob(h, 1.5, 7.5);
        done(h, p, "body_and_spirit");
        h.assertTrue(strikes(mob, p, 30) == 0 && strikes(p, mob, 30) == 0, "nothing in, nothing out");
        h.assertTrue(cast(p, "wipe_the_face") == AbilityWheel.Result.DONE, "a cast that comes to nothing");
        h.runAfterDelay(15, () -> {
            h.assertTrue(lost(mob) == 0, "you cannot cast");
            h.assertTrue(cast(p, "body_and_spirit") == AbilityWheel.Result.FREE && !BodyAndSpirit.is(p), "one more press");
            h.assertTrue(strikes(mob, p, 30) > 0, "and there you are");
            h.succeed();
        });
    }

    private static void spiritHand(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, 1.5, 3.5);
        done(h, p, "body_and_spirit");
        h.assertTrue(strikes(p, mob, 30) > 25, "your hand is a body");
        BodyAndSpirit.ends(p);
        h.succeed();
    }

    // ---------- Change the Place ----------

    private static ChangeThePlace.Here place(ServerPlayer p, FacesFx.Place place, int ticks) { return ChangeThePlace.changes(p, p.level(), place, p.position(), 9, ticks); }

    private static void library(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 300);
        place(p, FacesFx.Place.LIBRARY, 100);
        h.runAfterDelay(35, () -> {
            strikes(mob, p, 5);
            strikes(mob, p, 5);
            h.runAfterDelay(14, () -> {
                near(h, lost(mob), 50, "one bookshelf");
                h.succeed();
            });
        });
    }

    private static void sea(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        BlockPos floor = h.absolutePos(new BlockPos(1, 0, 5));
        place(p, FacesFx.Place.SEA, 80);
        h.runAfterDelay(50, () -> h.assertTrue(p.level().getBlockState(floor).is(Blocks.WATER), "the ground is deep water: " + p.level().getBlockState(floor)));
        h.runAfterDelay(170, () -> {
            h.assertTrue(p.level().getBlockState(floor).is(Blocks.STONE), "and afterwards every block is back: " + p.level().getBlockState(floor));
            h.succeed();
        });
    }

    private static void stage(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 5.5, 300), other = mob(h, EntityTypes.HUSK, 5.5, 5.5, 300);
        ChangeThePlace.Here here = place(p, FacesFx.Place.STAGE, 100);
        h.runAfterDelay(45, () -> {
            h.assertTrue(here.other == mob, "the two in the light");
            h.assertTrue(net.lukario.circleofinevitability.root.Root.isRooted(other), "all others have to watch");
            int shut = FiveEyes.of(other);
            strikes(p, mob, 10);
            h.assertTrue(FiveEyes.of(other) > shut, "and every blow they see closes an eye");
            h.succeed();
        });
    }

    private static void places(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 300);
        place(p, FacesFx.Place.DESERT, 60);
        h.runAfterDelay(80, () -> {
            h.assertTrue(lost(mob) >= 16, "8 a second: " + lost(mob));
            place(p, FacesFx.Place.CITY, 60);
            h.runAfterDelay(100, () -> {
                place(p, FacesFx.Place.SKY, 60);
                h.runAfterDelay(100, () -> {
                    h.assertTrue(p.isAlive() && lost(p) == 0, "none of them hurts you");
                    h.succeed();
                });
            });
        });
    }
}
