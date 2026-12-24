package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.PathwayAbilities;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Organisations;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.StructureFinder;
import net.lukario.circleofinevitability.ritual.RitualDeity;
import net.lukario.circleofinevitability.ritual.Worship;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * What creatures remember, for Taste of Memory. A Beyonder: its Pathway, Sequence, abilities and whom it serves. Anything else: the way
 * to a place its kind knows. One line here teaches another creature a place (structure ids or #tags, combat/StructureFinder):
 *
 *   knows(List.of("fortress"), EntityTypes.BLAZE, EntityTypes.WITHER_SKELETON);
 */
final class Memories {

    /** How long the taste stays on the tongue (ticks). */
    static final int LASTS = 300;
    /** Distances are told to this many blocks, and nearer than CLOSE it is simply here. */
    private static final int ROUGHLY = 10, CLOSE = 48;

    /** What was tasted, written down at once: it may be gone when it is asked for. 'lines' is empty for an ordinary creature. */
    record Memory(String name, EntityType<?> type, List<Component> lines, long at) {}

    private static final Map<UUID, Memory> TASTED = PlayerMap.untilLogout();
    private static final Map<EntityType<?>, List<String>> PLACES = new HashMap<>();

    static {
        knows(List.of("pillager_outpost"), EntityTypes.PILLAGER, EntityTypes.RAVAGER);
        knows(List.of("mansion"), EntityTypes.VINDICATOR, EntityTypes.EVOKER, EntityTypes.VEX, EntityTypes.ILLUSIONER);
        knows(List.of("shipwreck", "shipwreck_beached"), EntityTypes.DROWNED, EntityTypes.COD, EntityTypes.SALMON, EntityTypes.SQUID);
        knows(List.of("buried_treasure"), EntityTypes.DOLPHIN, EntityTypes.TURTLE);
        knows(List.of("ocean_ruin_warm", "ocean_ruin_cold"), EntityTypes.TROPICAL_FISH, EntityTypes.PUFFERFISH, EntityTypes.NAUTILUS, EntityTypes.ZOMBIE_NAUTILUS);
        knows(List.of("monument"), EntityTypes.GUARDIAN, EntityTypes.ELDER_GUARDIAN);
        knows(List.of("fortress"), EntityTypes.BLAZE, EntityTypes.WITHER_SKELETON, EntityTypes.WITHER, EntityTypes.GHAST, EntityTypes.MAGMA_CUBE);
        knows(List.of("bastion_remnant"), EntityTypes.PIGLIN, EntityTypes.PIGLIN_BRUTE, EntityTypes.HOGLIN, EntityTypes.ZOGLIN, EntityTypes.ZOMBIFIED_PIGLIN, EntityTypes.STRIDER);
        knows(List.of("stronghold", "end_city"), EntityTypes.ENDERMAN, EntityTypes.SILVERFISH, EntityTypes.ENDERMITE);
        knows(List.of("end_city"), EntityTypes.SHULKER);
        knows(List.of("ancient_city"), EntityTypes.WARDEN);
        knows(List.of("trial_chambers"), EntityTypes.BREEZE, EntityTypes.BOGGED);
        knows(List.of("swamp_hut"), EntityTypes.WITCH, EntityTypes.FROG, EntityTypes.SLIME);
        knows(List.of("desert_pyramid"), EntityTypes.HUSK, EntityTypes.CAMEL, EntityTypes.CAMEL_HUSK, EntityTypes.PARCHED);
        knows(List.of("jungle_pyramid"), EntityTypes.OCELOT, EntityTypes.PARROT, EntityTypes.PANDA);
        knows(List.of("igloo"), EntityTypes.STRAY, EntityTypes.POLAR_BEAR);
        knows(List.of("mineshaft", "mineshaft_mesa"), EntityTypes.CAVE_SPIDER, EntityTypes.SPIDER, EntityTypes.SKELETON, EntityTypes.BAT, EntityTypes.CREEPER);
        knows(List.of("trail_ruins"), EntityTypes.SNIFFER, EntityTypes.ARMADILLO);
    }

    /** What a creature without a line of its own remembers, or one that is far from what it knows. */
    private static final Map<ResourceKey<Level>, List<String>> HERE = Map.of(Level.OVERWORLD, List.of("#village"), Level.NETHER, List.of("fortress", "bastion_remnant"), Level.END, List.of("end_city"));

    /** How a place is called when its id does not say it well. */
    private static final Map<String, String> NAMES = Map.of("monument", "an ocean monument", "mansion", "a woodland mansion", "swamp_hut", "a witch's hut",
            "ancient_city", "an ancient city", "end_city", "an End city", "trial_chambers", "trial chambers", "trail_ruins", "old ruins", "fortress", "a Nether fortress", "igloo", "an igloo");

    private Memories() {}

    private static void knows(List<String> places, EntityType<?>... creatures) {
        for (EntityType<?> creature : creatures) PLACES.put(creature, places);
    }

    // =========================
    // Tasting
    // =========================

    /** A bite or a kill: what it knew is on their tongue now. */
    static void taste(ServerPlayer player, LivingEntity creature, ServerLevel sl) {
        List<Component> lines = Beyonders.isBeyonder(creature) && !Information.blocked(player, creature) ? about(creature, sl) : List.of();
        TASTED.put(player.getUUID(), new Memory(creature.getDisplayName().getString(), creature.getType(), lines, sl.getGameTime()));
    }

    /** What they tasted last, or null when it has faded. */
    static @Nullable Memory of(ServerPlayer player) {
        Memory memory = TASTED.get(player.getUUID());
        return memory == null || player.level().getGameTime() - memory.at > LASTS ? null : memory;
    }

    static void forget(UUID player) {
        TASTED.remove(player);
    }

    static void forgetAll() {
        TASTED.clear();
    }

    // =========================
    // A Beyonder
    // =========================

    private static List<Component> about(LivingEntity beyonder, ServerLevel sl) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("Its Pathway: ").append(Component.literal(Beyonders.describe(beyonder)).withStyle(ChatFormatting.WHITE)));
        String abilities = Beyonders.abilitiesOf(beyonder).stream().map(PathwayAbilities.Ability::name).distinct().collect(Collectors.joining(", "));
        if (!abilities.isEmpty()) lines.add(Component.literal("What it can do: ").append(Component.literal(abilities).withStyle(ChatFormatting.WHITE)));
        lines.add(Component.literal("Whom it serves: ").append(Component.literal(servesWhom(beyonder, sl)).withStyle(ChatFormatting.WHITE)));
        return List.copyOf(lines);
    }

    private static String servesWhom(LivingEntity one, ServerLevel sl) {
        LivingEntity master = Organisations.masterOf(one);
        if (master != null) return master.getDisplayName().getString();
        String deity = one instanceof ServerPlayer player ? Worship.deityOf(player) : "";
        if (deity.isEmpty()) return "nobody";
        return sl.registryAccess().lookupOrThrow(RitualDeity.REGISTRY).get(ResourceKey.create(RitualDeity.REGISTRY, Identifier.parse(deity)))
                .map(found -> found.value().name()).orElse("someone it would not name");
    }

    // =========================
    // Anything else: a place
    // =========================

    /** The places this kind can lead to from this dimension. */
    static List<String> placesOf(EntityType<?> type, ServerLevel sl) {
        List<String> its = PLACES.getOrDefault(type, List.of());
        if (!its.isEmpty() && StructureFinder.exists(sl, its)) return its;
        return HERE.getOrDefault(sl.dimension(), List.of());
    }

    /** Works out the way (off the server thread) and tells them. */
    static void lead(ServerPlayer player, ServerLevel sl, Memory memory, List<String> places) {
        StructureFinder.nearest(sl, player.position(), places, found -> {
            if (player.isRemoved() || player.level() != sl) return;
            if (found == null) {
                player.sendSystemMessage(Component.literal(memory.name + " never went anywhere worth the walk."));
                TailDevourerFx.memory(player, sl, player.getEyePosition());
                return;
            }
            Vec3 there = new Vec3(found.at().getX(), player.getEyeY(), found.at().getZ());
            player.sendSystemMessage(Component.literal(memory.name + " remembers ").append(Component.literal(nameOf(found.id())).withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(way(player.position(), found.at(), found.distance()))));
            TailDevourerFx.memory(player, sl, there);
        });
    }

    /** ": north-east, about 640 blocks." */
    static String way(Vec3 from, BlockPos to, double distance) {
        if (distance < CLOSE) return ": right here, above you or below.";
        return ": " + StructureFinder.direction(from, Vec3.atCenterOf(to)) + ", about " + Math.round(distance / ROUGHLY) * ROUGHLY + " blocks.";
    }

    /** "minecraft:pillager_outpost" -> "a pillager outpost". */
    static String nameOf(String id) {
        String path = id.substring(id.indexOf(':') + 1);
        if (path.startsWith("village")) return "a village";
        if (path.startsWith("shipwreck")) return "a shipwreck";
        if (path.startsWith("ocean_ruin")) return "a sunken ruin";
        if (path.startsWith("mineshaft")) return "a mineshaft";
        return NAMES.getOrDefault(path, "a " + path.replace('_', ' '));
    }
}
