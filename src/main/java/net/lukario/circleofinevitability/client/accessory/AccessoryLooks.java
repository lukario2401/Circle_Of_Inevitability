package net.lukario.circleofinevitability.client.accessory;

import net.lukario.circleofinevitability.item.accessory.Accessories;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/** Whether you want to see what this player wears in the accessory slots: two choices, for yourself and for others. Ask here before drawing any of it. */
public final class AccessoryLooks {

    private AccessoryLooks() {}

    public static boolean shown(Player wearer) {
        Player you = Minecraft.getInstance().player;
        return you == null || !Accessories.of(you).isHidden(wearer != you);
    }
}
