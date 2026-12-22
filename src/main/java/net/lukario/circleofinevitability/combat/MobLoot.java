package net.lukario.circleofinevitability.combat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * What a mob would have dropped, without killing it: a tribute it pays, a purse it loses.
 *
 *   List<ItemStack> all = MobLoot.roll(mob, sl, player);       // one roll of its loot table, as if 'player' had killed it
 *   ItemStack one = MobLoot.one(mob, sl, player);              // one stack of it (EMPTY when it carries nothing)
 */
public final class MobLoot {
    private MobLoot() {}

    public static List<ItemStack> roll(Mob mob, ServerLevel sl, @Nullable LivingEntity killer) {
        List<ItemStack> out = new ArrayList<>();
        mob.getLootTable().ifPresent(table -> mob.dropFromLootTable(sl,
                killer instanceof ServerPlayer player ? sl.damageSources().playerAttack(player) : sl.damageSources().generic(),
                killer instanceof ServerPlayer, table, stack -> {
                    if (!stack.isEmpty()) out.add(stack);
                }));
        return out;
    }

    /** Rolls up to five times until something falls. */
    public static ItemStack one(Mob mob, ServerLevel sl, @Nullable LivingEntity killer) {
        for (int i = 0; i < 5; i++) {
            List<ItemStack> all = roll(mob, sl, killer);
            if (!all.isEmpty()) return all.get(mob.getRandom().nextInt(all.size()));
        }
        return ItemStack.EMPTY;
    }
}
