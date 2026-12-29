package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.Graft;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PassedOn;
import net.lukario.circleofinevitability.combat.ShotTurn;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Wall;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.DamageLink;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Key 4, Baron of Corruption (Sequence 6): distortion stops nothing. It lets everything happen, only not the way it was meant.
 * Here: Turn It Aside, Pass It On, Fifty-Fifty and Straight Ahead. Distort is in Distortions, Twist Its Words in TwistedWords, Open and Shut in Doors.
 */
final class Baron {

    static final double REACH = 24, PASSES_WITHIN = 8, BESIDE = 6;
    static final int TURNS = 3, TURNS_FOR = 200, SHARES_FOR = 300, AHEAD = 100, AHEAD_PLAYER = 50, AHEAD_BOSS = 30;
    static final float RUNS_OVER = 45, PER_WALL = 20;

    private static final class Guard {
        final LivingEntity who;
        final long until;
        int left = TURNS;
        @Nullable UUID lastBy;
        long lastAt;

        Guard(LivingEntity who, long until) {
            this.who = who;
            this.until = until;
        }
    }

    private record Contract(LivingEntity you, LivingEntity them, long until) {}

    private static final Map<UUID, Guard> GUARDS = new HashMap<>();
    private static final Map<UUID, Contract> CONTRACTS = new HashMap<>();
    /** Whoever only knows forward now, until when. */
    private static final Map<UUID, Long> AHEADS = new HashMap<>();
    private static boolean sharing;

    private Baron() {}

    static void init() {
        Spells.addMoveImmunity(Baron::isUnstoppable);
        Root.addImmunity((one, what) -> isUnstoppable(one));
    }

    /** Key 4 costs a third less on somebody you have bought. */
    static int costOnBought(ServerPlayer player, int cost) {
        if (Bribes.none() || !(player.level() instanceof ServerLevel sl)) return cost;
        LivingEntity one = Spells.aimEnemy(player, sl, REACH);
        return one != null && Bribes.has(one, player, null) ? Math.round(cost * 2 / 3f) : cost;
    }

    // ---------- Turn It Aside ----------

    static AbilityWheel.Result turnItAside(ServerPlayer player, ServerLevel sl) {
        Guard guard = new Guard(player, sl.getGameTime() + TURNS_FOR);
        GUARDS.put(player.getUUID(), guard);
        show(guard, sl);
        tell(guard);
        BlackEmperorFx.page(sl, player);
        return AbilityWheel.Result.DONE;
    }

    static int turnsLeft(LivingEntity who) {
        Guard guard = GUARDS.isEmpty() ? null : GUARDS.get(who.getUUID());
        return guard == null || guard.until <= who.level().getGameTime() ? 0 : guard.left;
    }

    /** You do not see the rails around yourself in first person. */
    private static void tell(Guard guard) {
        if (guard.who instanceof ServerPlayer player)
            player.sendOverlayMessage(Component.literal(guard.left == 0 ? "That was the last one you turned aside." : "The next " + (guard.left == 1 ? "attack" : guard.left + " attacks") + " will be turned aside."));
    }

    private static void show(Guard guard, ServerLevel sl) {
        if (guard.left > 0) BlackEmperorFx.around(sl, BlackEmperorModels.of("turned_aside").glow().lifetime(21).fade(0, 1).key(0, ModelFx.pose().frame(guard.left - 1)), guard.who, 0);
    }

    /** One attack is one, however many times it strikes in the same moment. */
    private static boolean spend(LivingEntity who, LivingEntity by, ServerLevel sl) {
        Guard guard = GUARDS.get(who.getUUID());
        if (guard == null || guard.until <= sl.getGameTime()) return false;
        if (by.getUUID().equals(guard.lastBy) && guard.lastAt == sl.getGameTime()) return true;
        if (guard.left <= 0) return false;
        guard.left--;
        guard.lastBy = by.getUUID();
        guard.lastAt = sl.getGameTime();
        tell(guard);
        BlackEmperorFx.on(sl, BlackEmperorFx.run("deflect", 12), who, -who.getBbHeight(), by);
        Spells.sound(sl, who.position(), SoundEvents.SHIELD_BLOCK.value(), .8f, 1.5f);
        return true;
    }

