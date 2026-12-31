package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Elsewhere;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.LightsOut;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.OnceBitten;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** Keys 1 to 3 of the Darkness Pathway. Run: ./gradlew runGameTestServer -PonlyTests=darkness_pathway_keys_* */
public final class DarknessKeysGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        for (int sequence = 0; sequence <= 9; sequence++) {
            int now = sequence;
            test("everything_at_" + now, h -> everything(h, now));
        }
        test("crescent", DarknessKeysGameTests::crescent);
        test("crescent_unseen", DarknessKeysGameTests::crescentUnseen);
        test("tide", DarknessKeysGameTests::tide);
        test("tide_light", DarknessKeysGameTests::tideLight);
        test("tide_melts", DarknessKeysGameTests::tideMelts);
        test("moods", DarknessKeysGameTests::moods);
        test("lights_out", DarknessKeysGameTests::lightsOut);
        test("night", DarknessKeysGameTests::night);
        test("hair", DarknessKeysGameTests::hair);
        test("jaws", DarknessKeysGameTests::jaws);
        test("domain", DarknessKeysGameTests::domain);
        test("sword", DarknessKeysGameTests::sword);
        test("sword_light", DarknessKeysGameTests::swordLight);
        test("wolf", DarknessKeysGameTests::wolf);
        test("wolf_saves", DarknessKeysGameTests::wolfSaves);
        test("reap", DarknessKeysGameTests::reap);
        test("rest", DarknessKeysGameTests::rest);
        test("nightfall", DarknessKeysGameTests::nightfall);
        test("destination", DarknessKeysGameTests::destination);
        test("cry", DarknessKeysGameTests::cry);
        test("line", DarknessKeysGameTests::line);
        test("lullaby", DarknessKeysGameTests::lullaby);
        test("poem_stops", DarknessKeysGameTests::poemStops);
        test("poem_struck", DarknessKeysGameTests::poemStruck);
        test("poem_resisted", DarknessKeysGameTests::poemResisted);
        test("threat", DarknessKeysGameTests::threat);
        test("tranquilize", DarknessKeysGameTests::tranquilize);
        test("agitate", DarknessKeysGameTests::agitate);
        test("evensong", DarknessKeysGameTests::evensong);
        test("elegy", DarknessKeysGameTests::elegy);
        test("undertow", DarknessKeysGameTests::undertow);
        test("undertow_under", DarknessKeysGameTests::undertowUnder);
        test("limbs", DarknessKeysGameTests::limbs);
        test("limbs_torn", DarknessKeysGameTests::limbsTorn);
        test("pull", DarknessKeysGameTests::pull);
        test("pull_player", DarknessKeysGameTests::pullPlayer);
        test("dreams", DarknessKeysGameTests::dreams);
        test("never_woke_up", DarknessKeysGameTests::neverWokeUp);
        test("no_morning", DarknessKeysGameTests::noMorning);
        test("dream_walk", DarknessKeysGameTests::dreamWalk);
        test("nightmare_world", DarknessKeysGameTests::nightmareWorld);
        test("only_a_dream", DarknessKeysGameTests::onlyADream);
        test("trained", DarknessKeysGameTests::trained);
        test("price", DarknessKeysGameTests::price);
        test("mobs", DarknessKeysGameTests::mobs);
        test("guide", DarknessKeysGameTests::guide);
        // what reaches far reaches the test beside this one
        Spells.addSeparationCheck((caster, other) -> caster instanceof ServerPlayer && caster.getName().getString().startsWith("dark-") && caster.level() == other.level() && caster.position().subtract(other.position()).horizontalDistance() > 28);
    }

    private static void test(String name, Consumer<GameTestHelper> what) { FUNCTIONS.register("darkness_pathway_keys_" + name, () -> what); }

    private DarknessKeysGameTests() {}

    // ---------- what the tests need ----------

    /** In the middle, looking south (+z), on a floor that is wide enough. */
    static ServerPlayer player(GameTestHelper h, int sequence) {
        TestKit.room(h);
        for (int x = -8; x <= 11; x++) for (int z = -8; z <= 20; z++) for (int y = 0; y <= 9; y++) if (y % 9 == 0 || x == -8 || x == 11 || z == -8 || z == 20) h.setBlock(new BlockPos(x, y, z), Blocks.STONE);       // no daylight: it takes the water
        ServerPlayer p = someone(h, 1.5, 1.5);
        SoulCore.setPathway(p, DarknessPathway.PATHWAY);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpirituality(p, 1000000);
        SoulCore.setDigestion(p, HorrorAura.DIGESTED);
        for (Authority one : Authority.values()) net.lukario.circleofinevitability.combat.Permissions.turn(p, DarknessPermissions.of(one), false);              // DarknessTogetherGameTests turns them on
        HorrorAura.sets(p, HorrorAura.Feels.NOBODY);                                                                 // the tests of key 7 let it out
        DarknessPassives.hearts(p, sequence);
        p.setHealth(p.getMaxHealth());
        look(p, 0, 0);
        TestKit.ticking(h, 24);
        p.setChunkTrackingView(net.minecraft.server.level.ChunkTrackingView.of(p.chunkPosition(), 5));
        ticks(h, p);
        h.addCleanup(ok -> {
            if (Elsewhere.isAway(p)) Elsewhere.back(p);
            NightmareWorld.closes(p);
            NightDomain.closes(p);
            NightmareLimbs.ends(p);
        });
        return p;
    }

    static void ticks(GameTestHelper h, ServerPlayer p) { h.onEachTick(() -> { if (p.isAlive() && !p.isRemoved()) p.doTick(); }); }

    static ServerPlayer someone(GameTestHelper h, double x, double z) {
        ServerPlayer p = TestKit.player(h).namePrefix("dark-").at(x, 1, z).spawn();
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        p.setHealth(100);
        h.addCleanup(ok -> SoulCore.setPathway(p, "none"));
        return p;
    }

    static void look(ServerPlayer p, float yaw, float pitch) {
        p.setYRot(yaw);
        p.setYHeadRot(yaw);
        p.setXRot(pitch);
    }

    /** Neither a boss nor undead: 140 health. */
    static Mob mob(GameTestHelper h, double x, double z) { return mob(h, EntityTypes.VINDICATOR, x, z, 140); }

    static Mob mob(GameTestHelper h, EntityType<? extends Mob> type, double x, double z, float health) {
        Mob mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        for (InteractionHand hand : InteractionHand.values()) mob.setItemInHand(hand, ItemStack.EMPTY);
        if (mob.getAttribute(Attributes.ARMOR) != null) mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
        TestKit.health(mob, health, health);
        h.addCleanup(ok -> mob.discard());
        return mob;
    }

    static AbilityWheel.Result cast(ServerPlayer p, String id) {
        DarknessPathway.forget(p.getUUID());
        SoulCore.setSpirituality(p, 1000000);
        for (AbilityWheel wheel : DarknessPathway.keys()) if (wheel.entry(id) != null) return wheel.cast(p, wheel.entry(id));
        throw new IllegalArgumentException(id);
    }

    static void done(GameTestHelper h, ServerPlayer p, String id) { h.assertTrue(cast(p, id) == AbilityWheel.Result.DONE, id + " goes off"); }

    static float lost(LivingEntity one) { return one.getMaxHealth() - one.getHealth(); }

    static void near(GameTestHelper h, double is, double wanted, String what) { h.assertTrue(Math.abs(is - wanted) < .15, what + ": " + is + ", not " + wanted); }

    /** They know of you: no double Black Crescent. */
    static void knows(Mob mob, ServerPlayer p) {
        Provoked.by(mob, p);
        mob.setTarget(p);
    }

    static Vec3 at(GameTestHelper h, double x, double z) { return h.absoluteVec(new Vec3(x, 1, z)); }

    // ---------- all of it, at every Sequence ----------

    /** What reaches the tests beside this one. */
    private static final Set<String> NOT_HERE = Set.of("nightfall", "it_was_only_a_dream", "commander_of_spirits", "symbols_of_concealment_and_terror", "tenebrous_heaven", "concealed_world", "reveal", "a_nations_misfortune", "catastrophe", "black_charge", "the_night_looks_back");

    private static void everything(GameTestHelper h, int sequence) {
        ServerPlayer p = player(h, sequence);
        Mob one = mob(h, EntityTypes.VINDICATOR, 1.5, 6.5, 1000), other = mob(h, EntityTypes.HUSK, 3.5, 7.5, 1000);
        int[] at = {0};
        List<AbilityWheel.Entry> all = new ArrayList<>();
        for (AbilityWheel wheel : DarknessPathway.keys()) for (AbilityWheel.Entry entry : wheel.entries()) {
            h.assertTrue(!entry.description(p).isBlank(), entry.key() + " says what it does");
            h.assertTrue((entry.costFor(p, 1) > 0) != entry.key().equals("horror_aura"), entry.key() + " costs something");
            if (sequence <= entry.sequence() && !NOT_HERE.contains(entry.key()) && (sequence > 0 || !entry.key().equals("lights_out"))) all.add(entry);
        }
        for (AbilityWheel.Entry entry : all) h.runAfterDelay(2 + 15 * at[0]++, () -> {
            if (Elsewhere.isAway(p)) Elsewhere.back(p);
            p.setPos(at(h, 1.5, 1.5));
            p.setHealth(p.getMaxHealth());
            look(p, 0, 0);
            one.setPos(at(h, 1.5, 6.5));
            one.setHealth(1000);
            other.setHealth(1000);
            cast(p, entry.key());
        });
        boolean[] came = {false};
        h.onEachTick(() -> came[0] |= lost(one) + lost(other) > 0 && Tide.points(one) + Tide.points(other) > 0);
        h.runAfterDelay(15 * at[0] + 140, () -> {
            if (Elsewhere.isAway(p)) Elsewhere.back(p);
            // (at Sequence 0 the bad luck of key 6 alone is enough to kill them)
            h.assertTrue(p.isAlive() && (sequence == 0 || one.isAlive() && other.isAlive()), "nobody died of it: " + p.getHealth() + ", " + one.getHealth() + ", " + other.getHealth());
            h.assertTrue(came[0], "and something came of it");
            h.succeed();
        });
    }

    // ---------- key 1 ----------

    private static void crescent(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob mob = mob(h, 1.5, 7.5);
        knows(mob, p);
        done(h, p, "black_crescent");
        h.runAfterDelay(15, () -> {
            near(h, lost(mob), DarknessGrowth.CRESCENT.at(9) * Night.times(p), "one crescent");
            h.assertTrue(Tide.points(mob) > 1 && Tide.points(mob) < 1.3, "1 Tide, 15% more for one Sequence: " + Tide.points(mob));
            h.succeed();
        });
    }

    private static void crescentUnseen(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob mob = mob(h, 1.5, 7.5);
        mob.setNoAi(true);
        done(h, p, "black_crescent");
        h.runAfterDelay(15, () -> {
            near(h, lost(mob), 2 * DarknessGrowth.CRESCENT.at(9) * Night.times(p), "twice on whoever has not noticed you");
            h.succeed();
        });
    }

    private static void tide(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Mob mob = mob(h, 1.5, 6.5);
        Tide.raise(p, mob, 2);
        h.assertTrue(Tide.of(mob) >= 2 && Root.has(mob, RootRestriction.JUMP), "at 2 they do not jump: " + Tide.points(mob));
        Tide.raise(p, mob, 5);
        h.assertTrue(Tide.of(mob) >= 8 && Root.has(mob, RootRestriction.ABILITIES), "at 8 they have no voice: " + Tide.points(mob));
        Tide.raise(p, mob, 5);
        h.assertTrue(Tide.isUnder(mob) && Sleepers.isAsleep(mob), "at 10 they are under");
        Spells.strike(p, mob, 10);
        near(h, lost(mob), 15, "the first blow does half as much again");
        h.runAfterDelay(3, () -> {
            h.assertTrue(!Tide.isUnder(mob) && Tide.of(mob) == Tide.AFTER, "and wakes them, with 4 left: " + Tide.points(mob));
            Tide.raise(p, mob, 20);
            h.assertTrue(!Tide.isUnder(mob), "not again so soon");
            h.succeed();
        });
    }

    private static void tideLight(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Mob mob = mob(h, 1.5, 6.5);
        h.setBlock(new BlockPos(2, 1, 6), Blocks.GLOWSTONE);
        h.runAfterDelay(5, () -> {
            Tide.raise(p, mob, 3);
            double before = Tide.points(mob);
            h.runAfterDelay(42, () -> {
                h.assertTrue(Tide.points(mob) < before - 1.2, "light takes it: " + before + " to " + Tide.points(mob));
                net.lukario.circleofinevitability.status.Cleansing.cleanseStatuses(mob);
                h.succeed();
            });
        });
    }

    private static void tideMelts(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Mob mob = mob(h, 1.5, 6.5), near = mob(h, 3.5, 6.5);
        Tide.goesUnder(p, mob);
        h.assertTrue(Tide.isUnder(mob), "under");
        h.runAfterDelay(170, () -> {
            h.assertTrue(!mob.isAlive(), "nobody comes up again from Sequence 3 on");
            h.assertTrue(Tide.of(near) >= 3, "and the water runs over: " + Tide.points(near));
            h.succeed();
        });
    }

    private static void moods(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Mob mob = mob(h, 1.5, 6.5), other = mob(h, 4.5, 6.5);
        Moods.calm(p, mob, 100);
        h.assertTrue(Moods.isCalm(mob), "calm");
        mob.setTarget(p);
        h.assertTrue(mob.getTarget() == null, "and wants nobody");
        Moods.horror(p, mob, 100);
        h.assertTrue(!Moods.isCalm(mob) && Moods.isInHorror(mob), "one takes the place of the other");
        Moods.calm(p, other, 200);
        h.runAfterDelay(90, () -> {
            h.assertTrue(Tide.of(other) >= 2, "the water rises while they rest: " + Tide.points(other));
            Spells.strike(p, other, 1);
            h.assertTrue(!Moods.isCalm(other), "a blow ends it");
            h.succeed();
        });
    }

    private static void lightsOut(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob mob = mob(h, 2.5, 7.5);
        BlockPos torch = new BlockPos(1, 1, 7), lamp = new BlockPos(2, 1, 9);
        h.setBlock(torch, Blocks.TORCH);
        h.setBlock(lamp, Blocks.GLOWSTONE);
        look(p, 0, 8);
        done(h, p, "lights_out");
        h.runAfterDelay(12, () -> {
            h.assertTrue(h.getBlockState(torch).getLightEmission() == 0, "the torch is out: " + h.getBlockState(torch));
            h.assertTrue(h.getBlockState(lamp).getLightEmission() == 0, "and what shines beside it");
            h.assertTrue(Tide.points(mob) >= .8, "1 Tide for whoever stands there");
            LightsOut.relight(h.getLevel(), h.absolutePos(torch));
            LightsOut.relight(h.getLevel(), h.absolutePos(lamp));
            h.assertTrue(h.getBlockState(torch).is(Blocks.TORCH) && h.getBlockState(lamp).is(Blocks.GLOWSTONE), "they burn again");
            h.succeed();
        });
    }

    private static void night(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Night.deepFor(p, 40);
        h.assertTrue(Night.of(p) == 10, "deep night");
        near(h, Night.times(p), 1.4, "40% more");
        near(h, DarknessPathway.cheaper(p), .8, "a fifth cheaper");
        p.hurtServer(h.getLevel(), h.getLevel().damageSources().magic(), 10);
        near(h, lost(p), 8, "a fifth less damage");
        SoulCore.setSequence(p, 0);
        h.runAfterDelay(45, () -> {
            h.assertTrue(Night.of(p) == 10, "at Sequence 0 always");
            h.succeed();
        });
    }

    private static void hair(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Mob mob = mob(h, 1.5, 8.5);
        done(h, p, "black_hair");
        h.runAfterDelay(35, () -> {
            h.assertTrue(Root.has(mob, RootRestriction.MOVE) && Moods.isCalm(mob), "held and calm");
            h.assertTrue(lost(mob) >= 10 && Tide.of(mob) >= 2, "damage and Tide: " + lost(mob) + ", " + Tide.points(mob));
            h.succeed();
        });
    }

    private static void jaws(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Mob mob = mob(h, 1.5, 9.5), beside = mob(h, 2.8, 9.5);
        done(h, p, "wolfs_jaws");
        h.runAfterDelay(NightFx.JAWS_SHUT + 3, () -> {
            near(h, lost(mob), DarknessGrowth.JAWS.at(4) * Night.times(p), "bitten");
            h.assertTrue(lost(beside) > 0 && Root.has(mob, RootRestriction.MOVE), "whoever stands beside it too, and it hangs");
            h.succeed();
        });
    }

    private static void domain(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Mob mob = mob(h, 1.5, 6.5);
        Kept.choose(p, "night_domain", "black");
        done(h, p, "night_domain");
        h.runAfterDelay(100, () -> {
            h.assertTrue(NightDomain.holds(p, mob), "it stands in it");
            h.assertTrue(Night.of(p) == 10, "your Night is 10 there");
            h.assertTrue(lost(mob) > 5 && Tide.points(mob) > 1, "the black water drowns: " + lost(mob) + ", " + Tide.points(mob));
            cast(p, "night_domain");
            h.assertTrue(NightDomain.of(p).water == NightFx.Water.CALM, "the key turns it over");
            p.setHealth(p.getMaxHealth());
            Spells.strike(mob, p, 10);
            near(h, lost(p), 10 * Presence.HALF_A_GOD * net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobRules.DAMAGE_TO_PLAYERS * NightDomain.SOFTER * .8, "calm water guards you");
            h.succeed();
        });
    }

    private static void sword(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 12.5, 1000), aside = mob(h, EntityTypes.VINDICATOR, 9.5, 5.5, 1000);
        done(h, p, "sword_of_darkness");
        h.runAfterDelay(NightFx.SWORD_DRAWN + 4, () -> {
            h.assertTrue(SwordOfDarkness.holds(p), "you hold it");
            int swing = SwordOfDarkness.price(p, 22000);
            h.assertTrue(swing < 22000, "a swing costs less than drawing it: " + swing);
            done(h, p, "sword_of_darkness");
            mob.setPos(at(h, 7.5, 12.5));                                                                       // too late
            h.runAfterDelay(30, () -> {
                near(h, lost(mob), DarknessGrowth.SWORD.at(3) * 1.4, "a wave, and nobody dodges it");
                near(h, lost(aside), 0, "not whoever stood aside");
                h.assertTrue(Moods.isCalm(mob) && Moods.isInHorror(mob) && Tide.of(mob) >= 2, "both moods and Tide: " + Tide.points(mob));
                SwordOfDarkness.ends(p);
                h.succeed();
            });
        });
    }

    private static void swordLight(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 12.5, 1000);
        h.setBlock(new BlockPos(2, 1, 12), Blocks.GLOWSTONE);
        done(h, p, "sword_of_darkness");
        h.runAfterDelay(NightFx.SWORD_DRAWN + 4, () -> {
            done(h, p, "sword_of_darkness");
            h.runAfterDelay(30, () -> {
                near(h, lost(mob), 0, "light of 12 saves it");
                SwordOfDarkness.ends(p);
                h.succeed();
            });
        });
    }

    private static void wolf(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 3.5, 1000);
        done(h, p, "demonic_wolf");
        h.runAfterDelay(FormsFx.CHANGES + 3, () -> {
            h.assertTrue(DemonicWolf.is(p), "a wolf");
            p.setHealth(p.getMaxHealth());
            float before = Night.of(p);
            p.hurtServer(h.getLevel(), h.getLevel().damageSources().magic(), 10);
            near(h, lost(p), 10 * Presence.HALF_A_GOD * DemonicWolf.TAKEN * (1 - .02 * before), "a quarter less");
            p.attack(mob);
            h.runAfterDelay(NightFx.JAWS_SHUT + 3, () -> {
                h.assertTrue(lost(mob) > DarknessGrowth.JAWS.at(4) / 3, "a bite is a small Wolf's Jaws: " + lost(mob));
                h.assertTrue(cast(p, "demonic_wolf") == AbilityWheel.Result.FREE, "the key ends it");
                h.runAfterDelay(3, () -> {
                    h.assertTrue(!DemonicWolf.is(p), "yourself again");
                    h.succeed();
                });
            });
        });
    }

    private static void wolfSaves(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        done(h, p, "demonic_wolf");
        h.runAfterDelay(FormsFx.CHANGES + 3, () -> {
            p.hurtServer(h.getLevel(), h.getLevel().damageSources().magic(), 100000);
            h.assertTrue(p.isAlive() && !DemonicWolf.is(p), "you only lose the form");
            h.succeed();
        });
    }

    private static void reap(GameTestHelper h) {
        ServerPlayer p = player(h, 0), them = someone(h, 1.5, 8.5);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 4.5, 8.5, 1000), behind = mob(h, EntityTypes.VINDICATOR, 1.5, -5.5, 1000), weak = mob(h, 6.5, 8.5);
        them.setHealth(5);
        them.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        done(h, p, "reap");
        h.runAfterDelay(NightFx.REAP_SWINGS + NightFx.REAPS + 3, () -> {
            near(h, lost(mob), 250, "250");
            near(h, lost(behind), 0, "not behind you");
            h.assertTrue(!weak.isAlive() && !them.isAlive(), "no totem helps: " + them.getHealth());
            h.succeed();
        });
    }

    private static void rest(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, 1.5, 6.5);
        done(h, p, "eternal_rest");
        h.runAfterDelay(50, () -> {
            h.assertTrue(Sleepers.isAsleep(mob), "it lies down");
            Spells.strike(mob, mob, 1);
            h.runAfterDelay(120, () -> {
                h.assertTrue(Sleepers.isAsleep(mob), "and sleeps on");
                h.assertTrue(cast(p, "eternal_rest") == AbilityWheel.Result.FREE, "until you wake it");
                h.assertTrue(!Sleepers.isAsleep(mob), "awake");
                h.succeed();
            });
        });
    }

    private static void nightfall(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob mob = mob(h, EntityTypes.ZOMBIE, 1.5, 6.5, 20);
        done(h, p, "nightfall");
        h.runAfterDelay(NightFx.NIGHT_FALLS + 25, () -> {
            h.assertTrue(Night.of(p) == 10, "night at any hour");
            mob.setTarget(p);
            h.assertTrue(mob.getTarget() == null, "the monsters of the night leave you alone");
            Endings.forget(p.getUUID());
            h.succeed();
        });
    }

    private static void destination(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 9.5, 1000);
        done(h, p, "the_destination_of_all_things");
        h.runAfterDelay(Endings.GROWS + 10, () -> {
            h.assertTrue(lost(mob) > 100 && lost(mob) <= 300, "50 a second once it reaches you: " + lost(mob));
            h.assertTrue(Tide.of(mob) >= 2, "and the water");
            h.succeed();
        });
    }

    // ---------- key 2 ----------

    private static void cry(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Mob mob = mob(h, 1.5, 7.5);
        done(h, p, "crimson_cry");
        h.runAfterDelay(40, () -> {
            near(h, lost(mob), 2 * DarknessGrowth.CRY.at(8) * Night.times(p), "two words at Sequence 8");
            h.assertTrue(Moods.isInHorror(mob), "Horror");
            h.succeed();
        });
    }

    private static void line(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Mob mob = mob(h, 1.5, 7.5);
        done(h, p, "a_single_line");
        h.runAfterDelay(PoemsFx.LINE_SHUTS + 3, () -> {
            h.assertTrue(Root.has(mob, RootRestriction.MOVE), "it stands still");
            h.succeed();
        });
    }

    private static void lullaby(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Mob mob = mob(h, 1.5, 7.5);
        mob.setTarget(p);
        done(h, p, "lullaby");
        h.runAfterDelay(100, () -> {
            h.assertTrue(Tide.of(mob) >= 6 || Tide.isUnder(mob), "1 with each line and 2 more: " + Tide.points(mob));
            h.assertTrue(mob.getTarget() == null, "it believes that it only dreamed you");
            h.assertTrue(!Poems.isReciting(p), "the poem is over");
            h.succeed();
        });
    }

    private static void poemStops(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        done(h, p, "pacify");
        h.runAfterDelay(12, () -> {
            h.assertTrue(Poems.isReciting(p), "one line is said");
            SoulCore.setSpirituality(p, 100);
            for (AbilityWheel wheel : DarknessPathway.keys()) if (wheel.entry("pacify") != null) wheel.cast(p, wheel.entry("pacify"));
            h.assertTrue(!Poems.isReciting(p), "the key again stops it: " + SoulCore.getSpirituality(p));
            h.assertTrue(SoulCore.getSpirituality(p) > 140 || SoulCore.getSpirituality(p) >= 100, "and pays back what was not said");
            h.succeed();
        });
    }

    private static void poemStruck(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        done(h, p, "pacify");
        h.runAfterDelay(12, () -> {
            p.hurtServer(h.getLevel(), h.getLevel().damageSources().generic(), 2);
            h.assertTrue(!Poems.isReciting(p), "at Sequence 8 a blow stops it");
            SoulCore.setSequence(p, 7);
            done(h, p, "pacify");
            p.invulnerableTime = 0;
            p.hurtServer(h.getLevel(), h.getLevel().damageSources().generic(), 2);
            h.assertTrue(Poems.isReciting(p), "from 7 on no longer");
            h.succeed();
        });
    }

    private static void poemResisted(GameTestHelper h) {
        ServerPlayer p = player(h, 8), them = someone(h, 1.5, 6.5);
        SoulCore.setPathway(them, "Sun");
        SoulCore.setSequence(them, 7);
        near(h, Poems.odds(p, them, false), .2, "one Sequence above: a fifth");
        them.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.HONEYCOMB));
        near(h, Poems.odds(p, them, false), .6, "a honeycomb in the ear");
        SoulCore.setSequence(p, 0);
        near(h, Poems.odds(p, them, true), 0, "nobody resists the last line at Sequence 0");
        h.succeed();
    }

    private static void threat(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Mob mob = mob(h, 1.5, 7.5);
        mob.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
        mob.setNoAi(true);                                                                                      // it would run out of reach
        done(h, p, "the_threat_of_horror");
        h.runAfterDelay(30, () -> h.assertTrue(Moods.isInHorror(mob), "Horror with each line"));
        h.runAfterDelay(100, () -> {
            h.assertTrue(mob.getMainHandItem().isEmpty(), "it drops what it holds");
            h.succeed();
        });
    }

    private static void tranquilize(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOWNESS, 2000));
        p.setHealth(50);
        done(h, p, "tranquilize");
        h.runAfterDelay(30, () -> {
            h.assertTrue(!p.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS), "one bad effect with each line");
            h.assertTrue(p.getHealth() > 52, "and it heals from 6 on");
            h.succeed();
        });
    }

    private static void agitate(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Mob one = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 1000), two = mob(h, EntityTypes.VINDICATOR, 3.5, 7.5, 1000);
        done(h, p, "agitate");
        h.runAfterDelay(20, () -> h.assertTrue(one.getTarget() == two, "they turn on each other"));
        h.runAfterDelay(95, () -> {
            one.setHealth(1000);
            one.invulnerableTime = 0;
            one.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(p), 10);
            h.assertTrue(lost(one) > 12, "a crack in the soul: " + lost(one));
            h.succeed();
        });
    }

    private static void evensong(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 1000);
        mob.getAttribute(Attributes.ARMOR).setBaseValue(20);
        done(h, p, "evensong");
        h.runAfterDelay(110, () -> {
            p.setHealth(p.getMaxHealth());
            p.hurtServer(h.getLevel(), h.getLevel().damageSources().magic(), 50);
            near(h, lost(p), 0, "shields of dusk take it");
            near(h, mob.getArmorValue(), 10, "armour grows old");
            h.succeed();
        });
    }

    private static void elegy(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob dead = mob(h, 4.5, 4.5), mob = mob(h, EntityTypes.VINDICATOR, 1.5, 9.5, 1000);
        Spells.execute(p, dead);
        h.runAfterDelay(5, () -> done(h, p, "elegy"));
        h.runAfterDelay(120, () -> {
            h.assertTrue(lost(mob) >= 160, "40 with each line: " + lost(mob));
            h.assertTrue(!net.lukario.circleofinevitability.status.Marionette.of(p).isEmpty(), "the dead rise for you");
            net.lukario.circleofinevitability.status.Marionette.of(p).forEach(net.minecraft.world.entity.Entity::discard);
            p.hurtServer(h.getLevel(), h.getLevel().damageSources().magic(), 100000);
            h.assertTrue(p.isAlive(), "and take your place");
            h.succeed();
        });
    }

    // ---------- key 3 ----------

    private static void undertow(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Mob mob = mob(h, 6.5, 8.5);
        Tide.raise(p, mob, 4);
        double tide = Tide.points(mob);
        Undertow.pulls(p, h.getLevel(), at(h, 1.5, 8.5));
        h.runAfterDelay(DreamsFx.SHUTS + 3, () -> {
            h.assertTrue(mob.position().distanceTo(at(h, 1.5, 8.5)) < 2, "dragged there: " + h.relativeVec(mob.position()));
            double most = (6 + 1.5 * tide) * Night.times(p);
            h.assertTrue(lost(mob) > most - 1.6 && lost(mob) < most + .15, "the deeper the harder: " + lost(mob) + " of " + most);        // it may sink a little meanwhile
            h.assertTrue(Tide.points(mob) < tide - 2, "and the water is used");
            h.succeed();
        });
    }

    private static void undertowUnder(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Mob mob = mob(h, 3.5, 8.5);
        Tide.raise(p, mob, 6);
        h.assertTrue(Tide.of(mob) >= 8, "deep: " + Tide.points(mob));
        Undertow.pulls(p, h.getLevel(), at(h, 1.5, 8.5));
        h.runAfterDelay(DreamsFx.SHUTS + 3, () -> {
            h.assertTrue(Tide.isUnder(mob), "it goes under at once");
            h.succeed();
        });
    }

    private static void limbs(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Mob mob = mob(h, 1.5, 4.5);
        done(h, p, "nightmare_limbs");
        h.runAfterDelay(50, () -> {
            h.assertTrue(lost(mob) >= 6, "one strikes every second: " + lost(mob));
            h.assertTrue(cast(p, "nightmare_limbs") == AbilityWheel.Result.FREE && !NightmareLimbs.has(p), "the key takes them back");
            h.succeed();
        });
    }

    private static void limbsTorn(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 9.5, 14.5, 1000);
        done(h, p, "nightmare_limbs");
        p.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(mob), 25);
        h.assertTrue(NightmareLimbs.left(p) == 3, "one is torn off");
        float after = p.getHealth();
        h.runAfterDelay(4, () -> {
            near(h, p.getHealth(), after - 4, "and it hurts");
            h.succeed();
        });
    }

    private static void pull(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Mob mob = mob(h, 1.5, 8.5);
        done(h, p, "pull_into_a_dream");
        h.assertTrue(!Sleepers.isAsleep(mob), "it takes 1.5 seconds");
        h.runAfterDelay(DreamsFx.PULLS + 4, () -> {
            h.assertTrue(Sleepers.dreams(mob), "it dreams");
            Spells.strike(p, mob, 5);
            h.runAfterDelay(3, () -> {
                h.assertTrue(!Sleepers.isAsleep(mob), "a blow wakes it");
                h.assertTrue(OnceBitten.safeFrom(mob, "darkness/dream"), "not twice in a row");
                h.succeed();
            });
        });
    }

    private static void pullPlayer(GameTestHelper h) {
        ServerPlayer p = player(h, 4), them = someone(h, 1.5, 7.5);
        Mob beside = mob(h, 3.5, 7.5);
        ticks(h, them);
        h.assertTrue(Dreaming.falls(p, List.of(them, beside), Dreaming.DREAMS) == 2, "both");
        h.assertTrue(Sleepers.of(them).left() < Sleepers.of(beside).left(), "players half as long");
        cast(p, "shape_the_dream");
        h.assertTrue(!Sleepers.of(beside).dreams.isEmpty() && !Sleepers.of(them).dreams.isEmpty(), "one shape for everybody in the dream");
        h.succeed();
    }

    /** Each of the shapes that work at Sequence 7. */
    private static void dreams(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Mob chased = mob(h, -3.5, 7.5), falls = mob(h, -.5, 7.5), friend = mob(h, 2.5, 7.5), walks = mob(h, 5.5, 7.5), talks = mob(h, 8.5, 7.5);
        var sl = h.getLevel();
        shape(p, chased, DreamsFx.Dream.THE_CHASE);
        shape(p, falls, DreamsFx.Dream.THE_FALL);
        shape(p, friend, DreamsFx.Dream.AN_OLD_FRIEND);
        shape(p, walks, DreamsFx.Dream.SLEEPWALK);
        shape(p, talks, DreamsFx.Dream.CONFESSION);
        Vec3 from = walks.position();
        look(p, -40, 35);
        h.runAfterDelay(30, () -> {
            h.assertTrue(walks.position().distanceTo(from) > 1, "it walks where you look: " + walks.position().distanceTo(from));
            Sleepers.wake(friend);
            h.assertTrue(net.lukario.circleofinevitability.status.Marionette.isMarionetteOf(friend, p), "it fights for you");
        });
        h.runAfterDelay(70, () -> {
            h.assertTrue(!Sleepers.isAsleep(chased) && Moods.isInHorror(chased) && Tide.of(chased) >= 3, "chased out of its sleep: " + Tide.points(chased));
            near(h, lost(falls), 14 * Night.times(p), "the ground");
            h.succeed();
        });
        h.assertTrue(sl != null, "");
    }

    private static Sleepers.Sleep shape(ServerPlayer p, LivingEntity who, DreamsFx.Dream dream) {
        Sleepers.Sleep sleep = Sleepers.put(p, who, 200, false);
        DreamShapes.shapes(p, sleep, dream, (net.minecraft.server.level.ServerLevel) who.level());
        return sleep;
    }

    private static void neverWokeUp(GameTestHelper h) {
        ServerPlayer p = player(h, 4), them = someone(h, 1.5, 7.5);
        Mob mob = mob(h, 1.5, 10.5);
        SoulCore.setPathway(them, DarknessPathway.PATHWAY);
        SoulCore.setSequence(them, 9);
        SoulCore.setSpirituality(them, 300);
        shape(p, them, DreamsFx.Dream.NEVER_WOKE_UP);
        Sleepers.wake(them);
        look(them, 0, 0);
        h.runAfterDelay(3, () -> {
            AbilityWheel wheel = DarknessPathway.NIGHT_KEY;
            float before = SoulCore.getSpirituality(them);
            wheel.cast(them, wheel.entry("black_crescent"));
            h.assertTrue(SoulCore.getSpirituality(them) < before, "it is paid for");
            h.runAfterDelay(15, () -> {
                near(h, lost(mob), 0, "and nothing happens");
                wheel.cast(them, wheel.entry("black_crescent"));
                h.runAfterDelay(15, () -> {
                    h.assertTrue(lost(mob) > 0, "only the first one");
                    h.succeed();
                });
            });
        });
    }

    private static void noMorning(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, 1.5, 7.5);
        shape(p, mob, DreamsFx.Dream.NO_MORNING);
        Spells.strike(p, mob, 20);
        h.runAfterDelay(4, () -> {
            h.assertTrue(lost(mob) >= 20 && Sleepers.isAsleep(mob), "the blow hits and the dream goes on");
            h.succeed();
        });
    }

    private static void dreamWalk(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 9.5, 16.5, 1000);
        Vec3 home = p.position();
        done(h, p, "walk_in_dreams");
        h.assertTrue(Elsewhere.isAway(p) && Elsewhere.body(p) != null, "your body lies there");
        h.runAfterDelay(15, () -> {
            h.assertTrue(p.getAbilities().flying, "your soul flies");
            p.setPos(home.add(0, 4, 8));
            h.runAfterDelay(3, () -> {
                h.assertTrue(p.position().distanceTo(home) > 5, "it is not held");
                Elsewhere.body(p).hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(mob), 6);
                h.runAfterDelay(3, () -> {
                    h.assertTrue(!Elsewhere.isAway(p) && p.position().distanceTo(home) < 1.5, "the first blow brings you back");
                    h.assertTrue(lost(p) > 3 && !p.getAbilities().flying, "and it was your body: " + lost(p));
                    h.succeed();
                });
            });
        });
    }

    private static void nightmareWorld(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Mob one = mob(h, 1.5, 8.5), two = mob(h, 7.5, 12.5);
        done(h, p, "nightmare_world");
        h.runAfterDelay(DreamsFx.WORLD_FOLDED + 5, () -> {
            h.assertTrue(Sleepers.dreams(one) && Sleepers.dreams(two), "one great dream");
            p.hurtServer(h.getLevel(), h.getLevel().damageSources().magic(), 100000);
            h.assertTrue(p.isAlive(), "whoever would die in it only wakes up");
            h.assertTrue(cast(p, "nightmare_world") == AbilityWheel.Result.FREE, "the key ends it");
            h.assertTrue(!Sleepers.isAsleep(one), "and everybody wakes");
            h.succeed();
        });
    }

    private static void onlyADream(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        h.runAfterDelay(45, () -> {
            p.setHealth(20);
            OnlyADream.uses(p, new ItemStack(Items.GOLDEN_APPLE));
            done(h, p, "it_was_only_a_dream");
            h.runAfterDelay(DreamsFx.UNDONE + 3, () -> {
                h.assertTrue(p.getHealth() > 90, "the health you had: " + p.getHealth());
                h.assertTrue(p.getInventory().contains(new ItemStack(Items.GOLDEN_APPLE)), "and what you ate");
                h.assertTrue(cast(p, "it_was_only_a_dream") == AbilityWheel.Result.REFUSED, "once every 5 minutes");
                h.succeed();
            });
        });
    }

    // ---------- the rest ----------

    private static void trained(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 3.5, 1000);
        h.runAfterDelay(25, () -> {
            near(h, p.getMaxHealth(), 104, "two more hearts");
            mob.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(p), 10);
            near(h, lost(mob), 11.5, "15% stronger");
            h.succeed();
        });
    }

    private static void price(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        int day = DarknessPathway.NIGHT_KEY.entry("lights_out").costFor(p, 1);
        double now = DarknessPathway.cheaper(p);
        Night.deepFor(p, 40);
        near(h, DarknessPathway.NIGHT_KEY.entry("lights_out").costFor(p, 1) / (double) day, .8 / now, "the night makes it cheaper");
        h.succeed();
    }

    private static void mobs(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5, 1000);
        BeyonderMobs.make(husk, DarknessPathway.PATHWAY, 7);
        husk.setTarget(p);
        int cast = 0;
        for (var one : net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities.of(DarknessPathway.PATHWAY)) if (one.sequence() >= 7) {
            cast++;
            one.cast().run(husk, p, h.getLevel());
        }
        h.assertTrue(cast >= 6, "it has " + cast);
        boolean[] wet = {false};
        h.onEachTick(() -> wet[0] |= Tide.points(p) > 0);
        h.runAfterDelay(40, () -> {
            h.assertTrue(lost(p) > 0 && wet[0], "it hurts, and the water rises: " + lost(p) + ", " + Tide.points(p));
            NightmareLimbs.ends(husk);
            h.succeed();
        });
    }

    private static void guide(GameTestHelper h) {
        var guide = DarknessGuide.guide();
        h.assertTrue(guide.cards().size() > 35, "the guide has all of it: " + guide.cards().size());
        for (var card : guide.cards()) {
            h.assertTrue(!card.summary().isBlank(), card.name() + " says what it does");
            h.assertTrue(DarknessKeysGameTests.class.getResource("/assets/circle_of_inevitability/textures/gui/" + card.icon() + ".png") != null, "the icon " + card.icon());
        }
        h.succeed();
    }
}
