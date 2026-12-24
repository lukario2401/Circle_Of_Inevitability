package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.status.Nocturnality;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * How dark it is where someone stands, 0 (full light) to 1 (pitch black), for powers that grow in the dark and
 * downsides that fear the light. Reads the light the eyes see, the sun's as it is now (night, rain). Something can
 * make an entity count as always in the dark (addOverride: The Unlit Road, Active, carries its night with it).
 *
 *   float strength = Darkness.of(player);                        // 0..1
 *   float bonus = Darkness.scale(player, 2f);                    // 0 in full light .. 2 in the dark
 *   if (Darkness.lightAt(player) >= 13) burn(player);            // bright
 */
public final class Darkness {
    private static final List<Predicate<LivingEntity>> ALWAYS_DARK = new ArrayList<>();

    private Darkness() {}

    /** From now on, whoever this accepts counts as standing in pitch black wherever they are. */
    public static void addOverride(Predicate<LivingEntity> alwaysDark) {
        ALWAYS_DARK.add(alwaysDark);
    }

    /** The light level (0..15) at the eyes, the sky's as dimmed by the time of day and the weather. */
    public static int lightAt(Entity entity) {
        return lightAt(entity.level(), BlockPos.containing(entity.getEyePosition()));
    }

    public static int lightAt(Level level, BlockPos pos) {
        return level.getMaxLocalRawBrightness(pos);
    }

    /** 0 in full light (15) .. 1 in pitch black (0 to 3 counts as pitch black). */
    public static float of(LivingEntity entity) {
        for (Predicate<LivingEntity> always : ALWAYS_DARK) if (always.test(entity)) return 1f;
        Nocturnality.Sky sky = Nocturnality.skyAt(entity.level(), entity.position(), entity);
        if (sky != null) return sky == Nocturnality.Sky.DARK ? 1f : 0f;
        return darknessOf(lightAt(entity));
    }

    /** 0 in full light .. 1 for a light of 3 or less. */
    public static float darknessOf(int light) {
        return Math.clamp((15 - light) / 12f, 0f, 1f);
    }

    /** 'max' scaled by how dark it is (0 in full light). */
    public static float scale(LivingEntity entity, float max) {
        return max * of(entity);
    }

    /** True when the sun shines on them: daytime, clear sky straight above, no rain. */
    public static boolean inSunlight(LivingEntity entity) {
        if (Nocturnality.skyAt(entity.level(), entity.position(), entity) != null) return false;
        Level level = entity.level();
        BlockPos eyes = BlockPos.containing(entity.getEyePosition());
        return level.isBrightOutside() && !level.isRainingAt(eyes) && level.canSeeSky(eyes);
    }
}
