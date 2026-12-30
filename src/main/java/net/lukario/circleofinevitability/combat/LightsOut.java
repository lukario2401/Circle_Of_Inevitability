package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * LightsOut: lights that go out for a while and burn again by themselves. For darkness of any kind, a cold wind, a spirit in the house:
 *
 *   for (BlockPos lamp : LightsOut.near(sl, spot, 8, 64)) LightsOut.out(caster, sl, lamp, 1200);    // a minute; false: it stays
 *   LightsOut.isOut(sl, pos)     LightsOut.relight(sl, pos)
 *   LightsOut.keepOut(entity, 100)          // the torch in their hands gives no light for 5 seconds
 *   LightsOut.holdsLight(entity)            // is there one in their hands that burns
 *   LightsOut.light(entity)                 // 0 to 15: lamps and the day where they stand, the torch in their hand not counted
 *   LightsOut.addListener(pos -> ...)       // one burns again: its look
 *
 * Everything that shines counts, blocks of other mods too. How it goes out:
 *   what can be lit (a campfire, a candle, a redstone lamp, a furnace)     it is only put out
 *   a whole block (glowstone, a sea lantern)                               it becomes the dark block of the table: LightsOut.darkens(block, dark)
 *   anything else (a torch, a lantern, an end rod)                         it is gone meanwhile, and comes back (combat/EatenBlocks: nothing is lost)
 *   fire                                                                   it is out, and stays out
 * One line, once, in a static block, for a light that should stay: LightsOut.never(block), or LightsOut.addWard((sl, pos, cause) -> ...) for a rule.
 * Lava, portals and beacons always stay. Who may: as in BlockAging (the mobGriefing rule, spawn protection).
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LightsOut {

    @FunctionalInterface public interface Ward { boolean keeps(ServerLevel sl, BlockPos pos, @Nullable LivingEntity cause); }

    /** One that was only put out: it is lit again if nobody has touched it. */
    private record Unlit(BlockState was, BlockState now, long until) {}

    private static final Map<Block, Block> DARK = new HashMap<>();
    private static final java.util.Set<Block> NEVER = new java.util.HashSet<>();
    private static final List<Ward> WARDS = new ArrayList<>();
    private static final Map<ServerLevel, Map<BlockPos, Unlit>> UNLIT = new HashMap<>();
    /** What went out in any way, until when: for isOut and for the look when it burns again. */
    private static final Map<ServerLevel, Map<BlockPos, Long>> OUT = new HashMap<>();
    private static final Map<UUID, Long> HANDS = new HashMap<>();
    private static final List<java.util.function.BiConsumer<ServerLevel, BlockPos>> BURNS_AGAIN = new ArrayList<>();
    /** How bright something in a hand has to be to count. */
    private static final int BRIGHT = 7;

    static {
        for (Block one : List.of(Blocks.LAVA, Blocks.LAVA_CAULDRON, Blocks.NETHER_PORTAL, Blocks.END_PORTAL, Blocks.END_GATEWAY, Blocks.BEACON, Blocks.MAGMA_BLOCK, Blocks.LIGHT)) never(one);
        for (Block one : List.of(Blocks.GLOWSTONE, Blocks.SEA_LANTERN, Blocks.SHROOMLIGHT, Blocks.OCHRE_FROGLIGHT, Blocks.PEARLESCENT_FROGLIGHT, Blocks.VERDANT_FROGLIGHT)) darkens(one, Blocks.TINTED_GLASS);
        darkens(Blocks.JACK_O_LANTERN, Blocks.CARVED_PUMPKIN);
        darkens(Blocks.CRYING_OBSIDIAN, Blocks.OBSIDIAN);
    }

    private LightsOut() {}

    /** Once: this light never goes out. */
    public static void never(Block block) { NEVER.add(block); }

    /** Once: what a whole block that shines is while it is dark. */
    public static void darkens(Block block, Block dark) { DARK.put(block, dark); }

    /** Once: some lights may not be put out by some (the light of a god). */
    public static void addWard(Ward ward) { WARDS.add(ward); }

    /** Once: a light burns again. */
    public static void addListener(java.util.function.BiConsumer<ServerLevel, BlockPos> listener) { BURNS_AGAIN.add(listener); }

    public static boolean shines(BlockState state) { return state.getLightEmission() > 0 && !NEVER.contains(state.getBlock()); }

    /** The lights within 'radius' blocks, the nearest first, 'most' at most. Quick for a whole town: it only opens sections that hold one. */
    public static List<BlockPos> near(ServerLevel sl, Vec3 middle, double radius, int most) {
        List<BlockPos> out = new ArrayList<>();
        BlockPos at = BlockPos.containing(middle);
        int r = (int) Math.ceil(radius);
        for (int cx = SectionPos.blockToSectionCoord(at.getX() - r); cx <= SectionPos.blockToSectionCoord(at.getX() + r); cx++)
            for (int cz = SectionPos.blockToSectionCoord(at.getZ() - r); cz <= SectionPos.blockToSectionCoord(at.getZ() + r); cz++) {
                LevelChunk chunk = sl.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                LevelChunkSection[] sections = chunk.getSections();
                for (int i = 0; i < sections.length; i++) {
                    int low = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i));
                    if (low > at.getY() + r || low + 15 < at.getY() - r || sections[i].hasOnlyAir() || !sections[i].maybeHas(LightsOut::shines)) continue;
                    for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) {
                        if (!shines(sections[i].getBlockState(x, y, z))) continue;
                        BlockPos pos = new BlockPos(SectionPos.sectionToBlockCoord(cx) + x, low + y, SectionPos.sectionToBlockCoord(cz) + z);
                        if (Vec3.atCenterOf(pos).distanceToSqr(middle) <= radius * radius) out.add(pos);
                    }
                }
            }
        out.sort(Comparator.comparingDouble(pos -> Vec3.atCenterOf(pos).distanceToSqr(middle)));
        return out.size() > most ? new ArrayList<>(out.subList(0, most)) : out;
    }

    /** It goes out for 'ticks'. False: it does not shine, or it may not. */
    public static boolean out(@Nullable LivingEntity cause, ServerLevel sl, BlockPos pos, int ticks) {
        BlockState state = sl.getBlockState(pos);
        if (!shines(state) || !BlockAging.mayAge(cause, sl) || cause instanceof net.minecraft.world.entity.player.Player player && !sl.mayInteract(player, pos)) return false;
        for (Ward ward : WARDS) if (ward.keeps(sl, pos, cause)) return false;
        BlockPos here = pos.immutable();
        if (state.getBlock() instanceof BaseFireBlock) return sl.setBlock(here, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        boolean gone;
        if (state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT)) {
            BlockState now = state.setValue(BlockStateProperties.LIT, false);
            gone = sl.setBlock(here, now, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            if (gone) UNLIT.computeIfAbsent(sl, one -> new HashMap<>()).put(here, new Unlit(state, now, sl.getGameTime() + ticks));
        } else if (DARK.get(state.getBlock()) instanceof Block dark) {
            BlockState now = dark.defaultBlockState();
            if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) && now.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
                now = now.setValue(BlockStateProperties.HORIZONTAL_FACING, state.getValue(BlockStateProperties.HORIZONTAL_FACING));
            gone = BlockAging.turn(cause, sl, here, now, ticks);
        } else gone = EatenBlocks.eat(cause, sl, here, ticks);
        if (gone) OUT.computeIfAbsent(sl, one -> new HashMap<>()).put(here, sl.getGameTime() + ticks);
        return gone;
    }

    public static boolean isOut(ServerLevel sl, BlockPos pos) { return OUT.containsKey(sl) && OUT.get(sl).containsKey(pos); }

    /** It burns again now. */
    public static boolean relight(ServerLevel sl, BlockPos pos) {
        Map<BlockPos, Long> out = OUT.get(sl);
        if (out == null || out.remove(pos) == null) return false;
        boolean back;
        Unlit unlit = UNLIT.containsKey(sl) ? UNLIT.get(sl).remove(pos) : null;
        if (unlit != null) back = sl.isLoaded(pos) && sl.getBlockState(pos) == unlit.now && sl.setBlock(pos, unlit.was, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        else back = BlockAging.restore(sl, pos) || EatenBlocks.restore(sl, pos) || shines(sl.getBlockState(pos));
        if (back) for (var listener : BURNS_AGAIN) listener.accept(sl, pos);
        return back;
    }

    // ---------- in a hand, on a body ----------

    public static void keepOut(LivingEntity who, int ticks) { HANDS.merge(who.getUUID(), who.level().getGameTime() + ticks, Math::max); }

    /** A torch, a lantern, anything that shines, in either hand, and nobody has put it out. */
    public static boolean holdsLight(LivingEntity who) {
        if (HANDS.getOrDefault(who.getUUID(), 0L) > who.level().getGameTime()) return false;
        for (InteractionHand hand : InteractionHand.values())
            if (who.getItemInHand(hand).getItem() instanceof BlockItem item && item.getBlock().defaultBlockState().getLightEmission() >= BRIGHT) return true;
        return false;
    }

    /** What falls on them: the brightest of lamps and of the day (the moon is no light here). */
    public static int light(Entity who) { return light(who.level(), BlockPos.containing(who.getX(), who.getY() + who.getBbHeight() / 2, who.getZ())); }

    public static int light(net.minecraft.world.level.Level level, BlockPos pos) {
        int lamps = level.getBrightness(LightLayer.BLOCK, pos);
        return level.isDarkOutside() ? lamps : Math.max(lamps, level.getBrightness(LightLayer.SKY, pos));
    }

    // ---------- time ----------

    @SubscribeEvent
    public static void onLightsOutTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level() instanceof ServerLevel sl) || sl.getGameTime() % 10 != 0) return;
        if (sl.getGameTime() % 1200 == 0) HANDS.values().removeIf(until -> until <= sl.getGameTime());
        Map<BlockPos, Long> out = OUT.get(sl);
        if (out == null || out.isEmpty()) return;
        List<BlockPos> due = new ArrayList<>();
        for (Iterator<Map.Entry<BlockPos, Long>> all = out.entrySet().iterator(); all.hasNext(); ) {
            Map.Entry<BlockPos, Long> one = all.next();
            if (one.getValue() <= sl.getGameTime() && sl.isLoaded(one.getKey())) due.add(one.getKey());
        }
        due.forEach(pos -> relight(sl, pos));
    }

    @SubscribeEvent
    public static void onLightsOutStops(ServerStoppingEvent event) {
        UNLIT.forEach((sl, all) -> all.forEach((pos, one) -> { if (sl.getBlockState(pos) == one.now) sl.setBlock(pos, one.was, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE); }));
        UNLIT.clear();
    }

    @SubscribeEvent
    public static void onLightsOutStopped(ServerStoppedEvent event) {
        OUT.clear();
        HANDS.clear();
    }
}
