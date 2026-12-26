package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.BornAttack;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.SpellSeal;
import net.lukario.circleofinevitability.status.Unborn;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/**
 * Key 7, the group Original Sin: what an attack becomes, what each sin does, growing younger and the egg, and the next universe. The two that
 * reach 64 blocks have an environment of their own, so that no other test stands in them.
 * Run: ./gradlew runGameTestServer -PonlyTests=chaos_primogenitor_zero_*
 */
public final class PrimogenitorZeroGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("chaos_primogenitor_zero_bites", () -> PrimogenitorZeroGameTests::bites);
        FUNCTIONS.register("chaos_primogenitor_zero_shot", () -> PrimogenitorZeroGameTests::shot);
        FUNCTIONS.register("chaos_primogenitor_zero_sins", () -> PrimogenitorZeroGameTests::sins);
        FUNCTIONS.register("chaos_primogenitor_zero_egg", () -> PrimogenitorZeroGameTests::egg);
        FUNCTIONS.register("chaos_primogenitor_zero_boss", () -> PrimogenitorZeroGameTests::boss);
        FUNCTIONS.register("chaos_primogenitor_zero_years", () -> PrimogenitorZeroGameTests::years);
        FUNCTIONS.register("chaos_primogenitor_zero_universe", () -> PrimogenitorZeroGameTests::universe);
        FUNCTIONS.register("chaos_primogenitor_zero_put_out", () -> PrimogenitorZeroGameTests::putOut);
    }

    private PrimogenitorZeroGameTests() {}

    // =========================
    // Who is in them
    // =========================

    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h).namePrefix("origin-").at(0.5, 1, 0.5).spawn();
        SoulCore.setPathway(p, ChaosPrimogenitor.PATHWAY);
        SoulCore.setSequence(p, ChaosPrimogenitor.PRIMOGENITOR);
        p.getAbilities().instabuild = false;
        h.addCleanup(ok -> {
            ChaosPrimogenitor.clearState(p);
            SoulCore.setPathway(p, "none");
        });
        return p;
    }

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z, float health) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        TestKit.health(mob, health, health);
        mob.setNoGravity(true);
        h.addCleanup(ok -> mob.discard());
        return mob;
    }

    private static void strikes(LivingEntity by, LivingEntity victim, float amount) {
        victim.invulnerableTime = 0;
        victim.hurtServer((ServerLevel) victim.level(), by.damageSources().mobAttack(by), amount);
    }

    private static boolean has(LivingEntity one, double health) { return TestKit.near(one.getHealth(), health, 0.1); }

    // =========================
    // The Attack Lives
    // =========================

    /** A blow bites the hand it came from. A blast is a creature with as much health as it had damage. */
    private static void bites(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        Mob pig = mob(h, EntityTypes.PIG, 0.5, 0.5, 40), spider = mob(h, EntityTypes.SPIDER, 1.8, 0.5, 40);
        PrimogenitorSin.attacksComeAlive(pig, sl);
        h.assertTrue(PrimogenitorSin.attacksLive(pig), "They live");
        strikes(spider, pig, 10);
        h.assertTrue(has(pig, 40) && has(spider, 30), "It bites: pig " + pig.getHealth() + ", spider " + spider.getHealth());
        pig.invulnerableTime = 0;
        pig.hurtServer(sl, sl.damageSources().explosion(spider, spider), 14);
        List<Mob> born = Construct.ofOwner(pig, "chaos_primogenitor_born");
        h.assertTrue(has(pig, 40) && born.size() == 1 && has(born.getFirst(), 14), "One creature, with 14 health: " + born);
        h.assertTrue(BornAttack.elementOf(born.getFirst()).equals("force"), "Of force: " + BornAttack.elementOf(born.getFirst()));
        born.forEach(Mob::discard);
        h.succeed();
    }

    /** An arrow stops, turns round and comes down on whoever shot it. */
    private static void shot(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        Mob pig = mob(h, EntityTypes.PIG, 0.5, 1.5, 40), spider = mob(h, EntityTypes.SPIDER, 2.4, 1.5, 40);
        PrimogenitorSin.attacksComeAlive(pig, sl);
        Arrow arrow = new Arrow(sl, spider, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
        Vec3 from = h.absoluteVec(new Vec3(1.6, 1.5, 1.5)), to = pig.getBoundingBox().getCenter();
        arrow.setPos(from.x, from.y, from.z);
        arrow.shoot(to.x - from.x, to.y - from.y, to.z - from.z, 1.5f, 0);
        sl.addFreshEntity(arrow);
        h.runAfterDelay(50, () -> {
            h.assertTrue(has(pig, 40) && spider.getHealth() < 40, "It came back: pig " + pig.getHealth() + ", spider " + spider.getHealth());
            h.assertTrue(arrow.isRemoved(), "And the old one is gone");
            h.succeed();
        });
    }

    // =========================
    // Original Sin
    // =========================

    /** Two for the body, then the mind, then the spirit, and the seventh makes it a child. Whoever does nothing is not touched. */
    private static void sins(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h);
        Mob spider = mob(h, EntityTypes.SPIDER, 1.5, 2.4, 100), cow = mob(h, EntityTypes.COW, 2.5, 2.5, 100), calm = mob(h, EntityTypes.SPIDER, 2.5, 0.5, 100);
        cow.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);                      // thrown out of its reach, no blow of the spider's would be one
        PrimogenitorSin.wakeSin(p, sl);
        for (int i = 1; i <= 7; i++) {
            int sins = i;
            h.runAfterDelay(i * 3L, () -> {
                strikes(spider, cow, 1);
                int now = PrimogenitorSin.sinsOf(p, spider);
                h.assertTrue(now == sins % 7, "Sin " + sins + ", counted " + now);
                if (sins == 2) h.assertTrue(TestKit.near(spider.getHealth(), 92, 0.6), "Twice 4% of its health is gone, has " + spider.getHealth());
            });
        }
        h.runAfterDelay(26, () -> {
            h.assertTrue(PrimogenitorChildren.isChildOf(spider, p), "It calls them mother");
            h.assertTrue(PrimogenitorSin.sinsOf(p, calm) == 0 && PrimogenitorSin.sinsOf(p, cow) == 0, "Whoever does no harm has no sin");
            h.succeed();
        });
    }

    // =========================
    // Unborn
    // =========================

    /** Younger in five steps, then an egg, and out of the egg comes the same creature as a child. */
    private static void egg(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h);
        Mob cow = mob(h, EntityTypes.COW, 2, 2, 30);
        AABB room = h.getBounds().inflate(1);
        h.assertTrue(PrimogenitorUnborn.undo(p, cow, sl) && !PrimogenitorUnborn.undo(p, cow, sl), "Once at a time");
        h.runAfterDelay(85, () -> {
            h.assertTrue(Unborn.step(cow) == 2 && TestKit.near(cow.getAttributeValue(Attributes.SCALE), 4 / 6.0, 0.01), "Two sixths smaller: " + cow.getAttributeValue(Attributes.SCALE));
            h.assertTrue(TestKit.near(Enfeebled.cut(cow), 0.3, 0.001), "And weaker: " + Enfeebled.cut(cow));
        });
        h.runAfterDelay(210, () -> {
            List<ItemEntity> eggs = sl.getEntitiesOfClass(ItemEntity.class, room);
            h.assertTrue(cow.isRemoved() && eggs.size() == 1, "An egg lies there: " + eggs);
            ItemStack egg = eggs.getFirst().getItem().copy();
            eggs.getFirst().discard();
            Mob child = PrimogenitorEggItem.hatch(p, egg, sl, h.absoluteVec(new Vec3(1.8, 1, 1.8)));
            h.assertTrue(child != null && child.getType() == EntityTypes.COW && PrimogenitorChildren.isChildOf(child, p), "It hatches as their child: " + child);
            h.assertTrue(TestKit.near(child.getMaxHealth(), 30, 0.1) && TestKit.near(child.getAttributeValue(Attributes.SCALE), 1, 0.01), "Whole, as it was");
            h.succeed();
        });
    }

    /** A boss is itself again after half of it, has lost a tenth of its health and does 40% less. */
    private static void boss(GameTestHelper h) {
        ServerPlayer p = player(h);
        Mob boss = mob(h, EntityTypes.SPIDER, 2, 2, 400);
        PrimogenitorUnborn.undo(p, boss, h.getLevel());
        h.runAfterDelay(110, () -> {
            h.assertTrue(!Unborn.isGoing(boss) && TestKit.near(boss.getAttributeValue(Attributes.SCALE), 1, 0.01), "Itself again");
            h.assertTrue(TestKit.near(boss.getHealth(), 360, 1) && TestKit.near(Enfeebled.cut(boss), 0.4, 0.001), "Hurt and weak: " + boss.getHealth() + ", " + Enfeebled.cut(boss));
            h.succeed();
        });
    }

    /** A Beyonder loses its Sequences one by one. 40 damage to whoever does it, and all of it is back. */
    private static void years(GameTestHelper h) {
        ServerPlayer p = player(h);
        Mob spider = mob(h, EntityTypes.SPIDER, 2, 2, 100);
        BeyonderMobs.make(spider, ChaosPrimogenitor.PATHWAY, 6);
        TestKit.health(spider, 100, 100);
        AbilityWheel.Entry sow = ChaosPrimogenitor.SOWER_KEY.entry("sow"), mow = ChaosPrimogenitor.GARDENER_KEY.entry("mow");
        PrimogenitorUnborn.undo(p, spider, h.getLevel());
        h.runAfterDelay(45, () -> {
            h.assertTrue(sealed(spider, ChaosPrimogenitor.SOWER_KEY, sow) && !sealed(spider, ChaosPrimogenitor.GARDENER_KEY, mow), "Sequence 6 is gone, 8 is not");
            PrimogenitorUnborn.hurt(p, 39);
        });
        h.runAfterDelay(50, () -> {
            h.assertTrue(Unborn.isGoing(spider), "39 is not enough");
            PrimogenitorUnborn.hurt(p, 1);
        });
        h.runAfterDelay(55, () -> {
            h.assertTrue(!Unborn.isGoing(spider) && !sealed(spider, ChaosPrimogenitor.SOWER_KEY, sow), "It can sow again");
            h.assertTrue(TestKit.near(spider.getAttributeValue(Attributes.SCALE), 1, 0.01) && Enfeebled.cut(spider) == 0, "And is as big and strong as it was");
            h.succeed();
        });
    }

    private static boolean sealed(Mob one, AbilityWheel wheel, AbilityWheel.Entry entry) {
        return SpellSeal.ticksLeft(one, new net.lukario.circleofinevitability.combat.Casts.Cast(one.getUUID(), "", ChaosPrimogenitor.PATHWAY, 0, false, wheel, entry, null, "", Vec3.ZERO, 0)) > 0;
    }

    // =========================
    // The Next Universe
    // =========================

    /** Deaths and children feed it. Cast again it is born: enemies burn, a boss half as much, and nothing of theirs dies. */
    private static void universe(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h);
        h.assertTrue(PrimogenitorUniverse.damage(0) == 100 && PrimogenitorUniverse.damage(400) == 200 && PrimogenitorUniverse.damage(5000) == 350, "1 more for each 4, up to 350");
        Mob cow = mob(h, EntityTypes.COW, 1.5, 0.5, 40), pig = mob(h, EntityTypes.PIG, 0.5, 2.5, 20);
        h.assertTrue(PrimogenitorChildren.adopt(p, pig, sl), "A child");
        h.assertTrue(PrimogenitorUniverse.theNextUniverse(p, sl) == AbilityWheel.Result.DONE && PrimogenitorUniverse.isUp(p), "It grows");
        cow.kill(sl);
        h.assertTrue(PrimogenitorUniverse.fed(p) == 40, "Fed with the cow: " + PrimogenitorUniverse.fed(p));
        int life = PrimogenitorLife.amount(p);
        PrimogenitorUniverse.send(PrimogenitorUniverse.of(p));
        int fed = 40 + 40 + Math.min(life, PrimogenitorUniverse.LIFE_A_SECOND);
        h.assertTrue(PrimogenitorUniverse.fed(p) == fed && pig.isRemoved(), "And a child counts twice: " + PrimogenitorUniverse.fed(p) + " of " + fed);
        Mob second = mob(h, EntityTypes.PIG, 0.5, 2.5, 20), spider = mob(h, EntityTypes.SPIDER, 2.5, 2.5, 150), boss = mob(h, EntityTypes.SPIDER, 2.5, 0.5, 400), calm = mob(h, EntityTypes.COW, 1.5, 1.5, 20);
        PrimogenitorChildren.adopt(p, second, sl);
        second.setHealth(5);
        h.assertTrue(PrimogenitorUniverse.theNextUniverse(p, sl) == AbilityWheel.Result.FREE && !PrimogenitorUniverse.isUp(p), "Born, for nothing");
        float damage = PrimogenitorUniverse.damage(fed);
        h.assertTrue(TestKit.near(spider.getHealth(), 150 - damage, 1) && TestKit.near(boss.getHealth(), 400 - damage / 2, 1), "Enemies burn: " + spider.getHealth() + ", " + boss.getHealth());
        h.assertTrue(has(second, 20) && has(calm, 20), "A child is newborn, a cow that harms nobody is left alone");
        strikes(spider, second, 1000);
        h.assertTrue(second.isAlive() && has(second, 1), "Nothing of theirs can die: " + second.getHealth());
        h.assertTrue(PrimogenitorChildren.isChildOf(second, p) && Spells.isFriend(p, second), "And it is still theirs");
        h.succeed();
    }

    /** Only enemies can strike it. Put out, half of its caster's health is gone and nothing is born. */
    private static void putOut(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        Mob pig = mob(h, EntityTypes.PIG, 0.5, 0.5, 40), spider = mob(h, EntityTypes.SPIDER, 2.4, 2.4, 100);
        h.assertTrue(PrimogenitorUniverse.begin(pig, sl), "Any creature can carry one");
        Mob body = PrimogenitorUniverse.bodyOf(pig);
        h.assertTrue(body != null && has(body, 300), "300 health: " + (body == null ? "no body" : body.getHealth()));
        strikes(pig, body, 50);
        body.invulnerableTime = 0;
        body.hurtServer(sl, sl.damageSources().inWall(), 50);
        h.assertTrue(has(body, 300), "Neither its caster nor a wall hurts it");
        strikes(spider, body, 100);
        h.assertTrue(has(body, 200), "An enemy does: " + body.getHealth());
        strikes(spider, body, 1000);
        h.runAfterDelay(3, () -> {
            h.assertTrue(!PrimogenitorUniverse.isUp(pig) && has(pig, 20), "It is out, and so is half of its caster: " + pig.getHealth());
            h.assertTrue(has(spider, 100), "And nothing burns: " + spider.getHealth());
            h.succeed();
        });
    }
}
