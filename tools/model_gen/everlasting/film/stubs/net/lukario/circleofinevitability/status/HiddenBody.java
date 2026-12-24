package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.combat.Later;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Nobody is hidden in a film; scenes.py leaves out a body when the shot says so. */
public final class HiddenBody {
    public static void hide(LivingEntity entity, int ticks) { film.Film.hides(entity, ticks); }
    public static boolean isHidden(Entity entity) { return false; }
    public static void show(LivingEntity entity) {}
}
