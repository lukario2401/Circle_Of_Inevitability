package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.LatentFates;
import net.lukario.circleofinevitability.combat.Performance;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.Disarm;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.Consumer;

/** Keys 2 and 4 of the Eternal Edict Pathway, LatentFates and Performance. Run: ./gradlew runGameTestServer -PonlyTests=blade_of_fate_* */
public final class EternalEdictSoundGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("blade_of_fate_latent_fates", () -> EternalEdictSoundGameTests::latentFates);
        FUNCTIONS.register("blade_of_fate_performance", () -> EternalEdictSoundGameTests::performance);
        FUNCTIONS.register("blade_of_fate_symphony", () -> EternalEdictSoundGameTests::symphony);
        FUNCTIONS.register("blade_of_fate_small_pieces", () -> EternalEdictSoundGameTests::smallPieces);
        FUNCTIONS.register("blade_of_fate_eyes", () -> EternalEdictSoundGameTests::eyes);
        FUNCTIONS.register("blade_of_fate_vow", () -> EternalEdictSoundGameTests::vow);
        FUNCTIONS.register("blade_of_fate_words", () -> EternalEdictSoundGameTests::words);
        FUNCTIONS.register("blade_of_fate_you_will_live", () -> EternalEdictSoundGameTests::youWillLive);
    }

    private EternalEdictSoundGameTests() {}

    private static ServerPlayer player(GameTestHelper h, int sequence) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 0.5));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, EternalEdict.PATHWAY);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        EternalEdictSymphony.setScores(p, 0);
        h.addCleanup(ok -> {
            EternalEdict.clearState(p);
            EternalEdictSymphony.setScores(p, 0);                // saved with the test player: the next test starts clean
            FortuneBars.clear(p);
            FateThreads.drop(p);
            SoulCore.setPathway(p, "none");
            p.discard();
        });
        return p;
    }

    /** A husk with nothing on its mind and nothing in its hands, strong enough to live through a test. */
    private static Husk husk(GameTestHelper h, double x, double z) {
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(x, 1, z));
        BeyonderMobs.roll(husk);                                // now, not on its first tick: then it stays what it is
        BeyonderMobs.clear(husk);
        for (InteractionHand hand : InteractionHand.values()) husk.setItemInHand(hand, ItemStack.EMPTY);
        TestKit.health(husk, 100, 100);
        husk.setOnGround(true);
        return husk;
    }

    private static AbilityWheel.Result cast(ServerPlayer p, AbilityWheel wheel, String key) {
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        return wheel.cast(p, wheel.entry(key), true);
    }

    private static void face(ServerPlayer p, LivingEntity at) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, at.getEyePosition());
    }

    private static List<String> waiting(LivingEntity target, ServerLevel sl) {
        return LatentFates.waiting(target, sl).stream().map(LatentFates.Fate::id).toList();
    }

    /** One husk made ready for one fate: that one waits, comes when called, and leaves its mark. */
    private static void fate(GameTestHelper h, ServerPlayer p, String id, Consumer<Husk> ready, java.util.function.Predicate<Husk> marked) {
        Husk husk = husk(h, 1.5, 2.5);
        ServerLevel sl = h.getLevel();
        ready.accept(husk);
        h.assertTrue(waiting(husk, sl).contains(id), id + " waits, not " + waiting(husk, sl));
        List<String> came = LatentFates.magnify(p, husk, sl, 9, 1f);
        h.assertTrue(came.contains(id) && new HashSet<>(came).size() == came.size(), id + " comes, once: " + came);
        h.assertTrue(marked.test(husk), id + " leaves its mark");
        h.assertTrue(!LatentFates.words(id).isEmpty(), id + " has words");
        husk.discard();
    }

    private static void latentFates(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        ServerLevel sl = h.getLevel();
        fate(h, p, "silence", husk -> {}, husk -> husk.hasEffect(MobEffects.WEAKNESS) && husk.hasEffect(MobEffects.SLOWNESS));
        fate(h, p, "wound", husk -> husk.setHealth(60), Bleeding::isBleeding);
        fate(h, p, "fire", husk -> husk.setRemainingFireTicks(40), husk -> husk.getRemainingFireTicks() > 100);
        fate(h, p, "luck", husk -> Misfortune.add(husk, p, 3, 3, 400), husk -> true);
        fate(h, p, "mind", husk -> Madness.add(p, husk, 1), husk -> Madness.get(husk) > 1);
        fate(h, p, "desire", husk -> husk.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK)),
                husk -> husk.getMainHandItem().isEmpty() && Disarm.isDisarmed(husk));
        fate(h, p, "fear", husk -> husk.setHealth(20), Fear::isAfraid);
        fate(h, p, "fall", husk -> {
            husk.setPos(husk.getX(), husk.getY() + 1.02, husk.getZ());
            husk.setOnGround(false);
        }, husk -> husk.getDeltaMovement().y < -1 && husk.getHealth() < 100);
        Husk near = husk(h, 0.5, 2.5);
        fate(h, p, "sickness", husk -> husk.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 0)),
                husk -> husk.getEffect(MobEffects.SLOWNESS).getDuration() > 100);
        h.assertTrue(near.hasEffect(MobEffects.SLOWNESS), "It spreads");
        fate(h, p, "mind", husk -> husk.setTarget(near), husk -> Taunt.targetOf(husk) == near);

        Husk husk = husk(h, 2.5, 2.5);
        husk.setHealth(20);
        h.assertTrue(LatentFates.magnify(p, husk, sl, 1, 1f).size() == 1, "No more than asked");
        LatentFates.add("test_frost", "the cold closes in", (t, level) -> t.getTicksFrozen() > 0, (c, t, level, s) -> {
            t.setTicksFrozen(300);
            return true;
        });
        try {
            husk.setHealth(100);
            husk.setTicksFrozen(1);
            h.assertTrue(LatentFates.magnify(p, husk, sl, 9, 1f).contains("test_frost") && husk.getTicksFrozen() == 300, "One more is one line");
        } finally {
            LatentFates.remove("test_frost");
        }
        husk.discard();
        h.assertTrue(LatentFates.magnify(p, husk, sl, 9, 1f).isEmpty(), "Nothing happens to what is gone");
        h.succeed();
    }

    private static void performance(GameTestHelper h) {
        Husk husk = husk(h, 1.5, 1.5);
        List<Object> heard = new ArrayList<>();
        java.util.function.Supplier<Performance> piece = () -> Performance.of(husk, "test_piece").stages(2, 4).finale(6).slow(0.5f).heavyBlow(0.2f)
                .onStage(heard::add).onFinale(() -> heard.add("finale")).onEnd(heard::add);
        h.assertTrue(piece.get().start() && Performance.isPlaying(husk, "test_piece"), "It begins");
        h.assertTrue(!piece.get().start(), "One at a time");
        for (int i = 0; i < 6; i++) if (Performance.of(husk) != null) Performance.of(husk).tick();
        h.assertTrue(heard.equals(List.of(0, 1, "finale", Performance.End.FINISHED)), "In order: " + heard);
        h.assertTrue(Performance.of(husk) == null, "And it is over");

        heard.clear();
        piece.get().start();
        husk.hurt(h.getLevel().damageSources().generic(), 5);
        h.assertTrue(Performance.of(husk) != null, "A scratch is nothing");
        husk.invulnerableTime = 0;
        husk.hurt(h.getLevel().damageSources().generic(), 45);
        h.assertTrue(heard.equals(List.of(Performance.End.BROKEN)), "A heavy blow breaks it, once: " + heard);

        heard.clear();
        piece.get().start();
        Silence.apply(husk, 40);
        Performance.of(husk).tick();
        h.assertTrue(heard.equals(List.of(Performance.End.BROKEN)), "So does silence: " + heard);
        h.assertTrue(!piece.get().start(), "And the silenced do not begin");
        Silence.lift(husk);

        heard.clear();
        h.assertTrue(Performance.of(husk, "test_still").finale(20).still(1).onEnd(heard::add).start(), "A steady hand");
        husk.setPos(husk.getX(), husk.getY() + 2, husk.getZ());
        Performance.of(husk).tick();
        h.assertTrue(heard.equals(List.of(Performance.End.BROKEN)), "It moved: " + heard);
        h.succeed();
    }

    private static void symphony(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Husk husk = husk(h, 1.5, 2.5);
        husk.setHealth(60);
        h.assertTrue(cast(p, EternalEdict.SYMPHONY, "fate_symphony") == AbilityWheel.Result.DONE && EternalEdictSymphony.isPlaying(p), "It plays");
        h.assertTrue(cast(p, EternalEdict.SYMPHONY, "prepare_a_score") == AbilityWheel.Result.REFUSED, "Both hands are busy");
        for (int i = 0; i < 20; i++) Performance.of(p).tick();
        float after = husk.getHealth();
        h.assertTrue(after < 60 && Bleeding.isBleeding(husk), "The first movement opens its wound: " + after);
        h.assertTrue(cast(p, EternalEdict.SYMPHONY, "fate_symphony") == AbilityWheel.Result.FREE && !EternalEdictSymphony.isPlaying(p), "A last chord");
        h.assertTrue(husk.getHealth() < after, "Which hurts");

        cast(p, EternalEdict.SYMPHONY, "fate_symphony");
        for (int i = 0; i < 140 && Performance.of(p) != null; i++) Performance.of(p).tick();
        h.assertTrue(!EternalEdictSymphony.isPlaying(p) && FateThreads.count(p, husk) == 1, "The crescendo gathers a thread");

        cast(p, EternalEdict.SYMPHONY, "prepare_a_score");
        h.assertTrue(EternalEdictSymphony.scores(p) == 0, "A score takes its time");
        for (int i = 0; i < 60 && Performance.of(p) != null; i++) Performance.of(p).tick();
        h.assertTrue(EternalEdictSymphony.scores(p) == 1, "Written");
        h.assertTrue(cast(p, EternalEdict.SYMPHONY, "prepare_a_score") == AbilityWheel.Result.REFUSED, "One is all a Musician holds");
        h.assertTrue(EternalEdictSymphony.scoreDescription(p).contains("You hold 1 of 1"), EternalEdictSymphony.scoreDescription(p));
        husk.setHealth(100);
        cast(p, EternalEdict.SYMPHONY, "fate_symphony");
        h.assertTrue(husk.getHealth() < 100 && EternalEdictSymphony.scores(p) == 0 && EternalEdictSymphony.isPlaying(p), "It opens with its crescendo and goes on");
        EternalEdict.clearState(p);
        h.assertTrue(Performance.of(p) == null, "Nothing is left over");
        h.succeed();
    }

    private static void smallPieces(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        p.setXRot(-90);
        h.assertTrue(cast(p, EternalEdict.SYMPHONY, "phrase_for_one") == AbilityWheel.Result.REFUSED, "Nobody to play for");
        Husk husk = husk(h, 1.5, 2.5);
        husk.setHealth(20);
        face(p, husk);
        h.assertTrue(cast(p, EternalEdict.SYMPHONY, "phrase_for_one") == AbilityWheel.Result.DONE, "A phrase");
        h.assertTrue(husk.getHealth() < 20 && FateThreads.count(p, husk) == 1 && Bleeding.isBleeding(husk) && Fear.isAfraid(husk), "Both things that waited came");
        husk.discard();

        p.setHealth(10);
        p.removeAllEffects();                                   // what an earlier run saved with the test player
        p.getPersistentData().remove(EternalEdictSymphony.LENGTHENED + "minecraft:speed");
        p.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 0));
        h.assertTrue(cast(p, EternalEdict.SYMPHONY, "gentle_movement") == AbilityWheel.Result.DONE && p.getHealth() > 10, "It heals");
        int longer = p.getEffect(MobEffects.SPEED).getDuration();
        h.assertTrue(longer > 380 && longer <= 400, "Twice as long: " + longer);
        h.assertTrue(FortuneBars.get(p, FortuneBars.Bar.FORTUNE) >= EternalEdictSymphony.GENTLE_FORTUNE, "And good luck");
        cast(p, EternalEdict.SYMPHONY, "gentle_movement");
        h.assertTrue(p.getEffect(MobEffects.SPEED).getDuration() <= longer, "But only once");
        h.succeed();
    }

    private static void eyes(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        Husk husk = husk(h, 1.5, 2.5);
        float open = EternalEdictSymphony.strength(p, husk);
        h.assertTrue(cast(p, EternalEdict.SYMPHONY, "close_your_eyes") == AbilityWheel.Result.DONE && EternalEdictSymphony.eyesClosed(p), "Closed");
        h.assertTrue(EternalEdictSymphony.strength(p, husk) > open * 1.29f, "Stronger music");
        Blind.apply(p, 100);
        h.assertTrue(!Blind.isBlind(p), "Nothing to blind");
        p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0));
        EternalEdictSymphony.tick(p, h.getLevel());
        h.assertTrue(!p.hasEffect(MobEffects.DARKNESS), "Nor to darken");
        h.assertTrue(cast(p, EternalEdict.SYMPHONY, "close_your_eyes") == AbilityWheel.Result.FREE && !EternalEdictSymphony.eyesClosed(p), "Open again");
        h.succeed();
    }

    private static void vow(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Husk husk = husk(h, 1.5, 2.5);
        face(p, husk);
        p.setHealth(p.getMaxHealth());
        float whole = p.getHealth();
        h.assertTrue(cast(p, EternalEdict.WORDS, "you_will_not_reach_me") == AbilityWheel.Result.DONE && EternalEdictWords.vowed(p), "A vow follows");
        h.assertTrue(cast(p, EternalEdict.WORDS, "it_cannot_be_avoided") == AbilityWheel.Result.REFUSED && p.getHealth() == whole, "It holds, and only warns");
        h.assertTrue(husk.getHealth() == 100, "Nothing was said");
        face(p, husk);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        float before = SoulCore.getSpirituality(p);
        h.assertTrue(cast(p, EternalEdict.WORDS, "it_cannot_be_avoided") == AbilityWheel.Result.DONE && husk.getHealth() < 100, "The second press breaks it");
        h.assertTrue(Math.abs(whole - p.getHealth() - p.getMaxHealth() * EternalEdictWords.BREAK_BLOOD) < 0.1f, "In blood: " + p.getHealth());
        float paid = before - SoulCore.getSpirituality(p);
        h.assertTrue(Math.abs(paid - EternalEdictWords.AVOIDED_COST * 2) < 5, "Twice the price: " + paid);
        h.assertTrue(EternalEdictWords.vowed(p), "And a new vow begins");

        int[] lasts = {0, 0, 200, 200, 400, 600, 600};
        for (int sequence = 0; sequence <= 6; sequence++) {
            SoulCore.setSequence(p, sequence);
            h.assertTrue(EternalEdictWords.vowTicks(p) == lasts[sequence], "Vow at " + sequence + ": " + EternalEdictWords.vowTicks(p));
        }
        EternalEdictWords.clearState(p);
        SoulCore.setSequence(p, 1);
        for (int i = 0; i < 2; i++) h.assertTrue(cast(p, EternalEdict.WORDS, "you_will_not_reach_me") == AbilityWheel.Result.DONE, "No vow at 1");
        h.assertTrue(!EternalEdictWords.described("Text.").apply(p).contains("Vow"), "And none is spoken of");
        h.succeed();
    }

    private static void words(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        ServerLevel sl = h.getLevel();
        Husk husk = husk(h, 1.5, 2.5);
        face(p, husk);
        husk.setHealth(40);                                     // it has suffered 60: 15% of that comes back
        h.assertTrue(cast(p, EternalEdict.WORDS, "it_cannot_be_avoided") == AbilityWheel.Result.DONE, "Spoken");
        h.assertTrue(husk.getHealth() <= 40 - 18, "Its worst moment again: " + husk.getHealth());
        h.assertTrue(Root.has(husk, RootRestriction.MOVE) && Fear.isAfraid(husk), "Held and afraid");
        husk.discard();

        EternalEdictWords.clearState(p);
        Husk falls = husk(h, 1.5, 2.5);
        face(p, falls);
        h.assertTrue(cast(p, EternalEdict.WORDS, "you_will_fall_here") == AbilityWheel.Result.DONE && Vulnerable.extra(falls) >= 0.24f, "More is taken from it");
        EternalEdictWords.Fall fall = EternalEdictWords.fallOf(p);
        Vec3 place = falls.position();
        falls.setPos(place.x + 15, place.y, place.z);
        h.assertTrue(EternalEdictWords.beat(fall, sl, true) && falls.getDeltaMovement().x < 0, "Dragged back: " + falls.getDeltaMovement());
        falls.setPos(place.x, place.y, place.z);
        SoulCore.setSpiritualityQuietly(p, 0);
        falls.setHealth(0);
        h.assertTrue(!EternalEdictWords.beat(fall, sl, false) && SoulCore.getSpirituality(p) > EternalEdictWords.FALL_COST / 2f - 5, "Half comes back: " + SoulCore.getSpirituality(p));
        falls.discard();

        EternalEdictWords.clearState(p);
        Husk barred = husk(h, 1.5, 2.5), other = husk(h, 0.5, 2.5);
        face(p, barred);
        h.assertTrue(cast(p, EternalEdict.WORDS, "you_will_not_reach_me") == AbilityWheel.Result.DONE && barred.getDeltaMovement().z > 0.2, "Pushed away");
        h.assertTrue(EternalEdictWords.attacked(new LivingAttackEvent(p, sl.damageSources().mobAttack(barred), 5)), "Its blows do not land");
        h.assertTrue(!EternalEdictWords.attacked(new LivingAttackEvent(p, sl.damageSources().mobAttack(other), 5)), "Another's do");

        EternalEdictWords.clearState(p);
        SoulCore.setSequence(p, 0);
        h.assertTrue(cast(p, EternalEdict.WORDS, "you_will_fall_here") == AbilityWheel.Result.DONE
                && Vulnerable.extra(barred) > 0 && Vulnerable.extra(other) > 0, "The Eternal Edict is heard by all");
        h.succeed();
    }

    private static void youWillLive(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        ServerLevel sl = h.getLevel();
        p.setXRot(-90);
        DeathWard.disarm(p);
        h.assertTrue(cast(p, EternalEdict.WORDS, "you_will_live") == AbilityWheel.Result.DONE && DeathWard.isArmedBy(p, EternalEdictWords.LIVE), "Said to yourself");
        EternalEdictWords.clearState(p);
        h.assertTrue(!DeathWard.isArmed(p), "Gone with the rest");
        DeathWard.arm(p, 200, 0.5f, null);
        h.assertTrue(cast(p, EternalEdict.WORDS, "you_will_live") == AbilityWheel.Result.REFUSED && !EternalEdictWords.vowed(p), "It does not replace a better ward");
        DeathWard.disarm(p);
        Husk friend = husk(h, 1.5, 2.5);
        EternalEdictWords.willLive(p, friend, sl);
        friend.hurt(sl.damageSources().generic(), 1000);
        h.assertTrue(friend.isAlive() && friend.getHealth() <= 2, "One heart: " + friend.getHealth());
        friend.invulnerableTime = 0;
        friend.hurt(sl.damageSources().generic(), 1000);
        h.assertTrue(friend.isAlive(), "And a moment to get away");
        h.succeed();
    }
}
