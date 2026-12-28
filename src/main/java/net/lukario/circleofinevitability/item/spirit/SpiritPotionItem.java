package net.lukario.circleofinevitability.item.spirit;

import net.lukario.circleofinevitability.effects.ModEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** Drink it: Spiritual Surge at this tier for {@link SpiritBoost#POTION_SECONDS}. */
public class SpiritPotionItem extends Item {
    private final int tier;

    public SpiritPotionItem(int tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity drinker) {
        if (!level.isClientSide()) {
            drinker.addEffect(new MobEffectInstance(ModEffects.SPIRITUAL_SURGE.getHolder().orElseThrow(),
                    SpiritBoost.POTION_SECONDS * 20, tier - 1, false, false, true));
        }
        return super.finishUsingItem(stack, level, drinker);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.circle_of_inevitability.spirit_potion",
                Component.translatable("enchantment.level." + tier));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable("tooltip.circle_of_inevitability.spirit_potion",
                SpiritTotemItem.number(SpiritBoost.of(SpiritBoost.POTION_MULTIPLIERS, tier)),
                String.format("%d:%02d", SpiritBoost.POTION_SECONDS / 60, SpiritBoost.POTION_SECONDS % 60))
                .withStyle(ChatFormatting.AQUA));
    }
}
