package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Organisations;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.status.Deafened;
import net.lukario.circleofinevitability.status.Gravity;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * The fifteen rare symptoms, taken as samples from creatures and Beyonders (Samples says from whom). One chain each, as in
 * Symptoms. They are hard to come by, so each does clearly more than a common one. Everything counts double in Crisis and grows
 * with the owner's Sequence (Case.strength, might); the numbers here and in the descriptions are those of Sequence 9.
 */
final class RareSymptoms {

    /** Deafness: a mob notices nothing further away than this, and a blow from behind does this much more. */
    static final double DEAF_NOTICES = 5;
    static final float DEAF_AMBUSH = 0.4f;
    /** Sleeplessness: this much weaker each second, down to this share. */
    static final float TIRED_PER_SECOND = 0.04f, TIRED_LEAST = 0.15f;
    /** Weightlessness: every so many seconds; it falls upward this strongly for so long (ticks): about 3 blocks, 6 in Crisis. Falls hurt this much more. */
    static final int FLOAT_EVERY = 5, FLOAT_TICKS = 18, FLOAT_TICKS_CRISIS = 16;
    static final double FLOAT_LIFT = -0.2;
    static final float FLOAT_FALL = 1f;
    /** Displacement: the chance that a blow throws it somewhere else, how far (blocks), and what the tearing does. */
    static final float DISPLACED = 0.5f, DISPLACED_DAMAGE = 3f;
    static final double DISPLACED_REACH = 8;
    /** Black Blood: damage a second, or this share of max health if that is more, up to the last number. */
    static final float BLACK_BLOOD = 2f, BLACK_BLOOD_SHARE = 0.015f, BLACK_BLOOD_MOST = 5f;
    /** Lead Limbs: how fast it is dragged down (blocks a tick), and how much slower it walks, at most by the last number. */
    static final double LEAD_PULL = 0.3, LEAD_SLOW = -0.3, LEAD_SLOW_MOST = -0.8;
    /** Photophobia: light this bright burns for so much a second, or this share of max health if that is more, up to the last number. */
    static final int BRIGHT = 12;
    static final float LIGHT_BURN = 3f, LIGHT_SHARE = 0.02f, LIGHT_MOST = 6f;
    /** Sleeping Sickness: every so many seconds it sleeps for so long (ticks). */
    static final int SLEEP_EVERY = 8, SLEEP_TICKS = 60;
    /** Burning Blood: how long a blow sets it alight (ticks), and what its blood does at once. */
    static final int BURNS = 60;
    static final float BURNS_DAMAGE = 3f;
    /** Relapse: how long after the cure it comes back (ticks), and how many times. */
    static final int RELAPSE_AFTER = 100, RELAPSES = 3;
    /** Grave Call: when it gets up again, and how long it fights for you (ticks). */
    static final int RISES_AFTER = 20, RISEN_TICKS = 1800;
    /** Stolen Vigour: every so many seconds; one that would last for ever lasts so long on you (ticks). With none left it loses health instead. */
    static final int STEAL_EVERY = 2, STOLEN_MOST = 1200;
    static final float STEAL_DAMAGE = 4f;
    /** Puppet Limbs: every so many seconds it strikes an ally this near, this much harder than it would. */
    static final int PUPPET_EVERY = 5;
    static final float PUPPET_BLOW = 1.5f;
    static final double PUPPET_REACH = 6;
    /** Ill Luck: a level of Misfortune every so many seconds. */
    static final int ILL_LUCK_EVERY = 1;
    /** Storm in the Lungs: every so many seconds a spark jumps to so many others this near, for this much damage. */
    static final int STORM_EVERY = 3, STORM_TARGETS = 3;
    static final double STORM_REACH = 6;
    static final float STORM_DAMAGE = 5f;

