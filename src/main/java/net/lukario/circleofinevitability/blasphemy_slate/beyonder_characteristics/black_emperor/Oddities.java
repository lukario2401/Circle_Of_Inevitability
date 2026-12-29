package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.combat.CurrentFoe;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Teleport;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSetDefaultSpawnPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.clock.ClockNetworkState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * When a Black Emperor ascends or rises, a few things are odd in that world for a minute, for everybody, and hurt nobody. One more, once, in a
 * static block:
 *
 *   Oddities.add("rain").begins(o -> ...).second(o -> ...).ends(o -> ...);       // o.sl, o.emperor, o.age (ticks), o.players()
 *
 * What only answers an event asks Oddities.in(level).
 */
public final class Oddities {

    static final int LASTS = 1200, DARK = 200;
    private static final double NEAR = 48;

    public static final class Oddity {
        final String id;
        private boolean onScreen;
        private Consumer<Odd> begins = o -> {}, second = o -> {}, ends = o -> {};

        private Oddity(String id) { this.id = id; }

        public Oddity begins(Consumer<Odd> what) { begins = what; return this; }
        public Oddity second(Consumer<Odd> what) { second = what; return this; }
        public Oddity ends(Consumer<Odd> what) { ends = what; return this; }
        /** It only changes what players see: Config.blackEmperorScreenTricks turns it off. */
        public Oddity onScreen() { onScreen = true; return this; }
        private boolean isOff() { return onScreen && !net.lukario.circleofinevitability.Config.blackEmperorScreenTricks; }
    }

    /** One such minute. */
    public static final class Odd {
        public final ServerLevel sl;
        public final LivingEntity emperor;
        public int age;
        final Map<BlockPos, BlockState> lamps = new HashMap<>();
        final Map<UUID, DyeColor> sheep = new HashMap<>();
        final List<BlockPos> signs = new ArrayList<>();
        long clock;

        private Odd(ServerLevel sl, LivingEntity emperor) {
            this.sl = sl;
            this.emperor = emperor;
        }

        public List<ServerPlayer> players() { return sl.players(); }
    }

    /** Somebody went through a door: where they were before it. */
    private record Passed(Vec3 before, long at) {}

    private static final List<Oddity> ALL = new ArrayList<>();
    private static final Map<ServerLevel, Odd> NOW = new HashMap<>();
    private static final Map<UUID, Passed> PASSED = new HashMap<>();
    private static final Map<UUID, Vec3> OUTSIDE = new HashMap<>();
    private static boolean shifting;

    public static Oddity add(String id) {
        Oddity one = new Oddity(id);
        ALL.add(one);
        return one;
    }

    static {
        add("doors").begins(Oddities::backThroughDoors);
        add("lamps").onScreen().begins(Oddities::lampsGoOut).ends(Oddities::lampsAreBack);
        add("milk").onScreen().begins(o -> { for (ServerPlayer one : o.players()) milk(one, o.sl); });
        add("compasses").onScreen().begins(Oddities::pointsAtHim).second(Oddities::pointsAtHim).ends(o -> points(o, o.sl.getLevelData().getRespawnData()));
        add("clocks").onScreen().begins(o -> o.clock = 0).ends(Oddities::clocksAreRight);
        add("signs").onScreen().begins(Oddities::signsSwap).ends(o -> { for (BlockPos pos : o.signs) if (o.sl.getBlockEntity(pos) instanceof SignBlockEntity sign) send(o.sl, ClientboundBlockEntityDataPacket.create(sign)); });
        add("shops").second(o -> { for (ServerPlayer one : o.players()) for (Villager villager : o.sl.getEntitiesOfClass(Villager.class, one.getBoundingBox().inflate(NEAR), Villager::isSleeping)) villager.stopSleeping(); });
        add("sheep").second(Oddities::sheepWonder).ends(o -> o.sheep.forEach((id, colour) -> { if (o.sl.getEntity(id) instanceof Sheep one) one.setColor(colour); }));
        add("teleports");
        add("circles").begins(o -> net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon.EternalAeonCircle.missesATurn());
        add("worms");
        Teleport.addListener((one, from, to) -> aside(one));
        net.lukario.circleofinevitability.menu.AbilityWheel.addTwist((player, sl, wheel, wanted) -> {
            if (wanted == null || !wanted.key().equals("swarm") || in(sl) == null || in(sl).emperor == player) return wanted;
            player.sendOverlayMessage(Component.literal("Your worms are not where you left them."));
            return null;
        });
    }

    private Oddities() {}

    static void init() {}

    /** It begins, unless it is odd enough already. */
    public static void begin(LivingEntity emperor, ServerLevel sl) {
        if (NOW.containsKey(sl)) return;
        Odd odd = new Odd(sl, emperor);
        NOW.put(sl, odd);
        for (Oddity one : ALL) if (!one.isOff()) safely(one.id, () -> one.begins.accept(odd));
    }

    private static final String ASCENDED = "black_emperor_ascended";

