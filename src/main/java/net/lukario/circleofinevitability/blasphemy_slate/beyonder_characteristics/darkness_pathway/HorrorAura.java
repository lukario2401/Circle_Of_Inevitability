package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Elsewhere;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Unspoken;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Phase;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;

/**
 * Horror Aura: it is simply there. Whoever looks at you, and whoever you strike, is in Horror. A switch, saved with the player: a new Horror Bishop cannot
 * hold it back before half of the potion is digested, and from Sequence 2 on you choose who feels it (one more choice: one more line in Feels).
 */
final class HorrorAura {

    static final int EVERY = 10, SECOND = 20, TREMBLES = 40, NEW = 50, LASTS = 100, UNLUCKY = 40, MOST = 5, FORGETS = 600, NEVER = -FORGETS, SHOWS = 80;
    static final float WEAK = 20, DIGESTED = 50;
    static final int STRAIN = 2, BELOW = 5;
    private static final double LOOKED_AT = Math.cos(Math.toRadians(25));
    private static final String ID = "horror_aura";

    /** Who feels it. The first and the last are there from the beginning, the others from Sequence 2 on. */
    enum Feels {
        EVERYBODY("Everybody", "Whoever looks at you. Villagers and animals run away as well.", (you, one) -> true),
        ENEMIES("Whoever is against you", "Only those who hunt you, or whom you have struck or who have struck you within the last minute.",
                (you, one) -> one instanceof Mob mob && mob.getTarget() == you || Provoked.within(one, you, 1200) || Provoked.within(you, one, 1200)),
        NOT_THE_PEACEFUL("Everybody but villagers and animals", "Whoever only lives here is left in peace.", (you, one) -> !DarknessPathway.onlyLivesHere(you, one)),
        PLAYERS("Only players", "No creature minds you.", (you, one) -> one instanceof Player),
        CREATURES("Only creatures", "No player notices anything.", (you, one) -> !(one instanceof Player)),
        NOBODY("Nobody", "You hold it back.", (you, one) -> false);

        final String title, says;
        private final BiPredicate<LivingEntity, LivingEntity> rule;

        Feels(String title, String says, BiPredicate<LivingEntity, LivingEntity> rule) {
            this.title = title;
            this.says = says;
            this.rule = rule;
        }
    }

    /** Somebody who trembles before you. */
    private static final class Touch {
        final LivingEntity one;
        LivingEntity you;
        long since, last = NEVER, strained = NEVER, unlucky = NEVER;
        /** At Sequence 0: the first thing they wanted to do has already come to nothing. */
        boolean broken;

        Touch(LivingEntity one) { this.one = one; }
    }

    private static final Map<UUID, Touch> TOUCHED = new HashMap<>();
    private static final Map<UUID, Long> SHOWN = new HashMap<>();

    private HorrorAura() {}

    // ---------- the switch ----------

    static Feels feels(Player you) {
        if (!mayHold(you)) return Feels.EVERYBODY;
        try {
            return Feels.valueOf(Kept.chosen(you, ID, Feels.EVERYBODY.name()));
        } catch (IllegalArgumentException old) {
            return Feels.EVERYBODY;
        }
    }

    /** A new Horror Bishop has not learnt yet to hold it back. */
    static boolean mayHold(Player you) { return DarknessPathway.sequenceOf(you) <= 2 || SoulCore.getDigestion(you) >= DIGESTED; }

    static void sets(ServerPlayer you, Feels who) {
        Feels before = feels(you);
        if (before != Feels.NOBODY) Kept.choose(you, ID + "_last", before.name());
        Kept.choose(you, ID, who.name());
        SHOWN.remove(you.getUUID());
        if (!(you.level() instanceof ServerLevel sl)) return;
        if (who == Feels.NOBODY) Eyes.all(sl).clear(you, tag(you));
        else if (before == Feels.NOBODY) {
            HorrorFx.auraOpens(Eyes.all(sl), you, reach(you), SHOWS + 20, tag(you));
            SHOWN.put(you.getUUID(), sl.getGameTime());
        }
        you.sendOverlayMessage(Component.literal(who == Feels.NOBODY ? "You hold your horror back." : "Who feels your horror: " + who.title.toLowerCase(java.util.Locale.ROOT) + "."));
    }

