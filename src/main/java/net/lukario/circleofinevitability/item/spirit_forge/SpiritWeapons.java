package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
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
 * The forged spirit weapons: everything other code asks about them.
 *
 *   ItemStack sword = SpiritWeapons.make(WeaponType.SWORD, 5, Quality.FINE, null, Hilt.BONE, "Klein");
 *   ForgedWeapon weapon = SpiritWeapons.of(stack);            // null: no forged weapon
 *   ItemStack held = SpiritWeapons.held(player);              // the one in the main hand, or an empty stack
 *   SpiritWeapons.wake(player, stack);   SpiritWeapons.sleep(player, stack, true);       // as sneak + right click does
 *   SpiritWeapons.strike(player, target, stack, 1.5f);        // a hit of a move: half again a full hit, spirit damage, temper and cost
 *
 * What a weapon is stands in ForgedWeapon, its numbers in WeaponType and IngotTier. Its hits: SpiritWeaponHits. What it drains while it is
 * carried: SpiritWeaponEvents. Numbers and tables: docs/SPIRIT_FORGE.md. Try one: /spiritforge give sword 5
 */
public final class SpiritWeapons {

    /** spirit_dagger, spirit_sword, ... */
    public static final Map<WeaponType, RegistryObject<Item>> ITEMS = new EnumMap<>(WeaponType.class);

    /** While a weapon is awake its holder's spirituality comes back at this share. */
    public static final float RECOVERY_AWAKE = .5f;

    /**
     * Who starts the swings and picks who else a swing hits. False: this package does (AttackChains.onSwing is called for it, a sword and a
     * scythe hit those around the target). True: AttackChains does both by itself, so nothing here does it a second time; it sets this once.
     */
    public static boolean chainsLeadSwings = false;

    /** chainsLeadSwings, for this player (AttackChains.letThrough: a test whose attacks land at once). */
    static boolean chainsLead(Player player) { return chainsLeadSwings && !AttackChains.letsThrough(player); }

