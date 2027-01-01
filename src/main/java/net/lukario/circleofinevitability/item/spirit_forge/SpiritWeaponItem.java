package net.lukario.circleofinevitability.item.spirit_forge;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * One of the six spirit weapons. Sneak + right click wakes it or puts it to sleep; right click parries with a sword and charges with a spear.
 * What it is stands in its component (ForgedWeapon): make stacks with SpiritWeapons.make. One that has none (/give) becomes a plain Sequence 9.
 */
public class SpiritWeaponItem extends Item {
    /** Who reads the tooltips: nobody on a server, the client puts its own player here (client/spirit_forge/SpiritForgeClient). */
    public static Supplier<@Nullable Player> viewer = () -> null;

    private final WeaponType type;

    public SpiritWeaponItem(WeaponType type, Properties properties) { super(properties); this.type = type; }
    public WeaponType type() { return type; }

    /** Consumed, never a success: the arm must not swing, a swing would be an attack of the chain. */
    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (user.isSecondaryUseActive()) {
            if (user instanceof ServerPlayer player) {
                if (SpiritWeapons.awake(stack)) SpiritWeapons.sleep(player, stack, false);
                else SpiritWeapons.wake(player, stack);
            }
            return InteractionResult.CONSUME;
        }
        if (type == WeaponType.SHURIKEN) {
            if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (user instanceof ServerPlayer player) Shurikens.spread(player);
            return InteractionResult.CONSUME;
        }
        if (type == WeaponType.SPEAR) return super.use(level, user, hand);                    // the vanilla spear's charge
        if (type != WeaponType.SWORD || hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (user instanceof ServerPlayer player) SpiritWeaponHits.parry(player, stack);
        return InteractionResult.CONSUME;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        ForgedWeapon weapon = SpiritWeapons.of(stack);
        if (weapon == null) SpiritWeapons.dress(stack, new ForgedWeapon(type, 9, Quality.SOUND, java.util.Optional.empty(), Hilt.LEATHER, "", "", false));
        else if (!stack.has(net.minecraft.core.component.DataComponents.UNBREAKABLE)) SpiritWeapons.dress(stack, weapon);      // given with the component alone
        if (type == WeaponType.SHURIKEN && owner instanceof ServerPlayer player) Shurikens.reloads(player, stack);
    }

    /** A set of shurikens shows how many are left, once one is gone. */
    @Override
    public boolean isBarVisible(ItemStack stack) {
        return type == WeaponType.SHURIKEN && stack.has(net.lukario.circleofinevitability.item.ModDataComponents.QUIVER.get());
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        Quiver quiver = stack.get(net.lukario.circleofinevitability.item.ModDataComponents.QUIVER.get());
        return quiver == null ? 13 : Math.round(13f * quiver.left() / Shurikens.SIZE);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        ForgedWeapon weapon = SpiritWeapons.of(stack);
        return weapon == null ? 0xFFFFFF : SpiritForgeLook.vein(weapon.sequence());
    }

    /** Waking it changes the stack, which would make the hand put it away and take it out again. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack now, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(before, now);
    }

    /** A masterwork is called by its name. */
    @Override
    public Component getName(ItemStack stack) {
        ForgedWeapon weapon = SpiritWeapons.of(stack);
        return weapon == null || weapon.name().isEmpty() ? super.getName(stack) : Component.literal(weapon.name());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        ForgedWeapon weapon = SpiritWeapons.of(stack);
        if (weapon == null) return;
        String key = "tooltip.circle_of_inevitability.spirit_weapon.";
        Component quality = Component.translatable("quality.circle_of_inevitability." + weapon.quality().id());
        lines.accept(Component.translatable(key + "kind", quality, Component.translatable("item.circle_of_inevitability." + type.itemId()), weapon.sequence()).withStyle(ChatFormatting.AQUA));
        if (!weapon.maker().isEmpty()) lines.accept(Component.translatable(key + "maker", weapon.maker()).withStyle(ChatFormatting.GRAY));
        Tempers.describe(weapon, viewer.get()).forEach(lines);
        lines.accept(Component.translatable(key + "damage", number(SpiritWeapons.metalDamage(weapon)), number(SpiritWeapons.spiritDamage(weapon))).withStyle(ChatFormatting.GRAY));
        lines.accept(Component.translatable(key + "cost", number(weapon.tier().drainPerSecond()),
                number(weapon.tier().hitCost() * weapon.type().costShare())).withStyle(ChatFormatting.GRAY));
        lines.accept(Component.translatable(key + type.id() + ".good").withStyle(ChatFormatting.DARK_GREEN));
        lines.accept(Component.translatable(key + type.id() + ".bad").withStyle(ChatFormatting.RED));
        lines.accept(Component.translatable(key + (weapon.awake() ? "awake" : "asleep")).withStyle(ChatFormatting.DARK_GRAY));
    }

    /** 17,700 or 3.6: no more digits than it needs. */
    static String number(float value) {
        boolean whole = value >= 100 || Math.abs(value - Math.round(value)) < .05f;
        return String.format(Locale.ROOT, whole ? "%,.0f" : "%.1f", value);
    }
}
