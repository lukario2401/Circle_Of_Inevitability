package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.twilight_giant;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.ConjuredArmor;
import net.lukario.circleofinevitability.status.ConjuredWeapon;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.Substitute;
import net.lukario.circleofinevitability.status.WeaponCoat;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/**
 * Twilight Giant abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobAbility, MobCasting).
 *
 * Every Twilight Giant ability is written for any caster (its caster a LivingEntity, its aim the caster's facing), so a
 * mob casts the very code a player does: MobSpells.aimedCore runs a key's ability once it is paid for, and
 * MobSpells.aimedEntry turns the mob to its target and runs a wheel entry (each entry is an ability of its own: a mob
 * has no wheel). What a player's swing does (Grandmaster's Edge, the Sword of Dawn, Alchemy's coat, the Riposte
 * counter) a mob's own melee blows do. TwilightGiant.TwilightGiantEvents keeps a mob's casts going (onTwilightGiantMobTick).
 *
 *   1  Warrior's Charge (9: at a target a few blocks off), Divine Blood (9, sneak: when hurt)
 *   2  Gladiator's Flurry (8), Supernatural Resistance (8, sneak: against a Beyonder, or when held)
 *   3  Grandmaster's Edge (7), Riposte (7, sneak)
 *   4  Dawn (6): Light of Dawn, Dawn Armor, Sword of Dawn, Hurricane of Light
 *   5  Protection (5; the Cage from 2), Damage Transference (5, sneak: with friends near), the mend (1: hurt in its
 *      own dome)
 *   6  Demon Hunting (4): Eye of Demon Hunting, Alchemy, Mind Concealment, Giant Form
 *   7  Silver and Twilight (3): Mercury Liquefaction, Silver Rapier, Light Concealment, Twilight Sword (2), Divine
 *      Right Hand (1), Passage of Time (0), Decay (0), Divine Kingdom (0)
 *
 * The cooldowns, and when a mob thinks a cast worth it, are the mob's. Nothing is left out; the passives (Weapon
 * Mastery, Giant's Physique, Tracking, Divine Touch, the auras) are a player's.
 */
public final class TwilightGiantMobs {

    // ---------- mob cooldowns (ticks)
    private static final int CHARGE_MOB_COOLDOWN = 160;
    private static final int BLOOD_MOB_COOLDOWN = 600;
    private static final int FLURRY_MOB_COOLDOWN = 140;
    private static final int RESIST_MOB_COOLDOWN = 400;
    private static final int EDGE_MOB_COOLDOWN = 600;
    private static final int RIPOSTE_MOB_COOLDOWN = 200;
    private static final int MEND_MOB_COOLDOWN = 600;
    private static final double CHARGE_MOB_NEAR = 3.0;          // a target closer than this is not rushed at
    private static final float BLOOD_MOB_HURT = 0.5f;           // Divine Blood below this much of its health
    private static final float MEND_MOB_HURT = 0.6f;

    private TwilightGiantMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        String P = TwilightGiant.PATHWAY;

        // ---- key 1: Warrior's Charge / Divine Blood
        MobAbilities.register(MobAbility.of(P, 1, MobAbility.NORMAL)
                .cost(TwilightGiant.CHARGE_COST).cooldown(CHARGE_MOB_COOLDOWN).weight(14)
                .range(TwilightGiant.CHARGE_RANGE + 1).sight()
                .when((mob, target, sl) -> mob.distanceTo(target) > CHARGE_MOB_NEAR
                        && !TwilightGiant.isActive(mob, TwilightGiant.CHARGING_UNTIL) && !Root.has(mob, RootRestriction.MOVE))
                .cast(MobSpells.aimedCore(TwilightGiant::charge)));
        MobAbilities.register(MobAbility.of(P, 1, MobAbility.SNEAK).named("Divine Blood")
                .cost(TwilightGiant.BLOOD_COST).cooldown(BLOOD_MOB_COOLDOWN).anyRange()
                .when((mob, target, sl) -> mob.getHealth() < mob.getMaxHealth() * BLOOD_MOB_HURT
                        && !TwilightGiant.isActive(mob, TwilightGiant.BLOOD_UNTIL))
                .cast(MobSpells.aimedCore(TwilightGiant::divineBlood)));

