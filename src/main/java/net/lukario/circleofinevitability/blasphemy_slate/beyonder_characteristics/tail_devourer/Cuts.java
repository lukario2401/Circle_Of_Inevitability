package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.item.ModDataComponents;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraftforge.event.entity.living.LivingDeathEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Cuts of creatures: one item (tail_devourer_cut) that remembers what it came from. From Sequence 7 one kill in three leaves one;
 * Finish the Plate always does, and Carve leaves two. What a cut is good for says its taste (Tastes); a creature without a taste of its own
 * that a signature dish asks for is one line in FOR_DISHES.
 */
final class Cuts {

    /** One kill in so many leaves a cut, from Sequence 7. */
    static final int ONE_KILL_IN = 3;
    /** What a good knife gets out of a creature. */
    static final int CARVED = 2;
    /** How many dead creatures it remembers, so that two rules never both cut up the same one. */
    private static final int REMEMBERED = 64;

    /** Something that only goes into a signature dish: it has no taste to borrow. */
    record Meat(String id, String name, List<EntityType<?>> creatures) {}

    static final List<Meat> FOR_DISHES = List.of(
            new Meat("silverfish", "Silverfish", List.of(EntityTypes.SILVERFISH, EntityTypes.ENDERMITE)),
            new Meat("evoker", "Evoker", List.of(EntityTypes.EVOKER)));

    /** How many cuts each creature has given already. */
    private static final Map<UUID, Integer> GIVEN = new LinkedHashMap<>();
    /** Under the knife right now, and until when: if it dies, the cook gets the cuts. */
    private static final Map<UUID, Long> UNDER_THE_KNIFE = new HashMap<>();

    private Cuts() {}

    // =========================
    // The item
    // =========================

    /** EMPTY when the creature has no taste. */
    static ItemStack of(Tastes.Taste taste, int count) {
        return taste == null ? ItemStack.EMPTY : ofId(taste.id(), count);
    }

    static ItemStack ofId(String id, int count) {
        ItemStack stack = new ItemStack(ModItems.TAIL_DEVOURER_CUT.get(), count);
        stack.set(ModDataComponents.TAIL_DEVOURER_CUT.get(), id);
        return stack;
    }

    /** What it was cut from ("spider"), "" when it is no cut. */
    static String idOf(ItemStack stack) {
        if (!stack.is(ModItems.TAIL_DEVOURER_CUT.get())) return "";
        String id = stack.get(ModDataComponents.TAIL_DEVOURER_CUT.get());
        return id == null ? "" : id;
    }

    /** null when it is no cut, or one that is only good for a signature dish. */
    static Tastes.Taste tasteOf(ItemStack stack) {
        String id = idOf(stack);
        return id.isEmpty() ? null : Tastes.byId(id);
    }

    static String nameOf(String id) {
        Tastes.Taste taste = Tastes.byId(id);
        if (taste != null) return taste.name();
        for (Meat meat : FOR_DISHES) if (meat.id.equals(id)) return meat.name;
        return "Unknown";
    }

    /** What a cut of this creature would be, "" for none. */
    static String idOf(LivingEntity creature) {
        Tastes.Taste taste = Tastes.of(creature);
        if (taste != null) return taste.id();
        for (Meat meat : FOR_DISHES) if (meat.creatures.contains(creature.getType())) return meat.id;
        return "";
    }

    static int count(Player player, String id) {
        int count = 0;
        Inventory bag = player.getInventory();
        for (int slot = 0; slot < bag.getContainerSize(); slot++) if (idOf(bag.getItem(slot)).equals(id)) count += bag.getItem(slot).getCount();
        return count;
    }

    // =========================
    // Dropping them
    // =========================

    /** Sees to it that so many cuts lie where it died, however many rules say so. */
    static void drop(ServerLevel sl, LivingEntity creature, int count) {
        String id = idOf(creature);
        if (id.isEmpty() || !leavesSomething(creature) || !sl.getGameRules().get(GameRules.MOB_DROPS)) return;
        int more = count - GIVEN.getOrDefault(creature.getUUID(), 0);
        if (more <= 0) return;
        GIVEN.put(creature.getUUID(), count);
        if (GIVEN.size() > REMEMBERED) GIVEN.remove(new ArrayList<>(GIVEN.keySet()).getFirst());
        ItemEntity cut = new ItemEntity(sl, creature.getX(), creature.getY() + 0.4, creature.getZ(), ofId(id, more));
        cut.setDefaultPickUpDelay();
        sl.addFreshEntity(cut);
    }

    /** Summoned and built bodies are no meat. */
    private static boolean leavesSomething(LivingEntity creature) {
        return !(creature instanceof Player) && !Construct.isBuilt(creature) && !Marionette.isSummoned(creature);
    }

    /** If it dies within so many ticks, it leaves what a good knife gets out of it. */
    static void underTheKnife(LivingEntity creature, int ticks) {
        UNDER_THE_KNIFE.put(creature.getUUID(), creature.level().getGameTime() + ticks);
    }

    static void died(LivingDeathEvent event) {
        LivingEntity creature = event.getEntity();
        if (!(creature.level() instanceof ServerLevel sl)) return;
        Long until = UNDER_THE_KNIFE.remove(creature.getUUID());
        if (until != null && until >= sl.getGameTime()) drop(sl, creature, CARVED);
        else if (event.getSource().getEntity() instanceof Player killer && TailDevourer.isTailDevourer(killer, TailDevourer.GOURMET)
                && creature.getRandom().nextInt(ONE_KILL_IN) == 0) drop(sl, creature, 1);
    }

    static void second(long time) {
        UNDER_THE_KNIFE.values().removeIf(until -> until < time);
    }

    static void forget() {
        UNDER_THE_KNIFE.clear();
        GIVEN.clear();
    }
}
