package net.lukario.circleofinevitability.advancing;

import net.lukario.circleofinevitability.item.BeyonderCharacteristic;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Brewing a Sequence potion: throw the Beyonder Characteristic and the ingredients of its recipe (SequencePotion) into a water
 * cauldron over a lit campfire, then use a glass bottle on it. Nothing is taken unless the whole recipe is there.
 */
@Mod.EventBusSubscriber(modid = "circle_of_inevitability")
public final class PotionBrewing {

    /** A bottle on a cauldron with a characteristic in it is ours; any other is Minecraft's own water bottle. */
    @SubscribeEvent
    public static boolean onPotionBottled(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        if (!event.getItemStack().is(Items.GLASS_BOTTLE) || event.getEntity().isSpectator()
                || !level.getBlockState(pos).is(Blocks.WATER_CAULDRON)) return false;
        List<ItemEntity> inside = inside(level, pos);
        if (inside.stream().noneMatch(item -> characteristic(item) != null)) return false;
        if (event.getEntity() instanceof ServerPlayer player) brew(player, event.getHand(), pos, inside);
        event.setCancellationResult(InteractionResult.SUCCESS);
        return true;
    }

    private static List<ItemEntity> inside(Level level, BlockPos pos) {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(pos), ItemEntity::isAlive);
    }

    private static BeyonderCharacteristic characteristic(ItemEntity item) {
        return item.getItem().get(ModDataComponents.CHARACTERISTIC.get());
    }

    private static void brew(ServerPlayer player, InteractionHand hand, BlockPos pos, List<ItemEntity> inside) {
        ServerLevel level = player.level();
        ItemEntity main = inside.stream().filter(item -> characteristic(item) != null).findFirst().orElseThrow();
        BeyonderCharacteristic what = characteristic(main);
        SequencePotion recipe = SequencePotion.find(level, what.pathway(), what.sequence());
        if (recipe == null) { say(player, "no_recipe", what.pathway(), what.sequence()); return; }
        if (!CampfireBlock.isLitCampfire(level.getBlockState(pos.below()))) { say(player, "no_fire"); return; }
        for (SequencePotion.Ingredient part : recipe.ingredients()) {
            if (part.in(inside.stream().map(ItemEntity::getItem).toList()) < part.count()) { say(player, "missing", what.pathway(), what.sequence(), recipe.ingredientList()); return; }
        }

        take(main, 1);
        for (SequencePotion.Ingredient part : recipe.ingredients()) {
            int left = part.count();
            Set<Item> had = new HashSet<>();
            for (ItemEntity item : inside) {
                if (left <= 0 || !item.isAlive() || !part.is(item.getItem()) || part.different() && !had.add(item.getItem().getItem())) continue;
                left -= take(item, part.different() ? 1 : left);
            }
        }
        LayeredCauldronBlock.lowerFillLevel(level.getBlockState(pos), level, pos);
        player.setItemInHand(hand, ItemUtils.createFilledResult(player.getItemInHand(hand), player,
                SequencePotionItem.of(what.pathway(), what.sequence()), false));
        level.sendParticles(ParticleTypes.WITCH, pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5, 30, .25, .3, .25, 0);
        level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 1, .8f);
        say(player, "brewed", what.pathway(), what.sequence());
    }

    /** Takes up to 'count' off the item in the cauldron and answers how many it took. The stack is replaced so that clients see it. */
    private static int take(ItemEntity item, int count) {
        ItemStack left = item.getItem().copy();
        int taken = Math.min(count, left.getCount());
        left.shrink(taken);
        if (left.isEmpty()) item.discard();
        else item.setItem(left);
        return taken;
    }

    private static void say(ServerPlayer player, String key, Object... args) {
        player.sendSystemMessage(Component.translatable("message.circle_of_inevitability.brewing." + key, args));
    }

    private PotionBrewing() {}
}
