package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.item.ModDataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * The forged spirit weapons: what every other part of the Spirit Forge asks about them. STUB, part 1 is building it;
 * the signatures stay.
 */
public final class SpiritWeapons {

    /** spirit_dagger, spirit_sword, ... */
    public static final Map<WeaponType, RegistryObject<Item>> ITEMS = new EnumMap<>(WeaponType.class);

    private SpiritWeapons() {}

    public static void register(DeferredRegister<Item> items, Function<String, Item.Properties> properties) {
        for (WeaponType type : WeaponType.values())
            ITEMS.put(type, items.register(type.itemId(), () -> new SpiritWeaponItem(type,
                    properties.apply(type.itemId()).stacksTo(1).rarity(Rarity.RARE))));
    }

    /** What it is, or null when it is no forged weapon. Server and client. */
    public static @Nullable ForgedWeapon of(ItemStack stack) { return stack.get(ModDataComponents.FORGED_WEAPON.get()); }
    public static boolean isForged(ItemStack stack) { return of(stack) != null; }
    /** The forged weapon in the main hand, or an empty stack. */
    public static ItemStack held(Player player) {
        ItemStack stack = player.getMainHandItem();
        return isForged(stack) ? stack : ItemStack.EMPTY;
    }

    public static ItemStack make(WeaponType type, int sequence, Quality quality, ForgedWeapon.@Nullable Temper temper, Hilt hilt, String maker) {
        ItemStack stack = new ItemStack(ITEMS.get(type).get());
        stack.set(ModDataComponents.FORGED_WEAPON.get(),
                new ForgedWeapon(type, sequence, quality, Optional.ofNullable(temper), hilt, maker, "", false));
        return stack;
    }

    public static boolean awake(ItemStack stack) {
        ForgedWeapon weapon = of(stack);
        return weapon != null && weapon.awake();
    }

    /** Wakes it or puts it to sleep. No check of who holds it and what they have left. */
    public static void setAwake(ItemStack stack, boolean awake) {
        ForgedWeapon weapon = of(stack);
        if (weapon != null) stack.set(ModDataComponents.FORGED_WEAPON.get(), weapon.withAwake(awake));
    }

    /** The damage its metal does, asleep or awake. */
    public static float metalDamage(ForgedWeapon weapon) { return weapon.tier().asleep() * weapon.type().damage(); }
    /** What each hit adds while it is awake, before its temper. */
    public static float spiritDamage(ForgedWeapon weapon) {
        return weapon.tier().spirit() * weapon.type().damage() * weapon.quality().spirit();
    }
    /** What one landed hit costs this player while it is awake. */
    public static float hitCost(Player player, ForgedWeapon weapon) {
        return weapon.tier().hitCost() * weapon.type().costShare() * Tempers.costFactor(player, weapon);
    }

    /**
     * A hit made by a move or a chain rather than by the vanilla click: 'share' of a full charged hit (metal and, when awake,
     * spirit damage), with the temper and the hit cost of one hit. False when it did nothing.
     */
    public static boolean strike(ServerPlayer player, LivingEntity target, ItemStack stack, float share) { return false; }
    /** The next hit of this player with a dagger counts as from behind (Shadow Step), for so many ticks. */
    public static void nextFromBehind(ServerPlayer player, int ticks) {}

    /** What the creative tab shows of them. */
    public static List<ItemStack> samples() {
        List<ItemStack> all = new ArrayList<>();
        for (WeaponType type : WeaponType.values())
            for (int sequence = 9; sequence >= 0; sequence--) all.add(make(type, sequence, Quality.SOUND, null, Hilt.LEATHER, ""));
        return all;
    }
}
