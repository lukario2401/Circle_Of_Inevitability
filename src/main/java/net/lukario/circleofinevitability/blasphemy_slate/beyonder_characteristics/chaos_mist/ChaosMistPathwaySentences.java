package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.Favours;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Crimes;
import net.lukario.circleofinevitability.status.Silence;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Key 7 of the Chaos Mist Pathway: This Is the Truth (Sequence 1). A sentence, "A counts as B", true for everyone round the
 * place it was written, its writer too (luka, 2026-12-22). A happens, and B happens instead.
 *
 * A new thing to write with: one line in Subject (and where it is noticed) or in Predicate (and what it does in become).
 */
final class ChaosMistPathwaySentences {

    static final int COST = 45000, TICKS = 600;
    static final double RADIUS = 48;
    static final int AT_ONCE_AT_ZERO = 3;
    /** How much a second of standing or running, and one cast, is worth as healing or as a wound (times growth). */
    static final float SECOND = 4, CAST = 10;
    /** Farther than this in a second is no running: it was carried, or teleported. */
    static final double FAR = 16;
    static final int SILENCE_TICKS = 40;
    static final int DEBT_WAIT = 100;
    static final float DEBT_SHARE = 0.05f;

    enum Subject {
        FIRE("Fire", "fire"), FALLING("Falling", "falling"), HEALING("Healing", "healing"), STANDING_STILL("Standing still", "standing_still"),
        RUNNING("Running", "running"), CASTING("Casting an ability", "casting"), BEING_STRUCK("Being struck", "being_struck");

        final String title, icon;

        Subject(String title, String icon) {
            this.title = title;
            this.icon = ChaosMistPathwayFx.SMALL + "truth_" + icon;
        }
    }

    enum Predicate {
        HEALING("healing", "It heals instead."), WOUND("a wound", "It wounds instead."),
        DEBT("a debt to you", "It does nothing by itself, but whoever it happens to owes you: a favour from a creature, spirituality from a Beyonder."),
        CRIME("a crime", "It makes whoever it happens to guilty, and anyone may accuse them of it."),
        SILENCE("silence", "Whoever it happens to cannot use abilities for " + SILENCE_TICKS / 20 + " seconds."),
        NOTHING("nothing at all", "It does not happen.");

        final String title, words;

        Predicate(String title, String words) {
            this.title = title;
            this.words = words;
        }

