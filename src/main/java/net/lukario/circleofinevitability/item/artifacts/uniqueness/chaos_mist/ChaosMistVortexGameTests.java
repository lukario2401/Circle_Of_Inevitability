package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.status.DamageWeb;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Real-server checks for Weave the Vortex (Chaos Mist part 6) and the DamageWeb helper under it. Run with
 * -PonlyTests=chaos_mist_vortex (or chaos_mist for every part).
 */
public final class ChaosMistVortexGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("chaos_mist_vortex_web_split", () -> ChaosMistVortexGameTests::webSplit);
        FUNCTIONS.register("chaos_mist_vortex_web_single", () -> ChaosMistVortexGameTests::webSingle);
        FUNCTIONS.register("chaos_mist_vortex_web_end", () -> ChaosMistVortexGameTests::webEnd);
        FUNCTIONS.register("chaos_mist_vortex_web_death_leaves", () -> ChaosMistVortexGameTests::webDeathLeaves);
        FUNCTIONS.register("chaos_mist_vortex_needs_full_gray", () -> ChaosMistVortexGameTests::needsFullGray);
        FUNCTIONS.register("chaos_mist_vortex_no_foes", () -> ChaosMistVortexGameTests::noFoes);
        FUNCTIONS.register("chaos_mist_vortex_shares_damage", () -> ChaosMistVortexGameTests::sharesDamage);
        FUNCTIONS.register("chaos_mist_vortex_once_at_a_time", () -> ChaosMistVortexGameTests::onceAtATime);
        FUNCTIONS.register("chaos_mist_vortex_mist", () -> ChaosMistVortexGameTests::mist);
        FUNCTIONS.register("chaos_mist_vortex_blink", () -> ChaosMistVortexGameTests::blink);
        FUNCTIONS.register("chaos_mist_vortex_left", () -> ChaosMistVortexGameTests::left);
        FUNCTIONS.register("chaos_mist_vortex_all_dead", () -> ChaosMistVortexGameTests::allDead);
        FUNCTIONS.register("chaos_mist_vortex_sphere_gone", () -> ChaosMistVortexGameTests::sphereGone);
        FUNCTIONS.register("chaos_mist_vortex_dormant", () -> ChaosMistVortexGameTests::dormant);
        FUNCTIONS.register("chaos_mist_vortex_keys", () -> ChaosMistVortexGameTests::keys);
        FUNCTIONS.register("chaos_mist_vortex_leave_out", () -> ChaosMistVortexGameTests::leaveOut);
    }

    private ChaosMistVortexGameTests() {}

    private static final float EPS = .02f;

    /** A test player holding the Mist Sphere (or carrying it, per 'hold'), with 'gray' Gray. */
    private static ServerPlayer bearer(GameTestHelper h, Hold hold, double gray, String name) {
        ServerPlayer p = UniquenessTestKit.bearer(h, ChaosMist.UNIQUENESS, hold, name);
        GrayBar.set(p, gray);
        h.addCleanup(ok -> ChaosMistVortex.end(p));
        return p;
    }

    /** A zombie with no AI and 100 health at 'at' (test coordinates). */
    private static Zombie zombie(GameTestHelper h, BlockPos at) {
        return TestKit.dummy(h, EntityTypes.ZOMBIE, at, 100, 100);
    }

    private static void hit(GameTestHelper h, LivingEntity target, float amount) {
        ServerLevel sl = h.getLevel();
        target.invulnerableTime = 0;
        target.hurtServer(sl, sl.damageSources().magic(), amount);
    }

    // =========================
    // DamageWeb (the helper)
    // =========================

    /** A hit of 10 on one of three, scaled 1.2: each of the three loses 4. */
    private static void webSplit(GameTestHelper h) {
        Zombie a = zombie(h, new BlockPos(0, 1, 0)), b = zombie(h, new BlockPos(1, 1, 0)), c = zombie(h, new BlockPos(2, 1, 0));
        DamageWeb.Web web = DamageWeb.weave(List.of(a, b, c), 1.2f, 200, null);
        h.assertTrue(web != null && DamageWeb.isWoven(a) && DamageWeb.isWoven(c), "All three are woven");
        AtomicInteger splits = new AtomicInteger();
        DamageWeb.addSpreadListener((victim, w, amount, share, receivers) -> { if (w == web) splits.incrementAndGet(); });
        hit(h, a, 10f);
        h.assertTrue(TestKit.near(a.getHealth(), 96, EPS), "The struck one took its share, 4 (has " + a.getHealth() + ")");
        h.assertTrue(TestKit.near(b.getHealth(), 96, EPS) && TestKit.near(c.getHealth(), 96, EPS),
                "Each of the others took 4 too (" + b.getHealth() + ", " + c.getHealth() + ")");
        h.assertTrue(splits.get() == 1, "One split told, the passed-on shares never split again");
        h.assertTrue(TestKit.near(DamageWeb.shareOf(10, 1.2f, 3), 4, 1.0E-4), "shareOf agrees");
        web.end();
        h.succeed();
    }

    /** A web of one still makes the hit bigger. */
    private static void webSingle(GameTestHelper h) {
        Zombie a = zombie(h, new BlockPos(0, 1, 0));
        DamageWeb.Web web = DamageWeb.weave(List.of(a), 1.5f, 200, null);
        hit(h, a, 10f);
        h.assertTrue(TestKit.near(a.getHealth(), 85, EPS), "One alone takes all of the scaled hit, 15 (has " + a.getHealth() + ")");
        web.end();
        h.succeed();
    }

    /** end() frees everyone at once and runs onEnd once; after that a hit lands as it is. */
    private static void webEnd(GameTestHelper h) {
        Zombie a = zombie(h, new BlockPos(0, 1, 0)), b = zombie(h, new BlockPos(2, 1, 0));
        AtomicInteger ended = new AtomicInteger();
        DamageWeb.Web web = DamageWeb.weave(List.of(a, b), 1.2f, 200, null);
        web.onEnd(ended::incrementAndGet);
        web.end();
        web.end();
        h.assertTrue(ended.get() == 1, "onEnd ran once");
        h.assertTrue(!DamageWeb.isWoven(a) && !DamageWeb.isWoven(b) && web.ended(), "Nobody is woven after end()");
        hit(h, a, 10f);
        h.assertTrue(TestKit.near(a.getHealth(), 90, EPS) && TestKit.near(b.getHealth(), 100, EPS), "A hit after the end is not split");
        DamageWeb.Web shortWeb = DamageWeb.weave(List.of(a, b), 1f, 1, null);
        h.runAfterDelay(15, () -> {
            h.assertTrue(shortWeb != null && shortWeb.over(h.getLevel()) && !DamageWeb.isWoven(a), "A web whose time is up is over");
            h.succeed();
        });
    }

    /** A member that dies leaves; the rest stay woven and split the next hit between them. */
    private static void webDeathLeaves(GameTestHelper h) {
        Zombie a = zombie(h, new BlockPos(0, 1, 0)), b = zombie(h, new BlockPos(1, 1, 0)), c = zombie(h, new BlockPos(2, 1, 0));
        DamageWeb.Web web = DamageWeb.weave(List.of(a, b, c), 1f, 200, null);
        a.setHealth(1);
        c.kill(h.getLevel());
        h.assertTrue(!web.has(c) && web.members(h.getLevel()).size() == 2, "The dead one left the web");
        hit(h, b, 10f);
        h.assertTrue(TestKit.near(b.getHealth(), 95, EPS), "The hit is split over the two left (" + b.getHealth() + ")");
        h.assertTrue(!a.isAlive(), "Its share killed the weak one");
        h.assertTrue(web.members(h.getLevel()).size() == 1 && !web.ended(), "One left: the web still holds");
        web.end();
        h.succeed();
    }

    // =========================
    // Weaving
    // =========================

    /** It needs a full bar, and takes all of it. */
    private static void needsFullGray(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, 60, "vortex-gray");
        Zombie z = zombie(h, new BlockPos(2, 1, 1));
        h.assertTrue(!ChaosMistVortex.weave(p) && !VortexWeb.active(p) && !VortexWeb.isWoven(z), "60 Gray: no web");
        h.assertTrue(TestKit.near(GrayBar.get(p), 60), "A refusal costs nothing");
        GrayBar.set(p, 100);
        h.assertTrue(ChaosMistVortex.weave(p), "100 Gray: woven");
        h.assertTrue(TestKit.near(GrayBar.get(p), 0), "The whole bar went into it");
        h.assertTrue(VortexWeb.active(p) && VortexWeb.isWoven(z) && VortexWeb.members(p).contains(z), "The zombie is tied in");
        h.assertTrue(p.getUUID().equals(VortexWeb.ownerOf(z)), "ownerOf names the bearer");
        int left = VortexWeb.ticksLeft(p);
        h.assertTrue(left > 20 * 19 && left <= ChaosMistTuning.VORTEX_SECONDS * 20, "It holds 20 s (" + left + " ticks left)");
        h.succeed();
    }

    /** No enemy near: nothing woven, nothing spent. */
    private static void noFoes(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, 100, "vortex-none");
        h.assertTrue(ChaosMistVortex.foes(p).isEmpty() && !ChaosMistVortex.hasFoesNear(p), "Nobody in reach");
        h.assertTrue(!ChaosMistVortex.weave(p) && TestKit.near(GrayBar.get(p), 100), "No web, no Gray spent");
        h.succeed();
    }

    /** Two tied in, the bearer's hit of 10 on one: each loses 6 (10 x 1.2 / 2). */
    private static void sharesDamage(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, 100, "vortex-share");
        Zombie a = zombie(h, new BlockPos(2, 1, 0)), b = zombie(h, new BlockPos(0, 1, 2));
        h.assertTrue(ChaosMistVortex.weave(p), "Woven");
        h.assertTrue(VortexWeb.members(p).size() == 2, "Both are in it");
        ServerLevel sl = h.getLevel();
        a.invulnerableTime = 0;
        a.hurtServer(sl, sl.damageSources().indirectMagic(p, p), 10f);
        h.assertTrue(TestKit.near(a.getHealth(), 94, EPS) && TestKit.near(b.getHealth(), 94, EPS),
                "Each took 6 (" + a.getHealth() + ", " + b.getHealth() + ")");
        h.succeed();
    }

    /** One web at a time: a second sneak + R while it stands weaves nothing and costs nothing. */
    private static void onceAtATime(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, 100, "vortex-once");
        zombie(h, new BlockPos(2, 1, 0));
        h.assertTrue(ChaosMistVortex.weave(p), "Woven");
        GrayBar.set(p, 100);
        h.assertTrue(!ChaosMistVortex.weave(p) && TestKit.near(GrayBar.get(p), 100), "A second weave is refused and free");
        h.succeed();
    }

    // =========================
    // Inside the web
    // =========================

    /** Inside the web, a blow from a tied-in enemy passes through; one from outside the web lands. */
    private static void mist(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, 100, "vortex-mist");
        Zombie tied = zombie(h, new BlockPos(2, 1, 0));
        h.assertTrue(ChaosMistVortex.weave(p) && VortexWeb.inside(p), "Woven, and the bearer stands in it");
        Zombie outsider = zombie(h, new BlockPos(0, 1, 2));
        h.assertTrue(!VortexWeb.isWoven(outsider), "A zombie that came later is not tied in");
        ServerLevel sl = h.getLevel();
        float before = p.getHealth();
        p.invulnerableTime = 0;
        p.hurtServer(sl, sl.damageSources().indirectMagic(tied, tied), 6f);   // magic: no difficulty scaling
        h.assertTrue(TestKit.near(p.getHealth(), before, EPS), "The tied-in zombie's blow went through the mist");
        p.invulnerableTime = 0;
        p.hurtServer(sl, sl.damageSources().indirectMagic(outsider, outsider), 6f);
        h.assertTrue(p.getHealth() < before, "The outsider's blow landed (" + p.getHealth() + " of " + before + ")");
        h.succeed();
    }

    /** R inside the web moves the bearer and stays inside it; a second R at once waits. */
    private static void blink(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = bearer(h, Hold.HAND, 100, "vortex-blink");
        zombie(h, new BlockPos(1, 1, 2));
        h.assertTrue(ChaosMistVortex.weave(p), "Woven");
        p.setYRot(-90);                                              // looking along +x, into the open room
        p.setXRot(0);
        Vec3 before = p.position();
        VortexWeb.Woven woven = VortexWeb.of(p);
        Vec3 target = ChaosMistVortex.blinkTarget(p, woven);
        h.assertTrue(target != null && woven.contains(h.getLevel(), target), "The blink lands inside the web");
        h.assertTrue(ChaosMistVortex.blink(p), "R blinked");
        h.assertTrue(p.position().distanceTo(before) > 1.5, "The bearer moved (" + p.position().distanceTo(before) + " blocks)");
        h.assertTrue(VortexWeb.of(p).blinks() == 1, "One blink counted");
        h.assertTrue(!ChaosMistVortex.blink(p), "A second blink at once waits");
        h.assertTrue(ChaosMistKeys.Hooks.inVortex.test(p), "ChaosMistKeys sends tap R to the blink while the web stands");
        h.succeed();
    }

    // =========================
    // Early ends
    // =========================

    /** Going out of the web unravels it. */
    private static void left(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, 100, "vortex-left");
        Zombie z = zombie(h, new BlockPos(2, 1, 0));
        h.assertTrue(ChaosMistVortex.weave(p), "Woven");
        AtomicInteger told = new AtomicInteger();
        VortexWeb.onEnded((owner, woven, why) -> { if (owner == p && why == VortexWeb.End.LEFT) told.incrementAndGet(); });
        double away = ChaosMistTuning.VORTEX_SNEAK_RANGE + ChaosMistTuning.VORTEX_EDGE + ChaosMistTuning.VORTEX_LEAVE_GRACE + 3;
        p.setPos(p.getX() + away, p.getY(), p.getZ());
        h.assertTrue(ChaosMistVortex.check(p) == VortexWeb.End.LEFT, "Out of the web: it ends");
        h.assertTrue(!VortexWeb.active(p) && !VortexWeb.isWoven(z) && !DamageWeb.isWoven(z), "Nobody is tied any more");
        h.assertTrue(told.get() == 1, "The end listeners heard why");
        h.succeed();
    }

    /** When every enemy in it is dead, it ends. */
    private static void allDead(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, 100, "vortex-dead");
        Zombie a = zombie(h, new BlockPos(2, 1, 0)), b = zombie(h, new BlockPos(0, 1, 2));
        h.assertTrue(ChaosMistVortex.weave(p), "Woven");
        a.kill(h.getLevel());
        h.assertTrue(ChaosMistVortex.check(p) == null && VortexWeb.active(p), "One left alive: it holds");
        b.kill(h.getLevel());
        h.assertTrue(ChaosMistVortex.check(p) == VortexWeb.End.ALL_DEAD && !VortexWeb.active(p), "All dead: it ends");
        h.succeed();
    }

    /** Without the sphere on them, the web ends. */
    private static void sphereGone(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, 100, "vortex-gone");
        zombie(h, new BlockPos(2, 1, 0));
        h.assertTrue(ChaosMistVortex.weave(p), "Woven");
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        h.assertTrue(ChaosMistVortex.check(p) == VortexWeb.End.SPHERE_GONE && !VortexWeb.active(p), "No sphere: it ends");
        h.succeed();
    }

    // =========================
    // Dormant, keys, contracts
    // =========================

    /** Carried, not held: half as long and half the bonus (10 s, +10%). */
    private static void dormant(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.INVENTORY, 100, "vortex-dormant");
        Zombie a = zombie(h, new BlockPos(2, 1, 0)), b = zombie(h, new BlockPos(0, 1, 2));
        h.assertTrue(!ChaosMist.awake(p) && ChaosMist.carries(p), "The sphere is carried, not held");
        h.assertTrue(ChaosMistVortex.weave(p), "Woven from the inventory");
        int left = VortexWeb.ticksLeft(p);
        int full = ChaosMistTuning.VORTEX_SECONDS * 20;
        h.assertTrue(left <= full / 2 + 1 && left > full / 2 - 20, "Half as long (" + left + " ticks)");
        h.assertTrue(TestKit.near(VortexWeb.of(p).web().scale(), 1 + ChaosMistTuning.VORTEX_BONUS * ChaosMistTuning.CARRIED_POWER, 1.0E-3),
                "Half the bonus");
        hit(h, a, 10f);
        h.assertTrue(TestKit.near(a.getHealth(), 94.5, EPS) && TestKit.near(b.getHealth(), 94.5, EPS),
                "Each took 5.5 (" + a.getHealth() + ", " + b.getHealth() + ")");
        h.succeed();
    }

    /** Sneak + R through ChaosMistKeys weaves it when an enemy is near (the wiring). */
    private static void keys(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, 100, "vortex-keys");
        Zombie z = zombie(h, new BlockPos(2, 1, 0));
        ChaosMistWiring.connect();
        h.assertTrue(ChaosMistKeys.enemyNear(p), "The zombie counts as an enemy near");
        ChaosMistKeys.sneakR(p, UniquenessTestKit.carried(p, ChaosMist.UNIQUENESS));
        h.assertTrue(VortexWeb.active(p) && VortexWeb.isWoven(z), "Sneak + R wove the Vortex");
        h.succeed();
    }

    /** A mob the bearer has a deal with (Hooks.leaveOut) is never tied in. */
    private static void leaveOut(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, 100, "vortex-deal");
        Zombie friend = zombie(h, new BlockPos(2, 1, 0)), foe = zombie(h, new BlockPos(0, 1, 2));
        var before = ChaosMistVortex.Hooks.leaveOut;
        ChaosMistVortex.Hooks.leaveOut = (player, mob) -> mob == friend || before.test(player, mob);
        try {
            h.assertTrue(ChaosMistVortex.weave(p), "Woven");
            h.assertTrue(VortexWeb.isWoven(foe) && !VortexWeb.isWoven(friend), "The mob under contract was left out");
        } finally {
            ChaosMistVortex.Hooks.leaveOut = before;
        }
        h.succeed();
    }
}