    /** A blow or an ability is about to land. True: it became something else. */
    static boolean turnsAside(LivingEntity you, LivingEntity attacker, DamageSource source, float amount, ServerLevel sl) {
        if (GUARDS.isEmpty() || amount <= 0 || !spend(you, attacker, sl)) return false;
        boolean ability = Spells.isSpellHit(you), direct = source.getDirectEntity() == attacker;
        PassedOn.run(() -> Misfires.quietly(() -> {
            if (DisorderMeter.of(attacker) >= 10) Misfires.hit(you, attacker, amount);         // straight back
            else if (ability || !direct) {
                Vec3 beside = you.position().add(Spells.rightOf(you).scale(sl.getRandom().nextBoolean() ? BESIDE : -BESIDE));
                BlackEmperorFx.at(sl, BlackEmperorFx.run("impact", 16).scale(.6f), beside, you.getYRot());
                for (LivingEntity one : Spells.enemiesAround(you, sl, beside, 2.5)) Misfires.hit(attacker, one, amount);
            } else Spells.push(you, attacker.position(), .6, .2);
        }));
        return true;
    }

    /** A shot has reached you. True: it flies on, at one of its own side or back. */
    static boolean turnsShot(LivingEntity you, Projectile shot, ServerLevel sl) {
        if (ShotTurn.turnedFrom(shot, you)) return true;
        if (GUARDS.isEmpty() || !(shot.getOwner() instanceof LivingEntity shooter) || !Spells.isEnemy(you, shooter) || !spend(you, shooter, sl)) return false;
        if (DisorderMeter.of(shooter) >= 10 && Graft.projectileBack(shot, shooter, you)) return true;
        LivingEntity other = Spells.nearest(Spells.enemiesAround(you, sl, you.position(), 24).stream().filter(one -> one != shooter).toList(), you.position());
        return ShotTurn.send(shot, you, other != null ? ShotTurn.toward(you, other) : ShotTurn.randomAway(you, shot, sl.getRandom()));
    }

    // ---------- Pass It On ----------

    static AbilityWheel.Result passItOn(ServerPlayer player, ServerLevel sl) {
        LivingEntity from = Spells.aimEnemy(player, sl, REACH);
        if (from == null) return BlackEmperorPathway.refuse(player, "There is nobody to take it from.");
        double half = DisorderMeter.of(from) / 2.0;
        if (half <= 0) return BlackEmperorPathway.refuse(player, from.getName().getString() + " has no Disorder to pass on.");
        List<LivingEntity> others = Spells.enemiesAround(player, sl, from.position(), PASSES_WITHIN).stream().filter(one -> one != from)
                .sorted(Comparator.comparingDouble(from::distanceToSqr)).limit(3).toList();
        if (others.isEmpty()) return BlackEmperorPathway.refuse(player, "There is nobody near it to pass it on to.");
        BlackEmperorFx.on(sl, BlackEmperorFx.run("chain_letter", 16), from, .5, player);
        BlackEmperorSounds.play(sl, from.position(), BlackEmperorSounds.PAGE, 1f, 1.3f);
        for (int i = 0; i < others.size(); i++) {
            LivingEntity one = others.get(i);
            Later.run(sl, 4 * (i + 1), () -> {
                if (!one.isAlive() || one.level() != sl) return;
                BlackEmperorFx.on(sl, BlackEmperorFx.run("chain_letter", 16), one, .5, from);
                DisorderMeter.add(player, one, half);
            });
        }
        return AbilityWheel.Result.DONE;
    }

    // ---------- Fifty-Fifty ----------

