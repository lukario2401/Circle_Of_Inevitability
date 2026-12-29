package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.LowSequenceCosts;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.SpokenWords;
import net.lukario.circleofinevitability.combat.Support;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Voice;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.EmpoweredHit;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Implanted;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Weight;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Words of the gates (key 1): one short word from behind an open gate, said aloud, and it is so. It is said from whichever of the
 * speaker's mouths is nearest to whom it is meant for (combat/Voice: Mouthpieces, bodies of thought), sinks into whoever it strikes
 * (10 Resonance) and wakes a living Secret of the same gate in them at half strength.
 *
 * Players and mobs say them the same way: word(caster, sl, heaven) is true when it went off. A new gate's Word is one line in the table below.
 */
final class EverlastingWords implements EverlastingPart {

    // =========================
    // Costs (spirituality)
    // =========================
    static final int WORD_COST = LowSequenceCosts.SEQ9_NORMAL, QUICKSILVER_COST = LowSequenceCosts.SEQ9_LIGHT, UNSPOKEN_COST = 9000;

    // =========================
    // Numbers (blocks, ticks, damage)
    // =========================
    /** How far a Word carries from a mouth, and how far away one can look at somebody whom another mouth stands beside. */
    static final double REACH = 16, REACH_PER_SEQUENCE = 2, REACH_MOST = 32, LOOK = 64;
    static final float RESONANCE = 10, WAKES = 0.5f;

    static final float LEADEN_DAMAGE = 3;
    static final int LEADEN_TICKS = 80, LEADEN_WEIGHT = 1;
    static final float SWEET_HEAL = 4, SWEET_SOFTENS = 0.25f;
    static final int SWEET_TICKS = 120, SWEET_PLAYER = 60;
    static final float THUNDER_DAMAGE = 3;
    static final double THUNDER_RANGE = 8, THUNDER_ANGLE = 45, THUNDER_PUSH = 0.95, THUNDER_LIFT = 0.35;
    static final int THUNDER_HUSH = 10;
    static final double QUICKSILVER_DASH = 8, QUICKSILVER_WIDTH = 1.2;
    static final float QUICKSILVER_BLOW = 3;
    static final int QUICKSILVER_TICKS = 60, QUICKSILVER_FALL = 40;
    static final float CUTTING_DAMAGE = 5, CUTTING_BLEEDS = 1;
    static final int CUTTING_TICKS = 80;
    static final float HUSHED_DAMAGE = 2;
    static final int HUSHED_SILENCE = 30, HUSHED_PER_SEQUENCE = 5, HUSHED_BLIND = 40;
    /** A player or a boss has this long to answer before the Hushed Word takes its voice and eyes again. */
    static final int HUSHED_BREATH = 40;
    static final float RADIANT_DAMAGE = 3, RADIANT_UNDEAD = 2;
    static final double RADIANT_RADIUS = 4;
    static final int RADIANT_BLIND = 30;
    static final float UNSPOKEN_DAMAGE = 40, UNSPOKEN_RESONANCE = 40;
    static final double UNSPOKEN_REACH = 32, UNSPOKEN_RADIUS = 6;
    /** For a moment there is no sound at all; then they hear it. */
    static final int UNSPOKEN_SILENCE = 12;

    /** Until when (game time) the Hushed Word only hurts a player or a boss, because it has just hushed it. */
    private static final Map<UUID, Long> BREATHERS = new HashMap<>();

    private static final String QUICKSILVER = "everlasting_quicksilver", SWEET = "everlasting_sweet";

    // =========================
    // The table
    // =========================

    /** Says it: null when it went off, else why it did not (nothing has happened then). */
    @FunctionalInterface
    private interface Speech { @Nullable String speak(LivingEntity caster, ServerLevel sl, Heaven heaven); }

    /** What a Word costs, what is said aloud (one of them), how the menu describes it, and what it does. */
    private record Word(int cost, List<String> aloud, String description, Speech speech) {}

    private static final Map<Heaven, Word> WORDS = new HashMap<>();

