package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.combat.HelpingHand;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Performance;
import net.lukario.circleofinevitability.combat.Support;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.combat.Voice;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Disarm;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.InVain;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;

/**
 * Key 3, Oratory, and the mob kit of keys 1 to 4. A voice reaches far: each of these has a wide "padding".
 * Run: ./gradlew runGameTestServer -PonlyTests=everlasting_*
 */
public final class EverlastingOratoryGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("everlasting_address", () -> EverlastingOratoryGameTests::address);
        FUNCTIONS.register("everlasting_let_me_finish", () -> EverlastingOratoryGameTests::letMeFinish);
        FUNCTIONS.register("everlasting_eyes_on_me", () -> EverlastingOratoryGameTests::eyesOnMe);
        FUNCTIONS.register("everlasting_persuade", () -> EverlastingOratoryGameTests::persuade);
        FUNCTIONS.register("everlasting_lend_a_mouth", () -> EverlastingOratoryGameTests::lendAMouth);
        FUNCTIONS.register("everlasting_sow_doubt", () -> EverlastingOratoryGameTests::sowDoubt);
        FUNCTIONS.register("everlasting_mob_kit", () -> EverlastingOratoryGameTests::mobKit);
    }

    private EverlastingOratoryGameTests() {}

    // =========================
    // Who is in them (EverlastingSongGameTests uses these too)
    // =========================

    static ServerPlayer player(GameTestHelper h, int sequence) {
        ServerPlayer p = TestKit.player(h).namePrefix("orator-").spawn();
        SoulCore.setPathway(p, Everlasting.PATHWAY);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        clean(p);
        h.addCleanup(ok -> {
            clean(p);
            SoulCore.setPathway(p, "none");
        });
        return p;
    }

    private static void clean(ServerPlayer p) {
        EverlastingRavings.add(p, -EverlastingRavings.MOST);
        Everlasting.clearState(p);
        Resonance.forgetAll(p);
        for (LivingEntity mouth : Voice.mouthpieces(p)) Voice.silence(mouth);
        p.removeAllEffects();
    }

    /** A creature with nothing on its mind, nothing in its hands and no armour. A vindicator has a mind and is not undead. */
    static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z, float health) {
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

    static Wolf wolf(GameTestHelper h, ServerPlayer owner, double x, double z) {
        Wolf wolf = mob(h, EntityTypes.WOLF, x, z, 40);
        wolf.tame(owner);
        TestKit.health(wolf, 40, 40);                            // taming gives it its own
        return wolf;
    }

    /** One of the Pathway at this Sequence, after 'target'. It casts nothing of its own accord. */
    static Mob beyonder(GameTestHelper h, int sequence, LivingEntity target) {
        Mob mob = mob(h, EntityTypes.PIG, 0.5, 0.5, 100);
        BeyonderMobs.make(mob, Everlasting.PATHWAY, sequence);
        TestKit.health(mob, 100, 100);
        mob.setTarget(target);
        AbilityLock.apply(mob, 1200);
        h.addCleanup(ok -> EverlastingSongs.stop(mob));
        return mob;
    }

    /** An ordinary blow. True: it landed. */
    private static boolean blow(Mob from, LivingEntity at, float damage) {
        float before = at.getHealth();
        at.invulnerableTime = 0;
        at.hurt(from.damageSources().mobAttack(from), damage);
        return at.getHealth() < before;
    }

    private static AbilityWheel.Result cast(ServerPlayer p, String key) {
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        return Everlasting.ORATORY.cast(p, Everlasting.ORATORY.entry(key), true);
    }

    private static void face(ServerPlayer p, LivingEntity at) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, at.getEyePosition());
    }

    private static void speakUntil(LivingEntity speaker, int stages) {
        for (int i = 0; i < 200 && Performance.of(speaker) != null && Performance.of(speaker).stagesDone() < stages; i++) Performance.of(speaker).tick();
    }

    // =========================
    // Oratory
    // =========================

    /** Sentence by sentence for its friends, then the last word for the others. One heavy blow ends it. */
    private static void address(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, Everlasting.ORATOR);
        Wolf friend = wolf(h, p, 0.5, 1.5);
        Mob moved = mob(h, EntityTypes.VINDICATOR, 1.5, 2.5, 100), other = mob(h, EntityTypes.HUSK, 2.5, 2.5, 100);
        h.assertTrue(EverlastingOratory.address(p, sl) == AbilityWheel.Result.DONE, "It begins");
        h.assertTrue(EverlastingOratory.address(p, sl) == AbilityWheel.Result.REFUSED, "One speech at a time");
        h.assertTrue(EverlastingSongs.sing(p, sl, Heaven.LEAD) == AbilityWheel.Result.REFUSED, "And no song on top of it");
        speakUntil(p, 1);
        h.assertTrue(p.hasEffect(MobEffects.STRENGTH) && friend.hasEffect(MobEffects.STRENGTH) && !friend.hasEffect(MobEffects.RESISTANCE), "The first sentence: Strength");
        h.assertTrue(!moved.hasEffect(MobEffects.STRENGTH) && Resonance.of(p, moved) > 10, "The others only listen: " + Resonance.of(p, moved));
        h.assertTrue(!Fear.apply(friend, moved, 100), "Nobody who heard it is afraid");
        Resonance.set(p, moved, 60);
        speakUntil(p, 9);
        h.assertTrue(Performance.of(p) == null && friend.hasEffect(MobEffects.RESISTANCE) && friend.hasEffect(MobEffects.SPEED), "All three are said");
        h.assertTrue(Slumber.isLimp(moved), "Whoever is Moved lays down its arms");
        h.assertTrue(!Slumber.isLimp(other) && Root.has(other, RootRestriction.MOVE), "The other needs a moment: " + Resonance.of(p, other));

        h.assertTrue(EverlastingOratory.speak(moved = mob(h, EntityTypes.VINDICATOR, 0.5, 2.5, 100), sl), "A creature can speak as well");
        blow(other = mob(h, EntityTypes.HUSK, 0.5, 0.5, 100), moved, 10);
        h.assertTrue(Performance.isPlaying(moved, EverlastingOratory.SPEAKING), "It speaks through a scratch");
        blow(other, moved, 30);
        h.assertTrue(Performance.of(moved) == null, "Not through a heavy blow");
        h.succeed();
    }

    /** Two blows of each listener come to nothing, the third lands. */
    private static void letMeFinish(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.ORATOR);
        Mob one = mob(h, EntityTypes.VINDICATOR, 1.5, 2.5, 100), cow = mob(h, EntityTypes.COW, 2.5, 2.5, 100);
        h.assertTrue(EverlastingOratory.letMeFinish(p, h.getLevel()) == AbilityWheel.Result.DONE && EverlastingOratory.hasTheFloor(p), "The floor is theirs");
        h.assertTrue(EverlastingOratory.letMeFinish(p, h.getLevel()) == AbilityWheel.Result.REFUSED, "Once is enough");
        h.assertTrue(InVain.left(one) == EverlastingOratory.CUTS, "It will be cut off twice: " + InVain.left(one));
        h.runAfterDelay(5, () -> {
            h.assertTrue(!blow(one, cow, 5) && Root.has(one, RootRestriction.ABILITIES), "The first blow is cut off, and it stands there");
            h.assertTrue(InVain.left(one) == 1, "One left: " + InVain.left(one));
        });
        h.runAfterDelay(25, () -> h.assertTrue(!blow(one, cow, 5), "So is the second"));
        h.runAfterDelay(45, () -> {
            h.assertTrue(EverlastingOratory.hasTheFloor(p) && blow(one, cow, 5), "The third lands, floor or no floor");
            EverlastingOratory.takeTheFloor(p, h.getLevel(), 4);
        });
        h.runAfterDelay(55, () -> {
            h.assertTrue(!EverlastingOratory.hasTheFloor(p) && InVain.left(one) == 0 && blow(one, cow, 5), "When it is over nobody is cut off any more");
            h.succeed();
        });
    }

    /** They turn to the mouth nearest to them, and hit everybody else less. */
    private static void eyesOnMe(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, Everlasting.ORATOR);
        Wolf mouth = wolf(h, p, 0.5, 2.5);
        Mob one = mob(h, EntityTypes.VINDICATOR, 1.5, 2.5, 100);
        h.assertTrue(EverlastingOratory.lend(p, mouth) && EverlastingOratory.eyesOnMe(p, sl) == AbilityWheel.Result.DONE, "It hears");
        h.assertTrue(Taunt.targetOf(one) == mouth, "The wolf is nearer than the player");
        h.assertTrue(Root.has(one, RootRestriction.MOVE), "It stands and looks");
        Root.remove(one);
        EverlastingOratory.callEyes(p, sl);
        h.assertFalse(Root.has(one, RootRestriction.MOVE), "Nobody is kept standing by calling again");
        Mob cow = mob(h, EntityTypes.COW, 2.5, 2.5, 100);
        blow(one, cow, 20);
        h.assertTrue(TestKit.near(cow.getHealth(), 100 - 20 * (1 - EverlastingOratory.ELSEWHERE_CUT), 0.5), "A quarter less for anybody else: " + cow.getHealth());
        h.succeed();
    }

    private static void persuade(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, Everlasting.ORATOR);
        Mob one = mob(h, EntityTypes.VINDICATOR, 1.5, 2.5, 100);
        one.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
        face(p, one);
        h.assertTrue(cast(p, "persuade") == AbilityWheel.Result.REFUSED, "A stranger does not listen");
        Resonance.set(p, one, 60);
        h.assertTrue(cast(p, "persuade") == AbilityWheel.Result.FREE, "It listens: choose");
        h.assertTrue(!EverlastingOratory.whyNot(p, one, EverlastingOratory.Plea.WITH_ME).isEmpty(), "60 is not enough to change sides");
        float before = SoulCore.getSpirituality(p);
        h.assertTrue(EverlastingOratory.ask(p, sl, EverlastingOratory.Plea.DROP), "Asked");
        h.assertTrue(one.getMainHandItem().isEmpty() && Disarm.isDisarmed(one), "It puts it down");
        h.assertTrue(SoulCore.getSpirituality(p) < before - 100 && Resonance.of(p, one) < 15, "That was paid for: " + Resonance.of(p, one));
        h.assertTrue(!EverlastingOratory.ask(p, sl, EverlastingOratory.Plea.LIE_DOWN), "One favour for one asking");

        h.assertTrue(EverlastingOratory.beg(p, one, sl, EverlastingOratory.Plea.LIE_DOWN) && Slumber.isLimp(one), "It lies down");
        Slumber.wake(one);
        EverlastingOratory.beg(p, one, sl, EverlastingOratory.Plea.AWAY);
        h.assertTrue(LoseTrack.ignoring(one, p), "It has forgotten them");
        h.assertTrue(EverlastingOratory.story(one, p, sl).size() >= 4, "It has something to tell");
        Resonance.set(p, one, 80);
        h.assertTrue(EverlastingOratory.whyNot(p, one, EverlastingOratory.Plea.WITH_ME).isEmpty(), "Convinced");
        EverlastingOratory.beg(p, one, sl, EverlastingOratory.Plea.WITH_ME);
        h.assertTrue(HelpingHand.isHelping(one, p), "It stands with them");
        HelpingHand.end(one);
        h.succeed();
    }

    private static void lendAMouth(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.ORATOR);
        Mob villager = mob(h, EntityTypes.VILLAGER, 1.5, 2.5, 20);
        face(p, villager);
        h.assertTrue(cast(p, "mouthpiece") == AbilityWheel.Result.DONE && Voice.isMouthpiece(villager, p), "A villager likes to talk");
        h.assertTrue(EverlastingOratory.mouthpieceDescription(p).contains("(1 of 1)"), EverlastingOratory.mouthpieceDescription(p));
        h.assertTrue(cast(p, "mouthpiece") == AbilityWheel.Result.FREE && !Voice.isMouthpiece(villager, p), "Again: it is let go");
        villager.discard();
        Mob one = mob(h, EntityTypes.VINDICATOR, 1.5, 2.5, 100);
        face(p, one);
        h.assertTrue(cast(p, "mouthpiece") == AbilityWheel.Result.REFUSED, "An enemy does not");
        Resonance.set(p, one, 80);
        h.assertTrue(cast(p, "mouthpiece") == AbilityWheel.Result.DONE, "Until it is Convinced");
        SoulCore.setSequence(p, Everlasting.SECRET_TRANSMITTER);
        h.assertTrue(EverlastingOratory.mouthpiecesOf(p) == 3, "Three at Sequence 5");
        h.succeed();
    }

    /** At 100 Resonance six blows out of ten are held back, and the doubters do not help each other. */
    private static void sowDoubt(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.ORATOR);
        Mob one = mob(h, EntityTypes.VINDICATOR, 1.5, 2.5, 100), two = mob(h, EntityTypes.VINDICATOR, 0.5, 2.5, 100);
        h.assertTrue(held(one, two) == 0, "It is sure of itself");
        h.assertTrue(EverlastingOratory.sowDoubt(p, h.getLevel()) == AbilityWheel.Result.DONE && EverlastingOratory.isDoubting(one), "Is it?");
        h.assertTrue(EverlastingOratory.doubtChance(one) >= 0.3f && EverlastingOratory.doubtChance(one) < 0.4f, "Three in ten: " + EverlastingOratory.doubtChance(one));
        Resonance.set(p, one, 100);
        int held = held(one, two);
        h.assertTrue(held > 130 && held < 230, "About 180 of 300: " + held);
        h.assertTrue(Support.blocked(one, two) && !Support.blocked(one, one), "No help from one doubter to another");
        Everlasting.clearState(p);
        h.succeed();
    }

    /** How many of 300 blows do not land. */
    private static int held(Mob from, LivingEntity at) {
        int held = 0;
        for (int i = 0; i < 300; i++) {
            at.setHealth(at.getMaxHealth());
            if (!blow(from, at, 1)) held++;
        }
        return held;
    }

    // =========================
    // Mobs
    // =========================

    /** Every entry of keys 1 to 4 has one mob version, and each goes off without an error. */
    private static void mobKit(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        List<String> wrong = new ArrayList<>();
        List<Mob> spawned = new ArrayList<>();
        Set<String> entries = new TreeSet<>();
        for (MobAbility ability : MobAbilities.of(Everlasting.PATHWAY)) {
            if (ability.key() > 4) continue;
            if (!entries.add(ability.entry())) wrong.add("twice: " + ability.entry());
            Mob target = mob(h, EntityTypes.COW, 2.5, 2.5, 500), mob = beyonder(h, Everlasting.MESSENGER, target);
            try {
                if (ability.when() != null) ability.when().test(mob, target, sl);
                ability.cast().run(mob, target, sl);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("An Everlasting mob ability failed: {}", ability, e);
                wrong.add(ability + ": " + e);
            }
            spawned.add(mob);
            spawned.add(target);
        }
        for (AbilityWheel wheel : List.of(Everlasting.INITIATION, Everlasting.COMMENTARY, Everlasting.ORATORY, Everlasting.SONG))
            for (var entry : wheel.entries()) if (!entries.contains(entry.key())) wrong.add("no mob version: " + entry.key());
        h.assertTrue(wrong.isEmpty(), "Mob abilities: " + wrong);
        h.runAfterDelay(70, () -> {                              // what comes after a warning has come too
            for (Mob one : spawned) {
                EverlastingSongs.stop(one);
                one.discard();
            }
            h.succeed();
        });
    }
}