        String icon() {
            return ChaosMistPathwayFx.SMALL + "counts_" + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** 'readers': who has been told of it, and whether its time is on their screen now. */
    record Sentence(UUID writer, ServerLevel level, Vec3 center, Subject subject, Predicate predicate, float growth, long until, Map<UUID, Boolean> readers) {
        boolean covers(LivingEntity one) {
            return one.level() == level && one.position().distanceToSqr(center) <= RADIUS * RADIUS;
        }

        /** For the corner of the screen: "Falling: healing". */
        String shortText() {
            String what = switch (subject) {
                case BEING_STRUCK -> "Struck";
                case STANDING_STILL -> "Still";
                default -> subject.title.split(" ")[0];
            };
            return what + ": " + predicate.name().toLowerCase(java.util.Locale.ROOT);
        }

        /** Its timer and its tablet: no other sentence has these names. */
        String tag() {
            return "truth_sentence_" + subject.name().toLowerCase(java.util.Locale.ROOT) + "_" + writer;
        }

        String text() {
            return subject.title + " counts as " + predicate.title + ".";
        }
    }

    private static final List<Sentence> TRUE = new ArrayList<>();
    private static final Map<UUID, Vec3> STOOD = new HashMap<>();
    /** What a sentence does is not itself read by another sentence. */
    private static boolean becoming;

    static {
        Casts.addAnyCasterListener((caster, sl, cast) -> {
            if (caster instanceof LivingEntity one) happens(one, Subject.CASTING, CAST);
        });
    }

    private ChaosMistPathwaySentences() {}

    /** A thing cannot count as itself. */
    static boolean sayable(Subject subject, Predicate predicate) {
        return !(subject == Subject.HEALING && predicate == Predicate.HEALING);
    }

    // =========================
    // Writing
    // =========================

    static AbilityWheel.Result thisIsTheTruth(ServerPlayer player, ServerLevel sl) {
        AbilityList list = AbilityList.create("truth_sentence_subject").title("This Is the Truth").hint("... counts as ...");
        for (Subject subject : Subject.values()) list.row(subject.icon, subject.title, "counts as...").description("What shall it count as? It will be true for you too.");
        list.onPick((p, picks) -> {
            if (!picks.isEmpty()) pickPredicate(p, Subject.values()[picks.getFirst()]);
        }).open(player);
        return AbilityWheel.Result.FREE;
    }

    private static void pickPredicate(ServerPlayer player, Subject subject) {
        List<Predicate> all = new ArrayList<>();
        AbilityList list = AbilityList.create("truth_sentence_predicate").title(subject.title + " counts as...").hint("True for you too");
        for (Predicate predicate : Predicate.values()) {
            if (!sayable(subject, predicate)) continue;
            all.add(predicate);
            list.row(predicate.icon(), predicate.title, "").description(describe(subject, predicate));
        }
        list.onPick((p, picks) -> {
            if (!picks.isEmpty() && Spells.paySpirituality(p, COST)) write(p, (ServerLevel) p.level(), subject, all.get(picks.getFirst()));
        }).open(player);
    }

    static String describe(Subject subject, Predicate predicate) {
        if (predicate == Predicate.NOTHING) return switch (subject) {
            case CASTING -> "Nobody's abilities go off.";
            case RUNNING -> "Whoever runs gets nowhere.";
            case STANDING_STILL -> "Whoever stands still is not there: mobs lose sight of them.";
            default -> predicate.words;
        };
        return predicate.words;
    }

    static Sentence write(LivingEntity writer, ServerLevel sl, Subject subject, Predicate predicate) {
        int most = Beyonder.hasSequence(writer, ChaosMistPathway.CHAOS_MIST) ? AT_ONCE_AT_ZERO : 1;
        List<Sentence> mine = new ArrayList<>(TRUE.stream().filter(s -> s.writer.equals(writer.getUUID())).toList());
        for (Sentence old : List.copyOf(mine)) if (old.subject == subject) {         // one thing counts as one thing
            unwrite(old);
            mine.remove(old);
        }
        while (mine.size() >= most) unwrite(mine.removeFirst());
        Sentence sentence = new Sentence(writer.getUUID(), sl, writer.position(), subject, predicate, ChaosMistPathway.growth(writer, ChaosMistPathway.TRUTH), sl.getGameTime() + TICKS, new HashMap<>());
        TRUE.add(sentence);
        ChaosMistPathwayFxHighest.sentence(sl, writer, TICKS, sentence.tag());
        readOut(sentence);
        return sentence;
    }

    /** Whoever stands where it is true knows it, also who walks in later; whoever leaves loses its time from their screen. */
    private static void readOut(Sentence sentence) {
        for (ServerPlayer one : sentence.level.getServer().getPlayerList().getPlayers()) {
            boolean in = sentence.covers(one);
            Boolean was = sentence.readers.get(one.getUUID());
            if (!in && was == null || was != null && was == in) continue;
            sentence.readers.put(one.getUUID(), in);
            if (!in) HudTimer.hide(one, sentence.tag());
            else HudTimer.show(one, sentence.tag(), sentence.shortText(), (int) (sentence.until - sentence.level.getGameTime()), ChaosMistPathwayFx.PALE);
            if (in && was == null) one.sendSystemMessage(Component.literal("It is written: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal("\"" + sentence.text() + "\"").withStyle(ChatFormatting.WHITE, ChatFormatting.ITALIC)));
        }
    }

