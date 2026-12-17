package net.lukario.circleofinevitability.client.mixin;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/**
 * The layers of a living entity's renderer, so client/uniqueness/WornLook can add its own to the player renderers the
 * first time it sees each one (they are made again after a resource reload, and WornLook adds it again then).
 */
@Mixin(LivingEntityRenderer.class)
public interface WornLookLayerAccess {
    @Accessor("layers")
    List<RenderLayer<?, ?>> coi$layers();
}
