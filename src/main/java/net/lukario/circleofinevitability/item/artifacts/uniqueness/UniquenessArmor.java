package net.lukario.circleofinevitability.item.artifacts.uniqueness;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;

/**
 * The armour a uniqueness lends while it is held or carried (Uniqueness.armorWhile): checked every tick on the server,
 * applied once as a transient modifier with the uniqueness's own id (so two copies never stack) and removed the tick
 * the condition stops.
 */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID,
        bus = net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus.FORGE)
public final class UniquenessArmor {
    private UniquenessArmor() {}

    /** The modifier's id for this uniqueness (one per uniqueness, shared by armour and toughness). */
    public static Identifier id(Uniqueness uniqueness) {
        return Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, uniqueness.id() + "_carried_armor");
    }

    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) apply(player);
    }

    /** Gives or takes away every uniqueness's carried armour for this player, as things stand now. */
    public static void apply(ServerPlayer player) {
        for (Uniqueness uniqueness : Uniqueness.all()) {
            if (uniqueness.carryArmorWhere() == null) continue;
            boolean holds = player.isAlive() && switch (uniqueness.carryArmorWhere()) {
                case HANDS -> inHand(player, uniqueness.item());
                case INVENTORY -> anywhere(player, uniqueness.item());
            };
            set(player, Attributes.ARMOR, id(uniqueness), holds ? uniqueness.carryArmor() : 0);
            set(player, Attributes.ARMOR_TOUGHNESS, id(uniqueness), holds ? uniqueness.carryToughness() : 0);
        }
    }

    /** True if it is in the main hand or the off hand. */
    public static boolean inHand(Player player, Item item) {
        return player.getMainHandItem().is(item) || player.getOffhandItem().is(item);
    }

    /** True if it is anywhere on the player: hands, worn, or in the inventory. */
    public static boolean anywhere(Player player, Item item) {
        for (EquipmentSlot slot : EquipmentSlot.values()) if (player.getItemBySlot(slot).is(item)) return true;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(item)) return true;
        }
        return false;
    }

    private static void set(Player player, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                            Identifier id, float amount) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        AttributeModifier current = instance.getModifier(id);
        if (amount <= 0) {
            if (current != null) instance.removeModifier(id);
            return;
        }
        if (current == null || current.amount() != amount)
            instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
    }
}
