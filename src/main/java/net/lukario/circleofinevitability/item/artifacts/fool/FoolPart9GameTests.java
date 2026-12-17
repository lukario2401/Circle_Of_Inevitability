package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Graft;
import net.lukario.circleofinevitability.combat.StandBack;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.RedPriest;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/**
 * Real-server checks for the Fool's part 9 powers (Miracle and Wishes, Resurrection, Grafting) and the shared helpers
 * they stand on (StandBack, Graft). The boons are called directly with a Wielder of an existing uniqueness (Red
 * Priest), so they run before part 1 has registered them on the Fool. Named artifact_fool_*, so -PartifactTests runs them.
 */
public final class FoolPart9GameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("artifact_fool_wishes", () -> FoolPart9GameTests::wishes);
        FUNCTIONS.register("artifact_fool_miracle", () -> FoolPart9GameTests::miracle);
        FUNCTIONS.register("artifact_fool_oddities", () -> FoolPart9GameTests::oddities);
        FUNCTIONS.register("artifact_fool_resurrection", () -> FoolPart9GameTests::resurrection);
        FUNCTIONS.register("artifact_fool_graft_blow", () -> FoolPart9GameTests::graftBlow);
        FUNCTIONS.register("artifact_fool_graft_shot", () -> FoolPart9GameTests::graftShot);
        FUNCTIONS.register("artifact_helpers_stand_back", () -> FoolPart9GameTests::standBack);
    }
    private FoolPart9GameTests() {}

    private static final Uniqueness U = RedPriest.UNIQUENESS;

    private static Wielder wielder(GameTestHelper h, String name) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, UniquenessTestKit.Hold.HAND, name);
        return UniquenessTestKit.wielder(p, U);
    }

    /** A hostile killed near a villager is a Wish; enough of them make the next death a miracle; never past the cap. */
    private static void wishes(GameTestHelper h) {
        Wielder w = wielder(h, "fool-wishes");
        TestKit.dummy(h, EntityTypes.VILLAGER, new BlockPos(1, 1, 1));
        Mob zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(0, 1, 0));
        Mob cow = TestKit.dummy(h, EntityTypes.COW, new BlockPos(2, 1, 2));
        h.assertTrue(FoolMiracle.wishFor(w.level(), zombie), "A zombie killed by a villager counts");
        h.assertTrue(!FoolMiracle.wishFor(w.level(), cow), "A cow is no hostile");
        h.assertTrue(!FoolMiracle.wishFor(w.level(), w.player()), "A player never counts");

        for (int i = 0; i < FoolMiracle.WISHES_NEEDED - 1; i++) FoolMiracle.BOON.killed(w, zombie);
        h.assertTrue(!FoolMiracle.ready(w), "One Wish short is not ready");
        FoolMiracle.BOON.killed(w, zombie);
        h.assertTrue(FoolMiracle.ready(w) && FoolMiracle.wishes(w) == FoolMiracle.WISHES_NEEDED, "Enough Wishes make it ready");
        for (int i = 0; i < 20; i++) FoolMiracle.BOON.killed(w, zombie);
        h.assertTrue(FoolMiracle.wishes(w) == FoolMiracle.WISHES_MAX, "Wishes stop at the cap");
        FoolMiracle.BOON.killed(w, cow);
        h.assertTrue(FoolMiracle.wishes(w) == FoolMiracle.WISHES_MAX, "A cow adds nothing");
        h.succeed();
    }

    /** With enough Wishes a death is turned away at full health, the Wishes are spent, foes thrown; /kill is never cheated. */
    private static void miracle(GameTestHelper h) {
        Wielder w = wielder(h, "fool-miracle");
        ServerPlayer p = w.player();
        ServerLevel sl = h.getLevel();
        h.assertTrue(!FoolMiracle.BOON.savesFromDeath(w, sl.damageSources().generic()), "No Wishes, no miracle");

        FoolMiracle.setWishes(w, FoolMiracle.WISHES_NEEDED + 1);
        h.assertTrue(!FoolMiracle.BOON.savesFromDeath(w, sl.damageSources().genericKill()), "/kill is never turned away");
        h.assertTrue(FoolMiracle.wishes(w) == FoolMiracle.WISHES_NEEDED + 1, "A refused miracle spends nothing");

        Mob zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(0, 1, 0));
        Vec3 before = zombie.position();
        p.setHealth(.5f);
        h.assertTrue(FoolMiracle.BOON.savesFromDeath(w, sl.damageSources().generic()), "A miracle turns the death away");
        h.assertTrue(TestKit.near(p.getHealth(), p.getMaxHealth() * FoolMiracle.MIRACLE_HEALTH), "Back at full health");
        h.assertTrue(FoolMiracle.wishes(w) == 1 && FoolMiracle.miracles(w) == 1, "The Wishes it took are spent and the miracle counted");
        h.assertTrue(zombie.getDeltaMovement().horizontalDistance() > 0 || zombie.position().distanceTo(before) > 0,
                "The zombie near is thrown away");
        h.succeed();
    }

    /** Every oddity has a name, a weight and words, and happens on a player without breaking anything. */
    private static void oddities(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "fool-oddities");
        Mob zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(0, 1, 0));
        for (FoolMiracle.Oddity each : FoolMiracle.ODDITIES) {
            h.assertTrue(each.weight() > 0 && !each.words().isEmpty(), "Oddity " + each.id() + " has a weight and words");
            h.assertTrue(FoolMiracle.oddity(each.id()) == each, "Oddity " + each.id() + " is found by its id");
            each.happen().accept(p, List.of(zombie));
        }
        h.assertTrue(FoolMiracle.oddity(i -> 0) != null, "A weighted pick finds an oddity");
        h.assertTrue(FoolMiracle.oddity("nothing") == null, "An unknown id finds none");
        h.succeed();
    }

    /** Four resurrections a day; the fifth death is real; a day later the count starts again. */
    private static void resurrection(GameTestHelper h) {
        Wielder w = wielder(h, "fool-resurrect");
        ServerPlayer p = w.player();
        ServerLevel sl = h.getLevel();
        h.assertTrue(FoolResurrection.left(w) == FoolResurrection.RESURRECTIONS_PER_DAY, "A fresh day has every resurrection");
        h.assertTrue(!FoolResurrection.BOON.savesFromDeath(w, sl.damageSources().genericKill()), "/kill is never turned away");
        for (int i = 0; i < FoolResurrection.RESURRECTIONS_PER_DAY; i++) {
            p.setHealth(.5f);
            h.assertTrue(FoolResurrection.BOON.savesFromDeath(w, sl.damageSources().generic()), "Resurrection " + (i + 1) + " works");
            h.assertTrue(TestKit.near(p.getHealth(), p.getMaxHealth() * FoolResurrection.RETURN_HEALTH), "Back at half health");
        }
        h.assertTrue(FoolResurrection.left(w) == 0, "None left today");
        h.assertTrue(!FoolResurrection.BOON.savesFromDeath(w, sl.damageSources().generic()), "The fifth death is real");

        w.state().putLong(FoolResurrection.SINCE, sl.getGameTime() - FoolResurrection.DAY_TICKS);
        h.assertTrue(FoolResurrection.left(w) == FoolResurrection.RESURRECTIONS_PER_DAY, "A day later the count starts again");
        h.assertTrue(FoolResurrection.BOON.savesFromDeath(w, sl.damageSources().generic()), "And it works again");
        h.assertTrue(FoolResurrection.left(w) == FoolResurrection.RESURRECTIONS_PER_DAY - 1, "That starts a new day");
        h.succeed();
    }

    /** A blow sent back lands on the one who struck as a thorns hit, and a sent-back hit is never sent back again. */
    private static void graftBlow(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "fool-graft-blow");
        Mob zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(0, 1, 0), 40, 40);
        ServerLevel sl = h.getLevel();
        h.assertTrue(Graft.attackerOf(sl.damageSources().mobAttack(zombie)) == zombie, "The zombie's blow has the zombie behind it");
        h.assertTrue(Graft.blowBack(p, zombie, 6), "The blow lands on the zombie");
        h.assertTrue(TestKit.near(zombie.getHealth(), 34), "It takes the whole blow");
        h.assertTrue(Graft.isSentBack(sl.damageSources().thorns(p)) && Graft.attackerOf(sl.damageSources().thorns(p)) == null,
                "A sent-back hit is never sent back again");
        h.assertTrue(FoolGrafting.graftable(UniquenessTestKit.wielder(p, U), zombie), "A zombie's attacks can be grafted");
        h.assertTrue(!FoolGrafting.graftable(UniquenessTestKit.wielder(p, U), p), "Your own cannot");
        h.succeed();
    }

    /** An arrow aimed at the player turns round onto the skeleton that loosed it, marked so it never turns again. */
    private static void graftShot(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "fool-graft-shot");
        Mob skeleton = TestKit.dummy(h, EntityTypes.SKELETON, new BlockPos(0, 1, 0));
        ServerLevel sl = h.getLevel();
        Projectile arrow = (Projectile) EntityTypes.ARROW.create(sl, EntitySpawnReason.TRIGGERED);
        h.assertTrue(arrow != null, "An arrow is made");
        Vec3 mid = skeleton.position().add(p.position()).scale(.5).add(0, 1, 0);
        arrow.setPos(mid.x, mid.y, mid.z);
        arrow.setOwner(skeleton);
        arrow.setDeltaMovement(p.position().subtract(skeleton.position()).normalize().scale(2));
        sl.addFreshEntity(arrow);

        h.assertTrue(Graft.projectileBack(arrow, skeleton, p), "The arrow is sent back");
        h.assertTrue(arrow.isRemoved(), "The original is gone");
        List<Projectile> back = sl.getEntitiesOfClass(Projectile.class, new AABB(skeleton.blockPosition()).inflate(6), Graft::grafted);
        h.assertTrue(back.size() == 1, "One grafted arrow flies");
        Projectile copy = back.getFirst();
        h.assertTrue(copy.getOwner() == p, "It is now the player's");
        h.assertTrue(copy.getDeltaMovement().dot(Graft.aimAt(skeleton).subtract(copy.position())) > 0, "It flies at the skeleton");
        copy.discard();
        h.succeed();
    }

    /** StandBack.up heals to the share without lowering health; lose makes every mob hunting the player forget it. */
    private static void standBack(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "stand-back");
        Mob zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(0, 1, 0));
        zombie.setTarget(p);
        p.setHealth(2);
        StandBack.up(p, .5f, StandBack.GRACE);
        h.assertTrue(TestKit.near(p.getHealth(), p.getMaxHealth() * .5f), "Healed to half");
        h.assertTrue(zombie.getTarget() == null, "The zombie lost track of the player");
        p.setHealth(p.getMaxHealth());
        StandBack.up(p, .5f, StandBack.GRACE);
        h.assertTrue(TestKit.near(p.getHealth(), p.getMaxHealth()), "Never lowers health");
        h.assertTrue(StandBack.safeHere(p) || StandBack.spotNear(p, p.position()) != null, "A safe spot is found near");
        h.succeed();
    }
}
