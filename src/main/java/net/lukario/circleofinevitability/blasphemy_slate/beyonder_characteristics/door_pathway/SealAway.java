package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.SealsFx.Away;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.MobTricks;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.KeySeal;
import net.lukario.circleofinevitability.status.SpellSeal;
import net.lukario.circleofinevitability.status.Ties;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Seal Away: an ability, a possibility, a connection, a law of the world (Laws), or your own convergence. */
final class SealAway {

    static final double REACH = 48;
    static final int ABILITY = 1200, GREAT_ABILITY = 400, WAITS = 12000, RESTS = 6000, TIES = 2400, GREAT_TIES = 1200, DAY = 24000;
    /** The other way round: twice as many come. */
    private static final String TURNED = "TURNED";
    /** Saved with the player: until when, by the clock of the overworld. */
    private static final String POSSIBLE = "door_possibility", RESTED = "door_possibility_rests", GATHERS = "door_convergence", MORE = "door_convergence_more";

    /** A key that a creature has lost. */
    private record NoKey(int key, long until) {}
    private static final Map<UUID, NoKey> KEYS = new HashMap<>();

    private SealAway() {}

    static void init() {
        MobCasting.addBlocker((mob, ability) -> !KEYS.isEmpty() && KEYS.get(mob.getUUID()) instanceof NoKey none && none.key == ability.key() && none.until > mob.level().getGameTime());
        BeyonderMobs.addConvergence(player -> {
            if (!DoorPathway.isDoor(player, 1) || Kept.of(player).getLongOr(GATHERS, 0) <= now(player)) return 1;
            return Kept.of(player).getBooleanOr(MORE, false) ? 2 : 0;
        });
    }

    private static long now(LivingEntity who) { return who.level().getServer().overworld().getGameTime(); }

    static String says(Away what) {
        return switch (what) {
            case ABILITY -> "Needs control. The last ability the enemy used is gone for 60 seconds, for players and bosses 20. An ordinary creature loses its one trick.";
            case POSSIBILITY -> "The next deadly blow to you or a friend within 10 minutes never happens. After it saved somebody it rests for 5 minutes.";
            case CONNECTION -> "On a friend: for 2 minutes nothing of theirs can be stolen, grafted, swapped, shared or possessed. On an enemy: it is cut off from its master, its servants and its pack.";
            case CONVERGENCE -> "Beyonder creatures of your Pathway stop gathering near you for one day.";
            default -> Laws.says(what);
        };
    }

    // ---------- choosing ----------

    static void choose(ServerPlayer player) {
        List<String> now = Kept.chosenAll(player, "seal_away"), rows = new ArrayList<>();
        boolean two = DoorPathway.isDoor(player, 0);
        AbilityList list = AbilityList.create("door_seal_away").title("What do you take out of the world?").maxPicks(two ? 2 : 1).confirmLabel("Seal").hint(two ? "Two laws can go at once." : "");
        for (Away one : Away.values()) {
            rows.add(one.name());
            list.row(DoorPathway.icon(one.icon), one.law() ? "Law: " + one.title : one.title, one.law() ? "48 blocks, 30 seconds" : "").description(says(one)).marked(now.contains(one.name()));
            if (one != Away.CONVERGENCE) continue;
            rows.add(TURNED);
            list.row(DoorPathway.icon(one.icon), "Your own convergence, turned round", "").description("Twice as many Beyonder creatures of your Pathway come to you, for one day.").marked(now.contains(TURNED));
        }
        list.onPick((you, picks) -> {
            if (picks.isEmpty()) return;
            List<String> chosen = picks.stream().map(rows::get).toList();
            Kept.chooseAll(you, "seal_away", chosen.size() > 1 && !chosen.stream().allMatch(SealAway::law) ? List.of(chosen.getFirst()) : chosen);
        }).open(player);
    }

    private static boolean law(String name) { return !name.equals(TURNED) && Away.valueOf(name).law(); }

