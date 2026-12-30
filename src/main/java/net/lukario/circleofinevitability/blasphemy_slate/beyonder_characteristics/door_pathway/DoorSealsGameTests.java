package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorKeysGameTests.*;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorSecretsGameTests.TestKitHealth;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.SealsFx.Away;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.SealsFx.BodySeal;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Confiscated;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.MobTricks;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Support;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Cleansing;
import net.lukario.circleofinevitability.status.DamageLink;
import net.lukario.circleofinevitability.status.Deafened;
import net.lukario.circleofinevitability.status.Disarm;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.KeySeal;
import net.lukario.circleofinevitability.status.Nocturnality;
import net.lukario.circleofinevitability.status.Tempo;
import net.lukario.circleofinevitability.status.Ties;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/** Key 7 of the Door Pathway. Run: ./gradlew runGameTestServer -PonlyTests=door_pathway_seals_* */
public final class DoorSealsGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        test("cage", DoorSealsGameTests::cage);
        test("cage_way_out", DoorSealsGameTests::cageWayOut);
        test("cage_side", DoorSealsGameTests::cageSide);
        test("cage_three", DoorSealsGameTests::cageThree);
        test("cage_closes", DoorSealsGameTests::cageCloses);
        test("cage_mob", DoorSealsGameTests::cageMob);
        test("seal_enemy", DoorSealsGameTests::sealEnemy);
        test("seal_friend", DoorSealsGameTests::sealFriend);
        test("seal_mends", DoorSealsGameTests::sealMends);
        test("seal_soul", DoorSealsGameTests::sealSoul);
        test("seal_all", DoorSealsGameTests::sealAll);
        test("maze", DoorSealsGameTests::maze);
        test("maze_days", DoorSealsGameTests::mazeDays);
        test("sky", DoorSealsGameTests::sky);
        test("sky_walks", DoorSealsGameTests::skyWalks);
        test("ability", DoorSealsGameTests::ability);
        test("ability_key", DoorSealsGameTests::abilityKey);
        test("possibility", DoorSealsGameTests::possibility);
        test("connection_friend", DoorSealsGameTests::connectionFriend);
        test("connection_enemy", DoorSealsGameTests::connectionEnemy);
        test("convergence", DoorSealsGameTests::convergence);
        for (Away law : Away.values()) if (law.law()) test(law.id, h -> law(h, law));
        test("laws_two", DoorSealsGameTests::twoLaws);
        test("sphere", DoorSealsGameTests::sphere);
        test("sphere_held", DoorSealsGameTests::sphereHeld);
    }

    private static void test(String name, Consumer<GameTestHelper> what) { FUNCTIONS.register("door_pathway_seals_" + name, () -> what); }

    private DoorSealsGameTests() {}

    private static Vec3 at(GameTestHelper h, double x, double y, double z) { return h.absoluteVec(new Vec3(x, y, z)); }

    private static float hit(LivingEntity by, LivingEntity who, float amount) {
        float before = who.getHealth();
        who.invulnerableTime = 0;
        ServerLevel sl = (ServerLevel) who.level();
        who.hurtServer(sl, by instanceof ServerPlayer player ? sl.damageSources().playerAttack(player) : sl.damageSources().mobAttack(by), amount);
        return before - who.getHealth();
    }

    private static AbstractArrow arrow(LivingEntity by, Vec3 at, Vec3 speed) {
        AbstractArrow arrow = EntityTypes.ARROW.create(by.level(), EntitySpawnReason.TRIGGERED);
        arrow.setOwner(by);
        arrow.setPos(at);
        arrow.setDeltaMovement(speed);
        by.level().addFreshEntity(arrow);
        return arrow;
    }

    /** A friend beside you. */
    private static ServerPlayer friend(GameTestHelper h, ServerPlayer p, double x, double z) {
        ServerPlayer other = someone(h, x, z);
        var teams = h.getLevel().getScoreboard();
        String name = "door" + p.getId();
        var team = teams.addPlayerTeam(name);
        teams.addPlayerToTeam(p.getScoreboardName(), team);
        teams.addPlayerToTeam(other.getScoreboardName(), team);
        h.addCleanup(ok -> teams.removePlayerTeam(team));
        h.assertTrue(Spells.isFriend(p, other), "they are friends");
        return other;
    }

    // ---------- Spatial Cage ----------

    private static void cage(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 7.5);
        TestKitHealth.ordinary(husk);
        done(h, p, "spatial_cage");
        h.assertTrue(DoorLocks.isOpen(p, husk, Authority.SEALS) && Root.has(husk, RootRestriction.TELEPORT), "its Seals lock is open and it cannot teleport");
        h.runAfterDelay(10, () -> {
            husk.setPos(at(h, 1.5, 1, 10.5));
            h.runAfterDelay(2, () -> {
                h.assertTrue(husk.position().distanceTo(at(h, 1.5, 1, 7.5)) < 2, "the wall behind it holds");
                near(h, hit(p, husk, 10), 10 * 1.06 * 1.3, "30% more through the open side");
                p.setPos(at(h, 7.5, 1, 7.5));
                h.runAfterDelay(12, () -> {
                    husk.setHealth(40);
                    near(h, hit(p, husk, 10), 10 * 1.06 * 1.3, "the open side has turned to you");
                    h.runAfterDelay(185, () -> {
                        h.assertTrue(Cages.of(husk) == null, "10 seconds, and it is over");
                        h.assertTrue(!Cages.set(p, h.getLevel(), husk), "not twice in a row");
                        h.succeed();
                    });
                });
            });
        });
    }

    private static void cageWayOut(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 7.5);
        done(h, p, "spatial_cage");
        h.runAfterDelay(5, () -> {
            husk.setPos(at(h, 1.5, 1, 5.3));
            h.runAfterDelay(2, () -> {
                h.assertTrue(Cages.of(husk) == null && husk.position().distanceTo(at(h, 1.5, 1, 5.3)) < .5, "it walks out through the open side and is free");
                h.succeed();
            });
        });
    }

    private static void cageSide(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 7.5);
        Kept.choose(p, "cage", Cages.Side.AWAY.name());
        done(h, p, "spatial_cage");
        near(h, hit(husk, p, 5), 0, "it strikes nobody through the wall");
        near(h, hit(p, husk, 10), 10 * 1.06, "nor does more come in");
        husk.setPos(at(h, 1.5, 1, 9.8));
        h.runAfterDelay(2, () -> {
            h.assertTrue(Cages.of(husk) == null, "it runs, away from you");
            h.succeed();
        });
    }

    private static void cageThree(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob one = mob(h, EntityTypes.HUSK, 1.5, 9.5), two = mob(h, EntityTypes.HUSK, 5.5, 9.5), three = mob(h, EntityTypes.HUSK, -2.5, 9.5), four = mob(h, EntityTypes.HUSK, 9.5, 5.5);
        done(h, p, "spatial_cage");
        h.assertTrue(Cages.of(one) != null && Cages.of(two) != null && Cages.of(three) != null && Cages.of(four) == null, "three cages");
        h.succeed();
    }

    private static void cageCloses(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 7.5);
        done(h, p, "spatial_cage");
        h.runAfterDelay(41, () -> {
            near(h, lost(husk), 2 * 15 * 1.06, "15 damage a second");
            h.assertTrue(Cages.of(husk).radius() < 1.7, "the walls close in");
            h.succeed();
        });
    }

    private static void cageMob(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 7.5);
        BeyonderMobs.make(husk, DoorPathway.PATHWAY, 3);
        h.assertTrue(Cages.set(husk, h.getLevel(), p) && Cages.of(p) != null, "a creature of Sequence 3 puts you in one");
        p.setPos(at(h, 1.5, 1, 4));
        h.runAfterDelay(2, () -> {
            h.assertTrue(Cages.of(p) == null, "walk at it, and you are out");
            h.succeed();
        });
    }

    // ---------- Starlight Seal ----------

    private static void sealEnemy(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        TestKitHealth.ordinary(husk);
        husk.setHealth(20);
        Kept.chooseAll(p, "body_seal", List.of("VOICE"));
        done(h, p, "starlight_seal");
        h.runAfterDelay(30, () -> {
            h.assertTrue(AbilityLock.isLocked(husk) && DoorLocks.isOpen(p, husk, Authority.SEALS), "it cannot cast, and its lock is open");
            for (BodySeal seal : BodySeal.values()) BodySeals.shut(p, husk, seal, false, 100);
            h.assertTrue(Blind.isBlind(husk), "sight");
            h.assertTrue(Deafened.isDeaf(husk) && Support.blocked(p, husk), "hearing");
            h.assertTrue(Root.has(husk, RootRestriction.USE_ITEMS) && h.getLevel().getEntity(arrow(husk, at(h, 1.5, 3, 12), new Vec3(0, 0, 1)).getUUID()) == null, "hands");
            h.assertTrue(Root.has(husk, RootRestriction.MOVE), "feet");
            husk.heal(10);
            near(h, husk.getHealth(), 20, "wounds");
            h.assertTrue(DeathSaves.isForfeit(husk), "soul");
            h.runAfterDelay(125, () -> {
                h.assertTrue(!Blind.isBlind(husk) && !Deafened.isDeaf(husk) && !Root.isRooted(husk) && !AbilityLock.isLocked(husk) && !DeathSaves.isForfeit(husk), "all of it is over");
                husk.heal(10);
                near(h, husk.getHealth(), 30, "it heals again");
                h.succeed();
            });
        });
    }

    private static void sealFriend(GameTestHelper h) {
        ServerPlayer p = player(h, 1), other = friend(h, p, 1.5, 6.5);
        Mob husk = mob(h, EntityTypes.HUSK, 5.5, 6.5);
        other.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200));
        Kept.chooseAll(p, "body_seal", List.of("SIGHT", "HANDS"));
        done(h, p, "starlight_seal");
        h.runAfterDelay(30, () -> {
            h.assertTrue(!other.hasEffect(MobEffects.BLINDNESS) && !other.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200)), "no blindness reaches them");
            other.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
            h.assertTrue(Disarm.apply(other, 100) == 0 && Confiscated.take(other, Confiscated.HANDS, 100, other.position()) == 0, "nobody disarms them");
            for (BodySeal seal : BodySeal.values()) BodySeals.shut(p, other, seal, true, 200);
            h.assertTrue(!AbilityLock.apply(other, 100) && !Deafened.apply(other, 100), "nobody silences or deafens them");
            Root.apply(other, 100, RootRestriction.EVERYTHING);
            h.assertTrue(!Root.has(other, RootRestriction.MOVE) && !Root.has(other, RootRestriction.ABILITIES), "nothing roots them");
            Vec3 before = other.getDeltaMovement();
            other.knockback(2, 1, 0, h.getLevel().damageSources().mobAttack(husk), 5, false);
            h.assertTrue(other.getDeltaMovement().distanceTo(before) < .01 && Spells.cannotBeMoved(other), "nothing pushes them");
            h.assertTrue(!other.addEffect(new MobEffectInstance(MobEffects.POISON, 200)), "nor poisons them");
            other.invulnerableTime = 0;
            other.hurtServer(h.getLevel(), h.getLevel().damageSources().sonicBoom(husk), 10);
            near(h, other.getHealth(), 100, "and the boom passes them by");
            hit(husk, other, 1000);
            h.assertTrue(other.isAlive(), "the seal on the soul holds");
            near(h, other.getHealth(), 4, "2 hearts");
            h.assertTrue(!BodySeals.shut(other, BodySeal.SOUL, true), "and is used up");
            h.succeed();
        });
    }

    private static void sealMends(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        BodySeals.shut(p, husk, BodySeal.FEET, false, 200);
        Cleansing.cleanseStatuses(husk);
        h.runAfterDelay(12, () -> {
            h.assertTrue(Root.has(husk, RootRestriction.MOVE), "it has mended itself");
            Cleansing.cleanseStatuses(husk);
            h.runAfterDelay(20, () -> {
                h.assertTrue(!BodySeals.shut(husk, BodySeal.FEET, false) && !Root.has(husk, RootRestriction.MOVE), "twice is enough");
                h.succeed();
            });
        });
    }

    private static void sealSoul(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob slime = mob(h, EntityTypes.SLIME, 1.5, 6.5), husk = mob(h, EntityTypes.HUSK, 4.5, 6.5);
        BodySeals.shut(p, slime, BodySeal.SOUL, false, 200);
        BodySeals.shut(p, husk, BodySeal.SOUL, false, 200);
        husk.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        hit(p, husk, 5000);
        hit(p, slime, 5000);
        h.assertTrue(!husk.isAlive() && !slime.isAlive(), "no totem");
        h.runAfterDelay(30, () -> {
            h.assertTrue(h.getLevel().getEntitiesOfClass(Mob.class, h.getBounds().inflate(10), one -> one.getType() == EntityTypes.SLIME && one.isAlive()).isEmpty(), "nothing small crawls out");
            h.succeed();
        });
    }

    private static void sealAll(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob one = mob(h, EntityTypes.HUSK, 1.5, 6.5), two = mob(h, EntityTypes.HUSK, 5.5, -4.5);
        Kept.chooseAll(p, "body_seal", List.of("FEET", "WOUNDS"));
        done(h, p, "starlight_seal");
        h.runAfterDelay(30, () -> {
            for (Mob each : List.of(one, two)) h.assertTrue(BodySeals.shut(each, BodySeal.FEET, false) && BodySeals.shut(each, BodySeal.WOUNDS, false), "two seals on everybody");
            h.succeed();
        });
    }

    // ---------- Space-Time Labyrinth ----------

    private static void maze(GameTestHelper h) {
        ServerPlayer p = player(h, 1), other = friend(h, p, 3.5, 3.5);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 7.5);
        TestKitHealth.ordinary(husk);
        husk.setNoGravity(true);
        look(p, 0, 20);
        done(h, p, "labyrinth");
        h.runAfterDelay(3, () -> {
            Labyrinth maze = Labyrinth.of(husk);
            h.assertTrue(maze != null && Labyrinth.of(other) == null, "it is lost, and your friend is not");
            h.assertTrue(Tempo.of(husk) <= .51 && Root.has(husk, RootRestriction.TELEPORT), "time runs at half, and it cannot teleport");
            Vec3 began = husk.position();
            husk.setPos(began.add(9, 0, 9));
            h.runAfterDelay(2, () -> {
                h.assertTrue(husk.position().distanceTo(began) < 1, "a wall is a wall");
                walk(h, husk, maze, maze.wayOut(husk), 0, () -> {
                    h.assertTrue(Labyrinth.of(husk) == null && husk.position().subtract(maze.center()).horizontalDistance() > maze.radius() * .8, "the door leads out");
                    near(h, husk.getHealth(), 40, "unhurt");
                    h.succeed();
                });
            });
        });
    }

    private static void walk(GameTestHelper h, Mob husk, Labyrinth maze, List<Vec3> way, int step, Runnable then) {
        h.assertTrue(Labyrinth.of(husk) == maze, "still in it at " + step);
        husk.setPos(step < way.size() ? way.get(step) : maze.door());
        h.runAfterDelay(2, () -> {
            if (step < way.size()) walk(h, husk, maze, way, step + 1, then);
            else then.run();
        });
    }

    private static void mazeDays(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 7.5);
        husk.setNoGravity(true);
        Labyrinth maze = Labyrinth.set(p, h.getLevel(), at(h, 1.5, 1, 7.5));
        near(h, maze.radius(), 48, "48 blocks");
        h.runAfterDelay(2, () -> walk(h, husk, maze, maze.wayOut(husk), 0, () -> {
            near(h, husk.getHealth(), 750, "a quarter of a boss is gone");
            h.succeed();
        }));
    }

    // ---------- Starry Sky ----------

    private static void sky(GameTestHelper h) {
        ServerPlayer p = player(h, 1), other = friend(h, p, 3.5, 1.5);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 7.5);
        husk.setNoGravity(true);
        done(h, p, "starry_sky");
        h.runAfterDelay(2, () -> {
            h.assertTrue(husk.position().distanceTo(p.position()) > 31, "nothing hostile stays under it");
            near(h, StarrySky.left(p), 400, "it is whole");
            husk.setPos(p.position().add(0, 34, 0));
            near(h, hit(husk, other, 50), 0, "a blow from outside lands on the sky");
            near(h, StarrySky.left(p), 350, "and wears it");
            AbstractArrow shot = arrow(husk, p.position().add(0, 36, 0), new Vec3(0, -2, 0));
            h.runAfterDelay(3, () -> {
                h.assertTrue(shot.isRemoved(), "shots fall as stars");
                h.runAfterDelay(20, () -> {
                    h.assertTrue(StarrySky.left(p) > 360, "it mends");
                    hit(husk, p, 500);
                    near(h, p.getHealth(), 100, "the last blow still ends there");
                    h.assertTrue(StarrySky.left(p) == 0, "and it tears");
                    h.assertTrue(hit(husk, other, 5) > 0, "and what it sheltered is open again");
                    h.succeed();
                });
            });
        });
    }

    private static void skyWalks(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 7.5);
        husk.setNoGravity(true);
        done(h, p, "starry_sky");
        p.setPos(at(h, 1.5, 1, 9.5));
        h.runAfterDelay(3, () -> {
            h.assertTrue(husk.position().distanceTo(at(h, 1.5, 1, 1.5)) > 63, "64 blocks");
            h.assertTrue(net.lukario.circleofinevitability.combat.Dome.center(p, "door_starry_sky").distanceTo(p.position()) < .5, "and it goes where you go");
            StarrySky.forget(p);
            h.succeed();
        });
    }

    // ---------- Seal Away ----------

    private static void ability(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob creeper = mob(h, EntityTypes.CREEPER, 1.5, 6.5);
        TestKitHealth.ordinary(creeper);
        Kept.choose(p, "seal_away", "ABILITY");
        done(h, p, "seal_away");
        h.runAfterDelay(20, () -> {
            h.assertTrue(MobTricks.isTaken(creeper), "a Creeper without its blast");
            h.succeed();
        });
    }

    private static void abilityKey(GameTestHelper h) {
        ServerPlayer p = player(h, 0), enemy = someone(h, 1.5, 6.5);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore.setPathway(enemy, DoorPathway.PATHWAY);
        net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore.setSequence(enemy, 5);
        look(enemy, 180, 0);
        Kept.choose(p, "seal_away", "ABILITY");
        h.assertTrue(cast(p, "seal_away") == AbilityWheel.Result.REFUSED, "you need control");
        cast(enemy, "keyhole");
        DoorLocks.openAll(p, enemy);
        done(h, p, "seal_away");
        h.runAfterDelay(20, () -> {
            int key = net.lukario.circleofinevitability.combat.Casts.last(enemy).key();
            h.assertTrue(key <= 0 ? net.lukario.circleofinevitability.status.SpellSeal.ticksLeft(enemy, net.lukario.circleofinevitability.combat.Casts.last(enemy)) > 0 : KeySeal.isSealed(enemy, key), "what it did last is gone");
            h.succeed();
        });
    }

    private static void possibility(GameTestHelper h) {
        ServerPlayer p = player(h, 1), other = friend(h, p, 3.5, 1.5);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        Kept.choose(p, "seal_away", "POSSIBILITY");
        done(h, p, "seal_away");
        h.runAfterDelay(20, () -> {
            h.assertTrue(SealAway.waits(p) && cast(p, "seal_away") == AbilityWheel.Result.REFUSED, "one at a time");
            other.setHealth(60);
            hit(husk, other, 1000);
            h.assertTrue(other.isAlive(), "it never happened");
            near(h, other.getHealth(), 60, "not even the wound");
            h.assertTrue(!SealAway.waits(p) && cast(p, "seal_away") == AbilityWheel.Result.REFUSED, "now it rests");
            h.succeed();
        });
    }

    private static void connectionFriend(GameTestHelper h) {
        ServerPlayer p = player(h, 1), other = friend(h, p, 1.5, 5.5);
        Mob husk = mob(h, EntityTypes.HUSK, 5.5, 6.5), two = mob(h, EntityTypes.HUSK, 7.5, 6.5);
        Kept.choose(p, "seal_away", "CONNECTION");
        done(h, p, "seal_away");
        h.runAfterDelay(20, () -> {
            h.assertTrue(Ties.isKept(other) && Ties.refuses(other, husk) && !Ties.refuses(other, p), "nothing of theirs can be taken, but by a friend");
            DamageLink.share(List.of(other, husk, two), 1, 200, husk);
            h.assertTrue(!DamageLink.isShared(other) && DamageLink.isShared(two), "no shared pain");
            other.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
            h.assertTrue(Disarm.apply(other, 40) == 0, "they keep what they hold");
            Ties.release(other);
            h.succeed();
        });
    }

    private static void connectionEnemy(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 5.5), pack = mob(h, EntityTypes.HUSK, 5.5, 6.5);
        pack.setTarget(p);
        Kept.choose(p, "seal_away", "CONNECTION");
        done(h, p, "seal_away");
        h.runAfterDelay(20, () -> {
            h.assertTrue(Ties.isCut(husk) && Support.blocked(pack, husk) && Support.blocked(husk, pack), "nobody helps it");
            h.assertTrue(pack.getTarget() == null, "its pack lets go of you");
            pack.setTarget(p);
            h.assertTrue(pack.getTarget() == null, "and does not come back");
            pack.setLastHurtByMob(p);
            DoorPermissions.touches(p, pack);                                                     // (the Permission of Position hides you as well)
            net.lukario.circleofinevitability.combat.LoseTrack.stopIgnoring(pack, p);
            pack.setTarget(p);
            h.assertTrue(pack.getTarget() == p, "until you strike it");
            h.succeed();
        });
    }

    private static void convergence(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        near(h, BeyonderMobs.convergenceOf(p), 1, "as ever");
        Kept.choose(p, "seal_away", "CONVERGENCE");
        done(h, p, "seal_away");
        h.runAfterDelay(20, () -> {
            near(h, BeyonderMobs.convergenceOf(p), 0, "none of them comes");
            Kept.choose(p, "seal_away", "TURNED");
            done(h, p, "seal_away");
            h.runAfterDelay(20, () -> {
                near(h, BeyonderMobs.convergenceOf(p), 2, "twice as many");
                h.succeed();
            });
        });
    }

    private static void law(GameTestHelper h, Away law) {
        ServerPlayer p = player(h, 1);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        ServerLevel sl = h.getLevel();
        Kept.choose(p, "seal_away", law.name());
        done(h, p, "seal_away");
        h.runAfterDelay(20, () -> {
            h.assertTrue(Laws.isGone(law, husk) && Laws.isGone(law, p), "for nobody, you included");
            switch (law) {
                case FIRE -> {
                    p.hurtServer(sl, sl.damageSources().lava(), 10);
                    near(h, p.getHealth(), 100, "lava only glows");
                    husk.igniteForSeconds(5);
                    h.setBlock(new BlockPos(4, 1, 4), Blocks.FIRE);
                    h.runAfterDelay(3, () -> {
                        h.assertTrue(!husk.isOnFire() && h.getBlockState(new BlockPos(4, 1, 4)).isAir(), "nothing burns");
                        h.succeed();
                    });
                }
                case FALLING -> {
                    husk.setPos(at(h, 1.5, 8, 6.5));
                    Mob low = mob(h, EntityTypes.HUSK, 3.5, 3.5);
                    low.setPos(at(h, 3.5, 2, 3.5));
                    h.runAfterDelay(20, () -> {
                        h.assertTrue(husk.getY() > at(h, 0, 7, 0).y, "it hangs there");
                        h.assertTrue(low.getY() < at(h, 0, 1.1, 0).y, "a small step is a small step: " + (low.getY() - at(h, 0, 0, 0).y));
                        h.succeed();
                    });
                }
                case HEALING -> {
                    p.setHealth(50);
                    husk.setHealth(500);
                    p.heal(10);
                    husk.heal(10);
                    near(h, p.getHealth(), 50, "you");
                    near(h, husk.getHealth(), 500, "and it");
                    h.succeed();
                }
                case EXPLOSIONS -> {
                    Vec3 at = at(h, 1.5, 1, 5.5);
                    sl.explode(null, at.x, at.y, at.z, 4, Level.ExplosionInteraction.MOB);
                    near(h, lost(husk), 0, "it only puffs");
                    h.succeed();
                }
                case FLIGHT -> {
                    AbstractArrow shot = arrow(p, at(h, 1.5, 6, 1.5), new Vec3(0, 0, 2));
                    Mob bat = mob(h, EntityTypes.PHANTOM, 5.5, 5.5);
                    bat.setPos(at(h, 5.5, 8, 5.5));
                    h.runAfterDelay(15, () -> {
                        h.assertTrue(shot.isRemoved() || shot.getZ() < at(h, 0, 0, 9).z, "arrows come down");
                        h.assertTrue(bat.getY() < at(h, 0, 4, 0).y, "wings too");
                        h.succeed();
                    });
                }
                default -> {
                    h.assertTrue(Nocturnality.isForcedNight(husk) && Nocturnality.isForcedNight(p), "it is night");
                    h.succeed();
                }
            }
        });
    }

    private static void twoLaws(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Kept.chooseAll(p, "seal_away", List.of("HEALING", "FIRE"));
        done(h, p, "seal_away");
        h.runAfterDelay(20, () -> {
            h.assertTrue(Laws.isGone(Away.HEALING, p) && Laws.isGone(Away.FIRE, p), "two laws at once");
            h.succeed();
        });
    }

    // ---------- Dark Sphere ----------

    private static void sphere(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5), beside = mob(h, EntityTypes.HUSK, 3.5, 6.5), far = mob(h, EntityTypes.HUSK, 1.5, 13.5);
        h.assertTrue(cast(p, "dark_sphere") == AbilityWheel.Result.REFUSED, "you need control");
        DoorLocks.openAll(p, husk);
        done(h, p, "dark_sphere");
        h.runAfterDelay(SealsFx.IN_THE_BALL + 5, () -> {
            h.assertTrue(Exile.isExiled(husk) && Exile.isExiled(beside) && !Exile.isExiled(far) && DarkSphere.holds(p), "two of them are in your hand");
            done(h, p, "dark_sphere");
            h.runAfterDelay(40, () -> {
                h.assertTrue(!Exile.isExiled(husk) && husk.position().distanceTo(far.position()) < 5, "it burst where you threw it");
                near(h, lost(beside), 300, "300 inside");
                near(h, lost(husk), 300 * 1.42, "more with seven open locks");
                near(h, lost(far), 100, "100 around");
                h.succeed();
            });
        });
    }

    private static void sphereHeld(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        DoorLocks.openAll(p, husk);
        done(h, p, "dark_sphere");
        h.runAfterDelay(SealsFx.IN_THE_BALL + DarkSphere.HELD + 5, () -> {
            h.assertTrue(!Exile.isExiled(husk) && !DarkSphere.holds(p), "after 3 seconds it bursts in your hand");
            near(h, lost(husk), 300 * 1.42, "300 and seven locks");
            h.succeed();
        });
    }
}
