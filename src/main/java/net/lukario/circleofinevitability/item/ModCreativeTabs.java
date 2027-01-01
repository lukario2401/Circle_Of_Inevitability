package net.lukario.circleofinevitability.item;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.advancing.SequencePotionItem;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequenceCommands;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorHerbItem;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.Charms;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerGuide;
import net.lukario.circleofinevitability.item.armor.TentacleArmorItem;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifactItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.backpack.BackpackItem;
import net.lukario.circleofinevitability.item.revolver.RevolverItem;
import net.lukario.circleofinevitability.item.revolver.SpecialBullet;
import net.lukario.circleofinevitability.item.spirit.SpiritBoost;
import net.lukario.circleofinevitability.mount.Mounts;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * The mod's creative tabs, in the order they are declared here.
 *
 * <p>The first tab is folded: a click on a Pathway's Sequence 0 opens the rest (client/creative/CreativeGroups).
 *
 * <p>Most new things find their tab by themselves: a Uniqueness, any other sealed artifact, an armor piece
 * (TentacleArmorItem) or its "..._core", a mount whistle, a spirituality potion or totem, a revolver, a special bullet or a backpack.
 * Anything no tab claims turns up at the end of Pathway Items, so nothing goes missing. A new tab is one call to tab().
 */
public final class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CircleOfInevitability.MOD_ID);

    /** What every tab so far holds, so the last one can pick up the rest. */
    private static final List<Consumer<List<ItemStack>>> CONTENTS = new ArrayList<>();
    private static ResourceKey<CreativeModeTab> previous;

    /** One entry that opens into several on a click (drawn by client/creative/CreativeGroups). */
    public record Group(String id, ItemStack header, List<ItemStack> items) {}

    /** Potions and characteristics, each Pathway folded into its Sequence 0. */
    public static final RegistryObject<CreativeModeTab> CHARACTERISTICS = tab("characteristics",
            () -> BeyonderCharacteristicItem.of(SequenceCommands.PATHWAYS.get(0), Beyonder.WEAKEST_SEQUENCE),
            out -> characteristicSections().forEach(section -> section.forEach(group -> out.addAll(group.items()))),
            ModCreativeTabs::characteristicSections);

    /** The potions, then (on a new row) the characteristics. Fresh stacks every call. */
    public static List<List<Group>> characteristicSections() {
        List<Group> potions = new ArrayList<>(), characteristics = new ArrayList<>();
        for (String pathway : SequenceCommands.PATHWAYS) {
            List<ItemStack> drinks = new ArrayList<>(), cores = new ArrayList<>();
            for (int sequence = Beyonder.WEAKEST_SEQUENCE; sequence >= Beyonder.STRONGEST_SEQUENCE; sequence--) {
                if (sequence < Beyonder.WEAKEST_SEQUENCE) drinks.add(SequencePotionItem.of(pathway, sequence));      // nobody drinks into Sequence 9
                cores.add(BeyonderCharacteristicItem.of(pathway, sequence));
            }
            potions.add(new Group("potion/" + pathway, SequencePotionItem.of(pathway, Beyonder.STRONGEST_SEQUENCE), drinks));
            characteristics.add(new Group("characteristic/" + pathway,
                    BeyonderCharacteristicItem.of(pathway, Beyonder.STRONGEST_SEQUENCE), cores));
        }
        return List.of(potions, characteristics);
    }

    public static final RegistryObject<CreativeModeTab> UNIQUENESSES = tab("uniquenesses",
            () -> new ItemStack(ModItems.DOOR.get()),
            out -> registered(out, item -> item instanceof UniquenessItem));

    public static final RegistryObject<CreativeModeTab> SEALED_ARTIFACTS = tab("sealed_artifacts",
            () -> new ItemStack(ModItems.SUN_BROOCH.get()),
            out -> registered(out, item -> item instanceof SealedArtifactItem && !(item instanceof UniquenessItem)));

    /** Each set's core, then its pieces, in the order ModItems registers them. */
    public static final RegistryObject<CreativeModeTab> ARMOR = tab("armor",
            () -> new ItemStack(ModItems.INEVITABILITY_CHESTPLATE.get()),
            out -> {
                for (var entry : ModItems.ITEMS.getEntries())
                    if (entry.get() instanceof TentacleArmorItem || entry.getId().getPath().endsWith("_core"))
                        out.add(new ItemStack(entry.get()));
            });

    /** Things anyone can carry: guns, bullets, backpacks, and the whistles that call mounts. */
    public static final RegistryObject<CreativeModeTab> GEAR = tab("gear",
            () -> new ItemStack(BackpackItem.ITEMS.get(0).get()),
            out -> {
                add(out, RevolverItem.ITEMS);
                add(out, List.of(ModItems.REVOLVER_BULLET));
                registered(out, item -> item instanceof SpecialBullet);
                add(out, BackpackItem.ITEMS);
                add(out, List.of(ModItems.WARDEN_CANDLE, ModItems.RUMOR));
                add(out, Mounts.breeds().stream().map(Mounts.Breed::whistle).toList());
            });

    /** The Spirit Forge: stations, shards, ingots, blueprints and books, then the weapons, each of every Sequence. */
    public static final RegistryObject<CreativeModeTab> SPIRIT_FORGE = tab("spirit_forge",
            () -> new ItemStack(net.lukario.circleofinevitability.item.spirit_forge.SpiritWeapons.ITEMS
                    .get(net.lukario.circleofinevitability.item.spirit_forge.WeaponType.SWORD).get()),
            out -> {
                out.addAll(net.lukario.circleofinevitability.item.spirit_forge.station.ForgeStations.samples());
                out.addAll(net.lukario.circleofinevitability.item.spirit_forge.SpiritMaterials.samples());
                out.addAll(net.lukario.circleofinevitability.item.spirit_forge.SpiritWeapons.samples());
            });

    public static final RegistryObject<CreativeModeTab> SPIRITUALITY = tab("spirituality",
            () -> new ItemStack(SpiritBoost.POTIONS.get(SpiritBoost.POTIONS.size() - 1).get()),
            out -> {
                add(out, SpiritBoost.POTIONS);
                add(out, SpiritBoost.MAX_POTIONS);
                add(out, SpiritBoost.TOTEMS);
            });

    public static final RegistryObject<CreativeModeTab> RITUALS = tab("rituals",
            () -> new ItemStack(ModItems.RITUAL_TABLE.get()),
            out -> add(out, List.of(ModItems.RITUAL_TABLE, ModItems.SACRIFICIAL_KNIFE,
                    ModItems.MOB_BLOOD_VIAL, ModItems.RITUAL_BLOOD_VIAL)));

    public static final RegistryObject<CreativeModeTab> FOOD_AND_HERBS = tab("food_and_herbs",
            () -> new ItemStack(ModItems.PRIMOGENITOR_NEST.get()),
            out -> {
                out.addAll(TailDevourerGuide.samples());        // the cuts and dishes of a Chef
                out.addAll(PrimogenitorHerbItem.samples());     // the herbs and bottles of a Gardener
                add(out, List.of(ModItems.PRIMOGENITOR_NEST, ModItems.PRIMOGENITOR_EGG));
            });

    /** What one Pathway or another makes, then anything no other tab has. Keep this one last. */
    public static final RegistryObject<CreativeModeTab> PATHWAY_ITEMS = tab("pathway_items",
            () -> new ItemStack(ModItems.DESTINY_THREAD.get()),
            out -> {
                add(out, List.of(ModItems.SUBSTITUTE_FIGURINE, ModItems.COUNTERFEIT_EXIT, ModItems.DESTINY_THREAD));
                out.addAll(Charms.samples());
                leftovers(out);
            });

    private ModCreativeTabs() {}

    public static void register(BusGroup eventBus) {
        CREATIVE_TABS.register(eventBus);
    }

    private static RegistryObject<CreativeModeTab> tab(String name, Supplier<ItemStack> icon, Consumer<List<ItemStack>> contents) {
        return tab(name, icon, contents, null);
    }

    /**
     * With groups, the tab itself holds only their headers, and the search tab holds everything. 'contents' is still all of
     * it, so the last tab knows what is taken.
     */
    private static RegistryObject<CreativeModeTab> tab(String name, Supplier<ItemStack> icon, Consumer<List<ItemStack>> contents,
                                                       Supplier<List<List<Group>>> groups) {
        ResourceKey<CreativeModeTab> after = previous;
        previous = ResourceKey.create(Registries.CREATIVE_MODE_TAB,
                net.minecraft.resources.Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, name));
        CONTENTS.add(contents);
        return CREATIVE_TABS.register(name, () -> {
            CreativeModeTab.Builder builder = CreativeModeTab.builder()
                    .title(Component.translatable("creativetab.circle_of_inevitability." + name))
                    .icon(icon)
                    .displayItems((parameters, output) -> {
                        List<ItemStack> stacks = new ArrayList<>();
                        contents.accept(stacks);
                        if (groups == null) {
                            stacks.forEach(output::accept);
                            return;
                        }
                        groups.get().forEach(section -> section.forEach(group ->
                                output.accept(group.header(), CreativeModeTab.TabVisibility.PARENT_TAB_ONLY)));
                        stacks.forEach(stack -> output.accept(stack, CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY));
                    });
            if (after != null) builder.withTabsBefore(after);
            return builder.build();
        });
    }

    private static void add(List<ItemStack> out, List<? extends Supplier<? extends Item>> items) {
        items.forEach(item -> out.add(new ItemStack(item.get())));
    }

    private static void registered(List<ItemStack> out, Predicate<Item> wanted) {
        for (var entry : ModItems.ITEMS.getEntries())
            if (wanted.test(entry.get())) out.add(new ItemStack(entry.get()));
    }

    private static void leftovers(List<ItemStack> out) {
        List<ItemStack> claimed = new ArrayList<>(out);
        for (int i = 0; i < CONTENTS.size() - 1; i++) CONTENTS.get(i).accept(claimed);
        Set<Item> has = new HashSet<>();
        claimed.forEach(stack -> has.add(stack.getItem()));
        // blank ones are no use to anybody: they only mean something once a power has filled them
        has.add(ModItems.SOUL_CONTRACT.get());
        has.add(ModItems.DOOR_TOY.get());
        registered(out, item -> !has.contains(item));
    }
}
