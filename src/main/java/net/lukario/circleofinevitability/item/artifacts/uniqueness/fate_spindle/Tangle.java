package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictLoom;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.DamageLimit;
import net.lukario.circleofinevitability.combat.Executions;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Organisations;
import net.lukario.circleofinevitability.combat.PassedOn;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Tangle (part 3), on R while the eye is open: the fate of the enemy looked at (up to TANGLE_RANGE, 48 blocks) is knotted to
 * something else, picked from a list. The bearer can hold one knot of each kind; a new one takes the old one's place.
 *
 * TO ANOTHER ENEMY near it, for TANGLE_TICKS (20 s): what one does, the other suffers. Every blow either of them lands on anyone
 * else hurts the other as much (TANGLE_SHARE), at most TANGLE_MOST (60), and every power either casts hurts it for TANGLE_CAST_DAMAGE
 * (20), once a second. Half on a boss, less on a stronger Sequence. A blow is counted as it lands: one that something stopped
 * is none, and one that was filed (combat/FiledDamage) counts when it comes due, once.
 *
 * TO THE NEXT DEATH NEAR THE BEARER, for NEXT_DEATH_TICKS (30 s): whatever dies next within NEXT_DEATH_RANGE (24) blocks of them
 * takes the foe along, if it was at least half as great (its full health against the foe's). Else the foe loses as much as
 * the dead one had when it was whole, through everything. A boss, a player or a stronger Sequence never just dies of it: it loses at
 * most NEXT_DEATH_BOSS (12%, and never its last health) or NEXT_DEATH_GREAT (30%) of its full health. Whoever was
 * saved has not died, and the bearer's friends and servants do not count.
 *
 * Nothing runs in circles. All this harm is PassedOn: a tangle does not answer it, a Web of Fate does not share it. The knot to
 * a death is used up before the foe pays for it, a moment later and not inside that death, so each knot takes one along at most.
 *
 * Price: TANGLE_PRICE health and Fate Debt. Both knots come undone when one of the two is gone, when the eye closes, and when the
 * spindle stops working for the bearer.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Tangle {

    static final String LIST = "fate_spindle_tangle";
    private static final String TIED = "fate_spindle_tied", DEATH = "fate_spindle_next_death";
    private static final String ICONS = "blade_of_fate/";
    /** How often it is looked at whether both are still there (ticks). */
    private static final int LOOK = 10;

    /** What one does the other suffers. */
    private static final class Knot {
        final ServerPlayer player;
        final ServerLevel sl;
        final LivingEntity one, other;
        /** The next cast that counts (game time). */
        long castFrom;

        Knot(ServerPlayer player, ServerLevel sl, LivingEntity one, LivingEntity other) {
            this.player = player;
            this.sl = sl;
            this.one = one;
            this.other = other;
        }

        /** Who suffers for what this one does; null: it is neither of them. */
        @Nullable LivingEntity across(LivingEntity doer) {
            return doer == one ? other : doer == other ? one : null;
        }

        boolean holds() {
            return isThere(one, sl) && isThere(other, sl) && !Spells.isFriend(player, one) && !Spells.isFriend(player, other);
        }
    }

    /** The next death takes 'foe' along. */
    private static final class Omen {
        final ServerPlayer player;
        final ServerLevel sl;
        final LivingEntity foe;
        /** Friends of the bearer that are dying: a servant's strings are cut before its death is certain. */
        final Set<UUID> friends = new HashSet<>();

        Omen(ServerPlayer player, ServerLevel sl, LivingEntity foe) {
            this.player = player;
            this.sl = sl;
            this.foe = foe;
        }

        boolean holds() {
            return isThere(foe, sl) && !Spells.isFriend(player, foe);
        }

        /** Whether this death is the one it waits for. */
        boolean means(LivingEntity dead) {
            return dead != foe && dead != player && dead.level() == sl && player.level() == sl && !(dead instanceof ArmorStand)
                    && !friends.contains(dead.getUUID()) && dead.distanceTo(player) <= SpindleTuning.NEXT_DEATH_RANGE;
        }
    }

    private static final PlayerMap<Knot> KNOTS = PlayerMap.untilLogout();
    private static final PlayerMap<Omen> OMENS = PlayerMap.untilLogout();

    private Tangle() {}

    /** Once, from SpindleWiring: a cast is something one does too. */
    static void connect() {
        Casts.addAnyCasterListener((caster, sl, cast) -> casts(caster, sl));
    }

    static String description() {
        return "Look at an enemy and tangle its fate. Tied to another enemy, what one does the other suffers for " + SpindleTuning.TANGLE_TICKS / 20
                + " seconds: each blow hurts it as much, " + FateWeaving.number(SpindleTuning.TANGLE_MOST) + " at most, and each power " + FateWeaving.number(SpindleTuning.TANGLE_CAST_DAMAGE)
                + ". Tied to the next death within " + FateWeaving.number((float) SpindleTuning.NEXT_DEATH_RANGE) + " blocks of you, it dies too if what died was at least half as great, "
                + "and loses that much health if not. A boss loses " + WebOfFate.percent(SpindleTuning.NEXT_DEATH_BOSS) + "% at most. Costs "
                + FateWeaving.number(SpindleTuning.TANGLE_PRICE) + " health and Fate Debt.";
    }

    private static boolean isThere(LivingEntity one, ServerLevel sl) {
        return one.isAlive() && !one.isRemoved() && one.level() == sl;
    }

    // =========================
    // Choosing and paying
    // =========================

    static void open(ServerPlayer player, ServerLevel sl, Runnable done) {
        LivingEntity foe = Spells.aimEnemy(player, sl, SpindleTuning.TANGLE_RANGE);
        if (foe == null) {
            SpindleWeaves.refuse(player, "Look at the enemy whose fate you want to tangle.");
            return;
        }
        List<LivingEntity> others = others(player, sl, foe);
        String name = EternalEdictLoom.nameOf(foe);
        AbilityList list = AbilityList.create(LIST).title("Tangle " + name)
                .hint("Costs " + FateWeaving.number(SpindleTuning.TANGLE_PRICE) + " health. Closing costs nothing")
                .row(ICONS + "end_death", "The next death near you", SpindleTuning.NEXT_DEATH_TICKS / 20 + " seconds")
                .description("Whatever dies next within " + FateWeaving.number((float) SpindleTuning.NEXT_DEATH_RANGE) + " blocks of you takes " + name
                        + " along, if it was at least half as great. If not, " + name + " loses as much health as the dead one had when it was whole. Your friends do not count.");
        for (LivingEntity one : others)
            list.row(ICONS + "tie_theirs", SpindleWeaves.capital(EternalEdictLoom.nameOf(one)), Math.round(one.distanceTo(foe)) + " blocks from it, "
                    + Math.round(one.getHealth()) + " of " + Math.round(one.getMaxHealth()) + " health")
                    .description("For " + SpindleTuning.TANGLE_TICKS / 20 + " seconds, what one of them does the other suffers.");
        UUID id = foe.getUUID();
        List<UUID> ids = others.stream().map(LivingEntity::getUUID).toList();
        list.onPick((p, picks) -> {
            if (!picks.isEmpty() && picked(p, id, picks.getFirst() == 0 ? null : ids.get(picks.getFirst() - 1))) done.run();
        }).open(player);
    }

    /** Whom it can be tied to: the foes nearest to it. */
    static List<LivingEntity> others(ServerPlayer player, ServerLevel sl, LivingEntity foe) {
        List<LivingEntity> near = Spells.enemiesAround(player, sl, foe.position(), SpindleTuning.TANGLE_NEAR);
        near.removeIf(one -> one == foe || !SpindleFoes.isFoe(player, one) || !Spells.canBeChosen(player, one));
        near.sort(Comparator.comparingDouble(one -> one.distanceToSqr(foe)));
        return near.size() > SpindleTuning.TANGLE_LISTED ? new ArrayList<>(near.subList(0, SpindleTuning.TANGLE_LISTED)) : near;
    }

    /** otherId: whom to tie it to; null: to the next death. */
    private static boolean picked(ServerPlayer player, UUID id, @Nullable UUID otherId) {
        LivingEntity foe = SpindleWeaves.stillThere(player, id, SpindleTuning.TANGLE_REACH, true);
        if (foe == null) return false;
        LivingEntity other = otherId == null ? null : SpindleWeaves.stillThere(player, otherId, SpindleTuning.TANGLE_REACH + SpindleTuning.TANGLE_NEAR, true);
        if (otherId != null && other == null || !SpindleWeaves.pays(player, SpindleTuning.TANGLE_PRICE, SpindleTuning.TANGLE_DEBT)) return false;
        if (other != null) tie(player, foe, other);
        else tieToDeath(player, foe);
        return true;
    }

    // =========================
    // Tied to another
    // =========================

    static void tie(ServerPlayer player, LivingEntity one, LivingEntity other) {
        untie(player);
        int ticks = Math.round(SpindleTuning.TANGLE_TICKS * FateSpindle.power(player));
        if (ticks <= 0 || one == other || !(one.level() instanceof ServerLevel sl)) return;
        Knot knot = new Knot(player, sl, one, other);
        KNOTS.put(player, knot);
        FateSpindleFx.tangled(player, one, other, ticks);
        HudTimer.show(player, TIED, "Tangled: " + name(one) + ", " + name(other), ticks, FateSpindle.UNSEALED_RGB);
        SpindleFoes.fought(player);
        Later.repeat(sl, LOOK, ticks, tick -> KNOTS.get(player) == knot && knot.holds(), () -> {
            if (KNOTS.get(player) == knot) untie(player);
        });
    }

    private static void untie(ServerPlayer player) {
        Knot knot = KNOTS.remove(player);
        if (knot == null) return;
        HudTimer.hide(player, TIED);
        FateSpindleFx.tangleEnds(knot.one);
        FateSpindleFx.tangleEnds(knot.other);
    }

    /** Last: only what really lands counts, and as hard as it is by then (before the armour of whom it hits). */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onTangleBlow(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (KNOTS.isEmpty() || victim.level().isClientSide() || event.getAmount() <= 0 || PassedOn.now()
                || !(event.getSource().getEntity() instanceof LivingEntity doer)) return;
        for (Knot knot : List.copyOf(KNOTS.values())) {
            LivingEntity other = knot.across(doer);
            if (other != null && other != victim) suffers(knot, doer, other, event.getAmount() * SpindleTuning.TANGLE_SHARE);
        }
    }

    private static void casts(LivingEntity caster, ServerLevel sl) {
        if (KNOTS.isEmpty() || PassedOn.now()) return;
        for (Knot knot : List.copyOf(KNOTS.values())) {
            LivingEntity other = knot.across(caster);
            if (other == null || sl.getGameTime() < knot.castFrom) continue;
            knot.castFrom = sl.getGameTime() + SpindleTuning.TANGLE_CAST_EVERY;
            suffers(knot, caster, other, SpindleTuning.TANGLE_CAST_DAMAGE);
        }
    }

    private static void suffers(Knot knot, LivingEntity doer, LivingEntity other, float amount) {
        if (!knot.holds()) return;
        float harm = amount * FateSpindle.power(knot.player) * SpindleWeaves.gap(knot.player, other) * (SpindleFoes.isBoss(other) ? SpindleTuning.TANGLE_BOSS : 1);
        SpindleWeaves.echo(knot.player, other, Math.min(SpindleTuning.TANGLE_MOST, harm));
        FateSpindleFx.tangleTells(doer, other);
    }

    // =========================
    // Tied to the next death
    // =========================

    static void tieToDeath(ServerPlayer player, LivingEntity foe) {
        letGo(player);
        int ticks = Math.round(SpindleTuning.NEXT_DEATH_TICKS * FateSpindle.power(player));
        if (ticks <= 0 || !(foe.level() instanceof ServerLevel sl)) return;
        Omen omen = new Omen(player, sl, foe);
        OMENS.put(player, omen);
        FateSpindleFx.tangledToDeath(player, foe, ticks);
        HudTimer.show(player, DEATH, "The next death: " + name(foe), ticks, FateSpindle.UNSEALED_RGB);
        SpindleFoes.fought(player);
        Later.repeat(sl, LOOK, ticks, tick -> OMENS.get(player) == omen && omen.holds(), () -> {
            if (OMENS.get(player) == omen) letGo(player);
        });
    }

    private static void letGo(ServerPlayer player) {
        Omen omen = OMENS.remove(player);
        if (omen == null) return;
        HudTimer.hide(player, DEATH);
        FateSpindleFx.tangledToDeathEnds(omen.foe);
    }

    /** First: whose servant it is, while it still is one. */
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static void onTangleDying(LivingDeathEvent event) {
        LivingEntity dying = event.getEntity();
        if (OMENS.isEmpty() || dying.level().isClientSide()) return;
        for (Omen omen : OMENS.values()) if (isFriend(omen.player, dying)) omen.friends.add(dying.getUUID());
    }

    /** A friend, or a servant of the bearer or of a friend. */
    private static boolean isFriend(ServerPlayer player, LivingEntity one) {
        return Spells.isFriend(player, one) || Organisations.masterOf(one) instanceof Player master && Spells.isFriend(player, master);
    }

    /** Last: whoever was saved never gets here. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onTangleDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (OMENS.isEmpty() || dead.level().isClientSide()) return;
        for (Omen omen : List.copyOf(OMENS.values())) if (OMENS.get(omen.player) == omen && omen.means(dead) && omen.holds()) comes(omen, dead);
    }

    /** It is used up first. The foe pays a moment later, outside of this death. */
    private static void comes(Omen omen, LivingEntity dead) {
        OMENS.remove(omen.player);
        HudTimer.hide(omen.player, DEATH);
        FateSpindleFx.tangledDeathComes(dead, omen.foe);
        SpindlePowers.say(omen.player, SpindleWeaves.capital(EternalEdictLoom.nameOf(dead)) + " dies, and " + EternalEdictLoom.nameOf(omen.foe) + " pays for it too.");
        float greatest = dead.getMaxHealth();
        Later.run(omen.sl, SpindleTuning.NEXT_DEATH_DELAY, () -> {
            if (Spells.casterStillHere(omen.player, omen.sl) && FateSpindle.unsealed(omen.player) && omen.holds()) takesAlong(omen.player, omen.foe, greatest);
        });
    }

    /** greatest: the full health of the one that died. Who may be ended, and what saves whom: combat/Executions. */
    static void takesAlong(ServerPlayer player, LivingEntity foe, float greatest) {
        boolean boss = Executions.isBoss(foe), great = !boss && (foe instanceof Player || Executions.resisted(player, foe) < 1);
        float full = foe.getMaxHealth(), harm = greatest * FateSpindle.power(player), most = great ? full * SpindleTuning.NEXT_DEATH_GREAT : Float.MAX_VALUE;
        PassedOn.run(() -> {
            if (!boss && !great && greatest >= full * SpindleTuning.NEXT_DEATH_HALF) Executions.end(player, foe, 0);
            else DamageLimit.run(foe, most, () -> Executions.stroke(player, foe, harm, SpindleTuning.NEXT_DEATH_BOSS));
        });
    }

    // =========================
    // The end of it
    // =========================

    private static String name(LivingEntity one) {
        return one.getDisplayName().getString();
    }

    /** Whether two foes are tied to each other by this bearer now. */
    public static boolean isTied(ServerPlayer player) {
        return KNOTS.has(player);
    }

    /** Whom the next death near this bearer takes along; null: nobody. */
    public static @Nullable LivingEntity tiedToDeath(ServerPlayer player) {
        Omen omen = OMENS.get(player);
        return omen == null ? null : omen.foe;
    }

    /** Both knots of this bearer come undone. */
    public static void end(ServerPlayer player) {
        untie(player);
        letGo(player);
    }
}