        // ---- key 2: Gladiator's Flurry / Supernatural Resistance
        MobAbilities.register(MobAbility.of(P, 2, MobAbility.NORMAL)
                .cost(TwilightGiant.FLURRY_COST).cooldown(FLURRY_MOB_COOLDOWN).weight(14)
                .range(TwilightGiant.FLURRY_RANGE).sight()
                .when((mob, target, sl) -> !TwilightGiant.isActive(mob, TwilightGiant.FLURRY_UNTIL))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    TwilightGiant.flurry(mob, sl, target);
                    return true;
                }));
        MobAbilities.register(MobAbility.of(P, 2, MobAbility.SNEAK).named("Supernatural Resistance")
                .cost(TwilightGiant.RESIST_COST).cooldown(RESIST_MOB_COOLDOWN)
                .when((mob, target, sl) -> !TwilightGiant.isActive(mob, TwilightGiant.RESIST_UNTIL)
                        && (Beyonders.isBeyonder(target) || Root.has(mob, RootRestriction.MOVE)))
                .cast(MobSpells.aimedCore(TwilightGiant::supernaturalResistance)));

        // ---- key 3: Grandmaster's Edge / Riposte (both work on its own melee blows)
        MobAbilities.register(MobAbility.of(P, 3, MobAbility.NORMAL)
                .cost(TwilightGiant.EDGE_COST).cooldown(EDGE_MOB_COOLDOWN)
                .range(6.0)
                .when((mob, target, sl) -> !TwilightGiant.isActive(mob, TwilightGiant.EDGE_UNTIL))
                .cast(MobSpells.aimedCore(TwilightGiant::grandmastersEdge)));
        MobAbilities.register(MobAbility.of(P, 3, MobAbility.SNEAK).named("Riposte")
                .cost(TwilightGiant.RIPOSTE_COST).cooldown(RIPOSTE_MOB_COOLDOWN)
                .range(5.0)
                .when((mob, target, sl) -> !Substitute.isArmed(mob) && !TwilightGiant.isActive(mob, TwilightGiant.RIPOSTE_UNTIL))
                .cast(MobSpells.aimedCore(TwilightGiant::riposte)));

        // ---- key 4: the Dawn wheel
        entry(4, "light_of_dawn", "Light of Dawn", TwilightGiantDawn.LIGHT_SEQUENCE, TwilightGiantDawn.LIGHT_COST,
                TwilightGiantDawn.LIGHT_COOLDOWN + TwilightGiantDawn.LIGHT_TICKS, TwilightGiantDawn.LIGHT_RADIUS, false,
                TwilightGiantDawn::lightOfDawn, null);
        entry(4, "dawn_armor", "Dawn Armor", TwilightGiantDawn.ARMOR_SEQUENCE, TwilightGiantDawn.ARMOR_COST,
                TwilightGiantDawn.ARMOR_COOLDOWN, 16.0, false, TwilightGiantDawn::dawnArmor,
                (mob, target, sl) -> !ConjuredArmor.isWorn(mob, TwilightGiantDawn.ARMOR));      // never to take it off
        entry(4, "sword_of_dawn", "Sword of Dawn", TwilightGiantDawn.SWORD_SEQUENCE, TwilightGiantDawn.SWORD_COST,
                TwilightGiantDawn.SWORD_COOLDOWN, 12.0, false, TwilightGiantDawn::swordOfDawn,
                (mob, target, sl) -> !ConjuredWeapon.isDrawn(mob, TwilightGiantDawn.SWORD));     // never to put it away
        entry(4, "hurricane_of_light", "Hurricane of Light", TwilightGiantDawn.HURRICANE_SEQUENCE, TwilightGiantDawn.HURRICANE_COST,
                TwilightGiantDawn.HURRICANE_COOLDOWN, TwilightGiantDawn.HURRICANE_LENGTH, true, TwilightGiantDawn::hurricaneOfLight, null);

        // ---- key 5: Protection / Damage Transference / the mend
        MobAbilities.register(MobAbility.of(P, 5, MobAbility.NORMAL)
                .cost(TwilightGiant.PROTECTION_COST)
                .cooldown(Math.max(TwilightGiant.PROTECTION_COOLDOWN, TwilightGiant.PROTECTION_TICKS + 200))
                .when((mob, target, sl) -> !Dome.isRaised(mob, TwilightGiant.DOME))
                .cast(MobSpells.aimedCore((mob, sl) -> {
                    if (Beyonder.hasSequence(mob, TwilightGiant.CAGE_SEQUENCE)) TwilightGiant.cage(mob, sl);
                    else TwilightGiant.protection(mob, sl);
                })));
        MobAbilities.register(MobAbility.of(P, 5, MobAbility.SNEAK).named("Damage Transference")
                .cost(TwilightGiant.TRANSFER_COST).cooldown(TwilightGiant.TRANSFER_COOLDOWN)
                .when((mob, target, sl) -> !Spells.alliesAround(mob, sl, mob.position(), TwilightGiant.TRANSFER_RADIUS).isEmpty())
                .cast((mob, target, sl) -> {
                    List<LivingEntity> allies = Spells.alliesAround(mob, sl, mob.position(), TwilightGiant.TRANSFER_RADIUS);
                    if (allies.isEmpty()) return false;
                    TwilightGiant.transference(mob, sl, allies);
                    return true;
                }));
        MobAbilities.register(MobAbility.of(P, 5, MobAbility.SNEAK).entry("mend").named("Protection (mended)")
                .sequence(TwilightGiant.WARD_SEQUENCE)
                .cost(TwilightGiant.MEND_COST).cooldown(MEND_MOB_COOLDOWN)
                .when((mob, target, sl) -> Dome.isRaised(mob, TwilightGiant.DOME) && Dome.isInside(mob, TwilightGiant.DOME, mob)
                        && mob.getHealth() < mob.getMaxHealth() * MEND_MOB_HURT)
                .cast(MobSpells.aimedCore(TwilightGiant::mendDome)));

        // ---- key 6: the Demon Hunting wheel
        entry(6, "eye", "Eye of Demon Hunting", TwilightGiantDemonHunting.EYE_SEQUENCE, TwilightGiantDemonHunting.EYE_COST,
                TwilightGiantDemonHunting.EYE_COOLDOWN + TwilightGiantDemonHunting.EYE_TICKS, TwilightGiantDemonHunting.EYE_RANGE, true,
                TwilightGiantDemonHunting::eyeOfDemonHunting, (mob, target, sl) -> !TwilightGiantDemonHunting.eyeOpen(mob));
        entry(6, "alchemy", "Alchemy", TwilightGiantDemonHunting.ALCHEMY_SEQUENCE, TwilightGiantDemonHunting.ALCHEMY_COST,
                TwilightGiantDemonHunting.ALCHEMY_COOLDOWN, TwilightGiantDemonHunting.ALCHEMY_RANGE, true, TwilightGiantDemonHunting::alchemy,
                (mob, target, sl) -> !WeaponCoat.isArmed(mob, TwilightGiantDemonHunting.COAT));
        entry(6, "mind_concealment", "Mind Concealment", TwilightGiantDemonHunting.MIND_SEQUENCE, TwilightGiantDemonHunting.MIND_COST,
                TwilightGiantDemonHunting.MIND_COOLDOWN, 16.0, false, TwilightGiantDemonHunting::mindConcealment,
                (mob, target, sl) -> !TwilightGiantDemonHunting.mindConcealed(mob));
        entry(6, "giant_form", "Giant Form", TwilightGiantDemonHunting.GIANT_SEQUENCE, TwilightGiantDemonHunting.GIANT_COST,
                TwilightGiantDemonHunting.GIANT_COOLDOWN, 16.0, false, TwilightGiantDemonHunting::giantForm,
                (mob, target, sl) -> !GiantForm.isGiant(mob));                              // never to end it

        // ---- key 7: the Silver and Twilight wheel
        entry(7, "mercury", "Mercury Liquefaction", TwilightGiantTwilight.MERCURY_SEQUENCE, TwilightGiantTwilight.MERCURY_COST,
                TwilightGiantTwilight.MERCURY_COOLDOWN, TwilightGiantTwilight.MERCURY_RANGE, true, TwilightGiantTwilight::mercuryLiquefaction,
                (mob, target, sl) -> !TwilightGiantTwilight.isLiquid(mob));                     // never to re-form early
        entry(7, "silver_rapier", "Silver Rapier", TwilightGiantTwilight.RAPIER_SEQUENCE, TwilightGiantTwilight.RAPIER_COST,
                TwilightGiantTwilight.RAPIER_COOLDOWN, TwilightGiantTwilight.RAPIER_RANGE, true, TwilightGiantTwilight::silverRapier, null);
        entry(7, "light_concealment", "Light Concealment", TwilightGiantTwilight.LIGHT_SEQUENCE, TwilightGiantTwilight.LIGHT_COST,
                TwilightGiantTwilight.LIGHT_COOLDOWN, TwilightGiantTwilight.LIGHT_RANGE, true, TwilightGiantTwilight::lightConcealment,
                (mob, target, sl) -> mob.distanceTo(target) > 8.0);                          // to get at a target far off
        entry(7, "twilight_sword", "Twilight Sword", TwilightGiantTwilight.SWORD_SEQUENCE, TwilightGiantTwilight.SWORD_COST,
                TwilightGiantTwilight.SWORD_COOLDOWN, TwilightGiantTwilight.SWORD_RANGE, true, TwilightGiantTwilight::twilightSword, null);
        entry(7, "divine_right_hand", "Divine Right Hand", TwilightGiantTwilight.HAND_SEQUENCE, TwilightGiantTwilight.HAND_COST,
                TwilightGiantTwilight.HAND_COOLDOWN, TwilightGiantTwilight.HAND_RANGE, true, TwilightGiantTwilight::divineRightHand, null);
        entry(7, "passage_of_time", "Passage of Time", TwilightGiantTwilight.TIME_SEQUENCE, TwilightGiantTwilight.TIME_COST,
                TwilightGiantTwilight.TIME_COOLDOWN, TwilightGiantTwilight.TIME_RADIUS, false, TwilightGiantTwilight::passageOfTime, null);
        entry(7, "decay", "Decay", TwilightGiantTwilight.DECAY_SEQUENCE, TwilightGiantTwilight.DECAY_COST,
                TwilightGiantTwilight.DECAY_COOLDOWN, TwilightGiantTwilight.DECAY_RANGE, true, TwilightGiantTwilight::decay, null);
        entry(7, "divine_kingdom", "Divine Kingdom", TwilightGiantTwilight.KINGDOM_SEQUENCE, TwilightGiantTwilight.KINGDOM_COST,
                Math.max(TwilightGiantTwilight.KINGDOM_COOLDOWN, TwilightGiantTwilight.KINGDOM_TICKS + 600), 32.0, false,
                TwilightGiantTwilight::divineKingdom,
                (mob, target, sl) -> !Zone.isOpen(mob, TwilightGiantTwilight.KINGDOM_ZONE));    // never to end it
    }

    /** One wheel entry as an ability of its own (aimed at its target; a refusal spends nothing). */
    private static void entry(int key, String entry, String name, int sequence, int cost, int cooldown, double range,
                              boolean sight, MobSpells.Entry cast, MobAbility.When when) {
        MobAbility ability = MobAbility.of(TwilightGiant.PATHWAY, key, MobAbility.NORMAL).entry(entry).named(name)
                .sequence(sequence).cost(cost).cooldown(Math.max(100, cooldown))
                .range(range).cast(MobSpells.aimedEntry(cast));
        if (sight) ability.sight();
        if (when != null) ability.when(when);
        MobAbilities.register(ability);
    }
}
