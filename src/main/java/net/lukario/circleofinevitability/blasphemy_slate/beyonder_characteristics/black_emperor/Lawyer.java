package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Threats;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.EmpoweredHit;
import net.lukario.circleofinevitability.status.Silence;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Key 1, Lawyer (Sequence 9): plant Disorder, and decide whose turn it is. */
final class Lawyer {

    static final double EXAMINES_WITHIN = 24, OBJECTS_WITHIN = 16, INVITES_WITHIN = 16, QUEUE_WITHIN = 12;
    static final int LOOKS_FOR = 20, SEES_FOR = 1200, HUSH = 30, REMEMBERS = 200, ARMED = 160, QUEUE_COST = 7000, THINKS = 100, UNPICKED = 80;

    private record Blow(long at, float amount) {}

    /** Whom a player sees through, and until when. */
    private static final Map<UUID, Map<UUID, Long>> EXAMINED = new HashMap<>();
    /** The blows a Black Emperor took lately. */
    private static final Map<UUID, List<Blow>> TAKEN = new HashMap<>();
    /** Who struck a creature lately (victim to striker to time). */
    private static final Map<UUID, Map<UUID, Long>> STRIKERS = new HashMap<>();
    /** Player "who" cannot pick "you": "<who>|<you>" until. */
    private static final Map<String, Long> DOUBTED = new HashMap<>();
    private static @Nullable LivingEntity objecting;

    private Lawyer() {}

    static void init() {
        Spells.addUnchoosableCheck((chooser, target) -> chooser != null && doubts(chooser, target));
    }

    // ---------- Cross-Examine ----------

    static AbilityWheel.Result crossExamine(ServerPlayer player, ServerLevel sl) {
        int loud = Magnify.loudness();
        LivingEntity target = Magnify.listener(player, sl, EXAMINES_WITHIN * loud);
        if (target == null) return BlackEmperorPathway.refuse(player, "There is nobody to question.");
        BlackEmperorFx.onFor(player, BlackEmperorFx.still("reading_glass", 0, LOOKS_FOR), target, -target.getBbHeight() * .4);
        Later.repeat(sl, 5, LOOKS_FOR + 1, tick -> {
            if (!Spells.casterStillHere(player, sl) || !target.isAlive() || target.level() != sl) return false;
            if (loud == 1 && Threats.angleOff(player, target.getBoundingBox().getCenter()) > 25 && Spells.aimEnemy(player, sl, EXAMINES_WITHIN) != target) {
                player.sendOverlayMessage(Component.literal("You looked away."));
                return false;
            }
            if (tick < LOOKS_FOR) return true;
            DisorderMeter.seed(player, target);
            if (Information.blocked(player, target)) player.sendOverlayMessage(Component.literal("No comment."));
            else EXAMINED.computeIfAbsent(player.getUUID(), id -> new HashMap<>()).put(target.getUUID(), sl.getGameTime() + SEES_FOR * loud);
            BlackEmperorSounds.play(sl, player.position(), BlackEmperorSounds.PAGE, 1f, .9f);
            return false;
        });
        return AbilityWheel.Result.DONE;
    }

    /** This player sees that one's meters now. */
    static boolean sees(Player viewer, LivingEntity who) {
        Map<UUID, Long> seen = EXAMINED.get(viewer.getUUID());
        return seen != null && seen.getOrDefault(who.getUUID(), 0L) > who.level().getGameTime();
    }

    /** The meters over the heads of those this player has examined. */
    static void showMeters(ServerPlayer viewer, ServerLevel sl) {
        Map<UUID, Long> seen = EXAMINED.get(viewer.getUUID());
        if (seen == null || viewer.tickCount % 10 != 0) return;
        seen.values().removeIf(until -> until <= sl.getGameTime());
        for (UUID id : seen.keySet()) {
            if (!(sl.getEntity(id) instanceof LivingEntity one) || !one.isAlive() || one.distanceToSqr(viewer) > 48 * 48) continue;
            BlackEmperorFx.onFor(viewer, steady("disorder_meter", DisorderMeter.of(one)), one, 1.05);
            int entropy = EntropyMeter.of(one), cracks = Loopholes.count(one);
            if (entropy > 0) BlackEmperorFx.onFor(viewer, steady("entropy_meter", Math.min(10, (entropy + 9) / 10)), one, 1.55);
            if (cracks > 0) BlackEmperorFx.onFor(viewer, steady("loophole", cracks - 1), one, .2);
        }
    }

    private static ModelFx steady(String model, int frame) {
        return BlackEmperorModels.of(model).glow().lifetime(11).fade(0, 1).key(0, ModelFx.pose().frame(frame));
    }

    // ---------- Objection! ----------

    static boolean isObjecting(LivingEntity who) { return objecting == who; }

