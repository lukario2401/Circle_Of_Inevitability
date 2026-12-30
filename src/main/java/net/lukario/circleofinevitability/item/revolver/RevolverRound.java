package net.lukario.circleofinevitability.item.revolver;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A bullet that does more than the revolver's own damage. Implement it on the item, and add the item to the tag
 * data/circle_of_inevitability/tags/item/revolver_ammo.json. Plain bullets need no class.
 */
public interface RevolverRound {

    /**
     * The bullet stopped at 'at': in 'target' (the gun's damage was dealt already, they may be dead), or with null in a block, in
     * something that does not live, or at the end of its range.
     */
    void landed(ServerPlayer shooter, ServerLevel sl, Vec3 at, @Nullable LivingEntity target);
}
