package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.combat.Phantoms;
import net.lukario.circleofinevitability.combat.Riddle;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.SpokenWords;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Statue;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Key 6, The Question (Philosopher, Sequence 4): an enemy and whoever listens beside it are lost in one question (Questions) and stand
 * like statues (status/Statue) while they think. A blow shakes them, and in the end most find the way out. Whoever is Convinced
 * (75 Resonance) does not: the answer it comes to turns it to stone, drives it mad or makes it lose control.
 *
 * A player reads the question (combat/Riddle) and is free as soon as they answer, but each answer carries one of the same three fates in
 * small. A Convinced player who lets it pass meets the whole of it. Whoever has just been asked is not asked again at once (RESTED): without
 * a cooldown, one question after another would hold somebody for ever. If the asker dies, the question is over.
 */
final class EverlastingQuestion implements EverlastingPart {

    // =========================
    // Costs (spirituality)
    // =========================
    static final int QUESTION_COST = 9000, QUESTION_RAVINGS = 10;

    // Who is asked, and for how long (ticks)
    static final double RANGE = 24, BESIDE = 8;
    static final int OTHERS = 3;
    static final int TICKS = 80, TICKS_DEEPER = 80;
    /** What one blow takes off, and how long nobody can ask it again afterwards. */
    static final int SHAKEN = 10, RESTED = 160;

    // The fates of the Convinced
    static final int STONE_TICKS = 240, MAD_TICKS = 240;
    static final float STONE_CUT = 0.25f;
    static final float LOSS = 0.30f, LOSS_BOSS = 0.08f, LOSS_KILLS = 0.35f;

    // The same in small, for a player who answered
    static final int SMALL_STONE = 40, SMALL_MAD = 60;
    static final float SMALL_LOSS = 0.10f;

    // Madness
    private static final double MAD_REACH = 12;
    private static final int MAD_BEAT = 20, MAD_TAUNT = 30;
    /** How often the blows of a mad player go wide. */
    private static final float MAD_MISSES = 0.4f;

    /** The names of the two statues it makes. */
    static final String THINKING = "everlasting_question", STONE = "everlasting_question_stone";
    private static final String MAD = "everlasting_question_mad";

    private static final String[] MURMURS = {"But then...", "Wait.", "That cannot be right.", "If that is so..."};

    /** One who is thinking: who asked, what, until when, and whether there is a way out. */
    private record Thinking(LivingEntity one, LivingEntity asker, Questions.Question question, boolean convinced, long until) {}
    private record Mad(LivingEntity one, LivingEntity asker, long until) {}

    private static final Map<UUID, Thinking> THINKING_NOW = new HashMap<>();
    private static final Map<UUID, Mad> MAD_NOW = new HashMap<>();
    private static final Map<UUID, Long> RESTING = new HashMap<>();

    @Override
    public void setUp() {
        Statue.addListener((one, name) -> {
            if (name.equals(THINKING)) wakes(one);
        });
    }

    // =========================
    // Asking
    // =========================

