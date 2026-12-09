package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.bestiary;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.FallGuard;
import net.lukario.circleofinevitability.status.Glide;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The Bestiary creatures' powers (bestiary/Bestiary). Each is a Creature.Cast: it gets the creature's status, and its
 * numbers are the creature's, not the caster's, so a weak creature's power stays weak (the wiki: low Contracts fade at
 * the Demigod level). None breaks blocks or lights real fires. Timed ones keep their end time on the player and are
 * worked by tick(...), hurt(...) and fall(...), which AngelOfRedemption's events call.
 */
public final class BestiaryPowers {

    private BestiaryPowers() {}

    static final String WALL_CRAWL = "eternal_aeon_wall_crawl_until";
    static final String ELASTIC = "eternal_aeon_elastic_until";
    static final String WITHERING = "eternal_aeon_withering_until";

    // =========================
    // Status 9
    // =========================

    public static boolean echoSense(ServerPlayer player, ServerLevel sl, int status) {
        for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(16), e -> e != player && e.isAlive()))
            EntitySight.show(player, near, 200);
        Spells.sound(sl, player.position(), SoundEvents.BAT_AMBIENT, 1f, 0.6f);
        ring(sl, player.position().add(0, 1, 0), 3, ParticleTypes.NOTE, 12);
        return true;
    }

    public static boolean wallCrawl(ServerPlayer player, ServerLevel sl, int status) {
        until(player, WALL_CRAWL, 300);
        Spells.sound(sl, player.position(), SoundEvents.SPIDER_AMBIENT, 0.8f, 1.2f);
        return true;
    }

    public static boolean elasticBody(ServerPlayer player, ServerLevel sl, int status) {
        until(player, ELASTIC, 400);
        FallGuard.protect(player, 400);
        Spells.sound(sl, player.position(), SoundEvents.SLIME_SQUISH, 1f, 1f);
        return true;
    }

    // =========================
    // Status 8
    // =========================

    public static boolean nightGlide(ServerPlayer player, ServerLevel sl, int status) {
        Glide.start(player, 300, 0.9, 0.04);
        Spells.sound(sl, player.position(), SoundEvents.PHANTOM_FLAP, 1f, 0.9f);
        return true;
    }

    public static boolean selfDetonation(ServerPlayer player, ServerLevel sl, int status) {
        Vec3 at = player.position().add(0, 0.8, 0);
        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        Spells.sound(sl, at, SoundEvents.GENERIC_EXPLODE.value(), 1.2f, 1f);
        for (LivingEntity near : Spells.enemiesAround(player, sl, player.position(), 4)) {
            Spells.strike(player, near, 8f);
            Spells.push(near, player.position(), 1.0, 0.4);
        }
        Spells.strikeTrue(player, player, 1f);
        return true;
    }

    // =========================
    // Status 7
    // =========================

    public static boolean enderStep(ServerPlayer player, ServerLevel sl, int status) {
        Vec3 spot = Spells.blinkSpot(player, sl, 16);
        if (spot == null) return false;
        Vec3 from = player.position();
        sl.sendParticles(ParticleTypes.PORTAL, from.x, from.y + 1, from.z, 30, 0.3, 0.6, 0.3, 0.4);
        player.teleportTo(spot.x, spot.y, spot.z);
        sl.sendParticles(ParticleTypes.PORTAL, spot.x, spot.y + 1, spot.z, 30, 0.3, 0.6, 0.3, 0.4);
        Spells.sound(sl, spot, SoundEvents.ENDERMAN_TELEPORT, 1f, 1f);
        return true;
    }

    public static boolean blazeVolley(ServerPlayer player, ServerLevel sl, int status) {
        Vec3 look = player.getLookAngle();
        for (int i = 0; i < 3; i++) {
            Vec3 way = Spells.turned(look, (i - 1) * 4.0);
            int delay = i * 4;
            Later.run(sl, delay, () -> bolt(player, sl, way, 24, ParticleTypes.FLAME, 1.4, target -> {
                Spells.strike(player, target, 5f);
                target.igniteForSeconds(4);
            }, null));
        }
        Spells.sound(sl, player.position(), SoundEvents.BLAZE_SHOOT, 1f, 1f);
        return true;
    }

    public static boolean weepingFireball(ServerPlayer player, ServerLevel sl, int status) {
        bolt(player, sl, player.getLookAngle(), 32, ParticleTypes.LARGE_SMOKE, 1.0, target -> {}, at -> {
            sl.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 3, 1, 1, 1, 0);
            sl.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 40, 1.5, 1, 1.5, 0.05);
            Spells.sound(sl, at, SoundEvents.GENERIC_EXPLODE.value(), 1f, 0.8f);
            for (LivingEntity near : Spells.enemiesAround(player, sl, at, 3)) {
                Spells.strike(player, near, 10f);
                near.igniteForSeconds(3);
            }
        });
        Spells.sound(sl, player.position(), SoundEvents.GHAST_SHOOT, 1f, 1f);
        return true;
    }

    public static boolean hexBrew(ServerPlayer player, ServerLevel sl, int status) {
        var potions = List.of(Potions.POISON, Potions.SLOWNESS, Potions.WEAKNESS, Potions.HARMING);
        ItemStack brew = PotionContents.createItemStack(Items.SPLASH_POTION, potions.get(player.getRandom().nextInt(potions.size())));
        ThrownSplashPotion thrown = new ThrownSplashPotion(sl, player, brew);
        thrown.shootFromRotation(player, player.getXRot(), player.getYRot(), -20f, 0.75f, 0.5f);
        sl.addFreshEntity(thrown);
        Spells.sound(sl, player.position(), SoundEvents.WITCH_THROW, 1f, 1f);
        return true;
    }

    // =========================
    // Status 6
    // =========================

    public static boolean galeLeap(ServerPlayer player, ServerLevel sl, int status) {
        for (LivingEntity near : Spells.enemiesAround(player, sl, player.position(), 4)) Spells.push(near, player.position(), 1.6, 0.5);
        Vec3 look = Spells.flatLook(player);
        player.setDeltaMovement(look.x * 1.2, 1.25, look.z * 1.2);
        player.hurtMarked = true;
        FallGuard.protect(player, 100);
        sl.sendParticles(ParticleTypes.GUST_EMITTER_SMALL, player.getX(), player.getY(), player.getZ(), 1, 0, 0, 0, 0);
        Spells.sound(sl, player.position(), SoundEvents.BREEZE_JUMP, 1f, 1f);
        return true;
    }

    public static boolean fangLine(ServerPlayer player, ServerLevel sl, int status) {
        LivingEntity target = Spells.aimEnemy(player, sl, 16);
        Vec3 end = target != null ? target.position() : Spells.aimGround(player, sl, 16);
        if (end == null) return false;
        Vec3 from = player.position();
        Vec3 way = end.subtract(from).multiply(1, 0, 1);
        double length = Math.min(16, way.length());
        if (length < 1) return false;
        Vec3 step = way.normalize();
        float yaw = (float) Math.atan2(step.z, step.x);
        for (int i = 1; i <= (int) length; i++) {
            Vec3 spot = from.add(step.scale(i));
            Vec3 ground = Spells.groundNear(player, sl, spot, 3);
            if (ground == null) continue;
            sl.addFreshEntity(new EvokerFangs(sl, ground.x, ground.y, ground.z, yaw, i, player));
        }
        Spells.sound(sl, player.position(), SoundEvents.EVOKER_CAST_SPELL, 1f, 1f);
        return true;
    }

    public static boolean witheringTouch(ServerPlayer player, ServerLevel sl, int status) {
        until(player, WITHERING, 200);
        sl.sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY() + 1, player.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
        Spells.sound(sl, player.position(), SoundEvents.WITHER_SKELETON_AMBIENT, 1f, 0.8f);
        return true;
    }

    // =========================
    // Status 5 and 4
    // =========================

    public static boolean ancientCurse(ServerPlayer player, ServerLevel sl, int status) {
        LivingEntity target = Spells.aimEnemy(player, sl, 16);
        if (target == null) {
            Spells.tell(player, net.minecraft.network.chat.Component.literal("No one there to curse."));
            return false;
        }
        line(sl, player.getEyePosition(), target.getEyePosition(), ParticleTypes.BUBBLE, 0.5);
        Spells.strike(player, target, 8f);
        target.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 600, 2));
        Spells.sound(sl, target.position(), SoundEvents.ELDER_GUARDIAN_CURSE, 0.8f, 1f);
        return true;
    }

    public static boolean sonicBoom(ServerPlayer player, ServerLevel sl, int status) {
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(20));
        float damage = 10f * growth(player, status);
        for (LivingEntity hit : Spells.enemiesOnLine(player, sl, from, to, 1.2)) Spells.strikeThrough(player, hit, damage);
        line(sl, from, to, ParticleTypes.SONIC_BOOM, 1.5);
        Spells.sound(sl, player.position(), SoundEvents.WARDEN_SONIC_BOOM, 1.5f, 1f);
        return true;
    }

    /** The Warden is the one power that grows with you past its status: 15% a Sequence. */
    private static float growth(Player player, int status) {
        int past = 0;
        for (int s = status - 1; s >= 0; s--) if (Beyonder.hasSequence(player, s)) past++;
        return 1f + 0.15f * past;
    }

    // =========================
    // Timed powers (AngelOfRedemption's events)
    // =========================

    /** Every tick, for an Angel Of Redemption player: Wall Crawl climbs. */
    public static void tick(ServerPlayer player) {
        if (active(player, WALL_CRAWL) && player.horizontalCollision) {
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x, player.isShiftKeyDown() ? 0 : 0.22, motion.z);
            player.fallDistance = 0;
            player.hurtMarked = true;
        }
    }

    /** A melee hit by 'attacker': Withering Touch withers it. */
    public static void hit(LivingEntity attacker, LivingEntity target) {
        if (attacker instanceof Player player && active(player, WITHERING))
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1));
    }

    /** A fall: Elastic Body bounces instead. True if it took the fall. */
    public static boolean fall(LivingEntity entity, double distance) {
        if (!(entity instanceof Player player) || !active(player, ELASTIC) || distance < 2.5) return false;
        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x, Math.min(1.2, 0.25 + distance * 0.06), motion.z);
        player.hurtMarked = true;
        return true;
    }

    public static void clear(Player player) {
        player.getPersistentData().remove(WALL_CRAWL);
        player.getPersistentData().remove(ELASTIC);
        player.getPersistentData().remove(WITHERING);
    }

    // =========================
    // Helpers
    // =========================

    static void until(Player player, String key, int ticks) {
        player.getPersistentData().putLong(key, player.level().getGameTime() + ticks);
    }

    static boolean active(Player player, String key) {
        return player.getPersistentData().getLongOr(key, 0L) > player.level().getGameTime();
    }

    /**
     * A bolt of particles flying from the eyes along 'way' at 'speed' blocks a tick: it hits the first enemy in its
     * path (onHit) and ends there or at the first block (onEnd, may be null).
     */
    static void bolt(ServerPlayer player, ServerLevel sl, Vec3 way, double range, ParticleOptions trail, double speed,
                     java.util.function.Consumer<LivingEntity> onHit, java.util.function.Consumer<Vec3> onEnd) {
        Vec3 from = player.getEyePosition();
        Vec3 dir = way.normalize();
        Vec3 to = from.add(dir.scale(range));
        var block = sl.clip(new net.minecraft.world.level.ClipContext(from, to, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, player));
        if (block.getType() != net.minecraft.world.phys.HitResult.Type.MISS) to = block.getLocation();
        LivingEntity target = Spells.firstEnemyOnLine(player, sl, from, to, 0.5);
        Vec3 end = target != null ? target.getBoundingBox().getCenter() : to;
        double length = from.distanceTo(end);
        int ticks = Math.max(1, (int) Math.ceil(length / (speed * 2)));
        for (int t = 0; t < ticks; t++) {
            double a = (double) t / ticks, b = (double) (t + 1) / ticks;
            Vec3 p0 = from.add(end.subtract(from).scale(a)), p1 = from.add(end.subtract(from).scale(b));
            Later.run(sl, t, () -> line(sl, p0, p1, trail, 0.35));
        }
        Later.run(sl, ticks, () -> {
            if (target != null && target.isAlive()) onHit.accept(target);
            if (onEnd != null) onEnd.accept(end);
        });
    }

    static void line(ServerLevel sl, Vec3 from, Vec3 to, ParticleOptions particle, double step) {
        Vec3 way = to.subtract(from);
        int n = Math.max(1, (int) (way.length() / step));
        for (int i = 0; i <= n; i++) {
            Vec3 at = from.add(way.scale((double) i / n));
            sl.sendParticles(particle, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
    }

    static void ring(ServerLevel sl, Vec3 center, double radius, ParticleOptions particle, int count) {
        for (int i = 0; i < count; i++) {
            double a = Math.PI * 2 * i / count;
            sl.sendParticles(particle, center.x + Math.cos(a) * radius, center.y, center.z + Math.sin(a) * radius, 1, 0, 0, 0, 0);
        }
    }
}
