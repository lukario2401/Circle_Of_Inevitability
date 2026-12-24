package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.combat.HalfWay;
import net.lukario.circleofinevitability.combat.PlainField;
import net.lukario.circleofinevitability.combat.Riddle;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.combat.Voice;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Disbelief;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Owed;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Statue;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Tempo;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Key 6, Philosophy: The Question, the doctrines, the helpers they stand on (Riddle, Statue, Disbelief, PlainField, HalfWay, Owed), and the
 * mob kit of the key. Run: ./gradlew runGameTestServer -PonlyTests=everlasting_*
 */
public final class EverlastingPhilosophyGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("everlasting_questions", () -> EverlastingPhilosophyGameTests::questions);
        FUNCTIONS.register("everlasting_question_shaken", () -> EverlastingPhilosophyGameTests::shaken);
        FUNCTIONS.register("everlasting_question_fates", () -> EverlastingPhilosophyGameTests::fates);
        FUNCTIONS.register("everlasting_question_answered", () -> EverlastingPhilosophyGameTests::answered);
        FUNCTIONS.register("everlasting_i_think", () -> EverlastingPhilosophyGameTests::iThink);
        FUNCTIONS.register("everlasting_only_a_thought", () -> EverlastingPhilosophyGameTests::onlyAThought);
        FUNCTIONS.register("everlasting_materialism", () -> EverlastingPhilosophyGameTests::materialism);
        FUNCTIONS.register("everlasting_zenos_paradox", () -> EverlastingPhilosophyGameTests::zenosParadox);
        FUNCTIONS.register("everlasting_stoicism", () -> EverlastingPhilosophyGameTests::stoicism);
        FUNCTIONS.register("everlasting_nihilism", () -> EverlastingPhilosophyGameTests::nihilism);
        FUNCTIONS.register("everlasting_mob_philosophy", () -> EverlastingPhilosophyGameTests::mobPhilosophy);
    }

    private EverlastingPhilosophyGameTests() {}

    // =========================
    // Who is in them
    // =========================

    private static ServerPlayer player(GameTestHelper h, int sequence) { return EverlastingOratoryGameTests.player(h, sequence); }

    private static Mob vindicator(GameTestHelper h, double x, double z, float health) { return EverlastingOratoryGameTests.mob(h, EntityTypes.VINDICATOR, x, z, health); }

    private static AbilityWheel.Result cast(ServerPlayer p, String key) {
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        return Everlasting.PHILOSOPHY.cast(p, Everlasting.PHILOSOPHY.entry(key), true);
    }

    private static void face(ServerPlayer p, LivingEntity at) { p.lookAt(EntityAnchorArgument.Anchor.EYES, at.getEyePosition()); }

    /** An ordinary blow. */
    private static void blow(LivingEntity from, LivingEntity at, float damage) {
        at.invulnerableTime = 0;
        at.hurt(from.damageSources().mobAttack(from), damage);
    }

    // =========================
    // The Question
    // =========================

    /** Every question fits the screen and carries each fate once. */
    private static void questions(GameTestHelper h) {
        h.assertTrue(Questions.ALL.size() >= 12, "Enough to ask");
        for (Questions.Question question : Questions.ALL) {
            Set<Questions.Fate> fates = new HashSet<>();
            h.assertTrue(question.text().length() < 65, "Too long: " + question.text());
            for (Questions.Answer answer : question.answers()) {
                fates.add(answer.fate());
                h.assertTrue(answer.text().length() < 25, "Too long: " + answer.text());
            }
            h.assertTrue(question.answers().size() == 3 && fates.size() == 3, "All three fates: " + question.text());
        }
        h.succeed();
    }

    /** Who is drawn in, for how long, and what a blow does. */
    private static void shaken(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, Everlasting.PHILOSOPHER);
        Mob target = vindicator(h, 1.5, 2.5, 100), listener = vindicator(h, 0.5, 2.5, 100), deaf = vindicator(h, 2.5, 2.5, 100);
        Resonance.set(p, target, 50);
        Resonance.set(p, listener, 80);
        face(p, target);
        h.assertTrue(cast(p, "the_question") == AbilityWheel.Result.DONE, "It is asked");
        h.assertTrue(EverlastingQuestion.isThinking(target) && EverlastingQuestion.isThinking(listener) && !EverlastingQuestion.isThinking(deaf), "The target and who listens");
        h.assertTrue(Statue.ticksLeft(target, EverlastingQuestion.THINKING) == 120, "6 seconds at 50: " + Statue.ticksLeft(target, EverlastingQuestion.THINKING));
        h.assertTrue(Root.has(target, RootRestriction.ATTACK) && Root.has(target, RootRestriction.ABILITIES), "It does nothing");
        h.assertTrue(EverlastingRavings.of(p) == EverlastingQuestion.QUESTION_RAVINGS, "10 Ravings: " + EverlastingRavings.of(p));
        int before = Statue.ticksLeft(listener, EverlastingQuestion.THINKING);
        Spells.strike(p, target, 2);
        Spells.strike(p, listener, 2);
        h.assertTrue(Statue.ticksLeft(target, EverlastingQuestion.THINKING) == 110, "Half a second off");
        h.assertTrue(Statue.ticksLeft(listener, EverlastingQuestion.THINKING) == before, "Not for the Convinced");
        for (int i = 0; i < 11; i++) Spells.strike(p, target, 1);
        h.assertFalse(EverlastingQuestion.isThinking(target) || Statue.isHeld(target), "Shaken awake");
        h.assertTrue(cast(p, "the_question") == AbilityWheel.Result.REFUSED, "Not again at once");
        EverlastingQuestion.ask(p, sl, deaf);
        h.assertTrue(EverlastingQuestion.isThinking(deaf), "The one who was aimed at needs no Resonance");
        Everlasting.clearState(p);
        h.assertFalse(EverlastingQuestion.isThinking(deaf) || EverlastingQuestion.isThinking(listener), "Without the asker it is over");
        h.succeed();
    }

    /** Stone, madness, loss. And the Convinced come to one of them by themselves. */
    private static void fates(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, Everlasting.PHILOSOPHER);
        Mob stone = vindicator(h, 0.5, 2.5, 100), mad = vindicator(h, 1.5, 2.5, 100), lost = vindicator(h, 2.5, 2.5, 100), boss = vindicator(h, 2.5, 1.5, 1000);
        EverlastingQuestion.meets(sl, p, stone, Questions.Fate.STONE, true);
        h.assertTrue(Statue.ticksLeft(stone, EverlastingQuestion.STONE) == EverlastingQuestion.STONE_TICKS, "12 seconds of stone");
        blow(mad, stone, 20);
        h.assertTrue(TestKit.near(stone.getHealth(), 85, 0.5), "A quarter less: " + stone.getHealth());
        EverlastingQuestion.meets(sl, p, mad, Questions.Fate.MADNESS, true);
        h.assertTrue(EverlastingQuestion.isMad(mad) && Taunt.isTaunted(mad), "It goes for its own kin");
        EverlastingQuestion.meets(sl, p, lost, Questions.Fate.LOSS, true);
        h.assertTrue(TestKit.near(lost.getHealth(), 70, 0.5), "30% of its health: " + lost.getHealth());
        EverlastingQuestion.meets(sl, p, boss, Questions.Fate.LOSS, true);
        h.assertTrue(TestKit.near(boss.getHealth(), 920, 1), "8% of a boss: " + boss.getHealth());
        lost.setHealth(30);
        EverlastingQuestion.meets(sl, p, lost, Questions.Fate.LOSS, true);
        h.assertFalse(lost.isAlive(), "Under 35% it dies");
        Mob convinced = vindicator(h, 1.5, 0.5, 100);
        Resonance.set(p, convinced, 80);
        h.assertTrue(EverlastingQuestion.ask(p, sl, convinced) >= 1, "Asked");
        h.runAfterDelay(EverlastingQuestion.length(80) + 4, () -> {
            h.assertFalse(EverlastingQuestion.isThinking(convinced), "Awake");
            h.assertTrue(convinced.getHealth() < 100 || EverlastingQuestion.isMad(convinced) || Statue.isHeld(convinced, EverlastingQuestion.STONE), "It has come to an answer");
            h.succeed();
        });
    }

    /** A player answers, and pays the small price. */
    private static void answered(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, Everlasting.PHILOSOPHER), other = TestKit.player(h).namePrefix("asked-").at(1.5, 1, 2.5).spawn();
        other.getAbilities().invulnerable = false;
        other.setHealth(other.getMaxHealth());
        float full = other.getHealth();
        h.assertTrue(EverlastingQuestion.ask(p, sl, other) == 1 && Riddle.isAsked(other) && Statue.isHeld(other, EverlastingQuestion.THINKING), "They read it");
        Questions.Question question = EverlastingQuestion.questionOf(other);
        for (int i = 0; i < 3; i++) if (question.answers().get(i).fate() == Questions.Fate.LOSS) {
            Riddle.answer(other, i);
            break;
        }
        h.assertFalse(Riddle.isAsked(other) || Statue.isHeld(other), "Free");
        h.assertTrue(TestKit.near(other.getHealth(), full * 0.9, 0.1), "It cost a tenth: " + other.getHealth() + " of " + full);
        EverlastingQuestion.meets(sl, p, other, Questions.Fate.STONE, false);
        h.assertTrue(Statue.ticksLeft(other, EverlastingQuestion.STONE) == EverlastingQuestion.SMALL_STONE, "Or 2 seconds of stone");
        EverlastingQuestion.meets(sl, p, other, Questions.Fate.MADNESS, false);
        h.assertTrue(EverlastingQuestion.isMad(other), "Or 3 of madness");
        AtomicInteger said = new AtomicInteger(7);
        h.assertTrue(Riddle.ask(other, "Well?", List.of(new Riddle.Answer("everlasting/sigil_lead", "Yes", "")), 100, said::set), "Another riddle");
        h.assertFalse(Riddle.ask(other, "And?", List.of(new Riddle.Answer("everlasting/sigil_lead", "No", "")), 100, said::set), "One at a time");
        Riddle.withdraw(other);
        h.assertTrue(said.get() == Riddle.NONE && !Riddle.isAsked(other), "Taken back");
        Everlasting.clearState(other);
        Statue.releaseAll(other);
        h.succeed();
    }

    // =========================
    // The doctrines
    // =========================

    /** A body that speaks, that they trade places with, and that dies for them. */
    private static void iThink(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, Everlasting.MESSENGER);
        Vec3 here = p.position(), there = h.absoluteVec(new Vec3(1.5, 1, 2.5));
        Mob body = EverlastingPhilosophy.think(p, sl, there);
        h.assertTrue(body != null && Voice.isMouthpiece(body, p) && EverlastingPhilosophy.bodies(p).size() == 1, "It is there and speaks");
        h.assertTrue(TestKit.near(body.getMaxHealth(), 46, 0.1), "40 health and 15%: " + body.getMaxHealth());
        face(p, body);
        h.assertTrue(cast(p, "i_think") == AbilityWheel.Result.FREE, "Looked at: they trade places");
        h.assertTrue(p.position().distanceTo(there) < 0.1 && body.position().distanceTo(here) < 0.1, "Which was the thought");
        p.setHealth(p.getMaxHealth());
        p.getAbilities().invulnerable = false;
        p.hurt(p.damageSources().magic(), 100000);
        h.assertTrue(p.isAlive() && p.getHealth() >= p.getMaxHealth() * EverlastingPhilosophy.KEPT_HEALTH, "It died for them: " + p.getHealth());
        h.assertTrue(!body.isAlive() && EverlastingPhilosophy.bodies(p).isEmpty() && p.position().distanceTo(here) < 0.1, "They are where it stood");
        h.assertTrue(cast(p, "i_think") == AbilityWheel.Result.REFUSED, "Not another one at once");
        h.succeed();
    }

    /** It fades, it is believed in, and it was never there. */
    private static void onlyAThought(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.PHILOSOPHER);
        Mob target = vindicator(h, 1.5, 2.5, 100), ally = vindicator(h, 0.5, 2.5, 100), cow = EverlastingOratoryGameTests.mob(h, EntityTypes.COW, 2.5, 2.5, 100);
        face(p, target);
        h.assertTrue(cast(p, "only_a_thought") == AbilityWheel.Result.REFUSED, "Not Moved");
        Resonance.set(p, target, 50);
        h.assertTrue(cast(p, "only_a_thought") == AbilityWheel.Result.DONE && Disbelief.isDoubting(target), "It doubts");
        blow(target, cow, 10);
        h.assertTrue(TestKit.near(cow.getHealth(), 96, 0.2), "60% weaker: " + cow.getHealth());
        cow.discard();
        h.assertTrue(Disbelief.believersIn(target, EverlastingPhilosophy.BELIEVERS).contains(ally), "Its ally believes in it");
        h.runAfterDelay(22, () -> {
            h.assertTrue(TestKit.near(target.getHealth(), 98.5, 0.2), "Half of 3%: " + target.getHealth());
            ally.discard();
            target.setHealth(16);
        });
        h.runAfterDelay(44, () -> {
            h.assertTrue(!target.isAlive() && !Disbelief.isDoubting(target), "It was never there: " + target.getHealth());
            h.succeed();
        });
    }

    /** Powers fail, steel does not, and Ravings fall silent. */
    private static void materialism(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, Everlasting.PHILOSOPHER);
        Mob target = vindicator(h, 1.5, 2.5, 100), other = vindicator(h, 2.5, 2.5, 100);
        EverlastingRavings.add(p, 60);
        h.assertTrue(cast(p, "materialism") == AbilityWheel.Result.DONE && PlainField.isIn(target) && PlainField.ticksLeft(p, EverlastingPhilosophy.MATTER) == 240, "Only matter counts");
        h.assertTrue(EverlastingRavings.of(p) == 10, "50 Ravings gone: " + EverlastingRavings.of(p));
        Spells.strike(p, target, 10);
        h.assertTrue(TestKit.near(target.getHealth(), 97, 0.2), "70% less of an ability: " + target.getHealth());
        blow(target, other, 10);
        h.assertTrue(TestKit.near(other.getHealth(), 87.5, 0.2), "A quarter more of a blow: " + other.getHealth());
        h.assertTrue(Root.has(target, RootRestriction.TELEPORT), "Nobody blinks away");
        PlainField.close(p, EverlastingPhilosophy.MATTER);
        h.assertFalse(PlainField.covers(sl, target.position()), "Over");
        SoulCore.setSequence(p, Everlasting.ATTENDANT);
        h.assertTrue(cast(p, "materialism") == AbilityWheel.Result.DONE && PlainField.ticksLeft(p, EverlastingPhilosophy.MATTER) == EverlastingPhilosophy.MATTER_BRIEF, "It will not have an Attendant");
        h.assertFalse(EverlastingPhilosophy.materialismDescription(p).equals(EverlastingPhilosophy.materialismDescription(null)), "And says so");
        h.succeed();
    }

    /** No blow of an enemy arrives, until they strike it. (Nothing a mob does hurts a player in a peaceful world, so a mob is the caster here.) */
    private static void zenosParadox(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.PHILOSOPHER);
        h.assertTrue(cast(p, "zenos_paradox") == AbilityWheel.Result.DONE && HalfWay.of(p) != null, "Half the way");
        Everlasting.clearState(p);
        h.assertTrue(HalfWay.of(p) == null, "Over");
        Mob enemy = vindicator(h, 2.5, 2.5, 100), caster = EverlastingOratoryGameTests.beyonder(h, Everlasting.PHILOSOPHER, enemy);
        h.assertTrue(EverlastingPhilosophy.halfWay(caster, h.getLevel(), 100), "A mob can do it too");
        caster.setHealth(caster.getMaxHealth());
        blow(enemy, caster, 10);
        h.assertTrue(caster.getHealth() == caster.getMaxHealth(), "It never lands: " + caster.getHealth());
        h.runAfterDelay(3, () -> {
            caster.setHealth(caster.getMaxHealth());
            h.assertTrue(HalfWay.isHeld(enemy) && Tempo.of(enemy) < 0.5, "It crawls: " + Tempo.of(enemy));
            Spells.strike(enemy, caster, 10);
            h.assertTrue(caster.getHealth() < caster.getMaxHealth(), "An ability needs no way");
            caster.setHealth(caster.getMaxHealth());
            Spells.strike(caster, enemy, 1);
            h.assertTrue(HalfWay.of(caster).hasArrived(enemy) && !HalfWay.isHeld(enemy), "Struck: it has arrived");
            blow(enemy, caster, 10);
            h.assertTrue(caster.getHealth() < caster.getMaxHealth(), "And so do its blows");
            HalfWay.stop(caster);
            h.succeed();
        });
    }

    /** Nothing hurts, then half of it does, but never to death. */
    private static void stoicism(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, Everlasting.PHILOSOPHER);
        Mob friend = EverlastingOratoryGameTests.wolf(h, p, 1.5, 2.5), enemy = vindicator(h, 2.5, 2.5, 100);
        EverlastingRavings.add(p, 40);
        face(p, friend);
        h.assertTrue(cast(p, "stoicism") == AbilityWheel.Result.DONE && Owed.isKept(friend, EverlastingPhilosophy.STOIC), "The friend they look at");
        h.assertTrue(EverlastingRavings.of(p) == 10, "30 Ravings gone: " + EverlastingRavings.of(p));
        blow(enemy, friend, 60);
        h.assertTrue(friend.getHealth() == 40 && Owed.of(friend) > 40, "Noted: " + Owed.of(friend));
        h.assertFalse(Fear.apply(friend, enemy, 60), "No fear");
        Root.apply(friend, 60, RootRestriction.ATTACK, RootRestriction.MOVE);
        h.assertTrue(!Root.has(friend, RootRestriction.ATTACK) && Root.has(friend, RootRestriction.MOVE), "No stun, but feet can be held");
        h.assertFalse(EverlastingPhilosophy.bear(p, sl, friend), "One at a time");
        friend.setHealth(6);
        float noted = Owed.of(friend);
        Owed.callIn(friend);
        h.assertTrue(Owed.isPaying(friend) && TestKit.near(Owed.of(friend), noted / 2, 0.1), "Half comes due");
        h.runAfterDelay(65, () -> {
            h.assertTrue(friend.isAlive() && friend.getHealth() >= 1 && friend.getHealth() <= 2, "It stops at the last half heart: " + friend.getHealth());
            Owed.forgive(friend);
            h.succeed();
        });
    }

    /** What they were blessed with is gone, and nothing heals them. */
    private static void nihilism(GameTestHelper h) {
        ServerPlayer p = player(h, Everlasting.PHILOSOPHER);
        h.assertTrue(cast(p, "nihilism") == AbilityWheel.Result.REFUSED, "Nobody hears it");
        Mob enemy = vindicator(h, 1.5, 2.5, 100), prey = vindicator(h, 2.5, 2.5, 100);
        enemy.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 400, 1));
        enemy.setTarget(prey);
        h.assertTrue(cast(p, "nihilism") == AbilityWheel.Result.DONE && EverlastingPhilosophy.isHollow(enemy), "What for?");
        h.assertTrue(!enemy.hasEffect(MobEffects.STRENGTH) && enemy.getTarget() == null && NoHeal.isApplied(enemy), "Blessings, wishes, wounds");
        h.assertTrue(EverlastingRavings.of(p) == EverlastingPhilosophy.NIHILISM_RAVINGS, "15 Ravings: " + EverlastingRavings.of(p));
        h.succeed();
    }

    // =========================
    // The mob kit
    // =========================

    /** It warns, asks, and may lose sight of whom it wanted to ask. */
    private static void mobPhilosophy(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        Mob target = EverlastingOratoryGameTests.mob(h, EntityTypes.COW, 2.5, 2.5, 100);
        Mob mob = EverlastingOratoryGameTests.beyonder(h, Everlasting.PHILOSOPHER, target);
        MobAbility question = ability("the_question"), zeno = ability("zenos_paradox"), form = ability("mythical_form");
        mob.setHealth(mob.getMaxHealth());
        h.assertFalse(zeno.when().test(mob, target, sl) || form.when().test(mob, target, sl), "Not while it is well");
        mob.setHealth(mob.getMaxHealth() * 0.4f);
        h.assertTrue(zeno.when().test(mob, target, sl) && zeno.cast().run(mob, target, sl) && HalfWay.of(mob) != null && HalfWay.of(mob).ticksLeft() == 120, "6 seconds of it");
        h.assertTrue(form.when().test(mob, target, sl) && form.cast().run(mob, target, sl) && EverlastingForms.isIn(mob), "Its Mythical Form");
        h.assertTrue(question.when().test(mob, target, sl) && question.cast().run(mob, target, sl) && !EverlastingQuestion.isThinking(target), "It takes a breath");
        h.runAfterDelay(EverlastingHigherMobs.ASKS + 5, () -> {
            h.assertTrue(EverlastingQuestion.isThinking(target), "It asks");
            h.assertFalse(question.when().test(mob, target, sl), "Not twice");
            HalfWay.stop(mob);
            EverlastingForms.end(mob);
            mob.discard();
        });
        h.runAfterDelay(EverlastingHigherMobs.ASKS + 30, () -> {
            h.assertFalse(EverlastingQuestion.isThinking(target), "The asker is gone, and so is the question");
            h.succeed();
        });
    }

    private static MobAbility ability(String entry) {
        return MobAbilities.of(Everlasting.PATHWAY).stream().filter(one -> one.entry().equals(entry)).findFirst().orElseThrow();
    }
}
