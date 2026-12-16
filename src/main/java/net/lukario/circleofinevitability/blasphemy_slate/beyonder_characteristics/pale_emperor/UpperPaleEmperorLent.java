package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * What the Death Uniqueness's servant borrows from the Pale Emperor (item/artifacts/death/ServantAbilitiesUpper):
 * the few package-private pieces it needs, unchanged. Nothing here changes how the Pathway itself plays.
 */
public final class UpperPaleEmperorLent {

    private UpperPaleEmperorLent() {}

    /** The tag a Feather Seal leaves on its target: at dead color the Pale Emperor's own Pallor listener claims it. */
    public static final String FEATHER_HOLD = PaleEmperorSovereign.FEATHER_HOLD;

    /** A Death Knight standing up for 'owner' (Door to the Underworld, King of the Dead). Null if it could not. */
    public static Mob deathKnight(LivingEntity owner, ServerLevel sl, Vec3 feet, float yaw, int ticks) {
        return PaleEmperorUnderworld.deathKnight(owner, sl, feet, yaw, ticks);
    }

    /**
     * Makes sure the Pale Emperor's rules are in (its static block registers them): the servant's Feather Seal relies
     * on the Pathway's own Pallor listener to claim a sealed target at dead color.
     */
    public static void wake() {
        if (PaleEmperor.SPIRITS == null) throw new IllegalStateException("Pale Emperor wheels missing");
    }

    /** The Feathered Serpent's size at Undying (4). */
    public static double serpentSize() {
        return PaleEmperorBody.SERPENT_SIZE;
    }
}
