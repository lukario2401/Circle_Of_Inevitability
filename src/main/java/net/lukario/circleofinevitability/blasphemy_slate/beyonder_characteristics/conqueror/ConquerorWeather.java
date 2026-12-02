package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.conqueror;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Shot;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel.Result;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The Weather Warlock (Sequence 2), wheel 6 (Weather), beside the spear's Storm of War, Hailstorm and War Cyclone:
 *
 *   Lightning Tree   "colossal lightning bolts forming a silver-white divine tree that connects the sky and earth":
 *                    one trunk where you aim, a branch to every enemy around it.
 *   Meteor Shower    "They cannot form meteors directly, but can through the precise trigger of other weather":
 *                    burning stones rain on a wide area.
 *   Tidal Hurricane  "a hurricane over the sea that sweeps in towering waves": a wall of water rolls out the way you
 *                    face, carrying everyone in front of it.
 */
public final class ConquerorWeather {

    static final int WARLOCK = 2;

    // Lightning Tree
    static final int TREE_COST = 16000;
    static final double TREE_RANGE = 64, TREE_TRUNK_RADIUS = 3, TREE_REACH = 14;
    static final float TREE_TRUNK_DAMAGE = 90f, TREE_BRANCH_DAMAGE = 45f;
    static final int TREE_BRANCHES = 12;

    // Meteor Shower
    static final int METEOR_COST = 22000;
    static final double METEOR_RANGE = 64, METEOR_AREA = 10, METEOR_HEIGHT = 32, METEOR_RADIUS = 3;
    static final int METEORS = 18, METEOR_EVERY = 3;
    static final float METEOR_DAMAGE = 45f;

    // Tidal Hurricane
    static final int TIDE_COST = 18000;
    static final double TIDE_LENGTH = 28, TIDE_HALF_WIDTH = 6, TIDE_SPEED = 1.0;
    static final float TIDE_DAMAGE = 40f;
    static final int TIDE_SLOW_TICKS = 80;

    private static final SlashFx BOLT = SlashFx.line("slash/smooth").color(0xE0D8E8FF).core(0xFFFFFFFF)
            .width(0.3f).lifetime(8);
    private static final Shot METEOR = Shot.of(ConquerorLooks.METEOR.scale(1.6f)).speed(1.8).range(METEOR_HEIGHT * 1.6)
            .width(0.8).trail(Conqueror.FIREBALL_STREAK);

    private ConquerorWeather() {}

    // =========================
    // Lightning Tree
    // =========================

