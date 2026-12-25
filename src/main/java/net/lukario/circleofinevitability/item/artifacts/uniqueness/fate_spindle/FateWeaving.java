package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictLoom;
import net.lukario.circleofinevitability.combat.DamageLimit;
import net.lukario.circleofinevitability.combat.FateWeave;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Fate Weaving (part 3), on R, sealed and unsealed: the bearer looks at an enemy up to FATE_RANGE (64) blocks away and picks its
 * fate. It is woven in and comes true by itself, at a moment nobody knows, FATE_SOONEST to FATE_LATEST (2 to 9.5 s) later:
 *
 *   The sky falls on it    a second's warning, then FATE_SKY (120), wherever it is by then, and FATE_SKY_BESIDE (60) beside it
 *   It catches fire        FATE_FIRE (14) a second for FATE_FIRE_SECONDS (8); water puts the flames out, not the harm
 *   Lightning finds it     FATE_LIGHTNING (90), FATE_LIGHTNING_BESIDE (45) beside it, and it is held for a second
 *   unsealed also three of the pathway's own (combat/FateWeave): the ground takes it, its power fails, its heart stops
 *
 * Each is a FateWeave of the spindle's (SpindleWeaves): "when its time has come, ...". That When and the three fates above are not
 * on the pathway's Loom. Different fates can wait in one foe together; the same one again takes the older one's place.
 * A boss loses FATE_BOSS_SHARE (8%) of its health at most to each, however strong the bearer is and however many threads they hold.
 *
 * Its price is health and Fate Debt (Backlash.costFor, FateDebt), more for a boss and from far off. The list shows it before
 * anything is picked, and it is paid when something is woven, never otherwise. Unsealed, a fate for someone in the bearer's Web of
 * Fate is woven into everyone in it, for FATE_PRICE_WEB (1.5) times the price. Each of them has a moment of its own.
 */
public final class FateWeaving {

    static final String LIST = "fate_spindle_weaving";
    private static final String ICONS = "blade_of_fate/";

    /** "When its time has come": never on the Loom, so it is asked by its check alone. */
    static final FateWeave.When SOON = new FateWeave.When("fate_spindle_soon", "its time has come", null, "Within 10 seconds. Nobody knows when.",
            ICONS + "when_time", 1, (weave, who, sl) -> weave.ticksLeft() <= SpindleTuning.FATE_TICKS - moment(weave.id()));

    static final FateWeave.Then SKY = fate("sky", "the sky falls on {it}", "then_sky", "A second after the warning " + number(SpindleTuning.FATE_SKY)
            + " damage to it, wherever it is by then, and " + number(SpindleTuning.FATE_SKY_BESIDE) + besideIt(), FateWeaving::skyFalls);
    static final FateWeave.Then FIRE = fate("fire", "{it} catches fire", "when_sun", number(SpindleTuning.FATE_FIRE) + " damage each second for "
            + SpindleTuning.FATE_FIRE_SECONDS + " seconds. Water does not end it.", FateWeaving::catchesFire);
    static final FateWeave.Then LIGHTNING = fate("lightning", "lightning finds {it}", "fate_storm", number(SpindleTuning.FATE_LIGHTNING) + " damage, and "
            + number(SpindleTuning.FATE_LIGHTNING_BESIDE) + besideIt() + " It cannot move for a second.", FateWeaving::lightning);
    /** What the open eye adds, of the pathway's own. */
    private static final List<String> UNSEALED = List.of("ground", "backfire", "heart");

    private FateWeaving() {}

    private static FateWeave.Then fate(String id, String words, String icon, String tip, FateWeave.Action action) {
        return new FateWeave.Then("fate_spindle_" + id, words, null, tip, ICONS + icon, 0, false, 9, action);
    }

    private static String besideIt() {
        return " to its friends within " + number((float) SpindleTuning.FATE_BESIDE) + " blocks.";
    }