    /** It is not true any more, before its time: its tablet and its timers go with it. */
    private static void unwrite(Sentence sentence) {
        TRUE.remove(sentence);
        ParticleShapes.clearModels(sentence.level, sentence.center, sentence.tag());
        for (ServerPlayer one : sentence.level.getServer().getPlayerList().getPlayers())
            if (Boolean.TRUE.equals(sentence.readers.get(one.getUUID()))) HudTimer.hide(one, sentence.tag());
    }

    // =========================
    // What happens
    // =========================

    private static @Nullable Sentence about(LivingEntity one, Subject subject) {
        if (TRUE.isEmpty() || becoming) return null;
        long now = one.level().getGameTime();
        for (int i = TRUE.size() - 1; i >= 0; i--) {                                  // the newest truth is the true one
            Sentence s = TRUE.get(i);
            if (s.subject == subject && s.until > now && s.covers(one)) return s;
        }
        return null;
    }

    /** The subject happens to someone, this hard. True when a sentence says it is something else. */
    static boolean happens(LivingEntity one, Subject subject, float amount) {
        if (!one.isAlive() || one instanceof ArmorStand || one.isSpectator()) return false;
        Sentence sentence = about(one, subject);
        if (sentence == null) return false;
        becoming = true;
        try {
            become(sentence, one, amount * (subject == Subject.FIRE || subject == Subject.FALLING || subject == Subject.BEING_STRUCK || subject == Subject.HEALING ? 1 : sentence.growth));
        } finally {
            becoming = false;
        }
        return true;
    }

    private static void become(Sentence sentence, LivingEntity one, float amount) {
        ServerLevel sl = sentence.level;
        LivingEntity writer = sl.getEntity(sentence.writer) instanceof LivingEntity w ? w : null;
        boolean shows = true;
        switch (sentence.predicate) {
            case HEALING -> Healing.apply(one, amount);
            case WOUND -> {
                one.invulnerableTime = 0;
                // a fire that counts as a wound is worse than fire: it cannot be put out or warded against
                one.hurtServer(sl, writer == null || writer == one ? sl.damageSources().magic() : sl.damageSources().indirectMagic(writer, writer), amount);
            }
            case DEBT -> shows = debt(writer, one);
            case CRIME -> Crimes.commit(one, switch (sentence.subject) {
                case FIRE -> Crimes.Crime.ARSON;
                case CASTING -> Crimes.Crime.BLASPHEMY;
                case BEING_STRUCK -> Crimes.Crime.ASSAULT;
                default -> Crimes.Crime.FRAUD;
            });
            case SILENCE -> noAbilities(one, SILENCE_TICKS);
            case NOTHING -> nothing(sentence.subject, one);
        }
        if (shows) ChaosMistPathwayFxHighest.counted(sl, one, sentence.predicate);
    }

    /** No abilities. A mob keeps its hands (a Silence would take those too). */
    private static void noAbilities(LivingEntity one, int ticks) {
        if (one instanceof Player) Silence.apply(one, ticks);
        else AbilityLock.apply(one, ticks);
    }

    /** False: nothing more to owe just now. */
    private static boolean debt(@Nullable LivingEntity writer, LivingEntity one) {
        if (!(writer instanceof ServerPlayer player) || one == writer || Timers.active(one, "truth_sentence_debt")) return false;
        Timers.start(one, "truth_sentence_debt", DEBT_WAIT);
        if (one instanceof Mob mob) Favours.owe(player, mob, 1);
        float taken = Math.min(Spells.spiritualityOf(one), Spells.maxSpiritualityOf(one) * DEBT_SHARE);
        if (taken > 0 && Spells.paySpirituality(one, taken)) Spells.giveSpirituality(player, taken);
        return true;
    }

