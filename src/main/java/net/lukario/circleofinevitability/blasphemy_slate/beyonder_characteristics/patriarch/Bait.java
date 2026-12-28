package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * Something thrown out to be wanted: a coin, a crust, or a real thing out of your hand. A real thing lies there as an item nobody can
 * pick up by walking over it; whoever gives in to it takes it, and after 30 seconds it is an ordinary item again.
 */
public final class Bait {

    private static final int LIFE = 600;
    private static final List<Bait> ALL = new ArrayList<>();
    private static int next;

    final UUID owner;
    final Desire desire;
    /** The real thing, or empty for a coin or a crust. */
    final ItemStack stack;
    private final ServerLevel level;
    private final ItemEntity item;
    private final Vec3 spot;
    private final long until;
    private final String tag = "patriarch_bait_" + next++;

    private Bait(ServerPlayer owner, ServerLevel level, Desire desire, ItemStack stack, Vec3 spot) {
        this.owner = owner.getUUID();
        this.level = level;
        this.desire = desire;
        this.stack = stack;
        this.spot = spot;
        this.until = level.getGameTime() + LIFE;
        if (stack.isEmpty()) {
            item = null;
            String model = desire == Desire.GLUTTONY ? "crust" : "coin_flat";
            ParticleShapes.model(level, PatriarchModels.of(model).glow().lifetime(LIFE).tag(tag), spot.add(0, 0.05, 0), level.getRandom().nextFloat() * 360, 0f, 0f);
        } else {
            item = new ItemEntity(level, spot.x, spot.y + 0.1, spot.z, stack.copy(), 0, 0, 0);
            item.setPickUpDelay(LIFE + 20);          // runs out by itself, even if the chunk unloads meanwhile
            level.addFreshEntity(item);
            Debts.lost(this.owner, item.getUUID(), stack, level);
        }
        net.lukario.circleofinevitability.combat.Spells.sound(level, spot, desire == Desire.GREED ? net.lukario.circleofinevitability.sounds.ModSounds.patriarch("coin") : SoundEvents.ITEM_FRAME_ADD_ITEM, 1f, 1.4f);
    }

    static Bait throwOut(ServerPlayer owner, ServerLevel level, Desire desire, ItemStack stack, Vec3 spot) {
        Bait bait = new Bait(owner, level, desire, stack, spot);
        ALL.add(bait);
        return bait;
    }

    Vec3 at() {
        return item != null && !item.isRemoved() ? item.position() : spot;
    }

    static Bait nearest(LivingEntity victim, Desire desire) {
        Bait best = null;
        for (Bait bait : ALL) {
            if (bait.desire != desire || bait.level != victim.level() || bait.owner.equals(victim.getUUID())) continue;
            double far = bait.at().distanceToSqr(victim.position());
            if (far <= 16 * 16 && (best == null || far < best.at().distanceToSqr(victim.position()))) best = bait;
        }
        return best;
    }

    /** Greed: it is in their pocket now. */
    void takenBy(LivingEntity taker, ServerLevel sl) {
        Debts.carriesOff(taker, owner, stack, sl);
        remove();
    }

    /** Gluttony: it eats what was thrown, with whatever that does to it. */
    void eatenBy(LivingEntity eater, ServerLevel sl) {
        if (!stack.isEmpty()) {
            Consumable food = stack.get(DataComponents.CONSUMABLE);
            if (food != null) food.onConsume(sl, eater, stack.copyWithCount(1));
        }
        net.lukario.circleofinevitability.combat.Spells.sound(sl, eater.position(), SoundEvents.GENERIC_EAT.value(), 1f, 1f);
        remove();
    }

    private void remove() {
        ALL.remove(this);
        if (item != null) {
            ItemStack lying = item.getItem().copy();      // others like it may have rolled into it
            lying.shrink(stack.getCount());
            if (lying.isEmpty()) item.discard();
            else {
                item.setItem(lying);
                item.setDefaultPickUpDelay();
            }
        } else ParticleShapes.clearModels(level, spot, tag);
    }

    /** Over: a real thing can be picked up again. */
    private void over() {
        ALL.remove(this);
        if (item != null && !item.isRemoved()) {
            item.setNoPickUpDelay();
        } else if (item == null) ParticleShapes.clearModels(level, spot, tag);
    }

    static void tick() {
        for (Bait bait : List.copyOf(ALL)) {
            if (bait.level.getGameTime() >= bait.until || bait.item != null && bait.item.isRemoved()) {
                bait.over();
                continue;
            }
            // a player who walks over it has given in
            for (ServerPlayer player : bait.level.players()) {
                if (player.getUUID().equals(bait.owner) || player.isSpectator() || player.distanceToSqr(bait.at()) > 1.5 || Craving.of(player, bait.desire) <= 0) continue;
                if (bait.desire == Desire.GREED) {
                    if (!bait.stack.isEmpty()) player.getInventory().add(bait.stack.copy());
                    bait.takenBy(player, bait.level);
                } else bait.eatenBy(player, bait.level);
                Craving.giveIn(player, bait.desire);
                break;
            }
        }
    }

    static void stops() {
        for (Bait bait : List.copyOf(ALL)) bait.over();
    }

    /** What a thing of real value is worth as Greed: an ingot 50, an emerald or diamond 70, netherite 100, anything else 0. */
    static int value(ItemStack stack) {
        if (stack.is(Items.NETHERITE_INGOT) || stack.is(Items.NETHERITE_SCRAP) || stack.is(Items.NETHERITE_BLOCK)) return 100;
        if (stack.is(Items.EMERALD) || stack.is(Items.DIAMOND) || stack.is(Items.EMERALD_BLOCK) || stack.is(Items.DIAMOND_BLOCK)) return 70;
        if (stack.is(Items.IRON_INGOT) || stack.is(Items.GOLD_INGOT) || stack.is(Items.COPPER_INGOT) || stack.is(Items.GOLD_BLOCK) || stack.is(Items.IRON_BLOCK)) return 50;
        return 0;
    }
}
