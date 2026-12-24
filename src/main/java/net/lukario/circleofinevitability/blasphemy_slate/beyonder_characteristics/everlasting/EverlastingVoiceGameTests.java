package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.combat.Performance;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.combat.Voice;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.KeySeal;
import net.lukario.circleofinevitability.status.Parasite;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingInitiationGameTests.loses;

/**
 * Key 7: The True Name, Listen to Him, Voice of the Heart, Think of Me and Take a Body, and a mob that says the name.
 * Run: ./gradlew runGameTestServer -PonlyTests=everlasting_*
 */
public final class EverlastingVoiceGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("everlasting_true_name", () -> EverlastingVoiceGameTests::trueName);
        FUNCTIONS.register("everlasting_listen_to_him", () -> EverlastingVoiceGameTests::listenToHim);
        FUNCTIONS.register("everlasting_voice_of_the_heart", () -> EverlastingVoiceGameTests::voiceOfTheHeart);
        FUNCTIONS.register("everlasting_think_of_me", () -> EverlastingVoiceGameTests::thinkOfMe);
        FUNCTIONS.register("everlasting_take_a_creature", () -> EverlastingVoiceGameTests::takeACreature);
        FUNCTIONS.register("everlasting_take_a_player", () -> EverlastingVoiceGameTests::takeAPlayer);
        FUNCTIONS.register("everlasting_take_a_block", () -> EverlastingVoiceGameTests::takeABlock);
        FUNCTIONS.register("everlasting_mob_true_name", () -> EverlastingVoiceGameTests::mobTrueName);
    }

    private EverlastingVoiceGameTests() {}

    private static ServerPlayer player(GameTestHelper h, int sequence) {
        ServerPlayer p = EverlastingOratoryGameTests.player(h, sequence);
        p.getAbilities().instabuild = false;
        h.addCleanup(ok -> EverlastingBodies.leave(p));
        return p;
    }

    private static Mob vindicator(GameTestHelper h, double x, double z, float health) {
        return EverlastingOratoryGameTests.mob(h, EntityTypes.VINDICATOR, x, z, health);
    }

    private static AbilityWheel.Result cast(ServerPlayer p, AbilityWheel wheel, String key) {
        return wheel.cast(p, wheel.entry(key));
    }

    /** Who ends by it and who only bends, the echo beside it, and a silence that stops it. */
    private static void trueName(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.MESSENGER), other = player(h, Everlasting.PHILOSOPHER);
        ServerLevel sl = h.getLevel();
        Mob one = vindicator(h, 0.5, 2.5, 100), near = vindicator(h, 2.5, 2.5, 100);
        h.assertTrue(EverlastingVoice.share(p) == 0 && EverlastingVoice.share(other) == EverlastingVoice.NAME_MOST && EverlastingVoice.share(one) == EverlastingVoice.NAME_ENDS, "It knows His name, a player bends, a creature ends");
        BeyonderMobs.make(near, "Visionary", Everlasting.PHILOSOPHER);
        h.assertTrue(EverlastingVoice.share(near) == EverlastingVoice.NAME_MOST, "Sequence 4 bends");
        BeyonderMobs.make(near, "Visionary", Everlasting.ATTENDANT);
        h.assertTrue(EverlastingVoice.share(near) == EverlastingVoice.NAME_ANGEL, "An Angel shudders");
        BeyonderMobs.clear(near);
        TestKit.health(near, 300, 300);
        h.assertTrue(EverlastingVoice.share(near) == EverlastingVoice.NAME_BOSS, "So does what is as great as that");

        Silence.apply(p, 1);
        h.assertFalse(EverlastingVoice.gathers(p, sl, one, 10, 0), "Not while silenced");
        Silence.lift(p);
        h.assertTrue(EverlastingVoice.gathers(p, sl, one, 10, 0) && Performance.isPlaying(p, EverlastingVoice.NAMING), "It opens its mouth");
        h.runAfterDelay(5, () -> h.assertTrue(one.isAlive(), "Not yet"));
        h.runAfterDelay(16, () -> {
            h.assertFalse(one.isAlive(), "That was it");
            h.assertTrue(TestKit.near(near.getHealth(), 300 - 100 * EverlastingVoice.ECHO, 1), "The echo: " + near.getHealth());
            float lost = EverlastingVoice.name(p, sl, near);
            h.assertTrue(TestKit.near(lost, 300 * EverlastingVoice.NAME_BOSS, 1), "A tenth: " + lost);
            h.succeed();
        });
    }

    /** Nothing costs spirituality, everything costs Ravings, and the burst ends it. */
    private static void listenToHim(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.MESSENGER);
        Mob one = vindicator(h, 1.5, 2.5, 100);
        float full = SoulCore.getSpirituality(p);
        h.assertTrue(cast(p, Everlasting.THE_VOICE, "listen_to_him") == AbilityWheel.Result.FREE && EverlastingVoice.isListening(p), "They listen");
        h.assertTrue(TestKit.near(SoulCore.getSpirituality(p), full - EverlastingVoice.LISTEN_COST, 1), "That still costs: " + (full - SoulCore.getSpirituality(p)));
        h.assertTrue(EverlastingRavings.of(p) == 0 && EverlastingVoice.listening(p) == EverlastingVoice.LISTENING, "But no Ravings yet: " + EverlastingRavings.of(p));
        float before = SoulCore.getSpirituality(p);
        h.assertTrue(cast(p, Everlasting.COMMENTARY, "read_the_heart") == AbilityWheel.Result.DONE, "A small one");
        h.assertTrue(SoulCore.getSpirituality(p) == before && EverlastingRavings.of(p) == EverlastingVoice.RAVINGS_LEAST, "Two Ravings and nothing else: " + EverlastingRavings.of(p));
        h.assertTrue(EverlastingVoice.ravingsFor(EverlastingVoice.NAME_COST) == 14 && EverlastingVoice.ravingsFor(400) == 2, "One for every 1500");
        EverlastingRavings.add(p, EverlastingRavings.MOST);
        h.runAfterDelay(3, () -> {
            h.assertTrue(one.isAlive() && EverlastingRavings.of(p) == EverlastingRavings.AFTER_BURST, "He has spoken: " + EverlastingRavings.of(p));
            h.assertFalse(EverlastingVoice.isListening(p), "And has nothing more to say");
            h.succeed();
        });
    }

    /** In an environment of its own: it is heard 128 blocks away, and so by every other test. Every enemy that thinks, walls or not; a cow only once their voice sits in it; a sleeper is spared. */
    private static void voiceOfTheHeart(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.VOICE);
        ServerLevel sl = h.getLevel();
        Mob one = vindicator(h, 0.5, 2.5, 100), asleep = vindicator(h, 1.5, 2.5, 100), cow = EverlastingOratoryGameTests.mob(h, EntityTypes.COW, 2.5, 2.5, 100);
        Slumber.put(asleep, 200, Slumber.Kind.DEEP);
        List<LivingEntity> hearing = EverlastingVoice.heartbeat(p, sl);
        h.assertTrue(hearing.contains(one) && !hearing.contains(asleep) && !hearing.contains(cow), "One of the three thinks, and is an enemy");
        h.assertTrue(TestKit.near(one.getHealth(), 98, 0.1) && Resonance.of(p, one) >= EverlastingVoice.HEART_RESONANCE - 0.1, "It wears it down: " + one.getHealth());
        h.assertTrue(asleep.getHealth() == 100 && Slumber.isAsleep(asleep), "The sleeper sleeps");
        Resonance.set(p, cow, 30);
        h.assertTrue(EverlastingVoice.inWhoseHeart(p, sl).contains(cow), "Now the cow has listened to them");
        h.assertTrue(cast(p, Everlasting.THE_VOICE, "voice_of_the_heart") == AbilityWheel.Result.DONE && EverlastingVoice.isInEveryHeart(p), "Begun");
        h.assertTrue(cast(p, Everlasting.THE_VOICE, "voice_of_the_heart") == AbilityWheel.Result.REFUSED, "Once is enough");
        h.runAfterDelay(EverlastingVoice.HEART_BEAT * 2 + 5, () -> {
            h.assertTrue(one.getHealth() < 95 && cow.getHealth() < 97, "It goes on by itself: " + one.getHealth() + ", " + cow.getHealth());
            h.succeed();
        });
    }

    /** Whoever thinks of them is a door, or a mouth. */
    private static void thinkOfMe(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.VOICE);
        ServerLevel sl = h.getLevel();
        Mob one = vindicator(h, 1.5, 2.5, 100);
        h.assertTrue(EverlastingVoice.thinkOfMe(p, sl) == AbilityWheel.Result.REFUSED, "Nobody thinks of them");
        Resonance.set(p, one, 60);
        Resonance.Heard heard = Resonance.heard(p).getFirst();
        h.assertTrue(EverlastingVoice.where(p, heard).startsWith("Moved (60)"), EverlastingVoice.where(p, heard));
        float before = SoulCore.getSpirituality(p);
        p.setPos(p.getX(), p.getY() + 30, p.getZ());
        EverlastingVoice.thinkOf(p, heard);
        h.assertTrue(EverlastingVoice.stepOut(p, sl) && p.distanceTo(one) < 8, "Out of its heart: " + p.distanceTo(one));
        h.assertTrue(TestKit.near(before - SoulCore.getSpirituality(p), EverlastingVoice.THINK_COST, 1), "Paid: " + (before - SoulCore.getSpirituality(p)));
        h.assertFalse(EverlastingVoice.stepOut(p, sl), "Once for each pick");
        EverlastingVoice.thinkOf(p, heard);
        h.assertTrue(EverlastingVoice.speakFrom(p, sl) && Voice.isMouthpiece(one, p), "Or it speaks for them");
        h.succeed();
    }

    /** It hits twice as hard while they live in it, counts as theirs, and belongs to them when they leave. */
    private static void takeACreature(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.ATTENDANT);
        ServerLevel sl = h.getLevel();
        Mob host = vindicator(h, 1.5, 1.5, 100), other = vindicator(h, 1.5, 2.5, 100);
        Mob great = EverlastingOratoryGameTests.mob(h, EntityTypes.COW, 0.5, 2.5, 100);
        TestKit.health(great, 400, 400);
        h.assertTrue(!EverlastingBodies.whyNot(p, great).isEmpty() && EverlastingBodies.whyNot(p, host).isEmpty(), "Not into a boss");
        h.assertTrue(EverlastingBodies.enter(p, host, EverlastingBodies.JOURNEY), "In");
        h.assertTrue(Parasite.isInside(p) && EverlastingBodies.isInside(p) && EverlastingBodies.isBodyOf(host, p) && !EverlastingBodies.isInBlock(p), "They live in it");
        h.assertFalse(Parasite.blocksKey(p, 2) || Parasite.blocksKey(p, 3) || Parasite.blocksKey(p, 7) || !Parasite.blocksKey(p, 5), "Commentary and Oratory work from inside");
        h.assertFalse(Spells.isEnemy(p, host), "What they say is not meant for it");
        float lost = loses(other, () -> other.hurt(sl.damageSources().mobAttack(host), 5));
        h.assertTrue(TestKit.near(lost, 5 * EverlastingBodies.HITS, 0.2), "Twice as hard: " + lost);
        EverlastingBodies.leave(p);
        h.assertFalse(Parasite.isInside(p) || EverlastingBodies.isInside(p) || p.isSpectator(), "Out");
        h.assertTrue(Resonance.atLeast(p, host, Resonance.Stage.ENTHRALLED), "And it will not forget");
        h.succeed();
    }

    /** Another player is held, and their hand goes against their own wolf. */
    private static void takeAPlayer(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.ATTENDANT), held = player(h, Everlasting.SECRET_TRANSMITTER);
        ServerLevel sl = h.getLevel();
        Wolf wolf = EverlastingOratoryGameTests.wolf(h, held, 1.5, 2.5);
        h.assertTrue(EverlastingBodies.enter(p, held, EverlastingBodies.JOURNEY) && Root.has(held, RootRestriction.MOVE), "Held");
        float lost = loses(wolf, () -> h.assertTrue(EverlastingBodies.strikesFriend(p, held, sl) == wolf, "Its own wolf"));
        h.assertTrue(lost > 0, "It hurts: " + lost);
        EverlastingBodies.leave(p);
        SoulCore.setSequence(held, Everlasting.VOICE);
        h.assertFalse(EverlastingBodies.whyNot(p, held).isEmpty(), "Not into somebody stronger");
        h.succeed();
    }

    /** Unseen and harmless in a stone, out of it when sneak is held. */
    private static void takeABlock(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.ATTENDANT);
        TestKit.setBlock(h, new BlockPos(1, 1, 2), Blocks.STONE.defaultBlockState());
        Vec3 stone = Vec3.atCenterOf(h.absolutePos(new BlockPos(1, 1, 2)));
        Spells.faceNow(p, stone);
        h.assertTrue(cast(p, Everlasting.THE_VOICE, "take_a_body") == AbilityWheel.Result.DONE && EverlastingBodies.isInBlock(p), "In the stone");
        h.assertTrue(p.getEyePosition().distanceTo(stone) < 0.1 && Concealment.isHidden(p) && Root.has(p, RootRestriction.ATTACK), "Unseen, and harmless");
        h.assertTrue(KeySeal.isSealed(p, 5) && !KeySeal.isSealed(p, 2) && p.getAbilities().getFlyingSpeed() == 0, "Held fast, with a voice");
        h.assertTrue(EverlastingVoice.theTrueName(p, h.getLevel()) == AbilityWheel.Result.REFUSED, "Not that name");
        h.runAfterDelay(8, () -> {
            h.assertTrue(EverlastingBodies.isInBlock(p), "Still there");
            p.setShiftKeyDown(true);
        });
        h.runAfterDelay(8 + EverlastingBodies.SNEAK_OUT + 4, () -> {
            h.assertFalse(EverlastingBodies.isInside(p) || Concealment.isHidden(p) || Root.has(p, RootRestriction.ATTACK) || KeySeal.isSealed(p, 5), "Out again");
            h.assertTrue(p.getAbilities().getFlyingSpeed() > 0.04f && p.position().distanceTo(stone) < 6, "On their own feet");
            p.setShiftKeyDown(false);
            h.succeed();
        });
    }

    /** Three seconds of warning; a good blow, and the name is lost. */
    private static void mobTrueName(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        Mob target = EverlastingOratoryGameTests.mob(h, EntityTypes.COW, 2.5, 2.5, 100);
        Mob mob = EverlastingOratoryGameTests.beyonder(h, Everlasting.MESSENGER, target);
        MobAbility name = MobAbilities.of(Everlasting.PATHWAY).stream().filter(one -> one.entry().equals("the_true_name")).findFirst().orElseThrow();
        h.assertTrue(name.when().test(mob, target, sl) && name.cast().run(mob, target, sl), "It takes breath");
        mob.setHealth(mob.getMaxHealth());
        Spells.strike(target, mob, mob.getMaxHealth());                // half of it gets through
        h.assertFalse(Performance.isPlaying(mob, EverlastingVoice.NAMING), "It has lost the name");
        mob.setHealth(mob.getMaxHealth());
        h.assertTrue(name.cast().run(mob, target, sl), "Again");
        h.runAfterDelay(EverlastingHigherMobs.NAMES - 10, () -> h.assertTrue(target.isAlive(), "Three seconds"));
        h.runAfterDelay(EverlastingHigherMobs.NAMES + 5, () -> {
            h.assertFalse(target.isAlive(), "And then it is said");
            h.succeed();
        });
    }
}
