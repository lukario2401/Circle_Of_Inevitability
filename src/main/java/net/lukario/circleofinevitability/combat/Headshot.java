package net.lukario.circleofinevitability.combat;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Head hits, for any weapon or ability that lands at a point. One line does it all (more damage, sparks, a ding for the shooter):
 *
 *   Shot.of(DAGGER).onHit((target, at) -> Spells.strike(player, target, Headshot.damage(player, target, at, 12f, 1.5f)))
 *
 * or piece by piece:
 *
 *   if (Headshot.isHead(target, at)) { ... }                       // you know the point it was hit at
 *   if (Headshot.isHead(target, from, direction)) { ... }          // you only know the line (a Ray, a look): its first point on them
 *   Headshot.show(player, sl, at);                                 // only the sparks and the ding
 *
 * The head is a band round the eyes up to the top of the body, so it fits every creature, a crouching player and any size.
 * The revolver uses it (item/revolver/RevolverItem). The guide: docs/SPELL_KIT.md
 */
public final class Headshot {

    /** How far below the eyes the head still goes, as a part of the body's height. */
    public static final double BELOW_EYES = 0.125;

    private static final java.util.List<java.util.function.Predicate<LivingEntity>> NO_HEAD = new java.util.ArrayList<>();

    private Headshot() {}

    /** Once, in a static block: while it says true a shot in the head of this one is a shot like any other. */
    public static void addNoHead(java.util.function.Predicate<LivingEntity> rule) { NO_HEAD.add(rule); }

    /** True if 'at' is on the target's head, or over it. */
    public static boolean isHead(LivingEntity target, Vec3 at) {
        for (var rule : NO_HEAD) if (rule.test(target)) return false;
        return at.y >= target.getEyeY() - target.getBbHeight() * BELOW_EYES;
    }

    /** True if a line from 'from' along 'direction' meets the target's head first. False if it misses them. */
    public static boolean isHead(LivingEntity target, Vec3 from, Vec3 direction) {
        Vec3 far = from.add(direction.normalize().scale(from.distanceTo(target.getEyePosition()) + target.getBbHeight() + target.getBbWidth()));
        return target.getBoundingBox().clip(from, far).map(at -> isHead(target, at)).orElse(false);
    }

    /** 'damage', or 'multiplier' times as much for a hit in the head, which is then also shown. Call it once for each hit, before it lands. */
    public static float damage(LivingEntity shooter, LivingEntity target, Vec3 at, float damage, float multiplier) {
        if (!isHead(target, at)) return damage;
        if (target.level() instanceof ServerLevel sl) show(shooter, sl, at);
        return damage * multiplier;
    }

    /** Sparks at the head, for everyone, and a ding only the shooter hears. */
    public static void show(LivingEntity shooter, ServerLevel sl, Vec3 at) {
        sl.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 12, 0.15, 0.15, 0.15, 0.3);
        if (shooter instanceof ServerPlayer player)
            player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.ARROW_HIT_PLAYER),
                    SoundSource.PLAYERS, player.getX(), player.getEyeY(), player.getZ(), 0.6f, 1.4f, sl.getRandom().nextLong()));
    }
}
