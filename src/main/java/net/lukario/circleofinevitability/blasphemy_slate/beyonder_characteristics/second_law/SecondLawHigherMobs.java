package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/**
 * Keys 5 to 7 of the Second Law Pathway as a Beyonder mob casts them (SecondLawMobs calls register() once). What they teach:
 * step aside (Certain Death gathers for a second along a line that no longer moves), turn your back (the heartbeat,
 * then the hand), and finish it fast (at Sequence 0 it begins Ragnarok, once, below half health).
 */
final class SecondLawHigherMobs {

    private static final String P = SecondLaw.PATHWAY;
    private static final int COPY_RGB = 0x6E7F4A;

    static final int DECLINE_TICKS = 400;
    static final float RAGNAROK_BELOW = 0.5f;
    static final String RAGNAROK_DONE = "second_law_mob_ragnarok";
    /** It evens things out only when its enemy has this much more of its health left. */
    private static final float EVEN_WORTH = 0.25f;

    private SecondLawHigherMobs() {}

    static void register() {
        childOfDecay();
        doom();
        theEnd();
    }

    // =========================
    // 5: Child Of Decay
    // =========================

    private static void childOfDecay() {
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Rot Away", 5, 500, SecondLawRotting.ROT_RANGE).entry("rot_away").weight(12).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    return SecondLawRotting.startRotting(mob, target, sl);
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.SNEAK, "Dissolve", 5, 700, 24).entry("dissolve")
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.6f) && !SecondLawRotting.isDissolved(mob))
                .cast((mob, target, sl) -> {
                    SecondLawRotting.comeApart(mob, sl);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Divide", 5, 1600, 32).entry("divide")
                .when((mob, target, sl) -> MobKit.canSummon(mob) && Colonies.has(mob, SecondLawBodies.DIVIDE_COLONIES))
                .cast((mob, target, sl) -> {
                    if (!Colonies.spend(mob, SecondLawBodies.DIVIDE_COLONIES)) return false;
                    SecondLawFxHigher.divide(sl, mob, mob.position(), SecondLawBodies.GROW_TICKS);
                    Later.run(sl, SecondLawBodies.GROW_TICKS, () -> {
                        if (MobSpells.casterStillHere(mob, sl)) copy(mob, sl);
                    });
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.SNEAK, "Reservoir", 5, 1200, 32).entry("reservoir")
                .when((mob, target, sl) -> !mob.getPersistentData().getBooleanOr(SecondLawMobs.RETURNED, false) && SecondLawBodies.reservoirOf(mob) == null
                        && Colonies.has(mob, SecondLawBodies.RESERVOIR_COLONIES) && reservoirFor(mob, sl) != null)
                .cast(SecondLawHigherMobs::reservoir));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Burst", 4, 900, SecondLawBodies.BURST_SURE_RADIUS).entry("burst")
                .when((mob, target, sl) -> Colonies.has(mob, SecondLawBodies.BURST_COLONIES))
                .cast((mob, target, sl) -> {
                    if (!Colonies.spend(mob, SecondLawBodies.BURST_COLONIES)) return false;
                    return SecondLawMobs.warn(mob, target, sl, "It swells with light. Get away from it.", () -> {
                        Vec3 spot = target.isAlive() && target.level() == sl ? MobSpells.spotBefore(mob, sl, target) : null;
                        SecondLawBodies.comeApart(mob, sl, spot == null ? mob.position() : spot, false);
                    });
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.SNEAK, "Mythical Form", 4, 1600, 32).entry("mythical_form")
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.7f) && SecondLawForms.shapeOf(mob) == null)
                .cast((mob, target, sl) -> SecondLawForms.start(mob, sl, SecondLawForms.ownShape(mob))));
    }

    /** A weaker one of its own kind for a minute. A creature there should be one of tears off a husk instead. */
    @SuppressWarnings("unchecked")
    private static void copy(Mob mob, ServerLevel sl) {
        EntityType<? extends Mob> type = SecondLawEnd.isBoss(mob) ? EntityTypes.HUSK : (EntityType<? extends Mob>) mob.getType();
        MobKit.summon(mob, sl, type, 1, SecondLawBodies.COPY_TICKS, COPY_RGB, one -> {
            var health = one.getAttribute(Attributes.MAX_HEALTH);
            if (health != null) health.setBaseValue(Math.max(1, mob.getMaxHealth() * SecondLawBodies.COPY_HEALTH));
            one.setHealth(one.getMaxHealth());
        });
    }

    private static @Nullable LivingEntity reservoirFor(Mob mob, ServerLevel sl) {
        LivingEntity sick = SecondLawMobs.hostFor(mob, sl);
        return sick != null ? sick : SecondLawMobs.bystanders(mob, sl).stream().findFirst().orElse(null);
    }

    private static boolean reservoir(Mob mob, LivingEntity target, ServerLevel sl) {
        LivingEntity host = reservoirFor(mob, sl);
        if (host == null || Cases.of(host, mob) == null && !SecondLawMobs.makeIll(mob, host)) return false;
        Colonies.spend(mob, SecondLawBodies.RESERVOIR_COLONIES);
        SecondLawBodies.hide(mob, host, sl);
        Spells.tell(target, Component.literal("It has hidden a part of itself in the " + host.getDisplayName().getString() + ". Kill or burn that one first."));
        return true;
    }

    // =========================
    // 6: Doomed One and Left Hand
    // =========================

    private static void doom() {
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.SNEAK, "Decline", 4, 1000, 32).entry("decline")
                .when((mob, target, sl) -> !SecondLawDecline.isOpen(mob))
                .cast((mob, target, sl) -> SecondLawDecline.open(mob, sl, DECLINE_TICKS)));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Certain Death", 4, 500, SecondLawDoom.DEATH_RANGE).entry("certain_death").weight(12).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    Spells.tell(target, Component.literal("Certain Death. Step aside."));
                    SecondLawDoom.certainDeath(mob, sl, MobSpells.toward(mob, target));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Sure Hit", 4, 500, SecondLawDoom.SURE_RANGE).entry("sure_hit").sight()
                .cast((mob, target, sl) -> SecondLawMobs.warn(mob, target, sl, "The next one cannot miss. Shield yourself or get far away.", () -> {
                    if (target.isAlive() && target.level() == sl && mob.distanceTo(target) <= SecondLawDoom.SURE_RANGE) SecondLawDoom.sureHit(mob, target, sl);
                })));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.SNEAK, "The Left Hand", 3, 900, SecondLawHand.REACH).entry("the_left_hand").weight(14).sight()
                .when((mob, target, sl) -> !SecondLawHand.isRaised(mob))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    if (!SecondLawHand.raise(mob, sl, SecondLawHand.HAND_TICKS)) return false;
                    Spells.tell(target, Component.literal("A heartbeat. Turn your back before the hand opens."));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.SNEAK, "Withering Palm", 3, 500, 24).entry("withering_palm").sight()
                .when((mob, target, sl) -> !SecondLawDoom.isPalmOut(mob))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    SecondLawDoom.holdPalm(mob, sl);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Grave Dirt", 3, 300, 24).entry("grave_dirt").weight(12).sight()
                .when((mob, target, sl) -> SecondLawDoom.hasGround(mob, sl))
                .cast((mob, target, sl) -> {
                    Vec3 way = MobSpells.toward(mob, target);           // where they stand now: whoever moves is missed
                    return SecondLawMobs.warn(mob, target, sl, "It rips up the ground.", () -> SecondLawDoom.graveDirt(mob, sl, way));
                }));
    }

    // =========================
    // 7: time and the end
    // =========================

    private static void theEnd() {
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "The River's Pace", 2, 700, SecondLawTime.PACE_RADIUS).entry("the_rivers_pace").weight(12)
                .when((mob, target, sl) -> SecondLawTime.paceOf(mob) == null)
                .cast((mob, target, sl) -> {
                    boolean ill = Cases.of(target, mob) != null;
                    SecondLawTime.Pace pace = ill && mob.getRandom().nextBoolean() ? SecondLawTime.Pace.FASTER
                            : mob.getRandom().nextBoolean() ? SecondLawTime.Pace.SLOWER : SecondLawTime.Pace.BROKEN;
                    SecondLawTime.flow(mob, sl, pace);
                    Spells.tell(target, Component.literal("Time runs differently round it. Get out of its reach."));
                    return true;
                }));
        // never No Beginning: its Certain Death and its hand would come without their warning
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.SNEAK, "Cut the Moment", 2, 700, SecondLawTime.CUT_RANGE).entry("cut_the_moment").sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    SecondLawTime.noOutcome(mob, target, sl);
                    Spells.tell(target, Component.literal("The next three things you do lead to nothing."));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Old Age", 1, 900, SecondLawAges.OLD_AGE_RANGE).entry("old_age").weight(12).sight()
                .when((mob, target, sl) -> !SecondLawAges.isAging(target))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    return SecondLawAges.oldAge(mob, target, sl);
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.SNEAK, "The Years Fall", 1, 1200, 32).entry("the_years_fall")
                .cast((mob, target, sl) -> {
                    SecondLawAges.yearsFall(mob, sl);
                    Spells.tell(target, Component.literal("A year passes here with every second. Get out of the circle."));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.SNEAK, "It Is Obsolete", 1, 900, SecondLawAges.OBSOLETE_RANGE).entry("it_is_obsolete").sight()
                .when((mob, target, sl) -> !SecondLawAges.thingsAround(mob, sl).isEmpty())
                .cast(SecondLawHigherMobs::obsolete));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "The Arrow", 0, 1600, 32).entry("the_arrow").weight(12)
                .when((mob, target, sl) -> !SecondLawEnd.hasArrow(mob) && (!MobSpells.hurt(mob, 0.9f) || MobSpells.hurt(target, 0.6f)))
                .cast((mob, target, sl) -> SecondLawEnd.openArrow(mob, sl, SecondLawEnd.ARROW_RADIUS, SecondLawEnd.ARROW_TICKS)));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.SNEAK, "Equilibrium", 0, 1200, SecondLawEnd.EVEN_RADIUS).entry("equilibrium").weight(12)
                .when((mob, target, sl) -> share(target) - share(mob) >= EVEN_WORTH)
                .cast((mob, target, sl) -> {
                    SecondLawEnd.equalise(mob, sl, SecondLawEnd.EVEN_RADIUS);
                    Spells.tell(target, Component.literal("All warmth evens out. Get away from it to keep yours."));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.SNEAK, "One Virus", 0, 600, 48).entry("one_virus")
                .when((mob, target, sl) -> mob.distanceTo(target) > 8 && carrierNear(mob, target, sl) != null)
                .cast(SecondLawHigherMobs::oneVirus));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Ragnar\u00f6k", 0, 2400, 48).entry("ragnarok").weight(200)
                .when((mob, target, sl) -> MobSpells.hurt(mob, RAGNAROK_BELOW) && !mob.getPersistentData().getBooleanOr(RAGNAROK_DONE, false))
                .cast((mob, target, sl) -> {
                    if (mob.getPersistentData().getBooleanOr(RAGNAROK_DONE, false) || !SecondLawRagnarok.begin(mob, sl)) return false;
                    mob.getPersistentData().putBoolean(RAGNAROK_DONE, true);
                    return true;
                }));
    }

    /** Something its enemies rely on stops working a second after it has looked at it. */
    private static boolean obsolete(Mob mob, LivingEntity target, ServerLevel sl) {
        List<SecondLawAges.Thing> things = SecondLawAges.thingsAround(mob, sl);
        if (things.isEmpty()) return false;
        SecondLawAges.Thing thing = things.get(mob.getRandom().nextInt(things.size()));
        return SecondLawMobs.warn(mob, target, sl, thing.name() + ": it finds that too old to work any more.", () -> {
            if (thing.ends().getAsBoolean()) SecondLawFxHighest.obsolete(sl, mob, thing.at(), thing.size());
        });
    }

    private static float share(LivingEntity one) {
        return one.getHealth() / one.getMaxHealth();
    }

    /** The sick mob nearest to its enemy. */
    private static @Nullable LivingEntity carrierNear(Mob mob, LivingEntity target, ServerLevel sl) {
        List<Case> near = Cases.near(mob, sl, target.position(), 16);
        return near.stream().map(c -> c.victim).filter(one -> one instanceof Mob && one != target && one.isAlive() && !Spells.isBoss(one) && !SecondLawRagnarok.keepsIn(mob, one))
                .min(Comparator.comparingDouble(target::distanceToSqr)).orElse(null);
    }

    /** It stands up out of a sick mob beside its enemy, and nothing is left of that mob. */
    private static boolean oneVirus(Mob mob, LivingEntity target, ServerLevel sl) {
        LivingEntity carrier = carrierNear(mob, target, sl);
        if (carrier == null) return false;
        Vec3 at = carrier.position();
        SecondLawFxHighest.oneVirus(sl, mob);
        if (!MobSpells.stepTo(mob, sl, at)) return false;
        SecondLawFxHigher.growsOutOf(sl, mob, at);
        Spells.execute(mob, carrier);
        MobSpells.face(mob, target);
        return true;
    }
}
