package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.OnlyInMode;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

/**
 * Déjà Vu (in mode 'mode', -1: any): the wielder has lived this moment before. Each thing they finish eating or
 * drinking has a 'chance' (Wielder.roll, less from the inventory) to happen twice: a second one of it is taken from
 * their inventory for nothing; and if they have no second one, the first gives them nothing (its food is taken back).
 */
public final class DejaVuDrawback implements UniquenessDrawback, OnlyInMode.Bound {
    private final int mode;
    private final float chance;

    public DejaVuDrawback(int mode, float chance) {
        this.mode = mode;
        this.chance = chance;
    }

    @Override
    public boolean appliesAt(int level) { return OnlyInMode.at(level, mode); }

    @Override
    public int mode() { return mode; }

    @Override
    public Component describe() {
        return Component.literal("Déjà Vu: " + (mode < 0 ? "you" : "in the Process you") + " have lived every moment before. What you eat or drink has a "
                + Math.round(chance * 100) + "% chance to happen twice: a second one is used up for nothing, or, if you have none, the first does you no good.");
    }

    @Override
    public void ate(Wielder w, ItemStack stack) {
        if (stack.isEmpty() || !w.roll(chance)) return;
        var player = w.player();
        var inventory = player.getInventory();
        boolean twice = false;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack other = inventory.getItem(slot);
            if (!other.isEmpty() && ItemStack.isSameItemSameComponents(other, stack)) {
                other.shrink(1);
                twice = true;
                break;
            }
        }
        if (!twice) {
            FoodProperties food = stack.get(DataComponents.FOOD);
            if (food == null) return;
            FoodData data = player.getFoodData();
            data.setFoodLevel(Math.max(0, data.getFoodLevel() - food.nutrition()));
            data.setSaturation(Math.max(0, data.getSaturationLevel() - food.saturation()));
        }
        w.level().sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 1.5, player.getZ(), 10, .3, .3, .3, .02);
        w.hear(SoundEvents.AMETHYST_BLOCK_CHIME, .7f, .7f);
        player.sendOverlayMessage(Component.literal(twice ? "You have done this before. It costs you twice." : "You have done this before. It gives you nothing.")
                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
        w.reveal(this);
    }
}