    static void choose(ServerPlayer player) {
        if (!mayHold(player)) {
            DarknessPathway.refuse(player, UNABLE);
            return;
        }
        Feels now = feels(player);
        List<Feels> rows = new ArrayList<>(List.of(Feels.values()));
        if (DarknessPathway.sequenceOf(player) > 2) rows.removeIf(one -> one != Feels.EVERYBODY && one != Feels.NOBODY);
        AbilityList list = AbilityList.create("darkness_aura").title("Who feels it?");
        for (Feels one : rows) list.row(DarknessPathway.icon(ID), one.title, "").description(one.says).marked(one == now);
        list.onPick((you, picks) -> { if (!picks.isEmpty() && mayHold(you)) sets(you, rows.get(picks.getFirst())); }).open(player);
    }

    private static final String UNABLE = "You cannot hold it back yet. You will learn it once half of your potion is digested.";

    /** The key alone lets it out and holds it back. */
    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (!mayHold(player)) return DarknessPathway.refuse(player, UNABLE);
        if (feels(player) != Feels.NOBODY) sets(player, Feels.NOBODY);
        else {
            Feels last = Feels.EVERYBODY;
            for (Feels one : Feels.values()) if (one.name().equals(Kept.chosen(player, ID + "_last", ""))) last = one;
            sets(player, DarknessPathway.sequenceOf(player) > 2 ? Feels.EVERYBODY : last);
        }
        return AbilityWheel.Result.FREE;
    }

    static double reach(LivingEntity you) { return DarknessGrowth.AURA.at(DarknessPathway.sequenceOf(you)); }

    private static String tag(LivingEntity you) { return DarknessPathway.tag("aura", you); }

    // ---------- who looks at you ----------

    /** They look at you, within so many blocks and with nothing between: a creature with its head, a player with the crosshair. */
    static boolean looksAt(LivingEntity one, LivingEntity you, double reach) {
        if (one.level() != you.level() || one.distanceTo(you) > reach + 1) return false;
        Vec3 there = you.getBoundingBox().getCenter().subtract(one.getEyePosition());
        return Vec3.directionFromRotation(one.getXRot(), one.getYHeadRot()).dot(there.normalize()) >= LOOKED_AT && one.hasLineOfSight(you);
    }

    /** Whoever cannot be seen frightens nobody. */
    static boolean canBeSeen(LivingEntity you) { return !you.isSpectator() && !you.isInvisible() && !Concealment.isHidden(you) && !Phase.isPhased(you) && !Elsewhere.isAway(you); }

    static void tick(ServerPlayer you, ServerLevel sl) {
        if (you.tickCount % EVERY != 0 || !DarknessPathway.isDarkness(you, 3)) return;
        Feels feels = feels(you);
        if (feels == Feels.NOBODY || !you.isAlive() || !canBeSeen(you)) {
            if (SHOWN.remove(you.getUUID()) != null) Eyes.all(sl).clear(you, tag(you));
            return;
        }
        long now = sl.getGameTime();
        double reach = reach(you);
        if (now - SHOWN.getOrDefault(you.getUUID(), now - SHOWS) >= SHOWS) {
            SHOWN.put(you.getUUID(), now);
            HorrorFx.aura(Eyes.all(sl), you, reach, SHOWS + 20, tag(you));
        }
        for (LivingEntity one : Spells.enemiesAround(you, sl, you.position(), reach)) if (feels.rule.test(you, one) && looksAt(one, you, reach)) trembles(you, sl, one, true);
        for (Touch touch : List.copyOf(TOUCHED.values())) dies(you, sl, touch, now);
    }

    /** You have struck them. */
    static void struck(LivingEntity you, LivingEntity one) {
        if (!(you instanceof ServerPlayer player) || DarknessPathway.quiet || DarknessPathway.unseen || !DarknessPathway.isDarkness(you, 3) || !(you.level() instanceof ServerLevel sl)) return;
        if (one.isAlive() && Spells.isEnemy(you, one) && feels(player).rule.test(you, one)) trembles(you, sl, one, false);
    }

    private static void trembles(LivingEntity you, ServerLevel sl, LivingEntity one, boolean looks) {
        if (one instanceof Player player && (player.isCreative() || player.isSpectator()) || Sleepers.isAsleep(one)) return;
        long now = sl.getGameTime();
        int sequence = DarknessPathway.sequenceOf(you);
        Touch touch = TOUCHED.computeIfAbsent(one.getUUID(), id -> new Touch(one));
        boolean fresh = touch.you != you || now - touch.last > NEW || !Moods.isInHorror(one);
        if (touch.you != you || now - touch.last > FORGETS) touch.broken = false;
        if (sequence == 0 && looks && !touch.broken) breaksOff(you, sl, one, touch);
        if (!fresh && now - touch.last < EVERY) return;
        // who is calm sinks without a fight: at Sequence 3 the one must not take away the other
        boolean calm = Moods.isCalm(one);
        if (calm && sequence > 2) return;
        if (fresh) {
            touch.you = you;
            touch.since = now;
            if (looks) HorrorFx.auraTouches(Eyes.all(sl), you, one);
        }
        touch.last = now;
        boolean trembles = sequence <= 2 && (looks || calm) ? Moods.both(you, one, TREMBLES) : Moods.horror(you, one, TREMBLES);
        if (!trembles) return;
        if (sequence <= 1 && now - touch.unlucky >= UNLUCKY) {
            touch.unlucky = now;
            Curse.gives(you, one, 1, MOST);
        }
        if (now - touch.strained >= SECOND && SequenceGap.sequenceOf(one) < SequenceGap.NO_PATHWAY && SequenceGap.of(you, one) >= BELOW) {
            touch.strained = now;
            Madness.add(you, one, STRAIN);
        }
    }

    /** Horror that began with you and has not left them for 5 seconds, whatever keeps it up: the weak do not live through it. */
    private static void dies(LivingEntity you, ServerLevel sl, Touch touch, long now) {
        LivingEntity one = touch.one;
        if (touch.you != you || !one.isAlive() || one.level() != sl) return;
        if (!Moods.isInHorror(one)) touch.since = now;
        if (now - touch.since < LASTS || DarknessPathway.great(one) || one.getHealth() >= WEAK || DarknessPathway.onlyLivesHere(you, one)) return;
        HorrorFx.diesOfFright(Eyes.all(sl), one);
        Spells.execute(you, one);
    }

    // ---------- the first thing they do ----------

    /** At Sequence 0: whatever they have begun ends, and if they have begun nothing yet, the next thing comes to nothing. */
    private static void breaksOff(LivingEntity you, ServerLevel sl, LivingEntity one, Touch touch) {
        if (Intentions.begunBy(one, sl) != null || one.isUsingItem()) {
            Intentions.breakOff(one, sl, 10);
            broke(one, sl, touch);
            return;
        }
        if (Unspoken.left(one) == 0) Unspoken.next(one, 1, SECOND * 2, 1, (who, ability) -> broke(who, sl, touch));
    }

    private static void broke(LivingEntity one, ServerLevel sl, Touch touch) {
        touch.broken = true;
        PoemsFx.breaksOff(Eyes.all(sl), one);
    }

    /** True: this blow is the first thing they do since they have seen Darkness, and it never lands. */
    static boolean holdsBack(LivingEntity attacker) {
        Touch touch = TOUCHED.isEmpty() ? null : TOUCHED.get(attacker.getUUID());
        if (touch == null || touch.broken || touch.you == null || !(attacker.level() instanceof ServerLevel sl) || sl.getGameTime() - touch.last > NEW || !DarknessPathway.isDarkness(touch.you, 0)) return false;
        if (!(touch.you instanceof ServerPlayer you) || !feels(you).rule.test(you, attacker)) return false;
        Unspoken.end(attacker);
        broke(attacker, sl, touch);
        return true;
    }

    static void sweep(long now) { TOUCHED.values().removeIf(touch -> now - touch.last > FORGETS); }

    static void forget(LivingEntity who) {
        SHOWN.remove(who.getUUID());
        TOUCHED.remove(who.getUUID());
        TOUCHED.values().removeIf(touch -> touch.you == who);
    }

    static void stops() {
        SHOWN.clear();
        TOUCHED.clear();
    }
}
