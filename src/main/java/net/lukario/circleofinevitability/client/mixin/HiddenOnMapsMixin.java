package net.lukario.circleofinevitability.client.mixin;

import net.lukario.circleofinevitability.combat.Seclusion;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Maps stay blank where somebody has taken a place out of the world: Seclusion.unmapped(). Runs on the server, where maps are drawn. */
@Mixin(MapItem.class)
abstract class HiddenOnMapsMixin {
    @Inject(method = "update", at = @At("TAIL"), require = 0)
    private void coi$staysBlank(Level level, Entity player, MapItemSavedData data, CallbackInfo ci) {
        if (level.isClientSide() || level.dimension() != data.dimension) return;
        for (Seclusion place : Seclusion.hidden(level)) {
            if (!place.isUnmapped()) continue;
            int scale = 1 << data.scale, reach = (int) Math.ceil(place.radius() / scale);
            int x = Mth.floor((place.center().x - data.centerX) / scale) + 64, z = Mth.floor((place.center().z - data.centerZ) / scale) + 64;
            for (int i = Math.max(0, x - reach); i <= Math.min(127, x + reach); i++)
                for (int j = Math.max(0, z - reach); j <= Math.min(127, z + reach); j++)
                    if ((i - x) * (i - x) + (j - z) * (j - z) <= reach * reach && data.colors[i + j * 128] != 0) data.setColor(i, j, (byte) 0);
        }
    }
}
