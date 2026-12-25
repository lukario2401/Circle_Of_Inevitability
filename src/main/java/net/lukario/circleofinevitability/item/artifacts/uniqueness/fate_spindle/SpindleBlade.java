package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictBlade;
import net.lukario.circleofinevitability.combat.Executions;
import net.lukario.circleofinevitability.combat.Executions.Outcome;
import net.lukario.circleofinevitability.combat.FiledDamage;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PassedOn;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.PlayerSet;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.combat.WhatHit;
import net.lukario.circleofinevitability.status.BentFate;
import net.lukario.circleofinevitability.status.Dispel;
import net.lukario.circleofinevitability.status.NoHeal;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * The Judge's blade of The Fate Spindle (part 8), in the three ways it falls. Who may be judged, what a boss loses at most and
 * how a player can still be saved is combat/Executions' to say, for all of them and for The Last Edict.
 *
 *   SpindleBlade.judge(player, foe)             // one stroke of its own: an edict broken three times, a power that judges
 *   SpindleBlade.judge(player, foe, .5f)        // half as hard (many at once)
 *   SpindleBlade.blow(player, foe, source)      // the bearer's own blow is landing: the Judge's gift goes with it (JudgesHand)
 *   SpindleBlade.inHand(player)                 // she lends it to them now
 *
 * A STROKE (judge): whoever is already below the line ends (ENDS_BELOW of their health, a boss ENDS_BOSS_BELOW). The others lose
 * STROKE_DAMAGE past armour, then end if that brought them below it (never a boss), or else lose one blessing or ward. A
 * boss feels it in full once in STROKE_BOSS_EVERY_SECONDS, whoever strikes; in between it loses STROKE_BOSS_AGAIN of its health at most.
 *
 * THE FREE BLADE (blow): while the Judge leads and the open spindle is in either hand, every blow by hand or weapon goes HAND_PAST_ARMOUR
 * past armour; a tick later, when it has landed, what is below the line ends, and if it is not one blessing or ward is cut. (In that
 * order, so that a ward against death still answers the blow it was worn for.) Each full round makes both 15% stronger; the boss's
 * line stays where it is. The Pathway's own blade is the better one: while an Eternal Edict player has it drawn, this one is
 * put by. A blow somebody holds back (combat/FiledDamage) is judged when it strikes, and only its edge comes with it when it lands.
 *
 * BLADE OF FATE (bladeOfFate, on R): BLADE_DAMAGE past armour, 10% more for each thread held of it, every buff and ward gone, and
 * nothing heals it for BLADE_NO_HEAL_SECONDS. It is raised at once and comes down FateSpindleFx.GREAT_BLADE_LANDS ticks later, wherever
 * the foe is by then and as strong as it was raised, whatever is in the bearer's hand; one who dies (Eternal Life too), leaves or loses the
 * spindle first never brings it down. Struck first and stripped after, for the same reason.
 *
 * The Judge's work is counted by JudgesHand from the harm itself, whichever of these did it.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SpindleBlade {

    /** On a boss: a stroke it has felt in full, by anyone's Judge. */
    private static final String FELT = "circle_of_inevitability_fate_spindle_judged";

    /** Whose hand shows her blade now. */
    private static final PlayerSet SHOWN = PlayerSet.clearedOn(PlayerMap.Clear.LOGOUT);
    /** Blows that are held back and were judged as they struck. A DamageSource with somebody behind it is made for one blow. */
    private static final Set<DamageSource> HELD_BACK = Collections.newSetFromMap(new WeakHashMap<>());

    private SpindleBlade() {}

    // =========================
    // A stroke of its own
    // =========================

    /**
     * The blade comes down on the foe (the third breaking of an edict, a judging chord...). True if it fell: they have the
     * spindle and the foe may be judged. Not for a blow that is landing on that same foe right now (blow).
     */
    public static boolean judge(ServerPlayer player, LivingEntity foe) {
        return judge(player, foe, 1f);
    }

    /** The same, so many times as hard (0.5: half). A boss's share is never more than the whole stroke's. */
    public static boolean judge(ServerPlayer player, LivingEntity foe, float strength) {
        float power = FateSpindle.power(player) * strength;
        if (power <= 0 || !Executions.mayJudge(player, foe)) return false;
        boolean boss = Executions.isBoss(foe);
        // before the stroke: a boss must have been brought this low by others' blows
        if (Executions.finish(player, foe, SpindleTuning.ENDS_BELOW, SpindleTuning.ENDS_BOSS_BELOW) == Outcome.SPARED) {
            boolean rests = boss && Timers.active(foe, FELT);
            Executions.stroke(player, foe, SpindleTuning.STROKE_DAMAGE * power,
                    Math.min(1f, strength) * (rests ? SpindleTuning.STROKE_BOSS_AGAIN : SpindleTuning.STROKE_BOSS_SHARE));
            if (boss && !rests) Timers.start(foe, FELT, SpindleTuning.STROKE_BOSS_EVERY_SECONDS * 20);
            if (Executions.finish(player, foe, SpindleTuning.ENDS_BELOW, 0) == Outcome.SPARED) cutOne(foe);
        }
        FateSpindleFx.judged(player, foe, !foe.isAlive());
        return true;
    }

    // =========================
    // The free blade
    // =========================

    /** The Judge lends it to them now: she leads, the open spindle is in their hand, and they have not drawn the Pathway's own. */
    public static boolean inHand(Player player) {
        return FateSpindle.awake(player) && Turning.leads(player, Turning.Lady.JUDGE) && !EternalEdictBlade.isDrawn(player);
    }

    /** Her gift, stronger with each full round of the Turning. */
    private static float round(ServerPlayer player) {
        return 1 + SpindleTuning.ROUND_STRONGER * Turning.round(player);
    }

    /**
     * The bearer's blow by hand is landing on this foe (LivingHurtEvent, before armour). True if her blade was in it; false: it is
     * not in their hand, or this one was judged when it struck.
     */
    static boolean blow(ServerPlayer player, LivingEntity foe, DamageSource source) {
        boolean judged = FiledDamage.isLanding();
        if (judged ? !HELD_BACK.remove(source) : !inHand(player) || !Executions.mayJudge(player, foe)) return false;
        EternalEdictBlade.pastArmour(foe, Math.min(1f, SpindleTuning.HAND_PAST_ARMOUR * round(player)));
        if (!judged) judgeBlow(player, foe);
        return !judged;
    }

    /** What the blade does to whoever was struck, once the blow is in. */
    private static void judgeBlow(ServerPlayer player, LivingEntity foe) {
        if (!(foe.level() instanceof ServerLevel sl)) return;
        float line = SpindleTuning.ENDS_BELOW * round(player);
        Later.run(sl, 1, () -> {
            if (foe.level() != sl || !Spells.casterStillHere(player, sl) || !Executions.mayJudge(player, foe)) return;
            Outcome end = Executions.finish(player, foe, line, SpindleTuning.ENDS_BOSS_BELOW);
            if (end == Outcome.SPARED) cutOne(foe);
            else FateSpindleFx.judged(player, foe, end == Outcome.ENDED);
        });
    }

    /** One ward against harm or death, or else its longest blessing (the Pathway's own cut). */
    private static boolean cutOne(LivingEntity foe) {
        if (!foe.isAlive() || !EternalEdictBlade.cutBranch(foe)) return false;
        FateSpindleFx.blessingsCut(foe, 1);
        return true;
    }

    /** A blow that is held back never gets as far as landing now: it is judged here, as it strikes. */
    @SubscribeEvent(priority = Priority.MONITOR)
    public static void onSpindleBladeHeldBack(LivingAttackEvent event, boolean wasCancelled) {
        LivingEntity foe = event.getEntity();
        DamageSource source = event.getSource();
        if (!wasCancelled || FiledDamage.isLanding() || PassedOn.now() || !(source.getEntity() instanceof ServerPlayer player)
                || foe.level().isClientSide() || !inHand(player) || !Executions.mayJudge(player, foe)) return;
        for (FiledDamage.Blow blow : FiledDamage.waiting(foe)) {
            if (blow.source() != source) continue;
            WhatHit.Use use = WhatHit.by(source, foe);
            if (use == null || use.kind() != WhatHit.Kind.BLOW || !HELD_BACK.add(source)) return;
            FateSpindleFx.bladeSwings(player, foe);
            judgeBlow(player, foe);
            return;
        }
    }

    /** Shows it or takes it away, when that has changed: whoever leads, the hand, the seal, the Pathway's own blade. */
    static void show(ServerPlayer player) {
        boolean now = inHand(player);
        if (now == SHOWN.has(player)) return;
        if (now) {
            SHOWN.add(player);
            FateSpindleFx.bladeInHand(player);
        } else {
            SHOWN.remove(player);
            FateSpindleFx.bladeAway(player);
        }
    }

    @SubscribeEvent
    public static void onSpindleBladeTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player() instanceof ServerPlayer player && (SHOWN.has(player) || FateSpindle.awake(player))) show(player);
    }

    @SubscribeEvent
    public static void onSpindleBladeServerStops(ServerStoppingEvent event) {
        SHOWN.clear();
        HELD_BACK.clear();
    }

    // =========================
    // Blade of Fate
    // =========================

    /** R: the one they look at. False, with a word why, when there is nobody. */
    static boolean bladeOfFate(ServerPlayer player, ServerLevel sl) {
        LivingEntity foe = Spells.aimEnemy(player, sl, SpindleTuning.BLADE_RANGE);
        if (foe == null || !Executions.mayJudge(player, foe)) {
            SpindlePowers.say(player, "Look at the enemy whose fate you want to cut.");
            FateSpindleFx.fails(player);
            return false;
        }
        FateSpindleFx.bladeOfFate(player, foe);
        SpindleFoes.fought(player);                             // the blade is raised: the fight is on
        float power = FateSpindle.power(player);                // now: a quick hand may hold a sword again when it lands
        Later.run(sl, FateSpindleFx.GREAT_BLADE_LANDS, () -> {
            if (Spells.casterStillHere(player, sl) && !EternalLife.isAway(player) && FateSpindle.carries(player)
                    && foe.level() == sl && Executions.mayJudge(player, foe)) cutThrough(player, foe, power);
        });
        return true;
    }

    /** One huge cut, as the blade comes down, as strong as they are now. */
    static void cutThrough(ServerPlayer player, LivingEntity foe) {
        cutThrough(player, foe, FateSpindle.power(player));
    }

    private static void cutThrough(ServerPlayer player, LivingEntity foe, float power) {
        float grip = 1 + SpindleTuning.BLADE_PER_THREAD * SpindleThreads.count(player, foe);
        SpindleFoes.fought(player);                             // held back or shrugged off, it was an attack
        Executions.stroke(player, foe, SpindleTuning.BLADE_DAMAGE * power * grip, SpindleTuning.BLADE_BOSS_SHARE);
        if (!foe.isAlive()) return;
        int cut = Executions.justSaved(foe) ? Dispel.boons(foe) : strip(foe);               // what saved them may still be holding them up
        if (cut > 0) FateSpindleFx.blessingsCut(foe, cut);
        int ticks = Math.max(20, Math.round(SpindleTuning.BLADE_NO_HEAL_SECONDS * 20 * power * Executions.resisted(player, foe)));
        NoHeal.apply(foe, ticks);
        FateSpindleFx.noHealing(foe, ticks);
        if (foe instanceof ServerPlayer they) they.sendOverlayMessage(Component.literal("Your fate is cut: no blessing is left on you, and nothing heals you for "
                + Math.round(ticks / 20f) + " s.").withStyle(ChatFormatting.RED));
    }

    /** Every beneficial effect and every ward that protects or hides it. Returns how many there were. */
    private static int strip(LivingEntity foe) {
        int cut = Dispel.boons(foe) + Dispel.statuses(foe);
        if (!BentFate.isRight(foe)) return cut;
        BentFate.end(foe);
        return cut + 1;
    }

    static String percent(float share) {
        return Math.round(share * 100) + "%";
    }
}
