package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.status.Disarm;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.NoPush;
import net.lukario.circleofinevitability.status.Rot;
import net.lukario.circleofinevitability.status.Unbound;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Key 5 of the Second Law Pathway, first half: Rot Away and Dissolve (Sequence 5, Child of Decay). For any caster:
 * startRotting, comeApart, gather.
 */
final class SecondLawRotting implements SecondLawPart {

    static final int ROT_AWAY_COST = 3500, DISSOLVE_COST = 3000;

    // Rot Away: ROT_DAMAGE after the first second, ROT_WORSE more after each one that follows
    static final double ROT_RANGE = 24, ROT_BURST = 5;
    static final int ROT_SECONDS = 10, ROT_DROPS_AT = 5;
    static final float ROT_DAMAGE = 4f, ROT_WORSE = 1f, ROT_GAIN = 20f;
    /** It cannot pick up what fell from its hand for this long (ticks). */
    static final int ROT_EMPTY_HANDS = 40;

    // Dissolve: as small as this (blocks) the cloud fits through any gap, and it infects whoever is this near to it
    static final int DISSOLVE_TICKS = 120;
    static final double CLOUD_SIZE = 0.25, CLOUD_TOUCH = 1;
    static final float CLOUD_FIRE = 2f;
    /** How fast a mob drifts after its target (blocks a tick). A player flies. */
    static final double CLOUD_SPEED = 0.35;
    /** How far a cloud that ends in a gap looks for room to be a person again. */
    private static final double CLOUD_ROOM = 8;
    private static final int CLOUD_EVERY = 4;

    private static final Identifier CLOUD_ID = Physique.id("second_law_dissolve");
    private static final String CLOUD_TIMER = "second_law_dissolve";
    private static final int RGB = 0xB7C23A;

    /** One creature that rots alive, and how many seconds of it have passed. */
    private static final class Rotting {
        final LivingEntity caster, target;
        final ServerLevel level;
        int ticks, seconds;

        Rotting(LivingEntity caster, LivingEntity target, ServerLevel level) {
            this.caster = caster;
            this.target = target;
            this.level = level;
        }
    }

    /** 'flies': the flight was lent by this. */
    private record Cloud(LivingEntity who, ServerLevel level, long until, boolean flies) {}

    /** By target, and by caster. */
    private static final Map<UUID, Rotting> ROTTING = new HashMap<>();
    private static final Map<UUID, Cloud> CLOUDS = new HashMap<>();

    @Override public void setUp() {
        Root.addImmunity((entity, restriction) -> isDissolved(entity));
        Freeze.addImmunity(SecondLawRotting::isDissolved);
        NoPush.addRule(SecondLawRotting::isDissolved);
    }

    // =========================
    // Rot Away
    // =========================

