package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Case;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Cases;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Disarm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Key 2, Glutton (Sequence 8): teeth. Bite heals, feeds, lends a taste and seals every theft.
 * Rules and numbers: docs/pathways/tail_devourer/TAIL_DEVOURER.md.
 */
final class TailDevourerGlutton implements TailDevourerPart {

    static final int BITE_COST = 40;
    static final int CRUNCH_COST = 60;
    static final int PLATE_COST = 90;
    static final int BINGE_COST = 70;
    static final int BELCH_COST = 60;

    /** How far teeth and fists reach from where one stands; a leap comes on top of it. */
    static final double ARM = 2.5;

    // Bite
    static final double BITE_LEAP = 3;
    static final float BITE = 6, BITE_HEALS = 0.5f, BITE_FOOD = 3;
    static final int TASTE_TICKS = 600;

    // Crunch
    static final int CRUNCH_TICKS = 160;
    static final double CRUNCH_ARMOUR = 1 / 3d;
    /** As hard as obsidian. */
    static final float CRUNCH_HARDNESS = 50;
    private static final Identifier CRUNCHED = Physique.id("tail_devourer_crunched");

    // Finish the Plate: under this share of its health
    static final float PLATE = 0.25f, PLATE_PLAYER = 0.15f, PLATE_BOSS = 0.04f;
    private static final int GONE_AFTER = 4;

    // Binge
    static final int BINGE_THINGS = 8, BINGE_EVERY = 7, BINGE_TICKS = 60;
    static final float BINGE_HEARTS = 12;
    static final int BINGE_LASTS = 1200;
    private static final Identifier BINGED_HEARTS = Physique.id("tail_devourer_binge");
    /** Too good, too strange or too useful in the kitchen to be stuffed down with the rest. */
    private static final Set<Item> SPARED = Set.of(Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.GOLDEN_CARROT, Items.CHORUS_FRUIT, Items.HONEY_BOTTLE, Items.SUSPICIOUS_STEW);

    // Belch
    static final double BELCH_RANGE = 6, BELCH_ANGLE = 40;
    static final float BELCH = 4, BELCH_FOUL = 2;
    static final int FOUL_MOST = 5, FOUL_TICKS = 1200, SICK_TICKS = 100;
    private static final double BELCH_PUSH = 1.1, BELCH_LIFT = 0.35;

    /** What a foul thing does to those who are belched at. */
    record Foul(Holder<MobEffect> effect, int ticks, int amplifier) {}

    /** One line makes another food foul. */
    static final Map<Item, Foul> FOULS = Map.of(
            Items.ROTTEN_FLESH, new Foul(MobEffects.WEAKNESS, 100, 0),
            Items.SPIDER_EYE, new Foul(MobEffects.POISON, 80, 0),
            Items.FERMENTED_SPIDER_EYE, new Foul(MobEffects.POISON, 100, 0),
            Items.POISONOUS_POTATO, new Foul(MobEffects.POISON, 80, 0),
            Items.PUFFERFISH, new Foul(MobEffects.POISON, 100, 1),
            Items.CHICKEN, new Foul(MobEffects.HUNGER, 200, 0));

    private record Eaten(Item item, long at) {}

    private record Softened(LivingEntity one, Identifier id, long until) {}

    private record Binged(ServerPlayer player, float hearts, long until) {}

    private static final Map<UUID, Deque<Eaten>> FOUL_EATEN = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    private static final List<Softened> SOFTENED = new ArrayList<>();
    private static final Map<UUID, Binged> BINGED = PlayerMap.untilLogout();

    // =========================
    // Getting close (keys 1 and 2)
    // =========================

    /** The enemy looked at that a leap of so many blocks brings within reach of teeth, or null. Who is held cannot leap. */
    static @Nullable LivingEntity prey(LivingEntity caster, ServerLevel sl, double leap) {
        return Spells.aimEnemy(caster, sl, TailDevourer.reach(caster, ARM + (Root.has(caster, RootRestriction.MOVE) ? 0 : leap)));
    }

    /** A lunge at it, unless it stands right there already. */
    static void closeIn(LivingEntity caster, LivingEntity target, double leap) {
        Vec3 way = target.position().subtract(caster.position()).multiply(1, 0, 1);
        double gap = Math.min(TailDevourer.reach(caster, leap), way.length() - (caster.getBbWidth() + target.getBbWidth()) / 2 - 0.6);
        if (gap <= 0.3 || Root.has(caster, RootRestriction.MOVE) || Spells.cannotBeMoved(caster)) return;
        caster.setDeltaMovement(way.normalize().scale(Math.min(1.6, 0.25 + gap * 0.27)).add(0, 0.18, 0));
        caster.hurtMarked = true;
    }

