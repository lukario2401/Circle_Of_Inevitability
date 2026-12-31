package net.lukario.circleofinevitability.advancing;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Digestion;
import net.lukario.circleofinevitability.combat.Later;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * What a player has done in the world that a ritual or an acting rule may ask for: where they have placed certain blocks (TRACKED) and put books they
 * signed, which structures they have stood in since their last potion. Kept for every player, whatever their Pathway, and through death. The
 * conditions coordinates, visited and legends read it, and it tells Acting of the deeds new_structure, new_village, new_biome and book_read.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class Milestones {

    static final String PLACED = "placed", BOOKS = "books";
    private static final String TAG = "circle_of_inevitability_milestones", SINCE = "since";
    private static final int KEPT = 48, LOOKS_EVERY = 40;
    /** Whose places are remembered. One more: add it here, and a "coordinates" condition can name it. */
    public static final Set<Block> TRACKED = new HashSet<>(Set.of(Blocks.LODESTONE));

    record At(ServerLevel level, BlockPos pos) {}

    private Milestones() {}

    // ---------- anything else since the last potion ----------

    /** Something a ritual asks for has happened: the condition "done" with this deed is met until they advance. */
    public static void done(ServerPlayer player, String deed) { note(player, "done/" + deed); }

    public static boolean has(ServerPlayer player, String deed) { return visited(player, "done/" + deed); }

    private static void note(ServerPlayer player, String what) {
        CompoundTag since = of(player).getCompoundOrEmpty(SINCE);
        since.putBoolean(what, true);
        of(player).put(SINCE, since);
    }

    static { Digestion.addListener((player, sequence) -> of(player).remove(SINCE)); }

    private static CompoundTag of(ServerPlayer player) {
        CompoundTag kept = player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG), all = kept.getCompoundOrEmpty(TAG);
        kept.put(TAG, all);
        player.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, kept);
        return all;
    }

    // ---------- places ----------

    /** Remembers a place of theirs; the oldest is forgotten when there are too many. */
    public static void remember(ServerPlayer player, String list, ServerLevel level, BlockPos pos) {
        String one = level.dimension().identifier() + "@" + pos.asLong(), all = of(player).getStringOr(list, "");
        List<String> now = new ArrayList<>(all.isEmpty() ? List.of() : List.of(all.split("\\|")));
        now.remove(one);
        now.add(one);
        while (now.size() > KEPT) now.removeFirst();
        of(player).putString(list, String.join("|", now));
    }

    /** Those of them where it is still true. Looks at each place, loaded or not. */
    static List<At> standing(ServerPlayer player, String list, Predicate<At> still) {
        List<At> out = new ArrayList<>();
        String all = of(player).getStringOr(list, "");
        if (all.isEmpty()) return out;
        for (String one : all.split("\\|")) {
            String[] parts = one.split("@");
            ServerLevel level = player.level().getServer().getLevel(net.minecraft.resources.ResourceKey.create(Registries.DIMENSION, Identifier.parse(parts[0])));
            if (level == null) continue;
            At at = new At(level, BlockPos.of(Long.parseLong(parts[1])));
            if (still.test(at)) out.add(at);
        }
        return out;
    }

    /** How many of them can be picked so that each is 'apart' blocks from all the others (another world is far enough). */
    static int farApart(List<At> places, int apart) {
        int best = 0;
        for (int first = 0; first < places.size(); first++) {
            List<At> picked = new ArrayList<>();
            for (int i = 0; i < places.size(); i++) {
                At one = places.get((first + i) % places.size());
                if (picked.stream().allMatch(other -> other.level != one.level || Math.sqrt(other.pos.distSqr(one.pos)) >= apart)) picked.add(one);
            }
            best = Math.max(best, picked.size());
        }
        return best;
    }

    @SubscribeEvent
    public static void onMilestonePlaced(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && TRACKED.contains(event.getPlacedBlock().getBlock())) remember(player, PLACED, player.level(), event.getPos());
    }

    // ---------- books ----------

    private static @Nullable String author(ItemStack book) {
        WrittenBookContent text = book.get(DataComponents.WRITTEN_BOOK_CONTENT);
        return text == null ? null : text.author();
    }

    static boolean isYourBook(ServerPlayer player, ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof LecternBlockEntity lectern && player.getGameProfile().name().equals(author(lectern.getBook()));
    }

    private static void reads(ServerPlayer reader, @Nullable String author) {
        if (author == null || author.equals(reader.getGameProfile().name())) return;
        if (reader.level().getServer().getPlayerList().getPlayerByName(author) instanceof ServerPlayer writer) Acting.did(writer, "book_read");
    }

    @SubscribeEvent
    public static void onMilestoneLectern(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level().getBlockEntity(event.getPos()) instanceof LecternBlockEntity lectern)) return;
        ServerLevel level = player.level();
        BlockPos pos = event.getPos().immutable();
        if (lectern.hasBook()) reads(player, author(lectern.getBook()));
        else Later.run(level, 1, () -> {
            for (ServerPlayer writer : level.getServer().getPlayerList().getPlayers()) if (isYourBook(writer, level, pos)) remember(writer, BOOKS, level, pos);
        });
    }

    @SubscribeEvent
    public static void onMilestoneBook(PlayerInteractEvent.RightClickItem event) { if (event.getEntity() instanceof ServerPlayer player) reads(player, author(event.getItemStack())); }

    // ---------- what somebody else has lost ----------

    @SubscribeEvent
    public static void onMilestonePicksUp(net.minecraftforge.event.entity.player.EntityItemPickupEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getItem().getOwner() instanceof Player other && other != player) Acting.did(player, "lost_found");
    }

    @SubscribeEvent
    public static void onMilestoneChest(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level().getBlockEntity(event.getPos()) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity chest && chest.getLootTable() != null) Acting.did(player, "lost_found");
    }

    // ---------- where they have been ----------

    static boolean visited(ServerPlayer player, String structure) { return of(player).getCompoundOrEmpty(SINCE).contains(structure); }

    /** They stand in a structure of this kind. */
    public static void visits(ServerPlayer player, String structure) {
        CompoundTag since = of(player).getCompoundOrEmpty(SINCE);
        if (!since.contains(structure)) {
            since.putBoolean(structure, true);
            of(player).put(SINCE, since);
        }
        Acting.first(player, "new_structure", structure);
        if (structure.contains("village")) Acting.first(player, "new_village", structure);
    }

    @SubscribeEvent
    public static void onMilestoneTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || player.tickCount % LOOKS_EVERY != 0 || player.isSpectator()) return;
        ServerLevel level = player.level();
        BlockPos pos = player.blockPosition();
        level.getBiome(pos).unwrapKey().ifPresent(biome -> Acting.first(player, "new_biome", biome.identifier().toString()));
        var registry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        for (Structure one : level.structureManager().getAllStructuresAt(pos).keySet()) {
            Identifier id = registry.getKey(one);
            if (id != null && !level.getServer().isStopped() && level.structureManager().getStructureWithPieceAt(pos, one).isValid()) visits(player, id.toString());
        }
    }
}
