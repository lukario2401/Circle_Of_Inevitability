package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.CertainDamage;
import net.lukario.circleofinevitability.combat.DamageLimit;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.NaturalDeath;
import net.lukario.circleofinevitability.combat.Offspring;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Betrayal;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Key 7 of the Chaos Primogenitor Pathway, the group "Life" (Sequence 1, the Valley God): Proliferate (PrimogenitorTwins, and what grows
 * on an enemy), Revoke Life, True Resurrection (PrimogenitorRisen) and Another Self.
 */
final class PrimogenitorValley implements PrimogenitorPart {

    static final double REACH = 48;

    // Proliferate on an enemy
    static final int GROWS = 200;
    static final float GROWS_SHARE = 0.03f, GROWS_BOSS = 0.005f;
    /** Slower by so much each second. */
    static final double HEAVIER = 0.06;

    // Revoke Life
    /** From this Sequence on a player does not die of it (as with Certain Death). */
    static final int GREAT = 4;
    static final float REVOKED = 0.40f, REVOKED_BOSS = 0.10f;

    // True Resurrection
    static final double RISEN_REACH = 48, RISEN_NEAR = 6;

    // Another Self
    static final float FOR_GOOD = 200;
    static final int SELF_TICKS = 400, SELF_PLAYER = 100;
    private static final int SELVES_AT_ONCE = 4;
    private static final String SELF = "chaos_primogenitor_self";

    // =========================
    // Proliferate
    // =========================

