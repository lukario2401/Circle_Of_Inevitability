package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.minecraft.world.RandomizableContainer;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Confiscated;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityTextPrompt;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Disarm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Sleight of Hand: what somebody has is in your pocket, or in your hand, or was never where they thought. One more trick: one trick(...) below. */
final class SleightOfHand {

    static final double TAKES = 6, HANDS = 24;
    static final int GIVES_BACK = 200, FIVE_MINUTES = 6000, MINUTE = 1200, OPENED = 600;
    /** What can be pulled out of a sleeve: ordinary things. One line in a data pack for one more. */
    static final TagKey<Item> ORDINARY = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "fool_sleeve_holds"));
    private static final String LENT = "fool_lent_until", HELD = "fool_held";

    interface Do { @Nullable String does(ServerPlayer you, ServerLevel sl, int sequence); }
    record Trick(String id, String icon, String name, String says, int from, Do does) {}

    static final Map<String, Trick> TRICKS = new LinkedHashMap<>();
    private record Opened(BlockPos pos, long until) {}
    private static final Map<UUID, Opened> OPEN = new HashMap<>();
    private static final Map<UUID, Item> WANTED = new HashMap<>();
    private record Edges(ItemStack one, ItemStack other, ItemEnchantments ofOne, ItemEnchantments ofOther) {}
    private static final Map<UUID, Edges> EDGES = new HashMap<>();
    private static final AbilityTextPrompt NAME = AbilityTextPrompt.create("fool_sleeve").title("Out of your sleeve").hint("ladder, water bucket, bread...").otherwise((player, level, text) -> {
        Item item = Identifier.tryParse(text.trim().toLowerCase(Locale.ROOT).replace(' ', '_')) instanceof Identifier id ? BuiltInRegistries.ITEM.getOptional(id).orElse(null) : null;
        if (item == null || !item.builtInRegistryHolder().is(ORDINARY) || !(player instanceof ServerPlayer you)) {
            if (player instanceof ServerPlayer you) you.sendOverlayMessage(Component.literal("Only ordinary things are up your sleeve"));
            return;
        }
        WANTED.put(you.getUUID(), item);
        FoolPathway.fire(you, "sleight_of_hand");
    });

    static {
        trick("take", "sleight_take", "Take", "Something within 6 blocks, on the ground, on a wall or in a chest you have opened, is in your pocket. From Sequence 5 on out of closed chests too, and nobody hears it.", 7, SleightOfHand::takes);
        trick("swap", "sleight_swap", "Change hands", "What you hold and what the enemy you look at holds change places for 10 seconds. At Sequence 0 for good.", 6, (you, sl, sequence) -> {
            LivingEntity other = Spells.aimEnemy(you, sl, FoolPathway.grownReach(you, 7, HANDS));
            return other == null ? "Look at an enemy" : changes(you, you, other, sl, sequence);
        });
        trick("two", "sleight_swap", "Change theirs", "Two enemies change what they are holding: the one you look at and the one nearest to it.", 4, (you, sl, sequence) -> {
            LivingEntity one = Spells.aimEnemy(you, sl, FoolPathway.grownReach(you, 7, HANDS)), other = one == null ? null : FoolPathway.nextTo(you, one, sl, HANDS);
            return other == null ? "It takes two of them" : changes(you, one, other, sl, sequence);
        });
        trick("once", "sleight_pull", "Once held", "Something you once held is in your hand again for five minutes, even if it broke long ago.", 3, SleightOfHand::onceHeld);
        trick("sleeve", "sleight_pull", "Out of the sleeve", "Any ordinary thing for five minutes: a ladder, a bucket of water, a rabbit.", 2, (you, sl, sequence) -> {
            NAME.open(you);
            return "";
        });
        trick("edge", "sleight_swap", "What they can do", "Not the things change places but what they can do: for a minute what is in your right hand has the enchantments of what is in your left.", 1, SleightOfHand::edges);
    }

    private SleightOfHand() {}

    private static void trick(String id, String icon, String name, String says, int from, Do does) { TRICKS.put(id, new Trick(id, icon, name, says, from, does)); }

    static void choose(ServerPlayer player) {
        int sequence = FoolPathway.sequenceOf(player);
        AbilityList list = AbilityList.create("fool_sleight").title("Which trick?");
        List<Trick> all = List.copyOf(TRICKS.values());
        for (Trick one : all) list.row(FoolPathway.icon(one.icon), one.name, sequence > one.from ? "Sequence " + one.from : "").description(one.says).locked(sequence > one.from).marked(one.id.equals(Kept.chosen(player, "sleight_of_hand", "take")));
        list.onPick((you, picks) -> { if (!picks.isEmpty() && picks.getFirst() >= 0) Kept.choose(you, "sleight_of_hand", all.get(picks.getFirst()).id); }).open(player);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = FoolPathway.sequenceOf(player);
        Item wanted = WANTED.remove(player.getUUID());
        if (wanted != null) {
            pulls(player, sl, new ItemStack(wanted));
            return AbilityWheel.Result.DONE;
        }
        Trick trick = TRICKS.getOrDefault(Kept.chosen(player, "sleight_of_hand", "take"), TRICKS.get("take"));
        if (sequence > trick.from) trick = TRICKS.get("take");
        String no = trick.does.does(player, sl, sequence);
        return no == null ? AbilityWheel.Result.DONE : no.isEmpty() ? AbilityWheel.Result.FREE : FoolPathway.refuse(player, no);
    }

    // ---------- taking ----------

    private static @Nullable String takes(ServerPlayer you, ServerLevel sl, int sequence) {
        double reach = FoolPathway.grownReach(you, 7, TAKES);
        Entity thing = FoolPathway.aimedThing(you, reach);
        if (thing instanceof ItemEntity item) {
            GraftFx.takes(Eyes.all(sl), you, item.position(), sequence <= 5);
            Later.run(sl, GraftFx.GLOVE_CLOSES, () -> {
                if (!item.isAlive()) return;
                ItemStack stack = item.getItem().copy();
                item.discard();
                gives(you, stack);
            });
            return null;
        }
        if (thing instanceof ItemFrame frame && !frame.getItem().isEmpty()) {
            GraftFx.takes(Eyes.all(sl), you, frame.position(), sequence <= 5);
            Later.run(sl, GraftFx.GLOVE_CLOSES, () -> {
                ItemStack stack = frame.getItem().copy();
                frame.setItem(ItemStack.EMPTY);
                if (!stack.isEmpty()) gives(you, stack);
            });
            return null;
        }
        if (!(you.pick(reach, 1, false) instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS || !(sl.getBlockEntity(hit.getBlockPos()) instanceof Container chest)) return "Look at a thing, or at a chest";
        if (sequence > 5 && !(OPEN.get(you.getUUID()) instanceof Opened open && open.until > sl.getGameTime() && open.pos.equals(hit.getBlockPos()))) return "That chest is closed";
        if (chest instanceof BaseContainerBlockEntity locked && !locked.canOpen(you)) return "It is locked";
        if (chest instanceof RandomizableContainer loot) loot.unpackLootTable(you);
        List<Integer> full = new ArrayList<>();
        for (int i = 0; i < chest.getContainerSize(); i++) if (!chest.getItem(i).isEmpty()) full.add(i);
        if (full.isEmpty()) return "There is nothing in it";
        int which = full.stream().max(Comparator.comparingInt(i -> chest.getItem(i).getRarity().ordinal() * 2 + (chest.getItem(i).isEnchanted() ? 1 : 0))).get();
        GraftFx.takes(Eyes.all(sl), you, Vec3.atCenterOf(hit.getBlockPos()), sequence <= 5);
        ItemStack stack = chest.removeItemNoUpdate(which);
        chest.setChanged();
        gives(you, stack);
        return null;
    }

    static void gives(ServerPlayer you, ItemStack stack) { if (!you.getInventory().add(stack) && !stack.isEmpty()) you.drop(stack, false); }

    static void opened(Player player, BlockPos pos) { if (FoolPathway.isFool(player, 7) && player.level().getBlockEntity(pos) instanceof Container) OPEN.put(player.getUUID(), new Opened(pos.immutable(), player.level().getGameTime() + OPENED)); }

    // ---------- changing hands ----------

    private static @Nullable String changes(ServerPlayer you, LivingEntity one, LivingEntity other, ServerLevel sl, int sequence) {
        if (Disarm.isImmune(other) || Disarm.isImmune(one) || Confiscated.isImmune(other) || Confiscated.isImmune(one)) return "That hand does not let go";
        GraftFx.handsChange(Eyes.all(sl), one, other);
        Later.run(sl, GraftFx.HANDS_CHANGED, () -> {
            if (!one.isAlive() || !other.isAlive()) return;
            ItemStack a = one.getMainHandItem(), b = other.getMainHandItem();
            if (isLent(a) || isLent(b)) return;
            swap(one, other);
            if (sequence == 0) return;
            Later.run(sl, FoolPathway.grownTime(you, 6, GIVES_BACK), () -> {                             // both still hold what is not theirs: back it goes
                if (one.isAlive() && other.isAlive() && ItemStack.isSameItem(one.getMainHandItem(), b) && ItemStack.isSameItem(other.getMainHandItem(), a)) {
                    GraftFx.handsChange(Eyes.all(sl), one, other);
                    swap(one, other);
                }
            });
        });
        return null;
    }

    private static void swap(LivingEntity one, LivingEntity other) {
        ItemStack a = one.getMainHandItem().copy(), b = other.getMainHandItem().copy();
        one.stopUsingItem();
        other.stopUsingItem();
        one.setItemSlot(EquipmentSlot.MAINHAND, b);
        other.setItemSlot(EquipmentSlot.MAINHAND, a);
        for (LivingEntity who : List.of(one, other)) if (who instanceof Mob mob) mob.setGuaranteedDrop(EquipmentSlot.MAINHAND);         // whoever dies with it leaves it behind
    }

    // ---------- for five minutes ----------

    private static @Nullable String onceHeld(ServerPlayer you, ServerLevel sl, int sequence) {
        List<Item> all = new ArrayList<>();
        for (String id : Kept.of(you).getStringOr(HELD, "").split(";")) if (!id.isEmpty() && Identifier.tryParse(id) instanceof Identifier parsed) BuiltInRegistries.ITEM.getOptional(parsed).ifPresent(all::add);
        if (all.isEmpty()) return "You have never held anything worth remembering";
        AbilityList list = AbilityList.create("fool_held").title("What did you hold?");
        for (Item item : all) list.row(FoolPathway.icon("sleight_pull"), new ItemStack(item).getHoverName().getString(), "");
        list.onPick((player, picks) -> {
            if (picks.isEmpty() || picks.getFirst() < 0) return;
            WANTED.put(player.getUUID(), all.get(picks.getFirst()));
            FoolPathway.fire(player, "sleight_of_hand");
        }).open(you);
        return "";
    }

    /** From now on it is only there until then. */
    static ItemStack lends(ItemStack stack, long until) {
        CompoundTag lent = stack.get(DataComponents.CUSTOM_DATA) instanceof CustomData data ? data.copyTag() : new CompoundTag();
        lent.putLong(LENT, until);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(lent));
        return stack;
    }

    static void pulls(ServerPlayer you, ServerLevel sl, ItemStack stack) {
        lends(stack, sl.getGameTime() + FIVE_MINUTES);
        GraftFx.outOfTheHat(Eyes.all(sl), you);
        Later.run(sl, GraftFx.OUT_OF_THE_HAT, () -> { if (you.isAlive()) gives(you, stack); });
    }

    static boolean isLent(ItemStack stack) { return !stack.isEmpty() && stack.get(DataComponents.CUSTOM_DATA) instanceof CustomData data && data.copyTag().contains(LENT); }

    /** A thing that is only there for five minutes: it goes when its time is up, and wherever it lies outside a pocket. */
    static void tick(ServerPlayer you, long time) {
        if (time % 20 == 0 && FoolPathway.isFool(you, 7)) remembers(you);
        if (time % 20 != 0) return;
        for (int i = 0; i < you.getInventory().getContainerSize(); i++) {
            ItemStack stack = you.getInventory().getItem(i);
            if (isLent(stack) && stack.get(DataComponents.CUSTOM_DATA).copyTag().getLongOr(LENT, 0) <= you.level().getGameTime()) you.getInventory().setItem(i, ItemStack.EMPTY);
        }
        if (you.containerMenu != you.inventoryMenu) for (Slot slot : you.containerMenu.slots) if (slot.container != you.getInventory() && isLent(slot.getItem())) slot.set(ItemStack.EMPTY);
    }

    private static void remembers(ServerPlayer you) {
        ItemStack held = you.getMainHandItem();
        if (held.isEmpty() || !held.isDamageableItem() || isLent(held)) return;
        String id = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
        if (!id.startsWith("minecraft:")) return;                                                       // a sealed artifact is only once in the world
        List<String> all = new ArrayList<>(List.of(Kept.of(you).getStringOr(HELD, "").split(";")));
        if (all.contains(id)) return;
        all.removeIf(String::isEmpty);
        all.addFirst(id);
        while (all.size() > 24) all.removeLast();
        Kept.of(you).putString(HELD, String.join(";", all));
    }

    // ---------- not the things but what they can do ----------

    private static @Nullable String edges(ServerPlayer you, ServerLevel sl, int sequence) {
        ItemStack one = you.getMainHandItem(), other = you.getOffhandItem();
        if (one.isEmpty() || other.isEmpty()) return "It takes a thing in each hand";
        givesBack(you.getUUID());
        Edges edges = new Edges(one, other, one.getEnchantments(), other.getEnchantments());
        one.set(DataComponents.ENCHANTMENTS, edges.ofOther);
        other.set(DataComponents.ENCHANTMENTS, edges.ofOne);
        GraftFx.ties(Eyes.all(sl), you.position().add(0, 1, 0).add(Spells.flatLook(you)), you.getYRot(), 30, FoolPathway.tag("edges", you));
        if (sequence == 0) return null;
        EDGES.put(you.getUUID(), edges);
        Later.run(sl, MINUTE, () -> { if (EDGES.get(you.getUUID()) == edges) givesBack(you.getUUID()); });
        return null;
    }

    private static void givesBack(UUID who) {
        Edges edges = EDGES.remove(who);
        if (edges == null) return;
        edges.one.set(DataComponents.ENCHANTMENTS, edges.ofOne);
        edges.other.set(DataComponents.ENCHANTMENTS, edges.ofOther);
    }

    static void forget(UUID who) {
        givesBack(who);
        OPEN.remove(who);
        WANTED.remove(who);
    }

    static void stops() {
        for (UUID who : List.copyOf(EDGES.keySet())) givesBack(who);
        OPEN.clear();
        WANTED.clear();
    }
}