    // =========================
    // Bite
    // =========================

    static AbilityWheel.Result bite(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = prey(player, sl, BITE_LEAP);
        if (target == null) return TailDevourer.refuse(player, "Nobody is close enough to bite.");
        closeIn(player, target, BITE_LEAP);
        bite(player, target, sl);
        return AbilityWheel.Result.DONE;
    }

    /** One bite: half of what it takes comes back as health, with food and the taste. False: the teeth found nothing (a shield, a ward). */
    static boolean bite(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        TailDevourerFx.bite(caster, target, sl);
        float before = lifeOf(target);
        Spells.strike(caster, target, BITE * TailDevourer.might(caster, TailDevourer.GLUTTON));
        float taken = before - (target.isAlive() ? lifeOf(target) : 0);
        if (taken <= 0) return false;
        Healing.apply(caster, taken * BITE_HEALS);
        TailDevourerHunger.feed(caster, BITE_FOOD);
        bitten(caster, target, sl);
        return true;
    }

    private static float lifeOf(LivingEntity one) {
        return one.getHealth() + one.getAbsorptionAmount();
    }

    /** Teeth closed on it: lends its taste, takes a Deprived ability for good (TailDevourerDepriver). Every bite of the Pathway tells this. */
    static void bitten(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        Tastes.lend(caster, target, TASTE_TICKS);
        TailDevourerGourmet.tasted(caster, target, sl);
        if (TailDevourer.sequenceOf(caster) > TailDevourer.SEA_MONSTER) catchFrom(caster, target);
        TailDevourerDepriver.bitten(caster, target, sl);
    }

    /** Whoever bites a sick body has it too (Second Law's Strains), until nothing foreign lives in them any more. */
    private static void catchFrom(LivingEntity caster, LivingEntity sick) {
        for (Case one : List.copyOf(Cases.of(sick))) Cases.infect(caster, one.owner(), true);
    }

    // =========================
    // Crunch
    // =========================

    static AbilityWheel.Result crunch(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = prey(player, sl, BITE_LEAP);
        if (target == null) return crunchBlock(player, sl);
        if (!crunch(player, target, sl)) return TailDevourer.refuse(player, "It holds nothing, and wears nothing to bite through.");
        return AbilityWheel.Result.DONE;
    }

    /** It lets go of what it holds, and its armour counts for a third less. False: it has neither. */
    static boolean crunch(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        boolean holds = !target.getMainHandItem().isEmpty() || !target.getOffhandItem().isEmpty();
        if (!holds && target.getArmorValue() <= 0) return false;
        closeIn(caster, target, BITE_LEAP);
        TailDevourerFx.crunch(caster, target, sl);
        if (holds) Disarm.apply(target, Spells.holdLength(target, CRUNCH_TICKS / 2));
        soften(target, CRUNCHED, CRUNCH_ARMOUR, CRUNCH_TICKS);
        return true;
    }

    /** Its armour counts for this share less, for a while. Another 'id' comes on top of it. */
    static void soften(LivingEntity target, Identifier id, double share, int ticks) {
        long until = target.level().getGameTime() + ticks;
        SOFTENED.removeIf(one -> one.one == target && one.id.equals(id));
        SOFTENED.add(new Softened(target, id, until));
        Physique.keep(target, Attributes.ARMOR, id, -share, Operation.ADD_MULTIPLIED_TOTAL, true);
    }

