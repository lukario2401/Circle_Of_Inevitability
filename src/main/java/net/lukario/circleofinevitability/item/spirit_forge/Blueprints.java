package net.lukario.circleofinevitability.item.spirit_forge;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The blueprints: spirit_blueprint_dagger, spirit_blueprint_sword, ... A right click teaches the weapon for good (death does not
 * take it) and uses the blueprint up. Only the server knows what a player has learned.
 *
 * <p>Every WeaponType has one by itself; a new one needs its name in lang, its item model, and a chest to find it in (loot_table/chests).
 */
public final class Blueprints extends Item {

    /** The blueprint of each weapon, by its weapon. */
    public static final Map<WeaponType, RegistryObject<Item>> ITEMS = new EnumMap<>(WeaponType.class);

    private static final String KEY = "circle_of_inevitability_blueprints";

    public static void register(DeferredRegister<Item> items, Function<String, Item.Properties> properties) {
        for (WeaponType weapon : WeaponType.values()) {
            String name = "spirit_blueprint_" + weapon.id();
            ITEMS.put(weapon, items.register(name, () -> new Blueprints(weapon, properties.apply(name).stacksTo(1).rarity(Rarity.UNCOMMON))));
        }
    }

    /** The weapon it teaches. */
    public final WeaponType weapon;

    private Blueprints(WeaponType weapon, Properties properties) {
        super(properties);
        this.weapon = weapon;
    }

    // ---- what a player knows

    /** True if this player may forge it. Ask on the server. */
    public static boolean knows(Player player, WeaponType weapon) {
        return list(player).contains(StringTag.valueOf(weapon.id()));
    }

    /** Teaches it for good. False: they knew it. */
    public static boolean learn(Player player, WeaponType weapon) {
        if (knows(player, weapon)) return false;
        ListTag list = list(player);
        list.add(StringTag.valueOf(weapon.id()));
        save(player, list);
        return true;
    }

    /** False: they did not know it. */
    public static boolean forget(Player player, WeaponType weapon) {
        ListTag list = list(player);
        if (!list.removeIf(one -> one.equals(StringTag.valueOf(weapon.id())))) return false;
        save(player, list);
        return true;
    }

    /** Every weapon they know. */
    public static Set<WeaponType> known(Player player) {
        Set<WeaponType> all = EnumSet.noneOf(WeaponType.class);
        for (WeaponType weapon : WeaponType.values()) if (knows(player, weapon)) all.add(weapon);
        return all;
    }

    private static ListTag list(Player player) {
        return player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG).getListOrEmpty(KEY);
    }

    private static void save(Player player, ListTag list) {
        CompoundTag data = player.getPersistentData();
        CompoundTag kept = data.getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);        // the part a death does not wipe
        kept.put(KEY, list);
        data.put(ServerPlayer.PERSISTED_NBT_TAG, kept);
    }

    // ---- the item

    @Override
    public InteractionResult use(Level world, Player user, InteractionHand hand) {
        if (!(user instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        if (!learn(player, weapon)) {
            player.sendSystemMessage(Component.translatable("message.circle_of_inevitability.spirit_blueprint.known", weaponName()).withStyle(ChatFormatting.GRAY));
            return InteractionResult.FAIL;
        }
        ServerLevel level = player.level();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1, 1.2f);
        level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.5, player.getZ(), 40, .4, .5, .4, .6);
        player.sendSystemMessage(Component.translatable("message.circle_of_inevitability.spirit_blueprint.learned", weaponName()).withStyle(ChatFormatting.GOLD));
        player.getItemInHand(hand).consume(1, player);
        return InteractionResult.SUCCESS_SERVER;
    }

    private Component weaponName() {
        return Component.translatable("item.circle_of_inevitability." + weapon.itemId());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("tooltip.circle_of_inevitability.spirit_blueprint.teaches", weaponName()).withStyle(ChatFormatting.GRAY));
        lines.accept(Component.translatable("tooltip.circle_of_inevitability.spirit_blueprint.use").withStyle(ChatFormatting.DARK_GRAY));
    }
}