    static AbilityWheel.Result rotAway(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, ROT_RANGE);
        if (target == null) return SecondLaw.refuse(player, "Look at the enemy who is to rot.");
        if (!startRotting(player, target, sl)) return SecondLaw.refuse(player, "It is rotting already.");
        return AbilityWheel.Result.DONE;
    }

    /** False if it is rotting already. */
    static boolean startRotting(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        if (ROTTING.containsKey(target.getUUID())) return false;
        ROTTING.put(target.getUUID(), new Rotting(caster, target, sl));
        SecondLawFxHigher.rotAway(sl, caster, target, ROT_SECONDS * 20);
        return true;
    }

    /** Everything Rot Away still had to do to this creature lands now. False if it is not rotting. */
    static boolean finishNow(LivingEntity target) {
        Rotting rotting = ROTTING.get(target.getUUID());
        if (rotting == null) return false;
        pass(rotting, ROT_SECONDS - rotting.seconds);
        return true;
    }

    private static void tickRotting(Rotting rotting) {
        LivingEntity target = rotting.target;
        if (!target.isAlive() || target.isRemoved() || target.level() != rotting.level || !Spells.casterStillHere(rotting.caster, rotting.level)) {
            stopRotting(rotting);
            return;
        }
        if (++rotting.ticks % 20 == 0) pass(rotting, 1);
    }

    /** So many seconds of it at once. */
    static void pass(LivingEntity target, int seconds) {
        Rotting rotting = ROTTING.get(target.getUUID());
        if (rotting != null) pass(rotting, seconds);
    }

    private static void pass(Rotting rotting, int seconds) {
        LivingEntity target = rotting.target;
        float damage = 0;
        boolean held = rotting.seconds < ROT_DROPS_AT;
        for (int i = 0; i < seconds; i++) damage += ROT_DAMAGE + ROT_WORSE * rotting.seconds++;
        if (held && rotting.seconds >= ROT_DROPS_AT && Disarm.apply(target, ROT_EMPTY_HANDS) > 0) SecondLawFxHigher.rotAwayDrop(rotting.level, target);
        Rot.add(target, rotting.caster, ROT_GAIN * seconds / ROT_SECONDS);
        if (target.isAlive()) Spells.strike(rotting.caster, target, damage * SecondLaw.growth(rotting.caster, SecondLaw.CHILD_OF_DECAY));
        if (rotting.seconds >= ROT_SECONDS || !target.isAlive()) stopRotting(rotting);          // a body that died has burst already: died
    }

    private static void stopRotting(Rotting rotting) {
        if (ROTTING.remove(rotting.target.getUUID(), rotting)) SecondLawFxHigher.rotAwayEnd(rotting.level, rotting.target, false);
    }

    /** Whatever killed it while it rotted: the body bursts. */
    @Override public void died(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        Cloud cloud = CLOUDS.get(dead.getUUID());
        if (cloud != null) end(cloud, false);
        Rotting rotting = ROTTING.remove(dead.getUUID());
        if (rotting == null) return;
        SecondLawFxHigher.rotAwayEnd(rotting.level, dead, true);
        Cases.infectAround(rotting.caster, rotting.level, dead.position(), ROT_BURST, true);
    }

    // =========================
    // Dissolve
    // =========================

    static boolean isDissolved(LivingEntity entity) {
        return !CLOUDS.isEmpty() && !entity.level().isClientSide() && CLOUDS.containsKey(entity.getUUID());
    }

    static AbilityWheel.Result dissolve(ServerPlayer player, ServerLevel sl) {
        if (isDissolved(player)) {
            gather(player);
            return AbilityWheel.Result.FREE;
        }
        comeApart(player, sl);
        return AbilityWheel.Result.DONE;
    }

    /** It is a cloud from now on: nothing holds it, blows do nothing, and it is small enough for any gap. */
    static void comeApart(LivingEntity caster, ServerLevel sl) {
        if (isDissolved(caster)) return;
        Unbound.free(caster, 0, true);
        Freeze.thaw(caster);
        caster.stopRiding();
        boolean flies = caster instanceof Player player && !Flight.has(player);
        CLOUDS.put(caster.getUUID(), new Cloud(caster, sl, sl.getGameTime() + DISSOLVE_TICKS, flies));
        SecondLawFxHigher.dissolve(sl, caster, DISSOLVE_TICKS);     // before it shrinks: the look starts from the whole body
        if (caster instanceof Player player) {
            if (flies) Flight.grant(player, DISSOLVE_TICKS + 20);
            HudTimer.show(player, CLOUD_TIMER, "Dissolved", DISSOLVE_TICKS, RGB);
        }
        double height = caster.getDimensions(Pose.STANDING).height();
        Physique.keep(caster, Attributes.SCALE, CLOUD_ID, CLOUD_SIZE / height - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, height > CLOUD_SIZE);
        caster.refreshDimensions();
    }

    /** It is itself again, where it is or at the nearest spot with room for it. */
    static void gather(LivingEntity caster) {
        Cloud cloud = CLOUDS.get(caster.getUUID());
        if (cloud != null) end(cloud, true);
    }

    private static void end(Cloud cloud, boolean standsUp) {
        LivingEntity who = cloud.who;
        CLOUDS.remove(who.getUUID());
        Physique.remove(who, Attributes.SCALE, CLOUD_ID);
        if (who instanceof Player player) {
            if (cloud.flies) Flight.end(player);
            HudTimer.hide(player, CLOUD_TIMER);
        }
        who.resetFallDistance();
        if (standsUp && who.level() instanceof ServerLevel sl) findRoom(who, sl);
        SecondLawFxHigher.dissolveEnd(cloud.level, who);
    }

    private static void findRoom(LivingEntity who, ServerLevel sl) {
        who.setPose(Pose.STANDING);
        who.refreshDimensions();
        if (Teleport.fits(who, sl, who.position())) return;
        Vec3 spot = Teleport.standNear(who, sl, who.position(), CLOUD_ROOM);
        if (spot != null) who.teleportTo(spot.x, spot.y, spot.z);
    }

    private static void tickCloud(Cloud cloud) {
        LivingEntity who = cloud.who;
        if (!who.isAlive() || who.isRemoved()) {
            end(cloud, false);
            return;
        }
        if (who.level() != cloud.level || cloud.level.getGameTime() >= cloud.until) {
            gather(who);
            return;
        }
        who.resetFallDistance();
        if (who instanceof Mob mob) drift(mob);
        if (who.tickCount % CLOUD_EVERY != 0) return;
        SecondLawFxHigher.dissolveDrifts(cloud.level, who);
        for (LivingEntity one : cloud.level.getEntitiesOfClass(LivingEntity.class, who.getBoundingBox().inflate(CLOUD_TOUCH))) Cases.infect(one, who, true);
    }

    /** A mob has no wings to steer: it drifts into whom it fights. */
    private static void drift(Mob mob) {
        LivingEntity target = mob.getTarget();
        Vec3 way = target == null ? mob.getLookAngle() : target.getBoundingBox().getCenter().subtract(mob.position());
        mob.setDeltaMovement(way.lengthSqr() < 1 ? Vec3.ZERO : way.normalize().scale(CLOUD_SPEED));
        mob.hurtMarked = true;
    }

    /** Blows pass through a cloud, and it has no hand to strike with. Only fire (and the void) reaches it. */
    @Override public boolean attacked(LivingAttackEvent event) {
        if (CLOUDS.isEmpty()) return false;
        LivingEntity victim = event.getEntity();
        if (isDissolved(victim)) return !event.getSource().is(DamageTypeTags.IS_FIRE) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        return event.getSource().getEntity() instanceof LivingEntity striker && isDissolved(striker)
                && Spells.isMelee(event.getSource(), victim) && !Spells.isSpellHit(victim);
    }

    @Override public void hurt(LivingHurtEvent event) {
        if (isDissolved(event.getEntity()) && event.getSource().is(DamageTypeTags.IS_FIRE)) event.setAmount(event.getAmount() * CLOUD_FIRE);
    }

    // =========================
    // Moments
    // =========================

    @Override public void serverTick(long time) {
        for (Rotting rotting : List.copyOf(ROTTING.values())) tickRotting(rotting);
        for (Cloud cloud : List.copyOf(CLOUDS.values())) tickCloud(cloud);
    }

    @Override public void clearState(Player player) {
        gather(player);
        Rotting rotting = ROTTING.get(player.getUUID());
        if (rotting != null) stopRotting(rotting);
        Physique.remove(player, Attributes.SCALE, CLOUD_ID);
    }

    @Override public void leaves(ServerPlayer player) {
        clearState(player);
    }

    @Override public void stops() {
        for (Cloud cloud : List.copyOf(CLOUDS.values())) end(cloud, true);
        ROTTING.clear();
    }
}
