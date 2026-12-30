package net.lukario.circleofinevitability.structure;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobRules;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** Who lives in the structures. Their looks: client/structure, tools/model_gen/structures. */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class StructureEntities {

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, CircleOfInevitability.MOD_ID);

    public static final RegistryObject<EntityType<MaskedBeyonder>> MASKED = ENTITIES.register("masked_beyonder",
            () -> EntityType.Builder.<MaskedBeyonder>of(MaskedBeyonder::new, MobCategory.MISC).sized(.6f, 1.95f).eyeHeight(1.7f).clientTrackingRange(10).build(key("masked_beyonder")));
    public static final RegistryObject<EntityType<Pirate>> PIRATE = ENTITIES.register("pirate",
            () -> EntityType.Builder.<Pirate>of(Pirate::new, MobCategory.MONSTER).sized(.6f, 1.95f).eyeHeight(1.7f).clientTrackingRange(10).build(key("pirate")));
    public static final RegistryObject<EntityType<CatacombShade>> SHADE = ENTITIES.register("catacomb_shade",
            () -> EntityType.Builder.<CatacombShade>of(CatacombShade::new, MobCategory.MISC).sized(.7f, 2.6f).eyeHeight(2.3f).fireImmune().noSave().noLootTable().clientTrackingRange(10).build(key("catacomb_shade")));

    private StructureEntities() {}

    private static ResourceKey<EntityType<?>> key(String name) {
        return ResourceKey.create(Registries.ENTITY_TYPE, ModStructures.id(name));
    }

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(MASKED.get(), MaskedBeyonder.createAttributes().build());
        event.put(PIRATE.get(), Pirate.createAttributes().build());
        event.put(SHADE.get(), CatacombShade.createAttributes().build());
    }

    @SubscribeEvent
    public static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            BeyonderMobRules.register(SHADE.get(), BeyonderMobRules.Rule.NEVER);       // nothing to carry a characteristic
            BeyonderMobRules.register(PIRATE.get(), BeyonderMobRules.Rule.NEVER);      // Spots says which pirates are Beyonders
        });
    }
}
