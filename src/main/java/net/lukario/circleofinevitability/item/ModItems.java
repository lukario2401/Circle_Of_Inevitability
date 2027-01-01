package net.lukario.circleofinevitability.item;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.artifacts.CreepingHunger;
import net.lukario.circleofinevitability.item.artifacts.SunBroochItem;
import net.lukario.circleofinevitability.ritual.RitualTableBlock;
import net.lukario.circleofinevitability.ritual.SacrificialKnifeItem;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathwayBullets;
import net.lukario.circleofinevitability.item.revolver.RevolverRound;
import net.lukario.circleofinevitability.item.revolver.SpecialBullet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemLore;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

/**
 * The mod's items. Since 1.21.2 every item needs its id in its Properties (setId), so each one is made through
 * properties(name) below. A new item: a line here, its model in assets/circle_of_inevitability/items/ and
 * models/item/, its texture in textures/item/, and its name in lang/en_us.json.
 */
public final class ModItems {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, CircleOfInevitability.MOD_ID);

    /** One item for every Pathway and Sequence; which one it is lives in ModDataComponents.CHARACTERISTIC. */
    public static final RegistryObject<Item> BEYONDER_CHARACTERISTIC = ITEMS.register("beyonder_characteristic",
            () -> new BeyonderCharacteristicItem(properties("beyonder_characteristic")
                    .stacksTo(BeyonderCharacteristicItem.STACK_SIZE)
                    .rarity(Rarity.EPIC)));

    /** One item for every Pathway and Sequence, like the characteristic (ModDataComponents.SEQUENCE_POTION). */
    public static final RegistryObject<Item> SEQUENCE_POTION = ITEMS.register("sequence_potion",
            () -> new net.lukario.circleofinevitability.advancing.SequencePotionItem(properties("sequence_potion")
                    .stacksTo(1).rarity(Rarity.EPIC).usingConvertsTo(Items.GLASS_BOTTLE)
                    .component(DataComponents.CONSUMABLE, net.minecraft.world.item.component.Consumables.defaultDrink().build())));

    public static final RegistryObject<Item> SUN_BROOCH = ITEMS.register("sun_brooch",
            () -> new SunBroochItem(properties("sun_brooch")
                    .rarity(Rarity.RARE)));

    /** Creeping Hunger, one item per tier: creeping_hunger_1 .. creeping_hunger_5 (item/artifacts/CreepingHunger). */
    public static final List<RegistryObject<Item>> CREEPING_HUNGER = CreepingHunger.ARTIFACT.register(ITEMS,
            name -> properties(name).rarity(Rarity.EPIC));

    /** The Red Priest, the Uniqueness of the Red Priest Pathway: a war spear (item/artifacts/RedPriest). */
    public static final RegistryObject<Item> RED_PRIEST = net.lukario.circleofinevitability.item.artifacts.RedPriest.UNIQUENESS
            .register(ITEMS, properties(net.lukario.circleofinevitability.item.artifacts.RedPriest.ID).rarity(Rarity.EPIC));
    /** The Black Emperor, a Uniqueness that lends the Duke Of Entropy Pathway's abilities: a crown (item/artifacts/BlackEmperor). */
    public static final RegistryObject<Item> BLACK_EMPEROR = net.lukario.circleofinevitability.item.artifacts.BlackEmperor.UNIQUENESS
            .register(ITEMS, properties(net.lukario.circleofinevitability.item.artifacts.BlackEmperor.ID).rarity(Rarity.EPIC));
    public static final RegistryObject<Item> UNLIT_ROAD = net.lukario.circleofinevitability.item.artifacts.UnlitRoad.UNIQUENESS
            .register(ITEMS, properties(net.lukario.circleofinevitability.item.artifacts.UnlitRoad.ID).rarity(Rarity.EPIC));
    public static final RegistryObject<Item> UNBROKEN_CIRCLE = net.lukario.circleofinevitability.item.artifacts.UnbrokenCircle.UNIQUENESS
            .register(ITEMS, properties(net.lukario.circleofinevitability.item.artifacts.UnbrokenCircle.ID).rarity(Rarity.EPIC));
    /** The Justiciar, the Uniqueness of the Justiciar Pathway: a brass longsword (item/artifacts/Justiciar). */
    public static final RegistryObject<Item> JUSTICIAR = net.lukario.circleofinevitability.item.artifacts.Justiciar.UNIQUENESS
            .register(ITEMS, properties(net.lukario.circleofinevitability.item.artifacts.Justiciar.ID).rarity(Rarity.EPIC));
    /** The Death Lantern, the Uniqueness of the Death Pathway: a soul lantern, awake in the off hand
     *  (item/artifacts/death/DeathLantern). */
    public static final RegistryObject<Item> DEATH_LANTERN = net.lukario.circleofinevitability.item.artifacts.death.DeathLantern.UNIQUENESS
            .register(ITEMS, properties(net.lukario.circleofinevitability.item.artifacts.death.DeathLantern.ID).rarity(Rarity.EPIC));
    /** The Key With No Door, the Uniqueness of the Door Pathway: a starlight key that answers R from
     *  anywhere on you (item/artifacts/door/DoorUniqueness). */
    public static final RegistryObject<Item> DOOR = net.lukario.circleofinevitability.item.artifacts.door.DoorUniqueness.UNIQUENESS
            .register(ITEMS, properties(net.lukario.circleofinevitability.item.artifacts.door.DoorUniqueness.ID).rarity(Rarity.EPIC));
    /** The Fool's Mask, the Uniqueness of the Fool Pathway: a blank white clown mask worn on the
     *  head, nothing to cast (item/artifacts/fool/Fool). */
    public static final RegistryObject<Item> FOOL = net.lukario.circleofinevitability.item.artifacts.fool.Fool.UNIQUENESS
            .register(ITEMS, properties(net.lukario.circleofinevitability.item.artifacts.fool.Fool.ID).rarity(Rarity.EPIC));
    /** The Hanged Man, the Uniqueness of the Hanged Man Pathway: a pale leather glove that keeps the souls of the
     *  Beyonders you kill (item/artifacts/uniqueness/hanged_man/HangedMan). */
    public static final RegistryObject<Item> HANGED_MAN = net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedMan.UNIQUENESS
            .register(ITEMS, properties(net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedMan.ID).rarity(Rarity.EPIC));
    /** The Wheel of Fortune, the Uniqueness of the Wheel Of Fortune (Wheel of Fortune) Pathway: a bone die with Luck, Hex,
     *  Fortune and Misfortune bars, awake in either hand (item/artifacts/uniqueness/wheel_of_fortune/WheelOfFortune). */
    public static final RegistryObject<Item> WHEEL_OF_FORTUNE = net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortune.UNIQUENESS
            .register(ITEMS, properties(net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortune.ID).rarity(Rarity.EPIC));
    /** The Mist Sphere, the Uniqueness of the Broker (Chaos Mist) Pathway: a glass sphere of shifting white fog, with
     *  contracts, a Gray bar and the Vortex, awake in either hand (item/artifacts/uniqueness/chaos_mist/ChaosMist). */
    public static final RegistryObject<Item> CHAOS_MIST = net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMist.UNIQUENESS
            .register(ITEMS, properties(net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMist.ID).rarity(Rarity.EPIC));

    /** The Last Hourglass, the Uniqueness of the Second Law Pathway: cracked glass and grey living sand, sealed or
     *  unsealed, nothing to cast (item/artifacts/uniqueness/last_hourglass/LastHourglass). */
    public static final RegistryObject<Item> LAST_HOURGLASS = net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass.LastHourglass.UNIQUENESS
            .register(ITEMS, properties(net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass.LastHourglass.ID).rarity(Rarity.EPIC));

    /** The Fate Spindle, the Uniqueness of the Eternal Edict Pathway: a spindle of shining threads with an eye carved in
     *  its head, sealed or unsealed, awake in either hand (item/artifacts/uniqueness/fate_spindle/FateSpindle). */
    public static final RegistryObject<Item> FATE_SPINDLE = net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.FateSpindle.UNIQUENESS
            .register(ITEMS, properties(net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.FateSpindle.ID).rarity(Rarity.EPIC));

    /** The Monocle, worn in the helmet slot (item/artifacts/MonocleItem). */
    public static final RegistryObject<Item> MONOCLE = ITEMS.register("monocle",
            () -> new net.lukario.circleofinevitability.item.artifacts.MonocleItem(properties("monocle")
                    .rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> INEVITABILITY_CORE = ITEMS.register("inevitability_core",
            () -> new Item(properties("inevitability_core").rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> INEVITABILITY_HELMET = armor("inevitability_helmet", net.minecraft.world.item.equipment.ArmorType.HELMET);
    public static final RegistryObject<Item> INEVITABILITY_CHESTPLATE = armor("inevitability_chestplate", net.minecraft.world.item.equipment.ArmorType.CHESTPLATE);
    public static final RegistryObject<Item> INEVITABILITY_LEGGINGS = armor("inevitability_leggings", net.minecraft.world.item.equipment.ArmorType.LEGGINGS);
    public static final RegistryObject<Item> INEVITABILITY_BOOTS = armor("inevitability_boots", net.minecraft.world.item.equipment.ArmorType.BOOTS);

    public static final RegistryObject<Item> UNSHADOWED_CORE = ITEMS.register("unshadowed_core",
            () -> new Item(properties("unshadowed_core").rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> UNSHADOWED_HELMET = unshadowed("unshadowed_helmet", net.minecraft.world.item.equipment.ArmorType.HELMET);
    public static final RegistryObject<Item> UNSHADOWED_CHESTPLATE = unshadowed("unshadowed_chestplate", net.minecraft.world.item.equipment.ArmorType.CHESTPLATE);
    public static final RegistryObject<Item> UNSHADOWED_LEGGINGS = unshadowed("unshadowed_leggings", net.minecraft.world.item.equipment.ArmorType.LEGGINGS);
    public static final RegistryObject<Item> UNSHADOWED_BOOTS = unshadowed("unshadowed_boots", net.minecraft.world.item.equipment.ArmorType.BOOTS);

    public static final RegistryObject<Item> GRAY_FOG_CORE = ITEMS.register("gray_fog_core",
            () -> new Item(properties("gray_fog_core").rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> GRAY_FOG_HELMET = grayFog("gray_fog_helmet", net.minecraft.world.item.equipment.ArmorType.HELMET);
    public static final RegistryObject<Item> GRAY_FOG_CHESTPLATE = grayFog("gray_fog_chestplate", net.minecraft.world.item.equipment.ArmorType.CHESTPLATE);
    public static final RegistryObject<Item> GRAY_FOG_LEGGINGS = grayFog("gray_fog_leggings", net.minecraft.world.item.equipment.ArmorType.LEGGINGS);
    public static final RegistryObject<Item> GRAY_FOG_BOOTS = grayFog("gray_fog_boots", net.minecraft.world.item.equipment.ArmorType.BOOTS);

    public static final RegistryObject<Item> DEATH_CORE = ITEMS.register("death_core",
            () -> new Item(properties("death_core").rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> DEATH_HELMET = death("death_helmet", net.minecraft.world.item.equipment.ArmorType.HELMET);
    public static final RegistryObject<Item> DEATH_CHESTPLATE = death("death_chestplate", net.minecraft.world.item.equipment.ArmorType.CHESTPLATE);
    public static final RegistryObject<Item> DEATH_LEGGINGS = death("death_leggings", net.minecraft.world.item.equipment.ArmorType.LEGGINGS);
    public static final RegistryObject<Item> DEATH_BOOTS = death("death_boots", net.minecraft.world.item.equipment.ArmorType.BOOTS);

    private static RegistryObject<Item> armor(String name, net.minecraft.world.item.equipment.ArmorType type) {
        return ITEMS.register(name, () -> new net.lukario.circleofinevitability.item.armor.TentacleArmorItem(
                properties(name).rarity(Rarity.EPIC), net.lukario.circleofinevitability.item.armor.InevitabilityArmor.MATERIAL,
                type, net.lukario.circleofinevitability.item.armor.InevitabilityArmor.SET));
    }
    private static RegistryObject<Item> unshadowed(String name, net.minecraft.world.item.equipment.ArmorType type) {
        return ITEMS.register(name, () -> new net.lukario.circleofinevitability.item.armor.TentacleArmorItem(
                properties(name).rarity(Rarity.EPIC), net.lukario.circleofinevitability.item.armor.UnshadowedArmor.MATERIAL,
                type, net.lukario.circleofinevitability.item.armor.UnshadowedArmor.SET));
    }
    private static RegistryObject<Item> grayFog(String name, net.minecraft.world.item.equipment.ArmorType type) {
        return ITEMS.register(name, () -> new net.lukario.circleofinevitability.item.armor.TentacleArmorItem(
                properties(name).rarity(Rarity.EPIC), net.lukario.circleofinevitability.item.armor.GrayFogArmor.MATERIAL,
                type, net.lukario.circleofinevitability.item.armor.GrayFogArmor.SET));
    }
    private static RegistryObject<Item> death(String name, net.minecraft.world.item.equipment.ArmorType type) {
        return ITEMS.register(name, () -> new net.lukario.circleofinevitability.item.armor.TentacleArmorItem(
                properties(name).rarity(Rarity.EPIC)
                        .component(net.minecraft.core.component.DataComponents.UNBREAKABLE, net.minecraft.util.Unit.INSTANCE),
                net.lukario.circleofinevitability.item.armor.DeathArmor.MATERIAL,
                type, net.lukario.circleofinevitability.item.armor.DeathArmor.SET));
    }

    public static final RegistryObject<BlockItem> RITUAL_TABLE = ITEMS.register("ritual_table", () ->
            new BlockItem(RitualTableBlock.TABLE.get(), properties("ritual_table").useBlockDescriptionPrefix()));

    public static final RegistryObject<Item> SACRIFICIAL_KNIFE = ITEMS.register("sacrificial_knife", () ->
            new SacrificialKnifeItem(properties("sacrificial_knife").sword(ToolMaterial.IRON, 1.0F, -2.2F).durability(128)
                    .component(DataComponents.LORE, new ItemLore(List.of(
                            Component.translatable("tooltip.circle_of_inevitability.sacrificial_knife"))))));

    public static final RegistryObject<Item> MOB_BLOOD_VIAL = ITEMS.register("mob_blood_vial",
            () -> new MobBloodVialItem(bloodVialProperties("mob_blood_vial")));
    public static final RegistryObject<Item> RITUAL_BLOOD_VIAL = bloodVial("ritual_blood_vial");

    private static RegistryObject<Item> bloodVial(String name) {
        return ITEMS.register(name, () -> new Item(bloodVialProperties(name)));
    }

    private static Item.Properties bloodVialProperties(String name) {
        return properties(name).stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)
                .component(DataComponents.LORE, new ItemLore(List.of(
                        Component.translatable("tooltip.circle_of_inevitability." + name))));
    }

    // What a Broker's contacts sell, and the copy of a Shadow Contract (the Chaos Mist Pathway: chaos_mist/ChaosMistPathwayContacts)
    /** The special bullets (item/revolver/SpecialBullet says what a new one needs). */
    public static final RegistryObject<Item> LIFE_DRINKING_BULLET = bullet("life_drinking_bullet", "life", () -> ChaosMistPathwayBullets::drink);
    public static final RegistryObject<Item> IMPLOSION_BULLET = bullet("implosion_bullet", "implosion", () -> ChaosMistPathwayBullets::implode);
    public static final RegistryObject<Item> IMPREGNATING_BULLET = bullet("impregnating_bullet", "impregnating", () -> ChaosMistPathwayBullets::conceive);
    public static final RegistryObject<Item> POISON_BULLET = bullet("poison_bullet", "poison", () -> ChaosMistPathwayBullets::poison);
    public static final RegistryObject<Item> PUTRID_BULLET = bullet("putrid_bullet", "putrid", () -> ChaosMistPathwayBullets::putrefy);
    public static final RegistryObject<Item> WEAKENING_BULLET = bullet("weakening_bullet", "weakening", () -> ChaosMistPathwayBullets::weaken);
    public static final RegistryObject<Item> DEPRIVATION_BULLET = bullet("deprivation_bullet", "deprivation", () -> ChaosMistPathwayBullets::deprive);

    private static RegistryObject<Item> bullet(String name, String model, java.util.function.Supplier<RevolverRound> effect) {
        return ITEMS.register(name, () -> new SpecialBullet(good(name).stacksTo(16), model, effect.get()));
    }

    public static final RegistryObject<Item> SUBSTITUTE_FIGURINE = ITEMS.register("substitute_figurine", () ->
            new net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathwayGoods.SubstituteFigurine(good("substitute_figurine").stacksTo(1)));
    public static final RegistryObject<Item> COUNTERFEIT_EXIT = ITEMS.register("counterfeit_exit", () ->
            new net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathwayGoods.CounterfeitExit(good("counterfeit_exit").stacksTo(1)));
    public static final RegistryObject<Item> SOUL_CONTRACT = ITEMS.register("soul_contract", () ->
            new net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.SoulContractItem(good("soul_contract").stacksTo(1)));

    // One creature's destiny, drawn out by an Eternal Edict (blade_of_fate/DestinyThread)
    public static final RegistryObject<Item> DESTINY_THREAD = ITEMS.register("destiny_thread", () ->
            new net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.DestinyThread(properties("destiny_thread")
                    .stacksTo(1).rarity(Rarity.RARE).component(DataComponents.LORE, new ItemLore(List.of(
                            Component.translatable("tooltip.circle_of_inevitability.destiny_thread"),
                            Component.translatable("tooltip.circle_of_inevitability.destiny_thread.use"),
                            Component.translatable("tooltip.circle_of_inevitability.destiny_thread.snaps"))))));

    // What a Tail Devourer cuts out of creatures and cooks: one item each that remembers what it is (tail_devourer/Cuts, Dishes)
    public static final RegistryObject<Item> TAIL_DEVOURER_CUT = ITEMS.register("tail_devourer_cut", () ->
            new net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerCutItem(properties("tail_devourer_cut")));
    public static final RegistryObject<Item> TAIL_DEVOURER_DISH = ITEMS.register("tail_devourer_dish", () ->
            new net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerDishItem(properties("tail_devourer_dish")
                    .stacksTo(16).rarity(Rarity.UNCOMMON).component(DataComponents.CONSUMABLE, net.minecraft.world.item.component.Consumable.builder().build())));

    // What a Chaos Primogenitor grows and brews: one item each that remembers what it is (chaos_primogenitor/Herbs). A nest, and an egg
    public static final RegistryObject<Item> PRIMOGENITOR_HERB = ITEMS.register("primogenitor_herb", () ->
            new net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorHerbItem(properties("primogenitor_herb")));
    public static final RegistryObject<Item> PRIMOGENITOR_BOTTLE = ITEMS.register("primogenitor_bottle", () ->
            new net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorBottleItem(properties("primogenitor_bottle")
                    .stacksTo(16).rarity(Rarity.UNCOMMON).component(DataComponents.CONSUMABLE, net.minecraft.world.item.component.Consumables.defaultDrink().build())));
    public static final RegistryObject<Item> PRIMOGENITOR_NEST = ITEMS.register("primogenitor_nest", () ->
            new net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorNestItem(good("primogenitor_nest").stacksTo(16)
                    .food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(4).saturationModifier(0.6f).alwaysEdible().build())));
    public static final RegistryObject<Item> PRIMOGENITOR_EGG = ITEMS.register("primogenitor_egg", () ->
            new net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorEggItem(good("primogenitor_egg").stacksTo(1)));

    // Door pathway, key 6: a power in a drop of glass, on an arrow, and a creature that is a toy
    public static final RegistryObject<Item> STAR_CHARM = ITEMS.register("star_charm", () ->
            new net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.StarCharmItem(good("star_charm").stacksTo(1)));
    public static final RegistryObject<Item> STAR_ARROW = ITEMS.register("star_arrow", () ->
            new net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.StarArrowItem(good("star_arrow").stacksTo(1)));
    public static final RegistryObject<Item> DOOR_TOY = ITEMS.register("door_toy", () ->
            new net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorToyItem(good("door_toy").stacksTo(1)));

    private static Item.Properties good(String name) {
        return properties(name).rarity(Rarity.UNCOMMON).component(DataComponents.LORE, new ItemLore(List.of(
                Component.translatable("tooltip.circle_of_inevitability." + name))));
    }

    // Spirituality potions and totems, one item per tier (item/spirit/SpiritBoost)
    static {
        net.lukario.circleofinevitability.item.spirit.SpiritBoost.register(ITEMS, ModItems::properties);
    }

    /** What a revolver is loaded with. Anything in the item tag revolver_ammo works. */
    public static final RegistryObject<Item> REVOLVER_BULLET = ITEMS.register("revolver_bullet", () -> new Item(properties("revolver_bullet")));

    // revolver_1.. and backpack_1.., one item per tier (item/revolver/RevolverItem.TIERS, item/backpack/BackpackItem.ROWS)
    static {
        net.lukario.circleofinevitability.item.revolver.RevolverItem.register(ITEMS, ModItems::properties);
        net.lukario.circleofinevitability.item.backpack.BackpackItem.register(ITEMS, ModItems::properties);
    }

    // For the structures in the world (structure/ModStructures)
    public static final RegistryObject<Item> WARDEN_CANDLE = ITEMS.register("warden_candle",
            () -> new net.lukario.circleofinevitability.structure.CandleItem(properties("warden_candle")));
    public static final RegistryObject<Item> RUMOR = ITEMS.register("rumor",
            () -> new net.lukario.circleofinevitability.structure.RumorItem(properties("rumor").stacksTo(16).rarity(Rarity.UNCOMMON)));

    // The Spirit Forge (item/spirit_forge): spirit_dagger .. spirit_spear, the stations, shards and ingots
    static {
        net.lukario.circleofinevitability.item.spirit_forge.SpiritWeapons.register(ITEMS, ModItems::properties);
        net.lukario.circleofinevitability.item.spirit_forge.station.ForgeStations.registerItems(ITEMS, ModItems::properties);
        net.lukario.circleofinevitability.item.spirit_forge.SpiritMaterials.registerItems(ITEMS, ModItems::properties);
        net.lukario.circleofinevitability.item.spirit_forge.Blueprints.register(ITEMS, ModItems::properties);
        net.lukario.circleofinevitability.item.spirit_forge.ForgingBooks.register(ITEMS, ModItems::properties);
    }

    private ModItems() {}

    /** Properties with the item's id already set (the name is the one given to ITEMS.register). */
    public static Item.Properties properties(String name) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, name)));
    }

    public static void register(BusGroup eventBus) {
        ITEMS.register(eventBus);
    }
}
