package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PassedOn;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Bleeding;
import net.lukario.circleofinevitability.status.DamageLink;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Web of Fate (part 3), on R, sealed and unsealed: up to WEB_MOST (6) enemies share their pain for WEB_TICKS (20 s). The one the
 * bearer looks at is caught first, then the foes nearest to them within WEB_RANGE (24) blocks. When one of them is hurt, each
 * of the others takes WEB_SHARE of it on top (40%, unsealed 55%), a boss half of that, a stronger Sequence less, and all of them
 * half of it while the spindle is only carried.
 *
 *   WebOfFate.members(player)       // whoever hangs in it now, [] without a web
 *   WebOfFate.isIn(player, foe)
 *   WebOfFate.end(player)
 *
 * It is a DamageLink group with a rule of its own. No more than the hurt one had left is shared: an execution kills one, not
 * all. What only echoes something else is not shared (combat/PassedOn: a weave coming true, a Tangle, another link or web), nor
 * is the bleeding of an old wound, so nothing runs round through it. Harm counts as the bearer's.
 *
 * One web for each bearer: a new one takes the old one's place. Whoever dies, goes, is won over or is tied into someone else's
 * group is out of it. It ends with its time, with fewer than two in it, and when the spindle stops working for the bearer.
 * Unsealed, Fate Weaving on one of them is woven into all of them.
 */
public final class WebOfFate {

    private static final String TIMER = "fate_spindle_web";
    /** How often it is looked at who still hangs in it (ticks). */
    static final int LOOK = 10;

    /** One web. It is its own rule, so DamageLink tells who is still in this one and not in another. */
    private static final class Web implements DamageLink.ShareRule {
        final ServerPlayer player;
        final ServerLevel sl;
        final float share;
        final long until;
        /** Whoever was in it when it was last looked at. */
        final List<LivingEntity> caught;

        Web(ServerPlayer player, ServerLevel sl, List<LivingEntity> caught, float share, int ticks) {
            this.player = player;
            this.sl = sl;
            this.caught = new ArrayList<>(caught);
            this.share = share;
            this.until = sl.getGameTime() + ticks;
        }

        boolean holds(LivingEntity one) {
            return one.isAlive() && !one.isRemoved() && one.level() == sl && DamageLink.shareRule(one) == this && !Spells.isFriend(player, one);
        }

        /** Asked before anything is passed on, so PassedOn still tells whether the first blow was one of its own. */
        @Override
        public float part(LivingEntity from, LivingEntity to, DamageSource source, float amount) {
            if (PassedOn.now() || Bleeding.isDripping() || !holds(to)) return 0;
            return Math.min(amount, from.getHealth()) * share * (SpindleFoes.isBoss(to) ? SpindleTuning.WEB_BOSS : 1) * SpindleWeaves.gap(player, to)
                    * Math.min(1, FateSpindle.power(player));                       // it hangs slack while the spindle sleeps
        }

        @Override
        public void shared(LivingEntity from, List<LivingEntity> to) {
            FateSpindleFx.webShares(from, to);
        }
    }

    private static final PlayerMap<Web> WEBS = PlayerMap.untilLogout();

    private WebOfFate() {}

    static String description() {
        return "Tie up to " + SpindleTuning.WEB_MOST + " enemies within " + FateWeaving.number((float) SpindleTuning.WEB_RANGE) + " blocks together for "
                + SpindleTuning.WEB_TICKS / 20 + " seconds, the one you look at first. When one is hurt, each of the others takes " + percent(SpindleTuning.WEB_SHARE)
                + "% of it too, unsealed " + percent(SpindleTuning.WEB_SHARE_UNSEALED) + "%, bosses half of that. Costs " + FateWeaving.number(SpindleTuning.BACKLASH_WEB)
                + " health and Fate Debt.";
    }

    static int percent(float share) {
        return Math.round(share * 100);
    }

    // =========================
    // Laying it
    // =========================

    static boolean cast(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> foes = choose(player, sl);
        if (foes.isEmpty()) return SpindleWeaves.refuse(player, "There is no enemy within " + FateWeaving.number((float) SpindleTuning.WEB_RANGE) + " blocks to catch.");
        if (foes.size() == 1) return SpindleWeaves.refuse(player, "One alone makes no web: there has to be a second enemy near.");
        if (!SpindleWeaves.pays(player, SpindleTuning.BACKLASH_WEB, SpindleTuning.DEBT_WEB)) return false;
        lay(player, sl, foes);
        return true;
    }

    /** The one looked at first, then the nearest foes. */
    static List<LivingEntity> choose(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> foes = new ArrayList<>(SpindleFoes.near(player, SpindleTuning.WEB_RANGE));
        foes.removeIf(one -> !Spells.canBeChosen(player, one));
        LivingEntity aimed = Spells.aimEnemy(player, sl, SpindleTuning.WEB_RANGE);
        if (aimed != null) {
            foes.remove(aimed);
            foes.addFirst(aimed);
        }
        return foes.size() > SpindleTuning.WEB_MOST ? new ArrayList<>(foes.subList(0, SpindleTuning.WEB_MOST)) : foes;
    }

    /** These hang together from now on. An older web of this bearer is gone. */
    static void lay(ServerPlayer player, ServerLevel sl, List<LivingEntity> foes) {
        end(player);
        int ticks = Math.round(SpindleTuning.WEB_TICKS * FateSpindle.power(player));
        if (ticks <= 0 || foes.size() < 2) return;
        Web web = new Web(player, sl, foes, FateSpindle.unsealed(player) ? SpindleTuning.WEB_SHARE_UNSEALED : SpindleTuning.WEB_SHARE, ticks);
        WEBS.put(player, web);
        DamageLink.share(foes, player, ticks, web);
        FateSpindleFx.web(player, foes, ticks);
        show(web);
        SpindleFoes.fought(player);
        Later.repeat(sl, LOOK, ticks, tick -> WEBS.get(player) == web && stands(web), () -> {
            if (WEBS.get(player) == web) end(player);
        });
    }

    /** Lets go of whoever is out of it. False: it is no web any more. */
    private static boolean stands(Web web) {
        List<LivingEntity> gone = web.caught.stream().filter(one -> !web.holds(one)).toList();
        if (gone.isEmpty()) return true;
        web.caught.removeAll(gone);
        gone.forEach(one -> leaves(web, one));
        if (web.caught.size() < 2) return false;
        show(web);
        return true;
    }

    private static void leaves(Web web, LivingEntity one) {
        if (DamageLink.shareRule(one) == web) DamageLink.unshare(one);
        FateSpindleFx.webEnds(one);
    }

    private static void show(Web web) {
        HudTimer.show(web.player, TIMER, web.caught.size() + " in the web", (int) (web.until - web.sl.getGameTime()), FateSpindle.UNSEALED_RGB);
    }

    // =========================
    // Asking, and ending it
    // =========================

    /** Whoever hangs in this bearer's web now. */
    public static List<LivingEntity> members(ServerPlayer player) {
        Web web = WEBS.get(player);
        return web == null ? List.of() : web.caught.stream().filter(web::holds).toList();
    }

    public static boolean isIn(ServerPlayer player, @Nullable LivingEntity foe) {
        return foe != null && members(player).contains(foe);
    }

    /** It comes apart. Nothing happens without one. */
    public static void end(ServerPlayer player) {
        Web web = WEBS.remove(player);
        if (web == null) return;
        web.caught.forEach(one -> leaves(web, one));
        HudTimer.hide(player, TIMER);
    }
}
