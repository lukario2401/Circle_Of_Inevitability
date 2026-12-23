package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth.TruthOpposites.Pair;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth.TruthSentences.Predicate;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth.TruthSentences.Subject;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Crimes;
import net.lukario.circleofinevitability.status.Disordered;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.Form;
import net.lukario.circleofinevitability.status.Silence;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.Donkey;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Key 7 of the Chaos Mist Pathway. Run: ./gradlew runGameTestServer -PtruthTests
 * Its fields reach 48 blocks, into the tests beside it, so every test does all of its work in one tick and clears them.
 */
public final class TruthChaosGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        register("truth_opposites", TruthChaosGameTests::opposites);
        register("truth_sentences", TruthChaosGameTests::sentences);
        register("truth_flaws", TruthChaosGameTests::flaws);
        register("truth_uncertain", TruthChaosGameTests::uncertain);
        register("truth_uncertain_deaths", TruthChaosGameTests::deaths);
        register("truth_uncertain_coins", TruthChaosGameTests::coins);
        register("truth_mist", TruthChaosGameTests::mist);
        register("truth_great_form", TruthChaosGameTests::greatForm);
        register("truth_trader", TruthChaosGameTests::trader);
        register("truth_guide", TruthChaosGameTests::guide);
    }

    private static void register(String name, Consumer<GameTestHelper> test) {
        FUNCTIONS.register(name, () -> h -> {
            try {
                test.accept(h);
            } finally {
                TruthOpposites.clear();
                TruthSentences.clear();
                TruthFlaws.clear();
                TruthUncertain.clear();
            }
            h.succeed();
        });
    }

    private TruthChaosGameTests() {}

    private static ServerPlayer player(GameTestHelper h, int sequence) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 0.5));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, Truth.PATHWAY);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        h.addCleanup(ok -> {
            if (TruthForm.isFog(p)) Form.end(p);
            Truth.clearState(p);
            SoulCore.setPathway(p, "none");
            p.discard();
        });
        return p;
    }

    private static Husk husk(GameTestHelper h, double x, double z) {
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(x, 1, z));
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs.clear(husk);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        husk.setHealth(100);
        return husk;
    }

    private static Wolf wolf(GameTestHelper h, ServerPlayer owner) {
        Wolf wolf = h.spawnWithNoFreeWill(EntityTypes.WOLF, new Vec3(0.5, 1, 1.5));
        wolf.tame(owner);
        return wolf;
    }

    private static void strike(LivingEntity victim, LivingEntity by, float amount) {
        victim.invulnerableTime = 0;
        victim.hurtServer((ServerLevel) victim.level(), victim.damageSources().mobAttack(by), amount);
    }

    private static void opposites(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        ServerLevel sl = h.getLevel();
        Husk husk = husk(h, 1.5, 2.5);
        Wolf wolf = wolf(h, p);
        h.assertTrue(Truth.TRUTH_AND_CHAOS.showsAsList(), "Eight entries are a list");
        h.assertTrue(Spells.isFriend(p, wolf), "Its wolf is a friend");
        TruthOpposites.dissolve(p, sl, Pair.FRIEND_FOE);
        h.assertTrue(!Spells.isFriend(p, wolf) && Spells.enemiesAround(p, sl, p.position(), 8).contains(wolf), "Friend and foe: nobody has a side");
        TruthOpposites.clear();
        h.assertTrue(Spells.isFriend(p, wolf), "And then they have again");

        husk.getAttribute(Attributes.ARMOR).setBaseValue(20);
        strike(husk, wolf, 10);
        float armoured = 100 - husk.getHealth();
        husk.setHealth(100);
        TruthOpposites.dissolve(p, sl, Pair.ATTACK_DEFENCE);
        strike(husk, wolf, 10);
        h.assertTrue(armoured < 9 && Math.abs(100 - husk.getHealth() - 10) < 0.01f, "Attack and defence: armour is nothing, " + armoured + " then " + (100 - husk.getHealth()));
        husk.hurtServer(sl, sl.damageSources().mobAttack(wolf), 11);
        h.assertTrue(100 - husk.getHealth() < 11.1f, "And the rest of a blow is not a second whole one: " + (100 - husk.getHealth()));
        TruthOpposites.clear();

        husk.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 400));
        husk.addEffect(new MobEffectInstance(MobEffects.POISON, 400));
        TruthOpposites.dissolve(p, sl, Pair.SACRED_PROFANE);
        h.assertTrue(husk.getActiveEffects().isEmpty(), "Blessings and curses both end");
        h.assertTrue(!husk.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 400)) && husk.getActiveEffects().isEmpty(), "And none take hold");
        TruthOpposites.clear();
        h.assertTrue(husk.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 400)), "Until it is over");

        Disordered.apply(husk, p, 200, "test");
        TruthOpposites.dissolve(p, sl, Pair.ORDER_DISORDER);
        h.assertTrue(!Disordered.isDisordered(husk) && !Disordered.apply(husk, p, 200, "test"), "No disorder where there is no order");
        TruthOpposites.clear();

        ServerPlayer god = player(h, 0);
        god.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 400));
        h.assertTrue(SequenceGap.sequenceOf(god) == 0, "It stands above");
        TruthOpposites.profane(p, sl, god);
        h.assertTrue(SequenceGap.sequenceOf(god) == 2 && !SequenceGap.stronger(god, p) && !god.hasEffect(MobEffects.RESISTANCE), "Profaned: no higher than you, no blessing");
    }

    private static void sentences(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        ServerLevel sl = h.getLevel();
        Husk husk = husk(h, 1.5, 2.5);
        Wolf wolf = wolf(h, p);
        p.setHealth(6);
        TruthSentences.write(p, sl, Subject.FALLING, Predicate.HEALING);
        p.invulnerableTime = 0;
        p.hurtServer(sl, sl.damageSources().fall(), 5);
        h.assertTrue(p.getHealth() > 10, "Falling counts as healing, for the writer too: " + p.getHealth());
        TruthSentences.write(p, sl, Subject.FIRE, Predicate.HEALING);
        p.setHealth(6);
        p.invulnerableTime = 0;
        for (int i = 0; i < 8; i++) p.hurtServer(sl, sl.damageSources().lava(), 4);                    // lava burns every tick
        h.assertTrue(p.getHealth() == 10, "Fire counts as healing, and not only its first tick: " + p.getHealth());
        TruthSentences.write(p, sl, Subject.RUNNING, Predicate.SILENCE);
        h.assertTrue(TruthSentences.happens(husk, Subject.RUNNING, 1) && AbilityLock.isLocked(husk) && !Root.has(husk, RootRestriction.ATTACK), "Without abilities, not without hands");
        AbilityLock.lift(husk);
        h.assertTrue(!TruthSentences.runs(p, 4.3), "Walking is not running");
        p.setSprinting(true);
        h.assertTrue(TruthSentences.runs(p, 5.6), "Sprinting is");
        p.setSprinting(false);
        TruthSentences.write(p, sl, Subject.HEALING, Predicate.WOUND);
        h.assertTrue(TruthSentences.written(p).size() == 1, "One sentence at Sequence 1");
        husk.setHealth(50);
        husk.heal(10);
        h.assertTrue(husk.getHealth() < 50, "Healing counts as a wound: " + husk.getHealth());
        TruthSentences.write(p, sl, Subject.BEING_STRUCK, Predicate.CRIME);
        float before = husk.getHealth();
        strike(husk, wolf, 5);
        h.assertTrue(husk.getHealth() == before && Crimes.isGuilty(husk), "Being struck counts as a crime");
        TruthSentences.write(p, sl, Subject.CASTING, Predicate.SILENCE);
        h.assertTrue(TruthSentences.happens(p, Subject.CASTING, 1) && Silence.isSilenced(p), "Casting counts as silence");
        Silence.lift(p);
        SoulCore.setSequence(p, 0);
        TruthSentences.clear();
        for (Subject subject : Subject.values()) for (Predicate predicate : Predicate.values()) {      // every sentence there is, on both
            if (!TruthSentences.sayable(subject, predicate)) continue;
            TruthSentences.write(p, sl, subject, predicate);
            h.assertTrue(TruthSentences.written(p).size() <= 3, "Three at once for the Chaos Mist");
            p.setHealth(20);
            husk.setHealth(50);
            h.assertTrue(TruthSentences.happens(husk, subject, 1) && TruthSentences.happens(p, subject, 1), subject.title + " counts as " + predicate.title);
            Root.remove(p);
            Silence.lift(p);
        }
        h.assertTrue(!TruthSentences.sayable(Subject.HEALING, Predicate.HEALING), "Healing is healing");
    }

    private static void flaws(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        ServerLevel sl = h.getLevel();
        Husk husk = husk(h, 1.5, 2.5);
        Husk other = husk(h, 2.5, 2.5);
        h.assertTrue(TruthFlaws.of(husk) == TruthFlaws.of(husk), "A flaw is for life");
        for (TruthFlaws.Flaw flaw : TruthFlaws.Flaw.values()) {
            TruthFlaws.strike(p, sl, husk, flaw);
            h.assertTrue(TruthFlaws.ruling(husk) == flaw, flaw.title);
        }
        TruthFlaws.strike(p, sl, husk, TruthFlaws.Flaw.PRIDE);
        husk.setHealth(100);
        other.setHealth(100);
        strike(husk, p, 10);
        strike(other, p, 10);
        h.assertTrue(100 - husk.getHealth() > (100 - other.getHealth()) * 1.3f, "Pride is hurt more");
        TruthFlaws.strike(p, sl, husk, TruthFlaws.Flaw.ENVY);
        h.assertTrue(net.lukario.circleofinevitability.status.Taunt.targetOf(husk) == other, "Envy turns on its own");
        Crimes.commit(husk, Crimes.Crime.ARSON);
        h.assertTrue(TruthFlaws.lastDeed(p, husk) == Crimes.Crime.ARSON, "What it did is its crime");
        TruthFlaws.judge(p, sl, husk);
        h.assertTrue(!Crimes.isOpen(husk, Crimes.Crime.ARSON, p), "It has answered for it");
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        h.assertTrue(Truth.TRUTH_AND_CHAOS.cast(p, Truth.TRUTH_AND_CHAOS.entry("the_flaw_in_everyone"), true) == AbilityWheel.Result.DONE, "Cast");
    }

    private static void uncertain(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        ServerLevel sl = h.getLevel();
        Husk husk = husk(h, 1.5, 2.5);
        Wolf wolf = wolf(h, p);
        wolf.setHealth(wolf.getMaxHealth());
        TruthUncertain.noteBlow(wolf, husk, 3);
        wolf.setHealth(wolf.getMaxHealth() - 3);
        wolf.addEffect(new MobEffectInstance(MobEffects.WITHER, 400));
        var questions = TruthUncertain.questions(p, sl);
        var blow = questions.stream().filter(q -> q.kind() == TruthUncertain.Kind.BLOW).findFirst().orElse(null);
        h.assertTrue(blow != null && blow.chance() == 1, "A blow on your own is asked with certainty");
        h.assertTrue(TruthUncertain.ask(p, blow, 0.99) && wolf.getHealth() == wolf.getMaxHealth() && !wolf.hasEffect(MobEffects.WITHER), "It never landed");
        h.assertTrue(TruthUncertain.questions(p, sl).stream().noneMatch(q -> q.kind() == TruthUncertain.Kind.BLOW), "Each thing is asked once");

        java.util.UUID id = wolf.getUUID();
        TruthUncertain.noteDeath(wolf);
        wolf.discard();
        var death = TruthUncertain.questions(p, sl).stream().filter(q -> q.kind() == TruthUncertain.Kind.DEATH).findFirst().orElse(null);
        h.assertTrue(death != null && TruthUncertain.ask(p, death, 0.5), "A death is undone");
        Wolf back = sl.getEntitiesOfClass(Wolf.class, p.getBoundingBox().inflate(4)).stream().filter(Wolf::isAlive).findFirst().orElse(null);
        h.assertTrue(back != null && back.isOwnedBy(p) && Math.abs(back.getHealth() - back.getMaxHealth() / 2) < 0.6f, "It stands up at half health, still yours");
        back.discard();

        Root.apply(p, 200, RootRestriction.MOVE);
        var word = TruthUncertain.questions(p, sl).stream().filter(q -> q.kind() == TruthUncertain.Kind.WORD).findFirst().orElse(null);
        h.assertTrue(word != null && TruthUncertain.ask(p, word, 0) && !Root.isRooted(p), "The word was never said");

        Vec3 stood = husk.position();
        TruthUncertain.secondTick(p, sl);
        husk.setPos(stood.add(0, 0, 14));
        h.assertTrue(TruthUncertain.leftFrom(p, husk) != null, "It got away");
        var move = TruthUncertain.questions(p, sl).stream().filter(q -> q.kind() == TruthUncertain.Kind.MOVE && q.against() == husk).findFirst().orElse(null);
        h.assertTrue(move != null && move.chance() > 0.5, "Better than even against the lesser");
        h.assertTrue(!TruthUncertain.ask(p, move, 0.999) && husk.position().distanceTo(stood) > 10, "The coin can fall the other way");
        h.assertTrue(TruthUncertain.questions(p, sl).stream().noneMatch(q -> q.kind() == TruthUncertain.Kind.MOVE && q.against() == husk), "And no second toss for it");
        husk.setPos(stood);
        TruthUncertain.secondTick(p, sl);
        husk.setPos(stood.add(0, 0, 14));
        move = TruthUncertain.questions(p, sl).stream().filter(q -> q.kind() == TruthUncertain.Kind.MOVE && q.against() == husk).findFirst().orElse(null);
        h.assertTrue(move != null && TruthUncertain.ask(p, move, 0) && husk.position().distanceTo(stood) < 0.1, "It is still where it was");

        Timers.kept(p).start("truth_not_dead", 0);
        p.setHealth(0.5f);
        h.assertTrue(TruthUncertain.diedNot(p, sl.damageSources().magic(), 0.1f) && p.getHealth() > 1, "It did not die");
        h.assertTrue(!TruthUncertain.diedNot(p, sl.damageSources().magic(), 0.1f), "Not twice in ten minutes");
        var kept = p.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
        p.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, new net.minecraft.nbt.CompoundTag());
        h.assertTrue(!kept.isEmpty(), "The wait outlives a death");
    }

    private static TruthUncertain.Question about(ServerPlayer p, TruthUncertain.Kind kind) {
        return TruthUncertain.questions(p, (ServerLevel) p.level()).stream().filter(q -> q.kind() == kind).findFirst().orElse(null);
    }

    private static int lying(ServerPlayer p, net.minecraft.world.item.Item item) {
        return p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(6), i -> i.isAlive() && i.getItem().is(item)).stream().mapToInt(i -> i.getItem().getCount()).sum();
    }

    /** What a death let fall and the body that stands up again are never both there. */
    private static void deaths(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        ServerLevel sl = h.getLevel();
        for (boolean taken : new boolean[]{false, true}) {
            Donkey donkey = h.spawnWithNoFreeWill(EntityTypes.DONKEY, new Vec3(0.5, 1, 1.5));
            donkey.tameWithName(p);
            donkey.getSlot(499).set(new ItemStack(Items.CHEST));
            donkey.getSlot(500).set(new ItemStack(Items.DIAMOND, 5));
            donkey.getSlot(501).set(new ItemStack(Items.EMERALD, 7));
            donkey.addEffect(new MobEffectInstance(MobEffects.WITHER, 400));
            strike(donkey, husk(h, 1.5, 2.5), 1000);
            h.assertTrue(!donkey.isAlive() && lying(p, Items.DIAMOND) == 5, "It died, and its bags fell open");
            if (taken) p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(6), i -> i.getItem().is(Items.EMERALD)).forEach(ItemEntity::discard);
            var death = about(p, TruthUncertain.Kind.DEATH);
            h.assertTrue(death != null && TruthUncertain.ask(p, death, 0), "It did not die");
            Donkey back = sl.getEntitiesOfClass(Donkey.class, p.getBoundingBox().inflate(6), Donkey::isAlive).getFirst();
            int carried = back.getSlot(500) == null ? 0 : back.getSlot(500).get().getCount();
            h.assertTrue(carried + lying(p, Items.DIAMOND) == 5 && carried == (taken ? 0 : 5) && back.hasChest() != taken, "Five diamonds before, five after: " + carried + " and " + lying(p, Items.DIAMOND));
            h.assertTrue(!back.hasEffect(MobEffects.WITHER), "What killed it is gone");
            back.discard();

            SoulCore.setSpiritualityQuietly(p, 100000);
            Spells.paySpirituality(p, TruthUncertain.COST);
            h.assertTrue(!TruthUncertain.ask(p, death, 0) && SoulCore.getSpirituality(p) == Math.min(100000, Spells.maxSpiritualityOf(p)), "A question that comes too late costs nothing: " + SoulCore.getSpirituality(p));
            sl.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(6)).forEach(ItemEntity::discard);
        }

        LivingEntity hired = net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs.summon(sl, EntityTypes.WOLF, h.absoluteVec(new Vec3(0.5, 1, 1.5)), "Red Priest", 7);
        if (hired instanceof Wolf wolf) {
            wolf.tame(p);
            strike(wolf, husk(h, 1.5, 2.5), 10000);
            var item = net.lukario.circleofinevitability.item.ModItems.BEYONDER_CHARACTERISTIC.get();
            h.assertTrue(!wolf.isAlive() && lying(p, item) == 1, "Its characteristic fell");
            h.assertTrue(TruthUncertain.ask(p, about(p, TruthUncertain.Kind.DEATH), 0), "It did not");
            Wolf back = sl.getEntitiesOfClass(Wolf.class, p.getBoundingBox().inflate(6), Wolf::isAlive).getFirst();
            h.assertTrue(lying(p, item) == 0 && net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs.sequence(back) == 7, "It is in the body again, and only there");
            back.discard();
        }

        Vec3 fell = p.position();
        TruthUncertain.noteDeath(p);
        p.setPos(fell.add(0, 0, 80));
        var own = about(p, TruthUncertain.Kind.DEATH);
        h.assertTrue(own != null && own.title().equals("You died") && TruthUncertain.ask(p, own, 0) && p.position().distanceTo(fell) < 2, "Your own death, wherever you woke up");
    }

    private static TruthUncertain.Question laidDown(ServerPlayer p, LivingEntity by) {
        return TruthUncertain.questions(p, (ServerLevel) p.level()).stream().filter(q -> q.kind() == TruthUncertain.Kind.WORD && q.against() == by).findFirst().orElse(null);
    }

    /** One toss for one thing. */
    private static void coins(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        ServerLevel sl = h.getLevel();
        Husk husk = husk(h, 1.5, 2.5);
        Zone.at(husk.position(), 5).lasts(200).open(husk, sl, "truth_test");
        try {
            var word = laidDown(p, husk);
            h.assertTrue(word != null && !TruthUncertain.ask(p, word, 0.999) && Zone.isOpen(husk, "truth_test"), "The coin says it was spoken");
            h.assertTrue(laidDown(p, husk) == null, "It is not asked again");
            Zone.at(husk.position(), 5).lasts(200).open(husk, sl, "truth_test_2");
            word = laidDown(p, husk);
            h.assertTrue(word != null && TruthUncertain.ask(p, word, 0) && !Zone.isOpen(husk, "truth_test_2") && Zone.isOpen(husk, "truth_test"), "A new one is another question");
        } finally {
            Zone.close(husk, "truth_test");
            Zone.close(husk, "truth_test_2");
        }
        husk.getPersistentData().putString("eternal_aeon_end_named", java.util.UUID.randomUUID().toString());
        husk.getPersistentData().putLong("eternal_aeon_end_until", sl.getGameTime() + 100);
        var end = about(p, TruthUncertain.Kind.END);
        h.assertTrue(end != null && !TruthUncertain.ask(p, end, 0.999) && about(p, TruthUncertain.Kind.END) == null, "One toss for an end");
        husk.getPersistentData().putLong("eternal_aeon_end_until", sl.getGameTime() - 1);
        h.assertTrue(about(p, TruthUncertain.Kind.END) == null, "An end that never came is over");
    }

    private static void mist(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        ServerLevel sl = h.getLevel();
        Husk husk = husk(h, 1.5, 2.5);
        Husk other = husk(h, 2.5, 2.5);
        Wolf wolf = wolf(h, p);
        h.assertTrue(TruthUncertain.fate(0.1f) == TruthUncertain.Fate.HAPPENS && TruthUncertain.fate(0.5f) == TruthUncertain.Fate.ELSEWHERE
                && TruthUncertain.fate(0.9f) == TruthUncertain.Fate.NEVER, "Three fates");
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        var entry = Truth.TRUTH_AND_CHAOS.entry("chaos_mist");
        h.assertTrue(Truth.TRUTH_AND_CHAOS.cast(p, entry, true) == AbilityWheel.Result.DONE && TruthUncertain.hasFog(p), "The mist rises");
        int landed = 0, elsewhere = 0;
        for (int i = 0; i < 200; i++) {
            wolf.setHealth(wolf.getMaxHealth());
            other.setHealth(100);
            strike(wolf, husk, 2);
            if (wolf.getHealth() < wolf.getMaxHealth()) landed++;
            if (other.getHealth() < 100) elsewhere++;
            other.invulnerableTime = 0;
        }
        h.assertTrue(landed > 45 && landed < 115 && elsewhere > 30 && elsewhere < 95, "Of 200 blows " + landed + " landed and " + elsewhere + " went elsewhere");
        int found = 0;
        for (int i = 0; i < 200; i++) {
            p.setHealth(20);
            strike(p, husk, 2);
            if (p.getHealth() < 20) found++;
        }
        h.assertTrue(found > 25 && found < 95, "Few of them find you: " + found);
        h.assertTrue(TruthUncertain.blurred("a long message in the fog", sl.getRandom()).contains("."), "Words blur");
        husk.setHealth(20);
        other.setHealth(100);
        p.setHealth(5);
        h.assertTrue(TruthUncertain.settle(p, sl, TruthUncertain.OUTCOMES.get(3)) && !husk.isAlive() && other.isAlive(), "The weak were already dead");
        h.assertTrue(!TruthUncertain.hasFog(p), "Settling ends it");
        for (var outcome : TruthUncertain.OUTCOMES) {
            TruthUncertain.chaosMist(p, sl);
            h.assertTrue(TruthUncertain.settle(p, sl, outcome), outcome.title());
        }
        h.assertTrue(p.getHealth() == p.getMaxHealth(), "Never hurt");
    }

    private static void greatForm(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        ServerLevel sl = h.getLevel();
        Husk husk = husk(h, 1.5, 2.5);
        h.assertTrue(TruthForm.mythicalForm(p, sl) == AbilityWheel.Result.DONE && TruthForm.isGreat(p) && !TruthForm.isMist(p) && Flight.has(p) && p.getAbilities().getFlyingSpeed() < 0.05f, "The great fog flies");
        TruthForm.disorder(p, husk);
        h.assertTrue(Disordered.isDisordered(husk), "Inside is disorder");
        TruthForm.stared(p, husk);
        int corruption = SoulCore.getCorruption(p);
        Form.end(p);
        h.assertTrue(!Flight.has(p) && p.getAbilities().getFlyingSpeed() == 0.05f && SoulCore.getCorruption(p) == corruption + TruthForm.CORRUPTION, "It has its price");
        SoulCore.setSequence(p, 0);
        p.removeAllEffects();
        TruthForm.mythicalForm(p, sl);
        h.assertTrue(TruthForm.isMist(p), "The Chaos Mist itself");
        corruption = SoulCore.getCorruption(p);
        Form.end(p);
        h.assertTrue(SoulCore.getCorruption(p) == corruption && !p.hasEffect(MobEffects.WEAKNESS), "And no price");
    }

    private static void trader(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        Husk husk = husk(h, 1.5, 2.5);
        var offers = TruthTrader.offers(husk);
        h.assertTrue(offers.size() == 3 && new HashSet<>(offers).size() == 3 && offers.equals(TruthTrader.offers(husk)), "Three offers, the same all day");
        h.assertTrue(TruthTrader.isCalm(husk, p), "Calm");
        int[] given = {0};
        var free = new TruthNightMarket.Trade("coin", "Test", "nothing", "", player -> true, (player, sl) -> given[0]++);
        h.assertTrue(TruthTrader.buy(p, husk, free) && !TruthTrader.buy(p, husk, free) && given[0] == 1, "One of each");
        net.lukario.circleofinevitability.combat.Provoked.by(husk, p);
        h.assertTrue(!TruthTrader.isCalm(husk, p), "Not after a blow");

        // A Cut of Everything: a tenth of what heals near you, and nobody loses by it
        SoulCore.setSequence(p, 2);
        p.setHealth(5);
        husk.setHealth(20);
        husk.heal(20);
        h.assertTrue(husk.getHealth() == 40 && p.getHealth() > 6.5f && p.getHealth() < 8, "A cut of the healing: " + p.getHealth());
        SoulCore.setSequence(p, 1);
        h.assertTrue(!Spells.isEvil(p), "Neither good nor evil");
    }

    private static void guide(GameTestHelper h) {
        AbilityGuide guide = AbilityGuide.PATHWAYS.get(Truth.PATHWAY).get();
        Set<String> names = new HashSet<>();
        for (var card : guide.cards()) names.add(card.name());
        for (AbilityWheel wheel : Truth.WHEELS) for (var entry : wheel.entries()) h.assertTrue(names.contains(entry.name()), "A card for " + entry.name());
        for (var card : guide.cards()) h.assertTrue(TruthGuide.class.getResource("/assets/circle_of_inevitability/textures/gui/" + card.icon() + ".png") != null, "Icon " + card.icon());
        for (Subject s : Subject.values()) h.assertTrue(TruthGuide.class.getResource("/assets/circle_of_inevitability/textures/gui/" + s.icon + ".png") != null, "Icon " + s.icon);
        for (Predicate s : Predicate.values()) h.assertTrue(TruthGuide.class.getResource("/assets/circle_of_inevitability/textures/gui/" + s.icon() + ".png") != null, "Icon " + s.icon());
    }
}