    static {
        WORDS.put(Heaven.LEAD, new Word(WORD_COST, List.of("Down.", "Sink.", "Heavy, is it?"),
                "It lands on the enemy you look at like a weight: 3 damage, and for 4 seconds it is slow, cannot jump, and falls out of the air.", EverlastingWords::leaden));
        WORDS.put(Heaven.TIN, new Word(WORD_COST, List.of("Hush now.", "It is all right.", "Forget me."),
                "A creature you look at forgets you for 6 seconds and is no longer angry. Said to a friend, or to yourself with nobody in sight, it heals 4.", EverlastingWords::sweet));
        WORDS.put(Heaven.BRONZE, new Word(WORD_COST, List.of("BACK.", "ENOUGH.", "SILENCE IN THE HALL."),
                "A shout that reaches 8 blocks before you: 3 damage to every enemy, thrown back, and whatever it had begun is broken off.", EverlastingWords::thunderous));
        WORDS.put(Heaven.IRON, new Word(QUICKSILVER_COST, List.of("There.", "Already.", "Faster."),
                "You are where your word lands: 8 blocks on. Every enemy you pass hears you, and your next blow within 3 seconds does 3 more.", EverlastingWords::quicksilver));
        WORDS.put(Heaven.MIXED, new Word(WORD_COST, List.of("Cut.", "Open.", "Bleed."),
                "It cuts the enemy you look at: 5 damage, and it bleeds for 4 seconds.", EverlastingWords::cutting));
        WORDS.put(Heaven.SILVER, new Word(WORD_COST, List.of("Shh.", "Quiet.", "Lights out."),
                "The enemy you look at takes 2 damage, sees nothing for 2 seconds and has no voice for 1.5, longer with every Sequence. A player or a boss gets 2 seconds to answer before it works on them again.", EverlastingWords::hushed));
        WORDS.put(Heaven.GOLD, new Word(WORD_COST, List.of("Light.", "Look.", "Morning."),
                "A small sun opens where you look: 3 damage within 4 blocks, twice as much to the undead, and nobody there sees anything for 1.5 seconds.", EverlastingWords::radiant));
        WORDS.put(Heaven.FORMLESS, new Word(UNSPOKEN_COST, List.of("..."),
                "The door opens where you look, up to 32 blocks away. Every enemy within 6 blocks of it hears what is behind it: 40 damage that nothing softens, and 40 Resonance.", EverlastingWords::unspoken));
    }

    static int cost(Heaven heaven) {
        Word word = WORDS.get(heaven);
        return word == null ? WORD_COST : word.cost;
    }

    static String description(Heaven heaven) {
        Word word = WORDS.get(heaven);
        return word == null ? "Nobody has heard this Word yet." : word.description;
    }

    // =========================
    // Saying one
    // =========================

    static AbilityWheel.Result word(ServerPlayer player, ServerLevel sl, Heaven heaven) {
        String why = say(player, sl, heaven);
        return why == null ? AbilityWheel.Result.DONE : Everlasting.refuse(player, why);
    }

    /** The same for a mob, or for whoever speaks with this voice: false when nobody is there it could be said to. */
    static boolean word(LivingEntity caster, ServerLevel sl, Heaven heaven) {
        return say(caster, sl, heaven) == null;
    }

    private static @Nullable String say(LivingEntity caster, ServerLevel sl, Heaven heaven) {
        Word word = WORDS.get(heaven);
        return word == null ? "Nobody has heard this Word yet." : word.speech.speak(caster, sl, heaven);
    }

    /** How far a Word of theirs carries. */
    static double reach(LivingEntity caster) {
        return Math.min(REACH_MOST, REACH + REACH_PER_SEQUENCE * past(caster));
    }

    /** How many Sequences the caster stands past the first. */
    private static int past(LivingEntity caster) {
        return Everlasting.INITIATOR - Everlasting.sequenceOf(caster);
    }

    /** Whom the caster means: the one a player looks at, the one a mob fights. */
    static @Nullable LivingEntity meant(LivingEntity caster, ServerLevel sl) {
        return caster instanceof Mob mob ? MobSpells.fightTarget(mob) : Spells.aimEnemy(caster, sl, LOOK);
    }

    /** Why this one does not hear the caster from so many blocks away, or null when it does. */
    static @Nullable String unheard(LivingEntity caster, @Nullable LivingEntity target, double range) {
        if (target == null) return "Look at the enemy it is meant for.";
        if (Voice.hears(target, caster, range)) return null;
        String who = target instanceof Player ? "They" : "It";
        return who + (Voice.isDeaf(target) ? target instanceof Player ? " hear nothing." : " hears nothing." : target instanceof Player ? " are too far away to hear you." : " is too far away to hear you.");
    }