    static String description() {
        return "Look at an enemy up to " + number((float) SpindleTuning.FATE_RANGE) + " blocks away and weave its fate: the sky falls on it, it catches fire or lightning "
                + "finds it, and unsealed the ground takes it, its power fails or its heart stops. It comes true by itself within " + SpindleTuning.FATE_TICKS / 20
                + " seconds, and nobody knows when. A boss loses " + WebOfFate.percent(SpindleTuning.FATE_BOSS_SHARE) + "% of its health at most to each. Costs " + number(SpindleTuning.BACKLASH_WEAVE) + " health and Fate Debt, more for bosses and far targets. Unsealed, a fate for "
                + "one in your Web of Fate is woven into all of them.";
    }

    /** What can be woven now, in the order of the list. */
    static List<FateWeave.Then> fates(boolean unsealed) {
        List<FateWeave.Then> all = new ArrayList<>(List.of(SKY, FIRE, LIGHTNING));
        if (unsealed) for (String id : UNSEALED) all.add(FateWeave.then(id));
        return all;
    }

    // =========================
    // Choosing and paying
    // =========================

    static void open(ServerPlayer player, ServerLevel sl, Runnable done) {
        LivingEntity foe = Spells.aimEnemy(player, sl, SpindleTuning.FATE_RANGE);
        if (foe == null) {
            SpindleWeaves.refuse(player, "Look at the enemy whose fate you want to weave.");
            return;
        }
        if (!FateWeave.canLay(player, foe)) {
            SpindleWeaves.refuse(player, "Nothing holds in the fate of " + EternalEdictLoom.nameOf(foe) + ".");
            return;
        }
        List<LivingEntity> web = web(player, foe);
        float price = price(player, foe, !web.isEmpty());
        List<FateWeave.Then> fates = fates(FateSpindle.unsealed(player));
        AbilityList list = AbilityList.create(LIST).title("The fate of " + EternalEdictLoom.nameOf(foe))
                .hint(web.isEmpty() ? "It comes within " + SpindleTuning.FATE_TICKS / 20 + " seconds. Closing costs nothing"
                        : "Woven into all " + web.size() + " in your web. Closing costs nothing");
        for (FateWeave.Then then : fates) list.row(then.icon(), title(then), "costs " + number(price) + " health").description(then.tip());
        UUID id = foe.getUUID();
        list.onPick((p, picks) -> {
            if (picks.isEmpty()) return;
            FateWeave.Then then = fates.get(picks.getFirst());
            LivingEntity one = SpindleWeaves.stillThere(p, id, SpindleTuning.FATE_REACH, UNSEALED.contains(then.id()));
            if (one != null && weave(p, one, then, price)) done.run();
        }).open(player);
    }

    /** Whom a fate for this foe is woven into besides: everyone in the web it hangs in, itself too. Empty: it is alone. */
    private static List<LivingEntity> web(ServerPlayer player, LivingEntity foe) {
        return FateSpindle.unsealed(player) && WebOfFate.isIn(player, foe) ? WebOfFate.members(player) : List.of();
    }

    /** What it costs now, in health, to the half. */
    static float price(ServerPlayer player, LivingEntity foe, boolean web) {
        float price = Backlash.costFor(player, foe, SpindleTuning.BACKLASH_WEAVE);
        return Math.round((web ? price * SpindleTuning.FATE_PRICE_WEB : price) * 2) / 2f;
    }

    /**
     * Weaves it into this foe, or into all of the web it hangs in, and pays: what it costs now, but never more than 'shown'.
     * False, and the bearer is told why, when it cannot be woven or paid.
     */
    static boolean weave(ServerPlayer player, LivingEntity foe, FateWeave.Then then, float shown) {
        List<LivingEntity> web = web(player, foe), foes = new ArrayList<>(web.isEmpty() ? List.of(foe) : web);
        foes.removeIf(one -> !FateWeave.canLay(player, one) || Spells.isFriend(player, one));
        if (foes.isEmpty()) return SpindleWeaves.refuse(player, "Nothing holds in the fate of " + EternalEdictLoom.nameOf(foe) + ".");
        boolean all = !web.isEmpty();
        if (!SpindleWeaves.pays(player, Math.min(shown, price(player, foe, all)), SpindleTuning.DEBT_WEAVE * (all ? SpindleTuning.FATE_PRICE_WEB : 1))) return false;
        FateSpindleFx.weavingBegins(player, foe);
        for (LivingEntity one : foes) {
            if (SpindleWeaves.weave(player, one, SOON, then, SpindleTuning.FATE_STRENGTH, SpindleTuning.FATE_TICKS, false) != null)
                Spells.tell(one, Component.literal("Something has been woven into your fate."));
        }
        SpindleFoes.fought(player);
        SpindlePowers.say(player, title(then) + ": woven into " + (all ? "all " + foes.size() + " in the web" : EternalEdictLoom.nameOf(foe))
                + ". It comes within " + SpindleTuning.FATE_TICKS / 20 + " seconds.");
        return true;
    }

