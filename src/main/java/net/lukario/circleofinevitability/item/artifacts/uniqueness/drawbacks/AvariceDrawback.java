package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Valuables;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.Set;

/**
 * Avarice: the wielder is dragged toward any money lying within 'radius' blocks and cannot throw money away. From
 * decadenceFrom ordinary food feeds them half as much: only golden food (and cake) fills them properly.
 */
public final class AvariceDrawback implements UniquenessDrawback {
    public static final Set<Item> GOLDEN_FOOD = Set.of(Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.GOLDEN_CARROT);

    private final double radius, pull;
    private final int decadenceFrom;
    private final String decadenceName;

    public AvariceDrawback(double radius, double pull, int decadenceFrom, String decadenceName) {
        this.radius = radius;
        this.pull = pull;
        this.decadenceFrom = decadenceFrom;
        this.decadenceName = decadenceName;
    }

    @Override
    public Component describe() {
        return Component.literal("Avarice: you are dragged toward money on the ground and cannot throw any away; at "
                + decadenceName + " ordinary food feeds you half as much (golden food and cake still fill you).");
    }

    @Override
    public void second(Wielder w) {
        if (!UniquenessItem.active(this, w)) return;
        ServerPlayer player = w.player();
        ItemEntity gold = w.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(radius),
                        item -> item.isAlive() && Valuables.is(item.getItem()))
                .stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
        if (gold == null || player.distanceToSqr(gold) < 1.5) return;
        Vec3 way = gold.position().subtract(player.position()).multiply(1, 0, 1).normalize().scale(pull);
        player.push(way.x, .08, way.z);
        player.hurtMarked = true;
        if (player.getRandom().nextInt(4) == 0)
            player.sendOverlayMessage(Component.literal("Gold. Over there. Yours.").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
    }

    @Override
    public boolean refusesToss(Wielder w, ItemStack stack) {
        if (!Valuables.is(stack)) return false;
        w.player().sendOverlayMessage(Component.literal("Your hand will not open. It is yours.").withStyle(ChatFormatting.GOLD));
        return true;
    }

    @Override
    public void ate(Wielder w, ItemStack stack) {
        if (w.corruptionLevel() < decadenceFrom || GOLDEN_FOOD.contains(stack.getItem())) return;
        FoodProperties food = stack.get(DataComponents.FOOD);
        if (food == null) return;
        FoodData data = w.player().getFoodData();
        int lost = food.nutrition() / 2;
        data.setFoodLevel(Math.max(0, data.getFoodLevel() - lost));
        data.setSaturation(Math.max(0, data.getSaturationLevel() - food.saturation() / 2));
        if (lost > 0) w.player().sendOverlayMessage(Component.literal("Plain food. It barely fills you.").withStyle(ChatFormatting.GRAY));
    }
}