    static AbilityWheel.Result fiftyFifty(ServerPlayer player, ServerLevel sl) {
        LivingEntity them = Spells.aimEnemy(player, sl, REACH);
        if (them == null) return BlackEmperorPathway.refuse(player, "There is nobody to sign with.");
        if (OnGuard.against(them, "fifty_fifty")) return OnGuard.refuse(player, them);
        OnGuard.fooled(them, "fifty_fifty", SHARES_FOR);
        DamageLink.redirect(player, them, .5f, SHARES_FOR);
        CONTRACTS.put(player.getUUID(), new Contract(player, them, sl.getGameTime() + SHARES_FOR));
        for (MobEffectInstance effect : Spells.harmfulEffects(player)) halves(player, effect);
        BlackEmperorFx.on(sl, BlackEmperorFx.run("contract", 24), player, .4, them);
        Spells.sound(sl, player.position(), SoundEvents.BOOK_PUT, 1f, 1.2f);
        return AbilityWheel.Result.DONE;
    }

    /** Something bad has come over you: half of its time is theirs. */
    static void halves(LivingEntity you, MobEffectInstance effect) {
        Contract contract = sharing || CONTRACTS.isEmpty() ? null : CONTRACTS.get(you.getUUID());
        if (contract == null || !holds(contract) || effect.getEffect().value().isBeneficial() || effect.isInfiniteDuration() || effect.getDuration() < 2) return;
        int half = effect.getDuration() / 2;
        Later.run((ServerLevel) you.level(), 1, () -> {
            MobEffectInstance now = you.getEffect(effect.getEffect());
            if (now == null || !holds(contract)) return;
            sharing = true;
            try {
                you.removeEffect(effect.getEffect());
                you.addEffect(new MobEffectInstance(effect.getEffect(), half, now.getAmplifier(), now.isAmbient(), now.isVisible()));
                contract.them.addEffect(new MobEffectInstance(effect.getEffect(), half, now.getAmplifier(), now.isAmbient(), now.isVisible()), you);
            } finally {
                sharing = false;
            }
        });
    }

    private static boolean holds(Contract one) {
        return one.until > one.you.level().getGameTime() && one.you.isAlive() && one.them.isAlive() && one.you.level() == one.them.level();
    }

    // ---------- Straight Ahead ----------

    static boolean isUnstoppable(LivingEntity who) {
        return !AHEADS.isEmpty() && AHEADS.getOrDefault(who.getUUID(), 0L) > who.level().getGameTime();
    }

