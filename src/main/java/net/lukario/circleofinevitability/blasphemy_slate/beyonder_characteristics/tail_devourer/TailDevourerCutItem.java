package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.status.Traits;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/** A cut of a creature (Cuts): an ingredient that says what a dish of it would do. */
public class TailDevourerCutItem extends Item {

    public TailDevourerCutItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        String id = Cuts.idOf(stack);
        return id.isEmpty() ? super.getName(stack) : Component.translatable("item.circle_of_inevitability.tail_devourer_cut.of", Cuts.nameOf(id));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, builder, flag);
        Tastes.Taste taste = Cuts.tasteOf(stack);
        if (taste != null) {
            line(builder, taste.gift(), ChatFormatting.GREEN);
            line(builder, taste.aftertaste(), ChatFormatting.RED);
        }
        String dishes = Signatures.dishesWith(Cuts.idOf(stack));
        if (!dishes.isEmpty()) builder.accept(Component.translatable("tooltip.circle_of_inevitability.tail_devourer_cut.for", dishes).withStyle(ChatFormatting.GOLD));
        builder.accept(Component.translatable("tooltip.circle_of_inevitability.tail_devourer_cut").withStyle(ChatFormatting.GRAY));
    }

    static void line(Consumer<Component> builder, Traits.Trait trait, ChatFormatting colour) {
        if (trait != null && !trait.text.isEmpty()) builder.accept(Component.literal(trait.text).withStyle(colour));
    }
}
