package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpirituality;
import net.lukario.circleofinevitability.combat.Disorder;
import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.Dispel;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.Exposed;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.KeySeal;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Substitute;
import net.lukario.circleofinevitability.status.WeaponCoat;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathway.*;

/**
 * Justiciar abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobAbility, MobCasting).
 * The numbers are the player abilities' own (JusticiarPathway and its wheel classes), so the two never disagree; only the
 * cooldowns, and when a mob thinks a cast worth it, are a mob's. A mob has no wheels: every wheel entry is an ability
 * of its own. To port another ability: one more MobAbilities.register(...) in register(), and its cast method below.
 *
 *   1  Halt (9), Presence (9, sneak)                as a player's
 *   2  Jurisdiction (8)      a circle round it: every enemy that stands in it glows (it senses them)
 *      Recognition (8, sneak) its target glows for RECOGNITION_TICKS
 *   3  Psychic Lashing (7)   its own blows add LASHING_DAMAGE through armor and stagger (status/WeaponCoat.armAny)
 *      Psychic Piercing (7)  the beam from its eyes; Whip of Pain (7) as a player's (no confession told)
 *   4  Imprison (6, Confinement 4), Exile (6, the void 4, hurricane 3), Death (6, at the wound 5), Maintain Secrecy (6),
 *      Deprivation (4), Execution (4: broken when it is hurt while its fist is raised)
 *   5  Prohibition: Passage (6), Prohibition: Concealment (6), Imperative: Reality (4), Contract (4): its Decrees, one
 *      at a time, round where it stands, with the Violation ladder (no layers, no recoil)
 *   6  Punishment (5)        its target is its Convict: it glows, is slowed, and the mob's hits on it deal 30% more
 *      Sword of Judgment (3, sneak)
 *   7  Balance (2), Divide the Battlefield (2), Law: No Return (2), Order Proxy (1), Quell Disorder (1),
 *      Court of Judgment (0)
 *
 * Left out: nothing.
 */
public final class JusticiarPathwayMobs {

    // ---------- mob cooldowns (ticks; a player's: docs/pathways/JUSTICIAR.md)
    private static final int HALT_MOB_COOLDOWN = 160;
    private static final int PRESENCE_MOB_COOLDOWN = 280;
    private static final int RECOGNITION_MOB_COOLDOWN = 600;
    private static final int LASHING_MOB_COOLDOWN = 500;
    private static final int PIERCING_MOB_COOLDOWN = 140;
    private static final int WHIP_MOB_COOLDOWN = 260;
    private static final int VERDICT_MOB_COOLDOWN = 300;
    private static final int DECREE_MOB_COOLDOWN = 600;
    private static final int PUNISHMENT_MOB_COOLDOWN = 600;
    private static final int SWORD_MOB_COOLDOWN = 400;
    private static final int ORDER_MOB_COOLDOWN = 900;

    // ---------- names (mob versions keep their own, so they never touch a player's)
    private static final String JURISDICTION_ZONE = "hand_of_order_mob_jurisdiction";
    private static final String LASHING_COAT = "hand_of_order_mob_lashing";
    private static final String DECREE_SLOT = "hand_of_order_mob_decree";
    private static final String DIVIDE_DOME = "hand_of_order_mob_divide";
    private static final String COURT_DECREE = "hand_of_order_mob_court";
    private static final Identifier CONVICT_SLOW_MOB_ID = Physique.id("hand_of_order_mob_convict_slow");

    /** A mob's Convict (Punishment) and the one who signed its Contract: whose, and until when (not saved). */
    private record Bond(UUID mob, long until) {}
    private static final Map<UUID, Bond> CONVICTS = new HashMap<>();
    private static final Map<UUID, Bond> SIGNERS = new HashMap<>();
    private static final Map<UUID, int[]> CONTRACT_BREACHES = new HashMap<>();
    private static final Map<UUID, Long> CONTRACT_LAST_BREACH = new HashMap<>();

    private JusticiarPathwayMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        // ---- key 1: Authority
        MobAbilities.register(MobAbility.of(PATHWAY, 1, MobAbility.NORMAL)          // Halt
                .cost(HALT_COST).cooldown(HALT_MOB_COOLDOWN)
                .range(HALT_RANGE).sight()
                .when((mob, target, sl) -> !Root.has(target, RootRestriction.MOVE))  // not one already held
                .cast(JusticiarPathwayMobs::halt));
        MobAbilities.register(MobAbility.of(PATHWAY, 1, MobAbility.SNEAK).named("Presence")
                .cost(PRESENCE_COST).cooldown(PRESENCE_MOB_COOLDOWN)
                .range(PRESENCE_RADIUS)                                               // its target must be in the wave
                .cast(JusticiarPathwayMobs::presence));

        // ---- key 2: Jurisdiction
        MobAbilities.register(MobAbility.of(PATHWAY, 2, MobAbility.NORMAL)
                .cost(JURISDICTION_COST).cooldown(JURISDICTION_TICKS).weight(6)
                .range(JURISDICTION_RADIUS)
                .when((mob, target, sl) -> !Zone.isOpen(mob, JURISDICTION_ZONE))
                .cast(JusticiarPathwayMobs::jurisdiction));
        MobAbilities.register(MobAbility.of(PATHWAY, 2, MobAbility.SNEAK).named("Recognition")
                .cost(RECOGNITION_COST).cooldown(RECOGNITION_MOB_COOLDOWN).weight(6)
                .range(RECOGNITION_RANGE).sight()
                .when((mob, target, sl) -> !target.hasEffect(MobEffects.GLOWING))
                .cast(JusticiarPathwayMobs::recognition));

        // ---- key 3: the Interrogation wheel
        MobAbilities.register(MobAbility.of(PATHWAY, 3, MobAbility.NORMAL).entry("psychic_lashing").named("Psychic Lashing")
                .sequence(JusticiarPathwayInterrogation.LASHING_SEQUENCE)
                .cost(JusticiarPathwayInterrogation.LASHING_COST).cooldown(LASHING_MOB_COOLDOWN)
                .range(4.0)
                .when((mob, target, sl) -> MobSpells.inMelee(mob, target) && !WeaponCoat.isArmed(mob, LASHING_COAT))
                .cast(JusticiarPathwayMobs::psychicLashing));
        MobAbilities.register(MobAbility.of(PATHWAY, 3, MobAbility.NORMAL).entry("psychic_piercing").named("Psychic Piercing")
                .sequence(JusticiarPathwayInterrogation.PIERCING_SEQUENCE)
                .cost(JusticiarPathwayInterrogation.PIERCING_COST).cooldown(PIERCING_MOB_COOLDOWN)
                .range(JusticiarPathwayInterrogation.PIERCING_RANGE).sight()
                .cast(JusticiarPathwayMobs::psychicPiercing));
        MobAbilities.register(MobAbility.of(PATHWAY, 3, MobAbility.NORMAL).entry("whip_of_pain").named("Whip of Pain")
                .sequence(JusticiarPathwayInterrogation.WHIP_SEQUENCE)
                .cost(JusticiarPathwayInterrogation.WHIP_COST).cooldown(WHIP_MOB_COOLDOWN)
                .range(JusticiarPathwayInterrogation.WHIP_RANGE).sight()
                .cast(JusticiarPathwayMobs::whipOfPain));

