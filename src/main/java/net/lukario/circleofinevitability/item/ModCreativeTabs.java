package net.lukario.circleofinevitability.item;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequenceCommands;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorHerbItem;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerGuide;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifactItem;
import net.lukario.circleofinevitability.item.backpack.BackpackItem;
import net.lukario.circleofinevitability.item.revolver.RevolverItem;
import net.lukario.circleofinevitability.item.revolver.SpecialBullet;
import net.lukario.circleofinevitability.item.spirit.SpiritBoost;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** Characteristics and sealed artifacts, each in their own creative tab. */
public final class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CircleOfInevitability.MOD_ID);

    public static final RegistryObject<CreativeModeTab> CHARACTERISTICS = CREATIVE_TABS.register("characteristics",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("creativetab.circle_of_inevitability.characteristics"))
                    .icon(() -> BeyonderCharacteristicItem.of(SequenceCommands.PATHWAYS.get(0), Beyonder.WEAKEST_SEQUENCE))
                    .displayItems((parameters, output) -> {
                        // one row of ten per Pathway (a creative row is nine wide, so it wraps; the order still reads 9 -> 0)
                        for (String pathway : SequenceCommands.PATHWAYS) {
                            for (int sequence = Beyonder.WEAKEST_SEQUENCE; sequence >= Beyonder.STRONGEST_SEQUENCE; sequence--) {
                                output.accept(BeyonderCharacteristicItem.of(pathway, sequence));
                            }
                        }
                        output.accept(ModItems.RITUAL_TABLE.get());
                        output.accept(ModItems.SACRIFICIAL_KNIFE.get());
                        output.accept(ModItems.MOB_BLOOD_VIAL.get());
                        output.accept(ModItems.RITUAL_BLOOD_VIAL.get());
                        SpiritBoost.POTIONS.forEach(potion -> output.accept(potion.get()));
                        SpiritBoost.MAX_POTIONS.forEach(potion -> output.accept(potion.get()));
                        SpiritBoost.TOTEMS.forEach(totem -> output.accept(totem.get()));
                        bullets(output);
                        output.accept(ModItems.SUBSTITUTE_FIGURINE.get());
                        output.accept(ModItems.COUNTERFEIT_EXIT.get());
                        output.accept(ModItems.DESTINY_THREAD.get());
                        TailDevourerGuide.samples().forEach(output::accept);        // the cuts and dishes of a Chef
                        PrimogenitorHerbItem.samples().forEach(output::accept);     // the herbs and bottles of a Gardener
                        output.accept(ModItems.PRIMOGENITOR_NEST.get());
                        output.accept(ModItems.PRIMOGENITOR_EGG.get());
                        net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.Charms.samples().forEach(output::accept);
                    })
                    .build());

    public static final RegistryObject<CreativeModeTab> SEQUENCE_POTIONS = CREATIVE_TABS.register("sequence_potions",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("creativetab.circle_of_inevitability.sequence_potions"))
                    .icon(() -> new ItemStack(ModItems.SEQUENCE_POTION.get()))
                    .displayItems((parameters, output) ->
                            net.lukario.circleofinevitability.advancing.SequencePotionItem.samples().forEach(output::accept))
                    .build());

    public static final RegistryObject<CreativeModeTab> SEALED_ARTIFACTS = CREATIVE_TABS.register("sealed_artifacts",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("creativetab.circle_of_inevitability.sealed_artifacts"))
                    .icon(() -> new ItemStack(ModItems.SUN_BROOCH.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.INEVITABILITY_CORE.get());
                        output.accept(ModItems.INEVITABILITY_HELMET.get());
                        output.accept(ModItems.INEVITABILITY_CHESTPLATE.get());
                        output.accept(ModItems.INEVITABILITY_LEGGINGS.get());
                        output.accept(ModItems.INEVITABILITY_BOOTS.get());
                        output.accept(ModItems.UNSHADOWED_CORE.get());
                        output.accept(ModItems.UNSHADOWED_HELMET.get());
                        output.accept(ModItems.UNSHADOWED_CHESTPLATE.get());
                        output.accept(ModItems.UNSHADOWED_LEGGINGS.get());
                        output.accept(ModItems.UNSHADOWED_BOOTS.get());
                        output.accept(ModItems.GRAY_FOG_CORE.get());
                        output.accept(ModItems.GRAY_FOG_HELMET.get());
                        output.accept(ModItems.GRAY_FOG_CHESTPLATE.get());
                        output.accept(ModItems.GRAY_FOG_LEGGINGS.get());
                        output.accept(ModItems.GRAY_FOG_BOOTS.get());
                        output.accept(ModItems.DEATH_CORE.get());
                        output.accept(ModItems.DEATH_HELMET.get());
                        output.accept(ModItems.DEATH_CHESTPLATE.get());
                        output.accept(ModItems.DEATH_LEGGINGS.get());
                        output.accept(ModItems.DEATH_BOOTS.get());
                        for (var entry : ModItems.ITEMS.getEntries())
                            if (entry.get() instanceof SealedArtifactItem)
                                output.accept(entry.get());
                    })
                    .build());

    /** Things anyone can carry: guns, bullets, and what goes in the accessory slots. */
    public static final RegistryObject<CreativeModeTab> GEAR = CREATIVE_TABS.register("gear",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("creativetab.circle_of_inevitability.gear"))
                    .icon(() -> new ItemStack(BackpackItem.ITEMS.get(0).get()))
                    .displayItems((parameters, output) -> {
                        RevolverItem.ITEMS.forEach(gun -> output.accept(gun.get()));
                        output.accept(ModItems.REVOLVER_BULLET.get());
                        bullets(output);
                        BackpackItem.ITEMS.forEach(pack -> output.accept(pack.get()));
                    })
                    .build());

    /** Every special bullet there is. */
    private static void bullets(CreativeModeTab.Output output) {
        for (var entry : ModItems.ITEMS.getEntries()) if (entry.get() instanceof SpecialBullet) output.accept(entry.get());
    }

    private ModCreativeTabs() {}

    public static void register(BusGroup eventBus) {
        CREATIVE_TABS.register(eventBus);
    }
}
