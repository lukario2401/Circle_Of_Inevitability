package net.lukario.circleofinevitability.client.mixin;

import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Which creative tab is open and how far it is scrolled, for the folded tab (client/creative/CreativeGroups). */
@Mixin(CreativeModeInventoryScreen.class)
public interface CreativeScreenAccess {
    @Accessor("selectedTab")
    static CreativeModeTab coi$selectedTab() {
        throw new AssertionError();
    }

    @Accessor("scrollOffs")
    float coi$scroll();

    @Accessor("scrollOffs")
    void coi$setScroll(float scroll);
}
