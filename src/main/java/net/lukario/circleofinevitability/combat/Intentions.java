package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.DirectedCaster;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FleeSunGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.illager.SpellcasterIllager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Intentions: what a creature is inclined to do next, read from what it hunts, holds, winds up and how it is. For whatever reads
 * minds: a sight that shows it, a mob that answers it, a warning. For players and mobs, from any class:
 *
 *   Intentions.Intent now = Intentions.of(creature, sl);     // never null: WANDER when it wants nothing
 *   now.kind()      STRIKE, SHOOT, CAST, BURST (a creeper's fuse), FLEE, HEAL, HIDE, GUARD, WANDER
 *   now.at()        whom it means, or null         now.means(player)     // is it them
 *   now.soon()      ticks until it happens, as far as one can tell (-1: no telling)
 *   now.what()      a word for it ("Fire Charge", "bow", ""): the power it prepares, what it draws
 *   now.underWay()  it has begun already: a drawn bow, a spell half cast, a burning fuse
 *   Intentions.preparing(creature, sl)                        // the power it is casting at this moment (CAST or BURST), or null
 *   Intentions.begunBy(creature, sl)                          // only what is under way (also a drawn bow), or null: cheap, for whoever looks at many often
 *   Intentions.advice(viewer, creature, sl)                   // the most fitting answer, in one short sentence
 *   Intentions.breakOff(creature, sl, 40)                     // whatever it had begun comes to nothing, and it cannot cast for 2 s
 *
 * A new one is one line, once, in a static block; the first rule that answers wins, the newest first:
 *   Intentions.add((creature, sl) -> isAboutToFlood(creature) ? new Intentions.Intent(Kind.CAST, null, 40, "flood") : null);
 *   Intentions.addAdvice((viewer, creature, intent, sl) -> intent.what().equals("flood") ? "Get to high ground." : null);
 *
 * It only looks. Whether a mind may be read at all is the ability's to ask (combat/Information.blocked), and a player's thoughts
 * are a guess from what they hold, look at and did last.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
public final class Intentions {
    /** Ticks a bow is drawn for, and what a spell of a kind that does not say how long it takes is counted as. */
    private static final int DRAW = 20, CASTING = 20;
    /** A creeper's fuse, and a guardian's gaze, from beginning to end. */
    private static final int FUSE = 30;
    /** From here a player's own blow reaches, how long ago one counts as "fighting", and how long their last cast hints at the next. */
    private static final double PLAYER_REACH = 6, PLAYER_AIM = 24, AIM_ANGLE = 8;
    private static final int FIGHTING = 60, LAST_CAST = 100;
    /** A blow that is this near (blocks between the bodies) comes within HALF_A_SECOND. */
    private static final double AT_ARMS_LENGTH = 1.5;
    private static final int HALF_A_SECOND = 10;

    public enum Kind {
        STRIKE("strike"), SHOOT("shoot"), CAST("cast"), BURST("burst"), FLEE("run"), HEAL("heal"), HIDE("hide"), GUARD("guard"), WANDER("wander");

        /** What it does, as a word after "it will". */
        public final String verb;

        Kind(String verb) {
            this.verb = verb;
        }

        /** It would harm somebody. */
        public boolean isHarm() { return this == STRIKE || this == SHOOT || this == CAST || this == BURST; }
    }

    public record Intent(Kind kind, @Nullable LivingEntity at, int soon, String what) {
        /** This is the one it means. */
        public boolean means(LivingEntity one) { return at == one; }
        /** Begun already, with an end that can be told: not only what it would like to do. */
        public boolean underWay() { return soon >= 0 && kind != Kind.STRIKE && kind != Kind.WANDER; }
        /** Would hurt this one within so many ticks. */
        public boolean threatens(LivingEntity one, int ticks) { return kind.isHarm() && at == one && soon >= 0 && soon <= ticks; }
    }

    @FunctionalInterface public interface Rule { @Nullable Intent read(LivingEntity creature, ServerLevel sl); }
    @FunctionalInterface public interface Advice { @Nullable String give(LivingEntity viewer, LivingEntity creature, Intent intent, ServerLevel sl); }

    private static final List<Rule> RULES = new CopyOnWriteArrayList<>();
    private static final List<Advice> ADVICE = new CopyOnWriteArrayList<>();

    private Intentions() {}

    /** Once, in a static block: asked before the built-in ones and before every rule added earlier. */
    public static void add(Rule rule) { RULES.addFirst(rule); }

    /** Once, in a static block: a better answer to something, asked before the built-in ones. */
    public static void addAdvice(Advice advice) { ADVICE.addFirst(advice); }

    // =========================
    // Reading
    // =========================

    public static Intent of(LivingEntity creature, ServerLevel sl) {
        for (Rule rule : RULES) {
            Intent intent = rule.read(creature, sl);
            if (intent != null) return intent;
        }
        if (Slumber.isAsleep(creature) || creature.isSleeping()) return new Intent(Kind.WANDER, null, -1, "asleep");
        Intent intent = begun(creature);
        if (intent == null) intent = creature instanceof Mob mob ? inclined(mob, sl) : creature instanceof Player player ? guessed(player, sl) : null;
        return intent != null ? intent : new Intent(Kind.WANDER, null, -1, "");
    }

    /** The power (or the fuse) that is on its way out of this one right now, or null: something that can still be broken off. */
    public static @Nullable Intent preparing(LivingEntity creature, ServerLevel sl) {
        Intent intent = of(creature, sl);
        return intent.underWay() && (intent.kind == Kind.CAST || intent.kind == Kind.BURST) ? intent : null;
    }

    /**
     * Only what it has begun (a drawn bow, a spell half cast, a beam, a burning fuse), or null. of() also weighs what it would like to do
     * next, which costs more: this one is for whoever looks at everyone near several times a second (combat/HitForecast).
     */
    public static @Nullable Intent begunBy(LivingEntity creature, ServerLevel sl) {
        Intent intent = null;
        for (Rule rule : RULES) if (intent == null) intent = rule.read(creature, sl);
        if (intent == null && !Slumber.isAsleep(creature) && !creature.isSleeping()) intent = begun(creature);
        return intent != null && intent.underWay() ? intent : null;
    }

    /** What has begun already. */
    private static @Nullable Intent begun(LivingEntity creature) {
        LivingEntity target = creature instanceof Mob mob ? hunted(mob) : null;
        if (creature instanceof Creeper creeper && creeper.getSwellDir() > 0) {
            return new Intent(Kind.BURST, target, Math.max(0, Math.round((1 - creeper.getSwelling(1f)) * FUSE)), "fuse");
        }
        if (creature instanceof DirectedCaster directed && directed.preparing() != null) return new Intent(Kind.CAST, target, CASTING, directed.preparing().name());
        if (creature instanceof SpellcasterIllager caster && caster.isCastingSpell()) return new Intent(Kind.CAST, target, CASTING, "spell");
        if (creature instanceof Guardian guardian && guardian.hasActiveAttackTarget()) {
            return new Intent(Kind.CAST, target, Math.max(0, Math.round((1 - guardian.getAttackAnimationScale(1f)) * guardian.getAttackDuration())), "beam");
        }
        if (creature instanceof Ghast ghast && ghast.isCharging()) return new Intent(Kind.SHOOT, target, HALF_A_SECOND, "fireball");
        if (creature instanceof Witch witch && witch.isDrinkingPotion()) return new Intent(Kind.HEAL, null, Math.max(0, witch.getUseItemRemainingTicks()), "potion");
        Performance performance = Performance.of(creature);
        if (performance != null) return new Intent(Kind.CAST, target, performance.ticksLeft(), "");
        return using(creature, target);
    }

    /** What it does with the thing in its hand. */
    private static @Nullable Intent using(LivingEntity creature, @Nullable LivingEntity target) {
        if (creature.isBlocking()) return new Intent(Kind.GUARD, null, -1, "shield");
        if (!creature.isUsingItem()) return null;
        ItemStack held = creature.getUseItem();
        int used = creature.getTicksUsingItem();
        return switch (held.getUseAnimation()) {
            case BOW -> new Intent(Kind.SHOOT, meant(creature, target), Math.max(0, DRAW - used), "bow");
            case CROSSBOW -> new Intent(Kind.SHOOT, meant(creature, target), Math.max(0, CrossbowItem.getChargeDuration(held, creature) - used), "crossbow");
            case TRIDENT -> new Intent(Kind.SHOOT, meant(creature, target), Math.max(0, HALF_A_SECOND - used), "trident");
            case EAT, DRINK -> new Intent(Kind.HEAL, null, Math.max(0, creature.getUseItemRemainingTicks()), held.getHoverName().getString());
            default -> null;
        };
    }

    /** What a mob is going to do, from what it feels and whom it hunts. */
    private static @Nullable Intent inclined(Mob mob, ServerLevel sl) {
        if (Fear.isAfraid(mob)) return new Intent(Kind.FLEE, Fear.sourceOf(mob), -1, "");
        var brain = mob.getBrain();
        LivingEntity avoided = brain.hasMemoryValue(MemoryModuleType.AVOID_TARGET) ? brain.getMemory(MemoryModuleType.AVOID_TARGET).orElse(null) : null;
        if (avoided != null || brain.hasMemoryValue(MemoryModuleType.IS_PANICKING)) return new Intent(Kind.FLEE, avoided, -1, "");
        for (WrappedGoal goal : mob.goalSelector.getAvailableGoals()) {
            if (!goal.isRunning()) continue;
            if (goal.getGoal() instanceof PanicGoal || goal.getGoal() instanceof AvoidEntityGoal<?>) return new Intent(Kind.FLEE, mob.getLastHurtByMob(), -1, "");
            if (goal.getGoal() instanceof FleeSunGoal) return new Intent(Kind.HIDE, null, -1, "sun");
        }
        LivingEntity target = hunted(mob);
        if (target == null) return hidden(mob) ? new Intent(Kind.HIDE, null, -1, "") : null;
        if (BeyonderMobs.isBeyonder(mob)) {
            MobAbility next = MobCasting.likelyNext(mob, sl);
            if (next != null) return new Intent(Kind.CAST, next.isSupport() ? null : target, -1, next.name());
        }
        ItemStack weapon = mob.getMainHandItem();
        if (weapon.getItem() instanceof ProjectileWeaponItem) return new Intent(Kind.SHOOT, target, -1, weapon.getHoverName().getString());
        if (mob instanceof RangedAttackMob && !MobSpells.inMelee(mob, target)) return new Intent(Kind.SHOOT, target, -1, "");
        return new Intent(Kind.STRIKE, target, untilItStrikes(mob, target), "");
    }

    /** A player's mind is read from their hands, their eyes and what they did last. */
    private static @Nullable Intent guessed(Player player, ServerLevel sl) {
        if (player instanceof ServerPlayer one && Fleeing.fleeing(one)) return new Intent(Kind.FLEE, Spells.nearest(Fleeing.hunters(one, PLAYER_AIM), one), -1, "");
        if (hidden(player)) return new Intent(Kind.HIDE, null, -1, "");
        LivingEntity eyed = eyed(player);
        if (eyed != null && Spells.isEnemy(player, eyed)) {
            Casts.Cast last = Casts.last(player);
            if (last != null && sl.getGameTime() - last.time() <= LAST_CAST) return new Intent(Kind.CAST, eyed, -1, last.name());
            if (player.getMainHandItem().getItem() instanceof ProjectileWeaponItem) return new Intent(Kind.SHOOT, eyed, -1, player.getMainHandItem().getHoverName().getString());
            boolean fighting = player.getLastHurtMob() != null && player.tickCount - player.getLastHurtMobTimestamp() <= FIGHTING;
            if (fighting || player.distanceTo(eyed) <= PLAYER_REACH) return new Intent(Kind.STRIKE, eyed, player.distanceTo(eyed) <= PLAYER_REACH ? HALF_A_SECOND : -1, "");
        }
        return player.isCrouching() ? new Intent(Kind.HIDE, null, -1, "") : null;
    }

    private static @Nullable LivingEntity eyed(LivingEntity looker) {
        return looker.level() instanceof ServerLevel sl ? AimCreature.pick(looker, sl, PLAYER_AIM, AIM_ANGLE) : null;
    }

    private static @Nullable LivingEntity meant(LivingEntity creature, @Nullable LivingEntity target) {
        return target != null || !(creature instanceof Player) ? target : eyed(creature);
    }

    private static boolean hidden(LivingEntity one) {
        return Concealment.isHidden(one) || one.isInvisible();
    }

    /** Whom a mob hunts, also those that keep it in a brain; null when it hunts nobody. */
    private static @Nullable LivingEntity hunted(Mob mob) {
        LivingEntity target = mob.getTarget();
        if (target == null && mob.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET)) target = mob.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
        return target != null && target.isAlive() && target.level() == mob.level() ? target : null;
    }

    /** Ticks until its hands reach this one, from how far it still has to come and how fast it walks (-1: it cannot walk). */
    public static int untilItStrikes(Mob mob, LivingEntity target) {
        double gap = Math.max(0, mob.distanceTo(target) - (mob.getBbWidth() + target.getBbWidth()) / 2);
        if (gap <= AT_ARMS_LENGTH) return HALF_A_SECOND;
        double pace = mob.getAttributes().hasAttribute(Attributes.MOVEMENT_SPEED) ? mob.getAttributeValue(Attributes.MOVEMENT_SPEED) * 0.45 : 0.1;
        return pace < 0.01 ? -1 : HALF_A_SECOND + (int) Math.min(400, (gap - AT_ARMS_LENGTH) / pace);
    }

    // =========================
    // Answering
    // =========================

    /** What to do about it, in one short sentence: "It prepares Fire Charge. Interrupt it." */
    public static String advice(LivingEntity viewer, LivingEntity creature, ServerLevel sl) {
        Intent intent = of(creature, sl);
        for (Advice advice : ADVICE) {
            String text = advice.give(viewer, creature, intent, sl);
            if (text != null) return text;
        }
        boolean one = creature instanceof Player, you = intent.means(viewer);
        String it = one ? "They" : "It", them = one ? "them" : "it", their = one ? "their" : "its", are = one ? "are" : "is", s = one ? "" : "s";
        String whom = you ? " you" : intent.at == null ? "" : " " + intent.at.getName().getString();
        return switch (intent.kind) {
            case STRIKE -> !you ? it + " will strike" + whom + ". " + (one ? "Their" : "Its") + " back is open."
                    : creature.distanceTo(viewer) > PLAYER_REACH ? it + " mean" + s + " to strike you. Do not let " + them + " come close."
                    : it + " will strike you. Step back, or raise a shield.";
            case SHOOT -> you ? it + " will shoot you. Get behind something, or get close." : it + " will shoot" + whom + ". Close in on " + them + ".";
            case CAST -> intent.underWay() ? it + " prepare" + s + " " + (intent.what.isEmpty() ? "something" : intent.what) + ". Interrupt " + them + "."
                    : it + " will cast" + (intent.what.isEmpty() ? "" : " " + intent.what) + ". " + (you ? "Get out of " + their + " sight, or silence " + them + "." : "Silence " + them + ".");
            case BURST -> creature.distanceTo(viewer) <= PLAYER_REACH ? it + " " + are + " about to burst. Run." : it + " " + are + " about to burst. Stay where you are.";
            case FLEE -> it + " want" + s + " to get away. Cut " + them + " off, or let " + them + " go.";
            case HEAL -> it + " " + are + " mending " + (one ? "themselves" : "itself") + ". Do not let " + them + " finish.";
            case HIDE -> intent.what.equals("sun") ? "It hides from the sun. Drag it out." : it + " hope" + s + " you have not seen " + them + ". You have.";
            case GUARD -> it + " wait" + s + " behind a shield. Go round it.";
            case WANDER -> intent.what.equals("asleep") ? it + " " + are + " asleep. Your first blow is free." : it + " mean" + s + " nobody any harm. Walk past.";
        };
    }

    /**
     * Whatever this one had begun comes to nothing: a drawn bow, a spell half cast, a performance, a burning fuse. For 'hush' ticks it
     * can begin no power (status/Silence; as long as you say: put Spells.holdLength on it yourself). It may start again after that.
     */
    public static void breakOff(LivingEntity creature, ServerLevel sl, int hush) {
        creature.stopUsingItem();
        Performance performance = Performance.of(creature);
        if (performance != null) performance.breakOff();
        if (hush > 0) Silence.apply(creature, hush);                                 // ends channels, and what mobs wind up
        if (!(creature instanceof Mob mob)) return;
        for (WrappedGoal goal : List.copyOf(mob.goalSelector.getAvailableGoals())) if (goal.isRunning()) goal.stop();
        if (mob instanceof Creeper creeper && creeper.getSwellDir() > 0) {
            creeper.setSwellDir(-1);
            Later.times(sl, 1, 1, Math.max(1, hush), i -> {
                if (creeper.isAlive()) creeper.setSwellDir(-1);
            });
        }
    }
}
