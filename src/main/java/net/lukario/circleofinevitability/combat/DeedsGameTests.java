package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.PathwayAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdict;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.NoHeal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Real-server checks for two shared helpers the Edicts of The Fate Spindle brought: Deeds (what a creature does, and what is nobody's deed) and
 * DeedBans (whoever may not do it can't). Run with -PonlyTests=deeds_*.
 */
public final class DeedsGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("deeds_told", () -> DeedsGameTests::told);
        FUNCTIONS.register("deeds_heals", () -> DeedsGameTests::heals);
        FUNCTIONS.register("deeds_strikes", () -> DeedsGameTests::strikes);
        FUNCTIONS.register("deeds_jumps", () -> DeedsGameTests::jumps);
        FUNCTIONS.register("deeds_uses", () -> DeedsGameTests::uses);
        FUNCTIONS.register("deeds_abilities", () -> DeedsGameTests::abilities);
        FUNCTIONS.register("deeds_stands", () -> DeedsGameTests::stands);
        FUNCTIONS.register("deeds_runs", () -> DeedsGameTests::runs);
        FUNCTIONS.register("deeds_quietly", () -> DeedsGameTests::quietly);
        FUNCTIONS.register("deeds_excused", () -> DeedsGameTests::excused);
        FUNCTIONS.register("deeds_bans", () -> DeedsGameTests::bans);
        FUNCTIONS.register("deeds_bans_moving", () -> DeedsGameTests::bansMoving);
        FUNCTIONS.register("deeds_bans_end", () -> DeedsGameTests::bansEnd);
    }
    private DeedsGameTests() {}

    // =========================
    // Set-up
    // =========================

    private record Told(LivingEntity who, String deed, LivingEntity other) {}

    private static final List<Told> TOLD = new ArrayList<>();
    private static int listening;
    private static boolean added;

    private static void listens(GameTestHelper h) {
        if (!added) {
            added = true;
            Deeds.addListener(() -> listening > 0, (who, deed, other, sl) -> TOLD.add(new Told(who, deed, other)));
        }
        listening++;
        h.addCleanup(ok -> {
            if (--listening == 0) TOLD.clear();
        });
    }

    /** What was told of this one, in order. */
    private static List<String> of(LivingEntity who) {
        return TOLD.stream().filter(one -> one.who == who).map(Told::deed).toList();
    }

    /** It did exactly this since the last time it was asked for. In a new tick, as far as Deeds knows. */
    private static void did(GameTestHelper h, LivingEntity who, String why, String... deeds) {
        List<String> all = of(who);
        h.assertTrue(all.equals(List.of(deeds)), why + ": " + all);
        TOLD.removeIf(one -> one.who == who);
        Deeds.forget(who);
    }

    private static <T extends Mob> T plain(T mob) {
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        for (InteractionHand hand : InteractionHand.values()) mob.setItemInHand(hand, ItemStack.EMPTY);
        TestKit.health(mob, 100, 50);
        return mob;
    }

    private static Mob husk(GameTestHelper h) {
        return plain(TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 1)));
    }

    /** One that moves by itself, but has nowhere to go. */
    private static <T extends Mob> T free(GameTestHelper h, EntityType<T> type, double x, double z) {
        return plain(h.spawnWithNoFreeWill(type, new Vec3(x, 1, z)));
    }

    private static void hit(LivingEntity victim, DamageSource source) {
        victim.invulnerableTime = 0;
        victim.hurtServer((ServerLevel) victim.level(), source, 1);
    }

    private static DamageSource by(LivingEntity attacker) {
        return attacker instanceof ServerPlayer one ? one.damageSources().playerAttack(one) : attacker.damageSources().mobAttack(attacker);
    }

    // =========================
    // Deeds
    // =========================

    /** The same deed of the same one once in a tick; none of the dead, of a spectator, of nobody. A name of your own works like the others. */
    private static void told(GameTestHelper h) {
        listens(h);
        Mob husk = husk(h);
        ServerPlayer p = TestKit.player(h, "deeds-told");
        h.assertTrue(Deeds.isHeard() && Deeds.tell(husk, Deeds.JUMPS, null) && !Deeds.tell(husk, Deeds.JUMPS, p), "Told once");
        h.assertTrue(Deeds.tell(husk, "deeds_test_prays", p) && Deeds.tell(p, Deeds.JUMPS, null), "Another deed, and another one's");
        h.assertTrue(TOLD.stream().anyMatch(one -> one.who == husk && one.deed.equals("deeds_test_prays") && one.other == p), "With whom it was done");
        did(h, husk, "In order", Deeds.JUMPS, "deeds_test_prays");
        did(h, p, "The player's own", Deeds.JUMPS);
        p.setGameMode(GameType.SPECTATOR);
        husk.setHealth(0);
        h.assertTrue(!Deeds.tell(null, Deeds.JUMPS, null) && !Deeds.tell(husk, Deeds.JUMPS, null) && !Deeds.tell(p, Deeds.JUMPS, null), "Nobody, the dead, a spectator");
        for (Item item : List.of(Items.BOW, Items.CROSSBOW, Items.TRIDENT)) h.assertTrue(Deeds.DRAWS.equals(Deeds.useOf(new ItemStack(item))), item + " is drawn");
        for (Item item : List.of(Items.BREAD, Items.POTION)) h.assertTrue(Deeds.CONSUMES.equals(Deeds.useOf(new ItemStack(item))), item + " is swallowed");
        h.assertTrue(Deeds.BLOCKS.equals(Deeds.useOf(new ItemStack(Items.SHIELD))) && Deeds.useOf(new ItemStack(Items.STONE)) == null && Deeds.useOf(ItemStack.EMPTY) == null,
                "A shield is raised, a stone is nothing");
        h.succeed();
    }

    private static void heals(GameTestHelper h) {
        listens(h);
        Mob husk = husk(h);
        ServerPlayer p = TestKit.player(h, "deeds-heals");
        husk.heal(5);
        did(h, husk, "A heal", Deeds.HEALS);
        p.setHealth(5);
        Healing.apply(husk, p, 1);
        did(h, p, "A player's, by somebody else", Deeds.HEALS);
        husk.setHealth(100);
        husk.heal(5);
        did(h, husk, "Whole already");
        husk.setHealth(50);
        NoHeal.apply(husk, 100);
        husk.heal(5);
        did(h, husk, "One that something forbids");
        husk.setHealth(60);
        did(h, husk, "Health that is only set");
        h.succeed();
    }

    /** A blow that lands on somebody, once for each use of whatever struck. */
    private static void strikes(GameTestHelper h) {
        listens(h);
        Mob husk = husk(h);
        ServerPlayer p = TestKit.player(h, "deeds-strikes");
        TestKit.health(husk, 1000, 1000);
        DamageSource blow = by(husk);
        hit(p, blow);
        h.assertTrue(TOLD.stream().anyMatch(one -> one.who == husk && one.other == p), "And whom it struck");
        did(h, husk, "A mob's blow", Deeds.STRIKES);
        did(h, p, "To be struck is no deed");
        hit(husk, by(p));
        did(h, p, "A player's blow", Deeds.STRIKES);
        hit(p, p.damageSources().thorns(husk));
        did(h, husk, "Thorns");
        Deeds.quietly(() -> hit(p, by(husk)));
        PassedOn.run(() -> hit(p, by(husk)));
        did(h, husk, "What is nobody's deed, and what only echoes");
        p.invulnerableTime = 20;
        p.hurtServer(p.level(), by(husk), 1);
        did(h, husk, "A blow in the safety after a blow");
        p.setHealth(20);
        ServerPlayer creative = TestKit.player(h, "deeds-creative");
        creative.setGameMode(GameType.CREATIVE);
        hit(creative, by(husk));
        did(h, husk, "On one that nothing hurts");
        hit(p, blow);
        TOLD.clear();
        h.runAfterDelay(2, () -> {
            hit(p, blow);
            did(h, husk, "The same use again, two ticks later");
            hit(p, by(husk));
            did(h, husk, "And a new one", Deeds.STRIKES);
            h.succeed();
        });
    }

    /** A jump and a leap are; to be thrown, pushed or held is not. */
    private static void jumps(GameTestHelper h) {
        listens(h);
        ServerPlayer p = TestKit.player(h, "deeds-jumps");
        Mob husk = husk(h);
        p.jumpFromGround();
        did(h, p, "A player's jump", Deeds.JUMPS);
        husk.jumpFromGround();
        did(h, husk, "A mob's", Deeds.JUMPS);
        Spells.push(husk, p.position(), .5, .5);
        h.assertTrue(Deeds.isThrown(husk), "Pushed");
        husk.jumpFromGround();
        did(h, husk, "While something else moves it");
        Root.apply(husk, 40, RootRestriction.JUMP);
        husk.jumpFromGround();
        did(h, husk, "Held to the ground");

        // (small ones: the cage round a test is no higher than a husk)
        Mob leaps = free(h, EntityTypes.SILVERFISH, .5, 2.5), pushed = free(h, EntityTypes.SILVERFISH, 2.5, 2.5);
        h.runAfterDelay(6, () -> {
            for (Mob one : List.of(leaps, pushed)) Deeds.watch(one, 40);
        });
        h.runAfterDelay(8, () -> {
            h.assertTrue(leaps.onGround() && pushed.onGround(), "They stand");
            leaps.setDeltaMovement(0, .5, 0);
            Spells.push(pushed, pushed.position(), 0, .5);
        });
        h.runAfterDelay(12, () -> {
            h.assertTrue(!leaps.onGround() && !pushed.onGround(), "Both are off the ground");
            did(h, leaps, "It leapt, and no event told of it", Deeds.JUMPS);
            did(h, pushed, "It was thrown");
            h.succeed();
        });
    }

    /** Bow, crossbow, trident and shield as they go up, food and drink when they are gone. */
    private static void uses(GameTestHelper h) {
        listens(h);
        Mob husk = husk(h);
        ServerPlayer p = TestKit.player(h, "deeds-uses");
        for (LivingEntity one : List.of(husk, p)) {
            raises(one, Items.BOW);
            h.assertTrue(Deeds.isDoing(one, Deeds.DRAWS) && !Deeds.isDoing(one, Deeds.BLOCKS), "It draws");
            did(h, one, "A bow", Deeds.DRAWS);
            raises(one, Items.TRIDENT);
            did(h, one, "A trident", Deeds.DRAWS);
            raises(one, Items.SHIELD);
            did(h, one, "A shield", Deeds.BLOCKS);
            raises(one, Items.BREAD);
            did(h, one, "To begin to eat is not to have eaten");
            ForgeEventFactory.onItemUseFinish(one, new ItemStack(Items.BREAD), 0, ItemStack.EMPTY);
            did(h, one, "Eaten", Deeds.CONSUMES);
            one.stopUsingItem();
            one.gameEvent(GameEvent.EAT);
            did(h, one, "Something that is no item: a cake", Deeds.CONSUMES);
        }
        raises(husk, Items.SHIELD);
        long up = h.getLevel().getGameTime();
        h.runAfterDelay(10, () -> {
            h.assertTrue(Math.abs(Deeds.began(husk, Deeds.BLOCKS) - up) <= 1, "It went up ten ticks ago: " + (h.getLevel().getGameTime() - Deeds.began(husk, Deeds.BLOCKS)));
            h.assertTrue(Deeds.began(husk, Deeds.JUMPS) == h.getLevel().getGameTime(), "What takes no time begins now");
            h.succeed();
        });
    }

    private static void raises(LivingEntity one, Item item) {
        one.stopUsingItem();
        one.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        one.startUsingItem(InteractionHand.MAIN_HAND);
    }

    /** A Beyonder's cast, an ordinary mob's fireball and fuse. An arrow is no trick, and what a player throws is a thing they had. */
    private static void abilities(GameTestHelper h) {
        listens(h);
        ServerLevel sl = h.getLevel();
        Mob husk = husk(h);
        ServerPlayer p = TestKit.player(h, "deeds-abilities");
        Casts.mobCast(husk, sl, Casts.madeUpFor(husk, sl, PathwayAbilities.of(EternalEdict.PATHWAY).getFirst(), false));
        did(h, husk, "A cast", Deeds.ABILITY);
        shoots(h, EntityTypes.SNOWBALL, husk);
        did(h, husk, "What a mob throws", Deeds.ABILITY);
        shoots(h, EntityTypes.ARROW, husk);
        did(h, husk, "But not an arrow");
        shoots(h, EntityTypes.SNOWBALL, p);
        did(h, p, "Nor a player's snowball");
        Creeper creeper = TestKit.dummy(h, EntityTypes.CREEPER, new BlockPos(0, 1, 2)), other = TestKit.dummy(h, EntityTypes.CREEPER, new BlockPos(2, 1, 2));
        other.setSwellDir(1);
        for (Creeper one : List.of(creeper, other)) Deeds.watch(one, 40);
        creeper.setSwellDir(1);
        h.runAfterDelay(4, () -> {
            for (Creeper one : List.of(creeper, other)) one.setSwellDir(-1);
            did(h, creeper, "A fuse", Deeds.ABILITY);
            did(h, other, "One that burned before anybody looked");
            h.succeed();
        });
    }

    private static void shoots(GameTestHelper h, EntityType<?> type, LivingEntity by) {
        Projectile shot = (Projectile) type.create(h.getLevel(), EntitySpawnReason.TRIGGERED);
        shot.setOwner(by);
        shot.setPos(by.getX(), by.getY() + 2, by.getZ());
        h.getLevel().addFreshEntity(shot);
        shot.discard();
    }

    /** Three seconds on one spot. Not while it is held, not when it was moved in between, and not when nobody watches. */
    private static void stands(GameTestHelper h) {
        listens(h);
        Mob stands = free(h, EntityTypes.HUSK, .5, 2.5), moved = free(h, EntityTypes.HUSK, 2.5, 2.5), alone = free(h, EntityTypes.HUSK, 1.5, 2.5);
        Mob held = husk(h);
        h.runAfterDelay(6, () -> {
            for (LivingEntity one : List.of(stands, moved, held)) Deeds.watch(one, 100);
        });
        h.runAfterDelay(40, () -> {
            Deeds.thrown(moved, 5);
            h.assertTrue(of(stands).isEmpty(), "Not for long enough yet");
        });
        h.runAfterDelay(6 + Deeds.STILL_TICKS + 10, () -> {
            did(h, stands, "Three seconds", Deeds.STILL);
            did(h, moved, "One that was moved begins again");
            did(h, held, "One that can't but stand");
            did(h, alone, "One that nobody watches");
            h.succeed();
        });
    }

    /** A run is told once, as it begins. Whoever is carried, thrown or only walks does not run. */
    private static void runs(GameTestHelper h) {
        listens(h);
        Mob runs = husk(h), carried = husk(h), thrown = husk(h);
        ServerPlayer sprints = TestKit.player(h, "deeds-sprints"), walks = TestKit.player(h, "deeds-walks");
        sprints.setSprinting(true);
        List<LivingEntity> all = List.of(runs, carried, thrown, sprints, walks);
        for (LivingEntity one : all) Deeds.watch(one, 60);
        h.onEachTick(() -> {
            Deeds.thrown(thrown, 5);
            for (LivingEntity one : all) one.setPos(one.position().add(.16, 0, 0));      // 3.2 blocks a second
            runs.zza = thrown.zza = 1;                                                   // on their own legs
        });
        h.runAfterDelay(20, () -> {
            h.assertTrue(Deeds.isDoing(runs, Deeds.RUNS) && !Deeds.isDoing(walks, Deeds.RUNS) && Deeds.began(runs, Deeds.RUNS) < h.getLevel().getGameTime() - 5, "It is in the middle of it");
            did(h, runs, "A mob", Deeds.RUNS);
            did(h, carried, "One that something carries");
            did(h, thrown, "One that was thrown");
            did(h, sprints, "A sprint", Deeds.RUNS);
            did(h, walks, "No sprint");
            h.succeed();
        });
    }

    // =========================
    // Nobody's deed
    // =========================

    /** Nothing that is done quietly is told, nor what it leaves behind for later. */
    private static void quietly(GameTestHelper h) {
        listens(h);
        ServerLevel sl = h.getLevel();
        Mob husk = husk(h), other = husk(h);
        Deeds.quietly(() -> {
            husk.heal(1);
            h.assertTrue(Deeds.isQuiet() && PassedOn.now() && !Deeds.tell(husk, Deeds.JUMPS, null), "Quiet, and an echo");
            Deeds.quietly(() -> {});
            h.assertTrue(Deeds.isQuiet(), "One inside another ends only itself");
            Later.run(sl, 2, () -> {
                husk.heal(1);
                Later.run(sl, 2, () -> husk.heal(1));
            });
        });
        h.assertTrue(!Deeds.isQuiet() && !PassedOn.now(), "And over");
        Later.run(sl, 2, () -> other.heal(1));
        did(h, husk, "At once");
        float before = husk.getHealth();
        h.runAfterDelay(7, () -> {
            h.assertTrue(husk.getHealth() > before + 1.5f, "It was healed twice more: " + husk.getHealth());
            did(h, husk, "Nor later, nor later still");
            did(h, other, "But what was planned aloud is told", Deeds.HEALS);
            try {
                Deeds.quietly(() -> { throw new IllegalStateException("on purpose"); });
            } catch (IllegalStateException expected) {
                h.assertTrue(!Deeds.isQuiet(), "A failure does not leave the world silent");
            }
            h.succeed();
        });
    }

    /** From the next tick on, and for so long. What it did in this one was still its own. */
    private static void excused(GameTestHelper h) {
        listens(h);
        Mob husk = husk(h);
        Deeds.excuse(husk, 5);
        h.assertTrue(!Deeds.isExcused(husk) && Deeds.tell(husk, Deeds.JUMPS, null), "In this tick it is still its own");
        h.runAfterDelay(2, () -> h.assertTrue(Deeds.isExcused(husk) && !Deeds.tell(husk, Deeds.RUNS, null), "Now it reels"));
        h.runAfterDelay(4, () -> Deeds.excuse(husk, 5));
        h.runAfterDelay(8, () -> h.assertTrue(Deeds.isExcused(husk), "And longer, for it was struck again"));
        h.runAfterDelay(12, () -> {
            h.assertTrue(!Deeds.isExcused(husk) && Deeds.tell(husk, Deeds.STRIKES, null), "And then no more");
            h.succeed();
        });
    }

    // =========================
    // Bans
    // =========================

    /** Whoever is kept from it can't, and a try in vain is no deed. */
    private static void bans(GameTestHelper h) {
        listens(h);
        Mob husk = husk(h);
        ServerPlayer p = TestKit.player(h, "deeds-bans");
        p.setHealth(10);
        for (String deed : List.of(Deeds.HEALS, Deeds.ABILITY, Deeds.JUMPS, Deeds.STRIKES, Deeds.DRAWS, Deeds.RUNS, Deeds.CONSUMES, Deeds.BLOCKS)) for (LivingEntity one : List.of(husk, p)) {
            boolean shield = deed.equals(Deeds.BLOCKS), use = shield || deed.equals(Deeds.DRAWS) || deed.equals(Deeds.CONSUMES);
            Item item = shield ? Items.SHIELD : deed.equals(Deeds.DRAWS) ? Items.BOW : Items.BREAD;
            if (use) raises(one, item);
            h.assertTrue(DeedBans.forbid(one, deed, 100) && DeedBans.forbids(one, deed) && DeedBans.ticksLeft(one, deed) == 100, "Kept from it: " + deed);
            DeedBans.forbid(one, deed, 50);
            h.assertTrue(DeedBans.ticksLeft(one, deed) == 100, "A shorter one takes nothing off: " + deed);
            h.assertTrue(!one.isUsingItem(), "What it had raised sinks: " + deed);
            TOLD.clear();
            Deeds.forget(one);
            LivingEntity other = one == husk ? p : husk;
            float health = one.getHealth(), others = other.getHealth();
            switch (deed) {
                case Deeds.HEALS -> one.heal(1);
                case Deeds.JUMPS -> one.jumpFromGround();
                case Deeds.STRIKES -> hit(other, by(one));
                case Deeds.ABILITY -> h.assertTrue(AbilityLock.isLocked(one), "No power");
                default -> { if (use) raises(one, item); }
            }
            h.assertTrue(!one.isUsingItem() && one.getHealth() == health && other.getHealth() == others, "It comes to nothing: " + deed);
            did(h, one, "And is not told: " + deed);
            DeedBans.lift(one, deed);
            h.assertTrue(!DeedBans.forbids(one, deed) && !AbilityLock.isLocked(one) && !NoHeal.isApplied(one) && !Root.has(one, RootRestriction.JUMP) && !Root.has(one, RootRestriction.ATTACK),
                    "It may again: " + deed);
            one.stopUsingItem();
        }
        h.succeed();
    }

    /** What has to be seen to every tick: a sprint ends as it begins, and whoever may not stand is pushed along. */
    private static void bansMoving(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "deeds-no-sprint");
        Mob restless = free(h, EntityTypes.HUSK, 1.5, 1.5);
        h.runAfterDelay(6, () -> {
            Vec3 stood = restless.position();
            h.assertTrue(DeedBans.forbid(p, Deeds.RUNS, 60) && DeedBans.forbid(restless, Deeds.STILL, 60), "Kept from it");
            p.setSprinting(true);
            h.runAfterDelay(2, () -> h.assertTrue(!p.isSprinting(), "The sprint is over"));
            h.runAfterDelay(15, () -> {                                                          // (looked at once in 10 ticks; much later a second push could bring it back)
                h.assertTrue(restless.position().distanceTo(stood) > Deeds.STILL_ROOM, "It was moved on: " + restless.position().distanceTo(stood));
                h.succeed();
            });
        });
    }

    /** A ban runs out by itself, ends with death, and a new kind of it is one line. */
    private static void bansEnd(GameTestHelper h) {
        Mob husk = husk(h), dies = husk(h);
        h.assertTrue(!DeedBans.forbid(husk, "deeds_test_sings", 100) && !DeedBans.forbid(husk, Deeds.JUMPS, 0), "Nobody knows how, or for no time");
        DeedBans.add("deeds_test_prays", (who, ticks) -> who == husk);
        h.assertTrue(DeedBans.forbid(husk, "deeds_test_prays", 100) && !DeedBans.forbid(dies, "deeds_test_prays", 100), "A ban of one's own, which may say no");
        h.assertTrue(DeedBans.forbid(husk, Deeds.JUMPS, 5) && DeedBans.forbid(dies, Deeds.DRAWS, 100), "Two more");
        Root.remove(husk);
        h.assertTrue(!DeedBans.forbids(husk, Deeds.JUMPS), "What frees from the hold ends the ban");
        DeedBans.forbid(husk, Deeds.DRAWS, 5);
        dies.hurtServer(h.getLevel(), h.getLevel().damageSources().generic(), 10000);
        h.assertTrue(!dies.isAlive() && !DeedBans.forbids(dies, Deeds.DRAWS) && !DeedBans.forbid(dies, Deeds.DRAWS, 10), "Death ends it, and the dead are kept from nothing");
        h.runAfterDelay(7, () -> {
            h.assertTrue(!DeedBans.forbids(husk, Deeds.DRAWS) && DeedBans.forbids(husk, "deeds_test_prays"), "Over by itself, and only that one");
            h.succeed();
        });
    }
}
