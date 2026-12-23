package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import io.netty.buffer.Unpooled;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.CastContext;
import net.lukario.circleofinevitability.combat.Song;
import net.lukario.circleofinevitability.combat.SpokenWords;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.combat.Voice;
import net.lukario.circleofinevitability.network.CSpokenWordsPacket;
import net.lukario.circleofinevitability.status.Cleansing;
import net.lukario.circleofinevitability.status.Deafened;
import net.lukario.circleofinevitability.status.Implanted;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** The helpers of the voice (Voice, SpokenWords, Song, Resonance, Implanted) and the Ravings. Run: ./gradlew runGameTestServer -PonlyTests=everlasting_* */
public final class EverlastingHelperGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("everlasting_voice_walls", () -> EverlastingHelperGameTests::walls);
        FUNCTIONS.register("everlasting_voice_mouthpiece", () -> EverlastingHelperGameTests::mouthpiece);
        FUNCTIONS.register("everlasting_spoken_words", () -> EverlastingHelperGameTests::spokenWords);
        FUNCTIONS.register("everlasting_song_rounds", () -> EverlastingHelperGameTests::songRounds);
        FUNCTIONS.register("everlasting_song_breaks", () -> EverlastingHelperGameTests::songBreaks);
        FUNCTIONS.register("everlasting_resonance", () -> EverlastingHelperGameTests::resonance);
        FUNCTIONS.register("everlasting_implanted", () -> EverlastingHelperGameTests::implanted);
        FUNCTIONS.register("everlasting_ravings", () -> EverlastingHelperGameTests::ravings);
        FUNCTIONS.register("everlasting_ravings_higher", () -> EverlastingHelperGameTests::ravingsHigher);
    }

    private EverlastingHelperGameTests() {}

    // =========================
    // Who is in them
    // =========================

    /** Sequence 9 to 0 of this Pathway, or 10: no Pathway at all. */
    private static ServerPlayer player(GameTestHelper h, int sequence) {
        ServerPlayer p = TestKit.player(h).namePrefix("voice-").spawn();
        become(p, sequence);
        clean(p);
        h.addCleanup(ok -> {
            clean(p);
            SoulCore.setPathway(p, "none");
        });
        return p;
    }

    private static void become(ServerPlayer p, int sequence) {
        SoulCore.setPathway(p, sequence > Everlasting.INITIATOR ? "none" : Everlasting.PATHWAY);
        SoulCore.setSequence(p, Math.min(sequence, Everlasting.INITIATOR));
    }

    private static void clean(ServerPlayer p) {
        EverlastingRavings.add(p, -EverlastingRavings.MOST);
        Everlasting.clearState(p);
        Resonance.forgetAll(p);
        SoulCore.setCorruption(p, 0);
        p.removeAllEffects();
        p.setHealth(p.getMaxHealth());
    }

    /** A creature with nothing on its mind, nothing in its hands and no armour. */
    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z, float health) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);                                 // now, not on its first tick: then it stays what it is
        BeyonderMobs.clear(mob);
        for (InteractionHand hand : InteractionHand.values()) mob.setItemInHand(hand, ItemStack.EMPTY);
        if (mob.getAttribute(Attributes.ARMOR) != null) mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
        TestKit.health(mob, health, health);
        mob.setNoGravity(true);
        h.addCleanup(ok -> mob.discard());
        return mob;
    }

    private static void wall(GameTestHelper h, int z, int height) {
        for (int y = 1; y <= height; y++) TestKit.setBlock(h, new BlockPos(1, y, z), Blocks.STONE.defaultBlockState());
    }

    // =========================
    // Voice
    // =========================

    private static void walls(GameTestHelper h) {
        TestKit.room(h);
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, 10);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5, 40);
        h.assertTrue(Voice.hears(husk, p, 9) && Voice.enemiesHearing(p, sl, 9).contains(husk), "Nothing between them");
        h.assertFalse(Voice.hears(husk, p, 5), "Out of earshot");
        wall(h, 2, 2);
        h.assertTrue(Voice.hears(husk, p, 9), "A sound goes over a low wall");
        wall(h, 2, 4);
        h.assertFalse(Voice.hears(husk, p, 9), "A high one takes 4 blocks: 9 is 5 now, and it stands 6 away");
        h.assertTrue(Voice.hears(husk, p, 11), "A louder voice still gets through");
        for (int z = 3; z <= 5; z++) wall(h, z, 4);
        h.assertTrue(Voice.hears(husk, p, 19) && !Voice.hears(husk, p, 17), "Three walls are counted, not four: 19 is 7");
        h.assertTrue(Voice.hearsWithin(husk, p, 9), "A thought asks nothing of walls");

        Slumber.put(husk, 100, Slumber.Kind.SLEEP);
        h.assertTrue(Voice.hears(husk, p, 19), "A light sleeper hears");
        Slumber.put(husk, 100, Slumber.Kind.DEEP);
        h.assertTrue(!Voice.hears(husk, p, 19) && Voice.thinksNothing(husk), "A deep one does not");
        Slumber.wake(husk);
        Deafened.apply(husk, 100);
        h.assertFalse(Voice.hears(husk, p, 19), "The deaf hear nothing");
        become(p, Everlasting.VOICE);
        h.assertTrue(Voice.isInner(p) && Voice.hears(husk, p, 9), "The Voice of the Heart needs no ears and no way through");
        become(p, Everlasting.ORATOR);
        h.assertTrue(!Voice.isInner(p) && Voice.reach(p, 9) == 13, "Carrying Voice: 4 blocks more");
        h.succeed();
    }

    private static void mouthpiece(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, 10);
        Mob near = mob(h, EntityTypes.HUSK, 1.5, 2.5, 40), far = mob(h, EntityTypes.HUSK, 0.5, 2.5, 40), third = mob(h, EntityTypes.HUSK, 2.5, 2.5, 40);
        h.assertFalse(Voice.hears(far, p, 1), "Too far for a whisper");
        h.assertFalse(Voice.lend(p, p, 100, 2), "Nobody lends their own mouth to themselves");
        h.assertTrue(Voice.lend(p, near, 100, 2), "It lends its mouth");
        h.assertTrue(Voice.hears(far, p, 1) && Voice.enemiesHearing(p, sl, 1).contains(far), "The whisper comes out of the one beside it");
        h.assertTrue(Voice.nearestMouth(p, far) == near && Voice.mouths(p, sl).equals(List.of(p, near)), "That is the mouth it hears");
        h.assertTrue(Voice.isMouthpiece(near, p) && Voice.speakerThrough(near) == p && Voice.mouthTicksLeft(near) == 100, "Whose words they are");
        Voice.lend(p, third, 100, 2);
        Voice.lend(p, far, 100, 2);
        h.assertTrue(Voice.mouthpieces(p).equals(List.of(third, far)) && !Voice.isMouthpiece(near, p), "Two at a time: the oldest falls silent");
        Voice.lend(p, near, 3, 3);
        third.discard();
        h.runAfterDelay(6, () -> {
            h.assertTrue(Voice.mouthpieces(p).equals(List.of(far)), "One is gone, one's time is up");
            Voice.silence(far);
            h.assertTrue(Voice.mouths(p, sl).equals(List.of(p)), "Only their own is left");
            h.succeed();
        });
    }

    private static void spokenWords(GameTestHelper h) {
        ServerPlayer p = player(h, 10);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5, 40);
        SpokenWords.say(p, "Leaving already?", 0xFFF1C9);
        SpokenWords.say(husk, "n".repeat(500), 0xFFF1C9, 30, 1.6f);
        SpokenWords.whisper(p, husk, "...who are you?", 0xCDBBFF);
        SpokenWords.at(h.getLevel(), p.position(), "Nothing.", 0xFFFFFF, 40, 2f);
        husk.discard();
        SpokenWords.say(husk, "Still here.", 0xFFF1C9);
        var sent = new CSpokenWordsPacket(CSpokenWordsPacket.NOBODY, new Vec3(1, 2, 3), "Kneel.", 0xB4483C, 30, 1.5f);
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        sent.encode(buffer);
        h.assertTrue(sent.equals(new CSpokenWordsPacket(buffer)) && buffer.readableBytes() == 0, "What is sent is what arrives");
        buffer.release();
        h.assertTrue(SpokenWords.timeToRead("No.") == 30 && SpokenWords.timeToRead("n".repeat(200)) == 100, "1.5 to 5 seconds");
        h.succeed();
    }

    // =========================
    // Song
    // =========================

    private static void sing(Song song, int ticks) {
        for (int i = 0; i < ticks; i++) song.tick();
    }

    private static void songRounds(GameTestHelper h) {
        ServerPlayer p = player(h, 10);
        List<String> heard = new ArrayList<>();
        Song dirge = Song.of(p, "helper_test_dirge").bars(2, 3).swell(2, 0.5f).slow(0.2f)
                .onBar((song, bar) -> heard.add("bar " + bar))
                .onClimax(song -> heard.add("climax " + song.strength()))
                .onEnd((song, end) -> heard.add("dirge " + end));
        h.assertTrue(dirge.start() && !dirge.start() && Song.isSinging(p, "helper_test_dirge"), "It begins, once");
        sing(dirge, 6);
        h.assertTrue(heard.equals(List.of("bar 0", "bar 1", "climax 1.0")), "A round: " + heard);
        sing(dirge, 12);
        h.assertTrue(heard.getLast().equals("climax 2.0") && dirge.swell() == 2, "It swells with every round: " + heard);
        sing(dirge, 6);
        h.assertTrue(dirge.swell() == 2, "No further than told");
        h.assertTrue(p.getAttribute(Attributes.MOVEMENT_SPEED).getModifiers().stream().anyMatch(one -> one.amount() == -0.2f), "They walk slower");

        Song anthem = Song.of(p, "helper_test_anthem").bars(2, 3).swell(3, 0.5f).second(true).onEnd((song, end) -> heard.add("anthem " + end));
        h.assertTrue(anthem.start() && anthem.swell() == 2 && anthem.strength() == 2f, "Another melody keeps the swell");
        h.assertTrue(Song.secondOf(p) == dirge && dirge.isSecond() && dirge.strength() == 1f, "The old one goes on beneath it at half strength");
        heard.clear();
        Song third = Song.of(p, "helper_test_third").onEnd((song, end) -> heard.add("third " + end));
        third.start();
        h.assertTrue(heard.equals(List.of("dirge CHANGED", "anthem CHANGED")) && Song.secondOf(p) == null, "Both make way: " + heard);
        third.stop();
        h.assertTrue(heard.getLast().equals("third STOPPED") && Song.of(p) == null, "And silence");
        h.assertTrue(p.getAttribute(Attributes.MOVEMENT_SPEED).getModifiers().stream().noneMatch(one -> one.amount() == -0.2f), "They walk as before");
        h.succeed();
    }

    private static void songBreaks(GameTestHelper h) {
        ServerPlayer p = player(h, 10);
        List<Song.End> ends = new ArrayList<>();
        int[] paid = {0};
        Song song = Song.of(p, "helper_test_paid").bars(40, 5).pay(4, () -> ++paid[0] < 3).onEnd((one, end) -> ends.add(end));
        song.start();
        sing(song, 11);
        h.assertTrue(paid[0] == 2 && ends.isEmpty(), "Paid for as it goes");
        sing(song, 1);
        h.assertTrue(ends.equals(List.of(Song.End.FADED)), "Out of breath: " + ends);

        Song.of(p, "helper_test_low").heavyBlow(0.25f).onEnd((one, end) -> ends.add(end)).start();
        Song.of(p, "helper_test_high").heavyBlow(0.25f).second(true).onEnd((one, end) -> ends.add(end)).start();
        p.invulnerableTime = 0;
        p.hurt(p.damageSources().generic(), p.getMaxHealth() * 0.1f);
        h.assertTrue(Song.of(p) != null, "A scratch does not stop it");
        p.invulnerableTime = 0;
        p.hurt(p.damageSources().generic(), p.getMaxHealth() * 0.3f);
        h.assertTrue(Song.of(p) == null && Song.secondOf(p) == null, "A heavy blow does, both voices of it");
        h.assertTrue(ends.equals(List.of(Song.End.FADED, Song.End.BROKEN, Song.End.BROKEN)), "Told once each: " + ends);

        net.lukario.circleofinevitability.status.Silence.apply(p, 60);
        h.assertFalse(Song.of(p, "helper_test_silent").start(), "Nobody sings while silenced");
        net.lukario.circleofinevitability.status.Silence.lift(p);
        h.succeed();
    }

    // =========================
    // Resonance
    // =========================

    private static void resonance(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, Everlasting.SECRET_TRANSMITTER);
        Mob pig = mob(h, EntityTypes.PIG, 0.5, 2.5, 40), cow = mob(h, EntityTypes.COW, 1.5, 2.5, 40), husk = mob(h, EntityTypes.HUSK, 2.5, 2.5, 40);
        Mob golem = mob(h, EntityTypes.IRON_GOLEM, 1.5, 1.5, 100);
        h.assertTrue(TestKit.near(Resonance.add(p, pig, 20), 20) && TestKit.near(Resonance.add(p, husk, 20), 12), "The dead hear 60% of it");
        h.assertTrue(Resonance.add(p, golem, 50) == 0 && !Resonance.hasMind(p, golem), "There is no mind in a golem");
        BeyonderMobs.make(husk, Everlasting.PATHWAY, 3);
        h.assertTrue(TestKit.near(Resonance.scale(p, husk), 0.8 * 0.8 * 0.6, 0.001) || husk.getMaxHealth() > 150, "Two Sequences above them: " + Resonance.scale(p, husk));
        Resonance.addAll(p, List.of(pig, cow, golem), 10);
        h.assertTrue(TestKit.near(Resonance.of(p, cow), 10.5, 0.001), "Two minds in the crowd: 5% more: " + Resonance.of(p, cow));

        Resonance.set(p, pig, 100);
        h.assertTrue(Resonance.stage(p, pig) == Resonance.Stage.ENTHRALLED && Resonance.listeners(p, sl).getFirst() == pig, "Deepest first");
        h.assertTrue(Resonance.spend(p, pig, 30) == 30 && Resonance.of(p, pig) == 70 && !Resonance.atLeast(p, pig, Resonance.Stage.CONVINCED), "Used up");
        h.assertTrue(Resonance.spend(p, cow, 50) < 11 && Resonance.of(p, cow) == 0, "No more than there is");
        h.assertFalse(Resonance.atLeast(p, cow, Resonance.Stage.SILENT), "Silent is no stage to reach");

        float before = cow.getHealth();
        cow.hurt(sl.damageSources().mobAttack(pig), 10);
        float whole = before - cow.getHealth();
        Resonance.set(cow, pig, 50);
        cow.invulnerableTime = 0;
        before = cow.getHealth();
        cow.hurt(sl.damageSources().mobAttack(pig), 10);
        h.assertTrue(TestKit.near(before - cow.getHealth(), whole * 0.85, 0.01), "Whoever is Moved pulls its blows: " + (before - cow.getHealth()) + " of " + whole);

        h.assertTrue(Resonance.heard(p).stream().anyMatch(one -> one.id().equals(pig.getUUID()) && one.value() == 70), "On the list of all who heard");
        pig.hurt(sl.damageSources().genericKill(), 1000);
        h.assertTrue(Resonance.of(p, pig) == 70, "Still known at the moment it dies");
        h.runAfterDelay(3, () -> {
            h.assertTrue(Resonance.of(p, pig) == 0 && Resonance.heard(p).stream().noneMatch(one -> one.id().equals(pig.getUUID())), "And forgotten after it");
            h.succeed();
        });
    }

    // =========================
    // Implanted
    // =========================

    private static int acts, stages;
    private static float woken;
    private static final List<Implanted.End> ENDS = new ArrayList<>();
    private static LivingEntity leaptFrom;

    private static final Implanted.Kind LEECH = Implanted.kind("helper_test_leech").grows(2, 3).lasts(300)
            .every(1, (one, sl) -> acts++)
            .onStage((one, sl) -> stages++)
            .onWake((one, sl, strength) -> woken = strength)
            .onEnd((one, end) -> ENDS.add(end))
            .leaps(4, (one, from, sl) -> leaptFrom = from);
    private static final Implanted.Kind MOTH = Implanted.kind("helper_test_moth").grows(200, 200);

    private static void implanted(GameTestHelper h) {
        ServerPlayer p = player(h, 10);
        Mob host = mob(h, EntityTypes.HUSK, 1.5, 2.5, 40), next = mob(h, EntityTypes.HUSK, 2.5, 2.5, 40);
        acts = stages = 0;
        woken = 0;
        leaptFrom = null;
        ENDS.clear();
        Implanted seed = Implanted.plant(p, host, LEECH);
        h.assertTrue(seed != null && !seed.isLiving() && Implanted.find(host, p, LEECH) == seed && Implanted.of(p).size() == 1, "A seed");
        h.assertTrue(Implanted.plant(p, host, LEECH) == null && Implanted.plant(p, host, MOTH) == null, "One of a kind, and one in a heart without a rule for more");
        h.assertTrue(Implanted.plant(next, host, MOTH) != null, "Somebody else's has its own room");
        h.runAfterDelay(10, () -> {
            h.assertTrue(seed.isRipe() && stages == 2 && acts > 2, "Grown, and at work: " + acts);
            seed.wake(0.5f);
            h.assertTrue(woken == 0.5f && ENDS.equals(List.of(Implanted.End.WOKEN)) && Implanted.find(host, p, LEECH) == null, "Its worst, and gone");
            seed.wake(1f);
            h.assertTrue(woken == 0.5f && ENDS.size() == 1, "Once");
            h.assertTrue(Implanted.plant(p, host, LEECH) != null, "There is room again");
            host.hurt(host.damageSources().genericKill(), 1000);
        });
        h.runAfterDelay(13, () -> {
            Implanted second = Implanted.find(next, p, LEECH);
            h.assertTrue(second != null && leaptFrom == host && second.isLiving() && ENDS.size() == 1, "The host dies: it leaps");
            Cleansing.cleanseStatuses(next);
            h.assertTrue(second.isOver() && ENDS.getLast() == Implanted.End.CLEANSED && Implanted.in(next).isEmpty(), "A cleanse takes it out");
            h.assertTrue(Implanted.of(next).isEmpty(), "The other one died with its host: it does not leap");
            h.succeed();
        });
    }

    // =========================
    // Ravings
    // =========================

    private static void ravings(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.SINGER);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5, 100);
        EverlastingRavings.add(p, 20);
        h.assertTrue(EverlastingRavings.of(p) == 0, "Not before Sequence 5");
        become(p, Everlasting.SECRET_TRANSMITTER);
        EverlastingRavings.add(p, 50);
        h.assertTrue(EverlastingRavings.of(p) == 50 && TestKit.near(Everlasting.raving(p), 1.25), "Half full: a quarter more done to a mind");
        EverlastingRavings.add(p, -30);
        p.setHealth(p.getMaxHealth());
        float health = p.getHealth();
        EverlastingRavings.add(p, 90);
        h.assertTrue(EverlastingRavings.of(p) == 100 && husk.getHealth() == 100, "Full: at the end of the tick He speaks");
        h.runAfterDelay(2, () -> {
            h.assertTrue(EverlastingRavings.of(p) == EverlastingRavings.AFTER_BURST, "Back to 40: " + EverlastingRavings.of(p));
            h.assertTrue(husk.getHealth() <= 88.1f && Resonance.of(p, husk) > 10, "It heard: " + husk.getHealth() + ", " + Resonance.of(p, husk));
            h.assertTrue(p.getHealth() < health * 0.8f && SoulCore.getCorruption(p) == EverlastingRavings.BURST_CORRUPTION, "The price: " + p.getHealth());
            h.assertTrue(net.lukario.circleofinevitability.status.Silence.isSilenced(p), "They cannot act meanwhile");
            EverlastingRavings part = new EverlastingRavings();
            p.tickCount = 40;
            part.tick(p, h.getLevel());
            h.assertTrue(EverlastingRavings.of(p) == 40, "It does not fall at once");
        });
        h.runAfterDelay(110, () -> {
            p.tickCount = 40;
            new EverlastingRavings().tick(p, h.getLevel());
            h.assertTrue(EverlastingRavings.of(p) == 39, "It does once they have been quiet: " + EverlastingRavings.of(p));
            h.succeed();
        });
    }

    private static void ravingsHigher(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.ATTENDANT);
        EverlastingRavings.add(p, 100);
        h.runAfterDelay(2, () -> {
            h.assertTrue(EverlastingRavings.of(p) == 0 && !EverlastingRavings.irresistible(p), "Waiting for the next ability");
            h.assertTrue(CastContext.run(p, "test", () -> EverlastingRavings.irresistible(p) && EverlastingRavings.irresistible(p)), "Nothing resists it, for all it reaches");
            EverlastingRavings.casts(p);
            h.assertTrue(EverlastingRavings.irresistible(p), "Also for what lands a moment later");
            become(p, Everlasting.EVERLASTING);
            EverlastingRavings.add(p, -50);
            h.assertTrue(EverlastingRavings.of(p) == 100, "At Sequence 0 they are the Ravings");
            become(p, Everlasting.ATTENDANT);
        });
        h.runAfterDelay(50, () -> {
            h.assertFalse(EverlastingRavings.irresistible(p), "Used up");
            h.succeed();
        });
    }
}
