package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** What is left where a child was born, and what a seed becomes in the ground. Eaten as it is, it gives 20 Life to whoever holds any. */
public class PrimogenitorNestItem extends Item {

    public PrimogenitorNestItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        ItemStack left = super.finishUsingItem(stack, level, eater);
        if (level instanceof ServerLevel && ChaosPrimogenitor.isPrimogenitor(eater, ChaosPrimogenitor.SPELLMASTER)) PrimogenitorLife.give(eater, Herbs.NEST_LIFE);
        return left;
    }
}
