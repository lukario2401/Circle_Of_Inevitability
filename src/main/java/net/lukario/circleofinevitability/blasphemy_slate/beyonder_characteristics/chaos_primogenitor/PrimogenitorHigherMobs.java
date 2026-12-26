package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Offspring;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.mount.Coach;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Unborn;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Keys 5 to 7 of the Chaos Primogenitor Pathway as a Beyonder mob casts them (MobKit), and how one of Sequence 5 to 0 fights. MobAbilities
 * calls register() once, after keys 1 to 4 (PrimogenitorMobs). Each shows what it is about to do, and each has an answer:
 *
 *   5  It flies, curses three times, then draws a deep breath and shrieks: get behind something, or more than 20 blocks away. Then it is out
 *      of breath and stands on the ground for a while. Its egg can be broken
 *   4  It unfolds the Wilderness, keeps away, and lets the dead do the work: walk to the edge
 *   3  It holds out its arms and lets itself be hit. What it was fed is what it cries with: use steel, or something you can live with
 *   2  The world strikes back (PrimogenitorWorld). Giants get up, and a pillar falls on a marked place: step out of the ring
 *   1  Flesh that does not stop growing, and a hand on your life: break its sight within three seconds
 *   0  Attacks that live, sins that count: do nothing for a while. The Next Universe once in its life, below half health: put it out
 *
 * Two rules hold for all of them. Only one thing that kills is under way at a time (isBusy), and only one thing that turns harm back
 * (isDefended). And whoever strikes a child of theirs breaks off what the parent was winding up (breaksOff), and has the parent to deal with.
 */
public final class PrimogenitorHigherMobs {

    private static final String P = ChaosPrimogenitor.PATHWAY;

    // =========================
    // Numbers
    // =========================

    // 5: Banshee
    static final int CURSE_COOLDOWN = 60, SHRIEK_COOLDOWN = 500, WINGS_COOLDOWN = 300, FEATHERS_COOLDOWN = 140, SUMMON_COOLDOWN = 900;
    /** After a shriek its wings fold so soon, and stay folded so long: time for a sword. */
    static final int LANDS_AFTER = 10, OUT_OF_BREATH = 160;
    private static final float EGG_UNDER = 0.7f;
    private static final String LAID = "ChaosPrimogenitorLaidAnEgg";

    // 4: Madame
    static final int PARAMITA_COOLDOWN = 2600, CARRIAGE_COOLDOWN = 900, DEW_COOLDOWN = 900, RAISE_COOLDOWN = 800, FORM_COOLDOWN = 2400;
    private static final double DRIVES_FROM = 10, GRAVES = 16;
    /** It gets out after so long. */
    static final int RIDES = 200;
    private static final float DEW_UNDER = 0.6f, FORM_UNDER = 0.5f;

    // 3: Divine Mother
    /** It stands there with open arms, and does nothing else. The light goes on eating after that. */
    static final int OPEN_ARMS = 200, CRY_WARNING = 60;
    private static final int CONCEPTION_COOLDOWN = 1400, CRY_COOLDOWN = 200, CRY_WORKS = 60;

    // 2: the Supreme
    /** So long the place is marked before the pillar begins to fall. */
    static final int PILLAR_WARNING = 24;
    private static final int PILLAR_COOLDOWN = 700, SPIRIT_COOLDOWN = 500;
    private static final double GIANT_BESIDE = 3;

    // 1: the Valley God
    static final int GRIP = 60;
    static final double GRIP_REACH = 32;
    /** Whoever would die of it is only taken by the life once so little of it is left. */
    private static final float GRIP_UNDER = 0.5f;
    private static final int REVOKE_COOLDOWN = 1200, GROWS_COOLDOWN = 900, RISES_COOLDOWN = 1200, SELF_COOLDOWN = 1200;
    /** Everything of its is there twice only when there is something: so many at least. */
    private static final int WORTH_DIVIDING = 2;

    // 0: the Chaos Primogenitor
    private static final int LIVES_COOLDOWN = 1000, SIN_COOLDOWN = 1600, UNBORN_COOLDOWN = 1600;
    private static final float UNIVERSE_UNDER = 0.5f;
    private static final String HAD_UNIVERSE = "ChaosPrimogenitorHadItsUniverse";

