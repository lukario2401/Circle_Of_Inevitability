package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.menu.GrowthList;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.DamageLink;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Unbound;
import net.lukario.circleofinevitability.status.WallWalk;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Transfiguration, Symbolization and Conceptualize: for a while you, or they, are something else than a body. */
final class Changes {

    static final int DOORS_LAST = 160, SYMBOLS = 200, SELF = 400, THEM = 160, GREAT = 80, EACH_SYMBOL = 50;
    static final float SLAMS = 15, FAST = .08f, WALKS = .05f;
    static final double SLIPS = 6, TOUCH = 2, WIDE = 24;
    static final GrowthList.Numbers DOORS = GrowthList.from(4, 8, 12, 20, 40, 1_000_000);
    private static final String WALK = "door_symbolization", SELF_CHOSEN = "self";

    private static final class Layers {
        int left;
        final long until;

        Layers(int left, long until) {
            this.left = left;
            this.until = until;
        }
    }

    private static final Map<UUID, Layers> LAYERS = new HashMap<>();
    /** Whoever is four symbols now, and until when. */
    private static final Map<UUID, Long> SYMBOLIC = new HashMap<>(), CONCEPTS = new HashMap<>();

    private Changes() {}

    static void init() {
        AbilityWheel.addRefusal((player, entry) -> {
            if (isDoors(player) && !DoorPathway.isDoor(player, 0) && !(DoorPathway.isDoor(player, 2) && (entry.key().equals("keyhole") || Tricks.named(entry.key()) != null))) return "You are a Door now.";
            return isSymbols(player) && !DoorPathway.isDoor(player, 0) ? "You are only signs now." : null;
        });
    }

    private static boolean lasts(Map<UUID, Long> all, LivingEntity one) { return !all.isEmpty() && all.getOrDefault(one.getUUID(), 0L) > one.level().getGameTime(); }

    // ---------- Transfiguration ----------

    static boolean isDoors(LivingEntity one) {
        Layers layers = LAYERS.isEmpty() ? null : LAYERS.get(one.getUUID());
        return layers != null && layers.left > 0 && layers.until > one.level().getGameTime();
    }

    static int doorsLeft(LivingEntity one) { return isDoors(one) ? LAYERS.get(one.getUUID()).left : 0; }

    static AbilityWheel.Result transfigures(ServerPlayer player, ServerLevel sl) {
        becomesDoors(player, sl);
        return AbilityWheel.Result.DONE;
    }

    /** For a creature too. */
    static void becomesDoors(LivingEntity who, ServerLevel sl) {
        int sequence = DoorPathway.sequenceOf(who), ticks = DoorPathway.grownTime(who, 4, DOORS_LAST);
        Layers layers = new Layers(DOORS.intAt(sequence), sl.getGameTime() + ticks);
        LAYERS.put(who.getUUID(), layers);
        ConcealmentFx.transfiguration(Eyes.all(sl), who);
        HiddenBody.hide(who, ticks);
        Later.run(sl, ConcealmentFx.CHANGED, () -> { if (LAYERS.get(who.getUUID()) == layers) ConcealmentFx.doorsWithinDoors(Eyes.all(sl), who, sequence, layers.left, ticks - ConcealmentFx.CHANGED, Space.tag("layers", who)); });
        Later.run(sl, ticks, () -> { if (LAYERS.get(who.getUUID()) == layers) opensAgain(who); });
    }

    /** They are a body again. */
    private static void opensAgain(LivingEntity who) {
        if (LAYERS.remove(who.getUUID()) == null || !(who.level() instanceof ServerLevel sl)) return;
        HiddenBody.show(who);
        Eyes.all(sl).clear(who, Space.tag("layers", who));
        if (who.isAlive()) ConcealmentFx.transfiguration(Eyes.all(sl), who);
    }