    private static @Nullable String unheard(LivingEntity caster, @Nullable LivingEntity target) {
        return unheard(caster, target, reach(caster));
    }

    /** The words themselves, over the mouth they come from. */
    private static void aloud(LivingEntity mouth, Heaven heaven) {
        List<String> words = WORDS.get(heaven).aloud;
        SpokenWords.say(mouth, words.get(mouth.getRandom().nextInt(words.size())), EverlastingFx.glowOf(heaven));
    }

    /** The damage of a Word everybody has from the first Sequence on. */
    private static float damage(LivingEntity caster, LivingEntity target, float damage) {
        return damage * Everlasting.might(caster, target, Everlasting.INITIATOR);
    }

    /** It has been heard: it sinks in, and a living Secret of the same gate wakes. */
    private static void heard(LivingEntity caster, LivingEntity target, Heaven heaven, float resonance) {
        if (!target.isAlive()) return;
        Everlasting.resound(caster, target, resonance);
        wake(caster, target, heaven, WAKES);
    }

    /** The caster's living Secret of this gate in that heart does its worst, if there is one. */
    static boolean wake(LivingEntity caster, LivingEntity host, Heaven heaven, float strength) {
        Implanted.Kind kind = Implanted.byId("everlasting_secret_" + heaven.id);
        Implanted secret = kind == null ? null : Implanted.find(host, caster, kind);
        if (secret == null || !secret.isLiving()) return false;
        secret.wake(strength);
        return true;
    }

    // =========================
    // Lead, tin, bronze, iron
    // =========================

    private static @Nullable String leaden(LivingEntity caster, ServerLevel sl, Heaven heaven) {
        LivingEntity target = meant(caster, sl);
        String why = unheard(caster, target);
        if (why != null) return why;
        LivingEntity mouth = Voice.nearestMouth(caster, target);
        int ticks = Everlasting.hold(caster, target, LEADEN_TICKS);
        aloud(mouth, heaven);
        EverlastingFx.leadenWord(sl, mouth, target, ticks);
        Spells.strike(caster, target, damage(caster, target, LEADEN_DAMAGE));
        Weight.put(target, LEADEN_WEIGHT, ticks);
        heard(caster, target, heaven, RESONANCE);
        return null;
    }

    /** An enemy forgets; a friend, or the caster with nobody in sight, is healed. */
    private static @Nullable String sweet(LivingEntity caster, ServerLevel sl, Heaven heaven) {
        LivingEntity enemy = caster instanceof Mob ? null : meant(caster, sl);
        if (enemy == null) {
            LivingEntity friend = caster instanceof Mob ? null : Spells.aimAlly(caster, sl, Voice.reach(caster, reach(caster)));
            return soothe(caster, friend == null ? caster : friend, sl, heaven);
        }
        String why = unheard(caster, enemy);
        if (why != null) return why;
        LivingEntity mouth = Voice.nearestMouth(caster, enemy);
        aloud(mouth, heaven);
        EverlastingFx.sweetWord(sl, mouth, enemy, false);
        if (enemy instanceof Mob mob) {
            Forgotten.apply(mob, caster, Everlasting.hold(caster, mob, SWEET_TICKS));
            Provoked.forgive(mob, caster);
            if (mob.getLastHurtByMob() == caster) mob.setLastHurtByMob(null);
            if (mob instanceof NeutralMob neutral && neutral.getTarget() == null) neutral.stopBeingAngry();
        } else {
            Enfeebled.apply(enemy, SWEET, SWEET_SOFTENS, SWEET_PLAYER);              // a player does not forget: their hand grows gentle
        }
        heard(caster, enemy, heaven, RESONANCE);
        return null;
    }

    private static @Nullable String soothe(LivingEntity caster, LivingEntity friend, ServerLevel sl, Heaven heaven) {
        if (friend.getHealth() >= friend.getMaxHealth()) return friend == caster ? "Nothing hurts." : "They are not hurt.";
        aloud(caster, heaven);
        EverlastingFx.sweetWord(sl, caster, friend, true);
        Support.heal(caster, friend, SWEET_HEAL * Everlasting.growth(caster, Everlasting.INITIATOR));
        return null;
    }

