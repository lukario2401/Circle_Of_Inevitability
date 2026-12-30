package net.lukario.circleofinevitability.client.revolver;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

/** What a revolver shot looks like, on every client that sees the shooter (network/CRevolverShotPacket). */
public final class RevolverFx {

    private RevolverFx() {}

    /** The gun in 'hand' went off; its bullet flew to 'end' and stopped there in someone (hitEntity), in a block, or at its range. 'round' is the bullet's item. */
    public static void fired(LivingEntity shooter, InteractionHand hand, Vec3 end, int tier, boolean hitEntity, Item round) {
        shooter.level().addParticle(ParticleTypes.CRIT, end.x, end.y, end.z, 0, 0.1, 0);
    }

    /** The trigger was pulled on an empty cylinder with no bullets left to load. */
    public static void dry(LivingEntity shooter, InteractionHand hand) {}
}