    static AbilityWheel.Result straightAhead(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, REACH);
        if (target == null) {
            Vec3 way = Spells.flatLook(player).normalize();
            Root.remove(player);
            go(player, player, sl, way, .75, AHEAD);
            return AbilityWheel.Result.DONE;
        }
        if (OnGuard.against(target, "straight_ahead")) return OnGuard.refuse(player, target);
        if (Spells.cannotBeMoved(target)) return BlackEmperorPathway.refuse(player, target.getName().getString() + " cannot be moved.");
        Vec3 moves = target.getKnownMovement().multiply(1, 0, 1);
        if (moves.length() < .04) return BlackEmperorPathway.refuse(player, target.getName().getString() + " is not going anywhere.");
        int ticks = target instanceof Player ? AHEAD_PLAYER : Spells.isBoss(target) ? AHEAD_BOSS : AHEAD;
        OnGuard.fooled(target, "straight_ahead", ticks);
        go(player, target, sl, moves.normalize(), .55, ticks);
        return AbilityWheel.Result.DONE;
    }

    /** Nothing stops, slows or holds this one, and it goes where it likes. */
    static void unstoppable(LivingEntity who, int ticks) {
        Root.remove(who);
        AHEADS.put(who.getUUID(), who.level().getGameTime() + ticks);
    }

    /** Whoever is on the move keeps moving that way. */
    static void cannotStop(ServerPlayer you, LivingEntity who, ServerLevel sl, int ticks) {
        Vec3 moves = who.getKnownMovement().multiply(1, 0, 1);
        go(you, who, sl, moves.length() < .02 ? Spells.flatLook(who) : moves.normalize(), .55, ticks);
    }

    private static void go(ServerPlayer you, LivingEntity who, ServerLevel sl, Vec3 way, double speed, int ticks) {
        boolean self = you == who;
        float growth = BlackEmperorPathway.growth(you, 3);
        Set<LivingEntity> hit = new HashSet<>();
        AHEADS.put(who.getUUID(), sl.getGameTime() + ticks);
        Spells.sound(sl, who.position(), SoundEvents.RAVAGER_ROAR, .6f, 1.4f);
        boolean[] against = {false};
        Later.repeat(sl, 1, ticks, tick -> {
            if (!who.isAlive() || who.level() != sl || !Spells.casterStillHere(you, sl) || !isUnstoppable(who)) return false;
            if (tick % 10 == 1) BlackEmperorFx.at(sl, BlackEmperorFx.run("straight_ahead", 12), who.position().add(way.scale(1.5)).add(0, .06, 0), Spells.yawOf(way));
            if (who instanceof Mob mob) mob.getNavigation().stop();
            boolean wall = who.horizontalCollision || !sl.noCollision(who, who.getBoundingBox().move(way.scale(.3)));
            boolean step = wall && sl.noCollision(who, who.getBoundingBox().move(way.scale(.5).add(0, 1.05, 0)));
            who.setDeltaMovement(way.x * speed, step && who.onGround() ? .45 : who.getDeltaMovement().y, way.z * speed);
            who.hurtMarked = true;
            Vec3 body = who.getBoundingBox().getCenter(), next = body.add(way.scale(2));
            if (self) {
                for (Wall.Raised one : Wall.crossedBy(sl, body, next)) if (one.owner() != you) Wall.weaken(one.owner(), one.name(), 20);
                for (Dome.Raised one : Dome.crossedBy(sl, body, next)) if (one.owner() != you) Dome.weaken(one.owner(), one.name(), 20);
                for (LivingEntity one : Spells.enemiesOnLine(you, sl, body, next, .8)) if (hit.add(one)) {
                    Spells.strike(you, one, RUNS_OVER * growth);
                    Spells.push(one, who.position().subtract(way), 1.2, .4);
                }
            } else if (wall && !step && !against[0]) {
                BlackEmperorFx.at(sl, BlackEmperorFx.run("impact", 14).scale(.6f), who.position(), Spells.yawOf(way));
                Spells.strike(you, who, PER_WALL * growth);
            }
            against[0] = wall && !step;
            return true;
        }, () -> AHEADS.remove(who.getUUID()));
    }

    // ---------- time ----------

    static void tick() {
        for (Guard one : GUARDS.values()) if (one.who.level() instanceof ServerLevel sl && one.until > sl.getGameTime() && (one.until - sl.getGameTime()) % 20 == 0) show(one, sl);
        if (!CONTRACTS.isEmpty()) for (Contract one : List.copyOf(CONTRACTS.values())) {
            if (!holds(one)) {
                CONTRACTS.remove(one.you.getUUID(), one);
                if (DamageLink.redirectTarget(one.you) == one.them) DamageLink.clearRedirect(one.you);
            } else if ((one.until - one.you.level().getGameTime()) % 20 == 0 && one.you.level() instanceof ServerLevel sl) {
                BlackEmperorFx.on(sl, BlackEmperorFx.still("contract_half", 0, 21), one.you, .4, one.them);
                BlackEmperorFx.on(sl, BlackEmperorFx.still("contract_half", 1, 21), one.them, .4, one.you);
            }
        }
    }

    /** Every contract that has to do with one of these is torn up. */
    static void tearsUp(java.util.function.Predicate<LivingEntity> whose) {
        for (Contract one : List.copyOf(CONTRACTS.values())) if (whose.test(one.you) || whose.test(one.them)) {
            CONTRACTS.remove(one.you.getUUID(), one);
            if (DamageLink.redirectTarget(one.you) == one.them) DamageLink.clearRedirect(one.you);
        }
    }

    static void sweep(long now) {
        GUARDS.values().removeIf(one -> one.until <= now || one.left <= 0);
        AHEADS.values().removeIf(until -> until <= now);
    }

    static void forget(LivingEntity who) {
        GUARDS.remove(who.getUUID());
        AHEADS.remove(who.getUUID());
    }

    static void stops() {
        GUARDS.clear();
        CONTRACTS.clear();
        AHEADS.clear();
    }
}