    static AbilityWheel.Result proliferate(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, REACH);
        if (target != null) {
            if (OVERGROWN.containsKey(target.getUUID())) return ChaosPrimogenitor.refuse(player, "Its flesh grows already.");
            overgrow(player, target, sl);
            return AbilityWheel.Result.DONE;
        }
        return divide(player, sl) ? AbilityWheel.Result.DONE
                : ChaosPrimogenitor.refuse(player, "Nothing of yours is near that is not there twice already, and no seed finds another host. Look at an enemy to let its own flesh grow.");
    }

    /** Everything of theirs is there twice, and every seed leaps, for anyone. False: there is nothing. */
    static boolean divide(LivingEntity caster, ServerLevel sl) {
        int more = PrimogenitorTwins.divideAll(caster, sl, REACH) + PrimogenitorTwins.seedsLeap(caster, sl, REACH);
        if (more > 0) PrimogenitorFxHighest.proliferates(caster, sl, REACH);
        return more > 0;
    }

    /** Whose flesh does not stop growing: the token is this very growth. */
    private static final Map<UUID, Object> OVERGROWN = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);

    /** The flesh of that enemy does not stop growing: bark, buds, roots, slower each second, and at the end a child splits off. For anyone. */
    static void overgrow(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        Object token = new Object();
        OVERGROWN.put(target.getUUID(), token);
        PrimogenitorFxHighest.overgrows(target, sl, GROWS);
        float share = isGreatOne(target) ? GROWS_BOSS : GROWS_SHARE;
        boolean[] stopped = {false};
        Later.repeat(sl, 20, GROWS, tick -> {
            if (!target.isAlive()) return false;                                    // the child comes out of the body
            if (OVERGROWN.get(target.getUUID()) != token || target.level() != sl || !Spells.casterStillHere(caster, sl)) {
                stopped[0] = true;
                return false;
            }
            Physique.keep(target, Attributes.MOVEMENT_SPEED, Physique.id(SELF + "_grows"), -HEAVIER * (tick / 20 + 1), Operation.ADD_MULTIPLIED_TOTAL, true);
            ChaosPrimogenitor.strike(caster, target, target.getMaxHealth() * share);
            return true;
        }, () -> {
            OVERGROWN.remove(target.getUUID(), token);
            Physique.remove(target, Attributes.MOVEMENT_SPEED, Physique.id(SELF + "_grows"));
            if (!stopped[0] && target.level() == sl && Spells.casterStillHere(caster, sl)) splitsOff(caster, target, sl);
        });
    }

    private static void splitsOff(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        Vec3 beside = target.isAlive() ? Spells.freeSpotNear(target, sl, target.position(), Spells.rightOf(target), target.getBbWidth() / 2 + 1) : null;
        if (PrimogenitorChildren.born(caster, target, sl, beside == null ? target.position() : beside) != null) return;
        PrimogenitorLife.give(caster, PrimogenitorSeeds.EMPTY_FRUIT);
        Spells.tell(caster, Component.literal("There is no room for another child. Its life is yours."));
    }

    /** One of the great ones, or an ordinary creature with a boss's health. A Beyonder has that much by its Sequence, and a player is none. */
    static boolean isGreatOne(LivingEntity one) {
        return Spells.isNaturalBoss(one) || !(one instanceof Player) && Offspring.natureOf(one) == null && Spells.isBoss(one);
    }

    // =========================
    // Revoke Life
    // =========================

    static AbilityWheel.Result revokeLife(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, REACH);
        if (target == null) return ChaosPrimogenitor.refuse(player, "Look at whoever has lived long enough.");
        if (revoke(player, target, sl) == Revoked.NOT) return ChaosPrimogenitor.refuse(player, "It has no life that could be taken back.");
        return AbilityWheel.Result.DONE;
    }

    /** NOT: nothing can kill it (creative, a spectator). */
    enum Revoked { DEAD, REBORN, PARTLY, NOT }

    /** What was given is taken back, for anyone. */
    static Revoked revoke(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        if (target instanceof Player player && (player.isSpectator() || player.getAbilities().invulnerable)) return Revoked.NOT;
        if (!dies(caster, target)) {
            PrimogenitorFxHighest.revokedPartly(caster, target, sl);
            loses(caster, target, isGreatOne(target));
            return Revoked.PARTLY;
        }
        float health = target.getHealth();
        boolean alive = PrimogenitorLife.hasLife(target);
        PrimogenitorFxHighest.revokes(caster, target, sl);
        Revoked outcome = switch (NaturalDeath.die(target, caster, true)) {
            case DEAD -> Revoked.DEAD;
            case REBORN -> Revoked.REBORN;                                          // it started a whole life over
            case SPARED -> Revoked.NOT;
        };
        if (outcome == Revoked.DEAD && alive) PrimogenitorLife.give(caster, Math.round(health * PrimogenitorLife.TAKEN));
        return outcome;
    }

    /** Ordinary creatures and everyone of a weaker Sequence. Players of 9 to 5 as well, but none of the great ones. */
    static boolean dies(LivingEntity caster, LivingEntity target) {
        if (isGreatOne(target)) return false;
        int its = SequenceGap.sequenceOf(target);
        return target instanceof Player ? its > GREAT : its > SequenceGap.sequenceOf(caster);
    }

    /** A share of its health that nothing softens. It can kill an equal, a boss is left its last breath. */
    private static void loses(LivingEntity caster, LivingEntity target, boolean boss) {
        float before = target.getHealth(), loss = target.getMaxHealth() * (boss ? REVOKED_BOSS : REVOKED);
        Runnable blow = () -> CertainDamage.strike(caster, target, loss, DeathWard.snapshot(target));
        if (boss) DamageLimit.run(target, Math.max(0, before - 1), blow);
        else blow.run();
        PrimogenitorLife.taken(caster, target, before - target.getHealth());
    }

    // =========================
    // True Resurrection
    // =========================

    static AbilityWheel.Result trueResurrection(ServerPlayer player, ServerLevel sl) {
        int life = PrimogenitorLife.price(player, "true_resurrection");
        if (PrimogenitorLife.amount(player) < life) return ChaosPrimogenitor.refuse(player, "A life for a life: it takes " + life + " Life, and your blood does not count.");
        if (rise(player, Spells.aimPoint(player, sl, RISEN_REACH), sl) != null) return AbilityWheel.Result.DONE;
        return ChaosPrimogenitor.refuse(player, "No friend, pet or villager died near there in the last 10 minutes.");
    }

    /** Whoever of theirs died nearest to that spot is back, whole and as they were, for anyone. Null: nobody. */
    static LivingEntity rise(LivingEntity caster, Vec3 near, ServerLevel sl) {
        PrimogenitorRisen.Dead dead = PrimogenitorRisen.near(caster, sl, near, RISEN_NEAR);
        LivingEntity one = dead == null ? null : PrimogenitorRisen.rise(dead, sl);
        if (one == null) return null;
        PrimogenitorFxHighest.trulyRises(one, sl);
        Spells.tell(one, Component.literal(caster.getName().getString() + " has brought you back."));
        Spells.tell(caster, Component.literal(dead.name() + " is back."));
        return one;
    }

    // =========================
    // Another Self
    // =========================

    /** Someone else is awake in it for a while. */
    private record Self(LivingEntity one, LivingEntity caster, ServerLevel sl, long until) {}

    private static final Map<UUID, Self> SELVES = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);

    static AbilityWheel.Result anotherSelf(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, REACH);
        if (target == null) return ChaosPrimogenitor.refuse(player, "Look at an enemy.");
        String why = wakeAnother(player, target, sl);
        return why.isEmpty() ? AbilityWheel.Result.DONE : ChaosPrimogenitor.refuse(player, why);
    }

    /** A new person wakes up in it, for anyone. Why not, or "". */
    static String wakeAnother(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        if (SELVES.containsKey(target.getUUID())) return "Someone else is awake in it already.";
        if (staysForGood(target)) {
            if (PrimogenitorChildren.taken(caster) >= PrimogenitorChildren.room(caster)) return "You have no room for another child.";
            if (!PrimogenitorChildren.adopt(caster, (Mob) target, sl)) return "It does not wake.";
            PrimogenitorFxHighest.anotherSelf(caster, target, sl);
            return "";
        }
        int ticks = target instanceof Player ? SELF_PLAYER : Spells.isNaturalBoss(target) ? Spells.holdLength(target, SELF_TICKS) : SELF_TICKS;
        if (target instanceof Mob mob) {
            boolean served = Marionette.isMarionette(mob);
            if (served) Betrayal.turnOnOwner(mob, ticks);                           // it goes for whoever holds its strings
            else if (!Spells.isNaturalBoss(mob)) Marionette.controlInGroup(mob, caster, ticks + 20, SELF, SELVES_AT_ONCE);
            if (mob.getTarget() == caster) mob.setTarget(null);
        }
        SELVES.put(target.getUUID(), new Self(target, caster, sl, sl.getGameTime() + ticks));
        PrimogenitorFxHighest.anotherSelf(caster, target, sl);
        if (target instanceof Player player) {
            HudTimer.show(player, SELF, "Another Self", ticks, 0xD9EE7A);
            Spells.tell(player, Component.literal("Someone else has woken up in you. They cannot raise a hand against " + caster.getName().getString() + "."));
        }
        return "";
    }

    /** An ordinary creature that serves nobody. */
    static boolean staysForGood(LivingEntity target) {
        return target instanceof Mob && !Spells.isNaturalBoss(target) && Offspring.natureOf(target) == null && target.getMaxHealth() <= FOR_GOOD
                && !Marionette.isMarionette(target) && !Offspring.isOffspring(target);
    }

    static boolean isAnother(LivingEntity one) { return SELVES.containsKey(one.getUUID()); }

    /** It is itself again, and does not know what it did. */
    private static void sleeps(Self self) {
        LivingEntity one = self.one;
        if (!SELVES.remove(one.getUUID(), self)) return;
        if (one instanceof Player player) HudTimer.hide(player, SELF);
        if (one instanceof Mob mob) {
            if (SELF.equals(Marionette.groupOf(mob))) Marionette.release(mob);      // only let go: a puppet whose time runs out falls dead
            mob.setTarget(null);
            mob.setLastHurtByMob(null);
        }
        if (one.isAlive() && !one.isRemoved() && one.level() instanceof ServerLevel sl) PrimogenitorFxHighest.selfSleeps(one, sl);
    }

    private static void watch(Self self) {
        boolean over = !self.one.isAlive() || self.one.isRemoved() || self.one.level() != self.sl || self.sl.getGameTime() >= self.until || !Spells.casterStillHere(self.caster, self.sl);
        if (over) sleeps(self);
        else if (self.one instanceof Mob mob && mob.getTarget() != null && Spells.isFriend(self.caster, mob.getTarget())) mob.setTarget(null);
    }

    // =========================
    // Events
    // =========================

    @Override public void setUp() { Marionette.noStrings(SELF); }

    @Override public void serverTick(long time) {
        if (!SELVES.isEmpty()) List.copyOf(SELVES.values()).forEach(PrimogenitorValley::watch);
    }

    /** Whoever calls them mother does not strike them, nor theirs. */
    @Override public boolean attacked(LivingAttackEvent event) {
        if (SELVES.isEmpty() || !(event.getSource().getEntity() instanceof LivingEntity by)) return false;
        Self self = SELVES.get(by.getUUID());
        return self != null && by != event.getEntity() && Spells.isFriend(self.caster, event.getEntity());
    }

    @Override public void died(LivingDeathEvent event) {
        if (event.getEntity().level() instanceof ServerLevel sl) PrimogenitorRisen.writeDown(event.getEntity(), sl);
    }

    @Override public void leaves(ServerPlayer player) {
        for (Self self : List.copyOf(SELVES.values())) if (self.caster.getUUID().equals(player.getUUID())) sleeps(self);
        SELVES.remove(player.getUUID());
        OVERGROWN.remove(player.getUUID());
        Physique.remove(player, Attributes.MOVEMENT_SPEED, Physique.id(SELF + "_grows"));
    }

    @Override public void stops() {
        List.copyOf(SELVES.values()).forEach(PrimogenitorValley::sleeps);
        SELVES.clear();
        OVERGROWN.clear();
        PrimogenitorTwins.stops();
        PrimogenitorRisen.stops();
    }
}
