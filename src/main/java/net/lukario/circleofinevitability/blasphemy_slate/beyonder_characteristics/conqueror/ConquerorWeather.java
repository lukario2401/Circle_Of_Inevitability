package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.conqueror;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Shot;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel.Result;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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

    private static final int TREE_SILVER = 0xE0D8E4FF;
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
        trunk(sl, crown, root, 10);
        ConquerorLooks.cloud(sl, crown, TREE_REACH * 1.8, 50, 0xFFB8C0D8, 3f);
        Spells.sound(sl, root, SoundEvents.LIGHTNING_BOLT_IMPACT, 3f, .8f);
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
                ConquerorLooks.boltBetween(sl, fork, to, TREE_SILVER, 8);
                Spells.strike(player, enemy, TREE_BRANCH_DAMAGE);
                enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 3));     // the shock locks them up
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y, to.z, 16, 0.3, 0.4, 0.3, 0.2);
                ParticleShapes.burst(sl, ConquerorLooks.BOLT_SPARK, to, 14, 0.15, 0.4);
            });
        }
        for (int i = 0; i < 4; i++) {                        // bare branches into the empty air round the crown
            double a = random.nextDouble() * Math.PI * 2;
            ConquerorLooks.boltBetween(sl, root.add(0, 10 + i * 3, 0), root.add(Math.cos(a) * 8, 16 + i * 2, Math.sin(a) * 8), TREE_SILVER, 10);
        }
        SpellFx.shockRing(sl, root.add(0, 0.1, 0), TREE_REACH, 0xC0E0E8FF, 10, 0);
        ConquerorLooks.say(sl, root, "lightning_tree", 4f, 1f);
        ParticleShapes.burst(sl, ConquerorLooks.BOLT_SPARK, root.add(0, 0.5, 0), 40, 0.2, 0.6);
        ParticleShapes.ring(sl, ConquerorLooks.BOLT_SPARK, root.add(0, 0.2, 0), 1.0, 24, 0.5);
        for (int i = 0; i < 5; i++) {                        // the tree's afterglow: the trunk flickers again
            Later.run(sl, 3 + i * 3, () -> trunk(sl, crown, root, 4));
        }
        return Result.DONE;
    }

    /** The tree's trunk: a great bolt from the crown to the root, a wide silver one round a white-hot core. */
    private static void trunk(ServerLevel sl, Vec3 crown, Vec3 root, int ticks) {
        float h = (float) (crown.y - root.y) / 3f;
        float yaw = sl.getRandom().nextFloat() * 360f;
        ParticleShapes.model(sl, ConquerorLooks.WAR_BOLT.scale(h * 0.55f, h, h * 0.55f).color(TREE_SILVER).lifetime(ticks).fade(0, 4),
                root, yaw, 0f, 0f);
        ParticleShapes.model(sl, ConquerorLooks.WAR_BOLT.scale(h * 0.3f, h, h * 0.3f).lifetime(ticks).fade(0, 4),
                root, yaw + 40f, 0f, 0f);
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
        Vec3 slant = Spells.flatLook(player).scale(-0.35);   // they come in from behind you, over your head
        Vec3 sky = center.add(slant.scale(METEOR_HEIGHT * 0.95)).add(0, METEOR_HEIGHT * 0.95, 0);
        int showerTicks = 30 + METEORS * METEOR_EVERY;      // the burning clouds the stones fall from
        ConquerorLooks.cloud(sl, sky, METEOR_AREA * 2.6, showerTicks, 0xFFFF7A3A, 2f);
        ConquerorLooks.cloud(sl, sky.add(0, 1.5, 0), METEOR_AREA * 2.0, showerTicks, 0xFF4A2A26, -1.5f);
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
        ConquerorLooks.whirlwind(sl, player.position(), 5f, 30, 0xFFB0D0E8, 0xFF5080A8);   // the hurricane round you
        float yaw = Spells.yawOf(dir);
        int rolls = (int) Math.ceil(TIDE_LENGTH / TIDE_SPEED);
        crest(sl, start, yaw, rolls, 1f, 0);                 // the great wave
        crest(sl, start.subtract(dir.scale(2)), yaw, rolls, 0.7f, 5);   // and a second one behind it
        wave(player, sl, start, dir, 0, new HashSet<>());
        return Result.DONE;
    }

    /**
     * A wave model rolling TIDE_LENGTH forward from 'start' over 'ticks' ticks, as wide as the tide and towering higher
     * as it goes; 'size' scales it, 'delay' holds it back a little (a second wave behind the first).
     */
    private static void crest(ServerLevel sl, Vec3 start, float yaw, int ticks, float size, int delay) {
        float w = (float) (TIDE_HALF_WIDTH * 2 + 1) * size, h = 4.5f * size;
        float reach = (float) TIDE_LENGTH;
        ModelFx wave = ConquerorLooks.WAVE.scale(w, h, 3.5f * size).color(0xF0D8F0FF).lifetime(ticks + 10).fade(0, 10)
                .key(0, ModelFx.pose().scale(0.3f).alpha(0f))
                .key(8, ModelFx.pose().scale(1f).alpha(1f).forward(reach * 8 / ticks), ModelFx.Ease.OUT_BACK)
                .key(ticks, ModelFx.pose().forward(reach), ModelFx.Ease.LINEAR)
                .key(ticks + 10, ModelFx.pose().forward(reach + 2f).scale(0.6f).alpha(0f), ModelFx.Ease.IN);
        if (delay <= 0) ParticleShapes.model(sl, wave, start, yaw, 0f, 0f);
        else Later.run(sl, delay, () -> ParticleShapes.model(sl, wave, start, yaw, 0f, 0f));
    }

    /** The wave, a step a tick: a wall of water across the way, carrying off whoever it reaches (once each). */
    private static void wave(ServerPlayer player, ServerLevel sl, Vec3 start, Vec3 dir, int tick, Set<UUID> hit) {
        double travelled = tick * TIDE_SPEED;
        if (travelled > TIDE_LENGTH || !Spells.casterStillHere(player, sl)) return;
        Vec3 front = start.add(dir.scale(travelled));
        Vec3 across = new Vec3(-dir.z, 0, dir.x);
        double height = 1.5 + Math.min(1.0, travelled / 8) * 2.5;          // it builds up as it goes
        if (tick % 2 == 0) {                                 // foam where the wave meets the ground; the wave is a model
            for (double s = -TIDE_HALF_WIDTH; s <= TIDE_HALF_WIDTH; s += 2.0) {
                Vec3 at = front.add(across.scale(s));
                ParticleShapes.spawn(sl, ConquerorLooks.FOAM, at.add(0, 0.3, 0), dir.scale(0.2));
                if (tick % 4 == 0) ParticleShapes.spawn(sl, ConquerorLooks.SPRAY, at.add(0, height, 0), dir.scale(0.4).add(0, 0.2, 0));
            }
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