    private static @Nullable String thunderous(LivingEntity caster, ServerLevel sl, Heaven heaven) {
        LivingEntity target = meant(caster, sl);
        LivingEntity mouth = target == null ? caster : Voice.nearestMouth(caster, target);
        Vec3 from = mouth.getEyePosition();
        Vec3 direction = target != null && (mouth != caster || caster instanceof Mob) ? target.getBoundingBox().getCenter().subtract(from).normalize() : caster.getLookAngle();
        List<LivingEntity> struck = Spells.enemiesInCone(caster, sl, from, direction, THUNDER_RANGE, THUNDER_ANGLE);
        struck.removeIf(one -> !Voice.hears(one, caster, reach(caster)));
        if (struck.isEmpty()) return "Nobody within " + (int) THUNDER_RANGE + " blocks hears you.";
        aloud(mouth, heaven);
        EverlastingFx.thunderousWord(sl, mouth, direction, THUNDER_RANGE);
        for (LivingEntity one : struck) {
            Spells.strike(caster, one, damage(caster, one, THUNDER_DAMAGE));
            Intentions.breakOff(one, sl, Everlasting.hold(caster, one, THUNDER_HUSH));
            Spells.push(one, mouth.position(), THUNDER_PUSH, THUNDER_LIFT);
            heard(caster, one, heaven, RESONANCE);
        }
        return null;
    }

    private static @Nullable String quicksilver(LivingEntity caster, ServerLevel sl, Heaven heaven) {
        if (!Teleport.canGo(caster)) return "Something holds you where you are.";
        Vec3 from = caster.position(), there = landing(caster, sl);
        if (there == null) return "There is no room for you there.";
        Vec3 chest = new Vec3(0, caster.getBbHeight() / 2, 0);
        List<LivingEntity> passed = Spells.enemiesOnLine(caster, sl, from.add(chest), there.add(chest), QUICKSILVER_WIDTH);
        if (!Teleport.of(caster).fallGuard(QUICKSILVER_FALL).go(sl, there)) return "Something holds you where you are.";
        aloud(caster, heaven);
        EverlastingFx.quicksilverWord(sl, caster, from, there);
        for (LivingEntity one : passed) if (Voice.hears(one, caster, reach(caster))) heard(caster, one, heaven, RESONANCE);
        EmpoweredHit.armAny(caster, QUICKSILVER, QUICKSILVER_TICKS, (attacker, target, amount, level) -> amount + damage(attacker, target, QUICKSILVER_BLOW));
        return null;
    }

    /** Where the look ends; for a mob, close beside the one it fights. */
    private static @Nullable Vec3 landing(LivingEntity caster, ServerLevel sl) {
        if (!(caster instanceof Mob mob)) return Spells.blinkSpot(caster, sl, QUICKSILVER_DASH);
        LivingEntity target = MobSpells.fightTarget(mob);
        if (target == null) return null;
        Vec3 way = target.position().subtract(mob.position());
        return Spells.freeSpotNear(mob, sl, mob.position(), way, Math.min(QUICKSILVER_DASH, Math.max(1, way.horizontalDistance() - 1)));
    }

    // =========================
    // Mixed metal, silver, gold, the Formless Door
    // =========================

    private static @Nullable String cutting(LivingEntity caster, ServerLevel sl, Heaven heaven) {
        LivingEntity target = meant(caster, sl);
        String why = unheard(caster, target);
        if (why != null) return why;
        LivingEntity mouth = Voice.nearestMouth(caster, target);
        aloud(mouth, heaven);
        EverlastingFx.cuttingWord(sl, mouth, target);
        float bleeds = damage(caster, target, CUTTING_BLEEDS);
        Spells.strike(caster, target, damage(caster, target, CUTTING_DAMAGE));
        Bleeding.apply(target, caster, CUTTING_TICKS, bleeds);
        heard(caster, target, heaven, RESONANCE);
        return null;
    }

