package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * KeptSouls: a player keeps the souls of creatures they killed, by kind, and can call them back as servants (the Dark
 * Angel's Depraved Dependents; any summoner can use it). Souls are saved on the player and kept through death.
 *
 *   KeptSouls.keep(player, "my_store", victim, 6)     // keeps its kind; full: the oldest soul makes room
 *   KeptSouls.souls(player, "my_store")               // the kinds kept, oldest first ("minecraft:zombie", ...)
 *   KeptSouls.takeNewest(player, "my_store")          // the newest kind, removed (null if none)
 *   KeptSouls.put(player, "my_store", type, 6)        // a soul back in (a servant recalled)
 *   KeptSouls.typeOf("minecraft:zombie")              // the EntityType of a Mob, or null
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class KeptSouls {

    private static final String TAG = "circle_of_inevitability_kept_souls";

    private KeptSouls() {}

    /** Keeps the soul of a creature just killed. False if it is no Mob (a player has no kind to call back). */
    public static boolean keep(Player player, String store, LivingEntity victim, int cap) {
        if (!(victim instanceof Mob)) return false;
        return put(player, store, victim.getType(), cap);
    }

    /** Puts a soul of 'type' in. Full: the oldest one makes room. False if 'cap' is 0. */
    public static boolean put(Player player, String store, EntityType<?> type, int cap) {
        if (cap <= 0) return false;
        List<String> souls = souls(player, store);
        souls.add(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
        while (souls.size() > cap) souls.remove(0);
        save(player, store, souls);
        return true;
    }

    /** The kinds kept, oldest first. A new list: changing it changes nothing. */
    public static List<String> souls(Player player, String store) {
        String joined = data(player).getStringOr(store, "");
        List<String> souls = new ArrayList<>();
        if (!joined.isEmpty()) for (String one : joined.split(",")) if (!one.isBlank()) souls.add(one);
        return souls;
    }

    public static int count(Player player, String store) {
        return souls(player, store).size();
    }

    /** The newest soul, taken out; null if there is none. */
    public static String takeNewest(Player player, String store) {
        List<String> souls = souls(player, store);
        if (souls.isEmpty()) return null;
        String newest = souls.remove(souls.size() - 1);
        save(player, store, souls);
        return newest;
    }

    /** Drops the oldest souls past 'cap' (after a Sequence was lost). */
    public static void trim(Player player, String store, int cap) {
        List<String> souls = souls(player, store);
        while (souls.size() > Math.max(0, cap)) souls.remove(0);
        save(player, store, souls);
    }

    public static void clear(Player player, String store) {
        data(player).remove(store);
    }

    /** The type saved as 'id', or null if it is unknown. Only Mobs are ever kept (keep checks), so it is a Mob's. */
    @SuppressWarnings("unchecked")
    public static EntityType<? extends Mob> typeOf(String id) {
        Identifier key = Identifier.tryParse(id);
        if (key == null) return null;
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(key);
        if (type == null || !BuiltInRegistries.ENTITY_TYPE.getKey(type).equals(key)) return null;
        return (EntityType<? extends Mob>) type;
    }

    private static void save(Player player, String store, List<String> souls) {
        if (souls.isEmpty()) data(player).remove(store);
        else data(player).putString(store, String.join(",", souls));
    }

    private static CompoundTag data(Player player) {
        CompoundTag all = player.getPersistentData();
        if (!all.contains(TAG)) all.put(TAG, new CompoundTag());
        return all.getCompoundOrEmpty(TAG);
    }

    /** The souls go with the player into their new body. */
    @SubscribeEvent
    public static void onKeptSoulsClone(PlayerEvent.Clone event) {
        CompoundTag before = event.getOriginal().getPersistentData();
        if (before.contains(TAG)) event.getEntity().getPersistentData().put(TAG, before.getCompoundOrEmpty(TAG).copy());
    }
}
