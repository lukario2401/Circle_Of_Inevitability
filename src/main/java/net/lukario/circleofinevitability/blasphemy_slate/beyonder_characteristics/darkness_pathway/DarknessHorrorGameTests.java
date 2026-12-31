package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.HorrorAura.Feels;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.HorrorFx.Fear;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.combat.Nemesis;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessKeysGameTests.*;

/** Key 7 of the Darkness Pathway. Run: ./gradlew runGameTestServer -PonlyTests=darkness_pathway_horror_* */
public final class DarknessHorrorGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        test("aura", DarknessHorrorGameTests::aura);
        test("aura_new", DarknessHorrorGameTests::auraNew);
        test("aura_weak", DarknessHorrorGameTests::auraWeak);
        test("aura_choice", DarknessHorrorGameTests::auraChoice);
        test("aura_first", DarknessHorrorGameTests::auraFirst);
        test("look", DarknessHorrorGameTests::theLook);
        test("look_all", DarknessHorrorGameTests::lookAll);
        test("fears", DarknessHorrorGameTests::fears);
        test("fear", DarknessHorrorGameTests::fear);
        test("fear_seen_through", DarknessHorrorGameTests::fearSeenThrough);
        test("fear_outrun", DarknessHorrorGameTests::fearOutrun);
        test("fear_for_ever", DarknessHorrorGameTests::fearForEver);
        test("dark", DarknessHorrorGameTests::dark);
        test("dark_light", DarknessHorrorGameTests::darkLight);
        test("carried", DarknessHorrorGameTests::carried);
        test("fright", DarknessHorrorGameTests::fright);
        test("sky", DarknessHorrorGameTests::sky);
        test("sky_blows", DarknessHorrorGameTests::skyBlows);
        test("mobs", DarknessHorrorGameTests::mobs);
    }

    private static void test(String name, Consumer<GameTestHelper> what) { FUNCTIONS.register("darkness_pathway_horror_" + name, () -> what); }

    private DarknessHorrorGameTests() {}

    /** It looks at you, or straight away from you. */
    private static void faces(LivingEntity one, LivingEntity you, boolean at) {
        Vec3 way = you.getBoundingBox().getCenter().subtract(one.getEyePosition()).scale(at ? 1 : -1);
        one.setYRot(net.lukario.circleofinevitability.combat.Spells.yawOf(way));
        one.setYHeadRot(one.getYRot());
        one.setYBodyRot(one.getYRot());
    }

    /** It walks up and down, wherever it is. */
    private static void paces(GameTestHelper h, Mob mob) {
        Vec3 step = at(h, 0, .1).subtract(at(h, 0, 0));
        h.onEachTick(() -> mob.setPos(mob.position().add(step.scale(h.getTick() % 40 < 20 ? 1 : -1))));
    }

    private static <T extends LivingEntity> T ends(GameTestHelper h, T who) {
        h.addCleanup(ok -> {
            HorrorAura.forget(who);
            DeepestFear.forget(who);
            InTheDark.forget(who);
            NightLooksBack.forget(who);
        });
        return who;
    }

    private static void aura(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Mob looks = mob(h, 1.5, 6.5), away = mob(h, 4.5, 6.5), cow = mob(h, EntityTypes.COW, -1.5, 5.5, 10);
        faces(looks, p, true);
        faces(away, p, false);
        faces(cow, p, true);
        near(h, HorrorAura.reach(p), 8, "8 blocks");
        h.runAfterDelay(15, () -> h.assertTrue(!Moods.isInHorror(looks), "held back nobody feels it"));
        h.runAfterDelay(16, () -> h.assertTrue(cast(p, "horror_aura") == AbilityWheel.Result.FREE && HorrorAura.feels(p) == Feels.EVERYBODY, "the key lets it out"));
        h.runAfterDelay(40, () -> {
            h.assertTrue(Moods.isInHorror(looks) && !Moods.isCalm(looks), "whoever looks at you is in Horror");
            h.assertTrue(!Moods.isInHorror(away), "not whoever looks away");
            h.assertTrue(Moods.isInHorror(cow), "animals as well");
            away.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(p), 1);
            h.assertTrue(Moods.isInHorror(away), "and whoever you strike");
        });
        h.runAfterDelay(150, () -> {
            h.assertTrue(cow.isAlive() && looks.isAlive(), "neither the peaceful nor the strong die of it");
            cast(p, "horror_aura");
        });
        h.runAfterDelay(200, () -> {
            h.assertTrue(HorrorAura.feels(p) == Feels.NOBODY && !Moods.isInHorror(looks), "held back again");
            h.succeed();
        });
    }

    private static void auraNew(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        SoulCore.setDigestion(p, 10);
        h.assertTrue(HorrorAura.feels(p) == Feels.EVERYBODY && cast(p, "horror_aura") == AbilityWheel.Result.REFUSED, "a new Horror Bishop cannot hold it back");
        SoulCore.setSequence(p, 2);
        h.assertTrue(cast(p, "horror_aura") == AbilityWheel.Result.FREE, "at Sequence 2 anybody can");
        h.succeed();
    }

    private static void auraWeak(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Mob weak = mob(h, 1.5, 6.5), strong = mob(h, 3.5, 6.5);
        weak.setNoAi(true);
        strong.setNoAi(true);
        TestKit.health(weak, 140, 15);
        faces(weak, p, true);
        faces(strong, p, true);
        HorrorAura.sets(p, Feels.EVERYBODY);
        h.runAfterDelay(80, () -> h.assertTrue(weak.isAlive(), "not at once"));
        h.runAfterDelay(140, () -> {
            h.assertTrue(!weak.isAlive() && strong.isAlive(), "after 5 seconds the weak die of it");
            h.succeed();
        });
    }

    private static void auraChoice(GameTestHelper h) {
        ServerPlayer p = player(h, 1), foe = someone(h, 3.5, 6.5);
        Mob one = mob(h, 0.5, 6.5), hunts = mob(h, -2.5, 6.5);
        for (LivingEntity all : new LivingEntity[]{foe, one, hunts}) faces(all, p, true);
        knows(hunts, p);
        HorrorAura.sets(p, Feels.PLAYERS);
        h.runAfterDelay(15, () -> {
            h.assertTrue(Moods.isInHorror(foe) && Moods.isCalm(foe) && !Moods.isInHorror(one), "only players, both moods at once");
            h.assertTrue(Misfortune.amount(foe) > .9, "and 1 Misfortune");
            HorrorAura.sets(p, Feels.ENEMIES);
            knows(hunts, p);
        });
        h.runAfterDelay(30, () -> {
            h.assertTrue(Moods.isInHorror(hunts) && !Moods.isInHorror(one), "only whoever hunts you");
            h.succeed();
        });
    }

    private static void auraFirst(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, 1.5, 4.5);
        faces(mob, p, true);
        HorrorAura.sets(p, Feels.CREATURES);
        h.runAfterDelay(15, () -> {
            float before = p.getHealth();
            p.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(mob), 5);
            near(h, p.getHealth(), before, "the first thing it does comes to nothing");
            h.assertTrue(!HorrorAura.holdsBack(mob), "only the first");
            h.succeed();
        });
    }

    private static void theLook(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Mob mob = mob(h, 1.5, 7.5), beside = mob(h, 4.5, 7.5);
        mob.setNoAi(true);                                                                                                // whoever runs drowns before it is over
        done(h, p, "the_look");
        h.runAfterDelay(HorrorFx.LOOKS + 2, () -> {
            h.assertTrue(Moods.isInHorror(mob) && !Moods.isCalm(mob) && !Moods.isInHorror(beside), "whoever you look at is in Horror");
            h.assertTrue(Tide.points(mob) > 3 && Tide.points(mob) < 6.5, "and gets 3 Tide: " + Tide.points(mob));
        });
        h.runAfterDelay(110, () -> {
            h.assertTrue(Moods.isInHorror(mob), "for 6 seconds");
            h.succeed();
        });
    }

    private static void lookAll(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob one = mob(h, 0.5, 8.5), two = mob(h, 4.5, 8.5), behind = mob(h, 1.5, -5.5);
        faces(behind, p, true);
        done(h, p, "the_look");
        h.runAfterDelay(HorrorFx.LOOKS + 2, () -> {
            h.assertTrue(Moods.isInHorror(one) && Moods.isCalm(one) && Moods.isInHorror(two), "everybody you see");
            h.assertTrue(!Moods.isInHorror(behind), "nobody behind you");
            SoulCore.setSequence(p, 0);
            done(h, p, "the_look");
        });
        h.runAfterDelay(2 * HorrorFx.LOOKS + 5, () -> {
            h.assertTrue(Moods.isInHorror(behind), "at Sequence 0 also whoever sees you");
            h.succeed();
        });
    }

    private static void fears(GameTestHelper h) {
        ServerPlayer p = player(h, 3), foe = someone(h, 4.5, 6.5);
        SoulCore.setPathway(foe, "none");
        h.assertTrue(DeepestFear.of(foe) == Fear.WARDEN, "nothing has killed them");
        foe.getStats().setValue(foe, Stats.ENTITY_KILLED_BY.get(EntityTypes.CREEPER), 1);
        foe.getStats().setValue(foe, Stats.ENTITY_KILLED_BY.get(EntityTypes.WITCH), 3);
        h.assertTrue(Nemesis.of(foe) == EntityTypes.WITCH && Nemesis.deaths(foe, EntityTypes.CREEPER) == 1, "it is counted what killed them");
        h.assertTrue(DeepestFear.of(foe) == Fear.WITCH, "what killed them most often");
        h.assertTrue(DeepestFear.of(p) == Fear.LOST_CONTROL, "a Beyonder fears to lose control");
        Object[][] who = {{EntityTypes.CREEPER, Fear.CAT}, {EntityTypes.SKELETON, Fear.WOLF}, {EntityTypes.SPIDER, Fear.ARMADILLO}, {EntityTypes.ENDERMAN, Fear.WATER}, {EntityTypes.PIGLIN, Fear.PIGLIN},
                {EntityTypes.VINDICATOR, Fear.RAVAGER}, {EntityTypes.RAVAGER, Fear.WITCH}, {EntityTypes.HUSK, Fear.SUN}, {EntityTypes.WARDEN, Fear.SILENCE}, {EntityTypes.COW, Fear.OWN_CORPSE}};
        for (Object[] one : who) {
            @SuppressWarnings("unchecked") Mob mob = mob(h, (EntityType<? extends Mob>) one[0], 1.5, 7.5, 40);
            h.assertTrue(DeepestFear.of(mob) == one[1], one[0] + " fears " + DeepestFear.of(mob));
            mob.discard();
        }
        h.succeed();
    }

    private static void fear(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 3));
        Mob mob = mob(h, 1.5, 9.5);
        mob.setNoAi(true);
        done(h, p, "your_deepest_fear");
        h.assertTrue(cast(p, "your_deepest_fear") == AbilityWheel.Result.REFUSED, "one at a time");
        h.runAfterDelay(HorrorFx.FEAR_STANDS + DeepestFear.WAITS + HorrorFx.FEAR_STRIKES + 3, () -> near(h, lost(mob), 50 * Night.times(p), "it strikes once"));
        h.runAfterDelay(120, () -> h.assertTrue(DeepestFear.haunts(mob), "it stays"));
        h.runAfterDelay(HorrorFx.FEAR_STANDS + DarknessPathway.grownTime(p, 3, DeepestFear.LASTS) + 5, () -> {
            near(h, lost(mob), 50 * Night.times(p), "only once");
            h.assertTrue(!DeepestFear.haunts(mob), "for 8 seconds");
            h.succeed();
        });
    }

    private static void fearSeenThrough(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 3)), foe = someone(h, 1.5, 9.5);
        ticks(h, foe);
        look(foe, 180, 0);
        DeepestFear.comes(p, h.getLevel(), foe);
        h.runAfterDelay(HorrorFx.FEAR_STANDS + 20, () -> h.assertTrue(DeepestFear.haunts(foe), "not at once"));
        h.runAfterDelay(HorrorFx.FEAR_STANDS + DeepestFear.SEES_THROUGH + 12, () -> {
            h.assertTrue(!DeepestFear.haunts(foe), "whoever stands still and looks sees through it");
            h.succeed();
        });
    }

    private static void fearOutrun(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 1)), foe = someone(h, 1.5, 3.5);
        look(foe, 180, 0);
        DeepestFear.comes(p, h.getLevel(), foe);
        double[] most = {0};
        h.onEachTick(() -> {
            most[0] = Math.max(most[0], Tide.points(foe));
            if (h.getTick() > 70 && h.getTick() < 130) foe.setPos(foe.position().add(at(h, 0, .28).subtract(at(h, 0, 0))));
        });
        h.runAfterDelay(68, () -> {
            h.assertTrue(DeepestFear.haunts(foe), "at Sequence 1 looking does not help");
            foe.setHealth(100);
            most[0] = 0;
        });
        h.runAfterDelay(150, () -> {
            h.assertTrue(!DeepestFear.haunts(foe), "it can be outrun");
            h.assertTrue(most[0] >= 1, "but running from it raises the water: " + most[0]);
            h.succeed();
        });
    }

    private static void fearForEver(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 0));
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 9.5, 1000);
        DeepestFear.comes(p, h.getLevel(), mob);
        h.runAfterDelay(60, () -> mob.setPos(at(h, 1.5, 17.5)));
        h.runAfterDelay(260, () -> {
            h.assertTrue(DeepestFear.haunts(mob), "it stays until one of you is dead");
            near(h, lost(mob), 2 * 124 * Night.times(p), "it went after it and struck again");
            mob.discard();
        });
        h.runAfterDelay(265, () -> {
            h.assertTrue(!DeepestFear.haunts(mob), "then it is gone");
            h.succeed();
        });
    }

    private static void dark(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 3));
        Mob walks = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 1000), stands = mob(h, EntityTypes.VINDICATOR, 5.5, 7.5, 1000);
        paces(h, walks);
        done(h, p, "something_in_the_dark");
        h.assertTrue(cast(p, "something_in_the_dark") == AbilityWheel.Result.REFUSED, "it is there already");
        h.runAfterDelay(100, () -> {
            float touch = 25 * Night.times(p);
            h.assertTrue(lost(walks) >= 2 * touch - 1 && lost(walks) <= 3 * touch + 1, "whoever walks in the dark is touched every 2 seconds: " + lost(walks));
            h.assertTrue(Tide.points(walks) > 0, "and gets Tide");
            near(h, lost(stands), 0, "not whoever stands still");
        });
        h.runAfterDelay(DarknessPathway.grownTime(p, 3, InTheDark.LASTS) + 3, () -> {
            h.assertTrue(!InTheDark.isThere(p), "for 20 seconds");
            h.succeed();
        });
    }

    private static void darkLight(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 3));
        Mob walks = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 1000);
        paces(h, walks);
        BlockPos lamp = new BlockPos(3, 1, 8);
        h.setBlock(lamp, Blocks.GLOWSTONE);
        h.runAfterDelay(10, () -> InTheDark.comes(p, h.getLevel()));
        h.runAfterDelay(100, () -> {
            near(h, lost(walks), 0, "in the light nothing happens");
            SoulCore.setSequence(p, 2);
        });
        h.runAfterDelay(190, () -> {
            h.assertTrue(!h.getBlockState(lamp).is(Blocks.GLOWSTONE), "from Sequence 2 on the light goes out");
            h.assertTrue(lost(walks) > 30, "and then it comes: " + lost(walks));
            h.succeed();
        });
    }

    private static void carried(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 1));
        Mob mob = mob(h, 1.5, 7.5);
        paces(h, mob);
        InTheDark.comes(p, h.getLevel());
        Vec3 from = mob.position();
        double[] far = {0};
        h.onEachTick(() -> {
            mob.setHealth(140);                                                                                           // (with more it would be a boss, and nobody carries those off)
            far[0] = Math.max(far[0], mob.position().subtract(from).horizontalDistance());
        });
        h.runAfterDelay(70, () -> h.assertTrue(far[0] < 5, "not at the second touch"));
        h.runAfterDelay(160, () -> {
            h.assertTrue(far[0] >= 10, "it is carried off: " + far[0]);
            h.succeed();
        });
    }

    private static void fright(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob weak = mob(h, 1.5, 7.5), strong = mob(h, 4.5, 7.5), brave = mob(h, -1.5, 7.5);
        h.assertTrue(cast(p, "dead_of_fright") == AbilityWheel.Result.REFUSED, "nobody is afraid");
        TestKit.health(weak, 140, 34);
        TestKit.health(brave, 140, 34);
        strong.getAttribute(Attributes.ARMOR).setBaseValue(20);
        Moods.horror(p, weak, 100);
        Moods.horror(p, strong, 100);
        done(h, p, "dead_of_fright");
        h.runAfterDelay(HorrorFx.HEART_STOPS + 3, () -> {
            h.assertTrue(!weak.isAlive() && brave.isAlive(), "the weak die of it, if they are afraid");
            near(h, lost(strong), 45 * Night.times(p), "no armour helps");
            h.succeed();
        });
    }

    private static void sky(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 0)), blind = someone(h, 6.5, 9.5);
        Mob walks = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 1000), still = mob(h, EntityTypes.VINDICATOR, 5.5, 7.5, 1000);
        blind.setShiftKeyDown(true);
        paces(h, walks);
        NightLooksBack.opens(p, h.getLevel(), p.position(), 24);
        h.assertTrue(cast(p, "the_night_looks_back") == AbilityWheel.Result.REFUSED, "one eye");
        double[] most = {0, 0};
        h.onEachTick(() -> {
            most[0] = Math.max(most[0], Tide.points(still));
            most[1] = Math.max(most[1], Tide.points(blind));
        });
        h.runAfterDelay(HorrorFx.EYE_OPEN - 2, () -> near(h, lost(walks), 0, "it opens first"));
        h.runAfterDelay(HorrorFx.EYE_OPEN + NightLooksBack.LOOKS + 10, () -> {
            h.assertTrue(lost(walks) >= 480 && lost(walks) <= 600, "60 for every step, twice a second at most: " + lost(walks));
            near(h, lost(still), 0, "whoever keeps still is not struck");
            h.assertTrue(most[0] > 2, "but the water rises: " + most[0]);
            near(h, most[1] + lost(blind), 0, "and closed eyes see nothing");
            h.assertTrue(!NightLooksBack.isOpen(p), "then it shuts");
            h.succeed();
        });
    }

    private static void skyBlows(GameTestHelper h) {
        ServerPlayer p = ends(h, player(h, 0)), foe = someone(h, 5.5, 7.5);
        Mob golem = mob(h, EntityTypes.IRON_GOLEM, 5.5, 9.5, 1000);
        foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        foe.setHealth(500);
        foe.setShiftKeyDown(true);
        NightLooksBack.opens(p, h.getLevel(), p.position(), 24);
        h.runAfterDelay(HorrorFx.EYE_OPEN + 10, () -> golem.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(foe), 1));
        h.runAfterDelay(HorrorFx.EYE_OPEN + 15, () -> {
            h.assertTrue(lost(foe) > 40, "it sees every blow, eyes closed or not: " + lost(foe));
            h.succeed();
        });
    }

    private static void mobs(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        SoulCore.setPathway(p, "none");
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        p.setHealth(1000);
        Mob mob = ends(h, mob(h, EntityTypes.HUSK, 1.5, 7.5, 1000));
        mob.setNoAi(true);
        BeyonderMobs.make(mob, DarknessPathway.PATHWAY, 2);
        mob.setTarget(p);
        int cast = 0;
        for (var one : MobAbilities.of(DarknessPathway.PATHWAY)) if (one.key() == 7 && one.sequence() >= 2 && !one.name().equals("Dead of Fright")) {
            cast++;
            h.assertTrue(one.cast().run(mob, p, h.getLevel()), one.name() + " goes off");
        }
        h.assertTrue(cast == 3 && DeepestFear.haunts(p) && InTheDark.isThere(mob), "it has " + cast);
        h.runAfterDelay(HorrorFx.LOOKS + 2, () -> {
            h.assertTrue(Moods.isInHorror(p), "it looked at you");
            for (var one : MobAbilities.of(DarknessPathway.PATHWAY)) if (one.name().equals("Dead of Fright")) one.cast().run(mob, p, h.getLevel());
        });
        h.runAfterDelay(HorrorFx.LOOKS + HorrorFx.HEART_STOPS + 5, () -> {
            h.assertTrue(lost(p) > 60, "what you fear, and your heart: " + lost(p));
            h.succeed();
        });
    }
}