    /** One Door breaks instead of them. */
    static boolean breaks(LivingEntity who, LivingEntity attacker, DamageSource source, ServerLevel sl) {
        if (!isDoors(who)) return false;
        Layers layers = LAYERS.get(who.getUUID());
        int sequence = DoorPathway.sequenceOf(who);
        if (sequence > 0) layers.left--;
        ConcealmentFx.layerBreaks(Eyes.all(sl), who, sequence, source.getSourcePosition() == null ? attacker.position() : source.getSourcePosition());
        DoorLocks.open(who, attacker, Authority.CONCEPTUALIZATION);
        if (sequence <= 1 && Spells.isEnemy(who, attacker)) Later.run(sl, 1, () -> { if (attacker.isAlive() && who.isAlive()) DoorPathway.strike(who, attacker, Space.grown(who, 1, SLAMS), false); });
        if (layers.left <= 0) opensAgain(who);
        else if (layers.left < 6) ConcealmentFx.doorsWithinDoors(Eyes.all(sl), who, sequence, layers.left, (int) (layers.until - sl.getGameTime()), Space.tag("layers", who));
        if (sequence <= 3 && who.isShiftKeyDown()) slips(who, sl, attacker);
        return true;
    }

    /** Sneak while a Door breaks, and you are 6 blocks away. */
    private static void slips(LivingEntity who, ServerLevel sl, LivingEntity from) {
        Vec3 away = who.position().subtract(from.position()).multiply(1, 0, 1), way = away.lengthSqr() < .01 ? Spells.flatLook(who).scale(-1) : away.normalize();
        Vec3 spot = Teleport.standNear(who, sl, who.position().add(way.scale(SLIPS)), 3);
        if (spot != null && Teleport.of(who).fallGuard(40).go(sl, spot)) DoorsFx.comesOut(Eyes.all(sl), spot);
    }

    /** A Door cannot strike, and signs have no hands. */
    static boolean cannotStrike(LivingEntity attacker, LivingEntity victim, DamageSource source) {
        if (DoorPathway.isDoor(attacker, 0) || source.getDirectEntity() != attacker || Spells.isSpellHit(victim)) return false;
        return isDoors(attacker) || isSymbols(attacker);
    }

    // ---------- Symbolization ----------

    static boolean isSymbols(LivingEntity one) { return lasts(SYMBOLIC, one); }

