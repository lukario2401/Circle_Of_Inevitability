package net.lukario.circleofinevitability.client.accessory;

import net.lukario.circleofinevitability.item.accessory.Accessories;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/** Whether what a player wears in the accessory slots is drawn on them. Ask here before drawing any of it. */
public final class AccessoryLooks {

    private AccessoryLooks() {}

    public static boolean shown(Player wearer) {
        return !Accessories.of(wearer).isHidden(wearer != Minecraft.getInstance().player);
    }
}
