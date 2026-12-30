package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.combat.HiddenBlocks;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Unspoken;
import net.lukario.circleofinevitability.combat.WhatHappened;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.UUID;
import java.util.function.Consumer;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessKeysGameTests.*;

/** Key 5 of the Darkness Pathway. Run: ./gradlew runGameTestServer -PonlyTests=darkness_pathway_concealment_* */
public final class DarknessConcealmentGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        test("mist", DarknessConcealmentGameTests::mist);
        test("mist_leaves_a_lure", DarknessConcealmentGameTests::lure);
        test("ties", DarknessConcealmentGameTests::ties);
        test("cross_out", DarknessConcealmentGameTests::crossOut);
        test("erase", DarknessConcealmentGameTests::erase);
        test("erase_elsewhere", DarknessConcealmentGameTests::eraseElsewhere);
        test("erase_for_good", DarknessConcealmentGameTests::eraseForGood);
        test("erase_yourself", DarknessConcealmentGameTests::eraseYourself);
        test("parts", DarknessConcealmentGameTests::parts);
        test("shot", DarknessConcealmentGameTests::shot);
        test("hole", DarknessConcealmentGameTests::hole);
        test("hidden_chest", DarknessConcealmentGameTests::hiddenChest);
        test("no_such_effect", DarknessConcealmentGameTests::noSuchEffect);
        test("unwritten", DarknessConcealmentGameTests::unwritten);
        test("reveal", DarknessConcealmentGameTests::reveal);
        test("what_happened", DarknessConcealmentGameTests::whatHappened);
        test("characteristic", DarknessConcealmentGameTests::characteristic);
        test("world", DarknessConcealmentGameTests::world);
        test("world_alone", DarknessConcealmentGameTests::worldAlone);
        test("world_well", DarknessConcealmentGameTests::worldWell);
        test("symbols", DarknessConcealmentGameTests::symbols);
        test("heaven", DarknessConcealmentGameTests::heaven);
        test("mobs", DarknessConcealmentGameTests::mobs);
    }

    private static void test(String name, Consumer<GameTestHelper> what) { FUNCTIONS.register("darkness_pathway_concealment_" + name, () -> what); }

    private DarknessConcealmentGameTests() {}

    private static void mist(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 5.5, 1000);
        knows(mob, p);
        p.setPos(at(h, 1.5, 1.5));
        look(p, 90, 0);
        done(h, p, "dark_mist");
        h.assertTrue(DarkMist.isIn(p) && HiddenBody.isHidden(p) && mob.getTarget() == null, "it hides you, and they lose you");
        Spells.strike(p, mob, 10);
        near(h, lost(mob), 20, "the first blow out of it does double");
        h.runAfterDelay(4, () -> {
            h.assertTrue(!DarkMist.isIn(p) && !HiddenBody.isHidden(p), "and ends it");
            h.assertTrue(Tide.points(mob) >= 1.9, "2 Tide: " + Tide.points(mob));
            h.succeed();
        });
    }

    private static void lure(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        look(p, 90, 0);
        done(h, p, "dark_mist");
        h.assertTrue(Concealment.isHidden(p), "you are somewhere else");
        h.runAfterDelay(10, () -> {
            var left = h.getLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(3));
            h.assertTrue(left.size() == 1, "and something stands there in your place: " + left.size());
            DarkMist.lifts(p);
            h.assertTrue(!Concealment.isHidden(p) && !left.getFirst().isAlive(), "both end together");
            h.succeed();
        });
    }

    private static void ties(GameTestHelper h) {
        ServerPlayer p = player(h, 4), reader = someone(h, 3.5, 6.5);
        look(p, 90, 0);
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 400));
        done(h, p, "cut_the_ties");
        h.runAfterDelay(ConcealmentFx.TIES_CUT + 3, () -> {
            h.assertTrue(CutTheTies.isFree(p), "nobody finds you");
            h.assertTrue(!CutTheTies.isFree(reader), "it is only you");
            h.assertTrue(net.lukario.circleofinevitability.combat.Information.blocked(reader, p) && !net.lukario.circleofinevitability.combat.Information.blocked(p, reader), "whoever asks learns nothing");
            h.succeed();
        });
    }

    private static void crossOut(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 6.5, 1000), beside = mob(h, EntityTypes.VINDICATOR, 5.5, 6.5, 1000), out = mob(h, EntityTypes.VINDICATOR, -4.5, 3.5, 1000);
        mob.getAttribute(Attributes.ARMOR).setBaseValue(20);
        BlockPos wall = new BlockPos(3, 1, 10);
        h.setBlock(wall, Blocks.OAK_PLANKS);
        h.setBlock(wall.above(), Blocks.OAK_PLANKS);
        look(p, 5, 3);
        done(h, p, "cross_out");
        for (int i = 1; i < 20; i++) {
            int now = i;
            h.runAfterDelay(i, () -> look(p, 5 - 45 * now / 19f, 3));
        }
        h.runAfterDelay(26, () -> {
            double one = DarknessGrowth.CROSS.at(2) * Night.times(p);
            h.assertTrue(lost(mob) >= one - 1 && lost(beside) >= one - 1, "both are crossed out, armour or not: " + lost(mob) + ", " + lost(beside) + " of " + one);
            near(h, lost(out), 0, "not whoever is off the line");
            h.assertTrue(mob.getArmorValue() < 20, "what they wear does not protect them: " + mob.getArmorValue());
            h.assertTrue(h.getBlockState(wall).isAir() || h.getBlockState(wall.above()).isAir(), "and the wall is gone where the line went");
            h.runAfterDelay(125, () -> {
                h.assertTrue(h.getBlockState(wall).is(Blocks.OAK_PLANKS) && h.getBlockState(wall.above()).is(Blocks.OAK_PLANKS), "5 seconds later it is back");
                h.assertTrue(mob.getArmorValue() == 20, "the armour too");
                h.succeed();
            });
        });
    }

    private static void erase(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob mob = mob(h, 1.5, 7.5);
        Vec3 stood = mob.position();
        done(h, p, "erase");
        h.runAfterDelay(ConcealmentFx.DRAWN + 5, () -> {
            h.assertTrue(Exile.isExiled(mob), "it is not in the world");
            h.assertTrue(Spells.aimEnemy(p, h.getLevel(), 24) != mob, "nothing touches it");
            h.runAfterDelay(170, () -> {
                h.assertTrue(!Exile.isExiled(mob) && mob.isAlive() && mob.position().distanceTo(stood) < 2, "8 seconds later it is back: " + mob.position().distanceTo(stood));
                h.succeed();
            });
        });
    }

    private static void eraseElsewhere(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 1000);
        done(h, p, "erase");
        h.runAfterDelay(20, () -> look(p, -60, 25));
        int all = DarknessPathway.grownTime(p, 2, DarknessPathway.great(mob) ? 80 : 160);
        h.runAfterDelay(ConcealmentFx.DRAWN + all + 15, () -> {
            h.assertTrue(!Exile.isExiled(mob), "it is back");
            h.assertTrue(mob.position().distanceTo(at(h, 1.5, 7.5)) > 3 && mob.position().distanceTo(p.position()) < 10, "where you look: " + h.relativeVec(mob.position()) + " from " + h.relativeVec(p.position()));
            h.assertTrue(net.lukario.circleofinevitability.status.Misfortune.level(mob) >= 1, "with Misfortune: it is a boss, so half of 3");
            h.succeed();
        });
    }

    private static void eraseForGood(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, 1.5, 7.5);
        Kept.choose(p, "erase", "never");
        done(h, p, "erase");
        h.runAfterDelay(ConcealmentFx.DRAWN + 3, () -> {
            h.assertTrue(mob.isRemoved(), "it never was");
            h.succeed();
        });
    }

    private static void eraseYourself(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        look(p, 90, 0);
        done(h, p, "erase");
        h.runAfterDelay(ConcealmentFx.DRAWN + 3, () -> {
            h.assertTrue(Erase.isErased(p), "you are not in the world");
            p.hurtServer(h.getLevel(), h.getLevel().damageSources().generic(), 10);
            near(h, lost(p), 0, "nothing touches you");
            h.assertTrue(cast(p, "erase") == AbilityWheel.Result.FREE && !Erase.isErased(p), "the key brings you back");
            done(h, p, "erase");
            h.runAfterDelay(ConcealmentFx.DRAWN + 3, () -> {
                h.assertTrue(Erase.isErased(p), "gone again");
                SoulCore.setSpirituality(p, 0);
                Erase.second(p);
                h.assertTrue(!Erase.isErased(p), "and so does an empty bar");
                h.succeed();
            });
        });
    }

    private static void parts(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob legs = mob(h, 1.5, 5.5), head = mob(h, 4.5, 5.5), arms = mob(h, -1.5, 5.5), body = mob(h, 7.5, 5.5);
        body.getAttribute(Attributes.ARMOR).setBaseValue(20);
        Spells.faceNow(p, legs.position().add(0, .2, 0));
        done(h, p, "erase_a_part");
        h.assertTrue(Root.has(legs, RootRestriction.MOVE) && !Root.has(legs, RootRestriction.ATTACK), "no legs");
        Spells.faceNow(p, head.position().add(0, 1.8, 0));
        done(h, p, "erase_a_part");
        h.assertTrue(Blind.isBlind(head) && !Root.has(head, RootRestriction.MOVE), "no head");
        for (ConcealmentFx.Part part : new ConcealmentFx.Part[]{ConcealmentFx.Part.ARMS}) h.assertTrue(ErasePart.gone(p, h.getLevel(), arms, part), "no arms");
        h.assertTrue(Root.has(arms, RootRestriction.ATTACK), "it cannot strike");
        ErasePart.gone(p, h.getLevel(), body, ConcealmentFx.Part.BODY);
        h.assertTrue(body.getArmorValue() == 0, "armour protects nothing");
        h.runAfterDelay(175, () -> {
            h.assertTrue(!Root.has(legs, RootRestriction.MOVE) && !Blind.isBlind(head) && !Root.has(arms, RootRestriction.ATTACK) && body.getArmorValue() == 20, "8 seconds later all of it is back");
            h.succeed();
        });
    }

    private static void shot(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob mob = mob(h, 1.5, 12.5);
        ErasePart.waits(p, h.getLevel());
        Arrow arrow = new Arrow(EntityTypes.ARROW, h.getLevel());
        arrow.setOwner(mob);
        arrow.setPos(at(h, 1.5, 11).add(0, 1.4, 0));
        arrow.setDeltaMovement(0, 0, -1.2);
        h.getLevel().addFreshEntity(arrow);
        h.runAfterDelay(20, () -> {
            h.assertTrue(arrow.isRemoved() && lost(p) == 0, "that shot never existed: " + lost(p));
            h.succeed();
        });
    }

    private static void hole(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Spells.faceNow(p, at(h, 1.5, 8.5).add(0, -.02, 0));
        Mob mob = mob(h, EntityTypes.VINDICATOR, 3.5, 9.5, 1000);
        BlockPos floor = new BlockPos(1, 0, 8);
        done(h, p, "erase_a_part");
        h.runAfterDelay(12, () -> {
            h.assertTrue(h.getBlockState(floor).isAir() && h.getBlockState(new BlockPos(3, 0, 9)).isAir(), "the ground is not there: " + h.getBlockState(floor));
            h.assertTrue(h.getBlockState(new BlockPos(1, 0, 1)).is(Blocks.STONE), "but it is where you stand");
            h.assertTrue(mob.getY() < at(h, 0, 0).y - .5, "they fall");
        });
        h.runAfterDelay(240, () -> {
            h.assertTrue(h.getBlockState(floor).is(Blocks.STONE), "and then it is there again: " + h.getBlockState(floor));
            h.assertTrue(mob.isAlive() && !mob.isInWall(), "nobody is stuck in it");
            h.succeed();
        });
    }

    private static void hiddenChest(GameTestHelper h) {
        ServerPlayer p = player(h, 2), other = someone(h, 3.5, 3.5);
        BlockPos chest = new BlockPos(1, 1, 5);
        h.setBlock(chest, Blocks.CHEST);
        Spells.faceNow(p, Vec3.atCenterOf(h.absolutePos(chest)));
        done(h, p, "erase_a_part");
        h.assertTrue(HiddenBlocks.isHidden(h.getLevel(), h.absolutePos(chest)) && HiddenBlocks.isHiddenFrom(other, h.absolutePos(chest)) && !HiddenBlocks.isHiddenFrom(p, h.absolutePos(chest)), "only you see it");
        h.assertTrue(cast(p, "erase_a_part") == AbilityWheel.Result.FREE && !HiddenBlocks.isHidden(h.getLevel(), h.absolutePos(chest)), "look at it again and it is there");
        h.succeed();
    }

    private static void noSuchEffect(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, 1.5, 7.5);
        mob.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400));
        Kept.choose(p, "erase_a_part", "Regeneration");
        done(h, p, "erase_a_part");
        h.runAfterDelay(3, () -> {
            mob.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400));
            mob.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 400));
            h.assertTrue(!mob.hasEffect(MobEffects.REGENERATION) && mob.hasEffect(MobEffects.STRENGTH), "the word does not exist any more");
            h.succeed();
        });
    }

    private static void unwritten(GameTestHelper h) {
        ServerPlayer p = player(h, 2), other = someone(h, 1.5, 7.5);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 13.5, 1000);
        SoulCore.setPathway(other, DarknessPathway.PATHWAY);
        SoulCore.setSequence(other, 6);
        look(other, 0, 0);
        done(h, p, "unwritten");
        h.assertTrue(Unspoken.left(other) == 1, "one ability");
        cast(other, "knell");
        h.runAfterDelay(15, () -> {
            near(h, lost(mob), 0, "it was rubbed out before it took effect");
            h.assertTrue(Unspoken.left(other) == 0, "only one");
            done(h, other, "knell");
            h.runAfterDelay(15, () -> {
                h.assertTrue(lost(mob) > 5, "the second one works: " + lost(mob));
                h.succeed();
            });
        });
    }

    private static void reveal(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob mob = mob(h, 1.5, 7.5), gone = mob(h, 5.5, 7.5);
        Concealment.hide(mob, 1000);
        Exile.banish(gone, 1000, null, (who, sl) -> {});
        done(h, p, "reveal");
        h.runAfterDelay(30, () -> {
            h.assertTrue(!Concealment.isHidden(mob) && !Exile.isExiled(gone), "everything hidden comes out");
            h.succeed();
        });
    }

    private static void whatHappened(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob mob = mob(h, EntityTypes.HUSK, 1.5, 4.5, 3);
        Spells.strike(p, mob, 50);
        h.runAfterDelay(5, () -> {
            h.assertTrue(!mob.isAlive() && WhatHappened.near(h.getLevel(), at(h, 1.5, 4.5), 6, 1200).stream().anyMatch(one -> one.does().contains("died") || one.does().contains("killed")), "the ground remembers it: " + WhatHappened.near(h.getLevel(), at(h, 1.5, 4.5), 6, 1200));
            look(p, 0, 80);
            done(h, p, "reveal");
            h.succeed();
        });
    }

    private static void characteristic(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob mob = mob(h, 1.5, 5.5);
        BeyonderMobs.make(mob, DarknessPathway.PATHWAY, 8);
        mob.setHealth(mob.getMaxHealth() * .1f);
        done(h, p, "reveal");
        h.runAfterDelay(60, () -> {
            h.assertTrue(!BeyonderMobs.isBeyonder(mob) && mob.isAlive(), "what is left is an ordinary creature");
            boolean has = false;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) has |= !p.getInventory().getItem(i).isEmpty();
            has |= !h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(4)).isEmpty();
            h.assertTrue(has, "its characteristic is yours");
            h.succeed();
        });
    }

    /** In it, and out of it again with the key: they stay. */
    private static void world(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob mob = mob(h, 1.5, 7.5);
        UUID id = mob.getUUID();
        var home = h.getLevel();
        Vec3 stood = p.position();
        done(h, p, "concealed_world");
        h.addCleanup(ok -> ConcealedWorld.forget(p));
        h.runAfterDelay(ConcealmentFx.WORLD_TAKES + 15, () -> {
            h.assertTrue(p.level() != home && ConcealedWorld.holds(p), "you stand under a crimson moon");
            h.assertTrue(((net.minecraft.server.level.ServerLevel) p.level()).getEntity(id) instanceof LivingEntity one && ConcealedWorld.holds(one), "and so does it");
            h.assertTrue(Night.of(p) == 10, "deep night: " + Night.of(p));
            var pocket = p.level();
            h.assertTrue(cast(p, "concealed_world") == AbilityWheel.Result.FREE, "the key");
            h.runAfterDelay(10, () -> {
                h.assertTrue(p.level() == home && p.position().distanceTo(stood) < 2, "you are back");
                h.assertTrue(((net.minecraft.server.level.ServerLevel) pocket).getEntity(id) instanceof LivingEntity one && one.isAlive(), "it is not");
                h.assertTrue(cast(p, "concealed_world") == AbilityWheel.Result.FREE, "and once more");
                h.runAfterDelay(10, () -> {
                    h.assertTrue(home.getEntity(id) instanceof LivingEntity one && one.isAlive(), "you let it go");
                    home.getEntity(id).discard();
                    h.succeed();
                });
            });
        });
    }

    private static void worldAlone(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob mob = mob(h, 1.5, 7.5);
        UUID id = mob.getUUID();
        Kept.choose(p, "concealed_world", "stay");
        done(h, p, "concealed_world");
        h.addCleanup(ok -> ConcealedWorld.forget(p));
        h.runAfterDelay(ConcealmentFx.WORLD_TAKES + 15, () -> {
            h.assertTrue(p.level() == h.getLevel() && h.getLevel().getEntity(id) == null, "you stay, it is gone");
            ConcealedWorld.forget(p);
            h.runAfterDelay(5, () -> {
                h.assertTrue(h.getLevel().getEntity(id) != null, "when you leave the game it comes back");
                h.getLevel().getEntity(id).discard();
                h.succeed();
            });
        });
    }

    private static void worldWell(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob mob = mob(h, 1.5, 7.5);
        UUID id = mob.getUUID();
        done(h, p, "concealed_world");
        h.addCleanup(ok -> ConcealedWorld.forget(p));
        h.runAfterDelay(ConcealmentFx.WORLD_TAKES + 15, () -> {
            var there = (net.minecraft.server.level.ServerLevel) p.level();
            Vec3 well = ConcealedWorld.well(p);
            there.getEntity(id).teleportTo(well.x, well.y, well.z);
            h.runAfterDelay(10, () -> {
                h.assertTrue(h.getLevel().getEntity(id) != null, "the moon in the well is the way out");
                h.getLevel().getEntity(id).discard();
                h.succeed();
            });
        });
    }

    private static void symbols(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 9.5, 1000);
        done(h, p, "symbols_of_concealment_and_terror");
        h.runAfterDelay(60, () -> {
            h.assertTrue(Symbols.is(p) && HiddenBody.isHidden(p), "you are signs in the dark");
            p.hurtServer(h.getLevel(), h.getLevel().damageSources().magic(), 50);
            near(h, lost(p), 0, "nothing hits a sign");
            h.assertTrue(Moods.isInHorror(mob) && net.lukario.circleofinevitability.status.Silence.isSilenced(mob), "silent, and in Horror");
            h.assertTrue(cast(p, "symbols_of_concealment_and_terror") == AbilityWheel.Result.FREE, "the key ends it");
            h.runAfterDelay(ConcealmentFx.ARE_SIGNS + 2, () -> {
                h.assertTrue(!Symbols.is(p) && !HiddenBody.isHidden(p), "and you stand there again");
                h.succeed();
            });
        });
    }

    private static void heaven(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, 1.5, 7.5);
        Vec3 stood = p.position();
        done(h, p, "tenebrous_heaven");
        h.addCleanup(ok -> {
            TenebrousHeaven.forget(p);
            net.lukario.circleofinevitability.combat.OwnerNotes.put(h.getLevel().getServer(), "darkness_heaven", p.getUUID(), new net.minecraft.nbt.CompoundTag());
        });
        h.runAfterDelay(30, () -> {
            h.assertTrue(!net.lukario.circleofinevitability.combat.Seclusion.hidden(h.getLevel()).isEmpty(), "the place is not in the world any more");
            Kept.choose(p, "tenebrous_heaven", "throw");
            Spells.faceNow(p, mob.getBoundingBox().getCenter());
            done(h, p, "tenebrous_heaven");
            h.assertTrue(mob.position().distanceTo(stood) < 8, "it is thrown in: " + mob.position().distanceTo(stood));
            mob.teleportTo(stood.x + 70, stood.y, stood.z);
            h.runAfterDelay(12, () -> {
                h.assertTrue(mob.position().distanceTo(stood) < 64, "and does not get out: " + mob.position().distanceTo(stood));
                TenebrousHeaven.forget(p);
                Kept.choose(p, "tenebrous_heaven", "home");
                h.assertTrue(TenebrousHeaven.isFree(p), "after a restart it is still yours");
                Kept.choose(p, "tenebrous_heaven", "give");
                h.assertTrue(cast(p, "tenebrous_heaven") == AbilityWheel.Result.FREE && !TenebrousHeaven.isFree(p), "until you give it back");
                h.succeed();
            });
        });
    }

    private static void mobs(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        SoulCore.setPathway(p, "none");
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        p.setHealth(1000);
        Mob mob = mob(h, EntityTypes.HUSK, 1.5, 7.5, 1000);
        mob.setNoAi(true);
        BeyonderMobs.make(mob, DarknessPathway.PATHWAY, 2);
        mob.setTarget(p);
        int cast = 0;
        for (var one : MobAbilities.of(DarknessPathway.PATHWAY)) if (one.key() == 5) {
            cast++;
            if (!one.name().equals("Reveal")) one.cast().run(mob, p, h.getLevel());
        }
        h.assertTrue(cast == 5, "it has " + cast);
        h.assertTrue(Root.has(p, RootRestriction.MOVE), "your legs are not there");
        h.assertTrue(Root.has(mob, RootRestriction.MOVE), "it stands still while it draws");
        h.assertTrue(Unspoken.left(p) == 1 && DarkMist.isIn(mob), "a finger on your lips, and mist around it");
        h.runAfterDelay(30, () -> {
            h.assertTrue(lost(p) > 20, "crossed out: " + lost(p));
            DarkMist.lifts(mob);
            Unspoken.end(p);
            h.succeed();
        });
    }
}
