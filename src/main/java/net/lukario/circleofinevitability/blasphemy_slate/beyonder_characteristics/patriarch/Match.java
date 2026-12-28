package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Silence;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * Make a Match: somebody falls in love with something, or somebody does with something, and it need not be a person on either side.
 * A new one is one line in ALL (its name, what it says, its length, what it does every tick), a model "match_<id>" and an icon
 * "match_<id>" (tools/model_gen/patriarch_icons.py). It appears in the list by itself. What it does to blows is in PatriarchHighestEvents.
 */
record Match(String id, String name, String description, int ticks, boolean friendly, Tick tick) {

    interface Tick {
        /** Every tick while it lasts; 'age' counts from 0. */
        void run(Running match, ServerLevel sl, int age);
    }

    static final class Running {
        final Match match;
        final LivingEntity caster, who;
        LivingEntity other;
        final long from, until;
        Vec3 spot;

        Running(Match match, LivingEntity caster, LivingEntity who, LivingEntity other, long from, long until) {
            this.match = match;
            this.caster = caster;
            this.who = who;
            this.other = other;
            this.from = from;
            this.until = until;
            this.spot = who.position();
        }
    }

    static final List<Running> RUNNING = new ArrayList<>();

    static final List<Match> ALL = List.of(
            new Match("somebody", "Somebody else", "They stand by each other: what hurts one hurts the other for half. Cast on one, then on the other.", 300, true,
                    (m, sl, age) -> {
                        if (m.other == null || age % 10 != 0) return;
                        for (LivingEntity one : List.of(m.who, m.other))
                            if (one instanceof Mob mob && (mob.getTarget() == m.who || mob.getTarget() == m.other)) mob.setTarget(null);
                    }),
            new Match("killing", "Killing", "It strikes whatever is nearest and cannot stop, half again as strong.", 300, false, (m, sl, age) -> {
                if (age % 20 != 0 || !(m.who instanceof Mob mob)) return;
                LivingEntity near = Spells.nearest(sl.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(12),
                        one -> one != mob && one.isAlive() && one.isPickable()), mob);
                if (near != null) net.lukario.circleofinevitability.status.Taunt.apply(mob, near, 25);
            }),
            new Match("death", "Death", "An enemy: nothing heals it, it loses 2% a second, and death comes early. A friend: nothing kills them for 10 seconds.", 300, false,
                    (m, sl, age) -> {
                        boolean friend = Spells.isFriend(m.caster, m.who);
                        if (friend) {
                            if (age == 0) DeathWard.arm(m.who, 200, 0.05f, (saved, source, level) -> {});
                            return;
                        }
                        NoHeal.apply(m.who, 2);
                        if (age % 20 != 0) return;
                        m.who.invulnerableTime = 0;
                        Spells.strikeTrue(m.caster, m.who, m.who.getMaxHealth() * (Spells.isBoss(m.who) ? 0.003f : 0.02f));
                        float below = m.who instanceof Player ? 0.1f : 0.2f;
                        if (!Spells.isBoss(m.who) && m.who.isAlive() && m.who.getHealth() < m.who.getMaxHealth() * below) Spells.execute(m.caster, m.who);
                    }),
            new Match("silence", "Silence", "It makes no sound for 10 seconds, and casts nothing.", 200, false, (m, sl, age) -> {
                if (age == 0) Silence.apply(m.who, 200);
            }),
            new Match("ground", "The ground", "It will not leave the spot it stands on.", 300, false, (m, sl, age) -> {
                if (m.who.position().multiply(1, 0, 1).distanceToSqr(m.spot.multiply(1, 0, 1)) < 0.25 || Spells.cannotBeMoved(m.who)) return;
                m.who.teleportTo(m.spot.x, m.who.getY(), m.spot.z);
                m.who.setDeltaMovement(0, m.who.getDeltaMovement().y, 0);
            }),
            new Match("sky", "The sky", "It rises, slowly, 20 blocks. Then the sky loses interest.", 300, false, (m, sl, age) -> {
                if (Spells.cannotBeMoved(m.who)) return;
                if (m.who.getY() - m.spot.y < 20) {
                    m.who.setDeltaMovement(m.who.getDeltaMovement().multiply(0.6, 0, 0.6).add(0, 0.12, 0));
                    m.who.hurtMarked = true;
                    m.who.fallDistance = 0;
                }
            }),
            new Match("fire", "Fire", "It goes and stands in the nearest flame, and lights one if there is none.", 300, false, (m, sl, age) -> {
                if (age % 20 != 0) return;
                BlockPos at = m.who.blockPosition(), flame = null;
                for (BlockPos pos : BlockPos.withinManhattan(at, 8, 3, 8))
                    if (sl.getBlockState(pos).is(Blocks.FIRE) || sl.getBlockState(pos).is(Blocks.LAVA)) { flame = pos.immutable(); break; }
                if (flame == null) {
                    if (sl.getBlockState(at).isAir() && Blocks.FIRE.defaultBlockState().canSurvive(sl, at)) sl.setBlockAndUpdate(at, Blocks.FIRE.defaultBlockState());
                    m.who.setRemainingFireTicks(80);
                } else if (m.who instanceof Mob mob) mob.getNavigation().moveTo(flame.getX() + 0.5, flame.getY(), flame.getZ() + 0.5, 1.0);
                else Spells.pull(m.who, Vec3.atBottomCenterOf(flame), 0.2, 0);
            }),
            new Match("victory", "Victory", "A friend: every blow that lands heals them for 2 and makes the next a tenth stronger, up to double.", 300, true, (m, sl, age) -> {}),
            new Match("lightning", "Lightning", "Lightning loves it: it visits every 2 seconds, for 20 damage.", 300, false, (m, sl, age) -> {
                if (age % 40 != 0) return;
                LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(sl, EntitySpawnReason.MOB_SUMMONED);
                if (bolt != null) {
                    bolt.snapTo(m.who.getX(), m.who.getY(), m.who.getZ());
                    bolt.setVisualOnly(true);
                    sl.addFreshEntity(bolt);
                }
                m.who.invulnerableTime = 0;
                Spells.strike(m.caster, m.who, 20f);
            }),
            new Match("arrows", "Arrows", "Every shot within 32 blocks flies to it, whoever it was meant for.", 300, false, (m, sl, age) -> {
                Vec3 heart = m.who.position().add(0, m.who.getBbHeight() * 0.6, 0);
                for (Projectile shot : sl.getEntitiesOfClass(Projectile.class, m.who.getBoundingBox().inflate(32),
                        shot -> shot.getDeltaMovement().lengthSqr() > 0.04)) {
                    if (shot.getOwner() == m.who) continue;
                    double speed = shot.getDeltaMovement().length();
                    shot.setDeltaMovement(heart.subtract(shot.position()).normalize().scale(speed));
                    shot.hurtMarked = true;
                }
            }),
            new Match("weight", "Weight", "It is three times as heavy: slow, no jumping, and every fall hurts.", 300, false, (m, sl, age) -> {
                m.who.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 5, 2, false, false));
                if (m.who.getDeltaMovement().y > 0.08 && !Spells.cannotBeMoved(m.who)) {
                    m.who.setDeltaMovement(m.who.getDeltaMovement().multiply(1, 0.2, 1));
                    m.who.hurtMarked = true;
                }
            }),
            new Match("distance", "Distance", "Nobody can get closer than 5 blocks to it.", 300, true, (m, sl, age) -> {
                for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, m.who.getBoundingBox().inflate(5),
                        one -> one != m.who && one != m.caster && one.isAlive() && one.distanceToSqr(m.who) < 25)) {
                    Vec3 away = one.position().subtract(m.who.position()).multiply(1, 0, 1);
                    away = away.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : away.normalize();
                    Spells.push(one, one.position().subtract(away), 0.45, 0.05);
                }
            }),
            new Match("luck", "Luck", "Of two chances it always gets the better one, for a minute.", 1200, true, (m, sl, age) -> {}));

    static Match of(String id) {
        return ALL.stream().filter(one -> one.id.equals(id)).findFirst().orElse(ALL.get(0));
    }

    static boolean has(LivingEntity who, String id) {
        return running(who, id) != null;
    }

    static Running running(LivingEntity who, String id) {
        for (Running one : RUNNING) if (one.match.id.equals(id) && (one.who == who || one.other == who)) return one;
        return null;
    }

    /** Fifteen seconds (players 6, bosses 5) unless it says otherwise; a friend keeps all of it. */
    int ticksFor(LivingEntity caster, LivingEntity who) {
        if (Spells.isFriend(caster, who)) return ticks;
        return who instanceof Player ? Math.min(ticks, 120) : Spells.isBoss(who) ? Math.min(ticks, 100) : ticks;
    }

    /** Starts it on 'who' (and, for Somebody else, waits for the other). */
    static Running start(Match match, LivingEntity caster, LivingEntity who, LivingEntity other, int ticks) {
        if (!(who.level() instanceof ServerLevel sl)) return null;
        RUNNING.removeIf(one -> one.who == who && one.match == match);
        Running running = new Running(match, caster, who, other, sl.getGameTime(), sl.getGameTime() + ticks);
        RUNNING.add(running);
        PatriarchFx.on(sl, "match_" + match.id, who, 1.15, 40);
        if (other != null) PatriarchFx.on(sl, "match_" + match.id, other, 1.15, 40);
        return running;
    }

    static void tickAll() {
        for (Running one : List.copyOf(RUNNING)) {
            if (!(one.who.level() instanceof ServerLevel sl) || one.who.isRemoved() || !one.who.isAlive() || sl.getGameTime() >= one.until
                    || one.other != null && (!one.other.isAlive() || one.other.isRemoved())) {
                RUNNING.remove(one);
                continue;
            }
            int age = (int) (sl.getGameTime() - one.from);
            one.match.tick.run(one, sl, age);
            if (age > 0 && age % 40 == 0) PatriarchFx.on(sl, "match_" + one.match.id, one.who, 1.15, 40);
        }
    }

    static void forget(LivingEntity one) {
        RUNNING.removeIf(match -> match.who == one || match.other == one);
    }
}
