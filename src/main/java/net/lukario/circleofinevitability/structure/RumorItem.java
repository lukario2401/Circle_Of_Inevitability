package net.lukario.circleofinevitability.structure;

import net.lukario.circleofinevitability.combat.StructureFinder;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/** A folded paper with a rumor on it (Rumor). Unfolding it turns it into a map with a red cross on the nearest place it speaks of. */
public final class RumorItem extends Item {

    private static final byte SCALE = 2;

    public RumorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        if (!(user instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        ServerLevel level = player.level();
        ItemStack paper = player.getItemInHand(hand);
        Rumor rumor = Rumor.of(level, paper);
        if (rumor == null || !StructureFinder.exists(level, rumor.structures())) {
            player.sendSystemMessage(Component.translatable("message.circle_of_inevitability.rumor.wrong_world"));
            return InteractionResult.FAIL;
        }
        ItemStack taken = paper.copyWithCount(1);
        paper.consume(1, player);
        player.getCooldowns().addCooldown(taken, 60);
        player.sendOverlayMessage(Component.translatable("message.circle_of_inevitability.rumor.reading"));
        boolean free = player.hasInfiniteMaterials();
        StructureFinder.nearest(level, player.position(), rumor.structures(), found -> {
            if (player.hasDisconnected()) {
                // read again next time: nothing of the paper is lost
                if (!free) player.level().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(level, player.getX(), player.getY(), player.getZ(), taken));
                return;
            }
            if (found == null) {
                player.sendSystemMessage(Component.translatable("message.circle_of_inevitability.rumor.nothing"));
                if (!free) give(player, taken);
                return;
            }
            BlockPos at = found.at();
            ItemStack map = MapItem.create(level, at.getX(), at.getZ(), SCALE, true, true);
            MapItem.renderBiomePreviewMap(level, map);
            net.minecraft.world.level.saveddata.maps.MapItemSavedData.addTargetDecoration(map, at, "+", MapDecorationTypes.RED_X);
            map.set(DataComponents.ITEM_NAME, rumor.name());
            map.set(DataComponents.LORE, new ItemLore(List.of(rumor.text().copy().withStyle(style -> style.withItalic(true).withColor(ChatFormatting.GRAY)))));
            give(player, map);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, .8f);
            player.sendSystemMessage(rumor.text().copy().withStyle(ChatFormatting.ITALIC));
            player.sendSystemMessage(Component.translatable("message.circle_of_inevitability.rumor.found", rumor.name(), Math.round(found.distance() / 10) * 10,
                    StructureFinder.direction(player.position(), found.center())));
        });
        return InteractionResult.SUCCESS_SERVER;
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    @Override
    public void appendHoverText(ItemStack paper, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        @Nullable Identifier id = paper.get(ModDataComponents.RUMOR.get());
        if (id != null) lines.accept(Component.translatable("rumor." + id.getNamespace() + "." + id.getPath()).withStyle(ChatFormatting.GOLD));
        lines.accept(Component.translatable("tooltip.circle_of_inevitability.rumor").withStyle(ChatFormatting.GRAY));
    }
}
