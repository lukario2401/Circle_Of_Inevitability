package net.lukario.circleofinevitability.item;

import com.mojang.serialization.Codec;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

/** The mod's own item data components (the data a stack carries; the old "metadata"). */
public final class ModDataComponents {

    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, CircleOfInevitability.MOD_ID);

    /** The Pathway and Sequence of a Beyonder Characteristic. Saved with the stack and sent to clients. */
    public static final RegistryObject<DataComponentType<BeyonderCharacteristic>> CHARACTERISTIC =
            DATA_COMPONENTS.register("characteristic", () -> DataComponentType.<BeyonderCharacteristic>builder()
                    .persistent(BeyonderCharacteristic.CODEC)
                    .networkSynchronized(BeyonderCharacteristic.STREAM_CODEC)
                    .build());

    // ---- Spirit Forge, part 1
    /** What a forged spirit weapon is (item/spirit_forge/ForgedWeapon). */
    public static final RegistryObject<DataComponentType<net.lukario.circleofinevitability.item.spirit_forge.ForgedWeapon>> FORGED_WEAPON =
            DATA_COMPONENTS.register("forged_weapon", () -> DataComponentType.<net.lukario.circleofinevitability.item.spirit_forge.ForgedWeapon>builder()
                    .persistent(net.lukario.circleofinevitability.item.spirit_forge.ForgedWeapon.CODEC)
                    .networkSynchronized(net.lukario.circleofinevitability.item.spirit_forge.ForgedWeapon.STREAM_CODEC)
                    .build());
    /** What is left in a set of shurikens (item/spirit_forge/Shurikens). */
    public static final RegistryObject<DataComponentType<net.lukario.circleofinevitability.item.spirit_forge.Quiver>> QUIVER =
            DATA_COMPONENTS.register("quiver", () -> DataComponentType.<net.lukario.circleofinevitability.item.spirit_forge.Quiver>builder()
                    .persistent(net.lukario.circleofinevitability.item.spirit_forge.Quiver.CODEC)
                    .networkSynchronized(net.lukario.circleofinevitability.item.spirit_forge.Quiver.STREAM_CODEC)
                    .build());
    // ---- Spirit Forge, part 4 (the billet)
    // ---- Spirit Forge, part 5 (which weapon a blueprint is of)

    /** There (true) while a warden's candle burns (structure/CandleItem). */
    public static final RegistryObject<DataComponentType<Boolean>> CANDLE_LIT =
            DATA_COMPONENTS.register("candle_lit", () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .build());

    // ---- Spirit Forge, part 4
    /** A spirit weapon in the making: its heat, its shape and its scores (item/spirit_forge/station/Billet). */
    public static final RegistryObject<DataComponentType<net.lukario.circleofinevitability.item.spirit_forge.station.Billet>> SPIRIT_BILLET =
            DATA_COMPONENTS.register("spirit_billet", () -> DataComponentType.<net.lukario.circleofinevitability.item.spirit_forge.station.Billet>builder()
                    .persistent(net.lukario.circleofinevitability.item.spirit_forge.station.Billet.CODEC)
                    .networkSynchronized(net.lukario.circleofinevitability.item.spirit_forge.station.Billet.STREAM_CODEC)
                    .build());
    /** On a spirit ingot out of an unfinished smelt: the ticks outside the heat band that the next one begins with (station/ForgeHooks.spoil). */
    public static final RegistryObject<DataComponentType<Integer>> SPIRIT_SMELT_SPOILED =
            DATA_COMPONENTS.register("spirit_smelt_spoiled", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    /** Which rumor a paper carries (structure/Rumor); without it, any. */
    public static final RegistryObject<DataComponentType<net.minecraft.resources.Identifier>> RUMOR =
            DATA_COMPONENTS.register("rumor", () -> DataComponentType.<net.minecraft.resources.Identifier>builder()
                    .persistent(net.minecraft.resources.Identifier.CODEC)
                    .networkSynchronized(net.minecraft.resources.Identifier.STREAM_CODEC)
                    .build());

    /** The Pathway and Sequence a Sequence potion leads to (advancing/SequencePotionItem). */
    public static final RegistryObject<DataComponentType<BeyonderCharacteristic>> SEQUENCE_POTION =
            DATA_COMPONENTS.register("sequence_potion", () -> DataComponentType.<BeyonderCharacteristic>builder()
                    .persistent(BeyonderCharacteristic.CODEC)
                    .networkSynchronized(BeyonderCharacteristic.STREAM_CODEC)
                    .build());

    /** What a cut was cut from: the id of its taste (tail_devourer/Tastes, Cuts). Its picture goes by it. */
    public static final RegistryObject<DataComponentType<String>> TAIL_DEVOURER_CUT =
            DATA_COMPONENTS.register("tail_devourer_cut", () -> DataComponentType.<String>builder()
                    .persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

    /** Which dish it is: "field", "beyonder", or the id of a signature dish (tail_devourer/Dishes). Its picture goes by it. */
    public static final RegistryObject<DataComponentType<String>> TAIL_DEVOURER_DISH =
            DATA_COMPONENTS.register("tail_devourer_dish", () -> DataComponentType.<String>builder()
                    .persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

    /** What a dish was made of: a field dish's taste and its seasonings, a Beyonder dish's Pathway. */
    public static final RegistryObject<DataComponentType<List<String>>> TAIL_DEVOURER_DISH_MADE_OF =
            DATA_COMPONENTS.register("tail_devourer_dish_made_of", () -> DataComponentType.<List<String>>builder()
                    .persistent(Codec.STRING.listOf()).networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list())).build());

    /** Which herb it is: the id of a line in chaos_primogenitor/Herbs.HERBS. Its picture goes by it. */
    public static final RegistryObject<DataComponentType<String>> PRIMOGENITOR_HERB =
            DATA_COMPONENTS.register("primogenitor_herb", () -> DataComponentType.<String>builder()
                    .persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

    /** Which concoction is in it: the id of an entry in chaos_primogenitor/Herbs.BOTTLES. Its picture goes by it. */
    public static final RegistryObject<DataComponentType<String>> PRIMOGENITOR_BOTTLE =
            DATA_COMPONENTS.register("primogenitor_bottle", () -> DataComponentType.<String>builder()
                    .persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

    /** What was in it before it was unborn: the whole creature as it is saved, with its type as "id" (chaos_primogenitor/PrimogenitorEggItem). */
    public static final RegistryObject<DataComponentType<net.minecraft.world.item.component.CustomData>> PRIMOGENITOR_EGG =
            DATA_COMPONENTS.register("primogenitor_egg", () -> DataComponentType.<net.minecraft.world.item.component.CustomData>builder()
                    .persistent(net.minecraft.world.item.component.CustomData.CODEC).networkSynchronized(net.minecraft.world.item.component.CustomData.STREAM_CODEC).build());

    /** Rounds in a revolver's cylinder, whether it is being reloaded, and the game time its next round goes in (item/revolver/RevolverItem). */
    public static final RegistryObject<DataComponentType<Integer>> REVOLVER_ROUNDS =
            DATA_COMPONENTS.register("revolver_rounds", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    /** Which bullets those rounds are, the next one first. Rounds it does not name are plain bullets. */
    public static final RegistryObject<DataComponentType<List<net.minecraft.world.item.Item>>> REVOLVER_LOADED =
            DATA_COMPONENTS.register("revolver_loaded", () -> DataComponentType.<List<net.minecraft.world.item.Item>>builder()
                    .persistent(net.minecraft.core.registries.BuiltInRegistries.ITEM.byNameCodec().listOf())
                    .networkSynchronized(ByteBufCodecs.registry(net.minecraft.core.registries.Registries.ITEM).apply(ByteBufCodecs.list())).build());
    /** The bullet wanted in each chamber, air = any (item/revolver/ReloadOrder). */
    public static final RegistryObject<DataComponentType<List<net.minecraft.world.item.Item>>> REVOLVER_ORDER =
            DATA_COMPONENTS.register("revolver_order", () -> DataComponentType.<List<net.minecraft.world.item.Item>>builder()
                    .persistent(net.minecraft.core.registries.BuiltInRegistries.ITEM.byNameCodec().listOf())
                    .networkSynchronized(ByteBufCodecs.registry(net.minecraft.core.registries.Registries.ITEM).apply(ByteBufCodecs.list())).build());
    public static final RegistryObject<DataComponentType<Boolean>> REVOLVER_RELOADING =
            DATA_COMPONENTS.register("revolver_reloading", () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());
    public static final RegistryObject<DataComponentType<Long>> REVOLVER_NEXT_ROUND =
            DATA_COMPONENTS.register("revolver_next_round", () -> DataComponentType.<Long>builder()
                    .persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());

    private ModDataComponents() {}

    public static void register(BusGroup eventBus) {
        DATA_COMPONENTS.register(eventBus);
    }
}