    /** Every second: somebody has just become the Emperor, and the world hears of it. */
    static void ascends(ServerPlayer one, ServerLevel sl) {
        boolean is = BlackEmperorPathway.isBlackEmperor(one, BlackEmperorPathway.EMPEROR), was = one.getPersistentData().getBooleanOr(ASCENDED, false);
        if (is == was) return;
        one.getPersistentData().putBoolean(ASCENDED, is);
        if (!is) return;
        Resurrection.everybodyHears(sl, one);
        begin(one, sl);
    }

    /** Whoever died as the Emperor and comes back is still the Emperor: that is no news. */
    static void comesBack(net.minecraft.world.entity.player.Player before, net.minecraft.world.entity.player.Player now) {
        now.getPersistentData().putBoolean(ASCENDED, before.getPersistentData().getBooleanOr(ASCENDED, false));
    }

    public static @Nullable Odd in(ServerLevel sl) { return NOW.isEmpty() ? null : NOW.get(sl); }

    static void tick() {
        if (NOW.isEmpty()) return;
        for (Odd odd : List.copyOf(NOW.values())) {
            odd.age++;
            if (odd.age == DARK) lampsAreBack(odd);
            if (odd.age % 2 == 0) clocksRunBack(odd);
            if (odd.age % 20 == 0) for (Oddity one : ALL) if (!one.isOff()) safely(one.id, () -> one.second.accept(odd));
            if (odd.age >= LASTS) end(odd);
        }
    }

    private static void end(Odd odd) {
        NOW.remove(odd.sl, odd);
        for (Oddity one : ALL) safely(one.id, () -> one.ends.accept(odd));
    }

    private static void safely(String id, Runnable what) {
        try {
            what.run();
        } catch (Exception e) {
            net.lukario.circleofinevitability.CircleOfInevitability.LOGGER.error("The oddity '{}' failed", id, e);
        }
    }

    private static void send(ServerLevel sl, net.minecraft.network.protocol.Packet<?> packet) { for (ServerPlayer one : sl.players()) one.connection.send(packet); }

    // ---------- doors ----------

    /** Every tick, always: who goes through a door, and from where. */
    static void walks(ServerPlayer one, ServerLevel sl) {
        if (sl.getBlockState(one.blockPosition()).getBlock() instanceof DoorBlock) {
            Vec3 before = OUTSIDE.get(one.getUUID());
            if (before != null && before.distanceTo(one.position()) < 4) PASSED.put(one.getUUID(), new Passed(before, sl.getGameTime()));
        } else if (one.tickCount % 3 == 0) OUTSIDE.put(one.getUUID(), one.position());
    }

    private static void backThroughDoors(Odd o) {
        for (ServerPlayer one : o.players()) {
            Passed passed = PASSED.remove(one.getUUID());
            if (passed == null || one == o.emperor || o.sl.getGameTime() - passed.at > 200 || CurrentFoe.inFight(one, 200) || passed.before.distanceTo(one.position()) > 48) continue;
            one.teleportTo(passed.before.x, passed.before.y, passed.before.z);
        }
    }

    // ---------- lamps ----------

    private static boolean shines(BlockState state) {
        return state.is(Blocks.TORCH) || state.is(Blocks.WALL_TORCH) || state.is(Blocks.SOUL_TORCH) || state.is(Blocks.SOUL_WALL_TORCH) || state.is(Blocks.LANTERN) || state.is(Blocks.SOUL_LANTERN)
                || state.is(Blocks.GLOWSTONE) || state.is(Blocks.SEA_LANTERN) || state.is(Blocks.JACK_O_LANTERN) || state.hasProperty(BlockStateProperties.LIT);
    }

