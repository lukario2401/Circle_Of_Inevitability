package net.lukario.circleofinevitability.client.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The recipe book of the inventory: it opens where the accessory panel is, so only one shows (client/accessory/AccessoryPanel). */
@Mixin(AbstractRecipeBookScreen.class)
public interface RecipeBookAccess {
    @Accessor("recipeBookComponent")
    RecipeBookComponent<?> coi$recipeBook();
}