    private static final int LOOKS_EVERY = 10;
    private static final double TELLS = 48;
    private static final int OLD_RED = 0x8E1B2B;
    private static final String STILL = "chaos_primogenitor_stands_still";

    // =========================
    // What each of them is doing
    // =========================

    /** It winds something up, or stands with open arms, and begins nothing else until then. warned: it is the warning of something that has not begun yet. */
    private record Winding(long until, boolean warned) {}

    private static final Map<UUID, Winding> WINDING = PlayerMap.clearedOn(PlayerMap.Clear.DEATH);
    /** Until when something that kills is under way, until when harm is turned back, and until when it does not fly. */
    private static final Map<UUID, Long> KILLS = PlayerMap.clearedOn(PlayerMap.Clear.DEATH), DEFENDED = PlayerMap.clearedOn(PlayerMap.Clear.DEATH), GROUNDED = PlayerMap.clearedOn(PlayerMap.Clear.DEATH);
    /** The child of each parent that was struck last (Thornlings are nobody in particular): when it is dead, that is the one it can bring back. */
    private static final Map<UUID, Mob> STRUCK = PlayerMap.clearedOn(PlayerMap.Clear.DEATH);

    private PrimogenitorHigherMobs() {}

    /** Once, from MobAbilities. */
    public static void register() {
        banshee();
        madame();
        mother();
        supreme();
        valleyGod();
        primogenitor();
        MobCasting.addBlocker((mob, ability) -> P.equals(ability.pathway()) && isWindingUp(mob));
        PrimogenitorChildren.addHurtListener((child, parent, by, sl) -> {
            if (parent instanceof Mob && !PrimogenitorChildren.isThornling(Offspring.get(child))) STRUCK.put(parent.getUUID(), child);
        });
    }

    private static boolean lasts(Map<UUID, Long> map, LivingEntity mob) {
        return map.getOrDefault(mob.getUUID(), 0L) > mob.level().getGameTime();
    }

    /** At least so many ticks more. */
    private static void put(Map<UUID, Long> map, LivingEntity mob, int ticks) {
        map.merge(mob.getUUID(), mob.level().getGameTime() + ticks, Math::max);
    }

    /** It breathes in, takes aim, or holds out its arms. */
    static boolean isWindingUp(LivingEntity mob) {
        Winding now = WINDING.get(mob.getUUID());
        return now != null && now.until > mob.level().getGameTime() || PrimogenitorBanshee.isBreathingIn(mob);
    }

    /** Something of its that kills is under way: no other begins. The Wilderness, the walking stone and the oak are such things by themselves. */
    static boolean isBusy(LivingEntity mob) {
        int shape = PrimogenitorForms.current(mob);
        return isWindingUp(mob) || lasts(KILLS, mob) || PrimogenitorUniverse.isUp(mob) || PrimogenitorParamita.isUnfolded(mob)
                || shape == ChaosPrimogenitor.SUPREME || shape == ChaosPrimogenitor.VALLEY_GOD;
    }

    /** Harm done to it turns back already, or cannot land: one such thing at a time. */
    static boolean isDefended(LivingEntity mob) {
        return lasts(DEFENDED, mob) || PrimogenitorConception.isWaiting(mob) || PrimogenitorForms.current(mob) == ChaosPrimogenitor.PRIMOGENITOR;
    }

    /** It is somewhere it does not leave: its Wilderness, its carriage, under its universe. */
    private static boolean isSettled(LivingEntity mob) {
        return PrimogenitorParamita.isUnfolded(mob) || PrimogenitorUniverse.isUp(mob) || PrimogenitorCarriage.of(mob) != null;
    }

    private static void tell(LivingEntity target, String words) {
        Spells.tell(target, Component.literal(words));
    }

    /** Everyone it fights within reach of this hears of it. */
    private static void tellAll(Mob mob, ServerLevel sl, double reach, String words) {
        for (LivingEntity one : MobSpells.enemiesAround(mob, sl, mob.position(), reach)) if (one instanceof Player) tell(one, words);
    }

    // =========================
    // A warning first
    // =========================

    /** It stands where it is and begins nothing else for so long. */
    private static Winding standsStill(Mob mob, int ticks, boolean warned) {
        Winding now = new Winding(mob.level().getGameTime() + ticks, warned);
        WINDING.put(mob.getUUID(), now);
        Root.applyOwned(mob, STILL, ticks, Set.of(RootRestriction.MOVE, RootRestriction.JUMP));
        return now;
    }

