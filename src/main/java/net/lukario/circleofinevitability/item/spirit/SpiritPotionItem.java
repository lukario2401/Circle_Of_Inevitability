package net.lukario.circleofinevitability.item.spirit;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Consumer;

/** Drink it: its effect at this tier for its seconds (the potions themselves are listed in {@link SpiritBoost}). */
public class SpiritPotionItem extends Item {
    private final String id;
    private final int tier;
    private final RegistryObject<MobEffect> effect;
    private final float[] multipliers;
    private final int seconds;

    /** id: the lang keys item. and tooltip.circle_of_inevitability.id (given the tier; the multiplier and the time). */
    public SpiritPotionItem(String id, int tier, RegistryObject<MobEffect> effect, float[] multipliers, int seconds, Properties properties) {
        super(properties);
        this.id = id;
        this.tier = tier;
        this.effect = effect;
        this.multipliers = multipliers;
        this.seconds = seconds;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity drinker) {
        if (!level.isClientSide()) {
            drinker.addEffect(new MobEffectInstance(effect.getHolder().orElseThrow(),
                    seconds * 20, tier - 1, false, false, true));
        }
        return super.finishUsingItem(stack, level, drinker);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.circle_of_inevitability." + id,
                Component.translatable("enchantment.level." + tier));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable("tooltip.circle_of_inevitability." + id,
                SpiritTotemItem.number(SpiritBoost.of(multipliers, tier)),
                String.format("%d:%02d", seconds / 60, seconds % 60))
                .withStyle(ChatFormatting.AQUA));
    }
}
