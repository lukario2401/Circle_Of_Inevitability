package net.lukario.circleofinevitability.effects;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, "circle_of_inevitability");

    // Removed: SHADOW_MARK, Abyssal_Monarch_MARK, RuinBade_Ruin, RuinBade_Overload, RuinBade_cataclysm
    // (their effect classes live in classes of the old project that were dropped; see MIGRATION_NOTES.md, Removed)



    /** A spirituality potion at work; the amplifier is its tier - 1 (item/spirit/SpiritBoost). */
    public static final RegistryObject<MobEffect> SPIRITUAL_SURGE = MOB_EFFECTS.register("spiritual_surge",
            () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x55D8E8) {});

    /** A max spirituality potion at work: a bigger bar; the amplifier is its tier - 1 (item/spirit/SpiritBoost). */
    public static final RegistryObject<MobEffect> SPIRITUAL_VESSEL = MOB_EFFECTS.register("spiritual_vessel",
            () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x35C46A) {});

    /** A spirituality totem nearby; the amplifier is its tier - 1 (item/spirit/SpiritTotemBlock). */
    public static final RegistryObject<MobEffect> TOTEM_BLESSING = MOB_EFFECTS.register("totem_blessing",
            () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xE7B93F) {});

    public static void register(BusGroup eventBus) {
        MOB_EFFECTS.register(eventBus);
    }
}