    /** What it is about to do is shown for so long, and then it happens, unless it was held, killed or broken off meanwhile. 'works': for how long the thing itself goes on. */
    private static void warns(Mob mob, ServerLevel sl, int ticks, int works, Runnable shown, Runnable then) {
        Winding now = standsStill(mob, ticks, true);
        put(KILLS, mob, ticks + works);
        Later.repeat(sl, LOOKS_EVERY, ticks, tick -> {
            if (!MobSpells.casterStillHere(mob, sl) || WINDING.get(mob.getUUID()) != now) return false;
            shown.run();
            return true;
        });
        Later.run(sl, ticks, () -> {
            if (!WINDING.remove(mob.getUUID(), now) || !MobSpells.casterStillHere(mob, sl) || Root.has(mob, RootRestriction.ABILITIES)) return;
            then.run();
        });
    }

    /** A child of its was struck: whatever it was winding up comes to nothing, and it walks again. */
    static void breaksOff(Mob mob) {
        Winding was = WINDING.remove(mob.getUUID());
        if (was != null && was.warned) KILLS.remove(mob.getUUID());
        Root.removeOwned(mob, STILL);
    }

    // =========================
    // 5: Banshee
    // =========================

    private static void banshee() {
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Wings", ChaosPrimogenitor.BANSHEE, WINGS_COOLDOWN, 32).entry("wings").weight(30)
                .when((mob, target, sl) -> mob.onGround() && !PrimogenitorBanshee.hasWings(mob) && !lasts(GROUNDED, mob) && !isSettled(mob) && !PrimogenitorForms.isIn(mob) && !PrimogenitorMobs.isAngry(mob))
                .cast((mob, target, sl) -> {
                    if (PrimogenitorBanshee.hasWings(mob)) return false;
                    PrimogenitorBanshee.unfold(mob, sl);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Weakening Curse", ChaosPrimogenitor.BANSHEE, CURSE_COOLDOWN, PrimogenitorBanshee.CURSE_REACH).entry("weakening_curse").weight(40).sight()
                .when((mob, target, sl) -> PrimogenitorBanshee.stacks(target) < PrimogenitorBanshee.CURSES)
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    PrimogenitorBanshee.curse(mob, target, sl);
                    if (PrimogenitorBanshee.stacks(target) == PrimogenitorBanshee.CURSES) tell(target, "Three of its curses are on you. When it draws a deep breath, get behind something, or more than 20 blocks away.");
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.SNEAK, "Death Shriek", ChaosPrimogenitor.BANSHEE, SHRIEK_COOLDOWN, PrimogenitorBanshee.SHRIEK_REACH).entry("death_shriek").weight(60).sight()
                .when((mob, target, sl) -> !isBusy(mob) && PrimogenitorBanshee.stacks(target) >= PrimogenitorBanshee.CURSES)
                .cast(PrimogenitorHigherMobs::shrieks));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Feathers", ChaosPrimogenitor.BANSHEE, FEATHERS_COOLDOWN, PrimogenitorBanshee.FEATHERS_REACH).entry("feathers").weight(14).sight()
                .when((mob, target, sl) -> !isBusy(mob))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    PrimogenitorBanshee.throwFeathers(mob, target, sl);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.SNEAK, "Evil Summoning", ChaosPrimogenitor.BANSHEE, SUMMON_COOLDOWN, 32).entry("evil_summoning").weight(14)
                .when((mob, target, sl) -> PrimogenitorSummons.of(mob).isEmpty() && !PrimogenitorParamita.isUnfolded(mob))
                .cast((mob, target, sl) -> {
                    List<PrimogenitorSummons.Kind> can = PrimogenitorSummons.KINDS.stream().filter(kind -> MobSpells.hasSequence(mob, kind.from())).toList();
                    return !can.isEmpty() && !PrimogenitorSummons.call(mob, can.get(mob.getRandom().nextInt(can.size())), target, sl).isEmpty();
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.SNEAK, "Rebirth", ChaosPrimogenitor.BANSHEE, 2400, 32).entry("rebirth").weight(16)
                .when((mob, target, sl) -> MobSpells.hurt(mob, EGG_UNDER) && !hasDone(mob, LAID))
                .cast((mob, target, sl) -> {
                    if (hasDone(mob, LAID) || !PrimogenitorBanshee.layEgg(mob, mob, sl)) return false;
                    mob.getPersistentData().putBoolean(LAID, true);
                    tell(target, "It has laid an egg, for itself. Break it, or it will hatch from it when it dies.");
                    return true;
                }));
    }

    private static boolean hasDone(Mob mob, String once) {
        return mob.getPersistentData().getBooleanOr(once, false);
    }

    /** The deep breath, the shriek, and then it comes down and has none left for its wings. */
    static boolean shrieks(Mob mob, LivingEntity target, ServerLevel sl) {
        MobSpells.face(mob, target);
        if (!PrimogenitorBanshee.drawBreath(mob, sl)) return false;
        put(KILLS, mob, PrimogenitorBanshee.BREATH + LANDS_AFTER);
        tell(target, "It draws a deep breath.");
        Later.run(sl, PrimogenitorBanshee.BREATH + LANDS_AFTER, () -> {
            put(GROUNDED, mob, OUT_OF_BREATH);
            PrimogenitorBanshee.fold(mob);
        });
        return true;
    }

    // =========================
    // 4: Madame
    // =========================

    private static void madame() {
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Paramita", ChaosPrimogenitor.MADAME, PARAMITA_COOLDOWN, 28).entry("paramita").weight(40)
                .when((mob, target, sl) -> !isBusy(mob) && !isSettled(mob) && !isDefended(mob) && !PrimogenitorForms.isIn(mob) && !PrimogenitorMobs.isAngry(mob))
                .cast((mob, target, sl) -> {
                    if (PrimogenitorParamita.isUnfolded(mob)) return false;
                    PrimogenitorBanshee.fold(mob);
                    PrimogenitorParamita.unfold(mob, sl);
                    tellAll(mob, sl, TELLS, "It has unfolded its Wilderness. Two of the dead get up every 5 seconds: walk to the edge.");
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.SNEAK, "Carriage", ChaosPrimogenitor.MADAME, CARRIAGE_COOLDOWN, 32).entry("carriage").weight(14).sight()
                .when((mob, target, sl) -> mob.distanceTo(target) >= DRIVES_FROM && mob.onGround() && !mob.isPassenger() && !isBusy(mob) && !isSettled(mob) && !PrimogenitorForms.isIn(mob) && !PrimogenitorBanshee.hasWings(mob))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    if (!PrimogenitorCarriage.call(mob, sl)) return false;
                    put(KILLS, mob, RIDES);
                    tell(target, "Its carriage comes straight at you. Step aside.");
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Pomelo Sago", ChaosPrimogenitor.MADAME, DEW_COOLDOWN, 32).entry("pomelo_sago").weight(14)
                .when((mob, target, sl) -> MobSpells.hurtFriend(mob, sl, PrimogenitorMadame.DEW_RADIUS, DEW_UNDER) != null)
                .cast((mob, target, sl) -> {
                    PrimogenitorMadame.shake(mob, sl);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.SNEAK, "Resurrection", ChaosPrimogenitor.MADAME, RAISE_COOLDOWN, 32).entry("resurrection").weight(14)
                .when((mob, target, sl) -> MobKit.canSummon(mob) && graveNear(mob, sl) != null)
                .cast((mob, target, sl) -> {
                    Vec3 grave = graveNear(mob, sl);
                    return grave != null && PrimogenitorMadame.raise(mob, sl, grave) != null;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.SNEAK, "Mythical Form", ChaosPrimogenitor.MADAME, FORM_COOLDOWN, 32).entry("mythical_form").weight(24)
                .when((mob, target, sl) -> MobSpells.hurt(mob, FORM_UNDER) && !PrimogenitorForms.isIn(mob) && !isBusy(mob) && !isSettled(mob) && !isDefended(mob))
                .cast(PrimogenitorHigherMobs::changes));
    }

    /** Where something died that could get up again. */
    private static @Nullable Vec3 graveNear(Mob mob, ServerLevel sl) {
        List<Fallen.Body> bodies = Fallen.near(sl, mob.position(), GRAVES, PrimogenitorMadame.DEAD_FOR);
        return bodies.isEmpty() ? null : bodies.getFirst().where();
    }

    /** What kills it does not begin while it changes. */
    private static boolean changes(Mob mob, LivingEntity target, ServerLevel sl) {
        if (!PrimogenitorForms.take(mob, sl)) return false;
        PrimogenitorBanshee.fold(mob);
        put(KILLS, mob, CRY_WARNING);
        tellAll(mob, sl, TELLS, warningOf(PrimogenitorForms.current(mob)));
        return true;
    }

    private static String warningOf(int shape) {
        String time = " for " + PrimogenitorForms.MOB_TICKS / 20 + " seconds.";
        return switch (shape) {
            case ChaosPrimogenitor.PRIMOGENITOR -> "It sleeps, and whatever strikes it is born and turns on you," + time + " Strike nothing, and stay 32 blocks away: it turns over in its sleep.";
            case ChaosPrimogenitor.VALLEY_GOD -> "It has taken root. Every 2 seconds its roots strike whoever is within 48 blocks," + time + " It cannot follow you.";
            case ChaosPrimogenitor.SUPREME -> "It holds up the sky" + time + " No blow takes more than a tenth of its health, and the ground breaks under its steps: keep away from its feet.";
            case ChaosPrimogenitor.MOTHER -> "She is whole" + time + " Every 4 seconds a seed falls on you, and what you cast feeds her twice as well: use steel, and keep milk or fire at hand.";
            default -> "One half of it is not there yet. Every 4 seconds a seed falls on you" + time + " Milk or fire kills them.";
        };
    }

    // =========================
    // 3: Divine Mother
    // =========================

    private static void mother() {
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Divine Conception", ChaosPrimogenitor.MOTHER, CONCEPTION_COOLDOWN, 32).entry("divine_conception").weight(30)
                .when((mob, target, sl) -> !isBusy(mob) && !isSettled(mob) && !isDefended(mob) && PrimogenitorConception.nature(mob).isEmpty() && !PrimogenitorMobs.isAngry(mob))
                .cast((mob, target, sl) -> opensArms(mob, sl)));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.SNEAK, "First Cry", ChaosPrimogenitor.MOTHER, CRY_COOLDOWN, 32).entry("first_cry").weight(50)
                .when((mob, target, sl) -> !isBusy(mob) && !PrimogenitorConception.nature(mob).isEmpty())
                .cast((mob, target, sl) -> criesSoon(mob, sl)));
    }

    /** It comes down, holds out its arms, and lets everybody strike it for ten seconds. */
    static boolean opensArms(Mob mob, ServerLevel sl) {
        if (!PrimogenitorConception.conceive(mob, sl)) return false;
        PrimogenitorBanshee.fold(mob);
        mob.getNavigation().stop();
        standsStill(mob, OPEN_ARMS, false);
        tellAll(mob, sl, TELLS, "It holds out its arms and lets you strike it. Shots, flames and abilities feed what it holds, and it will cry with what you gave it: use steel, or something you can live with.");
        return true;
    }

    /** The little god takes a breath: three seconds to get ready for what it was fed. */
    static boolean criesSoon(Mob mob, ServerLevel sl) {
        String nature = PrimogenitorConception.nature(mob);
        PrimogenitorNatures.Nature its = PrimogenitorNatures.byId(nature);
        if (its == null) return false;
        tellAll(mob, sl, its.reach, "The " + its.name + " in its arms takes a breath. " + READY.getOrDefault(nature, "Get " + (int) its.reach + " blocks away."));
        warns(mob, sl, CRY_WARNING, CRY_WORKS, () -> PrimogenitorFx.birthLight(sl, PrimogenitorFx.chest(mob), 2 * PrimogenitorFx.tall(mob), LOOKS_EVERY + 4, 0),
                () -> PrimogenitorConception.cry(mob, sl));
        return true;
    }

    /** What helps against each cry. One line for each nature. */
    private static final Map<String, String> READY = Map.of(
            "sun", "The undead and evil will burn, and nothing stays hidden.",
            "storm", "Lightning will find you within 32 blocks: heal first, or run.",
            "winter", "Frost will find you within 32 blocks and hold you: heal first, or run.",
            "night", "You will sleep for 5 seconds within 32 blocks: run, or put something between you and its children.",
            "grave", "Whoever is almost dead dies, and everyone loses a fifth: heal now.",
            "war", "Your weapon will turn in your hand, within 32 blocks: heal first, or run.",
            "stars", "A door will open under you within 32 blocks: heal first, or run.",
            "fate", "It will be how it was 6 seconds ago.",
            "mind", "You will let your arms hang for 6 seconds within 32 blocks: get away from it and its children.");

    // =========================
    // 2: the Supreme
    // =========================

    private static void supreme() {
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Broken Pillar", ChaosPrimogenitor.SUPREME, PILLAR_COOLDOWN, 32).entry("broken_pillar").weight(20)
                .when((mob, target, sl) -> !isBusy(mob) && !PrimogenitorReality.pillarStands(mob))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    pillar(mob, MobSpells.groundUnder(mob, sl, target), sl);
                    tell(target, "A pillar of the sky comes down on the ring. Step out of it.");
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.SNEAK, "All Things Have Spirit", ChaosPrimogenitor.SUPREME, SPIRIT_COOLDOWN, PrimogenitorReality.SPIRIT_REACH).entry("all_things_have_spirit").weight(22).sight()
                .when((mob, target, sl) -> PrimogenitorReality.giants(mob).size() < giantsAtOnce(mob) || !isBusy(mob) && hasThings(target))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    if (PrimogenitorReality.giants(mob).size() < giantsAtOnce(mob) && giantGetsUp(mob, sl)) return true;
                    if (isBusy(mob) || !hasThings(target) || !PrimogenitorReality.wake(PrimogenitorReality.at(mob, target, sl)).isEmpty()) return false;
                    put(KILLS, mob, PrimogenitorArms.OUT_TICKS);
                    return true;
                }));
    }

    /** One giant, two from Sequence 1. */
    static int giantsAtOnce(Mob mob) {
        return MobSpells.hasSequence(mob, ChaosPrimogenitor.VALLEY_GOD) ? 2 : 1;
    }

    private static boolean hasThings(LivingEntity target) {
        return PrimogenitorArms.isArmed(target) || PrimogenitorArms.pieces(target) > 0;
    }

    /** The place is marked where the target stands now, and does not follow it. */
    static void pillar(Mob mob, Vec3 at, ServerLevel sl) {
        warns(mob, sl, PILLAR_WARNING, PrimogenitorReality.PILLAR_FALLS + 20,
                () -> PrimogenitorFx.spreading(sl, PrimogenitorFx.ROUND_SMOKE.color(PrimogenitorFx.tint(220, PrimogenitorFx.DUST)).width(1).lifetime(LOOKS_EVERY + 2), at, PrimogenitorReality.PILLAR_HITS, 1),
                () -> PrimogenitorReality.dropPillar(mob, at, sl));
    }

    /** The ground beside it gets up. */
    private static boolean giantGetsUp(Mob mob, ServerLevel sl) {
        Vec3 beside = Spells.freeSpotNear(mob, sl, mob.position(), Spells.flatLook(mob), GIANT_BESIDE);
        Vec3 at = Spells.groundAt(mob, sl, beside == null ? mob.position() : beside);
        BlockPos under = BlockPos.containing(at.x, at.y - 0.2, at.z);
        if (sl.getBlockState(under).isAir() || PrimogenitorReality.wakeGiant(mob, under, at, sl) == null) return false;
        PrimogenitorFxHighest.spiritWakes(mob, sl, at);
        return true;
    }

    // =========================
    // 1: the Valley God
    // =========================

    private static void valleyGod() {
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Proliferate", ChaosPrimogenitor.VALLEY_GOD, GROWS_COOLDOWN, 32).entry("proliferate").weight(18).sight()
                .when((mob, target, sl) -> !isBusy(mob))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    if (own(mob) >= WORTH_DIVIDING && PrimogenitorValley.divide(mob, sl)) return true;
                    PrimogenitorValley.overgrow(mob, target, sl);
                    put(KILLS, mob, PrimogenitorValley.GROWS);
                    tell(target, "Your flesh does not stop growing, for 10 seconds. You are slower with each of them: get away from its children now.");
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.SNEAK, "Revoke Life", ChaosPrimogenitor.VALLEY_GOD, REVOKE_COOLDOWN, GRIP_REACH).entry("revoke_life").weight(16).sight()
                .when((mob, target, sl) -> !isBusy(mob) && (!PrimogenitorValley.dies(mob, target) || MobSpells.hurt(target, GRIP_UNDER)))
                .cast((mob, target, sl) -> {
                    takesHold(mob, target, sl);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "True Resurrection", ChaosPrimogenitor.VALLEY_GOD, RISES_COOLDOWN, 32).entry("true_resurrection").weight(24)
                .when((mob, target, sl) -> lostChild(mob) != null)
                .cast((mob, target, sl) -> bringsBack(mob, sl) != null));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.SNEAK, "Another Self", ChaosPrimogenitor.VALLEY_GOD, SELF_COOLDOWN, 32).entry("another_self").weight(12).sight()
                .when((mob, target, sl) -> !isBusy(mob) && !PrimogenitorValley.isAnother(target) && !isPet(target))
                .cast((mob, target, sl) -> {
                    if (isPet(target)) return false;
                    MobSpells.face(mob, target);
                    if (!PrimogenitorValley.wakeAnother(mob, target, sl).isEmpty()) return false;
                    if (target instanceof Player) put(KILLS, mob, PrimogenitorValley.SELF_PLAYER);       // whoever cannot strike back is not struck down either
                    return true;
                }));
    }

    /** Children, summons and giants. */
    private static int own(Mob mob) {
        return PrimogenitorChildren.of(mob).size() + PrimogenitorSummons.of(mob).size() + PrimogenitorReality.giants(mob).size();
    }

    /** Nobody loses a pet for good to a mob. */
    private static boolean isPet(LivingEntity one) {
        return one instanceof OwnableEntity owned && owned.getOwnerReference() != null;
    }

    /** A red thread runs from their heart to its hand. After three seconds it pulls, if it still sees them. */
    static void takesHold(Mob mob, LivingEntity target, ServerLevel sl) {
        MobSpells.face(mob, target);
        tell(target, "It has taken hold of your life. Break its sight within three seconds, or strike one of its children.");
        warns(mob, sl, GRIP, 20, () -> {
            if (!holds(mob, target, sl)) return;
            MobSpells.face(mob, target);
            PrimogenitorFx.thread(sl, PrimogenitorFx.heart(target), PrimogenitorFx.hand(mob), OLD_RED, 0.3f, LOOKS_EVERY + 2);
        }, () -> {
            if (holds(mob, target, sl)) PrimogenitorValley.revoke(mob, target, sl);
            else tell(target, "The thread tears.");
        });
    }

    private static boolean holds(Mob mob, LivingEntity target, ServerLevel sl) {
        return target.isAlive() && target.level() == sl && mob.distanceTo(target) <= GRIP_REACH && mob.hasLineOfSight(target);
    }

    /** The child of its that was struck last, if it died of it and is not back. */
    private static @Nullable Mob lostChild(Mob mob) {
        Mob child = STRUCK.get(mob.getUUID());
        return child != null && child.isDeadOrDying() && child.level() == mob.level() && PrimogenitorChildren.taken(mob) < PrimogenitorChildren.room(mob) ? child : null;
    }

    /** It stands there again, grown up. */
    static @Nullable Mob bringsBack(Mob mob, ServerLevel sl) {
        Mob lost = lostChild(mob);
        if (lost == null) return null;
        STRUCK.remove(mob.getUUID());
        Mob back = PrimogenitorChildren.born(mob, lost, sl, lost.position());
        if (back == null) return null;
        PrimogenitorChildren.growUp(back, sl);
        PrimogenitorFxHighest.trulyRises(back, sl);
        return back;
    }

    // =========================
    // 0: the Chaos Primogenitor
    // =========================

    private static void primogenitor() {
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "The Attack Lives", ChaosPrimogenitor.PRIMOGENITOR, LIVES_COOLDOWN, 32).entry("the_attack_lives").weight(18)
                .when((mob, target, sl) -> !isDefended(mob) && !PrimogenitorUniverse.isUp(mob))
                .cast((mob, target, sl) -> {
                    PrimogenitorSin.attacksComeAlive(mob, sl);
                    put(DEFENDED, mob, PrimogenitorSin.LIVES_TICKS);
                    tellAll(mob, sl, TELLS, "For 15 seconds whatever you throw at it is born, and turns on you. Do not attack it.");
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.SNEAK, "Original Sin", ChaosPrimogenitor.PRIMOGENITOR, SIN_COOLDOWN, 32).entry("original_sin").weight(18)
                .when((mob, target, sl) -> !isDefended(mob) && !PrimogenitorUniverse.isUp(mob))
                .cast((mob, target, sl) -> {
                    PrimogenitorSin.wakeSin(mob, sl);
                    put(DEFENDED, mob, PrimogenitorSin.SIN_TICKS);
                    tellAll(mob, sl, PrimogenitorSin.SIN_RADIUS, "For 30 seconds every harm done within 64 blocks counts against whoever does it. Whoever does none is not touched.");
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Unborn", ChaosPrimogenitor.PRIMOGENITOR, UNBORN_COOLDOWN, PrimogenitorUnborn.RANGE).entry("unborn").weight(12).sight()
                .when((mob, target, sl) -> !isBusy(mob) && !isDefended(mob) && !Unborn.isGoing(target) && !isPet(target))
                .cast((mob, target, sl) -> {
                    if (isPet(target)) return false;
                    MobSpells.face(mob, target);
                    if (!PrimogenitorUnborn.undo(mob, target, sl)) return false;                       // it tells them itself
                    int ticks = PrimogenitorUnborn.STEPS * PrimogenitorUnborn.STEP_TICKS;
                    PrimogenitorBanshee.fold(mob);
                    standsStill(mob, ticks, false);
                    put(KILLS, mob, ticks + PrimogenitorUnborn.EGG_TICKS);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.SNEAK, "The Next Universe", ChaosPrimogenitor.PRIMOGENITOR, 6000, 48).entry("the_next_universe").weight(200)
                .when((mob, target, sl) -> MobSpells.hurt(mob, UNIVERSE_UNDER) && !hasDone(mob, HAD_UNIVERSE) && !isWindingUp(mob) && !lasts(KILLS, mob) && !isDefended(mob)
                        && !PrimogenitorForms.isIn(mob) && PrimogenitorCarriage.of(mob) == null)
                .cast((mob, target, sl) -> universe(mob, sl)));
    }

    /** Once in its life. It stands still under it, so that a sword can reach it, and nothing else of its kills until it is born or put out. */
    static boolean universe(Mob mob, ServerLevel sl) {
        if (hasDone(mob, HAD_UNIVERSE)) return false;
        PrimogenitorBanshee.fold(mob);
        PrimogenitorParamita.fold(mob);                                                            // one or the other
        if (!PrimogenitorUniverse.begin(mob, sl)) return false;
        mob.getPersistentData().putBoolean(HAD_UNIVERSE, true);
        tellAll(mob, sl, PrimogenitorUniverse.REACH, "The next universe grows over its head. Put it out within 40 seconds: it has " + (int) PrimogenitorUniverse.HEALTH
                + " health, and whatever dies near it feeds it. Or be 64 blocks away.");
        return true;
    }

    // =========================
    // With its feet and wings
    // =========================

    /** Every few ticks, from PrimogenitorMobs. angry: a child of its was struck, and it goes for whoever did it. */
    static void moves(Mob mob, ServerLevel sl, boolean angry) {
        LivingEntity target = MobSpells.fightTarget(mob);
        if (PrimogenitorBanshee.hasWings(mob) && (target == null || angry)) PrimogenitorBanshee.fold(mob);
        Coach coach = PrimogenitorCarriage.of(mob);
        if (coach != null && (target == null || coach.tickCount > RIDES)) PrimogenitorCarriage.sendAway(mob);
        if (PrimogenitorUniverse.isUp(mob)) {
            if (!angry) Root.applyOwned(mob, STILL, LOOKS_EVERY, Set.of(RootRestriction.MOVE, RootRestriction.JUMP));
            return;
        }
        PrimogenitorParamita.Land land = PrimogenitorParamita.of(mob);
        if (land == null) return;
        if (land.age() > PrimogenitorParamita.TICKS) PrimogenitorParamita.fold(mob);              // also where a player's would stay longer
        else if (target != null && !angry) PrimogenitorMobs.hangsBack(mob, target);
    }
}