    private static void nothing(Subject subject, LivingEntity one) {
        switch (subject) {
            case RUNNING -> {
                Vec3 before = STOOD.get(one.getUUID());                               // back where it was a second ago
                if (before != null && !one.isPassenger() && before.distanceToSqr(one.position()) < FAR * FAR) one.teleportTo(before.x, before.y, before.z);
                one.setDeltaMovement(0, Math.min(0, one.getDeltaMovement().y), 0);
                one.hurtMarked = true;
                if (one instanceof Mob mob) mob.getNavigation().stop();
            }
            case STANDING_STILL -> {
                for (Mob mob : LoseTrack.chasing(one, 32)) LoseTrack.forget(mob, one);
            }
            default -> { }
        }
    }

    /** Every tick: who stands and who runs (once a second), and that nobody casts where casting is nothing. */
    static void serverTick(long time) {
        if (TRUE.isEmpty()) {
            STOOD.clear();
            return;
        }
        TRUE.removeIf(s -> s.until <= s.level.getGameTime());
        if (time % 20 != 0) return;
        for (Sentence sentence : List.copyOf(TRUE)) {
            readOut(sentence);
            if (sentence.subject != Subject.STANDING_STILL && sentence.subject != Subject.RUNNING
                    && !(sentence.subject == Subject.CASTING && sentence.predicate == Predicate.NOTHING)) continue;
            for (LivingEntity one : sentence.level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(sentence.center, RADIUS * 2, RADIUS * 2, RADIUS * 2), sentence::covers)) {
                if (sentence.subject == Subject.CASTING) {
                    noAbilities(one, 25);
                    continue;
                }
                Vec3 before = STOOD.get(one.getUUID());
                if (before == null) continue;
                double moved = before.distanceTo(one.position());
                if (sentence.subject == Subject.STANDING_STILL ? moved < 0.3 : runs(one, moved)) happens(one, sentence.subject, SECOND);
            }
        }
        STOOD.clear();
        for (Sentence sentence : TRUE) for (LivingEntity one : sentence.level.getEntitiesOfClass(LivingEntity.class,
                AABB.ofSize(sentence.center, RADIUS * 2, RADIUS * 2, RADIUS * 2), LivingEntity::isAlive)) STOOD.put(one.getUUID(), one.position());
    }

    /** Walking is not running: a player sprints, a mob hunts, or it is simply fast. */
    static boolean runs(LivingEntity one, double movedInASecond) {
        double least = one instanceof Player ? one.isSprinting() ? 2 : 5 : one instanceof Mob mob && mob.getTarget() != null ? 1.5 : 3.5;
        return movedInASecond > least && movedInASecond < FAR;
    }

    /** Fire, falls and blows. True: it did not hurt (it was something else). */
    static boolean attacked(LivingAttackEvent event) {
        if (TRUE.isEmpty() || becoming || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        Subject subject = event.getSource().is(DamageTypeTags.IS_FIRE) ? Subject.FIRE : event.getSource().is(DamageTypeTags.IS_FALL) ? Subject.FALLING
                : event.getSource().getEntity() != null ? Subject.BEING_STRUCK : null;
        if (subject == null) return false;
        if (event.getEntity().invulnerableTime > 10) return about(event.getEntity(), subject) != null;      // the same fire, still
        if (!happens(event.getEntity(), subject, event.getAmount())) return false;
        event.getEntity().invulnerableTime = 20;                                      // one blow is one blow
        return true;
    }

    /** True: it did not heal. */
    static boolean healed(LivingHealEvent event) {
        return !TRUE.isEmpty() && event.getAmount() > 0 && happens(event.getEntity(), Subject.HEALING, event.getAmount());
    }

    static List<Sentence> written(LivingEntity writer) {
        return TRUE.stream().filter(s -> s.writer.equals(writer.getUUID())).toList();
    }

    static void clear() {
        TRUE.clear();
        STOOD.clear();
    }

    static void clearState(Player player) {
        for (Sentence sentence : List.copyOf(TRUE)) {
            if (sentence.writer.equals(player.getUUID())) unwrite(sentence);
            else sentence.readers.remove(player.getUUID());                           // a new screen: they are told again
        }
    }
}