    static AbilityWheel.Result theQuestion(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, RANGE);
        if (target == null) return Everlasting.refuse(player, "Look at an enemy who can think.");
        String why = whyNot(player, target);
        if (!why.isEmpty()) return Everlasting.refuse(player, why);
        return ask(player, sl, target) > 0 ? AbilityWheel.Result.DONE : Everlasting.refuse(player, "Nothing holds it, not even a thought.");
    }

    /** Why this one cannot be asked now, or "". */
    static String whyNot(LivingEntity asker, LivingEntity target) {
        if (!Resonance.hasMind(asker, target)) return "There is no mind in it to ask.";
        if (isThinking(target)) return "It is thinking already.";
        return RESTING.getOrDefault(target.getUUID(), 0L) > target.level().getGameTime() ? "It has just come out of a question. Give it a moment." : "";
    }

    /** The question is put to this one and to whoever listens beside it. How many are lost in it. */
    static int ask(LivingEntity asker, ServerLevel sl, LivingEntity target) {
        Questions.Question question = Questions.any(asker.getRandom());
        int lost = 0;
        for (LivingEntity one : asked(asker, sl, target)) if (lose(asker, sl, one, question)) lost++;
        if (lost == 0) return 0;
        SpokenWords.say(asker, question.text(), EverlastingOratory.SAID);
        EverlastingRavings.add(asker, QUESTION_RAVINGS);
        return lost;
    }

    /** It, and the nearest others who are Listening. */
    private static List<LivingEntity> asked(LivingEntity asker, ServerLevel sl, LivingEntity target) {
        List<LivingEntity> asked = new ArrayList<>();
        if (whyNot(asker, target).isEmpty()) asked.add(target);
        Spells.enemiesAround(asker, sl, target.position(), BESIDE).stream()
                .filter(one -> one != target && Resonance.atLeast(asker, one, Resonance.Stage.LISTENING) && whyNot(asker, one).isEmpty())
                .sorted(Comparator.comparingDouble(target::distanceToSqr)).limit(OTHERS).forEach(asked::add);
        return asked;
    }

    /** False when nothing can hold it. */
    private static boolean lose(LivingEntity asker, ServerLevel sl, LivingEntity one, Questions.Question question) {
        int ticks = Everlasting.hold(asker, one, length(Resonance.of(asker, one)));
        if (!Statue.hold(one, THINKING, ticks, 0)) return false;
        boolean convinced = Resonance.atLeast(asker, one, Resonance.Stage.CONVINCED);
        THINKING_NOW.put(one.getUUID(), new Thinking(one, asker, question, convinced, sl.getGameTime() + ticks));
        EverlastingFxHigher.question(sl, asker, one, ticks);
        if (one instanceof ServerPlayer player) Riddle.ask(player, question.text(), question.onScreen(), ticks, answer -> answers(player, answer));
        else SpokenWords.say(one, EverlastingOratory.pick(one, MURMURS), EverlastingOratory.ANSWERED);
        return true;
    }

    /** 4 seconds, and up to 4 more the deeper the voice sits in it. */
    static int length(float resonance) {
        return TICKS + Math.round(TICKS_DEEPER * resonance / Resonance.MAX);
    }

    static boolean isThinking(Entity one) { return THINKING_NOW.containsKey(one.getUUID()); }
    /** What it is thinking about, or null. */
    static Questions.@Nullable Question questionOf(Entity one) {
        Thinking thinking = THINKING_NOW.get(one.getUUID());
        return thinking == null ? null : thinking.question;
    }

    static boolean isMad(Entity one) { return MAD_NOW.containsKey(one.getUUID()); }

    // =========================
    // The way out
    // =========================

    /** A player has chosen: they are free, and it has its price. Riddle.NONE: they let it pass. */
    private static void answers(ServerPlayer player, int answer) {
        Thinking thinking = answer == Riddle.NONE ? null : forget(player);
        if (thinking == null || !(player.level() instanceof ServerLevel sl)) return;
        Questions.Answer said = thinking.question.answers().get(answer);
        SpokenWords.say(player, said.text(), EverlastingOratory.ANSWERED);
        meets(sl, thinking.asker, player, said.fate(), false);
    }

    /** Its statue has ended: time, a blow, a cleanse, its death. */
    private static void wakes(LivingEntity one) {
        Thinking thinking = forget(one);
        if (thinking == null || !thinking.convinced || !one.isAlive() || !(one.level() instanceof ServerLevel sl) || sl.getGameTime() < thinking.until) return;
        Questions.Answer said = thinking.question.answers().get(one.getRandom().nextInt(thinking.question.answers().size()));
        SpokenWords.say(one, said.text(), EverlastingOratory.ANSWERED);
        meets(sl, thinking.asker, one, said.fate(), true);
    }

    /** It is out of the question, whatever comes next. What it was thinking about, or null. */
    private static @Nullable Thinking forget(LivingEntity one) {
        Thinking thinking = THINKING_NOW.remove(one.getUUID());
        if (thinking == null) return null;
        RESTING.put(one.getUUID(), one.level().getGameTime() + RESTED);
        Statue.release(one, THINKING);
        if (one instanceof ServerPlayer player) Riddle.withdraw(player);
        if (one.level() instanceof ServerLevel sl) EverlastingFxHigher.questionEnds(sl, one);
        return thinking;
    }

    // =========================
    // The three fates
    // =========================

    /** whole: what the Convinced come to. Else the small version of it. */
    static void meets(ServerLevel sl, LivingEntity asker, LivingEntity one, Questions.Fate fate, boolean whole) {
        switch (fate) {
            case STONE -> {
                int ticks = whole ? Everlasting.hold(asker, one, STONE_TICKS) : SMALL_STONE;
                if (Statue.hold(one, STONE, ticks, STONE_CUT)) EverlastingFxHigher.questionStone(sl, one, ticks);
            }
            case MADNESS -> goesMad(sl, asker, one, whole ? Everlasting.hold(asker, one, MAD_TICKS) : SMALL_MAD);
            case LOSS -> losesControl(sl, asker, one, whole);
        }
    }

    private static void losesControl(ServerLevel sl, LivingEntity asker, LivingEntity one, boolean whole) {
        boolean boss = Spells.isBoss(one), dies = whole && !boss && one.getHealth() < one.getMaxHealth() * LOSS_KILLS;
        EverlastingFxHigher.questionLost(sl, one, dies);
        if (dies) {
            Spells.execute(asker, one);
            return;
        }
        float loss = one.getMaxHealth() * (!whole ? SMALL_LOSS : boss ? LOSS_BOSS : LOSS);
        if (!whole) loss = Math.min(loss, one.getHealth() - 1);              // a small fate kills nobody
        if (loss > 0) Spells.strikeTrue(asker, one, loss);
    }

    private static void goesMad(ServerLevel sl, LivingEntity asker, LivingEntity one, int ticks) {
        MAD_NOW.put(one.getUUID(), new Mad(one, asker, sl.getGameTime() + ticks));
        EverlastingFxHigher.questionMad(sl, one, ticks);
        if (one instanceof Player) {
            Falter.apply(one, MAD, MAD_MISSES, ticks);
            one.addEffect(new MobEffectInstance(MobEffects.NAUSEA, ticks, 0, false, false));
        }
        raves(MAD_NOW.get(one.getUUID()), sl);
    }

    /** Once a second. A mob goes for whoever is nearest, its own kin as well; a player sees enemies that are not there. */
    private static void raves(Mad mad, ServerLevel sl) {
        if (mad.one instanceof ServerPlayer player) Phantoms.send(player);
        else if (mad.one instanceof Mob mob && !Taunt.isTaunted(mob)) {
            List<LivingEntity> near = Spells.livingAround(mob, sl, mob.position(), MAD_REACH);
            near.removeIf(one -> one == mad.asker || !mob.hasLineOfSight(one) || !Spells.canBeChosen(one));
            List<LivingEntity> others = near.stream().filter(one -> !Spells.isFriend(mad.asker, one)).toList();
            LivingEntity nearest = Spells.nearest(others.isEmpty() ? near : others, mob);       // the asker's own side last
            if (nearest != null) Taunt.apply(mob, nearest, MAD_TAUNT);
        }
    }

    // =========================
    // Moments
    // =========================

    @Override
    public void serverTick(long time) {
        if (time % MAD_BEAT != 0) return;
        RESTING.values().removeIf(until -> until <= time);
        for (Mad mad : List.copyOf(MAD_NOW.values())) {
            if (mad.until <= time || !mad.one.isAlive() || mad.one.isRemoved()) MAD_NOW.remove(mad.one.getUUID(), mad);
            else if (mad.one.level() instanceof ServerLevel sl && !Statue.isHeld(mad.one)) raves(mad, sl);
        }
        for (Thinking thinking : List.copyOf(THINKING_NOW.values()))
            if (!thinking.asker.isAlive() || thinking.asker.isRemoved() || thinking.one.isRemoved()) forget(thinking.one);
    }

    /** A blow shakes it. The Convinced are too deep in it for that. */
    @Override
    public void damaged(LivingDamageEvent event) {
        LivingEntity one = event.getEntity();
        Thinking thinking = THINKING_NOW.isEmpty() ? null : THINKING_NOW.get(one.getUUID());
        if (thinking == null || thinking.convinced || event.getAmount() <= 0) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity by) || by == one || !(one.level() instanceof ServerLevel sl)) return;
        EverlastingFxHigher.questionMoves(sl, one);
        Statue.shorten(one, THINKING, SHAKEN);
    }

    @Override
    public void died(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        forget(dead);
        MAD_NOW.remove(dead.getUUID());
        RESTING.remove(dead.getUUID());
        freeAllOf(dead);
    }

    private static void freeAllOf(LivingEntity asker) {
        for (Thinking thinking : List.copyOf(THINKING_NOW.values())) if (thinking.asker == asker) forget(thinking.one);
    }

    @Override
    public void clearState(Player player) {
        forget(player);
        calms(player);
        RESTING.remove(player.getUUID());
        freeAllOf(player);
    }

    private static void calms(LivingEntity one) {
        if (MAD_NOW.remove(one.getUUID()) != null) Falter.remove(one, MAD);
    }

    @Override
    public void leaves(ServerPlayer player) {
        clearState(player);
    }

    @Override
    public void stops() {
        THINKING_NOW.clear();
        MAD_NOW.clear();
        RESTING.clear();
    }
}
