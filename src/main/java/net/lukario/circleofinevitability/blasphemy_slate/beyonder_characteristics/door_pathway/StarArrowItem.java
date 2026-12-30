package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/** An arrow that lets a power loose where it lands (Charms). It is spent then. */
public class StarArrowItem extends ArrowItem {

    public StarArrowItem(Properties properties) { super(properties); }

    @Override
    public AbstractArrow createArrow(Level level, ItemStack stack, LivingEntity owner, @Nullable ItemStack weapon) {
        // (this Forge tells nobody when an arrow lands, so it does it itself)
        AbstractArrow arrow = new Arrow(level, owner, stack.copyWithCount(1), weapon) {
            @Override
            protected void onHitEntity(EntityHitResult hit) {
                super.onHitEntity(hit);
                Charms.lands(this, hit.getLocation());
            }

            @Override
            protected void onHitBlock(BlockHitResult hit) {
                super.onHitBlock(hit);
                Charms.lands(this, hit.getLocation());
            }
        };
        Charms.loads(arrow, stack);
        return arrow;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, builder, flag);
        StarCharmItem.says(stack, builder, "tooltip.circle_of_inevitability.star_arrow.use");
    }
}
