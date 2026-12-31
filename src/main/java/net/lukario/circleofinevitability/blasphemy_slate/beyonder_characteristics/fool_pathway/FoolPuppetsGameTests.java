package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.FalseBody;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Parasite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolKeysGameTests.*;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolShapesGameTests.strikes;

/** Key 5, Puppetry. */
public final class FoolPuppetsGameTests {

    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);

    static {
        test("takes", FoolPuppetsGameTests::takes);
        test("torn", FoolPuppetsGameTests::torn);
        test("glance", FoolPuppetsGameTests::glance);
        test("led", FoolPuppetsGameTests::led);
        test("boss", FoolPuppetsGameTests::boss);
        test("most", FoolPuppetsGameTests::most);
        test("pull", FoolPuppetsGameTests::pull);
        test("knot", FoolPuppetsGameTests::knot);
        test("cut", FoolPuppetsGameTests::cut);
        test("fights", FoolPuppetsGameTests::fights);
        test("lives", FoolPuppetsGameTests::lives);
        test("carries", FoolPuppetsGameTests::carries);
        test("takes_for_you", FoolPuppetsGameTests::takesForYou);
        test("word", FoolPuppetsGameTests::word);
        test("eyes", FoolPuppetsGameTests::eyes);
        test("body_struck", FoolPuppetsGameTests::bodyStruck);
        test("worm", FoolPuppetsGameTests::worm);
        test("worm_dies", FoolPuppetsGameTests::wormDies);
        test("change", FoolPuppetsGameTests::change);
        test("change_saves", FoolPuppetsGameTests::changeSaves);
        test("change_wounds", FoolPuppetsGameTests::changeWounds);
        test("old_threads", FoolPuppetsGameTests::oldThreads);
        test("bread", FoolPuppetsGameTests::bread);
        test("battlefield", FoolPuppetsGameTests::battlefield);
        test("concept", FoolPuppetsGameTests::concept);
        test("too_far", FoolPuppetsGameTests::tooFar);
        test("mob", FoolPuppetsGameTests::mobTakes);
    }

    private static void test(String name, Consumer<GameTestHelper> what) { FUNCTIONS.register("fool_pathway_puppets_" + name, () -> what); }

    private FoolPuppetsGameTests() {}

    private static Mob puppet(GameTestHelper h, ServerPlayer p, double x, double z) {
        Mob mob = mob(h, EntityTypes.HUSK, x, z, 100);
        h.assertTrue(Puppets.takes(p, mob) && Puppets.isOf(mob, p) && Puppets.of(p).contains(mob), "it is yours");
        return mob;
    }

    private static void takes(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Mob mob = mob(h, 1.5, 7.5);
        FiveEyes.shut(p, mob, 2);
        done(h, p, "take_the_threads");
        TakeThreads.Hold hold = TakeThreads.of(p, mob);
        h.assertTrue(hold != null, "its threads are on their way");
        h.runAfterDelay(20, () -> h.assertTrue(!hold.inHand() && TakeThreads.strikes(mob) == 1, "not yet: " + hold.ticks));
        h.runAfterDelay(90, () -> h.assertTrue(hold.inHand() && TakeThreads.strikes(mob) < .7f && net.lukario.circleofinevitability.status.Tempo.of(mob) < .7, "in your hand it is slower and weaker"));
        h.onEachTick(() -> { if (h.getTick() % 40 == 0) FiveEyes.shut(p, mob, Math.max(0, 2 - FiveEyes.of(mob))); });
        h.succeedWhen(() -> {
            h.assertTrue(Puppets.isOf(mob, p) && Puppets.count(p) == 1, "and then it is yours");
            h.assertTrue(h.getTick() > 150, "not so fast: " + h.getTick());
        });
    }

    private static void torn(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Mob mob = mob(h, 1.5, 7.5);
        done(h, p, "take_the_threads");
        h.runAfterDelay(10, () -> {
            strikes(p, mob, 5);
            h.assertTrue(TakeThreads.of(p, mob) != null, "a scratch tears nothing");
            PullAThread.pulls(p, p.level(), mob);
            h.runAfterDelay(10, () -> {
                h.assertTrue(lost(mob) > 30 && TakeThreads.of(p, mob) != null, "nor does your own pull");
                strikes(p, mob, 15);
                h.assertTrue(TakeThreads.of(p, mob) == null, "a tenth of its health does");
                h.succeed();
            });
        });
    }

    private static void glance(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, 1.5, 7.5);
        done(h, p, "take_the_threads");
        h.runAfterDelay(2, () -> {
            h.assertTrue(Puppets.isOf(mob, p), "it is enough that you look at them");
            h.assertTrue(Spells.isFriend(p, mob) && !Spells.isEnemy(mob, p), "and it is on your side");
            Puppets.letsGo(mob);
            h.assertTrue(!mob.isAlive() && Puppets.count(p) == 0, "let go it is as dead as it was");
            h.succeed();
        });
    }

    private static void led(GameTestHelper h) {
        ServerPlayer p = player(h, 0), who = someone(h, 1.5, 7.5);
        ticks(h, who);
        TakeThreads.now(p, who);
        look(p, 90, 0);
        h.runAfterDelay(10, () -> h.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(who.getYRot() - 90)) < 5 && Root.isRooted(who), "they look where you look: " + who.getYRot()));
        h.runAfterDelay(70, () -> {
            h.assertTrue(lost(who) > 22 && lost(who) <= 25, "a quarter of their health: " + lost(who));
            h.assertTrue(!Puppets.is(who) && TakeThreads.why(p, who) != null, "never a puppet, and not again so soon");
            h.succeed();
        });
    }

    private static void boss(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, EntityTypes.WITHER, 1.5, 8.5, 300);
        TakeThreads.now(p, mob);
        h.runAfterDelay(66, () -> {
            h.assertTrue(!Puppets.is(mob) && lost(mob) >= 29 && lost(mob) < 40, "it loses a tenth and stays its own: " + lost(mob));
            h.succeed();
        });
    }

    private static void most(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        puppet(h, p, 1.5, 7.5);
        Mob other = mob(h, 4.5, 7.5);
        h.assertTrue(Puppets.most(p) == 1 && !Puppets.takes(p, other), "one until the potion is digested");
        SoulCore.setSequence(p, 4);
        h.assertTrue(Puppets.most(p) == 8 && Puppets.takes(p, other) && Puppets.count(p) == 2, "and then eight");
        h.succeed();
    }

    private static void pull(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        Mob mob = mob(h, 1.5, 7.5);
        mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        done(h, p, "pull_a_thread");
        h.runAfterDelay(10, () -> {
            near(h, lost(mob), 22, "armour does not help");
            h.succeed();
        });
    }

    private static void knot(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Mob mob = mob(h, 1.5, 7.5), other = mob(h, 5.5, 7.5);
        done(h, p, "pull_a_thread");
        h.runAfterDelay(10, () -> {
            near(h, lost(mob), 30, "at 4");
            near(h, lost(other), 30, "and the one it is tied to");
            h.succeed();
        });
    }

    private static void cut(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 140);
        done(h, p, "pull_a_thread");
        h.runAfterDelay(10, () -> {
            h.assertTrue(!mob.isAlive(), "it falls over dead");
            h.succeed();
        });
    }

    private static void fights(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Mob cow = mob(h, EntityTypes.COW, 1.5, 4.5, 60), enemy = mob(h, 1.5, 7.5);
        cow.setNoAi(false);
        h.assertTrue(Puppets.takes(p, cow), "a cow is a puppet as well");
        strikes(p, enemy, 1);
        p.setLastHurtMob(enemy);
        h.succeedWhen(() -> h.assertTrue(lost(enemy) > 3, "it attacks whoever you strike: " + lost(enemy)));
    }

    private static void lives(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        Mob puppet = puppet(h, p, 1.5, 7.5);
        GiveAnOrder.gives(p, puppet, ThreadsFx.Order.LIVE, true);
        h.runAfterDelay(30, () -> {
            h.assertTrue(Orders.of(puppet) == ThreadsFx.Order.LIVE && Lies.is(puppet) != null, "it lives, and that is a Lie");
            GiveAnOrder.gives(p, puppet, ThreadsFx.Order.GUARD, true);
            h.runAfterDelay(12, () -> {
                h.assertTrue(Orders.of(puppet) == ThreadsFx.Order.GUARD && Lies.is(puppet) == null, "it stands guard, and that is none");
                h.succeed();
            });
        });
    }

    private static void carries(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        h.setBlock(new BlockPos(6, 1, 6), Blocks.CHEST);
        Mob puppet = puppet(h, p, 5.5, 7.5);
        ItemEntity item = new ItemEntity(p.level(), at(h, 4.8, 7.5).x, at(h, 4.8, 7.5).y, at(h, 4.8, 7.5).z, new ItemStack(Items.DIAMOND, 3));
        item.setNoPickUpDelay();
        p.level().addFreshEntity(item);
        Orders.set(p, puppet, ThreadsFx.Order.CARRY, Vec3.atCenterOf(h.absolutePos(new BlockPos(6, 1, 6))));
        h.succeedWhen(() -> h.assertTrue(p.level().getBlockEntity(h.absolutePos(new BlockPos(6, 1, 6))) instanceof ChestBlockEntity chest && chest.countItem(Items.DIAMOND) == 3, "into the chest"));
    }

    private static void takesForYou(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob puppet = puppet(h, p, 1.5, 7.5), mob = mob(h, 5.5, 7.5);
        Orders.set(p, puppet, ThreadsFx.Order.TAKE, puppet.position());
        h.runAfterDelay(20, () -> h.assertTrue(TakeThreads.of(puppet, mob) != null, "it has begun"));
        h.succeedWhen(() -> h.assertTrue(Puppets.isOf(mob, p), "and it is yours"));
    }

    private static void word(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, 1.5, 7.5);
        Kept.choose(p, "give_an_order", "word_Stop");
        done(h, p, "give_an_order");
        h.assertTrue(Root.isRooted(mob), "it obeys");
        Kept.choose(p, "give_an_order", "fight");
        h.succeed();
    }

    private static void eyes(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Vec3 home = p.position();
        Mob puppet = puppet(h, p, 1.5, 7.5), enemy = mob(h, 1.5, 12.5);
        done(h, p, "through_its_eyes");
        h.assertTrue(ThroughItsEyes.in(p) == puppet && FalseBody.of(p).size() == 1, "you are in it, and your body stands there");
        h.runAfterDelay(20, () -> {
            h.assertTrue(ThroughItsEyes.in(p) == puppet, "and stay there");
            float before = p.getHealth();
            strikes(enemy, puppet, 20);
            near(h, before - p.getHealth(), 5, "you feel a quarter of it");
            look(p, 0, 0);
            cast(p, "air_bullet");
            h.runAfterDelay(12, () -> {
                h.assertTrue(lost(enemy) > 5, "what you cast comes out of its hands: " + lost(enemy));
                cast(p, "through_its_eyes");
                h.runAfterDelay(4, () -> {
                    h.assertTrue(!Parasite.isInside(p) && p.position().distanceTo(home) < 1 && FalseBody.of(p).isEmpty() && !p.isSpectator(), "and you are home: " + p.position() + ", " + home);
                    h.succeed();
                });
            });
        });
    }

    private static void bodyStruck(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Vec3 home = p.position();
        puppet(h, p, 1.5, 7.5);
        Mob enemy = mob(h, 4.5, 1.5);
        done(h, p, "through_its_eyes");
        h.runAfterDelay(5, () -> {
            for (LivingEntity body : FalseBody.of(p)) strikes(enemy, body, 1000);
            h.runAfterDelay(4, () -> {
                h.assertTrue(!Parasite.isInside(p) && p.position().distanceTo(home) < 1, "you are thrown back into it");
                h.assertTrue(p.isAlive() && lost(p) > 40, "and it hurts: " + lost(p));
                h.succeed();
            });
        });
    }

    private static void worm(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Mob puppet = puppet(h, p, 1.5, 5.5), enemy = mob(h, EntityTypes.VINDICATOR, 1.5, 9.5, 300);
        done(h, p, "worm_of_spirit");
        h.assertTrue(WormOfSpirit.has(puppet) && WormOfSpirit.free(p) == 3, "three are left");
        h.assertTrue(FoolPathway.sequenceOf(puppet) == 4 && PuppetPowers.share(puppet) == .5f, "half as strong as you");
        p.setLastHurtMob(enemy);
        enemy.setLastHurtByMob(p);
        SoulCore.setSpirituality(p, 1000000);
        float had = Spells.spiritualityOf(p);
        h.succeedWhen(() -> {
            h.assertTrue(lost(enemy) > 5, "it uses your abilities: " + lost(enemy));
            h.assertTrue(Spells.spiritualityOf(p) < had, "for your spirituality");
        });
    }

    private static void wormDies(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Mob puppet = puppet(h, p, 1.5, 5.5);
        WormOfSpirit.gives(p, p.level(), puppet);
        puppet.kill(p.level());
        h.assertTrue(!puppet.isAlive() && WormOfSpirit.free(p) == 3 && Puppets.count(p) == 0, "the worm is gone for a minute");
        near(h, lost(p), p.getMaxHealth() / 20, "a twentieth of your health");
        SoulCore.setSequence(p, 2);
        Mob second = puppet(h, p, 1.5, 6.5);
        WormOfSpirit.gives(p, p.level(), second);
        strikes(p, second, 0);
        second.hurtServer(p.level(), second.damageSources().generic(), 10000);
        h.assertTrue(second.isAlive() && Puppets.isOf(second, p), "from 2 on it gets up again");
        second.invulnerableTime = 0;
        second.hurtServer(p.level(), second.damageSources().generic(), 10000);
        h.assertTrue(!second.isAlive(), "once");
        h.succeed();
    }

    private static void change(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Mob puppet = puppet(h, p, 5.5, 9.5);
        Vec3 here = p.position(), there = puppet.position();
        done(h, p, "change_places");
        h.runAfterDelay(8, () -> {
            h.assertTrue(p.position().distanceTo(there) < 1.5 && puppet.position().distanceTo(here) < 1.5, "you are there, and it is here");
            h.succeed();
        });
    }

    private static void changeSaves(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Mob puppet = puppet(h, p, 5.5, 9.5), enemy = mob(h, 1.5, 5.5);
        Vec3 there = puppet.position();
        p.setHealth(10);
        strikes(enemy, p, 60);
        h.runAfterDelay(4, () -> {
            h.assertTrue(p.isAlive() && p.position().distanceTo(there) < 1.5, "you stand where it stood: " + p.isAlive() + p.getHealth() + p.position() + there + p.getLastDamageSource());
            h.assertTrue(!puppet.isAlive(), "and it is dead");
            h.succeed();
        });
    }

    private static void changeWounds(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob puppet = puppet(h, p, 5.5, 9.5);
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 400));
        p.setHealth(p.getMaxHealth() - 40);                                                       // (up to twice 3% of it may grow back first)
        done(h, p, "change_places");
        h.runAfterDelay(8, () -> {
            h.assertTrue(!p.hasEffect(MobEffects.POISON) && lost(p) < 2, "you have left it there: " + lost(p));
            h.assertTrue(lost(puppet) >= 32, "and it has your wounds: " + lost(puppet));
            h.succeed();
        });
    }

    private static void drop(ServerPlayer p, Vec3 at, ItemStack stack) {
        ItemEntity item = new ItemEntity(p.level(), at.x, at.y, at.z, stack);
        item.setDeltaMovement(Vec3.ZERO);
        p.level().addFreshEntity(item);
    }

    private static void oldThreads(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob mob = mob(h, 1.5, 7.5);
        h.setBlock(new BlockPos(2, 1, 7), Blocks.OAK_FENCE);
        drop(p, at(h, 5.5, 9.5), new ItemStack(Items.BONE));
        done(h, p, "old_threads");
        h.runAfterDelay(12, () -> h.assertTrue(Root.isRooted(mob), "the fence takes hold of it"));
        h.runAfterDelay(30, () -> {
            var up = p.level().getEntitiesOfClass(Skeleton.class, new AABB(at(h, 5.5, 9.5), at(h, 5.5, 9.5)).inflate(6), one -> Marionette.isMarionetteOf(one, p));
            h.assertTrue(up.size() == 1, "a Skeleton gets up and serves you: " + up.size());
            up.forEach(net.minecraft.world.entity.Entity::discard);
            h.succeed();
        });
    }

    private static void bread(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob mob = mob(h, 1.5, 7.5);
        drop(p, at(h, 1.5, 7.9), new ItemStack(Items.BREAD));
        done(h, p, "old_threads");
        h.succeedWhen(() -> h.assertTrue(Puppets.isOf(mob, p), "whoever eats it is yours"));
    }

    private static void battlefield(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, EntityTypes.HUSK, 1.5, 7.5, 20);
        Vec3 there = mob.position();
        mob.kill(p.level());
        h.runAfterDelay(5, () -> done(h, p, "old_threads"));
        h.runAfterDelay(30, () -> {
            var up = p.level().getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Husk.class, new AABB(there, there).inflate(8), one -> Marionette.isMarionetteOf(one, p));
            h.assertTrue(up.size() == 1, "everybody gets up who ever died there: " + up.size());
            up.forEach(net.minecraft.world.entity.Entity::discard);
            h.succeed();
        });
    }

    private static void concept(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, 1.5, 7.5);
        Zone zone = Zone.at(mob.position(), 5).lasts(200);
        zone.open(mob, p.level(), "fool_test");
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 400));
        done(h, p, "threads_of_a_concept");
        h.assertTrue(!p.hasEffect(MobEffects.POISON) && mob.hasEffect(MobEffects.POISON), "the curse is its own");
        h.runAfterDelay(16, () -> {
            h.assertTrue(zone.reading().reader() == p, "and so is its field");
            h.succeed();
        });
    }

    private static void tooFar(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        Mob puppet = puppet(h, p, 1.5, 7.5);
        h.runAfterDelay(25, () -> {
            Puppets.list(p).getCompoundOrEmpty(puppet.getStringUUID()).putInt("away", Puppets.ALONE);
            h.runAfterDelay(25, () -> {
                h.assertTrue(puppet.isAlive() && Puppets.count(p) == 1, "as long as you are near nothing happens");
                Puppets.list(p).remove(puppet.getStringUUID());
                Puppets.joins(puppet);
                h.runAfterDelay(3, () -> {
                    h.assertTrue(!puppet.isAlive(), "one that nobody holds falls over dead");
                    h.succeed();
                });
            });
        });
    }

    private static void mobTakes(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        SoulCore.setPathway(p, "none");
        Mob mob = mob(h, 1.5, 5.5);
        TakeThreads.Hold hold = TakeThreads.begins(mob, mob, p);
        h.assertTrue(TakeThreads.by(mob).contains(hold), "you get slower and do not know why");
        h.runAfterDelay(5, () -> {
            strikes(mob, p, 20);
            h.assertTrue(TakeThreads.by(mob).isEmpty(), "let something hurt you");
            h.succeed();
        });
    }
}
