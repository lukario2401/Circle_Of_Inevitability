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

    private ModDataComponents() {}

    public static void register(BusGroup eventBus) {
        DATA_COMPONENTS.register(eventBus);
    }
}