    private static AbilityWheel.Result crunchBlock(ServerPlayer player, ServerLevel sl) {
        if (!(player.pick(TailDevourer.reach(player, ARM + 2), 1, false) instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK)
            return TailDevourer.refuse(player, "There is nothing there to bite.");
        BlockPos pos = hit.getBlockPos();
        float hardness = sl.getBlockState(pos).getDestroySpeed(sl, pos);
        if (hardness < 0 || hardness > CRUNCH_HARDNESS) return TailDevourer.refuse(player, "That would cost you your teeth.");
        if (!mayBreak(player, sl, pos)) return TailDevourer.refuse(player, "You may not bite that.");
        TailDevourerFx.crunchBlock(player, sl, pos);
        sl.destroyBlock(pos, true, player);
        return AbilityWheel.Result.DONE;
    }

    /** As if they broke it by hand: spawn protection, adventure mode and other mods' claims count. */
    private static boolean mayBreak(ServerPlayer player, ServerLevel sl, BlockPos pos) {
        return sl.mayInteract(player, pos) && !player.blockActionRestricted(sl, pos, player.gameMode.getGameModeForPlayer())
                && ForgeHooks.onBlockBreakEvent(sl, player.gameMode.getGameModeForPlayer(), player, pos) != -1;
    }

    // =========================
    // Finish the Plate
    // =========================

    static AbilityWheel.Result finishThePlate(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = prey(player, sl, BITE_LEAP);
        if (target == null) return TailDevourer.refuse(player, "There is nothing on your plate.");
        if (SequenceGap.stronger(target, player)) return TailDevourer.refuse(player, "It is stronger than you. It would eat its way out.");
        if (!isDone(target)) return TailDevourer.refuse(player, "Not yet. It has to be under " + Math.round(shareOf(target) * 100) + "% of its health.");
        closeIn(player, target, BITE_LEAP);
        finish(player, target, sl);
        return AbilityWheel.Result.DONE;
    }

    /** Below this share of its health it is a meal. */
    static float shareOf(LivingEntity target) {
        return target instanceof Player ? PLATE_PLAYER : Spells.isBoss(target) ? PLATE_BOSS : PLATE;
    }

    static boolean isDone(LivingEntity target) {
        return target.getHealth() < target.getMaxHealth() * shareOf(target);
    }

    /** Eaten whole. From Sequence 7 it always leaves a cut. */
    static void finish(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        TailDevourerFx.finishThePlate(caster, target, sl);
        bitten(caster, target, sl);
        Spells.execute(caster, target);
        TailDevourerHunger.fill(caster);
        if (target.isAlive()) return;
        if (TailDevourer.sequenceOf(caster) <= TailDevourer.GOURMET) Cuts.drop(sl, target, 1);
        if (target instanceof Mob mob && !Spells.isBoss(mob)) Later.run(sl, GONE_AFTER, () -> {            // nothing is left lying there
            if (mob.isDeadOrDying()) mob.discard();
        });
    }

    // =========================
    // Binge
    // =========================

    static AbilityWheel.Result binge(ServerPlayer player, ServerLevel sl) {
        if (nextBite(player) < 0) return TailDevourer.refuse(player, "There is nothing to eat in your bag.");
        TailDevourerFx.binge(player, sl, BINGE_TICKS);
        Later.times(sl, 0, BINGE_EVERY, BINGE_THINGS, i -> {
            if (Spells.casterStillHere(player, sl)) stuffDown(player, sl);
        });
        return AbilityWheel.Result.DONE;
    }

    /** The slot of the next thing to eat: the bag first, then the belt. -1: nothing. */
    private static int nextBite(Player player) {
        Inventory bag = player.getInventory();
        int size = Inventory.INVENTORY_SIZE, belt = Inventory.getSelectionSize();
        for (int i = 0; i < size; i++) {
            int slot = (i + belt) % size;
            ItemStack stack = bag.getItem(slot);
            if (stack.has(DataComponents.FOOD) && !SPARED.contains(stack.getItem()) && !Dishes.isDish(stack) && Cuts.tasteOf(stack) == null) return slot;
        }
        return -1;
    }

    /** One thing goes down whole. It counts as eaten for everything that asks (a tainted steak is still tainted). */
    static void stuffDown(ServerPlayer player, ServerLevel sl) {
        int slot = nextBite(player);
        if (slot < 0) return;
        ItemStack stack = player.getInventory().getItem(slot), one = stack.copyWithCount(1);
        FoodProperties food = one.get(DataComponents.FOOD);
        var remainder = one.get(DataComponents.USE_REMAINDER);
        if (!player.hasInfiniteMaterials()) stack.shrink(1);
        // from Sequence 4 plain food fills nobody, but it still makes hearts
        int room = !TailDevourerHunger.plainFoodFills(player) ? 0 : 20 - player.getFoodData().getFoodLevel();
        if (room > 0) player.getFoodData().eat(food);
        fatten(player, food.nutrition() - room);
        ForgeEventFactory.onItemUseFinish(player, one, 0, ItemStack.EMPTY);
        if (remainder != null) player.getInventory().placeItemBackInInventory(remainder.convertInto().create());
    }

    /** What does not fit becomes extra hearts: half a heart a point. */
    private static void fatten(ServerPlayer player, float points) {
        if (points <= 0) return;
        Binged had = BINGED.get(player.getUUID());
        float hearts = Math.min(BINGE_HEARTS, (had == null ? 0 : had.hearts) + points);
        float more = hearts - (had == null ? 0 : had.hearts);
        BINGED.put(player.getUUID(), new Binged(player, hearts, player.level().getGameTime() + BINGE_LASTS));
        Physique.keep(player, Attributes.MAX_ABSORPTION, BINGED_HEARTS, hearts, Operation.ADD_VALUE, true);
        player.setAbsorptionAmount(player.getAbsorptionAmount() + more);
    }

    private static void slimDown(Binged one) {
        BINGED.remove(one.player.getUUID());
        Physique.remove(one.player, Attributes.MAX_ABSORPTION, BINGED_HEARTS);
        one.player.setAbsorptionAmount(Math.min(one.player.getAbsorptionAmount(), one.player.getMaxAbsorption()));
    }

    // =========================
    // Belch
    // =========================

    static AbilityWheel.Result belch(ServerPlayer player, ServerLevel sl) {
        if (inFront(player, sl).isEmpty()) return TailDevourer.refuse(player, "Nobody is standing in front of you.");
        belchOut(player, sl);
        return AbilityWheel.Result.DONE;
    }

    private static List<LivingEntity> inFront(LivingEntity caster, ServerLevel sl) {
        List<LivingEntity> all = Spells.enemiesInCone(caster, sl, caster.getEyePosition(), caster.getLookAngle(), TailDevourer.reach(caster, BELCH_RANGE), BELCH_ANGLE);
        all.removeIf(one -> !Spells.clearLine(caster, sl, caster.getEyePosition(), one.getBoundingBox().getCenter()));
        return all;
    }

    /** All that was foul in the last minute comes back up. How many it hit. */
    static int belchOut(LivingEntity caster, ServerLevel sl) {
        List<Item> foul = takeFoul(caster, sl);
        TailDevourerFx.belch(caster, sl, foul.size());
        float damage = (BELCH + BELCH_FOUL * foul.size()) * TailDevourer.might(caster, TailDevourer.GLUTTON);
        Map<Holder<MobEffect>, Foul> poisons = new HashMap<>();
        for (Item item : foul)
            poisons.merge(FOULS.get(item).effect, FOULS.get(item), (a, b) -> new Foul(a.effect, a.ticks + b.ticks, Math.max(a.amplifier, b.amplifier)));
        List<LivingEntity> hit = inFront(caster, sl);
        for (LivingEntity one : hit) {
            Spells.strike(caster, one, damage);
            if (!one.isAlive()) continue;
            Spells.push(one, caster.position(), BELCH_PUSH, BELCH_LIFT);
            one.addEffect(new MobEffectInstance(MobEffects.NAUSEA, SICK_TICKS), caster);
            one.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SICK_TICKS), caster);
            for (Foul poison : poisons.values()) one.addEffect(new MobEffectInstance(poison.effect, poison.ticks, poison.amplifier), caster);
        }
        return hit.size();
    }

    /** It has eaten this. Only the foul ones are remembered, for a minute. */
    static void ate(LivingEntity one, Item item) {
        if (!FOULS.containsKey(item)) return;
        Deque<Eaten> eaten = FOUL_EATEN.computeIfAbsent(one.getUUID(), id -> new ArrayDeque<>());
        eaten.addLast(new Eaten(item, one.level().getGameTime()));
        while (eaten.size() > FOUL_MOST) eaten.removeFirst();
    }

    private static List<Item> takeFoul(LivingEntity one, ServerLevel sl) {
        Deque<Eaten> eaten = FOUL_EATEN.remove(one.getUUID());
        return eaten == null ? List.of() : eaten.stream().filter(e -> sl.getGameTime() - e.at <= FOUL_TICKS).map(Eaten::item).toList();
    }

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class MealEvents {
        private MealEvents() {}

        @SubscribeEvent
        public static void onTailDevourerAte(LivingEntityUseItemEvent.Finish event) {
            if (!event.getEntity().level().isClientSide() && TailDevourer.isTailDevourer(event.getEntity(), TailDevourer.GLUTTON)) ate(event.getEntity(), event.getItem().getItem());
        }
    }

    // =========================
    // Moments
    // =========================

    @Override public void serverTick(long time) {
        if (!SOFTENED.isEmpty()) SOFTENED.removeIf(one -> {
            if (one.one.isAlive() && time < one.until) return false;
            Physique.remove(one.one, Attributes.ARMOR, one.id);
            return true;
        });
        if (!BINGED.isEmpty()) for (Binged one : List.copyOf(BINGED.values())) if (time >= one.until || !one.player.isAlive()) slimDown(one);
    }

    @Override public void clearState(Player player) {
        FOUL_EATEN.remove(player.getUUID());
        Binged fat = BINGED.get(player.getUUID());
        if (fat != null) slimDown(fat);
    }

    @Override public void leaves(ServerPlayer player) {
        clearState(player);
        SOFTENED.removeIf(one -> one.one == player);              // the change itself is not saved with them
    }

    @Override public void stops() {
        SOFTENED.clear();
        BINGED.clear();
        FOUL_EATEN.clear();
    }
}