    static Result lightningTree(ServerPlayer player, ServerLevel sl) {
        LivingEntity aimed = Spells.aimEnemy(player, sl, TREE_RANGE);
        Vec3 root = aimed != null ? Spells.groundUnder(player, sl, aimed) : Spells.aimGround(player, sl, TREE_RANGE);
        if (root == null) {
            player.sendOverlayMessage(Component.literal("There is no ground there for the lightning."));
            return Result.REFUSED;
        }
        RandomSource random = player.getRandom();
        Vec3 crown = root.add(0, 24, 0);
        bolt(sl, root);
        jagged(sl, crown, root, random, 6, 1.2);
        for (LivingEntity hit : Spells.enemiesAround(player, sl, root, TREE_TRUNK_RADIUS)) {
            Spells.strike(player, hit, TREE_TRUNK_DAMAGE);
            hit.igniteForSeconds(4);
        }
        List<LivingEntity> branches = Spells.enemiesAround(player, sl, root, TREE_REACH);
        int n = 0;
        for (LivingEntity enemy : branches) {
            if (n >= TREE_BRANCHES) break;
            if (Spells.distanceToBody(enemy, root) <= TREE_TRUNK_RADIUS) continue;
            n++;
            Vec3 fork = root.add(0, 6 + random.nextDouble() * 8, 0);
            Vec3 to = enemy.getBoundingBox().getCenter();
            Later.run(sl, 2 + n / 3, () -> {
                if (!enemy.isAlive() || enemy.level() != sl) return;
                jagged(sl, fork, to, random, 4, 0.8);
                Spells.strike(player, enemy, TREE_BRANCH_DAMAGE);
                enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 3));     // the shock locks them up
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y, to.z, 16, 0.3, 0.4, 0.3, 0.2);
                ParticleShapes.burst(sl, ConquerorLooks.BOLT_SPARK, to, 14, 0.15, 0.4);
            });
        }
        for (int i = 0; i < 4; i++) {                        // bare branches into the empty air round the crown
            double a = random.nextDouble() * Math.PI * 2;
            jagged(sl, root.add(0, 10 + i * 3, 0), root.add(Math.cos(a) * 8, 16 + i * 2, Math.sin(a) * 8), random, 3, 0.6);
        }
        SpellFx.shockRing(sl, root.add(0, 0.1, 0), TREE_REACH, 0xC0E0E8FF, 10, 0);
        ConquerorLooks.say(sl, root, "lightning_tree", 4f, 1f);
        ParticleShapes.burst(sl, ConquerorLooks.BOLT_SPARK, root.add(0, 0.5, 0), 40, 0.2, 0.6);
        ParticleShapes.ring(sl, ConquerorLooks.BOLT_SPARK, root.add(0, 0.2, 0), 1.0, 24, 0.5);
        for (int i = 0; i < 5; i++) {                        // the tree's afterglow: the trunk flickers again
            Later.run(sl, 3 + i * 3, () -> jagged(sl, crown, root, sl.getRandom(), 6, 0.9));
        }
        return Result.DONE;
    }

    /** A crooked white line from 'from' to 'to' in 'parts' pieces, each bend up to 'bend' blocks off. */
    private static void jagged(ServerLevel sl, Vec3 from, Vec3 to, RandomSource random, int parts, double bend) {
        Vec3 last = from;
        for (int i = 1; i <= parts; i++) {
            Vec3 next = from.lerp(to, i / (double) parts);
            if (i < parts) next = next.add((random.nextDouble() - 0.5) * 2 * bend, (random.nextDouble() - 0.5) * bend,
                    (random.nextDouble() - 0.5) * 2 * bend);
            ParticleShapes.slashBetween(sl, BOLT, last, next);
            last = next;
        }
    }

    private static void bolt(ServerLevel sl, Vec3 at) {
        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(sl, EntitySpawnReason.TRIGGERED);
        if (bolt == null) return;
        bolt.snapTo(at);
        bolt.setVisualOnly(true);
        sl.addFreshEntity(bolt);
    }

    // =========================
    // Meteor Shower
    // =========================

    static Result meteorShower(ServerPlayer player, ServerLevel sl) {
        Vec3 center = Spells.aimGround(player, sl, METEOR_RANGE);
        if (center == null) {
            player.sendOverlayMessage(Component.literal("There is no ground there for the meteors."));
            return Result.REFUSED;
        }
        SpellFx.warningCircle(sl, center.add(0, 0.05, 0), METEOR_AREA, 0xA0FF5A1A, METEORS * METEOR_EVERY + 20);
        ConquerorLooks.say(sl, center, "meteor_call", 3f, 1f);
        ConquerorLooks.say(sl, player.position(), "meteor_call", 1f, 1.1f);
        for (int i = 0; i < 30; i++) {                       // the burning clouds the stones fall from
            double a = player.getRandom().nextDouble() * Math.PI * 2, r = player.getRandom().nextDouble() * METEOR_AREA;
            sl.sendParticles(i % 3 == 0 ? ParticleTypes.FLAME : ParticleTypes.LARGE_SMOKE, center.x + Math.cos(a) * r,
                    center.y + METEOR_HEIGHT - 4, center.z + Math.sin(a) * r, 3, 0.8, 0.3, 0.8, 0.01);
        }
        Vec3 slant = Spells.flatLook(player).scale(-0.35);   // they come in from behind you, over your head
        for (int i = 0; i < METEORS; i++) {
            int index = i;
            Later.run(sl, 10 + i * METEOR_EVERY, () -> {
                if (!Spells.casterStillHere(player, sl)) return;
                Vec3 land = landing(player, sl, center, index);
                if (land == null) return;
                Vec3 dir = new Vec3(-slant.x, -1, -slant.z).normalize();
                Vec3 from = land.subtract(dir.scale(METEOR_HEIGHT));
                METEOR.onEnd((at, hitBlock) -> {
                            Conqueror.fireBlast(player, sl, at, METEOR_RADIUS, METEOR_DAMAGE);
                            sl.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 6, 0.4, 0.2, 0.4, 0.1);
                            ConquerorLooks.blast(sl, at, METEOR_RADIUS, ConquerorLooks.FLAME, ConquerorLooks.EMBER);
                            ConquerorLooks.say(sl, at, "meteor_impact", 2f, 0.8f + sl.getRandom().nextFloat() * 0.4f);
                        })
                        .fire(player, sl, from, dir);
                ConquerorLooks.say(sl, land, "meteor_fall", 1.5f, 0.8f + sl.getRandom().nextFloat() * 0.4f);
            });
        }
        return Result.DONE;
    }

    /** Every other stone falls on an enemy in the area (when there is one), the rest anywhere in it. */
    private static Vec3 landing(ServerPlayer player, ServerLevel sl, Vec3 center, int index) {
        List<LivingEntity> enemies = Spells.enemiesAround(player, sl, center, METEOR_AREA);
        if (index % 2 == 0 && !enemies.isEmpty()) return enemies.get((index / 2) % enemies.size()).position();
        RandomSource random = player.getRandom();
        double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * METEOR_AREA;
        return Spells.groundAt(player, sl, center.add(Math.cos(a) * r, 4, Math.sin(a) * r));
    }

    // =========================
    // Tidal Hurricane
    // =========================

    static Result tidalHurricane(ServerPlayer player, ServerLevel sl) {
        Vec3 dir = Spells.flatLook(player);
        Vec3 start = player.position().add(dir.scale(1.5));
        ConquerorLooks.say(sl, player.position(), "hurricane", 2f, 1f);
        for (int i = 0; i < 24; i++) {                       // the hurricane winding up round you
            double a = i * Math.PI / 12;
            sl.sendParticles(ParticleTypes.CLOUD, player.getX() + Math.cos(a) * 2.5, player.getY() + 0.5 + i * 0.12,
                    player.getZ() + Math.sin(a) * 2.5, 0, -Math.sin(a), 0.1, Math.cos(a), 0.5);
        }
        wave(player, sl, start, dir, 0, new HashSet<>());
        return Result.DONE;
    }

    /** The wave, a step a tick: a wall of water across the way, carrying off whoever it reaches (once each). */
    private static void wave(ServerPlayer player, ServerLevel sl, Vec3 start, Vec3 dir, int tick, Set<UUID> hit) {
        double travelled = tick * TIDE_SPEED;
        if (travelled > TIDE_LENGTH || !Spells.casterStillHere(player, sl)) return;
        Vec3 front = start.add(dir.scale(travelled));
        Vec3 across = new Vec3(-dir.z, 0, dir.x);
        double height = 1.5 + Math.min(1.0, travelled / 8) * 2.5;          // it builds up as it goes
        for (double s = -TIDE_HALF_WIDTH; s <= TIDE_HALF_WIDTH; s += 1.0) {
            Vec3 at = front.add(across.scale(s));
            sl.sendParticles(ParticleTypes.SPLASH, at.x, at.y + height * 0.5, at.z, 6, 0.3, height * 0.3, 0.3, 0.1);
            sl.sendParticles(ParticleTypes.FALLING_WATER, at.x, at.y + height, at.z, 3, 0.3, 0.2, 0.3, 0);
            if (tick % 2 == 0) sl.sendParticles(ParticleTypes.BUBBLE_POP, at.x, at.y + 0.3, at.z, 2, 0.3, 0.2, 0.3, 0.02);
            ParticleShapes.spawn(sl, ConquerorLooks.FOAM, at.add(0, height, 0), dir.scale(0.3));
            ParticleShapes.spawn(sl, ConquerorLooks.SPRAY, at.add(0, height * 0.8, 0), dir.scale(0.4).add(0, 0.2, 0));
        }
        if (tick % 5 == 0) Spells.sound(sl, front, SoundEvents.GENERIC_SPLASH, 1.0f, 0.5f);
        for (LivingEntity enemy : Spells.enemiesAround(player, sl, front, TIDE_HALF_WIDTH + 1)) {
            Vec3 rel = enemy.position().subtract(front);
            double along = rel.dot(dir), side = rel.dot(across);
            if (along < -1.5 || along > 1.5 || Math.abs(side) > TIDE_HALF_WIDTH || rel.y > height + 1) continue;
            if (!hit.add(enemy.getUUID())) {                 // already caught: keep it carried on the crest
                Spells.push(enemy, enemy.position().subtract(dir), 0.35, 0.02);
                continue;
            }
            Spells.strike(player, enemy, TIDE_DAMAGE);
            enemy.clearFire();
            enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, TIDE_SLOW_TICKS, 1));
            Spells.push(enemy, enemy.position().subtract(dir), 1.2, 0.4);
        }
        Later.run(sl, 1, () -> wave(player, sl, start, dir, tick + 1, hit));
    }
}