    private static @Nullable String hushed(LivingEntity caster, ServerLevel sl, Heaven heaven) {
        LivingEntity target = meant(caster, sl);
        String why = unheard(caster, target);
        if (why != null) return why;
        LivingEntity mouth = Voice.nearestMouth(caster, target);
        boolean takes = sl.getGameTime() >= BREATHERS.getOrDefault(target.getUUID(), 0L);
        int silent = takes ? Everlasting.hold(caster, target, HUSHED_SILENCE + HUSHED_PER_SEQUENCE * past(caster)) : 0;
        int blind = takes ? Everlasting.hold(caster, target, HUSHED_BLIND) : 0;
        aloud(mouth, heaven);
        EverlastingFx.hushedWord(sl, mouth, target, silent);
        Spells.strike(caster, target, damage(caster, target, HUSHED_DAMAGE));
        if (takes) {
            Silence.apply(target, silent);
            Blind.apply(target, blind);
            if (Spells.isGreat(target)) BREATHERS.put(target.getUUID(), sl.getGameTime() + Math.max(silent, blind) + HUSHED_BREATH);
        }
        heard(caster, target, heaven, RESONANCE);
        return null;
    }

    private static @Nullable String radiant(LivingEntity caster, ServerLevel sl, Heaven heaven) {
        Vec3 at = where(caster, sl, reach(caster));
        if (at == null) return "Look at the enemy it is meant for.";
        LivingEntity mouth = nearestMouth(caster, sl, at);
        aloud(mouth, heaven);
        EverlastingFx.radiantWord(sl, mouth, at, RADIANT_RADIUS);
        for (LivingEntity one : Spells.enemiesAround(caster, sl, at, RADIANT_RADIUS)) {
            Spells.strike(caster, one, damage(caster, one, RADIANT_DAMAGE) * (BodyKind.of(one) == BodyKind.UNDEAD ? RADIANT_UNDEAD : 1));
            Blind.apply(one, Everlasting.hold(caster, one, RADIANT_BLIND));
            if (Voice.hears(one, caster, reach(caster))) heard(caster, one, heaven, RESONANCE);
        }
        return null;
    }

    /** The door opens; a breath later whoever is near and can hear has heard it. */
    private static @Nullable String unspoken(LivingEntity caster, ServerLevel sl, Heaven heaven) {
        Vec3 at = where(caster, sl, UNSPOKEN_REACH);
        if (at == null) return "Look at the enemy it is meant for.";
        aloud(nearestMouth(caster, sl, at), heaven);
        EverlastingFx.unspokenWord(sl, caster, at, UNSPOKEN_RADIUS);
        Later.run(sl, UNSPOKEN_SILENCE, () -> {
            if (!Spells.casterStillHere(caster, sl)) return;
            for (LivingEntity one : Spells.enemiesAround(caster, sl, at, UNSPOKEN_RADIUS)) {
                if (!Voice.isInner(caster) && Voice.loudness(one, at, UNSPOKEN_RADIUS * 2) <= 0) continue;
                Spells.strikeTrue(caster, one, UNSPOKEN_DAMAGE * Everlasting.might(caster, one, Everlasting.MESSENGER));
                heard(caster, one, heaven, UNSPOKEN_RESONANCE);
            }
        });
        return null;
    }

    /** The spot a Word is said to: the one that is meant, or what the crosshair is on. No further than 'reach' from the nearest mouth; null: a mob without an enemy. */
    private static @Nullable Vec3 where(LivingEntity caster, ServerLevel sl, double reach) {
        LivingEntity target = meant(caster, sl);
        if (target == null && caster instanceof Mob) return null;
        Vec3 at = target != null ? target.getBoundingBox().getCenter() : Spells.aimPoint(caster, sl, LOOK);
        double carries = Voice.reach(caster, reach);
        if (nearestMouth(caster, sl, at).getEyePosition().distanceTo(at) <= carries) return at;
        return caster instanceof Mob ? null : Spells.aimPoint(caster, sl, carries);
    }

    private static LivingEntity nearestMouth(LivingEntity caster, ServerLevel sl, Vec3 at) {
        LivingEntity nearest = Spells.nearest(Voice.mouths(caster, sl), at);
        return nearest == null ? caster : nearest;
    }

    @Override
    public void serverTick(long time) {
        if (time % 200 == 0) BREATHERS.values().removeIf(until -> until <= time);
    }

    @Override
    public void stops() {
        BREATHERS.clear();
    }
}