    static AbilityWheel.Result symbolizes(ServerPlayer player, ServerLevel sl) {
        int ticks = DoorPathway.grownTime(player, 2, SYMBOLS);
        boolean friends = DoorPathway.isDoor(player, 1);
        becomesSymbols(player, sl, ticks);
        if (friends) for (LivingEntity one : Spells.alliesAround(player, sl, player.position(), TOUCH)) if (one instanceof ServerPlayer friend) becomesSymbols(friend, sl, ticks);
        Set<UUID> met = new HashSet<>();
        Vec3[] last = {player.position()};
        Later.repeat(sl, 1, ticks, tick -> {
            if (!Spells.casterStillHere(player, sl) || !isSymbols(player)) return false;
            Vec3 now = player.position(), way = now.subtract(last[0]);
            AABB swept = player.getBoundingBox().expandTowards(way.scale(-1)).inflate(.3);
            for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, swept, one -> one != player && one.isAlive())) {
                if (friends && one instanceof ServerPlayer friend && !isSymbols(friend) && Spells.isFriend(player, friend)) becomesSymbols(friend, sl, ticks - tick);
                if (!Spells.isEnemy(player, one) || !met.add(one.getUUID())) continue;
                DoorLocks.openNext(player, one);
                ConcealmentFx.flownThrough(Eyes.all(sl), one, way.lengthSqr() < 1.0E-4 ? player.getLookAngle() : way.normalize());
            }
            last[0] = now;
            return true;
        });
        return AbilityWheel.Result.DONE;
    }

    private static void becomesSymbols(ServerPlayer who, ServerLevel sl, int ticks) {
        long until = sl.getGameTime() + ticks;
        SYMBOLIC.put(who.getUUID(), until);
        String tag = Space.tag("symbols", who);
        Flight.grant(who, ticks);
        who.getAbilities().setFlyingSpeed(FAST);
        who.onUpdateAbilities();
        WallWalk.start(who, WALK);
        HiddenBody.hide(who, ticks);
        Unbound.free(who, ticks, false);
        for (int i = 0; i * EACH_SYMBOL < ticks; i++) {
            int which = i;
            Later.run(sl, i * EACH_SYMBOL + 1, () -> { if (isSymbols(who) && who.level() == sl) ConcealmentFx.symbolization(Eyes.all(sl), who, ConcealmentFx.Symbol.values()[which % 4], Math.min(EACH_SYMBOL + 4, ticks - which * EACH_SYMBOL), tag); });
        }
        Later.run(sl, ticks, () -> { if (SYMBOLIC.getOrDefault(who.getUUID(), 0L) == until) isBody(who); });
    }

    private static void isBody(ServerPlayer who) {
        if (SYMBOLIC.remove(who.getUUID()) == null) return;
        WallWalk.stop(who, WALK);
        who.getAbilities().setFlyingSpeed(WALKS);
        who.onUpdateAbilities();
        Flight.end(who);
        HiddenBody.show(who);
        Eyes.all(who.level()).clear(who, Space.tag("symbols", who));
    }

    // ---------- Conceptualize ----------

    static boolean isConcept(LivingEntity one) { return lasts(CONCEPTS, one); }

    static void choose(ServerPlayer player) {
        boolean self = Kept.chosen(player, "concept").equals(SELF_CHOSEN);
        AbilityList.create("door_concept").title("Who is only an idea?")
                .row(DoorPathway.icon("conceptualize_yourself"), "Yourself", "20 seconds").description("You are a Door of stars. Only the authority of another god can hurt you.").marked(self)
                .row(DoorPathway.icon("conceptualize_them"), "Them", "8 seconds, players and bosses 4").description("Every enemy within 24 blocks turns into what it stands for, and they drift together. What strikes one strikes all.").marked(!self)
                .onPick((you, picks) -> { if (!picks.isEmpty()) Kept.choose(you, "concept", picks.getFirst() == 0 ? SELF_CHOSEN : "them"); }).open(player);
    }

    static AbilityWheel.Result conceptualizes(ServerPlayer player, ServerLevel sl) {
        if (Kept.chosen(player, "concept").equals(SELF_CHOSEN)) {
            CONCEPTS.put(player.getUUID(), sl.getGameTime() + SELF);
            HiddenBody.hide(player, SELF);
            Unbound.free(player, SELF, true);
            ConcealmentFx.conceptSelf(Eyes.all(sl), player, SELF, Space.tag("concept", player));
            return AbilityWheel.Result.DONE;
        }
        List<LivingEntity> all = new ArrayList<>();
        Vec3 sum = Vec3.ZERO;
        for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), WIDE)) {
            int ticks = DoorPathway.holdFor(player, one, "concept", DoorLocks.great(one) ? GREAT : THEM);
            if (ticks == 0) continue;
            all.add(one);
            sum = sum.add(one.position());
            Later.run(sl, ConcealmentFx.CONCEPTS, () -> {
                if (!one.isAlive() || one.level() != sl) return;
                Root.applyOwned(one, "door_concept", ticks, RootRestriction.EVERYTHING);
                HiddenBody.hide(one, ticks);
                if (one instanceof Mob mob) mob.setTarget(null);
                DoorLocks.open(player, one, Authority.CONCEPTUALIZATION);
            });
        }
        if (all.isEmpty()) return DoorPathway.refuse(player, "There is nobody here to think of.");
        Vec3 cluster = sum.scale(1.0 / all.size()), ground = Spells.groundNear(player, sl, cluster, 6), at = ground == null ? cluster : ground;
        ConcealmentFx.conceptThem(Eyes.all(sl), all, at, THEM, Space.tag("cluster", player));
        Later.run(sl, ConcealmentFx.CONCEPTS, () -> DamageLink.share(all, player, THEM, (from, to, source, amount) -> Math.min(amount, from.getHealth())));
        Later.repeat(sl, 1, 24, tick -> {
            if (tick < 2) return true;
            for (LivingEntity one : all) if (one.isAlive() && one.level() == sl && !Spells.cannotBeMoved(one)) {
                Vec3 step = one.position().lerp(at, tick / 24.0);
                if (Teleport.fits(one, sl, step)) one.teleportTo(step.x, step.y, step.z);
                one.resetFallDistance();
            }
            return true;
        });
        return AbilityWheel.Result.DONE;
    }

    // ---------- what never reaches them ----------

    static boolean untouched(LivingEntity who, LivingEntity attacker, DamageSource source) {
        if (isConcept(who)) return !(Spells.isSpellHit(who) && net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders.isBeyonder(attacker) && DoorPathway.sequenceOf(attacker) == 0);
        return isSymbols(who) && !Spells.isSpellHit(who);
    }

    static void forget(ServerPlayer player) {
        opensAgain(player);
        isBody(player);
        if (CONCEPTS.remove(player.getUUID()) != null) HiddenBody.show(player);
    }

    static void stops() {
        LAYERS.clear();
        SYMBOLIC.clear();
        CONCEPTS.clear();
    }
}