    // ---------- casting ----------

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel level) {
        List<String> chosen = Kept.chosenAll(player, "seal_away");
        if (chosen.isEmpty()) {
            choose(player);
            return AbilityWheel.Result.FREE;
        }
        if (law(chosen.getFirst())) {
            for (String one : chosen.subList(0, Math.min(chosen.size(), Laws.atOnce().intAt(DoorPathway.sequenceOf(player))))) Laws.seals(player, level, Away.valueOf(one), player.position());
            return AbilityWheel.Result.DONE;
        }
        return switch (chosen.getFirst()) {
            case "ABILITY" -> ability(player);
            case "POSSIBILITY" -> possibility(player, level);
            case "CONNECTION" -> connection(player);
            default -> convergence(player, level, chosen.getFirst().equals(TURNED));
        };
    }

    private static AbilityWheel.Result ability(ServerPlayer player) {
        Eye eye = Eye.of(player);
        LivingEntity target = eye.enemy(player, REACH);
        if (target == null) return DoorPathway.refuse(player, "Look at an enemy.");
        if (!DoorLocks.control(player, target)) return DoorPathway.refuse(player, "You have no control over it yet. Open three of its locks: " + DoorLocks.count(player, target) + " of 3.");
        Casts.Cast last = Casts.last(target);
        boolean beyonder = target instanceof Player || Beyonders.isBeyonder(target);
        if (beyonder ? last == null || !SpellSeal.canSeal(last) : MobTricks.of(target) == null)
            return DoorPathway.refuse(player, beyonder ? "It has used nothing yet that you could seal." : "There is no trick in it to seal.");
        int ticks = DoorPathway.holdFor(player, target, "seal_away", DoorPathway.grownTime(player, 1, DoorLocks.great(target) ? GREAT_ABILITY : ABILITY));
        if (ticks == 0) return AbilityWheel.Result.REFUSED;
        SealsFx.sealAway(Eyes.all(eye.level()), target, player, Away.ABILITY);
        boolean whole = DoorPathway.isDoor(player, 0);
        Later.run(eye.level(), SealsFx.LOCKED, () -> { if (target.isAlive()) takes(target, last, whole, ticks); });
        return AbilityWheel.Result.DONE;
    }

    /** Its last ability is gone, or the whole key it was on. Without a cast: its one trick. */
    static void takes(LivingEntity target, Casts.Cast last, boolean wholeKey, int ticks) {
        if (last == null) MobTricks.take(target, ticks);
        else if (!wholeKey || last.key() <= 0) SpellSeal.seal(target, last, ticks);
        else if (target instanceof Player player) KeySeal.seal(player, last.key(), ticks);
        else KEYS.put(target.getUUID(), new NoKey(last.key(), target.level().getGameTime() + ticks));
        if (target instanceof ServerPlayer player) player.sendOverlayMessage(Component.literal(last == null ? "" : last.name() + " is gone."));
    }

    private static AbilityWheel.Result possibility(ServerPlayer player, ServerLevel sl) {
        long rests = Kept.of(player).getLongOr(RESTED, 0) - now(player);
        if (rests > 0) return DoorPathway.refuse(player, "It has just saved somebody. It rests for " + (rests + 1199) / 1200 + " more minutes.");
        if (waits(player)) return DoorPathway.refuse(player, "One is sealed away already.");
        int ticks = DoorPathway.grownTime(player, 1, WAITS);
        SealsFx.sealAway(Eyes.all(sl), player, player, Away.POSSIBILITY);
        Later.run(sl, SealsFx.LOCKED, () -> {
            if (!player.isAlive()) return;
            Kept.of(player).putLong(POSSIBLE, now(player) + ticks);
            HudTimer.show(player, "door_possibility", "This does not kill you", ticks, 0xB9A7FF);
        });
        return AbilityWheel.Result.DONE;
    }

    static boolean waits(ServerPlayer player) { return Kept.of(player).getLongOr(POSSIBLE, 0) > now(player); }

    /** A deadly blow that was sealed away beforehand, by themselves or by a friend anywhere: it never happens. */
    static boolean saves(LivingEntity who, DamageSource source, ServerLevel sl) {
        ServerPlayer by = null;
        for (ServerPlayer one : sl.getServer().getPlayerList().getPlayers()) if (waits(one) && (one == who || Spells.isFriend(one, who)) && (by == null || one == who)) by = one;
        if (by == null || !DeathSaves.allowed(who, source, true) || !DeathSaves.spend(who)) return false;
        DeathSaves.undoBlow(who);
        DeathSaves.grace(who, DeathSaves.GRACE);
        Kept.of(by).putLong(POSSIBLE, 0);
        Kept.of(by).putLong(RESTED, now(by) + RESTS);
        HudTimer.hide(by, "door_possibility");
        SealsFx.neverHappens(Eyes.all(sl), who);
        by.sendOverlayMessage(Component.literal(by == who ? "That blow never happened." : "The blow that would have killed " + who.getName().getString() + " never happened."));
        return true;
    }

    private static AbilityWheel.Result connection(ServerPlayer player) {
        Eye eye = Eye.of(player);
        LivingEntity target = eye.anybody(player, REACH);
        if (target == null) target = eye.enemy(player, REACH);
        if (target == null) return DoorPathway.refuse(player, "Look at a friend, or at an enemy.");
        LivingEntity one = target;
        boolean enemy = Spells.isEnemy(player, one);
        int ticks = DoorPathway.grownTime(player, 1, enemy && DoorLocks.great(one) ? GREAT_TIES : TIES);
        if (enemy && DoorPathway.holdFor(player, one, "ties", ticks) == 0) return AbilityWheel.Result.REFUSED;
        SealsFx.sealAway(Eyes.all(eye.level()), one, player, Away.CONNECTION);
        Later.run(eye.level(), SealsFx.LOCKED, () -> {
            if (!one.isAlive()) return;
            if (enemy) Ties.cut(player, one, ticks);
            else Ties.keep(one, ticks);
            if (one instanceof ServerPlayer them) HudTimer.show(them, "door_ties", enemy ? "Cut off" : "Nothing of yours can be taken", ticks, 0xB9A7FF);
        });
        return AbilityWheel.Result.DONE;
    }

    private static AbilityWheel.Result convergence(ServerPlayer player, ServerLevel sl, boolean more) {
        SealsFx.sealAway(Eyes.all(sl), player, player, Away.CONVERGENCE);
        Later.run(sl, SealsFx.LOCKED, () -> {
            Kept.of(player).putLong(GATHERS, now(player) + DAY);
            Kept.of(player).putBoolean(MORE, more);
            player.sendOverlayMessage(Component.literal(more ? "Your Pathway gathers round you." : "Your Pathway stays away from you."));
        });
        return AbilityWheel.Result.DONE;
    }

    static void forget(LivingEntity who) { KEYS.remove(who.getUUID()); }

    static void stops() { KEYS.clear(); }
}
