package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.combat.AbilityCharge;
import net.lukario.circleofinevitability.combat.Enclosure;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Passages;
import net.lukario.circleofinevitability.combat.Permissions;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** Keys 1 to 3 of the Fool Pathway. Run: ./gradlew runGameTestServer -PonlyTests=fool_pathway_keys_* */
public final class FoolKeysGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        for (int sequence = 0; sequence <= 9; sequence++) {
            int now = sequence;
            test("everything_at_" + now, h -> everything(h, now));
        }
        test("eyes", FoolKeysGameTests::eyes);
        test("eyes_open", FoolKeysGameTests::eyesOpen);
        test("eyes_miss", FoolKeysGameTests::eyesMiss);
        test("card", FoolKeysGameTests::card);
        test("cards_come_true", FoolKeysGameTests::cardsComeTrue);
        test("card_second", FoolKeysGameTests::cardSecond);
        test("card_under", FoolKeysGameTests::cardUnder);
        test("card_far", FoolKeysGameTests::cardFar);
        test("spirit_vision", FoolKeysGameTests::spiritVision);
        test("coin", FoolKeysGameTests::coin);
        test("coin_turned", FoolKeysGameTests::coinTurned);
        test("dowsing", FoolKeysGameTests::dowsing);
        test("dream", FoolKeysGameTests::dream);
        test("jam_hits", FoolKeysGameTests::jamHits);
        test("jam_ends_well", FoolKeysGameTests::jamEndsWell);
        test("spirit_walk", FoolKeysGameTests::spiritWalk);
        test("lights", FoolKeysGameTests::lights);
        test("nobody_dies", FoolKeysGameTests::nobodyDies);
        test("friend", FoolKeysGameTests::friend);
        test("be_back", FoolKeysGameTests::beBack);
        test("daggers", FoolKeysGameTests::daggers);
        test("smile", FoolKeysGameTests::smile);
        test("smile_kills", FoolKeysGameTests::smileKills);
        test("smile_halved", FoolKeysGameTests::smileHalved);
        test("somersault", FoolKeysGameTests::somersault);
        test("figurine", FoolKeysGameTests::figurine);
        test("figurine_stands", FoolKeysGameTests::figurineStands);
        test("painted_fire", FoolKeysGameTests::paintedFire);
        test("hidden", FoolKeysGameTests::hidden);
        test("reveal", FoolKeysGameTests::reveal);
        test("thought", FoolKeysGameTests::thought);
        test("blind", FoolKeysGameTests::blind);
        test("history", FoolKeysGameTests::history);
        test("bullet", FoolKeysGameTests::bullet);
        test("transfer", FoolKeysGameTests::transfer);
        test("flaming_jump", FoolKeysGameTests::flamingJump);
        test("flames", FoolKeysGameTests::flames);
        test("takes", FoolKeysGameTests::takes);
        test("changes_hands", FoolKeysGameTests::changesHands);
        test("sleeve", FoolKeysGameTests::sleeve);
        test("edges", FoolKeysGameTests::edges);
        test("two_places", FoolKeysGameTests::twoPlaces);
        test("no_way_out", FoolKeysGameTests::noWayOut);
        test("skip", FoolKeysGameTests::skip);
        test("skip_animal", FoolKeysGameTests::skipAnimal);
        test("another_target", FoolKeysGameTests::anotherTarget);
        test("lends", FoolKeysGameTests::lends);
        test("lends_permission", FoolKeysGameTests::lendsPermission);
        test("no_distance", FoolKeysGameTests::noDistance);
        test("star", FoolKeysGameTests::star);
        test("star_breaks", FoolKeysGameTests::starBreaks);
        test("acrobat", FoolKeysGameTests::acrobat);
        test("danger", FoolKeysGameTests::danger);
        test("soft_bones", FoolKeysGameTests::softBones);
        test("price", FoolKeysGameTests::price);
        test("mob_paper", FoolKeysGameTests::mobPaper);
        test("mobs", FoolKeysGameTests::mobs);
        test("guide", FoolKeysGameTests::guide);
        // what reaches far reaches the test beside this one
        Spells.addSeparationCheck((caster, other) -> caster instanceof ServerPlayer && caster.getName().getString().startsWith("fool-") && caster.level() == other.level() && caster.position().subtract(other.position()).horizontalDistance() > 30);
    }

    private static void test(String name, Consumer<GameTestHelper> what) { FUNCTIONS.register("fool_pathway_keys_" + name, () -> what); }

    private FoolKeysGameTests() {}

    // ---------- what the tests need ----------

    /** In the middle, looking south (+z), in a stone room 20 blocks wide and 28 long. */
    static ServerPlayer player(GameTestHelper h, int sequence) {
        TestKit.room(h);
        for (int x = -8; x <= 11; x++) for (int z = -8; z <= 20; z++) for (int y = 0; y <= 9; y++) if (y % 9 == 0 || x == -8 || x == 11 || z == -8 || z == 20) h.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        ServerPlayer p = someone(h, 1.5, 1.5);
        SoulCore.setPathway(p, FoolPathway.PATHWAY);
        SoulCore.setSequence(p, sequence);
        for (var one : net.lukario.circleofinevitability.combat.Permissions.all()) if (one.pathway().equals(FoolPathway.PATHWAY)) net.lukario.circleofinevitability.combat.Permissions.turn(p, one, false); // they reach the tests beside this one
        SoulCore.setSpirituality(p, 1000000);
        FoolPassives.hearts(p, sequence);
        p.setHealth(p.getMaxHealth());
        look(p, 0, 0);
        TestKit.ticking(h, 24);
        p.setChunkTrackingView(net.minecraft.server.level.ChunkTrackingView.of(p.chunkPosition(), 5));
        ticks(h, p);
        h.addCleanup(ok -> {
            SpiritWalk.left(p);
            for (Lies.Lie lie : Lies.of(p)) lie.end();
            HideAThing.forget(p);
            SevenLights.forget(p.getUUID());
        });
        return p;
    }

    static void ticks(GameTestHelper h, ServerPlayer p) { h.onEachTick(() -> { if (p.isAlive() && !p.isRemoved()) p.doTick(); }); }

    static ServerPlayer someone(GameTestHelper h, double x, double z) {
        ServerPlayer p = TestKit.player(h).namePrefix("fool-").at(x, 1, z).spawn();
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
        FoolPathway.forget(p.getUUID());
        SoulCore.setSpirituality(p, 1000000);
        for (AbilityWheel wheel : FoolPathway.keys()) if (wheel.entry(id) != null) return wheel.cast(p, wheel.entry(id));
        throw new IllegalArgumentException(id);
    }

    static void done(GameTestHelper h, ServerPlayer p, String id) {
        AbilityWheel.Result result = cast(p, id);
        h.assertTrue(result == AbilityWheel.Result.DONE, id + " goes off: " + result);
    }

    static float lost(LivingEntity one) { return one.getMaxHealth() - one.getHealth(); }

    static void near(GameTestHelper h, double is, double wanted, String what) { h.assertTrue(Math.abs(is - wanted) < .15, what + ": " + is + ", not " + wanted); }

    static Vec3 at(GameTestHelper h, double x, double z) { return h.absoluteVec(new Vec3(x, 1, z)); }

    private static void strikes(LivingEntity by, LivingEntity whom, float amount) {
        whom.invulnerableTime = 0;
        whom.hurtServer((ServerLevel) whom.level(), by.damageSources().mobAttack(by), amount);
    }

    // ---------- all of it, at every Sequence ----------

    /** What reaches the tests beside this one, or takes the player away. */
    private static final Set<String> NOT_HERE = Set.of("walk_in_the_spirit_world", "speak_the_future", "fool_history", "two_places", "the_seven_lights", "fool_time",
            "small_as_a_bookmark", "body_and_spirit", "change_the_place", "take_the_threads", "pull_a_thread", "through_its_eyes", "threads_of_a_concept",
            "something_is_wrong", "go_unseen", "grant_a_wish", "make_a_wish", "the_curtain",
            "call_it_up", "hide_in_the_fog", "fog_and_frost", "a_scene_from_the_past");

    private static void everything(GameTestHelper h, int sequence) {
        ServerPlayer p = player(h, sequence);
        Mob one = mob(h, EntityTypes.VINDICATOR, 1.5, 6.5, 1000), other = mob(h, EntityTypes.HUSK, 3.5, 7.5, 1000);
        int[] at = {0};
        List<AbilityWheel.Entry> all = new ArrayList<>();
        for (AbilityWheel wheel : FoolPathway.keys()) for (AbilityWheel.Entry entry : wheel.entries()) {
            h.assertTrue(!entry.description(p).isBlank(), entry.key() + " says what it does");
            h.assertTrue(entry.costFor(p, 1) > 0, entry.key() + " costs something");
            if (sequence <= entry.sequence() && !NOT_HERE.contains(entry.key())) all.add(entry);
        }
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS));
        h.setBlock(new BlockPos(5, 1, 5), Blocks.CAMPFIRE);
        for (AbilityWheel.Entry entry : all) h.runAfterDelay(2 + 12 * at[0]++, () -> {
            p.setPos(at(h, 1.5, 1.5));
            p.setHealth(p.getMaxHealth());
            look(p, 0, 0);
            one.setPos(at(h, 1.5, 6.5));
            one.setHealth(1000);
            other.setHealth(1000);
            cast(p, entry.key());
        });
        boolean[] came = {false};
        h.onEachTick(() -> came[0] |= lost(one) + lost(other) > 0);
        h.runAfterDelay(12 * at[0] + 130, () -> {
            h.assertTrue(p.isAlive() && one.isAlive() && other.isAlive(), "nobody died of it: " + p.getHealth() + ", " + one.getHealth() + ", " + other.getHealth());
            h.assertTrue(came[0], "and something came of it");
            h.succeed();
        });
    }

    // ---------- five eyes ----------

    private static void eyes(GameTestHelper h) {
        ServerPlayer p = player(h, 7), weak = someone(h, 3.5, 1.5);
        SoulCore.setPathway(weak, FoolPathway.PATHWAY);
        SoulCore.setSequence(weak, 8);
        Mob mob = mob(h, 1.5, 6.5), beast = mob(h, EntityTypes.SPIDER, 4.5, 6.5, 40), golem = mob(h, EntityTypes.IRON_GOLEM, 7.5, 6.5, 100), other = mob(h, -3.5, 6.5);
        FiveEyes.shut(p, mob, 4);
        h.assertTrue(FiveEyes.of(mob) == 4 && FiveEyes.of(mob, p) == 4 && !FiveEyes.stares(mob), "four eyes");
        h.assertTrue(FiveEyes.of(mob, weak) == 0, "and they count for whoever closed them");
        FiveEyes.shut(p, mob, 1);
        h.assertTrue(FiveEyes.stares(mob), "five: it stares");
        FiveEyes.shut(p, beast, 5);
        FiveEyes.shut(p, golem, 5);
        FiveEyes.shut(weak, other, 5);
        h.assertTrue(FiveEyes.of(beast) == 3 && FiveEyes.of(golem) == 1 && FiveEyes.of(other) == 3, "a beast has three, a machine one, and at Sequence 8 three close: " + FiveEyes.of(beast) + ", " + FiveEyes.of(golem) + ", " + FiveEyes.of(other));
        h.assertTrue(FiveEyes.fallsFor(p, weak, "a") && !FiveEyes.fallsFor(p, weak, "a"), "the same trick does not work twice in a row");
        h.succeed();
    }

    private static void eyesOpen(GameTestHelper h) {
        ServerPlayer p = player(h, 7), other = someone(h, 4.5, 6.5);
        FiveEyes.shut(p, other, 2);
        h.runAfterDelay(70, () -> {
            h.assertTrue(FiveEyes.of(other) == 1, "three seconds of thinking open one: " + FiveEyes.of(other));
            h.succeed();
        });
    }

    private static void eyesMiss(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Mob mob = mob(h, 1.5, 3.5);
        FiveEyes.shut(p, mob, 1);
        int went = 0;
        for (int i = 0; i < 200; i++) if (FiveEyes.goesPast(mob, p)) went++;
        h.assertTrue(went > 25 && went < 80, "about a quarter goes past: " + went);
        h.assertTrue(!FiveEyes.goesPast(p, mob), "yours do not");
        h.succeed();
    }

    // ---------- key 1 ----------

    private static void card(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob mob = mob(h, 1.5, 7.5);
        Deck.puts(p, CardsFx.Card.THE_SUN);
        done(h, p, "throw_a_card");
        h.runAfterDelay(16, () -> {
            h.assertTrue(lost(mob) >= FoolGrowth.CARD.at(9) - .1 && mob.isOnFire(), "it cuts and burns: " + lost(mob));
            h.assertTrue(Deck.first(p) != CardsFx.Card.THE_SUN, "and the next one lies on top");
            h.succeed();
        });
    }

    private static void cardsComeTrue(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Mob mob = mob(h, 1.5, 7.5), near = mob(h, 4.5, 7.5);
        Vec3 from = p.getEyePosition();
        Deck.hits(p, mob, h.getLevel(), CardsFx.Card.THE_MOON, 1, from);
        h.runAfterDelay(10, () -> {
            h.assertTrue(FiveEyes.of(mob, p) == 1, "The Moon closes an eye");
            float before = near.getHealth();
            Deck.hits(p, mob, h.getLevel(), CardsFx.Card.THE_LOVERS, 1, from);
            Deck.hits(p, mob, h.getLevel(), CardsFx.Card.THE_HANGED_MAN, 1, from);
            Deck.hits(p, mob, h.getLevel(), CardsFx.Card.THE_MAGICIAN, 1, from);
            h.runAfterDelay(10, () -> {
                near(h, before - near.getHealth(), FoolGrowth.CARD.at(7), "The Lovers: the nearest takes the same");
                h.assertTrue(Root.has(mob, RootRestriction.MOVE), "The Hanged Man holds it");
                h.assertTrue(Deck.price(p, 30) <= FoolGrowth.CARD_COST.at(7) / 2 + 1, "The Magician: half the price: " + Deck.price(p, 30));
                mob.setHealth(20);
                Deck.hits(p, mob, h.getLevel(), CardsFx.Card.DEATH, 1, from);
                h.runAfterDelay(10, () -> {
                    h.assertTrue(!mob.isAlive(), "Death takes whoever is almost dead");
                    h.succeed();
                });
            });
        });
    }

    private static void cardSecond(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        mob(h, 1.5, 7.5);
        Deck.puts(p, CardsFx.Card.DEATH);
        Deck.puts(p, CardsFx.Card.THE_SUN);
        CardsFx.Card first = Deck.first(p);
        FoolPathway.DESTINY_KEY.select(p, FoolPathway.DESTINY_KEY.entry("throw_a_card"));
        FoolPathway.foolKeyOne(p, p.level(), p.level(), false, new AbilityCharge(FoolPathway.HELD + 4, FoolPathway.HOLD));
        h.assertTrue(Deck.first(p) == first, "held: the second card went, the first is still there");
        h.succeed();
    }

    private static void cardUnder(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Deck.puts(p, CardsFx.Card.THE_TOWER);
        look(p, 0, 85);
        done(h, p, "throw_a_card");
        h.assertTrue(Deck.first(p) != CardsFx.Card.THE_TOWER, "it lies under the deck now");
        h.succeed();
    }

    private static void cardFar(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 12.5, 1000);
        for (int x = 0; x <= 3; x++) for (int y = 1; y <= 3; y++) h.setBlock(new BlockPos(x, y, 6), Blocks.STONE);
        Deck.puts(p, CardsFx.Card.THE_STAR);
        done(h, p, "throw_a_card");
        h.assertTrue(lost(mob) >= FoolGrowth.CARD.at(1) - .1, "through a wall, at once: " + lost(mob));
        h.succeed();
    }

    private static void spiritVision(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        done(h, p, "spirit_vision");
        h.assertTrue(SpiritVision.isOn(p), "on");
        h.assertTrue(cast(p, "spirit_vision") == AbilityWheel.Result.FREE && !SpiritVision.isOn(p), "a second press ends it for nothing");
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        h.assertTrue(!SpiritVision.isMagical(sword), "an ordinary sword");
        h.succeed();
    }

    private static void coin(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        var question = Coin.QUESTIONS.get("danger");
        h.assertTrue(question.ask().asks(p, p.level()).side() == FateFx.Side.TAILS, "nobody wants to hurt you");
        Mob mob = mob(h, 1.5, 7.5);
        mob.setTarget(p);
        h.assertTrue(question.ask().asks(p, p.level()).side() == FateFx.Side.HEADS, "and now somebody does");
        h.setBlock(new BlockPos(1, 2, 3), Blocks.TRAPPED_CHEST);
        h.assertTrue(Coin.QUESTIONS.get("safe").ask().asks(p, p.level()).side() == FateFx.Side.TAILS, "a trapped chest is not safe");
        done(h, p, "flip_a_coin");
        h.succeed();
    }

    private static void coinTurned(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Mob mob = mob(h, 1.5, 7.5);
        mob.setTarget(p);
        Kept.choose(p, "flip_a_coin", "danger");
        done(h, p, "flip_a_coin");
        h.runAfterDelay(40, () -> {
            h.assertTrue(Coin.turnsOver(p, p.level(), Coin.QUESTIONS.get("danger")), "the coin turns over");
            mob.setTarget(p);
            h.assertTrue(mob.getTarget() == null, "and nobody wants to hurt you");
            h.assertTrue(!Coin.mayTurn(p, "danger"), "once a day");
            h.succeed();
        });
    }

    private static void dowsing(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        h.setBlock(new BlockPos(6, 1, 9), Blocks.DIAMOND_ORE);
        Dowsing.says(p, "diamond_ore");
        h.assertTrue(cast(p, "dowsing_rod") == AbilityWheel.Result.DONE, "a name costs something");
        h.runAfterDelay(30, () -> {
            Vec3 at = Dowsing.points(p);
            h.assertTrue(at != null && at.distanceTo(h.absoluteVec(new Vec3(6.5, 1.5, 9.5))) < 2, "it points there: " + at);
            h.succeed();
        });
    }

    private static void dream(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        h.setBlock(new BlockPos(2, 1, 5), Blocks.CHEST);
        Kept.choose(p, "dream_divination", "yourself");
        done(h, p, "dream_divination");
        h.runAfterDelay(120, () -> {
            h.assertTrue(p.isAlive() && !p.isSleeping(), "you woke up again");
            h.succeed();
        });
    }

    private static void jamHits(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob mob = mob(h, 1.5, 3.5);
        JamFate.jams(p, mob, FateFx.Jam.HITS);
        for (int i = 0; i < 100; i++) strikes(mob, p, .5f);
        h.assertTrue(lost(p) > 4 && lost(p) < 21, "three of four go past: " + lost(p) + " of 50");
        JamFate.jams(p, p, FateFx.Jam.HITS);
        h.assertTrue(JamFate.times(p) > 1, "and you always hit hard");
        h.succeed();
    }

    private static void jamEndsWell(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Figurines.setSleeve(p, 0);
        JamFate.jams(p, p, FateFx.Jam.ENDS_WELL);
        p.setHealth(4);
        p.invulnerableTime = 0;
        p.hurtServer(p.level(), p.damageSources().generic(), 30);
        h.assertTrue(p.isAlive() && !JamFate.has(p, FateFx.Jam.ENDS_WELL), "it just misses, once");
        h.succeed();
    }

    private static void spiritWalk(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        done(h, p, "walk_in_the_spirit_world");
        h.runAfterDelay(30, () -> {
            h.assertTrue(SpiritWalk.walks(p), "you walk");
            h.assertTrue(cast(p, "walk_in_the_spirit_world") == AbilityWheel.Result.FREE, "and come back for nothing");
            h.runAfterDelay(10, () -> {
                h.assertTrue(!SpiritWalk.walks(p) && p.isAlive() && !p.isSpectator(), "you are back");
                h.succeed();
            });
        });
    }

    private static void lights(GameTestHelper h) {
        ServerPlayer p = player(h, 0), friend = someone(h, 4.5, 1.5);
        var teams = h.getLevel().getScoreboard();
        var team = teams.addPlayerTeam("foolt" + p.getId());
        teams.addPlayerToTeam(p.getScoreboardName(), team);
        teams.addPlayerToTeam(friend.getScoreboardName(), team);
        h.addCleanup(ok -> teams.removePlayerTeam(team));
        Mob mob = mob(h, 1.5, 5.5);
        for (FateFx.Light light : FateFx.Light.values()) {
            SevenLights.calls(p, p.level(), light);
            h.assertTrue(p.isAlive(), light.title);
        }
        SevenLights.calls(p, p.level(), FateFx.Light.INDIGO);
        h.runAfterDelay(30, () -> {
            strikes(mob, friend, 10);
            h.assertTrue(lost(friend) == 0 && !SevenLights.stops(mob, p), "the indigo Light takes the blow for your friends, not for you: " + lost(friend));
            h.succeed();
        });
    }

    private static void nobodyDies(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob cow = mob(h, EntityTypes.COW, 3.5, 5.5, 10);
        h.assertTrue(Sentences.speak(p, p.level(), FateFx.Sentence.NOBODY_DIES), "said");
        h.runAfterDelay(30, () -> {
            cow.hurtServer(p.level(), p.damageSources().generic(), 50);
            h.assertTrue(cow.isAlive(), "today nobody dies");
            h.succeed();
        });
    }

    private static void friend(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, 1.5, 5.5);
        h.assertTrue(Sentences.speak(p, p.level(), FateFx.Sentence.MY_FRIEND), "said");
        h.runAfterDelay(30, () -> {
            strikes(mob, p, 5);
            strikes(p, mob, 5);
            h.assertTrue(lost(p) == 0 && lost(mob) == 0, "friends do not hurt each other: " + lost(p) + ", " + lost(mob));
            h.succeed();
        });
    }

    private static void beBack(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Figurines.setSleeve(p, 0);
        Vec3 said = p.position();
        h.assertTrue(Sentences.speak(p, p.level(), FateFx.Sentence.WILL_BE_BACK), "said");
        h.runAfterDelay(30, () -> {
            p.setPos(at(h, 6.5, 9.5));
            p.setHealth(1);
            p.invulnerableTime = 0;
            p.hurtServer(p.level(), p.damageSources().generic(), 3);
            h.assertTrue(p.isAlive() && p.position().distanceTo(said) < 2, "and there you are again: " + p.position().distanceTo(said));
            h.succeed();
        });
    }

    // ---------- key 2 ----------

    private static void daggers(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Mob mob = mob(h, 1.5, 8.5);
        done(h, p, "paper_daggers");
        h.runAfterDelay(30, () -> {
            near(h, lost(mob), FoolGrowth.DAGGERS.at(8) * FoolGrowth.DAGGER.at(8), "every one of them hits");
            mob.discard();
            done(h, p, "paper_daggers");
            h.runAfterDelay(30, () -> {
                h.assertTrue(PaperDaggers.stuck(p) > 0, "they stick in the wall");
                h.succeed();
            });
        });
    }

    private static void smile(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Mob mob = mob(h, 1.5, 3.5);
        done(h, p, "smile");
        h.assertTrue(Smile.waits(p) != null, "your face needs rest");
        strikes(mob, p, 20);
        h.assertTrue(lost(p) == 0, "nothing hurts you");
        h.assertTrue(FiveEyes.of(mob, p) == 1, "and it closes an eye");
        h.runAfterDelay(110, () -> {
            h.assertTrue(lost(p) > 13 && lost(p) <= 16.2, "the bill: 80%: " + lost(p));
            h.succeed();
        });
    }

    private static void smileKills(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Mob mob = mob(h, 1.5, 3.5);
        done(h, p, "smile");
        strikes(mob, p, 160);
        h.runAfterDelay(120, () -> {
            h.assertTrue(!p.isAlive(), "it can kill you: " + p.getHealth());
            h.succeed();
        });
    }

    private static void smileHalved(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Mob mob = mob(h, 1.5, 5.5);
        done(h, p, "smile");
        strikes(mob, p, 20);
        done(h, p, "reveal");
        h.runAfterDelay(130, () -> {
            h.assertTrue(lost(p) > 4 && lost(p) < 8, "half of the bill is theirs: " + lost(p));
            h.succeed();
        });
    }

    private static void somersault(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Mob mob = mob(h, 1.5, 0.5);
        Vec3 was = p.position();
        done(h, p, "somersault");
        h.assertTrue(Somersault.turns(p), "you turn");
        strikes(mob, p, 10);
        h.assertTrue(lost(p) == 0, "and nothing hits you");
        h.runAfterDelay(25, () -> {
            h.assertTrue(p.position().distanceTo(was) > 3, "you are somewhere else: " + p.position().distanceTo(was));
            h.assertTrue(!Lies.of(p).isEmpty(), "an image of you stayed");
            h.succeed();
        });
    }

    private static void figurine(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Mob mob = mob(h, 1.5, 3.5);
        look(p, 0, 0);
        done(h, p, "paper_figurine");
        h.runAfterDelay(50, () -> {
            h.assertTrue(Figurines.inSleeve(p) == 1, "folded: " + Figurines.inSleeve(p));
            strikes(mob, p, 5);
            h.assertTrue(lost(p) > 0 && Figurines.inSleeve(p) == 1, "a small blow is none of its business");
            p.setHealth(p.getMaxHealth());
            Vec3 was = p.position();
            strikes(mob, p, 60);
            h.assertTrue(lost(p) == 0 && Figurines.inSleeve(p) == 0, "it takes the big one");
            h.assertTrue(p.position().distanceTo(was) > 3, "and you stand somewhere else: " + p.position().distanceTo(was));
            h.succeed();
        });
    }

    private static void figurineStands(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Figurines.setSleeve(p, 1);
        look(p, 0, 45);
        h.assertTrue(cast(p, "paper_figurine") == AbilityWheel.Result.FREE, "putting one down is free");
        h.runAfterDelay(30, () -> {
            List<Lies.Lie> all = Lies.of(p);
            h.assertTrue(all.size() == 1 && all.getFirst().body != null && Figurines.inSleeve(p) == 0, "one gets up: " + all.size());
            h.assertTrue(all.getFirst().kind.equals("figurine"), "a Lie made of paper");
            h.succeed();
        });
    }

    private static void paintedFire(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Mob mob = mob(h, 1.5, 7.5);
        Painting.paints(p, p.level(), FoolingFx.Picture.FIRE, mob.position(), null, "lie");
        h.runAfterDelay(FoolingFx.PAINTED + 3, () -> {
            h.assertTrue(Lies.of(p).size() == 1, "it is there");
            float before = lost(mob);
            h.assertTrue(before == 0, "a painted fire is not hot");
            Lies.of(p).getFirst().believe(mob);
            h.assertTrue(FiveEyes.of(mob, p) == 1, "it believes");
            h.runAfterDelay(50, () -> {
                h.assertTrue(lost(mob) >= 5.8, "and burns: " + lost(mob));
                h.succeed();
            });
        });
    }

    private static void hidden(GameTestHelper h) {
        ServerPlayer p = player(h, 7), other = someone(h, 4.5, 1.5);
        ItemEntity item = new ItemEntity(p.level(), at(h, 1.5, 4.5).x, at(h, 1.5, 4.5).y, at(h, 1.5, 4.5).z, new ItemStack(Items.DIAMOND));
        item.setDeltaMovement(Vec3.ZERO);
        p.level().addFreshEntity(item);
        h.runAfterDelay(10, () -> {
            look(p, 0, 28);
            h.assertTrue(FoolPathway.aimedThing(p, 8) == item, "you look at it");
            done(h, p, "hide_a_thing");
            h.runAfterDelay(FoolingFx.HIDDEN + 2, () -> {
                h.assertTrue(HideAThing.many(p) == 1, "one thing is hidden");
                h.assertTrue(HideAThing.hidesFrom(other, item) && !HideAThing.hidesFrom(p, item), "nobody else picks it up");
                HideAThing.forget(p);
                h.assertTrue(HideAThing.many(p) == 0, "and it is back");
                item.discard();
                h.succeed();
            });
        });
    }

    private static void reveal(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Mob mob = mob(h, 1.5, 7.5);
        FiveEyes.shut(p, mob, 4);
        done(h, p, "reveal");
        h.runAfterDelay(FoolingFx.BOW + FoolingFx.SEES + 3, () -> {
            near(h, lost(mob), FoolGrowth.REVEAL.at(7) + 4 * FoolGrowth.REVEAL_EYE.at(7), "the more eyes, the harder");
            h.assertTrue(FiveEyes.of(mob) == 0, "and all are open again");
            h.succeed();
        });
    }

    private static void thought(GameTestHelper h) {
        ServerPlayer p = player(h, 4), other = someone(h, 4.5, 6.5);
        Mob mob = mob(h, 1.5, 7.5);
        mob.setTarget(p);
        h.assertTrue(cast(p, "false_thought") == AbilityWheel.Result.REFUSED, "not with open eyes");
        FiveEyes.shut(p, mob, 1);
        h.assertTrue(FalseThought.thinks(p, mob, FoolingFx.Thought.ALREADY_DEAD), "it thinks so");
        FiveEyes.shut(p, other, 1);
        h.assertTrue(FalseThought.thinks(p, other, FoolingFx.Thought.EMPTY_HANDS), "a player too");
        h.runAfterDelay(20, () -> {
            h.assertTrue(mob.getTarget() != p, "it lets go of you and looks for somebody else: " + mob.getTarget());
            h.assertTrue(FalseThought.handsAreEmpty(other), "and they can use nothing");
            h.succeed();
        });
    }

    private static void blind(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, 1.5, 7.5), golem = mob(h, EntityTypes.IRON_GOLEM, 4.5, 8.5, 100);
        golem.setTarget(p);
        done(h, p, "blind_stupidity");
        h.runAfterDelay(FoolingFx.BLIND + 5, () -> {
            h.assertTrue(FiveEyes.stares(mob), "all five are shut");
            h.assertTrue(cast(p, "fool_time") == AbilityWheel.Result.DONE && FoolTheWorld.waits(p, "time") != null, "and time waits a while before you can do it again");
            h.succeed();
        });
    }

    private static void history(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Vec3 was = p.position();
        h.runAfterDelay(60, () -> {
            p.setPos(at(h, 6.5, 9.5));
            p.setHealth(10);
            done(h, p, "fool_history");
            h.runAfterDelay(30, () -> {
                h.assertTrue(p.getHealth() > 50 && p.position().distanceTo(was) < 2, "it happened to the other one: " + p.getHealth() + ", " + p.position().distanceTo(was));
                h.succeed();
            });
        });
    }

    // ---------- key 3 ----------

    private static void bullet(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Mob mob = mob(h, 1.5, 12.5);
        done(h, p, "air_bullet");
        h.runAfterDelay(14, () -> {
            near(h, lost(mob), FoolGrowth.BULLET.at(7), "one shot");
            h.succeed();
        });
    }

    private static void transfer(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        Mob mob = mob(h, 1.5, 3.5);
        h.assertTrue(cast(p, "damage_transfer") == AbilityWheel.Result.REFUSED, "there is no wound");
        strikes(mob, p, 20);
        float hurt = lost(p);
        done(h, p, "damage_transfer");
        h.runAfterDelay(20, () -> {
            h.assertTrue(lost(p) < hurt * .6 && lost(p) > hurt * .3, "half of it comes back: " + lost(p) + " of " + hurt);
            h.succeed();
        });
    }

    private static void flamingJump(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        h.setBlock(new BlockPos(0, 1, 1), Blocks.CAMPFIRE);
        h.setBlock(new BlockPos(1, 1, 12), Blocks.CAMPFIRE);
        h.runAfterDelay(3, () -> {
            look(p, 0, 7);
            done(h, p, "flaming_jump");
            h.runAfterDelay(20, () -> {
                h.assertTrue(p.position().distanceTo(at(h, 1.5, 12.5)) < 4, "you step out of the other fire: " + p.position().distanceTo(at(h, 1.5, 12.5)));
                h.assertTrue(lost(p) == 0, "and nothing burnt you");
                h.succeed();
            });
        });
    }

    private static void flames(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        h.setBlock(new BlockPos(3, 1, 3), Blocks.CAMPFIRE);
        Mob mob = mob(h, 1.5, 5.5);
        Kept.choose(p, "control_flames", "whip");
        done(h, p, "control_flames");
        h.runAfterDelay(20, () -> {
            h.assertTrue(lost(mob) >= 3.9 && mob.isOnFire(), "a whip of fire: " + lost(mob));
            Kept.choose(p, "control_flames", "out");
            done(h, p, "control_flames");
            h.runAfterDelay(20, () -> {
                h.assertTrue(!h.getBlockState(new BlockPos(3, 1, 3)).getValue(BlockStateProperties.LIT), "and all are out");
                h.succeed();
            });
        });
    }

    private static void takes(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        BlockPos chest = new BlockPos(1, 2, 4);
        h.setBlock(chest, Blocks.CHEST);
        ((Container) p.level().getBlockEntity(h.absolutePos(chest))).setItem(3, new ItemStack(Items.DIAMOND, 5));
        h.assertTrue(cast(p, "sleight_of_hand") == AbilityWheel.Result.REFUSED, "it is closed");
        SleightOfHand.opened(p, h.absolutePos(chest));
        done(h, p, "sleight_of_hand");
        h.assertTrue(p.getInventory().countItem(Items.DIAMOND) == 5, "in your pocket");
        h.succeed();
    }

    private static void changesHands(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Mob mob = mob(h, 1.5, 6.5);
        mob.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        Kept.choose(p, "sleight_of_hand", "swap");
        done(h, p, "sleight_of_hand");
        h.runAfterDelay(20, () -> {
            h.assertTrue(p.getMainHandItem().is(Items.DIAMOND_SWORD) && mob.getMainHandItem().is(Items.STICK), "changed");
            h.runAfterDelay(230, () -> {
                h.assertTrue(p.getMainHandItem().is(Items.STICK) && mob.getMainHandItem().is(Items.DIAMOND_SWORD), "and back again after ten seconds");
                h.succeed();
            });
        });
    }

    private static void sleeve(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        h.assertTrue(new ItemStack(Items.LADDER).is(SleightOfHand.ORDINARY) && !new ItemStack(Items.DIAMOND).is(SleightOfHand.ORDINARY), "ordinary things");
        SleightOfHand.pulls(p, p.level(), new ItemStack(Items.LADDER));
        h.runAfterDelay(30, () -> {
            h.assertTrue(p.getInventory().countItem(Items.LADDER) == 1, "a ladder");
            ItemStack ladder = p.getInventory().getItem(p.getInventory().findSlotMatchingItem(new ItemStack(Items.LADDER)) < 0 ? p.getInventory().getSelectedSlot() : p.getInventory().findSlotMatchingItem(new ItemStack(Items.LADDER)));
            h.assertTrue(ladder.isEmpty() || SleightOfHand.isLent(ladder), "only for a while");
            h.succeed();
        });
    }

    private static void edges(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD), stick = new ItemStack(Items.STICK);
        sword.enchant(p.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), 5);
        p.setItemInHand(InteractionHand.MAIN_HAND, stick);
        p.setItemInHand(InteractionHand.OFF_HAND, sword);
        Kept.choose(p, "sleight_of_hand", "edge");
        done(h, p, "sleight_of_hand");
        h.assertTrue(p.getMainHandItem().isEnchanted() && !p.getOffhandItem().isEnchanted(), "the stick is sharp");
        SleightOfHand.forget(p.getUUID());
        h.assertTrue(!p.getMainHandItem().isEnchanted() && p.getOffhandItem().isEnchanted(), "and the sword has it back");
        h.succeed();
    }

    private static void twoPlaces(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        p.setPos(at(h, 8.5, 15.5));
        TwoPlaces.remembers(p);
        p.setPos(at(h, 1.5, 1.5));
        look(p, 0, 35);
        done(h, p, "two_places");
        h.runAfterDelay(GraftFx.SEAM_OPEN + 5, () -> {
            h.assertTrue(Passages.of(p, "fool_two_places").size() == 2, "both ends are open: " + Passages.of(p, "fool_two_places").size());
            Passages.closeAll(p, "fool_two_places");
            h.succeed();
        });
    }

    private static void noWayOut(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        done(h, p, "no_way_out");
        h.assertTrue(Enclosure.isOpen(p, "fool_no_way_out"), "tied");
        Enclosure.close(p, "fool_no_way_out");
        h.succeed();
    }

    private static void skip(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        BlockPos at = new BlockPos(1, 2, 4);
        h.setBlock(at, Blocks.FURNACE);
        Container furnace = (Container) p.level().getBlockEntity(h.absolutePos(at));
        furnace.setItem(0, new ItemStack(Items.RAW_IRON, 8));
        furnace.setItem(1, new ItemStack(Items.COAL, 2));
        done(h, p, "skip_the_middle");
        h.runAfterDelay(GraftFx.SKIPPED + 2, () -> {
            h.assertTrue(furnace.getItem(2).is(Items.IRON_INGOT) && furnace.getItem(2).getCount() == 8, "it is done: " + furnace.getItem(2));
            h.succeed();
        });
    }

    private static void skipAnimal(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob cow = mob(h, EntityTypes.COW, 1.5, 4.5, 10);
        ((AgeableMob) cow).setAge(-20000);
        look(p, 0, 15);
        done(h, p, "skip_the_middle");
        h.runAfterDelay(GraftFx.SKIPPED + 2, () -> {
            h.assertTrue(!cow.isBaby(), "it has grown up");
            h.succeed();
        });
    }

    private static void anotherTarget(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 1000);
        done(h, p, "another_target");
        h.assertTrue(AnotherTarget.picks(p), "now at what?");
        strikes(mob, p, 20);
        h.assertTrue(lost(p) == 0 && lost(mob) >= 19, "it hits itself: " + lost(p) + ", " + lost(mob));
        h.succeed();
    }

    private static void lends(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 1000);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse("white_wool"))));
        done(h, p, "lend_a_concept");
        h.runAfterDelay(GraftFx.IDEA_THERE + 2, () -> {
            h.assertTrue(LendAConcept.is(mob, GraftFx.Idea.SOFT), "it is soft");
            strikes(mob, p, 12);
            h.assertTrue(lost(p) > 0 && lost(p) < 5, "a third of the damage: " + lost(p));
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS));
            done(h, p, "lend_a_concept");
            h.runAfterDelay(GraftFx.IDEA_THERE + 2, () -> {
                float before = mob.getHealth();
                strikes(p, mob, 10);
                h.assertTrue(before - mob.getHealth() >= 19, "glass breaks: " + (before - mob.getHealth()));
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT));
                h.assertTrue(cast(p, "lend_a_concept") == AbilityWheel.Result.REFUSED, "dirt has no idea");
                h.succeed();
            });
        });
    }

    private static void lendsPermission(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, 1.5, 7.5);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
        h.assertTrue(cast(p, "lend_a_concept") == AbilityWheel.Result.REFUSED, "it holds no Permission");
        Permissions.takeAway(mob, 40);
        h.assertTrue(Permissions.isTakenAway(mob), "taken");
        h.runAfterDelay(45, () -> {
            h.assertTrue(!Permissions.isTakenAway(mob), "and back");
            h.succeed();
        });
    }

    private static void noDistance(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 12.5, 1000);
        for (int x = 0; x <= 3; x++) for (int y = 1; y <= 3; y++) h.setBlock(new BlockPos(x, y, 6), Blocks.STONE);
        done(h, p, "no_distance");
        h.runAfterDelay(8, () -> {
            h.assertTrue(lost(mob) >= 85 && lost(mob) < 90, "the blow has already arrived: " + lost(mob));
            h.succeed();
        });
    }

    private static void star(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 1000);
        done(h, p, "the_star");
        h.runAfterDelay(StarFx.STAR + StarFx.BURNS + StarFx.GOES_OUT + 5, () -> {
            h.assertTrue(lost(mob) >= 290 && lost(mob) < 400, "it burns and goes out: " + lost(mob));
            h.assertTrue(!TheStar.is(p) && p.isAlive(), "and you are yourself again");
            h.succeed();
        });
    }

    private static void starBreaks(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Figurines.setSleeve(p, 0);
        Mob mob = mob(h, EntityTypes.VINDICATOR, 1.5, 7.5, 1000);
        done(h, p, "the_star");
        h.runAfterDelay(StarFx.STAR + 5, () -> {
            FiveEyes.forget(mob);
            float full = p.getMaxHealth();
            strikes(mob, p, full * .5f);
            h.runAfterDelay(5, () -> {
                h.assertTrue(!TheStar.is(p) && p.getHealth() < full * .45, "it goes out in your hands: " + p.getHealth());
                h.succeed();
            });
        });
    }

    // ---------- passives, prices, creatures, guide ----------

    private static void acrobat(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        h.runAfterDelay(25, () -> {
            near(h, p.getMaxHealth(), 104, "two more hearts");
            p.causeFallDamage(8, 1, p.damageSources().fall());
            h.assertTrue(lost(p) == 0, "8 blocks without a scratch: " + lost(p));
            p.causeFallDamage(20, 1, p.damageSources().fall());
            h.assertTrue(lost(p) > 5 && lost(p) < 13, "and only the rest hurts: " + lost(p));
            h.assertTrue(FoolPassives.pipe(7) == 5 && FoolPassives.pipe(6) == 20 && FoolPassives.pipe(8) == 0, "the air pipe");
            h.succeed();
        });
    }

    private static void danger(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        h.assertTrue(!FoolPassives.warned(p, 20), "all is quiet");
        Mob mob = mob(h, 1.5, 11.5);
        Arrow arrow = new Arrow(EntityTypes.ARROW, p.level());
        arrow.setPos(at(h, 1.5, 11.5).add(0, 1.4, 0));
        arrow.setOwner(mob);
        arrow.shoot(0, .05, -1, 1.6f, 0);
        p.level().addFreshEntity(arrow);
        boolean[] warned = {false};
        h.onEachTick(() -> {
            warned[0] |= FoolPassives.warned(p, 5);
            if (lost(p) > 0 || arrow.isRemoved()) {
                h.assertTrue(warned[0], "you felt it before");
                h.succeed();
            }
        });
        h.runAfterDelay(60, () -> h.fail("the arrow never came"));
    }

    private static void softBones(GameTestHelper h) {
        ServerPlayer p = player(h, 7), other = someone(h, 4.5, 1.5);
        Root.apply(p, 100, RootRestriction.MOVE);
        Root.apply(other, 100, RootRestriction.MOVE);
        h.assertTrue(Root.ticksLeft(p, RootRestriction.MOVE) <= 51 && Root.ticksLeft(other, RootRestriction.MOVE) > 90, "half as long: " + Root.ticksLeft(p, RootRestriction.MOVE));
        h.assertTrue(Information.blocked(other, p) && !Information.blocked(p, other), "and a face that says nothing");
        h.succeed();
    }

    private static void price(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        for (int sequence = 9; sequence >= 0; sequence--) {
            SoulCore.setSequence(p, sequence);
            float bar = Spells.maxSpiritualityOf(p);
            for (AbilityWheel wheel : FoolPathway.keys()) for (AbilityWheel.Entry entry : wheel.entries()) if (sequence <= entry.sequence()) {
                double cost = entry.costFor(p, 1);
                h.assertTrue(cost > 0 && cost <= bar, entry.key() + " at " + sequence + " costs " + cost + " of " + bar);
            }
        }
        h.succeed();
    }

    private static void mobPaper(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        SoulCore.setPathway(p, "none");
        Mob mob = mob(h, 1.5, 5.5);
        mob.addTag(FoolMobs.PAPER);
        strikes(p, mob, 30);
        h.assertTrue(lost(mob) == 0, "it was paper: " + lost(mob));
        strikes(p, mob, 30);
        h.assertTrue(lost(mob) > 25, "and the next blow is not");
        h.succeed();
    }

    private static void mobs(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        SoulCore.setPathway(p, "none");
        int n = 0;
        for (var one : MobAbilities.all()) if (one.pathway().equals(FoolPathway.PATHWAY)) n++;
        h.assertTrue(n >= 12, "what their creatures can do: " + n);
        Mob mob = mob(h, 1.5, 7.5);
        Deck.puts(mob, CardsFx.Card.THE_STAR);
        mob.lookAt(EntityAnchorArgument.Anchor.EYES, p.getEyePosition());
        Deck.throwsOne(mob, p.level(), CardsFx.Card.THE_STAR, 1);
        Smile.smiles(mob, p.level());
        h.runAfterDelay(20, () -> {
            h.assertTrue(lost(p) > 0, "its card hits you");
            strikes(p, mob, 20);
            h.assertTrue(lost(mob) == 0, "and it laughs");
            h.runAfterDelay(90, () -> {
                h.assertTrue(lost(mob) > 10, "until the bill comes: " + lost(mob));
                Deck.forget(mob.getUUID());
                h.succeed();
            });
        });
    }

    private static void guide(GameTestHelper h) {
        var guide = FoolGuide.guide();
        h.assertTrue(guide.cards().size() > 100, "cards: " + guide.cards().size());
        for (var card : guide.cards()) {
            h.assertTrue(card.summary() != null && !card.summary().isBlank(), card.name() + " says something");
            h.assertTrue(FoolKeysGameTests.class.getResource("/assets/circle_of_inevitability/textures/gui/" + card.icon() + ".png") != null, "a picture for " + card.name() + ": " + card.icon());
        }
        h.succeed();
    }
}