    /** Only in the eyes of the players: nothing changes in the world, and nothing comes to life in the dark. */
    private static void lampsGoOut(Odd o) {
        for (ServerPlayer one : o.players()) for (int cx = -2; cx <= 2; cx++) for (int cz = -2; cz <= 2; cz++) {
            if (!(o.sl.getChunkSource().getChunkNow(one.chunkPosition().x() + cx, one.chunkPosition().z() + cz) instanceof LevelChunk chunk)) continue;
            for (int k = 0; k < chunk.getSectionsCount(); k++) {
                LevelChunkSection section = chunk.getSection(k);
                if (section.hasOnlyAir() || !section.maybeHas(Oddities::shines)) continue;
                BlockPos corner = new BlockPos(chunk.getPos().getMinBlockX(), o.sl.getSectionYFromSectionIndex(k) * 16, chunk.getPos().getMinBlockZ());
                for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) {
                    BlockState state = section.getBlockState(x, y, z);
                    if (shines(state) && o.lamps.size() < 2000) o.lamps.put(corner.offset(x, y, z), state);
                }
            }
        }
        o.lamps.forEach((pos, state) -> send(o.sl, new ClientboundBlockUpdatePacket(pos, looks(state))));
    }

    private static BlockState looks(BlockState state) {
        return state.hasProperty(BlockStateProperties.LIT) ? state.cycle(BlockStateProperties.LIT) : state.is(Blocks.GLOWSTONE) || state.is(Blocks.SEA_LANTERN) ? Blocks.BLACKSTONE.defaultBlockState()
                : state.is(Blocks.JACK_O_LANTERN) ? Blocks.CARVED_PUMPKIN.withPropertiesOf(state) : Blocks.AIR.defaultBlockState();
    }

    private static void lampsAreBack(Odd o) {
        for (BlockPos pos : o.lamps.keySet()) if (o.sl.isLoaded(pos)) send(o.sl, new ClientboundBlockUpdatePacket(o.sl, pos));
        o.lamps.clear();
    }

    // ---------- milk, compasses, clocks, signs, sheep, teleports ----------

    private static void milk(ServerPlayer one, ServerLevel sl) {
        Later.repeat(sl, 4, 80, tick -> {
            Vec3 nose = one.getEyePosition().add(one.getLookAngle().scale(.75)).add(0, -.45, 0);          // low enough that they still see something
            sl.sendParticles(ParticleTypes.WHITE_ASH, nose.x, nose.y, nose.z, 6, .03, .05, .03, 0);
            if (tick % 5 == 0) sl.sendParticles(ParticleTypes.SPIT, nose.x, nose.y, nose.z, 1, 0, 0, 0, .02);
            return one.isAlive();
        });
    }

    private static void points(Odd o, LevelData.RespawnData where) { send(o.sl, new ClientboundSetDefaultSpawnPositionPacket(where)); }

    private static void pointsAtHim(Odd o) {
        if (o.emperor.level() == o.sl) points(o, new LevelData.RespawnData(GlobalPos.of(o.sl.dimension(), o.emperor.blockPosition()), 0, 0));
    }

    private static @Nullable Holder<net.minecraft.world.clock.WorldClock> clock(ServerLevel sl) { return sl.dimensionType().defaultClock().orElse(null); }

    /** A day in a minute, backwards, on every clock and in every sky: the time itself goes on as always. */
    private static void clocksRunBack(Odd o) {
        var clock = clock(o.sl);
        if (clock == null || !net.lukario.circleofinevitability.Config.blackEmperorScreenTricks) return;
        long now = o.sl.clockManager().getTotalTicks(clock);
        o.clock += 40;
        send(o.sl, new ClientboundSetTimePacket(o.sl.getGameTime(), Map.of(clock, new ClockNetworkState(Math.max(0, now + 24000 - o.clock), 0, 0))));
    }

    private static void clocksAreRight(Odd o) {
        send(o.sl, o.sl.clockManager().createFullSyncPacket());
    }

    private static void signsSwap(Odd o) {
        for (ServerPlayer one : o.players()) for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++)
            if (o.sl.getChunkSource().getChunkNow(one.chunkPosition().x() + cx, one.chunkPosition().z() + cz) instanceof LevelChunk chunk)
                chunk.getBlockEntities().forEach((pos, be) -> { if (be instanceof SignBlockEntity && !o.signs.contains(pos)) o.signs.add(pos.immutable()); });
        for (int k = 0; k < o.signs.size(); k++)
            if (o.sl.getBlockEntity(o.signs.get(k)) instanceof SignBlockEntity here && o.sl.getBlockEntity(o.signs.get((k + 1) % o.signs.size())) instanceof SignBlockEntity other && here != other && here.getType() == other.getType())
                send(o.sl, ClientboundBlockEntityDataPacket.create(here, (be, registries) -> other.getUpdateTag(registries)));
    }

    private static void sheepWonder(Odd o) {
        if (o.age % 40 != 0) return;
        for (ServerPlayer one : o.players()) for (Sheep sheep : o.sl.getEntitiesOfClass(Sheep.class, one.getBoundingBox().inflate(NEAR))) {
            o.sheep.putIfAbsent(sheep.getUUID(), sheep.getColor());
            sheep.setColor(DyeColor.byId(o.sl.getRandom().nextInt(16)));
        }
    }

    /** A few blocks beside the target. */
    static void aside(LivingEntity one) {
        if (shifting || NOW.isEmpty() || !(one.level() instanceof ServerLevel sl) || in(sl) == null || in(sl).emperor == one) return;
        Later.run(sl, 1, () -> {
            if (!one.isAlive() || one.level() != sl) return;
            Vec3 at = Teleport.standNear(one, sl, one.position().add(sl.getRandom().nextInt(7) - 3, 0, sl.getRandom().nextInt(7) - 3), 2);
            if (at == null || net.lukario.circleofinevitability.combat.SafeSpots.groundUnder(sl, at, 4) == null) return;
            shifting = true;
            try {
                one.teleportTo(at.x, at.y, at.z);
            } finally {
                shifting = false;
            }
        });
    }

    static void forget(LivingEntity who) {
        PASSED.remove(who.getUUID());
        OUTSIDE.remove(who.getUUID());
    }

    static void stops() {
        for (Odd odd : List.copyOf(NOW.values())) end(odd);
        NOW.clear();
        PASSED.clear();
        OUTSIDE.clear();
    }
}
