package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * KillMemory: the mobs a player killed lately (what kind, a baby or not, what it held), kept through death, relog and
 * restart. For anything that calls back a player's past fights (a projection of a slain mob, a trophy, a "you have
 * killed this kind before" bonus). Fallen is the other one: Fallen keeps where bodies lie for 20 s, for anyone.
 *
 *   KillMemory.Kill kill = KillMemory.pick(player, random, KillMemory::fights);   // a random monster they killed, or null
 *   List<KillMemory.Kill> all = KillMemory.recent(player);                         // newest first, at most KEEP
 *   KillMemory.remember(player, victim);                                           // write one down yourself (a test, a kill by an ability)
 *   KillMemory.forget(player);                                                     // wipe them all
 *   kill.type(); kill.baby(); kill.mainHand(); kill.offHand(); kill.tick();         // what it was (items: plain copies, one each)
 *
 * Written down on its own: a mob whose killer is the player (their blow, or a shot they own). Never written: players,
 * bosses (Fallen.MAX_HEALTH or more), summons that vanish (Marionette.isSummoned), and projections (Projection.is).
 * The same kind killed again moves to the front instead of filling the list twice. Kept in the player's persisted data.
 *
 * Its tests: combat/FleeingAndKillMemoryGameTests. The guide: docs/SPELL_KIT.md ("KillMemory").
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class KillMemory {

    /** How many kills are kept (the oldest goes first). */
    public static final int KEEP = 12;
    /** Where in the player's persisted data. */
    private static final String KEY = "coi_kill_memory";

    private static final String TYPE = "type";
    private static final String BABY = "baby";
    private static final String MAIN = "main";
    private static final String OFF = "off";
    private static final String TICK = "tick";

    /** One kill: its kind, a baby or not, plain copies of what it held (EMPTY if nothing), and the game time it died. */
    public record Kill(EntityType<?> type, boolean baby, ItemStack mainHand, ItemStack offHand, long tick) {}

    private KillMemory() {}

    // =========================
    // API
    // =========================

    /** The player's kills, newest first. Kinds that no longer exist (a removed mod) are skipped. */
    public static List<Kill> recent(Player player) {
        ListTag list = list(player);
        List<Kill> kills = new ArrayList<>();
        for (int i = list.size() - 1; i >= 0; i--) {
            Kill kill = read(list.getCompoundOrEmpty(i));
            if (kill != null) kills.add(kill);
        }
        return kills;
    }

    /** A random kill among those that pass 'which' (newer ones a little likelier), or null if none does. */
    public static Kill pick(Player player, RandomSource random, Predicate<Kill> which) {
        List<Kill> kills = recent(player).stream().filter(which).toList();
        if (kills.isEmpty()) return null;
        // newest weighs KEEP, the oldest kept 1
        return Weighted.pick(kills, kill -> KEEP - kills.indexOf(kill), random::nextInt);
    }

    /** A random kill of any kind, or null. */
    public static Kill pick(Player player, RandomSource random) {
        return pick(player, random, kill -> true);
    }

    /**
     * True for a kill worth calling back to fight: a monster kind that stays one body when it dies (no slimes or magma
     * cubes, which split) and is no boss.
     */
    public static boolean fights(Kill kill) {
        EntityType<?> type = kill.type();
        if (type.getCategory() != MobCategory.MONSTER) return false;
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
        return !id.equals("slime") && !id.equals("magma_cube") && !id.equals("wither") && !id.equals("ender_dragon")
                && !id.equals("warden") && !id.equals("elder_guardian");
    }

    /** Writes 'victim' down as the player's newest kill (whether or not they killed it). False if it is never kept. */
    public static boolean remember(Player player, LivingEntity victim) {
        if (!kept(victim)) return false;
        String type = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).toString();
        CompoundTag entry = new CompoundTag();
        entry.putString(TYPE, type);
        entry.putBoolean(BABY, victim.isBaby());
        entry.putString(MAIN, itemId(victim.getMainHandItem()));
        entry.putString(OFF, itemId(victim.getOffhandItem()));
        entry.putLong(TICK, victim.level().getGameTime());

        ListTag list = list(player);
        for (int i = list.size() - 1; i >= 0; i--) {                  // the same kind again: it moves to the front
            if (list.getCompoundOrEmpty(i).getStringOr(TYPE, "").equals(type)) list.remove(i);
        }
        list.add(entry);
        while (list.size() > KEEP) list.remove(0);
        save(player, list);
        return true;
    }

    /** Forgets every kill of the player's. */
    public static void forget(Player player) {
        save(player, new ListTag());
    }

    /** True for a creature KillMemory would write down: a mob, no player, no boss, no vanishing summon, no projection. */
    public static boolean kept(LivingEntity victim) {
        if (victim instanceof Player || !(victim instanceof Mob)) return false;
        if (victim.getMaxHealth() >= Fallen.MAX_HEALTH) return false;
        return !Marionette.isSummoned(victim) && !Projection.is(victim) && !Fallen.leavesNoBody(victim);
    }

    // =========================
    // Internals
    // =========================

    private static String itemId(ItemStack stack) {
        return stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static ItemStack item(String id) {
        if (id.isEmpty()) return ItemStack.EMPTY;
        Identifier key = Identifier.tryParse(id);
        if (key == null || !BuiltInRegistries.ITEM.containsKey(key)) return ItemStack.EMPTY;
        Item item = BuiltInRegistries.ITEM.getValue(key);
        return new ItemStack(item);
    }

    private static Kill read(CompoundTag entry) {
        Identifier key = Identifier.tryParse(entry.getStringOr(TYPE, ""));
        if (key == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(key)) return null;
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(key);
        return new Kill(type, entry.getBooleanOr(BABY, false), item(entry.getStringOr(MAIN, "")),
                item(entry.getStringOr(OFF, "")), entry.getLongOr(TICK, 0L));
    }

    private static ListTag list(Player player) {
        return player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG).getListOrEmpty(KEY);
    }

    private static void save(Player player, ListTag list) {
        CompoundTag data = player.getPersistentData();
        CompoundTag kept = data.getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
        kept.put(KEY, list);
        data.put(ServerPlayer.PERSISTED_NBT_TAG, kept);
    }

    // =========================
    // Events
    // =========================

    // LOWEST: whatever cheats death has had its say first
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onKillMemoryDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer) || killer == victim) return;
        try {
            remember(killer, victim);
        } catch (Exception e) {
            CircleOfInevitability.LOGGER.error("KillMemory could not write down a kill", e);
        }
    }
}
