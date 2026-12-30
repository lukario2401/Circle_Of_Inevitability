package net.lukario.circleofinevitability.structure;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobRules;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Weighted;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Who and what waits in a structure. A structure file holds invisible marker entities; each names a role written here, and as soon as the
 * structure stands in a world (however it got there) the marker turns into it, rolled anew every time.
 *
 *   register("ritual_guard", (level, spot) -> spot.beyonder(EntityTypes.ZOMBIE, Map.of(9, 60, 8, 40)));
 *
 * In tools/structure_gen: b.spot('ritual_guard', x, y, z), or b.spot('ritual_guard:60%', ...) for a chance.
 * In a file built in the game: /structurespot ritual_guard, or /structurespot ritual_guard 60. Such a marker sleeps where you put it (particles
 * show it) and wakes only in the copies a structure block or /place makes.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class Spots {

    /** The tag a marker carries: coi_spot.ROLE or coi_spot.ROLE:60% */
    static final String TAG = "coi_spot.", ASLEEP = "coi_asleep.";

    @FunctionalInterface
    public interface Role {
        void appear(ServerLevel level, Spot spot);
    }

    private static final Map<String, Role> ROLES = new TreeMap<>();
    private static final Map<ServerLevel, List<Marker>> WAITING = new HashMap<>();

    /** Sequence: weight. luka's choice 2026-12-30: small places 9 and 8, the captain 7 and 6, the Catacombs 7 to 5; no Uniquenesses anywhere. */
    private static final Map<Integer, Integer> RITUAL = Map.of(9, 60, 8, 40), CAPTAIN = Map.of(7, 65, 6, 35), GUARD = Map.of(8, 30, 7, 50, 6, 20),
            KEEPER = Map.of(5, 1), GUEST = Map.of(8, 35, 7, 45, 6, 20);

    static {
        // the Abandoned Ritual Site
        register("altar_characteristic", (level, spot) -> spot.floating("spots/ritual_altar"));
        register("ritual_guard", (level, spot) -> spot.beyonder(level.getRandom().nextBoolean() ? EntityTypes.ZOMBIE : EntityTypes.SKELETON, RITUAL));
        // the Secret Gathering House
        for (String trade : MaskedBeyonder.TRADES) register("masked_" + trade, (level, spot) -> guest(spot, trade));
        register("masked_any", (level, spot) -> guest(spot, MaskedBeyonder.TRADES.get(level.getRandom().nextInt(MaskedBeyonder.TRADES.size()))));
        // the Wrecked Pirate Ship
        register("pirate_crew", (level, spot) -> {
            if (spot.mob(StructureEntities.PIRATE.get()) instanceof Pirate hand && level.getRandom().nextInt(4) == 0) spot.makeBeyonder(hand, RITUAL);
        });
        register("pirate_captain", (level, spot) -> {
            if (!(spot.mob(StructureEntities.PIRATE.get()) instanceof Pirate captain)) return;
            captain.makeCaptain();
            spot.makeBeyonder(captain, CAPTAIN);
        });
        // the Catacombs of Trier
        register("catacomb_guard", (level, spot) -> spot.beyonder(List.of(EntityTypes.SKELETON, EntityTypes.HUSK, EntityTypes.WITHER_SKELETON).get(level.getRandom().nextInt(3)), GUARD));
        register("catacomb_keeper", (level, spot) -> {
            if (!(spot.mob(EntityTypes.WITHER_SKELETON) instanceof Mob keeper)) return;
            keeper.setCustomName(Component.translatable("entity.circle_of_inevitability.catacomb_keeper"));
            keeper.getAttribute(Attributes.MAX_HEALTH).setBaseValue(50);
            keeper.getAttribute(Attributes.SCALE).setBaseValue(1.25);
            keeper.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_AXE));
            keeper.setDropChance(EquipmentSlot.MAINHAND, 0);
            spot.makeBeyonder(keeper, KEEPER);
        });
    }

    private Spots() {}

    /** A role a marker can name. */
    public static void register(String name, Role role) {
        ROLES.put(name, role);
    }

    public static Iterable<String> names() {
        return ROLES.keySet();
    }

    private static void guest(Spot spot, String trade) {
        if (!(spot.mob(StructureEntities.MASKED.get()) instanceof MaskedBeyonder guest)) return;
        guest.setTrade(trade);
        guest.setHomeTo(guest.blockPosition(), 3);
        spot.makeBeyonder(guest, GUEST);
    }

    // =========================
    // A spot, and what a role can do with it
    // =========================

    public record Spot(ServerLevel level, double x, double y, double z, float yaw) {

        /** A mob standing there, that stays. Null: this kind cannot spawn (peaceful). */
        public LivingEntity mob(EntityType<?> type) {
            if (!(type.create(level, EntitySpawnReason.STRUCTURE) instanceof Mob mob)) return null;
            mob.snapTo(x, y, z, yaw, 0);
            mob.setYBodyRot(yaw);
            mob.setYHeadRot(yaw);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.STRUCTURE, null);
            mob.setPersistenceRequired();
            return level.addFreshEntity(mob) ? mob : null;
        }

        /** A Beyonder mob of a random Pathway, its Sequence by weight. It keeps out of the sun's way with a helmet. */
        public LivingEntity beyonder(EntityType<?> type, Map<Integer, Integer> sequences) {
            LivingEntity mob = mob(type);
            if (mob == null) return null;
            if (mob.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
            makeBeyonder(mob, sequences);
            return mob;
        }

        public void makeBeyonder(LivingEntity mob, Map<Integer, Integer> sequences) {
            RandomSource random = level.getRandom();
            int sequence = Weighted.pick(sequences.entrySet().stream().sorted(Map.Entry.comparingByKey()).toList(), Map.Entry::getValue, random::nextInt).getKey();
            BeyonderMobs.make(mob, BeyonderMobRules.MOB_PATHWAYS.get(random.nextInt(BeyonderMobRules.MOB_PATHWAYS.size())), sequence);
        }

        /** What this loot table gives, hanging in the air there until somebody takes it. */
        public void floating(String table) {
            LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, new net.minecraft.world.phys.Vec3(x, y, z)).create(LootContextParamSets.CHEST);
            for (ItemStack stack : level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ModStructures.id(table))).getRandomItems(params)) {
                ItemEntity item = new ItemEntity(level, x, y + .25, z, stack, 0, 0, 0);
                item.setNoGravity(true);
                item.setUnlimitedLifetime();
                item.setGlowingTag(true);
                level.addFreshEntity(item);
            }
        }
    }

    // =========================
    // Waking the markers
    // =========================

    private static String roleOf(Marker marker) {
        for (String tag : marker.entityTags()) if (tag.startsWith(TAG)) return tag.substring(TAG.length());
        return null;
    }

    /** One that was put down by hand sleeps; a copy of it has another id, and wakes. */
    static boolean asleep(Marker marker) {
        return marker.entityTags().contains(ASLEEP + marker.getStringUUID());
    }

    @SubscribeEvent
    public static void onSpotJoins(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof Marker marker && event.getLevel() instanceof ServerLevel level && roleOf(marker) != null)
            WAITING.computeIfAbsent(level, l -> new ArrayList<>()).add(marker);
    }

    /** At the end of the tick, when the chunk is there: nothing may be spawned while it loads. */
    @SubscribeEvent
    public static void onSpotLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level() instanceof ServerLevel level)) return;
        List<Marker> waiting = WAITING.get(level);
        if (waiting == null || waiting.isEmpty()) return;
        List<Marker> now = new ArrayList<>();
        waiting.removeIf(marker -> {
            if (marker.isRemoved() || asleep(marker)) return true;
            if (!level.isPositionEntityTicking(marker.blockPosition())) return false;
            now.add(marker);
            return true;
        });
        for (Marker marker : now) {
            String role = roleOf(marker);
            marker.discard();
            appear(level, role, new Spot(level, marker.getX(), marker.getY(), marker.getZ(), marker.getYRot()));
        }
    }

    /** role: "ritual_guard" or "ritual_guard:60%". */
    static void appear(ServerLevel level, String role, Spot spot) {
        int cut = role.indexOf(':');
        if (cut >= 0) {
            int chance = Integer.parseInt(role.substring(cut + 1).replace("%", ""));
            role = role.substring(0, cut);
            if (level.getRandom().nextInt(100) >= chance) return;
        }
        Role found = ROLES.get(role);
        if (found == null) CircleOfInevitability.LOGGER.warn("A structure has a spot for '{}', which is no role in Spots", role);
        else found.appear(level, spot);
    }

    @SubscribeEvent
    public static void onSpotServerStopped(ServerStoppedEvent event) {
        WAITING.clear();
    }
}