    /** How well they take enchantments at the table: as iron does. */
    private static final int ENCHANTABILITY = 14;
    /** What a player's own hand does and reaches without any weapon: what the item's modifiers are added to. */
    private static final float BARE_DAMAGE = 1f, BARE_SPEED = 4f, BARE_REACH = 3f;
    private static final Identifier REACH_ID = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "spirit_weapon_reach");
    private static final Identifier WALKING_ID = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "spirit_weapon_walking");

    private SpiritWeapons() {}

    public static void register(DeferredRegister<Item> items, Function<String, Item.Properties> properties) {
        for (WeaponType type : WeaponType.values())
            ITEMS.put(type, items.register(type.itemId(), () -> new SpiritWeaponItem(type,
                    properties.apply(type.itemId()).stacksTo(1).rarity(Rarity.RARE).enchantable(ENCHANTABILITY))));
    }

    // =========================
    // What it is
    // =========================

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
        dress(stack, new ForgedWeapon(type, Math.clamp(sequence, 0, 9), quality, Optional.ofNullable(temper), hilt, maker, "", false));
        return stack;
    }

    /** Changes what it is (a new name, say) and nothing else. Every change of the component goes through here. */
    public static void set(ItemStack stack, ForgedWeapon weapon) {
        stack.set(ModDataComponents.FORGED_WEAPON.get(), weapon);
        SpiritForgeLook.paint(stack);
    }

    /** Makes the stack this weapon, with the damage, speed and reach that go with it. */
    static void dress(ItemStack stack, ForgedWeapon weapon) {
        WeaponType type = weapon.type();
        var stats = ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, metalDamage(weapon) - BARE_DAMAGE,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, type.hitsPerSecond() - BARE_SPEED,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        if (type.reach() != BARE_REACH) stats.add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(REACH_ID, type.reach() - BARE_REACH,
                AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        if (type.walking() != 0) stats.add(Attributes.MOVEMENT_SPEED, new AttributeModifier(WALKING_ID, type.walking(),
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.MAINHAND);
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, stats.build());
        stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        if (type == WeaponType.SPEAR) {                             // its charge is the vanilla spear's, of the same metal
            ItemStack vanilla = new ItemStack(switch (weapon.tier().metal()) {
                case IRON -> Items.IRON_SPEAR;
                case DIAMOND -> Items.DIAMOND_SPEAR;
                case NETHERITE -> Items.NETHERITE_SPEAR;
            });
            copy(vanilla, stack, DataComponents.KINETIC_WEAPON);
            copy(vanilla, stack, DataComponents.USE_EFFECTS);
        }
        set(stack, weapon);
    }

    private static <T> void copy(ItemStack from, ItemStack to, DataComponentType<T> what) {
        T value = from.get(what);
        if (value != null) to.set(what, value);
    }

    // =========================
    // Awake and asleep
    // =========================

    public static boolean awake(ItemStack stack) {
        ForgedWeapon weapon = of(stack);
        return weapon != null && weapon.awake();
    }

    /** Wakes it or puts it to sleep. No check of who holds it and what they have left. */
    public static void setAwake(ItemStack stack, boolean awake) {
        ForgedWeapon weapon = of(stack);
        if (weapon != null && weapon.awake() != awake) set(stack, weapon.withAwake(awake));
    }

    /** As sneak + right click wakes it: with its sound and message. False when they have no spirituality to give it. */
    public static boolean wake(ServerPlayer player, ItemStack stack) {
        if (!isForged(stack) || awake(stack)) return false;
        if (!player.isCreative() && SoulCore.getSpirituality(player) <= 0) {
            player.sendOverlayMessage(Component.translatable("message.circle_of_inevitability.spirit_weapon.no_spirituality").withStyle(ChatFormatting.GRAY));
            return false;
        }
        setAwake(stack, true);
        player.sendOverlayMessage(Component.translatable("message.circle_of_inevitability.spirit_weapon.wakes", stack.getHoverName()).withStyle(ChatFormatting.AQUA));
        Spells.sound(player.level(), player.position(), SoundEvents.BEACON_ACTIVATE, .7f, 1.6f);
        Spells.sound(player.level(), player.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1f, .8f);
        return true;
    }

    /** Puts it to sleep with its sound and message. ranOut: because there was nothing left to feed it. */
    public static void sleep(ServerPlayer player, ItemStack stack, boolean ranOut) {
        if (!awake(stack)) return;
        setAwake(stack, false);
        player.sendOverlayMessage(Component.translatable("message.circle_of_inevitability.spirit_weapon." + (ranOut ? "runs_out" : "sleeps"), stack.getHoverName())
                .withStyle(ChatFormatting.GRAY));
        Spells.sound(player.level(), player.position(), SoundEvents.BEACON_DEACTIVATE, .7f, ranOut ? 1f : 1.5f);
    }

    /** Every awake weapon they carry, in the hands and anywhere else in the inventory. */
    public static List<ItemStack> awakeOnes(Player player) {
        List<ItemStack> found = new ArrayList<>();
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (awake(stack)) found.add(stack);
        }
        return found;
    }

    /** What their spirituality recovery is multiplied by: half while they carry an awake weapon, however many. */
    public static float recoveryFactor(Player player) {
        return awakeOnes(player).isEmpty() ? 1f : RECOVERY_AWAKE;
    }

    // =========================
    // The numbers
    // =========================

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

    /** How many seconds a full bar of this Sequence keeps a weapon of the same Sequence awake, without any fighting. */
    public static float secondsIdle(int sequence) { return lasts(sequence, 0); }

    /** The same with constant, fully charged hits of this weapon. */
    public static float secondsFighting(int sequence, WeaponType type) {
        return lasts(sequence, IngotTier.of(sequence).hitCost() * type.costShare() * type.hitsPerSecond());
    }

    private static float lasts(int sequence, float hitsPerSecondCost) {
        float lost = IngotTier.of(sequence).drainPerSecond() + hitsPerSecondCost - Beyonder.spiritualityRegenPerTick(sequence) * 20 * RECOVERY_AWAKE;
        return lost <= 0 ? Float.POSITIVE_INFINITY : Beyonder.maxSpirituality(sequence) / lost;
    }

    // =========================
    // Hits of moves and chains
    // =========================

    /**
     * A hit made by a move or a chain rather than by the vanilla click: 'share' of a full charged hit (metal and, when awake,
     * spirit damage), with the temper and the hit cost of one hit. False when it did nothing.
     *
     * Several strikes in one tick, or together with the click's own hit, are one swing: only the first that lands is paid for. It is not
     * swallowed by the short invulnerability after another hit. Called from inside another strike (by a temper) it does nothing.
     */
    public static boolean strike(ServerPlayer player, LivingEntity target, ItemStack stack, float share) {
        return SpiritWeaponHits.strike(player, target, stack, share, false);
    }
    /** The same for a hit that is paid for already: each hit of a signature move (SignatureMoves.Cast.strike). It costs nothing, now or for others this tick. */
    static boolean strikeFree(ServerPlayer player, LivingEntity target, ItemStack stack, float share) {
        return SpiritWeaponHits.strike(player, target, stack, share, true);
    }
    /** The next hit of this player with a dagger counts as from behind (Shadow Step), for so many ticks. */
    public static void nextFromBehind(ServerPlayer player, int ticks) { SpiritWeaponHits.nextFromBehind(player, ticks); }

    /** What the creative tab shows of them. */
    public static List<ItemStack> samples() {
        List<ItemStack> all = new ArrayList<>();
        for (WeaponType type : WeaponType.values())
            for (int sequence = 9; sequence >= 0; sequence--) all.add(make(type, sequence, Quality.SOUND, null, Hilt.LEATHER, ""));
        return all;
    }
}