        // ---- key 4: the Verdict wheel
        MobAbilities.register(MobAbility.of(PATHWAY, 4, MobAbility.NORMAL).entry("imprison").named("Imprison")
                .sequence(JusticiarPathwayVerdicts.IMPRISON_SEQUENCE)
                .cost(JusticiarPathwayVerdicts.IMPRISON_COST).cooldown(VERDICT_MOB_COOLDOWN)
                .range(JusticiarPathwayVerdicts.IMPRISON_RANGE).sight()
                .when((mob, target, sl) -> !Root.has(target, RootRestriction.MOVE))
                .cast(JusticiarPathwayMobs::imprison));
        MobAbilities.register(MobAbility.of(PATHWAY, 4, MobAbility.NORMAL).entry("exile").named("Exile")
                .sequence(JusticiarPathwayVerdicts.EXILE_SEQUENCE)
                .cost(JusticiarPathwayVerdicts.EXILE_COST).cooldown(VERDICT_MOB_COOLDOWN)
                .range(JusticiarPathwayVerdicts.EXILE_RANGE).sight()
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.6f) || mob.distanceTo(target) < 6.0)   // it wants room
                .cast(JusticiarPathwayMobs::exile));
        MobAbilities.register(MobAbility.of(PATHWAY, 4, MobAbility.NORMAL).entry("death").named("Death")
                .sequence(JusticiarPathwayVerdicts.DEATH_SEQUENCE)
                .cost(JusticiarPathwayVerdicts.DEATH_COST).cooldown(VERDICT_MOB_COOLDOWN)
                .range(JusticiarPathwayVerdicts.DEATH_RANGE).sight()
                .when((mob, target, sl) -> !Root.has(mob, RootRestriction.MOVE) && !Root.has(mob, RootRestriction.TELEPORT))
                .cast(JusticiarPathwayMobs::death));
        MobAbilities.register(MobAbility.of(PATHWAY, 4, MobAbility.NORMAL).entry("maintain_secrecy").named("Maintain Secrecy")
                .sequence(JusticiarPathwayVerdicts.SECRECY_SEQUENCE)
                .cost(JusticiarPathwayVerdicts.SECRECY_COST).cooldown(VERDICT_MOB_COOLDOWN * 2).weight(6)
                .range(JusticiarPathwayVerdicts.SECRECY_RANGE).sight()
                .when((mob, target, sl) -> !Silence.isSilenced(target) && !AbilityLock.isLocked(target))
                .cast(JusticiarPathwayMobs::maintainSecrecy));
        MobAbilities.register(MobAbility.of(PATHWAY, 4, MobAbility.NORMAL).entry("deprivation").named("Deprivation")
                .sequence(JusticiarPathwayVerdicts.DEPRIVATION_SEQUENCE)
                .cost(JusticiarPathwayVerdicts.DEPRIVATION_COST).cooldown(JusticiarPathwayVerdicts.DEPRIVATION_COOLDOWN)
                .range(JusticiarPathwayVerdicts.DEPRIVATION_RANGE).sight()
                .when((mob, target, sl) -> !AbilityLock.isLocked(target))
                .cast(JusticiarPathwayMobs::deprivation));
        MobAbilities.register(MobAbility.of(PATHWAY, 4, MobAbility.NORMAL).entry("execution").named("Execution")
                .sequence(JusticiarPathwayVerdicts.EXECUTION_SEQUENCE)
                .cost(JusticiarPathwayVerdicts.EXECUTION_COST).cooldown(JusticiarPathwayVerdicts.EXECUTION_COOLDOWN)
                .range(JusticiarPathwayVerdicts.EXECUTION_RANGE).sight()
                .cast(JusticiarPathwayMobs::execution));

        // ---- key 5: the Decree wheel (one Decree of a mob at a time)
        MobAbilities.register(MobAbility.of(PATHWAY, 5, MobAbility.NORMAL).entry("prohibition_passage").named("Prohibition: Passage")
                .sequence(JusticiarPathwayDecrees.PROHIBITION_SEQUENCE)
                .cost(JusticiarPathwayDecrees.PROHIBITION_COST).cooldown(DECREE_MOB_COOLDOWN)
                .range(JusticiarPathwayDecrees.PROHIBITION_RADIUS)
                .when((mob, target, sl) -> !Decree.isWritten(mob, DECREE_SLOT) && target instanceof Player)
                .cast((mob, target, sl) -> prohibit(mob, sl, JusticiarPathwayFx.Rule.PASSAGE, Decree.Rule.PASSAGE)));
        MobAbilities.register(MobAbility.of(PATHWAY, 5, MobAbility.NORMAL).entry("prohibition_concealment").named("Prohibition: Concealment")
                .sequence(JusticiarPathwayDecrees.PROHIBITION_SEQUENCE)
                .cost(JusticiarPathwayDecrees.PROHIBITION_COST).cooldown(DECREE_MOB_COOLDOWN).weight(4)
                .range(JusticiarPathwayDecrees.PROHIBITION_RADIUS)
                .when((mob, target, sl) -> !Decree.isWritten(mob, DECREE_SLOT))
                .cast((mob, target, sl) -> prohibit(mob, sl, JusticiarPathwayFx.Rule.CONCEALMENT, Decree.Rule.CONCEALMENT)));
        MobAbilities.register(MobAbility.of(PATHWAY, 5, MobAbility.NORMAL).entry("imperative_reality").named("Imperative: Reality")
                .sequence(JusticiarPathwayDecrees.REALITY_SEQUENCE)
                .cost(JusticiarPathwayDecrees.REALITY_COST).cooldown(JusticiarPathwayDecrees.REALITY_COOLDOWN)
                .range(JusticiarPathwayDecrees.REALITY_RADIUS)
                .when((mob, target, sl) -> !Decree.isWritten(mob, DECREE_SLOT) && Beyonders.isBeyonder(target))
                .cast(JusticiarPathwayMobs::imperativeReality));
        MobAbilities.register(MobAbility.of(PATHWAY, 5, MobAbility.NORMAL).entry("contract").named("Contract")
                .sequence(JusticiarPathwayDecrees.CONTRACT_SEQUENCE)
                .cost(JusticiarPathwayDecrees.CONTRACT_COST).cooldown(JusticiarPathwayDecrees.CONTRACT_COOLDOWN)
                .range(JusticiarPathwayDecrees.CONTRACT_RANGE).sight()
                .when((mob, target, sl) -> !SIGNERS.containsKey(target.getUUID()))
                .cast(JusticiarPathwayMobs::contract));

        // ---- key 6: Judgment
        MobAbilities.register(MobAbility.of(PATHWAY, 6, MobAbility.NORMAL)          // Punishment
                .cost(PUNISHMENT_COST).cooldown(PUNISHMENT_MOB_COOLDOWN)
                .range(PUNISHMENT_RANGE).sight()
                .when((mob, target, sl) -> !isConvictOf(target, mob))
                .cast(JusticiarPathwayMobs::punishment));
        MobAbilities.register(MobAbility.of(PATHWAY, 6, MobAbility.SNEAK).named("Sword of Judgment")
                .sequence(SWORD_SEQUENCE)
                .cost(SWORD_COST).cooldown(SWORD_MOB_COOLDOWN)
                .range(SWORD_RANGE).sight()
                .when((mob, target, sl) -> !Root.has(mob, RootRestriction.MOVE) && !Root.has(mob, RootRestriction.TELEPORT))
                .cast(JusticiarPathwayMobs::swordOfJudgment));

        // ---- key 7: the Order wheel
        MobAbilities.register(MobAbility.of(PATHWAY, 7, MobAbility.NORMAL).entry("balance").named("Balance")
                .sequence(JusticiarPathwayOrder.BALANCE_SEQUENCE)
                .cost(JusticiarPathwayOrder.BALANCE_COST).cooldown(JusticiarPathwayOrder.BALANCE_COOLDOWN)
                .range(JusticiarPathwayOrder.BALANCE_RANGE).sight()
                .when((mob, target, sl) -> JusticiarPathway.isBoss(target) || target.getMaxHealth() > mob.getMaxHealth())
                .cast(JusticiarPathwayMobs::balance));
        MobAbilities.register(MobAbility.of(PATHWAY, 7, MobAbility.NORMAL).entry("divide_battlefield").named("Divide the Battlefield")
                .sequence(JusticiarPathwayOrder.DIVIDE_SEQUENCE)
                .cost(JusticiarPathwayOrder.DIVIDE_COST).cooldown(JusticiarPathwayOrder.DIVIDE_COOLDOWN)
                .range(JusticiarPathwayOrder.DIVIDE_RADIUS)
                .when((mob, target, sl) -> !Dome.isRaised(mob, DIVIDE_DOME))
                .cast(JusticiarPathwayMobs::divideBattlefield));
        MobAbilities.register(MobAbility.of(PATHWAY, 7, MobAbility.NORMAL).entry("law_no_return").named("Law: No Return")
                .sequence(JusticiarPathwayOrder.NO_RETURN_SEQUENCE)
                .cost(JusticiarPathwayOrder.NO_RETURN_COST).cooldown(JusticiarPathwayOrder.NO_RETURN_COOLDOWN).weight(4)
                .range(JusticiarPathwayOrder.NO_RETURN_RADIUS)
                .when((mob, target, sl) -> !Decree.isWritten(mob, DECREE_SLOT))
                .cast(JusticiarPathwayMobs::lawNoReturn));
        MobAbilities.register(MobAbility.of(PATHWAY, 7, MobAbility.NORMAL).entry("order_proxy").named("Order Proxy")
                .sequence(JusticiarPathwayOrder.PROXY_SEQUENCE)
                .cost(JusticiarPathwayOrder.PROXY_COST).cooldown(JusticiarPathwayOrder.PROXY_COOLDOWN)
                .anyRange()
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.5f))
                .cast(JusticiarPathwayMobs::orderProxy));
        MobAbilities.register(MobAbility.of(PATHWAY, 7, MobAbility.NORMAL).entry("quell_disorder").named("Quell Disorder")
                .sequence(JusticiarPathwayOrder.QUELL_SEQUENCE)
                .cost(JusticiarPathwayOrder.QUELL_COST).cooldown(JusticiarPathwayOrder.QUELL_COOLDOWN)
                .range(JusticiarPathwayOrder.QUELL_RADIUS)
                .when((mob, target, sl) -> Dispel.boons(target) > 0 || Spells.harmfulEffects(mob).size() >= 2)
                .cast(JusticiarPathwayMobs::quellDisorder));
        MobAbilities.register(MobAbility.of(PATHWAY, 7, MobAbility.NORMAL).entry("court_of_judgment").named("Court of Judgment")
                .sequence(JusticiarPathwayOrder.COURT_SEQUENCE)
                .cost(JusticiarPathwayOrder.COURT_COST).cooldown(JusticiarPathwayOrder.COURT_COOLDOWN)
                .range(JusticiarPathwayOrder.COURT_RADIUS)
                .when((mob, target, sl) -> !Decree.isWritten(mob, COURT_DECREE))
                .cast(JusticiarPathwayMobs::courtOfJudgment));
    }

    // =========================
    // Key 1: Halt, Presence
    // =========================

    private static boolean halt(Mob mob, LivingEntity target, ServerLevel sl) {
        boolean judge = MobSpells.hasSequence(mob, JUDGE_SEQUENCE);
        int ticks = target instanceof Player
                ? (judge ? HALT_JUDGE_PLAYER_TICKS : HALT_PLAYER_TICKS)
                : (judge ? HALT_JUDGE_TICKS : HALT_TICKS);
        MobSpells.face(mob, target);
        JusticiarPathwayFx.halt(sl, mob, target);
        Later.run(sl, JusticiarPathwayFx.HALT_LANDS, () -> {
            if (!MobSpells.casterStillHere(mob, sl) || !target.isAlive() || target.level() != sl) return;
            Root.apply(target, ticks, RootRestriction.EVERYTHING);
            JusticiarPathwayFx.halted(sl, target, ticks, "ho_halt_" + target.getId());
        });
        return true;
    }

    private static boolean presence(Mob mob, LivingEntity target, ServerLevel sl) {
        double radius = MobSpells.hasSequence(mob, JUDGE_SEQUENCE) ? PRESENCE_JUDGE_RADIUS : PRESENCE_RADIUS;
        boolean intimidation = MobSpells.hasSequence(mob, INTIMIDATION_SEQUENCE);
        JusticiarPathwayFx.presence(sl, mob, radius, intimidation);
        for (LivingEntity enemy : MobSpells.enemiesAround(mob, sl, mob.position(), radius)) {
            enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, PRESENCE_TICKS, 1));
            if (!(enemy instanceof Player)) {                                       // players are only slowed
                enemy.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, PRESENCE_TICKS, 0));
                if (enemy.getMaxHealth() < COWED_MAX_HEALTH) {
                    Root.apply(enemy, COWED_TICKS, RootRestriction.ATTACK);
                    JusticiarPathwayFx.cowed(sl, enemy, COWED_TICKS, "ho_cowed_" + enemy.getId());
                }
            }
            if (intimidation) Root.apply(enemy, INTIMIDATION_TICKS, RootRestriction.MOVEMENT);
        }
        return true;
    }

    // =========================
    // Key 2: Jurisdiction, Recognition
    // =========================

    private static boolean jurisdiction(Mob mob, LivingEntity target, ServerLevel sl) {
        double radius = MobSpells.hasSequence(mob, JURISDICTION_CITY_SEQUENCE) ? JURISDICTION_CITY_RADIUS
                : MobSpells.hasSequence(mob, JUDGE_SEQUENCE) ? JURISDICTION_JUDGE_RADIUS : JURISDICTION_RADIUS;
        Vec3 center = mob.position();
        String tag = "ho_mob_jurisdiction_" + mob.getId() + "_" + sl.getGameTime();
        Zone.at(center, radius)
                .height(Math.max(8.0, radius * 0.5))
                .lasts(JURISDICTION_TICKS)
                .every(20)
                .onInside((enemy, ticksInside) -> Spells.keepEffect(enemy, MobEffects.GLOWING, 0, 40))   // it senses them
                .onPulse(ticksLeft -> {
                    if (ticksLeft % 100 == 0) JusticiarPathwayFx.jurisdictionTick(sl, center, radius);
                })
                .onEnd(() -> JusticiarPathwayFx.jurisdictionEnd(sl, center, radius, tag))
                .open(mob, sl, JURISDICTION_ZONE);
        JusticiarPathwayFx.jurisdiction(sl, mob, center, radius, JURISDICTION_TICKS, tag);
        return true;
    }

    private static boolean recognition(Mob mob, LivingEntity target, ServerLevel sl) {
        MobSpells.face(mob, target);
        target.addEffect(new MobEffectInstance(MobEffects.GLOWING, RECOGNITION_TICKS, 0));
        return true;
    }

    // =========================
    // Key 3: the Interrogation wheel
    // =========================

    private static boolean psychicLashing(Mob mob, LivingEntity target, ServerLevel sl) {
        WeaponCoat.armAny(mob, LASHING_COAT, JusticiarPathwayInterrogation.LASHING_HITS, JusticiarPathwayInterrogation.LASHING_TICKS,
                (attacker, struck, amount, level) -> {
                    JusticiarPathwayFx.lashHit(level, attacker, struck);
                    Later.run(level, 1, () -> {
                        if (!struck.isAlive() || struck.level() != level) return;
                        Spells.strikeTrue(attacker, struck, JusticiarPathwayInterrogation.LASHING_DAMAGE);
                        Root.apply(struck, JusticiarPathwayInterrogation.LASHING_STAGGER, RootRestriction.MOVE, RootRestriction.ATTACK);
                    });
                    return amount;
                });
        String tag = "ho_mob_lashing_" + mob.getId();
        JusticiarPathwayFx.lashingEnd(sl, mob, tag);
        JusticiarPathwayFx.psychicLashing(sl, mob, JusticiarPathwayInterrogation.LASHING_TICKS, tag);
        Later.run(sl, JusticiarPathwayInterrogation.LASHING_TICKS, () -> JusticiarPathwayFx.lashingEnd(sl, mob, tag));
        return true;
    }

    private static boolean psychicPiercing(Mob mob, LivingEntity target, ServerLevel sl) {
        MobSpells.face(mob, target);
        Vec3 eyes = mob.getEyePosition();
        Vec3 end = MobSpells.lineEnd(mob, sl, eyes, MobSpells.toward(mob, target), JusticiarPathwayInterrogation.PIERCING_RANGE);
        List<LivingEntity> onLine = MobSpells.enemiesOnLine(mob, sl, eyes, end, JusticiarPathwayInterrogation.PIERCING_WIDTH);
        List<LivingEntity> hits = new ArrayList<>(onLine.subList(0, Math.min(JusticiarPathwayInterrogation.PIERCING_MAX, onLine.size())));
        JusticiarPathwayFx.psychicPiercing(sl, mob, end, hits);
        for (LivingEntity one : hits) {
            boolean spirit = Marionette.isMarionette(one) || Marionette.isSummoned(one);
            float damage = JusticiarPathwayInterrogation.PIERCING_DAMAGE;
            Spells.strikeTrue(mob, one, spirit ? damage * JusticiarPathwayInterrogation.PIERCING_SPIRIT : damage);
            JusticiarPathwayFx.piercingHit(sl, one, spirit);
        }
        return true;
    }

    private static boolean whipOfPain(Mob mob, LivingEntity target, ServerLevel sl) {
        MobSpells.face(mob, target);
        JusticiarPathwayFx.whipOfPain(sl, mob, target);
        Later.run(sl, JusticiarPathwayFx.WHIP_LANDS, () -> {
            if (!MobSpells.casterStillHere(mob, sl) || !target.isAlive() || target.level() != sl) return;
            Spells.strikeTrue(mob, target, JusticiarPathwayInterrogation.WHIP_DAMAGE);
            if (!target.isAlive()) return;
            int ticks = JusticiarPathwayInterrogation.WHIP_TICKS;
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 2));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 0));
            if (target instanceof Player victim) {
                victim.setSprinting(false);
                victim.addEffect(new MobEffectInstance(MobEffects.NAUSEA, JusticiarPathwayInterrogation.WHIP_SHAKE_TICKS, 0));
            }
            boolean wasHidden = Concealment.isHidden(target);
            if (wasHidden) Concealment.reveal(target);
            Exposed.apply(target, JusticiarPathwayInterrogation.WHIP_EXPOSED);
            if (wasHidden) JusticiarPathwayFx.truthOut(sl, target);
            JusticiarPathwayFx.trembling(sl, target, ticks, "ho_whip_" + target.getId());
        });
        return true;
    }

    // =========================
    // Key 4: the Verdict wheel
    // =========================

    private static boolean imprison(Mob mob, LivingEntity target, ServerLevel sl) {
        boolean confinement = MobSpells.hasSequence(mob, JusticiarPathwayVerdicts.CONFINEMENT_SEQUENCE);
        int ticks = confinement ? JusticiarPathwayVerdicts.CONFINEMENT_TICKS : JusticiarPathwayVerdicts.IMPRISON_TICKS;
        String tag = "ho_mob_imprison_" + target.getId() + "_" + sl.getGameTime();
        MobSpells.face(mob, target);
        if (confinement) JusticiarPathwayFx.confinement(sl, mob, target, ticks, tag);
        else JusticiarPathwayFx.imprison(sl, mob, target, ticks, tag);
        Later.run(sl, JusticiarPathwayFx.IMPRISON_LANDS, () -> {
            if (!target.isAlive() || target.level() != sl) return;
            Root.apply(target, ticks, RootRestriction.EVERYTHING);
            if (confinement) Substitute.disarm(target);
        });
        Later.run(sl, JusticiarPathwayFx.IMPRISON_LANDS + ticks, () -> JusticiarPathwayFx.imprisonEnd(sl, target, tag));
        return true;
    }

    private static boolean exile(Mob mob, LivingEntity target, ServerLevel sl) {
        boolean intoVoid = MobSpells.hasSequence(mob, JusticiarPathwayVerdicts.VOID_SEQUENCE);
        boolean hurricane = MobSpells.hasSequence(mob, JusticiarPathwayVerdicts.HURRICANE_SEQUENCE);
        Vec3 away = target.position().subtract(mob.position());
        Vec3 flat = new Vec3(away.x, 0, away.z);
        Vec3 direction = flat.lengthSqr() < 1.0E-4 ? Spells.flatLook(mob) : flat.normalize();
        MobSpells.face(mob, target);
        JusticiarPathwayFx.exile(sl, mob, target, target.position().add(direction.scale(JusticiarPathwayVerdicts.EXILE_SHOWN)));
        Later.run(sl, JusticiarPathwayFx.EXILE_LANDS, () -> {
            if (!MobSpells.casterStillHere(mob, sl) || !target.isAlive() || target.level() != sl) return;
            Vec3 at = target.position();
            if (hurricane) {
                JusticiarPathwayFx.exileHurricane(sl, at, JusticiarPathwayVerdicts.HURRICANE_RADIUS);
                for (LivingEntity near : MobSpells.enemiesAround(mob, sl, at, JusticiarPathwayVerdicts.HURRICANE_RADIUS)) {
                    if (near != target) Spells.push(near, at, JusticiarPathwayVerdicts.HURRICANE_PUSH, JusticiarPathwayVerdicts.EXILE_LIFT * 0.6);
                }
            }
            if (intoVoid) {
                String tag = "ho_mob_void_" + target.getId() + "_" + sl.getGameTime();
                Vec3 chest = target.getBoundingBox().getCenter();
                JusticiarPathwayFx.exileVoid(sl, target, JusticiarPathwayVerdicts.VOID_TICKS, tag);
                Exile.banish(target, JusticiarPathwayVerdicts.VOID_TICKS, at, (who, level) -> JusticiarPathwayFx.exileReturn(level, chest, tag));
                return;
            }
            Spells.push(target, mob.position(), JusticiarPathwayVerdicts.EXILE_PUSH, JusticiarPathwayVerdicts.EXILE_LIFT);
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, JusticiarPathwayVerdicts.EXILE_SLOW_TICKS, 1));
        });
        return true;
    }

    private static boolean death(Mob mob, LivingEntity target, ServerLevel sl) {
        Vec3 stand = MobSpells.spotBefore(mob, sl, target);
        if (stand == null) return false;                                          // no room: nothing spent
        boolean wound = MobSpells.hasSequence(mob, JusticiarPathwayVerdicts.WOUND_SEQUENCE);
        Vec3 from = mob.position();
        if (!MobSpells.stepTo(mob, sl, stand)) return false;
        MobSpells.face(mob, target);
        JusticiarPathwayFx.death(sl, mob, from, target, wound);
        Later.run(sl, JusticiarPathwayFx.DEATH_LANDS, () -> {
            if (!MobSpells.casterStillHere(mob, sl) || !target.isAlive() || target.level() != sl) return;
            float damage = JusticiarPathwayVerdicts.DEATH_DAMAGE;
            Spells.strikeTrue(mob, target, wound ? damage * JusticiarPathwayVerdicts.WOUND_MORE : damage);
            if (!target.isAlive()) return;
            Root.apply(target, JusticiarPathwayVerdicts.DEATH_STUN, RootRestriction.EVERYTHING);
            if (target instanceof Player stunned) JusticiarPathwayFx.status(stunned, JusticiarPathwayFx.Status.STUNNED, JusticiarPathwayVerdicts.DEATH_STUN);
            if (wound) target.addEffect(new MobEffectInstance(MobEffects.WITHER, JusticiarPathwayVerdicts.WOUND_TICKS, 1));
        });
        return true;
    }

    private static boolean maintainSecrecy(Mob mob, LivingEntity target, ServerLevel sl) {
        int ticks = JusticiarPathwayVerdicts.SECRECY_TICKS;
        String tag = "ho_mob_secrecy_" + target.getId();
        MobSpells.face(mob, target);
        JusticiarPathwayFx.maintainSecrecy(sl, mob, target, ticks, tag);
        if (target instanceof Player) {
            Silence.apply(target, ticks);
        } else {
            AbilityLock.apply(target, ticks);
            if (target instanceof Mob other) Forgotten.apply(other, mob, JusticiarPathwayVerdicts.SECRECY_FORGET_TICKS);
        }
        Later.run(sl, ticks, () -> JusticiarPathwayFx.secrecyEnd(sl, target, tag));
        return true;
    }

    private static boolean deprivation(Mob mob, LivingEntity target, ServerLevel sl) {
        int ticks;
        int count;
        if (target instanceof Player victim) {
            int many = MobSpells.hasSequence(mob, JusticiarPathwayVerdicts.DEPRIVE_MORE_SEQUENCE) ? JusticiarPathwayVerdicts.DEPRIVE_MORE : 1;
            List<Integer> keys = KeySeal.lastUsed(victim, many);
            if (keys.isEmpty()) return false;                                     // nothing to take: nothing spent
            ticks = JusticiarPathwayVerdicts.DEPRIVATION_TICKS;
            count = keys.size();
            for (int key : keys) KeySeal.seal(victim, key, ticks);
        } else {
            ticks = JusticiarPathway.isBoss(target) ? JusticiarPathwayVerdicts.DEPRIVATION_BOSS_TICKS : JusticiarPathwayVerdicts.DEPRIVATION_TICKS;
            if (!AbilityLock.apply(target, ticks)) return false;
            count = 1;
        }
        String tag = "ho_mob_deprived_" + target.getId();
        MobSpells.face(mob, target);
        JusticiarPathwayFx.deprivation(sl, mob, target, count);
        Later.run(sl, JusticiarPathwayFx.DEPRIVED, () -> {
            if (target.isAlive()) JusticiarPathwayFx.deprived(sl, target, ticks, tag);
        });
        Later.run(sl, JusticiarPathwayFx.DEPRIVED + ticks, () -> JusticiarPathwayFx.deprivedEnd(sl, target, tag));
        return true;
    }

    private static boolean execution(Mob mob, LivingEntity target, ServerLevel sl) {
        String tag = "ho_mob_execution_" + mob.getId() + "_" + sl.getGameTime();
        float healthBefore = mob.getHealth();
        MobSpells.face(mob, target);
        JusticiarPathwayFx.execution(sl, mob, target, tag);
        Later.run(sl, JusticiarPathwayFx.EXECUTION_LANDS, () -> {
            if (!MobSpells.casterStillHere(mob, sl)) return;
            boolean broken = mob.getHealth() < healthBefore;                      // a blow it took breaks it
            if (broken || !target.isAlive() || target.level() != sl
                    || target.distanceTo(mob) > JusticiarPathwayVerdicts.EXECUTION_RANGE || !mob.hasLineOfSight(target)) {
                JusticiarPathwayFx.executionBroken(sl, mob, target, tag);
                return;
            }
            boolean low = target.getHealth() < target.getMaxHealth() * JusticiarPathwayVerdicts.EXECUTION_THRESHOLD;
            boolean strong = target instanceof Player || JusticiarPathway.isBoss(target);
            boolean slain = low && !strong;
            JusticiarPathwayFx.executionStrike(sl, mob, target, slain);
            float damage = JusticiarPathwayVerdicts.EXECUTION_DAMAGE;
            Spells.strikeTrue(mob, target, slain ? target.getHealth() + target.getAbsorptionAmount() + damage
                    : low ? damage * JusticiarPathwayVerdicts.EXECUTION_STRONG : damage);
        });
        return true;
    }

    // =========================
    // Key 5: the Decree wheel
    // =========================

    private static boolean prohibit(Mob mob, ServerLevel sl, JusticiarPathwayFx.Rule look, Decree.Rule rule) {
        List<Decree.Rule> rules = new ArrayList<>(List.of(rule));
        if (rule == Decree.Rule.CONCEALMENT && MobSpells.hasSequence(mob, JusticiarPathwayDecrees.STAND_INS_SEQUENCE)) rules.add(Decree.Rule.STAND_INS);
        if (MobSpells.hasSequence(mob, JusticiarPathwayDecrees.MARIONETTES_SEQUENCE)) rules.add(Decree.Rule.MARIONETTES);
        return writeLaw(mob, sl, DECREE_SLOT, groundOf(mob, sl), JusticiarPathwayDecrees.PROHIBITION_RADIUS,
                JusticiarPathwayDecrees.PROHIBITION_TICKS, look, rules);
    }

    private static boolean imperativeReality(Mob mob, LivingEntity target, ServerLevel sl) {
        return writeLaw(mob, sl, DECREE_SLOT, groundOf(mob, sl), JusticiarPathwayDecrees.REALITY_RADIUS,
                JusticiarPathwayDecrees.REALITY_TICKS, JusticiarPathwayFx.Rule.REALITY, List.of(Decree.Rule.REALITY));
    }

    private static boolean contract(Mob mob, LivingEntity target, ServerLevel sl) {
        int ticks = JusticiarPathwayDecrees.CONTRACT_TICKS;
        SIGNERS.put(target.getUUID(), new Bond(mob.getUUID(), sl.getGameTime() + ticks));
        CONTRACT_BREACHES.remove(target.getUUID());
        CONTRACT_LAST_BREACH.remove(target.getUUID());
        String tag = "ho_mob_contract_" + mob.getId();
        MobSpells.face(mob, target);
        JusticiarPathwayFx.contract(sl, mob, target, ticks, tag);
        Later.run(sl, ticks, () -> {
            Bond bond = SIGNERS.get(target.getUUID());
            if (bond != null && bond.mob().equals(mob.getUUID()) && bond.until() <= sl.getGameTime()) endContract(sl, target, tag);
        });
        return true;
    }

    private static void endContract(ServerLevel sl, LivingEntity signer, String tag) {
        SIGNERS.remove(signer.getUUID());
        CONTRACT_BREACHES.remove(signer.getUUID());
        CONTRACT_LAST_BREACH.remove(signer.getUUID());
        JusticiarPathwayFx.contractTear(sl, signer, tag);
    }

    /** The signer tried to harm the mob it signed for: refused, and punished like a player's Contract. */
    private static void contractBroken(Mob mob, LivingEntity signer, ServerLevel sl) {
        long now = sl.getGameTime();
        Long last = CONTRACT_LAST_BREACH.get(signer.getUUID());
        if (last != null && now - last < JusticiarPathwayDecrees.CONTRACT_GAP) return;
        CONTRACT_LAST_BREACH.put(signer.getUUID(), now);
        int step = ++CONTRACT_BREACHES.computeIfAbsent(signer.getUUID(), id -> new int[1])[0];
        JusticiarPathwayFx.contractViolation(sl, signer, Math.min(3, step));
        Later.run(sl, 1, () -> {
            if (!signer.isAlive() || !MobSpells.casterStillHere(mob, sl)) return;
            if (step == 1) Root.apply(signer, JusticiarPathwayDecrees.CONTRACT_STAGGER, RootRestriction.MOVE, RootRestriction.ATTACK);
            else if (step == 2) Spells.strikeTrue(mob, signer, JusticiarPathwayDecrees.CONTRACT_DAMAGE);
            else Root.apply(signer, JusticiarPathwayDecrees.CONTRACT_HOLD, RootRestriction.EVERYTHING);
        });
    }

    /**
     * A Decree of 'rules' round 'center' for 'ticks', written by the mob into 'slot' (it replaces the one there), with
     * its look and the Violation ladder of a player's Decree (no layers, no recoil).
     */
    private static boolean writeLaw(Mob mob, ServerLevel sl, String slot, Vec3 center, double radius, int ticks,
                                    JusticiarPathwayFx.Rule look, List<Decree.Rule> rules) {
        String tag = "ho_mob_" + slot + "_" + mob.getId();
        Decree.close(mob, slot);
        Decree.at(center, radius)
                .forbid(rules.toArray(new Decree.Rule[0]))
                .height(JusticiarPathwayDecrees.DECREE_HEIGHT)
                .lasts(ticks)
                .binds(enemy -> !strongerThan(mob, enemy))
                .onViolation((who, rule, count, level) -> punish(mob, who, rule, count, level))
                .onPulse(40, left -> JusticiarPathwayFx.decreeTick(sl, center, radius, look))
                .onEnd(() -> {
                    if (look == JusticiarPathwayFx.Rule.REALITY) JusticiarPathwayFx.realityEnd(sl, center, radius, tag);
                    else JusticiarPathwayFx.decreeEnd(sl, center, radius, tag);
                })
                .write(mob, sl, slot);
        if (look == JusticiarPathwayFx.Rule.REALITY) JusticiarPathwayFx.reality(sl, mob, center, radius, ticks, tag);
        else if (look == JusticiarPathwayFx.Rule.RESURRECTION) JusticiarPathwayFx.lawNoReturn(sl, mob, center, radius, ticks, tag);
        else JusticiarPathwayFx.decree(sl, mob, center, radius, ticks, look, tag);
        return true;
    }

    /** The Violation ladder (JusticiarPathwayDecrees.punish): 1st staggered, 2nd, 3rd and on hurt harder and held. */
    private static void punish(Mob mob, LivingEntity who, Decree.Rule rule, int count, ServerLevel sl) {
        JusticiarPathwayFx.violation(sl, who, count);
        switch (rule) {
            case CONCEALMENT -> JusticiarPathwayFx.revealed(sl, who);
            case RESURRECTION -> JusticiarPathwayFx.revivalVoided(sl, who);
            case MARIONETTES -> JusticiarPathwayFx.puppetFrozen(sl, who);
            default -> JusticiarPathwayFx.refused(sl, who);
        }
        Later.run(sl, 1, () -> {
            if (!who.isAlive() || !MobSpells.casterStillHere(mob, sl)) return;
            if (count <= 1) {
                Root.apply(who, JusticiarPathwayDecrees.LADDER_STAGGER, RootRestriction.MOVE, RootRestriction.ATTACK);
            } else if (count == 2) {
                Spells.strikeTrue(mob, who, JusticiarPathwayDecrees.LADDER_DAMAGE_2);
            } else if (count == 3) {
                Spells.strikeTrue(mob, who, JusticiarPathwayDecrees.LADDER_DAMAGE_3);
                Root.apply(who, JusticiarPathwayDecrees.LADDER_HOLD_3, RootRestriction.EVERYTHING);
            } else {
                Spells.strikeTrue(mob, who, JusticiarPathwayDecrees.LADDER_DAMAGE_4);
                Root.apply(who, JusticiarPathwayDecrees.LADDER_HOLD_4, RootRestriction.EVERYTHING);
            }
        });
    }

    /** Stronger than the mob: a boss, or a Beyonder of a higher Sequence (a lower number). Not bound by its Decrees. */
    private static boolean strongerThan(Mob mob, LivingEntity enemy) {
        if (JusticiarPathway.isBoss(enemy)) return true;
        return Beyonders.isBeyonder(enemy) && Beyonders.sequenceOf(enemy) < BeyonderMobs.sequence(mob);
    }

    private static Vec3 groundOf(Mob mob, ServerLevel sl) {
        return mob.onGround() ? mob.position() : Spells.groundAt(mob, sl, mob.position());
    }

    // =========================
    // Key 6: Punishment, Sword of Judgment
    // =========================

    private static boolean punishment(Mob mob, LivingEntity target, ServerLevel sl) {
        CONVICTS.values().removeIf(bond -> bond.mob().equals(mob.getUUID()));     // one Convict at a time
        int ticks = PUNISHMENT_TICKS;
        Bond bond = new Bond(mob.getUUID(), sl.getGameTime() + ticks);
        CONVICTS.put(target.getUUID(), bond);
        String tag = "ho_mob_convict_" + mob.getId();
        MobSpells.face(mob, target);
        JusticiarPathwayFx.punishmentEnd(sl, mob, target, tag);
        JusticiarPathwayFx.punishment(sl, mob, target, ticks, tag);
        markConvict(sl, mob, target, bond, tag);
        return true;
    }

    /** Once a second while this naming lasts: the Convict glows and is slowed; then its marks come off. */
    private static void markConvict(ServerLevel sl, Mob mob, LivingEntity convict, Bond bond, String tag) {
        boolean still = CONVICTS.get(convict.getUUID()) == bond && bond.until() > sl.getGameTime();
        if (!still || !convict.isAlive() || !MobSpells.casterStillHere(mob, sl)) {
            CONVICTS.remove(convict.getUUID(), bond);
            if (!CONVICTS.containsKey(convict.getUUID())) Physique.remove(convict, Attributes.MOVEMENT_SPEED, CONVICT_SLOW_MOB_ID);
            JusticiarPathwayFx.punishmentEnd(sl, mob, convict, tag);
            return;
        }
        Spells.keepEffect(convict, MobEffects.GLOWING, 0, 40);
        Physique.keep(convict, Attributes.MOVEMENT_SPEED, CONVICT_SLOW_MOB_ID, CONVICT_SLOW, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true);
        Later.run(sl, 20, () -> markConvict(sl, mob, convict, bond, tag));
    }

    private static boolean isConvictOf(LivingEntity target, Mob mob) {
        Bond bond = CONVICTS.get(target.getUUID());
        return bond != null && bond.mob().equals(mob.getUUID()) && bond.until() > target.level().getGameTime();
    }

    private static boolean swordOfJudgment(Mob mob, LivingEntity target, ServerLevel sl) {
        Vec3 stand = MobSpells.spotBefore(mob, sl, target);
        if (stand == null) return false;
        judge(mob, sl, target, stand);
        return true;
    }

    /** The Judgment: one stride before it, its harmful effects stripped, and the cut that nothing softens. */
    private static void judge(Mob mob, ServerLevel sl, LivingEntity target, Vec3 stand) {
        int disorder = Disorder.of(target);
        Vec3 from = mob.position();
        if (stand != null) MobSpells.stepTo(mob, sl, stand);
        MobSpells.face(mob, target);
        JusticiarPathwayFx.swordOfJudgment(sl, mob, from, target);
        Spells.cleanse(mob);
        JusticiarPathwayFx.judgmentCleanse(sl, mob);
        Later.run(sl, JusticiarPathwayFx.SWORD_LANDS, () -> {
            if (!MobSpells.casterStillHere(mob, sl) || !target.isAlive() || target.level() != sl) return;
            float times = Math.min(SWORD_MAX, 1f + SWORD_PER_DISORDER * disorder);
            Spells.strikeTrue(mob, target, SWORD_DAMAGE * times);
        });
    }

    // =========================
    // Key 7: the Order wheel
    // =========================

    private static boolean balance(Mob mob, LivingEntity target, ServerLevel sl) {
        boolean boss = JusticiarPathway.isBoss(target);
        float mine = mob.getMaxHealth();
        float its = target.getMaxHealth();
        if (!boss && its <= mine) return false;
        int ticks = boss ? JusticiarPathwayOrder.BALANCE_MIN_TICKS
                : Math.max(JusticiarPathwayOrder.BALANCE_MIN_TICKS, Math.round(JusticiarPathwayOrder.BALANCE_TICKS * mine / its));
        String tag = "ho_mob_balance_" + mob.getId();
        MobSpells.face(mob, target);
        JusticiarPathwayFx.balance(sl, mob, target, ticks, tag);
        Later.run(sl, JusticiarPathwayFx.BALANCE_SETTLED, () -> {
            if (!target.isAlive() || !MobSpells.casterStillHere(mob, sl)) return;
            weigh(mob, target);
        });
        Later.run(sl, JusticiarPathwayFx.BALANCE_SETTLED + ticks, () -> {
            for (int i = 0; i < JusticiarPathwayOrder.WEIGHED.size(); i++) {
                Physique.remove(target, JusticiarPathwayOrder.WEIGHED.get(i), JusticiarPathwayOrder.WEIGHED_IDS.get(i));
            }
            JusticiarPathwayFx.balanceEnd(sl, mob, target, tag);
        });
        return true;
    }

    /** Each thing it has more of than the mob is lowered to the mob's (JusticiarPathwayOrder.weigh). */
    private static void weigh(Mob mob, LivingEntity target) {
        for (int i = 0; i < JusticiarPathwayOrder.WEIGHED.size(); i++) {
            Holder<Attribute> attribute = JusticiarPathwayOrder.WEIGHED.get(i);
            Identifier id = JusticiarPathwayOrder.WEIGHED_IDS.get(i);
            Physique.remove(target, attribute, id);
            AttributeInstance its = target.getAttribute(attribute);
            AttributeInstance mine = mob.getAttribute(attribute);
            if (its == null || mine == null || its.getValue() <= mine.getValue() || its.getValue() <= 0) continue;
            Physique.keep(target, attribute, id, mine.getValue() / its.getValue() - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true);
        }
    }

    private static boolean divideBattlefield(Mob mob, LivingEntity target, ServerLevel sl) {
        Vec3 center = mob.position();
        double radius = JusticiarPathwayOrder.DIVIDE_RADIUS;
        float mine = mob.getMaxHealth();
        for (LivingEntity enemy : MobSpells.enemiesAround(mob, sl, center, radius)) {
            if (!JusticiarPathway.isBoss(enemy) && enemy.getMaxHealth() <= mine * JusticiarPathwayOrder.DIVIDE_TOO_STRONG) continue;
            Vec3 away = new Vec3(enemy.getX() - center.x, 0, enemy.getZ() - center.z);
            if (away.lengthSqr() < 0.01) away = Spells.flatLook(mob);
            Vec3 out = Spells.groundAt(mob, sl, center.add(away.normalize().scale(radius + JusticiarPathwayOrder.DIVIDE_THROWN)).add(0, 2, 0));
            JusticiarPathwayFx.thrownOut(sl, enemy);
            enemy.teleportTo(out.x, out.y, out.z);
            Spells.push(enemy, center, 0.6, 0.3);
        }
        String tag = "ho_mob_divide_" + mob.getId();
        Dome.at(center, radius)
                .lasts(JusticiarPathwayOrder.DIVIDE_TICKS)
                .keepsEnemiesIn()
                .stopsProjectiles()
                .onBlock(at -> JusticiarPathwayFx.divideBlocked(sl, at))
                .onEnd(() -> JusticiarPathwayFx.divideEnd(sl, center, radius, tag))
                .raise(mob, sl, DIVIDE_DOME);
        JusticiarPathwayFx.divideBattlefield(sl, mob, center, radius, JusticiarPathwayOrder.DIVIDE_TICKS, tag);
        return true;
    }

    private static boolean lawNoReturn(Mob mob, LivingEntity target, ServerLevel sl) {
        return writeLaw(mob, sl, DECREE_SLOT, groundOf(mob, sl), JusticiarPathwayOrder.NO_RETURN_RADIUS,
                JusticiarPathwayOrder.NO_RETURN_TICKS, JusticiarPathwayFx.Rule.RESURRECTION,
                List.of(Decree.Rule.RESURRECTION, Decree.Rule.MARIONETTES));
    }

    private static boolean orderProxy(Mob mob, LivingEntity target, ServerLevel sl) {
        boolean justiciar = MobSpells.hasSequence(mob, JusticiarPathwayOrder.COURT_SEQUENCE);
        int ticks = justiciar ? JusticiarPathwayOrder.PROXY_JUSTICIAR_TICKS : JusticiarPathwayOrder.PROXY_TICKS;
        mob.addEffect(new MobEffectInstance(MobEffects.STRENGTH, ticks, 3));
        mob.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, ticks, 2));
        mob.addEffect(new MobEffectInstance(MobEffects.SPEED, ticks, 1));
        String tag = "ho_mob_proxy_" + mob.getId();
        JusticiarPathwayFx.orderProxy(sl, mob, ticks, tag);
        for (int t = 4; t < ticks; t += 4) {                                      // no root or Silence holds it
            Later.run(sl, t, () -> {
                if (!MobSpells.casterStillHere(mob, sl)) return;
                if (Root.isRooted(mob)) Root.remove(mob);
                JusticiarPathwayFx.proxyTick(sl, mob);
            });
        }
        Later.run(sl, ticks, () -> {                                              // then it pays
            if (!MobSpells.casterStillHere(mob, sl)) return;
            int spent = justiciar ? JusticiarPathwayOrder.SPENT_JUSTICIAR_TICKS : JusticiarPathwayOrder.SPENT_TICKS;
            mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, spent, 2));
            mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, spent, 1));
            MobSpirituality.set(mob, MobSpirituality.get(mob) * (1f - JusticiarPathwayOrder.SPENT_SPIRITUALITY));
            JusticiarPathwayFx.proxyEnd(sl, mob, tag);
        });
        return true;
    }

    private static boolean quellDisorder(Mob mob, LivingEntity target, ServerLevel sl) {
        Vec3 at = mob.position();
        double radius = JusticiarPathwayOrder.QUELL_RADIUS;
        JusticiarPathwayFx.quellDisorder(sl, mob, radius);
        for (LivingEntity one : Spells.livingAround(mob, sl, at, radius)) {
            if (Spells.isFriend(mob, one)) {
                Spells.cleanse(one);
                JusticiarPathwayFx.cleansed(sl, one);
            } else if (Spells.isEnemy(mob, one) && Dispel.statuses(one) > 0) {
                JusticiarPathwayFx.quelled(sl, one);
            }
        }
        Spells.cleanse(mob);
        JusticiarPathwayFx.cleansed(sl, mob);
        Zone.closeNear(sl, at, radius, owner -> owner != mob && Spells.isEnemy(mob, owner));
        for (Dome.Raised dome : Dome.raisedAt(sl, at)) {
            if (dome.owner() != mob && Spells.isEnemy(mob, dome.owner())) Dome.close(dome.owner(), dome.name());
        }
        return true;
    }

    private static boolean courtOfJudgment(Mob mob, LivingEntity target, ServerLevel sl) {
        Vec3 center = mob.position();
        double radius = JusticiarPathwayOrder.COURT_RADIUS;
        String tag = "ho_mob_court_" + mob.getId();
        int[] written = {0};
        Decree.at(center, radius)
                .height(JusticiarPathwayOrder.COURT_HEIGHT)
                .lasts(JusticiarPathwayOrder.COURT_TICKS)
                .binds(enemy -> !strongerThan(mob, enemy))
                .onViolation((who, rule, count, level) -> sentence(mob, who, count, level))
                .onPulse(JusticiarPathwayOrder.COURT_CLAUSE_EVERY, left -> {
                    if (written[0] >= JusticiarPathwayOrder.CLAUSES.length) return;
                    Decree.forbid(mob, COURT_DECREE, JusticiarPathwayOrder.CLAUSES[written[0]]);
                    written[0]++;
                    JusticiarPathwayFx.clause(sl, center, radius, written[0]);
                })
                .onEnd(() -> JusticiarPathwayFx.adjourn(sl, center, radius, tag))
                .write(mob, sl, COURT_DECREE);
        JusticiarPathwayFx.court(sl, mob, center, radius, JusticiarPathwayOrder.COURT_TICKS, tag);
        return true;
    }

    /** The Court's sentence (JusticiarPathwayOrder.sentence): a warning, then harder each breach, up to Death. */
    private static void sentence(Mob mob, LivingEntity who, int breach, ServerLevel sl) {
        JusticiarPathwayFx.judged(sl, who, Math.min(4, breach));
        Later.run(sl, 1, () -> {
            if (!who.isAlive() || !MobSpells.casterStillHere(mob, sl)) return;
            if (breach <= 1) {
                Root.apply(who, JusticiarPathwayOrder.SENTENCE_STAGGER, RootRestriction.MOVE, RootRestriction.ATTACK);
                Spells.keepEffect(who, MobEffects.GLOWING, 0, JusticiarPathwayOrder.SENTENCE_MARK);
            } else if (breach == 2) {
                Spells.strikeTrue(mob, who, JusticiarPathwayOrder.SENTENCE_DAMAGE_2);
                Root.apply(who, JusticiarPathwayOrder.SENTENCE_HOLD_2, RootRestriction.EVERYTHING);
            } else if (breach == 3) {
                Spells.strikeTrue(mob, who, JusticiarPathwayOrder.SENTENCE_DAMAGE_3);
                if (!who.isAlive()) return;
                Root.apply(who, JusticiarPathwayOrder.SENTENCE_HOLD_3, RootRestriction.EVERYTHING);
                judge(mob, sl, who, MobSpells.spotBefore(mob, sl, who));          // free and instant
            } else {
                NoHeal.apply(who, JusticiarPathwayOrder.SENTENCE_NO_HEAL);
                Spells.strikeTrue(mob, who, JusticiarPathwayOrder.SENTENCE_DEATH);
            }
        });
    }

    // =========================
    // Events: the Convict's 30%, and the Contract
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class JusticiarPathwayMobEvents {

        private JusticiarPathwayMobEvents() {}

        /** A mob's hits on its Convict deal CONVICT_MORE_DAMAGE. */
        @SubscribeEvent
        public static void onJusticiarPathwayMobHurt(LivingHurtEvent event) {
            LivingEntity target = event.getEntity();
            if (!(target.level() instanceof ServerLevel sl) || CONVICTS.isEmpty()) return;
            if (event.getSource().getEntity() instanceof Mob mob && isConvictOf(target, mob)) {
                event.setAmount(event.getAmount() * CONVICT_MORE_DAMAGE);
                JusticiarPathwayFx.convictHit(sl, target);
            }
        }

        /** The signer of a mob's Contract cannot harm it (each try is a Violation); the mob striking the signer tears it. */
        @SubscribeEvent(priority = Priority.HIGH)
        public static boolean onJusticiarPathwayMobContract(LivingAttackEvent event) {
            if (SIGNERS.isEmpty()) return false;
            LivingEntity victim = event.getEntity();
            if (!(victim.level() instanceof ServerLevel sl)) return false;
            if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == victim) return false;
            Bond bond = SIGNERS.get(attacker.getUUID());
            if (bond != null && victim instanceof Mob mob && bond.mob().equals(mob.getUUID())) {
                if (bond.until() <= sl.getGameTime()) {
                    SIGNERS.remove(attacker.getUUID());
                    return false;
                }
                contractBroken(mob, attacker, sl);
                return true;
            }
            Bond signed = SIGNERS.get(victim.getUUID());
            if (signed != null && signed.mob().equals(attacker.getUUID())) endContract(sl, victim, "ho_mob_contract_" + attacker.getId());
            return false;
        }
    }
}
