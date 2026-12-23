package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.status.SoulPact;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * A copy of a Shadow Contract (status/SoulPact), given to both who signed. Use it to read it; sneak + use to read it
 * closely, small print and all. Whoever wrote it, the law (Justiciar) and other Chaos Mist Beyonders see the small print
 * at once. The paper is only a copy: losing or burning it changes nothing.
 */
public final class SoulContractItem extends Item {

    public SoulContractItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(SoulPact.Pact pact) {
        ItemStack stack = new ItemStack(ModItems.SOUL_CONTRACT.get());
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.put("Pact", pact.save()));
        return stack;
    }

    public static SoulPact.@Nullable Pact pactOf(ItemStack stack) {
        return SoulPact.Pact.load(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompoundOrEmpty("Pact"));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer reader)) return InteractionResult.SUCCESS;
        SoulPact.Pact pact = pactOf(player.getItemInHand(hand));
        if (pact == null) {
            say(reader, "The paper is blank.", ChatFormatting.GRAY);
            return InteractionResult.SUCCESS;
        }
        boolean closely = player.isShiftKeyDown() || pact.maker().equals(player.getUUID()) || ChaosMistPathwayShadows.readsTwists(player);
        boolean holds = SoulPact.of(player).stream().anyMatch(open -> open.id().equals(pact.id()));
        say(reader, "Between " + pact.makerName() + " and " + pact.signerName() + ". " + pact.honest(), ChatFormatting.WHITE);
        if (closely) say(reader, pact.twist() == SoulPact.Twist.NONE ? "You read it twice. It is honest."
                : "In the small print: " + pact.twist().words, ChatFormatting.GOLD);
        if (!holds) say(reader, "It no longer binds anyone.", ChatFormatting.GRAY);
        level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, player.getSoundSource(), 0.8f, 0.9f);
        return InteractionResult.SUCCESS;
    }

    private static void say(ServerPlayer reader, String text, ChatFormatting style) {
        reader.sendSystemMessage(Component.literal(text).withStyle(style));
    }
}