    /** "Its heart stops". */
    static String title(FateWeave.Then then) {
        return SpindleWeaves.capital(then.words().replace("{it}", "it").replace("{its}", "its"));
    }

    /** 6 and 7.5, never 6.0. */
    static String number(float amount) {
        return amount == Math.round(amount) ? String.valueOf(Math.round(amount)) : String.valueOf(amount);
    }

    /** So many ticks after it was woven it comes: anything from FATE_SOONEST to FATE_LATEST, but always the same for one weave. */
    static int moment(UUID weave) {
        return SpindleTuning.FATE_SOONEST + Math.floorMod(weave.hashCode(), Math.max(1, SpindleTuning.FATE_LATEST - SpindleTuning.FATE_SOONEST + 1));
    }

    // =========================
    // The fates
    // =========================

    private static boolean skyFalls(FateWeave.Happening h) {
        Vec3 ground = Spells.groundAt(h.weaver, h.sl, h.target.position());
        Level home = h.weaver.level();
        if (h.weaver instanceof ServerPlayer player) FateSpindleFx.skyFalls(player, ground, SpindleTuning.FATE_SKY_TICKS);
        Later.run(h.sl, SpindleTuning.FATE_SKY_TICKS, () -> {
            if (!holds(h, home)) return;
            boolean there = isThere(h);
            beside(h, there ? h.target.position() : ground, SpindleTuning.FATE_SKY_BESIDE);
            if (there) h.damage(SpindleTuning.FATE_SKY);
        });
        return true;
    }

    private static boolean catchesFire(FateWeave.Happening h) {
        Level home = h.weaver.level();
        if (h.weaver instanceof ServerPlayer player) FateSpindleFx.catchesFire(player, h.target);
        Later.repeat(h.sl, 20, SpindleTuning.FATE_FIRE_SECONDS * 20, tick -> {
            if (!holds(h, home) || !isThere(h)) return false;
            h.target.igniteForSeconds(2);                       // each second anew: water puts out only the flames
            int safe = h.target.invulnerableTime;
            DamageLimit.run(h.target, h.most(h.target) / SpindleTuning.FATE_FIRE_SECONDS, () -> h.damage(SpindleTuning.FATE_FIRE));
            h.target.invulnerableTime = safe;                   // it burns on under the bearer's own blows
            return true;
        });
        return true;
    }

    private static boolean lightning(FateWeave.Happening h) {
        SpellFx.bolt(h.sl, h.target.position());
        if (h.weaver instanceof ServerPlayer player) FateSpindleFx.lightning(player, h.target);
        beside(h, h.target.position(), SpindleTuning.FATE_LIGHTNING_BESIDE);
        Root.apply(h.target, h.hold(SpindleTuning.FATE_LIGHTNING_HOLD), RootRestriction.MOVEMENT);
        h.damage(SpindleTuning.FATE_LIGHTNING);
        return true;
    }

    /** What has begun goes on only while the bearer lives, in the world they wove it in, with the spindle on them. */
    private static boolean holds(FateWeave.Happening h, Level home) {
        return h.weaver instanceof ServerPlayer player && player.isAlive() && !player.isRemoved() && player.level() == home && FateSpindle.power(player) > 0;
    }

    private static boolean isThere(FateWeave.Happening h) {
        return h.target.isAlive() && !h.target.isRemoved() && h.target.level() == h.sl;
    }

    /** Whom a wide fate catches besides its target. */
    private static void beside(FateWeave.Happening h, Vec3 at, float amount) {
        for (LivingEntity one : Spells.enemiesAround(h.weaver, h.sl, at, SpindleTuning.FATE_BESIDE)) if (one != h.target) h.damage(one, amount);
    }
}