    static AbilityWheel.Result objection(ServerPlayer player, ServerLevel sl) {
        LivingEntity best = null, guarded = null, aimed = Spells.aimEnemy(player, sl, OBJECTS_WITHIN);
        int loud = Magnify.loudness();
        List<LivingEntity> all = new ArrayList<>();
        int soonest = Timing.HALF_A_SECOND + 1;
        for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), OBJECTS_WITHIN * loud)) {
            int until = Timing.until(one, sl);
            if (until < 0 || until > Timing.HALF_A_SECOND) continue;
            if (OnGuard.against(one, "objection")) {
                guarded = one;
                continue;
            }
            all.add(one);
            if (one == aimed) until = -1;                                  // the one you look at before all others
            if (until < soonest) {
                soonest = until;
                best = one;
            }
        }
        if (best == null && guarded != null) return OnGuard.refuse(player, guarded);
        objecting = player;                                                // not a move, for After You
        Later.run(sl, 1, () -> { if (objecting == player) objecting = null; });
        if (best == null) {
            BlackEmperorFx.on(sl, BlackEmperorFx.still("overruled", 0, 24), player, .6, null);
            speechless(player, sl, HUSH);
            Spells.sound(sl, player.position(), SoundEvents.ANVIL_LAND, .6f, 1.3f);
            player.sendOverlayMessage(Component.literal("Overruled."));
            return AbilityWheel.Result.DONE;
        }
        BlackEmperorFx.on(sl, BlackEmperorFx.still("objection", 0, 20), player, .7, best);
        Spells.sound(sl, player.position(), SoundEvents.BELL_BLOCK, 1f, 1.5f);
        for (LivingEntity one : loud > 1 ? all : List.of(best)) loses(one, player, sl, loud);
        return AbilityWheel.Result.DONE;
    }

    /** The one who was about to move does not. */
    private static void loses(LivingEntity best, ServerPlayer player, ServerLevel sl, int loud) {
        int hush = (best instanceof Player ? HUSH / 2 : Spells.isBoss(best) ? HUSH / 3 : HUSH) * loud;
        Intentions.breakOff(best, sl, hush);
        Root.applyOwned(best, "black_emperor_objection", hush, EnumSet.of(RootRestriction.ATTACK, RootRestriction.ABILITIES, RootRestriction.USE_ITEMS));
        BlackEmperorFx.on(sl, BlackEmperorFx.still("speechless", 0, hush), best, -.35, player);
        OnGuard.fooled(best, "objection", hush);
        DisorderMeter.add(player, best, 2);
        Loopholes.open(best, player);
        Turns.moved(best);
    }

    private static void speechless(LivingEntity one, ServerLevel sl, int ticks) {
        Silence.apply(one, ticks);
        BlackEmperorFx.on(sl, BlackEmperorFx.still("speechless", 0, ticks), one, -.35, null);
    }

    // ---------- Precedent ----------

    static void took(LivingEntity you, float amount) {
        List<Blow> blows = TAKEN.computeIfAbsent(you.getUUID(), id -> new ArrayList<>());
        long now = you.level().getGameTime();
        blows.removeIf(blow -> now - blow.at > REMEMBERS);
        blows.add(new Blow(now, amount));
    }

    private static @Nullable Blow worst(LivingEntity you) {
        Blow worst = null;
        for (Blow blow : TAKEN.getOrDefault(you.getUUID(), List.of()))
            if (you.level().getGameTime() - blow.at <= REMEMBERS && (worst == null || blow.amount > worst.amount)) worst = blow;
        return worst;
    }

    static float cap(LivingEntity you) { return 10 + 6 * (BlackEmperorPathway.LAWYER - BlackEmperorPathway.sequenceOf(you)); }

    static float hardest(LivingEntity you) {
        Blow worst = worst(you);
        return worst == null ? 0 : Math.min(cap(you), worst.amount);
    }

    static AbilityWheel.Result precedent(ServerPlayer player, ServerLevel sl) {
        Blow worst = worst(player);
        if (worst == null) return BlackEmperorPathway.refuse(player, "There is no precedent. Nobody has struck you in the last 10 seconds.");
        float amount = Math.min(cap(player), worst.amount);
        TAKEN.get(player.getUUID()).remove(worst);                          // every blow counts once
        EmpoweredHit.arm(player, "black_emperor_precedent", ARMED * Magnify.loudness(), (attacker, target, plain, level) -> {
            BlackEmperorFx.on(level, BlackEmperorFx.run("paper_fist", 14), target, -target.getBbHeight() * .5, attacker);
            return Math.max(plain, amount);
        });
        BlackEmperorFx.on(sl, BlackEmperorFx.run("precedent", 24), player, .4, null);
        Spells.sound(sl, player.position(), SoundEvents.BOOK_PUT, 1f, .8f);
        player.sendOverlayMessage(Component.literal("Precedent: " + Math.round(amount) + " damage."));
        return AbilityWheel.Result.DONE;
    }

    // ---------- After You ----------

    /** From Sequence 4, looking at nobody: everyone near goes into one queue. */
    static boolean callsAll(Player player) {
        return player.level() instanceof ServerLevel sl && BlackEmperorPathway.isBlackEmperor(player, 4) && Spells.aimEnemy(player, sl, INVITES_WITHIN) == null;
    }

    static AbilityWheel.Result afterYou(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> others = new ArrayList<>();
        int loud = Magnify.loudness();
        LivingEntity target = loud > 1 ? null : Spells.aimEnemy(player, sl, INVITES_WITHIN);
        if (target != null) others.add(target);
        else if (loud > 1 || callsAll(player)) others.addAll(Spells.enemiesAround(player, sl, player.position(), QUEUE_WITHIN * loud));
        if (others.isEmpty()) return BlackEmperorPathway.refuse(player, "There is nobody to let go first.");
        LivingEntity first = others.getFirst();
        others.removeIf(one -> OnGuard.against(one, "after_you"));
        if (others.isEmpty()) return OnGuard.refuse(player, first);
        boolean boss = others.stream().anyMatch(Spells::isBoss);
        int ticks = (boss ? 120 : 240) * loud, turn = boss ? 40 : 80;
        for (int i = 0; i < others.size(); i++) {
            LivingEntity one = others.get(i);
            OnGuard.fooled(one, "after_you", ticks);
            if (others.size() > 1) BlackEmperorFx.on(sl, BlackEmperorFx.still("queue_ticket", Math.min(8, i), 60), one, .4, player);
        }
        BlackEmperorFx.on(sl, BlackEmperorFx.run("after_you", 30), player, .4, others.getFirst());
        Spells.sound(sl, player.position(), SoundEvents.NOTE_BLOCK_CHIME.value(), 1f, 1.2f);
        Turns.begin(player, sl, others, ticks, turn);
        return AbilityWheel.Result.DONE;
    }

    // ---------- Reasonable Doubt ----------

    static AbilityWheel.Result reasonableDoubt(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Magnify.listener(player, sl, EXAMINES_WITHIN * Magnify.loudness());
        if (target == null) return BlackEmperorPathway.refuse(player, "Nobody accuses you of anything.");
        if (OnGuard.against(target, "doubt")) return OnGuard.refuse(player, target);
        int ticks = target instanceof Player ? UNPICKED : Spells.isBoss(target) ? THINKS / 2 : THINKS;
        ticks *= Magnify.loudness();
        OnGuard.fooled(target, "doubt", ticks);
        BlackEmperorFx.on(sl, BlackEmperorFx.run("doubt", 40), target, .4, player);
        BlackEmperorFx.at(sl, BlackEmperorFx.still("outline", 0, 40), player.position(), player.getYRot());
        Spells.sound(sl, target.position(), SoundEvents.VILLAGER_NO, .7f, .8f);
        if (target instanceof Mob mob) {
            LivingEntity other = otherStriker(mob, player, sl);
            LoseTrack.forget(mob, player);
            LoseTrack.ignore(mob, player, ticks, 0);
            if (other != null) mob.setTarget(other);
            else Root.applyOwned(mob, "black_emperor_doubt", ticks, EnumSet.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK));
        } else DOUBTED.put(target.getUUID() + "|" + player.getUUID(), sl.getGameTime() + ticks);
        return AbilityWheel.Result.DONE;
    }

    static boolean doubts(LivingEntity who, LivingEntity you) {
        return !DOUBTED.isEmpty() && DOUBTED.getOrDefault(who.getUUID() + "|" + you.getUUID(), 0L) > who.level().getGameTime();
    }

    /** Somebody struck a creature. */
    static void struckBy(LivingEntity victim, LivingEntity by) {
        STRIKERS.computeIfAbsent(victim.getUUID(), id -> new HashMap<>()).put(by.getUUID(), victim.level().getGameTime());
    }

    private static @Nullable LivingEntity otherStriker(Mob mob, LivingEntity you, ServerLevel sl) {
        LivingEntity latest = null;
        long at = 0;
        for (var striker : STRIKERS.getOrDefault(mob.getUUID(), Map.of()).entrySet()) {
            if (striker.getKey().equals(you.getUUID()) || striker.getValue() < at || !(sl.getEntity(striker.getKey()) instanceof LivingEntity one)
                    || !one.isAlive() || one.distanceToSqr(mob) > 32 * 32) continue;
            latest = one;
            at = striker.getValue();
        }
        return latest;
    }

    // ---------- keeping house ----------

    static void sweep(long now) {
        STRIKERS.values().forEach(strikers -> strikers.values().removeIf(at -> now - at > 1200));
        STRIKERS.values().removeIf(Map::isEmpty);
        DOUBTED.values().removeIf(until -> until <= now);
    }

    static void forget(LivingEntity who) {
        EXAMINED.remove(who.getUUID());
        TAKEN.remove(who.getUUID());
        STRIKERS.remove(who.getUUID());
    }

    static void stops() {
        EXAMINED.clear();
        TAKEN.clear();
        STRIKERS.clear();
        DOUBTED.clear();
        objecting = null;
    }

    /** Where a model stands that goes with a blow on somebody. */
    static Vec3 middle(LivingEntity one) { return one.getBoundingBox().getCenter(); }
}
