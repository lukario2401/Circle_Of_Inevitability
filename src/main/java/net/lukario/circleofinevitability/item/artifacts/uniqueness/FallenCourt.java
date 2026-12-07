package net.lukario.circleofinevitability.item.artifacts.uniqueness;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** The Fallen Court's entity type (FallenCourtier). A hostile courtier's blows are never softened by a uniqueness. */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class FallenCourt {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "fallen_courtier");
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, CircleOfInevitability.MOD_ID);
    public static final RegistryObject<EntityType<FallenCourtier>> COURTIER = ENTITIES.register("fallen_courtier",
            () -> EntityType.Builder.of(FallenCourtier::new, MobCategory.MONSTER).sized(.6f, 1.95f).eyeHeight(1.7f)
                    .fireImmune().clientTrackingRange(10).build(ResourceKey.create(Registries.ENTITY_TYPE, ID)));

    static {
        Uniquenesses.addOwnAttacker(entity -> entity instanceof FallenCourtier courtier && courtier.hostile());
        // a loyal courtier (the crown's Loyal Court) is on its owner's side: their abilities pass it by
        net.lukario.circleofinevitability.combat.Spells.addAllyCheck((caster, other) -> other instanceof FallenCourtier courtier
                && courtier.loyal() && caster.getUUID().equals(courtier.owner()));
    }

    private FallenCourt() {}

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(COURTIER.get(), FallenCourtier.createAttributes().build());
    }
}