    private static final String NAME = "second_law_", RELAPSED = "relapsed";
    private static final Identifier LEAD_JUMP_ID = Physique.id(NAME + "lead_limbs"), LEAD_SPEED_ID = Physique.id(NAME + "lead_limbs_speed");
    private static final StackWalker STACK = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);

    static {
        Trait.sample("deafness", "Deafness", "Mobs notice nothing further than 5 blocks away. A player hears no sound at all. Blows from behind do 40% more.")
                .struck((c, blow) -> { if (Symptoms.isBlow(c, blow) && isBehind(c.victim, blow.getSource().getEntity())) blow.setAmount(blow.getAmount() * (1f + DEAF_AMBUSH * c.might())); })
                .starts(RareSymptoms::deafen)
                .second(RareSymptoms::deafen)
                .ends(c -> Deafened.remove(c.victim));

        Trait.sample("sleeplessness", "Sleeplessness", "No natural healing, and it hits 4% weaker each second, down to 15%.")
                .second(c -> c.number("tired", c.number("tired") + c.strength()))
                .strikes((c, blow) -> blow.setAmount(blow.getAmount() * tiredShare(c)));                      // the healing: Events.onSleeplessHealed

        Trait.sample("weightlessness", "Weightlessness", "Every 5 seconds it drifts 3 blocks up and drops, and falls hurt it twice as much.")
                .struck((c, blow) -> { if (blow.getSource().is(DamageTypeTags.IS_FALL)) blow.setAmount(blow.getAmount() * (1f + FLOAT_FALL * c.might())); })
                .second(c -> { if (c.count("weightlessness") % FLOAT_EVERY == 0) drift(c); })
                .ends(c -> Gravity.clear(c.victim, NAME + "weightlessness"));

        Trait.sample("displacement", "Displacement", "Every second blow tears it away to a random spot within 8 blocks, for 3 damage.")
                .struck((c, blow) -> { if (Symptoms.isBlow(c, blow) && c.victim.getRandom().nextFloat() < DISPLACED * c.might()) displace(c); });

        Trait.sample("black_blood", "Black Blood", "A poison that does not stop at half a heart: 2 damage a second, or 1.5% of its max health if that is more (5 at most).")
                .second(c -> {
                    c.hurt(Math.clamp(c.victim.getMaxHealth() * BLACK_BLOOD_SHARE, BLACK_BLOOD, BLACK_BLOOD_MOST) * c.strength());
                    SecondLawFx.symptom(c, "black_blood");
                });

        Trait.sample("lead_limbs", "Lead Limbs", "It walks 30% slower, sinks in water, cannot jump and is dragged down out of flight.")
                .starts(c -> weighDown(c, true))
                .second(c -> weighDown(c, true))
                .tick(RareSymptoms::dragDown)
                .ends(c -> weighDown(c, false));

        Trait.sample("photophobia", "Photophobia", "Bright light burns it for 3 damage a second, or 2% of its max health if that is more (6 at most).")
                .second(c -> {
                    if (c.level().getMaxLocalRawBrightness(c.victim.blockPosition().above((int) c.victim.getEyeHeight())) < BRIGHT) return;
                    c.hurt(Math.clamp(c.victim.getMaxHealth() * LIGHT_SHARE, LIGHT_BURN, LIGHT_MOST) * c.strength());
                    SecondLawFx.symptom(c, "photophobia");
                });

        Trait.sample("sleeping_sickness", "Sleeping Sickness", "It falls asleep for 3 seconds every 8. A blow wakes it.")
                .second(c -> { if (c.count("sleeping_sickness") % SLEEP_EVERY == 0) nod(c); })
                .struck((c, blow) -> { if (Symptoms.isBlow(c, blow)) rouse(c); })                          // not every fever: only a real blow
                .ends(RareSymptoms::rouse);

        Trait.sample("burning_blood", "Burning Blood", "Each blow it takes sets it alight for 3 seconds and does 3 more damage, and fire no longer cures your Strain.")   // the second half: Cases
                .struck((c, blow) -> {
                    if (!Symptoms.isBlow(c, blow)) return;
                    c.victim.setRemainingFireTicks(Math.max(c.victim.getRemainingFireTicks(), BURNS * c.power()));
                    c.hurt(BURNS_DAMAGE * c.strength());
                    SecondLawFx.symptom(c, "burning_blood");
                });

        Trait.sample("relapse", "Relapse", "Once cured, it falls ill again after 5 seconds, straight into Crisis, up to three times.");      // 'ended' below

        Trait.sample("grave_call", "Grave Call", "If it dies sick, it rises and fights for you for 90 seconds. Not players or bosses.")
                .died(RareSymptoms::callFromGrave);

        Trait.sample("stolen_vigour", "Stolen Vigour", "Its good effects pass to you, one every 2 seconds. With none left it loses 4 health instead.")
                .second(c -> { if (c.count("stolen_vigour") % STEAL_EVERY == 0) for (int i = 0; i < c.power(); i++) if (!steal(c)) c.hurt(STEAL_DAMAGE * c.scale()); });

        Trait.sample("puppet_limbs", "Puppet Limbs", "Every 5 seconds its body strikes its nearest ally, half again as hard as it would.")
                .second(c -> { if (c.count("puppet_limbs") % PUPPET_EVERY == 0) lashOut(c); });

        Trait.sample("ill_luck", "Ill Luck", "It gains 1 Misfortune every second.")
                .second(c -> {
                    if (c.count("ill_luck") % ILL_LUCK_EVERY != 0) return;
                    Misfortune.add(c.victim, c.owner(), Math.max(1, Math.round(c.strength())), Misfortune.MAX_LEVEL, Symptoms.LEASE);
                    SecondLawFx.symptom(c, "ill_luck");
                });

        Trait.sample("storm_in_the_lungs", "Storm in the Lungs", "Every 3 seconds a spark jumps to three others within 6 blocks for 5 damage and infects them.")
                .second(c -> { if (c.count("storm") % STORM_EVERY == 0) spark(c); });

        Cases.addListener(new Cases.Listener() {
            @Override public void ended(Case c, Cases.End why) {
                if ((why == Cases.End.CURED || why == Cases.End.BURNED) && !c.silent && c.has("relapse") && c.number(RELAPSED) < RELAPSES) relapse(c);
            }
        });
    }

    private RareSymptoms() {}

    static void init() {}

    // =========================
    // One by one
    // =========================

    private static void deafen(Case c) {
        Deafened.apply(c.victim, Symptoms.LEASE, DEAF_NOTICES / Math.max(1, c.power()));
    }

    /** It does not see the one who strikes it. */
    private static boolean isBehind(LivingEntity victim, @Nullable Entity attacker) {
        return attacker != null && Spells.flatLook(victim).dot(attacker.position().subtract(victim.position())) < 0;
    }

    static float tiredShare(Case c) {
        return Math.max(TIRED_LEAST, 1f - TIRED_PER_SECOND * c.number("tired"));
    }

    private static void drift(Case c) {
        if (Spells.cannotBeMoved(c.victim)) return;
        Gravity.set(c.victim, NAME + "weightlessness", FLOAT_LIFT * c.power(), c.power() > 1 ? FLOAT_TICKS_CRISIS : FLOAT_TICKS);
        SecondLawFx.symptom(c, "weightlessness");
    }

    private static void displace(Case c) {
        LivingEntity victim = c.victim;
        if (Spells.cannotBeMoved(victim)) return;
        for (int attempt = 0; attempt < 8; attempt++) {
            double angle = victim.getRandom().nextDouble() * Math.PI * 2, far = 2 + victim.getRandom().nextDouble() * (DISPLACED_REACH - 2);
            Vec3 spot = Teleport.standNear(victim, c.level(), victim.position().add(Math.cos(angle) * far, 0, Math.sin(angle) * far), 1);
            if (spot == null || !Teleport.of(victim).go(c.level(), spot)) continue;
            SecondLawFx.symptom(c, "displacement");
            c.hurt(DISPLACED_DAMAGE * c.strength());
            return;
        }
    }

    private static void weighDown(Case c, boolean on) {
        Physique.keep(c.victim, Attributes.JUMP_STRENGTH, LEAD_JUMP_ID, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, on);
        Physique.keep(c.victim, Attributes.MOVEMENT_SPEED, LEAD_SPEED_ID, Math.max(LEAD_SLOW_MOST, LEAD_SLOW * Math.max(1, c.might())), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, on);
    }

    /** In water or in the air it goes down, whatever holds it up. */
    private static void dragDown(Case c) {
        LivingEntity victim = c.victim;
        if (victim.onGround() || victim.isPassenger() || Spells.cannotBeMoved(victim)) return;
        if (victim.isFallFlying() && victim instanceof Player flier) flier.stopFallFlying();
        if (victim instanceof Player player && player.getAbilities().flying && !player.getAbilities().instabuild && !player.isSpectator()) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        Vec3 speed = victim.getDeltaMovement();
        double pull = -LEAD_PULL * c.power();
        if (speed.y <= pull) return;
        victim.setDeltaMovement(speed.x, pull, speed.z);
        victim.hurtMarked = true;
        if (c.count("lead") % 20 == 0) SecondLawFx.symptom(c, "lead_limbs");
    }

    private static String sleepOf(Case c) {
        return NAME + "sleep_" + c.owner;
    }

    private static void nod(Case c) {
        if (Slumber.isAsleep(c.victim)) return;                                    // someone else's sleep is left alone
        // ETERNAL: the disease's own damage must not wake it; rouse does when a real blow lands
        Slumber.putOwned(c.victim, c.hold(SLEEP_TICKS, SLEEP_EVERY), Slumber.Kind.ETERNAL, sleepOf(c));
        SecondLawFx.symptom(c, "sleeping_sickness");
    }

    private static void rouse(Case c) {
        if (Slumber.isAsleep(c.victim) && Slumber.owner(c.victim).equals(sleepOf(c))) Slumber.wake(c.victim);
    }

    /** It is cured, and it is not: some time later, and up to RELAPSES times, the same Strain breaks out of it again. */
    private static void relapse(Case c) {
        LivingEntity victim = c.victim;
        int times = Math.round(c.number(RELAPSED)) + 1;
        Later.run(c.level(), RELAPSE_AFTER, () -> fallIllAgain(victim, c.owner(), times));
    }

    static void fallIllAgain(LivingEntity victim, @Nullable LivingEntity owner, int times) {
        if (owner == null || victim.isRemoved() || !victim.isAlive()) return;
        Cases.forgetImmunity(owner, victim);
        if (!Cases.infect(victim, owner, true)) return;
        Case again = Cases.of(victim, owner);
        if (again == null) return;
        again.number(RELAPSED, times);
        Cases.toCrisis(again);
        SecondLawFx.symptom(again, "relapse");
    }

    private static void callFromGrave(Case c) {
        if (!(c.victim instanceof Mob) || Spells.isBoss(c.victim)) return;
        UUID dead = c.victim.getUUID();
        Vec3 at = c.victim.position();
        ServerLevel sl = c.level();
        Later.run(sl, RISES_AFTER, () -> {
            LivingEntity owner = c.owner();
            if (owner == null || !owner.isAlive() || owner.level() != sl) return;
            for (Fallen.Body body : Fallen.near(sl, at, 2, RISES_AFTER * 2)) {
                if (!body.id().equals(dead)) continue;
                if (Fallen.rise(body, owner, sl, RISEN_TICKS) != null) SecondLawFx.symptom(c, "grave_call");
                return;
            }
        });
    }

    /** False: it has nothing good left. */
    private static boolean steal(Case c) {
        LivingEntity owner = c.owner();
        if (owner == null) return false;
        MobEffectInstance good = c.victim.getActiveEffects().stream().filter(effect -> effect.getEffect().value().isBeneficial())
                .max(Comparator.comparingInt(MobEffectInstance::getAmplifier)).orElse(null);
        if (good == null) return false;
        c.victim.removeEffect(good.getEffect());
        int ticks = good.isInfiniteDuration() ? STOLEN_MOST : good.getDuration();
        owner.addEffect(new MobEffectInstance(good.getEffect(), ticks, good.getAmplifier()));
        if (owner.level() == c.level()) SecondLawFx.leap(c.level(), c.victim, owner, false);
        SecondLawFx.symptom(c, "stolen_vigour");
        return true;
    }

    /** Its arm moves by itself, and hits whoever stands with it. */
    private static void lashOut(Case c) {
        LivingEntity ally = nearestAlly(c);
        if (ally == null) return;
        LivingEntity victim = c.victim;
        Spells.faceNow(victim, ally.getEyePosition());
        victim.swing(InteractionHand.MAIN_HAND, true);
        float damage = victim.getAttribute(Attributes.ATTACK_DAMAGE) == null ? 1f : (float) victim.getAttributeValue(Attributes.ATTACK_DAMAGE);
        Spells.strike(victim, ally, Math.max(1f, damage) * PUPPET_BLOW * c.might());
        SecondLawFx.symptom(c, "puppet_limbs");
    }

    static @Nullable LivingEntity nearestAlly(Case c) {
        LivingEntity victim = c.victim, owner = c.owner();
        Organisations.Organisation its = Organisations.of(victim);
        List<LivingEntity> allies = c.level().getEntitiesOfClass(LivingEntity.class, victim.getBoundingBox().inflate(PUPPET_REACH), one ->
                one != victim && one.isAlive() && (owner == null || !Spells.isFriend(owner, one)) && !(one instanceof Player player && (player.getAbilities().instabuild || player.isSpectator()))
                        && (Spells.isFriend(victim, one) || its != null && its.members().contains(one) || victim instanceof Enemy && one instanceof Enemy));
        return Spells.nearest(allies, victim);
    }

    private static void spark(Case c) {
        LivingEntity owner = c.owner();
        if (owner == null) return;
        List<LivingEntity> near = Symptoms.foesAround(owner, c.level(), c.victim.position(), STORM_REACH);
        near.remove(c.victim);
        near.sort(Comparator.comparingDouble(c.victim::distanceToSqr));
        for (LivingEntity one : near.subList(0, Math.min(STORM_TARGETS, near.size()))) {
            SecondLawFx.leap(c.level(), c.victim, one, true);
            Cases.infect(one, owner, false);
            Spells.strike(owner, one, Cases.bearable(owner, one, STORM_DAMAGE * c.strength()));
        }
        if (!near.isEmpty()) SecondLawFx.symptom(c, "storm_in_the_lungs");
    }

    // =========================
    // Events (the moments a Trait has no word for)
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class Events {
        private Events() {}

        /** Sleeplessness: what a body mends by itself does not mend. Potions, spells and food with an effect still work. */
        @SubscribeEvent
        public static boolean onSleeplessHealed(LivingHealEvent event) {
            LivingEntity victim = event.getEntity();
            return !victim.level().isClientSide() && Cases.isIll(victim) && Symptoms.shows(victim, "sleeplessness") && isNatural(victim);
        }

        /** Whether the healing going on now comes from the body itself: a full stomach, or a creature's own regrowth. */
        private static boolean isNatural(LivingEntity victim) {
            return STACK.walk(frames -> frames.dropWhile(frame -> !(frame.getMethodName().equals("heal") && LivingEntity.class.isAssignableFrom(frame.getDeclaringClass())))
                    .dropWhile(frame -> frame.getMethodName().equals("heal")).findFirst()
                    .map(frame -> frame.getDeclaringClass() == FoodData.class || frame.getDeclaringClass().isInstance(victim)).orElse(false));
        }
    }
}
